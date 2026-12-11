package org.sourceanalysis.app.analysis.knowledge;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.*;

/** Direct regression for aggregate publication copies; no Provider or customer source. */
class OntologyJsonlPublicationMemoryTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  @TempDir Path temporary;

  @Test
  void completeJsonlEncodingHasBoundedTemporaryAllocation() {
    var allocations = allocationCounter();
    var small = List.of(row("warmup"));
    for (int i = 0; i < 30; i++) OntologyPublicationSupport.canonicalJsonl(small);
    var rows = Collections.nCopies(16, row("x".repeat(512 * 1024)));
    long expected = 16L * (JSON.encodeCanonical(rows.get(0)).size() + 1);
    long thread = Thread.currentThread().getId();
    long before = allocations.getThreadAllocatedBytes(thread);
    var encoded = OntologyPublicationSupport.canonicalJsonl(rows);
    long allocated = allocations.getThreadAllocatedBytes(thread) - before;
    System.out.println("JSONL_ENCODING_ALLOCATION output=" + expected + " allocated=" + allocated);
    assertEquals(expected, encoded.size());
    assertTrue(allocated < 4 * expected + 2 * 1024 * 1024,
        "JSONL encoding allocated " + allocated + " bytes for " + expected + " output bytes");
  }

  @Test
  void payloadIdentityDoesNotMaterializeAnotherFramedPayload() throws Exception {
    var allocations = allocationCounter();
    try (var handle = RunStoreBootstrap.openForTest(temporary)) {
      var policies = policies();
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      for (int i = 0; i < 20; i++) payload(modules, List.of(row("warmup")));
      var rows = Collections.nCopies(16, row("x".repeat(512 * 1024)));
      long expected = 16L * (JSON.encodeCanonical(rows.get(0)).size() + 1);
      long thread = Thread.currentThread().getId();
      long before = allocations.getThreadAllocatedBytes(thread);
      var payload = payload(modules, rows);
      long allocated = allocations.getThreadAllocatedBytes(thread) - before;
      System.out.println("JSONL_PAYLOAD_ALLOCATION output=" + expected + " allocated=" + allocated);
      assertEquals(expected, payload.canonicalUtf8().size());
      assertTrue(allocated < 4 * expected + 2 * 1024 * 1024,
          "JSONL payload and framed identity allocated " + allocated + " bytes for " + expected);
    }
  }

  @Test
  void canonicalBytesAndArtifactIdentityMatchTheIndependentLegacyAlgorithm() throws Exception {
    try (var handle = RunStoreBootstrap.openForTest(temporary)) {
      var policies = policies();
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      for (List<ObjectNode> rows : List.of(List.<ObjectNode>of(),
          List.of(row("雪🙂\n\r\t\\\""), row("second"), row("second")))) {
        byte[] expected = legacyBytes(rows);
        var actual = payload(modules, rows);
        assertArrayEquals(expected, actual.canonicalUtf8().copyToByteArray());
        var key = new ArtifactPolicyKey(OntologyPublicationSupport.RESULTS_TYPE,
            OntologyPublicationSupport.RESULTS_SCHEMA);
        var frames = new ByteArrayOutputStream();
        for (byte[] field : List.of("canonical-jsonl-artifact-id-v1".getBytes(StandardCharsets.UTF_8),
            key.schemaVersion().getBytes(StandardCharsets.UTF_8), key.artifactType().getBytes(StandardCharsets.UTF_8), expected)) {
          frames.writeBytes(ByteBuffer.allocate(8).putLong(field.length).array());
          frames.writeBytes(field);
        }
        String expectedId = policies.resolve(key).artifactIdPrefix() + ":" + HexFormat.of().formatHex(
            MessageDigest.getInstance("SHA-256").digest(frames.toByteArray()));
        assertEquals(expectedId, actual.artifactId().value());
        if (rows.isEmpty()) {
          assertThrows(IllegalArgumentException.class,
              () -> OntologyPublicationSupport.parseCanonicalJsonl(actual.canonicalUtf8()));
        } else {
          assertEquals(rows, OntologyPublicationSupport.parseCanonicalJsonl(actual.canonicalUtf8()));
        }
      }
    }
  }

  @Test
  void orderedDuplicateRowsAndFinalLineFeedArePreserved() {
    var rows = List.of(row("b"), row("a"), row("b"));
    var encoded = OntologyPublicationSupport.canonicalJsonl(rows);
    assertArrayEquals(legacyBytes(rows), encoded.copyToByteArray());
    assertEquals('\n', encoded.copyToByteArray()[encoded.size() - 1]);
    assertEquals(rows, OntologyPublicationSupport.parseCanonicalJsonl(encoded));
  }

  @Test
  void nullRowsAndInvalidUnicodeAreRejectedWithoutChangingValidSiblings() {
    var valid = row("kept");
    var before = JSON.encodeCanonical(valid);
    assertThrows(IllegalArgumentException.class,
        () -> OntologyPublicationSupport.canonicalJsonl(Arrays.asList(valid, null)));
    assertThrows(IllegalArgumentException.class,
        () -> OntologyPublicationSupport.canonicalJsonl(List.of(valid, row("\ud800"))));
    assertEquals(before, JSON.encodeCanonical(valid));
  }

  @Test
  void publicByteCopiesCannotMutateThePublishedValue() {
    var expected = legacyBytes(List.of(row("kept")));
    var encoded = OntologyPublicationSupport.canonicalJsonl(List.of(row("kept")));
    Arrays.fill(encoded.copyToByteArray(), (byte) 0);
    assertArrayEquals(expected, encoded.copyToByteArray());
  }

  private static ObjectNode row(String text) {
    return JsonNodeFactory.instance.objectNode().put("value", text).put("count", 2);
  }

  private static byte[] legacyBytes(List<ObjectNode> rows) {
    var output = new ByteArrayOutputStream();
    for (var row : rows) {
      output.writeBytes(JSON.encodeCanonical(row).copyToByteArray());
      output.write('\n');
    }
    return output.toByteArray();
  }

  private static CanonicalArtifactPolicyRegistry policies() {
    return CanonicalArtifactPolicyRegistry.load(
        ImmutableBytes.copyOf(OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4Bytes()), JSON);
  }

  private static CanonicalModulePayload payload(CanonicalModuleArtifactStore store, List<ObjectNode> rows) {
    return OntologyPublicationSupport.jsonlPayload(store, OntologyPublicationSupport.RESULTS_FILE,
        OntologyPublicationSupport.RESULTS_TYPE, OntologyPublicationSupport.RESULTS_SCHEMA, rows);
  }

  private static com.sun.management.ThreadMXBean allocationCounter() {
    var platform = ManagementFactory.getThreadMXBean();
    org.junit.jupiter.api.Assumptions.assumeTrue(platform instanceof com.sun.management.ThreadMXBean);
    var counter = (com.sun.management.ThreadMXBean) platform;
    org.junit.jupiter.api.Assumptions.assumeTrue(counter.isThreadAllocatedMemorySupported());
    if (!counter.isThreadAllocatedMemoryEnabled()) counter.setThreadAllocatedMemoryEnabled(true);
    return counter;
  }
}
