package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Immutable P02 preparation result; its receipt and source map remain program-side. */
public final class OntologyUseMaterials {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> INPUT_FIELDS =
      Set.of(
          "bodyStore",
          "sourceUnits",
          "useInventory",
          "selectionInventory",
          "necessaryLinks",
          "technicalGaps");
  private static final List<String> LEGACY_MATERIAL_SOURCE_MAP_FIELDS =
      List.of(
          "sourceKey",
          "aliases",
          "bodyOrigins",
          "sourceLocators",
          "projectionSegments",
          "literalNavigation",
          "projectionUnsupported");

  private final String sourceKey;
  private final ObjectNode input;
  private final ObjectNode organizationReceipt;
  private final ObjectNode sourceMap;
  private final OntologyEvidenceCorpus.EntryBytes entryBytes;
  private final List<String> originalEntryIds;
  private final String sourceMapSha256;
  private final String organizationReceiptSha256;
  private final String materialFingerprint;
  private final ConcurrentMap<String, InputRowIndex> inputRowIndexes = new ConcurrentHashMap<>();
  private transient OntologyEvidenceCorpus lastVerifiedCorpus;

  OntologyUseMaterials(
      String sourceKey, ObjectNode input, ObjectNode organizationReceipt, ObjectNode sourceMap) {
    this(sourceKey, input, organizationReceipt, sourceMap, false);
  }

  /** Takes the Preparer's completed private trees; that owner must perform no further mutation. */
  static OntologyUseMaterials fromCompletedPreparation(
      String sourceKey, ObjectNode input, ObjectNode organizationReceipt, ObjectNode sourceMap) {
    return new OntologyUseMaterials(sourceKey, input, organizationReceipt, sourceMap, true);
  }

  /** Retains the actual corpus owner and the preparer's exact entry order, never decoded trees. */
  static OntologyUseMaterials fromCompletedPreparation(
      String sourceKey, ObjectNode input, ObjectNode organizationReceipt, ObjectNode sourceMap,
      OntologyEvidenceCorpus.EntryBytes entries, List<String> originalEntryIds) {
    return new OntologyUseMaterials(
        sourceKey, input, organizationReceipt, sourceMap, true, entries, originalEntryIds);
  }

  private OntologyUseMaterials(
      String sourceKey,
      ObjectNode input,
      ObjectNode organizationReceipt,
      ObjectNode sourceMap,
      boolean completedPreparation) {
    this(sourceKey, input, organizationReceipt, sourceMap, completedPreparation, null, List.of());
  }

  private OntologyUseMaterials(
      String sourceKey,
      ObjectNode input,
      ObjectNode organizationReceipt,
      ObjectNode sourceMap,
      boolean completedPreparation,
      OntologyEvidenceCorpus.EntryBytes entryBytes,
      List<String> originalEntryIds) {
    if (sourceKey == null || sourceKey.isBlank())
      throw new IllegalArgumentException("sourceKey must be nonblank");
    this.sourceKey = sourceKey;
    this.input = completedPreparation ? Objects.requireNonNull(input, "input") : copy("input", input);
    if (!INPUT_FIELDS.equals(fieldNames(this.input)))
      throw new IllegalArgumentException("P02 input must contain exactly its formal fields");
    this.organizationReceipt = completedPreparation
        ? Objects.requireNonNull(organizationReceipt, "organizationReceipt")
        : copy("organizationReceipt", organizationReceipt);
    this.sourceMap = completedPreparation
        ? Objects.requireNonNull(sourceMap, "sourceMap") : copy("sourceMap", sourceMap);
    this.entryBytes = entryBytes;
    this.originalEntryIds = List.copyOf(originalEntryIds);
    if (entryBytes != null) {
      if (!completedPreparation || !sourceKey.equals(entryBytes.sourceKey())
          || !(this.sourceMap.get("originalEntries") instanceof ArrayNode originals)
          || !originals.isEmpty()
          || this.originalEntryIds.size() != entryBytes.entryIds().size()
          || !new HashSet<>(this.originalEntryIds).equals(entryBytes.entryIds())) {
        throw new IllegalArgumentException("P02 original entry owner is invalid");
      }
      this.sourceMapSha256 = canonicalSourceMapDigest();
    } else {
      this.sourceMapSha256 = canonicalDigest(this.sourceMap);
    }
    this.organizationReceiptSha256 =
        canonicalDigest(this.organizationReceipt);
    this.materialFingerprint = legacyMaterialFingerprint(this.input, this.sourceMap);
  }

