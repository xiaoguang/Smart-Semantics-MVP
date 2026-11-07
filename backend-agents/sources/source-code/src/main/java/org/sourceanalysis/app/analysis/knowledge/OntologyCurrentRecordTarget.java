package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.core.filter.FilteringParserDelegate;
import com.fasterxml.jackson.core.filter.JsonPointerBasedFilter;
import com.fasterxml.jackson.core.filter.TokenFilter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Saved old execution -> complete retained native -> finite v24 current target authentication. */
public final class OntologyCurrentRecordTarget {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonFactory FACTORY = JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
  private static final ObjectMapper MAPPER = new ObjectMapper(FACTORY);
  private static final String DEPENDENCIES = "/semanticState/currentProjection/protectedDependencies";
  private static final List<String> DIRECT = List.of("from", "to", "documentRef", "parentRef", "ownerRef", "contentParent");
  private OntologyCurrentRecordTarget() {}

  /** Untrusted explicit old-policy/journal inputs; construction grants no authority. */
  public record RecordedPatch(String policyFileName, ImmutableBytes policyBytes,
      OntologyRecordCorrectionPolicy policy, OntologyRecordCorrectionLoop.VerifiedByTargetOriginal original,
      int round, OntologyRecordCorrectionPolicy.HistoricalAttempt attempt, PrivateModelJobResultStore journal) {}

  public record RecordedAttempt(int round, String policyFileName, String policySha256, String runId,
      String taskKey, String inputFingerprint, String outcomeSha256, String rawSha256, boolean structureValid) {}

  public static final class VerifiedRecordedHistory {
    private final List<RecordedPatch> rows;
    private final List<RecordedAttempt> attempts;
    private final VerifiedSourceTextSet sources;
    private final String stableIdentity;
    private VerifiedRecordedHistory(List<RecordedPatch> rows, List<RecordedAttempt> attempts, VerifiedSourceTextSet sources) {
      this.rows = List.copyOf(rows); this.attempts = List.copyOf(attempts); this.sources = sources;
      stableIdentity = rows.get(0).policy().targets().get(0).stableIdentity();
    }
    public String stableIdentity() { return stableIdentity; }
    public List<RecordedAttempt> recordedAttempts() { return attempts; }
    public String originalAddress() { return rows.get(0).original().boundedOriginalAddress(); }
    /** Requires the exact source values already used to authenticate this history, not DTO authority. */
    public void requireCurrentSources(VerifiedSourceTextSet sources) {
      require(this.sources.equals(sources), "current sources differ from authenticated historical sources");
    }
  }

  /** A path into authenticated saved payload bytes, not a self-issued verified witness. */
  public record SourceWitness(ModulePublicationReference checkpoint, String fileName, int rowIndex,
      String pointer, String sha256) {
    public SourceWitness {
      Objects.requireNonNull(checkpoint);
      require(Set.of(OntologyCatalogPublisher.CATALOG_FILE, OntologyCatalogPublisher.REFINEMENT_FILE,
          OntologyCatalogPublisher.SOURCE_MAP_FILE).contains(fileName), "witness file unsupported");
      require(pointer != null && pointer.startsWith("/") && sha256 != null && sha256.matches("[a-f0-9]{64}"), "witness pointer/hash invalid");
      require(fileName.endsWith(".jsonl") ? rowIndex == 1 : rowIndex == -1, "witness row profile unsupported");
    }
  }

  public record ForwardWitnesses(SourceWitness currentBaseLink, SourceWitness previousBaseLink,
      SourceWitness adoptedHandoffLink, List<SourceWitness> endpointDecisions,
      List<SourceWitness> targetDefinitions, SourceWitness operationFact) {
    public ForwardWitnesses { endpointDecisions = List.copyOf(endpointDecisions); targetDefinitions = List.copyOf(targetDefinitions); }
  }

