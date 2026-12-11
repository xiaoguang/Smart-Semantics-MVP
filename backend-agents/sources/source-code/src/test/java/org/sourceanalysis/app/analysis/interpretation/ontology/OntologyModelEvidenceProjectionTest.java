package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Direct tests for the deterministic, task-local projection sent to a model. */
class OntologyModelEvidenceProjectionTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String PROJECTION_CLASS =
      "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyModelEvidenceProjection";

  @Test
  void sourceLabelsUseDeliveredAliasLocatorsWithoutChangingCompactPayloadOrBodyIdentity() throws Exception {
    ObjectNode basis = input("source-labels", List.of("S7687", "S7688", "S3", "S4", "S5"), List.of("U1"));
    ArrayNode units = basis.withArray("sourceUnits");
    for (JsonNode raw : units) ((ObjectNode) raw).put("role", "FUNCTION").put("technicalState", "RECOVERED_FULL_FILE");
    ((ObjectNode) units.get(1)).put("bodyRef", "B1"); // Shared text does not share a file identity.
    ((ObjectNode) units.get(2)).put("technicalState", "SAVED").put("role", "FILE_FALLBACK");
    ((ObjectNode) units.get(3)).put("technicalState", "SAVED");
    ObjectNode map = JSON.createObjectNode();
    ArrayNode locators = map.putArray("sourceLocators");
    locator(locators, "S7687", "web/MaterialInOutList.vue");
    locator(locators, "S7688", "web/StockPriceInOutList.vue");
    locator(locators, "S3", "web/Fallback.vue");
    locator(locators, "S4", "web/Partial.vue");
    locator(locators, "not-delivered", "web/Absent.vue");
    locator(locators, "B1", "web/BodyIsNotAlias.vue");
    ObjectNode before = basis.deepCopy(), mapBefore = map.deepCopy();
    Projection projected = projectLabels(basis, map);
    ObjectNode labels = JSON.createObjectNode().put("S7687", "web/MaterialInOutList.vue")
        .put("S7688", "web/StockPriceInOutList.vue").put("S3", "web/Fallback.vue");
    assertThat(projected.input().path("sourceLabels")).isEqualTo(labels);
    ObjectNode withoutLabels = projected.input().deepCopy(); withoutLabels.remove("sourceLabels");
    assertThat(CANONICAL.encodeCanonical(withoutLabels))
        .isEqualTo(CANONICAL.encodeCanonical(OntologyModelEvidenceProjection.projectReading(basis, map).input()));
    assertThat(projected.input().path("schemaVersion").asText())
        .isEqualTo("ontology-model-reading-with-shared-navigation");
    assertThat(projected.receipt().path("ruleVersion").asText()).isEqualTo("ontology-model-reading-with-source-labels");
    assertThat(projected.receipt().path("modelEvidenceSha256").asText()).isEqualTo(sha256(projected.input()));
    assertThat(projected.receipt().at("/byteCounts/modelEvidence").intValue())
        .isEqualTo(CANONICAL.encodeCanonical(projected.input()).copyToByteArray().length);
    assertThat(projected.receipt().path("sourceLocatorsSha256").asText()).isEqualTo(sha256(locators));
    assertThat(basis).isEqualTo(before); assertThat(map).isEqualTo(mapBefore);
    ObjectNode otherMap = map.deepCopy();
    ((ObjectNode) otherMap.path("sourceLocators").get(0)).put("path", "other/Own.vue");
    ObjectNode otherBasis = basis.deepCopy(); ((ObjectNode) otherBasis.path("task")).put("taskRef", "other-task");
    Projection otherTask = projectLabels(otherBasis, otherMap);
    assertThat(otherTask.input().at("/sourceLabels/S7687").asText()).isEqualTo("other/Own.vue");
    assertThat(otherTask.receipt().path("taskRef").asText()).isEqualTo("other-task");
    assertThat(projectLabels(basis, map).input().path("sourceLabels")).isEqualTo(labels);
  }

  @Test
  void sourceLabelsOmitInvalidPathsAndNonuniqueDeliveredAliasesButRetainStrictLocatorConflicts() {
    ObjectNode basis = input("source-labels-invalid", List.of("S1"), List.of("U1"));
    ((ObjectNode) basis.path("sourceUnits").get(0)).put("role", "FUNCTION").put("technicalState", "RECOVERED_FULL_FILE");
    for (String path : List.of("", "/private/file.vue", "../outside.vue", "web/../outside.vue", "web/./File.vue",
        "C:/host/File.vue", "web//File.vue", "web/", "web\\File.vue")) {
      ObjectNode map = JSON.createObjectNode(); locator(map.putArray("sourceLocators"), "S1", path);
      assertThat(projectLabels(basis, map).input().path("sourceLabels")).as(path).isEmpty();
    }
    ObjectNode map = JSON.createObjectNode(); locator(map.putArray("sourceLocators"), "S1", "web/Own.vue");
    basis.withArray("sourceUnits").add(basis.path("sourceUnits").get(0).deepCopy());
    assertThat(projectLabels(basis, map).input().path("sourceLabels")).isEmpty();
    locator(map.withArray("sourceLocators"), "S1", "other/Conflicting.vue");
    assertThatThrownBy(() -> projectLabels(basis, map)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void sourceLabelsRestoreRegeneratesOwnFileIdentityEvenWhenReceiptHashesAreRecomputed() throws Exception {
    UseTaskManifest.Task task = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03Scoped()).tasks()
        .stream().filter(value -> value.kind() == OntologyUseKind.LOCAL).findFirst().orElseThrow();
    ObjectNode basis = input(task.taskRef(), List.of("S1"), List.of("U1"));
    ((ObjectNode) basis.path("sourceUnits").get(0)).put("role", "FUNCTION").put("technicalState", "RECOVERED_FULL_FILE");
    ObjectNode map = JSON.createObjectNode(); locator(map.putArray("sourceLocators"), "S1", "web/Own.vue");
    Projection labeled = projectLabels(basis, map);
    assertThat(OntologyModelEvidenceProjection.restoreReadingWithSourceLabels(task, labeled.input(), labeled.receipt(), map))
        .isEqualTo(basis);
    assertThatThrownBy(() -> OntologyModelEvidenceProjection.restoreReading(task, labeled.input(), labeled.receipt(), map))
        .isInstanceOf(IllegalArgumentException.class);
    for (ObjectNode labels : List.of(JSON.createObjectNode().put("S1", "other/ValidButWrong.vue"),
        JSON.createObjectNode(), JSON.createObjectNode().put("S1", "web/Own.vue").put("B1", "web/Own.vue"))) {
      ObjectNode changed = labeled.input().deepCopy(); changed.set("sourceLabels", labels);
      ObjectNode receipt = labeled.receipt().deepCopy().put("modelEvidenceSha256", sha256(changed));
      ((ObjectNode) receipt.path("byteCounts")).put("modelEvidence", CANONICAL.encodeCanonical(changed).copyToByteArray().length);
      assertThatThrownBy(() -> OntologyModelEvidenceProjection.restoreReadingWithSourceLabels(task, changed, receipt, map))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  private static void locator(ArrayNode locators, String alias, String path) {
    ObjectNode row = locators.addObject().put("unitRef", alias).put("path", path).put("sha256", "a".repeat(64));
    // The authenticated file digest intentionally differs from the delivered body projection.
    row.putObject("range").put("startOffsetUtf16", 0).put("lengthUtf16", 100).put("startLine", 1).put("endLine", 8);
  }

  private static Projection projectLabels(ObjectNode basis, ObjectNode map) {
    try {
      Method method = OntologyModelEvidenceProjection.class.getMethod("projectReadingWithSourceLabels", ObjectNode.class, ObjectNode.class);
      Object result = method.invoke(null, basis, map);
      return new Projection((ObjectNode) result.getClass().getMethod("input").invoke(result),
          (ObjectNode) result.getClass().getMethod("receipt").invoke(result));
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException missing) {
      throw new AssertionError("source label projection is missing", missing);
    }
  }

  @Test
  void projectsOnlyMeasuredPartialNavigationAndRecordsCanonicalGapHashes() throws Exception {
    ObjectNode input = input("task-projection", List.of("S1", "S2"), List.of("U1", "U2"));
    ArrayNode originalGaps = input.putArray("technicalGaps");
    originalGaps.add(partialNavigation(3, List.of("S2", "S-gone"), List.of("U2", "U-gone")));
    ArrayNode originalCopy = originalGaps.deepCopy();

    Projection result = project(input);

    JsonNode gap = result.input().path("technicalGaps").get(0);
    assertThat(gap.path("code").asText()).isEqualTo("PARTIAL_NAVIGATION");
    assertThat(gap.path("count").asInt()).isEqualTo(3);
    assertThat(gap.has("preparationImpact")).isFalse();
    assertThat(gap.has("sourceScope")).isFalse();
    assertThat(textValues(gap.path("sourceUnitRefs"))).containsExactly("S2");
    assertThat(textValues(gap.path("useRefs"))).containsExactly("U2");
    assertReceipt(result, "task-projection", originalCopy, result.input().path("technicalGaps"));
    assertThat(result.receipt().path("removedEntries").size()).isPositive();
  }

  @Test
  void preservesReferenceOrderForAProperSourceSubset() throws Exception {
    ObjectNode input = input("task-subset", List.of("S1", "S2", "S3"), List.of("U1", "U2", "U3"));
    input.withArray("technicalGaps").add(
        partialNavigation(2, List.of("S3", "S1"), List.of("U3", "U1")));

    Projection result = project(input);

    JsonNode gap = result.input().path("technicalGaps").get(0);
    assertThat(textValues(gap.path("sourceUnitRefs"))).containsExactly("S3", "S1");
    assertThat(textValues(gap.path("useRefs"))).containsExactly("U3", "U1");
    assertThat(gap.path("sourceScope").isMissingNode()).isTrue();
  }

  @Test
  void replacesOnlyExactCoverageOfCurrentSourceUnitsWithTheShortScope() throws Exception {
    ObjectNode input = input("task-all-sources", List.of("S1", "S2"), List.of("U1", "U2"));
    input.withArray("technicalGaps").add(
        partialNavigation(1, List.of("S2", "S1"), List.of("U2")));

    Projection result = project(input);

    JsonNode gap = result.input().path("technicalGaps").get(0);
    assertThat(gap.path("sourceScope").asText()).isEqualTo("ALL_INPUT_SOURCE_UNITS");
    assertThat(gap.has("sourceUnitRefs")).isFalse();
    assertThat(textValues(gap.path("useRefs"))).containsExactly("U2");
    assertThat(gap.path("count").asInt()).isEqualTo(1);
  }

  @Test
  void leavesAValidGapWholeWhenNoCurrentNavigationReferenceIntersects() throws Exception {
    ObjectNode input = input("task-no-intersection", List.of("S1", "S2"), List.of("U1", "U2"));
    input.withArray("technicalGaps").add(
        partialNavigation(2, List.of("S-gone"), List.of("U-gone")));
    ArrayNode originalGaps = input.path("technicalGaps").deepCopy();

    Projection result = project(input);

    assertThat(result.input().path("technicalGaps")).isEqualTo(originalGaps);
    assertThat(result.receipt().path("removedEntries")).isEmpty();
    assertReceipt(result, "task-no-intersection", originalGaps, originalGaps);
  }

  @Test
  void conservativelyRetainsMissingLiteralUnknownExtendedAndMalformedGaps() throws Exception {
    ObjectNode input = input("task-conservative", List.of("S1", "S2"), List.of("U1", "U2"));
    ArrayNode gaps = input.putArray("technicalGaps");
    gaps.addObject().put("code", "MISSING_SOURCE_LITERAL").put("detail", "source literal absent");
    gaps.add(partialNavigationWithCode("UNRECOGNIZED_NAVIGATION_GAP", 1,
        List.of("S1"), List.of("U1")));
    ObjectNode extended = partialNavigation(1, List.of("S1"), List.of("U1"));
    extended.put("detail", "unknown extension field");
    gaps.add(extended);
    gaps.add(partialNavigation(0, List.of("S1"), List.of("U1")));
    ObjectNode fractional = partialNavigation(1, List.of("S1"), List.of("U1"));
    fractional.put("count", "1.5");
    gaps.add(fractional);
    gaps.add(partialNavigation(1, List.of("S1", "S1"), List.of("U1")));
    ObjectNode complex = partialNavigation(1, List.of("S1"), List.of("U1"));
    complex.putArray("sourceUnitRefs").addObject().put("ref", "S1");
    gaps.add(complex);
    ArrayNode originalGaps = gaps.deepCopy();

    Projection result = project(input);

    assertThat(result.input().path("technicalGaps")).isEqualTo(originalGaps);
    assertThat(result.receipt().path("removedEntries")).isEmpty();
    assertReceipt(result, "task-conservative", originalGaps, originalGaps);
  }

  @Test
  void changesOnlyTechnicalGapsAndLeavesTheOriginalInputUntouched() throws Exception {
    ObjectNode input = input("task-input-preservation", List.of("S1", "S2"), List.of("U1", "U2"));
    input.withArray("technicalGaps").add(partialNavigation(2, List.of("S1"), List.of("U1")));
    ObjectNode before = input.deepCopy();

    Projection result = project(input);

    ObjectNode expected = before.deepCopy();
    ArrayNode projectedGaps = JSON.createArrayNode();
    ObjectNode projectedGap = projectedGaps.addObject().put("code", "PARTIAL_NAVIGATION").put("count", 2);
    projectedGap.putArray("sourceUnitRefs").add("S1");
    projectedGap.putArray("useRefs").add("U1");
    expected.set("technicalGaps", projectedGaps);
    assertThat(input).isEqualTo(before);
    assertThat(result.input()).isEqualTo(expected);
    for (String field : List.of("task", "bodyStore", "sourceUnits", "uses", "necessaryLinks",
        "selectionInventory", "taskPrerequisites")) {
      assertThat(result.input().path(field)).as(field).isEqualTo(before.path(field));
    }
  }

  @Test
  void isDeterministicAcrossCallsAndKeepsReceiptsTaskScoped() throws Exception {
    ObjectNode firstInput = input("task-first", List.of("S1", "S2"), List.of("U1", "U2"));
    firstInput.withArray("technicalGaps").add(
        partialNavigation(2, List.of("S2", "S-gone"), List.of("U2", "U-gone")));
    ObjectNode secondInput = firstInput.deepCopy();
    ((ObjectNode) secondInput.path("task")).put("taskRef", "task-second");

    Projection first = project(firstInput);
    Projection second = project(secondInput);
    Projection repeatedFirst = project(firstInput);

    assertThat(repeatedFirst.input()).isEqualTo(first.input());
    assertThat(repeatedFirst.receipt()).isEqualTo(first.receipt());
    assertThat(first.receipt().path("taskRef").asText()).isEqualTo("task-first");
    assertThat(second.receipt().path("taskRef").asText()).isEqualTo("task-second");
    assertThat(second.receipt()).isNotEqualTo(first.receipt());
  }

  private static ObjectNode input(String taskRef, List<String> unitRefs, List<String> useRefs) {
    ObjectNode input = JSON.createObjectNode();
    ObjectNode task = input.putObject("task").put("taskRef", taskRef).put("kind", "LOCAL");
    task.putArray("entryIds").add("E1");
    ArrayNode taskUses = task.putArray("useRefs");
    useRefs.forEach(taskUses::add);

    ArrayNode bodies = input.putArray("bodyStore");
    ArrayNode units = input.putArray("sourceUnits");
    for (int i = 0; i < unitRefs.size(); i++) {
      String unitRef = unitRefs.get(i);
      String bodyRef = "B" + (i + 1);
      bodies.addObject().put("bodyRef", bodyRef).put("text", "opaque frozen input " + (i + 1));
      ObjectNode unit = units.addObject().put("unitRef", unitRef).put("bodyRef", bodyRef);
      if (!useRefs.isEmpty()) unit.putArray("useRefs").add(useRefs.get(i % useRefs.size()));
    }

    ArrayNode uses = input.putArray("uses");
    useRefs.forEach(ref -> uses.addObject().put("useRef", ref).put("role", "NAVIGATION"));
    ArrayNode links = input.putArray("necessaryLinks");
    if (unitRefs.size() > 1) {
      links.addObject().put("linkRef", "L1").put("kind", "JAVA_CALL")
          .put("fromUnitRef", unitRefs.get(0)).put("toUnitRef", unitRefs.get(1));
    }
    input.putArray("technicalGaps");
    input.putArray("selectionInventory");
    input.putArray("taskPrerequisites").add(localPrerequisite());
    return input;
  }

  private static ObjectNode localPrerequisite() {
    ObjectNode snapshot = JSON.createObjectNode().put("taskRef", "task-prior").put("kind", "LOCAL");
    ObjectNode response = snapshot.putObject("response").put("taskRef", "task-prior").put("kind", "LOCAL");
    ObjectNode ontology = response.putObject("ontology");
    for (String category : List.of("entities", "identities", "properties", "relations", "actions",
        "rules", "processes", "dimensions", "measures", "metrics")) {
      ontology.putArray(category);
    }
    response.putObject("sourceObservations");
    snapshot.putObject("diagnostics");
    snapshot.putArray("validReferences");
    return snapshot;
  }

  private static ObjectNode partialNavigation(int count, List<String> sourceUnitRefs, List<String> useRefs) {
    return partialNavigationWithCode("PARTIAL_NAVIGATION", count, sourceUnitRefs, useRefs);
  }

  private static ObjectNode partialNavigationWithCode(
      String code, int count, List<String> sourceUnitRefs, List<String> useRefs) {
    ObjectNode gap = JSON.createObjectNode().put("code", code).put("count", count)
        .put("preparationImpact", "PARTIAL_INDEX");
    ArrayNode sourceUnits = gap.putArray("sourceUnitRefs");
    sourceUnitRefs.forEach(sourceUnits::add);
    ArrayNode uses = gap.putArray("useRefs");
    useRefs.forEach(uses::add);
    return gap;
  }

  private static void assertReceipt(
      Projection result, String taskRef, JsonNode originalGaps, JsonNode projectedGaps) throws Exception {
    assertThat(result.receipt().path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(result.receipt().path("ruleVersion").asText())
        .isEqualTo("ontology-model-evidence-projection-v1");
    assertThat(result.receipt().path("originalGapsSha256").asText()).isEqualTo(sha256(originalGaps));
    assertThat(result.receipt().path("projectedGapsSha256").asText()).isEqualTo(sha256(projectedGaps));
    assertThat(result.receipt().path("removedEntries").isArray()).isTrue();
    assertThat(result.receipt().has("receiptSha256")).isFalse();
    assertThat(result.receipt().has("inputFingerprint")).isFalse();
  }

  private static String sha256(JsonNode value) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
        .digest(CANONICAL.encodeCanonical(value).copyToByteArray()));
  }

  private static List<String> textValues(JsonNode array) {
    List<String> values = new ArrayList<>();
    array.forEach(value -> values.add(value.asText()));
    return List.copyOf(values);
  }

  private static Projection project(ObjectNode input) {
    try {
      Class<?> projection = Class.forName(PROJECTION_CLASS);
      Method method = projection.getMethod("project", ObjectNode.class);
      Object result = method.invoke(null, input);
      return new Projection((ObjectNode) result.getClass().getMethod("input").invoke(result),
          (ObjectNode) result.getClass().getMethod("receipt").invoke(result));
    } catch (ClassNotFoundException | NoSuchMethodException missing) {
      throw new AssertionError("pure ontology model evidence projection is missing", missing);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError(failure);
    }
  }

  private record Projection(ObjectNode input, ObjectNode receipt) {}
}
