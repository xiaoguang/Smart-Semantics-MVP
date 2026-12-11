package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Immutable, schema-validated use-first response with canonical persistence bytes. */
public final class OntologyUseResponse {
  private static final CanonicalJsonCodec CANONICAL_JSON = new CanonicalJsonCodec();
  private static final Map<String, OntologyUseKind> KNOWN_SCHEMAS = knownSchemas();

  private final ObjectNode value;
  private final ImmutableBytes canonicalJson;
  private final OntologyUseKind kind;
  private final String taskRef;
  private final String schemaVersion;

  private OntologyUseResponse(
      ObjectNode value,
      ImmutableBytes canonicalJson,
      OntologyUseKind kind,
      String taskRef,
      String schemaVersion) {
    this.value = value;
    this.canonicalJson = canonicalJson;
    this.kind = kind;
    this.taskRef = taskRef;
    this.schemaVersion = schemaVersion;
  }

  /** Parses one strict transport JSON response and validates its exact known use-first schema. */
  public static OntologyUseResponse parse(ImmutableBytes utf8Json, JsonNode schemaJson) {
    Objects.requireNonNull(utf8Json, "utf8Json");
    SchemaIdentity identity = schemaIdentity(schemaJson);
    JsonNode parsed = CANONICAL_JSON.parseStrictJson(utf8Json);
    return fromParsed(parsed, schemaJson, identity);
  }

  /** Reopens canonical persisted bytes only after proving canonicality and schema validity. */
  public static OntologyUseResponse reopen(ImmutableBytes canonicalUtf8Json, JsonNode schemaJson) {
    Objects.requireNonNull(canonicalUtf8Json, "canonicalUtf8Json");
    SchemaIdentity identity = schemaIdentity(schemaJson);
    JsonNode parsed = CANONICAL_JSON.parseCanonical(canonicalUtf8Json);
    return fromParsed(parsed, schemaJson, identity);
  }

  public OntologyUseKind kind() {
    return kind;
  }

  public String taskRef() {
    return taskRef;
  }

  /** The exact recognized schema $id; it is not a model-authored root field. */
  public String schemaVersion() {
    return schemaVersion;
  }

  /** Returns a defensive response copy. */
  public ObjectNode toJson() {
    return value.deepCopy();
  }

  /** Returns defensive canonical persistence bytes. */
  public ImmutableBytes canonicalJson() {
    return ImmutableBytes.copyOf(canonicalJson.copyToByteArray());
  }

  /** Program-only resolution; the original schema-validated response is never rewritten. */
  public static ReferenceResolution resolveReferenceV3(
      OntologyUseResponse raw, ObjectNode verifiedSourceMap) {
    if (raw == null || !"urn:sourceanalysis:ontology-reference-response-v3".equals(raw.schemaVersion()))
      throw new IllegalArgumentException("REFERENCE_V3_RESOLUTION_INVALID");
    return resolveReferenceEndpoints(raw, verifiedSourceMap);
  }

  public static boolean hasProgramResolvedEndpoints(String schemaVersion) {
    return "urn:sourceanalysis:ontology-reference-response-v3".equals(schemaVersion)
        || ReferenceReadingCapability.SELECTED_ENDPOINTS_WITH_QUOTES.referenceProtocol().equals(schemaVersion);
  }

