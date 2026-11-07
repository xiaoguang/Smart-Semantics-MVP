package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModulePublicationReference;

/** Pure exact acceptance data checks; no current-target, source, history or adoption authority. */
final class OntologyCurrentPatchAcceptance {
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> FIELDS = Set.of("schemaVersion", "decisionId", "decision",
      "sourceRole", "author", "reason", "stableIdentity", "currentCheckpoint",
      "currentEditBeforeSha256", "viewBeforeSha256", "candidate", "allowedChangedPaths",
      "sourceReceiptsSha256");

  private OntologyCurrentPatchAcceptance() {}

  /** Parses declarations only; these facts do not authorize or authenticate an adoption. */
  static ParsedAcceptanceFacts precheckDeclaration(ObjectNode acceptance, ObjectNode plannedCandidate,
      String expectedAuthor, String expectedCurrentEditBeforeSha256, String expectedViewBeforeSha256) {
    try {
      ParsedAcceptanceFacts facts = parseDeclaration(acceptance, expectedAuthor);
      requireCandidateDeclaration(plannedCandidate);
      require(facts.candidate().equals(plannedCandidate)
          && facts.currentEditBeforeSha256().equals(expectedCurrentEditBeforeSha256)
          && facts.viewBeforeSha256().equals(expectedViewBeforeSha256));
      return facts;
    } catch (IllegalArgumentException malformed) {
      throw new IllegalArgumentException("CURRENT_ACCEPTANCE_DECLARATION_INVALID");
    }
  }

  private static ParsedAcceptanceFacts parseDeclaration(ObjectNode acceptance, String expectedAuthor) {
    requireFields(acceptance, FIELDS);
    require("ontology-current-record-acceptance-v1".equals(text(acceptance, "schemaVersion")));
    text(acceptance, "decisionId");
    require(Set.of("APPLY", "DEFER", "REJECT").contains(text(acceptance, "decision")));
    require("OPERATOR_ACCEPTANCE".equals(text(acceptance, "sourceRole")));
    require(expectedAuthor != null && !expectedAuthor.isBlank()
        && expectedAuthor.equals(text(acceptance, "author")));
    text(acceptance, "reason");
    String stableIdentity = hash(acceptance, "stableIdentity");
    String currentBefore = hash(acceptance, "currentEditBeforeSha256");
    String viewBefore = hash(acceptance, "viewBeforeSha256");
    ModulePublicationReference checkpoint = OntologyPublicationSupport.metadataModuleReference(
        object(acceptance, "currentCheckpoint"));
    ObjectNode binding = object(acceptance, "candidate");
    requireCandidateDeclaration(binding);
    hash(acceptance, "sourceReceiptsSha256");
    List<String> paths = declaredPaths(acceptance.get("allowedChangedPaths"));
    return new ParsedAcceptanceFacts(stableIdentity, currentBefore, viewBefore, checkpoint, binding, paths);
  }

  private static void requireCandidateDeclaration(ObjectNode binding) {
    requireFields(binding, Set.of("runId", "taskKey", "inputFingerprint", "outcomeSha256", "rawSha256", "afterSha256"));
    AnalysisRunId.parse(text(binding, "runId"));
    text(binding, "taskKey");
    for (String field : List.of("inputFingerprint", "outcomeSha256", "rawSha256", "afterSha256")) hash(binding, field);
  }

  private record ParsedAcceptanceFacts(String stableIdentity, String currentEditBeforeSha256,
      String viewBeforeSha256, ModulePublicationReference checkpoint, ObjectNode candidate,
      List<String> allowedChangedPaths) {
    private ParsedAcceptanceFacts {
      candidate = candidate.deepCopy();
      allowedChangedPaths = List.copyOf(allowedChangedPaths);
    }
    @Override public ObjectNode candidate() { return candidate.deepCopy(); }
  }

