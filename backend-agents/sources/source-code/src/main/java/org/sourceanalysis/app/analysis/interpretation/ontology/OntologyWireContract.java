package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Program-owned wire model for ontology responses.
 *
 * <p>The methods in this class deliberately construct JSON Schema rather than accepting arbitrary
 * schema fragments. This keeps the request schema, parser and persisted representation on one
 * closed field model.
 */
public final class OntologyWireContract {
  public static final String SCHEMA_ID = "ontology-response-v1";
  public static final List<String> ONTOLOGY_CATEGORIES =
      List.of(
          "objectTypes",
          "identityCandidates",
          "properties",
          "relations",
          "actions",
          "rules",
          "processes",
          "dimensions",
          "measures",
          "metrics");
  public static final List<String> ROOT_ARRAYS =
      List.of(
          "evidenceSelections",
          "facts",
          "conditions",
          "sourceBindings",
          "valueStages",
          "businessCandidates",
          "typeAssessments",
          "quantityComparisons",
          "locationReviews",
          "valueSummaries",
          "correspondences",
          "amendments",
          "unknowns",
          "conflicts");

  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

  private OntologyWireContract() {}

  static ObjectNode schemaFor(
      String taskRef,
      Set<String> materialRefs,
      Set<String> useRefs,
      Set<String> locationRefs,
      Set<String> declarationRefs,
      FirstRoundInputs firstRoundInputs) {
    requireText(taskRef, "taskRef");
    Objects.requireNonNull(materialRefs, "materialRefs");
    Objects.requireNonNull(useRefs, "useRefs");
    Objects.requireNonNull(locationRefs, "locationRefs");
    Objects.requireNonNull(declarationRefs, "declarationRefs");
    Objects.requireNonNull(firstRoundInputs, "firstRoundInputs");

    ObjectNode schema = closed(fields());
    schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
    schema.put("$id", "urn:sourceanalysis:" + SCHEMA_ID);
    schema.put("title", SCHEMA_ID);

    ObjectNode defs = schema.putObject("$defs");
    installDefinitions(defs, taskRef, useRefs, locationRefs, firstRoundInputs);

    ObjectNode properties = (ObjectNode) schema.get("properties");
    properties.set("taskRef", constText(taskRef));
    properties.set(
        "evidenceSelections",
        catalogBoundArray(
            evidenceSelection(materialRefs, useRefs, locationRefs), materialRefs, useRefs));
    properties.set("facts", array(ref("fact")));
    properties.set("conditions", array(ref("condition")));
    properties.set(
        "sourceBindings",
        catalogBoundArray(
            sourceBinding(materialRefs, useRefs, declarationRefs), materialRefs, useRefs));
    properties.set("valueStages", array(valueStage(useRefs, locationRefs)));
    properties.set("businessCandidates", array(ref("businessCandidate")));
    properties.set("typeAssessments", array(ref("typeAssessment")));
    properties.set("quantityComparisons", array(ref("quantityComparison")));
    properties.set("locationReviews", array(locationReview(locationRefs)));
    properties.set("valueSummaries", array(ref("valueSummary")));
    properties.set(
        "correspondences",
        firstRoundInputs.isPair()
            ? array(correspondence(firstRoundInputs))
            : array(correspondence(firstRoundInputs), 0));
    properties.set(
        "amendments",
        firstRoundInputs.isPair() ? array(ref("amendment")) : array(ref("amendment"), 0));
    properties.set("unknowns", array(ref("unknown")));
    properties.set("conflicts", array(ref("conflict")));
    properties.set("ontology", ontology(useRefs));
    properties.set("scopeAssessment", scopeAssessment());

    ArrayNode required = (ArrayNode) schema.get("required");
    required.removeAll();
    required.add("taskRef");
    ROOT_ARRAYS.forEach(required::add);
    required.add("ontology");
    required.add("scopeAssessment");
    internProvidedCatalogs(schema, materialRefs, useRefs, locationRefs, declarationRefs);
    return schema;
  }

