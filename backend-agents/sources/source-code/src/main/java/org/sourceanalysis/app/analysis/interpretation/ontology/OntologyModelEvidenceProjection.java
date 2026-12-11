package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Task-local, conservative model representation; it never changes source evidence. */
final class OntologyModelEvidenceProjection {
  static final String RULE_VERSION = "ontology-model-evidence-projection-v1";
  static final String READING_RULE_VERSION = "ontology-model-reading-with-shared-navigation";
  static final String SOURCE_LABELS_READING_RULE_VERSION = "ontology-model-reading-with-source-labels";
  static final String SHARED_PRIOR_READING_RULE_VERSION = "ontology-model-reading-with-shared-prior-references";
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> PARTIAL_FIELDS = Set.of(
      "code", "count", "preparationImpact", "sourceUnitRefs", "useRefs");
  private static final Set<String> PAIR_STATISTICS = Set.of("commonFeatureIds", "specificFeatureIds",
      "specificFeatureFrequencies", "leftSize", "rightSize", "commonCount");
  private static final Set<String> SOURCE_MEMBERS = Set.of("unitRef", "useRefs", "selectionRefs");
  private static final Set<String> LINK_MEMBERS = Set.of("linkRef");

  private OntologyModelEvidenceProjection() {}

  /** Projects the complete effective input after the v1 qualification; this is not source authority. */
  public static Result projectReading(ObjectNode basis) {
    ObjectNode sourceMap = JsonNodeFactory.instance.objectNode();
    sourceMap.putArray("sourceLocators");
    return projectReading(basis, sourceMap);
  }

  /** A1 is the v1-qualified input; sourceMap supplies physical identities, not authorization. */
  public static Result projectReading(ObjectNode basis, ObjectNode sourceMap) {
    if (basis == null || sourceMap == null || !basis.path("task").path("taskRef").isTextual()
        || basis.path("task").path("taskRef").textValue().isBlank()
        || basis.has("basisSchemaVersion") || basis.has("readingColumnShapes")) throw invalidReading();
    JsonNode locators = sourceMap.path("sourceLocators");
    if (!locators.isArray()) throw invalidReading();
    Map<String, JsonNode> physical = physicalSources(locators);
    ObjectNode model = basis.deepCopy();
    if (basis.has("schemaVersion")) model.set("basisSchemaVersion", basis.get("schemaVersion").deepCopy());
    model.put("schemaVersion", READING_RULE_VERSION);
    ObjectNode shapes = model.putObject("readingColumnShapes");
    int sourceCount = compactRows(model, "sourceUnits", shapes, "sourceFacts", "sourceMembers",
        SOURCE_MEMBERS, physical, true);
    int linkCount = compactRows(model, "necessaryLinks", shapes, "navigationFacts", "navigationMembers",
        LINK_MEMBERS, physical, false);
    compactDiagnostics(model, shapes);
    int removed = stripStatistics(model);
    ObjectNode receipt = JsonNodeFactory.instance.objectNode();
    receipt.put("taskRef", basis.path("task").path("taskRef").textValue());
    receipt.put("ruleVersion", READING_RULE_VERSION);
    receipt.put("validationBasisSha256", hash(basis));
    receipt.put("sourceLocatorsSha256", hash(locators));
    receipt.put("modelEvidenceSha256", hash(model));
    ObjectNode bytes = receipt.putObject("byteCounts");
    bytes.put("validationBasis", size(basis));
    bytes.put("modelEvidence", size(model));
    ObjectNode counts = receipt.putObject("transformationCounts");
    counts.put("sourceOccurrences", sourceCount);
    counts.put("navigationOccurrences", linkCount);
    counts.put("removedStatistics", removed);
    return new Result(model, receipt);
  }

  /** Adds file identity only for eligible delivered aliases; body sharing conveys no identity. */
  public static Result projectReadingWithSourceLabels(ObjectNode basis, ObjectNode sourceMap) {
    if (basis == null || basis.has("sourceLabels")) throw invalidReading();
    Result reading = projectReading(basis, sourceMap);
    ObjectNode model = reading.input();
    ObjectNode labels = model.putObject("sourceLabels");
    Map<String, JsonNode> physical = physicalSources(sourceMap.path("sourceLocators"));
    Map<String, Integer> occurrences = new HashMap<>();
    for (JsonNode unit : basis.path("sourceUnits")) {
      if (unit.path("unitRef").isTextual()) occurrences.merge(unit.path("unitRef").textValue(), 1, Integer::sum);
    }
    for (JsonNode unit : basis.path("sourceUnits")) {
      String alias = unit.path("unitRef").asText("");
      if (alias.isBlank() || occurrences.getOrDefault(alias, 0) != 1
          || !("RECOVERED_FULL_FILE".equals(unit.path("technicalState").asText())
              || "FILE_FALLBACK".equals(unit.path("role").asText()))) continue;
      JsonNode locator = physical.get(alias);
      if (locator != null && locator.path("path").isTextual()
          && projectRelativePath(locator.path("path").textValue())) labels.set(alias, locator.get("path").deepCopy());
    }
    ObjectNode receipt = reading.receipt();
    receipt.put("ruleVersion", SOURCE_LABELS_READING_RULE_VERSION);
    receipt.put("modelEvidenceSha256", hash(model));
    ((ObjectNode) receipt.path("byteCounts")).put("modelEvidence", size(model));
    return new Result(model, receipt);
  }

