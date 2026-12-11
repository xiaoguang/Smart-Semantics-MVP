package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Ordinary records retain model statements without the historical semantic answer templates. */
class OntologyReadingDrivenContractTest {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;
  private static final List<String> CATEGORIES = List.of(
      "entities", "identities", "properties", "relations", "actions", "rules", "processes",
      "dimensions", "measures", "metrics");

  @Test
  void allFourKindsRoundTripEmptyOrdinaryOntologiesUnderExactNewIdentities() {
    for (OntologyUseKind kind : OntologyUseKind.values()) {
      String task = "ordinary-" + kind.name();
      JsonNode schema = schema(kind, task, input(kind, task));
      ObjectNode raw = response(kind, task);
      OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(raw), schema);
      assertThat(parsed.schemaVersion()).isEqualTo(switch (kind) {
        case LOCAL -> "urn:sourceanalysis:ontology-local-reading-driven-response";
        case REFERENCE -> "urn:sourceanalysis:ontology-reference-reading-driven-response";
        case COMPUTATION -> "urn:sourceanalysis:ontology-computation-reading-driven-response";
        case BUSINESS_BINDING -> "urn:sourceanalysis:ontology-business-binding-reading-driven-response";
      });
      assertThat(parsed.toJson()).isEqualTo(raw);
      assertThat(OntologyUseResponse.reopen(parsed.canonicalJson(), schema).canonicalJson())
          .isEqualTo(parsed.canonicalJson());
      assertThat(raw.has("schemaVersion")).isFalse();
      OntologyUseWireContract.requireProviderCompatible(schema);
    }
  }

  @Test
  void arbitraryExpressionsRolesUnitsAndRepeatedInputsSurviveWithoutQuantityOrStageTemplates() {
    String task = "ordinary-model-statements";
    JsonNode schema = schema(OntologyUseKind.LOCAL, task, input(OntologyUseKind.LOCAL, task));
    ObjectNode raw = response(OntologyUseKind.LOCAL, task);
    ObjectNode ontology = (ObjectNode) raw.path("ontology");
    record(ontology.withArray("entities"), "model may be wrong");
    ObjectNode measure = record(ontology.withArray("measures"), "arbitrary measure");
    ObjectNode detail = measure.withArray("details").addObject().put("name", "expression")
        .put("value", "opaque(a, a, a) / banana; phase=unreported");
    ObjectNode entity = ref(task, "entities", "/ontology/entities/0");
    detail.putArray("relatedRefs").add(entity).add(entity.deepCopy()).add(entity.deepCopy());
    measure.withArray("details").addObject().put("name", "unit").put("value", "bananas")
        .putArray("relatedRefs");
    ObjectNode first = record(ontology.withArray("relations"), "first role");
    first.set("fromEntityRef", entity);
    first.set("toEntityRef", entity.deepCopy());
    ObjectNode second = record(ontology.withArray("relations"), "different role and condition");
    second.set("fromEntityRef", entity.deepCopy());
    second.putNull("toEntityRef");
    second.withArray("conditions").addObject().put("expression", "unknown branch")
        .put("meaning", "model reported condition").putArray("evidence");
    OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(raw), schema);
    assertThat(parsed.toJson()).isEqualTo(raw);
    assertThat(parsed.toJson().at("/ontology/measures/0/details/0/relatedRefs")).hasSize(3);
    assertThat(parsed.toJson().at("/ontology/relations")).hasSize(2);
    assertThat(parsed.toJson().at("/ontology/measures/0").has("family")).isFalse();
    assertThat(parsed.toJson().at("/ontology/measures/0").has("valueStages")).isFalse();
  }

  @Test
  void bindingScopeAndAllTenNestedRecordAddressesRemainExact() {
    String task = "ordinary-bindings";
    JsonNode schema = schema(OntologyUseKind.BUSINESS_BINDING, task,
        input(OntologyUseKind.BUSINESS_BINDING, task));
    ObjectNode raw = response(OntologyUseKind.BUSINESS_BINDING, task);
    ObjectNode ontology = (ObjectNode) raw.path("bindingResults").path("B/~1").path("ontology");
    for (String category : CATEGORIES) {
      ObjectNode record = record(ontology.withArray(category), category);
      if ("relations".equals(category)) {
        record.putNull("fromEntityRef");
        record.putNull("toEntityRef");
      }
    }
    OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(raw), schema);
    List<OntologyRecordRef> directory = directory(parsed);
    assertThat(directory).hasSize(10);
    assertThat(directory).contains(
        new OntologyRecordRef(task, "entities", "/bindingResults/B~1~01/ontology/entities/0"),
        new OntologyRecordRef(task, "measures", "/bindingResults/B~1~01/ontology/measures/0"),
        new OntologyRecordRef(task, "relations", "/bindingResults/B~1~01/ontology/relations/0"));
    ObjectNode changedBinding = raw.deepCopy();
    ((ObjectNode) changedBinding.path("bindingResults").path("B/~1")).set("bindingRef",
        ref("reference-task", "relations", "/ontology/relations/9"));
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(changedBinding), schema))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void ordinaryPrerequisitesExposeActualRecordsWithoutHistoricalAdmissionAndCarryExactIdentity() {
    String task = "ordinary-prior";
    ObjectNode raw = response(OntologyUseKind.LOCAL, task);
    record(((ObjectNode) raw.path("ontology")).withArray("measures"), "unreviewed measure");
    OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(raw),
        schema(OntologyUseKind.LOCAL, task, input(OntologyUseKind.LOCAL, task)));
    OntologyRecordRef measure = new OntologyRecordRef(task, "measures", "/ontology/measures/0");
    ObjectNode diagnostics = J.objectNode();
    diagnostics.putArray("issues").addObject().put("severity", "ERROR");
    OntologyUsePrerequisites prerequisites = OntologyUsePrerequisites.of(List.of(
        new OntologyUsePrerequisites.Snapshot(task, OntologyUseKind.LOCAL, parsed, diagnostics,
            List.of())));
    assertThat(prerequisites.toJson().get(0).path("schemaVersion").asText())
        .isEqualTo("urn:sourceanalysis:ontology-local-reading-driven-response");
    assertThat(prerequisites.toJson().get(0).path("response")).isEqualTo(raw);

    String nextTask = "ordinary-next";
    ObjectNode nextInput = input(OntologyUseKind.REFERENCE, nextTask);
    nextInput.set("taskPrerequisites", prerequisites.toJson());
    ObjectNode nextRaw = response(OntologyUseKind.REFERENCE, nextTask);
    record(((ObjectNode) nextRaw.path("ontology")).withArray("rules"), "acts on prior measure")
        .withArray("relatedRefs").add(measure.toJson());
    assertThat(OntologyUseResponse.parse(bytes(nextRaw),
        schema(OntologyUseKind.REFERENCE, nextTask, nextInput)).toJson()).isEqualTo(nextRaw);

    ObjectNode broken = nextInput.deepCopy();
    ((ObjectNode) broken.path("taskPrerequisites").get(0)).withArray("validReferences")
        .add(ref(task, "measures", "/ontology/measures/8"));
    assertThatThrownBy(() -> schema(OntologyUseKind.REFERENCE, nextTask, broken))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void basicTaskTypesSourceMenusAndExactSchemaOwnershipRemainStrict() {
    String task = "ordinary-structural";
    JsonNode schema = schema(OntologyUseKind.COMPUTATION, task,
        input(OntologyUseKind.COMPUTATION, task));
    ObjectNode raw = response(OntologyUseKind.COMPUTATION, task);
    ObjectNode record = record(((ObjectNode) raw.path("ontology")).withArray("metrics"), "metric");
    record.withArray("evidence").addObject().put("sourceRef", "source-1")
        .put("quote", "frozen text").put("contextBefore", "").put("contextAfter", "");
    assertThat(OntologyUseResponse.parse(bytes(raw), schema).toJson()).isEqualTo(raw);
    ObjectNode wrongTask = raw.deepCopy().put("taskRef", "another-task");
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(wrongTask), schema))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongType = raw.deepCopy();
    ((ObjectNode) wrongType.at("/ontology/metrics/0")).put("relatedRefs", "invented string ref");
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(wrongType), schema))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongSource = raw.deepCopy();
    ((ObjectNode) wrongSource.at("/ontology/metrics/0/evidence/0")).put("sourceRef", "not-issued");
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(wrongSource), schema))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode unknownSchema = schema.deepCopy();
    unknownSchema.put("$id", "urn:sourceanalysis:ontology-computation-reading-driven-response-v999");
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(raw), unknownSchema))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode input(OntologyUseKind kind, String task) {
    ObjectNode input = J.objectNode().put("schemaVersion", "ontology-use-input-v1");
    input.putObject("task").put("taskRef", task).put("kind", kind.name());
    if (kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING)
      ((ObjectNode) input.path("task")).put("kindVariant", "GENERAL_LINK");
    input.putArray("sourceUnits").addObject().put("unitRef", "source-1");
    input.putArray("uses").addObject().put("useRef", "use-1");
    input.putArray("bodyStore");
    input.putArray("necessaryLinks");
    input.putArray("technicalGaps");
    input.putArray("validReferenceCatalog");
    if (kind == OntologyUseKind.BUSINESS_BINDING)
      input.putObject("availableBindings").putObject("B/~1").set("relationRef",
          ref("reference-task", "relations", "/ontology/relations/0"));
    return input;
  }

  private static ObjectNode response(OntologyUseKind kind, String task) {
    ObjectNode raw = J.objectNode().put("taskRef", task).put("kind", kind.name());
    raw.putArray("unknowns");
    ObjectNode scope = raw.putObject("scopeAssessment");
    scope.putArray("readUseRefs").add("use-1");
    scope.putArray("unresolvedScope");
    scope.putArray("limitations");
    if (kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING)
      raw.put("kindVariant", "GENERAL_LINK");
    ObjectNode ontology;
    if (kind == OntologyUseKind.BUSINESS_BINDING) {
      ObjectNode binding = raw.putObject("bindingResults").putObject("B/~1");
      binding.set("bindingRef", ref("reference-task", "relations", "/ontology/relations/0"));
      ontology = binding.putObject("ontology");
    } else ontology = raw.putObject("ontology");
    CATEGORIES.forEach(ontology::putArray);
    return raw;
  }

  private static ObjectNode record(ArrayNode array, String name) {
    ObjectNode record = array.addObject().put("businessName", name).put("meaning", "");
    record.putArray("relatedRefs");
    record.putArray("conditions");
    record.putArray("evidence");
    record.putArray("limitations");
    record.putArray("details");
    return record;
  }

  private static ObjectNode ref(String task, String category, String path) {
    return J.objectNode().put("taskRef", task).put("category", category).put("path", path);
  }

  private static ImmutableBytes bytes(ObjectNode value) {
    return ImmutableBytes.copyOf(value.toString().getBytes(StandardCharsets.UTF_8));
  }

  private static JsonNode schema(OntologyUseKind kind, String task, ObjectNode input) {
    return OntologyUseWireContract.schemaForReadingDriven(kind, task, input);
  }

  private static List<OntologyRecordRef> directory(OntologyUseResponse response) {
    return OntologyUsePrerequisites.completeRecordDirectory(response);
  }
}
