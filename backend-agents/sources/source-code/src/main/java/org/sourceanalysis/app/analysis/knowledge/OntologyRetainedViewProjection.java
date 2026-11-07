package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Finite presentation operations over an already authenticated retained review. */
final class OntologyRetainedViewProjection {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final Set<String> REF_ARRAYS =
      Set.of(
          "owners",
          "targets",
          "operands",
          "contentRefs",
          "contentRecordRefs",
          "relationRefs",
          "recordRefs",
          "catalogRefs",
          "graphicalRecordRefs",
          "objects",
          "members",
          "nodeRefs",
          "coreNodeRefs",
          "sourceObjects",
          "coreObjects",
          "referenceObjectRefs",
          "mainObjectRefs",
          "supportObjectRefs",
          "observationRefs",
          "contextRefs",
          "technicalRefs",
          "appliesTo",
          "actorRefs",
          "actionRefs",
          "intermediateRefs",
          "path",
          "omittedRefs",
          "contentRelationRefs",
          "omittedRelationRefs");
  private static final Set<String> REF_FIELDS =
      Set.of(
          "from",
          "to",
          "originalFrom",
          "originalTo",
          "target",
          "object",
          "contentParent",
          "referenceFrom",
          "referenceTo",
          "flowFrom",
          "flowTo",
          "recordRef");

  private OntologyRetainedViewProjection() {}

  /** Package-private: created by the physical importer only after source/decision verification. */
  static final class VerifiedRetainedViewContext {
    final ObjectNode original, presentation, relations, content, isolated, literal, typeDecisions;
    final ArrayNode bindings, meanings, operations;

    VerifiedRetainedViewContext(
        ObjectNode original,
        ObjectNode presentation,
        ObjectNode relations,
        ObjectNode content,
        ObjectNode isolated,
        ObjectNode literal,
        ArrayNode bindings,
        ArrayNode meanings,
        ArrayNode operations,
        ObjectNode typeDecisions) {
      this.original = original.deepCopy();
      this.presentation = presentation.deepCopy();
      this.relations = relations.deepCopy();
      this.content = content.deepCopy();
      this.isolated = isolated.deepCopy();
      this.literal = literal.deepCopy();
      this.bindings = bindings.deepCopy();
      this.meanings = meanings.deepCopy();
      this.operations = operations.deepCopy();
      this.typeDecisions = typeDecisions.deepCopy();
    }
  }