  public String sourceKey() {
    return sourceKey;
  }

  public ObjectNode input() {
    return input.deepCopy();
  }

  /** Read-only planner borrow; the sole caller must never mutate or expose owned descendants. */
  ObjectNode plannerInput() {
    return input;
  }

  public ObjectNode organizationReceipt() {
    return organizationReceipt.deepCopy();
  }

  public ObjectNode sourceMap() {
    ObjectNode copy = sourceMap.deepCopy();
    if (entryBytes != null) {
      ArrayNode originals = copy.putArray("originalEntries");
      for (String entryId : originalEntryIds) {
        originals.addObject().put("entryId", entryId)
            .set("originalEvidence", entryBytes.read(entryId));
      }
    }
    return copy;
  }

  /** Bounded planning inputs; complete source authority remains owned by this material. */
  ObjectNode plannerSourceMap() {
    ObjectNode snapshot = JSON.objectNode();
    for (String field : List.of("sourceKey", "aliases", "sourceLocators", "literalNavigation")) {
      JsonNode value = sourceMap.get(field);
      if (value != null) snapshot.set(field, value.deepCopy());
    }
    return snapshot;
  }

  /** Complete immutable global source-map identity; it is not a task-local projection digest. */
  public String sourceMapSha256() {
    return sourceMapSha256;
  }

  /** Complete immutable global organization-receipt identity; it is not a task-local digest. */
  public String organizationReceiptSha256() {
    return organizationReceiptSha256;
  }

  /** Cached legacy manifest-v1 material identity, calculated from the internally owned trees. */
  String materialFingerprint() {
    return materialFingerprint;
  }

  /** Program-side only; absence means that historical discovery coverage was not recorded. */
  ArrayNode discoveryNotices() {
    JsonNode notices = organizationReceipt.get("technicalDiscoveryNotices");
    return notices instanceof ArrayNode values ? values.deepCopy() : null;
  }

  String discoveryScopeState() {
    return organizationReceipt.path("technicalDiscoveryScopeState").asText("UNRECORDED");
  }

  /** Returns a copied use inventory, or {@code null} when it is missing or not an array. */
  ArrayNode useInventoryRows() {
    JsonNode rows = input.path("useInventory");
    return rows.isArray() ? ((ArrayNode) rows).deepCopy() : null;
  }

  /** Returns copied use aliases, or {@code null} when they are missing or not an array. */
  ArrayNode useAliasRows() {
    JsonNode rows = sourceMap.path("aliases").path("uses");
    return rows.isArray() ? ((ArrayNode) rows).deepCopy() : null;
  }

  /** Returns one copied P02 source unit, or {@code null} when the frozen unit is absent. */
  ObjectNode sourceUnit(String unitRef) {
    return inputRow("sourceUnits", "unitRef", unitRef);
  }

  /** Returns one copied P02 body, or {@code null} when the frozen body is absent. */
  ObjectNode body(String bodyRef) {
    return inputRow("bodyStore", "bodyRef", bodyRef);
  }

  /** Returns one copied P02 necessary link, or {@code null} when the frozen link is absent. */
  ObjectNode necessaryLink(String linkRef) {
    return inputRow("necessaryLinks", "linkRef", linkRef);
  }

  /** Returns one copied P02 use row, or {@code null} when the frozen use is absent. */
  ObjectNode use(String useRef) {
    return inputRow("useInventory", "useKey", useRef);
  }

  /** Returns one copied P02 source-selection row, or {@code null} when it is absent. */
  ObjectNode selection(String selectionRef) {
    return inputRow("selectionInventory", "selectionKey", selectionRef);
  }

  /** Returns copied source units actually associated with one frozen use. */
  List<ObjectNode> sourceUnitsForUse(String useRef) {
    String required = requiredRef(useRef, "useRef");
    List<ObjectNode> result = new ArrayList<>();
    for (JsonNode row : requiredArray(input, "sourceUnits", "P02 input")) {
      if (textArrayContains(row.path("useRefs"), required)) result.add(object(row, "P02 source unit").deepCopy());
    }
    return List.copyOf(result);
  }