  /** Resolves the selected pair without changing the model's raw answer or its quote protocol. */
  public static ReferenceResolution resolveReferenceEndpoints(
      OntologyUseResponse raw, ObjectNode verifiedSourceMap) {
    Objects.requireNonNull(raw, "raw reference response");
    Objects.requireNonNull(verifiedSourceMap, "verified source map");
    if (!hasProgramResolvedEndpoints(raw.schemaVersion()))
      throw new IllegalArgumentException("REFERENCE_V3_RESOLUTION_INVALID");
    boolean sourceUnitEvidence = "urn:sourceanalysis:ontology-reference-response-v3".equals(raw.schemaVersion());
    JsonNode entities = verifiedSourceMap.path("useFirstEntityCatalog");
    JsonNode scenes = verifiedSourceMap.path("useFirstEndpointCatalog");
    JsonNode units = sourceUnitEvidence ? verifiedSourceMap.path("issuedEvidenceUnits")
        : com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    if (!entities.isObject() || !scenes.isObject() || !units.isObject())
      throw new IllegalArgumentException("REFERENCE_V3_RESOLUTION_INVALID");
    boolean source = "SOURCE_SELECTION".equals(raw.value.path("kindVariant").asText());
    if (!source && !"GENERAL_LINK".equals(raw.value.path("kindVariant").asText()))
      throw new IllegalArgumentException("REFERENCE_V3_RESOLUTION_INVALID");
    String root = source ? "comparisons" : "linkResults";
    ObjectNode endpoints = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    var sceneEntries = raw.value.path(root).fields();
    while (sceneEntries.hasNext()) {
      var sceneEntry = sceneEntries.next();
      JsonNode issuedScene = scenes.path(sceneEntry.getKey());
      if (!issuedScene.isObject()) throw new IllegalArgumentException("REFERENCE_V3_RESOLUTION_INVALID");
      JsonNode bindings = sceneEntry.getValue().path("bindings");
      if (!bindings.isArray()) throw new IllegalArgumentException("REFERENCE_V3_RESOLUTION_INVALID");
      for (int index = 0; index < bindings.size(); index++) {
        JsonNode binding = bindings.get(index);
        String first = binding.path(source ? "sourceEntityKey" : "leftEntityKey").asText();
        String second = binding.path(source ? "currentEntityKey" : "rightEntityKey").asText();
        JsonNode a = issuedScene.path(source ? "candidateDefinitions" : "leftDefinitions").path(first);
        JsonNode b = issuedScene.path(source ? "currentDefinitions" : "rightDefinitions").path(second);
        if (!a.isObject() || !b.isObject() || !a.equals(entities.path(first))
            || !b.equals(entities.path(second)))
          throw new IllegalArgumentException("REFERENCE_V3_RESOLUTION_INVALID");
        OntologyRecordRef firstRef = typedEntity(a), secondRef = typedEntity(b);
        String direction = binding.path("relation").path("direction").asText();
        if (!Set.of("FIRST_TO_SECOND", "SECOND_TO_FIRST").contains(direction))
          throw new IllegalArgumentException("REFERENCE_V3_RESOLUTION_INVALID");
        String path = "/" + root + "/" + pointerToken(sceneEntry.getKey())
            + "/bindings/" + index + "/relation";
        ObjectNode row = endpoints.putObject(path);
        row.set("fromEntityRef", ("FIRST_TO_SECOND".equals(direction) ? firstRef : secondRef).toJson());
        row.set("toEntityRef", ("FIRST_TO_SECOND".equals(direction) ? secondRef : firstRef).toJson());
      }
    }
    ObjectNode evidence = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    ObjectNode usedUnits = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    if (sourceUnitEvidence) collectV3Evidence(raw.value, "", units, verifiedSourceMap, raw.taskRef(), evidence, usedUnits);
    ObjectNode result = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    result.put("schemaVersion", "ontology-reference-resolution-v1");
    result.put("taskRef", raw.taskRef());
    result.put("responseFingerprint", OntologyUseJobOutcome.sha(raw.canonicalJson().copyToByteArray()));
    result.put("sourceMapSha256", OntologyUseJobOutcome.sha(
        CANONICAL_JSON.encodeCanonical(verifiedSourceMap).copyToByteArray()));
    result.set("relations", endpoints);
    result.set("evidence", evidence);
    result.set("units", usedUnits);
    if (sourceUnitEvidence && referenceV3CorroborationPolicy(verifiedSourceMap, raw.taskRef())) {
      ObjectNode proof = result.putObject("priorCorroboration");
      proof.put("schemaVersion", verifiedSourceMap.path("referencePriorCorroboration").path("schemaVersion").asText());
      ObjectNode bindings = proof.putObject("bindings");
      var entries = raw.value.path(root).fields();
      while (entries.hasNext()) {
        var entry = entries.next();
        JsonNode scene = scenes.path(entry.getKey());
        JsonNode sceneBindings = entry.getValue().path("bindings");
        for (int i = 0; i < sceneBindings.size(); i++) {
          JsonNode binding = sceneBindings.get(i);
          String first = binding.path(source ? "sourceEntityKey" : "leftEntityKey").asText();
          String second = binding.path(source ? "currentEntityKey" : "rightEntityKey").asText();
          if (!referenceV3Checks(raw.value, verifiedSourceMap, raw.taskRef(), scene, entry.getValue(), first, second, source)) continue;
          String path = "/" + root + "/" + pointerToken(entry.getKey()) + "/bindings/" + i + "/relation";
          ObjectNode row = bindings.putObject(path); row.put("sceneKey", entry.getKey());
          row.put("firstAlias", first); row.put("secondAlias", second);
          row.set("firstRef", entities.path(first).deepCopy()); row.set("secondRef", entities.path(second).deepCopy());
          row.set("firstCheck", raw.value.path("entityChecks").path(first).deepCopy());
          row.set("secondCheck", raw.value.path("entityChecks").path(second).deepCopy());
          if (source) { row.set("selectedSource", scene.path("selectedSource").deepCopy());
            row.set("sourceMatch", entry.getValue().path("sourceMatches").path(first).deepCopy()); }
        }
      }
    }
    return new ReferenceResolution(result);
  }

