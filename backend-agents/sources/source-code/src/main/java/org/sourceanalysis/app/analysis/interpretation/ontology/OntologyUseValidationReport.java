package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Optional;

/** Record-isolating validation outcome for one schema-validated use-first response. */
public final class OntologyUseValidationReport {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

  private final boolean structureValid;
  private final boolean contractComplete;
  private final List<OntologyValidationReport.Issue> issues;
  private final List<OntologyRecordRef> validReferences;
  private final OntologyUseResponse response;
  private final OntologyUsePrerequisites.Snapshot snapshot;
  private final ArrayNode algorithmCoverage;
  private final ArrayNode callPairs;
  private final ArrayNode derivedMetrics;
  private final List<OntologyRecordRef> isolatedRecords;
  private final Map<Integer, OntologyRecordRef> diagnosticOwners;
  public static final String RECORD_DIAGNOSTIC_OWNERS = "recordDiagnosticOwners";

  OntologyUseValidationReport(
      boolean structureValid,
      List<OntologyValidationReport.Issue> issues,
      OntologyUseResponse response,
      List<OntologyRecordRef> validReferences,
      ArrayNode algorithmCoverage,
      ArrayNode callPairs,
      ArrayNode derivedMetrics,
      List<OntologyRecordRef> isolatedRecords) {
    this(structureValid, issues, response, validReferences, algorithmCoverage, callPairs,
        derivedMetrics, isolatedRecords, null);
  }

  OntologyUseValidationReport(
      boolean structureValid, List<OntologyValidationReport.Issue> issues,
      OntologyUseResponse response, List<OntologyRecordRef> validReferences,
      ArrayNode algorithmCoverage, ArrayNode callPairs, ArrayNode derivedMetrics,
      List<OntologyRecordRef> isolatedRecords, Map<Integer, OntologyRecordRef> diagnosticOwners) {
    this.structureValid = structureValid;
    this.issues = List.copyOf(issues);
    this.contractComplete =
        structureValid && issues.stream().noneMatch(issue -> "ERROR".equals(issue.severity()));
    this.response = response;
    this.validReferences = ordered(validReferences);
    this.algorithmCoverage = copy(algorithmCoverage);
    this.callPairs = copy(callPairs);
    this.derivedMetrics = copy(derivedMetrics);
    this.isolatedRecords = ordered(isolatedRecords);
    this.diagnosticOwners = diagnosticOwners == null ? null : Map.copyOf(diagnosticOwners);
    this.snapshot =
        response == null
            ? null
            : new OntologyUsePrerequisites.Snapshot(
                response.taskRef(),
                response.kind(),
                response,
                programDiagnosticsJson(),
                this.validReferences);
  }

  public boolean structureValid() {
    return structureValid;
  }

  public boolean contractComplete() {
    return contractComplete;
  }

  public List<OntologyValidationReport.Issue> issues() {
    return issues;
  }

  /** Formal records available for later review; this is not a semantic-admission catalogue. */
  public List<OntologyRecordRef> validReferences() {
    return validReferences;
  }

  public Optional<OntologyUseResponse> response() {
    return Optional.ofNullable(response);
  }

  public Optional<OntologyUsePrerequisites.Snapshot> snapshot() {
    return Optional.ofNullable(snapshot);
  }

  /** Program-owned report projection; it deliberately excludes the raw response and prepared input. */
  public ObjectNode toJson() {
    ObjectNode result = programDiagnosticsJson();
    result.put("structureValid", structureValid);
    result.put("contractComplete", contractComplete);
    result.put(
        "semanticReviewState",
        structureValid ? "CANDIDATE_UNREVIEWED" : "STRUCTURE_INVALID");
    ArrayNode references = result.putArray("validReferenceCatalog");
    validReferences.forEach(reference -> references.add(reference.toJson()));
    result.putObject("admission").put("state", "WITHHELD");
    if (diagnosticOwners != null) {
      ArrayNode owners = result.putArray(RECORD_DIAGNOSTIC_OWNERS);
      for (int index = 0; index < issues.size(); index++) {
        OntologyRecordRef owner = diagnosticOwners.get(index);
        if (owner != null) owners.addObject().put("diagnosticIndex", index).set("recordRef", owner.toJson());
      }
    }
    return result;
  }

