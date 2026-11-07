package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertAll;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Direct RED tests for bounded program-side metadata around one use-first task. */
class OntologyUseProgramMetadataCapacityTest {
  private static final OntologyRequestFactory FACTORY = new OntologyRequestFactory();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();

  // Deliberate quote/context output-contract clarification baseline, not a program-only metadata change.
  private static final String FROZEN_INPUT_SHA256 =
      "73d940787e8c2e5d1a18d32a471ac64cc5290849ec00a67d0654df5315b59ebe";
  private static final String FROZEN_SYSTEM_INSTRUCTIONS_SHA256 =
      "f3abecca7e21f7ec684392614eab4ae83d5a483aecc48b1317f7250c981cf285";
  // Prior baseline SHA a7219ec583acf11262e2cc3c9bcb33be1c7b284993ccc64bed0ddda264d93c0f
  // predates the approved Schema compression; retain it here as the prior calibration reference.
  // Prior compressed SHA b3297bbac31f741fa3d8402abf8df3b75481144346d5b00e2774da09f7daea00 included uniqueItems;
  // removal is the confirmed Provider-compatibility fix, with local duplicate rejection retained.
  private static final String FROZEN_SCHEMA_SHA256 =
      "a2745d9db573bd244046810bdeca79cfb321f8dc5d497741ce04599794f736e9";
  private static final String FROZEN_PRESENTED_PROMPT_SHA256 =
      "30873b5a6eef2c528de35f93ff9deb8582df2ed53f445c4072d88e7924c2ad9e";
  private static final String FROZEN_OLD_MATERIAL_FINGERPRINT =
      "5db1a8d77f805726b09b39bc2d0bd59088da724d957294a655c2435d9a8c06e1";
  private static final String FROZEN_OLD_MANIFEST_CANONICAL_SHA256 =
      "f91f9ddf2473ef12ad7abff77cfb705a19fa1a9c950e976e244f0a83bf4987b5";

  @Test
  void providerInputPromptAndSchemaBytesRemainFrozenForProgramOnlyMetadataChanges() {
    PreparedFixture prepared = preparedLocal();

    assertAll(
        () ->
            assertThat(sha256(prepared.prepared().request().untrustedInputJson().copyToByteArray()))
                .isEqualTo(FROZEN_INPUT_SHA256),
        () ->
            assertThat(
                    sha256(
                        prepared
                            .prepared()
                            .request()
                            .systemInstructions()
                            .getBytes(StandardCharsets.UTF_8)))
                .isEqualTo(FROZEN_SYSTEM_INSTRUCTIONS_SHA256),
        () ->
            assertThat(sha256(prepared.prepared().request().outputJsonSchema().copyToByteArray()))
                .isEqualTo(FROZEN_SCHEMA_SHA256),
        () ->
            assertThat(
                    sha256(
                        prepared
                            .prepared()
                            .request()
                            .presentedPrompt()
                            .getBytes(StandardCharsets.UTF_8)))
                .isEqualTo(FROZEN_PRESENTED_PROMPT_SHA256));
  }

  @Test
  void oldManifestMaterialAndCanonicalIdentitiesRemainFrozen() {
    UseTaskManifest manifest =
        OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03Scoped());

