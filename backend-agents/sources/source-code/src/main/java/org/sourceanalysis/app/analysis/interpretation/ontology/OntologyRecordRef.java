package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;

/** A typed address of one actual record in a parsed use-first response. */
public record OntologyRecordRef(String taskRef, String category, String path) {
  static final List<String> CATEGORIES =
      List.of(
          "entities",
          "identities",
          "properties",
          "relations",
          "actions",
          "rules",
          "processes",
          "processSteps",
          "dimensions",
          "measures",
          "metrics",
          "sourceObservations",
          "reference",
          "handoff",
          "linkAssessment",
          "typeCorrespondences",
          "sourceEffects",
          "queryResults",
          "queryFilters",
          "queryJoins",
          "queryGroups",
          "calls",
          "arguments",
          "transforms",
          "branches",
          "algorithmCoverage",
          "quantityComparisons",
          "valueStages",
          "valueSummaries",
          "stateEffects");

  public OntologyRecordRef {
    requireText(taskRef, "taskRef");
    requireText(category, "category");
    requireText(path, "path");
    if (!CATEGORIES.contains(category)) {
      throw new IllegalArgumentException("unknown ontology record category: " + category);
    }
    if (!isCanonicalPointer(path)) {
      throw new IllegalArgumentException("record path is not a canonical JSON Pointer: " + path);
    }
  }

  /** Returns a detached JSON representation for a model input or persisted prerequisite. */
  public ObjectNode toJson() {
    return JsonNodeFactory.instance
        .objectNode()
        .put("taskRef", taskRef)
        .put("category", category)
        .put("path", path);
  }

  public static boolean isCanonicalPointer(String candidate) {
    if (candidate == null || candidate.isEmpty() || candidate.charAt(0) != '/') return false;
    String[] tokens = candidate.substring(1).split("/", -1);
    for (String token : tokens) {
      for (int index = 0; index < token.length(); index++) {
        if (token.charAt(index) == '~') {
          if (index + 1 >= token.length()) return false;
          char escaped = token.charAt(++index);
          if (escaped != '0' && escaped != '1') return false;
        }
      }
    }
    return true;
  }

  static List<String> pointerTokens(String pointer) {
    if (!isCanonicalPointer(pointer)) {
      throw new IllegalArgumentException("record path is not a canonical JSON Pointer: " + pointer);
    }
    return java.util.Arrays.stream(pointer.substring(1).split("/", -1))
        .map(OntologyRecordRef::unescapePointerToken)
        .toList();
  }

  private static String unescapePointerToken(String token) {
    StringBuilder result = new StringBuilder();
    for (int index = 0; index < token.length(); index++) {
      char current = token.charAt(index);
      if (current == '~') {
        char escaped = token.charAt(++index);
        result.append(escaped == '0' ? '~' : '/');
      } else {
        result.append(current);
      }
    }
    return result.toString();
  }

  private static void requireText(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " must be nonblank");
    }
  }
}