  static ObjectNode derive(VerifiedRetainedViewContext context) {
    ObjectNode result = JSON.objectNode().put("schemaVersion", "ontology-derived-view-v1");
    ArrayNode aliases = result.putArray("aliases"),
        evidence = result.putArray("memberEvidence"),
        issues = result.putArray("issues"),
        dispositions = result.putArray("dispositions");
    Map<String, String> replacements = new HashMap<>();
    Set<String> removed = new HashSet<>();
    if (has(context, "REVIEWED_RELATION_DISPLAY_GROUPS", "relationGroups", null)) {
      applyRelationGroups(
          context.original,
          context.relations.path("groups"),
          "body",
          replacements,
          aliases,
          dispositions);
    }
    if (has(context, "REVIEWED_CONTENT_GROUP", "contentGroup", null)) {
      applyContent(context.original, context.content, replacements, evidence, dispositions);
    }
    if (has(context, "QUARANTINE_RECORD", "recordDispositions", null)) {
      for (JsonNode item : context.isolated.path("records")) {
        String id = item.path("id").asText();
        JsonNode original = find(context.original.path("records"), id);
        boolean valid =
            "ISOLATE_CONTRADICTORY_FIELD_KEEP_EXISTING_CORRECT_SIBLINGS"
                    .equals(context.isolated.path("decision").asText())
                && !id.isBlank()
                && item.equals(original);
        receipt(dispositions, "QUARANTINE_RECORD", valid, id);
        if (valid) {
          removed.add(id);
          evidence
              .addObject()
              .put("authority", "FINITE_SOURCE_REVIEW")
              .set("originalRecord", item.deepCopy());
        }
      }
    }
    ObjectNode effective = (ObjectNode) rewrite(context.original, "", replacements, removed);
    applyCanonicalContent(effective, context.original, context.content, replacements);
    filterRootRecords(effective, replacements, removed);
    if (has(context, "REVIEWED_RELATION_DISPLAY_GROUPS", "relationGroups", null)) {
      applyRelationGroups(
          effective,
          context.relations.path("postContentIdentityGroups"),
          "normalizedBody",
          replacements,
          aliases,
          dispositions);
      effective = (ObjectNode) rewrite(effective, "", replacements, removed);
      filterRootRecords(effective, replacements, removed);
    }
    for (String field : List.of("objects", "records", "relations"))
      dedupKnownReferences(effective.path(field));
    for (String field : List.of("scopes", "scenarios")) {
      for (JsonNode page : effective.path(field)) {
        uniqueTextArray(page.path("objects"));
        for (String key : List.of("relationRefs", "objects", "sourceObjects", "coreObjects"))
          uniqueTextArray(page.path("view").path(key));
      }
    }
    projectGraphs(effective, context.original, replacements, removed, evidence);
    if (has(context, "LITERAL_SOURCE_INPUTS", "literalSavedInputs", null)) {
      ObjectNode table = effective.putArray("savedInputTables").addObject();
      table.put("ownerId", context.literal.path("ownerId").asText());
      ArrayNode columns = table.putArray("columns");
      for (JsonNode column : context.literal.path("columns")) {
        if (column.path("title").isTextual() && column.path("key").isTextual())
          columns
              .addObject()
              .put("title", column.path("title").asText())
              .put("key", column.path("key").asText());
      }
      evidence
          .addObject()
          .put("authority", "FINITE_SOURCE_REVIEW")
          .set("literalSource", context.literal.deepCopy());
      receipt(
          dispositions, "LITERAL_SOURCE_INPUTS", true, context.literal.path("ownerId").asText());
    }
    ObjectNode presentation =
        context.presentation.path("data").isObject()
            ? ((ObjectNode) context.presentation.path("data")).deepCopy()
            : context.presentation.deepCopy();
    prepareDisplayRows(presentation, evidence);
    applyBindings(context, effective, presentation, evidence, dispositions);
    applyMeanings(context, presentation, evidence, dispositions);
    applyTypeViewGroup(context, presentation, evidence, dispositions);
    result.set("effectiveCatalog", effective);
    result.set("presentationData", presentation);
    return result;
  }

  private static void applyRelationGroups(
      ObjectNode original,
      JsonNode groups,
      String bodyField,
      Map<String, String> replacements,
      ArrayNode aliases,
      ArrayNode dispositions) {
    for (JsonNode group : groups) {
      String canonical = group.path("canonical").asText();
      JsonNode members = group.path("members"), expected = group.path(bodyField);
      boolean valid = members.isArray() && members.size() > 1 && expected.isObject();
      boolean contains = false;
      Set<String> seen = new HashSet<>();
      for (JsonNode member : members) {
        String id = member.asText();
        contains |= canonical.equals(id);
        JsonNode record = find(original.path("relations"), id);
        if (!member.isTextual() || !seen.add(id) || !(record instanceof ObjectNode object)) {
          valid = false;
          continue;
        }
        ObjectNode body = object.deepCopy();
        body.remove("id");
        if (!body.equals(expected) || replacements.containsKey(id)) valid = false;
      }
      valid &= contains;
      receipt(dispositions, "REVIEWED_RELATION_DISPLAY_GROUPS", valid, canonical);
      if (!valid) continue;
      ObjectNode alias = aliases.addObject().put("kind", "relations").put("canonical", canonical);
      alias.set("members", members.deepCopy());
      for (JsonNode member : members)
        if (!canonical.equals(member.asText())) replacements.put(member.asText(), canonical);
    }
  }

  private static void applyContent(
      ObjectNode original,
      ObjectNode decision,
      Map<String, String> replacements,
      ArrayNode evidence,
      ArrayNode dispositions) {
    String canonical = decision.path("canonical").asText(),
        parent = decision.path("parent").asText();
    JsonNode members = decision.path("members");
    boolean valid =
        members.isArray()
            && members.size() > 1
            && "GROUP_CONTENT_VIEWS_ONLY".equals(decision.path("decision").asText())
            && !parent.isBlank();
    boolean hasCanonical = false;
    Set<String> seen = new HashSet<>();
    for (JsonNode member : members) {
      String id = member.asText();
      JsonNode object = find(original.path("objects"), id);
      hasCanonical |= canonical.equals(id);
      if (!member.isTextual()
          || !seen.add(id)
          || !object.isObject()
          || !"CONTENT".equals(object.path("displayRole").asText())
          || !parent.equals(object.path("contentParent").asText())
          || replacements.containsKey(id)) valid = false;
    }
    valid &= hasCanonical;
    receipt(dispositions, "REVIEWED_CONTENT_GROUP", valid, canonical);
    if (!valid) return;
    for (JsonNode member : members) {
      String id = member.asText();
      evidence
          .addObject()
          .put("authority", "FINITE_SOURCE_REVIEW")
          .set("originalContent", find(original.path("objects"), id).deepCopy());
      if (!canonical.equals(id)) replacements.put(id, canonical);
    }
  }