  /** Contains one owned current public view tree; large getters copy only on demand. */
  public static final class VerifiedCurrentEditTarget {
    private final String stableIdentity, retainedHash, fullHash, publicHash;
    private final ModulePublicationReference currentCheckpoint, handoffCheckpoint;
    private final SelectedSourceBasis basis;
    private final OntologyRunOutput original;
    private final ObjectNode scope, full, publicRecord, view, dependencies, snapshot, reads;
    private final List<RecordedAttempt> attempts;
    private final VerifiedRecordedHistory history;
    private final String retainedPath;
    private final ArrayNode projectionWitnesses;
    private VerifiedCurrentEditTarget(VerifiedRecordedHistory history, ModulePublicationReference current,
        OntologyBoundedSemanticHandoff.Result handoff, ObjectNode view, Forward forward, String retainedHash, ObjectNode reads, List<SourceWitness> witnesses) {
      stableIdentity = history.stableIdentity; currentCheckpoint = current; handoffCheckpoint = handoff.checkpoint();
      basis = handoff.basis(); original = handoff.original(); scope = handoff.scope().deepCopy();
      full = forward.full().deepCopy(); publicRecord = forward.publicRecord().deepCopy(); this.view = view;
      dependencies = forward.dependencies().deepCopy(); snapshot = dependencySnapshot(full); this.reads = reads.deepCopy();
      this.retainedHash = retainedHash; fullHash = hash(full); publicHash = hash(publicRecord); attempts = history.attempts;
      this.history = history; retainedPath = handoff.selectedProtectedRecordPath();
      projectionWitnesses = JsonNodeFactory.instance.arrayNode(); Set<String> identities = new HashSet<>();
      for(SourceWitness witness:witnesses) {
        ObjectNode declared=projectionWitness(witness,retainedHash,fullHash);
        require(identities.add(hash(declared)),"projection input witness duplicated");projectionWitnesses.add(declared);
      }
      require(projectionWitnesses.size()==9,"exact nine current projection input witnesses required");
    }
    public String stableIdentity() { return stableIdentity; }
    public ModulePublicationReference currentCheckpoint() { return currentCheckpoint; }
    public ModulePublicationReference handoffCheckpoint() { return handoffCheckpoint; }
    public SelectedSourceBasis sourceBasis() { return basis; }
    public ObjectNode publishedScope() { return scope.deepCopy(); }
    public OntologyRunOutput originalOutput() { return original; }
    public ObjectNode fullCurrentBefore() { return full.deepCopy(); }
    public ObjectNode publicCurrentBefore() { return publicRecord.deepCopy(); }
    public ObjectNode derivedView() { return view.deepCopy(); }
    public ObjectNode limitedDependencies() { return dependencies.deepCopy(); }
    public ObjectNode readCounts() { return reads.deepCopy(); }
    public String retainedNativeSha256() { return retainedHash; }
    public String fullCurrentSha256() { return fullHash; }
    public String publicCurrentSha256() { return publicHash; }
    public List<RecordedAttempt> recordedAttempts() { return attempts; }
    /** Compares all source metadata and complete immutable document bytes without another stored copy. */
    public void requireCurrentSources(VerifiedSourceTextSet sources) { history.requireCurrentSources(sources); }
    /** Exact v5 claims for already authenticated inputs; each participates in the same projection. */
    public ArrayNode projectionInputWitnesses() { return projectionWitnesses.deepCopy(); }
    public boolean supportsCarryForward(ObjectNode after) {
      try { return same(snapshot, dependencySnapshot(after)); } catch (IllegalArgumentException unsupported) { return false; }
    }
    public void requireUnchangedProjectionDependencies(ObjectNode after) {
      require(supportsCarryForward(after), "current projection dependencies changed; preserve candidate without adoption");
    }
    public void requireCurrentPolicy(OntologyRecordCorrectionPolicy.CurrentPolicy policy) {
      Objects.requireNonNull(policy);var anchor=policy.originAnchor();var actual=history.rows.get(0).policy().targets().get(0);
      require(stableIdentity.equals(anchor.stableIdentity()) && policy.sourceBasisKey().equals(OntologyPublicationSupport.sourceKeyFor(basis))
          && actual.originalTaskKey().equals(anchor.originalTaskKey()) && actual.category().equals(anchor.category())
          && Objects.equals(actual.recordKey(),anchor.recordKey()) && Objects.equals(actual.recordPath(),anchor.recordPath())
          && actual.originalPreimageSha256().equals(anchor.originalPreimageSha256())
          && same(anchor.originalBuildReceipt(),history.rows.get(0).policy().protectedV4Wire().at("/targets/0/originalBuildReceipt")),"current policy original anchor differs");
      var baseline=policy.currentBaseline();var nativeRef=baseline.retainedNativeBefore();var viewRef=baseline.viewBefore();
      require(handoffCheckpoint.equals(nativeRef.checkpoint()) && OntologyCatalogPublisher.CATALOG_FILE.equals(nativeRef.fileName())
          && retainedPath.equals(nativeRef.recordPath()) && retainedHash.equals(nativeRef.recordSha256())
          && currentCheckpoint.equals(viewRef.checkpoint()) && OntologyCatalogPublisher.CATALOG_FILE.equals(viewRef.fileName())
          && viewRef.recordPath().startsWith("/derivedView/effectiveCatalog/relations/")
          && same(publicRecord,view.at(viewRef.recordPath().substring("/derivedView".length()))) && publicHash.equals(viewRef.recordSha256())
          && fullHash.equals(baseline.currentEditBefore().recordSha256()) && same(full,baseline.currentEditBefore().record())
          && "relations".equals(baseline.targetDefinition().category()) && text(full,"id").equals(baseline.targetDefinition().recordId()),"current policy before-image differs");
      require(policy.historicalAttempts().size()==attempts.size(),"current policy history count differs");
      for(int i=0;i<attempts.size();i++) {
        var saved=attempts.get(i);var claimed=policy.historicalAttempts().get(i);
        require(saved.round()==claimed.round() && "ontology-record-correction-policy-v4".equals(claimed.policyVersion())
            && "ontology-refinement-material-v3".equals(claimed.materialVersion()) && "ontology-refinement-response-v3".equals(claimed.responseVersion())
            && saved.policyFileName().equals(claimed.policyReference().fileName()) && saved.policySha256().equals(claimed.policyReference().sha256())
            && saved.runId().equals(claimed.priorRunId()) && saved.taskKey().equals(claimed.taskKey())
            && saved.inputFingerprint().equals(claimed.inputFingerprint()) && saved.outcomeSha256().equals(claimed.outcomeSha256())
            && saved.rawSha256().equals(claimed.rawSha256()),"current policy history differs");
      }
      for(var candidate:policy.permissions().currentObjectCandidates()) {
        ObjectNode saved=unique(view.at("/effectiveCatalog/objects"),candidate.key());
        require(same(saved,candidate.record()) && hash(saved).equals(candidate.recordSha256()),"current object candidate differs");
      }
      Set<String> actualWitnesses=new HashSet<>(), expectedWitnesses=new HashSet<>();
      for(JsonNode witness:projectionWitnesses)expectedWitnesses.add(hash(witness));
      for(var witness:baseline.forwardWitnesses()) {
        ObjectNode wire=JsonNodeFactory.instance.objectNode().put("kind",witness.kind()).put("beforeSha256",witness.beforeSha256()).put("afterSha256",witness.afterSha256());
        var ref=witness.reference();ObjectNode reference=wire.putObject("reference").put("fileName",ref.fileName()).put("recordPath",ref.recordPath()).put("recordSha256",ref.recordSha256());
        reference.set("checkpoint",policyCheckpoint(ref.checkpoint()));
        require(actualWitnesses.add(hash(wire)),"current projection witness duplicated");
      }
      require(actualWitnesses.equals(expectedWitnesses),"current projection input witnesses differ");
    }
  }

