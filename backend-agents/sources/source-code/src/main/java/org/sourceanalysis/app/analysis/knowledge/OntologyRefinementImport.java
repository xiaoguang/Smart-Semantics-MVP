package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/**
 * Physical-file boundary for one immutable private-v2 refinement receipt.
 *
 * <p>The existing {@link OntologyRefinementInput.ImportReceipt} remains responsible for the closed
 * receipt wire and its typed scope/source-basis checks. This class proves the finite set of files
 * named by that wire before the typed import receives it. It intentionally does not discover paths
 * from payloads, reconstruct missing answers, or accept a caller-provided raw-artifact list.
 */
public final class OntologyRefinementImport {
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Path MODULE_DIRECTORY = Path.of("").toAbsolutePath().normalize();
  private static final String PRIVATE_V2 = "PRIVATE_EXPERIMENT_V2";
  private static final String SINGLE_RESPONSE = "SINGLE_RESPONSE";
  private static final String COMPOSITE_REFERENCE = "COMPOSITE_REFERENCE";

  private OntologyRefinementImport() {}

  /**
   * Opens one declared import receipt, proves every selected file reference, and delegates the
   * closed semantic receipt validation to {@link OntologyRefinementInput}.
   */
  public static OntologyRefinementInput load(
      OntologyRefinementInput base, Path receiptFile, String expectedSha256) {
    Objects.requireNonNull(base, "base refinement input");
    Objects.requireNonNull(receiptFile, "private import receipt path");
    requireHash(expectedSha256, "expected receipt SHA-256");

    byte[] receiptBytes = readRegularFile(receiptFile, "private import receipt");
    if (!expectedSha256.equals(sha256(receiptBytes))) {
      throw invalid("private import receipt SHA-256 differs from its declaration");
    }
    ObjectNode receipt =
        object(parseJson(receiptBytes, "private import receipt"), "private import receipt");

    String expectedSourceKey = sourceKeyFor(base);
    ArtifactFiles files = new ArtifactFiles();
    ArrayNode derivedRawArtifacts = JsonNodeFactory.instance.arrayNode();
    Set<String> rawIdentities = new HashSet<>();
    Map<String, ObjectNode> verifiedSourceMaps = new LinkedHashMap<>();

    ArrayNode items = array(receipt, "items");
    for (JsonNode node : items) {
      ObjectNode item = object(node, "private import item");
      String itemKind = text(item, "itemKind");
      if (SINGLE_RESPONSE.equals(itemKind)) {
        verifySingle(
            item, expectedSourceKey, files, derivedRawArtifacts, rawIdentities, verifiedSourceMaps);
      } else if (COMPOSITE_REFERENCE.equals(itemKind)) {
        verifyCompositeItem(
            receipt,
            item,
            expectedSourceKey,
            files,
            derivedRawArtifacts,
            rawIdentities,
            verifiedSourceMaps);
      } else {
        throw invalid("private import item kind is unsupported");
      }
    }

    // Raw text is a verified diagnostic capture, never trusted from an existing receipt field.
    receipt.remove("rawArtifacts");
    if (!derivedRawArtifacts.isEmpty()) {
      receipt.set("rawArtifacts", derivedRawArtifacts);
    }

    try {
      OntologyRefinementInput imported =
          OntologyRefinementInput.importPrivateV2(
              base, new OntologyRefinementInput.ImportReceipt(receipt));
      return attachVerifiedSourceMaps(imported, verifiedSourceMaps);
    } catch (IllegalArgumentException invalidReceipt) {
      throw invalid("typed private-v2 receipt validation failed", invalidReceipt);
    }
  }

