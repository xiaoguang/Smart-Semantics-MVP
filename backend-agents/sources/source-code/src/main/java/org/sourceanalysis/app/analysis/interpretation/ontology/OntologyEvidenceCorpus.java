package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Immutable frozen evidence supplied to the technical task planner. */
public final class OntologyEvidenceCorpus {
  private final String sourceKey;
  private final Map<String, JsonNode> entries;
  private final ObjectNode provenance;
  private final OntologySourceSupport sourceSupport;

  public OntologyEvidenceCorpus(String sourceKey, Map<String, JsonNode> entries) {
    this(sourceKey, entries, JsonNodeFactory.instance.objectNode());
  }

  public OntologyEvidenceCorpus(
      String sourceKey, Map<String, JsonNode> entries, JsonNode provenance) {
    this(sourceKey, entries, provenance, null);
  }

  private OntologyEvidenceCorpus(
      String sourceKey,
      Map<String, JsonNode> entries,
      JsonNode provenance,
      OntologySourceSupport sourceSupport) {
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
        throw new IllegalArgumentException(
            "entry sourceKey does not match corpus sourceKey: " + entryId);
      }
      copied.put(entryId, document.deepCopy());
    }
    this.sourceKey = sourceKey;
    this.entries = Collections.unmodifiableMap(copied);
    this.provenance = provenanceObject.deepCopy();
    if (sourceSupport != null && !sourceKey.equals(sourceKeyFor(sourceSupport.basis()))) {
      throw new IllegalArgumentException("source support basis does not match corpus source key");
    }
    this.sourceSupport = sourceSupport;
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
    entries.forEach((id, document) -> copy.put(id, document.deepCopy()));
    return Collections.unmodifiableMap(copy);
  }

  /** Returns immutable entry identifiers without copying every frozen entry document. */
  public Set<String> entryIds() {
    return Collections.unmodifiableSet(new LinkedHashSet<>(entries.keySet()));
  }

  /** Compares one frozen entry without exposing the corpus's internally owned JSON tree. */
  public boolean hasExactEntry(String entryId, JsonNode expected) {
    if (entryId == null || entryId.isBlank() || expected == null) return false;
    JsonNode actual = entries.get(entryId);
    return actual != null && actual.equals(expected);
  }

  public JsonNode entry(String entryId) {
    JsonNode document = entries.get(entryId);
    if (document == null) throw new IllegalArgumentException("unknown evidence entry: " + entryId);
    return document.deepCopy();
  }

  public Optional<OntologySourceSupport> sourceSupport() {
    return Optional.ofNullable(sourceSupport);
  }

  /** Adds independently reopened support without changing frozen planner evidence. */
  public OntologyEvidenceCorpus withSourceSupport(OntologySourceSupport support) {
    return new OntologyEvidenceCorpus(
        sourceKey, entries, provenance, Objects.requireNonNull(support, "support"));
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