  static boolean referenceV3CorroborationPolicy(ObjectNode sourceMap, String taskRef) {
    JsonNode policy = sourceMap.path("referencePriorCorroboration");
    return java.util.Set.of("ontology-reference-prior-corroboration-v1", "ontology-reference-prior-corroboration-v2").contains(policy.path("schemaVersion").asText())
        && taskRef.equals(policy.path("taskRef").asText()) && policy.path("eligibleRecords").isArray();
  }

  static boolean referenceV3Eligible(ObjectNode sourceMap, OntologyRecordRef ref) {
    for (JsonNode row : sourceMap.path("referencePriorCorroboration").path("eligibleRecords"))
      if (row.path("ref").equals(ref.toJson()) && row.path("responseFingerprint").asText().matches("[0-9a-f]{64}")
          && row.path("diagnosticsSha256").asText().matches("[0-9a-f]{64}")) return true;
    return false;
  }

  static boolean referenceV3Evidence(JsonNode evidence, ObjectNode sourceMap, String taskRef, String selectionKey) {
    if (!evidence.isArray() || evidence.isEmpty()) return false;
    boolean selection = selectionKey == null;
    for (JsonNode item : evidence) {
      if (!item.isObject() || item.size() != 1 || !item.path("unitKey").isTextual()) return false;
      String key = item.path("unitKey").asText();
      if (!referenceV3UnitIsRegistered(sourceMap, key, taskRef)) return false;
      if (selectionKey != null) for (JsonNode ref : sourceMap.path("issuedEvidenceUnits").path(key).path("selectionRefs"))
        if (selectionKey.equals(ref.asText())) selection = true;
    }
    return selection;
  }

  static boolean referenceV3Checks(ObjectNode raw, ObjectNode sourceMap, String taskRef,
      JsonNode scene, JsonNode result, String first, String second, boolean source) {
    if (!referenceV3CorroborationPolicy(sourceMap, taskRef)) return false;
    for (String alias : java.util.List.of(first, second)) {
      JsonNode check = raw.path("entityChecks").path(alias);
      if (!"CONFIRMED".equals(check.path("state").asText())
          || !referenceV3Evidence(check.path("evidence"), sourceMap, taskRef, null)) return false;
    }
    if (!source) return true;
    JsonNode match = result.path("sourceMatches").path(first);
    return "YES".equals(match.path("matchesSelectedSource").asText())
        && referenceV3Evidence(match.path("evidence"), sourceMap, taskRef, scene.path("selectionKey").asText());
  }

