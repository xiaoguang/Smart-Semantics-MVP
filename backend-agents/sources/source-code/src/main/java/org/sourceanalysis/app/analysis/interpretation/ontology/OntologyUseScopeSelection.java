package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;

/** Immutable planner-level selection of saved use tasks. */
public final class OntologyUseScopeSelection {
  public record DependencyAddition(String taskRef, List<String> requiredByTaskRefs) {
    public DependencyAddition {
      requiredByTaskRefs = List.copyOf(requiredByTaskRefs);
    }
  }

  public record Gap(String code, String useRef, String detail) {}

  private final List<String> pageEntryIds;
  private final List<String> additionalEntryIds;
  private final List<String> entryIds;
  private final List<String> directTaskRefs;
  private final List<DependencyAddition> dependencyAdditions;
  private final List<String> taskRefs;
  private final List<String> excludedTaskRefs;
  private final List<Gap> gaps;
  private final ObjectNode receipt;

  OntologyUseScopeSelection(
      String sourceKey,
      String materialFingerprint,
      String sourceMapSha256,
      String manifestFingerprint,
      List<String> pageEntryIds,
      List<String> additionalEntryIds,
      List<String> entryIds,
      List<String> directTaskRefs,
      List<DependencyAddition> dependencyAdditions,
      List<String> taskRefs,
      List<String> excludedTaskRefs,
      List<Gap> gaps) {
    this.pageEntryIds = List.copyOf(pageEntryIds);
    this.additionalEntryIds = List.copyOf(additionalEntryIds);
    this.entryIds = List.copyOf(entryIds);
    this.directTaskRefs = List.copyOf(directTaskRefs);
    this.dependencyAdditions = List.copyOf(dependencyAdditions);
    this.taskRefs = List.copyOf(taskRefs);
    this.excludedTaskRefs = List.copyOf(excludedTaskRefs);
    this.gaps = List.copyOf(gaps);

    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-use-scope-selection-v1");
    value.put("sourceKey", sourceKey);
    value.put("materialFingerprint", materialFingerprint);
    value.put("sourceMapSha256", sourceMapSha256);
    value.put("manifestFingerprint", manifestFingerprint);
    addStrings(value.putArray("pageEntryIds"), this.pageEntryIds);
    addStrings(value.putArray("additionalEntryIds"), this.additionalEntryIds);
    addStrings(value.putArray("entryIds"), this.entryIds);
    addStrings(value.putArray("directTaskRefs"), this.directTaskRefs);
    ArrayNode additions = value.putArray("dependencyAdditions");
    for (DependencyAddition addition : this.dependencyAdditions) {
      ObjectNode item = additions.addObject();
      item.put("taskRef", addition.taskRef());
      addStrings(item.putArray("requiredByTaskRefs"), addition.requiredByTaskRefs());
    }
    addStrings(value.putArray("taskRefs"), this.taskRefs);
    addStrings(value.putArray("excludedTaskRefs"), this.excludedTaskRefs);
    ArrayNode gapValues = value.putArray("gaps");
    for (Gap gap : this.gaps) {
      ObjectNode item = gapValues.addObject();
      item.put("code", gap.code());
      item.put("useRef", gap.useRef());
      item.put("detail", gap.detail());
    }
    this.receipt = value;
  }

  public List<String> pageEntryIds() {
    return pageEntryIds;
  }

  public List<String> additionalEntryIds() {
    return additionalEntryIds;
  }

  public List<String> entryIds() {
    return entryIds;
  }

  public List<String> directTaskRefs() {
    return directTaskRefs;
  }

  public List<DependencyAddition> dependencyAdditions() {
    return dependencyAdditions;
  }

  public List<String> taskRefs() {
    return taskRefs;
  }

  public List<String> excludedTaskRefs() {
    return excludedTaskRefs;
  }

  public List<Gap> gaps() {
    return gaps;
  }

  /** Discovery coverage warnings do not invalidate the identities of already selected tasks. */
  public boolean hasBlockingGaps() {
    return gaps.stream().anyMatch(gap -> isBlockingGapCode(gap.code()));
  }

  /** Shared by fresh selection and frozen receipt verification; unknown reasons remain blocking. */
  public static boolean isBlockingGapCode(String code) {
    return code == null || !java.util.Set.of(
        "TECHNICAL_DISCOVERY_UNCONFIRMED", "TECHNICAL_DISCOVERY_SCOPE_UNRECORDED", "TECHNICAL_FRONTEND_DISABLED")
        .contains(code);
  }

  /** Exact wire validation for the same scope-gap field in frozen configs and stored checkpoints. */
  public static boolean hasBlockingGaps(JsonNode values) {
    if (values == null || !values.isArray()) return true;
    for (JsonNode gap : values) {
      java.util.Set<String> fields = new java.util.HashSet<>();
      gap.fieldNames().forEachRemaining(fields::add);
      if (!gap.isObject() || !fields.equals(java.util.Set.of("code", "useRef", "detail"))
          || !gap.path("code").isTextual() || !gap.path("useRef").isTextual() || !gap.path("detail").isTextual()
          || isBlockingGapCode(gap.path("code").asText())) return true;
    }
    return false;
  }

  public ObjectNode receipt() {
    return receipt.deepCopy();
  }

  private static void addStrings(ArrayNode array, List<String> values) {
    values.forEach(array::add);
  }
}
