package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Closed, untrusted claims for one native R correction; parsing grants no authority. */
public final class OntologyNativeReferenceRecordCorrectionGoal {
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private final ObjectNode wire;
  private final ModulePublicationReference checkpoint;
  private final OntologyRecordRef record;
  private final List<HistoricalAttempt> historicalAttempts;

  private OntologyNativeReferenceRecordCorrectionGoal(ObjectNode wire, ModulePublicationReference checkpoint,
      OntologyRecordRef record, List<HistoricalAttempt> historicalAttempts) {
    this.wire = wire.deepCopy();
    this.checkpoint = checkpoint;
    this.record = record;
    this.historicalAttempts = List.copyOf(historicalAttempts);
  }

  public static OntologyNativeReferenceRecordCorrectionGoal parse(ObjectNode value) {
    String version = text(value, "schemaVersion");
    boolean v2 = "ontology-native-record-correction-goal-v2".equals(version);
    if (!v2 && !"ontology-native-record-correction-goal-v1".equals(version)) throw invalid();
    Set<String> rootFields = new HashSet<>(Set.of("schemaVersion", "sourceBasisSha256", "scopeReceiptSha256", "useManifestSha256",
        "originalCheckpoint", "originalRecord", "historicalAttempts"));
    if (v2) rootFields.addAll(Set.of("priorNativeRAttempt", "namedErrors"));
    fields(value, rootFields);
    hash(value, "sourceBasisSha256"); hash(value, "scopeReceiptSha256"); hash(value, "useManifestSha256");
    ObjectNode module = object(value, "originalCheckpoint");
    fields(module, Set.of("address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256"));
    ObjectNode address = object(module, "address");
    fields(address, Set.of("runId", "analysisStepKey", "moduleNumber", "moduleKey"));
    if (!address.path("moduleNumber").isInt()) throw invalid();
    ModulePublicationReference checkpoint = new ModulePublicationReference(
        new AnalysisStepModuleAddress(AnalysisRunId.parse(text(address, "runId")),
            AnalysisStepKey.parse(text(address, "analysisStepKey")), address.path("moduleNumber").intValue(),
            text(address, "moduleKey")),
        ModuleArtifactRoot.parse(text(module, "moduleArtifactRoot")), ModuleReceiptId.parse(text(module, "moduleReceiptId")),
        Sha256Digest.parse(text(module, "moduleReceiptSha256")));
    ObjectNode original = object(value, "originalRecord");
    fields(original, Set.of("taskRef", "category", "path", "responseFingerprint", "inputFingerprint",
        "canonicalPreimageSha256", "rawSha256"));
    OntologyRecordRef record = new OntologyRecordRef(text(original, "taskRef"), text(original, "category"), text(original, "path"));
    if (!"relations".equals(record.category())) throw invalid();
    hash(original, "responseFingerprint"); hash(original, "inputFingerprint");
    hash(original, "canonicalPreimageSha256"); hash(original, "rawSha256");
    JsonNode history = value.get("historicalAttempts");
    if (history == null || !history.isArray() || history.size() > 3) throw invalid();
    List<HistoricalAttempt> attempts = new ArrayList<>();
    Set<String> identities = new HashSet<>();
    for (JsonNode item : history) {
      if (!(item instanceof ObjectNode attempt)) throw invalid();
      fields(attempt, Set.of("priorRunId", "taskKey", "inputFingerprint", "startedSha256", "outcomeSha256",
          "rawSha256", "frozenPlanSha256", "targetSlot"));
      AnalysisRunId priorRunId = AnalysisRunId.parse(text(attempt, "priorRunId"));
      String taskKey = text(attempt, "taskKey");
      String fingerprint = hash(attempt, "inputFingerprint");
      HistoricalAttempt parsed = new HistoricalAttempt(priorRunId, taskKey, fingerprint,
          hash(attempt, "startedSha256"), hash(attempt, "outcomeSha256"), hash(attempt, "rawSha256"),
          hash(attempt, "frozenPlanSha256"), text(attempt, "targetSlot"));
      if (!identities.add(priorRunId.value() + "\n" + taskKey)) throw invalid();
      attempts.add(parsed);
    }
    if (v2) {
      ObjectNode prior = object(value, "priorNativeRAttempt");
      fields(prior, Set.of("priorRunId", "taskRef", "inputFingerprint", "startedSha256", "outcomeSha256", "rawSha256", "frozenConfigSha256", "bindingPath", "canonicalPreimageSha256"));
      AnalysisRunId.parse(text(prior, "priorRunId"));
      if (!record.taskRef().equals(text(prior, "taskRef"))) throw invalid();
      for (String field : List.of("inputFingerprint", "startedSha256", "outcomeSha256", "rawSha256", "frozenConfigSha256", "canonicalPreimageSha256")) hash(prior, field);
      String bindingPath = text(prior, "bindingPath");
      if (!bindingPath.matches("/(?:comparisons|linkResults)/(?:[^/~]|~[01])+/bindings/(?:0|[1-9][0-9]*)")) throw invalid();
      JsonNode errors = value.get("namedErrors");
      if (!(errors instanceof com.fasterxml.jackson.databind.node.ArrayNode array) || array.isEmpty()) throw invalid();
      Set<String> paths = new HashSet<>();
      for (JsonNode item : array) {
        if (!(item instanceof ObjectNode error)) throw invalid();
        fields(error, Set.of("fieldPath", "beforeSha256", "message"));
        String path = text(error, "fieldPath");
        if (!path.startsWith(bindingPath + "/") || !path.matches("(?:/(?:[^/~]|~[01])*)+") || !paths.add(path)) throw invalid();
        hash(error, "beforeSha256"); text(error, "message");
      }
    }
    return new OntologyNativeReferenceRecordCorrectionGoal(value, checkpoint, record, attempts);
  }

