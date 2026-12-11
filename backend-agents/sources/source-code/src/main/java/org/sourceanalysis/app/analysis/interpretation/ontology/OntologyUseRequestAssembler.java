package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** P05's bounded projection from frozen P02/P03/P04 values to one use-first input. */
public final class OntologyUseRequestAssembler {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

  private OntologyUseRequestAssembler() {}

  static PreparedUse assemble(
      UseTaskManifest manifest,
      String taskRef,
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      OntologyUsePrerequisites prerequisites) {
    return assembleInternal(manifest, taskRef, corpus, materials, prerequisites, false);
  }

  static PreparedUse assembleScopedReference(
      UseTaskManifest manifest, String taskRef, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUsePrerequisites prerequisites) {
    return assembleInternal(manifest, taskRef, corpus, materials, prerequisites, true);
  }

  /** New ordinary input retains the actual source scope and declarations without semantic eligibility. */
  static PreparedUse assembleReadingDriven(
      UseTaskManifest manifest, String taskRef, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUsePrerequisites prerequisites) {
    return assembleInternal(manifest, taskRef, corpus, materials, prerequisites, false, true);
  }

  private static PreparedUse assembleInternal(
      UseTaskManifest manifest, String taskRef, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUsePrerequisites prerequisites, boolean referenceV2) {
    return assembleInternal(manifest, taskRef, corpus, materials, prerequisites, referenceV2, false);
  }

  private static PreparedUse assembleInternal(
      UseTaskManifest manifest, String taskRef, OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials, OntologyUsePrerequisites prerequisites, boolean referenceV2,
      boolean readingDriven) {
    Objects.requireNonNull(manifest, "manifest");
    Objects.requireNonNull(corpus, "corpus");
    Objects.requireNonNull(materials, "materials");
    Objects.requireNonNull(prerequisites, "prerequisites");
    requireBasis(manifest, corpus, materials);
    materials.requireExactOriginalEntries(corpus);

    UseTaskManifest.Task task = manifest.task(taskRef);
    ObjectNode recipe = task.recipe();
    ObjectNode sourceSet = requiredObject(recipe, "sourceSet", "task recipe");
    rejectRequiredSourceGaps(manifest, task, recipe, materials);
    requireActualSourceSet(sourceSet, materials);

    List<OntologyUsePrerequisites.Snapshot> snapshots =
        requireExactPrerequisites(manifest, task, prerequisites);
    SnapshotIndex snapshotIndex = new SnapshotIndex(manifest, task, snapshots);

    ObjectNode input = JSON.objectNode();
    ObjectNode taskJson = input.putObject("task");
    taskJson.put("taskRef", task.taskRef());
    taskJson.put("kind", task.kind().name());
    if (task.kind() != OntologyUseKind.LOCAL
        && (!readingDriven || task.kind() != OntologyUseKind.COMPUTATION)) {
      taskJson.put("kindVariant", requiredText(recipe, "kindVariant", "task recipe"));
    }
    if (!readingDriven && task.kind() == OntologyUseKind.REFERENCE) {
      taskJson.put("correctionPolicy", "REPORT_ONLY");
    } else if (!readingDriven && task.kind() == OntologyUseKind.BUSINESS_BINDING) {
      taskJson.put("correctionPolicy", "DEFERRED_TO_DIAGNOSTICS");
    }
    ArrayNode entryIds = taskJson.putArray("entryIds");
    task.entryIds().forEach(entryIds::add);
    ArrayNode taskUseRefs = taskJson.putArray("useRefs");
    task.useRefs().forEach(taskUseRefs::add);

    input.set("bodyStore", requiredArray(sourceSet, "bodies", "sourceSet").deepCopy());
    input.set("sourceUnits", requiredArray(sourceSet, "sourceUnits", "sourceSet").deepCopy());
    input.set("uses", selectedUses(task, recipe, sourceSet, materials));
    input.set("necessaryLinks", requiredArray(sourceSet, "necessaryLinks", "sourceSet").deepCopy());
    input.set("technicalGaps", requiredArray(recipe, "gaps", "task recipe").deepCopy());
    ArrayNode selections = selectedSelections(sourceSet, recipe, materials);
    if (task.kind() == OntologyUseKind.LOCAL || !selections.isEmpty()) {
      input.set("selectionInventory", selections);
    }

    Set<String> sourceUnitRefs = textValues(sourceSet.path("sourceUnits"), "unitRef");
    Set<String> bodyRefs = textValues(sourceSet.path("bodies"), "bodyRef");
    Set<String> useRefs = textValues(input.path("uses"), "useRef");
    Set<String> selectionRefs = textValues(selections, "selectionKey");
    ObjectNode privateMap =
        materials.taskSourceProof(task.entryIds(), sourceUnitRefs, useRefs, selectionRefs, bodyRefs);

    if (readingDriven) {
      assembleReadingDrivenDeclarations(input, privateMap, task, prerequisites);
    } else switch (task.kind()) {
      case LOCAL -> {
        // LOCAL always carries even an empty fixed selection directory for its dynamic schema.
      }
      case REFERENCE -> {
        if (referenceV2) assembleScopedEndpointReference(input, task, recipe, materials, privateMap, snapshotIndex);
        else assembleReference(input, task, recipe, materials, privateMap, snapshotIndex);
      }
      case COMPUTATION -> assembleComputation(input, sourceSet);
      case BUSINESS_BINDING -> {
        if (referenceV2) assembleScopedRelationBinding(input, task, recipe, snapshotIndex, materials, prerequisites, privateMap);
        else assembleBinding(input, task, recipe, snapshotIndex, materials);
      }
    }

    if (!snapshotIndex.bindingKeys.isEmpty()) {
      ObjectNode reversible = privateMap.putObject("useFirstBindingKeyMap");
      snapshotIndex.bindingKeys.forEach(reversible::put);
    }
    if (!readingDriven && (task.kind() == OntologyUseKind.REFERENCE || task.kind() == OntologyUseKind.BUSINESS_BINDING)) {
      if (referenceV2 && task.kind() == OntologyUseKind.REFERENCE) attachScopedEndpointCatalog(privateMap, input);
      else if (!referenceV2) attachUseFirstCatalog(privateMap, input, task, snapshotIndex, materials);
      ArrayNode pendingReadingCandidates = snapshotIndex.pendingReadingCandidatesJson();
      if (!pendingReadingCandidates.isEmpty()) {
        input.set("pendingReadingCandidates", pendingReadingCandidates);
      }
    }
    ObjectNode preparationReceipt =
        materials.taskReceipt(task.entryIds(), sourceUnitRefs, useRefs, selectionRefs, bodyRefs);
    privateMap.set("preparationReceipt", preparationReceipt);
    return new PreparedUse(
        task, input, privateMap, preparationReceipt);
  }

  private static void assembleReadingDrivenDeclarations(
      ObjectNode input, ObjectNode sourceMap, UseTaskManifest.Task task,
      OntologyUsePrerequisites prerequisites) {
    sourceMap.putObject("readingDrivenRecords").put("schemaVersion", "ontology-reading-driven-records")
        .put("taskRef", task.taskRef());
    if (task.kind() == OntologyUseKind.LOCAL) return;
    // This is the frozen question context, not a program interpretation of the answers.
    input.set("readingContext", task.recipeMetadata());
    if (task.kind() == OntologyUseKind.COMPUTATION) return;
    input.set("taskPrerequisites", prerequisites.toJson());
    ArrayNode records = input.putArray("validReferenceCatalog");
    LinkedHashMap<OntologyRecordRef, String> entities = new LinkedHashMap<>();
    ObjectNode available = task.kind() == OntologyUseKind.BUSINESS_BINDING
        ? input.putObject("availableBindings") : null;
    String referenceTask = available == null ? null
        : requiredText(task.recipeMetadata(), "referenceTaskRef", "BUSINESS_BINDING recipe");
    if (available != null && prerequisites.snapshots().stream().noneMatch(snapshot ->
        referenceTask.equals(snapshot.taskRef()) && snapshot.kind() == OntologyUseKind.REFERENCE))
      throw new IllegalArgumentException("ordinary binding reference task is not an actual prerequisite");
    for (OntologyUsePrerequisites.Snapshot snapshot : prerequisites.snapshots()) {
      for (OntologyRecordRef ref : OntologyUsePrerequisites.completeRecordDirectory(snapshot.response())) {
        records.add(ref.toJson());
        if ("entities".equals(ref.category())) entities.putIfAbsent(ref, "entity-" + (entities.size() + 1));
        // Candidate relevance remains a reading question in readingContext. Null or newly
        // declared endpoints cannot remove an actual relation or manufacture an endpoint.
        if (available != null && referenceTask.equals(snapshot.taskRef())
            && snapshot.kind() == OntologyUseKind.REFERENCE && "relations".equals(ref.category())) {
          available.putObject("binding-" + (available.size() + 1)).set("relationRef", ref.toJson());
        }
      }
    }
    ObjectNode entityCatalog = catalogJson(entities);
    input.set("entityCatalog", entityCatalog);
    sourceMap.set("useFirstEntityCatalog", entityCatalog.deepCopy());
    sourceMap.set("validReferenceCatalog", records.deepCopy());
    if (available != null) sourceMap.set("availableBindings", available.deepCopy());
  }

  /** Rebuilds ordinary address authority; a reader may omit model input after authenticating its run. */
  public static void verifyReadingDrivenAuthority(
      UseTaskManifest manifest, String taskRef, ObjectNode sourceMap,
      OntologyUsePrerequisites prerequisites, ObjectNode actualInput) {
    Objects.requireNonNull(sourceMap, "sourceMap");
    UseTaskManifest.Task task = manifest.task(taskRef);
    requireExactPrerequisites(manifest, task, prerequisites);
    ObjectNode expectedInput = JSON.objectNode();
    ObjectNode expectedMap = JSON.objectNode();
    assembleReadingDrivenDeclarations(expectedInput, expectedMap, task, prerequisites);
    if (actualInput != null) for (var entry : iterable(expectedInput))
        if (!entry.getValue().equals(actualInput.get(entry.getKey())))
          throw new IllegalArgumentException("ORDINARY_READING_AUTHORITY_MISMATCH: " + entry.getKey());
    for (String field : List.of("readingDrivenRecords", "useFirstEntityCatalog", "validReferenceCatalog", "availableBindings"))
      if (!Objects.equals(expectedMap.get(field), sourceMap.get(field)))
        throw new IllegalArgumentException("ORDINARY_READING_AUTHORITY_MISMATCH: " + field);
    for (String field : List.of("referencePriorCorroboration", "useFirstBindingCorroborations", "useFirstFixedOwners"))
      if (sourceMap.has(field)) throw new IllegalArgumentException("ordinary reading cannot carry historical semantic authority");
  }

  /** Checks the prepared packet against a protocol obtained from its authenticated outer run. */
  public static void verifyReferenceProtocol(ObjectNode input, ObjectNode sourceMap, String expectedProtocol) {
    String expectedPolicy;
    String expectedInput;
    if ("ontology-use-reference-v3-corroboration-v1".equals(expectedProtocol)) {
      expectedPolicy = "ontology-reference-prior-corroboration-v1";
      expectedInput = "ontology-use-input-v3";
    } else if ("ontology-use-reference-v3-corroboration-v2".equals(expectedProtocol)
        || ReferenceReadingCapability.SOURCE_SELECTION_READING.referenceProtocol().equals(expectedProtocol)) {
      expectedPolicy = "ontology-reference-prior-corroboration-v2";
      expectedInput = "ontology-use-input-v4";
    } else throw invalidReferenceUnit();
    if (!expectedInput.equals(input.path("schemaVersion").asText())
        || !expectedPolicy.equals(sourceMap.path("referencePriorCorroboration").path("schemaVersion").asText()))
      throw invalidReferenceUnit();
  }

  /** Compares every visible evidence row with its issued private projection. */
  public static void verifyReferenceEvidenceMenu(ObjectNode input, ObjectNode sourceMap) {
    JsonNode issued = sourceMap.path("issuedEvidenceUnits");
    if (!issued.isObject()) throw invalidReferenceUnit();
    ArrayNode rows = referenceEvidenceMenu(input);
    Set<String> seen = new HashSet<>();
    var canonical = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    for (JsonNode row : rows) {
      String key = row.path("unitKey").asText();
      JsonNode unit = issued.path(key);
      if (key.isBlank() || !seen.add(key) || !unit.isObject()
          || !key.equals(unit.path("unitKey").asText())
          || !canonical.encodeCanonical(row).equals(canonical.encodeCanonical(referenceEvidenceMenuRow(unit))))
        throw invalidReferenceUnit();
    }
    if (seen.size() != issued.size()) throw invalidReferenceUnit();
  }

  /** Reissues authority under an independently authenticated protocol. */
  public static void verifyReferenceAuthority(
      UseTaskManifest manifest, String taskRef, ObjectNode sourceMap,
      OntologyUsePrerequisites prerequisites, String expectedProtocol, ObjectNode actualInput) {
    verifyReferenceProtocol(actualInput, sourceMap, expectedProtocol);
    verifyReferenceEvidenceMenu(actualInput, sourceMap);
    verifyReferenceAuthority(manifest, taskRef, sourceMap, prerequisites);
  }

  /** Reissues R3 endpoint and qualification authority from the actual LOCAL prerequisites. */
  public static void verifyReferenceAuthority(
      UseTaskManifest manifest, String taskRef, ObjectNode sourceMap,
      OntologyUsePrerequisites prerequisites) {
    Objects.requireNonNull(manifest, "manifest");
    Objects.requireNonNull(sourceMap, "sourceMap");
    Objects.requireNonNull(prerequisites, "prerequisites");
    UseTaskManifest.Task task = manifest.task(taskRef);
    if (task.kind() != OntologyUseKind.REFERENCE) throw new IllegalArgumentException("REFERENCE_AUTHORITY_INVALID: kind");
    SnapshotIndex snapshots = new SnapshotIndex(manifest, task, requireExactPrerequisites(manifest, task, prerequisites));
    ObjectNode recipe = task.recipeMetadata();
    ObjectNode input = JSON.objectNode();
    LinkedHashMap<OntologyRecordRef, String> catalog = new LinkedHashMap<>();
    String variant = requiredText(recipe, "kindVariant", "REFERENCE recipe");
    if ("SOURCE_SELECTION".equals(variant)) {
      String selectionKey = requiredText(recipe, "selectionKey", "SOURCE_SELECTION recipe");
      String ownerUse = soleText(recipe.path("currentOwnerUseRefs"), "UNRESOLVED_SOURCE_OWNER");
      Map<String, UseTaskManifest.Task> locals = snapshots.localByUse();
      UseTaskManifest.Task owner = requiredLocal(locals, ownerUse, "SOURCE_OWNER_NOT_AVAILABLE");
      OntologyRecordRef observation = snapshots.sourceObservation(owner.taskRef(), selectionKey);
      ObjectNode comparisons = input.putObject("fixedComparisons");
      int number = 1;
      for (JsonNode raw : sortedByText(recipe.path("candidates"), "candidateKey")) {
        ObjectNode candidate = asObject(raw, "SOURCE_SELECTION candidate");
        String candidateUse = requiredText(candidate, "candidateUseRef", "SOURCE_SELECTION candidate");
        UseTaskManifest.Task candidateTask = requiredLocal(locals, candidateUse, "CANDIDATE_LOCAL_NOT_AVAILABLE");
        ObjectNode scene = comparisons.putObject("comparison-" + number++);
        scene.put("candidateKey", requiredText(candidate, "candidateKey", "SOURCE_SELECTION candidate"));
        scene.put("selectionKey", selectionKey);
        scene.put("candidateUse", candidateUse); scene.put("candidateTask", candidateTask.taskRef());
        scene.put("currentUse", ownerUse); scene.put("currentTask", owner.taskRef());
        scene.set("selectedSource", observation.toJson());
        scene.set("candidateDefinitions", definitionKeys(snapshots, candidateTask.taskRef(), catalog));
        scene.set("currentDefinitions", definitionKeys(snapshots, owner.taskRef(), catalog));
      }
      if (number == 1) throw new IllegalArgumentException("NO_LITERAL_CANDIDATE");
    } else if ("GENERAL_LINK".equals(variant)) {
      ObjectNode pairs = input.putObject("fixedLinkPairs");
      ResidualGeneralLinkMembership residual = residualGeneralLinkMembership(manifest, task, recipe);
      if (residual != null) {
        for (ResidualEndpoint left : residual.left()) for (ResidualEndpoint right : residual.right()) {
          String key = OntologyUseTaskPlanner.generalLinkPairKey(residual.parentPairTaskRef(), left.useRef(), right.useRef());
          addScopedEndpointComparison(pairs, key, left.useRef(), right.useRef(), left.local(), right.local(),
              residual.technicalCandidate(), snapshots, catalog);
        }
      } else {
        GeneralLinkPair pair = recipe.has("leftUseRef") || recipe.has("rightUseRef") || recipe.has("pairingClue")
            ? fixedGeneralLinkMembership(task, recipe, snapshots)
            : exactGeneralLinkPair(task, recipe, snapshots.localsByEntry(), "GENERAL_LINK_PAIR_AMBIGUOUS");
        addScopedEndpointComparison(pairs, pair.pairKey(), pair.leftUse(), pair.rightUse(), pair.leftTask(), pair.rightTask(),
            recipe.get("technicalCandidate"), snapshots, catalog);
      }
    } else throw new IllegalArgumentException("UNSUPPORTED_REFERENCE_VARIANT: " + variant);
    input.set("entityCatalog", catalogJson(catalog));
    ObjectNode expected = JSON.objectNode();
    attachScopedEndpointCatalog(expected, input);
    if (sourceMap.has("referencePriorCorroboration")) {
      String version = sourceMap.path("referencePriorCorroboration").path("schemaVersion").asText();
      if (!Set.of("ontology-reference-prior-corroboration-v1", "ontology-reference-prior-corroboration-v2").contains(version)) throw invalidReferenceUnit();
      issuePriorCorroboration(expected, prerequisites, taskRef, version);
    }
    org.sourceanalysis.app.artifact.CanonicalJsonCodec canonical = new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    List<String> authorityFields = new ArrayList<>(List.of("useFirstEntityCatalog", "useFirstEndpointCatalog"));
    if (sourceMap.has("referencePriorCorroboration")) authorityFields.add("referencePriorCorroboration");
    for (String field : authorityFields) {
      if (!sourceMap.has(field) || !canonical.encodeCanonical(expected.get(field)).equals(canonical.encodeCanonical(sourceMap.get(field))))
        throw new IllegalArgumentException("REFERENCE_AUTHORITY_MISMATCH: " + field);
    }
  }