  /** Authenticates old records only. A failed terminal execution remains an occupied history item. */
  public static VerifiedRecordedHistory authenticateRecordedHistory(List<RecordedPatch> rows, VerifiedSourceTextSet sources) {
    Objects.requireNonNull(sources); require(rows != null && rows.size() == 2, "exact old two-round profile required");
    List<RecordedAttempt> attempts = new ArrayList<>(); ObjectNode anchor = null; String identity = null;
    for (int index=0; index<rows.size(); index++) {
      RecordedPatch row = Objects.requireNonNull(rows.get(index));
      require(row.round() == index+1 && row.policy() != null && row.original() != null && row.journal() != null && row.attempt() != null
          && row.policyBytes() != null && row.policyFileName() != null && row.policyFileName().matches("[A-Za-z0-9][A-Za-z0-9._-]*\\.json"), "old policy inputs invalid");
      ObjectNode supplied = object(JSON.parseStrictJson(row.policyBytes()));
      require(same(supplied, row.policy().toJson()) && "ontology-record-correction-policy-v4".equals(row.policy().schemaVersion())
          && row.policy().targets().size() == 1, "old policy bytes differ");
      row.original().requirePolicy(row.policy());
      var target = row.policy().targets().get(0);
      ObjectNode currentAnchor = (ObjectNode) row.policy().protectedV4Wire().at("/targets/0/originalBuildReceipt");
      if (anchor == null) { anchor = currentAnchor; identity = target.stableIdentity(); }
      require(identity.equals(target.stableIdentity()) && same(anchor, currentAnchor) && target.recipes().size() >= row.round(), "old origins differ");
      var recipe = target.recipes().get(row.round()-1); var history = row.attempt();
      var run = AnalysisRunId.parse(history.priorRunId());
      new OntologyRecordCorrectionLoop(row.journal()).authenticateV8HistoricalExecution(run, row.policy(), row.original(), recipe, history, sources);
      ObjectNode outcome = row.journal().readOntologyOutcome(history.taskKey()).orElseThrow(() -> invalid("old outcome unavailable"));
      attempts.add(new RecordedAttempt(row.round(), row.policyFileName(), digest(row.policyBytes()), run.value(), history.taskKey(),
          history.inputFingerprint(), history.outcomeSha256(), history.rawSha256(), outcome.at("/metadata/structureValid").asBoolean(false)));
    }
    return new VerifiedRecordedHistory(rows, attempts, sources);
  }

