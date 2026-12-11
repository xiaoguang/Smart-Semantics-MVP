package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationAddress;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceipt;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;

/**
 * Reads selected native v4 outcomes and source-selection semantic v3 results without reopening
 * their manifest or unselected answer trees. The latter requires the exact authenticated
 * source-selection producer, policy, and complete receipt inventory.
 * Each payload has two verified visits: two complete hash passes plus two streamed passes. This
 * authenticates saved publication values, not business meaning or the caller's source basis.
 * Unselected rows retain identity/version checks; only selected outcome/map subvalue hashes are
 * recomputed. Selected v3 reference resolutions and input fingerprints are also recomputed;
 * unselected semantic resolutions are not independently verified here. Resource caps are 8 MiB
 * per selected row and 64 MiB total; neither truncates content.
 * Unselected native failure rows may retain null map/hash placeholders. Pair result/map declared
 * hashes and null membership agree for every task; required selected maps remain non-null.
 */
public final class OntologySelectedCanonicalOutcomeReader {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonFactory FACTORY =
      JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
  private static final int ROW_LIMIT = 8 * 1024 * 1024;
  private static final long TOTAL_LIMIT = 64L * 1024 * 1024;
  private static final String RESULT_SCHEMA = "ontology-use-round-result-v2";
  private static final String RESOLVED_RESULT_SCHEMA = "ontology-use-round-result-v3";
  private static final String LOCAL_TYPE = "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS";
  private static final String LOCAL_FILE = "ontology-single-results.jsonl";
  private static final String PAIR_FILE = "ontology-pair-results.jsonl";
  private static final String PAIR_TYPE = "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS";
  private static final String MAP_FILE = "ontology-source-map.jsonl";
  private static final String MAP_TYPE = "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP";
  private static final String MAP_SCHEMA = "ontology-use-source-map-v2";
  private static final Set<String> PAIR_OUTCOME_FIELDS =
      Set.of(
          "artifactType",
          "outcome",
          "outcomeSha256",
          "outcomeWireVersion",
          "recordKind",
          "schemaVersion",
          "sourceMapSha256");
  private static final Set<String> RESOLVED_PAIR_OUTCOME_FIELDS =
      Set.of("artifactType", "outcome", "outcomeSha256", "outcomeWireVersion", "recordKind",
          "schemaVersion", "sourceMapSha256", "programResolution", "programResolutionSha256",
          "actualInputFingerprint");
  private static final Set<String> MAP_FIELDS =
      Set.of(
          "artifactType", "recordKind", "schemaVersion", "taskRef", "sourceMap", "sourceMapSha256");
  private static final Set<String> HEADER_FIELDS =
      Set.of("artifactType", "context", "recordKind", "schemaVersion");
  private static final Set<String> CONTEXT_FIELDS =
      Set.of(
          "executionComplete",
          "manifestSha256",
          "operation",
          "outcomeCount",
          "prerequisiteRuns",
          "readingKind",
          "scopeReceiptSha256",
          "selectedTaskRefs",
          "sourceKey");
  private static final Set<String> OUTCOME_FIELDS =
      Set.of(
          "artifactType",
          "outcome",
          "outcomeSha256",
          "outcomeWireVersion",
          "recordKind",
          "schemaVersion",
          "sourceMap",
          "sourceMapSha256");

  private OntologySelectedCanonicalOutcomeReader() {}

  public record ReadCounts(
      long verifiedBytes, long streamedBytes, long retainedRowBytes, int selectedRowCount) {}

  /** Store-authenticated selection; callers cannot construct a verified selection themselves. */
  public static final class VerifiedSelection {
    private final ModulePublicationReference checkpoint;
    private final Map<String, OntologyUsePublishedOutcome> outcomes;
    private final ObjectNode header;
    private final ObjectNode sourceMapHeader;
    private final Set<String> selectedTaskRefs;
    private final List<ArtifactDescriptor> descriptors;
    private final ReadCounts counts;

    private VerifiedSelection(
        ModulePublicationReference checkpoint,
        Map<String, OntologyUsePublishedOutcome> outcomes,
        ObjectNode header,
        ObjectNode sourceMapHeader,
        Set<String> tasks,
        List<ArtifactDescriptor> descriptors,
        ReadCounts counts) {
      this.checkpoint = checkpoint;
      this.outcomes = Map.copyOf(outcomes);
      this.header = header.deepCopy();
      this.sourceMapHeader = sourceMapHeader == null ? null : sourceMapHeader.deepCopy();
      this.selectedTaskRefs = Set.copyOf(tasks);
      this.descriptors = List.copyOf(descriptors);
      this.counts = counts;
    }

