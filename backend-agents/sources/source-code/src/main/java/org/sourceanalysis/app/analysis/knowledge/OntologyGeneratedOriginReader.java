package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.CanonicalEnvelopeKind;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceipt;
import org.sourceanalysis.app.artifact.PublicContentExposure;

/**
 * Selects saved bytes and identities for one isolated generated relation in an append-only v8.
 * This capability does not authenticate upstream outcomes, physical source, or correction permission.
 */
public final class OntologyGeneratedOriginReader {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonFactory FACTORY = new JsonFactory()
      .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
  private static final ObjectMapper MAPPER = new ObjectMapper(FACTORY);
  private static final List<String> CATEGORIES = List.of("objects", "detailLines", "relations", "actions",
      "rules", "measures", "metrics", "dimensions", "effects", "processes");
  private static final Set<String> FILES = Set.of(OntologyCatalogPublisher.CATALOG_FILE,
      OntologyCatalogPublisher.COVERAGE_FILE, OntologyCatalogPublisher.ADMISSION_FILE,
      OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.SOURCE_MAP_FILE);
  private static final String READING_PREFIX = "refinement-reading:";
  private OntologyGeneratedOriginReader() {}

  public record ReadingProfile(String taskKey, int sequence, String kind, String slot) {}

  /** Store-created facts only. Complete original authority is the downstream Loop's responsibility. */
  public static final class VerifiedFacts {
    private final ModulePublicationReference checkpoint;
    private final ObjectNode sourceBasis, scope, baseCheckpoint, budget, headerContext, selectedReading, isolated;
    private final List<ObjectNode> candidates, objects, origins;
    private final List<ReadingProfile> readings;
    private final Map<String, Set<String>> effectiveKeys;
    private final Set<String> beforeSlotKeys;
    private final String inputSha256;
    private final long verifiedBytes, streamedBytes;
    private VerifiedFacts(ModulePublicationReference checkpoint, ObjectNode coverage, Maps maps,
        Scan scan, Capture capture, long verifiedBytes, long streamedBytes) {
      this.checkpoint = checkpoint;
      sourceBasis = object(scan.root.path("sourceBasis")).deepCopy();
      scope = object(scan.root.path("scope")).deepCopy();
      baseCheckpoint = object(scan.root.path("baseCheckpoint")).deepCopy();
      budget = object(coverage.path("budget")).deepCopy(); headerContext = maps.context.deepCopy();
      selectedReading = maps.selected.deepCopy(); isolated = capture.isolated.deepCopy();
      candidates = copies(capture.candidates.values().stream().toList());
      objects = copies(capture.objects); origins = copies(scan.origins);
      readings = List.copyOf(maps.profiles.values().stream().sorted(java.util.Comparator.comparingInt(ReadingProfile::sequence)).toList());
      Map<String, Set<String>> keys = new LinkedHashMap<>();
      scan.keys.forEach((kind, values) -> keys.put(kind, Set.copyOf(values)));
      effectiveKeys = Collections.unmodifiableMap(keys); beforeSlotKeys = Set.copyOf(scan.beforeKeys);
      inputSha256 = text(coverage, "inputSha256"); this.verifiedBytes = verifiedBytes; this.streamedBytes = streamedBytes;
    }
    public ModulePublicationReference checkpoint() { return checkpoint; }
    public ObjectNode sourceBasis() { return sourceBasis.deepCopy(); }
    public ObjectNode scope() { return scope.deepCopy(); }
    public ObjectNode baseCheckpoint() { return baseCheckpoint.deepCopy(); }
    public ObjectNode budget() { return budget.deepCopy(); }
    public ObjectNode headerContext() { return headerContext.deepCopy(); }
    public String inputSha256() { return inputSha256; }
    public ObjectNode selectedReadingEvidence() { return selectedReading.deepCopy(); }
    public ObjectNode selectedIsolatedRow() { return isolated.deepCopy(); }
    public List<ObjectNode> selectedCandidates() { return copies(candidates); }
    public List<ObjectNode> canonicalRecords() { return candidates.stream().map(row -> object(row.path("record")).deepCopy()).toList(); }
    public List<ObjectNode> effectiveObjects() { return copies(objects); }
    public List<ObjectNode> origins() { return copies(origins); }
    public List<ReadingProfile> readings() { return readings; }
    public Map<String, Set<String>> effectiveKeys() { return effectiveKeys; }
    public Set<String> beforeSlotKeys() { return beforeSlotKeys; }
    public long verifiedBytes() { return verifiedBytes; }
    public long streamedBytes() { return streamedBytes; }
  }

