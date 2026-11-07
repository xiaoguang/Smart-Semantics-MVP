package org.sourceanalysis.app.analysis.material;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.code.EntrySeed;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.code.publish.JavaCodeIndex;
import org.sourceanalysis.app.analysis.discovery.ApplicationDiscoveryReference;
import org.sourceanalysis.app.analysis.discovery.HttpEntryKind;
import org.sourceanalysis.app.analysis.discovery.HttpEntryPoint;
import org.sourceanalysis.app.analysis.discovery.HttpMethodCondition;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendHttpIndex;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendHttpRequestRecord;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendSourceUnits;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendWrapperCall;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.evidence.SourceExcerptV1;
import org.sourceanalysis.app.evidence.SourceLocatorV1;

/** Projects saved request identities onto verified R0 text without reading or parsing files. */
public final class EntryEvidenceSavedInputs {
  private EntryEvidenceSavedInputs() {}

  /**
   * Produces one full-file context per saved page identity. Failures retain the affected request
   * IDs so callers can fail only related entry tasks; no failed request is represented by an empty
   * successful context. This projection does not establish a runtime relationship. The caller must
   * verify that the frontend publication and text set have the same R0 basis.
   */
  public static PageProjection projectPages(
      FrontendHttpIndex frontend, VerifiedSourceTextSet verifiedTexts) {
    Objects.requireNonNull(frontend, "frontend index");
    Objects.requireNonNull(verifiedTexts, "verified source texts");
    if (frontend.status() == FrontendHttpIndex.Status.DISABLED && !frontend.requests().isEmpty()) {
      throw new IllegalArgumentException("disabled frontend index has saved requests");
    }
    Map<String, List<VerifiedSourceTextDocument>> documents = new HashMap<>();
    for (VerifiedSourceTextDocument document : verifiedTexts.documents()) {
      documents.computeIfAbsent(document.path(), ignored -> new ArrayList<>()).add(document);
    }
    Map<PageKey, List<FrontendHttpRequestRecord>> groups = new LinkedHashMap<>();
    Set<String> requestIds = new HashSet<>();
    List<PageFailure> failures = new ArrayList<>();
    for (FrontendHttpRequestRecord request : frontend.requests()) {
      if (request.requestId() == null
          || request.requestId().isBlank()
          || !requestIds.add(request.requestId())) {
        throw new IllegalArgumentException("frontend requestId is missing or duplicated");
      }
      try {
        PageKey key =
            new PageKey(request.pagePath(), request.sourceSha256(), request.instanceKey());
        groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(request);
      } catch (IllegalArgumentException invalid) {
        failures.add(new PageFailure(List.of(request.requestId()), invalid.getMessage()));
      }
    }
    List<PageMaterial> pages = new ArrayList<>();
    for (Map.Entry<PageKey, List<FrontendHttpRequestRecord>> group : groups.entrySet()) {
      PageKey key = group.getKey();
      List<String> ids =
          group.getValue().stream().map(FrontendHttpRequestRecord::requestId).sorted().toList();
      try {
        List<VerifiedSourceTextDocument> matching = documents.getOrDefault(key.path(), List.of());
        if (matching.size() != 1) {
          throw new IllegalArgumentException("pagePath has no unique verified R0 document");
        }
        VerifiedSourceTextDocument document = matching.get(0);
        if (!document.sha256().value().equals(key.sha256())) {
          throw new IllegalArgumentException("sourceSha256 differs from verified R0 document");
        }
        String text = decode(document);
        List<String> validIds = new ArrayList<>();
        for (FrontendHttpRequestRecord request : group.getValue()) {
          SourceRange range = request.callRange();
          if ((long) range.startOffsetUtf16() + range.lengthUtf16() > text.length()) {
            failures.add(
                new PageFailure(
                    List.of(request.requestId()), "callRange exceeds verified page UTF-16 text"));
          } else {
            validIds.add(request.requestId());
          }
        }
        if (validIds.isEmpty()) {
          continue;
        }
        validIds.sort(String::compareTo);
        SourceRange fullRange = new SourceRange(0, text.length(), 1, lastLine(text));
        String unitId = identity("entry-evidence-page-unit-v1", key.path(), key.sha256());
        FrontendSourceUnits.Unit unit =
            new FrontendSourceUnits.Unit(
                unitId,
                key.path(),
                key.sha256(),
                fullRange,
                FrontendWrapperCall.SourceUnitKind.FILE_FALLBACK, text);
        PageSourceUnit metadata =
            new PageSourceUnit(
                unitId, key.path(), key.sha256(), fullRange,
                FrontendWrapperCall.SourceUnitKind.FILE_FALLBACK);
        PageContext context =
            new PageContext(
                identity(
                    "entry-evidence-page-context-v1", key.path(), key.sha256(), key.instance()),
                key.path(),
                key.sha256(),
                key.instance(),
                validIds,
                List.of(metadata),
                List.of(),
                List.of(),
                List.of());
        pages.add(new PageMaterial(context, unit));
      } catch (IllegalArgumentException invalid) {
        failures.add(new PageFailure(ids, invalid.getMessage()));
      }
    }
    pages.sort(Comparator.comparing(value -> value.context().contextId()));
    failures.sort(Comparator.comparing(value -> value.requestIds().get(0)));
    return new PageProjection(pages, failures);
  }