  /**
   * The four projection catalogs recur throughout the contract. Interning them after constructing
   * the closed schema keeps all existing fields and constraints intact while emitting each exact
   * allowlist once. Empty catalogs keep the original closed-field/maxItems constraints.
   */
  private static void internProvidedCatalogs(ObjectNode schema, Set<String>... suppliedCatalogs) {
    ObjectNode defs = (ObjectNode) schema.get("$defs");
    Map<List<String>, String> definitionNames = new LinkedHashMap<>();
    Set<ObjectNode> protectedDefinitions = Collections.newSetFromMap(new IdentityHashMap<>());
    for (Set<String> supplied : suppliedCatalogs) {
      List<String> key = catalogKey(supplied);
      if (key.isEmpty() || definitionNames.containsKey(key)) continue;
      String name = "providedReferenceCatalog" + (definitionNames.size() + 1);
      definitionNames.put(key, name);
      ObjectNode definition = defs.putObject(name);
      ArrayNode allowed = definition.putArray("enum");
      key.forEach(allowed::add);
      protectedDefinitions.add(definition);
    }
    replaceProvidedCatalogs(schema, definitionNames, protectedDefinitions);
  }

  private static List<String> catalogKey(Set<String> values) {
    List<String> result = new ArrayList<>();
    for (String value : values) {
      if (value != null) {
        requireText(value, "reference value");
        result.add(value);
      }
    }
    result.sort(Comparator.naturalOrder());
    return List.copyOf(result);
  }

  private static void replaceProvidedCatalogs(
      JsonNode node,
      Map<List<String>, String> definitionNames,
      Set<ObjectNode> protectedDefinitions) {
    if (node instanceof ObjectNode object) {
      if (protectedDefinitions.contains(object)) return;
      List<String> names = new ArrayList<>();
      object.fieldNames().forEachRemaining(names::add);
      for (String name : names) {
        JsonNode child = object.get(name);
        if (child instanceof ObjectNode definitionNode
            && protectedDefinitions.contains(definitionNode)) continue;
        String definition = catalogDefinition(child, definitionNames);
        if (definition != null) object.set(name, providedCatalogReference(child, definition));
        else replaceProvidedCatalogs(child, definitionNames, protectedDefinitions);
      }
    } else if (node instanceof ArrayNode array) {
      for (int index = 0; index < array.size(); index++) {
        JsonNode child = array.get(index);
        if (child instanceof ObjectNode definitionNode
            && protectedDefinitions.contains(definitionNode)) continue;
        String definition = catalogDefinition(child, definitionNames);
        if (definition != null) array.set(index, providedCatalogReference(child, definition));
        else replaceProvidedCatalogs(child, definitionNames, protectedDefinitions);
      }
    }
  }

  private static String catalogDefinition(
      JsonNode node, Map<List<String>, String> definitionNames) {
    if (!node.isObject()) return null;
    if (node.size() == 1 && node.path("enum").isArray()) {
      List<String> values = new ArrayList<>();
      for (JsonNode value : node.path("enum")) {
        if (value.isNull()) continue;
        if (!value.isTextual()) return null;
        values.add(value.textValue());
      }
      values.sort(Comparator.naturalOrder());
      return definitionNames.get(List.copyOf(values));
    }
    if (node.size() == 1 && node.path("not").isObject() && node.path("not").isEmpty()) {
      return definitionNames.get(List.of());
    }
    return null;
  }

  private static JsonNode providedCatalogReference(JsonNode original, String definition) {
    for (JsonNode value : original.path("enum")) {
      if (value.isNull()) return nullable(ref(definition));
    }
    return ref(definition);
  }

