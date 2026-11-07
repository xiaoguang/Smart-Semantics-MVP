package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OntologySelectionProjectionTest {
  @Test
  void uniqueQuotedSelectionProjectsProgramOwnedOffsetsAndRemainsCandidateUnreviewed() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.validResponse(c);
    ObjectNode selection = (ObjectNode) response.withArray("evidenceSelections").get(0);
    String quote = "reserved = reserved + requested;";
    selection.put("quote", quote);

    OntologyValidationReport report = OntologyValidationFixture.validate(c, response);
    assertThat(report.contractComplete()).isTrue();
    assertThat(report.semanticReviewState()).isEqualTo("CANDIDATE_UNREVIEWED");

    JsonNode projection = report.toJson();
    ArrayNode resolved = (ArrayNode) projection.path("resolvedSelections");
    assertThat(resolved).hasSize(1);
    ObjectNode row = (ObjectNode) resolved.get(0);
    assertThat(fieldNames(row))
        .containsExactlyInAnyOrder(
            "selectionRef",
            "materialRef",
            "useRef",
            "locationRef",
            "startOffsetUtf16",
            "lengthUtf16");
    assertThat(row.path("selectionRef").asText())
        .isEqualTo(selection.path("selectionRef").asText());
    assertThat(row.path("materialRef").asText()).isEqualTo(selection.path("materialRef").asText());
    assertThat(row.path("useRef").asText()).isEqualTo(selection.path("useRef").asText());
    assertThat(row.path("locationRef").asText()).isEqualTo(selection.path("locationRef").asText());

    String source = materialBody(c.packet().input(), selection.path("materialRef").asText());
    int offset = source.indexOf(quote);
    assertThat(offset).isGreaterThanOrEqualTo(0);
    assertThat(source.indexOf(quote, offset + 1)).isEqualTo(-1);
    JsonNode location = sourceLocation(c.packet().input(), selection.path("locationRef").asText());
    int locationStart = location.path("startOffsetUtf16").asInt();
    int locationLength = location.path("lengthUtf16").asInt();
    assertThat(offset).isGreaterThanOrEqualTo(locationStart);
    assertThat(offset + quote.length()).isLessThanOrEqualTo(locationStart + locationLength);
    assertThat(row.path("startOffsetUtf16").asInt()).isEqualTo(offset);
    assertThat(row.path("lengthUtf16").asInt()).isEqualTo(quote.length());
  }

  @Test
  void ambiguousQuotedSelectionIsRejectedWithoutAResolvedSelection() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.validResponse(c);
    ObjectNode before = response.deepCopy();
    ((ObjectNode) response.withArray("evidenceSelections").get(0)).put("quote", "reserved");

    OntologyValidationReport report = OntologyValidationFixture.validate(c, response);

    OntologyValidationFixture.assertCode(report, "AMBIGUOUS_SOURCE_SELECTION");
    assertThat(report.toJson().path("resolvedSelections")).isEmpty();
    assertThat(response)
        .isEqualTo(before.set("evidenceSelections", response.withArray("evidenceSelections")));
  }

  @Test
  void derivedQuantityLocationsUseOnlyReviewedQuantityMembershipAndDeclaredEffects() {
    OntologyValidationFixture.PreparedCase c = OntologyValidationFixture.preparedCase();
    ObjectNode response = OntologyValidationFixture.quantityResponse(c);
    ObjectNode before = response.deepCopy();
    List<String> locations = OntologyValidationFixture.locations(c);
    assertThat(locations).hasSizeGreaterThanOrEqualTo(2);

    String useLocation = locations.get(0);
    String assignmentLocation = locations.get(1);
    String unknownLocation = locations.size() > 2 ? locations.get(2) : assignmentLocation;

    ObjectNode useReview = review(response, useLocation);
    useReview.withArray("quantityRefs").add("measure-total");
    useReview
        .withArray("effectKinds")
        .removeAll()
        .add("READ")
        .add("COMPARE")
        .add("RETURN")
        .add("DISPLAY")
        .add("PERSIST");

    ObjectNode assignmentReview = review(response, assignmentLocation);
    assignmentReview.withArray("quantityRefs").add("measure-total");
    assignmentReview
        .withArray("effectKinds")
        .removeAll()
        .add("ASSIGN")
        .add("ACCUMULATE")
        .add("OVERWRITE")
        .add("WRITE")
        .add("DECLARE");

    if (unknownLocation.equals(assignmentLocation)) {
      assignmentReview.withArray("effectKinds").add("UNKNOWN");
    } else {
      ObjectNode unknownReview = review(response, unknownLocation);
      unknownReview.withArray("quantityRefs").add("measure-total");
      unknownReview.withArray("effectKinds").removeAll().add("UNKNOWN");
    }

    ((ObjectNode) response.withArray("valueStages").get(0))
        .withArray("effectLocationRefs")
        .removeAll()
        .add(useLocation)
        .add(assignmentLocation)
        .add(unknownLocation);
    before = response.deepCopy();

    OntologyValidationReport report = OntologyValidationFixture.validate(c, response);
    assertThat(report.contractComplete()).isTrue();
    assertThat(response)
        .isEqualTo(before.set("locationReviews", response.withArray("locationReviews")));

    ArrayNode rows = (ArrayNode) report.toJson().path("derivedQuantityLocations");
    assertThat(rows).hasSize(response.path("ontology").path("measures").size());
    ObjectNode row =
        (ObjectNode)
            java.util.stream.StreamSupport.stream(rows.spliterator(), false)
                .filter(r -> "measure-total".equals(r.path("quantityRef").asText()))
                .findFirst()
                .orElseThrow();
    assertThat(fieldNames(row))
        .containsExactlyInAnyOrder(
            "quantityRef",
            "sourceLocationRefs",
            "assignmentLocationRefs",
            "useLocationRefs",
            "unclassifiedLocationRefs");
    assertThat(row.path("quantityRef").asText()).isEqualTo("measure-total");
    assertThat(texts(row.path("sourceLocationRefs")))
        .containsExactlyInAnyOrder(useLocation, assignmentLocation, unknownLocation);
    assertThat(texts(row.path("useLocationRefs"))).containsExactly(useLocation);
    assertThat(texts(row.path("assignmentLocationRefs"))).containsExactly(assignmentLocation);
    assertThat(texts(row.path("unclassifiedLocationRefs"))).containsExactly(unknownLocation);
    assertThat(report.toJson()).isEqualTo(report.toJson());
  }

  private static ObjectNode review(ObjectNode response, String locationRef) {
    for (JsonNode node : response.withArray("locationReviews")) {
      if (locationRef.equals(node.path("locationRef").asText())) {
        return (ObjectNode) node;
      }
    }
    throw new AssertionError("missing location review: " + locationRef);
  }

  private static JsonNode sourceLocation(JsonNode input, String locationRef) {
    for (JsonNode location : input.path("sourceLocations")) {
      if (locationRef.equals(location.path("locationRef").asText())) {
        return location;
      }
    }
    throw new AssertionError("missing source location: " + locationRef);
  }

  private static String materialBody(JsonNode input, String materialRef) {
    String bodyRef = null;
    for (JsonNode material : input.path("materials")) {
      if (materialRef.equals(material.path("materialRef").asText())) {
        bodyRef = material.path("bodyRef").asText();
        break;
      }
    }
    if (bodyRef == null) {
      throw new AssertionError("missing material: " + materialRef);
    }
    for (JsonNode body : input.path("bodies")) {
      if (bodyRef.equals(body.path("bodyRef").asText())) {
        return body.path("exactText").asText();
      }
    }
    throw new AssertionError("missing body: " + bodyRef);
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> names = new HashSet<>();
    value.fieldNames().forEachRemaining(names::add);
    return names;
  }

  private static List<String> texts(JsonNode value) {
    List<String> result = new ArrayList<>();
    value.forEach(node -> result.add(node.asText()));
    return result;
  }
}
