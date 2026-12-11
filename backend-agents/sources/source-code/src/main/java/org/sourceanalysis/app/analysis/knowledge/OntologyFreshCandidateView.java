package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Candidate-only display projection from a freshly verified v8 refinement input and catalog. */
public final class OntologyFreshCandidateView {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> COMPUTATION_TECHNICAL_CATEGORIES = Set.of(
      "queryResults", "queryFilters", "queryJoins", "queryGroups", "calls", "arguments",
      "transforms", "branches", "algorithmCoverage");
  private OntologyFreshCandidateView() {}

  /** Projects explicit saved addresses and fields; does not make semantic or admission decisions. */
  public static ObjectNode project(
      OntologyRefinementInput input, OntologyRefinementInput.EffectiveCatalog catalog) {
    return projectWire(input.toJson(), catalog.toJson());
  }

  /** Projects authenticated ENDPOINTS replacements before relations, graph and scopes are built. */
  public static ObjectNode projectWithReviewedRelations(
      OntologyRefinementInput input, OntologyRefinementInput.EffectiveCatalog catalog,
      List<OntologyReviewedRelationReplacement.VerifiedReplacement> replacements) {
    return projectWire(input.toJson(), OntologyReviewedRelationReplacement.apply(input, catalog, replacements),
        OntologyReviewedRelationReplacement.canonicalReplacements(replacements));
  }

  private static ObjectNode projectWire(ObjectNode wire, ObjectNode effectiveInput) {
    return projectWire(wire, effectiveInput, Map.of());
  }

