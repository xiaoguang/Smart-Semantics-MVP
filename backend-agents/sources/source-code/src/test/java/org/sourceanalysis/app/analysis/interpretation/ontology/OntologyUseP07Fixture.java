package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;

/** One finite BUSINESS_BINDING response mutation surface for P07 direct tests. */
final class OntologyUseP07Fixture {
  static final List<String> FAMILIES =
      List.of(
          "UI_CURRENT",
          "VALIDATION_NEW",
          "VALIDATION_EDIT",
          "POST_SAVE_AGGREGATE",
          "ANALYSIS_PROPOSAL");

  private static final JsonNodeFactory J = JsonNodeFactory.instance;

  private OntologyUseP07Fixture() {}

  static PreparedOntologyUseRequest prepared() {
    return OntologyUseP06Fixture.businessBindingPrepared();
  }

  static PreparedOntologyUseRequest prepared(String variant) {
    return OntologyUseP06Fixture.businessBindingPreparedWithTwoEntities(variant);
  }

  static ObjectNode positiveResponse(PreparedOntologyUseRequest prepared) {
    return positiveResponse(prepared, true);
  }

  static ObjectNode positiveResponse(
      PreparedOntologyUseRequest prepared, boolean alignToActualTransform) {
    ObjectNode root = OntologyUseP06Fixture.validResponse(prepared);
    String task = prepared.packet().task().taskRef();
    String variant = prepared.packet().input().path("task").path("kindVariant").asText();
    root.withArray("comparisons").removeAll();
    for (String family : FAMILIES) {
      ObjectNode familyResult = (ObjectNode) root.path("quantityFamilies").path(family);
      ArrayNode measures = familyResult.withArray("measures");
      ObjectNode baseline = (ObjectNode) measures.get(0);
      configureMeasure(baseline, task, family, "baseline", variant, 0);
      ObjectNode cumulative = baseline.deepCopy();
      configureMeasure(cumulative, task, family, "cumulativeHandled", variant, 1);
      measures.add(cumulative);
      ArrayNode comparisons = familyResult.withArray("comparisons");
      comparisons.removeAll();
      comparisons.add(comparison(task, family, variant));
      root.withArray("comparisons").add(comparisonRef(task, family));
    }
    actualize(root, prepared);
    if (alignToActualTransform) alignUiCurrentBindingsToActualTransform(root, prepared);
    return root;
  }

  static ObjectNode comparison(ObjectNode response, String family) {
    return (ObjectNode) response.path("quantityFamilies").path(family).path("comparisons").path(0);
  }

  static ObjectNode measure(ObjectNode response, String family, int index) {
    return (ObjectNode)
        response.path("quantityFamilies").path(family).path("measures").path(index);
  }

  static String comparisonPath(String family) {
    return "/quantityFamilies/" + family + "/comparisons/0";
  }

  static String measurePath(String family, int index) {
    return "/quantityFamilies/" + family + "/measures/" + index;
  }

  static ObjectNode resolvedRef(OntologyRecordRef reference) {
    ObjectNode result = J.objectNode().put("state", "RESOLVED");
    result.set("ref", reference.toJson());
    result.putNull("reason");
    return result;
  }

  static ObjectNode resolvedRef(JsonNode reference) {
    ObjectNode result = J.objectNode().put("state", "RESOLVED");
    result.set("ref", reference.deepCopy());
    result.putNull("reason");
    return result;
  }

  static ObjectNode notApplicableRef(String reason) {
    return J.objectNode().put("state", "NOT_APPLICABLE").putNull("ref").put("reason", reason);
  }

  static ObjectNode unresolvedRef(String reason) {
    return J.objectNode().put("state", "UNRESOLVED").putNull("ref").put("reason", reason);
  }

  static ObjectNode actualPriorRef(PreparedOntologyUseRequest prepared, String category) {
    for (JsonNode candidate : prepared.packet().input().path("validReferenceCatalog")) {
      if (category.equals(candidate.path("category").asText())) return (ObjectNode) candidate.deepCopy();
    }
    throw new AssertionError(
        "P07 requires an actual P06 report.snapshot reference of category " + category);
  }

  static OntologyRecordRef actualPriorRecord(
      PreparedOntologyUseRequest prepared, String category) {
    ObjectNode reference = actualPriorRef(prepared, category);
    return new OntologyRecordRef(
        reference.path("taskRef").asText(),
        reference.path("category").asText(),
        reference.path("path").asText());
  }

  static void setCompatibilityState(ObjectNode comparison, String state) {
    comparison.with("compatibility").put("state", state);
  }

  static void setAspect(ObjectNode comparison, String aspect, String state, String reason) {
    comparison.with("compatibility").with(aspect).put("state", state).put("reason", reason);
  }

  static void setDecision(
      ObjectNode comparison, String name, String state, ObjectNode formulaRef) {
    ObjectNode decision = comparison.with(name);
    decision.put("state", state);
    decision.set("existingFormulaRef", formulaRef);
    decision.put("reason", "P07 finite decision");
    decision.withArray("conditions").removeAll();
  }