    public ModulePublicationReference checkpoint() {
      return checkpoint;
    }

    public Map<String, OntologyUsePublishedOutcome> outcomes() {
      return outcomes;
    }

    public ObjectNode header() {
      return header.deepCopy();
    }

    public Optional<ObjectNode> sourceMapHeader() {
      return Optional.ofNullable(sourceMapHeader).map(ObjectNode::deepCopy);
    }

    public Set<String> selectedTaskRefs() {
      return selectedTaskRefs;
    }

    /** Complete authenticated receipt inventory; byte counts cover selected payloads only. */
    public List<ArtifactDescriptor> descriptors() {
      return descriptors;
    }

    public ReadCounts readCounts() {
      return counts;
    }
  }

  /**
   * Reads only explicit selected payloads; sourceKey and scope receipt are independently supplied.
   */
  public static VerifiedSelection open(
      CanonicalModuleArtifactStore store,
      ModulePublicationReference checkpoint,
      Set<String> taskRefs,
      String expectedSourceKey,
      String expectedScopeReceipt) {
    return openSelected(store, checkpoint, taskRefs, expectedSourceKey, expectedScopeReceipt, false);
  }

  /** Native orchestration preserves authenticated no-answer dispositions; they grant no source or semantic authority. */
  public static VerifiedSelection openWithFailedDispositions(CanonicalModuleArtifactStore store,
      ModulePublicationReference checkpoint, Set<String> taskRefs, String expectedSourceKey,
      String expectedScopeReceipt) {
    return openSelected(store, checkpoint, taskRefs, expectedSourceKey, expectedScopeReceipt, true);
  }