  private static void verifySingle(
      ObjectNode item,
      String expectedSourceKey,
      ArtifactFiles files,
      ArrayNode derivedRawArtifacts,
      Set<String> rawIdentities,
      Map<String, ObjectNode> verifiedSourceMaps) {
    String taskRef = text(item, "taskRef");
    requirePrivateItem(item, taskRef, "single-response");

    VerifiedFile raw = files.required(item, "raw", "single raw response");
    String rawText = strictUtf8(raw.bytes(), "single raw response");
    addRawArtifact(derivedRawArtifacts, rawIdentities, taskRef, rawText, raw.sha256());

    VerifiedFile request = files.required(item, "actualRequest", "single actual request");
    ObjectNode actualRequest =
        object(parseJson(request.bytes(), "single actual request"), "single actual request");
    verifySchema(item, request, actualRequest);

    ObjectNode sourceMapArtifact = object(item.get("sourceMap"), "single source map artifact");
    VerifiedFile sourceMap = files.required(sourceMapArtifact, "single source map");
    retainVerifiedSourceMap(
        verifiedSourceMaps,
        taskRef,
        verifySourceMap(sourceMap, expectedSourceKey, "single source map"));

    ObjectNode identity = object(item.get("sourceIdentity"), "single source identity");
    files.partArtifact(
        object(identity.get("descriptor"), "single source descriptor"),
        true,
        "single source descriptor");
    if (!text(identity, "sourceMapPath").equals(text(sourceMapArtifact, "path"))) {
      throw invalid("single source identity does not retain its source-map artifact path");
    }

    VerifiedFile normalized =
        files.required(item, "normalizedResponse", "single normalized response");
    ObjectNode normalizedPayload =
        object(item.get("normalizedPayload"), "single normalized payload");
    if (!normalizedPayload.equals(
        object(
            parseJson(normalized.bytes(), "single normalized response"),
            "single normalized response"))) {
      throw invalid("single normalized payload differs from its actual normalized response");
    }
  }

  private static void verifyCompositeItem(
      ObjectNode receipt,
      ObjectNode item,
      String expectedSourceKey,
      ArtifactFiles files,
      ArrayNode derivedRawArtifacts,
      Set<String> rawIdentities,
      Map<String, ObjectNode> verifiedSourceMaps) {
    String taskRef = text(item, "taskRef");
    requirePrivateItem(item, taskRef, "composite-reference");
    ObjectNode composite = compositeFor(receipt, taskRef);
    ObjectNode selected =
        object(composite.get("selectedArtifacts"), "composite selected artifacts");

    files.required(
        object(selected.get("receipt"), "composite receipt artifact"),
        "composite receipt artifact");
    files.required(
        object(selected.get("request"), "composite request artifact"),
        "composite request artifact");
    VerifiedFile candidate =
        files.required(
            object(selected.get("candidate"), "composite candidate artifact"),
            "composite candidate artifact");
    ObjectNode sourceMapArtifact =
        object(selected.get("sourceMap"), "composite source-map artifact");
    VerifiedFile sourceMap = files.required(sourceMapArtifact, "composite source map");
    retainVerifiedSourceMap(
        verifiedSourceMaps,
        taskRef,
        verifySourceMap(sourceMap, expectedSourceKey, "composite source map"));
    if (!text(composite, "sourceMapPath").equals(text(sourceMapArtifact, "path"))) {
      throw invalid("composite does not retain its selected source-map artifact path");
    }
    if (item.has("normalizedResponse")
        && !sameArtifact(item.get("normalizedResponse"), selected.get("candidate"))) {
      throw invalid("composite item normalized response differs from selected candidate");
    }
    if (item.has("normalizedPayload")
        && !item.get("normalizedPayload")
            .equals(
                object(
                    parseJson(candidate.bytes(), "composite normalized response"),
                    "composite normalized response"))) {
      throw invalid("composite normalized payload differs from its actual normalized response");
    }

    List<String> selectedPartIds = textArray(item, "partIds");
    if (!selectedPartIds.equals(textArray(composite, "selectedPhysicalPartIds"))) {
      throw invalid("composite item part IDs differ from selected physical part IDs");
    }
    Map<String, ObjectNode> parts = partsFor(receipt, taskRef);
    for (String partId : selectedPartIds) {
      ObjectNode part = parts.get(partId);
      if (part == null) {
        throw invalid("composite selected physical part is missing");
      }
      verifyPart(taskRef, part, files, derivedRawArtifacts, rawIdentities);
    }
  }