  static ObjectNode formula(String operator, int operandCount, JsonNode binding) {
    ObjectNode result = J.objectNode().put("operator", operator);
    ArrayNode operands = result.putArray("operands");
    for (int index = 0; index < operandCount; index++) {
      if (index == 0) operands.add(J.objectNode().put("kind", "BINDING").set("binding", binding));
      else operands.add(J.objectNode().put("kind", "LITERAL").put("expression", "1"));
    }
    result.set("sourceExpression", knownValue(operator));
    result.put("explanation", "P07 finite ordered formula");
    return result;
  }

  static ObjectNode stateEffect(
      PreparedOntologyUseRequest prepared,
      String scope,
      ObjectNode algorithmRef,
      List<OntologyRecordRef> branchRefs) {
    ObjectNode result = assertion("ANALYSIS_PROPOSAL");
    String variant = prepared.packet().input().path("task").path("kindVariant").asText();
    result.put("ownerSlot", "SOURCE_SELECTION".equals(variant) ? "SOURCE" : "LEFT");
    result.set("field", binding());
    result.set("writeStage", knownValue("RETURN"));
    result.set("algorithmRef", algorithmRef);
    ArrayNode branches = result.putArray("branchRefs");
    branchRefs.forEach(reference -> branches.add(reference.toJson()));
    result.put("scope", scope);
    result.set("default", unknownValue("P07 finite state default"));
    result.putArray("outcomes");
    result.putArray("gaps");
    actualize(result, prepared);
    return result;
  }

  static void reverseMeasureBindings(ObjectNode response, String family) {
    ObjectNode first = measure(response, family, 0);
    ObjectNode second = measure(response, family, 1);
    JsonNode firstBinding = first.path("sourceBinding").path("value").deepCopy();
    JsonNode secondBinding = second.path("sourceBinding").path("value").deepCopy();
    alignMeasureBinding(first, secondBinding);
    alignMeasureBinding(second, firstBinding);
  }

  private static ObjectNode comparison(String task, String family, String variant) {
    ObjectNode result = J.objectNode();
    result.set(
        "baselineRole",
        resolvedRef(new OntologyRecordRef(task, "measures", measurePath(family, 0))));
    result.set(
        "cumulativeRole",
        resolvedRef(new OntologyRecordRef(task, "measures", measurePath(family, 1))));
    result.set("compatibility", compatibility());
    result.set("difference", decision("ANALYSIS_PROPOSAL"));
    result.set("ratio", decision("ANALYSIS_PROPOSAL"));
    result.putArray("evidence").add(evidence());
    result.putArray("gaps");
    return result;
  }

  private static ObjectNode comparisonRef(String task, String family) {
    return new OntologyRecordRef(task, "quantityComparisons", comparisonPath(family)).toJson();
  }

  private static void configureMeasure(
      ObjectNode measure, String task, String family, String role, String variant, int index) {
    measure.put("ownerSlot", "SOURCE_SELECTION".equals(variant) ? "SOURCE" : "LEFT");
    measure.set("family", knownValue(family));
    measure.set("role", knownValue(role));
    JsonNode binding = measure.path("sourceBinding").path("value");
    measure.set("expression", formula("IDENTITY", 1, binding));
    ObjectNode stage = (ObjectNode) measure.path("valueStages").path(0);
    stage.set("binding", binding.deepCopy());
    stage.set("executionContext", binding.path("context").deepCopy());
    stage.set("assignment", formula("IDENTITY", 1, binding));
    ObjectNode summary = (ObjectNode) measure.path("valueSummary");
    summary.withArray("stageRefs").removeAll();
    summary
        .withArray("stageRefs")
        .add(
            new OntologyRecordRef(
                    task,
                    "valueStages",
                    "/quantityFamilies/" + family + "/measures/" + index + "/valueStages/0")
                .toJson());
  }

  private static ObjectNode compatibility() {
    ObjectNode result = J.objectNode().put("state", "COMPATIBLE");
    for (String aspect :
        List.of("objectScope", "sourceIdentity", "filters", "grain", "timeScope", "unit", "quantityKind", "valueStage")) {
      result.set(aspect, aspect("SAME", "P07 finite same-kind comparison"));
    }
    result.putArray("conditions");
    result.putArray("evidence").add(evidence());
    result.putArray("gaps");
    return result;
  }

  private static ObjectNode aspect(String state, String reason) {
    ObjectNode result = J.objectNode().put("state", state).put("reason", reason);
    result.putArray("evidence");
    return result;
  }

  private static ObjectNode decision(String state) {
    ObjectNode result = J.objectNode().put("state", state).put("reason", "P07 finite decision");
    result.set("existingFormulaRef", notApplicableRef("P07 proposal has no existing formula"));
    result.putArray("conditions");
    result.set("boundaries", boundaries());
    result.putArray("evidence").add(evidence());
    result.putArray("gaps");
    return result;
  }