  private static void installDefinitions(
      ObjectNode defs,
      String taskRef,
      Set<String> useRefs,
      Set<String> locationRefs,
      FirstRoundInputs firstRoundInputs) {
    defs.set("id", id());
    defs.set("idList", array(ref("id")));
    defs.set("stringList", array(text()));
    defs.set("nullableId", nullable(ref("id")));
    defs.set("nullableString", nullable(text()));
    defs.set("boolean", bool());

    defs.set(
        "operand",
        oneOf(
            closed(fields("kind", enumStrings("CONSTANT"), "value", text())),
            closed(fields("kind", enumStrings("BINDING"), "bindingRef", ref("id"))),
            closed(fields("kind", enumStrings("MEASURE"), "measureRef", ref("id"))),
            closed(fields("kind", enumStrings("EXPRESSION"), "expression", ref("expression")))));
    defs.set(
        "expression",
        closed(
            fields(
                "operator",
                enumStrings(
                    "ADD",
                    "SUBTRACT",
                    "MULTIPLY",
                    "DIVIDE",
                    "ABS",
                    "SUM",
                    "ROUND",
                    "CONVERT",
                    "COALESCE",
                    "NEGATE",
                    "MIN",
                    "MAX",
                    "EQ",
                    "NE",
                    "GT",
                    "GTE",
                    "LT",
                    "LTE",
                    "AND",
                    "OR",
                    "NOT",
                    "REJECT",
                    "THROW",
                    "UNKNOWN_OPERATOR"),
                "operands",
                array(ref("operand")),
                "resultBindingRef",
                nullable(ref("id")),
                "conditionRefs",
                ref("idList"),
                "sourceExpression",
                nullable(text()),
                "gap",
                nullable(text()))));

    defs.set("taskScopedRef", taskScopedRef(taskRef, firstRoundInputs, true));
    defs.set("priorTaskScopedRef", taskScopedRef(taskRef, firstRoundInputs, false));
    defs.set("currentTaskScopedRef", currentTaskScopedRef(taskRef));
    defs.set(
        "fact",
        closed(
            fields(
                "factRef", ref("id"),
                "evidenceSelectionRef", ref("id"),
                "observation", text(),
                "limitations", ref("stringList"))));
    defs.set(
        "condition",
        closed(
            fields(
                "localId",
                ref("id"),
                "expression",
                ref("expression"),
                "combinator",
                enumStrings("ALL", "ANY", "NOT", "LEAF", "UNKNOWN"),
                "childConditionRefs",
                ref("idList"),
                "factRefs",
                ref("idList"),
                "useRefs",
                inputList(useRefs, false))));
    defs.set(
        "businessCandidate",
        closed(
            fields(
                "candidateRef",
                ref("id"),
                "observedName",
                text(),
                "observationRole",
                enumStrings("CURRENT", "SOURCE", "OTHER", "UNKNOWN"),
                "locationRefs",
                ref("idList"),
                "useRefs",
                inputList(useRefs, false),
                "typeConditions",
                ref("idList"),
                "availableIdentity",
                ref("stringList"),
                "behavior",
                ref("stringList"),
                "factRefs",
                ref("idList"),
                "limitations",
                ref("stringList"))));
    defs.set(
        "typeAssessment",
        closed(
            fields(
                "candidateRef",
                ref("id"),
                "reviewedBusinessName",
                text(),
                "candidateDisposition",
                enumStrings("RETAINED", "CORRECTED", "MERGED", "EXCLUDED", "UNKNOWN"),
                "modelingDecision",
                enumStrings(
                    "ENTITY",
                    "SUBTYPE",
                    "ROLE",
                    "ATTRIBUTE",
                    "SAME_AS_EXISTING",
                    "NOT_ENTITY",
                    "UNKNOWN"),
                "definitionRef",
                nullable(ref("taskScopedRef")),
                "mergeIntoCandidateRef",
                nullable(ref("id")),
                "conditionRefs",
                ref("idList"),
                "behaviorDifferences",
                ref("stringList"),
                "reason",
                text(),
                "factRefs",
                ref("idList"))));
    defs.set(
        "quantityDecision",
        closed(
            fields(
                "decision",
                enumStrings(
                    "EXISTING_IMPLEMENTATION",
                    "ANALYSIS_PROPOSAL",
                    "NOT_APPLICABLE",
                    "INSUFFICIENT_EVIDENCE"),
                "metricRef",
                nullable(ref("id")),
                "reason",
                text(),
                "boundaries",
                ref("stringList"))));
    defs.set(
        "quantityComparison",
        closed(
            fields(
                "localId",
                ref("id"),
                "leftQuantityRef",
                ref("id"),
                "rightQuantityRef",
                ref("id"),
                "conditionRefs",
                ref("idList"),
                "difference",
                ref("quantityDecision"),
                "ratio",
                ref("quantityDecision"),
                "factRefs",
                ref("idList"),
                "limitations",
                ref("stringList"))));
    defs.set(
        "orderingClaim",
        closed(
            fields(
                "fromLocationRef",
                ref("id"),
                "toLocationRef",
                ref("id"),
                "relation",
                enumStrings(
                    "SEQUENCE_WITHIN_GUARD",
                    "BRANCH_ALTERNATIVE",
                    "ASYNC_SCHEDULES",
                    "LOOP_CARRIED",
                    "UNKNOWN"),
                "guard",
                nullable(ref("id")),
                "executionContext",
                text(),
                "basisRefs",
                ref("idList"),
                "iterationBoundary",
                nullable(text()))));
    defs.set(
        "valueSummary",
        closed(
            fields(
                "quantityRef",
                ref("id"),
                "sourceFactRefs",
                ref("idList"),
                "stageRefs",
                ref("idList"),
                "staticStatus",
                enumStrings("COMPLETE_WITHIN_PROVIDED_SCOPE", "PARTIAL"),
                "staticGaps",
                ref("stringList"),
                "runtimeUnknowns",
                ref("stringList"),
                "summary",
                text())));
    defs.set(
        "dependentRefAction",
        closed(
            fields(
                "dependentRef",
                ref("taskScopedRef"),
                "action",
                enumStrings("REDIRECT", "QUARANTINE"))));
    defs.set(
        "amendment",
        closed(
            fields(
                "targetTaskScopedRef",
                ref("priorTaskScopedRef"),
                "operation",
                enumStrings("REPLACE", "ADD_EVIDENCE", "RESTRICT_SCOPE", "RETRACT"),
                "replacementRecordRef",
                nullable(ref("currentTaskScopedRef")),
                "reason",
                text(),
                "factRefs",
                ref("idList"),
                "dependentRefActions",
                array(ref("dependentRefAction")))));
    defs.set(
        "unknown",
        closed(
            fields(
                "localId",
                ref("id"),
                "subjectRef",
                nullable(ref("taskScopedRef")),
                "question",
                text(),
                "reason",
                text(),
                "factRefs",
                ref("idList"),
                "limitations",
                ref("stringList"))));
    defs.set(
        "conflict",
        closed(
            fields(
                "localId",
                ref("id"),
                "subjectRefs",
                array(ref("taskScopedRef")),
                "description",
                text(),
                "factRefs",
                ref("idList"),
                "resolutionStatus",
                enumStrings("OPEN", "QUARANTINED", "RESOLVED"),
                "limitations",
                ref("stringList"))));

    defs.set("objectType", objectType(useRefs));
    defs.set("identityCandidate", identityCandidate(useRefs));
    defs.set("property", property(useRefs));
    defs.set("relation", relation(useRefs));
    defs.set("action", action(useRefs));
    defs.set("rule", rule(useRefs));
    defs.set("process", process(useRefs));
    defs.set("dimension", dimension(useRefs));
    defs.set("measure", measure(useRefs, locationRefs));
    defs.set("metric", metric(useRefs));
  }