  private static void applyCanonicalContent(
      ObjectNode effective,
      ObjectNode original,
      ObjectNode decision,
      Map<String, String> replacements) {
    String canonical = decision.path("canonical").asText();
    JsonNode members = decision.path("members");
    if (!members.isArray() || members.size() < 2) return;
    boolean active = false;
    for (JsonNode member : members)
      if (canonical.equals(replacements.get(member.asText()))) active = true;
    if (!active) return;
    for (String category : List.of("objects", "records")) {
      JsonNode canonicalObject = find(effective.path(category), canonical);
      if (!(canonicalObject instanceof ObjectNode target)) continue;
      ArrayNode facets = JSON.arrayNode();
      for (JsonNode member : members)
        facets.add(find(original.path("objects"), member.asText()).deepCopy());
      target.set("definitionFacets", facets);
      for (String field : List.of("properties", "contentRecordRefs", "relationRefs")) {
        ArrayNode merged = JSON.arrayNode();
        for (JsonNode member : members)
          for (JsonNode value : find(original.path("objects"), member.asText()).path(field))
            merged.add(rewrite(value, field, replacements, Set.of()));
        if (!"properties".equals(field)) uniqueTextArray(merged);
        if (!merged.isEmpty() || target.has(field)) target.set(field, merged);
      }
    }
  }

  private static void filterRootRecords(
      ObjectNode effective, Map<String, String> aliases, Set<String> removed) {
    for (String field : List.of("records", "objects", "relations")) {
      JsonNode value = effective.path(field);
      if (!(value instanceof ArrayNode array)) continue;
      ArrayNode retained = JSON.arrayNode();
      for (JsonNode row : array) {
        String id = row.path("id").asText();
        if (!removed.contains(id) && !aliases.containsKey(id)) retained.add(row);
      }
      array.removeAll();
      array.addAll(retained);
    }
  }

  private static void projectGraphs(
      ObjectNode effective,
      ObjectNode original,
      Map<String, String> aliases,
      Set<String> removed,
      ArrayNode evidence) {
    if (original.path("overviewGraph").isObject())
      effective.set(
          "overviewGraph",
          projectGraph((ObjectNode) original.path("overviewGraph"), aliases, removed, evidence));
    for (String category : List.of("scopes", "scenarios")) {
      JsonNode before = original.path(category), after = effective.path(category);
      if (!before.isArray() || !after.isArray() || before.size() != after.size()) continue;
      for (int i = 0; i < before.size(); i++) {
        JsonNode sourceGraph = before.get(i).path("view").path("graph"),
            targetView = after.get(i).path("view");
        if (sourceGraph instanceof ObjectNode graph && targetView instanceof ObjectNode view) {
          view.set("graph", projectGraph(graph, aliases, removed, evidence));
        }
        if (targetView instanceof ObjectNode view) {
          for (String key : List.of("recordRefs", "catalogRefs", "graphicalRecordRefs"))
            uniqueTextArray(view.path(key));
        }
        uniqueTextArray(after.get(i).path("records"));
      }
    }
  }

