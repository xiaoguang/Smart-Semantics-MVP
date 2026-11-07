package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Bounded BUSINESS_BINDING v2 record consumption and per-binding quantity checks. */
class OntologyScopedBindingValidationTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final List<String> FAMILIES = OntologyUseP07Fixture.FAMILIES;
  private static final String POPULATED_FAMILY = "POST_SAVE_AGGREGATE";
  private static final List<String> POPULATED_FAMILIES = List.of(POPULATED_FAMILY);

  @Test
  void v2IndexesEachBindingAndDerivesMetricsFromItsActualOwners() {
    PreparedOntologyUseRequest prepared = actualBindingPrepared();
    ObjectNode raw = businessV2Response(prepared);
    Validated validated = validate(prepared, raw);
    assertPositiveV2Baseline(prepared, raw, validated.report());

    List<String> bindingKeys = bindingKeys(prepared);
    assertThat(bindingKeys).hasSize(2);
    assertThat(ownerRefs(prepared, bindingKeys.get(0)))
        .as("the neutral SOURCE fixture has two distinct actual binding owner pairs")
        .isNotEqualTo(ownerRefs(prepared, bindingKeys.get(1)));

    for (String bindingKey : bindingKeys) {
      JsonNode availableBinding = availableBindings(prepared).path(bindingKey);
      assertThat(raw.path("bindingResults").path(bindingKey).path("bindingRef"))
          .isEqualTo(availableBinding.path("relationRef"));
      assertActualRelationIsStillExposed(prepared, availableBinding.path("relationRef"));

      for (String family : POPULATED_FAMILIES) {
        OntologyRecordRef firstMeasure = measureRef(prepared, bindingKey, family, 0);
        OntologyRecordRef secondMeasure = measureRef(prepared, bindingKey, family, 1);
        OntologyRecordRef comparison = comparisonRef(prepared, bindingKey, family);
        assertThat(completeDirectory(raw, prepared)).contains(firstMeasure, secondMeasure, comparison);
        assertThat(validated.report().validReferences()).contains(firstMeasure, secondMeasure, comparison);

        List<JsonNode> metrics = metricsFor(validated.report(), comparison);
        assertThat(metrics).hasSize(2);
        assertThat(metricOperators(metrics)).containsExactlyInAnyOrder("SUBTRACT", "DIVIDE");
        for (JsonNode metric : metrics) {
          assertThat(metric.path("nature").asText()).isEqualTo("ANALYSIS_PROPOSAL");
          assertThat(metric.path("semanticReviewState").asText())
              .isEqualTo("CANDIDATE_UNREVIEWED");
          assertThat(metric.path("comparisonRef")).isEqualTo(comparison.toJson());
          assertThat(metricOwnerRefs(metric))
              .containsExactlyInAnyOrderElementsOf(ownerRefs(prepared, bindingKey));
          String operator = metric.path("operator").asText();
          List<OntologyRecordRef> expectedMeasures =
              "SUBTRACT".equals(operator)
                  ? List.of(firstMeasure, secondMeasure)
                  : List.of(secondMeasure, firstMeasure);
          assertThat(metricMeasureRefs(metric)).containsExactlyElementsOf(expectedMeasures);
        }
      }
    }
    assertThat(validated.report().toJson().path("derivedOntology").path("metrics").toString())
        .doesNotContain("existingFormulaRef");
  }

  @Test
  void crossBindingMeasureReferencesInvalidateOnlyThatComparisonAndDependents() {
    PreparedOntologyUseRequest prepared = actualBindingPrepared();
    ObjectNode raw = businessV2Response(prepared);
    List<String> bindingKeys = bindingKeys(prepared);
    String firstBinding = bindingKeys.get(0);
    String secondBinding = bindingKeys.get(1);
    String family = POPULATED_FAMILY;
    ObjectNode comparison =
        (ObjectNode)
            raw.at(comparisonRef(prepared, secondBinding, family).path());
    comparison.set(
        "baselineRole",
        OntologyUseP07Fixture.resolvedRef(measureRef(prepared, firstBinding, family, 0)));
    comparison.set(
        "cumulativeRole",
        OntologyUseP07Fixture.resolvedRef(measureRef(prepared, firstBinding, family, 1)));

    Validated validated = validate(prepared, raw);
    assertThat(validated.report().structureValid()).isTrue();
    assertThat(validated.report().validReferences())
        .contains(
            measureRef(prepared, firstBinding, family, 0),
            measureRef(prepared, firstBinding, family, 1),
            measureRef(prepared, secondBinding, family, 0),
            measureRef(prepared, secondBinding, family, 1))
        .doesNotContain(comparisonRef(prepared, secondBinding, family));
    assertThat(metricsFor(validated.report(), comparisonRef(prepared, firstBinding, family)))
        .hasSize(2);
    assertThat(metricsFor(validated.report(), comparisonRef(prepared, secondBinding, family)))
        .isEmpty();
    assertThat(validated.report().snapshot().orElseThrow().response().toJson()).isEqualTo(raw);
  }

  @Test
  void crossBindingFormulaMeasureOperandInvalidatesOnlyItsMeasureComparisonAndDependents() {
    PreparedOntologyUseRequest prepared = actualBindingPrepared();
    ObjectNode raw = businessV2Response(prepared);
    Validated baseline = validate(prepared, raw);
    assertPositiveV2Baseline(prepared, raw, baseline.report());

    List<String> bindingKeys = bindingKeys(prepared);
    String firstBinding = bindingKeys.get(0);
    String secondBinding = bindingKeys.get(1);
    String family = POPULATED_FAMILY;
    OntologyRecordRef firstMeasure = measureRef(prepared, firstBinding, family, 0);
    OntologyRecordRef badMeasure = measureRef(prepared, secondBinding, family, 0);
    OntologyRecordRef secondMeasure = measureRef(prepared, secondBinding, family, 1);
    OntologyRecordRef firstComparison = comparisonRef(prepared, firstBinding, family);
    OntologyRecordRef secondComparison = comparisonRef(prepared, secondBinding, family);

    ObjectNode badMeasureValue = (ObjectNode) raw.at(badMeasure.path());
    JsonNode expression = badMeasureValue.path("expression");
    assertThat(expression.isObject()).isTrue();
    assertThat(expression.path("operator").asText()).isEqualTo("IDENTITY");
    JsonNode operands = expression.path("operands");
    assertThat(operands.isArray()).isTrue();
    assertThat(operands).hasSize(1);
    assertThat(operands.path(0).path("kind").asText()).isEqualTo("BINDING");
    assertThat(operands.path(0).path("binding").isObject()).isTrue();

    ObjectNode crossBindingOperand = JSON.objectNode();
    crossBindingOperand.put("kind", "MEASURE");
    crossBindingOperand.set("ref", firstMeasure.toJson());
    ((ArrayNode) operands).set(0, crossBindingOperand);
    ObjectNode rawBeforeValidation = raw.deepCopy();

    Validated validated = validate(prepared, raw);
    assertThat(validated.report().structureValid()).isTrue();
    assertThat(validated.report().validReferences())
        .contains(
            firstMeasure,
            measureRef(prepared, firstBinding, family, 1),
            firstComparison,
            secondMeasure)
        .doesNotContain(badMeasure, secondComparison);
    assertThat(metricsFor(validated.report(), firstComparison)).hasSize(2);
    assertThat(metricsFor(validated.report(), secondComparison)).isEmpty();
    assertThat(raw).isEqualTo(rawBeforeValidation);
  }

  @Test
  void missingRPrerequisiteRelationInvalidatesOnlyItsStaleBinding() {
    PreparedOntologyUseRequest prepared = actualBindingPrepared();
    ObjectNode raw = businessV2Response(prepared);
    Validated baseline = validate(prepared, raw);
    assertPositiveV2Baseline(prepared, raw, baseline.report());
    ObjectNode rawBeforeValidation = raw.deepCopy();

    List<String> bindingKeys = bindingKeys(prepared);
    String firstBinding = bindingKeys.get(0);
    String secondBinding = bindingKeys.get(1);
    JsonNode selectedRelation = availableBindings(prepared).path(secondBinding).path("relationRef");
    OntologyRecordRef removedRelation = recordFrom(selectedRelation);
    assertActualRelationIsStillExposed(prepared, selectedRelation);

    PreparedOntologyUseRequest corrupted = withoutPrerequisiteReference(prepared, removedRelation);
    assertThat(corrupted.packet().sourceMap().path("availableBindings"))
        .isEqualTo(prepared.packet().sourceMap().path("availableBindings"));
    assertThat(corrupted.packet().input().path("availableBindings"))
        .isEqualTo(prepared.packet().input().path("availableBindings"));
    assertThat(prerequisiteResponse(corrupted, removedRelation.taskRef()))
        .isEqualTo(prerequisiteResponse(prepared, removedRelation.taskRef()));
    assertThat(prerequisiteReferencePresent(corrupted, removedRelation)).isFalse();
    assertThat(prerequisiteReferencePresent(prepared, removedRelation)).isTrue();

    Validated validated = validate(corrupted, raw);
    assertThat(validated.report().structureValid()).isTrue();
    for (OntologyRecordRef record : bindingRecords(raw, prepared, firstBinding)) {
      assertThat(validated.report().validReferences()).contains(record);
    }
    for (OntologyRecordRef record : bindingRecords(raw, prepared, secondBinding)) {
      assertThat(validated.report().validReferences()).doesNotContain(record);
    }
    assertThat(metricsForBinding(validated.report(), firstBinding)).hasSize(2);
    assertThat(metricsForBinding(validated.report(), secondBinding)).isEmpty();
    assertThat(raw).isEqualTo(rawBeforeValidation);
  }

  @Test
  void privateAvailableOwnerDriftInvalidatesOnlyTheAffectedBindingFacts() {
    PreparedOntologyUseRequest prepared = actualBindingPrepared();
    List<String> bindingKeys = bindingKeys(prepared);
    String firstBinding = bindingKeys.get(0);
    String secondBinding = bindingKeys.get(1);
    assertActualRelationIsStillExposed(
        prepared, availableBindings(prepared).path(firstBinding).path("relationRef"));
    assertActualRelationIsStillExposed(
        prepared, availableBindings(prepared).path(secondBinding).path("relationRef"));
    ObjectNode tamperedSourceMap = prepared.packet().sourceMap();
    ObjectNode sourceMapBindings =
        (ObjectNode) tamperedSourceMap.path("availableBindings");
    ObjectNode firstOwners =
        (ObjectNode) sourceMapBindings.path(firstBinding).path("owners");
    ((ObjectNode) sourceMapBindings.path(secondBinding))
        .set("owners", firstOwners.deepCopy());
    PreparedOntologyUseRequest tampered = withSourceMap(prepared, tamperedSourceMap);

    ObjectNode raw = businessV2Response(prepared);
    Validated validated = validate(tampered, raw);
    assertThat(validated.report().structureValid()).isTrue();
    for (String family : POPULATED_FAMILIES) {
      assertThat(validated.report().validReferences())
          .contains(
              measureRef(tampered, firstBinding, family, 0),
              measureRef(tampered, firstBinding, family, 1));
      assertThat(validated.report().validReferences())
          .doesNotContain(
              measureRef(tampered, secondBinding, family, 0),
              measureRef(tampered, secondBinding, family, 1),
              comparisonRef(tampered, secondBinding, family));
      assertThat(metricsFor(validated.report(), comparisonRef(tampered, firstBinding, family)))
          .hasSize(2);
      assertThat(metricsFor(validated.report(), comparisonRef(tampered, secondBinding, family)))
          .isEmpty();
    }
    assertThat(validated.report().snapshot().orElseThrow().response().toJson()).isEqualTo(raw);
  }

  @Test
  void perBindingComparisonListFailureDoesNotSuppressTheOtherBinding() {
    PreparedOntologyUseRequest prepared = actualBindingPrepared();
    ObjectNode raw = businessV2Response(prepared);
    List<String> bindingKeys = bindingKeys(prepared);
    String firstBinding = bindingKeys.get(0);
    String secondBinding = bindingKeys.get(1);
    ArrayNode secondComparisons =
        (ArrayNode) raw.path("bindingResults").path(secondBinding).path("comparisons");
    assertThat(secondComparisons).isNotEmpty();
    secondComparisons.remove(0);

    Validated validated = validate(prepared, raw);
    assertThat(validated.report().structureValid()).isTrue();
    assertThat(metricsForBinding(validated.report(), firstBinding))
        .hasSize(POPULATED_FAMILIES.size() * 2);
    assertThat(metricsForBinding(validated.report(), secondBinding)).isEmpty();
    assertThat(validated.report().snapshot().orElseThrow().response().toJson()).isEqualTo(raw);
  }

  @Test
  void emptyV2BindingCatalogIsStructuredWithoutNoLinkOrDerivedFacts() {
    PreparedOntologyUseRequest prepared = actualBindingPrepared();
    ObjectNode raw = businessV2Response(prepared);
    ObjectNode results = (ObjectNode) raw.path("bindingResults");
    results.fields()
        .forEachRemaining(
            entry -> {
              ObjectNode binding = (ObjectNode) entry.getValue();
              ObjectNode families = (ObjectNode) binding.path("quantityFamilies");
              for (String family : FAMILIES) {
                families.set(family, emptyFamily());
              }
              ((ArrayNode) binding.path("comparisons")).removeAll();
              ((ArrayNode) binding.path("stateEffects")).removeAll();
              ((ArrayNode) binding.path("correctionRequests")).removeAll();
            });

    Validated validated = validate(prepared, raw);
    assertThat(validated.report().structureValid()).isTrue();
    assertThat(validated.report().contractComplete()).isTrue();
    assertThat(validated.report().validReferences())
        .noneMatch(reference ->
            Set.of("measures", "quantityComparisons", "valueStages", "valueSummaries")
                .contains(reference.category()));
    assertThat(validated.report().toJson().path("derivedOntology").path("metrics")).isEmpty();
    assertThat(raw.has("linkResults")).isFalse();
    assertThat(validated.report().snapshot().orElseThrow().response().toJson()).isEqualTo(raw);
  }

  @Test
  void existingV1BusinessBindingStillProducesItsPositiveDerivedMetrics() {
    PreparedOntologyUseRequest prepared = OntologyUseP07Fixture.prepared();
    ObjectNode raw = OntologyUseP07Fixture.positiveResponse(prepared);
    OntologyUseResponse response = OntologyUseResponse.parse(bytes(raw), prepared.schema());
    OntologyUseValidationReport report =
        new OntologyResultValidator().validate(prepared, response.canonicalJson());

    assertThat(report.structureValid()).isTrue();
    assertThat(report.contractComplete()).isTrue();
    assertThat(report.toJson().path("derivedOntology").path("metrics")).isNotEmpty();
    assertThat(report.toJson().path("derivedOntology").path("metrics").toString())
        .contains("/quantityFamilies/");
  }

  private static void assertPositiveV2Baseline(
      PreparedOntologyUseRequest prepared, ObjectNode raw, OntologyUseValidationReport report) {
    assertThat(report.structureValid()).isTrue();
    assertThat(report.contractComplete()).isTrue();
    assertThat(raw.path("kindVariant").asText())
        .isEqualTo(prepared.packet().input().path("task").path("kindVariant").asText());
    assertThat(fieldNames(raw.path("bindingResults")))
        .containsExactlyElementsOf(bindingKeys(prepared));
    assertThat(report.snapshot().orElseThrow().response().toJson()).isEqualTo(raw);
    for (String bindingKey : bindingKeys(prepared)) {
      ObjectNode families =
          (ObjectNode) raw.path("bindingResults").path(bindingKey).path("quantityFamilies");
      assertThat(fieldNames(families)).containsExactlyElementsOf(FAMILIES);
      assertThat(families.path(POPULATED_FAMILY).path("state").asText())
          .isEqualTo("PROVIDED");
      for (String family : FAMILIES) {
        if (POPULATED_FAMILY.equals(family)) continue;
        assertThat(families.path(family).path("state").asText()).isEqualTo("NOT_FOUND");
        assertThat(families.path(family).path("measures")).isEmpty();
        assertThat(families.path(family).path("comparisons")).isEmpty();
      }
    }
  }

  static ObjectNode businessV2Response(PreparedOntologyUseRequest prepared) {
    // The actual C prerequisite has no transform. false is safe only because UI_CURRENT is
    // discarded below; this Bv2 fixture never presents UI_CURRENT as a proven family.
    ObjectNode source = OntologyUseP07Fixture.positiveResponse(prepared, false);
    ObjectNode result = source.deepCopy();
    ObjectNode legacyFamilies = (ObjectNode) source.path("quantityFamilies");
    result.remove("quantityFamilies");
    result.remove("comparisons");
    result.remove("stateEffects");
    result.remove("correctionRequests");
    result.put(
        "kindVariant", prepared.packet().input().path("task").path("kindVariant").asText());

    ObjectNode bindingResults = result.putObject("bindingResults");
    ObjectNode available = availableBindings(prepared);
    available.fields()
        .forEachRemaining(
            entry -> {
              String bindingKey = entry.getKey();
              ObjectNode binding = bindingResults.putObject(bindingKey);
              binding.set("bindingRef", entry.getValue().path("relationRef").deepCopy());
              ObjectNode families = binding.putObject("quantityFamilies");
              List<String> ownerSlots = fieldNames(entry.getValue().path("owners"));
              assertThat(ownerSlots).hasSize(2);
              for (String family : FAMILIES) {
                ObjectNode familyResult;
                if (POPULATED_FAMILIES.contains(family)) {
                  familyResult = (ObjectNode) legacyFamilies.path(family).deepCopy();
                  localizeRecordReferences(
                      familyResult, prepared.packet().task().taskRef(), bindingKey);
                  ArrayNode measures = (ArrayNode) familyResult.path("measures");
                  assertThat(measures).hasSize(2);
                  ((ObjectNode) measures.get(0)).put("ownerSlot", ownerSlots.get(0));
                  ((ObjectNode) measures.get(1)).put("ownerSlot", ownerSlots.get(1));
                } else {
                  // The remaining four families are explicit gaps, not invented quantity facts.
                  familyResult = emptyFamily();
                }
                families.set(family, familyResult);
              }
              assertThat(fieldNames(families)).containsExactlyElementsOf(FAMILIES);
              ArrayNode comparisons = binding.putArray("comparisons");
              for (String family : POPULATED_FAMILIES) {
                comparisons.add(comparisonRef(prepared, bindingKey, family).toJson());
              }
              binding.putArray("stateEffects");
              binding.putArray("correctionRequests");
            });
    return result;
  }

  private static ObjectNode emptyFamily() {
    ObjectNode family = JSON.objectNode().put("state", "NOT_FOUND");
    family.putArray("measures");
    family.putArray("comparisons");
    family.putArray("gaps").add("neutral empty Bv2 catalog fixture");
    return family;
  }

  private static void localizeRecordReferences(
      JsonNode node, String taskRef, String bindingKey) {
    if (node instanceof ObjectNode object) {
      if (taskRef.equals(object.path("taskRef").asText())
          && object.path("path").isTextual()
          && object.path("path").asText().startsWith("/quantityFamilies/")) {
        object.put(
            "path",
            "/bindingResults/" + pointerToken(bindingKey) + object.path("path").asText());
      }
      object.fields()
          .forEachRemaining(entry -> localizeRecordReferences(entry.getValue(), taskRef, bindingKey));
    } else if (node instanceof ArrayNode array) {
      for (JsonNode value : array) localizeRecordReferences(value, taskRef, bindingKey);
    }
  }

  private static PreparedOntologyUseRequest actualBindingPrepared() {
    try {
      Method sourceFixture =
          OntologyScopedBindingRequestTest.class.getDeclaredMethod("sourceFixture");
      sourceFixture.setAccessible(true);
      Object fixture = sourceFixture.invoke(null);
      Method prepareBinding =
          OntologyScopedBindingRequestTest.class
              .getDeclaredMethod("prepareBinding", sourceFixture.getReturnType());
      prepareBinding.setAccessible(true);
      Object prepared = prepareBinding.invoke(null, fixture);
      assertThat(prepared).isInstanceOf(PreparedOntologyUseRequest.class);
      return (PreparedOntologyUseRequest) prepared;
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("actual Bv2 sourceFixture/prepareBinding failed", cause);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("actual Bv2 sourceFixture/prepareBinding API is unavailable", failure);
    }
  }

  private static PreparedOntologyUseRequest withSourceMap(
      PreparedOntologyUseRequest original, ObjectNode sourceMap) {
    PreparedUse packet =
        new PreparedUse(
            original.packet().task(),
            original.packet().input(),
            sourceMap,
            original.packet().organizationReceipt());
    return new PreparedOntologyUseRequest(
        packet,
        original.request(),
        original.fingerprint(),
        original.schema(),
        original.measurements(),
        original.executionIdentity());
  }

  private static PreparedOntologyUseRequest withoutPrerequisiteReference(
      PreparedOntologyUseRequest original, OntologyRecordRef removed) {
    ObjectNode input = original.packet().input();
    JsonNode snapshots = input.path("taskPrerequisites");
    assertThat(snapshots.isArray()).isTrue();
    int removedCount = 0;
    for (JsonNode snapshot : snapshots) {
      if (!removed.taskRef().equals(snapshot.path("taskRef").asText())) continue;
      JsonNode values = snapshot.path("validReferences");
      assertThat(values.isArray()).isTrue();
      ArrayNode references = (ArrayNode) values;
      for (int index = references.size() - 1; index >= 0; index--) {
        if (removed.toJson().equals(references.get(index))) {
          references.remove(index);
          removedCount++;
        }
      }
    }
    assertThat(removedCount).isEqualTo(1);

    PreparedUse packet =
        new PreparedUse(
            original.packet().task(),
            input,
            original.packet().sourceMap(),
            original.packet().organizationReceipt());
    StructuredModelRequest request = original.request();
    StructuredModelRequest corruptedRequest =
        new StructuredModelRequest(
            request.taskId(),
            request.taskKind(),
            request.systemInstructions(),
            bytes(input),
            request.outputJsonSchema(),
            request.maxOutputBytes());
    return new PreparedOntologyUseRequest(
        packet,
        corruptedRequest,
        original.fingerprint(),
        original.schema(),
        original.measurements(),
        original.executionIdentity());
  }

  private static Validated validate(PreparedOntologyUseRequest prepared, ObjectNode raw) {
    OntologyUseResponse response = OntologyUseResponse.parse(bytes(raw), prepared.schema());
    return new Validated(
        response,
        new OntologyResultValidator().validate(prepared, response.canonicalJson()));
  }

  private static ObjectNode availableBindings(PreparedOntologyUseRequest prepared) {
    JsonNode value = prepared.packet().input().path("availableBindings");
    assertThat(value).isInstanceOf(ObjectNode.class);
    return (ObjectNode) value;
  }

  private static List<String> bindingKeys(PreparedOntologyUseRequest prepared) {
    return fieldNames(availableBindings(prepared));
  }

  private static void assertActualRelationIsStillExposed(
      PreparedOntologyUseRequest prepared, JsonNode relation) {
    assertThat(relation.isObject()).isTrue();
    String taskRef = relation.path("taskRef").asText();
    for (JsonNode snapshot : prepared.packet().input().path("taskPrerequisites")) {
      if (!taskRef.equals(snapshot.path("taskRef").asText())) continue;
      for (JsonNode valid : snapshot.path("validReferences")) {
        if (relation.equals(valid)) return;
      }
    }
    throw new AssertionError("actual Bv2 relation is not in its real R valid-reference catalog");
  }

  private static List<OntologyRecordRef> completeDirectory(
      ObjectNode raw, PreparedOntologyUseRequest prepared) {
    return OntologyUsePrerequisites.completeRecordDirectory(
        prepared.packet().task().taskRef(), OntologyUseKind.BUSINESS_BINDING, raw);
  }

  private static List<OntologyRecordRef> bindingRecords(
      ObjectNode raw, PreparedOntologyUseRequest prepared, String bindingKey) {
    String prefix = "/bindingResults/" + pointerToken(bindingKey) + "/";
    return completeDirectory(raw, prepared).stream()
        .filter(reference -> reference.path().startsWith(prefix))
        .toList();
  }

  private static boolean prerequisiteReferencePresent(
      PreparedOntologyUseRequest prepared, OntologyRecordRef expected) {
    for (JsonNode snapshot : prepared.packet().input().path("taskPrerequisites")) {
      for (JsonNode reference : snapshot.path("validReferences")) {
        if (expected.toJson().equals(reference)) return true;
      }
    }
    return false;
  }

  private static JsonNode prerequisiteResponse(
      PreparedOntologyUseRequest prepared, String taskRef) {
    for (JsonNode snapshot : prepared.packet().input().path("taskPrerequisites")) {
      if (taskRef.equals(snapshot.path("taskRef").asText())) return snapshot.path("response");
    }
    throw new AssertionError("missing actual prerequisite snapshot: " + taskRef);
  }

  private static OntologyRecordRef measureRef(
      PreparedOntologyUseRequest prepared, String bindingKey, String family, int index) {
    return record(
        prepared,
        "measures",
        "/bindingResults/"
            + pointerToken(bindingKey)
            + "/quantityFamilies/"
            + pointerToken(family)
            + "/measures/"
            + index);
  }

  private static OntologyRecordRef comparisonRef(
      PreparedOntologyUseRequest prepared, String bindingKey, String family) {
    return record(
        prepared,
        "quantityComparisons",
        "/bindingResults/"
            + pointerToken(bindingKey)
            + "/quantityFamilies/"
            + pointerToken(family)
            + "/comparisons/0");
  }

  private static OntologyRecordRef record(
      PreparedOntologyUseRequest prepared, String category, String path) {
    return new OntologyRecordRef(prepared.packet().task().taskRef(), category, path);
  }

  private static List<OntologyRecordRef> ownerRefs(
      PreparedOntologyUseRequest prepared, String bindingKey) {
    List<OntologyRecordRef> result = new ArrayList<>();
    availableBindings(prepared)
        .path(bindingKey)
        .path("owners")
        .elements()
        .forEachRemaining(value -> result.add(recordFrom(value)));
    return result;
  }

  private static List<JsonNode> metricsFor(
      OntologyUseValidationReport report, OntologyRecordRef comparison) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode metric : report.toJson().path("derivedOntology").path("metrics")) {
      if (comparison.toJson().equals(metric.path("comparisonRef"))) result.add(metric);
    }
    return result;
  }

  private static List<JsonNode> metricsForBinding(
      OntologyUseValidationReport report, String bindingKey) {
    List<JsonNode> result = new ArrayList<>();
    String prefix = "/bindingResults/" + pointerToken(bindingKey) + "/";
    for (JsonNode metric : report.toJson().path("derivedOntology").path("metrics")) {
      if (metric.path("comparisonRef").path("path").asText().startsWith(prefix)) {
        result.add(metric);
      }
    }
    return result;
  }

  private static List<String> metricOperators(List<JsonNode> metrics) {
    List<String> result = new ArrayList<>();
    for (JsonNode metric : metrics) result.add(metric.path("operator").asText());
    return result;
  }

  private static List<OntologyRecordRef> metricMeasureRefs(JsonNode metric) {
    List<OntologyRecordRef> result = new ArrayList<>();
    for (JsonNode value : metric.path("measureRefs")) result.add(recordFrom(value));
    return result;
  }

  private static List<OntologyRecordRef> metricOwnerRefs(JsonNode metric) {
    List<OntologyRecordRef> result = new ArrayList<>();
    for (JsonNode value : metric.path("ownerRefs")) result.add(recordFrom(value));
    return result;
  }

  private static OntologyRecordRef recordFrom(JsonNode value) {
    return new OntologyRecordRef(
        value.path("taskRef").asText(),
        value.path("category").asText(),
        value.path("path").asText());
  }

  private static List<String> fieldNames(JsonNode value) {
    List<String> result = new ArrayList<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static ImmutableBytes bytes(ObjectNode value) {
    return ImmutableBytes.copyOf(value.toString().getBytes(StandardCharsets.UTF_8));
  }

  private record Validated(OntologyUseResponse response, OntologyUseValidationReport report) {}
}