  private static ObjectNode evidenceSelection(
      Set<String> materialRefs, Set<String> useRefs, Set<String> locationRefs) {
    return closed(
        fields(
            "selectionRef",
            ref("id"),
            "materialRef",
            inputRef(materialRefs, false),
            "useRef",
            inputRef(useRefs, false),
            "locationRef",
            inputRef(locationRefs, true),
            "quote",
            text(),
            "context",
            text()));
  }

  private static ObjectNode sourceBinding(
      Set<String> materialRefs, Set<String> useRefs, Set<String> declarationRefs) {
    return closed(
        fields(
            "localId",
            ref("id"),
            "materialRef",
            inputRef(materialRefs, false),
            "useRef",
            inputRef(useRefs, false),
            "expression",
            text(),
            "declarationRef",
            nullable(inputRef(declarationRefs, false)),
            "scope",
            enumStrings("LOCAL", "FORM", "OBJECT", "PERSISTED", "QUERY", "UNKNOWN"),
            "bindingKind",
            enumStrings(
                "LOCAL",
                "FORM_FIELD",
                "OBJECT_FIELD",
                "PERSISTED_FIELD",
                "QUERY_RESULT",
                "UNKNOWN"),
            "factRefs",
            ref("idList")));
  }

  private static ObjectNode valueStage(Set<String> useRefs, Set<String> locationRefs) {
    return closed(
        fields(
            "localId",
            ref("id"),
            "bindingRef",
            ref("id"),
            "useRef",
            inputRef(useRefs, false),
            "executionContext",
            text(),
            "applicableConditionRefs",
            ref("idList"),
            "effectLocationRefs",
            inputList(locationRefs, false),
            "observationKind",
            enumStrings(
                "DECLARATION",
                "ASSIGNMENT",
                "READ",
                "WRITE",
                "RETURN",
                "DISPLAY",
                "PERSIST",
                "UNKNOWN"),
            "factRefs",
            ref("idList")));
  }