  private static VerifiedSelection openSelected(CanonicalModuleArtifactStore store,
      ModulePublicationReference checkpoint, Set<String> taskRefs, String expectedSourceKey,
      String expectedScopeReceipt, boolean includeFailedDispositions) {
    if (store == null
        || checkpoint == null
        || taskRefs == null
        || taskRefs.isEmpty()
        || expectedSourceKey == null
        || expectedSourceKey.isBlank()
        || !hashText(expectedScopeReceipt)) throw invalid();
    if (taskRefs.stream().anyMatch(t -> t == null || t.isBlank())) throw invalid();
    Set<String> tasks = Set.copyOf(taskRefs);
    boolean local = localAddress(checkpoint.address());
    if (!local && !pairAddress(checkpoint.address())) throw invalid();
    String resultFile = local ? LOCAL_FILE : PAIR_FILE;
    Set<String> selectedFiles = local ? Set.of(LOCAL_FILE) : Set.of(PAIR_FILE, MAP_FILE);
    var indexed =
        store.visitVerifiedPayloads(
            checkpoint,
            selectedFiles,
            (descriptor, input) ->
                locate(
                    input,
                    tasks,
                    expectedSourceKey,
                    expectedScopeReceipt,
                    local,
                    MAP_FILE.equals(descriptor.fileName()), includeFailedDispositions));
    requireReceipt(indexed.receipt(), checkpoint, local);
    Map<String, Index> indexes = new LinkedHashMap<>();
    for (var v : indexed.payloads())
      if (indexes.put(v.descriptor().fileName(), v.value()) != null) throw invalid();
    if (!indexes.keySet().equals(selectedFiles)) throw invalid();
    if (!local) {
      boolean sourceSelection = OntologyCheckpointReader.isSourceSelectionReceipt(indexed.receipt());
      boolean affected = "v9".equals(indexed.receipt().moduleVersion())
          || sourceSelection;
      requireCatalogPolicy(indexes.get(resultFile), affected, sourceSelection);
      requireCatalogPolicy(indexes.get(MAP_FILE), affected, sourceSelection);
    }
    long retained =
        indexes.values().stream()
            .flatMap(i -> i.rows().values().stream())
            .mapToLong(Row::length)
            .sum();
    if (retained > TOTAL_LIMIT) throw limit("TOTAL");
    if (!local) {
      requireCrossHeaders(indexes.get(resultFile).header(), indexes.get(MAP_FILE).header());
      if (!indexes
          .get(resultFile)
          .declaredMapHashes()
          .equals(indexes.get(MAP_FILE).declaredMapHashes())) throw invalid();
    }
    var captured =
        store.visitVerifiedPayloads(
            checkpoint,
            selectedFiles,
            (descriptor, input) -> capture(input, indexes.get(descriptor.fileName())));
    requireReceipt(captured.receipt(), checkpoint, local);
    if (!indexed.receipt().equals(captured.receipt())) throw invalid();
    Map<String, Map<String, ObjectNode>> values = new LinkedHashMap<>();
    for (var v : captured.payloads())
      if (values.put(v.descriptor().fileName(), v.value()) != null) throw invalid();
    if (!values.keySet().equals(selectedFiles)) throw invalid();
    Map<String, OntologyUsePublishedOutcome> outcomes = new LinkedHashMap<>();
    boolean resolved = !local && OntologyUsePublicationContract.matchesSchema(RESOLVED_RESULT_SCHEMA,
        text(indexes.get(resultFile).header(), "schemaVersion"));
    for (var row : values.get(resultFile).entrySet()) {
      ObjectNode value = row.getValue();
      requireFields(value, local ? OUTCOME_FIELDS : resolved ? RESOLVED_PAIR_OUTCOME_FIELDS : PAIR_OUTCOME_FIELDS);
      requireText(value, "artifactType", local ? LOCAL_TYPE : PAIR_TYPE);
      requireText(value, "schemaVersion", resolved ? RESOLVED_RESULT_SCHEMA : RESULT_SCHEMA);
      requireText(value, "recordKind", "OUTCOME");
      requireText(value, "outcomeWireVersion", OntologyUsePublishedOutcome.VERSION);
      ObjectNode outcome = object(value.get("outcome"));
      requireHash(value, "outcomeSha256", outcome);
      ObjectNode map;
      if (local) map = value.path("sourceMap").isNull() ? null : object(value.get("sourceMap"));
      else {
        ObjectNode mapRow = values.get(MAP_FILE).get(row.getKey());
        if (mapRow == null) throw invalid();
        requireFields(mapRow, MAP_FIELDS);
        requireText(mapRow, "artifactType", MAP_TYPE);
        requireText(mapRow, "schemaVersion", MAP_SCHEMA);
        requireText(mapRow, "recordKind", "SOURCE_MAP");
        requireText(mapRow, "taskRef", row.getKey());
        map = mapRow.path("sourceMap").isNull() ? null : object(mapRow.get("sourceMap"));
        if (map == null) {
          if (!mapRow.path("sourceMapSha256").isNull()) throw invalid();
        } else {
          requireHash(mapRow, "sourceMapSha256", map);
          requireText(value, "sourceMapSha256", text(mapRow, "sourceMapSha256"));
        }
      }
      if (map == null) {
        if (!includeFailedDispositions || !value.path("sourceMapSha256").isNull()
            || !outcome.path("outputSchema").isNull() || !outcome.path("response").isNull()
            || !Set.of("BLOCKED_BY_DEPENDENCY", "CAPACITY_BLOCKED", "UNCERTAIN_STARTED", "PROVIDER_FAILED")
                .contains(outcome.path("status").asText())) throw invalid();
      } else {
        requireHash(value, "sourceMapSha256", map);
        requireText(map, "sourceKey", expectedSourceKey);
      }
      OntologyUsePublishedOutcome opened = OntologyUsePublishedOutcome.reopen(outcome, map);
      if (!row.getKey().equals(opened.taskRef())
          || (local
              ? opened.kind() != OntologyUseKind.LOCAL
              : !catalogKinds(object(indexes.get(resultFile).header().get("context")))
                  .contains(opened.kind().name()))) throw invalid();
      if (resolved) {
        if (opened.kind() == OntologyUseKind.REFERENCE && opened.response().isPresent()) {
          if (map == null) throw invalid();
          ObjectNode resolution = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse
              .resolveReferenceV3(opened.response().get(), map).toJson();
          if (!resolution.equals(value.get("programResolution"))) throw invalid();
          requireHash(value, "programResolutionSha256", resolution);
          requireText(value, "actualInputFingerprint", opened.inputFingerprint());
        } else if (!value.path("programResolution").isNull()
            || !value.path("programResolutionSha256").isNull()
            || !value.path("actualInputFingerprint").isNull()) throw invalid();
      }
      outcomes.put(opened.taskRef(), opened);
    }
    if (!outcomes.keySet().equals(tasks)) throw invalid();
    return new VerifiedSelection(
        checkpoint,
        outcomes,
        indexes.get(resultFile).header(),
        local ? null : indexes.get(MAP_FILE).header(),
        tasks,
        indexed.receipt().payloadArtifacts(),
        new ReadCounts(
            Math.addExact(indexed.verifiedBytes(), captured.verifiedBytes()),
            Math.addExact(indexed.streamedBytes(), captured.streamedBytes()),
            retained,
            indexes.values().stream().mapToInt(i -> i.rows().size()).sum()));
  }