  private static void verifyPart(
      String taskRef,
      ObjectNode part,
      ArtifactFiles files,
      ArrayNode derivedRawArtifacts,
      Set<String> rawIdentities) {
    String state = text(part, "state");
    boolean complete = booleanValue(part, "completeAnswer");
    boolean schemaValid = booleanValue(part, "rawSchemaValid");
    JsonNode rawArtifact = part.get("rawResponseArtifact");
    JsonNode requestArtifact = part.get("parentAnswerIdentity");
    JsonNode candidateArtifact = part.get("candidateArtifact");

    if (complete
        && schemaValid
        && (nullable(rawArtifact) || nullable(requestArtifact) || nullable(candidateArtifact))) {
      throw invalid("complete physical part lacks a declared artifact");
    }
    if (nullable(rawArtifact)) {
      // MISSING_SOURCE/FAILED entries remain physical receipt state and deliberately gain no raw.
      return;
    }
    VerifiedFile raw =
        files.partArtifact(
            object(rawArtifact, "physical raw response"), true, "physical raw response");
    String rawText = strictUtf8(raw.bytes(), "physical raw response");
    addRawArtifact(derivedRawArtifacts, rawIdentities, taskRef, rawText, raw.sha256());
    if (nullable(requestArtifact) || nullable(candidateArtifact)) {
      throw invalid(
          "available physical raw response has incomplete companion artifact declarations");
    }
    files.partArtifact(
        object(requestArtifact, "physical actual request"), false, "physical actual request");
    files.partArtifact(
        object(candidateArtifact, "physical candidate"), false, "physical candidate");
    if (!"SUCCEEDED".equals(state) && complete) {
      throw invalid("non-succeeded physical part claims a complete answer");
    }
  }

  private static void verifySchema(
      ObjectNode item, VerifiedFile request, ObjectNode actualRequest) {
    ObjectNode schema = object(item.get("schema"), "single schema artifact");
    if (!text(schema, "path").equals(request.declaredPath())) {
      throw invalid("schema artifact does not remain in its actual request file");
    }
    requireExists(schema, "single schema artifact");
    String pointer = text(schema, "jsonPointer");
    if (!"/schema".equals(pointer)) {
      throw invalid("schema artifact pointer is unsupported");
    }
    JsonNode value = actualRequest.at(pointer);
    if (value.isMissingNode() || value.isNull()) {
      throw invalid("actual request does not contain its declared schema pointer");
    }
    byte[] canonical = CANONICAL.encodeCanonical(value).copyToByteArray();
    if (bytes(schema, "single schema artifact") != canonical.length
        || !text(schema, "sha256").equals(sha256(canonical))) {
      throw invalid("actual request schema differs from its declaration");
    }
  }

  private static ObjectNode verifySourceMap(
      VerifiedFile sourceMap, String expectedSourceKey, String label) {
    ObjectNode source = object(parseJson(sourceMap.bytes(), label), label);
    if (!expectedSourceKey.equals(text(source, "sourceKey"))) {
      throw invalid(label + " source key differs from the frozen input basis");
    }
    return source;
  }

  private static void retainVerifiedSourceMap(
      Map<String, ObjectNode> verifiedSourceMaps, String taskRef, ObjectNode sourceMap) {
    if (verifiedSourceMaps.putIfAbsent(taskRef, sourceMap.deepCopy()) != null) {
      throw invalid("private import duplicates a selected source map task");
    }
  }

  private static OntologyRefinementInput attachVerifiedSourceMaps(
      OntologyRefinementInput imported, Map<String, ObjectNode> verifiedSourceMaps) {
    ObjectNode wire = imported.toJson();
    ArrayNode sourceMaps = array(wire, "sourceMaps");
    Map<String, String> refsByTask = new LinkedHashMap<>();
    for (Map.Entry<String, ObjectNode> entry : verifiedSourceMaps.entrySet()) {
      String reference = "private-source-map:" + entry.getKey();
      sourceMaps.addObject().put("ref", reference).set("value", entry.getValue().deepCopy());
      refsByTask.put(entry.getKey(), reference);
    }
    for (JsonNode node : array(wire, "records")) {
      ObjectNode record = object(node, "imported refinement record");
      if (!PRIVATE_V2.equals(text(record, "sourceKind"))) {
        continue;
      }
      String reference = refsByTask.get(text(record, "taskRef"));
      if (reference == null) {
        continue;
      }
      ArrayNode recordRefs = array(record, "sourceMapRefs");
      if (!recordRefs.isEmpty()) {
        throw invalid("private import record already has source map references");
      }
      recordRefs.add(reference);
    }
    return OntologyRefinementInput.reopen(wire);
  }