  private static ObjectNode projectGraph(
      ObjectNode original, Map<String, String> aliases, Set<String> removed, ArrayNode evidence) {
    ObjectNode graph = (ObjectNode) rewrite(original, "graph", aliases, removed);
    for (String field :
        List.of(
            "nodeRefs",
            "coreNodeRefs",
            "omittedRefs",
            "contentRelationRefs",
            "omittedRelationRefs")) {
      uniqueTextArray(graph.path(field));
    }
    if (!original.path("edges").isArray()) return graph;
    ArrayNode output = JSON.arrayNode();
    Set<JsonNode> bodies = new java.util.LinkedHashSet<>();
    for (JsonNode value : original.path("edges")) {
      if (!(value instanceof ObjectNode edge))
        throw new IllegalArgumentException("unsupported graph edge");
      evidence
          .addObject()
          .put("authority", "HISTORICAL_VIEW")
          .set("originalGraphEdge", edge.deepCopy());
      if (removed.contains(edge.path("recordRef").asText())
          || removed.contains(edge.path("from").asText())
          || removed.contains(edge.path("to").asText())) continue;
      ObjectNode projected = (ObjectNode) rewrite(edge, "", aliases, removed);
      ObjectNode body = projected.deepCopy();
      body.remove("id");
      if (bodies.add(body)) output.add(projected);
    }
    graph.set("edges", output);
    return graph;
  }

  private static void uniqueTextArray(JsonNode node) {
    if (!(node instanceof ArrayNode array)) return;
    Set<String> seen = new java.util.LinkedHashSet<>();
    ArrayNode values = JSON.arrayNode();
    for (JsonNode value : array) {
      if (!value.isTextual() || seen.add(value.asText())) values.add(value);
    }
    array.removeAll();
    array.addAll(values);
  }

  private static void dedupKnownReferences(JsonNode node) {
    if (node instanceof ObjectNode object) {
      object
          .fields()
          .forEachRemaining(
              field -> {
                if ("definitionFacets".equals(field.getKey())) return;
                if (REF_ARRAYS.contains(field.getKey())
                    && !Set.of("path", "operands", "intermediateRefs").contains(field.getKey())) {
                  uniqueTextArray(field.getValue());
                }
                dedupKnownReferences(field.getValue());
              });
    } else if (node.isArray()) for (JsonNode child : node) dedupKnownReferences(child);
  }

  private static String canonical(String value, Map<String, String> aliases) {
    Set<String> seen = new HashSet<>();
    String result = value;
    while (aliases.containsKey(result)) {
      if (!seen.add(result)) throw new IllegalArgumentException("reviewed alias cycle");
      result = aliases.get(result);
    }
    return result;
  }

  private static JsonNode rewrite(
      JsonNode node, String field, Map<String, String> aliases, Set<String> removed) {
    if ("definitionFacets".equals(field)) return node.deepCopy();
    if (node instanceof ObjectNode object) {
      ObjectNode copy = JSON.objectNode();
      object
          .fields()
          .forEachRemaining(
              e -> {
                String childField = "contextGroups".equals(field) ? "recordRefs" : e.getKey();
                if ("contextGroups".equals(field) && !e.getValue().isArray()) {
                  throw new IllegalArgumentException("unsupported context-group references");
                }
                copy.set(e.getKey(), rewrite(e.getValue(), childField, aliases, removed));
              });
      return copy;
    }
    if (node instanceof ArrayNode array) {
      ArrayNode copy = JSON.arrayNode();
      for (JsonNode value : array) {
        if (REF_ARRAYS.contains(field) && value.isTextual()) {
          if (!removed.contains(value.asText())) copy.add(canonical(value.asText(), aliases));
        } else if (!value.isObject() || !removed.contains(value.path("id").asText())) {
          copy.add(rewrite(value, field, aliases, removed));
        }
      }
      return copy;
    }
    if (node.isTextual() && REF_FIELDS.contains(field))
      return JSON.textNode(canonical(node.asText(), aliases));
    return node.deepCopy();
  }

  private static void prepareDisplayRows(ObjectNode presentation, ArrayNode evidence) {
    JsonNode views = presentation.path("typeViews");
    for (int i = 0; i < views.size(); i++) {
      JsonNode item = views.get(i);
      if (!(item instanceof ObjectNode view) || view.has("displayProperties")) continue;
      ArrayNode display = view.putArray("displayProperties");
      JsonNode facets = view.path("facets");
      for (int j = 0; j < facets.size(); j++) {
        JsonNode properties = facets.get(j).path("properties");
        for (int k = 0; k < properties.size(); k++) {
          if (!(properties.get(k) instanceof ObjectNode property)) continue;
          ObjectNode projected = property.deepCopy();
          projected.put("rawPointer", "/data/typeViews/" + i + "/facets/" + j + "/properties/" + k);
          display.add(projected);
          evidence
              .addObject()
              .put("authority", "HISTORICAL_VIEW")
              .set("originalFacetProperty", property.deepCopy());
        }
      }
    }
  }

