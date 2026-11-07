package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import org.junit.jupiter.api.Test;

final class OntologyOptionalEvidenceLocationTest {
  @Test
  void unboundNavigationUseDoesNotProveOwnershipOfAFreeQuote() {
    var c = OntologyValidationFixture.preparedCase();
    ObjectNode input = c.packet().input();
    input.withArray("uses").addObject().put("useRef", "unbound-use").put("role", "NAVIGATION");
    var uses = new java.util.LinkedHashSet<>(c.packet().useRefs());
    uses.add("unbound-use");
    var packet =
        new OntologyReadingPacket(
            c.packet().taskRef(),
            c.packet().taskKind(),
            c.packet().entryIds(),
            input,
            c.packet().sourceMap(),
            c.packet().materialRefs(),
            uses,
            c.packet().locationRefs(),
            c.packet().declarationRefs());
    var prepared =
        new OntologyRequestFactory()
            .prepare(
                packet,
                FirstRoundInputs.none(),
                OntologyT03T04T05Fixture.profile(1_000_000, 1_000_000));
    ObjectNode response = withoutLocation(OntologyValidationFixture.validResponse(c));
    ((ObjectNode) response.withArray("evidenceSelections").get(0)).put("useRef", "unbound-use");
    OntologyValidationFixture.assertCode(
        new OntologyResultValidator().validate(prepared, OntologyValidationFixture.bytes(response)),
        "ONTOLOGY_REFERENCE_INVALID");
  }

  private static final List<String> LOCATION_FIELDS =
      List.of(
          "sourceLocationRefs",
          "assignmentLocationRefs",
          "useLocationRefs",
          "unclassifiedLocationRefs");

  @Test
  void resolvesWholeMaterialQuoteWithoutLocationRef() {
    var c = OntologyValidationFixture.preparedCase();
    ObjectNode response = withoutLocation(OntologyValidationFixture.validResponse(c));
    ObjectNode selection = (ObjectNode) response.withArray("evidenceSelections").get(0);
    String materialRef = selection.path("materialRef").asText();
    String useRef = selection.path("useRef").asText();
    String quote = selection.path("quote").asText();

    OntologyValidationReport report = OntologyValidationFixture.validate(c, response);

    assertThat(report.contractComplete()).isTrue();
    assertThat(report.toJson().path("resolvedSelections").size()).isGreaterThan(0);
    JsonNode span = report.toJson().path("resolvedSelections").get(0);
    assertThat(span.path("materialRef").asText()).isEqualTo(materialRef);
    assertThat(span.path("useRef").asText()).isEqualTo(useRef);
    assertThat(span.path("locationRef").isNull()).isTrue();
    assertThat(span.path("startOffsetUtf16").asInt())
        .isEqualTo(OntologyValidationFixture.BODY.indexOf(quote));
    assertThat(span.path("lengthUtf16").asInt()).isEqualTo(quote.length());
    assertThat(selection.path("locationRef").isNull()).isTrue();
  }

  @Test
  void doesNotProjectNullLocationIntoDerivedQuantityLocations() {
    var c = OntologyValidationFixture.preparedCase();
    ObjectNode response = withoutLocation(OntologyValidationFixture.quantityResponse(c));

    OntologyValidationReport report = OntologyValidationFixture.validate(c, response);

    assertThat(report.contractComplete()).isTrue();
    assertThat(report.toJson().path("derivedQuantityLocations").size()).isGreaterThan(0);
    for (JsonNode quantity : report.toJson().path("derivedQuantityLocations")) {
      for (String field : LOCATION_FIELDS) {
        for (JsonNode location : quantity.path(field)) {
          assertThat(location.isTextual()).isTrue();
          assertThat(location.asText()).isNotBlank();
          assertThat(c.packet().locationRefs()).contains(location.asText());
        }
      }
    }
    assertThat(response.path("evidenceSelections").get(0).path("locationRef").isNull()).isTrue();
  }

  @Test
  void rejectsWrongOwnerAmbiguousAndNoncontiguousOptionalSelections() {
    var c = OntologyValidationFixture.preparedCase();
    ObjectNode valid = OntologyValidationFixture.validResponse(c);
    ObjectNode original = (ObjectNode) valid.withArray("evidenceSelections").get(0);
    String materialRef = original.path("materialRef").asText();
    String wrongUse =
        c.packet().useRefs().stream()
            .filter(use -> !ownsMaterial(c.packet().input(), use, materialRef))
            .findFirst()
            .orElseThrow(() -> new AssertionError("fixture must expose a non-owning use"));

    ObjectNode wrongOwner = withoutLocation(OntologyValidationFixture.validResponse(c));
    ((ObjectNode) wrongOwner.withArray("evidenceSelections").get(0)).put("useRef", wrongUse);

    ObjectNode ambiguous = withoutLocation(OntologyValidationFixture.validResponse(c));
    ((ObjectNode) ambiguous.withArray("evidenceSelections").get(0)).put("quote", "reserved");

    ObjectNode noncontiguous = withoutLocation(OntologyValidationFixture.validResponse(c));
    ((ObjectNode) noncontiguous.withArray("evidenceSelections").get(0))
        .put("quote", "available = reserved");

    for (Rejected rejected :
        List.of(
            new Rejected(wrongOwner, "ONTOLOGY_REFERENCE_INVALID"),
            new Rejected(ambiguous, "AMBIGUOUS_SOURCE_SELECTION"),
            new Rejected(noncontiguous, "ONTOLOGY_QUOTE_MISMATCH"))) {
      OntologyValidationReport report = OntologyValidationFixture.validate(c, rejected.response());
      assertThat(report.contractComplete()).isFalse();
      OntologyValidationFixture.assertCode(report, rejected.code());
    }
  }

  private static ObjectNode withoutLocation(ObjectNode response) {
    ((ObjectNode) response.withArray("evidenceSelections").get(0)).putNull("locationRef");
    return response;
  }

  private static boolean ownsMaterial(JsonNode input, String useRef, String materialRef) {
    for (JsonNode use : input.path("uses")) {
      if (!useRef.equals(use.path("useRef").asText())) continue;
      String single = use.path("materialRef").isTextual() ? use.path("materialRef").asText() : "";
      if (!single.isEmpty() && !materialRef.equals(single)) return false;
      JsonNode many = use.path("materialRefs");
      if (many.isArray() && many.size() > 0) {
        for (JsonNode value : many) if (materialRef.equals(value.asText())) return true;
        return false;
      }
      return true;
    }
    return false;
  }

  private record Rejected(ObjectNode response, String code) {}
}
