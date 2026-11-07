package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class OntologyUseMaterialsRowLookupTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final int ROW_COUNT = 128;
  private static final int LOOKUP_COUNT = 8;

  private static final List<Accessor> ACCESSORS =
      List.of(
          new Accessor("sourceUnits", "unitRef", OntologyUseMaterials::sourceUnit),
          new Accessor("bodyStore", "bodyRef", OntologyUseMaterials::body),
          new Accessor("necessaryLinks", "linkRef", OntologyUseMaterials::necessaryLink),
          new Accessor("useInventory", "useKey", OntologyUseMaterials::use),
          new Accessor("selectionInventory", "selectionKey", OntologyUseMaterials::selection));

  @Test
  void repeatedLastKeyLookupDoesNotRescanFullCountedArrays() {
    CountedFixture fixture = countedFixture();
    fixture.reset();

    for (Accessor accessor : ACCESSORS) {
      for (int attempt = 0; attempt < LOOKUP_COUNT; attempt++) {
        ObjectNode result = accessor.lookup(fixture.materials(), lastReference(accessor));
        assertThat(result).isEqualTo(row(accessor, lastReference(accessor)));
      }
    }

    List<String> excessiveScans = new ArrayList<>();
    for (Map.Entry<String, AtomicInteger> entry : fixture.counters().entrySet()) {
      int calls = entry.getValue().get();
      if (calls > ROW_COUNT * 2) excessiveScans.add(entry.getKey() + "=" + calls);
    }
    assertThat(excessiveScans).as("counted row scans").isEmpty();
  }

  @Test
  void missingReferenceReturnsNullForEveryAccessor() {
    for (Accessor accessor : ACCESSORS) {
      OntologyUseMaterials materials = materialsWith(accessor, rows(row(accessor, "other")));

      assertThat(accessor.lookup(materials, "missing"))
          .as(accessor.field() + " missing lookup")
          .isNull();
    }
  }

  @Test
  void nullAndBlankReferencesRejectBeforeRowLookup() {
    for (Accessor accessor : ACCESSORS) {
      OntologyUseMaterials materials = materialsWith(accessor, rows(row(accessor, "known")));
      for (String reference : new String[] {null, "", "  "}) {
        assertThatThrownBy(() -> accessor.lookup(materials, reference))
            .as(accessor.field() + " reference " + reference)
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage(accessor.key() + " must be nonblank");
      }
    }
  }

  @Test
  void queriedDuplicateRejectsButUnrelatedDuplicateIsAllowed() {
    for (Accessor accessor : ACCESSORS) {
      ObjectNode target = row(accessor, "target");
      OntologyUseMaterials duplicateTarget =
          materialsWith(accessor, rows(target, row(accessor, "target")));
      assertThatThrownBy(() -> accessor.lookup(duplicateTarget, "target"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("duplicate " + accessor.key() + " in " + accessor.field());

      OntologyUseMaterials duplicateOther =
          materialsWith(
              accessor,
              rows(row(accessor, "other"), row(accessor, "other"), target));
      ObjectNode result = accessor.lookup(duplicateOther, "target");
      assertThat(result).isNotNull();
      assertThat(result.path(accessor.key()).asText()).isEqualTo("target");
    }
  }

  @Test
  void malformedNonTextAndBlankKeyRowsReject() {
    for (Accessor accessor : ACCESSORS) {
      ArrayNode malformed = JSON.createArrayNode();
      malformed.add(JSON.getNodeFactory().textNode("not an object"));
      malformed.add(row(accessor, "target"));
      assertThatThrownBy(() -> accessor.lookup(materialsWith(accessor, malformed), "target"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage(accessor.field() + " row must be an object");

      ObjectNode nonTextKey = JSON.createObjectNode();
      nonTextKey.put(accessor.key(), 7);
      ArrayNode nonTextRows = JSON.createArrayNode().add(nonTextKey).add(row(accessor, "target"));
      assertThatThrownBy(() -> accessor.lookup(materialsWith(accessor, nonTextRows), "target"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage(accessor.field() + " row " + accessor.key() + " must be nonblank text");

      ObjectNode blankKey = JSON.createObjectNode();
      blankKey.put(accessor.key(), " ");
      ArrayNode blankRows = JSON.createArrayNode().add(blankKey).add(row(accessor, "target"));
      assertThatThrownBy(() -> accessor.lookup(materialsWith(accessor, blankRows), "target"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage(accessor.field() + " row " + accessor.key() + " must be nonblank text");
    }
  }

  @Test
  void rowValidationPreservesDuplicateAndMalformedRowPriority() {
    for (Accessor accessor : ACCESSORS) {
      ArrayNode duplicateBeforeMalformed = JSON.createArrayNode();
      duplicateBeforeMalformed.add(row(accessor, "target"));
      duplicateBeforeMalformed.add(row(accessor, "target"));
      duplicateBeforeMalformed.add(JSON.getNodeFactory().textNode("malformed"));
      assertThatThrownBy(
              () -> accessor.lookup(materialsWith(accessor, duplicateBeforeMalformed), "target"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("duplicate " + accessor.key() + " in " + accessor.field());

      ArrayNode malformedBeforeDuplicate = JSON.createArrayNode();
      malformedBeforeDuplicate.add(row(accessor, "target"));
      malformedBeforeDuplicate.add(JSON.getNodeFactory().textNode("malformed"));
      malformedBeforeDuplicate.add(row(accessor, "target"));
      assertThatThrownBy(
              () -> accessor.lookup(materialsWith(accessor, malformedBeforeDuplicate), "target"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage(accessor.field() + " row must be an object");
    }
  }

  @Test
  void returnedRowsAndInputCopiesDoNotMutateLaterLookups() {
    for (Accessor accessor : ACCESSORS) {
      OntologyUseMaterials materials =
          materialsWith(accessor, rows(row(accessor, "target")));

      ObjectNode returned = accessor.lookup(materials, "target");
      returned.put(accessor.key(), "returned-mutation");
      returned.put("payload", "returned-mutation");

      ObjectNode copiedInput = materials.input();
      ObjectNode copiedRow = (ObjectNode) copiedInput.path(accessor.field()).get(0);
      copiedRow.put(accessor.key(), "input-mutation");
      copiedRow.put("payload", "input-mutation");

      ObjectNode later = accessor.lookup(materials, "target");
      assertThat(later).isNotNull();
      assertThat(later.path(accessor.key()).asText()).isEqualTo("target");
      assertThat(later.path("payload").asText()).isEqualTo("payload-target");
    }
  }

  @Test
  void nonArrayFieldRejectsWithRequiredArrayContract() {
    for (Accessor accessor : ACCESSORS) {
      ObjectNode input = emptyInput();
      input.set(accessor.field(), JSON.createObjectNode());
      OntologyUseMaterials materials = newMaterials(input);

      assertThatThrownBy(() -> accessor.lookup(materials, "target"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("P02 input " + accessor.field() + " must be an array");
    }
  }

  private static CountedFixture countedFixture() {
    ObjectNode input = emptyInput();
    Map<String, AtomicInteger> counters = new LinkedHashMap<>();
    for (Accessor accessor : ACCESSORS) {
      AtomicInteger counter = new AtomicInteger();
      CountingArrayNode rows = new CountingArrayNode(counter);
      for (int index = 0; index < ROW_COUNT; index++) {
        rows.add(row(accessor, accessor.key() + "-" + index));
      }
      input.set(accessor.field(), rows);
      counters.put(accessor.field(), counter);
    }
    return new CountedFixture(newMaterials(input), counters);
  }

  private static OntologyUseMaterials materialsWith(Accessor accessor, ArrayNode rows) {
    ObjectNode input = emptyInput();
    input.set(accessor.field(), rows);
    return newMaterials(input);
  }

  private static OntologyUseMaterials newMaterials(ObjectNode input) {
    return new OntologyUseMaterials(
        "ontology-use-materials-row-lookup",
        input,
        JSON.createObjectNode(),
        JSON.createObjectNode());
  }

  private static ObjectNode emptyInput() {
    ObjectNode input = JSON.createObjectNode();
    input.putArray("bodyStore");
    input.putArray("sourceUnits");
    input.putArray("useInventory");
    input.putArray("selectionInventory");
    input.putArray("necessaryLinks");
    input.putArray("technicalGaps");
    return input;
  }

  private static ArrayNode rows(ObjectNode... rows) {
    ArrayNode result = JSON.createArrayNode();
    for (ObjectNode row : rows) result.add(row);
    return result;
  }

  private static ObjectNode row(Accessor accessor, String reference) {
    return JSON.createObjectNode()
        .put(accessor.key(), reference)
        .put("payload", "payload-" + reference);
  }

  private static String lastReference(Accessor accessor) {
    return accessor.key() + "-" + (ROW_COUNT - 1);
  }

  @FunctionalInterface
  private interface Lookup {
    ObjectNode apply(OntologyUseMaterials materials, String reference);
  }

  private record Accessor(String field, String key, Lookup lookup) {
    private ObjectNode lookup(OntologyUseMaterials materials, String reference) {
      return lookup.apply(materials, reference);
    }
  }

  private record CountedFixture(
      OntologyUseMaterials materials, Map<String, AtomicInteger> counters) {
    private void reset() {
      counters.values().forEach(counter -> counter.set(0));
    }
  }

  private static final class CountingArrayNode extends ArrayNode {
    private final AtomicInteger nextCalls;

    private CountingArrayNode(AtomicInteger nextCalls) {
      super(JsonNodeFactory.instance);
      this.nextCalls = nextCalls;
    }

    @Override
    public Iterator<JsonNode> elements() {
      Iterator<JsonNode> delegate = super.elements();
      return new Iterator<>() {
        @Override
        public boolean hasNext() {
          return delegate.hasNext();
        }

        @Override
        public JsonNode next() {
          nextCalls.incrementAndGet();
          return delegate.next();
        }

        @Override
        public void remove() {
          delegate.remove();
        }
      };
    }

    @Override
    public CountingArrayNode deepCopy() {
      CountingArrayNode copy = new CountingArrayNode(nextCalls);
      Iterator<JsonNode> source = super.elements();
      while (source.hasNext()) copy.add(source.next().deepCopy());
      return copy;
    }
  }
}