  private static void applyTypeViewGroup(
      VerifiedRetainedViewContext context,
      ObjectNode presentation,
      ArrayNode evidence,
      ArrayNode dispositions) {
    if (!has(context, "REVIEWED_TYPE_DISPLAY_GROUP", "typeViewDecisions", null)) return;
    JsonNode decision = context.typeDecisions.path("reviewed-type-view-decision.json");
    JsonNode members = decision.path("members"), views = presentation.path("typeViews");
    String canonical = decision.path("canonicalKey").asText();
    boolean valid =
        "GROUP_TYPE_VIEWS_ONLY".equals(decision.path("decision").asText())
            && members.isArray()
            && members.size() > 1
            && views.isArray();
    Map<String, ObjectNode> found = new HashMap<>();
    for (JsonNode view : views)
      if (view instanceof ObjectNode object) {
        String id = object.path("id").asText(object.path("key").asText());
        if (found.putIfAbsent(id, object) != null) valid = false;
      }
    Set<String> ids = new HashSet<>();
    boolean everyMemberVisible = true;
    for (JsonNode member : members) {
      if (!member.isTextual() || !ids.add(member.asText())) valid = false;
      if (!found.containsKey(member.asText())) everyMemberVisible = false;
    }
    valid &= ids.contains(canonical) && found.containsKey(canonical);
    if (valid && !everyMemberVisible) {
      JsonNode receipt = context.typeDecisions.path("record-rebinding-receipt.json");
      JsonNode originalRecords = context.typeDecisions.path("original-records.json");
      JsonNode originalViews = context.presentation.path("data").path("typeViews");
      JsonNode originalView = findByIdOrKey(originalViews, canonical);
      valid =
          !receipt.path("formalSameApplied").asBoolean(true)
              && !receipt.path("canonicalPublicationModified").asBoolean(true)
              && receipt.path("allOriginalObjectFacetsRetained").asBoolean(false)
              && receipt.path("rewrites").isArray()
              && originalView.isObject();
      for (String id : ids) {
        JsonNode original = findByIdOrKey(originalRecords.path("objects"), id);
        JsonNode facet = findByIdOrKey(originalView.path("facets"), id);
        if (!original.isObject() || !original.equals(facet)) valid = false;
      }
      receipt(dispositions, "REVIEWED_TYPE_DISPLAY_GROUP", valid, canonical);
      if (valid)
        for (String id : ids)
          evidence
              .addObject()
              .put("authority", "FINITE_SOURCE_REVIEW")
              .set(
                  "originalTypeView",
                  findByIdOrKey(originalRecords.path("objects"), id).deepCopy());
      return;
    }
    valid &= everyMemberVisible;
    receipt(dispositions, "REVIEWED_TYPE_DISPLAY_GROUP", valid, canonical);
    if (!valid) return;
    ObjectNode target = found.get(canonical);
    ArrayNode facets = target.withArray("facets");
    for (JsonNode member : members) {
      ObjectNode view = found.get(member.asText());
      evidence
          .addObject()
          .put("authority", "FINITE_SOURCE_REVIEW")
          .set("originalTypeView", view.deepCopy());
      if (!canonical.equals(member.asText()))
        for (JsonNode facet : view.path("facets")) facets.add(facet.deepCopy());
    }
    ArrayNode retained = JSON.arrayNode();
    for (JsonNode view : views) {
      String id = view.path("id").asText(view.path("key").asText());
      if (!ids.contains(id) || canonical.equals(id)) retained.add(view);
    }
    ((ArrayNode) views).removeAll();
    ((ArrayNode) views).addAll(retained);
  }

