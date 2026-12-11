package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

/** The application owns context provenance; it never supplies a business endpoint choice. */
class OntologyNativeRecordContextsMaterialTest {
  private static final String REPRESENTATION="frozen-endpoint-definitions-with-use-origins";

  @Test void actualRequestShowsQualifiedOriginsAndRoundTripsWithoutChangingInternalRecords() {
    ObjectNode f=fixture(), input=(ObjectNode)f.path("input"), map=(ObjectNode)f.path("sourceMap");
    var prepared=OntologyActualUseReadbackTest.prepare(f);
    ObjectNode shown=(ObjectNode)OntologyActualUseReadbackTest.sent(prepared);
    assertThat(shown.at("/recordContexts/measure:quantity/qualification").asText()).isEqualTo("FROZEN_ENDPOINT_CANDIDATE");
    assertThat(shown.at("/recordContexts/measure:amount/qualification").asText()).isEqualTo("ACCEPTED_DERIVED_TYPE");
    assertThat(shown.at("/recordContexts/measure:amount/useTaskRef").asText()).isEqualTo("local:neutral");
    assertThat(shown.at("/recordContexts/record:neutral/qualification").asText()).isEqualTo("ORIGINAL_RECORD_CONTEXT");
    assertThat(shown.path("records")).isEqualTo(input.path("records"));
    assertThat(OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(shown,map)).isEqualTo(input);
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CHECK",shown,map).request()).isEqualTo(prepared.request());
  }

  @Test void forgedQualificationDigestMissingContextAndUnknownSelectionAreRejected() {
    ObjectNode f=fixture(), map=(ObjectNode)f.path("sourceMap");
    ObjectNode shown=(ObjectNode)OntologyActualUseReadbackTest.sent(OntologyActualUseReadbackTest.prepare(f));
    ObjectNode forged=shown.deepCopy();
    if(!forged.path("recordContexts").isObject())forged.putObject("recordContexts");
    ((ObjectNode)forged.path("recordContexts")).putObject("measure:quantity").put("qualification","ACCEPTED_DERIVED_TYPE");
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(forged,map)).isInstanceOf(IllegalArgumentException.class);
    for(String field:new String[]{"valueSha256","useTaskRef"}) {
      ObjectNode bad=fixture();((ObjectNode)bad.at("/sourceMap/nativeRecordContexts/measure:quantity")).put(field,"wrong");
      assertThatThrownBy(()->OntologyActualUseReadbackTest.prepare(bad)).as(field).isInstanceOf(IllegalArgumentException.class);
    }
    ObjectNode unknown=fixture();((ObjectNode)unknown.path("sourceMap")).put("nativeEndpointContextRepresentation","unknown");
    assertThatThrownBy(()->OntologyActualUseReadbackTest.prepare(unknown)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void legacyBytesDoNotAcquireNewAppendixAndUnselectedAppendixIsRejected() {
    ObjectNode f=OntologyActualUseReadbackTest.fixture("SOURCE_EXPRESSION","unit_cost");
    var old=OntologyActualUseReadbackTest.prepare(f);
    ObjectNode shown=(ObjectNode)OntologyActualUseReadbackTest.sent(old);
    assertThat(shown.has("recordContexts")).isFalse();
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CHECK",shown,(ObjectNode)f.path("sourceMap")).request()).isEqualTo(old.request());
    shown.putObject("recordContexts");
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(shown,(ObjectNode)f.path("sourceMap"))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode selected=fixture();((ObjectNode)selected.path("sourceMap")).remove("nativeEndpointContextRepresentation");
    assertThatThrownBy(()->OntologyActualUseReadbackTest.prepare(selected)).isInstanceOf(IllegalArgumentException.class);
  }

  static ObjectNode fixture() {
    ObjectNode f=OntologyActualUseReadbackTest.fixture("SOURCE_EXPRESSION","unit_cost");
    ObjectNode map=(ObjectNode)f.path("sourceMap");map.put("nativeEndpointContextRepresentation",REPRESENTATION);
    ObjectNode contexts=map.putObject("nativeRecordContexts");
    for(JsonNode row:f.at("/input/records")) {
      String ref=row.path("recordRef").asText();
      if(!ref.equals("measure:quantity")&&!ref.equals("measure:amount"))continue;
      ObjectNode c=contexts.putObject(ref).put("useTaskRef","local:neutral")
          .put("valueSha256",OntologyActualUseReadbackTest.hash(row.path("value")));
      if(ref.equals("measure:amount")) c.put("qualification","ACCEPTED_DERIVED_TYPE").put("originRecordRef","object:one");
      else {c.put("qualification","FROZEN_ENDPOINT_CANDIDATE").put("referenceTaskRef","reference:neutral").put("scopeRef","comparison:one");
        c.putObject("selectedSource").put("taskRef","local:neutral").put("category","sourceObservations").put("path","/sourceObservations/one");
        c.putObject("candidateState").put("recordValidationState","KNOWN_ISSUE_OPEN").putArray("knownIssues");}
    }
    return f;
  }
}
