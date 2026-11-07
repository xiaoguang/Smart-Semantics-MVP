package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Closed private policy for finite, record-local correction recipes. */
public final class OntologyRecordCorrectionPolicy {
  public static final String VERSION = "ontology-record-correction-policy-v1";
  public static final String VERSION_V2 = "ontology-record-correction-policy-v2";
  public static final String VERSION_V3 = "ontology-record-correction-policy-v3";
  public static final String VERSION_V5 = "ontology-record-correction-policy-v5";
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> TARGET_FIELDS =
      Set.of(
          "stableIdentity",
          "originalTaskKey",
          "category",
          "recordKey",
          "recordPath",
          "originalPreimageSha256",
          "lockedFields",
          "allowedPatchFields",
          "recipes",
          "historicalAttempts");
  private static final Set<String> RECIPE_FIELDS =
      Set.of(
          "round",
          "taskTemplate",
          "actualInput",
          "sourceMap",
          "requiredSourceBlocks",
          "namedErrors");
  private static final Set<String> TARGET_FIELDS_V3 =
      Set.of("stableIdentity", "originalTaskKey", "category", "recordKey", "recordPath",
          "originalPreimageSha256", "lockedFields", "allowedPatchFields", "recipes",
          "historicalAttempts", "originalBuildReceipt");
  private static final Set<String> ORIGINAL_BUILD_RECEIPT_FIELDS =
      Set.of("priorV5Checkpoint", "priorRunId", "taskKey", "startedSha256",
          "inputFingerprint", "outcomeSha256", "rawSha256");
  private static final Set<String> HISTORY_FIELDS =
      Set.of("priorRunId", "taskKey", "inputFingerprint", "outcomeSha256", "rawSha256");
  private static final Set<String> RECORD_KINDS =
      Set.of("objects", "links", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes");
  private static final Set<String> PATCH_FIELDS =
      Set.of("name", "meaning", "identity", "properties", "relationships", "owners", "conditions", "actions", "results", "formula", "businessUnit");

  private final String sourceBasisKey;
  private final String schemaVersion;
  private final List<Target> targets;
  private ObjectNode protectedV4Wire;

  private OntologyRecordCorrectionPolicy(
      String schemaVersion, String sourceBasisKey, List<Target> targets) {
    this.schemaVersion = schemaVersion;
    this.sourceBasisKey = requireText(sourceBasisKey, "source basis key");
    this.targets = List.copyOf(targets);
    if (this.targets.isEmpty()) throw invalid();
  }

  public static OntologyRecordCorrectionPolicy reopen(ObjectNode wire) {
    return reopenVersion(wire, false);
  }

  /** Parses the protected generated-original variant without admitting it to legacy consumers. */
  public static OntologyRecordCorrectionPolicy reopenProtectedV3(ObjectNode wire) {
    return reopenVersion(wire, true);
  }

  /** Parses the effective generated v8 target without granting source authority. */
  public static OntologyRecordCorrectionPolicy reopenProtectedV4(ObjectNode wire) {
    requireFields(wire, Set.of("schemaVersion", "sourceBasisKey", "targets"));
    if (!"ontology-record-correction-policy-v4".equals(text(wire, "schemaVersion"))) throw invalid();
    strictText(wire, "sourceBasisKey");
    String basis = text(wire, "sourceBasisKey");
    JsonNode nodes = wire.get("targets");
    if (!(nodes instanceof ArrayNode values) || values.size() != 1 || !(values.get(0) instanceof ObjectNode node)) throw invalid();
    Set<String> targetFields = new HashSet<>(TARGET_FIELDS_V3);
    targetFields.add("editableConnectionIndices");
    requireFields(node, targetFields);
    for (String field : List.of("stableIdentity", "originalTaskKey", "category", "originalPreimageSha256")) strictText(node, field);
    if (!"links".equals(text(node, "category"))) throw invalid();
    ObjectNode receipt = object(node, "originalBuildReceipt");
    boolean isolated = "ISOLATED_GENERATED".equals(text(receipt, "originKind"));
    strictText(node, isolated ? "recordPath" : "recordKey");
    String task = text(node, "originalTaskKey");
    String key = isolated ? null : text(node, "recordKey");
    String recordPath = isolated ? text(node, "recordPath") : null;
    if (isolated ? !node.path("recordKey").isNull() : !node.path("recordPath").isNull()) throw invalid();
    String targetKey = isolated ? recordPath : key;
    String preimage = hash(text(node, "originalPreimageSha256"));
    String stable = identity(basis, task, "links", key, recordPath, preimage);
    if (!stable.equals(hash(text(node, "stableIdentity")))) throw invalid();
    List<String> locked = pointers(node.get("lockedFields"), true);
    List<String> allowed = fields(node.get("allowedPatchFields"));
    Set<String> allowedV4 = Set.of("name", "meaning", "from", "to", "referenceDirection", "businessDirection", "connections");
    if (allowed.isEmpty() || !allowedV4.containsAll(allowed)) throw invalid();
    List<RoundRecipe> recipes = recipes(node.get("recipes"));
    for (RoundRecipe recipe : recipes) validateOriginalTaskAnchor(task, "links", key, recordPath, recipe.taskTemplate());
    validateObjectFieldLocks(locked, allowed, preimage, "links", key, recordPath, recipes);
    ObjectNode original = originalCandidateRecord("links", key, recordPath, recipes.get(0).taskTemplate());
    JsonNode indices = node.get("editableConnectionIndices");
    if (!(indices instanceof ArrayNode slots)) throw invalid();
    int previous = -1;
    for (JsonNode index : slots) {
      if (!index.isIntegralNumber() || !index.canConvertToInt() || index.intValue() <= previous
          || !original.path("connections").isArray() || index.intValue() >= original.path("connections").size()) throw invalid();
      previous = index.intValue();
    }
    if (allowed.contains("connections") != !slots.isEmpty()) throw invalid();
    for (RoundRecipe recipe : recipes) {
      ObjectNode taskWire = recipe.taskTemplate();
      if (!CANONICAL.encodeCanonical(slots).equals(CANONICAL.encodeCanonical(taskWire.path("editableConnectionIndices")))
          || !"PATCH".equals(taskWire.path("kind").asText())
          || !"links".equals(taskWire.path("targetKind").asText())
          || !targetKey.equals(taskWire.path("targetKey").asText())
          || !preimage.equals(taskWire.path("preimageSha256").asText())
          || !fields(taskWire.path("allowedFields")).equals(allowed)) throw invalid();
    }
    if (isolated) {
      requireFields(receipt, Set.of("priorV8Checkpoint", "priorRunId", "taskKey", "startedSha256", "inputFingerprint", "outcomeSha256", "rawSha256", "targetSlot", "recordPath", "originKind", "isolationReason", "rawRecordSha256", "isolatedRecordSha256"));
      if (!recordPath.equals(text(receipt, "recordPath"))
          || !preimage.equals(hash(text(receipt, "rawRecordSha256")))) throw invalid();
      strictText(receipt, "isolationReason"); hash(text(receipt, "isolatedRecordSha256"));
    } else {
      requireFields(receipt, Set.of("priorV8Checkpoint", "priorRunId", "taskKey", "startedSha256", "inputFingerprint", "outcomeSha256", "rawSha256", "targetSlot", "recordPath", "originKind", "effectiveKey", "beforeSha256"));
      if (!"EFFECTIVE_GENERATED".equals(text(receipt, "originKind"))
          || !key.equals(text(receipt, "effectiveKey")) || !preimage.equals(hash(text(receipt, "beforeSha256")))) throw invalid();
    }
    if (!task.equals(text(receipt, "taskKey"))) throw invalid();
    String slot = text(receipt, "targetSlot"), path = text(receipt, "recordPath");
    if (!path.startsWith("/byTarget/" + slot.replace("~", "~0").replace("/", "~1") + "/records/links/")
        || !path.substring(path.lastIndexOf('/') + 1).matches("0|[1-9][0-9]*")) throw invalid();
    ObjectNode legacyReceipt = receipt.deepCopy();
    legacyReceipt.set("priorV5Checkpoint", legacyReceipt.remove("priorV8Checkpoint"));
    legacyReceipt.remove(List.of("targetSlot", "recordPath", "originKind", "effectiveKey", "beforeSha256", "isolationReason", "rawRecordSha256", "isolatedRecordSha256"));
    OriginalBuildReceipt parsedReceipt = originalBuildReceipt(legacyReceipt);
    List<HistoricalAttempt> history = history(node.get("historicalAttempts"));
    OntologyRecordCorrectionPolicy policy = new OntologyRecordCorrectionPolicy(
        "ontology-record-correction-policy-v4", basis,
        List.of(new Target(stable, task, "links", key, recordPath, preimage, locked, allowed, recipes, history, parsedReceipt)));
    policy.protectedV4Wire = wire.deepCopy();
    return policy;
  }

  ObjectNode protectedV4Wire() {
    if (protectedV4Wire == null) throw invalid();
    return protectedV4Wire.deepCopy();
  }

  /**
   * Decodes current-record claims only. Neither this parser nor its result authenticates source
   * bytes, history, permissions, quota, a current publication, or permission to dispatch/adopt.
   */
  public static CurrentPolicy reopenCurrent(ObjectNode wire) {
    if (wire == null) throw invalid();
    requireFields(wire, Set.of("schemaVersion", "sourceBasis", "originAnchor", "currentBaseline",
        "permissions", "nextRecipe", "historicalAttempts"));
    if (!VERSION_V5.equals(strictText(wire, "schemaVersion"))) throw invalid();
    ObjectNode basis = object(wire, "sourceBasis");
    requireFields(basis, Set.of("sourceBasisKey"));
    String basisKey = strictText(basis, "sourceBasisKey");
    OriginAnchor origin = currentOrigin(object(wire, "originAnchor"), basisKey);
    CurrentBaseline baseline = currentBaseline(object(wire, "currentBaseline"));
    if (origin.originalPreimageSha256().equals(baseline.currentEditBefore().recordSha256())) {
      throw invalid();
    }
    CurrentPermissions permissions = currentPermissions(object(wire, "permissions"), baseline);
    RoundRecipe recipe = currentRecipe(object(wire, "nextRecipe"), baseline, permissions);
    return new CurrentPolicy(basisKey, origin, baseline, permissions, recipe,
        currentHistory(wire.get("historicalAttempts")), wire);
  }

  /** Immutable, unauthenticated structural claims; only a verified runtime context grants authority. */
  public static final class CurrentPolicy {
    private final String sourceBasisKey;
    private final OriginAnchor originAnchor;
    private final CurrentBaseline currentBaseline;
    private final CurrentPermissions permissions;
    private final RoundRecipe nextRecipe;
    private final List<CurrentHistoricalAttempt> historicalAttempts;
    private final ObjectNode wire;

    private CurrentPolicy(String sourceBasisKey, OriginAnchor originAnchor,
        CurrentBaseline currentBaseline, CurrentPermissions permissions, RoundRecipe nextRecipe,
        List<CurrentHistoricalAttempt> historicalAttempts, ObjectNode wire) {
      this.sourceBasisKey = sourceBasisKey;
      this.originAnchor = originAnchor;
      this.currentBaseline = currentBaseline;
      this.permissions = permissions;
      this.nextRecipe = nextRecipe;
      this.historicalAttempts = List.copyOf(historicalAttempts);
      this.wire = wire.deepCopy();
    }

    public String schemaVersion() { return VERSION_V5; }
    public String sourceBasisKey() { return sourceBasisKey; }
    public OriginAnchor originAnchor() { return originAnchor; }
    public CurrentBaseline currentBaseline() { return currentBaseline; }
    public CurrentPermissions permissions() { return permissions; }
    public RoundRecipe nextRecipe() { return nextRecipe; }
    public List<CurrentHistoricalAttempt> historicalAttempts() { return historicalAttempts; }
    public ObjectNode toJson() { return wire.deepCopy(); }
  }

  public record OriginAnchor(String stableIdentity, String originalTaskKey, String category,
      String recordKey, String recordPath, String originalPreimageSha256,
      ObjectNode originalBuildReceipt) {
    public OriginAnchor { originalBuildReceipt = requiredObject(originalBuildReceipt, "original build receipt"); }
    @Override public ObjectNode originalBuildReceipt() { return originalBuildReceipt.deepCopy(); }
  }

  public record RecordReference(ModulePublicationReference checkpoint, String fileName,
      String recordPath, String recordSha256) {}

  public record CurrentRecordBefore(ObjectNode record, String recordSha256) {
    public CurrentRecordBefore { record = requiredObject(record, "current record before"); }
    @Override public ObjectNode record() { return record.deepCopy(); }
  }

  public record ForwardWitness(String kind, RecordReference reference,
      String beforeSha256, String afterSha256) {}

  public record CurrentTargetDefinition(String category, String recordId) {}

  public record CurrentBaseline(RecordReference retainedNativeBefore,
      CurrentRecordBefore currentEditBefore, RecordReference viewBefore,
      List<ForwardWitness> forwardWitnesses, CurrentTargetDefinition targetDefinition) {
    public CurrentBaseline { forwardWitnesses = List.copyOf(forwardWitnesses); }
  }

  public record CurrentObjectCandidate(String key, ObjectNode record, String recordSha256) {
    public CurrentObjectCandidate { record = requiredObject(record, "current object candidate"); }
    @Override public ObjectNode record() { return record.deepCopy(); }
  }

  public record CurrentPermissions(List<String> namedErrors, List<String> allowedPatchFields,
      List<String> lockedFields, List<Integer> editableConnectionIndices,
      List<CurrentObjectCandidate> currentObjectCandidates) {
    public CurrentPermissions {
      namedErrors = List.copyOf(namedErrors);
      allowedPatchFields = List.copyOf(allowedPatchFields);
      lockedFields = List.copyOf(lockedFields);
      editableConnectionIndices = List.copyOf(editableConnectionIndices);
      currentObjectCandidates = List.copyOf(currentObjectCandidates);
    }
  }

  public record PolicyReference(String fileName, String sha256) {}

  public record CurrentHistoricalAttempt(int round, String policyVersion,
      PolicyReference policyReference, String materialVersion, String responseVersion,
      String priorRunId, String taskKey, String inputFingerprint,
      String outcomeSha256, String rawSha256) {}

  private static OriginAnchor currentOrigin(ObjectNode wire, String basisKey) {
    requireFields(wire, Set.of("stableIdentity", "originalTaskKey", "category", "recordKey",
        "recordPath", "originalPreimageSha256", "originalBuildReceipt"));
    String task = strictText(wire, "originalTaskKey");
    if (!"links".equals(strictText(wire, "category"))) throw invalid();
    String key = currentNullableText(wire.get("recordKey"));
    String path = currentNullableText(wire.get("recordPath"));
    if ((key == null) == (path == null)) throw invalid();
    String before = hash(strictText(wire, "originalPreimageSha256"));
    String stable = hash(strictText(wire, "stableIdentity"));
    if (!stable.equals(identity(basisKey, task, "links", key, path, before))) throw invalid();
    ObjectNode receipt = object(wire, "originalBuildReceipt");
    String kind = strictText(receipt, "originKind");
    boolean isolated = "ISOLATED_GENERATED".equals(kind);
    Set<String> receiptFields = new HashSet<>(Set.of("priorV8Checkpoint", "priorRunId", "taskKey",
        "startedSha256", "inputFingerprint", "outcomeSha256", "rawSha256", "targetSlot",
        "recordPath", "originKind"));
    receiptFields.addAll(isolated ? Set.of("isolationReason", "rawRecordSha256", "isolatedRecordSha256")
        : Set.of("effectiveKey", "beforeSha256"));
    requireFields(receipt, receiptFields);
    if (isolated) {
      if (key != null || !path.equals(strictText(receipt, "recordPath"))
          || !before.equals(hash(strictText(receipt, "rawRecordSha256")))) throw invalid();
      strictText(receipt, "isolationReason");
      hash(strictText(receipt, "isolatedRecordSha256"));
    } else if (!"EFFECTIVE_GENERATED".equals(kind) || path != null
        || !key.equals(strictText(receipt, "effectiveKey"))
        || !before.equals(hash(strictText(receipt, "beforeSha256")))) {
      throw invalid();
    }
    String slot = strictText(receipt, "targetSlot");
    String rawPath = strictText(receipt, "recordPath");
    String prefix = "/byTarget/" + slot.replace("~", "~0").replace("/", "~1") + "/records/links/";
    if (!rawPath.startsWith(prefix) || !rawPath.substring(prefix.length()).matches("0|[1-9][0-9]*")) {
      throw invalid();
    }
    ObjectNode originalReceipt = receipt.deepCopy();
    originalReceipt.set("priorV5Checkpoint", originalReceipt.remove("priorV8Checkpoint"));
    originalReceipt.remove(List.of("targetSlot", "recordPath", "originKind", "effectiveKey",
        "beforeSha256", "isolationReason", "rawRecordSha256", "isolatedRecordSha256"));
    if (!task.equals(originalBuildReceipt(originalReceipt).taskKey())) throw invalid();
    return new OriginAnchor(stable, task, "links", key, path, before, receipt);
  }

  private static CurrentBaseline currentBaseline(ObjectNode wire) {
    requireFields(wire, Set.of("retainedNativeBefore", "currentEditBefore", "viewBefore",
        "forwardWitnesses", "targetDefinition"));
    ObjectNode beforeWire = object(wire, "currentEditBefore");
    requireFields(beforeWire, Set.of("record", "recordSha256"));
    ObjectNode record = object(beforeWire, "record");
    String digest = currentRecordHash(record, strictText(beforeWire, "recordSha256"));
    ObjectNode target = object(wire, "targetDefinition");
    requireFields(target, Set.of("category", "recordId"));
    String id = strictText(target, "recordId");
    if (!"relations".equals(strictText(target, "category"))
        || !"relations".equals(strictText(record, "kind"))
        || !id.equals(strictText(record, "id")) || !id.equals(strictText(record, "key"))) {
      throw invalid();
    }
    JsonNode witnessNodes = wire.get("forwardWitnesses");
    if (!(witnessNodes instanceof ArrayNode nodes) || nodes.isEmpty()) throw invalid();
    List<ForwardWitness> witnesses = new ArrayList<>();
    for (JsonNode node : nodes) {
      if (!(node instanceof ObjectNode witness)) throw invalid();
      requireFields(witness, Set.of("kind", "reference", "beforeSha256", "afterSha256"));
      witnesses.add(new ForwardWitness(strictText(witness, "kind"),
          currentReference(object(witness, "reference")), hash(strictText(witness, "beforeSha256")),
          hash(strictText(witness, "afterSha256"))));
    }
    return new CurrentBaseline(currentReference(object(wire, "retainedNativeBefore")),
        new CurrentRecordBefore(record, digest), currentReference(object(wire, "viewBefore")),
        witnesses, new CurrentTargetDefinition("relations", id));
  }

  private static RecordReference currentReference(ObjectNode wire) {
    requireFields(wire, Set.of("checkpoint", "fileName", "recordPath", "recordSha256"));
    String path = strictText(wire, "recordPath");
    strictPointerSegments(path);
    return new RecordReference(currentCheckpoint(object(wire, "checkpoint")),
        currentFileName(strictText(wire, "fileName")), path, hash(strictText(wire, "recordSha256")));
  }

  private static ModulePublicationReference currentCheckpoint(ObjectNode wire) {
    requireFields(wire, Set.of("address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256"));
    ObjectNode address = object(wire, "address");
    requireFields(address, Set.of("runId", "analysisStepKey", "moduleNumber", "moduleKey"));
    return new ModulePublicationReference(new AnalysisStepModuleAddress(
        AnalysisRunId.parse(strictText(address, "runId")),
        AnalysisStepKey.parse(strictText(address, "analysisStepKey")), integer(address, "moduleNumber"),
        strictText(address, "moduleKey")),
        ModuleArtifactRoot.parse(strictText(wire, "moduleArtifactRoot")),
        ModuleReceiptId.parse(strictText(wire, "moduleReceiptId")),
        Sha256Digest.parse(strictText(wire, "moduleReceiptSha256")));
  }

  private static CurrentPermissions currentPermissions(ObjectNode wire, CurrentBaseline baseline) {
    requireFields(wire, Set.of("namedErrors", "allowedPatchFields", "lockedFields",
        "editableConnectionIndices", "currentObjectCandidates"));
    List<String> errors = fields(wire.get("namedErrors"));
    List<String> allowed = fields(wire.get("allowedPatchFields"));
    if (errors.isEmpty() || allowed.isEmpty() || !Set.of("name", "meaning", "from", "to",
        "referenceDirection", "businessDirection", "connections").containsAll(allowed)) throw invalid();
    List<String> locked = pointers(wire.get("lockedFields"), true);
    ObjectNode record = baseline.currentEditBefore().record();
    for (String pointer : locked) {
      List<String> segments = strictPointerSegments(pointer);
      if (segments.size() == 1 ? allowed.contains(segments.get(0)) : !allowed.contains(segments.get(0))) {
        throw invalid();
      }
      JsonNode value = record;
      for (String segment : segments) {
        if (!(value instanceof ObjectNode object) || !object.has(segment)) throw invalid();
        value = object.get(segment);
      }
    }
    List<Integer> slots = currentConnectionIndices(wire.get("editableConnectionIndices"), record);
    if (allowed.contains("connections") != !slots.isEmpty()) throw invalid();
    if (!(wire.get("currentObjectCandidates") instanceof ArrayNode candidates)) throw invalid();
    List<CurrentObjectCandidate> menu = new ArrayList<>();
    Set<String> keys = new HashSet<>();
    for (JsonNode node : candidates) {
      if (!(node instanceof ObjectNode candidate)) throw invalid();
      requireFields(candidate, Set.of("key", "record", "recordSha256"));
      String key = strictText(candidate, "key");
      ObjectNode object = object(candidate, "record");
      if (!keys.add(key) || !key.equals(strictText(object, "id"))
          || !key.equals(strictText(object, "key"))) throw invalid();
      menu.add(new CurrentObjectCandidate(key, object,
          currentRecordHash(object, strictText(candidate, "recordSha256"))));
    }
    return new CurrentPermissions(errors, allowed, locked, slots, menu);
  }

  private static List<Integer> currentConnectionIndices(JsonNode node, ObjectNode record) {
    if (!(node instanceof ArrayNode indices)) throw invalid();
    List<Integer> result = new ArrayList<>();
    int previous = -1;
    for (JsonNode index : indices) {
      if (!index.isInt() || index.intValue() <= previous || !record.path("connections").isArray()
          || index.intValue() >= record.path("connections").size()) throw invalid();
      previous = index.intValue();
      result.add(previous);
    }
    return List.copyOf(result);
  }

  private static RoundRecipe currentRecipe(ObjectNode wire, CurrentBaseline baseline,
      CurrentPermissions permissions) {
    requireFields(wire, RECIPE_FIELDS);
    for (JsonNode block : array(wire.get("requiredSourceBlocks"))) {
      if (!(block instanceof ObjectNode source)) throw invalid();
      strictText(source, "sourceRef");
      strictText(source, "blockRef");
    }
    RoundRecipe recipe = new RoundRecipe(integer(wire, "round"), object(wire, "taskTemplate"),
        object(wire, "actualInput"), object(wire, "sourceMap"),
        requiredSourceBlocks(wire.get("requiredSourceBlocks")), fields(wire.get("namedErrors")));
    ObjectNode task = recipe.taskTemplate();
    String id = baseline.targetDefinition().recordId();
    ObjectNode record = baseline.currentEditBefore().record();
    if (!"PATCH".equals(strictText(task, "kind")) || !"links".equals(strictText(task, "targetKind"))
        || !id.equals(strictText(task, "targetKey"))
        || !baseline.currentEditBefore().recordSha256().equals(hash(strictText(task, "preimageSha256")))
        || !permissions.allowedPatchFields().equals(fields(task.get("allowedFields")))
        || !permissions.namedErrors().equals(recipe.namedErrors())
        || !permissions.namedErrors().equals(fields(task.get("namedErrors")))
        || !permissions.editableConnectionIndices().equals(
            currentConnectionIndices(task.get("editableConnectionIndices"), record))) throw invalid();
    ArrayNode candidates = array(task.get("candidateMenu"));
    if (candidates.size() != 1 || !(candidates.get(0) instanceof ObjectNode candidate)
        || !"links".equals(strictText(candidate, "category"))
        || !id.equals(strictText(candidate, "key")) || !record.equals(object(candidate, "record"))) {
      throw invalid();
    }
    validateRecipeSelections(recipe);
    return recipe;
  }

  private static List<CurrentHistoricalAttempt> currentHistory(JsonNode node) {
    ArrayNode attempts = array(node);
    if (attempts.size() > 3) throw invalid();
    List<CurrentHistoricalAttempt> result = new ArrayList<>();
    Set<String> identities = new HashSet<>();
    int previousRound = 0;
    for (JsonNode value : attempts) {
      if (!(value instanceof ObjectNode wire)) throw invalid();
      requireFields(wire, Set.of("round", "policyVersion", "policyReference", "materialVersion",
          "responseVersion", "priorRunId", "taskKey", "inputFingerprint", "outcomeSha256", "rawSha256"));
      int round = integer(wire, "round");
      if (round <= previousRound || round > 3) throw invalid();
      previousRound = round;
      String policy = strictText(wire, "policyVersion");
      String material = strictText(wire, "materialVersion");
      String response = strictText(wire, "responseVersion");
      boolean old = "ontology-record-correction-policy-v4".equals(policy);
      if ((!old && !VERSION_V5.equals(policy))
          || !(old ? "ontology-refinement-material-v3" : "ontology-refinement-material-v4").equals(material)
          || !(old ? "ontology-refinement-response-v3" : "ontology-refinement-response-v4").equals(response)) {
        throw invalid();
      }
      ObjectNode reference = object(wire, "policyReference");
      requireFields(reference, Set.of("fileName", "sha256"));
      PolicyReference parsedReference = new PolicyReference(
          currentFileName(strictText(reference, "fileName")), hash(strictText(reference, "sha256")));
      HistoricalAttempt attempt = new HistoricalAttempt(strictText(wire, "priorRunId"),
          strictText(wire, "taskKey"), strictText(wire, "inputFingerprint"),
          strictText(wire, "outcomeSha256"), strictText(wire, "rawSha256"));
      if (!identities.add(attempt.priorRunId() + "\u0000" + attempt.taskKey())) throw invalid();
      result.add(new CurrentHistoricalAttempt(round, policy, parsedReference, material, response,
          attempt.priorRunId(), attempt.taskKey(), attempt.inputFingerprint(),
          attempt.outcomeSha256(), attempt.rawSha256()));
    }
    return List.copyOf(result);
  }

  private static String currentRecordHash(ObjectNode record, String declared) {
    String digest = hash(declared);
    if (!digest.equals(sha256(CANONICAL.encodeCanonical(record).copyToByteArray()))) throw invalid();
    return digest;
  }

  private static String currentNullableText(JsonNode node) {
    if (node == null) throw invalid();
    if (node.isNull()) return null;
    if (!node.isTextual()) throw invalid();
    return requireText(node.textValue(), "nullable current text");
  }

  private static String currentFileName(String value) {
    if (!value.matches("[A-Za-z0-9][A-Za-z0-9._-]*")) throw invalid();
    return value;
  }

  private static ArrayNode array(JsonNode node) {
    if (!(node instanceof ArrayNode array)) throw invalid();
    return array;
  }

  private static OntologyRecordCorrectionPolicy reopenVersion(ObjectNode wire, boolean protectedV3) {
    if (wire == null) throw invalid();
    requireFields(wire, Set.of("schemaVersion", "sourceBasisKey", "targets"));
    String schemaVersion = text(wire, "schemaVersion");
    if (protectedV3 ? !VERSION_V3.equals(schemaVersion)
        : !VERSION.equals(schemaVersion) && !VERSION_V2.equals(schemaVersion)) throw invalid();
    if (protectedV3) {
      strictText(wire, "schemaVersion");
      strictText(wire, "sourceBasisKey");
    }
    String sourceBasisKey = text(wire, "sourceBasisKey");
    JsonNode targetsNode = wire.get("targets");
    if (!(targetsNode instanceof ArrayNode targetNodes) || targetNodes.isEmpty()) throw invalid();
    if (VERSION_V3.equals(schemaVersion) && targetNodes.size() != 1) throw invalid();
    List<Target> targets = new ArrayList<>();
    Set<String> identities = new HashSet<>();
    for (JsonNode node : targetNodes) {
      if (!(node instanceof ObjectNode targetWire)) throw invalid();
      requireFields(targetWire, VERSION_V3.equals(schemaVersion) ? TARGET_FIELDS_V3 : TARGET_FIELDS);
      if (protectedV3) {
        for (String field : List.of("stableIdentity", "originalTaskKey", "category", "recordKey",
            "originalPreimageSha256")) strictText(targetWire, field);
        if (!targetWire.get("recordPath").isNull()) throw invalid();
      }
      String task = text(targetWire, "originalTaskKey");
      String category = text(targetWire, "category");
      if (!RECORD_KINDS.contains(category)) throw invalid();
      String key = nullableText(targetWire.get("recordKey"));
      String path = nullableText(targetWire.get("recordPath"));
      if ((key == null) == (path == null)) throw invalid();
      if (VERSION_V3.equals(schemaVersion) && key == null) throw invalid();
      String preimage = hash(text(targetWire, "originalPreimageSha256"));
      String expected = identity(sourceBasisKey, task, category, key, path, preimage);
      if (!expected.equals(hash(text(targetWire, "stableIdentity")))) throw invalid();
      List<String> locked = pointers(targetWire.get("lockedFields"), true);
      List<String> allowed = fields(targetWire.get("allowedPatchFields"));
      if (allowed.isEmpty() || !PATCH_FIELDS.containsAll(allowed)) throw invalid();
      if (VERSION.equals(schemaVersion)) {
        Set<String> overlap = new HashSet<>();
        for (String lockedPath : locked) overlap.add(topLevelField(lockedPath));
        overlap.retainAll(allowed);
        if (!overlap.isEmpty()) throw invalid();
      }
      List<RoundRecipe> recipes = recipes(targetWire.get("recipes"));
      // The task component of a stable identity is not caller-selected policy text. Each frozen
      // recipe must bind it to the already authenticated candidate provenance: a real prior
      // reading facet wins, otherwise the candidate's canonical task reference is used.
      for (RoundRecipe recipe : recipes) {
        validateOriginalTaskAnchor(task, category, key, path, recipe.taskTemplate());
      }
      if (VERSION_V2.equals(schemaVersion) || VERSION_V3.equals(schemaVersion)) {
        validateObjectFieldLocks(locked, allowed, preimage, category, key, path, recipes);
      }
      List<HistoricalAttempt> history = history(targetWire.get("historicalAttempts"));
      OriginalBuildReceipt receipt = VERSION_V3.equals(schemaVersion)
          ? originalBuildReceipt(object(targetWire, "originalBuildReceipt")) : null;
      if (receipt != null && !task.equals(receipt.taskKey())) throw invalid();
      Target target =
          new Target(expected, task, category, key, path, preimage, locked, allowed, recipes, history,
              receipt);
      if (!identities.add(target.stableIdentity())) throw invalid();
      targets.add(target);
    }
    return new OntologyRecordCorrectionPolicy(schemaVersion, sourceBasisKey, targets);
  }

  public String sourceBasisKey() {
    return sourceBasisKey;
  }

  public String schemaVersion() {
    return schemaVersion;
  }

  public ObjectNode toJson() {
    if (protectedV4Wire != null) return protectedV4Wire.deepCopy();
    ObjectNode root = JsonNodeFactory.instance.objectNode();
    root.put("schemaVersion", schemaVersion);
    root.put("sourceBasisKey", sourceBasisKey);
    ArrayNode targetNodes = root.putArray("targets");
    for (Target target : targets) {
      ObjectNode wire = targetNodes.addObject();
      wire.put("stableIdentity", target.stableIdentity());
      wire.put("originalTaskKey", target.originalTaskKey());
      wire.put("category", target.category());
      if (target.recordKey() == null) wire.putNull("recordKey");
      else wire.put("recordKey", target.recordKey());
      if (target.recordPath() == null) wire.putNull("recordPath");
      else wire.put("recordPath", target.recordPath());
      wire.put("originalPreimageSha256", target.originalPreimageSha256());
      strings(wire.putArray("lockedFields"), target.lockedFields());
      strings(wire.putArray("allowedPatchFields"), target.allowedPatchFields());
      ArrayNode recipes = wire.putArray("recipes");
      for (RoundRecipe recipe : target.recipes()) {
        ObjectNode item = recipes.addObject();
        item.put("round", recipe.round());
        item.set("taskTemplate", recipe.taskTemplate());
        item.set("actualInput", recipe.actualInput());
        item.set("sourceMap", recipe.sourceMap());
        ArrayNode requiredBlocks = item.putArray("requiredSourceBlocks");
        for (RequiredSourceBlock block : recipe.requiredSourceBlocks()) {
          requiredBlocks.addObject().put("sourceRef", block.sourceRef()).put("blockRef", block.blockRef());
        }
        strings(item.putArray("namedErrors"), recipe.namedErrors());
      }
      ArrayNode history = wire.putArray("historicalAttempts");
      for (HistoricalAttempt attempt : target.historicalAttempts()) {
        ObjectNode item = history.addObject();
        item.put("priorRunId", attempt.priorRunId());
        item.put("taskKey", attempt.taskKey());
        item.put("inputFingerprint", attempt.inputFingerprint());
        item.put("outcomeSha256", attempt.outcomeSha256());
        item.put("rawSha256", attempt.rawSha256());
      }
      if (VERSION_V3.equals(schemaVersion)) {
        wire.set("originalBuildReceipt", originalBuildReceiptNode(target.originalBuildReceipt()));
      }
    }
    return root;
  }

  public List<Target> targets() {
    return targets;
  }

  static String identity(
      String sourceBasisKey,
      String originalTaskKey,
      String category,
      String recordKey,
      String recordPath,
      String originalPreimageSha256) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("sourceBasisKey", requireText(sourceBasisKey, "source basis key"));
    value.put("originalTaskKey", requireText(originalTaskKey, "original task key"));
    value.put("category", requireText(category, "category"));
    if (recordKey == null) value.putNull("recordKey");
    else value.put("recordKey", requireText(recordKey, "record key"));
    if (recordPath == null) value.putNull("recordPath");
    else value.put("recordPath", requireText(recordPath, "record path"));
    value.put("originalPreimageSha256", hash(originalPreimageSha256));
    return sha256(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  public record Target(
      String stableIdentity,
      String originalTaskKey,
      String category,
      String recordKey,
      String recordPath,
      String originalPreimageSha256,
      List<String> lockedFields,
      List<String> allowedPatchFields,
      List<RoundRecipe> recipes,
      List<HistoricalAttempt> historicalAttempts,
      OriginalBuildReceipt originalBuildReceipt) {
    public Target(String stableIdentity, String originalTaskKey, String category, String recordKey,
        String recordPath, String originalPreimageSha256, List<String> lockedFields,
        List<String> allowedPatchFields, List<RoundRecipe> recipes,
        List<HistoricalAttempt> historicalAttempts) {
      this(stableIdentity, originalTaskKey, category, recordKey, recordPath, originalPreimageSha256,
          lockedFields, allowedPatchFields, recipes, historicalAttempts, null);
    }
    public Target {
      stableIdentity = hash(stableIdentity);
      originalTaskKey = requireText(originalTaskKey, "original task key");
      category = requireText(category, "category");
      if ((recordKey == null) == (recordPath == null)) throw invalid();
      if (recordKey != null) recordKey = requireText(recordKey, "record key");
      if (recordPath != null) recordPath = requireText(recordPath, "record path");
      originalPreimageSha256 = hash(originalPreimageSha256);
      lockedFields = List.copyOf(lockedFields);
      allowedPatchFields = List.copyOf(allowedPatchFields);
      recipes = List.copyOf(recipes);
      historicalAttempts = List.copyOf(historicalAttempts);
    }
  }

  /** Caller-supplied claims; consumers must authenticate them against the saved run and store. */
  public record OriginalBuildReceipt(
      ModulePublicationReference priorV5Checkpoint, String priorRunId, String taskKey,
      String startedSha256, String inputFingerprint, String outcomeSha256, String rawSha256) {
    public OriginalBuildReceipt {
      if (priorV5Checkpoint == null
          || !(priorV5Checkpoint.address() instanceof AnalysisStepModuleAddress address)
          || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
          || address.moduleNumber() != 6 || !"ontology-catalog-publisher".equals(address.moduleKey())
          || !address.runId().equals(AnalysisRunId.parse(priorRunId))
          || priorV5Checkpoint.moduleArtifactRoot() == null
          || priorV5Checkpoint.moduleReceiptId() == null
          || priorV5Checkpoint.moduleReceiptSha256() == null) throw invalid();
      taskKey = requireText(taskKey, "original build task key");
      startedSha256 = hash(startedSha256);
      inputFingerprint = hash(inputFingerprint);
      outcomeSha256 = hash(outcomeSha256);
      rawSha256 = hash(rawSha256);
    }
  }

  private static OriginalBuildReceipt originalBuildReceipt(ObjectNode wire) {
    requireFields(wire, ORIGINAL_BUILD_RECEIPT_FIELDS);
    for (String field : List.of("priorRunId", "taskKey", "startedSha256", "inputFingerprint",
        "outcomeSha256", "rawSha256")) strictText(wire, field);
    ObjectNode checkpoint = object(wire, "priorV5Checkpoint");
    requireFields(checkpoint, Set.of("address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256"));
    for (String field : List.of("moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256")) {
      strictText(checkpoint, field);
    }
    ObjectNode address = object(checkpoint, "address");
    requireFields(address, Set.of("runId", "analysisStepKey", "moduleNumber", "moduleKey"));
    for (String field : List.of("runId", "analysisStepKey", "moduleKey")) strictText(address, field);
    ModulePublicationReference reference = new ModulePublicationReference(
        new AnalysisStepModuleAddress(AnalysisRunId.parse(text(address, "runId")),
            AnalysisStepKey.parse(text(address, "analysisStepKey")), integer(address, "moduleNumber"),
            text(address, "moduleKey")),
        ModuleArtifactRoot.parse(text(checkpoint, "moduleArtifactRoot")),
        ModuleReceiptId.parse(text(checkpoint, "moduleReceiptId")),
        Sha256Digest.parse(text(checkpoint, "moduleReceiptSha256")));
    return new OriginalBuildReceipt(reference, text(wire, "priorRunId"), text(wire, "taskKey"),
        text(wire, "startedSha256"), text(wire, "inputFingerprint"), text(wire, "outcomeSha256"),
        text(wire, "rawSha256"));
  }

  private static ObjectNode originalBuildReceiptNode(OriginalBuildReceipt receipt) {
    if (receipt == null) throw invalid();
    ObjectNode wire = JsonNodeFactory.instance.objectNode();
    ModulePublicationReference reference = receipt.priorV5Checkpoint();
    AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) reference.address();
    ObjectNode checkpoint = wire.putObject("priorV5Checkpoint");
    ObjectNode addressNode = checkpoint.putObject("address");
    addressNode.put("runId", address.runId().value());
    addressNode.put("analysisStepKey", address.analysisStepKey().wireValue());
    addressNode.put("moduleNumber", address.moduleNumber());
    addressNode.put("moduleKey", address.moduleKey());
    checkpoint.put("moduleArtifactRoot", reference.moduleArtifactRoot().value());
    checkpoint.put("moduleReceiptId", reference.moduleReceiptId().value());
    checkpoint.put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
    wire.put("priorRunId", receipt.priorRunId());
    wire.put("taskKey", receipt.taskKey());
    wire.put("startedSha256", receipt.startedSha256());
    wire.put("inputFingerprint", receipt.inputFingerprint());
    wire.put("outcomeSha256", receipt.outcomeSha256());
    wire.put("rawSha256", receipt.rawSha256());
    return wire;
  }

  public record RoundRecipe(
      int round,
      ObjectNode taskTemplate,
      ObjectNode actualInput,
      ObjectNode sourceMap,
      List<RequiredSourceBlock> requiredSourceBlocks,
      List<String> namedErrors) {
    public RoundRecipe {
      if (round < 1 || round > 3) throw invalid();
      taskTemplate = requiredObject(taskTemplate, "task template");
      actualInput = requiredObject(actualInput, "actual input");
      sourceMap = requiredObject(sourceMap, "source map");
      requiredSourceBlocks = List.copyOf(requiredSourceBlocks);
      if (requiredSourceBlocks.isEmpty()) throw invalid();
      namedErrors = List.copyOf(namedErrors);
      if (namedErrors.isEmpty() || namedErrors.stream().anyMatch(value -> value == null || value.isBlank())) {
        throw invalid();
      }
    }

    @Override
    public ObjectNode taskTemplate() {
      return taskTemplate.deepCopy();
    }

    @Override
    public ObjectNode actualInput() {
      return actualInput.deepCopy();
    }

    @Override
    public ObjectNode sourceMap() {
      return sourceMap.deepCopy();
    }
  }

  /** Exact source range required by this recipe, never an instruction to select every inventory row. */
  public record RequiredSourceBlock(String sourceRef, String blockRef) {
    public RequiredSourceBlock {
      sourceRef = requireText(sourceRef, "required source reference");
      blockRef = requireText(blockRef, "required block reference");
    }
  }

  public record HistoricalAttempt(
      String priorRunId,
      String taskKey,
      String inputFingerprint,
      String outcomeSha256,
      String rawSha256) {
    public HistoricalAttempt {
      if (priorRunId == null || !priorRunId.matches("analysis-run:[0-9a-f]{64}")) throw invalid();
      taskKey = requireText(taskKey, "historical task key");
      inputFingerprint = hash(inputFingerprint);
      outcomeSha256 = hash(outcomeSha256);
      rawSha256 = hash(rawSha256);
    }
  }

  private static List<RoundRecipe> recipes(JsonNode node) {
    if (!(node instanceof ArrayNode array) || array.isEmpty() || array.size() > 3) throw invalid();
    List<RoundRecipe> result = new ArrayList<>();
    int expectedRound = 1;
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode wire)) throw invalid();
      requireFields(wire, RECIPE_FIELDS);
      RoundRecipe recipe =
          new RoundRecipe(
              integer(wire, "round"),
              object(wire, "taskTemplate"),
              object(wire, "actualInput"),
              object(wire, "sourceMap"),
              requiredSourceBlocks(wire.get("requiredSourceBlocks")),
              fields(wire.get("namedErrors")));
      if (recipe.round() != expectedRound++) throw invalid();
      validateRecipeSelections(recipe);
      result.add(recipe);
    }
    return List.copyOf(result);
  }

  private static List<RequiredSourceBlock> requiredSourceBlocks(JsonNode node) {
    if (!(node instanceof ArrayNode array) || array.isEmpty()) throw invalid();
    List<RequiredSourceBlock> result = new ArrayList<>();
    Set<String> identities = new HashSet<>();
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode block)) throw invalid();
      requireFields(block, Set.of("sourceRef", "blockRef"));
      RequiredSourceBlock required =
          new RequiredSourceBlock(text(block, "sourceRef"), text(block, "blockRef"));
      if (!identities.add(required.sourceRef() + "\u0000" + required.blockRef())) throw invalid();
      result.add(required);
    }
    return List.copyOf(result);
  }

  private static void validateRecipeSelections(RoundRecipe recipe) {
    JsonNode menuNode = recipe.taskTemplate().get("sourceMenu");
    JsonNode rangesNode = recipe.sourceMap().get("readingBlocks");
    if (!(menuNode instanceof ArrayNode menu) || !(rangesNode instanceof ArrayNode ranges)) throw invalid();
    Set<String> selected = new HashSet<>();
    for (JsonNode value : menu) {
      if (!(value instanceof ObjectNode selection)) throw invalid();
      selected.add(text(selection, "sourceRef") + "\u0000" + text(selection, "blockRef"));
    }
    Set<String> registered = new HashSet<>();
    for (JsonNode value : ranges) {
      if (!(value instanceof ObjectNode range)) throw invalid();
      registered.add(text(range, "sourceRef") + "\u0000" + text(range, "blockRef"));
    }
    for (RequiredSourceBlock required : recipe.requiredSourceBlocks()) {
      String identity = required.sourceRef() + "\u0000" + required.blockRef();
      if (!selected.contains(identity) || !registered.contains(identity)) throw invalid();
    }
  }

  private static void validateOriginalTaskAnchor(
      String declaredTask,
      String category,
      String recordKey,
      String recordPath,
      ObjectNode taskTemplate) {
    JsonNode candidateNode = taskTemplate.get("candidateMenu");
    if (!(candidateNode instanceof ArrayNode candidates)) throw invalid();
    String targetKey = recordKey == null ? recordPath : recordKey;
    ObjectNode selected = null;
    for (JsonNode node : candidates) {
      if (!(node instanceof ObjectNode candidate)) throw invalid();
      if (!category.equals(text(candidate, "category")) || !targetKey.equals(text(candidate, "key"))) {
        continue;
      }
      if (selected != null) throw invalid();
      selected = candidate;
    }
    if (selected == null) throw invalid();
    String anchor = null;
    JsonNode facetsNode = selected.get("sourceFacets");
    if (facetsNode != null && !facetsNode.isNull()) {
      if (!(facetsNode instanceof ArrayNode facets)) throw invalid();
      for (JsonNode node : facets) {
        if (!(node instanceof ObjectNode facet)) throw invalid();
        JsonNode readingTask = facet.get("readingTaskKey");
        if (readingTask == null || readingTask.isNull()) continue;
        if (!readingTask.isTextual() || readingTask.textValue().isBlank()) throw invalid();
        if (anchor != null && !anchor.equals(readingTask.textValue())) throw invalid();
        anchor = readingTask.textValue();
      }
    }
    if (anchor == null) anchor = text(selected, "taskRef");
    if (!declaredTask.equals(anchor)) throw invalid();
  }

  /**
   * Version two permits a lock below a replaceable top-level field only when every frozen recipe
   * has the exact same original object and that object already contains the locked child.
   */
  private static void validateObjectFieldLocks(
      List<String> locked,
      List<String> allowed,
      String expectedPreimage,
      String category,
      String recordKey,
      String recordPath,
      List<RoundRecipe> recipes) {
    ObjectNode original = null;
    for (RoundRecipe recipe : recipes) {
      ObjectNode candidate =
          originalCandidateRecord(category, recordKey, recordPath, recipe.taskTemplate());
      if (!expectedPreimage.equals(sha256(CANONICAL.encodeCanonical(candidate).copyToByteArray()))
          || (original != null && !original.equals(candidate))) {
        throw invalid();
      }
      original = candidate;
    }
    if (original == null) throw invalid();

    for (String pointer : locked) {
      List<String> segments = strictPointerSegments(pointer);
      String topLevel = segments.get(0);
      if (segments.size() == 1) {
        if (allowed.contains(topLevel)) throw invalid();
        continue;
      }
      if (!allowed.contains(topLevel)) throw invalid();
      JsonNode current = original.get(topLevel);
      for (int index = 1; index < segments.size(); index++) {
        String segment = segments.get(index);
        if ("*".equals(segment) || !(current instanceof ObjectNode object)) throw invalid();
        current = object.get(segment);
        if (current == null) throw invalid();
      }
    }
  }

  private static ObjectNode originalCandidateRecord(
      String category, String recordKey, String recordPath, ObjectNode taskTemplate) {
    JsonNode candidateNode = taskTemplate.get("candidateMenu");
    if (!(candidateNode instanceof ArrayNode candidates)) throw invalid();
    String targetKey = recordKey == null ? recordPath : recordKey;
    ObjectNode selected = null;
    for (JsonNode node : candidates) {
      if (!(node instanceof ObjectNode candidate)) throw invalid();
      if (!category.equals(text(candidate, "category")) || !targetKey.equals(text(candidate, "key"))) {
        continue;
      }
      if (selected != null || !(candidate.get("record") instanceof ObjectNode)) throw invalid();
      selected = candidate;
    }
    if (selected == null) throw invalid();
    return ((ObjectNode) selected.get("record")).deepCopy();
  }

  /**
   * Compares locked values after the sparse PATCH has been composed over the immutable original.
   * PATCH support is evidence, not a record replacement, unless support itself is explicitly
   * locked.
   */
  static List<String> lockedMutationPaths(
      ObjectNode originalPreimage,
      ObjectNode actualTopLevelPatch,
      List<String> lockedPointerPaths) {
    if (originalPreimage == null || actualTopLevelPatch == null || lockedPointerPaths == null) {
      throw new IllegalArgumentException("record correction lock comparison is invalid");
    }
    boolean supportLocked = false;
    for (String pointer : lockedPointerPaths) {
      validateLockComparisonPointer(pointer);
      supportLocked |= "support".equals(topLevelField(pointer));
    }
    boolean compareSupport = supportLocked;

    ObjectNode effectiveAfter = originalPreimage.deepCopy();
    actualTopLevelPatch
        .fields()
        .forEachRemaining(
            field -> {
              if (!"support".equals(field.getKey()) || compareSupport) {
                effectiveAfter.set(field.getKey(), field.getValue().deepCopy());
              }
            });

    return lockedValueDifferencePaths(originalPreimage, effectiveAfter, lockedPointerPaths);
  }

  /** Compares one adopted after-image with the immutable original at the registered lock paths. */
  static List<String> lockedValueDifferencePaths(
      ObjectNode originalPreimage, ObjectNode actualAfter, List<String> lockedPointerPaths) {
    if (originalPreimage == null || actualAfter == null || lockedPointerPaths == null) {
      throw new IllegalArgumentException("record correction lock comparison is invalid");
    }
    List<String> changed = new ArrayList<>();
    for (String pointer : lockedPointerPaths) {
      validateLockComparisonPointer(pointer);
      if (!originalPreimage.at(pointer).equals(actualAfter.at(pointer))) {
        changed.add(pointer);
      }
    }
    return List.copyOf(changed);
  }

  private static List<String> strictPointerSegments(String pointer) {
    if (pointer == null || !pointer.startsWith("/") || pointer.contains("//")) throw invalid();
    String[] encoded = pointer.substring(1).split("/", -1);
    List<String> result = new ArrayList<>();
    for (String segment : encoded) {
      if (segment.isEmpty()) throw invalid();
      StringBuilder decoded = new StringBuilder();
      for (int index = 0; index < segment.length(); index++) {
        char value = segment.charAt(index);
        if (value != '~') {
          decoded.append(value);
          continue;
        }
        if (++index >= segment.length()) throw invalid();
        char escape = segment.charAt(index);
        if (escape == '0') decoded.append('~');
        else if (escape == '1') decoded.append('/');
        else throw invalid();
      }
      if ("*".equals(decoded.toString())) throw invalid();
      result.add(decoded.toString());
    }
    return List.copyOf(result);
  }

  /** Preserves the policy-v1 lock-pointer admission rules for shared Jackson comparisons. */
  private static void validateLockComparisonPointer(String pointer) {
    if (pointer == null || pointer.isBlank() || !pointer.startsWith("/") || pointer.contains("//")) {
      throw invalid();
    }
  }

  private static List<HistoricalAttempt> history(JsonNode node) {
    if (!(node instanceof ArrayNode array) || array.size() > 3) throw invalid();
    List<HistoricalAttempt> result = new ArrayList<>();
    Set<String> keys = new HashSet<>();
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode wire)) throw invalid();
      requireFields(wire, HISTORY_FIELDS);
      HistoricalAttempt attempt =
          new HistoricalAttempt(
              text(wire, "priorRunId"),
              text(wire, "taskKey"),
              text(wire, "inputFingerprint"),
              text(wire, "outcomeSha256"),
              text(wire, "rawSha256"));
      if (!keys.add(attempt.priorRunId() + "\u0000" + attempt.taskKey())) throw invalid();
      result.add(attempt);
    }
    return List.copyOf(result);
  }

  private static List<String> pointers(JsonNode node, boolean mayBeEmpty) {
    List<String> result = fields(node);
    if (!mayBeEmpty && result.isEmpty()) throw invalid();
    for (String value : result) if (!value.startsWith("/") || value.contains("//")) throw invalid();
    return result;
  }

  private static String topLevelField(String pointer) {
    int delimiter = pointer.indexOf('/', 1);
    String encoded = delimiter < 0 ? pointer.substring(1) : pointer.substring(1, delimiter);
    return encoded.replace("~1", "/").replace("~0", "~");
  }

  private static List<String> fields(JsonNode node) {
    if (!(node instanceof ArrayNode array)) throw invalid();
    List<String> result = new ArrayList<>();
    Set<String> unique = new HashSet<>();
    for (JsonNode value : array) {
      if (!value.isTextual() || value.textValue().isBlank() || !unique.add(value.textValue())) throw invalid();
      result.add(value.textValue());
    }
    return List.copyOf(result);
  }

  private static ObjectNode requiredObject(ObjectNode value, String label) {
    if (value == null) throw new IllegalArgumentException(label + " is missing");
    return value.deepCopy();
  }

  private static ObjectNode object(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!(node instanceof ObjectNode object)) throw invalid();
    return object;
  }

  private static int integer(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!node.isInt()) throw invalid();
    return node.intValue();
  }

  private static String text(ObjectNode value, String field) {
    return requireText(value.path(field).asText(null), field);
  }

  private static String strictText(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isTextual()) throw invalid();
    return requireText(node.textValue(), field);
  }

  private static String nullableText(JsonNode value) {
    if (value == null || value.isNull()) return null;
    return requireText(value.asText(null), "nullable text");
  }

  private static String requireText(String value, String label) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is invalid");
    return value;
  }

  private static String hash(String value) {
    if (value == null || !value.matches("[0-9a-f]{64}")) throw invalid();
    return value;
  }

  private static void requireFields(ObjectNode value, Set<String> expected) {
    Set<String> actual = new HashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) throw invalid();
  }

  private static void strings(ArrayNode target, List<String> values) {
    values.forEach(target::add);
  }

  private static String sha256(byte[] value) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("correction policy hash unavailable", unavailable);
    }
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ontology record correction policy is invalid");
  }
}