  /**
   * Reopens the saved Step02 entries and verifies their physical evidence against reopened R0 text.
   * The R0 publication is reopened only for receipt and descriptor identity, never for source text.
   * Any invalid or ambiguous entry fails the entire read.
   */
  public static List<HttpEntryPoint> reopenHttpEntries(
      CanonicalAnalysisStepArtifactStore steps,
      CanonicalAnalysisStepArtifactStore sourceSteps,
      ApplicationDiscoveryReference discovery,
      VerifiedSourceInventoryReference inventory,
      ArtifactControls expectedControls,
      VerifiedSourceTextSet verifiedTexts,
      JavaCodeIndex codeIndex) {
    Objects.requireNonNull(steps, "analysis step artifact store");
    Objects.requireNonNull(sourceSteps, "source analysis step artifact store");
    Objects.requireNonNull(discovery, "application discovery reference");
    Objects.requireNonNull(inventory, "verified source inventory reference");
    Objects.requireNonNull(expectedControls, "expected Step02 controls");
    Objects.requireNonNull(verifiedTexts, "verified source texts");
    Objects.requireNonNull(codeIndex, "Java code index");
    AnalysisStepPublicationReference discoveryRef = discovery.publication();
    AnalysisStepPublicationReference inventoryRef = inventory.publication();
    if (discoveryRef.address().analysisStepKey() != AnalysisStepKey.APPLICATION_DISCOVERY
        || inventoryRef.address().analysisStepKey() != AnalysisStepKey.VERIFIED_SOURCE_INVENTORY) {
      throw invalidHttpEntries();
    }
    ReopenedAnalysisStepPublication step = steps.reopen(discoveryRef);
    requirePublication(step, discoveryRef);
    if (!step.receipt().controls().equals(expectedControls)
        || !step.receipt().upstreamAnalysisStepReferences().equals(List.of(inventoryRef))) {
      throw invalidHttpEntries();
    }
    ReopenedAnalysisStepPublication source = sourceSteps.reopen(inventoryRef);
    requirePublication(source, inventoryRef);
    if (!source.receipt().controls().equals(verifiedTexts.controls())
        || !hasReference(
            source, "SOURCE_PREPARATION_INVENTORY", verifiedTexts.sourceInventoryRef())
        || !hasReference(source, "SOURCE_PREPARATION_RESULT", verifiedTexts.verifiedSnapshotRef())
        || !verifiedTexts.snapshotId().equals(codeIndex.snapshotId())
        || !verifiedTexts.verifiedSnapshotRef().equals(codeIndex.snapshotRef())) {
      throw invalidHttpEntries();
    }
    List<VerifiedCanonicalPayload> matches =
        step.semanticPayloads().stream()
            .filter(value -> "entry-points.jsonl".equals(value.descriptor().fileName()))
            .toList();
    if (matches.size() != 1) {
      throw invalidHttpEntries();
    }
    VerifiedCanonicalPayload payload = matches.get(0);
    ArtifactDescriptor descriptor = payload.descriptor();
    if (!"APPLICATION_DISCOVERY_ENTRY_POINTS".equals(descriptor.artifactType())
        || !"application-discovery-entry-points-v3".equals(descriptor.schemaVersion())
        || descriptor.mediaType() != CanonicalMediaType.APPLICATION_X_NDJSON
        || !step.receipt().semanticArtifacts().contains(descriptor)) {
      throw invalidHttpEntries();
    }
    Map<String, EntrySeed> seeds = new HashMap<>();
    for (JavaCodeIndex.EntryCollection entry : codeIndex.entries()) {
      if (seeds.put(entry.seed().entryId(), entry.seed()) != null) {
        throw invalidHttpEntries();
      }
    }
    Map<String, List<VerifiedSourceTextDocument>> documents = new HashMap<>();
    for (VerifiedSourceTextDocument document : verifiedTexts.documents()) {
      documents.computeIfAbsent(document.path(), ignored -> new ArrayList<>()).add(document);
    }
    byte[] bytes = payload.canonicalUtf8().copyToByteArray();
    List<HttpEntryPoint> entries = new ArrayList<>();
    Set<String> ids = new HashSet<>();
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    int start = 0;
    for (int i = 0; i < bytes.length; i++) {
      if (bytes[i] != '\n') {
        continue;
      }
      if (i == start) {
        throw invalidHttpEntries();
      }
      JsonNode parsed =
          json.parseCanonical(ImmutableBytes.copyOf(Arrays.copyOfRange(bytes, start, i)));
      HttpEntryPoint entry = parseHttpEntry(parsed, documents);
      EntrySeed seed = seeds.get(entry.entryId().value());
      if (seed == null
          || !ids.add(entry.entryId().value())
          || !seed.methodKey().equals(entry.methodKey())
          || !seed.methodRange().equals(entry.methodRange())) {
        throw invalidHttpEntries();
      }
      entries.add(entry);
      start = i + 1;
    }
    if (start != bytes.length || !ids.equals(seeds.keySet())) {
      throw invalidHttpEntries();
    }
    entries.sort(Comparator.comparing(entry -> entry.entryId().value()));
    return List.copyOf(entries);
  }

