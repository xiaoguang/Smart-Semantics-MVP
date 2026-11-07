package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class OntologyRequestFactoryT03T04T05Test {
  private final OntologyReadingProjector projector = new OntologyReadingProjector();
  private final OntologyRequestFactory factory = new OntologyRequestFactory();

  @Test
  void singletonRequestContainsCompleteFrontendAndSupportingBodiesAndNeutralInstructions() {
    var entry =
        OntologyT03T04T05Fixture.frontendEntry(
            "entry-single", OntologyT03T04T05Fixture.PAGE_AMBER, "application-context");
    var packet =
        projector.project(
            OntologyT03T04T05Fixture.corpus(entry),
            OntologyT03T04T05Fixture.singleton("single-task", "entry-single"));
    var prepared =
        factory.prepare(
            packet, FirstRoundInputs.none(), OntologyT03T04T05Fixture.profile(250_000, 777));
    var request = prepared.request();
    ObjectNode input =
        (ObjectNode) OntologyT03T04T05Fixture.canonical(request.untrustedInputJson());

    assertThat(request.taskId()).isEqualTo("single-task");
    assertThat(request.taskKind()).isEqualTo("SINGLE_ENTRY");
    assertThat(OntologyT03T04T05Fixture.bodyTexts(input))
        .contains(OntologyT03T04T05Fixture.FRONTEND_TEXT, OntologyT03T04T05Fixture.SUPPORT_TEXT);
    assertThat(request.systemInstructions()).contains("SINGLE_ENTRY", "outputSchema");
    assertThat(request.systemInstructions())
        .doesNotContain(OntologyT03T04T05Fixture.PAGE_AMBER, OntologyT03T04T05Fixture.PAGE_COBALT);
    assertThat(request.untrustedInputJson().copyToByteArray())
        .isEqualTo(OntologyT03T04T05Fixture.CODEC.encodeCanonical(input).copyToByteArray());
  }

  @Test
  void pairRequestCarriesExactlyTwoFullRawResultsAndTheirCompleteValidationStatuses() {
    var left = OntologyT03T04T05Fixture.javaEntry("entry-left");
    var right =
        OntologyT03T04T05Fixture.javaEntry("entry-right", "void execute() {\n  return;\n}\n");
    var packet =
        projector.project(
            OntologyT03T04T05Fixture.corpus(left, right),
            OntologyT03T04T05Fixture.pair("pair-task", "entry-left", "entry-right"));
    ObjectNode leftRaw = OntologyT03T04T05Fixture.response("leftTask", "SINGLE_ENTRY", "full-left");
    ObjectNode rightRaw =
        OntologyT03T04T05Fixture.response("rightTask", "SINGLE_ENTRY", "full-right");

    var prepared =
        factory.prepare(
            packet,
            FirstRoundInputs.pair(
                leftRaw,
                OntologyT03T04T05Fixture.validation("leftTask"),
                rightRaw,
                OntologyT03T04T05Fixture.validation("rightTask")),
            OntologyT03T04T05Fixture.profile(250_000, 777));
    ObjectNode input =
        (ObjectNode) OntologyT03T04T05Fixture.canonical(prepared.request().untrustedInputJson());
    JsonNode results = input.path("firstRoundResults");

    assertThat(results.isArray()).isTrue();
    assertThat(results.size()).isEqualTo(2);
    assertThat(input.toString())
        .contains("leftTask", "rightTask", "full-left", "full-right", "nested marker");
    assertThat(packet.entryIds()).containsExactly("entry-left", "entry-right");
    assertThat(input.path("task").path("entryRefs")).hasSize(2);
    assertThat(input.toString()).contains("COMPLETE");
    assertThat(input.toString()).doesNotContain("truncated", "summary-only");
  }

  @Test
  void requestByteMeasurementsUseCanonicalPayloadsExactlyOnceAndReserveOutputDirectly() {
    var entry = OntologyT03T04T05Fixture.javaEntry("byte-entry");
    var packet =
        projector.project(
            OntologyT03T04T05Fixture.corpus(entry),
            OntologyT03T04T05Fixture.singleton("byte-task", "byte-entry"));
    var prepared =
        factory.prepare(
            packet, FirstRoundInputs.none(), OntologyT03T04T05Fixture.profile(250_000, 777));
    var request = prepared.request();
    long expectedVisible =
        (long) request.presentedPrompt().getBytes(StandardCharsets.UTF_8).length
            + request.outputJsonSchema().size();

    assertThat(prepared.inputUtf8Bytes())
        .isEqualTo((long) request.untrustedInputJson().copyToByteArray().length);
    assertThat(prepared.schemaUtf8Bytes())
        .isEqualTo((long) request.outputJsonSchema().copyToByteArray().length);
    assertThat(prepared.instructionsUtf8Bytes())
        .isEqualTo((long) request.systemInstructions().getBytes(StandardCharsets.UTF_8).length);
    assertThat(prepared.visibleRequestUtf8Bytes()).isEqualTo(expectedVisible);
    assertThat(prepared.outputReserveBytes()).isEqualTo(777L);
    assertThat(request.maxOutputBytes()).isEqualTo(777);
  }

  @Test
  void finalRequestKeepsFrontendCallbackBodyAndSupportingBodyWithoutCustomerSpecificPromptText() {
    var packet =
        projector.project(
            OntologyT03T04T05Fixture.corpus(
                OntologyT03T04T05Fixture.frontendEntry(
                    "entry-final", OntologyT03T04T05Fixture.PAGE_COBALT, "approval-context")),
            OntologyT03T04T05Fixture.singleton("final-task", "entry-final"));
    var prepared =
        factory.prepare(
            packet, FirstRoundInputs.none(), OntologyT03T04T05Fixture.profile(250_000, 901));

    assertThat(prepared.request().systemInstructions()).contains("SINGLE_ENTRY", "outputSchema");
    assertThat(prepared.request().systemInstructions())
        .doesNotContain("entry-final", OntologyT03T04T05Fixture.PAGE_COBALT, "customer-fixture");
    assertThat(
            OntologyT03T04T05Fixture.bodyTexts(
                OntologyT03T04T05Fixture.canonical(prepared.request().untrustedInputJson())))
        .contains(OntologyT03T04T05Fixture.FRONTEND_TEXT, OntologyT03T04T05Fixture.SUPPORT_TEXT);
  }
}
