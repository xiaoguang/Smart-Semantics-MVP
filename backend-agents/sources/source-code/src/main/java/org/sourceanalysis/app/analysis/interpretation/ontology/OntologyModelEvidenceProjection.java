package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Task-local, conservative model representation; it never changes source evidence. */
final class OntologyModelEvidenceProjection {
  static final String RULE_VERSION = "ontology-model-evidence-projection-v1";
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> PARTIAL_FIELDS = Set.of(
      "code", "count", "preparationImpact", "sourceUnitRefs", "useRefs");

  private OntologyModelEvidenceProjection() {}

  /** Projects a complete input and returns an independently owned private receipt. */
  public static Result project(ObjectNode original) {
    if (original == null || !(original.path("technicalGaps") instanceof ArrayNode gaps)
        || !original.path("task").path("taskRef").isTextual()
        || original.path("task").path("taskRef").textValue().isBlank()) {
      throw new IllegalArgumentException("ONTOLOGY_MODEL_EVIDENCE_INPUT_INVALID");
    }
    ObjectNode projected = original.deepCopy();
    ArrayNode projectedGaps = (ArrayNode) projected.path("technicalGaps");
    ArrayNode removed = JsonNodeFactory.instance.arrayNode();
    Set<String> units = inputReferences(original.path("sourceUnits"), "unitRef");
    Set<String> uses = inputReferences(original.path("uses"), "useRef");
    if (units != null && uses != null) {
      for (int index = 0; index < gaps.size(); index++) {
        JsonNode raw = gaps.get(index);
        if (!(raw instanceof ObjectNode gap) || !isPartialNavigation(gap)) continue;
        List<String> sourceRefs = uniqueStrings(gap.path("sourceUnitRefs"));
        List<String> useRefs = uniqueStrings(gap.path("useRefs"));
        if (sourceRefs == null || useRefs == null) continue;
        List<String> keptSources = sourceRefs.stream().filter(units::contains).toList();
        List<String> keptUses = useRefs.stream().filter(uses::contains).toList();
        if (keptSources.isEmpty() && keptUses.isEmpty()) continue;

        ObjectNode next = gap.deepCopy();
        next.remove("preparationImpact");
        boolean allSources = !units.isEmpty() && keptSources.size() == units.size()
            && units.containsAll(keptSources);
        if (allSources) {
          next.remove("sourceUnitRefs");
          next.put("sourceScope", "ALL_INPUT_SOURCE_UNITS");
        } else {
          next.set("sourceUnitRefs", strings(keptSources));
        }
        next.set("useRefs", strings(keptUses));
        projectedGaps.set(index, next);

        ObjectNode entry = removed.addObject();
        entry.put("gapIndex", index);
        entry.put("reason", "PARTIAL_NAVIGATION_MECHANICAL_DETAIL");
        entry.put("originalGapSha256", hash(gap));
        entry.put("projectedGapSha256", hash(next));
        int originalBytes = size(gap);
        int projectedBytes = size(next);
        entry.put("originalUtf8Bytes", originalBytes);
        entry.put("projectedUtf8Bytes", projectedBytes);
        entry.put("removedUtf8Bytes", originalBytes - projectedBytes);
        ArrayNode changes = entry.putArray("changes");
        ObjectNode impact = changes.addObject().put("field", "preparationImpact")
            .put("reason", "REDUNDANT_PARTIAL_INDEX");
        impact.set("original", gap.get("preparationImpact").deepCopy());
        if (allSources || !sourceRefs.equals(keptSources)) {
          ObjectNode sources = changes.addObject().put("field", "sourceUnitRefs")
              .put("reason", allSources ? "ALL_INPUT_SOURCE_UNITS" : "OUTSIDE_INPUT_SOURCE_UNITS");
          sources.set("original", gap.get("sourceUnitRefs").deepCopy());
          sources.set("projected", allSources ? JsonNodeFactory.instance.textNode("ALL_INPUT_SOURCE_UNITS")
              : strings(keptSources));
        }
        if (!useRefs.equals(keptUses)) {
          ObjectNode changedUses = changes.addObject().put("field", "useRefs")
              .put("reason", "OUTSIDE_INPUT_USES");
          changedUses.set("original", gap.get("useRefs").deepCopy());
          changedUses.set("projected", strings(keptUses));
        }
      }
    }
    ObjectNode receipt = JsonNodeFactory.instance.objectNode();
    receipt.put("taskRef", original.path("task").path("taskRef").textValue());
    receipt.put("ruleVersion", RULE_VERSION);
    receipt.put("originalGapsSha256", hash(gaps));
    receipt.put("projectedGapsSha256", hash(projectedGaps));
    receipt.set("removedEntries", removed);
    return new Result(projected, receipt);
  }

  private static boolean isPartialNavigation(ObjectNode gap) {
    Set<String> fields = new HashSet<>();
    gap.fieldNames().forEachRemaining(fields::add);
    JsonNode count = gap.path("count");
    return fields.equals(PARTIAL_FIELDS) && "PARTIAL_NAVIGATION".equals(gap.path("code").textValue())
        && "PARTIAL_INDEX".equals(gap.path("preparationImpact").textValue())
        && count.isIntegralNumber() && count.bigIntegerValue().signum() > 0;
  }

  private static Set<String> inputReferences(JsonNode values, String field) {
    if (!values.isArray()) return null;
    Set<String> refs = new HashSet<>();
    for (JsonNode value : values) {
      JsonNode ref = value.path(field);
      if (!value.isObject() || !ref.isTextual() || ref.textValue().isBlank()
          || !refs.add(ref.textValue())) return null;
    }
    return refs;
  }

  private static List<String> uniqueStrings(JsonNode values) {
    if (!values.isArray()) return null;
    Set<String> seen = new HashSet<>();
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || value.textValue().isBlank() || !seen.add(value.textValue())) return null;
      result.add(value.textValue());
    }
    return result;
  }

  private static ArrayNode strings(List<String> values) {
    ArrayNode result = JsonNodeFactory.instance.arrayNode();
    values.forEach(result::add);
    return result;
  }

  private static int size(JsonNode value) { return CANONICAL.encodeCanonical(value).copyToByteArray().length; }
  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  /** The trees exposed by this value cannot mutate the stored result or each other. */
  public static final class Result {
    private final ObjectNode input;
    private final ObjectNode receipt;

    private Result(ObjectNode input, ObjectNode receipt) {
      this.input = input.deepCopy();
      this.receipt = receipt.deepCopy();
    }

    public ObjectNode input() { return input.deepCopy(); }
    public ObjectNode receipt() { return receipt.deepCopy(); }
  }
}