  private static void requirePublication(
      ReopenedAnalysisStepPublication publication, AnalysisStepPublicationReference reference) {
    if (publication == null
        || !reference.equals(publication.reference())
        || !reference.address().equals(publication.receipt().address())
        || !reference.analysisStepReceiptId().equals(publication.receipt().analysisStepReceiptId())
        || !reference
            .analysisStepArtifactRoot()
            .equals(publication.receipt().analysisStepArtifactRoot())) {
      throw invalidHttpEntries();
    }
  }

  private static boolean hasReference(
      ReopenedAnalysisStepPublication publication, String type, ArtifactReference reference) {
    List<ArtifactDescriptor> matching =
        publication.receipt().semanticArtifacts().stream()
            .filter(value -> type.equals(value.artifactType()))
            .toList();
    return matching.size() == 1
        && matching.get(0).artifactId().equals(reference.artifactId())
        && matching.get(0).sha256().equals(reference.sha256());
  }

  private static HttpEntryPoint parseHttpEntry(
      JsonNode value, Map<String, List<VerifiedSourceTextDocument>> documents) {
    ObjectNode row =
        object(
            value,
            Set.of(
                "schemaVersion",
                "entryId",
                "kind",
                "protocol",
                "method",
                "methodCondition",
                "route",
                "routeParts",
                "handlerFqn",
                "methodKey",
                "methodRange",
                "parameterNames",
                "routeSourceExcerpts"));
    if (!"application-discovery-entry-point-v3".equals(requiredText(row, "schemaVersion"))) {
      throw invalidHttpEntries();
    }
    ObjectNode condition = object(row.get("methodCondition"), Set.of("kind", "methods"));
    HttpMethodCondition method =
        new HttpMethodCondition(
            HttpMethodCondition.Kind.valueOf(requiredText(condition, "kind")),
            stringArray(condition.get("methods"), false));
    if (!method.display().equals(requiredText(row, "method"))) {
      throw invalidHttpEntries();
    }
    ObjectNode range =
        object(
            row.get("methodRange"),
            Set.of("startOffsetUtf16", "lengthUtf16", "startLine", "endLine"));
    SourceRange methodRange =
        new SourceRange(
            integer(range, "startOffsetUtf16"),
            integer(range, "lengthUtf16"),
            integer(range, "startLine"),
            integer(range, "endLine"));
    List<SourceExcerptV1> excerpts = new ArrayList<>();
    for (JsonNode item : array(row.get("routeSourceExcerpts"))) {
      excerpts.add(parseExcerpt(item, documents));
    }
    return new HttpEntryPoint(
        ArtifactId.parse(requiredText(row, "entryId")),
        HttpEntryKind.valueOf(requiredText(row, "kind")),
        requiredText(row, "protocol"),
        method,
        requiredText(row, "route"),
        stringArray(row.get("routeParts"), true),
        requiredText(row, "handlerFqn"),
        requiredText(row, "methodKey"),
        methodRange,
        stringArray(row.get("parameterNames"), false),
        excerpts);
  }

