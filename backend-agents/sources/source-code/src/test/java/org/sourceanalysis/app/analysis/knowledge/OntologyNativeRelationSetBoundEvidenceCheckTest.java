package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Contract-only neutral examples; no customer answer or Verified authority is manufactured. */
class OntologyNativeRelationSetBoundEvidenceCheckTest {
  static final String MODE = "review-bound-source-evidence";
  static final String RESPONSE =
      "ontology-native-relation-set-check-response-with-bound-source-evidence";

  static ObjectNode map() throws Exception {
    ObjectNode map = OntologyNativeRelationSetRepairTest.map("CHECK", "check:one");
    map.with("nativeRelationSetPolicy")
        .put("schemaVersion", "ontology-native-relation-set-policy-with-shared-source-quotes");
    return map;
  }

  static ObjectNode input() {
    ObjectNode proposal = OntologyNativeRelationSetRepairTest.proposal()
        .put("schemaVersion", "ontology-native-relation-set-response-with-unit-references");
    OntologyNativeRelationSetRepairTest.removeCoordinates(proposal);
    ObjectNode input = OntologyNativeRelationSetRepairTest.input().put("taskRef", "check:one");
    input.remove(List.of("priorProposal", "errors", "lockedRecordRefs"));
    input.set("actualProposal", proposal);
    input.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    return input;
  }

  static OntologyRefinementInput.PreparedRead prepare(boolean bound) throws Exception {
    ObjectNode map = map();
    if (bound) map.put("nativeRelationSetCheckMode", MODE);
    return OntologyRefinementMaterial.prepareScopedLive("CHECK", input(), map);
  }

  static ObjectNode accepted(OntologyRefinementInput.PreparedRead prepared) {
    ObjectNode result = OntologyNativeRelationSetRepairTest.accepted(prepared);
    for (JsonNode row : result.path("atomicReviews")) ((ObjectNode) row).remove("evidence");
    for (JsonNode row : result.path("relationReviews")) ((ObjectNode) row).remove("evidence");
    result.with("replacementReview").put("subject", "INDEPENDENTLY_ACCEPTED_SUBGRAPH");
    for (JsonNode coverage : result.path("coverageReviews")) {
      // This neutral fixture maps each non-retained old field to its two proposed facts.
      ((ObjectNode) coverage).putArray("acceptedStatementKeys");
    }
    prepared.input().at("/currentRelationSet/originalCoverage").fields().forEachRemaining(entry ->
        ((ObjectNode) result.path("coverageReviews").path(entry.getKey()))
            .set("acceptedStatementKeys", entry.getValue().path("statementKeys").deepCopy()));
    return result;
  }