  /** Only v24 is a current baseline here; no new v5 recipe is needed to authenticate saved values. */
  public static VerifiedCurrentEditTarget authenticateCurrent(CanonicalModuleArtifactStore store,
      ModulePublicationReference handoffRef, ModulePublicationReference currentRef,
      VerifiedRecordedHistory history, ForwardWitnesses witnesses) {
    Objects.requireNonNull(store); Objects.requireNonNull(history); Objects.requireNonNull(witnesses);
    var original = history.rows.get(0).original();
    var handoff = OntologyBoundedSemanticHandoff.openSelected(store, handoffRef, original.boundedOriginalAddress());
    var compact = OntologyCompactBusinessViewReader.open(store, currentRef, store.reopen(currentRef));
    require(handoffRef.equals(compact.context().handoffCheckpoint())
        && same(OntologyPublicationSupport.metadataNode(handoff.basis()), OntologyPublicationSupport.metadataNode(compact.context().sourceBasis()))
        && same(handoff.scope(), compact.context().publishedScope())
        && handoff.basis().snapshotId().value().equals(history.sources.snapshotId())
        && history.rows.get(0).policy().sourceBasisKey().equals(OntologyPublicationSupport.sourceKeyFor(handoff.basis())), "current handoff/source binding differs");
    Retained retained = retainedNative(history, handoff.selectedProtectedMember());
    DependencySelection dependencySelection = selectedDependencies(store, handoffRef, typedReferences(retained.record()).values());
    List<ObjectNode> deps = dependencySelection.values();
    for (ObjectNode dep : deps) {
      require("objects".equals(dep.path("kind").asText()), "saved dependency category differs");
      int allowed=0;
      for (JsonNode candidate : retained.row().policy().targets().get(0).recipes().get(retained.row().round()-1).taskTemplate().path("candidateMenu"))
        if ("objects".equals(candidate.path("category").asText()) && dep.path("key").equals(candidate.path("key"))) allowed++;
      require(allowed == 1, "saved dependency is not an authenticated old object candidate");
    }
    WitnessReads reads = new WitnessReads(store);
    require(currentRef.equals(witnesses.currentBaseLink().checkpoint()), "current chain starts elsewhere");
    JsonNode previous = reads.value(witnesses.currentBaseLink());
    require(same(previous, OntologyPublicationSupport.metadataNode(witnesses.previousBaseLink().checkpoint())), "v24 base link differs");
    JsonNode adopted = reads.value(witnesses.previousBaseLink());
    require(same(adopted, OntologyPublicationSupport.metadataNode(witnesses.adoptedHandoffLink().checkpoint())), "v23 base link differs");
    require(same(reads.value(witnesses.adoptedHandoffLink()), OntologyPublicationSupport.metadataNode(handoffRef)), "adoption handoff differs");
    var adoptedRef = witnesses.adoptedHandoffLink().checkpoint();
    require(witnesses.currentBaseLink().pointer().equals("/baseViewCheckpoint")
        && witnesses.previousBaseLink().pointer().equals("/adoptionPlan/baseViewCheckpoint")
        && witnesses.adoptedHandoffLink().pointer().equals("/adoptionPlan/handoffCheckpoint")
        && witnesses.endpointDecisions().size() == 2 && witnesses.targetDefinitions().size() == 2, "forward profile unsupported");
    List<ObjectNode> definitions = new ArrayList<>();
    for (SourceWitness w : witnesses.targetDefinitions()) { require(adoptedRef.equals(w.checkpoint()), "definition checkpoint differs"); definitions.add(object(reads.value(w))); }
    ObjectNode plan = object(reads.root(witnesses.adoptedHandoffLink()).path("adoptionPlan"));
    Set<String> selectedIds = new HashSet<>();
    for (SourceWitness w : witnesses.endpointDecisions()) {
      require(adoptedRef.equals(w.checkpoint()) && w.fileName().equals(OntologyCatalogPublisher.REFINEMENT_FILE), "decision checkpoint differs");
      selectedIds.add(text(object(reads.value(w)), "decisionId"));
    }
    Set<String> targetIds = new HashSet<>();
    for (JsonNode decision : plan.path("decisions")) if (retained.record().path("key").equals(decision.path("targetRecordRef")) && "APPLY".equals(decision.path("disposition").asText())) targetIds.add(decision.path("decisionId").asText());
    require(selectedIds.size()==2 && selectedIds.equals(targetIds), "selected APPLY set differs");
    require(adoptedRef.equals(witnesses.operationFact().checkpoint()), "operation checkpoint differs");
    ObjectNode operation = object(reads.value(witnesses.operationFact()));
    ObjectNode view = object(compact.catalog().path("derivedView"));
    Forward forward = projectForward(retained.record(), handoff.currentOrigin(), deps, plan, definitions, operation, view);
    forward.dependencies().put("handoffRecordPath", handoff.selectedProtectedRecordPath());
    forward.dependencies().set("currentOrigin", handoff.currentOrigin());
    List<SourceWitness> authenticatedWitnesses=new ArrayList<>(List.of(witnesses.currentBaseLink(),witnesses.previousBaseLink(),witnesses.adoptedHandoffLink()));
    authenticatedWitnesses.addAll(witnesses.endpointDecisions());authenticatedWitnesses.addAll(witnesses.targetDefinitions());authenticatedWitnesses.add(witnesses.operationFact());
    authenticatedWitnesses.add(new SourceWitness(handoffRef,OntologyCatalogPublisher.SOURCE_MAP_FILE,1,"/currentOrigin",hash(handoff.currentOrigin())));
    ArrayNode sourceRefs=forward.dependencies().putArray("savedWitnesses");for(SourceWitness w:authenticatedWitnesses)sourceRefs.add(witnessNode(w));
    ObjectNode counts=reads.counts().put("selectedHandoffVerifiedBytes",handoff.verifiedBytes()).put("selectedHandoffCapturedBytes",handoff.capturedBytes())
        .put("dependencyVerifiedBytes",dependencySelection.verifiedBytes()).put("dependencyStreamedBytes",dependencySelection.streamedBytes())
        .put("dependencyArrayIdentityCount",dependencySelection.identities()).put("dependencySelectedCount",deps.size());
    counts.set("compactReaderPublicationCounts",OntologyPublicationSupport.metadataNode(compact.context().publicationReadCounts()));
    return new VerifiedCurrentEditTarget(history,currentRef,handoff,view,forward,hash(retained.record()),counts,authenticatedWitnesses);
  }