  /** Returns the exact P02 entry owner for one frozen source unit. */
  String sourceUnitEntryId(String unitRef) {
    return aliasEntry("sourceUnits", requiredRef(unitRef, "unitRef"));
  }

  /** Returns the exact P02 entry owner for one frozen use. */
  String useEntryId(String useRef) {
    return aliasEntry("uses", requiredRef(useRef, "useRef"));
  }

  /** Returns one copied frozen locator, or {@code null} when none was recorded. */
  ObjectNode sourceLocator(String unitRef) {
    String required = requiredRef(unitRef, "unitRef");
    ObjectNode found = null;
    for (JsonNode row : requiredArray(sourceMap, "sourceLocators", "P02 source map")) {
      ObjectNode locator = object(row, "P02 source locator");
      if (!required.equals(text(locator, "unitRef", "P02 source locator"))) continue;
      if (found != null) throw new IllegalArgumentException("duplicate P02 source locator: " + required);
      found = locator;
    }
    return found == null ? null : found.deepCopy();
  }

  /**
   * Verifies every original P02 entry directly against immutable corpus storage without exposing
   * the global original-entry tree to a task assembler.
   */
  synchronized void requireExactOriginalEntries(OntologyEvidenceCorpus corpus) {
    Objects.requireNonNull(corpus, "corpus");
    if (lastVerifiedCorpus == corpus) return;
    if (entryBytes != null) {
      if (entryBytes == corpus.entryBytes()
          && sourceKey.equals(corpus.sourceKey())) {
        lastVerifiedCorpus = corpus;
        return;
      }
      Set<String> seen = new TreeSet<>();
      for (String entryId : originalEntryIds) {
        seen.add(entryId);
        if (!corpus.hasExactEntry(entryId, entryBytes.read(entryId))) {
          throw new IllegalArgumentException("ORIGINAL_ENTRY_IDENTITY_MISMATCH: " + entryId);
        }
      }
      if (!seen.equals(corpus.entryIds())) {
        throw new IllegalArgumentException("ORIGINAL_ENTRY_IDENTITY_MISMATCH: P02 entries differ from corpus");
      }
      lastVerifiedCorpus = corpus;
      return;
    }
    Set<String> seen = new TreeSet<>();
    for (JsonNode row : requiredArray(sourceMap, "originalEntries", "P02 source map")) {
      ObjectNode original = object(row, "P02 original entry");
      String entryId = text(original, "entryId", "P02 original entry");
      JsonNode evidence = original.get("originalEvidence");
      if (evidence == null || !evidence.isObject() || !seen.add(entryId)) {
        throw new IllegalArgumentException("ORIGINAL_ENTRY_IDENTITY_INVALID: P02 original entries are invalid");
      }
      if (!corpus.hasExactEntry(entryId, evidence)) {
        throw new IllegalArgumentException("ORIGINAL_ENTRY_IDENTITY_MISMATCH: " + entryId);
      }
    }
    if (!seen.equals(corpus.entryIds())) {
      throw new IllegalArgumentException("ORIGINAL_ENTRY_IDENTITY_MISMATCH: P02 entries differ from corpus");
    }
    lastVerifiedCorpus = corpus;
  }

  /**
   * Builds the finite, program-only proof needed by exactly one frozen task. Original entries and
   * the rich organization receipt deliberately remain global-only.
   */
  ObjectNode taskSourceProof(
      Collection<String> entryIds,
      Collection<String> sourceUnitRefs,
      Collection<String> useRefs,
      Collection<String> selectionRefs,
      Collection<String> bodyRefs) {
    Set<String> entries = sortedRefs(entryIds, "entryIds");
    Set<String> units = sortedRefs(sourceUnitRefs, "sourceUnitRefs");
    Set<String> uses = sortedRefs(useRefs, "useRefs");
    Set<String> selections = sortedRefs(selectionRefs, "selectionRefs");
    Set<String> bodies = sortedRefs(bodyRefs, "bodyRefs");

    ObjectNode result = JSON.objectNode();
    result.put("sourceKey", sourceKey);
    ObjectNode aliases = result.putObject("aliases");
    aliases.set("sourceUnits", selectedAliases("sourceUnits", units));
    aliases.set("uses", selectedAliases("uses", uses));
    aliases.set("selections", selectedAliases("selections", selections));
    result.set("bodyOrigins", selectedRows("bodyOrigins", "bodyRef", bodies));
    result.set("sourceLocators", selectedRows("sourceLocators", "unitRef", units));
    result.set("originalBodies", selectedRows("originalBodies", "bodyRef", bodies));
    result.set("projectionSegments", selectedRows("projectionSegments", "bodyRef", bodies));
    result.set("literalNavigation", selectedLiteralNavigation(units, uses, selections, bodies));
    result.set("projectionUnsupported", selectedRows("projectionUnsupported", "bodyRef", bodies));
    result.set("writeBindings", selectedWriteBindings(entries, units, uses));
    result.set("writeBindingDiagnostics", selectedWriteBindingDiagnostics(units));
    return result;
  }