  /** Program metadata only; never infer an owner from a diagnostic's field position. */
  public static Map<Integer, OntologyRecordRef> recordDiagnosticOwners(
      ObjectNode report, String taskRef, com.fasterxml.jackson.databind.JsonNode response) {
    if (!report.has(RECORD_DIAGNOSTIC_OWNERS)) return Map.of();
    if (!(report.get(RECORD_DIAGNOSTIC_OWNERS) instanceof ArrayNode owners)
        || !(report.get("diagnostics") instanceof ArrayNode diagnostics)
        || response == null || !response.isObject() || !taskRef.equals(response.path("taskRef").asText()))
      throw new IllegalArgumentException("ONTOLOGY_DIAGNOSTIC_OWNER_INVALID");
    if (owners.isEmpty()) return Map.of();
    var directory = new java.util.HashSet<>(OntologyUsePrerequisites.completeRecordDirectory(
        taskRef, OntologyUseKind.valueOf(response.path("kind").asText()), (ObjectNode) response));
    Map<Integer, OntologyRecordRef> result = new LinkedHashMap<>();
    for (var row : owners) {
      var index = row.path("diagnosticIndex");var ref = row.path("recordRef");
      if (!row.isObject() || row.size() != 2 || !index.isIntegralNumber() || !index.canConvertToInt()
          || index.intValue() < 0 || index.intValue() >= diagnostics.size()
          || !ref.isObject() || ref.size() != 3 || !ref.path("taskRef").isTextual()
          || !ref.path("category").isTextual() || !ref.path("path").isTextual())
        throw new IllegalArgumentException("ONTOLOGY_DIAGNOSTIC_OWNER_INVALID");
      OntologyRecordRef owner = new OntologyRecordRef(ref.path("taskRef").asText(), ref.path("category").asText(), ref.path("path").asText());
      boolean isolated = false;
      for (var candidate : report.path("isolatedRecords")) if (owner.toJson().equals(candidate)) isolated = true;
      if (!taskRef.equals(owner.taskRef()) || !directory.contains(owner) || !isolated
          || result.putIfAbsent(index.intValue(), owner) != null)
        throw new IllegalArgumentException("ONTOLOGY_DIAGNOSTIC_OWNER_INVALID");
    }
    return Map.copyOf(result);
  }

  /** Program-owned diagnostics shared by the persisted report and its prerequisite snapshot. */
  private ObjectNode programDiagnosticsJson() {
    ObjectNode result = JSON.objectNode();
    ArrayNode diagnostics = result.putArray("diagnostics");
    for (OntologyValidationReport.Issue issue : issues) {
      ObjectNode value = diagnostics.addObject();
      value.put("layer", issue.layer());
      value.put("code", issue.code());
      put(value, "targetRef", issue.targetRef());
      ArrayNode sourceRefs = value.putArray("sourceRefs");
      issue.sourceRefs().forEach(sourceRefs::add);
      put(value, "expected", issue.expected());
      put(value, "actual", issue.actual());
      value.put("severity", issue.severity());
    }
    ArrayNode isolated = result.putArray("isolatedRecords");
    isolatedRecords.forEach(reference -> isolated.add(reference.toJson()));
    result.set("algorithmCoverage", copy(algorithmCoverage));
    result.set("callPairs", copy(callPairs));
    result.putObject("derivedOntology").set("metrics", copy(derivedMetrics));
    return result;
  }

  private static List<OntologyRecordRef> ordered(List<OntologyRecordRef> values) {
    LinkedHashSet<OntologyRecordRef> distinct = new LinkedHashSet<>(values);
    List<OntologyRecordRef> result = new ArrayList<>(distinct);
    result.sort(
        Comparator.comparing(OntologyRecordRef::taskRef)
            .thenComparing(OntologyRecordRef::category)
            .thenComparing(OntologyRecordRef::path));
    return List.copyOf(result);
  }

  private static ArrayNode copy(ArrayNode value) {
    return value == null ? JSON.arrayNode() : value.deepCopy();
  }

  private static void put(ObjectNode target, String field, String value) {
    if (value == null) target.putNull(field);
    else target.put(field, value);
  }
}