  private static void applyBindings(
      VerifiedRetainedViewContext context,
      ObjectNode effective,
      ObjectNode presentation,
      ArrayNode evidence,
      ArrayNode dispositions) {
    for (int i = 0; i < context.bindings.size(); i++) {
      JsonNode binding = context.bindings.get(i);
      boolean isDefinition = has(context, "BIND_EXISTING_DEFINITION", "ownerBindings", i);
      boolean isLiteral = has(context, "LITERAL_SOURCE_OBSERVATION", "ownerBindings", i);
      if (!isDefinition && !isLiteral) continue;
      String path = binding.path("rawPointer").asText();
      JsonNode before = context.presentation.at(path);
      String[] parts = path.split("/", -1);
      boolean valid =
          parts.length == 8
              && "data".equals(parts[1])
              && "typeViews".equals(parts[2])
              && "facets".equals(parts[4])
              && "properties".equals(parts[6])
              && before.isObject()
              && before.equals(binding.path("before"))
              && before.path("key").asText().equals(binding.path("key").asText());
      int typeIndex = -1;
      try {
        if (valid) typeIndex = Integer.parseInt(parts[3]);
      } catch (NumberFormatException ex) {
        valid = false;
      }
      JsonNode type =
          typeIndex >= 0 ? presentation.path("typeViews").path(typeIndex) : JSON.missingNode();
      JsonNode content = JSON.missingNode();
      for (JsonNode item : type.path("contents")) {
        if (binding
            .path("contentRef")
            .asText()
            .equals(item.path("contentRef").asText(item.path("object").path("id").asText()))) {
          content = item.path("object");
          break;
        }
      }
      valid &= type.isObject() && content.isObject();
      JsonNode definition = find(effective.path("records"), binding.path("definitionRef").asText());
      if (isDefinition) {
        valid &=
            "REFERENCE_EXISTING_DEFINITION".equals(binding.path("disposition").asText())
                && definition.isObject()
                && definition.path("owners").isArray()
                && definition.path("owners").size() == 1
                && binding
                    .path("contentRef")
                    .asText()
                    .equals(definition.path("owners").get(0).asText())
                && digest(definition).equals(binding.path("definitionSha256").asText());
      } else {
        valid &=
            "KEEP_LITERAL_LINE_OBSERVATION_WITHOUT_NEW_DEFINITION"
                    .equals(binding.path("disposition").asText())
                && !binding.has("definitionRef")
                && !literalTitle(binding, context.literal).isBlank();
      }
      receipt(
          dispositions,
          isDefinition ? "BIND_EXISTING_DEFINITION" : "LITERAL_SOURCE_OBSERVATION",
          valid,
          path);
      if (!valid) continue;
      if (isDefinition) {
        ArrayNode properties = ((ObjectNode) content).withArray("properties");
        if (find(properties, binding.path("definitionRef").asText()).isMissingNode())
          properties.add(definition.deepCopy());
      } else {
        ObjectNode observation = ((ObjectNode) type).withArray("savedLineObservations").addObject();
        observation.put(
            before.has("title") ? "title" : "name", literalTitle(binding, context.literal));
        observation.put("key", binding.path("key").asText());
        if (before.path("name").isTextual())
          observation.set("rawName", before.path("name").deepCopy());
        observation.put("rawPointer", path).put("contentRef", binding.path("contentRef").asText());
        if (binding.path("evidence").isArray())
          observation.set("evidence", binding.path("evidence").deepCopy());
      }
      JsonNode display = type.path("displayProperties");
      if (display instanceof ArrayNode array) {
        ArrayNode kept = JSON.arrayNode();
        for (JsonNode property : array) {
          boolean match =
              property.path("rawPointer").isTextual()
                  ? path.equals(property.path("rawPointer").asText())
                  : binding.path("key").asText().equals(property.path("key").asText());
          if (!match) kept.add(property);
        }
        array.removeAll();
        array.addAll(kept);
      }
      evidence
          .addObject()
          .put("authority", "FINITE_SOURCE_REVIEW")
          .set("binding", binding.deepCopy());
    }
  }

  private static String literalTitle(JsonNode binding, ObjectNode ignoredOtherTable) {
    String key = binding.path("key").asText(), title = null;
    var pattern =
        java.util.regex.Pattern.compile(
            "\\{\\s*title\\s*:\\s*'([^'\\r\\n]*)'\\s*,\\s*key\\s*:\\s*'([^'\\r\\n]*)'");
    for (JsonNode evidence : binding.path("evidence")) {
      if (!evidence.path("quote").isTextual()) continue;
      var matcher = pattern.matcher(evidence.path("quote").asText());
      while (matcher.find())
        if (key.equals(matcher.group(2))) {
          if (title != null && !title.equals(matcher.group(1))) return "";
          title = matcher.group(1);
        }
    }
    return title == null ? "" : title;
  }

