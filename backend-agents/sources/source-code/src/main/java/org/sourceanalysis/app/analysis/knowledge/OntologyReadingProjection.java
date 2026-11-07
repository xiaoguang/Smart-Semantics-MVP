package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Projects one effective catalog into a reading shape without inferring business identities,
 * missing roles, or field flow from names and free text.
 */
public final class OntologyReadingProjection {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final Set<String> PROJECTION_INPUT_ARRAYS =
      Set.of("objects", "detailLines", "relations", "links", "issues", "isolated", "quarantined");

  private OntologyReadingProjection() {}

  /** Public typed projection seam for an already validated effective catalog. */
  public static ObjectNode project(OntologyRefinementInput.EffectiveCatalog catalog) {
    return projectWire(Objects.requireNonNull(catalog, "effective catalog").toJson());
  }

  /**
   * Returns the deterministic reading structure for one already-effective catalog. Detail lines
   * remain document content: their graph endpoints render from explicit owning documents while
   * retaining the line key and original endpoints for detail inspection.
   */
  static ObjectNode projectWire(ObjectNode effectiveCatalog) {
    if (effectiveCatalog == null) {
      throw new IllegalArgumentException("effectiveCatalog is required");
    }

    ObjectNode result = JSON.objectNode();
    copyRootMetadata(effectiveCatalog, result);
    ArrayNode projectedObjects = result.putArray("objects");
    ArrayNode projectedDocuments = result.putArray("documents");
    ArrayNode projectedRelations = result.putArray("relations");
    ArrayNode issues = result.putArray("issues");
    ArrayNode isolated = result.putArray("isolated");
    copyRecords(effectiveCatalog.get("issues"), issues);
    copyRecords(effectiveCatalog.get("isolated"), isolated);
    copyRecords(effectiveCatalog.get("quarantined"), isolated);

    CatalogIndex catalog = CatalogIndex.read(effectiveCatalog, issues, isolated);
    ParentIndex parents = ParentIndex.read(catalog, issues, isolated);

    for (ObjectNode object : catalog.objectsInOrder()) {
      if (catalog.isDocument(object)) {
        projectedDocuments.add(projectDocument(object, catalog, parents));
      } else if (!catalog.isDetailLine(object)) {
        projectedObjects.add(object.deepCopy());
      }
    }

    ArrayNode edges = JSON.arrayNode();
    Set<String> activeRelationKeys = new LinkedHashSet<>();
    for (ObjectNode relation : catalog.relationsInOrder()) {
      String relationKey = text(relation, "key");
      if (relationKey == null || relationKey.isBlank()) {
        isolate(issues, isolated, relation, "RELATION_KEY_REQUIRED");
        continue;
      }
      if (!activeRelationKeys.add(relationKey)) {
        isolate(issues, isolated, relation, "DUPLICATE_RELATION_KEY");
        continue;
      }
      if (isInactive(relation)) {
        addIfAbsent(isolated, relation);
        continue;
      }

      String lineRef = text(relation, "lineRef");
      if (lineRef != null) {
        projectDetailRelation(
            relation, lineRef, catalog, parents, projectedRelations, edges, issues, isolated);
      } else {
        projectObjectRelation(
            relation, catalog, parents, projectedRelations, edges, issues, isolated);
      }
    }

    enrichSupplementRelationDetails(
        effectiveCatalog, catalog, projectedRelations, issues, isolated);
    mergeSupplementBusinessScopes(result, issues);

    ObjectNode graph = result.putObject("graph");
    ArrayNode nodes = graph.putArray("nodes");
    appendNodeReferences(nodes, projectedDocuments);
    appendNodeReferences(nodes, projectedObjects);
    graph.set("edges", edges);
    return result;
  }

  private static void copyRootMetadata(ObjectNode source, ObjectNode target) {
    Iterator<Map.Entry<String, JsonNode>> fields = source.fields();
    while (fields.hasNext()) {
      Map.Entry<String, JsonNode> field = fields.next();
      if (!PROJECTION_INPUT_ARRAYS.contains(field.getKey())) {
        target.set(field.getKey(), field.getValue().deepCopy());
      }
    }
  }

