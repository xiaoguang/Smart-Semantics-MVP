package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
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
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.OntologyRefinementExecutionContext;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/**
 * Bounded mechanical audit for one explicitly registered correction target.
 *
 * <p>This seam verifies source quotation availability and already-reviewed locked fields. It does
 * not infer business correctness, discover targets, read a source path, or adopt a candidate.
 */
public final class OntologyRecordCorrectionLoop {
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private final PrivateModelJobResultStore store;

  /** Opaque proof of an effective v8 generated target; never constructible by callers. */
  public static final class VerifiedByTargetOriginal {
    private final ObjectNode original;
    private final List<OntologyRecordCorrectionPolicy.RoundRecipe> recipes;
    private final String policySha256;
    private final org.sourceanalysis.app.artifact.ModulePublicationReference parentCheckpoint;
    private final ObjectNode buildResponse;
    private final BoundedProjectionProof boundedProjection;
    private VerifiedByTargetOriginal(ObjectNode original, List<OntologyRecordCorrectionPolicy.RoundRecipe> recipes,
        String policySha256, org.sourceanalysis.app.artifact.ModulePublicationReference parentCheckpoint,
        ObjectNode buildResponse) {
      this(original, recipes, policySha256, parentCheckpoint, buildResponse, null);
    }
    private VerifiedByTargetOriginal(ObjectNode original, List<OntologyRecordCorrectionPolicy.RoundRecipe> recipes,
        String policySha256, org.sourceanalysis.app.artifact.ModulePublicationReference parentCheckpoint,
        ObjectNode buildResponse, BoundedProjectionProof boundedProjection) {
      this.original = original.deepCopy();
      this.recipes = List.copyOf(recipes);
      this.policySha256 = policySha256;
      this.parentCheckpoint = parentCheckpoint;
      this.buildResponse = buildResponse.deepCopy();
      this.boundedProjection = boundedProjection;
    }
    public ObjectNode original() { return original.deepCopy(); }
    ArrayNode boundedNamespace() { return requireBoundedProjection().namespace.deepCopy(); }
    ObjectNode boundedReadingEvidence() { return requireBoundedProjection().evidence.deepCopy(); }
    ObjectNode boundedReadingResult() { return (ObjectNode) requireBoundedProjection().evidence.path("readingResult").deepCopy(); }
    String boundedOriginalAddress() { return requireBoundedProjection().address; }
    private BoundedProjectionProof requireBoundedProjection() {
      if (boundedProjection == null) throw new IllegalArgumentException("bounded projection unavailable on legacy origin");
      return boundedProjection;
    }
    void requireRecipe(ObjectNode task, ObjectNode input, ObjectNode sourceMap) {
      int matches = 0;
      for (var recipe : recipes)
        if (sameCanonical(task, recipe.taskTemplate()) && sameCanonical(input, recipe.actualInput())
            && sameCanonical(sourceMap, recipe.sourceMap())) matches++;
      if (matches != 1) throw new IllegalArgumentException("unverified PATCH recipe");
    }
    void requirePolicy(OntologyRecordCorrectionPolicy policy) {
      if (!policySha256.equals(sha256(CANONICAL.encodeCanonical(policy.toJson()).copyToByteArray())))
        throw new IllegalArgumentException("unverified PATCH policy");
    }
  }

  private static final class BoundedProjectionProof {
    private final ArrayNode namespace;
    private final ObjectNode evidence;
    private final String address;
    private BoundedProjectionProof(ArrayNode namespace, ObjectNode evidence, String address) {
      this.namespace = namespace.deepCopy(); this.evidence = evidence.deepCopy(); this.address = address;
    }
  }

