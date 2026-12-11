package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.sourceanalysis.app.analysis.code.EntryCodeContext;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.persistence.PersistenceMaterialIndex;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Snapshot-bound, independently reopened source material used only for directed T03 recovery. */
public final class OntologySourceSupport {
  public record SourceSlice(
      String path, String sha256, int startOffsetUtf16, int lengthUtf16, String text) {}

  /** A saved, snapshot-bound frontend dependency candidate; it does not establish a call edge. */
  public record FrontendDependency(
      String ownerEntryId,
      String triggerUnitId,
      String path,
      String sha256,
      String role,
      boolean required) {
    private static final Pattern SHA_256 = Pattern.compile("[0-9a-f]{64}");
    private static final Set<String> ROLES =
        Set.of(
            "FRONTEND_CONTEXT",
            "EVENT",
            "SELECTION",
            "FORM_BINDING",
            "FORM_COLLECTION",
            "REQUEST");

    public FrontendDependency {
      requireNonblank(ownerEntryId, "ownerEntryId");
      requireNonblank(triggerUnitId, "triggerUnitId");
      if (!safeRelativePath(path))
        throw new IllegalArgumentException("frontend dependency path must be a safe relative path");
      if (sha256 == null || !SHA_256.matcher(sha256).matches())
        throw new IllegalArgumentException("frontend dependency SHA-256 must be canonical lowercase hex");
      if (role == null || !ROLES.contains(role))
        throw new IllegalArgumentException("unsupported frontend dependency material role: " + role);
    }
  }

  /** Minimal physical call facts, without targets or navigation observations. */
  record SavedCallFact(
      String callKey,
      String callerMethodKey,
      String kind,
      SourceRange site,
      SourceRange navigationSite,
      String expression,
      List<EntryCodeContext.ActualArgument> actualArguments) {}

  private final SelectedSourceBasis basis;
  private final JavaDeclarationCatalog catalog;
  private final VerifiedSourceTextSet sources;
  private final PersistenceMaterialIndex persistence;
  private final Map<String, String> texts;
  private final Map<String, VerifiedSourceTextDocument> documents;
  private final List<FrontendDependency> frontendDependencies;
  private final Map<String, List<SavedCallFact>> savedCallFacts;

  public OntologySourceSupport(
      SelectedSourceBasis basis,
      JavaDeclarationCatalog catalog,
      VerifiedSourceTextSet sources,
      PersistenceMaterialIndex persistence) {
    this(basis, catalog, sources, persistence, List.of());
  }

  public OntologySourceSupport(
      SelectedSourceBasis basis,
      JavaDeclarationCatalog catalog,
      VerifiedSourceTextSet sources,
      PersistenceMaterialIndex persistence,
      List<FrontendDependency> frontendDependencies) {
    this(basis, catalog, sources, persistence, frontendDependencies, Map.of());
  }

  private OntologySourceSupport(
      SelectedSourceBasis basis,
      JavaDeclarationCatalog catalog,
      VerifiedSourceTextSet sources,
      PersistenceMaterialIndex persistence,
      List<FrontendDependency> frontendDependencies,
      Map<String, List<SavedCallFact>> savedCallFacts) {
    this.basis = Objects.requireNonNull(basis, "basis");
    this.catalog = Objects.requireNonNull(catalog, "catalog");
    this.sources = Objects.requireNonNull(sources, "sources");
    String snapshot = basis.snapshotId().value();
    if (!snapshot.equals(catalog.snapshotId()) || !snapshot.equals(sources.snapshotId())) {
      throw new IllegalArgumentException("source support inputs must share the selected snapshot");
    }
    if (persistence != null && !snapshot.equals(persistence.header().sourceSnapshotId())) {
      throw new IllegalArgumentException("persistence material must share the selected snapshot");
    }
    LinkedHashMap<String, String> decoded = new LinkedHashMap<>();
    LinkedHashMap<String, VerifiedSourceTextDocument> byPath = new LinkedHashMap<>();
    for (VerifiedSourceTextDocument document : sources.documents()) {
      if (byPath.putIfAbsent(document.path(), document) != null) {
        throw new IllegalArgumentException("verified source paths must be unique");
      }
      byte[] bytes = document.rawUtf8().copyToByteArray();
      if (!document.sha256().value().equals(sha256(bytes))) {
        throw new IllegalArgumentException("verified source SHA-256 no longer matches its bytes");
      }
      try {
        decoded.put(
            document.path(),
            StandardCharsets.UTF_8
                .newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString());
      } catch (CharacterCodingException invalid) {
        throw new IllegalArgumentException("verified source is not valid UTF-8", invalid);
      }
    }
    this.persistence = persistence;
    this.texts = Map.copyOf(decoded);
    this.documents = Map.copyOf(byPath);
    this.frontendDependencies = validatedDependencies(frontendDependencies);
    this.savedCallFacts = savedCallFacts;
  }