  /** Private qualification only; registration does not review source bytes or business meaning. */
  static void issuePriorCorroboration(ObjectNode sourceMap, OntologyUsePrerequisites prerequisites,
      String taskRef) {
    issuePriorCorroboration(sourceMap, prerequisites, taskRef, "ontology-reference-prior-corroboration-v1");
  }

  static void issuePriorCorroboration(ObjectNode sourceMap, OntologyUsePrerequisites prerequisites,
      String taskRef, String version) {
    if (!Set.of("ontology-reference-prior-corroboration-v1", "ontology-reference-prior-corroboration-v2").contains(version)) throw invalidReferenceUnit();
    ObjectNode policy = sourceMap.putObject("referencePriorCorroboration");
    policy.put("schemaVersion", version);
    policy.put("taskRef", taskRef);
    ArrayNode eligible = policy.putArray("eligibleRecords");
    ArrayNode snapshotIdentities = policy.putArray("snapshotIdentities");
    for (OntologyUsePrerequisites.Snapshot snapshot : prerequisites.snapshots()) {
      if (snapshot.kind() != OntologyUseKind.LOCAL) continue;
      addCorroborationSnapshotIdentity(snapshotIdentities, snapshot);
      for (OntologyRecordRef ref : completeLocalRecords(snapshot)) {
        if (!corroborationEligible(snapshot, ref, version)) continue;
        ObjectNode row = eligible.addObject();
        row.set("ref", ref.toJson());
        row.put("responseFingerprint", OntologyUseJobOutcome.sha(snapshot.response().canonicalJson().copyToByteArray()));
        row.put("diagnosticsSha256", OntologyUseJobOutcome.sha(
            new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(snapshot.diagnostics()).copyToByteArray()));
        row.set("blockingDiagnostics", exactCorroborationDiagnostics(snapshot, ref));
      }
    }
  }

  private static ArrayNode exactCorroborationDiagnostics(OntologyUsePrerequisites.Snapshot snapshot,
      OntologyRecordRef ref) {
    ArrayNode result = JSON.arrayNode();
    List<OntologyRecordRef> records = completeLocalRecords(snapshot);
    for (JsonNode issue : snapshot.diagnostics().path("diagnostics")) {
      if (!"ERROR".equals(issue.path("severity").asText())) continue;
      String pointer = issue.path("targetRef").asText();
      List<String> tokens = OntologyRecordRef.pointerTokens(pointer);
      OntologyRecordRef deepest = null;
      for (OntologyRecordRef other : records) {
        List<String> candidate = OntologyRecordRef.pointerTokens(other.path());
        if (tokenPrefix(candidate, tokens) && (deepest == null
            || candidate.size() > OntologyRecordRef.pointerTokens(deepest.path()).size())) deepest = other;
      }
      if (ref.equals(deepest)) {
        ObjectNode row = result.addObject(); row.put("code", issue.path("code").asText()); row.put("targetRef", pointer);
      }
    }
    return result;
  }

  private static void addCorroborationSnapshotIdentity(ArrayNode identities, OntologyUsePrerequisites.Snapshot snapshot) {
    ObjectNode row = identities.addObject(); row.put("taskRef", snapshot.taskRef());
    row.put("responseFingerprint", OntologyUseJobOutcome.sha(snapshot.response().canonicalJson().copyToByteArray()));
    row.put("diagnosticsSha256", OntologyUseJobOutcome.sha(
        new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(snapshot.diagnostics()).copyToByteArray()));
    ArrayNode valid = JSON.arrayNode(); snapshot.validReferences().forEach(ref -> valid.add(ref.toJson()));
    row.put("validReferencesSha256", OntologyUseJobOutcome.sha(
        new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(valid).copyToByteArray()));
  }

  private static List<OntologyRecordRef> completeLocalRecords(OntologyUsePrerequisites.Snapshot snapshot) {
    return OntologyUsePrerequisites.completeRecordDirectory(snapshot.taskRef(), snapshot.kind(), snapshot.response().toJson());
  }

  static boolean corroborationEligible(OntologyUsePrerequisites.Snapshot snapshot, OntologyRecordRef ref) {
    return corroborationEligible(snapshot, ref, "ontology-reference-prior-corroboration-v1");
  }

  static boolean corroborationEligible(OntologyUsePrerequisites.Snapshot snapshot, OntologyRecordRef ref, String version) {
    if (!Set.of("ontology-reference-prior-corroboration-v1", "ontology-reference-prior-corroboration-v2").contains(version)) return false;
    if (snapshot.kind() != OntologyUseKind.LOCAL || !snapshot.taskRef().equals(ref.taskRef())
        || snapshot.validReferences().contains(ref) || !completeLocalRecords(snapshot).contains(ref)) return false;
    JsonNode body = snapshot.response().toJson().at(ref.path());
    boolean observation = "sourceObservations".equals(ref.category());
    if ("entities".equals(ref.category())) {
      if (!body.isObject() || !Set.of("BUSINESS_ENTITY", "SUBTYPE").contains(body.path("modelingKind").asText())) return false;
    } else if (!observation || !body.isObject() || !"SUPPORTED".equals(body.path("state").asText())) return false;
    JsonNode report = snapshot.diagnostics();
    if (!report.path("diagnostics").isArray() || !report.path("isolatedRecords").isArray()) return false;
    boolean isolated = false;
    for (JsonNode item : report.path("isolatedRecords")) if (item.equals(ref.toJson())) isolated = true;
    if (!isolated) return false;
    List<String> wanted = OntologyRecordRef.pointerTokens(ref.path());
    List<OntologyRecordRef> records = completeLocalRecords(snapshot);
    boolean attributed = false;
    for (JsonNode issue : report.path("diagnostics")) {
      if (!"ERROR".equals(issue.path("severity").asText())) continue;
      String pointer = issue.path("targetRef").asText();
      List<String> tokens;
      try { tokens = OntologyRecordRef.pointerTokens(pointer); }
      catch (RuntimeException malformed) { return false; }
      if (tokens.isEmpty()) return false;
      if (!tokenPrefix(wanted, tokens)) continue;
      OntologyRecordRef deepest = null;
      for (OntologyRecordRef other : records) {
        List<String> candidate = OntologyRecordRef.pointerTokens(other.path());
        if (tokenPrefix(candidate, tokens) && (deepest == null
            || candidate.size() > OntologyRecordRef.pointerTokens(deepest.path()).size())) deepest = other;
      }
      if (!ref.equals(deepest)) continue;
      String code = issue.path("code").asText();
      if ("ONTOLOGY_QUOTE_MISMATCH".equals(code)) { attributed = true; continue; }
      if (observation && "ONTOLOGY_CONDITION_EVIDENCE_REQUIRED".equals(code)
          && ((tokens.size() == wanted.size() + 3 && "conditions".equals(tokens.get(wanted.size()))
          && tokens.get(wanted.size() + 1).matches("(?:0|[1-9][0-9]*)")
          && "evidence".equals(tokens.get(wanted.size() + 2)))
          || ("ontology-reference-prior-corroboration-v2".equals(version)
          && tokens.size() == wanted.size() + 6 && "fillbacks".equals(tokens.get(wanted.size()))
          && tokens.get(wanted.size() + 1).matches("(?:0|[1-9][0-9]*)")
          && "guard".equals(tokens.get(wanted.size() + 2))
          && "conditions".equals(tokens.get(wanted.size() + 3))
          && tokens.get(wanted.size() + 4).matches("(?:0|[1-9][0-9]*)")
          && "evidence".equals(tokens.get(wanted.size() + 5))))) {
        JsonNode condition = snapshot.response().toJson().at(pointer.substring(0, pointer.length() - "/evidence".length()));
        if (condition.isObject() && condition.size() == 3 && condition.path("expression").isTextual()
            && condition.path("meaning").isTextual() && condition.path("evidence").isArray()
            && condition.path("evidence").isEmpty()) { attributed = true; continue; }
      }
      return false;
    }
    return attributed;
  }

  private static boolean tokenPrefix(List<String> prefix, List<String> path) {
    return path.size() >= prefix.size() && path.subList(0, prefix.size()).equals(prefix);
  }

  /** Issues one evidence key per actual unit and independently recorded continuous span. */
  static void issueReferenceEvidenceUnits(ObjectNode input, ObjectNode sourceMap, String taskRef) {
    ObjectNode issued = sourceMap.putObject("issuedEvidenceUnits");
    ObjectNode sourceUnits = sourceMap.putObject("referenceEvidenceSourceUnits");
    ArrayNode menu = input.putArray("referenceEvidenceUnits");
    int number = 0;
    for (JsonNode unit : input.path("sourceUnits")) {
      String sourceRef = unit.path("unitRef").asText();
      String bodyRef = unit.path("bodyRef").asText();
      if (sourceRef.isBlank() || bodyRef.isBlank() || sourceUnits.has(sourceRef)
          || !unit.path("role").isTextual() || unit.path("role").asText().isBlank()
          || !unit.path("useRefs").isArray() || !unit.path("selectionRefs").isArray())
        throw invalidReferenceUnit();
      ObjectNode registeredUnit = sourceUnits.putObject(sourceRef);
      for (String field : List.of("bodyRef", "role", "useRefs", "selectionRefs"))
        registeredUnit.set(field, unit.path(field).deepCopy());
      JsonNode body = null, locator = null;
      for (JsonNode item : input.path("bodyStore"))
        if (bodyRef.equals(item.path("bodyRef").asText())) {
          if (body != null) throw invalidReferenceUnit();
          body = item;
        }
      for (JsonNode item : sourceMap.path("sourceLocators"))
        if (sourceRef.equals(item.path("unitRef").asText())) {
          if (locator != null) throw invalidReferenceUnit();
          locator = item;
        }
      if (sourceRef.isBlank() || body == null || !body.path("text").isTextual() || locator == null)
        throw invalidReferenceUnit();
      String text = body.path("text").textValue();
      String path = locator.path("path").asText();
      JsonNode fileSha = locator.get("sha256");
      String sha = fileSha == null || fileSha.isNull() ? null : fileSha.asText();
      if (!OntologyUseResponse.referenceV3LocatorMatchesKnownOrigins(sourceMap, locator))
        throw invalidReferenceUnit();
      JsonNode range = locator.path("range");
      long start = range.path("startOffsetUtf16").asLong(-1);
      long length = range.path("lengthUtf16").asLong(-1);
      if (path.isBlank() || (fileSha != null && !fileSha.isNull()
              && (!fileSha.isTextual() || !sha.matches("[0-9a-f]{64}")))
          || !range.path("startOffsetUtf16").isIntegralNumber()
          || !range.path("startOffsetUtf16").canConvertToInt()
          || !range.path("lengthUtf16").isIntegralNumber()
          || !range.path("lengthUtf16").canConvertToInt() || start < 0 || length <= 0)
        throw invalidReferenceUnit();
      boolean segmented = false, matched = false;
      for (JsonNode segment : sourceMap.path("projectionSegments")) {
        if (!bodyRef.equals(segment.path("bodyRef").asText())) continue;
        segmented = true;
        java.util.List<JsonNode> physical = new java.util.ArrayList<>();
        physical.add(segment);
        segment.path("alternatives").forEach(physical::add);
        for (JsonNode candidate : physical) {
          long physicalStart = candidate.path("sourceStartOffsetUtf16").asLong(-1);
          long projectedStart = segment.path("projectedStartOffsetUtf16").asLong(-1);
          long spanLength = segment.path("lengthUtf16").asLong(-1);
          if (!candidate.path("sourceStartOffsetUtf16").isIntegralNumber()
              || !candidate.path("sourceStartOffsetUtf16").canConvertToInt()
              || !segment.path("projectedStartOffsetUtf16").isIntegralNumber()
              || !segment.path("projectedStartOffsetUtf16").canConvertToInt()
              || !segment.path("lengthUtf16").isIntegralNumber()
              || !segment.path("lengthUtf16").canConvertToInt()
              || !path.equals(candidate.path("path").asText())
              || (sha != null && !sha.equals(candidate.path("sha256").asText()))
              || physicalStart < start || spanLength <= 0
              || physicalStart + spanLength > start + length
              || projectedStart < 0 || projectedStart + spanLength > text.length()) continue;
          addReferenceUnit(issued, menu, unit, taskRef, sourceMap.path("sourceKey").asText(),
              "unit-" + (++number), path, sha, projectedStart, physicalStart, spanLength);
          matched = true;
        }
      }
      if (!segmented) {
        if (length != text.length()) throw invalidReferenceUnit();
        addReferenceUnit(issued, menu, unit, taskRef, sourceMap.path("sourceKey").asText(),
            "unit-" + (++number), path, sha, 0, start, length);
        matched = true;
      }
      if (!matched) throw invalidReferenceUnit();
    }
    if (menu.isEmpty()) throw invalidReferenceUnit();
  }

  private static void addReferenceUnit(ObjectNode issued, ArrayNode menu, JsonNode source,
      String taskRef, String sourceKey, String key, String path, String sha,
      long projectedStart, long sourceStart, long length) {
    ObjectNode row = JSON.objectNode();
    row.put("unitKey", key).put("sourceTaskRef", taskRef).put("sourceBasisKey", sourceKey)
        .put("sourceRef", source.path("unitRef").asText()).put("bodyRef", source.path("bodyRef").asText())
        .put("role", source.path("role").asText()).put("path", path)
        .put("projectedStartOffsetUtf16", projectedStart)
        .put("sourceStartOffsetUtf16", sourceStart).put("lengthUtf16", length);
    if (sha != null) row.put("sha256", sha);
    row.set("useRefs", source.path("useRefs").deepCopy());
    row.set("selectionRefs", source.path("selectionRefs").deepCopy());
    issued.set(key, row.deepCopy());
    menu.add(referenceEvidenceMenuRow(row));
  }

  static void groupReferenceEvidenceByBody(ObjectNode input) {
    JsonNode menu = input.remove("referenceEvidenceUnits");
    if (menu == null || !menu.isArray()) throw invalidReferenceUnit();
    for (JsonNode row : menu) {
      ObjectNode owner = null;
      for (JsonNode body : input.path("bodyStore")) {
        if (body instanceof ObjectNode object && row.path("bodyRef").equals(body.path("bodyRef"))) {
          if (owner != null) throw invalidReferenceUnit();
          owner = object;
        }
      }
      if (owner == null) throw invalidReferenceUnit();
      owner.withArray("referenceEvidenceUnits").add(row.deepCopy());
    }
  }

