package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Immutable frozen evidence supplied to the technical task planner. */
public final class OntologyEvidenceCorpus {
  private final String sourceKey;
  private final Map<String, JsonNode> entries;
  private final EntryBytes entryBytes;
  private final ObjectNode provenance;
  private final OntologySourceSupport sourceSupport;
  private final TechnicalPlanOwner technicalPlanOwner;

  public OntologyEvidenceCorpus(String sourceKey, Map<String, JsonNode> entries) {
    this(sourceKey, entries, JsonNodeFactory.instance.objectNode());
  }

  public OntologyEvidenceCorpus(
      String sourceKey, Map<String, JsonNode> entries, JsonNode provenance) {
    this(sourceKey, entries, provenance, false);
  }

  private OntologyEvidenceCorpus(
      String sourceKey,
      Map<String, JsonNode> entries,
      JsonNode provenance,
      boolean owned) {
    if (sourceKey == null || sourceKey.isBlank())
      throw new IllegalArgumentException("sourceKey must be nonblank");
    Objects.requireNonNull(entries, "entries");
    if (!(provenance instanceof ObjectNode provenanceObject)) {
      throw new IllegalArgumentException("provenance must be a JSON object");
    }
    rejectHostPaths(provenanceObject);
    LinkedHashMap<String, JsonNode> copied = new LinkedHashMap<>();
    for (Map.Entry<String, JsonNode> entry : entries.entrySet()) {
      String entryId = entry.getKey();
      JsonNode document = entry.getValue();
      validateEntry(sourceKey, entryId, document);
      copied.put(entryId, owned ? document : document.deepCopy());
    }
    this.sourceKey = sourceKey;
    this.entries = Collections.unmodifiableMap(copied);
    this.entryBytes = null;
    this.provenance = owned ? provenanceObject : provenanceObject.deepCopy();
    this.sourceSupport = null;
    this.technicalPlanOwner = new TechnicalPlanOwner();
  }

  /** Transfers freshly parsed or projected JSON that has no external mutable owner. */
  static OntologyEvidenceCorpus takeOwnership(
      String sourceKey, Map<String, JsonNode> entries, ObjectNode provenance) {
    return new OntologyEvidenceCorpus(sourceKey, entries, provenance, true);
  }

  /** Takes authenticated canonical entry bytes after complete eager entry admission. */
  static OntologyEvidenceCorpus takeCanonicalOwnership(
      String sourceKey, Map<String, ImmutableBytes> entries, ObjectNode provenance) {
    return new OntologyEvidenceCorpus(new EntryBytes(sourceKey, entries, EntryEncoding.CANONICAL), provenance);
  }

  /** Takes privately generated JSON that preserves the legacy field iteration order. */
  static OntologyEvidenceCorpus takeProjectedOwnership(
      String sourceKey, Map<String, ImmutableBytes> entries, ObjectNode provenance) {
    return new OntologyEvidenceCorpus(new EntryBytes(sourceKey, entries, EntryEncoding.PROJECTED), provenance);
  }

  private OntologyEvidenceCorpus(EntryBytes owner, ObjectNode provenance) {
    Objects.requireNonNull(provenance, "provenance");
    rejectHostPaths(provenance);
    this.sourceKey = owner.sourceKey();
    this.entries = Map.of();
    this.entryBytes = owner;
    this.provenance = provenance;
    this.sourceSupport = null;
    this.technicalPlanOwner = new TechnicalPlanOwner();
  }

  private OntologyEvidenceCorpus(OntologyEvidenceCorpus base, OntologySourceSupport support) {
    if (!base.sourceKey.equals(sourceKeyFor(support.basis()))) {
      throw new IllegalArgumentException("source support basis does not match corpus source key");
    }
    this.sourceKey = base.sourceKey;
    this.entries = base.entries;
    this.entryBytes = base.entryBytes;
    this.provenance = base.provenance;
    this.sourceSupport = support;
    this.technicalPlanOwner = base.technicalPlanOwner;
  }

  /** Reuses only a result computed from this exact immutable entries/provenance owner. */
  OntologyTaskManifest technicalPlan(OntologyProfile profile) {
    // Historical Map callers can supply ValueNodes backed by mutable POJOs/byte arrays.
    // Keep their original fresh-reading behavior; only authenticated byte owners are immutable.
    if (entryBytes == null) return OntologyTaskPlanner.computeFresh(this, profile);
    return technicalPlanOwner.plan(this, profile);
  }