  public static VerifiedFacts open(CanonicalModuleArtifactStore store, ModulePublicationReference v8,
      String selectedBuildTask, String slot, String relationPointer, Set<String> candidateTaskRefs) {
    if (store == null || v8 == null || !(v8.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE || address.moduleNumber() != 6
        || !"ontology-catalog-publisher".equals(address.moduleKey()) || blank(selectedBuildTask) || blank(slot)
        || candidateTaskRefs == null || candidateTaskRefs.isEmpty() || candidateTaskRefs.stream().anyMatch(OntologyGeneratedOriginReader::blank)
        || relationPointer == null || !relationPointer.startsWith("/byTarget/" + escape(slot) + "/records/links/")
        || !relationPointer.substring(relationPointer.lastIndexOf('/') + 1).matches("0|[1-9][0-9]*")) throw invalid();
    Set<String> selectedTasks = Set.copyOf(candidateTaskRefs);
    var metadata = store.visitVerifiedPayloads(v8, Set.of(OntologyCatalogPublisher.COVERAGE_FILE,
        OntologyCatalogPublisher.ADMISSION_FILE, OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.SOURCE_MAP_FILE),
        (descriptor, input) -> {
          policy(store, descriptor);
          if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(descriptor.fileName())) return sourceMaps(input, selectedBuildTask);
          if (descriptor.mediaType() == CanonicalMediaType.APPLICATION_JSON) return document(descriptor, input);
          drainJsonl(input); return null;
        });
    receipt(v8, metadata.receipt());
    ObjectNode coverage = null; Maps maps = null;
    for (var item : metadata.payloads()) {
      if (OntologyCatalogPublisher.COVERAGE_FILE.equals(item.descriptor().fileName())) coverage = (ObjectNode) item.value();
      if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(item.descriptor().fileName())) maps = (Maps) item.value();
    }
    if (coverage == null || maps == null || maps.selected == null
        || !"CANONICAL_PUBLICATION".equals(text(coverage, "inputOrigin"))
        || !text(coverage, "inputSha256").matches("[0-9a-f]{64}")) throw invalid();
    OntologyRefinementInput.Budget.reopen(object(coverage.path("budget")));
    maps.finish(slot, count(coverage.path("counts"), "sourceMaps"), count(coverage.path("counts"), "rawArtifacts"));
    JsonNode raw = maps.selected.path("readingResult").path("response").at(relationPointer);
    if (!(raw instanceof ObjectNode) || !raw.path("key").isTextual() || raw.path("key").asText().isBlank()) throw invalid();
    final String rawKey = raw.path("key").asText();
    final Maps selectedMaps = maps;
    var scanned = store.visitVerifiedPayloads(v8, Set.of(OntologyCatalogPublisher.CATALOG_FILE), (descriptor, input) -> {
      policy(store, descriptor); return scanCatalog(descriptor, input, selectedBuildTask, slot, rawKey, selectedTasks);
    });
    if (!metadata.receipt().equals(scanned.receipt()) || scanned.payloads().size() != 1) throw invalid();
    Scan scan = scanned.payloads().get(0).value();
    scan.finish(selectedMaps, selectedBuildTask, slot, selectedTasks, coverage);
    var captured = store.visitVerifiedPayloads(v8, Set.of(OntologyCatalogPublisher.CATALOG_FILE), (descriptor, input) -> capture(input, scan));
    if (!metadata.receipt().equals(captured.receipt()) || captured.payloads().size() != 1) throw invalid();
    Capture capture = captured.payloads().get(0).value();
    capture.finish(scan, selectedTasks, selectedMaps.refs);
    return new VerifiedFacts(v8, coverage, maps, scan, capture,
        metadata.verifiedBytes() + scanned.verifiedBytes() + captured.verifiedBytes(),
        metadata.streamedBytes() + scanned.streamedBytes() + captured.streamedBytes());
  }

  private static void receipt(ModulePublicationReference ref, ModuleReceipt receipt) {
    if (!ref.address().equals(receipt.address()) || !ref.moduleReceiptId().equals(receipt.moduleReceiptId())
        || !ref.moduleArtifactRoot().equals(receipt.moduleArtifactRoot()) || !"v8".equals(receipt.moduleVersion())
        || !Set.of(ModuleCompletionStatus.SUCCEEDED, ModuleCompletionStatus.SUCCEEDED_WITH_GAPS).contains(receipt.status())
        || receipt.payloadArtifacts().size() != FILES.size()
        || !receipt.payloadArtifacts().stream().map(ArtifactDescriptor::fileName).collect(java.util.stream.Collectors.toSet()).equals(FILES)) throw invalid();
  }

  private static void policy(CanonicalModuleArtifactStore store, ArtifactDescriptor descriptor) {
    String file = descriptor.fileName();
    String type, schema;
    if (file.equals(OntologyCatalogPublisher.CATALOG_FILE)) { type = OntologyCatalogPublisher.CATALOG_TYPE; schema = "ontology-refinement-catalog-v2"; }
    else if (file.equals(OntologyCatalogPublisher.COVERAGE_FILE)) { type = OntologyCatalogPublisher.COVERAGE_TYPE; schema = "ontology-refinement-coverage-v2"; }
    else if (file.equals(OntologyCatalogPublisher.ADMISSION_FILE)) { type = OntologyCatalogPublisher.ADMISSION_TYPE; schema = "ontology-refinement-admission-v2"; }
    else if (file.equals(OntologyCatalogPublisher.REFINEMENT_FILE)) { type = OntologyCatalogPublisher.REFINEMENT_TYPE; schema = "ontology-refinement-log-v2"; }
    else if (file.equals(OntologyCatalogPublisher.SOURCE_MAP_FILE)) { type = OntologyCatalogPublisher.SOURCE_MAP_TYPE; schema = "ontology-refinement-source-map-v2"; }
    else throw invalid();
    boolean rows = file.endsWith(".jsonl");
    var policy = store.resolveArtifactPolicy(new ArtifactPolicyKey(type, schema));
    if (!type.equals(descriptor.artifactType()) || !schema.equals(descriptor.schemaVersion())
        || policy.mediaType() != descriptor.mediaType()
        || policy.mediaType() != (rows ? CanonicalMediaType.APPLICATION_X_NDJSON : CanonicalMediaType.APPLICATION_JSON)
        || policy.envelopeKind() != (rows ? CanonicalEnvelopeKind.CANONICAL_JSONL : CanonicalEnvelopeKind.STANDALONE_JSON)
        || !descriptor.artifactId().value().startsWith(policy.artifactIdPrefix() + ":")
        || policy.publicContentExposure() != (Set.of(OntologyCatalogPublisher.COVERAGE_FILE, OntologyCatalogPublisher.ADMISSION_FILE).contains(file)
            ? PublicContentExposure.PATH_FREE_COMPLETE_UTF8 : PublicContentExposure.METADATA_ONLY)) throw invalid();
  }

  private static ObjectNode document(ArtifactDescriptor descriptor, InputStream input) throws IOException {
    try (JsonParser parser = FACTORY.createParser(input)) {
      ObjectNode node = object(MAPPER.readTree(parser));
      if (parser.nextToken() != null || !descriptor.artifactType().equals(text(node, "artifactType"))
          || !descriptor.schemaVersion().equals(text(node, "schemaVersion")) || !descriptor.artifactId().value().equals(text(node, "artifactId"))) throw invalid();
      node.remove(List.of("artifactType", "artifactId")); return node;
    }
  }

  private static void drainJsonl(InputStream input) throws IOException {
    try (JsonParser parser = FACTORY.createParser(input)) {
      boolean any = false;
      while (parser.nextToken() != null) { require(parser, JsonToken.START_OBJECT); parser.skipChildren(); any = true; }
      if (!any) throw invalid();
    }
  }

  private static final class Maps {
    ObjectNode context, selected;
    final Map<String, ReadingProfile> profiles = new LinkedHashMap<>();
    final Set<String> refs = new HashSet<>();
    void finish(String slot, int expected, int rawCount) {
      if (context == null || refs.size() != expected || count(context, "sourceMapCount") != expected
          || profiles.isEmpty() || profiles.size() != rawCount) throw invalid();
      Set<Integer> sequences = new HashSet<>();
      for (ReadingProfile reading : profiles.values())
        if (!sequences.add(reading.sequence()) || !"BUILD".equals(reading.kind()) || blank(reading.slot())) throw invalid();
      for (int i = 0; i < profiles.size(); i++) if (!sequences.contains(i)) throw invalid();
      ReadingProfile target = profiles.get(text(selected, "taskKey"));
      if (target == null || !slot.equals(target.slot())) throw invalid();
    }
  }

  private static Maps sourceMaps(InputStream input, String selectedTask) throws IOException {
    Maps result = new Maps();
    try (JsonParser parser = FACTORY.createParser(input)) {
      int index = 0;
      while (parser.nextToken() != null) {
        require(parser, JsonToken.START_OBJECT);
        if (index++ == 0) {
          ObjectNode header = object(MAPPER.readTree(parser));
          if (!"ontology-refinement-source-map-v2".equals(text(header, "schemaVersion"))
              || !OntologyCatalogPublisher.SOURCE_MAP_TYPE.equals(text(header, "artifactType"))
              || !"HEADER".equals(text(header, "recordKind"))) throw invalid();
          result.context = object(header.path("context")); continue;
        }
        String ref = null, digest = null, state = null;
        ObjectNode selected = null; ReadingProfile profile = null;
        Set<String> fields = new HashSet<>();
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          String field = parser.currentName(); fields.add(field); parser.nextToken();
          if (field.equals("ref")) ref = parser.getValueAsString();
          else if (field.equals("valueSha256")) digest = parser.getValueAsString();
          else if (field.equals("verificationState")) state = parser.getValueAsString();
          else if (field.equals("value")) {
            if (ref == null) throw invalid();
            if (ref.equals(READING_PREFIX + selectedTask)) {
              selected = object(MAPPER.readTree(parser)); profile = profile(selected);
            } else if (ref.startsWith(READING_PREFIX)) profile = readingProfile(parser);
            else parser.skipChildren();
          } else if (field.equals("schemaVersion")) { if (!"ontology-refinement-source-map-v2".equals(parser.getValueAsString())) throw invalid(); }
          else if (field.equals("artifactType")) { if (!OntologyCatalogPublisher.SOURCE_MAP_TYPE.equals(parser.getValueAsString())) throw invalid(); }
          else if (field.equals("recordKind")) { if (!"SOURCE_MAP".equals(parser.getValueAsString())) throw invalid(); }
          else parser.skipChildren();
        }
        if (!fields.equals(Set.of("schemaVersion", "artifactType", "recordKind", "ref", "value", "valueSha256", "verificationState"))
            || blank(ref) || digest == null || !digest.matches("[0-9a-f]{64}") || !result.refs.add(ref)) throw invalid();
        if (ref.startsWith(READING_PREFIX)) {
          if (profile == null || !ref.equals(READING_PREFIX + profile.taskKey())
              || !"REQUIRES_READING_VERIFICATION".equals(state) || result.profiles.putIfAbsent(profile.taskKey(), profile) != null) throw invalid();
          if (selected != null) {
            if (result.selected != null || !hash(selected).equals(digest)) throw invalid();
            result.selected = selected;
          }
        }
      }
    }
    return result;
  }

  private static ReadingProfile profile(ObjectNode value) {
    if (!fields(value).equals(Set.of("schemaVersion", "taskKey", "sequence", "actualInput", "readingResult", "rawSha256"))
        || !"ontology-refinement-reading-evidence-v2".equals(text(value, "schemaVersion"))) throw invalid();
    ObjectNode reading = object(value.path("readingResult"));
    String task = text(value, "taskKey");
    String slot = onlyField(value.path("actualInput").path("targetSlots"));
    if (!task.equals(text(reading, "taskKey")) || !"BUILD".equals(text(reading, "kind"))
        || !"ontology-refinement-response-v2".equals(reading.path("response").path("schemaVersion").asText())
        || !slot.equals(onlyField(reading.path("response").path("byTarget")))
        || !task.equals(reading.path("metadata").path("frozenTask").path("taskKey").asText())
        || !"BUILD".equals(reading.path("metadata").path("frozenTask").path("kind").asText())) throw invalid();
    return new ReadingProfile(task, count(value, "sequence"), "BUILD", slot);
  }

  /** Reads only the finite profile fields of an unselected reading; source bodies are skipped. */
  private static ReadingProfile readingProfile(JsonParser parser) throws IOException {
    require(parser, JsonToken.START_OBJECT);
    String version = null, task = null, kind = null, readingTask = null, slot = null, responseSlot = null, responseVersion = null;
    int sequence = -1;
    Set<String> fields = new HashSet<>();
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      String field = parser.currentName(); fields.add(field); parser.nextToken();
      if (field.equals("schemaVersion")) version = parser.getValueAsString();
      else if (field.equals("taskKey")) task = parser.getValueAsString();
      else if (field.equals("sequence")) { if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT) throw invalid(); sequence = parser.getIntValue(); }
      else if (field.equals("actualInput")) {
        require(parser, JsonToken.START_OBJECT);
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          String member = parser.currentName(); parser.nextToken();
          if (member.equals("targetSlots")) slot = singleSlot(parser); else parser.skipChildren();
        }
      } else if (field.equals("readingResult")) {
        require(parser, JsonToken.START_OBJECT);
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          String member = parser.currentName(); parser.nextToken();
          if (member.equals("kind")) kind = parser.getValueAsString();
          else if (member.equals("taskKey")) readingTask = parser.getValueAsString();
          else if (member.equals("response")) {
            require(parser, JsonToken.START_OBJECT);
            while (parser.nextToken() != JsonToken.END_OBJECT) {
              String responseField = parser.currentName(); parser.nextToken();
              if (responseField.equals("schemaVersion")) responseVersion = parser.getValueAsString();
              else if (responseField.equals("byTarget")) responseSlot = singleSlot(parser);
              else parser.skipChildren();
            }
          } else parser.skipChildren();
        }
      } else parser.skipChildren();
    }
    if (!fields.equals(Set.of("schemaVersion", "taskKey", "sequence", "actualInput", "readingResult", "rawSha256"))
        || !"ontology-refinement-reading-evidence-v2".equals(version) || blank(task) || !task.equals(readingTask)
        || sequence < 0 || !"BUILD".equals(kind) || !"ontology-refinement-response-v2".equals(responseVersion)
        || blank(slot) || !slot.equals(responseSlot)) throw invalid();
    return new ReadingProfile(task, sequence, kind, slot);
  }

  private static String singleSlot(JsonParser parser) throws IOException {
    require(parser, JsonToken.START_OBJECT); String key = null;
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      if (key != null) throw invalid(); key = parser.currentName(); parser.nextToken(); parser.skipChildren();
    }
    if (blank(key)) throw invalid(); return key;
  }

  private static final class Scan {
    final ObjectNode root = JsonNodeFactory.instance.objectNode();
    final Map<String, Set<String>> keys = new LinkedHashMap<>();
    final List<ObjectNode> origins = new ArrayList<>();
    final Map<String, Integer> candidates = new LinkedHashMap<>(), unadopted = new LinkedHashMap<>(), objects = new LinkedHashMap<>();
    final Set<String> candidateTasks = new HashSet<>(), unadoptedTasks = new HashSet<>(), dispositions = new HashSet<>();
    final Set<String> beforeKeys = new LinkedHashSet<>();
    final Set<Integer> selectedObjects = new LinkedHashSet<>();
    int isolatedIndex = -1;
    void finish(Maps maps, String task, String slot, Set<String> selectedTasks, ObjectNode coverage) {
      for (String field : List.of("sourceBasis", "scope", "baseCheckpoint"))
        if (!root.path(field).equals(maps.context.path(field))) throw invalid();
      ObjectNode scope = object(root.path("scope"));
      OntologyRefinementInput.Scope.reopen(scope);
      Set<String> scoped = new HashSet<>();
      scope.path("taskRefs").forEach(ref -> scoped.add(ref.asText()));
      if (!"ontology-refinement-scoped-base-v2".equals(root.path("baseCheckpoint").path("schemaVersion").asText())
          || !candidateTasks.equals(scoped) || !candidateTasks.equals(unadoptedTasks) || !candidateTasks.equals(dispositions)
          || candidateTasks.size() != count(coverage.path("counts"), "records")
          || !candidates.keySet().equals(selectedTasks) || !unadopted.keySet().equals(selectedTasks) || isolatedIndex < 0) throw invalid();
      Set<String> allKeys = new HashSet<>(), addresses = new HashSet<>(), sourceKeys = new HashSet<>();
      for (Set<String> values : keys.values()) for (String key : values) if (!allKeys.add(key)) throw invalid();
      Map<String, ReadingProfile> readingSlots = new HashMap<>();
      maps.profiles.values().forEach(profile -> readingSlots.put(profile.taskKey() + ":" + profile.slot(), profile));
      int targetSequence = maps.profiles.get(task).sequence();
      for (ObjectNode origin : origins) {
        if (!fields(origin).equals(Set.of("taskKey", "category", "localKey", "address"))) throw invalid();
        String address = text(origin, "address"), category = text(origin, "category"), originTask = text(origin, "taskKey");
        ReadingProfile profile = readingSlots.get(originTask);
        if (profile == null || !keys.getOrDefault(category, Set.of()).contains(address) || !addresses.add(address)
            || !sourceKeys.add(originTask + "\0" + text(origin, "localKey"))) throw invalid();
        if (profile.sequence() < targetSequence) beforeKeys.add(address);
        if (originTask.equals(task + ":" + slot) && category.equals("objects")) {
          Integer index = objects.get(address); if (index == null) throw invalid(); selectedObjects.add(index);
        }
      }
      if (!addresses.equals(allKeys)) throw invalid();
    }
  }

  private static Scan scanCatalog(ArtifactDescriptor descriptor, InputStream input, String task,
      String slot, String rawKey, Set<String> selectedTasks) throws IOException {
    Scan scan = new Scan(); for (String category : CATEGORIES) scan.keys.put(category, new LinkedHashSet<>());
    try (JsonParser parser = FACTORY.createParser(input)) {
      require(parser.nextToken(), JsonToken.START_OBJECT); Set<String> seen = new HashSet<>();
      while (parser.nextToken() != JsonToken.END_OBJECT) {
        String field = parser.currentName(); seen.add(field); parser.nextToken();
        if (Set.of("artifactId", "artifactType", "schemaVersion", "sourceBasis", "scope", "baseCheckpoint").contains(field)) scan.root.set(field, MAPPER.readTree(parser));
        else if (CATEGORIES.contains(field)) {
          require(parser, JsonToken.START_ARRAY); int index = 0;
          while (parser.nextToken() != JsonToken.END_ARRAY) {
            String key = recordKey(parser);
            if (blank(key) || !scan.keys.get(field).add(key)) throw invalid();
            if (field.equals("objects")) scan.objects.put(key, index); index++;
          }
        } else if (field.equals("metadata")) {
          require(parser, JsonToken.START_OBJECT);
          while (parser.nextToken() != JsonToken.END_OBJECT) {
            String member = parser.currentName(); parser.nextToken();
            if (member.equals("responseLocalKeyOrigins")) {
              require(parser, JsonToken.START_ARRAY);
              while (parser.nextToken() != JsonToken.END_ARRAY) scan.origins.add(object(MAPPER.readTree(parser)));
            } else parser.skipChildren();
          }
        } else if (field.equals("isolated")) {
          require(parser, JsonToken.START_ARRAY); int index = 0;
          while (parser.nextToken() != JsonToken.END_ARRAY) {
            ObjectNode identity = isolatedIdentity(parser);
            if ((task + ":" + slot).equals(identity.path("taskKey").asText())
                && "relations".equals(identity.path("category").asText()) && rawKey.equals(identity.path("recordKey").asText())) {
              if (scan.isolatedIndex >= 0 || !"BUILD".equals(identity.path("kind").asText()) || blank(identity.path("isolationReason").asText())) throw invalid();
              scan.isolatedIndex = index;
            }
            index++;
          }
        } else if (field.equals("projectionData")) projectionIdentities(parser, scan, selectedTasks);
        else parser.skipChildren();
      }
      Set<String> expectedFields = new HashSet<>(CATEGORIES);
      expectedFields.addAll(Set.of("artifactId", "artifactType", "schemaVersion", "sourceBasis", "scope", "baseCheckpoint", "metadata", "isolated", "projectionData", "issues", "quarantined"));
      if (parser.nextToken() != null || !seen.equals(expectedFields)
          || !descriptor.artifactId().value().equals(text(scan.root, "artifactId"))
          || !descriptor.artifactType().equals(text(scan.root, "artifactType"))
          || !descriptor.schemaVersion().equals(text(scan.root, "schemaVersion"))) throw invalid();
    }
    return scan;
  }

  private static void projectionIdentities(JsonParser parser, Scan scan, Set<String> selectedTasks) throws IOException {
    require(parser, JsonToken.START_OBJECT); Set<String> seen = new HashSet<>();
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      String field = parser.currentName(); seen.add(field); parser.nextToken();
      if (!Set.of("candidateRecords", "unadoptedRecords", "taskDispositions").contains(field)) { parser.skipChildren(); continue; }
      require(parser, JsonToken.START_ARRAY); int index = 0;
      while (parser.nextToken() != JsonToken.END_ARRAY) {
        require(parser, JsonToken.START_OBJECT); ObjectNode identity = null; String task = null; int candidateCount = -1;
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          String member = parser.currentName(); parser.nextToken();
          if (member.equals("identity")) identity = object(MAPPER.readTree(parser));
          else if (member.equals("taskRef")) task = parser.getValueAsString();
          else if (member.equals("candidates") && field.equals("taskDispositions")) {
            require(parser, JsonToken.START_ARRAY); candidateCount = 0;
            while (parser.nextToken() != JsonToken.END_ARRAY) { parser.skipChildren(); candidateCount++; }
          } else parser.skipChildren();
        }
        if (field.equals("taskDispositions")) {
          if (blank(task) || !scan.dispositions.add(task) || candidateCount != 1) throw invalid();
        } else {
          if (identity == null || !"CANONICAL_PUBLICATION".equals(text(identity, "sourceKind"))) throw invalid();
          task = text(identity, "taskRef");
          Set<String> tasks = field.equals("candidateRecords") ? scan.candidateTasks : scan.unadoptedTasks;
          if (!tasks.add(task)) throw invalid();
          if (selectedTasks.contains(task)) (field.equals("candidateRecords") ? scan.candidates : scan.unadopted).put(task, index);
        }
        index++;
      }
    }
    if (!seen.containsAll(Set.of("candidateRecords", "unadoptedRecords", "taskDispositions"))) throw invalid();
  }

  private static String recordKey(JsonParser parser) throws IOException {
    require(parser, JsonToken.START_OBJECT); String key = null;
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      String field = parser.currentName(); parser.nextToken();
      if (field.equals("key")) { if (parser.currentToken() != JsonToken.VALUE_STRING) throw invalid(); key = parser.getText(); }
      else parser.skipChildren();
    }
    return key;
  }

  private static ObjectNode isolatedIdentity(JsonParser parser) throws IOException {
    require(parser, JsonToken.START_OBJECT); ObjectNode result = JsonNodeFactory.instance.objectNode();
    while (parser.nextToken() != JsonToken.END_OBJECT) {
      String field = parser.currentName(); parser.nextToken();
      if (Set.of("taskKey", "category", "kind", "isolationReason").contains(field)) result.put(field, parser.getValueAsString());
      else if (field.equals("record")) result.put("recordKey", recordKey(parser));
      else parser.skipChildren();
    }
    return result;
  }

  private static final class Capture {
    final Map<String, ObjectNode> candidates = new LinkedHashMap<>(), unadopted = new LinkedHashMap<>();
    final List<ObjectNode> objects = new ArrayList<>(); ObjectNode isolated;
    void finish(Scan scan, Set<String> selectedTasks, Set<String> sourceRefs) {
      if (!candidates.keySet().equals(selectedTasks) || !unadopted.keySet().equals(selectedTasks) || isolated == null
          || objects.size() != scan.selectedObjects.size()) throw invalid();
      for (String task : selectedTasks) {
        ObjectNode candidate = candidates.get(task), record = object(candidate.path("record")), identity = object(candidate.path("identity"));
        if (!candidate.equals(unadopted.get(task)) || !task.equals(text(record, "taskRef"))
            || !"CANONICAL_PUBLICATION".equals(text(record, "sourceKind")) || !candidate.path("recordKeys").equals(record.path("recordKeys"))) throw invalid();
        for (String field : List.of("taskRef", "kind", "sourceKind", "responseFingerprint", "inputFingerprint"))
          if (!identity.path(field).equals(record.path(field))) throw invalid();
        if (!record.path("sourceMapRefs").isArray()) throw invalid();
        for (JsonNode ref : record.path("sourceMapRefs")) if (!ref.isTextual() || !sourceRefs.contains(ref.textValue())) throw invalid();
      }
    }
  }

  private static Capture capture(InputStream input, Scan scan) throws IOException {
    Capture result = new Capture();
    try (JsonParser parser = FACTORY.createParser(input)) {
      require(parser.nextToken(), JsonToken.START_OBJECT);
      while (parser.nextToken() != JsonToken.END_OBJECT) {
        String field = parser.currentName(); parser.nextToken();
        if (field.equals("objects") || field.equals("isolated")) {
          require(parser, JsonToken.START_ARRAY); int index = 0;
          while (parser.nextToken() != JsonToken.END_ARRAY) {
            if (field.equals("objects") && scan.selectedObjects.contains(index)) result.objects.add(object(MAPPER.readTree(parser)));
            else if (field.equals("isolated") && index == scan.isolatedIndex) result.isolated = object(MAPPER.readTree(parser));
            else parser.skipChildren(); index++;
          }
        } else if (field.equals("projectionData")) {
          require(parser, JsonToken.START_OBJECT);
          while (parser.nextToken() != JsonToken.END_OBJECT) {
            String member = parser.currentName(); parser.nextToken();
            if (!Set.of("candidateRecords", "unadoptedRecords").contains(member)) { parser.skipChildren(); continue; }
            Map<String, Integer> indices = member.equals("candidateRecords") ? scan.candidates : scan.unadopted;
            Map<String, ObjectNode> output = member.equals("candidateRecords") ? result.candidates : result.unadopted;
            Map<Integer, String> tasks = new HashMap<>(); indices.forEach((task, index) -> tasks.put(index, task));
            require(parser, JsonToken.START_ARRAY); int index = 0;
            while (parser.nextToken() != JsonToken.END_ARRAY) {
              String task = tasks.get(index++);
              if (task != null) output.put(task, object(MAPPER.readTree(parser))); else parser.skipChildren();
            }
          }
        } else parser.skipChildren();
      }
      if (parser.nextToken() != null) throw invalid();
    }
    return result;
  }

  private static List<ObjectNode> copies(List<ObjectNode> values) { return values.stream().map(ObjectNode::deepCopy).toList(); }
  private static String onlyField(JsonNode node) { if (!node.isObject() || node.size() != 1) throw invalid(); return node.fieldNames().next(); }
  private static ObjectNode object(JsonNode node) { if (!(node instanceof ObjectNode object)) throw invalid(); return object; }
  private static Set<String> fields(JsonNode node) { Set<String> fields = new HashSet<>(); node.fieldNames().forEachRemaining(fields::add); return fields; }
  private static int count(JsonNode node, String field) { JsonNode value = node.path(field); if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 0) throw invalid(); return value.intValue(); }
  private static String text(JsonNode node, String field) { JsonNode value = node.path(field); if (!value.isTextual() || value.textValue().isBlank()) throw invalid(); return value.textValue(); }
  private static boolean blank(String value) { return value == null || value.isBlank(); }
  private static String escape(String value) { return value.replace("~", "~0").replace("/", "~1"); }
  private static String hash(JsonNode value) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()); }
  private static void require(JsonParser parser, JsonToken token) { require(parser.currentToken(), token); }
  private static void require(JsonToken actual, JsonToken token) { if (actual != token) throw invalid(); }
  private static IllegalArgumentException invalid() { return new IllegalArgumentException("invalid bounded generated origin"); }
}
