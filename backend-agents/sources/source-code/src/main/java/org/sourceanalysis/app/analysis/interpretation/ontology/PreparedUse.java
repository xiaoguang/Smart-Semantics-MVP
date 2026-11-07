package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Objects;

/** Immutable program-side material prepared for one frozen use-first task. */
public final class PreparedUse {
  private final UseTaskManifest.Task task;
  private final ObjectNode input;
  private final ObjectNode sourceMap;
  private final ObjectNode organizationReceipt;

  PreparedUse(
      UseTaskManifest.Task task,
      ObjectNode input,
      ObjectNode sourceMap,
      ObjectNode organizationReceipt) {
    this.task = Objects.requireNonNull(task, "task");
    this.input = Objects.requireNonNull(input, "input").deepCopy();
    this.sourceMap = Objects.requireNonNull(sourceMap, "sourceMap").deepCopy();
    this.organizationReceipt =
        Objects.requireNonNull(organizationReceipt, "organizationReceipt").deepCopy();
  }

  public UseTaskManifest.Task task() {
    return task;
  }

  /** Returns the sole model-visible input object for this task. */
  public ObjectNode input() {
    return input.deepCopy();
  }

  /** Returns the private, exact source mapping used to assemble the input. */
  public ObjectNode sourceMap() {
    return sourceMap.deepCopy();
  }

  /** Returns the private P02 organization receipt without placing it in model input. */
  public ObjectNode organizationReceipt() {
    return organizationReceipt.deepCopy();
  }
}
