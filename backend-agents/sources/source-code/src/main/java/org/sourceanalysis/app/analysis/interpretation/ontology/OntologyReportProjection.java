package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Program-owned report projections derived from the current response and frozen packet input. */
final class OntologyReportProjection {
  private static final Set<String> USE_EFFECTS =
      Set.of("READ", "COMPARE", "RETURN", "DISPLAY", "PERSIST");
  private static final Set<String> ASSIGNMENT_EFFECTS =
      Set.of("ASSIGN", "ACCUMULATE", "OVERWRITE", "WRITE", "DECLARE");

  private OntologyReportProjection() {}

  static Projection project(ObjectNode response, ObjectNode input) {
    Sources sources = new Sources(input);
    ArrayNode resolved = JsonNodeFactory.instance.arrayNode();
    Map<String, ResolvedSelection> resolvedByRef = new LinkedHashMap<>();
    for (JsonNode item : values(response, "evidenceSelections")) {
      ResolvedSelection selection = sources.resolve(item);
      if (selection == null
          || resolvedByRef.putIfAbsent(selection.selectionRef(), selection) != null) {
        continue;
      }
      ObjectNode row = resolved.addObject();
      row.put("selectionRef", selection.selectionRef());
      row.put("materialRef", selection.materialRef());
      row.put("useRef", selection.useRef());
      row.put("locationRef", selection.locationRef());
      row.put("startOffsetUtf16", selection.startOffsetUtf16());
      row.put("lengthUtf16", selection.lengthUtf16());
    }
    return new Projection(resolved, quantities(response, sources, resolvedByRef));
  }

  private static ArrayNode quantities(
      ObjectNode response, Sources sources, Map<String, ResolvedSelection> resolvedSelections) {
    Map<String, String> factSelections = new LinkedHashMap<>();
    for (JsonNode fact : values(response, "facts")) {
      String factRef = identifier(fact, "factRef", "localId");
      if (!factRef.isEmpty()) {
        factSelections.putIfAbsent(factRef, text(fact, "evidenceSelectionRef"));
      }
    }

    Map<String, JsonNode> stages = new LinkedHashMap<>();
    for (JsonNode stage : values(response, "valueStages")) {
      String stageRef = identifier(stage, "localId", "stageRef");
      if (!stageRef.isEmpty()) {
        stages.putIfAbsent(stageRef, stage);
      }
    }

    Map<String, LinkedHashSet<String>> reviewedLocations = new LinkedHashMap<>();
    Map<String, LinkedHashSet<String>> locationKinds = new LinkedHashMap<>();
    for (JsonNode review : values(response, "locationReviews")) {
      String locationRef = text(review, "locationRef");
      if (!sources.locations.containsKey(locationRef)) {
        continue;
      }
      LinkedHashSet<String> kinds =
          locationKinds.computeIfAbsent(locationRef, ignored -> new LinkedHashSet<>());
      for (JsonNode kind : values(review, "effectKinds")) {
        if (kind.isTextual()) {
          kinds.add(kind.textValue());
        }
      }
      for (JsonNode quantity : values(review, "quantityRefs")) {
        if (quantity.isTextual()) {
          reviewedLocations
              .computeIfAbsent(quantity.textValue(), ignored -> new LinkedHashSet<>())
              .add(locationRef);
        }
      }
    }

    ArrayNode rows = JsonNodeFactory.instance.arrayNode();
    JsonNode ontology = response.path("ontology");
    for (JsonNode measure : values(ontology, "measures")) {
      String quantityRef = identifier(measure, "localId", "measureRef");
      LinkedHashSet<String> sourceLocations = new LinkedHashSet<>();
      for (JsonNode sourceFact : values(measure, "factRefs")) {
        if (!sourceFact.isTextual()) {
          continue;
        }
        ResolvedSelection selection =
            resolvedSelections.get(factSelections.get(sourceFact.textValue()));
        if (selection != null
            && selection.locationRef() != null
            && !selection.locationRef().isBlank()) {
          sourceLocations.add(selection.locationRef());
        }
      }

      LinkedHashSet<String> effectedLocations = new LinkedHashSet<>();
      effectedLocations.addAll(reviewedLocations.getOrDefault(quantityRef, new LinkedHashSet<>()));
      for (JsonNode stageRef : values(measure, "stageRefs")) {
        if (!stageRef.isTextual()) {
          continue;
        }
        JsonNode stage = stages.get(stageRef.textValue());
        if (stage == null) {
          continue;
        }
        for (JsonNode location : values(stage, "effectLocationRefs")) {
          if (location.isTextual() && sources.locations.containsKey(location.textValue())) {
            effectedLocations.add(location.textValue());
          }
        }
      }

      LinkedHashSet<String> assignmentLocations = new LinkedHashSet<>();
      sourceLocations.addAll(effectedLocations);
      LinkedHashSet<String> useLocations = new LinkedHashSet<>();
      LinkedHashSet<String> unclassifiedLocations = new LinkedHashSet<>();
      for (String locationRef : effectedLocations) {
        Set<String> kinds = locationKinds.get(locationRef);
        if (kinds == null || kinds.isEmpty()) {
          unclassifiedLocations.add(locationRef);
          continue;
        }
        for (String kind : kinds) {
          if (USE_EFFECTS.contains(kind)) {
            useLocations.add(locationRef);
          } else if (ASSIGNMENT_EFFECTS.contains(kind)) {
            assignmentLocations.add(locationRef);
          } else {
            unclassifiedLocations.add(locationRef);
          }
        }
      }

      ObjectNode row = rows.addObject();
      row.put("quantityRef", quantityRef);
      refs(row.putArray("sourceLocationRefs"), sourceLocations);
      refs(row.putArray("assignmentLocationRefs"), assignmentLocations);
      refs(row.putArray("useLocationRefs"), useLocations);
      refs(row.putArray("unclassifiedLocationRefs"), unclassifiedLocations);
    }
    return rows;
  }

