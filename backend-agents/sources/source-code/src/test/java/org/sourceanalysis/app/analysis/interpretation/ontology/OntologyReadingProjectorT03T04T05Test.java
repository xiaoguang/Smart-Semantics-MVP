package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

class OntologyReadingProjectorT03T04T05Test {
  private final OntologyReadingProjector projector = new OntologyReadingProjector();

  @Test
  void completeJavaTextAndBodylessStatusAreModelledWhilePrivateDetailStaysInSourceMap() {
    var entry = OntologyT03T04T05Fixture.javaEntry("made-up-entry");
    var packet =
        projector.project(
            OntologyT03T04T05Fixture.corpus(entry),
            OntologyT03T04T05Fixture.singleton("made-up-task", "made-up-entry"));

    ObjectNode model = packet.input();
    String modelText = model.toString();
    String sourceMapText = packet.sourceMap().toString();

    assertThat(packet.taskRef()).isEqualTo("made-up-task");
    assertThat(packet.taskKind()).isEqualTo("SINGLE_ENTRY");
    assertThat(packet.entryIds()).containsExactly("made-up-entry");
    assertThat(OntologyT03T04T05Fixture.bodyTexts(model))
        .contains(OntologyT03T04T05Fixture.JAVA_TEXT);
    assertThat(model.path("materials").toString()).contains("\"bodyPresent\":false");
    assertThat(model.path("hydrationReceipt").size()).isEqualTo(1);
    assertThat(OntologyT03T04T05Fixture.bodyTexts(model))
        .contains(OntologyT03T04T05Fixture.SUPPORT_TEXT);
    assertThat(modelText).contains("CANDIDATES", "JAVA_DECLARATION_TEXT");
    assertThat(modelText).doesNotContain("BODY_INCLUDED");
    assertThat(modelText)
        .doesNotContain(
            OntologyT03T04T05Fixture.PRIVATE_PATH,
            OntologyT03T04T05Fixture.SOURCE_SHA,
            OntologyT03T04T05Fixture.HUGE_SIGNATURE,
            OntologyT03T04T05Fixture.CONTROL_MARKER,
            OntologyT03T04T05Fixture.EXIT_MARKER,
            OntologyT03T04T05Fixture.DIAGNOSTIC_MARKER);
    assertThat(sourceMapText)
        .contains(
            OntologyT03T04T05Fixture.PRIVATE_PATH,
            OntologyT03T04T05Fixture.SOURCE_SHA,
            OntologyT03T04T05Fixture.HUGE_SIGNATURE,
            OntologyT03T04T05Fixture.CONTROL_MARKER);

    ObjectNode mutableModelCopy = packet.input();
    mutableModelCopy.withArray("bodies").removeAll();
    ObjectNode mutableSourceCopy = packet.sourceMap();
    mutableSourceCopy.removeAll();
    assertThat(packet.input().path("bodies")).isNotEmpty();
    assertThat(packet.sourceMap().toString()).contains(OntologyT03T04T05Fixture.PRIVATE_PATH);
  }

