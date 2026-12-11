package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Exact nonempty binding capture from the current formal CLI simulation, with no Provider. */
class OntologyOrdinaryBindingNativeAddressTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String ROOT = "/analysis/ontology/ordinary-binding-native-address/";

  @Test void actualNonemptyBusinessBindingRecordsUseTheirCompleteOriginalPointers() throws Exception {
    Fixture fixture = fixture();
    assertThat(fixture.rows()).hasSize(2);
    for (JsonNode row : fixture.rows())
      assertThat(row.at("/nativeRef/path").asText()).startsWith("/bindingResults/").contains("/ontology/measures/");
    assertThatCode(() -> validate().invoke(null, fixture.rows(), fixture.registered(), fixture.packet(), fixture.saved()))
        .doesNotThrowAnyException();
  }

  @Test void nativePointersOutsideTheActualBindingDirectoryRemainRejected() throws Exception {
    Fixture fixture = fixture();
    for (String wrong : java.util.List.of("/ontology/measures/0", "/bindingResults/missing/ontology/measures/0",
        "/bindingResults/binding-1/ontology/measures/9")) {
      ArrayNode rows = fixture.rows().deepCopy();
      ObjectNode address = (ObjectNode) rows.at("/0/nativeRef"); address.put("path", wrong);
      Map<String, ObjectNode> registered = new LinkedHashMap<>(fixture.registered());
      String ref = rows.get(0).path("recordRef").asText();
      ObjectNode source = registered.get(ref).deepCopy(); source.set("nativeRef", address.deepCopy()); registered.put(ref, source);
      assertThatThrownBy(() -> validate().invoke(null, rows, registered, fixture.packet(), fixture.saved()))
          .hasCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test void sameValuedArbitraryDescendantDoesNotBecomeAnOriginalBindingRecord() throws Exception {
    Fixture fixture = fixture();
    ArrayNode rows = fixture.rows().deepCopy();
    ObjectNode row = (ObjectNode) rows.get(0), address = (ObjectNode) row.path("nativeRef");
    String originalPath = address.path("path").asText();
    String bindingPath = originalPath.substring(0, originalPath.indexOf("/ontology/"));
    String fakePath = bindingPath + "/extra/ontology/measures/0";
    address.put("path", fakePath);
    ObjectNode saved = fixture.saved().deepCopy();
    ((ObjectNode) saved.path("response").at(bindingPath)).putObject("extra").putObject("ontology")
        .putArray("measures").add(row.path("value").deepCopy());
    assertThat(saved.path("response").at(fakePath)).isEqualTo(row.path("value"));
    Map<String, ObjectNode> registered = new LinkedHashMap<>(fixture.registered());
    String ref = row.path("recordRef").asText();
    ObjectNode source = registered.get(ref).deepCopy(); source.set("nativeRef", address.deepCopy()); registered.put(ref, source);
    assertThatThrownBy(() -> validate().invoke(null, rows, registered, fixture.packet(), saved))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static Fixture fixture() throws Exception {
    ObjectNode provenance = (ObjectNode) JSON.parseStrictJson(resource("provenance.json"));
    ImmutableBytes bytes = resource("business-binding-outcome.json");
    assertThat(OntologyPublicationSupport.sha256Hex(bytes.copyToByteArray())).isEqualTo(provenance.path("sha256").asText());
    ObjectNode saved = (ObjectNode) JSON.parseStrictJson(bytes);
    var outcome = OntologyUseJobOutcome.fromJson(saved);
    assertThat(outcome.kind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING);
    var response = outcome.response().orElseThrow();
    var directory = OntologyUsePrerequisites.completeRecordDirectory(response);
    assertThat(directory).isNotEmpty();
    ArrayNode rows = N.arrayNode(); Map<String, ObjectNode> registered = new LinkedHashMap<>();
    ObjectNode packet = N.objectNode(); ObjectNode owners = packet.putObject("recordSourceTasks");
    int index = 0;
    for (OntologyRecordRef address : directory) {
      if (!address.path().startsWith("/bindingResults/") || !address.category().equals("measures")) continue;
      JsonNode value = response.toJson().at(address.path()); assertThat(value.isObject()).isTrue();
      String recordRef = "record:actual-binding-" + index++;
      ObjectNode row = rows.addObject().put("recordRef", recordRef).put("category", address.category());
      row.set("nativeRef", address.toJson()); row.set("value", value.deepCopy());
      ObjectNode original = row.deepCopy(); original.remove("value"); original.set("nativeValue", value.deepCopy());
      original.put("nativeValueSha256", hash(value)); registered.put(recordRef, original); owners.put(recordRef, outcome.taskRef());
    }
    return new Fixture(saved, rows, registered, packet);
  }

  private static Method validate() throws Exception {
    Method method = OntologyReviewedComposition.class.getDeclaredMethod("validateOrdinaryNativeRecords", ArrayNode.class,
        Map.class, ObjectNode.class, ObjectNode.class);
    method.setAccessible(true); return method;
  }
  private static ImmutableBytes resource(String file) throws Exception {
    try (InputStream input = OntologyOrdinaryBindingNativeAddressTest.class.getResourceAsStream(ROOT + file)) {
      if (input == null) throw new AssertionError("Missing retained B capture: " + file);
      return ImmutableBytes.copyOf(input.readAllBytes());
    }
  }
  private static String hash(JsonNode value) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()); }
  private record Fixture(ObjectNode saved, ArrayNode rows, Map<String, ObjectNode> registered, ObjectNode packet) {}
}