  private static String sourceKeyFor(OntologyRefinementInput base) {
    try {
      return OntologyPublicationSupport.sourceKeyFor(
          OntologyRuntimeCodec.decodeSelectedSourceBasis(base.sourceBasis()));
    } catch (IllegalArgumentException publicRuntimeWire) {
      try {
        SelectedSourceBasis basis =
            OntologyPublicationSupport.metadataValue(base.sourceBasis(), SelectedSourceBasis.class);
        return OntologyPublicationSupport.sourceKeyFor(basis);
      } catch (IllegalArgumentException metadataWire) {
        throw invalid(
            "base refinement input does not contain a supported frozen source basis", metadataWire);
      }
    }
  }

  private static ObjectNode compositeFor(ObjectNode receipt, String taskRef) {
    ObjectNode result = null;
    for (JsonNode node : array(receipt, "composites")) {
      ObjectNode composite = object(node, "private composite");
      if (taskRef.equals(text(composite, "taskRef"))) {
        if (result != null) throw invalid("private receipt duplicates a composite task");
        result = composite;
      }
    }
    if (result == null) throw invalid("composite item has no declared physical receipt");
    return result;
  }

  private static Map<String, ObjectNode> partsFor(ObjectNode receipt, String taskRef) {
    Map<String, ObjectNode> parts = new HashMap<>();
    for (JsonNode node : array(receipt, "parts")) {
      ObjectNode part = object(node, "private physical part");
      if (!taskRef.equals(text(part, "logicalTaskRef"))) continue;
      String partId = text(part, "partId");
      if (parts.putIfAbsent(partId, part) != null) {
        throw invalid("private receipt duplicates a physical part ID for one composite");
      }
    }
    return parts;
  }

  private static void requirePrivateItem(ObjectNode item, String taskRef, String label) {
    if (taskRef.isBlank() || !PRIVATE_V2.equals(text(item, "sourceKind"))) {
      throw invalid(label + " item identity is invalid");
    }
  }

  private static boolean sameArtifact(JsonNode first, JsonNode second) {
    if (!(first instanceof ObjectNode left) || !(second instanceof ObjectNode right)) return false;
    return text(left, "path").equals(text(right, "path"))
        && bytes(left, "artifact") == bytes(right, "artifact")
        && text(left, "sha256").equals(text(right, "sha256"));
  }

  private static void addRawArtifact(
      ArrayNode rawArtifacts,
      Set<String> identities,
      String taskRef,
      String rawText,
      String rawSha256) {
    String diagnostic = "PRIVATE_RAW_ARTIFACT:" + rawSha256;
    if (!identities.add(taskRef + "\u0000" + diagnostic)) return;
    ObjectNode raw = rawArtifacts.addObject();
    raw.put("taskRef", taskRef);
    raw.put("rawBytes", rawText);
    raw.put("diagnostic", diagnostic);
  }

  private static ObjectNode object(JsonNode value, String label) {
    if (!(value instanceof ObjectNode object)) throw invalid(label + " must be an object");
    return object;
  }

