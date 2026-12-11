package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Closed JSON-Schema model for the four use-first responses.
 *
 * <p>This is intentionally a finite schema DSL. It derives fixed key maps only from the supplied
 * frozen task input and does not treat a JSON value as an extension point.
 */
public final class OntologyUseWireContract {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final List<String> LOCAL_CATEGORIES =
      List.of(
          "entities",
          "identities",
          "properties",
          "relations",
          "actions",
          "rules",
          "processes",
          "dimensions",
          "measures",
          "metrics");
  private static final List<String> FAMILIES =
      List.of(
          "UI_CURRENT",
          "VALIDATION_NEW",
          "VALIDATION_EDIT",
          "POST_SAVE_AGGREGATE",
          "ANALYSIS_PROPOSAL");
  private static final Set<String> ROOT_SCHEMA_KEYWORDS =
      Set.of(
          "$schema",
          "$id",
          "title",
          "$defs",
          "type",
          "properties",
          "required",
          "additionalProperties");
  private static final Set<String> SCHEMA_KEYWORDS =
      Set.of(
          "$ref",
          "type",
          "properties",
          "required",
          "additionalProperties",
          "items",
          "minItems",
          "maxItems",
          "minLength",
          "maxLength",
          "minimum",
          "pattern",
          "const",
          "enum",
          "anyOf");

  private OntologyUseWireContract() {}

  /** Exact ordinary-reading identity; historical response identities retain their contracts. */
  public static String readingDrivenSchemaId(OntologyUseKind kind) {
    Objects.requireNonNull(kind, "kind");
    return switch (kind) {
      case LOCAL -> "urn:sourceanalysis:ontology-local-reading-driven-response";
      case REFERENCE -> "urn:sourceanalysis:ontology-reference-reading-driven-response";
      case COMPUTATION -> "urn:sourceanalysis:ontology-computation-reading-driven-response";
      case BUSINESS_BINDING -> "urn:sourceanalysis:ontology-business-binding-reading-driven-response";
    };
  }

  public static boolean isReadingDrivenSchema(String schemaId) {
    for (OntologyUseKind kind : OntologyUseKind.values()) {
      if (readingDrivenSchemaId(kind).equals(schemaId)) return true;
    }
    return false;
  }

  /** Ordinary model statements with task, source and typed-address transport constraints only. */
  public static JsonNode schemaForReadingDriven(
      OntologyUseKind kind, String taskRef, ObjectNode input) {
    Context context = readingDrivenContext(kind, taskRef, input);
    LinkedHashMap<String, JsonNode> root = commonRoot(context);
    if (kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING)
      root.put("kindVariant", constText(context.variant()));
    if (kind == OntologyUseKind.BUSINESS_BINDING) {
      LinkedHashMap<String, JsonNode> bindings = new LinkedHashMap<>();
      ObjectNode available = requireObject(input, "availableBindings");
      for (String key : context.bindingKeys()) {
        OntologyRecordRef relation = recordFrom(requireObject(available, key).get("relationRef"));
        if (!"relations".equals(relation.category()))
          throw new IllegalArgumentException("bindingRef must address an actual relation");
        bindings.put(key, closed(fields("bindingRef", typedRecordReferenceConstant(relation),
            "ontology", ref("readingOntology"))));
      }
      root.put("bindingResults", closed(bindings));
    } else root.put("ontology", ref("readingOntology"));
    ObjectNode schema = closed(root);
    String id = readingDrivenSchemaId(kind);
    schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
    schema.put("$id", id);
    schema.put("title", id.substring("urn:sourceanalysis:".length()));
    ObjectNode defs = schema.putObject("$defs");
    for (String category : OntologyRecordRef.CATEGORIES)
      defs.set(recordRefDefinitionName(category), readingDrivenRecordReference(context, category));
    defs.set("evidence", evidence(context));
    defs.set("condition", condition(context));
    defs.set("scopeRef", scopeRef(context));
    defs.set("unknown", unknown(context));
    defs.set("scopeAssessment", scopeAssessment(context));
    defs.set("readingRecord", closed(readingDrivenRecordFields(context)));
    LinkedHashMap<String, JsonNode> relationFields = readingDrivenRecordFields(context);
    relationFields.put("fromEntityRef", anyOf(List.of(
        recordRef(context, List.of("entities")), nullValue())));
    relationFields.put("toEntityRef", anyOf(List.of(
        recordRef(context, List.of("entities")), nullValue())));
    defs.set("readingRelation", closed(relationFields));
    LinkedHashMap<String, JsonNode> ontology = new LinkedHashMap<>();
    for (String category : LOCAL_CATEGORIES)
      ontology.put(category, array(ref("relations".equals(category)
          ? "readingRelation" : "readingRecord")));
    defs.set("readingOntology", closed(ontology));
    return finalizeProviderSchema(schema, context);
  }

  private static LinkedHashMap<String, JsonNode> readingDrivenRecordFields(Context context) {
    return fields(
        "businessName", string(), "meaning", string(),
        "relatedRefs", array(recordRef(context, OntologyRecordRef.CATEGORIES)),
        "conditions", array(ref("condition")), "evidence", array(ref("evidence")),
        "limitations", array(string()),
        "details", array(closed(fields("name", string(), "value", string(),
            "relatedRefs", array(recordRef(context, OntologyRecordRef.CATEGORIES))))));
  }

  private static ObjectNode readingDrivenRecordReference(Context context, String category) {
    List<JsonNode> alternatives = new ArrayList<>();
    if (LOCAL_CATEGORIES.contains(category)) {
      String index = "(?:0|[1-9][0-9]*)";
      List<JsonNode> paths = new ArrayList<>();
      if (context.kind() == OntologyUseKind.BUSINESS_BINDING)
        addMapPaths(paths, "/bindingResults/", context.bindingKeys(), "/ontology/" + category + "/" + index);
      else paths.add(pathPattern("/ontology/" + category + "/" + index));
      if (!paths.isEmpty()) alternatives.add(closed(fields(
          "taskRef", constText(context.taskRef()), "category", constText(category),
          "path", paths.size() == 1 ? paths.get(0) : anchoredPathAnyOf(paths))));
    }
    for (OntologyRecordRef reference : context.operationalReferences()) {
      if (category.equals(reference.category()) && !context.taskRef().equals(reference.taskRef()))
        alternatives.add(typedRecordReferenceConstant(reference));
    }
    return alternatives.isEmpty() ? impossible()
        : alternatives.size() == 1 ? (ObjectNode) alternatives.get(0) : anyOf(alternatives);
  }

  /** Does not run historical semantic admission, correction or entity-category policies. */
  private static Context readingDrivenContext(
      OntologyUseKind kind, String taskRef, ObjectNode input) {
    Objects.requireNonNull(kind, "kind");
    requireText(taskRef, "taskRef");
    Objects.requireNonNull(input, "input");
    ObjectNode task = requireObject(input, "task");
    if (!taskRef.equals(requiredText(task, "taskRef")) || !kind.name().equals(requiredText(task, "kind")))
      throw new IllegalArgumentException("input task identity does not match ordinary reading");
    List<String> sourceRefs = keysFromArray(input, "sourceUnits", "unitRef");
    List<String> useRefs = keysFromArray(input, "uses", "useRef");
    requireArray(input, "bodyStore");
    requireArray(input, "necessaryLinks");
    requireArray(input, "technicalGaps");
    String variant = null;
    if (kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING) {
      variant = requiredText(task, "kindVariant");
      requireVariant(variant);
    } else if (task.has("kindVariant"))
      throw new IllegalArgumentException("ordinary LOCAL/COMPUTATION cannot carry kindVariant");
    List<String> bindings = kind == OntologyUseKind.BUSINESS_BINDING
        ? keysFromObject(input, "availableBindings") : List.of();
    List<OntologyRecordRef> references = new ArrayList<>();
    Map<String, Set<OntologyRecordRef>> actualByTask = new LinkedHashMap<>();
    if (input.has("taskPrerequisites")) {
      for (JsonNode value : requireArray(input, "taskPrerequisites")) {
        ObjectNode snapshot = requireObjectNode(value, "taskPrerequisites entry");
        String priorTask = requiredText(snapshot, "taskRef");
        OntologyUseKind priorKind = OntologyUseKind.valueOf(requiredText(snapshot, "kind"));
        String priorSchema = snapshot.has("schemaVersion") ? requiredText(snapshot, "schemaVersion") : null;
        if (priorSchema != null && !isReadingDrivenSchema(priorSchema))
          throw new IllegalArgumentException("unknown ordinary prerequisite schema identity");
        List<OntologyRecordRef> actual = OntologyUsePrerequisites.completeRecordDirectory(
            priorTask, priorKind, requireObject(snapshot, "response"), priorSchema);
        Set<OntologyRecordRef> actualSet = new LinkedHashSet<>(actual);
        if (taskRef.equals(priorTask) || actualByTask.putIfAbsent(priorTask, actualSet) != null)
          throw new IllegalArgumentException("duplicate or current prerequisite taskRef");
        for (OntologyRecordRef exposed : recordArray(snapshot, "validReferences")) {
          if (!actualSet.contains(exposed))
            throw new IllegalArgumentException("prerequisite reference is not an actual record");
        }
        requireObject(snapshot, "diagnostics");
        references.addAll(actual);
      }
    }
    List<OntologyRecordRef> supplied = new ArrayList<>(recordArray(input, "validReferenceCatalog"));
    supplied.addAll(recordCatalog(input, "entityCatalog"));
    if (kind == OntologyUseKind.BUSINESS_BINDING)
      for (JsonNode binding : requireObject(input, "availableBindings"))
        supplied.add(recordFrom(requireObjectNode(binding, "available binding").get("relationRef")));
    for (OntologyRecordRef reference : supplied) {
      Set<OntologyRecordRef> actual = actualByTask.get(reference.taskRef());
      if (actual != null && !actual.contains(reference))
        throw new IllegalArgumentException("supplied reference is not an actual prerequisite record");
    }
    references.addAll(supplied);
    return new Context(kind, taskRef, false, false, bindings, sourceRefs, useRefs, List.of(),
        variant, "REPORT_ONLY", List.of(), List.of(), List.of(), List.of(), List.of(),
        List.of(), List.of(), List.of(), distinctRecords(references), List.of());
  }

  static JsonNode schemaFor(OntologyUseKind kind, String taskRef, ObjectNode input) {
    return schemaFor(kind, taskRef, input, false);
  }

  static JsonNode schemaForSelectedEndpoints(String taskRef, ObjectNode input) {
    if (!"ontology-use-input-v2".equals(input.path("schemaVersion").asText()))
      throw new IllegalArgumentException("selected endpoints require the existing scoped quote input");
    return schemaFor(OntologyUseKind.REFERENCE, taskRef, input, true);
  }

  /** New frozen source-selection protocol; historical reference schemas retain their bytes. */
  static JsonNode schemaForSourceSelection(String taskRef, ObjectNode input) {
    if (!"ontology-use-input-v4".equals(input.path("schemaVersion").asText()))
      throw new IllegalArgumentException("source selection requires grouped source units");
    ObjectNode schema = (ObjectNode) schemaFor(OntologyUseKind.REFERENCE, taskRef, input, false);
    JsonNode leaf = schema.at("/$defs/evidence/properties/unitKey");
    if (!(leaf instanceof ObjectNode object) || object.size() != 2
        || !"string".equals(object.path("type").asText()) || !object.path("enum").isArray())
      throw new IllegalArgumentException("source selection requires finite evidence-unit choices");
    TreeMap<Integer, List<String>> groups = new TreeMap<>();
    Set<String> seen = new LinkedHashSet<>();
    for (JsonNode value : object.path("enum")) {
      if (!value.isTextual() || !value.textValue().matches("[A-Za-z_][A-Za-z_0-9-]*")
          || !seen.add(value.textValue()))
        throw new IllegalArgumentException("invalid evidence-unit choice");
      groups.computeIfAbsent(value.textValue().length(), unused -> new ArrayList<>())
          .add(value.textValue());
    }
    if (groups.isEmpty()) throw new IllegalArgumentException("empty evidence-unit choices");
    ObjectNode alternatives = JSON.objectNode();
    ArrayNode branches = alternatives.putArray("anyOf");
    for (var group : groups.entrySet()) {
      group.getValue().sort(Comparator.naturalOrder());
      branches.add(JSON.objectNode().put("type", "string")
          .put("minLength", group.getKey()).put("maxLength", group.getKey())
          .put("pattern", "^(?:" + finiteChoiceTrie(group.getValue()) + ")$"));
    }
    ((ObjectNode) schema.at("/$defs/evidence/properties")).set("unitKey", alternatives);
    requireProviderCompatible(schema);
    if (countEnumValues(schema) > 1000)
      throw new IllegalArgumentException("source selection exceeds Provider enum limit");
    return schema;
  }

  private static String finiteChoiceTrie(List<String> words) {
    if (words.size() == 1) {
      StringBuilder literal = new StringBuilder();
      for (char ch : words.get(0).toCharArray()) literal.append(escapePatternCharacter(ch));
      return literal.toString();
    }
    TreeMap<Character, List<String>> children = new TreeMap<>();
    for (String word : words) {
      if (word.isEmpty()) throw new IllegalArgumentException("mixed finite-choice lengths");
      children.computeIfAbsent(word.charAt(0), unused -> new ArrayList<>()).add(word.substring(1));
    }
    TreeMap<String, List<Character>> suffixes = new TreeMap<>();
    for (var child : children.entrySet()) {
      String suffix = child.getValue().get(0).isEmpty() ? "" : finiteChoiceTrie(child.getValue());
      suffixes.computeIfAbsent(suffix, unused -> new ArrayList<>()).add(child.getKey());
    }
    List<String> branches = new ArrayList<>();
    for (var suffix : suffixes.entrySet()) {
      String head;
      if (suffix.getValue().size() == 1) head = escapePatternCharacter(suffix.getValue().get(0));
      else {
        StringBuilder characters = new StringBuilder("[");
        for (char ch : suffix.getValue()) {
          if (ch == '-' || ch == ']' || ch == '^' || ch == '\\') characters.append('\\');
          characters.append(ch);
        }
        head = characters.append(']').toString();
      }
      branches.add(head + suffix.getKey());
    }
    return branches.size() == 1 ? branches.get(0) : "(?:" + String.join("|", branches) + ")";
  }

  private static String escapePatternCharacter(char ch) {
    return "\\^$.|?*+()[]{}".indexOf(ch) >= 0 ? "\\" + ch : String.valueOf(ch);
  }

  private static int countEnumValues(JsonNode node) {
    int count = node.isObject() && node.path("enum").isArray() ? node.path("enum").size() : 0;
    for (JsonNode child : node) count += countEnumValues(child);
    return count;
  }

  private static JsonNode schemaFor(OntologyUseKind kind, String taskRef, ObjectNode input,
      boolean selectedEndpoints) {
    boolean referenceV3 = kind == OntologyUseKind.REFERENCE
        && Set.of("ontology-use-input-v3", "ontology-use-input-v4").contains(input.path("schemaVersion").asText());
    boolean referenceV2 = kind == OntologyUseKind.REFERENCE
        && ("ontology-use-input-v2".equals(input.path("schemaVersion").asText()) || referenceV3);
    boolean bindingV2 = kind == OntologyUseKind.BUSINESS_BINDING
        && "ontology-use-input-v2".equals(input.path("schemaVersion").asText());
    Context context = Context.from(kind, taskRef, input);
    LinkedHashMap<String, JsonNode> rootFields = commonRoot(context);
    switch (kind) {
      case LOCAL -> installLocalRoot(rootFields, context);
      case REFERENCE -> {
        if (referenceV2) installReferenceV2Root(rootFields, context, input);
        else installReferenceRoot(rootFields, context);
      }
      case COMPUTATION -> installComputationRoot(rootFields, context);
      case BUSINESS_BINDING -> {
        if (bindingV2) installBusinessBindingV2Root(rootFields, context, input);
        else installBusinessBindingRoot(rootFields, context);
      }
    }
    ObjectNode schema = closed(rootFields);
    schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
    String id = selectedEndpoints ? ReferenceReadingCapability.SELECTED_ENDPOINTS_WITH_QUOTES.referenceProtocol()
        : referenceV3 ? "urn:sourceanalysis:ontology-reference-response-v3"
        : referenceV2 ? "urn:sourceanalysis:ontology-reference-response-v2"
        : bindingV2 ? "urn:sourceanalysis:ontology-business-binding-response-v2" : schemaId(kind);
    schema.put("$id", id);
    schema.put("title", id.substring("urn:sourceanalysis:".length()));
    ObjectNode defs = schema.putObject("$defs");
    installDefinitions(defs, context);
    if (referenceV3) {
      List<String> unitKeys = keysFromArray(JSON.objectNode().set("referenceEvidenceUnits", OntologyUseRequestAssembler.referenceEvidenceMenu(input)), "referenceEvidenceUnits", "unitKey");
      defs.set("evidence", closed(fields("unitKey", unitKeys.isEmpty() ? impossible() : enumStrings(unitKeys))));
    }
    if (referenceV3 || selectedEndpoints) {
      ObjectNode relation = (ObjectNode) defs.path("relation");
      ObjectNode fields = (ObjectNode) relation.path("properties");
      fields.remove(List.of("fromEntityRef", "toEntityRef"));
      fields.set("direction", enumStrings("FIRST_TO_SECOND", "SECOND_TO_FIRST"));
      ArrayNode required = (ArrayNode) relation.path("required");
      for (int i = required.size() - 1; i >= 0; i--)
        if (Set.of("fromEntityRef", "toEntityRef").contains(required.get(i).asText())) required.remove(i);
      required.add("direction");
    }
    if (bindingV2) {
      LinkedHashMap<String, JsonNode> families = new LinkedHashMap<>();
      for (String family : FAMILIES) families.put(family, familyResult(context, family));
      defs.set("bindingQuantityFamiliesV2", closed(families));
    }
    if (referenceV2) {
      defs.set("sourceMatchDecisionV2", sourceMatchDecisionV2());
      defs.set("entityDetailsV2", details());
    }
    return finalizeProviderSchema(schema, context);
  }

