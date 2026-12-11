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
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Direct contracts for the new model view, separate from its complete effective basis. */
class OntologyCompactReadingProjectionTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String RULE = "ontology-model-reading-with-shared-navigation";
  private static final Set<String> STATISTICS = Set.of("commonFeatureIds", "specificFeatureIds",
      "specificFeatureFrequencies", "leftSize", "rightSize", "commonCount");

  @Test
  void capturedDiagnosticTemplatesPreserveAll67OccurrencesAcrossPrerequisites() throws Exception {
    // Extracted only taskPrerequisites[*].diagnostics.diagnostics from the original input SHA
    // d31cdf8a6c1c5f58211ecec94aca9a6652aae0d80c8ab2cb3519113f57f7b161.
    JsonNode actual;
    try (var stream = OntologyCompactReadingProjectionTest.class.getResourceAsStream(
        "/analysis/ontology/compact-real-diagnostics.json")) {
      assertThat(stream).isNotNull();
      actual = JSON.readTree(stream);
    }
    assertThat(actual).hasSize(2);
    assertThat(actual.get(0)).hasSize(36);
    assertThat(actual.get(1)).hasSize(31);
    Basis fixture = localBasis();
    ArrayNode prerequisites = fixture.input().putArray("taskPrerequisites");
    for (JsonNode diagnostics : actual) {
      ObjectNode report = prerequisites.addObject().putObject("diagnostics");
      report.set("diagnostics", diagnostics.deepCopy());
      report.putArray("isolatedRecords").addObject().put("path", "/neutral/retained");
    }
    fixture.input().putArray("pendingReadingCandidates").addObject().put("state", "UNVERIFIED_PRIOR_CANDIDATE");
    ObjectNode before = fixture.input().deepCopy();
    Projection projected = project(fixture.input(), fixture.sourceMap());
    assertThat(projected.input().at("/readingColumnShapes/diagnosticTemplates")).hasSize(3);
    assertThat(projected.input().at("/readingColumnShapes/diagnosticReports")).hasSize(2);
    assertThat(decodeDiagnosticReports(projected.input())).containsExactly(actual.get(0), actual.get(1));
    assertThat(projected.input().at("/taskPrerequisites/0/diagnostics/isolatedRecords"))
        .isEqualTo(before.at("/taskPrerequisites/0/diagnostics/isolatedRecords"));
    assertThat(projected.input().path("pendingReadingCandidates")).isEqualTo(before.path("pendingReadingCandidates"));
    assertThat(fixture.input()).isEqualTo(before);
    UseTaskManifest.Task task = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03Scoped())
        .task(before.path("task").path("taskRef").textValue());
    assertThat(OntologyModelEvidenceProjection.restoreReading(task, projected.input(),
        projected.receipt(), fixture.sourceMap())).isEqualTo(before);
    verify(before, projected.input(), projected.receipt(), fixture.sourceMap());

    ObjectNode changedTemplate = projected.input();
    ((ArrayNode) changedTemplate.at("/readingColumnShapes/diagnosticTemplates/0/1")).add("tampered");
    assertRejected(before, changedTemplate, projected.receipt(), fixture.sourceMap());
    assertThatThrownBy(() -> OntologyModelEvidenceProjection.restoreReading(task, changedTemplate,
        projected.receipt(), fixture.sourceMap())).isInstanceOf(IllegalArgumentException.class);
    ObjectNode changedTarget = projected.input();
    ((ArrayNode) changedTarget.at("/taskPrerequisites/0/diagnostics/diagnostics/0")).set(1, JSON.getNodeFactory().textNode("/changed"));
    assertRejected(before, changedTarget, projected.receipt(), fixture.sourceMap());
    ObjectNode changedReports = projected.input();
    ((ArrayNode) changedReports.at("/readingColumnShapes/diagnosticReports")).set(0, JSON.getNodeFactory().numberNode(1));
    assertThatThrownBy(() -> OntologyModelEvidenceProjection.restoreReading(task, changedReports,
        projected.receipt(), fixture.sourceMap())).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void diagnosticsShareCompleteUnknownTemplatesAndPreserveDuplicatesAndReportScope() {
    Basis fixture = localBasis();
    ArrayNode prerequisites = fixture.input().putArray("taskPrerequisites");
    ObjectNode template = JSON.createObjectNode().put("code", "neutral-code").put("expected", "exact")
        .putNull("actual");
    template.putArray("sourceRefs").add("source-a").add("source-b");
    template.putObject("extension").putArray("ordered").add(2).add(1);
    ObjectNode other = template.deepCopy();
    ((ArrayNode) other.at("/extension/ordered")).add(0);
    ArrayNode first = prerequisites.addObject().putObject("diagnostics").putArray("diagnostics");
    first.add(template.deepCopy().put("targetRef", "/one"));
    first.add(other.deepCopy().put("targetRef", "/two"));
    first.add(template.deepCopy().put("targetRef", "/one"));
    ArrayNode second = prerequisites.addObject().putObject("diagnostics").putArray("diagnostics");
    second.add(template.deepCopy().put("targetRef", "/three"));
    ArrayNode fallback = prerequisites.addObject().putObject("diagnostics").putArray("diagnostics");
    fallback.add(template.deepCopy().put("targetRef", "/retained")); fallback.addObject().putNull("targetRef");
    ObjectNode before = fixture.input().deepCopy();
    Projection projected = project(before, fixture.sourceMap());
    assertThat(projected.input().at("/readingColumnShapes/diagnosticTemplates")).hasSize(2);
    assertThat(decodeDiagnosticReports(projected.input())).containsExactly(first, second);
    assertThat(projected.input().at("/taskPrerequisites/2/diagnostics/diagnostics")).isEqualTo(fallback);
    verify(before, projected.input(), projected.receipt(), fixture.sourceMap());
    ObjectNode orderChanged = projected.input();
    ArrayNode encoded = (ArrayNode) orderChanged.at("/taskPrerequisites/0/diagnostics/diagnostics");
    JsonNode saved = encoded.get(0).deepCopy(); encoded.set(0, encoded.get(1).deepCopy()); encoded.set(1, saved);
    assertRejected(before, orderChanged, projected.receipt(), fixture.sourceMap());
  }

  @Test
  void unsupportedDiagnosticShapesRemainUnchangedAndDoNotCreateColumns() {
    Basis fixture = localBasis();
    ArrayNode prerequisites = fixture.input().putArray("taskPrerequisites");
    prerequisites.addObject();
    prerequisites.addObject().putNull("diagnostics");
    prerequisites.addObject().put("diagnostics", "opaque");
    prerequisites.addObject().putObject("diagnostics").putNull("diagnostics");
    prerequisites.addObject().putObject("diagnostics").put("diagnostics", 7);
    prerequisites.addObject().putObject("diagnostics").putArray("diagnostics");
    ArrayNode absent = prerequisites.addObject().putObject("diagnostics").putArray("diagnostics");
    absent.addObject().put("code", "no-target");
    ArrayNode nullTarget = prerequisites.addObject().putObject("diagnostics").putArray("diagnostics");
    nullTarget.addObject().putNull("targetRef");
    ArrayNode numberTarget = prerequisites.addObject().putObject("diagnostics").putArray("diagnostics");
    numberTarget.addObject().put("targetRef", 1);
    ArrayNode mixed = prerequisites.addObject().putObject("diagnostics").putArray("diagnostics");
    mixed.addObject().put("targetRef", "/valid"); mixed.add("opaque-row");
    ObjectNode before = fixture.input().deepCopy();
    Projection projected = project(before, fixture.sourceMap());
    assertThat(projected.input().path("taskPrerequisites")).isEqualTo(before.path("taskPrerequisites"));
    assertThat(projected.input().path("readingColumnShapes").has("diagnosticFacts")).isFalse();
    assertThat(projected.input().path("readingColumnShapes").has("diagnosticTemplates")).isFalse();
    assertThat(projected.input().path("readingColumnShapes").has("diagnosticReports")).isFalse();
    verify(before, projected.input(), projected.receipt(), fixture.sourceMap());
    UseTaskManifest.Task task = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03Scoped())
        .task(before.path("task").path("taskRef").textValue());
    assertThat(OntologyModelEvidenceProjection.restoreReading(task, projected.input(),
        projected.receipt(), fixture.sourceMap())).isEqualTo(before);
    for (JsonNode value : List.of(JSON.nullNode(), JSON.getNodeFactory().textNode("opaque"), JSON.createObjectNode())) {
      ObjectNode outer = fixture.input().deepCopy();
      outer.set("taskPrerequisites", value.deepCopy());
      Projection unchanged = project(outer, fixture.sourceMap());
      assertThat(unchanged.input().path("taskPrerequisites")).isEqualTo(value);
      assertThat(unchanged.input().path("readingColumnShapes").has("diagnosticTemplates")).isFalse();
      assertThat(OntologyModelEvidenceProjection.restoreReading(task, unchanged.input(),
          unchanged.receipt(), fixture.sourceMap())).isEqualTo(outer);
    }
  }

  private static List<JsonNode> decodeDiagnosticReports(ObjectNode model) {
    JsonNode shapes = model.at("/readingColumnShapes/diagnosticFacts");
    JsonNode templates = model.at("/readingColumnShapes/diagnosticTemplates");
    JsonNode indices = model.at("/readingColumnShapes/diagnosticReports");
    List<JsonNode> reports = new ArrayList<>();
    for (JsonNode index : indices) {
      assertThat(index.isIntegralNumber()).isTrue();
      JsonNode encoded = model.path("taskPrerequisites").get(index.intValue()).at("/diagnostics/diagnostics");
      ArrayNode decoded = JSON.createArrayNode();
      for (JsonNode pair : encoded) {
        assertThat(pair.isArray()).isTrue();
        assertThat(pair).hasSize(2);
        assertThat(pair.get(0).isIntegralNumber()).isTrue();
        assertThat(pair.get(1).isTextual()).isTrue();
        JsonNode template = templates.get(pair.get(0).intValue());
        assertThat(template).hasSize(2);
        ObjectNode row = readColumns(shapes, template.get(0), template.get(1));
        assertThat(row.has("targetRef")).isFalse();
        row.set("targetRef", pair.get(1).deepCopy());
        decoded.add(row);
      }
      reports.add(decoded);
    }
    return reports;
  }

  @Test
  void columnsPreserveUnknownFieldsMissingNullAndOrderedOperands() {
    Basis fixture = localBasis();
    ObjectNode first = sourceTemplate(fixture).put("unitRef", "reading-one");
    first.putObject("unknownExtension").putArray("operands").add("left").add("right");
    first.remove("selectionRefs");
    ObjectNode second = first.deepCopy().put("unitRef", "reading-two");
    second.putNull("selectionRefs");
    ObjectNode third = first.deepCopy().put("unitRef", "reading-three");
    third.putArray("selectionRefs");
    third.withObject("/unknownExtension").putArray("operands").add("right").add("left");
    fixture.input().putArray("sourceUnits").add(first).add(second).add(third);

    Projection projected = project(fixture.input());

    assertThat(decodeSources(projected.input())).containsExactly(first, second, third);
    assertThat(projected.input().path("schemaVersion").asText()).isEqualTo(RULE);
    assertThat(projected.input().path("readingColumnShapes").isObject()).isTrue();
    for (String field : List.of("bodyStore", "uses", "selectionInventory", "technicalGaps")) {
      assertThat(projected.input().get(field)).as(field).isEqualTo(fixture.input().get(field));
    }
  }

  @Test
  void sharesVerifiedPhysicalSourcesWithoutCombiningAliasMemberships() {
    Basis fixture = localBasis();
    ObjectNode first = sourceTemplate(fixture).put("unitRef", "reading-one");
    first.putArray("useRefs").add("use-second").add("use-first");
    first.putArray("selectionRefs").add("selection-one");
    ObjectNode second = first.deepCopy().put("unitRef", "reading-two");
    second.putArray("useRefs").add("use-third");
    second.putArray("selectionRefs").add("selection-two").add("selection-one");
    fixture.input().putArray("sourceUnits").add(first).add(second);
    ObjectNode map = locatorMap(fixture, "reading-one", "reading-two");

    Projection projected = project(fixture.input(), map);

    assertThat(projected.input().path("sourceUnits")).hasSize(1);
    assertThat(projected.input().path("sourceUnits").get(0).get(2)).hasSize(2);
    assertThat(decodeSources(projected.input())).containsExactly(first, second);
    verify(fixture.input(), projected.input(), projected.receipt(), map);
  }

  @Test
  void sharedSourcesRestoreInterleavedIdsAndNestedReservedNamesInOrder() {
    Basis fixture = localBasis();
    ObjectNode first = sourceTemplate(fixture).put("unitRef", "source-A1");
    first.put("basisSchemaVersion", "business value");
    first.putObject("readingColumnShapes").put("business value", true);
    ObjectNode middle = first.deepCopy().put("unitRef", "source-B")
        .put("technicalState", "CANDIDATES");
    ObjectNode last = first.deepCopy().put("unitRef", "source-A2");
    fixture.input().putArray("sourceUnits").add(first).add(middle).add(last);
    ObjectNode map = locatorMap(fixture, "source-A1", "source-B", "source-A2");

    Projection projected = project(fixture.input(), map);

    assertThat(decodeSources(projected.input())).containsExactly(first, middle, last);
    verify(fixture.input(), projected.input(), projected.receipt(), map);
    UseTaskManifest.Task task = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03Scoped())
        .task(fixture.input().path("task").path("taskRef").textValue());
    assertThat(OntologyModelEvidenceProjection.restoreReading(task, projected.input(),
        projected.receipt(), map)).isEqualTo(fixture.input());
    ObjectNode changedOrder = fixture.input().deepCopy();
    changedOrder.putArray("sourceUnits").add(last).add(middle).add(first);
    assertRejected(changedOrder, projected.input(), projected.receipt(), map);
    ObjectNode missingGroup = projected.input().deepCopy();
    ((ArrayNode) missingGroup.path("sourceUnits")).remove(0);
    assertRejected(fixture.input(), missingGroup, projected.receipt(), map);
  }

  @Test
  void preservesTheEffectiveBasisSchemaVersionAndRejectsReservedTopLevelFields() {
    Basis fixture = localBasis();
    for (String version : List.of("ontology-use-input-v2", "ontology-use-input-v3",
        "ontology-use-input-v4")) {
      ObjectNode basis = fixture.input().deepCopy().put("schemaVersion", version);
      Projection projected = project(basis, fixture.sourceMap());
      assertThat(projected.input().path("schemaVersion").asText()).isEqualTo(RULE);
      assertThat(projected.input().path("basisSchemaVersion")).isEqualTo(basis.get("schemaVersion"));
      verify(basis, projected.input(), projected.receipt(), fixture.sourceMap());
      ObjectNode changedModel = projected.input().deepCopy().put("basisSchemaVersion", "altered");
      assertRejected(basis, changedModel, projected.receipt(), fixture.sourceMap());
    }
    for (String reserved : List.of("basisSchemaVersion", "readingColumnShapes")) {
      for (boolean nullValue : List.of(false, true)) {
        ObjectNode basis = fixture.input().deepCopy();
        if (nullValue) basis.putNull(reserved);
        else basis.putObject(reserved).put("businessValue", true);
        ObjectNode before = basis.deepCopy();
        assertThatThrownBy(() -> project(basis, fixture.sourceMap()))
            .as("reserved top-level field %s, null=%s", reserved, nullValue)
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(basis).isEqualTo(before);
      }
    }
  }

  @Test
  void missingAuthenticatedHashPreventsCrossAliasPhysicalSharing() {
    Basis fixture = localBasis();
    ObjectNode first = sourceTemplate(fixture).put("unitRef", "reading-one");
    ObjectNode second = first.deepCopy().put("unitRef", "reading-two");
    fixture.input().putArray("sourceUnits").add(first).add(second);
    ObjectNode map = locatorMap(fixture, "reading-one", "reading-two");
    map.withArray("sourceLocators").forEach(row -> ((ObjectNode) row).remove("sha256"));

    Projection withoutHash = project(fixture.input(), map);
    Projection withoutMap = project(fixture.input());

    assertThat(withoutHash.input().path("sourceUnits")).hasSize(2);
    assertThat(withoutMap.input().path("sourceUnits")).hasSize(2);
    assertThat(decodeSources(withoutHash.input())).containsExactly(first, second);
    assertThat(decodeSources(withoutMap.input())).containsExactly(first, second);
  }

  @Test
  void incompleteInvalidOrUnknownRangesNeverProveCrossAliasSharing() {
    Basis fixture = localBasis();
    ObjectNode first = sourceTemplate(fixture).put("unitRef", "range-a");
    ObjectNode second = first.deepCopy().put("unitRef", "range-b");
    fixture.input().putArray("sourceUnits").add(first).add(second);
    ObjectNode complete = (ObjectNode) locatorMap(fixture, "range-a")
        .path("sourceLocators").get(0).path("range");
    List<ObjectNode> insufficient = List.of(
        JSON.createObjectNode().put("startLine", 1),
        JSON.createObjectNode().put("legacyStart", 1).put("legacyEnd", 3),
        complete.deepCopy().put("startOffsetUtf16", -1),
        complete.deepCopy().put("lengthUtf16", -1),
        complete.deepCopy().put("startOffsetUtf16", Integer.MAX_VALUE).put("lengthUtf16", 1),
        complete.deepCopy().put("startLine", 0),
        complete.deepCopy().put("startLine", 3).put("endLine", 2),
        complete.deepCopy().put("startOffsetUtf16", "0"));
    for (ObjectNode range : insufficient) {
      ObjectNode map = locatorMap(fixture, "range-a", "range-b");
      map.path("sourceLocators").forEach(locator -> ((ObjectNode) locator).set("range", range.deepCopy()));
      Projection projected = project(fixture.input(), map);
      assertThat(projected.input().path("sourceUnits")).as("range %s", range).hasSize(2);
      assertThat(decodeSources(projected.input())).containsExactly(first, second);
    }
    ObjectNode map = locatorMap(fixture, "range-a", "range-b");
    map.path("sourceLocators").forEach(locator ->
        ((ObjectNode) locator.path("range")).put("unknownExtension", "same"));
    assertThat(project(fixture.input(), map).input().path("sourceUnits")).hasSize(1);
    ((ObjectNode) map.path("sourceLocators").get(1).path("range"))
        .put("unknownExtension", "different");
    assertThat(project(fixture.input(), map).input().path("sourceUnits")).hasSize(2);
  }

  @Test
  void nonTextAndBlankSourceAliasesRemainUnsharedWithoutRejectingRows() {
    Basis fixture = localBasis();
    for (boolean numeric : List.of(true, false)) {
      ObjectNode first = sourceTemplate(fixture);
      if (numeric) first.put("unitRef", 7);
      else first.put("unitRef", "");
      ObjectNode second = first.deepCopy();
      fixture.input().putArray("sourceUnits").add(first).add(second);
      ObjectNode map = locatorMap(fixture, numeric ? "7" : "");
      Projection projected = project(fixture.input(), map);
      assertThat(projected.input().path("sourceUnits")).hasSize(2);
      assertThat(decodeSources(projected.input())).containsExactly(first, second);
    }
  }

  @Test
  void distinctRolesStatesArgumentsPathsHashesAndFullRangesRemainDistinct() {
    Basis fixture = localBasis();
    ObjectNode template = sourceTemplate(fixture);
    ArrayNode sources = fixture.input().putArray("sourceUnits");
    for (int index = 0; index < 8; index++) {
      sources.add(template.deepCopy().put("unitRef", "reading-" + index));
    }
    ((ObjectNode) sources.get(1)).put("role", "CURRENT");
    ((ObjectNode) sources.get(2)).put("technicalState", "CANDIDATES");
    ((ObjectNode) sources.get(3)).putArray("arguments").add("source").add("target");
    ((ObjectNode) sources.get(4)).putArray("arguments").add("target").add("source");
    ObjectNode map = locatorMap(fixture,
        sources.findValuesAsText("unitRef").toArray(String[]::new));
    ((ObjectNode) map.path("sourceLocators").get(5)).put("path", "other/Source.java");
    ((ObjectNode) map.path("sourceLocators").get(6)).put("sha256", "f".repeat(64));
    ((ObjectNode) map.path("sourceLocators").get(7).path("range")).put("endLine", 999);

    Projection projected = project(fixture.input(), map);

    assertThat(projected.input().path("sourceUnits")).hasSize(8);
    assertThat(decodeSources(projected.input())).containsExactlyElementsOf(rows(sources));
  }

  @Test
  void rejectsConflictingAuthenticatedLocatorsForTheSameSourceAlias() {
    Basis fixture = localBasis();
    String alias = sourceTemplate(fixture).path("unitRef").asText();
    ObjectNode map = locatorMap(fixture, alias);
    ObjectNode conflict = ((ObjectNode) map.path("sourceLocators").get(0)).deepCopy();
    conflict.put("sha256", "f".repeat(64));
    map.withArray("sourceLocators").add(conflict);

    assertThatThrownBy(() -> project(fixture.input(), map))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void sharedNavigationPreservesEveryLinkIdAndInterleavedOccurrenceOrder() {
    Basis fixture = localBasis();
    ArrayNode links = fixture.input().putArray("necessaryLinks");
    ObjectNode first = link("reading-link-one", "from", "to").put("occurrenceCount", 91);
    links.add(first);
    links.add(first.deepCopy().put("linkRef", "reading-link-three").put("toUnitRef", "other"));
    links.add(first.deepCopy().put("linkRef", "reading-link-two"));
    links.add(first.deepCopy());
    ObjectNode reversedOperands = first.deepCopy().put("linkRef", "reading-link-four");
    reversedOperands.putArray("actualArguments").add("right").add("left");
    links.add(reversedOperands);
    links.add(first.deepCopy().put("linkRef", "reading-link-five").put("state", "CANDIDATES"));

    Projection projected = project(fixture.input(), fixture.sourceMap());
    List<ObjectNode> navigation = decodeNavigation(projected.input());

    assertThat(navigation).containsExactlyElementsOf(rows(links));
    assertThat(navigation).extracting(row -> row.path("linkRef").asText())
        .containsExactly("reading-link-one", "reading-link-three", "reading-link-two",
            "reading-link-one", "reading-link-four", "reading-link-five");
    assertThat(navigation).allSatisfy(row -> assertThat(row.path("occurrenceCount").asInt()).isEqualTo(91));
    UseTaskManifest.Task task = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03Scoped())
        .task(fixture.input().path("task").path("taskRef").textValue());
    assertThat(OntologyModelEvidenceProjection.restoreReading(task, projected.input(),
        projected.receipt(), fixture.sourceMap())).isEqualTo(fixture.input());
  }

  @Test
  void retainsAllComputationCandidatesAndExplicitLinkReferences() {
    Basis computation = basis(OntologyUseTestFixture.p03ComputationNavigationWithAggregateCaller(),
        OntologyUseKind.COMPUTATION);
    Projection projected = project(computation.input(), computation.sourceMap());

    assertThat(computation.input().path("calleeCandidates")).isNotEmpty();
    for (String field : List.of("calleeCandidates", "methodCandidates", "queryCandidates")) {
      assertThat(projected.input().get(field)).as(field).isEqualTo(computation.input().get(field));
    }
    assertThat(decodeNavigation(projected.input()))
        .containsExactlyElementsOf(rows(computation.input().path("necessaryLinks")));

    Basis local = localBasis();
    local.input().putArray("necessaryLinks").add(link("needed-link", "from", "to"))
        .add(link("unreferenced-link", "from", "to"));
    local.input().putObject("unknownOutputReference").put("linkRef", "needed-link");
    Projection localProjection = project(local.input());
    assertThat(localProjection.input().path("unknownOutputReference"))
        .isEqualTo(local.input().path("unknownOutputReference"));
    assertThat(decodeNavigation(localProjection.input()))
        .containsExactlyElementsOf(rows(local.input().path("necessaryLinks")));
  }

  @Test
  void removesOnlySixPairStatisticsAndKeepsCompletePriorBusinessResponses() {
    Basis fixture = localBasis();
    ObjectNode pair = fixture.input().putObject("fixedLinkPairs").putObject("pair-one");
    pair.put("leftUse", "use-left").put("rightUse", "use-right");
    ObjectNode reason = pair.putObject("technicalReason");
    reason.put("leftEntryId", "entry-left").put("rightEntryId", "entry-right")
        .put("candidateNature", "TECHNICAL_CANDIDATE");
    reason.put("leftSize", 4).put("rightSize", 5).put("commonCount", 2);
    reason.putArray("commonFeatureIds").add("technical-common");
    reason.putArray("specificFeatureIds").add("technical-specific");
    reason.putObject("specificFeatureFrequencies").put("technical-specific", 1);
    reason.putObject("unknownExtension").put("commonCount", 17).putNull("qualification");
    ObjectNode response = OntologyUseP06Fixture.validResponse(fixture.prepared());
    fixture.input().putArray("taskPrerequisites").addObject().set("response", response);
    ObjectNode expectedPair = pair.deepCopy();
    ((ObjectNode) expectedPair.path("technicalReason")).remove(STATISTICS);

    Projection projected = project(fixture.input(), fixture.sourceMap());

    assertThat(projected.input().path("fixedLinkPairs").path("pair-one")).isEqualTo(expectedPair);
    assertThat(projected.input().path("taskPrerequisites"))
        .isEqualTo(fixture.input().path("taskPrerequisites"));
    assertThat(projected.input().path("bodyStore")).isEqualTo(fixture.input().path("bodyStore"));
    assertThat(reason.fieldNames()).toIterable().containsAll(STATISTICS);
  }

  @Test
  void boundedReceiptAuthenticatesTheCompleteEffectiveBasisModelAndLocators() {
    Basis fixture = localBasis();
    Projection projected = project(fixture.input(), fixture.sourceMap());
    ObjectNode receipt = projected.receipt();
    assertThat(receipt.path("taskRef")).isEqualTo(fixture.input().path("task").path("taskRef"));
    assertThat(receipt.path("ruleVersion").asText()).isEqualTo(RULE);
    assertThat(receipt.path("validationBasisSha256").asText()).isEqualTo(sha(fixture.input()));
    assertThat(receipt.path("sourceLocatorsSha256").asText())
        .isEqualTo(sha(fixture.sourceMap().path("sourceLocators")));
    assertThat(receipt.path("modelEvidenceSha256").asText()).isEqualTo(sha(projected.input()));
    assertThat(receipt.fieldNames()).toIterable().containsExactlyInAnyOrder(
        "taskRef", "ruleVersion", "validationBasisSha256", "sourceLocatorsSha256",
        "modelEvidenceSha256", "byteCounts", "transformationCounts");
    for (String field : List.of("byteCounts", "transformationCounts")) {
      assertThat(receipt.path(field).isObject()).isTrue();
      assertThat(receipt.path(field).elements()).toIterable()
          .allSatisfy(value -> assertThat(value.isIntegralNumber()).isTrue());
    }
    assertThat(CANONICAL.encodeCanonical(receipt).copyToByteArray().length).isLessThan(2048);
    verify(fixture.input(), projected.input(), receipt, fixture.sourceMap());

    ObjectNode changedBasis = fixture.input().deepCopy();
    ((ObjectNode) changedBasis.path("bodyStore").get(0)).put("text", "changed source");
    assertRejected(changedBasis, projected.input(), receipt, fixture.sourceMap());
    ObjectNode changedModel = projected.input().put("unknownInjectedField", true);
    assertRejected(fixture.input(), changedModel, receipt, fixture.sourceMap());
    ObjectNode changedReceipt = receipt.deepCopy().put("ruleVersion", "wrong-rule");
    assertRejected(fixture.input(), projected.input(), changedReceipt, fixture.sourceMap());
    ObjectNode changedMap = fixture.sourceMap().deepCopy();
    ((ObjectNode) changedMap.path("sourceLocators").get(0)).put("path", "other/Source.java");
    assertRejected(fixture.input(), projected.input(), receipt, changedMap);
    ObjectNode wrongTask = fixture.input().deepCopy();
    wrongTask.withObject("/task").put("taskRef", "other-task");
    assertRejected(wrongTask, projected.input(), receipt, fixture.sourceMap());
  }

  @Test
  void projectionOwnsItsCallerAndAccessorTreesAndIsDeterministic() {
    Basis fixture = localBasis();
    ObjectNode beforeInput = fixture.input().deepCopy();
    ObjectNode beforeMap = fixture.sourceMap().deepCopy();
    Projection first = project(fixture.input(), fixture.sourceMap());
    Projection repeated = project(fixture.input(), fixture.sourceMap());
    ObjectNode savedInput = first.input().deepCopy();
    ObjectNode savedReceipt = first.receipt().deepCopy();
    assertThat(repeated.input()).isEqualTo(savedInput);
    assertThat(repeated.receipt()).isEqualTo(savedReceipt);
    assertThat(fixture.input()).isEqualTo(beforeInput);
    assertThat(fixture.sourceMap()).isEqualTo(beforeMap);
    first.input().removeAll();
    first.receipt().removeAll();
    fixture.input().removeAll();
    fixture.sourceMap().removeAll();
    assertThat(first.input()).isEqualTo(savedInput);
    assertThat(first.receipt()).isEqualTo(savedReceipt);
  }

  @Test
  void restoresActualReferenceCandidateAndRejectsUnprovenReasonChanges() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.generalReferencePrepared();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03());
    ObjectNode basis = OntologyModelEvidenceProjection.project(prepared.packet().input()).input();
    UseTaskManifest.Task task = manifest.task(basis.path("task").path("taskRef").textValue());
    ObjectNode candidate = (ObjectNode) task.recipeMetadata().path("technicalCandidate");
    assertThat(candidate.isObject()).isTrue();
    assertThat(basis.path("fixedLinkPairs").isEmpty()).isFalse();
    assertThat(basis.path("fixedLinkPairs").elements()).toIterable()
        .allSatisfy(pair -> assertThat(pair.path("technicalReason")).isEqualTo(candidate));
    ObjectNode map = prepared.packet().sourceMap();
    OntologyModelEvidenceProjection.requireRestorableReading(task, basis);
    Projection projected = project(basis, map);
    assertThat(OntologyModelEvidenceProjection.restoreReading(task, projected.input(),
        projected.receipt(), map)).isEqualTo(basis);

    ObjectNode changedBasis = basis.deepCopy();
    ObjectNode reason = (ObjectNode) changedBasis.path("fixedLinkPairs").elements().next()
        .path("technicalReason");
    reason.put("unknownBusinessCondition", true);
    assertThatThrownBy(() -> OntologyModelEvidenceProjection.requireRestorableReading(task, changedBasis))
        .isInstanceOf(IllegalArgumentException.class);
    Projection changed = project(changedBasis, map);
    assertThatThrownBy(() -> OntologyModelEvidenceProjection.restoreReading(task, changed.input(),
        changed.receipt(), map)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode injected = projected.input();
    ((ObjectNode) injected.path("fixedLinkPairs").elements().next().path("technicalReason"))
        .put("commonCount", 0);
    assertThatThrownBy(() -> OntologyModelEvidenceProjection.restoreReading(task, injected,
        projected.receipt(), map)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void onlyGeneralLinkReferenceCanRecoverCandidateStatistics() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.generalReferencePrepared();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03());
    ObjectNode basis = OntologyModelEvidenceProjection.project(prepared.packet().input()).input();
    UseTaskManifest.Task original = manifest.task(basis.path("task").path("taskRef").textValue());
    assertThat(basis.path("fixedLinkPairs").isEmpty()).isFalse();
    ObjectNode map = prepared.packet().sourceMap();
    for (String variant : List.of("SOURCE_SELECTION", "UNKNOWN_FUTURE_VARIANT")) {
      ObjectNode recipe = original.recipeMetadata().put("kindVariant", variant);
      UseTaskManifest.Task task = new UseTaskManifest.Task(original.taskRef(), original.kind(),
          original.entryIds(), original.useRefs(), original.dependencyTaskRefs(), recipe);
      Projection projected = project(basis, map);
      verify(basis, projected.input(), projected.receipt(), map);
      assertThatThrownBy(() -> OntologyModelEvidenceProjection.requireRestorableReading(task, basis))
          .as("technicalReason on %s", variant).isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> OntologyModelEvidenceProjection.restoreReading(task, projected.input(),
          projected.receipt(), map)).as("technicalReason on %s", variant)
          .isInstanceOf(IllegalArgumentException.class);
      ObjectNode noReason = basis.deepCopy();
      noReason.putObject("fixedLinkPairs");
      OntologyModelEvidenceProjection.requireRestorableReading(task, noReason);
      Projection lossless = project(noReason, map);
      assertThat(OntologyModelEvidenceProjection.restoreReading(task, lossless.input(),
          lossless.receipt(), map)).isEqualTo(noReason);
    }
  }

  @Test
  void restoresOnlyPresentCandidateStatisticsAndNeverInventsEmptyPairs() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.generalReferencePrepared();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03());
    ObjectNode basis = OntologyModelEvidenceProjection.project(prepared.packet().input()).input();
    UseTaskManifest.Task original = manifest.task(basis.path("task").path("taskRef").textValue());
    ObjectNode recipe = original.recipeMetadata();
    ObjectNode candidate = (ObjectNode) recipe.path("technicalCandidate");
    candidate.remove("leftSize");
    candidate.putNull("rightSize");
    candidate.putObject("unknownExtension").put("commonCount", 17);
    UseTaskManifest.Task task = new UseTaskManifest.Task(original.taskRef(), original.kind(),
        original.entryIds(), original.useRefs(), original.dependencyTaskRefs(), recipe);
    basis.path("fixedLinkPairs").elements().forEachRemaining(pair ->
        ((ObjectNode) pair).set("technicalReason", candidate.deepCopy()));
    ObjectNode map = prepared.packet().sourceMap();
    Projection projected = project(basis, map);
    assertThat(OntologyModelEvidenceProjection.restoreReading(task, projected.input(),
        projected.receipt(), map)).isEqualTo(basis);
    ObjectNode empty = basis.deepCopy();
    empty.putObject("fixedLinkPairs");
    Projection emptyProjection = project(empty, map);
    assertThat(OntologyModelEvidenceProjection.restoreReading(task, emptyProjection.input(),
        emptyProjection.receipt(), map)).isEqualTo(empty);
  }

  @Test
  void rejectsInjectedLocalReasonsAndMalformedMemberOrdinals() {
    OntologyUseTaskPlannerTest.Fixture source = OntologyUseTestFixture.p03Scoped();
    Basis fixture = basis(source, OntologyUseKind.LOCAL);
    UseTaskManifest.Task task = OntologyUseTaskPlannerTest.planForTests(source)
        .task(fixture.input().path("task").path("taskRef").textValue());
    ObjectNode map = fixture.sourceMap();
    for (int state = 0; state < 3; state++) {
      ObjectNode basis = fixture.input().deepCopy();
      if (state == 1) basis.putNull("schemaVersion");
      if (state == 2) basis.put("schemaVersion", "ontology-use-input-v2");
      Projection projection = project(basis, map);
      assertThat(OntologyModelEvidenceProjection.restoreReading(task, projection.input(),
          projection.receipt(), map)).isEqualTo(basis);
    }
    ObjectNode basis = fixture.input().deepCopy();
    basis.putObject("fixedLinkPairs").putObject("injected").putObject("technicalReason")
        .put("leftSize", 1);
    assertThatThrownBy(() -> OntologyModelEvidenceProjection.requireRestorableReading(task, basis))
        .isInstanceOf(IllegalArgumentException.class);
    Projection projected = project(basis, map);
    assertThatThrownBy(() -> OntologyModelEvidenceProjection.restoreReading(task, projected.input(),
        projected.receipt(), map)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode original = fixture.input().deepCopy();
    Projection safe = project(original, map);
    ObjectNode malformed = safe.input();
    ((ArrayNode) malformed.path("sourceUnits").get(0).get(2).get(0)).set(2, JSON.getNodeFactory().numberNode(999));
    assertThatThrownBy(() -> OntologyModelEvidenceProjection.restoreReading(task, malformed,
        safe.receipt(), map)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void sharedPriorReadingRegistersTypedPathsAndRestoresExactBasis() {
    Basis fixture = sharedPriorBasis();
    ObjectNode basis = fixture.input().deepCopy();
    ObjectNode sourceMap = fixture.sourceMap();
    String priorOwner = basis.path("taskPrerequisites").get(0).path("taskRef").asText();
    ArrayNode priorUnknowns =
        (ArrayNode) basis.path("taskPrerequisites").get(0).path("response").path("unknowns");
    ObjectNode taskScopeRef = priorUnknowns.addObject().putObject("scopeRef");
    taskScopeRef.put("kind", "TASK").put("taskRef", priorOwner);
    ObjectNode recordShapedScopeRef = priorUnknowns.addObject().putObject("scopeRef");
    recordShapedScopeRef
        .put("category", "entities")
        .put("path", "/ontology/entities/0")
        .put("taskRef", priorOwner);
    ObjectNode unregisteredLiteral = basis.putObject("unregisteredBusinessLiteral");
    unregisteredLiteral.put("taskRef", priorOwner);
    unregisteredLiteral.put("description", priorOwner);
    unregisteredLiteral.putArray("orderedOperands").add("left").add("right");
    ObjectNode expectedBasis = basis.deepCopy();
    ObjectNode expectedSourceMap = sourceMap.deepCopy();

    Projection projected = projectSharedPriorReading(basis, sourceMap);
    ObjectNode model = projected.input();
    ObjectNode receipt = projected.receipt();
    JsonNode representation = model.path("modelInputRepresentation");
    List<String> addresses = textValues(representation.path("taskAddresses"));
    List<String> referencePaths = textValues(representation.path("referencePaths"));
    List<String> evidencePaths = textValues(representation.path("evidencePaths"));

    assertThat(model.path("schemaVersion").asText())
        .isEqualTo(OntologyModelEvidenceProjection.SHARED_PRIOR_READING_RULE_VERSION);
    assertThat(representation.size()).isEqualTo(4);
    assertThat(addresses).containsExactlyElementsOf(addresses.stream().sorted().toList());
    assertThat(addresses).contains(priorOwner);
    assertThat(referencePaths)
        .contains(
            "taskPrerequisites/*",
            "taskPrerequisites/*/response",
            "taskPrerequisites/*/validReferences/*")
        .doesNotContain("unregisteredBusinessLiteral/*/taskRef");
    assertThat(evidencePaths)
        .contains("taskPrerequisites/*/response/sourceObservations/*");
    assertThat(textValues(representation.path("priorEvidenceColumns")))
        .containsExactly("contextAfter", "contextBefore", "quote", "sourceRef");

    int expectedAddress = addresses.indexOf(priorOwner);
    assertThat(model.path("taskPrerequisites").get(0).path("taskRef").intValue())
        .isEqualTo(expectedAddress);
    assertThat(model.path("task").path("taskRef"))
        .isEqualTo(expectedBasis.path("task").path("taskRef"));
    assertThat(model.path("unregisteredBusinessLiteral"))
        .isEqualTo(expectedBasis.path("unregisteredBusinessLiteral"));
    assertThat(
            model.path("taskPrerequisites").get(0).path("response").path("unknowns").get(0)
                .path("scopeRef").path("taskRef").intValue())
        .isEqualTo(expectedAddress);
    assertThat(
            model.path("taskPrerequisites").get(0).path("response").path("unknowns").get(1)
                .path("scopeRef"))
        .isEqualTo(
            expectedBasis
                .path("taskPrerequisites")
                .get(0)
                .path("response")
                .path("unknowns")
                .get(1)
                .path("scopeRef"));
    assertThat(receipt.path("taskRef").asText()).isEqualTo(fixture.prepared().packet().task().taskRef());
    assertThat(receipt.path("ruleVersion").asText())
        .isEqualTo(OntologyModelEvidenceProjection.SHARED_PRIOR_READING_RULE_VERSION);
    assertThat(receipt.path("validationBasisSha256").asText()).isEqualTo(sha(expectedBasis));
    assertThat(receipt.path("modelEvidenceSha256").asText()).isEqualTo(sha(model));
    assertThat(receipt.path("oldReadingReceipt").isObject()).isTrue();
    assertThat(restoreSharedPriorReading(fixture, model, receipt, sourceMap))
        .isEqualTo(expectedBasis);
    assertThat(basis).isEqualTo(expectedBasis);
    assertThat(sourceMap).isEqualTo(expectedSourceMap);

    Projection legacy = project(expectedBasis, expectedSourceMap);
    assertThat(legacy.input().path("schemaVersion").asText()).isEqualTo(RULE);
    assertThat(
            OntologyModelEvidenceProjection.restoreReading(
                fixture.prepared().packet().task(),
                legacy.input(),
                legacy.receipt(),
                expectedSourceMap))
        .isEqualTo(expectedBasis);
  }

  @Test
  void sharedPriorReadingEncodesOnlyRecordRefsInTheRecordScopeVariant() {
    Basis fixture = sharedPriorBasis();
    ObjectNode basis = fixture.input().deepCopy();
    ObjectNode sourceMap = fixture.sourceMap();
    String priorOwner = basis.path("taskPrerequisites").get(0).path("taskRef").asText();
    ArrayNode priorUnknowns =
        (ArrayNode) basis.path("taskPrerequisites").get(0).path("response").path("unknowns");

    ObjectNode recordVariant = priorUnknowns.addObject().putObject("scopeRef");
    recordVariant.put("kind", "RECORD");
    ObjectNode validRecordRef = recordVariant.putObject("recordRef");
    validRecordRef
        .put("taskRef", priorOwner)
        .put("category", "entities")
        .put("path", "/ontology/entities/0");

    ObjectNode malformedTaskVariant = priorUnknowns.addObject().putObject("scopeRef");
    malformedTaskVariant.put("kind", "TASK").put("taskRef", priorOwner);
    ObjectNode nestedRecordRef = malformedTaskVariant.putObject("recordRef");
    nestedRecordRef
        .put("taskRef", priorOwner)
        .put("category", "entities")
        .put("path", "/ontology/entities/0");

    ObjectNode expectedBasis = basis.deepCopy();
    Projection projected = projectSharedPriorReading(basis, sourceMap);
    ObjectNode model = projected.input();
    List<String> addresses =
        textValues(model.path("modelInputRepresentation").path("taskAddresses"));
    int expectedAddress = addresses.indexOf(priorOwner);
    JsonNode recordScopes =
        model.path("taskPrerequisites").get(0).path("response").path("unknowns");

    assertThat(
            recordScopes
                .get(0)
                .path("scopeRef")
                .path("recordRef")
                .path("taskRef")
                .intValue())
        .isEqualTo(expectedAddress);
    assertThat(recordScopes.get(1).path("scopeRef"))
        .isEqualTo(
            expectedBasis
                .path("taskPrerequisites")
                .get(0)
                .path("response")
                .path("unknowns")
                .get(1)
                .path("scopeRef"));
    assertThat(restoreSharedPriorReading(fixture, model, projected.receipt(), sourceMap))
        .isEqualTo(expectedBasis);
  }

  @Test
  void sharedPriorReadingRejectsWrongOwnerHashIndexAndPathMetadata() {
    Basis fixture = sharedPriorBasis();
    ObjectNode basis = fixture.input();
    ObjectNode sourceMap = fixture.sourceMap();
    Projection projected = projectSharedPriorReading(basis, sourceMap);
    ObjectNode model = projected.input();
    ObjectNode receipt = projected.receipt();
    int addressCount = model.path("modelInputRepresentation").path("taskAddresses").size();
    assertThat(addressCount).isPositive();

    ObjectNode wrongOwner = model.deepCopy();
    ((ObjectNode) wrongOwner.path("task")).put("taskRef", "foreign-task-owner");
    assertSharedPriorRejected(fixture, wrongOwner, receipt, sourceMap);

    ObjectNode wrongIndex = model.deepCopy();
    ((ObjectNode) wrongIndex.path("taskPrerequisites").get(0))
        .put("taskRef", addressCount);
    assertSharedPriorRejected(fixture, wrongIndex, receipt, sourceMap);

    ObjectNode wrongMetadata = model.deepCopy();
    ((ArrayNode) wrongMetadata.path("modelInputRepresentation").path("referencePaths"))
        .add("unregisteredBusinessLiteral/*/taskRef");
    assertSharedPriorRejected(fixture, wrongMetadata, receipt, sourceMap);

    ObjectNode wrongHash = receipt.deepCopy();
    wrongHash.put("validationBasisSha256", "0".repeat(64));
    assertSharedPriorRejected(fixture, model, wrongHash, sourceMap);

    ObjectNode wrongReceiptOwner = receipt.deepCopy();
    wrongReceiptOwner.put("taskRef", "foreign-task-owner");
    assertSharedPriorRejected(fixture, model, wrongReceiptOwner, sourceMap);
  }

  @Test
  void sharedPriorEvidenceColumnsKeepOrderAndPreserveOrRejectUnsupportedShapes() {
    Basis fixture = sharedPriorBasis();
    ObjectNode basis = fixture.input().deepCopy();
    ObjectNode observation = firstPriorSourceObservation(basis);
    ArrayNode evidence = (ArrayNode) observation.path("evidence");
    assertThat(evidence).isNotEmpty();
    evidence.add(((ObjectNode) evidence.get(0)).deepCopy().put("quote", "second ordered row"));
    ObjectNode expectedBasis = basis.deepCopy();

    Projection projected = projectSharedPriorReading(basis, fixture.sourceMap());
    JsonNode encodedEvidence = firstPriorSourceObservation(projected.input()).path("evidence");
    assertThat(encodedEvidence.path("$columns")).isEqualTo(encodeEvidenceRows(evidence));
    assertThat(restoreSharedPriorReading(fixture, projected.input(), projected.receipt(), fixture.sourceMap()))
        .isEqualTo(expectedBasis);

    ObjectNode literalBasis = fixture.input().deepCopy();
    ObjectNode literalObservation = firstPriorSourceObservation(literalBasis);
    ObjectNode columnsCollision = JSON.createObjectNode();
    columnsCollision.putArray("$columns").addArray().add("original literal");
    literalObservation.set("evidence", columnsCollision.deepCopy());
    Projection literalProjection = projectSharedPriorReading(literalBasis, fixture.sourceMap());
    assertThat(firstPriorSourceObservation(literalProjection.input()).path("evidence").path("$literal"))
        .isEqualTo(columnsCollision);
    assertThat(restoreSharedPriorReading(
            fixture, literalProjection.input(), literalProjection.receipt(), fixture.sourceMap()))
        .isEqualTo(literalBasis);

    for (int shape = 0; shape < 5; shape++) {
      ObjectNode candidate = fixture.input().deepCopy();
      ObjectNode candidateObservation = firstPriorSourceObservation(candidate);
      ArrayNode candidateEvidence = (ArrayNode) candidateObservation.path("evidence");
      ObjectNode row = ((ObjectNode) candidateEvidence.get(0)).deepCopy();
      switch (shape) {
        case 0 -> {
          row.remove("contextBefore");
          candidateEvidence.add(row);
        }
        case 1 -> candidateEvidence.add(row.put("extraKey", "preserve"));
        case 2 -> candidateEvidence.add(JSON.getNodeFactory().nullNode());
        case 3 -> candidateObservation.putNull("evidence");
        case 4 -> candidateObservation.remove("evidence");
        default -> throw new AssertionError("unexpected evidence shape");
      }
      assertSharedPriorPreservedOrRejected(fixture, candidate);
    }

    ObjectNode typedLiteralBasis = fixture.input().deepCopy();
    ((ObjectNode) typedLiteralBasis.path("taskPrerequisites").get(0)).put("taskRef", 7);
    Projection typedLiteral = projectSharedPriorReading(typedLiteralBasis, fixture.sourceMap());
    assertThat(typedLiteral.input().path("taskPrerequisites").get(0).path("taskRef"))
        .isEqualTo(JSON.createObjectNode().put("$literal", 7));
    assertThat(restoreSharedPriorReading(
            fixture, typedLiteral.input(), typedLiteral.receipt(), fixture.sourceMap()))
        .isEqualTo(typedLiteralBasis);
  }

  private static Basis sharedPriorBasis() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    ObjectNode basis =
        OntologyModelEvidenceProjection.project(prepared.packet().validationBasis()).input();
    return new Basis(basis, prepared.packet().sourceMap(), prepared);
  }

  private static Projection projectSharedPriorReading(ObjectNode basis, ObjectNode sourceMap) {
    return new Projection(
        OntologyModelEvidenceProjection.projectSharedPriorReading(basis, sourceMap));
  }

  private static ObjectNode restoreSharedPriorReading(
      Basis fixture, ObjectNode model, ObjectNode receipt, ObjectNode sourceMap) {
    return OntologyModelEvidenceProjection.restoreSharedPriorReading(
        fixture.prepared().packet().task(), model, receipt, sourceMap);
  }

  private static void assertSharedPriorRejected(
      Basis fixture, ObjectNode model, ObjectNode receipt, ObjectNode sourceMap) {
    assertThatThrownBy(
            () -> restoreSharedPriorReading(fixture, model, receipt, sourceMap))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static void assertSharedPriorPreservedOrRejected(
      Basis fixture, ObjectNode candidateBasis) {
    try {
      Projection projection = projectSharedPriorReading(candidateBasis, fixture.sourceMap());
      assertThat(
              restoreSharedPriorReading(
                  fixture, projection.input(), projection.receipt(), fixture.sourceMap()))
          .isEqualTo(candidateBasis);
    } catch (IllegalArgumentException rejectedShape) {
      assertThat(rejectedShape.getMessage()).isNotBlank();
    }
  }

  private static ObjectNode firstPriorSourceObservation(ObjectNode basis) {
    JsonNode prerequisites = basis.path("taskPrerequisites");
    assertThat(prerequisites.isArray()).isTrue();
    JsonNode observations = prerequisites.get(0).path("response").path("sourceObservations");
    assertThat(observations.isObject()).isTrue();
    var entries = observations.fields();
    assertThat(entries.hasNext()).isTrue();
    JsonNode observation = entries.next().getValue();
    assertThat(observation.isObject()).isTrue();
    return (ObjectNode) observation;
  }

  private static ArrayNode encodeEvidenceRows(ArrayNode evidence) {
    List<String> columns = List.of("contextAfter", "contextBefore", "quote", "sourceRef");
    ArrayNode encoded = JSON.createArrayNode();
    for (JsonNode row : evidence) {
      ArrayNode values = encoded.addArray();
      for (String column : columns) values.add(row.path(column).deepCopy());
    }
    return encoded;
  }

  private static List<String> textValues(JsonNode values) {
    assertThat(values.isArray()).isTrue();
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) {
      assertThat(value.isTextual()).isTrue();
      result.add(value.textValue());
    }
    return result;
  }

  private static Basis localBasis() {
    return basis(OntologyUseTestFixture.p03Scoped(), OntologyUseKind.LOCAL);
  }

  private static Basis basis(OntologyUseTaskPlannerTest.Fixture fixture, OntologyUseKind kind) {
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task task = manifest.tasks().stream()
        .filter(value -> value.kind() == kind && value.dependencyTaskRefs().isEmpty())
        .filter(value -> !value.recipe().path("sourceSet").path("sourceUnits").isEmpty())
        .findFirst().orElseThrow();
    PreparedOntologyUseRequest prepared = new OntologyRequestFactory().prepareUse(manifest,
        task.taskRef(), fixture.corpus(), fixture.materials(), OntologyUsePrerequisites.none(),
        OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity());
    ObjectNode effective =
        OntologyModelEvidenceProjection.project(prepared.packet().input()).input();
    return new Basis(effective, prepared.packet().sourceMap(), prepared);
  }

  private static ObjectNode sourceTemplate(Basis fixture) {
    for (JsonNode unit : fixture.prepared().packet().input().path("sourceUnits")) {
      for (JsonNode locator : fixture.prepared().packet().sourceMap().path("sourceLocators")) {
        if (unit.path("unitRef").equals(locator.path("unitRef"))
            && locator.path("sha256").asText().matches("[0-9a-f]{64}")
            && locator.path("range").isObject()) return ((ObjectNode) unit).deepCopy();
      }
    }
    throw new AssertionError("existing fixture must provide one full physical locator");
  }

  private static ObjectNode locatorMap(Basis fixture, String... aliases) {
    String originalAlias = sourceTemplate(fixture).path("unitRef").asText();
    JsonNode original = rows(fixture.sourceMap().path("sourceLocators")).stream()
        .filter(row -> originalAlias.equals(row.path("unitRef").asText()))
        .findFirst().orElseThrow();
    ObjectNode map = JSON.createObjectNode();
    ArrayNode locators = map.putArray("sourceLocators");
    for (String alias : aliases) {
      locators.add(((ObjectNode) original).deepCopy().put("unitRef", alias));
    }
    return map;
  }

  private static ObjectNode link(String reference, String from, String to) {
    ObjectNode link = JSON.createObjectNode().put("linkRef", reference).put("kind", "JAVA_CALL")
        .put("fromUnitRef", from).put("toUnitRef", to).put("state", "NOT_VERIFIED");
    link.putArray("actualArguments").add("left").add("right");
    link.putObject("unknownExtension").putNull("qualification");
    return link;
  }

  private static List<ObjectNode> decodeSources(ObjectNode model) {
    return decode(model, "sourceUnits", "sourceFacts", "sourceMembers");
  }

  private static List<ObjectNode> decodeNavigation(ObjectNode model) {
    return decode(model, "necessaryLinks", "navigationFacts", "navigationMembers");
  }

  /** Expands only the documented column tuples; it does not repeat projection/grouping rules. */
  private static List<ObjectNode> decode(ObjectNode model, String field, String facts,
      String members) {
    java.util.TreeMap<Integer, ObjectNode> ordered = new java.util.TreeMap<>();
    JsonNode shapes = model.path("readingColumnShapes");
    Boolean explicitOrder = null;
    int implicitOrder = 0;
    for (JsonNode group : model.path(field)) {
      ObjectNode fact = readColumns(shapes.path(facts), group.get(0), group.get(1));
      for (JsonNode tuple : group.get(2)) {
        assertThat(tuple.isArray()).isTrue();
        assertThat(tuple.size()).isIn(2, 3);
        boolean hasOrdinal = tuple.size() == 3;
        if (explicitOrder == null) explicitOrder = hasOrdinal;
        else assertThat(hasOrdinal).as("all rows use the same ordering form").isEqualTo(explicitOrder);
        int ordinal = implicitOrder++;
        if (hasOrdinal) {
          assertThat(tuple.get(2).isIntegralNumber()).isTrue();
          assertThat(tuple.get(2).canConvertToInt()).isTrue();
          ordinal = tuple.get(2).intValue();
          assertThat(ordinal).isNotNegative();
        }
        ObjectNode row = fact.deepCopy();
        ObjectNode member = readColumns(shapes.path(members), tuple.get(0), tuple.get(1));
        member.fieldNames().forEachRemaining(name -> assertThat(row.has(name))
            .as("fact and member columns must not collide: %s", name).isFalse());
        row.setAll(member);
        assertThat(ordered.put(ordinal, row)).as("duplicate row ordinal %s", ordinal).isNull();
      }
    }
    List<ObjectNode> result = new ArrayList<>();
    for (int index = 0; index < ordered.size(); index++) {
      assertThat(ordered).containsKey(index);
      result.add(ordered.get(index));
    }
    return result;
  }

  private static ObjectNode readColumns(JsonNode shapes, JsonNode shapeId, JsonNode values) {
    assertThat(shapeId.isIntegralNumber()).isTrue();
    JsonNode columns = shapes.get(shapeId.intValue());
    assertThat(columns.isArray()).isTrue();
    assertThat(values.size()).isEqualTo(columns.size());
    ObjectNode row = JSON.createObjectNode();
    for (int index = 0; index < columns.size(); index++) {
      assertThat(columns.get(index).isTextual()).isTrue();
      assertThat(row.has(columns.get(index).textValue())).isFalse();
      row.set(columns.get(index).textValue(), values.get(index).deepCopy());
    }
    return row;
  }

  private static List<ObjectNode> rows(JsonNode rows) {
    List<ObjectNode> result = new ArrayList<>();
    rows.forEach(row -> result.add(((ObjectNode) row).deepCopy()));
    return result;
  }

  private static Projection project(ObjectNode basis) {
    return new Projection(invoke("projectReading", new Class<?>[] {ObjectNode.class}, basis));
  }

  private static Projection project(ObjectNode basis, ObjectNode map) {
    return new Projection(invoke("projectReading",
        new Class<?>[] {ObjectNode.class, ObjectNode.class}, basis, map));
  }

  private static void verify(
      ObjectNode basis, ObjectNode model, ObjectNode receipt, ObjectNode map) {
    invoke("verifyReading", new Class<?>[] {ObjectNode.class, ObjectNode.class, ObjectNode.class,
        ObjectNode.class}, basis, model, receipt, map);
  }

  private static void assertRejected(
      ObjectNode basis, ObjectNode model, ObjectNode receipt, ObjectNode map) {
    assertThatThrownBy(() -> verify(basis, model, receipt, map))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static Object invoke(String name, Class<?>[] types, Object... arguments) {
    try {
      Method method = OntologyModelEvidenceProjection.class.getDeclaredMethod(name, types);
      method.setAccessible(true);
      return method.invoke(null, arguments);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "compact ontology reading projection API is missing: " + name, missing);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError(failure);
    }
  }

  private static String sha(JsonNode value) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(CANONICAL.encodeCanonical(value).copyToByteArray()));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private record Basis(
      ObjectNode input, ObjectNode sourceMap, PreparedOntologyUseRequest prepared) {}

  private record Projection(Object result) {
    ObjectNode input() { return tree("input"); }
    ObjectNode receipt() { return tree("receipt"); }
    private ObjectNode tree(String field) {
      try {
        return (ObjectNode) result.getClass().getMethod(field).invoke(result);
      } catch (ReflectiveOperationException failure) {
        throw new AssertionError(failure);
      }
    }
  }
}