  /**
   * Authenticates one saved isolated BUILD origin without constructing a partial refinement input.
   * The readers prove saved bytes and the finite append-only profile; native records and the
   * private BUILD are independently bound here. Physical source quotation checks remain separate.
   */
  public static VerifiedByTargetOriginal verifyByTargetOriginal(
      OntologyGeneratedOriginReader.VerifiedFacts parent,
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection local,
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection reference,
      OntologyRecordCorrectionPolicy policy, PrivateModelJobResultStore store) {
    Objects.requireNonNull(parent); Objects.requireNonNull(local); Objects.requireNonNull(reference);
    Objects.requireNonNull(policy); Objects.requireNonNull(store);
    if (!"ontology-record-correction-policy-v4".equals(policy.schemaVersion()) || policy.targets().size() != 1)
      throw new IllegalArgumentException("protected v4 policy required");
    var target = policy.targets().get(0);
    ObjectNode wire = (ObjectNode) policy.protectedV4Wire().at("/targets/0/originalBuildReceipt");
    if (!"ISOLATED_GENERATED".equals(wire.path("originKind").asText()))
      throw new IllegalArgumentException("bounded original profile unsupported");
    var receipt = target.originalBuildReceipt();
    var address = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) parent.checkpoint().address();
    var basis = OntologyPublicationSupport.metadataValue(parent.sourceBasis(), org.sourceanalysis.app.runtime.SelectedSourceBasis.class);
    if (!parent.checkpoint().equals(receipt.priorV5Checkpoint())
        || !store.isBoundTo(address.runId(), "ontology-refinement")
        || !policy.sourceBasisKey().equals(OntologyPublicationSupport.sourceKeyFor(basis)))
      throw new IllegalArgumentException("bounded v8 origin mismatch");
    Map<String, List<ObjectNode>> canonical = boundedCanonicalMenus(parent, local, reference, policy.sourceBasisKey());
    String task = receipt.taskKey(), slot = wire.path("targetSlot").asText(), path = target.recordPath();
    ObjectNode evidence = parent.selectedReadingEvidence();
    if (!task.equals(evidence.path("taskKey").asText())) throw new IllegalArgumentException("bounded BUILD selection mismatch");
    ObjectNode outcome = authenticatedOriginalBuild(receipt, evidence, store);
    JsonNode rawRow = outcome.path("response").at(path);
    JsonNode slots = evidence.path("actualInput").path("targetSlots");
    JsonNode targetRef = slots.path(slot).path("targetRef");
    JsonNode sourceMap = outcome.path("metadata").path("sourceMap");
    JsonNode frozenTask = outcome.path("metadata").path("frozenTask");
    if (!(rawRow instanceof ObjectNode original) || !rawRow.path("key").isTextual()
        || !slots.isObject() || slots.size() != 1 || !targetRef.isObject()
        || !sameCanonical(slots, sourceMap.path("targetSlots"))
        || !frozenTask.isObject() || !task.equals(frozenTask.path("taskKey").asText())
        || !"BUILD".equals(frozenTask.path("kind").asText())
        || !sameCanonical(frozenTask, sourceMap.path("refinementTask"))
        || !receipt.rawSha256().equals(evidence.path("rawSha256").asText())
        || !target.originalPreimageSha256().equals(sha256(CANONICAL.encodeCanonical(rawRow).copyToByteArray())))
      throw new IllegalArgumentException("bounded BUILD slot mismatch");
    List<String> taskScope = texts(frozenTask.path("scopeTaskRefs"));
    Set<String> scopedTasks = new HashSet<>(taskScope);
    if (scopedTasks.size() != taskScope.size() || !texts(parent.scope().path("taskRefs")).containsAll(scopedTasks)
        || !scopedTasks.containsAll(local.selectedTaskRefs()) || !scopedTasks.containsAll(reference.selectedTaskRefs()))
      throw new IllegalArgumentException("bounded BUILD frozen scope mismatch");
    String sourceTask = targetRef.path("taskRef").asText();
    int sourceAnchors = 0;
    for (ObjectNode record : parent.canonicalRecords()) if (sourceTask.equals(record.path("taskRef").asText()))
      for (JsonNode key : record.path("recordKeys"))
        if (sourceTask.equals(key.path("taskRef").asText())
            && targetRef.path("category").equals(key.path("category"))
            && targetRef.path("path").equals(key.path("path"))
            && (!targetRef.has("responseFingerprint") || targetRef.path("responseFingerprint").equals(key.path("responseFingerprint")))) sourceAnchors++;
    if (sourceAnchors != 1) throw new IllegalArgumentException("bounded BUILD source anchor unavailable");
    ObjectNode isolated = parent.selectedIsolatedRow();
    if (!sameCanonical(rawRow, isolated.path("record")) || !(task + ":" + slot).equals(isolated.path("taskKey").asText())
        || !"BUILD".equals(isolated.path("kind").asText()) || !"relations".equals(isolated.path("category").asText())
        || !wire.path("isolationReason").equals(isolated.path("isolationReason"))
        || !wire.path("isolatedRecordSha256").asText().equals(sha256(CANONICAL.encodeCanonical(isolated.path("record")).copyToByteArray())))
      throw new IllegalArgumentException("bounded isolated target mismatch");
    ArrayNode namespace = OntologyRefinementOverlay.recordedBuildNamespace(outcome, slot, parent.beforeSlotKeys());
    String rawKey = rawRow.path("key").asText();
    JsonNode targetOrigin = namespaceMember(namespace, "relations", rawKey);
    Set<String> effectiveKeys = new HashSet<>(); parent.effectiveKeys().values().forEach(effectiveKeys::addAll);
    Set<String> canonicalKeys = new HashSet<>();
    canonical.values().forEach(rows -> rows.forEach(row -> canonicalKeys.add(row.path("key").asText())));
    if (effectiveKeys.contains(rawKey) || effectiveKeys.contains(targetOrigin.path("address").asText())
        || canonicalKeys.contains(rawKey) || canonicalKeys.contains(targetOrigin.path("address").asText()))
      throw new IllegalArgumentException("bounded isolated target key collision");
    for (ObjectNode origin : parent.origins()) if ((task + ":" + slot).equals(origin.path("taskKey").asText()))
      if (!origin.path("address").equals(namespaceMember(namespace, origin.path("category").asText(), origin.path("localKey").asText()).path("address")))
        throw new IllegalArgumentException("bounded recorded namespace mismatch");
    for (var recipe : target.recipes()) {
      if (!sameCanonical(recipe.actualInput(), evidence.path("actualInput")) || !sameCanonical(recipe.sourceMap(), sourceMap))
        throw new IllegalArgumentException("PATCH recipe source material mismatch");
      Set<String> keys = new HashSet<>(), usedCanonicalTasks = new HashSet<>(); int targetCount = 0;
      for (JsonNode value : recipe.taskTemplate().path("candidateMenu")) {
        if (!(value instanceof ObjectNode candidate)) throw new IllegalArgumentException("invalid PATCH candidate");
        String category = candidate.path("category").asText(), key = candidate.path("key").asText(), candidateTask = candidate.path("taskRef").asText();
        if (key.isBlank() || !keys.add(key) || !canonical.containsKey(candidateTask))
          throw new IllegalArgumentException("duplicate or out-of-scope PATCH candidate");
        if ("links".equals(category) && path.equals(key)) {
          if (!sameCanonical(candidate.path("record"), original) || !sourceTask.equals(candidateTask)
              || !sameCanonical(candidate.path("sourceFacets"), readingFacet(task))) throw new IllegalArgumentException("PATCH target candidate mismatch");
          targetCount++;
        } else if ("objects".equals(category)) {
          if (OntologyRefinementInput.matchesCanonicalCandidate(canonical.get(candidateTask), candidate)) {
            if (effectiveKeys.contains(key)) throw new IllegalArgumentException("ambiguous canonical object candidate");
            usedCanonicalTasks.add(candidateTask);
          } else verifyBoundedEffectiveObject(parent, outcome, namespace, task, slot, targetRef, candidate);
        } else throw new IllegalArgumentException("bounded PATCH candidate profile unsupported");
      }
      if (targetCount != 1 || !usedCanonicalTasks.equals(canonical.keySet()))
        throw new IllegalArgumentException("bounded PATCH candidate selection incomplete");
    }
    return new VerifiedByTargetOriginal(original, target.recipes(),
        sha256(CANONICAL.encodeCanonical(policy.toJson()).copyToByteArray()), parent.checkpoint(), (ObjectNode) outcome.path("response"),
        new BoundedProjectionProof(namespace, evidence, targetOrigin.path("address").asText()));
  }

  private static Map<String, List<ObjectNode>> boundedCanonicalMenus(
      OntologyGeneratedOriginReader.VerifiedFacts parent,
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection local,
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection reference, String sourceKey) {
    ObjectNode base = parent.baseCheckpoint(), scopeWire = parent.scope();
    var scope = OntologyRefinementInput.Scope.reopen(scopeWire);
    JsonNode l = local.header().path("context"), r = reference.header().path("context");
    if (!reference.checkpoint().equals(OntologyPublicationSupport.metadataModuleReference((ObjectNode) base.path("catalogCheckpoint")))
        || !sameCanonical(scopeWire.path("taskRefs"), base.path("finalTaskRefs"))
        || !sourceKey.equals(l.path("sourceKey").asText()) || !sourceKey.equals(r.path("sourceKey").asText())
        || !base.path("scopeReceiptSha256").equals(l.path("scopeReceiptSha256"))
        || !base.path("scopeReceiptSha256").equals(r.path("scopeReceiptSha256"))
        || !l.path("manifestSha256").equals(r.path("manifestSha256"))
        || !"SINGLE".equals(l.path("operation").asText()) || !"CATALOG".equals(r.path("operation").asText())
        || !sameTextSet(base.path("priorTaskRefs"), l.path("selectedTaskRefs"))
        || !sameTextSet(base.path("stageTaskRefs"), r.path("selectedTaskRefs"))
        || !base.path("readingKind").equals(r.path("readingKind"))
        || !base.path("stageProfile").equals(r.path("stageProfile"))
        || (base.path("readingKind").isNull() && !sameTextSet(base.path("stageKinds"), r.path("stageKinds")))
        || reference.sourceMapHeader().isEmpty() || reference.outcomes().size() != 1
        || reference.outcomes().values().stream().anyMatch(o -> o.kind() != org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.REFERENCE)
        || local.outcomes().values().stream().anyMatch(o -> o.kind() != org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.LOCAL))
      throw new IllegalArgumentException("bounded native selection mismatch");
    JsonNode prerequisites = r.path("prerequisiteRuns");
    if (!prerequisites.isArray() || prerequisites.size() != 1) throw new IllegalArgumentException("bounded prerequisite profile unsupported");
    JsonNode prerequisite = prerequisites.get(0);
    var localAddress = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) local.checkpoint().address();
    JsonNode checkpoint = prerequisite.path("checkpoint"), a = checkpoint.path("address");
    if (!localAddress.runId().value().equals(prerequisite.path("runId").asText())
        || !sourceKey.equals(prerequisite.path("sourceKey").asText())
        || !l.path("manifestSha256").equals(prerequisite.path("useManifestSha256"))
        || !sha256(CANONICAL.encodeCanonical(l.path("selectedTaskRefs")).copyToByteArray()).equals(prerequisite.path("outcomeTaskRefsSha256").asText())
        || !localAddress.runId().value().equals(a.path("runId").asText())
        || !localAddress.analysisStepKey().wireValue().equals(a.path("analysisStepKey").asText())
        || localAddress.moduleNumber() != a.path("moduleNumber").asInt(-1) || !localAddress.moduleKey().equals(a.path("moduleKey").asText())
        || !local.checkpoint().moduleArtifactRoot().value().equals(checkpoint.path("moduleArtifactRoot").asText())
        || !local.checkpoint().moduleReceiptId().value().equals(checkpoint.path("moduleReceiptId").asText())
        || !local.checkpoint().moduleReceiptSha256().value().equals(checkpoint.path("moduleReceiptSha256").asText()))
      throw new IllegalArgumentException("bounded LOCAL prerequisite mismatch");
    Map<String, List<ObjectNode>> menus = new LinkedHashMap<>(); Set<String> candidateKeys = new HashSet<>();
    for (ObjectNode saved : parent.canonicalRecords()) {
      String task = saved.path("taskRef").asText();
      var nativeOutcome = local.outcomes().get(task);
      if (nativeOutcome == null || !scope.taskRefs().contains(task)) throw new IllegalArgumentException("bounded native outcome unavailable");
      ObjectNode regenerated = OntologyRefinementInput.canonicalSourceRecord(nativeOutcome, scope);
      if (!sameCanonical(saved, regenerated)) throw new IllegalArgumentException("bounded canonical source record mismatch");
      List<ObjectNode> rows = OntologyRefinementInput.canonicalCandidateRows(regenerated);
      for (ObjectNode row : rows) if (!candidateKeys.add(row.path("key").asText())) throw new IllegalArgumentException("bounded canonical key collision");
      if (menus.putIfAbsent(task, rows) != null) throw new IllegalArgumentException("bounded canonical source duplicated");
    }
    if (!menus.keySet().equals(local.selectedTaskRefs())) throw new IllegalArgumentException("bounded canonical selection mismatch");
    return menus;
  }

  private static boolean sameTextSet(JsonNode left, JsonNode right) {
    if (!left.isArray() || !right.isArray()) return false;
    Set<String> a = new HashSet<>(), b = new HashSet<>();
    for (JsonNode value : left) if (!value.isTextual() || !a.add(value.asText())) return false;
    for (JsonNode value : right) if (!value.isTextual() || !b.add(value.asText())) return false;
    return a.equals(b);
  }

  private static ArrayNode readingFacet(String task) {
    return JsonNodeFactory.instance.arrayNode().add(JsonNodeFactory.instance.objectNode().put("readingTaskKey", task));
  }

  private static JsonNode namespaceMember(ArrayNode namespace, String category, String key) {
    JsonNode match = null;
    for (JsonNode row : namespace) if (category.equals(row.path("category").asText()) && key.equals(row.path("localKey").asText())) {
      if (match != null) throw new IllegalArgumentException("ambiguous bounded namespace"); match = row;
    }
    if (match == null) throw new IllegalArgumentException("bounded namespace unavailable");
    return match;
  }

  private static void verifyBoundedEffectiveObject(OntologyGeneratedOriginReader.VerifiedFacts parent,
      ObjectNode outcome, ArrayNode namespace, String task, String slot, JsonNode targetRef, ObjectNode candidate) {
    String key = candidate.path("key").asText(); ObjectNode effective = null; JsonNode origin = null;
    for (ObjectNode row : parent.effectiveObjects()) if (key.equals(row.path("key").asText())) {
      if (effective != null) throw new IllegalArgumentException("ambiguous bounded object"); effective = row;
    }
    if (effective == null) throw new IllegalArgumentException("bounded isolated object dependency unsupported");
    for (ObjectNode row : parent.origins()) if (key.equals(row.path("address").asText()) && "objects".equals(row.path("category").asText())) {
      if (origin != null) throw new IllegalArgumentException("ambiguous bounded object origin"); origin = row;
    }
    if (origin == null || !(task + ":" + slot).equals(origin.path("taskKey").asText())
        || !slot.equals(effective.path("targetSlot").asText()) || !sameCanonical(targetRef, effective.path("targetRef"))
        || !targetRef.path("taskRef").equals(candidate.path("taskRef"))
        || !sameCanonical(candidate.path("record"), effective) || !sameCanonical(candidate.path("sourceFacets"), readingFacet(task)))
      throw new IllegalArgumentException("bounded generated object provenance mismatch");
    ObjectNode raw = null;
    for (JsonNode row : outcome.path("response").path("byTarget").path(slot).path("records").path("objects"))
      if (origin.path("localKey").equals(row.path("key"))) {
        if (raw != null || !(row instanceof ObjectNode object)) throw new IllegalArgumentException("ambiguous bounded raw object"); raw = object;
      }
    if (raw == null) throw new IllegalArgumentException("bounded raw object unavailable");
    ObjectNode projected = OntologyRefinementOverlay.rewriteWithRecordedNamespace(raw, "objects", namespace);
    if (!effectiveRecordContains(effective, projected)) throw new IllegalArgumentException("bounded generated object preimage mismatch");
  }

  public static VerifiedByTargetOriginal verifyByTargetOriginal(
      org.sourceanalysis.app.runtime.OntologyArtifactReader.OpenedScopedRefinementParent parent,
      OntologyRecordCorrectionPolicy policy, PrivateModelJobResultStore store) {
    Objects.requireNonNull(parent); Objects.requireNonNull(policy); Objects.requireNonNull(store);
    if (!"ontology-record-correction-policy-v4".equals(policy.schemaVersion()) || policy.targets().size() != 1)
      throw new IllegalArgumentException("protected v4 policy required");
    var target = policy.targets().get(0);
    var receipt = target.originalBuildReceipt();
    ObjectNode wire = (ObjectNode) policy.protectedV4Wire().path("targets").path(0).path("originalBuildReceipt");
    var address = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) parent.checkpoint().address();
    if (!parent.checkpoint().equals(receipt.priorV5Checkpoint())
        || !store.isBoundTo(address.runId(), "ontology-refinement"))
      throw new IllegalArgumentException("v8 origin mismatch");
    var basis = OntologyPublicationSupport.metadataValue(parent.input().sourceBasis(),
        org.sourceanalysis.app.runtime.SelectedSourceBasis.class);
    if (!policy.sourceBasisKey().equals(OntologyPublicationSupport.sourceKeyFor(basis)))
      throw new IllegalArgumentException("v8 source mismatch");
    String task = receipt.taskKey();
    ObjectNode evidence = parent.readingEvidence(task);
    ObjectNode outcome = authenticatedOriginalBuild(receipt, evidence, store);
    String slot = wire.path("targetSlot").asText(), path = wire.path("recordPath").asText();
    JsonNode rawRow = outcome.path("response").at(path);
    JsonNode targetRef = evidence.path("actualInput").path("targetSlots").path(slot).path("targetRef");
    if (!rawRow.isObject() || !rawRow.path("key").isTextual() || !targetRef.isObject()
        || !sameCanonical(evidence.path("actualInput").path("targetSlots"),
            evidence.path("readingResult").path("metadata").path("sourceMap").path("targetSlots")))
      throw new IllegalArgumentException("v8 slot mismatch");
    ObjectNode effective = parent.effectiveCatalog().toJson();
    ObjectNode matched = null;
    boolean isolated = "ISOLATED_GENERATED".equals(wire.path("originKind").asText());
    if (isolated) {
      if (!target.originalPreimageSha256().equals(sha256(CANONICAL.encodeCanonical(rawRow).copyToByteArray())))
        throw new IllegalArgumentException("isolated raw preimage mismatch");
      ObjectNode replay = parent.isolatedReplayEvidence(task, slot, "relations", path);
      JsonNode row = replay.path("isolatedRow");
      if (!target.originalPreimageSha256().equals(replay.path("rawRecordSha256").asText())
          || !wire.path("isolatedRecordSha256").asText().equals(replay.path("isolatedRecordSha256").asText())
          || !wire.path("isolationReason").asText().equals(replay.path("isolationReason").asText())
          || !(task + ":" + slot).equals(row.path("taskKey").asText())
          || !"BUILD".equals(row.path("kind").asText())
          || !"relations".equals(row.path("category").asText()))
        throw new IllegalArgumentException("isolated target mismatch");
      matched = ((ObjectNode) rawRow).deepCopy();
    } else {
      for (JsonNode row : effective.path("relations")) {
        if (target.recordKey().equals(row.path("key").asText())) {
          if (matched != null || !(row instanceof ObjectNode object)) throw new IllegalArgumentException("ambiguous effective target");
          matched = object;
        }
      }
      if (matched == null || !slot.equals(matched.path("targetSlot").asText())
        || !sameCanonical(targetRef, matched.path("targetRef"))
        || !target.originalPreimageSha256().equals(sha256(CANONICAL.encodeCanonical(matched).copyToByteArray())))
        throw new IllegalArgumentException("effective target mismatch");
      int origins = 0;
      for (JsonNode origin : effective.path("metadata").path("responseLocalKeyOrigins"))
        if ((task + ":" + slot).equals(origin.path("taskKey").asText())
            && "relations".equals(origin.path("category").asText())
            && rawRow.path("key").equals(origin.path("localKey"))
            && target.recordKey().equals(origin.path("address").asText())) origins++;
      if (origins != 1) throw new IllegalArgumentException("generated target origin mismatch");
    }
    for (var recipe : target.recipes()) {
      if (!sameCanonical(recipe.actualInput(), evidence.path("actualInput"))
          || !sameCanonical(recipe.sourceMap(), evidence.path("readingResult").path("metadata").path("sourceMap")))
        throw new IllegalArgumentException("PATCH recipe source material mismatch");
      Set<String> keys = new HashSet<>();
      ArrayNode isolatedObjects = JsonNodeFactory.instance.arrayNode();
      Set<String> isolatedKeys = new LinkedHashSet<>();
      Set<String> externalObjects = new LinkedHashSet<>();
      int targetCount = 0;
      for (JsonNode value : recipe.taskTemplate().path("candidateMenu")) {
        if (!(value instanceof ObjectNode candidate)) throw new IllegalArgumentException("invalid PATCH candidate");
        String category = candidate.path("category").asText(), key = candidate.path("key").asText();
        String candidateTask = candidate.path("taskRef").asText();
        if (key.isBlank() || !keys.add(key)
            || !parent.input().scope().taskRefs().contains(candidateTask))
          throw new IllegalArgumentException("duplicate or out-of-scope PATCH candidate");
        if ("links".equals(category) && (isolated ? target.recordPath() : target.recordKey()).equals(key)) {
          if (!sameCanonical(candidate.path("record"), matched)
              || !candidateTask.equals(targetRef.path("taskRef").asText())
              || !sameCanonical(candidate.path("sourceFacets"),
                  com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode()
                      .add(com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("readingTaskKey", task))))
            throw new IllegalArgumentException("PATCH target candidate mismatch");
          targetCount++;
        } else if ("objects".equals(category)) {
          ObjectNode object = null;
          for (JsonNode item : effective.path("objects")) {
            if (key.equals(item.path("key").asText())) {
              if (object != null || !(item instanceof ObjectNode row)) throw new IllegalArgumentException("ambiguous object candidate");
              object = row;
            }
          }
          boolean canonical = OntologyRefinementInput.matchesCanonicalCandidate(
              parent.input().canonicalCandidateMenu(List.of(candidateTask)), candidate);
          if (canonical) {
            if (object != null) throw new IllegalArgumentException("ambiguous object candidate origin");
            externalObjects.add(key);
            continue;
          }
          if (isolated && object == null && verifiedIsolatedObjectCandidate(
              parent, effective, outcome, task, slot, targetRef, candidate)) {
            isolatedObjects.add(candidate.path("record").deepCopy());
            isolatedKeys.add(key);
            continue;
          }
          if (object == null || !sameCanonical(candidate.path("record"), object)
              || !candidateTask.equals(object.path("targetRef").path("taskRef").asText()))
            throw new IllegalArgumentException("object candidate mismatch");
          String objectSlot = object.path("targetSlot").asText();
          int objectOrigins = 0;
          for (JsonNode origin : effective.path("metadata").path("responseLocalKeyOrigins")) {
            String originTask = origin.path("taskKey").asText();
            if ("objects".equals(origin.path("category").asText()) && key.equals(origin.path("address").asText())
                && !objectSlot.isBlank() && originTask.endsWith(":" + objectSlot)) {
              String readingTask = originTask.substring(0, originTask.length() - objectSlot.length() - 1);
              parent.readingEvidence(readingTask);
              if (!sameCanonical(candidate.path("sourceFacets"),
                  com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode()
                      .add(com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("readingTaskKey", readingTask))))
                throw new IllegalArgumentException("object candidate provenance mismatch");
              objectOrigins++;
            }
          }
          if (objectOrigins != 1) throw new IllegalArgumentException("object origin unavailable");
          externalObjects.add(key);
        } else throw new IllegalArgumentException("unsupported PATCH candidate");
      }
      if (targetCount != 1) throw new IllegalArgumentException("PATCH target candidate unavailable");
      if (isolated && !isolatedKeys.isEmpty()) {
        ArrayNode namespace = parent.isolatedReplayNamespace(task, slot, "relations", path);
        for (JsonNode entry : namespace)
          if ("objects".equals(entry.path("category").asText()) && externalObjects.contains(entry.path("address").asText()))
            externalObjects.add(entry.path("localKey").asText());
        List<ObjectNode> projected = OntologyRefinementOverlay.validateRecordedObjectDependencies(
            effective, isolatedObjects, namespace, isolatedKeys, externalObjects);
        ObjectNode originalReading = (ObjectNode) evidence.path("readingResult");
        OntologyRefinementOverlay.validateRecordedProjectedMembers(parent.input(), effective, projected, null, originalReading, namespace);
        for (ObjectNode object : projected)
          OntologyRefinementOverlay.materializeRecordedMember(object, originalReading, slot, targetRef);
      }
    }
    return new VerifiedByTargetOriginal(matched, target.recipes(),
        sha256(CANONICAL.encodeCanonical(policy.toJson()).copyToByteArray()), parent.checkpoint(),
        (ObjectNode) outcome.path("response"));
  }

  private static ObjectNode authenticatedOriginalBuild(OntologyRecordCorrectionPolicy.OriginalBuildReceipt receipt,
      ObjectNode evidence, PrivateModelJobResultStore store) {
    String task = receipt.taskKey();
    ObjectNode started = store.readOntologyStarted(task).orElseThrow(() -> new IllegalArgumentException("missing BUILD start"));
    ObjectNode outcome = store.readOntologyOutcome(task).orElseThrow(() -> new IllegalArgumentException("missing BUILD outcome"));
    var raw = store.readOntologyRaw(task).orElseThrow(() -> new IllegalArgumentException("missing BUILD raw"));
    if (!receipt.startedSha256().equals(sha256(CANONICAL.encodeCanonical(started).copyToByteArray()))
        || !receipt.outcomeSha256().equals(sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()))
        || !task.equals(started.path("taskKey").asText()) || !"BUILD".equals(started.path("kind").asText())
        || !receipt.inputFingerprint().equals(started.path("inputFingerprint").asText())
        || !receipt.inputFingerprint().equals(outcome.path("metadata").path("inputFingerprint").asText())
        || !task.equals(outcome.path("taskKey").asText()) || !"BUILD".equals(outcome.path("kind").asText())
        || !sameCanonical(outcome, evidence.path("readingResult"))
        || raw.status() != org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.Status.COMPLETE
        || raw.capturedUtf8() == null
        || !receipt.rawSha256().equals(sha256(raw.capturedUtf8().copyToByteArray()))
        || !sameCanonical(CANONICAL.parseStrictJson(raw.capturedUtf8()), outcome.path("response")))
      throw new IllegalArgumentException("v8 private BUILD evidence mismatch");
    return outcome;
  }

  private static boolean verifiedIsolatedObjectCandidate(
      org.sourceanalysis.app.runtime.OntologyArtifactReader.OpenedScopedRefinementParent parent,
      ObjectNode effective, ObjectNode outcome, String task, String slot, JsonNode targetRef,
      ObjectNode candidate) {
    String key = candidate.path("key").asText();
    if (!candidate.path("taskRef").asText().equals(targetRef.path("taskRef").asText())
        || !sameCanonical(candidate.path("sourceFacets"),
            com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode()
                .add(com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode().put("readingTaskKey", task))))
      return false;
    for (String category : List.of("objects", "detailLines", "relations", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes"))
      for (JsonNode row : effective.path(category))
        if (key.equals(row.path("key").asText())) return false;
    for (ObjectNode row : parent.input().canonicalCandidateMenu(parent.input().scope().taskRefs()))
      if (key.equals(row.path("key").asText())) return false;
    JsonNode objects = outcome.path("response").path("byTarget").path(slot).path("records").path("objects");
    if (!objects.isArray()) return false;
    int index = -1;
    for (int i = 0; i < objects.size(); i++) {
      if (key.equals(objects.path(i).path("key").asText())) {
        if (index >= 0) return false;
        index = i;
      }
    }
    if (index < 0 || !sameCanonical(candidate.path("record"), objects.path(index))) return false;
    String path = "/byTarget/" + slot.replace("~", "~0").replace("/", "~1") + "/records/objects/" + index;
    ObjectNode replay = parent.isolatedReplayEvidence(task, slot, "objects", path);
    JsonNode isolated = replay.path("isolatedRow");
    String address = replay.path("namespaceAddress").asText();
    if (address.isBlank()) return false;
    for (String category : List.of("objects", "detailLines", "relations", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes"))
      for (JsonNode row : effective.path(category))
        if (address.equals(row.path("key").asText())) return false;
    for (ObjectNode row : parent.input().canonicalCandidateMenu(parent.input().scope().taskRefs()))
      if (address.equals(row.path("key").asText())) return false;
    return sha256(CANONICAL.encodeCanonical(objects.path(index)).copyToByteArray())
            .equals(replay.path("rawRecordSha256").asText())
        && (task + ":" + slot).equals(isolated.path("taskKey").asText())
        && "BUILD".equals(isolated.path("kind").asText())
        && "objects".equals(isolated.path("category").asText());
  }

  public OntologyRecordCorrectionLoop(PrivateModelJobResultStore store) {
    this.store = Objects.requireNonNull(store, "record correction store");
  }

  /** Pure identity bridge; the Reader, not this hashing function, authenticates the origin. */
  public static String scopedOriginalIdentity(String sourceBasisKey, String originalTaskKey,
      String category, String recordPath, JsonNode originalRecord) {
    return OntologyRecordCorrectionPolicy.identity(sourceBasisKey, originalTaskKey, category, null,
        recordPath, sha256(CANONICAL.encodeCanonical(Objects.requireNonNull(originalRecord)).copyToByteArray()));
  }

  /**
   * Runs Reader-generated finite goals; it does not select business objects or publish results.
   * Every proposal is checked by another actual job. Only completed pairs are offered for adoption;
   * all attempted jobs, including malformed/uncertain results, remain in the existing journal.
   */
  public ObjectNode executeNativeReviewBatch(AnalysisRunId runId,
      OntologyRefinementInput.Scope scope, OntologyRefinementInput.Budget budget,
      PrivateModelJobResultStore.ReadingBudgetBinding shared,
      OntologyBusinessRefiner refiner, ArrayNode generatedGoals, int maxNewStarts) {
    refiner.requireJournal(runId, store);
    int allowed = nativeCampaignBound(store, shared, generatedGoals, maxNewStarts);
    if (shared == null || (!shared.isAuthorizedCampaign() && !readingDrivenReviewGoals(generatedGoals)) || allowed != shared.maxStarts()
        || generatedGoals.isEmpty() || maxNewStarts < 1)
      throw new IllegalArgumentException("native batch campaign required");
    List<OntologyRefinementInput.PreparedRead> reads = new ArrayList<>(), checks = new ArrayList<>();
    Map<String, ObjectNode> goalsByTask = new LinkedHashMap<>();
    Set<String> scopes = new HashSet<>();
    try(var verification=store.openCompletedOntologyReadingVerification(shared)) {
    for (JsonNode value : generatedGoals) {
      ObjectNode goal = liveObject(value); String scopeRef = text(goal, "scopeRef");
      if (!scopes.add(scopeRef)) throw new IllegalArgumentException("duplicate native scope");
      if ("BLOCKED".equals(goal.path("initialStage").asText())) continue;
      if (!"READ".equals(goal.path("initialStage").asText()) || !goal.path("stableIdentity").isNull())
        throw new IllegalArgumentException("native batch only accepts group reading goals");
      if (goal.path("sourceMap").has("savedNativeProposal")) {
        ObjectNode historical = OntologyReviewedComposition.reopenSavedNativeProposal(goal, store, shared,verification);
        checks.add(nativeCheckForProposal(goal, liveObject(historical.at("/outcome/response"))));
      } else {
        String task = liveTaskKey(scopeRef, "READ", 0);
        reads.add(OntologyRefinementMaterial.prepareScopedLive("READ", liveStageInput(liveObject(goal.path("input")), "READ", task, liveObject(goal.path("sourceMap"))),
            liveStageMap(liveObject(goal.path("sourceMap")), "READ", task)));
        goalsByTask.put(task, goal);
      }
    }
    }
    // Fresh proposals require a pair; authenticated historical proposals require only a CHECK.
    if (2L * reads.size() + checks.size() > maxNewStarts)
      throw new IllegalArgumentException("native batch pair allowance insufficient");
    int newStarts = 0;
    if (!reads.isEmpty()) {
      var readBatch = refiner.executeBoundedCurrentWithReport(scope, budget, reads, Map.of(), shared, true);
      newStarts += readBatch.modelStarts();
      Map<String, OntologyRefinementInput.PreparedRead> preparedByTask = new LinkedHashMap<>();
      for (var prepared : reads) preparedByTask.put(prepared.request().taskId(), prepared);
      for (var result : readBatch.readings()) {
        ObjectNode row = result.toJson();
        if (!row.at("/metadata/structureValid").asBoolean() || !row.at("/metadata/requestEnded").asBoolean()) continue;
        String task = row.path("taskKey").asText(); var prepared = preparedByTask.get(task); ObjectNode goal = goalsByTask.get(task);
        if (prepared == null || goal == null) throw new IllegalArgumentException("native batch result outside prepared scope");
        try { checks.add(nativeCheckForProposal(goal, OntologyRefinementMaterial.parseScopedLive(prepared,
            CANONICAL.encodeCanonical(liveObject(row.path("response")))))); }
        catch (IllegalArgumentException malformed) { /* The actual malformed response remains in its native journal. */ }
      }
    }
    if (!checks.isEmpty()) newStarts += refiner.executeBoundedCurrentWithReport(scope, budget, checks, Map.of(), shared, true).modelStarts();
    // Build the same authenticated sessions from saved jobs. This must not dispatch again.
    ObjectNode report;
    try(var verification=store.openCompletedOntologyReadingVerification(shared)) {
      report = executeScopedLive(runId, scope, budget, shared, refiner, generatedGoals, maxNewStarts,verification);
    }
    if (report.path("newModelStarts").asInt() != 0)
      throw new IllegalStateException("native batch session reconstruction unexpectedly dispatched a job");
    report.put("newModelStarts", newStarts); return report;
  }

  private static OntologyRefinementInput.PreparedRead nativeCheckForProposal(ObjectNode goal, ObjectNode proposal) {
    if (OntologyRefinementMaterial.usesReadOnlyClaimReview(goal.path("sourceMap"))) return prepareBlindExistingClaimCheck(goal);
    String task = liveTaskKey(text(goal, "scopeRef"), "CHECK", 0);
    ObjectNode input = liveStageInput(liveObject(goal.path("input")), "CHECK", task, liveObject(goal.path("sourceMap")));
    input.set("actualProposal", proposal.deepCopy()); input.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    return OntologyRefinementMaterial.prepareScopedLive("CHECK", input, liveStageMap(liveObject(goal.path("sourceMap")), "CHECK", task));
  }

  /** Deliberately has no proposal parameter: this mode independently answers the frozen questions. */
  private static OntologyRefinementInput.PreparedRead prepareBlindExistingClaimCheck(ObjectNode goal) {
    String task = liveTaskKey(text(goal, "scopeRef"), "CHECK", 0);
    return OntologyRefinementMaterial.prepareScopedLive("CHECK", liveStageInput(liveObject(goal.path("input")), "CHECK", task, liveObject(goal.path("sourceMap"))),
        liveStageMap(liveObject(goal.path("sourceMap")), "CHECK", task));
  }

  /** Rebuild a completed READ/CHECK batch from exact captures; this path has no Provider. */
  public ObjectNode restoreCompletedNativeReviewBatch(AnalysisRunId runId,OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget,PrivateModelJobResultStore.ReadingBudgetBinding shared,
      ArrayNode goals,int maximum) {
    if(!store.isBoundTo(runId,"ontology-refinement") || goals.isEmpty())throw new IllegalArgumentException("completed native batch owner differs");
    try(var verification=store.openCompletedOntologyReadingVerification(shared)) {
      for(JsonNode value:goals) {
        ObjectNode goal=liveObject(value);if("BLOCKED".equals(goal.path("initialStage").asText()))continue;
        if(!"READ".equals(goal.path("initialStage").asText()) || !goal.path("stableIdentity").isNull())throw new IllegalArgumentException("completed native batch only restores reading pairs");
        ObjectNode map=liveObject(goal.path("sourceMap")),proposal;
        if(map.has("savedNativeProposal"))proposal=liveObject(OntologyReviewedComposition.reopenSavedNativeProposal(goal,store,shared,verification).at("/outcome/response"));
        else {
          String task=liveTaskKey(text(goal,"scopeRef"),"READ",0);
          var read=OntologyRefinementMaterial.prepareScopedLive("READ",liveStageInput(liveObject(goal.path("input")),"READ",task,map),liveStageMap(map,"READ",task));
          proposal=liveObject(completedNativeStage(runId,read,shared,verification).path("response"));
        }
        var check=nativeCheckForProposal(goal,proposal);completedNativeStage(runId,check,shared,verification);
      }
      ObjectNode report=executeScopedLive(runId,scope,budget,shared,null,goals,maximum,verification);
      if(report.path("newModelStarts").asInt(-1)!=0)throw new IllegalStateException("completed native batch dispatched");
      return report;
    }
  }

  private ObjectNode completedNativeStage(AnalysisRunId run,OntologyRefinementInput.PreparedRead prepared,
      PrivateModelJobResultStore.ReadingBudgetBinding shared,PrivateModelJobResultStore.CompletedOntologyReadingVerification verification) {
    String task=prepared.request().taskId(),stage=prepared.sourceMap().at("/scopedReadingTask/stage").asText();
    ObjectNode capture=OntologyReviewedComposition.authenticateNativeReading(store,run,task);
    verifyCompletedNativeStage(verification,store,shared,run,capture);
    liveAuthenticatePartial(store,task,stage,prepared.input(),prepared.sourceMap(),store.readOntologyStarted(task),store.readOntologyOutcome(task));
    return liveObject(capture.path("outcome"));
  }

  public ObjectNode executeScopedLive(AnalysisRunId runId,
      OntologyRefinementInput.Scope scope, OntologyRefinementInput.Budget budget,
      PrivateModelJobResultStore.ReadingBudgetBinding shared,
      OntologyBusinessRefiner refiner, ArrayNode generatedGoals, int maxNewStarts) {
    return executeScopedLive(runId,scope,budget,shared,refiner,generatedGoals,maxNewStarts,null);
  }
  private ObjectNode executeScopedLive(AnalysisRunId runId,
      OntologyRefinementInput.Scope scope, OntologyRefinementInput.Budget budget,
      PrivateModelJobResultStore.ReadingBudgetBinding shared,
      OntologyBusinessRefiner refiner, ArrayNode generatedGoals, int maxNewStarts,
      PrivateModelJobResultStore.CompletedOntologyReadingVerification verification) {
    if(refiner!=null)refiner.requireJournal(runId,store);
    else if(verification==null || !store.isBoundTo(runId,"ontology-refinement"))throw new IllegalArgumentException("completed native verification required");
    int allowed = nativeCampaignBound(store, shared, generatedGoals, maxNewStarts);
    if (maxNewStarts < 1 || maxNewStarts > allowed || generatedGoals.isEmpty())
      throw new IllegalArgumentException("scoped live start allowance invalid");
    ObjectNode report = JsonNodeFactory.instance.objectNode();
    ArrayNode sessions = report.putArray("sessions"), tasks = report.putArray("tasks"),
        dispositions = report.putArray("dispositions"), supplements = report.putArray("supplements");
    boolean audited = generatedGoals.get(0).at("/sourceMap/supplementAuthorization").isArray()
        || OntologyRefinementMaterial.usesReadOnlyClaimReview(generatedGoals.get(0).path("sourceMap"));
    ArrayNode decisions = audited ? report.putArray("scopeDecisionEvidence") : null;
    int[] initialCounts = liveExistingCounts(store, generatedGoals);
    int starts = initialCounts[1], attempts = initialCounts[0], newStarts = 0;
    Set<String> seenScopes = new HashSet<>();
    for (JsonNode value : generatedGoals) {
      ObjectNode goal = liveObject(value), base = liveObject(goal.path("input")).deepCopy(),
          map = liveObject(goal.path("sourceMap")).deepCopy();
      String scopeRef = text(goal, "scopeRef"), stage = text(goal, "initialStage");
      if ("BLOCKED".equals(stage)) {
        if (!seenScopes.add(scopeRef)) throw new IllegalArgumentException("duplicate scoped goal");
        dispositions.addObject().put("scopeRef", scopeRef).put("state", "BLOCKED")
            .put("reason", text(goal, "blockReason"));
        if (audited) decisions.addObject().put("scopeRef",scopeRef).put("state","BLOCKED")
            .put("startAttemptsAtDecision",attempts).put("maxNewStarts",maxNewStarts);
        continue;
      }
      if (!seenScopes.add(scopeRef) || !Set.of("READ", "CORRECT").contains(stage)
          || !scopeRef.equals(OntologyRefinementMaterial.usesSourceScopeIndependentReading(map)
              ? map.at("/scopedReadingTask/scopeRef").asText() : base.path("scopeRef").asText()))
        throw new IllegalArgumentException("scoped live goal invalid");
      String identity = goal.path("stableIdentity").isNull() ? null : goal.path("stableIdentity").asText();
      int round = goal.path("nextRound").asInt(1), sequence = 0;
      ObjectNode session = JsonNodeFactory.instance.objectNode().put("sessionRef", scopeRef);
      ArrayNode questionRefs = session.putArray("questionRefs"), readings = session.putArray("readings");
      for (JsonNode question : base.path("questions")) questionRefs.add(question.path("questionRef").asText());
      String state = "UNRESOLVED";
      ObjectNode quotaAtDecision = null;
      while (true) {
        boolean correcting = "CORRECT".equals(stage) || "READ".equals(stage) && identity != null;
        boolean inheritedRead = "READ".equals(stage) && sequence == 0 && map.has("savedNativeProposal");
        ObjectNode historical = inheritedRead ? OntologyReviewedComposition.reopenSavedNativeProposal(goal, store, shared,verification) : null;
        String task = inheritedRead ? text(liveObject(map.path("savedNativeProposal")), "sourceTask") : liveTaskKey(scopeRef, stage, "READ".equals(stage) ? 0 : round);
        String checkTask = liveTaskKey(scopeRef, "CHECK", sequence);
        int needed = (inheritedRead || store.readOntologyStarted(task).isPresent() ? 0 : 1)
            + (store.readOntologyStarted(checkTask).isPresent() ? 0 : 1);
        if (attempts + needed > maxNewStarts) { state = "NEW_START_LIMIT"; break; }
        if (correcting) {
          if (identity == null || !identity.matches("[0-9a-f]{64}") || round > nativeScopedRoundLimit(goal)) {
            state = "CORRECTION_ALLOWANCE_EXHAUSTED"; break;
          }
          ObjectNode quota = nativeScopedQuota(store,goal);
          if (quota.path("usedAttempts").asInt() >= nativeScopedRoundLimit(goal) && store.readOntologyStarted(task).isEmpty()) {
            quotaAtDecision = quota.deepCopy();
            state = "CORRECTION_ALLOWANCE_EXHAUSTED"; break;
          }
        }
        ObjectNode proposalInput = liveStageInput(base, stage, task, map);
        ObjectNode proposalMap = liveStageMap(map, stage, task);
        Map<String, OntologyBusinessRefiner.RecordCorrectionAttempt> attempt = Map.of();
        if (correcting) {
          proposalMap.putObject("recordCorrection").put("stableIdentity", identity).put("round", round);
          attempt = Map.of(task, round==4?new OntologyBusinessRefiner.RecordCorrectionAttempt(identity,round,nativeScopedSupplementalBinding(store,goal)):new OntologyBusinessRefiner.RecordCorrectionAttempt(identity, round));
        }
        var prepared = inheritedRead ? OntologyRefinementMaterial.prepareScopedLive("READ", liveNativeInput(historical), liveObject(historical.at("/outcome/metadata/sourceMap")))
            : OntologyRefinementMaterial.prepareScopedLive(stage, proposalInput, proposalMap);
        boolean existed = inheritedRead || store.readOntologyStarted(task).isPresent();
        ObjectNode result = inheritedRead ? liveObject(historical.path("outcome")) : refiner==null?completedNativeStage(runId,prepared,shared,verification):refiner.executeScopedLive(scope, budget, List.of(prepared), attempt, shared).get(0).toJson();
        if (!inheritedRead && !existed && store.readOntologyStarted(task).isPresent()) {
          attempts++;
          if (liveConfirmedStart(result)) { starts++; newStarts++; }
        }
        if (!inheritedRead) tasks.add(task);
        if (!result.at("/metadata/structureValid").asBoolean()
            || !result.at("/metadata/requestEnded").asBoolean()) {
          state = "PROPOSAL_NOT_COMPLETE"; break;
        }
        ObjectNode proposal;
        try { proposal = OntologyRefinementMaterial.parseScopedLive(prepared,
            CANONICAL.encodeCanonical(liveObject(result.path("response")))); }
        catch (IllegalArgumentException invalid) { state = "PROPOSAL_RECORD_INVALID"; break; }
        String terminalProposal = relationSetTerminalProposal(prepared, proposal);
        if (terminalProposal != null) {
          // The completed proposal remains in the native journal; it is not an adoptable pair.
          state = terminalProposal; break;
        }
        boolean retainedRead=OntologyRefinementMaterial.usesIndependentCandidateReading(map);
        if(retainedRead)readings.add(inheritedRead?historical:OntologyReviewedComposition.authenticateNativeReading(store,runId,task));
        sequence++;
        ObjectNode checkInput = liveStageInput(proposalInput, "CHECK", checkTask, map);
        if (!OntologyRefinementMaterial.usesReadOnlyClaimReview(map)) {
          checkInput.set("actualProposal", proposal.deepCopy());
          checkInput.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
        }
        var checkPrepared = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput,
            liveStageMap(map, "CHECK", checkTask));
        existed = store.readOntologyStarted(checkTask).isPresent();
        ObjectNode checked = refiner==null?completedNativeStage(runId,checkPrepared,shared,verification):refiner.executeScopedLive(scope, budget, List.of(checkPrepared), Map.of(), shared).get(0).toJson();
        if (!existed && store.readOntologyStarted(checkTask).isPresent()) {
          attempts++;
          if (liveConfirmedStart(checked)) { starts++; newStarts++; }
        }
        tasks.add(checkTask);
        if (!checked.at("/metadata/structureValid").asBoolean()
            || !checked.at("/metadata/requestEnded").asBoolean()) { state = "CHECK_NOT_COMPLETE"; break; }
        ObjectNode review;
        try { review = OntologyRefinementMaterial.parseScopedLive(checkPrepared,
            CANONICAL.encodeCanonical(liveObject(checked.path("response")))); }
        catch (IllegalArgumentException invalid) { state = "CHECK_RECORD_INVALID"; break; }
        if(!retainedRead)readings.add(inheritedRead ? historical : OntologyReviewedComposition.authenticateNativeReading(store, runId, task));
        readings.add(OntologyReviewedComposition.authenticateNativeReading(store, runId, checkTask));
        if (OntologyRefinementMaterial.usesReadOnlyClaimReview(map)) { state = "CHECKED"; break; }
        ArrayNode errors = JsonNodeFactory.instance.arrayNode();
        boolean finiteRelationSet = OntologyRefinementMaterial.usesRelationSetRepair(checkPrepared.sourceMap())
            && "INDEPENDENTLY_ACCEPTED_SUBGRAPH".equals(checkPrepared.input().at("/replacementSubject/subject").asText());
        if(!finiteRelationSet)review.path("atomicReviews").fields().forEachRemaining(e -> {
          if (!"ACCEPT".equals(e.getValue().path("decision").asText()))
            errors.addObject().put("atomRef", e.getKey()).put("problem", e.getValue().path("reason").asText())
                .put("decision", e.getValue().path("decision").asText());
        });
        review.path("unansweredRequirements").fields().forEachRemaining(e -> {
          for (JsonNode missing : e.getValue())
            errors.addObject().put("questionRef", e.getKey()).put("problem", missing.path("explanation").asText())
                .put("originalFragment", missing.path("originalFragment").asText());
        });
        if (typedScopedProtocol(proposalMap)) {
          errors.addAll(OntologyRefinementMaterial.validateTypedScopedProposalIssues(prepared, proposal));
          errors.addAll(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checkPrepared, review));
        }
        Map<String, Set<String>> sourceRequests = new LinkedHashMap<>();
        proposal.path("questionAnswers").fields().forEachRemaining(e -> {
          for (JsonNode missing : e.getValue().path("missingSources"))
            sourceRequests.computeIfAbsent(missing.asText(), ignored -> new LinkedHashSet<>()).add(e.getKey());
        });
        if (!sourceRequests.isEmpty()) {
          ArrayNode missing = liveSupplement(base, map, sourceRequests, supplements, scopeRef, task,
              sha256(CANONICAL.encodeCanonical(proposal).copyToByteArray()));
          if (!missing.isEmpty()) { state = "NEEDS_SOURCE"; break; }
        }
        boolean unanswered = false;
        for (JsonNode answer : proposal.path("questionAnswers"))
          if (Set.of("UNRESOLVED", "NEEDS_SOURCE").contains(answer.path("outcome").asText())
              || answer.path("items").isEmpty()) unanswered = true;
        if (errors.isEmpty() && sourceRequests.isEmpty()) { state = unanswered ? "UNRESOLVED" : "CHECKED"; break; }
        if (nativeRecordRequiresNewAuthority(checkPrepared,review)) {
          state = "NEEDS_SOURCE".equals(review.at("/recordReview/decision").asText()) ? "NEEDS_SOURCE" : "UNRESOLVED";
          break;
        }
        if (identity == null) { state = "CORRECTION_ORIGIN_REQUIRED"; break; }
        if(correcting && round==4 && nativeScopedRoundLimit(goal)==4) {
          quotaAtDecision=nativeScopedQuota(store,goal);state="CORRECTION_ALLOWANCE_EXHAUSTED";break;
        }
        base.set("priorProposal", proposal.deepCopy()); base.set("errors", errors);
        ArrayNode locks=base.putArray("lockedRecordRefs");
        if (typedScopedProtocol(proposalMap)) {
          Set<String> editable=new HashSet<>();
          for(JsonNode permission:base.path("allowedChanges"))
            if(!permission.path("statementKinds").isEmpty())editable.add(permission.path("recordRef").asText());
          for(JsonNode record:base.path("records"))
            if(!editable.contains(record.path("recordRef").asText()))locks.add(record.path("recordRef").asText());
        }
        // The finite field menu is unchanged; unrelated records are never writable.
        if (correcting) round++;
        stage = "CORRECT";
      }
      if (!readings.isEmpty()) sessions.add(session);
      dispositions.addObject().put("scopeRef", scopeRef).put("state", state);
      if (audited) {
        ObjectNode decision = decisions.addObject().put("scopeRef",scopeRef).put("state",state)
            .put("startAttemptsAtDecision",attempts).put("maxNewStarts",maxNewStarts).put("nextRound",round);
        if (quotaAtDecision == null) decision.putNull("correctionQuota"); else decision.set("correctionQuota",quotaAtDecision);
      }
    }
    report.put("modelStarts", starts).put("newModelStarts", newStarts).put("startAttempts", attempts)
        .put("unknownStarts", liveExistingCounts(store, generatedGoals)[2]);
    return report;
  }

  private static String relationSetTerminalProposal(
      OntologyRefinementInput.PreparedRead prepared, ObjectNode proposal) {
    if (!OntologyRefinementMaterial.usesRelationSetRepair(prepared.sourceMap())
        || !"CORRECT".equals(prepared.sourceMap().at("/scopedReadingTask/stage").asText())
        || proposal.path("questionAnswers").size() != 1) return null;
    String outcome = proposal.path("questionAnswers").elements().next().path("outcome").asText();
    return Set.of("NEEDS_SOURCE", "UNRESOLVED").contains(outcome) ? outcome : null;
  }

  /** Do not spend further starts on problems the frozen patch menu cannot change. */
  private static boolean nativeRecordRequiresNewAuthority(OntologyRefinementInput.PreparedRead check,ObjectNode review) {
    if(OntologyRefinementMaterial.usesRelationSetRepair(check.sourceMap()))return false;
    review=OntologyRefinementMaterial.nativeReviewForAdoption(check,review);
    ObjectNode map=check.sourceMap();
    if(!OntologyNativeReadingHandoff.usesBusinessUseContexts(map.path("nativeReadingRepresentation").asText())
        || !map.has("nativeRepairPolicy"))return false;
    JsonNode whole=review.path("recordReview");
    ArrayNode open=JsonNodeFactory.instance.arrayNode();
    for(JsonNode issue:whole.path("remainingIssues"))open.add(issue.deepCopy());
    String root=map.at("/nativeRepairPolicy/recordPath").asText();
    for(JsonNode known:check.input().path("knownIssues"))if(!"RESOLVED".equals(whole.path("knownIssueDispositions").path(known.path("issueRef").asText()).asText())) {
      String path=known.path("fieldPath").asText();if(path.startsWith(root+"/"))path=path.substring(root.length());
      open.addObject().put("fieldPath",path);
    }
    if(open.isEmpty())return !"ACCEPT".equals(whole.path("decision").asText());
    for(JsonNode issue:open) {
      String path=issue.path("fieldPath").asText();boolean writable=false;
      for(JsonNode allowed:map.at("/nativeRepairPolicy/allowedFieldPaths"))
        if(path.equals(allowed.asText()) || path.startsWith(allowed.asText()+"/"))writable=true;
      if(!writable)return true;
    }
    return false;
  }

  private static String liveTaskKey(String scope, String stage, int ordinal) {
    return "scoped-live-" + stage.toLowerCase(java.util.Locale.ROOT) + "-"
        + sha256((scope + "\n" + stage + "\n" + ordinal).getBytes(StandardCharsets.UTF_8));
  }

  /** Enumeration bound only; actual fourth execution/reopen requires the registered Store token. */
  static int nativeScopedRoundLimit(JsonNode goal) {
    JsonNode descriptor=goal.at("/sourceMap/nativeSupplementalCorrectionAllowance");
    return descriptor.isObject() && descriptor.path("stableIdentity").equals(goal.path("stableIdentity"))
        && OntologyRefinementMaterial.usesMechanicallyGroundedActualUseStrategy(goal.at("/sourceMap/nativeCurrentValidation").asText())?4:3;
  }

  static PrivateModelJobResultStore.SupplementalCorrectionBinding nativeScopedSupplementalBinding(PrivateModelJobResultStore store,JsonNode goal) {
    if(nativeScopedRoundLimit(goal)!=4)throw new IllegalArgumentException("supplemental correction not bound");
    var binding=store.reopenOntologySupplementalCorrectionAllowance(liveObject(goal.at("/sourceMap/nativeSupplementalCorrectionAllowance")));
    if(!OntologyBusinessRefiner.supplementalCorrectionScope(binding).equals(goal.path("scopeRef").asText()))
      throw new IllegalArgumentException("supplemental correction scope differs");
    return binding;
  }

  private static ObjectNode nativeScopedQuota(PrivateModelJobResultStore store,JsonNode goal) {
    return nativeScopedRoundLimit(goal)==4?store.ontologySupplementalCorrectionSnapshot(nativeScopedSupplementalBinding(store,goal))
        :store.ontologyRefinementRecordAttemptSnapshot(goal.path("stableIdentity").asText(),3);
  }

  private static int[] liveExistingCounts(PrivateModelJobResultStore store, ArrayNode goals) {
    Set<String> tasks = new HashSet<>(); int starts = 0, attempts = 0, unknown = 0;
    for (JsonNode goal : goals) {
      if ("BLOCKED".equals(goal.path("initialStage").asText())) continue;
      String scope = goal.path("scopeRef").asText(); int round = goal.path("nextRound").asInt(1);
      if ("READ".equals(goal.path("initialStage").asText())) {
        if (!goal.path("sourceMap").has("savedNativeProposal")) tasks.add(liveTaskKey(scope, "READ", 0));
        if (!goal.path("stableIdentity").isNull() && !goal.path("stableIdentity").isMissingNode()) round++;
      }
      for (int r = round; r <= nativeScopedRoundLimit(goal); r++) tasks.add(liveTaskKey(scope, "CORRECT", r));
      for (int c = 0; c < 4; c++) tasks.add(liveTaskKey(scope, "CHECK", c));
    }
    for (String task : tasks) if (store.readOntologyStarted(task).isPresent()) {
      attempts++; var outcome = store.readOntologyOutcome(task);
      if (outcome.isPresent()) {
        boolean confirmed = liveConfirmedStart(outcome.get());
        if (confirmed) starts++;
        else if (!outcome.get().at("/metadata/requestEnded").asBoolean()) unknown++;
      } else {
        var raw = store.readOntologyRaw(task);
        if (raw.isPresent() && raw.get().status() == org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.Status.COMPLETE) starts++;
        else unknown++;
      }
    }
    return new int[] {attempts, starts, unknown};
  }

  private static boolean liveConfirmedStart(ObjectNode outcome) {
    return outcome.at("/metadata/requestStarted").asBoolean()
        || "COMPLETE".equals(outcome.at("/metadata/rawCaptureStatus").asText());
  }

  private static int nativeCampaignBound(PrivateModelJobResultStore store,
      PrivateModelJobResultStore.ReadingBudgetBinding shared, ArrayNode goals, int limit) {
    boolean nativeGoals = !goals.isEmpty();
    for (JsonNode goal : goals) nativeGoals &= Set.of("native-first-reading-review", "issue-guided-native-review", "issue-guided-native-repair")
        .contains(goal.at("/sourceMap/scopedReadingTask/protocolVersion").asText());
    if (!nativeGoals || shared == null
        || (!shared.isAuthorizedCampaign() && !readingDrivenReviewGoals(goals))) return 10;
    if (limit < 1 || limit > shared.maxStarts()) throw new IllegalArgumentException("native campaign start allowance differs");
    store.ontologyReadingBudget(shared);
    return shared.maxStarts();
  }

  /** Ordinary independent opinions consume the already authenticated shared allowance. */
  private static boolean readingDrivenReviewGoals(ArrayNode goals) {
    if (goals.isEmpty()) return false;
    for (JsonNode goal : goals)
      if (!OntologyRefinementMaterial.usesOrdinaryIndependentReading(goal.path("sourceMap"))) return false;
    return true;
  }

  /** Native campaign reopen is bounded by the same authenticated frozen allowance as dispatch. */
  public static ArrayNode reopenScopedLiveSessions(PrivateModelJobResultStore store,
      AnalysisRunId runId, ArrayNode frozenGoals, ObjectNode report,
      PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts) {
    int allowed = nativeCampaignBound(store, shared, frozenGoals, maxNewStarts);
    if (shared == null || (!shared.isAuthorizedCampaign() && !readingDrivenReviewGoals(frozenGoals)) || allowed != shared.maxStarts()
        || maxNewStarts < 1 || maxNewStarts > allowed)
      throw new IllegalArgumentException("native campaign reopen binding differs");
    try(var verification=store.openCompletedOntologyReadingVerification(shared)) {
      return reopenScopedLiveSessionsWithin(store,runId,frozenGoals,report,maxNewStarts,shared,verification);
    }
  }

  /** Fresh read of a finite run: a control report selects no values and grants no acceptance. */
  public static ArrayNode reopenScopedLiveSessions(PrivateModelJobResultStore store,
      AnalysisRunId runId, ArrayNode frozenGoals, ObjectNode report) {
    return reopenScopedLiveSessionsWithin(store, runId, frozenGoals, report, 10);
  }

  private static ArrayNode reopenScopedLiveSessionsWithin(PrivateModelJobResultStore store,
      AnalysisRunId runId, ArrayNode frozenGoals, ObjectNode report, int maxNewStarts) {
    return reopenScopedLiveSessionsWithin(store,runId,frozenGoals,report,maxNewStarts,null,null);
  }
  private static ArrayNode reopenScopedLiveSessionsWithin(PrivateModelJobResultStore store,
      AnalysisRunId runId,ArrayNode frozenGoals,ObjectNode report,int maxNewStarts,
      PrivateModelJobResultStore.ReadingBudgetBinding shared,PrivateModelJobResultStore.CompletedOntologyReadingVerification verification) {
    if (!store.isBoundTo(runId, "ontology-refinement"))
      throw new IllegalArgumentException("scoped live journal binding differs");
    ArrayNode sessions = JsonNodeFactory.instance.arrayNode(), actualTasks = JsonNodeFactory.instance.arrayNode();
    int physicalStarts = 0;
    Set<String> scopes = new HashSet<>();
    for (JsonNode value : frozenGoals) {
      ObjectNode goal = liveObject(value), initial = liveObject(goal.path("input"));
      String scope = text(goal, "scopeRef"), initialStage = text(goal, "initialStage");
      if (!scopes.add(scope)) throw new IllegalArgumentException("duplicate frozen scoped goal");
      if ("BLOCKED".equals(initialStage)) continue;
      int round = goal.path("nextRound").asInt(1);
      ObjectNode session = JsonNodeFactory.instance.objectNode().put("sessionRef", scope);
      ArrayNode questions = session.putArray("questionRefs"), readings = session.putArray("readings");
      for (JsonNode question : initial.path("questions")) questions.add(question.path("questionRef").asText());
      ObjectNode previousProposal = null;
      ObjectNode replayGoal = goal.deepCopy();
      ObjectNode replayBase = liveObject(replayGoal.path("input"));
      ObjectNode replayMap = replayGoal.path("sourceMap").isObject()
          ? liveObject(replayGoal.path("sourceMap")) : JsonNodeFactory.instance.objectNode();
      for (int sequence = 0; sequence < 4; sequence++) {
        String stage = sequence == 0 ? initialStage : "CORRECT";
        if (stage.equals("CORRECT") && round > nativeScopedRoundLimit(goal)) break;
        boolean inheritedRead = sequence == 0 && "READ".equals(stage) && replayMap.has("savedNativeProposal");
        ObjectNode historical = inheritedRead ? OntologyReviewedComposition.reopenSavedNativeProposal(goal, store, shared,verification) : null;
        String task = inheritedRead ? replayMap.at("/savedNativeProposal/sourceTask").asText() : liveTaskKey(scope, stage, stage.equals("READ") ? 0 : round++);
        boolean correctionBound = "CORRECT".equals(stage)
            || "READ".equals(stage) && goal.path("stableIdentity").isTextual();
        if (stage.equals("READ") && correctionBound) round++;
        var started = inheritedRead ? java.util.Optional.of(liveObject(historical.path("started"))) : store.readOntologyStarted(task);
        var outcome = inheritedRead ? java.util.Optional.of(liveObject(historical.path("outcome"))) : store.readOntologyOutcome(task);
        if (started.isEmpty() && outcome.isEmpty()) break;
        if (!inheritedRead) actualTasks.add(task);
        if (!inheritedRead && started.isPresent()) physicalStarts++;
        if (outcome.isEmpty() || !outcome.get().at("/metadata/structureValid").asBoolean()
            || !outcome.get().at("/metadata/requestEnded").asBoolean()) {
          if (replayMap.path("supplementAuthorization").isArray()) {
            ObjectNode expectedMap = liveStageMap(replayMap, stage, task);
            if (correctionBound) expectedMap.putObject("recordCorrection")
                .put("stableIdentity", text(goal,"stableIdentity")).put("round", round - 1);
            liveAuthenticatePartial(store, task, stage, liveStageInput(replayBase, stage, task, replayMap), expectedMap, started, outcome);
          }
          break;
        }
        ObjectNode row = inheritedRead ? historical : OntologyReviewedComposition.authenticateNativeReading(store, runId, task);
        if(!inheritedRead&&verification!=null)verifyCompletedNativeStage(verification,store,shared,runId,row);
        if (!inheritedRead) liveRequireFrozenTask(replayGoal, row, stage, task);
        ObjectNode input = liveNativeInput(row);
        if (!inheritedRead) liveRequireFrozenContext(goal, input);
        if (!inheritedRead && replayMap.path("supplementAuthorization").isArray()) {
          liveRequireReplayedSources(replayBase, input);
          if (!input.equals(liveStageInput(replayBase, stage, task, replayMap)))
            throw new IllegalArgumentException("scoped live stage input differs from replay");
        }
        if (stage.equals("CORRECT")) {
          JsonNode expected = previousProposal == null ? initial.path("priorProposal") : previousProposal;
          if (!input.path("priorProposal").equals(expected))
            throw new IllegalArgumentException("scoped correction prior proposal differs");
        }
        if (correctionBound) {
          JsonNode marker = row.at("/outcome/metadata/sourceMap/recordCorrection");
          if (!goal.path("stableIdentity").equals(marker.path("stableIdentity"))
              || marker.path("round").asInt(-1) != round - 1)
            throw new IllegalArgumentException("scoped correction origin differs");
          if(marker.path("round").asInt()==4) {
            var supplemental=nativeScopedSupplementalBinding(store,goal);
            ObjectNode origin=store.ontologySupplementalCorrectionOrigin(supplemental).orElseThrow(()->new IllegalArgumentException("supplemental correction origin missing"));
            if(!runId.value().equals(origin.path("runId").asText()) || !task.equals(origin.path("taskKey").asText())
                || !row.at("/started/inputFingerprint").equals(origin.path("inputFingerprint"))
                || !supplemental.descriptor().equals(row.at("/outcome/metadata/sourceMap/nativeSupplementalCorrectionAllowance")))
              throw new IllegalArgumentException("supplemental correction origin differs");
          }
        }
        if (!inheritedRead && (replayMap.path("supplementAuthorization").isArray()
            || OntologyRefinementMaterial.usesIndependentCandidateReading(replayMap))) {
          try {
            var prepared = OntologyRefinementMaterial.prepareScopedLive(stage, input, liveObject(row.at("/outcome/metadata/sourceMap")));
            OntologyRefinementMaterial.parseScopedLive(prepared, CANONICAL.encodeCanonical(liveObject(row.at("/outcome/response"))));
          } catch (IllegalArgumentException malformed) { break; }
        }
        boolean retainedRead=OntologyRefinementMaterial.usesIndependentCandidateReading(replayMap);
        if(retainedRead)readings.add(row);
        String checkTask = liveTaskKey(scope, "CHECK", sequence);
        var checkStarted = store.readOntologyStarted(checkTask);
        var checkOutcome = store.readOntologyOutcome(checkTask);
        if (checkStarted.isEmpty() && checkOutcome.isEmpty()) break;
        actualTasks.add(checkTask);
        if (checkStarted.isPresent()) physicalStarts++;
        if (checkOutcome.isEmpty() || !checkOutcome.get().at("/metadata/structureValid").asBoolean()
            || !checkOutcome.get().at("/metadata/requestEnded").asBoolean()) {
          if (replayMap.path("supplementAuthorization").isArray()) {
            ObjectNode checkInput = liveStageInput(inheritedRead ? replayBase : input, "CHECK", checkTask, replayMap);
            checkInput.set("actualProposal", row.at("/outcome/response").deepCopy());
            checkInput.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(liveObject(row.at("/outcome/response"))));
            liveAuthenticatePartial(store, checkTask, "CHECK", checkInput,
                liveStageMap(replayMap, "CHECK", checkTask), checkStarted, checkOutcome);
          }
          break;
        }
        ObjectNode check = OntologyReviewedComposition.authenticateNativeReading(store, runId, checkTask);
        if(verification!=null)verifyCompletedNativeStage(verification,store,shared,runId,check);
        liveRequireFrozenTask(replayGoal, check, "CHECK", checkTask);
        liveRequireFrozenContext(goal, liveNativeInput(check));
        if (replayMap.path("supplementAuthorization").isArray()) {
          liveRequireReplayedSources(replayBase, liveNativeInput(check));
          ObjectNode expectedCheck = liveStageInput(inheritedRead ? replayBase : input, "CHECK", checkTask, replayMap);
          expectedCheck.set("actualProposal", row.at("/outcome/response").deepCopy());
          expectedCheck.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(liveObject(row.at("/outcome/response"))));
          if (!expectedCheck.equals(liveNativeInput(check))) throw new IllegalArgumentException("scoped check input differs from replay");
        }
        ObjectNode proposal = liveObject(row.at("/outcome/response"));
        ObjectNode checkInput = liveNativeInput(check);
        if (OntologyRefinementMaterial.usesReadOnlyClaimReview(replayMap)) {
          liveRequireFrozenContext(goal, checkInput);
          var checked = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput, liveObject(check.at("/outcome/metadata/sourceMap")));
          try {
            OntologyRefinementMaterial.parseScopedLive(checked, CANONICAL.encodeCanonical(liveObject(check.at("/outcome/response"))));
          } catch (IllegalArgumentException malformed) {
            if (OntologyRefinementMaterial.usesIndependentCandidateReading(replayMap)) break;
            throw malformed;
          }
        } else if (!checkInput.path("actualProposal").equals(proposal)
            || !checkInput.path("atoms").equals(OntologyRefinementMaterial.scopedLiveAtoms(proposal)))
          throw new IllegalArgumentException("scoped check proposal differs");
        if (replayMap.path("supplementAuthorization").isArray()) {
          try {
            var checked = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput, liveObject(check.at("/outcome/metadata/sourceMap")));
            OntologyRefinementMaterial.parseScopedLive(checked, CANONICAL.encodeCanonical(liveObject(check.at("/outcome/response"))));
          } catch (IllegalArgumentException malformed) { break; }
        }
        if(!retainedRead)readings.add(row); readings.add(check); previousProposal = proposal;
        if (OntologyRefinementMaterial.usesReadOnlyClaimReview(replayMap)) break;
        if (replayMap.path("supplementAuthorization").isArray()) {
          Map<String, Set<String>> requested = new LinkedHashMap<>();
          proposal.path("questionAnswers").fields().forEachRemaining(e -> {
            for (JsonNode missing : e.getValue().path("missingSources"))
              requested.computeIfAbsent(missing.asText(), ignored -> new LinkedHashSet<>()).add(e.getKey());
          });
          if (!liveSupplement(replayBase, replayMap, requested, JsonNodeFactory.instance.arrayNode(), scope, task,
              sha256(CANONICAL.encodeCanonical(proposal).copyToByteArray())).isEmpty()) break;
          var prepared = OntologyRefinementMaterial.prepareScopedLive(stage, input, liveObject(row.at("/outcome/metadata/sourceMap")));
          var checked = OntologyRefinementMaterial.prepareScopedLive("CHECK", checkInput, liveObject(check.at("/outcome/metadata/sourceMap")));
          liveReplayFeedback(replayBase, proposal, liveObject(check.at("/outcome/response")), prepared, checked);
        }
      }
      if (!readings.isEmpty()) sessions.add(session);
    }
    int[] counts = liveExistingCounts(store, frozenGoals);
    if (!actualTasks.equals(report.path("tasks")) || physicalStarts != report.path("startAttempts").asInt(-1)
        || counts[1] != report.path("modelStarts").asInt(-1)
        || counts[2] != report.path("unknownStarts").asInt(-1)
        || physicalStarts > maxNewStarts)
      throw new IllegalArgumentException("scoped live report differs from native jobs");
    return sessions;
  }

  private static void verifyCompletedNativeStage(PrivateModelJobResultStore.CompletedOntologyReadingVerification proof,
      PrivateModelJobResultStore store,PrivateModelJobResultStore.ReadingBudgetBinding shared,AnalysisRunId run,ObjectNode row) {
    String task=row.at("/outcome/taskKey").asText(),fingerprint=row.at("/started/inputFingerprint").asText();
    JsonNode marker=row.at("/outcome/metadata/sourceMap/recordCorrection");
    if(marker.isObject())proof.verifyRecordStart(store,shared,marker.path("stableIdentity").asText(),
        store.ontologyReadingAttemptKey("ontology-refinement",task,fingerprint));
    else proof.verifyStart(store,shared,run,task,fingerprint);
  }

  /** Rebuilds bounded per-scope observations from frozen goals and native journal evidence. */
  public static ArrayNode reopenScopedLiveObservations(PrivateModelJobResultStore store,
      AnalysisRunId runId, ArrayNode goals, ObjectNode report, int maxNewStarts) {
    return reopenScopedObservationsWithin(store, runId, goals, report, maxNewStarts, 10,
        reopenScopedLiveSessions(store, runId, goals, report));
  }

  public static ArrayNode reopenScopedLiveObservations(PrivateModelJobResultStore store,
      AnalysisRunId runId, ArrayNode goals, ObjectNode report,
      PrivateModelJobResultStore.ReadingBudgetBinding shared, int maxNewStarts) {
    ArrayNode sessions = reopenScopedLiveSessions(store, runId, goals, report, shared, maxNewStarts);
    return reopenScopedObservationsWithin(store, runId, goals, report, maxNewStarts, shared.maxStarts(), sessions);
  }

  private static ArrayNode reopenScopedObservationsWithin(PrivateModelJobResultStore store,
      AnalysisRunId runId, ArrayNode goals, ObjectNode report, int maxNewStarts, int allowed,
      ArrayNode sessions) {
    if (maxNewStarts < 1 || maxNewStarts > allowed || report.path("dispositions").size() != goals.size())
      throw new IllegalArgumentException("scoped observation bounds differ");
    Map<String,JsonNode> sessionByScope = new LinkedHashMap<>();
    for (JsonNode session : sessions) sessionByScope.put(session.path("sessionRef").asText(), session);
    ArrayNode result = JsonNodeFactory.instance.arrayNode();
    Set<String> allTasks = new HashSet<>();
    for (JsonNode task : report.path("tasks")) if (!task.isTextual() || !allTasks.add(task.asText()))
      throw new IllegalArgumentException("scoped observation tasks invalid");
    for (int i=0; i<goals.size(); i++) {
      ObjectNode goal = liveObject(goals.get(i)), saved = liveObject(report.path("dispositions").get(i));
      String scope = text(goal,"scopeRef"), state = text(saved,"state");
      if (!scope.equals(text(saved,"scopeRef"))) throw new IllegalArgumentException("scoped observation order differs");
      JsonNode decisions = report.path("scopeDecisionEvidence");
      if (!decisions.isArray() || decisions.size()!=goals.size()) throw new IllegalArgumentException("scoped decision evidence missing");
      ObjectNode decision = liveObject(decisions.get(i));
      if (!scope.equals(text(decision,"scopeRef")) || !state.equals(text(decision,"state"))
          || decision.path("maxNewStarts").asInt(-1)!=maxNewStarts
          || !decision.path("startAttemptsAtDecision").isIntegralNumber()
          || decision.path("startAttemptsAtDecision").asInt(-1)<0
          || decision.path("startAttemptsAtDecision").asInt(-1)>report.path("startAttempts").asInt(-1))
        throw new IllegalArgumentException("scoped decision evidence differs");
      ObjectNode observation = result.addObject().put("scopeRef",scope);
      if(OntologyRefinementMaterial.usesIndependentCandidateReading(goal.path("sourceMap")))
        observation.put("sourceTaskRef",text(liveObject(goal.path("sourceMap").path("preciseReadingAuthority")),"materialTaskRef"));
      else observation.set("questions",goal.path("input").path("questions").deepCopy());
      if (!"BLOCKED".equals(goal.path("initialStage").asText())) {
        int expectedRound = goal.path("nextRound").asInt(-1);
        JsonNode session = sessionByScope.get(scope);
        if (session != null) for (int n=0;n<session.path("readings").size();n+=2) {
          String stage = session.path("readings").get(n).at("/outcome/metadata/sourceMap/scopedReadingTask/stage").asText();
          if ("CORRECT".equals(stage) || "READ".equals(stage) && goal.path("stableIdentity").isTextual()) {
            // The loop advances only when it continues after this pair.
            boolean terminalSupplement=nativeScopedRoundLimit(goal)==4 && expectedRound==4 && "CORRECTION_ALLOWANCE_EXHAUSTED".equals(state) && n+2>=session.path("readings").size();
            if (!terminalSupplement && (n+2<session.path("readings").size() || !Set.of("CHECKED","UNRESOLVED","NEEDS_SOURCE").contains(state))) expectedRound++;
          }
        }
        if (decision.path("nextRound").asInt(-1)!=expectedRound) throw new IllegalArgumentException("scoped decision round differs");
      }
      ArrayNode refs = observation.putArray("taskRefs"), witnesses = observation.putArray("taskWitnesses");
      int round = goal.path("nextRound").asInt(1);
      List<String> possible = new ArrayList<>();
      if ("READ".equals(goal.path("initialStage").asText())) {
        possible.add(liveTaskKey(scope,"READ",0));
        if (goal.path("stableIdentity").isTextual()) round++;
      }
      for (int n=round; n<=nativeScopedRoundLimit(goal); n++) possible.add(liveTaskKey(scope,"CORRECT",n));
      for (int n=0; n<4; n++) possible.add(liveTaskKey(scope,"CHECK",n));
      String last = null;
      for (JsonNode task : report.path("tasks")) if (possible.contains(task.asText())) {
        String key = task.asText(); refs.add(key); last = key;
        var started = store.readOntologyStarted(runId,key); var outcome = store.readOntologyOutcome(runId,key);
        var raw = store.readOntologyRaw(runId,key);
        ObjectNode witness = witnesses.addObject().put("taskRef",key);
        if (started.isPresent()) witness.put("startedSha256", sha256(CANONICAL.encodeCanonical(started.orElseThrow()).copyToByteArray()));
        else witness.putNull("startedSha256");
        if (outcome.isPresent()) witness.put("outcomeSha256", sha256(CANONICAL.encodeCanonical(outcome.orElseThrow()).copyToByteArray()));
        else witness.putNull("outcomeSha256");
        witness.put("rawStatus",raw.isPresent()?raw.orElseThrow().status().name():"NOT_AVAILABLE");
        JsonNode fingerprint = started.isPresent() ? started.orElseThrow().path("inputFingerprint")
            : outcome.isPresent() ? outcome.orElseThrow().at("/metadata/inputFingerprint") : JsonNodeFactory.instance.missingNode();
        if (!fingerprint.isTextual() || !fingerprint.asText().matches("[0-9a-f]{64}"))
          throw new IllegalArgumentException("scoped observation fingerprint missing");
        witness.put("inputFingerprint", fingerprint.asText());
        if (raw.isPresent() && raw.orElseThrow().capturedUtf8() != null)
          witness.put("rawSha256",sha256(raw.orElseThrow().capturedUtf8().copyToByteArray()));
        else witness.putNull("rawSha256");
      }
      String kind, reason;
      if ("BLOCKED".equals(goal.path("initialStage").asText())) {
        if (!"BLOCKED".equals(state) || !text(goal,"blockReason").equals(text(saved,"reason")) || last != null)
          throw new IllegalArgumentException("scoped frozen block differs");
        kind = "BLOCKED"; reason = text(goal,"blockReason");
      } else if (last == null) {
        if ("CORRECTION_ALLOWANCE_EXHAUSTED".equals(state)) {
          liveRequireCorrectionExhausted(store, goal, decision);
          kind = "NOT_DISPATCHED"; reason = state;
        } else {
        if (!"NEW_START_LIMIT".equals(state) || decision.path("startAttemptsAtDecision").asInt(-1)
            + liveLimitNeeded(store,runId,goal,decision,sessionByScope.get(scope)) <= maxNewStarts)
          throw new IllegalArgumentException("scoped undispatched reason cannot be authenticated");
        kind = "NOT_DISPATCHED"; reason = "NEW_START_LIMIT";
        }
      } else {
        var started = store.readOntologyStarted(runId,last); var outcome = store.readOntologyOutcome(runId,last);
        boolean checkTask = last.startsWith("scoped-live-check-");
        JsonNode reviewedSession = sessionByScope.get(scope);
        boolean lastIsReviewedCheck = checkTask && reviewedSession != null && !reviewedSession.path("readings").isEmpty()
            && last.equals(reviewedSession.path("readings").get(reviewedSession.path("readings").size()-1).at("/outcome/taskKey").asText());
        String incompleteState = checkTask ? "CHECK_NOT_COMPLETE" : "PROPOSAL_NOT_COMPLETE";
        if (started.isEmpty()) {
          if (!incompleteState.equals(state)) throw new IllegalArgumentException("scoped reservation disposition differs");
          if (outcome.isEmpty() || outcome.orElseThrow().at("/metadata/requestStarted").asBoolean()
              || outcome.orElseThrow().at("/metadata/requestEnded").asBoolean()
              || outcome.orElseThrow().path("diagnostics").size() != 1) throw new IllegalArgumentException("scoped reservation outcome invalid");
          reason = outcome.orElseThrow().at("/diagnostics/0/code").asText();
          if (!Set.of("ONTOLOGY_READING_REQUEST_ALREADY_RESERVED", "ONTOLOGY_READING_LOGICAL_TASK_IN_FLIGHT",
              "ONTOLOGY_READING_BUDGET_EXHAUSTED", "ONTOLOGY_READING_CONCURRENCY_EXHAUSTED",
              "ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_ALREADY_RESERVED", "ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_EXHAUSTED").contains(reason))
            throw new IllegalArgumentException("scoped reservation reason invalid");
          kind = "RESERVATION_REJECTED";
        } else if (outcome.isEmpty() || !outcome.orElseThrow().at("/metadata/requestEnded").asBoolean()) {
          if (!incompleteState.equals(state)) throw new IllegalArgumentException("scoped unknown disposition differs");
          kind = "STARTED_UNKNOWN"; reason = "REQUEST_TERMINAL_UNKNOWN";
        } else if (!outcome.orElseThrow().at("/metadata/structureValid").asBoolean()) {
          if (!incompleteState.equals(state)) throw new IllegalArgumentException("scoped invalid disposition differs");
          kind = "ENDED_INVALID"; reason = "NO_VALID_RESPONSE";
          JsonNode diagnostics = outcome.orElseThrow().path("diagnostics");
          if (diagnostics.size() == 1 && diagnostics.get(0).path("code").asText().matches("[A-Z0-9_]+"))
            reason = diagnostics.get(0).path("code").asText();
        } else if (Set.of("PROPOSAL_RECORD_INVALID", "CHECK_RECORD_INVALID").contains(state)) {
          if (!(checkTask ? "CHECK_RECORD_INVALID" : "PROPOSAL_RECORD_INVALID").equals(state))
            throw new IllegalArgumentException("scoped malformed disposition differs");
          ObjectNode savedOutcome = OntologyRefinementInput.ReadingResult.reopen(outcome.orElseThrow()).toJson();
          ObjectNode row = JsonNodeFactory.instance.objectNode(); row.set("outcome", savedOutcome);
          ObjectNode input = liveNativeInput(row), map = liveObject(savedOutcome.at("/metadata/sourceMap"));
          String stage = text(liveObject(map.path("scopedReadingTask")), "stage");
          boolean malformed = false;
          try { OntologyRefinementMaterial.parseScopedLive(OntologyRefinementMaterial.prepareScopedLive(stage,input,map),
              CANONICAL.encodeCanonical(liveObject(savedOutcome.path("response")))); }
          catch (IllegalArgumentException failure) { malformed = true; }
          if (!malformed) throw new IllegalArgumentException("scoped malformed response differs");
          kind = "ENDED_INVALID"; reason = "NO_VALID_RESPONSE";
        } else if (!checkTask && OntologyRefinementMaterial.usesRelationSetRepair(goal.path("sourceMap"))
            && Set.of("UNRESOLVED", "NEEDS_SOURCE").contains(state)) {
          ObjectNode savedOutcome = OntologyRefinementInput.ReadingResult.reopen(outcome.orElseThrow()).toJson();
          ObjectNode row = JsonNodeFactory.instance.objectNode(); row.set("outcome", savedOutcome);
          var prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", liveNativeInput(row),
              liveObject(savedOutcome.at("/metadata/sourceMap")));
          ObjectNode proposal = OntologyRefinementMaterial.parseScopedLive(prepared,
              CANONICAL.encodeCanonical(liveObject(savedOutcome.path("response"))));
          if (!state.equals(relationSetTerminalProposal(prepared, proposal)))
            throw new IllegalArgumentException("scoped terminal proposal disposition differs");
          kind = "NOT_DISPATCHED"; reason = state;
        } else if (lastIsReviewedCheck && Set.of("CHECKED", "UNRESOLVED", "NEEDS_SOURCE").contains(state)) {
          kind = "CHECKED"; reason = state;
        } else if (lastIsReviewedCheck && "CORRECTION_ORIGIN_REQUIRED".equals(state)
            && !goal.path("stableIdentity").isTextual()) {
          kind = "NOT_DISPATCHED"; reason = state;
        } else if (lastIsReviewedCheck && "CORRECTION_ALLOWANCE_EXHAUSTED".equals(state)) {
          liveRequireCorrectionExhausted(store, goal, decision);
          kind = "NOT_DISPATCHED"; reason = state;
        } else if (lastIsReviewedCheck && "NEW_START_LIMIT".equals(state)
            && decision.path("startAttemptsAtDecision").asInt(-1)
                + liveLimitNeeded(store,runId,goal,decision,sessionByScope.get(scope)) > maxNewStarts) {
          kind = "NOT_DISPATCHED"; reason = state;
        } else throw new IllegalArgumentException("scoped disposition cannot be authenticated");
      }
      observation.put("state",kind).put("reason",reason);
    }
    return result;
  }

  private static void liveRequireCorrectionExhausted(PrivateModelJobResultStore store, ObjectNode goal, ObjectNode decision) {
    if (!goal.path("stableIdentity").isTextual()) throw new IllegalArgumentException("scoped correction identity missing");
    JsonNode quota = decision.path("correctionQuota");
    int maximum=nativeScopedRoundLimit(goal);
    if (quota.isObject()) {
      if (quota.path("usedAttempts").asInt(-1) != maximum || !quota.path("stableIdentity").equals(goal.path("stableIdentity"))
          || !quota.equals(nativeScopedQuota(store,goal)))
        throw new IllegalArgumentException("scoped correction quota differs");
    } else if (maximum==4 || decision.path("nextRound").asInt(-1) <= 3) throw new IllegalArgumentException("scoped correction quota unavailable");
  }

  private static int liveLimitNeeded(PrivateModelJobResultStore store, AnalysisRunId runId,
      ObjectNode goal, ObjectNode decision, JsonNode session) {
    int pairs = session == null ? 0 : session.path("readings").size() / 2;
    String stage = pairs == 0 ? text(goal,"initialStage") : "CORRECT";
    if (!Set.of("READ","CORRECT").contains(stage)) throw new IllegalArgumentException("scoped limit stage invalid");
    int round = decision.path("nextRound").asInt(-1);
    if (round < 1 || round > nativeScopedRoundLimit(goal)) throw new IllegalArgumentException("scoped limit round invalid");
    String scope = text(goal,"scopeRef"), task = liveTaskKey(scope,stage,"READ".equals(stage)?0:round);
    String check = liveTaskKey(scope,"CHECK",pairs);
    return (store.readOntologyStarted(runId,task).isPresent()?0:1) + (store.readOntologyStarted(runId,check).isPresent()?0:1);
  }

  private static ObjectNode liveNativeInput(ObjectNode row) {
    ObjectNode input=liveObject(CANONICAL.parseStrictJson(ImmutableBytes.copyOf(Base64.getDecoder()
        .decode(row.at("/outcome/request/inputBase64").asText()))));
    JsonNode map=row.at("/outcome/metadata/sourceMap");
    return map instanceof ObjectNode sourceMap
        ? OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(input,sourceMap) : input;
  }

  private static void liveRequireReplayedSources(ObjectNode expected, ObjectNode actual) {
    for (String field : List.of("sourceUnits", "codeUnits"))
      if (!expected.path(field).equals(actual.path(field)))
        throw new IllegalArgumentException("scoped live supplied source differs from replay");
  }

  private static void liveAuthenticatePartial(PrivateModelJobResultStore store, String task, String stage,
      ObjectNode input, ObjectNode map, java.util.Optional<ObjectNode> started,
      java.util.Optional<ObjectNode> outcome) {
    var prepared = OntologyRefinementMaterial.prepareScopedLive(stage, input, map);
    ObjectNode frozenTask = liveObject(map.path("scopedReadingTask"));
    String fingerprint = OntologyBusinessRefiner.fingerprint(prepared.request(), frozenTask);
    String kind = switch (stage) { case "READ" -> "ONTOLOGY_SCOPED_READ"; case "CORRECT" -> "ONTOLOGY_SCOPED_CORRECTION";
      case "CHECK" -> "ONTOLOGY_SCOPED_CHECK"; default -> throw new IllegalArgumentException("invalid live stage"); };
    if (started.isPresent()) {
      ObjectNode marker = started.orElseThrow();
      if (!"ontology-refinement-started-v1".equals(marker.path("schemaVersion").asText())
          || !task.equals(marker.path("taskKey").asText()) || !kind.equals(marker.path("kind").asText())
          || !fingerprint.equals(marker.path("inputFingerprint").asText()) || marker.path("maxAttempts").asInt(-1) != 1
          || !frozenTask.path("modelConfiguration").equals(marker.path("modelConfiguration")))
        throw new IllegalArgumentException("scoped partial started marker differs");
    }
    if (outcome.isPresent()) {
      ObjectNode result = OntologyRefinementInput.ReadingResult.reopen(outcome.orElseThrow()).toJson();
      JsonNode metadata = result.path("metadata"), request = result.path("request");
      if (!task.equals(result.path("taskKey").asText()) || !kind.equals(result.path("kind").asText())
          || !fingerprint.equals(metadata.path("inputFingerprint").asText())
          || !frozenTask.equals(metadata.path("frozenTask")) || !map.equals(metadata.path("sourceMap"))
          || !task.equals(request.path("taskId").asText()) || !kind.equals(request.path("taskKind").asText())
          || !prepared.request().systemInstructions().equals(request.path("systemInstructions").asText())
          || !Base64.getEncoder().encodeToString(prepared.request().untrustedInputJson().copyToByteArray()).equals(request.path("inputBase64").asText())
          || !Base64.getEncoder().encodeToString(prepared.request().outputJsonSchema().copyToByteArray()).equals(request.path("schemaBase64").asText())
          || prepared.request().maxOutputBytes() != request.path("maxOutputBytes").asInt(-1))
        throw new IllegalArgumentException("scoped partial outcome differs");
      if (started.isPresent() && (!metadata.path("providerBindingKey").equals(started.orElseThrow().path("providerBindingKey"))
          || !metadata.path("quotaScope").equals(started.orElseThrow().path("quotaScope"))))
        throw new IllegalArgumentException("scoped partial provider differs");
      var raw = store.readOntologyRaw(task);
      if (raw.isPresent() != result.path("rawResponse").isObject()) throw new IllegalArgumentException("scoped partial raw differs");
      if (raw.isPresent() && (!raw.orElseThrow().status().name().equals(result.at("/rawResponse/status").asText())
          || raw.orElseThrow().actualBytes() != result.at("/rawResponse/actualBytes").asLong(-1)
          || raw.orElseThrow().retentionLimitBytes() != result.at("/rawResponse/retentionLimitBytes").asLong(-1)))
        throw new IllegalArgumentException("scoped partial raw receipt differs");
    }
  }

  private static void liveRequireFrozenTask(ObjectNode goal, ObjectNode row, String stage, String key) {
    ObjectNode actual = liveObject(row.at("/outcome/metadata/sourceMap/scopedReadingTask"));
    ObjectNode expected = liveObject(goal.at("/sourceMap/scopedReadingTask"));
    if (!key.equals(actual.path("taskKey").asText()) || !stage.equals(actual.path("stage").asText()))
      throw new IllegalArgumentException("scoped live job differs from frozen stage");
    for (String field : List.of("scopeRef", "scopeTaskRefs", "modelConfiguration", "protocolVersion"))
      if (!expected.path(field).equals(actual.path(field)))
        throw new IllegalArgumentException("scoped live job configuration differs");
    ObjectNode actualMap = liveObject(row.at("/outcome/metadata/sourceMap")).deepCopy();
    ObjectNode expectedMap = liveStageMap(liveObject(goal.path("sourceMap")),stage,key);
    actualMap.remove(List.of("scopedReadingTask", "recordCorrection"));
    expectedMap.remove(List.of("scopedReadingTask", "recordCorrection"));
    if (!actualMap.equals(expectedMap)) throw new IllegalArgumentException("scoped live frozen provenance differs");
  }

  private static void liveRequireFrozenContext(ObjectNode goal, ObjectNode actual) {
    ObjectNode expected = liveObject(goal.path("input"));
    if (OntologyRefinementMaterial.usesSourceScopeIndependentReading(goal.path("sourceMap"))) {
      if(!expected.equals(actual))throw new IllegalArgumentException("source scope frozen model packet differs");
      return;
    }
    if (OntologyRefinementMaterial.usesReadOnlyClaimReview(goal.path("sourceMap"))) {
      ObjectNode left = expected.deepCopy(), right = actual.deepCopy(); left.remove("taskRef"); right.remove("taskRef");
      if (!left.equals(right)) throw new IllegalArgumentException("existing claim frozen context differs");
      return;
    }
    for (String field : List.of("scopeRef", "sourceBasis", "records", "questions", "acceptedRecords", "allowedChanges"))
      if (!expected.path(field).equals(actual.path(field)))
        throw new IllegalArgumentException("scoped live frozen context differs: " + field);
    Map<String, JsonNode> sources = new LinkedHashMap<>(), units = new LinkedHashMap<>();
    for (JsonNode source : expected.path("sourceUnits")) sources.put(source.path("sourceRef").asText(), source);
    for (JsonNode unit : expected.path("codeUnits")) units.put(unit.path("unitRef").asText(), unit);
    for (JsonNode menu : goal.path("sourceMap").path("supplementUnits")) {
      for (JsonNode source : menu.path("sourceUnits")) sources.put(source.path("sourceRef").asText(), source);
      for (JsonNode unit : menu.path("codeUnits")) units.put(unit.path("unitRef").asText(), unit);
    }
    for (JsonNode source : actual.path("sourceUnits"))
      if (!source.equals(sources.get(source.path("sourceRef").asText())))
        throw new IllegalArgumentException("scoped live source outside frozen menu");
    for (JsonNode unit : actual.path("codeUnits"))
      if (!unit.equals(units.get(unit.path("unitRef").asText())))
        throw new IllegalArgumentException("scoped live code unit outside frozen menu");
    for (String field : List.of("sourceUnits", "codeUnits"))
      for (JsonNode required : expected.path(field)) {
        boolean present = false;
        for (JsonNode supplied : actual.path(field)) if (required.equals(supplied)) present = true;
        if (!present) throw new IllegalArgumentException("scoped live frozen source omitted");
      }
  }

  private static boolean typedScopedProtocol(ObjectNode sourceMap) {
    return Set.of("scoped-live-v2", "native-first-reading-review", "issue-guided-native-review", "issue-guided-native-repair")
        .contains(sourceMap.at("/scopedReadingTask/protocolVersion").asText());
  }

  private static ObjectNode liveStageInput(ObjectNode original,String stage,String task,ObjectNode sourceMap) {
    if(OntologyRefinementMaterial.usesSourceScopeIndependentReading(sourceMap)) {
      if(!Set.of("READ","CHECK").contains(stage))throw new IllegalArgumentException("source scope reading cannot correct");
      return original.deepCopy();
    }
    return liveStageInput(original,stage,task);
  }

  private static ObjectNode liveStageInput(ObjectNode original, String stage, String task) {
    ObjectNode input = original.deepCopy();
    input.remove(List.of("priorProposal", "errors", "lockedRecordRefs", "actualProposal", "atoms"));
    input.put("taskRef", task);
    if (Set.of("ontology-issue-guided-native-repair","ontology-native-relation-set-material").contains(original.path("schemaVersion").asText())) {
      if (!Set.of("CORRECT", "CHECK").contains(stage)) throw new IllegalArgumentException("native repair stage invalid");
      if (stage.equals("CORRECT")) for (String key : List.of("priorProposal", "errors", "lockedRecordRefs")) {
        if (!original.has(key)) throw new IllegalArgumentException("native repair feedback missing");
        input.set(key, original.path(key).deepCopy());
      }
      return input;
    }
    if (Set.of("ontology-native-reading-review-material", "ontology-issue-guided-native-reading", "ontology-existing-claim-material",
        "ontology-existing-claim-with-program-material-menu", OntologyRefinementMaterial.READING_DRIVEN_CLAIM_CONTRACT,
        OntologyRefinementMaterial.PRECISE_SECOND_READING_CONTRACT)
        .contains(original.path("schemaVersion").asText())) {
      if (!Set.of("READ", "CHECK").contains(stage))
        throw new IllegalArgumentException("native group review cannot authorize a field correction");
      return input;
    }
    String version=original.path("schemaVersion").asText().endsWith("-v3")?"v3":"v2";
    input.put("schemaVersion", switch (stage) {
      case "READ" -> "ontology-scoped-relation-material-"+version;
      case "CORRECT" -> "scoped-atomic-correction-material-"+version;
      case "CHECK" -> "scoped-atomic-review-material-"+version;
      default -> throw new IllegalArgumentException("scoped live stage invalid");
    });
    if (stage.equals("CORRECT")) for (String key : List.of("priorProposal", "errors", "lockedRecordRefs")) {
      JsonNode value = original.get(key);
      if (value == null) throw new IllegalArgumentException("scoped correction feedback missing");
      input.set(key, value.deepCopy());
    }
    return input;
  }

  private static void liveReplayFeedback(ObjectNode base, ObjectNode proposal, ObjectNode review,
      OntologyRefinementInput.PreparedRead prepared, OntologyRefinementInput.PreparedRead checked) {
    review=OntologyRefinementMaterial.nativeReviewForAdoption(checked,review);
    ArrayNode errors = JsonNodeFactory.instance.arrayNode();
    review.path("atomicReviews").fields().forEachRemaining(e -> {
      if (!"ACCEPT".equals(e.getValue().path("decision").asText()))
        errors.addObject().put("atomRef", e.getKey()).put("problem", e.getValue().path("reason").asText())
            .put("decision", e.getValue().path("decision").asText());
    });
    review.path("unansweredRequirements").fields().forEachRemaining(e -> {
      for (JsonNode missing : e.getValue())
        errors.addObject().put("questionRef", e.getKey()).put("problem", missing.path("explanation").asText())
            .put("originalFragment", missing.path("originalFragment").asText());
    });
    if (typedScopedProtocol(prepared.sourceMap())) {
      errors.addAll(OntologyRefinementMaterial.validateTypedScopedProposalIssues(prepared, proposal));
      errors.addAll(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked, review));
    }
    base.set("priorProposal", proposal.deepCopy()); base.set("errors", errors);
    ArrayNode locks = base.putArray("lockedRecordRefs");
    if (typedScopedProtocol(prepared.sourceMap())) {
      Set<String> editable = new HashSet<>();
      for (JsonNode permission : base.path("allowedChanges")) if (!permission.path("statementKinds").isEmpty()) editable.add(permission.path("recordRef").asText());
      for (JsonNode record : base.path("records")) if (!editable.contains(record.path("recordRef").asText())) locks.add(record.path("recordRef").asText());
    }
  }

  private static ObjectNode liveStageMap(ObjectNode original, String stage, String task) {
    ObjectNode map = original.deepCopy(); map.remove("recordCorrection");
    if("CORRECT".equals(stage)&&OntologyRefinementMaterial.usesRelationSetRepair(map))
      map.remove(List.of("nativeRelationSetCheckMode","nativeRelationSetModelProjection"));
    ObjectNode binding = liveObject(map.path("scopedReadingTask"));
    binding.put("taskKey", task).put("stage", stage);
    return map;
  }

  /** Resolves only an already authenticated menu; no path comes from the model. */
  private static ArrayNode liveSupplement(ObjectNode base, ObjectNode map, Map<String, Set<String>> requested,
      ArrayNode receipts, String scope) {
    return liveSupplement(base,map,requested,receipts,scope,null,null);
  }

  private static ArrayNode liveSupplement(ObjectNode base, ObjectNode map, Map<String, Set<String>> requested,
      ArrayNode receipts, String scope, String requestTask, String proposalSha256) {
    ArrayNode missing = JsonNodeFactory.instance.arrayNode();
    for (var request : requested.entrySet()) {
      String ref = request.getKey();
      JsonNode selected = map.path("supplementUnits").path(ref);
      if (!selected.isObject()) { missing.add(ref); continue; }
      boolean registered = false;
      for (JsonNode entry : base.path("sourceMenu")) if (ref.equals(entry.path("sourceRef").asText())) registered = true;
      if (!registered) { missing.add(ref); continue; }
      boolean permitted = texts(selected.path("questionRefs")).containsAll(request.getValue());
      for (JsonNode question : base.path("questions")) {
        if (!request.getValue().contains(question.path("questionRef").asText())) continue;
        if (map.path("supplementAuthorization").isArray()) {
          if (question.path("targetRefs").size() != 1 || selected.path("operationRefs").isEmpty()
              || !texts(question.path("operationRefs")).containsAll(texts(selected.path("operationRefs")))) permitted = false;
        } else if (!texts(selected.path("operationRefs")).containsAll(texts(question.path("operationRefs")))) permitted = false;
      }
      if (!permitted) { missing.add(ref); continue; }
      String before = sha256(CANONICAL.encodeCanonical(base).copyToByteArray());
      Set<String> present = new HashSet<>(); for (JsonNode row : base.path("sourceUnits")) present.add(row.path("sourceRef").asText());
      for (JsonNode row : selected.path("sourceUnits"))
        if (present.add(row.path("sourceRef").asText())) ((ArrayNode) base.path("sourceUnits")).add(row.deepCopy());
      Set<String> unitRefs = new HashSet<>(); for (JsonNode row : base.path("codeUnits")) unitRefs.add(row.path("unitRef").asText());
      for (JsonNode row : selected.path("codeUnits"))
        if (unitRefs.add(row.path("unitRef").asText())) ((ArrayNode) base.path("codeUnits")).add(row.deepCopy());
      if (map.path("supplementAuthorization").isArray()) {
        ArrayNode grants = (ArrayNode) map.path("supplementAuthorization");
        for (JsonNode unit : selected.path("codeUnits")) for (JsonNode question : base.path("questions")) {
          if (!request.getValue().contains(question.path("questionRef").asText())) continue;
          ObjectNode grant = JsonNodeFactory.instance.objectNode().put("unitRef", unit.path("unitRef").asText())
              .put("questionRef", question.path("questionRef").asText());
          if (requestTask != null) grant.put("sourceRef",ref).put("requestTaskRef",requestTask).put("proposalSha256",proposalSha256);
          grant.set("targetRefs", question.path("targetRefs").deepCopy());
          grant.set("operationRefs", selected.path("operationRefs").deepCopy());
          boolean exists = false; for (JsonNode old : grants) if (old.equals(grant)) exists = true;
          if (!exists) grants.add(grant);
        }
      }
      ObjectNode receipt = receipts.addObject().put("scopeRef", scope).put("sourceRef", ref)
          .put("beforeSha256", before).put("afterSha256", sha256(CANONICAL.encodeCanonical(base).copyToByteArray()))
          .put("sourceSha256", sha256(CANONICAL.encodeCanonical(selected).copyToByteArray()))
          .put("state", "SUPPLIED_FROM_VERIFIED_MENU");
      ArrayNode questionRefs = receipt.putArray("questionRefs"); request.getValue().forEach(questionRefs::add);
      receipt.set("operationRefs", selected.path("operationRefs").deepCopy());
    }
    return missing;
  }

  private static ObjectNode liveObject(JsonNode value) {
    if (!(value instanceof ObjectNode object)) throw new IllegalArgumentException("scoped live object required");
    return object;
  }

  /**
   * Rebuilds one registered correction recipe during configuration freeze/reopen.  It deliberately
   * prepares material only: there is no journal lookup, reservation, Provider call, or correction
   * state transition on this path.
   */
  public static OntologyRefinementInput.PreparedRead prepareFrozenRecipe(
      OntologyRecordCorrectionPolicy.Target target,
      OntologyRecordCorrectionPolicy.RoundRecipe recipe,
      VerifiedSourceTextSet frozenSourceTexts) {
    return prepare(target, recipe, List.of(), null, null, frozenSourceTexts).preparedRead();
  }

  /**
   * Direct mechanical audit seam for frozen packets. The current packet determines actual model
   * material: a registered body that was not selected into {@code sourceUses} is not evidence.
   */
  static ObjectNode audit(
      ObjectNode originalRecord,
      ObjectNode originalInput,
      ObjectNode actualResponse,
      ObjectNode currentPatchInput,
      ObjectNode lockedFieldPolicy) {
    Objects.requireNonNull(originalRecord, "original record");
    Objects.requireNonNull(originalInput, "original input");
    Objects.requireNonNull(actualResponse, "actual response");
    Objects.requireNonNull(currentPatchInput, "current patch input");
    Objects.requireNonNull(lockedFieldPolicy, "locked field policy");

    List<Issue> issues = new ArrayList<>();
    // The caller must bind this response to the exact packet it says was sent.  A newer
    // hydrated packet cannot be substituted just because it contains a quote that would help.
    if (!textual(actualResponse.get("taskKey"))
        || !text(actualResponse, "taskKey").equals(text(originalInput, "taskKey"))
        || !text(actualResponse, "taskKey").equals(text(currentPatchInput, "taskKey"))) {
      issues.add(
          new Issue(
              "",
              "/taskKey",
              "RESPONSE_INPUT_TASK_MISMATCH",
              "response was not bound to the exact sent correction packet"));
    }
    // The response is audited against the exact request that produced it. A later correction
    // packet may add source, but it must never retrospectively make an old quotation admissible.
    auditSupport(actualResponse, "", selectedSourceBodies(originalInput), issues);
    auditLockedFields(originalRecord, actualResponse, lockedFieldPolicy, issues);

    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("schemaVersion", "ontology-record-correction-audit-v1");
    result.put("recordIdentity", recordIdentity(originalRecord, originalInput));
    result.put("status", issues.isEmpty() ? "ACCEPTED_FOR_REVIEW" : "REJECTED");
    // Mechanical source/shape validation never makes a semantic business finding.
    result.put("businessCorrect", false);
    ArrayNode wireIssues = result.putArray("issues");
    for (Issue issue : issues) {
      ObjectNode wire = wireIssues.addObject();
      wire.put("path", issue.recordPath());
      wire.put("code", issue.code());
      wire.put("detail", issue.detail());
    }
    return result;
  }

  /** Stable identity deliberately excludes a replacement task key and its correction round. */
  static String recordIdentity(ObjectNode originalRecord, ObjectNode originalInput) {
    Objects.requireNonNull(originalRecord, "original record");
    Objects.requireNonNull(originalInput, "original input");
    ObjectNode identity = JsonNodeFactory.instance.objectNode();
    identity.put("sourceBasisKey", sourceBasisKey(originalInput));
    ObjectNode candidate = matchingCandidate(originalRecord, originalInput);
    identity.put("originalTask", candidate == null ? "" : candidateOriginalTaskAnchor(candidate));
    identity.put("category", candidate == null ? "" : text(candidate, "category"));
    identity.put("recordKey", candidate == null ? text(originalRecord, "key") : text(candidate, "key"));
    identity.put("recordPath", "");
    identity.put("originalPreimageSha256", sha256(CANONICAL.encodeCanonical(originalRecord).copyToByteArray()));
    return sha256(CANONICAL.encodeCanonical(identity).copyToByteArray());
  }

  /** Narrow package-private bridge to the Store's persistent per-record cap. */
  static ObjectNode reserveRecordAttempt(
      PrivateModelJobResultStore store,
      String planId,
      String stableIdentity,
      int round,
      int maxAttempts) {
    return Objects.requireNonNull(store, "record correction store")
        .reserveOntologyRefinementRecordAttempt(planId, stableIdentity, round, maxAttempts);
  }

  /**
   * The typed entry point is intentionally inert until an explicit v3 policy is wired by the
   * runtime. It still exposes no source reader, provider, or implicit scheduler.
   */
  public Batch begin(
      OntologyRefinementInput input,
      OntologyRecordCorrectionPolicy policy,
      VerifiedSourceTextSet frozenSourceTexts,
      List<OntologyRefinementInput.ReadingResult> originalResults) {
    Objects.requireNonNull(input, "refinement input");
    Objects.requireNonNull(policy, "record correction policy");
    Objects.requireNonNull(frozenSourceTexts, "frozen source texts");
    Objects.requireNonNull(originalResults, "original results");
    List<Issue> issues = new ArrayList<>();
    List<OntologyRefinementInput.ReadingResult> replayed = new ArrayList<>();
    List<TargetState> states = new ArrayList<>();
    Map<String, List<Issue>> auditedIssues = new LinkedHashMap<>();
    Map<String, OriginalTargetAudit> originalAudits = new LinkedHashMap<>();
    Map<String, Boolean> invalidHistory = new LinkedHashMap<>();
    for (OntologyRecordCorrectionPolicy.Target target : policy.targets()) {
      List<Issue> targetAudits = new ArrayList<>();
      OriginalTargetAudit latestOriginalAudit = null;
      // Audit original and historical material before any dispatch state is considered. An
      // exhausted target still needs its durable mechanical findings in the published receipt.
      for (OntologyRefinementInput.ReadingResult original : originalResults) {
        OriginalTargetAudit audited = auditOriginalResult(target, original);
        if (audited == null) continue;
        targetAudits.addAll(addressHistoricalIssues(audited.issues(), target.originalTaskKey(), 0));
        latestOriginalAudit = audited;
      }
      boolean targetHistoryInvalid = false;
      for (OntologyRecordCorrectionPolicy.HistoricalAttempt attempt : target.historicalAttempts()) {
        try {
          AnalysisRunId prior = AnalysisRunId.parse(attempt.priorRunId());
          ObjectNode startedMarker =
              store
                  .readOntologyStarted(prior, attempt.taskKey())
                  .orElseThrow(() -> new IllegalStateException("history start is missing"));
          ObjectNode outcome =
              store
                  .readOntologyOutcome(prior, attempt.taskKey())
                  .orElseThrow(() -> new IllegalStateException("history outcome is missing"));
          var raw =
              store
                  .readOntologyRaw(prior, attempt.taskKey())
                  .orElseThrow(() -> new IllegalStateException("history raw capture is missing"));
          if (!attempt.taskKey().equals(startedMarker.path("taskKey").asText())
              || !attempt.inputFingerprint().equals(startedMarker.path("inputFingerprint").asText())
              || !attempt.taskKey().equals(outcome.path("taskKey").asText())
              || !attempt.inputFingerprint().equals(
                  outcome.path("metadata").path("inputFingerprint").asText())
              || !attempt.outcomeSha256().equals(
                  sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()))
              || raw.capturedUtf8() == null
              || !attempt.rawSha256().equals(sha256(raw.capturedUtf8().copyToByteArray()))
              || !outcome.path("metadata").path("requestStarted").asBoolean(false)
              || !matchesHistoricalTarget(outcome, target)
              || !policy.sourceBasisKey().equals(
                  outcome.path("metadata").path("sourceMap").path("sourceKey").asText())
              || !attempt.taskKey().equals(
                  outcome.path("metadata").path("frozenTask").path("taskKey").asText())) {
            throw new IllegalStateException("history receipt drift");
          }
          // This write is made only after all historic journal receipts above were validated.
          // It records old physical starts and their exact recovery origin without touching this
          // plan's 400/6 budget or rewriting an old v1 attempt event.
          store.seedOntologyRefinementHistoricalRecordAttempt(
              target.stableIdentity(),
              target.historicalAttempts().indexOf(attempt) + 1,
              3,
              attempt.priorRunId(),
              attempt.taskKey(),
              attempt.inputFingerprint());
          replayed.add(OntologyRefinementInput.ReadingResult.reopen(outcome));
          targetAudits.addAll(
              auditHistoricalResult(
                  target,
                  outcome,
                  target.historicalAttempts().indexOf(attempt) + 1,
                  attempt.taskKey()));
        } catch (RuntimeException invalid) {
          targetHistoryInvalid = true;
          issues.add(
              new Issue(
                  target.stableIdentity(),
                  target.recordPath() == null ? "" : target.recordPath(),
                  "HISTORY_RECEIPT_INVALID",
                  "saved start/outcome/raw receipt cannot be reopened exactly"));
          break;
        }
      }
      auditedIssues.put(target.stableIdentity(), List.copyOf(targetAudits));
      if (latestOriginalAudit != null) originalAudits.put(target.stableIdentity(), latestOriginalAudit);
      invalidHistory.put(target.stableIdentity(), targetHistoryInvalid);
    }
    // The historic audit has no dispatch precondition. Keep it separate from the narrowly chosen
    // latest bad answer that is allowed to inform a later finite PATCH round.
    for (List<Issue> targetAudit : auditedIssues.values()) addUnique(issues, targetAudit);

    Map<String, BeginDecision> decisions = new LinkedHashMap<>();
    for (OntologyRecordCorrectionPolicy.Target target : policy.targets()) {
      RecordLedger ledger;
      try {
        ledger = recordLedger(target);
      } catch (RuntimeException invalid) {
        issues.add(
            new Issue(
                target.stableIdentity(),
                target.recordPath() == null ? "" : target.recordPath(),
                "RECORD_LEDGER_INVALID",
                "stable correction-attempt ledger cannot be reopened exactly"));
        states.add(new TargetState(target.stableIdentity(), "RECORD_LEDGER_INVALID", 0, 0, 0));
        continue;
      }
      if (invalidHistory.getOrDefault(target.stableIdentity(), false)) {
        states.add(
            new TargetState(
                target.stableIdentity(), "HISTORY_INVALID", 0, ledger.usedAttempts(), 0));
        continue;
      }
      if (ledger.usedAttempts() == 0) {
        OriginalTargetAudit original = originalAudits.get(target.stableIdentity());
        decisions.put(
            target.stableIdentity(),
            new BeginDecision(
                "PENDING",
                ledger.nextRound(),
                original == null ? List.of() : original.issues(),
                original == null ? null : original.focusedResponse(),
                null));
        states.add(
            new TargetState(
                target.stableIdentity(),
                "PENDING",
                0,
                ledger.usedAttempts(),
                ledger.nextRound()));
        continue;
      }
      PriorRound prior = reopenPriorRound(target, ledger);
      addUnique(issues, addressHistoricalIssues(prior.issues(), prior.taskKey(), ledger.usedAttempts()));
      if ("AWAITING_REVIEW".equals(prior.state())) {
        states.add(
            new TargetState(
                target.stableIdentity(),
                "AWAITING_REVIEW",
                ledger.usedAttempts(),
                ledger.usedAttempts(),
                0));
        continue;
      }
      if ("UNRESOLVED_TERMINAL".equals(prior.state())) {
        states.add(
            new TargetState(
                target.stableIdentity(),
                "UNRESOLVED_TERMINAL",
                ledger.usedAttempts(),
                ledger.usedAttempts(),
                0));
        continue;
      }
      if (ledger.usedAttempts() >= 3) {
        issues.add(
            new Issue(
                target.stableIdentity(),
                target.recordPath() == null ? "" : target.recordPath(),
                "TARGET_EXHAUSTED",
                "three stable correction-attempt slots are already occupied"));
        states.add(
            new TargetState(
                target.stableIdentity(),
                "EXHAUSTED_REPLAY_ONLY",
                ledger.usedAttempts(),
                ledger.usedAttempts(),
                0));
        continue;
      }
      decisions.put(
          target.stableIdentity(),
          new BeginDecision(
              "PENDING", ledger.nextRound(), prior.issues(), prior.response(), prior.rawOutput()));
      states.add(
          new TargetState(
              target.stableIdentity(),
              "PENDING",
              ledger.usedAttempts(),
              ledger.usedAttempts(),
              ledger.nextRound()));
    }
    List<PreparedAttempt> attempts = new ArrayList<>();
    for (OntologyRecordCorrectionPolicy.Target target : policy.targets()) {
      BeginDecision decision = decisions.get(target.stableIdentity());
      if (decision == null || !"PENDING".equals(decision.state())) continue;
      int next = decision.nextRound();
      if (next > 3 || next > target.recipes().size()) continue;
      try {
        attempts.add(
            prepare(
                target,
                target.recipes().get(next - 1),
                decision.dispatchIssues(),
                decision.priorResponse(),
                decision.priorRawOutput(),
                frozenSourceTexts));
      } catch (RuntimeException unavailable) {
        issues.add(
            new Issue(
                target.stableIdentity(),
                target.recordPath() == null ? "" : target.recordPath(),
                "SOURCE_RECIPE_UNAVAILABLE",
                "registered PATCH recipe cannot be verified against frozen source"));
        states.replaceAll(
            prior ->
                prior.stableIdentity().equals(target.stableIdentity())
                    ? new TargetState(
                        prior.stableIdentity(),
                        "SOURCE_RECIPE_UNAVAILABLE",
                        prior.countedPhysicalStarts(),
                        prior.occupiedAttemptSlots(),
                        prior.nextRound())
                    : prior);
      }
    }
    return new Batch(attempts, Map.of(), replayed, issues, states, policy, frozenSourceTexts);
  }

  /**
   * Starts the closed scoped generated-original branch. Unlike {@link #begin}, this v3-only
   * entry requires the actual saved BUILD receipt before it can prepare the one registered PATCH.
   * It never turns a missing original or a bad recipe into an empty successful correction batch.
   */
  public Batch beginForScopedGeneratedOriginal(
      OntologyRefinementInput input,
      OntologyRecordCorrectionPolicy policy,
      VerifiedSourceTextSet frozenSourceTexts,
      OntologyRefinementExecutionContext.ScopedProtectedOriginal protectedOriginal) {
    Objects.requireNonNull(protectedOriginal, "protected original binding");
    if (!OntologyRecordCorrectionPolicy.VERSION_V3.equals(policy.schemaVersion())
        || policy.targets().size() != 1) {
      throw new IllegalArgumentException("scoped generated-original correction policy is invalid");
    }
    OntologyRecordCorrectionPolicy.Target target = policy.targets().get(0);
    if (target.originalBuildReceipt() == null) {
      throw new IllegalArgumentException("scoped generated-original correction recipe is invalid");
    }
    OntologyRefinementInput.ReadingResult originalReading = protectedOriginal.originalReading();
    requireScopedGeneratedOriginal(target, protectedOriginal, originalReading);
    // The protected v3 receipt proves the generated BUILD original from its saved response, not
    // from the BUILD request's candidate menu. Passing that response through the legacy audit
    // would incorrectly require a generated record to have been an input candidate. Keep the
    // saved reading in the protected binding for later publication continuity checks, and seed
    // the existing finite ledger without fabricating an input candidate.
    Batch batch = begin(input, policy, frozenSourceTexts, List.of());
    if (batch.preparedReads().size() != 1) {
      throw new IllegalArgumentException("protected correction PATCH was not uniquely prepared");
    }
    return batch;
  }

  /** Prepares the first authenticated v8 PATCH using the existing stable record ledger. */
  public Batch beginForV8EffectiveOriginal(
      OntologyRefinementInput input, OntologyRecordCorrectionPolicy policy,
      VerifiedSourceTextSet frozenSourceTexts, VerifiedByTargetOriginal verifiedOriginal) {
    if (policy.targets().size() != 1 || policy.targets().get(0).recordKey() == null)
      throw new IllegalArgumentException("effective generated target required");
    return beginForV8ProtectedOriginal(input, policy, frozenSourceTexts, verifiedOriginal, null);
  }

  public Batch beginForV8IsolatedOriginal(
      OntologyRefinementInput input, OntologyRecordCorrectionPolicy policy,
      VerifiedSourceTextSet frozenSourceTexts, VerifiedByTargetOriginal verifiedOriginal) {
    if (policy.targets().size() != 1 || policy.targets().get(0).recordKey() != null
        || policy.targets().get(0).recordPath() == null)
      throw new IllegalArgumentException("isolated generated target required");
    return beginForV8ProtectedOriginal(input, policy, frozenSourceTexts, verifiedOriginal, null);
  }

  public Batch beginForV8ProtectedOriginal(
      OntologyRefinementInput input, OntologyRecordCorrectionPolicy policy,
      VerifiedSourceTextSet frozenSourceTexts, VerifiedByTargetOriginal verifiedOriginal,
      org.sourceanalysis.app.adapter.cli.ConfiguredByTargetCorrectionVerifier.VerifiedHistory history) {
    return prepareTargetBoundOriginalCorrection(input, policy, frozenSourceTexts, verifiedOriginal, history);
  }

  private Batch prepareTargetBoundOriginalCorrection(
      OntologyRefinementInput input, OntologyRecordCorrectionPolicy policy,
      VerifiedSourceTextSet frozenSourceTexts, VerifiedByTargetOriginal verifiedOriginal,
      org.sourceanalysis.app.adapter.cli.ConfiguredByTargetCorrectionVerifier.VerifiedHistory history) {
    Objects.requireNonNull(input); Objects.requireNonNull(policy); Objects.requireNonNull(frozenSourceTexts);
    Objects.requireNonNull(verifiedOriginal).requirePolicy(policy);
    if (!"ontology-record-correction-policy-v4".equals(policy.schemaVersion()) || policy.targets().size() != 1)
      throw new IllegalArgumentException("protected v4 policy required");
    var target = policy.targets().get(0);
    RecordLedger ledger = recordLedger(target);
    if (history == null) {
      if (!target.historicalAttempts().isEmpty() || ledger.usedAttempts() != 0)
        throw new IllegalArgumentException("v4 history authentication unavailable");
    } else if (!target.stableIdentity().equals(history.stableIdentity())
        || !sha256(CANONICAL.encodeCanonical(policy.toJson()).copyToByteArray()).equals(history.policySha256())
        || history.usedAttempts() != ledger.usedAttempts() || history.usedAttempts() != target.historicalAttempts().size())
      throw new IllegalArgumentException("v4 history capability mismatch");
    if (ledger.nextRound() == 0 || ledger.nextRound() > target.recipes().size())
      throw new IllegalArgumentException("v4 correction attempts exhausted");
    var recipe = target.recipes().get(ledger.nextRound() - 1);
    ObjectNode taskWire = recipe.taskTemplate();
    validateTargetTask(target, recipe, taskWire);
    for (JsonNode taskRef : taskWire.path("scopeTaskRefs"))
      if (!taskRef.isTextual() || !input.scope().taskRefs().contains(taskRef.textValue()))
        throw new IllegalArgumentException("PATCH scope mismatch");
    OntologyRefinementMaterial.verifyProtectedPatchV3SourceRecipe(
        recipe.actualInput(), recipe.sourceMap(), taskWire, frozenSourceTexts);
    var task = new OntologyRefinementInput.Task(taskWire, recipe.actualInput(), recipe.sourceMap());
    var prepared = OntologyRefinementMaterial.prepareActualPatchV3(
        recipe.actualInput(), recipe.sourceMap(), task, verifiedOriginal);
    requirePreparedBlocks(prepared.input(), recipe.requiredSourceBlocks());
    ObjectNode privateMap = prepared.sourceMap();
    privateMap.putObject("recordCorrection").put("stableIdentity", target.stableIdentity()).put("round", recipe.round());
    var linked = new OntologyRefinementInput.PreparedRead(
        prepared.request(), prepared.input(), prepared.schema(), privateMap, prepared.presentedUtf8Bytes());
    var attempt = new PreparedAttempt(target, recipe, verifiedOriginal.original(), linked);
    return new Batch(List.of(attempt), Map.of(), List.of(), List.of(),
        List.of(new TargetState(target.stableIdentity(), "PENDING", ledger.usedAttempts(), ledger.usedAttempts(), ledger.nextRound())), policy, frozenSourceTexts);
  }

  /** A local projection only; callers must separately authenticate the actual journal capture. */
  public record ProtectedPatchProjection(ObjectNode after, ArrayNode sourceReceipts, List<String> changedFields) {
    public ProtectedPatchProjection {
      after = after.deepCopy(); sourceReceipts = sourceReceipts.deepCopy(); changedFields = List.copyOf(changedFields);
    }
    @Override public ObjectNode after() { return after.deepCopy(); }
    @Override public ArrayNode sourceReceipts() { return sourceReceipts.deepCopy(); }
  }

  public static ProtectedPatchProjection projectV8EffectivePatch(
      OntologyRecordCorrectionPolicy policy, VerifiedByTargetOriginal verifiedOriginal,
      OntologyRecordCorrectionPolicy.RoundRecipe recipe, ObjectNode response,
      VerifiedSourceTextSet frozenSourceTexts) {
    Objects.requireNonNull(policy); Objects.requireNonNull(recipe); Objects.requireNonNull(response);
    Objects.requireNonNull(frozenSourceTexts); Objects.requireNonNull(verifiedOriginal).requirePolicy(policy);
    ObjectNode taskWire = recipe.taskTemplate();
    verifiedOriginal.requireRecipe(taskWire, recipe.actualInput(), recipe.sourceMap());
    OntologyRefinementMaterial.verifyProtectedPatchV3SourceRecipe(
        recipe.actualInput(), recipe.sourceMap(), taskWire, frozenSourceTexts);
    var prepared = OntologyRefinementMaterial.prepareActualPatchV3(recipe.actualInput(), recipe.sourceMap(),
        new OntologyRefinementInput.Task(taskWire), verifiedOriginal);
    var schema = com.networknt.schema.SchemaRegistry.withDefaultDialect(
        com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(prepared.schema());
    if (!schema.validate(response).isEmpty()) throw new IllegalArgumentException("PATCH v3 response schema mismatch");
    ObjectNode patch = (ObjectNode) response.path("patch");
    ArrayNode support = (ArrayNode) patch.path("support");
    if (support.isEmpty()) throw new IllegalArgumentException("PATCH source support is required");
    ArrayNode receipts = JsonNodeFactory.instance.arrayNode();
    for (JsonNode item : support) {
      ObjectNode location = OntologyRefinementMaterial.resolveProtectedPatchV3Unit(
          recipe.actualInput(), recipe.sourceMap(), taskWire, item.path("sourceKey").asText());
      location.remove("text"); location.put("schemaVersion", "ontology-source-unit-location-v1");
      receipts.add(location);
    }
    ObjectNode before = verifiedOriginal.original();
    ObjectNode after = before.deepCopy();
    ObjectNode changes = (ObjectNode) patch.path("changes");
    changes.fields().forEachRemaining(field -> after.set(field.getKey(), field.getValue().deepCopy()));
    List<String> changedConnectionPaths = new ArrayList<>();
    if (patch.has("connectionEdits")) {
      ArrayNode edits = ((ArrayNode) patch.path("connectionEdits")).deepCopy();
      for (JsonNode node : edits) {
        JsonNode replacement = node.path("replacement");
        if (!(replacement instanceof ObjectNode connection)) {
          changedConnectionPaths.add("/connections/" + node.path("originalIndex").intValue());
          continue;
        }
        JsonNode entries = connection.get("support");
        if (!(entries instanceof ArrayNode items) || items.isEmpty())
          throw new IllegalArgumentException("connection source support is required");
        for (JsonNode item : items) {
          ObjectNode location = OntologyRefinementMaterial.resolveProtectedPatchV3Unit(
              recipe.actualInput(), recipe.sourceMap(), taskWire, item.path("sourceKey").asText());
          ((ObjectNode) item).put("quote", location.path("text").asText());
        }
        int index = node.path("originalIndex").intValue();
        if (!sameCanonical(before.path("connections").path(index), connection))
          changedConnectionPaths.add("/connections/" + index);
      }
      after.set("connections", OntologyRefinementMaterial.normalizeConnectionEdits(
          (ArrayNode) before.path("connections"), (ArrayNode) taskWire.path("editableConnectionIndices"), edits));
    }
    var target = policy.targets().get(0);
    if (!OntologyRecordCorrectionPolicy.lockedValueDifferencePaths(before, after, target.lockedFields()).isEmpty())
      throw new IllegalArgumentException("PATCH locked field changed");
    String from = after.path("from").asText(), to = after.path("to").asText();
    if (from.isBlank() || to.isBlank()) throw new IllegalArgumentException("PATCH endpoints unavailable");
    for (String field : List.of("referenceDirection", "businessDirection")) {
      JsonNode direction = after.path(field);
      if (direction.isNull() || direction.isMissingNode()) continue;
      if (!direction.isObject() || !endpointPair(from, to, direction.path("fromRef").asText(), direction.path("toRef").asText()))
        throw new IllegalArgumentException("PATCH direction is stale");
    }
    for (JsonNode edit : patch.path("connectionEdits")) {
      JsonNode connection = edit.path("replacement");
      if (connection.isObject()
          && !endpointPair(from, to, connection.path("holderRef").asText(), connection.path("targetRef").asText()))
        throw new IllegalArgumentException("PATCH connection is stale");
    }
    List<String> changed = new ArrayList<>();
    for (String field : target.allowedPatchFields()) {
      if ("connections".equals(field)) continue;
      if (!sameCanonical(before.get(field), after.get(field))) changed.add("/" + field);
    }
    changed.addAll(changedConnectionPaths);
    return new ProtectedPatchProjection(after, receipts, changed);
  }

  private static boolean endpointPair(String from, String to, String first, String second) {
    return !first.isBlank() && !second.isBlank()
        && ((from.equals(first) && to.equals(second)) || (from.equals(second) && to.equals(first)));
  }

  /** Reopens one actually started PATCH and binds its projection to private raw and ledger. */
  /** Authenticates a terminal historical execution without requiring an acceptable PATCH. */
  public void authenticateV8HistoricalExecution(
      AnalysisRunId runId, OntologyRecordCorrectionPolicy policy, VerifiedByTargetOriginal original,
      OntologyRecordCorrectionPolicy.RoundRecipe recipe, OntologyRecordCorrectionPolicy.HistoricalAttempt history,
      VerifiedSourceTextSet texts) {
    original.requirePolicy(policy);
    if (!store.isBoundTo(runId, "ontology-refinement") || !runId.value().equals(history.priorRunId()))
      throw new IllegalArgumentException("history journal mismatch");
    var target = policy.targets().get(0);
    ObjectNode task = recipe.taskTemplate();
    OntologyRefinementMaterial.verifyProtectedPatchV3SourceRecipe(recipe.actualInput(), recipe.sourceMap(), task, texts);
    var prepared = OntologyRefinementMaterial.prepareActualPatchV3(recipe.actualInput(), recipe.sourceMap(),
        new OntologyRefinementInput.Task(task), original);
    String key = prepared.request().taskId();
    var started = store.readOntologyStarted(key).orElseThrow(() -> new IllegalArgumentException("history start missing"));
    var outcome = store.readOntologyOutcome(key).orElseThrow(() -> new IllegalArgumentException("history outcome missing"));
    var raw = store.readOntologyRaw(key).orElseThrow(() -> new IllegalArgumentException("history raw missing"));
    var origin = store.ontologyRefinementRecordAttemptOrigin(target.stableIdentity(), recipe.round(), 3)
        .orElseThrow(() -> new IllegalArgumentException("history origin missing"));
    ObjectNode expected = JsonNodeFactory.instance.objectNode();
    expected.put("schemaVersion", "ontology-refinement-request-v1");
    expected.put("taskId", key); expected.put("taskKind", "PATCH");
    expected.put("systemInstructions", prepared.request().systemInstructions());
    expected.put("inputBase64", Base64.getEncoder().encodeToString(prepared.request().untrustedInputJson().copyToByteArray()));
    expected.put("schemaBase64", Base64.getEncoder().encodeToString(prepared.request().outputJsonSchema().copyToByteArray()));
    expected.put("maxOutputBytes", prepared.request().maxOutputBytes());
    expected.put("presentedUtf8Bytes", prepared.request().presentedUtf8Bytes());
    ObjectNode map = prepared.sourceMap();
    map.putObject("recordCorrection").put("stableIdentity", target.stableIdentity()).put("round", recipe.round());
    JsonNode metadata = outcome.path("metadata");
    String fingerprint = OntologyBusinessRefiner.fingerprint(prepared.request(), task);
    if (!key.equals(history.taskKey()) || !fingerprint.equals(history.inputFingerprint())
        || !fingerprint.equals(started.path("inputFingerprint").asText())
        || !fingerprint.equals(metadata.path("inputFingerprint").asText())
        || !"ontology-refinement-started-v1".equals(started.path("schemaVersion").asText())
        || !key.equals(started.path("taskKey").asText()) || !"PATCH".equals(started.path("kind").asText())
        || started.path("maxAttempts").asInt(-1) != 1 || !key.equals(outcome.path("taskKey").asText())
        || !"PATCH".equals(outcome.path("kind").asText()) || !metadata.path("requestStarted").asBoolean(false)
        || !metadata.path("requestEnded").asBoolean(false) || !sameCanonical(expected, outcome.path("request"))
        || !sameCanonical(task, metadata.path("frozenTask")) || !sameCanonical(map, metadata.path("sourceMap"))
        || !sameCanonical(task.path("modelConfiguration"), started.path("modelConfiguration"))
        || !sameCanonical(task.path("modelConfiguration"), metadata.path("modelConfiguration"))
        || !started.path("providerBindingKey").equals(metadata.path("providerBindingKey"))
        || !started.path("quotaScope").equals(metadata.path("quotaScope"))
        || !runId.value().equals(origin.path("runId").asText()) || !key.equals(origin.path("taskKey").asText())
        || origin.path("round").asInt(-1) != recipe.round() || !fingerprint.equals(origin.path("inputFingerprint").asText())
        || !history.outcomeSha256().equals(sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()))
        || raw.capturedUtf8() == null || !history.rawSha256().equals(sha256(raw.capturedUtf8().copyToByteArray()))
        || !raw.status().name().equals(metadata.path("rawCaptureStatus").asText())
        || !raw.status().name().equals(outcome.path("rawResponse").path("status").asText())
        || outcome.path("rawResponse").path("actualBytes").asLong(-1) != raw.actualBytes()
        || outcome.path("rawResponse").path("retentionLimitBytes").asLong(-1) != raw.retentionLimitBytes())
      throw new IllegalArgumentException("history execution mismatch");
    if (metadata.path("structureValid").asBoolean(false)
        && !sameCanonical(CANONICAL.parseStrictJson(raw.capturedUtf8()), outcome.path("response")))
      throw new IllegalArgumentException("history response mismatch");
  }

  public VerifiedProtectedPatch verifyV8EffectivePatch(
      AnalysisRunId runId, OntologyRecordCorrectionPolicy policy, VerifiedByTargetOriginal original,
      OntologyRecordCorrectionPolicy.RoundRecipe recipe, VerifiedSourceTextSet frozenSourceTexts) {
    Objects.requireNonNull(runId); Objects.requireNonNull(original).requirePolicy(policy);
    if (!store.isBoundTo(runId, "ontology-refinement")) throw new IllegalArgumentException("PATCH journal mismatch");
    var target = policy.targets().get(0);
    ObjectNode taskWire = recipe.taskTemplate();
    original.requireRecipe(taskWire, recipe.actualInput(), recipe.sourceMap());
    var prepared = OntologyRefinementMaterial.prepareActualPatchV3(recipe.actualInput(), recipe.sourceMap(),
        new OntologyRefinementInput.Task(taskWire), original);
    String taskKey = prepared.request().taskId();
    ObjectNode started = store.readOntologyStarted(taskKey).orElseThrow(() -> new IllegalArgumentException("PATCH start missing"));
    ObjectNode outcome = store.readOntologyOutcome(taskKey).orElseThrow(() -> new IllegalArgumentException("PATCH outcome missing"));
    var raw = store.readOntologyRaw(taskKey).orElseThrow(() -> new IllegalArgumentException("PATCH raw missing"));
    ObjectNode metadata = outcome.path("metadata") instanceof ObjectNode value ? value : null;
    ObjectNode request = outcome.path("request") instanceof ObjectNode value ? value : null;
    String fingerprint = OntologyBusinessRefiner.fingerprint(prepared.request(), taskWire);
    ObjectNode expectedRequest = JsonNodeFactory.instance.objectNode();
    expectedRequest.put("schemaVersion", "ontology-refinement-request-v1");
    expectedRequest.put("taskId", taskKey); expectedRequest.put("taskKind", "PATCH");
    expectedRequest.put("systemInstructions", prepared.request().systemInstructions());
    expectedRequest.put("inputBase64", Base64.getEncoder().encodeToString(prepared.request().untrustedInputJson().copyToByteArray()));
    expectedRequest.put("schemaBase64", Base64.getEncoder().encodeToString(prepared.request().outputJsonSchema().copyToByteArray()));
    expectedRequest.put("maxOutputBytes", prepared.request().maxOutputBytes());
    expectedRequest.put("presentedUtf8Bytes", prepared.request().presentedUtf8Bytes());
    ObjectNode expectedMap = prepared.sourceMap();
    expectedMap.putObject("recordCorrection").put("stableIdentity", target.stableIdentity()).put("round", recipe.round());
    var origin = store.ontologyRefinementRecordAttemptOrigin(target.stableIdentity(), recipe.round(), 3)
        .orElseThrow(() -> new IllegalArgumentException("PATCH ledger origin missing"));
    if (metadata == null || request == null || !sameCanonical(expectedRequest, request)
        || !sameCanonical(taskWire, metadata.path("frozenTask")) || !sameCanonical(expectedMap, metadata.path("sourceMap"))
        || !fingerprint.equals(started.path("inputFingerprint").asText())
        || !fingerprint.equals(metadata.path("inputFingerprint").asText())
        || !"ontology-refinement-started-v1".equals(started.path("schemaVersion").asText())
        || !taskKey.equals(started.path("taskKey").asText()) || !"PATCH".equals(started.path("kind").asText())
        || started.path("maxAttempts").asInt(-1) != 1
        || !sameCanonical(taskWire.path("modelConfiguration"), started.path("modelConfiguration"))
        || !sameCanonical(taskWire.path("modelConfiguration"), metadata.path("modelConfiguration"))
        || !taskKey.equals(outcome.path("taskKey").asText()) || !"PATCH".equals(outcome.path("kind").asText())
        || !metadata.path("requestStarted").asBoolean(false) || !metadata.path("requestEnded").asBoolean(false)
        || !metadata.path("structureValid").asBoolean(false)
        || !started.path("providerBindingKey").equals(metadata.path("providerBindingKey"))
        || !started.path("quotaScope").equals(metadata.path("quotaScope"))
        || !runId.value().equals(origin.path("runId").asText()) || !taskKey.equals(origin.path("taskKey").asText())
        || origin.path("round").asInt(-1) != recipe.round()
        || !fingerprint.equals(origin.path("inputFingerprint").asText())
        || raw.status() != org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.Status.COMPLETE
        || raw.capturedUtf8() == null || !"COMPLETE".equals(metadata.path("rawCaptureStatus").asText())
        || !"COMPLETE".equals(outcome.path("rawResponse").path("status").asText())
        || outcome.path("rawResponse").path("actualBytes").asLong(-1) != raw.actualBytes()
        || outcome.path("rawResponse").path("retentionLimitBytes").asLong(-1) != raw.retentionLimitBytes()
        || !sameCanonical(CANONICAL.parseStrictJson(raw.capturedUtf8()), outcome.path("response")))
      throw new IllegalArgumentException("PATCH private evidence mismatch");
    var projection = projectV8EffectivePatch(policy, original, recipe, (ObjectNode) outcome.path("response"), frozenSourceTexts);
    return new VerifiedProtectedPatch(OntologyRefinementInput.ReadingResult.reopen(outcome), projection,
        sha256(CANONICAL.encodeCanonical(started).copyToByteArray()),
        sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()), sha256(raw.capturedUtf8().copyToByteArray()),
        target.stableIdentity(), original.policySha256, raw.capturedUtf8().copyToByteArray(), runId.value(), fingerprint);
  }

  /** Applies only the authenticated projection to the verified v8 baseline, preserving siblings. */
  public static OntologyRefinementInput.EffectiveCatalog applyV8EffectivePatch(
      org.sourceanalysis.app.runtime.OntologyArtifactReader.OpenedScopedRefinementParent parent,
      OntologyRecordCorrectionPolicy policy,
      VerifiedByTargetOriginal original, VerifiedProtectedPatch patch) {
    return applyV8EffectivePatch(parent, parent.effectiveCatalog(), policy, original, patch);
  }

  public static OntologyRefinementInput.EffectiveCatalog applyV8EffectivePatch(
      org.sourceanalysis.app.runtime.OntologyArtifactReader.OpenedScopedRefinementParent parent,
      OntologyRefinementInput.EffectiveCatalog current, OntologyRecordCorrectionPolicy policy,
      VerifiedByTargetOriginal original, VerifiedProtectedPatch patch) {
    Objects.requireNonNull(parent); Objects.requireNonNull(original).requirePolicy(policy); Objects.requireNonNull(patch);
    if (!parent.checkpoint().equals(original.parentCheckpoint)) throw new IllegalArgumentException("PATCH parent mismatch");
    var target = policy.targets().get(0);
    if (!target.stableIdentity().equals(patch.stableIdentity) || !original.policySha256.equals(patch.policySha256))
      throw new IllegalArgumentException("PATCH authority mismatch");
    ObjectNode catalog = current.toJson();
    requireCurrentBaseline(parent, catalog);
    JsonNode relationsNode = catalog.get("relations"), rawNode = catalog.get("rawArtifacts");
    if (!(relationsNode instanceof ArrayNode relations) || !(rawNode instanceof ArrayNode rawArtifacts))
      throw new IllegalArgumentException("PATCH baseline unavailable");
    int matched = -1;
    for (int index = 0; index < relations.size(); index++) {
      JsonNode row = relations.get(index);
      if (!target.recordKey().equals(row.path("key").asText())) continue;
      if (matched >= 0 || !sameCanonical(row, original.original)) throw new IllegalArgumentException("PATCH baseline drift");
      matched = index;
    }
    if (matched < 0) throw new IllegalArgumentException("PATCH target missing from baseline");
    relations.set(matched, patch.projection.after());
    String patchTask = patch.result.toJson().path("taskKey").asText();
    for (JsonNode prior : rawArtifacts)
      if (patchTask.equals(prior.path("taskRef").asText())
          && "ACTUAL_MODEL_RESPONSE_CAPTURED".equals(prior.path("diagnostic").asText()))
        throw new IllegalArgumentException("PATCH raw already present");
    rawArtifacts.addObject().put("taskRef", patchTask).put("diagnostic", "ACTUAL_MODEL_RESPONSE_CAPTURED")
        .put("rawBytes", new String(patch.rawBytes, StandardCharsets.UTF_8));
    return OntologyRefinementInput.EffectiveCatalog.reopen(catalog);
  }

  /** Applies a recorded isolated relation only after its real PATCH and original BUILD are verified. */
  public static OntologyRefinementInput.EffectiveCatalog applyV8IsolatedPatch(
      org.sourceanalysis.app.runtime.OntologyArtifactReader.OpenedScopedRefinementParent parent,
      OntologyRecordCorrectionPolicy policy, VerifiedByTargetOriginal original, VerifiedProtectedPatch patch) {
    return applyV8IsolatedPatch(parent, parent.effectiveCatalog(), policy, original, patch);
  }

  public static OntologyRefinementInput.EffectiveCatalog applyV8IsolatedPatch(
      org.sourceanalysis.app.runtime.OntologyArtifactReader.OpenedScopedRefinementParent parent,
      OntologyRefinementInput.EffectiveCatalog current, OntologyRecordCorrectionPolicy policy,
      VerifiedByTargetOriginal original, VerifiedProtectedPatch patch) {
    Objects.requireNonNull(parent); Objects.requireNonNull(original).requirePolicy(policy); Objects.requireNonNull(patch);
    var target = policy.targets().get(0);
    if (target.recordKey() != null || !parent.checkpoint().equals(original.parentCheckpoint)
        || !target.stableIdentity().equals(patch.stableIdentity) || !original.policySha256.equals(patch.policySha256))
      throw new IllegalArgumentException("isolated PATCH authority mismatch");
    ObjectNode receipt = (ObjectNode) policy.protectedV4Wire().path("targets").path(0).path("originalBuildReceipt");
    String task = receipt.path("taskKey").asText(), slot = receipt.path("targetSlot").asText(), path = target.recordPath();
    ArrayNode namespace = parent.isolatedReplayNamespace(task, slot, "relations", path);
    ObjectNode catalog = current.toJson();
    requireCurrentBaseline(parent, catalog);
    ObjectNode isolatedTarget = parent.isolatedReplayEvidence(task, slot, "relations", path);
    int isolatedMatches = 0;
    for (JsonNode row : catalog.path("isolated"))
      if (sameCanonical(row, isolatedTarget.path("isolatedRow"))) isolatedMatches++;
    if (isolatedMatches != 1) throw new IllegalArgumentException("current isolated target mismatch");
    for (JsonNode row : catalog.path("relations"))
      if (isolatedTarget.path("namespaceAddress").equals(row.path("key")))
        throw new IllegalArgumentException("isolated target already materialized");
    ObjectNode readingEvidence = parent.readingEvidence(task);
    ObjectNode readingResult = (ObjectNode) readingEvidence.path("readingResult");
    JsonNode targetRef = readingEvidence.path("actualInput").path("targetSlots").path(slot).path("targetRef");
    if (!targetRef.isObject()) throw new IllegalArgumentException("isolated target slot missing");
    ArrayNode rawObjects = JsonNodeFactory.instance.arrayNode();
    Set<String> external = new LinkedHashSet<>();
    JsonNode slotObjects = original.buildResponse.path("byTarget").path(slot).path("records").path("objects");
    if (!slotObjects.isArray()) throw new IllegalArgumentException("isolated objects unavailable");
    int patchRound = patch.result.toJson().path("metadata").path("sourceMap").path("recordCorrection").path("round").asInt(-1);
    if (patchRound < 1 || patchRound > target.recipes().size()) throw new IllegalArgumentException("invalid PATCH round");
    for (JsonNode candidate : target.recipes().get(patchRound - 1).taskTemplate().path("candidateMenu")) {
      if (!"objects".equals(candidate.path("category").asText())) continue;
      String key = candidate.path("key").asText();
      int rawIndex = -1;
      for (int i = 0; i < slotObjects.size(); i++) if (key.equals(slotObjects.path(i).path("key").asText())) {
        if (rawIndex >= 0) throw new IllegalArgumentException("ambiguous isolated object");
        rawIndex = i;
      }
      if (rawIndex < 0) { external.add(key); continue; }
      String objectPath = "/byTarget/" + slot.replace("~", "~0").replace("/", "~1") + "/records/objects/" + rawIndex;
      ObjectNode evidence = parent.isolatedReplayEvidence(task, slot, "objects", objectPath);
      if (!sameCanonical(candidate.path("record"), slotObjects.path(rawIndex))
          || !sha256(CANONICAL.encodeCanonical(slotObjects.path(rawIndex)).copyToByteArray()).equals(evidence.path("rawRecordSha256").asText()))
        throw new IllegalArgumentException("isolated object source mismatch");
      rawObjects.add(slotObjects.path(rawIndex).deepCopy());
    }
    for (JsonNode entry : namespace)
      if ("objects".equals(entry.path("category").asText())
          && external.contains(entry.path("address").asText())) external.add(entry.path("localKey").asText());
    ObjectNode rawRelation = patch.projection.after();
    Set<String> required = new LinkedHashSet<>();
    required.add(rawRelation.path("from").asText()); required.add(rawRelation.path("to").asText());
    for (JsonNode connection : rawRelation.path("connections")) {
      required.add(connection.path("holderRef").asText()); required.add(connection.path("targetRef").asText());
    }
    if (required.contains("")) throw new IllegalArgumentException("isolated relation endpoints missing");
    List<ObjectNode> objects = OntologyRefinementOverlay.validateRecordedObjectDependencies(catalog, rawObjects, namespace, required, external);
    ObjectNode relation = parent.rewriteIsolatedReplayRecord(task, slot, "relations", path, rawRelation);
    ArrayNode origins = (ArrayNode) catalog.path("metadata").path("responseLocalKeyOrigins");
    ArrayNode destination = (ArrayNode) catalog.path("objects");
    List<ObjectNode> additions = new ArrayList<>();
    for (ObjectNode object : objects) {
      ObjectNode expected = OntologyRefinementOverlay.materializeRecordedMember(object, readingResult, slot, targetRef);
      ObjectNode existing = null;
      for (JsonNode candidate : destination) if (object.path("key").equals(candidate.path("key"))) {
        if (existing != null || !(candidate instanceof ObjectNode row)) throw new IllegalArgumentException("ambiguous dependency");
        existing = row;
      }
      if (existing != null) {
        if (!sameCanonical(existing, expected)) throw new IllegalArgumentException("prior dependency differs");
        requireIsolatedOrigin(origins, namespace, task, slot, "objects", object.path("key").asText());
      } else additions.add(object);
    }
    OntologyRefinementOverlay.validateRecordedProjectedMembers(parent.input(), catalog, additions, relation, readingResult, namespace);
    for (ObjectNode object : additions) {
      retainIsolatedOrigin(origins, namespace, task, slot, "objects", object.path("key").asText());
      destination.add(OntologyRefinementOverlay.materializeRecordedMember(object, readingResult, slot, targetRef));
    }
    retainIsolatedOrigin(origins, namespace, task, slot, "relations", relation.path("key").asText());
    ((ArrayNode) catalog.path("relations")).add(OntologyRefinementOverlay.materializeRecordedMember(
        relation, original.original(), readingResult, slot, targetRef));
    ArrayNode rawArtifacts = (ArrayNode) catalog.path("rawArtifacts");
    String patchTask = patch.result.toJson().path("taskKey").asText();
    for (JsonNode prior : rawArtifacts)
      if (patchTask.equals(prior.path("taskRef").asText()) && "ACTUAL_MODEL_RESPONSE_CAPTURED".equals(prior.path("diagnostic").asText()))
        throw new IllegalArgumentException("PATCH raw already present");
    rawArtifacts.addObject().put("taskRef", patchTask).put("diagnostic", "ACTUAL_MODEL_RESPONSE_CAPTURED")
        .put("rawBytes", new String(patch.rawBytes, StandardCharsets.UTF_8));
    return OntologyRefinementInput.EffectiveCatalog.reopen(catalog);
  }

  private static void retainIsolatedOrigin(ArrayNode origins, ArrayNode namespace, String task,
      String slot, String category, String address) {
    String rawKey = null;
    for (JsonNode entry : namespace)
      if (category.equals(entry.path("category").asText()) && address.equals(entry.path("address").asText())) {
        if (rawKey != null) throw new IllegalArgumentException("ambiguous dependency namespace");
        rawKey = entry.path("localKey").asText();
      }
    if (rawKey == null || rawKey.isBlank()) throw new IllegalArgumentException("dependency namespace unavailable");
    for (JsonNode origin : origins)
      if (address.equals(origin.path("address").asText())) throw new IllegalArgumentException("dependency namespace collision");
    origins.addObject().put("taskKey", task + ":" + slot).put("category", category)
        .put("localKey", rawKey).put("address", address);
  }

  private static void requireIsolatedOrigin(ArrayNode origins, ArrayNode namespace, String task,
      String slot, String category, String address) {
    String rawKey = null;
    for (JsonNode entry : namespace)
      if (category.equals(entry.path("category").asText()) && address.equals(entry.path("address").asText())) {
        if (rawKey != null) throw new IllegalArgumentException("ambiguous dependency namespace");
        rawKey = entry.path("localKey").asText();
      }
    int matches = 0;
    for (JsonNode origin : origins)
      if ((task + ":" + slot).equals(origin.path("taskKey").asText())
          && category.equals(origin.path("category").asText())
          && java.util.Objects.equals(rawKey, origin.path("localKey").asText())
          && address.equals(origin.path("address").asText())) matches++;
    if (rawKey == null || matches != 1) throw new IllegalArgumentException("prior dependency origin mismatch");
  }

  private static void requireCurrentBaseline(
      org.sourceanalysis.app.runtime.OntologyArtifactReader.OpenedScopedRefinementParent origin,
      ObjectNode current) {
    ObjectNode original = origin.effectiveCatalog().toJson();
    for (String field : List.of("sourceBasis", "scope", "baseCheckpoint"))
      if (!sameCanonical(original.path(field), current.path(field)))
        throw new IllegalArgumentException("current protected baseline mismatch");
  }

  /** Creates the source-association view only from a verified actual PATCH projection. */
  public static ObjectNode projectV8EffectivePatchView(
      org.sourceanalysis.app.runtime.OntologyArtifactReader.OpenedScopedRefinementParent parent,
      OntologyRecordCorrectionPolicy policy, VerifiedByTargetOriginal original, VerifiedProtectedPatch patch) {
    var effective = policy.targets().get(0).recordKey() == null
        ? applyV8IsolatedPatch(parent, policy, original, patch)
        : applyV8EffectivePatch(parent, policy, original, patch);
    return projectProtectedPatchView(parent, effective, null, policy, original, patch);
  }

  public static ObjectNode projectProtectedPatchView(
      org.sourceanalysis.app.runtime.OntologyArtifactReader.OpenedScopedRefinementParent parent,
      OntologyRefinementInput.EffectiveCatalog effective, ObjectNode verifiedPriorDerived,
      OntologyRecordCorrectionPolicy policy, VerifiedByTargetOriginal original, VerifiedProtectedPatch patch) {
    Objects.requireNonNull(original).requirePolicy(policy);
    if (!parent.checkpoint().equals(original.parentCheckpoint)
        || !original.policySha256.equals(patch.policySha256)
        || !policy.targets().get(0).stableIdentity().equals(patch.stableIdentity))
      throw new IllegalArgumentException("protected view authority mismatch");
    requireCurrentBaseline(parent, effective.toJson());
    ObjectNode view = OntologyFreshCandidateView.project(parent.input(), effective);
    if (verifiedPriorDerived != null) {
      if (!(verifiedPriorDerived.path("memberEvidence") instanceof ArrayNode previous))
        throw new IllegalArgumentException("prior member evidence missing");
      ((ArrayNode) view.path("memberEvidence")).addAll(previous.deepCopy());
    }
    if (!patch.projection.changedFields().isEmpty()) {
      ObjectNode evidence = ((ArrayNode) view.path("memberEvidence")).addObject();
      evidence.put("schemaVersion", "ontology-protected-change-evidence-v1");
      evidence.put("authority", "PROTECTED_CHANGE_EVIDENCE");
      evidence.put("kind", "relations");
      var target = policy.targets().get(0);
      if (target.recordKey() != null) evidence.put("id", target.recordKey());
      else {
        ObjectNode receipt = (ObjectNode) policy.protectedV4Wire().path("targets").path(0).path("originalBuildReceipt");
        evidence.put("id", parent.isolatedReplayEvidence(receipt.path("taskKey").asText(),
            receipt.path("targetSlot").asText(), "relations", target.recordPath()).path("namespaceAddress").asText());
      }
      ArrayNode paths = evidence.putArray("changedFieldPaths");
      patch.projection.changedFields().forEach(paths::add);
      evidence.set("evidence", patch.projection.sourceReceipts());
      ObjectNode provenance = evidence.putObject("provenance");
      provenance.put("patchRunId", patch.runId);
      provenance.put("taskKey", patch.result.toJson().path("taskKey").asText());
      provenance.put("inputFingerprint", patch.inputFingerprint);
      provenance.put("rawSha256", patch.rawSha256);
      evidence.put("businessCorrect", false);
    }
    return view;
  }

  public static final class VerifiedProtectedPatch {
    private final OntologyRefinementInput.ReadingResult result;
    private final ProtectedPatchProjection projection;
    private final String startedSha256, outcomeSha256, rawSha256;
    private final String stableIdentity, policySha256;
    private final String runId, inputFingerprint;
    private final byte[] rawBytes;
    private VerifiedProtectedPatch(OntologyRefinementInput.ReadingResult result, ProtectedPatchProjection projection,
        String startedSha256, String outcomeSha256, String rawSha256, String stableIdentity,
        String policySha256, byte[] rawBytes, String runId, String inputFingerprint) {
      this.result = result; this.projection = projection;
      this.startedSha256 = startedSha256; this.outcomeSha256 = outcomeSha256; this.rawSha256 = rawSha256;
      this.stableIdentity = stableIdentity; this.policySha256 = policySha256; this.rawBytes = rawBytes.clone();
      this.runId = runId; this.inputFingerprint = inputFingerprint;
    }
    public OntologyRefinementInput.ReadingResult result() { return result; }
    public ProtectedPatchProjection projection() { return projection; }
    public String startedSha256() { return startedSha256; }
    public String outcomeSha256() { return outcomeSha256; }
    public String rawSha256() { return rawSha256; }
  }

  private static void requireScopedGeneratedOriginal(
      OntologyRecordCorrectionPolicy.Target target,
      OntologyRefinementExecutionContext.ScopedProtectedOriginal protectedOriginal,
      OntologyRefinementInput.ReadingResult originalReading) {
    OntologyRecordCorrectionPolicy.OriginalBuildReceipt receipt = target.originalBuildReceipt();
    ObjectNode outcome = originalReading.toJson();
    ObjectNode started =
        protectedOriginal
            .priorResultStore()
            .readOntologyStarted(receipt.taskKey())
            .orElseThrow(
                () -> new IllegalArgumentException("saved BUILD start receipt is missing"));
    ObjectNode savedOutcome =
        protectedOriginal
            .priorResultStore()
            .readOntologyOutcome(receipt.taskKey())
            .orElseThrow(
                () -> new IllegalArgumentException("saved BUILD outcome is missing"));
    var raw =
        protectedOriginal
            .priorResultStore()
            .readOntologyRaw(receipt.taskKey())
            .orElseThrow(
                () -> new IllegalArgumentException("saved BUILD raw response is missing"));
    if (!receipt.priorV5Checkpoint().equals(protectedOriginal.priorV5Checkpoint())
        || !receipt.priorRunId().equals(started.path("runId").asText(receipt.priorRunId()))
        || !receipt.startedSha256().equals(sha256(CANONICAL.encodeCanonical(started).copyToByteArray()))
        || !receipt.outcomeSha256().equals(sha256(CANONICAL.encodeCanonical(savedOutcome).copyToByteArray()))
        || !savedOutcome.equals(outcome)
        || !receipt.taskKey().equals(text(started, "taskKey"))
        || !receipt.taskKey().equals(text(savedOutcome, "taskKey"))
        || !"BUILD".equals(text(started, "kind"))
        || !"BUILD".equals(text(savedOutcome, "kind"))
        || !receipt.inputFingerprint().equals(text(started, "inputFingerprint"))
        || !receipt.inputFingerprint().equals(savedOutcome.path("metadata").path("inputFingerprint").asText())
        || !savedOutcome.path("metadata").path("requestStarted").asBoolean(false)
        || !savedOutcome.path("metadata").path("requestEnded").asBoolean(false)
        || !savedOutcome.path("metadata").path("structureValid").asBoolean(false)
        || raw.status() != org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.Status.COMPLETE
        || raw.capturedUtf8() == null
        || !receipt.rawSha256().equals(sha256(raw.capturedUtf8().copyToByteArray()))) {
      throw new IllegalArgumentException("saved BUILD receipt drift");
    }
    ObjectNode response =
        savedOutcome.path("response") instanceof ObjectNode value
            ? value
            : null;
    if (response == null
        || !CANONICAL.parseStrictJson(raw.capturedUtf8()).equals(response)) {
      throw new IllegalArgumentException("saved BUILD raw response drift");
    }
    String targetKey = target.recordKey() == null ? target.recordPath() : target.recordKey();
    ObjectNode responseOriginal =
        exactlyOneRecord(response, target.category(), targetKey, "saved BUILD response");
    ObjectNode priorOriginal =
        exactlyOneRecord(
            protectedOriginal.priorEffectiveCatalog().toJson(),
            effectiveCategory(target.category()),
            targetKey,
            "prior v5 effective catalog");
    if (!target.originalPreimageSha256()
            .equals(sha256(CANONICAL.encodeCanonical(responseOriginal).copyToByteArray()))
        || !effectiveRecordContains(priorOriginal, responseOriginal)) {
      throw new IllegalArgumentException("saved BUILD target preimage drift");
    }
    for (OntologyRecordCorrectionPolicy.RoundRecipe recipe : target.recipes()) {
      ObjectNode recipeOriginal = originalRecord(target, recipe.taskTemplate());
      if (!target.originalPreimageSha256()
              .equals(sha256(CANONICAL.encodeCanonical(recipeOriginal).copyToByteArray()))
          || !sameCanonical(responseOriginal, recipeOriginal)) {
        throw new IllegalArgumentException("protected correction recipe preimage drift");
      }
    }
  }

  /** Finds the only actual record addressed by the protected receipt; policy text cannot select it. */
  private static ObjectNode exactlyOneRecord(
      ObjectNode container, String category, String key, String description) {
    JsonNode records = container.get(category);
    if (!(records instanceof ArrayNode values)) {
      throw new IllegalArgumentException(description + " record collection is invalid");
    }
    ObjectNode selected = null;
    for (JsonNode value : values) {
      if (value instanceof ObjectNode record && key.equals(text(record, "key"))) {
        if (selected != null) {
          throw new IllegalArgumentException(description + " target is ambiguous");
        }
        selected = record;
      }
    }
    if (selected == null) {
      throw new IllegalArgumentException(description + " target is missing");
    }
    return selected.deepCopy();
  }

  private static String effectiveCategory(String category) {
    return "links".equals(category) ? "relations" : category;
  }

  private static boolean sameCanonical(JsonNode left, JsonNode right) {
    return left != null
        && right != null
        && CANONICAL.encodeCanonical(left).equals(CANONICAL.encodeCanonical(right));
  }

  /** The effective catalog may add lifecycle fields, but it may not rewrite the saved record. */
  private static boolean effectiveRecordContains(ObjectNode effective, ObjectNode savedRecord) {
    var fields = savedRecord.fields();
    while (fields.hasNext()) {
      var field = fields.next();
      if (!sameCanonical(effective.get(field.getKey()), field.getValue())) return false;
    }
    return true;
  }

  /**
   * Audits only responses returned for this batch's newly prepared PATCHes. A source/shape pass
   * reaches review, never automatic semantic adoption; a missing response or uncertain start is
   * terminal and does not authorise another physical call.
   */
  public Batch advance(Batch prior, List<OntologyRefinementInput.ReadingResult> patchResults) {
    Objects.requireNonNull(prior, "prior correction batch");
    Objects.requireNonNull(patchResults, "patch results");
    Map<String, OntologyRefinementInput.ReadingResult> byTask = new LinkedHashMap<>();
    for (OntologyRefinementInput.ReadingResult result : patchResults) {
      String taskKey = result.toJson().path("taskKey").asText();
      if (byTask.putIfAbsent(taskKey, result) != null) {
        throw new IllegalArgumentException("duplicate correction PATCH result");
      }
    }
    List<Issue> allIssues = new ArrayList<>(prior.issues());
    List<TargetState> states = new ArrayList<>(prior.targetStates());
    List<PreparedAttempt> next = new ArrayList<>();
    for (PreparedAttempt attempt : prior.preparedAttempts()) {
      OntologyRefinementInput.ReadingResult result = byTask.remove(attempt.preparedRead().request().taskId());
      if (result == null) throw new IllegalArgumentException("correction PATCH result is missing");
      ObjectNode outcome = result.toJson();
      ObjectNode response = outcome.path("response") instanceof ObjectNode value ? value : null;
      boolean observedProviderStart = outcome.path("metadata").path("requestStarted").asBoolean(false);
      RecordLedger ledger;
      try {
        ledger = recordLedger(attempt.target());
      } catch (RuntimeException invalid) {
        allIssues.add(
            new Issue(
                attempt.target().stableIdentity(),
                attempt.target().recordPath() == null ? "" : attempt.target().recordPath(),
                "RECORD_LEDGER_INVALID",
                "stable correction-attempt ledger cannot be reopened exactly"));
        replaceState(
            states,
            attempt.target(),
            "RECORD_LEDGER_INVALID",
            0,
            observedProviderStart,
            -1);
        continue;
      }
      boolean unknownStarted = outcome.path("metadata").path("requestStarted").asBoolean(false)
          && !outcome.path("metadata").path("requestEnded").asBoolean(false);
      if (unknownStarted) {
        replaceState(
            states,
            attempt.target(),
            "UNRESOLVED_TERMINAL",
            ledger.nextRound(),
            observedProviderStart,
            ledger.usedAttempts());
        continue;
      }
      List<Issue> found = new ArrayList<>();
      if (response == null) {
        if (!retryablePayloadFailure(outcome)) {
          replaceState(
              states,
              attempt.target(),
              "UNRESOLVED_TERMINAL",
              ledger.nextRound(),
              observedProviderStart,
              ledger.usedAttempts());
          continue;
        }
        found.add(
            new Issue(
                attempt.target().stableIdentity(),
                "/response",
                "MODEL_RESPONSE_PAYLOAD_INVALID",
                "terminal response was unavailable after a retryable response-validation failure"));
      } else {
        ObjectNode locks = JsonNodeFactory.instance.objectNode();
        ArrayNode locked = locks.putArray("lockedPaths");
        attempt.target().lockedFields().forEach(locked::add);
        ObjectNode audit =
            audit(
                attempt.originalRecord(),
                attempt.preparedRead().input(),
                response,
                attempt.preparedRead().input(),
                locks);
        found.addAll(issues(attempt.target(), audit));
        if (!outcome.path("metadata").path("structureValid").asBoolean(false)) {
          found.add(
              new Issue(
                  attempt.target().stableIdentity(),
                  "/response",
                  "MODEL_RESPONSE_STRUCTURE_INVALID",
                  "response did not satisfy the frozen PATCH schema"));
        }
      }
      allIssues.addAll(found);
      if (found.isEmpty()) {
        replaceState(
            states,
            attempt.target(),
            "AWAITING_REVIEW",
            ledger.nextRound(),
            observedProviderStart,
            ledger.usedAttempts());
        continue;
      }
      int nextRound = ledger.nextRound();
      if (ledger.usedAttempts() >= 3
          || nextRound < 1
          || nextRound > 3
          || nextRound > attempt.target().recipes().size()) {
        replaceState(
            states,
            attempt.target(),
            "EXHAUSTED_REPLAY_ONLY",
            nextRound,
            observedProviderStart,
            ledger.usedAttempts());
        continue;
      }
      try {
        next.add(
            prepare(
                attempt.target(),
                attempt.target().recipes().get(nextRound - 1),
                found,
                response,
                response == null ? rawOutputExcerpt(attempt.preparedRead().request().taskId()) : null,
                prior.frozenSourceTexts));
        replaceState(
            states,
            attempt.target(),
            "PENDING",
            nextRound,
            observedProviderStart,
            ledger.usedAttempts());
      } catch (RuntimeException unavailable) {
        allIssues.add(
            new Issue(
                attempt.target().stableIdentity(),
                attempt.target().recordPath() == null ? "" : attempt.target().recordPath(),
                "SOURCE_RECIPE_UNAVAILABLE",
                "registered PATCH recipe cannot be verified against frozen source"));
        replaceState(
            states,
            attempt.target(),
            "SOURCE_RECIPE_UNAVAILABLE",
            nextRound,
            observedProviderStart,
            ledger.usedAttempts());
      }
    }
    if (!byTask.isEmpty()) throw new IllegalArgumentException("unbound correction PATCH result");
    return new Batch(next, Map.of(), prior.replayedHistoricalResults(), allIssues, states, prior.policy, prior.frozenSourceTexts);
  }

  private static PreparedAttempt prepare(
      OntologyRecordCorrectionPolicy.Target target,
      OntologyRecordCorrectionPolicy.RoundRecipe recipe,
      List<Issue> discovered,
      ObjectNode priorModelResponse,
      String priorRawOutput,
      VerifiedSourceTextSet frozenSourceTexts) {
    ObjectNode task = recipe.taskTemplate();
    task.put("taskKey", derivedTaskKey(target.stableIdentity(), recipe.round()));
    validateTargetTask(target, recipe, task);
    ArrayNode namedErrors = task.putArray("namedErrors");
    LinkedHashSet<String> allErrors = new LinkedHashSet<>(recipe.namedErrors());
    for (Issue issue : discovered) {
      allErrors.add(issue.code() + "@" + issue.recordPath() + ": " + issue.detail());
    }
    appendPriorModelExcerpts(allErrors, target, discovered, priorModelResponse, priorRawOutput);
    allErrors.forEach(namedErrors::add);
    OntologyRefinementMaterial.verifyFrozenSourceRecipe(
        recipe.actualInput(), recipe.sourceMap(), task, frozenSourceTexts);
    OntologyRefinementInput.Task verified =
        new OntologyRefinementInput.Task(task, recipe.actualInput(), recipe.sourceMap());
    OntologyRefinementInput.PreparedRead prepared =
        OntologyRefinementMaterial.prepareActual(
            verified.verifiedActualInput(), verified.verifiedSourceMap(), verified);
    requirePreparedBlocks(prepared.input(), recipe.requiredSourceBlocks());
    ObjectNode privateMap = prepared.sourceMap();
    privateMap
        .putObject("recordCorrection")
        .put("stableIdentity", target.stableIdentity())
        .put("round", recipe.round());
    OntologyRefinementInput.PreparedRead linked =
        new OntologyRefinementInput.PreparedRead(
            prepared.request(), prepared.input(), prepared.schema(), privateMap, prepared.presentedUtf8Bytes());
    return new PreparedAttempt(target, recipe, originalRecord(target, task), linked);
  }

  private static void validateTargetTask(
      OntologyRecordCorrectionPolicy.Target target,
      OntologyRecordCorrectionPolicy.RoundRecipe recipe,
      ObjectNode task) {
    if (!"PATCH".equals(text(task, "kind"))
        || !target.category().equals(text(task, "targetKind"))
        || !target.originalPreimageSha256().equals(text(task, "preimageSha256"))
        || recipe.round() != task.path("round").asInt(-1)
        || !target.allowedPatchFields().equals(texts(task.path("allowedFields")))) {
      throw new IllegalArgumentException("record correction PATCH task drift");
    }
    String targetIdentity = target.recordKey() == null ? target.recordPath() : target.recordKey();
    if (!targetIdentity.equals(text(task, "targetKey"))) {
      throw new IllegalArgumentException("record correction PATCH target drift");
    }
    ObjectNode original = originalRecord(target, task);
    if (!target.originalPreimageSha256().equals(sha256(CANONICAL.encodeCanonical(original).copyToByteArray()))) {
      throw new IllegalArgumentException("record correction original preimage drift");
    }
  }

  private static String derivedTaskKey(String stableIdentity, int round) {
    if (stableIdentity == null || !stableIdentity.matches("[0-9a-f]{64}") || round < 1 || round > 3) {
      throw new IllegalArgumentException("record correction task identity is invalid");
    }
    return "record-correction-" + stableIdentity + "-r" + round;
  }

  private static ObjectNode originalRecord(OntologyRecordCorrectionPolicy.Target target, ObjectNode task) {
    JsonNode candidates = task.get("candidateMenu");
    if (!(candidates instanceof ArrayNode menu)) throw new IllegalArgumentException("record correction candidate menu is invalid");
    String key = target.recordKey() == null ? target.recordPath() : target.recordKey();
    for (JsonNode candidate : menu) {
      if (candidate instanceof ObjectNode value
          && target.category().equals(text(value, "category"))
          && key.equals(text(value, "key"))
          && value.get("record") instanceof ObjectNode record) {
        return record.deepCopy();
      }
    }
    throw new IllegalArgumentException("record correction target is absent from candidate menu");
  }

  private static void requirePreparedBlocks(
      ObjectNode preparedInput, List<OntologyRecordCorrectionPolicy.RequiredSourceBlock> required) {
    Set<String> actual = new HashSet<>();
    JsonNode uses = preparedInput.get("sourceUses");
    if (!(uses instanceof ArrayNode sourceUses)) throw new IllegalArgumentException("prepared correction source uses are invalid");
    for (JsonNode use : sourceUses) {
      if (!(use instanceof ObjectNode source)) continue;
      String sourceRef = text(source, "sourceRef");
      JsonNode blocks = source.get("blocks");
      if (!(blocks instanceof ArrayNode)) continue;
      for (JsonNode block : blocks) {
        if (block instanceof ObjectNode value) actual.add(sourceRef + "\u0000" + text(value, "blockRef"));
      }
    }
    for (OntologyRecordCorrectionPolicy.RequiredSourceBlock block : required) {
      if (!actual.contains(block.sourceRef() + "\u0000" + block.blockRef())) {
        throw new IllegalArgumentException("required correction source block was not prepared");
      }
    }
  }

  private static boolean retryablePayloadFailure(ObjectNode outcome) {
    if (!outcome.path("metadata").path("requestEnded").asBoolean(false)) return false;
    JsonNode diagnostics = outcome.get("diagnostics");
    if (!(diagnostics instanceof ArrayNode values)) return false;
    for (JsonNode value : values) {
      String code = value.path("code").asText();
      if (code.startsWith("ONTOLOGY_REFINEMENT_RESPONSE_")
          || "ONTOLOGY_REFINEMENT_RAW_CAPTURE_MISMATCH".equals(code)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Gives the next bounded PATCH the actual previous bad model material as an explicitly
   * untrusted error excerpt.  It is neither a source quotation nor a corrected business answer.
   */
  private static void appendPriorModelExcerpts(
      LinkedHashSet<String> errors,
      OntologyRecordCorrectionPolicy.Target target,
      List<Issue> discovered,
      ObjectNode priorModelResponse,
      String priorRawOutput) {
    if (priorModelResponse == null) {
      if (priorRawOutput != null && !priorRawOutput.isBlank()) {
        errors.add("PRIOR_MODEL_RAW_UNTRUSTED=" + priorRawOutput);
      }
      return;
    }
    for (Issue issue : discovered) {
      JsonNode prior = priorModelResponse.at(issue.recordPath());
      if (!prior.isMissingNode()) {
        errors.add(
            "PRIOR_MODEL_OUTPUT_UNTRUSTED "
                + issue.recordPath()
                + "="
                + new String(CANONICAL.encodeCanonical(prior).copyToByteArray(), StandardCharsets.UTF_8));
      }
    }
    JsonNode patch = priorModelResponse.get("patch");
    if (!(patch instanceof ObjectNode patchObject)) return;
    ObjectNode allowed = JsonNodeFactory.instance.objectNode();
    for (String field : target.allowedPatchFields()) {
      JsonNode value = patchObject.get(field);
      if (value != null) allowed.set(field, value.deepCopy());
    }
    if (!allowed.isEmpty()) {
      errors.add(
          "PRIOR_MODEL_PATCH_UNTRUSTED="
              + new String(CANONICAL.encodeCanonical(allowed).copyToByteArray(), StandardCharsets.UTF_8));
    }
  }

  /** Bounded receipt excerpt for a malformed terminal response; it is never treated as source. */
  private String rawOutputExcerpt(String taskKey) {
    return rawOutputExcerpt(null, taskKey);
  }

  private String rawOutputExcerpt(AnalysisRunId runId, String taskKey) {
    var capture =
        runId == null
            ? store.readOntologyRaw(taskKey).orElse(null)
            : store.readOntologyRaw(runId, taskKey).orElse(null);
    if (capture == null || capture.capturedUtf8() == null || !"COMPLETE".equals(capture.status().name())) {
      return null;
    }
    String raw = new String(capture.capturedUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    int limit = 8_192;
    return raw.length() <= limit
        ? raw
        : raw.substring(0, limit) + " [TRUNCATED_ACTUAL_RAW_RESPONSE]";
  }

  private static List<Issue> issues(OntologyRecordCorrectionPolicy.Target target, ObjectNode audit) {
    List<Issue> result = new ArrayList<>();
    JsonNode values = audit.get("issues");
    if (!(values instanceof ArrayNode array)) return result;
    for (JsonNode value : array) {
      if (value instanceof ObjectNode issue) {
        result.add(new Issue(target.stableIdentity(), text(issue, "path"), text(issue, "code"), text(issue, "detail")));
      }
    }
    return List.copyOf(result);
  }

  private static ObjectNode requestInput(ObjectNode outcome) {
    try {
      String encoded = outcome.path("request").path("inputBase64").asText();
      JsonNode parsed = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(Base64.getDecoder().decode(encoded)));
      if (!(parsed instanceof ObjectNode input)) throw new IllegalArgumentException("history request is not an object");
      return input;
    } catch (RuntimeException invalid) {
      throw new IllegalArgumentException("history request input is invalid", invalid);
    }
  }

  /**
   * Reopens the one occupied preceding round before another PATCH can be prepared. Ledger slots
   * are capacity only; they do not imply that the preceding answer was mechanically bad.
   */
  private PriorRound reopenPriorRound(
      OntologyRecordCorrectionPolicy.Target target, RecordLedger ledger) {
    int round = ledger.usedAttempts();
    ObjectNode origin;
    try {
      origin =
          store
              .ontologyRefinementRecordAttemptOrigin(target.stableIdentity(), round, 3)
              .orElse(null);
    } catch (RuntimeException invalid) {
      return PriorRound.unresolved(
          null,
          new Issue(
              target.stableIdentity(),
              target.recordPath() == null ? "" : target.recordPath(),
              "RECORD_ATTEMPT_ORIGIN_INVALID",
              "occupied correction slot has an invalid immutable origin receipt"));
    }
    if (origin == null) {
      return PriorRound.unresolved(
          null,
          new Issue(
              target.stableIdentity(),
              target.recordPath() == null ? "" : target.recordPath(),
              "RECORD_ATTEMPT_ORIGIN_UNBOUND",
              "occupied correction slot has no immutable run/task/fingerprint origin"));
    }
    String taskKey;
    try {
      taskKey = text(origin, "taskKey");
      String inputFingerprint = text(origin, "inputFingerprint");
      AnalysisRunId runId = AnalysisRunId.parse(text(origin, "runId"));
      ObjectNode started =
          store
              .readOntologyStarted(runId, taskKey)
              .orElseThrow(() -> new IllegalStateException("origin start is missing"));
      if (!taskKey.equals(text(started, "taskKey"))
          || !inputFingerprint.equals(text(started, "inputFingerprint"))) {
        throw new IllegalStateException("origin start drift");
      }
      ObjectNode outcome = store.readOntologyOutcome(runId, taskKey).orElse(null);
      if (outcome == null) {
        return PriorRound.unresolved(
            taskKey,
            new Issue(
                target.stableIdentity(),
                target.recordPath() == null ? "" : target.recordPath(),
                "RECORD_ATTEMPT_OUTCOME_UNRESOLVED",
                "started correction slot has no terminal outcome"));
      }
      OntologyRefinementInput.ReadingResult.reopen(outcome);
      ObjectNode metadata =
          outcome.path("metadata") instanceof ObjectNode value ? value : null;
      if (!taskKey.equals(text(outcome, "taskKey"))
          || metadata == null
          || !inputFingerprint.equals(text(metadata, "inputFingerprint"))
          || !metadata.path("requestStarted").asBoolean(false)
          || !matchesHistoricalTarget(outcome, target, round, taskKey)) {
        throw new IllegalStateException("origin outcome drift");
      }
      if (!metadata.path("requestEnded").asBoolean(false)) {
        return PriorRound.unresolved(
            taskKey,
            new Issue(
                target.stableIdentity(),
                target.recordPath() == null ? "" : target.recordPath(),
                "RECORD_ATTEMPT_OUTCOME_UNRESOLVED",
                "started correction slot has no terminal outcome"));
      }
      ObjectNode response = outcome.path("response") instanceof ObjectNode value ? value : null;
      if (response == null) {
        if (!retryablePayloadFailure(outcome)) {
          return PriorRound.unresolved(
              taskKey,
              new Issue(
                  target.stableIdentity(),
                  target.recordPath() == null ? "" : target.recordPath(),
                  "RECORD_ATTEMPT_TERMINAL_UNUSABLE",
                  "terminal correction outcome cannot be mechanically audited"));
        }
        return PriorRound.bad(
            taskKey,
            List.of(
                new Issue(
                    target.stableIdentity(),
                    "/response",
                    "MODEL_RESPONSE_PAYLOAD_INVALID",
                    "terminal response was unavailable after a retryable response-validation failure")),
            null,
            rawOutputExcerpt(runId, taskKey));
      }
      ObjectNode locks = JsonNodeFactory.instance.objectNode();
      ArrayNode paths = locks.putArray("lockedPaths");
      target.lockedFields().forEach(paths::add);
      ObjectNode audit =
          audit(
              originalRecord(target, target.recipes().get(0).taskTemplate()),
              requestInput(outcome),
              response,
              requestInput(outcome),
              locks);
      List<Issue> found = new ArrayList<>(issues(target, audit));
      if (!metadata.path("structureValid").asBoolean(false)) {
        found.add(
            new Issue(
                target.stableIdentity(),
                "/response",
                "MODEL_RESPONSE_STRUCTURE_INVALID",
                "response did not satisfy the frozen PATCH schema"));
      }
      return found.isEmpty()
          ? PriorRound.awaiting(taskKey)
          : PriorRound.bad(taskKey, found, response, null);
    } catch (RuntimeException invalid) {
      return PriorRound.unresolved(
          origin.path("taskKey").asText(null),
          new Issue(
              target.stableIdentity(),
              target.recordPath() == null ? "" : target.recordPath(),
              "RECORD_ATTEMPT_ORIGIN_INVALID",
              "occupied correction slot cannot be reopened against its immutable origin"));
    }
  }

  private static List<Issue> auditHistoricalResult(
      OntologyRecordCorrectionPolicy.Target target,
      ObjectNode outcome,
      int round,
      String taskKey) {
    try {
      if (!matchesHistoricalTarget(outcome, target)) return List.of();
      ObjectNode response = outcome.path("response") instanceof ObjectNode value ? value : null;
      if (response == null) {
        if (!outcome.path("metadata").path("requestEnded").asBoolean(false)) return List.of();
        return addressHistoricalIssues(
            List.of(
                new Issue(
                    target.stableIdentity(),
                    "/response",
                    "MODEL_RESPONSE_PAYLOAD_INVALID",
                    "historical terminal response was unavailable")),
            taskKey,
            round);
      }
      ObjectNode locks = JsonNodeFactory.instance.objectNode();
      ArrayNode paths = locks.putArray("lockedPaths");
      target.lockedFields().forEach(paths::add);
      ObjectNode audit =
          audit(
              originalRecord(target, target.recipes().get(0).taskTemplate()),
              requestInput(outcome),
              response,
              requestInput(outcome),
              locks);
      List<Issue> found = new ArrayList<>(issues(target, audit));
      if (!outcome.path("metadata").path("structureValid").asBoolean(false)) {
        found.add(
            new Issue(
                target.stableIdentity(),
                "/response",
                "MODEL_RESPONSE_STRUCTURE_INVALID",
                "historical response did not satisfy the frozen PATCH schema"));
      }
      return addressHistoricalIssues(found, taskKey, round);
    } catch (RuntimeException invalid) {
      return addressHistoricalIssues(
          List.of(
              new Issue(
                  target.stableIdentity(),
                  target.recordPath() == null ? "" : target.recordPath(),
                  "HISTORICAL_AUDIT_INVALID",
                  "historical response cannot be mechanically audited")),
          taskKey,
          round);
    }
  }

  private static List<Issue> addressHistoricalIssues(
      List<Issue> source, String taskKey, int round) {
    String task = taskKey == null || taskKey.isBlank() ? "UNKNOWN_OCCUPIED_ORIGIN" : taskKey;
    String address = "historical task=" + task + ", round=" + round + "; ";
    List<Issue> addressed = new ArrayList<>();
    for (Issue issue : source) {
      addressed.add(
          new Issue(
              issue.stableIdentity(), issue.recordPath(), issue.code(), address + issue.detail()));
    }
    return List.copyOf(addressed);
  }

  private static void addUnique(List<Issue> destination, List<Issue> additions) {
    for (Issue issue : additions) {
      if (!destination.contains(issue)) destination.add(issue);
    }
  }

  /**
   * Restricts first-round mechanical discovery to one actual original BUILD result.  It does not
   * walk a whole response or treat a policy target as proof that an unrelated sibling was bad.
   */
  private static OriginalTargetAudit auditOriginalResult(
      OntologyRecordCorrectionPolicy.Target target,
      OntologyRefinementInput.ReadingResult originalReading) {
    ObjectNode outcome = originalReading.toJson();
    if (!target.originalTaskKey().equals(text(outcome, "taskKey"))
        || !"BUILD".equals(text(outcome, "kind"))
        || !(outcome.path("response") instanceof ObjectNode response)) {
      return null;
    }
    ObjectNode input;
    try {
      input = requestInput(outcome);
    } catch (RuntimeException malformed) {
      return null;
    }
    ObjectNode request = outcome.get("request") instanceof ObjectNode value ? value : null;
    ObjectNode frozenTask =
        outcome.path("metadata").path("frozenTask") instanceof ObjectNode value ? value : null;
    if (frozenTask == null
        || request == null
        || !target.originalTaskKey().equals(text(input, "taskKey"))
        || !target.originalTaskKey().equals(text(request, "taskId"))
        || !"BUILD".equals(text(frozenTask, "kind"))
        || !target.originalTaskKey().equals(text(frozenTask, "taskKey"))) {
      return null;
    }
    ObjectNode original = originalRecord(target, target.recipes().get(0).taskTemplate());
    String targetKey = target.recordKey() == null ? target.recordPath() : target.recordKey();
    boolean candidateMatches = false;
    JsonNode candidates = input.get("candidates");
    if (candidates instanceof ArrayNode values) {
      for (JsonNode node : values) {
        if (node instanceof ObjectNode candidate
            && target.originalTaskKey().equals(candidateOriginalTaskAnchor(candidate))
            && target.category().equals(text(candidate, "category"))
            && targetKey.equals(text(candidate, "key"))
            && candidate.get("record") instanceof ObjectNode record
            && original.equals(record)
            && target.originalPreimageSha256().equals(
                sha256(CANONICAL.encodeCanonical(record).copyToByteArray()))) {
          candidateMatches = true;
          break;
        }
      }
    }
    if (!candidateMatches) return null;

    ObjectNode selected = null;
    JsonNode records = response.get(target.category());
    if (records instanceof ArrayNode values) {
      for (JsonNode node : values) {
        if (node instanceof ObjectNode record && targetKey.equals(text(record, "key"))) {
          if (selected != null) return null;
          selected = record;
        }
      }
    }
    if (selected == null) return null;

    ObjectNode focused = JsonNodeFactory.instance.objectNode();
    focused.put("taskKey", target.originalTaskKey());
    focused.set("patch", selected.deepCopy());
    ObjectNode locks = JsonNodeFactory.instance.objectNode();
    ArrayNode paths = locks.putArray("lockedPaths");
    target.lockedFields().forEach(paths::add);
    return new OriginalTargetAudit(
        issues(target, audit(original, input, focused, input, locks)), focused);
  }

  private static boolean matchesHistoricalTarget(
      ObjectNode outcome, OntologyRecordCorrectionPolicy.Target target) {
    try {
      ObjectNode task = outcome.path("metadata").path("frozenTask") instanceof ObjectNode value ? value : null;
      if (task == null
          || !"PATCH".equals(text(task, "kind"))
          || !target.category().equals(text(task, "targetKind"))
          || !target.originalPreimageSha256().equals(text(task, "preimageSha256"))) return false;
      String key = target.recordKey() == null ? target.recordPath() : target.recordKey();
      return key.equals(text(task, "targetKey"));
    } catch (RuntimeException invalid) {
      return false;
    }
  }

  private static boolean matchesHistoricalTarget(
      ObjectNode outcome,
      OntologyRecordCorrectionPolicy.Target target,
      int expectedRound,
      String expectedTaskKey) {
    if (!matchesHistoricalTarget(outcome, target)) return false;
    ObjectNode task = outcome.path("metadata").path("frozenTask") instanceof ObjectNode value ? value : null;
    return task != null
        && expectedRound == task.path("round").asInt(-1)
        && expectedTaskKey.equals(text(task, "taskKey"));
  }

  private static String candidateOriginalTaskAnchor(ObjectNode candidate) {
    try {
      String anchor = null;
      JsonNode facetsNode = candidate.get("sourceFacets");
      if (!(facetsNode instanceof ArrayNode facets)) return text(candidate, "taskRef");
      for (JsonNode node : facets) {
        if (!(node instanceof ObjectNode facet)) return "";
        JsonNode readingTask = facet.get("readingTaskKey");
        if (!textual(readingTask)) continue;
        if (anchor != null && !anchor.equals(readingTask.textValue())) return "";
        anchor = readingTask.textValue();
      }
      return anchor == null ? text(candidate, "taskRef") : anchor;
    } catch (RuntimeException invalid) {
      return "";
    }
  }

  private RecordLedger recordLedger(OntologyRecordCorrectionPolicy.Target target) {
    ObjectNode snapshot = store.ontologyRefinementRecordAttemptSnapshot(target.stableIdentity(), 3);
    if (!"ontology-refinement-record-attempt-snapshot-v1".equals(text(snapshot, "schemaVersion"))
        || !target.stableIdentity().equals(text(snapshot, "planIdSha256"))
        || !target.stableIdentity().equals(text(snapshot, "stableIdentity"))
        || snapshot.path("maxAttempts").asInt(-1) != 3
        || !snapshot.path("usedAttempts").canConvertToInt()) {
      throw new IllegalStateException("stable record ledger receipt is invalid");
    }
    int used = snapshot.path("usedAttempts").intValue();
    JsonNode rounds = snapshot.get("occupiedRounds");
    if (used < 0 || used > 3 || !(rounds instanceof ArrayNode values) || values.size() != used) {
      throw new IllegalStateException("stable record ledger receipt is invalid");
    }
    for (int index = 0; index < used; index++) {
      if (!values.get(index).isInt() || values.get(index).intValue() != index + 1) {
        throw new IllegalStateException("stable record ledger has non-contiguous rounds");
      }
    }
    return new RecordLedger(used, used >= 3 ? 0 : used + 1);
  }

  private static void replaceState(
      List<TargetState> states,
      OntologyRecordCorrectionPolicy.Target target,
      String state,
      int nextRound,
      boolean observedProviderStart,
      int occupiedAttemptSlots) {
    for (int index = 0; index < states.size(); index++) {
      TargetState previous = states.get(index);
      if (previous.stableIdentity().equals(target.stableIdentity())) {
        int occupied =
            occupiedAttemptSlots < 0 ? previous.occupiedAttemptSlots() : occupiedAttemptSlots;
        if (occupied < previous.occupiedAttemptSlots()) {
          throw new IllegalStateException("stable correction ledger moved backwards");
        }
        states.set(
            index,
            new TargetState(
                previous.stableIdentity(),
                state,
                previous.countedPhysicalStarts() + (observedProviderStart ? 1 : 0),
                occupied,
                nextRound));
        return;
      }
    }
    throw new IllegalArgumentException("correction target state is absent");
  }

  private static List<String> texts(JsonNode values) {
    if (!(values instanceof ArrayNode array)) throw new IllegalArgumentException("record correction field list is invalid");
    List<String> result = new ArrayList<>();
    for (JsonNode value : array) {
      if (!textual(value)) throw new IllegalArgumentException("record correction field list is invalid");
      result.add(value.textValue());
    }
    return List.copyOf(result);
  }

  private static void auditSupport(
      JsonNode node, String pointer, Map<String, String> selectedBodies, List<Issue> issues) {
    if (node instanceof ObjectNode object) {
      JsonNode supportNode = object.get("support");
      if (supportNode instanceof ArrayNode support) {
        for (int index = 0; index < support.size(); index++) {
          JsonNode entry = support.get(index);
          String entryPath = pointer + "/support/" + index;
          if (!(entry instanceof ObjectNode source)) {
            issues.add(new Issue("", entryPath, "SOURCE_QUOTE_MISSING", "support entry is not an object"));
            continue;
          }
          JsonNode quote = source.get("quote");
          JsonNode sourceKey = source.get("sourceKey");
          String quotePath = entryPath + "/quote";
          if (!quotePath(quote) || !textual(sourceKey)) {
            issues.add(new Issue("", quotePath, "SOURCE_QUOTE_MISSING", "support quote or source key is absent"));
          } else {
            String selected = selectedBodies.get(sourceKey.textValue());
            if (selected == null) {
              issues.add(
                  new Issue(
                      "",
                      quotePath,
                      "SOURCE_QUOTE_OUTSIDE_SENT_BLOCK",
                      "sourceKey=" + sourceKey.textValue() + "; quote=" + quote.textValue()));
            } else if (!selected.contains(quote.textValue())) {
              issues.add(
                  new Issue(
                      "",
                      quotePath,
                      "SOURCE_QUOTE_NOT_CONTIGUOUS",
                      "sourceKey=" + sourceKey.textValue() + "; quote=" + quote.textValue()));
            }
          }
        }
      }
      object.fields().forEachRemaining(entry -> {
        if (!"support".equals(entry.getKey())) {
          auditSupport(entry.getValue(), pointer + "/" + escape(entry.getKey()), selectedBodies, issues);
        }
      });
    } else if (node instanceof ArrayNode array) {
      for (int index = 0; index < array.size(); index++) {
        auditSupport(array.get(index), pointer + "/" + index, selectedBodies, issues);
      }
    }
  }

  private static void auditLockedFields(
      ObjectNode originalRecord,
      ObjectNode actualResponse,
      ObjectNode policy,
      List<Issue> issues) {
    JsonNode locked = policy.get("lockedPaths");
    if (!(locked instanceof ArrayNode paths)) {
      return;
    }
    JsonNode patch = actualResponse.get("patch");
    if (!(patch instanceof ObjectNode patchObject)) {
      return;
    }
    List<String> pathsToCompare = new ArrayList<>();
    for (JsonNode pathNode : paths) {
      if (!textual(pathNode) || !validPointer(pathNode.textValue())) {
        continue;
      }
      pathsToCompare.add(pathNode.textValue());
    }
    for (String path :
        OntologyRecordCorrectionPolicy.lockedMutationPaths(
            originalRecord, patchObject, pathsToCompare)) {
      issues.add(new Issue("", "/patch" + path, "LOCKED_FIELD_MUTATION", "locked field changed"));
    }
  }

  private static Map<String, String> selectedSourceBodies(ObjectNode input) {
    Map<String, String> bodyByRef = new HashMap<>();
    JsonNode bodies = input.get("sourceBodies");
    if (bodies instanceof ArrayNode array) {
      for (JsonNode node : array) {
        if (node instanceof ObjectNode body && textual(body.get("bodyRef")) && textual(body.get("text"))) {
          bodyByRef.put(body.get("bodyRef").textValue(), body.get("text").textValue());
        }
      }
    }
    Map<String, String> result = new LinkedHashMap<>();
    JsonNode sourceUses = input.get("sourceUses");
    if (sourceUses instanceof ArrayNode uses) {
      for (JsonNode use : uses) {
        if (!(use instanceof ObjectNode object) || !(object.get("blocks") instanceof ArrayNode blocks)) {
          continue;
        }
        for (JsonNode block : blocks) {
          if (block instanceof ObjectNode selected
              && textual(selected.get("sourceKey"))
              && textual(selected.get("bodyRef"))) {
            String body = bodyByRef.get(selected.get("bodyRef").textValue());
            if (body != null) result.put(selected.get("sourceKey").textValue(), body);
          }
        }
      }
    }
    return Map.copyOf(result);
  }

  private static ObjectNode matchingCandidate(ObjectNode record, ObjectNode input) {
    JsonNode candidates = input.get("candidates");
    if (!(candidates instanceof ArrayNode array)) return null;
    for (JsonNode node : array) {
      if (node instanceof ObjectNode candidate && record.equals(candidate.get("record"))) return candidate;
    }
    return null;
  }

  private static String sourceBasisKey(ObjectNode input) {
    JsonNode direct = input.get("sourceBasisKey");
    if (textual(direct)) return direct.textValue();
    JsonNode nested = input.path("sourceBasis").path("sourceKey");
    return textual(nested) ? nested.textValue() : "";
  }

  private static boolean textual(JsonNode value) {
    return value != null && value.isTextual() && !value.textValue().isBlank();
  }

  private static boolean quotePath(JsonNode value) {
    return textual(value);
  }

  private static boolean validPointer(String value) {
    return value.isEmpty() || (value.startsWith("/") && !value.contains("//"));
  }

  private static String text(ObjectNode object, String field) {
    JsonNode value = object.get(field);
    return textual(value) ? value.textValue() : "";
  }

  private static String escape(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static String sha256(byte[] value) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("record identity hash unavailable", unavailable);
    }
  }

  /** Immutable private session state; no source reader or mutable policy path escapes this value. */
  public static final class Batch {
    private final List<PreparedAttempt> preparedAttempts;
    private final Map<String, OntologyRefinementExecutionContext.ExactReuse> exactReuses;
    private final List<OntologyRefinementInput.ReadingResult> replayedHistoricalResults;
    private final List<Issue> issues;
    private final List<TargetState> targetStates;
    private final OntologyRecordCorrectionPolicy policy;
    private final VerifiedSourceTextSet frozenSourceTexts;

    private Batch(
        List<PreparedAttempt> preparedAttempts,
        Map<String, OntologyRefinementExecutionContext.ExactReuse> exactReuses,
        List<OntologyRefinementInput.ReadingResult> replayedHistoricalResults,
        List<Issue> issues,
        List<TargetState> targetStates,
        OntologyRecordCorrectionPolicy policy,
        VerifiedSourceTextSet frozenSourceTexts) {
      this.preparedAttempts = List.copyOf(preparedAttempts);
      this.exactReuses = Map.copyOf(exactReuses);
      this.replayedHistoricalResults = List.copyOf(replayedHistoricalResults);
      this.issues = List.copyOf(issues);
      this.targetStates = List.copyOf(targetStates);
      this.policy = Objects.requireNonNull(policy, "record correction policy");
      this.frozenSourceTexts = Objects.requireNonNull(frozenSourceTexts, "record correction sources");
    }

    public List<OntologyRefinementInput.PreparedRead> preparedReads() {
      return preparedAttempts.stream().map(PreparedAttempt::preparedRead).toList();
    }

    public Map<String, OntologyRefinementExecutionContext.ExactReuse> exactReuses() {
      return exactReuses;
    }

    public Map<String, OntologyBusinessRefiner.RecordCorrectionAttempt> recordCorrectionAttempts() {
      Map<String, OntologyBusinessRefiner.RecordCorrectionAttempt> result = new LinkedHashMap<>();
      for (PreparedAttempt attempt : preparedAttempts) {
        String taskKey = attempt.preparedRead().request().taskId();
        if (result.putIfAbsent(
                taskKey,
                new OntologyBusinessRefiner.RecordCorrectionAttempt(
                    attempt.target().stableIdentity(), attempt.recipe().round()))
            != null) {
          throw new IllegalStateException("duplicate correction PATCH task key");
        }
      }
      return Map.copyOf(result);
    }

    public List<OntologyRefinementInput.ReadingResult> replayedHistoricalResults() {
      return replayedHistoricalResults;
    }

    public List<Issue> issues() {
      return issues;
    }

    public List<TargetState> targetStates() {
      return targetStates;
    }

    private List<PreparedAttempt> preparedAttempts() {
      return preparedAttempts;
    }
  }

  private record PreparedAttempt(
      OntologyRecordCorrectionPolicy.Target target,
      OntologyRecordCorrectionPolicy.RoundRecipe recipe,
      ObjectNode originalRecord,
      OntologyRefinementInput.PreparedRead preparedRead) {
    private PreparedAttempt {
      target = Objects.requireNonNull(target, "correction target");
      recipe = Objects.requireNonNull(recipe, "correction recipe");
      originalRecord = Objects.requireNonNull(originalRecord, "correction original record").deepCopy();
      preparedRead = Objects.requireNonNull(preparedRead, "correction prepared read");
    }

    @Override
    public ObjectNode originalRecord() {
      return originalRecord.deepCopy();
    }
  }

  public record Issue(String stableIdentity, String recordPath, String code, String detail) {}

  private record RecordLedger(int usedAttempts, int nextRound) {}

  private record BeginDecision(
      String state,
      int nextRound,
      List<Issue> dispatchIssues,
      ObjectNode priorResponse,
      String priorRawOutput) {
    private BeginDecision {
      dispatchIssues = List.copyOf(dispatchIssues);
      priorResponse = priorResponse == null ? null : priorResponse.deepCopy();
    }

    @Override
    public ObjectNode priorResponse() {
      return priorResponse == null ? null : priorResponse.deepCopy();
    }
  }

  private record PriorRound(
      String state, String taskKey, List<Issue> issues, ObjectNode response, String rawOutput) {
    private PriorRound {
      issues = List.copyOf(issues);
      response = response == null ? null : response.deepCopy();
    }

    static PriorRound awaiting(String taskKey) {
      return new PriorRound("AWAITING_REVIEW", taskKey, List.of(), null, null);
    }

    static PriorRound unresolved(String taskKey, Issue issue) {
      return new PriorRound("UNRESOLVED_TERMINAL", taskKey, List.of(issue), null, null);
    }

    static PriorRound bad(
        String taskKey, List<Issue> issues, ObjectNode response, String rawOutput) {
      return new PriorRound("BAD_TERMINAL", taskKey, issues, response, rawOutput);
    }

    @Override
    public ObjectNode response() {
      return response == null ? null : response.deepCopy();
    }
  }

  private record OriginalTargetAudit(List<Issue> issues, ObjectNode focusedResponse) {
    private OriginalTargetAudit {
      issues = List.copyOf(issues);
      focusedResponse = focusedResponse.deepCopy();
    }

    @Override
    public ObjectNode focusedResponse() {
      return focusedResponse.deepCopy();
    }
  }

  /** Actual observed Provider starts and stable occupied reservations remain deliberately distinct. */
  public record TargetState(
      String stableIdentity,
      String state,
      int countedPhysicalStarts,
      int occupiedAttemptSlots,
      int nextRound) {
    public TargetState(String stableIdentity, String state, int countedPhysicalStarts, int nextRound) {
      this(stableIdentity, state, countedPhysicalStarts, countedPhysicalStarts, nextRound);
    }
  }
}