  /** Creates the exact nine-field private receipt for one task without copying the rich receipt. */
  ObjectNode taskReceipt(
      Collection<String> entryIds,
      Collection<String> sourceUnitRefs,
      Collection<String> useRefs,
      Collection<String> selectionRefs,
      Collection<String> bodyRefs) {
    ObjectNode receipt = JSON.objectNode();
    receipt.put("schemaVersion", "ontology-use-task-receipt-v1");
    receipt.put("sourceKey", sourceKey);
    receipt.put("globalSourceMapSha256", sourceMapSha256);
    receipt.put("globalOrganizationReceiptSha256", organizationReceiptSha256);
    receipt.set("entryIds", strings(sortedRefs(entryIds, "entryIds")));
    receipt.set("sourceUnitRefs", strings(sortedRefs(sourceUnitRefs, "sourceUnitRefs")));
    receipt.set("useRefs", strings(sortedRefs(useRefs, "useRefs")));
    receipt.set("selectionRefs", strings(sortedRefs(selectionRefs, "selectionRefs")));
    receipt.set("bodyRefs", strings(sortedRefs(bodyRefs, "bodyRefs")));
    return receipt;
  }

  private static String legacyMaterialFingerprint(ObjectNode input, ObjectNode sourceMap) {
    ObjectNode value = JSON.objectNode();
    value.set("input", input);
    ObjectNode selectedSourceMap = value.putObject("sourceMap");
    for (String field : LEGACY_MATERIAL_SOURCE_MAP_FIELDS) {
      if (sourceMap.has(field)) selectedSourceMap.set(field, sourceMap.get(field));
    }
    return canonicalDigest(value);
  }

  private static String canonicalDigest(JsonNode value) {
    try {
      java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
      try (var sink = new java.security.DigestOutputStream(java.io.OutputStream.nullOutputStream(), digest)) {
        CANONICAL.writeCanonical(value, sink);
      }
      return java.util.HexFormat.of().formatHex(digest.digest());
    } catch (java.io.IOException | java.security.NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("canonical material digest unavailable", unavailable);
    }
  }

  /** Streams the existing complete source-map encoding with one canonical entry at a time. */
  private String canonicalSourceMapDigest() {
    try {
      java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
      try (var sink = new java.security.DigestOutputStream(OutputStream.nullOutputStream(), digest)) {
        writeCanonicalSourceMap(sink);
      }
      return java.util.HexFormat.of().formatHex(digest.digest());
    } catch (IOException | java.security.NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("canonical material digest unavailable", unavailable);
    }
  }