  private record Retained(ObjectNode record, RecordedPatch row) {}
  private static Retained retainedNative(VerifiedRecordedHistory history,ObjectNode member) {
    require(member != null && member.path("conservation").asBoolean(false) && member.path("dependenciesClosed").asBoolean(false), "retained member not conserved/closed");
    JsonNode provenance=member.at("/evidence/provenance"); RecordedPatch selected=null;
    for(RecordedPatch row:history.rows) {
      var a=row.attempt();
      if(a.priorRunId().equals(provenance.path("patchRunId").asText()) && a.taskKey().equals(provenance.path("taskKey").asText())
          && a.inputFingerprint().equals(provenance.path("inputFingerprint").asText()) && a.rawSha256().equals(provenance.path("rawSha256").asText())) {
        require(selected==null,"retained PATCH provenance ambiguous");selected=row;
      }
    }
    require(selected!=null,"retained PATCH provenance unavailable");
    var original=selected.original(); var recipe=selected.policy().targets().get(0).recipes().get(selected.round()-1);
    var patch=new OntologyRecordCorrectionLoop(selected.journal()).verifyV8EffectivePatch(AnalysisRunId.parse(selected.attempt().priorRunId()),selected.policy(),original,recipe,history.sources);
    ObjectNode projected=OntologyRefinementOverlay.rewriteWithRecordedNamespace(patch.projection().after(),"relations",original.boundedNamespace());
    String slot=selected.policy().protectedV4Wire().at("/targets/0/originalBuildReceipt/targetSlot").asText();
    JsonNode target=original.boundedReadingEvidence().path("actualInput").path("targetSlots").path(slot).path("targetRef");
    ObjectNode nativeRecord=OntologyRefinementOverlay.materializeRecordedMember(projected,original.original(),original.boundedReadingResult(),slot,target);
    nativeRecord.put("kind","relations");
    require(original.boundedOriginalAddress().equals(nativeRecord.path("key").asText())
        && same(nativeRecord,member.path("record")) && "relations".equals(member.at("/evidence/kind").asText())
        && original.boundedOriginalAddress().equals(member.at("/evidence/id").asText()),"complete retained native differs");
    return new Retained(nativeRecord,selected);
  }

