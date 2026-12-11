package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** Runtime presence and owner checks must not clone the complete source corpus. */
class OntologyRuntimeFrontendPresenceTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

  @Test
  void runtimePresenceUsesNoWholeEntryCopiesAndPreservesLegacyShapes() throws Exception {
    for (String shape : new String[] {"absent", "null", "scalar", "empty", "nonempty"}) {
      AtomicInteger copies = new AtomicInteger();
      CountingRoot first = entry(copies, "entry-a");
      CountingRoot second = entry(copies, "entry-b");
      ObjectNode frontend = second.putObject("frontend");
      switch (shape) {
        case "null" -> frontend.putNull("units");
        case "scalar" -> frontend.put("units", "not-an-array");
        case "empty" -> frontend.putArray("units");
        case "nonempty" -> frontend.putArray("units").addNull();
        default -> { }
      }
      OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus("source-neutral",
          Map.of("entry-a", first, "entry-b", second));
      copies.set(0);

      assertThat(hasFrontendBodies(corpus)).as("legacy units shape %s", shape)
          .isEqualTo("nonempty".equals(shape));
      assertThat(copies.get()).as("runtime boolean must not clone either entry, shape %s", shape)
          .isZero();
      ((ObjectNode) corpus.entry("entry-b")).put("callerMutation", true);
      ((ObjectNode) corpus.entries().get("entry-b")).put("anotherMutation", true);
      assertThat(corpus.entry("entry-b").has("callerMutation")).isFalse();
      assertThat(corpus.entry("entry-b").has("anotherMutation")).isFalse();
      assertThat(hasFrontendBodies(corpus)).isEqualTo("nonempty".equals(shape));
    }
  }

  @Test
  void identifierMembershipAndActualKnownUnitLookupStayEntryScoped() throws Exception {
    AtomicInteger copies = new AtomicInteger();
    CountingRoot first = entry(copies, "entry-a");
    CountingRoot second = entry(copies, "entry-b");
    second.putObject("frontend").putArray("units").addObject().put("sourceUnitId", "unit-neutral");
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put("entry-a", first);
    entries.put("entry-b", second);
    OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus("source-neutral", entries);
    copies.set(0);

    assertThat(corpus.entryIds().contains("entry-b")).isTrue();
    assertThat(corpus.entryIds().contains("entry-missing")).isFalse();
    assertThat(copies.get()).as("owner membership uses identifiers only").isZero();
    assertThat(knownFrontendUnit(corpus, "entry-b", "unit-neutral")).isTrue();
    assertThat(copies.get()).as("existing trigger proof reads just its one owner").isEqualTo(1);
    assertThat(knownFrontendUnit(corpus, "entry-b", "unit-missing")).isFalse();
    assertThat(copies.get()).isEqualTo(2);
  }

  private static boolean hasFrontendBodies(OntologyEvidenceCorpus corpus) throws Exception {
    Method method = runtime().getDeclaredMethod("hasFrontendBodies", OntologyEvidenceCorpus.class);
    method.setAccessible(true);
    return (boolean) invoke(method, corpus);
  }

  private static boolean knownFrontendUnit(OntologyEvidenceCorpus corpus, String entryId, String unitId)
      throws Exception {
    Method method = runtime().getDeclaredMethod("knownFrontendUnit", OntologyEvidenceCorpus.class,
        String.class, String.class);
    method.setAccessible(true);
    return (boolean) invoke(method, corpus, entryId, unitId);
  }

  private static Class<?> runtime() throws ClassNotFoundException {
    return Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
  }

  private static Object invoke(Method method, Object... values) throws Exception {
    try { return method.invoke(null, values); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception cause) throw cause;
      throw failure;
    }
  }

  private static CountingRoot entry(AtomicInteger copies, String id) {
    CountingRoot value = new CountingRoot(copies);
    value.put("entryId", id);
    value.putObject("unknown").put("nested", "kept");
    return value;
  }

  private static final class CountingRoot extends ObjectNode {
    private final AtomicInteger copies;
    CountingRoot(AtomicInteger copies) { super(JSON); this.copies = copies; }
    @Override public CountingRoot deepCopy() {
      copies.incrementAndGet();
      CountingRoot result = new CountingRoot(copies);
      fields().forEachRemaining(field -> result.set(field.getKey(), field.getValue().deepCopy()));
      return result;
    }
  }
}
