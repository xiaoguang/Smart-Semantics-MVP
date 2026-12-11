package org.sourceanalysis.app.artifact;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.lang.management.ManagementFactory;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Same JSONL contract without whole-payload framing or write buffers. No Provider. */
class CanonicalJsonlPublicationStreamingTest {
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String TYPE = "STREAMING_JSONL_TEST";
  private static final String SCHEMA = "streaming-jsonl-test";
  private static final String PREFIX = "streaming-jsonl-test";
  private final AtomicCanonicalPublicationEngine engine =
      new AtomicCanonicalPublicationEngine(null, CODEC, null, null);
  @TempDir Path temporary;

  @Test
  void validationDoesNotCopyAndFrameTheCompletePayload() throws Exception {
    var counter = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    assertTrue(counter.isThreadAllocatedMemorySupported());
    counter.setThreadAllocatedMemoryEnabled(true);
    byte[] line = CODEC.encodeCanonical(JsonNodeFactory.instance.objectNode()
        .put("text", "x".repeat(512 * 1024))).copyToByteArray();
    var bytes = new ByteArrayOutputStream();
    for (int i = 0; i < 16; i++) { bytes.writeBytes(line); bytes.write('\n'); }
    byte[] raw = bytes.toByteArray();
    var payload = payload(raw, false);
    for (int i = 0; i < 3; i++) { legacyRows(raw); validate(payload, false); }
    long baseline = minimumAllocated(counter, () -> legacyRows(raw));
    long actual = minimumAllocated(counter, () -> validate(payload, false));
    long budget = baseline + raw.length * 3L / 2 + 1024 * 1024;
    System.out.println("CORE_JSONL_ALLOCATION bytes=" + raw.length + " rowBaseline="
        + baseline + " actual=" + actual + " budget=" + budget);
    assertTrue(actual < budget,
        "whole-payload copies remain: actual=" + actual + ", baseline=" + baseline
            + ", payload=" + raw.length + ", budget=" + budget);
  }

  @Test
  void identityUsesTheExactLegacyLengthFramesForUnicodeAndOrderedDuplicateRows() throws Exception {
    String longValue = "雪🙂".repeat(6000);
    for (byte[] raw : List.of("{\"value\":null}\n".getBytes(StandardCharsets.UTF_8),
        ("{\"a\":\"" + longValue + "\"}\n{\"a\":1}\n{\"a\":1}\n")
            .getBytes(StandardCharsets.UTF_8))) {
      var payload = payload(raw, false);
      var before = payload.canonicalUtf8();
      validate(payload, false);
      assertEquals(before, payload.canonicalUtf8());
      var bad = new CanonicalModulePayload(payload.fileName(), TYPE, SCHEMA,
          ArtifactId.parse(PREFIX + ":" + "0".repeat(64)), payload.mediaType(), before);
      assertEquals("MODULE_INSTALL_REQUEST_INVALID", assertThrows(ArtifactStoreException.class,
          () -> validate(bad, false)).code());
    }
  }

  @Test
  void canonicalRowsKeepLegacyRejectionsAndCanonicalErrorBeforeWrongIdentity() throws Exception {
    var cases = List.of("\n", "{\"a\":1}", "{\"a\":1}\r\n", "[]\n",
        "{\"a\": 1}\n", "{\"a\":1,\"a\":2}\n", "{\"a\":1}\n\n",
        "{\"a\":1}\n{\"b\": 2}\n", "{\"a\":\"bad\nstring\"}\n");
    for (String text : cases) {
      var raw = text.getBytes(StandardCharsets.UTF_8);
      var validId = payload(raw, false);
      var invalidId = new CanonicalModulePayload(validId.fileName(), TYPE, SCHEMA,
          ArtifactId.parse(PREFIX + ":" + "0".repeat(64)), validId.mediaType(), validId.canonicalUtf8());
      for (var candidate : List.of(validId, invalidId)) {
        assertEquals("MODULE_PAYLOAD_NOT_CANONICAL", assertThrows(ArtifactStoreException.class,
            () -> validate(candidate, false), text).code());
      }
    }
    byte[] invalidUtf8 = {'{', '"', 'a', '"', ':', '"', (byte) 0xc3, 0x28, '"', '}', '\n'};
    assertEquals("MODULE_PAYLOAD_NOT_CANONICAL", assertThrows(ArtifactStoreException.class,
        () -> validate(payload(invalidUtf8, false), false)).code());
  }

