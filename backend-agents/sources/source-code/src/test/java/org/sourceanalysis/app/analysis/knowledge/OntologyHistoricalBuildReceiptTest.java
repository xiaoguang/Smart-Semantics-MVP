package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Direct binding checks for saved historical model-call terminal receipts. */
class OntologyHistoricalBuildReceiptTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String TASK = "build-workspace-view";
  private static final String STARTED_AT = "2026-10-28T12:00:00Z";
  private static final String ENDED_AT = "2026-10-28T12:00:01Z";

  @Test
  void verifiesTerminalReceiptKindByteCountsAndTimeBindings() throws Exception {
    Path scratch =
        Path.of(".workspace/business-view-production-migration-20261028")
            .resolve("terminal-receipt-" + UUID.randomUUID());
    try {
      fixture(scratch.resolve("valid")).verify();

      ReceiptFixture wrongStartedKind = fixture(scratch.resolve("wrong-started-kind"));
      wrongStartedKind.started.put("taskKind", "BUSINESS_VIEW_PATCH");
      assertRejected(wrongStartedKind);

      ReceiptFixture wrongTerminalKind = fixture(scratch.resolve("wrong-terminal-kind"));
      wrongTerminalKind.terminal.put("taskKind", "BUSINESS_VIEW_PATCH");
      assertRejected(wrongTerminalKind);

      ReceiptFixture wrongRawByteCount = fixture(scratch.resolve("wrong-raw-byte-count"));
      wrongRawByteCount.terminal.put(
          "rawActualBytes", wrongRawByteCount.canonicalResponse.length + 1);
      assertRejected(wrongRawByteCount);

      ReceiptFixture wrongCanonicalByteCount =
          fixture(scratch.resolve("wrong-canonical-byte-count"));
      wrongCanonicalByteCount.terminal.put(
          "responseCanonicalBytes", wrongCanonicalByteCount.canonicalResponse.length + 1);
      assertRejected(wrongCanonicalByteCount);

      ReceiptFixture wrongStartedAt = fixture(scratch.resolve("wrong-started-at"));
      wrongStartedAt.terminal.put("startedAtUtc", "2026-10-28T11:59:59Z");
      assertRejected(wrongStartedAt);

      ReceiptFixture endedBeforeStart = fixture(scratch.resolve("ended-before-start"));
      endedBeforeStart.terminal.put("endedAtUtc", "2026-10-28T11:59:59Z");
      assertRejected(endedBeforeStart);
    } finally {
      deleteTree(scratch);
    }
  }

  private static void assertRejected(ReceiptFixture fixture) {
    assertThatThrownBy(fixture::verify)
        .as("a terminal receipt with a mismatched task, byte count, or timestamp is rejected")
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ReceiptFixture fixture(Path directory) throws Exception {
    ObjectNode schema = JSON.createObjectNode().put("type", "object");
    ObjectNode request =
        JSON.createObjectNode().put("taskId", TASK).put("taskKind", "BUSINESS_VIEW_BUILD");
    request.set("schema", schema.deepCopy());
    ObjectNode response = JSON.createObjectNode().put("accepted", true);
    byte[] canonicalRequest = canonicalBytes(request);
    byte[] canonicalResponse = canonicalBytes(response);
    ObjectNode raw =
        JSON.createObjectNode()
            .put("status", "COMPLETE")
            .put("capturedUtf8Base64", Base64.getEncoder().encodeToString(canonicalResponse))
            .put("capturedBytes", canonicalResponse.length)
            .put("actualBytes", canonicalResponse.length)
            .put("capturedSha256", sha256(canonicalResponse));
    ObjectNode started =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-thin-model-call-started-v1")
            .put("taskId", TASK)
            .put("taskKind", "BUSINESS_VIEW_BUILD")
            .put("actualRequestSha256", sha256(canonicalRequest))
            .put("schemaSha256", sha256(canonicalBytes(schema)))
            .put("startedAtUtc", STARTED_AT);
    ObjectNode terminal =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-thin-model-call-terminal-v1")
            .put("taskId", TASK)
            .put("taskKind", "BUSINESS_VIEW_BUILD")
            .put("state", "SUCCEEDED")
            .put("requestStarted", true)
            .put("requestEnded", true)
            .put("rawActualBytes", canonicalResponse.length)
            .put("responseCanonicalBytes", canonicalResponse.length)
            .put("startedAtUtc", STARTED_AT)
            .put("endedAtUtc", ENDED_AT);
    return new ReceiptFixture(
        directory, request, response, schema, raw, started, terminal, canonicalResponse);
  }

  private static void invokeVerifier(ReceiptFixture fixture) throws Exception {
    Files.createDirectories(fixture.directory);
    Path requestPath = writeCanonical(fixture.directory.resolve("request.json"), fixture.request);
    Path schemaPath = writeCanonical(fixture.directory.resolve("schema.json"), fixture.schema);
    Path rawPath = writeCanonical(fixture.directory.resolve("raw.json"), fixture.raw);
    Path startedPath = writeCanonical(fixture.directory.resolve("started.json"), fixture.started);
    Path terminalPath =
        writeCanonical(fixture.directory.resolve("terminal.json"), fixture.terminal);

    Map<String, JsonNode> auxiliary = new HashMap<>();
    auxiliary.put("MODEL_SCHEMA\u0000" + TASK, fileRef(schemaPath));
    auxiliary.put("ONTOLOGY_RAW\u0000" + TASK, fileRef(rawPath));
    auxiliary.put("MODEL_STARTED_RECEIPT\u0000" + TASK, fileRef(startedPath));
    auxiliary.put("MODEL_TERMINAL_RECEIPT\u0000" + TASK, fileRef(terminalPath));
    ObjectNode requestRef = fileRef(requestPath);

    Class<?> importer = OntologyBusinessViewImport.class;
    Class<?> readsType = Class.forName(importer.getName() + "$FileReads");
    Constructor<?> readsConstructor = readsType.getDeclaredConstructor();
    readsConstructor.setAccessible(true);
    Object reads = readsConstructor.newInstance();
    Method verifier =
        importer.getDeclaredMethod(
            "verifyHistoricalBuild",
            String.class,
            ObjectNode.class,
            ObjectNode.class,
            JsonNode.class,
            Map.class,
            readsType);
    verifier.setAccessible(true);
    try {
      verifier.invoke(null, TASK, fixture.request, fixture.response, requestRef, auxiliary, reads);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static ObjectNode fileRef(Path path) throws Exception {
    return JSON.createObjectNode()
        .put(
            "path",
            Path.of("")
                .toAbsolutePath()
                .normalize()
                .relativize(path.toAbsolutePath().normalize())
                .toString()
                .replace('\\', '/'))
        .put("sha256", sha256(Files.readAllBytes(path)))
        .put("pointer", "");
  }

  private static Path writeCanonical(Path path, ObjectNode value) throws Exception {
    Files.createDirectories(path.getParent());
    Files.write(path, canonicalBytes(value));
    return path;
  }

  private static byte[] canonicalBytes(JsonNode value) {
    return CANONICAL.encodeCanonical(value).copyToByteArray();
  }

  private static String sha256(byte[] value) throws Exception {
    return java.util.HexFormat.of()
        .formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value));
  }

  private static void deleteTree(Path root) throws Exception {
    if (!Files.exists(root)) return;
    try (var entries = Files.walk(root)) {
      for (Path path : entries.sorted(java.util.Comparator.reverseOrder()).toList())
        Files.deleteIfExists(path);
    }
  }

  private record ReceiptFixture(
      Path directory,
      ObjectNode request,
      ObjectNode response,
      ObjectNode schema,
      ObjectNode raw,
      ObjectNode started,
      ObjectNode terminal,
      byte[] canonicalResponse) {
    private void verify() throws Exception {
      invokeVerifier(this);
    }
  }
}