  public PriorNativeRAttempt priorNativeRAttempt() {
    if (!wire.has("priorNativeRAttempt")) return null;
    ObjectNode v = object(wire, "priorNativeRAttempt");
    return new PriorNativeRAttempt(AnalysisRunId.parse(text(v, "priorRunId")), text(v, "taskRef"),
        hash(v, "inputFingerprint"), hash(v, "startedSha256"), hash(v, "outcomeSha256"),
        hash(v, "rawSha256"), hash(v, "frozenConfigSha256"), text(v, "bindingPath"), hash(v, "canonicalPreimageSha256"));
  }
  public List<NamedError> namedErrors() {
    if (!wire.has("namedErrors")) return List.of();
    List<NamedError> errors = new ArrayList<>();
    for (JsonNode item : wire.path("namedErrors")) {
      ObjectNode v = (ObjectNode) item;
      errors.add(new NamedError(text(v, "fieldPath"), hash(v, "beforeSha256"), text(v, "message")));
    }
    return List.copyOf(errors);
  }
  public record PriorNativeRAttempt(AnalysisRunId priorRunId, String taskRef, String inputFingerprint,
      String startedSha256, String outcomeSha256, String rawSha256, String frozenConfigSha256,
      String bindingPath, String canonicalPreimageSha256) {}
  public record NamedError(String fieldPath, String beforeSha256, String message) {}

  public ObjectNode toJson() { return wire.deepCopy(); }
  public ModulePublicationReference originalCheckpoint() { return checkpoint; }
  public OntologyRecordRef originalRecord() { return record; }
  public List<HistoricalAttempt> historicalAttempts() { return historicalAttempts; }
  public String sourceBasisSha256() { return hash(wire, "sourceBasisSha256"); }
  public String scopeReceiptSha256() { return hash(wire, "scopeReceiptSha256"); }
  public String useManifestSha256() { return hash(wire, "useManifestSha256"); }
  public String originalRecordHash(String field) { return hash(object(wire, "originalRecord"), field); }
  /** Derivation only; callers must authenticate the goal before using this identity. */
  public String derivedStableIdentity(String sourceBasisKey) {
    return OntologyRecordCorrectionPolicy.identity(sourceBasisKey, record.taskRef(), record.category(),
        null, record.path(), originalRecordHash("canonicalPreimageSha256"));
  }
  public String canonicalSha256() { return sha(CANONICAL.encodeCanonical(wire).copyToByteArray()); }

  public record HistoricalAttempt(AnalysisRunId priorRunId, String taskKey, String inputFingerprint,
      String startedSha256, String outcomeSha256, String rawSha256, String frozenPlanSha256, String targetSlot) {}

  private static ObjectNode object(ObjectNode value, String name) {
    if (!(value.get(name) instanceof ObjectNode object)) throw invalid();
    return object;
  }
  private static String text(ObjectNode value, String name) {
    JsonNode node = value.get(name);
    if (node == null || !node.isTextual() || node.textValue().isBlank()) throw invalid();
    return node.textValue();
  }
  private static String hash(ObjectNode value, String name) {
    String result = text(value, name);
    if (!result.matches("[0-9a-f]{64}")) throw invalid();
    return result;
  }
  private static void fields(ObjectNode value, Set<String> expected) {
    if (value == null) throw invalid();
    Set<String> fields = new HashSet<>(); value.fieldNames().forEachRemaining(fields::add);
    if (!fields.equals(expected)) throw invalid();
  }
  private static String sha(byte[] bytes) {
    try { return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
    catch (NoSuchAlgorithmException unavailable) { throw new IllegalStateException(unavailable); }
  }
  private static IllegalArgumentException invalid() { return new IllegalArgumentException("NATIVE_CORRECTION_GOAL_INVALID"); }
}
