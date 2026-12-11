package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Planner-index reuse must preserve complete row values and every scoped membership variant. */
class OntologyPlannerNavigationReuseTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @Test
  void planningBorrowsOwnedInputWithoutCopyingTheWholeTree() {
    var fixture = OntologyUseTaskPlannerTest.fixture();
    AtomicInteger copies = new AtomicInteger();
    CountingObject owned = new CountingObject(copies);
    fixture.materials().input().fields().forEachRemaining(field -> owned.set(field.getKey(), field.getValue()));
    var material = OntologyUseMaterials.fromCompletedPreparation(
        fixture.materials().sourceKey(), owned, fixture.materials().organizationReceipt(),
        fixture.materials().sourceMap());
    var expected = OntologyUseTaskPlanner.plan(fixture.corpus(), fixture.materials(),
        OntologyUseTaskPlannerTest.profile());
    var expectedInput = CODEC.encodeCanonical(owned);
    copies.set(0);

    var actual = OntologyUseTaskPlanner.plan(fixture.corpus(), material,
        OntologyUseTaskPlannerTest.profile());

    assertThat(copies.get()).as("one owned input must not be cloned before per-row planning").isZero();
    assertThat(actual.canonicalJson()).isEqualTo(expected.canonicalJson());
    assertThat(actual.canonicalSha256()).isEqualTo(expected.canonicalSha256());
    assertThat(actual.asSharedSourceBodies().storageCanonicalJson())
        .isEqualTo(expected.asSharedSourceBodies().storageCanonicalJson());
    assertThat(actual.asSharedMaterials().storageCanonicalJson())
        .isEqualTo(expected.asSharedMaterials().storageCanonicalJson());
    assertThat(CODEC.encodeCanonical(material.input())).isEqualTo(expectedInput);
    assertThat(material.materialFingerprint()).isEqualTo(fixture.materials().materialFingerprint());
    assertThat(material.sourceMapSha256()).isEqualTo(fixture.materials().sourceMapSha256());
    var detached = material.input();
    detached.withArray("bodyStore").removeAll();
    detached.withArray("technicalGaps").removeAll();
    assertThat(CODEC.encodeCanonical(material.input())).isEqualTo(expectedInput);
    var expanded = actual.tasks().get(0).recipe();
    expanded.removeAll();
    assertThat(actual.canonicalJson()).isEqualTo(expected.canonicalJson());
  }

  @Test
  void identicalLinkIsConstructedOnceAcrossDistinctSourceSetCalls() throws Exception {
    var fixture = OntologyUseTaskPlannerTest.fixture();
    ObjectNode input = fixture.materials().input();
    ArrayNode links = input.withArray("necessaryLinks");
    assertThat(links).isNotEmpty();
    ObjectNode original = (ObjectNode) links.get(0);
    AtomicInteger copies = new AtomicInteger();
    CountingObject counted = new CountingObject(copies);
    original.fields().forEachRemaining(field -> counted.set(field.getKey(), field.getValue().deepCopy()));
    counted.putObject("neutralExtension").putArray("ordered").add("x").add("x").addNull();
    links.set(0, counted);
    JsonNode expected = counted.deepCopy();
    Object index = index(fixture, input);
    copies.set(0); // Index has already captured its own private immutable input snapshot.
    List<String> unitRefs = List.of(original.path("fromUnitRef").asText(), original.path("toUnitRef").asText());

    UseTaskManifest.Navigation first = sourceSet(index, List.of(), List.of(), unitRefs);
    UseTaskManifest.Navigation second = sourceSet(index, List.of(), List.of(), unitRefs);
    UseTaskManifest.Navigation third = sourceSet(index, List.of(), List.of(), unitRefs);

    assertThat(copies.get()).as("one link model row per planner index").isEqualTo(1);
    JsonNode firstLink = row(first.links, "linkRef", original.path("linkRef").asText());
    assertThat(CODEC.encodeCanonical(firstLink)).isEqualTo(CODEC.encodeCanonical(expected));
    assertThat(row(second.links, "linkRef", original.path("linkRef").asText())).isEqualTo(firstLink);
    assertThat(row(third.links, "linkRef", original.path("linkRef").asText())).isEqualTo(firstLink);
    assertThat(fixture.materials().input().path("necessaryLinks").get(0)).isEqualTo(original);
    assertThat(input.path("necessaryLinks").get(0)).isEqualTo(expected);
  }

  @Test
  void unitReuseDistinguishesBothMembershipIntersectionsAndIgnoresUnrelatedRefs()
      throws Exception {
    var fixture = OntologyUseTaskPlannerTest.fixture();
    ObjectNode input = fixture.materials().input();
    List<String> uses = values(input.path("useInventory"), "useKey");
    List<String> selections = values(input.path("selectionInventory"), "selectionKey");
    assertThat(uses).hasSizeGreaterThanOrEqualTo(2);
    assertThat(selections).hasSizeGreaterThanOrEqualTo(2);
    ObjectNode unit = null;
    for (JsonNode candidate : input.path("sourceUnits")) {
      if (candidate.path("role").asText().equals("BACKEND_IMPLEMENTATION")) {
        unit = (ObjectNode) candidate;
        break;
      }
    }
    assertThat(unit).isNotNull();
    unit.putArray("useRefs").add(uses.get(0)).add(uses.get(1));
    unit.putArray("selectionRefs").add(selections.get(0)).add(selections.get(1));
    String unitRef = unit.path("unitRef").asText();
    Object index = index(fixture, input);

    UseTaskManifest.Navigation one = sourceSet(index, List.of(uses.get(0)), List.of(selections.get(0)), List.of(unitRef));
    UseTaskManifest.Navigation same = sourceSet(index, List.of(uses.get(0), "unrelated-use"),
        List.of(selections.get(0), "unrelated-selection"), List.of(unitRef));
    UseTaskManifest.Navigation useVariant = sourceSet(index, List.of(uses.get(1)), List.of(selections.get(0)), List.of(unitRef));
    UseTaskManifest.Navigation selectionVariant = sourceSet(index, List.of(uses.get(0)), List.of(selections.get(1)), List.of(unitRef));

    JsonNode oneRow = row(one.units, "unitRef", unitRef);
    JsonNode sameRow = row(same.units, "unitRef", unitRef);
    JsonNode useRow = row(useVariant.units, "unitRef", unitRef);
    JsonNode selectionRow = row(selectionVariant.units, "unitRef", unitRef);
    assertThat(oneRow).isEqualTo(expectedUnit(unit, uses.get(0), selections.get(0)));
    assertThat(CODEC.encodeCanonical(sameRow)).isEqualTo(CODEC.encodeCanonical(oneRow));
    assertThat(useRow).isEqualTo(expectedUnit(unit, uses.get(1), selections.get(0)));
    assertThat(selectionRow).isEqualTo(expectedUnit(unit, uses.get(0), selections.get(1)));
    assertThat(useRow).isNotEqualTo(oneRow);
    assertThat(selectionRow).isNotEqualTo(oneRow);
    assertThat(indexRow(one.units, "unitRef", unitRef)).isSameAs(indexRow(same.units, "unitRef", unitRef));
    assertThat(indexRow(one.units, "unitRef", unitRef)).isNotSameAs(indexRow(useVariant.units, "unitRef", unitRef));
    assertThat(indexRow(one.units, "unitRef", unitRef)).isNotSameAs(indexRow(selectionVariant.units, "unitRef", unitRef));
  }

  private static ObjectNode expectedUnit(ObjectNode source, String use, String selection) {
    ObjectNode result = JSON.createObjectNode();
    for (String key : List.of("unitRef", "role", "bodyRef", "technicalState")) result.set(key, source.get(key).deepCopy());
    result.putArray("useRefs").add(use);
    result.putArray("selectionRefs").add(selection);
    return result;
  }

  private static List<String> values(JsonNode rows, String field) {
    java.util.ArrayList<String> result = new java.util.ArrayList<>();
    for (JsonNode row : rows) result.add(row.path(field).asText());
    return result;
  }

  private static Object index(OntologyUseTaskPlannerTest.Fixture fixture, ObjectNode input) throws Exception {
    OntologyUseMaterials original = fixture.materials();
    OntologyUseMaterials materials = new OntologyUseMaterials(original.sourceKey(), input,
        original.organizationReceipt(), original.sourceMap());
    Method from = nested("Index").getDeclaredMethod("from", OntologyEvidenceCorpus.class, OntologyUseMaterials.class);
    from.setAccessible(true);
    return invoke(from, null, fixture.corpus(), materials);
  }

  private static UseTaskManifest.Navigation sourceSet(Object index, List<String> uses,
      List<String> selections, List<String> units) throws Exception {
    Class<?> scopeType = nested("SourceScope");
    Method of = scopeType.getDeclaredMethod("of", List.class, Collection.class, Collection.class, Collection.class);
    of.setAccessible(true);
    Object scope = invoke(of, null, List.of(), uses, selections, units);
    Method sourceSet = index.getClass().getDeclaredMethod("sourceSet", scopeType);
    sourceSet.setAccessible(true);
    Object result = invoke(sourceSet, index, scope);
    Method navigation = result.getClass().getDeclaredMethod("navigation");
    navigation.setAccessible(true);
    return (UseTaskManifest.Navigation) invoke(navigation, result);
  }

  private static JsonNode row(List<UseTaskManifest.NavigationRow> rows, String field, String id) throws Exception {
    return decode(indexRow(rows, field, id));
  }

  private static UseTaskManifest.NavigationRow indexRow(List<UseTaskManifest.NavigationRow> rows,
      String field, String id) throws Exception {
    for (UseTaskManifest.NavigationRow row : rows) if (id.equals(decode(row).path(field).asText())) return row;
    throw new AssertionError("missing navigation row " + id);
  }

  private static JsonNode decode(UseTaskManifest.NavigationRow row) throws Exception {
    Field canonical = UseTaskManifest.NavigationRow.class.getDeclaredField("canonical");
    canonical.setAccessible(true);
    return CODEC.parseCanonical(ImmutableBytes.copyOf((byte[]) canonical.get(row)));
  }

  private static Class<?> nested(String name) throws Exception {
    return Class.forName(OntologyUseTaskPlanner.class.getName() + "$" + name);
  }

  private static Object invoke(Method method, Object receiver, Object... args) throws Exception {
    try { return method.invoke(receiver, args); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception cause) throw cause;
      throw failure;
    }
  }

  private static final class CountingObject extends ObjectNode {
    private final AtomicInteger copies;
    private CountingObject(AtomicInteger copies) { super(JsonNodeFactory.instance); this.copies = copies; }
    @Override public CountingObject deepCopy() {
      copies.incrementAndGet();
      CountingObject result = new CountingObject(copies);
      fields().forEachRemaining(field -> result.set(field.getKey(), field.getValue().deepCopy()));
      return result;
    }
  }
}