  private static SourceExcerptV1 parseExcerpt(
      JsonNode value, Map<String, List<VerifiedSourceTextDocument>> documents) {
    ObjectNode excerpt = object(value, Set.of("locator", "rawUtf8", "rawUtf8Sha256"));
    ObjectNode locator =
        object(
            excerpt.get("locator"),
            Set.of(
                "fileId",
                "path",
                "startByte",
                "endByteExclusive",
                "startLine",
                "startColumn",
                "endLine",
                "endColumn"));
    SourceLocatorV1 location =
        new SourceLocatorV1(
            ArtifactId.parse(requiredText(locator, "fileId")),
            requiredText(locator, "path"),
            longInteger(locator, "startByte"),
            longInteger(locator, "endByteExclusive"),
            integer(locator, "startLine"),
            integer(locator, "startColumn"),
            integer(locator, "endLine"),
            integer(locator, "endColumn"));
    List<VerifiedSourceTextDocument> matches = documents.getOrDefault(location.path(), List.of());
    if (matches.size() != 1 || !matches.get(0).fileId().equals(location.fileId())) {
      throw invalidHttpEntries();
    }
    byte[] source = matches.get(0).rawUtf8().copyToByteArray();
    if (location.endByteExclusive() > source.length) {
      throw invalidHttpEntries();
    }
    byte[] raw = text(excerpt, "rawUtf8").getBytes(StandardCharsets.UTF_8);
    int from = Math.toIntExact(location.startByte());
    int to = Math.toIntExact(location.endByteExclusive());
    if (!Arrays.equals(raw, Arrays.copyOfRange(source, from, to))) {
      throw invalidHttpEntries();
    }
    return new SourceExcerptV1(
        location,
        ImmutableBytes.copyOf(raw),
        Sha256Digest.parse(requiredText(excerpt, "rawUtf8Sha256")));
  }