  /** One bounded successful result; neither caller-supplied plans nor failures are installed. */
  private static final class TechnicalPlanOwner {
    private OntologyTaskManifest last;

    private synchronized OntologyTaskManifest plan(
        OntologyEvidenceCorpus corpus, OntologyProfile profile) {
      if (last != null && last.profile().equals(profile)) return last;
      OntologyTaskManifest computed = OntologyTaskPlanner.computeFresh(corpus, profile);
      last = computed;
      return computed;
    }
  }

  /** Stable source-basis identity; it deliberately contains no checkout or host path. */
  public static String sourceKeyFor(SelectedSourceBasis basis) {
    Objects.requireNonNull(basis, "basis");
    if (basis.kind() != SelectedSourceBasis.Kind.PREPARED_V1) {
      throw new IllegalArgumentException("ontology evidence requires a prepared source basis");
    }
    var source = basis.preparedSource();
    String framed =
        String.join(
            "\u0000",
            basis.kind().name(),
            basis.snapshotId().value(),
            basis.effectiveScopeDigest().value(),
            source.sourceVersionId().value(),
            source.publication().analysisStepArtifactRoot().value(),
            source.publication().analysisStepReceiptSha256().value(),
            source.schemaBundleRef().artifactId().value(),
            source.schemaBundleRef().sha256().value(),
            source.artifactPolicyRegistryRef().artifactId().value(),
            source.artifactPolicyRegistryRef().sha256().value());
    try {
      return "source-basis:"
          + java.util.HexFormat.of()
              .formatHex(
                  MessageDigest.getInstance("SHA-256")
                      .digest(framed.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  public String sourceKey() {
    return sourceKey;
  }

  public ObjectNode provenance() {
    return provenance.deepCopy();
  }

  public Map<String, JsonNode> entries() {
    LinkedHashMap<String, JsonNode> copy = new LinkedHashMap<>();
    if (entryBytes != null) {
      for (String id : entryBytes.entryIds()) copy.put(id, entryBytes.read(id));
    } else {
      entries.forEach((id, document) -> copy.put(id, document.deepCopy()));
    }
    return Collections.unmodifiableMap(copy);
  }

  /** Returns immutable entry identifiers without copying every frozen entry document. */
  public Set<String> entryIds() {
    if (entryBytes != null) return entryBytes.entryIds();
    return Collections.unmodifiableSet(new LinkedHashSet<>(entries.keySet()));
  }

  /** Reports the existing frontend-unit presence rule without copying frozen entry documents. */
  public boolean hasFrontendSourceUnits() {
    if (entryBytes != null) return entryBytes.hasFrontendSourceUnits;
    for (JsonNode entry : entries.values()) {
      JsonNode units = entry.path("frontend").path("units");
      if (units.isArray() && !units.isEmpty()) return true;
    }
    return false;
  }

  /** Compares one frozen entry without exposing the corpus's internally owned JSON tree. */
  public boolean hasExactEntry(String entryId, JsonNode expected) {
    if (entryId == null || entryId.isBlank() || expected == null) return false;
    if (entryBytes != null) {
      return entryBytes.entryIds().contains(entryId)
          && entryBytes.read(entryId).equals(expected);
    }
    JsonNode actual = entries.get(entryId);
    return actual != null && actual.equals(expected);
  }

  public JsonNode entry(String entryId) {
    if (entryBytes != null) return entryBytes.read(entryId);
    JsonNode document = entries.get(entryId);
    if (document == null) throw new IllegalArgumentException("unknown evidence entry: " + entryId);
    return document.deepCopy();
  }

  /**
   * Internal preparation input. A tree-backed corpus lends its immutable entry; a canonical
   * corpus decodes one detached entry. The preparer must not mutate or expose a borrowed tree.
   */
  JsonNode entryForPreparation(String entryId) {
    if (entryBytes != null) return entryBytes.read(entryId);
    JsonNode document = entries.get(entryId);
    if (document == null) throw new IllegalArgumentException("unknown evidence entry: " + entryId);
    return document;
  }

  EntryBytes entryBytes() {
    return entryBytes;
  }

  private static void validateEntry(String sourceKey, String entryId, JsonNode document) {
    if (entryId == null || entryId.isBlank())
      throw new IllegalArgumentException("entry map keys must be nonblank");
    if (document == null || !document.isObject())
      throw new IllegalArgumentException("entry " + entryId + " must be a JSON object");
    if (document.has("entryId")
        && (!document.path("entryId").isTextual()
            || !entryId.equals(document.path("entryId").textValue()))) {
      throw new IllegalArgumentException("entryId does not match map key: " + entryId);
    }
    if (document.has("sourceKey")
        && (!document.path("sourceKey").isTextual()
            || !sourceKey.equals(document.path("sourceKey").textValue()))) {
      throw new IllegalArgumentException("entry sourceKey does not match corpus sourceKey: " + entryId);
    }
  }

  private enum EntryEncoding { CANONICAL, PROJECTED }

  /** Private entry bytes; reads are detached and canonical output is streamed separately. */
  static final class EntryBytes {
    private final String sourceKey;
    private final Map<String, ImmutableBytes> entries;
    private final Set<String> entryIds;
    private final boolean hasFrontendSourceUnits;
    private final CanonicalJsonCodec codec = new CanonicalJsonCodec();
    private final EntryEncoding encoding;

    private EntryBytes(String sourceKey, Map<String, ImmutableBytes> entries, EntryEncoding encoding) {
      if (sourceKey == null || sourceKey.isBlank())
        throw new IllegalArgumentException("sourceKey must be nonblank");
      Objects.requireNonNull(entries, "entries");
      LinkedHashMap<String, ImmutableBytes> owned = new LinkedHashMap<>();
      boolean hasFrontend = false;
      for (Map.Entry<String, ImmutableBytes> entry : entries.entrySet()) {
        ImmutableBytes bytes = Objects.requireNonNull(entry.getValue(), "entry bytes");
        JsonNode document = encoding == EntryEncoding.CANONICAL
            ? codec.parseCanonical(bytes) : codec.parseStrictJson(bytes);
        validateEntry(sourceKey, entry.getKey(), document);
        if (encoding == EntryEncoding.PROJECTED) {
          try {
            codec.writeCanonical(document, OutputStream.nullOutputStream());
          } catch (IOException impossible) {
            throw new IllegalStateException("cannot validate projected entry", impossible);
          }
        }
        JsonNode units = document.path("frontend").path("units");
        if (units.isArray() && !units.isEmpty()) hasFrontend = true;
        owned.put(entry.getKey(), bytes);
      }
      this.sourceKey = sourceKey;
      this.entries = Collections.unmodifiableMap(owned);
      this.entryIds = Collections.unmodifiableSet(new LinkedHashSet<>(owned.keySet()));
      this.hasFrontendSourceUnits = hasFrontend;
      this.encoding = encoding;
    }

    String sourceKey() { return sourceKey; }

    Set<String> entryIds() { return entryIds; }

    ImmutableBytes bytes(String entryId) {
      ImmutableBytes result = entries.get(entryId);
      if (result == null) throw new IllegalArgumentException("unknown evidence entry: " + entryId);
      return result;
    }

    ObjectNode read(String entryId) {
      return (ObjectNode) codec.parseStrictJson(bytes(entryId));
    }

    void writeCanonicalEntry(String entryId, OutputStream output) throws IOException {
      Objects.requireNonNull(output, "output");
      if (encoding == EntryEncoding.CANONICAL) {
        try (var stream = bytes(entryId).openStream()) {
          stream.transferTo(output);
        }
      } else {
        codec.writeCanonical(read(entryId), output);
      }
    }
  }

  public Optional<OntologySourceSupport> sourceSupport() {
    return Optional.ofNullable(sourceSupport);
  }

  /** Adds independently reopened support without changing frozen planner evidence. */
  public OntologyEvidenceCorpus withSourceSupport(OntologySourceSupport support) {
    return new OntologyEvidenceCorpus(this, Objects.requireNonNull(support, "support"));
  }

  private static void rejectHostPaths(JsonNode value) {
    if (value.isObject()) {
      var fields = value.fields();
      while (fields.hasNext()) {
        var field = fields.next();
        if (field.getKey().equalsIgnoreCase("hostPath"))
          throw new IllegalArgumentException("provenance must be path-free");
        rejectHostPaths(field.getValue());
      }
    } else if (value.isArray()) {
      for (JsonNode child : value) rejectHostPaths(child);
    }
  }
}
