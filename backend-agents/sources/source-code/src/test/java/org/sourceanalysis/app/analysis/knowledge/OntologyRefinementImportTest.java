package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * T01 tests for the physical-file owner of the private ImportReceiptV2 boundary.
 *
 * <p>The receipt projection is clipped at runtime from the immutable actual verification receipt.
 * Its ordinary item, metadata hashes, normalized payload, and physical paths are not synthetic.
 * Reflection keeps the missing owner API as a useful, compile-safe RED.
 */
class OntologyRefinementImportTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String IMPORT_OWNER =
      "org.sourceanalysis.app.analysis.knowledge.OntologyRefinementImport";
  private static final String ACTUAL_RECEIPT =
      ".workspace/ontology-two-layer-implementation-20261023/verification/"
          + "actual-private-import-receipt-v2.json";
  private static final String ORDINARY_TASK =
      "ontology-use-local-00225406e979f5fa51f916256f108ce3baac34d1b9efe449f1f265829db9c197";
  private static final String MISSING_COMPOSITE =
      "ontology-use-reference-ffe633453360d9a06ae277093f88efaa535935111115ef78ffbb9e9333848011";
  private static final String FAILED_COMPOSITE =
      "ontology-use-reference-ef2c0a2ca0677a06902ce9dba905d57f45397bdb4eeb8b1b100e1be969621690";
  private static final String CANONICAL_TASK = "ontology-use-local-canonical-l";
  private static final String JOINT_TASK = "ontology-use-reference-joint-multi-subject";
  private static final String RESOURCE_ROOT = "/refinement-v1/";

  @TempDir Path temporaryDirectory;

  @Test
  void clippedActualOrdinaryReceiptVerifiesFilesAndPreservesRawResponseBytes() throws Exception {
    ReceiptProjection projection = actualProjection(Set.of(ORDINARY_TASK));
    Path receipt = writeReceipt(temporaryDirectory.resolve("ordinary"), projection.receipt());
    OntologyRefinementInput base = canonicalBaseFor(projection);

    ObjectNode value = loaded(base, receipt).toJson();
    ObjectNode imported = record(value, ORDINARY_TASK, "PRIVATE_EXPERIMENT_V2");
    ObjectNode candidate = (ObjectNode) imported.at("/privateMetadata/candidate");
    JsonNode sourceItem = projection.receipt().path("items").get(0);

    assertThat(value.path("sourceBasis")).isEqualTo(projection.sourceBasis());
    assertThat(value.at("/importReceipt/schemaVersion").asText())
        .isEqualTo("ontology-refinement-import-receipt-v2");
    assertThat(candidate.at("/raw/path").asText())
        .isEqualTo(sourceItem.at("/raw/path").asText());
    assertThat(candidate.at("/actualRequest/sha256").asText())
        .isEqualTo(sourceItem.at("/actualRequest/sha256").asText());
    assertThat(candidate.at("/schema/sha256").asText())
        .isEqualTo(sourceItem.at("/schema/sha256").asText());
    assertThat(candidate.at("/sourceMap/sha256").asText())
        .isEqualTo(sourceItem.at("/sourceMap/sha256").asText());
    assertThat(candidate.at("/normalizedResponse/sha256").asText())
        .isEqualTo(sourceItem.at("/normalizedResponse/sha256").asText());
    assertThat(candidate.at("/sourceIdentity/descriptor/sha256").asText())
        .isEqualTo(sourceItem.at("/sourceIdentity/descriptor/sha256").asText());

    String rawPath = sourceItem.at("/raw/path").asText();
    String expectedRaw = Files.readString(Path.of(rawPath), StandardCharsets.UTF_8);
    List<JsonNode> matchingRaw = new java.util.ArrayList<>();
    value.path("rawArtifacts").forEach(matchingRaw::add);
    assertThat(matchingRaw)
        .anySatisfy(
            artifact -> {
              assertThat(artifact.path("taskRef").asText()).isEqualTo(ORDINARY_TASK);
              assertThat(artifact.path("rawBytes").asText()).isEqualTo(expectedRaw);
              assertThat(artifact.path("diagnostic").asText())
                  .isEqualTo("PRIVATE_RAW_ARTIFACT:" + sourceItem.at("/raw/sha256").asText());
            });
  }

  @Test
  void finalPrivateSourceMapRed_singleAndSelectedCompositeMapsSurviveReopen() throws Exception {
    ReceiptProjection projection = actualProjection(Set.of(ORDINARY_TASK, MISSING_COMPOSITE));
    Path receipt =
        writeReceipt(temporaryDirectory.resolve("source-map-retention"), projection.receipt());

    ObjectNode imported = loaded(canonicalBaseFor(projection), receipt).toJson();
    assertRetainedPrivateSourceMap(imported, projection.receipt(), ORDINARY_TASK);
    assertRetainedPrivateSourceMap(imported, projection.receipt(), MISSING_COMPOSITE);
    assertThat(imported.path("sourceMaps")).hasSize(3);

    ObjectNode reopened = OntologyRefinementInput.reopen(imported).toJson();
    assertThat(reopened.path("sourceMaps")).isEqualTo(imported.path("sourceMaps"));
    assertThat(record(reopened, ORDINARY_TASK, "PRIVATE_EXPERIMENT_V2").path("sourceMapRefs"))
        .isEqualTo(record(imported, ORDINARY_TASK, "PRIVATE_EXPERIMENT_V2").path("sourceMapRefs"));
    assertThat(
            record(reopened, MISSING_COMPOSITE, "PRIVATE_EXPERIMENT_V2").path("sourceMapRefs"))
        .isEqualTo(
            record(imported, MISSING_COMPOSITE, "PRIVATE_EXPERIMENT_V2").path("sourceMapRefs"));
    assertRetainedPrivateSourceMap(reopened, projection.receipt(), ORDINARY_TASK);
    assertRetainedPrivateSourceMap(reopened, projection.receipt(), MISSING_COMPOSITE);
  }

  @Test
  void changedNormalizedOrRawArtifactIsRejectedBeforeTypedImport() throws Exception {
    for (String artifactField : List.of("raw", "normalizedResponse")) {
      ReceiptProjection projection = actualProjection(Set.of(ORDINARY_TASK));
      Path receiptDirectory = temporaryDirectory.resolve("changed-" + artifactField);
      ObjectNode item = (ObjectNode) projection.receipt().path("items").get(0);
      ObjectNode artifact = (ObjectNode) item.path(artifactField);
      Path original = Path.of(artifact.path("path").asText());
      Path changed = receiptDirectory.resolve(artifactField + ".json");
      Files.createDirectories(receiptDirectory);
      byte[] originalBytes = Files.readAllBytes(original);
      byte[] changedBytes = Arrays.copyOf(originalBytes, originalBytes.length + 1);
      changedBytes[changedBytes.length - 1] = (byte) 'x';
      Files.write(changed, changedBytes);
      artifact.put("path", changed.toAbsolutePath().toString());
      Path receipt = writeReceipt(receiptDirectory, projection.receipt());

      assertThatThrownBy(() -> loaded(canonicalBaseFor(projection), receipt))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void unavailablePhysicalPartsRetainStatusWithoutInventingRawArtifacts() throws Exception {
    ReceiptProjection missing = actualProjection(Set.of(MISSING_COMPOSITE));
    ObjectNode missingValue =
        loaded(
                canonicalBaseFor(missing),
                writeReceipt(temporaryDirectory.resolve("missing"), missing.receipt()))
            .toJson();
    ObjectNode missingRecord = record(missingValue, MISSING_COMPOSITE, "PRIVATE_EXPERIMENT_V2");
    assertThat(missingRecord.path("rawParts")).hasSize(2);
    assertRetainedPhysicalArtifact(
        missingRecord, missing.receipt(), MISSING_COMPOSITE, "part-01");
    assertThat(part(missingRecord, "part-02").path("state").asText()).isEqualTo("MISSING_SOURCE");
    assertThat(part(missingRecord, "part-02").path("rawResponseArtifact").isNull()).isTrue();

    ReceiptProjection failed = actualProjection(Set.of(FAILED_COMPOSITE));
    ObjectNode failedValue =
        loaded(
                canonicalBaseFor(failed),
                writeReceipt(temporaryDirectory.resolve("failed"), failed.receipt()))
            .toJson();
    ObjectNode failedRecord = record(failedValue, FAILED_COMPOSITE, "PRIVATE_EXPERIMENT_V2");
    assertThat(failedRecord.path("rawParts")).hasSize(20);
    for (int partNumber = 1; partNumber <= 20; partNumber++) {
      String partId = String.format("part-%02d", partNumber);
      if (partNumber == 6) {
        assertThat(part(failedRecord, partId).path("state").asText()).isEqualTo("FAILED");
        assertThat(part(failedRecord, partId).path("rawResponseArtifact").isNull()).isTrue();
      } else {
        assertRetainedPhysicalArtifact(
            failedRecord, failed.receipt(), FAILED_COMPOSITE, partId);
      }
    }
    // A failed physical part does not authorize erasing the other 19 physical raw artifacts.
    for (JsonNode actualArtifact : failedValue.path("rawArtifacts")) {
      assertThat(actualArtifact.path("taskRef").asText()).isEqualTo(FAILED_COMPOSITE);
      String diagnostic = actualArtifact.path("diagnostic").asText();
      boolean matchedExpectedPart = false;
      for (int partNumber = 1; partNumber <= 20; partNumber++) {
        if (partNumber == 6) {
          continue;
        }
        String partId = String.format("part-%02d", partNumber);
        ObjectNode expectedPart = receiptPart(failed.receipt(), FAILED_COMPOSITE, partId);
        JsonNode expectedArtifact = expectedPart.path("rawResponseArtifact");
        String expectedDiagnostic =
            "PRIVATE_RAW_ARTIFACT:" + expectedArtifact.path("sha256").asText();
        if (expectedDiagnostic.equals(diagnostic)) {
          assertThat(actualArtifact.path("rawBytes").asText())
              .isEqualTo(
                  Files.readString(
                      Path.of(expectedArtifact.path("path").asText()), StandardCharsets.UTF_8));
          matchedExpectedPart = true;
          break;
        }
      }
      assertThat(matchedExpectedPart)
          .as("raw artifact diagnostic must identify one retained physical part")
          .isTrue();
    }
    assertThat(failedValue.path("rawArtifacts").findValuesAsText("taskRef"))
        .containsExactlyElementsOf(java.util.Collections.nCopies(19, FAILED_COMPOSITE));
  }

  private static void assertRetainedPhysicalArtifact(
      ObjectNode importedRecord, ObjectNode sourceReceipt, String taskRef, String partId)
      throws Exception {
    ObjectNode sourcePart = receiptPart(sourceReceipt, taskRef, partId);
    ObjectNode importedPart = part(importedRecord, partId);
    assertThat(importedPart.path("state").asText()).isEqualTo("SUCCEEDED");

    JsonNode expectedArtifact = sourcePart.path("rawResponseArtifact");
    assertThat(expectedArtifact.isObject()).isTrue();
    JsonNode actualArtifact = importedPart.path("rawResponseArtifact");
    assertThat(actualArtifact).isEqualTo(expectedArtifact);

    Path rawPath = Path.of(actualArtifact.path("path").asText());
    byte[] rawBytes = Files.readAllBytes(rawPath);
    assertThat(rawBytes.length).isEqualTo(actualArtifact.path("bytes").asInt());
    assertThat(sha256(rawBytes)).isEqualTo(actualArtifact.path("sha256").asText());
  }

  private static OntologyRefinementInput loaded(OntologyRefinementInput base, Path receipt)
      throws Exception {
    Class<?> owner;
    try {
      owner = Class.forName(IMPORT_OWNER);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError(
          "missing physical private-import owner: " + IMPORT_OWNER + ".load", missing);
    }
    Method load;
    try {
      load = owner.getMethod("load", OntologyRefinementInput.class, Path.class, String.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("missing physical private-import owner API: " + owner.getName(), missing);
    }
    try {
      Object value =
          load.invoke(null, base, receipt, sha256(Files.readAllBytes(receipt)));
      if (!(value instanceof OntologyRefinementInput input)) {
        throw new AssertionError("OntologyRefinementImport.load must return OntologyRefinementInput");
      }
      return input;
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) {
        throw exception;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw failure;
    }
  }

  private static ReceiptProjection actualProjection(Set<String> selectedTasks) throws IOException {
    Path actualReceipt = Path.of(ACTUAL_RECEIPT);
    assertThat(Files.isRegularFile(actualReceipt))
        .as("actual private ImportReceiptV2")
        .isTrue();
    ObjectNode receipt = JSON.createObjectNode();
    ArrayNode items = receipt.putArray("items");
    ArrayNode parts = receipt.putArray("parts");
    ArrayNode composites = receipt.putArray("composites");
    Set<String> scopeTasks = new LinkedHashSet<>();

    try (JsonParser parser = JSON.getFactory().createParser(actualReceipt.toFile())) {
      if (parser.nextToken() != JsonToken.START_OBJECT) {
        throw new IOException("actual receipt is not an object");
      }
      while (parser.nextToken() != JsonToken.END_OBJECT) {
        String field = parser.currentName();
        parser.nextToken();
        switch (field) {
          case "schemaVersion", "inputOrigin", "experimentVersion", "scopeFingerprint", "sourceBasis", "sourceScope" ->
              receipt.set(field, parser.readValueAsTree());
          case "items" -> readSelectedItems(parser, items, selectedTasks, scopeTasks);
          case "composites" -> readSelectedComposites(parser, composites, selectedTasks, scopeTasks);
          case "parts" -> readSelectedParts(parser, parts, selectedTasks);
          default -> parser.skipChildren();
        }
      }
    }
    if (items.isEmpty()) {
      throw new IOException("actual receipt has no selected item: " + selectedTasks);
    }
    return new ReceiptProjection(
        receipt, receipt.path("sourceBasis").deepCopy(), receipt.path("scopeFingerprint").asText(), scopeTasks);
  }

  private static void readSelectedItems(
      JsonParser parser, ArrayNode selected, Set<String> wanted, Set<String> scopeTasks)
      throws IOException {
    requireToken(parser, JsonToken.START_ARRAY, "items");
    while (parser.nextToken() != JsonToken.END_ARRAY) {
      JsonNode item = parser.readValueAsTree();
      String taskRef = item.path("taskRef").asText();
      if (wanted.contains(taskRef)) {
        selected.add(item);
        scopeTasks.add(taskRef);
      }
    }
  }

  private static void readSelectedComposites(
      JsonParser parser, ArrayNode selected, Set<String> wanted, Set<String> scopeTasks)
      throws IOException {
    requireToken(parser, JsonToken.START_ARRAY, "composites");
    while (parser.nextToken() != JsonToken.END_ARRAY) {
      JsonNode composite = parser.readValueAsTree();
      String taskRef = composite.path("taskRef").asText();
      if (wanted.contains(taskRef)) {
        selected.add(composite);
        scopeTasks.add(taskRef);
        composite.path("dependencyTaskRefs").forEach(node -> scopeTasks.add(node.asText()));
      }
    }
  }

  private static void readSelectedParts(JsonParser parser, ArrayNode selected, Set<String> wanted)
      throws IOException {
    requireToken(parser, JsonToken.START_ARRAY, "parts");
    while (parser.nextToken() != JsonToken.END_ARRAY) {
      JsonNode part = parser.readValueAsTree();
      if (wanted.contains(part.path("logicalTaskRef").asText())) {
        selected.add(part);
      }
    }
  }

  private static void requireToken(JsonParser parser, JsonToken expected, String field)
      throws IOException {
    if (parser.currentToken() != expected) {
      throw new IOException(field + " is not " + expected);
    }
  }

  private static Path writeReceipt(Path directory, ObjectNode receipt) throws IOException {
    Files.createDirectories(directory);
    Path path = directory.resolve("receipt.json");
    Files.write(path, JSON.writeValueAsBytes(receipt));
    return path;
  }

  private static OntologyRefinementInput canonicalBaseFor(ReceiptProjection projection)
      throws IOException {
    LinkedHashSet<String> scopeTasks = new LinkedHashSet<>(projection.scopeTasks());
    scopeTasks.add(CANONICAL_TASK);
    scopeTasks.add(JOINT_TASK);
    OntologyRefinementInput input =
        OntologyRefinementInput.readCanonicalWire(
            readJson("canonical-base.json"),
            List.of(readJson("joint-multi-subject.json")),
            sourceMap(),
            new OntologyRefinementInput.Scope(projection.scopeFingerprint(), List.copyOf(scopeTasks)),
            new OntologyRefinementInput.Budget("ontology-import-boundary-test", 10, 1, 0));
    ObjectNode root = input.toJson();
    root.set("sourceBasis", projection.sourceBasis().deepCopy());
    return OntologyRefinementInput.reopen(root);
  }

  private static ObjectNode sourceMap() {
    ObjectNode value = JSON.createObjectNode();
    value.set("sourceBasis", readJsonUnchecked("canonical-base.json").path("sourceBasis").deepCopy());
    value.put("inputOrigin", "CANONICAL_PUBLICATION");
    value.put("checkpointRef", "ontology-checkpoint/formal-20261020");
    value.putArray("recordKeys").add(CANONICAL_TASK).add(JOINT_TASK);
    return value;
  }

  private static ObjectNode record(ObjectNode input, String taskRef, String sourceKind) {
    for (JsonNode value : input.path("records")) {
      if (taskRef.equals(value.path("taskRef").asText())
          && sourceKind.equals(value.path("sourceKind").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing imported record: " + sourceKind + ":" + taskRef);
  }

  private static void assertRetainedPrivateSourceMap(
      ObjectNode imported, ObjectNode receipt, String taskRef) throws IOException {
    ObjectNode importedRecord = record(imported, taskRef, "PRIVATE_EXPERIMENT_V2");
    JsonNode refs = importedRecord.path("sourceMapRefs");
    assertThat(refs.isArray()).isTrue();
    assertThat(refs).hasSize(1);
    String ref = refs.get(0).asText();
    ObjectNode declaredArtifact = declaredSourceMapArtifact(receipt, taskRef);
    ObjectNode expectedValue =
        (ObjectNode) JSON.readTree(Files.readAllBytes(Path.of(declaredArtifact.path("path").asText())));

    List<JsonNode> matchingMaps = new java.util.ArrayList<>();
    for (JsonNode sourceMap : imported.path("sourceMaps")) {
      if (ref.equals(sourceMap.path("ref").asText())) {
        matchingMaps.add(sourceMap);
      }
    }
    assertThat(matchingMaps).hasSize(1);
    assertThat(matchingMaps.get(0).path("value")).isEqualTo(expectedValue);
    assertThat(matchingMaps.get(0).path("value")).isNotEqualTo(declaredArtifact.path("path"));
  }

  private static ObjectNode declaredSourceMapArtifact(ObjectNode receipt, String taskRef) {
    for (JsonNode itemNode : receipt.path("items")) {
      ObjectNode item = (ObjectNode) itemNode;
      if (!taskRef.equals(item.path("taskRef").asText())) {
        continue;
      }
      if ("SINGLE_RESPONSE".equals(item.path("itemKind").asText())) {
        return (ObjectNode) item.path("sourceMap");
      }
      if ("COMPOSITE_REFERENCE".equals(item.path("itemKind").asText())) {
        for (JsonNode compositeNode : receipt.path("composites")) {
          ObjectNode composite = (ObjectNode) compositeNode;
          if (taskRef.equals(composite.path("taskRef").asText())) {
            return (ObjectNode) composite.path("selectedArtifacts").path("sourceMap");
          }
        }
      }
    }
    throw new AssertionError("missing receipt-declared source map: " + taskRef);
  }

  private static ObjectNode part(ObjectNode record, String partId) {
    for (JsonNode value : record.path("rawParts")) {
      if (partId.equals(value.path("partId").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing physical part: " + partId);
  }

  private static ObjectNode receiptPart(ObjectNode receipt, String taskRef, String partId) {
    for (JsonNode value : receipt.path("parts")) {
      if (taskRef.equals(value.path("logicalTaskRef").asText())
          && partId.equals(value.path("partId").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing receipt physical part: " + taskRef + ":" + partId);
  }

  private static ObjectNode readJson(String name) throws IOException {
    try (InputStream stream = OntologyRefinementImportTest.class.getResourceAsStream(RESOURCE_ROOT + name)) {
      if (stream == null) {
        throw new IOException("missing fixture: " + name);
      }
      return (ObjectNode) JSON.readTree(stream);
    }
  }

  private static ObjectNode readJsonUnchecked(String name) {
    try {
      return readJson(name);
    } catch (IOException failure) {
      throw new AssertionError("cannot read fixture: " + name, failure);
    }
  }

  private static String sha256(byte[] bytes) throws Exception {
    byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
    StringBuilder result = new StringBuilder(digest.length * 2);
    for (byte value : digest) {
      result.append(String.format("%02x", value));
    }
    return result.toString();
  }

  private record ReceiptProjection(
      ObjectNode receipt, ObjectNode sourceBasis, String scopeFingerprint, Set<String> scopeTasks) {}
}
