package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Exercises the existing planner index seam, including legacy short-circuit validation. */
class OntologyPlannerGapIndexTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @Test
  void repeatedScopesDecodeEachGapReferenceArrayAtMostOnceAndKeepDetachedCopies()
      throws Exception {
    var fixture = OntologyUseTaskPlannerTest.fixture();
    ObjectNode input = fixture.materials().input();
    ArrayNode gaps = input.withArray("technicalGaps");
    gaps.removeAll();
    gaps.add("ignored non-object");
    ObjectNode row = gaps.addObject();
    row.put("code", "NEUTRAL_GAP").put("detail", "kept").put("extra", "omitted");
    AtomicInteger useVisits = new AtomicInteger();
    AtomicInteger selectionVisits = new AtomicInteger();
    AtomicInteger unitVisits = new AtomicInteger();
    row.set("useRefs", counted(useVisits, "use-b", "use-a"));
    row.set("selectionRefs", counted(selectionVisits, "selection-b", "selection-a"));
    row.set("sourceUnitRefs", counted(unitVisits, "unit-b", "unit-a"));
    Object index = index(fixture, input);
    useVisits.set(0);
    selectionVisits.set(0);
    unitVisits.set(0);

    ArrayNode byUse = gapsFor(index, List.of("use-a"), List.of(), List.of());
    ArrayNode bySelection = gapsFor(index, List.of(), List.of("selection-a"), List.of());
    ArrayNode byUnit = gapsFor(index, List.of(), List.of(), List.of("unit-a"));
    ArrayNode absent = gapsFor(index, List.of(), List.of(), List.of());

    assertThat(useVisits.get()).as("each use reference is decoded at most once per index").isLessThanOrEqualTo(2);
    assertThat(selectionVisits.get()).as("each selection reference is decoded at most once per index").isLessThanOrEqualTo(2);
    assertThat(unitVisits.get()).as("each unit reference is decoded at most once per index").isLessThanOrEqualTo(2);
    JsonNode expected = JSON.readTree("[{\"code\":\"NEUTRAL_GAP\",\"detail\":\"kept\",\"useRefs\":[\"use-b\",\"use-a\"],\"selectionRefs\":[\"selection-b\",\"selection-a\"],\"sourceUnitRefs\":[\"unit-b\",\"unit-a\"]}]");
    assertThat(CODEC.encodeCanonical(byUse)).isEqualTo(CODEC.encodeCanonical(expected));
    assertThat(bySelection).isEqualTo(expected);
    assertThat(byUnit).isEqualTo(expected);
    assertThat(absent).isEmpty();
    ((ObjectNode) byUse.get(0)).put("detail", "changed");
    ((ArrayNode) byUse.get(0).get("useRefs")).add("changed");
    assertThat(gapsFor(index, List.of("use-a"), List.of(), List.of())).isEqualTo(expected);
  }

  @Test
  void malformedLaterArraysAreOnlyValidatedWhenTheEarlierScopeDoesNotMatch() throws Exception {
    var fixture = OntologyUseTaskPlannerTest.fixture();
    ObjectNode input = fixture.materials().input();
    ArrayNode gaps = input.withArray("technicalGaps");
    gaps.removeAll();
    ObjectNode row = gaps.addObject().put("code", "NEUTRAL_GAP");
    row.putArray("useRefs").add("matching-use");
    row.putArray("selectionRefs").add("duplicate").add("duplicate");
    row.put("sourceUnitRefs", 3);
    Object index = index(fixture, input);

    assertThat(gapsFor(index, List.of("matching-use"), List.of(), List.of())).hasSize(1);
    assertThatThrownBy(() -> gapsFor(index, List.of(), List.of(), List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("array contains duplicate text value");
    assertThat(gapsFor(index, List.of("matching-use"), List.of(), List.of())).hasSize(1);

    ((ArrayNode) row.get("selectionRefs")).removeAll().add("matching-selection");
    Object secondIndex = index(fixture, input);
    assertThat(gapsFor(secondIndex, List.of(), List.of("matching-selection"), List.of())).hasSize(1);
    assertThatThrownBy(() -> gapsFor(secondIndex, List.of(), List.of(), List.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("sourceUnitRefs must be an array");
  }

  private static CountingArray counted(AtomicInteger visits, String first, String second) {
    CountingArray result = new CountingArray(visits);
    result.add(first).add(second);
    return result;
  }

  private static Object index(OntologyUseTaskPlannerTest.Fixture fixture, ObjectNode input)
      throws Exception {
    var original = fixture.materials();
    var materials = new OntologyUseMaterials(original.sourceKey(), input,
        original.organizationReceipt(), original.sourceMap());
    Class<?> type = nested("Index");
    Method from = type.getDeclaredMethod("from", OntologyEvidenceCorpus.class, OntologyUseMaterials.class);
    from.setAccessible(true);
    return invoke(from, null, fixture.corpus(), materials);
  }

  private static ArrayNode gapsFor(Object index, List<String> uses, List<String> selections,
      List<String> units) throws Exception {
    Class<?> scopeType = nested("SourceScope");
    Method of = scopeType.getDeclaredMethod("of", List.class, Collection.class, Collection.class, Collection.class);
    of.setAccessible(true);
    Object scope = invoke(of, null, List.of(), uses, selections, units);
    Method gapsFor = index.getClass().getDeclaredMethod("gapsFor", scopeType);
    gapsFor.setAccessible(true);
    return (ArrayNode) invoke(gapsFor, index, scope);
  }

  private static Class<?> nested(String simpleName) throws ClassNotFoundException {
    return Class.forName(OntologyUseTaskPlanner.class.getName() + "$" + simpleName);
  }

  private static Object invoke(Method method, Object receiver, Object... arguments) throws Exception {
    try {
      return method.invoke(receiver, arguments);
    } catch (InvocationTargetException wrapped) {
      if (wrapped.getCause() instanceof Exception cause) throw cause;
      throw wrapped;
    }
  }

  private static final class CountingArray extends ArrayNode {
    private final AtomicInteger visits;

    private CountingArray(AtomicInteger visits) {
      super(JsonNodeFactory.instance);
      this.visits = visits;
    }

    @Override
    public Iterator<JsonNode> elements() {
      Iterator<JsonNode> source = super.elements();
      return new Iterator<>() {
        @Override public boolean hasNext() { return source.hasNext(); }
        @Override public JsonNode next() { visits.incrementAndGet(); return source.next(); }
      };
    }

    @Override
    public CountingArray deepCopy() {
      CountingArray copy = new CountingArray(visits);
      Iterator<JsonNode> source = super.elements();
      while (source.hasNext()) copy.add(source.next().deepCopy());
      return copy;
    }
  }
}