  private static void copyRecords(JsonNode source, ArrayNode target) {
    if (!(source instanceof ArrayNode records)) {
      return;
    }
    for (JsonNode record : records) {
      target.add(record.deepCopy());
    }
  }

  private static ObjectNode projectDocument(
      ObjectNode document, CatalogIndex catalog, ParentIndex parents) {
    ObjectNode projected = document.deepCopy();
    ArrayNode detailLines = projected.putArray("detailLines");
    String documentKey = text(document, "key");
    for (ObjectNode line : catalog.detailLinesInOrder()) {
      if (documentKey.equals(parents.parentOf(text(line, "key")))) {
        detailLines.add(line.deepCopy());
      }
    }
    return projected;
  }

  private static void projectDetailRelation(
      ObjectNode relation,
      String lineRef,
      CatalogIndex catalog,
      ParentIndex parents,
      ArrayNode projectedRelations,
      ArrayNode edges,
      ArrayNode issues,
      ArrayNode isolated) {
    String parent = parents.parentOf(lineRef);
    if (parent == null || !catalog.hasDetailLine(lineRef)) {
      isolate(issues, isolated, relation, "DETAIL_LINE_PARENT_UNRESOLVED");
      return;
    }
    projectRelation(
        relation,
        lineRef,
        catalog,
        parents,
        projectedRelations,
        edges,
        issues,
        isolated,
        "DETAIL_LINE_ENDPOINT_UNRESOLVED");
  }

  private static void projectObjectRelation(
      ObjectNode relation,
      CatalogIndex catalog,
      ParentIndex parents,
      ArrayNode projectedRelations,
      ArrayNode edges,
      ArrayNode issues,
      ArrayNode isolated) {
    projectRelation(
        relation,
        null,
        catalog,
        parents,
        projectedRelations,
        edges,
        issues,
        isolated,
        "RELATION_ENDPOINT_UNRESOLVED");
  }

  private static void projectRelation(
      ObjectNode relation,
      String lineRef,
      CatalogIndex catalog,
      ParentIndex parents,
      ArrayNode projectedRelations,
      ArrayNode edges,
      ArrayNode issues,
      ArrayNode isolated,
      String unresolvedReason) {
    String projectedFrom = visibleEndpoint(text(relation, "from"), catalog, parents);
    String projectedTo = visibleEndpoint(text(relation, "to"), catalog, parents);
    if (projectedFrom == null || projectedTo == null) {
      isolate(issues, isolated, relation, unresolvedReason);
      return;
    }
    projectedRelations.add(relation.deepCopy());
    if (isMechanismBackground(relation)
        || catalog.isMechanismBackgroundEndpoint(relation)
        || catalog.isMechanismBackgroundKey(projectedFrom)
        || catalog.isMechanismBackgroundKey(projectedTo)) {
      return;
    }
    edges.add(projectedEdge(relation, projectedFrom, projectedTo, lineRef));
  }

  private static String visibleEndpoint(String endpoint, CatalogIndex catalog, ParentIndex parents) {
    if (endpoint == null) {
      return null;
    }
    if (catalog.hasDetailLine(endpoint)) {
      return parents.parentOf(endpoint);
    }
    return catalog.hasObject(endpoint) ? endpoint : null;
  }

  private static ObjectNode projectedEdge(
      ObjectNode relation, String projectedFrom, String projectedTo, String lineRef) {
    ObjectNode edge = JSON.objectNode();
    String originalFrom = text(relation, "from");
    String originalTo = text(relation, "to");
    edge.put("relationKey", text(relation, "key"));
    edge.put("from", projectedFrom);
    edge.put("to", projectedTo);
    String role = text(relation, "role");
    if (role != null) {
      edge.put("role", role);
    }
    if (originalFrom != null) {
      edge.put("originalFrom", originalFrom);
    }
    if (originalTo != null) {
      edge.put("originalTo", originalTo);
    }
    if (lineRef != null) {
      edge.put("lineRef", lineRef);
    }
    return edge;
  }

