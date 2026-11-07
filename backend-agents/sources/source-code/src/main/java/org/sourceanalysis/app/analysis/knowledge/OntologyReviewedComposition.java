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
import java.util.Set;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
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
    var artifact = reader.read(currentRef.address().runId(), currentOutput,
        BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 32 * 1048576);
    ObjectNode current = asObject(JSON.parseCanonical(ImmutableBytes.copyOf(artifact.contentUtf8().getBytes(StandardCharsets.UTF_8))));
    if (!currentSha.equals(artifact.immutableReference().sha256().value())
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
    return new VerifiedScopedRelations(current,projected,input,original,artifact.immutableReference(),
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

  /** Reopens native evidence and verifies its completed shared-budget reservations. */
  public static VerifiedScopedRelations openNativeScopedReadings(OntologyArtifactReader reader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ObjectNode input, VerifiedSourceTextSet sources,
      String expectedBaseSha, PrivateModelJobResultStore store, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding sharedBudget) {
    // v3 needs frozen-scope and observation replay before it can be published.
    if ("ontology-scoped-reading-input-v3".equals(input.path("schemaVersion").asText()))
      throw invalid("LIVE_V3_FROZEN_REPLAY_REQUIRED");
    return openNativeScopedReadingsVerified(reader,baseRun,baseOutput,input,sources,expectedBaseSha,store,evidenceRun,sharedBudget,null);
  }

  /** v3 additionally rebuilds all observations and selected old slots from the frozen execution. */
  public static VerifiedScopedRelations openNativeScopedReadingsV3(OntologyArtifactReader reader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ObjectNode input, VerifiedSourceTextSet sources,
      String expectedBaseSha, PrivateModelJobResultStore store, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding sharedBudget, ObjectNode frozenLive,
      ObjectNode report, int maxNewStarts) {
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
    return openNativeScopedReadingsVerified(reader,baseRun,baseOutput,input,sources,expectedBaseSha,store,evidenceRun,sharedBudget,frozenLive);
  }

  private static VerifiedScopedRelations openNativeScopedReadingsVerified(OntologyArtifactReader reader,
      AnalysisRunId baseRun, AnalysisRunOutput baseOutput, ObjectNode input, VerifiedSourceTextSet sources,
      String expectedBaseSha, PrivateModelJobResultStore store, AnalysisRunId evidenceRun,
      PrivateModelJobResultStore.ReadingBudgetBinding sharedBudget, ObjectNode frozenLive) {
    if (reader == null || baseRun == null || baseOutput == null || baseOutput.ontologyOutput() == null
        || store == null || evidenceRun == null || sharedBudget == null || !store.isBoundTo(evidenceRun, "ontology-refinement")
        || !sources.snapshotId().equals(baseOutput.selectedSourceBasis().snapshotId().value())
        || !sharedBudget.sourceBasisSha256().equals(hash(OntologyRuntimeCodec.encodeSelectedSourceBasis(baseOutput.selectedSourceBasis()))))
      throw invalid("AUTHENTICATED_BASE_REQUIRED");
    var saved = reader.read(baseRun, baseOutput, BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 32 * 1048576);
    if (!expectedBaseSha.equals(saved.immutableReference().sha256().value())) throw invalid("BASE_CATALOG_SHA");
    ObjectNode catalog = asObject(JSON.parseCanonical(ImmutableBytes.copyOf(saved.contentUtf8().getBytes(StandardCharsets.UTF_8))));
    if (!object(catalog, "sourceBasis").equals(OntologyPublicationSupport.metadataNode(baseOutput.selectedSourceBasis()))) throw invalid("BASE_SOURCE_BASIS");
    if (frozenLive != null && !freezeLiveReplacementWitnesses(catalog,object(frozenLive,"scopeDeclaration"))
        .equals(frozenLive.path("replacementWitnesses"))) throw invalid("LIVE_REPLACEMENT_WITNESS_DRIFT");
    LiveExecution execution = authenticateLiveExecution(store, evidenceRun, sharedBudget, input);
    for (JsonNode session : array(input, "sessions")) for (JsonNode row : array(session, "readings")) {
      String key = text(row.path("outcome"), "taskKey");
      if (!row.equals(authenticateNativeReading(store, evidenceRun, key))) throw invalid("LIVE_STORE_DRIFT");
    }
    ObjectNode view = projectNativeScopedReadings(object(catalog, "derivedView"), input, sources);
    return new VerifiedScopedRelations(catalog, view, input, baseOutput.ontologyOutput(), saved.immutableReference(),
        List.of(sources.capabilityProfileRef(), sources.sourceInventoryRef(), sources.verifiedSnapshotRef()), null, execution);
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
    if (!sources.snapshotId().equals(text(actual,"sourceBasis")) || !"ontology-raw-capture-v1".equals(text(raw,"schemaVersion")) || !"COMPLETE".equals(text(raw,"status"))
        || !"COMPLETE".equals(text(metadata,"rawCaptureStatus")) || !"COMPLETE".equals(text(object(outcome,"rawResponse"),"status"))
        || raw.path("actualBytes").asLong(-1)!=rawBytes.length || outcome.path("rawResponse").path("actualBytes").asLong(-1)!=rawBytes.length
        || raw.path("retentionLimitBytes").asLong(-1)!=8L*1048576 || outcome.path("rawResponse").path("retentionLimitBytes").asLong(-1)!=8L*1048576) throw invalid("LIVE_RAW_CAPTURE");
    ObjectNode response = OntologyRefinementMaterial.parseScopedLive(prepared, ImmutableBytes.copyOf(rawBytes));
    if (!response.equals(object(outcome,"response"))) throw invalid("LIVE_RAW_RESPONSE_DRIFT");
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
      if("NEW_STATEMENT".equals(item.path("mode").asText()) && "RECORD_FIELD".equals(item.path("statement").path("kind").asText()))continue;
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
          if(problem==null && (owner==null || !Set.of("ASSOCIATION","PART_WHOLE").contains(owner.path("kind").asText()))) { problem="OWNER_RELATION_NOT_ACCEPTED"; deferred=true; }
          if(problem==null && !scope.equals(owner.path("scopeRef").asText())) { problem="OWNER_SCOPE_MISMATCH"; deferred=true; }
          if(problem==null && !liveTargetLinked(selected.get(target),target,owner.path("fromRef").asText(),owner.path("toRef").asText())) { problem="TARGET_SCOPE_LINKAGE_MISSING"; deferred=true; }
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
    var saved=reader.read(baseRun,baseOutput,BusinessOutputArtifactKey.ONTOLOGY_CATALOG,32*1048576);
    if(!expectedBaseSha.equals(saved.immutableReference().sha256().value()))throw invalid("BASE_CATALOG_SHA");
    ObjectNode catalog=asObject(JSON.parseCanonical(ImmutableBytes.copyOf(saved.contentUtf8().getBytes(StandardCharsets.UTF_8))));
    if(!object(catalog,"sourceBasis").equals(OntologyPublicationSupport.metadataNode(baseOutput.selectedSourceBasis())))throw invalid("BASE_SOURCE_BASIS");
    ObjectNode view=projectSavedRepairs(object(catalog,"derivedView"),input,sources,jobs);
    return new VerifiedScopedRelations(catalog,view,input,baseOutput.ontologyOutput(),saved.immutableReference(),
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
    private final ObjectNode catalog, view, input;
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
      this.catalog=catalog;this.view=view;this.input=input.deepCopy();this.original=original;this.base=base;this.sources=List.copyOf(sources);
      this.reviewJobs=reviewJobs==null?null:reviewJobs.deepCopy(); this.liveExecution=liveExecution;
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
      return new VerifiedScopedRelations(catalog, view, input, original, base, sources,
          reviewJobs, liveExecution, true);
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
    public ObjectNode publishedScope() { return object(catalog, "scope").deepCopy(); }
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
    var saved = reader.read(baseRun, baseOutput, BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 32 * 1048576);
    if (!expectedBaseSha.equals(saved.immutableReference().sha256().value())) throw invalid("BASE_CATALOG_SHA");
    ObjectNode catalog = asObject(JSON.parseCanonical(ImmutableBytes.copyOf(saved.contentUtf8().getBytes(StandardCharsets.UTF_8))));
    if (!object(catalog, "sourceBasis").equals(OntologyPublicationSupport.metadataNode(baseOutput.selectedSourceBasis())))
      throw invalid("BASE_SOURCE_BASIS");
    ObjectNode view = projectScopedRelations(object(catalog, "derivedView"), input, sources, expectedReviewer);
    return new VerifiedScopedRelations(catalog, view, input, baseOutput.ontologyOutput(), saved.immutableReference(),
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
    private final ObjectNode catalog, view, input;
    private final OntologyRunOutput original;
    private final ArtifactReference baseArtifact;
    private final List<ArtifactReference> sourceRefs;
    private final String inputHash, viewHash;
    private Verified(ObjectNode catalog, ObjectNode view, ObjectNode input,
        OntologyRunOutput original, ArtifactReference baseArtifact, List<ArtifactReference> sourceRefs) {
      this.catalog = catalog; this.view = view; this.input = input.deepCopy();
      this.original = original; this.baseArtifact = baseArtifact; this.sourceRefs = List.copyOf(sourceRefs);
      this.inputHash = hash(this.input); this.viewHash = hash(view);
    }
    public ObjectNode derivedView() { return view.deepCopy(); }
    public OntologyRunOutput originalOutput() { return original; }
    public SelectedSourceBasis sourceBasis() { return original.sourceBasis(); }
    public ModulePublicationReference baseCheckpoint() { return original.catalogCheckpoint(); }
    public ModulePublicationReference handoffCheckpoint() {
      return OntologyPublicationSupport.metadataModuleReference(object(catalog, "handoffCheckpoint"));
    }
    public ObjectNode publishedScope() { return object(catalog, "scope").deepCopy(); }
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
    var saved = reader.read(baseRun, baseOutput, BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 32 * 1048576);
    if (!expectedBaseCatalogSha256.equals(saved.immutableReference().sha256().value())) throw invalid("BASE_CATALOG_SHA");
    ObjectNode catalog = asObject(JSON.parseCanonical(ImmutableBytes.copyOf(saved.contentUtf8().getBytes(StandardCharsets.UTF_8))));
    if (!object(catalog, "sourceBasis").equals(OntologyPublicationSupport.metadataNode(baseOutput.selectedSourceBasis())))
      throw invalid("BASE_SOURCE_BASIS");
    ObjectNode view = project(object(catalog, "derivedView"), input, sources, expectedReviewer);
    return new Verified(catalog, view, input, baseOutput.ontologyOutput(), saved.immutableReference(),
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
  static String hash(JsonNode n) { return hash(JSON.encodeCanonical(n).copyToByteArray()); }
  static String hash(byte[] b) {
    try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)); }
    catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
  }
  private static IllegalArgumentException invalid(String reason) {
    return new IllegalArgumentException("REVIEWED_COMPOSITION_INVALID:" + reason);
  }
}