  private record Forward(ObjectNode full,ObjectNode publicRecord,ObjectNode dependencies) {}
  /** The authenticated-byte caller supplies these values; this pure check issues no cap. */
  static Forward projectForward(ObjectNode nativeRecord,ObjectNode origin,List<ObjectNode> dependencies,
      ObjectNode plan,List<ObjectNode> definitions,ObjectNode operation,ObjectNode publicView) {
    Map<String,String> mapping=new LinkedHashMap<>();
    Set<String> required=new HashSet<>(typedReferences(nativeRecord).values());
    for(ObjectNode dep:dependencies) {
      String key=text(dep,"key"); require(mapping.putIfAbsent(key,currentId(origin,"objects",key))==null,"duplicate dependency");
    }
    require(mapping.keySet().equals(required),"dependency membership incomplete");
    String nativeKey=text(nativeRecord,"key"),currentId=currentId(origin,"relations",nativeKey),beforeHash=hash(nativeRecord);
    Map<String,ObjectNode> defs=new HashMap<>();for(ObjectNode def:definitions) require(defs.putIfAbsent(text(def,"id"),def)==null,"duplicate definition");
    Set<String> ids=new HashSet<>(),slots=new HashSet<>();Map<String,String> bindings=new LinkedHashMap<>();ArrayNode accepted=JsonNodeFactory.instance.arrayNode();
    for(JsonNode value:plan.path("decisions")) {
      if(!nativeKey.equals(value.path("targetRecordRef").asText()) || !"APPLY".equals(value.path("disposition").asText()))continue;
      ObjectNode d=object(value);String id=text(d,"decisionId"),slot=text(d,"slot");
      require(ids.add(id) && slots.add(slot) && Set.of("FROM","TO").contains(slot) && "ENDPOINT_DEFINITION".equals(text(d,"facet"))
          && beforeHash.equals(text(d,"expectedRecordSha256")) && ("current/"+nativeKey).equals(text(d,"scopeRef"))
          && d.path("evidenceRefs").isArray() && !d.path("evidenceRefs").isEmpty(),"saved endpoint acceptance differs");
      String target=text(d,"targetKey"),end=slot.equals("FROM")?"from":"to",suffix=slot.equals("FROM")?"fromBinding":"toBinding";
      require(("/byTarget/"+target.replace("~","~0").replace("/","~1")+"/"+suffix).equals(text(d,"proposalPointer")),"saved proposal pointer differs");
      String definition=text(d,"targetDefinitionRef");require(definition.startsWith("priorView/"),"definition namespace differs");definition=definition.substring("priorView/".length());
      ObjectNode def=defs.get(definition);require(def!=null && hash(def).equals(text(d,"expectedTargetDefinitionSha256")),"definition preimage differs");
      int receipts=0;for(JsonNode receipt:publicView.path("dispositions"))if(id.equals(receipt.path("decisionId").asText())) {
        require("ADOPTION_DECISION".equals(receipt.path("kind").asText()) && "VIEW_ADOPTION".equals(receipt.path("authority").asText())
            && "APPLY".equals(receipt.path("status").asText()) && "APPLIED".equals(receipt.path("reasonCode").asText()) && nativeKey.equals(receipt.path("target").asText()),"saved APPLY was not executed");receipts++;
      }
      require(receipts==1,"saved APPLY receipt ambiguous/missing");
      String nativeEndpoint=text(nativeRecord,end),initial=mapping.get(nativeEndpoint);
      require(!text(nativeRecord,"from").equals(text(nativeRecord,"to")) && initial!=null && bindings.putIfAbsent(initial,definition)==null,"endpoint mapping ambiguous");
      ObjectNode witness=accepted.addObject().put("slot",slot).put("oldDecisionSha256",hash(d)).put("nativeEndpoint",nativeEndpoint).put("projectedEndpoint",initial).put("definitionId",definition).put("definitionSha256",hash(def));witness.set("evidenceRefs",d.path("evidenceRefs").deepCopy());
    }
    require(slots.equals(Set.of("FROM","TO")),"two actual endpoint acceptances required");
    require(currentId.equals(text(operation,"recordRef")) && "ENTITY_WRITE".equals(text(operation,"kind"))
        && operation.path("filters").isArray() && operation.path("filters").isEmpty()
        && operation.path("sourceRefs").isArray() && !operation.path("sourceRefs").isEmpty(),"saved operation profile unsupported");
    ObjectNode facet=JsonNodeFactory.instance.objectNode().put("operation","ENTITY_WRITE").put("relationFacet","action-result");
    ObjectNode full=OntologyCurrentRecordProjection.project(nativeRecord,origin,mapping,bindings,facet);
    ObjectNode envelope=JsonNodeFactory.instance.objectNode(),effective=envelope.putObject("effectiveCatalog");
    envelope.putObject("presentationData");
    effective.putArray("objects").addAll(definitions);effective.putArray("relations").add(full);effective.putArray("records").add(full.deepCopy());envelope.putArray("dispositions");
    ObjectNode publicExpected=object(OntologyCatalogPublisher.publicCurrentBusinessViewV2(envelope).at("/effectiveCatalog/relations/0"));
    ObjectNode publicActual=unique(publicView.at("/effectiveCatalog/relations"),currentId);
    require(same(publicExpected,publicActual),"full-to-public projection differs");
    for(String pointer:List.of("/effectiveCatalog/records","/presentationData/normalizedRecords/relations","/presentationData/normalizedRecords/records"))
      if(publicView.at(pointer).isArray())require(same(unique(publicView.at(pointer),currentId),publicActual),"current record surfaces differ");
    ObjectNode proof=JsonNodeFactory.instance.objectNode();proof.set("nativeTypedPaths",referenceNode(typedReferences(nativeRecord)));proof.set("acceptedEndpoints",accepted);
    proof.set("operationWitness",operation.deepCopy());proof.put("operationWitnessSha256",hash(operation));proof.set("consumedCurrentFields",dependencySnapshot(full));
    ArrayNode deps=proof.putArray("dependencyMembers");for(ObjectNode dep:dependencies)deps.addObject().put("key",text(dep,"key")).put("sha256",hash(dep)).put("currentId",mapping.get(text(dep,"key")));
    return new Forward(full,publicActual,proof);
  }

  /** Exact finite consumer inputs, including array order and source-review qualification. */
  static ObjectNode dependencySnapshot(ObjectNode record) {
    require(record!=null,"current record required");typedReferences(record);
    ObjectNode result=JsonNodeFactory.instance.objectNode();
    for(String field:List.of("id","key","kind","originalFrom","originalTo","from","to","documentRef","parentRef","ownerRef","contentParent",
        "referenceDirection","businessDirection","connections","fieldConnections","sourceReview","operation","relationFacet"))
      if(record.has(field))result.set(field,record.get(field).deepCopy());
    return result;
  }