  private static void collectV3Evidence(
      JsonNode node, String path, JsonNode units, ObjectNode sourceMap, String taskRef,
      ObjectNode evidence, ObjectNode usedUnits) {
    if (node instanceof ObjectNode object) {
      if (object.has("unitKey")) {
        if (object.size() != 1 || !object.path("unitKey").isTextual())
          throw new IllegalArgumentException("REFERENCE_V3_EVIDENCE_INVALID");
        String key = object.path("unitKey").textValue();
        JsonNode unit = units.path(key);
        if (key.isBlank() || !unit.isObject() || !key.equals(unit.path("unitKey").asText())
            || unit.has("text") || unit.path("path").asText().isBlank()
            || !unit.path("sourceStartOffsetUtf16").isIntegralNumber()
            || unit.path("sourceStartOffsetUtf16").asLong(-1) < 0
            || !unit.path("lengthUtf16").isIntegralNumber()
            || unit.path("lengthUtf16").asLong(-1) <= 0
            || !registeredV3Unit(unit, sourceMap, taskRef))
          throw new IllegalArgumentException("REFERENCE_V3_EVIDENCE_INVALID");
        evidence.put(path, key);
        usedUnits.set(key, unit.deepCopy());
        return;
      }
      object.fields().forEachRemaining(entry -> collectV3Evidence(
          entry.getValue(), path + "/" + pointerToken(entry.getKey()), units, sourceMap, taskRef, evidence, usedUnits));
    } else if (node.isArray()) {
      for (int index = 0; index < node.size(); index++)
        collectV3Evidence(node.get(index), path + "/" + index, units, sourceMap, taskRef, evidence, usedUnits);
    }
  }

  static boolean referenceV3UnitIsRegistered(ObjectNode sourceMap, String key, String taskRef) {
    JsonNode unit = sourceMap.path("issuedEvidenceUnits").path(key);
    return !key.isBlank() && unit.isObject() && key.equals(unit.path("unitKey").asText())
        && !unit.has("text") && registeredV3Unit(unit, sourceMap, taskRef);
  }

  /** Rejects contradictions with existing hashes for the same physical path only. */
  static boolean referenceV3LocatorMatchesKnownOrigins(ObjectNode sourceMap, JsonNode locator) {
    JsonNode fileSha = locator.get("sha256");
    if (fileSha == null || fileSha.isNull()) return true;
    if (!fileSha.isTextual() || !fileSha.textValue().matches("[0-9a-f]{64}")) return false;
    String path = locator.path("path").asText();
    if (path.isBlank()) return false;
    for (JsonNode origin : sourceMap.path("bodyOrigins")) {
      JsonNode range = origin.path("range");
      String originPath = origin.path("path").asText();
      if (originPath.isBlank()) originPath = range.path("path").asText();
      if (!path.equals(originPath)) continue;
      for (JsonNode owner : java.util.List.of(origin, range)) {
        for (String field : java.util.List.of("sha256", "sourceSha256")) {
          JsonNode known = owner.get(field);
          if (known != null && !known.isNull()
              && (!known.isTextual() || !known.textValue().matches("[0-9a-f]{64}")
                  || !known.equals(fileSha))) return false;
        }
      }
    }
    return true;
  }