  static ArrayNode referenceEvidenceMenu(JsonNode input) {
    if (!"ontology-use-input-v4".equals(input.path("schemaVersion").asText())) {
      JsonNode menu = input.path("referenceEvidenceUnits");
      if (!(menu instanceof ArrayNode array)) throw invalidReferenceUnit();
      return array;
    }
    if (input.has("referenceEvidenceUnits")) throw invalidReferenceUnit();
    ArrayNode result = JSON.arrayNode();
    Set<String> keys = new HashSet<>();
    for (JsonNode body : input.path("bodyStore")) {
      JsonNode rows = body.path("referenceEvidenceUnits");
      if (rows.isMissingNode()) continue;
      if (!rows.isArray()) throw invalidReferenceUnit();
      for (JsonNode row : rows) {
        String key = row.path("unitKey").asText();
        if (key.isBlank() || !keys.add(key) || !body.path("bodyRef").equals(row.path("bodyRef"))) throw invalidReferenceUnit();
        result.add(row.deepCopy());
      }
    }
    return result;
  }

  /** Only model navigation; physical source proof stays in the private issued table. */
  static ObjectNode referenceEvidenceMenuRow(JsonNode issued) {
    ObjectNode row = JSON.objectNode();
    for (String field : List.of("unitKey", "sourceRef", "bodyRef", "role", "useRefs",
        "selectionRefs", "projectedStartOffsetUtf16", "lengthUtf16")) {
      JsonNode value = issued.get(field);
      if (value == null) throw invalidReferenceUnit();
      row.set(field, value.deepCopy());
    }
    return row;
  }

  private static IllegalArgumentException invalidReferenceUnit() {
    return new IllegalArgumentException("REFERENCE_V3_EVIDENCE_UNIT_UNREGISTERED");
  }

  private static void requireBasis(
      UseTaskManifest manifest, OntologyEvidenceCorpus corpus, OntologyUseMaterials materials) {
    if (!manifest.sourceKey().equals(corpus.sourceKey())
        || !manifest.sourceKey().equals(materials.sourceKey())) {
      throw new IllegalArgumentException("SOURCE_BASIS_MISMATCH: manifest, corpus, and materials differ");
    }
    String actual = OntologyUseTaskPlanner.materialFingerprint(materials);
    String expected = manifest.materialFingerprint();
    if (expected.isBlank() || !expected.equals(actual)) {
      throw new IllegalArgumentException("MATERIAL_FINGERPRINT_MISMATCH: frozen P02 material drifted");
    }
  }

  private static void rejectRequiredSourceGaps(
      UseTaskManifest manifest,
      UseTaskManifest.Task task,
      ObjectNode recipe,
      OntologyUseMaterials materials) {
    ResidualGeneralLink residual = residualGeneralLink(manifest, task, recipe, materials);
    JsonNode gaps = recipe.path("gaps");
    if (!gaps.isArray()) {
      if (residual != null) {
        throw residualMembershipInvalid("residual endpoints require the frozen UNRESOLVED_USE_PAIR gap");
      }
      return;
    }
    for (JsonNode gap : gaps) {
      String code = gap.path("code").asText();
      String impact = gap.path("preparationImpact").asText();
      if ("MISSING_REQUIRED_SOURCE".equals(code) || "MISSING_REQUIRED_SOURCE".equals(impact)) {
        throw new IllegalArgumentException("MISSING_REQUIRED_SOURCE: this task lacks a required frozen body");
      }
      if ("UNRESOLVED_USE_PAIR".equals(code) || "UNRESOLVED_USE_PAIR".equals(impact)) {
        if (residual != null) {
          continue;
        }
        throw new IllegalArgumentException("UNRESOLVED_USE_PAIR: this task has no exact frozen use pair");
      }
      if ("INVALID_SOURCE_SHA".equals(code) || "INVALID_SOURCE_SHA".equals(impact)) {
        throw new IllegalArgumentException("INVALID_SOURCE_SHA: this task has an invalid frozen body");
      }
    }
    if (residual != null && residual.singleSided()) {
      throw new IllegalArgumentException("UNRESOLVED_USE_PAIR: this task has no exact frozen use pair");
    }
  }

  private static void requireActualSourceSet(ObjectNode sourceSet, OntologyUseMaterials materials) {
    Set<String> unitRefs = new LinkedHashSet<>();
    for (JsonNode selected : requiredArray(sourceSet, "sourceUnits", "sourceSet")) {
      ObjectNode selectedUnit = asObject(selected, "sourceSet source unit");
      String unitRef = requiredText(selectedUnit, "unitRef", "sourceSet source unit");
      String bodyRef = requiredText(selectedUnit, "bodyRef", "sourceSet source unit");
      ObjectNode actual = materials.sourceUnit(unitRef);
      if (actual == null
          || !bodyRef.equals(actual.path("bodyRef").asText())
          || !requiredText(selectedUnit, "role", "sourceSet source unit")
              .equals(requiredText(actual, "role", "P02 source unit"))
          || !requiredText(selectedUnit, "technicalState", "sourceSet source unit")
              .equals(requiredText(actual, "technicalState", "P02 source unit"))
          || !isTextSubset(selectedUnit.path("useRefs"), actual.path("useRefs"))
          || !isTextSubset(selectedUnit.path("selectionRefs"), actual.path("selectionRefs"))
          || !unitRefs.add(unitRef)) {
        throw new IllegalArgumentException("SOURCE_SET_MISMATCH: selected source unit is not frozen P02 material");
      }
    }
    Set<String> bodyRefs = new LinkedHashSet<>();
    for (JsonNode selected : requiredArray(sourceSet, "bodies", "sourceSet")) {
      ObjectNode selectedBody = asObject(selected, "sourceSet body");
      String bodyRef = requiredText(selectedBody, "bodyRef", "sourceSet body");
      ObjectNode actual = materials.body(bodyRef);
      if (actual == null || !selectedBody.equals(actual) || !bodyRefs.add(bodyRef)) {
        throw new IllegalArgumentException("SOURCE_SET_MISMATCH: selected body is not frozen P02 material");
      }
    }
    for (String unitRef : unitRefs) {
      ObjectNode actualUnit = materials.sourceUnit(unitRef);
      if (actualUnit == null) {
        throw new IllegalArgumentException("SOURCE_SET_MISMATCH: selected source unit is not frozen P02 material");
      }
      String bodyRef = requiredText(actualUnit, "bodyRef", "P02 source unit");
      if (!bodyRefs.contains(bodyRef)) {
        throw new IllegalArgumentException("MISSING_REQUIRED_SOURCE: selected unit has no selected frozen body");
      }
    }
    for (JsonNode selected : requiredArray(sourceSet, "necessaryLinks", "sourceSet")) {
      ObjectNode selectedLink = asObject(selected, "sourceSet link");
      String linkRef = requiredText(selectedLink, "linkRef", "sourceSet link");
      ObjectNode actual = materials.necessaryLink(linkRef);
      if (actual == null
          || !selectedLink.equals(actual)
          || !unitRefs.contains(requiredText(selectedLink, "fromUnitRef", "sourceSet link"))
          || !unitRefs.contains(requiredText(selectedLink, "toUnitRef", "sourceSet link"))) {
        throw new IllegalArgumentException("SOURCE_SET_MISMATCH: selected link is not in selected frozen scope");
      }
    }
  }

  private static boolean isTextSubset(JsonNode selected, JsonNode actual) {
    if (!selected.isArray() || !actual.isArray()) return false;
    Set<String> permitted = new LinkedHashSet<>();
    for (JsonNode value : actual) {
      if (!value.isTextual() || value.textValue().isBlank() || !permitted.add(value.textValue())) {
        return false;
      }
    }
    Set<String> supplied = new LinkedHashSet<>();
    for (JsonNode value : selected) {
      if (!value.isTextual()
          || value.textValue().isBlank()
          || !supplied.add(value.textValue())
          || !permitted.contains(value.textValue())) {
        return false;
      }
    }
    return true;
  }

