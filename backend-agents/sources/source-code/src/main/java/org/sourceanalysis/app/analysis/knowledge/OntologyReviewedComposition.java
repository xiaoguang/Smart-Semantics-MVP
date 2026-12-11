package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Finite consumption of original reviewed PART_OF positions; never infers a parent from a name. */
public final class OntologyReviewedComposition {
  public static final String INPUT_VERSION = "ontology-reviewed-composition-input-v1";
  public static final String VIEW_VERSION = "ontology-reviewed-composition-view-v1";
  public static final String PRODUCER_VERSION = "v27";
  public static final String RECIPE_VERSION = "ontology-reviewed-composition-recipe-v1";
  public static final String SCOPED_INPUT_VERSION = "ontology-scoped-relation-input-v1";
  public static final String SCOPED_FULL_INPUT_VERSION = "ontology-scoped-relation-input-v2";
  public static final String SCOPED_VIEW_VERSION = "ontology-scoped-relation-view-v1";
  public static final String SCOPED_PRODUCER_VERSION = "v28";
  public static final String SCOPED_RECIPE_VERSION = "ontology-scoped-relation-recipe-v1";
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final String CONDITION_USE = "SOURCE_LINK_CONDITIONS_NOT_ADOPTED_AS_COMPOSITION_CONSTRAINTS";
  private OntologyReviewedComposition() {}

  public static final String SCOPED_REPAIR_INPUT_VERSION="ontology-scoped-relation-input-v3";
  public static final String SCOPED_REPAIR_VIEW_VERSION="ontology-scoped-relation-view-v2";
  public static final String SCOPED_REPAIR_PRODUCER_VERSION="v29";

  public static final String SCOPED_LIVE_INPUT_VERSION = "ontology-scoped-reading-input-v1";
  public static final String SCOPED_LIVE_VIEW_VERSION = "ontology-scoped-relation-view-v3";
  public static final String SCOPED_LIVE_FULL_INPUT_VERSION = "ontology-scoped-reading-input-v2";
  public static final String SCOPED_LIVE_FULL_VIEW_VERSION = "ontology-scoped-relation-view-v4";
  public static final String SCOPED_LIVE_V3_INPUT_VERSION = "ontology-scoped-reading-input-v3";
  public static final String SCOPED_LIVE_V3_VIEW_VERSION = "ontology-scoped-relation-view-v5";

  public static final String EVIDENCE_HISTORY_INPUT_VERSION = "ontology-scoped-evidence-history-input-v1";
  public static final String NATIVE_CONTINUATION_VIEW = "ontology-native-view-with-retained-reference-cores";
  public static final String NATIVE_RELATION_SET_CONTINUATION_VIEW = "ontology-native-view-with-reviewed-relation-sets";
  public static final String NATIVE_RELATION_SET_CONTINUATION_RECIPE = "native-reviews-with-relation-set-replacements-and-retained-cores";
  public static boolean isNativeContinuationPublication(String recipe,String view) {
    return NATIVE_CONTINUATION_RECIPE.equals(recipe)&&NATIVE_CONTINUATION_VIEW.equals(view)
        ||NATIVE_RELATION_SET_CONTINUATION_RECIPE.equals(recipe)&&NATIVE_RELATION_SET_CONTINUATION_VIEW.equals(view);
  }
  private static boolean hasAdoptedRelationSet(ObjectNode view) {
    for(JsonNode row:view.at("/nativeCorrections/relationSetReplacements"))
      if("ADOPTED".equals(row.path("disposition").asText())&&"SUPERSEDED".equals(row.path("originalDisposition").asText()))return true;
    return false;
  }
  public static final String NATIVE_CONTINUATION_RECIPE = "issue-guided-native-reviews-with-retained-reference-cores";
  public static final String EVIDENCE_HISTORY_RECIPE = "ontology-scoped-relation-recipe-v7";

  /** Verify two already adopted values. All native readings are historical, with no dispatch. */
  public static VerifiedScopedRelations openEvidenceHistory(
      OntologyArtifactReader reader, AnalysisRunOutput currentOutput, String currentSha,
      CanonicalModuleArtifactStore currentStore, CanonicalModuleArtifactStore oldStore, ModulePublicationReference oldRef,
      CanonicalModuleArtifactStore ancestorStore, ModulePublicationReference ancestorRef,
      PrivateModelJobResultStore oldJournal, PrivateModelJobResultStore successorJournal,
      ArrayNode oldSourceUnits, ArrayNode successorSourceUnits, ObjectNode selection) {
    var original = currentOutput.ontologyOutput();
    var currentRef = original.catalogCheckpoint();
    // The configured reader authenticates the current v31 and its full, exact ancestry.
    // After that, selected-byte reads recover just the two authenticated ancestor catalogs.
    var artifact = reader.readVerifiedCatalog(currentRef.address().runId(), currentOutput, 32 * 1048576);
    ObjectNode current = artifact.consume(reader, currentRef.address().runId(), currentOutput, currentSha);
    if (!currentSha.equals(artifact.reference().sha256().value())
        || !"ontology-scoped-relation-catalog-v4".equals(text(current,"schemaVersion"))
        || !object(current,"baseViewCheckpoint").equals(OntologyPublicationSupport.metadataNode(oldRef)))
      throw invalid("EVIDENCE_HISTORY_PARENT_MISMATCH");
    var oldBytes = oldStore.readVerifiedPublicationBytes(oldRef, Set.of(OntologyCatalogPublisher.CATALOG_FILE));
    var ancestorBytes = ancestorStore.readVerifiedPublicationBytes(ancestorRef, Set.of(OntologyCatalogPublisher.CATALOG_FILE));
    var oldFile = oldBytes.payloads().get(0);
    var ancestorFile = ancestorBytes.payloads().get(0);
    ObjectNode old = asObject(JSON.parseCanonical(oldFile.bytes()));
    ObjectNode ancestor = asObject(JSON.parseCanonical(ancestorFile.bytes()));
    if (!"v31".equals(oldBytes.receipt().moduleVersion())
        || !text(current,"baseCatalogSha256").equals(oldFile.descriptor().sha256().value())
        || !text(old,"baseCatalogSha256").equals(ancestorFile.descriptor().sha256().value())
        || !object(old,"baseViewCheckpoint").equals(OntologyPublicationSupport.metadataNode(ancestorRef))
        || !object(old,"sourceBasis").equals(object(current,"sourceBasis"))
        || !object(ancestor,"sourceBasis").equals(object(current,"sourceBasis")))
      throw invalid("EVIDENCE_HISTORY_PARENT_MISMATCH");
    ObjectNode oldView = object(old,"derivedView"), currentView = object(current,"derivedView");
    ObjectNode oldItem = evidenceHistoryItem(object(oldView,"scopedRelations"),text(selection,"oldItemRef"));
    ObjectNode successor = evidenceHistoryItem(object(currentView,"scopedRelations"),text(selection,"successorItemRef"));
    String snapshot = original.sourceBasis().snapshotId().value();
    ObjectNode physicalOld = evidenceHistoryPhysical(oldJournal,oldRef.address().runId(),oldItem,
        historyCitationIndex(selection,"oldCitationIndex"),oldSourceUnits,snapshot);
    ObjectNode physicalNew = evidenceHistoryPhysical(successorJournal,currentRef.address().runId(),successor,
        historyCitationIndex(selection,"successorCitationIndex"),successorSourceUnits,snapshot);
    ObjectNode projected = projectEvidenceHistory(object(ancestor,"derivedView"),oldView,currentView,selection,physicalOld,physicalNew);
    ObjectNode input = N.objectNode().put("schemaVersion",EVIDENCE_HISTORY_INPUT_VERSION);
    input.set("selection",selection.deepCopy());
    input.set("oldPublication",OntologyPublicationSupport.metadataNode(oldRef));
    input.set("successorPublication",OntologyPublicationSupport.metadataNode(currentRef));
    input.put("oldItemSha256",hash(oldItem)).put("successorItemSha256",hash(successor));
    input.putArray("sourceUnits").add(physicalOld).add(physicalNew);
    input.putArray("scopeObservations");
    var oldReference = new ArtifactReference(oldFile.descriptor().artifactId(),oldFile.descriptor().sha256());
    var sourceRefs = new ArrayList<>(currentStore.verifyPublicationBytes(currentRef,Set.of()).receipt().upstreamArtifacts());
    sourceRefs.add(oldReference);
    return new VerifiedScopedRelations(current,projected,input,original,artifact.reference(),
        sourceRefs,null,new LiveExecution(N.arrayNode(),0,0,0));
  }

  private static ObjectNode evidenceHistoryItem(ObjectNode layer,String ref) {
    ObjectNode item = null;
    for (JsonNode row : array(layer,"liveAmendments")) if (ref.equals(row.path("itemRef").asText())) {
      if (item!=null) throw invalid("EVIDENCE_HISTORY_UNAUTHENTICATED_ADOPTION");
      item = asObject(row);
    }
    if (item == null || !validLiveAmendmentWitness(item)) throw invalid("EVIDENCE_HISTORY_UNAUTHENTICATED_ADOPTION");
    return item;
  }

  private static int historyCitationIndex(ObjectNode selection,String field) {
    JsonNode value = selection.path(field);
    if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue()<0)
      throw invalid("EVIDENCE_HISTORY_CITATION_MISMATCH");
    return value.intValue();
  }

  private static ObjectNode evidenceHistoryPhysical(PrivateModelJobResultStore journal,AnalysisRunId run,
      ObjectNode item,int citationIndex,ArrayNode registeredUnits,String snapshot) {
    if (!journal.isBoundTo(run,"ontology-refinement")) throw invalid("EVIDENCE_HISTORY_UNAUTHENTICATED_ADOPTION");
    var positions = array(item,"sourcePositions");
    ObjectNode proposal = authenticateNativeReading(journal,run,text(item,"proposalTaskRef"));
    ObjectNode check = authenticateNativeReading(journal,run,text(item,"checkTaskRef"));
    JsonNode proposalValue = evidenceHistoryRawValue(proposal,positions.get(0));
    JsonNode verdict = evidenceHistoryRawValue(check,positions.get(1));
    ObjectNode statement = object(proposalValue,"statement");
    if (positions.get(0).path("taskRef").equals(positions.get(1).path("taskRef"))
        || !"RECORD_FIELD".equals(text(statement,"kind")) || !"ACCEPT".equals(text(verdict,"decision"))
        || !item.path("recordRef").equals(statement.path("targetRef"))
        || !item.path("field").equals(statement.path("field")) || !item.path("after").equals(statement.path("value"))
        || !item.path("evidence").equals(statement.path("evidence")))
      throw invalid("EVIDENCE_HISTORY_UNAUTHENTICATED_ADOPTION");
    JsonNode citation = array(item,"evidence").path(citationIndex);
    String unitRef = text(citation,"unitRef");
    ObjectNode request = asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(
        decode(object(object(proposal,"outcome"),"request"),"inputBase64"))));
    ObjectNode unit = index(array(request,"codeUnits"),"unitRef").get(unitRef);
    if (unit==null || !snapshot.equals(text(request,"sourceBasis"))) throw invalid("EVIDENCE_HISTORY_CITATION_MISMATCH");
    ObjectNode source = index(registeredUnits,"id").get(text(unit,"sourceRef"));
    if (source==null) throw invalid("EVIDENCE_HISTORY_CITATION_MISMATCH");
    int base = source.path("lineStart").asInt(-1)-1;
    return N.objectNode().put("unitRef",unitRef).put("snapshot",snapshot)
        .put("path",text(source,"relativePath")).put("sha256",text(source,"sourceSha256"))
        .put("unitStart",base+unit.path("startLine").asInt()).put("unitEnd",base+unit.path("endLine").asInt())
        .put("start",base+citation.path("startLine").asInt()).put("end",base+citation.path("endLine").asInt());
  }

  private static JsonNode evidenceHistoryRawValue(ObjectNode row,JsonNode position) {
    ObjectNode raw = object(row,"raw"), outcome = object(row,"outcome");
    byte[] captured = decode(raw,"capturedUtf8Base64");
    JsonNode response = JSON.parseStrictJson(ImmutableBytes.copyOf(captured));
    JsonNode value = response.at(text(position,"pointer"));
    if (!"COMPLETE".equals(text(raw,"status")) || !response.equals(outcome.path("response"))
        || !hash(captured).equals(text(position,"rawCaptureSha256"))
        || !hash(response).equals(text(position,"responseSha256"))
        || value.isMissingNode() || !hash(value).equals(text(position,"valueSha256")))
      throw invalid("EVIDENCE_HISTORY_UNAUTHENTICATED_ADOPTION");
    return value;
  }

  private static ObjectNode projectEvidenceHistory(ObjectNode ancestor,ObjectNode parent,ObjectNode current,
      ObjectNode selection,ObjectNode physicalOld,ObjectNode physicalNew) {
    String oldRef = text(selection,"oldItemRef"), nextRef = text(selection,"successorItemRef");
    int oldSlot = historyCitationIndex(selection,"oldCitationIndex"), nextSlot = historyCitationIndex(selection,"successorCitationIndex");
    ObjectNode older = object(parent,"scopedRelations"), layer = object(current,"scopedRelations");
    ObjectNode old = evidenceHistoryItem(older,oldRef), next = evidenceHistoryItem(layer,nextRef);
    if (!old.equals(evidenceHistoryItem(layer,oldRef))
        || hasHistoryItem(ancestor.at("/scopedRelations/liveAmendments"),oldRef)
        || hasHistoryItem(array(older,"liveAmendments"),nextRef))
      throw invalid("EVIDENCE_HISTORY_UNAUTHENTICATED_ADOPTION");
    String record = text(old,"recordRef"), field = text(old,"field");
    if (!record.equals(text(next,"recordRef")) || !field.equals(text(next,"field"))
        || !old.path("before").equals(historyField(ancestor,record,field))
        || !old.path("after").equals(historyField(parent,record,field))
        || !old.path("after").equals(next.path("before"))
        || !next.path("after").equals(historyField(current,record,field)))
      throw invalid("EVIDENCE_HISTORY_VALUE_CHAIN_MISMATCH");
    List<String> fieldAdoptions = new ArrayList<>();
    for (JsonNode a : array(layer,"liveAmendments")) {
      if (record.equals(a.path("recordRef").asText()) && field.equals(a.path("field").asText()))
        fieldAdoptions.add(a.path("itemRef").asText());
    }
    int n = fieldAdoptions.size();
    if (n<2 || !oldRef.equals(fieldAdoptions.get(n-2)) || !nextRef.equals(fieldAdoptions.get(n-1)))
      throw invalid("EVIDENCE_HISTORY_VALUE_CHAIN_MISMATCH");
    JsonNode oldCitation = array(old,"evidence").path(oldSlot), nextCitation = array(next,"evidence").path(nextSlot);
    validateHistoryPhysical(oldCitation,physicalOld); validateHistoryPhysical(nextCitation,physicalNew);
    for (String k : List.of("snapshot","path","sha256","unitStart","unitEnd"))
      if (!physicalOld.path(k).equals(physicalNew.path(k))) throw invalid("EVIDENCE_HISTORY_CITATION_MISMATCH");
    if (physicalNew.path("start").asInt()>physicalOld.path("start").asInt()
        || physicalNew.path("end").asInt()<physicalOld.path("end").asInt()
        || (physicalNew.path("start").equals(physicalOld.path("start")) && physicalNew.path("end").equals(physicalOld.path("end"))))
      throw invalid("EVIDENCE_HISTORY_CITATION_MISMATCH");
    Set<String> retired = new LinkedHashSet<>();
    for (JsonNode row : layer.path("evidenceSupersessions"))
      retired.add(text(row,"oldItemRef")+"\n"+row.path("oldCitationIndex").asInt(-1));
    if (retired.contains(nextRef+"\n"+nextSlot) || !retired.add(oldRef+"\n"+oldSlot))
      throw invalid("EVIDENCE_HISTORY_SLOT_ALREADY_RETIRED");
    String question = null;
    for (JsonNode row : array(layer,"liveQuestionDispositions")) if (containsText(row.path("acceptedItemRefs"),nextRef)) {
      if (question!=null) throw invalid("EVIDENCE_HISTORY_UNAUTHENTICATED_ADOPTION");
      question = text(row,"questionRef");
    }
    if (question==null) throw invalid("EVIDENCE_HISTORY_UNAUTHENTICATED_ADOPTION");
    ObjectNode result = current.deepCopy();
    ObjectNode projection = object(result,"scopedRelations");
    projection.put("schemaVersion",SCOPED_LIVE_V3_VIEW_VERSION);
    ArrayNode nextEvidence = N.arrayNode().add(nextCitation.deepCopy());
    ObjectNode receipt = projection.withArray("evidenceSupersessions").addObject().put("questionRef",question)
        .put("oldItemRef",oldRef).put("oldCitationIndex",oldSlot).put("newItemRef",nextRef)
        .put("recordRef",record).put("field",field).put("oldItemSha256",hash(old)).put("newItemSha256",hash(next))
        .put("oldCitationSha256",hash(oldCitation)).put("newEvidenceSha256",hash(nextEvidence));
    receipt.set("oldCitation",oldCitation.deepCopy()); receipt.set("newEvidence",nextEvidence);
    receipt.set("oldSourcePositions",old.path("sourcePositions").deepCopy());
    receipt.set("newSourcePositions",next.path("sourcePositions").deepCopy());
    indexLiveEvidence(projection,retired);
    projection.set("currentQuestionDispositions",array(layer,"liveQuestionDispositions").deepCopy());
    return result;
  }

  private static boolean hasHistoryItem(JsonNode items,String ref) {
    for (JsonNode item : items) if (ref.equals(item.path("itemRef").asText())) return true;
    return false;
  }

  private static JsonNode historyField(ObjectNode view,String record,String field) {
    var aliases = liveRecordAliases(object(view,"effectiveCatalog"),record);
    if (aliases==null || !aliases.value().hasNonNull(field)) throw invalid("EVIDENCE_HISTORY_VALUE_CHAIN_MISMATCH");
    return aliases.value().get(field);
  }

  private static void validateHistoryPhysical(JsonNode citation,ObjectNode physical) {
    int unitStart = physical.path("unitStart").asInt(-1), unitEnd = physical.path("unitEnd").asInt(-1);
    int start = physical.path("start").asInt(-1), end = physical.path("end").asInt(-1);
    if (!citation.isObject() || !citation.path("unitRef").equals(physical.path("unitRef"))
        || unitStart<1 || start<unitStart || end<start || end>unitEnd
        || citation.path("startLine").asInt(-1)<1 || citation.path("endLine").asInt(-1)<1)
      throw invalid("EVIDENCE_HISTORY_CITATION_MISMATCH");
  }

  /** Reload exact native evidence from the private store; budget verification remains the caller's duty. */
  public static ObjectNode authenticateNativeReading(PrivateModelJobResultStore store,
      AnalysisRunId evidenceRun, String taskKey) {
    ObjectNode outcome = store.readOntologyOutcome(evidenceRun, taskKey).orElseThrow(() -> invalid("LIVE_OUTCOME_MISSING"));
    ObjectNode started = store.readOntologyStarted(evidenceRun, taskKey).orElseThrow(() -> invalid("LIVE_STARTED_MISSING"));
    var capture = store.readOntologyRaw(evidenceRun, taskKey).orElseThrow(() -> invalid("LIVE_RAW_MISSING"));
    ObjectNode raw = N.objectNode().put("schemaVersion", "ontology-raw-capture-v1")
        .put("status", capture.status().name()).put("actualBytes", capture.actualBytes())
        .put("retentionLimitBytes", capture.retentionLimitBytes());
    if (capture.capturedUtf8() == null) raw.putNull("capturedUtf8Base64");
    else raw.put("capturedUtf8Base64", Base64.getEncoder().encodeToString(capture.capturedUtf8().copyToByteArray()));
    ObjectNode result = N.objectNode(); result.set("outcome", outcome); result.set("started", started); result.set("raw", raw); return result;
  }

  /** Authenticates a historical proposal; this binds evidence and grants no execution permission. */
  public static ObjectNode bindSavedNativeProposal(ObjectNode goal, PrivateModelJobResultStore journal,
      AnalysisRunId sourceRun, String sourceTask, PrivateModelJobResultStore.ReadingBudgetBinding shared) {
    return bindSavedNativeProposal(goal,journal,sourceRun,sourceTask,shared,false,null);
  }
  private static ObjectNode bindSavedNativeProposal(ObjectNode goal,PrivateModelJobResultStore journal,
      AnalysisRunId sourceRun,String sourceTask,PrivateModelJobResultStore.ReadingBudgetBinding shared,boolean operationOwned,
      PrivateModelJobResultStore.CompletedOntologyReadingVerification verification) {
    if (!"issue-guided-native-review".equals(goal.at("/sourceMap/scopedReadingTask/protocolVersion").asText())
        || !"READ".equals(goal.path("initialStage").asText()) || !goal.path("stableIdentity").isNull())
      throw invalid("NATIVE_SAVED_PROPOSAL_GOAL_REQUIRED");
    ObjectNode row = authenticateNativeReading(journal, sourceRun, sourceTask), input = object(goal, "input");
    boolean sourceScope = OntologyRefinementMaterial.usesSourceScopeIndependentReading(object(goal, "sourceMap"));
    if (sourceScope) authenticateSourceScopeSavedProposal(goal, row, sourceTask);
    else {
    Map<String,String> bodies = new LinkedHashMap<>();
    for (JsonNode source : input.path("sourceUnits")) bodies.put(text(source, "sourceRef"), text(source, "text"));
    var authenticated = authenticateLiveReading(row, bodies, index(array(input, "codeUnits"), "unitRef"), text(input, "sourceBasis"));
    ObjectNode oldInput = authenticated.prepared().input();
    if (!"READ".equals(row.at("/outcome/metadata/sourceMap/scopedReadingTask/stage").asText())
        || !Set.of("native-first-reading-review", "issue-guided-native-review").contains(row.at("/outcome/metadata/sourceMap/scopedReadingTask/protocolVersion").asText())
        || !nativeComparableContext(input).equals(nativeComparableContext(oldInput)))
      throw invalid("NATIVE_SAVED_PROPOSAL_CONTEXT_DRIFT");
    if(currentProblemContextRequired(object(goal,"sourceMap")) && (!input.path("records").equals(oldInput.path("records"))
        || !input.path("questions").equals(oldInput.path("questions"))))throw invalid("NATIVE_CURRENT_SAVED_PROBLEM_CONTEXT_DRIFT");
    }
    if(verification==null)journal.verifyCompletedOntologyReadingStart(shared,sourceRun,sourceTask,text(object(row,"started"),"inputFingerprint"));
    else verification.verifyStart(journal,shared,sourceRun,sourceTask,text(object(row,"started"),"inputFingerprint"));
    ObjectNode result = operationOwned?goal:goal.deepCopy(), binding = object(result, "sourceMap").putObject("savedNativeProposal");
    binding.put("sourceRun", sourceRun.value()).put("sourceTask", sourceTask)
        .put("requestSha256", hash(row.at("/outcome/request"))).put("rawSha256", hash(decode(object(row, "raw"), "capturedUtf8Base64")))
        .put("responseSha256", hash(row.at("/outcome/response")))
        .put("responseSchema", row.at("/outcome/response/schemaVersion").asText())
        .put("contextSha256", hash(sourceScope ? input : nativeComparableContext(input)));
    ObjectNode budget = binding.putObject("sharedBudget").put("cohortId", shared.cohortId())
        .put("sourceBasisSha256", shared.sourceBasisSha256()).put("maxStarts", shared.maxStarts()).put("maxConcurrency", shared.maxConcurrency());
    shared.entryIds().forEach(budget.putArray("entryIds")::add);
    return result;
  }

  /** Replays the exact source-scope READ, including its private source map and captured bytes. */
  private static void authenticateSourceScopeSavedProposal(ObjectNode goal, ObjectNode row, String sourceTask) {
    ObjectNode input = object(goal, "input"), map = object(goal, "sourceMap").deepCopy();
    map.remove("savedNativeProposal");
    ObjectNode task = object(map, "scopedReadingTask");
    String scope = text(goal, "scopeRef");
    String expectedTask = "scoped-live-read-" + hash((scope + "\nREAD\n0").getBytes(StandardCharsets.UTF_8));
    if (!expectedTask.equals(sourceTask) || !sourceTask.equals(text(task, "taskKey"))
        || !scope.equals(text(task, "scopeRef")) || !"READ".equals(text(task, "stage")))
      throw invalid("SOURCE_SCOPE_SAVED_PROPOSAL_SCOPE_DRIFT");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input.deepCopy(), map);
    ObjectNode outcome = OntologyRefinementInput.ReadingResult.reopen(object(row, "outcome")).toJson();
    ObjectNode metadata = object(outcome, "metadata"), started = object(row, "started"), request = object(outcome, "request"), raw = object(row, "raw");
    requireFields(started, Set.of("schemaVersion","taskKey","kind","inputFingerprint","providerBindingKey","quotaScope","modelConfiguration","maxAttempts"));
    String fingerprint = OntologyBusinessRefiner.fingerprint(prepared.request(), task);
    if (!"ontology-refinement-started-v1".equals(text(started,"schemaVersion"))
        || !"ontology-refinement-request-v1".equals(text(request,"schemaVersion"))
        || !sourceTask.equals(text(outcome,"taskKey")) || !sourceTask.equals(text(started,"taskKey"))
        || !sourceTask.equals(text(request,"taskId")) || !prepared.request().taskKind().equals(text(outcome,"kind"))
        || !prepared.request().taskKind().equals(text(started,"kind")) || !prepared.request().taskKind().equals(text(request,"taskKind"))
        || !map.equals(metadata.path("sourceMap")) || !task.equals(metadata.path("frozenTask"))
        || !task.path("modelConfiguration").equals(started.path("modelConfiguration"))
        || !task.path("modelConfiguration").equals(metadata.path("modelConfiguration"))
        || !fingerprint.equals(text(started,"inputFingerprint")) || !fingerprint.equals(text(metadata,"inputFingerprint"))
        || !text(metadata,"providerBindingKey").equals(text(started,"providerBindingKey"))
        || !text(metadata,"quotaScope").equals(text(started,"quotaScope")) || started.path("maxAttempts").asInt(-1)!=1
        || !metadata.path("requestStarted").isBoolean() || !metadata.path("requestStarted").booleanValue()
        || !metadata.path("requestEnded").isBoolean() || !metadata.path("requestEnded").booleanValue()
        || !metadata.path("structureValid").isBoolean() || !metadata.path("structureValid").booleanValue()
        || !prepared.request().systemInstructions().equals(text(request,"systemInstructions"))
        || !Arrays.equals(prepared.request().untrustedInputJson().copyToByteArray(),decode(request,"inputBase64"))
        || !Arrays.equals(prepared.request().outputJsonSchema().copyToByteArray(),decode(request,"schemaBase64"))
        || request.path("maxOutputBytes").asInt(-1)!=prepared.request().maxOutputBytes()
        || request.path("presentedUtf8Bytes").asLong(-1)!=prepared.presentedUtf8Bytes())
      throw invalid("SOURCE_SCOPE_SAVED_PROPOSAL_REQUEST_DRIFT");
    ObjectNode runtime = object(metadata,"returnedRuntimeIdentity"), config = object(metadata,"modelConfiguration");
    if (!runtime.path("model").equals(config.path("model")) || !runtime.path("reasoningEffort").equals(config.path("reasoningEffort"))
        || text(runtime,"upstreamProvider").isBlank() || text(runtime,"sandbox").isBlank()) throw invalid("LIVE_RUNTIME_IDENTITY");
    byte[] bytes = decode(raw,"capturedUtf8Base64");
    if (!"ontology-raw-capture-v1".equals(text(raw,"schemaVersion")) || !"COMPLETE".equals(text(raw,"status"))
        || !"COMPLETE".equals(text(metadata,"rawCaptureStatus")) || !"COMPLETE".equals(text(object(outcome,"rawResponse"),"status"))
        || raw.path("actualBytes").asLong(-1)!=bytes.length || outcome.at("/rawResponse/actualBytes").asLong(-1)!=bytes.length
        || raw.path("retentionLimitBytes").asLong(-1)!=8L*1048576 || outcome.at("/rawResponse/retentionLimitBytes").asLong(-1)!=8L*1048576
        || !OntologyRefinementMaterial.parseScopedLive(prepared,ImmutableBytes.copyOf(bytes)).equals(object(outcome,"response")))
      throw invalid("SOURCE_SCOPE_SAVED_PROPOSAL_RAW_DRIFT");
  }

  /** Selects only genuine compatible READ captures; missing and incompatible proposals stay explicit. */
  public static ArrayNode bindAvailableSavedNativeProposals(ArrayNode goals, PrivateModelJobResultStore journal,
      AnalysisRunId sourceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared) {
    return bindAvailableSavedNativeProposals(goals,journal,sourceRun,shared,false);
  }
  private static ArrayNode bindAvailableSavedNativeProposals(ArrayNode goals,PrivateModelJobResultStore journal,
      AnalysisRunId sourceRun,PrivateModelJobResultStore.ReadingBudgetBinding shared,boolean operationOwned) {
    ArrayNode result = N.arrayNode();
    try(var verification=journal.openCompletedOntologyReadingVerification(shared)) {
    for (JsonNode value : goals) {
      ObjectNode goal = operationOwned?asObject(value):asObject(value).deepCopy();
      if (!"READ".equals(goal.path("initialStage").asText())) { result.add(goal); continue; }
      String scope = text(goal, "scopeRef"), task = "scoped-live-read-" + hash((scope + "\nREAD\n0").getBytes(StandardCharsets.UTF_8));
      var saved = journal.readOntologyOutcome(sourceRun, task); var started = journal.readOntologyStarted(sourceRun, task);
      ObjectNode decision = object(goal, "sourceMap").putObject("nativeSavedProposalDisposition").put("sourceRun", sourceRun.value()).put("sourceTask", task);
      if (saved.isPresent() && saved.get().at("/metadata/structureValid").asBoolean() && saved.get().at("/metadata/requestEnded").asBoolean()) {
        try {
          goal = bindSavedNativeProposal(goal, journal, sourceRun, task, shared,operationOwned,verification);
          object(object(goal, "sourceMap"), "nativeSavedProposalDisposition").put("state", "SAVED_READ_NEW_CHECK");
        } catch (IllegalArgumentException | IllegalStateException incompatible) {
          goal.put("initialStage", "BLOCKED").put("blockReason", "SAVED_READ_NOT_COMPATIBLE_WITH_CURRENT_SCOPE");
          decision.put("state", "INCOMPATIBLE_SAVED_PROPOSAL");
        }
      } else if (started.isEmpty()) decision.put("state", "NO_PREVIOUS_PHYSICAL_START");
      else if (saved.isPresent() && saved.get().at("/metadata/requestEnded").asBoolean()) decision.put("state", "TERMINAL_FAILURE_REQUIRES_NEW_READ");
      else {
        goal.put("initialStage", "BLOCKED").put("blockReason", "PREVIOUS_STARTED_TERMINAL_UNPROVEN");
        decision.put("state", "PREVIOUS_STARTED_TERMINAL_UNPROVEN");
      }
      result.add(goal);
    }
    }
    return result;
  }

  static ObjectNode reopenSavedNativeProposal(ObjectNode goal, PrivateModelJobResultStore journal,
      PrivateModelJobResultStore.ReadingBudgetBinding shared) {
    return reopenSavedNativeProposal(goal,journal,shared,null);
  }
  static ObjectNode reopenSavedNativeProposal(ObjectNode goal,PrivateModelJobResultStore journal,
      PrivateModelJobResultStore.ReadingBudgetBinding shared,PrivateModelJobResultStore.CompletedOntologyReadingVerification verification) {
    ObjectNode saved = object(object(goal, "sourceMap"), "savedNativeProposal");
    AnalysisRunId source = AnalysisRunId.parse(text(saved, "sourceRun")); String task = text(saved, "sourceTask");
    if(shared==null || !shared.cohortId().equals(saved.at("/sharedBudget/cohortId").asText())) {
      var history=reopenNativeBudgetDescriptor(journal,object(saved,"sharedBudget"));
      if(shared!=null)journal.verifyOntologyReadingBudgetContinuation(history,shared);
      shared=history;verification=null;
    }
    ObjectNode rebound = bindSavedNativeProposal(goal, journal, source, task, shared,false,verification);
    if (!saved.equals(rebound.at("/sourceMap/savedNativeProposal"))) throw invalid("NATIVE_SAVED_PROPOSAL_BINDING_DRIFT");
    return authenticateNativeReading(journal, source, task);
  }

  private static void requireSavedNativePair(ObjectNode readRow,ObjectNode oldInput,ObjectNode checkInput,ObjectNode checkMap) {
    ObjectNode saved = object(checkMap, "savedNativeProposal"), read = object(readRow, "outcome");
    AnalysisRunId.parse(text(saved, "sourceRun"));
    if(currentProblemContextRequired(checkMap) && (!oldInput.path("records").equals(checkInput.path("records"))
        || !oldInput.path("questions").equals(checkInput.path("questions"))))throw invalid("NATIVE_CURRENT_SAVED_PROBLEM_CONTEXT_DRIFT");
    if (!text(saved, "sourceTask").equals(read.path("taskKey").asText())
        || !text(saved, "requestSha256").equals(hash(read.path("request")))
        || !text(saved, "rawSha256").equals(hash(decode(object(readRow, "raw"), "capturedUtf8Base64")))
        || !text(saved, "responseSha256").equals(hash(read.path("response")))
        || !text(saved, "responseSchema").equals(read.at("/response/schemaVersion").asText())
        || !text(saved, "contextSha256").equals(hash(nativeComparableContext(checkInput)))
        || !nativeComparableContext(oldInput).equals(nativeComparableContext(checkInput)))
      throw invalid("NATIVE_SAVED_PROPOSAL_PAIR_DRIFT");
  }

  private static boolean currentProblemContextRequired(ObjectNode sourceMap) {
    return !"current-record-with-separate-diagnostics".equals(sourceMap.path("nativeMemberReviewContract").asText())
        && OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION.equals(sourceMap.path("nativeReadingRepresentation").asText())
        && sourceMap.path("nativeCurrentReview").isObject() && !sourceMap.path("nativeCurrentReview").isEmpty();
  }

  /** Same native definitions, question positions, operations and text, with transport/state omitted. */
  private static ObjectNode nativeComparableContext(ObjectNode input) {
    ObjectNode result = N.objectNode();
    for (String field : List.of("scopeRef", "sourceBasis", "acceptedRecords", "allowedChanges", "sourceMenu", "taskContexts")) result.set(field, input.path(field).deepCopy());
    ArrayNode records = result.putArray("records");
    for (JsonNode record : input.path("records")) {
      ObjectNode row = records.addObject().put("recordRef", text(record, "recordRef")).put("category", text(record, "category"));
      ObjectNode value = row.putObject("value");
      for (String field : List.of("nativeRef", "definition")) value.set(field, record.path("value").path(field).deepCopy());
    }
    ArrayNode questions = result.putArray("questions");
    for (JsonNode question : input.path("questions")) {
      ObjectNode row = questions.addObject();
      for (String field : List.of("questionRef", "targetRefs", "requestedFacets", "operationRefs")) row.set(field, question.path(field).deepCopy());
    }
    ArrayNode bodies = result.putArray("sourceUnits"), units = result.putArray("codeUnits");
    for (JsonNode body : input.path("sourceUnits")) bodies.addObject().put("sourceRef", text(body, "sourceRef")).put("text", text(body, "text"));
    for (JsonNode unit : input.path("codeUnits")) {
      ObjectNode row = units.addObject(); for (String field : List.of("unitRef", "sourceRef", "startLine", "endLine")) row.set(field, unit.path(field).deepCopy());
    }
    return result;
  }

  /** Reopens native evidence and verifies its completed shared-budget reservations. */
  public static VerifiedScopedRelations openNativeScopedReadings(OntologyArtifactReader reader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ObjectNode input, VerifiedSourceTextSet sources,
      String expectedBaseSha, PrivateModelJobResultStore store, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding sharedBudget) {
    return openNativeScopedReadings(reader, baseRun, baseOutput, input, sources, expectedBaseSha, store, evidenceRun, sharedBudget, null);
  }

  public static VerifiedScopedRelations openNativeScopedReadings(OntologyArtifactReader reader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ObjectNode input, VerifiedSourceTextSet sources,
      String expectedBaseSha, PrivateModelJobResultStore store, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding sharedBudget, OntologyArtifactReader.VerifiedCatalogRead parent) {
    // v3 needs frozen-scope and observation replay before it can be published.
    if ("ontology-scoped-reading-input-v3".equals(input.path("schemaVersion").asText()))
      throw invalid("LIVE_V3_FROZEN_REPLAY_REQUIRED");
    return openNativeScopedReadingsVerified(reader,baseRun,baseOutput,input,sources,expectedBaseSha,store,evidenceRun,sharedBudget,null,parent);
  }

  /** v3 additionally rebuilds all observations and selected old slots from the frozen execution. */
  public static VerifiedScopedRelations openNativeScopedReadingsV3(OntologyArtifactReader reader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ObjectNode input, VerifiedSourceTextSet sources,
      String expectedBaseSha, PrivateModelJobResultStore store, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding sharedBudget, ObjectNode frozenLive,
      ObjectNode report, int maxNewStarts) {
    return openNativeScopedReadingsV3(reader, baseRun, baseOutput, input, sources, expectedBaseSha, store, evidenceRun, sharedBudget, frozenLive, report, maxNewStarts, null);
  }

  public static VerifiedScopedRelations openNativeScopedReadingsV3(OntologyArtifactReader reader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ObjectNode input, VerifiedSourceTextSet sources,
      String expectedBaseSha, PrivateModelJobResultStore store, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding sharedBudget, ObjectNode frozenLive,
      ObjectNode report, int maxNewStarts, OntologyArtifactReader.VerifiedCatalogRead parent) {
    if (!SCOPED_LIVE_V3_INPUT_VERSION.equals(input.path("schemaVersion").asText())
        || !"ontology-scoped-live-scope-v3".equals(frozenLive.at("/scopeDeclaration/schemaVersion").asText())
        || !report.equals(store.readActivityReadingPlan("scoped-live-execution").orElse(null))) throw invalid("LIVE_V3_FROZEN_REPLAY_REQUIRED");
    ArrayNode goals = array(frozenLive,"goals"), sessions = OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store,evidenceRun,goals,report);
    ArrayNode observations = OntologyRecordCorrectionLoop.reopenScopedLiveObservations(store,evidenceRun,goals,report,maxNewStarts);
    ArrayNode started = N.arrayNode();
    for (JsonNode task : array(report,"tasks")) if (store.readOntologyStarted(evidenceRun,task.asText()).isPresent()) started.add(task.asText());
    ArrayNode replacements = N.arrayNode(); ObjectNode declaration = object(frozenLive,"scopeDeclaration");
    for (JsonNode group : array(declaration,"scopes"))
      if (group.path("evidenceReplacements").isArray()) replacements.addAll((ArrayNode) group.path("evidenceReplacements"));
    if (!sessions.equals(input.path("sessions")) || !observations.equals(input.path("scopeObservations"))
        || !started.equals(input.path("executionTaskRefs")) || !replacements.equals(input.path("evidenceReplacements"))
        || !declaration.path("sourceUnits").equals(input.path("sourceUnits"))
        || !frozenLive.at("/selection/recordPreimages").equals(input.path("recordPreimages"))) throw invalid("LIVE_V3_REPLAY_DRIFT");
    return openNativeScopedReadingsVerified(reader,baseRun,baseOutput,input,sources,expectedBaseSha,store,evidenceRun,sharedBudget,frozenLive,parent);
  }

  private static VerifiedScopedRelations openNativeScopedReadingsVerified(OntologyArtifactReader reader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ObjectNode input, VerifiedSourceTextSet sources,
      String expectedBaseSha, PrivateModelJobResultStore store, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding sharedBudget, ObjectNode frozenLive,
      OntologyArtifactReader.VerifiedCatalogRead parent) {
    if (reader == null || baseRun == null || baseOutput == null || baseOutput.ontologyOutput() == null
        || store == null || evidenceRun == null || sharedBudget == null || !store.isBoundTo(evidenceRun, "ontology-refinement")
        || !sources.snapshotId().equals(baseOutput.selectedSourceBasis().snapshotId().value())
        || !sharedBudget.sourceBasisSha256().equals(hash(OntologyRuntimeCodec.encodeSelectedSourceBasis(baseOutput.selectedSourceBasis()))))
      throw invalid("AUTHENTICATED_BASE_REQUIRED");
    var saved = parent == null ? reader.readVerifiedCatalog(baseRun, baseOutput, 32 * 1048576) : parent;
    if (!expectedBaseSha.equals(saved.reference().sha256().value())) throw invalid("BASE_CATALOG_SHA");
    ObjectNode catalog = saved.consume(reader, baseRun, baseOutput, expectedBaseSha);
    if (!object(catalog, "sourceBasis").equals(OntologyPublicationSupport.metadataNode(baseOutput.selectedSourceBasis()))) throw invalid("BASE_SOURCE_BASIS");
    if (frozenLive != null && !freezeLiveReplacementWitnesses(catalog,object(frozenLive,"scopeDeclaration"))
        .equals(frozenLive.path("replacementWitnesses"))) throw invalid("LIVE_REPLACEMENT_WITNESS_DRIFT");
    LiveExecution execution = authenticateLiveExecution(store, evidenceRun, sharedBudget, input);
    for (JsonNode session : array(input, "sessions")) for (JsonNode row : array(session, "readings")) {
      String key = text(row.path("outcome"), "taskKey");
      if (!row.equals(authenticateNativeReading(store, evidenceRun, key))) throw invalid("LIVE_STORE_DRIFT");
    }
    ObjectNode view = projectNativeScopedReadings(object(catalog, "derivedView"), input, sources);
    return new VerifiedScopedRelations(catalog, view, input, baseOutput.ontologyOutput(), saved.reference(),
        List.of(sources.capabilityProfileRef(), sources.sourceInventoryRef(), sources.verifiedSnapshotRef()), null, execution);
  }

  /** Authority issued only from the saved native parents, actual journal and shared budget. */
  public static final class VerifiedNativeReviews {
    private final OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff;
    private final ObjectNode view, scopePlan, report, binding;
    private final String goalsSha256;
    private final OntologyRunOutput original;
    private final OntologyNativeReadingHandoff.VerifiedTaskGraph graph;
    private final List<String> correctionSeeds;
    private final RetainedReferenceProtection retainedProtection;
    private ArrayNode authenticatedCorrectionSessions = N.arrayNode();
    private VerifiedNativeReviews(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
        ObjectNode view, ObjectNode scopePlan, ObjectNode report, ObjectNode binding, OntologyRunOutput original,
        OntologyNativeReadingHandoff.VerifiedTaskGraph graph, String goalsSha256, List<String> correctionSeeds) {
      this(handoff,view,scopePlan,report,binding,original,graph,goalsSha256,correctionSeeds,null);
    }
    private VerifiedNativeReviews(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
        ObjectNode view, ObjectNode scopePlan, ObjectNode report, ObjectNode binding, OntologyRunOutput original,
        OntologyNativeReadingHandoff.VerifiedTaskGraph graph, String goalsSha256, List<String> correctionSeeds,
        RetainedReferenceProtection retainedProtection) {
      this.retainedProtection = retainedProtection;
      this.correctionSeeds = List.copyOf(correctionSeeds);
      this.goalsSha256 = goalsSha256;
      this.graph = graph;
      this.handoff = handoff; this.view = view; this.scopePlan = scopePlan; this.report = report;
      this.binding = binding; this.original = original;
    }
    public boolean issueGuided() { return handoff.issueGuided(); }
    public String producerVersion() { return issueGuided() ? OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER : OntologyNativeReadingHandoff.PRODUCER; }
    public String recipeVersion() { return preciseCandidateBinding(binding) ? text(binding,"recipeVersion") : binding.has("priorNativeReview") ? "ontology-current-native-corrections"
        : issueGuided() ? OntologyNativeReadingHandoff.ISSUE_GUIDED_RECIPE : OntologyNativeReadingHandoff.RECIPE; }
    public ObjectNode derivedView() {
      if (preciseCandidateBinding(binding) || OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT.equals(binding.path("existingClaimReviewContract").asText()))
        return view.deepCopy();
      return issueGuided() ? projectIssueGuidedMembership(handoff.directory(), view, handoff.sourcePacket(), scopePlan) : view.deepCopy();
    }
    public ObjectNode binding() { return binding.deepCopy(); }
    public ObjectNode scopePlan() { return scopePlan.deepCopy(); }
    public OntologyRunOutput originalOutput() { return original; }
    /** The published value is consumed once; callers cannot substitute a public projection for current state. */
    public NativeCurrentCorrectionContext currentCorrections(ArrayNode sourceGoals,String representation,
        OntologyArtifactReader reader,OntologyArtifactReader.VerifiedCatalogRead published,
        AnalysisRunId sourceRun,AnalysisRunOutput sourceOutput,ArtifactReference sourceConfiguration) {
      return currentCorrections(sourceGoals,representation,reader,published,sourceRun,sourceOutput,sourceConfiguration,false);
    }
    public NativeCurrentCorrectionContext currentCorrections(ArrayNode sourceGoals,String representation,
        OntologyArtifactReader reader,OntologyArtifactReader.VerifiedCatalogRead published,
        AnalysisRunId sourceRun,AnalysisRunOutput sourceOutput,ArtifactReference sourceConfiguration,boolean repairMissingMeasures) {
      return currentCorrections(sourceGoals,representation,reader,published,sourceRun,sourceOutput,sourceConfiguration,repairMissingMeasures,null);
    }
    public NativeCurrentCorrectionContext currentCorrections(ArrayNode sourceGoals,String representation,
        OntologyArtifactReader reader,OntologyArtifactReader.VerifiedCatalogRead published,
        AnalysisRunId sourceRun,AnalysisRunOutput sourceOutput,ArtifactReference sourceConfiguration,boolean repairMissingMeasures,
        String readingRepresentation) {
      if(!issueGuided() || !goalsSha256.equals(hash(sourceGoals))
          || !"referenced-source-context".equals(representation)
          || sourceRun==null || sourceOutput==null || sourceConfiguration==null
          || report.path("unknownStarts").asInt(-1)!=0) throw invalid("NATIVE_CURRENT_SOURCE_AUTHORITY_REQUIRED");
      ArtifactReference catalogRef=published.reference();
      ObjectNode catalog=published.consume(reader,sourceRun,sourceOutput,catalogRef.sha256().value());
      requireCurrentPublishedBinding(binding,object(catalog,"nativeReviewBinding"),sourceConfiguration);
      if(!catalog.path("derivedView").equals(derivedView())
          || !catalog.path("sourceBasis").equals(OntologyPublicationSupport.metadataNode(handoff.basis())))
        throw invalid("NATIVE_CURRENT_PUBLISHED_VALUE_DIFFERS");
      ObjectNode proof=N.objectNode().put("schemaVersion","ontology-authenticated-native-current-source")
          .put("sourceRun",sourceRun.value()).put("reportSha256",hash(report))
          .put("viewSha256",hash(catalog.path("derivedView"))).put("bindingSha256",hash(binding));
      proof.set("catalogRef",OntologyPublicationSupport.metadataNode(catalogRef));
      proof.set("privateInputRef",OntologyPublicationSupport.metadataNode(sourceConfiguration));
      proof.set("checkpoint",OntologyPublicationSupport.metadataNode(sourceOutput.ontologyOutput().catalogCheckpoint()));
      return prepareCurrentCorrections(sourceGoals,representation,repairMissingMeasures,readingRepresentation,proof);
    }
    /** Only the native or continuation authenticated entry points can supply this proof. */
    private NativeCurrentCorrectionContext prepareCurrentCorrections(ArrayNode sourceGoals,String representation,
        boolean repairMissingMeasures,String readingRepresentation,ObjectNode proof) {
      if(!issueGuided() || !goalsSha256.equals(hash(sourceGoals)) || !"referenced-source-context".equals(representation)
          || report.path("unknownStarts").asInt(-1)!=0)throw invalid("NATIVE_CURRENT_SOURCE_AUTHORITY_REQUIRED");
      Map<String,String> owners=new java.util.TreeMap<>();
      for(JsonNode row:binding.path("taskEvidenceOwners")) putNativeTaskOwner(owners,text(row,"taskRef"),text(row,"runId"));
      for(JsonNode task:report.path("tasks")) putNativeTaskOwner(owners,task.asText(),text(binding,"evidenceRunId"));
      for(JsonNode goal:sourceGoals) {
        JsonNode saved=goal.at("/sourceMap/savedNativeProposal");
        if(saved.isObject())putNativeTaskOwner(owners,text(saved,"sourceTask"),text(saved,"sourceRun"));
      }
      if(OntologyNativeReadingHandoff.usesBusinessUseContexts(readingRepresentation))handoff.withAuthenticatedUseContexts(sourceGoals);
      OntologyRefinementMaterial.withNativeRepairRepresentation(sourceGoals,representation);
      OntologyRefinementMaterial.withNativeReadingRepresentation(sourceGoals,readingRepresentation);
      for(JsonNode value:sourceGoals) {
        ObjectNode goal=asObject(value);goal.put("initialStage","BLOCKED").put("blockReason","CURRENT_NATIVE_REVIEW_ALREADY_RECORDED");
        object(goal,"sourceMap").put("nativeCurrentSourceSha256",hash(proof));
        ObjectNode map=object(goal,"sourceMap");map.remove("nativeMissingMeasureReferenceRepair");clearInheritedNativeOperationBinding(map);
        if(OntologyNativeReadingHandoff.usesBusinessUseContexts(readingRepresentation)) {
          map.remove("nativeUnreviewedScopeReadCheckOnly");map.remove("nativeCurrentReview");
        }
        if(repairMissingMeasures)map.put("nativeMissingMeasureReferenceRepair",true);
      }
      var prepared=new VerifiedNativeReviews(handoff,view,scopePlan,report,binding,original,graph,hash(sourceGoals),correctionSeeds,retainedProtection);
      prepared.authenticatedCorrectionSessions=authenticatedCorrectionSessions;
      return new NativeCurrentCorrectionContext(prepared,sourceGoals,proof,owners);
    }
    /** Explicit recheck of exact current records, not a new correction identity or unreviewed expansion. */
    public NativeCurrentCorrectionContext reviewCurrentRecords(ArrayNode sourceGoals,String representation,
        OntologyArtifactReader reader,OntologyArtifactReader.VerifiedCatalogRead published,AnalysisRunId sourceRun,
        AnalysisRunOutput sourceOutput,ArtifactReference sourceConfiguration,boolean repairMissingMeasures,
        String readingRepresentation,List<String> selected,boolean readCheckOnly) {
      if(!OntologyNativeReadingHandoff.usesBusinessUseContexts(readingRepresentation) || selected.isEmpty()
          || !correctionSeeds.containsAll(selected))throw invalid("NATIVE_CURRENT_REVIEW_SELECTION_INVALID");
      var authenticated=currentCorrections(sourceGoals,representation,reader,published,sourceRun,sourceOutput,
          sourceConfiguration,repairMissingMeasures,readingRepresentation);
      ArrayNode pending=prepareCurrentReviewGoals(sourceGoals,view,selected,readCheckOnly);
      appendCurrentReferenceIssues(pending,handoff.directory(),handoff.provenance(),view,selected);
      var prepared=new VerifiedNativeReviews(handoff,view,scopePlan,report,binding,original,graph,hash(pending),correctionSeeds,retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,pending,authenticated.proof,authenticated.owners,true,
          java.util.stream.StreamSupport.stream(sourceGoals.spliterator(),false)
              .filter(goal->"BLOCKED".equals(goal.path("initialStage").asText())).map(goal->text(goal,"scopeRef")).toList());
    }
    /** Adds only explicitly authorized existing native members, without accepting their meaning. */
    public NativeCurrentCorrectionContext reviewAdditionalCurrentMembers(ArrayNode sourceGoals,ObjectNode fullScopes,
        ArrayNode fullGoals,List<String> selected,List<String> additions,List<String> targets,String representation,
        OntologyArtifactReader reader,OntologyArtifactReader.VerifiedCatalogRead published,AnalysisRunId sourceRun,
        AnalysisRunOutput sourceOutput,ArtifactReference sourceConfiguration,String readingRepresentation) {
      Set<String> expected=new LinkedHashSet<>(correctionSeeds);Set<String> extra=new LinkedHashSet<>(additions);
      if(extra.isEmpty() || extra.size()!=additions.size() || extra.stream().anyMatch(expected::contains)
          || !targets.containsAll(additions) || !selected.containsAll(targets))throw invalid("NATIVE_MEMBER_EXTENSION_INVALID");
      expected.addAll(extra);if(!expected.equals(new LinkedHashSet<>(selected)) || selected.size()!=expected.size())
        throw invalid("NATIVE_MEMBER_EXTENSION_SCOPE_DIFFERS");
      var authenticated=currentCorrections(sourceGoals,representation,reader,published,sourceRun,sourceOutput,sourceConfiguration,false,readingRepresentation);
      ArrayNode pending=prepareCurrentReviewGoals(fullGoals,view,targets,true,extra);
      handoff.withAuthenticatedUseContexts(pending);
      OntologyRefinementMaterial.withNativeRepairRepresentation(pending,representation);
      OntologyRefinementMaterial.withNativeReadingRepresentation(pending,readingRepresentation);
      appendCurrentReferenceIssues(pending,handoff.directory(),handoff.provenance(),view,targets);
      for(JsonNode goal:pending)object(asObject(goal),"sourceMap").put("nativeCurrentSourceSha256",hash(authenticated.proof));
      var prepared=new VerifiedNativeReviews(handoff,view,fullScopes,report,binding,original,graph,hash(pending),selected,retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,pending,authenticated.proof,authenticated.owners,true,
          java.util.stream.StreamSupport.stream(sourceGoals.spliterator(),false).map(g->text(g,"scopeRef")).toList(),targets);
    }
    /** Extends only program-generated unreviewed scopes while retaining the authenticated current view. */
    public NativeCurrentCorrectionContext continueUnreviewedScopes(ArrayNode sourceGoals,ObjectNode fullScopes,ArrayNode fullGoals,
        String representation,OntologyArtifactReader reader,OntologyArtifactReader.VerifiedCatalogRead published,
        AnalysisRunId sourceRun,AnalysisRunOutput sourceOutput,ArtifactReference sourceConfiguration,boolean repairMissingMeasures,
        PrivateModelJobResultStore journal,PrivateModelJobResultStore.ReadingBudgetBinding shared,AnalysisRunId savedReadingsRun,boolean readCheckOnly) {
      return continueUnreviewedScopes(sourceGoals,fullScopes,fullGoals,representation,reader,published,sourceRun,sourceOutput,
          sourceConfiguration,repairMissingMeasures,journal,shared,savedReadingsRun,readCheckOnly,null);
    }
    public NativeCurrentCorrectionContext continueUnreviewedScopes(ArrayNode sourceGoals,ObjectNode fullScopes,ArrayNode fullGoals,
        String representation,OntologyArtifactReader reader,OntologyArtifactReader.VerifiedCatalogRead published,
        AnalysisRunId sourceRun,AnalysisRunOutput sourceOutput,ArtifactReference sourceConfiguration,boolean repairMissingMeasures,
        PrivateModelJobResultStore journal,PrivateModelJobResultStore.ReadingBudgetBinding shared,AnalysisRunId savedReadingsRun,boolean readCheckOnly,
        String readingRepresentation) {
      var authenticated=currentCorrections(sourceGoals,representation,reader,published,sourceRun,sourceOutput,sourceConfiguration,repairMissingMeasures);
      Set<String> expected=new LinkedHashSet<>();for(JsonNode scope:fullScopes.path("scopes"))
        if(!expected.add(text(scope,"scopeRef")))throw invalid("NATIVE_CURRENT_SCOPE_DUPLICATE");
      Set<String> actual=new LinkedHashSet<>();for(JsonNode goal:fullGoals)actual.add(text(goal,"scopeRef"));
      if(!expected.equals(actual))throw invalid("NATIVE_CURRENT_SCOPE_GOALS_DIFFER");
      ArrayNode pending=prepareUnreviewedCurrentGoals(sourceGoals,fullGoals,view,readCheckOnly);
      if(savedReadingsRun!=null)pending=bindAvailableSavedNativeProposals(pending,journal,savedReadingsRun,shared,true);
      if(OntologyNativeReadingHandoff.usesBusinessUseContexts(readingRepresentation))handoff.withAuthenticatedUseContexts(pending);
      OntologyRefinementMaterial.withNativeRepairRepresentation(pending,representation);
      OntologyRefinementMaterial.withNativeReadingRepresentation(pending,readingRepresentation);
      Map<String,String> allOwners=new java.util.TreeMap<>(authenticated.owners);
      for(JsonNode value:pending) {
        ObjectNode map=object(value,"sourceMap");map.put("nativeCurrentSourceSha256",hash(authenticated.proof));
        if(repairMissingMeasures)map.put("nativeMissingMeasureReferenceRepair",true);
        JsonNode saved=map.path("savedNativeProposal");
        if(saved.isObject())putNativeTaskOwner(allOwners,text(saved,"sourceTask"),text(saved,"sourceRun"));
      }
      var prepared=new VerifiedNativeReviews(handoff,view,fullScopes,report,binding,original,graph,hash(pending),correctionSeeds,retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,pending,authenticated.proof,allOwners,true,
          java.util.stream.StreamSupport.stream(sourceGoals.spliterator(),false).map(goal->text(goal,"scopeRef")).toList());
    }
    public ObjectNode executionState() {
      ObjectNode stateReport=report;
      if(binding.has("priorNativeReview")) {
        stateReport=report.deepCopy();Set<String> inherited=new HashSet<>();
        if(binding.has("inheritedScopeRefs"))for(JsonNode scope:binding.path("inheritedScopeRefs"))inherited.add(scope.asText());
        else for(JsonNode scope:scopePlan.path("scopes"))inherited.add(scope.path("scopeRef").asText());
        for(JsonNode row:stateReport.path("dispositions"))if("BLOCKED".equals(row.path("state").asText())
            && inherited.contains(row.path("scopeRef").asText()))((ObjectNode)row).put("state","CHECKED");
      }
      ObjectNode result = nativeExecutionState(stateReport, view, scopePlan);
      if (preciseCandidateBinding(binding) || OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT.equals(binding.path("existingClaimReviewContract").asText()))
        return result;
      if (issueGuided()) {
        ObjectNode current = derivedView(); Set<String> effective = new HashSet<>();
        for (JsonNode member : current.path("effectiveMembership")) effective.add(member.path("recordRef").asText());
        boolean complete = result.path("requiredScopeComplete").asBoolean();
        for (JsonNode scope : scopePlan.path("scopes")) for (JsonNode ref : scope.path("primaryRecordRefs")) complete &= effective.contains(ref.asText());
        result.put("requiredScopeComplete", complete).put("semanticReviewState", effective.isEmpty() ? "CANDIDATE_UNREVIEWED" : "PARTIAL_SUPPORTED");
      }
      return result;
    }
    public OntologyRunOutput outputFor(ModulePublicationReference checkpoint) {
      ObjectNode state = executionState();
      return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG, null, checkpoint,
          original.evidencePublication(), original.sourceBasis(), original.manifestFingerprint(),
          state.path("executionComplete").asBoolean(), state.path("contractComplete").asBoolean(),
          state.path("requiredScopeComplete").asBoolean(), text(state, "semanticReviewState"));
    }
    /** Authenticated issue permissions only: this method supplies no proposed business value. */
    public ObjectNode prepareCorrectionDecisions(ArrayNode goals, PrivateModelJobResultStore journal,
        PrivateModelJobResultStore.ReadingBudgetBinding shared) {
      if(!goalsSha256.equals(hash(goals)))throw invalid("NATIVE_CORRECTION_GROUP_GOALS_DRIFT");
      ObjectNode derived=nativeCorrectionGoals(goals,view,text(handoff.directory(),"sourceKey"),journal);
      ObjectNode result=N.objectNode().put("schemaVersion","native-confirmed-record-target-decisions");
      ArrayNode decisions=result.putArray("targets"), unresolved=result.putArray("unresolvedTargets");
      if (!correctionSeeds.isEmpty()) {
        List<String> priorities = nativeCorrectionPriorities(goals,correctionSeeds);
        priorities.forEach(result.putArray("priorityRecordRefs")::add);
        correctionSeeds.forEach(result.putArray("prioritySeeds")::add);
        orderNativeCorrectionGoals(array(derived,"goals"),priorities,correctionSeeds);
      }
      unresolved.addAll(array(derived,"unresolvedTargets"));
      if(derived.path("goals").isEmpty())return result;
      try(var verification=journal.openCompletedOntologyReadingVerification(shared)) {
      for(JsonNode value:derived.path("goals")) {
        ObjectNode goal=asObject(value), origin=object(object(goal,"sourceMap"),"nativeCorrectionOrigin");
        String ref=text(origin,"recordRef"), receipt=nativeOriginalReceipt(handoff.directory(),ref);
        ObjectNode nativeRef=object(origin,"nativeRef");
        try {
          journal.bindOntologyNativeRecordCorrectionAnchor(shared,shared.sourceBasisSha256(),text(nativeRef,"taskRef"),
              text(nativeRef,"category"),text(nativeRef,"path"),receipt,text(goal,"stableIdentity"),verification);
        } catch(IllegalArgumentException|IllegalStateException invalidHistory) {
          unresolved.addObject().put("recordRef",ref).put("reason","NATIVE_CORRECTION_ANCHOR_OR_HISTORY_INVALID");continue;
        }
        decisions.addObject().put("recordRef",ref).put("stableIdentity",text(goal,"stableIdentity"))
            .put("nextRound",goal.path("nextRound").asInt()).put("goalSha256",hash(goal)).put("sourceReceiptSha256",receipt);
      }
      }
      return result;
    }
    public NativeCorrectionProgress beginNativeCorrections(ArrayNode goals, ObjectNode decisions,
        PrivateModelJobResultStore journal, AnalysisRunId run,
        PrivateModelJobResultStore.ReadingBudgetBinding shared) {
      if (!goalsSha256.equals(hash(goals))) throw invalid("NATIVE_CORRECTION_AUTHORITY_REQUIRED");
      return new NativeCorrectionProgress(handoff.directory(), handoff.sourcePacket(), goals, view.deepCopy(),
          journal, run, shared, decisions, correctionSeeds,retainedProtection);
    }
    public ObjectNode provenance() { return handoff.provenance(); }
    public List<ArtifactReference> upstream(ArtifactReference privateInput) {
      Set<ArtifactReference> refs = new LinkedHashSet<>(handoff.sourceArtifacts());
      refs.add(graph.manifestArtifact()); refs.add(privateInput);
      if(binding.has("priorNativeReview"))for(String field:List.of("catalogRef","privateInputRef")) {
        JsonNode prior=binding.path("priorNativeReview").path(field);
        refs.add(new ArtifactReference(ArtifactId.parse(prior.at("/artifactId/value").asText()),Sha256Digest.parse(prior.at("/sha256/value").asText())));
      }
      if (issueGuided()) {
        ObjectNode evidence = object(binding, "evidenceConfigurationRef");
        refs.add(new ArtifactReference(ArtifactId.parse(evidence.at("/artifactId/value").asText()),
            Sha256Digest.parse(evidence.at("/sha256/value").asText())));
        if (binding.has("historicalProposalConfigurationRef")) {
          ObjectNode prior = object(binding, "historicalProposalConfigurationRef");
          refs.add(new ArtifactReference(ArtifactId.parse(prior.at("/artifactId/value").asText()), Sha256Digest.parse(prior.at("/sha256/value").asText())));
        }
      }
      for(JsonNode saved:binding.path("savedCheckConfigurationRefs"))refs.add(new ArtifactReference(ArtifactId.parse(saved.at("/artifactId/value").asText()),Sha256Digest.parse(saved.at("/sha256/value").asText())));
      return refs.stream().sorted(java.util.Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
          .thenComparing(ref -> ref.sha256().value())).toList();
    }
  }

  /** Fresh ordinary opinions are prepared directly from the authenticated first-layer capture. */
  public static ArrayNode prepareReadingDrivenClaimReviewGoals(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode scopes,
      ObjectNode menu, ObjectNode savedMaterial, ObjectNode model) {
    Objects.requireNonNull(handoff, "authenticated first-layer handoff");
    Objects.requireNonNull(scopes, "authenticated selected scopes");
    requireFields(menu, Set.of("schemaVersion", "materialTaskRef", "scopeRef", "questions"));
    if (!OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT.concat("-questions").equals(text(menu, "schemaVersion")))
      throw invalid("READING_DRIVEN_CLAIM_MENU_INVALID");
    var actual = authenticateClaimMaterial(handoff, menu, savedMaterial);
    if (actual.response().isEmpty()
        || !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract
            .isReadingDrivenSchema(actual.response().orElseThrow().schemaVersion()))
      throw invalid("READING_DRIVEN_CLAIM_SOURCE_PROTOCOL_INVALID");
    if (array(menu, "questions").isEmpty()) return N.arrayNode();
    ObjectNode snapshot = actual.preparedSnapshot();
    ObjectNode material = asObject(JSON.parseCanonical(ImmutableBytes.copyOf(decode(object(snapshot, "request"), "untrustedInputBase64"))));
    return prepareReadingDrivenClaimReviewGoals(handoff, scopes, menu, savedMaterial, model, material);
  }

  private static ArrayNode prepareReadingDrivenClaimReviewGoals(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode scopes,
      ObjectNode menu, ObjectNode savedMaterial, ObjectNode model, ObjectNode material) {
    ObjectNode snapshot = object(savedMaterial, "preparedSnapshot");
    ObjectNode packet = handoff.sourcePacket();
    ArrayNode records = claimReviewRecords(handoff, menu, packet, null);
    for (JsonNode record : records) {
      String task = packet.path("recordSourceTasks").path(record.path("recordRef").asText()).asText();
      if (!handoff.provenance().path("taskAuthentication").path(task).path("readable").asBoolean())
        throw invalid("READING_DRIVEN_CLAIM_SOURCE_UNAVAILABLE");
    }
    ArrayNode goals = OntologyRefinementMaterial.prepareReadingDrivenClaimReviewGoals(records, packet, material, menu, model,
        handoff.basis().snapshotId().value());
    for (JsonNode goal : goals) {
      ObjectNode map = object(asObject(goal), "sourceMap");
      map.putObject("nativeHandoff").put("directorySha256", hash(handoff.directory()))
          .put("sourcePacketSha256", hash(handoff.sourcePacket())).put("scopePlanSha256", hash(scopes));
      map.putObject("existingClaimAuthority").put("privateMaterialOutcomeSha256", hash(savedMaterial))
          .put("preparedMaterialSha256", hash(snapshot)).put("questionMenuSha256", hash(menu));
    }
    return goals;
  }

  /** Generates task-local questions from every actual model record, with no authored business answer. */
  public static ArrayNode prepareAllReadingDrivenClaimReviewGoals(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode scopes,
      Map<String, ObjectNode> savedMaterialsByTask, ObjectNode model) {
    return prepareAllReadingDrivenClaimReviewGoals(handoff, scopes, savedMaterialsByTask, Map.of(), model);
  }

  /** Restored inputs are issued by Runtime from each source's authenticated frozen configuration. */
  public static ArrayNode prepareAllReadingDrivenClaimReviewGoals(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode scopes,
      Map<String, ObjectNode> savedMaterialsByTask, Map<String, ObjectNode> restoredMaterialsByTask, ObjectNode model) {
    return prepareAllReadingDrivenClaimReviewGoals(handoff, scopes, savedMaterialsByTask, restoredMaterialsByTask, model, null);
  }

  public static ArrayNode prepareAllReadingDrivenClaimReviewGoals(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode scopes,
      Map<String, ObjectNode> savedMaterialsByTask, Map<String, ObjectNode> restoredMaterialsByTask, ObjectNode model,
      String ordinaryInputRepresentation) {
    return prepareAllReadingDrivenClaimReviewGoals(handoff, scopes, savedMaterialsByTask, restoredMaterialsByTask, model,
        ordinaryInputRepresentation, null);
  }

  public static ArrayNode prepareAllReadingDrivenClaimReviewGoals(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode scopes,
      Map<String, ObjectNode> savedMaterialsByTask, Map<String, ObjectNode> restoredMaterialsByTask, ObjectNode model,
      String ordinaryInputRepresentation, String selectedReviewGroupRef) {
    Objects.requireNonNull(handoff, "authenticated first-layer handoff");
    Objects.requireNonNull(scopes, "authenticated source duties");
    return prepareAllReadingDrivenClaimReviewGoals(readingDrivenClaimContext(handoff, scopes,
        handoff.directory(), handoff.sourcePacket(), handoff.provenance()), savedMaterialsByTask, restoredMaterialsByTask, model,
        ordinaryInputRepresentation, selectedReviewGroupRef);
  }

  /** These owned snapshots and indexes live only for one preparation or authenticated reopen. */
  private record ReadingDrivenClaimContext(String basis, ObjectNode packet, ObjectNode provenance, ObjectNode scopes,
      ObjectNode handoffProof, Map<String, ObjectNode> records, Map<String, JsonNode> captures, Set<String> ambiguousCaptures) {}

  private record ReadingDrivenClaimMaterial(ObjectNode material, String outcomeSha256, String preparedSha256,
      String materialSha256, ObjectNode modelEvidence, String sourceProjectionRule) {}

  private record ReadingDrivenRestoredInput(ObjectNode material, ObjectNode modelEvidence, String sourceProjectionRule) {}

  private static ReadingDrivenClaimContext readingDrivenClaimContext(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode scopes,
      ObjectNode directory, ObjectNode packet, ObjectNode provenance) {
    Map<String, JsonNode> captures = new HashMap<>(); Set<String> ambiguous = new HashSet<>();
    for (JsonNode checkpoint : provenance.path("captureReceipts")) for (JsonNode chunk : checkpoint)
      for (JsonNode row : chunk.at("/prepared/matched")) {
        String task = row.path("taskRef").asText(); JsonNode previous = captures.putIfAbsent(task, row);
        if (previous != null && !previous.equals(row)) ambiguous.add(task);
      }
    ObjectNode proof = N.objectNode().put("directorySha256", hash(directory)).put("sourcePacketSha256", hash(packet))
        .put("scopePlanSha256", hash(scopes));
    return new ReadingDrivenClaimContext(handoff.basis().snapshotId().value(), packet, provenance, scopes, proof,
        index(array(directory, "records"), "recordRef"), captures, ambiguous);
  }

  private static ArrayNode prepareAllReadingDrivenClaimReviewGoals(ReadingDrivenClaimContext context,
      Map<String, ObjectNode> savedMaterialsByTask, Map<String, ObjectNode> restoredMaterialsByTask, ObjectNode model) {
    return prepareAllReadingDrivenClaimReviewGoals(context, savedMaterialsByTask, restoredMaterialsByTask, model, null, null);
  }

  private static ArrayNode prepareAllReadingDrivenClaimReviewGoals(ReadingDrivenClaimContext context,
      Map<String, ObjectNode> savedMaterialsByTask, Map<String, ObjectNode> restoredMaterialsByTask, ObjectNode model,
      String ordinaryInputRepresentation, String selectedReviewGroupRef) {
    Objects.requireNonNull(savedMaterialsByTask, "authenticated saved materials");
    Objects.requireNonNull(restoredMaterialsByTask, "restored materials");
    boolean savedModel = ordinarySavedModelRepresentation(ordinaryInputRepresentation);
    Map<String, ObjectNode> records = context.records();
    if (records.isEmpty() && selectedReviewGroupRef == null) return N.arrayNode();
    Map<String, String> sourceScopes = new java.util.TreeMap<>();
    for (JsonNode scope : context.scopes().path("scopes")) for (String role : List.of("primaryRecordRefs", "auxiliaryPrimaryRecordRefs"))
      for (JsonNode ref : scope.path(role)) {
        if (!records.containsKey(ref.asText()) || sourceScopes.putIfAbsent(ref.asText(), text(asObject(scope), "scopeRef")) != null)
          throw invalid("READING_DRIVEN_SCOPE_RECORD_IDENTITY_INVALID");
      }
    Map<String, List<String>> groups = new java.util.TreeMap<>();
    Map<String, String> owners = new HashMap<>(), duties = new HashMap<>();
    for (String ref : new java.util.TreeSet<>(records.keySet())) {
      String owner = text(object(records.get(ref), "nativeRef"), "taskRef");
      String duty = sourceScopes.get(ref);
      if (duty == null) duty = "unavailable-source-duty:" + hash(N.objectNode().put("taskRef", owner));
      String key = duty + "\n" + owner;
      groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(ref);
      owners.put(key, owner); duties.put(key, duty);
    }
    ArrayNode goals = N.arrayNode(); Map<String, ReadingDrivenClaimMaterial> authenticated = new HashMap<>();
    for (var group : groups.entrySet()) {
      String owner = owners.get(group.getKey()), duty = duties.get(group.getKey());
      ObjectNode identity = N.objectNode().put("sourceScopeRef", duty).put("materialTaskRef", owner);
      group.getValue().forEach(identity.putArray("recordRefs")::add);
      // A display-only change is frozen and fingerprinted without renumbering the questions or roles.
      if (savedModel) identity.put("ordinaryInputRepresentation", OntologyRefinementMaterial.SAVED_MODEL_WITH_NATIVE_RECORD_REFS);
      String groupRef = "reading-claim-scope:" + hash(identity);
      if (selectedReviewGroupRef != null && !selectedReviewGroupRef.equals(groupRef)) continue;
      ObjectNode menu = N.objectNode().put("schemaVersion", OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT + "-questions")
          .put("materialTaskRef", owner).put("scopeRef", groupRef);
      ArrayNode questions = menu.putArray("questions");
      for (String ref : group.getValue()) {
        ObjectNode question = questions.addObject().put("questionKind", "MODEL_RECORD");
        question.putArray("targetRefs").add(ref);
        ArrayNode fields = question.putArray("reviewedFields"); JsonNode value = records.get(ref).path("nativeValue");
        for (String field : List.of("businessName", "meaning", "relatedRefs", "conditions", "evidence", "limitations", "details",
            "fromEntityRef", "toEntityRef")) if (value.has(field)) fields.add(field);
        question.putArray("operationRefs"); question.putArray("sourceObservationRefs");
      }
      ObjectNode saved = savedMaterialsByTask.get(owner);
      boolean readable = context.provenance().path("taskAuthentication").path(owner).path("readable").asBoolean();
      boolean assigned = group.getValue().stream().allMatch(sourceScopes::containsKey);
      if (saved == null && readable && assigned) throw invalid("READING_DRIVEN_MATERIAL_MISSING");
      ReadingDrivenClaimMaterial captured = authenticated.get(owner);
      if (saved != null && captured == null) {
        if (context.ambiguousCaptures().contains(owner)) throw invalid("EXISTING_CLAIM_MATERIAL_AMBIGUOUS");
        var actual = authenticateClaimMaterial(owner, context.captures().get(owner), saved);
        if (actual.response().isEmpty() || !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract
            .isReadingDrivenSchema(actual.response().orElseThrow().schemaVersion()))
          throw invalid("READING_DRIVEN_CLAIM_SOURCE_PROTOCOL_INVALID");
        ReadingDrivenRestoredInput input = readable && assigned
            ? readingDrivenRestoredInput(owner, saved, restoredMaterialsByTask.get(owner), savedModel) : null;
        ObjectNode material = input == null ? null : input.material();
        captured = new ReadingDrivenClaimMaterial(material, context.captures().get(owner).path("privateOutcomeSha256").asText(),
            context.captures().get(owner).path("preparedSha256").asText(), material == null ? null : hash(material),
            input == null ? null : input.modelEvidence(), input == null ? null : input.sourceProjectionRule());
        authenticated.put(owner, captured);
      }
      if (readable && assigned && captured.material() == null) {
        ReadingDrivenRestoredInput input = readingDrivenRestoredInput(owner, saved, restoredMaterialsByTask.get(owner), savedModel);
        ObjectNode material = input.material();
        captured = new ReadingDrivenClaimMaterial(material, captured.outcomeSha256(), captured.preparedSha256(), hash(material),
            input.modelEvidence(), input.sourceProjectionRule());
        authenticated.put(owner, captured);
      }
      ObjectNode goal;
      if (readable && assigned) {
        ObjectNode packet = N.objectNode(); packet.setAll(context.packet());
        ArrayNode selected = claimReviewRecords(context.records(), menu, packet, null, savedModel);
        ObjectNode authority = N.objectNode().put("privateMaterialOutcomeSha256", captured.outcomeSha256())
            .put("preparedMaterialSha256", captured.preparedSha256()).put("questionMenuSha256", hash(menu))
            .put("restoredMaterialSha256", captured.materialSha256());
        if (savedModel) {
          validateOrdinaryNativeRecords(selected, context.records(), packet, saved);
          authority.put("sourceProjectionRule", captured.sourceProjectionRule())
              .put("modelEvidenceSha256", hash(captured.modelEvidence()))
              .put("nativeRecordBindingsSha256", OntologyRefinementMaterial.nativeRecordBindingsSha256(selected));
          goal = asObject(OntologyRefinementMaterial.prepareReadingDrivenClaimReviewGoals(selected, packet, captured.material(),
              captured.modelEvidence(), menu, model, context.basis(), ordinaryInputRepresentation, authority).get(0));
        } else {
          goal = asObject(OntologyRefinementMaterial.prepareReadingDrivenClaimReviewGoals(selected, packet, captured.material(),
              menu, model, context.basis()).get(0));
        }
        object(goal, "sourceMap").set("nativeHandoff", context.handoffProof().deepCopy());
        object(goal, "sourceMap").set("existingClaimAuthority", authority);
      } else {
        goal = blockedReadingDrivenClaimGoal(context, menu, captured, model,
            readable ? "READING_DRIVEN_SCOPE_UNAVAILABLE" : "READING_DRIVEN_SOURCE_UNAVAILABLE");
        if (savedModel) {
          object(goal, "input").set("records", claimReviewRecords(context.records(), menu, N.objectNode(), null, true));
          object(goal, "sourceMap").put("ordinaryInputRepresentation", ordinaryInputRepresentation);
        }
      }
      object(goal, "sourceMap").put("ordinaryReviewScope", "ALL_MODEL_RECORDS")
          .put("readingDrivenSourceScopeRef", duty).put("readingDrivenMaterialTaskRef", owner);
      goals.add(goal);
    }
    if (selectedReviewGroupRef != null
        && (goals.size() != 1 || !"READ".equals(goals.get(0).path("initialStage").asText()))) {
      throw invalid("READING_DRIVEN_REVIEW_GROUP_UNAVAILABLE");
    }
    return goals;
  }

  /** Exact task responsibilities, including authenticated empty answers; no record-count gate. */
  public static ObjectNode preciseSecondReadingScopes(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      Set<String> selectedTasks) {
    ObjectNode scopes=OntologySecondReadingScopePlanner.planPrecise(handoff,graph);
    Set<String> available=new java.util.TreeSet<>();for(JsonNode task:handoff.directory().path("tasks"))available.add(text(task,"taskRef"));
    if(selectedTasks!=null&&!available.containsAll(selectedTasks))throw invalid("PRECISE_READING_UNKNOWN_SOURCE_TASK");
    if(selectedTasks!=null) {
      ArrayNode kept=N.arrayNode();for(JsonNode scope:scopes.path("scopes"))
        if(selectedTasks.contains(scope.path("anchorTaskRef").asText()))kept.add(scope);
      scopes.set("scopes",kept);
      ArrayNode blocked=N.arrayNode();for(JsonNode task:scopes.path("blockedTasks"))if(selectedTasks.contains(task.path("taskRef").asText()))blocked.add(task);
      scopes.set("blockedTasks",blocked);
    }
    for(JsonNode raw:scopes.path("scopes")) {
      ObjectNode scope=(ObjectNode)raw;String originalScope=text(scope,"scopeRef");
      ObjectNode identity=N.objectNode().put("sourceScopeRef",originalScope).put("materialTaskRef",text(scope,"anchorTaskRef"))
          .put("readingContract",OntologyRefinementMaterial.PRECISE_SECOND_READING_CONTRACT);
      scope.put("sourceScopeRef",originalScope).put("scopeRef","precise-reading-scope:"+hash(identity));
    }
    scopes.put("readingContract",OntologyRefinementMaterial.PRECISE_SECOND_READING_CONTRACT);return scopes;
  }

  /** Reuses the original responsibility selection, with a separately frozen reading contract. */
  public static ObjectNode sourceScopeIndependentReadingScopes(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      Set<String> selectedTasks) {
    return sourceScopeIndependentReadingScopes(handoff, graph, selectedTasks, null);
  }

  public static ObjectNode sourceScopeIndependentReadingScopes(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      Set<String> selectedTasks, VerifiedWritingEvidence writingEvidence) {
    return sourceScopeIndependentReadingScopes(handoff, graph, selectedTasks, writingEvidence, null);
  }

  public static ObjectNode sourceScopeIndependentReadingScopes(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      Set<String> selectedTasks, VerifiedWritingEvidence writingEvidence, String focusQuestion) {
    return sourceScopeIndependentReadingScopes(handoff, graph, selectedTasks, writingEvidence, focusQuestion, false);
  }

  private static ObjectNode sourceScopeIndependentReadingScopes(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      Set<String> selectedTasks, VerifiedWritingEvidence writingEvidence, String focusQuestion, boolean standalone) {
    ObjectNode scopes=preciseSecondReadingScopes(handoff,graph,selectedTasks);
    if (writingEvidence != null && (scopes.path("scopes").size() != 1
        || !writingEvidence.task.equals(scopes.at("/scopes/0/anchorTaskRef").asText())))
      throw invalid("WRITING_EVIDENCE_SCOPE_DIFFERS");
    if ((focusQuestion != null || standalone) && (selectedTasks == null || selectedTasks.size() != 1
        || scopes.path("scopes").size() != 1 || !scopes.path("blockedTasks").isEmpty()
        || !selectedTasks.contains(scopes.at("/scopes/0/anchorTaskRef").asText())
        || "BLOCKED".equals(scopes.at("/scopes/0/state").asText())))
      throw invalid("SOURCE_SCOPE_FOCUS_REQUIRES_ONE_AVAILABLE_TASK");
    for(JsonNode raw:scopes.path("scopes")) {
      ObjectNode scope=(ObjectNode)raw;
      ObjectNode identity=N.objectNode().put("sourceScopeRef",text(scope,"sourceScopeRef"))
          .put("materialTaskRef",text(scope,"anchorTaskRef"))
          .put("readingContract",OntologyRefinementMaterial.SOURCE_SCOPE_INDEPENDENT_READING_CONTRACT);
      if (standalone) identity.put("requestRecipe", OntologyRefinementMaterial.SOURCE_SCOPE_STANDALONE_RECIPE);
      if (writingEvidence != null) identity.put("writingEvidenceSha256", writingEvidence.selectionSha256());
      if (focusQuestion != null) identity.put("focusQuestionSha256", focusQuestionSha256(focusQuestion));
      scope.put("scopeRef","source-scope-reading:"+hash(identity));
    }
    scopes.put("readingContract",OntologyRefinementMaterial.SOURCE_SCOPE_INDEPENDENT_READING_CONTRACT);
    if (standalone) scopes.put("requestRecipe", OntologyRefinementMaterial.SOURCE_SCOPE_STANDALONE_RECIPE);
    return scopes;
  }

  private static String focusQuestionSha256(String question) {
    return OntologyPublicationSupport.sha256Hex(question.getBytes(StandardCharsets.UTF_8));
  }

  /** The reader has authenticated only the selected files from the prepared snapshot. */
  public static final class VerifiedWritingEvidence {
    private final String task;
    private final String use;
    private final String selectionSha256;
    private final ObjectNode anchor;
    private final List<WritingFragment> fragments;

    private VerifiedWritingEvidence(ObjectNode selection, List<WritingFragment> fragments) {
      this.task = text(selection, "sourceTaskRef");
      this.use = text(selection, "useRef");
      this.selectionSha256 = hash(selection);
      this.anchor = object(selection, "operationAnchor").deepCopy();
      this.fragments = List.copyOf(fragments);
    }

    public String selectionSha256() { return selectionSha256; }
  }

  private record WritingFragment(ObjectNode selection, String fileId, String language, String text) {}

  public static List<String> writingEvidencePaths(ObjectNode selection, String selectedTask) {
    requireFields(selection, Set.of("sourceTaskRef", "useRef", "operationAnchor", "fragments"));
    if (!selectedTask.equals(text(selection, "sourceTaskRef"))) throw invalid("WRITING_EVIDENCE_TASK_DIFFERS");
    text(selection, "useRef");
    ObjectNode anchor = object(selection, "operationAnchor");
    requireFields(anchor, Set.of("sourceRef", "quote"));
    text(anchor, "sourceRef");
    text(anchor, "quote");
    Set<String> paths = new LinkedHashSet<>();
    Set<JsonNode> ranges = new HashSet<>();
    for (JsonNode raw : array(selection, "fragments")) {
      ObjectNode fragment = asObject(raw);
      requireFields(fragment, Set.of("path", "fileSha256", "startOffsetUtf16", "lengthUtf16", "fragmentSha256"));
      paths.add(text(fragment, "path"));
      Sha256Digest.parse(text(fragment, "fileSha256"));
      Sha256Digest.parse(text(fragment, "fragmentSha256"));
      JsonNode offset = fragment.path("startOffsetUtf16"), length = fragment.path("lengthUtf16");
      if (!offset.isIntegralNumber() || !offset.canConvertToInt() || offset.intValue() < 0
          || !length.isIntegralNumber() || !length.canConvertToInt() || length.intValue() <= 0
          || !ranges.add(N.arrayNode().add(text(fragment, "path")).add(offset).add(length)))
        throw invalid("WRITING_EVIDENCE_RANGE_INVALID");
    }
    if (paths.isEmpty()) throw invalid("WRITING_EVIDENCE_EMPTY");
    return List.copyOf(paths);
  }

  public static VerifiedWritingEvidence verifyWritingEvidence(ObjectNode selection, String selectedTask,
      String snapshotId, VerifiedSourceTextSet source) {
    Set<String> expectedPaths = Set.copyOf(writingEvidencePaths(selection, selectedTask));
    if (!snapshotId.equals(source.snapshotId())) throw invalid("WRITING_EVIDENCE_SNAPSHOT_DIFFERS");
    Map<String, VerifiedSourceTextDocument> files = new HashMap<>();
    for (var file : source.documents()) {
      if (files.putIfAbsent(file.path(), file) != null) throw invalid("WRITING_EVIDENCE_FILE_AMBIGUOUS");
    }
    if (!files.keySet().equals(expectedPaths)) throw invalid("WRITING_EVIDENCE_FILE_SET_DIFFERS");
    var fragments = new ArrayList<WritingFragment>();
    Map<String, String> texts = new HashMap<>();
    for (JsonNode raw : array(selection, "fragments")) {
      ObjectNode fragment = asObject(raw);
      var file = files.get(text(fragment, "path"));
      if (!file.sha256().value().equals(text(fragment, "fileSha256"))) throw invalid("WRITING_EVIDENCE_FILE_DRIFT");
      String body = texts.computeIfAbsent(file.path(),
          unused -> new String(file.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8));
      int start = fragment.path("startOffsetUtf16").intValue();
      long end = (long) start + fragment.path("lengthUtf16").intValue();
      if (end > body.length() || splitsWritingCharacter(body, start) || splitsWritingCharacter(body, (int) end))
        throw invalid("WRITING_EVIDENCE_RANGE_INVALID");
      String slice = body.substring(start, (int) end);
      if (!hash(slice.getBytes(StandardCharsets.UTF_8)).equals(text(fragment, "fragmentSha256")))
        throw invalid("WRITING_EVIDENCE_FRAGMENT_DRIFT");
      int suffix = file.path().lastIndexOf('.');
      String language = suffix > file.path().lastIndexOf('/') ? file.path().substring(suffix + 1) : "text";
      fragments.add(new WritingFragment(fragment.deepCopy(), file.fileId().value(), language, slice));
    }
    return new VerifiedWritingEvidence(selection, fragments);
  }

  private static boolean splitsWritingCharacter(String body, int offset) {
    return offset > 0 && offset < body.length()
        && (Character.isSurrogatePair(body.charAt(offset-1), body.charAt(offset))
            || (body.charAt(offset-1) == '\r' && body.charAt(offset) == '\n'));
  }

  /** Appends the verified ranges to the same compact representation used by the original packet. */
  private static ObjectNode appendWritingEvidence(ObjectNode material, JsonNode originalSourceMap,
      VerifiedWritingEvidence evidence, ObjectNode authority, boolean standalone) {
    if (!evidence.task.equals(material.at("/task/taskRef").asText())
        || !containsWritingUse(material.at("/task/useRefs"), evidence.use))
      throw invalid("WRITING_EVIDENCE_USE_DIFFERS");
    ObjectNode model = material.deepCopy();
    ObjectNode shapes = object(model, "readingColumnShapes");
    ArrayNode facts = array(shapes, "sourceFacts"), members = array(shapes, "sourceMembers");
    ArrayNode units = array(model, "sourceUnits"), bodies = array(model, "bodyStore");
    Map<String, ObjectNode> bodyByRef = index(bodies, "bodyRef");
    Map<String, String> useBodies = new LinkedHashMap<>();
    Set<String> unitRefs = new HashSet<>();
    String operationBody = null;
    int nextPosition = 0;
    for (JsonNode unit : units) {
      JsonNode factShape = facts.get(unit.get(0).asInt());
      String bodyRef = writingColumn(factShape, unit.get(1), "bodyRef").asText();
      for (JsonNode member : unit.get(2)) {
        JsonNode memberShape = members.get(member.get(0).asInt());
        JsonNode values = member.get(1);
        String ref = writingColumn(memberShape, values, "unitRef").asText();
        unitRefs.add(ref);
        nextPosition = Math.max(nextPosition, Math.addExact(member.get(2).asInt(), 1));
        boolean sameUse = containsWritingUse(writingColumn(memberShape, values, "useRefs"), evidence.use);
        if (sameUse) useBodies.put(ref,bodyRef);
        if (text(evidence.anchor, "sourceRef").equals(ref)) {
          if (operationBody != null || !sameUse
              || bodyByRef.get(bodyRef) == null) throw invalid("WRITING_EVIDENCE_OPERATION_OWNER_DIFFERS");
          operationBody = text(bodyByRef.get(bodyRef), "text");
        }
      }
    }
    String quote = text(evidence.anchor, "quote");
    int at = operationBody == null ? -1 : operationBody.indexOf(quote);
    if (at < 0 || operationBody.indexOf(quote, at + 1) >= 0) throw invalid("WRITING_EVIDENCE_OPERATION_ANCHOR_DIFFERS");

    ObjectNode receipt = authority.putObject("writingEvidence")
        .put("selectionSha256", evidence.selectionSha256()).put("originalMaterialSha256", hash(material));
    receipt.set("operationAnchor", evidence.anchor.deepCopy());
    receipt.put("useRef", evidence.use);
    ArrayNode fragmentReceipts = receipt.putArray("fragments");
    int factShape = writingShape(facts, N.arrayNode().add("bodyRef").add("role").add("technicalState"));
    int memberShape = writingShape(members, N.arrayNode().add("selectionRefs").add("unitRef").add("useRefs"));
    int sourceNumber = nextPosition + 1, bodyNumber = bodies.size() + 1;
    for (WritingFragment fragment : evidence.fragments) {
      String originalRef = deliveredWritingSource(originalSourceMap.path("sourceLocators"), fragment, useBodies, bodyByRef);
      if (originalRef != null) {
        fragmentReceipts.add(fragment.selection().deepCopy().put("sourceRef", originalRef)
            .put("bodyRef",useBodies.get(originalRef)).put("fileId",fragment.fileId()).put("reused",true));
        continue;
      }
      String bodyRef = null;
      for (JsonNode body : bodies) {
        if (fragment.language().equals(body.path("language").asText()) && fragment.text().equals(body.path("text").asText())) {
          bodyRef = body.path("bodyRef").asText();
          break;
        }
      }
      if (bodyRef == null) {
        do { bodyRef = "B" + bodyNumber++; } while (bodyByRef.containsKey(bodyRef));
        bodyByRef.put(bodyRef, bodies.addObject().put("bodyRef", bodyRef)
            .put("language", fragment.language()).put("text", fragment.text()));
      }
      String sourceRef;
      do { sourceRef = "S" + sourceNumber++; } while (!unitRefs.add(sourceRef));
      var fact = N.arrayNode().add(bodyRef)
          .add(standalone ? "SUPPLEMENTAL_SOURCE_CONTEXT" : "BACKEND_IMPLEMENTATION").add("CANDIDATE");
      var member = N.arrayNode().add(memberShape)
          .add(N.arrayNode().add(N.arrayNode()).add(sourceRef).add(N.arrayNode().add(evidence.use)))
          .add(nextPosition++);
      units.add(N.arrayNode().add(factShape).add(fact).add(N.arrayNode().add(member)));
      fragmentReceipts.add(fragment.selection().deepCopy().put("sourceRef", sourceRef)
          .put("bodyRef", bodyRef).put("fileId",fragment.fileId()).put("reused",false));
    }
    return model;
  }

  private static boolean containsWritingUse(JsonNode uses, String use) {
    for (JsonNode ref : uses) if (use.equals(ref.asText())) return true;
    return false;
  }

  private static String deliveredWritingSource(JsonNode locators, WritingFragment fragment,
      Map<String, String> useBodies, Map<String, ObjectNode> bodies) {
    var selected = fragment.selection();
    String match = null;
    for (JsonNode locator : locators) {
      var range = locator.path("range");
      String ref = locator.path("unitRef").asText();
      var body = bodies.get(useBodies.get(ref));
      if (body != null && selected.path("path").equals(locator.path("path"))
          && selected.path("fileSha256").equals(locator.path("sha256"))
          && selected.path("startOffsetUtf16").equals(range.path("startOffsetUtf16"))
          && selected.path("lengthUtf16").equals(range.path("lengthUtf16"))
          && fragment.text().equals(body.path("text").asText())) {
        if (match != null && !match.equals(ref)) throw invalid("WRITING_EVIDENCE_DELIVERED_RANGE_AMBIGUOUS");
        match = ref;
      }
    }
    return match;
  }

  private static JsonNode writingColumn(JsonNode shape, JsonNode values, String name) {
    for (int i = 0; i < shape.size(); i++) if (name.equals(shape.path(i).asText())) return values.path(i);
    return com.fasterxml.jackson.databind.node.MissingNode.getInstance();
  }

  private static int writingShape(ArrayNode shapes, ArrayNode wanted) {
    for (int i = 0; i < shapes.size(); i++) if (wanted.equals(shapes.get(i))) return i;
    shapes.add(wanted);
    return shapes.size() - 1;
  }


  /** Opaque schema presentation identities, never a directory of expected business answers. */
  public static Map<String,String> sourceScopePresentationIdentities(ArrayNode declarations,Set<String> selectedTasks) {
    Map<String,String> result=new LinkedHashMap<>();
    for(JsonNode row:declarations) {
      if(!row.isObject()||row.size()!=2||!row.has("sourceTaskRef")||!row.has("modelSchemaId")
          ||result.putIfAbsent(text(row,"sourceTaskRef"),text(row,"modelSchemaId"))!=null)
        throw invalid("SOURCE_SCOPE_PRESENTATION_IDENTITY_DIFFERS");
    }
    if(result.isEmpty()||(selectedTasks!=null&&!result.keySet().equals(selectedTasks)))
      throw invalid("SOURCE_SCOPE_PRESENTATION_COVERAGE_DIFFERS");
    return java.util.Collections.unmodifiableMap(result);
  }

  public static ArrayNode prepareSourceScopeIndependentReadingGoals(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,ObjectNode scopes,
      Map<String,ObjectNode> savedMaterialsByTask,Map<String,ObjectNode> restoredMaterialsByTask,
      ObjectNode model,ArrayNode presentationIdentities) {
    return prepareSourceScopeIndependentReadingGoals(handoff, scopes, savedMaterialsByTask,
        restoredMaterialsByTask, model, presentationIdentities, null);
  }

  public static ArrayNode prepareSourceScopeIndependentReadingGoals(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,ObjectNode scopes,
      Map<String,ObjectNode> savedMaterialsByTask,Map<String,ObjectNode> restoredMaterialsByTask,
      ObjectNode model,ArrayNode presentationIdentities, VerifiedWritingEvidence writingEvidence) {
    return prepareSourceScopeIndependentReadingGoals(handoff, scopes, savedMaterialsByTask,
        restoredMaterialsByTask, model, presentationIdentities, writingEvidence, null);
  }

  public static ArrayNode prepareSourceScopeIndependentReadingGoals(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode scopes,
      Map<String,ObjectNode> savedMaterialsByTask, Map<String,ObjectNode> restoredMaterialsByTask,
      ObjectNode model, ArrayNode presentationIdentities, VerifiedWritingEvidence writingEvidence, String focusQuestion) {
    Set<String> selected=new LinkedHashSet<>();
    for(JsonNode scope:scopes.path("scopes"))selected.add(text(scope,"anchorTaskRef"));
    for(JsonNode task:scopes.path("blockedTasks"))selected.add(text(task,"taskRef"));
    boolean standalone = OntologyRefinementMaterial.SOURCE_SCOPE_STANDALONE_RECIPE.equals(scopes.path("requestRecipe").asText());
    if (standalone && presentationIdentities != null) throw invalid("SOURCE_SCOPE_PRESENTATION_IDENTITY_DIFFERS");
    Map<String,String> identities=standalone ? Map.of() : sourceScopePresentationIdentities(presentationIdentities,selected);
    ReadingDrivenClaimContext context=readingDrivenClaimContext(handoff,scopes,handoff.directory(),handoff.sourcePacket(),handoff.provenance());
    ArrayNode goals=N.arrayNode();
    for(JsonNode scope:scopes.path("scopes")) {
      String owner=text(scope,"anchorTaskRef");
      if("BLOCKED".equals(scope.path("state").asText()))continue;
      ObjectNode saved=savedMaterialsByTask.get(owner);
      if(saved==null||context.ambiguousCaptures().contains(owner))throw invalid("PRECISE_READING_MATERIAL_UNAVAILABLE");
      var actual=authenticateClaimMaterial(owner,context.captures().get(owner),saved);
      if(actual.response().isEmpty()||!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract
          .isReadingDrivenSchema(actual.response().orElseThrow().schemaVersion()))throw invalid("PRECISE_READING_SOURCE_CONTRACT_DIFFERS");
      ReadingDrivenRestoredInput restored=readingDrivenRestoredInput(owner,saved,restoredMaterialsByTask.get(owner),true);
      String scopeRef=text(scope,"scopeRef"),task="scoped-live-read-"+OntologyPublicationSupport.sha256Hex((scopeRef+"\nREAD\n0").getBytes(StandardCharsets.UTF_8));
      String outputTask="precise-second-reading-"+OntologyPublicationSupport.sha256Hex(owner.getBytes(StandardCharsets.UTF_8));
      JsonNode selectedTask=null;
      for(JsonNode row:handoff.directory().path("tasks"))if(owner.equals(row.path("taskRef").asText())) {
        if(selectedTask!=null)throw invalid("SOURCE_SCOPE_SOURCE_OWNER_AMBIGUOUS");selectedTask=row;
      }
      if(selectedTask==null)throw invalid("SOURCE_SCOPE_SOURCE_OWNER_MISSING");
      JsonNode address=handoff.directory().path("sourceCheckpoints").path(text(selectedTask,"originCheckpointRef")).path("checkpoint").path("address");
      String sourceRun=AnalysisRunId.parse(address.path("runId").isObject()?address.at("/runId/value").asText():text(address,"runId")).value();
      ObjectNode first=object(saved,"response"),sourceRequest=object(object(saved,"preparedSnapshot"),"request");
      ObjectNode input=N.objectNode().put("schemaVersion","isolated-precise-second-reading-input");
      ObjectNode modelScope=input.putObject("scope").put("sourceRun",sourceRun).put("sourceTaskRef",owner);
      modelScope.set("entryIds",restored.modelEvidence().at("/task/entryIds").deepCopy());
      modelScope.set("useRefs",restored.modelEvidence().at("/task/useRefs").deepCopy());
      modelScope.put("outputTaskRef",outputTask);
      input.set("completeSourceMaterials",restored.modelEvidence());input.set("firstReadingAnswer",first);
      ObjectNode map=N.objectNode().put("nativeMemberReviewContract",OntologyRefinementMaterial.SOURCE_SCOPE_INDEPENDENT_READING_CONTRACT)
          .put("nativeReadingRepresentation",OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
      if (focusQuestion != null) map.put("focusQuestion", focusQuestion);
      if (standalone) map.put("requestRecipe", OntologyRefinementMaterial.SOURCE_SCOPE_STANDALONE_RECIPE);
      ObjectNode authority=map.putObject("preciseReadingAuthority").put("materialTaskRef",owner)
          .put("modelEvidenceSha256",hash(restored.modelEvidence())).put("firstReadingAnswerSha256",hash(first))
          .put("sourceOwnerRunId",sourceRun).put("sourceProjectionRule",restored.sourceProjectionRule())
          .put("privateMaterialOutcomeSha256",context.captures().get(owner).path("privateOutcomeSha256").asText())
          .put("preparedMaterialSha256",context.captures().get(owner).path("preparedSha256").asText());
      if (!standalone) authority.put("sourceSystemInstructions",text(sourceRequest,"systemInstructions")).put("modelSchemaId",identities.get(owner));
      authority.set("sourceOutputSchema",asObject(JSON.parseCanonical(ImmutableBytes.copyOf(decode(sourceRequest,"outputSchemaBase64")))));
      if (writingEvidence != null) {
        ObjectNode enhanced = appendWritingEvidence(restored.modelEvidence(), saved.at("/preparedSnapshot/sourceMap"),
            writingEvidence, authority, standalone);
        input.set("completeSourceMaterials", enhanced);
        authority.put("modelEvidenceSha256", hash(enhanced));
      }
      ObjectNode binding=map.putObject("scopedReadingTask").put("protocolVersion","issue-guided-native-review")
          .put("taskKey",task).put("stage","READ").put("scopeRef",scopeRef);
      binding.putArray("scopeTaskRefs").add(owner);binding.set("modelConfiguration",model.deepCopy());
      OntologyRefinementMaterial.prepareScopedLive("READ",input,map);
      ObjectNode goal=goals.addObject().put("scopeRef",scopeRef).put("initialStage","READ").putNull("stableIdentity").put("nextRound",1);
      goal.set("input",input);goal.set("sourceMap",map);
    }
    return goals;
  }

  /** Retained only by the operation that authenticated the same parent handoff and prepared these goals. */
  public static final class PreparedStandaloneSourceScope {
    private final OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff;
    private final OntologyNativeReadingHandoff.VerifiedTaskGraph graph;
    private final ObjectNode scopes;
    private final ArrayNode goals;

    private PreparedStandaloneSourceScope(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
        OntologyNativeReadingHandoff.VerifiedTaskGraph graph, ObjectNode scopes, ArrayNode goals) {
      this.handoff = handoff;
      this.graph = graph;
      this.scopes = scopes;
      this.goals = goals;
    }

    public ObjectNode scopes() { return scopes.deepCopy(); }
    public ArrayNode goals() { return goals.deepCopy(); }
  }

  public static PreparedStandaloneSourceScope prepareStandaloneSourceScope(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      Set<String> selectedTasks, Map<String, ObjectNode> savedMaterials, Map<String, ObjectNode> restoredMaterials,
      ObjectNode model, VerifiedWritingEvidence writingEvidence, String focusQuestion) {
    ObjectNode scopes = sourceScopeIndependentReadingScopes(handoff, graph, selectedTasks, writingEvidence, focusQuestion, true);
    return new PreparedStandaloneSourceScope(handoff, graph, scopes,
        prepareSourceScopeIndependentReadingGoals(handoff, scopes, savedMaterials, restoredMaterials, model,
            null, writingEvidence, focusQuestion));
  }

  public static ArrayNode preparePreciseSecondReadingGoals(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,ObjectNode scopes,
      Map<String,ObjectNode> savedMaterialsByTask,Map<String,ObjectNode> restoredMaterialsByTask,ObjectNode model) {
    ReadingDrivenClaimContext context=readingDrivenClaimContext(handoff,scopes,handoff.directory(),handoff.sourcePacket(),handoff.provenance());
    ArrayNode goals=N.arrayNode();
    for(JsonNode scope:scopes.path("scopes")) {
      String owner=text(scope,"anchorTaskRef");
      if("BLOCKED".equals(scope.path("state").asText()))continue;
      ObjectNode saved=savedMaterialsByTask.get(owner);
      if(saved==null||context.ambiguousCaptures().contains(owner))throw invalid("PRECISE_READING_MATERIAL_UNAVAILABLE");
      var actual=authenticateClaimMaterial(owner,context.captures().get(owner),saved);
      if(actual.response().isEmpty()||!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract
          .isReadingDrivenSchema(actual.response().orElseThrow().schemaVersion()))throw invalid("PRECISE_READING_SOURCE_CONTRACT_DIFFERS");
      ReadingDrivenRestoredInput restored=readingDrivenRestoredInput(owner,saved,restoredMaterialsByTask.get(owner),true);
      String scopeRef=text(scope,"scopeRef");
      String task="scoped-live-read-"+OntologyPublicationSupport.sha256Hex((scopeRef+"\nREAD\n0").getBytes(StandardCharsets.UTF_8));
      ObjectNode first=object(saved,"response"),input=N.objectNode().put("schemaVersion",OntologyRefinementMaterial.PRECISE_SECOND_READING_CONTRACT)
          .put("taskRef",task).put("scopeRef",scopeRef).put("sourceBasis",handoff.basis().snapshotId().value());
      input.set("evidenceMaterial",restored.modelEvidence());input.set("firstReadingAnswer",first);
      ObjectNode map=N.objectNode().put("nativeMemberReviewContract",OntologyRefinementMaterial.PRECISE_SECOND_READING_CONTRACT)
          .put("nativeReadingRepresentation",OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
      ObjectNode authority=map.putObject("preciseReadingAuthority").put("materialTaskRef",owner)
          .put("modelEvidenceSha256",hash(restored.modelEvidence())).put("firstReadingAnswerSha256",hash(first))
          .put("sourceProjectionRule",restored.sourceProjectionRule())
          .put("privateMaterialOutcomeSha256",context.captures().get(owner).path("privateOutcomeSha256").asText())
          .put("preparedMaterialSha256",context.captures().get(owner).path("preparedSha256").asText());
      ArrayNode sources=authority.putArray("sourceRefs"),uses=authority.putArray("useRefs"),refs=authority.putArray("validReferenceCatalog");
      Set<String> seen=new LinkedHashSet<>();for(JsonNode unit:restored.material().path("sourceUnits"))
        if(seen.add(text(unit,"unitRef")))sources.add(text(unit,"unitRef"));
      seen.clear();for(JsonNode use:restored.material().path("uses"))if(seen.add(text(use,"useRef")))uses.add(text(use,"useRef"));
      Set<String> referenceKeys=new LinkedHashSet<>();
      var current=actual.response().orElseThrow();
      for(var ref:org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.completeRecordDirectory(current))
        if(referenceKeys.add(hash(ref.toJson())))refs.add(ref.toJson());
      for(JsonNode prior:restored.material().path("taskPrerequisites")) {
        var kind=org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.valueOf(text(prior,"kind"));
        for(var ref:org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.completeRecordDirectory(
            text(prior,"taskRef"),kind,object((ObjectNode)prior,"response"),prior.path("schemaVersion").asText(null)))
          if(referenceKeys.add(hash(ref.toJson())))refs.add(ref.toJson());
      }
      ObjectNode binding=map.putObject("scopedReadingTask").put("protocolVersion","issue-guided-native-review")
          .put("taskKey",task).put("stage","READ").put("scopeRef",scopeRef);
      binding.putArray("scopeTaskRefs").add(owner);binding.set("modelConfiguration",model.deepCopy());
      OntologyRefinementMaterial.prepareScopedLive("READ",input,map);
      ObjectNode goal=goals.addObject().put("scopeRef",scopeRef).put("initialStage","READ").putNull("stableIdentity").put("nextRound",1);
      goal.set("input",input);goal.set("sourceMap",map);
    }
    return goals;
  }

  /** Independent results are exposed separately, including an empty answer or incomplete pair. */
  private static ArrayNode preciseCandidateViews(ArrayNode goals,ArrayNode sessions) {
    Map<String,ObjectNode> indexed=index(sessions,"sessionRef");ArrayNode result=N.arrayNode();
    for(JsonNode goal:goals) {
      ObjectNode row=result.addObject().put("scopeRef",goal.path("scopeRef").asText())
          .put("sourceTaskRef",goal.at("/sourceMap/preciseReadingAuthority/materialTaskRef").asText()).put("adoption","NOT_APPLIED");
      JsonNode focusQuestion = goal.at("/sourceMap/focusQuestion");
      if (focusQuestion.isTextual()) row.put("focusQuestionSha256", focusQuestionSha256(focusQuestion.textValue()));
      JsonNode session=indexed.get(goal.path("scopeRef").asText());Set<String> stages=new HashSet<>();
      if(session!=null)for(JsonNode reading:session.path("readings")) {
        String stage=reading.at("/outcome/metadata/sourceMap/scopedReadingTask/stage").asText();
        if(!Set.of("READ","CHECK").contains(stage)||!stages.add(stage))throw invalid("PRECISE_READING_DUPLICATE_STAGE");
        ObjectNode candidate=object((ObjectNode)reading.path("outcome"),"response");
        ObjectNode side=row.putObject(stage.equals("READ")?"reading":"independentReading")
            .put("taskRef",reading.at("/outcome/taskKey").asText()).put("responseSha256",hash(candidate));
        if(OntologyRefinementMaterial.usesSourceScopeIndependentReading(goal.path("sourceMap")))
          side.put("outputTaskRef",text(candidate,"taskRef"));
        side.set("candidate",candidate.deepCopy());
      }
      row.put("pairState",stages.size()==2?"TWO_INDEPENDENT_CANDIDATES":"INCOMPLETE");
    }
    return result;
  }

  private static boolean preciseCandidateBinding(JsonNode binding) {
    return (OntologyRefinementMaterial.PRECISE_SECOND_READING_CONTRACT.equals(binding.path("preciseReadingContract").asText())
        && "ontology-precise-second-reading-candidates".equals(binding.path("recipeVersion").asText()))
        || (OntologyRefinementMaterial.SOURCE_SCOPE_INDEPENDENT_READING_CONTRACT.equals(binding.path("preciseReadingContract").asText())
        && "ontology-source-scope-candidate-results".equals(binding.path("recipeVersion").asText()));
  }

  private static ReadingDrivenRestoredInput readingDrivenRestoredInput(String task, ObjectNode saved, ObjectNode restored,
      boolean savedModel) {
    ObjectNode snapshot = object(saved, "preparedSnapshot"), map = object(snapshot, "sourceMap");
    ObjectNode actual = asObject(JSON.parseCanonical(ImmutableBytes.copyOf(decode(object(snapshot, "request"), "untrustedInputBase64"))));
    boolean projected = map.has("readingProjectionReceipt");
    if (projected && restored == null) throw invalid("READING_DRIVEN_MATERIAL_RESTORATION_REQUIRED");
    ObjectNode material = restored == null ? actual : restored;
    if (!task.equals(material.at("/task/taskRef").asText())
        || !saved.path("kind").equals(material.at("/task/kind"))
        || (projected ? !hash(material).equals(map.at("/readingProjectionReceipt/validationBasisSha256").asText())
            : !JSON.encodeCanonical(actual).equals(JSON.encodeCanonical(material))))
      throw invalid("READING_DRIVEN_MATERIAL_RESTORATION_DRIFT");
    if (!savedModel) return new ReadingDrivenRestoredInput(material, null, null);
    ObjectNode receipt = object(map, projected ? "readingProjectionReceipt" : "projectionReceipt");
    String rule = text(receipt, "ruleVersion");
    if (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.supportsScopedProjectionRule(rule)
        || !task.equals(receipt.path("taskRef").asText())
        || !hash(receipt).equals(map.path(projected ? "readingProjectionReceiptSha256" : "projectionReceiptSha256").asText())
        || projected && (!hash(actual).equals(receipt.path("modelEvidenceSha256").asText())
            || !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.isScopedReadingProjection(rule))
        || !projected && !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1.equals(rule))
      throw invalid("READING_DRIVEN_MODEL_REPRESENTATION_DRIFT");
    return new ReadingDrivenRestoredInput(material, actual, rule);
  }

  private static boolean ordinarySavedModelRepresentation(String representation) {
    if (representation == null) return false;
    if (!OntologyRefinementMaterial.supportsOrdinaryInputRepresentation(representation))
      throw invalid("READING_DRIVEN_INPUT_REPRESENTATION_INVALID");
    return true;
  }

  private static void validateOrdinaryNativeRecords(ArrayNode selected, Map<String, ObjectNode> registered,
      ObjectNode packet, ObjectNode saved) {
    String task = text(saved, "taskRef");
    var kind = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.valueOf(text(saved, "kind"));
    Set<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef> actualRecords = Set.copyOf(
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites.completeRecordDirectory(
            task, kind, object(saved, "response"),
            org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract.readingDrivenSchemaId(kind)));
    for (JsonNode row : selected) {
      ObjectNode original = registered.get(row.path("recordRef").asText()), address = object(original, "nativeRef");
      var nativeRef = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef(
          text(address, "taskRef"), text(address, "category"), text(address, "path"));
      if (!row.path("category").asText().equals(nativeRef.category())
          || !actualRecords.contains(nativeRef) || !row.path("nativeRef").equals(address)
          || !nativeRef.taskRef().equals(task)
          || !nativeRef.taskRef().equals(packet.path("recordSourceTasks").path(row.path("recordRef").asText()).asText())
          || !row.path("value").equals(original.path("nativeValue"))
          || !row.path("value").equals(saved.path("response").at(nativeRef.path()))
          || !hash(row.path("value")).equals(original.path("nativeValueSha256").asText()))
        throw invalid("READING_DRIVEN_NATIVE_RECORD_BINDING_DRIFT");
    }
  }

  /** Known source unavailability is a zero-start disposition, never a fabricated model opinion. */
  private static ObjectNode blockedReadingDrivenClaimGoal(
      ReadingDrivenClaimContext context, ObjectNode menu, ReadingDrivenClaimMaterial captured, ObjectNode model, String reason) {
    String scope = text(menu, "scopeRef");
    ObjectNode goal = N.objectNode().put("scopeRef", scope).put("initialStage", "BLOCKED")
        .put("blockReason", reason).putNull("stableIdentity").put("nextRound", 1);
    ObjectNode input = goal.putObject("input").put("schemaVersion", OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT)
        .put("taskRef", scope + ":read").put("scopeRef", scope).put("sourceBasis", context.basis());
    input.set("records", claimReviewRecords(context.records(), menu, N.objectNode(), null));
    ArrayNode questions = input.putArray("questions");
    for (JsonNode declared : menu.path("questions")) {
      ObjectNode question = questions.addObject().put("questionRef", "existing-claim:" + hash(declared))
          .put("questionKind", "MODEL_RECORD").put("scopeRef", scope);
      for (String field : List.of("targetRefs", "reviewedFields", "operationRefs")) question.set(field, declared.path(field).deepCopy());
    }
    input.putObject("providedEvidence");
    ObjectNode map = goal.putObject("sourceMap").put("nativeMemberReviewContract", OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT)
        .put("nativeReadingRepresentation", OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
    ObjectNode task = map.putObject("scopedReadingTask").put("protocolVersion", "issue-guided-native-review")
        .put("taskKey", input.path("taskRef").asText()).put("stage", "READ").put("scopeRef", scope);
    task.putArray("scopeTaskRefs").add(text(menu, "materialTaskRef"));
    task.set("modelConfiguration", model.deepCopy());
    map.set("nativeHandoff", context.handoffProof().deepCopy());
    ObjectNode authority = map.putObject("existingClaimAuthority").put("questionMenuSha256", hash(menu));
    if (captured != null) authority.put("privateMaterialOutcomeSha256", captured.outcomeSha256()).put("preparedMaterialSha256", captured.preparedSha256());
    return goal;
  }

  private static org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome authenticateClaimMaterial(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode menu, ObjectNode savedMaterial) {
    String task = text(menu, "materialTaskRef"); JsonNode expected = null;
    for (JsonNode checkpoint : handoff.provenance().path("captureReceipts")) for (JsonNode chunk : checkpoint)
      for (JsonNode row : chunk.at("/prepared/matched")) if (task.equals(row.path("taskRef").asText())) {
        if (expected != null && !expected.equals(row)) throw invalid("EXISTING_CLAIM_MATERIAL_AMBIGUOUS");
        expected = row;
      }
    return authenticateClaimMaterial(task, expected, savedMaterial);
  }

  private static org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome authenticateClaimMaterial(
      String task, JsonNode expected, ObjectNode savedMaterial) {
    var actual = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.fromJson(savedMaterial);
    ObjectNode snapshot = actual.preparedSnapshot();
    if (expected == null || snapshot == null || !task.equals(actual.taskRef())
        || !hash(savedMaterial).equals(expected.path("privateOutcomeSha256").asText())
        || !hash(snapshot).equals(expected.path("preparedSha256").asText()))
      throw invalid("EXISTING_CLAIM_MATERIAL_CAPTURE_DRIFT");
    return actual;
  }

  /** Current callers supply their real view; fresh callers retain only the original native values. */
  private static ArrayNode claimReviewRecords(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      ObjectNode menu, ObjectNode packet, ObjectNode currentView) {
    Map<String, ObjectNode> registered = index(array(handoff.directory(), "records"), "recordRef");
    return claimReviewRecords(registered, menu, packet, currentView);
  }

  private static ArrayNode claimReviewRecords(Map<String, ObjectNode> registered,
      ObjectNode menu, ObjectNode packet, ObjectNode currentView) {
    return claimReviewRecords(registered, menu, packet, currentView, false);
  }

  private static ArrayNode claimReviewRecords(Map<String, ObjectNode> registered,
      ObjectNode menu, ObjectNode packet, ObjectNode currentView, boolean nativeRefs) {
    ObjectNode recordTasks = packet.putObject("recordSourceTasks");
    Set<String> included = new LinkedHashSet<>();
    for (JsonNode question : array(menu, "questions")) for (JsonNode ref : question.path("targetRefs")) included.add(ref.asText());
    for (JsonNode question : array(menu, "questions")) for (JsonNode ref : question.path("operationRefs")) included.add(ref.asText());
    ArrayNode records = N.arrayNode();
    for (String ref : included) {
      ObjectNode original = registered.get(ref); if (original == null) throw invalid("EXISTING_CLAIM_TARGET_NOT_REGISTERED");
      ObjectNode row = records.addObject().put("recordRef", ref).put("category", text(original, "category"));
      JsonNode current = currentView == null ? N.missingNode() : currentView.at("/nativeCorrections/currentDefinitions").path(ref);
      row.set("value", (current.isObject() ? current : original.path("nativeValue")).deepCopy());
      if (nativeRefs) row.set("nativeRef", object(original, "nativeRef").deepCopy());
      recordTasks.put(ref, original.at("/nativeRef/taskRef").asText());
    }
    return records;
  }

  /** Operation-local authority for current values; it cannot be supplied to the Publisher as a new result. */
  public static final class NativeCurrentCorrectionContext {
    private final VerifiedNativeReviews source;
    private final ArrayNode goals;
    private final ObjectNode proof;
    private final Map<String,String> owners;
    private final boolean appendReviews;
    private final List<String> inheritedScopes;
    private final List<String> operationTargets;
    private NativeCurrentCorrectionContext(VerifiedNativeReviews source,ArrayNode goals,ObjectNode proof,Map<String,String> owners) {
      this(source,goals,proof,owners,false,List.of());
    }
    private NativeCurrentCorrectionContext(VerifiedNativeReviews source,ArrayNode goals,ObjectNode proof,Map<String,String> owners,
        boolean appendReviews,List<String> inheritedScopes) {
      this(source,goals,proof,owners,appendReviews,inheritedScopes,source.correctionSeeds);
    }
    private NativeCurrentCorrectionContext(VerifiedNativeReviews source,ArrayNode goals,ObjectNode proof,Map<String,String> owners,
        boolean appendReviews,List<String> inheritedScopes,List<String> operationTargets) {
      this.source=source;this.goals=goals;this.proof=proof;this.owners=Map.copyOf(owners);
      this.appendReviews=appendReviews;this.inheritedScopes=List.copyOf(inheritedScopes);this.operationTargets=List.copyOf(operationTargets);
    }
    private VerifiedNativeReviews operationSource() {
      return operationTargets.equals(source.correctionSeeds)?source:new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,
          source.binding,source.original,source.graph,source.goalsSha256,operationTargets,source.retainedProtection);
    }
    /** Explicit new correction contract; historical goals keep their exact rules. */
    public NativeCurrentCorrectionContext withExpressionRepairContract(String contract) {
      if(!OntologyRecordCorrectionPolicy.NATIVE_EXPRESSION_WITH_KNOWN_ISSUES.equals(contract)
          || !source.goalsSha256.equals(hash(goals)))throw invalid("NATIVE_EXPRESSION_REPAIR_CONTRACT_INVALID");
      ArrayNode next=goals.deepCopy();
      for(JsonNode goal:next)object(asObject(goal),"sourceMap").put("nativeExpressionRepairContract",contract);
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,
          source.original,source.graph,hash(next),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,next,proof,owners,appendReviews,inheritedScopes,operationTargets);
    }
    /** New operation-local permission; historical goals never inherit the new contract. */
    public NativeCurrentCorrectionContext withLocalCallStateRepairContract(String contract) {
      boolean withOperand=OntologyRecordCorrectionPolicy.NATIVE_LOCAL_CALL_STATE_WITH_SOURCE_OPERAND.equals(contract);
      if(contract==null || !Set.of(OntologyRecordCorrectionPolicy.NATIVE_LOCAL_CALL_STATE,
          OntologyRecordCorrectionPolicy.NATIVE_LOCAL_CALL_STATE_WITH_SOURCE_OPERAND).contains(contract) || appendReviews
          || source.handoff==null || !source.goalsSha256.equals(hash(goals)) || operationTargets.isEmpty()
          || new HashSet<>(operationTargets).size()!=operationTargets.size())
        throw invalid("NATIVE_LOCAL_CALL_STATE_REPAIR_INVALID");
      ObjectNode directory=source.handoff.directory();String directorySha=hash(directory);
      Map<String,ObjectNode> tasks=index(array(directory,"tasks"),"taskRef");
      ArrayNode next=goals.deepCopy();Map<String,ObjectNode> primary=nativeCorrectionGoalOwners(next);
      Set<ObjectNode> marked=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
      for(String ref:operationTargets) {
        ObjectNode group=primary.get(ref);if(group==null)throw invalid("NATIVE_LOCAL_CALL_STATE_REPAIR_INVALID");
        ObjectNode selected=index(array(object(group,"input"),"records"),"recordRef").get(ref);
        if(selected==null || !nativeLocalCallStateIssue(selected))throw invalid("NATIVE_LOCAL_CALL_STATE_REPAIR_INVALID");
        String task=selected.at("/value/nativeRef/taskRef").asText();ObjectNode owner=tasks.get(task);
        ObjectNode map=object(group,"sourceMap");
        if(owner==null || !"BUSINESS_BINDING".equals(owner.path("kind").asText())
            || !directorySha.equals(map.at("/nativeHandoff/directorySha256").asText())
            || map.has("nativeExpressionRepairContract"))throw invalid("NATIVE_LOCAL_CALL_STATE_REPAIR_INVALID");
        JsonNode prior=map.path("nativeLocalCallStateRepairOwner");
        if(marked.contains(group) && !task.equals(prior.path("taskRef").asText()))
          throw invalid("NATIVE_LOCAL_CALL_STATE_REPAIR_INVALID");
        map.put("nativeLocalCallStateRepairContract",contract);
        map.putObject("nativeLocalCallStateRepairOwner").put("taskRef",task).put("kind","BUSINESS_BINDING")
            .put("directorySha256",directorySha);marked.add(group);
        if(withOperand)map.withObject("nativeLocalCallStateOperandIssues").set(ref,
            localCallStateOperandIssue(ref,object(object(selected,"value"),"definition")));
      }
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,
          source.original,source.graph,hash(next),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,next,proof,owners,appendReviews,inheritedScopes,operationTargets);
    }

    /** A rejected but authenticated afterimage may identify an unchanged input for another repair. */
    private ObjectNode localCallStateOperandIssue(String ref,ObjectNode current) {
      ObjectNode found=null;
      for(JsonNode session:source.authenticatedCorrectionSessions) {
        ArrayNode readings=array(asObject(session),"readings");
        if(readings.size()%2!=0)throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_PAIR_INVALID");
        for(int at=0;at<readings.size();at+=2) {
          ObjectNode proposalRow=asObject(readings.get(at)),checkRow=asObject(readings.get(at+1));
          ObjectNode proposal=object(proposalRow,"outcome"),map=object(object(proposal,"metadata"),"sourceMap");
          JsonNode rawPolicy=map.path("nativeRepairPolicy");
          if(!ref.equals(rawPolicy.path("recordRef").asText()))continue;
          if(!OntologyRecordCorrectionPolicy.nativeLocalCallStateRepair(rawPolicy))
            throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_PAIR_INVALID");
          ObjectNode wire=asObject(rawPolicy);
          ObjectNode base=asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(proposal,"request"),"inputBase64"))));
          if(base.has("programRefs"))base=OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(base,map);
          NativeRepairPair pair=readNativeRepairPair(base,wire,"nativeRepairPolicy",proposalRow,checkRow);
          ObjectNode before=object(index(array(pair.input(),"records"),"recordRef").get(ref),"value");
          ArrayNode atoms=OntologyRefinementMaterial.scopedLiveAtoms(pair.response());
          if(atoms.size()!=1)throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_PAIR_INVALID");
          JsonNode statement=atoms.get(0).at("/value/statement");
          if(!"NATIVE_REPAIR".equals(statement.path("kind").asText()) || !ref.equals(statement.path("targetRef").asText()))
            throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_PAIR_INVALID");
          ObjectNode after=OntologyRecordCorrectionPolicy.reopenNativeRepair(wire)
              .applyWithSources(before,object(asObject(statement),"changes"),pair.input());
          ObjectNode whole=object(pair.verdicts(),"recordReview");
          if(!ref.equals(whole.path("recordRef").asText()) || !hash(after).equals(whole.path("valueSha256").asText())
              || !safeLiveStatement(whole))throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_PAIR_INVALID");
          ArrayNode issues=array(whole,"remainingIssues");
          for(int i=0;i<issues.size();i++) {
            JsonNode issue=issues.get(i);String path=issue.path("fieldPath").asText();
            if(!path.equals("/expression/operands") && !OntologyRecordCorrectionPolicy.nativeOperandPath("measures",path,false)
                && !OntologyRecordCorrectionPolicy.nativeOperandPath("measures",path,true))continue;
            String operand=nativeUnchangedOperandIssueSlot(before,after,current,issue);
            if(found!=null)throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_PAIR_AMBIGUOUS");
            found=N.objectNode().put("recordRef",ref).put("currentPreimageSha256",hash(current))
                .put("operandPath",operand).put("operandSha256",hash(current.at(operand)))
                .put("sourceRun",text(source.binding,"evidenceRunId"))
                .put("proposalTaskRef",text(pair.proposal(),"taskKey")).put("checkTaskRef",text(pair.check(),"taskKey"))
                .put("proposalRawSha256",hash(decode(object(proposalRow,"raw"),"capturedUtf8Base64")))
                .put("checkRawSha256",hash(decode(object(checkRow,"raw"),"capturedUtf8Base64")))
                .put("checkResponseSha256",hash(pair.check().path("response")))
                .put("issuePointer","/recordReview/remainingIssues/"+i);
            found.set("diagnostic",issue.deepCopy());
          }
        }
      }
      if(found==null)throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_PAIR_MISSING");
      return found;
    }
    /** Selects only new MEMBER READs. Historical saved proposals and CORRECT retain their contract. */
    public NativeCurrentCorrectionContext withMemberReviewContract(String contract) {
      if(contract==null)return this;
      if(!appendReviews)throw invalid("NATIVE_MEMBER_CONTRACT_REQUIRES_NEW_REVIEW");
      ArrayNode next=prepareNativeMemberReviewGoals(goals,source.handoff,source.view,contract);
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,
          source.original,source.graph,hash(next),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,next,proof,owners,appendReviews,inheritedScopes,operationTargets);
    }

    /** Read-only current claims. The saved material is checked against the typed handoff's capture receipt. */
    public NativeCurrentCorrectionContext withExistingClaimReview(ObjectNode menu, ObjectNode savedMaterial, ObjectNode model) {
      return withClaimReview(menu, savedMaterial, model, false, false);
    }

    /** The program-material protocol uses the same authenticated capture and current preimage. */
    public NativeCurrentCorrectionContext withProgramMaterialReview(ObjectNode menu, ObjectNode savedMaterial, ObjectNode model) {
      return withClaimReview(menu, savedMaterial, model, true, false);
    }

    /** Two ordinary opinions retain the authenticated model values and cannot authorize correction. */
    public NativeCurrentCorrectionContext withReadingDrivenClaimReview(ObjectNode menu, ObjectNode savedMaterial, ObjectNode model) {
      return withClaimReview(menu, savedMaterial, model, false, true);
    }

    private NativeCurrentCorrectionContext withClaimReview(ObjectNode menu, ObjectNode savedMaterial, ObjectNode model,
        boolean programMaterial, boolean readingDriven) {
      if (!source.goalsSha256.equals(hash(goals))) throw invalid("EXISTING_CLAIM_CURRENT_CONTEXT_DRIFT");
      var actual = authenticateClaimMaterial(source.handoff, menu, savedMaterial);
      ObjectNode snapshot = actual.preparedSnapshot();
      ObjectNode material = asObject(JSON.parseCanonical(ImmutableBytes.copyOf(decode(object(snapshot, "request"), "untrustedInputBase64"))));
      ObjectNode packet = source.handoff.sourcePacket();
      Set<String> targets = new LinkedHashSet<>();
      for (JsonNode question : array(menu, "questions")) for (JsonNode ref : question.path("targetRefs")) targets.add(ref.asText());
      ArrayNode records = claimReviewRecords(source.handoff, menu, packet, source.view);
      ArrayNode next = readingDriven
          ? OntologyRefinementMaterial.prepareReadingDrivenClaimReviewGoals(records, packet, material, menu, model, source.handoff.basis().snapshotId().value())
          : programMaterial
          ? OntologyRefinementMaterial.prepareProgramMaterialReviewGoals(records, packet, material, menu, model, source.handoff.basis().snapshotId().value(), material)
          : OntologyRefinementMaterial.prepareExistingClaimReviewGoals(records, packet, material, menu, model, source.handoff.basis().snapshotId().value());
      for (JsonNode goal : next) {
        ObjectNode map = object(asObject(goal), "sourceMap");
        if (programMaterial) {
          ObjectNode replay = object(asObject(goal), "input").deepCopy();
          ObjectNode preparation = OntologyRefinementMaterial.prepareProgramMaterial(replay, material);
          if (!replay.equals(goal.path("input")) || !preparation.equals(map.path("programMaterialPreparation")))
            throw invalid("PROGRAM_MATERIAL_PREPARATION_DRIFT");
        }
        map.putObject("existingClaimAuthority").put("currentSourceProofSha256", hash(proof))
            .put("privateMaterialOutcomeSha256", hash(savedMaterial)).put("preparedMaterialSha256", hash(snapshot))
            .put("questionMenuSha256", hash(menu));
      }
      var prepared = new VerifiedNativeReviews(source.handoff, source.view, source.scopePlan, source.report, source.binding,
          source.original, source.graph, hash(next), source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared, next, proof, owners, false, List.of(), List.copyOf(targets));
    }
    public NativeCurrentCorrectionContext restrictCorrectionTargets(List<String> selected) {
      if(selected==null || selected.isEmpty() || !source.correctionSeeds.containsAll(selected)
          || new HashSet<>(selected).size()!=selected.size())throw invalid("NATIVE_CURRENT_SELECTION_OUTSIDE_PARENT");
      return new NativeCurrentCorrectionContext(source,goals,proof,owners,appendReviews,inheritedScopes,selected);
    }
    /** Registers explicit questions against authenticated current values, without issuing Member acceptance. */
    public NativeCurrentCorrectionContext withDeclaredCurrentRepairQuestions(ObjectNode fullScopes,ArrayNode fullGoals,ObjectNode declaration) {
      requireFields(declaration,Set.of("schemaVersion","sourceRun","sourceCatalogSha256","sourceBasisKey","questions"));
      if(!"ontology-declared-current-record-repairs".equals(text(declaration,"schemaVersion"))
          || appendReviews || !source.goalsSha256.equals(hash(goals))
          || !proof.path("sourceRun").equals(declaration.path("sourceRun"))
          || !proof.at("/catalogRef/sha256/value").equals(declaration.path("sourceCatalogSha256"))
          || !source.handoff.directory().path("sourceKey").equals(declaration.path("sourceBasisKey"))
          || array(declaration,"questions").isEmpty())throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_DIFFERS");
      ObjectNode directory=source.handoff.directory(),packet=source.handoff.sourcePacket(),provenance=source.handoff.provenance();
      Map<String,ObjectNode> originals=index(array(directory,"records"),"recordRef"),supplied=index(fullGoals,"scopeRef");
      Map<String,ObjectNode> packetUnits=index(array(packet,"codeUnits"),"unitRef"),packetBodies=index(array(packet,"sourceUnits"),"sourceRef");
      List<String> targets=new ArrayList<>();Set<String> seen=new HashSet<>();
      for(JsonNode value:array(declaration,"questions")) {
        ObjectNode question=asObject(value);requireFields(question,Set.of("recordRef","nativeValueSha256","reason","repairDiagnostics","sourceUnitRefs","lockedContextRefs"));
        String ref=text(question,"recordRef");ObjectNode original=originals.get(ref);
        if(!seen.add(ref) || original==null || !"DECLARED_REVIEW_QUESTION".equals(text(question,"reason"))
            || !hash(currentNativeValue(ref)).equals(text(question,"nativeValueSha256"))
            || !provenance.path("taskAuthentication").path(original.at("/nativeRef/taskRef").asText()).path("readable").asBoolean()
            || array(question,"repairDiagnostics").isEmpty())throw invalid("NATIVE_DECLARED_REPAIR_TARGET_INVALID");
        for(JsonNode diagnosis:question.path("repairDiagnostics")) {
          ObjectNode row=asObject(diagnosis);Set<String> fields=new HashSet<>(Set.of("fieldPath","text","author","problemCode"));
          if(row.has("operationRefs"))fields.add("operationRefs");requireFields(row,fields);
          String path=text(row,"fieldPath");
          if(!path.startsWith("/") || currentNativeValue(ref).at(path).isMissingNode()
              || !"SOURCE_REVIEW_QUESTION".equals(text(row,"author")) || text(row,"text").length()>4000)
            throw invalid("NATIVE_DECLARED_REPAIR_QUESTION_INVALID");
          text(row,"problemCode");
        }
        Set<String> units=new HashSet<>();for(JsonNode unit:array(question,"sourceUnitRefs"))
          if(!unit.isTextual() || !units.add(unit.asText()) || !packetUnits.containsKey(unit.asText()))throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_INVALID");
        if(units.isEmpty())throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_INVALID");
        Set<String> locked=new HashSet<>();for(JsonNode context:array(question,"lockedContextRefs"))
          if(!context.isTextual() || ref.equals(context.asText()) || !locked.add(context.asText()) || !originals.containsKey(context.asText()))
            throw invalid("NATIVE_DECLARED_REPAIR_CONTEXT_INVALID");
        targets.add(ref);
      }
      ObjectNode selected=selectExactMemberReviewScopes(fullScopes,targets);
      Set<String> oldPrimary=new HashSet<>();for(JsonNode scope:source.scopePlan.path("scopes"))for(String role:List.of("primaryRecordRefs","auxiliaryPrimaryRecordRefs"))
        for(JsonNode ref:scope.path(role))oldPrimary.add(ref.asText());
      List<String> additions=targets.stream().filter(ref->!oldPrimary.contains(ref)).toList();
      ObjectNode scopes=additions.isEmpty()?source.scopePlan.deepCopy():mergeAdditionalMemberReviewScopes(source.scopePlan,fullScopes,additions);
      ArrayNode next=goals.deepCopy();Map<String,ObjectNode> registered=index(next,"scopeRef");
      for(JsonNode group:next)object(asObject(group),"sourceMap").remove("nativeDeclaredCurrentRepairQuestions");
      for(JsonNode scope:selected.path("scopes")) {
        String scopeRef=text(scope,"scopeRef");ObjectNode suppliedGroup=supplied.get(scopeRef);
        if(suppliedGroup==null)throw invalid("NATIVE_DECLARED_REPAIR_SCOPE_MISSING");
        verifyDeclaredCurrentRepairGroup(suppliedGroup,directory,packet,provenance,source.handoff);
        ObjectNode group=registered.get(scopeRef);
        if(group==null) {group=suppliedGroup.deepCopy();next.add(group);registered.put(scopeRef,group);}
        Map<String,ObjectNode> records=index(array(object(group,"input"),"records"),"recordRef");
        for(JsonNode ref:scope.path("primaryRecordRefs")) {
          if(!records.containsKey(ref.asText()))throw invalid("NATIVE_DECLARED_REPAIR_SCOPE_CONTEXT_DIFFERS");
          boolean owns=false;for(JsonNode question:group.at("/input/questions"))owns|=containsText(question.path("targetRefs"),ref.asText());
          if(!owns)for(JsonNode question:suppliedGroup.at("/input/questions"))if(containsText(question.path("targetRefs"),ref.asText()))
            object(group,"input").withArray("questions").add(question.deepCopy());
        }
        ObjectNode map=object(group,"sourceMap");map.remove(List.of("nativeCurrentReview","nativeUnreviewedScopeReadCheckOnly","savedNativeProposal"));
        map.put("nativeCurrentSourceSha256",hash(proof));
        if(suppliedGroup.at("/sourceMap/nativeProgramCitationSelection").isTextual())map.set("nativeProgramCitationSelection",suppliedGroup.at("/sourceMap/nativeProgramCitationSelection").deepCopy());
        group.put("initialStage","BLOCKED").put("blockReason","CURRENT_NATIVE_REVIEW_ALREADY_RECORDED");
        for(JsonNode value:declaration.path("questions"))if(containsText(scope.path("primaryRecordRefs"),value.path("recordRef").asText())) {
          ObjectNode question=asObject(value).deepCopy();ArrayNode manifest=question.putArray("registeredSourceUnits");
          for(JsonNode unitRef:question.path("sourceUnitRefs")) {
            ObjectNode unit=packetUnits.get(unitRef.asText()),body=packetBodies.get(text(unit,"sourceRef"));
            if(body==null)throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_INVALID");
            ObjectNode item=manifest.addObject();for(String field:List.of("unitRef","sourceRef","startLine","endLine"))item.set(field,unit.path(field).deepCopy());
            item.put("bodySha256",hash(text(body,"text").getBytes(StandardCharsets.UTF_8)));
          }
          Map<String,JsonNode> currentActions=new LinkedHashMap<>();
          for(JsonNode context:question.path("lockedContextRefs")) {
            ObjectNode action=originals.get(context.asText());
            if(action!=null && "actions".equals(action.path("category").asText())
                && "actions".equals(action.at("/nativeRef/category").asText()))
              currentActions.put(context.asText(),currentNativeValue(context.asText()));
          }
          appendDeclaredLockedActionContexts(group,originals,provenance,currentActions,question);
          records=index(array(object(group,"input"),"records"),"recordRef");
          for(JsonNode context:question.path("lockedContextRefs"))if(!records.containsKey(context.asText()))throw invalid("NATIVE_DECLARED_REPAIR_CONTEXT_INVALID");
          map.withArray("nativeDeclaredCurrentRepairQuestions").add(question);
        }
        nativeRepairContext(group,source.view,true);
      }
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,scopes,source.report,source.binding,source.original,source.graph,hash(next),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,next,proof,owners,false,inheritedScopes,targets);
    }
    /** Evidence belongs to the parent; only actual future dispatch is charged to its authenticated child. */
    public NativeCurrentCorrectionContext withDispatchBudget(PrivateModelJobResultStore journal,
        PrivateModelJobResultStore.ReadingBudgetBinding history,PrivateModelJobResultStore.ReadingBudgetBinding dispatch) {
      if(!source.binding.path("cohortId").asText().equals(history.cohortId()) || goals.isEmpty())throw invalid("NATIVE_CURRENT_DISPATCH_PARENT_DIFFERS");
      journal.verifyOntologyReadingBudgetContinuation(history,dispatch);
      ArrayNode next=goals.deepCopy();ObjectNode bridge=object(asObject(next.get(0)),"sourceMap").putObject("nativeDispatchBudget");
      bridge.set("priorBudget",nativeBudgetDescriptor(history));bridge.set("dispatchBudget",nativeBudgetDescriptor(dispatch));
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,source.original,source.graph,hash(next),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,next,proof,owners,appendReviews,inheritedScopes,operationTargets);
    }
    private void requireCurrentDispatchBudget(PrivateModelJobResultStore journal,PrivateModelJobResultStore.ReadingBudgetBinding dispatch) {
      if(source.binding.path("cohortId").asText().equals(dispatch.cohortId()))return;
      if(goals.isEmpty())throw invalid("NATIVE_CURRENT_DISPATCH_PARENT_DIFFERS");
      ObjectNode bridge=object(object(asObject(goals.get(0)),"sourceMap"),"nativeDispatchBudget");requireFields(bridge,Set.of("priorBudget","dispatchBudget"));
      if(!object(bridge,"dispatchBudget").equals(nativeBudgetDescriptor(dispatch)))throw invalid("NATIVE_CURRENT_DISPATCH_BINDING_DRIFT");
      ObjectNode prior=object(bridge,"priorBudget");if(!source.binding.path("cohortId").equals(prior.path("cohortId")))throw invalid("NATIVE_CURRENT_DISPATCH_PARENT_DIFFERS");
      journal.verifyOntologyReadingBudgetContinuation(reopenNativeBudgetDescriptor(journal,prior),dispatch);
    }
    /** Old READ atoms stay under their original contract; only the independent current CHECK is new. */
    public NativeCurrentCorrectionContext bindSavedMemberWholeReviews(ObjectNode declaration,PrivateModelJobResultStore journal,
        PrivateModelJobResultStore.ReadingBudgetBinding history) {
      requireFields(declaration,Set.of("schemaVersion","sourceRun","targets"));
      if(!"ontology-saved-member-whole-checks".equals(text(declaration,"schemaVersion"))
          || !source.binding.path("evidenceRunId").equals(declaration.path("sourceRun"))
          || !source.binding.path("cohortId").asText().equals(history.cohortId()) || !source.goalsSha256.equals(hash(goals)))throw invalid("NATIVE_MEMBER_WHOLE_SOURCE_AUTHORITY_REQUIRED");
      AnalysisRunId owner=AnalysisRunId.parse(text(declaration,"sourceRun"));ArrayNode next=goals.deepCopy();Set<String> seen=new LinkedHashSet<>();Map<String,String> exactOwners=new java.util.TreeMap<>(owners);
      Map<String,String> bodies=new LinkedHashMap<>();for(JsonNode body:source.handoff.sourcePacket().path("sourceUnits"))bodies.put(text(body,"sourceRef"),text(body,"text"));
      Map<String,ObjectNode> units=index(array(source.handoff.sourcePacket(),"codeUnits"),"unitRef");
      for(JsonNode row:array(declaration,"targets")) {
        ObjectNode target=asObject(row);requireFields(target,Set.of("recordRef","sourceTask","requestFingerprint","outcomeSha256","rawSha256","responseSha256","expectedCurrentSha256"));
        String ref=text(target,"recordRef"),task=text(target,"sourceTask");if(!seen.add(ref) || !operationTargets.contains(ref) || !containsText(source.report.path("tasks"),task))throw invalid("NATIVE_MEMBER_WHOLE_SELECTION_DIFFERS");
        ObjectNode capture=authenticateNativeReading(journal,owner,task),outcome=object(capture,"outcome"),oldMap=object(object(outcome,"metadata"),"sourceMap");
        if(!"READ".equals(oldMap.at("/scopedReadingTask/stage").asText()) || !"issue-guided-native-review".equals(oldMap.at("/scopedReadingTask/protocolVersion").asText())
            || !target.path("requestFingerprint").equals(capture.at("/started/inputFingerprint")) || !hash(outcome).equals(text(target,"outcomeSha256"))
            || !hash(capture.path("raw")).equals(text(target,"rawSha256")) || !hash(outcome.path("response")).equals(text(target,"responseSha256")))throw invalid("NATIVE_MEMBER_WHOLE_CAPTURE_DRIFT");
        LiveReading authenticated=authenticateLiveReading(capture,bodies,units,source.handoff.basis().snapshotId().value());
        ObjectNode oldInput=authenticated.prepared().input();if(!source.handoff.basis().snapshotId().value().equals(oldInput.path("sourceBasis").asText()))throw invalid("NATIVE_MEMBER_WHOLE_SOURCE_DIFFERS");
        ObjectNode selectedGoal=null;for(JsonNode candidate:next)if(candidate.path("scopeRef").equals(oldInput.path("scopeRef"))){if(selectedGoal!=null)throw invalid("NATIVE_MEMBER_WHOLE_SCOPE_AMBIGUOUS");selectedGoal=asObject(candidate);}
        if(selectedGoal==null)throw invalid("NATIVE_MEMBER_WHOLE_SCOPE_MISSING");
        if(!nativeComparableContext(object(selectedGoal,"input")).equals(nativeComparableContext(oldInput)))throw invalid("NATIVE_MEMBER_WHOLE_CONTEXT_DRIFT");
        ObjectNode currentMap=object(selectedGoal,"sourceMap"),input=oldInput.deepCopy();Map<String,ObjectNode> currentRecords=index(array(object(selectedGoal,"input"),"records"),"recordRef");boolean owns=false;
        for(JsonNode record:input.path("records")) {
          String recordRef=text(record,"recordRef");JsonNode current=currentNativeValue(recordRef);
          if(!current.equals(record.at("/value/definition")))throw invalid("NATIVE_MEMBER_WHOLE_CONTEXT_VALUE_DRIFT");
          ObjectNode currentRecord=currentRecords.get(recordRef);if(currentRecord==null)throw invalid("NATIVE_MEMBER_WHOLE_CONTEXT_MISSING");
          object(asObject(record),"value").set("knownIssues",currentRecord.at("/value/knownIssues").deepCopy());
          if(ref.equals(recordRef))owns=true;
        }
        if(!owns || !hash(currentNativeValue(ref)).equals(text(target,"expectedCurrentSha256")))throw invalid("NATIVE_MEMBER_WHOLE_CURRENT_DRIFT");
        Set<String> questionTargets=new LinkedHashSet<>();for(JsonNode q:input.path("questions"))for(JsonNode r:q.path("targetRefs"))questionTargets.add(r.asText());
        if(!questionTargets.equals(Set.of(ref)))throw invalid("NATIVE_MEMBER_WHOLE_QUESTION_SCOPE_DIFFERS");
        ObjectNode map=oldMap.deepCopy();clearInheritedNativeOperationBinding(map);map.remove("savedNativeProposal");map.remove("nativeCurrentReview");
        for(String field:List.of("currentReferenceDiagnostics","currentCitationDiagnostics","currentSummaryDiagnostics","nativeCurrentValidation","nativeRecordAnchors"))if(currentMap.has(field))map.set(field,currentMap.path(field).deepCopy());
        map.put("nativeCurrentSourceSha256",hash(proof)).put("nativeMemberReviewContract","current-record-with-separate-diagnostics").put("nativeUnreviewedScopeReadCheckOnly",true);
        map.putObject("nativeMemberWholePriorBatch").set(ref,nativeMemberReviewBatch(source.view,ref,hash(currentNativeValue(ref))));
        selectedGoal.set("input",input);selectedGoal.set("sourceMap",map);selectedGoal.put("initialStage","READ").putNull("stableIdentity").put("nextRound",1);selectedGoal.remove("blockReason");
        bindSavedNativeProposal(selectedGoal,journal,owner,task,history,true,null);putNativeTaskOwner(exactOwners,task,owner.value());
      }
      if(seen.isEmpty())throw invalid("NATIVE_MEMBER_WHOLE_SELECTION_EMPTY");
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,source.original,source.graph,hash(next),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,next,proof,exactOwners,true,
          java.util.stream.StreamSupport.stream(next.spliterator(),false).filter(g->"BLOCKED".equals(g.path("initialStage").asText())).map(g->g.path("scopeRef").asText()).toList(),operationTargets);
    }
    /** Explicit reuse of a completed READ in this authorized work; its exact current context is reauthenticated. */
    public NativeCurrentCorrectionContext bindSavedCurrentReadings(PrivateModelJobResultStore journal,AnalysisRunId run,
        PrivateModelJobResultStore.ReadingBudgetBinding shared) {
      if(!appendReviews || !shared.cohortId().equals(source.binding.path("cohortId").asText()))throw invalid("NATIVE_CURRENT_SAVED_READ_AUTHORITY_REQUIRED");
      ArrayNode pending=bindAvailableSavedNativeProposals(goals,journal,run,shared,true);
      Map<String,String> nextOwners=new java.util.TreeMap<>(owners);
      for(JsonNode goal:pending) {JsonNode saved=goal.at("/sourceMap/savedNativeProposal");if(saved.isObject())putNativeTaskOwner(nextOwners,text(saved,"sourceTask"),text(saved,"sourceRun"));}
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,
          source.original,source.graph,hash(pending),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,pending,proof,nextOwners,true,inheritedScopes,operationTargets);
    }
    public VerifiedNativeReviews forOperationalCorrections(VerifiedNativeReviews reviewed) {
      if(reviewed.handoff!=source.handoff || reviewed.graph!=source.graph || !reviewed.goalsSha256.equals(source.goalsSha256)
          || !reviewed.scopePlan.equals(source.scopePlan) || !reviewed.correctionSeeds.equals(source.correctionSeeds))
        throw invalid("NATIVE_CURRENT_OPERATION_SOURCE_DIFFERS");
      return operationTargets.equals(reviewed.correctionSeeds)?reviewed:new VerifiedNativeReviews(reviewed.handoff,reviewed.view,
          reviewed.scopePlan,reviewed.report,reviewed.binding,reviewed.original,reviewed.graph,reviewed.goalsSha256,operationTargets,reviewed.retainedProtection);
    }
    /** Carries exact declared shared-selector pairs; never semantic identity or a parent rule. */
    public NativeCurrentCorrectionContext withSharedSelectionEndpointContexts(ObjectNode declaration) {
      requireFields(declaration,Set.of("schemaVersion","sourceBasisKey","bindings"));
      if(!"ontology-native-source-selection-context-bindings".equals(text(declaration,"schemaVersion"))
          || !OntologyPublicationSupport.sourceKeyFor(source.handoff.basis()).equals(text(declaration,"sourceBasisKey")))throw invalid("NATIVE_SHARED_SELECTION_BINDING_INVALID");
      ObjectNode directory=source.handoff.directory(),packet=source.handoff.sourcePacket();Map<String,ObjectNode> nativeRecords=index(array(directory,"records"),"recordRef");
      Map<String,ObjectNode> contexts=new LinkedHashMap<>();for(JsonNode task:directory.path("tasks"))contexts.put(text(task,"taskRef"),object(task,"readingContext"));
      Map<String,String> effective=new LinkedHashMap<>();for(JsonNode member:source.derivedView().path("effectiveMembership"))effective.put(text(member,"recordRef"),text(member,"revisionSha256"));
      Set<String> seen=new HashSet<>();
      for(JsonNode entry:array(declaration,"bindings")) {
        requireFields(asObject(entry),Set.of("targetRef","candidateRef"));String target=text(entry,"targetRef"),candidateRef=text(entry,"candidateRef");
        if(!seen.add(target+"\n"+candidateRef) || !source.correctionSeeds.contains(target) || !source.correctionSeeds.contains(candidateRef))throw invalid("NATIVE_SHARED_SELECTION_OUTSIDE_SELECTION");
        ObjectNode original=nativeRecords.get(target),candidate=nativeRecords.get(candidateRef);
        if(original==null || candidate==null || !"relations".equals(original.path("category").asText()) || !"entities".equals(candidate.path("category").asText()))throw invalid("NATIVE_SHARED_SELECTION_KIND_INVALID");
        if(!operationTargets.contains(target))continue;
        String candidateTask=candidate.at("/nativeRef/taskRef").asText(),targetTask=original.at("/nativeRef/taskRef").asText();
        if(candidateTask.equals(targetTask))throw invalid("NATIVE_SHARED_SELECTION_NOT_CROSS_TASK");
        ArrayNode proofs=source.handoff.sharedSelectionOrigins(targetTask,candidateTask);
        if(proofs.size()!=1)throw invalid("NATIVE_SHARED_SELECTION_MISSING_OR_AMBIGUOUS");
        JsonNode current=source.view.at("/nativeCorrections/currentDefinitions").path(candidateRef);
        ObjectNode definition=current.isObject()?asObject(current):object(candidate,"nativeValue");int ownerCount=0;
        for(JsonNode value:goals) {
          boolean owns=false;for(JsonNode question:value.at("/input/questions"))for(JsonNode ref:question.path("targetRefs"))if(target.equals(ref.asText()))owns=true;
          if(owns) {ownerCount++;appendSharedSelectionCandidate(asObject(value),candidate,contexts.get(candidateTask),packet,definition,proofs,hash(definition).equals(effective.get(candidateRef)));}
        }
        if(ownerCount!=1)throw invalid("NATIVE_SHARED_SELECTION_TARGET_OWNER_INVALID");
      }
      source.handoff.withAuthenticatedUseContexts(goals);
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,source.original,source.graph,hash(goals),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,goals,proof,owners,appendReviews,inheritedScopes,operationTargets);
    }
    /** Adds only candidates declared by an authenticated frozen reference scope, never an accepted alias. */
    public NativeCurrentCorrectionContext withFrozenEndpointScopeContexts(ObjectNode declaration) {
      requireFields(declaration,Set.of("schemaVersion","sourceBasisKey","bindings"));
      boolean selectedScopes="ontology-native-source-selection-scope-bindings".equals(text(declaration,"schemaVersion"));
      if(!(selectedScopes || "ontology-native-frozen-endpoint-context-bindings".equals(text(declaration,"schemaVersion")))
          || !OntologyPublicationSupport.sourceKeyFor(source.handoff.basis()).equals(text(declaration,"sourceBasisKey"))
          || !source.goalsSha256.equals(hash(goals)) || appendReviews || array(declaration,"bindings").isEmpty())
        throw invalid("NATIVE_FROZEN_ENDPOINT_SELECTION_INVALID");
      ArrayNode next=goals.deepCopy();Set<String> targets=new HashSet<>();
      ObjectNode directory=source.handoff.directory(),provenance=source.handoff.provenance(),packet=source.handoff.sourcePacket();
      Map<String,ObjectNode> nativeRecords=selectedScopes?index(array(directory,"records"),"recordRef"):Map.of();
      for(JsonNode entry:array(declaration,"bindings")) {
        ObjectNode binding=asObject(entry);String target=text(binding,"targetRef");
        if(!operationTargets.contains(target) || !targets.add(target))throw invalid("NATIVE_FROZEN_ENDPOINT_TARGET_OUTSIDE_OPERATION");
        ObjectNode owner=null;
        for(JsonNode value:next) {
          boolean owns=false;for(JsonNode question:value.at("/input/questions"))
            if(containsText(question.path("targetRefs"),target))owns=true;
          if(owns) {if(owner!=null)throw invalid("NATIVE_FROZEN_ENDPOINT_TARGET_AMBIGUOUS");owner=asObject(value);}
        }
        if(owner==null)throw invalid("NATIVE_FROZEN_ENDPOINT_TARGET_UNAVAILABLE");
        ObjectNode map=object(owner,"sourceMap");
        if(map.has("nativeEndpointContextRepresentation") || map.has("nativeRecordContexts"))frozenEndpointContextsSelected(map);
        map.put("nativeEndpointContextRepresentation",OntologyRefinementMaterial.FROZEN_ENDPOINT_USE_ORIGINS);
        if(selectedScopes) {
          Map<String,ArrayNode> origins=new LinkedHashMap<>();
          ObjectNode original=nativeRecords.get(target);
          if(original==null)throw invalid("NATIVE_SOURCE_SCOPE_TARGET_UNAVAILABLE");
          String targetTask=original.at("/nativeRef/taskRef").asText();
          for(JsonNode scope:array(binding,"scopes"))if(scope.has("targetSelection")) {
            String selectedTask=scope.at("/selectedSource/taskRef").asText();
            if(!targetTask.equals(selectedTask)) {
              String pair=targetTask+"\n"+selectedTask;
              if(!origins.containsKey(pair))origins.put(pair,source.handoff.sharedSelectionOrigins(targetTask,selectedTask));
            }
          }
          appendSourceSelectionScopeCandidates(owner,directory,provenance,packet,source.view,binding,origins);
        } else appendFrozenEndpointScopeCandidates(owner,directory,provenance,packet,source.view,binding);
        nativeRepairContext(owner,source.view,true);
      }
      source.handoff.withAuthenticatedUseContexts(next);
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,
          source.original,source.graph,hash(next),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,next,proof,owners,appendReviews,inheritedScopes,operationTargets);
    }
    public NativeCurrentCorrectionContext withIncludedTaskSourceProjection() {
      for(JsonNode value:goals)object(asObject(value),"sourceMap").put("nativeIncludedTaskSourceProjection",true);
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,source.original,source.graph,hash(goals),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,goals,proof,owners,appendReviews,inheritedScopes,operationTargets);
    }
    /** Explicitly frozen validation of current values, never a replacement business answer. */
    public NativeCurrentCorrectionContext validateCurrentRecords() {
      return validateCurrentRecords("evidence-and-references");
    }
    public NativeCurrentCorrectionContext validateCurrentRecords(String strategy) {
      if(!OntologyRefinementMaterial.supportsCurrentRecordValidationStrategy(strategy))throw invalid("NATIVE_CURRENT_VALIDATION_UNKNOWN");
      for(JsonNode row:goals) {
        ObjectNode goal=asObject(row),map=object(goal,"sourceMap");
        map.remove("savedNativeProposal");map.remove("nativeMissingMeasureReferenceRepair");
        for(JsonNode record:goal.at("/input/records")) {
          JsonNode current=source.view.at("/nativeCorrections/currentDefinitions").path(record.path("recordRef").asText());
          if(current.isObject())asObject(record.path("value")).set("definition",current.deepCopy());
        }
      }
      Set<String> originalRefs=new HashSet<>();for(JsonNode record:source.handoff.directory().path("records"))originalRefs.add(text(record,"recordRef"));
      List<String> targets=nativeCorrectionPriorities(goals,operationTargets).stream().filter(originalRefs::contains).toList();
      Set<String> referenceTargets=new LinkedHashSet<>(targets);
      if(OntologyRefinementMaterial.usesNativeClaimChecksStrategy(strategy))for(JsonNode goal:goals)for(JsonNode record:goal.at("/input/records"))
        if("measures".equals(record.at("/value/nativeRef/category").asText()))referenceTargets.add(record.path("recordRef").asText());
      appendCurrentReferenceIssues(goals,source.handoff.directory(),source.handoff.provenance(),source.view,List.copyOf(referenceTargets));
      if(OntologyRefinementMaterial.usesNativeClaimChecksStrategy(strategy))for(JsonNode goal:goals)for(JsonNode record:goal.at("/input/records"))
        if(referenceTargets.contains(record.path("recordRef").asText())) {
          ObjectNode proof=asObject(goal.at("/sourceMap/currentReferenceDiagnostics").path(record.path("recordRef").asText()));
          proof.put("namespaceReadable",source.handoff.provenance().path("taskAuthentication").path(record.at("/value/nativeRef/taskRef").asText()).path("readable").asBoolean());
        }
      appendCurrentCitationIssues(goals,source.handoff.sourcePacket(),source.view,targets);
      Map<String,String> ownersByRecord=new LinkedHashMap<>();
      for(JsonNode scope:source.scopePlan.path("scopes"))for(String role:List.of("primaryRecordRefs","auxiliaryPrimaryRecordRefs"))
        for(JsonNode ref:scope.path(role))if(ownersByRecord.putIfAbsent(ref.asText(),text(scope,"scopeRef"))!=null)
          throw invalid("NATIVE_CURRENT_VALIDATION_OWNER_AMBIGUOUS");
      for(JsonNode row:goals) {
        ObjectNode map=object(asObject(row),"sourceMap");map.put("nativeCurrentValidation",strategy);
        ArrayNode assigned=map.putArray("currentValidationTargets");
        for(JsonNode record:row.at("/input/records"))if(targets.contains(record.path("recordRef").asText()) && currentMechanicalIssue(row,record)
            && row.path("scopeRef").asText().equals(ownersByRecord.get(record.path("recordRef").asText())))assigned.add(record.path("recordRef"));
      }
      var prepared=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,
          source.original,source.graph,hash(goals),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,goals,proof,owners,appendReviews,inheritedScopes,operationTargets);
    }
    public ObjectNode sourceProof(){return proof.deepCopy();}
    public ArrayNode preparedGoals(){return goals;}
    public ObjectNode preparedScopes(){return source.scopePlan.deepCopy();}
    public ObjectNode currentRecord(String ref) {
      JsonNode current=source.view.at("/nativeCorrections/currentDefinitions").path(ref);
      if(current.isObject())return asObject(current).deepCopy();
      for(JsonNode row:source.handoff.directory().path("records"))if(ref.equals(row.path("recordRef").asText()))
        return object(row,"value").deepCopy();
      throw invalid("NATIVE_CURRENT_RECORD_NOT_REGISTERED");
    }
    /** Binds existing operator approval and authenticated CHECK evidence; never reserves a new call. */
    public NativeCurrentCorrectionContext bindSupplementalCorrections(ImmutableBytes approvalBytes,ImmutableBytes gateBytes,
        ArrayNode requested,PrivateModelJobResultStore journal,PrivateModelJobResultStore.ReadingBudgetBinding shared) {
      return bindSupplementalCorrections(approvalBytes,gateBytes,requested,journal,shared,null);
    }
    public NativeCurrentCorrectionContext bindSupplementalCorrections(ImmutableBytes approvalBytes,ImmutableBytes gateBytes,
        ArrayNode requested,PrivateModelJobResultStore journal,PrivateModelJobResultStore.ReadingBudgetBinding shared,String revisionClosure) {
      if(!source.goalsSha256.equals(hash(goals)))throw invalid("NATIVE_CURRENT_GOALS_DRIFT");
      boolean dependencies=revisionClosure!=null;
      if(dependencies && !"reviewed-structural-issue-closure".equals(revisionClosure))throw invalid("NATIVE_REVISION_CLOSURE_UNKNOWN");
      ObjectNode closure=dependencies?nativeDependencyClosure(goals,source.view,operationTargets):null;
      Set<String> permitted=new LinkedHashSet<>(operationTargets);
      if(dependencies)for(JsonNode node:closure.path("nodes"))permitted.add(text(node,"recordRef"));
      ObjectNode approval=asObject(JSON.parseStrictJson(approvalBytes)),gate=asObject(JSON.parseStrictJson(gateBytes));
      if(!"operator-approved-record-correction-addition".equals(approval.path("schemaVersion").asText())
          || approval.path("maxAdditionalRoundsPerTarget").asInt()!=1 || !approval.path("requiredHistoryPreservation").isBoolean()
          || !approval.path("requiredHistoryPreservation").asBoolean() || text(approval,"authorizationRef").isBlank()
          || requested.isEmpty() || requested.size()>permitted.size())throw invalid("NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID");
      Map<String,ObjectNode> anchors=new LinkedHashMap<>(),originals=index(array(source.handoff.directory(),"records"),"recordRef");
      Map<String,String> bodies=new LinkedHashMap<>();
      for(JsonNode group:goals) {
        if(!OntologyRefinementMaterial.usesMechanicallyGroundedActualUseStrategy(group.at("/sourceMap/nativeCurrentValidation").asText()))throw invalid("NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID");
        group.at("/sourceMap/nativeRecordAnchors").fields().forEachRemaining(e->{if(e.getValue().isObject()){ObjectNode prior=anchors.putIfAbsent(e.getKey(),asObject(e.getValue()));if(prior!=null&&!prior.equals(e.getValue()))throw invalid("NATIVE_SUPPLEMENTAL_ANCHOR_AMBIGUOUS");}});
        for(JsonNode body:group.at("/input/sourceUnits")) {String prior=bodies.putIfAbsent(text(body,"sourceRef"),text(body,"text"));if(prior!=null&&!prior.equals(body.path("text").asText()))throw invalid("NATIVE_SUPPLEMENTAL_SOURCE_AMBIGUOUS");}
      }
      boolean existingHistory=!shared.cohortId().equals(text(approval,"sharedCohortId"));
      if(existingHistory) {
        if(!shared.cohortId().equals(source.binding.path("cohortId").asText()))throw invalid("NATIVE_SUPPLEMENTAL_CURRENT_DISPATCH_DIFFERS");
        PrivateModelJobResultStore.ReadingBudgetBinding historical=null;
        for(JsonNode row:requested) {
          ObjectNode target=asObject(row);requireFields(target,Set.of("recordRef","stableIdentity","baseHistorySha256"));
          String ref=text(target,"recordRef");ObjectNode anchor=anchors.get(ref);
          if(!permitted.contains(ref) || anchor==null || !target.path("stableIdentity").equals(anchor.path("stableIdentity")))throw invalid("NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID");
          ObjectNode descriptor=supplementalDescriptor(target,anchor,text(approval,"sharedCohortId"),shared.sourceBasisSha256(),hash(approvalBytes.copyToByteArray()),hash(gateBytes.copyToByteArray()));
          var token=journal.reopenOntologySupplementalCorrectionAllowance(descriptor);
          journal.verifyOntologySupplementalCorrectionBinding(token,shared);
          var original=token.originalBudget();
          if(historical!=null && (!historical.cohortId().equals(original.cohortId()) || !historical.sourceBasisSha256().equals(original.sourceBasisSha256())
              || historical.maxStarts()!=original.maxStarts() || historical.maxConcurrency()!=original.maxConcurrency() || !historical.entryIds().equals(original.entryIds())))throw invalid("NATIVE_SUPPLEMENTAL_HISTORY_DIFFERS");
          historical=original;
        }
        shared=java.util.Objects.requireNonNull(historical);
      }
      if(!shared.cohortId().equals(approval.path("sharedCohortId").asText()) || approval.path("sharedTotalLimit").asInt()!=shared.maxStarts())throw invalid("NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID");
      ArrayNode negatives=verifySupplementalMechanismGate(gate,journal,shared);
      for(JsonNode negative:negatives) {
        JsonNode policy=negative.at("/sourceMap/nativeRepairPolicy");String ref=policy.path("recordRef").asText();ObjectNode anchor=anchors.get(ref);
        if(anchor==null || !source.handoff.directory().path("sourceKey").equals(policy.path("sourceBasisKey")))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_SOURCE_DIFFERS");
        for(String field:List.of("sourceBasisKey","originalTaskKey","category","recordPath","originalPreimageSha256","originalRawSha256","originalResponseSha256","stableIdentity"))
          if(!anchor.path(field).equals(policy.path(field)))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_SOURCE_DIFFERS");
        for(JsonNode body:negative.at("/input/sourceUnits"))if(!body.path("text").asText().equals(bodies.get(body.path("sourceRef").asText())))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_SOURCE_DIFFERS");
        Set<String> acceptedValues=new HashSet<>();ObjectNode original=originals.get(ref);if(original!=null)acceptedValues.add(hash(original.path("nativeValue")));
        JsonNode current=source.view.at("/nativeCorrections/currentDefinitions").path(ref);if(current.isObject())acceptedValues.add(hash(current));
        for(JsonNode amendment:source.view.at("/nativeCorrections/amendments"))if(ref.equals(amendment.path("recordRef").asText())&&"ADOPTED".equals(amendment.path("disposition").asText())){acceptedValues.add(amendment.path("beforeSha256").asText());acceptedValues.add(amendment.path("afterSha256").asText());}
        if(!acceptedValues.contains(policy.path("currentPreimageSha256").asText()))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_SOURCE_DIFFERS");
      }
      ObjectNode descriptors=N.objectNode();Set<String> seen=new HashSet<>();
      for(JsonNode requestedTarget:requested) {
        ObjectNode target=asObject(requestedTarget);requireFields(target,Set.of("recordRef","stableIdentity","baseHistorySha256"));
        String ref=text(target,"recordRef"),stable=text(target,"stableIdentity");ObjectNode anchor=anchors.get(ref);
        if(!seen.add(ref)||!permitted.contains(ref)||anchor==null||!stable.equals(anchor.path("stableIdentity").asText()))throw invalid("NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID");
        JsonNode accepted=null;for(JsonNode authorized:approval.path("targets"))if(stable.equals(authorized.path("stableIdentity").asText())){if(accepted!=null)throw invalid("NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID");accepted=authorized;}
        if(accepted==null||!accepted.path("originalQuota").equals(journal.ontologyRefinementRecordAttemptSnapshot(stable,3)))throw invalid("NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID");
        ObjectNode descriptor=supplementalDescriptor(target,anchor,shared.cohortId(),shared.sourceBasisSha256(),hash(approvalBytes.copyToByteArray()),hash(gateBytes.copyToByteArray()));
        descriptors.set(stable,descriptor);
      }
      try(var verification=journal.openCompletedOntologyReadingVerification(shared)) {
        for(JsonNode value:descriptors) {
          ObjectNode descriptor=asObject(value);
          if(existingHistory)journal.reopenOntologySupplementalCorrectionAllowance(shared,descriptor);
          else {
            journal.bindOntologyNativeRecordCorrectionAnchor(shared,shared.sourceBasisSha256(),text(descriptor,"originalTaskRef"),text(descriptor,"category"),text(descriptor,"path"),text(descriptor,"originalSourceReceiptSha256"),text(descriptor,"stableIdentity"),verification);
            journal.bindOntologySupplementalCorrectionAllowance(shared,descriptor);
          }
        }
      }
      for(JsonNode group:goals)asObject(group.path("sourceMap")).set("nativeSupplementalCorrectionAllowances",descriptors.deepCopy());
      ObjectNode view=source.view;List<String> targets=operationTargets;
      if(dependencies) {
        for(JsonNode group:goals) {
          ObjectNode map=asObject(group.path("sourceMap"));map.put("nativeRevisionClosure",revisionClosure);
          map.set("nativeDependencyReadiness",closure.deepCopy());ArrayNode allowed=map.putArray("nativeDependencyRepairTargets");seen.forEach(allowed::add);
        }
        bindCurrentSummaryDiagnostics(goals,source.scopePlan,seen);
        Set<String> selected=new LinkedHashSet<>();
        for(String ref:nativeCorrectionPriorities(goals,operationTargets))if(seen.contains(ref)||operationTargets.contains(ref))selected.add(ref);
        seen.forEach(selected::add);operationTargets.forEach(selected::add);targets=List.copyOf(selected);
        view=source.view.deepCopy();view.with("nativeCorrections").put("revisionClosure",revisionClosure);
      }
      var prepared=new VerifiedNativeReviews(source.handoff,view,source.scopePlan,source.report,source.binding,source.original,source.graph,hash(goals),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(prepared,goals,proof,owners,appendReviews,inheritedScopes,targets);
    }

    private ObjectNode supplementalDescriptor(ObjectNode target,ObjectNode anchor,String cohort,String basis,String authorization,String gate) {
      return N.objectNode().put("schemaVersion","ontology-native-supplemental-correction-allowance").put("stableIdentity",text(anchor,"stableIdentity"))
          .put("cohortId",cohort).put("sourceBasisSha256",basis).put("originalTaskRef",text(anchor,"originalTaskKey"))
          .put("category",text(anchor,"category")).put("path",text(anchor,"recordPath"))
          .put("originalSourceReceiptSha256",nativeOriginalReceipt(source.handoff.directory(),text(target,"recordRef")))
          .put("baseHistorySha256",text(target,"baseHistorySha256")).put("authorizationSha256",authorization).put("mechanismGateSha256",gate);
    }

    public ObjectNode previewCorrectionDecisions(PrivateModelJobResultStore journal) {
      if(!source.goalsSha256.equals(hash(goals)))throw invalid("NATIVE_CURRENT_GOALS_DRIFT");
      return nativeCorrectionGoals(goals,source.view,text(source.handoff.directory(),"sourceKey"),journal);
    }

    /** Prepares one finite replacement using the current authority and existing, read-only quota. */
    public ObjectNode prepareRelationSetCorrectionGoal(String targetRef, PrivateModelJobResultStore journal) {
      if(journal==null || appendReviews || !source.goalsSha256.equals(hash(goals))
          || targetRef==null || !operationTargets.contains(targetRef))throw invalid("RELATION_SET_CURRENT_AUTHORITY_REQUIRED");
      ObjectNode directory=source.handoff.directory(),provenance=source.handoff.provenance();
      ObjectNode derived=nativeCorrectionGoals(goals,source.view,text(directory,"sourceKey"),journal,true,Set.of(targetRef));
      ObjectNode selected=null;
      for(JsonNode row:derived.path("goals"))if(targetRef.equals(row.at("/sourceMap/nativeRepairPolicy/recordRef").asText())) {
        if(selected!=null)throw invalid("RELATION_SET_CURRENT_TARGET_AMBIGUOUS");selected=asObject(row);
      }
      if(selected==null) {
        String reason="RELATION_SET_CURRENT_CORRECTION_UNAVAILABLE";
        for(JsonNode row:derived.path("unresolvedTargets"))if(targetRef.equals(row.path("recordRef").asText()))reason+=":"+row.path("reason").asText();
        throw invalid(reason);
      }
      ObjectNode current=relationSetCurrentNativeValues(directory,source.view);
      return prepareNativeRelationSetGoal(selected,goals,directory,provenance,current,proof);
    }

    public ObjectNode prepareCorrectionDecisions(PrivateModelJobResultStore journal,PrivateModelJobResultStore.ReadingBudgetBinding shared) {
      if(!text(proof,"sourceRun").equals(source.binding.path("evidenceRunId").asText())
          || !shared.cohortId().equals(source.binding.path("cohortId").asText()))throw invalid("NATIVE_CURRENT_BUDGET_DIFFERS");
      return operationSource().prepareCorrectionDecisions(goals,journal,shared);
    }

    /** Adopts completed ModelStore pairs inside current authority; never dispatches or reserves a round. */
    public VerifiedNativeReviews adoptSavedRepairMethodPairs(ObjectNode declaration,
        PrivateModelJobResultStore sourceJournal, PrivateModelJobResultStore.ReadingBudgetBinding history,
        AnalysisRunId publicationRun, ArtifactReference inputRef) {
      if(declaration!=null&&"ontology-saved-native-relation-set-pairs".equals(declaration.path("schemaVersion").asText()))
        return adoptSavedRelationSetPairs(declaration,sourceJournal,history,publicationRun,inputRef);
      if(declaration==null || !"ontology-saved-native-method-pairs".equals(declaration.path("schemaVersion").asText())
          || !declaration.path("targets").isArray() || declaration.path("targets").isEmpty())
        throw invalid("NATIVE_SAVED_METHOD_DECLARATION_INVALID");
      requireFields(declaration,Set.of("schemaVersion","targets"));
      if(!source.goalsSha256.equals(hash(goals)) || appendReviews || sourceJournal==null || history==null
          || publicationRun==null || inputRef==null
          || !history.cohortId().equals(source.binding.path("cohortId").asText()))
        throw invalid("NATIVE_SAVED_METHOD_CURRENT_AUTHORITY_REQUIRED");
      ObjectNode current=source.view.deepCopy(),layer=current.with("nativeCorrections");
      layer.withArray("candidates");layer.withArray("amendments");layer.with("currentDefinitions");
      Set<String> seen=new HashSet<>(),applied=new HashSet<>();Map<String,String> exactOwners=new java.util.TreeMap<>(owners);
      ObjectNode report=N.objectNode().put("schemaVersion","native-saved-method-pair-adoption")
          .put("modelStarts",0).put("newModelStarts",0).put("startAttempts",0).put("unknownStarts",0);
      report.putArray("tasks");report.putArray("sessions");report.putArray("supplements");
      report.set("dispositions",source.report.path("dispositions").deepCopy());
      ArrayNode inherited=report.putArray("savedMethodPairs");int inheritedStarts=0;
      for(JsonNode value:declaration.path("targets")) {
        ObjectNode target=asObject(value);
        requireFields(target,Set.of("recordRef","stableIdentity","sourceRun","sourceGoal","sourceReport","sourceBudget",
            "expectedCurrentSha256","correct","check"));
        String ref=text(target,"recordRef"),stable=text(target,"stableIdentity");
        AnalysisRunId owner=AnalysisRunId.parse(text(target,"sourceRun"));
        if(!seen.add(ref) || owner.equals(publicationRun) || !sourceJournal.isBoundTo(owner,"ontology-refinement"))
          throw invalid("NATIVE_SAVED_METHOD_OWNER_OR_TARGET_INVALID");
        ObjectNode savedGoal=readSavedMethodObject(object(target,"sourceGoal"));
        ObjectNode savedReport=readSavedMethodObject(object(target,"sourceReport"));
        var shared=reopenNativeBudgetDescriptor(sourceJournal,object(target,"sourceBudget"));
        sourceJournal.verifyOntologyReadingBudgetContinuation(history,shared);
        if(!history.sourceBasisSha256().equals(shared.sourceBasisSha256())
            || !shared.isAuthorizedCampaign() || savedReport.path("unknownStarts").asInt(-1)!=0
            || savedReport.path("startAttempts").asInt(-1)!=2 || savedReport.path("modelStarts").asInt(-1)!=2)
          throw invalid("NATIVE_SAVED_METHOD_COMPLETION_REQUIRED");
        ObjectNode wire=object(object(savedGoal,"sourceMap"),"nativeRepairPolicy");
        int savedRound=savedGoal.path("nextRound").asInt();
        if(!ref.equals(wire.path("recordRef").asText()) || !stable.equals(wire.path("stableIdentity").asText())
            || !stable.equals(savedGoal.path("stableIdentity").asText())
            || savedRound<1 || savedRound>4
            || (savedRound==4)!=savedGoal.at("/sourceMap/nativeSupplementalCorrectionAllowance").isObject()
            || !hash(currentNativeValue(ref)).equals(target.path("expectedCurrentSha256").asText())
            || !target.path("expectedCurrentSha256").equals(wire.path("currentPreimageSha256")))
          throw invalid("NATIVE_SAVED_METHOD_CURRENT_OR_IDENTITY_DRIFT");
        PrivateModelJobResultStore.SupplementalCorrectionBinding completedAllowance=null;
        if(savedRound==4) {
          completedAllowance=OntologyRecordCorrectionLoop.nativeScopedSupplementalBinding(sourceJournal,savedGoal);
          sourceJournal.verifyOntologySupplementalCorrectionBinding(completedAllowance,shared);
        }
        ObjectNode authorized=prepareSavedMethodGoalAuthority(ref,sourceJournal,completedAllowance);
        if(!wire.equals(authorized.at("/sourceMap/nativeRepairPolicy")))
          throw nativeSavedMethodPermissionDrift(wire,object(object(authorized,"sourceMap"),"nativeRepairPolicy"));
        for(String field:List.of("scopeRef","sourceBasis","records","questions","allowedChanges","acceptedRecords",
            "sourceMenu","sourceUnits","codeUnits","taskContexts","knownIssues","lockedRecordRefs"))
          if(!savedGoal.path("input").path(field).equals(authorized.path("input").path(field)))
            throw invalid("NATIVE_SAVED_METHOD_CURRENT_CONTEXT_DRIFT");
        Map<String,String> bodies=new LinkedHashMap<>();for(JsonNode body:source.handoff.sourcePacket().path("sourceUnits"))
          bodies.put(text(body,"sourceRef"),text(body,"text"));
        Map<String,ObjectNode> units=index(array(source.handoff.sourcePacket(),"codeUnits"),"unitRef");
        ArrayNode exact=OntologyRecordCorrectionLoop.reopenScopedLiveSessions(sourceJournal,owner,N.arrayNode().add(savedGoal),
            savedReport,shared,2);
        if(exact.size()!=1 || exact.get(0).path("readings").size()!=2)throw invalid("NATIVE_SAVED_METHOD_EXACT_PAIR_REQUIRED");
        ObjectNode session=asObject(exact.get(0));ArrayNode readings=array(session,"readings");
        verifySavedMethodCapture(object(target,"correct"),asObject(readings.get(0)),"CORRECT");
        verifySavedMethodCapture(object(target,"check"),asObject(readings.get(1)),"CHECK");
        // A persisted JSON integer may reopen as IntNode while actual capture byte counts
        // are LongNode. Authenticate canonical values before sharing the freshly read pair;
        // neither representation nor an external ACCEPT can select replacement captures.
        if(!hash(exact).equals(hash(savedReport.path("sessions"))))
          throw invalid("NATIVE_SAVED_METHOD_SESSION_DRIFT");
        ObjectNode authenticationReport=savedReport.deepCopy();authenticationReport.set("sessions",exact);
        ObjectNode authority=N.objectNode().put("recordRef",ref).put("sourceReceiptSha256",nativeOriginalReceipt(source.handoff.directory(),ref));
        try(var completed=sourceJournal.openCompletedOntologyReadingVerification(shared)) {
          ArrayNode authenticated=authenticateNativeCorrectionTarget(source.handoff.directory(),savedGoal,authority,authenticationReport,
              sourceJournal,owner,shared,bodies,units,completed);
          if(!authenticated.equals(exact))throw invalid("NATIVE_SAVED_METHOD_SESSION_DRIFT");
        }
        projectNativeRepairSession(current,savedGoal,session,layer,applied,source.retainedProtection);
        for(JsonNode capture:readings)putNativeTaskOwner(exactOwners,text(object(asObject(capture),"outcome"),"taskKey"),owner.value());
        ObjectNode receipt=target.deepCopy();
        receipt.remove(List.of("sourceGoal","sourceReport"));
        receipt.put("sourceGoalSha256",text(object(target,"sourceGoal"),"sha256"))
            .put("sourceReportSha256",text(object(target,"sourceReport"),"sha256"));
        inherited.add(receipt);inheritedStarts=Math.addExact(inheritedStarts,2);
      }
      report.put("inheritedModelStarts",inheritedStarts);
      ObjectNode binding=source.binding.deepCopy();binding.remove("privateInputRef");
      binding.put("schemaVersion","ontology-current-native-review-binding").put("recipeVersion","ontology-current-native-corrections")
          .put("evidenceRunId",publicationRun.value()).put("maxNewStarts",0).put("reviewReportSha256",hash(report));
      binding.put("scopePlanSha256",hash(source.scopePlan));
      binding.set("evidenceConfigurationRef",OntologyPublicationSupport.metadataNode(inputRef));
      binding.set("priorNativeReview",proof.deepCopy());binding.putArray("observations");binding.remove("inheritedScopeRefs");
      ObjectNode pairReceipts=binding.putObject("nativeSavedMethodPairs")
          .put("schemaVersion","ontology-saved-native-method-pair-receipts");
      pairReceipts.set("targets",inherited.deepCopy());binding.put("inheritedModelStarts",inheritedStarts);
      ArrayNode taskOwners=binding.putArray("taskEvidenceOwners");exactOwners.forEach((address,owner)->
          taskOwners.addObject().put("taskRef",address.substring(0,address.indexOf('\n'))).put("runId",owner));
      binding.put("derivedViewSha256",hash(projectIssueGuidedMembership(source.handoff.directory(),current,source.handoff.sourcePacket(),source.scopePlan)));
      return new VerifiedNativeReviews(source.handoff,current,source.scopePlan,report,binding,source.original,source.graph,
          hash(goals),source.correctionSeeds,source.retainedProtection);
    }

    /** Exact cross-owner pairs; a new CHECK never disguises or resends an earlier CORRECT. */
    private VerifiedNativeReviews adoptSavedRelationSetPairs(ObjectNode declaration,PrivateModelJobResultStore journal,
        PrivateModelJobResultStore.ReadingBudgetBinding history,AnalysisRunId publicationRun,ArtifactReference inputRef) {
      requireFields(declaration,Set.of("schemaVersion","targets"));
      if(!source.goalsSha256.equals(hash(goals))||appendReviews||journal==null||history==null||publicationRun==null||inputRef==null
          ||!history.cohortId().equals(source.binding.path("cohortId").asText())||array(declaration,"targets").isEmpty())throw invalid("RELATION_SET_SAVED_CURRENT_AUTHORITY_REQUIRED");
      ObjectNode current=source.view.deepCopy();Set<String> seen=new HashSet<>(),applied=new HashSet<>();Map<String,String> exactOwners=new java.util.TreeMap<>(owners);
      ObjectNode report=N.objectNode().put("schemaVersion","native-saved-relation-set-pair-adoption").put("modelStarts",0).put("newModelStarts",0).put("startAttempts",0).put("unknownStarts",0);
      for(String field:List.of("tasks","sessions","supplements"))report.putArray(field);report.set("dispositions",source.report.path("dispositions").deepCopy());ArrayNode receipts=report.putArray("savedMethodPairs");
      // One owned snapshot per source boundary; no per-record directory restoration.
      ObjectNode directory=source.handoff.directory(),provenance=source.handoff.provenance(),packet=source.handoff.sourcePacket();
      ObjectNode currentValues=relationSetCurrentNativeValues(directory,source.view);Map<String,String> bodies=new LinkedHashMap<>();for(JsonNode body:packet.path("sourceUnits"))bodies.put(text(body,"sourceRef"),text(body,"text"));Map<String,ObjectNode> units=index(array(packet,"codeUnits"),"unitRef");
      for(JsonNode value:declaration.path("targets")) {
        ObjectNode target=asObject(value);requireFields(target,Set.of("recordRef","stableIdentity","sourceRun","sourceGoal","expectedCurrentSha256","correct","check"));
        String ref=text(target,"recordRef"),stable=text(target,"stableIdentity");AnalysisRunId correctOwner=AnalysisRunId.parse(text(target,"sourceRun"));
        if(!seen.add(ref)||!operationTargets.contains(ref)||correctOwner.equals(publicationRun)||!journal.isBoundTo(correctOwner,"ontology-refinement"))throw invalid("RELATION_SET_SAVED_OWNER_OR_TARGET_INVALID");
        ObjectNode savedGoal=readSavedMethodObject(object(target,"sourceGoal")),savedMap=object(savedGoal,"sourceMap"),wire=object(savedMap,"nativeRepairPolicy");
        if(!OntologyRefinementMaterial.usesRelationSetRepair(savedMap)||!ref.equals(wire.path("recordRef").asText())||!stable.equals(savedGoal.path("stableIdentity").asText())
            ||!stable.equals(wire.path("stableIdentity").asText())||!hash(currentNativeValue(ref)).equals(target.path("expectedCurrentSha256").asText())
            ||!target.path("expectedCurrentSha256").equals(wire.path("currentPreimageSha256")))throw invalid("RELATION_SET_SAVED_CURRENT_OR_IDENTITY_DRIFT");
        int round=savedGoal.path("nextRound").asInt();if(round<1||round>4||(round==4)!=savedMap.path("nativeSupplementalCorrectionAllowance").isObject())throw invalid("RELATION_SET_SAVED_ROUND_INVALID");
        ObjectNode correctDeclaration=object(target,"correct"),checkDeclaration=object(target,"check");
        requireFields(correctDeclaration,Set.of("taskRef","inputFingerprint","outcomeSha256","rawSha256","responseSha256","sourceBudget"));
        requireFields(checkDeclaration,Set.of("sourceRun","taskRef","inputFingerprint","outcomeSha256","rawSha256","responseSha256","sourceBudget"));
        var correctBudget=reopenNativeBudgetDescriptor(journal,object(correctDeclaration,"sourceBudget"));var checkBudget=reopenNativeBudgetDescriptor(journal,object(checkDeclaration,"sourceBudget"));
        journal.verifyOntologyReadingBudgetContinuation(history,correctBudget);journal.verifyOntologyReadingBudgetContinuation(correctBudget,checkBudget);
        PrivateModelJobResultStore.SupplementalCorrectionBinding allowance=null;
        if(round==4){allowance=OntologyRecordCorrectionLoop.nativeScopedSupplementalBinding(journal,savedGoal);journal.verifyOntologySupplementalCorrectionBinding(allowance,correctBudget);}
        ObjectNode authorizedBase=prepareSavedMethodGoalAuthority(ref,journal,allowance);
        if(!wire.equals(authorizedBase.at("/sourceMap/nativeRepairPolicy")))throw nativeSavedMethodPermissionDrift(wire,object(object(authorizedBase,"sourceMap"),"nativeRepairPolicy"));
        ObjectNode authorized=prepareNativeRelationSetGoal(authorizedBase,goals,directory,provenance,currentValues,proof);
        if(!savedMap.path("nativeRelationSetPolicy").equals(authorized.at("/sourceMap/nativeRelationSetPolicy")))throw invalid("RELATION_SET_SAVED_SET_PERMISSION_DRIFT");
        for(String field:List.of("scopeRef","sourceBasis","records","questions","allowedChanges","acceptedRecords","sourceMenu","sourceUnits","codeUnits","taskContexts","knownIssues","lockedRecordRefs"))
          if(!hash(savedGoal.path("input").path(field)).equals(hash(authorized.path("input").path(field))))throw invalid("RELATION_SET_SAVED_CURRENT_CONTEXT_DRIFT:"+field);
        AnalysisRunId checkOwner=AnalysisRunId.parse(text(checkDeclaration,"sourceRun"));if(checkOwner.equals(publicationRun))throw invalid("RELATION_SET_SAVED_OWNER_OR_TARGET_INVALID");
        ObjectNode correct=authenticateNativeReading(journal,correctOwner,text(correctDeclaration,"taskRef")),check=authenticateNativeReading(journal,checkOwner,text(checkDeclaration,"taskRef"));
        for(String role:List.of("correct","check")){ObjectNode expected=object(target,role).deepCopy();expected.remove(List.of("sourceBudget","sourceRun"));verifySavedMethodCapture(expected,"correct".equals(role)?correct:check,role.toUpperCase(java.util.Locale.ROOT));}
        LiveReading correctReading=authenticateLiveReading(correct,bodies,units,text(object(savedGoal,"input"),"sourceBasis"));
        LiveReading checkReading=authenticateLiveReading(check,bodies,units,text(object(savedGoal,"input"),"sourceBasis"));
        if(!"review-bound-source-evidence-by-local-claim".equals(checkReading.prepared().sourceMap().path("nativeRelationSetCheckMode").asText()))throw invalid("RELATION_SET_SAVED_FINITE_REVIEW_REQUIRED");
        String expectedTask="scoped-live-correct-"+hash((text(savedGoal,"scopeRef")+"\nCORRECT\n"+round).getBytes(StandardCharsets.UTF_8));
        if(!expectedTask.equals(correctDeclaration.path("taskRef").asText())||!wire.equals(correctReading.prepared().sourceMap().path("nativeRepairPolicy")))throw invalid("RELATION_SET_SAVED_CORRECT_IDENTITY_DRIFT");
        String receipt=nativeOriginalReceipt(directory,ref);journal.verifyOntologyNativeRecordCorrectionAnchor(history.sourceBasisSha256(),text(wire,"originalTaskKey"),text(wire,"category"),text(wire,"recordPath"),receipt,stable);
        ObjectNode origin=round==4?journal.ontologySupplementalCorrectionOrigin(allowance).orElseThrow(()->invalid("RELATION_SET_SAVED_ORIGIN_MISSING"))
            :journal.ontologyRefinementRecordAttemptOrigin(stable,round,3).orElseThrow(()->invalid("RELATION_SET_SAVED_ORIGIN_MISSING"));
        if(!correctOwner.value().equals(origin.path("runId").asText())||!correctDeclaration.path("taskRef").equals(origin.path("taskKey"))||!correctDeclaration.path("inputFingerprint").equals(origin.path("inputFingerprint")))throw invalid("RELATION_SET_SAVED_ORIGIN_DRIFT");
        try(var verified=journal.openCompletedOntologyReadingVerification(correctBudget)) {verified.verifyRecordStart(journal,correctBudget,stable,journal.ontologyReadingAttemptKey(correctOwner,"ontology-refinement",text(correctDeclaration,"taskRef"),text(correctDeclaration,"inputFingerprint")));}
        try(var verified=journal.openCompletedOntologyReadingVerification(checkBudget)) {verified.verifyStart(journal,checkBudget,checkOwner,text(checkDeclaration,"taskRef"),text(checkDeclaration,"inputFingerprint"));}
        ObjectNode session=N.objectNode().put("sessionRef",text(savedGoal,"scopeRef"));session.putArray("readings").add(correct).add(check);
        projectNativeRelationSetSession(current,savedGoal,session,applied,source.retainedProtection);
        putNativeTaskOwner(exactOwners,text(correctDeclaration,"taskRef"),correctOwner.value());putNativeTaskOwner(exactOwners,text(checkDeclaration,"taskRef"),checkOwner.value());
        ObjectNode accepted=target.deepCopy();accepted.remove("sourceGoal");accepted.put("sourceGoalSha256",text(object(target,"sourceGoal"),"sha256"));receipts.add(accepted);
      }
      int inherited=Math.multiplyExact(receipts.size(),2);report.put("inheritedModelStarts",inherited);
      ObjectNode binding=source.binding.deepCopy();binding.remove("privateInputRef");binding.put("schemaVersion","ontology-current-native-review-binding").put("recipeVersion","ontology-current-native-corrections")
          .put("evidenceRunId",publicationRun.value()).put("maxNewStarts",0).put("reviewReportSha256",hash(report)).put("scopePlanSha256",hash(source.scopePlan));
      binding.set("evidenceConfigurationRef",OntologyPublicationSupport.metadataNode(inputRef));binding.set("priorNativeReview",proof.deepCopy());binding.putArray("observations");binding.remove("inheritedScopeRefs");
      ObjectNode pairReceipts=binding.putObject("nativeSavedMethodPairs").put("schemaVersion","ontology-saved-native-relation-set-pair-receipts");pairReceipts.set("targets",receipts.deepCopy());binding.put("inheritedModelStarts",inherited);
      ArrayNode taskOwners=binding.putArray("taskEvidenceOwners");exactOwners.forEach((address,owner)->taskOwners.addObject().put("taskRef",address.substring(0,address.indexOf('\n'))).put("runId",owner));
      binding.put("derivedViewSha256",hash(projectIssueGuidedMembership(directory,current,packet,source.scopePlan)));
      return new VerifiedNativeReviews(source.handoff,current,source.scopePlan,report,binding,source.original,source.graph,hash(goals),source.correctionSeeds,source.retainedProtection);
    }

    /** A registered context target may gain only the mechanically witnessed current repair menu. */
    private ObjectNode prepareSavedMethodGoalAuthority(String ref,PrivateModelJobResultStore journal) {
      return prepareSavedMethodGoalAuthority(ref,journal,null);
    }
    private ObjectNode prepareSavedMethodGoalAuthority(String ref,PrivateModelJobResultStore journal,
        PrivateModelJobResultStore.SupplementalCorrectionBinding completedAllowance) {
      ObjectNode registered=null;
      for(JsonNode group:goals)for(JsonNode row:group.at("/input/records"))if(ref.equals(row.path("recordRef").asText())) {
        ObjectNode candidate=asObject(group);
        if(registered!=null) {
          JsonNode prior=index(array(object(registered,"input"),"records"),"recordRef").get(ref);
          if(!prior.at("/value/definition").equals(row.at("/value/definition"))
              || !prior.at("/value/nativeRef").equals(row.at("/value/nativeRef")))
            throw invalid("NATIVE_SAVED_METHOD_REGISTRATION_AMBIGUOUS");
        } else registered=candidate;
      }
      for(JsonNode candidate:goals)for(JsonNode question:candidate.at("/sourceMap/nativeDeclaredCurrentRepairQuestions"))
        if(ref.equals(question.path("recordRef").asText()))registered=asObject(candidate);
      if(registered==null || !index(array(source.handoff.directory(),"records"),"recordRef").containsKey(ref))
        throw invalid("NATIVE_SAVED_METHOD_TARGET_NOT_REGISTERED");
      ObjectNode group=nativeRepairContext(registered,source.view),map=object(group,"sourceMap");
      if(completedAllowance!=null) {
        ObjectNode descriptor=completedAllowance.descriptor(),anchor=object(object(map,"nativeRecordAnchors"),ref);
        if(!completedAllowance.stableIdentity().equals(anchor.path("stableIdentity").asText())
            || !descriptor.path("originalTaskRef").equals(anchor.path("originalTaskKey"))
            || !descriptor.path("category").equals(anchor.path("category")) || !descriptor.path("path").equals(anchor.path("recordPath"))
            || !nativeOriginalReceipt(source.handoff.directory(),ref).equals(descriptor.path("originalSourceReceiptSha256").asText()))
          throw invalid("NATIVE_SAVED_METHOD_ALLOWANCE_TARGET_DIFFERS");
        ObjectNode allowances=map.with("nativeSupplementalCorrectionAllowances");String stable=completedAllowance.stableIdentity();
        if(allowances.has(stable)&&!allowances.path(stable).equals(descriptor))throw invalid("NATIVE_SAVED_METHOD_ALLOWANCE_DRIFT");
        allowances.set(stable,descriptor);
      }
      for(JsonNode question:map.path("nativeDeclaredCurrentRepairQuestions"))if(ref.equals(question.path("recordRef").asText())) {
        ArrayNode result=N.arrayNode(),unresolved=N.arrayNode();
        appendDeclaredCurrentRepairGoal(result,unresolved,group,asObject(question),text(source.handoff.directory(),"sourceKey"),journal,false);
        if(result.size()!=1 || !unresolved.isEmpty())throw invalid("NATIVE_SAVED_METHOD_CURRENT_PERMISSION_UNAVAILABLE");
        return asObject(result.get(0));
      }
      if(!OntologyRecordCorrectionPolicy.NATIVE_EXPRESSION_WITH_KNOWN_ISSUES.equals(map.path("nativeExpressionRepairContract").asText())
          || !OntologyRefinementMaterial.usesRecordSpecificActualUseStrategy(map.path("nativeCurrentValidation").asText()))
        throw invalid("NATIVE_SAVED_METHOD_CURRENT_CONTRACT_REQUIRED");
      map.put("nativeCurrentSourceSha256",hash(proof)).put("nativeMissingMeasureReferenceRepair",true)
          .put("nativeRevisionClosure","reviewed-structural-issue-closure");
      ArrayNode dependencies=map.withArray("nativeDependencyRepairTargets");if(!containsText(dependencies,ref))dependencies.add(ref);
      ArrayNode local=N.arrayNode().add(group);Set<String> references=new LinkedHashSet<>();references.add(ref);
      for(JsonNode row:group.at("/input/records"))if("measures".equals(row.at("/value/nativeRef/category").asText()))references.add(text(row,"recordRef"));
      appendCurrentReferenceIssues(local,source.handoff.directory(),source.handoff.provenance(),source.view,List.copyOf(references));
      for(JsonNode row:group.at("/input/records"))if(references.contains(row.path("recordRef").asText()))
        asObject(map.path("currentReferenceDiagnostics").path(row.path("recordRef").asText())).put("namespaceReadable",
            source.handoff.provenance().path("taskAuthentication").path(row.at("/value/nativeRef/taskRef").asText()).path("readable").asBoolean());
      appendCurrentCitationIssues(local,source.handoff.sourcePacket(),source.view,List.of(ref));
      bindCurrentSummaryDiagnostics(local,source.scopePlan,Set.of(ref));
      JsonNode row=index(array(object(group,"input"),"records"),"recordRef").get(ref);
      if(!currentMechanicalIssue(group,row))throw invalid("NATIVE_SAVED_METHOD_CURRENT_ISSUE_REQUIRED");
      ArrayNode targets=map.withArray("currentValidationTargets");if(!containsText(targets,ref))targets.add(ref);
      ObjectNode result=nativeCorrectionGoals(local,source.view,text(source.handoff.directory(),"sourceKey"),journal,false,Set.of(ref));
      if(result.path("goals").size()!=1 || !result.path("unresolvedTargets").isEmpty())
        throw invalid("NATIVE_SAVED_METHOD_CURRENT_PERMISSION_UNAVAILABLE");
      return asObject(result.path("goals").get(0));
    }

    private static void verifySavedMethodCapture(ObjectNode expected,ObjectNode capture,String stage) {
      requireFields(expected,Set.of("taskRef","inputFingerprint","outcomeSha256","rawSha256","responseSha256"));
      ObjectNode outcome=object(capture,"outcome");
      if(!stage.equals(outcome.at("/metadata/sourceMap/scopedReadingTask/stage").asText())
          || !expected.path("taskRef").equals(outcome.path("taskKey"))
          || !expected.path("inputFingerprint").equals(capture.at("/started/inputFingerprint"))
          || !hash(outcome).equals(expected.path("outcomeSha256").asText())
          || !hash(capture.path("raw")).equals(expected.path("rawSha256").asText())
          || !hash(outcome.path("response")).equals(expected.path("responseSha256").asText()))
        throw invalid("NATIVE_SAVED_METHOD_CAPTURE_DRIFT");
    }

    private static IllegalArgumentException nativeSavedMethodPermissionDrift(ObjectNode saved,ObjectNode current) {
      IllegalArgumentException failure=invalid("NATIVE_SAVED_METHOD_PERMISSION_DRIFT");List<String> differences=new ArrayList<>();
      for(String field:List.of("schemaVersion","sourceBasisKey","originalTaskKey","category","recordPath","originalPreimageSha256",
          "originalRawSha256","originalResponseSha256","stableIdentity","recordRef","currentPreimageSha256","allowedFieldPaths",
          "lockedFieldPaths","endpointCandidates","operandCandidates","sourceOperandPaths","citationUnits"))
        if(!saved.path(field).equals(current.path(field)))differences.add(field);
      failure.addSuppressed(new IllegalStateException("savedPolicySha256="+hash(saved)+" currentPolicySha256="+hash(current)
          +" differingPolicyFields="+String.join(",",differences)));
      return failure;
    }

    private static ObjectNode readSavedMethodObject(ObjectNode declaration) {
      requireFields(declaration,Set.of("file","sha256"));
      try {
        java.nio.file.Path file=java.nio.file.Path.of(text(declaration,"file"));
        if(!file.isAbsolute() || !file.equals(file.normalize()) || !file.equals(file.toRealPath())
            || !java.nio.file.Files.isRegularFile(file,java.nio.file.LinkOption.NOFOLLOW_LINKS))
          throw invalid("NATIVE_SAVED_METHOD_FILE_INVALID");
        byte[] bytes=java.nio.file.Files.readAllBytes(file);
        if(!hash(bytes).equals(text(declaration,"sha256")))throw invalid("NATIVE_SAVED_METHOD_FILE_DRIFT");
        return asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(bytes)));
      } catch(java.io.IOException unavailable) {throw invalid("NATIVE_SAVED_METHOD_FILE_UNAVAILABLE");}
    }

    /** Freeze exact saved CORRECT identities, not new correction permission or a supplied afterimage. */
    public NativeCurrentCorrectionContext bindSavedCorrectionRechecks(ObjectNode declaration,PrivateModelJobResultStore journal,
        PrivateModelJobResultStore.ReadingBudgetBinding shared) {
      return bindSavedCorrectionRechecks(declaration,journal,shared,null);
    }
    public NativeCurrentCorrectionContext bindSavedCorrectionRechecks(ObjectNode declaration,PrivateModelJobResultStore journal,
        PrivateModelJobResultStore.ReadingBudgetBinding shared,org.sourceanalysis.app.artifact.RunStoreHandle runStore) {
      if(!source.goalsSha256.equals(hash(goals)) || appendReviews)throw invalid("NATIVE_SAVED_CORRECTION_AUTHORITY_REQUIRED");
      requireFields(declaration,Set.of("schemaVersion","targets"));
      if(!"ontology-saved-correction-rechecks".equals(text(declaration,"schemaVersion")) || array(declaration,"targets").isEmpty()
          || array(declaration,"targets").size()>operationTargets.size())throw invalid("NATIVE_SAVED_CORRECTION_AUTHORITY_REQUIRED");
      String strategy=goals.get(0).at("/sourceMap/nativeCurrentValidation").asText();
      for(JsonNode group:goals)if(!OntologyRefinementMaterial.usesRecordSpecificActualUseStrategy(strategy) || !strategy.equals(group.at("/sourceMap/nativeCurrentValidation").asText()))
        throw invalid("NATIVE_SAVED_CORRECTION_REVIEW_STRATEGY_REQUIRED");
      Set<String> seen=new HashSet<>();
      for(JsonNode target:declaration.path("targets")) {
        if(!seen.add(text(target,"recordRef")) || !operationTargets.contains(text(target,"recordRef")))throw invalid("NATIVE_SAVED_CORRECTION_OUTSIDE_SELECTION");
        SavedCorrectionReview prepared=savedCorrectionReview(asObject(target),journal,shared);
        if(target.has("savedCheck")) {
          if(runStore==null)throw invalid("NATIVE_SAVED_CHECK_OWNER_AUTHORITY_REQUIRED");
          ObjectNode saved=object(asObject(target),"savedCheck");
          var owner=org.sourceanalysis.app.artifact.RunStoreBootstrap.reopenPersistedAnalysisRunRequest(runStore,AnalysisRunId.parse(text(saved,"sourceRun")));
          if(!Set.of(org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED,org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED).contains(owner.analysisRun().lifecycleState())
              || owner.request().requestKind()!=org.sourceanalysis.app.runtime.AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
              || owner.request().ontologyInputs().operation()!=org.sourceanalysis.app.runtime.OntologyRunInputs.Operation.CATALOG
              || !owner.request().selectedSourceBasis().equals(source.handoff.basis())
              || !OntologyPublicationSupport.metadataNode(owner.request().ontologyInputs().modelExecutionConfigurationRef()).equals(saved.path("sourceConfigurationRef")))throw invalid("NATIVE_SAVED_CHECK_OWNER_DIFFERS");
          authenticateSavedCorrectionCheck(asObject(target),prepared,journal,shared);
        }
      }
      ArrayNode next=goals.deepCopy();object(asObject(next.get(0)),"sourceMap").set("nativeSavedCorrectionRechecks",declaration.deepCopy());
      var verified=new VerifiedNativeReviews(source.handoff,source.view,source.scopePlan,source.report,source.binding,source.original,source.graph,hash(next),source.correctionSeeds,source.retainedProtection);
      return new NativeCurrentCorrectionContext(verified,next,proof,owners,appendReviews,inheritedScopes,operationTargets);
    }
    public boolean hasSavedCorrectionRechecks() {return !goals.isEmpty() && goals.get(0).at("/sourceMap/nativeSavedCorrectionRechecks").isObject();}
    public boolean hasOnlySavedCorrectionChecks() {
      ArrayNode declarations=savedCorrectionDeclarations();
      for(JsonNode declaration:declarations)if(!declaration.has("savedCheck"))return false;
      return !declarations.isEmpty();
    }
    private ArrayNode savedCorrectionDeclarations() {
      if(!hasSavedCorrectionRechecks() || !source.goalsSha256.equals(hash(goals)))throw invalid("NATIVE_SAVED_CORRECTION_BINDING_REQUIRED");
      return array(object(object(asObject(goals.get(0)),"sourceMap"),"nativeSavedCorrectionRechecks"),"targets");
    }
    private record SavedCorrectionReview(ObjectNode capture,ObjectNode goal,OntologyRefinementInput.PreparedRead check) {}
    private JsonNode currentNativeValue(String ref) {
      if(source.view.at("/nativeCorrections/relationSetReplacementIndex").has(ref))throw invalid("NATIVE_RELATION_SET_TARGET_SUPERSEDED");
      JsonNode value=source.view.at("/nativeCorrections/currentDefinitions").path(ref);if(value.isObject())return value;
      for(JsonNode row:source.handoff.directory().path("records"))if(ref.equals(row.path("recordRef").asText()))return row.path("nativeValue");
      throw invalid("NATIVE_SAVED_CORRECTION_CURRENT_MISSING");
    }
    private SavedCorrectionReview savedCorrectionReview(ObjectNode declaration,PrivateModelJobResultStore journal,
        PrivateModelJobResultStore.ReadingBudgetBinding shared) {
      Set<String> fields=new HashSet<>(Set.of("recordRef","sourceRun","sourceTask","requestFingerprint","outcomeSha256","rawSha256","responseSha256","expectedCurrentSha256"));
      if(declaration.has("savedCheck"))fields.add("savedCheck");requireFields(declaration,fields);
      if(!shared.cohortId().equals(source.binding.path("cohortId").asText()))throw invalid("NATIVE_SAVED_CORRECTION_BUDGET_DIFFERS");
      String ref=text(declaration,"recordRef"),task=text(declaration,"sourceTask");AnalysisRunId owner=AnalysisRunId.parse(text(declaration,"sourceRun"));
      ObjectNode capture=authenticateNativeReading(journal,owner,task),outcome=object(capture,"outcome"),map=object(object(outcome,"metadata"),"sourceMap"),wire=object(map,"nativeRepairPolicy");
      if(!"CORRECT".equals(map.at("/scopedReadingTask/stage").asText()) || !ref.equals(wire.path("recordRef").asText())
          || !hash(outcome).equals(text(declaration,"outcomeSha256")) || !hash(capture.path("raw")).equals(text(declaration,"rawSha256"))
          || !hash(outcome.path("response")).equals(text(declaration,"responseSha256"))
          || !text(declaration,"requestFingerprint").equals(capture.at("/started/inputFingerprint").asText()))throw invalid("NATIVE_SAVED_CORRECTION_CAPTURE_DRIFT");
      ObjectNode input=OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(outcome,"request"),"inputBase64")))),map);
      if(!source.handoff.directory().path("sourceKey").equals(wire.path("sourceBasisKey")) || !wire.path("sourceBasisKey").equals(input.path("sourceBasis")))throw invalid("NATIVE_SAVED_CORRECTION_SOURCE_DIFFERS");
      ObjectNode anchor=null;for(JsonNode group:goals){JsonNode candidate=group.at("/sourceMap/nativeRecordAnchors").path(ref);if(candidate.isObject()){if(anchor!=null&&!anchor.equals(candidate))throw invalid("NATIVE_SAVED_CORRECTION_ANCHOR_AMBIGUOUS");anchor=asObject(candidate);}}
      if(anchor==null)throw invalid("NATIVE_SAVED_CORRECTION_ANCHOR_MISSING");
      for(String field:List.of("sourceBasisKey","originalTaskKey","category","recordPath","originalPreimageSha256","originalRawSha256","originalResponseSha256","stableIdentity"))if(!anchor.path(field).equals(wire.path(field)))throw invalid("NATIVE_SAVED_CORRECTION_ANCHOR_DRIFT");
      String before=text(wire,"currentPreimageSha256");JsonNode current=currentNativeValue(ref);
      if(!before.equals(hash(current)) || !before.equals(text(declaration,"expectedCurrentSha256")))throw invalid("NATIVE_SAVED_CORRECTION_CURRENT_DRIFT");
      ObjectNode original=index(array(source.handoff.directory(),"records"),"recordRef").get(ref);
      if(original==null || !text(wire,"originalPreimageSha256").equals(hash(original.path("nativeValue")))
          || !text(wire,"originalTaskKey").equals(original.at("/nativeRef/taskRef").asText())
          || !text(wire,"category").equals(original.at("/nativeRef/category").asText())
          || !text(wire,"recordPath").equals(original.at("/nativeRef/path").asText()))throw invalid("NATIVE_SAVED_CORRECTION_ORIGINAL_DRIFT");
      Map<String,String> bodies=new LinkedHashMap<>();for(JsonNode body:source.handoff.sourcePacket().path("sourceUnits"))bodies.put(text(body,"sourceRef"),text(body,"text"));
      authenticateLiveReading(capture,bodies,index(array(source.handoff.sourcePacket(),"codeUnits"),"unitRef"),text(input,"sourceBasis"));
      String stable=text(wire,"stableIdentity");ObjectNode goal=N.objectNode().put("stableIdentity",stable).put("scopeRef",text(input,"scopeRef")).put("nextRound",map.at("/recordCorrection/round").asInt());goal.set("input",input);goal.set("sourceMap",map);
      String receipt=nativeOriginalReceipt(source.handoff.directory(),ref);journal.verifyOntologyNativeRecordCorrectionAnchor(shared.sourceBasisSha256(),text(wire,"originalTaskKey"),text(wire,"category"),text(wire,"recordPath"),receipt,stable);
      int round=map.at("/recordCorrection/round").asInt();ObjectNode origin=nativeCorrectionAttemptOrigin(journal,goal,round).orElseThrow(()->invalid("NATIVE_SAVED_CORRECTION_ORIGIN_MISSING"));
      if(!owner.value().equals(origin.path("runId").asText()) || !task.equals(origin.path("taskKey").asText())
          || !text(declaration,"requestFingerprint").equals(origin.path("inputFingerprint").asText()))throw invalid("NATIVE_SAVED_CORRECTION_ORIGIN_DRIFT");
      try(var verification=journal.openCompletedOntologyReadingVerification(shared)) {
        verification.verifyRecordStart(journal,shared,stable,journal.ontologyReadingAttemptKey(owner,"ontology-refinement",task,text(declaration,"requestFingerprint")));
      }
      ObjectNode response=object(outcome,"response");ArrayNode atoms=OntologyRefinementMaterial.scopedLiveAtoms(response);
      if(atoms.size()!=1 || !"NATIVE_REPAIR".equals(atoms.get(0).at("/value/statement/kind").asText()) || !ref.equals(atoms.get(0).at("/value/statement/targetRef").asText()))throw invalid("NATIVE_SAVED_CORRECTION_PROPOSAL_DRIFT");
      ObjectNode after=OntologyRecordCorrectionPolicy.reopenNativeRepair(wire).applyWithSources(asObject(current),object(asObject(atoms.get(0).at("/value/statement")),"changes"),input);
      verifySavedCorrectionDependencies(ref,after,input);
      ObjectNode checkInput=input.deepCopy();checkInput.remove(List.of("priorProposal","errors","lockedRecordRefs"));checkInput.set("actualProposal",response.deepCopy());checkInput.set("atoms",atoms);
      String strategy=goals.get(0).at("/sourceMap/nativeCurrentValidation").asText();if(!OntologyRefinementMaterial.usesRecordSpecificActualUseStrategy(strategy))throw invalid("NATIVE_SAVED_CORRECTION_REVIEW_STRATEGY_REQUIRED");
      ObjectNode seed=declaration.deepCopy();seed.remove("savedCheck");seed.put("strategy",strategy).put("currentParentSha256",hash(proof));String key="scoped-live-check-"+hash(seed);checkInput.put("taskRef",key);
      ObjectNode checkMap=map.deepCopy().put("nativeCurrentValidation",strategy);checkMap.remove("recordCorrection");object(checkMap,"scopedReadingTask").put("taskKey",key).put("stage","CHECK");
      return new SavedCorrectionReview(capture,goal,OntologyRefinementMaterial.prepareScopedLive("CHECK",checkInput,checkMap));
    }
    private void verifySavedCorrectionDependencies(String target,ObjectNode after,ObjectNode input) {
      Map<String,ObjectNode> supplied=index(array(input,"records"),"recordRef"),normalized=index(array(object(source.view,"effectiveCatalog"),"records"),"id");Map<String,String> addresses=new LinkedHashMap<>();
      for(JsonNode row:input.path("records")){String previous=addresses.putIfAbsent(hash(row.path("nativeRef")),text(row,"recordRef"));if(previous!=null&&!previous.equals(row.path("recordRef").asText()))throw invalid("NATIVE_SAVED_CORRECTION_DEPENDENCY_AMBIGUOUS");}
      List<String> pending=new ArrayList<>(List.of(target));Set<String> seen=new HashSet<>();
      for(int i=0;i<pending.size();i++) {
        String ref=pending.get(i);if(!seen.add(ref))continue;if(seen.size()>256)throw invalid("NATIVE_SAVED_CORRECTION_DEPENDENCY_LIMIT");
        ObjectNode row=supplied.get(ref),projected=normalized.get(ref);if(row==null||projected==null)throw invalid("NATIVE_SAVED_CORRECTION_DEPENDENCY_MISSING");
        if(!row.path("value").equals(currentNativeValue(ref)))throw invalid("NATIVE_SAVED_CORRECTION_DEPENDENCY_DRIFT");
        ArrayNode occurrences=N.arrayNode();collectNativeDependencyOccurrences(ref.equals(target)?after:row.path("value"),"",occurrences,0);
        for(JsonNode occurrence:occurrences){String dependency=addresses.get(hash(occurrence.path("reference")));if(dependency==null)throw invalid("NATIVE_SAVED_CORRECTION_DEPENDENCY_MISSING");pending.add(dependency);}
        for(String field:List.of("fromRef","toRef","ownerRef"))if(projected.path(field).isTextual()&&!projected.path(field).asText().isBlank())pending.add(projected.path(field).asText());
      }
    }
    private ObjectNode authenticateSavedCorrectionCheck(ObjectNode declaration,SavedCorrectionReview prepared,
        PrivateModelJobResultStore journal,PrivateModelJobResultStore.ReadingBudgetBinding shared) {
      ObjectNode saved=object(declaration,"savedCheck");
      requireFields(saved,Set.of("sourceRun","sourceTask","requestFingerprint","outcomeSha256","rawSha256","responseSha256","sourceConfigurationRef"));
      AnalysisRunId owner=AnalysisRunId.parse(text(saved,"sourceRun"));String task=text(saved,"sourceTask");
      ObjectNode capture=authenticateNativeReading(journal,owner,task),outcome=object(capture,"outcome");
      if(!task.equals(prepared.check().request().taskId()) || !hash(outcome).equals(text(saved,"outcomeSha256"))
          || !hash(capture.path("raw")).equals(text(saved,"rawSha256")) || !hash(outcome.path("response")).equals(text(saved,"responseSha256"))
          || !saved.path("requestFingerprint").equals(capture.at("/started/inputFingerprint"))
          || !prepared.check().sourceMap().equals(outcome.at("/metadata/sourceMap")))throw invalid("NATIVE_SAVED_CHECK_CAPTURE_DIFFERS");
      Map<String,String> bodies=new LinkedHashMap<>();for(JsonNode source:prepared.check().input().path("sourceUnits"))bodies.put(text(source,"sourceRef"),text(source,"text"));
      LiveReading actual=authenticateLiveReading(capture,bodies,index(array(prepared.check().input(),"codeUnits"),"unitRef"),text(prepared.check().input(),"sourceBasis"));
      if(!actual.prepared().request().equals(prepared.check().request()))throw invalid("NATIVE_SAVED_CHECK_REQUEST_DIFFERS");
      try(var verification=journal.openCompletedOntologyReadingVerification(shared)){verification.verifyStart(journal,shared,owner,task,text(saved,"requestFingerprint"));}
      return capture;
    }
    public ObjectNode executeSavedCorrectionChecks(AnalysisRunId run,OntologyRefinementInput.Scope scope,OntologyRefinementInput.Budget budget,
        PrivateModelJobResultStore.ReadingBudgetBinding shared,OntologyBusinessRefiner refiner,PrivateModelJobResultStore journal,int maxStarts) {
      if(!journal.isBoundTo(run,"ontology-refinement"))throw invalid("NATIVE_SAVED_CORRECTION_EXECUTION_OWNER");
      if(refiner!=null)refiner.requireJournal(run,journal);
      ArrayNode declarations=savedCorrectionDeclarations();List<OntologyRefinementInput.PreparedRead> checks=new ArrayList<>();
      Map<String,ObjectNode> savedCaptures=new LinkedHashMap<>();
      for(JsonNode row:declarations){ObjectNode declaration=asObject(row);SavedCorrectionReview prepared=savedCorrectionReview(declaration,journal,shared);
        if(declaration.has("savedCheck")){if(run.value().equals(declaration.at("/savedCheck/sourceRun").asText()))throw invalid("NATIVE_SAVED_CHECK_OWNER_CURRENT");savedCaptures.put(text(declaration,"recordRef"),authenticateSavedCorrectionCheck(declaration,prepared,journal,shared));}
        else checks.add(prepared.check());}
      if(!checks.isEmpty()&&refiner==null)throw invalid("NATIVE_SAVED_CORRECTION_PROVIDER_REQUIRED");
      if(maxStarts<checks.size())throw invalid("NATIVE_SAVED_CORRECTION_START_LIMIT");
      var results=checks.isEmpty()?List.<OntologyRefinementInput.ReadingResult>of():refiner.executeScopedLive(scope,budget,checks,Map.of(),shared);
      if(results.size()!=checks.size())throw invalid("NATIVE_SAVED_CORRECTION_RESULT_MISSING");
      ObjectNode report=N.objectNode().put("schemaVersion","native-saved-correction-recheck-execution");ArrayNode tasks=report.putArray("tasks"),rows=report.putArray("savedCorrectionRechecks");int started=0,unknown=0,at=0;
      for(JsonNode value:declarations){ObjectNode declaration=asObject(value);boolean reused=declaration.has("savedCheck");ObjectNode result=reused?object(savedCaptures.get(text(declaration,"recordRef")),"outcome"):results.get(at++).toJson();
        String task=text(result,"taskKey");ObjectNode row=declaration.deepCopy().put("checkTaskRef",task).put("checkOutcomeSha256",hash(result));
        if(reused)row.put("checkSourceRun",declaration.at("/savedCheck/sourceRun").asText());
        else{if(!checks.get(at-1).request().taskId().equals(task))throw invalid("NATIVE_SAVED_CORRECTION_RESULT_DRIFT");tasks.add(task);if(result.at("/metadata/requestStarted").asBoolean()){started++;if(!result.at("/metadata/requestEnded").asBoolean())unknown++;}}
        rows.add(row);}
      report.put("modelStarts",started).put("newModelStarts",started).put("startAttempts",started).put("unknownStarts",unknown);report.putArray("sessions");report.putArray("supplements");report.set("dispositions",source.report.path("dispositions").deepCopy());return report;
    }
    private VerifiedNativeReviews reopenSavedCorrectionChecks(ObjectNode report,PrivateModelJobResultStore journal,AnalysisRunId run,
        PrivateModelJobResultStore.ReadingBudgetBinding shared,int maxStarts,ArtifactReference inputRef) {
      if(!"native-saved-correction-recheck-execution".equals(report.path("schemaVersion").asText()))throw invalid("NATIVE_SAVED_CORRECTION_REPORT_REQUIRED");
      ArrayNode declarations=savedCorrectionDeclarations(),rows=array(report,"savedCorrectionRechecks");if(rows.size()!=declarations.size()||!report.path("dispositions").equals(source.report.path("dispositions")))throw invalid("NATIVE_SAVED_CORRECTION_REPORT_DRIFT");
      ObjectNode view=source.view.deepCopy(),layer=object(view,"nativeCorrections");layer.withArray("candidates");layer.withArray("amendments");layer.with("currentDefinitions");Set<String> applied=new HashSet<>();Map<String,String> exactOwners=new java.util.TreeMap<>(owners);ArrayNode tasks=N.arrayNode();int started=0,unknown=0;
      try(var verification=journal.openCompletedOntologyReadingVerification(shared)){for(int i=0;i<rows.size();i++){
        ObjectNode row=asObject(rows.get(i)),declaration=asObject(declarations.get(i));SavedCorrectionReview saved=savedCorrectionReview(declaration,journal,shared);String key=saved.check().request().taskId();boolean reused=declaration.has("savedCheck");
        AnalysisRunId owner=reused?AnalysisRunId.parse(declaration.at("/savedCheck/sourceRun").asText()):run;
        if(reused&&owner.equals(run))throw invalid("NATIVE_SAVED_CHECK_OWNER_CURRENT");ObjectNode check=reused?authenticateSavedCorrectionCheck(declaration,saved,journal,shared):authenticateNativeReading(journal,run,key),outcome=object(check,"outcome");
        ObjectNode expected=declaration.deepCopy().put("checkTaskRef",key).put("checkOutcomeSha256",hash(outcome));if(reused)expected.put("checkSourceRun",owner.value());if(!expected.equals(row))throw invalid("NATIVE_SAVED_CORRECTION_REPORT_DRIFT");
        Map<String,String> bodies=new LinkedHashMap<>();for(JsonNode body:saved.check().input().path("sourceUnits"))bodies.put(text(body,"sourceRef"),text(body,"text"));authenticateLiveReading(check,bodies,index(array(saved.check().input(),"codeUnits"),"unitRef"),text(saved.check().input(),"sourceBasis"));
        if(!saved.check().sourceMap().equals(outcome.at("/metadata/sourceMap")))throw invalid("NATIVE_SAVED_CORRECTION_CHECK_BINDING_DRIFT");verification.verifyStart(journal,shared,owner,key,text(object(check,"started"),"inputFingerprint"));
        ObjectNode session=N.objectNode();session.putArray("readings").add(saved.capture()).add(check);projectNativeRepairSession(view,saved.goal(),session,layer,applied,source.retainedProtection);putNativeTaskOwner(exactOwners,text(declaration,"sourceTask"),text(declaration,"sourceRun"));putNativeTaskOwner(exactOwners,key,owner.value());
        if(!reused){tasks.add(key);if(outcome.at("/metadata/requestStarted").asBoolean()){started++;if(!outcome.at("/metadata/requestEnded").asBoolean())unknown++;}}
      }}
      for(String name:List.of("modelStarts","newModelStarts","startAttempts"))if(report.path(name).asInt(-1)!=started)throw invalid("NATIVE_SAVED_CORRECTION_COUNT_DRIFT");
      if(started>maxStarts||report.path("unknownStarts").asInt(-1)!=unknown||!tasks.equals(report.path("tasks"))||!report.path("sessions").isEmpty()||!report.path("supplements").isEmpty())throw invalid("NATIVE_SAVED_CORRECTION_REPORT_DRIFT");
      ObjectNode binding=source.binding.deepCopy();binding.remove("privateInputRef");binding.put("schemaVersion","ontology-current-native-review-binding").put("recipeVersion","ontology-current-native-corrections").put("evidenceRunId",run.value()).put("maxNewStarts",maxStarts).put("reviewReportSha256",hash(report));binding.set("evidenceConfigurationRef",OntologyPublicationSupport.metadataNode(inputRef));binding.set("priorNativeReview",proof.deepCopy());binding.putArray("observations");ArrayNode taskOwners=binding.putArray("taskEvidenceOwners");exactOwners.forEach((address,owner)->taskOwners.addObject().put("taskRef",address.substring(0,address.indexOf('\n'))).put("runId",owner));
      for(JsonNode declaration:declarations)if(declaration.has("savedCheck")){JsonNode ref=declaration.at("/savedCheck/sourceConfigurationRef");ArrayNode refs=binding.withArray("savedCheckConfigurationRefs");if(java.util.stream.StreamSupport.stream(refs.spliterator(),false).noneMatch(ref::equals))refs.add(ref.deepCopy());}
      binding.put("derivedViewSha256",hash(projectIssueGuidedMembership(source.handoff.directory(),view,source.handoff.sourcePacket(),source.scopePlan)));
      return new VerifiedNativeReviews(source.handoff,view,source.scopePlan,report.deepCopy(),binding,source.original,source.graph,hash(goals),source.correctionSeeds,source.retainedProtection);
    }
    public NativeCorrectionProgress beginNativeCorrections(ObjectNode decisions,PrivateModelJobResultStore journal,
        AnalysisRunId run,PrivateModelJobResultStore.ReadingBudgetBinding shared) {
      return operationSource().beginNativeCorrections(goals,decisions,journal,run,shared);
    }
    /** Rebuild the current afterimage from its genuine predecessor and this run's actual captures. */
    public VerifiedNativeReviews reopen(ObjectNode report,PrivateModelJobResultStore journal,AnalysisRunId run,
        PrivateModelJobResultStore.ReadingBudgetBinding shared,int maxStarts,ArtifactReference currentInput) {
      if(!source.goalsSha256.equals(hash(goals)) || !journal.isBoundTo(run,"ontology-refinement")
          || maxStarts<1 || maxStarts>shared.maxStarts())throw invalid("NATIVE_CURRENT_EXECUTION_AUTHORITY_REQUIRED");
      requireCurrentDispatchBudget(journal,shared);
      if (!goals.isEmpty() && OntologyRefinementMaterial.usesReadOnlyClaimReview(goals.get(0).path("sourceMap")))
        return reopenExistingClaimReviews(report, journal, run, shared, maxStarts, currentInput);
      if(hasSavedCorrectionRechecks())return reopenSavedCorrectionChecks(report,journal,run,shared,maxStarts,currentInput);
      ObjectNode initial=report.has("initialExecution")?object(report,"initialExecution"):report;
      if(!appendReviews)for(String field:List.of("modelStarts","newModelStarts","startAttempts","unknownStarts"))
        if(initial.path(field).asInt(-1)!=0)throw invalid("NATIVE_CURRENT_INITIAL_REDISPATCH");
      ArrayNode sessions=OntologyRecordCorrectionLoop.reopenScopedLiveSessions(journal,run,goals,initial,shared,maxStarts);
      ArrayNode observations=OntologyRecordCorrectionLoop.reopenScopedLiveObservations(journal,run,goals,initial,shared,maxStarts);
      if(!appendReviews && !sessions.isEmpty() || !nativeSessionClaimsMatch(sessions,initial.path("sessions")))
        throw invalid("NATIVE_CURRENT_INITIAL_SESSION_DRIFT");
      ObjectNode current=source.view.deepCopy();
      if(appendReviews) {
        Map<String,String> bodies=new LinkedHashMap<>();for(JsonNode body:source.handoff.sourcePacket().path("sourceUnits"))
          bodies.put(text(body,"sourceRef"),text(body,"text"));
        Map<String,ObjectNode> units=index(array(source.handoff.sourcePacket(),"codeUnits"),"unitRef");
        Map<String,ObjectNode> groups=index(goals,"scopeRef");
        for(JsonNode session:sessions)for(JsonNode row:session.path("readings")) {
          String task=row.at("/outcome/taskKey").asText();JsonNode saved=groups.get(text(session,"sessionRef")).at("/sourceMap/savedNativeProposal");
          AnalysisRunId owner=saved.isObject()&&task.equals(saved.path("sourceTask").asText())?AnalysisRunId.parse(text(saved,"sourceRun")):run;
          if(!row.equals(authenticateNativeReading(journal,owner,task)))throw invalid("NATIVE_CURRENT_CAPTURE_DRIFT");
          authenticateLiveReading(asObject(row),bodies,units,source.handoff.basis().snapshotId().value());
        }
        Set<String> renewed=new LinkedHashSet<>();
        for(JsonNode goal:goals)goal.at("/sourceMap/nativeCurrentReview").fieldNames().forEachRemaining(renewed::add);
        for(JsonNode goal:goals)goal.at("/sourceMap/nativeMemberWholePriorBatch").fieldNames().forEachRemaining(renewed::add);
        current=projectNativeReviewedMembers(source.view,sessions,true,renewed);
        attachNativePresentation(current,source.scopePlan);
      }
      ArrayNode authenticatedCorrections=N.arrayNode();
      if(report.has("correctionDecisions")) {
        ObjectNode decisions=object(report,"correctionDecisions");
        if(!decisions.equals(journal.readActivityReadingPlan("native-review-correction-decisions").orElse(null)))
          throw invalid("NATIVE_CURRENT_DECISIONS_DRIFT");
        ArrayNode rows=array(report,"recordCorrections");
        if(!nativeAggregateReport(initial,decisions,rows).equals(report))throw invalid("NATIVE_CURRENT_REPORT_DRIFT");
        List<String> proofTargets=operationTargets;
        if(readOnlyCorrectionMetadata(goals,rows)) {
          List<String> savedSeeds=new ArrayList<>();for(JsonNode seed:decisions.path("prioritySeeds"))savedSeeds.add(seed.asText());
          if(savedSeeds.equals(source.correctionSeeds))proofTargets=source.correctionSeeds;
        }
        authenticatedCorrections=reopenNativeCorrections(source.handoff,goals,current,journal,run,shared,decisions,rows,proofTargets,source.retainedProtection);
      }
      if(report.path("startAttempts").asInt(-1)<0 || report.path("startAttempts").asInt()>maxStarts)
        throw invalid("NATIVE_CURRENT_START_LIMIT");
      Map<String,String> exactOwners=new java.util.TreeMap<>(owners);
      for(JsonNode task:report.path("tasks"))putNativeTaskOwner(exactOwners,task.asText(),run.value());
      ObjectNode binding=source.binding.deepCopy();binding.remove("privateInputRef");
      binding.put("schemaVersion","ontology-current-native-review-binding").put("recipeVersion","ontology-current-native-corrections")
          .put("evidenceRunId",run.value()).put("maxNewStarts",maxStarts).put("reviewReportSha256",hash(report));
      binding.put("cohortId",shared.cohortId());
      binding.set("evidenceConfigurationRef",OntologyPublicationSupport.metadataNode(currentInput));
      binding.set("priorNativeReview",proof.deepCopy());binding.set("observations",observations);
      if(appendReviews) {
        inheritedScopes.forEach(binding.putArray("inheritedScopeRefs")::add);
        binding.put("scopePlanSha256",hash(source.scopePlan));
      } else binding.remove("inheritedScopeRefs");
      ArrayNode taskOwners=binding.putArray("taskEvidenceOwners");
      exactOwners.forEach((address,owner)->taskOwners.addObject().put("taskRef",address.substring(0,address.indexOf('\n'))).put("runId",owner));
      binding.put("derivedViewSha256",hash(projectIssueGuidedMembership(source.handoff.directory(),current,source.handoff.sourcePacket(),source.scopePlan)));
      var verified=new VerifiedNativeReviews(source.handoff,current,source.scopePlan,report.deepCopy(),binding,
          source.original,source.graph,hash(goals),source.correctionSeeds,source.retainedProtection);
      verified.authenticatedCorrectionSessions=authenticatedCorrections;
      return verified;
    }

    private VerifiedNativeReviews reopenExistingClaimReviews(ObjectNode report, PrivateModelJobResultStore journal, AnalysisRunId run,
        PrivateModelJobResultStore.ReadingBudgetBinding shared, int maximum, ArtifactReference configuration) {
      ArrayNode sessions = OntologyRecordCorrectionLoop.reopenScopedLiveSessions(journal, run, goals, report, shared, maximum);
      if (!nativeSessionClaimsMatch(sessions, report.path("sessions"))) throw invalid("EXISTING_CLAIM_SESSION_DRIFT");
      for (JsonNode goal : goals) {
        for (JsonNode row : goal.at("/input/records")) if (!row.path("value").equals(currentNativeValue(text(asObject(row), "recordRef"))))
          throw invalid("EXISTING_CLAIM_CURRENT_PREIMAGE_DRIFT");
        if (!hash(proof).equals(goal.at("/sourceMap/existingClaimAuthority/currentSourceProofSha256").asText()))
          throw invalid("EXISTING_CLAIM_AUTHORITY_DRIFT");
        if (OntologyRefinementMaterial.usesProgramMaterialReview(goal.path("sourceMap"))) {
          ObjectNode input = asObject(goal.path("input"));
          ObjectNode inventory = OntologyRefinementMaterial.programMaterialInventory(input);
          if (!inventory.path("definitionAvailability").equals(input.at("/providedEvidence/definitionAvailability"))
              || !inventory.path("materialRequestMenu").equals(input.at("/providedEvidence/materialRequestMenu"))
              || !inventory.path("preparationErrors").isEmpty())
            throw invalid("PROGRAM_MATERIAL_INVENTORY_DRIFT");
        }
      }
      boolean readingDriven = !goals.isEmpty()
          && OntologyRefinementMaterial.usesReadingDrivenClaimReview(goals.get(0).path("sourceMap"));
      boolean programMaterial = !goals.isEmpty()
          && OntologyRefinementMaterial.usesProgramMaterialReview(goals.get(0).path("sourceMap"));
      ObjectNode binding = source.binding.deepCopy(); binding.remove("privateInputRef");
      binding.put("schemaVersion", "ontology-current-native-review-binding").put("recipeVersion", "ontology-current-native-corrections")
          .put("evidenceRunId", run.value()).put("reviewReportSha256", hash(report)).put("cohortId", shared.cohortId())
          .put("existingClaimReviewContract", readingDriven ? OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT
              : programMaterial ? OntologyRefinementMaterial.PROGRAM_MATERIAL_CONTRACT : OntologyRefinementMaterial.EXISTING_CLAIM_CONTRACT);
      binding.set("evidenceConfigurationRef", OntologyPublicationSupport.metadataNode(configuration)); binding.set("priorNativeReview", proof.deepCopy());
      binding.set("existingClaimReviews", existingClaimReceipts(goals, sessions));
      binding.set("observations", OntologyRecordCorrectionLoop.reopenScopedLiveObservations(journal, run, goals, report, shared, maximum));
      binding.put("derivedViewSha256", hash(readingDriven ? source.view : source.derivedView()));
      ArrayNode taskOwners = binding.putArray("taskEvidenceOwners"); Map<String, String> exactOwners = new java.util.TreeMap<>(owners);
      for (JsonNode task : report.path("tasks")) putNativeTaskOwner(exactOwners, task.asText(), run.value());
      exactOwners.forEach((key, owner) -> taskOwners.addObject().put("taskRef", key.substring(0, key.indexOf('\n'))).put("runId", owner));
      return new VerifiedNativeReviews(source.handoff, source.view, source.scopePlan, report.deepCopy(), binding,
          source.original, source.graph, hash(goals), source.correctionSeeds,source.retainedProtection);
    }
  }

  /** Opinion agreement is reported separately from business truth and never becomes adoption. */
  private static ArrayNode existingClaimReceipts(ArrayNode goals, ArrayNode sessions) {
    Map<String, ObjectNode> indexed = index(sessions, "sessionRef"); ArrayNode receipts = N.arrayNode();
    for (JsonNode goal : goals) {
      JsonNode session = indexed.get(goal.path("scopeRef").asText());
      Map<String, JsonNode> stages = new LinkedHashMap<>();
      if (session != null) for (JsonNode row : session.path("readings")) {
        String stage = row.at("/outcome/metadata/sourceMap/scopedReadingTask/stage").asText();
        if (!Set.of("READ", "CHECK").contains(stage) || stages.putIfAbsent(stage, row) != null) throw invalid("EXISTING_CLAIM_PAIR_DUPLICATE");
      }
      for (JsonNode question : goal.at("/input/questions")) {
        String id = question.path("questionRef").asText(); ObjectNode row = receipts.addObject().put("questionRef", id)
            .put("scopeRef", goal.path("scopeRef").asText()).put("adoption", "NOT_APPLIED");
        row.set("targetRefs", question.path("targetRefs").deepCopy()); row.set("reviewedFields", question.path("reviewedFields").deepCopy());
        row.put("providedEvidenceSha256", hash(goal.at("/input/providedEvidence")));
        boolean programMaterial = OntologyRefinementMaterial.usesProgramMaterialReview(goal.path("sourceMap"));
        if (programMaterial) row.set("programMaterialPreparation", goal.at("/sourceMap/programMaterialPreparation").deepCopy());
        ObjectNode before = row.putObject("currentPreimageSha256");
        for (JsonNode target : question.path("targetRefs")) for (JsonNode record : goal.at("/input/records"))
          if (target.equals(record.path("recordRef"))) before.put(target.asText(), hash(record.path("value")));
        String read = null, check = null;
        for (String stage : List.of("READ", "CHECK")) if (stages.containsKey(stage)) {
          JsonNode saved = stages.get(stage), answer = saved.at("/outcome/response/questionAnswers").path(id);
          String conclusion = answer.path("conclusion").asText();
          if (!Set.of("SUPPORTED", "CONTRADICTED", "UNRESOLVED").contains(conclusion)) throw invalid("EXISTING_CLAIM_ANSWER_MISSING");
          row.put(stage.equals("READ") ? "readConclusion" : "checkConclusion", conclusion);
          ObjectNode opinion = row.putObject(stage.equals("READ") ? "reading" : "independentCheck")
              .put("taskRef", saved.at("/outcome/taskKey").asText()).put("responseSha256", hash(saved.at("/outcome/response")));
          if (OntologyRefinementMaterial.usesReadingDrivenClaimReview(goal.path("sourceMap"))
              && "ALL_MODEL_RECORDS".equals(goal.at("/sourceMap/ordinaryReviewScope").asText()))
            opinion.set("answer", answer.deepCopy());
          if (programMaterial) {
            opinion.put("answerSha256", hash(answer));
            ArrayNode verifiedRequests = opinion.putArray("materialRequests");
            ArrayNode unknowns = opinion.putArray("businessUnknowns");
            for (JsonNode unknown : answer.path("businessUnknowns")) {
              ObjectNode item = unknowns.addObject().put("statementSha256", hash(unknown.path("statement")));
              item.set("relevantFields", unknown.path("relevantFields").deepCopy());
            }
            JsonNode menu = goal.at("/input/providedEvidence/materialRequestMenu");
            Set<String> seen = new HashSet<>(), targets = new HashSet<>(), direct = new HashSet<>();
            for (JsonNode target : question.path("targetRefs")) targets.add(target.asText());
            int index = 0;
            for (JsonNode record : goal.at("/input/records")) {
              if (targets.contains(record.path("recordRef").asText()) && "relations".equals(record.path("category").asText()))
                for (String field : List.of("fromEntityRef", "toEntityRef"))
                  if (record.path("value").has(field)) direct.add("/records/" + index + "/value/" + field);
              index++;
            }
            for (JsonNode requested : answer.path("materialRequests")) {
              String key = requested.asText(); JsonNode item = menu.path(key);
              boolean relevant = false;
              for (JsonNode at : item.path("referenceAts")) if (direct.contains(at.asText())) relevant = true;
              if (!requested.isTextual() || !seen.add(key) || !item.isObject() || !relevant)
                throw invalid("PROGRAM_MATERIAL_REQUEST_DRIFT");
              ObjectNode checked = verifiedRequests.addObject().put("materialRef", key);
              checked.set("menuItem", item.deepCopy());
            }
          }
          if (stage.equals("READ")) read = conclusion; else check = conclusion;
        }
        row.put("pairState", read == null || check == null ? "INCOMPLETE" : read.equals(check) ? "AGREED" : "DISAGREED");
      }
    }
    return receipts;
  }

  /** Legacy read-only reports may retain unused priority metadata, never model effects. */
  private static boolean readOnlyCorrectionMetadata(ArrayNode goals,ArrayNode rows) {
    if(goals.isEmpty())return false;
    for(JsonNode goal:goals)if(!goal.at("/sourceMap/nativeUnreviewedScopeReadCheckOnly").asBoolean())return false;
    for(JsonNode row:rows) {
      JsonNode report=row.path("report");
      for(String field:List.of("modelStarts","newModelStarts","startAttempts","unknownStarts"))
        if(!report.path(field).isIntegralNumber() || report.path(field).asInt(-1)!=0)throw invalid("NATIVE_READ_ONLY_CORRECTION_EFFECT");
      for(String field:List.of("tasks","sessions","supplements"))
        if(!report.path(field).isArray() || !report.path(field).isEmpty())throw invalid("NATIVE_READ_ONLY_CORRECTION_EFFECT");
      for(JsonNode disposition:report.path("dispositions"))if(!"NOT_SELECTED_FOR_CURRENT_REPAIR".equals(disposition.path("state").asText()))
        throw invalid("NATIVE_READ_ONLY_CORRECTION_EFFECT");
    }
    return true;
  }

  private static void putNativeTaskOwner(Map<String,String> owners,String task,String run) {
    AnalysisRunId.parse(run);
    if(task==null || task.isBlank() || task.indexOf('\n')>=0)throw invalid("NATIVE_TASK_OWNER_MISSING");
    owners.putIfAbsent(task+"\n"+run,run);
  }
  private static ObjectNode nativeBudgetDescriptor(PrivateModelJobResultStore.ReadingBudgetBinding budget) {
    ObjectNode descriptor=N.objectNode().put("cohortId",budget.cohortId()).put("sourceBasisSha256",budget.sourceBasisSha256()).put("maxStarts",budget.maxStarts()).put("maxConcurrency",budget.maxConcurrency());
    ArrayNode entries=descriptor.putArray("entryIds");budget.entryIds().forEach(entries::add);return descriptor;
  }
  private static PrivateModelJobResultStore.ReadingBudgetBinding reopenNativeBudgetDescriptor(PrivateModelJobResultStore journal,ObjectNode proof) {
    requireFields(proof,Set.of("cohortId","sourceBasisSha256","maxStarts","maxConcurrency","entryIds"));List<String> entries=new ArrayList<>();
    for(JsonNode entry:array(proof,"entryIds")){if(!entry.isTextual())throw invalid("NATIVE_SAVED_BUDGET_INVALID");entries.add(entry.asText());}
    return journal.reopenOntologyReadingBudget(text(proof,"cohortId"),text(proof,"sourceBasisSha256"),entries,proof.path("maxStarts").asInt(),proof.path("maxConcurrency").asInt());
  }
  private static void clearInheritedNativeOperationBinding(ObjectNode map) {
    map.remove(List.of("nativeSavedCorrectionRechecks","nativeDispatchBudget","nativeMemberReviewContract","nativeMemberWholePriorBatch",
        "nativeLocalCallStateRepairContract","nativeLocalCallStateRepairOwner","nativeLocalCallStateOperandIssues"));
  }

  /** Rebuilds a bounded native review from its genuine parents; it never accepts an external review flag. */
  public static VerifiedNativeReviews openNativeFirstReadingReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint,
      PrivateModelJobResultStore journal, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report) {
    return openNativeReviews(handoff, graph, runStore, joint, journal, evidenceRun, shared, maxNewStarts,
        modelConfiguration, report, false, List.of(), null, null, null, null, null, null);
  }

  public static VerifiedNativeReviews openIssueGuidedNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint,
      PrivateModelJobResultStore journal, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs) {
    return openIssueGuidedNativeReviews(handoff, graph, runStore, joint, journal, evidenceRun, shared, maxNewStarts,
        modelConfiguration, report, selectedRecordRefs, null);
  }

  public static VerifiedNativeReviews openIssueGuidedNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs, AnalysisRunId savedReadingsRun) {
    return openIssueGuidedNativeReviews(handoff,graph,runStore,joint,journal,evidenceRun,shared,maxNewStarts,
        modelConfiguration,report,selectedRecordRefs,savedReadingsRun,null,null);
  }

  public static VerifiedNativeReviews openIssueGuidedNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs, AnalysisRunId savedReadingsRun,
      ObjectNode issueFocus,String issueFocusSha256) {
    return openIssueGuidedNativeReviews(handoff,graph,runStore,joint,journal,evidenceRun,shared,maxNewStarts,
        modelConfiguration,report,selectedRecordRefs,savedReadingsRun,issueFocus,issueFocusSha256,null);
  }

  public static VerifiedNativeReviews openIssueGuidedNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs, AnalysisRunId savedReadingsRun,
      ObjectNode issueFocus,String issueFocusSha256,String repairRepresentation) {
    return openIssueGuidedNativeReviews(handoff,graph,runStore,joint,journal,evidenceRun,shared,maxNewStarts,
        modelConfiguration,report,selectedRecordRefs,savedReadingsRun,issueFocus,issueFocusSha256,repairRepresentation,null,null);
  }

  public static VerifiedNativeReviews openIssueGuidedNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs, AnalysisRunId savedReadingsRun,
      ObjectNode issueFocus,String issueFocusSha256,String repairRepresentation,String primaryReviewRole,String readingRepresentation) {
    return openIssueGuidedNativeReviews(handoff,graph,runStore,joint,journal,evidenceRun,shared,maxNewStarts,
        modelConfiguration,report,selectedRecordRefs,savedReadingsRun,issueFocus,issueFocusSha256,repairRepresentation,primaryReviewRole,readingRepresentation,null);
  }

  public static VerifiedNativeReviews openIssueGuidedNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs, AnalysisRunId savedReadingsRun,
      ObjectNode issueFocus,String issueFocusSha256,String repairRepresentation,String primaryReviewRole,String readingRepresentation,String memberReviewContract) {
    return openNativeReviews(handoff,graph,runStore,joint,journal,evidenceRun,shared,maxNewStarts,
        modelConfiguration,report,true,selectedRecordRefs,savedReadingsRun,issueFocus,issueFocusSha256,repairRepresentation,primaryReviewRole,readingRepresentation,memberReviewContract);
  }

  /** Fresh READ/CHECK opinions use the ordinary first-layer authority without a previous native review. */
  public static VerifiedNativeReviews openReadingDrivenClaimReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs, ObjectNode menu, ObjectNode savedMaterial) {
    return openNativeReviews(handoff, graph, runStore, joint, journal, evidenceRun, shared, maxNewStarts,
        modelConfiguration, report, true, selectedRecordRefs, null, null, null, null, null,
        OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION, OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT,
        menu, savedMaterial);
  }

  public static VerifiedNativeReviews openAllReadingDrivenClaimReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs, Map<String, ObjectNode> savedMaterialsByTask) {
    return openAllReadingDrivenClaimReviews(handoff, graph, runStore, joint, journal, evidenceRun, shared, maxNewStarts,
        modelConfiguration, report, selectedRecordRefs, savedMaterialsByTask, Map.of());
  }

  /** Replays every generated ordinary pair from its genuine source captures in one publication. */
  public static VerifiedNativeReviews openAllReadingDrivenClaimReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs,
      Map<String, ObjectNode> savedMaterialsByTask, Map<String, ObjectNode> restoredMaterialsByTask) {
    return openAllReadingDrivenClaimReviews(handoff, graph, runStore, joint, journal, evidenceRun, shared, maxNewStarts,
        modelConfiguration, report, selectedRecordRefs, savedMaterialsByTask, restoredMaterialsByTask, null);
  }

  public static VerifiedNativeReviews openAllReadingDrivenClaimReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs,
      Map<String, ObjectNode> savedMaterialsByTask, Map<String, ObjectNode> restoredMaterialsByTask,
      String ordinaryInputRepresentation) {
    return openAllReadingDrivenClaimReviews(handoff, graph, runStore, joint, journal, evidenceRun, shared, maxNewStarts,
        modelConfiguration, report, selectedRecordRefs, savedMaterialsByTask, restoredMaterialsByTask,
        ordinaryInputRepresentation, null);
  }

  public static VerifiedNativeReviews openAllReadingDrivenClaimReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, List<String> selectedRecordRefs,
      Map<String, ObjectNode> savedMaterialsByTask, Map<String, ObjectNode> restoredMaterialsByTask,
      String ordinaryInputRepresentation, String selectedReviewGroupRef) {
    return openNativeReviews(handoff, graph, runStore, joint, journal, evidenceRun, shared, maxNewStarts,
        modelConfiguration, report, true, selectedRecordRefs, null, null, null, null, null,
        OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION, OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT,
        null, null, Objects.requireNonNull(savedMaterialsByTask, "authenticated saved materials"),
        Objects.requireNonNull(restoredMaterialsByTask, "restored materials"), ordinaryInputRepresentation, selectedReviewGroupRef);
  }

  /** Reconstructs new candidates from authenticated first materials and independently captured answers. */
  public static VerifiedNativeReviews openPreciseSecondReadings(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore,ModulePublicationReference joint,PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun,PrivateModelJobResultStore.ReadingBudgetBinding shared,int maxNewStarts,
      ObjectNode model,ObjectNode report,Set<String> selectedTasks,Map<String,ObjectNode> savedMaterials,Map<String,ObjectNode> restoredMaterials) {
    return openIndependentCandidateReadings(handoff,graph,runStore,joint,journal,evidenceRun,shared,maxNewStarts,
        model,report,selectedTasks,savedMaterials,restoredMaterials,null,null,null,null);
  }

  public static VerifiedNativeReviews openSourceScopeIndependentReadings(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore,ModulePublicationReference joint,PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun,PrivateModelJobResultStore.ReadingBudgetBinding shared,int maxNewStarts,
      ObjectNode model,ObjectNode report,Set<String> selectedTasks,Map<String,ObjectNode> savedMaterials,
      Map<String,ObjectNode> restoredMaterials,ArrayNode presentationIdentities) {
    return openSourceScopeIndependentReadings(handoff,graph,runStore,joint,journal,evidenceRun,shared,maxNewStarts,
        model,report,selectedTasks,savedMaterials,restoredMaterials,presentationIdentities,null);
  }

  public static VerifiedNativeReviews openSourceScopeIndependentReadings(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore,ModulePublicationReference joint,PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun,PrivateModelJobResultStore.ReadingBudgetBinding shared,int maxNewStarts,
      ObjectNode model,ObjectNode report,Set<String> selectedTasks,Map<String,ObjectNode> savedMaterials,
      Map<String,ObjectNode> restoredMaterials,ArrayNode presentationIdentities,ObjectNode retry) {
    return openSourceScopeIndependentReadings(handoff,graph,runStore,joint,journal,evidenceRun,shared,maxNewStarts,
        model,report,selectedTasks,savedMaterials,restoredMaterials,presentationIdentities,retry,null);
  }

  public static VerifiedNativeReviews openSourceScopeIndependentReadings(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore,ModulePublicationReference joint,PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun,PrivateModelJobResultStore.ReadingBudgetBinding shared,int maxNewStarts,
      ObjectNode model,ObjectNode report,Set<String> selectedTasks,Map<String,ObjectNode> savedMaterials,
      Map<String,ObjectNode> restoredMaterials,ArrayNode presentationIdentities,ObjectNode retry,
      VerifiedWritingEvidence writingEvidence) {
    return openSourceScopeIndependentReadings(handoff, graph, runStore, joint, journal, evidenceRun, shared,
        maxNewStarts, model, report, selectedTasks, savedMaterials, restoredMaterials, presentationIdentities,
        retry, writingEvidence, null);
  }

  public static VerifiedNativeReviews openSourceScopeIndependentReadings(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode model, ObjectNode report, Set<String> selectedTasks, Map<String,ObjectNode> savedMaterials,
      Map<String,ObjectNode> restoredMaterials, ArrayNode presentationIdentities, ObjectNode retry,
      VerifiedWritingEvidence writingEvidence, String focusQuestion) {
    return openIndependentCandidateReadings(handoff,graph,runStore,joint,journal,evidenceRun,shared,maxNewStarts,
        model,report,selectedTasks,savedMaterials,restoredMaterials,Objects.requireNonNull(presentationIdentities),
        retry,writingEvidence,focusQuestion);
  }

  public static VerifiedNativeReviews openPreparedStandaloneSourceScope(PreparedStandaloneSourceScope prepared,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode report) {
    ObjectNode directory = prepared.handoff.directory();
    var original = verifyIndependentCandidateParents(prepared.handoff, directory, runStore, joint, journal, evidenceRun, shared);
    return rebuildIndependentCandidateReadings(prepared.handoff, prepared.graph, directory, runStore, joint,
        journal, evidenceRun, shared, maxNewStarts, report, prepared.scopes, prepared.goals, original, true, null);
  }

  private static VerifiedNativeReviews openIndependentCandidateReadings(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore,ModulePublicationReference joint,PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun,PrivateModelJobResultStore.ReadingBudgetBinding shared,int maxNewStarts,
      ObjectNode model,ObjectNode report,Set<String> selectedTasks,Map<String,ObjectNode> savedMaterials,
      Map<String,ObjectNode> restoredMaterials,ArrayNode presentationIdentities,ObjectNode retry,
      VerifiedWritingEvidence writingEvidence, String focusQuestion) {
    boolean sourceScope=presentationIdentities!=null;
    if (retry!=null && !sourceScope) throw invalid("SOURCE_SCOPE_RETRY_REQUIRED");
    if (handoff == null || graph == null) throw invalid("PRECISE_READING_AUTHORITY_REQUIRED");
    ObjectNode directory=handoff.directory();
    var original = verifyIndependentCandidateParents(handoff, directory, runStore, joint, journal, evidenceRun, shared);
    ObjectNode scopes=sourceScope?sourceScopeIndependentReadingScopes(handoff,graph,selectedTasks,writingEvidence,focusQuestion)
        :preciseSecondReadingScopes(handoff,graph,selectedTasks);
    ArrayNode goals=sourceScope?prepareSourceScopeIndependentReadingGoals(handoff,scopes,savedMaterials,restoredMaterials,model,presentationIdentities,writingEvidence,focusQuestion)
        :preparePreciseSecondReadingGoals(handoff,scopes,savedMaterials,restoredMaterials,model);
    return rebuildIndependentCandidateReadings(handoff,graph,directory,runStore,joint,journal,evidenceRun,shared,
        maxNewStarts,report,scopes,goals,original,sourceScope,retry);
  }

  private static OntologyRunOutput verifyIndependentCandidateParents(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, ObjectNode directory,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint,
      PrivateModelJobResultStore journal, AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared) {
    if (runStore==null||joint==null||journal==null||shared==null
        ||!journal.isBoundTo(evidenceRun,"ontology-refinement")||!handoff.issueGuided())throw invalid("PRECISE_READING_AUTHORITY_REQUIRED");
    var owner=org.sourceanalysis.app.artifact.RunStoreBootstrap.reopenPersistedAnalysisRunRequest(runStore,joint.address().runId());
    var saved=org.sourceanalysis.app.artifact.RunStoreBootstrap.reopenAnalysisRunOutput(runStore,joint.address().runId())
        .orElseThrow(()->invalid("PRECISE_READING_JOINT_OWNER_MISSING"));
    var original=saved.ontologyOutput();
    if(!Set.of(org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED,org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED).contains(owner.analysisRun().lifecycleState())
        ||owner.request().requestKind()!=org.sourceanalysis.app.runtime.AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        ||owner.request().ontologyInputs().operation()!=org.sourceanalysis.app.runtime.OntologyRunInputs.Operation.CATALOG
        ||original==null||!joint.equals(original.catalogCheckpoint())||!handoff.basis().equals(owner.request().selectedSourceBasis())
        ||!handoff.basis().equals(original.sourceBasis())
        ||!shared.sourceBasisSha256().equals(hash(OntologyRuntimeCodec.encodeSelectedSourceBasis(handoff.basis()))))throw invalid("PRECISE_READING_JOINT_OWNER_DIFFERS");
    boolean jointPresent=false;for(JsonNode checkpoint:directory.path("sourceCheckpoints"))
      if(OntologyPublicationSupport.metadataNode(joint).equals(checkpoint.path("checkpoint")))jointPresent=true;
    if(!jointPresent)throw invalid("PRECISE_READING_JOINT_SELECTION_MISSING");
    return original;
  }

  private static VerifiedNativeReviews rebuildIndependentCandidateReadings(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      ObjectNode directory, org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint,
      PrivateModelJobResultStore journal, AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared,
      int maxNewStarts, ObjectNode report, ObjectNode scopes, ArrayNode goals, OntologyRunOutput original,
      boolean sourceScope, ObjectNode retry) {
    AnalysisRunId proposalOwner = null;
    if (retry!=null) {
      requireFields(retry,Set.of("scopeRef","sourceRun","sourceTask","sourceCheckTask","sourceCheckAttemptKey",
          "sourceCheckRequestSha256","sourceCheckOutcomeSha256","historicalProposalConfigurationRef","timeoutSeconds"));
      proposalOwner=AnalysisRunId.parse(text(retry,"sourceRun"));
      var prior=org.sourceanalysis.app.artifact.RunStoreBootstrap.reopenPersistedAnalysisRunRequest(runStore,proposalOwner);
      if (!Set.of(org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED,org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED).contains(prior.analysisRun().lifecycleState())
          || prior.request().requestKind()!=org.sourceanalysis.app.runtime.AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || prior.request().ontologyInputs().operation()!=org.sourceanalysis.app.runtime.OntologyRunInputs.Operation.CATALOG
          || !handoff.basis().equals(prior.request().selectedSourceBasis())
          || !OntologyPublicationSupport.metadataNode(prior.request().ontologyInputs().modelExecutionConfigurationRef()).equals(retry.path("historicalProposalConfigurationRef")))
        throw invalid("SOURCE_SCOPE_RETRY_OWNER_DIFFERS");
      if (goals.size()!=1 || !text(retry,"scopeRef").equals(goals.get(0).path("scopeRef").asText()))
        throw invalid("SOURCE_SCOPE_RETRY_SCOPE_DIFFERS");
      goals.set(0,bindSavedNativeProposal(asObject(goals.get(0)),journal,proposalOwner,text(retry,"sourceTask"),shared));
    }
    ArrayNode sessions=OntologyRecordCorrectionLoop.reopenScopedLiveSessions(journal,evidenceRun,goals,report,shared,maxNewStarts);
    if(!nativeSessionClaimsMatch(sessions,report.path("sessions")))throw invalid("PRECISE_READING_REPLAY_DIFFERS");
    for(JsonNode session:sessions)for(JsonNode reading:session.path("readings")) {
      String task=reading.at("/outcome/taskKey").asText();
      AnalysisRunId actualOwner=retry!=null && task.equals(text(retry,"sourceTask")) ? proposalOwner : evidenceRun;
      if(!reading.equals(authenticateNativeReading(journal,actualOwner,task)))throw invalid("PRECISE_READING_CAPTURE_DRIFT");
    }
    ObjectNode view=handoff.currentView();view.set("secondReadingCandidates",preciseCandidateViews(goals,sessions));
    ObjectNode binding=N.objectNode().put("schemaVersion",sourceScope?"ontology-source-scope-candidate-binding":"ontology-precise-second-reading-binding")
        .put("recipeVersion",sourceScope?"ontology-source-scope-candidate-results":"ontology-precise-second-reading-candidates")
        .put("preciseReadingContract",sourceScope?OntologyRefinementMaterial.SOURCE_SCOPE_INDEPENDENT_READING_CONTRACT:OntologyRefinementMaterial.PRECISE_SECOND_READING_CONTRACT)
        .put("directorySha256",hash(directory)).put("sourcePacketSha256",hash(handoff.sourcePacket()))
        .put("taskGraphSha256",hash(graph.toJson())).put("scopePlanSha256",hash(scopes))
        .put("reviewReportSha256",hash(report)).put("derivedViewSha256",hash(view))
        .put("maxNewStarts",maxNewStarts).put("cohortId",shared.cohortId()).put("evidenceRunId",evidenceRun.value());
    binding.set("firstReadingCheckpoint",graph.toJson().path("checkpoint").deepCopy());
    binding.set("jointReadingCheckpoint",OntologyPublicationSupport.metadataNode(joint));
    binding.set("sourceBasis",OntologyPublicationSupport.metadataNode(handoff.basis()));
    var request=org.sourceanalysis.app.artifact.RunStoreBootstrap.reopenPersistedAnalysisRunRequest(runStore,evidenceRun).request();
    if(request.requestKind()!=org.sourceanalysis.app.runtime.AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        ||request.ontologyInputs().operation()!=org.sourceanalysis.app.runtime.OntologyRunInputs.Operation.CATALOG
        ||!handoff.basis().equals(request.selectedSourceBasis()))throw invalid("PRECISE_READING_EVIDENCE_OWNER_DIFFERS");
    binding.set("evidenceConfigurationRef",OntologyPublicationSupport.metadataNode(request.ontologyInputs().modelExecutionConfigurationRef()));
    if (retry!=null) {
      binding.set("blindCheckContinuation",retry.deepCopy());
      binding.set("historicalProposalConfigurationRef",retry.path("historicalProposalConfigurationRef").deepCopy());
    }
    binding.set("observations",OntologyRecordCorrectionLoop.reopenScopedLiveObservations(journal,evidenceRun,goals,report,shared,maxNewStarts));
    ArrayNode sources=binding.putArray("candidateSources");for(JsonNode goal:goals) {
      ObjectNode source=sources.addObject().put("scopeRef",goal.path("scopeRef").asText());
      source.set("authority",goal.at("/sourceMap/preciseReadingAuthority").deepCopy());
    }
    return new VerifiedNativeReviews(handoff,view,scopes,report.deepCopy(),binding,original,graph,hash(goals),List.of());
  }

  private static VerifiedNativeReviews openNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint,
      PrivateModelJobResultStore journal, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, boolean issueGuided, List<String> selectedRecordRefs, AnalysisRunId savedReadingsRun,
      ObjectNode issueFocus,String issueFocusSha256,String repairRepresentation,String primaryReviewRole,String readingRepresentation) {
    return openNativeReviews(handoff,graph,runStore,joint,journal,evidenceRun,shared,maxNewStarts,modelConfiguration,report,
        issueGuided,selectedRecordRefs,savedReadingsRun,issueFocus,issueFocusSha256,repairRepresentation,primaryReviewRole,readingRepresentation,null);
  }

  private static VerifiedNativeReviews openNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, boolean issueGuided,List<String> selectedRecordRefs,AnalysisRunId savedReadingsRun,
      ObjectNode issueFocus,String issueFocusSha256,String repairRepresentation,String primaryReviewRole,String readingRepresentation,String memberReviewContract) {
    return openNativeReviews(handoff, graph, runStore, joint, journal, evidenceRun, shared, maxNewStarts, modelConfiguration,
        report, issueGuided, selectedRecordRefs, savedReadingsRun, issueFocus, issueFocusSha256, repairRepresentation,
        primaryReviewRole, readingRepresentation, memberReviewContract, null, null);
  }

  private static VerifiedNativeReviews openNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, boolean issueGuided,List<String> selectedRecordRefs,AnalysisRunId savedReadingsRun,
      ObjectNode issueFocus,String issueFocusSha256,String repairRepresentation,String primaryReviewRole,String readingRepresentation,
      String memberReviewContract, ObjectNode claimMenu, ObjectNode savedClaimMaterial) {
    return openNativeReviews(handoff, graph, runStore, joint, journal, evidenceRun, shared, maxNewStarts, modelConfiguration,
        report, issueGuided, selectedRecordRefs, savedReadingsRun, issueFocus, issueFocusSha256, repairRepresentation,
        primaryReviewRole, readingRepresentation, memberReviewContract, claimMenu, savedClaimMaterial, null, null);
  }

  private static VerifiedNativeReviews openNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, boolean issueGuided,List<String> selectedRecordRefs,AnalysisRunId savedReadingsRun,
      ObjectNode issueFocus,String issueFocusSha256,String repairRepresentation,String primaryReviewRole,String readingRepresentation,
      String memberReviewContract, ObjectNode claimMenu, ObjectNode savedClaimMaterial,
      Map<String, ObjectNode> savedMaterialsByTask, Map<String, ObjectNode> restoredMaterialsByTask) {
    return openNativeReviews(handoff, graph, runStore, joint, journal, evidenceRun, shared, maxNewStarts,
        modelConfiguration, report, issueGuided, selectedRecordRefs, savedReadingsRun, issueFocus, issueFocusSha256,
        repairRepresentation, primaryReviewRole, readingRepresentation, memberReviewContract, claimMenu, savedClaimMaterial,
        savedMaterialsByTask, restoredMaterialsByTask, null, null);
  }

  private static VerifiedNativeReviews openNativeReviews(
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff, OntologyNativeReadingHandoff.VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.RunStoreHandle runStore, ModulePublicationReference joint, PrivateModelJobResultStore journal,
      AnalysisRunId evidenceRun, PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts,
      ObjectNode modelConfiguration, ObjectNode report, boolean issueGuided,List<String> selectedRecordRefs,AnalysisRunId savedReadingsRun,
      ObjectNode issueFocus,String issueFocusSha256,String repairRepresentation,String primaryReviewRole,String readingRepresentation,
      String memberReviewContract, ObjectNode claimMenu, ObjectNode savedClaimMaterial,
      Map<String, ObjectNode> savedMaterialsByTask, Map<String, ObjectNode> restoredMaterialsByTask,
      String ordinaryInputRepresentation, String selectedReviewGroupRef) {
    if (handoff == null || graph == null || runStore == null || joint == null || journal == null
        || evidenceRun == null || shared == null || !journal.isBoundTo(evidenceRun, "ontology-refinement"))
      throw invalid("NATIVE_REVIEW_AUTHORITY_REQUIRED");
    ObjectNode directory = handoff.directory();
    if (issueGuided != "ontology-issue-guided-native-handoff".equals(directory.path("schemaVersion").asText())) throw invalid("NATIVE_REVIEW_STRATEGY_DIFFERS");
    var ownerRun = joint.address().runId();
    var owner = org.sourceanalysis.app.artifact.RunStoreBootstrap.reopenPersistedAnalysisRunRequest(runStore, ownerRun);
    var saved = org.sourceanalysis.app.artifact.RunStoreBootstrap.reopenAnalysisRunOutput(runStore, ownerRun)
        .orElseThrow(() -> invalid("NATIVE_JOINT_OWNER_MISSING"));
    var original = saved.ontologyOutput();
    if (!(owner.analysisRun().lifecycleState() == org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED
            || issueGuided && owner.analysisRun().lifecycleState() == org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED)
        || owner.request().requestKind() != org.sourceanalysis.app.runtime.AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
        || owner.request().ontologyInputs().operation() != org.sourceanalysis.app.runtime.OntologyRunInputs.Operation.CATALOG
        || original == null || !joint.equals(original.catalogCheckpoint())
        || !handoff.basis().equals(owner.request().selectedSourceBasis()) || !handoff.basis().equals(original.sourceBasis())
        || !shared.sourceBasisSha256().equals(hash(OntologyRuntimeCodec.encodeSelectedSourceBasis(handoff.basis()))))
      throw invalid("NATIVE_JOINT_OWNER_DIFFERS");
    boolean jointPresent = false;
    for (JsonNode checkpoint : directory.path("sourceCheckpoints"))
      if (OntologyPublicationSupport.metadataNode(joint).equals(checkpoint.path("checkpoint"))) jointPresent = true;
    if (!jointPresent) throw invalid("NATIVE_JOINT_SELECTION_MISSING");
    boolean readingDriven = OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT.equals(memberReviewContract);
    boolean allRecords = savedMaterialsByTask != null;
    if (ordinaryInputRepresentation != null && (!allRecords || !readingDriven
        || !ordinarySavedModelRepresentation(ordinaryInputRepresentation))) throw invalid("READING_DRIVEN_INPUT_REPRESENTATION_INVALID");
    if (allRecords && (!readingDriven || claimMenu != null || savedClaimMaterial != null || restoredMaterialsByTask == null))
      throw invalid("READING_DRIVEN_ALL_RECORD_EXECUTION_INVALID");
    if (readingDriven && (!issueGuided || !allRecords && (claimMenu == null || savedClaimMaterial == null)
        || savedReadingsRun != null || issueFocus != null || repairRepresentation != null || primaryReviewRole != null
        || report.has("initialExecution") || !OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION.equals(readingRepresentation)))
      throw invalid("READING_DRIVEN_CLAIM_EXECUTION_INVALID");
    ObjectNode scopes = OntologySecondReadingScopePlanner.plan(handoff, graph, primaryReviewRole);
    if (issueGuided && !allRecords) scopes = readingDriven || handoff.isDeltaSourceSelection()
        ? selectExactMemberReviewScopes(scopes, selectedRecordRefs) : selectNativeReviewScopes(scopes, selectedRecordRefs);
    ArrayNode goals; ReadingDrivenClaimContext allContext = null;
    if (allRecords) {
      Set<String> actual = new HashSet<>();
      for (JsonNode record : directory.path("records")) actual.add(text(asObject(record), "recordRef"));
      if (selectedRecordRefs.size() != actual.size() || !actual.equals(new HashSet<>(selectedRecordRefs)))
        throw invalid("READING_DRIVEN_CLAIM_SELECTION_DIFFERS");
      allContext = readingDrivenClaimContext(handoff, scopes, directory, handoff.sourcePacket(), handoff.provenance());
      goals = prepareAllReadingDrivenClaimReviewGoals(allContext, savedMaterialsByTask, restoredMaterialsByTask, modelConfiguration,
          ordinaryInputRepresentation, selectedReviewGroupRef);
    } else if (readingDriven) {
      Set<String> targets = new HashSet<>();
      for (JsonNode question : array(claimMenu, "questions")) for (JsonNode target : question.path("targetRefs")) targets.add(target.asText());
      if (!targets.equals(new HashSet<>(selectedRecordRefs))) throw invalid("READING_DRIVEN_CLAIM_SELECTION_DIFFERS");
      goals = prepareReadingDrivenClaimReviewGoals(handoff, scopes, claimMenu, savedClaimMaterial, modelConfiguration);
    } else {
      goals = issueGuided ? OntologyRefinementMaterial.prepareIssueGuidedNativeReviewGoals(handoff, scopes, modelConfiguration,readingRepresentation)
          : OntologyRefinementMaterial.prepareNativeReviewGoals(handoff, scopes, modelConfiguration);
    if ((issueFocus == null) != (issueFocusSha256 == null) || !issueGuided && issueFocus != null) throw invalid("NATIVE_ISSUE_FOCUS_BINDING_INVALID");
    if (issueFocus != null) goals = OntologyRefinementMaterial.withNativeIssueFocus(goals,issueFocus,issueFocusSha256);
    if (savedReadingsRun != null) goals = bindAvailableSavedNativeProposals(goals, journal, savedReadingsRun, shared);
    goals=OntologyRefinementMaterial.withNativeRepairRepresentation(goals,repairRepresentation);
    goals=OntologyRefinementMaterial.withNativeReadingRepresentation(goals,readingRepresentation);
    if (handoff.isDeltaSourceSelection()) handoff.withAuthenticatedSourceDirectionContexts(goals);
    goals=prepareNativeMemberReviewGoals(goals,handoff,handoff.currentView(),memberReviewContract);
    }
    if (OntologyRefinementMaterial.SAVED_MODEL_WITH_ENDPOINT_DEFINITIONS.equals(ordinaryInputRepresentation)) {
      // Compare against the same deterministic presentation used for dispatch, from the authenticated frozen goals.
      for (JsonNode row : goals) {
        ObjectNode goal = asObject(row);
        if (!"BLOCKED".equals(goal.path("initialStage").asText())) {
          goal.set("input", OntologyRefinementMaterial.withOrdinaryEndpointDefinitions(object(goal, "input")));
        }
      }
    }
    ObjectNode initialReport = report.has("initialExecution") ? object(report,"initialExecution") : report;
    ArrayNode sessions = OntologyRecordCorrectionLoop.reopenScopedLiveSessions(
        journal, evidenceRun, goals, initialReport, shared, maxNewStarts);
    ArrayNode observations = OntologyRecordCorrectionLoop.reopenScopedLiveObservations(
        journal, evidenceRun, goals, initialReport, shared, maxNewStarts);
    if (!nativeSessionClaimsMatch(sessions, initialReport.path("sessions"))) throw invalid("NATIVE_SESSION_REPLAY_DIFFERS");
    ObjectNode packet = allContext == null ? handoff.sourcePacket() : allContext.packet();
    Map<String, String> bodies = new LinkedHashMap<>();
    for (JsonNode source : packet.path("sourceUnits"))
      if (bodies.put(text(source, "sourceRef"), text(source, "text")) != null) throw invalid("NATIVE_SOURCE_DUPLICATE");
    Map<String, ObjectNode> units = index(array(packet, "codeUnits"), "unitRef");
    Map<String,ObjectNode> goalByScope = index(goals, "scopeRef");
    for (JsonNode session : sessions) for (JsonNode row : session.path("readings")) {
      String key = row.at("/outcome/taskKey").asText();
      JsonNode historical = goalByScope.get(session.path("sessionRef").asText()).at("/sourceMap/savedNativeProposal");
      AnalysisRunId ownerForRow = historical.isObject() && key.equals(historical.path("sourceTask").asText())
          ? AnalysisRunId.parse(historical.path("sourceRun").asText()) : evidenceRun;
      if (!row.equals(authenticateNativeReading(journal, ownerForRow, key))) throw invalid("NATIVE_CAPTURE_DRIFT");
      if (!readingDriven) authenticateLiveReading(asObject(row), bodies, units, handoff.basis().snapshotId().value());
    }
    ObjectNode nativeBefore = handoff.currentView();
    Set<String> guarded = new HashSet<>();
    if (!readingDriven) for (JsonNode scope : scopes.path("scopes")) for (JsonNode ref : scope.path("nonAdoptableRecordRefs"))
      if (guarded.add(ref.asText())) nativeBefore.withArray("projectionIssues").addObject()
          .put("recordRef", ref.asText()).put("reason", "NATIVE_DEPENDENCY_NOT_AUTHENTICATED_OR_CLOSED");
    ObjectNode view = readingDriven ? nativeBefore : projectNativeReviewedMembers(nativeBefore, sessions);
    ArrayNode authenticatedCorrections = N.arrayNode();
    if(report.has("initialExecution")) {
      authenticatedCorrections = reopenNativeCorrections(handoff,goals,view,journal,evidenceRun,shared,
          object(report,"correctionDecisions"),array(report,"recordCorrections"),selectedRecordRefs);
      verifyNativeAggregateReport(report,initialReport,array(report,"recordCorrections"));
    }
    if (!readingDriven) attachNativePresentation(view, scopes);
    ObjectNode binding = N.objectNode().put("schemaVersion", issueGuided ? "ontology-issue-guided-native-review-binding" : "ontology-native-independent-review-binding")
        .put("recipeVersion", issueGuided ? OntologyNativeReadingHandoff.ISSUE_GUIDED_RECIPE : OntologyNativeReadingHandoff.RECIPE)
        .put("directorySha256", allContext == null ? hash(directory) : allContext.handoffProof().path("directorySha256").asText())
        .put("sourcePacketSha256", allContext == null ? hash(packet) : allContext.handoffProof().path("sourcePacketSha256").asText())
        .put("taskGraphSha256", hash(graph.toJson()))
        .put("scopePlanSha256", allContext == null ? hash(scopes) : allContext.handoffProof().path("scopePlanSha256").asText())
        .put("reviewReportSha256", hash(report)).put("derivedViewSha256", hash(issueGuided && !readingDriven ? projectIssueGuidedMembership(directory, view, packet, scopes) : view))
        .put("maxNewStarts", maxNewStarts).put("cohortId", shared.cohortId());
    binding.set("firstReadingCheckpoint", graph.toJson().path("checkpoint").deepCopy());
    binding.set("jointReadingCheckpoint", OntologyPublicationSupport.metadataNode(joint));
    binding.set("sourceBasis", OntologyPublicationSupport.metadataNode(handoff.basis()));
    binding.set("observations", observations);
    if (readingDriven) {
      binding.put("existingClaimReviewContract", OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT);
      if (allRecords) binding.put("ordinaryReviewScope", "ALL_MODEL_RECORDS");
      if (selectedReviewGroupRef != null) {
        binding.put("ordinaryReviewScope", "SELECTED_REVIEW_GROUP").put("selectedReviewGroupRef", selectedReviewGroupRef);
      }
      binding.set("existingClaimReviews", existingClaimReceipts(goals, sessions));
    }
    if (issueGuided) {
      var evidenceRequest = org.sourceanalysis.app.artifact.RunStoreBootstrap.reopenPersistedAnalysisRunRequest(runStore, evidenceRun).request();
      if (evidenceRequest.requestKind() != org.sourceanalysis.app.runtime.AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
          || evidenceRequest.ontologyInputs().operation() != org.sourceanalysis.app.runtime.OntologyRunInputs.Operation.CATALOG
          || !handoff.basis().equals(evidenceRequest.selectedSourceBasis())) throw invalid("NATIVE_REVIEW_EVIDENCE_OWNER_DIFFERS");
      binding.put("evidenceRunId", evidenceRun.value());
      binding.set("evidenceConfigurationRef", OntologyPublicationSupport.metadataNode(evidenceRequest.ontologyInputs().modelExecutionConfigurationRef()));
      if (savedReadingsRun != null) {
        var prior = org.sourceanalysis.app.artifact.RunStoreBootstrap.reopenPersistedAnalysisRunRequest(runStore, savedReadingsRun);
        if (!Set.of(org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED, org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED).contains(prior.analysisRun().lifecycleState())
            || prior.request().requestKind() != org.sourceanalysis.app.runtime.AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS
            || !handoff.basis().equals(prior.request().selectedSourceBasis())) throw invalid("NATIVE_SAVED_PROPOSAL_OWNER_DIFFERS");
        binding.put("historicalProposalRun", savedReadingsRun.value());
        binding.set("historicalProposalConfigurationRef", OntologyPublicationSupport.metadataNode(prior.request().ontologyInputs().modelExecutionConfigurationRef()));
      }
    }
    var verified = new VerifiedNativeReviews(handoff, view, scopes, report.deepCopy(), binding, original, graph, hash(goals), selectedRecordRefs);
    verified.authenticatedCorrectionSessions = authenticatedCorrections;
    return verified;
  }

  /** Exact generated primary owners only; context labels cannot widen the selected work. */
  public static ObjectNode selectNativeReviewScopes(ObjectNode all, List<String> selectedRecordRefs) {
    if (selectedRecordRefs == null) throw invalid("NATIVE_SCOPE_SELECTION_MISSING");
    if (selectedRecordRefs.isEmpty()) return all.deepCopy();
    Set<String> wanted = new LinkedHashSet<>();
    for (String ref : selectedRecordRefs) if (ref == null || ref.isBlank() || !wanted.add(ref)) throw invalid("NATIVE_SCOPE_SELECTION_INVALID");
    ObjectNode result = all.deepCopy(); ArrayNode selected = result.putArray("scopes"); Set<String> found = new HashSet<>();
    for (JsonNode scope : all.path("scopes")) {
      boolean keep = false;
      for (JsonNode ref : scope.path("primaryRecordRefs")) if (wanted.contains(ref.asText())) {
        if (!found.add(ref.asText())) throw invalid("NATIVE_SCOPE_PRIMARY_OWNER_AMBIGUOUS"); keep = true;
      }
      if (keep) selected.add(scope.deepCopy());
    }
    if (!found.equals(wanted)) throw invalid("NATIVE_SCOPE_SELECTION_NOT_PRIMARY");
    Set<String> selectedPrimaries = new HashSet<>();
    for (JsonNode scope : selected) {
      for (JsonNode ref : scope.path("primaryRecordRefs")) selectedPrimaries.add(ref.asText());
      if(all.has("primaryReviewRole"))for(JsonNode ref:scope.path("auxiliaryPrimaryRecordRefs"))selectedPrimaries.add(ref.asText());
    }
    java.util.TreeSet<String> omitted = new java.util.TreeSet<>();
    for (JsonNode scope : all.path("scopes")) for (JsonNode ref : scope.path("primaryRecordRefs"))
      if (!selectedPrimaries.contains(ref.asText())) omitted.add(ref.asText());
    if(all.has("primaryReviewRole"))for(JsonNode scope:all.path("scopes"))for(JsonNode ref:scope.path("auxiliaryPrimaryRecordRefs"))
      if(!selectedPrimaries.contains(ref.asText()))omitted.add(ref.asText());
    for (JsonNode ref : all.path("unselectedPrimaryRecordRefs")) omitted.add(ref.asText());
    ArrayNode excluded = result.putArray("unselectedPrimaryRecordRefs"); omitted.forEach(excluded::add);
    if (result.has("scopeCount")) result.put("scopeCount", selected.size());
    return result;
  }

  private static void appendSharedSelectionCandidate(ObjectNode goal,ObjectNode candidate,ObjectNode context,ObjectNode packet,
      ObjectNode definition,ArrayNode origins,boolean effective) {
    if(context==null || origins.size()!=1)throw invalid("NATIVE_SHARED_SELECTION_CONTEXT_MISSING");
    appendNativeEndpointContextRecord(goal,candidate,context,packet,definition);
    ObjectNode proof=object(goal,"sourceMap").with("nativeSharedSelectionContexts").putObject(text(candidate,"recordRef"))
        .put("valueSha256",hash(definition)).put("qualification",effective?"EFFECTIVE_CURRENT":"CANDIDATE_CONTEXT_ONLY");
    proof.set("origins",origins.deepCopy());
  }

  /** Data merge shared by two separately authenticated kinds of endpoint context. */
  private static void appendNativeEndpointContextRecord(ObjectNode goal,ObjectNode candidate,ObjectNode context,ObjectNode packet,
      ObjectNode definition) {
    if(context==null)throw invalid("NATIVE_SHARED_SELECTION_CONTEXT_MISSING");
    String ref=text(candidate,"recordRef"),task=candidate.at("/nativeRef/taskRef").asText();ObjectNode input=object(goal,"input"),map=object(goal,"sourceMap");
    ObjectNode row=N.objectNode().put("recordRef",ref).put("category","objects"),value=row.putObject("value");
    value.set("nativeRef",candidate.path("nativeRef").deepCopy());value.set("definition",definition.deepCopy());
    value.put("recordValidationState",candidate.path("recordValidationState").asText("UNCLASSIFIED"));ArrayNode issues=value.putArray("knownIssues");
    for(JsonNode issue:candidate.path("issues")) {ObjectNode copy=issues.addObject();for(String key:List.of("issueRef","fieldPath","code","layer","severity","expected","actual"))if(issue.has(key))copy.set(key,issue.path(key).deepCopy());}
    boolean found=false;for(JsonNode existing:input.path("records"))if(ref.equals(existing.path("recordRef").asText())) {
      if(found || !existing.at("/value/nativeRef").equals(value.path("nativeRef")))throw invalid("NATIVE_SHARED_SELECTION_RECORD_DRIFT");
      ((ObjectNode)existing).set("value",value.deepCopy());found=true;
    }
    if(!found)array(input,"records").add(row);
    ObjectNode anchors=object(map,"nativeRecordAnchors");JsonNode anchor=candidate.path("originalAnchor");
    if(!anchor.isObject() || anchors.has(ref) && !anchors.path(ref).equals(anchor))throw invalid("NATIVE_SHARED_SELECTION_ANCHOR_DRIFT");anchors.set(ref,anchor.deepCopy());
    appendNativeTaskSourceContext(goal,task,context,packet);
  }

  private static void appendNativeTaskSourceContext(ObjectNode goal,String task,ObjectNode context,ObjectNode packet) {
    ObjectNode input=object(goal,"input"),map=object(goal,"sourceMap");
    ObjectNode contexts=object(input,"taskContexts");if(!contexts.has(task))contexts.set(task,context.deepCopy());
    ObjectNode aliases=object(map,"nativeSourceAliases");JsonNode own=packet.path("taskSourceAliases").path(task);
    if(!own.isObject() || aliases.has(task) && !aliases.path(task).equals(own))throw invalid("NATIVE_SHARED_SELECTION_ALIAS_DRIFT");aliases.set(task,own.deepCopy());
    ArrayNode tasks=array(object(map,"scopedReadingTask"),"scopeTaskRefs");boolean taskPresent=false;for(JsonNode item:tasks)if(task.equals(item.asText()))taskPresent=true;if(!taskPresent)tasks.add(task);
    Set<String> needed=new LinkedHashSet<>();for(JsonNode unit:packet.path("taskCodeUnits").path(task))needed.add(unit.asText());if(needed.isEmpty())throw invalid("NATIVE_SHARED_SELECTION_SOURCE_MISSING");
    Map<String,ObjectNode> units=index(array(input,"codeUnits"),"unitRef"),bodies=index(array(input,"sourceUnits"),"sourceRef");Set<String> sources=new LinkedHashSet<>();
    for(JsonNode unit:packet.path("codeUnits"))if(needed.remove(unit.path("unitRef").asText())) {
      ObjectNode copy=N.objectNode();for(String key:List.of("unitRef","sourceRef","startLine","endLine"))copy.set(key,unit.path(key).deepCopy());String key=text(copy,"unitRef");
      if(units.containsKey(key) && !units.get(key).equals(copy))throw invalid("NATIVE_SHARED_SELECTION_UNIT_DRIFT");if(!units.containsKey(key))array(input,"codeUnits").add(copy);sources.add(text(copy,"sourceRef"));
    }
    if(!needed.isEmpty())throw invalid("NATIVE_SHARED_SELECTION_SOURCE_MISSING");
    for(JsonNode body:packet.path("sourceUnits"))if(sources.remove(body.path("sourceRef").asText())) {
      ObjectNode copy=N.objectNode().put("sourceRef",text(body,"sourceRef")).put("text",text(body,"text"));String key=text(copy,"sourceRef");
      if(bodies.containsKey(key) && !bodies.get(key).equals(copy))throw invalid("NATIVE_SHARED_SELECTION_BODY_DRIFT");if(!bodies.containsKey(key))array(input,"sourceUnits").add(copy);
    }
    if(!sources.isEmpty())throw invalid("NATIVE_SHARED_SELECTION_SOURCE_MISSING");
  }

  /** Pure finite data processing; only the current-context entry supplies its authenticated inputs. */
  private static void appendFrozenEndpointScopeCandidates(ObjectNode goal,ObjectNode directory,ObjectNode provenance,
      ObjectNode packet,ObjectNode view,ObjectNode binding) {
    requireFields(binding,Set.of("targetRef","referenceTaskRef","selectedSource"));
    ObjectNode map=object(goal,"sourceMap");
    if(!frozenEndpointContextsSelected(map))throw invalid("NATIVE_FROZEN_ENDPOINT_SELECTION_REQUIRED");
    String target=text(binding,"targetRef"),referenceTask=text(binding,"referenceTaskRef");
    Map<String,ObjectNode> records=index(array(directory,"records"),"recordRef"),tasks=index(array(directory,"tasks"),"taskRef");
    ObjectNode original=records.get(target),reference=tasks.get(referenceTask);
    if(original==null || !"relations".equals(original.path("category").asText()) || reference==null
        || !"REFERENCE".equals(reference.path("kind").asText())
        || !provenance.path("taskAuthentication").path(referenceTask).path("readable").asBoolean())
      throw invalid("NATIVE_FROZEN_ENDPOINT_REFERENCE_UNAUTHENTICATED");
    boolean owns=false;for(JsonNode question:goal.at("/input/questions"))owns|=containsText(question.path("targetRefs"),target);
    ObjectNode targetRow=index(array(object(goal,"input"),"records"),"recordRef").get(target);
    String currentTask=original.at("/nativeRef/taskRef").asText();
    ObjectNode selected=object(binding,"selectedSource");requireFields(selected,Set.of("taskRef","category","path"));
    if(!owns || targetRow==null || !original.path("nativeRef").equals(targetRow.at("/value/nativeRef"))
        || !currentTask.equals(text(selected,"taskRef")) || !"sourceObservations".equals(text(selected,"category"))
        || !text(selected,"path").startsWith("/sourceObservations/")
        || !provenance.path("taskAuthentication").path(currentTask).path("readable").asBoolean())
      throw invalid("NATIVE_FROZEN_ENDPOINT_TARGET_DIFFERS");
    ObjectNode context=object(reference,"readingContext");int matched=0;
    var scopes=object(context,"endpointScopes").fields();
    while(scopes.hasNext()) {
      var entry=scopes.next();ObjectNode scope=asObject(entry.getValue());
      if(!selected.equals(scope.path("selectedSource")))continue;
      if(!currentTask.equals(scope.path("currentTask").asText()))throw invalid("NATIVE_FROZEN_ENDPOINT_CURRENT_TASK_DIFFERS");
      String candidateTask=text(scope,"candidateTask");ObjectNode candidateTaskRow=tasks.get(candidateTask);
      if(candidateTaskRow==null || !provenance.path("taskAuthentication").path(candidateTask).path("readable").asBoolean())
        throw invalid("NATIVE_FROZEN_ENDPOINT_CANDIDATE_UNAUTHENTICATED");
      ObjectNode candidates=object(scope,"candidateDefinitions");if(candidates.isEmpty())throw invalid("NATIVE_FROZEN_ENDPOINT_EMPTY_SCOPE");
      var definitions=candidates.fields();
      while(definitions.hasNext()) {
        var definition=definitions.next();ObjectNode address=asObject(definition.getValue());
        requireFields(address,Set.of("taskRef","category","path"));
        if(!candidateTask.equals(text(address,"taskRef")) || !"entities".equals(text(address,"category"))
            || !text(address,"path").matches("/ontology/entities/(0|[1-9][0-9]*)")
            || !address.equals(context.path("entityAliases").path(definition.getKey())))
          throw invalid("NATIVE_FROZEN_ENDPOINT_ALIAS_DIFFERS");
        ObjectNode candidate=null;for(ObjectNode row:records.values())if(address.equals(row.path("nativeRef"))) {
          if(candidate!=null)throw invalid("NATIVE_FROZEN_ENDPOINT_DEFINITION_AMBIGUOUS");candidate=row;
        }
        if(candidate==null || !"entities".equals(candidate.path("category").asText()))
          throw invalid("NATIVE_FROZEN_ENDPOINT_DEFINITION_UNAVAILABLE");
        String ref=text(candidate,"recordRef");JsonNode current=view.at("/nativeCorrections/currentDefinitions").path(ref);
        ObjectNode value=current.isObject()?asObject(current):object(candidate,"nativeValue");
        ObjectNode metadata=N.objectNode().put("qualification","FROZEN_ENDPOINT_CANDIDATE").put("useTaskRef",candidateTask)
            .put("valueSha256",hash(value)).put("referenceTaskRef",referenceTask).put("scopeRef",entry.getKey());
        metadata.set("selectedSource",selected.deepCopy());
        ObjectNode state=metadata.putObject("candidateState");JsonNode validation=candidate.get("recordValidationState");
        if(validation==null)state.putNull("recordValidationState");else state.set("recordValidationState",validation.deepCopy());
        state.set("knownIssues",candidate.path("issues").isArray()?candidate.path("issues").deepCopy():N.arrayNode());
        putNativeRecordContext(map,ref,metadata);
        appendNativeEndpointContextRecord(goal,candidate,object(candidateTaskRow,"readingContext"),packet,value);matched++;
      }
    }
    if(matched==0)throw invalid("NATIVE_FROZEN_ENDPOINT_SCOPE_UNAVAILABLE");
  }

  /** All scopes are authenticated before this atomic, ordered merge; physical correspondence is not type identity. */
  private static void appendSourceSelectionScopeCandidates(ObjectNode goal,ObjectNode directory,ObjectNode provenance,
      ObjectNode packet,ObjectNode view,ObjectNode binding,Map<String,ArrayNode> physicalOrigins) {
    requireFields(binding,Set.of("targetRef","scopes"));
    String target=text(binding,"targetRef");ArrayNode declarations=array(binding,"scopes");
    if(declarations.isEmpty() || !frozenEndpointContextsSelected(object(goal,"sourceMap")))throw invalid("NATIVE_SOURCE_SCOPE_SELECTION_REQUIRED");
    Map<String,ObjectNode> records=index(array(directory,"records"),"recordRef"),tasks=index(array(directory,"tasks"),"taskRef");
    ObjectNode original=records.get(target),targetRow=index(array(object(goal,"input"),"records"),"recordRef").get(target);
    boolean owns=false;for(JsonNode question:goal.at("/input/questions"))owns|=containsText(question.path("targetRefs"),target);
    if(original==null || !"relations".equals(original.path("category").asText()) || targetRow==null || !owns
        || !original.path("nativeRef").equals(targetRow.at("/value/nativeRef")))throw invalid("NATIVE_SOURCE_SCOPE_TARGET_UNAVAILABLE");
    String targetTask=original.at("/nativeRef/taskRef").asText();ObjectNode targetOwner=tasks.get(targetTask);
    if(targetOwner==null || !provenance.at("/taskAuthentication").path(targetTask).path("readable").asBoolean())
      throw invalid("NATIVE_SOURCE_SCOPE_TARGET_UNAUTHENTICATED");
    Map<String,ObjectNode> selected=new LinkedHashMap<>();
    for(JsonNode value:declarations) {
      ObjectNode declared=asObject(value);requireFields(declared,declared.has("targetSelection")
          ?Set.of("referenceTaskRef","comparisonRef","selectedSource","targetSelection")
          :Set.of("referenceTaskRef","comparisonRef","selectedSource"));
      String referenceTask=text(declared,"referenceTaskRef"),comparison=text(declared,"comparisonRef");
      ObjectNode reference=tasks.get(referenceTask);
      if(reference==null || !"REFERENCE".equals(reference.path("kind").asText())
          || !provenance.path("taskAuthentication").path(referenceTask).path("readable").asBoolean())
        throw invalid("NATIVE_SOURCE_SCOPE_REFERENCE_UNAUTHENTICATED");
      ObjectNode context=object(reference,"readingContext");JsonNode rawScope=context.path("endpointScopes").path(comparison);
      if(!rawScope.isObject())throw invalid("NATIVE_SOURCE_SCOPE_COMPARISON_UNAVAILABLE");
      ObjectNode scope=asObject(rawScope),selection=object(declared,"selectedSource");
      requireFields(selection,Set.of("taskRef","category","path"));
      String currentTask=text(scope,"currentTask");
      if(!selection.equals(scope.path("selectedSource")) || !currentTask.equals(text(selection,"taskRef"))
          || !"sourceObservations".equals(text(selection,"category"))
          || !("/sourceObservations/"+text(scope,"selectionKey")).equals(text(selection,"path"))
          || !tasks.containsKey(currentTask) || !provenance.path("taskAuthentication").path(currentTask).path("readable").asBoolean())
        throw invalid("NATIVE_SOURCE_SCOPE_SELECTION_DIFFERS");
      if("REFERENCE".equals(targetOwner.path("kind").asText())) {
        String path=original.at("/nativeRef/path").asText();
        if(!targetTask.equals(referenceTask) || !path.startsWith("/comparisons/"+comparison+"/bindings/")
            || !path.substring(("/comparisons/"+comparison+"/bindings/").length()).matches("(0|[1-9][0-9]*)/relation")
            || declared.has("targetSelection"))throw invalid("NATIVE_SOURCE_SCOPE_REFERENCE_OWNER_DIFFERS");
      } else if("LOCAL".equals(targetOwner.path("kind").asText())) {
        if(!targetTask.equals(currentTask)) {
          ObjectNode left=object(declared,"targetSelection");requireFields(left,Set.of("taskRef","category","path"));
          if(!targetTask.equals(text(left,"taskRef")) || !"sourceObservations".equals(text(left,"category"))
              || !text(left,"path").startsWith("/sourceObservations/"))throw invalid("NATIVE_SOURCE_SCOPE_TARGET_SELECTION_DIFFERS");
          int matches=0;ArrayNode proofs=physicalOrigins.get(targetTask+"\n"+currentTask);
          if(proofs!=null)for(JsonNode proof:proofs)if(targetTask.equals(proof.path("leftTaskRef").asText())
              && currentTask.equals(proof.path("rightTaskRef").asText())
              && text(left,"path").equals("/sourceObservations/"+proof.path("leftSelectionRef").asText())
              && text(selection,"path").equals("/sourceObservations/"+proof.path("rightSelectionRef").asText()))matches++;
          if(matches!=1)throw invalid("NATIVE_SOURCE_SCOPE_PHYSICAL_SELECTION_UNPROVEN");
        } else if(declared.has("targetSelection") && !selection.equals(declared.path("targetSelection")))
          throw invalid("NATIVE_SOURCE_SCOPE_TARGET_SELECTION_DIFFERS");
      } else throw invalid("NATIVE_SOURCE_SCOPE_TARGET_KIND_INVALID");
      if(selected.putIfAbsent(referenceTask+"\n"+comparison,declared)!=null)throw invalid("NATIVE_SOURCE_SCOPE_DUPLICATE");
    }
    // Directory order, then comparison order, is independent of declaration/call order and frozen in both preparations.
    ObjectNode next=goal.deepCopy(),map=object(next,"sourceMap"),input=object(next,"input");
    Map<String,String> addressValues=new LinkedHashMap<>();
    for(ObjectNode reference:tasks.values()) {
      String referenceTask=text(reference,"taskRef");if(!"REFERENCE".equals(reference.path("kind").asText()))continue;
      ObjectNode context=object(reference,"readingContext");var scopeEntries=object(context,"endpointScopes").fields();
      while(scopeEntries.hasNext()) {
        var entry=scopeEntries.next();ObjectNode declared=selected.get(referenceTask+"\n"+entry.getKey());if(declared==null)continue;
        ObjectNode scope=asObject(entry.getValue());String candidateTask=text(scope,"candidateTask"),currentTask=text(scope,"currentTask");
        ObjectNode candidateOwner=tasks.get(candidateTask);
        if(candidateOwner==null || !provenance.path("taskAuthentication").path(candidateTask).path("readable").asBoolean())
          throw invalid("NATIVE_SOURCE_SCOPE_CANDIDATE_UNAUTHENTICATED");
        ObjectNode candidates=object(scope,"candidateDefinitions");if(candidates.isEmpty())throw invalid("NATIVE_SOURCE_SCOPE_EMPTY");
        for(String task:List.of(referenceTask,currentTask))appendNativeTaskSourceContext(next,task,object(tasks.get(task),"readingContext"),packet);
        var definitions=candidates.fields();
        while(definitions.hasNext()) {
          var definition=definitions.next();ObjectNode address=asObject(definition.getValue());requireFields(address,Set.of("taskRef","category","path"));
          if(!candidateTask.equals(text(address,"taskRef")) || !"entities".equals(text(address,"category"))
              || !text(address,"path").matches("/ontology/entities/(0|[1-9][0-9]*)")
              || !address.equals(context.path("entityAliases").path(definition.getKey())))throw invalid("NATIVE_SOURCE_SCOPE_ALIAS_DIFFERS");
          ObjectNode candidate=null;String valueSha=null;
          for(ObjectNode row:records.values())if(address.equals(row.path("nativeRef"))) {
            JsonNode current=view.at("/nativeCorrections/currentDefinitions").path(text(row,"recordRef"));
            ObjectNode value=current.isObject()?asObject(current):object(row,"nativeValue");String rowSha=hash(value);
            if(valueSha!=null && !valueSha.equals(rowSha))throw invalid("NATIVE_SOURCE_SCOPE_TYPED_DEFINITION_DRIFT");
            if(candidate!=null)for(String stateField:List.of("recordValidationState","issues"))
              if(!candidate.path(stateField).equals(row.path(stateField)))throw invalid("NATIVE_SOURCE_SCOPE_TYPED_STATE_DRIFT");
            if(candidate==null) {candidate=row;valueSha=rowSha;}
          }
          if(candidate==null || !"entities".equals(candidate.path("category").asText()))throw invalid("NATIVE_SOURCE_SCOPE_DEFINITION_UNAVAILABLE");
          String addressKey=hash(address),priorSha=addressValues.putIfAbsent(addressKey,valueSha);
          if(priorSha!=null && !priorSha.equals(valueSha))throw invalid("NATIVE_SOURCE_SCOPE_TYPED_DEFINITION_DRIFT");
          String ref=text(candidate,"recordRef");JsonNode current=view.at("/nativeCorrections/currentDefinitions").path(ref);
          ObjectNode value=current.isObject()?asObject(current):object(candidate,"nativeValue");
          ObjectNode metadata=N.objectNode().put("qualification","FROZEN_ENDPOINT_CANDIDATE").put("useTaskRef",candidateTask)
              .put("valueSha256",valueSha).put("referenceTaskRef",referenceTask).put("scopeRef",entry.getKey());
          metadata.set("selectedSource",declared.path("selectedSource").deepCopy());
          ObjectNode state=metadata.putObject("candidateState");JsonNode validation=candidate.get("recordValidationState");
          if(validation==null)state.putNull("recordValidationState");else state.set("recordValidationState",validation.deepCopy());
          state.set("knownIssues",candidate.path("issues").isArray()?candidate.path("issues").deepCopy():N.arrayNode());
          ObjectNode contextsIndex=map.with("nativeRecordContexts");JsonNode previous=contextsIndex.path(ref);
          if(previous.isObject()) {
            for(String field:List.of("qualification","useTaskRef","valueSha256","candidateState"))
              if(!previous.path(field).equals(metadata.path(field)))throw invalid("NATIVE_SOURCE_SCOPE_TYPED_DEFINITION_DRIFT");
          } else putNativeRecordContext(map,ref,metadata);
          ObjectNode origin=declared.deepCopy();origin.put("currentTaskRef",currentTask).put("candidateTaskRef",candidateTask).put("valueSha256",valueSha);
          if(declared.has("targetSelection") && !targetTask.equals(currentTask)) {
            ArrayNode matching=origin.putArray("physicalOrigins");
            for(JsonNode proof:physicalOrigins.get(targetTask+"\n"+currentTask))if(declared.at("/targetSelection/path").asText().equals("/sourceObservations/"+proof.path("leftSelectionRef").asText())
                && declared.at("/selectedSource/path").asText().equals("/sourceObservations/"+proof.path("rightSelectionRef").asText()))matching.add(proof.deepCopy());
          }
          ObjectNode allOrigins=map.with("nativeEndpointScopeOrigins");ArrayNode origins=allOrigins.has(ref)?array(allOrigins,ref):allOrigins.putArray(ref);
          boolean recorded=false;for(JsonNode old:origins)if(old.equals(origin))recorded=true;if(!recorded)origins.add(origin);
          appendNativeEndpointContextRecord(next,candidate,object(candidateOwner,"readingContext"),packet,value);
        }
      }
    }
    goal.removeAll();goal.setAll(next);
  }

  private static boolean frozenEndpointContextsSelected(ObjectNode map) {
    if(!map.has("nativeEndpointContextRepresentation")) {
      if(map.has("nativeRecordContexts"))throw invalid("NATIVE_FROZEN_ENDPOINT_SELECTION_REQUIRED");return false;
    }
    if(!OntologyRefinementMaterial.FROZEN_ENDPOINT_USE_ORIGINS.equals(map.path("nativeEndpointContextRepresentation").asText()))
      throw invalid("NATIVE_FROZEN_ENDPOINT_REPRESENTATION_INVALID");
    return true;
  }

  private static void putNativeRecordContext(ObjectNode map,String ref,ObjectNode metadata) {
    ObjectNode contexts=map.with("nativeRecordContexts");
    if(contexts.has(ref) && !contexts.path(ref).equals(metadata))throw invalid("NATIVE_FROZEN_ENDPOINT_CONTEXT_DRIFT");
    contexts.set(ref,metadata.deepCopy());
  }

  private static String nativeRepairUseTask(ObjectNode map,String ref,JsonNode address) {
    if(!frozenEndpointContextsSelected(map))return text(asObject(address),"taskRef");
    JsonNode context=map.path("nativeRecordContexts").path(ref);
    if(context.isMissingNode())return text(asObject(address),"taskRef");
    ObjectNode metadata=asObject(context);String task=text(metadata,"useTaskRef"),qualification=text(metadata,"qualification");
    if(!Set.of("ACCEPTED_DERIVED_TYPE","FROZEN_ENDPOINT_CANDIDATE").contains(qualification)
        || "ACCEPTED_DERIVED_TYPE".equals(qualification) && text(metadata,"originRecordRef").isBlank()
        || "FROZEN_ENDPOINT_CANDIDATE".equals(qualification) && !task.equals(address.path("taskRef").asText())
        || !containsText(map.at("/scopedReadingTask/scopeTaskRefs"),task))throw invalid("NATIVE_REPAIR_USE_CONTEXT_UNAVAILABLE");
    return task;
  }

  /** Preserve all previous responsibilities and add only the new exact owner responsibilities. */
  public static ObjectNode mergeAdditionalMemberReviewScopes(ObjectNode parent,ObjectNode all,List<String> additions) {
    ObjectNode added=selectExactMemberReviewScopes(all,additions),result=parent.deepCopy();
    Map<String,ObjectNode> scopes=new LinkedHashMap<>();for(JsonNode row:result.path("scopes"))
      if(scopes.putIfAbsent(text(row,"scopeRef"),asObject(row))!=null)throw invalid("NATIVE_MEMBER_SCOPE_OWNER_AMBIGUOUS");
    for(JsonNode row:added.path("scopes")) {
      String ref=text(row,"scopeRef");ObjectNode target=scopes.get(ref);
      if(target==null) {scopes.put(ref,asObject(row).deepCopy());continue;}
      for(String field:List.of("taskRefs","contextTaskRefs","primaryRecordRefs","auxiliaryPrimaryRecordRefs","readableRecordRefs",
          "auxiliaryReadableRecordRefs","contextRecordRefs","readableContextRecordRefs","blockedRecordRefs","gaps")) {
        ArrayNode merged=N.arrayNode();Set<String> seen=new HashSet<>();
        for(JsonNode origin:List.of(target.path(field),row.path(field)))for(JsonNode item:origin)if(seen.add(hash(item)))merged.add(item.deepCopy());
        if(target.has(field)||row.has(field))target.set(field,merged);
      }
      Set<String> primary=new HashSet<>();for(String field:List.of("primaryRecordRefs","auxiliaryPrimaryRecordRefs"))
        for(JsonNode member:target.path(field))primary.add(member.asText());
      for(String field:List.of("contextRecordRefs","readableContextRecordRefs")) {
        ArrayNode context=N.arrayNode();for(JsonNode member:target.path(field))if(!primary.contains(member.asText()))context.add(member.deepCopy());target.set(field,context);
      }
      if(target.has("readingRecordOrder")) {
        Set<String> order=new LinkedHashSet<>();for(String field:List.of("readingRecordOrder","primaryRecordRefs","auxiliaryPrimaryRecordRefs","readableContextRecordRefs"))
          for(JsonNode member:target.path(field))order.add(member.asText());order.forEach(target.putArray("readingRecordOrder")::add);
      }
    }
    scopes.values().forEach(result.putArray("scopes")::add);result.put("scopeCount",scopes.size());
    Set<String> assigned=new HashSet<>(),allPrimary=new java.util.TreeSet<>();
    for(JsonNode row:result.path("scopes"))for(String field:List.of("primaryRecordRefs","auxiliaryPrimaryRecordRefs"))
      for(JsonNode member:row.path(field))if(!assigned.add(member.asText()))throw invalid("NATIVE_MEMBER_SCOPE_OWNER_AMBIGUOUS");
    for(JsonNode member:result.path("unassignedRecordRefs"))assigned.add(member.asText());
    for(JsonNode row:all.path("scopes"))for(String field:List.of("primaryRecordRefs","auxiliaryPrimaryRecordRefs"))for(JsonNode member:row.path(field))allPrimary.add(member.asText());
    for(JsonNode member:all.path("unselectedPrimaryRecordRefs"))allPrimary.add(member.asText());
    for(JsonNode member:parent.path("unselectedPrimaryRecordRefs"))allPrimary.add(member.asText());
    allPrimary.removeAll(assigned);allPrimary.forEach(result.putArray("unselectedPrimaryRecordRefs")::add);return result;
  }

  /** Select exact member responsibilities; other definitions remain read-only context. */
  public static ObjectNode selectExactMemberReviewScopes(ObjectNode all,List<String> requested) {
    Set<String> wanted=new LinkedHashSet<>(requested);
    if(wanted.isEmpty() || wanted.size()!=requested.size() || wanted.stream().anyMatch(r->r==null||r.isBlank()))
      throw invalid("NATIVE_MEMBER_SCOPE_SELECTION_INVALID");
    ObjectNode result=all.deepCopy();ArrayNode selected=result.putArray("scopes");
    Set<String> found=new LinkedHashSet<>(),unselected=new java.util.TreeSet<>();
    for(JsonNode row:all.path("scopes")) {
      ObjectNode scope=asObject(row).deepCopy();Set<String> primaries=new LinkedHashSet<>(),context=new LinkedHashSet<>();
      for(String role:List.of("primaryRecordRefs","auxiliaryPrimaryRecordRefs"))for(JsonNode ref:row.path(role)) {
        if(wanted.contains(ref.asText())) {if(!found.add(ref.asText()))throw invalid("NATIVE_MEMBER_SCOPE_OWNER_AMBIGUOUS");primaries.add(ref.asText());}
        else {unselected.add(ref.asText());context.add(ref.asText());}
      }
      for(String role:List.of("contextRecordRefs","readableContextRecordRefs"))for(JsonNode ref:row.path(role))context.add(ref.asText());
      if(primaries.isEmpty())continue;
      Set<String> readable=new LinkedHashSet<>();for(JsonNode ref:row.path("readableRecordRefs"))readable.add(ref.asText());
      for(JsonNode ref:row.path("auxiliaryReadableRecordRefs"))readable.add(ref.asText());
      if(!readable.containsAll(primaries))throw invalid("NATIVE_MEMBER_SCOPE_UNREADABLE");
      primaries.forEach(scope.putArray("primaryRecordRefs")::add);primaries.forEach(scope.putArray("readableRecordRefs")::add);
      scope.putArray("auxiliaryPrimaryRecordRefs");scope.putArray("auxiliaryReadableRecordRefs");context.removeAll(primaries);
      context.forEach(scope.putArray("contextRecordRefs")::add);context.forEach(scope.putArray("readableContextRecordRefs")::add);selected.add(scope);
    }
    if(!found.equals(wanted))throw invalid("NATIVE_MEMBER_SCOPE_TARGET_MISSING");
    for(JsonNode ref:all.path("unselectedPrimaryRecordRefs"))if(!wanted.contains(ref.asText()))unselected.add(ref.asText());
    unselected.forEach(result.putArray("unselectedPrimaryRecordRefs")::add);result.put("scopeCount",selected.size());return result;
  }

  private static String nativeOriginalReceipt(ObjectNode directory,String ref) {
    ObjectNode found=null;
    for(JsonNode row:directory.path("records"))if(ref.equals(row.path("recordRef").asText())) {
      if(found!=null)throw invalid("NATIVE_CORRECTION_ORIGIN_AMBIGUOUS");found=asObject(row);
    }
    if(found==null)throw invalid("NATIVE_CORRECTION_ORIGIN_MISSING");
    String receipt=directory.path("sourceCheckpoints").path(text(found,"originCheckpointRef"))
        .at("/checkpoint/moduleReceiptSha256/value").asText();
    if(!receipt.matches("[0-9a-f]{64}"))throw invalid("NATIVE_CORRECTION_SOURCE_RECEIPT_MISSING");
    return receipt;
  }

  private static void verifyNativeDecisionCoverage(ObjectNode view,ObjectNode decisions,ArrayNode groupGoals) {
    Set<String> expected=new HashSet<>(), actual=new HashSet<>();
    for(JsonNode member:nativeRepairMembers(groupGoals,view)) expected.add(text(member,"recordRef"));
    for(String field:List.of("targets","unresolvedTargets")) {
      if(!decisions.path(field).isArray())throw invalid("NATIVE_CORRECTION_DECISION_COVERAGE");
      for(JsonNode target:decisions.path(field))if(!actual.add(text(target,"recordRef")))
        throw invalid("NATIVE_CORRECTION_DECISION_DUPLICATE");
    }
    if(!actual.equals(expected))throw invalid("NATIVE_CORRECTION_DECISION_COVERAGE");
  }

  private static ArrayNode nativeGoalsAtDecisions(ArrayNode regenerated,ObjectNode decisions) {
    if(!"native-confirmed-record-target-decisions".equals(decisions.path("schemaVersion").asText()))
      throw invalid("NATIVE_CORRECTION_DECISIONS_FORMAT");
    if (decisions.has("priorityRecordRefs")) {
      regenerated = regenerated.deepCopy(); List<String> priorities = new ArrayList<>();
      for (JsonNode ref : array(decisions,"priorityRecordRefs")) priorities.add(ref.asText());
      List<String> seeds = new ArrayList<>(); for (JsonNode ref : array(decisions,"prioritySeeds")) seeds.add(ref.asText());
      orderNativeCorrectionGoals(regenerated,priorities,seeds);
    }
    Map<String,ObjectNode> goals=index(regenerated,"stableIdentity");ArrayNode result=N.arrayNode();Set<String> seen=new HashSet<>();
    for(JsonNode target:decisions.path("targets")) {
      String stable=text(target,"stableIdentity");ObjectNode generated=goals.get(stable);
      if(generated==null || !seen.add(stable) || !target.path("nextRound").canConvertToInt()
          || target.path("nextRound").asInt()<1 || target.path("nextRound").asInt()>OntologyRecordCorrectionLoop.nativeScopedRoundLimit(generated))throw invalid("NATIVE_CORRECTION_DECISION_TARGET");
      ObjectNode goal=generated.deepCopy().put("nextRound",target.path("nextRound").asInt());
      if(!hash(goal).equals(target.path("goalSha256").asText())
          || !goal.at("/sourceMap/nativeCorrectionOrigin/recordRef").equals(target.path("recordRef")))
        throw invalid("NATIVE_CORRECTION_DECISION_DRIFT");
      result.add(goal);
    }
    List<String> expectedOrder = new ArrayList<>(), actualOrder = new ArrayList<>();
    for (JsonNode goal : regenerated) if (seen.contains(text(goal,"stableIdentity"))) expectedOrder.add(text(goal,"stableIdentity"));
    for (JsonNode goal : result) actualOrder.add(text(goal,"stableIdentity"));
    if (!expectedOrder.equals(actualOrder)) throw invalid("NATIVE_CORRECTION_DECISION_ORDER");
    return result;
  }

  /** Re-derives targets from confirmed errors; a saved decision cannot add fields or records. */
  public static ArrayNode reopenNativeCorrectionGoals(VerifiedNativeReviews verified,ArrayNode groupGoals,
      ObjectNode decisions,PrivateModelJobResultStore journal) {
    if(verified==null || !verified.goalsSha256.equals(hash(groupGoals)))throw invalid("NATIVE_CORRECTION_AUTHORITY_REQUIRED");
    verifyNativeDecisionCoverage(verified.view,decisions,groupGoals);
    verifyNativeCorrectionPriorities(groupGoals,decisions,verified.correctionSeeds);
    return nativeGoalsAtDecisions(array(nativeCorrectionGoals(groupGoals,verified.view,
        text(verified.handoff.directory(),"sourceKey"),journal,false),"goals"),decisions);
  }

  /** One operation-owned cursor; no ancestor reopen, new task graph or independent scheduler. */
  public static final class NativeCorrectionProgress {
    private final ObjectNode directory, current, decisions;
    private final ArrayNode groups, originalGoals, sessions = N.arrayNode();
    private final PrivateModelJobResultStore journal;
    private final AnalysisRunId run;
    private final PrivateModelJobResultStore.ReadingBudgetBinding shared;
    private final Map<String,String> bodies = new LinkedHashMap<>();
    private final Map<String,ObjectNode> units;
    private List<String> priorities;
    private final List<String> prioritySeeds;
    private final Map<String,ObjectNode> declaredByStable;
    private int position;
    private ObjectNode pending;
    private final RetainedReferenceProtection retainedProtection;

    private NativeCorrectionProgress(ObjectNode directory, ObjectNode packet, ArrayNode groups, ObjectNode current,
        PrivateModelJobResultStore journal, AnalysisRunId run,
        PrivateModelJobResultStore.ReadingBudgetBinding shared, ObjectNode decisions, List<String> prioritySeeds) {
      this(directory,packet,groups,current,journal,run,shared,decisions,prioritySeeds,null);
    }
    private NativeCorrectionProgress(ObjectNode directory, ObjectNode packet, ArrayNode groups, ObjectNode current,
        PrivateModelJobResultStore journal, AnalysisRunId run,
        PrivateModelJobResultStore.ReadingBudgetBinding shared, ObjectNode decisions, List<String> prioritySeeds,
        RetainedReferenceProtection retainedProtection) {
      this.retainedProtection=retainedProtection;
      verifyNativeDecisionCoverage(current, decisions, groups);
      verifyNativeCorrectionPriorities(groups,decisions,prioritySeeds);
      this.prioritySeeds = List.copyOf(prioritySeeds);
      priorities = prioritySeeds.isEmpty() ? List.of() : nativeCorrectionPriorities(groups,prioritySeeds);
      declaredByStable = index(array(decisions,"targets"),"stableIdentity");
      this.directory = directory; this.groups = groups.deepCopy(); this.current = current; this.journal = journal;
      this.run = run; this.shared = shared; this.decisions = decisions.deepCopy();
      originalGoals = nativeGoalsAtDecisions(array(nativeCorrectionGoals(groups, current,
          text(directory,"sourceKey"), journal, false), "goals"), decisions);
      for (JsonNode source : packet.path("sourceUnits"))
        if (bodies.put(text(source,"sourceRef"),text(source,"text")) != null) throw invalid("NATIVE_SOURCE_DUPLICATE");
      units = index(array(packet,"codeUnits"),"unitRef");
    }

    public boolean hasNext() { return position < originalGoals.size(); }

    private boolean readCheckOnly() {
      for(JsonNode group:groups)if(group.at("/sourceMap/nativeUnreviewedScopeReadCheckOnly").asBoolean())return true;
      return false;
    }

    public int remainingPriorityTargets() {
      if(readCheckOnly())return 0;
      int count = 0;
      for (int at = position; at < originalGoals.size(); at++)
        if (!priorities.isEmpty() && nativeCorrectionPriority(originalGoals.get(at),priorities,prioritySeeds,(current.at("/nativeCorrections/currentDefinitions") instanceof ObjectNode definitions ? definitions : N.objectNode())) < 3) count++;
      return count;
    }

    public boolean deferNextTarget() {
      if(readCheckOnly())return true;
      if (priorities.isEmpty() || prioritySeeds.isEmpty()) return false;
      boolean currentSource=false;
      for(JsonNode group:groups)currentSource |= group.at("/sourceMap/nativeCurrentSourceSha256").isTextual();
      ObjectNode definitions=current.at("/nativeCorrections/currentDefinitions") instanceof ObjectNode value ? value : N.objectNode();
      return currentSource && nativeCorrectionPriority(nextGoal(),priorities,prioritySeeds,definitions)>=3;
    }

    public ObjectNode nextGoal() {
      if (!hasNext()) throw invalid("NATIVE_CORRECTION_PROGRESS_COMPLETE");
      if (pending != null) return pending.deepCopy();
      ObjectNode original = asObject(originalGoals.get(position)); String stable = text(original,"stableIdentity");
      String ref = original.at("/sourceMap/nativeCorrectionOrigin/recordRef").asText();
      Map<String,ObjectNode> generated = index(array(nativeCorrectionGoals(groups,current,text(directory,"sourceKey"),journal,false,Set.of(ref)),"goals"),"stableIdentity");
      ObjectNode next = generated.get(stable);
      if (next == null) throw invalid("NATIVE_CORRECTION_FORWARD_TARGET_UNAVAILABLE");
      next.put("nextRound", original.path("nextRound").asInt());
      if (!original.at("/sourceMap/nativeCorrectionOrigin/nativeRef").equals(next.at("/sourceMap/nativeCorrectionOrigin/nativeRef")))
        throw invalid("NATIVE_CORRECTION_FORWARD_ORIGIN_DRIFT");
      pending = next; return pending.deepCopy();
    }

    public void acceptReport(ObjectNode row) {
      if(row.path("report").path("tasks").isArray()&&row.path("report").path("tasks").isEmpty()) {acceptReport(row,null);return;}
      try(var proof=journal.openCompletedOntologyReadingVerification(shared)){acceptReport(row,proof);}
    }
    private void acceptReport(ObjectNode row,PrivateModelJobResultStore.CompletedOntologyReadingVerification proof) {
      ObjectNode goal = nextGoal(), original = asObject(originalGoals.get(position));
      String stable = text(goal,"stableIdentity");
      if (!stable.equals(text(row,"stableIdentity"))) throw invalid("NATIVE_CORRECTION_REPORT_ORDER");
      if (row.has("preparedGoalSha256")) {
        if (!hash(goal).equals(text(row,"preparedGoalSha256"))) throw invalid("NATIVE_CORRECTION_PREPARATION_DRIFT");
      } else {
        // Historical reports retain their exact original preparation. New forward requests
        // cannot use this branch: their saved request/fingerprint will differ from original.
        goal = original;
      }
      ObjectNode report=object(row,"report");
      boolean deferred=false;
      for(JsonNode disposition:report.path("dispositions"))deferred |= "NOT_SELECTED_FOR_CURRENT_REPAIR".equals(disposition.path("state").asText());
      if(deferred)verifyCurrentTargetDeferral(deferNextTarget(),report);
      ObjectNode target = declaredByStable.get(stable);
      ArrayNode exact = authenticateNativeCorrectionTarget(directory,goal,target,object(row,"report"),journal,run,shared,bodies,units,proof);
      appendNativeFieldCorrections(current,N.arrayNode().add(goal),exact,retainedProtection);
      sessions.addAll(exact); position++; pending = null;
      if (!prioritySeeds.isEmpty()) {
        ArrayNode currentGroups = N.arrayNode();
        for (JsonNode group : groups) currentGroups.add(nativeRepairContext(asObject(group),current));
        priorities = nativeCorrectionPriorities(currentGroups,prioritySeeds);
        ArrayNode tail = N.arrayNode(); for (int at=position;at<originalGoals.size();at++) tail.add(originalGoals.get(at));
        ObjectNode definitions = current.at("/nativeCorrections/currentDefinitions") instanceof ObjectNode value ? value : N.objectNode();
        orderNativeCorrectionGoals(tail,priorities,prioritySeeds,definitions);
        for (int at=0;at<tail.size();at++) originalGoals.set(position+at,tail.get(at));
      }
    }

    public void requireComplete() {
      if (hasNext() || pending != null) throw invalid("NATIVE_CORRECTION_TARGET_DISPOSITION_MISSING");
    }
  }

  private static ArrayNode reopenNativeCorrections(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      ArrayNode groupGoals,ObjectNode view,PrivateModelJobResultStore journal,AnalysisRunId run,
      PrivateModelJobResultStore.ReadingBudgetBinding shared,ObjectNode decisions,ArrayNode reports,List<String> prioritySeeds) {
    return reopenNativeCorrections(handoff,groupGoals,view,journal,run,shared,decisions,reports,prioritySeeds,null);
  }
  private static ArrayNode reopenNativeCorrections(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      ArrayNode groupGoals,ObjectNode view,PrivateModelJobResultStore journal,AnalysisRunId run,
      PrivateModelJobResultStore.ReadingBudgetBinding shared,ObjectNode decisions,ArrayNode reports,List<String> prioritySeeds,
      RetainedReferenceProtection retainedProtection) {
    NativeCorrectionProgress progress = new NativeCorrectionProgress(handoff.directory(), handoff.sourcePacket(),
        groupGoals,view,journal,run,shared,decisions,prioritySeeds,retainedProtection);
    try(var proof=journal.openCompletedOntologyReadingVerification(shared)) {
      for (JsonNode row : reports) progress.acceptReport(asObject(row),proof);
    }
    progress.requireComplete(); return progress.sessions;
  }

  private static void verifyCurrentTargetDeferral(boolean outsideCurrentScope,ObjectNode report) {
    if(!outsideCurrentScope)throw invalid("NATIVE_CURRENT_PRIORITY_TARGET_DEFERRED");
    for(String field:List.of("modelStarts","newModelStarts","startAttempts","unknownStarts"))
      if(report.path(field).asInt(-1)!=0)throw invalid("NATIVE_CURRENT_DEFERRED_TARGET_HAS_WORK");
    for(String field:List.of("tasks","sessions","supplements"))
      if(!report.path(field).isArray() || !report.path(field).isEmpty())throw invalid("NATIVE_CURRENT_DEFERRED_TARGET_HAS_WORK");
    if(!report.path("dispositions").isArray() || report.path("dispositions").size()!=1
        || !"NOT_SELECTED_FOR_CURRENT_REPAIR".equals(report.at("/dispositions/0/state").asText())
        || report.at("/dispositions/0/scopeRef").asText().isBlank())throw invalid("NATIVE_CURRENT_DEFERRED_DISPOSITION_INVALID");
  }

  private static ArrayNode authenticateNativeCorrectionTarget(ObjectNode directory,ObjectNode goal,ObjectNode target,
      ObjectNode report,PrivateModelJobResultStore journal,AnalysisRunId run,
      PrivateModelJobResultStore.ReadingBudgetBinding shared,Map<String,String> bodies,Map<String,ObjectNode> units,
      PrivateModelJobResultStore.CompletedOntologyReadingVerification proof) {
    String stable = text(goal,"stableIdentity");
      String receipt=nativeOriginalReceipt(directory,text(target,"recordRef"));
      if(!receipt.equals(text(target,"sourceReceiptSha256")))throw invalid("NATIVE_CORRECTION_SOURCE_RECEIPT_DRIFT");
      ObjectNode origin=object(object(goal,"sourceMap"),"nativeCorrectionOrigin"),nativeRef=object(origin,"nativeRef");
      journal.verifyOntologyNativeRecordCorrectionAnchor(shared.sourceBasisSha256(),text(nativeRef,"taskRef"),
          text(nativeRef,"category"),text(nativeRef,"path"),receipt,stable);
      int starting=goal.path("nextRound").asInt();
      for(int r=1;r<starting;r++) {
        ObjectNode prior=journal.ontologyRefinementRecordAttemptOrigin(stable,r,3).orElseThrow(()->invalid("NATIVE_CORRECTION_PRIOR_ORIGIN_MISSING"));
        if(run.value().equals(prior.path("runId").asText()))throw invalid("NATIVE_CORRECTION_STARTING_ROUND_DRIFT");
      }
      ArrayNode exact=OntologyRecordCorrectionLoop.reopenScopedLiveSessions(journal,run,N.arrayNode().add(goal),report);
      if(!nativeSessionClaimsMatch(exact,report.path("sessions")))throw invalid("NATIVE_CORRECTION_SESSION_DRIFT");
      for(JsonNode session:exact)for(JsonNode capture:session.path("readings")) {
        String key=capture.at("/outcome/taskKey").asText();
        if(!capture.equals(authenticateNativeReading(journal,run,key)))throw invalid("NATIVE_CORRECTION_CAPTURE_DRIFT");
        authenticateLiveReading(asObject(capture),bodies,units,text(object(goal,"input"),"sourceBasis"));
        String fingerprint=capture.at("/outcome/request/inputFingerprint").asText();
        // The exact original started receipt owns the full request fingerprint.
        ObjectNode started=journal.readOntologyStarted(key).orElseThrow(()->invalid("NATIVE_CORRECTION_START_MISSING"));
        fingerprint=text(started,"inputFingerprint");
        if("CORRECT".equals(capture.at("/outcome/metadata/sourceMap/scopedReadingTask/stage").asText())) {
          int round=capture.at("/outcome/metadata/sourceMap/recordCorrection/round").asInt();
          ObjectNode recordOrigin=nativeCorrectionAttemptOrigin(journal,goal,round)
              .orElseThrow(()->invalid("NATIVE_CORRECTION_RECORD_ORIGIN_MISSING"));
          if(!run.value().equals(recordOrigin.path("runId").asText()) || !key.equals(recordOrigin.path("taskKey").asText())
              || !fingerprint.equals(recordOrigin.path("inputFingerprint").asText()))throw invalid("NATIVE_CORRECTION_RECORD_ORIGIN_DRIFT");
          if(proof==null)throw invalid("NATIVE_CORRECTION_COMPLETION_AUTHORITY_REQUIRED");
          proof.verifyRecordStart(journal,shared,stable,journal.ontologyReadingAttemptKey("ontology-refinement",key,fingerprint));
        } else {
          if(proof==null)throw invalid("NATIVE_CORRECTION_COMPLETION_AUTHORITY_REQUIRED");
          proof.verifyStart(journal,shared,run,key,fingerprint);
        }
      }
    return exact;
  }

  /** Reads actual CHECK captures and completed physical starts; an external pass label is never sufficient. */
  private static ArrayNode verifySupplementalMechanismGate(ObjectNode gate,PrivateModelJobResultStore journal,
      PrivateModelJobResultStore.ReadingBudgetBinding shared) {
    requireFields(gate,Set.of("schemaVersion","cohortId","sourceBasisSha256","strategy","checks"));
    if(!"ontology-native-correction-mechanism-acceptance".equals(gate.path("schemaVersion").asText())
        || !shared.cohortId().equals(gate.path("cohortId").asText()) || !shared.sourceBasisSha256().equals(gate.path("sourceBasisSha256").asText())
        || !"mechanically-grounded-actual-use".equals(gate.path("strategy").asText()) || !gate.path("checks").isArray() || gate.path("checks").size()!=4)
      throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
    int positive=0,negative=0;Set<String> identities=new HashSet<>();ArrayNode actualNegatives=N.arrayNode();
    try(var budgetProof=journal.openCompletedOntologyReadingVerification(shared)) {
      for(JsonNode value:gate.path("checks")) {
        ObjectNode check=asObject(value);requireFields(check,Set.of("runId","taskKey","expectedDecision","sourceAudit"));
        AnalysisRunId run=AnalysisRunId.parse(text(check,"runId"));String task=text(check,"taskKey"),expected=text(check,"expectedDecision");
        if(!Set.of("ACCEPT","REJECT").contains(expected) || !identities.add(run.value()+"\n"+task))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
        ObjectNode capture=authenticateNativeReading(journal,run,task),outcome=object(capture,"outcome"),metadata=object(outcome,"metadata"),map=object(metadata,"sourceMap");
        if(!"ONTOLOGY_SCOPED_CHECK".equals(outcome.path("kind").asText()) || !metadata.path("requestStarted").asBoolean()
            || !metadata.path("requestEnded").asBoolean() || !metadata.path("structureValid").asBoolean()
            || !"mechanically-grounded-actual-use".equals(map.path("nativeCurrentValidation").asText())
            || !"gpt-5.6-luna".equals(metadata.at("/modelConfiguration/model").asText()) || !"low".equals(metadata.at("/modelConfiguration/reasoningEffort").asText())
            || !"fast".equals(metadata.at("/modelConfiguration/serviceTier").asText()) || !metadata.at("/modelConfiguration/fastMode").asBoolean()
            || !"gpt-5.6-luna".equals(metadata.at("/returnedRuntimeIdentity/model").asText()) || !"low".equals(metadata.at("/returnedRuntimeIdentity/reasoningEffort").asText()))
          throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
        budgetProof.verifyStart(journal,shared,run,task,text(metadata,"inputFingerprint"));
        ObjectNode saved=object(outcome,"request");ObjectNode supplied=asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(Base64.getDecoder().decode(text(saved,"inputBase64")))));
        var prepared=OntologyRefinementMaterial.prepareScopedLive("CHECK",supplied,map);
        Map<String,String> bodies=new LinkedHashMap<>();for(JsonNode body:prepared.input().path("sourceUnits"))bodies.put(text(body,"sourceRef"),text(body,"text"));
        authenticateLiveReading(capture,bodies,index(array(prepared.input(),"codeUnits"),"unitRef"),text(prepared.input(),"sourceBasis"));
        if(!prepared.request().untrustedInputJson().equals(ImmutableBytes.copyOf(Base64.getDecoder().decode(text(saved,"inputBase64")))))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
        if(!prepared.request().outputJsonSchema().equals(ImmutableBytes.copyOf(Base64.getDecoder().decode(text(saved,"schemaBase64")))))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
        if(!prepared.request().systemInstructions().equals(saved.path("systemInstructions").asText()) || prepared.request().maxOutputBytes()!=saved.path("maxOutputBytes").asInt())throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
        ObjectNode response=OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(object(outcome,"response")));
        JsonNode current=asObject(JSON.parseStrictJson(prepared.request().untrustedInputJson())).path("currentRecord");
        ObjectNode audit=object(check,"sourceAudit");requireFields(audit,Set.of("author","inputFingerprint","outcomeSha256","valueSha256","sourceUnitsSha256","expectedDecision","evidenceAccepted"));
        if(text(audit,"author").isBlank() || !audit.path("evidenceAccepted").isBoolean() || !audit.path("evidenceAccepted").asBoolean() || !expected.equals(audit.path("expectedDecision").asText())
            || !metadata.path("inputFingerprint").equals(audit.path("inputFingerprint")) || !hash(outcome).equals(audit.path("outcomeSha256").asText())
            || !current.path("valueSha256").equals(audit.path("valueSha256")) || !hash(prepared.input().path("sourceUnits")).equals(audit.path("sourceUnitsSha256").asText()))
          throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_SOURCE_AUDIT_INVALID");
        boolean semanticReject=false;int semanticCount=0;for(JsonNode verdict:response.path("semanticChecks")) {semanticCount++;semanticReject|="REJECT".equals(verdict.path("decision").asText());if("ACCEPT".equals(expected)&&!"ACCEPT".equals(verdict.path("decision").asText()))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");}
        for(JsonNode limit:response.path("retainedLimits"))if(!"RETAIN_AS_LIMIT".equals(limit.path("disposition").asText()))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
        if(semanticCount==0 || !expected.equals(response.at("/recordReview/decision").asText()))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
        ArrayNode issues=OntologyRefinementMaterial.scopedLiveV2ReviewIssues(prepared,response);
        if("ACCEPT".equals(expected)) {if(!issues.isEmpty())throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");for(JsonNode atom:response.path("atomicReviews"))if(!"ACCEPT".equals(atom.path("decision").asText()))throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");positive++;}
        else {
          if(!semanticReject || response.at("/recordReview/remainingIssues").isEmpty())throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
          ObjectNode withoutReportedIssues=response.deepCopy();object(withoutReportedIssues,"recordReview").putArray("remainingIssues");
          for(JsonNode issue:OntologyRefinementMaterial.scopedLiveV2ReviewIssues(prepared,withoutReportedIssues))
            if(!Set.of("SEMANTIC_CLAIM_NOT_ACCEPTED","WHOLE_RECORD_NOT_ACCEPTED").contains(issue.path("problem").asText()))
              throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
          for(JsonNode issue:issues) {
            if(Set.of("SEMANTIC_CLAIM_NOT_ACCEPTED","WHOLE_RECORD_NOT_ACCEPTED").contains(issue.path("problem").asText()))continue;
            boolean matched=false;for(JsonNode remaining:response.at("/recordReview/remainingIssues"))if(remaining.path("problem").equals(issue.path("problem")) && remaining.path("fieldPath").equals(issue.path("fieldPath")) && !current.path("value").at(remaining.path("fieldPath").asText()).isMissingNode())matched=true;
            if(!matched)throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");
          }
          ObjectNode witness=actualNegatives.addObject();witness.set("input",prepared.input());witness.set("sourceMap",map);negative++;
        }
      }
    }
    if(positive!=2 || negative!=2)throw invalid("NATIVE_SUPPLEMENTAL_MECHANISM_GATE_INVALID");return actualNegatives;
  }

  private static java.util.Optional<ObjectNode> nativeCorrectionAttemptOrigin(PrivateModelJobResultStore journal,ObjectNode goal,int round) {
    if(round>=1 && round<=3)return journal.ontologyRefinementRecordAttemptOrigin(text(goal,"stableIdentity"),round,3);
    if(round!=4 || OntologyRecordCorrectionLoop.nativeScopedRoundLimit(goal)!=4)throw invalid("NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID");
    return journal.ontologySupplementalCorrectionOrigin(OntologyRecordCorrectionLoop.nativeScopedSupplementalBinding(journal,goal));
  }

  /** Only mechanical aggregation; individual reports remain separately authenticated. */
  public static ObjectNode nativeAggregateReport(ObjectNode initial,ObjectNode decisions,ArrayNode corrections) {
    ObjectNode report=initial.deepCopy();report.set("initialExecution",initial.deepCopy());
    report.set("correctionDecisions",decisions.deepCopy());report.set("recordCorrections",corrections.deepCopy());
    for(JsonNode row:corrections) {
      JsonNode part=row.path("report");
      for(String count:List.of("modelStarts","newModelStarts","startAttempts","unknownStarts"))
        report.put(count,Math.addExact(report.path(count).asInt(),part.path(count).asInt()));
      for(String list:List.of("tasks","dispositions","supplements"))report.withArray(list).addAll((ArrayNode)part.path(list));
    }
    return report;
  }
  private static void verifyNativeAggregateReport(ObjectNode report,ObjectNode initial,ArrayNode corrections) {
    if(!nativeAggregateReport(initial,object(report,"correctionDecisions"),corrections).equals(report))throw invalid("NATIVE_CORRECTION_AGGREGATE_DRIFT");
  }

  /** Exact addresses become presentation links; this does not decide semantic identity/ownership. */
  private static void attachNativePresentation(ObjectNode view, ObjectNode scopePlan) {
    attachNativePresentation(view, scopePlan, true);
  }

  private static void attachNativePresentation(ObjectNode view, ObjectNode scopePlan, boolean includeAdopted) {
    ObjectNode effective = object(view, "effectiveCatalog");
    if (includeAdopted) attachNativeAdoptedRecords(view, effective);
    Map<String, ObjectNode> records = index(array(effective, "records"), "id");
    Map<String, ObjectNode> objects = index(array(effective, "objects"), "id");
    for (ObjectNode object : objects.values()) object.putArray("displayProperties");
    for (ObjectNode record : records.values()) {
      String owner = record.path("ownerRef").asText();
      if (objects.containsKey(owner)) {
        if (!record.has("owners")) record.putArray("owners").add(owner);
        if ("properties".equals(record.path("kind").asText()))
          ((ArrayNode) objects.get(owner).path("displayProperties")).add(record.deepCopy());
      }
    }
    ObjectNode overview = effective.putObject("overviewGraph");
    ArrayNode nodes = overview.putArray("nodes"), edges = overview.putArray("edges");
    for (var entry : objects.entrySet()) {
      ObjectNode node = nodes.addObject().put("id", entry.getKey()).put("key", entry.getKey());
      node.put("name", entry.getValue().path("name").asText(entry.getValue().path("businessName").asText(entry.getKey())));
      node.put("kind", "objects");
      ObjectNode original = records.get(entry.getKey());
      if (original != null) original.set("displayProperties", entry.getValue().path("displayProperties").deepCopy());
    }
    for (JsonNode raw : effective.path("relations")) {
      ObjectNode relation = asObject(raw); String id = text(relation, "id");
      String from = relation.path("fromRef").asText(), to = relation.path("toRef").asText();
      if (from.isBlank() || to.isBlank()) continue;
      relation.put("from", from).put("to", to);
      String facet = "REFERENCE".equals(relation.path("relationKind").asText()) ? "field-reference" : "unclassified";
      relation.put("relationFacet", facet);
      if (records.containsKey(id)) {
        records.get(id).put("from", from).put("to", to).put("relationFacet", facet);
      }
      if (!objects.containsKey(from) || !objects.containsKey(to)) continue;
      edges.addObject().put("id", "native-edge:" + id).put("key", "native-edge:" + id)
          .put("from", from).put("to", to).put("relationKey", id).put("recordRef", id).put("relationFacet", facet);
    }
    ArrayNode scopes = effective.putArray("scopes");
    for (JsonNode source : scopePlan.path("scopes")) {
      String ref = source.path("scopeRef").asText(); if (ref.isBlank()) continue;
      ObjectNode scope = scopes.addObject().put("id", ref).put("key", ref);
      Set<String> members = new LinkedHashSet<>(), relationRefs = new LinkedHashSet<>();
      for (String field : List.of("primaryRecordRefs", "contextRecordRefs"))
        for (JsonNode member : source.path(field)) if (records.containsKey(member.asText())) members.add(member.asText());
      String label = "";
      for (JsonNode member : source.path("primaryRecordRefs")) {
        ObjectNode record = records.get(member.asText()); if (record == null) continue;
        if ("relations".equals(record.path("kind").asText())) relationRefs.add(member.asText());
        if (label.isBlank() && objects.containsKey(member.asText()))
          label = record.path("name").asText(record.path("businessName").asText());
      }
      if (label.isBlank()) for (String member : members) {
        ObjectNode record = records.get(member);
        label = record.path("name").asText(record.path("businessName").asText()); if (!label.isBlank()) break;
      }
      for (JsonNode adopted : view.at("/scopedRelations/adoptedItems")) {
        String relation = adopted.path("itemRef").asText();
        if ("ADOPTED".equals(adopted.path("disposition").asText())
            && ref.equals(adopted.path("scopeRef").asText())
            && members.contains(adopted.at("/originalClaim/targetRef").asText()) && records.containsKey(relation)) {
          members.add(relation); relationRefs.add(relation);
        }
      }
      scope.put("name", label.isBlank() ? ref : label);
      ArrayNode values = scope.putArray("records"), links = scope.putArray("relationRefs");
      members.forEach(values::add); relationRefs.forEach(links::add);
      ObjectNode graph = scope.putObject("view").putObject("graph");
      ArrayNode scopedNodes = graph.putArray("nodes"), scopedEdges = graph.putArray("edges"), nodeRefs = graph.putArray("nodeRefs");
      for (JsonNode node : nodes) if (members.contains(node.path("id").asText())) {
        scopedNodes.add(node.deepCopy()); nodeRefs.add(node.path("id").asText());
      }
      for (JsonNode edge : edges) if (relationRefs.contains(edge.path("recordRef").asText())
          && members.contains(edge.path("from").asText()) && members.contains(edge.path("to").asText())) scopedEdges.add(edge.deepCopy());
    }
  }

  /** Projects only already-adopted typed items; does not decide identity or acceptance. */
  private static void attachNativeAdoptedRecords(ObjectNode view, ObjectNode effective) {
    Map<String, ObjectNode> records = index(array(effective, "records"), "id");
    Map<String, ObjectNode> relations = index(array(effective, "relations"), "id");
    for (JsonNode item : view.at("/scopedRelations/adoptedItems")) {
      if (!"ADOPTED".equals(item.path("disposition").asText())
          || !"ACCEPTED".equals(item.path("semanticReview").asText())
          || !"VERIFIED".equals(item.path("sourceCheck").asText())
          || !Set.of("ASSOCIATION", "PART_WHOLE").contains(item.path("kind").asText())) continue;
      String id = text(item, "itemRef");
      ObjectNode row = asObject(item).deepCopy().put("id", id).put("key", id)
          .put("kind", "relations").put("relationKind", item.path("kind").asText())
          .put("name", item.at("/originalClaim/text").asText())
          .put("meaning", item.at("/originalClaim/text").asText());
      if (records.containsKey(id) || relations.containsKey(id)) {
        if (!row.equals(records.get(id)) || !row.equals(relations.get(id))) throw invalid("NATIVE_DERIVED_RECORD_COLLISION");
      } else {
        effective.withArray("relations").add(row.deepCopy()); effective.withArray("records").add(row.deepCopy());
        relations.put(id, row); records.put(id, row);
      }
    }
    for (JsonNode facet : view.at("/scopedRelations/facets")) {
      String owner = facet.path("ownerRelationRef").asText(), bucket = facet.path("facet").asText();
      if (!"ADOPTED".equals(facet.path("disposition").asText())
          || !"ACCEPTED".equals(facet.path("semanticReview").asText())
          || !"VERIFIED".equals(facet.path("sourceCheck").asText())
          || !Set.of("connections", "constraints", "conditions", "actions", "results").contains(bucket)
          || !relations.containsKey(owner)) continue;
      for (String list : List.of("relations", "records")) for (JsonNode value : effective.path(list))
        if (owner.equals(value.path("id").asText())) {
          ObjectNode relation = asObject(value);
          boolean present = false;
          for (JsonNode prior : relation.path("nativeReviewedFacets"))
            if (prior.path("itemRef").equals(facet.path("itemRef"))) present = true;
          if (present) continue;
          relation.withArray("nativeReviewedFacets").add(facet.deepCopy());
          if (bucket.equals("connections")) relation.withArray(bucket).addAll(array(asObject(facet), "connections").deepCopy());
          else relation.withArray(bucket).add(facet.deepCopy());
        }
    }
  }

  /** A compact report binds exact session/question/task addresses; raw stays in the journal. */
  private static boolean nativeSessionClaimsMatch(JsonNode actual, JsonNode claimed) {
    if (actual.equals(claimed)) return true;
    if (!actual.isArray() || !claimed.isArray()) return false;
    ArrayNode compact = N.arrayNode();
    for (JsonNode session : actual) {
      if (!session.path("sessionRef").isTextual() || !session.path("questionRefs").isArray()
          || !session.path("readings").isArray()) return false;
      ObjectNode row = compact.addObject().put("sessionRef", session.path("sessionRef").asText());
      row.set("questionRefs", session.path("questionRefs").deepCopy());
      ArrayNode readings = row.putArray("readings");
      for (JsonNode reading : session.path("readings")) {
        String task = reading.at("/outcome/taskKey").asText();
        if (task.isBlank()) return false;
        readings.addObject().put("taskKey", task);
      }
    }
    return compact.equals(claimed);
  }

  /** Five actual publication values; the independent Reader must regenerate these from authority. */
  public static Map<String, JsonNode> documentsNativeFirstReadingReviews(AnalysisRunId run,
      VerifiedNativeReviews verified, ArtifactReference privateInput) {
    if (run == null || verified == null || privateInput == null) throw invalid("NATIVE_PUBLICATION_INPUTS");
    ObjectNode binding = verified.binding();
    binding.set("privateInputRef", OntologyPublicationSupport.metadataNode(privateInput));
    ObjectNode scope = N.objectNode().put("mode", "NATIVE_READING_SELECTED_DUTIES")
        .put("sourceTaskCount", verified.handoff.directory().path("tasks").size())
        .put("scopeCount", verified.scopePlan.path("scopes").size());
    if (binding.has("selectedReviewGroupRef")) {
      scope.put("scopeCount", 1).set("selectedReviewGroupRef", binding.get("selectedReviewGroupRef"));
    }
    ArrayNode tasks = scope.putArray("taskRefs");
    for (JsonNode task : verified.handoff.directory().path("tasks")) tasks.add(text(task, "taskRef"));
    boolean issueGuided = verified.issueGuided();
    ObjectNode catalog = nativeReviewHeader("catalog", OntologyCatalogPublisher.CATALOG_TYPE, issueGuided)
        .put("recipeVersion", verified.recipeVersion());
    catalog.set("sourceBasis", OntologyPublicationSupport.metadataNode(verified.handoff.basis()));
    catalog.set("scope", scope); catalog.set("nativeReviewBinding", binding);
    catalog.set("derivedView", verified.derivedView());
    ObjectNode coverage = nativeReviewHeader("coverage", OntologyCatalogPublisher.COVERAGE_TYPE, issueGuided)
        .put("catalogSha256", hash(catalog));
    coverage.set("sourceBasis", catalog.path("sourceBasis").deepCopy()); coverage.set("scope", scope.deepCopy());
    boolean existingClaims = Set.of(OntologyRefinementMaterial.EXISTING_CLAIM_CONTRACT, OntologyRefinementMaterial.PROGRAM_MATERIAL_CONTRACT,
        OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT)
        .contains(binding.path("existingClaimReviewContract").asText());
    boolean precise=preciseCandidateBinding(binding);
    ObjectNode execution = coverage.putObject("execution").put("stage", precise ? "PRECISE_READ_AND_INDEPENDENT_READING"
        : existingClaims ? "READ_BLIND_CHECK_EXISTING_CLAIMS" : "READ_REVIEW_ADOPT_NATIVE");
    if(precise)execution.put("businessAdoptions",0).put("candidateScopeCount",verified.view.path("secondReadingCandidates").size());
    if (existingClaims) execution.put("businessAdoptions", 0).put("reviewedQuestionCount", binding.path("existingClaimReviews").size());
    boolean savedEvidence = issueGuided && !run.value().equals(binding.path("evidenceRunId").asText());
    for (String field : List.of("modelStarts", "newModelStarts", "startAttempts", "unknownStarts"))
      if (savedEvidence) execution.put(field, 0); else execution.set(field, verified.report.path(field).deepCopy());
    if (savedEvidence) {
      ObjectNode inherited = execution.putObject("inheritedReviewExecution").put("evidenceRunId", binding.path("evidenceRunId").asText());
      for (String field : List.of("modelStarts", "startAttempts", "unknownStarts")) inherited.set(field, verified.report.path(field).deepCopy());
    }
    execution.set("dispositions", verified.report.path("dispositions").deepCopy());
    execution.set("currentState", verified.executionState());
    execution.putObject("inheritedSourceState").put("executionComplete", verified.original.executionComplete())
        .put("contractComplete", verified.original.contractComplete())
        .put("requiredScopeComplete", verified.original.requiredScopeComplete())
        .put("semanticReviewState", verified.original.semanticReviewState());
    coverage.set("counts", nativeReviewCoverageCounts(verified.handoff.directory(), verified.view));
    if(precise) {
      int sets=0,records=0;
      for(JsonNode scopeRow:verified.view.path("secondReadingCandidates"))for(String side:List.of("reading","independentReading"))
        if(scopeRow.has(side)) {sets++;for(JsonNode category:scopeRow.path(side).path("candidate").path("ontology"))records+=category.size();}
      coverage.putObject("secondReadingCandidates").put("candidateSetCount",sets).put("recordCountAcrossSeparateSets",records).put("adoption","NOT_APPLIED");
      coverage.putObject("firstReadingRecords").put("count",verified.handoff.directory().path("records").size()).put("changed",false);
    } else if (OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT.equals(
        binding.path("existingClaimReviewContract").asText())) {
      coverage.putObject("modelRecords").put("count", verified.handoff.directory().path("records").size())
          .put("adoption", "NOT_APPLIED");
    } else if (issueGuided) {
      JsonNode projected = catalog.path("derivedView"); int context = 0;
      for (JsonNode member : projected.path("candidateMembership")) if (member.path("contextOnly").asBoolean()) context++;
      coverage.putObject("membership").put("recordPoolCount", projected.path("recordPool").size())
          .put("effectiveCount", projected.path("effectiveMembership").size())
          .put("candidateCount", projected.path("candidateMembership").size() - context).put("candidateContextCount", context);
    }
    ObjectNode admission = nativeReviewHeader("admission", OntologyCatalogPublisher.ADMISSION_TYPE, issueGuided)
        .put("admission", "WITHHELD").put("formallyAdmitted", false)
        .put("semanticReviewState", "CANDIDATE_WITH_PARTIAL_INDEPENDENT_REVIEW")
        .put("catalogSha256", hash(catalog)).put("coverageSha256", hash(coverage));
    ArrayNode log = N.arrayNode().add(nativeReviewHeader("log", OntologyCatalogPublisher.REFINEMENT_TYPE, issueGuided).put("recordKind", "HEADER"));
    ObjectNode logRow = nativeReviewHeader("log", OntologyCatalogPublisher.REFINEMENT_TYPE, issueGuided)
        .put("recordKind", "NATIVE_REVIEW_BINDING").put("publicationRunId", run.value());
    logRow.set("binding", binding.deepCopy()); log.add(logRow);
    ArrayNode map = N.arrayNode().add(nativeReviewHeader("source-map", OntologyCatalogPublisher.SOURCE_MAP_TYPE, issueGuided).put("recordKind", "HEADER"));
    ObjectNode mapRow = nativeReviewHeader("source-map", OntologyCatalogPublisher.SOURCE_MAP_TYPE, issueGuided)
        .put("recordKind", "NATIVE_REVIEW_SOURCES").put("originalAnswersRetained", true);
    mapRow.set("binding", binding.deepCopy()); mapRow.set("origins", verified.view.path("origins").deepCopy());
    mapRow.set("nativeAuthentication", verified.provenance());
    ArrayNode memberOrigins = mapRow.putArray("nativeMemberOrigins");
    for (JsonNode row : verified.handoff.directory().path("records")) {
      ObjectNode origin = memberOrigins.addObject();
      for (String field : List.of("recordRef", "category", "nativeRef", "nativeValueSha256", "originCheckpointRef"))
        origin.set(field, row.path(field).deepCopy());
      if (issueGuided) for (String field : List.of("originalAnchor", "recordValidationState", "issues"))
        if (row.has(field)) origin.set(field, row.path(field).deepCopy());
    }
    ArrayNode derivedOrigins=relationSetDerivedOrigins(verified.view);
    if(!derivedOrigins.isEmpty())mapRow.set("derivedRelationOrigins",derivedOrigins);
    ArrayNode physical = mapRow.putArray("physicalSources");
    for (JsonNode source : verified.handoff.sourcePacket().path("sourceUnits")) {
      ObjectNode item = physical.addObject();
      for (String field : List.of("sourceRef", "bodySha256", "physical")) item.set(field, source.path(field).deepCopy());
    }
    map.add(mapRow);
    for (JsonNode document : List.of(catalog, coverage, admission, log, map))
      OntologyCatalogPublisher.requireCurrentPublicSafety(document, "");
    return Map.of(OntologyCatalogPublisher.CATALOG_FILE, catalog, OntologyCatalogPublisher.COVERAGE_FILE, coverage,
        OntologyCatalogPublisher.ADMISSION_FILE, admission, OntologyCatalogPublisher.REFINEMENT_FILE, log,
        OntologyCatalogPublisher.SOURCE_MAP_FILE, map);
  }

  /** Derives permissions, never replacement values; only the opaque review owner calls this. */
  static ObjectNode nativeCorrectionGoals(ArrayNode originalGoals, ObjectNode reviewedView,
      String sourceKey, PrivateModelJobResultStore store) {
    return nativeCorrectionGoals(originalGoals, reviewedView, sourceKey, store, true);
  }

  private static ObjectNode nativeCorrectionGoals(ArrayNode originalGoals, ObjectNode reviewedView,
      String sourceKey, PrivateModelJobResultStore store, boolean currentQuota) {
    return nativeCorrectionGoals(originalGoals,reviewedView,sourceKey,store,currentQuota,null);
  }

  private static ObjectNode nativeCorrectionGoals(ArrayNode originalGoals, ObjectNode reviewedView,
      String sourceKey, PrivateModelJobResultStore store, boolean currentQuota, Set<String> onlyRecords) {
    ObjectNode result = N.objectNode(); ArrayNode goals = result.putArray("goals"), unresolved = result.putArray("unresolvedTargets");
    Map<String, ObjectNode> primary = nativeCorrectionGoalOwners(originalGoals);
    Set<String> seen = new HashSet<>();
    for(JsonNode group:originalGoals)for(JsonNode value:group.at("/sourceMap/nativeDeclaredCurrentRepairQuestions")) {
      ObjectNode question=asObject(value);String ref=text(question,"recordRef");
      if(onlyRecords!=null && !onlyRecords.contains(ref))continue;
      if(!seen.add(ref))throw invalid("NATIVE_DECLARED_REPAIR_OWNER_AMBIGUOUS");
      appendDeclaredCurrentRepairGoal(goals,unresolved,nativeRepairContext(asObject(group),reviewedView),question,sourceKey,store,currentQuota);
    }
    for (JsonNode member : nativeRepairMembers(originalGoals, reviewedView)) {
      String ref = text(member, "recordRef"), pointer = member.at("/claim/field").asText();
      if (onlyRecords != null && !onlyRecords.contains(ref)) continue;
      if (!seen.add(ref)) continue; // A mechanically rejected duplicate is one unresolved record, not a new target.
      ObjectNode group = primary.get(ref), selected = null;
      if (group != null) for (JsonNode record : group.at("/input/records"))
        if (ref.equals(record.path("recordRef").asText())) selected = asObject(record);
      if (group != null && "issue-guided-native-review".equals(group.at("/sourceMap/scopedReadingTask/protocolVersion").asText())) {
        appendIssueGuidedRepairGoal(goals, unresolved, nativeRepairContext(group, reviewedView), selected, member, sourceKey, store, currentQuota);
        continue;
      }
      String problem = null, field = pointer.startsWith("/") ? pointer.substring(1) : "";
      if (!"MEMBER_REQUIRES_FURTHER_READING".equals(member.path("reason").asText())) problem = "NATIVE_REVIEW_NOT_MECHANICALLY_VALID";
      else if (selected == null) problem = "NATIVE_CORRECTION_ORIGIN_MISSING";
      else if (!Set.of("name", "meaning", "identity", "businessUnit", "valueType").contains(field)
          || !selected.at("/value/definition").path(field).isTextual()) problem = "UNSUPPORTED_NATIVE_CORRECTION_FIELD";
      else if (!hash(selected.at("/value/definition")).equals(member.path("nativeValueSha256").asText())) problem = "NATIVE_CORRECTION_PREIMAGE_DRIFT";
      if (problem != null) { unresolved.addObject().put("recordRef", ref).put("reason", problem); continue; }
      ObjectNode origin = object(object(selected, "value"), "nativeRef"), definition = object(object(selected, "value"), "definition");
      String stable = OntologyRecordCorrectionLoop.scopedOriginalIdentity(sourceKey, text(origin, "taskRef"),
          text(origin, "category"), text(origin, "path"), definition);
      ObjectNode quota;
      try { quota = store.ontologyRefinementRecordAttemptSnapshot(stable, 3); }
      catch (IllegalArgumentException | IllegalStateException unavailable) {
        unresolved.addObject().put("recordRef", ref).put("reason", "NATIVE_CORRECTION_HISTORY_INVALID"); continue;
      }
      int round = currentQuota ? quota.path("usedAttempts").asInt() + 1 : 1;
      if (round > 3) {
        unresolved.addObject().put("recordRef", ref).put("reason", "CORRECTION_ALLOWANCE_EXHAUSTED").put("stableIdentity", stable); continue;
      }
      String scope = "native-record-correction:" + stable, task = "native-correction-pending:" + stable;
      ObjectNode goal = goals.addObject().put("scopeRef", scope).put("initialStage", "CORRECT")
          .put("stableIdentity", stable).put("nextRound", round);
      ObjectNode input = goal.putObject("input").put("schemaVersion", "scoped-atomic-correction-material-v3")
          .put("taskRef", task).put("scopeRef", scope);
      ObjectNode base = object(group, "input"); input.set("sourceBasis", base.path("sourceBasis").deepCopy());
      ArrayNode records = input.putArray("records"), locked = input.putArray("lockedRecordRefs");
      for (JsonNode row : base.path("records")) {
        ObjectNode record = records.addObject().put("recordRef", text(row, "recordRef")).put("category", text(row, "category"));
        record.set("value", row.at("/value/definition").deepCopy());
        if (!ref.equals(row.path("recordRef").asText())) locked.add(row.path("recordRef").asText());
      }
      String questionRef = "native-record-issue:" + hash(N.arrayNode().add(stable).add(pointer));
      ObjectNode question = input.putArray("questions").addObject().put("questionRef", questionRef)
          .put("problem", member.at("/claim/text").asText());
      question.putArray("targetRefs").add(ref); question.putArray("requestedFacets").add("RECORD_FIELD"); question.putArray("operationRefs");
      ObjectNode permission = input.putArray("allowedChanges").addObject().put("recordRef", ref);
      permission.putArray("fields").add(field); permission.putArray("statementKinds").add("RECORD_FIELD");
      input.putArray("acceptedRecords");
      ArrayNode sourceUnits=input.putArray("sourceUnits");
      for(JsonNode source:base.path("sourceUnits")) {
        ObjectNode selectedSource=sourceUnits.addObject();
        for(String fieldName:List.of("sourceRef","text"))selectedSource.set(fieldName,source.path(fieldName).deepCopy());
      }
      ArrayNode codeUnits=input.putArray("codeUnits");
      for(JsonNode unit:base.path("codeUnits")) {
        ObjectNode selectedUnit=codeUnits.addObject();
        for(String fieldName:List.of("unitRef","sourceRef","startLine","endLine"))selectedUnit.set(fieldName,unit.path(fieldName).deepCopy());
      }
      input.set("sourceMenu",base.path("sourceMenu").deepCopy());
      ObjectNode prior = input.putObject("priorProposal").put("schemaVersion", "native-confirmed-issue-reference")
          .put("recordRef", ref).put("fieldPath", pointer).put("beforeSha256", hash(definition.path(field)));
      for (String name : List.of("proposalTaskRef", "checkTaskRef", "proposalRawSha256", "checkRawSha256"))
        prior.set(name, member.path(name).deepCopy());
      prior.set("confirmedIssue", member.path("claim").deepCopy());
      input.putArray("errors").addObject().put("recordRef", ref).put("fieldPath", pointer)
          .put("message", member.at("/independentReview/reason").asText());
      ObjectNode map = object(group, "sourceMap").deepCopy(); goal.set("sourceMap", map);
      object(map, "scopedReadingTask").put("protocolVersion", "scoped-live-v2").put("stage", "CORRECT").put("taskKey", task).put("scopeRef", scope);
      ObjectNode target = map.putObject("nativeCorrectionOrigin").put("sourceKey", sourceKey).put("recordRef", ref)
          .put("nativeValueSha256", hash(definition)).put("fieldPath", pointer).put("beforeSha256", hash(definition.path(field)))
          .put("stableIdentity", stable);
      target.set("nativeRef", origin.deepCopy()); target.set("issue", prior.deepCopy());
      OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, map);
    }
    List<JsonNode> ordered = new ArrayList<>(); goals.forEach(ordered::add);
    ordered.sort(java.util.Comparator.comparingInt(goal -> goal.at("/sourceMap/nativeTypePolicy").isObject() ? 0 : 1));
    goals.removeAll(); ordered.forEach(goals::add);
    return result;
  }

  private static Map<String,ObjectNode> nativeCorrectionGoalOwners(ArrayNode groups) {
    Map<String,ObjectNode> owners=new LinkedHashMap<>();
    for(JsonNode row:groups) {
      ObjectNode group=asObject(row);
      for(JsonNode question:group.at("/input/questions"))for(JsonNode ref:question.path("targetRefs"))
        if(owners.putIfAbsent(ref.asText(),group)!=null)throw invalid("NATIVE_CORRECTION_TARGET_AMBIGUOUS");
      JsonNode targets=group.at("/sourceMap/currentValidationTargets");
      if(!targets.isArray() || targets.isEmpty())continue;
      Map<String,ObjectNode> records=index(array(object(group,"input"),"records"),"recordRef");
      for(JsonNode ref:targets) {
        JsonNode record=records.get(ref.asText());
        if(record==null || !currentMechanicalIssue(group,record))throw invalid("NATIVE_CURRENT_VALIDATION_OWNER_UNPROVEN");
        ObjectNode previous=owners.putIfAbsent(ref.asText(),group);
        if(previous!=null && previous!=group)throw invalid("NATIVE_CORRECTION_TARGET_AMBIGUOUS");
      }
    }
    return owners;
  }

  private static boolean currentMechanicalIssue(JsonNode group,JsonNode record) {
    for(String field:List.of("currentCitationDiagnostics","currentReferenceDiagnostics","currentSummaryDiagnostics")) {
      JsonNode proof=group.path("sourceMap").path(field).path(record.path("recordRef").asText());
      if(hash(record.at("/value/definition")).equals(proof.path("valueSha256").asText()))
        for(JsonNode issue:proof.path("issues"))for(JsonNode known:record.at("/value/knownIssues"))if(issue.equals(known))return true;
    }
    return false;
  }

  private static boolean dependencyRepairSelected(JsonNode group,String ref) {
    return "reviewed-structural-issue-closure".equals(group.at("/sourceMap/nativeRevisionClosure").asText())
        && containsText(group.at("/sourceMap/nativeDependencyRepairTargets"),ref);
  }

  private static boolean missingSummaryStagesIssue(JsonNode issue) {
    return "ONTOLOGY_VALUE_SUMMARY_COMPLETE_INVALID".equals(issue.path("code").asText())
        && "complete summaries retain their necessary actual stages".equals(issue.path("expected").asText())
        && "no stage references".equals(issue.path("actual").asText());
  }

  private static void bindCurrentSummaryDiagnostics(ArrayNode groups,ObjectNode scopes,Set<String> selected) {
    Map<String,String> owners=new LinkedHashMap<>();
    for(JsonNode scope:scopes.path("scopes"))for(String role:List.of("primaryRecordRefs","auxiliaryPrimaryRecordRefs"))
      for(JsonNode ref:scope.path(role))if(owners.putIfAbsent(ref.asText(),text(scope,"scopeRef"))!=null)throw invalid("NATIVE_DEPENDENCY_OWNER_AMBIGUOUS");
    for(JsonNode group:groups)for(JsonNode record:group.at("/input/records")) {
      String ref=text(record,"recordRef");if(!selected.contains(ref)||!"measures".equals(record.at("/value/nativeRef/category").asText()))continue;
      JsonNode value=record.at("/value/definition"),summary=value.path("valueSummary");
      ObjectNode map=asObject(group.path("sourceMap"));ObjectNode proof=map.with("currentSummaryDiagnostics").putObject(ref).put("valueSha256",hash(value));ArrayNode issues=proof.putArray("issues");
      if("COMPLETE".equals(summary.path("state").asText()) && summary.path("stageRefs").isArray() && summary.path("stageRefs").isEmpty())
        for(JsonNode issue:record.at("/value/knownIssues"))if(missingSummaryStagesIssue(issue))issues.add(issue.deepCopy());
      if(!issues.isEmpty() && group.path("scopeRef").asText().equals(owners.get(ref))) {
        ArrayNode targets=map.withArray("currentValidationTargets");if(!containsText(targets,ref))targets.add(ref);
      }
    }
  }

  /** Finite typed dependencies inside already selected material; never expands the reading scope. */
  public static List<String> nativeCorrectionPriorities(ArrayNode groups,List<String> selected) {
    Map<String,ObjectNode> records = new LinkedHashMap<>(); Map<String,String> addresses = new LinkedHashMap<>();
    for (JsonNode group : groups) for (JsonNode row : group.at("/input/records")) {
      String ref = text(row,"recordRef"); ObjectNode value = object(asObject(row),"value");
      ObjectNode previous = records.putIfAbsent(ref,value);
      if (previous != null && (!previous.path("definition").equals(value.path("definition")) || !previous.path("nativeRef").equals(value.path("nativeRef"))))
        throw invalid("NATIVE_CORRECTION_PRIORITY_RECORD_DRIFT");
      String key = hash(value.path("nativeRef")), prior = addresses.putIfAbsent(key,ref);
      if (prior != null && !prior.equals(ref)) throw invalid("NATIVE_CORRECTION_PRIORITY_ADDRESS_AMBIGUOUS");
    }
    Set<String> seen = new LinkedHashSet<>(); List<String> pending = new ArrayList<>(selected);
    for (int at = 0; at < pending.size(); at++) {
      String ref = pending.get(at); if (!seen.add(ref)) continue;
      ObjectNode value = records.get(ref); if (value == null) throw invalid("NATIVE_CORRECTION_PRIORITY_RECORD_MISSING");
      Set<String> dependencies = new LinkedHashSet<>(); collectNativeRepairDependencies(value.path("definition"),"",Set.of(),dependencies);
      for (String dependency : dependencies) if (addresses.containsKey(dependency) && !seen.contains(addresses.get(dependency))) pending.add(addresses.get(dependency));
    }
    List<String> result = new ArrayList<>(seen); java.util.Collections.reverse(result); return List.copyOf(result);
  }

  private static void verifyNativeCorrectionPriorities(ArrayNode groups,ObjectNode decisions,List<String> selected) {
    if (selected.isEmpty()) {
      if (decisions.has("priorityRecordRefs") || decisions.has("prioritySeeds")) throw invalid("NATIVE_CORRECTION_PRIORITIES_DRIFT");
    } else {
      ArrayNode exact = N.arrayNode(); nativeCorrectionPriorities(groups,selected).forEach(exact::add);
      ArrayNode seeds = N.arrayNode(); selected.forEach(seeds::add);
      if (!exact.equals(decisions.path("priorityRecordRefs")) || !seeds.equals(decisions.path("prioritySeeds"))) throw invalid("NATIVE_CORRECTION_PRIORITIES_DRIFT");
    }
  }

  private static int nativeCorrectionPriority(JsonNode goal,List<String> priorities,List<String> seeds,ObjectNode current) {
    if (priorities.isEmpty()) return goal.at("/sourceMap/nativeTypePolicy").isObject() ? 0 : 1;
    if (goal.at("/sourceMap/nativeTypePolicy").isObject()) {
      for (JsonNode member : goal.at("/sourceMap/nativeTypePolicy/memberCandidates")) {
        JsonNode value = current.path(member.path("memberRef").asText());
        if (priorities.contains(member.path("memberRef").asText())
            && (value.isMissingNode() || value.at(member.path("fieldPath").asText()).equals(member.path("oldTypeRef")))) return 0;
      }
      return 3;
    }
    String ref = goal.at("/sourceMap/nativeCorrectionOrigin/recordRef").asText();
    return seeds.contains(ref) ? 1 : priorities.contains(ref) ? 2 : 4;
  }

  private static void orderNativeCorrectionGoals(ArrayNode goals,List<String> priorities) {
    orderNativeCorrectionGoals(goals,priorities,priorities);
  }

  private static void orderNativeCorrectionGoals(ArrayNode goals,List<String> priorities,List<String> seeds) {
    orderNativeCorrectionGoals(goals,priorities,seeds,N.objectNode());
  }

  private static void orderNativeCorrectionGoals(ArrayNode goals,List<String> priorities,List<String> seeds,ObjectNode current) {
    List<JsonNode> ordered = new ArrayList<>(); goals.forEach(ordered::add);
    ordered.sort(java.util.Comparator.comparingInt((JsonNode goal) -> nativeCorrectionPriority(goal,priorities,seeds,current))
        .thenComparingInt(goal -> {
          int rank = nativeCorrectionPriority(goal,priorities,seeds,current);
          String ref = goal.at("/sourceMap/nativeCorrectionOrigin/recordRef").asText();
          return rank == 1 && !seeds.isEmpty() ? seeds.indexOf(ref) : rank == 2 ? priorities.indexOf(ref) : 0;
        }));
    goals.removeAll(); ordered.forEach(goals::add);
  }

  /** Collects diagnoses without changing the independent verdict that produced each one. */
  private static ArrayNode nativeRepairMembers(ArrayNode groups, ObjectNode view) {
    Map<String,ObjectNode> result = index(confirmedNativeRepairMembers(view), "recordRef");
    Map<String,ObjectNode> reviewed = new LinkedHashMap<>();
    Set<String> duplicateMembers = new HashSet<>();
    for (JsonNode member : view.at("/nativeReviews/members"))
      if (reviewed.put(text(member, "recordRef"), asObject(member)) != null) duplicateMembers.add(text(member,"recordRef"));
    duplicateMembers.forEach(result::remove);
    for (JsonNode group : groups) {
      if (!"issue-guided-native-review".equals(group.at("/sourceMap/scopedReadingTask/protocolVersion").asText())) continue;
      Set<String> primary = new HashSet<>(); for (JsonNode question : group.at("/input/questions")) for (JsonNode ref : question.path("targetRefs")) primary.add(ref.asText());
      for (JsonNode record : group.at("/input/records")) {
        String ref = text(record, "recordRef"); ObjectNode member = reviewed.get(ref);
        boolean mechanical=currentMechanicalIssue(group,record);
        if (!primary.contains(ref) && !mechanical || duplicateMembers.contains(ref) || member == null || !member.path("proposalRawSha256").asText().matches("[0-9a-f]{64}")
            || !member.path("checkRawSha256").asText().matches("[0-9a-f]{64}")) continue;
        boolean dependency=dependencyRepairSelected(group,ref);
        if(dependency && mechanical) {
          member=member.deepCopy().put("nativeValueSha256",hash(record.at("/value/definition")));
          if(result.containsKey(ref))result.get(ref).put("nativeValueSha256",hash(record.at("/value/definition")));
        }
        for (JsonNode issue : record.at("/value/knownIssues")) {
          if(dependency && missingSummaryStagesIssue(issue)) {
            JsonNode receipt=group.at("/sourceMap/currentSummaryDiagnostics").path(ref);boolean witnessed=false;
            for(JsonNode actual:receipt.path("issues"))witnessed|=actual.equals(issue);
            if(witnessed && hash(record.at("/value/definition")).equals(receipt.path("valueSha256").asText())) {
              ObjectNode target=result.get(ref);if(target==null){target=member.deepCopy().put("reason","KNOWN_MECHANICAL_SOURCE_ISSUE");target.putArray("repairDiagnostics");result.put(ref,target);}
              target.withArray("repairDiagnostics").addObject().put("fieldPath","/valueSummary/state").put("problemCode","SUMMARY_COMPLETENESS")
                  .put("author","PROGRAM_SUMMARY_VALIDATION").put("text","The existing summary claims COMPLETE but retains no actual stage references. Review only summary completeness and its limitations; do not fabricate stages or alter the quantity.");
            }
            continue;
          }
          if("ONTOLOGY_RECORD_REFERENCE_INVALID".equals(issue.path("code").asText())) {
            JsonNode proof=group.at("/sourceMap/currentReferenceDiagnostics").path(ref);boolean witnessed=false;
            for(JsonNode verified:proof.path("issues"))if(verified.equals(issue))witnessed=true;
            if(witnessed && hash(record.at("/value/definition")).equals(proof.path("valueSha256").asText())) {
              String root=record.at("/value/nativeRef/path").asText(),pointer=issue.path("fieldPath").asText();
              if(!pointer.startsWith(root+"/") || record.at("/value/definition").at(pointer.substring(root.length())).isMissingNode())throw invalid("NATIVE_CURRENT_REFERENCE_DIAGNOSIS_DRIFT");
              ObjectNode target=result.get(ref);
              if(target==null){target=member.deepCopy().put("reason","KNOWN_MECHANICAL_SOURCE_ISSUE");target.putArray("repairDiagnostics");result.put(ref,target);}
              target.withArray("repairDiagnostics").addObject().put("fieldPath",pointer.substring(root.length())).put("problemCode","REFERENCE")
                  .put("author","PROGRAM_REFERENCE_VALIDATION").put("text","This exact typed reference has no record in the authenticated captured answer. Resolve only this declared slot from evidence; do not infer that the business object cannot exist.");
            }
            continue;
          }
          if (!"ONTOLOGY_QUOTE_MISMATCH".equals(issue.path("code").asText()) || !"ERROR".equals(issue.path("severity").asText("ERROR"))) continue;
          String root = record.at("/value/nativeRef/path").asText(), pointer = issue.path("fieldPath").asText();
          if (pointer.startsWith(root + "/")) pointer = pointer.substring(root.length());
          var matcher = java.util.regex.Pattern.compile("^(.*?/evidence/[0-9]+)(?:/.*)?$").matcher(pointer);
          if (!matcher.matches() || !record.at("/value/definition").at(matcher.group(1)).isObject()) continue;
          ObjectNode target = result.get(ref);
          if (target == null) {
            target = member.deepCopy().put("reason", "KNOWN_MECHANICAL_SOURCE_ISSUE"); target.putArray("repairDiagnostics"); result.put(ref, target);
          }
          boolean present = false;
          for (JsonNode prior : target.path("repairDiagnostics")) if (matcher.group(1).equals(prior.path("fieldPath").asText())) present = true;
          if (!present) target.withArray("repairDiagnostics").addObject().put("fieldPath", matcher.group(1))
              .put("problemCode", "REFERENCE").put("author", "PROGRAM_SOURCE_VALIDATION").put("issueRef", issue.path("issueRef").asText())
              .put("text", "The recorded first-reading citation does not match its declared continuous source. Select an authorized continuous replacement for this exact citation slot.");
        }
        if(OntologyRefinementMaterial.supportsCurrentRecordValidationStrategy(group.at("/sourceMap/nativeCurrentValidation").asText()))continue;
        for (JsonNode question : group.at("/sourceMap/nativeIssueFocus/issues")) {
          if (!ref.equals(question.path("recordRef").asText()) || !question.path("fieldPath").isTextual()
              || question.path("fieldPath").asText().isBlank()) continue;
          JsonNode anchor=group.at("/sourceMap/nativeRecordAnchors").path(ref);
          if (!question.path("nativeValueSha256").equals(anchor.path("originalPreimageSha256"))
              || !question.path("originalRawSha256").equals(anchor.path("originalRawSha256"))
              || record.at("/value/definition").at(question.path("fieldPath").asText()).isMissingNode())
            throw invalid("NATIVE_REVIEW_QUESTION_ORIGIN_DRIFT");
          ObjectNode target=result.get(ref);
          if (target==null) {
            target=member.deepCopy().put("reason","DECLARED_REVIEW_QUESTION"); target.putArray("repairDiagnostics"); result.put(ref,target);
          }
          target.withArray("repairDiagnostics").addObject().put("fieldPath",question.path("fieldPath").asText())
              .put("problemCode","OTHER").put("author","SOURCE_REVIEW_QUESTION")
              .put("text","Unconfirmed review question; independently read the source before proposing any change: "+question.path("problem").asText());
        }
      }
    }
    for(JsonNode whole:view.at("/nativeReviews/currentRecordReviews")) {
      String ref=whole.path("recordRef").asText();if(whole!=latestNativeMemberWholeReview(view,ref))continue;ObjectNode selected=null;
      for(JsonNode group:groups)for(JsonNode record:group.at("/input/records"))if(ref.equals(record.path("recordRef").asText()))selected=asObject(record);
      if(selected==null || !hash(selected.at("/value/definition")).equals(whole.path("valueSha256").asText()))continue;
      result.remove(ref);
      if(whole.path("diagnostics").isEmpty())continue;
      if(!nativeMemberReviewBatch(view,ref,whole.path("valueSha256").asText()).equals(nativeWholeMemberBatch(whole)))throw invalid("NATIVE_CURRENT_MEMBER_WHOLE_PRIOR_DRIFT");
      ObjectNode target=asObject(whole).deepCopy().put("reason","AUTHENTICATED_CURRENT_WHOLE_DIAGNOSTIC");ArrayNode diagnoses=target.putArray("repairDiagnostics");
      for(JsonNode issue:whole.path("diagnostics")) {
        String path=issue.path("fieldPath").asText();if(!path.startsWith("/") || selected.at("/value/definition").at(path).isMissingNode())throw invalid("NATIVE_CURRENT_MEMBER_WHOLE_LOCATION_INVALID");
        ObjectNode diagnosis=asObject(issue).deepCopy();diagnosis.put("text",issue.path("problem").asText()).put("author",issue.path("author").asText("INDEPENDENT_CURRENT_CHECK"));diagnoses.add(diagnosis);
      }
      result.put(ref,target);
    }
    ArrayNode all = N.arrayNode(); result.values().forEach(all::add); return all;
  }

  private static ArrayNode confirmedNativeRepairMembers(ObjectNode view) {
    Map<String, ObjectNode> selected = new LinkedHashMap<>();
    for (JsonNode member : view.at("/nativeReviews/members"))
      if ("ISSUE".equals(member.at("/claim/disposition").asText())
          && "ACCEPT".equals(member.at("/independentReview/decision").asText())) {
        JsonNode current=view.at("/nativeCorrections/currentDefinitions").path(member.path("recordRef").asText());
        if(usesStructuralRevisionClosure(view) && current.isObject()
            && nativePathWasAdopted(text(member,"recordRef"),member.at("/claim/field").asText(),view,current))continue;
        ObjectNode row = asObject(member).deepCopy();
        row.putArray("repairDiagnostics").addObject().set("fieldPath", member.at("/claim/field").deepCopy());
        ((ObjectNode) row.at("/repairDiagnostics/0")).set("text", member.at("/claim/text").deepCopy());
        ((ObjectNode) row.at("/repairDiagnostics/0")).set("problemCode", member.at("/claim/problemCode").deepCopy());
        selected.putIfAbsent(text(member, "recordRef"), row);
      }
    for (JsonNode diagnosis : view.at("/nativeReviews/detectedIssues")) {
      String ref = text(diagnosis, "recordRef");
      ObjectNode row = selected.get(ref);
      if (row == null) {
        row = asObject(diagnosis).deepCopy().put("reason", "INDEPENDENT_CHECK_DIAGNOSTIC");
        row.putArray("repairDiagnostics"); selected.put(ref, row);
      } else if (!row.path("nativeValueSha256").equals(diagnosis.path("nativeValueSha256")))
        throw invalid("NATIVE_CHECK_DIAGNOSIS_PREIMAGE_DRIFT");
      row.withArray("repairDiagnostics").add(diagnosis.path("issue").deepCopy());
      row.withArray("diagnosticReceipts").add(diagnosis.deepCopy());
    }
    ArrayNode result = N.arrayNode(); selected.values().forEach(result::add); return result;
  }

  /** Exact captured namespace closure, independent of the smaller model context menu. */
  /** Same preparation is replayed by Runtime and independent Reader; all source authority comes from the handoff. */
  public static ArrayNode prepareNativeMemberReviewGoals(ArrayNode original,OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      ObjectNode currentView,String contract) {
    if(contract==null)return original;
    if(!"current-record-with-separate-diagnostics".equals(contract))throw invalid("NATIVE_MEMBER_CONTRACT_UNKNOWN");
    ArrayNode goals=original.deepCopy();Set<String> targets=new LinkedHashSet<>();
    for(JsonNode row:goals) {
      ObjectNode goal=asObject(row),map=object(goal,"sourceMap");
      if(!Set.of("READ","BLOCKED").contains(goal.path("initialStage").asText()) || map.has("savedNativeProposal")
          || !"issue-guided-native-review".equals(map.at("/scopedReadingTask/protocolVersion").asText())
          || !OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION.equals(map.path("nativeReadingRepresentation").asText()))throw invalid("NATIVE_MEMBER_CONTRACT_REQUIRES_NEW_REVIEW");
      map.put("nativeMemberReviewContract",contract);
      Set<String> goalTargets=new LinkedHashSet<>();for(JsonNode question:goal.at("/input/questions"))for(JsonNode ref:question.path("targetRefs")){targets.add(ref.asText());goalTargets.add(ref.asText());}
      map.remove("nativeMemberWholePriorBatch");
      for(JsonNode record:goal.at("/input/records"))if(goalTargets.contains(record.path("recordRef").asText())) {
        String ref=record.path("recordRef").asText();boolean inherited=false;
        for(JsonNode member:currentView.at("/nativeReviews/members"))if(ref.equals(member.path("recordRef").asText()))inherited=true;
        if(inherited)map.with("nativeMemberWholePriorBatch").set(ref,nativeMemberReviewBatch(currentView,ref,hash(record.at("/value/definition"))));
      }
      for(JsonNode allowed:goal.at("/input/allowedChanges"))asObject(allowed).putArray("statementKinds").add("MEMBER_REVIEW");
    }
    appendCurrentReferenceIssues(goals,handoff.directory(),handoff.provenance(),currentView,List.copyOf(targets));
    appendCurrentCitationIssues(goals,handoff.sourcePacket(),currentView,List.copyOf(targets));
    for(JsonNode goal:goals)for(JsonNode record:goal.at("/input/records"))if(targets.contains(record.path("recordRef").asText())) {
      ObjectNode receipt=asObject(goal.at("/sourceMap/currentReferenceDiagnostics").path(record.path("recordRef").asText()));
      receipt.put("namespaceReadable",handoff.provenance().path("taskAuthentication").path(record.at("/value/nativeRef/taskRef").asText()).path("readable").asBoolean());
    }
    return goals;
  }

  private static void appendCurrentReferenceIssues(ArrayNode groups,ObjectNode directory,ObjectNode provenance,ObjectNode view,List<String> selected) {
    Set<String> addresses=new HashSet<>(),targets=new HashSet<>(selected);
    for(JsonNode record:directory.path("records"))if(record.path("nativeRef").isObject())addresses.add(hash(record.path("nativeRef")));
    for(JsonNode type:view.at("/nativeCorrections/typeDefinitions"))if("ADOPTED".equals(type.at("/receipt/disposition").asText())
        && "ACCEPT".equals(type.at("/receipt/independentReview/decision").asText()) && type.path("definitionRef").isObject())addresses.add(hash(type.path("definitionRef")));
    for(JsonNode group:groups)for(JsonNode row:group.at("/input/records"))if(targets.contains(row.path("recordRef").asText())) {
      ObjectNode value=object(asObject(row),"value");String ref=text(row,"recordRef");ArrayNode found=N.arrayNode();
      collectCurrentReferenceIssues(value.path("definition"),"",addresses,provenance,found);
      ObjectNode receipt=object(asObject(group),"sourceMap").with("currentReferenceDiagnostics").putObject(ref)
          .put("valueSha256",hash(value.path("definition")));ArrayNode actual=receipt.putArray("issues");
      ArrayNode known=array(value,"knownIssues");Set<String> existing=new HashSet<>();for(JsonNode issue:known)existing.add(issue.path("issueRef").asText());
      for(JsonNode missing:found) {
        ObjectNode issue=N.objectNode().put("code","ONTOLOGY_RECORD_REFERENCE_INVALID").put("layer","CONTRACT").put("severity","ERROR")
            .put("fieldPath",value.at("/nativeRef/path").asText()+missing.path("pointer").asText())
            .put("expected","an exact record in the authenticated first-reading namespace");
        issue.set("actual",missing.path("reference").deepCopy());issue.put("issueRef","current-reference-issue:"+hash(N.arrayNode().add(ref).add(hash(value.path("definition"))).add(missing)));
        actual.add(issue);if(existing.add(text(issue,"issueRef")))known.add(issue.deepCopy());
      }
    }
  }
  private static void collectCurrentReferenceIssues(JsonNode value,String pointer,Set<String> addresses,ObjectNode provenance,ArrayNode missing) {
    if(value.isObject()) {
      Set<String> fields=new HashSet<>();value.fieldNames().forEachRemaining(fields::add);
      if(fields.equals(Set.of("taskRef","category","path")) && value.path("taskRef").isTextual() && value.path("category").isTextual()
          && value.path("path").isTextual()) {
        if(!addresses.contains(hash(value)) && provenance.path("taskAuthentication").path(value.path("taskRef").asText()).path("readable").asBoolean())
          missing.addObject().put("pointer",pointer).set("reference",value.deepCopy());
        return;
      }
      var entries=value.fields();while(entries.hasNext()){var entry=entries.next();collectCurrentReferenceIssues(entry.getValue(),pointer+"/"+entry.getKey().replace("~","~0").replace("/","~1"),addresses,provenance,missing);}
    } else if(value.isArray())for(int i=0;i<value.size();i++)collectCurrentReferenceIssues(value.get(i),pointer+"/"+i,addresses,provenance,missing);
  }

  /** Reuses first-reading physical citation rules on the exact task-owned current source packet. */
  private static void appendCurrentCitationIssues(ArrayNode groups,ObjectNode packet,ObjectNode view,List<String> selected) {
    Set<String> targets=new HashSet<>(selected);
    Map<String,ObjectNode> units=index(array(packet,"codeUnits"),"unitRef"),bodies=index(array(packet,"sourceUnits"),"sourceRef");
    for(JsonNode group:groups)for(JsonNode row:group.at("/input/records")) {
      String ref=row.path("recordRef").asText();if(!targets.contains(ref))continue;
      ObjectNode value=object(asObject(row),"value"),definition=object(value,"definition"),map=object(asObject(group),"sourceMap");
      String task=value.at("/nativeRef/taskRef").asText(),root=value.at("/nativeRef/path").asText();
      Set<String> owned=new HashSet<>();for(JsonNode unit:packet.path("taskCodeUnits").path(task))owned.add(unit.asText());
      ObjectNode ownedPacket=N.objectNode();ownedPacket.set("sourceUnits",packet.path("sourceUnits"));
      ArrayNode ownedUnits=ownedPacket.putArray("codeUnits");for(String ownedRef:owned)if(units.containsKey(ownedRef))ownedUnits.add(units.get(ownedRef));
      Map<String,JsonNode> citations=new LinkedHashMap<>();collectCurrentCitationSlots(definition,"",citations);
      ArrayNode known=array(value,"knownIssues"),next=N.arrayNode(),issues=N.arrayNode();
      for(JsonNode issue:known)if(!"ONTOLOGY_QUOTE_MISMATCH".equals(issue.path("code").asText()))next.add(issue);
      for(var citation:citations.entrySet()) {
        String slot=citation.getKey(),source=citation.getValue().path("sourceRef").asText();
        String unitRef=map.path("nativeSourceAliases").path(task).path(source).asText(source);
        ObjectNode unit=units.get(unitRef);
        if(unit==null)for(ObjectNode candidate:units.values())if(owned.contains(text(candidate,"unitRef")) && source.equals(candidate.path("sourceRef").asText())) {
          unit=candidate;unitRef=text(candidate,"unitRef");break;
        }
        boolean matched=false;
        if(unit!=null && owned.contains(unitRef)) {
          ObjectNode body=bodies.get(unit.path("sourceRef").asText());
          if(body!=null && body.path("text").isTextual()) {
            ObjectNode sources=N.objectNode(),projection=N.objectNode(),wrapper=N.objectNode();String bodyRef=text(body,"sourceRef"),text=text(body,"text");
            sources.putArray("bodies").addObject().put("bodyRef",bodyRef).put("text",text);
            sources.putArray("sourceUnits").addObject().put("unitRef",source).put("bodyRef",bodyRef);
            int first=sourceLineOffset(text,unit.path("startLine").asInt()),last=sourceLineOffset(text,unit.path("endLine").asInt()+1);
            projection.putArray("projectionSegments").addObject().put("bodyRef",bodyRef).put("path",bodyRef)
                .put("projectedStartOffsetUtf16",first).put("sourceStartOffsetUtf16",first).put("lengthUtf16",last-first);
            wrapper.putArray("evidence").add(citation.getValue());
            matched=org.sourceanalysis.app.analysis.interpretation.ontology.OntologyResultValidator.matchesFrozenUseEvidenceTree(sources,projection,wrapper)
                || replacedNativeCitationMatches(ref,slot,definition,view,ownedPacket);
          }
        }
        if(matched)continue;
        ObjectNode issue=null;
        for(JsonNode prior:known)if("ONTOLOGY_QUOTE_MISMATCH".equals(prior.path("code").asText())
            && (root+slot).equals(prior.path("fieldPath").asText())) {issue=asObject(prior).deepCopy();break;}
        if(issue==null)issue=N.objectNode().put("code","ONTOLOGY_QUOTE_MISMATCH").put("layer","CONTRACT").put("severity","ERROR")
            .put("fieldPath",root+slot).put("issueRef","current-citation-issue:"+hash(N.arrayNode().add(ref).add(hash(definition)).add(slot)))
            .put("expected","one continuous citation in this task's authenticated retained source");
        next.add(issue);issues.add(issue.deepCopy());
      }
      value.set("knownIssues",next);
      ObjectNode receipt=map.with("currentCitationDiagnostics").putObject(ref).put("valueSha256",hash(definition));receipt.set("issues",issues);
    }
  }

  private static int sourceLineOffset(String text,int line) {
    if(line<1)throw invalid("NATIVE_CURRENT_SOURCE_LINE_INVALID");
    int offset=0;for(int current=1;current<line;current++){int end=text.indexOf('\n',offset);if(end<0)return text.length();offset=end+1;}return offset;
  }

  private static void collectCurrentCitationSlots(JsonNode value,String path,Map<String,JsonNode> result) {
    if(value.isObject())value.fields().forEachRemaining(entry->{
      String child=path+"/"+entry.getKey().replace("~","~0").replace("/","~1");
      if(Set.of("evidence","sourceEvidence").contains(entry.getKey()) && entry.getValue().isArray()) {
        for(int i=0;i<entry.getValue().size();i++)result.put(child+"/"+i,entry.getValue().get(i));
      } else collectCurrentCitationSlots(entry.getValue(),child,result);
    });else if(value.isArray())for(int i=0;i<value.size();i++)collectCurrentCitationSlots(value.get(i),path+"/"+i,result);
  }

  private static ArrayNode prepareCurrentReviewGoals(ArrayNode groups,ObjectNode view,List<String> selected,boolean readCheckOnly) {
    return prepareCurrentReviewGoals(groups,view,selected,readCheckOnly,Set.of());
  }
  private static ArrayNode prepareCurrentReviewGoals(ArrayNode groups,ObjectNode view,List<String> selected,boolean readCheckOnly,Set<String> newMembers) {
    Set<String> requested=new LinkedHashSet<>(selected),seen=new LinkedHashSet<>();
    if(requested.isEmpty() || requested.size()!=selected.size())throw invalid("NATIVE_CURRENT_REVIEW_SELECTION_INVALID");
    Map<String,ObjectNode> old=new LinkedHashMap<>();
    for(JsonNode member:view.at("/nativeReviews/members")) {
      String ref=text(member,"recordRef");
      if(requested.contains(ref) && old.putIfAbsent(ref,asObject(member))!=null)throw invalid("NATIVE_CURRENT_REVIEW_PRIOR_DUPLICATE");
    }
    for(JsonNode row:groups) {
      ObjectNode goal=nativeRepairContext(asObject(row),view,true),input=object(goal,"input"),map=object(goal,"sourceMap");
      map.remove("savedNativeProposal");
      ArrayNode questions=array(input,"questions"),permissions=array(input,"allowedChanges"),kept=N.arrayNode();
      Set<String> groupTargets=new LinkedHashSet<>();
      for(JsonNode q:questions) {
        Set<String> targets=new LinkedHashSet<>();for(JsonNode ref:q.path("targetRefs"))targets.add(ref.asText());
        if(targets.stream().noneMatch(requested::contains))continue;
        if(targets.size()!=1 || !requested.containsAll(targets))throw invalid("NATIVE_CURRENT_REVIEW_QUESTION_NOT_ATOMIC");
        String target=targets.iterator().next();if(!seen.add(target))throw invalid("NATIVE_CURRENT_REVIEW_DUPLICATE");
        ObjectNode question=asObject(q).deepCopy();question.putArray("requestedFacets").add("MEMBER_REVIEW");
        question.put("problem","独立核对本记录完整的当前definition：含义、对象及关系归属、来源、条件、量口径和全部类型化引用。knownIssues是首轮原值的历史诊断，须与当前值和原文逐项核清，不能凭旧隔离标签重复判错。列出实际剩余问题及准确字段；未知不能推成无关系或错误。只核当前记录，不提出未授权兄弟修改。");
        kept.add(question);groupTargets.add(target);
      }
      input.set("questions",kept);ArrayNode limited=N.arrayNode();
      for(JsonNode permission:permissions)if(groupTargets.contains(permission.path("recordRef").asText())) {
        ObjectNode entry=asObject(permission).deepCopy();entry.putArray("fields");entry.putArray("statementKinds").add("MEMBER_REVIEW");limited.add(entry);
      }
      if(limited.size()!=groupTargets.size())throw invalid("NATIVE_CURRENT_REVIEW_PERMISSION_MISSING");input.set("allowedChanges",limited);
      ObjectNode witnesses=map.putObject("nativeCurrentReview");Map<String,ObjectNode> records=index(array(input,"records"),"recordRef");
      for(String target:groupTargets) {
        ObjectNode prior=old.get(target),record=records.get(target);
        if(record==null || prior==null && !newMembers.contains(target))throw invalid("NATIVE_CURRENT_REVIEW_PRIOR_MISSING");
        if(prior!=null && newMembers.contains(target))throw invalid("NATIVE_MEMBER_EXTENSION_ALREADY_REVIEWED");
        if(prior!=null)witnesses.putObject(target).put("previousReviewSha256",hash(prior)).put("valueSha256",hash(record.at("/value/definition")));
      }
      if(groupTargets.isEmpty())goal.put("initialStage","BLOCKED").put("blockReason","CURRENT_NATIVE_REVIEW_NOT_SELECTED");
      else {goal.put("initialStage","READ");goal.remove("blockReason");}
      if(readCheckOnly)map.put("nativeUnreviewedScopeReadCheckOnly",true);else map.remove("nativeUnreviewedScopeReadCheckOnly");
    }
    if(!seen.equals(requested))throw invalid("NATIVE_CURRENT_REVIEW_TARGET_MISSING");
    return groups;
  }

  /** Retires only one authenticated previous review; never deletes history or touches siblings. */
  private static int verifyCurrentNativeReviewPreimage(ObjectNode layer,String target,ObjectNode witness,String valueSha) {
    requireFields(witness,Set.of("previousReviewSha256","valueSha256"));
    ArrayNode members=array(layer,"members");int found=-1;
    for(int i=0;i<members.size();i++)if(target.equals(members.get(i).path("recordRef").asText())) {
      if(found>=0)throw invalid("NATIVE_CURRENT_REVIEW_PRIOR_DUPLICATE");found=i;
    }
    if(found<0 || !hash(members.get(found)).equals(text(witness,"previousReviewSha256"))
        || !valueSha.equals(text(witness,"valueSha256")))throw invalid("NATIVE_CURRENT_REVIEW_PREIMAGE_DRIFT");
    return found;
  }
  private static void retireCurrentNativeReview(ObjectNode layer,String target,ObjectNode witness,String valueSha) {
    int found=verifyCurrentNativeReviewPreimage(layer,target,witness,valueSha);
    ObjectNode history=layer.withArray("reviewHistory").addObject().put("recordRef",target).put("valueSha256",valueSha);
    history.set("member",array(layer,"members").remove(found));ArrayNode oldIssues=history.putArray("detectedIssues");
    if(layer.has("detectedIssues")) {
      ArrayNode active=array(layer,"detectedIssues"),remaining=N.arrayNode();
      for(JsonNode issue:active)if(target.equals(issue.path("recordRef").asText()))oldIssues.add(issue);else remaining.add(issue);
      layer.set("detectedIssues",remaining);
    }
  }

  private static ArrayNode prepareUnreviewedCurrentGoals(ArrayNode inherited,ArrayNode full,ObjectNode view,boolean readCheckOnly) {
    Set<String> covered=new LinkedHashSet<>(),all=new LinkedHashSet<>();
    for(JsonNode goal:inherited)if(!covered.add(text(goal,"scopeRef")))throw invalid("NATIVE_CURRENT_SCOPE_DUPLICATE");
    for(JsonNode goal:full)if(!all.add(text(goal,"scopeRef")))throw invalid("NATIVE_CURRENT_SCOPE_DUPLICATE");
    if(!all.containsAll(covered))throw invalid("NATIVE_CURRENT_SCOPE_NOT_SUPERSET");
    for(JsonNode value:full) {
      ObjectNode goal=nativeRepairContext(asObject(value),view,true);
      if(covered.contains(text(value,"scopeRef")))
        goal.put("initialStage","BLOCKED").put("blockReason","CURRENT_NATIVE_REVIEW_ALREADY_RECORDED");
      if(readCheckOnly)goal.with("sourceMap").put("nativeUnreviewedScopeReadCheckOnly",true);
    }
    return full;
  }

  /** Only a forward-authenticated view supplies current values; original anchors remain unchanged. */
  private static ObjectNode nativeRepairContext(ObjectNode original, ObjectNode view) {
    return nativeRepairContext(original,view,false);
  }
  private static ObjectNode nativeRepairContext(ObjectNode original,ObjectNode view,boolean operationOwned) {
    if (!view.path("nativeCorrections").isObject()) return original;
    ObjectNode group = operationOwned?original:original.deepCopy(); ArrayNode records = array(object(group, "input"), "records");
    boolean withOrigins=group.path("sourceMap").isObject() && frozenEndpointContextsSelected(object(group,"sourceMap"));
    Map<String,ObjectNode> registeredRecords=withOrigins?index(records,"recordRef"):Map.of();
    Set<String> acceptedTypeOrder=new LinkedHashSet<>();
    Set<String> registered = new LinkedHashSet<>();
    for (JsonNode row : records) {
      String ref = text(row, "recordRef"); registered.add(ref);
      JsonNode current = view.at("/nativeCorrections/currentDefinitions").path(ref);
      if (current.isObject()) ((ObjectNode) row.path("value")).set("definition", current.deepCopy());
    }
    for (JsonNode type : view.at("/nativeCorrections/typeDefinitions")) {
      if (!registered.contains(type.path("originRecordRef").asText())
          || !"ADOPTED".equals(type.at("/receipt/disposition").asText())
          || !"ACCEPT".equals(type.at("/receipt/independentReview/decision").asText())) continue;
      String typeRef=text(type,"recordRef");ObjectNode row=withOrigins?registeredRecords.get(typeRef):null;
      if(row!=null && (!row.at("/value/nativeRef").equals(type.path("definitionRef"))
          || !row.at("/value/definition").equals(type.path("definition"))))throw invalid("NATIVE_ACCEPTED_TYPE_CONTEXT_DRIFT");
      if(row==null) {
        row=records.addObject().put("recordRef",typeRef).put("category","objects");
        ObjectNode value=row.putObject("value");value.set("nativeRef",type.path("definitionRef").deepCopy());
        value.set("definition",type.path("definition").deepCopy());value.putArray("knownIssues");
        if(withOrigins)registeredRecords.put(typeRef,row);
      }
      if(withOrigins) {
        ObjectNode map=object(group,"sourceMap"),origin=registeredRecords.get(text(type,"originRecordRef"));
        JsonNode address=origin.at("/value/nativeRef");String task=address.path("taskRef").asText();
        if(!"entities".equals(address.path("category").asText())
            || !group.at("/input/taskContexts").path(task).isObject()
            || !containsText(map.at("/scopedReadingTask/scopeTaskRefs"),task))throw invalid("NATIVE_REPAIR_USE_CONTEXT_UNAVAILABLE");
        putNativeRecordContext(map,typeRef,N.objectNode().put("qualification","ACCEPTED_DERIVED_TYPE")
            .put("useTaskRef",task).put("originRecordRef",text(type,"originRecordRef")).put("valueSha256",hash(type.path("definition"))));
        acceptedTypeOrder.add(typeRef);
      }
    }
    if(withOrigins&&!acceptedTypeOrder.isEmpty()) {
      ArrayNode ordered=N.arrayNode();
      for(JsonNode row:records)if(!acceptedTypeOrder.contains(row.path("recordRef").asText()))ordered.add(row);
      for(String typeRef:acceptedTypeOrder)ordered.add(registeredRecords.get(typeRef));
      object(group,"input").set("records",ordered);
    }
    return group;
  }

  private static void verifyDeclaredCurrentRepairGroup(ObjectNode group,ObjectNode directory,ObjectNode packet,ObjectNode provenance,
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff) {
    if(!"issue-guided-native-review".equals(group.at("/sourceMap/scopedReadingTask/protocolVersion").asText()))throw invalid("NATIVE_DECLARED_REPAIR_GROUP_INVALID");
    Map<String,ObjectNode> originals=index(array(directory,"records"),"recordRef"),tasks=index(array(directory,"tasks"),"taskRef");
    for(JsonNode row:group.at("/input/records")) {
      ObjectNode original=originals.get(text(row,"recordRef"));String task=row.at("/value/nativeRef/taskRef").asText();
      if(original==null || !original.path("nativeRef").equals(row.at("/value/nativeRef")) || !original.path("nativeValue").equals(row.at("/value/definition"))
          || !provenance.path("taskAuthentication").path(task).path("readable").asBoolean())throw invalid("NATIVE_DECLARED_REPAIR_ORIGIN_DIFFERS");
      if(original.has("originalAnchor") && !original.path("originalAnchor").equals(group.at("/sourceMap/nativeRecordAnchors").path(text(row,"recordRef"))))
        throw invalid("NATIVE_DECLARED_REPAIR_ORIGIN_DIFFERS");
    }
    ObjectNode suppliedContexts=object(object(group,"input"),"taskContexts");ArrayNode expectedGoals=N.arrayNode();
    ObjectNode expectedContexts=expectedGoals.addObject().putObject("input").putObject("taskContexts");boolean missingUses=false;
    for(var context:suppliedContexts.properties()) {
      ObjectNode task=tasks.get(context.getKey());
      if(task==null)throw invalid("NATIVE_DECLARED_REPAIR_CONTEXT_DIFFERS");
      ObjectNode expected=object(task,"readingContext").deepCopy();expectedContexts.set(context.getKey(),expected);
      missingUses|=!expected.has("businessUses");
    }
    if(missingUses && OntologyNativeReadingHandoff.usesBusinessUseContexts(group.at("/sourceMap/nativeReadingRepresentation").asText()))
      handoff.withAuthenticatedUseContexts(expectedGoals);
    if(!expectedContexts.equals(suppliedContexts))throw invalid("NATIVE_DECLARED_REPAIR_CONTEXT_DIFFERS");
    Map<String,ObjectNode> units=index(array(packet,"codeUnits"),"unitRef"),bodies=index(array(packet,"sourceUnits"),"sourceRef");
    for(JsonNode unit:group.at("/input/codeUnits")) {
      ObjectNode original=units.get(text(unit,"unitRef"));if(original==null)throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_INVALID");
      for(String field:List.of("unitRef","sourceRef","startLine","endLine"))if(!original.path(field).equals(unit.path(field)))throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_INVALID");
    }
    for(JsonNode body:group.at("/input/sourceUnits")) {
      ObjectNode original=bodies.get(text(body,"sourceRef"));
      if(original==null || !original.path("text").equals(body.path("text")))throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_INVALID");
    }
  }

  /** Imports only already-in-scope, explicitly bound locked operations; no source or target authority is added. */
  private static void appendDeclaredLockedActionContexts(ObjectNode group,Map<String,ObjectNode> originals,
      ObjectNode provenance,Map<String,JsonNode> currentValues,ObjectNode question) {
    ObjectNode input=object(group,"input"),map=object(group,"sourceMap");
    Map<String,ObjectNode> records=index(array(input,"records"),"recordRef");
    Set<String> operationRefs=new LinkedHashSet<>();
    for(JsonNode diagnosis:array(question,"repairDiagnostics"))
      if(diagnosis.path("fieldPath").asText().matches("/(conditions|actions|outcomes)/[0-9]+/(expression|meaning|text|name)")) {
        for(JsonNode operation:diagnosis.path("operationRefs")) {
          if(!operation.isTextual() || operation.asText().isBlank())throw invalid("NATIVE_DECLARED_REPAIR_OPERATION_INVALID");
          operationRefs.add(operation.asText());
        }
      }
    ArrayNode additions=N.arrayNode();ObjectNode anchors=N.objectNode();Set<String> locked=new HashSet<>();
    for(JsonNode context:array(question,"lockedContextRefs")) {
      if(!context.isTextual() || context.asText().isBlank() || !locked.add(context.asText()))throw invalid("NATIVE_DECLARED_REPAIR_CONTEXT_INVALID");
      String ref=context.asText();ObjectNode original=originals.get(ref),present=records.get(ref);
      boolean action=original!=null && "actions".equals(original.path("category").asText())
          && "actions".equals(original.at("/nativeRef/category").asText());
      if(present!=null) {
        if(!action)continue;JsonNode current=currentValues.get(ref),definition=present.at("/value/definition");
        if(!"actions".equals(present.path("category").asText())
            || !original.path("nativeRef").equals(present.at("/value/nativeRef")) || current==null || !current.isObject()
            || !(original.path("nativeValue").equals(definition) || current.equals(definition)))
          throw invalid("NATIVE_DECLARED_REPAIR_OPERATION_VALUE_DIFFERS");
        JsonNode registered=map.path("nativeRecordAnchors").path(ref);
        if(!registered.isMissingNode() && !registered.equals(original.path("originalAnchor")))
          throw invalid("NATIVE_DECLARED_REPAIR_OPERATION_ANCHOR_DIFFERS");
        continue;
      }
      if(!action || !operationRefs.contains(ref))throw invalid("NATIVE_DECLARED_REPAIR_OPERATION_NOT_DECLARED");
      String task=original.at("/nativeRef/taskRef").asText();JsonNode current=currentValues.get(ref);
      if(task.isBlank() || !provenance.path("taskAuthentication").path(task).path("readable").asBoolean()
          || !containsText(map.at("/scopedReadingTask/scopeTaskRefs"),task) || !input.path("taskContexts").path(task).isObject()
          || current==null || !current.isObject())throw invalid("NATIVE_DECLARED_REPAIR_OPERATION_CONTEXT_UNAVAILABLE");
      JsonNode anchor=original.path("originalAnchor"),registered=map.path("nativeRecordAnchors").path(ref);
      if(!anchor.isObject() || !registered.isMissingNode() && !registered.equals(anchor))
        throw invalid("NATIVE_DECLARED_REPAIR_OPERATION_ANCHOR_DIFFERS");
      ObjectNode row=additions.addObject().put("recordRef",ref).put("category","actions"),value=row.putObject("value");
      value.set("nativeRef",original.path("nativeRef").deepCopy());value.set("definition",current.deepCopy());
      if(original.has("recordValidationState"))value.set("recordValidationState",original.path("recordValidationState").deepCopy());
      value.set("knownIssues",original.path("issues").isArray()?original.path("issues").deepCopy():N.arrayNode());
      anchors.set(ref,anchor.deepCopy());
    }
    // Validate every requested import first; only the finite row/anchor deltas are staged, never a source-body tree.
    if(!additions.isEmpty())array(input,"records").addAll(additions);
    if(!anchors.isEmpty())map.with("nativeRecordAnchors").setAll(anchors);
  }

  /** Operation-local borrowed values from one owned directory; no repeated defensive getter. */
  private static ObjectNode relationSetCurrentNativeValues(ObjectNode directory,ObjectNode view) {
    ObjectNode current=N.objectNode();JsonNode revisions=view.at("/nativeCorrections/currentDefinitions");
    for(JsonNode row:directory.path("records")) {
      String ref=text(row,"recordRef");JsonNode value=revisions.path(ref);
      if(view.at("/nativeCorrections/relationSetReplacementIndex").has(ref))continue;
      if(!value.isObject())value=row.path("nativeValue");
      if(!value.isObject())throw invalid("RELATION_SET_CURRENT_DEFINITION_UNAVAILABLE");
      current.set(ref,value);
    }
    for(JsonNode row:view.at("/nativeCorrections/typeDefinitions"))
      if("ADOPTED".equals(row.at("/receipt/disposition").asText()) && row.path("definition").isObject())
        current.set(text(row,"recordRef"),row.path("definition"));
    for(JsonNode replacement:view.at("/nativeCorrections/relationSetReplacements"))if("ADOPTED".equals(replacement.path("disposition").asText()))
      for(JsonNode row:replacement.at("/after/relations"))current.set(text(row,"recordRef"),row.path("definition"));
    return current;
  }

  /** Pure data conversion behind the current-context capability; it does not issue authority. */
  private static ObjectNode prepareNativeRelationSetGoal(ObjectNode originalGoal,ArrayNode sourceGoals,
      ObjectNode directory,ObjectNode provenance,ObjectNode currentValues,ObjectNode sourceProof) {
    ObjectNode goal=originalGoal.deepCopy(),map=object(goal,"sourceMap"),input=object(goal,"input"),base=object(map,"nativeRepairPolicy");
    OntologyRecordCorrectionPolicy.reopenNativeRepair(base);
    String ref=text(base,"recordRef"),task=text(base,"originalTaskKey"),parent=sourceProof.at("/catalogRef/sha256/value").asText();
    if(!"relations".equals(base.path("category").asText()) || !parent.matches("[0-9a-f]{64}")
        || !hash(sourceProof).equals(map.path("nativeCurrentSourceSha256").asText())
        || !text(base,"stableIdentity").equals(goal.path("stableIdentity").asText())
        || !"CORRECT".equals(goal.path("initialStage").asText()))throw invalid("RELATION_SET_CURRENT_SOURCE_DIFFERS");
    Map<String,ObjectNode> originals=index(array(directory,"records"),"recordRef"),records=index(array(input,"records"),"recordRef");
    ObjectNode selected=records.get(ref),origin=originals.get(ref);
    if(selected==null || origin==null || !"relations".equals(selected.path("category").asText())
        || !origin.path("nativeRef").equals(selected.path("nativeRef"))
        || !task.equals(origin.at("/nativeRef/taskRef").asText())
        || !base.path("recordPath").equals(origin.at("/nativeRef/path"))
        || !selected.path("value").equals(currentValues.path(ref))
        || !hash(selected.path("value")).equals(base.path("currentPreimageSha256").asText()))
      throw invalid("RELATION_SET_CURRENT_PREIMAGE_DRIFT");
    ArrayNode inbound=N.arrayNode();
    var definitions=currentValues.fields();while(definitions.hasNext()) {
      var entry=definitions.next();if(!ref.equals(entry.getKey()))
        collectRelationSetInboundReferences(entry.getValue(),"",entry.getKey(),ref,origin.path("nativeRef"),inbound);
    }
    if(!inbound.isEmpty())throw invalid("RELATION_SET_INBOUND_AUTHORITY_REQUIRED:"+inbound.size()+":"
        +inbound.get(0).path("recordRef").asText()+":"+inbound.get(0).path("fieldPath").asText());
    Set<String> tasks=new LinkedHashSet<>(),operations=new LinkedHashSet<>();
    for(JsonNode taskRef:array(object(map,"scopedReadingTask"),"scopeTaskRefs"))tasks.add(taskRef.asText());
    ArrayNode locked=array(input,"lockedRecordRefs");Set<String> lockedRefs=new LinkedHashSet<>();for(JsonNode value:locked)lockedRefs.add(value.asText());
    for(JsonNode value:directory.path("records")) {
      ObjectNode registered=asObject(value);String operation=text(registered,"recordRef"),owner=registered.at("/nativeRef/taskRef").asText();
      if(!"actions".equals(registered.path("category").asText()) || !tasks.contains(owner))continue;
      JsonNode current=currentValues.path(operation),nativeRef=registered.path("nativeRef");
      if(!"actions".equals(nativeRef.path("category").asText()) || !current.isObject()
          || !registered.path("nativeValue").isObject() || !registered.path("originalAnchor").isObject()
          || !provenance.path("taskAuthentication").path(owner).path("readable").asBoolean()
          || !input.path("taskContexts").path(owner).isObject())throw invalid("RELATION_SET_OPERATION_CONTEXT_UNAVAILABLE");
      for(JsonNode group:sourceGoals)for(JsonNode supplied:group.at("/input/records"))if(operation.equals(supplied.path("recordRef").asText())) {
        JsonNode definition=supplied.at("/value/definition"),suppliedRef=supplied.at("/value/nativeRef");
        if(!definition.isObject()) {definition=supplied.path("value");suppliedRef=supplied.path("nativeRef");}
        if(!"actions".equals(supplied.path("category").asText()) || !nativeRef.equals(suppliedRef)
            || !definition.equals(registered.path("nativeValue")) && !definition.equals(current))
          throw invalid("RELATION_SET_OPERATION_VALUE_DIFFERS");
      }
      ObjectNode present=records.get(operation);
      if(present!=null && (!"actions".equals(present.path("category").asText()) || !nativeRef.equals(present.path("nativeRef"))
          || !current.equals(present.path("value"))))throw invalid("RELATION_SET_OPERATION_VALUE_DIFFERS");
      JsonNode anchor=map.path("nativeRecordAnchors").path(operation);
      if(!anchor.isMissingNode() && !anchor.equals(registered.path("originalAnchor")))throw invalid("RELATION_SET_OPERATION_ANCHOR_DIFFERS");
      if(present==null) {
        ObjectNode added=N.objectNode().put("recordRef",operation).put("category","actions");
        added.set("nativeRef",nativeRef.deepCopy());added.set("value",current.deepCopy());
        array(input,"records").add(added);records.put(operation,added);
      }
      map.with("nativeRecordAnchors").set(operation,registered.path("originalAnchor").deepCopy());
      if(lockedRefs.add(operation))locked.add(operation);operations.add(operation);
    }
    Set<String> scopes=new LinkedHashSet<>();scopes.add("original-task:"+task);
    for(JsonNode origins:map.path("nativeEndpointScopeOrigins"))for(JsonNode scope:origins) {
      String reference=scope.path("referenceTaskRef").asText(),comparison=scope.path("comparisonRef").asText();
      if(reference.isBlank() || comparison.isBlank())throw invalid("RELATION_SET_SCOPE_ORIGIN_INVALID");
      scopes.add(reference+"#"+comparison);
    }
    if(input.path("questions").size()!=1 || !ref.equals(input.at("/questions/0/targetRefs/0").asText())
        || input.at("/questions/0/targetRefs").size()!=1)throw invalid("RELATION_SET_EXACT_QUESTION_REQUIRED");
    ObjectNode question=asObject(input.path("questions").get(0));
    question.putArray("requestedFacets").add("RELATION_FACT").add("RELATION_FACET");
    operations.forEach(question.putArray("operationRefs")::add);
    ObjectNode permission=input.putArray("allowedChanges").addObject().put("recordRef",ref);
    permission.putArray("fields");permission.putArray("statementKinds").add("RELATION_FACT").add("RELATION_FACET");
    input.put("schemaVersion","ontology-native-relation-set-material");
    map.put("nativeRelationRepairMode","reviewed-relation-set-replacement");
    ObjectNode policy=map.putObject("nativeRelationSetPolicy").put("schemaVersion","ontology-native-relation-set-policy-with-shared-source-quotes")
        .put("parentCatalogSha256",parent);policy.set("baseRepairPolicy",base.deepCopy());
    operations.forEach(policy.putArray("operationRefs")::add);scopes.forEach(policy.putArray("scopeRefs")::add);
    policy.putArray("acceptedItems");policy.set("inboundReferences",inbound);
    OntologyRecordCorrectionPolicy.reopenNativeRelationSet(policy);
    return goal;
  }

  /** Only definition values are scanned; provenance, aliases and historical bookkeeping are not. */
  private static void collectRelationSetInboundReferences(JsonNode value,String pointer,String owner,
      String target,JsonNode nativeRef,ArrayNode found) {
    if(value.equals(nativeRef) || value.isTextual() && target.equals(value.asText())) {
      found.addObject().put("recordRef",owner).put("fieldPath",pointer);return;
    }
    if(value.isObject()) {
      var fields=value.fields();while(fields.hasNext()) {
        var field=fields.next();collectRelationSetInboundReferences(field.getValue(),pointer+"/"+escapePointer(field.getKey()),owner,target,nativeRef,found);
      }
    } else if(value.isArray())for(int i=0;i<value.size();i++)
      collectRelationSetInboundReferences(value.get(i),pointer+"/"+i,owner,target,nativeRef,found);
  }

  /** The same finite material builder serves method preparation and saved-pair authority reconstruction. */
  private static void appendDeclaredCurrentRepairGoal(ArrayNode goals,ArrayNode unresolved,ObjectNode original,ObjectNode declared,
      String sourceKey,PrivateModelJobResultStore store,boolean currentQuota) {
    ObjectNode group=original.deepCopy(),input=object(group,"input");String ref=text(declared,"recordRef");
    Map<String,ObjectNode> records=index(array(input,"records"),"recordRef"),manifest=index(array(declared,"registeredSourceUnits"),"unitRef");
    ObjectNode selected=records.get(ref);
    if(selected==null || !hash(selected.at("/value/definition")).equals(declared.path("nativeValueSha256").asText()))throw invalid("NATIVE_DECLARED_REPAIR_CURRENT_DRIFT");
    ArrayNode units=N.arrayNode(),bodies=N.arrayNode();Set<String> found=new HashSet<>(),sources=new HashSet<>();
    Map<String,ObjectNode> suppliedBodies=index(array(input,"sourceUnits"),"sourceRef");
    for(JsonNode unit:input.path("codeUnits")) {
      ObjectNode expected=manifest.get(text(unit,"unitRef"));if(expected==null)continue;
      if(!found.add(text(unit,"unitRef")))throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_INVALID");
      for(String field:List.of("unitRef","sourceRef","startLine","endLine"))if(!unit.path(field).equals(expected.path(field)))throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_INVALID");
      ObjectNode body=suppliedBodies.get(text(unit,"sourceRef"));
      if(body==null || !hash(text(body,"text").getBytes(StandardCharsets.UTF_8)).equals(text(expected,"bodySha256")))throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_INVALID");
      units.add(unit.deepCopy());sources.add(text(unit,"sourceRef"));
    }
    if(!found.equals(manifest.keySet()) || found.isEmpty())throw invalid("NATIVE_DECLARED_REPAIR_SOURCE_UNAVAILABLE");
    for(JsonNode body:input.path("sourceUnits"))if(sources.contains(text(body,"sourceRef")))bodies.add(body.deepCopy());
    input.set("codeUnits",units);input.set("sourceUnits",bodies);
    ObjectNode question=declared.deepCopy();question.remove(List.of("sourceUnitRefs","lockedContextRefs","registeredSourceUnits"));
    ArrayNode prepared=N.arrayNode();appendIssueGuidedRepairGoal(prepared,unresolved,group,selected,question,sourceKey,store,currentQuota);
    if(prepared.isEmpty())return;
    ObjectNode goal=asObject(prepared.get(0)),output=object(goal,"input");Set<String> locked=new HashSet<>(),included=new HashSet<>();
    for(JsonNode context:declared.path("lockedContextRefs"))locked.add(context.asText());
    for(JsonNode row:output.path("records"))included.add(text(row,"recordRef"));
    for(JsonNode row:input.path("records"))if(locked.contains(row.path("recordRef").asText())) {
      String context=text(row,"recordRef");if(ref.equals(context))throw invalid("NATIVE_DECLARED_REPAIR_CONTEXT_INVALID");
      if(included.add(context)) {
        ObjectNode copy=output.withArray("records").addObject().put("recordRef",context).put("category",text(row,"category"));
        copy.set("value",row.at("/value/definition").deepCopy());copy.set("nativeRef",row.at("/value/nativeRef").deepCopy());
      }
      if(!containsText(output.path("lockedRecordRefs"),context))output.withArray("lockedRecordRefs").add(context);
    }
    if(!included.containsAll(locked))throw invalid("NATIVE_DECLARED_REPAIR_CONTEXT_INVALID");
    OntologyRefinementMaterial.prepareScopedLive("CORRECT",output,object(goal,"sourceMap"));goals.add(goal);
  }

  /** This inspects an already authenticated candidate; it does not issue source authority. */
  private static boolean nativeLocalCallStateIssue(ObjectNode selected) {
    JsonNode value=selected.path("value"),definition=value.path("definition"),ref=value.path("nativeRef");
    String root=ref.path("path").asText();
    if(!"measures".equals(selected.path("category").asText()) || !"measures".equals(ref.path("category").asText())
        || !root.matches("/bindingResults/[^/]+/quantityFamilies/UI_CURRENT/measures/[0-9]+")
        || !"KNOWN".equals(definition.at("/family/state").asText())
        || !"UI_CURRENT".equals(definition.at("/family/value").asText())
        || !Set.of("CONFIRMED_DIRECT","CONFIRMED_INDIRECT").contains(definition.path("callState").asText()))return false;
    for(JsonNode issue:value.path("knownIssues"))
      if("ONTOLOGY_CONFIRMED_CALL_PAIR_REQUIRED".equals(issue.path("code").asText())
          && (root+"/callState").equals(issue.path("fieldPath").asText()))return true;
    return false;
  }

  /** Locks the disjoint unchanged subtrees of this one finite record. */
  /** Pure location check. Source authentication and permission issuance remain with the caller. */
  private static String nativeUnchangedOperandIssueSlot(ObjectNode before, ObjectNode after,
      ObjectNode current, JsonNode issue) {
    if (!(issue instanceof ObjectNode diagnostic)) throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_ISSUE_INVALID");
    requireFields(diagnostic, Set.of("fieldPath", "problemCode", "problem"));
    if (!"BUSINESS_SUPPORT_INSUFFICIENT".equals(diagnostic.path("problemCode").asText())
        || diagnostic.path("problem").asText().isBlank() || !before.path("expression").isObject()
        || !hash(before.path("expression")).equals(hash(after.path("expression")))
        || !hash(before.path("expression")).equals(hash(current.path("expression"))))
      throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_ISSUE_INVALID");
    String path = text(diagnostic, "fieldPath");
    if ("/expression/operands".equals(path)) {
      JsonNode operands = before.at(path);
      if (!operands.isArray()) throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_ISSUE_INVALID");
      String found = null;
      for (int i = 0; i < operands.size(); i++) if ("MEASURE".equals(operands.get(i).path("kind").asText())) {
        if (found != null) throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_ISSUE_AMBIGUOUS");
        found = path + "/" + i;
      }
      if (found == null) throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_ISSUE_INVALID");
      path = found;
    }
    var slot = OntologyRecordCorrectionPolicy.nativeOperandSlot("measures", before, path);
    if (!"MEASURE".equals(before.at(slot.operandPath() + "/kind").asText())
        || !before.at(slot.operandPath() + "/ref").isObject())
      throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_ISSUE_INVALID");
    return slot.operandPath();
  }

  private static void lockNativeLocalCallStateSiblings(JsonNode value,String path,Set<String> allowed,ArrayNode locked) {
    if(allowed.contains(path))return;
    boolean ancestor=false;for(String changed:allowed)if(changed.startsWith(path+"/")){ancestor=true;break;}
    if(!ancestor){if(!path.isEmpty())locked.add(path);return;}
    if(value.isObject()) {
      var fields=value.fields();while(fields.hasNext()) {
        var field=fields.next();lockNativeLocalCallStateSiblings(field.getValue(),path+"/"+escapePointer(field.getKey()),allowed,locked);
      }
    } else if(value.isArray())for(int i=0;i<value.size();i++)
      lockNativeLocalCallStateSiblings(value.get(i),path+"/"+i,allowed,locked);
    else throw invalid("NATIVE_LOCAL_CALL_STATE_REPAIR_INVALID");
  }

  private static void appendIssueGuidedRepairGoal(ArrayNode goals, ArrayNode unresolved, ObjectNode group,
      ObjectNode selected, JsonNode member, String sourceKey, PrivateModelJobResultStore store, boolean currentQuota) {
    String ref = text(member, "recordRef");
    try {
      if (selected == null || !Set.of("MEMBER_REQUIRES_FURTHER_READING", "INDEPENDENT_CHECK_DIAGNOSTIC", "KNOWN_MECHANICAL_SOURCE_ISSUE", "DECLARED_REVIEW_QUESTION", "AUTHENTICATED_CURRENT_WHOLE_DIAGNOSTIC").contains(member.path("reason").asText()))
        throw invalid("NATIVE_REPAIR_UNCONFIRMED_ORIGIN");
      ObjectNode base = object(group, "input"), originalMap = object(group, "sourceMap");
      ObjectNode nativeRef = object(object(selected, "value"), "nativeRef"), originalDefinition = object(object(selected, "value"), "definition");
      JsonNode anchorValue = originalMap.path("nativeRecordAnchors").path(ref);
      if (!(anchorValue instanceof ObjectNode anchor) || !sourceKey.equals(anchor.path("sourceBasisKey").asText())
          || !hash(originalDefinition).equals(member.path("nativeValueSha256").asText())) throw invalid("NATIVE_REPAIR_ORIGIN_NOT_AUTHENTICATED");
      ObjectNode definition = object(object(index(array(base, "records"), "recordRef").get(ref), "value"), "definition");
      boolean typeRefinement = false;
      for (JsonNode diagnosis : member.path("repairDiagnostics"))
        if ("DEFINITION_REQUIRED".equals(diagnosis.path("problemCode").asText())
            || "entities".equals(nativeRef.path("category").asText())
                && "GENERIC".equals(diagnosis.path("problemCode").asText())) typeRefinement = true;
      if (typeRefinement && !"entities".equals(nativeRef.path("category").asText())) throw invalid("NATIVE_TYPE_EXACT_OBJECT_REQUIRED");
      String root = text(nativeRef, "path");
      String category=text(nativeRef,"category");
      boolean localCallState=originalMap.has("nativeLocalCallStateRepairContract");
      boolean localSourceOperand=OntologyRecordCorrectionPolicy.NATIVE_LOCAL_CALL_STATE_WITH_SOURCE_OPERAND
          .equals(originalMap.path("nativeLocalCallStateRepairContract").asText());
      String localOperandPath=null;
      if(localSourceOperand && !originalMap.path("nativeLocalCallStateOperandIssues").has(ref)) {
        unresolved.addObject().put("recordRef",ref).put("reason","OUTSIDE_AUTHENTICATED_LOCAL_CALL_STATE_OPERAND_REPAIR");
        return;
      }
      if(localCallState) {
        JsonNode ownerValue=originalMap.path("nativeLocalCallStateRepairOwner");
        if(!Set.of(OntologyRecordCorrectionPolicy.NATIVE_LOCAL_CALL_STATE,
            OntologyRecordCorrectionPolicy.NATIVE_LOCAL_CALL_STATE_WITH_SOURCE_OPERAND)
                .contains(originalMap.path("nativeLocalCallStateRepairContract").asText())
            || !(ownerValue instanceof ObjectNode owner) || !nativeLocalCallStateIssue(selected))
          throw invalid("NATIVE_LOCAL_CALL_STATE_REPAIR_INVALID");
        requireFields(owner,Set.of("taskRef","kind","directorySha256"));
        if(!"BUSINESS_BINDING".equals(owner.path("kind").asText())
            || !nativeRef.path("taskRef").equals(owner.path("taskRef"))
            || !owner.path("directorySha256").asText().matches("[0-9a-f]{64}")
            || !owner.path("directorySha256").equals(originalMap.at("/nativeHandoff/directorySha256"))
            || !nativeRef.path("taskRef").equals(anchor.path("originalTaskKey"))
            || !nativeRef.path("category").equals(anchor.path("category"))
            || !nativeRef.path("path").equals(anchor.path("recordPath"))
            || typeRefinement || originalMap.has("nativeExpressionRepairContract"))
          throw invalid("NATIVE_LOCAL_CALL_STATE_REPAIR_INVALID");
        if(localSourceOperand) {
          ObjectNode witness=object(object(originalMap,"nativeLocalCallStateOperandIssues"),ref);
          requireFields(witness,Set.of("recordRef","currentPreimageSha256","operandPath","operandSha256","sourceRun",
              "proposalTaskRef","checkTaskRef","proposalRawSha256","checkRawSha256","checkResponseSha256","issuePointer","diagnostic"));
          if(!ref.equals(witness.path("recordRef").asText()) || !hash(definition).equals(witness.path("currentPreimageSha256").asText()))
            throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_ISSUE_INVALID");
          localOperandPath=nativeUnchangedOperandIssueSlot(definition,definition,definition,witness.path("diagnostic"));
          if(!localOperandPath.equals(witness.path("operandPath").asText())
              || !hash(definition.at(localOperandPath)).equals(witness.path("operandSha256").asText())
              || !witness.path("issuePointer").asText().matches("/recordReview/remainingIssues/[0-9]+"))
            throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_ISSUE_INVALID");
          AnalysisRunId.parse(text(witness,"sourceRun"));
          for(String name:List.of("proposalRawSha256","checkRawSha256","checkResponseSha256"))
            if(!witness.path(name).asText().matches("[0-9a-f]{64}"))throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_ISSUE_INVALID");
          if(text(witness,"proposalTaskRef").equals(text(witness,"checkTaskRef")))
            throw invalid("NATIVE_LOCAL_CALL_STATE_OPERAND_ISSUE_INVALID");
          member=asObject(member).deepCopy();
          ((ObjectNode)member).withArray("repairDiagnostics").addObject().put("fieldPath",localOperandPath+"/ref")
              .put("text",witness.at("/diagnostic/problem").asText()).put("author","SOURCE_REVIEW_QUESTION")
              .put("problemCode",witness.at("/diagnostic/problemCode").asText());
        }
      }
      boolean directionRepair = false;
      if ("relations".equals(category) && originalMap.path("nativeSourceDirectionContexts").path(ref).isObject())
        for (JsonNode diagnosis : member.path("repairDiagnostics")) {
          String field = diagnosis.path("fieldPath").asText();
          if ("/direction".equals(field) || (root + "/direction").equals(field)) directionRepair = true;
        }
      boolean expressionContract=OntologyRecordCorrectionPolicy.NATIVE_EXPRESSION_WITH_KNOWN_ISSUES
          .equals(originalMap.path("nativeExpressionRepairContract").asText());
      String expressionRoot="measures".equals(category)?"/expression":"/formula";
      java.util.LinkedHashSet<String> paths = new java.util.LinkedHashSet<>();
      if(localCallState)paths.add("/callState");
      if(localSourceOperand)paths.add(localOperandPath);
      if (!typeRefinement && !localCallState) for (JsonNode diagnosis : member.path("repairDiagnostics")) {
        String pointer = diagnosis.path("fieldPath").asText();
        if (pointer.startsWith(root + "/")) pointer = pointer.substring(root.length());
        if (directionRepair && !"/direction".equals(pointer)) {
          unresolved.addObject().put("recordRef", ref).put("reason", "OUTSIDE_FINITE_DIRECTION_REPAIR:" + pointer);
          continue;
        }
        if (Set.of("/from", "/fromRef").contains(pointer)) pointer = "/fromEntityRef";
        if (Set.of("/to", "/toRef").contains(pointer)) pointer = "/toEntityRef";
        if (!pointer.startsWith("/") || definition.at(pointer).isMissingNode()) throw invalid("UNSUPPORTED_NATIVE_REPAIR_LOCATION");
        paths.add(pointer);
      }
      if(originalMap.path("nativeCurrentSourceSha256").isTextual() && originalMap.path("nativeMissingMeasureReferenceRepair").asBoolean()
          && ("metrics".equals(category) || expressionContract && "measures".equals(category))) {
        Set<String> available=new HashSet<>();for(JsonNode row:base.path("records"))available.add(hash(row.at("/value/nativeRef")));
        JsonNode operands=definition.at(expressionRoot+"/operands");
        if(operands.isArray())for(int at=0;at<operands.size();at++) {
          JsonNode operand=operands.get(at);
          if("MEASURE".equals(operand.path("kind").asText()) && operand.path("ref").isObject()
              && !available.contains(hash(operand.path("ref"))))paths.add(expressionRoot+"/operands/"+at+"/ref");
        }
      }
      if (paths.isEmpty() && !typeRefinement) throw invalid("UNSUPPORTED_NATIVE_REPAIR_LOCATION");
      if(expressionContract && "measures".equals(category))for(JsonNode issue:selected.at("/value/knownIssues"))
        if("ONTOLOGY_VALUE_SUMMARY_COMPLETE_INVALID".equals(issue.path("code").asText())
            && (root+"/valueSummary/state").equals(issue.path("fieldPath").asText()))paths.add("/valueSummary/state");
      boolean summaryRepair=!typeRefinement && (dependencyRepairSelected(group,ref) || expressionContract) && "measures".equals(category)
          && paths.contains("/valueSummary/state");
      if(summaryRepair && definition.at("/valueSummary/gaps").isArray())paths.add("/valueSummary/gaps");
      String pointer = typeRefinement ? "" : paths.iterator().next();
      if (!typeRefinement && !directionRepair) for (JsonNode issue : selected.at("/value/knownIssues")) if ("ONTOLOGY_QUOTE_MISMATCH".equals(issue.path("code").asText())) {
        String location = issue.path("fieldPath").asText();
        if (location.startsWith(root + "/")) {
          location = location.substring(root.length());
          var match = java.util.regex.Pattern.compile("^(.*?/evidence/[0-9]+)(?:/.*)?$").matcher(location);
          if (match.matches() && definition.at(match.group(1)).isObject()) paths.add(match.group(1));
        }
      }
      Set<String> sourceOperandPaths=new LinkedHashSet<>();
      if(localSourceOperand)sourceOperandPaths.add(localOperandPath);
      if(!typeRefinement && ("metrics".equals(category) || expressionContract && "measures".equals(category))
          && OntologyNativeReadingHandoff.usesBusinessUseContexts(originalMap.path("nativeReadingRepresentation").asText())) {
        Set<String> rewritten=new LinkedHashSet<>();
        for(String path:paths) {
          if(OntologyRecordCorrectionPolicy.nativeOperandPath(category,path,true)) {
            if(expressionContract)OntologyRecordCorrectionPolicy.nativeOperandSlot(category,definition,path);
            String parent=path.substring(0,path.length()-4);sourceOperandPaths.add(parent);rewritten.add(parent);
          } else rewritten.add(path);
        }
        paths.clear();paths.addAll(rewritten);
      }
      pointer=typeRefinement?"":paths.iterator().next();
      ObjectNode wire = N.objectNode().put("schemaVersion", typeRefinement ? "ontology-native-type-refinement-policy"
          : localCallState?originalMap.path("nativeLocalCallStateRepairContract").asText()
          : expressionContract && !sourceOperandPaths.isEmpty()?OntologyRecordCorrectionPolicy.NATIVE_EXPRESSION_WITH_KNOWN_ISSUES
          : summaryRepair?"ontology-native-record-repair-with-summary-completeness":sourceOperandPaths.isEmpty()?"ontology-native-record-repair-policy"
              :OntologyRefinementMaterial.supportsCurrentRecordValidationStrategy(originalMap.path("nativeCurrentValidation").asText())
                  ?"ontology-native-record-repair-with-source-expressions":"ontology-native-record-repair-with-source-operands");
      if(!sourceOperandPaths.isEmpty())sourceOperandPaths.forEach(wire.putArray("sourceOperandPaths")::add);
      for (String field : List.of("sourceBasisKey", "originalTaskKey", "category", "recordPath", "originalPreimageSha256",
          "originalRawSha256", "originalResponseSha256", "stableIdentity")) wire.set(field, anchor.path(field).deepCopy());
      wire.put("recordRef", ref).put("currentPreimageSha256", hash(definition));
      paths.forEach(wire.putArray("allowedFieldPaths")::add); wire.putArray("lockedFieldPaths");
      if(localCallState)lockNativeLocalCallStateSiblings(definition,"",paths,wire.withArray("lockedFieldPaths"));
      if (directionRepair) {
        wire.put("schemaVersion", "ontology-native-source-direction-repair-policy");
        wire.set("sourceDirectionContext", originalMap.path("nativeSourceDirectionContexts").path(ref).deepCopy());
        var fields = definition.fieldNames();
        while (fields.hasNext()) {
          String field = fields.next();
          if (!"direction".equals(field)) wire.withArray("lockedFieldPaths").add("/" + escapePointer(field));
        }
      }
      if(summaryRepair)for(String field:List.of("/expression","/valueStages","/valueSummary/stageRefs","/ownerEntityRef"))
        if(!expressionContract || sourceOperandPaths.isEmpty() || !"/expression".equals(field))wire.withArray("lockedFieldPaths").add(field);
      ArrayNode endpoints = wire.putArray("endpointCandidates");
      Map<String, ObjectNode> sourceRecords = index(array(base, "records"), "recordRef");
      Set<String> included = new LinkedHashSet<>(); included.add(ref);
      if (directionRepair) for (String endpoint : List.of("firstRef", "secondRef")) {
        JsonNode required = wire.path("sourceDirectionContext").path(endpoint);
        String found = null;
        for (JsonNode row : base.path("records")) if (required.equals(row.at("/value/nativeRef"))) {
          if (found != null || !"objects".equals(row.path("category").asText()))
            throw invalid("NATIVE_REPAIR_DEPENDENCY_UNAVAILABLE");
          found = text(row, "recordRef");
        }
        if (found == null) throw invalid("NATIVE_REPAIR_DEPENDENCY_UNAVAILABLE");
        included.add(found);
      }
      if (typeRefinement) {
        wire.remove(List.of("allowedFieldPaths", "lockedFieldPaths", "endpointCandidates")); wire.put("maxTypes", 4);
        ArrayNode candidates = wire.putArray("memberCandidates");
        for (JsonNode row : base.path("records")) {
          ObjectNode value = object(row, "value"), memberDefinition = object(value, "definition");
          for (String path : List.of("/ownerEntityRef", "/fromEntityRef", "/toEntityRef")) if (nativeRef.equals(memberDefinition.at(path))) {
            ObjectNode candidate = candidates.addObject().put("memberRef", text(row, "recordRef")).put("fieldPath", path)
                .put("currentPreimageSha256", hash(memberDefinition));
            candidate.set("nativeRef", value.path("nativeRef").deepCopy()); candidate.set("oldTypeRef", nativeRef.deepCopy()); included.add(text(row, "recordRef"));
          }
        }
      }
      for(String path:paths)if(OntologyRecordCorrectionPolicy.nativeOperandPath(category,path,true) || sourceOperandPaths.contains(path)) {
        int count=0;
        for(JsonNode row:base.path("records"))if("measures".equals(row.path("category").asText())
            && nativeRef.path("taskRef").equals(row.at("/value/nativeRef/taskRef"))) {
          if(localSourceOperand && (ref.equals(row.path("recordRef").asText())
              || !row.at("/value/nativeRef/path").asText().matches("/ontology/measures/[0-9]+")))continue;
          included.add(text(row,"recordRef"));
          if(!nativeOperandCandidateAllowed(originalMap,asObject(row)))continue;
          ObjectNode option=wire.withArray("operandCandidates").addObject().put("fieldPath",path).put("recordRef",text(row,"recordRef"));
          option.set("nativeRef",row.at("/value/nativeRef").deepCopy());included.add(text(row,"recordRef"));count++;
        }
        if(count==0 && !sourceOperandPaths.contains(path))throw invalid("NATIVE_REPAIR_OPERAND_MENU_UNAVAILABLE");
      }
      Set<String> boundOperations = new LinkedHashSet<>();
      for (String path : paths) if (path.matches("/(conditions|actions|outcomes)/[0-9]+/(expression|meaning|text|name)")) {
        Set<String> operations = new LinkedHashSet<>();
        for (JsonNode diagnosis : member.path("repairDiagnostics")) if (path.equals(diagnosis.path("fieldPath").asText()))
          for (JsonNode operation : diagnosis.path("operationRefs")) {
            ObjectNode definitionRow = sourceRecords.get(operation.asText());
            if (definitionRow == null || !"actions".equals(definitionRow.path("category").asText())) throw invalid("NATIVE_REPAIR_OPERATION_NOT_AUTHENTICATED");
            operations.add(operation.asText());
          }
        if (operations.isEmpty()) throw invalid("NATIVE_REPAIR_OPERATION_NOT_AUTHENTICATED");
        ObjectNode binding = wire.withArray("fieldOperationBindings").addObject().put("fieldPath", path);
        operations.forEach(binding.putArray("operationRefs")::add); included.addAll(operations); boundOperations.addAll(operations);
      }
      boolean endpointRepair = paths.contains("/fromEntityRef") || paths.contains("/toEntityRef");
      if (endpointRepair) for (JsonNode row : base.path("records")) if ("objects".equals(row.path("category").asText())) {
        JsonNode bridge=originalMap.path("nativeSharedSelectionContexts").path(row.path("recordRef").asText());
        if(bridge.isObject() && (!"EFFECTIVE_CURRENT".equals(bridge.path("qualification").asText())
            || !hash(row.at("/value/definition")).equals(bridge.path("valueSha256").asText())))continue;
        endpoints.addObject().put("recordRef", text(row, "recordRef")).set("nativeRef", row.at("/value/nativeRef").deepCopy());
        included.add(text(row, "recordRef"));
      }
      Map<String, String> nativeAddresses = new HashMap<>();
      for (JsonNode row : base.path("records")) nativeAddresses.put(hash(row.at("/value/nativeRef")), text(row, "recordRef"));
      Set<String> dependencies = new LinkedHashSet<>();
      collectNativeRepairDependencies(definition, "", paths, dependencies);
      for (String key : dependencies) {
        String dependency = nativeAddresses.get(key);
        if (dependency == null) throw invalid("NATIVE_REPAIR_DEPENDENCY_UNAVAILABLE");
        included.add(dependency);
      }
      ObjectNode input = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-repair").put("sourceBasis", sourceKey);
      ArrayNode records = input.putArray("records"), locked = input.putArray("lockedRecordRefs");
      for (String includedRef : included) {
        ObjectNode row = sourceRecords.get(includedRef), value = object(row, "value");
        ObjectNode supplied = records.addObject().put("recordRef", includedRef)
            .put("category", ref.equals(includedRef) ? text(nativeRef, "category") : text(row, "category"));
        supplied.set("value", value.path("definition").deepCopy()); supplied.set("nativeRef", value.path("nativeRef").deepCopy());
        if (!ref.equals(includedRef)) locked.add(includedRef);
      }
      if (OntologyNativeReadingHandoff.usesBusinessUseContexts(originalMap.path("nativeReadingRepresentation").asText())) {
        if(!typeRefinement)input.set("knownIssues",selected.at("/value/knownIssues").deepCopy());
        ObjectNode contexts=input.putObject("taskContexts");
        for(String contextTask:nativeRepairContextTasks(base,originalMap,records)) {
          JsonNode context=base.path("taskContexts").path(contextTask);
          if(!context.isObject() || !context.path("businessUses").isArray())throw invalid("NATIVE_REPAIR_USE_CONTEXT_UNAVAILABLE");
          contexts.set(contextTask,context.deepCopy());
        }
      }
      Set<String> unitRefs = new LinkedHashSet<>();
      JsonNode aliases = originalMap.path("nativeSourceAliases").path(text(nativeRef, "taskRef"));
      aliases.elements().forEachRemaining(value -> unitRefs.add(value.asText()));
      if (typeRefinement || Set.of("referenced-source-context",OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION,
          OntologyNativeReadingHandoff.NUMBERED_USE_CONTEXT_REPRESENTATION).contains(originalMap.path("nativeReadingRepresentation").asText())
          || OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION.equals(originalMap.path("nativeReadingRepresentation").asText())
              && (originalMap.has("nativeSharedSelectionContexts") || originalMap.path("nativeIncludedTaskSourceProjection").asBoolean())) for (String memberRef : included) {
        String task = nativeRepairUseTask(originalMap,memberRef,sourceRecords.get(memberRef).at("/value/nativeRef"));
        originalMap.path("nativeSourceAliases").path(task).elements().forEachRemaining(value -> unitRefs.add(value.asText()));
      }
      if (unitRefs.isEmpty()) throw invalid("NATIVE_REPAIR_SOURCE_MENU_UNAVAILABLE");
      ArrayNode units = input.putArray("codeUnits"), bodies = input.putArray("sourceUnits"); Set<String> sourceRefs = new LinkedHashSet<>();
      for (JsonNode unit : base.path("codeUnits")) if (unitRefs.contains(unit.path("unitRef").asText())) {
        ObjectNode copy = units.addObject(); for (String field : List.of("unitRef", "sourceRef", "startLine", "endLine")) copy.set(field, unit.path(field).deepCopy());
        sourceRefs.add(unit.path("sourceRef").asText());
      }
      for (JsonNode body : base.path("sourceUnits")) if (sourceRefs.contains(body.path("sourceRef").asText()))
        bodies.addObject().put("sourceRef", text(body, "sourceRef")).put("text", text(body, "text"));
      if (units.isEmpty()) throw invalid("NATIVE_REPAIR_SOURCE_UNAVAILABLE");
      if (!sourceOperandPaths.isEmpty() || paths.stream().anyMatch(path -> path.matches(".*/evidence/[0-9]+"))) {
        ArrayNode citationUnits = wire.putArray("citationUnits"); Map<String, ObjectNode> sourceBodies = index(bodies, "sourceRef");
        for (JsonNode unit : units) {
          ObjectNode row = citationUnits.addObject();
          for (String field : List.of("unitRef", "sourceRef", "startLine", "endLine")) row.set(field, unit.path(field).deepCopy());
          row.put("bodySha256", hash(text(sourceBodies.get(text(unit, "sourceRef")), "text").getBytes(StandardCharsets.UTF_8)));
        }
      }
      if (typeRefinement) OntologyRecordCorrectionPolicy.reopenNativeTypes(wire);
      else OntologyRecordCorrectionPolicy.reopenNativeRepair(wire);
      String stable = text(wire, "stableIdentity");
      JsonNode supplementalDescriptor=originalMap.path("nativeSupplementalCorrectionAllowances").path(stable);
      PrivateModelJobResultStore.SupplementalCorrectionBinding supplemental=null;
      if(supplementalDescriptor.isObject()) {
        if(!OntologyRefinementMaterial.usesMechanicallyGroundedActualUseStrategy(originalMap.path("nativeCurrentValidation").asText()))throw invalid("NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID");
        supplemental=store.reopenOntologySupplementalCorrectionAllowance(asObject(supplementalDescriptor));
        if(!stable.equals(supplemental.stableIdentity()) || !nativeRef.path("taskRef").equals(supplementalDescriptor.path("originalTaskRef"))
            || !nativeRef.path("category").equals(supplementalDescriptor.path("category")) || !nativeRef.path("path").equals(supplementalDescriptor.path("path")))throw invalid("NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID");
      }
      ObjectNode quota=supplemental==null?store.ontologyRefinementRecordAttemptSnapshot(stable,3):store.ontologySupplementalCorrectionSnapshot(supplemental);
      int round = currentQuota ? quota.path("usedAttempts").asInt() + 1 : 1;
      if (round > (supplemental==null?3:4)) throw invalid("CORRECTION_ALLOWANCE_EXHAUSTED");
      String scope=supplemental==null?"native-record-correction:"+stable:OntologyBusinessRefiner.supplementalCorrectionScope(supplemental), task = "native-repair-pending:" + stable;
      input.put("taskRef", task).put("scopeRef", scope); input.putArray("acceptedRecords"); input.putArray("sourceMenu");
      String problemText = java.util.stream.StreamSupport.stream(member.path("repairDiagnostics").spliterator(), false)
          .map(row -> row.path("fieldPath").asText() + ": " + row.path("text").asText()).collect(java.util.stream.Collectors.joining("\n"));
      ObjectNode question = input.putArray("questions").addObject().put("questionRef", "native-repair-issue:" + hash(wire))
          .put("problem", problemText);
      question.putArray("targetRefs").add(ref); question.putArray("requestedFacets").add("NATIVE_REPAIR");
      boundOperations.forEach(question.putArray("operationRefs")::add);
      ObjectNode permission = input.putArray("allowedChanges").addObject().put("recordRef", ref);
      paths.forEach(permission.putArray("fields")::add);
      if (typeRefinement) permission.putArray("statementKinds").add("NATIVE_TYPE_DEFINITION").add("NATIVE_TYPE_MEMBER_BINDING");
      else permission.putArray("statementKinds").add("NATIVE_REPAIR");
      ObjectNode prior=input.putObject("priorProposal"); ArrayNode confirmed=prior.putArray("confirmedIssues");
      for (JsonNode diagnosis : member.path("repairDiagnostics")) {
        if ("SOURCE_REVIEW_QUESTION".equals(diagnosis.path("author").asText()))
          prior.withArray("openReviewQuestions").addObject().put("fieldPath",diagnosis.path("fieldPath").asText())
              .put("text",diagnosis.path("text").asText()).put("semanticAccepted",false);
        else confirmed.add(diagnosis.deepCopy());
      }
      ArrayNode errors = input.putArray("errors");
      for (String path : paths) errors.addObject().put("fieldPath", path).put("message", problemText);
      if (typeRefinement) errors.addObject().put("fieldPath", "").put("message", problemText);
      ObjectNode map = originalMap.deepCopy(); map.remove(List.of("nativeMemberReviewContract","nativeMemberWholePriorBatch"));map.set(typeRefinement ? "nativeTypePolicy" : "nativeRepairPolicy", wire.deepCopy());
      if (directionRepair) {
        ObjectNode contexts = N.objectNode(); contexts.set(ref, wire.path("sourceDirectionContext").deepCopy());
        map.set("nativeSourceDirectionContexts", contexts);
      }
      if(supplemental!=null)map.set("nativeSupplementalCorrectionAllowance",supplemental.descriptor());
      ObjectNode origin = map.putObject("nativeCorrectionOrigin").put("sourceKey", sourceKey).put("recordRef", ref)
          .put("nativeValueSha256", hash(definition)).put("fieldPath", pointer).put("beforeSha256", hash(definition.at(pointer))).put("stableIdentity", stable);
      origin.set("nativeRef", nativeRef.deepCopy());
      ObjectNode binding = object(map, "scopedReadingTask");
      binding.put("protocolVersion", "issue-guided-native-repair").put("stage", "CORRECT").put("taskKey", task).put("scopeRef", scope);
      OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, map);
      ObjectNode goal = goals.addObject().put("scopeRef", scope).put("initialStage", "CORRECT").put("stableIdentity", stable).put("nextRound", round);
      goal.set("input", input); goal.set("sourceMap", map);
    } catch (IllegalArgumentException | IllegalStateException unavailable) {
      String reason = "NATIVE_REPAIR_POLICY_OR_MATERIAL_INVALID";
      for (String code : List.of("NATIVE_REPAIR_UNCONFIRMED_ORIGIN", "NATIVE_REPAIR_ORIGIN_NOT_AUTHENTICATED",
          "UNSUPPORTED_NATIVE_REPAIR_LOCATION", "NATIVE_REPAIR_DEPENDENCY_UNAVAILABLE", "NATIVE_REPAIR_SOURCE_MENU_UNAVAILABLE",
          "NATIVE_REPAIR_SOURCE_UNAVAILABLE", "NATIVE_TYPE_EXACT_OBJECT_REQUIRED", "NATIVE_REPAIR_OPERATION_NOT_AUTHENTICATED", "NATIVE_SUPPLEMENTAL_ALLOWANCE_INVALID", "CORRECTION_ALLOWANCE_EXHAUSTED",
          "NATIVE_REPAIR_ENDPOINT_ORIGIN_CONTEXT_UNAVAILABLE", "NATIVE_REPAIR_ENDPOINT_ORIGIN_VALUE_DIFFERS", "NATIVE_LOCAL_CALL_STATE_REPAIR_INVALID"))
        if (unavailable.getMessage() != null && unavailable.getMessage().contains(code)) reason = code;
      unresolved.addObject().put("recordRef", ref).put("reason", reason);
    }
  }

  /** Preserve already-authenticated use context of included candidates without adding sources, tasks or permissions. */
  private static List<String> nativeRepairContextTasks(ObjectNode base,ObjectNode map,ArrayNode records) {
    Set<String> tasks=new LinkedHashSet<>();
    for(JsonNode supplied:records)tasks.add(nativeRepairUseTask(map,text(supplied,"recordRef"),supplied.path("nativeRef")));
    if(!map.has("nativeEndpointScopeOrigins"))return List.copyOf(tasks);
    if(!map.path("nativeEndpointScopeOrigins").isObject() || !frozenEndpointContextsSelected(map))
      throw invalid("NATIVE_REPAIR_ENDPOINT_ORIGIN_CONTEXT_UNAVAILABLE");
    for(JsonNode supplied:records) {
      String ref=text(supplied,"recordRef");JsonNode origins=map.path("nativeEndpointScopeOrigins").path(ref);
      if(origins.isMissingNode())continue;
      JsonNode metadata=map.path("nativeRecordContexts").path(ref);String valueSha=hash(supplied.path("value"));
      String candidateTask=supplied.at("/nativeRef/taskRef").asText();
      if(!origins.isArray() || origins.isEmpty() || !metadata.isObject()
          || !"FROZEN_ENDPOINT_CANDIDATE".equals(metadata.path("qualification").asText())
          || !valueSha.equals(metadata.path("valueSha256").asText()) || !candidateTask.equals(metadata.path("useTaskRef").asText())
          || !metadata.path("candidateState").isObject())throw invalid("NATIVE_REPAIR_ENDPOINT_ORIGIN_VALUE_DIFFERS");
      int index=0;
      for(JsonNode origin:origins) {
        if(!origin.isObject() || !valueSha.equals(origin.path("valueSha256").asText())
            || !candidateTask.equals(origin.path("candidateTaskRef").asText()))
          throw invalid("NATIVE_REPAIR_ENDPOINT_ORIGIN_VALUE_DIFFERS");
        if(index++==0 && (!metadata.path("referenceTaskRef").equals(origin.path("referenceTaskRef"))
            || !metadata.path("scopeRef").equals(origin.path("comparisonRef"))
            || !metadata.path("selectedSource").equals(origin.path("selectedSource"))))
          throw invalid("NATIVE_REPAIR_ENDPOINT_ORIGIN_VALUE_DIFFERS");
        String currentTask=origin.path("currentTaskRef").asText();
        if(!currentTask.equals(origin.at("/selectedSource/taskRef").asText()))throw invalid("NATIVE_REPAIR_ENDPOINT_ORIGIN_CONTEXT_UNAVAILABLE");
        for(String field:List.of("referenceTaskRef","currentTaskRef","candidateTaskRef")) {
          String task=origin.path(field).asText();JsonNode context=base.path("taskContexts").path(task);
          if(task.isBlank() || !containsText(map.at("/scopedReadingTask/scopeTaskRefs"),task)
              || !context.isObject() || !context.path("businessUses").isArray())
            throw invalid("NATIVE_REPAIR_ENDPOINT_ORIGIN_CONTEXT_UNAVAILABLE");
          tasks.add(task);
        }
      }
    }
    return List.copyOf(tasks);
  }

  private static boolean nativeOperandCandidateAllowed(ObjectNode map,ObjectNode row) {
    if(!OntologyRefinementMaterial.usesNativeClaimChecksStrategy(map.path("nativeCurrentValidation").asText()))return true;
    JsonNode proof=map.path("currentReferenceDiagnostics").path(row.path("recordRef").asText());
    if(!hash(row.at("/value/definition")).equals(proof.path("valueSha256").asText()))throw invalid("NATIVE_OPERAND_CANDIDATE_PROOF_DRIFT");
    if(!proof.path("namespaceReadable").asBoolean())return false;
    for(JsonNode issue:proof.path("issues"))if("ONTOLOGY_RECORD_REFERENCE_INVALID".equals(issue.path("code").asText()))return false;
    return true;
  }

  private static void collectNativeRepairDependencies(JsonNode value, String path, Set<String> edited, Set<String> result) {
    if (edited.contains(path)) return;
    if (value.isObject()) {
      Set<String> keys = new HashSet<>(); value.fieldNames().forEachRemaining(keys::add);
      if (keys.equals(Set.of("taskRef", "category", "path"))) { result.add(hash(value)); return; }
      var fields = value.fields();
      while (fields.hasNext()) { var field = fields.next(); collectNativeRepairDependencies(field.getValue(), path + "/" + field.getKey().replace("~", "~0").replace("/", "~1"), edited, result); }
    } else if (value.isArray()) for (int index = 0; index < value.size(); index++) collectNativeRepairDependencies(value.get(index), path + "/" + index, edited, result);
  }

  /** New-contract membership only; callers must authenticate directory, sessions and sources first. */
  static ObjectNode projectIssueGuidedMembership(ObjectNode directory, ObjectNode reviewed,
      ObjectNode packet, ObjectNode scopes) {
    ObjectNode result = reviewed.deepCopy(); result.remove("effectiveCatalog");
    result.put("schemaVersion", "ontology-issue-guided-business-view");
    result.set("scopePlan", relationSetScopeProjection(scopes,reviewed));
    ObjectNode dispositions = result.putObject("issueDispositions");
    Map<String,ObjectNode> originals = index(array(directory, "records"), "recordRef");
    Map<String,ObjectNode> records = index(array(object(reviewed, "effectiveCatalog"), "records"), "id");
    Map<String,ObjectNode> derivedRelations=relationSetDefinitionIndex(reviewed);
    for(JsonNode replacement:reviewed.at("/nativeCorrections/relationSetReplacements"))
      if("ADOPTED".equals(replacement.path("disposition").asText())&&records.containsKey(replacement.path("recordRef").asText()))
        throw invalid("RELATION_SET_SUPERSEDED_RECORD_STILL_CURRENT");
    Map<String,ObjectNode> nativeValues = new LinkedHashMap<>();
    Map<String,String> nativeAddresses = new LinkedHashMap<>();
    Set<String> ambiguousAddresses = new HashSet<>(), accepted = new LinkedHashSet<>();
    Map<String,ObjectNode> memberReviews = new LinkedHashMap<>();
    Set<String> duplicateReviews = new HashSet<>();
    for (JsonNode member : reviewed.at("/nativeReviews/members")) {
      String ref = text(member, "recordRef");
      if (duplicateReviews.contains(ref)) continue;
      if (memberReviews.putIfAbsent(ref, asObject(member)) != null) {
        duplicateReviews.add(ref); memberReviews.remove(ref);
      }
    }
    Map<String,ObjectNode> derivedTypes = new LinkedHashMap<>();
    for (JsonNode type : reviewed.at("/nativeCorrections/typeDefinitions")) derivedTypes.put(text(type, "recordRef"), asObject(type));
    Set<String> derivedFacts = new HashSet<>();
    for (JsonNode item : reviewed.at("/scopedRelations/adoptedItems"))
      if ("ADOPTED".equals(item.path("disposition").asText()) && "ACCEPTED".equals(item.path("semanticReview").asText())
          && "VERIFIED".equals(item.path("sourceCheck").asText()) && Set.of("ASSOCIATION", "PART_WHOLE").contains(item.path("kind").asText()))
        if (!derivedFacts.add(text(item, "itemRef"))) throw invalid("NATIVE_DERIVED_FACT_DUPLICATE");
    for (var entry : records.entrySet()) {
      String ref = entry.getKey(); ObjectNode original = originals.get(ref), type = derivedTypes.get(ref), relation=derivedRelations.get(ref);
      ObjectNode value;
      JsonNode corrected = reviewed.at("/nativeCorrections/currentDefinitions").path(ref);
      if(relation!=null) {
        value=object(relation,"definition");
        if(corrected.isObject()&&!corrected.equals(value)||!relation.path("definitionRef").equals(entry.getValue().path("nativeRef")))
          throw invalid("RELATION_SET_CURRENT_DEFINITION_DRIFT");
        for(var field:value.properties())if(!field.getValue().equals(entry.getValue().path(field.getKey())))
          throw invalid("RELATION_SET_CURRENT_DEFINITION_DRIFT");
      }
      else if (corrected instanceof ObjectNode current) value = current;
      else if (original != null) value = object(original, "nativeValue");
      else if (type != null) value = object(type, "definition");
      else value = entry.getValue();
      nativeValues.put(ref, value);
      JsonNode address = relation!=null?relation.path("definitionRef"):original != null ? original.path("nativeRef") : type != null ? type.path("definitionRef") : N.missingNode();
      if (address.isObject()) {
        String key = hash(address); String previous = nativeAddresses.putIfAbsent(key, ref);
        if (previous != null && !previous.equals(ref)) ambiguousAddresses.add(key);
      }
      ObjectNode disposition = dispositions.putObject(ref); ArrayNode issues = disposition.putArray("issues");
      String reason = null;
      if (original != null && "UNMAPPED_DIAGNOSTIC".equals(original.path("recordValidationState").asText())) reason = "UNMAPPED_DIAGNOSTIC";
      if (original != null) for (JsonNode issue : original.path("issues")) {
        ObjectNode state = issues.addObject().put("issueRef", issue.path("issueRef").asText()).put("code", issue.path("code").asText());
        String path = relativeNativeIssuePath(original, issue.path("fieldPath").asText());
        boolean closed = "ONTOLOGY_QUOTE_MISMATCH".equals(issue.path("code").asText())
            && replacedNativeCitationMatches(ref, path, value, reviewed, packet);
        if("ONTOLOGY_RECORD_REFERENCE_INVALID".equals(issue.path("code").asText()))
          closed=reviewedNativeReferenceRevision(ref,path,issue.path("issueRef").asText(),original.path("nativeValue"),value,reviewed);
        if(usesStructuralRevisionClosure(reviewed) && missingSummaryStagesIssue(issue))
          closed=reviewedNativeSummaryRevision(ref,issue,original.path("nativeValue"),value,reviewed);
        state.put("status", closed ? "CLOSED_BY_AUTHENTICATED_REVISION" : "OPEN").put("fieldPath", path);
        if (!closed && "ERROR".equals(issue.path("severity").asText("ERROR"))) reason = "KNOWN_ISSUE_OPEN";
      }
      boolean reviewedAccepted = memberReviews.containsKey(ref) && "ADOPTED".equals(memberReviews.get(ref).path("disposition").asText());
      boolean repaired = false;
      for (JsonNode amendment : reviewed.at("/nativeCorrections/amendments"))
        if (ref.equals(amendment.path("recordRef").asText()) && "ADOPTED".equals(amendment.path("disposition").asText())
            && "ACCEPT".equals(amendment.at("/independentReview/decision").asText()) && memberReviews.containsKey(ref)
            && memberReviews.get(ref).path("claim").isObject()
            && ("ACCEPT".equals(memberReviews.get(ref).at("/independentReview/decision").asText())
                || nativeAmendmentReviewsBusinessField(amendment))) repaired = true;
      if(usesStructuralRevisionClosure(reviewed))for(JsonNode amendment:reviewed.at("/nativeCorrections/amendments"))
        if(completeNativeRevision(ref,value,amendment))repaired=true;
      for (JsonNode diagnosis : reviewed.at("/nativeReviews/detectedIssues")) if (ref.equals(diagnosis.path("recordRef").asText())) {
        String path = diagnosis.at("/issue/fieldPath").asText();
        if (!nativePathWasAdopted(ref, path, reviewed,value)) reason = "INDEPENDENT_CHECK_ISSUE_OPEN";
      }
      ObjectNode member = memberReviews.get(ref);
      if (member != null && "ISSUE".equals(member.at("/claim/disposition").asText())
          && !nativePathWasAdopted(ref, relativeNativeIssuePath(original, member.at("/claim/field").asText()), reviewed,value)) reason = "MEMBER_ISSUE_OPEN";
      if (reason == null && !(reviewedAccepted || repaired || type != null || relation!=null || derivedFacts.contains(ref))) reason = "SEMANTIC_REVIEW_PENDING";
      boolean wholeClosed=currentWholeReviewClosesMemberBatch(ref,value,reviewed);
      if(wholeClosed && (reason==null || Set.of("SEMANTIC_REVIEW_PENDING","MEMBER_ISSUE_OPEN","INDEPENDENT_CHECK_ISSUE_OPEN").contains(reason)))reason=null;
      if(latestNativeMemberWholeReview(reviewed,ref).isObject() && !wholeClosed)reason="CURRENT_WHOLE_REVIEW_PENDING";
      if(duplicateReviews.contains(ref) && !wholeClosed)reason="NATIVE_MEMBER_REVIEW_DUPLICATE";
      if (reason == null) { accepted.add(ref); disposition.put("status", "EFFECTIVE"); }
      else disposition.put("status", reason);
    }
    Map<String,Set<String>> dependencies = new LinkedHashMap<>();
    for (var entry : records.entrySet()) {
      Set<String> addresses = new LinkedHashSet<>(), refs = new LinkedHashSet<>();
      Set<String> finiteRoles=relationSetAcceptedEndpointPaths(reviewed,entry.getKey(),derivedRelations.get(entry.getKey()),
          nativeValues,nativeAddresses,ambiguousAddresses);
      collectNativeRepairDependencies(nativeValues.get(entry.getKey()), "", finiteRoles, addresses);
      for (String address : addresses) {
        String ref = nativeAddresses.get(address);
        if (ref == null || ambiguousAddresses.contains(address)) refs.add("unresolved:" + address); else refs.add(ref);
      }
      for (String role : List.of("fromRef", "toRef", "ownerRef")) {
        if(finiteRoles.contains("/"+role))continue;
        JsonNode direct = entry.getValue().path(role);
        if (direct.isTextual() && !direct.asText().isBlank()) refs.add(direct.asText());
      }
      dependencies.put(entry.getKey(), refs);
    }
    boolean changed;
    do {
      changed = false;
      for (String ref : List.copyOf(accepted)) if (!accepted.containsAll(dependencies.get(ref))) {
        accepted.remove(ref); object(dispositions, ref).put("status", "DEPENDENCY_NOT_EFFECTIVE"); changed = true;
      }
    } while (changed);
    ArrayNode pool = result.putArray("recordPool"), effective = result.putArray("effectiveMembership"), candidates = result.putArray("candidateMembership");
    Map<String,String> revisions = new LinkedHashMap<>();
    Set<String> candidateRefs = new LinkedHashSet<>();
    for (var entry : records.entrySet()) {
      String ref = entry.getKey(), revision = hash(nativeValues.get(ref)); revisions.put(ref, revision);
      ObjectNode row = pool.addObject().put("recordRef", ref).put("revisionSha256", revision);
      ObjectNode value = entry.getValue().deepCopy(); value.remove("displayProperties"); row.set("value", value);
      ArrayNode fields = row.putArray("nativeFieldNames"); nativeValues.get(ref).fieldNames().forEachRemaining(fields::add);
      if (accepted.contains(ref)) effective.addObject().put("recordRef", ref).put("revisionSha256", revision);
      else { candidates.addObject().put("recordRef", ref).put("revisionSha256", revision).put("contextOnly", false); candidateRefs.add(ref); }
    }
    Set<String> contexts = new LinkedHashSet<>();
    for (String ref : candidateRefs) for (String dependency : dependencies.get(ref)) if (accepted.contains(dependency)) contexts.add(dependency);
    boolean moreContexts;
    do {
      moreContexts = false;
      for (String ref : List.copyOf(contexts)) for (String dependency : dependencies.get(ref))
        if (accepted.contains(dependency) && contexts.add(dependency)) moreContexts = true;
    } while (moreContexts);
    for (String ref : contexts) candidates.addObject().put("recordRef", ref).put("revisionSha256", revisions.get(ref)).put("contextOnly", true);
    if (result.path("nativeCorrections").isObject()) object(result, "nativeCorrections").remove("currentDefinitions");
    return result;
  }

  /** A checked current endpoint role satisfies only this relation's exact endpoint slots, not its whole object. */
  private static Set<String> relationSetAcceptedEndpointPaths(ObjectNode view,String recordRef,ObjectNode relation,
      Map<String,ObjectNode> currentValues,Map<String,String> addresses,Set<String> ambiguous) {
    if(relation==null)return Set.of();
    for(JsonNode replacement:view.at("/nativeCorrections/relationSetReplacements")) {
      if(!"ADOPTED".equals(replacement.path("disposition").asText()))continue;
      boolean owns=false;for(JsonNode row:replacement.at("/after/relations"))if(recordRef.equals(row.path("recordRef").asText()))owns=true;
      if(!owns)continue;
      JsonNode review=replacement.path("independentReview"),after=replacement.path("after"),whole=review.path("replacementReview");
      if(!"ontology-native-relation-set-check-by-local-claim".equals(review.path("schemaVersion").asText())
          ||!hash(review).equals(replacement.path("checkSha256").asText())||!hash(review).equals(after.path("reviewSha256").asText())
          ||!replacement.path("proposalSha256").equals(after.path("proposalSha256"))
          ||!"INDEPENDENTLY_ACCEPTED_SUBGRAPH".equals(whole.path("subject").asText())
          ||!"ACCEPT".equals(whole.path("decision").asText())||!whole.path("remainingIssues").isArray()||!whole.path("remainingIssues").isEmpty()
          ||!review.path("coverageReviews").equals(after.path("reviewedCoverage")))return Set.of();
      for(JsonNode unanswered:review.path("unansweredRequirements"))if(!unanswered.isArray()||!unanswered.isEmpty())return Set.of();
      for(JsonNode coverage:review.path("coverageReviews"))if(!"ACCEPT".equals(coverage.path("decision").asText()))return Set.of();
      for(String category:List.of("relations","facets","reusedRelations"))for(JsonNode item:after.path(category)) {
        String key="reusedRelations".equals(category)?item.path("itemRef").asText():item.path("localKey").asText();
        if(!"ACCEPT".equals(review.path("atomicReviews").path(key).path("decision").asText()))return Set.of();
      }
      JsonNode definition=relation.path("definition"),roles=review.path("relationReviews").path(relation.path("localKey").asText());
      for(String field:List.of("endpoints","fieldDirection","conditions","evidenceSupport"))
        if(!"ACCEPT".equals(roles.path(field).asText())&&!("fieldDirection".equals(field)
            &&!"REFERENCE".equals(definition.path("relationKind").asText())&&"NOT_APPLICABLE".equals(roles.path(field).asText())))return Set.of();
      for(String[] role:new String[][]{{"fromRef","fromEntityRef"},{"toRef","toEntityRef"}}) {
        String endpoint=definition.path(role[0]).asText();JsonNode address=definition.path(role[1]);
        JsonNode witness=replacement.path("endpointDefinitionWitnesses").path(endpoint);ObjectNode current=currentValues.get(endpoint);
        if(current==null||!address.isObject()||!address.equals(witness.path("nativeRef"))
            ||!endpoint.equals(addresses.get(hash(address)))||ambiguous.contains(hash(address))
            ||!hash(current).equals(witness.path("valueSha256").asText()))return Set.of();
      }
      return Set.of("/fromEntityRef","/toEntityRef","/fromRef","/toRef");
    }
    return Set.of();
  }

  /** Transient index of already-authenticated definitions; their only stored owner is replacement.after. */
  private static Map<String,ObjectNode> relationSetDefinitionIndex(ObjectNode view) {
    Map<String,ObjectNode> result=new LinkedHashMap<>();Set<String> addresses=new HashSet<>();
    for(JsonNode raw:view.at("/nativeCorrections/relationSetReplacements")) {
      ObjectNode replacement=asObject(raw);if(!"ADOPTED".equals(replacement.path("disposition").asText()))continue;
      if(!"SUPERSEDED".equals(replacement.path("originalDisposition").asText())
          ||!replacement.path("recordRef").equals(replacement.at("/after/originalRecordRef"))
          ||!replacement.path("beforeSha256").equals(replacement.at("/after/beforeSha256")))
        throw invalid("RELATION_SET_DERIVED_ORIGIN_DRIFT");
      for(JsonNode value:replacement.at("/after/relations")) {
        ObjectNode row=asObject(value),address=object(row,"definitionRef"),definition=object(row,"definition");
        String ref=text(row,"recordRef"),key=text(row,"localKey");
        requireFields(address,Set.of("taskRef","category","path"));
        if(!ref.matches("derived-relation:[0-9a-f]{64}")
            ||!text(address,"taskRef").matches("derived-relation-definitions:[0-9a-f]{64}")
            ||!"relations".equals(text(address,"category"))||!("/relations/"+key).equals(text(address,"path"))
            ||definition.has("cardinality")||definition.has("optional")
            ||result.putIfAbsent(ref,row)!=null||!addresses.add(hash(address)))
          throw invalid("RELATION_SET_DERIVED_DEFINITION_DRIFT");
      }
    }
    return result;
  }

  /** Rewrite only declared record-reference arrays; labels, tasks and original diagnostics are history. */
  private static ObjectNode relationSetScopeProjection(ObjectNode scopes,ObjectNode view) {
    relationSetDefinitionIndex(view);Map<String,List<String>> replacements=new LinkedHashMap<>();
    for(JsonNode replacement:view.at("/nativeCorrections/relationSetReplacements"))if("ADOPTED".equals(replacement.path("disposition").asText())) {
      List<String> refs=new ArrayList<>();for(JsonNode relation:replacement.at("/after/relations"))refs.add(text(relation,"recordRef"));
      for(JsonNode reused:replacement.at("/after/reusedRelations"))refs.add(text(reused,"itemRef"));
      if(refs.isEmpty()||replacements.putIfAbsent(text(replacement,"recordRef"),refs)!=null)throw invalid("RELATION_SET_SCOPE_REPLACEMENT_DRIFT");
    }
    ObjectNode result=scopes.deepCopy();List<ObjectNode> owners=new ArrayList<>();owners.add(result);
    for(JsonNode scope:result.path("scopes"))owners.add(asObject(scope));
    for(ObjectNode owner:owners)for(String field:List.of("primaryRecordRefs","auxiliaryPrimaryRecordRefs","readableRecordRefs",
        "auxiliaryReadableRecordRefs","contextRecordRefs","readableContextRecordRefs","blockedRecordRefs",
        "nonAdoptableRecordRefs","readingRecordOrder","unassignedRecordRefs"))if(owner.path(field).isArray()) {
      ArrayNode values=N.arrayNode();for(JsonNode value:owner.path(field)) {
        List<String> refs=value.isTextual()?replacements.get(value.asText()):null;
        if(refs==null)values.add(value.deepCopy());else refs.forEach(values::add);
      }
      owner.set(field,values);
    }
    return result;
  }

  /** Metadata-only origins for derived relations; never pretend that these were first-reading members. */
  private static ArrayNode relationSetDerivedOrigins(ObjectNode view) {
    relationSetDefinitionIndex(view);ArrayNode result=N.arrayNode();
    for(JsonNode replacement:view.at("/nativeCorrections/relationSetReplacements"))if("ADOPTED".equals(replacement.path("disposition").asText())) {
      String origin=text(replacement,"recordRef"),id=text(replacement,"replacementId");JsonNode after=replacement.path("after"),pool=after.path("evidencePool");
      int index=0;for(JsonNode relation:after.path("relations")) {
        String ref=text(relation,"recordRef");ObjectNode row=result.addObject().put("recordRef",ref).put("originRecordRef",origin)
            .put("replacementId",id).put("nativeValueSha256",hash(relation.path("definition")));
        row.set("definitionRef",relation.path("definitionRef").deepCopy());
        for(String field:List.of("proposalTaskRef","checkTaskRef","proposalSha256","checkSha256","proposalRawSha256","checkRawSha256"))row.put(field,text(replacement,field));
        row.putObject("location").put("replacementId",id).put("path","/after/relations/"+(index++)+"/definition");
        row.putObject("evidencePoolLocation").put("replacementId",id).put("path","/after/evidencePool");
        ArrayNode facets=row.putArray("facetOrigins");List<JsonNode> pending=new ArrayList<>();pending.add(relation.path("definition"));
        int facetIndex=0;for(JsonNode facet:after.path("facets")) {
          if(containsText(facet.path("ownerRefs"),ref)) {
            ObjectNode item=facets.addObject().put("facetRef",text(facet,"facetRef")).put("localKey",text(facet,"localKey"))
                .put("valueSha256",hash(facet));item.set("ownerRefs",facet.path("ownerRefs").deepCopy());
            item.putObject("location").put("replacementId",id).put("path","/after/facets/"+facetIndex);pending.add(facet);
          }
          facetIndex++;
        }
        Set<String> evidence=new LinkedHashSet<>();for(int cursor=0;cursor<pending.size();cursor++) {
          JsonNode node=pending.get(cursor);if(node.isObject()&&node.has("evidenceRef")) {
            String evidenceRef=text(node,"evidenceRef");if(!pool.has(evidenceRef))throw invalid("RELATION_SET_DERIVED_EVIDENCE_ORIGIN_MISSING");evidence.add(evidenceRef);
          }
          if(node.isContainerNode())node.forEach(pending::add);
        }
        ArrayNode sources=row.putArray("evidencePoolRefs");evidence.forEach(sources::add);
      }
    }
    return result;
  }

  private static boolean nativeAmendmentReviewsBusinessField(JsonNode amendment) {
    var paths = amendment.path("changes").fieldNames();
    while (paths.hasNext()) if (!paths.next().contains("/evidence/")) return true;
    for (String field : List.of("fieldPath", "field")) {
      String path = amendment.path(field).asText();
      if (!path.isBlank() && !path.contains("/evidence/") && !path.equals("evidence")) return true;
    }
    return false;
  }

  /** Display adapter only. The formal Reader has already regenerated and compared this pool. */
  static ObjectNode projectSavedReferenceCore(ObjectNode parentView, ObjectNode correctRequest,
      ObjectNode correctResponse, ObjectNode checkRequest, ObjectNode checkResponse, ObjectNode acceptance) {
    if (acceptance == null) throw invalid("SCOPED_ACCEPTANCE_REQUIRED");
    requireFields(acceptance, Set.of("schemaVersion", "selection", "targetRecordRef", "parentCatalogSha256",
        "currentValueSha256", "candidateAfterSha256", "coreSha256", "correctRequestSha256",
        "checkRequestSha256", "author", "acceptedAt", "authorizationRef", "excludedFacets"));
    if (!"ontology-saved-reference-core-acceptance".equals(text(acceptance, "schemaVersion"))
        || !"FIELD_REFERENCE_CORE".equals(text(acceptance, "selection"))) throw invalid("SCOPED_ACCEPTANCE_REQUIRED");
    ArrayNode excluded = N.arrayNode();
    List.of("actions", "cardinality", "conditions", "lifecycle", "optionality", "results", "wholeRecord").forEach(excluded::add);
    if (!excluded.equals(acceptance.path("excludedFacets"))) throw invalid("SCOPED_ACCEPTANCE_SCOPE");
    ObjectNode input = object(correctRequest, "input"), checkInput = object(checkRequest, "input");
    ObjectNode task = object(input, "correctionTask");
    String target = text(task, "targetRef"), scope = text(input, "scopeRef");
    if (!target.equals(text(acceptance, "targetRecordRef")) || !"FIELD_REFERENCE".equals(text(task, "factKind"))
        || !"/records/0/value/carrier".equals(text(task, "carrierPath"))
        || !"FIELD_HOLDER".equals(task.at("/roleRule/from").asText())
        || !"REFERENCED_OBJECT".equals(task.at("/roleRule/to").asText())
        || !"field-reference-role-correction-experiment".equals(text(correctResponse, "schemaVersion"))
        || !"PROPOSE_REPAIR".equals(text(correctResponse, "decision"))
        || !"field-reference-role-correction-check-experiment".equals(text(checkResponse, "schemaVersion"))
        || !"ACCEPT".equals(text(checkResponse, "decision"))) throw invalid("SAVED_REFERENCE_CONTRACT");
    if (array(input, "records").size() != 1 || !target.equals(input.at("/records/0/recordRef").asText())
        || !"relations".equals(input.at("/records/0/category").asText())) throw invalid("SAVED_REFERENCE_TARGET");
    ObjectNode before = asObject(input.at("/records/0/value"));
    if (!"REFERENCE".equals(text(before, "relationKind")) || !"KNOWN".equals(before.at("/carrier/state").asText())
        || !hash(before).equals(text(task, "currentValueSha256"))
        || !hash(before).equals(text(acceptance, "currentValueSha256"))) throw invalid("SAVED_REFERENCE_PREIMAGE");
    for (String field : List.of("scopeRef", "records", "evidenceMaterial", "providedEvidence", "correctionTask"))
      if (!input.path(field).equals(checkInput.path(field))) throw invalid("SAVED_REFERENCE_CHECK_INPUT");
    ObjectNode roles = object(correctResponse, "roles");
    requireFields(roles, Set.of("fieldHolderKey", "referencedEntityKey"));
    ObjectNode holder = savedReferenceDefinition(input, text(roles, "fieldHolderKey"));
    ObjectNode referenced = savedReferenceDefinition(input, text(roles, "referencedEntityKey"));
    if (holder.path("nativeRef").equals(referenced.path("nativeRef"))) throw invalid("SAVED_REFERENCE_ROLES");
    ObjectNode after = before.deepCopy();
    after.set("fromEntityRef", holder.path("nativeRef").deepCopy());
    after.set("toEntityRef", referenced.path("nativeRef").deepCopy());
    String holderName = text(holder, "businessName"), referencedName = text(referenced, "businessName");
    after.put("businessName", holderName + "引用" + referencedName);
    after.put("meaning", holderName + "通过" + text(before.at("/carrier/value"), "expression") + "引用" + referencedName);
    ObjectNode byRole = object(correctResponse, "cardinalityByRole"), cardinality = N.objectNode();
    requireFields(byRole, Set.of("holder", "referenced"));
    cardinality.set("from", savedReferenceCardinality(object(byRole, "holder"), holderName));
    cardinality.set("to", savedReferenceCardinality(object(byRole, "referenced"), referencedName));
    after.set("cardinality", cardinality); after.set("limitations", strings(correctResponse, "businessUnknowns").deepCopy());
    ObjectNode diff = N.objectNode();
    for (String field : List.of("fromEntityRef", "toEntityRef", "businessName", "meaning", "cardinality", "limitations"))
      if (!before.path(field).equals(after.path(field))) {
        ObjectNode change = diff.putObject("/" + field);
        change.set("before", before.path(field).deepCopy()); change.set("after", after.path(field).deepCopy());
      }
    ObjectNode proposal = object(checkInput, "actualProposal");
    if (!correctResponse.equals(proposal.path("roleAnswer")) || !after.equals(proposal.path("currentAfterValue"))
        || !diff.equals(proposal.path("actualDiff")) || !hash(before).equals(text(proposal, "beforeSha256"))
        || !hash(after).equals(text(proposal, "afterSha256")) || !hash(after).equals(text(acceptance, "candidateAfterSha256")))
      throw invalid("SAVED_REFERENCE_AFTERIMAGE");
    ObjectNode core = N.objectNode().put("targetRecordRef", target).put("scopeRef", scope).put("relationKind", "REFERENCE");
    core.set("fieldHolderRef", holder.path("nativeRef").deepCopy());
    core.set("referencedEntityRef", referenced.path("nativeRef").deepCopy());
    core.set("carrier", before.path("carrier").deepCopy()); core.put("direction", "FIELD_HOLDER_TO_REFERENCED");
    if (!hash(core).equals(text(acceptance, "coreSha256")) || !hash(correctRequest).equals(text(acceptance, "correctRequestSha256"))
        || !hash(checkRequest).equals(text(acceptance, "checkRequestSha256"))) throw invalid("SCOPED_ACCEPTANCE_DRIFT");
    ObjectNode entry = index(array(parentView, "recordPool"), "recordRef").get(target);
    if (entry == null || !hash(before).equals(text(entry, "revisionSha256"))) throw invalid("SAVED_REFERENCE_PARENT");
    ObjectNode original = N.objectNode();
    for (JsonNode field : strings(entry, "nativeFieldNames")) {
      if (!entry.path("value").has(field.asText()) || original.has(field.asText())) throw invalid("SAVED_REFERENCE_PARENT");
      original.set(field.asText(), entry.path("value").path(field.asText()).deepCopy());
    }
    if (!original.equals(before)) throw invalid("SAVED_REFERENCE_PARENT");
    for (JsonNode member : array(parentView, "effectiveMembership"))
      if (target.equals(member.path("recordRef").asText())) throw invalid("SAVED_REFERENCE_WHOLE_EFFECTIVE_CONFLICT");
    boolean candidate = false;
    for (JsonNode member : array(parentView, "candidateMembership")) if (target.equals(member.path("recordRef").asText())) {
      if (candidate || !hash(before).equals(text(member, "revisionSha256"))) throw invalid("SAVED_REFERENCE_PARENT");
      candidate = true;
    }
    if (!candidate || parentView.has("acceptedReferenceCores") || parentView.has("candidateSourceIndex")) throw invalid("SAVED_REFERENCE_PARENT");
    ObjectNode result = parentView.deepCopy(); result.put("schemaVersion", "ontology-saved-reference-core-view");
    result.putArray("acceptedReferenceCores").add(core.deepCopy().put("coreSha256", hash(core))
        .put("adoptionState", "ADOPTED").put("cardinalityState", "NOT_ADOPTED"));
    ObjectNode index = result.putArray("candidateSourceIndex").addObject().put("targetRecordRef", target)
        .put("currentValueSha256", hash(before)).put("candidateAfterSha256", hash(after))
        .put("cardinalityState", "NOT_ADOPTED").put("cardinalityReviewState", "SCOPE_UNRESOLVED");
    ArrayNode origins = index.putArray("cardinalitySources");
    origins.addObject().put("origin", "CURRENT").put("pointer", "/input/records/0/value/cardinality").put("sha256", hash(before.path("cardinality")));
    origins.addObject().put("origin", "CORRECT_RESPONSE").put("pointer", "/cardinalityByRole").put("sha256", hash(byRole));
    origins.addObject().put("origin", "CHECK_REQUEST").put("pointer", "/input/actualProposal/currentAfterValue/cardinality").put("sha256", hash(cardinality));
    return result;
  }

  /** A partial value is readable only after the saved capture and current parent are authenticated. */
  public static ObjectNode acceptedReferenceCore(ObjectNode view, String targetRecordRef) {
    if (!Set.of("ontology-saved-reference-core-view",NATIVE_CONTINUATION_VIEW).contains(view.path("schemaVersion").asText()))
      throw invalid("SAVED_REFERENCE_VIEW_REQUIRED");
    ObjectNode found = null;
    for (JsonNode value : array(view, "acceptedReferenceCores")) {
      if (targetRecordRef.equals(value.path("targetRecordRef").asText())) {
        if (found != null || !"ADOPTED".equals(value.path("adoptionState").asText())
            || !"NOT_ADOPTED".equals(value.path("cardinalityState").asText())) throw invalid("SAVED_REFERENCE_MEMBERSHIP");
        found = asObject(value);
      }
    }
    if (found == null) throw invalid("SAVED_REFERENCE_NOT_FOUND");
    return found.deepCopy();
  }

  /** Pure projection only. This function cannot issue an adoption or source capability. */
  static ObjectNode projectNativeContinuation(ObjectNode nativeProjection,ObjectNode retained) {
    if(!"ontology-issue-guided-business-view".equals(nativeProjection.path("schemaVersion").asText())
        || !Set.of("ontology-saved-reference-core-view",NATIVE_CONTINUATION_VIEW,NATIVE_RELATION_SET_CONTINUATION_VIEW).contains(retained.path("schemaVersion").asText())
        || array(retained,"acceptedReferenceCores").size()!=1 || array(retained,"candidateSourceIndex").size()!=1)
      throw invalid("NATIVE_CONTINUATION_FORMAT");
    ObjectNode core=asObject(retained.path("acceptedReferenceCores").get(0));
    requireFields(core,Set.of("targetRecordRef","scopeRef","relationKind","fieldHolderRef","referencedEntityRef",
        "carrier","direction","coreSha256","adoptionState","cardinalityState"));
    ObjectNode body=core.deepCopy();body.remove(List.of("coreSha256","adoptionState","cardinalityState"));
    if(!hash(body).equals(text(core,"coreSha256")) || !"REFERENCE".equals(text(core,"relationKind"))
        || !"FIELD_HOLDER_TO_REFERENCED".equals(text(core,"direction")))throw invalid("NATIVE_CONTINUATION_CORE_DRIFT");
    acceptedReferenceCore(retained,text(core,"targetRecordRef"));
    JsonNode quantity=retained.path("candidateSourceIndex").get(0);
    if(!core.path("targetRecordRef").equals(quantity.path("targetRecordRef"))
        || !"NOT_ADOPTED".equals(quantity.path("cardinalityState").asText())
        || !"SCOPE_UNRESOLVED".equals(quantity.path("cardinalityReviewState").asText())
        || !quantity.path("cardinalitySources").isArray() || quantity.path("cardinalitySources").size()!=3)
      throw invalid("NATIVE_CONTINUATION_QUANTITY_DRIFT");
    for(JsonNode member:nativeProjection.path("effectiveMembership"))
      if(core.path("targetRecordRef").equals(member.path("recordRef")))throw invalid("NATIVE_CONTINUATION_WHOLE_CONFLICT");
    ObjectNode result=N.objectNode().put("schemaVersion",hasAdoptedRelationSet(nativeProjection)?NATIVE_RELATION_SET_CONTINUATION_VIEW:NATIVE_CONTINUATION_VIEW);
    result.set("nativeProjection",nativeProjection.deepCopy());
    result.set("acceptedReferenceCores",retained.path("acceptedReferenceCores").deepCopy());
    result.set("candidateSourceIndex",retained.path("candidateSourceIndex").deepCopy());
    if(retained.has("retainedCoreBinding"))result.set("retainedCoreBinding",retained.path("retainedCoreBinding").deepCopy());
    return result;
  }

  public static final String CUMULATIVE_NATIVE_RECIPE = "issue-guided-cumulative-native-reviews";
  public static final String CUMULATIVE_NATIVE_VIEW = "ontology-cumulative-reviewed-business-view";

  /** Two independently verified publications are consumed once; saved model answers are never reissued. */
  public static VerifiedCumulativeNative openCumulativeNative(VerifiedNativeReviews source,
      OntologyArtifactReader sourceReader, OntologyArtifactReader.VerifiedCatalogRead sourcePublished,
      AnalysisRunId sourceRun, AnalysisRunOutput sourceOutput, ArtifactReference sourceConfiguration,
      OntologyArtifactReader businessReader, OntologyArtifactReader.VerifiedCatalogRead businessPublished,
      AnalysisRunId businessRun, AnalysisRunOutput businessOutput, ArtifactReference businessConfiguration,
      List<String> selectedRecordRefs) {
    if (source == null || sourceReader == null || sourcePublished == null || businessReader == null
        || businessPublished == null || sourceRun == null || businessRun == null || sourceRun.equals(businessRun)
        || sourceConfiguration == null || businessConfiguration == null || selectedRecordRefs == null
        || selectedRecordRefs.isEmpty() || source.authenticatedCorrectionSessions.isEmpty()
        || !sourceRun.value().equals(source.binding.path("evidenceRunId").asText()))
      throw invalid("CUMULATIVE_NATIVE_AUTHORITY_REQUIRED");
    ArtifactReference sourceRef = sourcePublished.reference(), parentRef = businessPublished.reference();
    ObjectNode sourceCatalog = continuationParent(source, sourceReader, sourcePublished, sourceRun, sourceOutput,
        sourceConfiguration, sourceRef.sha256().value());
    requireCurrentPublishedBinding(source.binding, object(sourceCatalog, "nativeReviewBinding"), sourceConfiguration);
    ObjectNode nativeView = source.derivedView();
    if (!nativeView.equals(sourceCatalog.path("derivedView"))) throw invalid("CUMULATIVE_NATIVE_SOURCE_VIEW_DRIFT");
    ObjectNode parentCatalog = continuationParent(source, businessReader, businessPublished, businessRun, businessOutput,
        businessConfiguration, parentRef.sha256().value());
    if (!isNativeContinuationPublication(parentCatalog.path("recipeVersion").asText(), parentCatalog.at("/derivedView/schemaVersion").asText())
        || !parentCatalog.at("/nativeReviewBinding/privateInputRef").equals(OntologyPublicationSupport.metadataNode(businessConfiguration)))
      throw invalid("CUMULATIVE_NATIVE_PARENT_CONFIGURATION_DIFFERS");
    ObjectNode retained = object(parentCatalog, "derivedView");
    ObjectNode result = projectCumulativeNative(retained, nativeView, selectedRecordRefs);
    Map<String, ObjectNode> slices = new LinkedHashMap<>();
    for (JsonNode session : source.authenticatedCorrectionSessions) {
      ArrayNode readings = array(session, "readings");
      if (readings.size() % 2 != 0) throw invalid("CUMULATIVE_NATIVE_PAIR_INCOMPLETE");
      for (int i = 0; i < readings.size(); i += 2) {
        ObjectNode proposal = asObject(readings.get(i));
        JsonNode policy = proposal.at("/outcome/metadata/sourceMap/nativeRepairPolicy");
        String ref = policy.path("recordRef").asText();
        if (!selectedRecordRefs.contains(ref)) continue;
        ObjectNode wire = asObject(policy);
        if (!currentDefinition(source, ref).equals(sourceValueFromPair(proposal, wire)))
          throw invalid("CUMULATIVE_NATIVE_CURRENT_PREIMAGE_DRIFT");
        ObjectNode slice = sourceDirectionSlice(wire, proposal, asObject(readings.get(i + 1)));
        for (String endpoint : List.of("fromEntityRef", "toEntityRef"))
          requireCumulativeEndpoint(retained, nativeView, asObject(slice.path(endpoint)));
        if (slices.putIfAbsent(ref, slice) != null) throw invalid("CUMULATIVE_NATIVE_MULTIPLE_ACCEPTED_PAIRS");
      }
    }
    if (!slices.keySet().equals(new LinkedHashSet<>(selectedRecordRefs))) throw invalid("CUMULATIVE_NATIVE_SLICE_COVERAGE");
    ArrayNode adopted = array(result, "acceptedRelationSlices");
    for (String ref : selectedRecordRefs) adopted.add(slices.get(ref));
    ObjectNode binding = N.objectNode().put("schemaVersion", "ontology-cumulative-native-review-binding")
        .put("recipeVersion", CUMULATIVE_NATIVE_RECIPE).put("derivedViewSha256", hash(result))
        .put("newModelStarts", 0);
    binding.set("sourceBasis", OntologyPublicationSupport.metadataNode(source.handoff.basis()));
    binding.set("cumulativeBusinessParent", cumulativeSourceBinding(businessRun, businessOutput, businessConfiguration, parentRef, parentCatalog));
    binding.set("nativeReviewSource", cumulativeSourceBinding(sourceRun, sourceOutput, sourceConfiguration, sourceRef, sourceCatalog));
    ArrayNode selected = binding.putArray("selectedRecordRefs"); selectedRecordRefs.forEach(selected::add);
    return new VerifiedCumulativeNative(source, result, binding, List.of(parentRef, businessConfiguration, sourceRef, sourceConfiguration));
  }

  private static ObjectNode sourceValueFromPair(ObjectNode proposal, ObjectNode wire) {
    ObjectNode input = asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(object(proposal, "outcome"), "request"), "inputBase64"))));
    ObjectNode found = null;
    for (JsonNode record : input.path("records")) if (wire.path("recordRef").equals(record.path("recordRef"))) {
      if (found != null) throw invalid("CUMULATIVE_NATIVE_TARGET_AMBIGUOUS"); found = object(asObject(record), "value");
    }
    if (found == null) throw invalid("CUMULATIVE_NATIVE_TARGET_MISSING"); return found;
  }

  private static void requireCumulativeEndpoint(ObjectNode retained, ObjectNode nativeView, ObjectNode endpoint) {
    ObjectNode parent = object(retained, "nativeProjection");
    ObjectNode oldOrigin = null, newOrigin = null;
    for (JsonNode row : parent.path("origins")) if (endpoint.equals(row.path("nativeRef"))) {
      if (oldOrigin != null) throw invalid("CUMULATIVE_NATIVE_ENDPOINT_AMBIGUOUS"); oldOrigin = asObject(row);
    }
    for (JsonNode row : nativeView.path("origins")) if (endpoint.equals(row.path("nativeRef"))) {
      if (newOrigin != null) throw invalid("CUMULATIVE_NATIVE_ENDPOINT_AMBIGUOUS"); newOrigin = asObject(row);
    }
    if (oldOrigin == null || newOrigin == null || !oldOrigin.path("recordRef").equals(newOrigin.path("recordRef"))
        || !oldOrigin.path("nativeValueSha256").equals(newOrigin.path("nativeValueSha256")))
      throw invalid("CUMULATIVE_NATIVE_ENDPOINT_CORRESPONDENCE_MISSING");
    String ref = text(oldOrigin, "recordRef");
    ObjectNode row = index(array(parent, "recordPool"), "recordRef").get(ref), current = N.objectNode();
    if (row == null) throw invalid("CUMULATIVE_NATIVE_ENDPOINT_CURRENT_VALUE_MISSING");
    for (JsonNode field : strings(row, "nativeFieldNames")) {
      String name = field.asText();
      if (current.has(name) || !row.path("value").has(name)) throw invalid("CUMULATIVE_NATIVE_ENDPOINT_CURRENT_VALUE_INVALID");
      current.set(name, row.path("value").path(name));
    }
    if (!hash(current).equals(row.path("revisionSha256").asText())
        || !hash(current).equals(oldOrigin.path("nativeValueSha256").asText()))
      throw invalid("CUMULATIVE_NATIVE_ENDPOINT_CURRENT_VALUE_DIFFERS");
  }

  private static ObjectNode cumulativeSourceBinding(AnalysisRunId run, AnalysisRunOutput output,
      ArtifactReference configuration, ArtifactReference catalogRef, ObjectNode catalog) {
    ObjectNode proof = N.objectNode().put("sourceRun", run.value()).put("catalogSha256", catalogRef.sha256().value())
        .put("derivedViewSha256", hash(catalog.path("derivedView")));
    proof.set("catalogRef", OntologyPublicationSupport.metadataNode(catalogRef));
    proof.set("privateInputRef", OntologyPublicationSupport.metadataNode(configuration));
    proof.set("checkpoint", OntologyPublicationSupport.metadataNode(output.ontologyOutput().catalogCheckpoint()));
    return proof;
  }

  /** Issued only after both published owners and the finite accepted fields have been authenticated. */
  public static final class VerifiedCumulativeNative {
    private final VerifiedNativeReviews source;
    private final ObjectNode view, binding;
    private final List<ArtifactReference> sources;
    private VerifiedCumulativeNative(VerifiedNativeReviews source, ObjectNode view, ObjectNode binding,
        List<ArtifactReference> sources) {
      this.source = source; this.view = view; this.binding = binding; this.sources = List.copyOf(sources);
    }
    public String producerVersion() { return OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER; }
    public String recipeVersion() { return CUMULATIVE_NATIVE_RECIPE; }
    public ObjectNode binding() { return binding.deepCopy(); }
    public ObjectNode derivedView() { return view.deepCopy(); }
    public List<ArtifactReference> upstream(ArtifactReference privateInput) {
      Map<String, ArtifactReference> refs = new java.util.TreeMap<>();
      for (ArtifactReference ref : source.upstream(privateInput)) refs.put(ref.artifactId().value(), ref);
      for (ArtifactReference ref : sources) {
        ArtifactReference previous = refs.putIfAbsent(ref.artifactId().value(), ref);
        if (previous != null && !previous.equals(ref)) throw invalid("CUMULATIVE_NATIVE_SOURCE_CONFLICT");
      }
      return List.copyOf(refs.values());
    }
    public OntologyRunOutput outputFor(ModulePublicationReference checkpoint) {
      OntologyRunOutput original = source.outputFor(checkpoint);
      return new OntologyRunOutput(original.kind(), null, checkpoint, original.evidencePublication(), original.sourceBasis(),
          original.manifestFingerprint(), true, false, false,
          view.path("acceptedRelationSlices").isEmpty() ? "CANDIDATE_UNREVIEWED" : "PARTIAL_SUPPORTED");
    }
  }

  /** Same five-file family; new recipe keeps the prior publication and the new source independently bound. */
  public static Map<String, JsonNode> documentsCumulativeNative(AnalysisRunId run,
      VerifiedCumulativeNative verified, ArtifactReference privateInput) {
    if (run == null || verified == null || privateInput == null) throw invalid("CUMULATIVE_NATIVE_AUTHORITY_REQUIRED");
    Map<String, JsonNode> result = new LinkedHashMap<>(documentsNativeFirstReadingReviews(run, verified.source, privateInput));
    ObjectNode binding = verified.binding(); binding.set("privateInputRef", OntologyPublicationSupport.metadataNode(privateInput));
    ObjectNode catalog = asObject(result.get(OntologyCatalogPublisher.CATALOG_FILE));
    catalog.put("recipeVersion", CUMULATIVE_NATIVE_RECIPE);
    catalog.set("nativeReviewBinding", binding); catalog.set("derivedView", verified.derivedView());
    ObjectNode coverage = asObject(result.get(OntologyCatalogPublisher.COVERAGE_FILE));
    coverage.put("catalogSha256", hash(catalog));
    object(coverage, "execution").put("newModelStarts", 0).put("modelStarts", 0).put("startAttempts", 0).put("unknownStarts", 0)
        .put("acceptedRelationSliceCount", verified.view.path("acceptedRelationSlices").size()).put("wholeMemberAdoptions", 0);
    ObjectNode admission = asObject(result.get(OntologyCatalogPublisher.ADMISSION_FILE));
    admission.put("catalogSha256", hash(catalog)).put("coverageSha256", hash(coverage));
    for (String file : List.of(OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.SOURCE_MAP_FILE))
      for (JsonNode row : result.get(file)) if (row.has("binding")) ((ObjectNode) row).set("binding", binding.deepCopy());
    for (JsonNode row : result.get(OntologyCatalogPublisher.SOURCE_MAP_FILE))
      if ("NATIVE_REVIEW_SOURCES".equals(row.path("recordKind").asText())) {
        ((ObjectNode) row).set("inheritedBusinessSources", binding.path("cumulativeBusinessParent").deepCopy());
        ((ObjectNode) row).set("acceptedRelationSlices", verified.view.path("acceptedRelationSlices").deepCopy());
      }
    return java.util.Collections.unmodifiableMap(result);
  }

  /** Pure cumulative projection; selected new rows remain candidates and confer no authority. */
  static ObjectNode projectCumulativeNative(
      ObjectNode inheritedBusinessView, ObjectNode newNativeView, List<String> selectedRecordRefs) {
    if (inheritedBusinessView == null || newNativeView == null || selectedRecordRefs == null
        || selectedRecordRefs.isEmpty()
        || !Set.of(NATIVE_CONTINUATION_VIEW, NATIVE_RELATION_SET_CONTINUATION_VIEW)
            .contains(inheritedBusinessView.path("schemaVersion").asText())
        || !"ontology-issue-guided-business-view".equals(newNativeView.path("schemaVersion").asText()))
      throw invalid("CUMULATIVE_NATIVE_FORMAT");
    ObjectNode inheritedNative = object(inheritedBusinessView, "nativeProjection");
    if (!"ontology-issue-guided-business-view".equals(inheritedNative.path("schemaVersion").asText()))
      throw invalid("CUMULATIVE_NATIVE_FORMAT");
    Set<String> inheritedRefs = new HashSet<>();
    for (String field : List.of("recordPool", "origins"))
      for (JsonNode row : array(inheritedNative, field)) inheritedRefs.add(text(asObject(row), "recordRef"));
    for (JsonNode row : array(inheritedBusinessView, "acceptedReferenceCores"))
      inheritedRefs.add(text(asObject(row), "targetRecordRef"));
    for (JsonNode row : array(inheritedBusinessView, "candidateSourceIndex"))
      inheritedRefs.add(text(asObject(row), "targetRecordRef"));
    Map<String, ObjectNode> pool = new LinkedHashMap<>();
    for (JsonNode row : array(newNativeView, "recordPool")) {
      ObjectNode record = asObject(row);
      if (pool.putIfAbsent(text(record, "recordRef"), record) != null)
        throw invalid("CUMULATIVE_NATIVE_DUPLICATE_RECORD");
    }
    Set<String> selected = new LinkedHashSet<>();
    for (String ref : selectedRecordRefs)
      if (ref == null || ref.isBlank() || !selected.add(ref) || inheritedRefs.contains(ref) || !pool.containsKey(ref))
        throw invalid("CUMULATIVE_NATIVE_SELECTION");
    ObjectNode result = N.objectNode().put("schemaVersion", "ontology-cumulative-reviewed-business-view");
    result.set("inheritedBusinessView", inheritedBusinessView.deepCopy());
    ArrayNode supplemental = result.putArray("supplementalSourceRecords");
    for (String ref : selected)
      supplemental.addObject().put("disposition", "CANDIDATE").set("record", pool.get(ref).deepCopy());
    result.putArray("acceptedRelationSlices");
    return result;
  }

  /** Identity/role protection only; unrelated endpoint behavior is not recursively certified. */
  static boolean retainedReferenceCoreImpact(ObjectNode retained,ObjectNode nativeProjection,String ref,
      ObjectNode before,ObjectNode after) {
    if(before.equals(after))return false;
    for(JsonNode core:retained.path("acceptedReferenceCores")) {
      if(ref.equals(core.path("targetRecordRef").asText()))return true;
      for(JsonNode origin:nativeProjection.path("origins"))if(ref.equals(origin.path("recordRef").asText())
          && (origin.path("nativeRef").equals(core.path("fieldHolderRef")) || origin.path("nativeRef").equals(core.path("referencedEntityRef"))))
        for(String field:List.of("businessName","name","meaning","businessMeaning","identity","scope","discriminator","discriminators"))
          if(!before.path(field).equals(after.path(field)))return true;
    }
    return false;
  }

  private static final class RetainedReferenceProtection {
    private final ObjectNode retained, identities;
    private RetainedReferenceProtection(ObjectNode retained,ObjectNode nativeProjection) {
      this.retained=N.objectNode();this.retained.set("acceptedReferenceCores",retained.path("acceptedReferenceCores").deepCopy());
      identities=N.objectNode();ArrayNode origins=identities.putArray("origins");
      for(JsonNode origin:nativeProjection.path("origins"))for(JsonNode core:retained.path("acceptedReferenceCores"))
        if(origin.path("nativeRef").equals(core.path("fieldHolderRef")) || origin.path("nativeRef").equals(core.path("referencedEntityRef")))
          origins.add(origin.deepCopy());
      if(origins.size()!=2)throw invalid("NATIVE_CONTINUATION_IDENTITY_UNAVAILABLE");
    }
    private boolean impacts(String ref,ObjectNode before,ObjectNode after) {
      return retainedReferenceCoreImpact(retained,identities,ref,before,after);
    }
    private boolean protects(String ref) {
      for(JsonNode core:retained.path("acceptedReferenceCores"))if(ref.equals(core.path("targetRecordRef").asText()))return true;
      for(JsonNode origin:identities.path("origins"))if(ref.equals(origin.path("recordRef").asText()))return true;
      return false;
    }
  }

  /** An operation-local native component plus a finite, independently authenticated retained facet. */
  public static final class VerifiedNativeContinuation {
    private final VerifiedNativeReviews nativeComponent;
    private final ObjectNode retained, originBinding, sourceProof;
    private final List<ArtifactReference> sources;
    private final RetainedReferenceProtection protection;
    private VerifiedNativeContinuation(VerifiedNativeReviews component,ObjectNode retained,ObjectNode originBinding,
        ObjectNode proof,List<ArtifactReference> sources) {
      this.retained=retained.deepCopy();this.originBinding=originBinding.deepCopy();this.sourceProof=proof.deepCopy();
      this.sources=List.copyOf(sources);this.protection=new RetainedReferenceProtection(retained,component.derivedView());
      nativeComponent=new VerifiedNativeReviews(component.handoff,component.view,component.scopePlan,component.report,
          component.binding,component.original,component.graph,component.goalsSha256,component.correctionSeeds,protection);
    }
    public VerifiedNativeReviews nativeComponent() {return nativeComponent;}
    public ObjectNode sourceProof() {return sourceProof.deepCopy();}
    public ObjectNode binding() {
      ObjectNode result=N.objectNode().put("schemaVersion","ontology-native-retained-reference-core-binding")
          .put("nativeViewSha256",hash(nativeComponent.derivedView())).put("nativeBindingSha256",hash(nativeComponent.binding))
          .put("retainedCoreSha256",hash(retained)).put("originBindingSha256",hash(originBinding));
      result.set("originBinding",originBinding.deepCopy());result.set("directParent",sourceProof.deepCopy());return result;
    }
    public ObjectNode derivedView() {
      ObjectNode result=projectNativeContinuation(nativeComponent.derivedView(),retained);result.set("retainedCoreBinding",binding());return result;
    }
    /** Only ordinary current CORRECT is supported; new READ/extension modes are not implied. */
    public NativeCurrentCorrectionContext currentCorrections(ArrayNode goals,String representation,
        boolean repairMissingMeasures,String readingRepresentation) {
      for(JsonNode goal:goals) {
        JsonNode map=goal.path("sourceMap");
        if(map.has("nativeCurrentReview") || map.has("nativeSavedCorrectionRechecks") || map.has("nativeMemberWholePriorBatch")
            || map.has("existingClaimAuthority"))throw invalid("NATIVE_CONTINUATION_MODE_UNSUPPORTED");
      }
      return nativeComponent.prepareCurrentCorrections(goals,representation,repairMissingMeasures,readingRepresentation,sourceProof.deepCopy());
    }
    public VerifiedNativeContinuation withNativeResult(VerifiedNativeReviews next) {
      if(next==null || next.handoff!=nativeComponent.handoff || next.graph!=nativeComponent.graph
          || next.retainedProtection!=protection || !sourceProof.equals(next.binding.path("priorNativeReview")))
        throw invalid("NATIVE_CONTINUATION_RESULT_AUTHORITY");
      for(JsonNode row:nativeComponent.handoff.directory().path("records")) {
        String ref=text(row,"recordRef");if(!protection.protects(ref))continue;
        ObjectNode before=currentDefinition(nativeComponent,ref),after=currentDefinition(next,ref);
        if(protection.impacts(ref,before,after))throw invalid("RETAINED_CORE_IMPACT_NOT_REVIEWED");
      }
      return new VerifiedNativeContinuation(next,retained,originBinding,sourceProof,sources);
    }
    public List<ArtifactReference> upstream(ArtifactReference privateInput) {
      Set<ArtifactReference> refs=new LinkedHashSet<>(nativeComponent.upstream(privateInput));refs.addAll(sources);
      for(String field:List.of("catalogRef","privateInputRef"))refs.add(artifactReference(object(sourceProof,field)));
      return refs.stream().sorted(java.util.Comparator.comparing((ArtifactReference ref)->ref.artifactId().value())
          .thenComparing(ref->ref.sha256().value())).toList();
    }
    public OntologyRunOutput outputFor(ModulePublicationReference checkpoint) {
      OntologyRunOutput nativeOutput=nativeComponent.outputFor(checkpoint);
      return new OntologyRunOutput(nativeOutput.kind(),null,checkpoint,nativeOutput.evidencePublication(),nativeOutput.sourceBasis(),
          nativeOutput.manifestFingerprint(),nativeOutput.executionComplete(),nativeOutput.contractComplete(),false,nativeOutput.semanticReviewState());
    }
  }

  private static ObjectNode currentDefinition(VerifiedNativeReviews component,String ref) {
    JsonNode current=component.view.at("/nativeCorrections/currentDefinitions").path(ref);
    if(current.isObject())return asObject(current);
    for(JsonNode row:component.handoff.directory().path("records"))if(ref.equals(row.path("recordRef").asText()))return object(asObject(row),"nativeValue");
    throw invalid("NATIVE_CONTINUATION_DEFINITION_UNAVAILABLE");
  }
  private static ArtifactReference artifactReference(ObjectNode node) {
    return new ArtifactReference(ArtifactId.parse(node.at("/artifactId/value").asText()),Sha256Digest.parse(node.at("/sha256/value").asText()));
  }
  private static ObjectNode continuationParent(VerifiedNativeReviews component,OntologyArtifactReader reader,
      OntologyArtifactReader.VerifiedCatalogRead published,AnalysisRunId run,AnalysisRunOutput output,
      ArtifactReference configuration,String expectedSha) {
    if(component==null || !component.issueGuided() || reader==null || published==null || run==null || output==null
        || output.ontologyOutput()==null || configuration==null || !published.reference().sha256().value().equals(expectedSha)
        || !component.handoff.basis().equals(output.selectedSourceBasis()))throw invalid("NATIVE_CONTINUATION_AUTHORITY");
    ObjectNode catalog=published.consume(reader,run,output,expectedSha);
    if(!catalog.path("sourceBasis").equals(OntologyPublicationSupport.metadataNode(component.handoff.basis())))
      throw invalid("NATIVE_CONTINUATION_SOURCE_DIFFERS");
    return catalog;
  }
  private static ObjectNode continuationProof(VerifiedNativeReviews component,ArtifactReference catalogRef,
      AnalysisRunId run,AnalysisRunOutput output,ArtifactReference configuration,ObjectNode catalog,ObjectNode originBinding) {
    ObjectNode proof=N.objectNode().put("schemaVersion","ontology-authenticated-native-continuation-source")
        .put("sourceRun",run.value()).put("viewSha256",hash(catalog.path("derivedView")))
        .put("bindingSha256",hash(originBinding)).put("reportSha256",hash(component.report));
    proof.set("catalogRef",OntologyPublicationSupport.metadataNode(catalogRef));
    proof.set("privateInputRef",OntologyPublicationSupport.metadataNode(configuration));
    proof.set("checkpoint",OntologyPublicationSupport.metadataNode(output.ontologyOutput().catalogCheckpoint()));
    proof.putObject("nativeComponent").put("viewSha256",hash(component.derivedView())).put("bindingSha256",hash(component.binding))
        .put("reportSha256",hash(component.report));return proof;
  }

  public static VerifiedNativeContinuation openNativeContinuation(VerifiedNativeReviews component,VerifiedSavedReferenceCore saved,
      OntologyArtifactReader reader,OntologyArtifactReader.VerifiedCatalogRead published,AnalysisRunId run,AnalysisRunOutput output,
      ArtifactReference configuration,String expectedSha) {
    if(saved==null)throw invalid("NATIVE_CONTINUATION_AUTHORITY");
    ObjectNode catalog=continuationParent(component,reader,published,run,output,configuration,expectedSha);
    requireCurrentPublishedBinding(saved.binding,object(catalog,"savedReferenceCoreBinding"),configuration);
    ObjectNode originalNativeBinding=object(saved.catalog,"nativeReviewBinding").deepCopy();originalNativeBinding.remove("privateInputRef");
    if(!"saved-field-reference-core-adoption".equals(catalog.path("recipeVersion").asText())
        || !catalog.path("derivedView").equals(saved.view) || !component.derivedView().equals(saved.catalog.path("derivedView"))
        || !component.binding.equals(originalNativeBinding))throw invalid("NATIVE_CONTINUATION_PARENT_DIFFERS");
    ObjectNode retained=retainedFacet(saved.view);projectNativeContinuation(component.derivedView(),retained);
    return new VerifiedNativeContinuation(component,retained,saved.binding,
        continuationProof(component,published.reference(),run,output,configuration,catalog,saved.binding),saved.upstream(configuration));
  }

  public static VerifiedNativeContinuation openNativeContinuation(VerifiedNativeReviews component,VerifiedNativeContinuation prior,
      OntologyArtifactReader reader,OntologyArtifactReader.VerifiedCatalogRead published,AnalysisRunId run,AnalysisRunOutput output,
      ArtifactReference configuration,String expectedSha) {
    if(prior==null)throw invalid("NATIVE_CONTINUATION_AUTHORITY");
    ObjectNode catalog=continuationParent(component,reader,published,run,output,configuration,expectedSha);
    requireCurrentPublishedBinding(component.binding,object(catalog,"nativeReviewBinding"),configuration);
    if(!isNativeContinuationPublication(catalog.path("recipeVersion").asText(),catalog.at("/derivedView/schemaVersion").asText())
        || !catalog.path("derivedView").equals(prior.derivedView()) || component.handoff!=prior.nativeComponent.handoff
        || !component.binding.equals(prior.nativeComponent.binding) || !component.derivedView().equals(prior.nativeComponent.derivedView()))
      throw invalid("NATIVE_CONTINUATION_PARENT_DIFFERS");
    return new VerifiedNativeContinuation(component,prior.retained,prior.originBinding,
        continuationProof(component,published.reference(),run,output,configuration,catalog,prior.originBinding),prior.sources);
  }

  private static ObjectNode retainedFacet(ObjectNode view) {
    ObjectNode retained=N.objectNode().put("schemaVersion",NATIVE_CONTINUATION_VIEW);
    for(String field:List.of("acceptedReferenceCores","candidateSourceIndex"))retained.set(field,view.path(field).deepCopy());
    return retained;
  }

  public static Map<String,JsonNode> documentsNativeContinuation(AnalysisRunId run,VerifiedNativeContinuation verified,ArtifactReference privateInput) {
    if(verified==null)throw invalid("NATIVE_CONTINUATION_AUTHORITY");
    Map<String,JsonNode> documents=new LinkedHashMap<>(documentsNativeFirstReadingReviews(run,verified.nativeComponent,privateInput));
    ObjectNode catalog=asObject(documents.get(OntologyCatalogPublisher.CATALOG_FILE));
    ObjectNode actualView=verified.derivedView();
    catalog.put("recipeVersion",NATIVE_RELATION_SET_CONTINUATION_VIEW.equals(actualView.path("schemaVersion").asText())?NATIVE_RELATION_SET_CONTINUATION_RECIPE:NATIVE_CONTINUATION_RECIPE).set("derivedView",actualView);
    ObjectNode coverage=asObject(documents.get(OntologyCatalogPublisher.COVERAGE_FILE));coverage.put("catalogSha256",hash(catalog));
    object(coverage,"membership").put("acceptedReferenceCoreCount",verified.retained.path("acceptedReferenceCores").size())
        .put("unadoptedCardinalityCount",verified.retained.path("candidateSourceIndex").size());
    ObjectNode admission=asObject(documents.get(OntologyCatalogPublisher.ADMISSION_FILE));
    admission.put("catalogSha256",hash(catalog)).put("coverageSha256",hash(coverage));
    for(String file:List.of(OntologyCatalogPublisher.REFINEMENT_FILE,OntologyCatalogPublisher.SOURCE_MAP_FILE)) {
      ArrayNode rows=(ArrayNode)documents.get(file);ObjectNode row=nativeReviewHeader(file.equals(OntologyCatalogPublisher.REFINEMENT_FILE)?"log":"source-map",
          file.equals(OntologyCatalogPublisher.REFINEMENT_FILE)?OntologyCatalogPublisher.REFINEMENT_TYPE:OntologyCatalogPublisher.SOURCE_MAP_TYPE,true)
          .put("recordKind","RETAINED_REFERENCE_CORE").put("publicationRunId",run.value()).put("newBusinessAdoption",false);
      row.set("binding",verified.binding());row.set("acceptedReferenceCores",verified.retained.path("acceptedReferenceCores").deepCopy());
      row.set("candidateSourceIndex",verified.retained.path("candidateSourceIndex").deepCopy());rows.add(row);
    }
    for(JsonNode document:documents.values())OntologyCatalogPublisher.requireCurrentPublicSafety(document,"");return documents;
  }

  /** A capability created only after replaying the saved experiment against the current parent. */
  public static final class VerifiedSavedReferenceCore {
    private final ObjectNode catalog, view, binding;
    private final OntologyRunOutput original;
    private final ArtifactReference parent;
    private final List<ArtifactReference> sources;
    private VerifiedSavedReferenceCore(ObjectNode catalog, ObjectNode view, ObjectNode binding,
        OntologyRunOutput original, ArtifactReference parent, List<ArtifactReference> sources) {
      this.catalog = catalog; this.view = view; this.binding = binding; this.original = original;
      this.parent = parent; this.sources = List.copyOf(sources);
    }
    public ObjectNode derivedView() { return view.deepCopy(); }
    public ObjectNode binding() { return binding.deepCopy(); }
    public List<ArtifactReference> upstream(ArtifactReference privateInput) {
      Set<ArtifactReference> refs = new LinkedHashSet<>(sources); refs.add(parent); refs.add(privateInput);
      return refs.stream().sorted(java.util.Comparator.comparing((ArtifactReference r) -> r.artifactId().value())
          .thenComparing(r -> r.sha256().value())).toList();
    }
    public OntologyRunOutput outputFor(ModulePublicationReference checkpoint) {
      return new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG, null, checkpoint,
          original.evidencePublication(), original.sourceBasis(), original.manifestFingerprint(),
          original.executionComplete(), original.contractComplete(), false, original.semanticReviewState());
    }
  }

  public static Map<String, JsonNode> documentsSavedReferenceCore(AnalysisRunId run,
      VerifiedSavedReferenceCore verified, ArtifactReference privateInput) {
    if (run == null || verified == null || privateInput == null) throw invalid("SAVED_REFERENCE_PUBLICATION_INPUT");
    ObjectNode binding = verified.binding(); binding.set("privateInputRef", OntologyPublicationSupport.metadataNode(privateInput));
    ObjectNode catalog = nativeReviewHeader("catalog", OntologyCatalogPublisher.CATALOG_TYPE, true)
        .put("recipeVersion", "saved-field-reference-core-adoption");
    catalog.set("sourceBasis", verified.catalog.path("sourceBasis").deepCopy());
    catalog.set("scope", verified.catalog.path("scope").deepCopy());
    catalog.set("savedReferenceCoreBinding", binding); catalog.set("derivedView", verified.derivedView());
    ObjectNode coverage = nativeReviewHeader("coverage", OntologyCatalogPublisher.COVERAGE_TYPE, true)
        .put("catalogSha256", hash(catalog));
    coverage.set("sourceBasis", catalog.path("sourceBasis").deepCopy());
    coverage.set("scope", catalog.path("scope").deepCopy());
    coverage.putObject("execution").put("stage", "SAVED_REFERENCE_CORE_ADOPTION").put("modelStarts", 0)
        .put("newModelStarts", 0).put("startAttempts", 0).put("unknownStarts", 0);
    coverage.putObject("membership").put("recordPoolCount", verified.view.path("recordPool").size())
        .put("effectiveCount", verified.view.path("effectiveMembership").size())
        .put("candidateCount", verified.view.path("candidateMembership").size())
        .put("acceptedReferenceCoreCount", verified.view.path("acceptedReferenceCores").size())
        .put("unadoptedCardinalityCount", verified.view.path("candidateSourceIndex").size());
    ObjectNode admission = nativeReviewHeader("admission", OntologyCatalogPublisher.ADMISSION_TYPE, true)
        .put("admission", "WITHHELD").put("formallyAdmitted", false)
        .put("semanticReviewState", verified.original.semanticReviewState())
        .put("catalogSha256", hash(catalog)).put("coverageSha256", hash(coverage));
    ArrayNode log = N.arrayNode().add(nativeReviewHeader("log", OntologyCatalogPublisher.REFINEMENT_TYPE, true).put("recordKind", "HEADER"));
    ObjectNode logRow = nativeReviewHeader("log", OntologyCatalogPublisher.REFINEMENT_TYPE, true)
        .put("recordKind", "SAVED_REFERENCE_CORE_ADOPTION").put("publicationRunId", run.value());
    logRow.set("binding", binding.deepCopy()); logRow.set("candidateSourceIndex", verified.view.path("candidateSourceIndex").deepCopy()); log.add(logRow);
    ArrayNode map = N.arrayNode().add(nativeReviewHeader("source-map", OntologyCatalogPublisher.SOURCE_MAP_TYPE, true).put("recordKind", "HEADER"));
    ObjectNode mapRow = nativeReviewHeader("source-map", OntologyCatalogPublisher.SOURCE_MAP_TYPE, true)
        .put("recordKind", "SAVED_REFERENCE_CORE_SOURCES").put("originalAnswersRetained", true);
    mapRow.set("binding", binding.deepCopy()); mapRow.set("acceptedReferenceCores", verified.view.path("acceptedReferenceCores").deepCopy()); map.add(mapRow);
    for (JsonNode value : List.of(catalog, coverage, admission, log, map)) OntologyCatalogPublisher.requireCurrentPublicSafety(value, "");
    return Map.of(OntologyCatalogPublisher.CATALOG_FILE, catalog, OntologyCatalogPublisher.COVERAGE_FILE, coverage,
        OntologyCatalogPublisher.ADMISSION_FILE, admission, OntologyCatalogPublisher.REFINEMENT_FILE, log,
        OntologyCatalogPublisher.SOURCE_MAP_FILE, map);
  }

  public static VerifiedSavedReferenceCore openSavedReferenceCore(OntologyArtifactReader parentReader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, String expectedBaseSha,
      PrivateModelJobResultStore journal, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding budget, VerifiedSourceTextSet sources,
      ObjectNode declaration, ObjectNode acceptance, String expectedAuthor, String expectedAuthorizationRef,
      java.nio.file.Path configuredJournalRoot) {
    if (acceptance == null) throw invalid("SCOPED_ACCEPTANCE_REQUIRED");
    if (parentReader == null || baseRun == null || baseOutput == null || baseOutput.ontologyOutput() == null
        || journal == null || evidenceRun == null || budget == null || sources == null || configuredJournalRoot == null
        || !journal.isBoundTo(evidenceRun, "ontology-refinement")
        || !sources.snapshotId().equals(baseOutput.selectedSourceBasis().snapshotId().value())
        || !budget.sourceBasisSha256().equals(hash(OntologyRuntimeCodec.encodeSelectedSourceBasis(baseOutput.selectedSourceBasis())))
        || expectedAuthor == null || expectedAuthor.isBlank() || !expectedAuthor.equals(text(acceptance, "author"))
        || expectedAuthorizationRef == null || !expectedAuthorizationRef.equals(text(acceptance, "authorizationRef"))
        || !expectedBaseSha.equals(text(acceptance, "parentCatalogSha256"))) throw invalid("SAVED_REFERENCE_AUTHORITY");
    try { java.time.Instant.parse(text(acceptance, "acceptedAt")); }
    catch (RuntimeException malformed) { throw invalid("SCOPED_ACCEPTANCE_TIME"); }
    requireFields(declaration, Set.of("schemaVersion", "manifest", "correctRequest", "checkRequest", "originalRead", "anchor", "sourceUnits", "readingBudget"));
    if (!"ontology-saved-reference-core-capture".equals(text(declaration, "schemaVersion"))) throw invalid("SAVED_REFERENCE_CAPTURE");
    ObjectNode manifest = object(declaration, "manifest"), anchor = object(declaration, "anchor");
    ObjectNode campaign = object(object(declaration, "readingBudget"), "authorization");
    String study = text(manifest, "studyId"), target = text(manifest, "targetRef"), stable = text(manifest, "stableIdentity");
    if (!evidenceRun.value().equals("analysis-run:" + study) || !target.equals(text(acceptance, "targetRecordRef"))
        || !stable.equals(text(anchor, "stableIdentity")) || !budget.sourceBasisSha256().equals(text(anchor, "sourceBasisSha256"))
        || !text(manifest, "currentValueSha256").equals(text(acceptance, "currentValueSha256"))
        || manifest.path("canonicalPublicationAuthorized").asBoolean(true) || !budget.isAuthorizedCampaign()
        || !text(manifest, "authorizationTextSha256").equals(text(campaign, "authorizationId"))
        || !text(manifest, "priorCohortId").equals(text(campaign, "priorCohortId"))
        || !budget.sourceBasisSha256().equals(text(campaign, "sourceBasisSha256"))
        || text(manifest, "model").isBlank() || text(manifest, "reasoningEffort").isBlank())
      throw invalid("SAVED_REFERENCE_MANIFEST");
    try {
      var actualRoot = configuredJournalRoot.toRealPath();
      if (!actualRoot.equals(java.nio.file.Path.of(text(manifest, "journalDirectory")).toRealPath())
          || !hash(actualRoot.toString().getBytes(StandardCharsets.UTF_8)).equals(declaration.at("/readingBudget/authorization/journalRootSha256").asText()))
        throw invalid("SAVED_REFERENCE_JOURNAL");
    } catch (java.io.IOException unavailable) { throw invalid("SAVED_REFERENCE_JOURNAL"); }
    journal.verifyOntologyNativeRecordCorrectionAnchor(text(anchor, "sourceBasisSha256"), text(anchor, "taskRef"),
        text(anchor, "category"), text(anchor, "path"), text(anchor, "originalSourceReceiptSha256"), stable);
    ObjectNode correctRequest = object(declaration, "correctRequest"), checkRequest = object(declaration, "checkRequest");
    ObjectNode correct = savedExperimentalCapture(journal, evidenceRun, budget, correctRequest, manifest, "correct");
    ObjectNode check = savedExperimentalCapture(journal, evidenceRun, budget, checkRequest, manifest, "check");
    verifyExperimentalCheckEvents(configuredJournalRoot, budget, text(check, "requestKey"));
    ObjectNode originalRead = object(declaration, "originalRead");
    AnalysisRunId originalRun = AnalysisRunId.parse(text(originalRead, "runId"));
    String originalTask = text(originalRead, "taskKey");
    ObjectNode original = authenticateNativeReading(journal, originalRun, originalTask);
    ObjectNode outcome = object(original, "outcome"), started = object(original, "started"), raw = object(original, "raw");
    String fingerprint = text(originalRead, "inputFingerprint");
    if (!fingerprint.equals(text(started, "inputFingerprint")) || !fingerprint.equals(outcome.at("/metadata/inputFingerprint").asText())
        || !originalTask.equals(text(started, "taskKey")) || !originalTask.equals(text(outcome, "taskKey"))
        || !outcome.at("/metadata/requestStarted").asBoolean() || !outcome.at("/metadata/requestEnded").asBoolean()
        || !outcome.at("/metadata/structureValid").asBoolean() || !"COMPLETE".equals(text(raw, "status"))
        || !JSON.parseStrictJson(ImmutableBytes.copyOf(decode(raw, "capturedUtf8Base64"))).equals(outcome.path("response")))
      throw invalid("SAVED_REFERENCE_ORIGINAL_READ");
    ObjectNode savedRequest = object(outcome, "request"), frozenTask = object(object(outcome, "metadata"), "frozenTask");
    var request = new org.sourceanalysis.app.adapter.provider.StructuredModelRequest(text(savedRequest, "taskId"),
        text(savedRequest, "taskKind"), text(savedRequest, "systemInstructions"),
        ImmutableBytes.copyOf(decode(savedRequest, "inputBase64")), ImmutableBytes.copyOf(decode(savedRequest, "schemaBase64")),
        savedRequest.path("maxOutputBytes").intValue());
    if (!fingerprint.equals(OntologyBusinessRefiner.fingerprint(request, frozenTask))
        || savedRequest.path("presentedUtf8Bytes").asLong(-1) != request.presentedUtf8Bytes()) throw invalid("SAVED_REFERENCE_ORIGINAL_FINGERPRINT");
    JsonNode priorInput = JSON.parseStrictJson(request.untrustedInputJson());
    for (String field : List.of("evidenceMaterial", "providedEvidence", "records", "questions", "scopeRef", "sourceBasis"))
      if (!priorInput.path(field).equals(correctRequest.at("/input/" + field))) throw invalid("SAVED_REFERENCE_ORIGINAL_MATERIAL");
    var saved = parentReader.readVerifiedCatalog(baseRun, baseOutput, 32 * 1048576);
    if (!expectedBaseSha.equals(saved.reference().sha256().value())) throw invalid("BASE_CATALOG_SHA");
    ObjectNode catalog = saved.consume(parentReader, baseRun, baseOutput, expectedBaseSha);
    if (!object(catalog, "sourceBasis").equals(OntologyPublicationSupport.metadataNode(baseOutput.selectedSourceBasis()))) throw invalid("BASE_SOURCE_BASIS");
    ObjectNode parentView = object(catalog, "derivedView");
    ArrayNode definitionWitnesses = verifySavedReferenceOrigins(parentView, correctRequest, correct, target, anchor);
    verifySavedReferenceSources(sources, correctRequest, array(declaration, "sourceUnits"));
    ObjectNode view = projectSavedReferenceCore(parentView, correctRequest, object(correct, "response"),
        checkRequest, object(check, "response"), acceptance);
    ObjectNode binding = N.objectNode().put("schemaVersion", "ontology-saved-reference-core-binding")
        .put("parentCatalogSha256", expectedBaseSha).put("declarationSha256", hash(declaration))
        .put("acceptanceSha256", hash(acceptance)).put("targetRecordRef", target)
        .put("coreSha256", text(acceptance, "coreSha256")).put("correctRequestSha256", hash(correctRequest))
        .put("checkRequestSha256", hash(checkRequest)).put("originalReadFingerprint", fingerprint)
        .put("correctOutcomeSha256", hash(correct)).put("checkOutcomeSha256", hash(check));
    ArrayNode captures = binding.putArray("sourceCaptures");
    for (ObjectNode capture : List.of(correct, check)) {
      String task = text(capture, "taskKey"); var rawCapture = journal.readOntologyRaw(evidenceRun, task).orElseThrow(() -> invalid("SAVED_REFERENCE_RAW"));
      captures.addObject().put("role", text(capture, "role")).put("evidenceRunId", evidenceRun.value())
          .put("taskKey", task).put("inputFingerprint", text(capture, "inputFingerprint"))
          .put("rawSha256", hash(rawCapture.capturedUtf8().copyToByteArray()))
          .put("responseSha256", hash(capture.path("response"))).put("outcomeSha256", hash(capture));
    }
    binding.putObject("originalRead").put("runId", originalRun.value()).put("taskKey", originalTask)
        .put("inputFingerprint", fingerprint).put("outcomeSha256", hash(outcome))
        .put("rawSha256", hash(decode(raw, "capturedUtf8Base64")));
    binding.set("definitionWitnesses", definitionWitnesses);
    binding.set("finiteAcceptance", acceptance.deepCopy());
    ArrayNode physical = binding.putArray("physicalSources");
    for (JsonNode unit : array(declaration, "sourceUnits"))
      physical.addObject().put("unitRef", text(unit, "id")).put("bodyRef", text(unit, "bodyRef"))
          .put("bodySha256", text(unit, "bodySha256"));
    return new VerifiedSavedReferenceCore(catalog, view, binding, baseOutput.ontologyOutput(), saved.reference(),
        List.of(sources.capabilityProfileRef(), sources.sourceInventoryRef(), sources.verifiedSnapshotRef()));
  }

  private static ObjectNode savedExperimentalCapture(PrivateModelJobResultStore journal, AnalysisRunId run,
      PrivateModelJobResultStore.ReadingBudgetBinding budget, ObjectNode request, ObjectNode manifest, String role) {
    String task = text(request, "taskId"), fingerprint = hash(request), stable = text(manifest, "stableIdentity");
    if (!task.equals("role-" + role + "-" + text(manifest, "studyId"))) throw invalid("SAVED_REFERENCE_TASK");
    ObjectNode started = journal.readOntologyStarted(run, task).orElseThrow(() -> invalid("SAVED_REFERENCE_STARTED"));
    ObjectNode outcome = journal.readOntologyOutcome(run, task).orElseThrow(() -> invalid("SAVED_REFERENCE_OUTCOME"));
    var raw = journal.readOntologyRaw(run, task).orElseThrow(() -> invalid("SAVED_REFERENCE_RAW"));
    String key = journal.ontologyReadingAttemptKey("ontology-refinement", task, fingerprint);
    for (ObjectNode row : List.of(started, outcome))
      if (!row.path("explicitExperimentalContract").asBoolean() || !row.path("researchOnly").asBoolean()
          || !role.equals(text(row, "role")) || !task.equals(text(row, "taskKey"))
          || !key.equals(text(row, "requestKey")) || !fingerprint.equals(text(row, "inputFingerprint"))
          || !stable.equals(text(row, "stableIdentity")) || !text(manifest, "targetRef").equals(text(row, "targetRef")))
        throw invalid("SAVED_REFERENCE_CAPTURE_IDENTITY");
    if (!"ANSWERED".equals(text(outcome, "status")) || !outcome.path("schemaValid").asBoolean()
        || !outcome.path("requestStarted").asBoolean() || !outcome.path("requestEnded").asBoolean()
        || !outcome.path("providerEnded").asBoolean() || !text(manifest, "model").equals(outcome.at("/runtimeIdentity/model").asText())
        || !text(manifest, "reasoningEffort").equals(outcome.at("/runtimeIdentity/reasoningEffort").asText())
        || !"codex_subscription".equals(outcome.at("/runtimeIdentity/upstreamProvider").asText())
        || raw.status() != org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.Status.COMPLETE
        || raw.capturedUtf8() == null || !JSON.parseStrictJson(raw.capturedUtf8()).equals(outcome.path("response")))
      throw invalid("SAVED_REFERENCE_CAPTURE_RESULT");
    if ("correct".equals(role)) journal.verifyCompletedOntologyReadingRecordStart(budget, stable, key);
    return outcome;
  }

  private static void verifyExperimentalCheckEvents(java.nio.file.Path root,
      PrivateModelJobResultStore.ReadingBudgetBinding budget, String key) {
    if (!key.matches("[0-9a-f]{64}")) throw invalid("SAVED_REFERENCE_CHECK_EVENT");
    try {
      java.nio.file.Path directory = root.toRealPath().resolve("ontology-reading-budgets-v2").resolve(budget.cohortId());
      for (String part : List.of("starts", "observed", "finished")) {
        java.nio.file.Path file = directory.resolve(part).resolve(key + ".json");
        if (!java.nio.file.Files.isRegularFile(file, java.nio.file.LinkOption.NOFOLLOW_LINKS) || java.nio.file.Files.isSymbolicLink(file))
          throw invalid("SAVED_REFERENCE_CHECK_EVENT");
        ObjectNode event = asObject(JSON.parseCanonical(ImmutableBytes.copyOf(java.nio.file.Files.readAllBytes(file))));
        String schema = part.equals("starts") ? "ontology-reading-start-v2" : "ontology-reading-" + part + "-v2";
        if (!schema.equals(text(event, "schemaVersion")) || !key.equals(text(event, "requestKey"))
            || !budget.cohortId().equals(text(event, "cohortId")) || !budget.sourceBasisSha256().equals(text(event, "sourceBasisSha256"))
            || part.equals("starts") && !key.equals(text(event, "logicalRequestKey"))) throw invalid("SAVED_REFERENCE_CHECK_EVENT");
      }
    } catch (java.io.IOException unavailable) { throw invalid("SAVED_REFERENCE_CHECK_EVENT"); }
  }

  private static ArrayNode verifySavedReferenceOrigins(ObjectNode view, ObjectNode request, ObjectNode outcome,
      String target, ObjectNode anchor) {
    ObjectNode input = object(request, "input"), roles = object(object(outcome, "response"), "roles");
    Map<String, ObjectNode> pool = index(array(view, "recordPool"), "recordRef");
    ArrayNode witnesses = N.arrayNode();
    Set<String> matched = new HashSet<>();
    for (String role : List.of("fieldHolderKey", "referencedEntityKey")) {
      String key = text(roles, role), path = text(object(object(input.path("evidenceMaterial"), "entityCatalog"), key), "definitionPath");
      ObjectNode definition = asObject(input.at(path)), selected = savedReferenceDefinition(input, key);
      for (JsonNode origin : array(view, "origins")) if (origin.path("nativeRef").equals(selected.path("nativeRef"))) {
        ObjectNode current = pool.get(text(origin, "recordRef")), nativeValue = N.objectNode();
        if (current == null) throw invalid("SAVED_REFERENCE_DEFINITION_ORIGIN");
        for (JsonNode field : strings(current, "nativeFieldNames")) {
          if (!current.path("value").has(field.asText()) || nativeValue.has(field.asText())) throw invalid("SAVED_REFERENCE_DEFINITION_ORIGIN");
          nativeValue.set(field.asText(), current.path("value").path(field.asText()).deepCopy());
        }
        if (!hash(nativeValue).equals(text(current, "revisionSha256")) || !hash(definition).equals(text(origin, "nativeValueSha256"))
            || !matched.add(role)) throw invalid("SAVED_REFERENCE_DEFINITION_ORIGIN");
        ObjectNode witness = witnesses.addObject().put("role", role).put("recordRef", text(origin, "recordRef"))
            .put("originalDefinitionSha256", hash(definition)).put("currentDefinitionSha256", hash(nativeValue));
        if (!nativeValue.equals(definition)) {
          ObjectNode transition = null;
          for (JsonNode raw : view.at("/nativeCorrections/amendments")) {
            ObjectNode amendment = asObject(raw);
            if (text(origin, "recordRef").equals(amendment.path("recordRef").asText())
                && hash(definition).equals(amendment.path("beforeSha256").asText())
                && completeNativeRevision(text(origin, "recordRef"), nativeValue, amendment)) {
              if (transition != null) throw invalid("SAVED_REFERENCE_DEFINITION_TRANSITION");
              transition = amendment;
            }
          }
          if (transition == null) throw invalid("SAVED_REFERENCE_DEFINITION_TRANSITION");
          verifySavedReferenceDefinitionTransition(text(origin, "recordRef"), definition, nativeValue, transition);
          witness.put("acceptedEvidenceAmendmentSha256", hash(transition));
        }
      }
      if (!matched.contains(role)) throw invalid("SAVED_REFERENCE_DEFINITION_ORIGIN");
    }
    int targets = 0;
    for (JsonNode origin : array(view, "origins")) if (target.equals(origin.path("recordRef").asText())) {
      targets++;
      if (!text(anchor, "taskRef").equals(origin.at("/nativeRef/taskRef").asText())
          || !text(anchor, "category").equals(origin.at("/nativeRef/category").asText())
          || !text(anchor, "path").equals(origin.at("/nativeRef/path").asText())
          || !hash(input.at("/records/0/value")).equals(origin.path("nativeValueSha256").asText())) throw invalid("SAVED_REFERENCE_TARGET_ORIGIN");
    }
    if (targets != 1) throw invalid("SAVED_REFERENCE_TARGET_ORIGIN");
    return witnesses;
  }

  /** Continuity only: the caller must first authenticate the parent and its resolved amendment. */
  static void verifySavedReferenceDefinitionTransition(String recordRef, ObjectNode original,
      ObjectNode current, ObjectNode transition) {
    if (!hash(original).equals(text(transition, "beforeSha256")) || !completeNativeRevision(recordRef, current, transition))
      throw invalid("SAVED_REFERENCE_DEFINITION_TRANSITION");
    ObjectNode replay = original.deepCopy(), changes = object(transition, "changes");
    if (changes.isEmpty()) throw invalid("SAVED_REFERENCE_DEFINITION_TRANSITION");
    var fields = changes.fields();
    while (fields.hasNext()) {
      var change = fields.next(); String pointer = change.getKey();
      if (!pointer.matches("/(?:[^/]+/)*evidence/[0-9]+") || replay.at(pointer).isMissingNode()) throw invalid("SAVED_REFERENCE_DEFINITION_TRANSITION");
      int slash = pointer.lastIndexOf('/'); JsonNode parent = replay.at(pointer.substring(0, slash));
      if (!(parent instanceof ArrayNode values)) throw invalid("SAVED_REFERENCE_DEFINITION_TRANSITION");
      int index; try { index = Integer.parseInt(pointer.substring(slash + 1)); } catch (NumberFormatException malformed) { throw invalid("SAVED_REFERENCE_DEFINITION_TRANSITION"); }
      if (index < 0 || index >= values.size()) throw invalid("SAVED_REFERENCE_DEFINITION_TRANSITION");
      ObjectNode locator = asObject(change.getValue()), resolved = asObject(current.at(pointer));
      requireFields(locator, Set.of("unitRef", "startLine", "endLine"));
      requireFields(resolved, Set.of("sourceRef", "quote", "contextBefore", "contextAfter"));
      JsonNode start = locator.path("startLine"), end = locator.path("endLine");
      if (!start.isIntegralNumber() || !start.canConvertToInt() || !end.isIntegralNumber() || !end.canConvertToInt()
          || start.intValue() < 1 || end.intValue() < start.intValue()
          || !(text(resolved, "sourceRef") + "::slice").equals(text(locator, "unitRef"))
          || !resolved.path("contextBefore").isTextual() || !resolved.path("contextAfter").isTextual())
        throw invalid("SAVED_REFERENCE_DEFINITION_TRANSITION");
      text(resolved, "quote");
      values.set(index, resolved.deepCopy());
    }
    if (!replay.equals(current)) throw invalid("SAVED_REFERENCE_DEFINITION_TRANSITION");
  }

  private static void verifySavedReferenceSources(VerifiedSourceTextSet sources, ObjectNode request, ArrayNode units) {
    Map<String, VerifiedSourceTextDocument> documents = new HashMap<>();
    for (var doc : sources.documents()) if (documents.putIfAbsent(doc.path(), doc) != null) throw invalid("SAVED_REFERENCE_SOURCE");
    Map<String, JsonNode> bodies = new HashMap<>();
    for (JsonNode body : request.at("/input/evidenceMaterial/bodyStore"))
      if (bodies.putIfAbsent(text(body, "bodyRef"), body.path("text")) != null) throw invalid("SAVED_REFERENCE_SOURCE");
    Set<String> seen = new HashSet<>(); boolean carrierContext = false, locatedEvidence = false;
    JsonNode provided = request.at("/input/providedEvidence");
    String carrierSource = request.at("/input/records/0/value/carrier/value/context/sourceRef").asText();
    String target = request.at("/input/records/0/recordRef").asText();
    for (JsonNode unit : units) {
      ObjectNode row = asObject(unit); requireFields(row, Set.of("id", "bodyRef", "relativePath", "sourceSha256", "startOffsetUtf16", "lengthUtf16", "bodySha256"));
      var document = documents.get(text(row, "relativePath")); int start = row.path("startOffsetUtf16").asInt(-1), length = row.path("lengthUtf16").asInt(-1);
      if (document == null || !document.sha256().value().equals(text(row, "sourceSha256")) || start < 0 || length < 1) throw invalid("SAVED_REFERENCE_SOURCE");
      String full = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      if ((long) start + length > full.length()) throw invalid("SAVED_REFERENCE_SOURCE");
      String body = full.substring(start, start + length); ObjectNode physical = N.objectNode().put("path", document.path()).put("sha256", document.sha256().value());
      physical.putObject("range").put("startOffsetUtf16", start).put("lengthUtf16", length);
      String id = "native-source:" + hash(physical) + "::slice";
      if (!id.equals(text(row, "id")) || !hash(body.getBytes(StandardCharsets.UTF_8)).equals(text(row, "bodySha256"))
          || !N.textNode(body).equals(bodies.get(text(row, "bodyRef"))) || !seen.add(id)) throw invalid("SAVED_REFERENCE_SOURCE");
      for (JsonNode group : provided.path("declaredContextSources")) for (JsonNode context : group)
        if (carrierSource.equals(context.path("originalSourceRef").asText()) && id.equals(context.path("unitRef").asText())) carrierContext = true;
      for (JsonNode item : provided.path("items")) {
        String prefix = target + "/evidence/", recordPath = item.path("recordPath").asText();
        if (!recordPath.startsWith(prefix) || !recordPath.substring(prefix.length()).matches("[0-9]+")
            || !"UNIQUE_PHYSICAL_MATCH".equals(item.path("locationStatus").asText())
            || item.path("physicalMatchCount").asInt(-1) != 1) continue;
        JsonNode originalEvidence = request.at("/input/records/0/value/evidence/" + recordPath.substring(prefix.length()));
        if (originalEvidence.isMissingNode() || !originalEvidence.equals(item.path("originalEvidence"))) continue;
        for (JsonNode match : item.path("matches")) for (JsonNode ref : match.path("unitRefs"))
          if (id.equals(ref.asText()) && !match.path("quote").asText().isBlank()
              && match.path("quote").asText().replace("\r\n", "\n").equals(originalEvidence.path("quote").asText().replace("\r\n", "\n"))
              && body.contains(match.path("quote").asText())) locatedEvidence = true;
      }
    }
    if (seen.isEmpty() || !carrierContext || !locatedEvidence) throw invalid("SAVED_REFERENCE_SOURCE");
  }

  private static ObjectNode savedReferenceDefinition(ObjectNode input, String key) {
    ObjectNode material = object(input, "evidenceMaterial"), catalog = object(material, "entityCatalog");
    ObjectNode choice = object(object(input, "correctionTask"), "entityChoices");
    String path = text(object(catalog, key), "definitionPath");
    if (!path.equals(text(object(choice, key), "definitionPath"))
        || !path.matches("/evidenceMaterial/taskPrerequisites/[0-9]+/response/ontology/entities/[0-9]+")) throw invalid("SAVED_REFERENCE_DEFINITION");
    String[] parts = path.split("/"); int prerequisite = Integer.parseInt(parts[3]);
    JsonNode task = array(material, "taskPrerequisites").path(prerequisite), definition = input.at(path);
    String name = text(definition, "businessName");
    if (!name.equals(text(object(choice, key), "businessName"))) throw invalid("SAVED_REFERENCE_DEFINITION");
    ObjectNode result = N.objectNode().put("businessName", name);
    result.putObject("nativeRef").put("taskRef", text(task, "taskRef")).put("category", "entities")
        .put("path", "/ontology/entities/" + parts[7]);
    return result;
  }

  private static ObjectNode savedReferenceCardinality(ObjectNode role, String scope) {
    requireFields(role, Set.of("minimum", "maximum")); ObjectNode result = N.objectNode();
    for (String field : List.of("minimum", "maximum")) {
      ObjectNode bound = object(role, field); requireFields(bound, Set.of("state", "value", "reason"));
      String state = text(bound, "state"); JsonNode value = bound.path("value");
      if ("KNOWN".equals(state)) { if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() < 0) throw invalid("SAVED_REFERENCE_QUANTITY"); }
      else if (!"UNKNOWN".equals(state) || !value.isNull() || !bound.path("reason").isTextual() || bound.path("reason").asText().isBlank()) throw invalid("SAVED_REFERENCE_QUANTITY");
      result.set(field, bound.deepCopy());
    }
    if (result.at("/minimum/state").asText().equals("KNOWN") && result.at("/maximum/state").asText().equals("KNOWN")
        && result.at("/minimum/value").longValue() > result.at("/maximum/value").longValue()) throw invalid("SAVED_REFERENCE_QUANTITY");
    result.put("scope", scope); return result;
  }

  public static ObjectNode issueGuidedViewForMembership(ObjectNode poolView, boolean candidates) {
    if (Set.of("ontology-saved-reference-core-view",NATIVE_CONTINUATION_VIEW,NATIVE_RELATION_SET_CONTINUATION_VIEW).contains(poolView.path("schemaVersion").asText()))
      throw invalid("PARTIAL_VALUE_NOT_SUPPORTED");
    if (!"ontology-issue-guided-business-view".equals(poolView.path("schemaVersion").asText())) throw invalid("NATIVE_MEMBERSHIP_FORMAT");
    Map<String,ObjectNode> pool = index(array(poolView, "recordPool"), "recordRef");
    ObjectNode result = N.objectNode();
    for (String field : List.of("schemaVersion", "sourceBasis", "nativeReviews", "nativeCorrections", "scopedRelations", "issueDispositions"))
      if (poolView.has(field)) result.set(field, poolView.path(field).deepCopy());
    result.put("viewPurpose", candidates ? "CANDIDATE_DIAGNOSTIC" : "EFFECTIVE_BUSINESS");
    ObjectNode effective = result.putObject("effectiveCatalog"); ArrayNode records = effective.putArray("records");
    for (String category : List.of("objects", "identities", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics", "effects")) effective.putArray(category);
    Set<String> selected = new HashSet<>();
    for (JsonNode member : array(poolView, candidates ? "candidateMembership" : "effectiveMembership")) {
      String ref = text(member, "recordRef"); ObjectNode entry = pool.get(ref);
      if (entry == null || !selected.add(ref) || !entry.path("revisionSha256").equals(member.path("revisionSha256"))) throw invalid("NATIVE_MEMBERSHIP_ENTRY_DRIFT");
      ObjectNode value = object(entry, "value").deepCopy();
      if (!ref.equals(value.path("id").asText()) || !effective.path(value.path("kind").asText()).isArray()) throw invalid("NATIVE_MEMBERSHIP_RECORD_INVALID");
      records.add(value); ((ArrayNode) effective.path(value.path("kind").asText())).add(value.deepCopy());
    }
    ObjectNode scopes = relationSetScopeProjection(object(poolView,"scopePlan"),poolView);
    for (JsonNode scope : scopes.path("scopes")) for (JsonNode type : poolView.at("/nativeCorrections/typeDefinitions"))
      if (containsText(scope.path("primaryRecordRefs"), type.path("originRecordRef").asText())
          || containsText(scope.path("contextRecordRefs"), type.path("originRecordRef").asText())) {
        ObjectNode target = asObject(scope);
        if (!containsText(target.path("contextRecordRefs"), type.path("recordRef").asText())) target.withArray("contextRecordRefs").add(type.path("recordRef").asText());
      }
    attachNativePresentation(result, scopes, false);
    return result;
  }

  private static String relativeNativeIssuePath(ObjectNode original, String pointer) {
    if (original == null) return pointer;
    String root = original.at("/nativeRef/path").asText();
    return !root.isBlank() && pointer.startsWith(root + "/") ? pointer.substring(root.length()) : pointer;
  }

  private static boolean nativePathWasAdopted(String ref, String path, ObjectNode view) {
    if (path == null || !path.startsWith("/")) return false;
    if (Set.of("/from", "/fromRef").contains(path)) path = "/fromEntityRef";
    if (Set.of("/to", "/toRef").contains(path)) path = "/toEntityRef";
    for (JsonNode amendment : view.at("/nativeCorrections/amendments")) if ("ADOPTED".equals(amendment.path("disposition").asText())) {
      if (ref.equals(amendment.path("memberRef").asText()) && path.equals(amendment.path("fieldPath").asText())) return true;
      if (ref.equals(amendment.path("recordRef").asText()) && amendment.path("changes").has(path)) return true;
    }
    return false;
  }

  private static boolean usesStructuralRevisionClosure(ObjectNode view) {
    return "reviewed-structural-issue-closure".equals(view.at("/nativeCorrections/revisionClosure").asText());
  }

  private static boolean reviewedNativeSummaryRevision(String ref,JsonNode issue,JsonNode before,JsonNode current,ObjectNode view) {
    if(!missingSummaryStagesIssue(issue) || !"COMPLETE".equals(before.at("/valueSummary/state").asText())
        || !before.at("/valueSummary/stageRefs").isArray() || !before.at("/valueSummary/stageRefs").isEmpty()
        || !current.at("/valueSummary/stageRefs").equals(before.at("/valueSummary/stageRefs"))
        || !current.path("valueStages").equals(before.path("valueStages"))
        || !Set.of("PARTIAL","UNRESOLVED").contains(current.at("/valueSummary/state").asText()))return false;
    for(JsonNode amendment:view.at("/nativeCorrections/amendments"))if(completeNativeRevision(ref,current,amendment)
        && amendment.path("changes").has("/valueSummary/state")
        && "RESOLVED".equals(amendment.at("/recordReview/knownIssueDispositions").path(issue.path("issueRef").asText()).asText()))return true;
    return false;
  }

  private static boolean completeNativeRevision(String ref,JsonNode current,JsonNode amendment) {
    JsonNode whole=amendment.path("recordReview");String digest=hash(current);
    if(!ref.equals(amendment.path("recordRef").asText()) || !"ADOPTED".equals(amendment.path("disposition").asText())
        || !"ACCEPT".equals(amendment.at("/independentReview/decision").asText()) || !"ACCEPT".equals(whole.path("decision").asText())
        || !ref.equals(whole.path("recordRef").asText()) || !digest.equals(amendment.path("afterSha256").asText())
        || !digest.equals(whole.path("valueSha256").asText()) || !whole.path("remainingIssues").isArray()
        || !whole.path("remainingIssues").isEmpty() || !whole.path("knownIssueDispositions").isObject())return false;
    for(JsonNode state:whole.path("knownIssueDispositions"))if(!"RESOLVED".equals(state.asText()))return false;
    return true;
  }

  private static boolean nativePathWasAdopted(String ref,String path,ObjectNode view,JsonNode current) {
    if(nativePathWasAdopted(ref,path,view))return true;
    if(!usesStructuralRevisionClosure(view) || path==null || !path.startsWith("/"))return false;
    for(JsonNode amendment:view.at("/nativeCorrections/amendments"))if(completeNativeRevision(ref,current,amendment)) {
      var paths=amendment.path("changes").fieldNames();
      while(paths.hasNext()){String changed=paths.next();if(path.startsWith(changed+"/") && !current.at(changed).isMissingNode())return true;}
    }
    return false;
  }

  /** Current, fully supplied context only. Unknown dependencies fail instead of silently dropping. */
  private static ObjectNode nativeDependencyClosure(ArrayNode groups,ObjectNode view,List<String> seeds) {
    Map<String,ObjectNode> values=new LinkedHashMap<>();Map<String,String> addresses=new LinkedHashMap<>();
    for(JsonNode group:groups)for(JsonNode row:group.at("/input/records")) {
      String ref=text(row,"recordRef");ObjectNode value=object(asObject(row),"value");ObjectNode previous=values.putIfAbsent(ref,value);
      if(previous!=null && (!previous.path("definition").equals(value.path("definition")) || !previous.path("nativeRef").equals(value.path("nativeRef"))))throw invalid("NATIVE_DEPENDENCY_CONTEXT_DRIFT");
      String prior=addresses.putIfAbsent(hash(value.path("nativeRef")),ref);
      if(prior!=null && !prior.equals(ref))throw invalid("NATIVE_DEPENDENCY_ADDRESS_AMBIGUOUS");
    }
    Map<String,ObjectNode> normalized=index(array(object(view,"effectiveCatalog"),"records"),"id");
    ObjectNode report=N.objectNode().put("complete",true);ArrayNode nodes=report.putArray("nodes"),edges=report.putArray("edges");
    List<String> pending=new ArrayList<>(seeds);Set<String> seen=new LinkedHashSet<>();
    for(int at=0;at<pending.size();at++) {
      String ref=pending.get(at);if(!seen.add(ref))continue;
      ObjectNode row=values.get(ref),projected=normalized.get(ref);
      if(row==null || projected==null || seen.size()>256)throw invalid("NATIVE_DEPENDENCY_CONTEXT_INCOMPLETE");
      nodes.addObject().put("recordRef",ref).put("valueSha256",hash(row.path("definition")));
      ArrayNode found=N.arrayNode();collectNativeDependencyOccurrences(row.path("definition"),"",found,0);
      for(JsonNode occurrence:found) {
        String target=addresses.get(hash(occurrence.path("reference")));if(target==null)throw invalid("NATIVE_DEPENDENCY_CONTEXT_INCOMPLETE");
        edges.addObject().put("fromRef",ref).put("toRef",target).put("fieldPath",occurrence.path("fieldPath").asText()).put("kind","TYPED");pending.add(target);
      }
      for(String field:List.of("fromRef","toRef","ownerRef"))if(projected.path(field).isTextual() && !projected.path(field).asText().isBlank()) {
        String target=projected.path(field).asText();if(!values.containsKey(target))throw invalid("NATIVE_DEPENDENCY_CONTEXT_INCOMPLETE");
        edges.addObject().put("fromRef",ref).put("toRef",target).put("fieldPath","/"+field).put("kind","NORMALIZED");pending.add(target);
      }
      if(edges.size()>1024)throw invalid("NATIVE_DEPENDENCY_CONTEXT_INCOMPLETE");
    }
    return report;
  }

  private static void collectNativeDependencyOccurrences(JsonNode value,String path,ArrayNode result,int depth) {
    if(depth>64 || result.size()>1024)throw invalid("NATIVE_DEPENDENCY_CONTEXT_INCOMPLETE");
    if(value.isObject()) {
      Set<String> fields=new HashSet<>();value.fieldNames().forEachRemaining(fields::add);
      if(fields.equals(Set.of("taskRef","category","path"))){result.addObject().put("fieldPath",path).set("reference",value.deepCopy());return;}
      value.fields().forEachRemaining(e->collectNativeDependencyOccurrences(e.getValue(),path+"/"+e.getKey().replace("~","~0").replace("/","~1"),result,depth+1));
    } else if(value.isArray())for(int i=0;i<value.size();i++)collectNativeDependencyOccurrences(value.get(i),path+"/"+i,result,depth+1);
  }

  private static boolean reviewedNativeReferenceRevision(String ref,String path,String issueRef,JsonNode before,JsonNode current,ObjectNode view) {
    if(path==null || !path.startsWith("/") || before.at(path).equals(current.at(path)))return false;
    for(JsonNode amendment:view.at("/nativeCorrections/amendments")) {
      JsonNode whole=amendment.path("recordReview");
      if(!ref.equals(amendment.path("recordRef").asText()) || !"ADOPTED".equals(amendment.path("disposition").asText())
          || !"ACCEPT".equals(amendment.at("/independentReview/decision").asText()) || !"ACCEPT".equals(whole.path("decision").asText())
          || !ref.equals(whole.path("recordRef").asText()) || !hash(current).equals(amendment.path("afterSha256").asText())
          || !hash(current).equals(whole.path("valueSha256").asText()) || !whole.path("remainingIssues").isArray() || !whole.path("remainingIssues").isEmpty()
          || !"RESOLVED".equals(whole.path("knownIssueDispositions").path(issueRef).asText()))continue;
      var paths=amendment.path("changes").fieldNames();
      while(paths.hasNext()) {String changed=paths.next();
        if(path.equals(changed) || path.startsWith(changed+"/"))return true;
      }
    }
    return false;
  }

  private static boolean replacedNativeCitationMatches(String ref, String issuePath, ObjectNode value, ObjectNode view, ObjectNode packet) {
    var slotMatch = java.util.regex.Pattern.compile("^(.*?/evidence/[0-9]+)(?:/.*)?$").matcher(issuePath);
    if (!slotMatch.matches()) return false; String slot = slotMatch.group(1);
    for (JsonNode amendment : view.at("/nativeCorrections/amendments")) {
      if (!ref.equals(amendment.path("recordRef").asText()) || !"ADOPTED".equals(amendment.path("disposition").asText())
          || !"ACCEPT".equals(amendment.at("/independentReview/decision").asText())) continue;
      JsonNode locator = amendment.path("changes").path(slot); if (!locator.isObject()) continue;
      JsonNode unit = null; for (JsonNode row : packet.path("codeUnits")) if (row.path("unitRef").equals(locator.path("unitRef"))) unit = row;
      if (unit == null || !locator.path("startLine").isIntegralNumber() || !locator.path("endLine").isIntegralNumber()) continue;
      int first = locator.path("startLine").asInt(), last = locator.path("endLine").asInt();
      if (first < unit.path("startLine").asInt() || last > unit.path("endLine").asInt() || last < first) continue;
      for (JsonNode body : packet.path("sourceUnits")) if (body.path("sourceRef").equals(unit.path("sourceRef")) && body.path("text").isTextual()) {
        String[] lines = body.path("text").asText().split("\n", -1); if (first < 1 || last > lines.length) continue;
        String quote = String.join("\n", java.util.Arrays.copyOfRange(lines, first - 1, last));
        if (!quote.isBlank() && value.at(slot).path("sourceRef").equals(unit.path("sourceRef")) && quote.equals(value.at(slot).path("quote").asText())) return true;
      }
    }
    return false;
  }

  /** Called only after exact stored sessions, raw captures and their source packet are authenticated. */
  static void projectNativeFieldCorrections(ObjectNode view, ArrayNode goals, ArrayNode sessions) {
    view.remove("nativeCorrections");
    appendNativeFieldCorrections(view,goals,sessions);
  }

  private static void appendNativeFieldCorrections(ObjectNode view, ArrayNode goals, ArrayNode sessions) {
    appendNativeFieldCorrections(view,goals,sessions,null);
  }
  private static void appendNativeFieldCorrections(ObjectNode view, ArrayNode goals, ArrayNode sessions,
      RetainedReferenceProtection retainedProtection) {
    Map<String,ObjectNode> byScope=index(goals,"scopeRef");
    ObjectNode layer;
    if (view.path("nativeCorrections") instanceof ObjectNode existing) layer = existing;
    else layer = view.putObject("nativeCorrections").put("schemaVersion","native-reviewed-field-corrections");
    ArrayNode amendments=layer.withArray("amendments"), candidates=layer.withArray("candidates");
    ObjectNode currentDefinitions=layer.with("currentDefinitions");
    Set<String> applied=new HashSet<>();
    for(JsonNode rawSession:sessions) {
      ObjectNode session=asObject(rawSession), goal=byScope.get(text(session,"sessionRef"));
      if(goal==null)throw invalid("NATIVE_CORRECTION_SCOPE_UNKNOWN");
      ObjectNode base=object(goal,"input"), map=object(goal,"sourceMap");
      if (map.has("nativeTypePolicy")) {
        projectNativeTypeSession(view, goal, session, layer, applied,retainedProtection);
        continue;
      }
      if (map.has("nativeRepairPolicy")) {
        projectNativeRepairSession(view, goal, session, layer, applied,retainedProtection);
        continue;
      }
      ObjectNode origin=object(map,"nativeCorrectionOrigin");
      String ref=text(origin,"recordRef"), field=text(origin,"fieldPath").substring(1);
      Map<String,ObjectNode> selected=index(array(base,"records"),"recordRef");
      ObjectNode definition=object(selected.get(ref),"value");
      if(!hash(definition).equals(text(origin,"nativeValueSha256"))
          || !hash(definition.path(field)).equals(text(origin,"beforeSha256")))throw invalid("NATIVE_CORRECTION_PREIMAGE_DRIFT");
      Map<String,ObjectNode> units=index(array(base,"codeUnits"),"unitRef");
      ArrayNode rows=array(session,"readings");
      if(rows.size()%2!=0)throw invalid("NATIVE_CORRECTION_PAIR_REQUIRED");
      for(int i=0;i<rows.size();i+=2) {
        ObjectNode proposalRow=asObject(rows.get(i)), checkRow=asObject(rows.get(i+1));
        ObjectNode proposal=object(proposalRow,"outcome"), check=object(checkRow,"outcome");
        ObjectNode proposalInput=asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(proposal,"request"),"inputBase64"))));
        ObjectNode checkInput=asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(check,"request"),"inputBase64"))));
        var prepared=OntologyRefinementMaterial.prepareScopedLive("CORRECT",proposalInput,object(object(proposal,"metadata"),"sourceMap"));
        var checked=OntologyRefinementMaterial.prepareScopedLive("CHECK",checkInput,object(object(check,"metadata"),"sourceMap"));
        ObjectNode response=OntologyRefinementMaterial.parseScopedLive(prepared,JSON.encodeCanonical(object(proposal,"response")));
        ObjectNode verdicts=OntologyRefinementMaterial.parseScopedLive(checked,JSON.encodeCanonical(object(check,"response")));
        if(!response.equals(checkInput.path("actualProposal")) || !OntologyRefinementMaterial.scopedLiveAtoms(response).equals(checkInput.path("atoms")))
          throw invalid("NATIVE_CORRECTION_PROPOSAL_DRIFT");
        ArrayNode issues=OntologyRefinementMaterial.validateTypedScopedProposalIssues(prepared,response);
        issues.addAll(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,verdicts));
        int matching=0;
        for(JsonNode atom:checkInput.path("atoms"))if("RECORD_FIELD".equals(atom.at("/value/statement/kind").asText())
            && ref.equals(atom.at("/value/statement/targetRef").asText()) && field.equals(atom.at("/value/statement/field").asText()))matching++;
        for(JsonNode atom:checkInput.path("atoms")) {
          JsonNode statement=atom.at("/value/statement");String atomRef=text(atom,"atomRef");
          ObjectNode verdict=object(object(verdicts,"atomicReviews"),atomRef);
          ObjectNode receipt=candidates.addObject().put("recordRef",ref).put("field",field).put("atomRef",atomRef)
              .put("proposalTaskRef",text(proposal,"taskKey")).put("checkTaskRef",text(check,"taskKey"));
          String problem=null;
          if(!"RECORD_FIELD".equals(statement.path("kind").asText()) || !ref.equals(statement.path("targetRef").asText())
              || !field.equals(statement.path("field").asText()) || !statement.path("value").isTextual() || matching!=1)
            problem="NATIVE_CORRECTION_FIELD_PERMISSION";
          for(JsonNode issue:issues)if(atomRef.equals(issue.path("atomRef").asText())
              || atom.path("questionRef").equals(issue.path("questionRef")))problem="NATIVE_CORRECTION_INVALID_ATOM";
          if(!"ACCEPT".equals(verdict.path("decision").asText()))problem="NATIVE_CORRECTION_NOT_INDEPENDENTLY_ACCEPTED";
          if(!validLiveEvidence(statement.path("evidence"),units) || !validLiveEvidence(verdict.path("evidence"),units)
              || !safeLiveStatement(statement) || !safeLiveStatement(verdict))problem="NATIVE_CORRECTION_EVIDENCE_OR_SAFETY";
          if(problem!=null){receipt.put("disposition","ISOLATED").put("reason",problem);continue;}
          ObjectNode after=definition.deepCopy();after.set(field,statement.path("value").deepCopy());
          if(retainedProtection!=null && retainedProtection.impacts(ref,definition,after)) {
            receipt.put("disposition","ISOLATED").put("reason","RETAINED_CORE_IMPACT_NOT_REVIEWED");continue;
          }
          if(!applied.add(ref+"/"+field))throw invalid("NATIVE_CORRECTION_DUPLICATE_ACCEPTED_FIELD");
          currentDefinitions.set(ref,after);
          int found=0;
          for(JsonNode record:view.at("/effectiveCatalog/records"))if(ref.equals(record.path("id").asText())) {
            if(!record.path(field).equals(definition.path(field)))throw invalid("NATIVE_CORRECTION_PUBLIC_PREIMAGE_DRIFT");
            ((ObjectNode)record).set(field,statement.path("value").deepCopy());found++;
          }
          if(found!=1)throw invalid("NATIVE_CORRECTION_PUBLIC_TARGET_AMBIGUOUS");
          for(JsonNode bucket:view.path("effectiveCatalog"))if(bucket.isArray())for(JsonNode row:bucket)
            if(row.isObject() && ref.equals(row.path("id").asText()))((ObjectNode)row).set(field,statement.path("value").deepCopy());
          receipt.put("disposition","ADOPTED");receipt.set("before",definition.path(field).deepCopy());receipt.set("after",statement.path("value").deepCopy());
          receipt.set("evidence",statement.path("evidence").deepCopy());receipt.set("independentReview",verdict.deepCopy());
          receipt.put("proposalRawSha256",hash(decode(object(proposalRow,"raw"),"capturedUtf8Base64")))
              .put("checkRawSha256",hash(decode(object(checkRow,"raw"),"capturedUtf8Base64")));
          amendments.add(receipt.deepCopy());
        }
      }
    }
  }

  /** Pure projection after caller authentication; the two original answers are never rewritten. */
  private static void projectNativeRelationSetSession(ObjectNode view,ObjectNode goal,ObjectNode session,
      Set<String> applied,RetainedReferenceProtection retainedProtection) {
    ObjectNode base=object(goal,"input"),map=object(goal,"sourceMap"),wire=object(map,"nativeRepairPolicy");
    var target=OntologyRecordCorrectionPolicy.reopenNativeRelationSet(object(map,"nativeRelationSetPolicy"));
    String ref=target.recordRef();if(!target.basePolicy().equals(wire)||!target.stableIdentity().equals(goal.path("stableIdentity").asText()))throw invalid("RELATION_SET_ADOPTION_PERMISSION_DRIFT");
    ObjectNode selected=index(array(base,"records"),"recordRef").get(ref);if(selected==null)throw invalid("RELATION_SET_ADOPTION_TARGET_MISSING");ObjectNode before=object(selected,"value");
    ArrayNode readings=array(session,"readings");if(readings.size()!=2)throw invalid("RELATION_SET_ADOPTION_EXACT_PAIR_REQUIRED");
    ObjectNode correctCapture=asObject(readings.get(0)),checkCapture=asObject(readings.get(1)),correct=object(correctCapture,"outcome"),check=object(checkCapture,"outcome");
    ObjectNode correctMap=object(object(correct,"metadata"),"sourceMap"),checkMap=object(object(check,"metadata"),"sourceMap");
    if(!"CORRECT".equals(correctMap.at("/scopedReadingTask/stage").asText())||!"CHECK".equals(checkMap.at("/scopedReadingTask/stage").asText())
        ||text(correct,"taskKey").equals(text(check,"taskKey")))throw invalid("RELATION_SET_ADOPTION_STAGE_DRIFT");
    for(ObjectNode actual:List.of(correctMap,checkMap)) {
      ObjectNode comparable=actual.deepCopy(),expected=map.deepCopy();
      comparable.remove(List.of("scopedReadingTask","recordCorrection","nativeRelationSetCheckMode","nativeRelationSetModelProjection"));
      expected.remove(List.of("scopedReadingTask","recordCorrection","nativeRelationSetCheckMode","nativeRelationSetModelProjection"));
      if(!comparable.equals(expected))throw invalid("RELATION_SET_ADOPTION_SOURCE_MAP_DRIFT");
      for(String field:List.of("scopeRef","scopeTaskRefs","modelConfiguration","protocolVersion"))
        if(!actual.at("/scopedReadingTask/"+field).equals(map.at("/scopedReadingTask/"+field)))throw invalid("RELATION_SET_ADOPTION_SCOPE_DRIFT");
    }
    ObjectNode correctInput=OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(correct,"request"),"inputBase64")))),correctMap);
    ObjectNode checkInput=OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(check,"request"),"inputBase64")))),checkMap);
    for(String field:List.of("scopeRef","sourceBasis","records","questions","allowedChanges","acceptedRecords","sourceMenu","sourceUnits","codeUnits","taskContexts","knownIssues"))
      if(!hash(base.path(field)).equals(hash(correctInput.path(field)))||!hash(correctInput.path(field)).equals(hash(checkInput.path(field))))throw invalid("RELATION_SET_ADOPTION_CONTEXT_DRIFT");
    var proposed=OntologyRefinementMaterial.prepareScopedLive("CORRECT",correctInput,correctMap);var checked=OntologyRefinementMaterial.prepareScopedLive("CHECK",checkInput,checkMap);
    ObjectNode proposal=OntologyRefinementMaterial.parseScopedLive(proposed,JSON.encodeCanonical(object(correct,"response"))),review=OntologyRefinementMaterial.parseScopedLive(checked,JSON.encodeCanonical(object(check,"response")));
    if(!JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(correctCapture,"raw"),"capturedUtf8Base64"))).equals(proposal)
        ||!JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(checkCapture,"raw"),"capturedUtf8Base64"))).equals(review)
        ||!proposal.equals(checkInput.path("actualProposal"))||!OntologyRefinementMaterial.scopedLiveAtoms(proposal).equals(checkInput.path("atoms")))throw invalid("RELATION_SET_ADOPTION_RAW_OR_PROPOSAL_DRIFT");
    if(!safeLiveStatement(proposal)||!safeLiveStatement(review))throw invalid("RELATION_SET_ADOPTION_PRIVATE_CONTENT");
    if(!OntologyRefinementMaterial.validateTypedScopedProposalIssues(proposed,proposal).isEmpty()
        ||!OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,review).isEmpty())throw invalid("RELATION_SET_ADOPTION_NOT_ACCEPTED");
    ObjectNode after=target.materializeReviewed(before,proposal,proposed.input(),review);
    if(retainedProtection!=null&&retainedProtection.impacts(ref,before,after))throw invalid("RETAINED_CORE_IMPACT_NOT_REVIEWED");
    String replacementId="relation-set-replacement:"+hash(N.arrayNode().add(ref).add(hash(before)).add(hash(proposal)).add(hash(review)));
    ObjectNode layer=object(view,"nativeCorrections");
    for(JsonNode prior:layer.path("relationSetReplacements"))if(ref.equals(prior.path("recordRef").asText())) {
      if(replacementId.equals(prior.path("replacementId").asText())&&after.equals(prior.path("after"))&&"ADOPTED".equals(prior.path("disposition").asText()))return;
      throw invalid("RELATION_SET_ADOPTION_ALREADY_REPLACED");
    }
    ObjectNode catalog=object(view,"effectiveCatalog"),existing=null;
    for(JsonNode row:catalog.path("records"))if(ref.equals(row.path("id").asText())) {if(existing!=null)throw invalid("RELATION_SET_PUBLIC_TARGET_AMBIGUOUS");existing=asObject(row);}
    if(existing==null)throw invalid("RELATION_SET_PUBLIC_TARGET_MISSING");
    var originalFields=before.fields();while(originalFields.hasNext()){var f=originalFields.next();if(!f.getValue().equals(existing.path(f.getKey())))throw invalid("RELATION_SET_PUBLIC_PREIMAGE_DRIFT");}
    List<ObjectNode> newRows=new ArrayList<>();Set<String> ids=new HashSet<>();for(JsonNode row:catalog.path("records"))ids.add(row.path("id").asText());
    for(JsonNode definition:after.path("relations")) {
      String id=text(definition,"recordRef");if(!ids.add(id))throw invalid("RELATION_SET_PUBLIC_ID_COLLISION");
      ObjectNode row=object(asObject(definition),"definition").deepCopy().put("id",id).put("key",id).put("kind","relations")
          .put("name",definition.at("/definition/businessName").asText()).put("originRecordRef",ref);
      row.set("nativeRef",definition.path("definitionRef").deepCopy());newRows.add(row);
    }
    ArrayNode records=replaceRelationSetCatalogRows(array(catalog,"records"),ref,newRows),relations=replaceRelationSetCatalogRows(array(catalog,"relations"),ref,newRows);
    ObjectNode receipt=N.objectNode().put("recordRef",ref).put("beforeSha256",hash(before)).put("replacementId",replacementId)
        .put("disposition","ADOPTED").put("originalDisposition","SUPERSEDED").put("stableIdentity",target.stableIdentity())
        .put("proposalTaskRef",text(correct,"taskKey")).put("checkTaskRef",text(check,"taskKey"))
        .put("proposalSha256",hash(proposal)).put("checkSha256",hash(review))
        .put("proposalRawSha256",hash(decode(object(correctCapture,"raw"),"capturedUtf8Base64")))
        .put("checkRawSha256",hash(decode(object(checkCapture,"raw"),"capturedUtf8Base64")));
    receipt.set("after",after);receipt.set("independentReview",review.deepCopy());
    ObjectNode endpointWitnesses=receipt.putObject("endpointDefinitionWitnesses");
    Map<String,ObjectNode> checkedRecords=index(array(checked.input(),"records"),"recordRef");
    for(JsonNode relation:after.path("relations"))for(String side:List.of("from","to")) {
      String endpoint=relation.at("/definition/"+side+"Ref").asText();ObjectNode supplied=checkedRecords.get(endpoint);
      if(supplied==null||!supplied.path("nativeRef").isObject()
          ||!supplied.path("nativeRef").equals(relation.at("/definition/"+side+"EntityRef")))throw invalid("RELATION_SET_ENDPOINT_WITNESS_MISSING_OR_DIFFERENT");
      ObjectNode witness=N.objectNode().put("valueSha256",hash(object(supplied,"value")));witness.set("nativeRef",supplied.path("nativeRef").deepCopy());
      if(endpointWitnesses.has(endpoint)&&!endpointWitnesses.path(endpoint).equals(witness))throw invalid("RELATION_SET_ENDPOINT_WITNESS_CONFLICT");
      endpointWitnesses.set(endpoint,witness);
    }
    if(!applied.add(ref))throw invalid("RELATION_SET_DUPLICATE_ACCEPTED_TARGET");
    catalog.set("records",records);catalog.set("relations",relations);layer.withArray("relationSetReplacements").add(receipt);
    layer.with("currentDefinitions").remove(ref);layer.with("relationSetReplacementIndex").put(ref,replacementId);
  }

  private static ArrayNode replaceRelationSetCatalogRows(ArrayNode original,String target,List<ObjectNode> replacements) {
    ArrayNode result=N.arrayNode();int found=0;for(JsonNode row:original) {
      if(target.equals(row.path("id").asText())) {found++;replacements.forEach(value->result.add(value.deepCopy()));}else result.add(row.deepCopy());
    }
    if(found!=1)throw invalid("RELATION_SET_PUBLIC_TARGET_MISSING_OR_DUPLICATE");return result;
  }

  private static void projectNativeRepairSession(ObjectNode view, ObjectNode goal, ObjectNode session,
      ObjectNode layer, Set<String> applied) {
    projectNativeRepairSession(view,goal,session,layer,applied,null);
  }
  private static void projectNativeRepairSession(ObjectNode view, ObjectNode goal, ObjectNode session,
      ObjectNode layer, Set<String> applied,RetainedReferenceProtection retainedProtection) {
    if(OntologyRefinementMaterial.usesRelationSetRepair(object(goal,"sourceMap"))) {
      projectNativeRelationSetSession(view,goal,session,applied,retainedProtection);return;
    }
    ObjectNode base = object(goal, "input"), map = object(goal, "sourceMap"), wire = object(map, "nativeRepairPolicy");
    var policy = OntologyRecordCorrectionPolicy.reopenNativeRepair(wire);
    String ref = text(wire, "recordRef");
    if (!text(wire, "stableIdentity").equals(text(goal, "stableIdentity"))) throw invalid("NATIVE_REPAIR_IDENTITY_DRIFT");
    ObjectNode selected = index(array(base, "records"), "recordRef").get(ref);
    if (selected == null) throw invalid("NATIVE_REPAIR_TARGET_MISSING");
    ObjectNode before = object(selected, "value");
    ArrayNode readings = array(session, "readings"), candidates = array(layer, "candidates"), amendments = array(layer, "amendments");
    if (readings.isEmpty() || readings.size() % 2 != 0) throw invalid("NATIVE_REPAIR_PAIR_REQUIRED");
    for (int index = 0; index < readings.size(); index += 2) {
      ObjectNode proposalRow = asObject(readings.get(index)), checkRow = asObject(readings.get(index + 1));
      ObjectNode proposal = object(proposalRow, "outcome"), check = object(checkRow, "outcome");
      ObjectNode input = asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(proposal, "request"), "inputBase64"))));
      ObjectNode checkInput = asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(check, "request"), "inputBase64"))));
      ObjectNode proposalMap = object(object(proposal, "metadata"), "sourceMap"), checkMap = object(object(check, "metadata"), "sourceMap");
      if(OntologyRefinementMaterial.numberedNativeSources(proposalMap))input=OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(input,proposalMap);
      if(OntologyRefinementMaterial.numberedNativeSources(checkMap))checkInput=OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(checkInput,checkMap);
      if (!wire.equals(proposalMap.path("nativeRepairPolicy")) || !wire.equals(checkMap.path("nativeRepairPolicy"))
          || text(proposal, "taskKey").equals(text(check, "taskKey"))) throw invalid("NATIVE_REPAIR_POLICY_OR_CHECK_DRIFT");
      for (String field : List.of("scopeRef", "sourceBasis", "records", "questions", "allowedChanges", "acceptedRecords", "sourceMenu", "sourceUnits", "codeUnits", "taskContexts", "knownIssues"))
        if (!base.path(field).equals(input.path(field)) || !input.path(field).equals(checkInput.path(field)))
          throw invalid("NATIVE_REPAIR_CONTEXT_DRIFT");
      var prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, proposalMap);
      var checked = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput, checkMap);
      ObjectNode response = OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(object(proposal, "response")));
      ObjectNode verdicts = OntologyRefinementMaterial.parseScopedLive(checked, JSON.encodeCanonical(object(check, "response")));
      verdicts=OntologyRefinementMaterial.nativeReviewForAdoption(checked,verdicts);
      if (!response.equals(checkInput.path("actualProposal")) || !OntologyRefinementMaterial.scopedLiveAtoms(response).equals(checkInput.path("atoms")))
        throw invalid("NATIVE_REPAIR_PROPOSAL_DRIFT");
      ArrayNode issues = OntologyRefinementMaterial.validateTypedScopedProposalIssues(prepared, response);
      issues.addAll(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked, verdicts));
      int matching = 0;
      for (JsonNode atom : checkInput.path("atoms"))
        if ("NATIVE_REPAIR".equals(atom.at("/value/statement/kind").asText()) && ref.equals(atom.at("/value/statement/targetRef").asText())) matching++;
      for (JsonNode atom : checkInput.path("atoms")) {
        String atomRef = text(atom, "atomRef"); JsonNode statement = atom.at("/value/statement");
        ObjectNode verdict = object(object(verdicts, "atomicReviews"), atomRef);
        ObjectNode receipt = candidates.addObject().put("recordRef", ref).put("atomRef", atomRef)
            .put("proposalTaskRef", text(proposal, "taskKey")).put("checkTaskRef", text(check, "taskKey"));
        String problem = matching != 1 || !"NATIVE_REPAIR".equals(statement.path("kind").asText())
            || !ref.equals(statement.path("targetRef").asText()) ? "NATIVE_REPAIR_TARGET_PERMISSION" : null;
        for (JsonNode issue : issues) if (atomRef.equals(issue.path("atomRef").asText()) || atom.path("questionRef").equals(issue.path("questionRef")))
          problem = "NATIVE_REPAIR_INVALID_ATOM";
        if (!"ACCEPT".equals(verdict.path("decision").asText())) problem = "NATIVE_REPAIR_NOT_INDEPENDENTLY_ACCEPTED";
        if (!safeLiveStatement(statement) || !safeLiveStatement(verdict)
            || verdicts.has("recordReview") && !safeLiveStatement(verdicts.path("recordReview"))) problem = "NATIVE_REPAIR_PRIVATE_CONTENT";
        if(verdicts.has("recordReview") && safeLiveStatement(verdicts.path("recordReview")))receipt.set("recordReview",verdicts.path("recordReview").deepCopy());
        if(verdicts.has("programCitationReview"))receipt.set("programCitationReview",verdicts.path("programCitationReview").deepCopy());
        Map<String,ObjectNode> evidenceUnits = index(array(input, "codeUnits"), "unitRef");
        if (!validLiveEvidence(statement.path("evidence"), evidenceUnits) || !validLiveEvidence(verdict.path("evidence"), evidenceUnits))
          problem = "NATIVE_REPAIR_EVIDENCE_INVALID";
        if (problem != null) { receipt.put("disposition", "ISOLATED").put("reason", problem); continue; }
        ObjectNode after = policy.applyWithSources(before, object(asObject(statement), "changes"), input);
        if(retainedProtection!=null && retainedProtection.impacts(ref,before,after)) {
          receipt.put("disposition","ISOLATED").put("reason","RETAINED_CORE_IMPACT_NOT_REVIEWED");continue;
        }
        if (!applied.add(ref)) throw invalid("NATIVE_REPAIR_DUPLICATE_ACCEPTED_TARGET");
        ObjectNode projected = null;
        for (JsonNode record : view.at("/effectiveCatalog/records")) if (ref.equals(record.path("id").asText())) {
          if (projected != null) throw invalid("NATIVE_REPAIR_PUBLIC_TARGET_AMBIGUOUS"); projected = asObject(record);
        }
        if (projected == null) throw invalid("NATIVE_REPAIR_PUBLIC_TARGET_MISSING");
        var originalFields = before.fields();
        while (originalFields.hasNext()) {
          var field = originalFields.next();
          if (!field.getValue().equals(projected.path(field.getKey()))) throw invalid("NATIVE_REPAIR_PUBLIC_PREIMAGE_DRIFT");
        }
        boolean directionOnly = "ontology-native-source-direction-repair-policy".equals(wire.path("schemaVersion").asText());
        ObjectNode replacement = directionOnly ? projectNativeSourceDirectionAfter(projected, after, wire, view) : projected.deepCopy();
        if (!directionOnly) after.fields().forEachRemaining(field -> replacement.set(field.getKey(), field.getValue().deepCopy()));
        for (String[] endpoint : new String[][] {{"/fromEntityRef", "from", "fromRef"}, {"/toEntityRef", "to", "toRef"}})
          if (statement.path("changes").has(endpoint[0])) {
            String selectedRef = statement.path("changes").path(endpoint[0]).asText();
            replacement.put(endpoint[1], selectedRef).put(endpoint[2], selectedRef);
          }
        if (statement.path("changes").has("/businessName") && after.path("businessName").isTextual()) replacement.set("name", after.path("businessName"));
        for (JsonNode bucket : view.path("effectiveCatalog")) if (bucket.isArray()) for (int row = 0; row < bucket.size(); row++)
          if (ref.equals(bucket.get(row).path("id").asText())) ((ArrayNode) bucket).set(row, replacement.deepCopy());
        object(layer, "currentDefinitions").set(ref, after);
        receipt.put("disposition", "ADOPTED").put("beforeSha256", hash(before)).put("afterSha256", hash(after));
        receipt.set("changes", statement.path("changes").deepCopy()); receipt.set("evidence", statement.path("evidence").deepCopy());
        receipt.set("independentReview", verdict.deepCopy());
        if(verdicts.has("recordReview"))receipt.set("recordReview",verdicts.path("recordReview").deepCopy());
        receipt.put("proposalRawSha256", hash(decode(object(proposalRow, "raw"), "capturedUtf8Base64")))
            .put("checkRawSha256", hash(decode(object(checkRow, "raw"), "capturedUtf8Base64")));
        amendments.add(receipt.deepCopy());
      }
    }
  }

  /** Rebuilds only generated endpoint addresses from the authenticated original pair and accepted raw choice. */
  private static ObjectNode projectNativeSourceDirectionAfter(ObjectNode current, ObjectNode after,
      ObjectNode policy, ObjectNode view) {
    if (!"ontology-native-source-direction-repair-policy".equals(policy.path("schemaVersion").asText())
        || !policy.path("recordRef").equals(current.path("id")))
      throw invalid("NATIVE_DIRECTION_TARGET_DIFFERS");
    ObjectNode endpoints = OntologyNativeReadingHandoff.projectSourceDirectionEndpoints(
        object(policy, "sourceDirectionContext"), after);
    Map<String, String> addresses = new HashMap<>();
    for (JsonNode origin : view.path("origins")) {
      if (!origin.path("nativeRef").isObject() || origin.path("recordRef").asText().isBlank())
        throw invalid("NATIVE_DIRECTION_ORIGIN_INVALID");
      String key = hash(origin.path("nativeRef")), id = origin.path("recordRef").asText();
      String previous = addresses.putIfAbsent(key, id);
      if (previous != null && !previous.equals(id)) throw invalid("NATIVE_DIRECTION_ORIGIN_AMBIGUOUS");
    }
    ObjectNode replacement = current.deepCopy();
    after.fields().forEachRemaining(field -> replacement.set(field.getKey(), field.getValue().deepCopy()));
    for (String[] field : new String[][] {{"fromEntityRef", "fromRef", "from"}, {"toEntityRef", "toRef", "to"}}) {
      String endpoint = addresses.get(hash(endpoints.path(field[0])));
      if (endpoint == null) throw invalid("NATIVE_DIRECTION_DEPENDENCY_UNAVAILABLE");
      replacement.put(field[1], endpoint);
      if (replacement.has(field[2])) replacement.put(field[2], endpoint);
    }
    return replacement;
  }

  private record NativeRepairPair(ObjectNode input, ObjectNode checkInput, ObjectNode proposal, ObjectNode check,
      ObjectNode response, ObjectNode verdicts, ArrayNode issues, ObjectNode proposalRow, ObjectNode checkRow) {}

  /** Pure finite projection. Only an authenticated publication owner can issue an adoption capability. */
  static ObjectNode sourceDirectionSlice(ObjectNode wire, ObjectNode proposalRow, ObjectNode checkRow) {
    if (!"ontology-native-source-direction-repair-policy".equals(wire.path("schemaVersion").asText()))
      throw invalid("CUMULATIVE_DIRECTION_POLICY");
    ObjectNode proposal = object(proposalRow, "outcome");
    ObjectNode map = object(object(proposal, "metadata"), "sourceMap");
    ObjectNode base = asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(proposal, "request"), "inputBase64"))));
    if (base.has("programRefs")) base = OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(base, map);
    NativeRepairPair pair = readNativeRepairPair(base, wire, "nativeRepairPolicy", proposalRow, checkRow);
    for (ObjectNode row : List.of(proposalRow, checkRow)) {
      ObjectNode outcome = object(row, "outcome"), raw = object(row, "raw");
      byte[] captured = decode(raw, "capturedUtf8Base64");
      if (!"COMPLETE".equals(raw.path("status").asText()) || raw.path("actualBytes").asLong(-1) != captured.length
          || raw.has("capturedSha256") && !hash(captured).equals(raw.path("capturedSha256").asText())
          || !JSON.parseStrictJson(ImmutableBytes.copyOf(captured)).equals(outcome.path("response")))
        throw invalid("CUMULATIVE_DIRECTION_RAW_DRIFT");
      boolean isCheck = row == checkRow;
      var prepared = OntologyRefinementMaterial.prepareScopedLive(isCheck ? "CHECK" : "CORRECT",
          isCheck ? pair.checkInput() : pair.input(), object(object(outcome, "metadata"), "sourceMap"));
      ObjectNode request = object(outcome, "request");
      if (!java.util.Arrays.equals(decode(request, "inputBase64"), prepared.request().untrustedInputJson().copyToByteArray())
          || !java.util.Arrays.equals(decode(request, "schemaBase64"), prepared.request().outputJsonSchema().copyToByteArray())
          || !request.path("systemInstructions").asText().equals(prepared.request().systemInstructions()))
        throw invalid("CUMULATIVE_DIRECTION_REQUEST_DRIFT");
    }
    // This finite path consumes the original authenticated source packet, not supplementary grants.
    if (!map.path("supplementAuthorization").isEmpty() || !map.path("supplementUnits").isEmpty())
      throw invalid("CUMULATIVE_DIRECTION_SUPPLEMENT_SCOPE_UNSUPPORTED");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", pair.input(), map);
    if (!OntologyRefinementMaterial.validateTypedScopedProposalIssues(prepared, pair.response()).isEmpty())
      throw invalid("CUMULATIVE_DIRECTION_INVALID_PROPOSAL");
    ArrayNode atoms = OntologyRefinementMaterial.scopedLiveAtoms(pair.response());
    if (atoms.size() != 1) throw invalid("CUMULATIVE_DIRECTION_ATOM_COUNT");
    ObjectNode atom = asObject(atoms.get(0)), statement = object(object(atom, "value"), "statement");
    String ref = text(wire, "recordRef"), atomRef = text(atom, "atomRef");
    ObjectNode changes = object(statement, "changes");
    if (!"NATIVE_REPAIR".equals(statement.path("kind").asText()) || !ref.equals(statement.path("targetRef").asText())
        || changes.size() != 1 || !changes.has("/direction")) throw invalid("CUMULATIVE_DIRECTION_PERMISSION");
    ObjectNode verdict = object(object(pair.verdicts(), "atomicReviews"), atomRef);
    ObjectNode whole = object(pair.verdicts(), "recordReview");
    for (JsonNode unanswered : pair.verdicts().path("unansweredRequirements"))
      if (!unanswered.isEmpty()) throw invalid("CUMULATIVE_DIRECTION_UNANSWERED");
    if (!"ACCEPT".equals(verdict.path("decision").asText()) || !ref.equals(whole.path("recordRef").asText()))
      throw invalid("CUMULATIVE_DIRECTION_NOT_ACCEPTED");
    ObjectNode before = null;
    for (JsonNode row : pair.input().path("records")) if (ref.equals(row.path("recordRef").asText())) {
      if (before != null) throw invalid("CUMULATIVE_DIRECTION_DUPLICATE_TARGET");
      before = object(asObject(row), "value");
    }
    if (before == null) throw invalid("CUMULATIVE_DIRECTION_TARGET_MISSING");
    var policy = OntologyRecordCorrectionPolicy.reopenNativeRepair(wire);
    ObjectNode after = policy.applyWithSources(before, changes, pair.input());
    if (!hash(after).equals(whole.path("valueSha256").asText())) throw invalid("CUMULATIVE_DIRECTION_AFTER_DRIFT");
    Map<String, ObjectNode> units = index(array(pair.input(), "codeUnits"), "unitRef");
    if (!safeLiveStatement(statement) || !safeLiveStatement(verdict) || !safeLiveStatement(whole)
        || !validLiveEvidence(statement.path("evidence"), units) || !validLiveEvidence(verdict.path("evidence"), units)
        || !validLiveEvidence(whole.path("evidence"), units)) throw invalid("CUMULATIVE_DIRECTION_EVIDENCE");
    for (JsonNode issue : whole.path("remainingIssues")) {
      String path = issue.path("fieldPath").asText();
      if (!path.startsWith("/cardinality/") || before.at(path).isMissingNode() || !before.at(path).equals(after.at(path)))
        throw invalid("CUMULATIVE_DIRECTION_OTHER_ISSUE");
    }
    for (JsonNode issue : pair.issues()) {
      if ("WHOLE_RECORD_NOT_ACCEPTED".equals(issue.path("problem").asText())) {
        if (!"REJECT".equals(whole.path("decision").asText()) || whole.path("remainingIssues").isEmpty())
          throw invalid("CUMULATIVE_DIRECTION_WHOLE_REJECTION_UNEXPLAINED");
      } else {
        boolean explicitRemaining = false;
        for (JsonNode remaining : whole.path("remainingIssues"))
          if (issue.path("fieldPath").equals(remaining.path("fieldPath"))
              && issue.path("problem").equals(remaining.path("problem"))
              && issue.path("problemCode").equals(remaining.path("problemCode"))) explicitRemaining = true;
        if (!explicitRemaining || "WHOLE_RECORD_ISSUE_LOCATION_INVALID".equals(issue.path("problem").asText()))
          throw invalid("CUMULATIVE_DIRECTION_OTHER_ISSUE");
      }
    }
    ObjectNode endpoints = OntologyNativeReadingHandoff.projectSourceDirectionEndpoints(object(wire, "sourceDirectionContext"), after);
    ObjectNode slice = N.objectNode().put("sourceRecordRef", ref).put("direction", text(after, "direction"))
        .put("beforeSha256", hash(before)).put("afterSha256", hash(after))
        .put("proposalTaskRef", text(pair.proposal(), "taskKey")).put("checkTaskRef", text(pair.check(), "taskKey"))
        .put("wholeRecordAccepted", false).put("disposition", "ADOPTED_FIELDS_ONLY");
    slice.set("fromEntityRef", endpoints.path("fromEntityRef")); slice.set("toEntityRef", endpoints.path("toEntityRef"));
    slice.putArray("acceptedFieldPaths").add("/direction");
    slice.set("atomicReview", verdict.deepCopy()); slice.set("recordReview", whole.deepCopy());
    slice.put("proposalRawSha256", hash(decode(object(proposalRow, "raw"), "capturedUtf8Base64")))
        .put("checkRawSha256", hash(decode(object(checkRow, "raw"), "capturedUtf8Base64")));
    return slice;
  }

  private static NativeRepairPair readNativeRepairPair(ObjectNode base, ObjectNode wire, String policyKey,
      ObjectNode proposalRow, ObjectNode checkRow) {
    ObjectNode proposal = object(proposalRow, "outcome"), check = object(checkRow, "outcome");
    ObjectNode input = asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(proposal, "request"), "inputBase64"))));
    ObjectNode checkInput = asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(check, "request"), "inputBase64"))));
    ObjectNode map = object(object(proposal, "metadata"), "sourceMap"), checkMap = object(object(check, "metadata"), "sourceMap");
    if(OntologyRefinementMaterial.numberedNativeSources(map))input=OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(input,map);
    if(OntologyRefinementMaterial.numberedNativeSources(checkMap))checkInput=OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(checkInput,checkMap);
    if (!wire.equals(map.path(policyKey)) || !wire.equals(checkMap.path(policyKey))
        || text(proposal, "taskKey").equals(text(check, "taskKey"))) throw invalid("NATIVE_REPAIR_POLICY_OR_CHECK_DRIFT");
    for (String field : List.of("scopeRef", "sourceBasis", "records", "questions", "allowedChanges", "acceptedRecords", "sourceMenu", "sourceUnits", "codeUnits", "taskContexts", "knownIssues"))
      if (!base.path(field).equals(input.path(field)) || !input.path(field).equals(checkInput.path(field))) throw invalid("NATIVE_REPAIR_CONTEXT_DRIFT");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, map);
    var checked = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput, checkMap);
    if (!text(proposal, "taskKey").equals(prepared.request().taskId()) || !text(check, "taskKey").equals(checked.request().taskId())) throw invalid("NATIVE_REPAIR_TASK_DRIFT");
    ObjectNode response = OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(object(proposal, "response")));
    ObjectNode verdicts = OntologyRefinementMaterial.parseScopedLive(checked, JSON.encodeCanonical(object(check, "response")));
      verdicts=OntologyRefinementMaterial.nativeReviewForAdoption(checked,verdicts);
    if (!response.equals(checkInput.path("actualProposal")) || !OntologyRefinementMaterial.scopedLiveAtoms(response).equals(checkInput.path("atoms"))) throw invalid("NATIVE_REPAIR_PROPOSAL_DRIFT");
    ArrayNode issues = OntologyRefinementMaterial.validateTypedScopedProposalIssues(prepared, response);
    issues.addAll(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked, verdicts));
    return new NativeRepairPair(input, checkInput, proposal, check, response, verdicts, issues, proposalRow, checkRow);
  }

  private static ObjectNode nativeRepairReceipt(ObjectNode layer, JsonNode atom, NativeRepairPair pair) {
    return array(layer, "candidates").addObject().put("recordRef", atom.at("/value/statement/targetRef").asText())
        .put("atomRef", text(atom, "atomRef")).put("proposalTaskRef", text(pair.proposal(), "taskKey"))
        .put("checkTaskRef", text(pair.check(), "taskKey"))
        .put("proposalRawSha256", hash(decode(object(pair.proposalRow(), "raw"), "capturedUtf8Base64")))
        .put("checkRawSha256", hash(decode(object(pair.checkRow(), "raw"), "capturedUtf8Base64")));
  }

  private static String nativeAtomProblem(JsonNode atom, JsonNode statement, JsonNode verdict, NativeRepairPair pair) {
    for (JsonNode issue : pair.issues()) if (atom.path("atomRef").equals(issue.path("atomRef")) || atom.path("questionRef").equals(issue.path("questionRef"))) return "NATIVE_REPAIR_INVALID_ATOM";
    if (!"ACCEPT".equals(verdict.path("decision").asText())) return "NATIVE_REPAIR_NOT_INDEPENDENTLY_ACCEPTED";
    Map<String,ObjectNode> units = index(array(pair.input(), "codeUnits"), "unitRef");
    if (!safeLiveStatement(statement) || !safeLiveStatement(verdict)) return "NATIVE_REPAIR_PRIVATE_CONTENT";
    if (!validLiveEvidence(statement.path("evidence"), units) || !validLiveEvidence(verdict.path("evidence"), units)) return "NATIVE_REPAIR_EVIDENCE_INVALID";
    return null;
  }

  private static void projectNativeTypeSession(ObjectNode view, ObjectNode goal, ObjectNode session,
      ObjectNode layer, Set<String> applied) {
    projectNativeTypeSession(view,goal,session,layer,applied,null);
  }
  private static void projectNativeTypeSession(ObjectNode view, ObjectNode goal, ObjectNode session,
      ObjectNode layer, Set<String> applied,RetainedReferenceProtection retainedProtection) {
    ObjectNode base = object(goal, "input"), wire = object(object(goal, "sourceMap"), "nativeTypePolicy");
    var policy = OntologyRecordCorrectionPolicy.reopenNativeTypes(wire); String ref = text(wire, "recordRef");
    if (!text(wire, "stableIdentity").equals(text(goal, "stableIdentity"))) throw invalid("NATIVE_TYPE_IDENTITY_DRIFT");
    Map<String,ObjectNode> selected = index(array(base, "records"), "recordRef");
    policy.verifyCurrent(object(selected.get(ref), "value"));
    ArrayNode rows = array(session, "readings"); if (rows.isEmpty() || rows.size() % 2 != 0) throw invalid("NATIVE_TYPE_PAIR_REQUIRED");
    Map<String,ObjectNode> adopted = new LinkedHashMap<>();
    Map<String,ObjectNode> adoptedBindings = new LinkedHashMap<>();
    for (int i = 0; i < rows.size(); i += 2) {
      NativeRepairPair pair = readNativeRepairPair(base, wire, "nativeTypePolicy", asObject(rows.get(i)), asObject(rows.get(i + 1)));
      Map<String,List<ObjectNode>> bindings = new LinkedHashMap<>();
      for (JsonNode atom : pair.checkInput().path("atoms")) {
        JsonNode statement = atom.at("/value/statement");
        if (!"NATIVE_TYPE_DEFINITION".equals(statement.path("kind").asText())) continue;
        ObjectNode verdict = object(object(pair.verdicts(), "atomicReviews"), text(atom, "atomRef")), receipt = nativeRepairReceipt(layer, atom, pair);
        String problem = nativeAtomProblem(atom, statement, verdict, pair);
        if(problem==null && retainedProtection!=null && retainedProtection.protects(ref))problem="RETAINED_CORE_IMPACT_NOT_REVIEWED";
        if (problem != null) { receipt.put("disposition", "ISOLATED").put("reason", problem); continue; }
        ObjectNode address = policy.definitionAddress(statement.path("localTypeKey").asText()); String id = text(address, "recordRef");
        ObjectNode definition = N.objectNode();
        for (String field : List.of("name", "meaning", "identity", "scope", "evidence")) definition.set(field, statement.path(field).deepCopy());
        String localKey = statement.path("localTypeKey").asText();
        ObjectNode previous = adopted.get(localKey);
        if (previous != null) {
          boolean unchanged = previous.path("definition").equals(definition);
          receipt.put("disposition", unchanged ? "RETAINED" : "ISOLATED").put("derivedRecordRef", id)
              .put("reason", unchanged ? "NATIVE_TYPE_PREVIOUSLY_ADOPTED" : "NATIVE_TYPE_ACCEPTED_DEFINITION_LOCKED");
          continue;
        }
        if (adopted.size() >= wire.path("maxTypes").asInt()) {
          receipt.put("disposition", "ISOLATED").put("reason", "NATIVE_TYPE_CUMULATIVE_LIMIT"); continue;
        }
        if (!applied.add(id)) throw invalid("NATIVE_TYPE_DUPLICATE_ADOPTION");
        ObjectNode item = layer.withArray("typeDefinitions").addObject().put("recordRef", id).put("originRecordRef", ref)
            .put("localTypeKey", statement.path("localTypeKey").asText());
        item.set("definitionRef", address.path("definitionRef").deepCopy()); item.set("definition", definition);
        receipt.put("disposition", "ADOPTED").put("derivedRecordRef", id); receipt.set("independentReview", verdict.deepCopy()); receipt.set("evidence", statement.path("evidence").deepCopy());
        item.set("receipt", receipt.deepCopy()); adopted.put(statement.path("localTypeKey").asText(), item);
        ObjectNode projected = definition.deepCopy().put("id", id).put("kind", "objects"); projected.set("definitionRef", address.path("definitionRef").deepCopy());
        object(view, "effectiveCatalog").withArray("records").add(projected); object(view, "effectiveCatalog").withArray("objects").add(projected.deepCopy());
        object(layer, "currentDefinitions").set(id, definition.deepCopy()); array(layer, "amendments").add(receipt.deepCopy());
      }
      for (JsonNode atom : pair.checkInput().path("atoms")) {
        JsonNode statement = atom.at("/value/statement"); if (!"NATIVE_TYPE_MEMBER_BINDING".equals(statement.path("kind").asText())) continue;
        ObjectNode verdict = object(object(pair.verdicts(), "atomicReviews"), text(atom, "atomRef")), receipt = nativeRepairReceipt(layer, atom, pair);
        String problem = nativeAtomProblem(atom, statement, verdict, pair); ObjectNode type = adopted.get(statement.path("localTypeKey").asText());
        if(problem==null && retainedProtection!=null && retainedProtection.protects(statement.path("memberRef").asText()))
          problem="RETAINED_CORE_IMPACT_NOT_REVIEWED";
        if (problem == null && type == null) problem = "NATIVE_TYPE_DEFINITION_NOT_ACCEPTED";
        if (problem != null) { receipt.put("disposition", "ISOLATED").put("reason", problem); continue; }
        String member = statement.path("memberRef").asText(), path = statement.path("fieldPath").asText();
        String bindingKey = member + path;
        ObjectNode previousBinding = adoptedBindings.get(bindingKey);
        if (previousBinding != null) {
          boolean unchanged = previousBinding.path("derivedRecordRef").equals(type.path("recordRef"));
          receipt.put("disposition", unchanged ? "RETAINED" : "ISOLATED")
              .put("reason", unchanged ? "NATIVE_TYPE_MEMBER_PREVIOUSLY_ADOPTED" : "NATIVE_TYPE_ACCEPTED_MEMBER_LOCKED");
          continue;
        }
        if (!applied.add(bindingKey)) throw invalid("NATIVE_TYPE_MEMBER_DUPLICATE_ADOPTION");
        receipt.put("disposition", "ADOPTED").put("memberRef", member).put("fieldPath", path).put("derivedRecordRef", text(type, "recordRef"));
        receipt.set("definitionRef", type.path("definitionRef").deepCopy()); receipt.set("independentReview", verdict.deepCopy()); receipt.set("evidence", statement.path("evidence").deepCopy());
        bindings.computeIfAbsent(member, ignored -> new ArrayList<>()).add(receipt);
        adoptedBindings.put(bindingKey, receipt);
      }
      for (var entry : bindings.entrySet()) {
        String member = entry.getKey();
        JsonNode priorCurrent = layer.path("currentDefinitions").path(member);
        ObjectNode before = priorCurrent.isObject() ? asObject(priorCurrent) : object(selected.get(member), "value"), after = before.deepCopy();
        ObjectNode projected = null;
        for (JsonNode record : view.at("/effectiveCatalog/records")) if (member.equals(record.path("id").asText())) { if (projected != null) throw invalid("NATIVE_TYPE_MEMBER_AMBIGUOUS"); projected = asObject(record); }
        if (projected == null) throw invalid("NATIVE_TYPE_MEMBER_MISSING");
        var fields = before.fields(); while (fields.hasNext()) { var field = fields.next(); if (!field.getValue().equals(projected.path(field.getKey()))) throw invalid("NATIVE_TYPE_MEMBER_PREIMAGE_DRIFT"); }
        ObjectNode replacement = projected.deepCopy();
        for (ObjectNode receipt : entry.getValue()) {
          String field = text(receipt, "fieldPath").substring(1), publicField = field.equals("ownerEntityRef") ? "ownerRef" : field.equals("fromEntityRef") ? "fromRef" : "toRef";
          after.set(field, receipt.path("definitionRef").deepCopy()); replacement.set(field, receipt.path("definitionRef").deepCopy()); replacement.put(publicField, text(receipt, "derivedRecordRef"));
          receipt.put("beforeSha256", hash(before));
        }
        for (JsonNode bucket : view.path("effectiveCatalog")) if (bucket.isArray()) for (int row = 0; row < bucket.size(); row++)
          if (member.equals(bucket.get(row).path("id").asText())) ((ArrayNode) bucket).set(row, replacement.deepCopy());
        object(layer, "currentDefinitions").set(member, after);
        for (ObjectNode receipt : entry.getValue()) { receipt.put("afterSha256", hash(after)); array(layer, "amendments").add(receipt.deepCopy()); }
      }
    }
  }

  /** This run's completion/contract is separate from its source run and semantic adoption. */
  static ObjectNode nativeExecutionState(ObjectNode report, ObjectNode view) {
    if (!report.path("unknownStarts").isIntegralNumber() || report.path("unknownStarts").asInt() < 0
        || !report.path("dispositions").isArray()) throw invalid("NATIVE_EXECUTION_STATE_MISSING");
    boolean execution = report.path("unknownStarts").asInt() == 0 && !report.path("dispositions").isEmpty();
    boolean contract = execution, complete = execution;
    Set<String> validContracts = Set.of("CHECKED", "UNRESOLVED", "NEEDS_SOURCE",
        "CORRECTION_ORIGIN_REQUIRED", "CORRECTION_ALLOWANCE_EXHAUSTED");
    for (JsonNode disposition : report.path("dispositions")) {
      String state = disposition.path("state").asText();
      contract &= validContracts.contains(state);
      complete &= "CHECKED".equals(state);
    }
    boolean supported = false;
    for (JsonNode member : view.at("/nativeReviews/members"))
      if ("ADOPTED".equals(member.path("disposition").asText())) supported = true;
    return N.objectNode().put("executionComplete", execution).put("contractComplete", contract)
        .put("requiredScopeComplete", complete)
        .put("semanticReviewState", supported ? "PARTIAL_SUPPORTED" : "CANDIDATE_UNREVIEWED");
  }

  /** Program-only duties stay visible; they are not failed business-reading obligations. */
  static ObjectNode nativeExecutionState(ObjectNode report,ObjectNode view,ObjectNode scopePlan) {
    if(!scopePlan.has("primaryReviewRole"))return nativeExecutionState(report,view);
    if(!"BUSINESS_DEFINITION".equals(scopePlan.path("primaryReviewRole").asText()))throw invalid("NATIVE_REVIEW_ROLE_DIFFERS");
    Map<String,JsonNode> scopes=new LinkedHashMap<>();
    for(JsonNode scope:scopePlan.path("scopes"))if(scopes.putIfAbsent(text(scope,"scopeRef"),scope)!=null)
      throw invalid("NATIVE_REVIEW_SCOPE_DUPLICATE");
    ObjectNode businessReport=N.objectNode();businessReport.set("unknownStarts",report.path("unknownStarts"));
    ArrayNode dispositions=businessReport.putArray("dispositions");int auxiliary=0;Set<String> seen=new HashSet<>();
    for(JsonNode disposition:report.path("dispositions")) {
      String ref=text(disposition,"scopeRef");JsonNode scope=scopes.get(ref);
      if(scope==null || !seen.add(ref))throw invalid("NATIVE_REVIEW_SCOPE_DISPOSITION_DIFFERS");
      if(scope.path("primaryRecordRefs").isEmpty()&&!scope.path("auxiliaryPrimaryRecordRefs").isEmpty()) {
        if(!"CHECKED".equals(disposition.path("state").asText())
            && !("BLOCKED".equals(disposition.path("state").asText())
              && "NO_BUSINESS_PRIMARY".equals(disposition.path("reason").asText())))
          throw invalid("NATIVE_AUXILIARY_SCOPE_DISPOSITION_INVALID");
        auxiliary++;
      } else dispositions.add(disposition);
    }
    if(!seen.equals(scopes.keySet()))throw invalid("NATIVE_REVIEW_SCOPE_DISPOSITION_MISSING");
    ObjectNode result=nativeExecutionState(businessReport,view);
    if(dispositions.isEmpty()&&auxiliary>0&&report.path("unknownStarts").isIntegralNumber()&&report.path("unknownStarts").asInt()==0)
      result.put("executionComplete",true).put("contractComplete",true).put("requiredScopeComplete",true);
    return result.put("businessScopeCount",dispositions.size()).put("auxiliaryScopeCount",auxiliary);
  }

  static ObjectNode nativeReviewCoverageCounts(ObjectNode directory, ObjectNode view) {
    Set<String> all = new HashSet<>(), business = new HashSet<>(), reviewed = new HashSet<>(),
        reviewedBusiness = new HashSet<>(), confirmed = new HashSet<>(), candidates = new HashSet<>(), auxiliary = new HashSet<>();
    for (JsonNode record : directory.path("records")) all.add(text(record, "recordRef"));
    for (JsonNode record : view.at("/effectiveCatalog/records")) business.add(text(record, "id"));
    int unexpected = 0;
    for (JsonNode review : view.at("/nativeReviews/members")) {
      String ref = text(review, "recordRef");
      if (!all.contains(ref)) { unexpected++; continue; }
      reviewed.add(ref);
      if (!business.contains(ref)) { auxiliary.add(ref); continue; }
      reviewedBusiness.add(ref);
      if ("ADOPTED".equals(review.path("disposition").asText())) confirmed.add(ref); else candidates.add(ref);
    }
    confirmed.removeAll(candidates);
    return N.objectNode().put("nativeMemberCount", all.size()).put("businessDefinitionCount", business.size())
        .put("reviewAtomCount", view.at("/nativeReviews/members").size()).put("reviewedMemberCount", reviewed.size())
        .put("confirmedBusinessDefinitionCount", confirmed.size()).put("candidateBusinessDefinitionCount", candidates.size())
        .put("auxiliaryReviewCount", auxiliary.size()).put("unreviewedMemberCount", all.size() - reviewed.size())
        .put("unreviewedBusinessDefinitionCount", business.size() - reviewedBusiness.size()).put("unexpectedReviewCount", unexpected);
  }

  private static ObjectNode nativeReviewHeader(String part, String artifactType) {
    return nativeReviewHeader(part, artifactType, false);
  }

  private static ObjectNode nativeReviewHeader(String part, String artifactType, boolean issueGuided) {
    ObjectNode value = N.objectNode().put("schemaVersion", OntologyNativeReadingHandoff.publicationSchema(part, issueGuided));
    if (Set.of("log", "source-map").contains(part)) value.put("artifactType", artifactType);
    return value;
  }

  /**
   * Deterministic member projection only. It issues no adoption authority: its formal caller must
   * first reconstruct the native handoff, frozen goals, private captures and budget reservations.
   * Business values are left byte-for-byte as projected by the native Reader.
   */
  private static ObjectNode nativeMemberReviewBatch(ObjectNode view,String ref,String beforeSha) {
    ObjectNode batch=N.objectNode().put("recordRef",ref).put("valueSha256",beforeSha);ArrayNode hashes=batch.putArray("memberSha256s");ObjectNode first=null;
    for(JsonNode member:view.at("/nativeReviews/members"))if(ref.equals(member.path("recordRef").asText())) {
      if(first==null){first=asObject(member);for(String field:List.of("proposalTaskRef","checkTaskRef","proposalRawSha256","checkRawSha256","nativeValueSha256"))batch.set(field,member.path(field).deepCopy());}
      else for(String field:List.of("proposalTaskRef","checkTaskRef","proposalRawSha256","checkRawSha256","nativeValueSha256"))if(!first.path(field).equals(member.path(field)))throw invalid("NATIVE_MEMBER_WHOLE_PRIOR_BATCH_AMBIGUOUS");
      hashes.add(hash(member));
    }
    if(first==null || !batch.path("proposalRawSha256").asText().matches("[0-9a-f]{64}") || !batch.path("checkRawSha256").asText().matches("[0-9a-f]{64}"))throw invalid("NATIVE_MEMBER_WHOLE_PRIOR_BATCH_MISSING");
    return batch;
  }

  private static Map<String,ObjectNode> projectNativeCurrentMemberWholeChecks(ObjectNode after,ObjectNode original,ObjectNode checkInput,
      ObjectNode checkMap,OntologyRefinementInput.PreparedRead prepared,ObjectNode reviewed,ObjectNode readRow,ObjectNode checkRow,
      boolean authenticatedCurrent,Set<String> currentRechecks,Set<String> seenTargets) {
    Map<String,ObjectNode> firstReviews=new LinkedHashMap<>();
    ObjectNode results=OntologyRefinementMaterial.nativeMemberRecordReviewResults(prepared,reviewed),selected=indexAsObject(array(checkInput,"records"),"recordRef");
    for(var entry:results.properties()) {
      String ref=entry.getKey();
      JsonNode record=selected.path(ref),current=original.at("/nativeCorrections/currentDefinitions").path(ref);String expected=current.isObject()?hash(current):"";
      if(expected.isEmpty())for(JsonNode origin:original.path("origins"))if(ref.equals(origin.path("recordRef").asText()))expected=origin.path("nativeValueSha256").asText();
      if(!expected.equals(entry.getValue().path("valueSha256").asText()) || !expected.equals(hash(record.at("/value/definition"))))throw invalid("NATIVE_CURRENT_MEMBER_WHOLE_PREIMAGE_DRIFT");
      JsonNode origin=N.missingNode();for(JsonNode row:original.path("origins"))if(ref.equals(row.path("recordRef").asText()))origin=row;
      if(!origin.isObject() || !origin.path("nativeRef").equals(record.at("/value/nativeRef")))throw invalid("NATIVE_CURRENT_MEMBER_WHOLE_PREIMAGE_DRIFT");
      boolean inherited=false;for(JsonNode member:original.at("/nativeReviews/members"))if(ref.equals(member.path("recordRef").asText()))inherited=true;
      if(!safeLiveStatement(entry.getValue()))throw invalid("NATIVE_CURRENT_MEMBER_WHOLE_PRIVATE_CONTENT");
      ObjectNode receipt=asObject(entry.getValue()).deepCopy().put("recordRef",ref).put("nativeValueSha256",expected)
          .put("proposalTaskRef",readRow.at("/outcome/taskKey").asText()).put("checkTaskRef",checkRow.at("/outcome/taskKey").asText())
          .put("proposalRawSha256",hash(decode(object(readRow,"raw"),"capturedUtf8Base64"))).put("checkRawSha256",hash(decode(object(checkRow,"raw"),"capturedUtf8Base64")));
      if(inherited) {
        if(!authenticatedCurrent || !currentRechecks.contains(ref) || !seenTargets.add(ref))throw invalid("NATIVE_CURRENT_MEMBER_WHOLE_AUTHORITY_REQUIRED");
        ObjectNode batch=nativeMemberReviewBatch(original,ref,expected);if(!batch.equals(checkMap.path("nativeMemberWholePriorBatch").path(ref)))throw invalid("NATIVE_CURRENT_MEMBER_WHOLE_PRIOR_DRIFT");
        receipt.set("priorMemberBatch",batch);object(after,"nativeReviews").withArray("currentRecordReviews").add(receipt);
      } else {
        if(checkMap.path("nativeMemberWholePriorBatch").has(ref))throw invalid("NATIVE_CURRENT_MEMBER_WHOLE_PRIOR_DRIFT");
        firstReviews.put(ref,receipt);
      }
    }
    return firstReviews;
  }
  private static ObjectNode indexAsObject(ArrayNode values,String key) {ObjectNode out=N.objectNode();index(values,key).forEach(out::set);return out;}

  private static JsonNode latestNativeMemberWholeReview(ObjectNode view,String ref) {
    JsonNode latest=N.missingNode();for(JsonNode receipt:view.at("/nativeReviews/currentRecordReviews"))if(ref.equals(receipt.path("recordRef").asText()))latest=receipt;return latest;
  }
  private static boolean currentWholeReviewClosesMemberBatch(String ref,JsonNode current,ObjectNode view) {
    JsonNode receipt=latestNativeMemberWholeReview(view,ref);if(!receipt.isObject())return false;
    if(!nativeMemberReviewBatch(view,ref,receipt.path("valueSha256").asText()).equals(nativeWholeMemberBatch(receipt)))return false;
    if(hash(current).equals(receipt.path("valueSha256").asText())) {
      if(receipt.has("memberBatch"))for(JsonNode member:view.at("/nativeReviews/members"))if(ref.equals(member.path("recordRef").asText()) && !"ADOPTED".equals(member.path("disposition").asText()))return false;
      return receipt.path("wholeAccepted").asBoolean();
    }
    for(JsonNode amendment:view.at("/nativeCorrections/amendments"))if(completeNativeRevision(ref,current,amendment)
        && receipt.path("valueSha256").equals(amendment.path("beforeSha256")))return true;
    return false;
  }
  private static JsonNode nativeWholeMemberBatch(JsonNode receipt) {
    if(receipt.has("memberBatch") == receipt.has("priorMemberBatch"))throw invalid("NATIVE_MEMBER_WHOLE_BATCH_AMBIGUOUS");
    return receipt.has("memberBatch")?receipt.path("memberBatch"):receipt.path("priorMemberBatch");
  }

  static ObjectNode projectNativeReviewedMembers(ObjectNode original, ArrayNode sessions) {
    return projectNativeReviewedMembers(original,sessions,false);
  }

  private static ObjectNode projectNativeReviewedMembers(ObjectNode original,ArrayNode sessions,boolean authenticatedCurrent) {
    return projectNativeReviewedMembers(original,sessions,authenticatedCurrent,Set.of());
  }
  private static ObjectNode projectNativeReviewedMembers(ObjectNode original,ArrayNode sessions,boolean authenticatedCurrent,Set<String> currentRechecks) {
    if(!authenticatedCurrent && !currentRechecks.isEmpty())throw invalid("NATIVE_CURRENT_REVIEW_AUTHORITY_REQUIRED");
    ObjectNode after = original.deepCopy();
    Map<String, ObjectNode> origins = index(array(original, "origins"), "recordRef");
    Map<String, ObjectNode> definitions = index(array(object(original, "effectiveCatalog"), "records"), "id");
    ObjectNode layer = authenticatedCurrent ? object(after,"nativeReviews")
        : after.putObject("nativeReviews").put("schemaVersion", "ontology-independent-native-member-reviews");
    ArrayNode members = authenticatedCurrent ? layer.withArray("members") : layer.putArray("members");
    Set<String> inheritedMembers=new HashSet<>();if(authenticatedCurrent)for(JsonNode row:members)inheritedMembers.add(text(row,"recordRef"));
    Set<String> unresolvedProjections = new HashSet<>();
    for (JsonNode issue : original.path("projectionIssues"))
      if (issue.path("recordRef").isTextual()) unresolvedProjections.add(issue.path("recordRef").asText());
    Set<String> seenTargets = new HashSet<>(), seenJobs = new HashSet<>();
    Map<String, ObjectNode> nativeClaims = new LinkedHashMap<>();
    for (JsonNode value : sessions) {
      ObjectNode session = asObject(value); ArrayNode rows = array(session, "readings");
      if (rows.isEmpty() || rows.size() % 2 != 0) throw invalid("NATIVE_REVIEW_PAIR_REQUIRED");
      for (int i = 0; i < rows.size(); i += 2) {
        ObjectNode readRow = asObject(rows.get(i)), checkRow = asObject(rows.get(i + 1));
        ObjectNode read = object(readRow, "outcome"), check = object(checkRow, "outcome");
        String readKey = text(read, "taskKey"), checkKey = text(check, "taskKey");
        if (readKey.equals(checkKey) || !seenJobs.add(readKey) || !seenJobs.add(checkKey)) throw invalid("NATIVE_REVIEW_JOB_DUPLICATE");
        ObjectNode readInput = asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(read, "request"), "inputBase64"))));
        ObjectNode checkInput = asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(decode(object(check, "request"), "inputBase64"))));
        ObjectNode readMap = object(object(read, "metadata"), "sourceMap"), checkMap = object(object(check, "metadata"), "sourceMap");
        boolean historical = checkMap.has("savedNativeProposal");
        if (!Set.of("native-first-reading-review", "issue-guided-native-review").contains(readMap.at("/scopedReadingTask/protocolVersion").asText())
            || !(historical ? "issue-guided-native-review".equals(checkMap.at("/scopedReadingTask/protocolVersion").asText())
                : readMap.at("/scopedReadingTask/protocolVersion").equals(checkMap.at("/scopedReadingTask/protocolVersion")))
            || !text(session, "sessionRef").equals(text(readInput, "scopeRef"))) throw invalid("NATIVE_REVIEW_PROTOCOL");
        var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", readInput, readMap);
        var checkPrepared = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput, checkMap);
        readInput=prepared.input();checkInput=checkPrepared.input();
        if (historical) requireSavedNativePair(readRow,readInput,checkInput,checkMap);
        ObjectNode proposal = OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(object(read, "response")));
        ObjectNode reviewed = OntologyRefinementMaterial.parseScopedLive(checkPrepared, JSON.encodeCanonical(object(check, "response")));
        if (!proposal.equals(checkInput.path("actualProposal"))
            || !OntologyRefinementMaterial.scopedLiveAtoms(proposal).equals(checkInput.path("atoms"))) throw invalid("NATIVE_REVIEW_PROPOSAL_DRIFT");
        if (!historical) for (String field : List.of("scopeRef", "sourceBasis", "records", "questions", "acceptedRecords", "allowedChanges", "sourceUnits", "codeUnits", "taskContexts"))
          if (!readInput.path(field).equals(checkInput.path(field))) throw invalid("NATIVE_REVIEW_CONTEXT_DRIFT");
        ArrayNode issues = OntologyRefinementMaterial.validateTypedScopedProposalIssues(prepared, proposal);
        issues.addAll(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checkPrepared, reviewed));
        boolean wholeContract="current-record-with-separate-diagnostics".equals(checkMap.path("nativeMemberReviewContract").asText());
        Map<String,ObjectNode> firstWholeReviews=wholeContract?projectNativeCurrentMemberWholeChecks(after,original,checkInput,checkMap,checkPrepared,reviewed,readRow,checkRow,authenticatedCurrent,currentRechecks,seenTargets):Map.of();
        if(wholeContract && firstWholeReviews.isEmpty())continue;
        Map<String, ObjectNode> selected = index(array(readInput, "records"), "recordRef");
        Map<String, Integer> counts = new HashMap<>();
        for (JsonNode atom : checkInput.path("atoms")) if ("MEMBER_REVIEW".equals(atom.at("/value/statement/kind").asText()))
          counts.merge(atom.at("/value/statement/targetRef").asText(), 1, Integer::sum);
        for (JsonNode atom : checkInput.path("atoms")) {
          JsonNode statement = atom.at("/value/statement");
          if (!"MEMBER_REVIEW".equals(statement.path("kind").asText())) continue;
          String target = text(statement, "targetRef"), atomRef = text(atom, "atomRef"), question = text(atom, "questionRef");
          if(wholeContract && !firstWholeReviews.containsKey(target))continue;
          ObjectNode selectedValue = selected.get(target), origin = origins.get(target);
          boolean replacement=authenticatedCurrent && inheritedMembers.contains(target);
          if(replacement && !currentRechecks.contains(target))throw invalid("NATIVE_CURRENT_REVIEW_ALREADY_INHERITED");
          JsonNode currentValue=authenticatedCurrent?original.at("/nativeCorrections/currentDefinitions").path(target):N.missingNode();
          String expectedSha=currentValue.isObject()?hash(currentValue):origin==null?"":origin.path("nativeValueSha256").asText();
          String problem = null;
          if (selectedValue != null && !definitions.containsKey(target)
              && !Set.of("objects", "identities", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics")
                  .contains(selectedValue.path("category").asText())) problem = "NATIVE_AUXILIARY_MEMBER";
          else if (selectedValue == null || origin == null || !definitions.containsKey(target)) problem = "NATIVE_TARGET_NOT_SELECTED";
          else if (problem == null && (!origin.path("nativeRef").equals(selectedValue.at("/value/nativeRef"))
              || !expectedSha.equals(hash(selectedValue.at("/value/definition"))))) problem = "NATIVE_DEFINITION_DRIFT";
          if (counts.getOrDefault(target, 0) != 1 || !seenTargets.add(target)) problem = "NATIVE_MEMBER_REVIEW_DUPLICATE";
          for (JsonNode issue : issues) if (atomRef.equals(issue.path("atomRef").asText())
              || question.equals(issue.path("questionRef").asText())) problem = issue.path("problem").asText("NATIVE_REVIEW_INVALID");
          ObjectNode verdict = object(object(reviewed, "atomicReviews"), atomRef);
          if (!"ACCEPT".equals(verdict.path("decision").asText())) problem = "INDEPENDENT_REVIEW_" + verdict.path("decision").asText();
          if (problem == null && !"KEEP".equals(statement.path("disposition").asText())) problem = "MEMBER_REQUIRES_FURTHER_READING";
          if (problem == null && unresolvedProjections.contains(target)) problem = "NATIVE_PROJECTION_INCOMPLETE";
          boolean publicSafe = safeLiveStatement(statement) && safeLiveStatement(verdict);
          if (!publicSafe) problem = "UNSAFE_PUBLIC_REVIEW_CONTENT";

          boolean acceptedReplacement=true;
          JsonNode replacementWitness=N.missingNode();
          if(replacement) {
            if(selectedValue==null || origin==null || !expectedSha.equals(hash(selectedValue.at("/value/definition"))))
              throw invalid("NATIVE_CURRENT_REVIEW_INVALID_REPLACEMENT");
            replacementWitness=readMap.path("nativeCurrentReview").path(target);
            if(!replacementWitness.isObject() || !replacementWitness.equals(checkMap.path("nativeCurrentReview").path(target)))
              throw invalid("NATIVE_CURRENT_REVIEW_WITNESS_MISSING");
            verifyCurrentNativeReviewPreimage(layer,target,asObject(replacementWitness),expectedSha);
            acceptedReplacement=counts.getOrDefault(target,0)==1 && publicSafe && "ACCEPT".equals(verdict.path("decision").asText());
            for(JsonNode issue:issues)if(atomRef.equals(issue.path("atomRef").asText()) || question.equals(issue.path("questionRef").asText()))acceptedReplacement=false;
          }
          ObjectNode receipt = N.objectNode().put("recordRef", target).put("atomRef", atomRef)
              .put("proposalTaskRef", readKey).put("checkTaskRef", checkKey)
              .put("proposalSha256", hash(proposal)).put("checkSha256", hash(reviewed))
              .put("proposalRawSha256", hash(decode(object(readRow, "raw"), "capturedUtf8Base64")))
              .put("checkRawSha256", hash(decode(object(checkRow, "raw"), "capturedUtf8Base64")));
          if (historical) receipt.put("proposalRunRef", text(object(checkMap, "savedNativeProposal"), "sourceRun"));
          if (origin != null) receipt.put("nativeValueSha256", expectedSha);
          receipt.put("disposition", problem == null ? "ADOPTED" : "CANDIDATE");
          if (problem == null) receipt.putNull("reason"); else receipt.put("reason", problem);
          receipt.put("claimSha256", hash(statement)).put("independentReviewSha256", hash(verdict));
          if (publicSafe) {
            receipt.set("claim", statement.deepCopy()); receipt.set("independentReview", verdict.deepCopy());
          }
          if(replacement && !acceptedReplacement) {
            layer.withArray("recheckCandidates").add(receipt);continue;
          }
          if(replacement)retireCurrentNativeReview(layer,target,asObject(replacementWitness),expectedSha);
          members.add(receipt);
          if ("issue-guided-native-review".equals(checkMap.at("/scopedReadingTask/protocolVersion").asText())
              && publicSafe && origin != null && selectedValue != null && counts.getOrDefault(target, 0) == 1
              && origin.path("nativeRef").equals(selectedValue.at("/value/nativeRef"))
              && expectedSha.equals(hash(selectedValue.at("/value/definition")))) {
            boolean diagnosticValid = true;
            for (JsonNode issue : issues) if (atomRef.equals(issue.path("atomRef").asText())
                || question.equals(issue.path("questionRef").asText())) diagnosticValid = false;
            if (diagnosticValid) for (JsonNode diagnosis : verdict.path("issues")) {
              ObjectNode detected = layer.withArray("detectedIssues").addObject();
              for (String field : List.of("recordRef", "atomRef", "proposalTaskRef", "checkTaskRef", "proposalRawSha256", "checkRawSha256", "nativeValueSha256"))
                detected.set(field, receipt.path(field).deepCopy());
              detected.set("issue", diagnosis.deepCopy()); detected.set("verdict", verdict.deepCopy());
            }
          }
        }
        for(var first:firstWholeReviews.entrySet()) {
          first.getValue().set("memberBatch",nativeMemberReviewBatch(after,first.getKey(),first.getValue().path("valueSha256").asText()));
          layer.withArray("currentRecordReviews").add(first.getValue());
        }
        projectNativeTypedStatements(after, original, readInput, checkInput, proposal, reviewed,
            readKey, checkKey, readRow, checkRow, prepared, checkPrepared, issues,
            unresolvedProjections, nativeClaims);
      }
    }
    return after;
  }

  /** Structural adapter into the existing typed adoption checks; no business afterimage. */
  private static void projectNativeTypedStatements(ObjectNode after, ObjectNode original,
      ObjectNode readInput, ObjectNode checkInput, ObjectNode proposal, ObjectNode reviewed,
      String readKey, String checkKey, ObjectNode readRow, ObjectNode checkRow,
      OntologyRefinementInput.PreparedRead prepared, OntologyRefinementInput.PreparedRead checkPrepared,
      ArrayNode issues, Set<String> unresolved, Map<String, ObjectNode> acceptedClaims) {
    boolean additional = false;
    for (JsonNode atom : checkInput.path("atoms"))
      if (!"MEMBER_REVIEW".equals(atom.at("/value/statement/kind").asText())) additional = true;
    if (!additional) return;
    if (!after.has("scopedRelations")) {
      ObjectNode layer = after.putObject("scopedRelations");
      for (String bucket : List.of("adoptedItems", "facets", "boundaryDecisions", "displaySuggestions", "candidateItems", "isolatedItems"))
        layer.putArray(bucket);
    }
    ObjectNode originalLayer = original.path("scopedRelations").isObject()
        ? object(original, "scopedRelations") : N.objectNode();
    Map<String, String> problems = new LinkedHashMap<>();
    for (JsonNode atom : checkInput.path("atoms")) {
      String ref = atom.path("atomRef").asText(), question = atom.path("questionRef").asText();
      for (JsonNode issue : issues)
        if (ref.equals(issue.path("atomRef").asText()) || question.equals(issue.path("questionRef").asText()))
          problems.put(ref, issue.path("problem").asText("NATIVE_REVIEW_INVALID"));
      if (unresolved.contains(atom.at("/value/statement/targetRef").asText()))
        problems.put(ref, "NATIVE_PROJECTION_INCOMPLETE");
    }
    LiveReading read = new LiveReading("READ", readInput, proposal, readKey,
        hash(decode(object(readRow, "raw"), "capturedUtf8Base64")), prepared);
    LiveReading check = new LiveReading("CHECK", checkInput, reviewed, checkKey,
        hash(decode(object(checkRow, "raw"), "capturedUtf8Base64")), checkPrepared);
    projectTypedLiveReviewItems(after, originalLayer, object(original, "effectiveCatalog"), read, check,
        index(array(readInput, "codeUnits"), "unitRef"),
        object(after, "scopedRelations").withArray("candidateItems"), problems, acceptedClaims, true);
  }

  private record LiveExecution(ArrayNode tasks, int startAttempts, int modelStarts, int unknownStarts) {}

  private static Set<String> liveExecutionTaskRefs(ObjectNode input) {
    Set<String> refs = new LinkedHashSet<>();
    for (JsonNode ref : array(input,"executionTaskRefs"))
      if (!ref.isTextual() || ref.asText().isBlank() || !refs.add(ref.asText())) throw invalid("LIVE_EXECUTION_TASK_REFS");
    return refs;
  }

  private static LiveExecution authenticateLiveExecution(PrivateModelJobResultStore store, AnalysisRunId run,
      PrivateModelJobResultStore.ReadingBudgetBinding budget, ObjectNode input) {
    Set<String> refs = liveExecutionTaskRefs(input); ArrayNode tasks = N.arrayNode();
    int modelStarts=0, unknownStarts=0;
    for (String key : refs) {
      ObjectNode started=store.readOntologyStarted(run,key).orElseThrow(() -> invalid("LIVE_STARTED_MISSING"));
      requireFields(started,Set.of("schemaVersion","taskKey","kind","inputFingerprint","providerBindingKey","quotaScope","modelConfiguration","maxAttempts"));
      String kind=text(started,"kind"), fingerprint=text(started,"inputFingerprint");
      if (!"ontology-refinement-started-v1".equals(text(started,"schemaVersion")) || !key.equals(text(started,"taskKey"))
          || !Set.of("ONTOLOGY_SCOPED_READ","ONTOLOGY_SCOPED_CORRECTION","ONTOLOGY_SCOPED_CHECK").contains(kind)
          || started.path("maxAttempts").asInt(-1)!=1) throw invalid("LIVE_STARTED_BINDING");
      var savedOutcome=store.readOntologyOutcome(run,key); var raw=store.readOntologyRaw(run,key);
      boolean captured=raw.isPresent() && raw.orElseThrow().status()==org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.Status.COMPLETE;
      boolean reported=false, ended=false, valid=false; JsonNode marker=N.missingNode();
      if (savedOutcome.isPresent()) {
        ObjectNode outcome=OntologyRefinementInput.ReadingResult.reopen(savedOutcome.orElseThrow()).toJson(), metadata=object(outcome,"metadata");
        if (!key.equals(text(outcome,"taskKey")) || !kind.equals(text(outcome,"kind"))
            || !fingerprint.equals(text(metadata,"inputFingerprint"))
            || !text(started,"providerBindingKey").equals(text(metadata,"providerBindingKey"))
            || !text(started,"quotaScope").equals(text(metadata,"quotaScope"))
            || !started.path("modelConfiguration").equals(metadata.path("modelConfiguration"))
            || !metadata.path("requestStarted").isBoolean() || !metadata.path("requestEnded").isBoolean()
            || !metadata.path("structureValid").isBoolean()) throw invalid("LIVE_OUTCOME_BINDING");
        reported=metadata.path("requestStarted").booleanValue(); ended=metadata.path("requestEnded").booleanValue();
        valid=metadata.path("structureValid").booleanValue(); marker=metadata.path("sourceMap").path("recordCorrection");
        if (raw.isPresent() && (!outcome.path("rawResponse").isObject()
            || !raw.orElseThrow().status().name().equals(outcome.path("rawResponse").path("status").asText())
            || raw.orElseThrow().actualBytes()!=outcome.path("rawResponse").path("actualBytes").asLong(-1)
            || raw.orElseThrow().retentionLimitBytes()!=outcome.path("rawResponse").path("retentionLimitBytes").asLong(-1))) throw invalid("LIVE_RAW_BINDING");
        if (outcome.path("rawResponse").isObject() && raw.isEmpty()) throw invalid("LIVE_RAW_MISSING");
      }
      boolean confirmed=reported || captured;
      if (confirmed) modelStarts++; else if (!savedOutcome.isPresent() || !ended) unknownStarts++;
      String state=!ended ? "UNKNOWN" : !confirmed ? "NOT_STARTED" : valid ? "SUCCEEDED" : "FAILED";
      ObjectNode summary=tasks.addObject().put("taskRef",key).put("kind",kind).put("status",state);
      if (confirmed) summary.put("requestStarted",true); else if (ended) summary.put("requestStarted",false); else summary.putNull("requestStarted");
      if (confirmed && ended) {
        if (marker.isMissingNode()) store.verifyCompletedOntologyReadingStart(budget,key,fingerprint);
        else store.verifyCompletedOntologyReadingRecordStart(budget,text(marker,"stableIdentity"),store.ontologyReadingAttemptKey("ontology-refinement",key,fingerprint));
      }
    }
    return new LiveExecution(tasks,refs.size(),modelStarts,unknownStarts);
  }

  private record LiveReading(String stage, ObjectNode input, ObjectNode response, String taskKey, String rawSha256,
      OntologyRefinementInput.PreparedRead prepared) {}

  /** Freezes exact selected parent slots from an already authenticated parent catalog. */
  public static ArrayNode freezeLiveReplacementWitnesses(ObjectNode catalog, ObjectNode declaration) {
    ObjectNode view = object(catalog,"derivedView"), layer = object(view,"scopedRelations"), effective = object(view,"effectiveCatalog");
    Map<String,ObjectNode> items = new LinkedHashMap<>();
    for (JsonNode row : layer.path("liveAmendments")) if (row.path("itemRef").isTextual()) {
      ObjectNode item = asObject(row); if (items.putIfAbsent(text(item,"itemRef"),item) != null) throw invalid("LIVE_OLD_ITEM_AMBIGUOUS");
    }
    Set<String> selected = new HashSet<>(), questions = new HashSet<>();
    for (JsonNode receipt : layer.path("evidenceSupersessions"))
      selected.add(receipt.path("oldItemRef").asText() + "\n" + receipt.path("oldCitationIndex").asInt(-1));
    ArrayNode witnesses = N.arrayNode();
    for (JsonNode groupNode : array(declaration,"scopes")) {
      ObjectNode group = asObject(groupNode); Map<String,ObjectNode> byQuestion = index(array(group,"questions"),"questionRef");
      Map<String,ObjectNode> allowed = index(array(group,"allowedChanges"),"recordRef");
      for (JsonNode row : group.path("evidenceReplacements")) {
        ObjectNode choice = asObject(row); requireFields(choice,Set.of("questionRef","oldItemRef","oldCitationIndex"));
        String questionRef = text(choice,"questionRef"), itemRef = text(choice,"oldItemRef");
        JsonNode indexNode = choice.path("oldCitationIndex");
        if (!indexNode.isIntegralNumber() || !indexNode.canConvertToInt() || indexNode.intValue() < 0
            || !questions.add(questionRef) || !selected.add(itemRef + "\n" + indexNode.intValue())) throw invalid("LIVE_REPLACEMENT_SELECTION");
        ObjectNode item = items.get(itemRef), question = byQuestion.get(questionRef);
        if (item == null || question == null || !item.path("evidence").isArray() || indexNode.intValue() >= item.path("evidence").size()
            || !validLiveAmendmentWitness(item)) throw invalid("LIVE_REPLACEMENT_OLD_WITNESS");
        String recordRef = text(item,"recordRef"), field = text(item,"field");
        ObjectNode permission = allowed.get(recordRef); LiveRecordAliases current = liveRecordAliases(effective,recordRef);
        if (!containsText(question.path("targetRefs"),recordRef) || permission == null
            || !containsText(permission.path("statementKinds"),"RECORD_FIELD") || !containsText(permission.path("fields"),field)
            || current == null || !item.path("after").equals(current.value().path(field))) throw invalid("LIVE_REPLACEMENT_FIELD_OR_PREIMAGE");
        ObjectNode witness = witnesses.addObject().put("questionRef",questionRef).put("oldItemRef",itemRef)
            .put("oldCitationIndex",indexNode.intValue()).put("recordRef",recordRef).put("field",field)
            .put("oldItemSha256",hash(item)).put("oldCitationSha256",hash(item.path("evidence").get(indexNode.intValue())))
            .put("recordPreimageSha256",hash(current.value()));
        witness.set("oldSourcePositions",item.path("sourcePositions").deepCopy());
      }
    }
    return witnesses;
  }

  /** Reconstructs a view from actual native evidence; this method never opens a provider. */
  static ObjectNode projectNativeScopedReadings(ObjectNode original, ObjectNode input, VerifiedSourceTextSet sources) {
    boolean v3 = "ontology-scoped-reading-input-v3".equals(input.path("schemaVersion").asText());
    requireFields(input, v3 ? Set.of("schemaVersion", "sourceSnapshotId", "recordPreimages", "sourceUnits", "sessions", "executionTaskRefs", "scopeObservations", "evidenceReplacements") : Set.of("schemaVersion", "sourceSnapshotId", "recordPreimages", "sourceUnits", "sessions", "executionTaskRefs"));
    Set<String> executionTaskRefs=liveExecutionTaskRefs(input);
    boolean full=v3 || SCOPED_LIVE_FULL_INPUT_VERSION.equals(text(input,"schemaVersion"));
    if ((!full && !SCOPED_LIVE_INPUT_VERSION.equals(text(input, "schemaVersion"))) || !sources.snapshotId().equals(text(input, "sourceSnapshotId"))) throw invalid("LIVE_INPUT_BASIS");
    if (array(input, "sessions").isEmpty()) throw invalid("LIVE_SESSIONS_EMPTY");
    Map<String,String> bodies = sourceBodies(input, sources);
    ObjectNode sourceMenu = OntologyRefinementSourceMenu.compileAtomicUnits(sources, array(input, "sourceUnits"));
    Map<String,ObjectNode> units = index(array(sourceMenu, "codeUnits"), "unitRef");
    ObjectNode originalCatalog = object(original, "effectiveCatalog");
    object(input, "recordPreimages").fields().forEachRemaining(e -> {
      LiveRecordAliases aliases=liveRecordAliases(originalCatalog,e.getKey());
      if (aliases==null || !e.getValue().isTextual() || !hash(aliases.value()).equals(e.getValue().asText())) throw invalid("LIVE_RECORD_PREIMAGE");
    });
    ObjectNode after = original.deepCopy(), layer = object(after, "scopedRelations");
    if (!(v3 ? Set.of(SCOPED_REPAIR_VIEW_VERSION,SCOPED_LIVE_VIEW_VERSION,SCOPED_LIVE_FULL_VIEW_VERSION,SCOPED_LIVE_V3_VIEW_VERSION)
        : full ? Set.of(SCOPED_REPAIR_VIEW_VERSION,SCOPED_LIVE_VIEW_VERSION,SCOPED_LIVE_FULL_VIEW_VERSION)
        : Set.of(SCOPED_REPAIR_VIEW_VERSION, SCOPED_LIVE_VIEW_VERSION)).contains(text(layer, "schemaVersion"))) throw invalid("LIVE_PARENT_VERSION");
    layer.put("schemaVersion", v3?SCOPED_LIVE_V3_VIEW_VERSION:full?SCOPED_LIVE_FULL_VIEW_VERSION:SCOPED_LIVE_VIEW_VERSION);
    ArrayNode receipts = layer.withArray("liveReadings"), amendments = layer.withArray("liveAmendments"), candidates = layer.withArray("liveCandidates");
    Set<String> sessions = new HashSet<>(), taskKeys = new HashSet<>();
    Map<String,JsonNode> acceptedFields = new LinkedHashMap<>();
    Map<String,ObjectNode> acceptedClaims = new LinkedHashMap<>();
    Map<String,List<ObjectNode>> questionAmendments = new LinkedHashMap<>();
    for (JsonNode session : array(input, "sessions")) {
      requireFields(asObject(session), Set.of("sessionRef", "questionRefs", "readings"));
      if (!sessions.add(text(session, "sessionRef"))) throw invalid("LIVE_SESSION_DUPLICATE");
      Set<String> questionRefs = new LinkedHashSet<>(); for (JsonNode q : array(session, "questionRefs")) if (!q.isTextual() || !questionRefs.add(q.asText())) throw invalid("LIVE_QUESTION_SCOPE");
      ArrayNode readings = array(session, "readings"); if (readings.isEmpty() || readings.size() % 2 != 0) throw invalid("LIVE_PAIR_REQUIRED");
      for (int i=0; i<readings.size(); i+=2) {
        LiveReading proposal = authenticateLiveReading(asObject(readings.get(i)), bodies, units, sources);
        LiveReading check = authenticateLiveReading(asObject(readings.get(i+1)), bodies, units, sources);
        String protocol=full?"scoped-live-v2":"scoped-live-v1";
        if (!protocol.equals(proposal.prepared().sourceMap().path("scopedReadingTask").path("protocolVersion").asText())
            || !protocol.equals(check.prepared().sourceMap().path("scopedReadingTask").path("protocolVersion").asText())) throw invalid("LIVE_PROTOCOL_VERSION");
        if (!Set.of("READ", "CORRECT").contains(proposal.stage()) || !"CHECK".equals(check.stage())
            || !executionTaskRefs.contains(proposal.taskKey()) || !executionTaskRefs.contains(check.taskKey())
            || !taskKeys.add(proposal.taskKey()) || !taskKeys.add(check.taskKey())) throw invalid("LIVE_INDEPENDENT_CHECK_REQUIRED");
        if (!object(check.input(), "actualProposal").equals(proposal.response())
            || !array(check.input(), "atoms").equals(OntologyRefinementMaterial.scopedLiveAtoms(proposal.response()))) throw invalid("LIVE_PROPOSAL_ATOM_DRIFT");
        for (String f : List.of("scopeRef", "sourceBasis", "records", "questions", "acceptedRecords", "allowedChanges"))
          if (!proposal.input().path(f).equals(check.input().path(f))) throw invalid("LIVE_CHECK_CONTEXT_DRIFT");
        for (String[] namespace : List.of(new String[]{"sourceUnits","sourceRef"}, new String[]{"codeUnits","unitRef"})) {
          Map<String,ObjectNode> prior=index(array(proposal.input(),namespace[0]),namespace[1]);
          Map<String,ObjectNode> checked=index(array(check.input(),namespace[0]),namespace[1]);
          for (var e:prior.entrySet()) if (!e.getValue().equals(checked.get(e.getKey()))) throw invalid("LIVE_CHECK_SOURCE_DRIFT");
        }
        if (!index(array(proposal.input(), "questions"), "questionRef").keySet().equals(questionRefs)) throw invalid("LIVE_QUESTION_SCOPE");
        Map<String,String> issues=new LinkedHashMap<>();
        if(full) {
          for(JsonNode issue:OntologyRefinementMaterial.validateTypedScopedProposalIssues(proposal.prepared(),proposal.response()))
            issues.put(text(issue,"atomRef"),text(issue,"problem"));
          for(JsonNode issue:OntologyRefinementMaterial.scopedLiveV2ReviewIssues(check.prepared(),check.response()))
            issues.putIfAbsent(text(issue,"atomRef"),"REVIEW_"+text(issue,"problem"));
        }
        if (v3) isolateInvalidReplacementFields(object(original,"scopedRelations"), originalCatalog,
            array(input,"evidenceReplacements"), array(check.input(),"atoms"), issues);
        int amendmentStart=amendments.size(), candidateStart=candidates.size();
        projectLiveItems(after, originalCatalog, input, proposal, check, units, amendments, candidates, acceptedFields,full,issues);
        if(full) {
          for(int n=amendmentStart;n<amendments.size();n++) { ObjectNode amendment=asObject(amendments.get(n)); amendment.put("itemRef","native:"+text(amendment,"atomRef")); }
          if (v3) for (int n=amendmentStart;n<amendments.size();n++) {
            ObjectNode amendment = asObject(amendments.get(n));
            for (JsonNode atom : array(check.input(), "atoms")) if (atom.path("atomRef").equals(amendment.path("atomRef")))
              questionAmendments.computeIfAbsent(text(atom, "questionRef"), ignored -> new ArrayList<>()).add(amendment);
          }
          for(int n=candidateStart;n<candidates.size();n++) {
            ObjectNode candidate=asObject(candidates.get(n)); if(!"RETAINED".equals(candidate.path("disposition").asText()))continue;
            JsonNode statement=candidate.path("statement");
            for(JsonNode a:amendments)if(a.path("recordRef").equals(statement.path("targetRef")) && a.path("field").equals(statement.path("field")) && a.path("after").equals(statement.path("value"))) {
              candidate.put("itemRef",a.path("itemRef").asText("native:"+a.path("atomRef").asText())); break;
            }
          }
          projectTypedLiveReviewItems(after,object(original,"scopedRelations"),originalCatalog,proposal,check,units,candidates,issues,acceptedClaims,v3);
          projectLiveQuestionDispositions(layer,proposal,check,candidates,amendments,candidateStart,amendmentStart);
        }
        receipts.addObject().put("sessionRef", text(session, "sessionRef")).put("proposalTaskRef", proposal.taskKey())
            .put("checkTaskRef", check.taskKey()).put("proposalSha256", hash(proposal.response())).put("checkSha256", hash(check.response()))
            .put("proposalRawSha256",proposal.rawSha256()).put("checkRawSha256",check.rawSha256());
      }
    }
    Set<String> unresolvedReplacements = v3
        ? applyLiveEvidenceReplacements(object(original,"scopedRelations"), originalCatalog, layer,
            array(input,"evidenceReplacements"), array(input,"scopeObservations"), questionAmendments)
        : Set.of();
    Set<String> observedScopes = new HashSet<>();
    if (v3) for (JsonNode observation : array(input, "scopeObservations")) {
      String state = text(observation, "state");
      if (!Set.of("BLOCKED", "NOT_DISPATCHED", "RESERVATION_REJECTED", "STARTED_UNKNOWN", "ENDED_INVALID", "CHECKED").contains(state)) throw invalid("LIVE_OBSERVATION_STATE");
      String scope = text(observation, "scopeRef"), reason = text(observation, "reason");
      if (!observedScopes.add(scope) || ("BLOCKED".equals(state) && sessions.contains(scope))
          || ("CHECKED".equals(state) && !sessions.contains(scope)) || !reason.matches("[A-Z0-9_]+")) throw invalid("LIVE_SCOPE_DUPLICATE");
      OntologyCatalogPublisher.requireCurrentPublicSafety(N.textNode(reason), "");
      for (JsonNode q : array(observation, "questions")) {
        ObjectNode question = asObject(q);
        String questionRef = text(question, "questionRef");
        if ("CHECKED".equals(state) && !unresolvedReplacements.contains(questionRef)) continue;
        ObjectNode disposition = null;
        for (JsonNode prior : layer.withArray("liveQuestionDispositions"))
          if (questionRef.equals(prior.path("questionRef").asText())
              && containsText(observation.path("taskRefs"), prior.path("proposalTaskRef").asText())) disposition = asObject(prior);
        if (disposition == null) {
          disposition = layer.withArray("liveQuestionDispositions").addObject()
              .put("questionRef", questionRef).put("problem", publicLiveText(text(question, "problem")));
          disposition.set("targetRefs", array(question, "targetRefs").deepCopy());
          disposition.putArray("acceptedItemRefs"); disposition.putArray("isolatedAtomRefs");
          disposition.putArray("unsupportedAtomRefs"); disposition.putArray("missingSources");
          disposition.putArray("unansweredRequirements"); disposition.putArray("reasons");
        }
        disposition.put("outcome", "UNRESOLVED").put("status",disposition.path("acceptedItemRefs").isEmpty()?"UNRESOLVED":"PARTIAL");
        if (!"CHECKED".equals(state)) disposition.withArray("reasons").addObject().put("code", reason);
        if (unresolvedReplacements.contains(questionRef))
          disposition.withArray("reasons").addObject().put("code", "EVIDENCE_REPLACEMENT_UNRESOLVED");
      }
    }
    if (v3) {
      ArrayNode currentQuestions = layer.putArray("currentQuestionDispositions");
      for (JsonNode observation : array(input,"scopeObservations")) for (JsonNode question : array(observation,"questions")) {
        String questionRef = text(question,"questionRef"); ObjectNode latest = null;
        for (JsonNode value : layer.withArray("liveQuestionDispositions")) {
          if (!questionRef.equals(value.path("questionRef").asText())) continue;
          if (value.path("proposalTaskRef").isMissingNode()
              || containsText(observation.path("taskRefs"),value.path("proposalTaskRef").asText())) latest = asObject(value);
        }
        if (latest == null) throw invalid("LIVE_QUESTION_DISPOSITION_MISSING");
        currentQuestions.add(latest.deepCopy());
      }
    }
    return after;
  }

  private static Set<String> applyLiveEvidenceReplacements(ObjectNode originalLayer, ObjectNode originalCatalog,
      ObjectNode layer, ArrayNode replacements, ArrayNode observations, Map<String,List<ObjectNode>> questionAmendments) {
    ArrayNode supersessions = layer.withArray("evidenceSupersessions");
    Set<String> retired = new HashSet<>(), selectedSlots = new HashSet<>(), questions = new HashSet<>();
    Set<String> unresolved = new LinkedHashSet<>();
    for (JsonNode prior : supersessions) retired.add(text(prior,"oldItemRef") + "\n" + prior.path("oldCitationIndex").asInt(-1));
    Map<String,ObjectNode> oldItems = new LinkedHashMap<>();
    JsonNode originalAmendments = originalLayer.path("liveAmendments");
    if (!originalAmendments.isArray() && !replacements.isEmpty()) throw invalid("LIVE_REPLACEMENT_OLD_WITNESS");
    for (JsonNode value : originalAmendments) {
      ObjectNode old = asObject(value); String ref = old.path("itemRef").asText("");
      if (ref.isBlank()) continue;
      if (oldItems.putIfAbsent(ref,old) != null) throw invalid("LIVE_OLD_ITEM_AMBIGUOUS");
    }
    for (JsonNode value : replacements) {
      ObjectNode replacement = asObject(value);
      requireFields(replacement, Set.of("questionRef","oldItemRef","oldCitationIndex"));
      String question = text(replacement,"questionRef"), oldRef = text(replacement,"oldItemRef");
      JsonNode indexNode = replacement.path("oldCitationIndex");
      if (!indexNode.isIntegralNumber() || !indexNode.canConvertToInt() || indexNode.intValue() < 0
          || !questions.add(question)) throw invalid("LIVE_REPLACEMENT_SELECTION");
      int index = indexNode.intValue();
      String slot = oldRef + "\n" + index;
      if (retired.contains(slot) || !selectedSlots.add(slot)) throw invalid("LIVE_REPLACEMENT_RETIRED");
      ObjectNode old = oldItems.get(oldRef);
      List<ObjectNode> selected = questionAmendments.getOrDefault(question,List.of());
      if (old == null || index >= array(old,"evidence").size()
          || !validLiveAmendmentWitness(old)) throw invalid("LIVE_REPLACEMENT_OLD_WITNESS");
      String record = text(old,"recordRef"), field = text(old,"field");
      LiveRecordAliases current = liveRecordAliases(originalCatalog, record);
      if (current == null || !old.path("after").equals(current.value().path(field))) throw invalid("LIVE_REPLACEMENT_FIELD_OR_PREIMAGE");
      if (selected.isEmpty()) {
        int observed = 0;
        for (JsonNode observation : observations) for (JsonNode q : observation.path("questions"))
          if (question.equals(q.path("questionRef").asText())) observed++;
        if (observed != 1) throw invalid("LIVE_REPLACEMENT_QUESTION_UNOBSERVED");
        unresolved.add(question);
        continue;
      }
      if (selected.size() != 1) throw invalid("LIVE_REPLACEMENT_AMBIGUOUS");
      ObjectNode next = selected.get(0);
      boolean distinctCitation = false;
      for (JsonNode citation : next.path("evidence")) if (!citation.equals(old.path("evidence").get(index))) distinctCitation = true;
      if (current == null || oldItems.containsKey(text(next,"itemRef")) || !record.equals(text(next,"recordRef")) || !field.equals(text(next,"field"))
          || !old.path("after").equals(current.value().path(field)) || !next.path("before").equals(current.value().path(field))
          || !next.path("after").equals(current.value().path(field)) || array(next,"evidence").isEmpty()
          || !validLiveAmendmentWitness(next) || !distinctCitation || oldRef.equals(text(next,"itemRef")))
        throw invalid("LIVE_REPLACEMENT_FIELD_OR_PREIMAGE");
      retired.add(slot);
      ObjectNode receipt = supersessions.addObject().put("questionRef",question).put("oldItemRef",oldRef)
          .put("oldCitationIndex",index).put("newItemRef",text(next,"itemRef"))
          .put("recordRef",record).put("field",field).put("oldItemSha256",hash(old))
          .put("newItemSha256",hash(next)).put("oldCitationSha256",hash(old.path("evidence").get(index)))
          .put("newEvidenceSha256",hash(next.path("evidence")));
      receipt.set("oldCitation",old.path("evidence").get(index).deepCopy());
      receipt.set("newEvidence",next.path("evidence").deepCopy());
      receipt.set("oldSourcePositions",old.path("sourcePositions").deepCopy());
      receipt.set("newSourcePositions",next.path("sourcePositions").deepCopy());
    }
    indexLiveEvidence(layer,retired);
    return unresolved;
  }

  private static void indexLiveEvidence(ObjectNode layer,Set<String> retired) {
    ArrayNode index = layer.putArray("evidenceIndex");
    for (JsonNode value : array(layer,"liveAmendments")) {
      ObjectNode item = asObject(value); ArrayNode evidence = array(item,"evidence");
      String ref = item.path("itemRef").asText(""); if (ref.isBlank()) continue;
      for (int i=0;i<evidence.size();i++) {
        ObjectNode row = index.addObject().put("itemRef",ref).put("citationIndex",i)
            .put("recordRef",text(item,"recordRef")).put("field",text(item,"field"))
            .put("status",retired.contains(ref + "\n" + i) ? "HISTORICAL" : "CURRENT");
        row.set("citation",evidence.get(i).deepCopy()); row.set("sourcePositions",item.path("sourcePositions").deepCopy());
      }
    }
  }

  private static void isolateInvalidReplacementFields(ObjectNode originalLayer, ObjectNode originalCatalog,
      ArrayNode replacements, ArrayNode atoms, Map<String,String> issues) {
    Map<String,ObjectNode> choices = new LinkedHashMap<>(), oldItems = new LinkedHashMap<>();
    for (JsonNode value : replacements) {
      ObjectNode choice = asObject(value);
      if (choice.path("questionRef").isTextual()) choices.put(choice.path("questionRef").asText(),choice);
    }
    for (JsonNode value : originalLayer.path("liveAmendments"))
      if (value.path("itemRef").isTextual()) oldItems.put(value.path("itemRef").asText(),asObject(value));
    for (JsonNode value : atoms) {
      ObjectNode atom = asObject(value); ObjectNode choice = choices.get(atom.path("questionRef").asText());
      JsonNode item = atom.path("value"), statement = item.path("statement");
      if (choice == null || !"NEW_STATEMENT".equals(item.path("mode").asText())
          || !"RECORD_FIELD".equals(statement.path("kind").asText())) continue;
      ObjectNode old = oldItems.get(choice.path("oldItemRef").asText());
      JsonNode slot = choice.path("oldCitationIndex");
      // The final replacement validator owns invalid, retired and ambiguous old slots.
      if (old == null || !slot.isIntegralNumber() || !slot.canConvertToInt() || slot.intValue() < 0
          || !old.path("evidence").isArray() || slot.intValue() >= old.path("evidence").size()) continue;
      String ref = old.path("recordRef").asText(), field = old.path("field").asText();
      LiveRecordAliases current = liveRecordAliases(originalCatalog,ref);
      if (current == null) continue;
      boolean distinct = false;
      for (JsonNode evidence : statement.path("evidence"))
        if (!evidence.equals(old.path("evidence").get(slot.intValue()))) distinct = true;
      if (!ref.equals(statement.path("targetRef").asText()) || !field.equals(statement.path("field").asText())
          || !statement.path("value").equals(current.value().path(field)) || !distinct)
        issues.putIfAbsent(text(atom,"atomRef"),"EVIDENCE_REPLACEMENT_MISMATCH");
    }
  }

  private static boolean validLiveAmendmentWitness(ObjectNode item) {
    if (!item.path("atomRef").isTextual() || !("native:" + item.path("atomRef").asText()).equals(item.path("itemRef").asText())
        || !item.path("sourcePositions").isArray() || item.path("sourcePositions").size()!=2) return false;
    JsonNode proposal = item.path("sourcePositions").get(0), check = item.path("sourcePositions").get(1);
    if (!proposal.path("taskRef").equals(item.path("proposalTaskRef")) || !check.path("taskRef").equals(item.path("checkTaskRef"))
        || !proposal.path("pointer").asText().startsWith("/questionAnswers/")
        || !check.path("pointer").asText().equals("/atomicReviews/" + escapePointer(item.path("atomRef").asText()))) return false;
    for (JsonNode position : item.path("sourcePositions")) for (String field : List.of("responseSha256","rawCaptureSha256","valueSha256"))
      if (!position.path(field).isTextual() || !position.path(field).asText().matches("[0-9a-f]{64}")) return false;
    return true;
  }

  private static LiveReading authenticateLiveReading(ObjectNode row, Map<String,String> bodies,
      Map<String,ObjectNode> units, VerifiedSourceTextSet sources) {
    return authenticateLiveReading(row, bodies, units, sources.snapshotId());
  }

  private static LiveReading authenticateLiveReading(ObjectNode row, Map<String,String> bodies,
      Map<String,ObjectNode> units, String expectedSnapshotId) {
    requireFields(row, Set.of("outcome", "started", "raw"));
    ObjectNode outcome = OntologyRefinementInput.ReadingResult.reopen(object(row, "outcome")).toJson();
    ObjectNode metadata = object(outcome, "metadata"), started = object(row, "started"), raw = object(row, "raw"), request = object(outcome, "request");
    ObjectNode sourceMap = object(metadata, "sourceMap"), task = object(sourceMap, "scopedReadingTask");
    String key = text(outcome, "taskKey"), stage = text(task, "stage");
    requireFields(started, Set.of("schemaVersion","taskKey","kind","inputFingerprint","providerBindingKey","quotaScope","modelConfiguration","maxAttempts"));
    if (!"ontology-refinement-request-v1".equals(text(request,"schemaVersion")) || !"ontology-refinement-started-v1".equals(text(started, "schemaVersion")) || !key.equals(text(started, "taskKey"))
        || !key.equals(text(task, "taskKey")) || !key.equals(text(request, "taskId")) || !text(outcome, "kind").equals(text(started, "kind"))
        || !text(outcome, "kind").equals(text(request, "taskKind")) || !task.equals(object(metadata, "frozenTask"))
        || !metadata.path("modelConfiguration").equals(started.path("modelConfiguration")) || !metadata.path("modelConfiguration").equals(task.path("modelConfiguration"))
        || !metadata.path("inputFingerprint").equals(started.path("inputFingerprint")) || !metadata.path("providerBindingKey").equals(started.path("providerBindingKey"))
        || !text(metadata,"providerBindingKey").equals(text(started,"providerBindingKey")) || !text(metadata,"quotaScope").equals(text(started,"quotaScope")) || started.path("maxAttempts").asInt(-1)!=1
        || !metadata.path("requestStarted").isBoolean() || !metadata.path("requestStarted").booleanValue()
        || !metadata.path("requestEnded").isBoolean() || !metadata.path("requestEnded").booleanValue()
        || !metadata.path("structureValid").isBoolean() || !metadata.path("structureValid").booleanValue()) throw invalid("LIVE_STARTED_BINDING");
    ObjectNode runtime = object(metadata, "returnedRuntimeIdentity"), config = object(metadata, "modelConfiguration");
    if (!runtime.path("model").equals(config.path("model")) || !runtime.path("reasoningEffort").equals(config.path("reasoningEffort")) || text(runtime,"upstreamProvider").isBlank() || text(runtime,"sandbox").isBlank()) throw invalid("LIVE_RUNTIME_IDENTITY");
    byte[] inputBytes = decode(request, "inputBase64"), schemaBytes = decode(request, "schemaBase64"), rawBytes = decode(raw, "capturedUtf8Base64");
    ObjectNode actual = asObject(JSON.parseStrictJson(ImmutableBytes.copyOf(inputBytes)));
    var prepared = OntologyRefinementMaterial.prepareScopedLive(stage, actual, sourceMap);
    if (!Arrays.equals(inputBytes, prepared.request().untrustedInputJson().copyToByteArray()) || !Arrays.equals(schemaBytes, prepared.request().outputJsonSchema().copyToByteArray())
        || !text(request,"systemInstructions").equals(prepared.request().systemInstructions()) || !text(request,"taskKind").equals(prepared.request().taskKind()) || !key.equals(prepared.request().taskId()) || request.path("maxOutputBytes").asInt(-1)!=prepared.request().maxOutputBytes()
        || request.path("presentedUtf8Bytes").asLong(-1)!=prepared.presentedUtf8Bytes() || !text(metadata,"inputFingerprint").equals(OntologyBusinessRefiner.fingerprint(prepared.request(),task))) throw invalid("LIVE_REQUEST_DRIFT");
    if (!expectedSnapshotId.equals(text(actual,"sourceBasis")) || !"ontology-raw-capture-v1".equals(text(raw,"schemaVersion")) || !"COMPLETE".equals(text(raw,"status"))
        || !"COMPLETE".equals(text(metadata,"rawCaptureStatus")) || !"COMPLETE".equals(text(object(outcome,"rawResponse"),"status"))
        || raw.path("actualBytes").asLong(-1)!=rawBytes.length || outcome.path("rawResponse").path("actualBytes").asLong(-1)!=rawBytes.length
        || raw.path("retentionLimitBytes").asLong(-1)!=8L*1048576 || outcome.path("rawResponse").path("retentionLimitBytes").asLong(-1)!=8L*1048576) throw invalid("LIVE_RAW_CAPTURE");
    ObjectNode response = OntologyRefinementMaterial.parseScopedLive(prepared, ImmutableBytes.copyOf(rawBytes));
    if (!response.equals(object(outcome,"response"))) throw invalid("LIVE_RAW_RESPONSE_DRIFT");
    if(OntologyRefinementMaterial.numberedNativeSources(sourceMap))actual=prepared.input();
    Map<String,ObjectNode> sent = index(array(actual,"sourceUnits"),"sourceRef");
    if (sent.isEmpty() || !bodies.keySet().containsAll(sent.keySet())) throw invalid("LIVE_SOURCE_SET");
    for (var e : sent.entrySet()) if (!bodies.get(e.getKey()).equals(text(e.getValue(),"text"))) throw invalid("LIVE_SOURCE_BODY");
    for (JsonNode unit : array(actual,"codeUnits")) {
      ObjectNode physical = units.get(text(unit,"unitRef"));
      if (physical==null || !physical.path("sourceRef").equals(unit.path("sourceRef")) || !physical.path("startLine").equals(unit.path("startLine")) || !physical.path("endLine").equals(unit.path("endLine"))) throw invalid("LIVE_CODE_UNIT");
    }
    return new LiveReading(stage,actual,response,key,hash(rawBytes),prepared);
  }

  private static void projectLiveItems(ObjectNode after, ObjectNode originalCatalog, ObjectNode input, LiveReading proposal, LiveReading check,
      Map<String,ObjectNode> units, ArrayNode amendments, ArrayNode candidates, Map<String,JsonNode> acceptedFields,
      boolean full,Map<String,String> issues) {
    Map<String,ObjectNode> records = index(array(proposal.input(),"records"),"recordRef");
    Map<String,ObjectNode> allowed = index(array(proposal.input(),"allowedChanges"),"recordRef");
    Map<String,LiveRecordAliases> current = new LinkedHashMap<>();
    Map<String,Boolean> exactRecords = new LinkedHashMap<>();
    for (var e:records.entrySet()) {
      ObjectNode entry=e.getValue(); String category=text(entry,"category"), ref=e.getKey();
      if (!Set.of("objects","properties","detailLines","relations","actions","rules","measures","metrics","dimensions","effects","processes").contains(category)) throw invalid("LIVE_RECORD_CATEGORY");
      LiveRecordAliases found=liveRecord(object(after,"effectiveCatalog"),category,ref);
      LiveRecordAliases baseline=liveRecord(originalCatalog,category,ref);
      if(found==null || baseline==null || !input.path("recordPreimages").path(ref).isTextual()) throw invalid("LIVE_RECORD_PREIMAGE");
      current.put(ref,found); exactRecords.put(ref,baseline.value().equals(object(entry,"value")));
    }
    for (JsonNode atom:array(check.input(),"atoms")) {
      ObjectNode item=asObject(atom.path("value")); if (!"NEW_STATEMENT".equals(item.path("mode").asText())) continue;
      ObjectNode statement=object(item,"statement"), verdict=object(object(check.response(),"atomicReviews"),text(atom,"atomRef"));
      if(full && !"RECORD_FIELD".equals(statement.path("kind").asText()))continue;
      ObjectNode candidate=candidates.addObject().put("atomRef",text(atom,"atomRef")).put("proposalTaskRef",proposal.taskKey()).put("checkTaskRef",check.taskKey());
      if ("ontology-scoped-reading-input-v3".equals(input.path("schemaVersion").asText()) && !safeLiveStatement(statement)) {
        isolateUnsafeLiveCandidate(candidate,statement); continue;
      }
      candidate.set("statement",statement.deepCopy());
      if(full && issues.containsKey(text(atom,"atomRef"))) { candidate.put("disposition","ISOLATED").put("reason",issues.get(text(atom,"atomRef"))); continue; }
      String ref=statement.path("targetRef").asText(), field=statement.path("field").asText();
      LiveRecordAliases aliases=current.get(ref); ObjectNode record=aliases==null?null:aliases.value(), pre=records.get(ref), permission=allowed.get(ref);
      String fieldKey=hash(N.arrayNode().add(ref).add(field)); JsonNode locked=acceptedFields.get(fieldKey);
      boolean valid="RECORD_FIELD".equals(statement.path("kind").asText()) && record!=null && pre!=null && permission!=null
          && Set.of("meaning","name","identity","businessUnit","valueType","owners").contains(field) && containsText(permission.path("fields"),field)
          && containsText(permission.path("statementKinds"),"RECORD_FIELD") && ("owners".equals(field) ? statement.path("value").isArray() : statement.path("value").isTextual())
          && Boolean.TRUE.equals(exactRecords.get(ref))
          && object(pre,"value").has(field) && ("owners".equals(field) ? object(pre,"value").path(field).isArray() : object(pre,"value").path(field).isTextual())
          && (locked!=null || record.path(field).equals(object(pre,"value").path(field)))
          && "ACCEPT".equals(verdict.path("decision").asText()) && validLiveEvidence(statement.path("evidence"),units)
          && validLiveEvidence(verdict.path("evidence"),units);
      if (valid && "owners".equals(field)) {
        Set<String> owners = new HashSet<>(); for(JsonNode owner:statement.path("value")) {
          boolean exists=false; for(JsonNode o:array(object(after,"effectiveCatalog"),"objects"))
            if(owner.isTextual() && (owner.asText().equals(o.path("id").asText()) || owner.asText().equals(o.path("key").asText()))) exists=true;
          if (!exists || !owners.add(owner.asText())) valid=false;
        }
      }
      if (valid && locked!=null) {
        if (!locked.equals(statement.path("value")) || !record.path(field).equals(locked)) valid=false;
        else { candidate.put("disposition","RETAINED"); continue; }
      }
      if (!valid) { candidate.put("disposition","ISOLATED");
        if(full)candidate.put("reason",!"ACCEPT".equals(verdict.path("decision").asText())?"INDEPENDENT_REVIEW_"+verdict.path("decision").asText():"FIELD_PERMISSION_PREIMAGE_OR_EVIDENCE_INVALID");
        continue; }
      ObjectNode amendment=amendments.addObject().put("atomRef",text(atom,"atomRef")).put("recordRef",ref).put("field",field).put("proposalTaskRef",proposal.taskKey()).put("checkTaskRef",check.taskKey());
      amendment.set("before",record.path(field).deepCopy()); amendment.set("after",statement.path("value").deepCopy());
      amendment.set("evidence",statement.path("evidence").deepCopy());
      ArrayNode positions=amendment.putArray("sourcePositions");
      positions.addObject().put("taskRef",proposal.taskKey()).put("pointer",text(atom,"pointer"))
          .put("responseSha256",hash(proposal.response())).put("rawCaptureSha256",proposal.rawSha256()).put("valueSha256",hash(item));
      positions.addObject().put("taskRef",check.taskKey()).put("pointer","/atomicReviews/"+escapePointer(text(atom,"atomRef")))
          .put("responseSha256",hash(check.response())).put("rawCaptureSha256",check.rawSha256()).put("valueSha256",hash(verdict));
      aliases.set(field,statement.path("value")); acceptedFields.put(fieldKey,statement.path("value").deepCopy()); candidate.put("disposition","ADOPTED");
    }
  }
  private static void projectTypedLiveReviewItems(ObjectNode after,ObjectNode originalLayer,ObjectNode originalCatalog,LiveReading proposal,LiveReading check,
      Map<String,ObjectNode> units,ArrayNode candidates,Map<String,String> issues,Map<String,ObjectNode> acceptedClaims,boolean safeProjection) {
    ObjectNode layer=object(after,"scopedRelations");
    Map<String,ObjectNode> selected=index(array(proposal.input(),"records"),"recordRef"), menu=index(array(proposal.input(),"acceptedRecords"),"itemRef");
    for(JsonNode atom:array(check.input(),"atoms")) {
      ObjectNode item=asObject(atom.path("value")); String atomRef=text(atom,"atomRef");
      if("NEW_STATEMENT".equals(item.path("mode").asText())
          && Set.of("RECORD_FIELD", "MEMBER_REVIEW").contains(item.path("statement").path("kind").asText()))continue;
      ObjectNode verdict=object(object(check.response(),"atomicReviews"),atomRef);
      ObjectNode candidate=candidates.addObject().put("atomRef",atomRef).put("proposalTaskRef",proposal.taskKey()).put("checkTaskRef",check.taskKey());
      String problem=issues.get(atomRef), decision=verdict.path("decision").asText();
      if(problem==null && !"ACCEPT".equals(decision))problem="INDEPENDENT_REVIEW_"+decision;
      if(problem==null && !validLiveEvidence(verdict.path("evidence"),units))problem="REVIEW_SOURCE_INVALID";
      if("REUSE_EXISTING".equals(item.path("mode").asText())) {
        String ref=item.path("existingItemRef").asText(); ObjectNode prior=liveAcceptedRecord(originalLayer,originalCatalog,selected,menu.get(ref),ref);
        if(problem==null && prior==null)problem="ACCEPTED_RECORD_NOT_AUTHENTICATED";
        if(problem==null)candidate.put("disposition","RETAINED").put("itemRef",ref);
        else candidate.put("disposition","ISOLATED").put("reason",problem);
        candidate.put("reviewReason",publicLiveText(verdict.path("reason").asText())); continue;
      }
      if(!"NEW_STATEMENT".equals(item.path("mode").asText()))throw invalid("LIVE_STATEMENT_MODE");
      ObjectNode statement=object(item,"statement");
      if (safeProjection && !safeLiveStatement(statement)) {
        isolateUnsafeLiveCandidate(candidate,statement); continue;
      }
      candidate.set("statement",statement.deepCopy());
      String kind=statement.path("kind").asText(), target=statement.path("targetRef").asText();
      String scope=text(proposal.input(),"scopeRef"), statementScope=statement.path("scope").asText();
      if(problem==null && !validLiveEvidence(statement.path("evidence"),units))problem="STATEMENT_SOURCE_INVALID";
      if(problem==null && (statementScope.isBlank() || statement.path("text").asText().isBlank()))problem="STATEMENT_SCOPE_OR_TEXT_MISSING";
      ObjectNode owner=null; boolean deferred=false;
      switch(kind) {
        case "OBJECT_BOUNDARY" -> {
          if(problem==null && !liveSelectedObject(selected,target))problem="BOUNDARY_TARGET_NOT_OBJECT";
          if(problem==null && !liveRelatedObjects(selected,statement.path("relatedObjectRefs")))problem="RELATED_OBJECT_INVALID";
          if(problem==null && "PART_WHOLE".equals(statement.path("decision").asText())) {
            String part=statement.path("partRef").asText(),whole=statement.path("wholeRef").asText();
            if(!liveSelectedObject(selected,part)||!liveSelectedObject(selected,whole)||part.equals(whole)||!(target.equals(part)||target.equals(whole)))problem="BOUNDARY_ROLES_INVALID";
            else { problem=livePartWholeProblem(after,part,whole,scope); deferred="PART_WHOLE_ROLE_PROOF_MISSING".equals(problem); }
          }
        }
        case "RELATION_FACT" -> {
          String from=statement.path("fromRef").asText(),to=statement.path("toRef").asText();
          if(problem==null && (!liveSelectedObject(selected,from)||!liveSelectedObject(selected,to)))problem="RELATION_ENDPOINT_INVALID";
          if(problem==null && !liveTargetLinked(selected.get(target),target,from,to)) { problem="TARGET_SCOPE_LINKAGE_MISSING"; deferred=true; }
          if(problem==null && "PART_WHOLE".equals(statement.path("relationKind").asText())) {
            problem=livePartWholeProblem(after,from,to,scope); deferred="PART_WHOLE_ROLE_PROOF_MISSING".equals(problem);
          }
        }
        case "RELATION_FACET" -> {
          String ref=statement.path("ownerRelationRef").asText(); owner=liveAcceptedRecord(originalLayer,originalCatalog,selected,menu.get(ref),ref);
          boolean nativeOwner = false;
          if (owner == null && "native-first-reading-review".equals(proposal.prepared().sourceMap().at("/scopedReadingTask/protocolVersion").asText())) {
            owner = nativeAcceptedRelation(after, selected, ref, scope);
            nativeOwner = owner != null;
          }
          if(problem==null && (owner==null || !nativeOwner && !Set.of("ASSOCIATION","PART_WHOLE").contains(owner.path("kind").asText()))) { problem="OWNER_RELATION_NOT_ACCEPTED"; deferred=true; }
          if(problem==null && !scope.equals(owner.path("scopeRef").asText())) { problem="OWNER_SCOPE_MISMATCH"; deferred=true; }
          if(problem==null && !(nativeOwner && target.equals(ref)) && !liveTargetLinked(selected.get(target),target,owner.path("fromRef").asText(),owner.path("toRef").asText())) { problem="TARGET_SCOPE_LINKAGE_MISSING"; deferred=true; }
          if(problem==null && Set.of("CONDITION","ACTION","RESULT").contains(statement.path("facet").asText()) && statement.path("operationRefs").isEmpty()) { problem="OPERATION_REQUIRED"; deferred=true; }
          if(problem==null && "CONNECTION".equals(statement.path("facet").asText())) {
            if(!statement.path("connections").isArray() || statement.path("connections").isEmpty()) { problem="CONNECTION_REQUIRED"; deferred=true; }
            else for(JsonNode c:statement.path("connections")) if(c.path("sourceField").asText().isBlank()||c.path("targetField").asText().isBlank()||c.path("meaning").asText().isBlank()) { problem="CONNECTION_INCOMPLETE"; deferred=true; break; }
          }
        }
        case "DISPLAY_SUGGESTION" -> {
          if(problem==null && (!liveSelectedObject(selected,target)||!liveRelatedObjects(selected,statement.path("relatedObjectRefs"))))problem="DISPLAY_OBJECT_INVALID";
          if("NEST".equals(statement.path("mode").asText())) {
            String ref=statement.path("compositionRef").asText(); owner=liveAcceptedRecord(originalLayer,originalCatalog,selected,menu.get(ref),ref);
            if(problem==null && (owner==null || !"PART_WHOLE".equals(owner.path("kind").asText()) || !scope.equals(owner.path("scopeRef").asText())
                || !liveDisplayEndpoints(statement,owner))) { problem="NEST_REQUIRES_COMPOSITION"; deferred=true; }
            if("NEST_REQUIRES_COMPOSITION".equals(problem))deferred=true;
          } else if(problem==null && !statement.path("compositionRef").isNull())problem="DISPLAY_COMPOSITION_UNEXPECTED";
        }
        default -> { if(problem==null){problem="UNSUPPORTED_STATEMENT_KIND";deferred=true;} }
      }
      if(problem!=null) {
        candidate.put("disposition",deferred?"CANDIDATE":"ISOLATED").put("reason",problem).put("reviewReason",publicLiveText(verdict.path("reason").asText())); continue;
      }
      ObjectNode frozenQuestion=index(array(proposal.input(),"questions"),"questionRef").get(text(atom,"questionRef"));
      if(frozenQuestion==null)throw invalid("LIVE_QUESTION_SCOPE");
      String claimKey=hash(N.arrayNode().add(scope).add(frozenQuestion.deepCopy()).add(statement.deepCopy()).add(verdict.path("evidence").deepCopy()));
      ObjectNode retained=acceptedClaims.get(claimKey);
      if(retained!=null) {
        appendLivePositions(retained,proposal,check,atom,item,verdict);
        candidate.put("disposition","RETAINED").put("itemRef",text(retained,"itemRef")); continue;
      }
      String ref="native:"+atomRef;
      ObjectNode record=N.objectNode().put("itemRef",ref).put("scopeRef",scope).put("scope",statementScope).put("sourceCheck","VERIFIED")
          .put("semanticReview","ACCEPTED").put("disposition","ADOPTED").put("origin","AUTHENTICATED_NATIVE_MODEL_REVIEW")
          .put("reviewAuthor","model-review:"+check.taskKey()).put("reviewSha256",hash(check.response()));
      record.set("originalClaim",statement.deepCopy()); record.set("evidence",statement.path("evidence").deepCopy());
      appendLivePositions(record,proposal,check,atom,item,verdict);
      switch(kind) {
        case "OBJECT_BOUNDARY" -> {
          record.put("kind","OBJECT_BOUNDARY").put("objectRef",target).put("boundaryDecision",statement.path("decision").asText()).put("scope",statementScope).put("text",statement.path("text").asText());
          for(String f:List.of("relatedObjectRefs","partRef","wholeRef"))record.set(f,statement.path(f).deepCopy());
          layer.withArray("boundaryDecisions").add(record);
        }
        case "RELATION_FACT" -> {
          record.put("kind",statement.path("relationKind").asText()).put("fromRef",statement.path("fromRef").asText()).put("toRef",statement.path("toRef").asText()).put("operationCheck","NOT_APPLICABLE");
          if("PART_WHOLE".equals(statement.path("relationKind").asText()))record.put("partRef",statement.path("fromRef").asText()).put("wholeRef",statement.path("toRef").asText());
          layer.withArray("adoptedItems").add(record);
        }
        case "RELATION_FACET" -> {
          String facet=statement.path("facet").asText();
          record.put("kind","RELATION_FACET").put("ownerRelationRef",statement.path("ownerRelationRef").asText()).put("fromRef",owner.path("fromRef").asText()).put("toRef",owner.path("toRef").asText())
              .put("facet",liveFacetBucket(facet)).put("operationCheck",statement.path("operationRefs").isEmpty()?"NOT_APPLICABLE":"VERIFIED");
          record.set("operationRefs",statement.path("operationRefs").deepCopy()); record.set("connections",statement.path("connections").deepCopy());
          if(!statement.path("connections").isEmpty())record.put("fieldBindingCheck","MODEL_REVIEWED_NOT_MACHINE_PROVEN");
          layer.withArray("facets").add(record);
        }
        case "DISPLAY_SUGGESTION" -> {
          record.put("kind","DISPLAY_SUGGESTION").put("objectRef",target).put("mode",statement.path("mode").asText()).put("text",statement.path("text").asText());
          record.set("relatedObjectRefs",statement.path("relatedObjectRefs").deepCopy()); record.set("compositionRef",statement.path("compositionRef").deepCopy());
          if("NEST".equals(statement.path("mode").asText())) { record.set("partRef",owner.path("partRef").deepCopy()); record.set("wholeRef",owner.path("wholeRef").deepCopy()); }
          layer.withArray("displaySuggestions").add(record);
        }
        default -> throw invalid("LIVE_STATEMENT_KIND");
      }
      acceptedClaims.put(claimKey,record); candidate.put("disposition","ADOPTED").put("itemRef",ref);
    }
  }

  private static void appendLivePositions(ObjectNode record,LiveReading proposal,LiveReading check,JsonNode atom,ObjectNode item,ObjectNode verdict) {
    ArrayNode positions=record.withArray("sourcePositions"); String atomRef=text(atom,"atomRef");
    positions.addObject().put("taskRef",proposal.taskKey()).put("pointer",text(atom,"pointer")).put("responseSha256",hash(proposal.response())).put("rawCaptureSha256",proposal.rawSha256()).put("valueSha256",hash(item));
    positions.addObject().put("taskRef",check.taskKey()).put("pointer","/atomicReviews/"+escapePointer(atomRef)).put("responseSha256",hash(check.response())).put("rawCaptureSha256",check.rawSha256()).put("valueSha256",hash(verdict));
  }

  private static ObjectNode liveAcceptedRecord(ObjectNode layer,ObjectNode originalCatalog,Map<String,ObjectNode> selected,ObjectNode menu,String ref) {
    if(menu==null)return null;
    if(ref.startsWith("current-definition:")) {
      String key=menu.path("recordRef").asText(); ObjectNode row=selected.get(key);
      if(row==null || !ref.equals("current-definition:"+key) || !row.path("category").equals(menu.path("category")) || !row.path("value").equals(menu.path("value")))return null;
      LiveRecordAliases baseline=liveRecord(originalCatalog,row.path("category").asText(),key);
      return baseline!=null && baseline.value().equals(row.path("value")) ? menu : null;
    }
    ObjectNode found=null;
    for(String bucket:List.of("adoptedItems","facets","boundaryDecisions","displaySuggestions")) {
      JsonNode rows=layer.path(bucket); if(!rows.isArray())continue;
      for(JsonNode n:rows) if(ref.equals(n.path("itemRef").asText()) && "ADOPTED".equals(n.path("disposition").asText())) {
        if(found!=null)throw invalid("LIVE_ACCEPTED_RECORD_ALIAS"); found=asObject(n);
      }
    }
    if(found==null)return null;
    ObjectNode projected=N.objectNode().put("itemRef",ref);
    for(String f:List.of("kind","fromRef","toRef","ownerRelationRef","facet","scopeRef","partRef","wholeRef"))if(found.has(f))projected.set(f,found.path(f).deepCopy());
    if("RELATION_FACET".equals(found.path("kind").asText()) && found.path("ownerRelationRef").isTextual()) {
      ObjectNode relation=null; String owner=found.path("ownerRelationRef").asText();
      for(JsonNode n:layer.path("adoptedItems"))if(owner.equals(n.path("itemRef").asText()) && "ADOPTED".equals(n.path("disposition").asText())) {
        if(relation!=null)throw invalid("LIVE_ACCEPTED_RECORD_ALIAS"); relation=asObject(n);
      }
      if(relation==null || !relation.path("fromRef").isTextual() || !relation.path("toRef").isTextual()
          || found.has("fromRef") && !found.path("fromRef").equals(relation.path("fromRef"))
          || found.has("toRef") && !found.path("toRef").equals(relation.path("toRef")))return null;
      projected.set("fromRef",relation.path("fromRef").deepCopy()); projected.set("toRef",relation.path("toRef").deepCopy());
    }
    if(found.has("originalClaim"))projected.set("claim",found.path("originalClaim").deepCopy());
    return projected.equals(menu)?found:null;
  }

  /** Existing relation authority comes from its own accepted member, never a name/menu flag. */
  private static ObjectNode nativeAcceptedRelation(ObjectNode after, Map<String, ObjectNode> selected,
      String ref, String scope) {
    ObjectNode row = selected.get(ref);
    if (row == null || !"relations".equals(row.path("category").asText())) return null;
    int accepted = 0;
    for (JsonNode review : after.at("/nativeReviews/members"))
      if (ref.equals(review.path("recordRef").asText()) && "ADOPTED".equals(review.path("disposition").asText())
          && "KEEP".equals(review.at("/claim/disposition").asText())) accepted++;
    if (accepted != 1) return null;
    ObjectNode found = null;
    Set<String> objects = new HashSet<>();
    for (JsonNode value : after.at("/effectiveCatalog/objects")) objects.add(value.path("id").asText());
    for (JsonNode value : after.at("/effectiveCatalog/relations")) if (ref.equals(value.path("id").asText())) {
      if (found != null || !objects.contains(value.path("fromRef").asText())
          || !objects.contains(value.path("toRef").asText())) return null;
      found = asObject(value).deepCopy().put("scopeRef", scope);
    }
    return found;
  }

  private static boolean liveSelectedObject(Map<String,ObjectNode> selected,String ref) {
    ObjectNode row=selected.get(ref); return row!=null && "objects".equals(row.path("category").asText());
  }
  private static boolean liveRelatedObjects(Map<String,ObjectNode> selected,JsonNode refs) {
    if(!refs.isArray())return false; Set<String> seen=new HashSet<>();
    for(JsonNode ref:refs)if(!ref.isTextual() || !seen.add(ref.asText()) || !liveSelectedObject(selected,ref.asText()))return false;
    return true;
  }
  private static boolean liveTargetLinked(ObjectNode row,String ref,String from,String to) {
    if(row==null)return false; if("objects".equals(row.path("category").asText()))return ref.equals(from)||ref.equals(to);
    JsonNode value=row.path("value"); for(String field:List.of("ownerRef","fromRef","toRef"))if(value.path(field).isTextual() && (from.equals(value.path(field).asText()) || to.equals(value.path(field).asText())))return true;
    JsonNode owners=value.path("owners"); if(owners.isArray())for(JsonNode owner:owners)if(owner.isTextual() && (from.equals(owner.asText()) || to.equals(owner.asText())))return true;
    return false;
  }
  private static boolean liveDisplayEndpoints(ObjectNode statement,ObjectNode owner) {
    String target=statement.path("targetRef").asText(),part=owner.path("partRef").asText(),whole=owner.path("wholeRef").asText();
    String from=owner.path("fromRef").asText(),to=owner.path("toRef").asText();
    if(part.isBlank() || whole.isBlank() || part.equals(whole)
        || !(part.equals(from) && whole.equals(to) || part.equals(to) && whole.equals(from))
        || !target.equals(part) && !target.equals(whole))return false;
    return containsText(statement.path("relatedObjectRefs"),target.equals(part)?whole:part);
  }
  private static String liveFacetBucket(String facet) {
    return switch(facet){case "CONNECTION"->"connections";case "CONSTRAINT"->"constraints";case "CONDITION"->"conditions";case "ACTION"->"actions";case "RESULT"->"results";default->throw invalid("LIVE_FACET_KIND");};
  }
  private static String livePartWholeProblem(ObjectNode view,String part,String whole,String scope) {
    if(part.equals(whole))return "PART_WHOLE_CYCLE";
    Map<String,Set<String>> explicit=new LinkedHashMap<>(), possible=new LinkedHashMap<>(); JsonNode layer=view.path("scopedRelations");
    for(JsonNode row:layer.path("adoptedItems")) if("ADOPTED".equals(row.path("disposition").asText()) && "PART_WHOLE".equals(row.path("kind").asText()) && scope.equals(row.path("scopeRef").asText())) {
      String from=row.path("fromRef").asText(),to=row.path("toRef").asText(),p=row.path("partRef").asText(),w=row.path("wholeRef").asText();
      if(!p.isBlank() && !w.isBlank() && !p.equals(w) && (p.equals(from)&&w.equals(to)||p.equals(to)&&w.equals(from)))liveEdge(explicit,p,w);
      else if(!from.isBlank() && !to.isBlank()) { liveEdge(possible,from,to); liveEdge(possible,to,from); }
    }
    for(JsonNode row:layer.path("boundaryDecisions")) if("ADOPTED".equals(row.path("disposition").asText()) && "PART_WHOLE".equals(row.path("boundaryDecision").asText()) && scope.equals(row.path("scopeRef").asText())) {
      String p=row.path("partRef").asText(),w=row.path("wholeRef").asText();
      if(!p.isBlank() && !w.isBlank() && !p.equals(w))liveEdge(explicit,p,w);
      else if(row.path("objectRef").isTextual())for(JsonNode related:row.path("relatedObjectRefs"))if(related.isTextual()) {
        liveEdge(possible,row.path("objectRef").asText(),related.asText()); liveEdge(possible,related.asText(),row.path("objectRef").asText());
      }
    }
    for(JsonNode row:view.path("reviewedComposition").path("facts")) if(scope.equals(row.path("scopeRef").asText()) && row.path("partRef").isTextual() && row.path("wholeRef").isTextual())
      liveEdge(explicit,row.path("partRef").asText(),row.path("wholeRef").asText());
    if(livePathExists(explicit,whole,part))return "PART_WHOLE_CYCLE";
    explicit.forEach((from,values)->possible.computeIfAbsent(from,k->new LinkedHashSet<>()).addAll(values));
    return livePathExists(possible,whole,part)?"PART_WHOLE_ROLE_PROOF_MISSING":null;
  }
  private static void liveEdge(Map<String,Set<String>> edges,String from,String to) {
    edges.computeIfAbsent(from,k->new LinkedHashSet<>()).add(to);
  }
  private static boolean livePathExists(Map<String,Set<String>> edges,String from,String target) {
    Set<String> seen=new HashSet<>(); List<String> pending=new ArrayList<>(); pending.add(from);
    for(int i=0;i<pending.size();i++){String next=pending.get(i); if(next.equals(target))return true; if(seen.add(next))pending.addAll(edges.getOrDefault(next,Set.of()));}
    return false;
  }

  private static void projectLiveQuestionDispositions(ObjectNode layer,LiveReading proposal,LiveReading check,ArrayNode candidates,
      ArrayNode amendments,int candidateStart,int amendmentStart) {
    Map<String,ObjectNode> byAtom=new LinkedHashMap<>(); for(int i=candidateStart;i<candidates.size();i++)byAtom.put(text(candidates.get(i),"atomRef"),asObject(candidates.get(i)));
    Map<String,String> amended=new LinkedHashMap<>(); for(int i=amendmentStart;i<amendments.size();i++)amended.put(text(amendments.get(i),"atomRef"),text(amendments.get(i),"itemRef"));
    Map<String,ObjectNode> questions=index(array(proposal.input(),"questions"),"questionRef");
    ArrayNode dispositions=layer.withArray("liveQuestionDispositions");
    for(var entry:questions.entrySet()) {
      String questionRef=entry.getKey(); ObjectNode question=entry.getValue(),answer=object(object(proposal.response(),"questionAnswers"),questionRef);
      ObjectNode disposition=dispositions.addObject().put("questionRef",questionRef).put("problem",publicLiveText(question.path("problem").asText())).put("outcome",text(answer,"outcome")).put("proposalTaskRef",proposal.taskKey()).put("checkTaskRef",check.taskKey());
      ArrayNode targetRefs=disposition.putArray("targetRefs"); for(JsonNode target:array(question,"targetRefs")) { OntologyCatalogPublisher.requireCurrentPublicSafety(target,"/targetRefs"); targetRefs.add(target.deepCopy()); }
      boolean boundaryNotEstablished=false;
      ArrayNode accepted=disposition.putArray("acceptedItemRefs"),isolated=disposition.putArray("isolatedAtomRefs"),unsupported=disposition.putArray("unsupportedAtomRefs"),reasons=disposition.putArray("reasons");
      for(JsonNode atom:array(check.input(),"atoms"))if(questionRef.equals(atom.path("questionRef").asText())) {
        String id=text(atom,"atomRef"); ObjectNode candidate=byAtom.get(id); if(candidate==null) { isolated.add(id); reasons.addObject().put("atomRef",id).put("code","CANDIDATE_MISSING"); continue; }
        String state=candidate.path("disposition").asText();
        if("ADOPTED".equals(state)||"RETAINED".equals(state)) {
          String ref=candidate.path("itemRef").asText(amended.getOrDefault(id,""));
          if(ref.isBlank()) { isolated.add(id); reasons.addObject().put("atomRef",id).put("code","RETAINED_REFERENCE_MISSING"); }
          else {
            accepted.add(ref);
            if("OBJECT_BOUNDARY".equals(candidate.path("statement").path("kind").asText()) && "NOT_ESTABLISHED".equals(candidate.path("statement").path("decision").asText())) {
              boundaryNotEstablished=true; reasons.addObject().put("atomRef",id).put("code","BOUNDARY_NOT_ESTABLISHED");
            }
          }
        } else if("CANDIDATE".equals(state)) { unsupported.add(id); reasons.addObject().put("atomRef",id).put("code",candidate.path("reason").asText("UNSUPPORTED"))
            .put("detail",publicLiveText(check.response().path("atomicReviews").path(id).path("reason").asText())); }
        else { isolated.add(id); reasons.addObject().put("atomRef",id).put("code",candidate.path("reason").asText("NOT_ACCEPTED"))
            .put("detail",publicLiveText(check.response().path("atomicReviews").path(id).path("reason").asText())); }
      }
      ArrayNode missing=disposition.putArray("missingSources"); for(JsonNode value:array(answer,"missingSources"))missing.add(publicLiveText(value.asText()));
      ArrayNode remaining=disposition.putArray("unansweredRequirements"); boolean fragmentsValid=true;
      for(JsonNode value:array(object(check.response(),"unansweredRequirements"),questionRef)) {
        String fragment=value.path("originalFragment").asText(), explanation=value.path("explanation").asText();
        if(fragment.isBlank() || !question.path("problem").asText().contains(fragment)){fragmentsValid=false; reasons.addObject().put("code","UNANSWERED_FRAGMENT_INVALID");}
        remaining.addObject().put("originalFragment",publicLiveText(fragment)).put("explanation",publicLiveText(explanation));
      }
      boolean resolved=!boundaryNotEstablished && !accepted.isEmpty() && isolated.isEmpty() && unsupported.isEmpty() && missing.isEmpty() && remaining.isEmpty() && fragmentsValid
          && Set.of("RETAIN","PROPOSE").contains(answer.path("outcome").asText());
      disposition.put("status",resolved?"RESOLVED":accepted.isEmpty()?"UNRESOLVED":"PARTIAL");
    }
  }
  private static String publicLiveText(String value) {
    if(value==null)return "";
    try { OntologyCatalogPublisher.requireCurrentPublicSafety(N.textNode(value),""); return value; }
    catch(IllegalArgumentException unsafe) { return "[PATH_REDACTED]"; }
  }

  /** Exposes only bounded disposition fields from the private live report. */
  public static ArrayNode publicLiveDispositionSummary(ArrayNode dispositions) {
    ArrayNode result = N.arrayNode();
    for (JsonNode value : dispositions) {
      ObjectNode disposition = asObject(value), row = result.addObject()
          .put("scopeRef", publicLiveText(text(disposition, "scopeRef")))
          .put("state", publicLiveText(text(disposition, "state")));
      if (disposition.has("reason")) row.put("reason", publicLiveText(text(disposition, "reason")));
    }
    OntologyCatalogPublisher.requireCurrentPublicSafety(result, "");
    return result;
  }

  /** Exposes only bounded supplement receipt fields from the private live report. */
  public static ArrayNode publicLiveSupplementSummary(ArrayNode supplements) {
    ArrayNode result = N.arrayNode();
    for (JsonNode value : supplements) {
      ObjectNode supplement = asObject(value), row = result.addObject();
      for (String field : List.of("scopeRef", "sourceRef", "beforeSha256", "afterSha256", "sourceSha256", "state"))
        row.put(field, publicLiveText(text(supplement, field)));
      for (String field : List.of("questionRefs", "operationRefs")) {
        ArrayNode refs = row.putArray(field);
        for (JsonNode ref : array(supplement, field)) {
          if (!ref.isTextual()) throw invalid("LIVE_REPORT_REFERENCE");
          refs.add(publicLiveText(ref.asText()));
        }
      }
    }
    OntologyCatalogPublisher.requireCurrentPublicSafety(result, "");
    return result;
  }

  /** Bounded inspection of authenticated observations without exposing source or raw response text. */
  public static ArrayNode publicLiveObservationSummary(ArrayNode observations) {
    ArrayNode result = N.arrayNode();
    for (JsonNode value : observations) {
      ObjectNode observation = asObject(value), row = result.addObject()
          .put("scopeRef",publicLiveText(text(observation,"scopeRef")))
          .put("state",text(observation,"state")).put("reason",text(observation,"reason"));
      ArrayNode questions = row.putArray("questions");
      for (JsonNode q : array(observation,"questions")) {
        ObjectNode question = asObject(q), projected = questions.addObject()
            .put("questionRef",publicLiveText(text(question,"questionRef")))
            .put("problem",publicLiveText(text(question,"problem")));
        ArrayNode targets = projected.putArray("targetRefs");
        for (JsonNode target : array(question,"targetRefs")) targets.add(publicLiveText(target.asText()));
      }
      ArrayNode tasks = row.putArray("taskRefs");
      for (JsonNode task : array(observation,"taskRefs")) tasks.add(publicLiveText(task.asText()));
    }
    OntologyCatalogPublisher.requireCurrentPublicSafety(result, "");
    return result;
  }

  private static boolean safeLiveStatement(JsonNode value) {
    try { OntologyCatalogPublisher.requireCurrentPublicSafety(value, ""); return true; }
    catch (IllegalArgumentException unsafe) { return false; }
  }

  private static void isolateUnsafeLiveCandidate(ObjectNode candidate, ObjectNode statement) {
    candidate.put("disposition", "ISOLATED").put("reason", "PUBLIC_CONTENT_UNSAFE").put("statementSha256",hash(statement));
    JsonNode target = statement.path("targetRef");
    if (target.isTextual() && safeLiveStatement(target)) candidate.put("recordRef",target.asText());
  }

  private record LiveRecordAliases(String typedCategory, ObjectNode typed, ObjectNode generic) {
    ObjectNode value() { return typed!=null?typed:generic; }
    void set(String field,JsonNode value) {
      if(typed!=null)typed.set(field,value.deepCopy());
      if(generic!=null)generic.set(field,value.deepCopy());
    }
  }
  private static LiveRecordAliases liveRecordAliases(ObjectNode catalog,String ref) {
    ObjectNode typed=null,generic=null; String typedCategory=null;
    for(String bucket:List.of("objects","properties","records","detailLines","relations","actions","rules","measures","metrics","dimensions","effects","processes")) {
      JsonNode rows=catalog.path(bucket); if(!rows.isArray()) continue;
      for(JsonNode item:rows) if(ref.equals(item.path("id").asText()) || ref.equals(item.path("key").asText())) {
        ObjectNode matched=asObject(item);
        if("records".equals(bucket)) { if(generic!=null)throw invalid("LIVE_RECORD_ALIAS"); generic=matched; }
        else { if(typed!=null)throw invalid("LIVE_RECORD_ALIAS"); typed=matched; typedCategory=bucket; }
      }
    }
    if(typed==null && generic==null)return null;
    if(typed!=null && generic!=null && (!typedCategory.equals(generic.path("kind").asText()) || !typed.equals(generic))) throw invalid("LIVE_RECORD_ALIAS");
    return new LiveRecordAliases(typedCategory,typed,generic);
  }
  private static LiveRecordAliases liveRecord(ObjectNode catalog,String category,String ref) {
    LiveRecordAliases aliases=liveRecordAliases(catalog,ref);
    if(aliases==null)return null;
    if(aliases.typed()!=null && !category.equals(aliases.typedCategory())
        || aliases.generic()!=null && !category.equals(aliases.generic().path("kind").asText())) throw invalid("LIVE_RECORD_ALIAS");
    return aliases;
  }
  private static boolean containsText(JsonNode values,String expected) { if(!values.isArray())return false; for(JsonNode v:values)if(v.isTextual() && expected.equals(v.asText()))return true; return false; }
  private static boolean validLiveEvidence(JsonNode evidence,Map<String,ObjectNode> units) {
    if(!evidence.isArray() || evidence.isEmpty())return false; for(JsonNode e:evidence) { ObjectNode u=units.get(e.path("unitRef").asText()); if(u==null || !e.path("startLine").isIntegralNumber() || !e.path("endLine").isIntegralNumber() || e.path("startLine").asInt()<u.path("startLine").asInt() || e.path("endLine").asInt()>u.path("endLine").asInt() || e.path("startLine").asInt()>e.path("endLine").asInt())return false; } return true;
  }

  /** Authentication of an existing bounded pair never authorizes another model start. */
  public static VerifiedScopedRelations openScopedRepairs(OntologyArtifactReader reader,AnalysisRunId baseRun,
      AnalysisRunOutput baseOutput,ObjectNode input,VerifiedSourceTextSet sources,ObjectNode jobs,String expectedBaseSha){
    if(reader==null||baseOutput==null||baseOutput.ontologyOutput()==null||!sources.snapshotId().equals(baseOutput.selectedSourceBasis().snapshotId().value()))throw invalid("AUTHENTICATED_BASE_REQUIRED");
    var saved=reader.readVerifiedCatalog(baseRun,baseOutput,32*1048576);
    if(!expectedBaseSha.equals(saved.reference().sha256().value()))throw invalid("BASE_CATALOG_SHA");
    ObjectNode catalog=saved.consume(reader, baseRun, baseOutput, expectedBaseSha);
    if(!object(catalog,"sourceBasis").equals(OntologyPublicationSupport.metadataNode(baseOutput.selectedSourceBasis())))throw invalid("BASE_SOURCE_BASIS");
    ObjectNode view=projectSavedRepairs(object(catalog,"derivedView"),input,sources,jobs);
    return new VerifiedScopedRelations(catalog,view,input,baseOutput.ontologyOutput(),saved.reference(),
        List.of(sources.capabilityProfileRef(),sources.sourceInventoryRef(),sources.verifiedSnapshotRef()),jobs);
  }

  private static ObjectNode projectSavedRepairs(ObjectNode original,ObjectNode input,VerifiedSourceTextSet sources,ObjectNode jobs){
    requireFields(input,Set.of("schemaVersion","sourceSnapshotId","objectPreimages","sourceUnits","issueOrigins","savedRepairPairs"));
    if(!SCOPED_REPAIR_INPUT_VERSION.equals(text(input,"schemaVersion"))||!sources.snapshotId().equals(text(input,"sourceSnapshotId")))throw invalid("REPAIR_INPUT_BASIS");
    Map<String,ObjectNode> objects=index(array(object(original,"effectiveCatalog"),"objects"),"id","key");
    object(input,"objectPreimages").fields().forEachRemaining(e->{if(!objects.containsKey(e.getKey())||!hash(objects.get(e.getKey())).equals(e.getValue().asText()))throw invalid("REPAIR_OBJECT_PREIMAGE");});
    Map<String,String> bodies=sourceBodies(input,sources);ObjectNode menu=OntologyRefinementSourceMenu.compileAtomicUnits(sources,array(input,"sourceUnits"));
    Map<String,ObjectNode> units=index(array(menu,"codeUnits"),"unitRef");
    ObjectNode after=original.deepCopy(),layer=object(after,"scopedRelations");
    if(!SCOPED_VIEW_VERSION.equals(text(layer,"schemaVersion")))throw invalid("REPAIR_PARENT_VERSION");
    layer.put("schemaVersion",SCOPED_REPAIR_VIEW_VERSION);
    for(String key:List.of("boundaryDecisions","explanationSupplements","repairDispositions","replacementReceipts","modelReviewReceipts","atomicIsolations"))layer.putArray(key);
    Map<String,ObjectNode> origins=new LinkedHashMap<>();
    for(JsonNode value:array(input,"issueOrigins")){
      ObjectNode row=asObject(value),response=transport(row,"response");verifyRaw(row,response);boolean bound=false;
      for(JsonNode r:original.at("/scopedRelations/readingReceipts"))if(row.path("requestSha256").equals(r.path("requestSha256"))&&row.path("responseSha256").equals(r.path("responseSha256"))&&row.path("rawCaptureSha256").equals(r.path("rawCaptureSha256")))bound=true;
      if(!bound||origins.putIfAbsent(text(row,"responseSha256"),response)!=null)throw invalid("REPAIR_ORIGIN_NOT_IN_BASE");
    }
    Map<String,ObjectNode> pairs=index(array(input,"savedRepairPairs"),"pairId"),pending=new java.util.TreeMap<>(pairs);Set<String> done=new LinkedHashSet<>();
    if(!pairs.keySet().equals(fieldSet(jobs)))throw invalid("REPAIR_JOB_SET");
    Map<String,JsonNode> priorIssues=new LinkedHashMap<>();
    while(!pending.isEmpty()){
      String selected=null;for(var e:pending.entrySet()){
        Set<String> dependencies=new LinkedHashSet<>();for(JsonNode d:array(e.getValue(),"dependsOnPairIds"))if(!dependencies.add(d.asText())||!pairs.containsKey(d.asText()))throw invalid("REPAIR_DEPENDENCY");
        if(done.containsAll(dependencies)){selected=e.getKey();break;}
      }
      if(selected==null)throw invalid("REPAIR_DEPENDENCY_CYCLE");ObjectNode pair=pending.remove(selected),job=object(jobs,selected);
      requireFields(pair,Set.of("pairId","dependsOnPairIds","format","correction","review","history"));
      requireFields(job,Set.of("correctionRequestSha256","reviewRequestSha256","allowedIssueRefs","sourceBasis"));
      ObjectNode correction=object(pair,"correction"),reviewRow=object(pair,"review"),q=authenticateRepairJob(correction),rq=authenticateRepairJob(reviewRow),proposal=transport(correction,"response"),review=transport(reviewRow,"response"),material=object(q,"input"),reviewInput=object(rq,"input");
      if(!text(job,"correctionRequestSha256").equals(text(correction,"requestSha256"))||!text(job,"reviewRequestSha256").equals(text(reviewRow,"requestSha256"))||text(q,"taskId").equals(text(rq,"taskId"))||!text(job,"sourceBasis").equals(sources.snapshotId())||!text(material,"sourceBasis").equals(sources.snapshotId())||!reviewInput.path("sourceBasis").equals(material.path("sourceBasis"))||!text(reviewInput,"proposalSha256").equals(text(correction,"responseSha256"))||!object(reviewInput,"actualProposal").equals(proposal))throw invalid("REPAIR_REVIEW_JOB_BINDING");
      Map<String,ObjectNode> issues=index(array(material,"issues"),"issueRef");Set<String> allowed=new LinkedHashSet<>();for(JsonNode id:array(job,"allowedIssueRefs"))if(!allowed.add(id.asText()))throw invalid("REPAIR_ISSUE_DUPLICATE");
      if(!allowed.equals(issues.keySet())||!array(material,"issues").equals(array(reviewInput,"issues")))throw invalid("REPAIR_ISSUE_SCOPE");
      for(JsonNode o:array(material,"objects")){String id=text(o,"objectRef");if(!object(input,"objectPreimages").has(id)||!objects.containsKey(id))throw invalid("REPAIR_MEMBER_SCOPE");if(o.has("definition"))verifySavedDefinition(id,object(o,"definition"),objects);}
      for(ObjectNode issue:issues.values()){
        String pointer=text(issue,"pointer"),id=text(issue,"issueRef");JsonNode originalValue=issue.path("originalValue");boolean found=false;
        if(!historicalRepairValueHash(originalValue).equals(text(issue,"valueSha256")))throw invalid("REPAIR_ISSUE_VALUE");
        for(var origin:origins.entrySet())if(id.equals("issue:"+hash(N.arrayNode().add(origin.getKey()).add(pointer)))&&originalValue.equals(origin.getValue().at(pointer)))found=true;
        if(!found||priorIssues.containsKey(id)&&!priorIssues.get(id).equals(originalValue))throw invalid("REPAIR_ISSUE_ORIGIN");priorIssues.put(id,originalValue.deepCopy());
      }
      String format=text(pair,"format");
      if(format.equals("SAVED_SCOPED_REPAIR_PAIR_V1")){
        authenticatePlainSourceMenu(material,bodies);authenticatePlainSourceMenu(reviewInput,bodies);
        foldScopedRepair(layer,correction,reviewRow,material,proposal,review,reviewInput,issues,bodies);
      }else if(format.equals("SAVED_ATOMIC_REPAIR_PAIR_V1")){
        authenticateNumberedSourceMenu(material,bodies,units);authenticateNumberedSourceMenu(reviewInput,bodies,units);
        foldAtomicRepair(layer,correction,reviewRow,material,proposal,review,reviewInput,issues,bodies,units);
      }else throw invalid("REPAIR_PAIR_FORMAT");
      ObjectNode receipt=authenticateRepairHistory(object(pair,"history"),correction,reviewRow,material,layer);
      receipt.put("pairId",selected);receipt.put("reviewAuthor","model-review:"+text(reviewRow,"requestSha256"));array(layer,"modelReviewReceipts").add(receipt);done.add(selected);
    }
    return after;
  }
  private static ObjectNode authenticateRepairJob(ObjectNode row){
    requireFields(row,Set.of("requestSha256","requestUtf8Base64","responseSha256","responseUtf8Base64","rawCaptureSha256","rawCaptureUtf8Base64","startedSha256","startedUtf8Base64","terminalSha256","terminalUtf8Base64"));
    ObjectNode request=transport(row,"request"),response=transport(row,"response"),started=transport(row,"started"),terminal=transport(row,"terminal");verifyRaw(row,response);
    if(!"ontology-thin-model-call-started-v1".equals(text(started,"schemaVersion"))||!text(row,"requestSha256").equals(text(started,"actualRequestSha256"))||!hash(object(request,"schema")).equals(text(started,"schemaSha256"))||!text(request,"taskId").equals(text(started,"taskId"))||!text(request,"taskId").equals(text(terminal,"taskId"))||!text(request,"taskKind").equals(text(terminal,"taskKind"))||!"SUCCEEDED".equals(text(terminal,"state"))||!terminal.path("requestStarted").asBoolean()||!terminal.path("requestEnded").asBoolean()||!text(request,"model").equals(text(object(terminal,"runtime"),"model"))||!text(request,"reasoningEffort").equals(text(object(terminal,"runtime"),"reasoningEffort")))throw invalid("REPAIR_TERMINAL_BINDING");
    if(!com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(object(request,"schema")).validate(response).isEmpty())throw invalid("REPAIR_ACTUAL_SCHEMA");
    return request;
  }
  private static void authenticatePlainSourceMenu(ObjectNode material,Map<String,String> bodies){
    Map<String,ObjectNode> sent=index(array(material,"sourceUnits"),"ref");if(!sent.keySet().equals(bodies.keySet()))throw invalid("REPAIR_SOURCE_NAMESPACE");
    for(var e:sent.entrySet())if(!bodies.get(e.getKey()).equals(text(e.getValue(),"text")))throw invalid("REPAIR_SOURCE_TEXT");
  }
  private static void authenticateNumberedSourceMenu(ObjectNode material,Map<String,String> bodies,Map<String,ObjectNode> units){
    Map<String,ObjectNode> sent=index(array(material,"sourceUnits"),"sourceRef");if(!sent.keySet().equals(bodies.keySet()))throw invalid("REPAIR_SOURCE_NAMESPACE");
    for(var e:sent.entrySet()){
      String[] lines=bodies.get(e.getKey()).split("\n",-1);StringBuilder numbered=new StringBuilder();for(int n=0;n<lines.length;n++){if(n>0)numbered.append('\n');numbered.append(n+1).append('|').append(lines[n]);}
      if(!numbered.toString().equals(text(e.getValue(),"numberedText"))||e.getValue().path("lineCount").asInt(-1)!=lines.length)throw invalid("REPAIR_NUMBERED_SOURCE_TEXT");
    }
    if(!index(array(material,"codeUnits"),"unitRef").equals(units))throw invalid("REPAIR_CODE_UNIT_MAPPING");
  }
  // These two saved wire versions hashed a text leaf as UTF-8; object/array values as canonical JSON.
  private static String historicalRepairValueHash(JsonNode value){return value.isTextual()?hash(value.asText().getBytes(StandardCharsets.UTF_8)):hash(value);}
  private static Set<String> fieldSet(ObjectNode o){Set<String>s=new LinkedHashSet<>();o.fieldNames().forEachRemaining(s::add);return s;}
  private static String escapePointer(String s){return s.replace("~","~0").replace("/","~1");}
  private static ObjectNode repairPosition(ObjectNode row,String pointer,JsonNode raw,JsonNode hydrated){
    ObjectNode p=N.objectNode().put("taskRef",text(transport(row,"request"),"taskId")).put("requestSha256",text(row,"requestSha256"))
        .put("responseSha256",text(row,"responseSha256")).put("pointer",pointer).put("originValueSha256",hash(raw)).put("valueSha256",hash(hydrated));return p;
  }
  private static ObjectNode repairRecord(ObjectNode row,ObjectNode review,String pointer,String target,String kind,String from,String to,String scope,JsonNode value,JsonNode raw,String operation){
    ObjectNode r=N.objectNode().put("itemRef","reviewed:"+hash(N.arrayNode().add(text(row,"responseSha256")).add(target)))
        .put("kind",kind).put("fromRef",from).put("toRef",to).put("scopeRef",scope).put("sourceCheck","VERIFIED")
        .put("operationCheck",operation).put("semanticReview","ACCEPTED").put("disposition","ADOPTED")
        .put("origin","AUTHENTICATED_SAVED_MODEL_REVIEW").put("reviewAuthor","model-review:"+text(review,"requestSha256"))
        .put("reviewSha256",text(review,"responseSha256")).put("targetRef",target);
    r.set("originalClaim",value.deepCopy());r.putArray("sourcePositions").add(repairPosition(row,pointer,raw,value));return r;
  }
  private static boolean validQuotes(JsonNode evidence,Map<String,String>bodies){
    if(!evidence.isArray()||evidence.isEmpty())return false;for(JsonNode e:evidence)if(!"VERIFIED".equals(checkContinuousCitation(bodies.get(e.path("sourceRef").asText()),e.path("quote").asText()).path("sourceCheck").asText()))return false;return true;
  }
  private static Map<String,ObjectNode> repairRecords(ObjectNode layer){
    Map<String,ObjectNode> records=new LinkedHashMap<>();for(String b:List.of("adoptedItems","facets"))for(JsonNode r:array(layer,b))if("ADOPTED".equals(r.path("disposition").asText()))if(records.putIfAbsent(text(r,"itemRef"),asObject(r))!=null)throw invalid("REPAIR_RECORD_ALIAS_CONFLICT");return records;
  }
  private static ObjectNode facetHandle(String relation,String kind,JsonNode key){ObjectNode h=N.objectNode().put("relationLocalKey",relation).put("facetKind",kind);h.set("facetLocalKey",key);return h;}
  private record SavedTarget(String id,String pointer,String kind,String relation,ObjectNode value,JsonNode raw,String operation,List<String> errors){}
  private static void foldScopedRepair(ObjectNode layer,ObjectNode row,ObjectNode reviewRow,ObjectNode material,ObjectNode proposal,ObjectNode review,ObjectNode reviewInput,Map<String,ObjectNode> issues,Map<String,String>bodies){
    if(!"ontology-scoped-relation-response-v2".equals(text(proposal,"schemaVersion"))||!"ontology-scoped-relation-check-response-v1".equals(text(review,"schemaVersion")))throw invalid("REPAIR_SCOPED_WIRE");
    Map<String,ObjectNode> records=repairRecords(layer);
    for(JsonNode prior:array(material,"existingRelations")){ObjectNode existing=records.get(text(prior,"itemRef"));if(existing==null)throw invalid("REPAIR_EXISTING_RELATION");for(String f:List.of("kind","fromRef","toRef","originalClaim"))if(!prior.path(f).equals(existing.path(f)))throw invalid("REPAIR_EXISTING_PREIMAGE");}
    Map<String,ObjectNode> roots=index(array(proposal,"relationClaims"),"localKey");Map<String,SavedTarget> targets=new LinkedHashMap<>();Map<String,String> handles=new HashMap<>();
    int i=0;for(JsonNode n:array(proposal,"relationClaims")){
      ObjectNode relation=asObject(n),root=N.objectNode();for(String f:List.of("localKey","kind","fromRef","toRef","meaning","scope","existingRelationRef","evidence"))root.set(f,relation.path(f).deepCopy());
      addSavedTarget(targets,handles,row,relation,"RELATION",N.nullNode(),"/relationClaims/"+i,root,relation,bodies);
      for(String kind:List.of("CONDITION","ACTION","RESULT","CONSTRAINT","LIMITATION")){
        String field=facetBucket(kind);Set<String>keys=new HashSet<>();int j=0;for(JsonNode v:array(relation,field)){
          String key=text(v,"localKey");if(!keys.add(key))throw invalid("REPAIR_DUPLICATE_LOCAL_KEY");
          addSavedTarget(targets,handles,row,relation,kind,N.textNode(key),"/relationClaims/"+i+"/"+field+"/"+j,asObject(v),v,bodies);j++;
        }
      }i++;
    }
    Map<String,ObjectNode> reviewedMenu=index(array(reviewInput,"targetMenu"),"targetRef");
    if(!reviewedMenu.keySet().equals(targets.keySet()))throw invalid("REVIEW_TARGET_MENU");
    for(SavedTarget t:targets.values()){
      ObjectNode seen=reviewedMenu.get(t.id());if(!seen.path("value").equals(t.value())||!t.pointer().equals(seen.path("pointer").asText())
          ||!hash(t.raw()).equals(seen.path("originValueSha256").asText())||!hash(t.value()).equals(seen.path("valueSha256").asText()))throw invalid("REVIEW_TARGET_MENU");
    }
    if(!fieldSet(object(review,"targetReviews")).equals(targets.keySet())||!fieldSet(object(review,"issueReviews")).equals(issues.keySet())||!fieldSet(object(proposal,"issueResolutions")).equals(issues.keySet()))throw invalid("REPAIR_REVIEW_KEYS");
    Map<String,List<String>> issueTargets=new LinkedHashMap<>();Map<String,List<String>> issueErrors=new LinkedHashMap<>();Set<String> owned=new HashSet<>();
    for(var e:issues.entrySet()){
      List<String> ids=new ArrayList<>(),errors=new ArrayList<>();for(JsonNode h:array(object(object(proposal,"issueResolutions"),e.getKey()),"targets")){
        String id=handles.get(hash(h));if(id==null)errors.add("UNRESOLVED_TYPED_TARGET");else{ids.add(id);owned.add(id);}
      }issueTargets.put(e.getKey(),ids);issueErrors.put(e.getKey(),errors);
    }
    Map<String,String> accepted=new LinkedHashMap<>(),rootRefs=new HashMap<>();
    for(SavedTarget t:targets.values()){
      ObjectNode verdict=object(object(review,"targetReviews"),t.id());List<String> errors=new ArrayList<>(t.errors());
      if(!owned.contains(t.id()))errors.add("OUTSIDE_FIXED_ISSUES");if(!"ACCEPT".equals(text(verdict,"decision")))errors.add("INDEPENDENT_REVIEW_"+text(verdict,"decision"));if(!validQuotes(verdict.path("evidence"),bodies))errors.add("REVIEW_SOURCE_INVALID");
      ObjectNode root=roots.get(t.relation());String owner=null;
      if(!t.kind().equals("RELATION")){owner=rootRefs.get(t.relation());if(owner==null&&root.path("existingRelationRef").isTextual())owner=root.path("existingRelationRef").asText();if(!records.containsKey(owner))errors.add("PARENT_RELATION_NOT_ADOPTED");}
      if(!errors.isEmpty()){ObjectNode bad=N.objectNode().put("targetRef",t.id()).put("pointer",t.pointer()).put("disposition","ISOLATED");bad.set("originalClaim",t.value());bad.set("reasons",repairStrings(errors));bad.putArray("sourcePositions").add(repairPosition(row,t.pointer(),t.raw(),t.value()));array(layer,"replacementReceipts").add(bad);continue;}
      ObjectNode record=repairRecord(row,reviewRow,t.pointer(),t.id(),t.kind().equals("RELATION")?text(t.value(),"kind"):"RELATION_FACET",text(root,"fromRef"),text(root,"toRef"),text(root,"scope"),t.value(),t.raw(),t.operation());
      if(t.kind().equals("RELATION")){
        if(root.path("existingRelationRef").isTextual()){
          owner=text(root,"existingRelationRef");ObjectNode existing=records.get(owner);
          if(existing==null||!existing.path("fromRef").equals(root.path("fromRef"))||!existing.path("toRef").equals(root.path("toRef"))||!existing.path("kind").equals(root.path("kind")))throw invalid("REPAIR_EXPLANATION_ENDPOINT");
          record.put("itemRef","explanation:"+hash(N.arrayNode().add(text(row,"responseSha256")).add(t.id()))).put("ownerRelationRef",owner);
          array(layer,"explanationSupplements").add(record);rootRefs.put(t.relation(),owner);accepted.put(t.id(),owner);
        }else{appendExactUnique(array(layer,"adoptedItems"),N.arrayNode().add(record),"itemRef");records.put(text(record,"itemRef"),record);rootRefs.put(t.relation(),text(record,"itemRef"));accepted.put(t.id(),text(record,"itemRef"));}
      }else{record.put("ownerRelationRef",owner).put("facet",facetBucket(t.kind()));appendExactUnique(array(layer,"facets"),N.arrayNode().add(record),"itemRef");records.put(text(record,"itemRef"),record);accepted.put(t.id(),text(record,"itemRef"));}
    }
    for(var e:issues.entrySet()){
      String id=e.getKey();ObjectNode issue=e.getValue(),answer=object(object(proposal,"issueResolutions"),id),verdict=object(object(review,"issueReviews"),id);List<String> errors=new ArrayList<>(issueErrors.get(id));List<String> refs=issueTargets.get(id);
      Set<String> reviewed=new HashSet<>();for(JsonNode ref:array(verdict,"targetRefs"))reviewed.add(ref.asText());if(!reviewed.equals(new HashSet<>(refs)))errors.add("ISSUE_REVIEW_TARGETS");for(String target:refs)if(!accepted.containsKey(target))errors.add("TARGET_NOT_ADOPTED");
      if(!"ACCEPT".equals(text(verdict,"decision"))||"INSUFFICIENT".equals(text(answer,"decision"))||!validQuotes(verdict.path("evidence"),bodies)||refs.isEmpty())errors.add("ISSUE_NOT_ACCEPTED");
      ObjectNode disposition=issueDisposition(issue,errors.isEmpty(),refs.stream().filter(accepted::containsKey).map(accepted::get).toList());disposition.set("originalAnswer",answer.deepCopy());disposition.set("originalReview",verdict.deepCopy());disposition.set("problems",repairStrings(errors));putDisposition(layer,disposition);
      if(errors.isEmpty()&&"OBJECT_BOUNDARY".equals(text(issue,"issueType"))){
        if("UNRESOLVED".equals(text(answer,"boundaryDecision")))throw invalid("REPAIR_BOUNDARY_UNRESOLVED");String subject=boundarySubject(issue,material);
        ObjectNode boundary=N.objectNode().put("itemRef","boundary:"+hash(N.arrayNode().add(text(row,"responseSha256")).add("/issueResolutions/"+escapePointer(id))))
            .put("kind","OBJECT_BOUNDARY").put("objectRef",subject).put("boundaryDecision",text(answer,"boundaryDecision")).put("scope",text(answer,"scope")).put("text",text(answer,"reason"))
            .put("reviewAuthor","model-review:"+text(reviewRow,"requestSha256")).put("reviewSha256",text(reviewRow,"responseSha256")).put("semanticReview","ACCEPTED").put("disposition","ADOPTED").put("sourceCheck","VERIFIED").put("operationCheck","NOT_APPLICABLE");
        boundary.set("originalClaim",answer.deepCopy());boundary.set("reviewEvidence",verdict.path("evidence").deepCopy());boundary.putArray("sourcePositions").add(repairPosition(row,"/issueResolutions/"+escapePointer(id),answer,answer));array(layer,"boundaryDecisions").add(boundary);
      }
      if(errors.isEmpty())retireExactIssue(layer,issue);
    }
  }
  private static void addSavedTarget(Map<String,SavedTarget> targets,Map<String,String> handles,ObjectNode row,ObjectNode root,String kind,JsonNode key,String pointer,ObjectNode value,JsonNode raw,Map<String,String>bodies){
    String id="target:"+hash(N.arrayNode().add(text(row,"responseSha256")).add(pointer).add(kind)),op="NOT_APPLICABLE";List<String> errors=new ArrayList<>();
    if(!validQuotes(value.path("evidence"),bodies))errors.add("CITATION_NOT_UNIQUE_CONTINUOUS");
    if(!Set.of("RELATION","LIMITATION").contains(kind)){
      String ref=value.path("operationRef").asText(null);op=ref!=null&&bodies.containsKey(ref)?"VERIFIED":"MISSING";if(op.equals("MISSING"))errors.add("OPERATION_NOT_BOUND");
      else for(JsonNode e:value.path("evidence"))if(!ref.equals(e.path("sourceRef").asText()))op="CROSS_OPERATION_REQUIRES_REVIEW";
    }
    String relation=text(root,"localKey");if(handles.putIfAbsent(hash(facetHandle(relation,kind,key)),id)!=null||targets.putIfAbsent(id,new SavedTarget(id,pointer,kind,relation,value,raw,op,errors))!=null)throw invalid("REPAIR_TARGET_DUPLICATE");
  }
  private static ArrayNode repairStrings(List<String> values){ArrayNode a=N.arrayNode();values.forEach(a::add);return a;}
  private static String facetBucket(String kind){return switch(kind){case "CONDITION"->"conditions";case "ACTION"->"actions";case "RESULT"->"results";case "CONSTRAINT"->"constraints";case "LIMITATION"->"limitations";default->throw invalid("REPAIR_FACET_KIND");};}
  private static String boundarySubject(ObjectNode issue,ObjectNode material){String found=null;for(JsonNode o:array(material,"objects")){String id=text(o,"objectRef");if(text(issue,"pointer").startsWith("/byObject/"+escapePointer(id)+"/")){if(found!=null)throw invalid("REPAIR_BOUNDARY_SUBJECT");found=id;}}if(found==null)throw invalid("REPAIR_BOUNDARY_SUBJECT");return found;}
  private static ObjectNode issueDisposition(ObjectNode issue,boolean complete,List<String> refs){ObjectNode d=N.objectNode().put("issueRef",text(issue,"issueRef")).put("originalPointer",text(issue,"pointer")).put("originalValueSha256",text(issue,"valueSha256")).put("state",complete?"RESOLVED_AND_ADOPTED":"PARTIAL_OR_UNRESOLVED");d.set("originalValue",issue.path("originalValue").deepCopy());d.set("recordRefs",repairStrings(refs));return d;}
  private static void putDisposition(ObjectNode layer,ObjectNode d){ArrayNode a=array(layer,"repairDispositions");for(int i=0;i<a.size();i++)if(a.get(i).path("issueRef").equals(d.path("issueRef"))){a.set(i,d);return;}a.add(d);}
  private static void retireExactIssue(ObjectNode layer,ObjectNode issue){
    for(String bucket:List.of("candidateItems","isolatedItems","facets")){ArrayNode items=array(layer,bucket);for(int n=items.size()-1;n>=0;n--){JsonNode item=items.get(n);if("ADOPTED".equals(item.path("disposition").asText()))continue;for(JsonNode p:item.path("sourcePositions"))if(text(issue,"issueRef").equals("issue:"+hash(N.arrayNode().add(p.path("responseSha256").asText()).add(p.path("pointer").asText())))){
      ObjectNode receipt=N.objectNode().put("issueRef",text(issue,"issueRef")).put("bucket",bucket).put("state","REPLACED_EXACT_CANDIDATE");receipt.put("oldItemRef",text(item,"itemRef")).put("oldPayloadSha256",hash(item));receipt.set("sourcePositions",item.path("sourcePositions").deepCopy());array(layer,"replacementReceipts").add(receipt);items.remove(n);break;
    }}}
  }
  private static ObjectNode acceptedMenuRecord(ObjectNode row){ObjectNode m=N.objectNode();for(String f:List.of("itemRef","kind","fromRef","toRef"))m.set(f,row.path(f).deepCopy());m.set("facet",row.has("facet")?row.path("facet").deepCopy():N.nullNode());m.set("ownerRelationRef",row.has("ownerRelationRef")?row.path("ownerRelationRef").deepCopy():N.nullNode());m.set("scope",row.path("scopeRef").deepCopy());m.set("claim",row.path("originalClaim").deepCopy());m.set("sourcePositions",row.path("sourcePositions").deepCopy());return m;}
  private static ArrayNode resolveAtomicEvidence(JsonNode requested,Map<String,ObjectNode> units,Map<String,String>bodies){
    ArrayNode resolved=N.arrayNode();if(!requested.isArray())throw invalid("REPAIR_EVIDENCE_ARRAY");
    for(JsonNode e:requested){String ref=text(e,"unitRef");ObjectNode unit=units.get(ref);if(unit==null||!e.path("startLine").isIntegralNumber()||!e.path("endLine").isIntegralNumber()||!e.path("startLine").canConvertToInt()||!e.path("endLine").canConvertToInt())throw invalid("REPAIR_EVIDENCE_UNIT");
      int start=e.path("startLine").asInt(),end=e.path("endLine").asInt();if(start<unit.path("startLine").asInt()||end>unit.path("endLine").asInt()||end<start)throw invalid("REPAIR_EVIDENCE_RANGE");
      String source=text(unit,"sourceRef");String[] lines=bodies.get(source).split("\n",-1);String quote=String.join("\n",Arrays.copyOfRange(lines,start-1,end));if(quote.isBlank())throw invalid("REPAIR_EVIDENCE_EMPTY");
      ObjectNode r=asObject(e).deepCopy().put("sourceRef",source).put("quote",quote);r.set("statementId",unit.path("statementId").deepCopy());resolved.add(r);
    }return resolved;
  }
  private static void foldAtomicRepair(ObjectNode layer,ObjectNode row,ObjectNode reviewRow,ObjectNode material,ObjectNode proposal,ObjectNode review,ObjectNode reviewInput,Map<String,ObjectNode> issues,Map<String,String>bodies,Map<String,ObjectNode> units){
    if(!"scoped-atomic-correction-response-v1".equals(text(proposal,"schemaVersion"))||!"scoped-atomic-review-response-v1".equals(text(review,"schemaVersion"))||!fieldSet(object(proposal,"issueAnswers")).equals(issues.keySet())||!fieldSet(object(review,"unansweredRequirements")).equals(issues.keySet()))throw invalid("REPAIR_ATOMIC_WIRE");
    Map<String,ObjectNode> records=repairRecords(layer),acceptedMenu=index(array(material,"acceptedRecords"),"itemRef");
    if(!records.keySet().equals(acceptedMenu.keySet()))throw invalid("REPAIR_ACCEPTED_MENU_SET");
    for(var e:acceptedMenu.entrySet())if(!acceptedMenuRecord(records.get(e.getKey())).equals(e.getValue()))throw invalid("REPAIR_ACCEPTED_MENU_PREIMAGE");
    Map<String,ObjectNode> reviewedAtoms=index(array(reviewInput,"atoms"),"atomRef");
    Map<String,String> reviewAtoms=new LinkedHashMap<>();
    for(var entry:issues.entrySet()){
      String issueId=entry.getKey();ObjectNode issue=entry.getValue(),answer=object(object(proposal,"issueAnswers"),issueId);List<String> adopted=new ArrayList<>();List<String> rejected=new ArrayList<>();boolean boundaryAccepted=false;int n=0;
      for(JsonNode value:array(answer,"items")){
        ObjectNode item=asObject(value);String pointer="/issueAnswers/"+escapePointer(issueId)+"/items/"+n++,atom="atom:"+hash(N.arrayNode().add(text(row,"responseSha256")).add(pointer));reviewAtoms.put(atom,pointer);
        ObjectNode seen=reviewedAtoms.get(atom);if(seen==null||!item.equals(seen.path("value"))||!pointer.equals(seen.path("pointer").asText())||!issueId.equals(seen.path("issueRef").asText())||!hash(item).equals(seen.path("valueSha256").asText()))throw invalid("REVIEW_TARGET_MENU");
        ObjectNode verdict=object(object(review,"atomicReviews"),atom);List<String> errors=new ArrayList<>();ArrayNode evidence=N.arrayNode(),reviewEvidence=N.arrayNode();
        if(!"ACCEPT".equals(text(verdict,"decision")))errors.add("INDEPENDENT_REVIEW_"+text(verdict,"decision"));
        try{reviewEvidence=resolveAtomicEvidence(verdict.path("evidence"),units,bodies);if(reviewEvidence.isEmpty())errors.add("REVIEW_EVIDENCE_EMPTY");}catch(IllegalArgumentException bad){errors.add("REVIEW_EVIDENCE_INVALID");}
        String recordRef=null;
        if("REUSE_EXISTING".equals(text(item,"mode"))){recordRef=text(item,"existingItemRef");if(!acceptedMenu.containsKey(recordRef))errors.add("UNKNOWN_ACCEPTED_RECORD");}
        else if("NEW_STATEMENT".equals(text(item,"mode"))){
          try{evidence=resolveAtomicEvidence(item.path("evidence"),units,bodies);if(evidence.isEmpty())errors.add("EVIDENCE_EMPTY");}catch(IllegalArgumentException bad){errors.add("INVALID_SOURCE_RANGE");}
          String kind=text(item,"kind"),subject=text(item,"subjectRef"),owner=item.path("ownerRelationRef").asText(null);
          Set<String> members=new HashSet<>();for(JsonNode o:array(material,"objects"))members.add(text(o,"objectRef"));if(!members.contains(subject))errors.add("UNKNOWN_OBJECT");for(JsonNode o:array(item,"relatedObjectRefs"))if(!members.contains(o.asText()))errors.add("UNKNOWN_RELATED_OBJECT");
          if("BOUNDARY".equals(kind)){if(!"OBJECT_BOUNDARY".equals(text(issue,"issueType"))||"UNRESOLVED".equals(text(item,"boundaryDecision"))||!item.path("ownerRelationRef").isNull())errors.add("BOUNDARY_SCOPE_INVALID");}
          else {ObjectNode relation=records.get(owner);if(relation==null||!"ASSOCIATION".equals(relation.path("kind").asText()))errors.add("OWNER_RELATION_NOT_ACCEPTED");else if(!subject.equals(relation.path("fromRef").asText())&&!subject.equals(relation.path("toRef").asText()))errors.add("SUBJECT_OUTSIDE_OWNER");if(!item.path("boundaryDecision").isNull()||!units.containsKey(item.path("operationUnitRef").asText()))errors.add("MISSING_OR_INVALID_OPERATION");}
          if(errors.isEmpty()){
            recordRef=(kind.equals("BOUNDARY")?"boundary:":"atomic-reviewed:")+hash(N.arrayNode().add(text(row,"responseSha256")).add(hash(item)));
            ObjectNode hydrated=item.deepCopy();ArrayNode quotes=hydrated.putArray("evidence");for(JsonNode e:evidence){ObjectNode q=asObject(e).deepCopy();q.remove("statementId");quotes.add(q);}
            ObjectNode record=N.objectNode().put("itemRef",recordRef).put("kind",kind.equals("BOUNDARY")?"OBJECT_BOUNDARY":"RELATION_FACET")
                .put("sourceCheck","VERIFIED").put("operationCheck",kind.equals("BOUNDARY")?"NOT_APPLICABLE":"VERIFIED").put("semanticReview","ACCEPTED").put("disposition","ADOPTED")
                .put("origin","AUTHENTICATED_SAVED_MODEL_REVIEW").put("reviewAuthor","model-review:"+text(reviewRow,"requestSha256")).put("reviewSha256",text(reviewRow,"responseSha256"));
            record.set("originalClaim",hydrated);record.putArray("sourcePositions").add(repairPosition(row,pointer,item,hydrated));record.putArray("atomicReviewRefs").add(atom);
            if(kind.equals("BOUNDARY")){record.put("objectRef",subject).put("boundaryDecision",text(item,"boundaryDecision")).put("scope",text(item,"scope")).put("text",text(item,"text"));array(layer,"boundaryDecisions").add(record);boundaryAccepted=true;}
            else{ObjectNode relation=records.get(owner);record.put("ownerRelationRef",owner).put("fromRef",text(relation,"fromRef")).put("toRef",text(relation,"toRef")).put("scopeRef",text(item,"scope")).put("facet",facetBucket(kind));appendExactUnique(array(layer,"facets"),N.arrayNode().add(record),"itemRef");records.put(recordRef,record);}
          }
        }else throw invalid("REPAIR_ATOMIC_MODE");
        if(errors.isEmpty())adopted.add(recordRef);else{rejected.add(atom);ObjectNode bad=N.objectNode().put("atomRef",atom).put("issueRef",issueId).put("disposition","ISOLATED");bad.set("originalClaim",item.deepCopy());bad.set("review",verdict.deepCopy());bad.set("reasons",repairStrings(errors));bad.set("resolvedEvidence",evidence);bad.putArray("sourcePositions").add(repairPosition(row,pointer,item,item));array(layer,"atomicIsolations").add(bad);}
      }
      ArrayNode missing=array(object(review,"unansweredRequirements"),issueId);String original=issue.path("originalValue").toString()+"\n"+text(issue,"question");for(JsonNode m:missing)if(text(m,"originalFragment").isBlank()||!original.contains(text(m,"originalFragment")))throw invalid("REPAIR_COVERAGE_FRAGMENT");
      boolean complete="ADD_OR_REUSE".equals(text(answer,"outcome"))&&!adopted.isEmpty()&&missing.isEmpty()&&(!"OBJECT_BOUNDARY".equals(text(issue,"issueType"))||boundaryAccepted);
      ObjectNode disposition=issueDisposition(issue,complete,new ArrayList<>(new LinkedHashSet<>(adopted)));disposition.set("unansweredRequirements",missing.deepCopy());disposition.set("rejectedAtomRefs",repairStrings(rejected));disposition.put("extraRejectedStatements",rejected.size());putDisposition(layer,disposition);if(complete)retireExactIssue(layer,issue);
    }
    if(!fieldSet(object(review,"atomicReviews")).equals(reviewAtoms.keySet())||!reviewedAtoms.keySet().equals(reviewAtoms.keySet()))throw invalid("REPAIR_ATOMIC_REVIEW_KEYS");
  }
  private static ObjectNode authenticateRepairHistory(ObjectNode history,ObjectNode correction,ObjectNode review,ObjectNode material,ObjectNode layer){
    requireFields(history,Set.of("grant","priorDocuments","correctionReservation","correctionFinish","correctionObserved","reviewReservation","reviewFinish","reviewObserved"));
    ObjectNode grant=transport(object(history,"grant"),"original");String stable=text(grant,"stableIdentity");
    if(!Set.of("scoped-semantic-explicit-two-call-grant-v1","atomic-seven-explicit-two-call-grant-v1").contains(text(grant,"schemaVersion")))throw invalid("REPAIR_HISTORY_VERSION");
    int inheritedNative=-1,inheritedSupplements=0;String inheritedCohort=null;
    for(JsonNode previous:array(layer,"historyReceipts"))if(stable.equals(previous.path("stableIdentity").asText())){
      inheritedNative=previous.path("originalStarts").asInt(-1);inheritedSupplements+=previous.path("supplementalStarts").asInt(0);inheritedCohort=text(previous,"cohortId");
    }
    for(JsonNode previous:array(layer,"modelReviewReceipts")){
      if(!stable.equals(previous.path("stableIdentity").asText()))throw invalid("REPAIR_HISTORY_TARGET_CHANGED");inheritedSupplements+=previous.path("historicalStarts").asInt(0);
    }
    if(inheritedNative!=grant.path("originalNativeStarts").asInt(-1)||inheritedSupplements!=grant.path("priorSupplementalStarts").asInt(-1))throw invalid("REPAIR_HISTORY_PREFIX");
    if(grant.path("maxAdditionalStarts").asInt(-1)!=2||!text(grant,"issuePlanSha256").equals(hash(array(material,"issues"))))throw invalid("REPAIR_HISTORY_GRANT_SCOPE");
    ObjectNode documents=object(history,"priorDocuments");documents.fields().forEachRemaining(e->{if(!e.getValue().isTextual()||!hash(Base64.getDecoder().decode(e.getValue().asText())).equals(e.getKey()))throw invalid("REPAIR_HISTORY_DOCUMENT");boolean found=false;for(JsonNode h:object(grant,"priorHistory"))if(e.getKey().equals(h.asText()))found=true;if(!found)throw invalid("REPAIR_HISTORY_DOCUMENT_BINDING");});
    int nativeStarts=-1;for(JsonNode encoded:documents){JsonNode prior=JSON.parseStrictJson(ImmutableBytes.copyOf(Base64.getDecoder().decode(encoded.asText())));if(prior.has("starts")&&prior.has("stableIdentity")){if(!stable.equals(text(prior,"stableIdentity")))throw invalid("REPAIR_HISTORY_IDENTITY");nativeStarts=prior.path("starts").size();}}
    if(nativeStarts<0||nativeStarts!=grant.path("originalNativeStarts").asInt(-1))throw invalid("REPAIR_NATIVE_HISTORY");
    long last=-1;String cohort=null;
    for(String stage:List.of("correction","review")){
      ObjectNode reserved=transport(object(history,stage+"Reservation"),"original"),finished=transport(object(history,stage+"Finish"),"original"),observed=transport(object(history,stage+"Observed"),"original"),row=stage.equals("correction")?correction:review;
      String requestKey=text(reserved,"requestKey");ObjectNode before=object(reserved,"sharedBefore"),after=object(finished,"after");
      if(!stable.equals(text(reserved,"stableIdentity"))||!stable.equals(text(finished,"stableIdentity"))||!stable.equals(text(observed,"stableIdentity"))||!text(row,"requestSha256").equals(text(reserved,"requestSha256"))||!requestKey.equals(text(finished,"requestKey"))||!requestKey.equals(text(observed,"requestKey"))||!stage.equals(text(reserved,"stage"))||reserved.path("newSupplementLimit").asInt(-1)!=2||after.path("reservedStarts").asLong(-1)!=before.path("reservedStarts").asLong(-1)+1)throw invalid("REPAIR_HISTORY_START_BINDING");
      String current=text(before,"cohortId");if(!current.equals(inheritedCohort))throw invalid("REPAIR_HISTORY_INHERITED_COHORT");if(cohort!=null&&!cohort.equals(current)||!current.equals(text(after,"cohortId"))||!current.equals(text(finished,"cohortId"))||last>=0&&before.path("reservedStarts").asLong(-1)!=last)throw invalid("REPAIR_HISTORY_COHORT");cohort=current;last=after.path("reservedStarts").asLong();
    }
    ObjectNode receipt=N.objectNode().put("newModelStarts",0).put("historicalStarts",2).put("originalNativeStarts",nativeStarts).put("priorSupplementalStarts",grant.path("priorSupplementalStarts").asInt()).put("stableIdentity",stable).put("cohortId",cohort).put("finalReservedStarts",last).put("dispatchAuthority",false).put("grantSha256",text(object(history,"grant"),"originalSha256"));
    receipt.set("correction",repairJobReceipt(correction));receipt.set("review",repairJobReceipt(review));return receipt;
  }
  private static ObjectNode repairJobReceipt(ObjectNode row){ObjectNode r=N.objectNode();for(String f:List.of("requestSha256","responseSha256","rawCaptureSha256","startedSha256","terminalSha256"))r.put(f,text(row,f));return r;}

  /** Unforgeable verified token shared by publication and fresh-process reading. */
  public static final class VerifiedScopedRelations {
    private final ObjectNode scope, view, input;
    private final OntologyRunOutput original;
    private final ArtifactReference base;
    private final List<ArtifactReference> sources;
    private final ObjectNode reviewJobs;
    private final LiveExecution liveExecution;
    private final boolean semanticPublication;
    private VerifiedScopedRelations(ObjectNode catalog, ObjectNode view, ObjectNode input,
        OntologyRunOutput original, ArtifactReference base, List<ArtifactReference> sources) {
      this(catalog,view,input,original,base,sources,null,null);
    }
    private VerifiedScopedRelations(ObjectNode catalog,ObjectNode view,ObjectNode input,OntologyRunOutput original,
        ArtifactReference base,List<ArtifactReference> sources,ObjectNode reviewJobs){
      this(catalog,view,input,original,base,sources,reviewJobs,null);
    }
    private VerifiedScopedRelations(ObjectNode catalog,ObjectNode view,ObjectNode input,OntologyRunOutput original,
        ArtifactReference base,List<ArtifactReference> sources,ObjectNode reviewJobs,LiveExecution liveExecution){
      this(catalog, view, input, original, base, sources, reviewJobs, liveExecution, false);
    }
    private VerifiedScopedRelations(ObjectNode catalog,ObjectNode view,ObjectNode input,OntologyRunOutput original,
        ArtifactReference base,List<ArtifactReference> sources,ObjectNode reviewJobs,
        LiveExecution liveExecution, boolean semanticPublication) {
      this.semanticPublication = semanticPublication;
      this.scope=catalog.get("scope") instanceof ObjectNode value ? value.deepCopy() : null;
      this.view=view;this.input=input.deepCopy();this.original=original;this.base=base;this.sources=List.copyOf(sources);
      this.reviewJobs=reviewJobs==null?null:reviewJobs.deepCopy(); this.liveExecution=liveExecution;
    }
    private VerifiedScopedRelations(VerifiedScopedRelations source, boolean semanticPublication) {
      this.scope=source.scope;this.view=source.view;this.input=source.input.deepCopy();
      this.original=source.original;this.base=source.base;this.sources=source.sources;
      this.reviewJobs=source.reviewJobs==null?null:source.reviewJobs.deepCopy();
      this.liveExecution=source.liveExecution;this.semanticPublication=semanticPublication;
    }
    public boolean savedRepairs(){return SCOPED_REPAIR_INPUT_VERSION.equals(input.path("schemaVersion").asText());}
    public boolean reviewsCitationReplacements(){return SCOPED_LIVE_V3_INPUT_VERSION.equals(input.path("schemaVersion").asText());}
    public boolean liveFullReadings(){return reviewsCitationReplacements() || SCOPED_LIVE_FULL_INPUT_VERSION.equals(input.path("schemaVersion").asText());}
    public boolean liveReadings(){return SCOPED_LIVE_INPUT_VERSION.equals(input.path("schemaVersion").asText()) || liveFullReadings();}
    public boolean evidenceHistory(){return EVIDENCE_HISTORY_INPUT_VERSION.equals(input.path("schemaVersion").asText());}
    public boolean usesCitationLifecyclePublicationContract(){return reviewsCitationReplacements() || evidenceHistory();}

    /** Historical public Java name for the shared citation lifecycle publication shape. */
    public boolean v5Documents() { return usesCitationLifecyclePublicationContract(); }

    /** Historical public Java name for live review with citation replacement. */
    public boolean liveV3Readings() { return reviewsCitationReplacements(); }
    public VerifiedScopedRelations withSemanticCitationLifecyclePublication() {
      if (!usesCitationLifecyclePublicationContract())
        throw invalid("CITATION_LIFECYCLE_INPUT_REQUIRED");
      return new VerifiedScopedRelations(this, true);
    }

    public boolean usesSemanticCitationLifecyclePublication() {
      return semanticPublication;
    }

    private boolean executionDocuments(){return liveReadings() || evidenceHistory();}
    public String producerVersion(){if (semanticPublication) return OntologyCitationLifecycleContract.PRODUCER; return usesCitationLifecyclePublicationContract()?"v32":liveFullReadings()?"v31":liveReadings()?"v30":savedRepairs()?SCOPED_REPAIR_PRODUCER_VERSION:SCOPED_PRODUCER_VERSION;}
    public ObjectNode derivedView() { return view.deepCopy(); }
    public OntologyRunOutput originalOutput() { return original; }
    public SelectedSourceBasis sourceBasis() { return original.sourceBasis(); }
    public ModulePublicationReference baseCheckpoint() { return original.catalogCheckpoint(); }
    public ObjectNode publishedScope() { return asObject(scope).deepCopy(); }
    public ObjectNode binding() {
      if(executionDocuments()){
        ObjectNode b=N.objectNode().put("schemaVersion",usesCitationLifecyclePublicationContract()?"ontology-scoped-relation-binding-v5":liveFullReadings()?"ontology-scoped-relation-binding-v4":"ontology-scoped-relation-binding-v3").put("recipeVersion",evidenceHistory()?EVIDENCE_HISTORY_RECIPE:reviewsCitationReplacements()?"ontology-scoped-relation-recipe-v6":liveFullReadings()?"ontology-scoped-relation-recipe-v5":"ontology-scoped-relation-recipe-v4")
            .put("inputSha256",hash(input)).put("baseCatalogSha256",base.sha256().value()).put("derivedViewSha256",hash(view))
            .put("sourceProjectionSha256",hash(input.path("sourceUnits"))).put("readingsSha256",hash(view.at("/scopedRelations/liveReadings")));
        if(liveFullReadings() || evidenceHistory())b.put("questionDispositionsSha256",hash(view.at("/scopedRelations/liveQuestionDispositions")));
        if(usesCitationLifecyclePublicationContract()) b.put("evidenceSupersessionsSha256",hash(view.at("/scopedRelations/evidenceSupersessions")))
            .put("evidenceIndexSha256",hash(view.at("/scopedRelations/evidenceIndex")))
            .put("currentQuestionDispositionsSha256",hash(view.at("/scopedRelations/currentQuestionDispositions")))
            .put("scopeObservationsSha256",hash(input.path("scopeObservations")));
        b.put("startAttempts",liveExecution.startAttempts()).put("modelStarts",liveExecution.modelStarts()).put("unknownStarts",liveExecution.unknownStarts());
        b.set("executionTasks",liveExecution.tasks().deepCopy());
        b.set("baseViewCheckpoint",OntologyPublicationSupport.metadataNode(baseCheckpoint()));
        b.set("sourceBasis",OntologyPublicationSupport.metadataNode(sourceBasis()));b.set("scope",publishedScope());
        if (semanticPublication) {
          b.put("schemaVersion", "ontology-citation-lifecycle-binding");
          b.put("recipeVersion", OntologyCitationLifecycleContract.recipe(evidenceHistory()));
        }
        return b;
      }
      if(savedRepairs()){
        ArrayNode issuePlans=N.arrayNode();input.path("savedRepairPairs").forEach(p->issuePlans.add(transport(asObject(p.path("correction")),"request").path("input").path("issues").deepCopy()));
        ObjectNode b=N.objectNode().put("schemaVersion","ontology-scoped-relation-binding-v2").put("recipeVersion","ontology-scoped-relation-recipe-v3")
            .put("inputSha256",hash(input)).put("baseCatalogSha256",base.sha256().value()).put("derivedViewSha256",hash(view))
            .put("issuePlanSha256",hash(issuePlans)).put("reviewBundleSha256",hash(view.at("/scopedRelations/modelReviewReceipts")))
            .put("sourceProjectionSha256",hash(input.path("sourceUnits"))).put("newModelStarts",0);
        b.set("reviewJobs",reviewJobs.deepCopy());b.set("baseViewCheckpoint",OntologyPublicationSupport.metadataNode(baseCheckpoint()));
        b.set("sourceBasis",OntologyPublicationSupport.metadataNode(sourceBasis()));b.set("scope",publishedScope());return b;
      }
      ObjectNode b = N.objectNode().put("schemaVersion", "ontology-scoped-relation-binding-v1")
          .put("recipeVersion", SCOPED_FULL_INPUT_VERSION.equals(input.path("schemaVersion").asText())
              ? "ontology-scoped-relation-recipe-v2" : SCOPED_RECIPE_VERSION).put("inputSha256", hash(input))
          .put("baseCatalogSha256", base.sha256().value()).put("derivedViewSha256", hash(view))
          .put("reviewSha256", text(object(input, "review"), "originalSha256"))
          .put("reviewAuthor", text(object(view, "scopedRelations"), "reviewAuthor")).put("newModelStarts", 0);
      b.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(baseCheckpoint()));
      b.set("sourceBasis", OntologyPublicationSupport.metadataNode(sourceBasis())); b.set("scope", publishedScope());
      return b;
    }
    public List<ArtifactReference> upstream(ArtifactReference privateInput) {
      Set<ArtifactReference> refs = new LinkedHashSet<>(sources); refs.add(base); refs.add(privateInput);
      return refs.stream().sorted(java.util.Comparator.comparing((ArtifactReference r) -> r.artifactId().value())
          .thenComparing(r -> r.sha256().value())).toList();
    }
  }

  public static VerifiedScopedRelations openScopedRelations(OntologyArtifactReader reader, AnalysisRunId baseRun,
      AnalysisRunOutput baseOutput, ObjectNode input, VerifiedSourceTextSet sources,
      String expectedReviewer, String expectedBaseSha) {
    if (reader == null || baseRun == null || baseOutput == null || baseOutput.ontologyOutput() == null
        || !sources.snapshotId().equals(baseOutput.selectedSourceBasis().snapshotId().value()))
      throw invalid("AUTHENTICATED_BASE_REQUIRED");
    var saved = reader.readVerifiedCatalog(baseRun, baseOutput, 32 * 1048576);
    if (!expectedBaseSha.equals(saved.reference().sha256().value())) throw invalid("BASE_CATALOG_SHA");
    ObjectNode catalog = saved.consume(reader, baseRun, baseOutput, expectedBaseSha);
    if (!object(catalog, "sourceBasis").equals(OntologyPublicationSupport.metadataNode(baseOutput.selectedSourceBasis())))
      throw invalid("BASE_SOURCE_BASIS");
    ObjectNode view = projectScopedRelations(object(catalog, "derivedView"), input, sources, expectedReviewer);
    return new VerifiedScopedRelations(catalog, view, input, baseOutput.ontologyOutput(), saved.reference(),
        List.of(sources.capabilityProfileRef(), sources.sourceInventoryRef(), sources.verifiedSnapshotRef()));
  }

  public static List<String> scopedSourcePaths(ObjectNode input) {
    if (!Set.of(SCOPED_INPUT_VERSION, SCOPED_FULL_INPUT_VERSION,SCOPED_REPAIR_INPUT_VERSION,SCOPED_LIVE_INPUT_VERSION,SCOPED_LIVE_FULL_INPUT_VERSION,SCOPED_LIVE_V3_INPUT_VERSION).contains(input.path("schemaVersion").asText())) throw invalid("SCOPED_INPUT_VERSION");
    Set<String> paths = new LinkedHashSet<>();
    for (JsonNode unit : array(input, "sourceUnits")) paths.add(text(unit, "relativePath"));
    if (SCOPED_FULL_INPUT_VERSION.equals(input.path("schemaVersion").asText()))
      for (JsonNode reading : array(input, "savedReadings"))
        for (JsonNode unit : array(reading, "sourceUnits")) paths.add(text(unit, "relativePath"));
    if (paths.isEmpty()) throw invalid("NO_SOURCE_UNITS");
    return List.copyOf(paths);
  }

  public static Map<String, JsonNode> documentsScopedRelations(AnalysisRunId run,
      VerifiedScopedRelations verified, ArtifactReference privateInput) {
    if (run == null || verified == null || privateInput == null) throw invalid("PUBLICATION_INPUTS");
    java.util.function.BiFunction<String, String, ObjectNode> header = (part, type) -> {
      ObjectNode value = scopedHeader(part, type);
      if (verified.usesSemanticCitationLifecyclePublication()) {
        value.put("schemaVersion", OntologyCitationLifecycleContract.schema(part));
      } else if (verified.usesCitationLifecyclePublicationContract()) {
        value.put("schemaVersion", "ontology-scoped-relation-" + part + "-v5");
      } else if (verified.liveFullReadings()) {
        value.put("schemaVersion", "ontology-scoped-relation-" + part + "-v4");
      } else if (verified.liveReadings()) {
        value.put("schemaVersion", "ontology-scoped-relation-" + part + "-v3");
      } else if (verified.savedRepairs()) {
        value.put("schemaVersion", "ontology-scoped-relation-" + part + "-v2");
      }
      return value;
    };
    ObjectNode binding = verified.binding(); binding.set("privateInputRef", OntologyPublicationSupport.metadataNode(privateInput));
    ObjectNode catalog = header.apply("catalog", OntologyCatalogPublisher.CATALOG_TYPE);
    catalog.set("sourceBasis", OntologyPublicationSupport.metadataNode(verified.sourceBasis()));
    catalog.set("scope", verified.publishedScope());
    catalog.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(verified.baseCheckpoint()));
    catalog.put("recipeVersion", binding.path("recipeVersion").asText()).put("reviewedInputSha256", hash(verified.input))
        .put("baseCatalogSha256", verified.base.sha256().value());
    catalog.set("derivedView", verified.derivedView());
    ObjectNode coverage = header.apply("coverage", OntologyCatalogPublisher.COVERAGE_TYPE).put("catalogSha256", hash(catalog));
    coverage.set("sourceBasis", catalog.path("sourceBasis").deepCopy());
    coverage.set("historicalOutput", OntologyPublicationSupport.metadataNode(verified.original));
    ObjectNode execution = coverage.putObject("execution");
    if (verified.executionDocuments()) {
      execution.set("tasks",verified.liveExecution.tasks().deepCopy());
      execution.put("startAttempts",verified.liveExecution.startAttempts()).put("modelStarts",verified.liveExecution.modelStarts())
          .put("unknownStarts",verified.liveExecution.unknownStarts());
    } else { execution.put("modelStarts",0); execution.putArray("tasks"); }
    ObjectNode counts = coverage.putObject("counts");
    if(verified.savedRepairs() || verified.executionDocuments()){coverage.set("historicalReviewJobs",verified.view.at("/scopedRelations/modelReviewReceipts").deepCopy());coverage.set("repairDispositions",verified.view.at("/scopedRelations/repairDispositions").deepCopy());}
    List<String> publishedBuckets = verified.liveFullReadings() || verified.evidenceHistory()?List.of("adoptedItems","candidateItems","isolatedItems","facets","identityAssessments","displaySuggestions","boundaryDecisions","explanationSupplements","atomicIsolations","replacementReceipts","liveReadings","liveAmendments","liveCandidates","liveQuestionDispositions") : verified.liveReadings()?List.of("adoptedItems","candidateItems","isolatedItems","facets","identityAssessments","displaySuggestions","boundaryDecisions","explanationSupplements","atomicIsolations","replacementReceipts","liveReadings","liveAmendments","liveCandidates") : verified.savedRepairs()?List.of("adoptedItems","candidateItems","isolatedItems","facets","identityAssessments","displaySuggestions","boundaryDecisions","explanationSupplements","atomicIsolations","replacementReceipts") : SCOPED_FULL_INPUT_VERSION.equals(verified.input.path("schemaVersion").asText())
        ? List.of("adoptedItems", "candidateItems", "isolatedItems", "facets", "identityAssessments", "displaySuggestions")
        : List.of("adoptedItems", "candidateItems", "isolatedItems");
    for (String bucket : publishedBuckets)
      counts.put(bucket, verified.view.at("/scopedRelations/" + bucket).size());
    if (verified.usesCitationLifecyclePublicationContract()) { counts.put("evidenceSupersessions",verified.view.at("/scopedRelations/evidenceSupersessions").size()); counts.put("evidenceIndex",verified.view.at("/scopedRelations/evidenceIndex").size()); counts.put("currentQuestionDispositions",verified.view.at("/scopedRelations/currentQuestionDispositions").size()); }
    ObjectNode admission = header.apply("admission", OntologyCatalogPublisher.ADMISSION_TYPE)
        .put("admission", "WITHHELD").put("formallyAdmitted", false)
        .put("semanticReviewState", verified.original.semanticReviewState())
        .put("catalogSha256", hash(catalog)).put("coverageSha256", hash(coverage));
    ObjectNode event = header.apply("log", OntologyCatalogPublisher.REFINEMENT_TYPE)
        .put("recordKind", "SCOPED_RELATION_BINDING").put("publicationRunId", run.value());
    event.set("binding", binding);
    ObjectNode source = header.apply("source-map", OntologyCatalogPublisher.SOURCE_MAP_TYPE)
        .put("recordKind", "SCOPED_RELATION_SOURCES").put("originalAnswersRetained", true);
    source.set("binding", binding.deepCopy());
    ArrayNode positions = source.putArray("sourcePositions");
    for (String bucket : publishedBuckets)
      for (JsonNode item : verified.view.at("/scopedRelations/" + bucket))
        for (JsonNode position : item.path("sourcePositions")) positions.add(position.deepCopy());
    return Map.of(OntologyCatalogPublisher.CATALOG_FILE, catalog, OntologyCatalogPublisher.COVERAGE_FILE, coverage,
        OntologyCatalogPublisher.ADMISSION_FILE, admission, OntologyCatalogPublisher.REFINEMENT_FILE,
        N.arrayNode().add(header.apply("log", OntologyCatalogPublisher.REFINEMENT_TYPE)).add(event),
        OntologyCatalogPublisher.SOURCE_MAP_FILE,
        N.arrayNode().add(header.apply("source-map", OntologyCatalogPublisher.SOURCE_MAP_TYPE)).add(source));
  }

  private static ObjectNode scopedHeader(String part, String type) {
    ObjectNode value = N.objectNode().put("schemaVersion", "ontology-scoped-relation-" + part + "-v1");
    if (part.equals("log") || part.equals("source-map")) value.put("artifactType", type);
    return value;
  }

  /** Exact saved claims only; ordinary links never establish a global parent or object equivalence. */
  static ObjectNode projectScopedRelations(ObjectNode original, ObjectNode input,
      VerifiedSourceTextSet sources, String expectedReviewer) {
    if (SCOPED_FULL_INPUT_VERSION.equals(input.path("schemaVersion").asText()))
      return projectScopedFull(original, input, sources, expectedReviewer);
    requireFields(input, Set.of("schemaVersion", "sourceSnapshotId", "objectPreimages", "review", "tasks",
        "sourceUnits", "questions", "selectedClaims", "qualifications"));
    if (!SCOPED_INPUT_VERSION.equals(text(input, "schemaVersion"))
        || !sources.snapshotId().equals(text(input, "sourceSnapshotId"))) throw invalid("SCOPED_SOURCE_BASIS");
    Map<String, ObjectNode> objects = index(array(object(original, "effectiveCatalog"), "objects"), "id", "key");
    Set<String> selected = new LinkedHashSet<>();
    object(input, "objectPreimages").fields().forEachRemaining(e -> {
      if (!objects.containsKey(e.getKey()) || !e.getValue().isTextual()
          || !hash(objects.get(e.getKey())).equals(e.getValue().asText())) throw invalid("OBJECT_PREIMAGE");
      selected.add(e.getKey());
    });
    if (selected.isEmpty() || original.has("scopedRelations")) throw invalid("SCOPED_BASE");
    Map<String, String> bodies = sourceBodies(input, sources);
    ObjectNode review = transport(object(input, "review"), "original");
    if (!"object-boundary-source-review-v1".equals(text(review, "schemaVersion"))
        || expectedReviewer == null || expectedReviewer.isBlank()
        || !expectedReviewer.equals(text(review, "reviewer"))) throw invalid("REVIEWER");
    ArrayNode contexts = N.arrayNode();
    Map<String, Task> tasks = readTasks(input, selected, objects, bodies, contexts);
    ArrayNode qualifications = array(input, "qualifications");
    for (JsonNode q : qualifications) {
      requireFields(asObject(q), Set.of("taskRef", "pointer", "responseSha256", "valueSha256", "originalValue", "reviewer", "reasonCode"));
      Task task = task(tasks, q);
      JsonNode value = task.response.at(text(q, "pointer"));
      if (!expectedReviewer.equals(text(q, "reviewer")) || !task.responseSha.equals(text(q, "responseSha256"))
          || value.isMissingNode() || !value.equals(q.path("originalValue"))
          || !hash(value).equals(text(q, "valueSha256"))) throw invalid("QUALIFICATION_PREIMAGE");
      text(q, "reasonCode");
    }
    ObjectNode after = original.deepCopy();
    ObjectNode layer = after.putObject("scopedRelations").put("schemaVersion", SCOPED_VIEW_VERSION)
        .put("newModelStarts", 0).put("reviewAuthor", expectedReviewer)
        .put("reviewSha256", text(object(input, "review"), "originalSha256"));
    ArrayNode adopted = layer.putArray("adoptedItems"), candidates = layer.putArray("candidateItems"),
        isolated = layer.putArray("isolatedItems");
    layer.putArray("retainedRefs"); layer.set("contextEvidence", contexts);
    Set<String> seen = new HashSet<>();
    for (JsonNode selection : array(input, "selectedClaims")) {
      requireFields(asObject(selection), Set.of("taskRef", "pointer", "responseSha256"));
      Task task = task(tasks, selection);
      String pointer = text(selection, "pointer");
      if (!task.responseSha.equals(text(selection, "responseSha256"))) throw invalid("RESPONSE_PREIMAGE");
      ObjectNode claim = asObject(task.response.at(pointer));
      String from = null;
      for (String member : task.members) {
        String prefix = "/byObject/" + member + "/objectLinks/";
        if (pointer.startsWith(prefix) && pointer.substring(prefix.length()).matches("0|[1-9][0-9]*")) from = member;
      }
      if (from == null || !"ASSOCIATED_WITH".equals(text(claim, "kind"))) throw invalid("SCOPED_CLAIM_KIND");
      String to = text(claim, "otherObjectRef");
      if (!task.members.contains(to)) throw invalid("ASSOCIATION_ENDPOINT");
      String id = "association:" + hash(N.arrayNode().add(task.requestSha).add(task.responseSha).add(pointer));
      if (!seen.add(id)) continue;
      ArrayNode evidence = strings(claim, "evidenceRefs"), conditions = strings(claim, "conditionRefs");
      if (evidence.isEmpty()) throw invalid("NO_EVIDENCE");
      boolean direct = false;
      boolean unauthenticatedHistory = false;
      for (JsonNode ref : evidence) {
        if (!task.evidence.containsKey(ref.asText())) throw invalid("EVIDENCE_REF");
        direct |= bodies.containsKey(ref.asText());
        unauthenticatedHistory |= task.contextOnly.contains(ref.asText());
      }
      direct &= !unauthenticatedHistory;
      for (JsonNode ref : conditions) if (!task.conditions.containsKey(ref.asText())) throw invalid("CONDITION_REF");
      boolean accepted = false;
      for (JsonNode a : array(review, "accepted")) if (task.ref.equals(a.path("taskRef").asText())) {
        String allowed = text(a, "pointer");
        if ((pointer.equals(allowed) || pointer.startsWith(allowed + "/"))
            && task.responseSha.equals(text(a, "responseSha256"))
            && from.equals(text(a, "objectRef"))) accepted = true;
      }
      boolean rejected = rejectedAt(array(review, "rejected"), task.ref, pointer);
      ArrayNode facets = N.arrayNode();
      for (JsonNode q : qualifications) if (task.ref.equals(q.path("taskRef").asText())) {
        String p = text(q, "pointer");
        if (pointer.equals(p) || pointer.startsWith(p + "/")
            || p.equals(pointer + "/kind") || p.equals(pointer + "/otherObjectRef")) rejected = true;
        if (p.startsWith(pointer + "/")) facets.add(q.deepCopy());
      }
      String disposition = rejected ? "ISOLATED" : accepted && direct ? "ADOPTED" : "CANDIDATE";
      ObjectNode item = N.objectNode().put("itemRef", id).put("kind", "ASSOCIATION")
          .put("fromRef", from).put("toRef", to).put("scopeRef", task.scope)
          .put("sourceCheck", direct ? "VERIFIED" : "MISSING")
          .put("semanticReview", rejected ? "REJECTED" : accepted ? "ACCEPTED" : "NOT_REVIEWED")
          .put("disposition", disposition).put("origin", "SAVED_MODEL_CLAIM_WITH_SOURCE_REVIEW")
          .put("compositionClaim", false);
      item.set("originalClaim", claim.deepCopy()); item.set("qualifiedFacets", facets);
      item.putArray("sourcePositions").addObject().put("taskRef", task.ref).put("pointer", pointer)
          .put("requestSha256", task.requestSha).put("responseSha256", task.responseSha).put("rawCaptureSha256", task.rawSha);
      item.put("conditionUse", "ORIGINAL_OPERATION_CONDITIONS_NOT_COMPOSITION_CONSTRAINTS");
      (rejected ? isolated : "ADOPTED".equals(disposition) ? adopted : candidates).add(item);
    }
    return after;
  }

  /** Cumulative, versioned saved-reading adapter. It never upgrades unreviewed new semantics. */
  private static ObjectNode projectScopedFull(ObjectNode original, ObjectNode input,
      VerifiedSourceTextSet sources, String reviewer) {
    requireFields(input, Set.of("schemaVersion", "sourceSnapshotId", "objectPreimages", "review", "tasks",
        "sourceUnits", "questions", "selectedClaims", "qualifications", "savedReadings", "history"));
    ObjectNode legacyInput = input.deepCopy(); legacyInput.put("schemaVersion", SCOPED_INPUT_VERSION);
    legacyInput.remove(List.of("savedReadings", "history"));
    ObjectNode base = original.deepCopy(); JsonNode prior = base.remove("scopedRelations");
    ObjectNode after = projectScopedRelations(base, legacyInput, sources, reviewer);
    ObjectNode generated = object(after, "scopedRelations");
    ObjectNode layer = prior == null ? generated : asObject(prior).deepCopy();
    if (!SCOPED_VIEW_VERSION.equals(text(layer, "schemaVersion"))) throw invalid("SCOPED_PARENT_VERSION");
    for (String bucket : List.of("adoptedItems", "candidateItems", "isolatedItems", "contextEvidence"))
      if (prior != null) appendExactUnique(array(layer, bucket), array(generated, bucket), bucket.endsWith("Items") ? "itemRef" : null);
    after.set("scopedRelations", layer);
    for (String bucket : List.of("facets", "citations", "identityAssessments", "displaySuggestions", "readingReceipts", "historyReceipts"))
      if (!layer.has(bucket)) layer.putArray(bucket);
    Map<String, ObjectNode> objects = index(array(object(original, "effectiveCatalog"), "objects"), "id", "key");
    Set<String> allowed = new LinkedHashSet<>(); object(input, "objectPreimages").fieldNames().forEachRemaining(allowed::add);
    for (JsonNode saved : array(input, "savedReadings")) {
      ObjectNode row = asObject(saved);
      requireFields(row, Set.of("format", "taskRef", "requestSha256", "requestUtf8Base64", "responseSha256", "responseUtf8Base64",
          "rawCaptureSha256", "rawCaptureUtf8Base64", "sourceUnits", "review"));
      ObjectNode request = transport(row, "request"), response = transport(row, "response");
      verifyRaw(row, response);
      if (request.has("schema") && !com.networknt.schema.SchemaRegistry.withDefaultDialect(
          com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(object(request,"schema")).validate(response).isEmpty())
        throw invalid("SAVED_ACTUAL_SCHEMA");
      Map<String, String> bodies = sourceBodies(row, sources);
      String format = text(row, "format"), task = text(row, "taskRef");
      ObjectNode material = object(request, "input");
      Set<String> members = new LinkedHashSet<>();
      for (JsonNode member : array(material, "objects")) {
        String id = text(member, "objectRef");
        if (!allowed.contains(id) || !members.add(id)) throw invalid("SAVED_OBJECT_SCOPE");
        if (member.has("definition")) verifySavedDefinition(id,object(member,"definition"),objects);
      }
      if (material.has("definitions")) for (JsonNode definition:array(material,"definitions")) {
        String id=text(definition,"objectRef");
        if (!members.contains(id)) throw invalid("SAVED_DEFINITION_SCOPE");
        verifySavedDefinition(id,object(definition,"definition"),objects);
      }
      String sourceField = format.equals("SUPPLEMENTAL_V1") ? "sourceUnits" : "evidence";
      Map<String, ObjectNode> sentSources = index(array(material, sourceField), "ref");
      for (var e : sentSources.entrySet())
        if (!bodies.containsKey(e.getKey()) || !bodies.get(e.getKey()).equals(text(e.getValue(), "text")))
          throw invalid("SAVED_SOURCE_MAP_OR_SENT_BODY");
      if (!bodies.keySet().equals(sentSources.keySet())) throw invalid("SAVED_SOURCE_MAP_MEMBERS");
      ArrayNode citations = N.arrayNode(); collectCitations(response, "", bodies, citations);
      for (JsonNode citation : citations) {
        ObjectNode c = asObject(citation); c.put("taskRef", task).put("responseSha256", text(row, "responseSha256"));
        appendExactUnique(array(layer, "citations"), N.arrayNode().add(c), null);
      }
      if (format.equals("SUPPLEMENTAL_V1")) {
        if (!"inventory-membership-supplemental-response-v1".equals(text(response, "schemaVersion"))) throw invalid("SAVED_RESPONSE_VERSION");
        object(response, "byObject").fields().forEachRemaining(e -> {
          if (!members.contains(e.getKey())) throw invalid("SAVED_MEMBER");
          String pointer = "/byObject/" + e.getKey(); ObjectNode assessment = asObject(e.getValue());
          appendCandidate(layer, row, pointer + "/identityReason", "IDENTITY", e.getKey(), null,
              assessment.path("identityReason"), citations, "identityAssessments");
          int n = 0;
          for (JsonNode claim : array(assessment, "membershipScopes")) {
            String parent = text(claim, "parentRef"); if (!members.contains(parent) || parent.equals(e.getKey())) throw invalid("SAVED_PARENT_ENDPOINT");
            String p = pointer + "/membershipScopes/" + n++;
            String kind = switch(text(claim,"decision")) {
              case "PART_OF" -> "PART_WHOLE";
              case "ASSOCIATION" -> "ASSOCIATION";
              case "UNRESOLVED" -> "RELATION_UNRESOLVED";
              default -> throw invalid("SAVED_MEMBERSHIP_KIND");
            };
            appendCandidate(layer, row, p, kind, e.getKey(), parent, claim, citations, "candidateItems");
            for (String f : List.of("conditions", "limitations")) appendFacets(layer, row, p, f, claim, e.getKey(), parent, citations, null);
          }
          ObjectNode display = object(assessment, "display");
          for (JsonNode entry : strings(display, "entryObjectRefs")) {
            String target = entry.asText(); if (!members.contains(target)) throw invalid("DISPLAY_ENDPOINT");
            ObjectNode suggestion = candidate(row, pointer + "/display/entryObjectRefs/" + target, "DISPLAY", e.getKey(), target, display, citations);
            suggestion.put("diagnostic", target.equals(e.getKey()) ? "SELF_ENTRY_IGNORED"
                : "NEST".equals(display.path("mode").asText()) ? "COMPOSITION_NOT_ADOPTED" : "DISPLAY_REVIEW_REQUIRED");
            appendExactUnique(array(layer, "displaySuggestions"), N.arrayNode().add(suggestion), "itemRef");
          }
        });
        ObjectNode relation = object(response, "warehouseSerialRelation");
        String from = text(relation, "from"), to = text(relation, "to");
        if (!members.contains(from) || !members.contains(to)) throw invalid("SAVED_RELATION_ENDPOINT");
        appendCandidate(layer, row, "/warehouseSerialRelation", "ASSOCIATION", from, to, relation, citations, "candidateItems");
        for (String f : List.of("connectionFields", "conditions", "actions", "results", "constraints", "limitations"))
          appendFacets(layer, row, "/warehouseSerialRelation", f, relation, from, to, citations, null);
      } else if (format.equals("SCOPED_RELATION_V1")) {
        var prepared = OntologyRefinementMaterial.prepareScopedRelations(material, N.objectNode());
        OntologyRefinementMaterial.parseScopedRelations(prepared, JSON.encodeCanonical(response));
        if (!text(row, "taskRef").equals(text(material, "taskRef"))) throw invalid("SAVED_TASK_REF");
        Map<String, ObjectNode> operations = index(array(material, "operations"), "ref");
        int n = 0;
        for (JsonNode claim : array(response, "relationClaims")) {
          String pointer = "/relationClaims/" + n++;
          String from = text(claim, "fromRef"), to = text(claim, "toRef");
          appendCandidate(layer, row, pointer, text(claim, "kind"), from, to, claim, citations, "candidateItems");
          for (String f : List.of("connections", "conditions", "actions", "results"))
            appendFacets(layer, row, pointer, f, claim, from, to, citations, operations);
        }
        object(response,"objectAssessments").fields().forEachRemaining(e ->
            appendCandidate(layer,row,"/objectAssessments/"+e.getKey(),"IDENTITY",e.getKey(),null,e.getValue(),citations,"identityAssessments"));
        for (String f : List.of("constraintClaims", "displaySuggestions", "issues")) {
          int index=0;
          for (JsonNode value:array(response,f))
            appendCandidate(layer,row,"/"+f+"/"+index++,f,value.path("targetObjectRef").asText(null),
                value.path("entryObjectRef").asText(null),value,citations,f.equals("displaySuggestions")?f:"facets");
        }
      } else throw invalid("SAVED_FORMAT");
      if (!row.path("review").isNull()) {
        ObjectNode recorded = transport(object(row, "review"), "original");
        if (!text(row, "responseSha256").equals(text(recorded, "responseSha256"))) throw invalid("SAVED_REVIEW_RESPONSE");
        if ("ontology-scoped-relation-source-review-v1".equals(recorded.path("schemaVersion").asText()))
          applyScopedFacetReview(layer,row,response,recorded,reviewer);
        else if (!"inventory-supplemental-reading-view-v1".equals(recorded.path("schemaVersion").asText()))
          throw invalid("SAVED_REVIEW_VERSION");
        ObjectNode receipt = N.objectNode().put("taskRef", task).put("reviewSha256", text(object(row, "review"), "originalSha256"))
            .put("state", "RETAINED_SOURCE_REVIEW_NOT_SEMANTIC_ACCEPTANCE");
        receipt.set("recordedQualifications", recorded.path("qualifiedLeaves").deepCopy());
        appendExactUnique(array(layer, "readingReceipts"), N.arrayNode().add(receipt), null);
      }
      ObjectNode receipt = N.objectNode().put("taskRef", task).put("requestSha256", text(row, "requestSha256"))
          .put("responseSha256", text(row, "responseSha256")).put("rawCaptureSha256", text(row, "rawCaptureSha256"))
          .put("newModelStarts", 0).put("sourceUnits", bodies.size()).put("semanticAcceptance", "NOT_GRANTED");
      appendExactUnique(array(layer, "readingReceipts"), N.arrayNode().add(receipt), null);
    }
    for (JsonNode history : array(input, "history"))
      appendExactUnique(array(layer, "historyReceipts"), N.arrayNode().add(authenticateSupplementalHistory(asObject(history))), null);
    return after;
  }

  private static void applyScopedFacetReview(ObjectNode layer, ObjectNode row, ObjectNode response,
      ObjectNode review, String expectedReviewer) {
    requireFields(review,Set.of("schemaVersion","reviewer","responseSha256","accepted","rejected"));
    if (!expectedReviewer.equals(text(review,"reviewer"))) throw invalid("SAVED_REVIEW_AUTHOR");
    Map<String,Boolean> decisions=new LinkedHashMap<>();
    for (String kind:List.of("accepted","rejected")) for (JsonNode decision:array(review,kind)) {
      requireFields(asObject(decision),Set.of("pointer","valueSha256","originalValue"));
      String p=text(decision,"pointer"); JsonNode value=response.at(p);
      if (value.isMissingNode() || !value.equals(decision.path("originalValue")) || !hash(value).equals(text(decision,"valueSha256"))
          || decisions.putIfAbsent(p,kind.equals("accepted"))!=null) throw invalid("SAVED_REVIEW_PREIMAGE");
    }
    Set<String> found=new HashSet<>(); ArrayNode adopted=N.arrayNode(), isolated=N.arrayNode();
    for (String bucket:List.of("candidateItems","facets","identityAssessments","displaySuggestions")) {
      ArrayNode records=array(layer,bucket);
      for (int index=records.size()-1;index>=0;index--) {
        ObjectNode item=asObject(records.get(index)); JsonNode position=item.at("/sourcePositions/0");
        if (!text(row,"responseSha256").equals(position.path("responseSha256").asText())
            || !text(row,"requestSha256").equals(position.path("requestSha256").asText())
            || !text(row,"taskRef").equals(position.path("taskRef").asText())) continue;
        String pointer=position.path("pointer").asText(); Boolean accept=decisions.get(pointer);
        if (accept==null) continue; found.add(pointer);
        if (!accept) { item.put("semanticReview","REJECTED").put("disposition","ISOLATED"); }
        else {
          item.put("semanticReview","ACCEPTED");
          boolean requiresOperation=Set.of("conditions","actions","results").contains(item.path("facet").asText());
          boolean sourceOk="VERIFIED".equals(item.path("sourceCheck").asText());
          boolean operationOk=!requiresOperation || "VERIFIED".equals(item.path("operationCheck").asText());
          item.put("disposition",sourceOk && operationOk ? "ADOPTED" : "CANDIDATE");
        }
        item.put("reviewSha256",text(object(row,"review"),"originalSha256")).put("reviewAuthor",expectedReviewer);
        if (bucket.equals("candidateItems") && !item.path("disposition").asText().equals("CANDIDATE")) {
          records.remove(index); (accept?adopted:isolated).add(item);
        }
      }
    }
    if (!found.equals(decisions.keySet())) throw invalid("SAVED_REVIEW_UNRESOLVED_POSITION");
    appendExactUnique(array(layer,"adoptedItems"),adopted,"itemRef");
    appendExactUnique(array(layer,"isolatedItems"),isolated,"itemRef");
  }

  private static void appendFacets(ObjectNode layer, ObjectNode row, String parentPointer, String facet,
      JsonNode claim, String from, String to, ArrayNode citations, Map<String, ObjectNode> operations) {
    int n = 0;
    for (JsonNode value : array(claim, facet)) {
      String pointer = parentPointer + "/" + facet + "/" + n++;
      ObjectNode item = candidate(row, pointer, "RELATION_FACET", from, to, value, citations).put("facet", facet);
      String operationCheck = "NOT_VERIFIED";
      if (operations != null && value.path("operationRef").isTextual()) {
        ObjectNode operation = operations.get(value.path("operationRef").asText());
        operationCheck = operation == null ? "INVALID" : "VERIFIED";
        if (operation != null) {
          Set<String> allowed = new HashSet<>(); for (JsonNode ref : strings(operation, "sourceRefs")) allowed.add(ref.asText());
          for (JsonNode ev : array(value, "evidence")) if (!allowed.contains(ev.path("sourceRef").asText())) operationCheck = "INVALID";
        }
      }
      item.put("operationCheck", operationCheck);
      if ("INVALID".equals(operationCheck)) item.put("disposition", "ISOLATED");
      appendExactUnique(array(layer, "facets"), N.arrayNode().add(item), "itemRef");
    }
  }
  private static void verifySavedDefinition(String id,ObjectNode definition,Map<String,ObjectNode> objects) {
    if (definition.has("id") && !id.equals(definition.path("id").asText())) throw invalid("SAVED_DEFINITION_ID");
    for (String field:List.of("name","meaning","identity"))
      if (definition.has(field) && !definition.path(field).equals(objects.get(id).path(field))) throw invalid("SAVED_DEFINITION_PREIMAGE");
  }

  private static void appendCandidate(ObjectNode layer, ObjectNode row, String pointer, String kind,
      String from, String to, JsonNode value, ArrayNode citations, String bucket) {
    ObjectNode item = candidate(row, pointer, kind, from, to, value, citations);
    String target = bucket.equals("candidateItems") && item.path("disposition").asText().equals("ISOLATED") ? "isolatedItems" : bucket;
    appendExactUnique(array(layer, target), N.arrayNode().add(item), "itemRef");
  }
  private static ObjectNode candidate(ObjectNode row, String pointer, String kind, String from, String to,
      JsonNode value, ArrayNode citations) {
    String status = "MISSING";
    for (JsonNode c : citations) if (c.path("pointer").asText().startsWith(pointer + "/")) {
      String s = c.path("sourceCheck").asText();
      if (status.equals("MISSING") || s.equals("INVALID") || s.equals("AMBIGUOUS") && !status.equals("INVALID")) status = s;
    }
    ObjectNode item = N.objectNode().put("itemRef", "scoped:" + hash(N.arrayNode().add(text(row, "requestSha256"))
        .add(text(row, "responseSha256")).add(pointer))).put("kind", kind).put("sourceCheck", status)
        .put("semanticReview", "NOT_REVIEWED").put("disposition", Set.of("INVALID", "AMBIGUOUS").contains(status) ? "ISOLATED" : "CANDIDATE").put("origin", "SAVED_MODEL_CLAIM")
        .put("scopeRef", "ORIGINAL_READING_SCOPE_NOT_REINTERPRETED");
    if (from != null) item.put("fromRef", from); if (to != null) item.put("toRef", to);
    item.set("originalClaim", value.deepCopy());
    item.putArray("sourcePositions").addObject().put("taskRef", text(row, "taskRef")).put("pointer", pointer)
        .put("requestSha256", text(row, "requestSha256")).put("responseSha256", text(row, "responseSha256"))
        .put("rawCaptureSha256", text(row, "rawCaptureSha256"));
    return item;
  }
  private static void appendExactUnique(ArrayNode target, ArrayNode additions, String idField) {
    for (JsonNode addition : additions) {
      boolean same = false;
      for (JsonNode prior : target) {
        if (prior.equals(addition)) { same = true; break; }
        if (idField != null && prior.path(idField).equals(addition.path(idField))) throw invalid("CUMULATIVE_ITEM_CONFLICT");
      }
      if (!same) target.add(addition.deepCopy());
    }
  }
  private static void verifyRaw(ObjectNode row, ObjectNode response) {
    ObjectNode raw = transport(row, "rawCapture");
    byte[] b = decode(raw, "capturedUtf8Base64");
    if (!"ontology-thin-model-call-raw-v1".equals(text(raw, "schemaVersion")) || !"COMPLETE".equals(text(raw, "status"))
        || b.length > 8L*1048576 || raw.path("actualBytes").asLong(-1) != b.length
        || raw.path("capturedBytes").asLong(-1) != b.length || raw.path("retentionLimitBytes").asLong(-1) != 8L*1048576
        || !hash(b).equals(text(raw, "capturedSha256")) || !JSON.parseStrictJson(ImmutableBytes.copyOf(b)).equals(response))
      throw invalid("SAVED_RAW_RESPONSE");
  }
  private static void collectCitations(JsonNode value, String pointer, Map<String, String> sources, ArrayNode target) {
    if (value.isObject()) {
      if (value.path("sourceRef").isTextual() && value.path("quote").isTextual()) {
        String ref = value.path("sourceRef").asText();
        ObjectNode check = checkContinuousCitation(sources.get(ref), value.path("quote").asText());
        check.put("disposition", Set.of("INVALID", "AMBIGUOUS").contains(check.path("sourceCheck").asText()) ? "ISOLATED" : "CANDIDATE");
        check.put("pointer", pointer).put("sourceRef", ref).put("originalQuote", value.path("quote").asText()); target.add(check);
      }
      value.fields().forEachRemaining(e -> collectCitations(e.getValue(), pointer + "/" + e.getKey().replace("~", "~0").replace("/", "~1"), sources, target));
    } else if (value.isArray()) for (int i=0;i<value.size();i++) collectCitations(value.get(i), pointer+"/"+i, sources, target);
  }
  static ObjectNode checkContinuousCitation(String source, String quote) {
    ObjectNode result = N.objectNode();
    if (source == null || quote == null || quote.isEmpty()) return result.put("sourceCheck", "MISSING");
    String normalized = source.replace("\r\n", "\n"), wanted = quote.replace("\r\n", "\n");
    int start = normalized.indexOf(wanted);
    if (start < 0) return result.put("sourceCheck", "INVALID").put("reason", "NON_CONTINUOUS_OR_INVENTED");
    if (normalized.indexOf(wanted, start+1) >= 0) return result.put("sourceCheck", "AMBIGUOUS").put("reason", "MULTIPLE_CONTINUOUS_MATCHES");
    // Map normalized offsets back to the exact physical bytes; only CRLF differs.
    int physicalStart = physicalOffset(source, start), physicalEnd = physicalOffset(source, start+wanted.length());
    return result.put("sourceCheck", "VERIFIED").put("exactQuote", source.substring(physicalStart, physicalEnd))
        .put("lineEndingRecovered", !source.substring(physicalStart, physicalEnd).equals(quote));
  }
  static ObjectNode authenticateSupplementalHistory(ObjectNode bundle) {
    requireFields(bundle, Set.of("schemaVersion", "stableIdentity", "oldHistory", "grant", "reservation", "finish", "actualRequest", "terminal"));
    if (!"ontology-saved-supplemental-history-v1".equals(text(bundle,"schemaVersion"))) throw invalid("HISTORY_VERSION");
    String stable = text(bundle,"stableIdentity");
    ObjectNode old = transport(object(bundle,"oldHistory"),"original"), grant = transport(object(bundle,"grant"),"original"),
        reservation = transport(object(bundle,"reservation"),"original"), finish = transport(object(bundle,"finish"),"original"),
        request = transport(object(bundle,"actualRequest"),"original"), terminal = transport(object(bundle,"terminal"),"original");
    if (!"inventory-explicit-supplemental-grant-v1".equals(text(grant,"schemaVersion"))
        || !"ontology-thin-model-call-terminal-v1".equals(text(terminal,"schemaVersion"))) throw invalid("HISTORY_FORMAT");
    for (JsonNode member : List.of(old,grant,reservation,finish))
      if (!stable.equals(text(member,"stableIdentity"))) throw invalid("HISTORY_TARGET");
    if (!text(object(bundle,"oldHistory"),"originalSha256").equals(text(grant,"oldHistorySha256"))
        || !text(object(bundle,"actualRequest"),"originalSha256").equals(text(reservation,"requestSha256"))
        || !text(request,"taskId").equals(text(terminal,"taskId"))) throw invalid("HISTORY_REQUEST_BINDING");
    for (String field : List.of("oldHistorySha256","originalUsed","maxAdditionalStarts","userAuthorization","cohortId",
        "originalSharedMaxStarts","sourceBasis","baseCatalogSha256","officialPublicationAllowed"))
      if (!grant.path(field).equals(reservation.path(field))) throw invalid("HISTORY_GRANT_BINDING");
    ArrayNode starts = array(old,"starts"), states = N.arrayNode(); Set<String> taskRefs = new HashSet<>();
    for (JsonNode start : starts) {
      if (!taskRefs.add(text(start,"taskRef"))) throw invalid("HISTORY_DUPLICATE_START");
      String state = text(start,"state");
      if (!Set.of("FAILED","SUCCEEDED","STARTED","UNKNOWN_STARTED").contains(state)) throw invalid("HISTORY_STATE");
      states.add(state);
    }
    if (!grant.path("originalUsed").isIntegralNumber() || grant.path("originalUsed").asInt(-1)!=starts.size()
        || grant.path("maxAdditionalStarts").asInt(-1)!=1) throw invalid("HISTORY_START_COUNT");
    String cohort=text(grant,"cohortId"), requestKey=text(reservation,"requestKey");
    ObjectNode before=object(reservation,"sharedBefore"), after=object(reservation,"sharedAfter"),
        reserved=object(reservation,"sharedReservation"), ended=object(finish,"after");
    for (JsonNode member : List.of(before,after,reserved,finish,ended))
      if (!cohort.equals(text(member,"cohortId"))) throw invalid("HISTORY_COHORT");
    if (!requestKey.equals(text(reserved,"requestKey")) || !requestKey.equals(text(finish,"requestKey"))
        || after.path("reservedStarts").asLong(-1)!=before.path("reservedStarts").asLong(-1)+1
        || reserved.path("startNumber").asLong(-1)!=after.path("reservedStarts").asLong(-2)
        || ended.path("reservedStarts").asLong(-1)!=after.path("reservedStarts").asLong(-2)) throw invalid("HISTORY_SHARED_BUDGET");
    for (JsonNode member : List.of(before,after,ended))
      if (!member.path("maxStarts").equals(grant.path("originalSharedMaxStarts"))) throw invalid("HISTORY_LIMIT");
    String terminalState=text(terminal,"state");
    boolean complete=Set.of("SUCCEEDED","FAILED").contains(terminalState) && terminal.path("requestEnded").asBoolean(false);
    ObjectNode result=N.objectNode().put("stableIdentity",stable).put("originalStarts",starts.size())
        .put("supplementalStarts",1).put("newStartsAllowed",0).put("dispatchAuthority",false)
        .put("authorizationState","RECORDED_TEXT_NOT_INDEPENDENT_AUTHORITY")
        .put("terminalState",complete?terminalState:"UNKNOWN_STARTED_NO_RESEND")
        .put("requestSha256",text(object(bundle,"actualRequest"),"originalSha256"))
        .put("historySha256",hash(bundle)).put("sourceBasis",text(grant,"sourceBasis"))
        .put("cohortId",cohort).put("requestKey",requestKey);
    result.set("nativeStates",states); return result;
  }
  private static int physicalOffset(String source, int normalizedOffset) {
    int p=0,n=0; while (p<source.length() && n<normalizedOffset) {
      if (source.charAt(p)=='\r' && p+1<source.length() && source.charAt(p+1)=='\n') p++;
      p++; n++;
    } return p;
  }

  /** Issued only after the actual artifact Reader and frozen source Reader have authenticated input. */
  public static final class Verified {
    private final ObjectNode scope, view, input;
    private final ModulePublicationReference handoff;
    private final OntologyRunOutput original;
    private final ArtifactReference baseArtifact;
    private final List<ArtifactReference> sourceRefs;
    private final String inputHash, viewHash;
    private Verified(ObjectNode catalog, ObjectNode view, ObjectNode input,
        OntologyRunOutput original, ArtifactReference baseArtifact, List<ArtifactReference> sourceRefs) {
      this.scope = catalog.get("scope") instanceof ObjectNode value ? value.deepCopy() : null;
      this.handoff = catalog.get("handoffCheckpoint") instanceof ObjectNode value
          ? OntologyPublicationSupport.metadataModuleReference(value) : null;
      this.view = view; this.input = input.deepCopy();
      this.original = original; this.baseArtifact = baseArtifact; this.sourceRefs = List.copyOf(sourceRefs);
      this.inputHash = hash(this.input); this.viewHash = hash(view);
    }
    public ObjectNode derivedView() { return view.deepCopy(); }
    public OntologyRunOutput originalOutput() { return original; }
    public SelectedSourceBasis sourceBasis() { return original.sourceBasis(); }
    public ModulePublicationReference baseCheckpoint() { return original.catalogCheckpoint(); }
    public ModulePublicationReference handoffCheckpoint() {
      if (handoff == null) throw invalid("OBJECT");
      return handoff;
    }
    public ObjectNode publishedScope() { return asObject(scope).deepCopy(); }
    public String inputSha256() { return inputHash; }
    public String baseCatalogSha256() { return baseArtifact.sha256().value(); }
    public ObjectNode binding() {
      ObjectNode b = N.objectNode().put("schemaVersion", "ontology-reviewed-composition-binding-v1")
          .put("recipeVersion", RECIPE_VERSION).put("inputSha256", inputSha256())
          .put("baseCatalogSha256", baseCatalogSha256()).put("derivedViewSha256", viewHash)
          .put("reviewSha256", text(object(input, "review"), "originalSha256"));
      b.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(baseCheckpoint()));
      b.set("sourceBasis", OntologyPublicationSupport.metadataNode(sourceBasis()));
      b.set("scope", publishedScope());
      b.put("reviewAuthor", view.path("reviewedComposition").path("reviewAuthor").asText());
      b.put("newModelStarts", 0);
      return b;
    }
    public List<ArtifactReference> upstream(ArtifactReference privateInput) {
      LinkedHashSet<ArtifactReference> refs = new LinkedHashSet<>();
      refs.add(baseArtifact); refs.add(privateInput); refs.addAll(sourceRefs);
      return refs.stream().sorted(java.util.Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
          .thenComparing(ref -> ref.sha256().value())).toList();
    }
  }

  /** Reopens a saved business catalog through the existing concrete source-aware artifact Reader. */
  public static Verified open(OntologyArtifactReader reader, AnalysisRunId baseRun,
      AnalysisRunOutput baseOutput, ObjectNode input, VerifiedSourceTextSet sources,
      String expectedReviewer, String expectedBaseCatalogSha256) {
    if (reader == null || baseRun == null || baseOutput == null || baseOutput.ontologyOutput() == null
        || !sources.snapshotId().equals(baseOutput.selectedSourceBasis().snapshotId().value()))
      throw invalid("AUTHENTICATED_BASE_REQUIRED");
    var saved = reader.readVerifiedCatalog(baseRun, baseOutput, 32 * 1048576);
    if (!expectedBaseCatalogSha256.equals(saved.reference().sha256().value())) throw invalid("BASE_CATALOG_SHA");
    ObjectNode catalog = saved.consume(reader, baseRun, baseOutput, expectedBaseCatalogSha256);
    if (!object(catalog, "sourceBasis").equals(OntologyPublicationSupport.metadataNode(baseOutput.selectedSourceBasis())))
      throw invalid("BASE_SOURCE_BASIS");
    ObjectNode view = project(object(catalog, "derivedView"), input, sources, expectedReviewer);
    return new Verified(catalog, view, input, baseOutput.ontologyOutput(), saved.reference(),
        List.of(sources.capabilityProfileRef(), sources.sourceInventoryRef(), sources.verifiedSnapshotRef()));
  }

  /** Same deterministic five-document serialization is used by the writer and independent Reader. */
  public static Map<String, JsonNode> documents(AnalysisRunId run, Verified verified, ArtifactReference privateInput) {
    if (run == null || verified == null || privateInput == null) throw invalid("PUBLICATION_INPUTS");
    ObjectNode binding = verified.binding();
    binding.set("privateInputRef", OntologyPublicationSupport.metadataNode(privateInput));
    ObjectNode catalog = header("catalog", OntologyCatalogPublisher.CATALOG_TYPE);
    catalog.set("sourceBasis", OntologyPublicationSupport.metadataNode(verified.sourceBasis()));
    catalog.set("scope", verified.publishedScope());
    catalog.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(verified.baseCheckpoint()));
    catalog.put("recipeVersion", RECIPE_VERSION).put("reviewedInputSha256", verified.inputSha256())
        .put("baseCatalogSha256", verified.baseCatalogSha256());
    catalog.set("derivedView", verified.derivedView());
    ObjectNode coverage = header("coverage", OntologyCatalogPublisher.COVERAGE_TYPE);
    coverage.put("catalogSha256", hash(catalog));
    coverage.set("sourceBasis", catalog.path("sourceBasis").deepCopy());
    coverage.set("historicalOutput", OntologyPublicationSupport.metadataNode(verified.originalOutput()));
    ObjectNode execution = coverage.putObject("execution").put("modelStarts", 0); execution.putArray("tasks");
    ObjectNode counts = coverage.putObject("counts");
    for (String name : List.of("objects", "relations", "records")) counts.put(name, verified.view.path("effectiveCatalog").path(name).size());
    counts.put("compositionFacts", verified.view.path("reviewedComposition").path("facts").size());
    ObjectNode admission = header("admission", OntologyCatalogPublisher.ADMISSION_TYPE);
    admission.put("admission", "WITHHELD").put("formallyAdmitted", false)
        .put("semanticReviewState", verified.original.semanticReviewState())
        .put("catalogSha256", hash(catalog)).put("coverageSha256", hash(coverage));
    ObjectNode logEntry = header("log", OntologyCatalogPublisher.REFINEMENT_TYPE)
        .put("recordKind", "REVIEWED_COMPOSITION_BINDING").put("publicationRunId", run.value());
    logEntry.set("binding", binding);
    ArrayNode log = N.arrayNode().add(header("log", OntologyCatalogPublisher.REFINEMENT_TYPE)).add(logEntry);
    ObjectNode sourceEntry = header("source-map", OntologyCatalogPublisher.SOURCE_MAP_TYPE)
        .put("recordKind", "REVIEWED_COMPOSITION_SOURCES").put("originalAnswersRetained", true);
    sourceEntry.set("binding", binding.deepCopy());
    sourceEntry.set("sourcePositions", N.arrayNode());
    for (JsonNode f : verified.view.path("reviewedComposition").path("facts"))
      for (JsonNode p : f.path("sourcePositions")) sourceEntry.withArray("sourcePositions").add(p.deepCopy());
    ArrayNode map = N.arrayNode().add(header("source-map", OntologyCatalogPublisher.SOURCE_MAP_TYPE)).add(sourceEntry);
    return Map.of(OntologyCatalogPublisher.CATALOG_FILE, catalog, OntologyCatalogPublisher.COVERAGE_FILE, coverage,
        OntologyCatalogPublisher.ADMISSION_FILE, admission, OntologyCatalogPublisher.REFINEMENT_FILE, log,
        OntologyCatalogPublisher.SOURCE_MAP_FILE, map);
  }
  private static ObjectNode header(String part, String type) {
    ObjectNode result = N.objectNode().put("schemaVersion", "ontology-reviewed-composition-" + part + "-v1");
    if (part.equals("log") || part.equals("source-map")) result.put("artifactType", type);
    return result;
  }

  /** Paths only; the existing frozen Reader authenticates their source inventory and bytes. */
  public static List<String> sourcePaths(ObjectNode input) {
    if (!INPUT_VERSION.equals(input.path("schemaVersion").asText())) throw invalid("INPUT_VERSION");
    Set<String> paths = new LinkedHashSet<>();
    for (JsonNode value : array(input, "sourceUnits")) paths.add(text(value, "relativePath"));
    if (paths.isEmpty()) throw invalid("NO_SOURCE_UNITS");
    return List.copyOf(paths);
  }

  /** Pure projection; neither this function nor an external verified flag grants source authority. */
  static ObjectNode project(ObjectNode original, ObjectNode input,
      VerifiedSourceTextSet sources, String expectedReviewer) {
    requireFields(input, Set.of("schemaVersion", "sourceSnapshotId", "objectPreimages", "review", "tasks", "sourceUnits", "questions"));
    if (!INPUT_VERSION.equals(text(input, "schemaVersion"))
        || !sources.snapshotId().equals(text(input, "sourceSnapshotId"))) throw invalid("SOURCE_BASIS");
    Map<String, ObjectNode> objects = index(array(object(original, "effectiveCatalog"), "objects"), "id", "key");
    ObjectNode preimages = object(input, "objectPreimages");
    Set<String> selected = new LinkedHashSet<>();
    preimages.fields().forEachRemaining(e -> {
      ObjectNode current = objects.get(e.getKey());
      if (current == null || !e.getValue().isTextual() || !hash(current).equals(e.getValue().textValue()))
        throw invalid("OBJECT_PREIMAGE");
      selected.add(e.getKey());
    });
    if (selected.isEmpty()) throw invalid("EMPTY_OBJECT_SCOPE");
    Map<String, String> bodies = sourceBodies(input, sources);
    ObjectNode review = transport(object(input, "review"), "original");
    if (!"object-boundary-source-review-v1".equals(text(review, "schemaVersion"))
        || expectedReviewer == null || expectedReviewer.isBlank()
        || !expectedReviewer.equals(text(review, "reviewer"))) throw invalid("REVIEWER");
    ArrayNode contextEvidence = N.arrayNode();
    Map<String, Task> tasks = readTasks(input, selected, objects, bodies, contextEvidence);
    Map<String, ObjectNode> facts = new LinkedHashMap<>();
    Set<String> emitted = new HashSet<>();
    ArrayNode rejected = array(review, "rejected");
    ArrayNode heldEvidence = N.arrayNode();
    for (JsonNode position : array(review, "accepted")) {
      Task t = task(tasks, position);
      String objectRef = text(position, "objectRef"), pointer = text(position, "pointer");
      String prefix = "/byObject/" + objectRef;
      if (!t.members.contains(objectRef) || !(pointer.equals(prefix) || pointer.startsWith(prefix + "/"))
          || t.response.at(pointer).isMissingNode()) throw invalid("ACCEPTED_POSITION");
      if (!t.responseSha.equals(text(position, "responseSha256"))) throw invalid("RESPONSE_PREIMAGE");
      JsonNode links = t.response.at(prefix + "/objectLinks");
      if (!links.isArray()) throw invalid("OBJECT_LINKS");
      for (int i = 0; i < links.size(); i++) {
        String exact = prefix + "/objectLinks/" + i;
        if (!(pointer.equals(prefix) || pointer.equals(prefix + "/objectLinks") || pointer.equals(exact))) continue;
        ObjectNode link = asObject(links.get(i));
        if (!"PART_OF".equals(link.path("kind").asText()) || rejectedAt(rejected, t.ref, exact)) continue;
        if (!emitted.add(t.ref + ":" + exact)) continue;
        String whole = text(link, "otherObjectRef");
        if (!t.members.contains(whole) || whole.equals(objectRef)) throw invalid("COMPOSITION_ENDPOINT");
        ArrayNode evidenceRefs = strings(link, "evidenceRefs"), conditionRefs = strings(link, "conditionRefs");
        if (evidenceRefs.isEmpty()) throw invalid("NO_EVIDENCE");
        for (JsonNode ref : evidenceRefs) if (!t.evidence.containsKey(ref.asText())) throw invalid("EVIDENCE_REF");
        for (JsonNode ref : conditionRefs) if (!t.conditions.containsKey(ref.asText())) throw invalid("CONDITION_REF");
        boolean unverifiedHistory = false;
        for (JsonNode ref : evidenceRefs) if (t.contextOnly.contains(ref.asText())) unverifiedHistory = true;
        if (unverifiedHistory) {
          heldEvidence.addObject().put("taskRef", t.ref).put("pointer", exact).put("responseSha256", t.responseSha)
              .put("partRef", objectRef).put("wholeRef", whole).put("adoptionState", "HELD_SOURCE_PROOF")
              .put("reasonCode", "HISTORICAL_CONTEXT_NOT_AUTHENTICATED_AS_COMPOSITION_PROOF");
          continue;
        }
        ArrayNode applicability = N.arrayNode().add(t.ref); conditionRefs.forEach(applicability::add);
        ArrayNode members = N.arrayNode(); List.of(objectRef, whole).stream().sorted().forEach(members::add);
        String id = "composition:" + hash(N.arrayNode().add(t.scope).add(members).add(applicability));
        ObjectNode fact = facts.get(id);
        if (fact == null) {
          fact = N.objectNode().put("slotRef", id).put("origin", "DERIVED_FROM_REVIEWED_V1_POSITIONS")
              .put("decision", "ESTABLISHED").put("adoptionState", "ACCEPTED_SCOPED_MEMBERSHIP")
              .put("scopeRef", t.scope).put("partRef", objectRef).put("wholeRef", whole)
              .put("conditionUse", CONDITION_USE)
              .put("scopeQualification", "REVIEWED_LOCAL_MEMBERSHIP_NOT_FULL_OPERATION_CONDITION_PROOF");
          fact.set("applicabilityRefs", applicability); fact.set("evidenceRefs", evidenceRefs.deepCopy());
          fact.set("conditionRefs", conditionRefs.deepCopy());
          ArrayNode conditions = fact.putArray("sourceConditions");
          for (JsonNode ref : conditionRefs) conditions.add(t.conditions.get(ref.asText()).deepCopy());
          fact.putArray("explanations"); fact.putArray("sourcePositions"); facts.put(id, fact);
        } else if (!objectRef.equals(fact.path("partRef").asText()) || !whole.equals(fact.path("wholeRef").asText())) {
          fact.put("adoptionState", "HELD_COMPOSITION_CONFLICT");
          fact.withArray("conflictingDirections").addObject().put("partRef", objectRef).put("wholeRef", whole)
              .put("taskRef", t.ref).put("pointer", exact).put("responseSha256", t.responseSha);
        }
        fact.withArray("explanations").add(text(link, "reason"));
        fact.withArray("sourcePositions").addObject().put("taskRef", t.ref).put("pointer", exact)
            .put("responseSha256", t.responseSha).put("approvedByPointer", pointer)
            .put("requestSha256", t.requestSha).put("rawCaptureSha256", t.rawSha);
      }
    }
    ObjectNode after = original.deepCopy();
    if (after.has("reviewedComposition")) throw invalid("ALREADY_HAS_COMPOSITION_REVIEW");
    ObjectNode result = after.putObject("reviewedComposition").put("schemaVersion", VIEW_VERSION)
        .put("origin", "DERIVED_FROM_REVIEWED_V1_POSITIONS").put("reviewAuthor", expectedReviewer)
        .put("reviewSha256", text(object(input, "review"), "originalSha256"))
        .put("newModelStarts", 0).put("globalIdentityClaim", false).put("allConditionsReviewed", false);
    result.set("contextEvidence", contextEvidence);
    ArrayNode adopted = result.putArray("facts"), held = result.putArray("heldProposals");
    heldEvidence.forEach(held::add);
    Set<String> cycles = cycles(facts.values().stream()
        .filter(f -> "ACCEPTED_SCOPED_MEMBERSHIP".equals(f.path("adoptionState").asText())).toList());
    for (ObjectNode fact : facts.values()) {
      if ("HELD_COMPOSITION_CONFLICT".equals(fact.path("adoptionState").asText())
          || cycles.contains(fact.path("slotRef").asText())) {
        fact.put("adoptionState", "HELD_COMPOSITION_CONFLICT"); held.add(fact); continue;
      }
      ArrayNode labels = fact.putArray("presentations");
      labels.addObject().put("direction", "PART_TO_WHOLE").put("factRef", fact.path("slotRef").asText())
          .put("text", name(objects.get(fact.path("partRef").asText())) + "属于" + name(objects.get(fact.path("wholeRef").asText())));
      labels.addObject().put("direction", "WHOLE_TO_PART").put("factRef", fact.path("slotRef").asText())
          .put("text", name(objects.get(fact.path("wholeRef").asText())) + "包含" + name(objects.get(fact.path("partRef").asText())));
      adopted.add(fact);
    }
    for (JsonNode r : rejected) {
      Task t = task(tasks, r); String pointer = text(r, "pointer");
      JsonNode claim = t.response.at(pointer);
      if (claim.isMissingNode()) throw invalid("REJECTED_POSITION");
      if (!"PART_OF".equals(claim.path("kind").asText())) continue;
      held.addObject().put("taskRef", t.ref).put("pointer", pointer).put("responseSha256", t.responseSha)
          .put("partRef", text(r, "objectRef")).put("wholeRef", claim.path("otherObjectRef").asText())
          .put("reasonCode", text(r, "reasonCode")).put("adoptionState", "REJECTED_ORIGINAL_PROPOSAL");
    }
    ArrayNode questions = result.putArray("unresolvedSlots"); Set<String> questionIds = new HashSet<>();
    for (JsonNode q : array(input, "questions")) {
      requireFields(asObject(q), Set.of("slotRef", "members", "scopeRef", "applicabilityRefs", "priorClaimRefs", "materialRefs"));
      String slot = text(q, "slotRef"); ArrayNode members = strings(q, "members");
      if (!questionIds.add(slot) || members.size() != 2 || members.get(0).equals(members.get(1))) throw invalid("QUESTION_SCOPE");
      for (JsonNode member : members) if (!selected.contains(member.asText())) throw invalid("QUESTION_ENDPOINT");
      for (JsonNode p : array(q, "priorClaimRefs")) {
        Task t = task(tasks, p);
        if (!text(q, "scopeRef").equals(t.scope) || !t.responseSha.equals(text(p, "responseSha256"))
            || t.response.at(text(p, "pointer")).isMissingNode()) throw invalid("QUESTION_SOURCE");
      }
      for (JsonNode ref : strings(q, "materialRefs")) if (!bodies.containsKey(ref.asText())) throw invalid("QUESTION_MATERIAL");
      ObjectNode row = asObject(q).deepCopy(); row.putNull("partRef"); row.putNull("wholeRef");
      row.put("disposition", "NO_REVIEWED_COMPOSITION_DECISION"); questions.add(row);
    }
    return after;
  }

  private static Map<String, Task> readTasks(ObjectNode input, Set<String> selected,
      Map<String, ObjectNode> objects, Map<String, String> bodies, ArrayNode contextEvidence) {
    Map<String, Task> tasks = new LinkedHashMap<>();
    for (JsonNode value : array(input, "tasks")) {
      ObjectNode row = asObject(value);
      requireFields(row, Set.of("taskRef", "requestSha256", "requestUtf8Base64", "responseSha256", "responseUtf8Base64", "rawCaptureSha256", "rawCaptureUtf8Base64"));
      String taskRef = text(row, "taskRef");
      ObjectNode request = transport(row, "request"), response = transport(row, "response"), raw = transport(row, "rawCapture");
      ObjectNode provided = object(request, "input");
      String scope = text(provided, "scopeRef");
      if (!taskRef.equals(text(provided, "taskRef")) || !taskRef.equals(text(response, "taskRef"))
          || !scope.equals(text(response, "scopeRef"))
          || !"ontology-object-boundary-review-v1".equals(text(response, "schemaVersion"))) throw invalid("TASK_SCOPE");
      if (!"ontology-thin-model-call-raw-v1".equals(text(raw, "schemaVersion"))
          || !"COMPLETE".equals(text(raw, "status"))) throw invalid("RAW_STATUS");
      byte[] captured = decode(raw, "capturedUtf8Base64");
      if (!hash(captured).equals(text(raw, "capturedSha256"))
          || raw.path("capturedBytes").asLong(-1) != captured.length
          || raw.path("actualBytes").asLong(-1) != captured.length
          || raw.path("retentionLimitBytes").asLong(-1) != 8L * 1048576
          || captured.length > 8L * 1048576
          || !JSON.parseStrictJson(ImmutableBytes.copyOf(captured)).equals(response)) throw invalid("RAW_RESPONSE");
      Set<String> members = new LinkedHashSet<>();
      for (JsonNode o : array(provided, "objects")) {
        String id = text(o, "objectRef");
        if (!selected.contains(id) || !members.add(id)) throw invalid("TASK_OBJECT_SCOPE");
      }
      Map<String, ObjectNode> evidence = index(array(provided, "evidence"), "ref");
      Set<String> contextOnly = new HashSet<>();
      for (var e : evidence.entrySet()) {
        String body = bodies.get(e.getKey());
        if (body != null && !body.equals(text(e.getValue(), "text"))) throw invalid("SENT_SOURCE_BODY");
        if (body == null) {
          ObjectNode record = e.getValue();
          if ("RAW_MODEL_RECORD".equals(record.path("origin").asText())
              && record.path("priorAnswer").isObject() && !text(record, "taskRef").isBlank()) {
            contextOnly.add(e.getKey());
            contextEvidence.addObject().put("taskRef", taskRef).put("ref", e.getKey())
                .put("origin", "RAW_MODEL_RECORD").put("sourceTaskRef", text(record, "taskRef"))
                .put("state", "RETAINED_HISTORICAL_CONTEXT_NOT_ADOPTED_AS_PROOF");
          } else {
            String id = record.path("objectRef").asText();
            if (!selected.contains(id) || !"FORMAL_CATALOG_VIEW".equals(record.path("origin").asText())
                || !record.path("definition").isObject()) throw invalid("UNREGISTERED_EVIDENCE");
            JsonNode definition = record.path("definition"), current = objects.get(id);
            if (!id.equals(definition.path("id").asText())) throw invalid("DEFINITION_IDENTITY");
            for (String field : List.of("name", "meaning", "identity"))
              if (definition.has(field) && !definition.get(field).equals(current.path(field)))
                throw invalid("DEFINITION_CORE_PREIMAGE");
          }
        }
      }
      Map<String, ObjectNode> conditions = index(array(provided, "conditionClaims"), "ref");
      if (tasks.putIfAbsent(taskRef, new Task(taskRef, scope, text(row, "responseSha256"),
          text(row, "rawCaptureSha256"), text(row, "requestSha256"), response, members, evidence, conditions, contextOnly)) != null)
        throw invalid("DUPLICATE_TASK");
    }
    return tasks;
  }

  private static Map<String, String> sourceBodies(ObjectNode input, VerifiedSourceTextSet sources) {
    Map<String, VerifiedSourceTextDocument> docs = new HashMap<>();
    for (var doc : sources.documents()) if (docs.putIfAbsent(doc.path(), doc) != null) throw invalid("DUPLICATE_SOURCE_PATH");
    Map<String, String> bodies = new LinkedHashMap<>();
    for (JsonNode value : array(input, "sourceUnits")) {
      requireFields(asObject(value), Set.of("id", "relativePath", "sourceSha256", "lineStart", "lineEnd", "bodySha256"));
      String id = text(value, "id"); var doc = docs.get(text(value, "relativePath"));
      if (doc == null || !doc.sha256().value().equals(text(value, "sourceSha256"))) throw invalid("SOURCE_UNIT_BASIS");
      String original = new String(doc.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      String[] lines = original.split("\n", -1);
      if (!value.path("lineStart").isIntegralNumber() || !value.path("lineEnd").isIntegralNumber()) throw invalid("SOURCE_LINE_RANGE");
      int start = value.path("lineStart").intValue(), end = value.path("lineEnd").intValue();
      if (start < 1 || end < start || end > lines.length) throw invalid("SOURCE_LINE_RANGE");
      String body = String.join("\n", Arrays.copyOfRange(lines, start - 1, end));
      String expected = text(value, "bodySha256");
      if (!hash(body.getBytes(StandardCharsets.UTF_8)).equals(expected)) {
        if (end >= lines.length || !hash((body + "\n").getBytes(StandardCharsets.UTF_8)).equals(expected))
          throw invalid("SOURCE_UNIT_RANGE_SHA");
        body += "\n";
      }
      if (bodies.putIfAbsent(id, body) != null) throw invalid("DUPLICATE_SOURCE_UNIT");
    }
    return bodies;
  }

  private static Set<String> cycles(java.util.Collection<ObjectNode> facts) {
    Map<String, List<ObjectNode>> scopes = new LinkedHashMap<>();
    for (ObjectNode f : facts) {
      String scope = f.path("scopeRef").asText() + ":" + hash(f.path("applicabilityRefs"));
      scopes.computeIfAbsent(scope, k -> new ArrayList<>()).add(f);
    }
    Set<String> result = new HashSet<>();
    for (var group : scopes.values()) for (ObjectNode start : group)
      visit(start.path("partRef").asText(), group, new LinkedHashSet<>(), new ArrayList<>(), result);
    return result;
  }
  private static void visit(String node, List<ObjectNode> group, Set<String> visited,
      List<ObjectNode> path, Set<String> conflicts) {
    if (!visited.add(node)) {
      int start = 0; while (start < path.size() && !node.equals(path.get(start).path("partRef").asText())) start++;
      for (int i = start; i < path.size(); i++) conflicts.add(path.get(i).path("slotRef").asText());
      return;
    }
    for (ObjectNode f : group) if (node.equals(f.path("partRef").asText())) {
      path.add(f); visit(f.path("wholeRef").asText(), group, visited, path, conflicts); path.remove(path.size() - 1);
    }
    visited.remove(node);
  }
  private static boolean rejectedAt(ArrayNode rejected, String task, String pointer) {
    for (JsonNode r : rejected) if (task.equals(r.path("taskRef").asText())) {
      String p = r.path("pointer").asText(); if (pointer.equals(p) || pointer.startsWith(p + "/")) return true;
    }
    return false;
  }
  private record Task(String ref, String scope, String responseSha, String rawSha, String requestSha,
      ObjectNode response, Set<String> members, Map<String, ObjectNode> evidence, Map<String, ObjectNode> conditions,
      Set<String> contextOnly) {}
  private static Task task(Map<String, Task> tasks, JsonNode row) {
    Task t = tasks.get(text(row, "taskRef")); if (t == null) throw invalid("TASK_REFERENCE"); return t;
  }

  public static final String SHARED_SOURCE_OBJECT_GROUP_REVIEW = "ontology-object-group-review-with-shared-source";

  /** Derives one operator-confirmed query entry from an already authenticated catalog. */
  public static ObjectNode inspectObjectGroup(ArtifactView catalog, ObjectNode review, String reviewSha,
      String requestedRef) {
    return inspectObjectGroup(catalog, review, reviewSha, requestedRef, null);
  }

  public static ObjectNode inspectObjectGroup(ArtifactView catalog, ObjectNode review, String reviewSha,
      String requestedRef, VerifiedNativeReviews verified) {
    requireFields(review, Set.of("schemaVersion", "runId", "catalogSha256", "decision", "members", "evidence"));
    String catalogSha = catalog.immutableReference().sha256().value();
    String runId = catalog.runId().value();
    String reviewSchema = text(review, "schemaVersion");
    boolean sharedSource = SHARED_SOURCE_OBJECT_GROUP_REVIEW.equals(reviewSchema);
    if (catalog.businessOutputArtifactKey() != BusinessOutputArtifactKey.ONTOLOGY_CATALOG
        || !OntologyNativeReadingHandoff.publicationSchema("catalog", true).equals(catalog.schemaVersion())
        || !("ontology-object-group-review".equals(reviewSchema) || sharedSource)
        || !runId.equals(text(review, "runId")) || !catalogSha.equals(text(review, "catalogSha256"))) {
      throw invalid("OBJECT_GROUP_CATALOG_MISMATCH");
    }
    ObjectNode decision = object(review, "decision");
    requireFields(decision, Set.of("outcome", "scope", "reviewerRef", "approvalRef", "confirmedAt"));
    if (!"SAME".equals(text(decision, "outcome"))
        || !"MASTER_RECORD_DEFINITION".equals(text(decision, "scope"))
        || !text(decision, "reviewerRef").matches("[a-zA-Z0-9][a-zA-Z0-9._:-]{0,127}")
        || !text(decision, "approvalRef").matches("[a-zA-Z0-9][a-zA-Z0-9._:-]{0,127}")) {
      throw invalid("OBJECT_GROUP_DECISION_INVALID");
    }
    java.time.Instant.parse(text(decision, "confirmedAt"));

    ObjectNode root = asObject(JSON.parseCanonical(ImmutableBytes.copyOf(
        catalog.contentUtf8().getBytes(StandardCharsets.UTF_8))));
    ObjectNode view = object(root, "derivedView");
    ObjectNode effective = object(view, "effectiveCatalog");
    var objects = index(array(effective, "objects"), "id");
    var relations = index(array(effective, "relations"), "id");
    var origins = index(array(view, "origins"), "recordRef");
    var tasks = index(array(view, "tasks"), "taskRef");
    ArrayNode declarations = array(review, "members");
    if (declarations.size() != 2) throw invalid("OBJECT_GROUP_MEMBER_COUNT");
    String first = requireObjectGroupOrigin(declarations.get(0), objects, origins, "entities");
    String second = requireObjectGroupOrigin(declarations.get(1), objects, origins, "entities");
    if (first.equals(second)) throw invalid("OBJECT_GROUP_DUPLICATE_MEMBER");
    List<String> members = java.util.stream.Stream.of(first, second).sorted().toList();
    Set<String> membership = Set.copyOf(members);
    String witnessRef = null;
    ObjectNode sharedEvidence = null;
    if (sharedSource) {
      sharedEvidence = sharedObjectGroupEvidence(root, object(review, "evidence"), membership, objects, relations, origins, verified);
    } else {
      witnessRef = requireObjectGroupOrigin(review.get("evidence"), relations, origins, "relations");
      ObjectNode witness = relations.get(witnessRef);
      String from = text(witness, "fromRef"), to = text(witness, "toRef");
      if (from.equals(to) || !membership.contains(from) || !membership.contains(to)
          || !object(origins.get(from), "nativeRef").equals(witness.path("fromEntityRef"))
          || !object(origins.get(to), "nativeRef").equals(witness.path("toEntityRef"))) {
        throw invalid("OBJECT_GROUP_EVIDENCE_PARTICIPANTS_DIFFER");
      }
    }

    ObjectNode identity = N.objectNode().put("domain", "ontology-object-group")
        .put("runId", runId).put("catalogSha256", catalogSha).put("scope", text(decision, "scope"));
    ArrayNode addresses = identity.putArray("members");
    members.forEach(ref -> addresses.add(origins.get(ref)));
    String group = "ontology-object-group:" + hash(identity);
    String lookup = requestedRef == null ? group : requestedRef;
    boolean grouped = group.equals(lookup) || membership.contains(lookup);
    if (!grouped && !objects.containsKey(lookup)) throw invalid("OBJECT_GROUP_UNKNOWN_OBJECT_REF");
    Set<String> selected = grouped ? membership : Set.of(lookup);

    ObjectNode result = N.objectNode().put("schemaVersion",
        sharedSource ? "ontology-object-group-query-with-shared-source" : "ontology-object-group-query")
        .put("runId", runId).put("catalogSha256", catalogSha).put("reviewSha256", reviewSha);
    result.set("decision", decision.deepCopy());
    result.set("sourceBasis", object(root, "sourceBasis").deepCopy());
    result.put("objectCount", objects.size()).put("relationCount", relations.size())
        .put("entryCount", objects.size() - 1);
    ArrayNode entries = result.putArray("entries");
    for (String ref : objects.keySet()) {
      if (!membership.contains(ref)) entries.addObject().put("entryRef", ref).putArray("memberRefs").add(ref);
    }
    ArrayNode groupedEntry = entries.addObject().put("entryRef", group).putArray("memberRefs");
    members.forEach(groupedEntry::add);
    ObjectNode selection = result.putObject("selection").put("entryRef", grouped ? group : lookup);
    ArrayNode definitions = selection.putArray("members");
    (grouped ? members : List.of(lookup)).forEach(ref ->
        definitions.add(objectGroupRecord(ref, objects.get(ref), origins, tasks)));
    if (grouped && sharedEvidence != null) selection.set("identityEvidence", sharedEvidence);
    ArrayNode connected = selection.putArray("relations");
    for (var entry : relations.entrySet()) {
      ObjectNode relation = entry.getValue();
      if (selected.contains(relation.path("fromRef").asText()) || selected.contains(relation.path("toRef").asText())) {
        ObjectNode record = objectGroupRecord(entry.getKey(), relation, origins, tasks);
        if (grouped && entry.getKey().equals(witnessRef)) selection.set("identityEvidence", record);
        else connected.add(record);
      }
    }
    OntologyCatalogPublisher.requireCurrentPublicSafety(result, "");
    return result;
  }

  private static ObjectNode sharedObjectGroupEvidence(ObjectNode catalog, ObjectNode evidence, Set<String> membership,
      Map<String, ObjectNode> objects, Map<String, ObjectNode> relations, Map<String, ObjectNode> origins,
      VerifiedNativeReviews verified) {
    if (verified == null || !verified.issueGuided()) throw invalid("OBJECT_GROUP_SOURCE_AUTHORITY_REQUIRED");
    ObjectNode binding = object(catalog, "nativeReviewBinding").deepCopy();
    binding.remove("privateInputRef");
    if (!binding.equals(verified.binding)) throw invalid("OBJECT_GROUP_SOURCE_AUTHORITY_REQUIRED");
    requireFields(evidence, Set.of("relations", "sharedSourceRef", "bodySha256", "quoteSha256", "quoteRangeInFile"));
    ArrayNode witnesses = array(evidence, "relations");
    if (witnesses.size() != membership.size()) throw invalid("OBJECT_GROUP_EVIDENCE_PARTICIPANTS_DIFFER");

    var byMember = new java.util.TreeMap<String, ObjectNode>();
    Set<String> startingObjects = new HashSet<>(), witnessRefs = new HashSet<>();
    ObjectNode common = null;
    for (JsonNode value : witnesses) {
      ObjectNode declaration = asObject(value);
      requireFields(declaration, Set.of("memberRef", "relation", "citationPointer"));
      String member = text(declaration, "memberRef");
      String ref = requireObjectGroupOrigin(declaration.path("relation"), relations, origins, "relations");
      ObjectNode relation = relations.get(ref);
      String from = text(relation, "fromRef"), to = text(relation, "toRef");
      if (!member.equals(to) || !membership.contains(member) || membership.contains(from) || !objects.containsKey(from)
          || !startingObjects.add(from) || !witnessRefs.add(ref) || byMember.putIfAbsent(member, declaration) != null
          || !object(origins.get(from), "nativeRef").equals(relation.path("fromEntityRef"))
          || !object(origins.get(to), "nativeRef").equals(relation.path("toEntityRef")))
        throw invalid("OBJECT_GROUP_EVIDENCE_PARTICIPANTS_DIFFER");
      ObjectNode resolved = verified.handoff.resolveOriginalRelationCitation(origins.get(ref),
          text(declaration, "citationPointer"), relation);
      if (common != null && !common.equals(resolved)) throw invalid("OBJECT_GROUP_SHARED_SOURCE_MISMATCH");
      common = resolved;
    }
    if (common == null) throw invalid("OBJECT_GROUP_SHARED_SOURCE_MISMATCH");
    for (String field : List.of("sharedSourceRef", "bodySha256", "quoteSha256", "quoteRangeInFile"))
      if (!common.path(field).equals(evidence.path(field))) throw invalid("OBJECT_GROUP_SHARED_SOURCE_DRIFT");
    ArrayNode checked = common.putArray("relations");
    byMember.values().forEach(declaration -> checked.add(declaration.deepCopy()));
    return common;
  }

  private static String requireObjectGroupOrigin(JsonNode declaration, Map<String, ObjectNode> records,
      Map<String, ObjectNode> origins, String category) {
    ObjectNode value = asObject(declaration);
    String ref = text(value, "recordRef");
    if (!records.containsKey(ref) || !value.equals(origins.get(ref))
        || !category.equals(text(object(value, "nativeRef"), "category"))) {
      throw invalid("OBJECT_GROUP_ORIGIN_MISMATCH");
    }
    return ref;
  }

  private static ObjectNode objectGroupRecord(String ref, ObjectNode definition,
      Map<String, ObjectNode> origins, Map<String, ObjectNode> tasks) {
    ObjectNode origin = asObject(origins.get(ref));
    String taskRef = text(object(origin, "nativeRef"), "taskRef");
    ObjectNode task = asObject(tasks.get(taskRef));
    ObjectNode result = N.objectNode();
    result.set("definition", definition.deepCopy());
    result.set("origin", origin.deepCopy());
    result.putObject("answerRef").put("taskRef", taskRef)
        .put("responseFingerprint", text(task, "responseFingerprint"))
        .put("originCheckpointRef", text(task, "originCheckpointRef"));
    result.set("businessUses", array(object(task, "readingContext"), "businessUses").deepCopy());
    return result;
  }
  private static ObjectNode transport(ObjectNode row, String prefix) {
    byte[] b = decode(row, prefix + "Utf8Base64");
    if (!hash(b).equals(text(row, prefix + "Sha256"))) throw invalid("TRANSPORT_SHA");
    JsonNode n = JSON.parseStrictJson(ImmutableBytes.copyOf(b)); return asObject(n);
  }
  private static byte[] decode(JsonNode n, String field) {
    String encoded = text(n, field); if (encoded.length() > 24 * 1048576) throw invalid("TRANSPORT_SIZE");
    try { return Base64.getDecoder().decode(encoded); } catch (IllegalArgumentException e) { throw invalid("BASE64"); }
  }
  private static Map<String, ObjectNode> index(ArrayNode rows, String... keys) {
    Map<String, ObjectNode> map = new LinkedHashMap<>();
    for (JsonNode r : rows) {
      ObjectNode o = asObject(r); String key = null;
      for (String field : keys) if (o.path(field).isTextual() && !o.path(field).asText().isBlank()) { key = o.path(field).asText(); break; }
      if (key == null || map.putIfAbsent(key, o) != null) throw invalid("DUPLICATE_OR_MISSING_KEY");
    }
    return map;
  }
  private static ArrayNode strings(JsonNode n, String f) {
    ArrayNode a = array(n, f); for (JsonNode s : a) if (!s.isTextual() || s.asText().isBlank()) throw invalid("STRING_ARRAY"); return a;
  }
  private static ObjectNode object(JsonNode n, String f) { return asObject(n.path(f)); }
  private static ObjectNode asObject(JsonNode n) { if (!(n instanceof ObjectNode o)) throw invalid("OBJECT"); return o; }
  private static ArrayNode array(JsonNode n, String f) { if (!(n.path(f) instanceof ArrayNode a)) throw invalid("ARRAY:" + f); return a; }
  private static String text(JsonNode n, String f) { if (!n.path(f).isTextual() || n.path(f).asText().isBlank()) throw invalid("TEXT:" + f); return n.path(f).textValue(); }
  private static String name(ObjectNode o) { return text(o, "name"); }
  private static void requireFields(ObjectNode n, Set<String> fields) {
    Set<String> actual = new HashSet<>(); n.fieldNames().forEachRemaining(actual::add); if (!actual.equals(fields)) throw invalid("FIELDS");
  }
  /** Called only after consuming the Reader's exact run/output/catalog capability. */
  private static void requireCurrentPublishedBinding(ObjectNode evidenceBinding,ObjectNode publishedBinding,
      ArtifactReference publicationConfiguration) {
    ObjectNode expected=evidenceBinding.deepCopy();expected.set("privateInputRef",OntologyPublicationSupport.metadataNode(publicationConfiguration));
    if(!expected.equals(publishedBinding))throw invalid("NATIVE_CURRENT_PUBLISHED_BINDING_DIFFERS");
  }
  static String hash(JsonNode n) { return hash(JSON.encodeCanonical(n).copyToByteArray()); }
  static String hash(byte[] b) {
    try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)); }
    catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
  }
  private static IllegalArgumentException invalid(String reason) {
    return new IllegalArgumentException("REVIEWED_COMPOSITION_INVALID:" + reason);
  }
}
