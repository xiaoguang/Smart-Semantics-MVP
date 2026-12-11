package org.sourceanalysis.app.analysis.knowledge;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.management.ManagementFactory;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.*;

/** Private publication ownership only; full authority stays in the existing Publisher and Store. */
class OntologyScopedSourceMapOwnershipTest {
  private static final String SCHEMA = "ontology-use-source-map-with-prerequisite-bindings";
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  @Test
  void ownedRowsPreserveLegacyCanonicalBytesOrderRolesAndNulls() throws Exception {
    ObjectNode saved = map("SAVE"), queried = map("QUERY");
    var sources = Map.of("task-save", saved, "task-query", queried);
    var tasks = List.of("task-save", "task-missing", "task-query");
    ObjectNode header = header();
    var before = JSON.encodeCanonical(header);
    List<ObjectNode> actual = rows(header, tasks, sources);
    assertEquals(OntologyPublicationSupport.canonicalJsonl(legacy(header, tasks, sources)),
        OntologyPublicationSupport.canonicalJsonl(actual));
    assertEquals(before, JSON.encodeCanonical(header));
    assertEquals(List.of("task-missing", "task-query", "task-save"),
        actual.subList(1, actual.size()).stream().map(x -> x.path("taskRef").asText()).toList());
    assertTrue(actual.get(1).has("sourceMap") && actual.get(1).path("sourceMap").isNull());
    assertTrue(actual.get(1).has("sourceMapSha256") && actual.get(1).path("sourceMapSha256").isNull());
    assertEquals("QUERY", actual.get(2).at("/sourceMap/operation").asText());
    assertEquals("SAVE", actual.get(3).at("/sourceMap/operation").asText());
    assertEquals(OntologyCheckpointPublisher.hash(queried), actual.get(2).path("sourceMapSha256").asText());
    assertEquals(OntologyCheckpointPublisher.hash(saved), actual.get(3).path("sourceMapSha256").asText());
  }