  private static void enrichSupplementRelationDetails(
      ObjectNode effectiveCatalog,
      CatalogIndex catalog,
      ArrayNode projectedRelations,
      ArrayNode issues,
      ArrayNode isolated) {
    JsonNode projectionData = effectiveCatalog.get("projectionData");
    if (!(projectionData instanceof ObjectNode projection)) {
      return;
    }
    JsonNode bindingsNode = projection.get("supplementRelationBindings");
    if (!(bindingsNode instanceof ArrayNode bindings)) {
      return;
    }

    Map<String, ObjectNode> projectedByKey = new LinkedHashMap<>();
    for (JsonNode value : projectedRelations) {
      if (value instanceof ObjectNode relation) {
        String key = text(relation, "key");
        if (key != null) {
          projectedByKey.putIfAbsent(key, relation);
        }
      }
    }
    Map<String, Map<String, ObjectNode>> supplementRecords = supplementRecords(effectiveCatalog);
    Map<String, ObjectNode> seenBindings = new LinkedHashMap<>();
    for (JsonNode value : bindings) {
      if (!(value instanceof ObjectNode binding)) {
        supplementIssue(issues, isolated, null, "SUPPLEMENT_RELATION_BINDING_INVALID");
        continue;
      }
      String relationKey = text(binding, "relationKey");
      JsonNode refsNode = binding.get("recordRefs");
      if (relationKey == null || !(refsNode instanceof ObjectNode refs)) {
        supplementIssue(issues, isolated, binding, "SUPPLEMENT_RELATION_BINDING_INVALID");
        continue;
      }
      String taskKey = text(binding, "taskKey");
      String bindingIdentity = relationKey + "\u0000" + (taskKey == null ? "" : taskKey);
      ObjectNode relation = projectedByKey.get(relationKey);
      if (relation == null || !catalog.hasRelation(relationKey)) {
        supplementIssue(issues, isolated, binding, "SUPPLEMENT_RELATION_UNKNOWN");
        continue;
      }
      ObjectNode details = null;
      boolean bindingValid = true;
      for (String category : List.of("measures", "metrics", "rules", "effects")) {
        JsonNode memberNode = refs.get(category);
        if (!(memberNode instanceof ArrayNode members)) {
          supplementIssue(issues, isolated, binding, "SUPPLEMENT_RELATION_MEMBER_SET_INVALID");
          bindingValid = false;
          break;
        }
        List<ObjectNode> bound = new ArrayList<>();
        Set<String> seenMembers = new LinkedHashSet<>();
        for (JsonNode member : members) {
          if (!member.isTextual()
              || !seenMembers.add(member.textValue())
              || !supplementRecords.getOrDefault(category, Map.of()).containsKey(member.textValue())) {
            supplementIssue(
                issues,
                isolated,
                binding,
                "SUPPLEMENT_RELATION_MEMBER_UNKNOWN",
                category,
                member);
            bindingValid = false;
            break;
          }
          bound.add(supplementRecords.get(category).get(member.textValue()).deepCopy());
        }
        if (!bindingValid) {
          break;
        }
        if (details == null) {
          details = JSON.objectNode();
        }
        ArrayNode categoryRecords = details.putArray(category);
        bound.forEach(categoryRecords::add);
      }
      if (!bindingValid || details == null) {
        continue;
      }
      ObjectNode previous = seenBindings.putIfAbsent(bindingIdentity, binding.deepCopy());
      if (previous != null) {
        if (!previous.equals(binding)) {
          supplementIssue(issues, isolated, binding, "SUPPLEMENT_RELATION_BINDING_CONFLICT");
        }
        continue;
      }
      JsonNode existing = relation.get("supplementRecords");
      if (existing == null) {
        relation.set("supplementRecords", details);
        appendRendererSupplementDetails(relation, details, issues, isolated, binding);
      } else if (!existing.equals(details)) {
        supplementIssue(issues, isolated, binding, "SUPPLEMENT_RELATION_DETAILS_CONFLICT");
      } else {
        appendRendererSupplementDetails(relation, details, issues, isolated, binding);
      }
    }
  }

