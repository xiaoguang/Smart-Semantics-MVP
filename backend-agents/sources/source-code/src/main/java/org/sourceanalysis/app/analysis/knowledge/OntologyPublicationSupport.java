package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicy;
import org.sourceanalysis.app.artifact.CanonicalEnvelopeKind;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Canonical envelopes, JSONL records, and metadata codecs for ontology publications. */
public final class OntologyPublicationSupport {
  public static final String MANIFEST_FILE = "ontology-task-manifest.json";
  public static final String RESULTS_FILE = "ontology-single-results.jsonl";
  public static final String COVERAGE_FILE = "ontology-single-coverage.json";
  public static final String MANIFEST_TYPE = "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST";
  public static final String RESULTS_TYPE = "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS";
  public static final String COVERAGE_TYPE = "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE";
  public static final String MANIFEST_SCHEMA = "ontology-task-manifest-v1";
  public static final String RESULTS_SCHEMA = "ontology-round-result-v1";
  public static final String COVERAGE_SCHEMA = "ontology-coverage-v1";
  public static final String USE_MANIFEST_SCHEMA = "ontology-use-task-manifest-v1";
  public static final String USE_RESULTS_SCHEMA = "ontology-use-round-result-v1";
  public static final String USE_COVERAGE_SCHEMA = "ontology-use-coverage-v1";
  public static final String METADATA_SCHEMA = "ontology-publication-metadata-v1";
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final ObjectMapper METADATA =
      new ObjectMapper().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);
  private static final Set<String> COVERAGE_FIELDS =
      Set.of(
          "schemaVersion",
          "artifactType",
          "artifactId",
          "metadataSchemaVersion",
          "evidencePublication",
          "sourceBasis",
          "controls",
          "sourceKey",
          "manifestSha256",
          "counts",
          "selectedScope",
          "executionComplete",
          "completionState",
          "contractState",
          "publicationState",
          "unreviewed");

  private OntologyPublicationSupport() {}

  /** Keeps the decoded carrier local to encoding, before the Store independently parses it. */
  static CanonicalModulePayload scopedUseManifestPayload(
      CanonicalModuleArtifactStore store,
      org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest manifest,
      String schemaVersion) {
    if (OntologyUsePublicationContract.isSharedManifestSchema(manifest.storageSchemaVersion())) {
      if (!manifest.storageSchemaVersion().equals(schemaVersion)) throw invalid();
      ObjectNode header = JsonNodeFactory.instance.objectNode().put("schemaVersion", schemaVersion)
          .put("nativeManifestSha256", manifest.canonicalSha256());
      return sharedUsePayload(store, MANIFEST_FILE, MANIFEST_TYPE, schemaVersion, header, manifest);
    }
    if (OntologyUsePublicationContract.isSharedManifestSchema(schemaVersion)) throw invalid();
    JsonNode decoded = JSON.parseStrictJson(manifest.canonicalJson());
    if (!(decoded instanceof ObjectNode nativeManifest)) throw invalid();
    ObjectNode carrier = JsonNodeFactory.instance.objectNode().put("schemaVersion", schemaVersion)
        .put("nativeManifestSha256", manifest.canonicalSha256());
    carrier.set("nativeManifestV1", nativeManifest);
    return standalonePayload(store, MANIFEST_FILE, MANIFEST_TYPE, schemaVersion, carrier);
  }

  /** Writes the shared field directly from its owner; the business/header view stays bounded. */
  static CanonicalModulePayload sharedUseCatalogPayload(CanonicalModuleArtifactStore store,
      ObjectNode header, UseTaskManifest manifest) {
    return sharedUsePayload(store, "ontology-catalog.json", "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        OntologyUsePublicationContract.sharedCatalogSchemaForManifest(manifest.storageSchemaVersion()), header, manifest);
  }

  private static CanonicalModulePayload sharedUsePayload(CanonicalModuleArtifactStore store,
      String file, String type, String schema, ObjectNode header, UseTaskManifest manifest) {
    if (!schema.equals(requiredText(header, "schemaVersion")) || header.has("artifactId")
        || header.has("artifactType") || header.has("sharedTaskManifest") || header.has("nativeManifestV1")
        || !OntologyUsePublicationContract.isSharedManifestSchema(manifest.storageSchemaVersion())
        || !(schema.equals(manifest.storageSchemaVersion())
            || schema.equals(OntologyUsePublicationContract.sharedCatalogSchemaForManifest(manifest.storageSchemaVersion()))))
      throw invalid();
    CanonicalArtifactPolicy policy = standalonePolicy(store, type, schema);
    CountingOutputStream counted = new CountingOutputStream();
    writeSharedUseEnvelope(counted, header, manifest, type, null);
    MessageDigest digest = sha256Digest();
    try {
      OutputStream hashed = new DigestOutputStream(OutputStream.nullOutputStream(), digest);
      writeFrame(hashed, "canonical-standalone-json-artifact-id-v1".getBytes(StandardCharsets.UTF_8));
      writeFrame(hashed, schema.getBytes(StandardCharsets.UTF_8));
      writeFrame(hashed, type.getBytes(StandardCharsets.UTF_8));
      writeLength(hashed, counted.size());
      writeSharedUseEnvelope(hashed, header, manifest, type, null);
    } catch (IOException impossible) { throw new IllegalStateException(impossible); }
    String id = policy.artifactIdPrefix() + ":" + java.util.HexFormat.of().formatHex(digest.digest());
    long finalSize = counted.size()
        + JSON.encodeCanonical(JsonNodeFactory.instance.textNode("artifactId")).size()
        + JSON.encodeCanonical(JsonNodeFactory.instance.textNode(id)).size() + 2L;
    if (finalSize > Integer.MAX_VALUE - 8L) throw invalid();
    ExactOutputStream output = new ExactOutputStream((int) finalSize);
    writeSharedUseEnvelope(output, header, manifest, type, id);
    return new CanonicalModulePayload(file, type, schema, ArtifactId.parse(id),
        CanonicalMediaType.APPLICATION_JSON, output.immutableBytes());
  }

  static String sharedUseCatalogSha256(ObjectNode header, UseTaskManifest manifest) {
    MessageDigest digest = sha256Digest();
    writeSharedUseEnvelope(new DigestOutputStream(OutputStream.nullOutputStream(), digest),
        header, manifest, null, null);
    return java.util.HexFormat.of().formatHex(digest.digest());
  }

  private static void writeSharedUseEnvelope(OutputStream output, ObjectNode header,
      UseTaskManifest manifest, String artifactType, String artifactId) {
    writeUseCarrierEnvelope(output, header, manifest, artifactType, artifactId, "sharedTaskManifest");
  }

  private static void writeUseCarrierEnvelope(OutputStream output, ObjectNode header,
      UseTaskManifest manifest, String artifactType, String artifactId, String manifestField) {
    if (header.has("sharedTaskManifest") || header.has("nativeManifestV1")) throw invalid();
    List<EnvelopeField> fields = envelopeFields(header);
    fields.add(envelopeField(manifestField, JsonNodeFactory.instance.nullNode()));
    if (artifactType != null) fields.add(envelopeField("artifactType", JsonNodeFactory.instance.textNode(artifactType)));
    if (artifactId != null) fields.add(envelopeField("artifactId", JsonNodeFactory.instance.textNode(artifactId)));
    fields.sort(Comparator.comparing(EnvelopeField::utf8Name, OntologyPublicationSupport::compareUnsigned));
    try {
      output.write('{');
      for (int index = 0; index < fields.size(); index++) {
        if (index > 0) output.write(',');
        EnvelopeField field = fields.get(index);
        output.write(field.canonicalName().copyToByteArray()); output.write(':');
        if (manifestField.equals(field.name())) {
          if (output instanceof CountingOutputStream counted) counted.add(manifest.storageJsonSize());
          else manifest.writeStorageCanonical(output);
        } else JSON.writeCanonical(field.value(), output);
      }
      output.write('}');
    } catch (IOException failure) { throw new IllegalStateException("cannot write shared use envelope", failure); }
  }

  /** Parsed shared ownership plus a business/header projection, without a second manifest tree. */
  record SharedUseCarrier(ObjectNode header, UseTaskManifest manifest) {}

  static SharedUseCarrier readSharedUseCarrier(InputStream input) throws IOException {
    return readSharedUseCarrier(input, OntologyUsePublicationContract.SHARED_MANIFEST_SCHEMA);
  }

  static SharedUseCarrier readSharedUseCarrier(InputStream input, String schema) throws IOException {
    if (!OntologyUsePublicationContract.isSharedManifestSchema(schema)
        && !OntologyUsePublicationContract.isSharedCatalogSchema(schema)) throw invalid();
    String innerSchema = OntologyUsePublicationContract.isSharedManifestSchema(schema) ? schema
        : OntologyUsePublicationContract.sharedManifestSchemaForCatalog(schema);
    Set<String> allowed = OntologyUsePublicationContract.isSharedManifestSchema(schema)
        ? Set.of("artifactId", "artifactType", "schemaVersion", "nativeManifestSha256", "sharedTaskManifest")
        : Set.of("artifactId", "artifactType", "schemaVersion", "sourceKey", "manifestSha256", "sharedTaskManifest",
            "firstCheckpoint", "prerequisiteRuns", "operation", "readingKind", "scopeReceiptSha256",
            "selectedScopeSha256", "publicationState", "candidateRecords", "programMetrics", "proposalRefs",
            "isolatedFailures", "stageProfile", "stageKinds");
    return readUseCarrier(input, schema, innerSchema, allowed, "sharedTaskManifest");
  }

  private static SharedUseCarrier readUseCarrier(InputStream input, String schema, String innerSchema,
      Set<String> allowed, String manifestField) throws IOException {
    var factory = com.fasterxml.jackson.core.JsonFactory.builder()
        .enable(com.fasterxml.jackson.core.StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    var mapper = new ObjectMapper(factory);
    ObjectNode header = JsonNodeFactory.instance.objectNode();
    UseTaskManifest manifest = null;
    try (var parser = factory.createParser(input)) {
      parser.disable(com.fasterxml.jackson.core.JsonParser.Feature.AUTO_CLOSE_SOURCE);
      if (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.START_OBJECT) throw invalid();
      while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
        String field = parser.currentName();
        if (!allowed.contains(field)) throw invalid();
        parser.nextToken();
        if (manifestField.equals(field)) manifest = UseTaskManifest.reopen(parser);
        else header.set(field, mapper.readTree(parser));
      }
      if (parser.nextToken() != null || manifest == null
          || (innerSchema != null && !innerSchema.equals(manifest.storageSchemaVersion()))
          || !schema.equals(header.path("schemaVersion").asText())) throw invalid();
    }
    return new SharedUseCarrier(header, manifest);
  }

  static SharedUseCarrier sharedUseCatalog(VerifiedCanonicalPayload payload) {
    String schema = payload.descriptor().schemaVersion();
    if (!OntologyUsePublicationContract.isSharedCatalogSchema(schema)) throw invalid();
    return verifiedSharedUseCarrier(payload, "ontology-catalog.json", "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG", schema);
  }

  private static SharedUseCarrier verifiedSharedUseCarrier(VerifiedCanonicalPayload payload,
      String file, String type, String schema) {
    return verifiedUseCarrier(payload, file, type, schema, false);
  }

  private static SharedUseCarrier verifiedUseCarrier(VerifiedCanonicalPayload payload,
      String file, String type, String schema, boolean legacy) {
    if (!file.equals(payload.descriptor().fileName()) || !type.equals(payload.descriptor().artifactType())
        || !schema.equals(payload.descriptor().schemaVersion())) throw invalid();
    try (InputStream input = payload.canonicalUtf8().openStream()) {
      SharedUseCarrier parsed = legacy
          ? readUseCarrier(input, schema, null, Set.of("artifactId", "artifactType", "schemaVersion",
              "nativeManifestSha256", "nativeManifestV1"), "nativeManifestV1")
          : readSharedUseCarrier(input, schema);
      ObjectNode header = parsed.header();
      if (!schema.equals(requiredText(header, "schemaVersion")) || !type.equals(requiredText(header, "artifactType"))
          || !payload.descriptor().artifactId().value().equals(requiredText(header, "artifactId"))) throw invalid();
      try (InputStream original = payload.canonicalUtf8().openStream()) {
        OutputStream compared = new OutputStream() {
          @Override public void write(int value) throws IOException {
            if (original.read() != (value & 0xff)) throw invalid();
          }
          @Override public void write(byte[] bytes, int offset, int length) throws IOException {
            byte[] buffer = new byte[Math.min(length, 16 * 1024)];
            for (int position = offset; position < offset + length;) {
              int amount = Math.min(buffer.length, offset + length - position);
              if (original.readNBytes(buffer, 0, amount) != amount) throw invalid();
              for (int index = 0; index < amount; index++)
                if (buffer[index] != bytes[position + index]) throw invalid();
              position += amount;
            }
          }
        };
        writeUseCarrierEnvelope(compared, header, parsed.manifest(), null, null,
            legacy ? "nativeManifestV1" : "sharedTaskManifest");
        if (original.read() != -1) throw invalid();
      }
      header.remove("artifactId"); header.remove("artifactType");
      return parsed;
    } catch (IOException failure) { throw new IllegalArgumentException("shared use envelope is invalid", failure); }
  }

  public static CanonicalModulePayload standalonePayload(
      CanonicalModuleArtifactStore store,
      String fileName,
      String artifactType,
      String schemaVersion,
      ObjectNode content) {
    CanonicalArtifactPolicy policy = standalonePolicy(store, artifactType, schemaVersion);
    if (usesNativeReadingEnvelope(artifactType, schemaVersion)) {
      return useManifestPayload(policy, fileName, artifactType, schemaVersion, content);
    }
    ObjectNode document = standaloneEnvelope(policy, artifactType, schemaVersion, content);
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schemaVersion,
        ArtifactId.parse(requiredText(document, "artifactId")),
        CanonicalMediaType.APPLICATION_JSON,
        JSON.encodeCanonical(document));
  }

  public static CanonicalModulePayload jsonlPayload(
      CanonicalModuleArtifactStore store,
      String fileName,
      String artifactType,
      String schemaVersion,
      List<ObjectNode> records) {
    CanonicalArtifactPolicy policy = jsonlPolicy(store, artifactType, schemaVersion);
    ImmutableBytes bytes = canonicalJsonl(records);
    ArtifactId id =
        ArtifactId.parse(
            policy.artifactIdPrefix()
                + ":"
                + framedSha256(
                    "canonical-jsonl-artifact-id-v1",
                    schemaVersion,
                    artifactType,
                    bytes));
    return new CanonicalModulePayload(
        fileName, artifactType, schemaVersion, id, CanonicalMediaType.APPLICATION_X_NDJSON, bytes);
  }

  public static ObjectNode standaloneEnvelope(
      CanonicalArtifactPolicy policy,
      String artifactType,
      String schemaVersion,
      ObjectNode content) {
    Objects.requireNonNull(content, "content");
    ObjectNode document = content.deepCopy();
    if (!schemaVersion.equals(requiredText(document, "schemaVersion"))
        || document.has("artifactType")
        || document.has("artifactId")) {
      throw invalid();
    }
    document.put("artifactType", artifactType);
    String id =
        policy.artifactIdPrefix()
            + ":"
            + framedSha256(
                "canonical-standalone-json-artifact-id-v1",
                schemaVersion,
                artifactType,
                JSON.encodeCanonical(document).copyToByteArray());
    document.put("artifactId", id);
    return document;
  }

  /**
   * Writes the complete use-manifest envelope without making an additional whole-manifest tree or
   * canonical string.
   *
   * <p>The manifest graph can exceed the capacity of the generic {@link CanonicalJsonCodec}
   * whole-value encoder. This is deliberately limited to the closed use-manifest artifact: root
   * fields preserve the codec's unsigned UTF-8 order and each task is still encoded by that codec.
   */
  private static CanonicalModulePayload useManifestPayload(
      CanonicalArtifactPolicy policy,
      String fileName,
      String artifactType,
      String schemaVersion,
      ObjectNode content) {
    Objects.requireNonNull(content, "content");
    if (!schemaVersion.equals(requiredText(content, "schemaVersion"))
        || content.has("artifactType")
        || content.has("artifactId")) {
      throw invalid();
    }
    String artifactId =
        policy.artifactIdPrefix()
            + ":"
            + useManifestArtifactId(schemaVersion, artifactType, content);
    long finalSize = useManifestEnvelopeSize(content, artifactType, artifactId);
    ImmutableBytes bytes = writeUseManifestEnvelope(content, artifactType, artifactId, finalSize);
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schemaVersion,
        ArtifactId.parse(artifactId),
        CanonicalMediaType.APPLICATION_JSON,
        bytes);
  }

  private static boolean usesNativeReadingEnvelope(String type, String schema) {
    return isUseManifest(type, schema)
        || ("REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG".equals(type)
            && OntologyUsePublicationContract.matchesSchema("ontology-use-catalog-v2", schema));
  }

  static String canonicalValueSha256(JsonNode value) {
    MessageDigest digest = sha256Digest();
    try {
      JSON.writeCanonical(value, new DigestOutputStream(OutputStream.nullOutputStream(), digest));
    } catch (IOException impossible) {
      throw new IllegalStateException("cannot hash native reading value", impossible);
    }
    return java.util.HexFormat.of().formatHex(digest.digest());
  }

  private static boolean isUseManifest(String artifactType, String schemaVersion) {
    return MANIFEST_TYPE.equals(artifactType)
        && (USE_MANIFEST_SCHEMA.equals(schemaVersion)
            || OntologyUsePublicationContract.matchesSchema("ontology-use-task-manifest-v2", schemaVersion));
  }

  private static String useManifestArtifactId(
      String schemaVersion, String artifactType, ObjectNode content) {
    long unsignedPayloadSize = useManifestEnvelopeSize(content, artifactType, null);
    MessageDigest digest = sha256Digest();
    try {
      OutputStream output = new DigestOutputStream(OutputStream.nullOutputStream(), digest);
      writeFrame(output, "canonical-standalone-json-artifact-id-v1".getBytes(StandardCharsets.UTF_8));
      writeFrame(output, schemaVersion.getBytes(StandardCharsets.UTF_8));
      writeFrame(output, artifactType.getBytes(StandardCharsets.UTF_8));
      writeLength(output, unsignedPayloadSize);
      writeUseManifestEnvelope(output, content, artifactType, null);
    } catch (IOException impossible) {
      throw new IllegalStateException("cannot calculate use-manifest artifact identity", impossible);
    }
    return java.util.HexFormat.of().formatHex(digest.digest());
  }

  private static long useManifestEnvelopeSize(
      ObjectNode content, String artifactType, String artifactId) {
    CountingOutputStream output = new CountingOutputStream();
    try {
      writeUseManifestEnvelope(output, content, artifactType, artifactId);
      return output.size();
    } catch (IOException impossible) {
      throw new IllegalStateException("cannot size use-manifest envelope", impossible);
    }
  }

  private static ImmutableBytes writeUseManifestEnvelope(
      ObjectNode content, String artifactType, String artifactId, long expectedSize) {
    if (expectedSize < 0 || expectedSize > Integer.MAX_VALUE - 8L) {
      throw invalid();
    }
    ExactOutputStream output = new ExactOutputStream((int) expectedSize);
    try {
      writeUseManifestEnvelope(output, content, artifactType, artifactId);
    } catch (IOException impossible) {
      throw new IllegalStateException("cannot write use-manifest envelope", impossible);
    }
    return output.immutableBytes();
  }

  private static void writeUseManifestEnvelope(
      OutputStream output, ObjectNode content, String artifactType, String artifactId) throws IOException {
    List<EnvelopeField> fields = envelopeFields(content);
    fields.add(envelopeField("artifactType", JsonNodeFactory.instance.textNode(artifactType)));
    if (artifactId != null) {
      fields.add(envelopeField("artifactId", JsonNodeFactory.instance.textNode(artifactId)));
    }
    writeUseManifestEnvelope(output, fields);
  }

  private static void writeUseManifestEnvelope(OutputStream output, List<EnvelopeField> fields)
      throws IOException {
    fields.sort(Comparator.comparing(EnvelopeField::utf8Name, OntologyPublicationSupport::compareUnsigned));

    output.write('{');
    for (int index = 0; index < fields.size(); index++) {
      if (index > 0) {
        output.write(',');
      }
      EnvelopeField field = fields.get(index);
      output.write(field.canonicalName().copyToByteArray());
      output.write(':');
      if ("nativeManifestV1".equals(field.name()) && field.value() instanceof ObjectNode nativeManifest) {
        writeUseManifestEnvelope(output, envelopeFields(nativeManifest));
      } else if ("tasks".equals(field.name()) && field.value().isArray()) {
        writeTasks(output, field.value());
      } else {
        output.write(JSON.encodeCanonical(field.value()).copyToByteArray());
      }
    }
    output.write('}');
  }

  private static List<EnvelopeField> envelopeFields(ObjectNode document) {
    List<EnvelopeField> fields = new ArrayList<>();
    document
        .fields()
        .forEachRemaining(field -> fields.add(envelopeField(field.getKey(), field.getValue())));
    return fields;
  }

  private static EnvelopeField envelopeField(String name, JsonNode value) {
    ImmutableBytes canonicalName = JSON.encodeCanonical(JsonNodeFactory.instance.textNode(name));
    return new EnvelopeField(name, value, name.getBytes(StandardCharsets.UTF_8), canonicalName);
  }

  private static void writeTasks(OutputStream output, JsonNode tasks) throws IOException {
    output.write('[');
    for (int index = 0; index < tasks.size(); index++) {
      if (index > 0) {
        output.write(',');
      }
      output.write(JSON.encodeCanonical(tasks.get(index)).copyToByteArray());
    }
    output.write(']');
  }

  private static void writeFrame(OutputStream output, byte[] value) throws IOException {
    writeLength(output, value.length);
    output.write(value);
  }

  private static void writeLength(OutputStream output, long value) throws IOException {
    if (value < 0) {
      throw invalid();
    }
    for (int shift = Long.SIZE - Byte.SIZE; shift >= 0; shift -= Byte.SIZE) {
      output.write((int) (value >>> shift) & 0xff);
    }
  }

  private static int compareUnsigned(byte[] first, byte[] second) {
    int sharedLength = Math.min(first.length, second.length);
    for (int index = 0; index < sharedLength; index++) {
      int comparison =
          Integer.compare(Byte.toUnsignedInt(first[index]), Byte.toUnsignedInt(second[index]));
      if (comparison != 0) {
        return comparison;
      }
    }
    return Integer.compare(first.length, second.length);
  }

  public static ImmutableBytes canonicalJsonl(List<ObjectNode> records) {
    Objects.requireNonNull(records, "records");
    CountingOutputStream counted = new CountingOutputStream();
    writeCanonicalJsonl(records, counted);
    if (counted.size() > Integer.MAX_VALUE - 8L) throw invalid();
    ExactOutputStream output = new ExactOutputStream((int) counted.size());
    writeCanonicalJsonl(records, output);
    return output.immutableBytes();
  }

  private static void writeCanonicalJsonl(List<ObjectNode> records, OutputStream output) {
    try {
      for (ObjectNode record : records) {
        if (record == null) {
          throw invalid();
        }
        JSON.writeCanonical(record, output);
        output.write('\n');
      }
    } catch (IOException impossible) {
      throw new IllegalStateException("cannot write canonical ontology JSONL", impossible);
    }
  }

  public static List<ObjectNode> parseCanonicalJsonl(ImmutableBytes bytes) {
    List<ObjectNode> records = new ArrayList<>();
    forEachCanonicalJsonl(bytes, records::add);
    return List.copyOf(records);
  }

  /**
   * Visits each canonical JSON object row from a canonical LF-delimited JSONL value.
   *
   * <p>The input is read through bounded byte buffers. A row is parsed only once its actual LF
   * delimiter is present, so callers can process large payloads without first retaining every
   * parsed row. The row supplied to each callback is a distinct parsed object and may be retained.
   */
  public static void forEachCanonicalJsonl(ImmutableBytes bytes, Consumer<ObjectNode> consumer) {
    Objects.requireNonNull(bytes, "bytes");
    Objects.requireNonNull(consumer, "consumer");
    ByteArrayOutputStream row = new ByteArrayOutputStream();
    boolean sawBytes = false;
    boolean finalByteWasLf = false;
    byte[] buffer = new byte[16 * 1024];
    try (InputStream input = bytes.openStream()) {
      int read;
      while ((read = input.read(buffer)) != -1) {
        if (read == 0) {
          continue;
        }
        sawBytes = true;
        int segmentStart = 0;
        for (int index = 0; index < read; index++) {
          if (buffer[index] != '\n') {
            continue;
          }
          row.write(buffer, segmentStart, index - segmentStart);
          if (row.size() == 0) {
            throw invalid();
          }
          JsonNode parsed = JSON.parseCanonical(ImmutableBytes.copyOf(row.toByteArray()));
          if (!(parsed instanceof ObjectNode object)) {
            throw invalid();
          }
          consumer.accept(object);
          row.reset();
          segmentStart = index + 1;
        }
        if (segmentStart < read) {
          row.write(buffer, segmentStart, read - segmentStart);
        }
        finalByteWasLf = buffer[read - 1] == '\n';
      }
    } catch (IOException impossible) {
      throw new IllegalStateException("cannot read immutable canonical JSONL bytes", impossible);
    }
    if (!sawBytes || !finalByteWasLf || row.size() != 0) {
      throw invalid();
    }
  }

  public static ObjectNode metadataNode(Object value) {
    Objects.requireNonNull(value, "metadata value");
    JsonNode node = METADATA.valueToTree(value);
    if (!(node instanceof ObjectNode object)) {
      throw invalid();
    }
    return object.deepCopy();
  }

  public static <T> T metadataValue(ObjectNode value, Class<T> type) {
    Objects.requireNonNull(value, "metadata node");
    Objects.requireNonNull(type, "metadata type");
    try {
      return METADATA.treeToValue(value, type);
    } catch (JsonProcessingException exception) {
      throw new IllegalArgumentException("ontology publication metadata is invalid", exception);
    }
  }

  /** Strictly decodes the closed metadata form of a concrete analysis-step module reference. */
  public static ModulePublicationReference metadataModuleReference(ObjectNode value) {
    Objects.requireNonNull(value, "metadata node");
    requireMetadataFields(
        value,
        Set.of("address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256"));
    ObjectNode address = metadataRequiredObject(value, "address");
    requireMetadataFields(address, Set.of("runId", "analysisStepKey", "moduleNumber", "moduleKey"));
    JsonNode moduleNumber = address.get("moduleNumber");
    if (moduleNumber == null || !moduleNumber.isInt()) throw invalid();
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            metadataIdentifier(metadataRequiredObject(address, "runId"), AnalysisRunId::parse),
            AnalysisStepKey.valueOf(requiredText(address, "analysisStepKey")),
            moduleNumber.intValue(),
            requiredText(address, "moduleKey")),
        metadataIdentifier(
            metadataRequiredObject(value, "moduleArtifactRoot"), ModuleArtifactRoot::parse),
        metadataIdentifier(metadataRequiredObject(value, "moduleReceiptId"), ModuleReceiptId::parse),
        metadataIdentifier(metadataRequiredObject(value, "moduleReceiptSha256"), Sha256Digest::parse));
  }

  public static String sourceKeyFor(SelectedSourceBasis basis) {
    Objects.requireNonNull(basis, "source basis");
    return org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus
        .sourceKeyFor(basis);
  }

  public static String sha256Hex(byte[] value) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(value);
      StringBuilder result = new StringBuilder(64);
      for (byte item : digest) {
        result.append(String.format("%02x", Byte.toUnsignedInt(item)));
      }
      return result.toString();
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  public static List<ObjectNode> singleResultRecords(
      OntologyTaskManifest manifest, OntologyRoundResultSet results) {
    validateSingles(manifest, results);
    ObjectNode header = JsonNodeFactory.instance.objectNode();
    header.put("schemaVersion", RESULTS_SCHEMA);
    header.put("artifactType", RESULTS_TYPE);
    header.put("recordKind", "HEADER");
    ObjectNode context = header.putObject("context");
    context.put("manifestSha256", sha256Hex(manifest.canonicalJson().copyToByteArray()));
    context.put("sourceKey", manifest.sourceKey());
    context.put("plannedSingles", manifest.singletons().size());
    context.put("outcomeCount", results.outcomes().size());
    context.put("executionComplete", results.executionComplete());
    List<ObjectNode> records = new ArrayList<>();
    records.add(header);
    for (OntologyJobOutcome outcome : results.outcomes()) {
      ObjectNode outcomeJson = outcome.toJson();
      ObjectNode record = JsonNodeFactory.instance.objectNode();
      record.put("schemaVersion", RESULTS_SCHEMA);
      record.put("artifactType", RESULTS_TYPE);
      record.put("recordKind", "OUTCOME");
      record.set("outcome", outcomeJson);
      record.put("outcomeSha256", sha256Hex(JSON.encodeCanonical(outcomeJson).copyToByteArray()));
      records.add(record);
    }
    return List.copyOf(records);
  }

  public static ObjectNode coverageDocument(
      Object evidencePublication,
      SelectedSourceBasis sourceBasis,
      Object controls,
      OntologyTaskManifest manifest,
      OntologyRoundResultSet results) {
    validateSingles(manifest, results);
    ObjectNode coverage = JsonNodeFactory.instance.objectNode();
    coverage.put("schemaVersion", COVERAGE_SCHEMA);
    coverage.put("metadataSchemaVersion", METADATA_SCHEMA);
    coverage.set("evidencePublication", metadataNode(evidencePublication));
    coverage.set("sourceBasis", metadataNode(sourceBasis));
    coverage.set("controls", metadataNode(controls));
    coverage.put("sourceKey", manifest.sourceKey());
    coverage.put("manifestSha256", sha256Hex(manifest.canonicalJson().copyToByteArray()));
    coverage.set("counts", singleCounts(manifest, results));
    ObjectNode scope = coverage.putObject("selectedScope");
    scope.put("snapshotId", sourceBasis.snapshotId().value());
    scope.set("effectiveScopeDigest", metadataNode(sourceBasis.effectiveScopeDigest()));
    coverage.put("executionComplete", true);
    coverage.put("completionState", "EXECUTION_COMPLETE");
    coverage.put(
        "contractState",
        allContractComplete(results) ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID");
    coverage.put("publicationState", "CANDIDATE_UNREVIEWED");
    coverage.put("unreviewed", true);
    return coverage;
  }

  static boolean allContractComplete(OntologyRoundResultSet results) {
    Objects.requireNonNull(results, "results");
    return results.outcomes().stream().allMatch(OntologyJobOutcome::contractComplete);
  }

  public static void validateSingles(
      OntologyTaskManifest manifest, OntologyRoundResultSet results) {
    Objects.requireNonNull(manifest, "manifest");
    Objects.requireNonNull(results, "results");
    if (!sourceKeyForManifestIsUsable(manifest.sourceKey())) {
      throw invalid();
    }
    Set<String> taskRefs = new LinkedHashSet<>();
    Set<String> entryIds = new LinkedHashSet<>();
    for (OntologyTaskManifest.SingletonTask task : manifest.singletons()) {
      if (task == null
          || blank(task.taskRef())
          || blank(task.entryId())
          || !taskRefs.add(task.taskRef())
          || !entryIds.add(task.entryId())) {
        throw invalid();
      }
    }
    if (!results.executionComplete() || results.outcomes().size() > taskRefs.size()) {
      throw invalid();
    }
    Set<String> outcomeRefs = new LinkedHashSet<>();
    for (OntologyJobOutcome outcome : results.outcomes()) {
      if (outcome == null
          || outcome.status() == OntologyJobOutcome.Status.UNCERTAIN_STARTED
          || !outcomeRefs.add(outcome.taskRef())
          || !taskRefs.contains(outcome.taskRef())) {
        throw invalid();
      }
      rejectPrivateCapture(outcome.toJson());
    }
    if (!taskRefs.containsAll(outcomeRefs)) {
      throw invalid();
    }
  }

  static ObjectNode standaloneDocument(
      VerifiedCanonicalPayload payload,
      String fileName,
      String artifactType,
      String schemaVersion) {
    return validatedStandaloneDocument(payload, fileName, artifactType, schemaVersion).deepCopy();
  }

  /** Reopens the closed use-manifest without retaining a defensive whole-document copy. */
  static UseTaskManifest useManifest(VerifiedCanonicalPayload payload) {
    ObjectNode document =
        validatedStandaloneDocument(payload, MANIFEST_FILE, MANIFEST_TYPE, USE_MANIFEST_SCHEMA);
    document.remove("artifactType");
    document.remove("artifactId");
    return UseTaskManifest.reopen(document);
  }

  static UseTaskManifest scopedUseManifest(VerifiedCanonicalPayload payload) {
    if (OntologyUsePublicationContract.isSharedManifestSchema(payload.descriptor().schemaVersion())) {
      SharedUseCarrier parsed = verifiedSharedUseCarrier(payload, MANIFEST_FILE, MANIFEST_TYPE,
          payload.descriptor().schemaVersion());
      if (!fieldNames(parsed.header()).equals(Set.of("schemaVersion", "nativeManifestSha256"))
          || !parsed.manifest().canonicalSha256().equals(requiredText(parsed.header(), "nativeManifestSha256"))) throw invalid();
      return parsed.manifest();
    }
    String schema = payload.descriptor().schemaVersion();
    if (!OntologyUsePublicationContract.matchesSchema("ontology-use-task-manifest-v2", schema)) throw invalid();
    SharedUseCarrier parsed = verifiedUseCarrier(payload, MANIFEST_FILE, MANIFEST_TYPE, schema, true);
    if (!fieldNames(parsed.header()).equals(Set.of("schemaVersion", "nativeManifestSha256"))
        || !parsed.manifest().canonicalSha256().equals(requiredText(parsed.header(), "nativeManifestSha256"))) throw invalid();
    return parsed.manifest();
  }

  private static ObjectNode validatedStandaloneDocument(
      VerifiedCanonicalPayload payload,
      String fileName,
      String artifactType,
      String schemaVersion) {
    if (!fileName.equals(payload.descriptor().fileName())
        || !artifactType.equals(payload.descriptor().artifactType())
        || !OntologyUsePublicationContract.matchesSchema(schemaVersion, payload.descriptor().schemaVersion())) {
      throw invalid();
    }
    JsonNode parsed =
        usesNativeReadingEnvelope(artifactType, schemaVersion)
            ? parseCanonicalUseManifest(payload.canonicalUtf8())
            : JSON.parseCanonical(payload.canonicalUtf8());
    if (!(parsed instanceof ObjectNode document)
        || !payload.descriptor().schemaVersion().equals(requiredText(document, "schemaVersion"))
        || !artifactType.equals(requiredText(document, "artifactType"))
        || !payload
            .descriptor()
            .artifactId()
            .value()
            .equals(requiredText(document, "artifactId"))) {
      throw invalid();
    }
    return document;
  }

  /** Strictly parses the closed use-manifest and proves its original bytes via the fragment writer. */
  private static JsonNode parseCanonicalUseManifest(ImmutableBytes canonicalUtf8) {
    JsonNode parsed = JSON.parseStrictJson(canonicalUtf8);
    if (!(parsed instanceof ObjectNode document)) {
      throw invalid();
    }
    byte[] raw = canonicalUtf8.copyToByteArray();
    CanonicalByteComparisonOutputStream output = new CanonicalByteComparisonOutputStream(raw);
    try {
      writeUseManifestEnvelope(output, envelopeFields(document));
      output.requireComplete();
    } catch (IOException impossible) {
      throw new IllegalStateException("cannot compare use-manifest canonical bytes", impossible);
    }
    return parsed;
  }

  static void requireCoverageShape(ObjectNode value) {
    if (!fieldNames(value).equals(COVERAGE_FIELDS)
        || !COVERAGE_SCHEMA.equals(requiredText(value, "schemaVersion"))
        || !COVERAGE_TYPE.equals(requiredText(value, "artifactType"))
        || !METADATA_SCHEMA.equals(requiredText(value, "metadataSchemaVersion"))
        || !(value.get("evidencePublication") instanceof ObjectNode)
        || !(value.get("sourceBasis") instanceof ObjectNode)
        || !(value.get("controls") instanceof ObjectNode)
        || !(value.get("counts") instanceof ObjectNode)
        || !(value.get("selectedScope") instanceof ObjectNode)
        || !value.path("executionComplete").isBoolean()
        || !value.path("unreviewed").isBoolean()) {
      throw invalid();
    }
  }

  static void requireStepIdentity(Object value, int expectedStep, String requiredText) {
    if (value instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address) {
      if (address.analysisStepKey()
              != org.sourceanalysis.app.artifact.AnalysisStepKey.FLOW_INTERPRETATION
          || address.moduleNumber() != expectedStep
          || !address.moduleKey().equals(requiredText)) throw invalid();
    } else if (value
        instanceof org.sourceanalysis.app.artifact.AnalysisStepPublicationReference reference) {
      if (reference.address().analysisStepKey().order() != expectedStep
          || !reference.address().analysisStepKey().name().equals(requiredText)) throw invalid();
    } else throw invalid();
  }

  static CanonicalJsonCodec json() {
    return JSON;
  }

  private static CanonicalArtifactPolicy standalonePolicy(
      CanonicalModuleArtifactStore store, String type, String schema) {
    CanonicalArtifactPolicy policy =
        store.resolveArtifactPolicy(new ArtifactPolicyKey(type, schema));
    if (policy == null
        || policy.mediaType() != CanonicalMediaType.APPLICATION_JSON
        || policy.envelopeKind() != CanonicalEnvelopeKind.STANDALONE_JSON) {
      throw invalid();
    }
    return policy;
  }

  private static CanonicalArtifactPolicy jsonlPolicy(
      CanonicalModuleArtifactStore store, String type, String schema) {
    CanonicalArtifactPolicy policy =
        store.resolveArtifactPolicy(new ArtifactPolicyKey(type, schema));
    if (policy == null
        || policy.mediaType() != CanonicalMediaType.APPLICATION_X_NDJSON
        || policy.envelopeKind() != CanonicalEnvelopeKind.CANONICAL_JSONL) {
      throw invalid();
    }
    return policy;
  }

  private static ObjectNode singleCounts(
      OntologyTaskManifest manifest, OntologyRoundResultSet results) {
    ObjectNode counts = JsonNodeFactory.instance.objectNode();
    counts.put("planned", manifest.singletons().size());
    counts.put("outcomes", results.outcomes().size());
    counts.put(
        "contractComplete",
        results.outcomes().stream().filter(OntologyJobOutcome::contractComplete).count());
    counts.put(
        "contractIncomplete",
        results.outcomes().stream().filter(value -> !value.contractComplete()).count());
    counts.put(
        "succeeded",
        results.outcomes().stream()
            .filter(value -> value.status() == OntologyJobOutcome.Status.SUCCEEDED)
            .count());
    counts.put(
        "reused",
        results.outcomes().stream()
            .filter(value -> value.status() == OntologyJobOutcome.Status.REUSED)
            .count());
    counts.put(
        "failed", results.outcomes().stream().filter(value -> !value.contractComplete()).count());
    return counts;
  }

  private static String framedSha256(String domain, String schema, String type, byte[] payload) {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    bytes.writeBytes(frame(domain.getBytes(StandardCharsets.UTF_8)));
    bytes.writeBytes(frame(schema.getBytes(StandardCharsets.UTF_8)));
    bytes.writeBytes(frame(type.getBytes(StandardCharsets.UTF_8)));
    bytes.writeBytes(frame(payload));
    return sha256Hex(bytes.toByteArray());
  }

  /** Same length-framed identity, without copying the already immutable complete payload. */
  private static String framedSha256(String domain, String schema, String type, ImmutableBytes payload) {
    MessageDigest digest = sha256Digest();
    try {
      OutputStream output = new DigestOutputStream(OutputStream.nullOutputStream(), digest);
      writeFrame(output, domain.getBytes(StandardCharsets.UTF_8));
      writeFrame(output, schema.getBytes(StandardCharsets.UTF_8));
      writeFrame(output, type.getBytes(StandardCharsets.UTF_8));
      writeLength(output, payload.size());
      try (InputStream input = payload.openStream()) {
        input.transferTo(output);
      }
    } catch (IOException impossible) {
      throw new IllegalStateException("cannot calculate canonical ontology JSONL identity", impossible);
    }
    return java.util.HexFormat.of().formatHex(digest.digest());
  }

  private static byte[] frame(byte[] value) {
    return ByteBuffer.allocate(Long.BYTES + value.length)
        .order(ByteOrder.BIG_ENDIAN)
        .putLong(value.length)
        .put(value)
        .array();
  }

  private static MessageDigest sha256Digest() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  private record EnvelopeField(
      String name, JsonNode value, byte[] utf8Name, ImmutableBytes canonicalName) {}

  private static final class CountingOutputStream extends OutputStream {
    private long size;

    @Override
    public void write(int value) {
      add(1);
    }

    @Override
    public void write(byte[] value, int offset, int length) {
      Objects.checkFromIndexSize(offset, length, value.length);
      add(length);
    }

    long size() {
      return size;
    }

    private void add(long length) {
      try {
        size = Math.addExact(size, length);
      } catch (ArithmeticException overflow) {
        throw invalid();
      }
    }
  }

  private static final class ExactOutputStream extends OutputStream {
    private final byte[] bytes;
    private int position;

    ExactOutputStream(int size) {
      this.bytes = new byte[size];
    }

    @Override
    public void write(int value) {
      requireCapacity(1);
      bytes[position++] = (byte) value;
    }

    @Override
    public void write(byte[] value, int offset, int length) {
      Objects.checkFromIndexSize(offset, length, value.length);
      requireCapacity(length);
      System.arraycopy(value, offset, bytes, position, length);
      position += length;
    }

    ImmutableBytes immutableBytes() {
      if (position != bytes.length) {
        throw new IllegalStateException("use-manifest envelope size changed during encoding");
      }
      return ImmutableBytes.copyOf(bytes);
    }

    private void requireCapacity(int length) {
      if (length > bytes.length - position) {
        throw new IllegalStateException("use-manifest envelope size changed during encoding");
      }
    }
  }

  private static final class CanonicalByteComparisonOutputStream extends OutputStream {
    private final byte[] expected;
    private int position;

    CanonicalByteComparisonOutputStream(byte[] expected) {
      this.expected = expected;
    }

    @Override
    public void write(int value) {
      requireMatch((byte) value);
    }

    @Override
    public void write(byte[] value, int offset, int length) {
      Objects.checkFromIndexSize(offset, length, value.length);
      if (length > expected.length - position) {
        throw invalid();
      }
      for (int index = 0; index < length; index++) {
        if (expected[position + index] != value[offset + index]) {
          throw invalid();
        }
      }
      position += length;
    }

    void requireComplete() {
      if (position != expected.length) {
        throw invalid();
      }
    }

    private void requireMatch(byte value) {
      if (position >= expected.length || expected[position] != value) {
        throw invalid();
      }
      position++;
    }
  }

  private static boolean containsText(JsonNode node, String expected) {
    if (node.isTextual() && expected.equals(node.textValue())) {
      return true;
    }
    if (node.isContainerNode()) {
      var values = node.elements();
      while (values.hasNext()) {
        if (containsText(values.next(), expected)) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean containsStep(JsonNode node, int expected) {
    if (node.isObject()) {
      var fields = node.fields();
      while (fields.hasNext()) {
        var field = fields.next();
        String name = field.getKey().toLowerCase(java.util.Locale.ROOT);
        JsonNode value = field.getValue();
        if (name.contains("step")
            && ((value.isIntegralNumber() && value.intValue() == expected)
                || (value.isTextual() && Integer.toString(expected).equals(value.textValue())))) {
          return true;
        }
        if (containsStep(value, expected)) {
          return true;
        }
      }
    } else if (node.isArray()) {
      for (JsonNode value : node) {
        if (containsStep(value, expected)) {
          return true;
        }
      }
    }
    return false;
  }

  private static void rejectPrivateCapture(JsonNode node) {
    if (node.isObject()) {
      var fields = node.fields();
      while (fields.hasNext()) {
        var field = fields.next();
        String key = field.getKey().toLowerCase(java.util.Locale.ROOT);
        if (key.contains("rawcaptureprivate")
            || key.contains("captureprivatefile")
            || key.contains("localpath")) {
          throw invalid();
        }
        rejectPrivateCapture(field.getValue());
      }
    } else if (node.isArray()) {
      for (JsonNode value : node) {
        rejectPrivateCapture(value);
      }
    }
  }

  private static boolean sourceKeyForManifestIsUsable(String value) {
    return !blank(value);
  }

  private static String requiredText(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isTextual() || blank(node.textValue())) {
      throw invalid();
    }
    return node.textValue();
  }

  private static ObjectNode metadataRequiredObject(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!(node instanceof ObjectNode object)) throw invalid();
    return object;
  }

  private static <T> T metadataIdentifier(
      ObjectNode value, java.util.function.Function<String, T> parser) {
    requireMetadataFields(value, Set.of("value"));
    try {
      return parser.apply(requiredText(value, "value"));
    } catch (IllegalArgumentException invalid) {
      throw invalid();
    }
  }

  private static void requireMetadataFields(ObjectNode value, Set<String> expected) {
    if (!fieldNames(value).equals(expected)) throw invalid();
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> fields = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static boolean blank(String value) {
    return value == null || value.isBlank();
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ontology publication is invalid");
  }
}