    assertAll(
        () ->
            assertThat(manifest.toJson().path("materialFingerprint").asText())
                .isEqualTo(FROZEN_OLD_MATERIAL_FINGERPRINT),
        () ->
            assertThat(sha256(manifest.canonicalJson().copyToByteArray()))
                .isEqualTo(FROZEN_OLD_MANIFEST_CANONICAL_SHA256));
  }

  @Test
  void unrelatedGlobalReceiptMetadataChangesProgramFingerprintOnly() {
    OntologyUseTaskPlannerTest.Fixture originalFixture = OntologyUseTestFixture.p03Scoped();
    PreparedFixture original = preparedLocal(originalFixture);
    PreparedFixture changed =
        preparedLocal(fixtureWithUnrelatedReceiptMetadata(originalFixture));

    assertAll(
        () ->
            assertThat(changed.manifest().toJson().path("materialFingerprint").asText())
                .isEqualTo(original.manifest().toJson().path("materialFingerprint").asText()),
        () -> assertThat(changed.manifest().canonicalJson()).isEqualTo(original.manifest().canonicalJson()),
        () ->
            assertThat(changed.prepared().request().untrustedInputJson())
                .isEqualTo(original.prepared().request().untrustedInputJson()),
        () ->
            assertThat(changed.prepared().request().systemInstructions())
                .isEqualTo(original.prepared().request().systemInstructions()),
        () ->
            assertThat(changed.prepared().request().outputJsonSchema())
                .isEqualTo(original.prepared().request().outputJsonSchema()),
        () ->
            assertThat(changed.prepared().request().presentedPrompt())
                .isEqualTo(original.prepared().request().presentedPrompt()),
        () ->
            assertThat(
                    changed
                        .prepared()
                        .packet()
                        .organizationReceipt()
                        .path("globalOrganizationReceiptSha256")
                        .asText())
                .isNotEqualTo(
                    original
                        .prepared()
                        .packet()
                        .organizationReceipt()
                        .path("globalOrganizationReceiptSha256")
                        .asText()),
        () -> assertThat(changed.prepared().fingerprint()).isNotEqualTo(original.prepared().fingerprint()));
  }

  @Test
  void preparedSourceMapCarriesTheExactPreparationReceipt() {
    PreparedFixture prepared = preparedLocal();

    assertThat(prepared.prepared().packet().sourceMap().path("preparationReceipt"))
        .isEqualTo(prepared.prepared().packet().organizationReceipt());
  }

  @Test
  void preparedTaskProofIsFiniteAndRetainsOnlyReachableFrozenRows() {
    PreparedFixture prepared = preparedLocal();
    ObjectNode globalMap = prepared.fixture().materials().sourceMap();
    ObjectNode projectedMap = prepared.prepared().packet().sourceMap();
    Set<String> selectedUnitRefs = textValues(prepared.task().recipe().path("sourceSet"), "sourceUnits", "unitRef");
    Set<String> selectedBodyRefs = textValues(prepared.task().recipe().path("sourceSet"), "bodies", "bodyRef");
    Set<String> selectedUseRefs = selectedUseRefs(prepared);
    Set<String> selectedSelectionRefs = selectedSelectionRefs(prepared);

    assertThat(projectedMap.path("originalEntries").isMissingNode())
        .as("original evidence stays only in global OntologyUseMaterials")
        .isTrue();
    assertThat(projectedMap.path("aliases").path("sourceUnits"))
        .extracting(row -> row.path("alias").asText())
        .containsExactlyInAnyOrderElementsOf(selectedUnitRefs);
    assertThat(projectedMap.path("aliases").path("uses"))
        .extracting(row -> row.path("alias").asText())
        .containsExactlyInAnyOrderElementsOf(selectedUseRefs);
    assertThat(projectedMap.path("aliases").path("selections"))
        .extracting(row -> row.path("alias").asText())
        .containsExactlyInAnyOrderElementsOf(selectedSelectionRefs);

    assertFilteredRows(projectedMap, globalMap, "bodyOrigins", "bodyRef", selectedBodyRefs);
    assertFilteredRows(projectedMap, globalMap, "sourceLocators", "unitRef", selectedUnitRefs);
    assertProjectedSegmentsRemainReachable(projectedMap, globalMap, selectedUnitRefs, selectedBodyRefs);
    assertProjectedRowsDoNotCarryUnrelatedEntryMarkers(projectedMap, selectedUnitRefs, selectedUseRefs);
  }

  @Test
  void privateTaskReceiptHasExactFiniteShapeAndBindsCompleteGlobalDigests() {
    PreparedFixture prepared = preparedLocal();
    ObjectNode receipt = prepared.prepared().packet().organizationReceipt();
    ObjectNode globalMap = prepared.fixture().materials().sourceMap();
    ObjectNode globalReceipt = prepared.fixture().materials().organizationReceipt();

    assertThat(OntologyUseTestFixture.fieldNames(receipt))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "sourceKey",
            "globalSourceMapSha256",
            "globalOrganizationReceiptSha256",
            "entryIds",
            "sourceUnitRefs",
            "useRefs",
            "selectionRefs",
            "bodyRefs");
    assertThat(receipt.path("schemaVersion").asText())
        .isEqualTo("ontology-use-task-receipt-v1");
    assertThat(receipt.path("sourceKey").asText())
        .isEqualTo(prepared.fixture().materials().sourceKey());
    assertThat(receipt.path("globalSourceMapSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(globalMap).copyToByteArray()));
    assertThat(receipt.path("globalOrganizationReceiptSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(globalReceipt).copyToByteArray()));
    assertThat(textArray(receipt, "entryIds"))
        .containsExactlyInAnyOrderElementsOf(prepared.task().entryIds());
    assertThat(textArray(receipt, "sourceUnitRefs"))
        .containsExactlyInAnyOrderElementsOf(selectedRefs(prepared, "sourceUnits", "unitRef"));
    assertThat(textArray(receipt, "useRefs"))
        .containsExactlyInAnyOrderElementsOf(selectedUseRefs(prepared));
    assertThat(textArray(receipt, "selectionRefs"))
        .containsExactlyInAnyOrderElementsOf(selectedSelectionRefs(prepared));
    assertThat(textArray(receipt, "bodyRefs"))
        .containsExactlyInAnyOrderElementsOf(selectedRefs(prepared, "bodies", "bodyRef"));
  }

  @Test
  void globalMaterialsAndPerTaskProofGettersRemainDefensive() {
    PreparedFixture prepared = preparedLocal();
    ObjectNode globalMapBefore = prepared.fixture().materials().sourceMap();
    ObjectNode globalReceiptBefore = prepared.fixture().materials().organizationReceipt();
    ObjectNode taskMapBefore = prepared.prepared().packet().sourceMap();
    ObjectNode taskReceiptBefore = prepared.prepared().packet().organizationReceipt();

    prepared.fixture().materials().sourceMap().removeAll();
    prepared.fixture().materials().organizationReceipt().removeAll();
    prepared.prepared().packet().sourceMap().removeAll();
    prepared.prepared().packet().organizationReceipt().removeAll();

    assertThat(prepared.fixture().materials().sourceMap()).isEqualTo(globalMapBefore);
    assertThat(prepared.fixture().materials().organizationReceipt()).isEqualTo(globalReceiptBefore);
    assertThat(prepared.prepared().packet().sourceMap()).isEqualTo(taskMapBefore);
    assertThat(prepared.prepared().packet().organizationReceipt()).isEqualTo(taskReceiptBefore);
  }

  @Test
  void manifestExposesDistinctCachedMaterialOldManifestUnsignedAndCanonicalIdentities() {
    PreparedFixture prepared = preparedLocal();
    UseTaskManifest manifest = prepared.manifest();
    ObjectNode persisted = manifest.toJson();
    String integrity = persisted.path("integritySha256").asText();
    ObjectNode unsigned = persisted.deepCopy();
    unsigned.remove("integritySha256");

    assertThat(manifest.fingerprint())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(unsigned).copyToByteArray()));
    assertThat(invokeHash(manifest, "materialFingerprint"))
        .isEqualTo(persisted.path("materialFingerprint").asText());
    assertThat(invokeHash(manifest, "oldManifestFingerprint"))
        .isEqualTo(persisted.path("oldManifestFingerprint").asText());
    assertThat(invokeHash(manifest, "canonicalSha256"))
        .isEqualTo(sha256(manifest.canonicalJson().copyToByteArray()));
    assertThat(integrity).isEqualTo(manifest.toJson().path("integritySha256").asText());

    ObjectNode mutated = manifest.toJson();
    mutated.put("sourceKey", "mutated-copy-only");
    assertThat(manifest.sourceKey()).isNotEqualTo(mutated.path("sourceKey").asText());
    assertThat(invokeHash(manifest, "canonicalSha256"))
        .isEqualTo(sha256(manifest.canonicalJson().copyToByteArray()));
  }

  @Test
  void wrongReachableOriginalCorpusStillRejectsBeforeProviderPreparation() {
    PreparedFixture prepared = preparedLocal();
    ObjectNode changedEntry = prepared.fixture().corpus().entry(prepared.task().entryIds().get(0)).deepCopy();
    changedEntry.putObject("java").putArray("diagnostics").add("reachable-source-drift");
    java.util.Map<String, JsonNode> entries = new java.util.LinkedHashMap<>();
    for (String entryId : prepared.fixture().corpus().entries().keySet()) {
      entries.put(
          entryId,
          entryId.equals(prepared.task().entryIds().get(0))
              ? changedEntry
              : prepared.fixture().corpus().entry(entryId));
    }
    OntologyEvidenceCorpus changedCorpus =
        new OntologyEvidenceCorpus(prepared.fixture().corpus().sourceKey(), entries);

    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    prepared.manifest(),
                    prepared.task().taskRef(),
                    changedCorpus,
                    prepared.fixture().materials(),
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("ORIGINAL_ENTRY_IDENTITY_MISMATCH");
  }

  private static PreparedFixture preparedLocal() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    return preparedLocal(fixture);
  }

  private static PreparedFixture preparedLocal(OntologyUseTaskPlannerTest.Fixture fixture) {
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task task =
        manifest.tasks().stream()
            .filter(candidate -> candidate.kind() == OntologyUseKind.LOCAL)
            .filter(candidate -> candidate.recipe().path("sourceSet").path("sourceUnits").size() > 0)
            .findFirst()
            .orElseThrow();
    PreparedOntologyUseRequest prepared =
        FACTORY.prepareUse(
            manifest,
            task.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    return new PreparedFixture(fixture, manifest, task, prepared);
  }

  private static OntologyUseTaskPlannerTest.Fixture fixtureWithUnrelatedReceiptMetadata(
      OntologyUseTaskPlannerTest.Fixture original) {
    ObjectNode changedReceipt = original.materials().organizationReceipt();
    changedReceipt.put("unrelatedProgramOnlyKey", "p12-compatibility-calibration");
    OntologyUseMaterials changedMaterials =
        new OntologyUseMaterials(
            original.corpus().sourceKey(),
            original.materials().input(),
            changedReceipt,
            original.materials().sourceMap());
    return new OntologyUseTaskPlannerTest.Fixture(
        original.corpus(), changedMaterials, original.oldPlan());
  }

  private static Set<String> selectedUseRefs(PreparedFixture prepared) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode row : prepared.prepared().packet().input().path("uses")) {
      result.add(row.path("useRef").asText());
    }
    return result;
  }

  private static Set<String> selectedSelectionRefs(PreparedFixture prepared) {
    return textValues(prepared.prepared().packet().input(), "selectionInventory", "selectionKey");
  }

  private static Set<String> selectedRefs(
      PreparedFixture prepared, String sourceSetField, String refField) {
    return textValues(prepared.task().recipe().path("sourceSet"), sourceSetField, refField);
  }

  private static Set<String> textValues(JsonNode parent, String arrayField, String valueField) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode row : parent.path(arrayField)) {
      if (row.path(valueField).isTextual()) result.add(row.path(valueField).asText());
    }
    return result;
  }

  private static List<String> textArray(ObjectNode parent, String field) {
    List<String> result = new ArrayList<>();
    for (JsonNode value : parent.path(field)) result.add(value.asText());
    return result;
  }

  private static void assertFilteredRows(
      ObjectNode projected,
      ObjectNode global,
      String field,
      String refField,
      Set<String> selectedRefs) {
    List<JsonNode> expected = new ArrayList<>();
    for (JsonNode row : global.path(field)) {
      if (selectedRefs.contains(row.path(refField).asText())) expected.add(row);
    }
    assertThat(projected.path(field)).containsExactlyInAnyOrderElementsOf(expected);
  }

  private static void assertProjectedSegmentsRemainReachable(
      ObjectNode projected,
      ObjectNode global,
      Set<String> selectedUnitRefs,
      Set<String> selectedBodyRefs) {
    List<JsonNode> expected = new ArrayList<>();
    for (JsonNode row : global.path("projectionSegments")) {
      String unitRef = row.path("unitRef").asText();
      String bodyRef = row.path("bodyRef").asText();
      if (selectedUnitRefs.contains(unitRef) || selectedBodyRefs.contains(bodyRef)) expected.add(row);
    }
    assertThat(projected.path("projectionSegments")).containsExactlyInAnyOrderElementsOf(expected);
  }

  private static void assertProjectedRowsDoNotCarryUnrelatedEntryMarkers(
      ObjectNode projected, Set<String> selectedUnitRefs, Set<String> selectedUseRefs) {
    for (String field : List.of("literalNavigation", "projectionUnsupported", "writeBindings")) {
      for (JsonNode row : projected.path(field)) {
        assertThat(containsAny(row, selectedUnitRefs, selectedUseRefs))
            .as("projected %s row must be reachable from this task", field)
            .isTrue();
      }
    }
  }

  private static boolean containsAny(JsonNode value, Set<String> unitRefs, Set<String> useRefs) {
    if (value.isTextual()) return unitRefs.contains(value.asText()) || useRefs.contains(value.asText());
    if (value.isArray()) {
      for (JsonNode child : value) if (containsAny(child, unitRefs, useRefs)) return true;
    } else if (value.isObject()) {
      var fields = value.fields();
      while (fields.hasNext()) if (containsAny(fields.next().getValue(), unitRefs, useRefs)) return true;
    }
    return false;
  }

  private static String invokeHash(UseTaskManifest manifest, String methodName) {
    try {
      return (String) UseTaskManifest.class.getMethod(methodName).invoke(manifest);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("missing planned UseTaskManifest getter: " + methodName, failure);
    }
  }

  private static String sha256(byte[] bytes) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError("SHA-256 unavailable", impossible);
    }
  }

  private record PreparedFixture(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task task,
      PreparedOntologyUseRequest prepared) {}
}
