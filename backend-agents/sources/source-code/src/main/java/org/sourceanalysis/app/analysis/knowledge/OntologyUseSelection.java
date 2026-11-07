package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

/** Immutable public selection binding for one finite use-first publication phase. */
public record OntologyUseSelection(
    List<String> oldSingleTaskRefs,
    List<String> oldPairTaskRefs,
    List<String> selectedUseTaskRefs) {

  public OntologyUseSelection {
    oldSingleTaskRefs = sortedDistinct(oldSingleTaskRefs, "old singleton task references");
    oldPairTaskRefs = sortedDistinct(oldPairTaskRefs, "old pair task references");
    selectedUseTaskRefs = sortedDistinct(selectedUseTaskRefs, "selected use task references");
  }

  public ObjectNode oldTaskRefsJson() {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.set("singleTaskRefs", strings(oldSingleTaskRefs));
    value.set("pairTaskRefs", strings(oldPairTaskRefs));
    return value;
  }

  public ObjectNode toJson() {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.set("oldTaskRefs", oldTaskRefsJson());
    value.set("selectedUseTaskRefs", strings(selectedUseTaskRefs));
    return value;
  }

  private static List<String> sortedDistinct(Collection<String> values, String name) {
    Objects.requireNonNull(values, name);
    TreeSet<String> sorted = new TreeSet<>();
    for (String value : values) {
      if (value == null || value.isBlank() || !sorted.add(value)) {
        throw new IllegalArgumentException(name + " must be sorted-distinct, nonblank task refs");
      }
    }
    return List.copyOf(new ArrayList<>(sorted));
  }

  private static ArrayNode strings(List<String> values) {
    ArrayNode result = JsonNodeFactory.instance.arrayNode();
    values.forEach(result::add);
    return result;
  }
}