  private static ObjectNode locationReview(Set<String> locationRefs) {
    return closed(
        fields(
            "locationRef",
            inputRef(locationRefs, false),
            "decision",
            enumStrings("RELEVANT", "CONTEXT", "NOT_RELEVANT", "UNKNOWN"),
            "effectKinds",
            array(
                enumStrings(
                    "DECLARE",
                    "ASSIGN",
                    "ACCUMULATE",
                    "OVERWRITE",
                    "READ",
                    "WRITE",
                    "COMPARE",
                    "RETURN",
                    "DISPLAY",
                    "PERSIST",
                    "UNKNOWN")),
            "readBindings",
            ref("idList"),
            "writeBindings",
            ref("idList"),
            "quantityRefs",
            ref("idList"),
            "conditionRefs",
            ref("idList"),
            "executionContext",
            text(),
            "orderingClaims",
            array(ref("orderingClaim")),
            "explanation",
            text()));
  }

  private static ObjectNode correspondence(FirstRoundInputs firstRoundInputs) {
    Set<String> left =
        firstRoundInputs.isPair()
            ? priorLocalIds(firstRoundInputs.leftResponse(), "objectTypes")
            : Set.of();
    Set<String> right =
        firstRoundInputs.isPair()
            ? priorLocalIds(firstRoundInputs.rightResponse(), "objectTypes")
            : Set.of();
    return closed(
        fields(
            "localId",
            ref("id"),
            "leftTaskRef",
            firstRoundInputs.isPair()
                ? constText(firstRoundInputs.leftResponse().path("taskRef").asText())
                : text(),
            "rightTaskRef",
            firstRoundInputs.isPair()
                ? constText(firstRoundInputs.rightResponse().path("taskRef").asText())
                : text(),
            "leftObjectRef",
            nullable(inputRef(left, false)),
            "rightObjectRef",
            nullable(inputRef(right, false)),
            "priorEntityRefs",
            closed(
                fields(
                    "left", inputList(left, false),
                    "right", inputList(right, false))),
            "decision",
            enumStrings("SAME_BUSINESS_TYPE", "DIFFERENT_BUSINESS_TYPE", "UNKNOWN"),
            "conditionRefs",
            ref("idList"),
            "reason",
            text(),
            "factRefs",
            ref("idList"),
            "limitations",
            ref("stringList")));
  }

  private static ObjectNode ontology(Set<String> useRefs) {
    return closed(
        fields(
            "objectTypes", array(ref("objectType")),
            "identityCandidates", array(ref("identityCandidate")),
            "properties", array(ref("property")),
            "relations", array(ref("relation")),
            "actions", array(ref("action")),
            "rules", array(ref("rule")),
            "processes", array(ref("process")),
            "dimensions", array(ref("dimension")),
            "measures", array(ref("measure")),
            "metrics", array(ref("metric"))));
  }

  private static ObjectNode scopeAssessment() {
    return closed(
        fields(
            "summary",
            text(),
            "conclusion",
            enumStrings(
                "BUSINESS_LINK_SUPPORTED",
                "NO_BUSINESS_LINK_SUPPORTED",
                "PARTIAL_SUPPORTED",
                "INSUFFICIENT_EVIDENCE",
                "UNKNOWN"),
            "limitations",
            ref("stringList")));
  }

  private static ObjectNode objectType(Set<String> useRefs) {
    return definition(
        useRefs,
        "businessThing",
        text(),
        "responsibility",
        text(),
        "instanceHandling",
        text(),
        "modelingKind",
        enumStrings("ENTITY", "SUBTYPE", "ROLE"),
        "baseObjectRef",
        nullable(ref("id")),
        "typeDiscriminators",
        array(closed(fields("expression", ref("expression"), "factRefs", ref("idList")))),
        "candidateRefs",
        ref("idList"));
  }

  private static ObjectNode identityCandidate(Set<String> useRefs) {
    return definition(
        useRefs,
        "objectRef",
        ref("id"),
        "fields",
        array(closed(fields("expression", text(), "role", text()))),
        "role",
        text(),
        "uniqueScope",
        text(),
        "uniquenessStatus",
        enumStrings("UNIQUE", "NOT_UNIQUE", "UNKNOWN"),
        "generation",
        text(),
        "usages",
        ref("stringList"));
  }

  private static ObjectNode property(Set<String> useRefs) {
    return definition(
        useRefs,
        "ownerObjectRef",
        ref("id"),
        "fieldExpression",
        text(),
        "dataType",
        text(),
        "propertyRole",
        text(),
        "valueDomain",
        ref("stringList"),
        "defaultValue",
        nullable(text()),
        "readConditionRefs",
        ref("idList"),
        "writeConditionRefs",
        ref("idList"));
  }

