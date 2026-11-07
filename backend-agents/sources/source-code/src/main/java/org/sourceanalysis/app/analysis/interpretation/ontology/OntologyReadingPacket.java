package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Immutable, defensively copied projection supplied to one ontology-model request. */
public final class OntologyReadingPacket {
  private final String taskRef;
  private final String taskKind;
  private final List<String> entryIds;
  private final ObjectNode input;
  private final ObjectNode sourceMap;
  private final Set<String> materialRefs;
  private final Set<String> useRefs;
  private final Set<String> locationRefs;
  private final Set<String> declarationRefs;

  public OntologyReadingPacket(
      String taskRef,
      String taskKind,
      List<String> entryIds,
      ObjectNode input,
      ObjectNode sourceMap,
      Collection<String> materialRefs,
      Collection<String> useRefs,
      Collection<String> locationRefs,
      Collection<String> declarationRefs) {
    this.taskRef = required(taskRef, "taskRef");
    this.taskKind = required(taskKind, "taskKind");
    this.entryIds = List.copyOf(Objects.requireNonNull(entryIds, "entryIds"));
    if (this.entryIds.isEmpty()
        || this.entryIds.stream().anyMatch(id -> id == null || id.isBlank())) {
      throw new IllegalArgumentException("entryIds must contain nonblank values");
    }
    this.input = Objects.requireNonNull(input, "input").deepCopy();
    this.sourceMap = Objects.requireNonNull(sourceMap, "sourceMap").deepCopy();
    this.materialRefs = orderedSet(materialRefs, "materialRefs");
    this.useRefs = orderedSet(useRefs, "useRefs");
    this.locationRefs = orderedSet(locationRefs, "locationRefs");
    this.declarationRefs = orderedSet(declarationRefs, "declarationRefs");
  }

  public String taskRef() {
    return taskRef;
  }

  public String taskKind() {
    return taskKind;
  }

  public List<String> entryIds() {
    return entryIds;
  }

  public ObjectNode input() {
    return input.deepCopy();
  }

  /** Private provenance and reopening information; never send this object to a model. */
  public ObjectNode sourceMap() {
    return sourceMap.deepCopy();
  }

  public Set<String> materialRefs() {
    return materialRefs;
  }

  public Set<String> useRefs() {
    return useRefs;
  }

  public Set<String> locationRefs() {
    return locationRefs;
  }

  public Set<String> declarationRefs() {
    return declarationRefs;
  }

  private static String required(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " must be nonblank");
    }
    return value;
  }

  private static Set<String> orderedSet(Collection<String> values, String name) {
    Objects.requireNonNull(values, name);
    LinkedHashSet<String> copied = new LinkedHashSet<>();
    for (String value : values) {
      copied.add(required(value, name + " member"));
    }
    return Collections.unmodifiableSet(copied);
  }
}
