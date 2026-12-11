package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

class OntologyCorpusOwnershipTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  @Test
  void addingMatchingSupportDoesNotCopyEntriesAndKeepsPublicSnapshotsIsolated() {
    OntologySourceSupport support =
        OntologyUseMaterialPreparationTest.sourceSupport(
            Map.of("src/neutral/Marker.java", "class Marker {}\n"), List.of());
    String key = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    Counter counter = new Counter();
    CountingObject entry = new CountingObject(counter);
    entry.put("entryId", "entry:one").put("sourceKey", key);
    entry.putObject("nested").put("value", "original");
    ObjectNode provenance = N.objectNode();
    provenance.putObject("nested").put("value", "original");
    OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus(key, Map.of("entry:one", entry), provenance);
    entry.withObject("/nested").put("value", "caller mutation");
    provenance.withObject("/nested").put("value", "caller mutation");
    counter.copies = 0;

    OntologyEvidenceCorpus enriched = corpus.withSourceSupport(support);
    assertThat(counter.copies).isZero();
    ((ObjectNode) enriched.entry("entry:one")).withObject("/nested").put("value", "getter mutation");
    ((ObjectNode) enriched.entries().get("entry:one")).withObject("/nested").put("value", "map mutation");
    enriched.provenance().withObject("/nested").put("value", "getter mutation");
    assertThat(corpus.entry("entry:one").at("/nested/value").asText()).isEqualTo("original");
    assertThat(enriched.entry("entry:one").at("/nested/value").asText()).isEqualTo("original");
    assertThat(enriched.provenance().at("/nested/value").asText()).isEqualTo("original");
    assertThatThrownBy(() -> new OntologyEvidenceCorpus("different", Map.of()).withSourceSupport(support))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void projectionCopiesEachEntryOnceAndPreservesOldReceiptsReferencesAndUnknownFields() {
    Counter counter = new Counter();
    CountingObject entry = new CountingObject(counter);
    entry.put("entryId", "entry:one").put("artifactId", "artifact:one");
    entry.putObject("frontend").putArray("requestUses");
    entry.putObject("java").put("code", "java body");
    entry.putObject("persistence").put("sql", "sql body");
    entry.putObject("unknown").put("nested", "preserved");
    entry.putObject("coverage").put("unknown", "retained");
    entry.putArray("sourceRefs").addObject().put("kind", "JAVA_METHOD").put("reference", "java:one");
    entry.withArray("sourceRefs").addObject().put("kind", "FRONTEND_UNIT").put("reference", "old");
    entry.putArray("limitations").addObject().put("code", "OTHER").put("detail", "retain");
    entry.withArray("limitations").addObject().put("code", "FRONTEND_OLD").put("detail", "retire");
    ObjectNode provenance = N.objectNode();
    provenance.putObject("entryDirectory").put("artifactId", "directory:one").putObject("header").put("unknown", "preserved");
    OntologyEvidenceCorpus base = new OntologyEvidenceCorpus("source:one", Map.of("entry:one", entry), provenance);
    ArrayNode rows = N.arrayNode();
    rows.addObject().put("recordType", "HEADER").putObject("header").put("frontendStatus", "ENABLED");
    ObjectNode payload = rows.addObject().put("recordType", "REQUEST_COVERAGE").putObject("payload");
    payload.put("requestId", "request:one").put("resolution", "UNRESOLVED").put("reason", "unknown");
    payload.putObject("request").put("requestId", "request:one");
    payload.putArray("entryIds").add("entry:one"); payload.putArray("includedEntryIds"); payload.putArray("pageContexts");
    ObjectNode unit = payload.putArray("units").addObject().put("sourceUnitId", "unit:one")
        .put("path", "src/Page.vue").put("sourceSha256", "a".repeat(64)).put("text", "original");
    unit.putObject("sourceUnitRange").put("startLine", 1);
    ObjectNode binding = N.objectNode().put("rowsSha256", hash(rows));
    String oldFrontend = hash(entry.path("frontend"));
    String oldJava = hash(entry.path("java"));
    String oldPersistence = hash(entry.path("persistence"));
    String oldRefs = hash(entry.path("sourceRefs"));
    counter.copies = 0;

    OntologyEvidenceCorpus result = OntologyMaterialAdapter.projectSavedFrontend(base, rows, binding);
    assertThat(counter.copies).isEqualTo(1);
    JsonNode projected = result.entry("entry:one");
    JsonNode receipt = result.provenance().at("/savedFrontendProjection/entryReceipts/0");
    assertThat(receipt.path("baseFrontendSha256").asText()).isEqualTo(oldFrontend);
    assertThat(receipt.path("javaSha256").asText()).isEqualTo(oldJava);
    assertThat(receipt.path("persistenceSha256").asText()).isEqualTo(oldPersistence);
    assertThat(receipt.path("baseSourceRefsSha256").asText()).isEqualTo(oldRefs);
    assertThat(receipt.at("/retiredFrontendDiagnostics/0/detail").asText()).isEqualTo("retire");
    assertThat(projected.at("/sourceRefs/0/reference").asText()).isEqualTo("java:one");
    assertThat(projected.at("/sourceRefs/1/reference").asText()).isEqualTo("frontend-unit:unit:one");
    assertThat(projected.at("/limitations/0/detail").asText()).isEqualTo("retain");
    assertThat(projected.at("/unknown/nested").asText()).isEqualTo("preserved");
    assertThat(base.entry("entry:one")).isEqualTo(entry);
    OntologyEvidenceCorpus legacy = new OntologyEvidenceCorpus(result.sourceKey(), result.entries(), result.provenance());
    assertThat(JSON.encodeCanonical(legacy.entry("entry:one")))
        .isEqualTo(JSON.encodeCanonical(projected));
    assertThat(JSON.encodeCanonical(legacy.provenance()))
        .isEqualTo(JSON.encodeCanonical(result.provenance()));
    unit.put("text", "caller mutation"); binding.put("rowsSha256", "caller mutation");
    assertThat(result.entry("entry:one").at("/frontend/units/0/text").asText()).isEqualTo("original");
    assertThat(result.provenance().at("/savedFrontendProjection/rowsSha256").asText()).isNotEqualTo("caller mutation");
    assertThat(result.provenance().at("/frontendCoverage/1/payload/units/0/text").asText()).isEqualTo("original");
  }

  @Test
  void constructorRejectsMismatchedIdentityAndHostPathProvenance() {
    assertThatThrownBy(() -> new OntologyEvidenceCorpus("source:one", Map.of("entry:one", N.objectNode().put("entryId", "entry:other"))))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new OntologyEvidenceCorpus("source:one", Map.of("entry:one", N.objectNode().put("sourceKey", "source:other"))))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new OntologyEvidenceCorpus("source:one", Map.of(), N.objectNode().putObject("nested").put("hostPath", "/local")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyEvidenceCorpus.takeOwnership("source:one", Map.of("entry:one", N.objectNode().put("entryId", "entry:other")), N.objectNode()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyEvidenceCorpus.takeOwnership("source:one", Map.of("entry:one", N.objectNode().put("sourceKey", "source:other")), N.objectNode()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyEvidenceCorpus.takeOwnership("source:one", Map.of(), N.objectNode().putObject("nested").put("hostPath", "/local")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void canonicalOwnerEagerlyRejectsInvalidEntriesAndKeepsJsonNodeEquality() {
    ObjectNode original = N.objectNode().put("entryId", "entry:one").put("sourceKey", "source:one").put("number", 1);
    byte[] source = JSON.encodeCanonical(original).copyToByteArray();
    Map<String, ImmutableBytes> input = new java.util.LinkedHashMap<>();
    input.put("entry:one", ImmutableBytes.copyOf(source));
    OntologyEvidenceCorpus corpus = OntologyEvidenceCorpus.takeCanonicalOwnership(
        "source:one", input, N.objectNode());
    java.util.Arrays.fill(source, (byte) 'x');
    input.clear();
    assertThat(corpus.entry("entry:one")).isEqualTo(original);
    for (JsonNode otherNumber : List.of(N.numberNode(1L), N.numberNode(java.math.BigInteger.ONE))) {
      ObjectNode changed = original.deepCopy();
      changed.set("number", otherNumber);
      assertThat(JSON.encodeCanonical(changed)).isEqualTo(JSON.encodeCanonical(original));
      assertThat(corpus.hasExactEntry("entry:one", changed)).isFalse();
    }
    assertThat(corpus.hasExactEntry("entry:one", original)).isTrue();
    assertThatThrownBy(() -> OntologyEvidenceCorpus.takeCanonicalOwnership(
        "source:one", Map.of("entry:one", JSON.encodeCanonical(N.arrayNode())), N.objectNode()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyEvidenceCorpus.takeCanonicalOwnership(
        "source:one", Map.of("entry:other", JSON.encodeCanonical(original)), N.objectNode()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyEvidenceCorpus.takeCanonicalOwnership(
        "source:other", Map.of("entry:one", JSON.encodeCanonical(original)), N.objectNode()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyEvidenceCorpus.takeCanonicalOwnership(
        "source:one", Map.of("entry:one", ImmutableBytes.copyOf("{ }".getBytes(java.nio.charset.StandardCharsets.UTF_8))), N.objectNode()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyEvidenceCorpus.takeCanonicalOwnership(
        "source:one", Map.of("entry:one", ImmutableBytes.copyOf(new byte[] {(byte) 0xff})), N.objectNode()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyEvidenceCorpus.takeCanonicalOwnership(
        "source:one", Map.of("entry:one", JSON.encodeCanonical(original)),
        N.objectNode().putObject("nested").put("hostPath", "/local")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static String hash(JsonNode node) {
    return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(node).copyToByteArray());
  }

  private static final class Counter { int copies; }

  private static final class CountingObject extends ObjectNode {
    private final Counter counter;
    CountingObject(Counter counter) { super(N); this.counter = counter; }
    @Override public ObjectNode deepCopy() {
      counter.copies++;
      CountingObject copy = new CountingObject(counter);
      fields().forEachRemaining(field -> copy.set(field.getKey(), field.getValue().deepCopy()));
      return copy;
    }
  }
}