  private static ObjectNode relation(Set<String> useRefs) {
    return definition(
        useRefs,
        "sourceObjectRef",
        ref("id"),
        "targetObjectRef",
        ref("id"),
        "sourceCandidateRef",
        nullable(ref("id")),
        "targetCandidateRef",
        nullable(ref("id")),
        "direction",
        text(),
        "carrier",
        text(),
        "mechanism",
        text(),
        "optional",
        bool(),
        "cardinality",
        closed(fields("minimum", text(), "maximum", text(), "basisRefs", ref("idList"))));
  }

  private static ObjectNode action(Set<String> useRefs) {
    return definition(
        useRefs,
        "participantObjectRefs",
        ref("idList"),
        "triggers",
        ref("stringList"),
        "inputRefs",
        described(ref("idList"), "sourceBindings localIds for concrete operation inputs."),
        "preconditionRefs",
        ref("idList"),
        "operation",
        text(),
        "outputRefs",
        described(ref("idList"), "sourceBindings localIds for concrete operation outputs."),
        "changes",
        ref("stringList"),
        "rejection",
        text(),
        "sideEffects",
        ref("stringList"),
        "path",
        text(),
        "ruleRefs",
        ref("idList"));
  }

  private static ObjectNode rule(Set<String> useRefs) {
    return definition(
        useRefs,
        "actionRefs",
        ref("idList"),
        "objectRefs",
        ref("idList"),
        "predicate",
        ref("expression"),
        "onSatisfied",
        text(),
        "onRejected",
        text(),
        "exceptionHandling",
        text(),
        "defaultHandling",
        text(),
        "ordering",
        text(),
        "configurationRefs",
        described(ref("idList"), "sourceBindings localIds for configuration values."),
        "loopConditionRefs",
        described(ref("idList"), "conditions localIds for loop conditions."));
  }

  private static ObjectNode process(Set<String> useRefs) {
    return definition(
        useRefs,
        "scenario",
        text(),
        "stages",
        array(
            closed(
                fields(
                    "localId", ref("id"),
                    "name", text(),
                    "useRefs", inputList(useRefs, false),
                    "actionRefs", ref("idList"),
                    "conditionRefs", ref("idList"),
                    "factRefs", ref("idList")))),
        "entryConditionRefs",
        ref("idList"),
        "exitConditionRefs",
        ref("idList"),
        "actionRefs",
        ref("idList"),
        "handoffs",
        ref("stringList"),
        "transitions",
        array(
            closed(
                fields(
                    "fromStageRef",
                    nullable(ref("id")),
                    "toStageRef",
                    nullable(ref("id")),
                    "conditionRefs",
                    ref("idList"),
                    "transitionKind",
                    enumStrings("SEQUENCE", "BRANCH", "LOOP", "ASYNC", "UNKNOWN")))),
        "result",
        text(),
        "gaps",
        ref("stringList"));
  }

  private static ObjectNode dimension(Set<String> useRefs) {
    return definition(
        useRefs,
        "observedObjectRef",
        ref("id"),
        "propertyRefs",
        ref("idList"),
        "relationRefs",
        ref("idList"),
        "values",
        ref("stringList"),
        "hierarchies",
        ref("stringList"),
        "usage",
        ref("stringList"),
        "granularity",
        text(),
        "scope",
        text());
  }

  private static ObjectNode measure(Set<String> useRefs, Set<String> locationRefs) {
    return definition(
        useRefs,
        "objectRefs",
        ref("idList"),
        "role",
        text(),
        "sourceBindingRefs",
        ref("idList"),
        "expression",
        ref("expression"),
        "selfBindingRefs",
        ref("idList"),
        "directInputBindings",
        ref("idList"),
        "stageRefs",
        ref("idList"),
        "granularity",
        text(),
        "aggregation",
        text(),
        "filterConditionRefs",
        ref("idList"),
        "joinRelationRefs",
        ref("idList"),
        "deduplication",
        text(),
        "timeContext",
        text(),
        "unit",
        text(),
        "conversion",
        text(),
        "nullHandling",
        text(),
        "defaultHandling",
        text(),
        "rounding",
        text(),
        "postProcessing",
        text(),
        "observationExitRefs",
        described(
            inputList(locationRefs, false),
            "Program-supplied packet locationRefs for immutable observation exits."));
  }