  private static Map<String, Map<String, ObjectNode>> supplementRecords(ObjectNode catalog) {
    Map<String, Map<String, ObjectNode>> categories = new LinkedHashMap<>();
    for (String category : List.of("measures", "metrics", "rules", "effects")) {
      Map<String, ObjectNode> values = new LinkedHashMap<>();
      Set<String> duplicateKeys = new LinkedHashSet<>();
      JsonNode node = catalog.get(category);
      if (node instanceof ArrayNode records) {
        for (JsonNode record : records) {
          if (record instanceof ObjectNode object) {
            String key = text(object, "key");
            if (key != null && values.putIfAbsent(key, object) != null) {
              values.remove(key);
              duplicateKeys.add(key);
            }
          }
        }
      }
      duplicateKeys.forEach(values::remove);
      categories.put(category, Map.copyOf(values));
    }
    return Map.copyOf(categories);
  }

  private static void supplementIssue(
      ArrayNode issues, ArrayNode isolated, ObjectNode binding, String reasonCode) {
    supplementIssue(issues, isolated, binding, reasonCode, null, null);
  }

  private static void supplementIssue(
      ArrayNode issues,
      ArrayNode isolated,
      ObjectNode binding,
      String reasonCode,
      String memberCategory,
      JsonNode memberReference) {
    ObjectNode issue = issues.addObject();
    String relationKey = binding == null ? null : text(binding, "relationKey");
    issue.put("key", "projection-issue:supplement:" + issues.size());
    issue.put("category", "PROJECTION");
    issue.put("assessment", "NEEDS_REVIEW");
    issue.put("reasonCode", reasonCode);
    if (relationKey != null) {
      issue.put("targetKey", relationKey);
    }
    if (memberCategory != null) {
      issue.put("memberCategory", memberCategory);
    }
    if (memberReference != null) {
      if (memberReference.isTextual()) {
        issue.put("memberRef", memberReference.textValue());
      } else {
        issue.set("memberValue", memberReference.deepCopy());
      }
    }
    if (binding != null) {
      issue.set("offendingBinding", binding.deepCopy());
      if (binding.get("recordRefs") != null) {
        issue.set("memberRefs", binding.get("recordRefs").deepCopy());
      }
      ObjectNode retained = binding.deepCopy();
      retained.put("projectionReason", reasonCode);
      if (memberCategory != null) {
        retained.put("memberCategory", memberCategory);
      }
      if (memberReference != null) {
        retained.set("memberReference", memberReference.deepCopy());
      }
      addIfAbsent(isolated, retained);
    }
  }

  private static void appendRendererSupplementDetails(
      ObjectNode relation,
      ObjectNode details,
      ArrayNode issues,
      ArrayNode isolated,
      ObjectNode binding) {
    for (String category : List.of("measures", "metrics", "rules", "effects")) {
      JsonNode additionsNode = details.get(category);
      if (!(additionsNode instanceof ArrayNode additions)) {
        continue;
      }
      ArrayNode rendererRecords =
          relation.get(category) instanceof ArrayNode existing ? existing : relation.putArray(category);
      Map<String, JsonNode> existingByKey = new LinkedHashMap<>();
      for (JsonNode value : rendererRecords) {
        if (!(value instanceof ObjectNode record) || text(record, "key") == null) {
          supplementIssue(issues, isolated, binding, "SUPPLEMENT_RELATION_RENDERER_RECORD_INVALID");
          return;
        }
        String key = text(record, "key");
        JsonNode prior = existingByKey.putIfAbsent(key, record);
        if (prior != null) {
          supplementIssue(issues, isolated, binding, "SUPPLEMENT_RELATION_RENDERER_RECORD_DUPLICATE");
          return;
        }
      }
      for (JsonNode addition : additions) {
        if (!(addition instanceof ObjectNode record) || text(record, "key") == null) {
          supplementIssue(issues, isolated, binding, "SUPPLEMENT_RELATION_RENDERER_RECORD_INVALID");
          return;
        }
        JsonNode current = existingByKey.get(text(record, "key"));
        if (current == null) {
          rendererRecords.add(record.deepCopy());
          existingByKey.put(text(record, "key"), record);
        } else if (!current.equals(record)) {
          supplementIssue(issues, isolated, binding, "SUPPLEMENT_RELATION_RENDERER_RECORD_CONFLICT");
          return;
        }
      }
    }
  }