  /** Derives only from this class's already-authenticated immutable source owner. */
  private OntologySourceSupport(
      OntologySourceSupport original,
      List<FrontendDependency> frontendDependencies,
      Map<String, List<SavedCallFact>> savedCallFacts) {
    this.basis = original.basis;
    this.catalog = original.catalog;
    this.sources = original.sources;
    this.persistence = original.persistence;
    this.texts = original.texts;
    this.documents = original.documents;
    this.frontendDependencies = validatedDependencies(frontendDependencies);
    this.savedCallFacts = savedCallFacts;
  }

  private static List<FrontendDependency> validatedDependencies(
      List<FrontendDependency> frontendDependencies) {
    Objects.requireNonNull(frontendDependencies, "frontendDependencies");
    LinkedHashSet<String> dependencyIdentities = new LinkedHashSet<>();
    for (FrontendDependency dependency : frontendDependencies) {
      Objects.requireNonNull(dependency, "frontend dependency");
      String identity =
          dependency.ownerEntryId()
              + '\u0000'
              + dependency.triggerUnitId()
              + '\u0000'
              + dependency.path()
              + '\u0000'
              + dependency.sha256()
              + '\u0000'
              + dependency.role();
      if (!dependencyIdentities.add(identity))
        throw new IllegalArgumentException("frontend dependency identities must be unique");
    }
    return List.copyOf(frontendDependencies);
  }

  /** Projects only saved, nonempty argument facts for their exact owning entry. */
  public OntologySourceSupport withSavedCallFacts(
      Map<String, List<EntryCodeContext.CallSite>> callsByEntry) {
    Objects.requireNonNull(callsByEntry, "callsByEntry");
    LinkedHashMap<String, List<SavedCallFact>> projected = new LinkedHashMap<>();
    callsByEntry.forEach(
        (entryId, calls) -> {
          if (entryId == null || entryId.isBlank() || calls == null) return;
          List<SavedCallFact> facts = new ArrayList<>();
          for (EntryCodeContext.CallSite call : calls) {
            if (call == null || call.navigationSite() == null || call.actualArguments().isEmpty())
              continue;
            facts.add(
                new SavedCallFact(
                    call.callKey(),
                    call.callerMethodKey(),
                    call.kind(),
                    call.site(),
                    call.navigationSite(),
                    call.expression(),
                    List.copyOf(call.actualArguments())));
          }
          if (!facts.isEmpty()) projected.put(entryId, List.copyOf(facts));
        });
    return new OntologySourceSupport(this, frontendDependencies, Map.copyOf(projected));
  }

  /** Replaces frontend dependencies while retaining the saved physical facts. */
  public OntologySourceSupport withFrontendDependencies(List<FrontendDependency> dependencies) {
    return new OntologySourceSupport(this, dependencies, savedCallFacts);
  }

  List<SavedCallFact> savedCallFacts(String entryId) {
    return savedCallFacts.getOrDefault(entryId, List.of());
  }

  public SelectedSourceBasis basis() {
    return basis;
  }

  public JavaDeclarationCatalog catalog() {
    return catalog;
  }

  public VerifiedSourceTextSet sources() {
    return sources;
  }

  public Optional<PersistenceMaterialIndex> persistence() {
    return Optional.ofNullable(persistence);
  }

  public Optional<SourceSlice> slice(String path, SourceRange range) {
    Objects.requireNonNull(path, "path");
    Objects.requireNonNull(range, "range");
    String text = texts.get(path);
    VerifiedSourceTextDocument document = documents.get(path);
    if (text == null || document == null) return Optional.empty();
    int start = range.startOffsetUtf16();
    int length = range.lengthUtf16();
    if (start > text.length() || length > text.length() - start) return Optional.empty();
    return Optional.of(
        new SourceSlice(
            path, document.sha256().value(), start, length, text.substring(start, start + length)));
  }