  private static LinkedHashMap<String, JsonNode> commonRoot(Context context) {
    return fields(
        "taskRef", constText(context.taskRef()),
        "kind", constText(context.kind().name()),
        "unknowns", array(ref("unknown")),
        "scopeAssessment", ref("scopeAssessment"));
  }

  private static void installLocalRoot(LinkedHashMap<String, JsonNode> root, Context context) {
    root.put("ontology", ref("ontology"));
    root.put("sourceObservations", fixedMap(context.selectionKeys(), ref("sourceObservation")));
    root.put("categoryDisposition", fixedMap(LOCAL_CATEGORIES, ref("categoryDisposition")));
  }

  private static void installReferenceRoot(LinkedHashMap<String, JsonNode> root, Context context) {
    root.put("kindVariant", constText(context.variant()));
    root.put("entityChecks", fixedMap(context.entityKeys(), ref("entityCheck")));
    root.put("typeCorrespondences", fixedMap(context.definitionKeys(), ref("typeCorrespondence")));
    if ("SOURCE_SELECTION".equals(context.variant())) {
      root.put("comparisons", fixedMap(context.comparisonKeys(), ref("sourceComparison")));
    } else {
      root.put("linkResults", fixedMap(context.pairKeys(), ref("generalLink")));
    }
  }

  private static void installReferenceV2Root(
      LinkedHashMap<String, JsonNode> root, Context context, ObjectNode input) {
    root.put("kindVariant", constText(context.variant()));
    root.put("entityChecks", fixedMap(context.entityKeys(), ref("entityCheck")));
    if (!context.definitionKeys().isEmpty()) throw new IllegalArgumentException("REFERENCE v2 definitionPairs must be empty");
    root.put("typeCorrespondences", fixedMap(List.of(), ref("typeCorrespondence")));
    boolean source = "SOURCE_SELECTION".equals(context.variant());
    ObjectNode scenes = requireObject(input, source ? "fixedComparisons" : "fixedLinkPairs");
    Set<String> detailKeys = new LinkedHashSet<>();
    LinkedHashMap<String, JsonNode> results = new LinkedHashMap<>();
    for (String key : source ? context.comparisonKeys() : context.pairKeys()) {
      ObjectNode scene = requireObject(scenes, key);
      List<String> first = v2Keys(scene, source ? "candidateDefinitions" : "leftDefinitions", context.entityKeys());
      List<String> second = v2Keys(scene, source ? "currentDefinitions" : "rightDefinitions", context.entityKeys());
      detailKeys.addAll(first);
      detailKeys.addAll(second);
      JsonNode firstKey = first.isEmpty() ? impossible() : enumStrings(first);
      JsonNode secondKey = second.isEmpty() ? impossible() : enumStrings(second);
      if (source) {
        ObjectNode binding = closed(fields("sourceEntityKey", firstKey, "currentEntityKey", secondKey,
            "relation", ref("relation"), "reference", ref("reference"), "handoff", ref("handoff"),
            "sourceEffects", array(ref("sourceEffect"))));
        results.put(key, closed(fields("sourceMatches", fixedMap(first, ref("sourceMatchDecisionV2")),
            "bindings", array(binding), "correctionRequests", correctionRequests(context))));
      } else {
        ObjectNode binding = closed(fields("leftEntityKey", firstKey, "rightEntityKey", secondKey,
            "relation", ref("relation"), "linkAssessment", ref("linkAssessment")));
        results.put(key, closed(fields("state", enumStrings("HAS_BINDINGS", "NO_LINK", "UNRESOLVED"),
            "evidence", array(ref("evidence")), "gaps", array(text()), "bindings", array(binding),
            "correctionRequests", correctionRequests(context))));
      }
    }
    root.put("entityDetails", fixedMap(new ArrayList<>(detailKeys), ref("entityDetailsV2")));
    root.put(source ? "comparisons" : "linkResults", closed(results));
  }

  private static List<String> v2Keys(ObjectNode scene, String field, List<String> catalog) {
    ArrayNode values = requireArray(scene, field);
    List<String> keys = new ArrayList<>();
    for (JsonNode node : values) {
      if (!node.isTextual() || !catalog.contains(node.textValue()) || keys.contains(node.textValue()))
        throw new IllegalArgumentException("invalid REFERENCE v2 " + field + " catalog key");
      keys.add(node.textValue());
    }
    return keys;
  }

  private static ObjectNode sourceMatchDecisionV2() {
    return closed(fields("matchesSelectedSource", enumStrings("YES", "NO", "UNRESOLVED"),
        "reason", text(), "evidence", array(ref("evidence")), "limitations", array(text())));
  }

  private static void installComputationRoot(LinkedHashMap<String, JsonNode> root, Context context) {
    root.put("queryResults", fixedMap(context.queryKeys(), ref("queryResult")));
    root.put("methodResults", fixedMap(context.methodKeys(), ref("methodResult")));
  }

  private static void installBusinessBindingRoot(
      LinkedHashMap<String, JsonNode> root, Context context) {
    LinkedHashMap<String, JsonNode> families = new LinkedHashMap<>();
    for (String family : FAMILIES) families.put(family, familyResult(context, family));
    root.put("quantityFamilies", closed(families));
    root.put("comparisons", array(recordRef(context, List.of("quantityComparisons"))));
    root.put("stateEffects", array(ref("stateEffect")));
    root.put("correctionRequests", correctionRequests(context));
  }

  private static void installBusinessBindingV2Root(
      LinkedHashMap<String, JsonNode> root, Context context, ObjectNode input) {
    root.put("kindVariant", constText(context.variant()));
    ObjectNode available = requireObject(input, "availableBindings");
    LinkedHashMap<String, JsonNode> results = new LinkedHashMap<>();
    for (String key : fieldNames(available)) {
      ObjectNode entry = requireObject(available, key);
      JsonNode relation = entry.get("relationRef");
      OntologyRecordRef refValue = recordFrom(relation);
      if (!"relations".equals(refValue.category())) throw new IllegalArgumentException("invalid binding relation");
      ObjectNode constant = typedRecordReferenceConstant(refValue);
      constant.set("const", relation.deepCopy());
      results.put(key, closed(fields("bindingRef", constant,
          "quantityFamilies", ref("bindingQuantityFamiliesV2"),
          "comparisons", array(recordRef(context, List.of("quantityComparisons"))),
          "stateEffects", array(ref("stateEffect")), "correctionRequests", correctionRequests(context))));
    }
    root.put("bindingResults", closed(results));
  }

  private static void installDefinitions(ObjectNode defs, Context context) {
    for (String category : OntologyRecordRef.CATEGORIES) {
      defs.set(recordRefDefinitionName(category), recordRefDefinition(context, category));
    }
    defs.set("text", text());
    defs.set("evidence", evidence(context));
    defs.set("condition", condition(context));
    defs.set("guard", guard(context));
    defs.set("executionContext", executionContext(context));
    defs.set("fieldPath", fieldPath(context));
    defs.set("valueBinding", valueBinding(context));
    defs.set("literalCriterion", literalCriterion(context));
    defs.set("assertion", assertion());
    defs.set("scopeRef", scopeRef(context));
    defs.set("unknown", unknown(context));
    defs.set("scopeAssessment", scopeAssessment(context));
    defs.set("sourceObservation", sourceObservation(context));
    defs.set("categoryDisposition", categoryDisposition());

    defs.set("entity", entity(context));
    defs.set("identity", localOwned(context, identityBody(context)));
    defs.set("fixedIdentity", fixedOwned(identityBody(context)));
    defs.set("property", localOwned(context, propertyBody(context)));
    defs.set("fixedProperty", fixedOwned(propertyBody(context)));
    defs.set("relation", relation(context));
    defs.set("action", localOwned(context, actionBody(context)));
    defs.set("fixedAction", fixedOwned(actionBody(context)));
    defs.set("rule", localOwned(context, ruleBody(context)));
    defs.set("fixedRule", fixedOwned(ruleBody(context)));
    defs.set("process", localOwned(context, processBody(context)));
    defs.set("fixedProcess", fixedOwned(processBody(context)));
    defs.set("processStep", processStep(context));
    defs.set("dimension", localOwned(context, dimensionBody(context)));
    defs.set("fixedDimension", fixedOwned(dimensionBody(context)));
    defs.set("formula", formula(context));
    defs.set("conversion", conversion(context));
    defs.set("boundaries", boundaries(context));
    defs.set("localMeasure", localOwned(context, measureBody(context)));
    defs.set("metric", metric(context));

    defs.set("entityCheck", entityCheck(context));
    defs.set("typeCorrespondence", typeCorrespondence(context));
    defs.set("referenceStage", referenceStage(context));
    defs.set("reference", reference(context));
    defs.set("handoff", handoff(context));
    defs.set("sourceEffect", sourceEffect(context));
    defs.set("sourceComparison", sourceComparison(context));
    defs.set("linkAssessment", linkAssessment(context));
    defs.set("generalLink", generalLink(context));

    defs.set("queryResult", queryResult(context));
    defs.set("querySource", querySource(context));
    defs.set("queryFilter", queryFilter(context));
    defs.set("queryJoin", queryJoin(context));
    defs.set("queryGroup", queryGroup(context));
    defs.set("dynamicSqlBranch", dynamicSqlBranch(context));
    defs.set("argument", argument(context));
    defs.set("intermediateCall", intermediateCall(context));
    defs.set("call", call(context));
    defs.set("transform", transform(context));
    defs.set("branch", branch(context));
    defs.set("algorithmCoverage", algorithmCoverage(context));
    defs.set("methodResult", methodResult(context));

    defs.set("valueStage", valueStage(context));
    defs.set("valueSummary", valueSummary(context));
    defs.set("bMeasure", businessMeasure(context));
    defs.set("quantityComparison", quantityComparison(context));
    defs.set("stateEffect", stateEffect(context));
    defs.set("correctionRequest", correctionRequest(context));
    defs.set("ontology", ontology());
  }

  private static ObjectNode ontology() {
    return closed(
        fields(
            "entities", array(ref("entity")),
            "identities", array(ref("identity")),
            "properties", array(ref("property")),
            "relations", array(ref("relation")),
            "actions", array(ref("action")),
            "rules", array(ref("rule")),
            "processes", array(ref("process")),
            "dimensions", array(ref("dimension")),
            "measures", array(ref("localMeasure")),
            "metrics", array(ref("metric"))));
  }

  private static ObjectNode evidence(Context context) {
    return closed(
        fields(
            "sourceRef", enumStrings(context.sourceRefs()),
            "quote", text(),
            "contextBefore", string(),
            "contextAfter", string()));
  }

  private static ObjectNode condition(Context context) {
    return closed(
        fields("expression", text(), "meaning", text(), "evidence", array(ref("evidence"))));
  }

  private static ObjectNode assertion() {
    return closed(assertionFields());
  }

  private static ObjectNode value(JsonNode content) {
    return exclusiveAnyOf(
        closed(fields("state", constText("KNOWN"), "value", content, "reason", nullValue())),
        closed(
            fields(
                "state", constText("UNKNOWN"), "value", nullValue(), "reason", text())),
        closed(
            fields(
                "state", constText("NOT_APPLICABLE"), "value", nullValue(), "reason", text())));
  }

  private static ObjectNode refSlot(JsonNode reference) {
    return exclusiveAnyOf(
        closed(fields("state", constText("RESOLVED"), "ref", reference, "reason", nullValue())),
        closed(
            fields(
                "state", constText("UNRESOLVED"), "ref", nullValue(), "reason", text())),
        closed(
            fields(
                "state", constText("NOT_APPLICABLE"), "ref", nullValue(), "reason", text())));
  }

  private static ObjectNode guard(Context context) {
    return exclusiveAnyOf(
        closed(
            fields(
                "state", constText("UNCONDITIONAL"),
                "conditions", boundedArray(ref("condition"), 0, 0),
                "reason", nullValue())),
        closed(
            fields(
                "state", constText("CONDITIONAL"),
                "conditions", boundedArray(ref("condition"), 1, -1),
                "reason", nullValue())),
        closed(
            fields(
                "state", constText("UNRESOLVED"),
                "conditions", array(ref("condition")),
                "reason", text())));
  }

  private static ObjectNode executionContext(Context context) {
    return closed(fields("sourceRef", enumStrings(context.sourceRefs()), "scopeExpression", text()));
  }

  private static ObjectNode fieldPath(Context context) {
    return closed(fields("context", ref("executionContext"), "expression", text()));
  }

  private static ObjectNode valueBinding(Context context) {
    JsonNode kind =
        enumStrings(
            "LOCAL_VARIABLE",
            "PARAMETER",
            "OBJECT_FIELD",
            "FORM_FIELD",
            "QUERY_RESULT",
            "RETURN_VALUE",
            "LITERAL");
    return closed(
        fields("context", ref("executionContext"), "kind", kind, "expression", text()));
  }

  private static ObjectNode literalCriterion(Context context) {
    return closed(fields("expression", text(), "value", text(), "evidence", array(ref("evidence"))));
  }

  private static ObjectNode scopeRef(Context context) {
    return exclusiveAnyOf(
        closed(fields("kind", constText("TASK"), "taskRef", constText(context.taskRef()))),
        closed(fields("kind", constText("USE"), "useRef", enumStrings(context.useRefs()))),
        closed(fields("kind", constText("SOURCE"), "sourceRef", enumStrings(context.sourceRefs()))),
        closed(fields("kind", constText("RECORD"), "recordRef", recordRef(context, OntologyRecordRef.CATEGORIES))));
  }

  private static ObjectNode unknown(Context context) {
    return closed(
        fields(
            "scopeRef",
            ref("scopeRef"),
            "kind",
            enumStrings("NOT_PROVIDED", "NOT_READ", "NOT_UNDERSTOOD", "CONFLICTING"),
            "description",
            text(),
            "affectedRecords",
            array(recordRef(context, OntologyRecordRef.CATEGORIES))));
  }

  private static ObjectNode scopeAssessment(Context context) {
    return closed(
        fields(
            "readUseRefs", array(enumStrings(context.useRefs())),
            "unresolvedScope", array(text()),
            "limitations", array(text())));
  }

  private static ObjectNode sourceObservation(Context context) {
    ObjectNode parameter =
        closed(
            fields(
                "formal", text(),
                "actualExpression", text(),
                "guard", ref("guard"),
                "evidence", array(ref("evidence"))));
    ObjectNode fillback =
        closed(
            fields(
                "selectedField", value(ref("fieldPath")),
                "targetField", ref("fieldPath"),
                "purpose", text(),
                "guard", ref("guard"),
                "evidence", array(ref("evidence"))));
    return exclusiveAnyOf(
        closed(
            fields(
                "state",
                constText("SUPPORTED"),
                "selectedBusinessMeaning",
                value(text()),
                "typeClues",
                array(ref("literalCriterion")),
                "queryParameters",
                array(parameter),
                "conditions",
                array(ref("condition")),
                "fillbacks",
                array(fillback),
                "evidence",
                array(ref("evidence")),
                "gaps",
                array(text()))),
        closed(
            fields(
                "state",
                constText("UNRESOLVED"),
                "selectedBusinessMeaning",
                value(text()),
                "typeClues",
                array(ref("literalCriterion")),
                "queryParameters",
                array(parameter),
                "conditions",
                array(ref("condition")),
                "fillbacks",
                array(fillback),
                "evidence",
                array(ref("evidence")),
                "gaps",
                boundedArray(text(), 1, -1))));
  }

  private static ObjectNode categoryDisposition() {
    return closed(
        fields("state", enumStrings("PROVIDED", "NOT_FOUND", "UNRESOLVED"), "reason", text()));
  }