  private static ObjectNode projectWire(ObjectNode wire, ObjectNode effectiveInput,
      Map<String, OntologyReviewedRelationReplacement.VerifiedReplacement> replacements) {
    if (!wire.path("sourceBasis").equals(effectiveInput.path("sourceBasis"))
        || !wire.path("scope").equals(effectiveInput.path("scope"))
        || !wire.path("baseCheckpoint").equals(effectiveInput.path("baseCheckpoint"))) {
      throw new IllegalArgumentException("FRESH_CANDIDATE_BINDING_INVALID");
    }
    ObjectNode derived = JSON.objectNode().put("schemaVersion", "ontology-derived-view-v1");
    derived.set("sourceBasis", wire.path("sourceBasis").deepCopy());
    ObjectNode effective = derived.putObject("effectiveCatalog");
    ArrayNode objects = effective.putArray("objects");
    ArrayNode relations = effective.putArray("relations");
    ArrayNode records = effective.putArray("records");
    effective.putArray("scopes");
    effective.putArray("scenarios");
    ObjectNode graph = effective.putObject("overviewGraph");
    ArrayNode nodes = graph.putArray("nodes");
    ArrayNode edges = graph.putArray("edges");
    ArrayNode issues = derived.putArray("issues");
    derived.putArray("aliases");
    derived.putArray("memberEvidence");
    derived.putArray("dispositions");
    Map<Address, Entry> directory = new LinkedHashMap<>();
    Map<String, OntologyUseKind> taskKinds = new LinkedHashMap<>();
    Map<String, ObjectNode> sourceMaps = new LinkedHashMap<>();
    for (JsonNode row : wire.path("sourceMaps")) {
      if (!(row.path("value") instanceof ObjectNode map)
          || !row.path("ref").isTextual()
          || sourceMaps.putIfAbsent(row.path("ref").asText(), map) != null)
        throw new IllegalArgumentException("FRESH_CANDIDATE_SOURCE_MAP_INVALID");
    }
    Map<String, ObjectNode> outcomeMaps = new LinkedHashMap<>();
    Map<String, JsonNode> referenceResolutions = new LinkedHashMap<>();
    for (JsonNode raw : wire.path("records")) {
      if (!"CANONICAL_PUBLICATION".equals(raw.path("sourceKind").asText())
          || !(raw.path("payload") instanceof ObjectNode payload)) continue;
      String taskRef = raw.path("taskRef").asText();
      String outcomeRef = "canonical-outcome:" + taskRef;
      for (JsonNode sourceRef : raw.path("sourceMapRefs")) {
        if (outcomeRef.equals(sourceRef.asText()) && sourceMaps.containsKey(outcomeRef))
          outcomeMaps.put(taskRef, sourceMaps.get(outcomeRef));
      }
      String fingerprint = raw.path("responseFingerprint").asText();
      String actual = OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(payload).copyToByteArray());
      if (!actual.equals(fingerprint)) throw new IllegalArgumentException("FRESH_CANDIDATE_RESPONSE_DRIFT");
      JsonNode resolution = raw.path("programResolution");
      if (!resolution.isObject()) resolution = raw.path("privateMetadata").path("referenceResolution");
      if (resolution.isObject()) {
        ObjectNode sourceMap = outcomeMaps.get(taskRef);
        if (sourceMap == null
            || !"ontology-reference-resolution-v1".equals(resolution.path("schemaVersion").asText())
            || !taskRef.equals(resolution.path("taskRef").asText())
            || !fingerprint.equals(resolution.path("responseFingerprint").asText())
            || !OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(sourceMap).copyToByteArray())
                .equals(resolution.path("sourceMapSha256").asText())
            || !resolution.path("relations").isObject())
          throw new IllegalArgumentException("FRESH_CANDIDATE_REFERENCE_RESOLUTION_DRIFT");
        referenceResolutions.put(taskRef, resolution);
      }
      OntologyUseKind kind = OntologyUseKind.valueOf(raw.path("kind").asText());
      taskKinds.put(taskRef, kind);
      List<OntologyRecordRef> entries = OntologyUsePrerequisites.completeRecordDirectory(taskRef, kind, payload);
      for (OntologyRecordRef record : entries) {
        Address address = new Address(record.taskRef(), record.category(), record.path());
        JsonNode value = payload.at(record.path());
        if (!(value instanceof ObjectNode object)) continue;
        ObjectNode identity = JSON.objectNode().put("sourceKind", "CURRENT_CANONICAL_RECORD_V1")
            .put("taskRef", taskRef).put("category", record.category())
            .put("path", record.path()).put("responseFingerprint", fingerprint);
        String key = "raw-record-v1-" + OntologyPublicationSupport.sha256Hex(
            CANONICAL.encodeCanonical(identity).copyToByteArray());
        if (directory.putIfAbsent(address, new Entry(key, object.deepCopy())) != null)
          throw new IllegalArgumentException("FRESH_CANDIDATE_ADDRESS_DUPLICATE");
      }
    }
    Map<String, ObjectNode> objectByKey = new LinkedHashMap<>();
    for (var entry : directory.entrySet()) {
      if (!"entities".equals(entry.getKey().category())) continue;
      ObjectNode object = projected(entry.getValue(), "objects");
      object.putArray("properties");
      object.putArray("identities");
      objects.add(object);
      objectByKey.put(entry.getValue().key(), object);
      nodes.add(graphNode(object));
    }
    for (var entry : directory.entrySet()) {
      if (!"entities".equals(entry.getKey().category())) continue;
      JsonNode parentRef = entry.getValue().value().path("parentEntity");
      if (parentRef.isObject() && "RESOLVED".equals(parentRef.path("state").asText())) {
        String parent = resolve(directory, parentRef);
        ObjectNode object = objectByKey.get(entry.getValue().key());
        if (parent != null && objectByKey.containsKey(parent)) object.put("parentRef", parent);
        else issue(issues, entry.getValue().key(), "PARENT_REFERENCE_UNRESOLVED");
      }
    }
    for (var entry : directory.entrySet()) {
      Address address = entry.getKey();
      if ("entities".equals(address.category())) continue;
      Entry original = entry.getValue();
      String category = category(address.category());
      if (category == null) {
        if (taskKinds.get(address.taskRef()) != OntologyUseKind.COMPUTATION
            || !COMPUTATION_TECHNICAL_CATEGORIES.contains(address.category()))
          issue(issues, original.key(), "UNPROJECTED_REGISTERED_" + address.category());
        continue;
      }
      ObjectNode row = projected(original, category);
      if ("properties".equals(category) || "identities".equals(category)) {
        String owner = resolve(directory, original.value().path("ownerEntityRef"));
        if (owner == null) owner = referenceDetailOwner(directory, outcomeMaps, address);
        if (owner != null && objectByKey.containsKey(owner)) {
          row.put("ownerRef", owner);
          objectByKey.get(owner).withArray(category).add(row.deepCopy());
        } else issue(issues, original.key(), "OWNER_REFERENCE_UNRESOLVED");
      } else if ("relations".equals(category)) {
        attachReferenceBinding(directory, address, row);
        JsonNode resolution = referenceResolutions.get(address.taskRef());
        JsonNode endpoints = resolution == null ? original.value() : resolution.path("relations").path(address.path());
        String from = resolve(directory, endpoints.path("fromEntityRef"));
        String to = resolve(directory, endpoints.path("toEntityRef"));
        if (from != null && to != null && objectByKey.containsKey(from) && objectByKey.containsKey(to)) {
          row.put("from", from).put("to", to);
          var replacement = replacements.get(original.key());
          if (replacement != null) {
            row = OntologyReviewedRelationReplacement.applyCanonical(row, replacement);
            from = row.path("from").asText(); to = row.path("to").asText();
            if (!objectByKey.containsKey(from) || !objectByKey.containsKey(to))
              throw new IllegalArgumentException("FRESH_CANDIDATE_REPLACEMENT_ENDPOINT_INVALID");
          }
          relations.add(row.deepCopy());
          edges.addObject().put("relationKey", original.key()).put("from", from).put("to", to);
        } else issue(issues, original.key(), "RELATION_ENDPOINT_UNRESOLVED");
      }
      records.add(row);
    }
    List<ObjectNode> lines = new ArrayList<>();
    for (String collection : List.of("objects", "detailLines")) {
      for (JsonNode value : effectiveInput.path(collection)) {
        if (!(value instanceof ObjectNode row)) continue;
        ObjectNode copy = row.deepCopy();
        if ("detailLines".equals(collection) || "DETAIL_LINE".equals(copy.path("kind").asText())) {
          lines.add(copy);
          continue;
        }
        objects.add(copy);
        objectByKey.put(copy.path("key").asText(), copy);
        nodes.add(graphNode(copy));
      }
    }
    Map<String, String> lineOwners = new LinkedHashMap<>();
    for (ObjectNode line : lines) {
      String lineKey = line.path("key").asText();
      String parent = line.path("documentRef").asText();
      ObjectNode owner = objectByKey.get(parent);
      if (owner == null || lineKey.isBlank() || lineOwners.putIfAbsent(lineKey, parent) != null) {
        issue(issues, lineKey, "DETAIL_LINE_PARENT_UNRESOLVED");
        continue;
      }
      owner.withArray("detailLines").add(line.deepCopy());
      ObjectNode record = line.deepCopy();
      record.put("kind", "objects");
      records.add(record);
    }
    for (JsonNode value : effectiveInput.path("relations")) {
      if (!(value instanceof ObjectNode row)) continue;
      ObjectNode copy = row.deepCopy();
      String originalFrom = copy.path("from").asText();
      String originalTo = copy.path("to").asText();
      String from = lineOwners.getOrDefault(originalFrom, originalFrom);
      String to = lineOwners.getOrDefault(originalTo, originalTo);
      if (objectByKey.containsKey(from) && objectByKey.containsKey(to)) {
        relations.add(copy.deepCopy());
        ObjectNode edge = edges.addObject().put("relationKey", copy.path("key").asText())
            .put("from", from).put("to", to)
            .put("originalFrom", originalFrom).put("originalTo", originalTo);
        if (lineOwners.containsKey(originalFrom)) edge.put("lineRef", originalFrom);
        else if (lineOwners.containsKey(originalTo)) edge.put("lineRef", originalTo);
      } else issue(issues, copy.path("key").asText(), "RELATION_ENDPOINT_UNRESOLVED");
      copy.put("kind", "relations");
      records.add(copy);
    }
    for (String kind : List.of("actions", "rules", "measures", "metrics", "dimensions", "processes", "effects")) {
      for (JsonNode value : effectiveInput.path(kind)) {
        if (!(value instanceof ObjectNode row)) continue;
        ObjectNode copy = row.deepCopy();
        copy.put("kind", kind);
        if ("metrics".equals(kind)) applyMetricDisplay(copy);
        records.add(copy);
      }
    }
    addSourceScopes(wire, directory, objects, relations, graph, effective.withArray("scopes"), issues);
    int objectIndex = 0;
    for (JsonNode object : objects) {
      ObjectNode record = ((ObjectNode) object).deepCopy();
      record.put("kind", "objects");
      records.insert(objectIndex++, record);
    }
    ObjectNode presentation = derived.putObject("presentationData");
    ObjectNode normalized = presentation.putObject("normalizedRecords");
    for (String kind : List.of("objects", "relations", "properties", "actions", "rules", "measures", "metrics", "dimensions", "processes", "effects")) {
      ArrayNode values = normalized.putArray(kind);
      if ("objects".equals(kind)) objects.forEach(row -> values.add(row.deepCopy()));
      else for (JsonNode row : records) if (kind.equals(row.path("kind").asText())) values.add(row.deepCopy());
    }
    return derived;
  }

  /** Applies the producer-v9 LOCAL detail display policy without changing the v8 projection. */
  public static ObjectNode projectWithLocalDetailContent(
      OntologyRefinementInput input, OntologyRefinementInput.EffectiveCatalog catalog) {
    ObjectNode wire = input.toJson();
    return applyLocalDetailContent(projectWire(wire, catalog.toJson()), wire);
  }

  /** Builds a candidate-only display from a freshly verified scoped catalog and its actual priors. */
  public static ObjectNode projectPublishedCatalog(OntologyScopedCatalogCheckpoint checkpoint) {
    ObjectNode wire = JSON.objectNode();
    wire.set("sourceBasis", OntologyPublicationSupport.metadataNode(checkpoint.sourceBasis()));
    ObjectNode scope = wire.putObject("scope");
    ArrayNode refs = scope.putArray("taskRefs");
    checkpoint.verifiedScopedSelection().finalTaskRefs().forEach(refs::add);
    wire.set("baseCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint.checkpoint()));
    ArrayNode records = wire.putArray("records");
    ArrayNode sourceMaps = wire.putArray("sourceMaps");
    Set<String> seen = new LinkedHashSet<>();
    Set<String> scoped = new LinkedHashSet<>(checkpoint.verifiedScopedSelection().finalTaskRefs());
    for (var prior : checkpoint.verifiedPrerequisites()) {
      for (OntologyUsePublishedOutcome outcome : prior.publishedOutcomes())
        if (scoped.contains(outcome.taskRef())) addPublishedOutcome(outcome, seen, records, sourceMaps);
    }
    for (OntologyUsePublishedOutcome outcome : checkpoint.publishedOutcomes())
      addPublishedOutcome(outcome, seen, records, sourceMaps);
    ObjectNode effective = JSON.objectNode();
    effective.set("sourceBasis", wire.path("sourceBasis").deepCopy());
    effective.set("scope", scope.deepCopy());
    effective.set("baseCheckpoint", wire.path("baseCheckpoint").deepCopy());
    return applyLocalDetailContent(projectWire(wire, effective), wire);
  }

  /** Builds a candidate-only view from the actual verified LOCAL stage. */
  public static ObjectNode projectPublishedLocal(OntologyUseCheckpoint checkpoint) {
    if (checkpoint.verifiedScopedSelection() == null
        || checkpoint.verifiedCheckpointReceipt() == null
        || checkpoint.verifiedEvidenceReceipt() == null) {
      throw new IllegalArgumentException("FRESH_CANDIDATE_BINDING_INVALID");
    }
    ObjectNode wire = JSON.objectNode();
    wire.set("sourceBasis", OntologyPublicationSupport.metadataNode(checkpoint.sourceBasis()));
    ObjectNode scope = wire.putObject("scope");
    ArrayNode refs = scope.putArray("taskRefs");
    checkpoint.verifiedScopedSelection().finalTaskRefs().forEach(refs::add);
    wire.set("baseCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint.checkpoint()));
    ArrayNode records = wire.putArray("records");
    ArrayNode sourceMaps = wire.putArray("sourceMaps");
    Set<String> seen = new LinkedHashSet<>();
    for (OntologyUsePublishedOutcome outcome : checkpoint.publishedOutcomes()) {
      if (outcome.kind() != OntologyUseKind.LOCAL
          || !checkpoint.verifiedScopedSelection().stageTaskRefs().contains(outcome.taskRef()))
        throw new IllegalArgumentException("FRESH_CANDIDATE_BINDING_INVALID");
      addPublishedOutcome(outcome, seen, records, sourceMaps);
    }
    if (!seen.equals(new LinkedHashSet<>(checkpoint.verifiedScopedSelection().stageTaskRefs())))
      throw new IllegalArgumentException("FRESH_CANDIDATE_BINDING_INVALID");
    ObjectNode effective = JSON.objectNode();
    effective.set("sourceBasis", wire.path("sourceBasis").deepCopy());
    effective.set("scope", scope.deepCopy());
    effective.set("baseCheckpoint", wire.path("baseCheckpoint").deepCopy());
    return applyLocalDetailContent(projectWire(wire, effective), wire);
  }

  private static void addPublishedOutcome(
      OntologyUsePublishedOutcome outcome, Set<String> seen, ArrayNode records, ArrayNode sourceMaps) {
    if (!seen.add(outcome.taskRef())) throw new IllegalArgumentException("FRESH_CANDIDATE_ADDRESS_DUPLICATE");
    ObjectNode record = records.addObject().put("sourceKind", "CANONICAL_PUBLICATION")
        .put("taskRef", outcome.taskRef()).put("kind", outcome.kind().name())
        .put("responseFingerprint", outcome.responseFingerprint());
    if (outcome.response().isPresent()) {
      record.set("payload", outcome.response().get().toJson());
      if (org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse.hasProgramResolvedEndpoints(outcome.response().get().schemaVersion()))
        record.set("programResolution", org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse
            .resolveReferenceEndpoints(outcome.response().get(), outcome.sourceMap()).toJson());
    } else record.putNull("payload");
    ArrayNode sourceRefs = record.putArray("sourceMapRefs");
    ObjectNode sourceMap = outcome.sourceMap();
    if (sourceMap != null) {
      String ref = "canonical-outcome:" + outcome.taskRef();
      sourceMaps.addObject().put("ref", ref).set("value", sourceMap);
      sourceRefs.add(ref);
    }
  }

  private static ObjectNode applyLocalDetailContent(ObjectNode derived, ObjectNode wire) {
    ObjectNode effective = (ObjectNode) derived.path("effectiveCatalog");
    Map<Address, String> localEntities = new LinkedHashMap<>();
    Map<Address, ObjectNode> definitions = new LinkedHashMap<>();
    for (JsonNode raw : wire.path("records")) {
      if (!"CANONICAL_PUBLICATION".equals(raw.path("sourceKind").asText())
          || !"LOCAL".equals(raw.path("kind").asText())
          || !(raw.path("payload") instanceof ObjectNode payload)) continue;
      String task = raw.path("taskRef").asText();
      String fingerprint = raw.path("responseFingerprint").asText();
      for (OntologyRecordRef record :
          OntologyUsePrerequisites.completeRecordDirectory(task, OntologyUseKind.LOCAL, payload)) {
        if (!"entities".equals(record.category())
            || !(payload.at(record.path()) instanceof ObjectNode definition)) continue;
        Address address = new Address(task, record.category(), record.path());
        ObjectNode identity = JSON.objectNode().put("sourceKind", "CURRENT_CANONICAL_RECORD_V1")
            .put("taskRef", task).put("category", record.category())
            .put("path", record.path()).put("responseFingerprint", fingerprint);
        localEntities.put(address, "raw-record-v1-" + OntologyPublicationSupport.sha256Hex(
            CANONICAL.encodeCanonical(identity).copyToByteArray()));
        definitions.put(address, definition);
      }
    }
    Map<String, ObjectNode> objects = new LinkedHashMap<>();
    for (JsonNode row : effective.path("objects")) {
      if (row instanceof ObjectNode object) objects.put(object.path("key").asText(), object);
    }
    // Follow all valid parent references for cycle detection, including non-DETAIL entities.
    Map<Address, Address> parents = new LinkedHashMap<>();
    for (var entry : definitions.entrySet()) {
      JsonNode parent = entry.getValue().path("parentEntity");
      JsonNode ref = parent.path("ref");
      Address target = new Address(ref.path("taskRef").asText(),
          ref.path("category").asText(), ref.path("path").asText());
      if ("RESOLVED".equals(parent.path("state").asText())
          && "entities".equals(target.category())
          && entry.getKey().taskRef().equals(target.taskRef())
          && localEntities.containsKey(target)
          && objects.containsKey(localEntities.get(target))) {
        parents.put(entry.getKey(), target);
      }
    }
    Map<String, String> lineOwners = new LinkedHashMap<>();
    for (var entry : definitions.entrySet()) {
      Address address = entry.getKey();
      if (!"DETAIL".equals(entry.getValue().path("role").asText())
          || !parents.containsKey(address) || hasParentCycle(address, parents)) continue;
      String line = localEntities.get(address);
      String parent = localEntities.get(parents.get(address));
      if (objects.containsKey(line) && objects.containsKey(parent)) lineOwners.put(line, parent);
    }
    if (lineOwners.isEmpty()) return derived;

    // Populate child lines first so nested detail definitions remain complete.
    Set<String> populated = new LinkedHashSet<>();
    for (String line : lineOwners.keySet()) populateDetail(line, lineOwners, objects, populated);
    // The renderer resolves detail IDs through the flat records directory.
    for (JsonNode value : effective.path("records")) {
      if (!(value instanceof ObjectNode record)) continue;
      String key = record.path("key").asText();
      ObjectNode object = objects.get(key);
      if (lineOwners.containsKey(key) && object != null && object.has("detailLines"))
        record.set("detailLines", object.path("detailLines").deepCopy());
    }
    ArrayNode mainObjects = JSON.arrayNode();
    for (JsonNode row : effective.path("objects"))
      if (!lineOwners.containsKey(row.path("key").asText())) mainObjects.add(row);
    effective.set("objects", mainObjects);

    ObjectNode graph = (ObjectNode) effective.path("overviewGraph");
    remapGraph(graph, lineOwners, null);
    for (JsonNode scope : effective.path("scopes")) {
      JsonNode scopedGraph = scope.path("view").path("graph");
      if (scopedGraph instanceof ObjectNode object) remapGraph(object, lineOwners, graph);
    }
    ArrayNode normalizedObjects = JSON.arrayNode();
    mainObjects.forEach(row -> normalizedObjects.add(row.deepCopy()));
    ((ObjectNode) derived.path("presentationData").path("normalizedRecords"))
        .set("objects", normalizedObjects);
    return derived;
  }

  private static boolean hasParentCycle(Address start, Map<Address, Address> parents) {
    Set<Address> visited = new LinkedHashSet<>();
    Address current = start;
    while (current != null) {
      if (!visited.add(current)) return true;
      current = parents.get(current);
    }
    return false;
  }

  private static void populateDetail(
      String line, Map<String, String> owners, Map<String, ObjectNode> objects,
      Set<String> populated) {
    if (!populated.add(line)) return;
    for (var child : owners.entrySet())
      if (line.equals(child.getValue())) populateDetail(child.getKey(), owners, objects, populated);
    objects.get(owners.get(line)).withArray("detailLines").add(objects.get(line).deepCopy());
  }

  private static String displayOwner(String key, Map<String, String> owners) {
    while (owners.containsKey(key)) key = owners.get(key);
    return key;
  }

  private static void remapGraph(
      ObjectNode graph, Map<String, String> owners, ObjectNode overview) {
    Set<String> selected = new LinkedHashSet<>();
    for (JsonNode node : graph.path("nodes"))
      selected.add(displayOwner(node.path("key").asText(), owners));
    for (JsonNode value : graph.path("edges")) {
      if (!(value instanceof ObjectNode edge)) continue;
      String from = edge.path("from").asText();
      String to = edge.path("to").asText();
      if (owners.containsKey(from) || owners.containsKey(to)) {
        if (!edge.has("originalFrom")) edge.put("originalFrom", from);
        if (!edge.has("originalTo")) edge.put("originalTo", to);
        if (!edge.has("lineRef")) edge.put("lineRef", owners.containsKey(from) ? from : to);
        edge.put("from", displayOwner(from, owners)).put("to", displayOwner(to, owners));
      }
      selected.add(edge.path("from").asText());
      selected.add(edge.path("to").asText());
    }
    ArrayNode nodes = JSON.arrayNode();
    JsonNode source = overview == null ? graph.path("nodes") : overview.path("nodes");
    for (JsonNode node : source)
      if (!owners.containsKey(node.path("key").asText())
          && selected.contains(node.path("key").asText())) nodes.add(node.deepCopy());
    graph.set("nodes", nodes);
  }

  private static ObjectNode projected(Entry entry, String kind) {
    ObjectNode value = entry.value().deepCopy();
    value.put("key", entry.key()).put("id", entry.key()).put("kind", kind);
    if (value.path("businessName").isTextual()) value.set("name", value.path("businessName").deepCopy());
    if ("metrics".equals(kind)) applyMetricDisplay(value);
    if (value.path("responsibility").isTextual()) value.set("description", value.path("responsibility").deepCopy());
    if (value.path("carrier").isObject()) value.set("field", value.path("carrier").deepCopy());
    value.put("candidateState", "CANDIDATE").put("adoptionState", "NOT_ADOPTED")
        .put("sourceReviewState", "UNREVIEWED").put("formalState", "NOT_FORMALLY_ADMITTED");
    value.put("candidate", true).put("adopted", false).put("sourceReviewed", false).put("formallyAdmitted", false);
    return value;
  }

  private static void applyMetricDisplay(ObjectNode value) {
    if ((!value.path("name").isTextual() || value.path("name").asText().isBlank())
        && value.path("businessQuestion").isTextual()
        && !value.path("businessQuestion").asText().isBlank()) {
      value.set("name", value.path("businessQuestion").deepCopy());
    }
    if (value.path("formulaLabel").isTextual() && !value.path("formulaLabel").asText().isBlank()) return;
    JsonNode formula = value.path("formula");
    JsonNode expression = formula.path("expression");
    if ((!expression.isTextual() || expression.asText().isBlank())
        && "KNOWN".equals(formula.path("sourceExpression").path("state").asText())) {
      expression = formula.path("sourceExpression").path("value");
    }
    if (expression.isTextual() && !expression.asText().isBlank())
      value.set("formulaLabel", expression.deepCopy());
  }

  private static ObjectNode graphNode(ObjectNode record) {
    ObjectNode node = JSON.objectNode().put("key", record.path("key").asText());
    for (String field : List.of("name", "businessName", "kind"))
      if (record.has(field)) node.set(field, record.path(field).deepCopy());
    return node;
  }

  private static String resolve(Map<Address, Entry> directory, JsonNode value) {
    if (value.path("state").asText().equals("RESOLVED")) value = value.path("ref");
    if (!value.isObject()) return null;
    Entry entry = directory.get(new Address(value.path("taskRef").asText(),
        value.path("category").asText(), value.path("path").asText()));
    return entry == null ? null : entry.key();
  }

  private static String referenceDetailOwner(
      Map<Address, Entry> directory, Map<String, ObjectNode> outcomeMaps, Address address) {
    String[] path = address.path().split("/", -1);
    if (path.length < 4 || !"entityDetails".equals(path[1])) return null;
    String entityKey = path[2].replace("~1", "/").replace("~0", "~");
    ObjectNode map = outcomeMaps.get(address.taskRef());
    if (map == null) return null;
    JsonNode owner = map.path("useFirstEntityCatalog").path(entityKey);
    if (!"entities".equals(owner.path("category").asText())) return null;
    return resolve(directory, owner);
  }

  private static void attachReferenceBinding(
      Map<Address, Entry> directory, Address relationAddress, ObjectNode relation) {
    String path = relationAddress.path();
    if (!(path.startsWith("/comparisons/") || path.startsWith("/linkResults/"))
        || !path.endsWith("/relation")) return;
    String bindingPath = path.substring(0, path.length() - "/relation".length());
    for (String category : List.of("reference", "handoff", "linkAssessment")) {
      Entry sibling = directory.get(new Address(
          relationAddress.taskRef(), category, bindingPath + "/" + category));
      if (sibling != null) relation.set(category, sibling.value().deepCopy());
    }
  }

  private static void addSourceScopes(
      ObjectNode wire, Map<Address, Entry> directory, ArrayNode objects, ArrayNode relations,
      ObjectNode graph, ArrayNode scopes, ArrayNode issues) {
    Map<String, ObjectNode> visibleRelations = new LinkedHashMap<>();
    for (JsonNode relation : relations)
      if (relation instanceof ObjectNode object) visibleRelations.put(object.path("key").asText(), object);
    Set<String> visibleObjects = new LinkedHashSet<>();
    for (JsonNode object : objects) visibleObjects.add(object.path("key").asText());
    for (JsonNode taskNode : wire.path("scope").path("taskRefs")) {
      if (!taskNode.isTextual()) continue;
      String task = taskNode.textValue();
      Set<String> processes = new LinkedHashSet<>();
      Set<String> actions = new LinkedHashSet<>();
      for (var entry : directory.entrySet()) {
        if (!task.equals(entry.getKey().taskRef())) continue;
        JsonNode name = entry.getValue().value().path("businessName");
        if (!name.isTextual() || name.textValue().isBlank()) continue;
        if ("processes".equals(entry.getKey().category())) processes.add(name.textValue());
        if ("actions".equals(entry.getKey().category())) actions.add(name.textValue());
      }
      Set<String> labels = processes.isEmpty() ? actions : processes;
      if (labels.size() != 1) {
        if (!labels.isEmpty()) issue(issues, "source-scope:" + OntologyPublicationSupport.sha256Hex(
            task.getBytes(java.nio.charset.StandardCharsets.UTF_8)), "SOURCE_SCOPE_LABEL_AMBIGUOUS");
        continue;
      }
      ObjectNode scope = scopes.addObject();
      scope.put("key", "source-scope:" + OntologyPublicationSupport.sha256Hex(
          task.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
      scope.put("name", labels.iterator().next());
      ArrayNode recordRefs = scope.putArray("records");
      ArrayNode objectRefs = scope.putArray("objects");
      ArrayNode relationRefs = scope.putArray("relationRefs");
      Set<String> objectKeys = new LinkedHashSet<>();
      Set<String> relationKeys = new LinkedHashSet<>();
      for (var entry : directory.entrySet()) {
        if (!task.equals(entry.getKey().taskRef())) continue;
        String key = entry.getValue().key();
        recordRefs.add(key);
        if ("entities".equals(entry.getKey().category()) && visibleObjects.contains(key)) objectKeys.add(key);
        if ("relations".equals(entry.getKey().category())) {
          relationRefs.add(key);
          relationKeys.add(key);
          ObjectNode relation = visibleRelations.get(key);
          if (relation != null) {
            for (String field : List.of("from", "to")) {
              String endpoint = relation.path(field).asText();
              if (visibleObjects.contains(endpoint)) objectKeys.add(endpoint);
            }
          }
        }
      }
      objectKeys.forEach(objectRefs::add);
      ObjectNode scopedGraph = scope.putObject("view").putObject("graph");
      ArrayNode selectedNodes = scopedGraph.putArray("nodes");
      ArrayNode selectedEdges = scopedGraph.putArray("edges");
      Set<String> graphNodeKeys = new LinkedHashSet<>(objectKeys);
      for (JsonNode edge : graph.path("edges")) {
        if (!relationKeys.contains(edge.path("relationKey").asText())) continue;
        selectedEdges.add(edge.deepCopy());
        graphNodeKeys.add(edge.path("from").asText());
        graphNodeKeys.add(edge.path("to").asText());
      }
      for (JsonNode node : graph.path("nodes"))
        if (graphNodeKeys.contains(node.path("key").asText())) selectedNodes.add(node.deepCopy());
    }
  }

  private static String category(String source) {
    return switch (source) {
      case "properties", "identities", "relations", "actions", "rules", "measures", "metrics", "dimensions", "processes", "effects" -> source;
      default -> null;
    };
  }

  private static void issue(ArrayNode issues, String key, String code) {
    issues.addObject().put("recordRef", key).put("code", code);
  }

  private record Address(String taskRef, String category, String path) {}
  private record Entry(String key, ObjectNode value) {}
}