  private static void mergeSupplementBusinessScopes(ObjectNode result, ArrayNode issues) {
    JsonNode projectionNode = result.get("projectionData");
    if (!(projectionNode instanceof ObjectNode projection)) {
      return;
    }
    JsonNode additionsNode = projection.get("supplementBusinessScopes");
    if (!(additionsNode instanceof ArrayNode additions)) {
      return;
    }
    ArrayNode scopes =
        projection.get("businessScopes") instanceof ArrayNode existing
            ? existing
            : projection.putArray("businessScopes");
    Map<String, JsonNode> byKey = new LinkedHashMap<>();
    for (JsonNode value : scopes) {
      if (!(value instanceof ObjectNode scope) || text(scope, "key") == null) {
        projectionIssue(issues, "SUPPLEMENT_BUSINESS_SCOPE_INVALID", null);
        return;
      }
      byKey.putIfAbsent(text(scope, "key"), scope);
    }
    for (JsonNode value : additions) {
      if (!(value instanceof ObjectNode scope) || text(scope, "key") == null) {
        projectionIssue(issues, "SUPPLEMENT_BUSINESS_SCOPE_INVALID", null);
        continue;
      }
      JsonNode current = byKey.get(text(scope, "key"));
      if (current == null) {
        scopes.add(scope.deepCopy());
        byKey.put(text(scope, "key"), scope);
      } else if (!current.equals(scope)) {
        projectionIssue(issues, "SUPPLEMENT_BUSINESS_SCOPE_CONFLICT", text(scope, "key"));
      }
    }
  }

  private static void projectionIssue(ArrayNode issues, String reasonCode, String targetKey) {
    ObjectNode issue = issues.addObject();
    issue.put("key", "projection-issue:" + reasonCode + ":" + issues.size());
    issue.put("category", "PROJECTION");
    issue.put("assessment", "NEEDS_REVIEW");
    issue.put("reasonCode", reasonCode);
    if (targetKey != null) {
      issue.put("targetKey", targetKey);
    }
  }

  private static boolean isInactive(ObjectNode relation) {
    String state = text(relation, "state");
    return "ISOLATED".equals(state) || "QUARANTINED".equals(state);
  }

  private static boolean isMechanismBackground(ObjectNode record) {
    return record.path("mechanismBackground").isBoolean()
        && record.path("mechanismBackground").booleanValue();
  }

  private static void isolate(
      ArrayNode issues, ArrayNode isolated, ObjectNode source, String reasonCode) {
    String sourceKey = text(source, "key");
    ObjectNode issue = issues.addObject();
    issue.put("key", "projection-issue:" + (sourceKey == null ? issues.size() : sourceKey));
    issue.put("category", "PROJECTION");
    issue.put("assessment", "NEEDS_REVIEW");
    issue.put("reasonCode", reasonCode);
    if (sourceKey != null) {
      issue.put("targetKey", sourceKey);
    }
    ObjectNode quarantined = source.deepCopy();
    quarantined.put("projectionReason", reasonCode);
    addIfAbsent(isolated, quarantined);
  }

  private static void addIfAbsent(ArrayNode target, ObjectNode candidate) {
    String key = text(candidate, "key");
    if (key != null) {
      for (JsonNode existing : target) {
        if (existing instanceof ObjectNode object && key.equals(text(object, "key"))) {
          return;
        }
      }
    }
    target.add(candidate.deepCopy());
  }

  private static void appendNodeReferences(ArrayNode target, ArrayNode source) {
    for (JsonNode record : source) {
      if (!(record instanceof ObjectNode object)) {
        continue;
      }
      if (isMechanismBackground(object)) {
        continue;
      }
      ObjectNode reference = target.addObject();
      copyText(object, reference, "key");
      copyText(object, reference, "name");
      copyText(object, reference, "kind");
      copyText(object, reference, "role");
    }
  }

