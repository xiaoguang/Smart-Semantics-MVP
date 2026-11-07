package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

class OntologyScopedRelationHistoryTest {
  @Test void originalThreePlusOneIsReadOnlyAndNeverDispatchAuthority() {
    ObjectNode receipt = OntologyReviewedComposition.authenticateSupplementalHistory(bundle());
    assertThat(receipt.path("originalStarts").asInt()).isEqualTo(3);
    assertThat(receipt.path("supplementalStarts").asInt()).isEqualTo(1);
    assertThat(receipt.path("newStartsAllowed").asInt()).isZero();
    assertThat(receipt.path("authorizationState").asText()).isEqualTo("RECORDED_TEXT_NOT_INDEPENDENT_AUTHORITY");
    assertThat(receipt.path("nativeStates").get(0).asText()).isEqualTo("FAILED");
  }
  @Test void changedTargetOrRequestOrUnknownTerminalCannotGainFourthNativeStart() {
    ObjectNode b = bundle(); var grant = OntologyReviewedCompositionTest.decoded((ObjectNode)b.path("grant"), "original");
    grant.put("stableIdentity", "another-target"); OntologyReviewedCompositionTest.transport((ObjectNode)b.path("grant"), "original", grant);
    final var wrongTarget = b;
    assertThatThrownBy(() -> OntologyReviewedComposition.authenticateSupplementalHistory(wrongTarget)).isInstanceOf(IllegalArgumentException.class);
    b = bundle(); var terminal = OntologyReviewedCompositionTest.decoded((ObjectNode)b.path("terminal"),"original");
    terminal.put("state", "STARTED"); OntologyReviewedCompositionTest.transport((ObjectNode)b.path("terminal"),"original",terminal);
    var receipt = OntologyReviewedComposition.authenticateSupplementalHistory(b);
    assertThat(receipt.path("terminalState").asText()).isEqualTo("UNKNOWN_STARTED_NO_RESEND");
    assertThat(receipt.path("newStartsAllowed").asInt()).isZero();
  }
  static ObjectNode bundle() {
    var n = OntologyReviewedCompositionTest.N;
    var b = n.objectNode().put("schemaVersion", "ontology-saved-supplemental-history-v1").put("stableIdentity", "stable-target");
    var old = n.objectNode().put("stableIdentity", "stable-target");
    old.putArray("starts").addObject().put("taskRef", "first").put("state", "FAILED");
    old.withArray("starts").addObject().put("taskRef", "second").put("state", "SUCCEEDED");
    old.withArray("starts").addObject().put("taskRef", "third").put("state", "SUCCEEDED");
    OntologyReviewedCompositionTest.transport(b.putObject("oldHistory"),"original",old);
    var grant = n.objectNode().put("schemaVersion", "inventory-explicit-supplemental-grant-v1")
        .put("stableIdentity", "stable-target").put("oldHistorySha256",b.at("/oldHistory/originalSha256").asText())
        .put("originalUsed",3).put("maxAdditionalStarts",1).put("cohortId","cohort").put("userAuthorization","recorded user message")
        .put("originalSharedMaxStarts",495).put("sourceBasis","source").put("baseCatalogSha256","b".repeat(64)).put("officialPublicationAllowed",false);
    OntologyReviewedCompositionTest.transport(b.putObject("grant"),"original",grant);
    var request = n.objectNode().put("taskId","supplemental-task");
    OntologyReviewedCompositionTest.transport(b.putObject("actualRequest"),"original",request);
    var reservation = grant.deepCopy().put("requestSha256",b.at("/actualRequest/originalSha256").asText()).put("requestKey","request-key");
    reservation.putObject("sharedBefore").put("cohortId","cohort").put("reservedStarts",10).put("maxStarts",495);
    reservation.putObject("sharedAfter").put("cohortId","cohort").put("reservedStarts",11).put("maxStarts",495);
    reservation.putObject("sharedReservation").put("cohortId","cohort").put("requestKey","request-key").put("startNumber",11);
    OntologyReviewedCompositionTest.transport(b.putObject("reservation"),"original",reservation);
    var finish = n.objectNode().put("stableIdentity","stable-target").put("cohortId","cohort").put("requestKey","request-key");
    finish.putObject("after").put("reservedStarts",11).put("cohortId","cohort").put("maxStarts",495);
    OntologyReviewedCompositionTest.transport(b.putObject("finish"),"original",finish);
    var terminal = n.objectNode().put("schemaVersion","ontology-thin-model-call-terminal-v1")
        .put("taskId","supplemental-task").put("state","SUCCEEDED").put("requestStarted",true).put("requestEnded",true);
    OntologyReviewedCompositionTest.transport(b.putObject("terminal"),"original",terminal);
    return b;
  }
}
