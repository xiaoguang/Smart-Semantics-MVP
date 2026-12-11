package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Direct preparation ownership and canonical size contracts; no source or model tools are used. */
class OntologyPreparationCopyBoundaryTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String SOURCE_KEY = "source-basis:preparation-boundary";
  private static final List<String> SORTED_IDS = List.of("entry-a", "entry-b");
  private static final String UNICODE_BODY =
      "String label() {\r\n  return \"仓库 😀 \\\"\";\r\n}\r\n";
  // Captured by root against pre-correction production in preparation-copy-red.log.
  private static final String ORIGINAL_INPUT_SHA256 =
      "07968e7f367b62732051889ed6b9160071abb6fb172f63f579f33d2d142e37d4";
  private static final String ORIGINAL_RECEIPT_SHA256 =
      "099036136e93f938fb14864a68e09f63e2281c1ce45ca03aa7e7988699fe7d6c";
  private static final String ORIGINAL_SOURCE_MAP_SHA256 =
      "899918fe34c4ec8097e1b1bdc74a97b19f37965dad44eb0d2a9b0fd5f980e340";
  private static final String ORIGINAL_MATERIAL_FINGERPRINT =
      "d38cfc82a1f05f9989a221142f29852fdda298fea05d231d2220bba26aaf6c5d";

  @Test
  void actualPreparationReusesCorpusOwnedOriginalsWithoutCopyingWholeEntries() {
    Fixture fixture = fixture(true, false);
    fixture.rootCopies().set(0); // Corpus construction already defensively copied both inputs.

    OntologyUseMaterials materials = prepare(fixture.corpus());

    assertThat(fixture.rootCopies())
        .as("preparation borrows authenticated originals; public getters still detach")
        .hasValue(0);
    for (AtomicInteger copies : fixture.entryCopies().values()) assertThat(copies).hasValue(0);

    ArrayNode originals = (ArrayNode) materials.sourceMap().path("originalEntries");
    assertThat(originals)
        .extracting(row -> row.path("entryId").asText())
        .containsExactlyElementsOf(SORTED_IDS);
    assertThat(originals.get(0).path("originalEvidence").path("value").asText())
        .isEqualTo("value-a");
    assertThat(originals.get(1).path("originalEvidence").path("value").asText())
        .isEqualTo("value-b");
    materials.requireExactOriginalEntries(fixture.corpus());
  }

  @Test
  void transferredPreparationTreesRemainIsolatedFromAllPublicMutableCopies() {
    Fixture fixture = fixture(true, false);
    OntologyUseMaterials materials = prepare(fixture.corpus());
    OutputSnapshot before = snapshot(materials);

    fixture.originalInputs().get("entry-a").put("value", "changed-constructor-input");
    ((ObjectNode) fixture.corpus().entries().get("entry-a")).put("value", "changed-entries");
    ((ObjectNode) fixture.corpus().entry("entry-b")).put("value", "changed-entry");
    fixture.corpus().provenance().put("callerMutation", true);
    materials.input().removeAll();
    materials.organizationReceipt().removeAll();
    ObjectNode returnedMap = materials.sourceMap();
    ((ObjectNode) returnedMap.path("originalEntries").get(0).path("originalEvidence"))
        .put("value", "changed-material-copy");
    ((ArrayNode) returnedMap.path("originalEntries")).removeAll();

    assertThat(snapshot(materials)).isEqualTo(before);
    assertThat(fixture.corpus().entry("entry-a").path("value").asText()).isEqualTo("value-a");
    assertThat(fixture.corpus().entry("entry-b").path("value").asText()).isEqualTo("value-b");
    assertThat(fixture.corpus().provenance().has("callerMutation")).isFalse();
    materials.requireExactOriginalEntries(fixture.corpus());
  }

  @Test
  void arbitraryMaterialsConstructorStillDefendsItsCallerOwnedTrees() {
    Fixture fixture = fixture(true, false);
    OntologyUseMaterials prepared = prepare(fixture.corpus());
    ObjectNode input = prepared.input();
    ObjectNode receipt = prepared.organizationReceipt();
    ObjectNode sourceMap = prepared.sourceMap();
    OntologyUseMaterials copied = new OntologyUseMaterials(SOURCE_KEY, input, receipt, sourceMap);
    OutputSnapshot before = snapshot(copied);

    input.removeAll();
    receipt.removeAll();
    ((ObjectNode) sourceMap.path("originalEntries").get(0).path("originalEvidence"))
        .put("value", "changed-caller-authority");
    sourceMap.removeAll();

    assertThat(snapshot(copied)).isEqualTo(before);
    copied.requireExactOriginalEntries(fixture.corpus());
  }

  @Test
  void repeatedPreparationAndEntryInsertionOrderPreserveAllCanonicalOutputs() {
    Fixture reverse = fixture(true, true);
    Fixture forward = fixture(false, true);
    OutputSnapshot first = snapshot(prepare(reverse.corpus()));

    assertThat(snapshot(prepare(reverse.corpus()))).isEqualTo(first);
    assertThat(snapshot(prepare(forward.corpus()))).isEqualTo(first);
    assertThat(sha256(first.input().copyToByteArray())).isEqualTo(ORIGINAL_INPUT_SHA256);
    assertThat(sha256(first.receipt().copyToByteArray())).isEqualTo(ORIGINAL_RECEIPT_SHA256);
    assertThat(sha256(first.sourceMap().copyToByteArray())).isEqualTo(ORIGINAL_SOURCE_MAP_SHA256);
    assertThat(first.sourceMapSha256()).isEqualTo(ORIGINAL_SOURCE_MAP_SHA256);
    assertThat(first.receiptSha256()).isEqualTo(ORIGINAL_RECEIPT_SHA256);
    assertThat(first.materialFingerprint()).isEqualTo(ORIGINAL_MATERIAL_FINGERPRINT);
  }

  @Test
  void actualPreparationByteCountsEqualCanonicalBytesWithUnicodeAndEscapedSource() {
    OntologyUseMaterials materials = prepare(fixture(true, true).corpus());
    ObjectNode input = materials.input();
    ObjectNode measurements = (ObjectNode) materials.organizationReceipt().path("actualMeasurements");
    ObjectNode metadata = input.deepCopy();
    metadata.remove("bodyStore");

    assertThat(input.path("bodyStore").get(0).path("text").asText()).isEqualTo(UNICODE_BODY);
    assertThat(measurements.path("modelInputBytes").asLong())
        .isEqualTo(CANONICAL.encodeCanonical(input).size());
    assertThat(measurements.path("metadataBytes").asLong())
        .isEqualTo(CANONICAL.encodeCanonical(metadata).size());
  }

  @Test
  void canonicalCounterPreservesUnicodeEscapingAndScalarByteLengths() throws Exception {
    ObjectNode input = JSON.objectNode();
    input.putArray("z").add(0).add(-1).add(true).addNull();
    input.put("a", "仓库😀\n\"\\");
    byte[] expected =
        "{\"a\":\"仓库😀\\n\\\"\\\\\",\"z\":[0,-1,true,null]}".getBytes(StandardCharsets.UTF_8);

    assertThat(canonicalByteCount(input)).isEqualTo(expected.length);
  }

  @Test
  void canonicalCounterDoesNotAllocateTheComplete128MiBEncoding(@TempDir Path directory)
      throws Exception {
    String classpath =
        System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
    Path log = directory.resolve("bounded-preparation-counter.log");
    Process child =
        new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Xmx48m",
                "-cp",
                classpath,
                BoundedCounterProbe.class.getName())
            .redirectErrorStream(true)
            .redirectOutput(log.toFile())
            .start();
    try {
      assertThat(child.waitFor(45, TimeUnit.SECONDS)).as("bounded counter terminated").isTrue();
      String output = Files.readString(log);
      assertThat(child.exitValue()).withFailMessage(output).isZero();
      assertThat(output).contains("BOUNDED_PREPARATION_COUNTER_OK 134218113");
    } finally {
      if (child.isAlive()) child.destroyForcibly();
    }
  }

  private static OntologyUseMaterials prepare(OntologyEvidenceCorpus corpus) {
    return new OntologyUseMaterialPreparer(null).prepare(corpus);
  }

  private static Fixture fixture(boolean reverse, boolean withUnicodeSource) {
    AtomicInteger rootCopies = new AtomicInteger();
    Map<String, AtomicInteger> entryCopies = new LinkedHashMap<>();
    Map<String, ObjectNode> originals = new LinkedHashMap<>();
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    for (String id : reverse ? List.of("entry-b", "entry-a") : SORTED_IDS) {
      AtomicInteger copies = new AtomicInteger();
      entryCopies.put(id, copies);
      ObjectNode entry = new CopyObservedObjectNode(rootCopies, copies);
      entry.put("entryId", id).put("sourceKey", SOURCE_KEY);
      entry.put("value", id.equals("entry-a") ? "value-a" : "value-b");
      ArrayNode methods = entry.putObject("java").putArray("methods");
      if (withUnicodeSource && id.equals("entry-a")) {
        ObjectNode method = methods.addObject().put("methodKey", "neutral.Label#label()");
        method.putObject("source")
            .put("path", "src/main/java/neutral/Label.java")
            .put("sha256", sha256(UNICODE_BODY.getBytes(StandardCharsets.UTF_8)))
            .put("startLine", 1)
            .put("endLine", 4)
            .put("startOffsetUtf16", 0)
            .put("lengthUtf16", UNICODE_BODY.length())
            .put("text", UNICODE_BODY);
      }
      originals.put(id, entry);
      entries.put(id, entry);
    }
    OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus(SOURCE_KEY, entries);
    rootCopies.set(0);
    entryCopies.values().forEach(copies -> copies.set(0));
    return new Fixture(corpus, originals, rootCopies, entryCopies);
  }

  private static OutputSnapshot snapshot(OntologyUseMaterials materials) {
    return new OutputSnapshot(
        CANONICAL.encodeCanonical(materials.input()),
        CANONICAL.encodeCanonical(materials.organizationReceipt()),
        CANONICAL.encodeCanonical(materials.sourceMap()),
        materials.sourceMapSha256(),
        materials.organizationReceiptSha256(),
        materials.materialFingerprint());
  }

  private static void printHashes(OutputSnapshot snapshot) {
    System.out.println("PREPARATION_INPUT_SHA256=" + sha256(snapshot.input().copyToByteArray()));
    System.out.println("PREPARATION_RECEIPT_SHA256=" + sha256(snapshot.receipt().copyToByteArray()));
    System.out.println("PREPARATION_SOURCE_MAP_SHA256=" + sha256(snapshot.sourceMap().copyToByteArray()));
    System.out.println("PREPARATION_MATERIAL_FINGERPRINT=" + snapshot.materialFingerprint());
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private static long canonicalByteCount(JsonNode value) throws Exception {
    Method counter = OntologyUseMaterialPreparer.class.getDeclaredMethod("canonicalByteCount", JsonNode.class);
    counter.setAccessible(true);
    return ((Number) counter.invoke(null, value)).longValue();
  }

  private record Fixture(
      OntologyEvidenceCorpus corpus,
      Map<String, ObjectNode> originalInputs,
      AtomicInteger rootCopies,
      Map<String, AtomicInteger> entryCopies) {}

  private record OutputSnapshot(
      ImmutableBytes input,
      ImmutableBytes receipt,
      ImmutableBytes sourceMap,
      String sourceMapSha256,
      String receiptSha256,
      String materialFingerprint) {}

  /** Preserves the observation across all root snapshots without instrumenting production. */
  private static final class CopyObservedObjectNode extends ObjectNode {
    private final AtomicInteger rootCopies;
    private final AtomicInteger entryCopies;

    private CopyObservedObjectNode(AtomicInteger rootCopies, AtomicInteger entryCopies) {
      super(JSON);
      this.rootCopies = rootCopies;
      this.entryCopies = entryCopies;
    }

    @Override
    public CopyObservedObjectNode deepCopy() {
      rootCopies.incrementAndGet();
      entryCopies.incrementAndGet();
      CopyObservedObjectNode copy = new CopyObservedObjectNode(rootCopies, entryCopies);
      fields().forEachRemaining(field -> copy.set(field.getKey(), field.getValue().deepCopy()));
      return copy;
    }
  }

  /** Root runs this against pre-correction production to capture the independent output baseline. */
  public static final class CanonicalHashesProbe {
    public static void main(String[] arguments) {
      printHashes(snapshot(prepare(fixture(true, true).corpus())));
    }
  }

  public static final class BoundedCounterProbe {
    public static void main(String[] arguments) throws Exception {
      String text = "x".repeat(1_048_576);
      ArrayNode rows = JSON.arrayNode();
      for (int index = 0; index < 128; index++) rows.add(text);
      long bytes = canonicalByteCount(rows);
      // 128 strings, each with two quotes, plus 127 commas and two brackets.
      if (bytes != 134_218_113L) throw new AssertionError("canonical bytes: " + bytes);
      System.out.println("BOUNDED_PREPARATION_COUNTER_OK " + bytes);
    }
  }
}