  private static void copyText(ObjectNode source, ObjectNode target, String field) {
    String value = text(source, field);
    if (value != null) {
      target.put(field, value);
    }
  }

  private static String text(ObjectNode source, String field) {
    JsonNode value = source.get(field);
    return value != null && value.isTextual() ? value.textValue() : null;
  }

  private static final class CatalogIndex {
    private final List<ObjectNode> objectsInOrder;
    private final Map<String, ObjectNode> objectsByKey;
    private final List<ObjectNode> detailLinesInOrder;
    private final Map<String, ObjectNode> detailLinesByKey;
    private final List<ObjectNode> relationsInOrder;

    private CatalogIndex(
        List<ObjectNode> objectsInOrder,
        Map<String, ObjectNode> objectsByKey,
        List<ObjectNode> detailLinesInOrder,
        Map<String, ObjectNode> detailLinesByKey,
        List<ObjectNode> relationsInOrder) {
      this.objectsInOrder = objectsInOrder;
      this.objectsByKey = objectsByKey;
      this.detailLinesInOrder = detailLinesInOrder;
      this.detailLinesByKey = detailLinesByKey;
      this.relationsInOrder = relationsInOrder;
    }

    static CatalogIndex read(ObjectNode source, ArrayNode issues, ArrayNode isolated) {
      Map<String, ObjectNode> objects = index("objects", source.get("objects"), issues, isolated);
      Map<String, ObjectNode> detailLines =
          index("detailLines", source.get("detailLines"), issues, isolated);
      for (ObjectNode object : objects.values()) {
        if (!isDetailLineObject(object)) {
          continue;
        }
        String key = text(object, "key");
        if (detailLines.putIfAbsent(key, object) != null) {
          isolate(issues, isolated, object, "DUPLICATE_DETAIL_LINE_KEY");
        }
      }
      List<ObjectNode> relations = new ArrayList<>();
      appendRelations(relations, source.get("relations"));
      appendRelations(relations, source.get("links"));
      return new CatalogIndex(
          List.copyOf(objects.values()),
          Map.copyOf(objects),
          List.copyOf(detailLines.values()),
          Map.copyOf(detailLines),
          List.copyOf(relations));
    }

    private static Map<String, ObjectNode> index(
        String category, JsonNode source, ArrayNode issues, ArrayNode isolated) {
      Map<String, ObjectNode> indexed = new LinkedHashMap<>();
      if (!(source instanceof ArrayNode records)) {
        return indexed;
      }
      for (JsonNode candidate : records) {
        if (!(candidate instanceof ObjectNode object)) {
          continue;
        }
        String key = text(object, "key");
        if (key == null || key.isBlank() || indexed.putIfAbsent(key, object) != null) {
          isolate(issues, isolated, object, "DUPLICATE_OR_MISSING_" + category.toUpperCase() + "_KEY");
        }
      }
      return indexed;
    }

    private static void appendRelations(List<ObjectNode> target, JsonNode source) {
      if (!(source instanceof ArrayNode records)) {
        return;
      }
      for (JsonNode candidate : records) {
        if (candidate instanceof ObjectNode object) {
          target.add(object);
        }
      }
    }

    boolean isDocument(ObjectNode object) {
      return "DOCUMENT".equals(text(object, "kind"));
    }

    boolean isDetailLine(ObjectNode object) {
      return isDetailLineObject(object);
    }

    private static boolean isDetailLineObject(ObjectNode object) {
      return "DETAIL_LINE".equals(text(object, "kind"));
    }

    boolean hasObject(String key) {
      return objectsByKey.containsKey(key);
    }

    boolean isMechanismBackgroundEndpoint(ObjectNode relation) {
      return isMechanismBackgroundKey(text(relation, "from"))
          || isMechanismBackgroundKey(text(relation, "to"));
    }