  private static void applyMeanings(
      VerifiedRetainedViewContext context,
      ObjectNode presentation,
      ArrayNode evidence,
      ArrayNode dispositions) {
    for (int i = 0; i < context.meanings.size(); i++) {
      if (!has(context, "QUARANTINE_MEANING", "meaningDispositions", i)) continue;
      JsonNode decision = context.meanings.get(i);
      String path = decision.path("rawPointer").asText();
      JsonNode before = context.presentation.at(path);
      boolean valid =
          allowedMeaningPointer(path)
              && before.isTextual()
              && before.equals(decision.path("before"));
      String local = valid ? path.substring("/data".length()) : "";
      int slash = local.lastIndexOf('/');
      JsonNode parent =
          slash >= 0 ? presentation.at(local.substring(0, slash)) : JSON.missingNode();
      if (decision.has("formula")) valid &= parent.path("formula").equals(decision.path("formula"));
      valid &= parent.isObject();
      receipt(dispositions, "QUARANTINE_MEANING", valid, path);
      if (valid) {
        ((ObjectNode) parent).putNull("meaning");
        if ("SUBTRACTION_EXPLANATION_HAS_DIVISION_BOUNDARY"
            .equals(decision.path("kind").asText())) {
          ((ObjectNode) parent).putNull("displayMeaning");
          ((ObjectNode) parent).put("meaningQuarantineRef", path);
        }
        String[] parts = path.split("/", -1);
        if (parts.length == 9
            && "typeViews".equals(parts[2])
            && "facets".equals(parts[4])
            && "properties".equals(parts[6])) {
          try {
            String recordPointer = path.substring(0, path.length() - "/meaning".length());
            JsonNode view = presentation.path("typeViews").path(Integer.parseInt(parts[3]));
            for (JsonNode property : view.path("displayProperties")) {
              if (recordPointer.equals(property.path("rawPointer").asText())
                  && property instanceof ObjectNode row) {
                row.putNull("meaning");
              }
            }
          } catch (NumberFormatException ignored) {
            throw new IllegalArgumentException("invalid verified facet pointer");
          }
        }
        evidence
            .addObject()
            .put("authority", "FINITE_SOURCE_REVIEW")
            .set("meaningDecision", decision.deepCopy());
      }
    }
  }

  private static boolean allowedMeaningPointer(String pointer) {
    String[] parts = pointer.split("/", -1);
    if (parts.length == 6
        && "data".equals(parts[1])
        && "normalizedRecords".equals(parts[2])
        && "metrics".equals(parts[3])
        && decimalIndex(parts[4])
        && "meaning".equals(parts[5])) return true;
    return parts.length == 9
        && "data".equals(parts[1])
        && "typeViews".equals(parts[2])
        && decimalIndex(parts[3])
        && "facets".equals(parts[4])
        && decimalIndex(parts[5])
        && "properties".equals(parts[6])
        && decimalIndex(parts[7])
        && "meaning".equals(parts[8]);
  }

  private static boolean decimalIndex(String value) {
    if (value.isEmpty() || (value.length() > 1 && value.charAt(0) == '0')) return false;
    for (int i = 0; i < value.length(); i++) if (!Character.isDigit(value.charAt(i))) return false;
    return true;
  }

  private static boolean has(
      VerifiedRetainedViewContext context, String kind, String key, Integer index) {
    for (JsonNode op : context.operations)
      if (kind.equals(op.path("kind").asText())
          && key.equals(op.path("decisionKey").asText())
          && (index == null
              ? op.path("index").isNull()
              : op.path("index").isInt() && op.path("index").asInt() == index)) return true;
    return false;
  }

  private static JsonNode findByIdOrKey(JsonNode array, String id) {
    if (!id.isBlank())
      for (JsonNode item : array) {
        if (id.equals(item.path("id").asText(item.path("key").asText()))) return item;
      }
    return JSON.missingNode();
  }

  private static JsonNode find(JsonNode array, String id) {
    if (!id.isBlank())
      for (JsonNode item : array) if (id.equals(item.path("id").asText())) return item;
    return JSON.missingNode();
  }

  private static void receipt(ArrayNode rows, String kind, boolean applied, String target) {
    rows.addObject()
        .put("kind", kind)
        .put("status", applied ? "APPLIED" : "REJECTED")
        .put("target", target);
  }

  private static String digest(JsonNode value) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray()));
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException(ex);
    }
  }
}
