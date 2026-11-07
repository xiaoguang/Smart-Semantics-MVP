package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Guards the compact summary path for historical discovery source maps. */
class OntologyHistoricalSourceMapTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String LEGACY_SCHEMA = "business-view-person-discovery-v1";
  private static final String IMPORTER = OntologyBusinessViewImport.class.getName();

  @Test
  void summarizesOnlyKnownDiscoveryArraysAndNeverTreatsThemAsFullSourceProof() throws Exception {
    Path scratch =
        Path.of(".workspace/business-view-production-migration-20261028")
            .resolve("historical-source-map-" + UUID.randomUUID());
    try {
      ObjectNode legacy = legacyDiscoveryArray();
      Path legacyPath = writeJson(scratch.resolve("legacy-array.json"), legacy);
      Object reader = newFileReads();
      ObjectNode summary = readHistoricalSourceMap(reader, fileRef(legacyPath));

      assertThat(summary.path("schemaVersion").asText()).isEqualTo(LEGACY_SCHEMA);
      assertThat(summary.path("taskKey").asText()).isEqualTo("discover-workspace-people");
      JsonNode sourceSummaries = summary.path("sources");
      assertThat(sourceSummaries.isArray()).isTrue();
      assertThat(sourceSummaries).hasSize(2);
      assertThat(sourceSummaries.get(0))
          .isEqualTo(
              JSON.createObjectNode().put("sourceKey", "body-a").put("textSha256", "a".repeat(64)));
      assertThat(sourceSummaries.get(1))
          .isEqualTo(
              JSON.createObjectNode().put("sourceKey", "body-b").put("textSha256", "b".repeat(64)));

      ObjectNode request = JSON.createObjectNode();
      request.putObject("input").putArray("sources").addObject().put("sourceKey", "body-a");
      assertThatThrownBy(() -> verifyAsFullSourceProof(request, summary, reader))
          .as("a discovery summary is not a verified experiment source map")
          .isInstanceOf(IllegalArgumentException.class);

      ObjectNode unknown = legacyDiscoveryArray();
      unknown.put("schemaVersion", "business-view-person-discovery-v2");
      Path unknownPath = writeJson(scratch.resolve("unknown-array.json"), unknown);
      assertThatThrownBy(() -> readHistoricalSourceMap(newFileReads(), fileRef(unknownPath)))
          .as("an unregistered array profile fails closed")
          .isInstanceOf(IllegalArgumentException.class);

      ObjectNode wrongDigest = fileRef(legacyPath);
      wrongDigest.put("sha256", "f".repeat(64));
      assertThatThrownBy(() -> readHistoricalSourceMap(newFileReads(), wrongDigest))
          .as("compact summaries still require the declared full-file digest")
          .isInstanceOf(IllegalArgumentException.class);
    } finally {
      deleteTree(scratch);
    }
  }

  private static ObjectNode legacyDiscoveryArray() {
    ObjectNode map = JSON.createObjectNode();
    ArrayNode sources = map.putArray("sources");
    sources
        .addObject()
        .put("sourceKey", "body-a")
        .put("textSha256", "a".repeat(64))
        .put("utf8Bytes", 101)
        .put("privatePath", "/Users/fixture/private-a")
        .put("raw", "private raw details");
    sources
        .addObject()
        .put("sourceKey", "body-b")
        .put("textSha256", "b".repeat(64))
        .put("utf8Bytes", 202)
        .put("privatePath", "/Users/fixture/private-b")
        .put("raw", "more private raw details");
    map.put("schemaVersion", LEGACY_SCHEMA);
    map.put("taskKey", "discover-workspace-people");
    map.putArray("originReceipts");
    map.put("privateIndex", "not part of the compact source summary");
    return map;
  }

  private static ObjectNode readHistoricalSourceMap(Object reader, ObjectNode ref)
      throws Exception {
    Method method = reader.getClass().getDeclaredMethod("historicalSourceMap", JsonNode.class);
    method.setAccessible(true);
    try {
      return (ObjectNode) method.invoke(reader, ref);
    } catch (InvocationTargetException failure) {
      throwCause(failure);
      throw new AssertionError("unreachable");
    }
  }

  private static void verifyAsFullSourceProof(ObjectNode request, ObjectNode summary, Object reader)
      throws Exception {
    Class<?> readerType = reader.getClass();
    Method method =
        OntologyBusinessViewImport.class.getDeclaredMethod(
            "verifyHistoricalSourceMap",
            ObjectNode.class,
            ObjectNode.class,
            JsonNode.class,
            readerType);
    method.setAccessible(true);
    try {
      method.invoke(null, request, summary, JSON.createArrayNode(), reader);
    } catch (InvocationTargetException failure) {
      throwCause(failure);
      throw new AssertionError("unreachable");
    }
  }

  private static void throwCause(InvocationTargetException failure) throws Exception {
    Throwable cause = failure.getCause();
    if (cause instanceof Exception exception) throw exception;
    if (cause instanceof Error error) throw error;
    throw new AssertionError(cause);
  }

  private static Object newFileReads() throws Exception {
    Class<?> type = Class.forName(IMPORTER + "$FileReads");
    Constructor<?> constructor = type.getDeclaredConstructor();
    constructor.setAccessible(true);
    return constructor.newInstance();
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

  private static Path writeJson(Path path, ObjectNode value) throws Exception {
    Files.createDirectories(path.getParent());
    Files.write(path, JSON.writeValueAsBytes(value));
    return path;
  }

  private static String sha256(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  private static void deleteTree(Path root) throws Exception {
    if (!Files.exists(root)) return;
    try (var entries = Files.walk(root)) {
      for (Path path : entries.sorted(java.util.Comparator.reverseOrder()).toList()) {
        Files.deleteIfExists(path);
      }
    }
  }
}