  private static ObjectNode metric(Set<String> useRefs) {
    return definition(
        useRefs,
        "businessQuestion",
        text(),
        "metricNature",
        enumStrings("EXISTING_IMPLEMENTATION", "ANALYSIS_PROPOSAL"),
        "expression",
        ref("expression"),
        "operandRefs",
        ref("idList"),
        "measureRefs",
        ref("idList"),
        "dimensionRefs",
        ref("idList"),
        "granularity",
        text(),
        "scope",
        text(),
        "unit",
        text(),
        "filterConditionRefs",
        described(ref("idList"), "conditions localIds that filter the metric."),
        "timeContext",
        text(),
        "boundaries",
        ref("stringList"),
        "comparisonRefs",
        described(ref("idList"), "quantityComparisons localIds represented by this metric."));
  }

  private static ObjectNode definition(Set<String> useRefs, Object... extra) {
    LinkedHashMap<String, JsonNode> values =
        fields(
            "localId",
            ref("id"),
            "name",
            text(),
            "meaning",
            text(),
            "nature",
            enumStrings("SOURCE_IMPLEMENTATION", "BUSINESS_INTERPRETATION", "ANALYSIS_PROPOSAL"),
            "useRefs",
            inputList(useRefs, false),
            "conditionRefs",
            ref("idList"),
            "factRefs",
            ref("idList"),
            "limitations",
            ref("stringList"));
    values.putAll(fields(extra));
    return closed(values);
  }

  private static ObjectNode closed(Map<String, JsonNode> values) {
    ObjectNode schema = JSON.objectNode();
    schema.put("type", "object");
    ObjectNode properties = schema.putObject("properties");
    ArrayNode required = schema.putArray("required");
    values.forEach(
        (name, value) -> {
          properties.set(name, value.deepCopy());
          required.add(name);
        });
    schema.put("additionalProperties", false);
    return schema;
  }

  private static LinkedHashMap<String, JsonNode> fields(Object... pairs) {
    if ((pairs.length & 1) != 0) {
      throw new IllegalArgumentException("field names and schemas must be paired");
    }
    LinkedHashMap<String, JsonNode> values = new LinkedHashMap<>();
    for (int index = 0; index < pairs.length; index += 2) {
      String name = (String) pairs[index];
      JsonNode value = (JsonNode) pairs[index + 1];
      if (values.put(name, value) != null) {
        throw new IllegalArgumentException("duplicate schema field: " + name);
      }
    }
    return values;
  }

  private static ObjectNode described(ObjectNode schema, String description) {
    ObjectNode result = schema.deepCopy();
    result.put("description", description);
    return result;
  }

  private static ObjectNode ref(String name) {
    ObjectNode value = JSON.objectNode();
    value.put("$ref", "#/$defs/" + name);
    return value;
  }

  private static ObjectNode text() {
    ObjectNode schema = JSON.objectNode();
    schema.put("type", "string");
    schema.put("minLength", 1);
    return schema;
  }

  private static ObjectNode bool() {
    ObjectNode schema = JSON.objectNode();
    schema.put("type", "boolean");
    return schema;
  }

  private static ObjectNode id() {
    ObjectNode schema = text();
    schema.put("maxLength", 128);
    schema.put("pattern", "^[A-Za-z][A-Za-z0-9._-]*$");
    return schema;
  }

  private static ObjectNode constText(String value) {
    ObjectNode schema = JSON.objectNode();
    schema.put("const", value);
    return schema;
  }

  private static ObjectNode enumStrings(String... values) {
    ObjectNode schema = JSON.objectNode();
    ArrayNode allowed = schema.putArray("enum");
    for (String value : values) {
      allowed.add(value);
    }
    return schema;
  }

  private static ObjectNode array(JsonNode items) {
    return array(items, -1);
  }

  private static ObjectNode array(JsonNode items, int maxItems) {
    ObjectNode schema = JSON.objectNode();
    schema.put("type", "array");
    schema.set("items", items.deepCopy());
    if (maxItems >= 0) {
      schema.put("maxItems", maxItems);
    }
    return schema;
  }

  private static ObjectNode nullable(JsonNode member) {
    if (member.path("type").asText().equals("null")) {
      return enumNull();
    }
    ObjectNode schema = JSON.objectNode();
    ArrayNode alternatives = schema.putArray("anyOf");
    alternatives.add(member.deepCopy());
    ObjectNode nil = alternatives.addObject();
    nil.put("type", "null");
    return schema;
  }

  private static ObjectNode oneOf(JsonNode... members) {
    ObjectNode schema = JSON.objectNode();
    ArrayNode alternatives = schema.putArray("oneOf");
    for (JsonNode member : members) {
      alternatives.add(member.deepCopy());
    }
    return schema;
  }