  private static boolean registeredV3Unit(JsonNode unit, ObjectNode sourceMap, String taskRef) {
    if (!taskRef.equals(unit.path("sourceTaskRef").asText())
        || !sourceMap.path("sourceKey").equals(unit.path("sourceBasisKey"))
        || unit.path("bodyRef").asText().isBlank() || unit.path("sourceRef").asText().isBlank()
        || unit.path("role").asText().isBlank() || !unit.path("useRefs").isArray()
        || !unit.path("selectionRefs").isArray()) return false;
    JsonNode registered = sourceMap.path("referenceEvidenceSourceUnits").path(unit.path("sourceRef").asText());
    if (!registered.isObject()) return false;
    for (String field : java.util.List.of("bodyRef", "role", "useRefs", "selectionRefs"))
      if (!registered.path(field).equals(unit.path(field))) return false;
    JsonNode locator = null;
    for (JsonNode candidate : sourceMap.path("sourceLocators")) {
      if (!candidate.path("unitRef").equals(unit.path("sourceRef"))) continue;
      if (locator != null) return false;
      locator = candidate;
    }
    if (locator == null || !locator.path("path").equals(unit.path("path"))
        || !referenceV3LocatorMatchesKnownOrigins(sourceMap, locator)) return false;
    JsonNode fileSha = locator.get("sha256");
    if (fileSha == null || fileSha.isNull()) {
      if (unit.has("sha256")) return false;
    } else if (!fileSha.isTextual() || !fileSha.textValue().matches("[0-9a-f]{64}")
        || !fileSha.equals(unit.get("sha256"))) return false;
    long base = locator.path("range").path("startOffsetUtf16").asLong(-1);
    long extent = locator.path("range").path("lengthUtf16").asLong(-1);
    long start = unit.path("sourceStartOffsetUtf16").asLong(-1);
    long length = unit.path("lengthUtf16").asLong(-1);
    long projected = unit.path("projectedStartOffsetUtf16").asLong(-1);
    if (base < 0 || extent <= 0 || start < base || length <= 0 || projected < 0
        || start - base > extent || length > extent - (start - base)) return false;
    boolean hasSegments = false;
    for (JsonNode segment : sourceMap.path("projectionSegments")) {
      if (!segment.path("bodyRef").equals(unit.path("bodyRef"))) continue;
      hasSegments = true;
      if (segment.path("projectedStartOffsetUtf16").asLong(-1) != projected
          || segment.path("lengthUtf16").asLong(-1) != length) continue;
      if (sameV3Physical(segment, unit)) return true;
      for (JsonNode alternate : segment.path("alternatives"))
        if (sameV3Physical(alternate, unit)) return true;
    }
    return !hasSegments && projected == 0 && start == base && length == extent;
  }

  private static boolean sameV3Physical(JsonNode physical, JsonNode unit) {
    return physical.path("path").equals(unit.path("path"))
        && (!unit.has("sha256") || physical.path("sha256").equals(unit.path("sha256")))
        && physical.path("sourceStartOffsetUtf16").asLong(-1)
            == unit.path("sourceStartOffsetUtf16").asLong(-2);
  }

