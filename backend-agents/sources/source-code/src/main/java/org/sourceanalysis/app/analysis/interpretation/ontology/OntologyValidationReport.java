package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.sourceanalysis.app.artifact.ImmutableBytes;

public final class OntologyValidationReport {
  public record Issue(
      String layer,
      String code,
      String targetRef,
      List<String> sourceRefs,
      String expected,
      String actual,
      String severity) {
    public Issue {
      sourceRefs = List.copyOf(sourceRefs == null ? List.of() : sourceRefs);
    }
  }

  private final List<Issue> issues;
  private final Set<String> codes;
  private final boolean complete;
  private final ObjectNode response;
  private final ImmutableBytes canonical;
  private final ArrayNode resolvedSelections;
  private final ArrayNode derivedQuantityLocations;

  OntologyValidationReport(List<Issue> issues, ObjectNode response, ImmutableBytes canonical) {
    this(issues, response, canonical, null);
  }

  OntologyValidationReport(
      List<Issue> issues, ObjectNode response, ImmutableBytes canonical, ObjectNode sourceInput) {
    this.issues = List.copyOf(issues);
    LinkedHashSet<String> found = new LinkedHashSet<>();
    boolean errors = false;
    for (Issue issue : issues) {
      found.add(issue.code());
      errors |= "ERROR".equals(issue.severity());
    }
    this.codes = Collections.unmodifiableSet(found);
    this.complete = !errors;
    this.response = response == null ? null : response.deepCopy();
    this.canonical = canonical == null ? null : ImmutableBytes.copyOf(canonical.copyToByteArray());
    OntologyReportProjection.Projection projection =
        this.response == null || sourceInput == null
            ? OntologyReportProjection.Projection.empty()
            : OntologyReportProjection.project(this.response, sourceInput);
    this.resolvedSelections = projection.resolvedSelections().deepCopy();
    this.derivedQuantityLocations = projection.derivedQuantityLocations().deepCopy();
  }

  public boolean contractComplete() {
    return complete;
  }

  public String semanticReviewState() {
    return complete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID";
  }

  public Set<String> codes() {
    return codes;
  }

  public List<Issue> issues() {
    return issues;
  }

  public Optional<ImmutableBytes> canonicalResponse() {
    return canonical == null
        ? Optional.empty()
        : Optional.of(ImmutableBytes.copyOf(canonical.copyToByteArray()));
  }

  public ObjectNode response() {
    if (response == null) throw new IllegalStateException("response is not valid JSON object");
    return response.deepCopy();
  }

  public ObjectNode toJson() {
    JsonNodeFactory json = JsonNodeFactory.instance;
    ObjectNode result = json.objectNode();
    ArrayNode layers = result.putArray("layers");
    Map<String, List<Issue>> grouped = new LinkedHashMap<>();
    grouped.put("contract", new ArrayList<>());
    for (Issue issue : issues)
      grouped.computeIfAbsent(issue.layer(), ignored -> new ArrayList<>()).add(issue);
    for (Map.Entry<String, List<Issue>> entry : grouped.entrySet()) {
      ObjectNode layer = layers.addObject();
      layer.put("layer", entry.getKey());
      boolean invalid = entry.getValue().stream().anyMatch(i -> "ERROR".equals(i.severity()));
      layer.put("status", invalid ? "INVALID" : "COMPLETE");
      ArrayNode items = layer.putArray("issues");
      for (Issue issue : entry.getValue()) {
        ObjectNode item = items.addObject();
        item.put("code", issue.code());
        put(item, "targetRef", issue.targetRef());
        ArrayNode refs = item.putArray("sourceRefs");
        issue.sourceRefs().forEach(refs::add);
        put(item, "expected", issue.expected());
        put(item, "actual", issue.actual());
        item.put("severity", issue.severity());
      }
    }
    result.put("contractComplete", complete);
    result.put("semanticReviewState", semanticReviewState());
    result.set("resolvedSelections", resolvedSelections.deepCopy());
    result.set("derivedQuantityLocations", derivedQuantityLocations.deepCopy());
    ArrayNode limitations = result.putArray("limitations");
    limitations.add(
        "Contract validation does not prove business entailment or semantic correctness.");
    limitations.add("Control-flow claims require explicit program-provided control support.");
    return result;
  }

  private static void put(ObjectNode target, String name, String value) {
    if (value == null) target.putNull(name);
    else target.put(name, value);
  }
}
