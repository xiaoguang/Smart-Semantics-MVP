package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** A non-executable field proposal derived from one actual saved validator diagnostic. */
public final class OntologyCorrectionDraft {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private final ObjectNode value;

  private OntologyCorrectionDraft(ObjectNode value) {
    this.value = value.deepCopy();
  }

  /** Uses the validator's own response and diagnostics, never a caller-authored error list. */
  public static List<OntologyCorrectionDraft> fromValidation(OntologyUseValidationReport report) {
    Objects.requireNonNull(report, "validation report");
    OntologyUseResponse response = report.response().orElseThrow(OntologyCorrectionDraft::missingResponse);
    return extract(response, report.toJson(), "VALIDATOR_DIAGNOSTIC");
  }

  /**
   * Projects a selected persisted outcome. Its caller must authenticate the containing publication;
   * this method verifies the outcome's response identity, not the origin or replay of its report.
   */
  public static List<OntologyCorrectionDraft> fromPublishedOutcome(OntologyUsePublishedOutcome outcome) {
    Objects.requireNonNull(outcome, "published outcome");
    OntologyUseResponse response = outcome.response().orElseThrow(OntologyCorrectionDraft::missingResponse);
    return extract(response, outcome.validation(), "SAVED_VALIDATION_DIAGNOSTIC");
  }

  /** Returns a detached read-only projection; it cannot be dispatched as a correction goal. */
  public ObjectNode toJson() {
    return value.deepCopy();
  }

  private static List<OntologyCorrectionDraft> extract(
      OntologyUseResponse response, ObjectNode report, String originSource) {
    JsonNode diagnostics = report.get("diagnostics");
    if (!(diagnostics instanceof ArrayNode)) throw invalid();
    ObjectNode body = response.toJson();
    List<OntologyRecordRef> records = OntologyUsePrerequisites.completeRecordDirectory(
        response.taskRef(), response.kind(), body);
    String responseFingerprint = OntologyUseJobOutcome.sha(response.canonicalJson().copyToByteArray());
    List<OntologyCorrectionDraft> result = new ArrayList<>();
    for (JsonNode raw : diagnostics) {
      if (!(raw instanceof ObjectNode issue) || !validIssue(issue)) throw invalid();
      String path = issue.path("targetRef").isTextual() ? issue.path("targetRef").textValue() : "";
      OntologyRecordRef target = null;
      if (OntologyRecordRef.isCanonicalPointer(path) && !body.at(path).isMissingNode()) {
        List<OntologyRecordRef> matching = records.stream()
            .filter(ref -> path.startsWith(ref.path() + "/"))
            .sorted(Comparator.comparingInt((OntologyRecordRef ref) -> ref.path().length()).reversed())
            .toList();
        if (!matching.isEmpty() && (matching.size() == 1
            || matching.get(0).path().length() > matching.get(1).path().length())) {
          target = matching.get(0);
        }
      }
      OntologyRecordRef relation = null;
      boolean blocked = target == null;
      if ("ONTOLOGY_REFERENCE_V2_LINK_CONTRADICTION".equals(issue.path("code").textValue())) {
        String suffix = "/linkAssessment/state";
        String binding = path.endsWith(suffix) ? path.substring(0, path.length() - suffix.length()) : "";
        if (response.kind() == OntologyUseKind.REFERENCE
            && binding.matches("/linkResults/[^/]+/bindings/(0|[1-9][0-9]*)")
            && target != null && "linkAssessment".equals(target.category())
            && target.path().equals(binding + "/linkAssessment")
            && !hasBindingError(diagnostics, binding)) {
          String relationPath = binding + "/relation";
          relation = records.stream().filter(ref -> "relations".equals(ref.category())
              && ref.path().equals(relationPath)).findFirst().orElse(null);
        }
        blocked = relation == null;
      }
      if ("ONTOLOGY_REFERENCE_V2_BINDING_INVALID".equals(issue.path("code").textValue())) {
        blocked = true;
      }
      ObjectNode draft = JSON.objectNode();
      draft.put("schemaVersion", "ontology-correction-draft-v1");
      draft.put("dispatchAllowed", false);
      draft.put("state", blocked ? "BLOCKED_AMBIGUOUS_DIAGNOSTIC" : "NAMED_FIELD");
      draft.set("diagnostic", issue.deepCopy());
      if (blocked || target == null) draft.putNull("targetRecord");
      else draft.set("targetRecord", target.toJson());
      if (relation == null) draft.putNull("affectedRelation");
      else draft.set("affectedRelation", relation.toJson());
      draft.put("targetKind", blocked ? "UNRESOLVED" : target.category());
      draft.put("originKind", response.kind().name() + "_RESPONSE");
      draft.put("originSource", originSource);
      ObjectNode locator = draft.putObject("sourceLocator");
      locator.put("taskRef", response.taskRef());
      locator.put("kind", response.kind().name());
      locator.put("responseFingerprint", responseFingerprint);
      ArrayNode blockers = draft.putArray("blockers");
      blockers.add("ORIGIN_NOT_VERIFIED");
      blockers.add("ORIGINAL_STABLE_ID_NOT_VERIFIED");
      blockers.add("BUDGET_NOT_VERIFIED");
      blockers.add("SOURCE_NOT_SELECTED");
      result.add(new OntologyCorrectionDraft(draft));
    }
    return List.copyOf(result);
  }

  private static boolean hasBindingError(JsonNode diagnostics, String binding) {
    for (JsonNode issue : diagnostics) {
      if ("ONTOLOGY_REFERENCE_V2_BINDING_INVALID".equals(issue.path("code").asText())
          && binding.equals(issue.path("targetRef").asText())
          && "ERROR".equals(issue.path("severity").asText())) return true;
    }
    return false;
  }

  private static boolean validIssue(ObjectNode issue) {
    if (issue.size() != 7 || !issue.path("layer").isTextual() || !issue.path("code").isTextual()
        || issue.path("code").textValue().isBlank() || !"ERROR".equals(issue.path("severity").textValue())
        || !nullableText(issue.get("targetRef")) || !nullableText(issue.get("expected"))
        || !nullableText(issue.get("actual")) || !issue.path("sourceRefs").isArray()) return false;
    for (JsonNode ref : issue.path("sourceRefs")) if (!ref.isTextual()) return false;
    return true;
  }

  private static boolean nullableText(JsonNode node) {
    return node != null && (node.isNull() || node.isTextual());
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("CORRECTION_DRAFT_DIAGNOSTICS_INVALID");
  }

  private static IllegalArgumentException missingResponse() {
    return new IllegalArgumentException("CORRECTION_DRAFT_RESPONSE_UNAVAILABLE");
  }

}