  /** Returns a whole, independently verified frozen file only when its requested SHA matches. */
  public Optional<SourceSlice> fullFile(String path, String expectedSha256) {
    Objects.requireNonNull(path, "path");
    Objects.requireNonNull(expectedSha256, "expectedSha256");
    String text = texts.get(path);
    VerifiedSourceTextDocument document = documents.get(path);
    if (text == null || document == null || !expectedSha256.equals(document.sha256().value())) {
      return Optional.empty();
    }
    return Optional.of(new SourceSlice(path, document.sha256().value(), 0, text.length(), text));
  }

  /**
   * Independently checks R-v3 registered units against this task's recipe and verified source bytes.
   * Registration alone is not a source review or a semantic admission.
   */
  public static void verifyIssuedEvidenceUnits(
      UseTaskManifest manifest, String taskRef, ObjectNode sourceMap,
      SelectedSourceBasis basis, VerifiedSourceTextSet sources) {
    if (manifest == null || taskRef == null || taskRef.isBlank() || sourceMap == null
        || basis == null || sources == null || !basis.snapshotId().value().equals(sources.snapshotId())
        || !manifest.sourceKey().equals(OntologyEvidenceCorpus.sourceKeyFor(basis))
        || !manifest.sourceKey().equals(sourceMap.path("sourceKey").asText()))
      throw invalidIssuedUnit();
    UseTaskManifest.Task task = manifest.task(taskRef);
    if (task.kind() != OntologyUseKind.REFERENCE) throw invalidIssuedUnit();
    JsonNode sourceSet = task.recipe().path("sourceSet");
    if (!(sourceSet.path("bodies").isArray() && sourceSet.path("sourceUnits").isArray())
        || !(sourceMap.path("issuedEvidenceUnits") instanceof ObjectNode issued)
        || issued.isEmpty()) throw invalidIssuedUnit();

    // Reissue from the real task recipe; no model-provided body or unit identity is accepted.
    ObjectNode input = JsonNodeFactory.instance.objectNode();
    input.set("bodyStore", sourceSet.path("bodies"));
    input.set("sourceUnits", sourceSet.path("sourceUnits"));
    ObjectNode rebuilt = sourceMap.deepCopy();
    OntologyUseRequestAssembler.issueReferenceEvidenceUnits(input, rebuilt, taskRef);
    CanonicalJsonCodec canonical = new CanonicalJsonCodec();
    if (!canonical.encodeCanonical(issued)
            .equals(canonical.encodeCanonical(rebuilt.path("issuedEvidenceUnits")))
        || !canonical.encodeCanonical(sourceMap.path("referenceEvidenceSourceUnits"))
            .equals(canonical.encodeCanonical(rebuilt.path("referenceEvidenceSourceUnits"))))
      throw invalidIssuedUnit();

    Map<String, VerifiedSourceTextDocument> documents = new LinkedHashMap<>();
    for (VerifiedSourceTextDocument document : sources.documents())
      if (documents.putIfAbsent(document.path(), document) != null) throw invalidIssuedUnit();
    Map<String, String> decoded = new LinkedHashMap<>();
    var entries = issued.fields();
    while (entries.hasNext()) {
      var entry = entries.next();
      String key = entry.getKey();
      JsonNode unit = entry.getValue();
      if (!OntologyUseResponse.referenceV3UnitIsRegistered(sourceMap, key, taskRef))
        throw invalidIssuedUnit();
      String path = unit.path("path").asText();
      if (!safeRelativePath(path)) throw invalidIssuedUnit();
      VerifiedSourceTextDocument document = documents.get(path);
      if (document == null) throw invalidIssuedUnit();
      if (unit.hasNonNull("sha256")
          && !document.sha256().value().equals(unit.path("sha256").asText())) throw invalidIssuedUnit();
      String physical = decoded.get(path);
      if (physical == null) {
        byte[] bytes = document.rawUtf8().copyToByteArray();
        if (!document.sha256().value().equals(sha256(bytes))) throw invalidIssuedUnit();
        verifyKnownFileHashes(sourceMap, path, document.sha256().value());
        try {
          physical = StandardCharsets.UTF_8.newDecoder()
              .onMalformedInput(CodingErrorAction.REPORT)
              .onUnmappableCharacter(CodingErrorAction.REPORT)
              .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException invalid) {
          throw invalidIssuedUnit();
        }
        decoded.put(path, physical);
      }
      JsonNode body = null;
      for (JsonNode candidate : sourceSet.path("bodies")) {
        if (!unit.path("bodyRef").equals(candidate.path("bodyRef"))) continue;
        if (body != null) throw invalidIssuedUnit();
        body = candidate;
      }
      if (body == null || !body.path("text").isTextual()) throw invalidIssuedUnit();
      String projected = body.path("text").textValue();
      int sourceStart = unitOffset(unit, "sourceStartOffsetUtf16", false);
      int projectedStart = unitOffset(unit, "projectedStartOffsetUtf16", false);
      int length = unitOffset(unit, "lengthUtf16", true);
      if (!sliceMatches(physical, sourceStart, projected, projectedStart, length))
        throw invalidIssuedUnit();
    }
  }