  private static ObjectNode inputList(Set<String> values, boolean nullable) {
    if (!hasText(values)) {
      return array(text(), 0);
    }
    return array(inputRef(values, nullable));
  }

  /** An empty supplied catalog means no string is accepted; it never means unrestricted text. */
  private static JsonNode inputRef(Set<String> values, boolean nullable) {
    List<String> ordered = new ArrayList<>();
    boolean hasNull = nullable;
    for (String value : values) {
      if (value == null) {
        hasNull = true;
      } else {
        requireText(value, "reference value");
        ordered.add(value);
      }
    }
    ordered.sort(Comparator.naturalOrder());
    if (ordered.isEmpty() && !hasNull) {
      ObjectNode empty = JSON.objectNode();
      empty.put("type", "null");
      return empty;
    }
    ObjectNode schema = JSON.objectNode();
    ArrayNode allowed = schema.putArray("enum");
    for (String value : ordered) {
      allowed.add(value);
    }
    if (hasNull) {
      allowed.addNull();
    }
    return schema;
  }

  private static ObjectNode enumNull() {
    ObjectNode schema = JSON.objectNode();
    schema.putArray("enum").addNull();
    return schema;
  }

  private static ObjectNode catalogBoundArray(ObjectNode item, Set<String>... requiredCatalogs) {
    for (Set<String> catalog : requiredCatalogs) {
      if (!hasText(catalog)) return array(item, 0);
    }
    return array(item);
  }

  private static boolean hasText(Set<String> values) {
    for (String value : values) if (value != null && !value.isBlank()) return true;
    return false;
  }

  private static JsonNode taskScopedRef(
      String currentTaskRef, FirstRoundInputs firstRoundInputs, boolean includeCurrent) {
    List<JsonNode> alternatives = new ArrayList<>();
    if (includeCurrent) {
      alternatives.add(
          closed(
              fields(
                  "taskRef", constText(currentTaskRef),
                  "category", enumStrings(scopedCategories().toArray(String[]::new)),
                  "localId", ref("id"))));
    }
    if (firstRoundInputs.isPair()) {
      addPriorScopedRefs(alternatives, firstRoundInputs.leftResponse());
      addPriorScopedRefs(alternatives, firstRoundInputs.rightResponse());
    }
    return alternatives.isEmpty() ? enumNull() : oneOf(alternatives.toArray(JsonNode[]::new));
  }

  private static JsonNode currentTaskScopedRef(String taskRef) {
    return closed(
        fields(
            "taskRef",
            constText(taskRef),
            "category",
            enumStrings(scopedCategories().toArray(String[]::new)),
            "localId",
            ref("id")));
  }

  private static void addPriorScopedRefs(List<JsonNode> alternatives, ObjectNode response) {
    String priorTaskRef = response.path("taskRef").asText();
    for (String category : scopedCategories()) {
      Set<String> ids = priorLocalIds(response, category);
      if (!ids.isEmpty()) {
        alternatives.add(
            closed(
                fields(
                    "taskRef", constText(priorTaskRef),
                    "category", constText(category),
                    "localId", inputRef(ids, false))));
      }
    }
  }

  private static List<String> scopedCategories() {
    List<String> categories = new ArrayList<>(ONTOLOGY_CATEGORIES);
    categories.addAll(
        List.of(
            "evidenceSelections",
            "facts",
            "conditions",
            "sourceBindings",
            "valueStages",
            "businessCandidates",
            "typeAssessments",
            "quantityComparisons",
            "locationReviews",
            "valueSummaries",
            "correspondences",
            "unknowns",
            "conflicts"));
    return categories;
  }

  private static Set<String> priorLocalIds(ObjectNode response, String category) {
    JsonNode records =
        ONTOLOGY_CATEGORIES.contains(category)
            ? response.path("ontology").path(category)
            : response.path(category);
    String idField =
        switch (category) {
          case "facts" -> "factRef";
          case "evidenceSelections" -> "selectionRef";
          case "businessCandidates", "typeAssessments" -> "candidateRef";
          case "locationReviews" -> "locationRef";
          case "valueSummaries" -> "quantityRef";
          default -> "localId";
        };
    LinkedHashSet<String> result = new LinkedHashSet<>();
    if (records.isArray()) {
      for (JsonNode record : records) {
        JsonNode id = record.get(idField);
        if (id != null && id.isTextual() && !id.textValue().isBlank()) result.add(id.textValue());
      }
    }
    return result;
  }

  private static void requireText(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " must be nonblank");
    }
  }
}