  private static ObjectNode entity(Context context) {
    ObjectNode discriminator =
        closed(
            fields(
                "typeValues", array(ref("literalCriterion")),
                "pageConditions", array(ref("condition")),
                "scope", text(),
                "reason", text()));
    ObjectNode locator =
        closed(
            fields(
                "kind",
                enumStrings("INTERNAL_ID", "BUSINESS_NUMBER", "COMPOSITE_QUERY", "OTHER", "UNKNOWN"),
                "fields",
                array(ref("fieldPath")),
                "scope",
                text(),
                "uniqueness",
                enumStrings("KNOWN_UNIQUE", "NOT_UNIQUE", "NOT_ESTABLISHED"),
                "evidence",
                array(ref("evidence")),
                "limitations",
                array(text())));
    ObjectNode behavior =
        closed(
            fields(
                "operation", text(),
                "inputs", array(text()),
                "conditions", array(ref("condition")),
                "result", text(),
                "evidence", array(ref("evidence"))));
    return assertionWith(
        fields(
            "businessName",
            text(),
            "meaning",
            text(),
            "responsibility",
            text(),
            "role",
            enumStrings("CURRENT", "DETAIL", "PARTICIPANT", "GENERAL"),
            "modelingKind",
            enumStrings("BUSINESS_ENTITY", "SUBTYPE", "BUSINESS_ROLE", "GENERAL_SUPPORT"),
            "parentEntity",
            refSlot(recordRef(context, List.of("entities"))),
            "discriminator",
            discriminator,
            "instanceLocator",
            locator,
            "behavior",
            array(behavior)));
  }

  private static ObjectNode identityBody(Context context) {
    return closed(
        fields(
            "fields",
            boundedArray(ref("fieldPath"), 1, -1),
            "identityKind",
            enumStrings("INTERNAL_ID", "BUSINESS_NUMBER", "COMPOSITE_QUERY", "OTHER"),
            "scope",
            text(),
            "uniqueness",
            enumStrings("KNOWN_UNIQUE", "NOT_UNIQUE", "NOT_ESTABLISHED"),
            "generation",
            value(text()),
            "usages",
            array(text())));
  }

  private static ObjectNode propertyBody(Context context) {
    return closed(
        fields(
            "businessName",
            text(),
            "meaning",
            text(),
            "field",
            ref("fieldPath"),
            "dataType",
            value(text()),
            "propertyKind",
            enumStrings("IDENTIFIER", "STATE", "CLASSIFICATION", "VALUE", "OTHER"),
            "valueDomain",
            array(ref("literalCriterion")),
            "default",
            value(text()),
            "readConditions",
            array(ref("condition")),
            "writeConditions",
            array(ref("condition"))));
  }

  private static ObjectNode relation(Context context) {
    ObjectNode maximum =
        exclusiveAnyOf(
            closed(fields("kind", constText("FINITE"), "count", nonNegativeInteger())),
            closed(fields("kind", constText("UNBOUNDED"))));
    ObjectNode multiplicity =
        closed(
            fields(
                "minimum", value(nonNegativeInteger()), "maximum", value(maximum), "scope", text()));
    return assertionWith(
        fields(
            "businessName",
            text(),
            "meaning",
            text(),
            "fromEntityRef",
            recordRef(context, List.of("entities")),
            "toEntityRef",
            recordRef(context, List.of("entities")),
            "relationKind",
            enumStrings("REFERENCE", "CONTAINS", "PARTICIPATES_IN", "GENERALIZATION", "OTHER", "UNKNOWN"),
            "carrier",
            value(ref("fieldPath")),
            "mechanism",
            text(),
            "optional",
            value(bool()),
            "cardinality",
            closed(fields("from", multiplicity, "to", multiplicity))));
  }

  private static ObjectNode actionBody(Context context) {
    return closed(
        fields(
            "businessName",
            text(),
            "triggers",
            array(text()),
            "inputs",
            array(text()),
            "preconditions",
            array(ref("condition")),
            "operation",
            text(),
            "changes",
            array(text()),
            "outputs",
            array(text()),
            "rejection",
            value(text()),
            "sideEffects",
            array(text()),
            "participantEntityRefs",
            array(recordRef(context, List.of("entities"))),
            "ruleRefs",
            array(recordRef(context, List.of("rules")))));
  }

  private static ObjectNode ruleBody(Context context) {
    return closed(
        fields(
            "businessName",
            text(),
            "predicate",
            ref("condition"),
            "onSatisfied",
            array(text()),
            "onNotSatisfied",
            array(text()),
            "defaultHandling",
            value(text()),
            "exceptionHandling",
            value(text()),
            "actionRefs",
            array(recordRef(context, List.of("actions")))));
  }

  private static ObjectNode processBody(Context context) {
    ObjectNode transition =
        closed(
            fields(
                "from",
                recordRef(context, List.of("processSteps")),
                "to",
                recordRef(context, List.of("processSteps")),
                "relation",
                enumStrings("SEQUENCE", "BRANCH_ALTERNATIVE", "ASYNC_SCHEDULES", "LOOP_CARRIED", "UNKNOWN"),
                "guard",
                ref("guard"),
                "iterationBoundary",
                value(text()),
                "evidence",
                array(ref("evidence")),
                "limitations",
                array(text())));
    return closed(
        fields(
            "businessName",
            text(),
            "purpose",
            text(),
            "scope",
            text(),
            "steps",
            array(ref("processStep")),
            "handoffRefs",
            array(recordRef(context, List.of("handoff"))),
            "transitions",
            array(transition),
            "entryConditions",
            array(ref("condition")),
            "exitConditions",
            array(ref("condition")),
            "result",
            text(),
            "gaps",
            array(text())));
  }

  private static ObjectNode processStep(Context context) {
    return closed(
        fields(
            "meaning",
            text(),
            "entityRefs",
            array(recordRef(context, List.of("entities"))),
            "actionRefs",
            array(recordRef(context, List.of("actions"))),
            "conditions",
            array(ref("condition")),
            "stateChanges",
            array(text()),
            "outcome",
            text(),
            "evidence",
            array(ref("evidence"))));
  }

  private static ObjectNode dimensionBody(Context context) {
    ObjectNode level =
        closed(fields("meaning", text(), "sourceExpression", text(), "evidence", array(ref("evidence"))));
    return closed(
        fields(
            "businessName",
            text(),
            "meaning",
            text(),
            "propertyRefs",
            array(recordRef(context, List.of("properties"))),
            "relationRefs",
            array(recordRef(context, List.of("relations"))),
            "sourceExpression",
            value(text()),
            "values",
            array(text()),
            "hierarchies",
            array(level),
            "usage",
            enumStrings("FILTER", "GROUP", "CLASSIFY", "ANALYSIS_PROPOSAL"),
            "grain",
            text(),
            "scope",
            text()));
  }

  private static ObjectNode localOwned(Context context, ObjectNode body) {
    return assertionWith(mergeBody(body, "ownerEntityRef", recordRef(context, List.of("entities"))));
  }

  private static ObjectNode fixedOwned(ObjectNode body) {
    return assertionWith(bodyFields(body));
  }

  private static ObjectNode metric(Context context) {
    return assertionWith(
        fields(
            "businessQuestion",
            text(),
            "definitionState",
            enumStrings("EXISTING_IMPLEMENTATION", "ANALYSIS_PROPOSAL", "INSUFFICIENT_EVIDENCE"),
            "formula",
            ref("formula"),
            "dimensionRefs",
            array(recordRef(context, List.of("dimensions"))),
            "scope",
            text(),
            "timeScope",
            value(text()),
            "grain",
            value(text()),
            "unit",
            value(text()),
            "boundaries",
            ref("boundaries"),
            "gaps",
            array(text())));
  }

  private static ObjectNode entityCheck(Context context) {
    return closed(
        fields(
            "state",
            enumStrings("CONFIRMED", "REJECTED", "UNRESOLVED"),
            "reason",
            text(),
            "evidence",
            array(ref("evidence")),
            "limitations",
            array(text())));
  }

  private static ObjectNode typeCorrespondence(Context context) {
    return closed(
        fields(
            "decision",
            enumStrings("SAME_BUSINESS_TYPE", "DIFFERENT_BUSINESS_TYPE", "UNRESOLVED"),
            "scope",
            text(),
            "conditions",
            array(ref("condition")),
            "reason",
            text(),
            "evidence",
            array(ref("evidence")),
            "limitations",
            array(text())));
  }

  private static ObjectNode referenceStage(Context context) {
    return closed(
        fields(
            "state",
            enumStrings("SUPPORTED", "UNRESOLVED", "NOT_APPLICABLE"),
            "meaning",
            text(),
            "sourceBinding",
            value(ref("valueBinding")),
            "targetBinding",
            value(ref("valueBinding")),
            "guard",
            ref("guard"),
            "evidence",
            array(ref("evidence")),
            "gaps",
            array(text())));
  }

  private static ObjectNode reference(Context context) {
    return assertionWith(
        fields(
            "holderSide",
            enumStrings("CURRENT", "SOURCE"),
            "fieldPath",
            value(ref("fieldPath")),
            "targetIdentity",
            refSlot(recordRef(context, List.of("identities"))),
            "optional",
            value(bool()),
            "guard",
            ref("guard"),
            "selection",
            ref("referenceStage"),
            "assignment",
            ref("referenceStage"),
            "request",
            ref("referenceStage"),
            "javaBinding",
            ref("referenceStage"),
            "writeBindingKey",
            refSlot(enumStrings(context.writeBindingKeys())),
            "state",
            enumStrings("SUPPORTED", "UNRESOLVED", "NOT_APPLICABLE"),
            "gaps",
            array(text())));
  }

  private static ObjectNode handoff(Context context) {
    return assertionWith(
        fields(
            "state",
            enumStrings("SUPPORTED", "UNRESOLVED", "NOT_APPLICABLE"),
            "sourceContribution",
            value(text()),
            "currentUse",
            value(text()),
            "businessOutcome",
            value(text()),
            "optional",
            value(bool()),
            "guard",
            ref("guard"),
            "sourceEvidence",
            array(ref("evidence")),
            "gaps",
            array(text())));
  }

  private static ObjectNode sourceEffect(Context context) {
    ObjectNode target =
        exclusiveAnyOf(
            closed(fields("kind", constText("FIELD"), "binding", ref("valueBinding"))),
            closed(fields("kind", constText("ACTION"), "description", text())));
    return assertionWith(
        fields(
            "effectKind",
            enumStrings("FIELD_UPDATE", "STATE_UPDATE", "ACTION", "OTHER"),
            "meaning",
            text(),
            "fieldOrAction",
            target,
            "gaps",
            array(text())));
  }

  private static ObjectNode sourceComparison(Context context) {
    ObjectNode comparison =
        closed(
            fields(
                "matchesSelectedSource",
                enumStrings("YES", "NO", "UNRESOLVED"),
                "reason",
                text(),
                "evidence",
                array(ref("evidence")),
                "limitations",
                array(text())));
    return closed(
        fields(
            "comparison",
            comparison,
            "reference",
            ref("reference"),
            "handoff",
            ref("handoff"),
            "currentDetails",
            details(),
            "sourceEffects",
            array(ref("sourceEffect")),
            "correctionRequests",
            correctionRequests(context)));
  }

  private static ObjectNode linkAssessment(Context context) {
    return closed(
        fields(
            "mechanism",
            text(),
            "state",
            enumStrings("SUPPORTED", "NO_LINK", "UNRESOLVED"),
            "conditions",
            array(ref("condition")),
            "direction",
            value(enumStrings("LEFT_TO_RIGHT", "RIGHT_TO_LEFT", "BIDIRECTIONAL", "UNDIRECTED")),
            "evidence",
            array(ref("evidence")),
            "gaps",
            array(text())));
  }

  private static ObjectNode generalLink(Context context) {
    return closed(
        fields(
            "linkAssessment",
            ref("linkAssessment"),
            "leftDetails",
            details(),
            "rightDetails",
            details(),
            "correctionRequests",
            correctionRequests(context)));
  }

  private static ObjectNode details() {
    return closed(
        fields(
            "identities", array(ref("fixedIdentity")),
            "properties", array(ref("fixedProperty")),
            "actions", array(ref("fixedAction")),
            "rules", array(ref("fixedRule")),
            "processes", array(ref("fixedProcess")),
            "dimensions", array(ref("fixedDimension"))));
  }

  private static ObjectNode queryResult(Context context) {
    return assertionWith(
        fields(
            "state",
            enumStrings("SUPPORTED", "UNRESOLVED", "NOT_APPLICABLE"),
            "expression",
            value(text()),
            "aggregation",
            value(text()),
            "distinct",
            value(bool()),
            "sources",
            array(ref("querySource")),
            "joins",
            array(ref("queryJoin")),
            "filters",
            array(ref("queryFilter")),
            "groupBy",
            array(ref("queryGroup")),
            "grain",
            value(text()),
            "unit",
            value(text()),
            "nullPolicy",
            value(text()),
            "postProcessing",
            value(text()),
            "dynamicBranches",
            array(ref("dynamicSqlBranch")),
            "gaps",
            array(text())));
  }

  private static ObjectNode querySource(Context context) {
    return closed(fields("expression", text(), "alias", value(text()), "evidence", array(ref("evidence"))));
  }

  private static ObjectNode queryFilter(Context context) {
    return closed(
        fields(
            "predicate",
            text(),
            "parameters",
            array(text()),
            "guard",
            ref("guard"),
            "evidence",
            array(ref("evidence")),
            "gaps",
            array(text())));
  }

  private static ObjectNode queryJoin(Context context) {
    return closed(
        fields(
            "joinKind",
            enumStrings("INNER", "LEFT", "RIGHT", "FULL", "CROSS", "OTHER", "UNKNOWN"),
            "sourceExpression",
            text(),
            "predicate",
            value(text()),
            "guard",
            ref("guard"),
            "evidence",
            array(ref("evidence")),
            "gaps",
            array(text())));
  }

  private static ObjectNode queryGroup(Context context) {
    return closed(
        fields(
            "expression",
            text(),
            "meaning",
            value(text()),
            "guard",
            ref("guard"),
            "evidence",
            array(ref("evidence")),
            "gaps",
            array(text())));
  }

  private static ObjectNode dynamicSqlBranch(Context context) {
    return closed(
        fields(
            "condition",
            text(),
            "effect",
            text(),
            "guard",
            ref("guard"),
            "evidence",
            array(ref("evidence")),
            "gaps",
            array(text())));
  }

  private static ObjectNode argument(Context context) {
    return closed(
        fields(
            "formal",
            value(text()),
            "actualExpression",
            text(),
            "scope",
            ref("executionContext"),
            "guard",
            ref("guard"),
            "evidence",
            array(ref("evidence")),
            "gaps",
            array(text())));
  }

  private static ObjectNode intermediateCall(Context context) {
    return closed(
        fields(
            "caller",
            enumStrings(context.methodKeys()),
            "callee",
            enumStrings(context.calleeKeys()),
            "expression",
            text(),
            "arguments",
            array(ref("argument")),
            "evidence",
            array(ref("evidence"))));
  }

  private static ObjectNode call(Context context) {
    return assertionWith(
        fields(
            "state",
            enumStrings("SUPPORTED", "UNRESOLVED", "NOT_APPLICABLE"),
            "expression",
            value(text()),
            "callKind",
            enumStrings("DIRECT_MAPPER", "INDIRECT_SERVICE", "UNRESOLVED"),
            "calleeCandidates",
            array(enumStrings(context.calleeKeys())),
            "resolvedCallee",
            refSlot(enumStrings(context.calleeKeys())),
            "queryRef",
            refSlot(recordRef(context, List.of("queryResults"))),
            "arguments",
            array(ref("argument")),
            "intermediates",
            array(ref("intermediateCall")),
            "receiver",
            value(ref("valueBinding")),
            "guard",
            ref("guard"),
            "gaps",
            array(text())));
  }

  private static ObjectNode transform(Context context) {
    return assertionWith(
        fields(
            "state",
            enumStrings("SUPPORTED", "UNRESOLVED", "NOT_APPLICABLE"),
            "inputs",
            array(ref("valueBinding")),
            "expression",
            ref("formula"),
            "defaults",
            value(text()),
            "conversions",
            array(ref("conversion")),
            "rounding",
            value(text()),
            "resultBinding",
            value(ref("valueBinding")),
            "overwrittenBy",
            array(recordRef(context, List.of("transforms"))),
            "observationExit",
            value(ref("valueBinding")),
            "guard",
            ref("guard"),
            "gaps",
            array(text())));
  }

