package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** T04 finite history replay contracts. The production loader is intentionally discovered reflectively. */
class OntologyRefinementHistoryTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String HISTORY =
      "org.sourceanalysis.app.analysis.knowledge.OntologyRefinementHistory";
  private static final String RESOURCE_ROOT = "/refinement-v1/";
  private static final String SOURCE_PATH = "src/history/SourceWitnessFixture.java";
  private static final List<String> TASK_REFS =
      List.of(
          "ontology-use-local-history-order",
          "ontology-use-local-history-receipt",
          "ontology-use-local-history-line");
  private static final List<String> FIXTURE_FILES =
      List.of(
          "history-manifest.json",
          "history-input-index.json",
          "history-definition-catalog.json",
          "history-relation-baseline.json",
          "history-relation-audit.json",
          "history-relation-result.json",
          "history-facet-baseline.json",
          "history-facet-audit.json",
          "history-facet-result.json",
          "history-final-catalog.json",
          "history-local-entity.json",
          "history-source.java");

  @TempDir Path temporaryDirectory;

  @Test
  void replaysBoundedRelationThenFacetAndPreservesDistinctFacetsAndTypedRelation()
      throws Exception {
    Fixture fixture = stageFixture(temporaryDirectory.resolve("valid"), Mutation.NONE);

    ObjectNode catalog = load(fixture);

    assertThat(catalog.path("objects")).hasSize(3);
    assertThat(catalog.path("objects")).extracting(value -> value.path("name").asText())
        .containsExactly("共享库存单据", "共享库存单据", "库存明细");
    assertThat(record(catalog, "objects", "object-order").path("identity").asText())
        .isEqualTo("number + type + subType");
    assertThat(textValues(record(catalog, "objects", "object-order").path("conditions")))
        .contains("仅在单据类型和子类型明确时解释");
    assertThat(record(catalog, "objects", "object-receipt").path("identity").asText())
        .isEqualTo("number + type + subType + status");

    ObjectNode orderFacet = record(catalog, "objects", "object-order").path("sourceFacets").get(0).deepCopy();
    ObjectNode receiptFacet = record(catalog, "objects", "object-receipt").path("sourceFacets").get(0).deepCopy();
    assertThat(orderFacet.path("sourceRecordRef").asText())
        .isEqualTo(recordId(TASK_REFS.get(0)));
    assertThat(orderFacet.path("definition").path("businessName").asText())
        .isEqualTo("合成采购订单实体");
    assertThat(orderFacet.path("definition").path("instanceLocator").path("kind").asText())
        .isEqualTo("BUSINESS_NUMBER");
    assertThat(orderFacet.path("facts").get(0).path("statement").asText())
        .isEqualTo("页面将type设置为“其它”、subType设置为“采购订单”。");
    assertThat(orderFacet.path("definition").path("conditions")).isEmpty();
    assertThat(receiptFacet.path("sourceRecordRef").asText())
        .isEqualTo(recordId(TASK_REFS.get(1)));
    assertThat(receiptFacet.path("definition").path("businessName").asText())
        .isEqualTo("合成采购入库实体");
    assertThat(receiptFacet.path("facts").get(0).path("statement").asText())
        .isEqualTo("采购入库页面固定设置type为“入库”、subType为“采购”。");
    assertThat(receiptFacet.path("definition").path("conditions")).isEmpty();
    assertThat(record(catalog, "objects", "object-receipt").path("properties").findValuesAsText("key"))
        .containsExactly("property-receipt-total");

    assertThat(catalog.path("relations").findValuesAsText("key"))
        .containsExactly("relation-inherited-136", "relation-stock-line");
    ObjectNode typedRelation = record(catalog, "relations", "relation-stock-line");
    assertThat(typedRelation.path("kind").asText()).isEqualTo("RELATION");
    assertThat(typedRelation.path("relationType").asText())
        .isEqualTo("EXPLICIT_TYPED_RELATION");
    assertThat(typedRelation.path("from").asText()).isEqualTo("object-order");
    assertThat(typedRelation.path("to").asText()).isEqualTo("object-line");
    assertThat(typedRelation.path("relationshipSourceReviewed").asBoolean()).isTrue();
    assertThat(typedRelation.path("connections").get(0).path("source").asText())
        .isEqualTo("DepotItem.headerId");
    assertThat(typedRelation.path("constraints").get(0).path("kind").asText())
        .isEqualTo("BUSINESS_SCOPE");
    assertThat(typedRelation.path("actions").get(0).path("title").asText())
        .isEqualTo("保存单据明细");
    assertThat(typedRelation.path("outcomes").get(0).path("text").asText())
        .isEqualTo("明细归属于对应主单");
    assertThat(catalog.path("relations").findValuesAsText("key"))
        .filteredOn(key -> key.equals("relation-inherited-136"))
        .hasSize(1);
    assertThat(catalog.path("metadata").path("businessProviderCalls").asInt())
        .isZero();
  }

  @Test
  void stalePartialBeforeIsolatesOnlyAffectedRelationAndKeepsIndependentSibling()
      throws Exception {
    Fixture fixture = stageFixture(temporaryDirectory.resolve("stale-before"), Mutation.STALE_PARTIAL_BEFORE);

    ObjectNode catalog = load(fixture);

    assertThat(catalog.path("issues").findValuesAsText("code"))
        .contains("HISTORY_STALE_PARTIAL_BEFORE");
    assertThat(catalog.path("isolated").findValuesAsText("key"))
        .contains("relation-stock-line");
    assertThat(catalog.path("relations").findValuesAsText("key"))
        .containsExactly("relation-inherited-136");
    assertThat(record(catalog, "objects", "object-receipt").path("identity").asText())
        .isEqualTo("number + type + subType + status");
    assertThat(record(catalog, "objects", "object-receipt").path("sourceFacets").get(0)
            .path("sourceRecordRef").asText())
        .isEqualTo(recordId(TASK_REFS.get(1)));
  }

  @Test
  void missingWitnessCannotMarkAffectedRelationReviewedAndDoesNotFabricateSibling()
      throws Exception {
    Fixture fixture =
        stageFixture(temporaryDirectory.resolve("missing-witness"), Mutation.MISSING_RELATION_WITNESS);

    ObjectNode catalog = load(fixture);

    ObjectNode affected = record(catalog, "relations", "relation-stock-line");
    assertThat(affected.path("relationshipSourceReviewed").asBoolean()).isFalse();
    assertThat(affected.path("review").path("status").asText())
        .isNotEqualTo("SOURCE_REVIEWED");
    assertThat(record(catalog, "objects", "object-receipt").path("properties").get(0)
            .path("evidenceStatus").asText())
        .isNotEqualTo("AUDITED_BOUNDED_CLAIM");
    assertThat(catalog.path("issues").findValuesAsText("code"))
        .contains("SOURCE_WITNESS_UNVERIFIED");
    assertThat(catalog.path("relations").findValuesAsText("key"))
        .doesNotContain("fabricated-relation");
    assertThat(record(catalog, "objects", "object-order").path("sourceFacets").get(0)
            .path("sourceRecordRef").asText())
        .isEqualTo(recordId(TASK_REFS.get(0)));
    assertThat(record(catalog, "objects", "object-receipt").path("sourceFacets").get(0)
            .path("sourceRecordRef").asText())
        .isEqualTo(recordId(TASK_REFS.get(1)));
  }

  @Test
  void reopensHistoryRawResponseWithExactUtf8BytesAndRecordsAncestryIdentity() throws Exception {
    Fixture staged = stageFixture(temporaryDirectory.resolve("raw-response"), Mutation.NONE);
    String rawString =
        "{\r\n"
            + "  \"schemaVersion\": \"ontology-refinement-response-v1\",\r\n"
            + "  \"summary\": \"仓储✓\"\r\n"
            + "}\r\n";
    byte[] rawBytes = rawString.getBytes(StandardCharsets.UTF_8);
    Path rawPath = staged.root().resolve("history-build-raw-response.json").toAbsolutePath();
    Files.write(rawPath, rawBytes);
    assertThat(Files.readAllBytes(rawPath)).containsExactly(rawBytes);

    Path ancestryPath = staged.root().resolve("ontology-refinement-ancestry.json");
    ObjectNode ancestry = JSON.createObjectNode();
    ancestry.put("schemaVersion", "ontology-refinement-ancestry-v1");
    ancestry.put("pathBase", staged.root().toAbsolutePath().toString());
    ancestry.putObject("summary");
    ancestry
        .putArray("artifacts")
        .addObject()
        .put("kind", "RAW_RESPONSE")
        .put("taskRef", "history-build-raw-response")
        .put("path", rawPath.toString())
        .put("sha256", sha256(rawBytes))
        .put("bytes", rawBytes.length);
    ancestry.putArray("bindings");
    Files.write(ancestryPath, JSON.writeValueAsBytes(ancestry));

    ObjectNode manifest =
        (ObjectNode) JSON.readTree(Files.readAllBytes(staged.manifest()));
    byte[] ancestryBytes = Files.readAllBytes(ancestryPath);
    manifest
        .putObject("ancestry")
        .put("path", ancestryPath.toAbsolutePath().toString())
        .put("sha256", sha256(ancestryBytes));
    writeJson(staged.manifest(), manifest);
    Fixture fixture =
        new Fixture(
            staged.root(),
            staged.input(),
            staged.manifest(),
            sha256(Files.readAllBytes(staged.manifest())));

    ObjectNode catalog = load(fixture);
    ObjectNode rawArtifact = null;
    for (JsonNode value : catalog.path("rawArtifacts")) {
      if ("history-build-raw-response".equals(value.path("taskRef").asText())) {
        rawArtifact = (ObjectNode) value;
        break;
      }
    }
    assertThat(rawArtifact).isNotNull();
    assertThat(rawArtifact.path("rawBytes").asText()).isEqualTo(rawString);
    assertThat(rawArtifact.path("diagnostic").asText())
        .isEqualTo("HISTORY_RAW_ARTIFACT:" + sha256(rawBytes));
    assertThat(catalog.at("/metadata/historyAncestry/sha256").asText())
        .isEqualTo(sha256(ancestryBytes));
  }

  @Test
  void verifiesExactSourceRangeDigestForRelationAndFacetWitnesses() throws Exception {
    Fixture staged = stageFixture(temporaryDirectory.resolve("range-digest"), Mutation.NONE);
    Fixture fixture = withExactRangeWitnessDigests(staged);

    ObjectNode catalog = load(fixture);

    ObjectNode typedRelation = record(catalog, "relations", "relation-stock-line");
    assertThat(typedRelation.path("relationshipSourceReviewed").asBoolean()).isTrue();
    assertThat(catalog.path("issues").findValuesAsText("code"))
        .doesNotContain("SOURCE_WITNESS_UNVERIFIED");
  }

  private static ObjectNode load(Fixture fixture) throws Exception {
    Class<?> historyType;
    try {
      historyType = Class.forName(HISTORY);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError("missing public ontology history loader: " + HISTORY, missing);
    }

    Method load = null;
    for (Method candidate : historyType.getMethods()) {
      if (candidate.getName().equals("load")
          && Modifier.isPublic(candidate.getModifiers())
          && Modifier.isStatic(candidate.getModifiers())
          && List.of(candidate.getParameterTypes())
              .equals(
                  List.of(
                      OntologyRefinementInput.class,
                      Path.class,
                      String.class,
                      VerifiedSourceTextSet.class))) {
        load = candidate;
        break;
      }
    }
    if (load == null) {
      throw new AssertionError(
          "missing public API: OntologyRefinementHistory.load(OntologyRefinementInput, Path, String, VerifiedSourceTextSet)");
    }
    assertThat(load.getReturnType()).isEqualTo(OntologyRefinementInput.EffectiveCatalog.class);

    try {
      Object value =
          load.invoke(
              null,
              fixture.input(),
              fixture.manifest(),
              fixture.expectedManifestSha256(),
              verifiedSourceTextSet());
      Method toJson = value.getClass().getDeclaredMethod("toJson");
      toJson.setAccessible(true);
      Object json = toJson.invoke(value);
      assertThat(json).isInstanceOf(ObjectNode.class);
      return (ObjectNode) json;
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

  private Fixture stageFixture(Path root, Mutation mutation) throws Exception {
    Files.createDirectories(root);
    for (String file : FIXTURE_FILES) {
      Files.write(root.resolve(file), resourceBytes(file));
    }

    Path manifestPath = root.resolve("history-manifest.json");
    ObjectNode manifest = (ObjectNode) JSON.readTree(Files.readAllBytes(manifestPath));
    if (mutation != Mutation.NONE) {
      Path relationAuditPath = root.resolve("history-relation-audit.json");
      ObjectNode relationAudit =
          (ObjectNode) JSON.readTree(Files.readAllBytes(relationAuditPath));
      if (mutation == Mutation.STALE_PARTIAL_BEFORE) {
        ((ObjectNode) relationAudit.at("/operations/0/before"))
            .put("meaning", "stale partial before from an unrelated checkpoint");
      } else if (mutation == Mutation.MISSING_RELATION_WITNESS) {
        relationAudit.putArray("witnesses");
      }
      writeJson(relationAuditPath, relationAudit);
      setLineageHash(
          manifest,
          "RELATION",
          "audit",
          sha256(Files.readAllBytes(relationAuditPath)));
      if (mutation == Mutation.MISSING_RELATION_WITNESS) {
        Path facetAuditPath = root.resolve("history-facet-audit.json");
        ObjectNode facetAudit =
            (ObjectNode) JSON.readTree(Files.readAllBytes(facetAuditPath));
        facetAudit.putArray("witnesses");
        writeJson(facetAuditPath, facetAudit);
        setLineageHash(
            manifest,
            "FACET",
            "audit",
            sha256(Files.readAllBytes(facetAuditPath)));
      }
    }
    writeJson(manifestPath, manifest);
    return new Fixture(
        root,
        OntologyRefinementInput.readCanonicalWire(
            finiteCanonicalBase(),
            List.of(),
            sourceMap(),
            new OntologyRefinementInput.Scope("history-scope-fingerprint", TASK_REFS),
            new OntologyRefinementInput.Budget("history-replay-test", 3, 1, 0)),
        manifestPath,
        sha256(Files.readAllBytes(manifestPath)));
  }

  private static Fixture withExactRangeWitnessDigests(Fixture staged) throws Exception {
    byte[] sourceBytes = resourceBytes("history-source.java");
    byte[] rangeBytes = sourceRangeBytes(sourceBytes);
    String rangeSha256 = sha256(rangeBytes);
    int rangeByteLength = rangeBytes.length;

    Path relationAuditPath = staged.root().resolve("history-relation-audit.json");
    Path facetAuditPath = staged.root().resolve("history-facet-audit.json");
    patchAuditWitnesses(relationAuditPath, rangeSha256, rangeByteLength);
    patchAuditWitnesses(facetAuditPath, rangeSha256, rangeByteLength);

    ObjectNode manifest =
        (ObjectNode) JSON.readTree(Files.readAllBytes(staged.manifest()));
    setLineageHash(
        manifest,
        "RELATION",
        "audit",
        sha256(Files.readAllBytes(relationAuditPath)));
    setLineageHash(
        manifest,
        "FACET",
        "audit",
        sha256(Files.readAllBytes(facetAuditPath)));
    writeJson(staged.manifest(), manifest);
    return new Fixture(
        staged.root(),
        staged.input(),
        staged.manifest(),
        sha256(Files.readAllBytes(staged.manifest())));
  }

  private static void patchAuditWitnesses(Path auditPath, String textSha, int textBytes)
      throws IOException {
    ObjectNode audit = (ObjectNode) JSON.readTree(Files.readAllBytes(auditPath));
    for (JsonNode witness : audit.path("witnesses")) {
      ((ObjectNode) witness).put("textSHA", textSha).put("textBytes", textBytes);
    }
    writeJson(auditPath, audit);
  }

  private static byte[] sourceRangeBytes(byte[] sourceBytes) {
    int lineNumber = 1;
    int startOffset = -1;
    int endOffset = -1;
    for (int offset = 0; offset < sourceBytes.length; offset++) {
      if (lineNumber == 3 && startOffset < 0) startOffset = offset;
      if (sourceBytes[offset] == '\n') {
        if (lineNumber == 5) {
          endOffset = offset + 1;
          break;
        }
        lineNumber++;
      }
    }
    if (startOffset < 0 || endOffset < 0) {
      throw new AssertionError("history source fixture has no complete lines 3..5");
    }
    return Arrays.copyOfRange(sourceBytes, startOffset, endOffset);
  }

  private static void setLineageHash(
      ObjectNode manifest, String kind, String component, String sha256) {
    for (JsonNode lineage : manifest.path("lineage")) {
      if (kind.equals(lineage.path("kind").asText())) {
        ((ObjectNode) lineage.path(component)).put("sha256", sha256);
        return;
      }
    }
    throw new AssertionError("missing lineage component: " + kind + "/" + component);
  }

  private static ObjectNode sourceMap() throws IOException {
    ObjectNode base = readJsonResource("canonical-base.json");
    ObjectNode sourceMap = JSON.createObjectNode();
    sourceMap.set("sourceBasis", base.path("sourceBasis").deepCopy());
    sourceMap.put("inputOrigin", "CANONICAL_PUBLICATION");
    sourceMap.put("checkpointRef", "ontology-checkpoint/formal-20261020");
    ArrayNode recordKeys = sourceMap.putArray("recordKeys");
    TASK_REFS.forEach(taskRef -> recordKeys.add(recordId(taskRef)));
    return sourceMap;
  }

  private static ObjectNode finiteCanonicalBase() throws IOException {
    ObjectNode base = readJsonResource("canonical-base.json");
    ObjectNode template = base.path("records").get(0).deepCopy();
    ArrayNode records = (ArrayNode) base.path("records");
    records.removeAll();
    List<String> labels = List.of("合成采购订单实体", "合成采购入库实体", "合成采购订单明细实体");
    for (int index = 0; index < TASK_REFS.size(); index++) {
      ObjectNode record = template.deepCopy();
      ObjectNode recordKey = (ObjectNode) record.path("recordKey");
      String taskRef = TASK_REFS.get(index);
      recordKey.put("taskRef", taskRef);
      recordKey.put("category", "entities");
      recordKey.put("path", "/ontology/entities/0");
      recordKey.put("responseFingerprint", String.valueOf((char) ('a' + index)).repeat(64));

      ObjectNode payload = (ObjectNode) record.path("payload");
      ArrayNode entities = (ArrayNode) payload.path("ontology").path("entities");
      entities.removeAll();
      ObjectNode entity = readJsonResource("history-local-entity.json");
      entity.put("localKey", "synthetic_" + index);
      entity.put("businessName", labels.get(index));
      entity.put("meaning", "仅用于有限历史回放的合成实体标签");
      entities.add(entity);
      records.add(record);
    }
    return base;
  }

  private static VerifiedSourceTextSet verifiedSourceTextSet() throws IOException {
    ObjectNode sourceBasis =
        (ObjectNode) readJsonResource("canonical-base.json").path("sourceBasis");
    ObjectNode preparedSource = (ObjectNode) sourceBasis.path("preparedSource");
    byte[] bytes = resourceBytes("history-source.java");
    String sourceSha256 = sha256(bytes);
    return new VerifiedSourceTextSet(
        sourceBasis.path("snapshotId").asText(),
        "COMPLETE_CAPTURE",
        true,
        reference("capability-profile", 'a'),
        reference("source-inventory", 'b'),
        reference("verified-snapshot", 'c'),
        new ArtifactControls(
            new Sha256Digest("d".repeat(64)),
            new Sha256Digest("e".repeat(64)),
            new Sha256Digest(preparedSource.path("schemaBundleRef").path("sha256").asText()),
            null,
            new ArtifactPolicyRegistryReference(
                ArtifactId.parse(
                    preparedSource.path("artifactPolicyRegistryRef").path("artifactId").asText()),
                new Sha256Digest(
                    preparedSource.path("artifactPolicyRegistryRef").path("sha256").asText()))),
        List.of(
            new VerifiedSourceTextDocument(
                ArtifactId.parse(
                    "file:" + sha256((SOURCE_PATH + sourceSha256).getBytes(StandardCharsets.UTF_8))),
                SOURCE_PATH,
                "100644",
                "text/x-java",
                bytes.length,
                new Sha256Digest(sourceSha256),
                ImmutableBytes.copyOf(bytes))));
  }

  private static String recordId(String taskRef) {
    return taskRef + "|entities|/ontology/entities/0";
  }

  private static ArtifactReference reference(String prefix, char fill) {
    String digest = String.valueOf(fill).repeat(64);
    return new ArtifactReference(ArtifactId.parse(prefix + ":" + digest), new Sha256Digest(digest));
  }

  private static ObjectNode record(ObjectNode catalog, String collection, String key) {
    for (JsonNode value : catalog.path(collection)) {
      if (key.equals(value.path("key").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing catalog record " + collection + ":" + key);
  }

  private static List<String> textValues(JsonNode array) {
    List<String> values = new java.util.ArrayList<>();
    for (JsonNode value : array) {
      values.add(value.asText());
    }
    return values;
  }

  private static byte[] resourceBytes(String name) throws IOException {
    try (InputStream stream = OntologyRefinementHistoryTest.class.getResourceAsStream(RESOURCE_ROOT + name)) {
      if (stream == null) {
        throw new IOException("missing fixture: " + name);
      }
      return stream.readAllBytes();
    }
  }

  private static ObjectNode readJsonResource(String name) throws IOException {
    return (ObjectNode) JSON.readTree(resourceBytes(name));
  }

  private static void writeJson(Path path, ObjectNode value) throws IOException {
    Files.write(path, JSON.writeValueAsBytes(value));
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private enum Mutation {
    NONE,
    STALE_PARTIAL_BEFORE,
    MISSING_RELATION_WITNESS
  }

  private record Fixture(
      Path root, OntologyRefinementInput input, Path manifest, String expectedManifestSha256) {}
}