  @Test
  void duplicateFrontendBodyHasDistinctMaterialsUsesAndCandidateState() {
    var left =
        OntologyT03T04T05Fixture.frontendEntry(
            "entry-left", OntologyT03T04T05Fixture.PAGE_AMBER, "left-context");
    var right =
        OntologyT03T04T05Fixture.frontendEntry(
            "entry-right", OntologyT03T04T05Fixture.PAGE_COBALT, "right-context");
    var packet =
        projector.project(
            OntologyT03T04T05Fixture.corpus(left, right),
            OntologyT03T04T05Fixture.pair("pair-task", "entry-left", "entry-right"));
    ObjectNode model = packet.input();

    assertThat(packet.taskKind()).isEqualTo("ENTRY_PAIR");
    assertThat(packet.entryIds()).containsExactly("entry-left", "entry-right");
    assertThat(model.path("bodies").size()).isEqualTo(2);
    assertThat(model.path("materials").size()).isGreaterThanOrEqualTo(2);
    assertThat(model.path("uses").size()).isGreaterThanOrEqualTo(2);
    assertThat(model.toString())
        .contains(
            "left-context",
            "right-context",
            "candidate-left-context",
            "candidate-right-context",
            "sourceUnitIds");
    assertThat(model.toString())
        .doesNotContain(OntologyT03T04T05Fixture.PAGE_AMBER, OntologyT03T04T05Fixture.PAGE_COBALT);
    assertThat(packet.sourceMap().toString())
        .contains(OntologyT03T04T05Fixture.PAGE_AMBER, OntologyT03T04T05Fixture.PAGE_COBALT);

    assertThat(OntologyT03T04T05Fixture.bodyTexts(model))
        .contains(OntologyT03T04T05Fixture.FRONTEND_TEXT);
    java.util.List<String> frontendBodyRefs = new java.util.ArrayList<>();
    for (JsonNode material : model.path("materials")) {
      if (OntologyT03T04T05Fixture.FRONTEND_TEXT.equals(
          OntologyT03T04T05Fixture.bodyForMaterial(model, material.path("materialRef").asText()))) {
        frontendBodyRefs.add(material.path("bodyRef").asText());
      }
    }
    assertThat(frontendBodyRefs).hasSize(2);
    assertThat(frontendBodyRefs.get(0)).isEqualTo(frontendBodyRefs.get(1));
    assertThat(packet.materialRefs()).hasSize(4);
    assertThat(packet.useRefs()).hasSizeGreaterThan(1);
  }

  @Test
  void XMLResourcesRetainRawSourceDynamicSelectionsAndExplicitDependencyGaps() {
    var entry = OntologyT03T04T05Fixture.persistenceEntry("xml-entry");
    var packet =
        projector.project(
            OntologyT03T04T05Fixture.corpus(entry),
            OntologyT03T04T05Fixture.singleton("xml-task", "xml-entry"));
    ObjectNode model = packet.input();
    String modelText = model.toString();

    assertThat(String.join("\n", OntologyT03T04T05Fixture.bodyTexts(model)))
        .contains("<choose>", "<foreach", "<resultMap", "<parameterMap");
    assertThat(modelText).contains("stmt-load", "stmt-iterate", "stmt-unrelated");
    assertThat(modelText).contains("choose", "foreach", "resultMap", "parameterMap");
    assertThat(modelText)
        .contains("MISSING_EXPLICIT_GAP", "CYCLE_RETAINED", "EXTERNAL_ENTITY_REJECTED");
    assertThat(modelText)
        .satisfiesAnyOf(
            value -> assertThat(value).contains("stmt-unrelated"),
            value -> assertThat(value).contains("EXACT_PROJECTION_GAP"));
    assertThat(packet.sourceMap().toString()).contains("neutral.Mapper", "neutral.Shared");
  }

  @Test
  void EveryProjectedLocationReconstructsAValidSubstringOfItsProvidedBody() {
    var entry = OntologyT03T04T05Fixture.javaEntry("location-entry");
    ObjectNode model =
        projector
            .project(
                OntologyT03T04T05Fixture.corpus(entry),
                OntologyT03T04T05Fixture.singleton("location-task", "location-entry"))
            .input();

    assertThat(model.path("sourceLocations")).isNotEmpty();
    for (JsonNode location : model.path("sourceLocations")) {
      String materialRef = location.path("materialRef").asText();
      String body = OntologyT03T04T05Fixture.bodyForMaterial(model, materialRef);
      int start = location.path("startOffsetUtf16").asInt();
      int length = location.path("lengthUtf16").asInt();
      assertThat(start).isGreaterThanOrEqualTo(0);
      assertThat(length).isPositive();
      assertThat(start + length).isLessThanOrEqualTo(body.length());
      assertThat(body.substring(start, start + length)).isNotEmpty();
      assertThat(location.path("locationRef").asText()).isNotBlank();
      assertThat(location.path("executionContext").asText()).isNotBlank();
      assertThat(location.path("navigationSupport").asText()).isNotBlank();
    }
  }
}