  private static ObjectNode branch(Context context) {
    ObjectNode order =
        closed(
            fields(
                "other",
                recordRef(context, List.of("branches")),
                "relation",
                enumStrings("SEQUENCE", "BRANCH_ALTERNATIVE", "ASYNC_SCHEDULES", "LOOP_CARRIED", "UNKNOWN"),
                "guard",
                ref("guard"),
                "iterationBoundary",
                value(text()),
                "evidence",
                array(ref("evidence"))));
    return assertionWith(
        fields(
            "state",
            enumStrings("SUPPORTED", "UNRESOLVED", "NOT_APPLICABLE"),
            "condition",
            value(text()),
            "branchKind",
            enumStrings(
                "TRUE",
                "FALSE",
                "DEFAULT",
                "EMPTY",
                "EARLY_RETURN",
                "EXCEPTION",
                "LOOP_BODY",
                "LOOP_EXIT",
                "OTHER"),
            "ordering",
            array(order),
            "effects",
            array(text()),
            "returnValue",
            value(text()),
            "applicableStage",
            value(text()),
            "guard",
            ref("guard"),
            "gaps",
            array(text())));
  }

  private static ObjectNode algorithmCoverage(Context context) {
    ObjectNode reading =
        closed(
            fields(
                "defaults",
                caseReading(),
                "loops",
                caseReading(),
                "exceptions",
                caseReading(),
                "earlyReturns",
                caseReading()));
    return closed(
        fields(
            "declaredCoverage",
            enumStrings("COMPLETE", "PARTIAL", "UNRESOLVED"),
            "branchRefs",
            array(recordRef(context, List.of("branches"))),
            "unresolvedCases",
            array(text()),
            "reading",
            reading,
            "limitations",
            array(text())));
  }

  private static ObjectNode caseReading() {
    return closed(
        fields(
            "state", enumStrings("READ", "NOT_PRESENT", "UNRESOLVED"), "reason", text(), "evidence", array(ref("evidence"))));
  }

  private static ObjectNode methodResult(Context context) {
    return closed(
        fields(
            "calls", array(ref("call")),
            "transforms", array(ref("transform")),
            "branches", array(ref("branch")),
            "algorithmCoverage", ref("algorithmCoverage")));
  }

  private static ObjectNode formula(Context context) {
    List<JsonNode> operands = new ArrayList<>();
    if (context.kind() != OntologyUseKind.COMPUTATION) {
      operands.add(
          closed(
              fields(
                  "kind", constText("MEASURE"), "ref", recordRef(context, List.of("measures")))));
    }
    if (context.kind() != OntologyUseKind.LOCAL) {
      operands.add(
          closed(
              fields(
                  "kind", constText("QUERY"), "ref", recordRef(context, List.of("queryResults")))));
      operands.add(
          closed(fields("kind", constText("CALL"), "ref", recordRef(context, List.of("calls")))));
      operands.add(
          closed(
              fields(
                  "kind", constText("TRANSFORM"), "ref", recordRef(context, List.of("transforms")))));
    }
    operands.add(closed(fields("kind", constText("BINDING"), "binding", ref("valueBinding"))));
    operands.add(closed(fields("kind", constText("LITERAL"), "expression", text())));
    ObjectNode operand = exclusiveAnyOf(operands.toArray(JsonNode[]::new));
    return closed(
        fields(
            "operator",
            enumStrings(
                "IDENTITY",
                "ADD",
                "SUBTRACT",
                "MULTIPLY",
                "DIVIDE",
                "SUM",
                "COUNT",
                "MIN",
                "MAX",
                "ABS",
                "NEGATE",
                "ROUND",
                "CONVERT",
                "COALESCE",
                "OTHER",
                "UNKNOWN"),
            "operands",
            array(operand),
            "sourceExpression",
            value(text()),
            "explanation",
            text()));
  }

  private static ObjectNode conversion(Context context) {
    return closed(
        fields(
            "fromUnit",
            value(text()),
            "toUnit",
            value(text()),
            "expression",
            text(),
            "guard",
            ref("guard"),
            "evidence",
            array(ref("evidence"))));
  }

  private static ObjectNode measureBody(Context context) {
    return closed(
        fields(
            "businessMeaning",
            text(),
            "quantityKind",
            enumStrings("PHYSICAL_QUANTITY", "MONETARY_AMOUNT", "RECORD_COUNT", "OTHER", "UNKNOWN"),
            "family",
            value(enumStrings(FAMILIES)),
            "role",
            value(enumStrings("baseline", "cumulativeHandled", "currentHandling", "detailHandled", "OTHER")),
            "sourceQueryRef",
            refSlot(recordRef(context, List.of("queryResults"))),
            "callRef",
            refSlot(recordRef(context, List.of("calls"))),
            "callState",
            enumStrings("CONFIRMED_DIRECT", "CONFIRMED_INDIRECT", "CANDIDATE", "UNRESOLVED", "NOT_APPLICABLE"),
            "sourceBinding",
            value(ref("valueBinding")),
            "expression",
            ref("formula"),
            "filters",
            array(ref("queryFilter")),
            "joins",
            array(ref("queryJoin")),
            "distinct",
            value(bool()),
            "grain",
            value(text()),
            "timeScope",
            value(text()),
            "unit",
            value(text()),
            "conversions",
            array(ref("conversion")),
            "nullPolicy",
            value(text()),
            "default",
            value(text()),
            "rounding",
            value(text()),
            "postProcessing",
            value(text()),
            "valueStages",
            array(ref("valueStage")),
            "valueSummary",
            ref("valueSummary"),
            "observationExit",
            value(ref("valueBinding")),
            "gaps",
            array(text())));
  }

  private static ObjectNode valueStage(Context context) {
    return closed(
        fields(
            "binding",
            ref("valueBinding"),
            "executionContext",
            ref("executionContext"),
            "stage",
            enumStrings(
                "INITIALIZE",
                "READ",
                "INPUT",
                "ASSIGN",
                "DEFAULT",
                "CONVERT",
                "ROUND",
                "ACCUMULATE",
                "OVERRIDE",
                "RETURN",
                "OBSERVE",
                "UNKNOWN"),
            "guard",
            ref("guard"),
            "assignment",
            ref("formula"),
            "overwrittenBy",
            array(recordRef(context, List.of("valueStages"))),
            "observationExit",
            value(ref("valueBinding")),
            "evidence",
            array(ref("evidence")),
            "gaps",
            array(text())));
  }

  private static ObjectNode valueSummary(Context context) {
    return closed(
        fields(
            "state",
            enumStrings("COMPLETE", "PARTIAL", "UNRESOLVED"),
            "stageRefs",
            array(recordRef(context, List.of("valueStages"))),
            "summary",
            text(),
            "gaps",
            array(text()),
            "runtimeUnknowns",
            array(text())));
  }

  private static ObjectNode businessMeasure(Context context) {
    return businessMeasure(context, null);
  }

  private static ObjectNode businessMeasure(Context context, String exactFamily) {
    return businessMeasure(context, exactFamily, null);
  }

  private static ObjectNode businessMeasure(
      Context context, String exactFamily, String exactOwnerSlot) {
    List<String> ownerSlots =
        "SOURCE_SELECTION".equals(context.variant())
            ? List.of("SOURCE", "CURRENT")
            : List.of("LEFT", "RIGHT");
    LinkedHashMap<String, JsonNode> body =
        mergeBody(
            measureBody(context),
            "ownerSlot",
            exactOwnerSlot == null ? enumStrings(ownerSlots) : constText(exactOwnerSlot));
    if (exactFamily != null) body.put("family", value(constText(exactFamily)));
    return assertionWith(body);
  }

  private static ObjectNode familyResult(Context context, String family) {
    ObjectNode provided =
        closed(
            fields(
                "state",
                constText("PROVIDED"),
                "measures",
                boundedArray(businessMeasure(context, family), 1, -1),
                "comparisons",
                array(ref("quantityComparison")),
                "gaps",
                array(text())));
    ObjectNode notFound =
        closed(
            fields(
                "state",
                constText("NOT_FOUND"),
                "measures",
                boundedArray(businessMeasure(context, family), 0, 0),
                "comparisons",
                boundedArray(ref("quantityComparison"), 0, 0),
                "gaps",
                boundedArray(text(), 1, -1)));
    ObjectNode unresolved =
        closed(
            fields(
                "state",
                constText("UNRESOLVED"),
                "measures",
                array(businessMeasure(context, family)),
                "comparisons",
                array(ref("quantityComparison")),
                "gaps",
                boundedArray(text(), 1, -1)));
    return exclusiveAnyOf(provided, notFound, unresolved);
  }

  private static ObjectNode quantityComparison(Context context) {
    ObjectNode aspect =
        closed(
            fields(
                "state",
                enumStrings("SAME", "DIFFERENT", "CONDITIONAL", "UNKNOWN"),
                "reason",
                text(),
                "evidence",
                array(ref("evidence"))));
    ObjectNode compatibility =
        closed(
            fields(
                "state",
                enumStrings("COMPATIBLE", "INCOMPATIBLE", "CONDITIONAL", "UNRESOLVED"),
                "objectScope",
                aspect,
                "sourceIdentity",
                aspect,
                "filters",
                aspect,
                "grain",
                aspect,
                "timeScope",
                aspect,
                "unit",
                aspect,
                "quantityKind",
                aspect,
                "valueStage",
                aspect,
                "conditions",
                array(ref("condition")),
                "evidence",
                array(ref("evidence")),
                "gaps",
                array(text())));
    ObjectNode metricDecision =
        closed(
            fields(
                "state",
                enumStrings(
                    "EXISTING_IMPLEMENTATION",
                    "ANALYSIS_PROPOSAL",
                    "NOT_APPLICABLE",
                    "INSUFFICIENT_EVIDENCE"),
                "reason",
                text(),
                "existingFormulaRef",
                refSlot(recordRef(context, List.of("queryResults", "transforms", "metrics"))),
                "conditions",
                array(ref("condition")),
                "boundaries",
                ref("boundaries"),
                "evidence",
                array(ref("evidence")),
                "gaps",
                array(text())));
    return closed(
        fields(
            "baselineRole",
            refSlot(recordRef(context, List.of("measures"))),
            "cumulativeRole",
            refSlot(recordRef(context, List.of("measures"))),
            "compatibility",
            compatibility,
            "difference",
            metricDecision,
            "ratio",
            metricDecision,
            "evidence",
            array(ref("evidence")),
            "gaps",
            array(text())));
  }

  private static ObjectNode boundaries(Context context) {
    ObjectNode rule =
        exclusiveAnyOf(
            closed(
                fields(
                    "state",
                    constText("SOURCE_CONVENTION"),
                    "handling",
                    text(),
                    "reason",
                    nullValue(),
                    "evidence",
                    boundedArray(ref("evidence"), 1, -1))),
            closed(
                fields(
                    "state",
                    constText("ANALYSIS_PROPOSAL"),
                    "handling",
                    text(),
                    "reason",
                    nullValue(),
                    "evidence",
                    array(ref("evidence")))),
            closed(
                fields(
                    "state",
                    constText("UNKNOWN"),
                    "handling",
                    nullValue(),
                    "reason",
                    text(),
                    "evidence",
                    array(ref("evidence")))),
            closed(
                fields(
                    "state",
                    constText("NOT_APPLICABLE"),
                    "handling",
                    nullValue(),
                    "reason",
                    text(),
                    "evidence",
                    array(ref("evidence")))));
    return closed(
        fields(
            "zeroDenominator",
            rule,
            "nullValue",
            rule,
            "negativeDifference",
            rule,
            "excessOverBaseline",
            rule,
            "rounding",
            rule,
            "incomparableUnits",
            rule));
  }

  private static ObjectNode stateEffect(Context context) {
    return stateEffect(context, null);
  }

  private static ObjectNode stateEffect(Context context, String exactOwnerSlot) {
    ObjectNode outcome =
        closed(
            fields(
                "sourceConstant",
                value(text()),
                "businessMeaning",
                value(text()),
                "branchRefs",
                array(recordRef(context, List.of("branches"))),
                "evidence",
                array(ref("evidence"))));
    List<String> ownerSlots =
        "SOURCE_SELECTION".equals(context.variant())
            ? List.of("SOURCE", "CURRENT")
            : List.of("LEFT", "RIGHT");
    return assertionWith(
        fields(
            "ownerSlot",
            exactOwnerSlot == null ? enumStrings(ownerSlots) : constText(exactOwnerSlot),
            "field",
            ref("valueBinding"),
            "writeStage",
            value(text()),
            "algorithmRef",
            refSlot(recordRef(context, List.of("algorithmCoverage"))),
            "branchRefs",
            array(recordRef(context, List.of("branches"))),
            "scope",
            enumStrings("FULL_ALGORITHM", "PARTIAL_RULE", "UNRESOLVED"),
            "default",
            value(text()),
            "outcomes",
            array(outcome),
            "gaps",
            array(text())));
  }

  private static ObjectNode correctionRequests(Context context) {
    return "DEFERRED_TO_DIAGNOSTICS".equals(context.correctionPolicy())
            || context.priorReferences().isEmpty()
        ? boundedArray(nullValue(), 0, 0)
        : array(ref("correctionRequest"));
  }

  private static ObjectNode correctionRequest(Context context) {
    if ("DEFERRED_TO_DIAGNOSTICS".equals(context.correctionPolicy())
        || context.priorReferences().isEmpty()) return impossible();
    List<JsonNode> branches = new ArrayList<>();
    Set<String> branchKeys = new LinkedHashSet<>();
    for (PriorReference prior : context.priorReferences()) {
      addCorrectionBranch(branches, branchKeys, context, prior, "REPORT_ONLY");
      if (!"REPORT_ONLY".equals(context.correctionPolicy())
          && !"entities".equals(prior.reference().category())) {
        addCorrectionBranch(branches, branchKeys, context, prior, "WITHDRAW_RECORD");
        addCorrectionBranch(branches, branchKeys, context, prior, "REPLACE_RECORD");
      }
    }
    // Each branch fixes both an exact prior record and an action; the finite pair is disjoint.
    return anyOf(groupCorrectionBranches(branches));
  }

  private static List<JsonNode> groupCorrectionBranches(List<JsonNode> branches) {
    Map<ObjectNode, List<ObjectNode>> grouped = new LinkedHashMap<>();
    for (JsonNode branch : branches) {
      if (!(branch instanceof ObjectNode correction)) {
        throw new IllegalArgumentException("correction branch must be an object");
      }
      ObjectNode common = correction.deepCopy();
      ObjectNode properties = objectField(common, "properties");
      if (properties == null || properties.remove("targetPriorRef") == null) {
        throw new IllegalArgumentException("correction branch must contain targetPriorRef");
      }
      grouped.computeIfAbsent(common, ignored -> new ArrayList<>()).add(correction);
    }
    List<JsonNode> result = new ArrayList<>();
    for (List<ObjectNode> members : grouped.values()) {
      ObjectNode groupedBranch = members.get(0);
      if (members.size() > 1) {
        ObjectNode properties = objectField(groupedBranch, "properties");
        if (properties == null) {
          throw new IllegalArgumentException("correction branch must contain properties");
        }
        List<JsonNode> targets = new ArrayList<>();
        for (ObjectNode member : members) {
          JsonNode target = member.path("properties").get("targetPriorRef");
          if (target == null) {
            throw new IllegalArgumentException("correction branch must contain targetPriorRef");
          }
          targets.add(target);
        }
        properties.set("targetPriorRef", anyOf(targets));
      }
      result.add(groupedBranch);
    }
    return result;
  }

  private static void addCorrectionBranch(
      List<JsonNode> branches,
      Set<String> branchKeys,
      Context context,
      PriorReference prior,
      String action) {
    String key = prior.reference().taskRef() + "\u0000" + prior.reference().category() + "\u0000"
        + prior.reference().path() + "\u0000" + action;
    if (!branchKeys.add(key)) {
      throw new IllegalArgumentException("duplicate correction branch");
    }
    branches.add(correctionBranch(context, prior, action));
  }

  private static ObjectNode correctionBranch(Context context, PriorReference prior, String action) {
    JsonNode replacement =
        "REPLACE_RECORD".equals(action)
            ? replacementFor(context, prior)
            : nullValue();
    return closed(
        fields(
            "targetPriorRef",
            typedRecordReferenceConstant(prior.reference()),
            "problem",
            text(),
            "suggestedAction",
            constText(action),
            "replacement",
            replacement,
            "evidence",
            boundedArray(ref("evidence"), 1, -1),
            "affectedScope",
            array(ref("scopeRef"))));
  }