  private static int unitOffset(JsonNode value, String field, boolean positive) {
    JsonNode number = value.get(field);
    if (number == null || !number.isIntegralNumber() || !number.canConvertToInt())
      throw invalidIssuedUnit();
    int result = number.intValue();
    if (result < (positive ? 1 : 0)) throw invalidIssuedUnit();
    return result;
  }

  private static boolean sliceMatches(
      String physical, int sourceStart, String projected, int projectedStart, int length) {
    if (sourceStart > physical.length() || length > physical.length() - sourceStart
        || projectedStart > projected.length() || length > projected.length() - projectedStart)
      return false;
    int sourceEnd = sourceStart + length, projectedEnd = projectedStart + length;
    if (splitsSurrogate(physical, sourceStart) || splitsSurrogate(physical, sourceEnd)
        || splitsSurrogate(projected, projectedStart) || splitsSurrogate(projected, projectedEnd))
      return false;
    return physical.regionMatches(sourceStart, projected, projectedStart, length);
  }

  private static boolean splitsSurrogate(String text, int position) {
    return position > 0 && position < text.length()
        && Character.isHighSurrogate(text.charAt(position - 1))
        && Character.isLowSurrogate(text.charAt(position));
  }

  private static void verifyKnownFileHashes(ObjectNode sourceMap, String path, String actualSha) {
    for (String field : List.of("sourceLocators", "bodyOrigins", "projectionSegments")) {
      for (JsonNode row : sourceMap.path(field)) {
        verifyKnownFileHash(row, path, actualSha);
        for (JsonNode alternate : row.path("alternatives"))
          verifyKnownFileHash(alternate, path, actualSha);
      }
    }
  }

  private static void verifyKnownFileHash(JsonNode row, String path, String actualSha) {
    JsonNode range = row.path("range");
    String rowPath = row.path("path").asText();
    if (rowPath.isBlank()) rowPath = range.path("path").asText();
    if (!path.equals(rowPath)) return;
    for (JsonNode holder : List.of(row, range)) {
      for (String field : List.of("sha256", "sourceSha256")) {
        JsonNode known = holder.get(field);
        if (known != null && !known.isNull()
            && (!known.isTextual() || !actualSha.equals(known.textValue())))
          throw invalidIssuedUnit();
      }
    }
  }

  private static IllegalArgumentException invalidIssuedUnit() {
    return new IllegalArgumentException("REFERENCE_V3_FROZEN_SOURCE_MISMATCH");
  }

  /** Snapshot-bound supplemental source candidates in their declared order. */
  public List<FrontendDependency> frontendDependencies() {
    return frontendDependencies;
  }

  private static boolean safeRelativePath(String path) {
    if (path == null || path.isBlank() || path.startsWith("/") || path.startsWith("\\")) return false;
    for (String segment : path.split("/", -1))
      if (segment.isBlank() || ".".equals(segment) || "..".equals(segment)) return false;
    return !path.contains("\\") && !path.contains("\u0000");
  }

  private static void requireNonblank(String value, String field) {
    if (value == null || value.isBlank())
      throw new IllegalArgumentException(field + " must be nonblank");
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 unavailable", unavailable);
    }
  }
}