  private static ObjectNode object(JsonNode node, Set<String> fields) {
    if (!(node instanceof ObjectNode value)) {
      throw invalidHttpEntries();
    }
    Set<String> actual = new HashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(fields)) {
      throw invalidHttpEntries();
    }
    return value;
  }

  private static ArrayNode array(JsonNode node) {
    if (!(node instanceof ArrayNode value)) {
      throw invalidHttpEntries();
    }
    return value;
  }

  private static List<String> stringArray(JsonNode node, boolean allowEmpty) {
    List<String> values = new ArrayList<>();
    for (JsonNode item : array(node)) {
      if (!item.isTextual() || (!allowEmpty && item.textValue().isBlank())) {
        throw invalidHttpEntries();
      }
      values.add(item.textValue());
    }
    return List.copyOf(values);
  }

  private static String text(ObjectNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || !value.isTextual()) {
      throw invalidHttpEntries();
    }
    return value.textValue();
  }

  private static String requiredText(ObjectNode node, String field) {
    String value = text(node, field);
    if (value.isBlank()) {
      throw invalidHttpEntries();
    }
    return value;
  }

  private static long longInteger(ObjectNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || !value.isIntegralNumber() || !value.canConvertToLong()) {
      throw invalidHttpEntries();
    }
    return value.longValue();
  }

  private static int integer(ObjectNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
      throw invalidHttpEntries();
    }
    return value.intValue();
  }

  private static IllegalArgumentException invalidHttpEntries() {
    return new IllegalArgumentException("ENTRY_EVIDENCE_HTTP_ENTRIES_INVALID");
  }

  static String decode(VerifiedSourceTextDocument document) {
    try {
      return StandardCharsets.UTF_8.newDecoder()
          .onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT)
          .decode(ByteBuffer.wrap(document.rawUtf8().copyToByteArray()))
          .toString();
    } catch (CharacterCodingException invalid) {
      throw new IllegalArgumentException("verified page rawUtf8 is invalid UTF-8", invalid);
    }
  }

  private static int lastLine(String text) {
    int line = 1;
    for (int i = 0; i < text.length(); i++) {
      if (text.charAt(i) == '\n'
          || (text.charAt(i) == '\r'
              && (i + 1 == text.length() || text.charAt(i + 1) != '\n'))) {
        line++;
      }
    }
    return line;
  }

  private static String identity(String... values) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      for (String value : values) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        digest.update(ByteBuffer.allocate(Long.BYTES).putLong(bytes.length).array());
        digest.update(bytes);
      }
      return HexFormat.of().formatHex(digest.digest());
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 unavailable", impossible);
    }
  }

  private record PageKey(String path, String sha256, String instance) {
    private PageKey {
      if (path == null
          || path.isBlank()
          || sha256 == null
          || !sha256.matches("[0-9a-f]{64}")
          || instance == null
          || instance.isBlank()) {
        throw new IllegalArgumentException("saved pagePath/sourceSha256/instanceKey is invalid");
      }
    }
  }

  public record PageProjection(List<PageMaterial> pages, List<PageFailure> failures) {
    public PageProjection {
      pages = List.copyOf(pages);
      failures = List.copyOf(failures);
    }
  }

  public record PageMaterial(PageContext context, FrontendSourceUnits.Unit unit) {}

  public record PageFailure(List<String> requestIds, String reason) {
    public PageFailure {
      requestIds = List.copyOf(requestIds);
    }
  }

  public record PageSourceUnit(
      String unitRef,
      String sourcePath,
      String sourceSha256,
      SourceRange sourceUnitRange,
      FrontendWrapperCall.SourceUnitKind sourceUnitKind) {}

  /** Empty observation, condition and limitation arrays represent unavailable saved facts. */
  public record PageContext(
      String contextId,
      String pagePath,
      String sourceSha256,
      String instanceKey,
      List<String> requestIds,
      List<PageSourceUnit> sourceUnits,
      List<Object> observations,
      List<Object> requestConditions,
      List<Object> limitations) {
    public PageContext {
      requestIds = List.copyOf(requestIds);
      sourceUnits = List.copyOf(sourceUnits);
      observations = List.copyOf(observations);
      requestConditions = List.copyOf(requestConditions);
      limitations = List.copyOf(limitations);
    }
  }
}
