package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Pure, record-local v4 PATCH projection; this type grants no execution or adoption authority. */
final class OntologyCurrentRecordPatch {
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();

  private OntologyCurrentRecordPatch() {}

  record Result(ObjectNode after, ArrayNode sourceReceipts, List<String> changedFields) {
    Result {
      after = after.deepCopy();
      sourceReceipts = sourceReceipts.deepCopy();
      changedFields = List.copyOf(changedFields);
    }

    @Override public ObjectNode after() { return after.deepCopy(); }
    @Override public ArrayNode sourceReceipts() { return sourceReceipts.deepCopy(); }
  }

  static Result project(CurrentPolicy policy, ObjectNode response, VerifiedSourceTextSet sources) {
    Objects.requireNonNull(policy, "current correction policy");
    Objects.requireNonNull(response, "current PATCH response");
    Objects.requireNonNull(sources, "frozen source texts");
    // The factory performs the existing protected-recipe physical source preflight before it
    // prepares the actual v4 schema. Neither step authenticates the current publication or history.
    var prepared = OntologyRefinementMaterial.prepareCurrentPatchV4(policy, sources);
    var schema = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
        .getSchema(prepared.schema());
    if (!schema.validate(response).isEmpty()) {
      throw invalid("current PATCH v4 response schema mismatch");
    }
    var recipe = policy.nextRecipe();
    ObjectNode task = recipe.taskTemplate();
    ObjectNode actualInput = recipe.actualInput();
    ObjectNode sourceMap = recipe.sourceMap();
    ObjectNode patch = (ObjectNode) response.path("patch");
    ArrayNode support = (ArrayNode) patch.path("support");
    if (support.isEmpty()) throw invalid("current PATCH source support is required");
    ArrayNode receipts = JsonNodeFactory.instance.arrayNode();
    for (JsonNode item : support) {
      ObjectNode location = OntologyRefinementMaterial.resolveProtectedPatchV3Unit(
          actualInput, sourceMap, task, item.path("sourceKey").asText());
      location.remove("text");
      location.put("schemaVersion", "ontology-source-unit-location-v1");
      receipts.add(location);
    }

    ObjectNode before = policy.currentBaseline().currentEditBefore().record();
    ObjectNode after = before.deepCopy();
    ObjectNode changes = (ObjectNode) patch.path("changes");
    changes.fields().forEachRemaining(field -> after.set(field.getKey(), field.getValue().deepCopy()));
    List<String> changedConnections = new ArrayList<>();
    if (patch.has("connectionEdits")) {
      ArrayNode edits = ((ArrayNode) patch.path("connectionEdits")).deepCopy();
      for (JsonNode edit : edits) {
        int index = edit.path("originalIndex").intValue();
        if (!(edit.path("replacement") instanceof ObjectNode connection)) {
          changedConnections.add("/connections/" + index);
          continue;
        }
        ArrayNode connectionSupport = (ArrayNode) connection.path("support");
        if (connectionSupport.isEmpty()) throw invalid("current connection source support is required");
        for (JsonNode item : connectionSupport) {
          ObjectNode location = OntologyRefinementMaterial.resolveProtectedPatchV3Unit(
              actualInput, sourceMap, task, item.path("sourceKey").asText());
          ((ObjectNode) item).put("quote", location.path("text").asText());
        }
        if (!sameCanonical(before.path("connections").path(index), connection)) {
          changedConnections.add("/connections/" + index);
        }
      }
      after.set("connections", OntologyRefinementMaterial.normalizeConnectionEdits(
          (ArrayNode) before.path("connections"), (ArrayNode) task.path("editableConnectionIndices"), edits));
    }
    if (!OntologyRecordCorrectionPolicy.lockedValueDifferencePaths(
        before, after, policy.permissions().lockedFields()).isEmpty()) {
      throw invalid("current PATCH locked field changed");
    }
    String from = after.path("from").asText(), to = after.path("to").asText();
    if (from.isBlank() || to.isBlank()) throw invalid("current PATCH endpoints unavailable");
    for (String field : List.of("referenceDirection", "businessDirection")) {
      JsonNode direction = after.path(field);
      if (direction.isMissingNode() || direction.isNull()) continue;
      if (!direction.isObject() || !endpointPair(from, to,
          direction.path("fromRef").asText(), direction.path("toRef").asText())) {
        throw invalid("current PATCH direction is stale");
      }
    }
    for (JsonNode edit : patch.path("connectionEdits")) {
      JsonNode connection = edit.path("replacement");
      if (connection.isObject() && !endpointPair(from, to,
          connection.path("holderRef").asText(), connection.path("targetRef").asText())) {
        throw invalid("current PATCH connection is stale");
      }
    }
    requireRetainedDirectConnections(before, from, to, patch.path("connectionEdits"));
    List<String> changed = new ArrayList<>();
    for (String field : policy.permissions().allowedPatchFields()) {
      if (!"connections".equals(field) && !sameCanonical(before.get(field), after.get(field))) {
        changed.add("/" + field);
      }
    }
    changed.addAll(changedConnections);
    return new Result(after, receipts, changed);
  }

  private static void requireRetainedDirectConnections(ObjectNode before, String from, String to,
      JsonNode edits) {
    Set<Integer> editedIndices = new HashSet<>();
    for (JsonNode edit : edits) editedIndices.add(edit.path("originalIndex").intValue());
    String originalFrom = before.path("from").asText(), originalTo = before.path("to").asText();
    for (String field : List.of("connections", "fieldConnections")) {
      if (!(before.path(field) instanceof ArrayNode connections)) continue;
      for (int index = 0; index < connections.size(); index++) {
        // Inspect the original slot: normalization can shift a retained sibling after a deletion.
        if ("connections".equals(field) && editedIndices.contains(index)) continue;
        JsonNode connection = connections.get(index);
        String holder = connection.path("holderRef").asText(), target = connection.path("targetRef").asText();
        if (endpointPair(originalFrom, originalTo, holder, target)
            && !endpointPair(from, to, holder, target)) {
          throw invalid("current PATCH retained direct connection is stale: /" + field + "/" + index);
        }
      }
    }
  }

  private static boolean endpointPair(String from, String to, String first, String second) {
    return !first.isBlank() && !second.isBlank()
        && ((from.equals(first) && to.equals(second)) || (from.equals(second) && to.equals(first)));
  }

  private static boolean sameCanonical(JsonNode left, JsonNode right) {
    return left != null && right != null
        && CANONICAL.encodeCanonical(left).equals(CANONICAL.encodeCanonical(right));
  }

  private static IllegalArgumentException invalid(String message) {
    return new IllegalArgumentException(message);
  }
}