  private static void refs(ArrayNode target, Iterable<String> refs) {
    refs.forEach(target::add);
  }

  private static String identifier(JsonNode value, String first, String second) {
    String result = text(value, first);
    return result.isEmpty() ? text(value, second) : result;
  }

  private static ArrayNode values(JsonNode value, String field) {
    JsonNode found = value == null ? null : value.get(field);
    return found instanceof ArrayNode array ? array : JsonNodeFactory.instance.arrayNode();
  }

  private static String text(JsonNode value, String field) {
    JsonNode found = value == null ? null : value.get(field);
    return found != null && found.isTextual() ? found.textValue() : "";
  }

  record Projection(ArrayNode resolvedSelections, ArrayNode derivedQuantityLocations) {
    static Projection empty() {
      return new Projection(
          JsonNodeFactory.instance.arrayNode(), JsonNodeFactory.instance.arrayNode());
    }
  }

  private record ResolvedSelection(
      String selectionRef,
      String materialRef,
      String useRef,
      String locationRef,
      int startOffsetUtf16,
      int lengthUtf16) {}

  private static final class Sources {
    final Map<String, String> bodies = new LinkedHashMap<>();
    final Map<String, JsonNode> materials = new LinkedHashMap<>();
    final Map<String, JsonNode> uses = new LinkedHashMap<>();
    final Map<String, JsonNode> locations = new LinkedHashMap<>();

    Sources(ObjectNode input) {
      for (JsonNode body : values(input, "bodies")) {
        bodies.put(text(body, "bodyRef"), text(body, "exactText"));
      }
      for (JsonNode material : values(input, "materials")) {
        materials.put(text(material, "materialRef"), material);
      }
      for (JsonNode use : values(input, "uses")) {
        uses.put(text(use, "useRef"), use);
      }
      for (JsonNode location : values(input, "sourceLocations")) {
        locations.put(text(location, "locationRef"), location);
      }
    }