    boolean isMechanismBackgroundKey(String key) {
      if (key == null) return false;
      ObjectNode object = objectsByKey.get(key);
      if (object != null) return isMechanismBackground(object);
      ObjectNode detailLine = detailLinesByKey.get(key);
      return detailLine != null && isMechanismBackground(detailLine);
    }

    boolean isDocumentKey(String key) {
      ObjectNode object = objectsByKey.get(key);
      return object != null && isDocument(object);
    }

    boolean hasDetailLine(String key) {
      return detailLinesByKey.containsKey(key);
    }

    boolean hasRelation(String key) {
      for (ObjectNode relation : relationsInOrder) {
        if (key.equals(text(relation, "key"))) {
          return true;
        }
      }
      return false;
    }

    List<ObjectNode> objectsInOrder() {
      return objectsInOrder;
    }

    List<ObjectNode> detailLinesInOrder() {
      return detailLinesInOrder;
    }

    List<ObjectNode> relationsInOrder() {
      return relationsInOrder;
    }
  }

  private static final class ParentIndex {
    private final Map<String, String> parentByLine;
    private final Set<String> conflictedLines;

    private ParentIndex(Map<String, String> parentByLine, Set<String> conflictedLines) {
      this.parentByLine = parentByLine;
      this.conflictedLines = conflictedLines;
    }

    static ParentIndex read(CatalogIndex catalog, ArrayNode issues, ArrayNode isolated) {
      Map<String, String> parents = new LinkedHashMap<>();
      Set<String> conflicts = new LinkedHashSet<>();
      for (ObjectNode document : catalog.objectsInOrder()) {
        if (!catalog.isDocument(document)) {
          continue;
        }
        String documentKey = text(document, "key");
        JsonNode references = document.get("detailLineRefs");
        if (!(references instanceof ArrayNode lineRefs)) {
          continue;
        }
        for (JsonNode reference : lineRefs) {
          if (!reference.isTextual() || !catalog.hasDetailLine(reference.textValue())) {
            issue(issues, documentKey, "DOCUMENT_DETAIL_LINE_REFERENCE_UNRESOLVED");
            continue;
          }
          register(parents, conflicts, reference.textValue(), documentKey, issues);
        }
      }
      for (ObjectNode line : catalog.detailLinesInOrder()) {
        String lineKey = text(line, "key");
        String documentRef = text(line, "documentRef");
        if (documentRef == null) {
          if (!parents.containsKey(lineKey)) {
            isolate(issues, isolated, line, "DETAIL_LINE_PARENT_UNRESOLVED");
          }
          continue;
        }
        if (!catalog.isDocumentKey(documentRef)) {
          isolate(issues, isolated, line, "DETAIL_LINE_PARENT_UNRESOLVED");
          continue;
        }
        register(parents, conflicts, lineKey, documentRef, issues);
      }
      for (String lineKey : conflicts) {
        parents.remove(lineKey);
        ObjectNode line = catalog.detailLinesByKey.get(lineKey);
        if (line != null) {
          isolate(issues, isolated, line, "DETAIL_LINE_PARENT_CONFLICT");
        }
      }
      return new ParentIndex(Map.copyOf(parents), Set.copyOf(conflicts));
    }

    private static void register(
        Map<String, String> parents,
        Set<String> conflicts,
        String lineKey,
        String documentKey,
        ArrayNode issues) {
      String prior = parents.putIfAbsent(lineKey, documentKey);
      if (prior != null && !prior.equals(documentKey)) {
        conflicts.add(lineKey);
        issue(issues, lineKey, "DETAIL_LINE_PARENT_CONFLICT");
      }
    }

    private static void issue(ArrayNode issues, String targetKey, String reasonCode) {
      ObjectNode issue = issues.addObject();
      issue.put("key", "projection-issue:" + reasonCode + ":" + targetKey);
      issue.put("category", "PROJECTION");
      issue.put("assessment", "NEEDS_REVIEW");
      issue.put("reasonCode", reasonCode);
      issue.put("targetKey", targetKey);
    }

    String parentOf(String lineKey) {
      return conflictedLines.contains(lineKey) ? null : parentByLine.get(lineKey);
    }
  }
}
