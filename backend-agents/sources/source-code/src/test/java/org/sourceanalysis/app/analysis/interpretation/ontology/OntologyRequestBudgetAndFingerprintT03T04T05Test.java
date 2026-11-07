package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

class OntologyRequestBudgetAndFingerprintT03T04T05Test {
  private final OntologyReadingProjector projector = new OntologyReadingProjector();
  private final OntologyRequestFactory factory = new OntologyRequestFactory();

  @Test
  void inputCapacityFailureHappensBeforeAnyTruncationAndOutputReserveIsIndependent() {
    var packet =
        projector.project(
            OntologyT03T04T05Fixture.corpus(OntologyT03T04T05Fixture.javaEntry("budget-entry")),
            OntologyT03T04T05Fixture.singleton("budget-task", "budget-entry"));
    var generous =
        factory.prepare(
            packet, FirstRoundInputs.none(), OntologyT03T04T05Fixture.profile(250_000, 1_111));
    long tooSmall = generous.visibleRequestUtf8Bytes() - 1;
    assertThat(tooSmall).isPositive();

    assertThatThrownBy(
            () ->
                factory.prepare(
                    packet,
                    FirstRoundInputs.none(),
                    OntologyT03T04T05Fixture.profile(tooSmall, 1_111)))
        .hasMessageContaining("ONTOLOGY_REQUEST_CAPACITY_EXCEEDED");
    assertThat(generous.outputReserveBytes()).isEqualTo(1_111L);
    assertThat(generous.request().maxOutputBytes()).isEqualTo(1_111);
    assertThat(generous.packet().input()).isEqualTo(packet.input());
  }

  @Test
  void fingerprintChangesForMaterialPromptSchemaProfileAndFirstRoundResultChanges() {
    var basePacket =
        projector.project(
            OntologyT03T04T05Fixture.corpus(OntologyT03T04T05Fixture.javaEntry("finger-entry")),
            OntologyT03T04T05Fixture.singleton("finger-task", "finger-entry"));
    var changedMaterialPacket =
        projector.project(
            OntologyT03T04T05Fixture.corpus(
                OntologyT03T04T05Fixture.javaEntry(
                    "finger-entry", "void execute() {\n  return;\n  int changed = 1;\n}\n")),
            OntologyT03T04T05Fixture.singleton("finger-task", "finger-entry"));
    var profile = OntologyT03T04T05Fixture.profile(250_000, 777);
    var base = factory.prepare(basePacket, FirstRoundInputs.none(), profile);
    var changedMaterial = factory.prepare(changedMaterialPacket, FirstRoundInputs.none(), profile);
    var changedProfile =
        factory.prepare(
            basePacket, FirstRoundInputs.none(), OntologyT03T04T05Fixture.profile(250_001, 777, 2));

    var pairPacket =
        projector.project(
            OntologyT03T04T05Fixture.corpus(
                OntologyT03T04T05Fixture.javaEntry("left-entry"),
                OntologyT03T04T05Fixture.javaEntry("right-entry")),
            OntologyT03T04T05Fixture.pair("pair-fingerprint", "left-entry", "right-entry"));
    ObjectNode leftA = OntologyT03T04T05Fixture.response("leftTask", "SINGLE_ENTRY", "first-a");
    ObjectNode rightA = OntologyT03T04T05Fixture.response("rightTask", "SINGLE_ENTRY", "second-a");
    ObjectNode leftB = OntologyT03T04T05Fixture.response("leftTask", "SINGLE_ENTRY", "first-b");
    ObjectNode rightB = OntologyT03T04T05Fixture.response("rightTask", "SINGLE_ENTRY", "second-a");
    var pairA =
        factory.prepare(
            pairPacket,
            FirstRoundInputs.pair(
                leftA,
                OntologyT03T04T05Fixture.validation("leftTask"),
                rightA,
                OntologyT03T04T05Fixture.validation("rightTask")),
            profile);
    var pairB =
        factory.prepare(
            pairPacket,
            FirstRoundInputs.pair(
                leftB,
                OntologyT03T04T05Fixture.validation("leftTask"),
                rightB,
                OntologyT03T04T05Fixture.validation("rightTask")),
            profile);

    assertThat(changedMaterial.fingerprint()).isNotEqualTo(base.fingerprint());
    assertThat(changedProfile.fingerprint()).isNotEqualTo(base.fingerprint());
    assertThat(pairA.request().systemInstructions())
        .isNotEqualTo(base.request().systemInstructions());
    assertThat(pairA.request().outputJsonSchema().copyToByteArray())
        .isNotEqualTo(base.request().outputJsonSchema().copyToByteArray());
    assertThat(pairA.fingerprint()).isNotEqualTo(base.fingerprint());
    assertThat(pairB.fingerprint()).isNotEqualTo(pairA.fingerprint());
  }

  @Test
  void pairInputUsesTheExplicitJsonValidationApiAndKeepsTaskSideIdentity() {
    var packet =
        projector.project(
            OntologyT03T04T05Fixture.corpus(
                OntologyT03T04T05Fixture.javaEntry("left-entry"),
                OntologyT03T04T05Fixture.javaEntry("right-entry")),
            OntologyT03T04T05Fixture.pair("pair-task", "left-entry", "right-entry"));
    ObjectNode left =
        OntologyT03T04T05Fixture.response("leftTask", "SINGLE_ENTRY", "left-preserved");
    ObjectNode right =
        OntologyT03T04T05Fixture.response("rightTask", "SINGLE_ENTRY", "right-preserved");

    var prepared =
        factory.prepare(
            packet,
            FirstRoundInputs.pair(
                left,
                OntologyT03T04T05Fixture.validation("leftTask"),
                right,
                OntologyT03T04T05Fixture.validation("rightTask")),
            OntologyT03T04T05Fixture.profile(250_000, 777));
    String input =
        new String(
            prepared.request().untrustedInputJson().copyToByteArray(),
            java.nio.charset.StandardCharsets.UTF_8);

    assertThat(input).contains("leftTask", "rightTask", "left-preserved", "right-preserved");
    assertThat(input).contains("COMPLETE");
  }
}