  /** frozenAuthor must come from the independently frozen operator declaration, not this file. */
  static Decision verify(CurrentPolicy policy, OntologySavedCurrentPatch.Candidate candidate,
      ObjectNode acceptance, String frozenAuthor) {
    if (policy == null || candidate == null) throw invalid();
    ParsedAcceptanceFacts facts = parseDeclaration(acceptance, frozenAuthor);
    candidate.requirePolicy(policy);
    String decision = text(acceptance, "decision");
    require(policy.originAnchor().stableIdentity().equals(facts.stableIdentity())
        && policy.currentBaseline().currentEditBefore().recordSha256()
            .equals(facts.currentEditBeforeSha256())
        && policy.currentBaseline().viewBefore().recordSha256()
            .equals(facts.viewBeforeSha256()));
    require(policy.currentBaseline().viewBefore().checkpoint().equals(facts.checkpoint()));
    ObjectNode binding = facts.candidate();
    require(candidate.runId().value().equals(text(binding, "runId"))
        && candidate.taskKey().equals(text(binding, "taskKey"))
        && candidate.inputFingerprint().equals(hash(binding, "inputFingerprint"))
        && candidate.outcomeSha256().equals(hash(binding, "outcomeSha256"))
        && candidate.rawSha256().equals(hash(binding, "rawSha256"))
        && candidate.afterSha256().equals(hash(binding, "afterSha256")));
    String receiptsHash = OntologyPublicationSupport.sha256Hex(
        CANONICAL.encodeCanonical(candidate.sourceReceipts()).copyToByteArray());
    require(receiptsHash.equals(hash(acceptance, "sourceReceiptsSha256")));
    List<String> paths = facts.allowedChangedPaths();
    for (String path : paths) require(allowedPath(path, policy));
    if ("APPLY".equals(decision)) require(paths.containsAll(candidate.changedFields()));
    return new Decision(acceptance, paths);
  }

  /** Records only the exact acceptance data; it neither applies a PATCH nor certifies a person. */
  static final class Decision {
    private final ObjectNode wire;
    private final List<String> allowedChangedPaths;

    private Decision(ObjectNode wire, List<String> allowedChangedPaths) {
      this.wire = wire.deepCopy();
      this.allowedChangedPaths = List.copyOf(allowedChangedPaths);
    }

    String decisionId() { return wire.path("decisionId").textValue(); }
    String decision() { return wire.path("decision").textValue(); }
    String sourceRole() { return wire.path("sourceRole").textValue(); }
    String author() { return wire.path("author").textValue(); }
    String reason() { return wire.path("reason").textValue(); }
    List<String> allowedChangedPaths() { return allowedChangedPaths; }
    ObjectNode toJson() { return wire.deepCopy(); }
  }

  private static List<String> declaredPaths(JsonNode node) {
    if (!(node instanceof ArrayNode array)) throw invalid();
    List<String> result = new ArrayList<>();
    Set<String> unique = new HashSet<>();
    for (JsonNode value : array) {
      if (!value.isTextual()) throw invalid();
      String path = value.textValue();
      require(!path.isBlank() && unique.add(path));
      result.add(path);
    }
    return List.copyOf(result);
  }

  private static boolean allowedPath(String path, CurrentPolicy policy) {
    for (String field : policy.permissions().allowedPatchFields()) {
      if (!"connections".equals(field)) {
        if (("/" + field).equals(path)) return true;
      } else if (path.startsWith("/connections/")) {
        String index = path.substring("/connections/".length());
        if (!index.matches("0|[1-9][0-9]*")) return false;
        try { return policy.permissions().editableConnectionIndices().contains(Integer.parseInt(index)); }
        catch (NumberFormatException invalidIndex) { return false; }
      }
    }
    return false;
  }

  private static ObjectNode object(ObjectNode value, String field) {
    if (!(value.get(field) instanceof ObjectNode object)) throw invalid();
    return object;
  }

  private static String text(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isTextual() || node.textValue().isBlank()) throw invalid();
    return node.textValue();
  }

  private static String hash(ObjectNode value, String field) {
    String hash = text(value, field);
    require(hash.matches("[0-9a-f]{64}"));
    return hash;
  }

  private static void requireFields(ObjectNode value, Set<String> expected) {
    if (value == null) throw invalid();
    Set<String> actual = new HashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    require(actual.equals(expected));
  }

  private static void require(boolean valid) { if (!valid) throw invalid(); }
  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("CURRENT_PATCH_ACCEPTANCE_MISMATCH");
  }
}