  @Test
  void emptyPayloadStillUsesTheExactPolicyAndLegacyIdentity() throws Exception {
    var empty = payload(new byte[0], true);
    validate(empty, true);
    assertEquals("MODULE_INSTALL_REQUEST_INVALID", assertThrows(ArtifactStoreException.class,
        () -> validate(empty, false)).code());
  }

  @Test
  void immutableWriteForcesIdenticalBytesWithoutMutatingOrReplacingExistingFile() throws Exception {
    var data = ImmutableBytes.copyOf(("雪🙂\n" + "x".repeat(32768)).getBytes(StandardCharsets.UTF_8));
    byte[] expected = data.copyToByteArray();
    Path file = temporary.resolve("payload.jsonl");
    Method write;
    try {
      write = AtomicCanonicalPublicationEngine.class.getDeclaredMethod(
          "writeAndForce", Path.class, ImmutableBytes.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("RED: immutable payload must be written without a complete copy", missing);
    }
    write.setAccessible(true);
    invoke(write, engine, file, data);
    assertArrayEquals(expected, Files.readAllBytes(file));
    Arrays.fill(data.copyToByteArray(), (byte) 0);
    assertArrayEquals(expected, data.copyToByteArray());
    assertThrows(java.nio.file.FileAlreadyExistsException.class, () -> invoke(write, engine, file, data));
    assertArrayEquals(expected, Files.readAllBytes(file));
  }

  @Test
  void stagedVerificationAuthenticatesAllBytesWithoutRestoringAnotherPublication() throws Exception {
    try (var fixture = stagedFixture("bounded", "x".repeat(8 * 1024 * 1024))) {
      var counter = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
      assertTrue(counter.isThreadAllocatedMemorySupported());
      counter.setThreadAllocatedMemoryEnabled(true);
      verifyStaged(fixture, fixture.validated());
      long allocated = minimumAllocated(counter, () -> verifyStaged(fixture, fixture.validated()));
      System.out.println("CORE_STAGING_ALLOCATION payload=8388608 allocated=" + allocated);
      assertTrue(allocated < 2 * 1024 * 1024,
          "staging only authenticates an already-validated immutable publication; allocated=" + allocated);
    }
  }

  @Test
  void stagedVerificationRejectsPayloadReceiptAndFileSetDriftAndWrongValidatedInput() throws Exception {
    try (var fixture = stagedFixture("drift", "kept"); var other = stagedFixture("other", "other")) {
      verifyStaged(fixture, fixture.validated());
      Path file = fixture.directory().resolve("source-inventory.jsonl");
      byte[] original = Files.readAllBytes(file);
      byte[] changed = original.clone();
      changed[changed.length - 5] ^= 1;
      Files.write(file, changed);
      assertPublicationInvalid(() -> verifyStaged(fixture, fixture.validated()));
      Files.write(file, original);
      assertPublicationInvalid(() -> verifyStaged(fixture, other.validated()));

      Path receipt = fixture.directory().resolve("module-receipt.json");
      byte[] receiptBytes = Files.readAllBytes(receipt);
      Files.writeString(receipt, "{}");
      assertPublicationInvalid(() -> verifyStaged(fixture, fixture.validated()));
      Files.write(receipt, receiptBytes);

      Path missing = fixture.directory().resolve("moved.jsonl");
      Files.move(file, missing);
      assertPublicationInvalid(() -> verifyStaged(fixture, fixture.validated()));
      Files.move(missing, file);
      Path extra = fixture.directory().resolve("unadvertised.json");
      Files.writeString(extra, "{}");
      assertPublicationInvalid(() -> verifyStaged(fixture, fixture.validated()));
      Files.delete(extra);
      verifyStaged(fixture, fixture.validated());
    }
  }

  @Test
  void idempotentInstallationDoesNotRestoreAnUnusedSecondPublication() throws Exception {
    try (var fixture = stagedFixture("idempotent", "x".repeat(8 * 1024 * 1024))) {
      Method requestField = fixture.validated().getClass().getDeclaredMethod("request");
      requestField.setAccessible(true);
      var request = (ModuleInstallRequest) invoke(requestField, fixture.validated());
      var installed = fixture.engine().installModule(request);
      Method validate = AtomicCanonicalPublicationEngine.class.getDeclaredMethod("validateInstallRequest", ModuleInstallRequest.class);
      validate.setAccessible(true);
      var counter = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
      assertTrue(counter.isThreadAllocatedMemorySupported()); counter.setThreadAllocatedMemoryEnabled(true);
      long baseline = minimumAllocated(counter, () -> invoke(validate, fixture.engine(), request));
      long actual = minimumAllocated(counter, () -> {
        var again = fixture.engine().installModule(request);
        assertEquals(ModuleInstallDisposition.ALREADY_INSTALLED, again.disposition());
        assertEquals(installed.reference(), again.reference());
      });
      System.out.println("CORE_IDEMPOTENT_ALLOCATION validation=" + baseline + " actual=" + actual);
      assertTrue(actual < baseline + 2 * 1024 * 1024,
          "idempotent install restored a second payload collection: validation=" + baseline + ", actual=" + actual);
    }
  }

  private StagedFixture stagedFixture(String name, String value) throws Exception {
    Path root = temporary.resolve(name); Files.createDirectory(root);
    RunStoreHandle handle = RunStoreBootstrap.openForTest(root);
    try {
      Method policy = CanonicalModuleArtifactStoreTest.class.getDeclaredMethod(
          "publisherModulePolicyRegistry", CanonicalJsonCodec.class);
      policy.setAccessible(true);
      var policies = (CanonicalArtifactPolicyRegistry) invoke(policy, null, CODEC);
      Method requestBuilder = CanonicalModuleArtifactStoreTest.class.getDeclaredMethod(
          "sourcePublicationInstallRequest", CanonicalJsonCodec.class, CanonicalArtifactPolicyRegistry.class);
      requestBuilder.setAccessible(true);
      var source = (ModuleInstallRequest) invoke(requestBuilder, null, CODEC, policies);
      Method jsonl = CanonicalModuleArtifactStoreTest.class.getDeclaredMethod("jsonlPayload",
          CanonicalJsonCodec.class, String.class, String.class, String.class, String.class, ObjectNode.class);
      jsonl.setAccessible(true);
      var original = source.payloads().get(1);
      var row = JsonNodeFactory.instance.objectNode().put("path", "src/example/Sample.java").put("value", value);
      var large = (CanonicalModulePayload) invoke(jsonl, null, CODEC, original.fileName(), original.artifactType(),
          original.schemaVersion(), policies.resolve(new ArtifactPolicyKey(original.artifactType(),
              original.schemaVersion())).artifactIdPrefix(), row);
      var request = new ModuleInstallRequest(source.address(), source.moduleVersion(), source.upstreamArtifacts(),
          source.controls(), source.status(), source.gapRefs(), List.of(source.payloads().get(0), large, source.payloads().get(2)));
      var actual = new AtomicCanonicalPublicationEngine((FileSystemRunStoreHandle) handle, CODEC,
          policies, new ArtifactStoreLimits(3, 32 * 1024 * 1024, 64 * 1024 * 1024, 4));
      Method validate = AtomicCanonicalPublicationEngine.class.getDeclaredMethod("validateInstallRequest", ModuleInstallRequest.class);
      validate.setAccessible(true); Object validated = invoke(validate, actual, request);
      Path staging = root.resolve("staged"); Files.createDirectory(staging);
      Method write = AtomicCanonicalPublicationEngine.class.getDeclaredMethod("writePublication", Path.class, validated.getClass());
      write.setAccessible(true); invoke(write, actual, staging, validated);
      return new StagedFixture(handle, actual, validated, staging);
    } catch (Exception | Error failure) { handle.close(); throw failure; }
  }

  private static void verifyStaged(StagedFixture fixture, Object validated) throws Exception {
    Method method;
    Object argument = validated;
    try {
      method = AtomicCanonicalPublicationEngine.class.getDeclaredMethod(
          "verifyPublicationAgainstValidatedInput", Path.class, validated.getClass());
    } catch (NoSuchMethodException legacy) {
      method = AtomicCanonicalPublicationEngine.class.getDeclaredMethod(
          "verifyStagedPublication", Path.class, ModulePublicationReference.class);
      Method reference = validated.getClass().getDeclaredMethod("reference"); reference.setAccessible(true);
      argument = invoke(reference, validated);
    }
    method.setAccessible(true); invoke(method, fixture.engine(), fixture.directory(), argument);
  }

  private static void assertPublicationInvalid(Checked action) {
    assertEquals("MODULE_PUBLICATION_INVALID", assertThrows(ArtifactStoreException.class, action::run).code());
  }

  private record StagedFixture(RunStoreHandle handle, AtomicCanonicalPublicationEngine engine,
      Object validated, Path directory) implements AutoCloseable {
    @Override public void close() throws Exception { handle.close(); }
  }

  private static void legacyRows(byte[] bytes) {
    int start = 0;
    for (int i = 0; i < bytes.length; i++) if (bytes[i] == '\n') {
      CODEC.parseCanonical(ImmutableBytes.copyOf(Arrays.copyOfRange(bytes, start, i)));
      start = i + 1;
    }
  }

  private void validate(CanonicalModulePayload payload, boolean emptyAllowed) throws Exception {
    var method = AtomicCanonicalPublicationEngine.class.getDeclaredMethod(
        "validateCanonicalJsonlArtifact", CanonicalModulePayload.class, CanonicalArtifactPolicy.class);
    method.setAccessible(true);
    invoke(method, engine, payload, new CanonicalArtifactPolicy(new ArtifactPolicyKey(TYPE, SCHEMA),
        PREFIX, CanonicalMediaType.APPLICATION_X_NDJSON, CanonicalEnvelopeKind.CANONICAL_JSONL,
        emptyAllowed, PublicContentExposure.METADATA_ONLY));
  }

  private static CanonicalModulePayload payload(byte[] raw, boolean emptyAllowed) throws Exception {
    var framed = new ByteArrayOutputStream();
    for (byte[] field : List.of("canonical-jsonl-artifact-id-v1".getBytes(StandardCharsets.UTF_8),
        SCHEMA.getBytes(StandardCharsets.UTF_8), TYPE.getBytes(StandardCharsets.UTF_8), raw)) {
      framed.writeBytes(ByteBuffer.allocate(8).putLong(field.length).array()); framed.writeBytes(field);
    }
    String id = PREFIX + ":" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
        .digest(framed.toByteArray()));
    return new CanonicalModulePayload("payload.jsonl", TYPE, SCHEMA, ArtifactId.parse(id),
        CanonicalMediaType.APPLICATION_X_NDJSON, ImmutableBytes.copyOf(raw));
  }

  private static long minimumAllocated(com.sun.management.ThreadMXBean counter, Checked action) throws Exception {
    long result = Long.MAX_VALUE, thread = Thread.currentThread().getId();
    for (int i = 0; i < 3; i++) {
      long before = counter.getThreadAllocatedBytes(thread); action.run();
      result = Math.min(result, counter.getThreadAllocatedBytes(thread) - before);
    }
    return result;
  }
  private static Object invoke(Method method, Object owner, Object... arguments) throws Exception {
    try { return method.invoke(owner, arguments); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception e) throw e;
      if (failure.getCause() instanceof Error e) throw e;
      throw failure;
    }
  }
  @FunctionalInterface private interface Checked { void run() throws Exception; }
}
