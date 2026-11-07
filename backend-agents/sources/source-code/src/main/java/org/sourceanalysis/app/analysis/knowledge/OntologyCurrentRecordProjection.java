package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** The finite native-to-current value transformation; this class authenticates no input. */
final class OntologyCurrentRecordProjection {
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();

  private OntologyCurrentRecordProjection() {}

  /**
   * Projects one complete retained relation using existing witness values supplied by the caller.
   * The caller must separately authenticate the origin, native record, dependency identities,
   * accepted endpoint bindings and saved operation/facet witnesses. Returning a value grants no
   * authority, source-review, adoption or formal-admission status.
   */
  static ObjectNode project(
      ObjectNode retainedNative,
      ObjectNode currentOrigin,
      Map<String, String> dependencyIds,
      Map<String, String> acceptedEndpointBindings,
      ObjectNode savedOperationFacet) {
    if (retainedNative == null
        || currentOrigin == null
        || !currentOrigin.path("checkpoint").isObject()
        || !"relations".equals(retainedNative.path("kind").asText())) {
      throw invalid("relation and current checkpoint required");
    }
    String key = required(retainedNative, "key");
    String from = required(retainedNative, "from");
    String to = required(retainedNative, "to");
    Map<String, String> dependencies = mapping(dependencyIds);
    if (new HashSet<>(dependencies.values()).size() != dependencies.size()) {
      throw invalid("ambiguous dependency identities");
    }
    Map<String, String> bindings = mapping(acceptedEndpointBindings);
    for (Map.Entry<String, String> binding : bindings.entrySet()) {
      if (!binding.getKey().equals(binding.getValue())
          && bindings.containsKey(binding.getValue())) {
        throw invalid("unsupported endpoint binding chain");
      }
    }
    if (savedOperationFacet != null) {
      savedOperationFacet
          .fields()
          .forEachRemaining(
              entry -> {
                if (!Set.of("operation", "relationFacet").contains(entry.getKey())
                    || !entry.getValue().isTextual()
                    || entry.getValue().textValue().isBlank()) {
                  throw invalid("unsupported operation/facet witness");
                }
              });
    }

    ObjectNode identity = JsonNodeFactory.instance.objectNode();
    identity.set("checkpoint", currentOrigin.path("checkpoint").deepCopy());
    identity.put("kind", "relations");
    identity.put("key", key);
    String id =
        "current:"
            + OntologyRefinementImport.sha256(
                CANONICAL.encodeCanonical(identity).copyToByteArray());
    ObjectNode projected = retainedNative.deepCopy();
    projected.put("id", id).put("key", id);
    if (!projected.has("originalFrom")) projected.put("originalFrom", from);
    if (!projected.has("originalTo")) projected.put("originalTo", to);

    Set<String> projectedReferences = new HashSet<>();
    typedReferences(
        projected,
        (owner, field) -> {
          JsonNode nativeReference = owner.get(field);
          if (nativeReference == null || nativeReference.isNull()) return;
          String target = dependencies.get(required(owner, field));
          if (target == null) throw invalid("missing dependency mapping for " + field);
          owner.put(field, target);
          projectedReferences.add(target);
        });
    if (!projectedReferences.containsAll(bindings.keySet())) {
      throw invalid("endpoint binding has no projected reference");
    }
    BiConsumer<ObjectNode, String> applyBinding =
        (owner, field) -> {
          JsonNode reference = owner.get(field);
          if (reference == null || reference.isNull()) return;
          String replacement = bindings.get(reference.textValue());
          if (replacement != null) owner.put(field, replacement);
        };
    typedReferences(projected, applyBinding);
    // Historical endpoint adoption also visits fieldConnections, although initial dependency
    // projection does not. Only already-current references can match the accepted bindings here.
    for (JsonNode value : projected.path("fieldConnections")) {
      if (value instanceof ObjectNode connection) {
        applyBinding.accept(connection, "holderRef");
        applyBinding.accept(connection, "targetRef");
      }
    }
    if (savedOperationFacet != null) {
      savedOperationFacet
          .fields()
          .forEachRemaining(entry -> projected.set(entry.getKey(), entry.getValue().deepCopy()));
    }
    return projected;
  }

  // Exactly the paths used by the historical current-view dependency projection. Free text,
  // source references, original endpoints and other similarly named fields are not traversed.
  private static void typedReferences(ObjectNode record, BiConsumer<ObjectNode, String> transform) {
    for (String field :
        List.of("from", "to", "documentRef", "parentRef", "ownerRef", "contentParent")) {
      transform.accept(record, field);
    }
    for (String field : List.of("referenceDirection", "businessDirection")) {
      JsonNode value = record.get(field);
      if (value == null || value.isNull()) continue;
      if (!(value instanceof ObjectNode direction)) throw invalid("unsupported direction shape");
      transform.accept(direction, "fromRef");
      transform.accept(direction, "toRef");
    }
    JsonNode connections = record.get("connections");
    if (connections == null || connections.isNull()) return;
    if (!connections.isArray()) throw invalid("unsupported connections shape");
    for (JsonNode value : connections) {
      if (!(value instanceof ObjectNode connection)) throw invalid("unsupported connection shape");
      transform.accept(connection, "holderRef");
      transform.accept(connection, "targetRef");
    }
  }

  private static Map<String, String> mapping(Map<String, String> supplied) {
    if (supplied == null) throw invalid("mapping required");
    Map<String, String> result = new HashMap<>();
    for (Map.Entry<String, String> entry : supplied.entrySet()) {
      if (entry.getKey() == null
          || entry.getKey().isBlank()
          || entry.getValue() == null
          || entry.getValue().isBlank()
          || result.putIfAbsent(entry.getKey(), entry.getValue()) != null) {
        throw invalid("invalid or ambiguous mapping");
      }
    }
    return result;
  }

  private static String required(ObjectNode node, String field) {
    JsonNode value = node.path(field);
    if (!value.isTextual() || value.textValue().isBlank()) throw invalid(field + " required");
    return value.textValue();
  }

  private static IllegalArgumentException invalid(String detail) {
    return new IllegalArgumentException("CURRENT_RECORD_PROJECTION_INVALID: " + detail);
  }
}