  private record Row(long offset, int length) {}

  private record Index(
      ObjectNode header, Map<String, Row> rows, Map<String, Optional<String>> declaredMapHashes,
      Set<String> rowKinds) {}

  private record OutcomeIdentity(String taskRef, String kind) {}

  private static Index locate(
      InputStream input,
      Set<String> selected,
      String source,
      String scope,
      boolean local,
      boolean mapRows, boolean includeFailedDispositions)
      throws IOException {
    byte[] headerBytes = headerBytes(input);
    ObjectNode header = object(JSON.parseCanonical(ImmutableBytes.copyOf(headerBytes)));
    Set<String> members = requireHeader(header, selected, source, scope, local, mapRows);
    boolean resolved = !mapRows && !local && OntologyUsePublicationContract.matchesSchema(
        RESOLVED_RESULT_SCHEMA, text(header, "schemaVersion"));
    String rowSchema = mapRows ? MAP_SCHEMA : resolved ? RESOLVED_RESULT_SCHEMA : RESULT_SCHEMA;
    Set<String> rowFields = mapRows ? MAP_FIELDS : local ? OUTCOME_FIELDS
        : resolved ? RESOLVED_PAIR_OUTCOME_FIELDS : PAIR_OUTCOME_FIELDS;
    String rowType = mapRows ? MAP_TYPE : local ? LOCAL_TYPE : PAIR_TYPE;
    Map<String, Row> rows = new LinkedHashMap<>();
    Map<String, Optional<String>> declaredMapHashes = new LinkedHashMap<>();
    Set<String> seen = new LinkedHashSet<>();
    Set<String> rowKinds = new LinkedHashSet<>();
    long base = headerBytes.length + 1L;
    try (JsonParser parser = FACTORY.createParser(input)) {
      parser.disable(JsonParser.Feature.AUTO_CLOSE_SOURCE);
      while (parser.nextToken() != null) {
        if (parser.currentToken() != JsonToken.START_OBJECT) throw invalid();
        long offset = base + parser.currentTokenLocation().getByteOffset();
        String task = null;
        String mapHash = null;
        boolean sourceMapNull = false;
        boolean resolutionPresent = false, resolutionHashPresent = false, fingerprintPresent = false;
        Set<String> fields = new HashSet<>();
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          if (parser.currentToken() != JsonToken.FIELD_NAME) throw invalid();
          String key = parser.currentName();
          fields.add(key);
          JsonToken token = parser.nextToken();
          if (token == null) throw invalid();
          switch (key) {
            case "artifactType" -> requireTokenText(parser, rowType);
            case "schemaVersion" -> requireTokenText(parser, rowSchema);
            case "recordKind" -> requireTokenText(parser, mapRows ? "SOURCE_MAP" : "OUTCOME");
            case "outcomeWireVersion" ->
                requireTokenText(parser, OntologyUsePublishedOutcome.VERSION);
            case "outcomeSha256" -> {
              if (token != JsonToken.VALUE_STRING || !hashText(parser.getText())) throw invalid();
            }
            case "sourceMapSha256" -> {
              if (token == JsonToken.VALUE_STRING && hashText(parser.getText()))
                mapHash = parser.getText();
              else if (token != JsonToken.VALUE_NULL) throw invalid();
            }
            case "outcome" -> {
              OutcomeIdentity identity = outcomeIdentity(parser);
              task = identity.taskRef();
              rowKinds.add(identity.kind());
            }
            case "taskRef" -> {
              if (!mapRows || token != JsonToken.VALUE_STRING || parser.getText().isBlank())
                throw invalid();
              task = parser.getText();
            }
            case "sourceMap" -> {
              if (token == JsonToken.VALUE_NULL) sourceMapNull = true;
              else if (token == JsonToken.START_OBJECT) parser.skipChildren();
              else throw invalid();
            }
            case "programResolution" -> {
              if (!resolved) throw invalid();
              if (token == JsonToken.START_OBJECT) { resolutionPresent = true; parser.skipChildren(); }
              else if (token != JsonToken.VALUE_NULL) throw invalid();
            }
            case "programResolutionSha256" -> {
              if (!resolved) throw invalid();
              if (token == JsonToken.VALUE_STRING && hashText(parser.getText())) resolutionHashPresent = true;
              else if (token != JsonToken.VALUE_NULL) throw invalid();
            }
            case "actualInputFingerprint" -> {
              if (!resolved) throw invalid();
              if (token == JsonToken.VALUE_STRING && hashText(parser.getText())) fingerprintPresent = true;
              else if (token != JsonToken.VALUE_NULL) throw invalid();
            }
            default -> throw invalid();
          }
        }
        if (!fields.equals(rowFields) || task == null || !seen.add(task)) throw invalid();
        if (resolved && (resolutionPresent != resolutionHashPresent || resolutionPresent != fingerprintPresent))
          throw invalid();
        if ((local || mapRows) && sourceMapNull != (mapHash == null)) throw invalid();
        declaredMapHashes.put(task, Optional.ofNullable(mapHash));
        if (selected.contains(task)) {
          if (mapHash == null && !includeFailedDispositions) throw invalid();
          long length = base + parser.currentLocation().getByteOffset() - offset;
          if (length <= 0 || length > ROW_LIMIT) throw limit("ROW");
          rows.put(task, new Row(offset, (int) length));
        }
      }
    }
    if ((!mapRows && !seen.equals(members))
        || !rows.keySet().equals(selected)
        || seen.size() != header.path("context").path("outcomeCount").longValue()) throw invalid();
    if (mapRows && header.path("context").has("stageTaskRefsSha256")
        && !OntologyPublicationSupport.sha256Hex(
                JSON.encodeCanonical(
                        com.fasterxml.jackson.databind.node.JsonNodeFactory.instance
                            .arrayNode()
                            .addAll(
                                seen.stream()
                                    .map(com.fasterxml.jackson.databind.node.TextNode::valueOf)
                                    .toList()))
                    .copyToByteArray())
            .equals(text(object(header.get("context")), "stageTaskRefsSha256"))) throw invalid();
    return new Index(header, Map.copyOf(rows), Map.copyOf(declaredMapHashes), Set.copyOf(rowKinds));
  }

  private static Map<String, ObjectNode> capture(InputStream input, Index index)
      throws IOException {
    byte[] h = headerBytes(input);
    if (!JSON.encodeCanonical(index.header()).equals(ImmutableBytes.copyOf(h))) throw invalid();
    long position = h.length + 1L;
    Map<String, ObjectNode> result = new LinkedHashMap<>();
    for (var e :
        index.rows().entrySet().stream()
            .sorted(Comparator.comparingLong(e -> e.getValue().offset()))
            .toList()) {
      Row row = e.getValue();
      long gap = row.offset() - position;
      if (gap < 0) throw invalid();
      byte[] buffer = new byte[8192];
      while (gap > 0) {
        int n = input.read(buffer, 0, (int) Math.min(buffer.length, gap));
        if (n < 0) throw invalid();
        gap -= n;
      }
      byte[] bytes = input.readNBytes(row.length());
      if (bytes.length != row.length()) throw invalid();
      result.put(e.getKey(), object(JSON.parseCanonical(ImmutableBytes.copyOf(bytes))));
      position = row.offset() + row.length();
    }
    return Map.copyOf(result);
  }

  private static Set<String> requireHeader(
      ObjectNode h,
      Set<String> selected,
      String source,
      String scope,
      boolean local,
      boolean mapRows) {
    requireFields(h, HEADER_FIELDS);
    requireText(h, "artifactType", mapRows ? MAP_TYPE : local ? LOCAL_TYPE : PAIR_TYPE);
    requireText(h, "recordKind", "HEADER");
    if (!mapRows && !local && OntologyUsePublicationContract.matchesSchema(
        RESOLVED_RESULT_SCHEMA, text(h, "schemaVersion"))) {
      requireText(h, "schemaVersion", RESOLVED_RESULT_SCHEMA);
    } else requireText(h, "schemaVersion", mapRows ? MAP_SCHEMA : RESULT_SCHEMA);
    ObjectNode c = object(h.get("context"));
    Set<String> expected = new HashSet<>(CONTEXT_FIELDS);
    boolean profiled = c.has("stageKinds") || c.has("stageProfile");
    if (!local && profiled) {
      expected.add("stageKinds");
      expected.add("stageProfile");
    }
    if (mapRows) {
      expected.remove("selectedTaskRefs");
      expected.remove("executionComplete");
      if (profiled || c.has("stageTaskRefsSha256")) expected.add("stageTaskRefsSha256");
      expected.add("firstCheckpoint");
    }
    requireFields(c, expected);
    requireText(c, "sourceKey", source);
    requireText(c, "scopeReceiptSha256", scope);
    requireText(c, "operation", local ? "SINGLE" : "CATALOG");
    if ((!mapRows && !c.path("executionComplete").isBoolean())
        || !hashText(text(c, "manifestSha256"))
        || !c.path("prerequisiteRuns").isArray()
        || !c.path("outcomeCount").isIntegralNumber()
        || c.path("outcomeCount").longValue() < 0) throw invalid();
    if (local) {
      JsonNode readingKind = c.path("readingKind");
      if ((!readingKind.isNull()
              && (!readingKind.isTextual() || !"LOCAL".equals(readingKind.textValue())))
          || !c.path("prerequisiteRuns").isEmpty()) throw invalid();
    } else if (profiled) {
      Set<String> kinds = strings(c.get("stageKinds"));
      Set<String> allowed = Set.of("REFERENCE", "COMPUTATION", "BUSINESS_BINDING");
      if (kinds.isEmpty() || !allowed.containsAll(kinds)) throw invalid();
      if (c.path("readingKind").isNull()) {
        requireText(c, "stageProfile", "MIXED_CATALOG");
      } else {
        String kind = text(c, "readingKind");
        requireText(c, "stageProfile", kind);
        if (!kinds.equals(Set.of(kind))) throw invalid();
      }
      requirePrerequisites(c, source);
    } else {
      // Existing publishers omit stage profiles for explicit kinds and standalone C.
      catalogKinds(c);
      requirePrerequisites(c, source);
      if (c.path("readingKind").isNull() && !c.path("prerequisiteRuns").isEmpty()) throw invalid();
    }
    if (mapRows) {
      if (!c.path("firstCheckpoint").isNull()) throw invalid();
      if (c.has("stageTaskRefsSha256")) {
        if (!hashText(text(c, "stageTaskRefsSha256"))) throw invalid();
      } else if (profiled || !catalogKinds(c).equals(Set.of("COMPUTATION"))
          || !c.path("prerequisiteRuns").isEmpty()) throw invalid();
      return null;
    }
    Set<String> members = strings(c.get("selectedTaskRefs"));
    if (c.path("outcomeCount").longValue() != members.size() || !members.containsAll(selected))
      throw invalid();
    return members;
  }

  private static void requireCrossHeaders(ObjectNode results, ObjectNode maps) {
    ObjectNode a = object(results.get("context")).deepCopy(),
        b = object(maps.get("context")).deepCopy();
    if (b.has("stageTaskRefsSha256")) requireText(
        b,
        "stageTaskRefsSha256",
        OntologyPublicationSupport.sha256Hex(
            JSON.encodeCanonical(a.get("selectedTaskRefs")).copyToByteArray()));
    a.remove(List.of("selectedTaskRefs", "executionComplete"));
    b.remove(List.of("firstCheckpoint", "stageTaskRefsSha256"));
    if (!JSON.encodeCanonical(a).equals(JSON.encodeCanonical(b))) throw invalid();
  }

  /** Receipt producer, not a self-declared header, authorizes the affected-stage shape. */
  private static void requireCatalogPolicy(Index index, boolean affected, boolean sourceSelection) {
    ObjectNode context = object(index.header().get("context"));
    if (sourceSelection) {
      if (!context.path("readingKind").isNull() || !context.has("stageKinds")
          || !strings(context.get("stageKinds")).equals(Set.of("REFERENCE", "BUSINESS_BINDING"))
          || context.path("outcomeCount").longValue() != 2) throw invalid();
      boolean hasLocal = false;
      for (JsonNode value : context.path("prerequisiteRuns")) {
        ObjectNode address = object(object(object(value).get("checkpoint")).get("address"));
        if (AnalysisStepKey.FLOW_INTERPRETATION.wireValue().equals(text(address, "analysisStepKey"))
            && address.path("moduleNumber").intValue() == 12
            && "ontology-single-recognizer".equals(text(address, "moduleKey"))) hasLocal = true;
      }
      if (!hasLocal) throw invalid();
    }
    if (context.has("stageKinds") && context.path("readingKind").isNull()) {
      Set<String> kinds = strings(context.get("stageKinds"));
      if (!affected && !kinds.equals(Set.of("REFERENCE", "COMPUTATION", "BUSINESS_BINDING")))
        throw invalid();
      if (affected && !index.rowKinds().isEmpty() && !kinds.equals(index.rowKinds())) throw invalid();
    }
    if (!affected) {
      for (JsonNode value : context.path("prerequisiteRuns")) {
        ObjectNode address = object(object(object(value).get("checkpoint")).get("address"));
        if (!AnalysisStepKey.FLOW_INTERPRETATION.wireValue().equals(text(address, "analysisStepKey"))
            || address.path("moduleNumber").intValue() != 12
            || !"ontology-single-recognizer".equals(text(address, "moduleKey"))) throw invalid();
      }
    }
  }

  private static Set<String> catalogKinds(ObjectNode context) {
    if (context.has("stageKinds")) return strings(context.get("stageKinds"));
    if (context.path("readingKind").isNull()) return Set.of("COMPUTATION");
    String kind = text(context, "readingKind");
    if (!Set.of("REFERENCE", "COMPUTATION", "BUSINESS_BINDING").contains(kind)) throw invalid();
    return Set.of(kind);
  }

  private static void requirePrerequisites(ObjectNode context, String source) {
    Set<String> seen = new HashSet<>();
    for (JsonNode value : context.path("prerequisiteRuns")) {
      ObjectNode p = object(value);
      requireFields(
          p,
          Set.of("checkpoint", "outcomeTaskRefsSha256", "runId", "sourceKey", "useManifestSha256"));
      requireText(p, "sourceKey", source);
      requireText(p, "useManifestSha256", text(context, "manifestSha256"));
      if (!hashText(text(p, "outcomeTaskRefsSha256"))) throw invalid();
      ObjectNode checkpoint = object(p.get("checkpoint"));
      requireFields(
          checkpoint,
          Set.of("address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256"));
      ObjectNode address = object(checkpoint.get("address"));
      requireFields(address, Set.of("analysisStepKey", "moduleKey", "moduleNumber", "runId"));
      requireText(address, "runId", text(p, "runId"));
      AnalysisRunId.parse(text(p, "runId"));
      if (!address.path("moduleNumber").isInt()) throw invalid();
      var parsed =
          new AnalysisStepModuleAddress(
              AnalysisRunId.parse(text(address, "runId")),
              AnalysisStepKey.parse(text(address, "analysisStepKey")),
              address.path("moduleNumber").intValue(),
              text(address, "moduleKey"));
      if ((!localAddress(parsed) && !pairAddress(parsed)) || !seen.add(text(p, "runId"))) throw invalid();
      ModuleArtifactRoot.parse(text(checkpoint, "moduleArtifactRoot"));
      ModuleReceiptId.parse(text(checkpoint, "moduleReceiptId"));
      Sha256Digest.parse(text(checkpoint, "moduleReceiptSha256"));
    }
  }

  private static void requireReceipt(
      ModuleReceipt receipt, ModulePublicationReference checkpoint, boolean local) {
    boolean sourceSelection = !local && OntologyCheckpointReader.isSourceSelectionReceipt(receipt);
    if (!(local ? localAddress(receipt.address()) : pairAddress(receipt.address()))
        || !OntologyUsePublicationContract.isCompleteScopedProducer(receipt.moduleVersion())
        || !receipt.address().equals(checkpoint.address())) throw invalid();
    Map<String, String[]> expected =
        local
            ? Map.of(
                LOCAL_FILE,
                new String[] {LOCAL_TYPE, RESULT_SCHEMA},
                "ontology-single-coverage.json",
                new String[] {"FLOW_INTERPRETATION_ONTOLOGY_COVERAGE", "ontology-use-coverage-v2"},
                "ontology-task-manifest.json",
                new String[] {
                  "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST", "ontology-use-task-manifest-v2"
                })
            : Map.of(
                PAIR_FILE,
                new String[] {PAIR_TYPE, sourceSelection ? RESOLVED_RESULT_SCHEMA : RESULT_SCHEMA},
                MAP_FILE,
                new String[] {MAP_TYPE, MAP_SCHEMA},
                "ontology-admission.json",
                new String[] {
                  "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION", "ontology-use-admission-v2"
                },
                "ontology-catalog.json",
                new String[] {"REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG", "ontology-use-catalog-v2"},
                "ontology-coverage.json",
                new String[] {
                  "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE", sourceSelection
                      ? OntologyUsePublicationContract.SOURCE_SELECTION_COVERAGE_SCHEMA : "ontology-use-coverage-v2"
                });
    Set<String> seen = new HashSet<>();
    for (ArtifactDescriptor d : receipt.payloadArtifacts()) {
      String[] spec = expected.get(d.fileName());
      if (spec == null
          || !seen.add(d.fileName())
          || !spec[0].equals(d.artifactType())
          || !(sourceSelection && "ontology-coverage.json".equals(d.fileName())
              ? spec[1].equals(d.schemaVersion())
              : OntologyUsePublicationContract.matchesProducerSchema(receipt.moduleVersion(), spec[1], d.schemaVersion()))
          || (d.fileName().endsWith(".jsonl")
                  ? CanonicalMediaType.APPLICATION_X_NDJSON
                  : CanonicalMediaType.APPLICATION_JSON)
              != d.mediaType()) throw invalid();
    }
    if (!seen.equals(expected.keySet())) throw invalid();
  }

  private static boolean localAddress(ModulePublicationAddress value) {
    return value instanceof AnalysisStepModuleAddress a
        && a.analysisStepKey() == AnalysisStepKey.FLOW_INTERPRETATION
        && a.moduleNumber() == 12
        && "ontology-single-recognizer".equals(a.moduleKey());
  }

  private static boolean pairAddress(ModulePublicationAddress value) {
    return value instanceof AnalysisStepModuleAddress a
        && a.analysisStepKey() == AnalysisStepKey.REPOSITORY_KNOWLEDGE
        && a.moduleNumber() == 6
        && "ontology-catalog-publisher".equals(a.moduleKey());
  }

  private static byte[] headerBytes(InputStream input) throws IOException {
    ByteArrayOutputStream h = new ByteArrayOutputStream();
    int b;
    while ((b = input.read()) != -1 && b != '\n') {
      if (h.size() >= 1024 * 1024) throw invalid();
      h.write(b);
    }
    if (b != '\n') throw invalid();
    return h.toByteArray();
  }

  private static OutcomeIdentity outcomeIdentity(JsonParser p) throws IOException {
    if (p.currentToken() != JsonToken.START_OBJECT) throw invalid();
    String task = null, kind = null;
    while (p.nextToken() != JsonToken.END_OBJECT) {
      if (p.currentToken() != JsonToken.FIELD_NAME) throw invalid();
      String name = p.currentName();
      if (p.nextToken() == null) throw invalid();
      if ("taskRef".equals(name)) {
        if (p.currentToken() != JsonToken.VALUE_STRING || p.getText().isBlank()) throw invalid();
        task = p.getText();
      } else if ("kind".equals(name)) {
        if (p.currentToken() != JsonToken.VALUE_STRING || p.getText().isBlank()) throw invalid();
        kind = p.getText();
      } else p.skipChildren();
    }
    if (task == null || kind == null) throw invalid();
    return new OutcomeIdentity(task, kind);
  }

  private static Set<String> strings(JsonNode value) {
    if (value == null || !value.isArray()) throw invalid();
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode v : value)
      if (!v.isTextual() || v.textValue().isBlank() || !result.add(v.textValue())) throw invalid();
    return Set.copyOf(result);
  }

  private static ObjectNode object(JsonNode value) {
    if (!(value instanceof ObjectNode o)) throw invalid();
    return o;
  }

  private static String text(ObjectNode n, String name) {
    if (!n.path(name).isTextual()) throw invalid();
    return n.path(name).textValue();
  }

  private static void requireText(ObjectNode n, String field, String expected) {
    if (!("schemaVersion".equals(field)
        ? OntologyUsePublicationContract.matchesSchema(expected, text(n, field))
        : expected.equals(text(n, field)))) throw invalid();
  }

  private static void requireFields(ObjectNode n, Set<String> expected) {
    Set<String> actual = new HashSet<>();
    n.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) throw invalid();
  }

  private static void requireHash(ObjectNode row, String field, JsonNode value) {
    requireText(
        row,
        field,
        OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()));
  }

  private static boolean hashText(String value) {
    return value != null && value.matches("[0-9a-f]{64}");
  }

  private static void requireTokenText(JsonParser p, String expected) throws IOException {
    if (p.currentToken() != JsonToken.VALUE_STRING || !OntologyUsePublicationContract.matchesSchema(expected, p.getText()))
      throw invalid();
  }

  private static IllegalArgumentException limit(String kind) {
    return new IllegalArgumentException("ONTOLOGY_SELECTED_CANONICAL_" + kind + "_LIMIT");
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ONTOLOGY_SELECTED_CANONICAL_OUTCOME_INVALID");
  }
}
