package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Map;
import java.util.Set;

/** Produces the closed, task-specific ontology response schema. */
public final class OntologySchemaFactory {
  private OntologySchemaFactory() {}

  /** Historical singleton overload. Cross-task references are no longer accepted here. */
  public static JsonNode forTask(
      String taskRef,
      Set<String> materialRefs,
      Set<String> useRefs,
      Set<String> locationRefs,
      Map<String, Set<String>> priorEntityRefs) {
    if (priorEntityRefs == null || !priorEntityRefs.isEmpty()) {
      throw new IllegalArgumentException("prior entity references require FirstRoundInputs.pair");
    }
    return forTask(taskRef, materialRefs, useRefs, locationRefs, Set.of(), FirstRoundInputs.none());
  }

  public static JsonNode forTask(
      String taskRef, Set<String> materialRefs, Set<String> useRefs, Set<String> locationRefs) {
    return forTask(taskRef, materialRefs, useRefs, locationRefs, Set.of(), FirstRoundInputs.none());
  }

  public static JsonNode forTask(
      String taskRef,
      Set<String> materialRefs,
      Set<String> useRefs,
      Set<String> locationRefs,
      Set<String> declarationRefs,
      FirstRoundInputs firstRoundInputs) {
    return OntologyWireContract.schemaFor(
        taskRef, materialRefs, useRefs, locationRefs, declarationRefs, firstRoundInputs);
  }

  /** Produces the closed use-first response schema for one frozen, already prepared task. */
  public static JsonNode forUseTask(OntologyUseKind kind, String taskRef, ObjectNode input) {
    return OntologyUseWireContract.schemaFor(kind, taskRef, input);
  }
}