  @Test
  void privateRowBorrowsTheOwnedTreeButPublicPublicationStillDefensivelyCopies() throws Exception {
    ObjectNode original = map("SAVE");
    var sources = Map.of("task-save", original);
    var rows = rows(header(), List.of("task-save"), sources);
    assertSame(original, rows.get(1).get("sourceMap"), "private encoding must not retain another complete tree");
    var checkpoint = new ModulePublicationReference(
        new AnalysisStepModuleAddress(AnalysisRunId.parse("analysis-run:" + "a".repeat(64)),
            AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        ModuleArtifactRoot.parse("module-root:" + "b".repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + "c".repeat(64)), Sha256Digest.parse("d".repeat(64)));
    var publication = new OntologyPublication(JsonNodeFactory.instance.objectNode(),
        JsonNodeFactory.instance.objectNode(), sources, JsonNodeFactory.instance.objectNode(), checkpoint);
    original.put("operation", "caller-change");
    assertEquals("SAVE", publication.sourceMaps().get("task-save").path("operation").asText());
    publication.sourceMaps().get("task-save").put("operation", "returned-copy-change");
    assertEquals("SAVE", publication.sourceMaps().get("task-save").path("operation").asText());
  }

  @Test
  void sharedEncodingDoesNotFoldSameEndpointsWithDifferentOperationConditions() throws Exception {
    ObjectNode saved = map("SAVE"), queried = map("QUERY");
    saved.putArray("conditions").add("save-guard");
    queried.putArray("conditions").add("query-filter");
    var tasks = List.of("reference-a", "reference-b");
    var sources = Map.of(tasks.get(0), saved, tasks.get(1), queried);
    var actual = rows(header(), tasks, sources);
    assertEquals(3, actual.size());
    assertEquals("save-guard", actual.get(1).at("/sourceMap/conditions/0").asText());
    assertEquals("query-filter", actual.get(2).at("/sourceMap/conditions/0").asText());
    assertEquals(OntologyPublicationSupport.canonicalJsonl(legacy(header(), tasks, sources)),
        OntologyPublicationSupport.canonicalJsonl(actual));
  }

  @Test
  void ownedSourceMapProjectionAvoidsTheExtraTreeAndWholeValueHashBuffers() throws Exception {
    var platform = ManagementFactory.getThreadMXBean();
    org.junit.jupiter.api.Assumptions.assumeTrue(platform instanceof com.sun.management.ThreadMXBean);
    var counter = (com.sun.management.ThreadMXBean) platform;
    org.junit.jupiter.api.Assumptions.assumeTrue(counter.isThreadAllocatedMemorySupported());
    if (!counter.isThreadAllocatedMemoryEnabled()) counter.setThreadAllocatedMemoryEnabled(true);
    ObjectNode source = map("QUERY");
    var units = source.putArray("sourceLocators");
    for (int i = 0; i < 12000; i++) units.addObject().put("unit", "unit-" + i).put("line", i)
        .put("kind", "METHOD").putArray("path").add("left").add("right");
    var tasks = List.of("task-query");
    var sources = Map.of("task-query", source);
    for (int i = 0; i < 5; i++) {
      legacy(header(), tasks, sources); rows(header(), tasks, sources);
    }
    long thread = Thread.currentThread().getId();
    long before = counter.getThreadAllocatedBytes(thread);
    var expected = legacy(header(), tasks, sources);
    long previous = counter.getThreadAllocatedBytes(thread) - before;
    before = counter.getThreadAllocatedBytes(thread);
    var actual = rows(header(), tasks, sources);
    long next = counter.getThreadAllocatedBytes(thread) - before;
    System.out.println("OWNED_SOURCE_MAP_ALLOCATION old=" + previous + " new=" + next);
    assertEquals(OntologyPublicationSupport.canonicalJsonl(expected), OntologyPublicationSupport.canonicalJsonl(actual));
    assertTrue(next < previous * 0.70, "extra mutable-tree/hash buffers remain: old=" + previous + ", new=" + next);
  }

  private static ObjectNode header() {
    return JsonNodeFactory.instance.objectNode().put("schemaVersion", SCHEMA)
        .put("artifactType", OntologyCatalogPublisher.SOURCE_MAP_TYPE).put("recordKind", "HEADER");
  }

  private static ObjectNode map(String operation) {
    return JsonNodeFactory.instance.objectNode().put("sourceKey", "same-source")
        .put("from", "left").put("to", "right").put("operation", operation);
  }

  private static List<ObjectNode> legacy(ObjectNode header, List<String> tasks, Map<String, ObjectNode> sources) {
    List<ObjectNode> rows = new ArrayList<>(); rows.add(header);
    for (String ref : tasks.stream().sorted().toList()) {
      ObjectNode row = JsonNodeFactory.instance.objectNode().put("schemaVersion", SCHEMA)
          .put("artifactType", OntologyCatalogPublisher.SOURCE_MAP_TYPE).put("recordKind", "SOURCE_MAP").put("taskRef", ref);
      ObjectNode source = sources.get(ref);
      if (source == null) { row.putNull("sourceMap"); row.putNull("sourceMapSha256"); }
      else { row.set("sourceMap", source.deepCopy()); row.put("sourceMapSha256", OntologyCheckpointPublisher.hash(source)); }
      rows.add(row);
    }
    return rows;
  }

  @SuppressWarnings("unchecked")
  private static List<ObjectNode> rows(ObjectNode header, List<String> tasks, Map<String, ObjectNode> sources) throws Exception {
    try {
      var method = OntologyCatalogPublisher.class.getDeclaredMethod("scopedSourceMapRows",
          String.class, ObjectNode.class, List.class, Map.class);
      method.setAccessible(true);
      return (List<ObjectNode>) method.invoke(null, SCHEMA, header, tasks, sources);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("scoped publication still lacks owned, nonduplicating source-map rows", missing);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception cause) throw cause;
      throw new AssertionError(failure.getCause());
    }
  }
}