  private static JsonNode replacementFor(Context context, PriorReference prior) {
    String category = prior.reference().category();
    return switch (category) {
      case "identities" -> ownedDetailReplacement(context, prior, identityBody(context));
      case "properties" -> ownedDetailReplacement(context, prior, propertyBody(context));
      case "relations" -> ref("relation");
      case "actions" -> ownedDetailReplacement(context, prior, actionBody(context));
      case "rules" -> ownedDetailReplacement(context, prior, ruleBody(context));
      case "processes" -> ownedDetailReplacement(context, prior, processBody(context));
      case "processSteps" -> ref("processStep");
      case "dimensions" -> ownedDetailReplacement(context, prior, dimensionBody(context));
      case "measures" -> measureReplacement(context, prior);
      case "metrics" -> ref("metric");
      case "sourceObservations" -> ref("sourceObservation");
      case "reference" -> ref("reference");
      case "handoff" -> ref("handoff");
      case "linkAssessment" -> ref("linkAssessment");
      case "typeCorrespondences" -> ref("typeCorrespondence");
      case "sourceEffects" -> ref("sourceEffect");
      case "queryResults" -> ref("queryResult");
      case "queryFilters" -> ref("queryFilter");
      case "queryJoins" -> ref("queryJoin");
      case "queryGroups" -> ref("queryGroup");
      case "calls" -> ref("call");
      case "arguments" -> ref("argument");
      case "transforms" -> ref("transform");
      case "branches" -> ref("branch");
      case "algorithmCoverage" -> ref("algorithmCoverage");
      case "quantityComparisons" -> ref("quantityComparison");
      case "valueStages" -> ref("valueStage");
      case "valueSummaries" -> ref("valueSummary");
      case "stateEffects" -> stateEffect(context, requiredOriginalText(prior, "ownerSlot"));
      default -> throw new IllegalArgumentException("unsupported correction category: " + category);
    };
  }

  private static JsonNode ownedDetailReplacement(
      Context context, PriorReference prior, ObjectNode body) {
    if (isLocalOwnedDetail(prior)) return localOwnedReplacement(body, prior);
    if (isFixedDetail(prior)) return fixedOwned(body);
    throw new IllegalArgumentException(
        "prior detail category is not at a LOCAL-owned or fixed-detail path: "
            + prior.reference().path());
  }

  private static JsonNode localOwnedReplacement(ObjectNode body, PriorReference prior) {
    JsonNode owner = prior.original().get("ownerEntityRef");
    if (!(owner instanceof ObjectNode)) {
      throw new IllegalArgumentException(
          "LOCAL-owned prior record has no ownerEntityRef: " + prior.reference().path());
    }
    return assertionWith(
        mergeBody(body, "ownerEntityRef", typedRecordReferenceConstant(recordFrom(owner))));
  }

  private static JsonNode measureReplacement(Context context, PriorReference prior) {
    if (isLocalMeasure(prior)) return localOwnedReplacement(measureBody(context), prior);
    if (isBusinessMeasure(prior)) {
      return businessMeasure(
          context,
          familyFromMeasurePath(prior.reference().path()),
          requiredOriginalText(prior, "ownerSlot"));
    }
    throw new IllegalArgumentException(
        "prior measure is not at a LOCAL or BUSINESS_BINDING measure path: "
            + prior.reference().path());
  }

  private static boolean isLocalOwnedDetail(PriorReference prior) {
    if (prior.kind() != OntologyUseKind.LOCAL) return false;
    List<String> tokens = OntologyRecordRef.pointerTokens(prior.reference().path());
    return tokens.size() == 3
        && "ontology".equals(tokens.get(0))
        && prior.reference().category().equals(tokens.get(1));
  }

  private static boolean isFixedDetail(PriorReference prior) {
    if (prior.kind() != OntologyUseKind.REFERENCE) return false;
    List<String> tokens = OntologyRecordRef.pointerTokens(prior.reference().path());
    return (tokens.size() == 5
            && "comparisons".equals(tokens.get(0))
            && "currentDetails".equals(tokens.get(2))
            && prior.reference().category().equals(tokens.get(3)))
        || (tokens.size() == 5
            && "linkResults".equals(tokens.get(0))
            && ("leftDetails".equals(tokens.get(2)) || "rightDetails".equals(tokens.get(2)))
            && prior.reference().category().equals(tokens.get(3)));
  }

  private static boolean isLocalMeasure(PriorReference prior) {
    List<String> tokens = OntologyRecordRef.pointerTokens(prior.reference().path());
    return prior.kind() == OntologyUseKind.LOCAL
        && tokens.size() == 3
        && "ontology".equals(tokens.get(0))
        && "measures".equals(tokens.get(1));
  }

  private static boolean isBusinessMeasure(PriorReference prior) {
    List<String> tokens = OntologyRecordRef.pointerTokens(prior.reference().path());
    return prior.kind() == OntologyUseKind.BUSINESS_BINDING
        && tokens.size() == 4
        && "quantityFamilies".equals(tokens.get(0))
        && "measures".equals(tokens.get(2));
  }

  private static String familyFromMeasurePath(String path) {
    List<String> tokens = OntologyRecordRef.pointerTokens(path);
    if (tokens.size() != 4 || !FAMILIES.contains(tokens.get(1))) {
      throw new IllegalArgumentException("business measure has an invalid family path: " + path);
    }
    return tokens.get(1);
  }

