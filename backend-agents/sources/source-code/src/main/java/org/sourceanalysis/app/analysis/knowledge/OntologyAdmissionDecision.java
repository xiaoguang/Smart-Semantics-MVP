package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Set;

/** Closed, response-bound admission state for an ontology catalog. */
public record OntologyAdmissionDecision(
    String responseFingerprint,
    String scopeFingerprint,
    String contractVersion,
    String decision,
    String reviewBasis) {
  private static final Set<String> DECISIONS =
      Set.of("CANDIDATE_UNREVIEWED", "USER_REVIEWED", "SOURCE_REVIEWED");
  private static final Set<String> BASES =
      Set.of("UNREVIEWED", "FIXTURE_REVIEW", "USER_REVIEW", "SOURCE_REVIEW");

  public OntologyAdmissionDecision {
    if (!digest(responseFingerprint)
        || !digest(scopeFingerprint)
        || !"ontology-response-v1".equals(contractVersion)
        || !DECISIONS.contains(decision)
        || !BASES.contains(reviewBasis)
        || ("CANDIDATE_UNREVIEWED".equals(decision)
            && !("UNREVIEWED".equals(reviewBasis) || "FIXTURE_REVIEW".equals(reviewBasis)))
        || ("USER_REVIEWED".equals(decision) && !"USER_REVIEW".equals(reviewBasis))
        || ("SOURCE_REVIEWED".equals(decision) && !"SOURCE_REVIEW".equals(reviewBasis))) {
      throw new IllegalArgumentException("ontology admission decision is invalid");
    }
  }

  public ObjectNode toJson() {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("responseFingerprint", responseFingerprint);
    value.put("scopeFingerprint", scopeFingerprint);
    value.put("contractVersion", contractVersion);
    value.put("decision", decision);
    value.put("reviewBasis", reviewBasis);
    return value;
  }

  public static OntologyAdmissionDecision fromJson(ObjectNode value) {
    if (value == null || value.size() != 5) {
      throw new IllegalArgumentException("ontology admission decision is invalid");
    }
    return new OntologyAdmissionDecision(
        text(value, "responseFingerprint"),
        text(value, "scopeFingerprint"),
        text(value, "contractVersion"),
        text(value, "decision"),
        text(value, "reviewBasis"));
  }

  /** A review, including FIXTURE_REVIEW, is never transferable to another response or scope. */
  public boolean matches(
      String expectedResponse, String expectedScope, String expectedContractVersion) {
    return responseFingerprint.equals(expectedResponse)
        && scopeFingerprint.equals(expectedScope)
        && contractVersion.equals(expectedContractVersion);
  }

  private static boolean digest(String value) {
    return value != null && value.matches("[0-9a-f]{64}");
  }

  private static String text(ObjectNode value, String name) {
    JsonNode field = value.get(name);
    if (field == null || !field.isTextual() || field.textValue().isBlank()) {
      throw new IllegalArgumentException("ontology admission decision is invalid");
    }
    return field.textValue();
  }
}
