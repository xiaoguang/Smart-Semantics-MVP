package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Bounded, opt-in replay of the exact two retained source captures; never invokes a Provider. */
@EnabledIfSystemProperty(named = "ordinary.second.material.fixtures", matches = ".+")
class OntologyOrdinarySavedModelContractTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String MODE = "saved-model-with-native-record-refs";

  @Test void legacyActualConsumersRetainExpandedBytesAndRejectExtraNativeRef() throws Exception {
    for (Fixture fixture : fixtures()) {
      ObjectNode original = fixture.input();
      var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", original, fixture.map());
      assertThat(prepared.request().untrustedInputJson()).isEqualTo(fixture.inputBytes());
      assertThat(prepared.request().systemInstructions()).isEqualTo(fixture.second().at("/request/systemInstructions").asText());
      assertThat(prepared.request().outputJsonSchema()).isEqualTo(decode(fixture.second().at("/request/schemaBase64").asText()));
      assertThat(original.path("records")).hasSize(fixture.metadata().path("records").asInt());
      assertThat(original.path("questions")).hasSize(fixture.metadata().path("questions").asInt());
      assertThat(original.at("/providedEvidence/items")).hasSize(fixture.metadata().path("providedItems").asInt());
      assertThat(hash(original.path("evidenceMaterial")))
          .isEqualTo(fixture.first().at("/preparedSnapshot/sourceMap/readingProjectionReceipt/validationBasisSha256").asText());
      ObjectNode withNative = original.deepCopy();
      appendActualNativeRefs(fixture, withNative);
      assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("READ", withNative, fixture.map()))
          .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("existing claim record");
      System.out.println(fixture.label() + " old prompt UTF16=" + prepared.request().presentedPrompt().length()
          + " UTF8=" + prepared.request().presentedPrompt().getBytes(java.nio.charset.StandardCharsets.UTF_8).length
          + " schema=" + prepared.request().outputJsonSchema().size());
    }
  }

  @Test void actualCompositionProjectionRetainsOriginalOrderingAndOriginalThreeFields() throws Exception {
    var projection = OntologyReviewedComposition.class.getDeclaredMethod("claimReviewRecords", Map.class,
        ObjectNode.class, ObjectNode.class, ObjectNode.class);
    projection.setAccessible(true);
    for (Fixture fixture : fixtures()) {
      Map<String, ObjectNode> registered = registered(fixture);
      ObjectNode packet = N.objectNode();
      ArrayNode records = (ArrayNode) projection.invoke(null, registered, menu(fixture), packet, null);
      assertThat(records).isEqualTo(fixture.input().path("records"));
      assertThat(packet.path("recordSourceTasks").size()).isEqualTo(records.size());
      if (fixture.label().equals("reference-11")) {
        assertThat(registered.get(records.get(8).path("recordRef").asText()).at("/nativeRef/path").asText())
            .isEqualTo("/ontology/entities/0");
        assertThat(registered.get(records.get(4).path("recordRef").asText()).at("/nativeRef/path").asText())
            .isEqualTo("/ontology/entities/1");
        assertThat(registered.get(records.get(2).path("recordRef").asText()).at("/nativeRef/path").asText())
            .isEqualTo("/ontology/entities/2");
      }
    }
  }

  @Test void approvedSavedModelModeMustReachTheActualConsumerBeforeRequestConstruction() throws Exception {
    for (Fixture fixture : fixtures()) {
      ObjectNode input = fixture.input();
      appendActualNativeRefs(fixture, input);
      input.set("evidenceMaterial", fixture.model());
      ObjectNode map = fixture.map();
      map.put("ordinaryInputRepresentation", MODE);
      ObjectNode authority = (ObjectNode) map.path("existingClaimAuthority");
      authority.put("sourceProjectionRule", fixture.metadata().path("sourceProjectionRule").asText())
          .put("modelEvidenceSha256", hash(fixture.model()))
          .put("nativeRecordBindingsSha256", hash(bindings((ArrayNode) input.path("records"))));
      var prepared = OntologyRefinementMaterial.prepareScopedLive("READ", input, map);
      assertThat(prepared.input().path("evidenceMaterial")).isEqualTo(fixture.model());
      assertThat(prepared.input().path("records")).isEqualTo(input.path("records"));
      assertThat(prepared.request().systemInstructions()).contains("/evidenceMaterial", "taskRef");
      assertThat(prepared.request().presentedPrompt().length()).isLessThan(1_048_576);
      System.out.println(fixture.label() + " new prompt UTF16=" + prepared.request().presentedPrompt().length()
          + " UTF8=" + prepared.request().presentedPrompt().getBytes(java.nio.charset.StandardCharsets.UTF_8).length
          + " schema=" + prepared.request().outputJsonSchema().size());
    }
  }

  @Test void savedModelRowsRejectTransportDriftAndBlindCheckKeepsTheExactBusinessMaterial() throws Exception {
    var blindCheck = OntologyRecordCorrectionLoop.class.getDeclaredMethod("prepareBlindExistingClaimCheck", ObjectNode.class);
    blindCheck.setAccessible(true);
    for (Fixture fixture : fixtures()) {
      ObjectNode input = fixture.input(); appendActualNativeRefs(fixture, input);
      input.set("evidenceMaterial", fixture.model());
      ObjectNode map = fixture.map().put("ordinaryInputRepresentation", MODE);
      ((ObjectNode) map.path("existingClaimAuthority"))
          .put("sourceProjectionRule", fixture.metadata().path("sourceProjectionRule").asText())
          .put("modelEvidenceSha256", hash(fixture.model()))
          .put("nativeRecordBindingsSha256", hash(bindings((ArrayNode) input.path("records"))));
      ObjectNode goal = N.objectNode().put("scopeRef", input.path("scopeRef").asText());
      goal.set("input", input); goal.set("sourceMap", map);
      var check = (OntologyRefinementInput.PreparedRead) blindCheck.invoke(null, goal);
      ObjectNode expected = input.deepCopy(); expected.remove("taskRef");
      ObjectNode actual = check.input(); actual.remove("taskRef");
      assertThat(actual).isEqualTo(expected);
      assertThat(check.request().taskKind()).isEqualTo("ONTOLOGY_SCOPED_CHECK");
      assertThat(check.request().systemInstructions()).isEqualTo(
          OntologyRefinementMaterial.prepareScopedLive("READ", input, map).request().systemInstructions());
      assertThat(check.input().has("actualProposal")).isFalse();
      for (java.util.function.Consumer<ObjectNode> mutation : java.util.List.<java.util.function.Consumer<ObjectNode>>of(
          value -> ((ObjectNode) value.at("/records/0/nativeRef")).put("taskRef", "foreign-task"),
          value -> ((ObjectNode) value.at("/records/0/nativeRef")).put("category", "entities"),
          value -> ((ObjectNode) value.at("/records/0/nativeRef")).put("path", "/ontology/relations/9999"),
          value -> ((ObjectNode) value.at("/records/0")).remove("nativeRef"),
          value -> ((ObjectNode) value.at("/records/0/value")).put("meaning", "substituted preimage"),
          value -> ((ArrayNode) value.path("records")).add(value.at("/records/0").deepCopy()),
          value -> ((ObjectNode) value.path("evidenceMaterial")).put("readingColumnShapes", "drift"))) {
        ObjectNode drift = input.deepCopy(); mutation.accept(drift);
        assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("READ", drift, map))
            .isInstanceOf(IllegalArgumentException.class);
      }
      for (String invalid : java.util.List.of("unknown", "")) {
        ObjectNode invalidMap = map.deepCopy().put("ordinaryInputRepresentation", invalid);
        assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("READ", input, invalidMap))
            .isInstanceOf(IllegalArgumentException.class);
      }
      ObjectNode nullMode = map.deepCopy().putNull("ordinaryInputRepresentation");
      assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("READ", input, nullMode))
          .isInstanceOf(IllegalArgumentException.class);
      ObjectNode wrongRoute = map.deepCopy().put("ordinaryReviewScope", "MANUAL_MENU");
      assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("READ", input, wrongRoute))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  private static Map<String, ObjectNode> registered(Fixture fixture) {
    Map<String, ObjectNode> registered = new LinkedHashMap<>();
    for (JsonNode witness : fixture.metadata().path("nativeBindingsWitness")) {
      ObjectNode nativeRef = (ObjectNode) witness.path("nativeRef");
      JsonNode value = fixture.first().path("response").at(nativeRef.path("path").asText());
      assertThat(value.isObject()).isTrue();
      assertThat(hash(value)).isEqualTo(witness.path("valueSha256").asText());
      assertThat(nativeRef.path("taskRef").asText()).isEqualTo(fixture.first().path("taskRef").asText());
      ObjectNode row = N.objectNode().put("recordRef", witness.path("recordRef").asText())
          .put("category", witness.path("category").asText()).put("nativeValueSha256", hash(value));
      row.set("nativeRef", nativeRef.deepCopy()); row.set("nativeValue", value.deepCopy());
      registered.put(row.path("recordRef").asText(), row);
    }
    return registered;
  }

  private static void appendActualNativeRefs(Fixture fixture, ObjectNode input) {
    Map<String, ObjectNode> registered = registered(fixture);
    for (JsonNode row : input.path("records")) {
      ObjectNode source = registered.get(row.path("recordRef").asText());
      assertThat(row.path("value")).isEqualTo(source.path("nativeValue"));
      assertThat(row.path("category")).isEqualTo(source.path("category"));
      ((ObjectNode) row).set("nativeRef", source.path("nativeRef").deepCopy());
    }
  }

  private static ArrayNode bindings(ArrayNode records) {
    ArrayNode bindings = N.arrayNode();
    for (JsonNode row : records) {
      ObjectNode binding = bindings.addObject().put("recordRef", row.path("recordRef").asText())
          .put("category", row.path("category").asText()).put("valueSha256", hash(row.path("value")));
      binding.set("nativeRef", row.path("nativeRef").deepCopy());
    }
    return bindings;
  }

  private static ObjectNode menu(Fixture fixture) {
    ObjectNode menu = N.objectNode().put("schemaVersion", "ontology-reading-driven-claim-review-questions")
        .put("materialTaskRef", fixture.first().path("taskRef").asText())
        .put("scopeRef", fixture.input().path("scopeRef").asText());
    ArrayNode questions = menu.putArray("questions");
    for (JsonNode question : fixture.input().path("questions")) {
      ObjectNode declared = ((ObjectNode) question).deepCopy();
      declared.remove(java.util.List.of("questionRef", "scopeRef"));
      declared.putArray("sourceObservationRefs"); questions.add(declared);
    }
    return menu;
  }

  private static java.util.List<Fixture> fixtures() throws Exception {
    Path directory = Path.of(System.getProperty("ordinary.second.material.fixtures"));
    ObjectNode manifest = read(directory.resolve("fixtures.json"), null);
    var fixtures = new java.util.ArrayList<Fixture>();
    for (JsonNode sample : manifest.path("samples")) {
      ObjectNode metadata = (ObjectNode) sample;
      ObjectNode first = read(directory.resolve(sample.at("/firstOutcome/file").asText()), sample.at("/firstOutcome/sha256").asText());
      ObjectNode second = read(directory.resolve(sample.at("/secondOutcome/file").asText()), sample.at("/secondOutcome/sha256").asText());
      fixtures.add(new Fixture(sample.path("label").asText(), metadata, first, second));
    }
    return fixtures;
  }

  private static ObjectNode read(Path path, String expectedHash) throws Exception {
    assertThat(Files.size(path)).isLessThanOrEqualTo(8_388_608);
    byte[] bytes = Files.readAllBytes(path);
    if (expectedHash != null) assertThat(OntologyPublicationSupport.sha256Hex(bytes)).isEqualTo(expectedHash);
    return (ObjectNode) JSON.parseStrictJson(ImmutableBytes.copyOf(bytes));
  }
  private static ImmutableBytes decode(String value) { return ImmutableBytes.copyOf(Base64.getDecoder().decode(value)); }
  private static String hash(JsonNode value) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()); }
  private record Fixture(String label, ObjectNode metadata, ObjectNode first, ObjectNode second) {
    ImmutableBytes inputBytes() { return decode(second.at("/request/inputBase64").asText()); }
    ObjectNode input() { return (ObjectNode) JSON.parseCanonical(inputBytes()); }
    ObjectNode map() { return ((ObjectNode) second.at("/metadata/sourceMap")).deepCopy(); }
    ObjectNode model() { return (ObjectNode) JSON.parseCanonical(decode(first.at("/preparedSnapshot/request/untrustedInputBase64").asText())); }
  }
}