  private static String requiredOriginalText(PriorReference prior, String field) {
    JsonNode value = prior.original().get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw new IllegalArgumentException(
          "prior record has no fixed " + field + ": " + prior.reference().path());
    }
    return value.textValue();
  }

  private static ObjectNode recordRef(Context context, List<String> categories) {
    if (categories.size() == 1) return ref(recordRefDefinitionName(categories.get(0)));
    List<JsonNode> alternatives = new ArrayList<>();
    for (String category : categories) alternatives.add(ref(recordRefDefinitionName(category)));
    // Each referenced closed definition fixes a distinct record category.
    return anyOf(alternatives);
  }

  private static ObjectNode recordRefDefinition(Context context, String category) {
    List<JsonNode> alternatives = new ArrayList<>();
    alternatives.add(
        closed(
            fields(
                "taskRef",
                constText(context.taskRef()),
                "category",
                constText(category),
                "path",
                currentRecordPath(context, category))));
    for (OntologyRecordRef reference : context.operationalReferences()) {
      if (category.equals(reference.category()) && !context.taskRef().equals(reference.taskRef())) {
        alternatives.add(typedRecordReferenceConstant(reference));
      }
    }
    return alternatives.size() == 1
        ? (ObjectNode) alternatives.get(0)
        : exclusiveAnyOf(alternatives.toArray(JsonNode[]::new));
  }

  private static ObjectNode currentRecordPath(Context context, String category) {
    String index = "(?:0|[1-9][0-9]*)";
    List<JsonNode> alternatives = new ArrayList<>();
    switch (category) {
      case "entities" -> alternatives.add(pathPattern("/ontology/entities/" + index));
      case "identities", "properties", "actions", "rules", "processes", "dimensions" -> {
        alternatives.add(pathPattern("/ontology/" + category + "/" + index));
        if (context.referenceV2()) addMapPaths(alternatives, "/entityDetails/", context.entityKeys(), "/" + category + "/" + index);
        if (!context.referenceV2()) {
          addDetailPaths(alternatives, context.comparisonKeys(), "comparisons", "currentDetails", category, index);
          addMapPaths(alternatives, "/linkResults/", context.pairKeys(),
              "/(?:leftDetails|rightDetails)/" + category + "/" + index);
        }
      }
      case "relations" -> {
        alternatives.add(pathPattern("/ontology/relations/" + index));
        if (context.referenceV2()) addMapPaths(alternatives, "/comparisons/", context.comparisonKeys(), "/bindings/" + index + "/relation");
        if (context.referenceV2()) addMapPaths(alternatives, "/linkResults/", context.pairKeys(), "/bindings/" + index + "/relation");
      }
      case "processSteps" -> {
        alternatives.add(pathPattern("/ontology/processes/" + index + "/steps/" + index));
        if (context.referenceV2()) addMapPaths(alternatives, "/entityDetails/", context.entityKeys(), "/processes/" + index + "/steps/" + index);
        if (!context.referenceV2()) {
          addProcessStepPaths(alternatives, context.comparisonKeys(), "comparisons", "currentDetails", index);
          addMapPaths(alternatives, "/linkResults/", context.pairKeys(),
              "/(?:leftDetails|rightDetails)/processes/" + index + "/steps/" + index);
        }
      }
      case "measures" -> {
        if (!context.bindingV2()) alternatives.add(pathPattern("/ontology/measures/" + index));
        if (context.bindingV2()) addMapPaths(alternatives, "/bindingResults/", context.bindingKeys(),
            "/quantityFamilies/" + keyAlternatives(FAMILIES) + "/measures/" + index);
        else alternatives.add(pathPattern("/quantityFamilies/" + keyAlternatives(FAMILIES) + "/measures/" + index));
      }
      case "metrics" -> alternatives.add(pathPattern("/ontology/metrics/" + index));
      case "sourceObservations" ->
          addMapPaths(alternatives, "/sourceObservations/", context.selectionKeys());
      case "reference", "handoff" -> {
        addMapPaths(alternatives, "/comparisons/", context.comparisonKeys(),
            context.referenceV2() ? "/bindings/" + index + "/" + category : "/" + category);
      }
      case "linkAssessment" -> {
        addMapPaths(alternatives, "/linkResults/", context.pairKeys(),
            context.referenceV2() ? "/bindings/" + index + "/linkAssessment" : "/linkAssessment");
      }
      case "typeCorrespondences" ->
          addMapPaths(alternatives, "/typeCorrespondences/", context.definitionKeys());
      case "sourceEffects" -> {
        addMapPaths(alternatives, "/comparisons/", context.comparisonKeys(),
            context.referenceV2() ? "/bindings/" + index + "/sourceEffects/" + index : "/sourceEffects/" + index);
      }
      case "queryResults" -> addMapPaths(alternatives, "/queryResults/", context.queryKeys());
      case "queryFilters" ->
          addMapPaths(alternatives, "/queryResults/", context.queryKeys(), "/filters/" + index);
      case "queryJoins" ->
          addMapPaths(alternatives, "/queryResults/", context.queryKeys(), "/joins/" + index);
      case "queryGroups" ->
          addMapPaths(alternatives, "/queryResults/", context.queryKeys(), "/groupBy/" + index);
      case "calls" ->
          addMapPaths(alternatives, "/methodResults/", context.methodKeys(), "/calls/" + index);
      case "arguments" ->
          addMapPaths(
              alternatives,
              "/methodResults/",
              context.methodKeys(),
              "/calls/" + index + "/arguments/" + index);
      case "transforms" ->
          addMapPaths(alternatives, "/methodResults/", context.methodKeys(), "/transforms/" + index);
      case "branches" ->
          addMapPaths(alternatives, "/methodResults/", context.methodKeys(), "/branches/" + index);
      case "algorithmCoverage" ->
          addMapPaths(alternatives, "/methodResults/", context.methodKeys(), "/algorithmCoverage");
      case "quantityComparisons" -> {
          if (context.bindingV2()) addMapPaths(alternatives, "/bindingResults/", context.bindingKeys(),
              "/quantityFamilies/" + keyAlternatives(FAMILIES) + "/comparisons/" + index);
          else alternatives.add(
              pathPattern(
                  "/quantityFamilies/"
                      + keyAlternatives(FAMILIES)
                      + "/comparisons/"
                      + index));
      }
      case "valueStages" -> {
        if (!context.bindingV2()) alternatives.add(pathPattern("/ontology/measures/" + index + "/valueStages/" + index));
        if (context.bindingV2()) addMapPaths(alternatives, "/bindingResults/", context.bindingKeys(),
            "/quantityFamilies/" + keyAlternatives(FAMILIES) + "/measures/" + index + "/valueStages/" + index);
        else alternatives.add(pathPattern("/quantityFamilies/" + keyAlternatives(FAMILIES) + "/measures/" + index + "/valueStages/" + index));
      }
      case "valueSummaries" -> {
        if (!context.bindingV2()) alternatives.add(pathPattern("/ontology/measures/" + index + "/valueSummary"));
        if (context.bindingV2()) addMapPaths(alternatives, "/bindingResults/", context.bindingKeys(),
            "/quantityFamilies/" + keyAlternatives(FAMILIES) + "/measures/" + index + "/valueSummary");
        else alternatives.add(pathPattern("/quantityFamilies/" + keyAlternatives(FAMILIES) + "/measures/" + index + "/valueSummary"));
      }
      case "stateEffects" -> {
        if (context.bindingV2()) addMapPaths(alternatives, "/bindingResults/", context.bindingKeys(), "/stateEffects/" + index);
        else alternatives.add(pathPattern("/stateEffects/" + index));
      }
      default -> throw new IllegalArgumentException("unsupported record category: " + category);
    }
    return alternatives.isEmpty()
        ? impossible()
        : alternatives.size() == 1
            ? (ObjectNode) alternatives.get(0)
            // These originate from distinct anchored JSON-pointer roots, not arbitrary regexes.
            : anchoredPathAnyOf(alternatives);
  }

  private static void addDetailPaths(
      List<JsonNode> paths,
      List<String> keys,
      String root,
      String details,
      String category,
      String index) {
    addMapPaths(paths, "/" + root + "/", keys, "/" + details + "/" + category + "/" + index);
  }

  private static void addProcessStepPaths(
      List<JsonNode> paths, List<String> keys, String root, String details, String index) {
    addMapPaths(
        paths,
        "/" + root + "/",
        keys,
        "/" + details + "/processes/" + index + "/steps/" + index);
  }

  private static void addMapPaths(List<JsonNode> paths, String prefix, List<String> keys) {
    addMapPaths(paths, prefix, keys, "");
  }

  private static void addMapPaths(
      List<JsonNode> paths, String prefix, List<String> keys, String suffix) {
    if (!keys.isEmpty()) paths.add(pathPattern(prefix + keyAlternatives(keys) + suffix));
  }

  private static ObjectNode pathPattern(String expression) {
    return JSON.objectNode().put("type", "string").put("pattern", "^" + expression + "$");
  }

  private static String keyAlternatives(List<String> keys) {
    List<String> escaped = new ArrayList<>();
    for (String key : keys) escaped.add(regexEscape(pointerEscape(key)));
    return "(?:" + String.join("|", escaped) + ")";
  }

  private static String pointerEscape(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static String regexEscape(String value) {
    StringBuilder result = new StringBuilder();
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      if ("\\.^$|?*+()[]{}".indexOf(character) >= 0) result.append('\\');
      result.append(character);
    }
    return result.toString();
  }

  private static String recordRefDefinitionName(String category) {
    return "recordRef-" + category;
  }

  private static ObjectNode assertionWith(LinkedHashMap<String, JsonNode> fields) {
    LinkedHashMap<String, JsonNode> all = assertionFields();
    all.putAll(fields);
    return closed(all);
  }

  private static LinkedHashMap<String, JsonNode> assertionFields() {
    return fields(
        "nature",
        enumStrings("SOURCE_IMPLEMENTATION", "BUSINESS_INTERPRETATION", "ANALYSIS_PROPOSAL"),
        "conditions",
        array(ref("condition")),
        "evidence",
        array(ref("evidence")),
        "limitations",
        array(text()));
  }

  private static LinkedHashMap<String, JsonNode> bodyFields(ObjectNode body) {
    LinkedHashMap<String, JsonNode> result = new LinkedHashMap<>();
    ObjectNode properties = (ObjectNode) body.path("properties");
    properties.fields().forEachRemaining(entry -> result.put(entry.getKey(), entry.getValue().deepCopy()));
    return result;
  }

  private static LinkedHashMap<String, JsonNode> mergeBody(
      ObjectNode body, String name, JsonNode field) {
    LinkedHashMap<String, JsonNode> result = bodyFields(body);
    result.put(name, field);
    return result;
  }

  private static ObjectNode closed(LinkedHashMap<String, JsonNode> values) {
    for (JsonNode value : values.values()) {
      if (isImpossible(value)) return impossible();
    }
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
    if ((pairs.length & 1) != 0) throw new IllegalArgumentException("schema fields must be pairs");
    LinkedHashMap<String, JsonNode> result = new LinkedHashMap<>();
    for (int index = 0; index < pairs.length; index += 2) {
      String name = (String) pairs[index];
      JsonNode value = (JsonNode) pairs[index + 1];
      if (result.put(name, value) != null) throw new IllegalArgumentException("duplicate schema field: " + name);
    }
    return result;
  }

  private static ObjectNode fixedMap(List<String> keys, JsonNode value) {
    LinkedHashMap<String, JsonNode> fields = new LinkedHashMap<>();
    for (String key : keys) fields.put(key, value.deepCopy());
    return closed(fields);
  }

  private static ObjectNode ref(String name) {
    return JSON.objectNode().put("$ref", "#/$defs/" + name);
  }

  private static ObjectNode text() {
    return JSON.objectNode().put("type", "string").put("minLength", 1);
  }

  private static ObjectNode string() {
    return JSON.objectNode().put("type", "string");
  }

  private static ObjectNode bool() {
    return JSON.objectNode().put("type", "boolean");
  }

  private static ObjectNode nonNegativeInteger() {
    return JSON.objectNode().put("type", "integer").put("minimum", 0);
  }

  private static ObjectNode canonicalPointer() {
    return JSON.objectNode()
        .put("type", "string")
        .put("minLength", 1)
        .put("pattern", "^/(?:[^~/]|~[01])*(?:/(?:[^~/]|~[01])*)*$");
  }

  private static ObjectNode constText(String value) {
    return JSON.objectNode().put("type", "string").put("const", value);
  }

  private static ObjectNode typedRecordReferenceConstant(OntologyRecordRef reference) {
    return closed(
        fields(
            "taskRef", constText(reference.taskRef()),
            "category", constText(reference.category()),
            "path", constText(reference.path())));
  }

  private static ObjectNode nullValue() {
    return JSON.objectNode().put("type", "null");
  }

  private static ObjectNode enumStrings(List<String> values) {
    return enumStrings(values.toArray(String[]::new));
  }

  private static ObjectNode enumStrings(String... values) {
    if (values.length == 0) return impossible();
    ObjectNode result = JSON.objectNode();
    result.put("type", "string");
    ArrayNode allowed = result.putArray("enum");
    for (String value : values) allowed.add(value);
    return result;
  }

  private static ObjectNode array(JsonNode items) {
    return boundedArray(items, 0, -1);
  }

  private static ObjectNode boundedArray(JsonNode items, int minItems, int maxItems) {
    if (isImpossible(items)) {
      if (minItems > 0) return impossible();
      ObjectNode emptyOnly = JSON.objectNode();
      emptyOnly.put("type", "array");
      emptyOnly.set("items", nullValue());
      emptyOnly.put("maxItems", 0);
      return emptyOnly;
    }
    ObjectNode result = JSON.objectNode();
    result.put("type", "array");
    result.set("items", items.deepCopy());
    if (minItems > 0) result.put("minItems", minItems);
    if (maxItems >= 0) result.put("maxItems", maxItems);
    return result;
  }

  private static ObjectNode exclusiveAnyOf(JsonNode... members) {
    List<JsonNode> viable = new ArrayList<>();
    for (JsonNode member : members) {
      if (!isImpossible(member)) viable.add(member);
    }
    if (viable.isEmpty()) return impossible();
    for (int left = 0; left < viable.size(); left++) {
      for (int right = left + 1; right < viable.size(); right++) {
        if (!closedObjectTagsAreDisjoint(viable.get(left), viable.get(right))) {
          throw new IllegalArgumentException("unproven anyOf alternatives in finite use schema");
        }
      }
    }
    return anyOf(viable);
  }

  private static ObjectNode anyOf(List<JsonNode> members) {
    ObjectNode result = JSON.objectNode();
    ArrayNode alternatives = result.putArray("anyOf");
    for (JsonNode member : members) alternatives.add(member.deepCopy());
    return result;
  }

  private static boolean closedObjectTagsAreDisjoint(JsonNode left, JsonNode right) {
    if (!(left instanceof ObjectNode leftObject) || !(right instanceof ObjectNode rightObject)) {
      return false;
    }
    ObjectNode leftProperties = leftObject.has("properties") && leftObject.path("properties").isObject()
        ? (ObjectNode) leftObject.path("properties") : null;
    ObjectNode rightProperties = rightObject.has("properties") && rightObject.path("properties").isObject()
        ? (ObjectNode) rightObject.path("properties") : null;
    if (leftProperties == null || rightProperties == null) return false;
    for (String tag : List.of("state", "kind", "category", "taskRef", "path")) {
      String leftValue = textConstant(leftProperties.get(tag));
      String rightValue = textConstant(rightProperties.get(tag));
      if (leftValue != null && rightValue != null && !leftValue.equals(rightValue)) return true;
    }
    return false;
  }

  private static String textConstant(JsonNode schema) {
    if (!(schema instanceof ObjectNode object)
        || !"string".equals(object.path("type").asText())
        || !object.path("const").isTextual()) {
      return null;
    }
    return object.path("const").textValue();
  }

  private static ObjectNode anchoredPathAnyOf(List<JsonNode> members) {
    Set<String> roots = new LinkedHashSet<>();
    for (JsonNode member : members) {
      if (!(member instanceof ObjectNode object) || !object.path("pattern").isTextual()) {
        throw new IllegalArgumentException("record path alternative must be an anchored string pattern");
      }
      String pattern = object.path("pattern").textValue();
      if (!pattern.startsWith("^/") || !pattern.endsWith("$")) {
        throw new IllegalArgumentException("record path alternative must be anchored");
      }
      int end = pattern.indexOf('/', 2);
      String root = end < 0 ? pattern.substring(2, pattern.length() - 1) : pattern.substring(2, end);
      if (root.isBlank() || root.indexOf('(') >= 0 || !roots.add(root)) {
        throw new IllegalArgumentException("record path alternatives are not disjoint anchored routes");
      }
    }
    return anyOf(members);
  }

  private static ObjectNode impossible() {
    return JSON.objectNode().put("$sourceanalysisImpossible", true);
  }

  private static boolean isImpossible(JsonNode schema) {
    return schema instanceof ObjectNode object
        && object.size() == 1
        && object.path("$sourceanalysisImpossible").asBoolean(false);
  }

  /**
   * Finishes the fixed DSL output for the Provider. It visits only schema-bearing slots and never
   * walks const or enum data as if those values were schemas.
   */
  private static ObjectNode finalizeProviderSchema(ObjectNode schema, Context context) {
    ObjectNode definitions = requiredDefinitions(schema);
    Map<String, JsonNode> normalizedDefinitions = new HashMap<>();
    Set<String> visitingDefinitions = new LinkedHashSet<>();
    List<String> definitionNames = fieldNames(definitions);
    for (String name : definitionNames) {
      normalizeDefinition(name, definitions, normalizedDefinitions, visitingDefinitions);
    }
    JsonNode normalizedRoot =
        normalizeSchema(schema, definitions, normalizedDefinitions, visitingDefinitions, true);
    if (isImpossible(normalizedRoot) || normalizedRoot != schema) {
      throw new IllegalArgumentException("ontology use root schema is impossible");
    }
    if ("REPORT_ONLY".equals(context.correctionPolicy())
        || "DEFERRED_TO_DIAGNOSTICS".equals(context.correctionPolicy())) {
      compactFiniteTypedReferencePaths(schema);
    }
    retainReachableDefinitions(schema);
    internRepeatedInlineSubtrees(schema);
    retainReachableDefinitions(schema);
    requireProviderCompatible(schema);
    return schema;
  }

  /** Combines only exact finite references with the same task and category. */
  private static void compactFiniteTypedReferencePaths(ObjectNode schema) {
    ObjectNode definitions = requiredDefinitions(schema);
    for (String name : fieldNames(definitions)) {
      compactFiniteTypedReferencePathsInSchema((ObjectNode) definitions.get(name), definitions);
    }
    compactFiniteTypedReferencePathsInSchema(schema, definitions);
  }

  private static void compactFiniteTypedReferencePathsInSchema(
      ObjectNode schema, ObjectNode definitions) {
    if (schema.has("$ref")) return;
    ObjectNode properties = objectField(schema, "properties");
    if (properties != null) {
      for (JsonNode property : properties) {
        compactFiniteTypedReferencePathsInSchema((ObjectNode) property, definitions);
      }
    }
    JsonNode items = schema.get("items");
    if (items != null) {
      compactFiniteTypedReferencePathsInSchema((ObjectNode) items, definitions);
    }
    ArrayNode alternatives = arrayField(schema, "anyOf");
    if (alternatives == null) return;
    for (JsonNode alternative : alternatives) {
      compactFiniteTypedReferencePathsInSchema((ObjectNode) alternative, definitions);
    }

    Map<List<String>, List<Integer>> matching = new LinkedHashMap<>();
    for (int index = 0; index < alternatives.size(); index++) {
      TypedReferenceConstant reference =
          exactTypedReferenceConstant(alternatives.get(index), definitions);
      if (reference != null) {
        matching
            .computeIfAbsent(List.of(reference.taskRef(), reference.category()), ignored -> new ArrayList<>())
            .add(index);
      }
    }
    Map<Integer, JsonNode> replacements = new HashMap<>();
    Set<Integer> skipped = new LinkedHashSet<>();
    for (List<Integer> indices : matching.values()) {
      if (indices.size() < 2) continue;
      TypedReferenceConstant first =
          exactTypedReferenceConstant(alternatives.get(indices.get(0)), definitions);
      LinkedHashSet<String> paths = new LinkedHashSet<>();
      for (int index : indices) {
        paths.add(exactTypedReferenceConstant(alternatives.get(index), definitions).path());
      }
      replacements.put(
          indices.get(0),
          closed(
              fields(
                  "taskRef", constText(first.taskRef()),
                  "category", constText(first.category()),
                  "path", enumStrings(new ArrayList<>(paths)))));
      skipped.addAll(indices.subList(1, indices.size()));
    }
    if (replacements.isEmpty()) return;
    ArrayNode compacted = JSON.arrayNode();
    for (int index = 0; index < alternatives.size(); index++) {
      if (!skipped.contains(index)) {
        compacted.add(replacements.getOrDefault(index, alternatives.get(index)));
      }
    }
    schema.set("anyOf", compacted);
  }

  private record TypedReferenceConstant(String taskRef, String category, String path) {}

  private static TypedReferenceConstant exactTypedReferenceConstant(
      JsonNode schema, ObjectNode definitions) {
    ObjectNode object = resolveStandaloneSchema(schema, definitions);
    if (object == null
        || object.size() != 4
        || !"object".equals(object.path("type").asText())
        || !JSON.booleanNode(false).equals(object.get("additionalProperties"))) {
      return null;
    }
    ObjectNode properties = objectField(object, "properties");
    ArrayNode required = arrayField(object, "required");
    if (properties == null
        || properties.size() != 3
        || required == null
        || required.size() != 3
        || !requiredPropertyNames(object).equals(Set.of("taskRef", "category", "path"))) {
      return null;
    }
    String taskRef = exactTextConstant(properties.get("taskRef"), definitions);
    String category = exactTextConstant(properties.get("category"), definitions);
    String path = exactTextConstant(properties.get("path"), definitions);
    return taskRef == null || category == null || path == null
        ? null
        : new TypedReferenceConstant(taskRef, category, path);
  }

  private static String exactTextConstant(JsonNode schema, ObjectNode definitions) {
    ObjectNode object = resolveStandaloneSchema(schema, definitions);
    return object != null
            && object.size() == 2
            && "string".equals(object.path("type").asText())
            && object.path("const").isTextual()
        ? object.path("const").textValue()
        : null;
  }

  private static ObjectNode resolveStandaloneSchema(JsonNode schema, ObjectNode definitions) {
    if (!(schema instanceof ObjectNode object)) return null;
    Set<String> seen = new LinkedHashSet<>();
    while (object.has("$ref")) {
      String name = localDefinitionName(object);
      if (!seen.add(name) || !(definitions.get(name) instanceof ObjectNode resolved)) return null;
      object = resolved;
    }
    return object;
  }

  /** Static outbound gate used again by request preparation before any Provider can start. */
  static void requireProviderCompatible(JsonNode schema) {
    if (!(schema instanceof ObjectNode root)) {
      throw new IllegalArgumentException("ontology use schema must be an object");
    }
    ObjectNode definitions = requiredDefinitions(root);
    requireFiniteReferenceGraph(definitions);
    validateProviderSchema(root, definitions, true);
  }

  private static JsonNode normalizeDefinition(
      String name,
      ObjectNode definitions,
      Map<String, JsonNode> normalized,
      Set<String> visiting) {
    JsonNode existing = normalized.get(name);
    if (existing != null) return existing;
    JsonNode raw = definitions.get(name);
    if (!(raw instanceof ObjectNode definition)) {
      throw new IllegalArgumentException("definition must be an object: " + name);
    }
    if (!visiting.add(name)) {
      throw new IllegalArgumentException("cyclic local schema reference: " + name);
    }
    JsonNode result = normalizeSchema(definition, definitions, normalized, visiting, false);
    visiting.remove(name);
    normalized.put(name, result);
    definitions.set(name, result);
    return result;
  }

  private static JsonNode normalizeSchema(
      JsonNode schema,
      ObjectNode definitions,
      Map<String, JsonNode> normalizedDefinitions,
      Set<String> visitingDefinitions,
      boolean root) {
    if (!(schema instanceof ObjectNode object)) {
      throw new IllegalArgumentException("schema slot must contain an object");
    }
    if (isImpossible(object)) return object;
    if (object.has("oneOf") || object.has("not")) {
      throw new IllegalArgumentException("unsupported Provider schema keyword");
    }
    if (object.has("$ref")) {
      String name = localDefinitionName(object);
      return isImpossible(
              normalizeDefinition(name, definitions, normalizedDefinitions, visitingDefinitions))
          ? impossible()
          : object;
    }
    if (!root && object.has("$defs")) {
      throw new IllegalArgumentException("nested schema definitions are unsupported");
    }

    ObjectNode properties = objectField(object, "properties");
    if (properties != null) {
      Set<String> required = requiredPropertyNames(object);
      for (String name : fieldNames(properties)) {
        JsonNode normalized =
            normalizeSchema(
                properties.get(name), definitions, normalizedDefinitions, visitingDefinitions, false);
        if (isImpossible(normalized) && required.contains(name)) return impossible();
        properties.set(name, normalized);
      }
    }
    JsonNode items = object.get("items");
    if (items != null) {
      JsonNode normalized =
          normalizeSchema(items, definitions, normalizedDefinitions, visitingDefinitions, false);
      if (isImpossible(normalized)) {
        if (object.path("minItems").asInt(0) > 0) return impossible();
        object.set("items", nullValue());
        object.remove("minItems");
        object.put("maxItems", 0);
      } else {
        object.set("items", normalized);
      }
    }
    ArrayNode alternatives = arrayField(object, "anyOf");
    if (alternatives != null) {
      List<JsonNode> viable = new ArrayList<>();
      for (JsonNode alternative : alternatives) {
        JsonNode normalized =
            normalizeSchema(alternative, definitions, normalizedDefinitions, visitingDefinitions, false);
        if (!isImpossible(normalized)) viable.add(normalized);
      }
      if (viable.isEmpty()) return impossible();
      if (viable.size() == 1) {
        if (object.size() != 1) {
          throw new IllegalArgumentException("single anyOf alternative has unsupported siblings");
        }
        return viable.get(0).deepCopy();
      }
      alternatives.removeAll();
      viable.forEach(alternatives::add);
    }
    return object;
  }

  private static void retainReachableDefinitions(ObjectNode schema) {
    ObjectNode definitions = requiredDefinitions(schema);
    Set<String> reachable = new LinkedHashSet<>();
    List<String> pending = new ArrayList<>();
    collectLocalDefinitionReferences(schema, pending, false);
    for (int index = 0; index < pending.size(); index++) {
      String name = pending.get(index);
      if (!reachable.add(name)) continue;
      JsonNode definition = definitions.get(name);
      if (!(definition instanceof ObjectNode)) {
        throw new IllegalArgumentException("missing local schema definition: " + name);
      }
      collectLocalDefinitionReferences(definition, pending, false);
    }
    ObjectNode retained = JSON.objectNode();
    for (String name : fieldNames(definitions)) {
      if (reachable.contains(name)) retained.set(name, definitions.get(name));
    }
    schema.set("$defs", retained);
  }

  private static void collectLocalDefinitionReferences(
      JsonNode schema, List<String> target, boolean includeDefinitions) {
    if (!(schema instanceof ObjectNode object)) {
      throw new IllegalArgumentException("schema slot must contain an object");
    }
    if (object.has("$ref")) {
      target.add(localDefinitionName(object));
      return;
    }
    ObjectNode properties = objectField(object, "properties");
    if (properties != null) {
      for (JsonNode child : properties) {
        collectLocalDefinitionReferences(child, target, false);
      }
    }
    JsonNode items = object.get("items");
    if (items != null) collectLocalDefinitionReferences(items, target, false);
    ArrayNode alternatives = arrayField(object, "anyOf");
    if (alternatives != null) {
      for (JsonNode alternative : alternatives) {
        collectLocalDefinitionReferences(alternative, target, false);
      }
    }
    if (includeDefinitions) {
      ObjectNode definitions = requiredDefinitions(object);
      for (JsonNode definition : definitions) {
        collectLocalDefinitionReferences(definition, target, false);
      }
    }
  }

  private static void internRepeatedInlineSubtrees(ObjectNode schema) {
    ObjectNode definitions = requiredDefinitions(schema);
    Map<JsonNode, Integer> counts = new HashMap<>();
    collectInlineSubtrees(schema, counts, true);
    List<JsonNode> repeated = new ArrayList<>();
    for (Map.Entry<JsonNode, Integer> entry : counts.entrySet()) {
      if (entry.getValue() > 1 && entry.getKey().toString().length() > 48) {
        repeated.add(entry.getKey());
      }
    }
    repeated.sort(Comparator.comparing(JsonNode::toString));
    Map<JsonNode, String> interned = new HashMap<>();
    int ordinal = 1;
    for (JsonNode leaf : repeated) {
      String name = "provider-inline-" + ordinal++;
      definitions.set(name, leaf.deepCopy());
      interned.put(leaf, name);
    }
    if (interned.isEmpty()) return;
    replaceInlineSubtrees(schema, interned, true);
  }

  private static void collectInlineSubtrees(
      ObjectNode schema, Map<JsonNode, Integer> counts, boolean includeDefinitions) {
    ObjectNode properties = objectField(schema, "properties");
    if (properties != null) {
      for (String name : fieldNames(properties)) {
        if (includeDefinitions && rootIdentityProperty(name)) continue;
        collectInlineSubtree(properties.get(name), counts);
      }
    }
    JsonNode items = schema.get("items");
    if (items != null) collectInlineSubtree(items, counts);
    ArrayNode alternatives = arrayField(schema, "anyOf");
    if (alternatives != null) {
      for (JsonNode alternative : alternatives) collectInlineSubtree(alternative, counts);
    }
    if (includeDefinitions) {
      ObjectNode definitions = requiredDefinitions(schema);
      for (JsonNode definition : definitions) {
        if (!(definition instanceof ObjectNode object)) {
          throw new IllegalArgumentException("definition must be an object");
        }
        collectInlineSubtrees(object, counts, false);
      }
    }
  }

  private static void collectInlineSubtree(JsonNode candidate, Map<JsonNode, Integer> counts) {
    if (!(candidate instanceof ObjectNode object)) {
      throw new IllegalArgumentException("schema slot must contain an object");
    }
    if (isInternableSchemaSubtree(object)) {
      counts.merge(object.deepCopy(), 1, Integer::sum);
    }
    if (!object.has("$ref")) collectInlineSubtrees(object, counts, false);
  }

  private static void replaceInlineSubtrees(
      ObjectNode schema, Map<JsonNode, String> interned, boolean includeDefinitions) {
    ObjectNode properties = objectField(schema, "properties");
    if (properties != null) {
      for (String name : fieldNames(properties)) {
        if (includeDefinitions && rootIdentityProperty(name)) continue;
        properties.set(name, replaceInlineSubtree(properties.get(name), interned));
      }
    }
    JsonNode items = schema.get("items");
    if (items != null) schema.set("items", replaceInlineSubtree(items, interned));
    ArrayNode alternatives = arrayField(schema, "anyOf");
    if (alternatives != null) {
      for (int index = 0; index < alternatives.size(); index++) {
        alternatives.set(index, replaceInlineSubtree(alternatives.get(index), interned));
      }
    }
    if (includeDefinitions) {
      ObjectNode definitions = requiredDefinitions(schema);
      List<String> names = fieldNames(definitions);
      for (String name : names) {
        JsonNode definition = definitions.get(name);
        if (!(definition instanceof ObjectNode object)) {
          throw new IllegalArgumentException("definition must be an object");
        }
        replaceInlineSubtrees(object, interned, false);
      }
    }
  }

  private static JsonNode replaceInlineSubtree(JsonNode candidate, Map<JsonNode, String> interned) {
    if (!(candidate instanceof ObjectNode object)) {
      throw new IllegalArgumentException("schema slot must contain an object");
    }
    String name = interned.get(object);
    if (name != null) return ref(name);
    if (!object.has("$ref")) replaceInlineSubtrees(object, interned, false);
    return object;
  }

  private static boolean isInternableSchemaSubtree(ObjectNode schema) {
    return !isImpossible(schema)
        && !schema.has("$ref")
        && !schema.has("$defs")
        && !schema.has("oneOf")
        && !schema.has("not");
  }

  private static boolean rootIdentityProperty(String name) {
    return "taskRef".equals(name) || "kind".equals(name) || "kindVariant".equals(name);
  }

  private static void validateProviderSchema(
      JsonNode schema, ObjectNode definitions, boolean root) {
    if (!(schema instanceof ObjectNode object)) {
      throw new IllegalArgumentException("schema slot must contain an object");
    }
    if (isImpossible(object) || object.has("oneOf") || object.has("not")) {
      throw new IllegalArgumentException("Provider-incompatible schema shape");
    }
    Set<String> allowed = root ? ROOT_SCHEMA_KEYWORDS : SCHEMA_KEYWORDS;
    for (String keyword : fieldNames(object)) {
      if (!allowed.contains(keyword)) {
        throw new IllegalArgumentException("unsupported Provider schema keyword: " + keyword);
      }
    }
    if (object.has("maxLength")) {
      JsonNode maximum = object.get("maxLength");
      JsonNode minimum = object.get("minLength");
      if (!"string".equals(object.path("type").asText()) || !maximum.isIntegralNumber()
          || !maximum.canConvertToInt() || maximum.intValue() <= 0
          || (minimum != null && (!minimum.isIntegralNumber() || !minimum.canConvertToInt()
              || minimum.intValue() < 0 || minimum.intValue() > maximum.intValue()))) {
        throw new IllegalArgumentException("invalid Provider schema string length bounds");
      }
    }
    if (object.has("$ref")) {
      String name = localDefinitionName(object);
      if (!definitions.has(name)) {
        throw new IllegalArgumentException("unknown local schema definition: " + name);
      }
      return;
    }
    JsonNode constant = object.get("const");
    if (constant != null
        && !((constant.isTextual() && "string".equals(object.path("type").asText()))
            || (constant.isObject() && "object".equals(object.path("type").asText())
                && object.has("properties") && object.has("required")))) {
      throw new IllegalArgumentException("Provider schema constants must match a typed string or closed object");
    }
    JsonNode enumValues = object.get("enum");
    if (enumValues != null) {
      if (!enumValues.isArray() || enumValues.isEmpty()) {
        throw new IllegalArgumentException("Provider schema enum must be nonempty");
      }
      boolean allText = true;
      for (JsonNode value : enumValues) allText &= value.isTextual();
      if (allText && !"string".equals(object.path("type").asText())) {
        throw new IllegalArgumentException("Provider schema text enum must declare string type");
      }
    }
    if ("object".equals(object.path("type").asText())
        && !JSON.booleanNode(false).equals(object.get("additionalProperties"))) {
      throw new IllegalArgumentException("Provider schema object must be closed");
    }
    ObjectNode properties = objectField(object, "properties");
    if (properties != null) {
      for (JsonNode child : properties) validateProviderSchema(child, definitions, false);
    }
    JsonNode items = object.get("items");
    if (items != null) validateProviderSchema(items, definitions, false);
    ArrayNode alternatives = arrayField(object, "anyOf");
    if (alternatives != null) {
      for (JsonNode alternative : alternatives) {
        validateProviderSchema(alternative, definitions, false);
      }
    }
    if (!root && object.has("$defs")) {
      throw new IllegalArgumentException("nested schema definitions are unsupported");
    }
    if (root) {
      for (JsonNode definition : definitions) validateProviderSchema(definition, definitions, false);
    }
  }

  private static void requireFiniteReferenceGraph(ObjectNode definitions) {
    Set<String> complete = new LinkedHashSet<>();
    Set<String> visiting = new LinkedHashSet<>();
    for (String name : fieldNames(definitions)) {
      requireFiniteDefinition(name, definitions, complete, visiting);
    }
  }

  private static void requireFiniteDefinition(
      String name, ObjectNode definitions, Set<String> complete, Set<String> visiting) {
    if (complete.contains(name)) return;
    if (!visiting.add(name)) {
      throw new IllegalArgumentException("cyclic local schema reference: " + name);
    }
    JsonNode definition = definitions.get(name);
    if (!(definition instanceof ObjectNode)) {
      throw new IllegalArgumentException("unknown local schema definition: " + name);
    }
    List<String> references = new ArrayList<>();
    collectLocalDefinitionReferences(definition, references, false);
    for (String reference : references) {
      requireFiniteDefinition(reference, definitions, complete, visiting);
    }
    visiting.remove(name);
    complete.add(name);
  }

  private static ObjectNode requiredDefinitions(ObjectNode schema) {
    JsonNode definitions = schema.get("$defs");
    if (!(definitions instanceof ObjectNode object)) {
      throw new IllegalArgumentException("schema must contain local definitions");
    }
    return object;
  }

  private static ObjectNode objectField(ObjectNode owner, String field) {
    JsonNode value = owner.get(field);
    if (value == null) return null;
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException(field + " schema slot must be an object");
    }
    return object;
  }

  private static ArrayNode arrayField(ObjectNode owner, String field) {
    JsonNode value = owner.get(field);
    if (value == null) return null;
    if (!(value instanceof ArrayNode array)) {
      throw new IllegalArgumentException(field + " schema slot must be an array");
    }
    return array;
  }

  private static Set<String> requiredPropertyNames(ObjectNode schema) {
    ArrayNode required = arrayField(schema, "required");
    if (required == null) return Set.of();
    Set<String> names = new LinkedHashSet<>();
    for (JsonNode value : required) {
      if (!value.isTextual() || !names.add(value.textValue())) {
        throw new IllegalArgumentException("required field names must be distinct text");
      }
    }
    return names;
  }

  private static List<String> fieldNames(ObjectNode object) {
    List<String> names = new ArrayList<>();
    object.fieldNames().forEachRemaining(names::add);
    return names;
  }

  private static String localDefinitionName(ObjectNode reference) {
    if (reference.size() != 1 || !reference.path("$ref").isTextual()) {
      throw new IllegalArgumentException("schema reference must be a standalone local reference");
    }
    String value = reference.path("$ref").textValue();
    String prefix = "#/$defs/";
    if (!value.startsWith(prefix) || value.length() == prefix.length()) {
      throw new IllegalArgumentException("unsupported schema reference: " + value);
    }
    String name = value.substring(prefix.length());
    if (name.indexOf('/') >= 0 || name.indexOf('#') >= 0) {
      throw new IllegalArgumentException("unsupported schema reference: " + value);
    }
    return name;
  }

  private static String schemaId(OntologyUseKind kind) {
    return switch (kind) {
      case LOCAL -> "urn:sourceanalysis:ontology-local-response-v1";
      case REFERENCE -> "urn:sourceanalysis:ontology-reference-response-v1";
      case COMPUTATION -> "urn:sourceanalysis:ontology-computation-response-v1";
      case BUSINESS_BINDING -> "urn:sourceanalysis:ontology-business-binding-response-v1";
    };
  }

  private record PriorReference(
      OntologyRecordRef reference, OntologyUseKind kind, ObjectNode original) {}

  private record PrerequisiteDirectories(
      List<PriorReference> correctionRecords,
      List<OntologyRecordRef> validRecords,
      List<PrerequisiteValidity> validityByTask) {}

  private record PrerequisiteValidity(String taskRef, Set<OntologyRecordRef> validRecords) {}

  private record PendingReadingDirectory(List<OntologyRecordRef> references) {
    static PendingReadingDirectory empty() {
      return new PendingReadingDirectory(List.of());
    }

    boolean contains(OntologyRecordRef reference) {
      return references.contains(reference);
    }
  }

  private record Context(
      OntologyUseKind kind,
      String taskRef,
      boolean referenceV2,
      boolean bindingV2,
      List<String> bindingKeys,
      List<String> sourceRefs,
      List<String> useRefs,
      List<String> selectionKeys,
      String variant,
      String correctionPolicy,
      List<String> entityKeys,
      List<String> definitionKeys,
      List<String> comparisonKeys,
      List<String> pairKeys,
      List<String> writeBindingKeys,
      List<String> queryKeys,
      List<String> methodKeys,
      List<String> calleeKeys,
      List<OntologyRecordRef> operationalReferences,
      List<PriorReference> priorReferences) {
    static Context from(OntologyUseKind kind, String taskRef, ObjectNode input) {
      Objects.requireNonNull(kind, "kind");
      requireText(taskRef, "taskRef");
      Objects.requireNonNull(input, "input");
      ObjectNode task = requireObject(input, "task");
      if (!taskRef.equals(requiredText(task, "taskRef")) || !kind.name().equals(requiredText(task, "kind"))) {
        throw new IllegalArgumentException("input task identity does not match forUseTask arguments");
      }
      String correctionPolicy =
          task.path("correctionPolicy").isMissingNode()
              ? "FULL_REVISION"
              : requiredText(task, "correctionPolicy");
      if (!"FULL_REVISION".equals(correctionPolicy)
          && !"REPORT_ONLY".equals(correctionPolicy)
          && !("DEFERRED_TO_DIAGNOSTICS".equals(correctionPolicy)
              && kind == OntologyUseKind.BUSINESS_BINDING)) {
        throw new IllegalArgumentException("unsupported correctionPolicy: " + correctionPolicy);
      }
      List<String> sourceRefs = keysFromArray(input, "sourceUnits", "unitRef");
      List<String> useRefs = keysFromArray(input, "uses", "useRef");
      requireArray(input, "bodyStore");
      requireArray(input, "necessaryLinks");
      requireArray(input, "technicalGaps");
      String variant = task.path("kindVariant").isMissingNode() ? null : requiredText(task, "kindVariant");
      List<String> selections = kind == OntologyUseKind.LOCAL
          ? keysFromArray(input, "selectionInventory", "selectionKey") : List.of();
      List<String> bindingKeys = kind == OntologyUseKind.BUSINESS_BINDING
          && "ontology-use-input-v2".equals(input.path("schemaVersion").asText())
          ? keysFromObject(input, "availableBindings") : List.of();
      List<String> entities = List.of();
      List<String> definitions = List.of();
      List<String> comparisons = List.of();
      List<String> pairs = List.of();
      List<String> writeBindings = List.of();
      List<String> queries = List.of();
      List<String> methods = List.of();
      List<String> callees = List.of();
      if (kind == OntologyUseKind.REFERENCE) {
        requireVariant(variant);
        entities = keysFromObject(input, "entityCatalog");
        definitions = keysFromObject(input, "definitionPairs");
        if ("SOURCE_SELECTION".equals(variant)) {
          comparisons = keysFromObject(input, "fixedComparisons");
          if (input.has("fixedLinkPairs")) throw new IllegalArgumentException("SOURCE_SELECTION cannot carry fixedLinkPairs");
          writeBindings = keysFromArray(input, "writeBindings", "bindingKey");
        } else {
          pairs = keysFromObject(input, "fixedLinkPairs");
          if (input.has("fixedComparisons") || input.has("writeBindings")) {
            throw new IllegalArgumentException("GENERAL_LINK cannot carry source-selection fields");
          }
        }
      } else if (kind == OntologyUseKind.COMPUTATION) {
        queries = keysFromObject(input, "queryCandidates");
        methods = keysFromObject(input, "methodCandidates");
        callees = keysFromObject(input, "calleeCandidates");
      } else if (kind == OntologyUseKind.BUSINESS_BINDING) {
        requireVariant(variant);
        ObjectNode contextKey = requireObject(input, "contextKey");
        if (!variant.equals(requiredText(contextKey, "kindVariant"))) {
          throw new IllegalArgumentException("BUSINESS_BINDING contextKey kindVariant does not match task");
        }
        requiredText(contextKey, "referenceTask");
        if ("SOURCE_SELECTION".equals(variant)) {
          requiredText(contextKey, "comparisonKey");
          if (contextKey.has("pairKey")) throw new IllegalArgumentException("SOURCE_SELECTION context has pairKey");
          if ("ontology-use-input-v2".equals(input.path("schemaVersion").asText())) {
            fixedBindingSource(contextKey);
          }
        } else {
          requiredText(contextKey, "pairKey");
          if (contextKey.has("comparisonKey")) throw new IllegalArgumentException("GENERAL_LINK context has comparisonKey");
        }
        keysFromObject(input, "entityCatalog");
        requireArray(input, "validReferenceCatalog");
      } else if (variant != null) {
        throw new IllegalArgumentException("LOCAL cannot have a kindVariant");
      }
      PrerequisiteDirectories prerequisiteDirectories =
          OntologyUseWireContract.prerequisiteDirectories(input);
      PendingReadingDirectory pendingReading =
          pendingReadingCandidates(input, kind, variant, prerequisiteDirectories);
      List<PriorReference> priors = prerequisiteDirectories.correctionRecords();
      List<OntologyRecordRef> operational = new ArrayList<>();
      operational.addAll(recordArray(input, "validReferenceCatalog"));
      List<OntologyRecordRef> entityCatalog = recordCatalog(input, "entityCatalog");
      requireEntityReferences(entityCatalog, "entityCatalog");
      operational.addAll(entityCatalog);
      operational.addAll(prerequisiteDirectories.validRecords());
      operational.addAll(pendingReading.references());
      if ("GENERAL_LINK".equals(variant)) {
        ObjectNode fixedLinkPairs = input.path("fixedLinkPairs") instanceof ObjectNode value ? value : null;
        if (fixedLinkPairs != null) {
          for (JsonNode pair : fixedLinkPairs) {
            if (pair instanceof ObjectNode object) {
              addNamedRecord(operational, object, "leftEntity");
              addNamedRecord(operational, object, "rightEntity");
            }
          }
        }
      }
      requireOperationalPrerequisiteAdmission(
          prerequisiteDirectories, pendingReading, taskRef, operational);
      return new Context(
          kind,
          taskRef,
          kind == OntologyUseKind.REFERENCE && Set.of("ontology-use-input-v2", "ontology-use-input-v3", "ontology-use-input-v4").contains(input.path("schemaVersion").asText()),
          kind == OntologyUseKind.BUSINESS_BINDING && "ontology-use-input-v2".equals(input.path("schemaVersion").asText()),
          bindingKeys,
          sourceRefs,
          useRefs,
          selections,
          variant,
          correctionPolicy,
          entities,
          definitions,
          comparisons,
          pairs,
          writeBindings,
          queries,
          methods,
          callees,
          distinctRecords(operational),
          priors);
    }
  }

  private static PrerequisiteDirectories prerequisiteDirectories(ObjectNode input) {
    if (!input.has("taskPrerequisites")) {
      return new PrerequisiteDirectories(List.of(), List.of(), List.of());
    }
    ArrayNode snapshots = requireArray(input, "taskPrerequisites");
    List<PriorReference> corrections = new ArrayList<>();
    List<OntologyRecordRef> valid = new ArrayList<>();
    List<PrerequisiteValidity> validityByTask = new ArrayList<>();
    Set<String> taskRefs = new LinkedHashSet<>();
    for (JsonNode snapshotNode : snapshots) {
      if (!(snapshotNode instanceof ObjectNode snapshot)) {
        throw new IllegalArgumentException("taskPrerequisites entries must be objects");
      }
      requireExactFields(
          snapshot, "taskPrerequisites entry", "taskRef", "kind", "response", "diagnostics", "validReferences");
      String taskRef = requiredText(snapshot, "taskRef");
      if (!taskRefs.add(taskRef)) {
        throw new IllegalArgumentException("duplicate taskPrerequisites taskRef: " + taskRef);
      }
      OntologyUseKind kind;
      try {
        kind = OntologyUseKind.valueOf(requiredText(snapshot, "kind"));
      } catch (IllegalArgumentException exception) {
        throw new IllegalArgumentException("taskPrerequisites has unknown kind", exception);
      }
      ObjectNode response = requireObject(snapshot, "response");
      requireObject(snapshot, "diagnostics");
      ArrayNode references = requireArray(snapshot, "validReferences");
      List<OntologyRecordRef> complete =
          OntologyUsePrerequisites.completeRecordDirectory(taskRef, kind, response);
      Set<OntologyRecordRef> completeSet = new LinkedHashSet<>(complete);
      Set<OntologyRecordRef> exposed = new LinkedHashSet<>();
      for (JsonNode node : references) {
        OntologyRecordRef reference = recordFrom(node);
        if (!taskRef.equals(reference.taskRef())) {
          throw new IllegalArgumentException("prerequisite valid reference belongs to another task");
        }
        if (!exposed.add(reference)) {
          throw new IllegalArgumentException("duplicate prerequisite valid reference: " + reference);
        }
        if (!completeSet.contains(reference)) {
          throw new IllegalArgumentException(
              "prerequisite valid reference is not an actual registered response record: "
                  + reference.path());
        }
        valid.add(reference);
      }
      validityByTask.add(new PrerequisiteValidity(taskRef, Set.copyOf(exposed)));
      for (OntologyRecordRef reference : complete) {
        JsonNode original = response.at(reference.path());
        if (!(original instanceof ObjectNode object)) {
          throw new IllegalArgumentException(
              "registered prerequisite record does not resolve to an object: " + reference.path());
        }
        corrections.add(new PriorReference(reference, kind, object.deepCopy()));
      }
    }
    return new PrerequisiteDirectories(
        List.copyOf(corrections), distinctRecords(valid), List.copyOf(validityByTask));
  }

  private static PendingReadingDirectory pendingReadingCandidates(
      ObjectNode input,
      OntologyUseKind kind,
      String variant,
      PrerequisiteDirectories prerequisites) {
    if (!input.has("pendingReadingCandidates")) return PendingReadingDirectory.empty();
    if (kind != OntologyUseKind.REFERENCE && kind != OntologyUseKind.BUSINESS_BINDING) {
      throw new IllegalArgumentException("pendingReadingCandidates are limited to REFERENCE and BUSINESS_BINDING");
    }
    ArrayNode candidates = requireArray(input, "pendingReadingCandidates");
    Set<OntologyRecordRef> endpoints = pendingEndpoints(input, kind, variant);
    Set<OntologyRecordRef> pending = new LinkedHashSet<>();
    for (JsonNode node : candidates) {
      if (!(node instanceof ObjectNode candidate)) {
        throw new IllegalArgumentException("pendingReadingCandidates entries must be objects");
      }
      requireExactFields(candidate, "pendingReadingCandidates entry", "ref", "state", "diagnosticCodes");
      OntologyRecordRef reference = recordFrom(candidate.get("ref"));
      if (!pending.add(reference)) {
        throw new IllegalArgumentException("duplicate pendingReadingCandidates reference: " + reference);
      }
      if (!"UNVERIFIED_PRIOR_CANDIDATE".equals(requiredText(candidate, "state"))) {
        throw new IllegalArgumentException("pendingReadingCandidates state must be UNVERIFIED_PRIOR_CANDIDATE");
      }
      requireDiagnosticCodes(candidate);
      PriorReference prior = completePrior(prerequisites, reference);
      if (prior == null || prior.kind() != OntologyUseKind.LOCAL) {
        throw new IllegalArgumentException(
            "pending reading reference is not an actual LOCAL prerequisite record: " + reference);
      }
      if (isFormallyValid(prerequisites, reference)) {
        throw new IllegalArgumentException(
            "pending reading reference is already valid in its prerequisite snapshot: " + reference);
      }
      if (!endpoints.contains(reference)) {
        throw new IllegalArgumentException(
            "pending reading reference is not an exact fixed endpoint: " + reference);
      }
      requirePendingReadingRecord(prior, ("ontology-use-input-v2".equals(input.path("schemaVersion").asText())
          || (kind == OntologyUseKind.REFERENCE && Set.of("ontology-use-input-v3", "ontology-use-input-v4").contains(input.path("schemaVersion").asText())))
          && (kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING));
    }
    return new PendingReadingDirectory(distinctRecords(new ArrayList<>(pending)));
  }

  private static Set<OntologyRecordRef> pendingEndpoints(
      ObjectNode input, OntologyUseKind kind, String variant) {
    Set<OntologyRecordRef> result = new LinkedHashSet<>();
    if (kind == OntologyUseKind.REFERENCE && Set.of("ontology-use-input-v2", "ontology-use-input-v3", "ontology-use-input-v4").contains(input.path("schemaVersion").asText())) {
      result.addAll(recordCatalog(input, "entityCatalog"));
      if ("SOURCE_SELECTION".equals(variant)) {
        for (JsonNode node : requireObject(input, "fixedComparisons")) {
          ObjectNode comparison = requireObjectNode(node, "fixedComparisons entry");
          OntologyRecordRef observation = recordFrom(comparison.get("selectedSource"));
          if (!requiredText(comparison, "selectionKey").equals(sourceObservationSelectionKey(observation)))
            throw new IllegalArgumentException("source observation selectionKey mismatch");
          result.add(observation);
        }
      }
      return result;
    }
    if (kind == OntologyUseKind.BUSINESS_BINDING) {
      result.addAll(recordCatalog(input, "entityCatalog"));
      if ("SOURCE_SELECTION".equals(variant)
          && "ontology-use-input-v2".equals(input.path("schemaVersion").asText())) {
        result.add(fixedBindingSource(requireObject(input, "contextKey")));
      }
      return result;
    }
    if ("GENERAL_LINK".equals(variant)) {
      ObjectNode pairs = requireObject(input, "fixedLinkPairs");
      for (JsonNode node : pairs) {
        ObjectNode pair = requireObjectNode(node, "fixedLinkPairs entry");
        result.add(recordFrom(pair.get("leftEntity")));
        result.add(recordFrom(pair.get("rightEntity")));
      }
      return result;
    }
    ObjectNode comparisons = requireObject(input, "fixedComparisons");
    for (JsonNode node : comparisons) {
      ObjectNode comparison = requireObjectNode(node, "fixedComparisons entry");
      result.add(recordFrom(comparison.get("candidateCurrent")));
      result.add(recordFrom(comparison.get("currentContext")));
      OntologyRecordRef selectedSource = recordFrom(comparison.get("selectedSource"));
      if (comparison.has("selectionKey")) {
        String selectionKey = requiredText(comparison, "selectionKey");
        if (!selectionKey.equals(sourceObservationSelectionKey(selectedSource))) {
          throw new IllegalArgumentException(
              "pending source observation does not match fixed comparison selectionKey");
        }
      }
      result.add(selectedSource);
    }
    return result;
  }

  private static ObjectNode requireObjectNode(JsonNode value, String name) {
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException(name + " must be an object");
    }
    return object;
  }

  private static String sourceObservationSelectionKey(OntologyRecordRef reference) {
    if (!"sourceObservations".equals(reference.category())) {
      throw new IllegalArgumentException("selectedSource must be a sourceObservations record reference");
    }
    List<String> tokens = OntologyRecordRef.pointerTokens(reference.path());
    if (tokens.size() != 2 || !"sourceObservations".equals(tokens.get(0))) {
      throw new IllegalArgumentException("selectedSource must name one exact source observation");
    }
    return tokens.get(1);
  }

  private static OntologyRecordRef fixedBindingSource(ObjectNode contextKey) {
    OntologyRecordRef selectedSource = recordFrom(contextKey.get("selectedSource"));
    if (!requiredText(contextKey, "selectionKey").equals(sourceObservationSelectionKey(selectedSource))) {
      throw new IllegalArgumentException("source observation selectionKey mismatch");
    }
    return selectedSource;
  }

  private static void requireDiagnosticCodes(ObjectNode candidate) {
    ArrayNode codes = requireArray(candidate, "diagnosticCodes");
    if (codes.isEmpty()) {
      throw new IllegalArgumentException("pendingReadingCandidates diagnosticCodes must be nonempty");
    }
    Set<String> distinct = new LinkedHashSet<>();
    for (JsonNode code : codes) {
      if (!code.isTextual() || code.textValue().isBlank() || !distinct.add(code.textValue())) {
        throw new IllegalArgumentException(
            "pendingReadingCandidates diagnosticCodes must be distinct nonblank strings");
      }
    }
  }

  private static PriorReference completePrior(
      PrerequisiteDirectories prerequisites, OntologyRecordRef reference) {
    for (PriorReference prior : prerequisites.correctionRecords()) {
      if (prior.reference().equals(reference)) return prior;
    }
    return null;
  }

  private static boolean isFormallyValid(
      PrerequisiteDirectories prerequisites, OntologyRecordRef reference) {
    for (PrerequisiteValidity snapshot : prerequisites.validityByTask()) {
      if (snapshot.taskRef().equals(reference.taskRef())) {
        return snapshot.validRecords().contains(reference);
      }
    }
    return false;
  }

  private static void requirePendingReadingRecord(PriorReference prior, boolean referenceV2) {
    OntologyRecordRef reference = prior.reference();
    if ("entities".equals(reference.category())) {
      String modelingKind = prior.original().path("modelingKind").asText();
      if ((referenceV2 || "CURRENT".equals(prior.original().path("role").asText()))
          && ("BUSINESS_ENTITY".equals(modelingKind) || "SUBTYPE".equals(modelingKind))) {
        return;
      }
      throw new IllegalArgumentException(
          "pending entity must be a concrete CURRENT business entity or subtype: " + reference);
    }
    if ("sourceObservations".equals(reference.category())) return;
    throw new IllegalArgumentException(
        "pending reading reference must be an entity or source observation: " + reference);
  }

  private static void requireOperationalPrerequisiteAdmission(
      PrerequisiteDirectories prerequisites,
      PendingReadingDirectory pendingReading,
      String currentTaskRef,
      List<OntologyRecordRef> operationalReferences) {
    for (OntologyRecordRef reference : operationalReferences) {
      if (currentTaskRef.equals(reference.taskRef())) continue;
      for (PrerequisiteValidity snapshot : prerequisites.validityByTask()) {
        if (!snapshot.taskRef().equals(reference.taskRef())) continue;
        if (!snapshot.validRecords().contains(reference) && !pendingReading.contains(reference)) {
          throw new IllegalArgumentException(
              "operational reference is not valid in its matching prerequisite snapshot: "
                  + reference);
        }
        break;
      }
    }
  }

  private static OntologyRecordRef recordFrom(JsonNode node) {
    if (!(node instanceof ObjectNode object)) {
      throw new IllegalArgumentException("record reference must be an object");
    }
    requireExactFields(object, "record reference", "taskRef", "category", "path");
    return new OntologyRecordRef(
        requiredText(object, "taskRef"), requiredText(object, "category"), requiredText(object, "path"));
  }

  private static List<OntologyRecordRef> recordCatalog(ObjectNode input, String field) {
    JsonNode raw = input.get(field);
    if (!(raw instanceof ObjectNode object)) return List.of();
    List<OntologyRecordRef> result = new ArrayList<>();
    for (JsonNode value : object) result.add(recordFrom(value));
    return List.copyOf(result);
  }

  private static List<OntologyRecordRef> recordArray(ObjectNode input, String field) {
    if (!input.has(field)) return List.of();
    ArrayNode values = requireArray(input, field);
    List<OntologyRecordRef> result = new ArrayList<>();
    Set<OntologyRecordRef> seen = new LinkedHashSet<>();
    for (JsonNode value : values) {
      OntologyRecordRef reference = recordFrom(value);
      if (!seen.add(reference)) {
        throw new IllegalArgumentException("duplicate " + field + " record reference: " + reference);
      }
      result.add(reference);
    }
    return List.copyOf(result);
  }

  private static void addNamedRecord(
      List<OntologyRecordRef> records, ObjectNode owner, String field) {
    if (!owner.has(field)) return;
    OntologyRecordRef reference = recordFrom(owner.get(field));
    if (!"entities".equals(reference.category())) {
      throw new IllegalArgumentException(field + " must be an entity reference");
    }
    records.add(reference);
  }

  private static void requireEntityReferences(List<OntologyRecordRef> references, String field) {
    for (OntologyRecordRef reference : references) {
      if (!"entities".equals(reference.category())) {
        throw new IllegalArgumentException(field + " must contain only entity references");
      }
    }
  }

  private static List<OntologyRecordRef> distinctRecords(List<OntologyRecordRef> records) {
    LinkedHashSet<OntologyRecordRef> distinct = new LinkedHashSet<>(records);
    List<OntologyRecordRef> result = new ArrayList<>(distinct);
    result.sort(
        Comparator.comparing(OntologyRecordRef::taskRef)
            .thenComparing(OntologyRecordRef::category)
            .thenComparing(OntologyRecordRef::path));
    return List.copyOf(result);
  }

  private static void requireExactFields(ObjectNode object, String name, String... names) {
    Set<String> expected = Set.of(names);
    if (object.size() != expected.size()) {
      throw new IllegalArgumentException(name + " must have exactly its declared fields");
    }
    object.fieldNames().forEachRemaining(
        field -> {
          if (!expected.contains(field)) {
            throw new IllegalArgumentException(name + " has an unknown field: " + field);
          }
        });
  }

  private static List<String> keysFromArray(ObjectNode parent, String field, String key) {
    ArrayNode values = requireArray(parent, field);
    LinkedHashSet<String> result = new LinkedHashSet<>();
    for (JsonNode node : values) {
      if (!(node instanceof ObjectNode object)) {
        throw new IllegalArgumentException(field + " entries must be objects");
      }
      String value = requiredText(object, key);
      if (!result.add(value)) throw new IllegalArgumentException("duplicate " + key + " in " + field);
    }
    return sorted(result);
  }

  private static List<String> keysFromObject(ObjectNode parent, String field) {
    ObjectNode object = requireObject(parent, field);
    LinkedHashSet<String> result = new LinkedHashSet<>();
    object.fieldNames().forEachRemaining(
        key -> {
          requireText(key, field + " key");
          if (!result.add(key)) throw new IllegalArgumentException("duplicate key in " + field);
        });
    return sorted(result);
  }

  private static List<String> sorted(Iterable<String> values) {
    List<String> result = new ArrayList<>();
    for (String value : values) result.add(value);
    result.sort(Comparator.naturalOrder());
    return List.copyOf(result);
  }

  private static ObjectNode requireObject(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException(field + " must be an object");
    }
    return object;
  }

  private static ArrayNode requireArray(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ArrayNode array)) {
      throw new IllegalArgumentException(field + " must be an array");
    }
    return array;
  }

  private static String requiredText(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isTextual()) {
      throw new IllegalArgumentException(field + " must be a nonblank string");
    }
    requireText(value.textValue(), field);
    return value.textValue();
  }

  private static void requireVariant(String variant) {
    if (!"SOURCE_SELECTION".equals(variant) && !"GENERAL_LINK".equals(variant)) {
      throw new IllegalArgumentException("kindVariant must be SOURCE_SELECTION or GENERAL_LINK");
    }
  }

  private static void requireText(String value, String name) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " must be nonblank");
  }
}