  private static ArrayNode array(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ArrayNode array)) throw invalid(field + " must be an array");
    return array;
  }

  private static String text(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw invalid(field + " must be nonblank text");
    }
    return value.textValue();
  }

  private static List<String> textArray(ObjectNode parent, String field) {
    ArrayNode values = array(parent, field);
    List<String> result = new ArrayList<>();
    Set<String> unique = new HashSet<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || value.textValue().isBlank() || !unique.add(value.textValue())) {
        throw invalid(field + " must contain distinct nonblank text values");
      }
      result.add(value.textValue());
    }
    return List.copyOf(result);
  }

  private static boolean booleanValue(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isBoolean()) throw invalid(field + " must be boolean");
    return value.booleanValue();
  }

  private static boolean nullable(JsonNode value) {
    return value == null || value.isNull();
  }

  private static void requireExists(ObjectNode artifact, String label) {
    JsonNode exists = artifact.get("exists");
    if (exists == null || !exists.isBoolean() || !exists.booleanValue()) {
      throw invalid(label + " is not declared present");
    }
  }

  private static long bytes(ObjectNode artifact, String label) {
    JsonNode value = artifact.get("bytes");
    if (value == null || !value.isIntegralNumber() || value.longValue() <= 0) {
      throw invalid(label + " byte declaration is invalid");
    }
    return value.longValue();
  }

  static JsonNode parseJson(byte[] bytes, String label) {
    try {
      return CANONICAL.parseStrictJson(ImmutableBytes.copyOf(bytes));
    } catch (IllegalArgumentException malformed) {
      throw invalid(label + " is not strict UTF-8 JSON", malformed);
    }
  }

  private static String strictUtf8(byte[] bytes, String label) {
    try {
      return StandardCharsets.UTF_8
          .newDecoder()
          .onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT)
          .decode(ByteBuffer.wrap(bytes))
          .toString();
    } catch (CharacterCodingException malformed) {
      throw invalid(label + " is not strict UTF-8", malformed);
    }
  }

  static byte[] readRegularFile(Path path, String label) {
    try {
      if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(path)) {
        throw invalid(label + " is absent or not a regular file");
      }
      return Files.readAllBytes(path);
    } catch (java.io.IOException | SecurityException unavailable) {
      throw invalid(label + " cannot be read", unavailable);
    }
  }

  static Path metadataPath(String declared, String label) {
    Path candidate = Path.of(declared);
    if (candidate.isAbsolute()) {
      throw invalid(label + " must be module-relative");
    }
    Path resolved = MODULE_DIRECTORY.resolve(candidate).normalize();
    if (!resolved.startsWith(MODULE_DIRECTORY)) {
      throw invalid(label + " escapes the module directory");
    }
    return resolved;
  }

  private static void requireHash(String value, String label) {
    if (value == null || !value.matches("[0-9a-f]{64}")) {
      throw invalid(label + " is invalid");
    }
  }

  static String sha256(byte[] bytes) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  private static IllegalArgumentException invalid(String message) {
    return new IllegalArgumentException(
        "ontology refinement private import is invalid: " + message);
  }

  private static IllegalArgumentException invalid(String message, Throwable cause) {
    return new IllegalArgumentException(
        "ontology refinement private import is invalid: " + message, cause);
  }

  /** Per-load immutable file cache; it never outlives the import call. */
  private static final class ArtifactFiles {
    private final Map<Path, VerifiedFile> verified = new HashMap<>();

    private VerifiedFile required(ObjectNode parent, String field, String label) {
      return required(object(parent.get(field), label + " artifact"), label);
    }

    private VerifiedFile required(ObjectNode artifact, String label) {
      requireExists(artifact, label);
      String declaredPath = text(artifact, "path");
      long declaredBytes = bytes(artifact, label);
      String declaredSha256 = text(artifact, "sha256");
      requireHash(declaredSha256, label + " SHA-256");
      VerifiedFile file = file(declaredPath, label);
      if (file.bytes().length != declaredBytes || !declaredSha256.equals(file.sha256())) {
        throw invalid(label + " bytes or SHA-256 differ from its declaration");
      }
      return file;
    }

    private VerifiedFile partArtifact(ObjectNode artifact, boolean byteCount, String label) {
      String declaredPath = text(artifact, "path");
      String declaredSha256 = text(artifact, "sha256");
      requireHash(declaredSha256, label + " SHA-256");
      VerifiedFile file = file(declaredPath, label);
      if (byteCount && file.bytes().length != bytes(artifact, label)) {
        throw invalid(label + " byte count differs from its declaration");
      }
      if (!declaredSha256.equals(file.sha256())) {
        throw invalid(label + " SHA-256 differs from its declaration");
      }
      return file;
    }

    private VerifiedFile file(String declaredPath, String label) {
      Path path = metadataPath(declaredPath, label).toAbsolutePath().normalize();
      return verified.computeIfAbsent(
          path,
          resolved -> {
            byte[] bytes = readRegularFile(resolved, label);
            return new VerifiedFile(declaredPath, bytes, sha256(bytes));
          });
    }
  }

  private record VerifiedFile(String declaredPath, byte[] bytes, String sha256) {}
}
