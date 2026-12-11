package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Checks evidence-only revision continuity; source and publication authority stay with the Reader. */
class OntologySavedReferenceDefinitionTransitionTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String RECORD = "entity:holder";

  @Test
  void replaysTheAuthenticatedEvidenceOnlyRevisionWithoutChangingTheDefinition() {
    Fixture f = fixture();

    OntologyReviewedComposition.verifySavedReferenceDefinitionTransition(
        RECORD, f.original(), f.current(), f.amendment());
  }

  @Test
  void rejectsHiddenBusinessChangesUnacceptedAmendmentsAndWrongPreimages() {
    Fixture f = fixture();
    ObjectNode changedBusinessDefinition = f.current().deepCopy();
    changedBusinessDefinition.put("meaning", "A business change hidden beside evidence repair");
    ObjectNode changedBusinessAmendment = f.amendment().deepCopy();
    updateCurrentDigests(changedBusinessAmendment, changedBusinessDefinition);
    assertRejected(f.original(), changedBusinessDefinition, changedBusinessAmendment);

    ObjectNode unaccepted = f.amendment().deepCopy().put("disposition", "CANDIDATE");
    assertRejected(f.original(), f.current(), unaccepted);

    ObjectNode wrongPreimage = f.amendment().deepCopy().put("beforeSha256", "0".repeat(64));
    assertRejected(f.original(), f.current(), wrongPreimage);

    ObjectNode wrongUnit = f.amendment().deepCopy();
    ((ObjectNode) wrongUnit.at("/changes/~1evidence~10")).put("unitRef", "native-source:other::slice");
    assertRejected(f.original(), f.current(), wrongUnit);

    ObjectNode reversedRange = f.amendment().deepCopy();
    ObjectNode locator = (ObjectNode) reversedRange.at("/changes/~1evidence~10");
    locator.put("startLine", 3).put("endLine", 2);
    assertRejected(f.original(), f.current(), reversedRange);
  }

  private static Fixture fixture() {
    ObjectNode original = N.objectNode()
        .put("businessName", "Receipt")
        .put("meaning", "A received goods header")
        .put("entityType", "BUSINESS_OBJECT");
    ArrayNode priorEvidence = original.putArray("evidence");
    ObjectNode current = original.deepCopy();
    ArrayNode currentEvidence = current.putArray("evidence");
    ObjectNode changes = N.objectNode();
    for (int index = 0; index < 7; index++) {
      ObjectNode prior = evidence("native-source:previous-" + index, "previous excerpt " + index);
      String currentSource = "native-source:receipt-service-" + index;
      ObjectNode accepted = evidence(currentSource, "source-backed excerpt " + index);
      priorEvidence.add(prior);
      currentEvidence.add(accepted);
      changes.set("/evidence/" + index, sourceLocator(currentSource + "::slice", index + 1, index + 1));
    }

    ObjectNode amendment = N.objectNode()
        .put("recordRef", RECORD)
        .put("disposition", "ADOPTED")
        .put("beforeSha256", hash(original))
        .put("afterSha256", hash(current));
    amendment.set("changes", changes);
    amendment.putObject("independentReview").put("decision", "ACCEPT");
    ObjectNode recordReview = amendment.putObject("recordReview")
        .put("recordRef", RECORD)
        .put("decision", "ACCEPT")
        .put("valueSha256", hash(current));
    recordReview.putArray("remainingIssues");
    recordReview.putObject("knownIssueDispositions");
    return new Fixture(original, current, amendment);
  }

  private static ObjectNode evidence(String sourceRef, String quote) {
    return N.objectNode()
        .put("sourceRef", sourceRef)
        .put("quote", quote)
        .put("contextBefore", "preceding source context")
        .put("contextAfter", "following source context");
  }

  private static ObjectNode sourceLocator(String unitRef, int startLine, int endLine) {
    return N.objectNode().put("unitRef", unitRef).put("startLine", startLine).put("endLine", endLine);
  }

  private static void updateCurrentDigests(ObjectNode amendment, ObjectNode current) {
    amendment.put("afterSha256", hash(current));
    ((ObjectNode) amendment.path("recordReview")).put("valueSha256", hash(current));
  }

  private static void assertRejected(ObjectNode original, ObjectNode current, ObjectNode amendment) {
    assertThatThrownBy(() -> OntologyReviewedComposition.verifySavedReferenceDefinitionTransition(
        RECORD, original, current, amendment))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static String hash(JsonNode value) {
    byte[] bytes = JSON.encodeCanonical(value).copyToByteArray();
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private record Fixture(ObjectNode original, ObjectNode current, ObjectNode amendment) {}
}