  private static List<OntologyUsePrerequisites.Snapshot> requireExactPrerequisites(
      UseTaskManifest manifest, UseTaskManifest.Task task, OntologyUsePrerequisites prerequisites) {
    List<OntologyUsePrerequisites.Snapshot> supplied = new ArrayList<>(prerequisites.snapshots());
    supplied.sort(Comparator.comparing(OntologyUsePrerequisites.Snapshot::taskRef));
    Set<String> actual = new LinkedHashSet<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : supplied) {
      if (!actual.add(snapshot.taskRef())) {
        throw new IllegalArgumentException("DUPLICATE_PREREQUISITE: " + snapshot.taskRef());
      }
      UseTaskManifest.Task dependency = manifest.task(snapshot.taskRef());
      if (dependency.kind() != snapshot.kind()) {
        throw new IllegalArgumentException("PREREQUISITE_KIND_MISMATCH: " + snapshot.taskRef());
      }
    }
    Set<String> expected = new TreeSet<>(task.dependencyTaskRefs());
    if (!expected.equals(actual)) {
      throw new IllegalArgumentException("PREREQUISITE_SET_MISMATCH: dependencies must exactly match manifest");
    }
    if ((task.kind() == OntologyUseKind.LOCAL || task.kind() == OntologyUseKind.COMPUTATION)
        && !supplied.isEmpty()) {
      throw new IllegalArgumentException("UNEXPECTED_PREREQUISITE: independent task cannot carry priors");
    }
    return List.copyOf(supplied);
  }

  private static ArrayNode selectedUses(
      UseTaskManifest.Task task,
      ObjectNode recipe,
      ObjectNode sourceSet,
      OntologyUseMaterials materials) {
    Set<String> required = new TreeSet<>(task.useRefs());
    for (JsonNode unit : requiredArray(sourceSet, "sourceUnits", "sourceSet")) {
      addTextValues(required, unit.path("useRefs"));
    }
    addTextValues(required, recipe.path("currentOwnerUseRefs"));
    addText(required, recipe.path("selectionUseRef").asText());
    for (JsonNode candidate : recipe.path("candidates")) {
      addText(required, candidate.path("candidateUseRef").asText());
    }

    ArrayNode values = JSON.arrayNode();
    for (String useRef : required) {
      ObjectNode source = materials.use(useRef);
      if (source == null) {
        throw new IllegalArgumentException("MISSING_REQUIRED_SOURCE: selected use is absent from P02 inventory");
      }
      ObjectNode converted = source.deepCopy();
      converted.remove("useKey");
      converted.put("useRef", useRef);
      values.add(converted);
    }
    return values;
  }

  private static ArrayNode selectedSelections(
      ObjectNode sourceSet, ObjectNode recipe, OntologyUseMaterials materials) {
    Set<String> required = new TreeSet<>();
    for (JsonNode unit : requiredArray(sourceSet, "sourceUnits", "sourceSet")) {
      addTextValues(required, unit.path("selectionRefs"));
    }
    addText(required, recipe.path("selectionKey").asText());
    ArrayNode values = JSON.arrayNode();
    for (String selectionKey : required) {
      ObjectNode selection = materials.selection(selectionKey);
      if (selection == null) {
        throw new IllegalArgumentException("MISSING_REQUIRED_SOURCE: selected source selection is absent");
      }
      values.add(selection.deepCopy());
    }
    return values;
  }

  private static void assembleScopedEndpointReference(
      ObjectNode input, UseTaskManifest.Task task, ObjectNode recipe,
      OntologyUseMaterials materials, ObjectNode privateMap, SnapshotIndex snapshots) {
    input.set("taskPrerequisites", snapshots.toJson());
    LinkedHashMap<OntologyRecordRef, String> catalog = new LinkedHashMap<>();
    String variant = requiredText(recipe, "kindVariant", "REFERENCE recipe");
    if ("SOURCE_SELECTION".equals(variant)) {
      String selectionKey = requiredText(recipe, "selectionKey", "SOURCE_SELECTION recipe");
      String ownerUse = soleText(recipe.path("currentOwnerUseRefs"), "UNRESOLVED_SOURCE_OWNER");
      Map<String, UseTaskManifest.Task> locals = snapshots.localByUse();
      UseTaskManifest.Task owner = requiredLocal(locals, ownerUse, "SOURCE_OWNER_NOT_AVAILABLE");
      OntologyRecordRef observation = snapshots.sourceObservation(owner.taskRef(), selectionKey);
      ObjectNode comparisons = input.putObject("fixedComparisons");
      int number = 1;
      for (JsonNode raw : sortedByText(recipe.path("candidates"), "candidateKey")) {
        ObjectNode candidate = asObject(raw, "SOURCE_SELECTION candidate");
        String candidateUse = requiredText(candidate, "candidateUseRef", "SOURCE_SELECTION candidate");
        UseTaskManifest.Task candidateTask = requiredLocal(locals, candidateUse, "CANDIDATE_LOCAL_NOT_AVAILABLE");
        ObjectNode comparison = comparisons.putObject("comparison-" + number++);
        comparison.put("candidateKey", requiredText(candidate, "candidateKey", "SOURCE_SELECTION candidate"));
        comparison.put("selectionKey", selectionKey);
        comparison.put("candidateUse", candidateUse);
        comparison.put("candidateTask", candidateTask.taskRef());
        comparison.put("currentUse", ownerUse);
        comparison.put("currentTask", owner.taskRef());
        comparison.set("selectedSource", observation.toJson());
        comparison.set("candidate", candidate.deepCopy());
        comparison.set("candidateDefinitions", definitionKeys(snapshots, candidateTask.taskRef(), catalog));
        comparison.set("currentDefinitions", definitionKeys(snapshots, owner.taskRef(), catalog));
      }
      if (number == 1) throw new IllegalArgumentException("NO_LITERAL_CANDIDATE: SOURCE_SELECTION has no frozen candidates");
      input.set("writeBindings", selectedWriteBindings(privateMap, input, snapshots));
    } else if ("GENERAL_LINK".equals(variant)) {
      ObjectNode pairs = input.putObject("fixedLinkPairs");
      ResidualGeneralLink residual = residualGeneralLink(snapshots.manifest, task, recipe, materials);
      if (residual != null) {
        for (ResidualEndpoint left : residual.left()) for (ResidualEndpoint right : residual.right()) {
          String key = OntologyUseTaskPlanner.generalLinkPairKey(residual.parentPairTaskRef(), left.useRef(), right.useRef());
          addScopedEndpointComparison(pairs, key, left.useRef(), right.useRef(), left.local(), right.local(),
              residual.technicalCandidate(), snapshots, catalog);
        }
      } else {
        GeneralLinkPair pair = generalLinkPair(task, recipe, snapshots, materials);
        addScopedEndpointComparison(pairs, pair.pairKey(), pair.leftUse(), pair.rightUse(), pair.leftTask(), pair.rightTask(),
            recipe.get("technicalCandidate"), snapshots, catalog);
      }
    } else throw new IllegalArgumentException("UNSUPPORTED_REFERENCE_VARIANT: " + variant);
    input.set("entityCatalog", catalogJson(catalog));
    input.set("definitionPairs", JSON.objectNode());
  }

  private static void addScopedEndpointComparison(ObjectNode pairs, String key, String leftUse, String rightUse,
      UseTaskManifest.Task left, UseTaskManifest.Task right, JsonNode reason, SnapshotIndex snapshots,
      LinkedHashMap<OntologyRecordRef, String> catalog) {
    ObjectNode pair = pairs.putObject(key);
    pair.put("pairKey", key);
    pair.put("leftUse", leftUse);
    pair.put("rightUse", rightUse);
    pair.put("leftTask", left.taskRef());
    pair.put("rightTask", right.taskRef());
    pair.set("leftDefinitions", definitionKeys(snapshots, left.taskRef(), catalog));
    pair.set("rightDefinitions", definitionKeys(snapshots, right.taskRef(), catalog));
    if (reason != null) pair.set("technicalReason", reason.deepCopy());
  }

  private static ArrayNode definitionKeys(SnapshotIndex snapshots, String taskRef,
      LinkedHashMap<OntologyRecordRef, String> catalog) {
    ArrayNode result = JSON.arrayNode();
    for (OntologyRecordRef reference : snapshots.concreteDefinitions(taskRef)) {
      catalog.putIfAbsent(reference, "entity-" + (catalog.size() + 1));
      result.add(catalog.get(reference));
    }
    return result;
  }

  private static void attachScopedEndpointCatalog(ObjectNode sourceMap, ObjectNode input) {
    ObjectNode catalog = requiredObject(input, "entityCatalog", "REFERENCE input");
    sourceMap.set("useFirstEntityCatalog", catalog.deepCopy());
    ObjectNode endpoints = sourceMap.putObject("useFirstEndpointCatalog");
    boolean source = input.has("fixedComparisons");
    ObjectNode scenes = requiredObject(input, source ? "fixedComparisons" : "fixedLinkPairs", "REFERENCE input");
    for (Map.Entry<String, JsonNode> entry : iterable(scenes)) {
      ObjectNode scene = asObject(entry.getValue(), "REFERENCE scene");
      ObjectNode projection = endpoints.putObject(entry.getKey());
      if (source) {
        projection.set("selectedSource", scene.get("selectedSource").deepCopy());
        projection.put("selectionKey", scene.path("selectionKey").asText());
        projection.put("candidateKey", scene.path("candidateKey").asText());
        for (String field : List.of("candidateUse", "candidateTask", "currentUse", "currentTask"))
          projection.put(field, scene.path(field).asText());
      } else {
        projection.put("leftUse", scene.path("leftUse").asText());
        projection.put("rightUse", scene.path("rightUse").asText());
        projection.put("leftTask", scene.path("leftTask").asText());
        projection.put("rightTask", scene.path("rightTask").asText());
      }
      for (String name : source ? List.of("candidateDefinitions", "currentDefinitions") : List.of("leftDefinitions", "rightDefinitions")) {
        ObjectNode members = projection.putObject(name);
        for (JsonNode key : scene.withArray(name)) members.set(key.asText(), catalog.get(key.asText()).deepCopy());
      }
    }
  }

  private static void assembleReference(
      ObjectNode input,
      UseTaskManifest.Task task,
      ObjectNode recipe,
      OntologyUseMaterials materials,
      ObjectNode privateMap,
      SnapshotIndex snapshots) {
    input.set("taskPrerequisites", snapshots.toJson());
    String variant = requiredText(recipe, "kindVariant", "REFERENCE recipe");
    if ("SOURCE_SELECTION".equals(variant)) {
      assembleSourceSelectionReference(input, recipe, privateMap, snapshots);
      return;
    }
    if ("GENERAL_LINK".equals(variant)) {
      assembleGeneralLinkReference(input, task, recipe, snapshots, materials);
      return;
    }
    throw new IllegalArgumentException("UNSUPPORTED_REFERENCE_VARIANT: " + variant);
  }

  private static void assembleSourceSelectionReference(
      ObjectNode input,
      ObjectNode recipe,
      ObjectNode privateMap,
      SnapshotIndex snapshots) {
    String selectionKey = requiredText(recipe, "selectionKey", "SOURCE_SELECTION recipe");
    String ownerUse = soleText(recipe.path("currentOwnerUseRefs"), "UNRESOLVED_SOURCE_OWNER");
    Map<String, UseTaskManifest.Task> localByUse = snapshots.localByUse();
    UseTaskManifest.Task owner = requiredLocal(localByUse, ownerUse, "SOURCE_OWNER_NOT_AVAILABLE");
    OntologyRecordRef selectedSource = snapshots.sourceObservation(owner.taskRef(), selectionKey);

    ObjectNode comparisons = input.putObject("fixedComparisons");
    LinkedHashMap<OntologyRecordRef, String> catalog = new LinkedHashMap<>();
    int number = 1;
    for (JsonNode candidateNode : sortedByText(recipe.path("candidates"), "candidateKey")) {
      ObjectNode candidate = asObject(candidateNode, "SOURCE_SELECTION candidate");
      String candidateKey = requiredText(candidate, "candidateKey", "SOURCE_SELECTION candidate");
      String candidateUse = requiredText(candidate, "candidateUseRef", "SOURCE_SELECTION candidate");
      UseTaskManifest.Task candidateTask = requiredLocal(localByUse, candidateUse, "CANDIDATE_LOCAL_NOT_AVAILABLE");
      OntologyRecordRef candidateCurrent = snapshots.uniqueCurrent(candidateTask.taskRef());
      OntologyRecordRef currentContext = snapshots.uniqueCurrent(owner.taskRef());
      ObjectNode comparison = comparisons.putObject("comparison-" + number);
      comparison.put("candidateKey", candidateKey);
      comparison.put("selectionKey", selectionKey);
      comparison.set("selectedSource", selectedSource.toJson());
      comparison.set("candidateCurrent", candidateCurrent.toJson());
      comparison.set("currentContext", currentContext.toJson());
      comparison.set("candidate", candidate.deepCopy());
      catalog.putIfAbsent(candidateCurrent, "entity-" + (catalog.size() + 1));
      catalog.putIfAbsent(currentContext, "entity-" + (catalog.size() + 1));
      number++;
    }
    if (number == 1) {
      throw new IllegalArgumentException("NO_LITERAL_CANDIDATE: SOURCE_SELECTION has no frozen candidates");
    }
    input.set("entityCatalog", catalogJson(catalog));
    input.set("definitionPairs", definitionPairs(comparisons, snapshots));
    input.set("writeBindings", selectedWriteBindings(privateMap, input, snapshots));
  }

  private static void assembleGeneralLinkReference(
      ObjectNode input,
      UseTaskManifest.Task task,
      ObjectNode recipe,
      SnapshotIndex snapshots,
      OntologyUseMaterials materials) {
    ResidualGeneralLink residual = residualGeneralLink(snapshots.manifest, task, recipe, materials);
    if (residual != null) {
      assembleResidualGeneralLinkReference(input, residual, snapshots);
      return;
    }
    GeneralLinkPair fixedPair =
        generalLinkPair(task, recipe, snapshots, materials);
    ObjectNode pairs = input.putObject("fixedLinkPairs");
    LinkedHashMap<OntologyRecordRef, String> catalog = new LinkedHashMap<>();
    OntologyRecordRef left = snapshots.uniqueCurrent(fixedPair.leftTask().taskRef());
    OntologyRecordRef right = snapshots.uniqueCurrent(fixedPair.rightTask().taskRef());
    ObjectNode pair = pairs.putObject(fixedPair.pairKey());
    pair.put("pairKey", fixedPair.pairKey());
    pair.put("leftUse", fixedPair.leftUse());
    pair.set("leftEntity", left.toJson());
    pair.put("rightUse", fixedPair.rightUse());
    pair.set("rightEntity", right.toJson());
    if (recipe.has("technicalCandidate")) {
      pair.set("technicalReason", recipe.get("technicalCandidate").deepCopy());
    }
    catalog.putIfAbsent(left, "entity-" + (catalog.size() + 1));
    catalog.putIfAbsent(right, "entity-" + (catalog.size() + 1));
    input.set("entityCatalog", catalogJson(catalog));
    input.set("definitionPairs", definitionPairs(pairs, snapshots));
  }

  private static void assembleResidualGeneralLinkReference(
      ObjectNode input, ResidualGeneralLink residual, SnapshotIndex snapshots) {
    ObjectNode pairs = input.putObject("fixedLinkPairs");
    LinkedHashMap<OntologyRecordRef, String> catalog = new LinkedHashMap<>();
    for (ResidualEndpoint left : residual.left()) {
      for (ResidualEndpoint right : residual.right()) {
        String pairKey =
            OntologyUseTaskPlanner.generalLinkPairKey(
                residual.parentPairTaskRef(), left.useRef(), right.useRef());
        OntologyRecordRef leftEntity = snapshots.uniqueCurrent(left.local().taskRef());
        OntologyRecordRef rightEntity = snapshots.uniqueCurrent(right.local().taskRef());
        ObjectNode pair = pairs.putObject(pairKey);
        pair.put("pairKey", pairKey);
        pair.put("leftUse", left.useRef());
        pair.set("leftEntity", leftEntity.toJson());
        pair.put("rightUse", right.useRef());
        pair.set("rightEntity", rightEntity.toJson());
        pair.set("technicalReason", residual.technicalCandidate().deepCopy());
        catalog.putIfAbsent(leftEntity, "entity-" + (catalog.size() + 1));
        catalog.putIfAbsent(rightEntity, "entity-" + (catalog.size() + 1));
      }
    }
    input.set("entityCatalog", catalogJson(catalog));
    input.set("definitionPairs", definitionPairs(pairs, snapshots));
  }

  private static ArrayNode selectedWriteBindings(
      ObjectNode privateMap, ObjectNode input, SnapshotIndex snapshots) {
    Set<String> unitRefs = textValues(input.path("sourceUnits"), "unitRef");
    Set<String> entryIds = new TreeSet<>();
    input.path("task").path("entryIds").forEach(value -> entryIds.add(value.asText()));
    ArrayNode selected = JSON.arrayNode();
    int number = 1;
    for (JsonNode raw : privateMap.path("writeBindings")) {
      if (!(raw instanceof ObjectNode binding)) continue;
      String statementRef = binding.path("statementRef").asText();
      String entryId = binding.path("entryId").asText();
      if (!unitRefs.contains(statementRef) || !entryIds.contains(entryId)) continue;
      ObjectNode model = binding.deepCopy();
      String original = requiredText(model, "bindingKey", "write binding");
      String shortKey = "write-" + number++;
      model.put("bindingKey", shortKey);
      snapshots.bindingKeys.put(shortKey, original);
      selected.add(model);
    }
    return selected;
  }

  private static void assembleComputation(ObjectNode input, ObjectNode sourceSet) {
    ObjectNode queries = input.putObject("queryCandidates");
    ObjectNode methods = input.putObject("methodCandidates");
    ObjectNode callees = input.putObject("calleeCandidates");
    int query = 1;
    Set<String> selected = textValues(sourceSet.path("sourceUnits"), "unitRef");
    Map<String, ObjectNode> bodies = rowsByKey(sourceSet, "bodies", "bodyRef");
    Map<String, ObjectNode> units = rowsByKey(sourceSet, "sourceUnits", "unitRef");
    Set<String> navigationRoots = new java.util.TreeSet<>();
    Set<String> methodCandidates = new java.util.TreeSet<>();
    for (JsonNode unit : sortedByText(sourceSet.path("sourceUnits"), "unitRef")) {
      String role = unit.path("role").asText();
      String bodyRef = requiredText(asObject(unit, "source unit"), "bodyRef", "source unit");
      String bodyText = bodies.get(bodyRef).path("text").asText();
      String sourceRef = requiredText(asObject(unit, "source unit"), "unitRef", "source unit");
      if ("PERSISTENCE".equals(role) && looksLikeSqlStatement(bodyText)) {
        ObjectNode candidate = queries.putObject("query-" + query++);
        candidate.put("sourceRef", sourceRef);
        candidate.put("state", "LEXICAL_CANDIDATE");
        candidate.put("coverage", "NOT_VERIFIED");
        technicalContext(candidate, unit, bodyRef, "SAVED_SQL_STATEMENT");
        navigationRoots.add(sourceRef);
      }
      if ("BACKEND_IMPLEMENTATION".equals(role) && hasCalculationEvidence(bodyText)) {
        methodCandidates.add(sourceRef);
        navigationRoots.add(sourceRef);
      }
    }
    boolean expanded;
    do {
      expanded = false;
      for (JsonNode link : sortedByText(sourceSet.path("necessaryLinks"), "linkRef")) {
        String from = link.path("fromUnitRef").asText();
        String to = link.path("toUnitRef").asText();
        if (!selected.contains(from) || !selected.contains(to) || !navigationRoots.contains(to)) continue;
        String kind = link.path("kind").asText();
        if ("PERSISTENCE_BINDING".equals(kind)) {
          expanded |= navigationRoots.add(from);
        } else if ("JAVA_CALL".equals(kind)) {
          expanded |= navigationRoots.add(from);
          JsonNode caller = units.get(from);
          if (caller != null && "BACKEND_IMPLEMENTATION".equals(caller.path("role").asText())) {
            methodCandidates.add(from);
          }
        }
      }
    } while (expanded);
    int method = 1;
    for (String sourceRef : methodCandidates) {
      JsonNode unit = units.get(sourceRef);
      if (unit == null) continue;
      String bodyRef = requiredText(asObject(unit, "source unit"), "bodyRef", "source unit");
      ObjectNode candidate = methods.putObject("method-" + method++);
      candidate.put("sourceRef", sourceRef);
      candidate.put("state", "LEXICAL_CANDIDATE");
      candidate.put("coverage", "NOT_VERIFIED");
      technicalContext(
          candidate,
          unit,
          bodyRef,
          hasCalculationEvidence(bodies.get(bodyRef).path("text").asText())
              ? "LEXICAL_CALCULATION_EVIDENCE"
              : "RELATED_SAVED_CALLER");
    }
    int callee = 1;
    for (JsonNode link : sortedByText(sourceSet.path("necessaryLinks"), "linkRef")) {
      String from = link.path("fromUnitRef").asText();
      String to = link.path("toUnitRef").asText();
      if (!selected.contains(from) || !selected.contains(to)) continue;
      ObjectNode candidate = callees.putObject("callee-" + callee++);
      candidate.put("linkRef", requiredText(asObject(link, "necessary link"), "linkRef", "necessary link"));
      candidate.put("fromUnitRef", from);
      candidate.put("toUnitRef", to);
      candidate.put("state", "NOT_VERIFIED");
    }
  }

  private static void technicalContext(
      ObjectNode candidate, JsonNode unit, String bodyRef, String evidenceKind) {
    ObjectNode context = candidate.putObject("technicalContext");
    context.put("evidenceKind", evidenceKind);
    context.put("sourceRole", unit.path("role").asText());
    context.put("technicalState", unit.path("technicalState").asText());
    context.put("bodyRef", bodyRef);
  }

  private static boolean looksLikeSqlStatement(String source) {
    String upper = source.toUpperCase(java.util.Locale.ROOT);
    return upper.contains("SELECT ")
        || upper.contains("INSERT ")
        || upper.contains("UPDATE ")
        || upper.contains("DELETE ");
  }

  /** Narrow lexical navigation only; it neither resolves data flow nor assigns business meaning. */
  private static boolean hasCalculationEvidence(String source) {
    String masked = OntologyEvidenceHydrator.maskCommentsAndStrings(source);
    String arithmetic = "(?:\\*|/|%|(?<!\\+)\\+(?!\\+)|(?<!-)\\-(?!-))";
    String numericType =
        "(?:byte|short|int|long|float|double|Byte|Short|Integer|Long|Float|Double|BigDecimal)";
    return masked.matches("(?s).*\\b" + numericType + "\\b[^;\\n]*=[^;\\n]*" + arithmetic + ".*")
        || masked.matches("(?s).*\\breturn\\s+[^;\\n]*" + arithmetic + ".*")
        || masked.matches("(?s).*\\.(?:add|subtract|multiply|divide)\\s*\\(.*")
        || masked.matches("(?s).*\\b" + numericType + "\\b.*\\.compareTo\\s*\\(.*");
  }

  private static void assembleScopedRelationBinding(
      ObjectNode input, UseTaskManifest.Task task, ObjectNode recipe, SnapshotIndex snapshots,
      OntologyUseMaterials materials, OntologyUsePrerequisites prerequisites, ObjectNode sourceMap) {
    String rTask = requiredText(recipe, "referenceTaskRef", "BUSINESS_BINDING recipe");
    OntologyUsePrerequisites.ReferenceEndpointProof proof = prerequisites.referenceEndpointProof(rTask);
    if (proof == null) throw new IllegalArgumentException("REFERENCE_ENDPOINT_PROOF_MISSING: " + rTask);
    if (!snapshots.manifest.sourceKey().equals(proof.sourceKey())) throw invalidEndpointProof("source identity");
    UseTaskManifest.Task reference = snapshots.manifest.task(rTask);
    OntologyUsePrerequisites.Snapshot r = snapshots.byTaskRef.get(rTask);
    String variant = requiredText(recipe, "kindVariant", "BUSINESS_BINDING recipe");
    if (r == null || reference.kind() != OntologyUseKind.REFERENCE || r.kind() != OntologyUseKind.REFERENCE
        || !variant.equals(reference.recipeMetadata().path("kindVariant").asText())) throw invalidEndpointProof("reference identity");
    boolean source = "SOURCE_SELECTION".equals(variant);
    if (!source && !"GENERAL_LINK".equals(variant)) throw invalidEndpointProof("variant");
    ObjectNode context = input.putObject("contextKey");
    context.put("kindVariant", variant); context.put("referenceTask", rTask);
    Map<String, UseTaskManifest.Task> locals = snapshots.localByUse();
    String sceneKey, firstUse, secondUse; UseTaskManifest.Task first, second;
    OntologyRecordRef observation = null;
    if (source) {
      String candidateKey = requiredText(recipe, "candidateKey", "binding recipe");
      firstUse = requiredText(recipe, "candidateUseRef", "binding recipe");
      JsonNode candidate = null;
      for (JsonNode c : reference.recipeMetadata().path("candidates")) if (candidateKey.equals(c.path("candidateKey").asText())) candidate = c;
      if (candidate == null || !firstUse.equals(candidate.path("candidateUseRef").asText())) throw invalidEndpointProof("candidate");
      secondUse = soleText(reference.recipeMetadata().path("currentOwnerUseRefs"), "SOURCE_OWNER_NOT_AVAILABLE");
      first = requiredLocal(locals, firstUse, "CANDIDATE_LOCAL_NOT_AVAILABLE");
      second = requiredLocal(locals, secondUse, "SOURCE_OWNER_NOT_AVAILABLE");
      sceneKey = comparisonSlot(reference.recipeMetadata(), candidateKey);
      observation = snapshots.sourceObservation(second.taskRef(), requiredText(reference.recipeMetadata(), "selectionKey", "reference recipe"));
      context.put("comparisonKey", sceneKey);
    } else {
      GeneralLinkPair pair = generalLinkPair(reference, reference.recipeMetadata(), snapshots, materials);
      requireMatchingGeneralLinkBinding(task, recipe, pair, snapshots);
      firstUse = pair.leftUse(); secondUse = pair.rightUse(); first = pair.leftTask(); second = pair.rightTask();
      sceneKey = pair.pairKey(); context.put("pairKey", sceneKey);
    }
    Set<String> expected = new TreeSet<>(); expected.add(rTask); expected.add(first.taskRef()); expected.add(second.taskRef());
    for (JsonNode c : requiredArray(recipe, "computationTaskRefs", "binding recipe")) {
      if (!c.isTextual() || snapshots.manifest.task(c.asText()).kind() != OntologyUseKind.COMPUTATION || !expected.add(c.asText()))
        throw invalidEndpointProof("computation dependencies");
    }
    if (!expected.equals(new TreeSet<>(task.dependencyTaskRefs())) || expected.size() != task.dependencyTaskRefs().size())
      throw invalidEndpointProof("dependency closure");
    if (source) {
      Set<String> expectedUses = new TreeSet<>();
      expectedUses.add(firstUse); expectedUses.add(secondUse);
      expectedUses.add(requiredText(reference.recipeMetadata(), "selectionUseRef", "reference recipe"));
      for (JsonNode c : requiredArray(recipe, "computationTaskRefs", "binding recipe"))
        expectedUses.addAll(snapshots.manifest.task(c.asText()).useRefs());
      if (!expectedUses.equals(new TreeSet<>(task.useRefs())) || expectedUses.size() != task.useRefs().size())
        throw invalidEndpointProof("source use membership");
    }
    ObjectNode scene = requiredObject(proof.endpointCatalog(), sceneKey, "reference endpoint proof");
    String firstPrefix = source ? "candidate" : "left", secondPrefix = source ? "current" : "right";
    if (!firstUse.equals(scene.path(firstPrefix + "Use").asText()) || !first.taskRef().equals(scene.path(firstPrefix + "Task").asText())
        || !secondUse.equals(scene.path(secondPrefix + "Use").asText()) || !second.taskRef().equals(scene.path(secondPrefix + "Task").asText()))
      throw invalidEndpointProof("scene endpoints");
    if (source && (!reference.recipeMetadata().path("selectionKey").equals(recipe.path("selectionKey"))
        || !reference.recipeMetadata().path("selectionKey").equals(scene.path("selectionKey"))
        || !recipe.path("candidateKey").equals(scene.path("candidateKey")) || !observation.toJson().equals(scene.path("selectedSource"))))
      throw invalidEndpointProof("selection identity");
    if (source) {
      context.put("selectionKey", reference.recipeMetadata().path("selectionKey").asText());
      context.set("selectedSource", observation.toJson());
    }
    ObjectNode catalog = proof.entityCatalog();
    ObjectNode firstMembers = requiredObject(scene, firstPrefix + "Definitions", "reference endpoint proof");
    ObjectNode secondMembers = requiredObject(scene, secondPrefix + "Definitions", "reference endpoint proof");
    verifyMembers(firstMembers, catalog, snapshots.concreteDefinitions(first.taskRef()));
    verifyMembers(secondMembers, catalog, snapshots.concreteDefinitions(second.taskRef()));
    ObjectNode response = r.response().toJson();
    String root = source ? "comparisons" : "linkResults";
    JsonNode responseScene = response.path(root).path(sceneKey);
    if (!responseScene.isObject()) throw invalidEndpointProof("response scene");
    String prefix = "/" + root + "/" + sceneKey.replace("~", "~0").replace("/", "~1") + "/bindings/";
    List<OntologyRecordRef> relations = r.validReferences().stream().filter(ref -> "relations".equals(ref.category())
        && ref.path().startsWith(prefix) && ref.path().substring(prefix.length()).matches("(?:0|[1-9][0-9]*)/relation"))
        .sorted(Comparator.comparing(OntologyRecordRef::path)).toList();
    ObjectNode available = input.putObject("availableBindings");
    ObjectNode corroborated = JSON.objectNode();
    LinkedHashMap<OntologyRecordRef, String> entities = new LinkedHashMap<>();
    for (OntologyRecordRef relation : relations) {
      JsonNode binding = response.at(relation.path().substring(0, relation.path().length() - "/relation".length()));
      String a = binding.path(source ? "sourceEntityKey" : "leftEntityKey").asText();
      String b = binding.path(source ? "currentEntityKey" : "rightEntityKey").asText();
      if (!firstMembers.has(a) || !secondMembers.has(b)) throw invalidEndpointProof("binding alias");
      if (source && !"YES".equals(responseScene.path("sourceMatches").path(a).path("matchesSelectedSource").asText()))
        throw invalidEndpointProof("source match");
      if (!source && !"HAS_BINDINGS".equals(responseScene.path("state").asText())) throw invalidEndpointProof("link state");
      OntologyRecordRef aRef = endpointRef(firstMembers.get(a)); OntologyRecordRef bRef = endpointRef(secondMembers.get(b));
      ObjectNode referenceMap = proof.sourceMap();
      boolean corroborating = referenceMap != null && OntologyUseResponse.referenceV3CorroborationPolicy(referenceMap, rTask);
      if (corroborating && (!OntologyUseResponse.referenceV3Checks(response, referenceMap, rTask, scene,
              responseScene, a, b, source)
          || !corroborationSnapshotMatches(snapshots, referenceMap, aRef)
          || !corroborationSnapshotMatches(snapshots, referenceMap, bRef)
          || (source && !corroborationSnapshotMatches(snapshots, referenceMap, observation)))) continue;
      JsonNode body = binding.path("relation");
      Set<OntologyRecordRef> actual = new LinkedHashSet<>();
      if (proof.resolution() != null) {
        actual.add(proof.resolution().fromEntityRef(relation.path()));
        actual.add(proof.resolution().toEntityRef(relation.path()));
      } else {
        actual.add(endpointRef(body.get("fromEntityRef")));
        actual.add(endpointRef(body.get("toEntityRef")));
      }
      Set<OntologyRecordRef> selected = new LinkedHashSet<>(); selected.add(aRef); selected.add(bRef);
      if (!actual.equals(selected)) throw invalidEndpointProof("relation endpoints");
      ObjectNode entry = available.putObject("binding-" + (available.size() + 1)); entry.set("relationRef", relation.toJson());
      ObjectNode owners = entry.putObject("owners"); owners.set(source ? "SOURCE" : "LEFT", aRef.toJson()); owners.set(source ? "CURRENT" : "RIGHT", bRef.toJson());
      if (corroborating) {
        ObjectNode row = corroborated.putObject(relation.path());
        row.put("schemaVersion", "ontology-reference-binding-corroboration-v1");
        row.put("sceneKey", sceneKey); row.set("relationRef", relation.toJson());
        row.put("firstAlias", a); row.put("secondAlias", b);
        if (source) row.set("selectedSource", observation.toJson());
        ArrayNode priorProofs = row.putArray("priorProofs");
        addCorroborationPriorProof(priorProofs, snapshots, aRef);
        addCorroborationPriorProof(priorProofs, snapshots, bRef);
        if (source) addCorroborationPriorProof(priorProofs, snapshots, observation);
        ArrayNode qualification = row.putArray("qualifications");
        for (JsonNode prior : referenceMap.path("referencePriorCorroboration").path("eligibleRecords"))
          if (prior.path("ref").equals(aRef.toJson()) || prior.path("ref").equals(bRef.toJson())
              || (source && prior.path("ref").equals(observation.toJson()))) qualification.add(prior.deepCopy());
        row.set("owners", owners.deepCopy()); row.put("referenceResponseFingerprint", proof.responseFingerprint());
        row.put("referenceSourceMapSha256", proof.sourceMapSha256());
        row.set("firstCheck", response.path("entityChecks").path(a).deepCopy());
        row.set("secondCheck", response.path("entityChecks").path(b).deepCopy());
        if (source) row.set("sourceMatch", responseScene.path("sourceMatches").path(a).deepCopy());
        ObjectNode units = row.putObject("units");
        for (JsonNode check : List.of(row.path("firstCheck"), row.path("secondCheck"), row.path("sourceMatch")))
          for (JsonNode evidence : check.path("evidence")) {
            String unitKey = evidence.path("unitKey").asText();
            units.set(unitKey, referenceMap.path("issuedEvidenceUnits").path(unitKey).deepCopy());
          }
      }
      entities.putIfAbsent(aRef, "entity-" + (entities.size() + 1)); entities.putIfAbsent(bRef, "entity-" + (entities.size() + 1));
    }
    input.set("taskPrerequisites", snapshots.toJson()); input.set("validReferenceCatalog", snapshots.validReferencesJson());
    input.set("entityCatalog", catalogJson(entities));
    Set<OntologyRecordRef> selectedEndpoints = new LinkedHashSet<>(entities.keySet());
    if (source) selectedEndpoints.add(observation);
    snapshots.pendingReadingCandidates.keySet().retainAll(selectedEndpoints);
    sourceMap.set("availableBindings", available.deepCopy()); sourceMap.set("useFirstEntityCatalog", catalogJson(entities));
    if (!corroborated.isEmpty()) sourceMap.set("useFirstBindingCorroborations", corroborated);
    if (proof.resolution() != null)
      sourceMap.putObject("useFirstReferenceResolutions").set(rTask, proof.resolution().toJson());
    ObjectNode origin = sourceMap.putObject("useFirstReferenceOrigins").putObject(rTask);
    origin.put("sourceKey", proof.sourceKey()); origin.put("inputFingerprint", proof.inputFingerprint());
    origin.put("responseFingerprint", proof.responseFingerprint()); origin.put("sourceMapSha256", proof.sourceMapSha256());
  }

  private static void addCorroborationPriorProof(ArrayNode proofs, SnapshotIndex snapshots, OntologyRecordRef ref) {
    OntologyUsePrerequisites.Snapshot snapshot = snapshots.byTaskRef.get(ref.taskRef());
    ObjectNode row = proofs.addObject(); row.set("ref", ref.toJson());
    row.put("responseFingerprint", OntologyUseJobOutcome.sha(snapshot.response().canonicalJson().copyToByteArray()));
    row.put("diagnosticsSha256", OntologyUseJobOutcome.sha(
        new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(snapshot.diagnostics()).copyToByteArray()));
    row.put("priorValid", snapshot.validReferences().contains(ref));
  }

  private static boolean corroborationSnapshotMatches(SnapshotIndex snapshots, ObjectNode referenceMap,
      OntologyRecordRef ref) {
    if (ref == null) return false;
    OntologyUsePrerequisites.Snapshot snapshot = snapshots.byTaskRef.get(ref.taskRef());
    if (snapshot == null || snapshot.kind() != OntologyUseKind.LOCAL) return false;
    ArrayNode identity = JSON.arrayNode(); addCorroborationSnapshotIdentity(identity, snapshot);
    boolean bound = false;
    for (JsonNode row : referenceMap.path("referencePriorCorroboration").path("snapshotIdentities"))
      if (row.equals(identity.get(0))) bound = true;
    if (!bound) return false;
    if (snapshot.validReferences().contains(ref)) return true;
    if (!corroborationEligible(snapshot, ref, referenceMap.path("referencePriorCorroboration").path("schemaVersion").asText())) return false;
    String responseSha = OntologyUseJobOutcome.sha(snapshot.response().canonicalJson().copyToByteArray());
    String diagnosticsSha = OntologyUseJobOutcome.sha(
        new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(snapshot.diagnostics()).copyToByteArray());
    for (JsonNode row : referenceMap.path("referencePriorCorroboration").path("eligibleRecords"))
      if (ref.toJson().equals(row.path("ref")) && responseSha.equals(row.path("responseFingerprint").asText())
          && diagnosticsSha.equals(row.path("diagnosticsSha256").asText())) return true;
    return false;
  }

  private static IllegalArgumentException invalidEndpointProof(String detail) {
    return new IllegalArgumentException("REFERENCE_ENDPOINT_PROOF_INVALID: " + detail);
  }

  private static OntologyRecordRef endpointRef(JsonNode value) {
    if (!(value instanceof ObjectNode)) throw invalidEndpointProof("record reference");
    try { return new OntologyRecordRef(value.path("taskRef").asText(), value.path("category").asText(), value.path("path").asText()); }
    catch (IllegalArgumentException error) { throw invalidEndpointProof("record reference"); }
  }

  private static void verifyMembers(ObjectNode members, ObjectNode catalog, List<OntologyRecordRef> expected) {
    Set<OntologyRecordRef> actual = new LinkedHashSet<>();
    for (Map.Entry<String, JsonNode> entry : iterable(members)) {
      if (!entry.getValue().equals(catalog.get(entry.getKey())) || !actual.add(endpointRef(entry.getValue())))
        throw invalidEndpointProof("catalog projection");
    }
    if (!actual.equals(new LinkedHashSet<>(expected))) throw invalidEndpointProof("concrete LOCAL definitions");
  }

  private static void assembleBinding(
      ObjectNode input,
      UseTaskManifest.Task task,
      ObjectNode recipe,
      SnapshotIndex snapshots,
      OntologyUseMaterials materials) {
    input.set("taskPrerequisites", snapshots.toJson());
    input.set("validReferenceCatalog", snapshots.validReferencesJson());
    String variant = requiredText(recipe, "kindVariant", "BUSINESS_BINDING recipe");
    ObjectNode context = input.putObject("contextKey");
    context.put("kindVariant", variant);
    context.put("referenceTask", requiredText(recipe, "referenceTaskRef", "BUSINESS_BINDING recipe"));
    LinkedHashMap<OntologyRecordRef, String> catalog = new LinkedHashMap<>();
    if ("SOURCE_SELECTION".equals(variant)) {
      String candidateUse = requiredText(recipe, "candidateUseRef", "BUSINESS_BINDING recipe");
      String candidateKey = requiredText(recipe, "candidateKey", "BUSINESS_BINDING recipe");
      UseTaskManifest.Task reference =
          snapshots.manifest.task(requiredText(recipe, "referenceTaskRef", "BUSINESS_BINDING recipe"));
      String ownerUse = soleText(reference.recipeMetadata().path("currentOwnerUseRefs"), "SOURCE_OWNER_NOT_AVAILABLE");
      Map<String, UseTaskManifest.Task> localByUse = snapshots.localByUse();
      UseTaskManifest.Task candidate = requiredLocal(localByUse, candidateUse, "CANDIDATE_LOCAL_NOT_AVAILABLE");
      catalog.put(snapshots.uniqueCurrent(candidate.taskRef()), "entity-1");
      UseTaskManifest.Task owner = requiredLocal(localByUse, ownerUse, "SOURCE_OWNER_NOT_AVAILABLE");
      catalog.putIfAbsent(
          snapshots.uniqueCurrent(owner.taskRef()), "entity-" + (catalog.size() + 1));
      context.put("comparisonKey", comparisonSlot(reference.recipeMetadata(), candidateKey));
    } else if ("GENERAL_LINK".equals(variant)) {
      UseTaskManifest.Task reference =
          snapshots.manifest.task(requiredText(recipe, "referenceTaskRef", "BUSINESS_BINDING recipe"));
      GeneralLinkPair fixedPair =
          generalLinkPair(reference, reference.recipeMetadata(), snapshots, materials);
      requireMatchingGeneralLinkBinding(task, recipe, fixedPair, snapshots);
      context.put("pairKey", fixedPair.pairKey());
      catalog.put(snapshots.uniqueCurrent(fixedPair.leftTask().taskRef()), "entity-1");
      catalog.putIfAbsent(
          snapshots.uniqueCurrent(fixedPair.rightTask().taskRef()), "entity-" + (catalog.size() + 1));
    } else {
      throw new IllegalArgumentException("UNSUPPORTED_BINDING_VARIANT: " + variant);
    }
    input.set("entityCatalog", catalogJson(catalog));
  }

  private static ObjectNode catalogJson(LinkedHashMap<OntologyRecordRef, String> catalog) {
    ObjectNode result = JSON.objectNode();
    for (Map.Entry<OntologyRecordRef, String> value : catalog.entrySet()) {
      result.set(value.getValue(), value.getKey().toJson());
    }
    return result;
  }

  /**
   * Saves only the finite use-first ownership projection needed by P10. It is deliberately kept
   * in the program-side map: the model already receives the closed R definition-pair directory,
   * while this projection lets fresh readers verify the exact L operands without retaining a
   * prepared packet or recursive prerequisite body.
   */
  private static void attachUseFirstCatalog(
      ObjectNode sourceMap,
      ObjectNode input,
      UseTaskManifest.Task task,
      SnapshotIndex snapshots,
      OntologyUseMaterials materials) {
    ObjectNode entityCatalog = requiredObject(input, "entityCatalog", "use-first input");
    sourceMap.set("useFirstEntityCatalog", entityCatalog.deepCopy());

    ObjectNode owners = JSON.objectNode();
    String variant = requiredText(requiredObject(input, "task", "use-first input"), "kindVariant", "use-first task");
    if ("SOURCE_SELECTION".equals(variant)) {
      if (task.kind() == OntologyUseKind.REFERENCE) {
        ObjectNode comparisons = requiredObject(input, "fixedComparisons", "SOURCE_SELECTION input");
        for (Map.Entry<String, JsonNode> entry : iterable(comparisons)) {
          ObjectNode comparison = asObject(entry.getValue(), "fixed comparison");
          ObjectNode fixed = owners.putObject(entry.getKey());
          owner(fixed, "SOURCE", requiredReference(comparison, "candidateCurrent", "fixed comparison"));
          owner(fixed, "CURRENT", requiredReference(comparison, "currentContext", "fixed comparison"));
        }
      } else {
        ObjectNode context = requiredObject(input, "contextKey", "BUSINESS_BINDING input");
        String key = requiredText(context, "comparisonKey", "BUSINESS_BINDING context");
        ObjectNode fixed = owners.putObject(key);
        BindingFixedOwners actual = bindingFixedOwners(task, snapshots, materials);
        if (!key.equals(actual.key())) throw new IllegalArgumentException("USE_FIRST_BINDING_KEY_MISMATCH");
        owner(fixed, "SOURCE", actual.first());
        owner(fixed, "CURRENT", actual.second());
      }
    } else if ("GENERAL_LINK".equals(variant)) {
      if (task.kind() == OntologyUseKind.REFERENCE) {
        ObjectNode pairs = requiredObject(input, "fixedLinkPairs", "GENERAL_LINK input");
        for (Map.Entry<String, JsonNode> entry : iterable(pairs)) {
          ObjectNode pair = asObject(entry.getValue(), "fixed link pair");
          ObjectNode fixed = owners.putObject(entry.getKey());
          owner(fixed, "LEFT", requiredReference(pair, "leftEntity", "fixed link pair"));
          owner(fixed, "RIGHT", requiredReference(pair, "rightEntity", "fixed link pair"));
        }
      } else {
        ObjectNode context = requiredObject(input, "contextKey", "BUSINESS_BINDING input");
        String key = requiredText(context, "pairKey", "BUSINESS_BINDING context");
        ObjectNode fixed = owners.putObject(key);
        BindingFixedOwners actual = bindingFixedOwners(task, snapshots, materials);
        if (!key.equals(actual.key())) throw new IllegalArgumentException("USE_FIRST_BINDING_KEY_MISMATCH");
        owner(fixed, "LEFT", actual.first());
        owner(fixed, "RIGHT", actual.second());
      }
    } else {
      throw new IllegalArgumentException("UNSUPPORTED_USE_FIRST_VARIANT: " + variant);
    }
    if (owners.isEmpty()) throw new IllegalArgumentException("USE_FIRST_FIXED_OWNER_MISSING");
    sourceMap.set("useFirstFixedOwners", owners);
    ObjectNode definitions =
        task.kind() == OntologyUseKind.REFERENCE
            ? requiredObject(input, "definitionPairs", "REFERENCE input")
            : JSON.objectNode();
    sourceMap.set("useFirstDefinitionPairs", definitions.deepCopy());
  }

  /**
   * Returns only the optional same-literal candidates for the two already-fixed operands of one
   * R comparison/pair. It never scans the wider prerequisite set, treats only whitespace as
   * ignorable, and never makes a business-type decision.
   */
  private static ObjectNode definitionPairs(ObjectNode fixedOperands, SnapshotIndex snapshots) {
    Map<String, DefinitionPair> pairs = new TreeMap<>();
    for (Map.Entry<String, JsonNode> entry : iterable(fixedOperands)) {
      ObjectNode operand = asObject(entry.getValue(), "fixed operand");
      OntologyRecordRef left =
          operand.has("candidateCurrent")
              ? requiredReference(operand, "candidateCurrent", "fixed comparison")
              : requiredReference(operand, "leftEntity", "fixed link pair");
      OntologyRecordRef right =
          operand.has("currentContext")
              ? requiredReference(operand, "currentContext", "fixed comparison")
              : requiredReference(operand, "rightEntity", "fixed link pair");
      if (left.equals(right)) continue;
      String leftName = snapshots.currentBusinessName(left);
      String rightName = snapshots.currentBusinessName(right);
      if (leftName == null || rightName == null || !normalizeWhitespace(leftName).equals(normalizeWhitespace(rightName))) {
        continue;
      }
      DefinitionPair pair = DefinitionPair.sorted(left, leftName, right, rightName);
      pairs.putIfAbsent(pair.addressKey(), pair);
    }
    ObjectNode result = JSON.objectNode();
    int number = 1;
    for (DefinitionPair pair : pairs.values()) {
      ObjectNode value = result.putObject("definition-" + number++);
      value.set("leftDefinition", pair.left().toJson());
      value.set("rightDefinition", pair.right().toJson());
      value.put("candidateBasis", "EXACT_NAME_LITERAL_NOT_PROOF");
      value.put("leftBusinessName", pair.leftBusinessName());
      value.put("rightBusinessName", pair.rightBusinessName());
    }
    return result;
  }

  private static void owner(ObjectNode target, String slot, OntologyRecordRef reference) {
    ObjectNode value = target.putObject(slot);
    value.put("ownerSlot", slot);
    value.set("recordRef", reference.toJson());
  }

  private static OntologyRecordRef requiredReference(ObjectNode parent, String field, String location) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ObjectNode reference)) {
      throw new IllegalArgumentException(location + " " + field + " must be a record reference");
    }
    return new OntologyRecordRef(
        requiredText(reference, "taskRef", location),
        requiredText(reference, "category", location),
        requiredText(reference, "path", location));
  }

  private static String normalizeWhitespace(String value) {
    return value.replaceAll("\\s+", "");
  }

  private static Iterable<Map.Entry<String, JsonNode>> iterable(ObjectNode values) {
    List<Map.Entry<String, JsonNode>> result = new ArrayList<>();
    values.fields().forEachRemaining(result::add);
    result.sort(Map.Entry.comparingByKey());
    return result;
  }

  private static BindingFixedOwners bindingFixedOwners(
      UseTaskManifest.Task task, SnapshotIndex snapshots, OntologyUseMaterials materials) {
    ObjectNode recipe = task.recipeMetadata();
    String variant = requiredText(recipe, "kindVariant", "BUSINESS_BINDING recipe");
    UseTaskManifest.Task reference =
        snapshots.manifest.task(requiredText(recipe, "referenceTaskRef", "BUSINESS_BINDING recipe"));
    if ("SOURCE_SELECTION".equals(variant)) {
      String candidateUse = requiredText(recipe, "candidateUseRef", "BUSINESS_BINDING recipe");
      String ownerUse =
          soleText(reference.recipeMetadata().path("currentOwnerUseRefs"), "SOURCE_OWNER_NOT_AVAILABLE");
      Map<String, UseTaskManifest.Task> locals = snapshots.localByUse();
      UseTaskManifest.Task candidate =
          requiredLocal(locals, candidateUse, "CANDIDATE_LOCAL_NOT_AVAILABLE");
      UseTaskManifest.Task owner = requiredLocal(locals, ownerUse, "SOURCE_OWNER_NOT_AVAILABLE");
      return new BindingFixedOwners(
          comparisonSlot(
              reference.recipeMetadata(), requiredText(recipe, "candidateKey", "BUSINESS_BINDING recipe")),
          snapshots.uniqueCurrent(candidate.taskRef()),
          snapshots.uniqueCurrent(owner.taskRef()));
    }
    if ("GENERAL_LINK".equals(variant)) {
      GeneralLinkPair pair =
          generalLinkPair(reference, reference.recipeMetadata(), snapshots, materials);
      requireMatchingGeneralLinkBinding(task, recipe, pair, snapshots);
      return new BindingFixedOwners(
          pair.pairKey(),
          snapshots.uniqueCurrent(pair.leftTask().taskRef()),
          snapshots.uniqueCurrent(pair.rightTask().taskRef()));
    }
    throw new IllegalArgumentException("UNSUPPORTED_BINDING_VARIANT: " + variant);
  }

  private static String comparisonSlot(ObjectNode referenceRecipe, String candidateKey) {
    int number = 1;
    for (JsonNode candidate : sortedByText(referenceRecipe.path("candidates"), "candidateKey")) {
      if (candidateKey.equals(candidate.path("candidateKey").asText())) return "comparison-" + number;
      number++;
    }
    throw new IllegalArgumentException("REFERENCE_COMPARISON_NOT_AVAILABLE: " + candidateKey);
  }

  private static GeneralLinkPair generalLinkPair(
      UseTaskManifest.Task task,
      ObjectNode recipe,
      SnapshotIndex snapshots,
      OntologyUseMaterials materials) {
    boolean hasFixedEndpoint =
        recipe.has("leftUseRef") || recipe.has("rightUseRef") || recipe.has("pairingClue");
    if (!hasFixedEndpoint) {
      return exactGeneralLinkPair(
          task, recipe, snapshots.localsByEntry(), "GENERAL_LINK_PAIR_AMBIGUOUS");
    }
    GeneralLinkPair pair = fixedGeneralLinkMembership(task, recipe, snapshots);
    ActualPageUse leftActual = actualPageUse(materials, pair.leftUse(), pair.leftTask().entryIds().get(0), pair.pagePath());
    ActualPageUse rightActual = actualPageUse(materials, pair.rightUse(), pair.rightTask().entryIds().get(0), pair.pagePath());
    requireFixedPageLocal(pair.leftTask(), leftActual);
    requireFixedPageLocal(pair.rightTask(), rightActual);
    return pair;
  }

  /** Checks frozen pair membership without asserting a physical page locator. */
  private static GeneralLinkPair fixedGeneralLinkMembership(
      UseTaskManifest.Task task, ObjectNode recipe, SnapshotIndex snapshots) {
    if (!recipe.has("leftUseRef") || !recipe.has("rightUseRef") || !recipe.has("pairingClue")) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: fixed endpoint recipe is incomplete");
    }
    if (task.entryIds().size() != 2) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: fixed pair must contain two entries");
    }
    String parentPairTaskRef = requiredText(recipe, "pairTaskRef", "GENERAL_LINK recipe");
    String leftUseRef = requiredText(recipe, "leftUseRef", "GENERAL_LINK recipe");
    String rightUseRef = requiredText(recipe, "rightUseRef", "GENERAL_LINK recipe");
    if (leftUseRef.equals(rightUseRef)) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: fixed endpoint uses must differ");
    }
    ObjectNode technical = requiredObject(recipe, "technicalCandidate", "GENERAL_LINK recipe");
    String leftEntryId = requiredText(technical, "leftEntryId", "GENERAL_LINK technical candidate");
    String rightEntryId = requiredText(technical, "rightEntryId", "GENERAL_LINK technical candidate");
    if (leftEntryId.equals(rightEntryId)
        || !new TreeSet<>(task.entryIds()).equals(new TreeSet<>(List.of(leftEntryId, rightEntryId)))) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: fixed endpoint entries do not match the task");
    }
    String expectedKey = OntologyUseTaskPlanner.generalLinkPairKey(parentPairTaskRef, leftUseRef, rightUseRef);
    if (!expectedKey.equals(requiredText(recipe, "pairKey", "GENERAL_LINK recipe"))) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: pairKey does not identify the fixed endpoints");
    }
    ObjectNode clue = requiredObject(recipe, "pairingClue", "GENERAL_LINK recipe");
    if (!new TreeSet<>(fieldNames(clue)).equals(new TreeSet<>(List.of("kind", "pagePath")))
        || !"EXACT_PAGE_PATH".equals(requiredText(clue, "kind", "GENERAL_LINK pairing clue"))) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: pairing clue must be one exact page path");
    }
    String pagePath = requiredText(clue, "pagePath", "GENERAL_LINK pairing clue");
    Map<String, UseTaskManifest.Task> locals = snapshots.localByUse();
    UseTaskManifest.Task leftTask = requiredLocal(locals, leftUseRef, "LEFT_LOCAL_NOT_AVAILABLE");
    UseTaskManifest.Task rightTask = requiredLocal(locals, rightUseRef, "RIGHT_LOCAL_NOT_AVAILABLE");
    requireFixedPageLocal(leftTask, leftUseRef, leftEntryId);
    requireFixedPageLocal(rightTask, rightUseRef, rightEntryId);
    if (task.useRefs().size() != 2
        || !new TreeSet<>(task.useRefs()).equals(new TreeSet<>(List.of(leftUseRef, rightUseRef)))) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: task use refs do not equal the frozen endpoints");
    }
    Set<String> expectedDependencies = Set.of(leftTask.taskRef(), rightTask.taskRef());
    if (task.dependencyTaskRefs().size() != 2
        || !new TreeSet<>(task.dependencyTaskRefs()).equals(new TreeSet<>(expectedDependencies))) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: reference task must depend on exactly its two LOCAL endpoints");
    }
    return new GeneralLinkPair(
        parentPairTaskRef,
        expectedKey,
        leftUseRef,
        leftTask,
        rightUseRef,
        rightTask,
        pagePath,
        true);
  }

  /** Finite root-membership proof only; callers still authenticate source, material and manifest. */
  public static boolean isAuthenticAmbiguousSourceOwnerReference(
      UseTaskManifest manifest, UseTaskManifest.Task task) {
    if (manifest == null || task == null || task.kind() != OntologyUseKind.REFERENCE
        || task.entryIds().size() != 1) return false;
    try {
      UseTaskManifest.Task declared = manifest.task(task.taskRef());
      if (declared != task && (declared.kind() != task.kind()
          || !declared.entryIds().equals(task.entryIds()) || !declared.useRefs().equals(task.useRefs())
          || !declared.dependencyTaskRefs().equals(task.dependencyTaskRefs())
          || !declared.recipe().equals(task.recipe()))) return false;
      ObjectNode recipe = task.recipeMetadata();
      JsonNode owners = recipe.path("currentOwnerUseRefs");
      if (!"SOURCE_SELECTION".equals(recipe.path("kindVariant").asText())
          || !owners.isArray() || owners.size() < 2 || !recipe.path("candidates").isArray()) return false;
      String previous = null;
      for (JsonNode value : owners) {
        if (!value.isTextual() || value.textValue().isBlank()
            || previous != null && previous.compareTo(value.textValue()) >= 0
            || !task.useRefs().contains(value.textValue())) return false;
        String owner = value.textValue();
        int matches = 0;
        for (String dependency : task.dependencyTaskRefs()) {
          UseTaskManifest.Task local = manifest.task(dependency);
          JsonNode use = local.recipeMetadata().path("currentUseRef");
          if (local.kind() != OntologyUseKind.LOCAL || !use.isTextual()
              || !owner.equals(use.textValue())) continue;
          if (!local.entryIds().equals(task.entryIds())
              || !local.useRefs().equals(List.of(owner))) return false;
          matches++;
        }
        if (matches != 1) return false;
        previous = owner;
      }
      return true;
    } catch (IllegalArgumentException invalid) {
      return false;
    }
  }

  /**
   * Verifies the saved-manifest portion of a single-sided GENERAL_LINK residual without reopening
   * source material. Callers that have material must use the overload below.
   */
  public static boolean isAuthenticSingleSidedGeneralLinkResidual(
      UseTaskManifest manifest, UseTaskManifest.Task task) {
    if (manifest == null || task == null) return false;
    try {
      ResidualGeneralLinkMembership membership =
          residualGeneralLinkMembership(manifest, task, task.recipeMetadata());
      return membership != null && membership.singleSided();
    } catch (IllegalArgumentException invalid) {
      return false;
    }
  }

  /**
   * Verifies a saved single-sided GENERAL_LINK residual against its frozen material as well as
   * the manifest. It is deliberately read-only and never assembles a request or a pair.
   */
  public static boolean isAuthenticSingleSidedGeneralLinkResidual(
      UseTaskManifest manifest, UseTaskManifest.Task task, OntologyUseMaterials materials) {
    if (manifest == null || task == null || materials == null) return false;
    try {
      if (!manifest.sourceKey().equals(materials.sourceKey())
          || !manifest.materialFingerprint().equals(OntologyUseTaskPlanner.materialFingerprint(materials))) {
        return false;
      }
      ResidualGeneralLink residual = residualGeneralLink(manifest, task, task.recipeMetadata(), materials);
      return residual != null && residual.singleSided();
    } catch (IllegalArgumentException invalid) {
      return false;
    }
  }

  private static ResidualGeneralLink residualGeneralLink(
      UseTaskManifest manifest,
      UseTaskManifest.Task task,
      ObjectNode recipe,
      OntologyUseMaterials materials) {
    ResidualGeneralLinkMembership membership =
        residualGeneralLinkMembership(manifest, task, recipe);
    if (membership == null) return null;
    List<ResidualEndpoint> left = residualEndpoints(membership.left(), materials);
    List<ResidualEndpoint> right = residualEndpoints(membership.right(), materials);
    return new ResidualGeneralLink(
        membership.parentPairTaskRef(), membership.technicalCandidate(), left, right);
  }

  private static ResidualGeneralLinkMembership residualGeneralLinkMembership(
      UseTaskManifest manifest, UseTaskManifest.Task task, ObjectNode recipe) {
    requireManifestTask(manifest, task);
    boolean hasLeft = recipe.has("unpairedLeftUseRefs");
    boolean hasRight = recipe.has("unpairedRightUseRefs");
    if (!hasLeft && !hasRight) return null;
    if (!hasLeft
        || !hasRight
        || task.kind() != OntologyUseKind.REFERENCE
        || !"GENERAL_LINK".equals(recipe.path("kindVariant").asText())) {
      throw residualMembershipInvalid("residual endpoint arrays are limited to one GENERAL_LINK REFERENCE task");
    }
    if (hasFixedResidualEndpoint(recipe.get("leftUseRef"))
        || hasFixedResidualEndpoint(recipe.get("rightUseRef"))
        || (recipe.has("pairingClue") && !recipe.path("pairingClue").isNull())) {
      throw residualMembershipInvalid("residual endpoints cannot also declare an exact fixed pair");
    }
    List<String> leftUses = residualUseRefs(recipe, "unpairedLeftUseRefs");
    List<String> rightUses = residualUseRefs(recipe, "unpairedRightUseRefs");
    if (leftUses.isEmpty() && rightUses.isEmpty()) {
      throw residualMembershipInvalid("residual endpoint arrays cannot both be empty");
    }
    Set<String> allUses = new TreeSet<>();
    allUses.addAll(leftUses);
    int leftAndRightSize = allUses.size();
    allUses.addAll(rightUses);
    if (allUses.size() != leftAndRightSize + rightUses.size()) {
      throw residualMembershipInvalid("residual endpoint arrays must not overlap");
    }
    if (!exactDistinctValues(task.useRefs()).equals(allUses)) {
      throw residualMembershipInvalid("residual endpoint arrays do not equal task use refs");
    }

    ObjectNode technical = residualObject(recipe, "technicalCandidate", "technical candidate is required");
    String leftEntryId = residualText(technical, "leftEntryId", "left entry is required");
    String rightEntryId = residualText(technical, "rightEntryId", "right entry is required");
    if (leftEntryId.equals(rightEntryId)
        || task.entryIds().size() != 2
        || !exactDistinctValues(task.entryIds()).equals(Set.of(leftEntryId, rightEntryId))) {
      throw residualMembershipInvalid("technical candidate entries do not equal task entries");
    }
    Map<String, UseTaskManifest.Task> locals = residualLocals(manifest, task);
    List<ResidualEndpoint> left = residualLocalEndpoints(leftUses, leftEntryId, locals);
    List<ResidualEndpoint> right = residualLocalEndpoints(rightUses, rightEntryId, locals);
    Set<String> dependencies = new TreeSet<>();
    for (ResidualEndpoint endpoint : left) dependencies.add(endpoint.local().taskRef());
    for (ResidualEndpoint endpoint : right) dependencies.add(endpoint.local().taskRef());
    if (!exactDistinctValues(task.dependencyTaskRefs()).equals(dependencies)) {
      throw residualMembershipInvalid("residual LOCAL dependencies do not exactly match endpoint uses");
    }
    requireExactResidualGap(recipe, "unpairedLeftUseRefs", "unpairedRightUseRefs");
    return new ResidualGeneralLinkMembership(
        residualText(recipe, "pairTaskRef", "parent pair task is required"),
        technical.deepCopy(),
        left,
        right);
  }

  private static List<String> residualUseRefs(ObjectNode recipe, String field) {
    JsonNode value = recipe.get(field);
    if (!(value instanceof ArrayNode values)) {
      throw residualMembershipInvalid(field + " must be an array");
    }
    Set<String> refs = new TreeSet<>();
    for (JsonNode item : values) {
      if (!item.isTextual() || item.textValue().isBlank() || !refs.add(item.textValue())) {
        throw residualMembershipInvalid(field + " must contain distinct nonblank use refs");
      }
    }
    return List.copyOf(refs);
  }

  private static Map<String, UseTaskManifest.Task> residualLocals(
      UseTaskManifest manifest, UseTaskManifest.Task task) {
    Map<String, UseTaskManifest.Task> locals = new TreeMap<>();
    for (String dependencyRef : task.dependencyTaskRefs()) {
      UseTaskManifest.Task dependency;
      try {
        dependency = manifest.task(dependencyRef);
      } catch (IllegalArgumentException exception) {
        throw residualMembershipInvalid("residual LOCAL dependency is absent from the manifest");
      }
      String useRef = dependency.recipeMetadata().path("currentUseRef").asText();
      if (dependency.kind() != OntologyUseKind.LOCAL
          || useRef.isBlank()
          || locals.put(useRef, dependency) != null) {
        throw residualMembershipInvalid("residual dependencies must be distinct LOCAL endpoint tasks");
      }
    }
    return locals;
  }

  private static List<ResidualEndpoint> residualLocalEndpoints(
      List<String> useRefs,
      String expectedEntryId,
      Map<String, UseTaskManifest.Task> locals) {
    List<ResidualEndpoint> result = new ArrayList<>();
    for (String useRef : useRefs) {
      UseTaskManifest.Task local = locals.get(useRef);
      String role = local == null ? "" : local.recipeMetadata().path("rootRole").asText();
      if (!"PAGE_OPERATION".equals(role) && !"BACKEND_OPERATION".equals(role)) {
        throw residualMembershipInvalid("residual use has an unsupported role: " + useRef);
      }
      if (local == null
          || local.entryIds().size() != 1
          || !expectedEntryId.equals(local.entryIds().get(0))
          || !useRef.equals(local.recipeMetadata().path("currentUseRef").asText())
          || !role.equals(local.recipeMetadata().path("rootRole").asText())) {
        throw residualMembershipInvalid("residual use does not match its frozen LOCAL endpoint: " + useRef);
      }
      result.add(new ResidualEndpoint(useRef, local));
    }
    return List.copyOf(result);
  }

  private static List<ResidualEndpoint> residualEndpoints(
      List<ResidualEndpoint> endpoints, OntologyUseMaterials materials) {
    for (ResidualEndpoint endpoint : endpoints) {
      ObjectNode use = materials.use(endpoint.useRef());
      if (use == null) {
        throw residualMembershipInvalid("residual use is absent from frozen materials: " + endpoint.useRef());
      }
      String role = use.path("role").asText();
      String expectedEntryId = endpoint.local().entryIds().get(0);
      String actualEntryId;
      try {
        actualEntryId = materials.useEntryId(endpoint.useRef());
      } catch (IllegalArgumentException exception) {
        throw residualMembershipInvalid("residual use has no frozen entry owner: " + endpoint.useRef());
      }
      if ((!"PAGE_OPERATION".equals(role) && !"BACKEND_OPERATION".equals(role))
          || !expectedEntryId.equals(actualEntryId)
          || !role.equals(endpoint.local().recipeMetadata().path("rootRole").asText())) {
        throw residualMembershipInvalid(
            "residual use does not match its frozen LOCAL endpoint: " + endpoint.useRef());
      }
    }
    return endpoints;
  }

  private static void requireManifestTask(UseTaskManifest manifest, UseTaskManifest.Task task) {
    try {
      if (!manifest.task(task.taskRef()).equals(task)) {
        throw residualMembershipInvalid("task is not the frozen manifest task");
      }
    } catch (IllegalArgumentException invalid) {
      throw residualMembershipInvalid("task is not the frozen manifest task");
    }
  }

  private static void requireExactResidualGap(
      ObjectNode recipe, String leftField, String rightField) {
    JsonNode gaps = recipe.get("gaps");
    if (!(gaps instanceof ArrayNode values)) {
      throw residualMembershipInvalid("residual endpoints require the frozen UNRESOLVED_USE_PAIR gap");
    }
    int matches = 0;
    for (JsonNode gap : values) {
      if (!(gap instanceof ObjectNode object)) continue;
      boolean unresolved = "UNRESOLVED_USE_PAIR".equals(object.path("code").asText())
          || "UNRESOLVED_USE_PAIR".equals(object.path("preparationImpact").asText());
      if (!unresolved) continue;
      if (!fieldNames(object).equals(Set.of("code", "detail", "leftUseRefs", "rightUseRefs"))
          || !"UNRESOLVED_USE_PAIR".equals(object.path("code").asText())
          || !"No exact PAGE_OPERATION use pair is available for the selected technical pair."
              .equals(object.path("detail").asText())
          || !object.path("leftUseRefs").equals(recipe.path(leftField))
          || !object.path("rightUseRefs").equals(recipe.path(rightField))) {
        throw residualMembershipInvalid("UNRESOLVED_USE_PAIR gap is not the frozen Planner gap");
      }
      matches++;
    }
    if (matches != 1) {
      throw residualMembershipInvalid("residual endpoints require exactly one frozen UNRESOLVED_USE_PAIR gap");
    }
  }

  private static boolean hasFixedResidualEndpoint(JsonNode value) {
    return value != null && (!value.isTextual() || !value.textValue().isEmpty());
  }

  private static ObjectNode residualObject(ObjectNode parent, String field, String detail) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ObjectNode object)) throw residualMembershipInvalid(detail);
    return object;
  }

  private static String residualText(ObjectNode parent, String field, String detail) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw residualMembershipInvalid(detail);
    }
    return value.textValue();
  }

  private static Set<String> exactDistinctValues(Collection<String> values) {
    Set<String> result = new TreeSet<>();
    for (String value : values) {
      if (value == null || value.isBlank() || !result.add(value)) {
        throw residualMembershipInvalid("task endpoint identities must be distinct nonblank values");
      }
    }
    return result;
  }

  private static IllegalArgumentException residualMembershipInvalid(String detail) {
    return new IllegalArgumentException("GENERAL_LINK_RESIDUAL_MEMBERSHIP_INVALID: " + detail);
  }

  private static ActualPageUse actualPageUse(
      OntologyUseMaterials materials, String useRef, String expectedEntryId, String expectedPagePath) {
    ObjectNode use = materials.use(useRef);
    if (use == null
        || !"PAGE_OPERATION".equals(use.path("role").asText())
        || !expectedPagePath.equals(requiredText(use, "pagePath", "PAGE_OPERATION use"))) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: endpoint is not the recorded PAGE_OPERATION");
    }
    String actualEntryId = materials.useEntryId(useRef);
    if (!expectedEntryId.equals(actualEntryId)) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: endpoint belongs to another entry");
    }
    String sourceSha256 = use.path("sourceSha256").isTextual() ? use.path("sourceSha256").textValue() : "";
    for (ObjectNode unit : materials.sourceUnitsForUse(useRef)) {
      if (!textArrayContains(unit.path("useRefs"), useRef)
          || !expectedEntryId.equals(materials.sourceUnitEntryId(requiredText(unit, "unitRef", "P02 source unit")))) {
        continue;
      }
      ObjectNode locator = materials.sourceLocator(requiredText(unit, "unitRef", "P02 source unit"));
      if (locator != null
          && expectedPagePath.equals(locator.path("path").asText())
          && !locator.path("sha256").asText().isBlank()
          && (sourceSha256.isBlank() || sourceSha256.equals(locator.path("sha256").asText()))) {
        return new ActualPageUse(useRef, expectedEntryId, expectedPagePath);
      }
    }
    throw new IllegalArgumentException(
        "GENERAL_LINK_FIXED_ENDPOINT_INVALID: endpoint has no matching frozen source locator");
  }

  private static void requireFixedPageLocal(UseTaskManifest.Task local, ActualPageUse endpoint) {
    requireFixedPageLocal(local, endpoint.useRef(), endpoint.entryId());
  }

  private static void requireFixedPageLocal(UseTaskManifest.Task local, String useRef, String entryId) {
    if (local.kind() != OntologyUseKind.LOCAL
        || local.entryIds().size() != 1
        || !entryId.equals(local.entryIds().get(0))
        || !useRef.equals(requiredText(local.recipeMetadata(), "currentUseRef", "LOCAL recipe"))
        || !"PAGE_OPERATION".equals(local.recipeMetadata().path("rootRole").asText())) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: LOCAL prerequisite does not own the frozen page use");
    }
  }

  private static void requireMatchingGeneralLinkBinding(
      UseTaskManifest.Task task,
      ObjectNode recipe,
      GeneralLinkPair pair,
      SnapshotIndex snapshots) {
    if (!pair.fixedEndpoints()) return;
    if (!pair.parentPairTaskRef().equals(requiredText(recipe, "pairTaskRef", "GENERAL_LINK binding recipe"))
        || !pair.pairKey().equals(requiredText(recipe, "pairKey", "GENERAL_LINK binding recipe"))
        || !pair.leftUse().equals(requiredText(recipe, "leftUseRef", "GENERAL_LINK binding recipe"))
        || !pair.rightUse().equals(requiredText(recipe, "rightUseRef", "GENERAL_LINK binding recipe"))
        || !exactPagePathClue(pair.pagePath()).equals(
            requiredObject(recipe, "pairingClue", "GENERAL_LINK binding recipe"))) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: BUSINESS_BINDING does not repeat its REFERENCE endpoints");
    }
    if (!new TreeSet<>(task.useRefs()).equals(new TreeSet<>(List.of(pair.leftUse(), pair.rightUse())))) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: BUSINESS_BINDING use refs do not equal its fixed endpoints");
    }
    Map<String, UseTaskManifest.Task> locals = snapshots.localByUse();
    UseTaskManifest.Task left = requiredLocal(locals, pair.leftUse(), "LEFT_LOCAL_NOT_AVAILABLE");
    UseTaskManifest.Task right = requiredLocal(locals, pair.rightUse(), "RIGHT_LOCAL_NOT_AVAILABLE");
    if (!new TreeSet<>(task.entryIds())
        .equals(new TreeSet<>(List.of(left.entryIds().get(0), right.entryIds().get(0))))) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: BUSINESS_BINDING entries do not match its fixed endpoints");
    }
    Set<String> expectedDependencies = new TreeSet<>();
    expectedDependencies.add(left.taskRef());
    expectedDependencies.add(right.taskRef());
    expectedDependencies.add(requiredText(recipe, "referenceTaskRef", "GENERAL_LINK binding recipe"));
    Set<String> declaredComputations = new TreeSet<>();
    for (JsonNode value : requiredArray(recipe, "computationTaskRefs", "GENERAL_LINK binding recipe")) {
      if (!value.isTextual() || value.textValue().isBlank()) {
        throw new IllegalArgumentException(
            "GENERAL_LINK_FIXED_ENDPOINT_INVALID: computation task reference is invalid");
      }
      UseTaskManifest.Task computation = snapshots.manifest.task(value.textValue());
      if (computation.kind() != OntologyUseKind.COMPUTATION) {
        throw new IllegalArgumentException(
            "GENERAL_LINK_FIXED_ENDPOINT_INVALID: non-computation dependency was declared as computation");
      }
      if (!declaredComputations.add(value.textValue())) {
        throw new IllegalArgumentException(
            "GENERAL_LINK_FIXED_ENDPOINT_INVALID: duplicate computation dependency was declared");
      }
      expectedDependencies.add(value.textValue());
    }
    if (!new TreeSet<>(task.dependencyTaskRefs()).equals(expectedDependencies)) {
      throw new IllegalArgumentException(
          "GENERAL_LINK_FIXED_ENDPOINT_INVALID: BUSINESS_BINDING dependencies are not the fixed L/R/C/R closure");
    }
  }

  private static GeneralLinkPair exactGeneralLinkPair(
      UseTaskManifest.Task task,
      ObjectNode recipe,
      Map<String, List<UseTaskManifest.Task>> localByEntry,
      String error) {
    if (task.entryIds().size() != 2) {
      throw new IllegalArgumentException("GENERAL_LINK_SCOPE_INVALID: fixed pair must contain two entries");
    }
    List<UseTaskManifest.Task> leftTasks =
        requiredLocals(localByEntry, task.entryIds().get(0), "LEFT_LOCAL_NOT_AVAILABLE");
    List<UseTaskManifest.Task> rightTasks =
        requiredLocals(localByEntry, task.entryIds().get(1), "RIGHT_LOCAL_NOT_AVAILABLE");
    List<UseTaskManifest.Task> leftTechnicalTasks = technicalLocalTasks(leftTasks);
    List<UseTaskManifest.Task> rightTechnicalTasks = technicalLocalTasks(rightTasks);
    if (leftTechnicalTasks.size() != 1 || rightTechnicalTasks.size() != 1) {
      throw new IllegalArgumentException(error + ": a fixed pair requires exactly one local use per side");
    }
    UseTaskManifest.Task leftTask = leftTechnicalTasks.get(0);
    UseTaskManifest.Task rightTask = rightTechnicalTasks.get(0);
    return new GeneralLinkPair(
        requiredText(recipe, "pairTaskRef", "GENERAL_LINK recipe"),
        requiredText(recipe, "pairKey", "GENERAL_LINK recipe"),
        soleTaskUseRef(leftTask, error),
        leftTask,
        soleTaskUseRef(rightTask, error),
        rightTask,
        "",
        false);
  }

  private static List<UseTaskManifest.Task> technicalLocalTasks(
      List<UseTaskManifest.Task> candidates) {
    return candidates.stream()
        .filter(task -> "BACKEND_OPERATION".equals(task.recipeMetadata().path("rootRole").asText()))
        .toList();
  }

  private static String soleTaskUseRef(UseTaskManifest.Task task, String error) {
    if (task.useRefs().size() != 1) {
      throw new IllegalArgumentException(error + ": local task must have exactly one root use");
    }
    return task.useRefs().get(0);
  }

  private static UseTaskManifest.Task requiredLocal(
      Map<String, UseTaskManifest.Task> locals, String key, String error) {
    UseTaskManifest.Task task = locals.get(key);
    if (task == null) throw new IllegalArgumentException(error + ": " + key);
    return task;
  }

  private static List<UseTaskManifest.Task> requiredLocals(
      Map<String, List<UseTaskManifest.Task>> locals, String key, String error) {
    List<UseTaskManifest.Task> result = locals.get(key);
    if (result == null || result.isEmpty()) throw new IllegalArgumentException(error + ": " + key);
    return result;
  }

  private static ObjectNode requiredObject(ObjectNode parent, String field, String location) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException(location + " " + field + " must be an object");
    }
    return object;
  }

  private static ArrayNode requiredArray(ObjectNode parent, String field, String location) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ArrayNode array)) {
      throw new IllegalArgumentException(location + " " + field + " must be an array");
    }
    return array;
  }

  private static ObjectNode asObject(JsonNode value, String location) {
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException(location + " must be an object");
    }
    return object;
  }

  private static String requiredText(ObjectNode parent, String field, String location) {
    String value = parent.path(field).asText();
    if (value.isBlank()) throw new IllegalArgumentException(location + " " + field + " must be nonblank");
    return value;
  }

  private static String soleText(JsonNode values, String error) {
    if (!values.isArray() || values.size() != 1) throw new IllegalArgumentException(error);
    JsonNode value = values.get(0);
    if (!value.isTextual() || value.textValue().isBlank()) throw new IllegalArgumentException(error);
    return value.textValue();
  }

  private static Map<String, ObjectNode> rowsByKey(ObjectNode input, String field, String key) {
    JsonNode rows = input.get(field);
    if (!(rows instanceof ArrayNode array)) throw new IllegalArgumentException(field + " must be an array");
    Map<String, ObjectNode> result = new TreeMap<>();
    for (JsonNode value : array) {
      ObjectNode object = asObject(value, field + " row");
      String valueKey = requiredText(object, key, field + " row");
      if (result.put(valueKey, object) != null) {
        throw new IllegalArgumentException("duplicate " + key + " in " + field);
      }
    }
    return result;
  }

  private static List<JsonNode> sortedByText(JsonNode values, String field) {
    List<JsonNode> result = new ArrayList<>();
    if (!values.isArray()) return result;
    values.forEach(result::add);
    result.sort(Comparator.comparing(value -> value.path(field).asText()));
    return result;
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> result = new TreeSet<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static boolean textArrayContains(JsonNode values, String expected) {
    if (!values.isArray()) return false;
    for (JsonNode value : values) {
      if (value.isTextual() && expected.equals(value.textValue())) return true;
    }
    return false;
  }

  private static ObjectNode exactPagePathClue(String pagePath) {
    ObjectNode clue = JSON.objectNode();
    clue.put("kind", "EXACT_PAGE_PATH");
    clue.put("pagePath", pagePath);
    return clue;
  }

  private static Set<String> textValues(JsonNode values, String field) {
    Set<String> result = new TreeSet<>();
    if (!values.isArray()) return result;
    for (JsonNode value : values) addText(result, value.path(field).asText());
    return result;
  }

  private static void addTextValues(Collection<String> target, JsonNode values) {
    if (!values.isArray()) return;
    for (JsonNode value : values) addText(target, value.asText());
  }

  private static void addText(Collection<String> target, String value) {
    if (value != null && !value.isBlank()) target.add(value);
  }

  private static final class SnapshotIndex {
    private final UseTaskManifest manifest;
    private final UseTaskManifest.Task target;
    private final Map<String, OntologyUsePrerequisites.Snapshot> byTaskRef = new TreeMap<>();
    private final Map<String, String> bindingKeys = new TreeMap<>();
    private final Map<OntologyRecordRef, List<String>> pendingReadingCandidates =
        new TreeMap<>(
            Comparator.comparing(OntologyRecordRef::taskRef)
                .thenComparing(OntologyRecordRef::category)
                .thenComparing(OntologyRecordRef::path));

    SnapshotIndex(
        UseTaskManifest manifest,
        UseTaskManifest.Task target,
        List<OntologyUsePrerequisites.Snapshot> snapshots) {
      this.manifest = manifest;
      this.target = target;
      for (OntologyUsePrerequisites.Snapshot snapshot : snapshots) {
        byTaskRef.put(snapshot.taskRef(), snapshot);
      }
    }

    ArrayNode toJson() {
      ArrayNode result = JSON.arrayNode();
      for (OntologyUsePrerequisites.Snapshot snapshot : byTaskRef.values()) {
        ObjectNode value = result.addObject();
        value.put("taskRef", snapshot.taskRef());
        value.put("kind", snapshot.kind().name());
        value.set("response", snapshot.response().toJson());
        value.set("diagnostics", snapshot.diagnostics());
        ArrayNode references = value.putArray("validReferences");
        snapshot.validReferences().forEach(reference -> references.add(reference.toJson()));
      }
      return result;
    }

    ArrayNode validReferencesJson() {
      ArrayNode result = JSON.arrayNode();
      Set<OntologyRecordRef> values = new TreeSet<>(Comparator
          .comparing(OntologyRecordRef::taskRef)
          .thenComparing(OntologyRecordRef::category)
          .thenComparing(OntologyRecordRef::path));
      for (OntologyUsePrerequisites.Snapshot snapshot : byTaskRef.values()) {
        values.addAll(snapshot.validReferences());
      }
      values.forEach(value -> result.add(value.toJson()));
      return result;
    }

    ArrayNode pendingReadingCandidatesJson() {
      ArrayNode result = JSON.arrayNode();
      for (Map.Entry<OntologyRecordRef, List<String>> entry : pendingReadingCandidates.entrySet()) {
        ObjectNode candidate = result.addObject();
        candidate.set("ref", entry.getKey().toJson());
        candidate.put("state", "UNVERIFIED_PRIOR_CANDIDATE");
        ArrayNode diagnosticCodes = candidate.putArray("diagnosticCodes");
        entry.getValue().forEach(diagnosticCodes::add);
      }
      return result;
    }

    Map<String, UseTaskManifest.Task> localByUse() {
      Map<String, UseTaskManifest.Task> result = new TreeMap<>();
      for (String taskRef : byTaskRef.keySet()) {
        UseTaskManifest.Task task = manifest.task(taskRef);
        if (task.kind() != OntologyUseKind.LOCAL) continue;
        String useRef = task.recipeMetadata().path("currentUseRef").asText();
        if (!useRef.isBlank() && result.put(useRef, task) != null) {
          throw new IllegalArgumentException("DUPLICATE_LOCAL_USE: " + useRef);
        }
      }
      return result;
    }

    Map<String, List<UseTaskManifest.Task>> localsByEntry() {
      Map<String, List<UseTaskManifest.Task>> grouped = new TreeMap<>();
      for (String taskRef : byTaskRef.keySet()) {
        UseTaskManifest.Task task = manifest.task(taskRef);
        if (task.kind() != OntologyUseKind.LOCAL || task.entryIds().size() != 1) continue;
        String entryId = task.entryIds().get(0);
        grouped.computeIfAbsent(entryId, ignored -> new ArrayList<>()).add(task);
      }
      Map<String, List<UseTaskManifest.Task>> result = new TreeMap<>();
      for (Map.Entry<String, List<UseTaskManifest.Task>> entry : grouped.entrySet()) {
        entry.getValue().sort(Comparator.comparing(UseTaskManifest.Task::taskRef));
        result.put(entry.getKey(), List.copyOf(entry.getValue()));
      }
      return result;
    }

    OntologyRecordRef sourceObservation(String taskRef, String selectionKey) {
      OntologyUsePrerequisites.Snapshot snapshot = localSnapshot(taskRef);
      OntologyRecordRef reference =
          new OntologyRecordRef(taskRef, "sourceObservations", "/sourceObservations/" + pointer(selectionKey));
      ObjectNode response = snapshot.response().toJson();
      if (!completeRecords(snapshot).contains(reference)
          || !(response.at(reference.path()) instanceof ObjectNode)) {
        throw new IllegalArgumentException("SOURCE_OBSERVATION_NOT_AVAILABLE: " + selectionKey);
      }
      return readableEndpoint(snapshot, reference);
    }

    List<OntologyRecordRef> concreteDefinitions(String taskRef) {
      OntologyUsePrerequisites.Snapshot snapshot = localSnapshot(taskRef);
      ObjectNode response = snapshot.response().toJson();
      List<OntologyRecordRef> result = new ArrayList<>();
      for (OntologyRecordRef reference : completeRecords(snapshot)) {
        if (!"entities".equals(reference.category())) continue;
        String kind = response.at(reference.path()).path("modelingKind").asText();
        if ("BUSINESS_ENTITY".equals(kind) || "SUBTYPE".equals(kind)) {
          result.add(readableEndpoint(snapshot, reference));
        }
      }
      return result;
    }

    OntologyRecordRef uniqueCurrent(String taskRef) {
      OntologyUsePrerequisites.Snapshot snapshot = localSnapshot(taskRef);
      List<OntologyRecordRef> matches = new ArrayList<>();
      ObjectNode response = snapshot.response().toJson();
      for (OntologyRecordRef reference : completeRecords(snapshot)) {
        if (!"entities".equals(reference.category())) continue;
        JsonNode record = response.at(reference.path());
        String modelingKind = record.path("modelingKind").asText();
        if ("CURRENT".equals(record.path("role").asText())
            && ("BUSINESS_ENTITY".equals(modelingKind) || "SUBTYPE".equals(modelingKind))) {
          matches.add(reference);
        }
      }
      if (matches.size() != 1) {
        throw new IllegalArgumentException(
            "CONCRETE_CURRENT_ENTITY_REQUIRED: " + taskRef + " has " + matches.size() + " actual CURRENT entities");
      }
      return readableEndpoint(snapshot, matches.get(0));
    }

    String currentBusinessName(OntologyRecordRef reference) {
      OntologyUsePrerequisites.Snapshot snapshot = localSnapshot(reference.taskRef());
      if (!snapshot.validReferences().contains(reference) && !pendingReadingCandidates.containsKey(reference)) {
        throw new IllegalArgumentException("CURRENT_DEFINITION_NOT_AVAILABLE: " + reference.taskRef());
      }
      JsonNode record = snapshot.response().toJson().at(reference.path());
      if (!(record instanceof ObjectNode)
          || !"CURRENT".equals(record.path("role").asText())
          || !("BUSINESS_ENTITY".equals(record.path("modelingKind").asText())
              || "SUBTYPE".equals(record.path("modelingKind").asText()))) {
        throw new IllegalArgumentException("CURRENT_DEFINITION_NOT_CONCRETE: " + reference.taskRef());
      }
      JsonNode businessName = record.get("businessName");
      return businessName != null && businessName.isTextual() && !businessName.textValue().isBlank()
          ? businessName.textValue()
          : null;
    }

    private OntologyRecordRef readableEndpoint(
        OntologyUsePrerequisites.Snapshot snapshot, OntologyRecordRef reference) {
      if (snapshot.validReferences().contains(reference)) return reference;
      List<String> diagnosticCodes = diagnosticCodes(snapshot, reference);
      if (diagnosticCodes.isEmpty()) {
        throw new IllegalArgumentException(
            "PENDING_READING_DIAGNOSTIC_REQUIRED: " + reference.taskRef() + reference.path());
      }
      pendingReadingCandidates.putIfAbsent(reference, diagnosticCodes);
      return reference;
    }

    private static List<OntologyRecordRef> completeRecords(
        OntologyUsePrerequisites.Snapshot snapshot) {
      return OntologyUsePrerequisites.completeRecordDirectory(
          snapshot.taskRef(), snapshot.kind(), snapshot.response().toJson());
    }

    private static List<String> diagnosticCodes(
        OntologyUsePrerequisites.Snapshot snapshot, OntologyRecordRef reference) {
      Set<String> exact = new TreeSet<>();
      Set<String> taskLevel = new TreeSet<>();
      Set<String> all = new TreeSet<>();
      JsonNode diagnostics = snapshot.diagnostics().path("diagnostics");
      if (diagnostics.isArray()) {
        for (JsonNode diagnostic : diagnostics) {
          String code = diagnostic.path("code").asText();
          if (code.isBlank()) continue;
          all.add(code);
          String targetRef = diagnostic.path("targetRef").asText();
          if (reference.path().equals(targetRef)) exact.add(code);
          else if (targetRef.isBlank()) taskLevel.add(code);
        }
      }
      if (!exact.isEmpty()) return List.copyOf(exact);
      if (!taskLevel.isEmpty()) return List.copyOf(taskLevel);
      return List.copyOf(all);
    }

    private OntologyUsePrerequisites.Snapshot localSnapshot(String taskRef) {
      OntologyUsePrerequisites.Snapshot snapshot = byTaskRef.get(taskRef);
      if (snapshot == null || snapshot.kind() != OntologyUseKind.LOCAL) {
        throw new IllegalArgumentException("LOCAL_PREREQUISITE_REQUIRED: " + taskRef);
      }
      return snapshot;
    }

    private static String pointer(String value) {
      return value.replace("~", "~0").replace("/", "~1");
    }
  }

  private record ActualPageUse(String useRef, String entryId, String pagePath) {}

  private record GeneralLinkPair(
      String parentPairTaskRef,
      String pairKey,
      String leftUse,
      UseTaskManifest.Task leftTask,
      String rightUse,
      UseTaskManifest.Task rightTask,
      String pagePath,
      boolean fixedEndpoints) {}

  private record ResidualEndpoint(String useRef, UseTaskManifest.Task local) {}

  private record ResidualGeneralLink(
      String parentPairTaskRef,
      ObjectNode technicalCandidate,
      List<ResidualEndpoint> left,
      List<ResidualEndpoint> right) {
    boolean singleSided() {
      return left.isEmpty() != right.isEmpty();
    }
  }

  private record ResidualGeneralLinkMembership(
      String parentPairTaskRef,
      ObjectNode technicalCandidate,
      List<ResidualEndpoint> left,
      List<ResidualEndpoint> right) {
    boolean singleSided() {
      return left.isEmpty() != right.isEmpty();
    }
  }

  private record DefinitionPair(
      OntologyRecordRef left,
      String leftBusinessName,
      OntologyRecordRef right,
      String rightBusinessName) {
    static DefinitionPair sorted(
        OntologyRecordRef first, String firstName, OntologyRecordRef second, String secondName) {
      return referenceKey(first).compareTo(referenceKey(second)) <= 0
          ? new DefinitionPair(first, firstName, second, secondName)
          : new DefinitionPair(second, secondName, first, firstName);
    }

    String addressKey() {
      return referenceKey(left) + "\u001f" + referenceKey(right);
    }

    private static String referenceKey(OntologyRecordRef value) {
      return value.taskRef() + "\u001f" + value.category() + "\u001f" + value.path();
    }
  }

  private record BindingFixedOwners(
      String key, OntologyRecordRef first, OntologyRecordRef second) {}
}