  private static Map<String,String> typedReferences(ObjectNode record) {
    Map<String,String> refs=new LinkedHashMap<>();for(String field:DIRECT)reference(refs,record,field,"/"+field);
    for(String field:List.of("referenceDirection","businessDirection")) {
      JsonNode value=record.path(field);if(value.isMissingNode()||value.isNull())continue;ObjectNode direction=object(value);
      reference(refs,direction,"fromRef","/"+field+"/fromRef");reference(refs,direction,"toRef","/"+field+"/toRef");
    }
    JsonNode array=record.path("connections");if(!array.isMissingNode()&&!array.isNull()) {
      require(array.isArray(),"connections shape unsupported");int index=0;
      for(JsonNode node:array){ObjectNode row=object(node);reference(refs,row,"holderRef","/connections/"+index+"/holderRef");reference(refs,row,"targetRef","/connections/"+index+"/targetRef");index++;}
    }
    // fieldConnections is consumed only by the later endpoint adoption. Its already-current
    // references are retained in the exact snapshot, never mistaken for native dependency keys.
    JsonNode fields=record.path("fieldConnections");if(!fields.isMissingNode()&&!fields.isNull()) {
      require(fields.isArray(),"fieldConnections shape unsupported");for(JsonNode row:fields){ObjectNode item=object(row);for(String f:List.of("holderRef","targetRef"))if(item.hasNonNull(f))text(item,f);}
    }
    require(refs.containsKey("/from") && refs.containsKey("/to"),"native endpoints missing");return refs;
  }
  private static void reference(Map<String,String> refs,ObjectNode row,String field,String path){if(row.hasNonNull(field))refs.put(path,text(row,field));}

  private record DependencySelection(List<ObjectNode> values,long verifiedBytes,long streamedBytes,int identities) {}
  private static DependencySelection selectedDependencies(CanonicalModuleArtifactStore store,ModulePublicationReference ref,java.util.Collection<String> required) {
    Set<String> keys=Set.copyOf(required);Map<String,Integer> indices=new LinkedHashMap<>();Set<String> all=new HashSet<>();
    var first=store.visitVerifiedPayloads(ref,Set.of(OntologyCatalogPublisher.CATALOG_FILE),(descriptor,input)->{
      try(var parser=filteredDependencies(input)){require(parser.nextToken()==JsonToken.START_ARRAY,"dependency array missing");int index=0;
        while(parser.nextToken()!=JsonToken.END_ARRAY){require(parser.currentToken()==JsonToken.START_OBJECT,"dependency row invalid");String key=null;
          while(parser.nextToken()!=JsonToken.END_OBJECT){String field=parser.currentName();parser.nextToken();if(field.equals("key")){require(parser.currentToken()==JsonToken.VALUE_STRING,"dependency key invalid");key=parser.getText();}else parser.skipChildren();}
          require(key!=null&&!key.isBlank()&&all.add(key),"dependency identity duplicated");if(keys.contains(key))indices.put(key,index);index++;}
        require(parser.nextToken()==null && indices.keySet().equals(keys),"dependency membership incomplete");return index;
      }
    });
    Set<Integer> selected=Set.copyOf(indices.values());
    var second=store.visitVerifiedPayloads(ref,Set.of(OntologyCatalogPublisher.CATALOG_FILE),(descriptor,input)->{
      List<ObjectNode> values=new ArrayList<>();try(var parser=filteredDependencies(input)){require(parser.nextToken()==JsonToken.START_ARRAY,"dependency array missing");int index=0;
        while(parser.nextToken()!=JsonToken.END_ARRAY){if(selected.contains(index))values.add(object(MAPPER.readTree(parser)));else parser.skipChildren();index++;}
        require(parser.nextToken()==null,"dependency trailing content");return values;}
    });
    require(first.receipt().equals(second.receipt()),"dependency publication changed");
    List<ObjectNode> values=second.payloads().get(0).value();require(values.size()==keys.size(),"dependency selection differs");
    return new DependencySelection(List.copyOf(values),first.verifiedBytes()+second.verifiedBytes(),first.streamedBytes()+second.streamedBytes(),first.payloads().get(0).value());
  }
  private static JsonParser filteredDependencies(InputStream input) throws java.io.IOException {
    return new FilteringParserDelegate(FACTORY.createParser(input),new JsonPointerBasedFilter(DEPENDENCIES),TokenFilter.Inclusion.ONLY_INCLUDE_ALL,false);
  }

