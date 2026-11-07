package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.*;

class OntologyGeneratedOriginReaderTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String TASK = "selected-build", SLOT = "slot-1";
  private static final String POINTER = "/byTarget/slot-1/records/links/0";
  private static final List<String> CATEGORIES = List.of("objects", "detailLines", "relations", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes");
  @TempDir Path temporary;

  @Test
  void selectsOneSavedOriginAndEarlierKeysWithoutWholePublicationReopen() throws Exception {
    try (Fixture fixture = install(data -> {})) {
      Object facts = open(fixture);
      assertThat(node(facts, "sourceBasis")).isEqualTo(fixture.data.catalog.path("sourceBasis"));
      assertThat(node(facts, "scope")).isEqualTo(fixture.data.catalog.path("scope"));
      assertThat(node(facts, "selectedIsolatedRow").path("record").path("key").asText()).isEqualTo("selected-link");
      assertThat(list(facts, "selectedCandidates")).hasSize(1);
      assertThat(list(facts, "effectiveObjects")).hasSize(1);
      assertThat(list(facts, "readings")).hasSize(3);
      assertThat(invoke(facts, "beforeSlotKeys")).isEqualTo(Set.of(address("earlier-build", "object-0")));
      assertThat(invoke(facts, "inputSha256")).isEqualTo("d".repeat(64));
      ObjectNode detached = node(facts, "selectedReadingEvidence");
      detached.removeAll();
      assertThat(node(facts, "selectedReadingEvidence").path("taskKey").asText()).isEqualTo(TASK);
      assertThat(fixture.wholeReopens).isZero();
    }
  }

  @Test
  void rejectsDuplicateSelectedCandidateAndOriginMetadata() throws Exception {
    for (Consumer<Data> mutation : List.<Consumer<Data>>of(
        data -> data.catalog.withObject("/projectionData").withArray("candidateRecords").add(data.candidate.deepCopy()),
        data -> data.catalog.withObject("/metadata").withArray("responseLocalKeyOrigins").add(data.origins.get(0).deepCopy()))) {
      try (Fixture fixture = install(mutation)) {
        assertThatThrownBy(() -> open(fixture)).isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void rejectsNonBuildMultipleSlotsAndNoncontiguousSequences() throws Exception {
    for (Consumer<Data> mutation : List.<Consumer<Data>>of(
        data -> ((ObjectNode) data.readings.get(0).path("value").path("readingResult")).put("kind", "PATCH"),
        data -> ((ObjectNode) data.readings.get(0).path("value").path("actualInput").path("targetSlots")).putObject("other-slot"),
        data -> ((ObjectNode) data.readings.get(2).path("value")).put("sequence", 9))) {
      try (Fixture fixture = install(mutation)) {
        assertThatThrownBy(() -> open(fixture)).isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void rejectsEffectiveMemberWithoutOriginAndMissingSelectedIsolatedRow() throws Exception {
    for (Consumer<Data> mutation : List.<Consumer<Data>>of(
        data -> data.catalog.withArray("objects").addObject().put("key", "unowned-object"),
        data -> data.catalog.withArray("isolated").removeAll())) {
      try (Fixture fixture = install(mutation)) {
        assertThatThrownBy(() -> open(fixture)).isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void rejectsChangedSelectedPayloadBytesBeforeReturningFacts() throws Exception {
    try (Fixture fixture = install(data -> {})) {
      Path catalog;
      try (var paths = Files.walk(fixture.directory)) {
        catalog = paths.filter(path -> path.getFileName().toString().equals("ontology-catalog.json")).findFirst().orElseThrow();
      }
      Files.writeString(catalog, " ", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
      assertThatThrownBy(() -> open(fixture)).isInstanceOf(ArtifactStoreException.class);
    }
  }

  private static Object open(Fixture fixture) throws Exception {
    Class<?> reader;
    try { reader = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyGeneratedOriginReader"); }
    catch (ClassNotFoundException missing) { throw new AssertionError("RED: bounded generated-origin reader is missing", missing); }
    try {
      return reader.getMethod("open", CanonicalModuleArtifactStore.class, ModulePublicationReference.class,
          String.class, String.class, String.class, Set.class)
          .invoke(null, fixture.guard, fixture.reference, TASK, SLOT, POINTER, Set.of("local-a"));
    } catch (InvocationTargetException wrapped) {
      if (wrapped.getCause() instanceof Exception failure) throw failure;
      if (wrapped.getCause() instanceof Error failure) throw failure;
      throw wrapped;
    }
  }

  private static Object invoke(Object value, String getter) throws Exception { return value.getClass().getMethod(getter).invoke(value); }
  private static ObjectNode node(Object value, String getter) throws Exception { return (ObjectNode) invoke(value, getter); }
  private static List<?> list(Object value, String getter) throws Exception { return (List<?>) invoke(value, getter); }

  private Fixture install(Consumer<Data> mutation) throws Exception {
    Data data = new Data(); mutation.accept(data);
    Path directory = Files.createTempDirectory(temporary, "origin-");
    RunStoreHandle handle = RunStoreBootstrap.openForTest(directory);
    CanonicalArtifactPolicyRegistry registry = registry();
    CanonicalModuleArtifactStore store = new FileSystemCanonicalModuleArtifactStore(handle, JSON, registry,
        new ArtifactStoreLimits(5, 16_000_000, 32_000_000, 8));
    ObjectNode coverage = object().put("schemaVersion", "ontology-refinement-coverage-v2").put("inputOrigin", "CANONICAL_PUBLICATION").put("inputSha256", "d".repeat(64));
    coverage.putObject("budget").put("planId", "fixture-budget").put("maxStarts", 3).put("maxConcurrency", 1).put("usedStarts", 0);
    coverage.putObject("counts").put("records", data.catalog.path("projectionData").path("candidateRecords").size())
        .put("sourceMaps", data.readings.size() + 1).put("rawArtifacts", data.readings.size());
    ObjectNode header = header("ontology-refinement-source-map-v2", OntologyCatalogPublisher.SOURCE_MAP_TYPE);
    ObjectNode context = header.putObject("context");
    for (String field : List.of("sourceBasis", "scope", "baseCheckpoint")) context.set(field, data.catalog.get(field).deepCopy());
    context.put("sourceMapCount", data.readings.size() + 1);
    List<ObjectNode> maps = new ArrayList<>(); maps.add(header);
    ObjectNode canonical = map("canonical-outcome:local-a", object().put("sourceKey", "fixture-source")); maps.add(canonical);
    maps.addAll(data.readings);
    for (ObjectNode row : maps) if (row.has("value")) row.put("valueSha256", hash(row.path("value")));
    List<CanonicalModulePayload> payloads = List.of(
        OntologyPublicationSupport.standalonePayload(store, OntologyCatalogPublisher.CATALOG_FILE, OntologyCatalogPublisher.CATALOG_TYPE, "ontology-refinement-catalog-v2", data.catalog),
        OntologyPublicationSupport.standalonePayload(store, OntologyCatalogPublisher.COVERAGE_FILE, OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-refinement-coverage-v2", coverage),
        OntologyPublicationSupport.standalonePayload(store, OntologyCatalogPublisher.ADMISSION_FILE, OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-refinement-admission-v2", object().put("schemaVersion", "ontology-refinement-admission-v2")),
        OntologyPublicationSupport.jsonlPayload(store, OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-refinement-log-v2", List.of(header("ontology-refinement-log-v2", OntologyCatalogPublisher.REFINEMENT_TYPE))),
        OntologyPublicationSupport.jsonlPayload(store, OntologyCatalogPublisher.SOURCE_MAP_FILE, OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-refinement-source-map-v2", maps));
    AnalysisRunId run = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
    ModulePublicationReference reference = store.install(new ModuleInstallRequest(
        new AnalysisStepModuleAddress(run, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"), "v8", List.of(),
        new ArtifactControls(Sha256Digest.parse("a".repeat(64)), Sha256Digest.parse("b".repeat(64)), Sha256Digest.parse("c".repeat(64)), null, registry.reference()),
        ModuleCompletionStatus.SUCCEEDED_WITH_GAPS, List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"),
        payloads.stream().sorted(java.util.Comparator.comparing(CanonicalModulePayload::fileName)).toList())).reference();
    return new Fixture(directory, handle, store, reference, data);
  }

  private static CanonicalArtifactPolicyRegistry registry() throws Exception {
    ObjectNode body = object().put("schemaVersion", "artifact-policy-registry-v2");
    ArrayNode policies = body.putArray("policies");
    for (String suffix : List.of("ADMISSION", "CATALOG", "COVERAGE", "REFINEMENT", "SOURCE_MAP")) {
      String part = suffix.toLowerCase(java.util.Locale.ROOT).replace('_', '-');
      boolean rows = Set.of("REFINEMENT", "SOURCE_MAP").contains(suffix);
      policies.addObject().put("artifactType", "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + suffix)
          .put("schemaVersion", "ontology-refinement-" + (suffix.equals("REFINEMENT") ? "log" : part) + "-v2")
          .put("artifactIdPrefix", "fixture-" + part)
          .put("mediaType", rows ? "application/x-ndjson" : "application/json")
          .put("envelopeKind", rows ? "CANONICAL_JSONL" : "STANDALONE_JSON")
          .put("emptyJsonlAllowed", false)
          .put("publicContentExposure", Set.of("COVERAGE", "ADMISSION").contains(suffix) ? "PATH_FREE_COMPLETE_UTF8" : "METADATA_ONLY");
    }
    byte[] first = frame("canonical-artifact-policy-registry-id-v2".getBytes(StandardCharsets.UTF_8));
    byte[] second = frame(JSON.encodeCanonical(body).copyToByteArray());
    byte[] both = new byte[first.length + second.length];
    System.arraycopy(first, 0, both, 0, first.length); System.arraycopy(second, 0, both, first.length, second.length);
    body.put("artifactPolicyRegistryId", "artifact-policy-registry:" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(both)));
    return CanonicalArtifactPolicyRegistry.load(JSON.encodeCanonical(body), JSON);
  }

  private static byte[] frame(byte[] bytes) { return ByteBuffer.allocate(8 + bytes.length).putLong(bytes.length).put(bytes).array(); }
  private static String hash(com.fasterxml.jackson.databind.JsonNode value) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()); }
  private static ObjectNode object() { return JsonNodeFactory.instance.objectNode(); }
  private static ObjectNode header(String schema, String type) { return object().put("schemaVersion", schema).put("artifactType", type).put("recordKind", "HEADER"); }
  private static ObjectNode map(String ref, ObjectNode value) {
    ObjectNode row = header("ontology-refinement-source-map-v2", OntologyCatalogPublisher.SOURCE_MAP_TYPE);
    row.put("recordKind", "SOURCE_MAP").put("ref", ref).put("verificationState", ref.startsWith("refinement-reading:") ? "REQUIRES_READING_VERIFICATION" : "MATCHES_REOPENED_BASE");
    row.set("value", value); return row;
  }
  private static String address(String task, String key) { return "response-local:" + task + ":" + SLOT + ":objects:" + key; }

  private static final class Data {
    final ObjectNode catalog = object(), candidate = object();
    final ArrayNode origins;
    final List<ObjectNode> readings = new ArrayList<>();
    Data() {
      catalog.put("schemaVersion", "ontology-refinement-catalog-v2");
      catalog.putObject("sourceBasis").put("kind", "PREPARED_V1");
      catalog.putObject("scope").put("fingerprint", "e".repeat(64)).putArray("taskRefs").add("local-a").add("unused");
      catalog.putObject("baseCheckpoint").put("schemaVersion", "ontology-refinement-scoped-base-v2");
      for (String category : CATEGORIES) catalog.putArray(category);
      catalog.putArray("issues"); catalog.putArray("quarantined");
      origins = catalog.putObject("metadata").putArray("responseLocalKeyOrigins");
      ObjectNode record = candidate.putObject("record").put("taskRef", "local-a").put("sourceKind", "CANONICAL_PUBLICATION").put("kind", "LOCAL")
          .put("responseFingerprint", "b".repeat(64)).put("inputFingerprint", "c".repeat(64));
      record.putObject("payload").put("businessValue", "retained-source"); record.putArray("recordKeys");
      record.putArray("sourceMapRefs").add("canonical-outcome:local-a");
      ObjectNode identity = candidate.putObject("identity");
      for (String name : List.of("taskRef", "sourceKind", "kind", "responseFingerprint", "inputFingerprint")) identity.set(name, record.get(name));
      candidate.set("recordKeys", record.path("recordKeys").deepCopy());
      ObjectNode projection = catalog.putObject("projectionData");
      projection.putArray("candidateRecords").add(candidate);
      projection.putArray("unadoptedRecords").add(candidate.deepCopy());
      projection.putArray("taskDispositions").addObject().put("taskRef", "local-a").putArray("candidates").add(identity.deepCopy());
      ObjectNode unused = projection.withArray("candidateRecords").addObject();
      unused.putObject("identity").put("taskRef", "unused").put("sourceKind", "CANONICAL_PUBLICATION");
      unused.putObject("record").put("unused-source-body", "x".repeat(1024 * 1024));
      projection.withArray("unadoptedRecords").add(unused.deepCopy());
      projection.withArray("taskDispositions").addObject().put("taskRef", "unused").putArray("candidates").add(unused.path("identity").deepCopy());
      for (int i = 0; i < 3; i++) {
        String task = i == 0 ? "earlier-build" : i == 1 ? TASK : "later-build";
        String key = "object-" + i;
        origins.addObject().put("taskKey", task + ":" + SLOT).put("category", "objects").put("localKey", key).put("address", address(task, key));
        catalog.withArray("objects").addObject().put("key", address(task, key)).put("meaning", i == 1 ? "selected-generated-object" : "unselected-generated-object");
        ObjectNode evidence = object().put("schemaVersion", "ontology-refinement-reading-evidence-v2").put("taskKey", task).put("sequence", i).put("rawSha256", "f".repeat(64));
        evidence.putObject("actualInput").putObject("targetSlots").putObject(SLOT);
        ObjectNode reading = evidence.putObject("readingResult").put("taskKey", task).put("kind", "BUILD");
        ObjectNode records = reading.putObject("response").put("schemaVersion", "ontology-refinement-response-v2").putObject("byTarget").putObject(SLOT).putObject("records");
        records.putArray("objects").addObject().put("key", key);
        records.putArray("links").addObject().put("key", "selected-link");
        reading.putObject("metadata").putObject("frozenTask").put("taskKey", task).put("kind", "BUILD");
        readings.add(map("refinement-reading:" + task, evidence));
      }
      catalog.putArray("isolated").addObject().put("taskKey", TASK + ":" + SLOT).put("kind", "BUILD").put("category", "relations")
          .put("isolationReason", "UNKNOWN_TYPED_ENDPOINT").putObject("record").put("key", "selected-link");
    }
  }

  private static final class Fixture implements AutoCloseable {
    final Path directory; final RunStoreHandle handle; final CanonicalModuleArtifactStore guard; final ModulePublicationReference reference; final Data data;
    int wholeReopens;
    Fixture(Path directory, RunStoreHandle handle, CanonicalModuleArtifactStore delegate, ModulePublicationReference reference, Data data) {
      this.directory=directory; this.handle=handle; this.reference=reference; this.data=data;
      guard = new CanonicalModuleArtifactStore() {
        @Override public InstalledModulePublication install(ModuleInstallRequest request) { throw new AssertionError("reader wrote a publication"); }
        @Override public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) { return delegate.resolveArtifactPolicy(key); }
        @Override public ReopenedModulePublication reopen(ModulePublicationReference ref) { wholeReopens++; throw new AssertionError("whole reopen is forbidden"); }
        @Override public <T> VerifiedPayloadVisits<T> visitVerifiedPayloads(ModulePublicationReference ref, Set<String> names, PayloadStreamVisitor<T> visitor) { return delegate.visitVerifiedPayloads(ref, names, visitor); }
      };
    }
    @Override public void close() { handle.close(); }
  }
}
