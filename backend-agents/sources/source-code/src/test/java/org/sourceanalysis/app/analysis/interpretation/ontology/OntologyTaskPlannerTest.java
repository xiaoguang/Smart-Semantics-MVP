package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OntologyTaskPlannerTest {
  @Test
  void plansSingletonsCanonicalPairsAndSpecificFeatures() {
    OntologyTaskManifest manifest =
        OntologyTaskPlanner.plan(
            corpus(
                entry(
                    "A",
                    method("sharedService", "src/service/A.java", "SERVICE"),
                    statement("sharedStatement", "orders")),
                entry(
                    "B",
                    method("sharedService", "src/service/B.java", "SERVICE"),
                    statement("sharedStatement", "orders")),
                entry(
                    "C",
                    method("sharedService", "src/service/C.java", "SERVICE"),
                    statement("sharedStatement", "orders"))),
            profile());

    assertThat(manifest.singletons())
        .extracting(task -> task.entryId())
        .containsExactly("A", "B", "C");
    assertThat(manifest.pairs())
        .extracting(pair -> pair.leftEntryId() + "|" + pair.rightEntryId())
        .containsExactly("A|B", "A|C", "B|C");
    assertThat(manifest.pairs())
        .allSatisfy(
            pair ->
                assertThat(pair.specificFeatureIds())
                    .contains("METHOD:sharedService", "STATEMENT:sharedStatement")
                    .doesNotContain("TABLE:orders"));
    assertThat(manifest.plannedCalls()).isEqualTo(6);
  }

  @Test
  void usesCountOrEitherSideRatioAndKeepsExactFivePercentBoundary() {
    Map<String, JsonNode> count = new LinkedHashMap<>();
    count.put("count-left", methodsEntry("count-left", keys("c", 10), 200).getValue());
    count.put("count-right", methodsEntry("count-right", keys("c", 10), 200).getValue());
    OntologyTaskManifest countManifest =
        OntologyTaskPlanner.plan(
            corpus(count),
            new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 10, 20, 1_000_000, 1_000_000));
    assertThat(hasPair(countManifest, "count-left", "count-right")).isTrue();

    Map<String, JsonNode> ratios = new LinkedHashMap<>();
    ratios.put("boundary-left", methodsEntry("boundary-left", keys("b", 2), 38).getValue());
    ratios.put("boundary-right", methodsEntry("boundary-right", keys("b", 2), 38).getValue());
    ratios.put("any-left", methodsEntry("any-left", keys("a", 2), 0).getValue());
    ratios.put("any-right", methodsEntry("any-right", keys("a", 2), 58).getValue());
    ratios.put("below-left", methodsEntry("below-left", keys("x", 1), 20).getValue());
    ratios.put("below-right", methodsEntry("below-right", keys("x", 1), 20).getValue());
    OntologyTaskManifest ratioManifest = OntologyTaskPlanner.plan(corpus(ratios), profile());
    assertThat(hasPair(ratioManifest, "boundary-left", "boundary-right")).isTrue();
    assertThat(hasPair(ratioManifest, "any-left", "any-right")).isTrue();
    assertThat(hasPair(ratioManifest, "below-left", "below-right")).isFalse();
  }

  @Test
  void exclusionsApplyToNumeratorsDenominatorsAndSpecificFeatures() {
    OntologyTaskManifest manifest =
        OntologyTaskPlanner.plan(
            corpus(
                entry(
                    "left",
                    method("keep", "src/service/A.java", "SERVICE"),
                    method("drop", "src/service/A.java", "SERVICE"),
                    constructor("Left.<init>", "src/service/A.java"),
                    method("generated", "src/generated/A.java", "SERVICE"),
                    statement("s", "orders")),
                entry(
                    "right",
                    method("keep", "src/service/B.java", "SERVICE"),
                    method("drop", "src/service/B.java", "SERVICE"),
                    constructor("Right.<init>", "src/service/B.java"),
                    method("generated", "src/generated/B.java", "SERVICE"),
                    statement("s", "orders"))),
            new OntologyProfile(
                set("drop"), true, set("generated"), 1, 20, 1, 20, 1_000_000, 1_000_000));
    var pair = manifest.pairs().get(0);

    assertThat(pair.leftSize()).isEqualTo(3);
    assertThat(pair.rightSize()).isEqualTo(3);
    assertThat(pair.commonCount()).isEqualTo(3);
    assertThat(pair.specificFeatureIds())
        .contains("METHOD:keep", "STATEMENT:s")
        .doesNotContain("METHOD:drop", "METHOD:Left.<init>", "METHOD:generated", "TABLE:orders");
  }

  @Test
  void tableOnlyCommonalityAndDisjointEntriesDoNotCreatePairs() {
    assertThat(
            OntologyTaskPlanner.plan(
                    corpus(entry("a", table("orders")), entry("b", table("orders"))), profile())
                .pairs())
        .isEmpty();
    assertThat(
            OntologyTaskPlanner.plan(
                    corpus(
                        entry("c", method("c", "src/web/C.java", null)),
                        entry("d", method("d", "src/web/D.java", null))),
                    profile())
                .pairs())
        .isEmpty();
  }

  @Test
  void allSpecificFeatureKindsRespectFrequencyTwentyBoundary() {
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(
        "left20",
        entry(
                "left20",
                method("rare20", "src/service/left20.java", "SERVICE"),
                statement("stmt20", "orders"))
            .getValue());
    entries.put(
        "right20",
        entry(
                "right20",
                method("rare20", "src/service/right20.java", "SERVICE"),
                statement("stmt20", "orders"))
            .getValue());
    for (int i = 0; i < 18; i++)
      entries.put(
          "e20-" + i,
          entry(
                  "e20-" + i,
                  method("rare20", "src/service/" + i + ".java", "SERVICE"),
                  statement("stmt20", "orders"))
              .getValue());
    entries.put(
        "left21",
        entry(
                "left21",
                method("rare21", "src/service/left21.java", "SERVICE"),
                statement("stmt21", "orders"))
            .getValue());
    entries.put(
        "right21",
        entry(
                "right21",
                method("rare21", "src/service/right21.java", "SERVICE"),
                statement("stmt21", "orders"))
            .getValue());
    for (int i = 0; i < 19; i++)
      entries.put(
          "e21-" + i,
          entry(
                  "e21-" + i,
                  method("rare21", "src/service/x" + i + ".java", "SERVICE"),
                  statement("stmt21", "orders"))
              .getValue());

    OntologyTaskManifest manifest = OntologyTaskPlanner.plan(corpus(entries), profile());
    var pair20 =
        manifest.pairs().stream()
            .filter(p -> p.leftEntryId().equals("left20") && p.rightEntryId().equals("right20"))
            .findFirst()
            .orElseThrow();
    assertThat(pair20.specificFeatureIds()).contains("METHOD:rare20", "STATEMENT:stmt20");
    assertThat(hasPair(manifest, "left21", "right21")).isFalse();
  }

  @Test
  void serviceMapperRoleAndConfiguredPathsMakeMethodsSpecific() {
    var pair =
        OntologyTaskPlanner.plan(
                corpus(
                    entry(
                        "left",
                        method("declaredService", "src/other/L.java", "SERVICE"),
                        method("pathService", "src/service/L.java", null),
                        method("pathMapper", "src/mappers/L.java", null),
                        method("mapperRole", "src/other/L.java", "MAPPER"),
                        method("plain", "src/other/L.java", "CONTROLLER"),
                        statement("s", "orders")),
                    entry(
                        "right",
                        method("declaredService", "src/other/R.java", "SERVICE"),
                        method("pathService", "src/service/R.java", null),
                        method("pathMapper", "src/mappers/R.java", null),
                        method("mapperRole", "src/other/R.java", "MAPPER"),
                        method("plain", "src/other/R.java", "CONTROLLER"),
                        statement("s", "orders"))),
                profile())
            .pairs()
            .get(0);

    assertThat(pair.specificFeatureIds())
        .containsExactlyInAnyOrder(
            "METHOD:declaredService",
            "METHOD:pathService",
            "METHOD:pathMapper",
            "METHOD:mapperRole",
            "STATEMENT:s");
  }

  @Test
  void sameControllerNameInDifferentEntriesHasDistinctSingletonTasks() {
    OntologyTaskManifest manifest =
        OntologyTaskPlanner.plan(
            corpus(
                entry("entry-1", method("OrderController", "src/web/A.java", null)),
                entry("entry-2", method("OrderController", "src/web/B.java", null))),
            profile());

    assertThat(manifest.singletons())
        .extracting(task -> task.entryId())
        .containsExactly("entry-1", "entry-2");
    assertThat(manifest.singletons()).extracting(task -> task.taskRef()).doesNotHaveDuplicates();
  }

  @Test
  void pairsAreSortedUnorderedAndNeverTransitive() {
    OntologyTaskManifest manifest =
        OntologyTaskPlanner.plan(
            corpus(
                entry("A", method("ab", "src/service/A.java", "SERVICE")),
                entry(
                    "B",
                    method("ab", "src/service/B.java", "SERVICE"),
                    method("bc", "src/service/B.java", "SERVICE")),
                entry("C", method("bc", "src/service/C.java", "SERVICE"))),
            profile());

    assertThat(manifest.pairs())
        .extracting(pair -> pair.leftEntryId() + pair.rightEntryId())
        .containsExactly("AB", "BC");
    assertThat(hasPair(manifest, "A", "C")).isFalse();
  }

  @Test
  void invalidProfilesRejectZeroDivisionAndInvalidBounds() {
    OntologyEvidenceCorpus corpus =
        corpus(entry("e", method("m", "src/service/E.java", "SERVICE")));
    assertThatThrownBy(
            () ->
                OntologyTaskPlanner.plan(
                    corpus,
                    new OntologyProfile(Set.of(), false, Set.of(), 0, 20, 1, 20, 1_000, 1_000)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                OntologyTaskPlanner.plan(
                    corpus,
                    new OntologyProfile(Set.of(), false, Set.of(), 1, 0, 1, 20, 1_000, 1_000)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                OntologyTaskPlanner.plan(
                    corpus,
                    new OntologyProfile(Set.of(), false, Set.of(), 21, 20, 1, 20, 1_000, 1_000)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                OntologyTaskPlanner.plan(
                    corpus,
                    new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 0, 20, 1_000, 1_000)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                OntologyTaskPlanner.plan(
                    corpus,
                    new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 1, 0, 1_000, 1_000)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                OntologyTaskPlanner.plan(
                    corpus, new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 1, 20, 0, 1_000)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                OntologyTaskPlanner.plan(
                    corpus, new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 1, 20, 1_000, 0)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static OntologyProfile profile() {
    return new OntologyProfile(
        Set.of(),
        false,
        Set.of(),
        1,
        20,
        10,
        20,
        1_000_000,
        1_000_000,
        Set.of("/service/", "/mappers/"));
  }

  private static boolean hasPair(OntologyTaskManifest manifest, String left, String right) {
    return manifest.pairs().stream()
        .anyMatch(pair -> pair.leftEntryId().equals(left) && pair.rightEntryId().equals(right));
  }

  private static OntologyEvidenceCorpus corpus(Map<String, JsonNode> entries) {
    return new OntologyEvidenceCorpus("frozen-source", new LinkedHashMap<>(entries));
  }

  @SafeVarargs
  private static OntologyEvidenceCorpus corpus(Map.Entry<String, JsonNode>... entries) {
    Map<String, JsonNode> map = new LinkedHashMap<>();
    for (Map.Entry<String, JsonNode> entry : entries) map.put(entry.getKey(), entry.getValue());
    return corpus(map);
  }

  private static Map.Entry<String, JsonNode> methodsEntry(
      String id, List<String> shared, int uniqueCount) {
    List<JsonNode> features = new ArrayList<>();
    for (String key : shared) features.add(method(key, "src/service/" + id + ".java", "SERVICE"));
    for (int i = 0; i < uniqueCount; i++)
      features.add(method(id + "-unique-" + i, "src/service/" + id + ".java", "SERVICE"));
    return entry(id, features.toArray(JsonNode[]::new));
  }

  private static List<String> keys(String prefix, int count) {
    List<String> keys = new ArrayList<>();
    for (int i = 0; i < count; i++) keys.add(prefix + i);
    return keys;
  }

  @SafeVarargs
  private static Map.Entry<String, JsonNode> entry(String id, JsonNode... features) {
    ObjectNode root = JsonNodeFactory.instance.objectNode();
    ArrayNode methods = root.putObject("java").putArray("methods");
    ObjectNode persistence = root.putObject("persistence");
    ArrayNode statements = persistence.putArray("statements");
    ArrayNode analyses = persistence.putArray("sqlAnalyses");
    for (JsonNode feature : features) {
      if ("METHOD".equals(feature.path("kind").asText())
          || "CONSTRUCTOR".equals(feature.path("kind").asText())) {
        methods.add(feature);
      } else if ("STATEMENT".equals(feature.path("kind").asText())) {
        statements.add(
            JsonNodeFactory.instance
                .objectNode()
                .put("statementRef", feature.path("statementRef").asText()));
        addAnalysis(analyses, feature.path("table").asText());
      } else if ("TABLE".equals(feature.path("kind").asText())) {
        addAnalysis(analyses, feature.path("table").asText());
      }
    }
    return Map.entry(id, root);
  }

  private static void addAnalysis(ArrayNode analyses, String table) {
    ObjectNode ast = analyses.addObject().putObject("ast");
    ast.put("kind", "TABLE").put("value", table);
    ast.putObject("attributes");
    ast.putArray("children");
  }

  private static JsonNode method(String key, String path, String role) {
    ObjectNode method =
        JsonNodeFactory.instance
            .objectNode()
            .put("methodKey", key)
            .put("kind", "METHOD")
            .put("declaringType", "FixtureType");
    method.putObject("source").put("path", path);
    if (role != null) method.put("declaredRole", role);
    return method;
  }

  private static JsonNode constructor(String key, String path) {
    ObjectNode constructor = (ObjectNode) method(key, path, null);
    constructor.put("kind", "CONSTRUCTOR");
    return constructor;
  }

  private static JsonNode statement(String ref, String table) {
    return JsonNodeFactory.instance
        .objectNode()
        .put("kind", "STATEMENT")
        .put("statementRef", ref)
        .put("table", table);
  }

  private static JsonNode table(String name) {
    return JsonNodeFactory.instance.objectNode().put("kind", "TABLE").put("table", name);
  }

  private static Set<String> set(String... values) {
    return new LinkedHashSet<>(List.of(values));
  }
}