  private static final class WitnessReads {
    private final CanonicalModuleArtifactStore store;private final Map<List<Object>,JsonNode> roots=new HashMap<>();long verified,streamed;
    private WitnessReads(CanonicalModuleArtifactStore store){this.store=store;}
    JsonNode root(SourceWitness witness){List<Object> key=List.of(witness.checkpoint(),witness.fileName(),witness.rowIndex());JsonNode saved=roots.get(key);if(saved!=null)return saved;
      var read=store.visitVerifiedPayloads(witness.checkpoint(),Set.of(witness.fileName()),(descriptor,input)->{
        require(descriptor.sizeBytes()<=16L*1024*1024,"forward witness payload exceeds finite profile");
        try(JsonParser parser=FACTORY.createParser(input)){
          if(descriptor.mediaType()==CanonicalMediaType.APPLICATION_JSON){ObjectNode root=object(MAPPER.readTree(parser));require(parser.nextToken()==null,"witness trailing data");return root;}
          ObjectNode selected=null;int index=0;while(parser.nextToken()!=null){ObjectNode row=object(MAPPER.readTree(parser));if(index++==witness.rowIndex())selected=row;}
          require(index==2 && selected!=null,"witness JSONL profile differs");return selected;
        }
      });verified+=read.verifiedBytes();streamed+=read.streamedBytes();JsonNode result=read.payloads().get(0).value();roots.put(key,result);return result;
    }
    JsonNode value(SourceWitness witness){JsonNode value=root(witness).at(witness.pointer());require(!value.isMissingNode() && witness.sha256().equals(hash(value)),"saved witness hash differs");return value;}
    ObjectNode counts(){return JsonNodeFactory.instance.objectNode().put("forwardWitnessVerifiedBytes",verified).put("forwardWitnessStreamedBytes",streamed).put("forwardPayloads",roots.size());}
  }

  private static ObjectNode unique(JsonNode rows,String id){require(rows.isArray(),"current rows missing");ObjectNode result=null;for(JsonNode row:rows)if(id.equals(row.path("id").asText())||id.equals(row.path("key").asText())){require(result==null,"current row ambiguous");result=object(row);}require(result!=null,"current row missing");return result;}
  private static ObjectNode witnessNode(SourceWitness w){ObjectNode node=JsonNodeFactory.instance.objectNode().put("fileName",w.fileName()).put("rowIndex",w.rowIndex()).put("pointer",w.pointer()).put("sha256",w.sha256());node.set("checkpoint",OntologyPublicationSupport.metadataNode(w.checkpoint()));return node;}
  private static ObjectNode projectionWitness(SourceWitness witness,String before,String after) {
    ObjectNode wire=JsonNodeFactory.instance.objectNode().put("kind","REGISTERED_CURRENT_PROJECTION_INPUT").put("beforeSha256",before).put("afterSha256",after);
    ObjectNode reference=wire.putObject("reference").put("fileName",witness.fileName()).put("recordPath",witness.rowIndex()<0?witness.pointer():"/"+witness.rowIndex()+witness.pointer()).put("recordSha256",witness.sha256());
    reference.set("checkpoint",policyCheckpoint(witness.checkpoint()));return wire;
  }
  private static ObjectNode policyCheckpoint(ModulePublicationReference ref) {
    var address=(org.sourceanalysis.app.artifact.AnalysisStepModuleAddress)ref.address();
    ObjectNode wire=JsonNodeFactory.instance.objectNode().put("moduleArtifactRoot",ref.moduleArtifactRoot().value()).put("moduleReceiptId",ref.moduleReceiptId().value()).put("moduleReceiptSha256",ref.moduleReceiptSha256().value());
    wire.putObject("address").put("runId",address.runId().value()).put("analysisStepKey",address.analysisStepKey().wireValue()).put("moduleNumber",address.moduleNumber()).put("moduleKey",address.moduleKey());return wire;
  }
  private static ObjectNode referenceNode(Map<String,String> references){ObjectNode result=JsonNodeFactory.instance.objectNode();references.forEach(result::put);return result;}
  private static String currentId(ObjectNode origin,String kind,String key){ObjectNode value=JsonNodeFactory.instance.objectNode().put("kind",kind).put("key",key);value.set("checkpoint",origin.path("checkpoint").deepCopy());return "current:"+hash(value);}
  private static String digest(ImmutableBytes bytes){return OntologyPublicationSupport.sha256Hex(bytes.copyToByteArray());}
  private static String hash(JsonNode node){return digest(JSON.encodeCanonical(node));}
  private static boolean same(JsonNode a,JsonNode b){return a!=null&&b!=null&&JSON.encodeCanonical(a).equals(JSON.encodeCanonical(b));}
  private static String text(ObjectNode node,String field){JsonNode value=node.path(field);require(value.isTextual()&&!value.textValue().isBlank(),"missing text "+field);return value.textValue();}
  private static ObjectNode object(JsonNode value){if(!(value instanceof ObjectNode object))throw invalid("object required");return object;}
  private static void require(boolean condition,String detail){if(!condition)throw invalid(detail);}
  private static IllegalArgumentException invalid(String detail){return new IllegalArgumentException("CURRENT_RECORD_TARGET_INVALID: "+detail);}
}