  private static ObjectNode boundaries() {
    ObjectNode result = J.objectNode();
    result.set("zeroDenominator", boundary("UNKNOWN", "P07 zero denominator remains unknown"));
    result.set("nullValue", boundary("ANALYSIS_PROPOSAL", "retain null without coercion"));
    result.set("negativeDifference", boundary("UNKNOWN", "P07 negative difference remains unknown"));
    result.set("excessOverBaseline", boundary("ANALYSIS_PROPOSAL", "retain excess without clamp"));
    result.set("rounding", boundary("UNKNOWN", "P07 rounding remains unknown"));
    result.set("incomparableUnits", boundary("UNKNOWN", "P07 unit incompatibility remains unknown"));
    return result;
  }

  private static ObjectNode boundary(String state, String text) {
    ObjectNode result = J.objectNode().put("state", state);
    if ("ANALYSIS_PROPOSAL".equals(state)) {
      result.put("handling", text).putNull("reason");
    } else {
      result.putNull("handling").put("reason", text);
    }
    result.putArray("evidence");
    return result;
  }

  private static ObjectNode assertion(String nature) {
    ObjectNode result = J.objectNode().put("nature", nature);
    result.putArray("conditions").add(condition());
    result.putArray("evidence").add(evidence());
    result.putArray("limitations").add("P07 finite fixture only");
    return result;
  }

  static ObjectNode condition() {
    ObjectNode result =
        J.objectNode()
            .put("expression", "P07 finite condition")
            .put("meaning", "P07 finite condition");
    result.putArray("evidence").add(evidence());
    return result;
  }

  private static ObjectNode evidence() {
    return J.objectNode()
        .put("sourceRef", "unit-1")
        .put("quote", "neutral frozen body")
        .put("contextBefore", "")
        .put("contextAfter", "");
  }

  private static ObjectNode binding() {
    ObjectNode result = J.objectNode().put("kind", "LITERAL").put("expression", "0");
    result.set(
        "context",
        J.objectNode().put("sourceRef", "unit-1").put("scopeExpression", "P07 scope"));
    return result;
  }

  private static ObjectNode knownValue(String value) {
    return J.objectNode().put("state", "KNOWN").put("value", value).putNull("reason");
  }

  private static ObjectNode knownValue(JsonNode value) {
    ObjectNode result = J.objectNode().put("state", "KNOWN");
    result.set("value", value.deepCopy());
    result.putNull("reason");
    return result;
  }

  private static ObjectNode unknownValue(String reason) {
    return J.objectNode().put("state", "UNKNOWN").putNull("value").put("reason", reason);
  }

  static void actualize(ObjectNode value, PreparedOntologyUseRequest prepared) {
    replaceExact(value, "unit-1", OntologyUseP06Fixture.firstSourceRef(prepared));
    replaceExact(value, "neutral frozen body", OntologyUseP06Fixture.firstSourceBody(prepared));
  }

  private static void alignUiCurrentBindingsToActualTransform(
      ObjectNode response, PreparedOntologyUseRequest prepared) {
    ObjectNode transformRef = actualPriorRef(prepared, "transforms");
    JsonNode transform = null;
    for (JsonNode snapshot : prepared.packet().input().path("taskPrerequisites")) {
      if (transformRef.path("taskRef").asText().equals(snapshot.path("taskRef").asText())) {
        transform = snapshot.path("response").at(transformRef.path("path").asText());
        break;
      }
    }
    JsonNode operands = transform == null ? null : transform.path("expression").path("operands");
    if (operands == null || !operands.isArray() || operands.size() != 2) {
      throw new AssertionError("P07 actual C transform does not have two operands");
    }
    JsonNode first = operands.path(0).path("binding");
    JsonNode second = operands.path(1).path("binding");
    if (!first.isObject() || !second.isObject()) {
      throw new AssertionError("P07 actual C transform operands are not actual bindings");
    }
    alignMeasureBinding(measure(response, "UI_CURRENT", 0), first);
    alignMeasureBinding(measure(response, "UI_CURRENT", 1), second);
  }

  private static void alignMeasureBinding(ObjectNode measure, JsonNode binding) {
    ObjectNode value = binding.deepCopy();
    measure.set("sourceBinding", knownValue(value));
    measure.set("expression", formula("IDENTITY", 1, value));
    ObjectNode stage = (ObjectNode) measure.path("valueStages").path(0);
    stage.set("binding", value.deepCopy());
    stage.set("executionContext", value.path("context").deepCopy());
    stage.set("assignment", formula("IDENTITY", 1, value));
  }

  private static void replaceExact(JsonNode node, String from, String to) {
    if (node instanceof ObjectNode object) {
      object.fields()
          .forEachRemaining(
              entry -> {
                JsonNode value = entry.getValue();
                if (value.isTextual() && from.equals(value.asText())) object.put(entry.getKey(), to);
                else replaceExact(value, from, to);
              });
    } else if (node instanceof ArrayNode array) {
      for (int index = 0; index < array.size(); index++) {
        JsonNode value = array.get(index);
        if (value.isTextual() && from.equals(value.asText())) array.set(index, J.textNode(to));
        else replaceExact(value, from, to);
      }
    }
  }
}
