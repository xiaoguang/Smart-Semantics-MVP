package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Closed directory of records exposed by first-round snapshots to a pair request.
 *
 * <p>Aliases, unlike response-local identifiers, are globally unique within one pair request. The
 * directory is transport data: consumers must validate aliases against the actual request input,
 * rather than reconstructing it from another packet or from mutable execution state.
 */
public final class PriorReferenceCatalog {
  public record Entry(String ref, String taskRef, String category, String localId, String side) {
    public Entry {
      require(ref, "ref");
      require(taskRef, "taskRef");
      require(category, "category");
      require(localId, "localId");
      if (!"left".equals(side) && !"right".equals(side)) {
        throw new IllegalArgumentException("side must be left or right");
      }
    }
  }

  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final Map<String, String> ID_FIELDS =
      Map.ofEntries(
          Map.entry("evidenceSelections", "selectionRef"),
          Map.entry("facts", "factRef"),
          Map.entry("conditions", "localId"),
          Map.entry("sourceBindings", "localId"),
          Map.entry("valueStages", "localId"),
          Map.entry("businessCandidates", "candidateRef"),
          Map.entry("typeAssessments", "candidateRef"),
          Map.entry("quantityComparisons", "localId"),
          Map.entry("locationReviews", "locationRef"),
          Map.entry("valueSummaries", "quantityRef"),
          Map.entry("correspondences", "localId"),
          Map.entry("unknowns", "localId"),
          Map.entry("conflicts", "localId"));

  private static final List<String> CATEGORIES;

  static {
    List<String> values = new ArrayList<>(OntologyWireContract.ONTOLOGY_CATEGORIES);
    values.addAll(ID_FIELDS.keySet());
    values.sort(Comparator.naturalOrder());
    CATEGORIES = List.copyOf(values);
  }

  private final List<Entry> entries;
  private final Map<String, Entry> byAlias;
  private final Set<String> byTarget;
  private final boolean validTransport;

  private PriorReferenceCatalog(List<Entry> values, boolean validTransport) {
    List<Entry> ordered = new ArrayList<>(values);
    ordered.sort(
        Comparator.comparing(Entry::taskRef)
            .thenComparing(Entry::category)
            .thenComparing(Entry::localId));
    this.entries = List.copyOf(ordered);
    Map<String, Entry> aliases = new LinkedHashMap<>();
    Set<String> targets = new LinkedHashSet<>();
    boolean valid = validTransport;
    for (Entry entry : ordered) {
      valid &= aliases.putIfAbsent(entry.ref(), entry) == null;
      valid &= targets.add(targetKey(entry.taskRef(), entry.category(), entry.localId()));
    }
    this.byAlias = Map.copyOf(aliases);
    this.byTarget = Set.copyOf(targets);
    this.validTransport = valid;
  }

  public static PriorReferenceCatalog from(FirstRoundInputs inputs) {
    Objects.requireNonNull(inputs, "inputs");
    if (!inputs.isPair()) return new PriorReferenceCatalog(List.of(), true);
    List<Raw> raw = new ArrayList<>();
    collect(raw, inputs.leftResponse(), "left");
    collect(raw, inputs.rightResponse(), "right");
    raw.sort(
        Comparator.comparing(Raw::taskRef)
            .thenComparing(Raw::category)
            .thenComparing(Raw::localId));
    List<Entry> result = new ArrayList<>();
    Set<String> aliases = new LinkedHashSet<>();
    Set<String> targets = new LinkedHashSet<>();
    for (Raw row : raw) {
      if (!targets.add(targetKey(row.taskRef(), row.category(), row.localId()))) continue;
      String base =
          "prior-" + digest(row.taskRef() + "\u0000" + row.category() + "\u0000" + row.localId());
      String alias = base;
      int suffix = 2;
      while (alias.equals(row.localId()) || !aliases.add(alias)) {
        alias = base + "-" + suffix++;
      }
      result.add(new Entry(alias, row.taskRef(), row.category(), row.localId(), row.side()));
    }
    return new PriorReferenceCatalog(result, true);
  }