    ResolvedSelection resolve(JsonNode item) {
      String selectionRef = text(item, "selectionRef");
      String materialRef = text(item, "materialRef");
      String useRef = text(item, "useRef");
      JsonNode location = item.get("locationRef");
      boolean missingLocation = location != null && location.isNull();
      String locationRef = missingLocation ? null : text(item, "locationRef");
      String quote = text(item, "quote");
      if (selectionRef.isEmpty()
          || quote.isEmpty()
          || !materials.containsKey(materialRef)
          || !uses.containsKey(useRef)
          || (missingLocation
              ? !materialUseOwned(materialRef, useRef)
              : (!locations.containsKey(locationRef)
                  || !compatible(materialRef, useRef, locationRef)))) {
        return null;
      }
      String body = body(materialRef);
      if (body == null) {
        return null;
      }
      List<Integer> matches =
          matches(body, quote, missingLocation ? null : locations.get(locationRef));
      int start;
      if (matches.size() == 1) {
        start = matches.get(0);
      } else if (matches.size() > 1) {
        start = contextMatch(body, quote, text(item, "context"), matches);
      } else {
        start = -1;
      }
      return start < 0
          ? null
          : new ResolvedSelection(
              selectionRef, materialRef, useRef, locationRef, start, quote.length());
    }

    private String body(String materialRef) {
      JsonNode material = materials.get(materialRef);
      return material == null ? null : bodies.get(text(material, "bodyRef"));
    }

    private boolean compatible(String materialRef, String useRef, String locationRef) {
      JsonNode location = locations.get(locationRef);
      if (location == null || !useOwns(useRef, materialRef)) {
        return false;
      }
      String locationMaterial = text(location, "materialRef");
      String locationUse = text(location, "useRef");
      return (locationMaterial.isEmpty() || materialRef.equals(locationMaterial))
          && (locationUse.isEmpty() || useRef.equals(locationUse));
    }

    private boolean materialUseOwned(String materialRef, String useRef) {
      JsonNode use = uses.get(useRef);
      return use != null
          && useOwns(useRef, materialRef)
          && (!text(use, "materialRef").isEmpty() || !values(use, "materialRefs").isEmpty());
    }

    private boolean useOwns(String useRef, String materialRef) {
      JsonNode use = uses.get(useRef);
      if (use == null) {
        return false;
      }
      String single = text(use, "materialRef");
      if (!single.isEmpty() && !materialRef.equals(single)) {
        return false;
      }
      ArrayNode many = values(use, "materialRefs");
      if (many.isEmpty()) {
        return true;
      }
      for (JsonNode value : many) {
        if (materialRef.equals(value.asText())) {
          return true;
        }
      }
      return false;
    }

    private static List<Integer> matches(String body, String quote, JsonNode location) {
      int start = offset(location);
      if (start < 0 || start > body.length()) {
        return List.of();
      }
      int length = length(location, body.length() - start);
      long end = (long) start + length;
      if (length < 0 || end < start || end > body.length()) {
        return List.of();
      }
      List<Integer> found = new ArrayList<>();
      for (int at = body.indexOf(quote); at >= 0; at = body.indexOf(quote, at + 1)) {
        if (at >= start && (long) at + quote.length() <= end) {
          found.add(at);
        }
      }
      return found;
    }

    private static int contextMatch(
        String body, String quote, String context, List<Integer> matches) {
      if (context.isEmpty()) {
        return -1;
      }
      int selected = -1;
      for (int contextAt = body.indexOf(context);
          contextAt >= 0;
          contextAt = body.indexOf(context, contextAt + 1)) {
        long contextEnd = (long) contextAt + context.length();
        for (int quoteAt : matches) {
          if (quoteAt >= contextAt && (long) quoteAt + quote.length() <= contextEnd) {
            if (selected >= 0) {
              return -1;
            }
            selected = quoteAt;
          }
        }
      }
      return selected;
    }

    private static int offset(JsonNode location) {
      JsonNode range = range(location);
      return range == null ? 0 : range.path("startOffsetUtf16").asInt(0);
    }

    private static int length(JsonNode location, int fallback) {
      JsonNode range = range(location);
      return range == null ? fallback : range.path("lengthUtf16").asInt(fallback);
    }

    private static JsonNode range(JsonNode location) {
      JsonNode nested = location == null ? null : location.path("sourceRange");
      return nested != null && nested.isObject() ? nested : location;
    }
  }
}
