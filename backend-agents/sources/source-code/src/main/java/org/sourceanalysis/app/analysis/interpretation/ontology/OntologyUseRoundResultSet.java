package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Independent P08 private result set; it neither reads nor converts the legacy v1 set. */
public final class OntologyUseRoundResultSet {
  private static final String VERSION = "ontology-use-round-result-set-v1";
  private static final Set<String> FIELDS =
      Set.of("schemaVersion", "executionComplete", "outcomes", "counts");
  private static final Set<String> COUNT_FIELDS =
      Set.of("planned", "started", "completed", "reused", "blocked", "failed");

  private final List<OntologyUseJobOutcome> outcomes;

  public OntologyUseRoundResultSet(List<OntologyUseJobOutcome> outcomes) {
    this.outcomes = List.copyOf(Objects.requireNonNull(outcomes, "ontology use outcomes"));
    Set<String> refs = new LinkedHashSet<>();
    for (OntologyUseJobOutcome outcome : this.outcomes) {
      if (outcome == null || !refs.add(outcome.taskRef())) {
        throw new IllegalArgumentException("ontology use outcomes must have unique task refs");
      }
    }
  }

  public List<OntologyUseJobOutcome> outcomes() {
    return outcomes;
  }

  public boolean executionComplete() {
    return outcomes.stream().allMatch(OntologyUseJobOutcome::executionComplete);
  }

  public ObjectNode toJson() {
    ObjectNode root = JsonNodeFactory.instance.objectNode();
    root.put("schemaVersion", VERSION);
    root.put("executionComplete", executionComplete());
    ArrayNode values = root.putArray("outcomes");
    outcomes.forEach(outcome -> values.add(outcome.toJson()));
    writeCounts(root.putObject("counts"), counts());
    return root;
  }

  public static OntologyUseRoundResultSet fromJson(ObjectNode value) {
    if (value == null
        || !fields(value).equals(FIELDS)
        || !VERSION.equals(value.path("schemaVersion").asText())
        || !value.path("executionComplete").isBoolean()
        || !(value.get("outcomes") instanceof ArrayNode array)
        || !(value.get("counts") instanceof ObjectNode countValue)
        || !fields(countValue).equals(COUNT_FIELDS)) {
      throw new IllegalArgumentException("ontology use round result set is invalid");
    }
    List<OntologyUseJobOutcome> outcomes = new ArrayList<>();
    for (JsonNode item : array) {
      if (!(item instanceof ObjectNode object)) {
        throw new IllegalArgumentException("ontology use round outcome is invalid");
      }
      outcomes.add(OntologyUseJobOutcome.fromJson(object));
    }
    OntologyUseRoundResultSet result = new OntologyUseRoundResultSet(outcomes);
    if (result.executionComplete() != value.path("executionComplete").booleanValue()
        || !result.counts().equals(readCounts(countValue))) {
      throw new IllegalArgumentException("ontology use round result set derived state is invalid");
    }
    return result;
  }

  private Counts counts() {
    long started =
        outcomes.stream()
            .filter(value -> value.completeMetadata().path("requestStarted").asBoolean(false))
            .count();
    long completed =
        outcomes.stream()
            .filter(value -> value.completeMetadata().path("requestEnded").asBoolean(false))
            .count();
    long reused = outcomes.stream().filter(value -> value.status() == OntologyUseJobOutcome.Status.REUSED).count();
    long blocked =
        outcomes.stream()
            .filter(value -> value.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY)
            .count();
    long failed =
        outcomes.stream()
            .filter(
                value ->
                    value.status() != OntologyUseJobOutcome.Status.SUCCEEDED
                        && value.status() != OntologyUseJobOutcome.Status.REUSED
                        && value.status() != OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY)
            .count();
    return new Counts(outcomes.size(), started, completed, reused, blocked, failed);
  }

  private static Counts readCounts(ObjectNode value) {
    List<Long> values = new ArrayList<>();
    for (String field : List.of("planned", "started", "completed", "reused", "blocked", "failed")) {
      JsonNode number = value.get(field);
      if (number == null
          || !number.isIntegralNumber()
          || !number.canConvertToLong()
          || number.asLong() < 0) {
        throw new IllegalArgumentException("ontology use round count is invalid");
      }
      values.add(number.asLong());
    }
    return new Counts(values.get(0), values.get(1), values.get(2), values.get(3), values.get(4), values.get(5));
  }

  private static void writeCounts(ObjectNode value, Counts counts) {
    value.put("planned", counts.planned());
    value.put("started", counts.started());
    value.put("completed", counts.completed());
    value.put("reused", counts.reused());
    value.put("blocked", counts.blocked());
    value.put("failed", counts.failed());
  }

  private static Set<String> fields(ObjectNode value) {
    Set<String> fields = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private record Counts(long planned, long started, long completed, long reused, long blocked, long failed) {}
}
