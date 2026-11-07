package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Frozen complete-or-explicitly-uncertain result set for one ontology round. */
public final class OntologyRoundResultSet {
  private final List<OntologyJobOutcome> outcomes;

  public OntologyRoundResultSet(List<OntologyJobOutcome> outcomes) {
    this.outcomes = List.copyOf(Objects.requireNonNull(outcomes, "ontology outcomes"));
    if (this.outcomes.stream().anyMatch(Objects::isNull))
      throw new IllegalArgumentException("ontology outcomes cannot contain null");
  }

  public List<OntologyJobOutcome> outcomes() {
    return outcomes;
  }

  public boolean executionComplete() {
    return outcomes.stream().allMatch(OntologyJobOutcome::executionComplete);
  }

  public ObjectNode toJson() {
    ObjectNode out = JsonNodeFactory.instance.objectNode();
    out.put("schemaVersion", "ontology-round-result-set-v1");
    out.put("executionComplete", executionComplete());
    ArrayNode values = out.putArray("outcomes");
    outcomes.forEach(value -> values.add(value.toJson()));
    long started =
        outcomes.stream()
            .filter(o -> o.completeMetadata().path("requestStarted").asBoolean(false))
            .count();
    long ended =
        outcomes.stream()
            .filter(o -> o.completeMetadata().path("requestEnded").asBoolean(false))
            .count();
    long reused =
        outcomes.stream().filter(o -> o.status() == OntologyJobOutcome.Status.REUSED).count();
    long failed =
        outcomes.stream()
            .filter(
                o ->
                    !o.contractComplete()
                        && o.status() != OntologyJobOutcome.Status.UNCERTAIN_STARTED)
            .count();
    ObjectNode counts = out.putObject("counts");
    counts.put("planned", outcomes.size());
    counts.put("started", started);
    counts.put("completed", ended);
    counts.put("reused", reused);
    counts.put("failed", failed);
    counts.putNull("sampling");
    counts.putNull("reconnectCount");
    return out;
  }

  public static OntologyRoundResultSet fromJson(ObjectNode value) {
    if (!"ontology-round-result-set-v1".equals(value.path("schemaVersion").asText())
        || !(value.get("outcomes") instanceof ArrayNode array)) {
      throw new IllegalArgumentException("ontology round result set is invalid");
    }
    List<OntologyJobOutcome> outcomes = new ArrayList<>();
    for (JsonNode item : array) {
      if (!(item instanceof ObjectNode object))
        throw new IllegalArgumentException("ontology round outcome is invalid");
      outcomes.add(OntologyJobOutcome.fromJson(object));
    }
    return new OntologyRoundResultSet(outcomes);
  }
}