  /** Parses only the literal catalog supplied in a model request. Malformed input is unusable. */
  public static PriorReferenceCatalog fromModelInput(JsonNode input) {
    if (input == null || !input.isObject()) return new PriorReferenceCatalog(List.of(), false);
    JsonNode rows = input.get("priorReferenceCatalog");
    if (rows == null) return new PriorReferenceCatalog(List.of(), true);
    if (!rows.isArray()) return new PriorReferenceCatalog(List.of(), false);
    List<Entry> result = new ArrayList<>();
    boolean valid = true;
    for (JsonNode row : rows) {
      if (!(row instanceof ObjectNode object)) {
        valid = false;
        continue;
      }
      Set<String> fields = new LinkedHashSet<>();
      object.fieldNames().forEachRemaining(fields::add);
      if (!fields.equals(Set.of("ref", "taskRef", "category", "localId", "side"))) {
        valid = false;
        continue;
      }
      String ref = text(object, "ref");
      String task = text(object, "taskRef");
      String category = text(object, "category");
      String local = text(object, "localId");
      String side = text(object, "side");
      if (!isId(ref)
          || !isId(task)
          || !CATEGORIES.contains(category)
          || !isId(local)
          || (!"left".equals(side) && !"right".equals(side))
          || ref.equals(local)) {
        valid = false;
        continue;
      }
      result.add(new Entry(ref, task, category, local, side));
    }
    return new PriorReferenceCatalog(result, valid);
  }

  public ArrayNode toJson() {
    ArrayNode result = JSON.arrayNode();
    for (Entry entry : entries) {
      ObjectNode row = result.addObject();
      row.put("ref", entry.ref());
      row.put("taskRef", entry.taskRef());
      row.put("category", entry.category());
      row.put("localId", entry.localId());
      row.put("side", entry.side());
    }
    return result;
  }

  public List<Entry> entries() {
    return entries;
  }

  public boolean validTransport() {
    return validTransport;
  }

  public boolean isAlias(String value) {
    return value != null && byAlias.containsKey(value);
  }

  public Optional<Entry> resolve(String alias) {
    return Optional.ofNullable(byAlias.get(alias));
  }

  public boolean contains(String taskRef, String category, String localId) {
    return byTarget.contains(targetKey(taskRef, category, localId));
  }

  public boolean containsSide(String side, String taskRef, String category, String localId) {
    Entry found =
        entries.stream()
            .filter(
                entry ->
                    entry.taskRef().equals(taskRef)
                        && entry.category().equals(category)
                        && entry.localId().equals(localId))
            .findFirst()
            .orElse(null);
    return found != null && found.side().equals(side);
  }

  public static List<String> categories() {
    return CATEGORIES;
  }

  public static String idField(String category) {
    return OntologyWireContract.ONTOLOGY_CATEGORIES.contains(category)
        ? "localId"
        : ID_FIELDS.get(category);
  }

  private static void collect(List<Raw> into, ObjectNode response, String side) {
    String task = response.path("taskRef").asText();
    for (String category : CATEGORIES) {
      JsonNode records =
          OntologyWireContract.ONTOLOGY_CATEGORIES.contains(category)
              ? response.path("ontology").path(category)
              : response.path(category);
      String field = idField(category);
      if (!records.isArray() || field == null) continue;
      for (JsonNode record : records) {
        JsonNode value = record.get(field);
        if (value != null && value.isTextual() && isId(value.textValue())) {
          into.add(new Raw(task, category, value.textValue(), side));
        }
      }
    }
  }

  private static String digest(String value) {
    try {
      byte[] bytes =
          MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 unavailable", impossible);
    }
  }

  private static String targetKey(String task, String category, String local) {
    return task + "\u001f" + category + "\u001f" + local;
  }

  private static String text(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    return node != null && node.isTextual() ? node.textValue() : "";
  }

  private static boolean isId(String value) {
    return value != null && value.matches("^[A-Za-z][A-Za-z0-9._-]{0,127}$");
  }

  private static void require(String value, String name) {
    if (!isId(value) && !"category".equals(name))
      throw new IllegalArgumentException(name + " is invalid");
  }

  private record Raw(String taskRef, String category, String localId, String side) {}
}