  @Test
  void explicitCheckJudgesTheSameBoundCandidateWithoutSelectingAnotherSource() throws Exception {
    var legacy = prepare(false);
    var bound = prepare(true);
    assertThat(bound.schema().at("/properties/schemaVersion/const").asText()).isEqualTo(RESPONSE);
    ObjectNode originalInput = bound.input().deepCopy();
    JsonNode subject = originalInput.remove("replacementSubject");
    assertThat(subject.path("subject").asText()).isEqualTo("INDEPENDENTLY_ACCEPTED_SUBGRAPH");
    assertThat(originalInput).isEqualTo(legacy.input());
    ObjectNode presented = (ObjectNode) OntologyNativeRelationSetRepairTest.C
        .parseStrictJson(bound.request().untrustedInputJson());
    presented.remove("replacementSubject");
    assertThat(presented).isEqualTo(OntologyNativeRelationSetRepairTest.C
        .parseStrictJson(legacy.request().untrustedInputJson()));
    assertThat(bound.request().systemInstructions()).isEqualTo(legacy.request().systemInstructions());
    assertThat(bound.schema().path("$defs").has("setEvidence")).isFalse();
    for (JsonNode row : bound.schema().at("/properties/atomicReviews/properties"))
      assertThat(row.path("properties").has("evidence")).isFalse();
    for (JsonNode row : bound.schema().at("/properties/relationReviews/properties")) {
      assertThat(row.path("properties").has("evidence")).isFalse();
      assertThat(row.path("required")).extracting(JsonNode::asText)
          .containsExactly("endpoints", "fieldDirection", "conditions", "evidenceSupport", "reason");
    }
    ObjectNode result = accepted(bound);
    OntologyRefinementMaterial.parseScopedLive(bound, OntologyNativeRelationSetRepairTest.C.encodeCanonical(result));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(bound, result)).isEmpty();
  }

  @Test
  void boundPhysicalEvidenceNeverForcesSemanticAcceptance() throws Exception {
    var bound = prepare(true);
    ObjectNode wrongEndpoint = accepted(bound);
    wrongEndpoint.with("relationReviews").with("r1")
        .put("endpoints", "REJECT").put("reason", "Selected object has a different role");
    OntologyRefinementMaterial.parseScopedLive(bound,
        OntologyNativeRelationSetRepairTest.C.encodeCanonical(wrongEndpoint));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(bound, wrongEndpoint)).isNotEmpty();
    ObjectNode unsupported = accepted(bound);
    unsupported.with("relationReviews").with("r1").put("evidenceSupport", "REJECT");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(bound, unsupported)).isNotEmpty();
    ObjectNode uncovered = accepted(bound);
    ((ObjectNode) uncovered.at("/coverageReviews/~1meaning")).put("decision", "NEEDS_SOURCE");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(bound, uncovered)).isNotEmpty();
  }

  @Test
  void legacyCheckStillRequiresItsOwnEvidenceAndCannotConsumeNewResponse() throws Exception {
    var old = prepare(false);
    assertThat(old.schema().at("/properties/schemaVersion/const").asText())
        .isEqualTo("ontology-native-relation-set-check-with-unit-references");
    ObjectNode review = OntologyNativeRelationSetRepairTest.accepted(old);
    for (JsonNode atom : review.path("atomicReviews")) ((ObjectNode) atom).putArray("evidence");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(old, review)).isNotEmpty();
    assertThatThrownBy(() -> OntologyRefinementMaterial.parseScopedLive(old,
        OntologyNativeRelationSetRepairTest.C.encodeCanonical(accepted(prepare(true)))))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void newCheckStillAuthenticatesSourcesAndProgramGeneratedSubject() throws Exception {
    ObjectNode map = map().put("nativeRelationSetCheckMode", MODE);
    ObjectNode drifted = input();
    ((ObjectNode) drifted.at("/sourceUnits/0")).put("text", "Changed physical source");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CHECK", drifted, map))
        .isInstanceOf(IllegalArgumentException.class);
    var bound = prepare(true);
    ObjectNode injected = bound.input().deepCopy();
    injected.with("replacementSubject").put("subject", "WHOLE_SET");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CHECK", injected, map))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode unknown = map().put("nativeRelationSetCheckMode", "guess-new-mode");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CHECK", input(), unknown))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode legacyPolicy = OntologyNativeRelationSetRepairTest.map("CHECK", "check:one")
        .put("nativeRelationSetCheckMode", MODE);
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CHECK", input(), legacyPolicy))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode correctMap = map().put("nativeRelationSetCheckMode", MODE);
    correctMap.with("scopedReadingTask").put("stage", "CORRECT").put("taskKey", "repair:one");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CORRECT",
        OntologyNativeRelationSetRepairTest.input(), correctMap))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void optionalRejectedNewFacetDoesNotInvalidateTheExplicitAcceptedSubject() throws Exception {
    var bound = prepare(true);
    ObjectNode review = accepted(bound);
    for (JsonNode atom : bound.input().path("atoms"))
      if ("RELATION_FACET".equals(atom.at("/value/statement/kind").asText()))
        review.with("atomicReviews").with(atom.path("atomRef").asText())
            .put("decision", "REJECT").put("reason", "The extra joint condition is not supported");
    OntologyRefinementMaterial.parseScopedLive(bound,
        OntologyNativeRelationSetRepairTest.C.encodeCanonical(review));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(bound, review)).isEmpty();
    assertThat(bound.input().at("/currentRelationSet/facets")).hasSize(1);
    assertThat(bound.input().at("/actualProposal/questionAnswers/issue:one/items")).hasSize(3);
  }

  @Test
  void acceptedFacetCannotRetainARejectedOwnerAndCoverageCannotInventAKey() throws Exception {
    var bound = prepare(true);
    ObjectNode review = accepted(bound);
    for (JsonNode atom : bound.input().path("atoms"))
      if ("r2".equals(atom.at("/value/statement/localKey").asText()))
        review.with("atomicReviews").with(atom.path("atomRef").asText()).put("decision", "REJECT");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(bound, review)).isNotEmpty();
    ObjectNode unknown = accepted(bound);
    ((ObjectNode) unknown.at("/coverageReviews/~1meaning")).withArray("acceptedStatementKeys").add("unknown");
    assertThatThrownBy(() -> OntologyRefinementMaterial.parseScopedLive(bound,
        OntologyNativeRelationSetRepairTest.C.encodeCanonical(unknown)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void capturedNewPresentationReopensWithoutTreatingGeneratedSubjectAsOriginalInput() throws Exception {
    var bound = prepare(true);
    ObjectNode visible = (ObjectNode) OntologyNativeRelationSetRepairTest.C
        .parseStrictJson(bound.request().untrustedInputJson());
    ObjectNode map = map().put("nativeRelationSetCheckMode", MODE);
    assertThat(OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(visible, map))
        .isEqualTo(input());
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CHECK", visible, map)
        .request().untrustedInputJson()).isEqualTo(bound.request().untrustedInputJson());
    ObjectNode stale = bound.input().deepCopy();
    stale.with("currentRelationSet").withArray("relations").remove(0);
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CHECK", stale, map))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void retainedFieldMenuRequiresTheActualCandidateToKeepThatFieldUnresolved() throws Exception {
    ObjectNode input=input();
    ObjectNode proposal=(ObjectNode)input.path("actualProposal");
    ((ObjectNode)proposal.at("/questionAnswers/issue:one/originalCoverage/~1nature"))
        .put("disposition","RETAINED_UNRESOLVED").putArray("statementKeys");
    ((ObjectNode)proposal.at("/questionAnswers/issue:one/originalCoverage/~1limitations"))
        .put("disposition","CORRECTED_WITH_EVIDENCE").putArray("statementKeys").add("r1");
    input.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode map=map().put("nativeRelationSetCheckMode",MODE);
    var prepared=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map);
    assertThat(prepared.input().at("/replacementSubject/retainedOriginalFieldPaths"))
        .extracting(JsonNode::asText).containsExactly("/nature");
    ObjectNode visible=(ObjectNode)OntologyNativeRelationSetRepairTest.C
        .parseStrictJson(prepared.request().untrustedInputJson());
    assertThat(OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(visible,map))
        .isEqualTo(input);
    visible.with("replacementSubject").withArray("retainedOriginalFieldPaths").add("/limitations");
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(visible,map))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
