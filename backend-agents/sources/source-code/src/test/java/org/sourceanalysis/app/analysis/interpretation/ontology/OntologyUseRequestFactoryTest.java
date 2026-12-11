package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import static org.junit.jupiter.api.Assertions.assertAll;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Direct P05 tests for the frozen use-first request assembly seam. */
class OntologyUseRequestFactoryTest {
  private static final OntologyRequestFactory FACTORY = new OntologyRequestFactory();
  private static final String MODEL_EVIDENCE_PROJECTION_V1 =
      "ontology-model-evidence-projection-v1";
  private static final String READING_PROJECTION = "ontology-model-reading-with-shared-navigation";

  @Test
  void compactReferenceMeasuresActualModelInputWhenDiagnosticsShareLargeTemplates() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.sourceSelectionCase(true);
    List<OntologyUsePrerequisites.Snapshot> original = reference.prerequisites().snapshots();
    assertThat(original).isNotEmpty();
    List<OntologyUsePrerequisites.Snapshot> expanded = new ArrayList<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : original) {
      ObjectNode diagnostics = snapshot.diagnostics();
      ArrayNode rows = diagnostics.putArray("diagnostics");
      for (int index = 0; index < 1500; index++) {
        ObjectNode row = rows.addObject();
        row.put("code", "NEUTRAL_REPEAT").put("layer", "evidence").put("severity", "ERROR")
            .put("actual", "actual ".repeat(100)).put("expected", "expected ".repeat(100))
            .put("targetRef", "/neutral/" + index);
        row.putArray("sourceRefs");
      }
      expanded.add(new OntologyUsePrerequisites.Snapshot(snapshot.taskRef(), snapshot.kind(),
          snapshot.response(), diagnostics, snapshot.validReferences()));
    }
    OntologyUsePrerequisites prerequisites = OntologyUsePrerequisites.of(expanded);
    OntologyRequestFactory factory = new OntologyRequestFactory(READING_PROJECTION);
    PreparedOntologyUseRequest prepared = factory.prepareScopedRelationUse(
        reference.manifest(), reference.task().taskRef(), reference.fixture().corpus(),
        reference.fixture().materials(), prerequisites, OntologyUseTaskPlannerTest.profile(),
        OntologyUseTestFixture.executionIdentity(), "a".repeat(64), "b".repeat(64),
        OntologyUseKind.REFERENCE, "urn:sourceanalysis:ontology-reference-response-v2");

    ObjectNode basis = prepared.packet().validationBasis();
    ObjectNode model = prepared.packet().modelEvidence();
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    long bodyBytes = codec.encodeCanonical(model.path("bodyStore")).size();
    long prerequisiteBytes = codec.encodeCanonical(model.path("taskPrerequisites")).size();
    long inputBytes = prepared.request().untrustedInputJson().size();
    long organizationBytes = prepared.measurements().path("modelOrganizationJsonUtf8Bytes").asLong(-1);
    assertThat(prepared.request().untrustedInputJson()).isEqualTo(codec.encodeCanonical(model));
    assertThat(prepared.measurements().path("bodyStoreJsonUtf8Bytes").asLong()).isEqualTo(bodyBytes);
    assertThat(prepared.measurements().path("taskPrerequisitesJsonUtf8Bytes").asLong()).isEqualTo(prerequisiteBytes);
    assertThat(organizationBytes).isGreaterThanOrEqualTo(0);
    assertThat(bodyBytes + prerequisiteBytes + organizationBytes).isEqualTo(inputBytes);
    assertThat((long) codec.encodeCanonical(basis.path("taskPrerequisites")).size())
        .as("the old A1 prerequisite measurement exceeds the complete compact request")
        .isGreaterThan(inputBytes);
    for (OntologyUsePrerequisites.Snapshot expected : expanded) {
      JsonNode actual = findSnapshot(basis.path("taskPrerequisites"), expected.taskRef());
      assertThat(actual.path("diagnostics")).isEqualTo(expected.diagnostics());
      assertThat(actual.path("response")).isEqualTo(expected.response().toJson());
      assertThat(actual.path("validReferences")).hasSize(expected.validReferences().size());
    }
  }

  @Test
  void explicitReadingProjectionPreservesQualifiedBasisAcrossAllFourKinds() throws Exception {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    Map<OntologyUseKind, PreparedOntologyUseRequest> baseline =
        prepareFourScopedProjectionRequests(fixture,
            new OntologyRequestFactory(MODEL_EVIDENCE_PROJECTION_V1));
    Map<OntologyUseKind, PreparedOntologyUseRequest> compact =
        prepareFourScopedProjectionRequests(fixture, new OntologyRequestFactory(READING_PROJECTION));
    CanonicalJsonCodec canonical = new CanonicalJsonCodec();
    String readingInstructions;
    try (var stream = OntologyUseRequestFactoryTest.class.getClassLoader().getResourceAsStream(
        "prompts/evidence-ontology/compact-reading/common.zh.txt")) {
      assertThat(stream).isNotNull();
      readingInstructions = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
    }
    assertThat(readingInstructions).contains("readingColumnShapes", "sourceFacts", "navigationFacts");
    for (OntologyUseKind kind : OntologyUseKind.values()) {
      PreparedOntologyUseRequest before = baseline.get(kind), after = compact.get(kind);
      ObjectNode qualified = before.packet().input();
      ObjectNode model = packetView(after.packet(), "modelEvidence");
      ObjectNode basis = packetView(after.packet(), "validationBasis");
      var expected = OntologyModelEvidenceProjection.projectReading(qualified, after.packet().sourceMap());
      assertThat(after.packet().input()).as("%s input", kind).isEqualTo(qualified);
      assertThat(basis).as("%s validation basis", kind).isEqualTo(qualified);
      assertThat(model).as("%s model view", kind).isEqualTo(expected.input());
      assertThat(canonical.parseCanonical(after.request().untrustedInputJson())).isEqualTo(model);
      assertThat(model.path("bodyStore")).isEqualTo(qualified.path("bodyStore"));
      assertThat(model.path("taskPrerequisites")).isEqualTo(qualified.path("taskPrerequisites"));
      assertThat(after.schema()).isEqualTo(before.schema());
      assertThat(after.request().maxOutputBytes()).isEqualTo(before.request().maxOutputBytes());
      assertThat(after.request().systemInstructions())
          .isEqualTo(before.request().systemInstructions() + "\n\n" + readingInstructions);
      assertThat(after.measurements().path("instructionsUtf8Bytes").asLong())
          .isEqualTo(after.request().systemInstructions().getBytes(StandardCharsets.UTF_8).length);
      assertThat(after.measurements().path("inputJsonUtf8Bytes").asLong())
          .isEqualTo(after.request().untrustedInputJson().size());
      assertThat(after.measurements().path("presentedUtf8Bytes").asLong())
          .isEqualTo(after.request().presentedUtf8Bytes());
      assertThat(after.fingerprint()).isNotEqualTo(before.fingerprint());
      assertThat(after.packet().sourceMap().path("readingProjectionReceipt"))
          .as("bounded private reading receipt for %s", kind).isEqualTo(expected.receipt());
      assertThat(after.packet().sourceMap().path("readingProjectionReceiptSha256").asText())
          .isEqualTo(UseTaskManifest.sha256(canonical.encodeCanonical(expected.receipt())));
      assertThat(canonical.encodeCanonical(expected.receipt()).size()).isLessThan(2048);
      ObjectNode fixtureResponse = switch (kind) {
        case REFERENCE -> OntologyScopedReferenceValidationTest.sourceResponse(before);
        case BUSINESS_BINDING -> OntologyScopedBindingValidationTest.businessV2Response(before);
        default -> OntologyUseP06Fixture.validResponse(before);
      };
      ImmutableBytes sameResponse = bytes(fixtureResponse);
      OntologyResultValidator validator = new OntologyResultValidator();
      OntologyUseValidationReport originalReport = validator.validate(before, sameResponse);
      OntologyUseValidationReport compactReport = validator.validate(after, sameResponse);
      assertThat(originalReport.structureValid()).as("%s original response", kind).isTrue();
      assertThat(compactReport.toJson())
          .as("%s same-answer validation, isolation and derived records", kind)
          .isEqualTo(originalReport.toJson());
      assertThat(OntologyUsePrerequisites.of(List.of(compactReport.snapshot().orElseThrow())).toJson())
          .as("%s downstream prerequisite snapshot", kind)
          .isEqualTo(OntologyUsePrerequisites.of(List.of(originalReport.snapshot().orElseThrow())).toJson());
      basis.removeAll();
      model.removeAll();
      assertThat(packetView(after.packet(), "validationBasis")).isEqualTo(qualified);
      assertThat(packetView(after.packet(), "modelEvidence")).isEqualTo(expected.input());
      assertThat(after.packet().input()).isEqualTo(qualified);
    }
  }

  private static ObjectNode packetView(PreparedUse packet, String name) {
    try {
      return (ObjectNode) PreparedUse.class.getMethod(name).invoke(packet);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("missing prepared-use view: " + name, failure);
    }
  }

  @Test
  void explicitScopedProjectionRunsThroughAllFourKindsWithRealPreparedPrerequisites() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    Map<OntologyUseKind, PreparedOntologyUseRequest> identity =
        prepareFourScopedProjectionRequests(fixture, new OntologyRequestFactory());
    Map<OntologyUseKind, PreparedOntologyUseRequest> projected =
        prepareFourScopedProjectionRequests(
            fixture, new OntologyRequestFactory(MODEL_EVIDENCE_PROJECTION_V1));

    for (OntologyUseKind kind : OntologyUseKind.values()) {
      PreparedOntologyUseRequest before = identity.get(kind);
      PreparedOntologyUseRequest after = projected.get(kind);
      var expected = OntologyModelEvidenceProjection.project(before.packet().input());
      ObjectNode actualWire = (ObjectNode) new CanonicalJsonCodec()
          .parseCanonical(after.request().untrustedInputJson());

      assertThat(before.packet().task().recipe()).isEqualTo(after.packet().task().recipe());
      if (kind == OntologyUseKind.REFERENCE || kind == OntologyUseKind.BUSINESS_BINDING) {
        assertThat(actualWire.path("taskPrerequisites")).isNotEmpty();
      }
      assertThat(after.packet().input()).isEqualTo(expected.input());
      assertThat(actualWire).isEqualTo(expected.input());
      assertThat(actualWire.path("task").path("taskRef").asText())
          .isEqualTo(before.packet().task().taskRef());
      assertThat(actualWire.has("projectionReceipt")).isFalse();

      ObjectNode expectedSourceMap = before.packet().sourceMap();
      expectedSourceMap.set("projectionReceipt", expected.receipt());
      expectedSourceMap.put(
          "projectionReceiptSha256",
          UseTaskManifest.sha256(new CanonicalJsonCodec().encodeCanonical(expected.receipt())));
      assertThat(after.packet().sourceMap()).isEqualTo(expectedSourceMap);
      assertThat(after.packet().sourceMap().path("projectionReceipt").path("taskRef").asText())
          .isEqualTo(before.packet().task().taskRef());

      ObjectNode beforeWithoutGaps = before.packet().input();
      ObjectNode afterWithoutGaps = after.packet().input();
      beforeWithoutGaps.remove("technicalGaps");
      afterWithoutGaps.remove("technicalGaps");
      assertThat(afterWithoutGaps).isEqualTo(beforeWithoutGaps);
      assertThat(after.packet().input().path("taskPrerequisites"))
          .isEqualTo(before.packet().input().path("taskPrerequisites"));
      assertThat(after.schema()).isEqualTo(before.schema());
      assertThat(after.request().systemInstructions()).isEqualTo(before.request().systemInstructions());
      assertThat(after.request().maxOutputBytes()).isEqualTo(before.request().maxOutputBytes());
      assertThat(after.fingerprint()).isNotEqualTo(before.fingerprint());
    }
  }

  @Test
  void assemblesActualLocalAndComputationPacketsWithExactScopeAndProviderInput() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task local =
        tasksOf(manifest, OntologyUseKind.LOCAL).stream()
            .filter(task -> task.recipe().path("sourceSet").path("sourceUnits").size() > 0)
            .findFirst()
            .orElseThrow();

    PreparedOntologyUseRequest prepared =
        FACTORY.prepareUse(
            manifest,
            local.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    assertThat(prepared.packet().task().taskRef()).isEqualTo(local.taskRef());
    assertThat(prepared.packet().task().kind()).isEqualTo(OntologyUseKind.LOCAL);
    assertThat(prepared.request().taskId()).isEqualTo(local.taskRef());
    assertThat(prepared.request().taskKind()).isEqualTo(OntologyUseKind.LOCAL.name());
    assertThat(prepared.schema().path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-local-response-v1");
    assertThat(prepared.request().untrustedInputJson().copyToByteArray())
        .isEqualTo(new CanonicalJsonCodec().encodeCanonical(prepared.packet().input()).copyToByteArray());

    JsonNode expectedLocalSet = local.recipe().path("sourceSet");
    assertThat(unitRefs(prepared.packet().input()))
        .containsExactlyInAnyOrderElementsOf(unitRefs(expectedLocalSet));
    assertThat(bodyRefs(prepared.packet().input()))
        .containsExactlyInAnyOrderElementsOf(bodyRefs(expectedLocalSet));
    Set<String> expectedSelectionKeys = new LinkedHashSet<>();
    for (JsonNode unit : expectedLocalSet.path("sourceUnits")) {
      unit.path("selectionRefs").forEach(value -> expectedSelectionKeys.add(value.asText()));
    }
    String recipeSelectionKey = local.recipe().path("selectionKey").asText();
    if (!recipeSelectionKey.isBlank()) expectedSelectionKeys.add(recipeSelectionKey);
    assertThat(prepared.packet().input().path("selectionInventory").findValuesAsText("selectionKey"))
        .containsExactlyInAnyOrderElementsOf(expectedSelectionKeys);
    for (JsonNode body : expectedLocalSet.path("bodies")) {
      assertThat(bodyByRef(prepared.packet().input(), body.path("bodyRef").asText()))
          .as("body %s is retained as one parsed JSON value", body.path("bodyRef").asText())
          .isEqualTo(body);
    }
    String localInput = prepared.packet().input().toString();
    assertThat(localInput).contains("public int run(String mode)");
    assertThat(localInput)
        .doesNotContain(
            "function currentTwo()",
            "sourcePicker(mode) { return mode + '-two'; }",
            "model.mode = 'beta'");

    UseTaskManifest.Task computation =
        tasksOf(manifest, OntologyUseKind.COMPUTATION).stream()
            .filter(task -> task.entryIds().contains("entry-current"))
            .findFirst()
            .orElseThrow();
    PreparedOntologyUseRequest computationRequest =
        FACTORY.prepareUse(
            manifest,
            computation.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    assertThat(computationRequest.packet().task().taskRef()).isEqualTo(computation.taskRef());
    assertThat(computationRequest.packet().task().kind()).isEqualTo(OntologyUseKind.COMPUTATION);
    assertThat(unitRefs(computationRequest.packet().input()))
        .containsExactlyInAnyOrderElementsOf(unitRefs(computation.recipe().path("sourceSet")));
    assertThat(computationRequest.packet().input().toString())
        .contains("public int run(String mode)");
  }

  @Test
  void scopedLocalRequestKeepsScopeLedgerPrivateAndBindsFingerprintToIt() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task local =
        tasksOf(manifest, OntologyUseKind.LOCAL).stream()
            .filter(task -> task.recipe().path("sourceSet").path("sourceUnits").size() > 0)
            .findFirst()
            .orElseThrow();
    OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
    ObjectNode identity = OntologyUseTestFixture.executionIdentity();
    String receiptSha256 = "a".repeat(64);
    String finalTaskRefsSha256 = "b".repeat(64);
    String protocol = "urn:sourceanalysis:ontology-local-response-v1";

    PreparedOntologyUseRequest base =
        FACTORY.prepareScopedLocalUse(
            manifest,
            local.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            profile,
            identity,
            receiptSha256,
            finalTaskRefsSha256,
            null,
            protocol);
    PreparedOntologyUseRequest receiptChanged =
        FACTORY.prepareScopedLocalUse(
            manifest,
            local.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            profile,
            identity,
            "c".repeat(64),
            finalTaskRefsSha256,
            null,
            protocol);
    PreparedOntologyUseRequest finalRefsChanged =
        FACTORY.prepareScopedLocalUse(
            manifest,
            local.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            profile,
            identity,
            receiptSha256,
            "d".repeat(64),
            null,
            protocol);
    PreparedOntologyUseRequest explicitLocalKind =
        FACTORY.prepareScopedLocalUse(
            manifest,
            local.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            profile,
            identity,
            receiptSha256,
            finalTaskRefsSha256,
            OntologyUseKind.LOCAL,
            protocol);

    JsonNode input = base.packet().input();
    assertThat(input.fieldNames()).toIterable()
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "task",
            "bodyStore",
            "sourceUnits",
            "uses",
            "necessaryLinks",
            "technicalGaps",
            "selectionInventory");
    assertThat(input.path("schemaVersion").asText()).isEqualTo("ontology-use-input-v2");
    assertThat(base.request().untrustedInputJson())
        .isEqualTo(new CanonicalJsonCodec().encodeCanonical(input));
    String modelInputJson =
        new String(
            base.request().untrustedInputJson().copyToByteArray(), StandardCharsets.UTF_8);
    assertThat(modelInputJson)
        .doesNotContain(
            "scopeReceiptSha256",
            "finalTaskRefsSha256",
            "readingKind",
            "prerequisiteRuns",
            "fingerprintDomain",
            "inputContract");
    assertThat(receiptChanged.request().untrustedInputJson())
        .isEqualTo(base.request().untrustedInputJson());
    assertThat(finalRefsChanged.request().untrustedInputJson())
        .isEqualTo(base.request().untrustedInputJson());
    assertThat(explicitLocalKind.request().untrustedInputJson())
        .isEqualTo(base.request().untrustedInputJson());
    assertThat(receiptChanged.fingerprint()).isNotEqualTo(base.fingerprint());
    assertThat(finalRefsChanged.fingerprint()).isNotEqualTo(base.fingerprint());
    assertThat(explicitLocalKind.fingerprint()).isNotEqualTo(base.fingerprint());

    PreparedOntologyUseRequest legacy =
        FACTORY.prepareUse(
            manifest,
            local.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            OntologyUsePrerequisites.none(),
            profile,
            identity);
    assertThat(legacy.packet().input().has("schemaVersion")).isFalse();
    assertThat(
            new String(
                legacy.request().untrustedInputJson().copyToByteArray(), StandardCharsets.UTF_8))
        .doesNotContain("schemaVersion");
    assertThat(legacy.fingerprint()).isNotEqualTo(base.fingerprint());
  }

  @Test
  void localSourceObservationReferencesMatchOnlyItsPreparedSelectionInventory() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    for (UseTaskManifest.Task task : tasksOf(manifest, OntologyUseKind.LOCAL)) {
      PreparedOntologyUseRequest prepared =
          FACTORY.prepareUse(
              manifest,
              task.taskRef(),
              fixture.corpus(),
              fixture.materials(),
              OntologyUsePrerequisites.none(),
              OntologyUseTaskPlannerTest.profile(),
              OntologyUseTestFixture.executionIdentity());
      ObjectNode raw = validResponse(task, prepared.schema(), prepared.packet().input());
      OntologyUseResponse response = OntologyUseResponse.parse(bytes(raw), prepared.schema());
      assertThat(response.toJson().path("sourceObservations").fieldNames())
          .toIterable()
          .containsExactlyInAnyOrderElementsOf(
              prepared.packet().input().path("selectionInventory").findValuesAsText("selectionKey"));
      List<String> validPaths =
          validReferences(task, response, prepared.packet().input()).stream()
              .map(OntologyRecordRef::path)
              .toList();
      List<String> observationPaths =
          prepared.packet().input().path("selectionInventory").findValuesAsText("selectionKey")
              .stream()
              .map(key -> "/sourceObservations/" + key.replace("~", "~0").replace("/", "~1"))
              .toList();
      assertThat(validPaths)
          .contains("/ontology/entities/0")
          .containsAll(observationPaths)
          .hasSize(observationPaths.size() + 1);
    }
  }

  @Test
  void rejectsAffectedLocalBeforeProviderWhenP02RequiresMissingPageOrInvalidPageSha() {
    MissingPageCase missing =
        missingPageCase(
            "d".repeat(64),
            Map.of(
                "src/main/web/UnrelatedPage.vue",
                "<template><p>unrelated frozen page</p></template>\n"));
    assertThat(missing.materials().organizationReceipt().path("preparationState").asText())
        .isEqualTo("MISSING_REQUIRED_SOURCE");
    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    missing.manifest(),
                    missing.pageLocal().taskRef(),
                    missing.corpus(),
                    missing.materials(),
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("MISSING_REQUIRED_SOURCE");
    assertThat(
            FACTORY.prepareUse(
                    missing.manifest(),
                    missing.backendLocal().taskRef(),
                    missing.corpus(),
                    missing.materials(),
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity())
                .packet()
                .task()
                .taskRef())
        .isEqualTo(missing.backendLocal().taskRef());

    MissingPageCase invalidSha =
        missingPageCase(
            "e".repeat(64),
            Map.of(
                "src/main/web/ReservationPage.vue",
                "const verifiedPage = true;\n"));
    assertThat(invalidSha.materials().organizationReceipt().path("preparationState").asText())
        .isEqualTo("INVALID_SOURCE_SHA");
    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    invalidSha.manifest(),
                    invalidSha.pageLocal().taskRef(),
                    invalidSha.corpus(),
                    invalidSha.materials(),
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("INVALID_SOURCE_SHA");
  }

  @Test
  void keepsRequiredJavaBodyGapBoundToItsEntryWhenOriginalMethodKeyIsShared() {
    String sharedMethodKey = "neutral.SharedCalculator#run";
    ObjectNode missingEntry = sharedJavaEntry("entry-missing-body", sharedMethodKey, false);
    ObjectNode intactEntry = sharedJavaEntry("entry-intact-body", sharedMethodKey, true);
    OntologyEvidenceCorpus corpus =
        OntologyT03T04T05Fixture.corpus(missingEntry, intactEntry);
    OntologyUseMaterials materials = new OntologyReadingProjector().prepareUses(corpus);

    assertThat(materials.organizationReceipt().path("preparationState").asText())
        .isEqualTo("MISSING_REQUIRED_SOURCE");
    JsonNode gap = null;
    for (JsonNode candidate : materials.input().path("technicalGaps")) {
      if ("JAVA_METHOD_BODY_MISSING".equals(candidate.path("code").asText())
          && sharedMethodKey.equals(candidate.path("subjectRef").asText())) {
        gap = candidate;
        break;
      }
    }
    assertThat(gap).isNotNull();
    assertThat(gap.path("entryIds")).hasSize(1);
    assertThat(gap.path("entryIds").path(0).asText()).isEqualTo("entry-missing-body");
    assertThat(gap.path("entryIds").toString()).doesNotContain("entry-intact-body");
    assertThat(gap.path("sourceUnitRefs")).isEmpty();
    assertThat(gap.path("originalIdentities")).hasSize(1);
    assertThat(gap.path("originalIdentities").path(0).asText()).isEqualTo(sharedMethodKey);

    UseTaskManifest manifest =
        OntologyTaskPlanner.planUses(corpus, materials, OntologyUseTaskPlannerTest.profile());
    UseTaskManifest.Task missingTask =
        tasksOf(manifest, OntologyUseKind.LOCAL).stream()
            .filter(task -> task.entryIds().contains("entry-missing-body"))
            .findFirst()
            .orElseThrow();
    UseTaskManifest.Task intactTask =
        tasksOf(manifest, OntologyUseKind.LOCAL).stream()
            .filter(task -> task.entryIds().contains("entry-intact-body"))
            .findFirst()
            .orElseThrow();

    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    manifest,
                    missingTask.taskRef(),
                    corpus,
                    materials,
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("MISSING_REQUIRED_SOURCE");
    assertThat(
            FACTORY.prepareUse(
                    manifest,
                    intactTask.taskRef(),
                    corpus,
                    materials,
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity())
                .packet()
                .task()
                .taskRef())
        .isEqualTo(intactTask.taskRef());
  }

  @Test
  void assemblesSourceSelectionFromCompleteLocalResponsesWithTypedCurrentCatalog() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task reference =
        tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
            .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
            .findFirst()
            .orElseThrow();

    PreparedTask prepared = prepareTask(fixture, manifest, reference.taskRef(), new HashMap<>());
    assertThat(prepared.prepared().request().taskId()).isEqualTo(reference.taskRef());
    assertThat(prepared.prepared().request().taskKind()).isEqualTo(OntologyUseKind.REFERENCE.name());
    assertThat(prepared.prepared().schema().path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-reference-response-v1");

    JsonNode input = prepared.prepared().packet().input();
    JsonNode comparisons = input.path("fixedComparisons");
    assertThat(comparisons.isObject()).isTrue();
    comparisons.fields().forEachRemaining(
        field -> {
          JsonNode comparison = field.getValue();
          assertThat(comparison.path("selectedSource"))
              .isNotEqualTo(comparison.path("candidateCurrent"));
          assertThat(comparison.path("selectedSource"))
              .isNotEqualTo(comparison.path("currentContext"));
        });
    assertThat(reference.dependencyTaskRefs())
        .allSatisfy(ref -> assertThat(manifest.task(ref).kind()).isEqualTo(OntologyUseKind.LOCAL));
    JsonNode definitionPairs = input.path("definitionPairs");
    assertThat(definitionPairs.isObject()).isTrue();
    assertThat(definitionPairs).isNotEmpty();
    definitionPairs.fields().forEachRemaining(
        field -> {
          JsonNode pair = field.getValue();
          assertThat(OntologyUseTestFixture.fieldNames(pair))
              .containsExactlyInAnyOrder(
                  "leftDefinition",
                  "rightDefinition",
                  "candidateBasis",
                  "leftBusinessName",
                  "rightBusinessName");
          assertThat(pair.path("leftDefinition")).isNotEqualTo(pair.path("rightDefinition"));
          assertThat(pair.path("leftBusinessName").asText())
              .isEqualTo("fixture CURRENT entity");
          assertThat(pair.path("rightBusinessName").asText())
              .isEqualTo("fixture CURRENT entity");
          assertThat(pair.path("candidateBasis").asText())
              .isEqualTo("EXACT_NAME_LITERAL_NOT_PROOF");
        });

    JsonNode entityCatalog = input.path("entityCatalog");
    assertThat(entityCatalog.isObject()).isTrue();
    entityCatalog.fields().forEachRemaining(
        field -> {
          JsonNode ref = field.getValue();
          assertThat(OntologyUseTestFixture.fieldNames(ref))
              .containsExactlyInAnyOrder("taskRef", "category", "path");
          assertThat(ref.path("category").asText()).isEqualTo("entities");
          PreparedTask owner = prepared.byTaskRef(ref.path("taskRef").asText());
          JsonNode entity = owner.response().toJson().at(ref.path("path").asText());
          assertThat(entity.path("role").asText()).isEqualTo("CURRENT");
          assertThat(entity.path("role").asText()).isNotEqualTo("GENERAL");
        });
    assertThat(entityCatalog.toString()).doesNotContain("businessName", "generalEntity", "fallback");
  }

  @Test
  void acceptsConcreteCurrentSubtypeAsAReferenceOwner() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task reference = sourceSelectionTask(manifest);
    Map<String, PreparedTask> preparedByRef = new HashMap<>();
    PreparedTask referencePrepared = prepareTask(fixture, manifest, reference.taskRef(), preparedByRef);
    List<OntologyUsePrerequisites.Snapshot> subtypeSnapshots =
        reference.dependencyTaskRefs().stream()
            .map(referencePrepared::byTaskRef)
            .map(value -> snapshotWithEntityModelingKind(value, "SUBTYPE"))
            .toList();

    PreparedOntologyUseRequest prepared =
        FACTORY.prepareUse(
            manifest,
            reference.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            OntologyUsePrerequisites.of(subtypeSnapshots),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    assertThat(prepared.packet().input().path("fixedComparisons")).isNotEmpty();
  }

  @Test
  void rejectsMultipleSourceOwnersInsteadOfSilentlySelectingTheFirst() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest original = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task reference = sourceSelectionTask(original);
    List<String> ownerCandidates =
        tasksOf(original, OntologyUseKind.LOCAL).stream()
            .filter(task -> task.entryIds().equals(reference.entryIds()))
            .map(task -> task.recipe().path("currentUseRef").asText())
            .distinct()
            .limit(2)
            .toList();
    assertThat(ownerCandidates).hasSize(2);

    ObjectNode changedInput = fixture.materials().input();
    ObjectNode selection = rowByKey(changedInput.path("selectionInventory"), "selectionKey",
        reference.recipe().path("selectionKey").asText());
    ArrayNode owners = selection.putArray("ownerUseRefs");
    ownerCandidates.forEach(owners::add);
    OntologyUseMaterials changedMaterials =
        new OntologyUseMaterials(
            fixture.materials().sourceKey(),
            changedInput,
            fixture.materials().organizationReceipt(),
            fixture.materials().sourceMap());
    UseTaskManifest changedManifest =
        OntologyTaskPlanner.planUses(fixture.corpus(), changedMaterials, OntologyUseTaskPlannerTest.profile());
    UseTaskManifest.Task changedReference = sourceSelectionTask(changedManifest);
    Map<String, PreparedTask> preparedByRef = new HashMap<>();
    List<OntologyUsePrerequisites.Snapshot> prerequisites =
        changedReference.dependencyTaskRefs().stream()
            .map(
                ref ->
                    prepareTask(fixture, changedManifest, ref, preparedByRef, changedMaterials)
                        .snapshot())
            .toList();

    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    changedManifest,
                    changedReference.taskRef(),
                    fixture.corpus(),
                    changedMaterials,
                    OntologyUsePrerequisites.of(prerequisites),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("SOURCE_OWNER");
  }

  @Test
  void generalLinkPairsCarryBothUseIdentitiesAndNeverUseAnImplicitFirstPair() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task general =
        tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> task.entryIds().equals(List.of("entry-peer", "entry-third")))
            .filter(
                task ->
                    task.dependencyTaskRefs().stream()
                            .map(manifest::task)
                            .filter(dependency -> dependency.kind() == OntologyUseKind.LOCAL)
                            .count()
                        == 2)
            .findFirst()
            .orElseThrow();
    List<UseTaskManifest.Task> localPrerequisites =
        general.dependencyTaskRefs().stream()
            .map(manifest::task)
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .toList();
    assertThat(localPrerequisites).hasSize(2);
    assertThat(localPrerequisites)
        .allSatisfy(
            task ->
                assertThat(task.recipe().path("rootRole").asText())
                    .isEqualTo("BACKEND_OPERATION"));
    PreparedTask prepared = prepareTask(fixture, manifest, general.taskRef(), new HashMap<>());
    JsonNode pairs = prepared.prepared().packet().input().path("fixedLinkPairs");
    assertThat(pairs).isNotEmpty();
    pairs.fields().forEachRemaining(
        field ->
            assertThat(OntologyUseTestFixture.fieldNames(field.getValue()))
                .containsExactlyInAnyOrder(
                    "pairKey", "leftUse", "leftEntity", "rightUse", "rightEntity", "technicalReason"));
    assertThat(pairs.findValuesAsText("leftUse")).doesNotHaveDuplicates();
    assertThat(pairs.findValuesAsText("rightUse")).doesNotHaveDuplicates();
    JsonNode pair = pairs.path(general.recipe().path("pairKey").asText());
    assertThat(pair.path("leftUse").asText())
        .isEqualTo(localPrerequisites.stream()
            .filter(task -> task.entryIds().contains("entry-peer"))
            .findFirst()
            .orElseThrow()
            .useRefs()
            .get(0));
    assertThat(pair.path("rightUse").asText())
        .isEqualTo(localPrerequisites.stream()
            .filter(task -> task.entryIds().contains("entry-third"))
            .findFirst()
            .orElseThrow()
            .useRefs()
            .get(0));
  }

  @Test
  void generalLinkNoLinkKeepsItsTypedAssessmentWithoutSourceSelectionFallback() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task general =
        tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> task.entryIds().equals(List.of("entry-peer", "entry-third")))
            .findFirst()
            .orElseThrow();

    PreparedTask prepared = prepareTask(fixture, manifest, general.taskRef(), new HashMap<>());
    ObjectNode response =
        validResponse(general, prepared.prepared().schema(), prepared.prepared().packet().input());
    response
        .path("linkResults")
        .fields()
        .forEachRemaining(
            entry -> {
              ObjectNode link = (ObjectNode) entry.getValue();
              ObjectNode assessment = (ObjectNode) link.path("linkAssessment");
              assessment.put("state", "NO_LINK");
              ObjectNode direction = (ObjectNode) assessment.path("direction");
              direction.put("state", "NOT_APPLICABLE").putNull("value");
              direction.put("reason", "the neutral endpoints have no confirmed link");
              assessment.withArray("evidence").removeAll();
              assessment
                  .withArray("gaps")
                  .removeAll()
                  .add("the frozen material does not establish a general link");
            });

    OntologyUseResponse parsed =
        OntologyUseResponse.parse(bytes(response), prepared.prepared().schema());
    assertThat(parsed.toJson().path("linkResults").findValuesAsText("state"))
        .contains("NO_LINK");
    assertThat(parsed.toJson().path("linkResults").toString())
        .contains("NOT_APPLICABLE")
        .doesNotContain("SOURCE_SELECTION", "selectedSource", "sourceEffects");
  }

  @Test
  void assemblesEveryFrozenTechnicalUseCombinationWithoutChoosingFirst() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    OntologyUseMaterials materials =
        materialsWithAdditionalPeerBackendLocal(fixture.materials());
    UseTaskManifest manifest =
        OntologyTaskPlanner.planUses(
            fixture.corpus(), materials, OntologyUseTaskPlannerTest.profile());
    UseTaskManifest.Task general =
        tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> task.entryIds().equals(List.of("entry-peer", "entry-third")))
            .findFirst()
            .orElseThrow();
    List<UseTaskManifest.Task> localPrerequisites =
        general.dependencyTaskRefs().stream()
            .map(manifest::task)
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .toList();
    assertThat(localPrerequisites).hasSize(3);
    List<String> leftUseRefs = textArray(general.recipe().path("unpairedLeftUseRefs"));
    List<String> rightUseRefs = textArray(general.recipe().path("unpairedRightUseRefs"));
    assertThat(List.of(leftUseRefs.size(), rightUseRefs.size()))
        .containsExactlyInAnyOrder(1, 2);
    assertThat(general.useRefs())
        .containsExactlyInAnyOrderElementsOf(
            java.util.stream.Stream.concat(leftUseRefs.stream(), rightUseRefs.stream()).toList());
    assertThat(general.recipe().path("gaps").findValuesAsText("code"))
        .containsExactly("UNRESOLVED_USE_PAIR")
        .doesNotContain("GENERAL_LINK_PAIR_AMBIGUOUS");

    assertThat(tasksOf(manifest, OntologyUseKind.BUSINESS_BINDING))
        .noneMatch(task -> general.taskRef().equals(task.recipe().path("referenceTaskRef").asText()));
    Map<String, UseTaskManifest.Task> localByUse =
        localPrerequisites.stream()
            .collect(
                java.util.stream.Collectors.toMap(
                    task -> task.recipe().path("currentUseRef").asText(), task -> task));
    assertThat(localByUse.keySet())
        .containsExactlyInAnyOrderElementsOf(
            java.util.stream.Stream.concat(leftUseRefs.stream(), rightUseRefs.stream()).toList());
    assertThat(general.dependencyTaskRefs())
        .containsExactlyInAnyOrderElementsOf(
            localPrerequisites.stream().map(UseTaskManifest.Task::taskRef).toList());

    PreparedTask prepared = prepareTask(fixture, manifest, general.taskRef(), new HashMap<>(), materials);
    JsonNode input = prepared.prepared().packet().input();
    assertThat(input.path("taskPrerequisites"))
        .extracting(value -> value.path("taskRef").asText())
        .containsExactlyInAnyOrderElementsOf(general.dependencyTaskRefs());
    assertThat(input.path("bodyStore"))
        .isEqualTo(general.recipe().path("sourceSet").path("bodies"));
    assertThat(input.path("technicalGaps").findValuesAsText("code"))
        .containsExactly("UNRESOLVED_USE_PAIR");

    JsonNode schema = prepared.prepared().schema();
    assertThat(schema.path("properties").has("linkResults")).isTrue();
    assertThat(textArray(schema.path("required"))).contains("linkResults");
    assertThat(OntologyUseTestFixture.fieldNames(schema.path("properties")))
        .doesNotContain("comparisons", "sourceScope", "currentContext", "fixedComparisons", "writeBindings");

    JsonNode pairs = input.path("fixedLinkPairs");
    assertThat(pairs).hasSize(2);
    List<String> expectedLeftUses = new ArrayList<>();
    List<String> expectedRightUses = new ArrayList<>();
    for (String leftUseRef : leftUseRefs) {
      for (String rightUseRef : rightUseRefs) {
        expectedLeftUses.add(leftUseRef);
        expectedRightUses.add(rightUseRef);
      }
    }
    assertThat(pairs.findValuesAsText("leftUse"))
        .containsExactlyInAnyOrderElementsOf(expectedLeftUses);
    assertThat(pairs.findValuesAsText("rightUse"))
        .containsExactlyInAnyOrderElementsOf(expectedRightUses);
    for (String leftUseRef : leftUseRefs) {
      for (String rightUseRef : rightUseRefs) {
        String pairKey =
            OntologyUseTaskPlanner.generalLinkPairKey(
                general.recipe().path("pairTaskRef").asText(), leftUseRef, rightUseRef);
        JsonNode pair = pairs.path(pairKey);
        assertThat(pair).isNotEmpty();
        assertThat(OntologyUseTestFixture.fieldNames(pair))
            .containsExactlyInAnyOrder(
                "pairKey", "leftUse", "leftEntity", "rightUse", "rightEntity", "technicalReason");
        assertThat(pair.path("pairKey").asText()).isEqualTo(pairKey);
        assertThat(pair.path("leftUse").asText()).isEqualTo(leftUseRef);
        assertThat(pair.path("rightUse").asText()).isEqualTo(rightUseRef);

        UseTaskManifest.Task leftTask = localByUse.get(leftUseRef);
        UseTaskManifest.Task rightTask = localByUse.get(rightUseRef);
        assertThat(leftTask.entryIds()).containsExactly(materials.useEntryId(leftUseRef));
        assertThat(rightTask.entryIds()).containsExactly(materials.useEntryId(rightUseRef));
        assertThat(pair.path("leftEntity"))
            .isEqualTo(currentEntityRef(prepared.byTaskRef(leftTask.taskRef())).toJson());
        assertThat(pair.path("rightEntity"))
            .isEqualTo(currentEntityRef(prepared.byTaskRef(rightTask.taskRef())).toJson());
      }
    }
  }

  @Test
  void rejectsCorruptedResidualGeneralLinkMembershipInsteadOfCreatingFictionalPairs() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    OntologyUseMaterials materials = materialsWithAdditionalPeerBackendLocal(fixture.materials());
    UseTaskManifest manifest =
        OntologyTaskPlanner.planUses(
            fixture.corpus(), materials, OntologyUseTaskPlannerTest.profile());
    UseTaskManifest.Task general =
        tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> task.entryIds().equals(List.of("entry-peer", "entry-third")))
            .findFirst()
            .orElseThrow();
    String rightUseRef = general.recipe().path("unpairedRightUseRefs").get(0).asText();

    assertRejectsCorruptedResidualMembership(
        fixture, materials, manifest, general, recipe -> recipe.putArray("unpairedLeftUseRefs"));
    assertRejectsCorruptedResidualMembership(
        fixture,
        materials,
        manifest,
        general,
        recipe -> recipe.withArray("unpairedRightUseRefs").add(rightUseRef));
    assertRejectsCorruptedResidualMembership(
        fixture,
        materials,
        manifest,
        general,
        recipe -> recipe.withArray("unpairedRightUseRefs").add("U-nonexistent-residual-use"));
    assertRejectsCorruptedResidualMembership(
        fixture,
        materials,
        manifest,
        general,
        recipe -> recipe.with("technicalCandidate").put("leftEntryId", "entry-wrong"));
  }

  @Test
  void assemblesBusinessBindingWithEachCompleteLocalReferenceAndComputationSnapshotOnce() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task binding = bindingWithComputation(manifest);
    Map<String, PreparedTask> preparedByRef = new HashMap<>();
    PreparedTask prepared = prepareTask(fixture, manifest, binding.taskRef(), preparedByRef);
    JsonNode prerequisites = prepared.prepared().packet().input().path("taskPrerequisites");

    assertThat(prerequisites.isArray()).isTrue();
    JsonNode contextKey = prepared.prepared().packet().input().path("contextKey");
    if ("SOURCE_SELECTION".equals(binding.recipe().path("kindVariant").asText())) {
      assertThat(contextKey.fieldNames())
          .toIterable()
          .containsExactlyInAnyOrder("referenceTask", "kindVariant", "comparisonKey");
    } else {
      assertThat(contextKey.fieldNames())
          .toIterable()
          .containsExactlyInAnyOrder("referenceTask", "kindVariant", "pairKey");
    }
    assertThat(prerequisites).hasSize(binding.dependencyTaskRefs().size());
    for (String dependency : binding.dependencyTaskRefs()) {
      JsonNode snapshot = findSnapshot(prerequisites, dependency);
      PreparedTask dependencyTask = prepared.byTaskRef(dependency);
      assertThat(snapshot.path("response")).isEqualTo(dependencyTask.response().toJson());
      assertThat(snapshot.path("diagnostics").path("marker").asText())
          .isEqualTo("diagnostic-" + dependency);
      assertThat(OntologyUseTestFixture.occurrences(prerequisites.toString(), dependency)).isGreaterThan(0);
    }
    assertThat(prerequisites.toString())
        .doesNotContain("oldFirstRoundInputs", "preparedPacket", "privatePrepared");
    for (PreparedTask dependency : prepared.dependencies()) {
      assertThat(OntologyUseTestFixture.occurrences(prerequisites.toString(), "diagnostic-" + dependency.task().taskRef()))
          .isEqualTo(1);
    }
  }

  @Test
  void rejectsMissingExtraAndDuplicatePrerequisitesWhileRetainingFullInvalidRecords() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task binding = bindingWithComputation(manifest);
    Map<String, PreparedTask> preparedByRef = new HashMap<>();
    PreparedTask bindingPrepared = prepareTask(fixture, manifest, binding.taskRef(), preparedByRef);
    List<OntologyUsePrerequisites.Snapshot> required =
        binding.dependencyTaskRefs().stream()
            .map(ref -> preparedByRef.get(ref).snapshot())
            .toList();

    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    manifest,
                    binding.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    OntologyUsePrerequisites.of(required.subList(0, required.size() - 1)),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class);

    PreparedTask extra =
        tasksOf(manifest, OntologyUseKind.LOCAL).stream()
            .filter(value -> !binding.dependencyTaskRefs().contains(value.taskRef()))
            .map(value -> prepareTask(fixture, manifest, value.taskRef(), preparedByRef))
            .findFirst()
            .orElseThrow();
    List<OntologyUsePrerequisites.Snapshot> withExtra = new ArrayList<>(required);
    withExtra.add(extra.snapshot());
    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    manifest,
                    binding.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    OntologyUsePrerequisites.of(withExtra),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class);

    assertThatThrownBy(
            () ->
                OntologyUsePrerequisites.of(
                    List.of(required.get(0), required.get(0))))
        .isInstanceOf(IllegalArgumentException.class);

    PreparedTask computation =
        preparedByRef.values().stream()
            .filter(value -> value.task().kind() == OntologyUseKind.COMPUTATION)
            .findFirst()
            .orElseThrow();
    ObjectNode invalidRaw = computation.response().toJson();
    invalidRaw
        .withArray("unknowns")
        .addObject()
        .putObject("scopeRef")
        .put("kind", "TASK")
        .put("taskRef", computation.task().taskRef());
    ObjectNode invalidUnknown = (ObjectNode) invalidRaw.path("unknowns").path(0);
    invalidUnknown
        .put("kind", "NOT_READ")
        .put("description", "invalid-record-marker")
        .putArray("affectedRecords");
    OntologyUseResponse invalidResponse =
        OntologyUseResponse.parse(
            bytes(invalidRaw), computation.prepared().schema());
    OntologyUsePrerequisites.Snapshot invalidSnapshot =
        new OntologyUsePrerequisites.Snapshot(
            computation.task().taskRef(),
            computation.task().kind(),
            invalidResponse,
            diagnostics(computation.task().taskRef()),
            List.of());
    List<OntologyUsePrerequisites.Snapshot> retained = new ArrayList<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : required) {
      retained.add(
          snapshot.taskRef().equals(computation.task().taskRef()) ? invalidSnapshot : snapshot);
    }
    PreparedOntologyUseRequest retainedRequest =
        FACTORY.prepareUse(
            manifest,
            binding.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            OntologyUsePrerequisites.of(retained),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    String retainedInput = retainedRequest.packet().input().toString();
    assertThat(retainedInput)
        .contains(
            "invalid-record-marker",
            "diagnostic-" + computation.task().taskRef(),
            "queryResults",
            "methodResults");
  }

  @Test
  void missingComputationPrerequisiteBlocksBindingWhileIndependentLocalStillPrepares() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task binding = bindingWithComputation(manifest);
    Map<String, PreparedTask> preparedByRef = new HashMap<>();
    PreparedTask prepared = prepareTask(fixture, manifest, binding.taskRef(), preparedByRef);
    List<OntologyUsePrerequisites.Snapshot> withoutComputation =
        binding.dependencyTaskRefs().stream()
            .map(ref -> prepared.byTaskRef(ref).snapshot())
            .filter(snapshot -> snapshot.kind() != OntologyUseKind.COMPUTATION)
            .toList();
    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    manifest,
                    binding.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    OntologyUsePrerequisites.of(withoutComputation),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("PREREQUISITE_SET_MISMATCH");

    UseTaskManifest.Task local = tasksOf(manifest, OntologyUseKind.LOCAL).get(0);
    assertThat(
            FACTORY.prepareUse(
                    manifest,
                    local.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity())
                .packet()
                .task()
                .taskRef())
        .isEqualTo(local.taskRef());
  }

  @Test
  void unavailableOrGeneralOnlyCurrentEntitiesCannotBecomeConcreteReferenceOwners() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task reference =
        tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
            .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
            .findFirst()
            .orElseThrow();
    Map<String, PreparedTask> preparedByRef = new HashMap<>();
    PreparedTask referencePrepared = prepareTask(fixture, manifest, reference.taskRef(), preparedByRef);
    List<OntologyUsePrerequisites.Snapshot> unavailable =
        reference.dependencyTaskRefs().stream()
            .map(preparedByRef::get)
            .map(value -> unavailableCurrent(value, false))
            .toList();
    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    manifest,
                    reference.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    OntologyUsePrerequisites.of(unavailable),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class);

    List<OntologyUsePrerequisites.Snapshot> generalOnly =
        reference.dependencyTaskRefs().stream()
            .map(preparedByRef::get)
            .map(value -> unavailableCurrent(value, true))
            .toList();
    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    manifest,
                    reference.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    OntologyUsePrerequisites.of(generalOnly),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(referencePrepared.prepared().packet().input().path("entityCatalog")).isNotEmpty();
  }

  @Test
  void assemblesSourceSelectionWithPendingCurrentAndExactSourceObservationCandidates() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task reference = sourceSelectionTask(manifest);
    Map<String, PreparedTask> preparedByRef = new HashMap<>();
    PreparedTask referencePrepared = prepareTask(fixture, manifest, reference.taskRef(), preparedByRef);

    String candidateUse =
        reference.recipe().path("candidates").path(0).path("candidateUseRef").asText();
    String ownerUse = reference.recipe().path("currentOwnerUseRefs").path(0).asText();
    PreparedTask candidate = localDependencyByUse(referencePrepared, candidateUse);
    PreparedTask owner = localDependencyByUse(referencePrepared, ownerUse);
    String selectionKey = reference.recipe().path("selectionKey").asText();
    OntologyRecordRef candidateEntity =
        new OntologyRecordRef(candidate.task().taskRef(), "entities", "/ontology/entities/0");
    OntologyRecordRef selectedSource =
        new OntologyRecordRef(
            owner.task().taskRef(),
            "sourceObservations",
            "/sourceObservations/" + pointerToken(selectionKey));

    Map<String, Set<OntologyRecordRef>> excludedByTask = new HashMap<>();
    excludedByTask
        .computeIfAbsent(candidate.task().taskRef(), ignored -> new LinkedHashSet<>())
        .add(candidateEntity);
    excludedByTask
        .computeIfAbsent(owner.task().taskRef(), ignored -> new LinkedHashSet<>())
        .add(selectedSource);
    Map<String, OntologyUsePrerequisites.Snapshot> snapshotsByTask = new LinkedHashMap<>();
    for (String dependencyRef : reference.dependencyTaskRefs()) {
      PreparedTask dependency = referencePrepared.byTaskRef(dependencyRef);
      Set<OntologyRecordRef> excluded = excludedByTask.getOrDefault(dependencyRef, Set.of());
      snapshotsByTask.put(
          dependencyRef,
          excluded.isEmpty()
              ? dependency.snapshot()
              : pendingSnapshot(
                  dependency,
                  excluded,
                  dependency.task().taskRef().equals(candidate.task().taskRef()) ? "SUBTYPE" : null,
                  "QUOTE_NOT_UNIQUE_CONTIGUOUS"));
    }

    PreparedOntologyUseRequest prepared =
        FACTORY.prepareUse(
            manifest,
            reference.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            OntologyUsePrerequisites.of(
                reference.dependencyTaskRefs().stream().map(snapshotsByTask::get).toList()),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());

    assertThat(prepared.packet().input().path("task").path("correctionPolicy").asText())
        .isEqualTo("REPORT_ONLY");
    assertThat(pendingReferences(prepared.packet().input()))
        .containsExactlyInAnyOrder(candidateEntity, selectedSource);
    JsonNode comparison =
        comparisonForEndpoint(
            prepared.packet().input().path("fixedComparisons"), candidateEntity);
    assertThat(comparison.path("candidateCurrent")).isEqualTo(candidateEntity.toJson());
    assertThat(comparison.path("selectedSource")).isEqualTo(selectedSource.toJson());
    assertThat(prepared.schema().toString())
        .contains(candidateEntity.taskRef(), candidateEntity.path(), selectedSource.path());

    for (Map.Entry<String, OntologyUsePrerequisites.Snapshot> expected : snapshotsByTask.entrySet()) {
      JsonNode actual = findSnapshot(prepared.packet().input().path("taskPrerequisites"), expected.getKey());
      assertThat(actual.path("response")).isEqualTo(expected.getValue().response().toJson());
      assertThat(actual.path("diagnostics")).isEqualTo(expected.getValue().diagnostics());
      assertThat(actual.path("validReferences"))
          .isEqualTo(recordArray(expected.getValue().validReferences()));
    }
    assertThat(textArray(pendingEntry(prepared.packet().input(), candidateEntity).path("diagnosticCodes")))
        .containsExactly("QUOTE_NOT_UNIQUE_CONTIGUOUS");
    assertThat(textArray(pendingEntry(prepared.packet().input(), selectedSource).path("diagnosticCodes")))
        .containsExactly("QUOTE_NOT_UNIQUE_CONTIGUOUS");

    ObjectNode response = validResponse(reference, prepared.schema(), prepared.packet().input());
    String responseComparisonKey = response.path("comparisons").fieldNames().next();
    String pendingProcessPath =
        addPendingEntityProcess(response, responseComparisonKey, candidateEntity);
    OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(response), prepared.schema());
    assertThat(parsed.toJson()).isEqualTo(response);

    OntologyUseValidationReport report =
        new OntologyResultValidator().validate(prepared, bytes(response));
    assertThat(report.validReferences())
        .doesNotContain(
            new OntologyRecordRef(
                reference.taskRef(), "processes", pendingProcessPath));
    List<JsonNode> isolatedRecords = new ArrayList<>();
    report.toJson().path("isolatedRecords").forEach(isolatedRecords::add);
    assertThat(isolatedRecords)
        .anySatisfy(
            value ->
                assertThat(value.path("path").asText()).isEqualTo(pendingProcessPath));
    assertThat(report.toJson().path("admission").path("state").asText())
        .isEqualTo("WITHHELD");
  }

  @Test
  void assemblesBusinessBindingWithPendingFixedEntitiesAndCompleteRealRclPriors() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task binding = bindingWithComputation(manifest);
    Map<String, PreparedTask> preparedByRef = new HashMap<>();
    PreparedTask bindingPrepared = prepareTask(fixture, manifest, binding.taskRef(), preparedByRef);
    Set<OntologyRecordRef> fixedEntities = new LinkedHashSet<>();
    for (JsonNode value : bindingPrepared.prepared().packet().input().path("entityCatalog")) {
      fixedEntities.add(recordFrom(value));
    }

    Map<String, Set<OntologyRecordRef>> excludedByTask = new LinkedHashMap<>();
    for (String dependencyRef : binding.dependencyTaskRefs()) {
      PreparedTask dependency = bindingPrepared.byTaskRef(dependencyRef);
      if (dependency.task().kind() != OntologyUseKind.LOCAL) continue;
      for (OntologyRecordRef fixedEntity : fixedEntities) {
        if (dependency.task().taskRef().equals(fixedEntity.taskRef())) {
          excludedByTask.computeIfAbsent(dependencyRef, ignored -> new LinkedHashSet<>()).add(fixedEntity);
        }
      }
    }
    assertThat(excludedByTask).isNotEmpty();

    Map<String, OntologyUsePrerequisites.Snapshot> snapshotsByTask = new LinkedHashMap<>();
    for (String dependencyRef : binding.dependencyTaskRefs()) {
      PreparedTask dependency = bindingPrepared.byTaskRef(dependencyRef);
      Set<OntologyRecordRef> excluded = excludedByTask.getOrDefault(dependencyRef, Set.of());
      snapshotsByTask.put(
          dependencyRef,
          excluded.isEmpty()
              ? dependency.snapshot()
              : pendingSnapshot(
                  dependency, excluded, null, "QUOTE_NOT_UNIQUE_CONTIGUOUS"));
    }

    PreparedOntologyUseRequest prepared =
        FACTORY.prepareUse(
            manifest,
            binding.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            OntologyUsePrerequisites.of(
                binding.dependencyTaskRefs().stream().map(snapshotsByTask::get).toList()),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());

    assertThat(prepared.packet().input().path("task").path("correctionPolicy").asText())
        .isEqualTo("DEFERRED_TO_DIAGNOSTICS");
    assertThat(pendingReferences(prepared.packet().input()))
        .containsExactlyInAnyOrderElementsOf(excludedByTask.values().stream().flatMap(Set::stream).toList());
    assertThat(pendingReferences(prepared.packet().input()))
        .allSatisfy(reference -> assertThat(fixedEntities).contains(reference));
    Set<OntologyRecordRef> expectedValid = new LinkedHashSet<>();
    snapshotsByTask.values().forEach(value -> expectedValid.addAll(value.validReferences()));
    assertThat(recordList(prepared.packet().input().path("validReferenceCatalog")))
        .containsExactlyInAnyOrderElementsOf(expectedValid);
    assertThat(recordList(prepared.packet().input().path("validReferenceCatalog")))
        .noneMatch(reference -> pendingReferences(prepared.packet().input()).contains(reference));

    List<String> prerequisiteKinds = new ArrayList<>();
    prepared.packet().input().path("taskPrerequisites").forEach(value -> prerequisiteKinds.add(value.path("kind").asText()));
    assertThat(prerequisiteKinds).contains("LOCAL", "REFERENCE", "COMPUTATION");
    for (Map.Entry<String, OntologyUsePrerequisites.Snapshot> expected : snapshotsByTask.entrySet()) {
      JsonNode actual = findSnapshot(prepared.packet().input().path("taskPrerequisites"), expected.getKey());
      assertThat(actual.path("response")).isEqualTo(expected.getValue().response().toJson());
      assertThat(actual.path("diagnostics")).isEqualTo(expected.getValue().diagnostics());
      assertThat(actual.path("validReferences"))
          .isEqualTo(recordArray(expected.getValue().validReferences()));
    }
    assertThat(prepared.packet().input().path("pendingReadingCandidates").toString())
        .contains("UNVERIFIED_PRIOR_CANDIDATE", "QUOTE_NOT_UNIQUE_CONTIGUOUS");
  }

  @Test
  void fingerprintChangesForActualTextPriorsPromptSchemaProfileAndExecutionIdentity() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task local = tasksOf(manifest, OntologyUseKind.LOCAL).get(0);
    PreparedOntologyUseRequest base =
        prepare(
            fixture,
            manifest,
            local.taskRef(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());

    ObjectNode changedInput = fixture.materials().input().deepCopy();
    ObjectNode changedSourceMap = fixture.materials().sourceMap().deepCopy();
    String targetBodyRef = bodyRefs(local.recipe().path("sourceSet")).stream().findFirst().orElseThrow();
    JsonNode targetBody = bodyByRef(changedInput, targetBodyRef);
    String originalBodyText = targetBody.path("text").asText();
    ((ObjectNode) targetBody).put("text", originalBodyText + "\nchanged captured material");
    OntologyUseMaterials changedMaterials =
        new OntologyUseMaterials(
            fixture.materials().sourceKey(),
            changedInput,
            fixture.materials().organizationReceipt(),
            changedSourceMap);
    UseTaskManifest changedManifest =
        OntologyTaskPlanner.planUses(fixture.corpus(), changedMaterials, OntologyUseTaskPlannerTest.profile());
    UseTaskManifest.Task changedLocal =
        tasksOf(changedManifest, OntologyUseKind.LOCAL).stream()
            .filter(task -> task.recipe().path("currentUseRef").asText()
                .equals(local.recipe().path("currentUseRef").asText()))
            .findFirst()
            .orElseThrow();
    PreparedOntologyUseRequest changedText =
        new OntologyRequestFactory()
            .prepareUse(
                changedManifest,
                changedLocal.taskRef(),
                fixture.corpus(),
                changedMaterials,
                OntologyUsePrerequisites.none(),
                OntologyUseTaskPlannerTest.profile(),
                OntologyUseTestFixture.executionIdentity());
    assertThat(changedText.fingerprint()).isNotEqualTo(base.fingerprint());
    assertThat(bodyByRef(changedText.packet().input(), targetBodyRef).path("text").asText())
        .isNotEqualTo(originalBodyText)
        .contains("changed captured material");
    assertThatThrownBy(
            () ->
                prepare(
                    fixture,
                    manifest,
                    local.taskRef(),
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity(),
                    changedMaterials))
        .isInstanceOf(IllegalArgumentException.class);

    UseTaskManifest.Task reference =
        tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
            .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
            .findFirst()
            .orElseThrow();
    PreparedTask referencePrepared = prepareTask(fixture, manifest, reference.taskRef(), new HashMap<>());
    List<OntologyUsePrerequisites.Snapshot> changedPriors =
        reference.dependencyTaskRefs().stream()
            .map(ref -> referencePrepared.byTaskRef(ref).snapshotWithMarker("changed-prior"))
            .toList();
    PreparedOntologyUseRequest changedPriorRequest =
        prepare(
            fixture,
            manifest,
            reference.taskRef(),
            OntologyUsePrerequisites.of(changedPriors),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    assertThat(changedPriorRequest.fingerprint()).isNotEqualTo(referencePrepared.prepared().fingerprint());

    PreparedOntologyUseRequest changedProfile =
        prepare(
            fixture,
            manifest,
            local.taskRef(),
            OntologyUsePrerequisites.none(),
            new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 1, 20, 999_999, 1_000_000, Set.of()),
            OntologyUseTestFixture.executionIdentity());
    assertThat(changedProfile.fingerprint()).isNotEqualTo(base.fingerprint());

    ObjectNode changedIdentity = OntologyUseTestFixture.executionIdentity().put("serviceTier", "standard");
    PreparedOntologyUseRequest changedExecution =
        prepare(
            fixture,
            manifest,
            local.taskRef(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            changedIdentity);
    assertThat(changedExecution.fingerprint()).isNotEqualTo(base.fingerprint());
    assertThat(changedExecution.request().systemInstructions())
        .isNotEqualTo(
            prepare(
                    fixture,
                    manifest,
                    reference.taskRef(),
                    referencePrepared.prerequisites(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity())
                .request()
                .systemInstructions());
    assertThat(changedExecution.schema()).isNotEqualTo(referencePrepared.prepared().schema());
  }

  @Test
  void fingerprintIncludesTheActualPresentedPromptWrapper() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task local = tasksOf(manifest, OntologyUseKind.LOCAL).get(0);
    PreparedOntologyUseRequest prepared =
        prepare(
            fixture,
            manifest,
            local.taskRef(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());

    String expected =
        expectedFingerprintIncludingPresentedPrompt(
            manifest,
            prepared,
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    assertThat(prepared.fingerprint()).isEqualTo(expected);
    assertThat(
            expectedFingerprintWithChangedPresentedPrompt(
                manifest,
                prepared,
                OntologyUsePrerequisites.none(),
                OntologyUseTaskPlannerTest.profile(),
                OntologyUseTestFixture.executionIdentity(),
                prepared.request().presentedPrompt() + "\nchanged"))
        .isNotEqualTo(prepared.fingerprint());
    assertThat(
            expectedFingerprintWithoutPresentedPrompt(
                manifest,
                prepared,
                OntologyUsePrerequisites.none(),
                OntologyUseTaskPlannerTest.profile(),
                OntologyUseTestFixture.executionIdentity()))
        .isNotEqualTo(prepared.fingerprint());
  }

  @Test
  void revalidatesOriginalCorpusOnEveryPreparationAndFreezesCallerEntries() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task local =
        tasksOf(manifest, OntologyUseKind.LOCAL).stream()
            .filter(task -> task.recipe().path("sourceSet").path("sourceUnits").size() > 0)
            .findFirst()
            .orElseThrow();
    String entryId = local.entryIds().get(0);
    Map<String, JsonNode> callerEntries = new LinkedHashMap<>(fixture.corpus().entries());
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(fixture.corpus().sourceKey(), callerEntries);
    JsonNode originalEntry = corpus.entry(entryId);

    ((ObjectNode) callerEntries.get(entryId)).put("callerMutation", "after-construction");
    assertThat(corpus.entry(entryId)).isEqualTo(originalEntry);

    PreparedOntologyUseRequest first =
        FACTORY.prepareUse(
            manifest,
            local.taskRef(),
            corpus,
            fixture.materials(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    PreparedOntologyUseRequest second =
        FACTORY.prepareUse(
            manifest,
            local.taskRef(),
            corpus,
            fixture.materials(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    assertThat(second.fingerprint()).isEqualTo(first.fingerprint());

    Map<String, JsonNode> changedEntries = new LinkedHashMap<>(corpus.entries());
    ObjectNode changedEntry = (ObjectNode) changedEntries.get(entryId);
    changedEntry.putObject("java").putArray("diagnostics").add("same-source-key-drift");
    OntologyEvidenceCorpus changedCorpus =
        new OntologyEvidenceCorpus(fixture.corpus().sourceKey(), changedEntries);
    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    manifest,
                    local.taskRef(),
                    changedCorpus,
                    fixture.materials(),
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("ORIGINAL_ENTRY_IDENTITY_MISMATCH");
  }

  @Test
  void rejectsForgedSourceUnitAndLinkMetadataAgainstTheFrozenP02Rows() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task local =
        tasksOf(manifest, OntologyUseKind.LOCAL).stream()
            .filter(task -> task.recipe().path("sourceSet").path("sourceUnits").size() > 0)
            .findFirst()
            .orElseThrow();

    ObjectNode sourceUnit = (ObjectNode) local.recipe().path("sourceSet").path("sourceUnits").path(0);
    String ownedUse = sourceUnit.path("useRefs").path(0).asText();
    String otherUse =
        fixture.materials().input().path("useInventory").findValuesAsText("useKey").stream()
            .filter(value -> !ownedUse.equals(value))
            .findFirst()
            .orElseThrow();
    assertAll(
        () ->
            assertRejectsForgedSourceSet(
                fixture,
                manifest,
                local,
                sourceSet ->
                    ((ObjectNode) sourceSet.path("sourceUnits").path(0))
                        .put("role", "FORGED_ROLE")),
        () ->
            assertRejectsForgedSourceSet(
                fixture,
                manifest,
                local,
                sourceSet ->
                    ((ObjectNode) sourceSet.path("sourceUnits").path(0))
                        .put("technicalState", "FORGED_STATE")),
        () ->
            assertRejectsForgedSourceSet(
                fixture,
                manifest,
                local,
                sourceSet -> {
                  ArrayNode useRefs =
                      ((ObjectNode) sourceSet.path("sourceUnits").path(0)).putArray("useRefs");
                  useRefs.add(otherUse);
                }),
        () ->
            assertRejectsForgedSourceSet(
                fixture,
                manifest,
                local,
                sourceSet ->
                    ((ObjectNode) sourceSet.path("necessaryLinks").path(0))
                        .put("kind", "FORGED_LINK_KIND")),
        () ->
            assertRejectsForgedSourceSet(
                fixture,
                manifest,
                local,
                sourceSet -> {
                  ObjectNode link = (ObjectNode) sourceSet.path("necessaryLinks").path(0);
                  link.put("fromUnitRef", link.path("toUnitRef").asText());
                }));
  }

  @Test
  void defensivelyCopiesPacketsSchemasAndIdentitiesAndRejectsBasisMismatch() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task local = tasksOf(manifest, OntologyUseKind.LOCAL).get(0);
    ObjectNode identity = OntologyUseTestFixture.executionIdentity();
    PreparedOntologyUseRequest prepared =
        prepare(
            fixture,
            manifest,
            local.taskRef(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            identity);
    String fingerprint = prepared.fingerprint();
    ObjectNode input = prepared.packet().input();
    input.removeAll();
    prepared.packet().sourceMap().removeAll();
    prepared.packet().organizationReceipt().removeAll();
    ObjectNode schema = (ObjectNode) prepared.schema();
    schema.removeAll();
    identity.put("model", "caller-mutation");
    assertThat(prepared.fingerprint()).isEqualTo(fingerprint);
    assertThat(prepared.packet().input()).isNotEmpty();
    assertThat(prepared.packet().sourceMap()).isNotEmpty();
    assertThat(prepared.packet().organizationReceipt()).isNotEmpty();
    assertThat(prepared.schema()).isNotEmpty();

    OntologyUseMaterials mismatched =
        new OntologyUseMaterials(
            "different-frozen-source",
            fixture.materials().input(),
            fixture.materials().organizationReceipt(),
            fixture.materials().sourceMap());
    assertThatThrownBy(
            () ->
                prepare(
                    fixture,
                    manifest,
                    local.taskRef(),
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity(),
                    mismatched))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> manifest.task("unknown-use-task"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void measuresActualStructuredRequestAndBlocksBeforeDispatchWithoutTruncation() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task binding = bindingWithComputation(manifest);
    PreparedTask preparedTask = prepareTask(fixture, manifest, binding.taskRef(), new HashMap<>());
    PreparedOntologyUseRequest prepared = preparedTask.prepared();
    StructuredModelRequest request = prepared.request();
    long presentedUtf8 = request.presentedUtf8Bytes();
    long presentedUtf16 =
        request.presentedPrompt().getBytes(StandardCharsets.UTF_16LE).length / 2L;
    long sourceTextBytes =
        prepared
            .packet()
            .input()
            .path("bodyStore")
            .findValuesAsText("text")
            .stream()
            .mapToLong(value -> value.getBytes(StandardCharsets.UTF_8).length)
            .sum();
    long metadataBytes =
        new CanonicalJsonCodec()
            .encodeCanonical(prepared.packet().organizationReceipt())
            .size();
    JsonNode priorArray = prepared.packet().input().get("taskPrerequisites");
    long priorBytes =
        priorArray == null || priorArray.isMissingNode()
            ? 0
            : new CanonicalJsonCodec().encodeCanonical(priorArray).size();
    long bodyStoreJsonBytes =
        new CanonicalJsonCodec()
            .encodeCanonical(prepared.packet().input().path("bodyStore"))
            .size();
    long modelOrganizationBytes =
        request.untrustedInputJson().size() - bodyStoreJsonBytes - priorBytes;
    long privateReceiptBytes =
        new CanonicalJsonCodec()
            .encodeCanonical(prepared.packet().organizationReceipt())
            .size();
    long priorLocalBytes = 0;
    long priorReferenceComputationBytes = 0;
    for (JsonNode snapshot : prepared.packet().input().path("taskPrerequisites")) {
      long snapshotBytes = new CanonicalJsonCodec().encodeCanonical(snapshot).size();
      if (OntologyUseKind.LOCAL.name().equals(snapshot.path("kind").asText())) {
        priorLocalBytes += snapshotBytes;
      } else if (OntologyUseKind.REFERENCE.name().equals(snapshot.path("kind").asText())
          || OntologyUseKind.COMPUTATION.name().equals(snapshot.path("kind").asText())) {
        priorReferenceComputationBytes += snapshotBytes;
      }
    }
    assertThat(presentedUtf8).isPositive();
    assertThat(presentedUtf16).isPositive();
    assertThat(sourceTextBytes).isPositive();
    assertThat(metadataBytes).isPositive();
    assertThat(priorBytes).isPositive();
    assertThat(request.untrustedInputJson().size()).isPositive();
    assertThat(request.outputJsonSchema().size()).isPositive();
    assertThat(request.systemInstructions()).isNotBlank();
    ObjectNode measurements = prepared.measurements();
    assertThat(measurements.path("inputJsonUtf8Bytes").asLong())
        .isEqualTo(request.untrustedInputJson().size());
    assertThat(measurements.path("outputSchemaUtf8Bytes").asLong())
        .isEqualTo(request.outputJsonSchema().size());
    assertThat(measurements.path("instructionsUtf8Bytes").asLong())
        .isEqualTo(request.systemInstructions().getBytes(StandardCharsets.UTF_8).length);
    assertThat(measurements.path("presentedUtf8Bytes").asLong()).isEqualTo(presentedUtf8);
    assertThat(measurements.path("presentedUtf16CodeUnits").asLong()).isEqualTo(presentedUtf16);
    assertThat(measurements.path("sourceTextUtf8Bytes").asLong()).isEqualTo(sourceTextBytes);
    assertThat(measurements.path("organizationReceiptUtf8Bytes").asLong()).isEqualTo(metadataBytes);
    assertThat(measurements.path("taskPrerequisitesJsonUtf8Bytes").asLong())
        .isEqualTo(priorBytes);
    assertThat(measurements.path("modelOrganizationJsonUtf8Bytes").asLong())
        .isEqualTo(modelOrganizationBytes);
    assertThat(measurements.path("privateOrganizationReceiptUtf8Bytes").asLong())
        .isEqualTo(privateReceiptBytes);
    assertThat(measurements.path("priorLocalJsonUtf8Bytes").asLong()).isEqualTo(priorLocalBytes);
    assertThat(measurements.path("priorReferenceComputationJsonUtf8Bytes").asLong())
        .isEqualTo(priorReferenceComputationBytes);
    assertThat(priorBytes).isGreaterThan(priorLocalBytes + priorReferenceComputationBytes);
    assertThat(prepared.packet().input().toString()).contains("public int run(String mode)");
    assertThat(prepared.packet().input().toString()).doesNotContain("[TRUNCATED]", "summary-only");

    OntologyProfile blockedProfile =
        new OntologyProfile(
            Set.of(), false, Set.of(), 1, 20, 1, 20, presentedUtf8 - 1, 1_000_000, Set.of());
    assertThatThrownBy(
            () ->
                prepare(
                    fixture,
                    manifest,
                    binding.taskRef(),
                    preparedTask.prerequisites(),
                    blockedProfile,
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("CAPACITY");
  }

  @Test
  void configuredCapacityAllowsUtf8AboveFormerByteCeilingWhenPromptFitsProviderLimit()
      throws Throwable {
    CapacityFixture fixture = capacityFixture("界".repeat(340_000));
    OntologyProfile profile = capacityProfile(10_000_000L);
    assertThat(fixture.request().presentedUtf8Bytes()).isGreaterThan(1_000_000L);
    assertThat(fixture.measurements().path("presentedUtf16CodeUnits").asLong())
        .isLessThanOrEqualTo(1_048_576L);

    enforceUseCapacityForTest(profile, fixture.request(), fixture.measurements());
  }

  @Test
  void configuredCapacityFailureCarriesExactBoundedPreparationReceipt() {
    CapacityFixture fixture = capacityFixture("small neutral input");
    OntologyProfile profile = capacityProfile(64L);
    IllegalArgumentException failure =
        capacityFailure(profile, fixture.request(), fixture.measurements());

    assertThat(failure.getClass().getSimpleName()).isEqualTo("CapacityExceededException");
    JsonNode receipt = capacityReceipt(failure);
    assertThat(receipt.path("schemaVersion").asText())
        .isEqualTo("ontology-use-preparation-receipt-v1");
    assertThat(receipt.path("blockedAt").asText()).isEqualTo("CAPACITY");
    assertThat(receipt.path("capacityGate").asText()).isEqualTo("CONFIGURED_INPUT_BYTES");
    assertThat(receipt.path("maxModelInputBytes").asLong()).isEqualTo(64L);
    assertThat(receipt.path("maxPresentedUtf16CodeUnits").asLong()).isEqualTo(1_048_576L);
    assertThat(receipt.path("measurements")).isEqualTo(fixture.measurements());
    assertThat(receipt.toString())
        .doesNotContain("presentedPrompt", "untrustedInputJson", "outputJsonSchema");
  }

  @Test
  void providerCharacterLimitFailureReportsUtf16GateAndRetainsMeasurements() {
    CapacityFixture fixture = capacityFixture("x".repeat(1_048_500));
    OntologyProfile profile = capacityProfile(10_000_000L);
    assertThat(fixture.request().presentedUtf8Bytes()).isLessThan(profile.maxModelInputBytes());
    assertThat(fixture.measurements().path("presentedUtf16CodeUnits").asLong())
        .isGreaterThan(1_048_576L);
    IllegalArgumentException failure =
        capacityFailure(profile, fixture.request(), fixture.measurements());

    assertThat(failure.getClass().getSimpleName()).isEqualTo("CapacityExceededException");
    JsonNode receipt = capacityReceipt(failure);
    assertThat(receipt.path("schemaVersion").asText())
        .isEqualTo("ontology-use-preparation-receipt-v1");
    assertThat(receipt.path("blockedAt").asText()).isEqualTo("CAPACITY");
    assertThat(receipt.path("capacityGate").asText()).isEqualTo("PROVIDER_INPUT_UTF16");
    assertThat(receipt.path("maxModelInputBytes").asLong())
        .isEqualTo(profile.maxModelInputBytes());
    assertThat(receipt.path("maxPresentedUtf16CodeUnits").asLong()).isEqualTo(1_048_576L);
    assertThat(receipt.path("measurements")).isEqualTo(fixture.measurements());
  }

  private static CapacityFixture capacityFixture(String visibleText) {
    String input = "\"" + visibleText + "\"";
    StructuredModelRequest request =
        new StructuredModelRequest(
            "neutral-capacity-task",
            OntologyUseKind.LOCAL.name(),
            "neutral capacity fixture",
            ImmutableBytes.copyOf(input.getBytes(StandardCharsets.UTF_8)),
            ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8)),
            128);
    ObjectNode measurements = JsonNodeFactory.instance.objectNode();
    measurements.put("presentedUtf8Bytes", request.presentedUtf8Bytes());
    measurements.put("presentedUtf16CodeUnits", request.presentedPrompt().length());
    return new CapacityFixture(request, measurements);
  }

  private static OntologyProfile capacityProfile(long maxInputBytes) {
    return new OntologyProfile(
        Set.of(), false, Set.of(), 1, 20, 1, 20, maxInputBytes, 1_000_000L, Set.of());
  }

  private static void enforceUseCapacityForTest(
      OntologyProfile profile, StructuredModelRequest request, ObjectNode measurements)
      throws Throwable {
    Method gate;
    try {
      gate =
          OntologyRequestFactory.class.getDeclaredMethod(
              "enforceUseCapacity",
              OntologyProfile.class,
              StructuredModelRequest.class,
              ObjectNode.class);
      gate.setAccessible(true);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("missing use-request capacity gate", missing);
    }
    try {
      gate.invoke(FACTORY, profile, request, measurements);
    } catch (InvocationTargetException invocation) {
      throw invocation.getCause();
    } catch (IllegalAccessException inaccessible) {
      throw new AssertionError("use-request capacity gate is not accessible", inaccessible);
    }
  }

  private static IllegalArgumentException capacityFailure(
      OntologyProfile profile, StructuredModelRequest request, ObjectNode measurements) {
    try {
      enforceUseCapacityForTest(profile, request, measurements);
    } catch (IllegalArgumentException expected) {
      return expected;
    } catch (Throwable unexpected) {
      throw new AssertionError("capacity rejection returned an unexpected failure", unexpected);
    }
    throw new AssertionError("expected the use-request capacity gate to reject the request");
  }

  private static JsonNode capacityReceipt(IllegalArgumentException failure) {
    try {
      Method receiptMethod = failure.getClass().getDeclaredMethod("preparationReceipt");
      receiptMethod.setAccessible(true);
      Object receipt = receiptMethod.invoke(failure);
      if (receipt instanceof JsonNode json) return json;
      throw new AssertionError("capacity preparation receipt is not JSON");
    } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException missing) {
      throw new AssertionError("capacity rejection does not expose its bounded receipt", missing);
    }
  }

  private record CapacityFixture(StructuredModelRequest request, ObjectNode measurements) {}

  @Test
  void loadsExactlySixFrozenPromptResourcesAndAssemblesOnlyCommonCurrentKindAndOutput() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskPlannerBundle bundle = prepareOneOfEachKind(fixture);
    Set<String> resourcePaths =
        Set.of(
            "prompts/evidence-ontology/use-first-v1/common.zh.txt",
            "prompts/evidence-ontology/use-first-v1/local.zh.txt",
            "prompts/evidence-ontology/use-first-v1/reference.zh.txt",
            "prompts/evidence-ontology/use-first-v1/computation.zh.txt",
            "prompts/evidence-ontology/use-first-v1/business-binding.zh.txt",
            "prompts/evidence-ontology/use-first-v1/output-contract.zh.txt");
    Map<String, String> resources = new HashMap<>();
    for (String path : resourcePaths) resources.put(path, OntologyUseTestFixture.resource(path));
    assertThat(resources).hasSize(6).allSatisfy((path, text) -> assertThat(text).isNotBlank());

    for (PreparedTask prepared : bundle.values()) {
      String current =
          resources.get(
              "prompts/evidence-ontology/use-first-v1/"
                  + prepared.task().kind().name().toLowerCase(java.util.Locale.ROOT)
                  .replace("business_binding", "business-binding")
                  + ".zh.txt");
      String expected =
          resources.get("prompts/evidence-ontology/use-first-v1/common.zh.txt")
              + "\n\n"
              + current
              + "\n\n"
              + resources.get("prompts/evidence-ontology/use-first-v1/output-contract.zh.txt");
      assertThat(prepared.prepared().request().systemInstructions()).isEqualTo(expected);
      assertThat(prepared.prepared().request().systemInstructions())
          .doesNotContain("SINGLE_ENTRY", "ENTRY_PAIR", "K1", "E1", "Q1", "M1", "P1", "jshERP");
    }
  }

  @Test
  void providerInstructionsStateExactQuoteAndAdjacentContextContract() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskPlannerBundle bundle = prepareOneOfEachKind(fixture);

    for (PreparedTask prepared : bundle.valuesInStableOrder()) {
      assertThat(prepared.prepared().request().systemInstructions())
          .as("output instructions for %s", prepared.task().kind())
          .contains(
              "原样复制",
              "缩进和换行",
              "紧邻引文之外",
              "不得重复引文或跳行",
              "唯一匹配",
              "均填空字符串");
    }
  }

  @Test
  void computationInstructionsKeepMethodSemanticsScopedToComputation() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskPlannerBundle bundle = prepareOneOfEachKind(fixture);
    String computationInstructions =
        bundle.get(OntologyUseKind.COMPUTATION).prepared().request().systemInstructions();

    assertThat(computationInstructions)
        .contains(
            "未确认入口连接，只限制该连接的结论",
            "不豁免已给完整方法正文",
            "已知聚合填KNOWN.value",
            "不要把已知公式放入UNKNOWN.reason",
            "单位、运行实例和入口连接分别判断");

    for (OntologyUseKind kind :
        List.of(OntologyUseKind.LOCAL, OntologyUseKind.REFERENCE, OntologyUseKind.BUSINESS_BINDING)) {
      assertThat(bundle.get(kind).prepared().request().systemInstructions())
          .as("C-specific method duties must stay scoped to %s", kind)
          .doesNotContain(
              "未确认入口连接，只限制该连接的结论",
              "不豁免已给完整方法正文",
              "已知聚合填KNOWN.value",
              "不要把已知公式放入UNKNOWN.reason",
              "单位、运行实例和入口连接分别判断");
    }
  }

  @Test
  void graphRejectsUnknownAndDuplicateSelectionBeforeFactoryAssembly() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    OntologyTaskManifest.SingletonTask singleton = fixture.oldPlan().singletons().get(0);
    assertThatThrownBy(() -> manifest.expandSelection(List.of("missing"), List.of()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                manifest.expandSelection(
                    List.of(singleton.taskRef(), singleton.taskRef()), List.of()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> manifest.task("missing-task"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void preservesOldRequestFactoryV1HappyPathUnchanged() {
    var packet =
        new OntologyReadingProjector()
            .project(
                OntologyT03T04T05Fixture.corpus(
                    OntologyT03T04T05Fixture.javaEntry("old-v1-entry")),
                OntologyT03T04T05Fixture.singleton("old-v1-task", "old-v1-entry"));
    PreparedOntologyRequest oldPrepared =
        FACTORY.prepare(
            packet,
            FirstRoundInputs.none(),
            OntologyT03T04T05Fixture.profile(250_000, 777));
    assertThat(oldPrepared.request().taskId()).isEqualTo("old-v1-task");
    assertThat(oldPrepared.request().taskKind()).isEqualTo("SINGLE_ENTRY");
    assertThat(oldPrepared.request().systemInstructions())
        .contains("SINGLE_ENTRY", "outputSchema");
    assertThat(oldPrepared.schema().path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-response-v1");
    assertThat(oldPrepared.request().presentedUtf8Bytes()).isPositive();
  }

  @Test
  void narrowsComputationNavigationToActualNumericAndAggregateRoots() {
    OntologyUseTaskPlannerTest.Fixture fixture =
        OntologyUseTestFixture.p03ComputationNavigation();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task computation =
        tasksOf(manifest, OntologyUseKind.COMPUTATION).stream().findFirst().orElseThrow();

    PreparedOntologyUseRequest prepared =
        FACTORY.prepareUse(
            manifest,
            computation.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    JsonNode input = prepared.packet().input();
    JsonNode sourceSet = computation.recipe().path("sourceSet");
    String calculationRef =
        sourceRefForBodyContaining(sourceSet, "int calculate");
    String mechanicalRef =
        sourceRefForBodyContaining(sourceSet, "void assignOnly");
    String aggregateRef = sourceRefForBodyContaining(sourceSet, "SELECT SUM(");
    String resultMapRef = sourceRefForBodyContaining(sourceSet, "<resultMap");
    String includeRef =
        sourceRefForBodyContaining(sourceSet, "<sql id=\"columns\">");

    JsonNode methods = input.path("methodCandidates");
    assertThat(methods).hasSize(1);
    JsonNode method = methods.elements().next();
    assertThat(method.path("sourceRef").asText()).isEqualTo(calculationRef);
    assertThat(method.path("technicalContext").isObject()).isTrue();
    assertThat(method.path("technicalContext")).isNotEmpty();
    assertThat(method.has("physicalCall")).isFalse();
    assertThat(method.has("target")).isFalse();

    JsonNode queries = input.path("queryCandidates");
    assertThat(queries).hasSize(1);
    JsonNode query = queries.elements().next();
    assertThat(query.path("sourceRef").asText()).isEqualTo(aggregateRef);
    assertThat(query.path("technicalContext").isObject()).isTrue();
    assertThat(query.path("technicalContext")).isNotEmpty();
    assertThat(query.has("physicalCall")).isFalse();
    assertThat(query.has("target")).isFalse();

    assertThat(input.path("sourceUnits").findValuesAsText("unitRef"))
        .contains(calculationRef, aggregateRef, resultMapRef, includeRef);
    assertThat(input.path("bodyStore").findValuesAsText("text"))
        .anySatisfy(text -> assertThat(text).contains("int calculate"))
        .anySatisfy(text -> assertThat(text).contains("SELECT SUM("))
        .anySatisfy(text -> assertThat(text).contains("<resultMap"))
        .anySatisfy(text -> assertThat(text).contains("<sql id=\"columns\">"));
    assertThat(methods.findValuesAsText("sourceRef"))
        .containsExactly(calculationRef)
        .doesNotContain(mechanicalRef, resultMapRef, includeRef);
    assertThat(queries.findValuesAsText("sourceRef"))
        .containsExactly(aggregateRef)
        .doesNotContain(mechanicalRef, resultMapRef, includeRef);
  }

  @Test
  void retainsRelatedAggregateCallerAndDirectReturnArithmeticInComputationNavigation() {
    OntologyUseTaskPlannerTest.Fixture fixture =
        OntologyUseTestFixture.p03ComputationNavigationWithAggregateCaller();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<UseTaskManifest.Task> computations = tasksOf(manifest, OntologyUseKind.COMPUTATION);
    assertThat(computations).hasSize(1);
    UseTaskManifest.Task computation = computations.get(0);

    String callerUnit = unitRefForOriginal(fixture.materials(), "neutral.Calculator#readState");
    String mapperUnit =
        unitRefForOriginal(fixture.materials(), "neutral.CalculationMapper#aggregate");
    String statementUnit = unitRefForOriginal(fixture.materials(), "stmt-aggregate");
    JsonNode javaCall =
        linkByEndpoints(fixture.materials().input(), "JAVA_CALL", callerUnit, mapperUnit);
    JsonNode persistenceBinding =
        linkByEndpoints(
            fixture.materials().input(), "PERSISTENCE_BINDING", mapperUnit, statementUnit);
    assertThat(javaCall.path("resolution").asText()).isEqualTo("RESOLVED");
    assertThat(persistenceBinding.path("kind").asText()).isEqualTo("PERSISTENCE_BINDING");

    PreparedOntologyUseRequest prepared =
        FACTORY.prepareUse(
            manifest,
            computation.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    JsonNode input = prepared.packet().input();
    JsonNode sourceSet = computation.recipe().path("sourceSet");
    String callerRef = sourceRefForBodyContaining(sourceSet, "String readState");
    String directReturnRef = sourceRefForBodyContaining(sourceSet, "return count * 2");
    String mechanicalRef = sourceRefForBodyContaining(sourceSet, "void assignOnly");
    String mapperRef = sourceRefForBodyContaining(sourceSet, "Integer aggregate();");
    String queryRef = sourceRefForBodyContaining(sourceSet, "SELECT SUM(");

    JsonNode methods = input.path("methodCandidates");
    assertThat(methods).hasSize(2);
    assertThat(methods.findValuesAsText("sourceRef"))
        .containsExactlyInAnyOrder(callerRef, directReturnRef)
        .doesNotContain(mechanicalRef, mapperRef);
    methods.elements().forEachRemaining(
        method -> {
          assertThat(method.path("state").asText()).isEqualTo("LEXICAL_CANDIDATE");
          assertThat(method.path("coverage").asText()).isEqualTo("NOT_VERIFIED");
          assertThat(method.path("technicalContext").isObject()).isTrue();
          assertThat(method.has("physicalCall")).isFalse();
          assertThat(method.has("target")).isFalse();
        });

    JsonNode queries = input.path("queryCandidates");
    assertThat(queries).hasSize(1);
    JsonNode query = queries.elements().next();
    assertThat(query.path("sourceRef").asText()).isEqualTo(queryRef);
    assertThat(query.path("sourceRef").asText()).isEqualTo(statementUnit);
    assertThat(query.path("state").asText()).isEqualTo("LEXICAL_CANDIDATE");
    assertThat(query.path("coverage").asText()).isEqualTo("NOT_VERIFIED");
    assertThat(query.path("technicalContext").isObject()).isTrue();

    JsonNode callees = input.path("calleeCandidates");
    JsonNode javaCallee = null;
    for (JsonNode callee : callees) {
      if (javaCall.path("linkRef").asText().equals(callee.path("linkRef").asText())) {
        javaCallee = callee;
        break;
      }
    }
    assertThat(javaCallee).isNotNull();
    assertThat(javaCallee.path("fromUnitRef").asText()).isEqualTo(callerUnit);
    assertThat(javaCallee.path("toUnitRef").asText()).isEqualTo(mapperUnit);
    callees.elements().forEachRemaining(
        callee -> assertThat(callee.path("state").asText()).isEqualTo("NOT_VERIFIED"));

    assertThat(input.path("sourceUnits").findValuesAsText("unitRef"))
        .contains(callerRef, directReturnRef, mechanicalRef, mapperRef, queryRef);
    assertThat(input.path("bodyStore").findValuesAsText("text"))
        .anySatisfy(text -> assertThat(text).contains("String readState"))
        .anySatisfy(text -> assertThat(text).contains("return count * 2"))
        .anySatisfy(text -> assertThat(text).contains("void assignOnly"))
        .anySatisfy(text -> assertThat(text).contains("Integer aggregate();"))
        .anySatisfy(text -> assertThat(text).contains("SELECT SUM("));
  }

  @Test
  void retainsNumericComparisonCandidateWithoutSavedJavaCallAndKeepsFalseArithmeticContextOnly() {
    OntologyUseTaskPlannerTest.Fixture original =
        OntologyUseTestFixture.p03ComputationNavigationWithAggregateCaller();
    ObjectNode entry =
        ((ObjectNode)
                original
                    .corpus()
                    .entries()
                    .get("computation-navigation-caller-entry"))
            .deepCopy();
    ((ObjectNode) entry.path("java")).withArray("calls").removeAll();
    addFalseArithmeticContextMethod((ArrayNode) entry.path("java").path("methods"));

    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(
            original.corpus().sourceKey(),
            Map.of(entry.path("entryId").asText(), entry));
    OntologyUseMaterials materials = new OntologyReadingProjector().prepareUses(corpus);
    UseTaskManifest manifest =
        OntologyTaskPlanner.planUses(
            corpus, materials, OntologyUseTaskPlannerTest.profile());
    UseTaskManifest.Task computation =
        tasksOf(manifest, OntologyUseKind.COMPUTATION).stream().findFirst().orElseThrow();

    PreparedOntologyUseRequest prepared =
        FACTORY.prepareUse(
            manifest,
            computation.taskRef(),
            corpus,
            materials,
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    JsonNode input = prepared.packet().input();
    JsonNode sourceSet = computation.recipe().path("sourceSet");
    String callerRef = sourceRefForBodyContaining(sourceSet, "String readState");
    String directReturnRef = sourceRefForBodyContaining(sourceSet, "int doubleCount");
    String mechanicalRef = sourceRefForBodyContaining(sourceSet, "void assignOnly");
    String falseArithmeticRef = sourceRefForBodyContaining(sourceSet, "String textOnly");
    String mapperRef = sourceRefForBodyContaining(sourceSet, "Integer aggregate();");
    String queryRef = sourceRefForBodyContaining(sourceSet, "SELECT SUM(");

    JsonNode methods = input.path("methodCandidates");
    assertThat(methods).hasSize(2);
    assertThat(methods.findValuesAsText("sourceRef"))
        .containsExactlyInAnyOrder(callerRef, directReturnRef)
        .doesNotContain(mechanicalRef, falseArithmeticRef);
    JsonNode readState = null;
    for (JsonNode method : methods) {
      if (callerRef.equals(method.path("sourceRef").asText())) {
        readState = method;
        break;
      }
    }
    assertThat(readState).as("comparison caller remains a candidate").isNotNull();
    assertThat(readState.path("state").asText()).isEqualTo("LEXICAL_CANDIDATE");
    assertThat(readState.path("coverage").asText()).isEqualTo("NOT_VERIFIED");
    methods.elements().forEachRemaining(
        method -> {
          assertThat(method.path("state").asText()).isEqualTo("LEXICAL_CANDIDATE");
          assertThat(method.path("coverage").asText()).isEqualTo("NOT_VERIFIED");
        });

    assertThat(input.path("necessaryLinks"))
        .noneMatch(link -> "JAVA_CALL".equals(link.path("kind").asText()));
    assertThat(input.path("calleeCandidates"))
        .noneMatch(
            callee ->
                callerRef.equals(callee.path("fromUnitRef").asText())
                    && mapperRef.equals(callee.path("toUnitRef").asText()));
    assertThat(input.path("calleeCandidates"))
        .allSatisfy(
            callee -> assertThat(callee.path("state").asText()).isEqualTo("NOT_VERIFIED"));

    assertThat(input.path("sourceUnits").findValuesAsText("unitRef"))
        .contains(callerRef, directReturnRef, mechanicalRef, falseArithmeticRef, mapperRef, queryRef);
    assertThat(input.path("bodyStore").findValuesAsText("text"))
        .anySatisfy(text -> assertThat(text).contains("String readState"))
        .anySatisfy(text -> assertThat(text).contains("return count * 2"))
        .anySatisfy(text -> assertThat(text).contains("void assignOnly"))
        .anySatisfy(text -> assertThat(text).contains("@return\n */"))
        .anySatisfy(text -> assertThat(text).contains("return \"return count * 2\""))
        .anySatisfy(text -> assertThat(text).contains("Integer aggregate();"))
        .anySatisfy(text -> assertThat(text).contains("SELECT SUM("));
  }

  private static void addFalseArithmeticContextMethod(ArrayNode methods) {
    String body =
        "/**\n"
            + " * @return\n"
            + " */\n"
            + "String textOnly() {\n"
            + "  return \"return count * 2\";\n"
            + "}\n";
    methods
        .addObject()
        .put("methodKey", "neutral.Calculator#textOnly")
        .put("kind", "METHOD")
        .put("declaringType", "neutral.Calculator")
        .put("name", "textOnly")
        .put("declaredRole", "SERVICE")
        .put("returnTypeText", "String")
        .put("bodyPresent", true)
        .set("source", sourceForMethod("src/main/java/neutral/Calculator.java", body));
  }

  private static ObjectNode sourceForMethod(String path, String text) {
    return OntologyUseTestFixture.JSON.createObjectNode()
        .put("path", path)
        .put("startLine", 1)
        .put("endLine", 1 + (int) text.chars().filter(character -> character == '\n').count())
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", text.length())
        .put(
            "sha256",
            UseTaskManifest.sha256(ImmutableBytes.copyOf(text.getBytes(StandardCharsets.UTF_8))))
        .put("text", text);
  }

  private static UseTaskPlannerBundle prepareOneOfEachKind(
      OntologyUseTaskPlannerTest.Fixture fixture) {
    UseTaskPlannerBundle bundle = new UseTaskPlannerBundle();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    for (OntologyUseKind kind : OntologyUseKind.values()) {
      UseTaskManifest.Task task =
          manifest.tasks().stream().filter(value -> value.kind() == kind).findFirst().orElseThrow();
      bundle.put(task.kind(), prepareTask(fixture, manifest, task.taskRef(), new HashMap<>()));
    }
    return bundle;
  }

  private static Map<OntologyUseKind, PreparedOntologyUseRequest> prepareFourScopedProjectionRequests(
      OntologyUseTaskPlannerTest.Fixture fixture, OntologyRequestFactory factory) {
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    Map<OntologyUseKind, PreparedOntologyUseRequest> prepared =
        new java.util.EnumMap<>(OntologyUseKind.class);
    for (OntologyUseKind kind : List.of(OntologyUseKind.LOCAL, OntologyUseKind.COMPUTATION)) {
      UseTaskManifest.Task task =
          manifest.tasks().stream().filter(value -> value.kind() == kind).findFirst().orElseThrow();
      prepared.put(
          kind,
          prepareTask(
                  fixture,
                  manifest,
                  task.taskRef(),
                  new HashMap<>(),
                  fixture.materials(),
                  factory,
                  true)
              .prepared());
    }

    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.sourceSelectionCase(true);
    prepared.put(
        OntologyUseKind.REFERENCE,
        factory.prepareScopedRelationUse(
            reference.manifest(),
            reference.task().taskRef(),
            reference.fixture().corpus(),
            reference.fixture().materials(),
            reference.prerequisites(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity(),
            "a".repeat(64),
            "b".repeat(64),
            OntologyUseKind.REFERENCE,
            "urn:sourceanalysis:ontology-reference-response-v2"));
    prepared.put(
        OntologyUseKind.BUSINESS_BINDING,
        OntologyScopedBindingRequestTest.prepareBindingForProjection(factory));
    return Map.copyOf(prepared);
  }

  private static PreparedOntologyUseRequest prepareScoped(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      String taskRef,
      OntologyUsePrerequisites prerequisites,
      OntologyProfile profile,
      ObjectNode executionIdentity,
      OntologyUseMaterials materials,
      OntologyRequestFactory factory) {
    UseTaskManifest.Task task = manifest.task(taskRef);
    String scopeReceiptSha256 = "a".repeat(64);
    String finalTaskRefsSha256 = "b".repeat(64);
    return switch (task.kind()) {
      case LOCAL -> factory.prepareScopedLocalUse(
          manifest,
          taskRef,
          fixture.corpus(),
          materials,
          profile,
          executionIdentity,
          scopeReceiptSha256,
          finalTaskRefsSha256,
          OntologyUseKind.LOCAL,
          "urn:sourceanalysis:ontology-local-response-v1");
      case COMPUTATION -> factory.prepareScopedComputationUse(
          manifest,
          taskRef,
          fixture.corpus(),
          materials,
          profile,
          executionIdentity,
          scopeReceiptSha256,
          finalTaskRefsSha256,
          OntologyUseKind.COMPUTATION,
          "urn:sourceanalysis:ontology-computation-response-v1");
      case REFERENCE, BUSINESS_BINDING -> factory.prepareScopedRelationUse(
          manifest,
          taskRef,
          fixture.corpus(),
          materials,
          prerequisites,
          profile,
          executionIdentity,
          scopeReceiptSha256,
          finalTaskRefsSha256,
          task.kind(),
          task.kind() == OntologyUseKind.REFERENCE
              ? "urn:sourceanalysis:ontology-reference-response-v2"
              : "urn:sourceanalysis:ontology-business-binding-response-v2");
    };
  }

  private static PreparedOntologyUseRequest prepare(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      String taskRef,
      OntologyUsePrerequisites prerequisites,
      OntologyProfile profile,
      ObjectNode executionIdentity) {
    return prepare(
        fixture,
        manifest,
        taskRef,
        prerequisites,
        profile,
        executionIdentity,
        fixture.materials());
  }

  private static PreparedOntologyUseRequest prepare(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      String taskRef,
      OntologyUsePrerequisites prerequisites,
      OntologyProfile profile,
      ObjectNode executionIdentity,
      OntologyUseMaterials materials) {
    return FACTORY.prepareUse(
        manifest,
        taskRef,
        fixture.corpus(),
        materials,
        prerequisites,
        profile,
        executionIdentity);
  }

  private static PreparedTask prepareTask(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      String taskRef,
      Map<String, PreparedTask> preparedByRef) {
    return prepareTask(fixture, manifest, taskRef, preparedByRef, fixture.materials());
  }

  private static PreparedTask prepareTask(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      String taskRef,
      Map<String, PreparedTask> preparedByRef,
      OntologyUseMaterials materials) {
    return prepareTask(fixture, manifest, taskRef, preparedByRef, materials, FACTORY, false);
  }

  private static PreparedTask prepareTask(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      String taskRef,
      Map<String, PreparedTask> preparedByRef,
      OntologyUseMaterials materials,
      OntologyRequestFactory factory,
      boolean scoped) {
    PreparedTask cached = preparedByRef.get(taskRef);
    if (cached != null) return cached;
    UseTaskManifest.Task task = manifest.task(taskRef);
    List<PreparedTask> dependencies =
        task.dependencyTaskRefs().stream()
            .map(ref -> prepareTask(fixture, manifest, ref, preparedByRef, materials, factory, scoped))
            .toList();
    OntologyUsePrerequisites prerequisites =
        dependencies.isEmpty()
            ? OntologyUsePrerequisites.none()
            : OntologyUsePrerequisites.of(dependencies.stream().map(PreparedTask::snapshot).toList());
    OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
    ObjectNode executionIdentity = OntologyUseTestFixture.executionIdentity();
    PreparedOntologyUseRequest prepared = scoped
        ? prepareScoped(fixture, manifest, taskRef, prerequisites, profile, executionIdentity, materials, factory)
        : prepare(
            fixture, manifest, taskRef, prerequisites, profile, executionIdentity, materials);
    ObjectNode raw =
        scoped
            ? OntologyUseP06Fixture.validResponse(prepared)
            : validResponse(task, prepared.schema(), prepared.packet().input());
    OntologyUseResponse response = OntologyUseResponse.parse(bytes(raw), prepared.schema());
    ObjectNode snapshotDiagnostics =
        scoped
            ? OntologyUseTestFixture.JSON
                .createObjectNode()
                .put("fixture", "P06 neutral response; not a model result")
            : diagnostics(task.taskRef());
    List<OntologyRecordRef> snapshotValidReferences =
        scoped
            ? OntologyUseP06Fixture.minimumValidReferences(prepared, response)
            : validReferences(task, response, prepared.packet().input());
    PreparedTask result =
        new PreparedTask(
            task,
            prepared,
            response,
            new OntologyUsePrerequisites.Snapshot(
                task.taskRef(),
                task.kind(),
                response,
                snapshotDiagnostics,
                snapshotValidReferences),
            dependencies);
    preparedByRef.put(taskRef, result);
    return result;
  }

  private static MissingPageCase missingPageCase(
      String declaredPageSha, Map<String, String> verifiedFiles) {
    OntologySourceSupport support =
        OntologyUseMaterialPreparationTest.sourceSupport(verifiedFiles, List.of());
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    ObjectNode page =
        OntologyUseMaterialPreparationTest.missingKnownRequestPageEntry(
            "missing-page-request", declaredPageSha);
    page.put("sourceKey", sourceKey);
    ObjectNode backend = OntologyT03T04T05Fixture.javaEntry("backend-only-request");
    backend.put("sourceKey", sourceKey);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(
                sourceKey,
                Map.of(
                    page.path("entryId").asText(), page,
                    backend.path("entryId").asText(), backend))
            .withSourceSupport(support);
    OntologyUseMaterials materials = new OntologyReadingProjector().prepareUses(corpus);
    UseTaskManifest manifest =
        OntologyTaskPlanner.planUses(
            corpus, materials, OntologyUseTaskPlannerTest.profile());
    UseTaskManifest.Task pageLocal =
        tasksOf(manifest, OntologyUseKind.LOCAL).stream()
            .filter(task -> "PAGE_OPERATION".equals(task.recipe().path("rootRole").asText()))
            .findFirst()
            .orElseThrow();
    UseTaskManifest.Task backendLocal =
        tasksOf(manifest, OntologyUseKind.LOCAL).stream()
            .filter(task -> "BACKEND_OPERATION".equals(task.recipe().path("rootRole").asText()))
            .findFirst()
            .orElseThrow();
    return new MissingPageCase(corpus, materials, manifest, pageLocal, backendLocal);
  }

  private static ObjectNode sharedJavaEntry(
      String entryId, String methodKey, boolean bodyPresent) {
    ObjectNode entry = OntologyT03T04T05Fixture.javaEntry(entryId);
    ObjectNode java = (ObjectNode) entry.path("java");
    ArrayNode methods = (ArrayNode) java.path("methods");
    methods.remove(1);
    java.withArray("calls").removeAll();
    ObjectNode method = (ObjectNode) methods.get(0);
    method
        .put("methodKey", methodKey)
        .put("declaringType", "neutral.SharedCalculator")
        .put("name", "run")
        .put("bodyPresent", bodyPresent);
    if (!bodyPresent) ((ObjectNode) method.path("source")).put("text", "").put("lengthUtf16", 0);
    return entry;
  }

  private static String sourceRefForBodyContaining(JsonNode sourceSet, String marker) {
    for (JsonNode body : sourceSet.path("bodies")) {
      if (!body.path("text").asText().contains(marker)) continue;
      String bodyRef = body.path("bodyRef").asText();
      for (JsonNode unit : sourceSet.path("sourceUnits")) {
        if (bodyRef.equals(unit.path("bodyRef").asText())) {
          return unit.path("unitRef").asText();
        }
      }
    }
    throw new AssertionError("missing prepared source marker: " + marker);
  }

  private static String unitRefForOriginal(OntologyUseMaterials materials, String original) {
    for (JsonNode alias : materials.sourceMap().path("aliases").path("sourceUnits")) {
      if (original.equals(alias.path("original").asText())) {
        return alias.path("alias").asText();
      }
    }
    throw new AssertionError("missing P02 source-unit alias for: " + original);
  }

  private static JsonNode linkByEndpoints(
      JsonNode input, String kind, String fromUnitRef, String toUnitRef) {
    for (JsonNode link : input.path("necessaryLinks")) {
      if (kind.equals(link.path("kind").asText())
          && fromUnitRef.equals(link.path("fromUnitRef").asText())
          && toUnitRef.equals(link.path("toUnitRef").asText())) {
        return link;
      }
    }
    throw new AssertionError(
        "missing P02 link: " + kind + " " + fromUnitRef + " -> " + toUnitRef);
  }

  private static ObjectNode validResponse(
      UseTaskManifest.Task task, JsonNode schema, JsonNode preparedInput) {
    String taskRef = task.taskRef();
    ObjectNode response;
    switch (task.kind()) {
      case LOCAL ->
          response =
              OntologyUseContractTest.localResponse(
                  taskRef, new LinkedHashSet<>(schemaKeys(schema, "/properties/sourceObservations")));
      case REFERENCE -> {
        String variant = task.recipe().path("kindVariant").asText("SOURCE_SELECTION");
        response = OntologyUseContractTest.referenceResponse(taskRef, variant);
        remap(response, "entityChecks", schemaKeys(schema, "/properties/entityChecks"));
        remap(response, "typeCorrespondences", schemaKeys(schema, "/properties/typeCorrespondences"));
        if ("SOURCE_SELECTION".equals(variant)) {
          remap(response, "comparisons", schemaKeys(schema, "/properties/comparisons"));
        } else {
          remap(response, "linkResults", schemaKeys(schema, "/properties/linkResults"));
        }
      }
      case COMPUTATION -> {
        response = OntologyUseContractTest.computationResponse(taskRef, false);
        remap(response, "queryResults", schemaKeys(schema, "/properties/queryResults"));
        remap(response, "methodResults", schemaKeys(schema, "/properties/methodResults"));
        List<String> callees = objectKeys(preparedInput.path("calleeCandidates"));
        for (JsonNode method : response.path("methodResults")) {
          for (JsonNode call : method.path("calls")) {
            ArrayNode values = (ArrayNode) call.path("calleeCandidates");
            values.removeAll();
            if (!callees.isEmpty()) values.add(callees.get(0));
          }
        }
      }
      case BUSINESS_BINDING -> {
        String variant = task.recipe().path("kindVariant").asText("SOURCE_SELECTION");
        response =
            OntologyUseContractTest.businessResponse(
                taskRef, variant, "GENERAL_LINK".equals(variant) ? "LEFT" : "SOURCE");
      }
      default -> throw new AssertionError("unsupported test kind: " + task.kind());
    }
    rebindTransportFixture(response, preparedInput);
    ArrayNode readUses = (ArrayNode) response.path("scopeAssessment").path("readUseRefs");
    readUses.removeAll();
    task.useRefs().forEach(readUses::add);
    return response;
  }

  private static PreparedTask localDependencyByUse(PreparedTask prepared, String useRef) {
    return prepared.dependencies().stream()
        .filter(value -> value.task().kind() == OntologyUseKind.LOCAL)
        .filter(value -> useRef.equals(value.task().recipe().path("currentUseRef").asText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing LOCAL prerequisite for use " + useRef));
  }

  private static OntologyUsePrerequisites.Snapshot pendingSnapshot(
      PreparedTask prepared,
      Set<OntologyRecordRef> excluded,
      String modelingKind,
      String... diagnosticCodes) {
    assertThat(prepared.snapshot().validReferences()).containsAll(excluded);
    ObjectNode raw = prepared.response().toJson();
    if (modelingKind != null) {
      ((ObjectNode) raw.at("/ontology/entities/0")).put("modelingKind", modelingKind);
    }
    OntologyUseResponse response =
        OntologyUseResponse.parse(bytes(raw), prepared.prepared().schema());
    List<OntologyRecordRef> retained =
        prepared.snapshot().validReferences().stream()
            .filter(reference -> !excluded.contains(reference))
            .toList();
    return new OntologyUsePrerequisites.Snapshot(
        prepared.task().taskRef(),
        prepared.task().kind(),
        response,
        diagnosticsWithCodes(prepared.task().taskRef(), diagnosticCodes),
        retained);
  }

  private static ObjectNode diagnosticsWithCodes(String taskRef, String... codes) {
    ObjectNode result = diagnostics(taskRef);
    ArrayNode values = result.putArray("diagnostics");
    for (String code : codes) values.addObject().put("code", code);
    return result;
  }

  private static List<String> textArray(JsonNode value) {
    List<String> result = new ArrayList<>();
    value.forEach(item -> result.add(item.asText()));
    return result;
  }

  private static Set<OntologyRecordRef> pendingReferences(JsonNode input) {
    Set<OntologyRecordRef> result = new LinkedHashSet<>();
    for (JsonNode candidate : input.path("pendingReadingCandidates")) {
      result.add(recordFrom(candidate.path("ref")));
    }
    return result;
  }

  private static JsonNode pendingEntry(JsonNode input, OntologyRecordRef reference) {
    for (JsonNode candidate : input.path("pendingReadingCandidates")) {
      if (reference.equals(recordFrom(candidate.path("ref")))) return candidate;
    }
    throw new AssertionError("missing pending reading candidate: " + reference);
  }

  private static JsonNode comparisonForEndpoint(JsonNode comparisons, OntologyRecordRef endpoint) {
    for (JsonNode comparison : comparisons) {
      if (endpoint.toJson().equals(comparison.path("candidateCurrent"))) return comparison;
    }
    throw new AssertionError("missing fixed comparison endpoint: " + endpoint);
  }

  private static String addPendingEntityProcess(
      ObjectNode response, String comparisonKey, OntologyRecordRef pendingEntity) {
    ObjectNode currentDetails =
        (ObjectNode) response.path("comparisons").path(comparisonKey).path("currentDetails");
    ObjectNode process = currentDetails.withArray("processes").addObject();
    process.put("nature", "BUSINESS_INTERPRETATION");
    process.putArray("conditions");
    process.putArray("evidence");
    process.putArray("limitations").add("pending prior is only a reading candidate");
    process.put("businessName", "pending candidate process");
    process.put("purpose", "validator isolation fixture");
    process.put("scope", "fixed comparison fixture");
    ObjectNode step = process.putArray("steps").addObject();
    step.put("meaning", "pending prior entity is cited by a formal claim");
    step.putArray("entityRefs").add(pendingEntity.toJson());
    step.putArray("actionRefs");
    step.putArray("conditions");
    step.putArray("stateChanges");
    step.put("outcome", "must remain withheld");
    step.putArray("evidence");
    process.putArray("handoffRefs");
    process.putArray("transitions");
    process.putArray("entryConditions");
    process.putArray("exitConditions");
    process.put("result", "pending candidate only");
    process.putArray("gaps");
    return "/comparisons/"
        + pointerToken(comparisonKey)
        + "/currentDetails/processes/0";
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static OntologyRecordRef recordFrom(JsonNode value) {
    return new OntologyRecordRef(
        value.path("taskRef").asText(),
        value.path("category").asText(),
        value.path("path").asText());
  }

  private static OntologyRecordRef currentEntityRef(PreparedTask prepared) {
    List<OntologyRecordRef> currentEntities =
        prepared.snapshot().validReferences().stream()
            .filter(reference -> "entities".equals(reference.category()))
            .filter(
                reference -> {
                  JsonNode entity = prepared.snapshot().response().toJson().at(reference.path());
                  return "CURRENT".equals(entity.path("role").asText())
                      && ("BUSINESS_ENTITY".equals(entity.path("modelingKind").asText())
                          || "SUBTYPE".equals(entity.path("modelingKind").asText()));
                })
            .toList();
    assertThat(currentEntities).hasSize(1);
    return currentEntities.get(0);
  }

  private static void assertRejectsCorruptedResidualMembership(
      OntologyUseTaskPlannerTest.Fixture fixture,
      OntologyUseMaterials materials,
      UseTaskManifest manifest,
      UseTaskManifest.Task original,
      Consumer<ObjectNode> mutation) {
    ObjectNode recipe = original.recipe().deepCopy();
    mutation.accept(recipe);
    String taskRef =
        UseTaskManifest.taskRefFor(
            manifest.sourceKey(), original.kind(), original.entryIds(), original.useRefs(), recipe);
    UseTaskManifest.Task forged =
        new UseTaskManifest.Task(
            taskRef,
            original.kind(),
            original.entryIds(),
            original.useRefs(),
            original.dependencyTaskRefs(),
            recipe);
    List<UseTaskManifest.Task> tasks = new ArrayList<>(manifest.tasks());
    tasks.add(forged);
    JsonNode persisted = manifest.toJson();
    UseTaskManifest forgedManifest =
        new UseTaskManifest(
            manifest.sourceKey(),
            persisted.path("materialFingerprint").asText(),
            persisted.path("oldManifestFingerprint").asText(),
            tasks,
            Map.of(),
            Map.of());

    assertThatThrownBy(
            () ->
                prepareTask(
                    fixture, forgedManifest, forged.taskRef(), new HashMap<>(), materials))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageNotContaining("UNRESOLVED_USE_PAIR");
  }

  private static ArrayNode recordArray(Iterable<OntologyRecordRef> references) {
    ArrayNode result = OntologyUseTestFixture.JSON.createArrayNode();
    references.forEach(reference -> result.add(reference.toJson()));
    return result;
  }

  private static List<OntologyRecordRef> recordList(JsonNode values) {
    List<OntologyRecordRef> result = new ArrayList<>();
    values.forEach(value -> result.add(recordFrom(value)));
    return result;
  }

  private static List<String> schemaKeys(JsonNode schema, String objectPath) {
    return OntologyUseTestFixture.fieldNames(schema.at(objectPath + "/properties"));
  }

  private static List<String> objectKeys(JsonNode object) {
    return OntologyUseTestFixture.fieldNames(object);
  }

  private static List<OntologyRecordRef> validReferences(
      UseTaskManifest.Task task, OntologyUseResponse response, JsonNode preparedInput) {
    if (task.kind() != OntologyUseKind.LOCAL) return List.of();
    ObjectNode json = response.toJson();
    List<OntologyRecordRef> result = new ArrayList<>();
    if (json.path("ontology").path("entities").path(0).isObject()) {
      result.add(new OntologyRecordRef(task.taskRef(), "entities", "/ontology/entities/0"));
    }
    JsonNode firstUnit = preparedInput.path("sourceUnits").path(0);
    String sourceRef = firstUnit.path("unitRef").asText();
    String bodyRef = firstUnit.path("bodyRef").asText();
    JsonNode body = bodyByRef(preparedInput, bodyRef);
    JsonNode observations = json.path("sourceObservations");
    observations.fieldNames().forEachRemaining(selectionKey -> {
      JsonNode evidence = observations.path(selectionKey).path("evidence").path(0);
      assertThat(evidence.path("sourceRef").asText()).isEqualTo(sourceRef);
      assertThat(evidence.path("quote").asText()).isEqualTo(body.path("text").asText());
      result.add(
          new OntologyRecordRef(
              task.taskRef(),
              "sourceObservations",
              "/sourceObservations/"
                  + selectionKey.replace("~", "~0").replace("/", "~1")));
    });
    return List.copyOf(result);
  }

  private static void rebindTransportFixture(ObjectNode response, JsonNode preparedInput) {
    JsonNode firstUnit = preparedInput.path("sourceUnits").path(0);
    if (!firstUnit.isObject() || firstUnit.path("unitRef").asText().isBlank()) {
      throw new AssertionError("prepared source fixture has no actual source unit");
    }
    String sourceRef = firstUnit.path("unitRef").asText();
    String bodyRef = firstUnit.path("bodyRef").asText();
    JsonNode bodies = preparedInput.has("bodyStore")
        ? preparedInput.path("bodyStore")
        : preparedInput.path("bodies");
    JsonNode body = null;
    for (JsonNode candidate : bodies) {
      if (bodyRef.equals(candidate.path("bodyRef").asText())) {
        body = candidate;
        break;
      }
    }
    if (body == null || body.path("text").asText().isBlank()) {
      throw new AssertionError("prepared source fixture has no actual body text");
    }
    String quote = body.path("text").asText();
    rebindTransportFields(response, sourceRef, quote);
    assertTransportFields(response, sourceRef, quote);
  }

  private static void rebindTransportFields(JsonNode node, String sourceRef, String quote) {
    if (node instanceof ObjectNode object) {
      if (object.path("sourceRef").isTextual()) object.put("sourceRef", sourceRef);
      if (object.path("quote").isTextual()) object.put("quote", quote);
      if (object.path("scopeExpression").isTextual()) {
        object.put("scopeExpression", "prepared-source:" + sourceRef);
      }
      object.fields().forEachRemaining(entry -> rebindTransportFields(entry.getValue(), sourceRef, quote));
    } else if (node.isArray()) {
      node.forEach(child -> rebindTransportFields(child, sourceRef, quote));
    }
  }

  private static void assertTransportFields(JsonNode node, String sourceRef, String quote) {
    if (node instanceof ObjectNode object) {
      if (object.path("sourceRef").isTextual()) {
        assertThat(object.path("sourceRef").asText()).isEqualTo(sourceRef);
      }
      if (object.path("quote").isTextual()) {
        assertThat(object.path("quote").asText()).isEqualTo(quote);
      }
      object.fields().forEachRemaining(entry -> assertTransportFields(entry.getValue(), sourceRef, quote));
    } else if (node.isArray()) {
      node.forEach(child -> assertTransportFields(child, sourceRef, quote));
    }
  }

  private static void remap(ObjectNode response, String field, List<String> targetKeys) {
    JsonNode existing = response.path(field);
    ObjectNode result = OntologyUseTestFixture.JSON.createObjectNode();
    List<String> sourceKeys = OntologyUseTestFixture.fieldNames(existing);
    for (int index = 0; index < targetKeys.size(); index++) {
      if (sourceKeys.isEmpty()) break;
      result.set(targetKeys.get(index), existing.path(sourceKeys.get(index % sourceKeys.size())).deepCopy());
    }
    response.set(field, result);
  }

  private static OntologyUsePrerequisites.Snapshot snapshotWithEntityModelingKind(
      PreparedTask prepared, String modelingKind) {
    ObjectNode raw = prepared.response().toJson();
    ((ObjectNode) raw.at("/ontology/entities/0")).put("modelingKind", modelingKind);
    OntologyUseResponse response =
        OntologyUseResponse.parse(bytes(raw), prepared.prepared().schema());
    return new OntologyUsePrerequisites.Snapshot(
        prepared.task().taskRef(),
        prepared.task().kind(),
        response,
        diagnostics(prepared.task().taskRef()),
        prepared.snapshot().validReferences());
  }

  private static ObjectNode rowByKey(JsonNode rows, String keyField, String key) {
    for (JsonNode row : rows) {
      if (key.equals(row.path(keyField).asText()) && row instanceof ObjectNode object) {
        return object;
      }
    }
    throw new AssertionError("missing row " + keyField + "=" + key);
  }

  private static OntologyUseMaterials materialsWithAdditionalPeerBackendLocal(
      OntologyUseMaterials original) {
    ObjectNode input = original.input();
    ObjectNode sourceMap = original.sourceMap();
    String peerUseRef =
        input.path("useInventory").findValuesAsText("useKey").stream()
            .filter(
                useRef ->
                    sourceMap.path("aliases").path("uses").findValuesAsText("alias").contains(useRef))
            .filter(useRef -> "BACKEND_OPERATION".equals(rowByKey(input.path("useInventory"), "useKey", useRef).path("role").asText()))
            .filter(useRef -> aliasEntryId(sourceMap, "uses", useRef).equals("entry-peer"))
            .findFirst()
            .orElseThrow();
    String peerUnitRef =
        sourceMap.path("aliases").path("sourceUnits").findValuesAsText("alias").stream()
            .filter(unitRef -> "entry-peer".equals(aliasEntryId(sourceMap, "sourceUnits", unitRef)))
            .filter(
                unitRef ->
                    "BACKEND_IMPLEMENTATION".equals(
                        rowByKey(input.path("sourceUnits"), "unitRef", unitRef).path("role").asText()))
            .findFirst()
            .orElseThrow();

    String additionalUseRef = "U-ambiguous-peer-backend";
    String additionalUnitRef = "S-ambiguous-peer-backend";
    ObjectNode additionalUse =
        rowByKey(input.path("useInventory"), "useKey", peerUseRef).deepCopy();
    additionalUse.put("useKey", additionalUseRef);
    input.withArray("useInventory").add(additionalUse);
    sourceMap
        .with("aliases")
        .withArray("uses")
        .addObject()
        .put("alias", additionalUseRef)
        .put("original", "entry-peer:additional-backend")
        .put("entryId", "entry-peer");

    ObjectNode additionalUnit = rowByKey(input.path("sourceUnits"), "unitRef", peerUnitRef).deepCopy();
    additionalUnit.put("unitRef", additionalUnitRef);
    additionalUnit.putArray("useRefs").add(additionalUseRef);
    additionalUnit.putArray("selectionRefs");
    input.withArray("sourceUnits").add(additionalUnit);
    sourceMap
        .with("aliases")
        .withArray("sourceUnits")
        .addObject()
        .put("alias", additionalUnitRef)
        .put("original", "entry-peer:additional-backend")
        .put("entryId", "entry-peer");
    return new OntologyUseMaterials(
        original.sourceKey(), input, original.organizationReceipt(), sourceMap);
  }

  private static String aliasEntryId(ObjectNode sourceMap, String group, String alias) {
    for (JsonNode row : sourceMap.path("aliases").path(group)) {
      if (alias.equals(row.path("alias").asText())) return row.path("entryId").asText();
    }
    throw new AssertionError("missing source-map alias: " + group + ":" + alias);
  }

  private static void assertRejectsForgedSourceSet(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task original,
      Consumer<ObjectNode> mutation) {
    UseTaskManifest forged = manifestWithMutatedSourceSet(manifest, original, mutation);
    Set<String> originalTaskRefs =
        manifest.tasks().stream().map(UseTaskManifest.Task::taskRef).collect(java.util.stream.Collectors.toSet());
    List<UseTaskManifest.Task> appendedTasks =
        forged.tasks().stream()
            .filter(task -> task.kind() == original.kind())
            .filter(task -> !originalTaskRefs.contains(task.taskRef()))
            .toList();
    assertThat(appendedTasks).hasSize(1);
    UseTaskManifest.Task forgedTask =
        appendedTasks.get(0);
    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    forged,
                    forgedTask.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    OntologyUsePrerequisites.none(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("SOURCE_SET_MISMATCH");
  }

  private static UseTaskManifest manifestWithMutatedSourceSet(
      UseTaskManifest manifest,
      UseTaskManifest.Task original,
      Consumer<ObjectNode> mutation) {
    ObjectNode recipe = original.recipe();
    mutation.accept((ObjectNode) recipe.path("sourceSet"));
    String taskRef =
        UseTaskManifest.taskRefFor(
            manifest.sourceKey(), original.kind(), original.entryIds(), original.useRefs(), recipe);
    UseTaskManifest.Task forged =
        new UseTaskManifest.Task(
            taskRef,
            original.kind(),
            original.entryIds(),
            original.useRefs(),
            original.dependencyTaskRefs(),
            recipe);
    List<UseTaskManifest.Task> tasks = new ArrayList<>(manifest.tasks());
    tasks.add(forged);
    JsonNode persisted = manifest.toJson();
    return new UseTaskManifest(
        manifest.sourceKey(),
        persisted.path("materialFingerprint").asText(),
        persisted.path("oldManifestFingerprint").asText(),
        tasks,
        Map.of(),
        Map.of());
  }

  private static String expectedFingerprintIncludingPresentedPrompt(
      UseTaskManifest manifest,
      PreparedOntologyUseRequest prepared,
      OntologyUsePrerequisites prerequisites,
      OntologyProfile profile,
      ObjectNode executionIdentity) {
    return expectedFingerprint(
        manifest,
        prepared,
        prerequisites,
        profile,
        executionIdentity,
        prepared.request().presentedPrompt(),
        true);
  }

  private static String expectedFingerprintWithChangedPresentedPrompt(
      UseTaskManifest manifest,
      PreparedOntologyUseRequest prepared,
      OntologyUsePrerequisites prerequisites,
      OntologyProfile profile,
      ObjectNode executionIdentity,
      String presentedPrompt) {
    return expectedFingerprint(
        manifest,
        prepared,
        prerequisites,
        profile,
        executionIdentity,
        presentedPrompt,
        true);
  }

  private static String expectedFingerprintWithoutPresentedPrompt(
      UseTaskManifest manifest,
      PreparedOntologyUseRequest prepared,
      OntologyUsePrerequisites prerequisites,
      OntologyProfile profile,
      ObjectNode executionIdentity) {
    return expectedFingerprint(
        manifest, prepared, prerequisites, profile, executionIdentity, null, false);
  }

  private static String expectedFingerprint(
      UseTaskManifest manifest,
      PreparedOntologyUseRequest prepared,
      OntologyUsePrerequisites prerequisites,
      OntologyProfile profile,
      ObjectNode executionIdentity,
      String presentedPrompt,
      boolean includePresentedPrompt) {
    ObjectNode value = OntologyUseTestFixture.JSON.createObjectNode();
    value.put("fingerprintDomain", "ontology-use-request-fingerprint-v2");
    value.put("manifestCanonicalSha256", manifest.canonicalSha256());
    ObjectNode task = value.putObject("task");
    task.put("taskRef", prepared.packet().task().taskRef());
    task.put("kind", prepared.packet().task().kind().name());
    ArrayNode entryIds = task.putArray("entryIds");
    prepared.packet().task().entryIds().forEach(entryIds::add);
    ArrayNode useRefs = task.putArray("useRefs");
    prepared.packet().task().useRefs().forEach(useRefs::add);
    ArrayNode dependencies = task.putArray("dependencyTaskRefs");
    prepared.packet().task().dependencyTaskRefs().forEach(dependencies::add);
    task.set("recipe", prepared.packet().task().recipe());
    value.set("input", prepared.packet().input());
    value.set("sourceMap", prepared.packet().sourceMap());
    value.set("organizationReceipt", prepared.packet().organizationReceipt());
    value.set("prerequisites", prerequisites.toJson());
    ObjectNode prompts = value.putObject("prompts");
    prompts.put(
        "common",
        OntologyUseTestFixture.resource("prompts/evidence-ontology/use-first-v1/common.zh.txt"));
    prompts.put("kind", OntologyUseTestFixture.resource(promptPath(prepared.packet().task().kind())));
    prompts.put(
        "output",
        OntologyUseTestFixture.resource("prompts/evidence-ontology/use-first-v1/output-contract.zh.txt"));
    value.set("schema", prepared.schema());
    value.set("profile", profileJson(profile));
    value.set("executionIdentity", executionIdentity);
    if (includePresentedPrompt) value.put("presentedPrompt", presentedPrompt);
    return UseTaskManifest.sha256(new CanonicalJsonCodec().encodeCanonical(value));
  }

  private static String promptPath(OntologyUseKind kind) {
    String name =
        kind.name().toLowerCase(java.util.Locale.ROOT).replace("business_binding", "business-binding");
    return "prompts/evidence-ontology/use-first-v1/" + name + ".zh.txt";
  }

  private static ObjectNode profileJson(OntologyProfile profile) {
    ObjectNode value = OntologyUseTestFixture.JSON.createObjectNode();
    value.set("excludedMethodKeys", sortedArray(profile.excludedMethodKeys()));
    value.put("excludeConstructors", profile.excludeConstructors());
    value.set("excludedPathFragments", sortedArray(profile.excludedPathFragments()));
    value.put("ratioNumerator", profile.ratioNumerator());
    value.put("ratioDenominator", profile.ratioDenominator());
    value.put("minimumCommonFeatures", profile.minimumCommonFeatures());
    value.put("maxSpecificFrequency", profile.maxSpecificFrequency());
    value.put("maxModelInputBytes", profile.maxModelInputBytes());
    value.put("maxModelOutputBytes", profile.maxModelOutputBytes());
    value.set("specificMethodPathFragments", sortedArray(profile.specificMethodPathFragments()));
    return value;
  }

  private static ArrayNode sortedArray(Set<String> values) {
    ArrayNode result = OntologyUseTestFixture.JSON.createArrayNode();
    values.stream().sorted().forEach(result::add);
    return result;
  }

  private static OntologyUsePrerequisites.Snapshot unavailableCurrent(
      PreparedTask prepared, boolean generalOnly) {
    ObjectNode raw = prepared.response().toJson();
    ArrayNode entities = (ArrayNode) raw.path("ontology").path("entities");
    if (generalOnly) {
      for (JsonNode entity : entities) ((ObjectNode) entity).put("role", "GENERAL");
    } else {
      entities.removeAll();
      ((ObjectNode) raw.path("categoryDisposition").path("entities"))
          .put("state", "NOT_FOUND");
    }
    OntologyUseResponse response =
        OntologyUseResponse.parse(bytes(raw), prepared.prepared().schema());
    return new OntologyUsePrerequisites.Snapshot(
        prepared.task().taskRef(),
        prepared.task().kind(),
        response,
        diagnostics(prepared.task().taskRef()),
        prepared.snapshot().validReferences());
  }

  private static JsonNode findSnapshot(JsonNode snapshots, String taskRef) {
    for (JsonNode snapshot : snapshots) {
      if (taskRef.equals(snapshot.path("taskRef").asText())) return snapshot;
    }
    throw new AssertionError("missing prerequisite snapshot: " + taskRef);
  }

  private static ObjectNode diagnostics(String taskRef) {
    return OntologyUseTestFixture.JSON.createObjectNode().put("marker", "diagnostic-" + taskRef);
  }

  private static ImmutableBytes bytes(ObjectNode value) {
    return ImmutableBytes.copyOf(value.toString().getBytes(StandardCharsets.UTF_8));
  }

  private static List<UseTaskManifest.Task> tasksOf(
      UseTaskManifest manifest, OntologyUseKind kind) {
    return manifest.tasks().stream().filter(task -> task.kind() == kind).toList();
  }

  private static UseTaskManifest.Task sourceSelectionTask(UseTaskManifest manifest) {
    return tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
        .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
        .findFirst()
        .orElseThrow();
  }

  private static UseTaskManifest.Task bindingWithComputation(UseTaskManifest manifest) {
    return tasksOf(manifest, OntologyUseKind.BUSINESS_BINDING).stream()
        .filter(task -> task.recipe().path("computationTaskRefs").size() == 1)
        .findFirst()
        .orElseThrow();
  }

  private static Set<String> unitRefs(JsonNode input) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode unit : input.path("sourceUnits")) result.add(unit.path("unitRef").asText());
    return result;
  }

  private static Set<String> bodyRefs(JsonNode input) {
    Set<String> result = new LinkedHashSet<>();
    JsonNode bodies = input.has("bodyStore") ? input.path("bodyStore") : input.path("bodies");
    for (JsonNode body : bodies) result.add(body.path("bodyRef").asText());
    return result;
  }

  private static JsonNode bodyByRef(JsonNode input, String bodyRef) {
    JsonNode bodies = input.has("bodyStore") ? input.path("bodyStore") : input.path("bodies");
    for (JsonNode body : bodies) {
      if (bodyRef.equals(body.path("bodyRef").asText())) return body;
    }
    throw new AssertionError("missing body fixture: " + bodyRef);
  }

  private static final class UseTaskPlannerBundle extends HashMap<OntologyUseKind, PreparedTask> {
    private static final long serialVersionUID = 1L;

    List<PreparedTask> valuesInStableOrder() {
      return OntologyUseKind.values().length == size() ?
          List.of(get(OntologyUseKind.LOCAL), get(OntologyUseKind.REFERENCE),
              get(OntologyUseKind.COMPUTATION), get(OntologyUseKind.BUSINESS_BINDING)) :
          List.copyOf(values());
    }
  }

  private record PreparedTask(
      UseTaskManifest.Task task,
      PreparedOntologyUseRequest prepared,
      OntologyUseResponse response,
      OntologyUsePrerequisites.Snapshot snapshot,
      List<PreparedTask> dependencies) {
    PreparedTask byTaskRef(String taskRef) {
      if (task.taskRef().equals(taskRef)) return this;
      for (PreparedTask dependency : dependencies) {
        try {
          return dependency.byTaskRef(taskRef);
        } catch (IllegalArgumentException ignored) {
          // Search the remaining actual dependency branches.
        }
      }
      throw new IllegalArgumentException("unknown prepared task: " + taskRef);
    }

    public List<PreparedTask> dependencies() {
      return dependencies;
    }

    OntologyUsePrerequisites.Snapshot snapshotWithMarker(String marker) {
      ObjectNode raw = response.toJson();
      ArrayNode limitations = (ArrayNode) raw.path("scopeAssessment").path("limitations");
      if (limitations.isEmpty()) limitations.add("neutral fixture only");
      limitations.set(0, OntologyUseTestFixture.JSON.getNodeFactory().textNode(marker));
      OntologyUseResponse changed =
          OntologyUseResponse.parse(bytes(raw), prepared.schema());
      return new OntologyUsePrerequisites.Snapshot(
          task.taskRef(), task.kind(), changed, diagnostics(task.taskRef()), snapshot.validReferences());
    }

    OntologyUsePrerequisites prerequisites() {
      return dependencies.isEmpty()
          ? OntologyUsePrerequisites.none()
          : OntologyUsePrerequisites.of(dependencies.stream().map(PreparedTask::snapshot).toList());
    }
  }

  private record MissingPageCase(
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      UseTaskManifest manifest,
      UseTaskManifest.Task pageLocal,
      UseTaskManifest.Task backendLocal) {}
}