  private static OntologyRecordRef typedEntity(JsonNode node) {
    String task = node.path("taskRef").asText();
    String category = node.path("category").asText();
    String path = node.path("path").asText();
    if (task.isBlank() || !"entities".equals(category) || path.isBlank())
      throw new IllegalArgumentException("REFERENCE_V3_RESOLUTION_INVALID");
    return new OntologyRecordRef(task, category, path);
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  /** Immutable program-generated endpoint and evidence mapping. */
  public static final class ReferenceResolution {
    private final ObjectNode value;
    private ReferenceResolution(ObjectNode value) { this.value = value.deepCopy(); }
    public ObjectNode toJson() { return value.deepCopy(); }
    public OntologyRecordRef fromEntityRef(String relationPath) {
      return typedEntity(value.path("relations").path(relationPath).path("fromEntityRef"));
    }
    public OntologyRecordRef toEntityRef(String relationPath) {
      return typedEntity(value.path("relations").path(relationPath).path("toEntityRef"));
    }
  }

  private static OntologyUseResponse fromParsed(
      JsonNode parsed, JsonNode schemaJson, SchemaIdentity identity) {
    if (!(parsed instanceof ObjectNode object)) {
      throw new IllegalArgumentException("ontology use response must be a JSON object");
    }
    if (!identity.kind().name().equals(object.path("kind").asText())) {
      throw new IllegalArgumentException("ontology use response kind does not match its schema");
    }
    if (!identity.taskRef().equals(object.path("taskRef").asText())) {
      throw new IllegalArgumentException("ontology use response taskRef does not match its schema");
    }
    Schema schema =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(schemaJson);
    var errors = schema.validate(object);
    if (!errors.isEmpty()) {
      throw new IllegalArgumentException("ontology use response violates its schema: " + errors);
    }
    Set<String> readUseRefs = new HashSet<>();
    for (JsonNode readUseRef : object.path("scopeAssessment").path("readUseRefs")) {
      if (!readUseRefs.add(readUseRef.asText())) {
        throw new IllegalArgumentException("ontology use response has duplicate scopeAssessment readUseRef");
      }
    }
    ObjectNode owned = object.deepCopy();
    return new OntologyUseResponse(
        owned,
        CANONICAL_JSON.encodeCanonical(owned),
        identity.kind(),
        identity.taskRef(),
        identity.schemaId());
  }

  private static SchemaIdentity schemaIdentity(JsonNode schemaJson) {
    Objects.requireNonNull(schemaJson, "schemaJson");
    String schemaId = schemaJson.path("$id").asText();
    OntologyUseKind kind = KNOWN_SCHEMAS.get(schemaId);
    if (kind == null) {
      throw new IllegalArgumentException("unknown ontology use response schema: " + schemaId);
    }
    JsonNode properties = schemaJson.path("properties");
    String schemaKind = properties.path("kind").path("const").asText();
    String taskRef = properties.path("taskRef").path("const").asText();
    if (!kind.name().equals(schemaKind) || taskRef.isBlank()) {
      throw new IllegalArgumentException("ontology use schema has an invalid root identity");
    }
    if ("urn:sourceanalysis:ontology-business-binding-response-v2".equals(schemaId)
        && (!properties.path("bindingResults").isObject() || properties.has("quantityFamilies"))) {
      throw new IllegalArgumentException("ontology business binding v2 schema has invalid root shape");
    }
    if (OntologyUseWireContract.isReadingDrivenSchema(schemaId)) {
      Set<String> expected = new HashSet<>(Set.of("taskRef", "kind", "unknowns", "scopeAssessment"));
      expected.add(kind == OntologyUseKind.BUSINESS_BINDING ? "bindingResults" : "ontology");
      if (kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING)
        expected.add("kindVariant");
      Set<String> actual = new HashSet<>();
      properties.fieldNames().forEachRemaining(actual::add);
      if (!actual.equals(expected))
        throw new IllegalArgumentException("ordinary reading schema has invalid root shape");
    }
    return new SchemaIdentity(schemaId, kind, taskRef);
  }

  private static Map<String, OntologyUseKind> knownSchemas() {
    Map<String, OntologyUseKind> result = new LinkedHashMap<>();
    result.put("urn:sourceanalysis:ontology-local-response-v1", OntologyUseKind.LOCAL);
    result.put("urn:sourceanalysis:ontology-reference-response-v1", OntologyUseKind.REFERENCE);
    result.put("urn:sourceanalysis:ontology-reference-response-v2", OntologyUseKind.REFERENCE);
    result.put("urn:sourceanalysis:ontology-reference-response-v3", OntologyUseKind.REFERENCE);
    result.put(ReferenceReadingCapability.SELECTED_ENDPOINTS_WITH_QUOTES.referenceProtocol(), OntologyUseKind.REFERENCE);
    result.put("urn:sourceanalysis:ontology-computation-response-v1", OntologyUseKind.COMPUTATION);
    result.put(
        "urn:sourceanalysis:ontology-business-binding-response-v1",
        OntologyUseKind.BUSINESS_BINDING);
    result.put("urn:sourceanalysis:ontology-business-binding-response-v2", OntologyUseKind.BUSINESS_BINDING);
    for (OntologyUseKind kind : OntologyUseKind.values())
      result.put(OntologyUseWireContract.readingDrivenSchemaId(kind), kind);
    return Map.copyOf(result);
  }

  private record SchemaIdentity(String schemaId, OntologyUseKind kind, String taskRef) {}
}