  private void writeCanonicalSourceMap(OutputStream sink) throws IOException {
    List<String> fields = new ArrayList<>();
    sourceMap.fieldNames().forEachRemaining(fields::add);
    fields.sort((left, right) -> java.util.Arrays.compareUnsigned(
        left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8)));
    sink.write('{');
    boolean firstField = true;
    for (String field : fields) {
      if (!firstField) sink.write(',');
      firstField = false;
      CANONICAL.writeCanonical(JSON.textNode(field), sink);
      sink.write(':');
      if (!"originalEntries".equals(field)) {
        CANONICAL.writeCanonical(sourceMap.get(field), sink);
        continue;
      }
      sink.write('[');
      boolean firstEntry = true;
      for (String entryId : originalEntryIds) {
        if (!firstEntry) sink.write(',');
        firstEntry = false;
        sink.write("{\"entryId\":".getBytes(StandardCharsets.UTF_8));
        CANONICAL.writeCanonical(JSON.textNode(entryId), sink);
        sink.write(",\"originalEvidence\":".getBytes(StandardCharsets.UTF_8));
        entryBytes.writeCanonicalEntry(entryId, sink);
        sink.write('}');
      }
      sink.write(']');
    }
    sink.write('}');
  }

  private static ObjectNode copy(String name, ObjectNode value) {
    return Objects.requireNonNull(value, name).deepCopy();
  }

  private ObjectNode inputRow(String field, String key, String reference) {
    String required = requiredRef(reference, key);
    ArrayNode rows = requiredArray(input, field, "P02 input");
    InputRowIndex index = inputRowIndex(field, key, rows);
    if (index.duplicateIds.contains(required)) {
      throw new IllegalArgumentException("duplicate " + key + " in " + field);
    }
    if (index.firstMalformedMessage != null) {
      throw new IllegalArgumentException(index.firstMalformedMessage);
    }
    ObjectNode found = index.firstRows.get(required);
    return found == null ? null : found.deepCopy();
  }

  private InputRowIndex inputRowIndex(String field, String key, ArrayNode rows) {
    InputRowIndex existing = inputRowIndexes.get(field);
    if (existing != null) return existing;
    return inputRowIndexes.computeIfAbsent(
        field, ignored -> InputRowIndex.scan(rows, key, field));
  }

  /** One field's ordered valid prefix, built once and retaining only internal row references. */
  private static final class InputRowIndex {
    private final Map<String, ObjectNode> firstRows;
    private final Set<String> duplicateIds;
    private final String firstMalformedMessage;

    private InputRowIndex(
        Map<String, ObjectNode> firstRows,
        Set<String> duplicateIds,
        String firstMalformedMessage) {
      this.firstRows = firstRows;
      this.duplicateIds = duplicateIds;
      this.firstMalformedMessage = firstMalformedMessage;
    }

    private static InputRowIndex scan(ArrayNode rows, String key, String field) {
      Map<String, ObjectNode> firstRows = new HashMap<>();
      Set<String> duplicateIds = new HashSet<>();
      for (JsonNode candidate : rows) {
        try {
          ObjectNode row = object(candidate, field + " row");
          String id = text(row, key, field + " row");
          if (firstRows.putIfAbsent(id, row) != null) duplicateIds.add(id);
        } catch (IllegalArgumentException malformed) {
          return new InputRowIndex(firstRows, duplicateIds, malformed.getMessage());
        }
      }
      return new InputRowIndex(firstRows, duplicateIds, null);
    }
  }

  private String aliasEntry(String group, String reference) {
    ObjectNode aliases = object(sourceMap.get("aliases"), "P02 aliases");
    String entryId = null;
    for (JsonNode row : requiredArray(aliases, group, "P02 aliases")) {
      ObjectNode alias = object(row, "P02 alias");
      if (!reference.equals(text(alias, "alias", "P02 alias"))) continue;
      String candidate = text(alias, "entryId", "P02 alias");
      if (entryId != null) throw new IllegalArgumentException("duplicate P02 alias: " + reference);
      entryId = candidate;
    }
    if (entryId == null) throw new IllegalArgumentException("missing P02 alias: " + reference);
    return entryId;
  }

  private ArrayNode selectedAliases(String group, Set<String> expected) {
    ObjectNode aliases = object(sourceMap.get("aliases"), "P02 aliases");
    ArrayNode result = JSON.arrayNode();
    Set<String> found = new TreeSet<>();
    for (JsonNode row : requiredArray(aliases, group, "P02 aliases")) {
      ObjectNode alias = object(row, "P02 alias");
      String reference = text(alias, "alias", "P02 alias");
      if (!expected.contains(reference)) continue;
      if (!found.add(reference)) throw new IllegalArgumentException("duplicate P02 alias: " + reference);
      result.add(alias.deepCopy());
    }
    if (!found.equals(expected)) throw new IllegalArgumentException("task proof is missing a frozen P02 alias");
    return result;
  }

  private ArrayNode selectedRows(String field, String referenceField, Set<String> expected) {
    ArrayNode result = JSON.arrayNode();
    for (JsonNode row : requiredArray(sourceMap, field, "P02 source map")) {
      ObjectNode value = object(row, field + " row");
      String reference = text(value, referenceField, field + " row");
      if (!expected.contains(reference)) continue;
      result.add(value.deepCopy());
    }
    return result;
  }

  private ArrayNode selectedLiteralNavigation(
      Set<String> units, Set<String> uses, Set<String> selections, Set<String> bodies) {
    ArrayNode result = JSON.arrayNode();
    for (JsonNode row : requiredArray(sourceMap, "literalNavigation", "P02 source map")) {
      ObjectNode literal = object(row, "P02 literal navigation");
      if (!bodies.contains(text(literal, "bodyRef", "P02 literal navigation"))) continue;
      ObjectNode copy = literal.deepCopy();
      boolean unitMatch = retainTextArray(copy, "unitRefs", units);
      boolean useMatch = retainTextArray(copy, "useRefs", uses);
      boolean selectionMatch = retainTextArray(copy, "selectionRefs", selections);
      if (unitMatch || useMatch || selectionMatch) result.add(copy);
    }
    return result;
  }

  private ArrayNode selectedWriteBindings(Set<String> entries, Set<String> units, Set<String> uses) {
    ArrayNode result = JSON.arrayNode();
    for (JsonNode row : requiredArray(sourceMap, "writeBindings", "P02 source map")) {
      ObjectNode binding = object(row, "P02 write binding");
      if (!entries.contains(text(binding, "entryId", "P02 write binding"))) continue;
      boolean unitMatch =
          units.contains(text(binding, "statementRef", "P02 write binding"))
              || units.contains(optionalSourceRef(binding.path("columnEvidence")))
              || units.contains(optionalSourceRef(binding.path("valueEvidence")));
      boolean useMatch = hasNestedUseRef(binding, uses);
      if (unitMatch || useMatch) result.add(binding.deepCopy());
    }
    return result;
  }

  private ArrayNode selectedWriteBindingDiagnostics(Set<String> units) {
    return selectedRows("writeBindingDiagnostics", "statementRef", units);
  }

  private static boolean hasNestedUseRef(ObjectNode binding, Set<String> expected) {
    JsonNode context = binding.get("entryCallContext");
    if (!(context instanceof ObjectNode object)) return false;
    return textArrayContains(object.path("useRefs"), expected);
  }

  private static boolean retainTextArray(ObjectNode row, String field, Set<String> expected) {
    JsonNode values = row.get(field);
    if (!(values instanceof ArrayNode array)) return false;
    ArrayNode retained = JSON.arrayNode();
    boolean matched = false;
    for (JsonNode value : array) {
      if (!value.isTextual() || !expected.contains(value.textValue())) continue;
      retained.add(value.textValue());
      matched = true;
    }
    row.set(field, retained);
    return matched;
  }

  private static String optionalSourceRef(JsonNode evidence) {
    JsonNode sourceRef = evidence.path("sourceRef");
    return sourceRef.isTextual() ? sourceRef.textValue() : "";
  }

  private static ArrayNode requiredArray(ObjectNode parent, String field, String location) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ArrayNode array)) {
      throw new IllegalArgumentException(location + " " + field + " must be an array");
    }
    return array;
  }

  private static ObjectNode object(JsonNode value, String location) {
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException(location + " must be an object");
    }
    return object;
  }

  private static String text(ObjectNode parent, String field, String location) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw new IllegalArgumentException(location + " " + field + " must be nonblank text");
    }
    return value.textValue();
  }

  private static String requiredRef(String value, String name) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " must be nonblank");
    return value;
  }

  private static Set<String> sortedRefs(Collection<String> values, String name) {
    Objects.requireNonNull(values, name);
    Set<String> result = new TreeSet<>();
    for (String value : values) result.add(requiredRef(value, name + " value"));
    return result;
  }

  private static ArrayNode strings(Collection<String> values) {
    ArrayNode result = JSON.arrayNode();
    values.forEach(result::add);
    return result;
  }

  private static boolean textArrayContains(JsonNode values, String expected) {
    if (!values.isArray()) return false;
    for (JsonNode value : values) {
      if (value.isTextual() && expected.equals(value.textValue())) return true;
    }
    return false;
  }

  private static boolean textArrayContains(JsonNode values, Set<String> expected) {
    if (!values.isArray()) return false;
    for (JsonNode value : values) {
      if (value.isTextual() && expected.contains(value.textValue())) return true;
    }
    return false;
  }

  private static Set<String> fieldNames(ObjectNode node) {
    java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>();
    node.fieldNames().forEachRemaining(names::add);
    return Set.copyOf(names);
  }
}