  private static boolean projectRelativePath(String path) {
    if (path.isBlank() || path.indexOf('\\') >= 0 || path.indexOf(':') >= 0
        || path.chars().anyMatch(Character::isISOControl)) return false;
    for (String segment : path.split("/", -1)) {
      if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) return false;
    }
    return true;
  }

  /** The outer frozen rule selects this restore; labels never enter the underlying basis. */
  public static ObjectNode restoreReadingWithSourceLabels(UseTaskManifest.Task task, ObjectNode model,
      ObjectNode receipt, ObjectNode sourceMap) {
    if (model == null || !model.path("sourceLabels").isObject()
        || receipt == null || !SOURCE_LABELS_READING_RULE_VERSION.equals(receipt.path("ruleVersion").asText())
        || !(receipt.path("byteCounts") instanceof ObjectNode)) throw invalidReading();
    ObjectNode previousModel = model.deepCopy();
    previousModel.remove("sourceLabels");
    ObjectNode previousReceipt = receipt.deepCopy();
    previousReceipt.put("ruleVersion", READING_RULE_VERSION);
    previousReceipt.put("modelEvidenceSha256", hash(previousModel));
    ((ObjectNode) previousReceipt.path("byteCounts")).put("modelEvidence", size(previousModel));
    ObjectNode basis = restoreReading(task, previousModel, previousReceipt, sourceMap);
    Result expected = projectReadingWithSourceLabels(basis, sourceMap);
    if (!expected.input().equals(model) || !expected.receipt().equals(receipt)) throw invalidReading();
    return basis;
  }

  /** Verifies a pure projection; Store, source and prerequisite authentication remain separate. */
  public static void verifyReading(ObjectNode basis, ObjectNode model, ObjectNode receipt,
      ObjectNode sourceMap) {
    Result expected = projectReading(basis, sourceMap);
    if (!expected.input().equals(model) || !expected.receipt().equals(receipt)) throw invalidReading();
  }

  /** Checks the exact current task candidate before any six statistics are removed. */
  public static void requireRestorableReading(UseTaskManifest.Task task, ObjectNode basis) {
    requireTask(task, basis);
    ObjectNode recipe = task.recipeMetadata();
    JsonNode candidate = recipe.get("technicalCandidate");
    forEachReason(basis, reason -> {
      if (task.kind() != OntologyUseKind.REFERENCE
          || !"GENERAL_LINK".equals(recipe.path("kindVariant").textValue())
          || !(candidate instanceof ObjectNode)
          || !candidate.equals(reason)) throw invalidReading();
    });
  }

  /** Reconstructs A1 deterministically; this method by itself does not authenticate its task or map. */
  public static ObjectNode restoreReading(UseTaskManifest.Task task, ObjectNode model,
      ObjectNode receipt, ObjectNode sourceMap) {
    requireTask(task, model);
    if (!READING_RULE_VERSION.equals(model.path("schemaVersion").textValue())
        || !(model.path("readingColumnShapes") instanceof ObjectNode shapes)) throw invalidReading();
    ObjectNode basis = model.deepCopy();
    basis.remove("schemaVersion");
    if (basis.has("basisSchemaVersion")) basis.set("schemaVersion", basis.remove("basisSchemaVersion"));
    basis.remove("readingColumnShapes");
    restoreRows(basis, model, shapes, "sourceUnits", "sourceFacts", "sourceMembers");
    restoreRows(basis, model, shapes, "necessaryLinks", "navigationFacts", "navigationMembers");
    restoreDiagnostics(basis, model, shapes);
    ObjectNode recipe = task.recipeMetadata();
    JsonNode candidate = recipe.get("technicalCandidate");
    forEachReason(basis, reason -> {
      if (task.kind() != OntologyUseKind.REFERENCE
          || !"GENERAL_LINK".equals(recipe.path("kindVariant").textValue())
          || !(candidate instanceof ObjectNode full))
        throw invalidReading();
      for (String field : PAIR_STATISTICS) if (reason.has(field)) throw invalidReading();
      ObjectNode expected = full.deepCopy();
      expected.remove(PAIR_STATISTICS);
      if (!expected.equals(reason)) throw invalidReading();
      for (String field : PAIR_STATISTICS) if (full.has(field)) reason.set(field, full.get(field).deepCopy());
    });
    requireRestorableReading(task, basis);
    verifyReading(basis, model, receipt, sourceMap);
    return basis;
  }


  private static final List<String> SHARED_PRIOR_REFERENCE_PATHS = List.of(
      "taskPrerequisites/*",
      "taskPrerequisites/*/response",
      "taskPrerequisites/*/diagnostics/isolatedRecords/*",
      "taskPrerequisites/*/validReferences/*",
      "pendingReadingCandidates/*/ref",
      "entityCatalog/*",
      "taskPrerequisites/*/response/ontology/actions/*/ownerEntityRef",
      "taskPrerequisites/*/response/ontology/actions/*/participantEntityRefs/*",
      "taskPrerequisites/*/response/ontology/actions/*/ruleRefs/*",
      "taskPrerequisites/*/response/ontology/dimensions/*/ownerEntityRef",
      "taskPrerequisites/*/response/ontology/dimensions/*/propertyRefs/*",
      "taskPrerequisites/*/response/ontology/identities/*/ownerEntityRef",
      "taskPrerequisites/*/response/ontology/measures/*/ownerEntityRef",
      "taskPrerequisites/*/response/ontology/measures/*/expression/operands/*/ref",
      "taskPrerequisites/*/response/ontology/metrics/*/dimensionRefs/*",
      "taskPrerequisites/*/response/ontology/metrics/*/formula/operands/*/ref",
      "taskPrerequisites/*/response/ontology/processes/*/ownerEntityRef",
      "taskPrerequisites/*/response/ontology/processes/*/steps/*/actionRefs/*",
      "taskPrerequisites/*/response/ontology/processes/*/steps/*/entityRefs/*",
      "taskPrerequisites/*/response/ontology/processes/*/transitions/*/from",
      "taskPrerequisites/*/response/ontology/processes/*/transitions/*/to",
      "taskPrerequisites/*/response/ontology/properties/*/ownerEntityRef",
      "taskPrerequisites/*/response/ontology/relations/*/fromEntityRef",
      "taskPrerequisites/*/response/ontology/relations/*/toEntityRef",
      "taskPrerequisites/*/response/ontology/rules/*/actionRefs/*",
      "taskPrerequisites/*/response/ontology/rules/*/ownerEntityRef",
      "taskPrerequisites/*/response/ontology/entities/*/parentEntity/ref",
      "taskPrerequisites/*/response/unknowns/*/affectedRecords/*",
      "taskPrerequisites/*/response/unknowns/*/scopeRef/recordRef",
      "taskPrerequisites/*/response/unknowns/*/scopeRef");
  private static final List<String> SHARED_PRIOR_EVIDENCE_PATHS = List.of(
      "taskPrerequisites/*/response/ontology/entities/*",
      "taskPrerequisites/*/response/ontology/entities/*/instanceLocator",
      "taskPrerequisites/*/response/ontology/entities/*/behavior/*",
      "taskPrerequisites/*/response/ontology/entities/*/behavior/*/conditions/*",
      "taskPrerequisites/*/response/ontology/entities/*/conditions/*",
      "taskPrerequisites/*/response/ontology/entities/*/discriminator/pageConditions/*",
      "taskPrerequisites/*/response/ontology/entities/*/discriminator/typeValues/*",
      "taskPrerequisites/*/response/ontology/properties/*",
      "taskPrerequisites/*/response/ontology/properties/*/valueDomain/*",
      "taskPrerequisites/*/response/ontology/properties/*/writeConditions/*",
      "taskPrerequisites/*/response/ontology/properties/*/readConditions/*",
      "taskPrerequisites/*/response/ontology/properties/*/conditions/*",
      "taskPrerequisites/*/response/ontology/relations/*",
      "taskPrerequisites/*/response/ontology/relations/*/conditions/*",
      "taskPrerequisites/*/response/ontology/actions/*",
      "taskPrerequisites/*/response/ontology/actions/*/conditions/*",
      "taskPrerequisites/*/response/ontology/actions/*/preconditions/*",
      "taskPrerequisites/*/response/ontology/rules/*",
      "taskPrerequisites/*/response/ontology/rules/*/conditions/*",
      "taskPrerequisites/*/response/ontology/rules/*/predicate",
      "taskPrerequisites/*/response/ontology/measures/*",
      "taskPrerequisites/*/response/ontology/measures/*/filters/*",
      "taskPrerequisites/*/response/ontology/measures/*/filters/*/guard/conditions/*",
      "taskPrerequisites/*/response/ontology/measures/*/valueStages/*",
      "taskPrerequisites/*/response/ontology/identities/*",
      "taskPrerequisites/*/response/ontology/dimensions/*",
      "taskPrerequisites/*/response/ontology/dimensions/*/conditions/*",
      "taskPrerequisites/*/response/ontology/processes/*",
      "taskPrerequisites/*/response/ontology/processes/*/entryConditions/*",
      "taskPrerequisites/*/response/ontology/processes/*/exitConditions/*",
      "taskPrerequisites/*/response/ontology/processes/*/steps/*",
      "taskPrerequisites/*/response/ontology/processes/*/steps/*/conditions/*",
      "taskPrerequisites/*/response/ontology/processes/*/transitions/*",
      "taskPrerequisites/*/response/ontology/processes/*/transitions/*/guard/conditions/*",
      "taskPrerequisites/*/response/ontology/processes/*/conditions/*",
      "taskPrerequisites/*/response/ontology/metrics/*",
      "taskPrerequisites/*/response/ontology/metrics/*/boundaries/negativeDifference",
      "taskPrerequisites/*/response/ontology/metrics/*/boundaries/nullValue",
      "taskPrerequisites/*/response/ontology/metrics/*/boundaries/excessOverBaseline",
      "taskPrerequisites/*/response/ontology/metrics/*/boundaries/rounding",
      "taskPrerequisites/*/response/ontology/metrics/*/boundaries/zeroDenominator",
      "taskPrerequisites/*/response/sourceObservations/*",
      "taskPrerequisites/*/response/sourceObservations/*/queryParameters/*",
      "taskPrerequisites/*/response/sourceObservations/*/queryParameters/*/guard/conditions/*",
      "taskPrerequisites/*/response/sourceObservations/*/conditions/*",
      "taskPrerequisites/*/response/sourceObservations/*/typeClues/*",
      "taskPrerequisites/*/response/sourceObservations/*/fillbacks/*",
      "taskPrerequisites/*/response/sourceObservations/*/fillbacks/*/guard/conditions/*");
  private static final List<String> SHARED_PRIOR_EVIDENCE_COLUMNS =
      List.of("contextAfter", "contextBefore", "quote", "sourceRef");

  /** Applies the registered prior representation after the existing reading projection. */
  static Result projectSharedPriorReading(ObjectNode basis, ObjectNode sourceMap) {
    Result previous = projectReading(basis, sourceMap);
    ObjectNode model = previous.input().deepCopy();
    if (model.has("modelInputRepresentation")) throw invalidReading();
    Set<String> priorOwners = new HashSet<>();
    JsonNode prerequisites = model.get("taskPrerequisites");
    if (prerequisites != null && prerequisites.isArray()) for (JsonNode prior : prerequisites) {
      if (prior.path("taskRef").isTextual()) {
        String owner = prior.path("taskRef").textValue();
        if (!priorOwners.add(owner)) throw invalidReading();
        JsonNode responseOwner = prior.path("response").get("taskRef");
        if (responseOwner != null && responseOwner.isTextual() && !owner.equals(responseOwner.textValue()))
          throw invalidReading();
      }
    }
    Map<String, Integer> occurrences = new java.util.TreeMap<>();
    forEachSharedPriorRef(model, slot -> {
      JsonNode value = slot.get("taskRef");
      if (value != null && value.isTextual()) occurrences.merge(value.textValue(), 1, Integer::sum);
    });
    List<String> addresses = occurrences.entrySet().stream()
        .filter(entry -> entry.getValue() > 1 && priorOwners.contains(entry.getKey()))
        .map(Map.Entry::getKey).toList();
    Map<String, Integer> index = new HashMap<>();
    for (int i = 0; i < addresses.size(); i++) index.put(addresses.get(i), i);
    forEachSharedPriorRef(model, slot -> {
      JsonNode value = slot.get("taskRef");
      if (value.isTextual() && index.containsKey(value.textValue()))
        slot.put("taskRef", index.get(value.textValue()));
      else if (value.isIntegralNumber() || value.isObject()) {
        ObjectNode literal = JsonNodeFactory.instance.objectNode();
        literal.set("$literal", value.deepCopy());
        slot.set("taskRef", literal);
      }
    });
    forEachSharedPriorEvidence(model, slot -> {
      JsonNode value = slot.get("evidence");
      if (value.isArray() && !value.isEmpty() && allEvidenceRows(value)) {
        ObjectNode encoded = JsonNodeFactory.instance.objectNode();
        ArrayNode rows = encoded.putArray("$columns");
        for (JsonNode row : value) {
          ArrayNode columns = rows.addArray();
          for (String column : SHARED_PRIOR_EVIDENCE_COLUMNS) columns.add(row.get(column).deepCopy());
        }
        slot.set("evidence", encoded);
      } else if (value.isObject() && value.size() == 1
          && (value.has("$columns") || value.has("$literal"))) {
        ObjectNode literal = JsonNodeFactory.instance.objectNode();
        literal.set("$literal", value.deepCopy());
        slot.set("evidence", literal);
      }
    });
    model.put("schemaVersion", SHARED_PRIOR_READING_RULE_VERSION);
    ObjectNode representation = model.putObject("modelInputRepresentation");
    ArrayNode addressArray = representation.putArray("taskAddresses");
    addresses.forEach(addressArray::add);
    ArrayNode columns = representation.putArray("priorEvidenceColumns");
    SHARED_PRIOR_EVIDENCE_COLUMNS.forEach(columns::add);
    ArrayNode referencePaths = representation.putArray("referencePaths");
    SHARED_PRIOR_REFERENCE_PATHS.forEach(referencePaths::add);
    ArrayNode evidencePaths = representation.putArray("evidencePaths");
    SHARED_PRIOR_EVIDENCE_PATHS.forEach(evidencePaths::add);
    ObjectNode receipt = JsonNodeFactory.instance.objectNode();
    receipt.put("taskRef", basis.path("task").path("taskRef").textValue());
    receipt.put("ruleVersion", SHARED_PRIOR_READING_RULE_VERSION);
    receipt.put("validationBasisSha256", hash(basis));
    receipt.put("modelEvidenceSha256", hash(model));
    receipt.set("oldReadingReceipt", previous.receipt().deepCopy());
    ObjectNode bytes = receipt.putObject("byteCounts");
    bytes.put("validationBasis", size(basis));
    bytes.put("modelEvidence", size(model));
    return new Result(model, receipt);
  }

  /** Strict inverse, followed by both old-rule and new-rule exact re-projection. */
  static ObjectNode restoreSharedPriorReading(UseTaskManifest.Task task, ObjectNode model,
      ObjectNode receipt, ObjectNode sourceMap) {
    requireTask(task, model);
    if (!SHARED_PRIOR_READING_RULE_VERSION.equals(model.path("schemaVersion").textValue())
        || !(model.get("modelInputRepresentation") instanceof ObjectNode representation)
        || representation.size() != 4
        || !(representation.get("taskAddresses") instanceof ArrayNode addresses)
        || !stringArrayEquals(representation.get("priorEvidenceColumns"), SHARED_PRIOR_EVIDENCE_COLUMNS)
        || !stringArrayEquals(representation.get("referencePaths"), SHARED_PRIOR_REFERENCE_PATHS)
        || !stringArrayEquals(representation.get("evidencePaths"), SHARED_PRIOR_EVIDENCE_PATHS)
        || !(receipt.get("oldReadingReceipt") instanceof ObjectNode oldReceipt)) throw invalidReading();
    List<String> dictionary = new ArrayList<>();
    for (JsonNode address : addresses) {
      if (!address.isTextual() || address.textValue().isBlank()
          || (!dictionary.isEmpty() && dictionary.get(dictionary.size()-1).compareTo(address.textValue()) >= 0))
        throw invalidReading();
      dictionary.add(address.textValue());
    }
    ObjectNode previousModel = model.deepCopy();
    previousModel.remove("modelInputRepresentation");
    previousModel.put("schemaVersion", READING_RULE_VERSION);
    forEachSharedPriorRef(previousModel, slot -> {
      JsonNode value = slot.get("taskRef");
      if (value.isIntegralNumber()) {
        if (!value.canConvertToInt() || value.intValue() < 0 || value.intValue() >= dictionary.size())
          throw invalidReading();
        slot.put("taskRef", dictionary.get(value.intValue()));
      } else if (value.isObject() && value.size() == 1 && value.has("$literal"))
        slot.set("taskRef", value.get("$literal").deepCopy());
    });
    forEachSharedPriorEvidence(previousModel, slot -> {
      JsonNode value = slot.get("evidence");
      if (value.isObject() && value.size() == 1 && value.has("$literal")) {
        slot.set("evidence", value.get("$literal").deepCopy());
      } else if (value.isObject() && value.size() == 1 && value.has("$columns")) {
        JsonNode rows = value.get("$columns");
        if (!rows.isArray() || rows.isEmpty()) throw invalidReading();
        ArrayNode decoded = JsonNodeFactory.instance.arrayNode();
        for (JsonNode row : rows) {
          if (!row.isArray() || row.size() != SHARED_PRIOR_EVIDENCE_COLUMNS.size()) throw invalidReading();
          ObjectNode full = decoded.addObject();
          for (int i = 0; i < SHARED_PRIOR_EVIDENCE_COLUMNS.size(); i++)
            full.set(SHARED_PRIOR_EVIDENCE_COLUMNS.get(i), row.get(i).deepCopy());
        }
        slot.set("evidence", decoded);
      }
    });
    ObjectNode basis = restoreReading(task, previousModel, oldReceipt, sourceMap);
    Result expected = projectSharedPriorReading(basis, sourceMap);
    if (!expected.input().equals(model) || !expected.receipt().equals(receipt)) throw invalidReading();
    return basis;
  }

  private static boolean stringArrayEquals(JsonNode value, List<String> expected) {
    if (value == null || !value.isArray() || value.size() != expected.size()) return false;
    for (int i = 0; i < expected.size(); i++)
      if (!value.get(i).isTextual() || !expected.get(i).equals(value.get(i).textValue())) return false;
    return true;
  }

  private static boolean allEvidenceRows(JsonNode rows) {
    for (JsonNode row : rows) {
      if (!row.isObject() || row.size() != SHARED_PRIOR_EVIDENCE_COLUMNS.size()) return false;
      for (String column : SHARED_PRIOR_EVIDENCE_COLUMNS) if (!row.has(column)) return false;
    }
    return true;
  }

  private static void forEachSharedPriorRef(ObjectNode model, java.util.function.Consumer<ObjectNode> action) {
    for (String path : SHARED_PRIOR_REFERENCE_PATHS) {
      if (path.endsWith("unknowns/*/scopeRef/recordRef")) {
        String parentPath = path.substring(0, path.length() - "/recordRef".length());
        visitSharedPriorPath(model, parentPath.split("/"), 0, parent -> {
          if (parent.size() == 2 && "RECORD".equals(parent.path("kind").textValue())
              && parent.get("recordRef") instanceof ObjectNode record
              && record.size() == 3 && record.has("taskRef") && record.has("category") && record.has("path"))
            action.accept(record);
        });
        continue;
      }
      visitSharedPriorPath(model, path.split("/"), 0, slot -> {
      boolean owner = path.equals("taskPrerequisites/*") || path.equals("taskPrerequisites/*/response");
      boolean scopePath = path.endsWith("unknowns/*/scopeRef");
      boolean taskScope = scopePath && slot.size() == 2
          && "TASK".equals(slot.path("kind").textValue());
      boolean typed = !scopePath && slot.size() == 3 && slot.has("category") && slot.has("path");
      if (slot.has("taskRef") && (owner || taskScope || typed)) action.accept(slot);
      });
    }
  }

  private static void forEachSharedPriorEvidence(ObjectNode model, java.util.function.Consumer<ObjectNode> action) {
    for (String path : SHARED_PRIOR_EVIDENCE_PATHS) visitSharedPriorPath(model, path.split("/"), 0, slot -> {
      if (slot.has("evidence")) action.accept(slot);
    });
  }

  private static void visitSharedPriorPath(JsonNode node, String[] path, int position,
      java.util.function.Consumer<ObjectNode> action) {
    if (position == path.length) {
      if (node instanceof ObjectNode object) action.accept(object);
      return;
    }
    if ("*".equals(path[position])) {
      if (node.isContainerNode()) node.elements().forEachRemaining(child -> visitSharedPriorPath(child, path, position+1, action));
    } else if (node.isObject() && node.has(path[position])) {
      visitSharedPriorPath(node.get(path[position]), path, position+1, action);
    }
  }

  private static void requireTask(UseTaskManifest.Task task, ObjectNode input) {
    if (task == null || input == null || !task.taskRef().equals(input.path("task").path("taskRef").textValue()))
      throw invalidReading();
  }

  private static Map<String, JsonNode> physicalSources(JsonNode locators) {
    Map<String, JsonNode> identities = new HashMap<>();
    for (JsonNode locator : locators) {
      if (!locator.isObject() || !locator.path("unitRef").isTextual()) throw invalidReading();
      ObjectNode identity = JsonNodeFactory.instance.objectNode();
      for (String field : List.of("path", "sha256", "range"))
        if (locator.has(field)) identity.set(field, locator.get(field).deepCopy());
      String ref = locator.path("unitRef").textValue();
      JsonNode prior = identities.putIfAbsent(ref, identity);
      if (prior != null && !prior.equals(identity)) throw invalidReading();
    }
    return identities;
  }

  private record GroupKey(ObjectNode facts, JsonNode physical, int unshared) {}

  private static int compactRows(ObjectNode model, String field, ObjectNode shapes,
      String factName, String memberName, Set<String> memberFields,
      Map<String, JsonNode> physical, boolean sources) {
    ArrayNode factShapes = shapes.putArray(factName);
    ArrayNode memberShapes = shapes.putArray(memberName);
    JsonNode rows = model.get(field);
    if (rows == null || !rows.isArray()) return 0;
    Map<List<String>, Integer> factIndexes = new LinkedHashMap<>();
    Map<List<String>, Integer> memberIndexes = new LinkedHashMap<>();
    Map<GroupKey, ArrayNode> groups = new LinkedHashMap<>();
    ArrayNode result = JsonNodeFactory.instance.arrayNode();
    int ordinal = 0;
    for (JsonNode raw : rows) {
      if (!(raw instanceof ObjectNode row)) throw invalidReading();
      ObjectNode facts = row.deepCopy();
      ObjectNode member = JsonNodeFactory.instance.objectNode();
      for (String key : memberFields) if (facts.has(key)) member.set(key, facts.remove(key));
      JsonNode alias = row.get("unitRef");
      JsonNode identity = sources && alias != null && alias.isTextual() && !alias.textValue().isBlank()
          ? physical.get(alias.textValue()) : null;
      boolean usable = !sources || identity != null && identity.path("path").isTextual()
          && !identity.path("path").textValue().isBlank()
          && identity.path("sha256").isTextual()
          && identity.path("sha256").textValue().matches("[0-9a-f]{64}")
          && completeRange(identity.path("range"));
      GroupKey key = new GroupKey(facts, usable ? identity : null, usable ? -1 : ordinal);
      ArrayNode members = groups.get(key);
      if (members == null) {
        ArrayNode group = result.addArray();
        writeColumns(group, facts, factShapes, factIndexes);
        members = group.addArray();
        groups.put(key, members);
      }
      ArrayNode tuple = members.addArray();
      writeColumns(tuple, member, memberShapes, memberIndexes);
      tuple.add(ordinal++);
    }
    model.set(field, result);
    return ordinal;
  }

  private static boolean completeRange(JsonNode range) {
    if (!range.isObject()) return false;
    JsonNode offset = range.path("startOffsetUtf16"), length = range.path("lengthUtf16");
    JsonNode start = range.path("startLine"), end = range.path("endLine");
    if (!offset.isIntegralNumber() || !offset.canConvertToInt() || offset.intValue() < 0
        || !length.isIntegralNumber() || !length.canConvertToInt() || length.intValue() < 0
        || !start.isIntegralNumber() || !start.canConvertToInt() || start.intValue() < 1
        || !end.isIntegralNumber() || !end.canConvertToInt() || end.intValue() < start.intValue()) return false;
    return (long) offset.intValue() + length.intValue() <= Integer.MAX_VALUE;
  }

  private static void writeColumns(ArrayNode tuple, ObjectNode row, ArrayNode shapes,
      Map<List<String>, Integer> indexes) {
    List<String> names = new ArrayList<>();
    row.fieldNames().forEachRemaining(names::add);
    names.sort(String::compareTo);
    Integer id = indexes.get(names);
    if (id == null) {
      id = indexes.size();
      indexes.put(List.copyOf(names), id);
      ArrayNode shape = shapes.addArray();
      names.forEach(shape::add);
    }
    tuple.add(id);
    ArrayNode values = tuple.addArray();
    names.forEach(name -> values.add(row.get(name).deepCopy()));
  }

  private static void restoreRows(ObjectNode basis, ObjectNode model, ObjectNode shapes,
      String field, String factName, String memberName) {
    JsonNode groups = model.get(field);
    if (groups == null || !groups.isArray()) return;
    JsonNode factShapes = shapes.get(factName), memberShapes = shapes.get(memberName);
    if (factShapes == null || !factShapes.isArray() || memberShapes == null || !memberShapes.isArray())
      throw invalidReading();
    Map<Integer, ObjectNode> rows = new HashMap<>();
    for (JsonNode group : groups) {
      if (!group.isArray() || group.size() != 3 || !group.get(2).isArray()) throw invalidReading();
      ObjectNode facts = readColumns(factShapes, group.get(0), group.get(1));
      for (JsonNode tuple : group.get(2)) {
        if (!tuple.isArray() || tuple.size() != 3 || !tuple.get(2).isIntegralNumber()
            || !tuple.get(2).canConvertToInt() || tuple.get(2).intValue() < 0) throw invalidReading();
        ObjectNode row = facts.deepCopy();
        ObjectNode member = readColumns(memberShapes, tuple.get(0), tuple.get(1));
        member.fieldNames().forEachRemaining(name -> { if (row.has(name)) throw invalidReading(); });
        row.setAll(member);
        if (rows.put(tuple.get(2).intValue(), row) != null) throw invalidReading();
      }
    }
    ArrayNode result = JsonNodeFactory.instance.arrayNode();
    for (int i = 0; i < rows.size(); i++) {
      ObjectNode row = rows.get(i);
      if (row == null) throw invalidReading();
      result.add(row);
    }
    basis.set(field, result);
  }

  /** Shares only complete diagnostic templates, retaining each owner and ordered target. */
  private static void compactDiagnostics(ObjectNode model, ObjectNode shapes) {
    JsonNode prerequisites = model.get("taskPrerequisites");
    if (!(prerequisites instanceof ArrayNode entries)) return;
    ArrayNode factShapes = null, templates = null, reports = null;
    Map<List<String>, Integer> factIndexes = new LinkedHashMap<>();
    Map<ObjectNode, Integer> templateIndexes = new LinkedHashMap<>();
    for (int reportIndex = 0; reportIndex < entries.size(); reportIndex++) {
      JsonNode report = entries.get(reportIndex).path("diagnostics");
      if (!(report instanceof ObjectNode reportObject)
          || !(report.get("diagnostics") instanceof ArrayNode diagnostics) || diagnostics.isEmpty()) continue;
      boolean eligible = true;
      for (JsonNode row : diagnostics) {
        if (!(row instanceof ObjectNode) || !row.path("targetRef").isTextual()) {
          eligible = false;
          break;
        }
      }
      if (!eligible) continue;
      if (templates == null) {
        factShapes = shapes.putArray("diagnosticFacts");
        templates = shapes.putArray("diagnosticTemplates");
        reports = shapes.putArray("diagnosticReports");
      }
      reports.add(reportIndex);
      ArrayNode encoded = JsonNodeFactory.instance.arrayNode();
      for (JsonNode row : diagnostics) {
        ObjectNode template = ((ObjectNode) row).deepCopy();
        JsonNode target = template.remove("targetRef");
        Integer templateIndex = templateIndexes.get(template);
        if (templateIndex == null) {
          templateIndex = templateIndexes.size();
          templateIndexes.put(template, templateIndex);
          ArrayNode tuple = templates.addArray();
          writeColumns(tuple, template, factShapes, factIndexes);
        }
        ArrayNode tuple = encoded.addArray();
        tuple.add(templateIndex);
        tuple.add(target.deepCopy());
      }
      reportObject.set("diagnostics", encoded);
    }
  }

  private static void restoreDiagnostics(ObjectNode basis, ObjectNode model, ObjectNode shapes) {
    boolean hasFacts = shapes.has("diagnosticFacts"), hasTemplates = shapes.has("diagnosticTemplates"),
        hasReports = shapes.has("diagnosticReports");
    if (!hasFacts && !hasTemplates && !hasReports) return;
    if (!(shapes.get("diagnosticFacts") instanceof ArrayNode factShapes)
        || !(shapes.get("diagnosticTemplates") instanceof ArrayNode templates) || templates.isEmpty()
        || !(shapes.get("diagnosticReports") instanceof ArrayNode reports) || reports.isEmpty()
        || !(model.get("taskPrerequisites") instanceof ArrayNode sourceEntries)
        || !(basis.get("taskPrerequisites") instanceof ArrayNode destinationEntries)) throw invalidReading();
    int previous = -1;
    for (JsonNode position : reports) {
      if (!position.isIntegralNumber() || !position.canConvertToInt()
          || position.intValue() <= previous || position.intValue() >= sourceEntries.size()) throw invalidReading();
      int index = position.intValue();
      previous = index;
      JsonNode sourceReport = sourceEntries.get(index).path("diagnostics");
      JsonNode destinationReport = destinationEntries.get(index).path("diagnostics");
      if (!(destinationReport instanceof ObjectNode destination)
          || !(sourceReport.path("diagnostics") instanceof ArrayNode encoded) || encoded.isEmpty()) throw invalidReading();
      ArrayNode restored = JsonNodeFactory.instance.arrayNode();
      for (JsonNode tuple : encoded) {
        if (!tuple.isArray() || tuple.size() != 2 || !tuple.get(0).isIntegralNumber()
            || !tuple.get(0).canConvertToInt() || tuple.get(0).intValue() < 0
            || tuple.get(0).intValue() >= templates.size() || !tuple.get(1).isTextual()) throw invalidReading();
        JsonNode template = templates.get(tuple.get(0).intValue());
        if (!template.isArray() || template.size() != 2) throw invalidReading();
        ObjectNode row = readColumns(factShapes, template.get(0), template.get(1));
        if (row.has("targetRef")) throw invalidReading();
        row.set("targetRef", tuple.get(1).deepCopy());
        restored.add(row);
      }
      destination.set("diagnostics", restored);
    }
  }

  private static ObjectNode readColumns(JsonNode shapes, JsonNode id, JsonNode values) {
    if (id == null || !id.isIntegralNumber() || !id.canConvertToInt() || id.intValue() < 0
        || id.intValue() >= shapes.size() || values == null || !values.isArray()) throw invalidReading();
    JsonNode columns = shapes.get(id.intValue());
    if (!columns.isArray() || columns.size() != values.size()) throw invalidReading();
    ObjectNode row = JsonNodeFactory.instance.objectNode();
    for (int i = 0; i < columns.size(); i++) {
      if (!columns.get(i).isTextual() || row.has(columns.get(i).textValue())) throw invalidReading();
      row.set(columns.get(i).textValue(), values.get(i).deepCopy());
    }
    return row;
  }

  private static int stripStatistics(ObjectNode input) {
    int[] removed = {0};
    forEachReason(input, reason -> {
      for (String field : PAIR_STATISTICS) if (reason.has(field)) { reason.remove(field); removed[0]++; }
    });
    return removed[0];
  }

  private static void forEachReason(ObjectNode input, java.util.function.Consumer<ObjectNode> action) {
    JsonNode pairs = input.get("fixedLinkPairs");
    if (pairs == null || !pairs.isObject()) return;
    pairs.elements().forEachRemaining(pair -> {
      JsonNode reason = pair.path("technicalReason");
      if (reason instanceof ObjectNode object) action.accept(object);
    });
  }

  private static IllegalArgumentException invalidReading() {
    return new IllegalArgumentException("ONTOLOGY_MODEL_READING_PROJECTION_INVALID");
  }

  /** Projects a complete input and returns an independently owned private receipt. */
  public static Result project(ObjectNode original) {
    if (original == null || !(original.path("technicalGaps") instanceof ArrayNode gaps)
        || !original.path("task").path("taskRef").isTextual()
        || original.path("task").path("taskRef").textValue().isBlank()) {
      throw new IllegalArgumentException("ONTOLOGY_MODEL_EVIDENCE_INPUT_INVALID");
    }
    ObjectNode projected = original.deepCopy();
    ArrayNode projectedGaps = (ArrayNode) projected.path("technicalGaps");
    ArrayNode removed = JsonNodeFactory.instance.arrayNode();
    Set<String> units = inputReferences(original.path("sourceUnits"), "unitRef");
    Set<String> uses = inputReferences(original.path("uses"), "useRef");
    if (units != null && uses != null) {
      for (int index = 0; index < gaps.size(); index++) {
        JsonNode raw = gaps.get(index);
        if (!(raw instanceof ObjectNode gap) || !isPartialNavigation(gap)) continue;
        List<String> sourceRefs = uniqueStrings(gap.path("sourceUnitRefs"));
        List<String> useRefs = uniqueStrings(gap.path("useRefs"));
        if (sourceRefs == null || useRefs == null) continue;
        List<String> keptSources = sourceRefs.stream().filter(units::contains).toList();
        List<String> keptUses = useRefs.stream().filter(uses::contains).toList();
        if (keptSources.isEmpty() && keptUses.isEmpty()) continue;

        ObjectNode next = gap.deepCopy();
        next.remove("preparationImpact");
        boolean allSources = !units.isEmpty() && keptSources.size() == units.size()
            && units.containsAll(keptSources);
        if (allSources) {
          next.remove("sourceUnitRefs");
          next.put("sourceScope", "ALL_INPUT_SOURCE_UNITS");
        } else {
          next.set("sourceUnitRefs", strings(keptSources));
        }
        next.set("useRefs", strings(keptUses));
        projectedGaps.set(index, next);

        ObjectNode entry = removed.addObject();
        entry.put("gapIndex", index);
        entry.put("reason", "PARTIAL_NAVIGATION_MECHANICAL_DETAIL");
        entry.put("originalGapSha256", hash(gap));
        entry.put("projectedGapSha256", hash(next));
        int originalBytes = size(gap);
        int projectedBytes = size(next);
        entry.put("originalUtf8Bytes", originalBytes);
        entry.put("projectedUtf8Bytes", projectedBytes);
        entry.put("removedUtf8Bytes", originalBytes - projectedBytes);
        ArrayNode changes = entry.putArray("changes");
        ObjectNode impact = changes.addObject().put("field", "preparationImpact")
            .put("reason", "REDUNDANT_PARTIAL_INDEX");
        impact.set("original", gap.get("preparationImpact").deepCopy());
        if (allSources || !sourceRefs.equals(keptSources)) {
          ObjectNode sources = changes.addObject().put("field", "sourceUnitRefs")
              .put("reason", allSources ? "ALL_INPUT_SOURCE_UNITS" : "OUTSIDE_INPUT_SOURCE_UNITS");
          sources.set("original", gap.get("sourceUnitRefs").deepCopy());
          sources.set("projected", allSources ? JsonNodeFactory.instance.textNode("ALL_INPUT_SOURCE_UNITS")
              : strings(keptSources));
        }
        if (!useRefs.equals(keptUses)) {
          ObjectNode changedUses = changes.addObject().put("field", "useRefs")
              .put("reason", "OUTSIDE_INPUT_USES");
          changedUses.set("original", gap.get("useRefs").deepCopy());
          changedUses.set("projected", strings(keptUses));
        }
      }
    }
    ObjectNode receipt = JsonNodeFactory.instance.objectNode();
    receipt.put("taskRef", original.path("task").path("taskRef").textValue());
    receipt.put("ruleVersion", RULE_VERSION);
    receipt.put("originalGapsSha256", hash(gaps));
    receipt.put("projectedGapsSha256", hash(projectedGaps));
    receipt.set("removedEntries", removed);
    return new Result(projected, receipt);
  }

  private static boolean isPartialNavigation(ObjectNode gap) {
    Set<String> fields = new HashSet<>();
    gap.fieldNames().forEachRemaining(fields::add);
    JsonNode count = gap.path("count");
    return fields.equals(PARTIAL_FIELDS) && "PARTIAL_NAVIGATION".equals(gap.path("code").textValue())
        && "PARTIAL_INDEX".equals(gap.path("preparationImpact").textValue())
        && count.isIntegralNumber() && count.bigIntegerValue().signum() > 0;
  }

  private static Set<String> inputReferences(JsonNode values, String field) {
    if (!values.isArray()) return null;
    Set<String> refs = new HashSet<>();
    for (JsonNode value : values) {
      JsonNode ref = value.path(field);
      if (!value.isObject() || !ref.isTextual() || ref.textValue().isBlank()
          || !refs.add(ref.textValue())) return null;
    }
    return refs;
  }

  private static List<String> uniqueStrings(JsonNode values) {
    if (!values.isArray()) return null;
    Set<String> seen = new HashSet<>();
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || value.textValue().isBlank() || !seen.add(value.textValue())) return null;
      result.add(value.textValue());
    }
    return result;
  }

  private static ArrayNode strings(List<String> values) {
    ArrayNode result = JsonNodeFactory.instance.arrayNode();
    values.forEach(result::add);
    return result;
  }

  private static int size(JsonNode value) { return CANONICAL.encodeCanonical(value).copyToByteArray().length; }
  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  /** The trees exposed by this value cannot mutate the stored result or each other. */
  public static final class Result {
    private final ObjectNode input;
    private final ObjectNode receipt;

    private Result(ObjectNode input, ObjectNode receipt) {
      this.input = input.deepCopy();
      this.receipt = receipt.deepCopy();
    }

    public ObjectNode input() { return input.deepCopy(); }
    public ObjectNode receipt() { return receipt.deepCopy(); }
  }
}
