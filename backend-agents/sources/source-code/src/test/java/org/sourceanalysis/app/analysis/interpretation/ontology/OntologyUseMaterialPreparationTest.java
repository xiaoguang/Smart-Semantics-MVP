package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendToolIdentity;
import org.sourceanalysis.app.analysis.discovery.frontend.NodeFrontendSyntaxTool;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/**
 * P02 behavior contract for the formal source-first use-material branch.
 *
 * <p>These tests call the frozen {@code prepareUses} API directly and keep its program-side
 * receipt/source-map details separate from the model-facing input.
 */
class OntologyUseMaterialPreparationTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String SOURCE_KEY = "snapshot-neutral";
  private static final String PAGE_PATH = "src/main/web/ReservationPage.vue";
  private static final String JAVA_PATH = "src/main/java/neutral/ReservationService.java";
  private static final String SUPPORT_PATH = "src/main/web/ReservationFields.js";
  private static final String JAVA_SUPPORT_PATH =
      "src/main/java/neutral/ReservationDefaults.java";
  private static final String OPAQUE_JAVA_PATH =
      "src/main/java/neutral/NativeMapper.java";
  private static final String JAVA_SUPPORT_BODY =
      "final class ReservationDefaults { static int limit() { return 10; } }\n";
  private static final String JAVA_METHOD_KEY = "neutral.ReservationService#calculate(String)";

  private final OntologyReadingProjector projector = new OntologyReadingProjector();

  @Test
  void retainsCandidateRequestRootsWhenPageContextsAreEmptyAndKeepsBackendOnlyOperation() {
    ObjectNode frontend = frontendEntry("frontend-request-root");
    ObjectNode frontendNode = frontend.with("frontend");
    frontendNode.withArray("pageContexts").removeAll();
    ArrayNode candidateUses = frontendNode.withArray("candidateRequestUses");
    ObjectNode request = (ObjectNode) candidateUses.get(0).get("request");
    request
        .put("pagePath", PAGE_PATH)
        .put("instanceKey", "ReservationPage#default")
        .put("requestId", "request-real-root")
        .put("resolvedPath", "/reservation/submit");

    ObjectNode backend = javaEntry("backend-only-entry");
    ObjectNode input = prepare(frontend, backend).input();

    JsonNode requestRoot = rowContaining(input.path("useInventory"), "request-real-root");
    assertThat(requestRoot).isNotNull();
    assertThat(requestRoot.toString())
        .contains("ReservationPage#default", PAGE_PATH, "/reservation/submit", "UNRESOLVED_REQUEST");

    JsonNode backendOperation = rowContaining(input.path("useInventory"), "BACKEND_OPERATION");
    assertThat(backendOperation).isNotNull();
    assertThat(input.path("useInventory").toString()).contains("request-real-root");
  }

  @Test
  void sourceAlignedPreparationPreservesConfirmedNestedRequestAndPageContext() {
    ObjectNode entry = frontendEntry("confirmed-nested-request-entry");
    entry.put("schemaVersion", "entry-evidence-v2");
    ObjectNode frontend = entry.with("frontend");
    ArrayNode candidates = frontend.withArray("candidateRequestUses");
    ObjectNode confirmed = ((ObjectNode) candidates.get(0)).deepCopy();
    confirmed.remove(List.of("candidateEntryIds", "reason"));
    confirmed.put("resolution", "MATCHED_UNIQUE");
    ObjectNode request = confirmed.with("request");
    request
        .put("requestId", "request-confirmed-real-id")
        .put("instanceKey", "ReservationPage#confirmed")
        .put("httpMethod", "PATCH")
        .put("rawUrlExpression", "reserveApi.confirm(selectedId, form)")
        .put("resolvedPath", "/reservation/confirm");
    request.withArray("argumentBindings").removeAll();
    request
        .withArray("argumentBindings")
        .addObject()
        .put("disposition", "PASSED")
        .put("expression", "selectedId")
        .put("parameterIndex", 0)
        .put("parameterName", "reservationId");

    ObjectNode context =
        JSON.createObjectNode()
            .put("contextId", "confirmed-page-context")
            .put("instanceKey", "ReservationPage#confirmed")
            .put("pagePath", PAGE_PATH)
            .put("sourceSha256", sha256("const submit = (form) => form;\n"));
    context.putArray("requestIds").add("request-confirmed-real-id");
    context.putArray("requestConditions");
    context.putArray("sourceUnits");
    context.putArray("observations");
    confirmed.withArray("pageContexts").add(context.path("contextId").asText());
    frontend.withArray("pageContexts").add(context);
    frontend.withArray("requestUses").add(confirmed);
    String secondPage = "const cancel = (id) => id;\n";
    String secondPath = "src/pages/Cancel.vue";
    String secondSha = sha256(secondPage);
    addUnit(frontend.withArray("units"), "unit-cancel", secondPath, secondSha, "FUNCTION",
        secondPage, secondPage, 0);
    ObjectNode second = confirmed.deepCopy();
    second.withArray("sourceUnitIds").removeAll().add("unit-cancel");
    second.withArray("pageContexts").removeAll();
    ObjectNode secondRequest = second.with("request");
    secondRequest.put("requestId", "request-cancel-real-id").put("pagePath", secondPath)
        .put("sourceSha256", secondSha).put("instanceKey", "CancelPage#cancel")
        .put("httpMethod", "DELETE").put("rawUrlExpression", "cancelApi.remove(cancelId)");
    secondRequest.withArray("argumentBindings").removeAll().addObject()
        .put("disposition", "PASSED").put("expression", "cancelId")
        .put("parameterIndex", 0).put("parameterName", "cancelId");
    frontend.withArray("requestUses").add(second);
    candidates.removeAll();

    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(SOURCE_KEY, Map.of(entry.path("entryId").asText(), entry));
    OntologyUseMaterials materials =
        new OntologyUseMaterialPreparer(actualProjectionSyntaxTool()).prepareSourceAlignedV2(corpus);
    ObjectNode input = materials.input();
    JsonNode requestUse = rowsWithRole(input.path("useInventory"), "PAGE_OPERATION").get(0);
    JsonNode contextInventory =
        rowWithJsonPointer(
            materials.organizationReceipt().path("originalInventory"), "/frontend/pageContexts/0");

    assertThat(requestUse.path("requestId").asText()).isEqualTo("request-confirmed-real-id");
    assertThat(requestUse.path("pagePath").asText()).isEqualTo(PAGE_PATH);
    assertThat(requestUse.path("instanceKey").asText()).isEqualTo("ReservationPage#confirmed");
    assertThat(requestUse.path("httpMethod").asText()).isEqualTo("PATCH");
    assertThat(requestUse.path("rawUrlExpression").asText())
        .isEqualTo("reserveApi.confirm(selectedId, form)");
    assertThat(requestUse.path("argumentBindings").path(0).path("parameterName").asText())
        .isEqualTo("reservationId");
    assertThat(requestUse.path("resolution").asText()).isEqualTo("MATCHED_UNIQUE");
    assertThat(requestUse.has("candidateState")).isFalse();
    JsonNode secondUse = rowsWithRole(input.path("useInventory"), "PAGE_OPERATION").get(1);
    assertThat(secondUse.path("requestId").asText()).isEqualTo("request-cancel-real-id");
    assertThat(secondUse.path("pagePath").asText()).isEqualTo(secondPath);
    assertThat(secondUse.path("argumentBindings").path(0).path("parameterName").asText())
        .isEqualTo("cancelId");
    assertThat(contextInventory).isNotNull();
    assertThat(textValues(contextInventory.path("targetSourceRefs")))
        .contains(requestUse.path("useKey").asText());
    UseTaskManifest manifest = OntologyUseTaskPlanner.plan(
        corpus, materials, OntologyUseTaskPlannerTest.profile());
    OntologyRequestFactory factory = new OntologyRequestFactory(
        OntologyRequestFactory.SCOPED_PROJECTION_V1, OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2);
    for (JsonNode expectedUse : List.of(requestUse, secondUse)) {
      UseTaskManifest.Task task = manifest.tasks().stream()
          .filter(item -> item.kind() == OntologyUseKind.LOCAL
              && item.useRefs().contains(expectedUse.path("useKey").asText()))
          .findFirst().orElseThrow();
      PreparedOntologyUseRequest prepared = factory.prepareScopedLocalUse(
          manifest, task.taskRef(), corpus, materials, OntologyUseTaskPlannerTest.profile(),
          OntologyUseTestFixture.executionIdentity(), "a".repeat(64), "b".repeat(64),
          OntologyUseKind.LOCAL, "urn:sourceanalysis:ontology-local-response-v1");
      String modelInput = new String(prepared.request().untrustedInputJson().copyToByteArray(),
          StandardCharsets.UTF_8);
      assertThat(modelInput).contains(expectedUse.path("requestId").asText(),
          expectedUse.path("pagePath").asText(),
          expectedUse.path("argumentBindings").path(0).path("parameterName").asText(),
          expectedUse == requestUse ? "const submit" : "const cancel");
    }
    JsonNode legacyUse = rowsWithRole(
        prepareSourceAlignedReflectively(corpus).input().path("useInventory"), "PAGE_OPERATION").get(0);
    assertThat(legacyUse.path("requestId").asText()).isNotEqualTo("request-confirmed-real-id");
  }

  @Test
  void savedFrontendKeepsPageMembershipWithoutRelabellingInstancesOrWeakeningNativeChecks() {
    ObjectNode entry = frontendEntry("saved-page-membership");
    entry.put("schemaVersion", OntologyMaterialAdapter.SAVED_FRONTEND_ENTRY_SCHEMA);
    ObjectNode frontend = entry.with("frontend");
    ObjectNode candidate = (ObjectNode) frontend.withArray("candidateRequestUses").get(0);
    String requestId = candidate.at("/request/requestId").asText();
    ObjectNode context = frontend.withArray("pageContexts").addObject()
        .put("contextId", "saved-page").put("pagePath", PAGE_PATH)
        .put("sourceSha256", candidate.at("/request/sourceSha256").asText())
        .put("instanceKey", "ReservationPage#selection");
    context.putArray("requestIds").add(requestId).add("another-entry-request");
    context.putArray("sourceUnits");context.putArray("observations");context.putArray("requestConditions");
    candidate.withArray("pageContexts").add("saved-page");
    var preparer = new OntologyUseMaterialPreparer(actualProjectionSyntaxTool());
    var saved = preparer.prepareSourceAlignedV2(new OntologyEvidenceCorpus(SOURCE_KEY, Map.of("saved-page-membership", entry)));
    assertThat(saved.input().path("technicalGaps").toString()).doesNotContain("REQUEST_PAGE_IDENTITY_MISMATCH");
    assertThat(saved.organizationReceipt().toString()).contains("SAVED_PAGE_REQUEST_MEMBERSHIP");
    assertThat(context.path("instanceKey").asText()).isEqualTo("ReservationPage#selection");
    entry.put("schemaVersion", "entry-evidence-v2");
    var modern = preparer.prepareSourceAlignedV2(new OntologyEvidenceCorpus(SOURCE_KEY, Map.of("saved-page-membership", entry)));
    assertThat(modern.input().path("technicalGaps").toString()).contains("REQUEST_PAGE_IDENTITY_MISMATCH");
    entry.put("schemaVersion", OntologyMaterialAdapter.SAVED_FRONTEND_ENTRY_SCHEMA);
    context.put("pagePath", "other/Page.vue");
    var wrongPage = preparer.prepareSourceAlignedV2(new OntologyEvidenceCorpus(SOURCE_KEY, Map.of("saved-page-membership", entry)));
    assertThat(wrongPage.input().path("technicalGaps").toString()).contains("REQUEST_PAGE_IDENTITY_MISMATCH");
  }

  @Test
  void v2ConfirmedRequestsWithMissingOrWrongPageIdentityProduceLocatedGaps() {
    ObjectNode entry = frontendEntry("invalid-confirmed-request-entry");
    entry.put("schemaVersion", "entry-evidence-v2");
    ObjectNode frontend = entry.with("frontend");
    ObjectNode missing = ((ObjectNode) frontend.withArray("candidateRequestUses").get(0)).deepCopy();
    missing.put("resolution", "MATCHED_UNIQUE");
    missing.with("request").remove("requestId");
    ObjectNode wrongPage = missing.deepCopy();
    wrongPage.with("request").put("requestId", "request-wrong-page");
    wrongPage.withArray("pageContexts").removeAll().add("wrong-context");
    ObjectNode context = frontend.withArray("pageContexts").addObject()
        .put("contextId", "wrong-context").put("pagePath", "src/pages/Other.vue")
        .put("instanceKey", "ReservationPage#default")
        .put("sourceSha256", sha256("const submit = (form) => form;\n"));
    context.putArray("requestIds").add("request-wrong-page");
    context.putArray("sourceUnits");
    context.putArray("observations");
    context.putArray("requestConditions");
    frontend.withArray("candidateRequestUses").removeAll();
    frontend.withArray("requestUses").add(missing).add(wrongPage);
    OntologyUseMaterials materials = new OntologyUseMaterialPreparer(actualProjectionSyntaxTool())
        .prepareSourceAlignedV2(new OntologyEvidenceCorpus(
            SOURCE_KEY, Map.of(entry.path("entryId").asText(), entry)));
    assertThat(materials.input().path("technicalGaps").toString())
        .contains("CONFIRMED_REQUEST_IDENTITY_MISSING", "/frontend/requestUses/0",
            "REQUEST_PAGE_IDENTITY_MISMATCH", "wrong-context");
    assertThat(rowsWithRole(materials.input().path("useInventory"), "PAGE_OPERATION"))
        .singleElement().satisfies(use ->
            assertThat(use.path("requestId").asText()).isEqualTo("request-wrong-page"));
  }

  @Test
  void v2SharedPageContextRetainsTwoDistinctConfirmedRequests() {
    ObjectNode entry = frontendEntry("two-confirmed-requests-entry");
    entry.put("schemaVersion", "entry-evidence-v2");
    ObjectNode frontend = entry.with("frontend");
    ObjectNode first = ((ObjectNode) frontend.withArray("candidateRequestUses").get(0)).deepCopy();
    first.put("resolution", "MATCHED_UNIQUE");
    first.with("request").put("requestId", "request-one");
    ObjectNode second = first.deepCopy();
    second.with("request").put("requestId", "request-two");
    first.withArray("pageContexts").removeAll().add("shared-context");
    second.withArray("pageContexts").removeAll().add("shared-context");
    ObjectNode context = frontend.withArray("pageContexts").addObject()
        .put("contextId", "shared-context").put("pagePath", PAGE_PATH)
        .put("instanceKey", "ReservationPage#default")
        .put("sourceSha256", sha256("const submit = (form) => form;\n"));
    context.putArray("requestIds").add("request-one").add("request-two");
    context.putArray("sourceUnits");
    context.putArray("observations");
    context.putArray("requestConditions");
    frontend.withArray("candidateRequestUses").removeAll();
    frontend.withArray("requestUses").add(first).add(second);
    OntologyEvidenceCorpus corpus = new OntologyEvidenceCorpus(
        SOURCE_KEY, Map.of(entry.path("entryId").asText(), entry));
    OntologyUseMaterials materials =
        new OntologyUseMaterialPreparer(actualProjectionSyntaxTool()).prepareSourceAlignedV2(corpus);
    List<JsonNode> uses = rowsWithRole(materials.input().path("useInventory"), "PAGE_OPERATION");
    assertThat(uses).hasSize(2);
    assertThat(materials.input().path("technicalGaps").toString())
        .doesNotContain("CONFLICTING_REQUEST_OWNERSHIP");
    JsonNode inventory = rowWithJsonPointer(
        materials.organizationReceipt().path("originalInventory"), "/frontend/pageContexts/0");
    assertThat(textValues(inventory.path("targetSourceRefs")))
        .contains(uses.get(0).path("useKey").asText(), uses.get(1).path("useKey").asText());
  }

  @Test
  void keepsIndependentSelectionContextsAndSharedBodiesByIdentity() {
    ObjectNode entry = independentSelectionEntry();
    OntologyUseMaterials materials = prepare(entry);
    ObjectNode input = materials.input();
    ObjectNode receipt = materials.organizationReceipt();
    ObjectNode sourceMap = materials.sourceMap();

    Set<String> fieldNames = new LinkedHashSet<>();
    input.fieldNames().forEachRemaining(fieldNames::add);
    assertThat(fieldNames)
        .containsExactlyInAnyOrder(
            "bodyStore",
            "sourceUnits",
            "useInventory",
            "selectionInventory",
            "necessaryLinks",
            "technicalGaps");
    assertThat(input.path("selectionInventory")).hasSize(2);
    assertThat(input.path("selectionInventory").toString())
        .contains(
            "selectionType === 'PRIMARY'",
            "selectionType === 'SECONDARY'",
            "DIRECT_CALL",
            "selectionId",
            "selectedId");
    List<JsonNode> primarySelections =
        rowsContaining(input.path("selectionInventory"), "selectionType === 'PRIMARY'");
    List<JsonNode> secondarySelections =
        rowsContaining(input.path("selectionInventory"), "selectionType === 'SECONDARY'");
    assertThat(primarySelections).hasSize(1);
    assertThat(secondarySelections).hasSize(1);
    assertThat(primarySelections.get(0)).isNotEqualTo(secondarySelections.get(0));
    assertThat(rowsContaining(input.path("selectionInventory"), "DIRECT_CALL")).hasSize(2);

    List<JsonNode> pageOperations = rowsContaining(input.path("useInventory"), "PAGE_OPERATION");
    assertThat(pageOperations).hasSize(1);
    String pageOperationRef = firstText(pageOperations.get(0), "useRef", "useKey");
    assertThat(pageOperationRef).isNotBlank();

    Set<String> selectionKeys = new LinkedHashSet<>();
    for (JsonNode selection : input.path("selectionInventory")) {
      selectionKeys.add(firstText(selection, "selectionKey", "selectionRef"));
    }
    assertThat(selectionKeys).hasSize(2);
    for (JsonNode selection : input.path("selectionInventory")) {
      assertThat(textValues(selection.path("useRefs"))).contains(pageOperationRef);
      assertThat(textValues(selection.path("ownerUseRefs"))).contains(pageOperationRef);
    }

    JsonNode pickerA = rowContaining(input.path("useInventory"), "ReservationPage#pickerA");
    JsonNode pickerB = rowContaining(input.path("useInventory"), "ReservationPage#pickerB");
    assertThat(pickerA).isNotNull();
    assertThat(pickerB).isNotNull();
    assertThat(pickerA.toString()).contains("ReservationPage#pickerA");
    assertThat(pickerB.toString()).contains("ReservationPage#pickerB");
    assertThat(pickerA).isNotEqualTo(pickerB);

    String sharedSelectionBody = sharedPickerBody();
    assertThat(bodyTexts(input).stream().filter(sharedSelectionBody::equals).count()).isEqualTo(1);

    Set<String> bodyRefs = textFieldValues(input.path("bodyStore"), "bodyRef");
    Set<String> useRefs = keys(input.path("useInventory"), "useKey", "useRef");
    Set<String> visibleUnitRefs = new LinkedHashSet<>();
    Set<String> supportedSelectionRefs = new LinkedHashSet<>();
    for (JsonNode unit : input.path("sourceUnits")) {
      String unitRef = unit.path("unitRef").asText();
      assertThat(unitRef).isNotBlank();
      visibleUnitRefs.add(unitRef);
      assertThat(bodyRefs).contains(unit.path("bodyRef").asText());
      assertThat(textValues(unit.path("useRefs"))).allMatch(useRefs::contains);
      assertThat(textValues(unit.path("selectionRefs"))).allMatch(selectionKeys::contains);
      supportedSelectionRefs.addAll(textValues(unit.path("selectionRefs")));
      assertThat(unit.toString())
          .doesNotContain(
              "unit-picker-a", "unit-picker-b", "unit-submit", "unit-shared-picker", "unit-http-client");
    }
    assertThat(supportedSelectionRefs).containsAll(selectionKeys);

    String pickerAAlias = privateSourceUnitAlias(sourceMap, "unit-picker-a");
    String pickerBAlias = privateSourceUnitAlias(sourceMap, "unit-picker-b");
    assertThat(visibleUnitRefs).contains(pickerAAlias, pickerBAlias);

    String privateEvidence = receipt.toString() + sourceMap;
    assertThat(privateEvidence)
        .contains(
            "unit-picker-a",
            "unit-picker-b",
            "unit-submit",
            "unit-shared-picker",
            "unit-http-client",
            "selection-context-a",
            "selection-context-b",
            "request-picker-a",
            "request-picker-b",
            "request-submit",
            "ReservationPage#default",
            "selectionType === 'PRIMARY'",
            "selectionType === 'SECONDARY'");

  }

  @Test
  void preservesFullObjectPageContextSelectionMembership() {
    assertIndependentSelectionMembership(prepare(independentSelectionEntry()));
  }

  @Test
  void resolvesCandidatePageContextStringReferencesWithoutSyntheticPageRoots() {
    ObjectNode entry = independentSelectionEntry();
    ArrayNode topLevelContexts = entry.path("frontend").withArray("pageContexts");
    ArrayNode candidateContexts =
        ((ObjectNode) entry.path("frontend").withArray("candidateRequestUses").get(0))
            .withArray("pageContexts");
    candidateContexts.removeAll();
    candidateContexts
        .add(topLevelContexts.get(0).path("contextId").asText())
        .add(topLevelContexts.get(1).path("contextId").asText());

    OntologyUseMaterials materials = prepare(entry);
    ObjectNode input = materials.input();
    ObjectNode sourceMap = materials.sourceMap();

    assertThat(rowsWithRole(input.path("useInventory"), "PAGE_OPERATION")).hasSize(1);
    assertThat(input.path("selectionInventory")).hasSize(2);
    assertThat(rowsWithRole(input.path("useInventory"), "SOURCE_SELECTION")).hasSize(2);
    assertIndependentSelectionMembership(materials);

    for (int index = 0; index < candidateContexts.size(); index++) {
      String contextId = candidateContexts.get(index).asText();
      JsonNode inventory =
          rowWithJsonPointer(
              materials.organizationReceipt().path("originalInventory"),
              "/frontend/candidateRequestUses/0/pageContexts/" + index);
      assertThat(inventory).isNotNull();
      assertThat(inventory.path("originalIdentity").asText()).isEqualTo(contextId);
      assertThat(inventory.path("disposition").asText()).isNotBlank();
      assertThat(inventory.path("targetSourceRefs")).isNotEmpty();
    }

    assertThat(input.path("useInventory").toString())
        .doesNotContain("/frontend/candidateRequestUses/0/pageContexts/0");
    assertThat(sourceMap.path("aliases").path("pageContexts").toString())
        .doesNotContain("/frontend/candidateRequestUses/0/pageContexts/0");
  }

  @Test
  void recordsUnknownCandidatePageContextStringAsGapWithoutCreatingAnEmptyPage() {
    ObjectNode entry = independentSelectionEntry();
    ArrayNode candidateContexts =
        ((ObjectNode) entry.path("frontend").withArray("candidateRequestUses").get(0))
            .withArray("pageContexts");
    candidateContexts.removeAll();
    candidateContexts.add("selection-context-a").add("unknown-context-reference");

    OntologyUseMaterials materials = prepare(entry);
    ObjectNode input = materials.input();

    assertThat(rowsWithRole(input.path("useInventory"), "PAGE_OPERATION")).hasSize(1);
    assertThat(input.path("technicalGaps").toString())
        .contains("unknown-context-reference");
    assertThat(input.path("useInventory").toString())
        .doesNotContain("/frontend/candidateRequestUses/0/pageContexts/1");
    JsonNode unknownInventory =
        rowWithJsonPointer(
            materials.organizationReceipt().path("originalInventory"),
            "/frontend/candidateRequestUses/0/pageContexts/1");
    assertThat(unknownInventory).isNotNull();
    assertThat(unknownInventory.path("originalIdentity").asText())
        .isEqualTo("unknown-context-reference");
    assertThat(unknownInventory.path("disposition").asText()).isNotBlank();
    assertThat(unknownInventory.path("targetSourceRefs")).isEmpty();
  }

  @Test
  void keepsDeclaredAndStaticXmlDependencyStatusesOutOfGapsButRetainsRealMissingGap() {
    OntologyUseMaterials materials =
        prepare(xmlDependencyStatusEntry(), xmlAmbiguousDependencyEntry());
    ObjectNode input = materials.input();
    ObjectNode receipt = materials.organizationReceipt();

    assertThat(input.path("technicalGaps").toString())
        .doesNotContain("DECLARED", "RESOLVED_STATIC");
    for (JsonNode gap : input.path("technicalGaps")) {
      assertThat(Set.of("stmt-declared", "stmt-static"))
          .doesNotContain(gap.path("subjectRef").asText());
    }
    assertThat(input.path("technicalGaps").toString())
        .contains("stmt-missing", "MISSING_XML_DEPENDENCY");
    assertThat(input.path("technicalGaps").toString())
        .contains("stmt-ambiguous", "XML_REFERENCE_AMBIGUOUS");
    assertThat(receipt.path("preparationState").asText()).isNotEqualTo("READY");
    assertThat(receipt.path("hydrationDiagnostics")).isEmpty();
    assertThat(materials.sourceMap().path("originalEntries").toString())
        .contains("DECLARED", "RESOLVED_STATIC");
  }

  @Test
  void closesDiamondXmlDependenciesWithoutDuplicateSharedBodyOrFalseCycle() {
    OntologyUseMaterials materials = prepare(xmlDiamondDependencyEntry());
    ObjectNode input = materials.input();

    assertThat(rowsWithRole(input.path("sourceUnits"), "PERSISTENCE")).hasSize(3);
    List<String> bodies = bodyTexts(input);
    assertThat(bodies).anyMatch(body -> body.contains("<select id=\"root\">") && body.contains("neutral.DiamondMapper.b"));
    assertThat(bodies).anyMatch(body -> body.contains("<sql id=\"b\">") && body.contains("branch_value"));
    assertThat(bodies.stream().filter(body -> body.contains("<sql id=\"a\">shared_value</sql>")).count())
        .isEqualTo(1);
    assertThat(gapsWithCode(input, "XML_DEPENDENCY_CYCLE")).isEmpty();
  }

  @Test
  void reportsActualXmlDependencyCycleDiagnosticForRecursiveClosure() {
    OntologyUseMaterials materials = prepare(xmlCycleDependencyEntry());
    ObjectNode input = materials.input();

    List<JsonNode> cycleGaps = gapsWithCode(input, "XML_DEPENDENCY_CYCLE");
    assertThat(cycleGaps).hasSize(1);
    JsonNode cycleGap = cycleGaps.get(0);
    assertThat(cycleGap.path("subjectRef").asText()).isEqualTo("stmt-cycle-root");
    assertThat(cycleGap.path("detail").asText())
        .isEqualTo("Recursive mapper dependency was retained as a cycle status.");
    assertThat(cycleGap.path("preparationImpact").asText()).isEqualTo("PARTIAL_INDEX");
  }

  @Test
  void keepsAmbiguousRequestContextsWithoutDefiniteRootOrSelectionMembership() {
    ObjectNode entry = independentSelectionEntry();
    String page = independentSelectionPage();
    String submit = submitBody();
    String requestCall = "post('/reservation/submit', form)";
    int submitStart = page.indexOf(submit);
    int requestStart = page.indexOf(requestCall, submitStart);
    String sha = sha256(page);
    ArrayNode requestUses = ((ObjectNode) entry.path("frontend")).withArray("requestUses");
    requestUses.add(
        request(
            PAGE_PATH,
            "ReservationPage#alternate-submit",
            "request-submit",
            sha,
            "/reservation/submit",
            requestCall,
            rangeInText(page, requestStart, requestCall.length()),
            "unit-submit",
            rangeInText(page, submitStart, submit.length()),
            null,
            null));

    OntologyUseMaterials materials = prepare(entry);
    ObjectNode input = materials.input();
    Set<String> requestRoots = new LinkedHashSet<>();
    for (JsonNode use : rowsWithRole(input.path("useInventory"), "PAGE_OPERATION")) {
      requestRoots.add(firstText(use, "useRef", "useKey"));
    }
    assertThat(requestRoots).hasSize(2);
    assertThat(input.path("technicalGaps").toString())
        .contains("CONFLICTING_REQUEST_OWNERSHIP", "selection-context-a", "selection-context-b");
    assertThat(input.path("useInventory").toString())
        .contains("ReservationPage#pickerA", "ReservationPage#pickerB", "request-submit");
    assertThat(input.path("selectionInventory")).hasSize(2);
    assertThat(input.path("selectionInventory").toString())
        .contains(
            "selectionType === 'PRIMARY'",
            "selectionType === 'SECONDARY'",
            "DIRECT_CALL",
            "selectionId",
            "selectedId");
    assertThat(rowsContaining(input.path("selectionInventory"), "DIRECT_CALL")).hasSize(2);
    for (JsonNode selection : input.path("selectionInventory")) {
      assertThat(textValues(selection.path("useRefs"))).isEmpty();
      assertThat(textValues(selection.path("ownerUseRefs"))).isEmpty();
      assertThat(selection.path("candidateState").asText()).isEqualTo("CONFLICTING_OWNERSHIP");
    }
    for (JsonNode use : rowsWithRole(input.path("useInventory"), "SOURCE_SELECTION")) {
      assertThat(textValues(use.path("parentUseRefs"))).isEmpty();
    }
    for (String contextId : List.of("selection-context-a", "selection-context-b")) {
      for (JsonNode inventory : materials.organizationReceipt().path("originalInventory")) {
        if (!contextId.equals(inventory.path("originalIdentity").asText())) continue;
        assertThat(textValues(inventory.path("targetSourceRefs")))
            .doesNotContainAnyElementsOf(requestRoots);
      }
    }
  }

  @Test
  void keepsUnmatchedSavedXmlDependencyPrivateWithoutAddingAnUnrelatedPieceOrGap() {
    OntologyUseMaterials materials = prepare(xmlUnmatchedDependencyEntry());
    ObjectNode input = materials.input();
    ObjectNode sourceMap = materials.sourceMap();

    List<String> unmatchedBodies = bodyTextsForOriginal(sourceMap, input, "stmt-unmatched");
    assertThat(unmatchedBodies).isNotEmpty();
    assertThat(unmatchedBodies)
        .anyMatch(body -> body.contains("<select id=\"plain\">SELECT 1</select>"));
    assertThat(unmatchedBodies)
        .allSatisfy(
            body ->
                assertThat(body)
                    .doesNotContain("unrelated_sql", "<sql id=\"unrelated\">"));
    assertThat(bodyTextsForOriginal(sourceMap, input, "stmt-matching"))
        .anyMatch(body -> body.contains("<sql id=\"real\">real_sql</sql>"));
    assertThat(input.path("technicalGaps").toString()).doesNotContain("MISSING_XML_DEPENDENCY");
    assertThat(sourceMap.path("originalEntries").toString())
        .contains(
            "neutral.DependencyMapper.unrelated",
            "neutral.DependencyMapper.savedOnlyMissing",
            "DECLARED");
  }

  @Test
  void resolvesOpaqueNativeMethodKeyThroughSameBasisTypeOwnershipAndRejectsWrongOwner() {
    String methodKey = "method:" + "a".repeat(64);
    ObjectNode entry = opaqueNativeWriteEntry(methodKey);
    OntologyUseMaterials materials =
        prepareWithSupport(entry, opaqueNativeSourceSupport(methodKey));
    ObjectNode sourceMap = materials.sourceMap();
    List<JsonNode> proofs = new ArrayList<>();
    for (JsonNode binding : sourceMap.path("writeBindings")) proofs.add(binding);

    assertThat(proofs).hasSize(2);
    assertThat(proofs).extracting(binding -> binding.path("entryId").asText())
        .containsOnly("opaque-native-write-entry");
    assertThat(proofs).extracting(binding -> binding.path("methodKey").asText())
        .containsOnly(methodKey);
    assertThat(proofs).extracting(binding -> binding.path("operation").asText())
        .containsOnly("INSERT");
    assertThat(proofs).extracting(binding -> binding.path("column").asText())
        .containsExactly("id", "code");
    assertThat(proofs).allSatisfy(
        binding ->
            assertThat(binding.path("entryCallContext").path("mapperMethodRef").asText())
                .isEqualTo(methodKey));

    String statementRef = privateSourceUnitAlias(sourceMap, "stmt-native");
    assertThat(sourceMap.path("writeBindingDiagnostics").toString())
        .contains(statementRef, "WRITE_BINDING_IDENTITY_MISMATCH");
    assertThat(proofs).extracting(binding -> binding.path("methodKey").asText())
        .doesNotContain("NativeMapper#save(NeutralRecord)");
  }

  @Test
  void recoversOpaqueNativeMapperProofWithoutLegacySourceHash() {
    String methodKey = "method:" + "b".repeat(64);
    ObjectNode entry = opaqueNativeWriteEntry(methodKey);
    ObjectNode savedMethodSource =
        (ObjectNode) entry.path("java").path("methods").path(0).path("source");
    savedMethodSource.remove("sha256");
    savedMethodSource.remove("sourceSha256");

    OntologyUseMaterials materials =
        prepareWithSupport(entry, opaqueNativeSourceSupport(methodKey));
    List<JsonNode> proofs = new ArrayList<>();
    for (JsonNode binding : materials.sourceMap().path("writeBindings")) proofs.add(binding);

    assertThat(proofs).hasSize(2);
    assertThat(proofs).extracting(binding -> binding.path("methodKey").asText())
        .containsOnly(methodKey);
    assertThat(proofs).extracting(binding -> binding.path("column").asText())
        .containsExactly("id", "code");
  }

  @Test
  void rejectsWrongExplicitHashForOpaqueNativeMethodEvenWhenCatalogBasisMatches() {
    String methodKey = "method:" + "c".repeat(64);
    ObjectNode entry = opaqueNativeWriteEntry(methodKey);
    ((ObjectNode) entry.path("java").path("methods").path(0).path("source"))
        .put("sha256", "0".repeat(64));

    OntologyUseMaterials materials =
        prepareWithSupport(entry, opaqueNativeSourceSupport(methodKey));
    assertThat(materials.sourceMap().path("writeBindings")).isEmpty();
    assertThat(materials.sourceMap().path("writeBindingDiagnostics").toString())
        .contains("WRITE_BINDING_IDENTITY_MISMATCH");
  }

  @Test
  void recoversCompleteVerifiedPageAndExplicitBindingSourceWithoutOverlappingSnippetBodies() {
    String page = completePageText();
    String fields = "export function registerReservationFields(form) { return form.fields; }\n";
    String pageSha = sha256(page);
    String fieldsSha = sha256(fields);
    String savedSubmitFunction = completeSubmitFunction(page);
    ObjectNode entry = frontendEntryWithPage(
        "page-recovery-entry", page, savedSubmitFunction, pageSha);
    OntologySourceSupport support =
        sourceSupport(
            Map.of(PAGE_PATH, page, SUPPORT_PATH, fields),
            List.of(
                new OntologySourceSupport.FrontendDependency(
                    "page-recovery-entry",
                    "unit-submit",
                    SUPPORT_PATH,
                    fieldsSha,
                    "FORM_BINDING",
                    true)));

    OntologyUseMaterials materials = prepareWithSupport(entry, support);
    ObjectNode input = materials.input();
    ObjectNode receipt = materials.organizationReceipt();

    assertThat(bodyTexts(input)).contains(page, fields);
    assertThat(bodyTexts(input)).doesNotContain(entry.path("frontend").path("units").get(0).path("text").asText());
    assertThat(input.path("sourceUnits").toString()).contains("FORM_BINDING");
    assertThat(receipt.path("preparationState").asText()).isEqualTo("READY");
    assertThat(receipt.path("recoveredSources")).hasSize(2);
    JsonNode recoveredPage = recoveredSource(receipt.path("recoveredSources"), PAGE_PATH);
    JsonNode recoveredFields = recoveredSource(receipt.path("recoveredSources"), SUPPORT_PATH);
    assertThat(recoveredPage).isNotNull();
    assertThat(recoveredPage.path("byteCount").asLong())
        .isEqualTo(page.getBytes(StandardCharsets.UTF_8).length);
    assertThat(recoveredFields).isNotNull();
    assertThat(recoveredFields.path("byteCount").asLong())
        .isEqualTo(fields.getBytes(StandardCharsets.UTF_8).length);

    JsonNode originalUnit = rowContaining(receipt.path("originalInventory"), "unit-submit");
    assertThat(originalUnit).isNotNull();
    assertThat(originalUnit.toString()).doesNotContain("DEFERRED_WITH_GAP");
    assertThat(materials.sourceMap().toString()).contains(PAGE_PATH, pageSha, SUPPORT_PATH, fieldsSha);
  }

  @Test
  void recordsFullFileRangeForRecoveredPageWhileRetainingSavedFunctionRange() {
    String page = completePageText();
    String savedSubmitFunction = completeSubmitFunction(page);
    ObjectNode entry =
        frontendEntryWithPage(
            "page-range-entry", page, savedSubmitFunction, sha256(page));
    OntologyUseMaterials materials =
        prepareWithSupport(entry, sourceSupport(Map.of(PAGE_PATH, page), List.of()));
    ObjectNode input = materials.input();
    ObjectNode sourceMap = materials.sourceMap();

    JsonNode fullPageBody = null;
    for (JsonNode body : input.path("bodyStore")) {
      if (page.equals(body.path("text").asText())) {
        fullPageBody = body;
        break;
      }
    }
    assertThat(fullPageBody).isNotNull();
    String bodyRef = fullPageBody.path("bodyRef").asText();
    JsonNode bodyOrigin = rowContaining(sourceMap.path("bodyOrigins"), bodyRef);
    assertThat(bodyOrigin).isNotNull();
    assertThat(bodyOrigin.path("range").path("startOffsetUtf16").asInt()).isEqualTo(0);
    assertThat(bodyOrigin.path("range").path("lengthUtf16").asInt()).isEqualTo(page.length());
    assertThat(bodyOrigin.path("range").path("startLine").asInt()).isEqualTo(1);
    assertThat(bodyOrigin.path("range").path("endLine").asInt()).isEqualTo(lineCount(page));

    String unitRef = privateSourceUnitAlias(sourceMap, "unit-submit");
    JsonNode locator = rowContaining(sourceMap.path("sourceLocators"), unitRef);
    assertThat(locator).isNotNull();
    assertThat(locator.path("range").path("startOffsetUtf16").asInt()).isEqualTo(0);
    assertThat(locator.path("range").path("lengthUtf16").asInt()).isEqualTo(page.length());
    assertThat(locator.path("range").path("startLine").asInt()).isEqualTo(1);
    assertThat(locator.path("range").path("endLine").asInt()).isEqualTo(lineCount(page));

    JsonNode originalEntry = rowContaining(sourceMap.path("originalEntries"), "page-range-entry");
    assertThat(originalEntry).isNotNull();
    JsonNode savedUnit =
        childWithText(
            originalEntry.path("originalEvidence").path("frontend").path("units"),
            "sourceUnitId",
            "unit-submit");
    assertThat(savedUnit).isNotNull();
    int savedStart = page.indexOf(savedSubmitFunction);
    assertThat(savedUnit.path("sourceUnitRange").path("startOffsetUtf16").asInt())
        .isEqualTo(savedStart);
    assertThat(savedUnit.path("sourceUnitRange").path("lengthUtf16").asInt())
        .isEqualTo(savedSubmitFunction.length());
    assertThat(savedSubmitFunction.length()).isLessThan(page.length());
  }

  @Test
  void rejectsUnknownAndSubstringSourceReferencesWithoutFallbackAndKeepsDuplicateInventoryOwnership() {
    ObjectNode unknown = independentSelectionEntry();
    ObjectNode unknownObservation = directCall(unknown, 0);
    unknownObservation
        .put("fromUnitRef", "src/main/web/Unavailable.vue:FUNCTION:700:19")
        .put("toUnitRef", "src/main/web/Unavailable.vue:FUNCTION:700:19");

    OntologyUseMaterials unknownMaterials = prepareWithIndependentPageSupport(unknown);
    assertNoUnitsAttachedToSelection(unknownMaterials, "selection-context-a:direct-call");
    assertThat(unknownMaterials.organizationReceipt().path("preparationState").asText())
        .isNotEqualTo("READY");

    ObjectNode shortened = independentSelectionEntry();
    ObjectNode shortenedObservation = directCall(shortened, 0);
    String originalFrom = shortenedObservation.path("fromUnitRef").asText();
    String originalTo = shortenedObservation.path("toUnitRef").asText();
    String shortenedFrom = samePhysicalReferenceWithLengthOne(originalFrom);
    String shortenedTo = samePhysicalReferenceWithLengthOne(originalTo);
    assertThat(shortenedFrom).isNotEqualTo(originalFrom);
    assertThat(shortenedTo).isNotEqualTo(originalTo);
    shortenedObservation.put("fromUnitRef", shortenedFrom).put("toUnitRef", shortenedTo);

    OntologyUseMaterials shortenedMaterials = prepareWithIndependentPageSupport(shortened);
    assertNoUnitsAttachedToSelection(shortenedMaterials, "selection-context-a:direct-call");
    assertThat(shortenedMaterials.organizationReceipt().path("preparationState").asText())
        .isNotEqualTo("READY");

    ObjectNode first =
        addSharedJavaMethod(renamedEntry(independentSelectionEntry(), "selection-owner-a"));
    ObjectNode second =
        addSharedJavaMethod(renamedEntry(independentSelectionEntry(), "selection-owner-b"));
    OntologyUseMaterials duplicateEntries = prepare(first, second);
    List<JsonNode> duplicateInventoryRows =
        rowsContaining(duplicateEntries.organizationReceipt().path("originalInventory"), "unit-picker-a");
    assertThat(duplicateInventoryRows).hasSize(2);
    assertThat(duplicateInventoryRows)
        .allSatisfy(
            row ->
                assertThat(
                        row.toString().contains("selection-owner-a")
                            || row.toString().contains("selection-owner-b"))
                    .isTrue());
    assertThat(countRowsContaining(duplicateInventoryRows, "selection-owner-a")).isEqualTo(1);
    assertThat(countRowsContaining(duplicateInventoryRows, "selection-owner-b")).isEqualTo(1);
    List<JsonNode> duplicateMethodRows =
        rowsContaining(duplicateEntries.organizationReceipt().path("originalInventory"), JAVA_METHOD_KEY);
    assertThat(duplicateMethodRows).hasSize(2);
    assertThat(countRowsContaining(duplicateMethodRows, "selection-owner-a")).isEqualTo(1);
    assertThat(countRowsContaining(duplicateMethodRows, "selection-owner-b")).isEqualTo(1);
  }

  @Test
  void blocksMissingOrConflictingRequiredDependenciesWithoutLocalFallback() {
    String page = completePageText();
    String pageSha = sha256(page);
    String savedSubmitFunction = completeSubmitFunction(page);
    ObjectNode entry = frontendEntryWithPage(
        "missing-dependency-entry", page, savedSubmitFunction, pageSha);
    OntologySourceSupport missingSupport =
        sourceSupport(
            Map.of(PAGE_PATH, page),
            List.of(
                new OntologySourceSupport.FrontendDependency(
                    "missing-dependency-entry",
                    "unit-submit",
                    "src/main/web/MissingField.js",
                    "f".repeat(64),
                    "FORM_COLLECTION",
                    true)));

    OntologyUseMaterials missing = prepareWithSupport(entry, missingSupport);
    assertThat(missing.organizationReceipt().path("preparationState").asText())
        .isEqualTo("MISSING_REQUIRED_SOURCE");
    assertThat(missing.organizationReceipt().path("unresolvedDependencies").toString())
        .contains("MissingField.js", "FORM_COLLECTION", "required");
    assertThat(missing.input().path("technicalGaps")).isNotEmpty();
    String missingGapText = missing.input().path("technicalGaps").toString();
    assertThat(
            missingGapText.contains("INDEX_DEPENDENCY_GAP")
                || missingGapText.contains("MISSING_REQUIRED_SOURCE"))
        .isTrue();

    OntologySourceSupport wrongShaSupport =
        sourceSupport(
            Map.of(PAGE_PATH, page),
            List.of(
                new OntologySourceSupport.FrontendDependency(
                    "missing-dependency-entry",
                    "unit-submit",
                    PAGE_PATH,
                    "e".repeat(64),
                    "FORM_COLLECTION",
                    true)));
    try {
      OntologyUseMaterials wrongSha = prepareWithSupport(entry, wrongShaSupport);
      assertThat(wrongSha.organizationReceipt().path("preparationState").asText())
          .isNotEqualTo("READY");
      assertThat(wrongSha.organizationReceipt().toString()).contains("FORM_COLLECTION", "SHA");
    } catch (IllegalArgumentException explicitBasisOrShaRejection) {
      assertThat(explicitBasisOrShaRejection).hasMessageContaining("SHA");
    }
  }

  @Test
  void movesJavaDiagnosticsProgramSideWithoutDroppingCoreOrSupportingIdentities() {
    ObjectNode entry = javaEntryWithDiagnostics("java-diagnostic-entry");
    OntologySourceSupport support =
        sourceSupport(
            Map.of(JAVA_PATH, JAVA_BODY, JAVA_SUPPORT_PATH, JAVA_SUPPORT_BODY), List.of());

    OntologyUseMaterials materials = prepareWithSupport(entry, support);
    ObjectNode input = materials.input();
    ObjectNode receipt = materials.organizationReceipt();

    assertThat(bodyTexts(input)).contains(JAVA_BODY);
    assertThat(input.toString())
        .doesNotContain("NON_LITERAL_ASSIGNMENT", "DUPLICATE_SYNTAX_REPRESENTATION", "diagnostic-warning");
    assertThat(receipt.path("movedOut").toString())
        .contains(
            "NON_LITERAL_ASSIGNMENT",
            "DUPLICATE_SYNTAX_REPRESENTATION",
            JAVA_METHOD_KEY,
            "program");
    assertThat(materials.sourceMap().toString()).contains(JAVA_METHOD_KEY, JAVA_SUPPORT_PATH);

    List<JsonNode> methodInventory = rowsContaining(receipt.path("originalInventory"), JAVA_METHOD_KEY);
    assertThat(methodInventory).hasSize(1);
    List<JsonNode> supportInventory =
        rowsContaining(receipt.path("originalInventory"), JAVA_SUPPORT_PATH);
    assertThat(supportInventory).hasSize(1);
    assertThat(receipt.path("originalInventory").toString())
        .doesNotContain("DIAGNOSTIC_WARNING_NON_LITERAL_ASSIGNMENT");
  }

  @Test
  void defensivelyCopiesAllFormalMaterialViewsAndClosesUnitUseSelectionBodyRefs() {
    OntologyUseMaterials materials = prepare(independentSelectionEntry());
    ObjectNode inputBefore = materials.input();
    ObjectNode receiptBefore = materials.organizationReceipt();
    ObjectNode sourceMapBefore = materials.sourceMap();

    ObjectNode inputCopy = materials.input();
    inputCopy.withArray("bodyStore").removeAll();
    inputCopy.withArray("sourceUnits").removeAll();
    materials.organizationReceipt().removeAll();
    materials.sourceMap().removeAll();

    assertThat(materials.input()).isEqualTo(inputBefore);
    assertThat(materials.organizationReceipt()).isEqualTo(receiptBefore);
    assertThat(materials.sourceMap()).isEqualTo(sourceMapBefore);
    assertThat(materials.sourceKey()).isEqualTo(SOURCE_KEY);

    Set<String> bodyRefs = textFieldValues(inputBefore.path("bodyStore"), "bodyRef");
    Set<String> useKeys = keys(inputBefore.path("useInventory"), "useKey", "useRef");
    Set<String> selectionKeys =
        keys(inputBefore.path("selectionInventory"), "selectionKey", "selectionRef");
    for (JsonNode unit : inputBefore.path("sourceUnits")) {
      assertThat(bodyRefs).contains(unit.path("bodyRef").asText());
      assertThat(textValues(unit.path("useRefs"))).allMatch(useKeys::contains);
      assertThat(textValues(unit.path("selectionRefs"))).allMatch(selectionKeys::contains);
    }
    for (JsonNode body : inputBefore.path("bodyStore")) {
      assertThat(body.path("bodyRef").asText()).isNotBlank();
      assertThat(body.path("language").asText()).isNotBlank();
      assertThat(body.path("text").asText()).isNotBlank();
    }
    assertThat(receiptBefore.path("originalInventory")).isNotEmpty();
  }

  @Test
  void projectsActualWholeVuePageInsideFormalPrepareUsesAndMeasuresCanonicalInput() {
    String page = actualProjectionPageText();
    String pageSha = sha256(page);
    ObjectNode entry = actualProjectionEntry("actual-whole-vue-entry", page, pageSha);
    OntologySourceSupport support = sourceSupport(Map.of(PAGE_PATH, page), List.of());

    OntologyUseMaterials materials =
        prepareWithSupport(actualProjectionProjector(), entry, support);
    ObjectNode input = materials.input();
    ObjectNode receipt = materials.organizationReceipt();
    ObjectNode sourceMap = materials.sourceMap();

    assertThat(receipt.path("preparationState").asText()).isEqualTo("READY");
    assertThat(sourceMap.path("sourceLocators")).isNotEmpty();
    assertThat(sourceMap.path("bodyOrigins")).isNotEmpty();
    assertThat(sourceMap.path("originalEntries")).isNotEmpty();
    assertThat(sourceMap.path("aliases").path("sourceUnits")).isNotEmpty();

    String submitAlias = privateSourceUnitAlias(sourceMap, "unit-submit");
    String pickerAlias = privateSourceUnitAlias(sourceMap, "unit-picker");
    JsonNode submitUnit = childWithText(input.path("sourceUnits"), "unitRef", submitAlias);
    JsonNode pickerUnit = childWithText(input.path("sourceUnits"), "unitRef", pickerAlias);
    assertThat(submitUnit).isNotNull();
    assertThat(pickerUnit).isNotNull();
    String bodyRef = submitUnit.path("bodyRef").asText();
    assertThat(bodyRef).isNotBlank();
    assertThat(bodyRef).isEqualTo(pickerUnit.path("bodyRef").asText());
    assertThat(textValues(submitUnit.path("useRefs"))).isNotEmpty();
    assertThat(textValues(pickerUnit.path("useRefs"))).isNotEmpty();
    assertThat(textValues(submitUnit.path("selectionRefs"))).isNotEmpty();
    assertThat(textValues(pickerUnit.path("selectionRefs"))).isNotEmpty();
    assertThat(sourceUnitAlias(sourceMap, "unit-submit").path("entryId").asText())
        .isEqualTo("actual-whole-vue-entry");
    assertThat(sourceUnitAlias(sourceMap, "unit-picker").path("entryId").asText())
        .isEqualTo("actual-whole-vue-entry");

    JsonNode projectedBody = childWithText(input.path("bodyStore"), "bodyRef", bodyRef);
    assertThat(projectedBody).isNotNull();
    Set<String> projectedBodyFields = new LinkedHashSet<>();
    projectedBody.fieldNames().forEachRemaining(projectedBodyFields::add);
    assertThat(projectedBodyFields).containsExactlyInAnyOrder("bodyRef", "language", "text");
    assertThat(projectedBody.path("language").asText()).isEqualTo("JAVASCRIPT");
    String projectedText = projectedBody.path("text").asText();
    assertThat(projectedText)
        .contains(
            "Neutral reservation heading 😀",
            "@submit.prevent=\"submit\"",
            "v-decorator=\"['reservationId', rules.reservationId]\"",
            ":class=\"formClass\"",
            "v-if=\"ready\"",
            "registerReservationFields(form)",
            "JSON.stringify(payload)",
            "model.kind = 'alpha'");
    assertThat(projectedText)
        .doesNotContain("class=\"static\"", "style=\"color: red\"", "<style>", ".reservation-form");

    JsonNode literal = literalNavigationEntry(sourceMap, "model.kind");
    assertThat(literal).isNotNull();
    assertThat(literal.path("ownerKey").asText()).isNotBlank();
    assertThat(literal.path("target").asText()).isEqualTo("model.kind");
    assertThat(literal.path("value").asText()).isEqualTo("alpha");
    assertThat(literal.path("conditional").asBoolean()).isFalse();
    JsonNode literalSpan = namedRange(literal, "sourceSpan", "range");
    assertThat(literalSpan).isNotNull();
    assertThat(slice(page, literalSpan)).isEqualTo("model.kind = 'alpha'");

    ArrayNode projectionSegments = sourceMap.withArray("projectionSegments");
    assertThat(projectionSegments).isNotEmpty();
    List<JsonNode> orderedSegments = new ArrayList<>();
    projectionSegments.forEach(orderedSegments::add);
    orderedSegments.sort(
        (left, right) ->
            Integer.compare(
                left.path("projectedStartOffsetUtf16").asInt(),
                right.path("projectedStartOffsetUtf16").asInt()));
    int projectedCursor = 0;
    for (JsonNode segment : orderedSegments) {
      assertThat(segment.path("bodyRef").asText()).isEqualTo(bodyRef);
      assertThat(segment.path("path").asText()).isEqualTo(PAGE_PATH);
      assertThat(segment.path("sha256").asText()).isEqualTo(pageSha);
      int projectedStart = segment.path("projectedStartOffsetUtf16").asInt(-1);
      int sourceStart = segment.path("sourceStartOffsetUtf16").asInt(-1);
      int length = segment.path("lengthUtf16").asInt(-1);
      assertThat(projectedStart).isEqualTo(projectedCursor);
      assertThat(sourceStart).isGreaterThanOrEqualTo(0);
      assertThat(length).isPositive();
      assertUtf16Boundary(page, sourceStart);
      assertUtf16Boundary(page, sourceStart + length);
      assertUtf16Boundary(projectedText, projectedStart);
      assertUtf16Boundary(projectedText, projectedStart + length);
      assertThat(projectedText.substring(projectedStart, projectedStart + length))
          .isEqualTo(page.substring(sourceStart, sourceStart + length));
      projectedCursor += length;
    }
    assertThat(projectedCursor).isEqualTo(projectedText.length());

    JsonNode bodyOrigin = rowContaining(sourceMap.path("bodyOrigins"), bodyRef);
    assertThat(bodyOrigin).isNotNull();
    assertThat(bodyOrigin.path("path").asText()).isEqualTo(PAGE_PATH);
    assertThat(bodyOrigin.path("sha256").asText()).isEqualTo(pageSha);
    assertThat(bodyOrigin.path("range").path("startOffsetUtf16").asInt()).isEqualTo(0);
    assertThat(bodyOrigin.path("range").path("lengthUtf16").asInt()).isEqualTo(page.length());
    for (String unitAlias : List.of(submitAlias, pickerAlias)) {
      JsonNode locator = rowContaining(sourceMap.path("sourceLocators"), unitAlias);
      assertThat(locator).isNotNull();
      assertThat(locator.path("path").asText()).isEqualTo(PAGE_PATH);
      assertThat(locator.path("sha256").asText()).isEqualTo(pageSha);
      assertThat(locator.path("range").path("startOffsetUtf16").asInt()).isEqualTo(0);
      assertThat(locator.path("range").path("lengthUtf16").asInt()).isEqualTo(page.length());
    }
    assertThat(sourceMap.path("originalEntries").toString())
        .contains("actual-whole-vue-entry", "unit-submit", "unit-picker");
    assertThat(sourceMap.path("sourceLocators").toString()).contains(PAGE_PATH, pageSha);

    JsonNode recoveredPage = recoveredSource(receipt.path("recoveredSources"), PAGE_PATH);
    assertThat(recoveredPage).isNotNull();
    assertThat(recoveredPage.path("byteCount").asLong())
        .isEqualTo(page.getBytes(StandardCharsets.UTF_8).length);

    assertThat(input.toString())
        .doesNotContain(
            pageSha,
            "NON_LITERAL_ASSIGNMENT",
            "diagnostic-warning",
            "frontend-source-projection-v1",
            "frontend-syntax-v1",
            "hostPath");

    ObjectNode measurements = ((ObjectNode) receipt.path("actualMeasurements")).deepCopy();
    assertThat(measurements.path("modelInputBytes").asInt())
        .isEqualTo(new CanonicalJsonCodec().encodeCanonical(input).size());
    assertThat(measurements.path("metadataBytes").asLong()).isPositive();
    long expectedLayoutBytes =
        utf8Bytes("class=\"static\"")
            + utf8Bytes("style=\"color: red\"")
            + utf8Bytes(styleBlock(page));
    assertThat(measurements.path("layoutSavingsBytes").asLong()).isEqualTo(expectedLayoutBytes);
    assertThat(measurements.path("layoutSavingsBytes").asLong()).isPositive();
  }

  @Test
  void sourceAlignedProjectionShowsVisibleNonSourceGapsAndExactMappings() {
    String page = actualProjectionPageText();
    String pageSha = sha256(page);
    String entryId = "source-aligned-projection-entry";
    ObjectNode entry = actualProjectionEntry(entryId, page, pageSha);
    OntologySourceSupport support = actualProjectionSourceSupport(page);
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    entry.put("sourceKey", sourceKey);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(sourceKey, Map.of(entryId, entry)).withSourceSupport(support);

    OntologyUseMaterials directDefault =
        new OntologyUseMaterialPreparer(actualProjectionSyntaxTool()).prepare(corpus);
    OntologyUseMaterials projectorLegacy = actualProjectionProjector().prepareUses(corpus);
    assertCanonicalJsonEqual(directDefault.input(), projectorLegacy.input());
    assertCanonicalJsonEqual(directDefault.organizationReceipt(), projectorLegacy.organizationReceipt());
    assertCanonicalJsonEqual(directDefault.sourceMap(), projectorLegacy.sourceMap());

    OntologyUseMaterials sourceAligned = prepareSourceAlignedReflectively(corpus);
    ObjectNode legacyInput = projectorLegacy.input();
    ObjectNode alignedInput = sourceAligned.input();
    ObjectNode legacyWithoutBodies = legacyInput.deepCopy();
    ObjectNode alignedWithoutBodies = alignedInput.deepCopy();
    legacyWithoutBodies.remove("bodyStore");
    alignedWithoutBodies.remove("bodyStore");
    assertThat(alignedWithoutBodies).isEqualTo(legacyWithoutBodies);

    String legacyBodyRef = firstBodyRef(legacyInput);
    String legacyBody = bodyText(legacyInput, legacyBodyRef);
    String alignedBody = bodyText(alignedInput, legacyBodyRef);
    assertThat(alignedBody).isNotEqualTo(legacyBody);
    assertThat(sourceAligned.sourceMap().path("originalBodies"))
        .isEqualTo(projectorLegacy.sourceMap().path("originalBodies"));
    assertThat(sourceAligned.sourceMap().path("sourceLocators"))
        .isEqualTo(projectorLegacy.sourceMap().path("sourceLocators"));
    assertThat(sourceAligned.sourceMap().path("bodyOrigins"))
        .isEqualTo(projectorLegacy.sourceMap().path("bodyOrigins"));

    assertThat(sourceAligned.sourceMap().path("projectionSegments")).isNotEmpty();
    String verifiedPage = originalBodyText(sourceAligned.sourceMap(), legacyBodyRef);
    assertThat(verifiedPage).contains("😀", "\r\n");
    List<JsonNode> segments = orderedSegments(sourceAligned.sourceMap(), legacyBodyRef);
    StringBuilder retainedText = new StringBuilder();
    int trueGapCount = 0;
    for (int index = 0; index < segments.size(); index++) {
      JsonNode segment = segments.get(index);
      int projectedStart = segment.path("projectedStartOffsetUtf16").asInt(-1);
      int sourceStart = segment.path("sourceStartOffsetUtf16").asInt(-1);
      int length = segment.path("lengthUtf16").asInt(-1);
      assertThat(segment.path("bodyRef").asText()).isEqualTo(legacyBodyRef);
      assertThat(segment.path("path").asText()).isEqualTo(PAGE_PATH);
      assertThat(segment.path("sha256").asText()).isEqualTo(pageSha);
      assertThat(projectedStart).isGreaterThanOrEqualTo(0);
      assertThat(sourceStart).isGreaterThanOrEqualTo(0);
      assertThat(length).isPositive();
      assertUtf16Boundary(verifiedPage, sourceStart);
      assertUtf16Boundary(verifiedPage, sourceStart + length);
      assertUtf16Boundary(alignedBody, projectedStart);
      assertUtf16Boundary(alignedBody, projectedStart + length);
      assertThat(alignedBody.substring(projectedStart, projectedStart + length))
          .isEqualTo(verifiedPage.substring(sourceStart, sourceStart + length));
      retainedText.append(verifiedPage, sourceStart, sourceStart + length);

      if (index == 0) continue;
      JsonNode previous = segments.get(index - 1);
      int previousProjectedEnd =
          previous.path("projectedStartOffsetUtf16").asInt(-1)
              + previous.path("lengthUtf16").asInt(-1);
      int previousSourceEnd =
          previous.path("sourceStartOffsetUtf16").asInt(-1)
              + previous.path("lengthUtf16").asInt(-1);
      if (sourceStart == previousSourceEnd) {
        assertThat(projectedStart)
            .as("adjacent retained source ranges have no non-source separator")
            .isEqualTo(previousProjectedEnd);
      } else {
        assertThat(sourceStart).isGreaterThan(previousSourceEnd);
        assertThat(projectedStart).isGreaterThan(previousProjectedEnd);
        int markerEnd = projectedStart;
        String marker = alignedBody.substring(previousProjectedEnd, markerEnd);
        assertThat(marker.trim())
            .as("every omitted physical source range has a visible separator")
            .isNotEmpty();
        for (JsonNode candidate : segments) {
          int candidateStart = candidate.path("projectedStartOffsetUtf16").asInt(-1);
          int candidateEnd = candidateStart + candidate.path("lengthUtf16").asInt(-1);
          assertThat(candidateEnd <= previousProjectedEnd || candidateStart >= markerEnd)
              .as("non-source separator bytes must not be covered by projectionSegments")
              .isTrue();
        }
        trueGapCount++;
      }
    }
    assertThat(trueGapCount).isPositive();
    assertThat(retainedText.toString()).isEqualTo(legacyBody);
    assertThat(alignedBody).isNotEqualTo(retainedText.toString());

    assertThat(bodyRefsAndLanguages(alignedInput)).isEqualTo(bodyRefsAndLanguages(legacyInput));
  }

  @Test
  void marksMissingKnownRequestPageAsRequiredSourceWithoutDroppingBackendOnlyUse() {
    String missingPageSha = "d".repeat(64);
    ObjectNode frontend = missingKnownRequestPageEntry("missing-known-request-page", missingPageSha);
    ObjectNode backend = javaEntry("backend-only-with-missing-page");
    String unrelatedPath = "src/main/web/UnrelatedPage.vue";
    String unrelatedText = "<template><p>unrelated frozen page</p></template>\n";
    OntologySourceSupport support = sourceSupport(Map.of(unrelatedPath, unrelatedText), List.of());

    OntologyUseMaterials materials =
        prepareWithSupport(
            actualProjectionProjector(), support, frontend, backend);
    ObjectNode input = materials.input();
    ObjectNode receipt = materials.organizationReceipt();

    assertThat(receipt.path("preparationState").asText()).isEqualTo("MISSING_REQUIRED_SOURCE");
    JsonNode pageOperation = rowContaining(input.path("useInventory"), "PAGE_OPERATION");
    assertThat(pageOperation).isNotNull();
    assertThat(pageOperation.toString())
        .contains(
            "request-missing-known-request-page",
            PAGE_PATH,
            "ReservationPage#missing",
            "UNRESOLVED_REQUEST",
            "CANDIDATE");
    JsonNode missing = rowContaining(receipt.path("unresolvedDependencies"), PAGE_PATH, missingPageSha);
    assertThat(missing).isNotNull();
    assertThat(missing.path("reason").asText()).isEqualTo("MISSING_REQUIRED_SOURCE");
    assertThat(missing.path("required").asBoolean()).isTrue();
    assertThat(input.path("bodyStore").toString()).doesNotContain(unrelatedPath, unrelatedText);
    assertThat(input.path("sourceUnits").toString()).doesNotContain(unrelatedPath, unrelatedText);

    JsonNode backendOperation = rowContaining(input.path("useInventory"), "BACKEND_OPERATION");
    assertThat(backendOperation).isNotNull();
    assertThat(backendOperation).isNotEqualTo(pageOperation);
    assertThat(rowsContaining(input.path("useInventory"), "BACKEND_OPERATION")).hasSize(1);
    assertThat(rowsContaining(input.path("useInventory"), "PAGE_OPERATION")).hasSize(1);
  }

  private OntologyUseMaterials prepare(ObjectNode... entries) {
    LinkedHashMap<String, JsonNode> map = new LinkedHashMap<>();
    for (ObjectNode entry : entries) map.put(entry.path("entryId").asText(), entry);
    return projector.prepareUses(new OntologyEvidenceCorpus(SOURCE_KEY, map));
  }

  private OntologyUseMaterials prepareWithSupport(
      ObjectNode entry, OntologySourceSupport support) {
    return prepareWithSupport(projector, support, entry);
  }

  private OntologyUseMaterials prepareWithSupport(
      OntologyReadingProjector readingProjector,
      ObjectNode entry,
      OntologySourceSupport support) {
    return prepareWithSupport(readingProjector, support, entry);
  }

  private OntologyUseMaterials prepareWithSupport(
      OntologyReadingProjector readingProjector,
      OntologySourceSupport support,
      ObjectNode... entries) {
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    LinkedHashMap<String, JsonNode> sourceBoundEntries = new LinkedHashMap<>();
    for (ObjectNode entry : entries) {
      ObjectNode sourceBoundEntry = entry.deepCopy();
      sourceBoundEntry.put("sourceKey", sourceKey);
      sourceBoundEntries.put(sourceBoundEntry.path("entryId").asText(), sourceBoundEntry);
    }
    return readingProjector
        .prepareUses(new OntologyEvidenceCorpus(sourceKey, sourceBoundEntries).withSourceSupport(support));
  }

  private OntologyUseMaterials prepareWithIndependentPageSupport(ObjectNode entry) {
    return prepareWithSupport(
        entry,
        sourceSupport(
            Map.of(PAGE_PATH, independentSelectionPage()),
            List.of()));
  }

  private static ObjectNode xmlDependencyStatusEntry() {
    String xml =
        "<mapper namespace=\"neutral.StatusMapper\">\n"
            + "  <sql id=\"common\">status_value</sql>\n"
            + "  <select id=\"declared\"><include refid=\"neutral.StatusMapper.common\"/></select>\n"
            + "  <select id=\"static\"><include refid=\"neutral.StatusMapper.common\"/></select>\n"
            + "  <select id=\"missing\"><include refid=\"neutral.StatusMapper.absent\"/></select>\n"
            + "</mapper>\n";
    ObjectNode entry =
        JSON.createObjectNode()
            .put("entryId", "xml-dependency-status-entry")
            .put("sourceKey", SOURCE_KEY);
    ObjectNode persistence = entry.putObject("persistence");
    ObjectNode resource = persistence.putArray("resources").addObject();
    resource
        .put("resourcePath", "mapper/status.xml")
        .put("namespace", "neutral.StatusMapper")
        .put("rawSource", xml);

    ArrayNode statements = persistence.putArray("statements");
    addXmlStatusStatement(statements, "stmt-declared", "declared", "DECLARED");
    addXmlStatusStatement(statements, "stmt-static", "static", "RESOLVED_STATIC");
    addXmlStatusStatement(statements, "stmt-missing", "missing", "DECLARED");
    persistence.putArray("bindings");
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    return entry;
  }

  private static ObjectNode xmlDiamondDependencyEntry() {
    String xml =
        "<mapper namespace=\"neutral.DiamondMapper\">\n"
            + "  <sql id=\"a\">shared_value</sql>\n"
            + "  <sql id=\"b\"><include refid=\"neutral.DiamondMapper.a\"/>branch_value</sql>\n"
            + "  <select id=\"root\"><include refid=\"neutral.DiamondMapper.a\"/><include refid=\"neutral.DiamondMapper.b\"/></select>\n"
            + "</mapper>\n";
    return xmlClosureEntry(
        "xml-diamond-dependency-entry",
        "neutral.DiamondMapper",
        xml,
        "stmt-diamond-root",
        "root");
  }

  private static ObjectNode xmlCycleDependencyEntry() {
    String xml =
        "<mapper namespace=\"neutral.CycleMapper\">\n"
            + "  <sql id=\"a\"><include refid=\"neutral.CycleMapper.b\"/>cycle_a</sql>\n"
            + "  <sql id=\"b\"><include refid=\"neutral.CycleMapper.a\"/>cycle_b</sql>\n"
            + "  <select id=\"root\"><include refid=\"neutral.CycleMapper.a\"/></select>\n"
            + "</mapper>\n";
    return xmlClosureEntry(
        "xml-cycle-dependency-entry", "neutral.CycleMapper", xml, "stmt-cycle-root", "root");
  }

  private static ObjectNode xmlClosureEntry(
      String entryId, String namespace, String xml, String statementRef, String statementId) {
    ObjectNode entry = JSON.createObjectNode().put("entryId", entryId).put("sourceKey", SOURCE_KEY);
    ObjectNode persistence = entry.putObject("persistence");
    persistence
        .putArray("resources")
        .addObject()
        .put("resourcePath", "mapper/closure.xml")
        .put("namespace", namespace)
        .put("rawSource", xml);
    persistence
        .putArray("statements")
        .addObject()
        .put("statementRef", statementRef)
        .put("resourceRef", "mapper/closure.xml")
        .put("namespace", namespace)
        .put("statementKind", "select")
        .put("statementId", statementId)
        .put("databaseId", "default")
        .putArray("dependencyRefs");
    persistence.putArray("bindings");
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    return entry;
  }

  private static ObjectNode xmlAmbiguousDependencyEntry() {
    String firstResource =
        "<mapper namespace=\"neutral.AmbiguousMapper\">\n"
            + "  <select id=\"ambiguous\"><include refid=\"neutral.AmbiguousMapper.common\"/></select>\n"
            + "  <sql id=\"common\">first</sql>\n"
            + "</mapper>\n";
    String secondResource =
        "<mapper namespace=\"neutral.AmbiguousMapper\">\n"
            + "  <sql id=\"common\">second</sql>\n"
            + "</mapper>\n";
    ObjectNode entry =
        JSON.createObjectNode()
            .put("entryId", "xml-ambiguous-dependency-entry")
            .put("sourceKey", SOURCE_KEY);
    ObjectNode persistence = entry.putObject("persistence");
    ArrayNode resources = persistence.putArray("resources");
    resources
        .addObject()
        .put("resourcePath", "mapper/ambiguous-a.xml")
        .put("namespace", "neutral.AmbiguousMapper")
        .put("rawSource", firstResource);
    resources
        .addObject()
        .put("resourcePath", "mapper/ambiguous-b.xml")
        .put("namespace", "neutral.AmbiguousMapper")
        .put("rawSource", secondResource);
    ArrayNode statements = persistence.putArray("statements");
    ObjectNode statement = statements.addObject();
    statement
        .put("statementRef", "stmt-ambiguous")
        .put("resourceRef", "mapper/ambiguous-a.xml")
        .put("namespace", "neutral.AmbiguousMapper")
        .put("statementKind", "select")
        .put("statementId", "ambiguous")
        .put("databaseId", "default")
        .putArray("dependencyRefs")
        .addObject()
        .put("kind", "INCLUDE")
        .put("reference", "neutral.AmbiguousMapper.common")
        .put("resolution", "DECLARED");
    persistence.putArray("bindings");
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    return entry;
  }

  private static ObjectNode xmlUnmatchedDependencyEntry() {
    String xml =
        "<mapper namespace=\"neutral.DependencyMapper\">\n"
            + "  <sql id=\"real\">real_sql</sql>\n"
            + "  <sql id=\"unrelated\">unrelated_sql</sql>\n"
            + "  <select id=\"plain\">SELECT 1</select>\n"
            + "  <select id=\"matching\"><include refid=\"neutral.DependencyMapper.real\"/></select>\n"
            + "</mapper>\n";
    ObjectNode entry =
        JSON.createObjectNode()
            .put("entryId", "xml-unmatched-dependency-entry")
            .put("sourceKey", SOURCE_KEY);
    ObjectNode persistence = entry.putObject("persistence");
    persistence
        .putArray("resources")
        .addObject()
        .put("resourcePath", "mapper/dependency.xml")
        .put("namespace", "neutral.DependencyMapper")
        .put("rawSource", xml);
    ArrayNode statements = persistence.putArray("statements");
    addXmlDependencyStatement(
        statements,
        "stmt-unmatched",
        "plain",
        "SELECT",
        "neutral.DependencyMapper.unrelated",
        "DECLARED");
    addXmlDependencyStatement(
        statements,
        "stmt-matching",
        "matching",
        "SELECT",
        "neutral.DependencyMapper.real",
        "DECLARED");
    addXmlDependencyStatement(
        statements,
        "stmt-saved-only",
        "savedOnlyMissing",
        "SELECT",
        "neutral.DependencyMapper.savedOnlyMissing",
        "DECLARED");
    persistence.putArray("bindings");
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    return entry;
  }

  private static void addXmlDependencyStatement(
      ArrayNode statements,
      String statementRef,
      String statementId,
      String kind,
      String dependency,
      String resolution) {
    ObjectNode statement = statements.addObject();
    statement
        .put("statementRef", statementRef)
        .put("resourceRef", "mapper/dependency.xml")
        .put("namespace", "neutral.DependencyMapper")
        .put("statementKind", kind.toLowerCase())
        .put("statementId", statementId)
        .put("databaseId", "default");
    statement
        .putArray("dependencyRefs")
        .addObject()
        .put("kind", "INCLUDE")
        .put("reference", dependency)
        .put("resolution", resolution);
  }

  private static ObjectNode opaqueNativeWriteEntry(String methodKey) {
    String mapper = "neutral.NativeMapper";
    String java = "package neutral;\npublic interface NativeMapper {\n  int save(NeutralRecord record);\n}\n";
    String declaration = "  int save(NeutralRecord record);\n";
    String xml =
        "<mapper namespace=\""
            + mapper
            + "\">\n"
            + "  <insert id=\"save\">INSERT INTO native_record (id, code) VALUES (#{id}, #{code})</insert>\n"
            + "</mapper>\n";
    ObjectNode entry =
        JSON.createObjectNode()
            .put("entryId", "opaque-native-write-entry")
            .put("sourceKey", SOURCE_KEY);
    ObjectNode method = entry.putObject("java").putArray("methods").addObject();
    int declarationStart = java.indexOf(declaration);
    method
        .put("methodKey", methodKey)
        .put("kind", "METHOD")
        .put("declaringType", "NativeMapper")
        .put("name", "save")
        .put("bodyPresent", false)
        .set("source", sourceSlice(OPAQUE_JAVA_PATH, java, declarationStart, declaration.length()));
    ObjectNode persistence = entry.putObject("persistence");
    persistence
        .putArray("resources")
        .addObject()
        .put("resourcePath", "mapper/native.xml")
        .put("namespace", mapper)
        .put("rawSource", xml);
    persistence
        .putArray("statements")
        .addObject()
        .put("statementRef", "stmt-native")
        .put("resourceRef", "mapper/native.xml")
        .put("namespace", mapper)
        .put("statementKind", "insert")
        .put("statementId", "save")
        .put("databaseId", "default")
        .putArray("dependencyRefs");
    ArrayNode bindings = persistence.putArray("bindings");
    nativeBinding(bindings, "binding-native", mapper, methodKey, "stmt-native");
    nativeBinding(bindings, "binding-native-wrong-owner", "neutral.WrongMapper", methodKey, "stmt-native");
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    return entry;
  }

  static ObjectNode p06NativeWriteEntry(String methodKey) {
    return opaqueNativeWriteEntry(methodKey);
  }

  private static void nativeBinding(
      ArrayNode bindings,
      String bindingKey,
      String mapper,
      String methodKey,
      String statementRef) {
    bindings
        .addObject()
        .put("bindingKey", bindingKey)
        .put("javaInterfaceFqn", mapper)
        .put("methodKey", methodKey)
        .put("methodSignature", "save(NeutralRecord)")
        .put("candidateNature", "EXACT_NAMESPACE_AND_METHOD_ID")
        .putArray("statementRefs")
        .addObject()
        .put("statementRef", statementRef)
        .put("databaseId", "default");
  }

  private static OntologySourceSupport opaqueNativeSourceSupport(String methodKey) {
    var publicationContext = OntologyT09T11Fixture.context();
    SelectedSourceBasis basis = publicationContext.sourceBasis();
    String snapshot = basis.snapshotId().value();
    String javaPath = OPAQUE_JAVA_PATH;
    String java =
        "package neutral;\npublic interface NativeMapper {\n  int save(NeutralRecord record);\n}\n";
    String declaration = "  int save(NeutralRecord record);\n";
    int declarationStart = java.indexOf(declaration);
    ObjectNode methodSource = sourceSlice(javaPath, java, declarationStart, declaration.length());
    SourceRange exactMethodRange =
        new SourceRange(
            methodSource.path("startOffsetUtf16").asInt(),
            methodSource.path("lengthUtf16").asInt(),
            methodSource.path("startLine").asInt(),
            methodSource.path("endLine").asInt());
    byte[] bytes = java.getBytes(StandardCharsets.UTF_8);
    String sha = sha256(java);
    VerifiedSourceTextSet sources =
        new VerifiedSourceTextSet(
            snapshot,
            "COMPLETE_CAPTURE",
            true,
            reference("capability-profile", "4"),
            reference("source-inventory", "5"),
            reference("verified-snapshot", "6"),
            publicationContext.controls(),
            List.of(
                new VerifiedSourceTextDocument(
                    ArtifactId.parse("source-file:" + sha),
                    javaPath,
                    "100644",
                    "text/x-java-source",
                    bytes.length,
                    Sha256Digest.parse(sha),
                    ImmutableBytes.copyOf(bytes))));
    JavaDeclarationCatalog.MethodDeclarationView method =
        new JavaDeclarationCatalog.MethodDeclarationView(
            methodKey,
            "neutral.NativeMapper",
            "save",
            "METHOD",
            List.of(),
            List.of(
                new JavaDeclarationCatalog.ParameterView(
                    0, "record", "NeutralRecord", false, List.of())),
            "int",
            List.of(),
            javaPath,
            exactMethodRange,
            false);
    JavaDeclarationCatalog.TypeDeclaration type =
        new JavaDeclarationCatalog.TypeDeclaration(
            javaPath,
            fullRange(java),
            "neutral.NativeMapper",
            "INTERFACE",
            List.of(),
            List.of(),
            List.of(methodKey),
            List.of());
    JavaDeclarationCatalog catalog =
        new JavaDeclarationCatalog(
            snapshot,
            List.of(javaPath),
            List.of(type),
            List.of(method),
            List.of(),
            List.of(),
            Map.of());
    return new OntologySourceSupport(basis, catalog, sources, null);
  }

  private static void addXmlStatusStatement(
      ArrayNode statements, String statementRef, String statementId, String resolution) {
    ObjectNode statement = statements.addObject();
    ObjectNode dependency = statement.putArray("dependencyRefs").addObject();
    statement
        .put("statementRef", statementRef)
        .put("resourceRef", "mapper/status.xml")
        .put("namespace", "neutral.StatusMapper")
        .put("statementKind", "select")
        .put("statementId", statementId)
        .put("databaseId", "default");
    dependency
        .put("kind", "INCLUDE")
        .put(
            "reference",
            statementId.equals("missing")
                ? "neutral.StatusMapper.absent"
                : "neutral.StatusMapper.common")
        .put("resolution", resolution);
  }

  private static void assertIndependentSelectionMembership(OntologyUseMaterials materials) {
    ObjectNode input = materials.input();
    ObjectNode sourceMap = materials.sourceMap();
    String selectionA = privateSelectionAlias(sourceMap, "selection-context-a:direct-call");
    String selectionB = privateSelectionAlias(sourceMap, "selection-context-b:direct-call");

    assertThat(rowsWithRole(input.path("useInventory"), "PAGE_OPERATION")).hasSize(1);
    assertThat(rowsWithRole(input.path("useInventory"), "SOURCE_SELECTION")).hasSize(2);
    assertSelectionRefs(input, privateSourceUnitAlias(sourceMap, "unit-picker-a"), selectionA);
    assertSelectionRefs(input, privateSourceUnitAlias(sourceMap, "unit-picker-b"), selectionB);
    assertSelectionRefs(
        input,
        privateSourceUnitAlias(sourceMap, "unit-shared-picker"),
        selectionA,
        selectionB);
    assertSelectionRefs(
        input,
        privateSourceUnitAlias(sourceMap, "unit-http-client"));
    assertSelectionRefs(input, privateSourceUnitAlias(sourceMap, "unit-submit"));
  }

  private static void assertSelectionRefs(
      ObjectNode input, String sourceUnitRef, String... expectedSelectionRefs) {
    JsonNode unit = rowWithField(input.path("sourceUnits"), "unitRef", sourceUnitRef);
    assertThat(unit).isNotNull();
    assertThat(textValues(unit.path("selectionRefs")))
        .containsExactlyInAnyOrder(expectedSelectionRefs);
  }

  private static ObjectNode frontendEntry(String entryId) {
    String page = "const submit = (form) => form;\n";
    return frontendEntryWithPage(
        entryId,
        page,
        page,
        sha256(page));
  }

  private static ObjectNode frontendEntryWithPage(
      String entryId, String fullPage, String savedUnitText, String sourceSha256) {
    ObjectNode entry = JSON.createObjectNode().put("entryId", entryId).put("sourceKey", SOURCE_KEY);
    ObjectNode frontend = entry.putObject("frontend");

    String sourceUnitId = "unit-submit";
    int savedStart = fullPage.indexOf(savedUnitText);
    if (savedStart < 0) throw new AssertionError("saved frontend unit must be a page slice");
    ArrayNode units = frontend.putArray("units");
    addUnit(units, sourceUnitId, PAGE_PATH, sourceSha256, "FUNCTION", savedUnitText, fullPage, savedStart);

    frontend.putArray("requestUses");
    ArrayNode candidates = frontend.putArray("candidateRequestUses");
    ObjectNode candidate = candidates.addObject();
    candidate.putArray("candidateEntryIds").add(entryId);
    candidate.put("reason", "the saved request has no confirmed backend address");
    candidate.put("resolution", "UNRESOLVED_REQUEST");
    candidate.putArray("sourceUnitIds").add(sourceUnitId);
    candidate.putArray("pageContexts");
    String requestCall = "post('/reservation/submit', form)";
    int requestStart = fullPage.indexOf(requestCall, savedStart);
    if (requestStart < 0) {
      requestCall = savedUnitText;
      requestStart = savedStart;
    }
    ObjectNode callRange = rangeInText(fullPage, requestStart, requestCall.length());
    ObjectNode savedRequest =
        request(
            PAGE_PATH,
            "ReservationPage#default",
            "request-page-" + entryId,
            sourceSha256,
            "/reservation/submit",
            requestCall,
            callRange,
            sourceUnitId,
            rangeInText(fullPage, savedStart, savedUnitText.length()),
            null,
            null);
    candidate.set("request", savedRequest);
    frontend.putArray("pageContexts");
    return entry;
  }

  static OntologyReadingProjector actualProjectionProjector() {
    return new OntologyReadingProjector(actualProjectionSyntaxTool());
  }

  private static NodeFrontendSyntaxTool actualProjectionSyntaxTool() {
    return new NodeFrontendSyntaxTool(
        Path.of("node"),
        FrontendToolIdentity.frameworkHelperScript(),
        Duration.ofSeconds(10),
        2 * 1024 * 1024);
  }

  static ObjectNode actualProjectionEntry(
      String entryId, String page, String sourceSha256) {
    String submit = functionSlice(page, "function submit");
    String picker = functionSlice(page, "function openPicker");
    ObjectNode entry = frontendEntryWithPage(entryId, page, submit, sourceSha256);
    ObjectNode frontend = entry.with("frontend");
    ArrayNode units = frontend.withArray("units");
    units.removeAll();
    int submitStart = page.indexOf(submit);
    int pickerStart = page.indexOf(picker);
    addUnit(units, "unit-submit", PAGE_PATH, sourceSha256, "FUNCTION", submit, page, submitStart);
    addUnit(units, "unit-picker", PAGE_PATH, sourceSha256, "FUNCTION", picker, page, pickerStart);

    ObjectNode candidate = (ObjectNode) frontend.withArray("candidateRequestUses").get(0);
    candidate.withArray("sourceUnitIds").removeAll();
    candidate.withArray("sourceUnitIds").add("unit-submit").add("unit-picker");
    ArrayNode pages = frontend.withArray("pageContexts");
    addPageContext(
        pages,
        page,
        "actual-projection-context",
        "ReservationPage#actual",
        sourceSha256,
        "request-page-" + entryId,
        "request-page-" + entryId,
        "ready",
        "unit-submit",
        submitStart,
        submit.length(),
        "unit-picker",
        pickerStart,
        picker.length(),
        "unit-picker",
        pickerStart,
        picker.length());
    JsonNode directCall = null;
    JsonNode actualPageContext = pages.get(pages.size() - 1);
    for (JsonNode observation : actualPageContext.path("observations")) {
      if ("DIRECT_CALL".equals(observation.path("kind").asText())) {
        directCall = observation;
        break;
      }
    }
    assertThat(directCall).isNotNull();
    JsonNode callRange = directCall.path("callRange");
    int callStart = callRange.path("startOffsetUtf16").asInt(-1);
    int callLength = callRange.path("lengthUtf16").asInt(-1);
    assertThat(callRange.isObject()).isTrue();
    assertThat(callStart).isGreaterThanOrEqualTo(submitStart);
    assertThat(callStart + callLength).isLessThanOrEqualTo(submitStart + submit.length());
    assertThat(page.substring(callStart, callStart + callLength))
        .isEqualTo("openPicker(selectedId)");
    candidate.withArray("pageContexts").add(pages.get(pages.size() - 1).deepCopy());
    return entry;
  }

  static ObjectNode missingKnownRequestPageEntry(String entryId, String pageSha256) {
    ObjectNode entry = JSON.createObjectNode().put("entryId", entryId).put("sourceKey", SOURCE_KEY);
    ObjectNode frontend = entry.putObject("frontend");
    frontend.putArray("units");
    frontend.putArray("requestUses");
    frontend.putArray("pageContexts");
    ObjectNode candidate = frontend.putArray("candidateRequestUses").addObject();
    candidate.putArray("candidateEntryIds").add(entryId);
    candidate
        .put("reason", "the known request page is required for source-first preparation")
        .put("resolution", "UNRESOLVED_REQUEST");
    candidate.putArray("sourceUnitIds");
    candidate.putArray("pageContexts");
    String requestText = "submitMissing(payload)";
    ObjectNode savedRequest =
        request(
            PAGE_PATH,
            "ReservationPage#missing",
            "request-missing-known-request-page",
            pageSha256,
            "/reservation/missing",
            requestText,
            rangeInText(requestText, 0, requestText.length()),
            "missing-request-unit",
            rangeInText(requestText, 0, requestText.length()),
            null,
            null);
    candidate.set("request", savedRequest);
    return entry;
  }

  static String actualProjectionPageText() {
    return "<template>\r\n"
        + "  <form class=\"static\" style=\"color: red\" :class=\"formClass\" v-if=\"ready\" "
        + "@submit.prevent=\"submit\" v-decorator=\"['reservationId', rules.reservationId]\">\r\n"
        + "    <h1>Neutral reservation heading 😀</h1>\r\n"
        + "  </form>\r\n"
        + "</template>\r\n"
        + "<script>\r\n"
        + "function submit(form) {\r\n"
        + "  const model = Object.assign(this.model, form.formValue);\r\n"
        + "  const selectedId = form.selectedId;\r\n"
        + "  openPicker(selectedId);\r\n"
        + "  model.kind = 'alpha';\r\n"
        + "  const payload = { reservationId: form.reservationId };\r\n"
        + "  const registered = registerReservationFields(form);\r\n"
        + "  const serialized = JSON.stringify(payload);\r\n"
        + "  return post('/reservation/submit', serialized);\r\n"
        + "}\r\n"
        + "function openPicker(selectionId) { return selectionId; }\r\n"
        + "</script>\r\n"
        + "<style>\r\n"
        + ".reservation-form { color: red; }\r\n"
        + "</style>\r\n";
  }

  private static String functionSlice(String page, String signature) {
    int start = page.indexOf(signature);
    int end = page.indexOf("}\r\n", start);
    if (start < 0 || end < 0) throw new AssertionError("function slice is absent: " + signature);
    return page.substring(start, end + 1);
  }

  private static String styleBlock(String page) {
    int start = page.indexOf("<style>");
    int end = page.indexOf("</style>", start);
    if (start < 0 || end < 0) throw new AssertionError("style block is absent");
    return page.substring(start, end + "</style>".length());
  }

  private static long utf8Bytes(String text) {
    return text.getBytes(StandardCharsets.UTF_8).length;
  }

  private static ObjectNode independentSelectionEntry() {
    String pickerA = callerBody("choosePrimary");
    String pickerB = callerBody("chooseSecondary");
    String sharedPicker = sharedPickerBody();
    String submit = submitBody();
    String client = httpClientBody();
    String page = pickerA + pickerB + sharedPicker + submit + client;
    String sha = sha256(page);
    ObjectNode entry = frontendEntryWithPage("independent-selection-entry", page, pickerA, sha);
    ObjectNode frontend = entry.with("frontend");
    ArrayNode units = frontend.withArray("units");
    units.removeAll();
    int pickerAStart = page.indexOf(pickerA);
    int pickerBStart = page.indexOf(pickerB, pickerAStart + pickerA.length());
    int sharedStart = page.indexOf(sharedPicker, pickerBStart + pickerB.length());
    int submitStart = page.indexOf(submit, sharedStart + sharedPicker.length());
    int clientStart = page.indexOf(client, submitStart + submit.length());
    addUnit(units, "unit-picker-a", PAGE_PATH, sha, "FUNCTION", pickerA, page, pickerAStart);
    addUnit(units, "unit-picker-b", PAGE_PATH, sha, "FUNCTION", pickerB, page, pickerBStart);
    addUnit(
        units,
        "unit-shared-picker",
        PAGE_PATH,
        sha,
        "FUNCTION",
        sharedPicker,
        page,
        sharedStart);
    addUnit(units, "unit-submit", PAGE_PATH, sha, "FUNCTION", submit, page, submitStart);
    addUnit(units, "unit-http-client", PAGE_PATH, sha, "FUNCTION", client, page, clientStart);

    ArrayNode pages = frontend.withArray("pageContexts");
    addPageContext(
        pages,
        page,
        "selection-context-a",
        "ReservationPage#pickerA",
        sha,
        "request-picker-a",
        "request-submit",
        "selectionType === 'PRIMARY'",
        "unit-picker-a",
        pickerAStart,
        pickerA.length(),
        "unit-shared-picker",
        sharedStart,
        sharedPicker.length(),
        "unit-http-client",
        clientStart,
        client.length());
    addPageContext(
        pages,
        page,
        "selection-context-b",
        "ReservationPage#pickerB",
        sha,
        "request-picker-b",
        "request-submit",
        "selectionType === 'SECONDARY'",
        "unit-picker-b",
        pickerBStart,
        pickerB.length(),
        "unit-shared-picker",
        sharedStart,
        sharedPicker.length(),
        "unit-http-client",
        clientStart,
        client.length());
    ArrayNode candidates = frontend.withArray("candidateRequestUses");
    candidates.removeAll();
    addCandidate(
        candidates,
        pages,
        "request-submit",
        "ReservationPage#default",
        sha,
        List.of("unit-submit", "unit-http-client"),
        List.of("selection-context-a", "selection-context-b"),
        page,
        submitStart,
        submit.length(),
        "post('/reservation/submit', form)",
        "unit-http-client",
        clientStart,
        client.length());

    ArrayNode requestUses = frontend.withArray("requestUses");
    requestUses.removeAll();
    return entry;
  }

  private static String independentSelectionPage() {
    return callerBody("choosePrimary")
        + callerBody("chooseSecondary")
        + sharedPickerBody()
        + submitBody()
        + httpClientBody();
  }

  private static ObjectNode directCall(ObjectNode entry, int contextIndex) {
    JsonNode pageContext = entry.path("frontend").path("pageContexts").get(contextIndex);
    if (!pageContext.isObject()) throw new AssertionError("page context must be an object");
    JsonNode observation = pageContext.path("observations").get(0);
    if (!observation.isObject()) throw new AssertionError("direct call must be an object");
    return (ObjectNode) observation;
  }

  private static String samePhysicalReferenceWithLengthOne(String reference) {
    int lengthSeparator = reference.lastIndexOf(':');
    if (lengthSeparator < 0) throw new AssertionError("physical reference has no length");
    return reference.substring(0, lengthSeparator + 1) + "1";
  }

  private static void assertNoUnitsAttachedToSelection(
      OntologyUseMaterials materials, String originalSelection) {
    String selectionKey = privateSelectionAlias(materials.sourceMap(), originalSelection);
    assertThat(selectionKey).isNotBlank();
    ObjectNode input = materials.input();
    ObjectNode receipt = materials.organizationReceipt();
    for (JsonNode unit : input.path("sourceUnits")) {
      assertThat(textValues(unit.path("selectionRefs"))).doesNotContain(selectionKey);
    }
    assertThat(rowsContaining(receipt.path("originalInventory"), "unit-picker-a")).hasSize(1);
    assertThat(rowsContaining(receipt.path("originalInventory"), "unit-picker-b")).hasSize(1);
    assertThat(materials.sourceMap().toString()).contains("unit-picker-a", "unit-picker-b");
  }

  private static String privateSelectionAlias(ObjectNode sourceMap, String original) {
    for (JsonNode alias : sourceMap.path("aliases").path("selections")) {
      if (original.equals(alias.path("original").asText())) {
        String value = alias.path("alias").asText();
        if (!value.isBlank()) return value;
      }
    }
    throw new AssertionError("No private selection mapping for: " + original);
  }

  private static ObjectNode renamedEntry(ObjectNode entry, String entryId) {
    String previous = entry.path("entryId").asText();
    entry.put("entryId", entryId);
    for (JsonNode candidate : entry.path("frontend").path("candidateRequestUses")) {
      ArrayNode ids = (ArrayNode) candidate.path("candidateEntryIds");
      for (int index = 0; index < ids.size(); index++) {
        if (previous.equals(ids.get(index).asText())) {
          ids.set(index, JSON.getNodeFactory().textNode(entryId));
        }
      }
    }
    return entry;
  }

  private static ObjectNode addSharedJavaMethod(ObjectNode entry) {
    ObjectNode method = entry.putObject("java").putArray("methods").addObject();
    method
        .put("methodKey", JAVA_METHOD_KEY)
        .put("kind", "METHOD")
        .put("declaringType", "neutral.ReservationService")
        .put("name", "calculate")
        .put("bodyPresent", true)
        .set("source", source(JAVA_PATH, JAVA_BODY));
    return entry;
  }

  private static ObjectNode javaEntry(String entryId) {
    ObjectNode entry = JSON.createObjectNode().put("entryId", entryId).put("sourceKey", SOURCE_KEY);
    ObjectNode method = entry.putObject("java").putArray("methods").addObject();
    method
        .put("methodKey", "neutral.ReservationService#handle()")
        .put("kind", "METHOD")
        .put("declaringType", "neutral.ReservationService")
        .put("name", "handle")
        .put("bodyPresent", true)
        .set("source", source(JAVA_PATH, JAVA_BODY));
    return entry;
  }

  private static ObjectNode javaEntryWithDiagnostics(String entryId) {
    ObjectNode entry = JSON.createObjectNode().put("entryId", entryId).put("sourceKey", SOURCE_KEY);
    ObjectNode java = entry.putObject("java");
    ObjectNode method = java.putArray("methods").addObject();
    method
        .put("methodKey", JAVA_METHOD_KEY)
        .put("kind", "METHOD")
        .put("declaringType", "neutral.ReservationService")
        .put("name", "calculate")
        .put("signature", "calculate(String)")
        .put("bodyPresent", true)
        .set("source", source(JAVA_PATH, JAVA_BODY));
    ArrayNode controls = method.putArray("controls");
    ObjectNode assignment = controls.addObject();
    assignment.put("kind", "ASSIGNMENT").put("expression", "int total = repository.lookup(itemId);");
    assignment.set(
        "sourceRange",
        rangeInText(JAVA_BODY, JAVA_BODY.indexOf("int total"), "int total = repository.lookup(itemId);".length()));
    ArrayNode exits = method.putArray("exits");
    ObjectNode exit = exits.addObject();
    exit.put("kind", "RETURN").put("expression", "return total;");
    exit.set(
        "sourceRange",
        rangeInText(JAVA_BODY, JAVA_BODY.indexOf("return total;"), "return total;".length()));
    ObjectNode supporting = java.putArray("supportingSources").addObject();
    supporting.put("kind", "IMPLEMENTATION_CANDIDATE").put("reason", "saved supporting source identity");
    supporting.set("source", source(JAVA_SUPPORT_PATH, JAVA_SUPPORT_BODY));
    ArrayNode observations = java.putArray("observations");
    ObjectNode nonLiteral = observations.addObject();
    nonLiteral
        .put("observationId", "java-observation:non-literal-assignment")
        .put("callKey", JAVA_METHOD_KEY)
        .put("code", "NON_LITERAL_ASSIGNMENT")
        .put("detail", "synthetic neutral fixture observation");
    ObjectNode duplicate = observations.addObject();
    duplicate
        .put("observationId", "java-observation:duplicate-syntax")
        .put("callKey", JAVA_METHOD_KEY)
        .put("code", "DUPLICATE_SYNTAX_REPRESENTATION")
        .put("detail", "synthetic neutral fixture observation");
    return entry;
  }

  static OntologySourceSupport sourceSupport(
      Map<String, String> fileTexts, List<OntologySourceSupport.FrontendDependency> dependencies) {
    var publicationContext = OntologyT09T11Fixture.context();
    SelectedSourceBasis basis = publicationContext.sourceBasis();
    String snapshot = basis.snapshotId().value();
    List<VerifiedSourceTextDocument> documents = new ArrayList<>();
    for (Map.Entry<String, String> file : fileTexts.entrySet()) {
      byte[] bytes = file.getValue().getBytes(StandardCharsets.UTF_8);
      String sha = sha256(file.getValue());
      documents.add(
          new VerifiedSourceTextDocument(
              ArtifactId.parse("source-file:" + sha),
              file.getKey(),
              "100644",
              mediaType(file.getKey()),
              bytes.length,
              Sha256Digest.parse(sha),
              ImmutableBytes.copyOf(bytes)));
    }
    VerifiedSourceTextSet sources =
        new VerifiedSourceTextSet(
            snapshot,
            "COMPLETE_CAPTURE",
            true,
            reference("capability-profile", "1"),
            reference("source-inventory", "2"),
            reference("verified-snapshot", "3"),
            publicationContext.controls(),
            documents);

    List<JavaDeclarationCatalog.MethodDeclarationView> methods = new ArrayList<>();
    List<JavaDeclarationCatalog.TypeDeclaration> types = new ArrayList<>();
    if (fileTexts.containsKey(JAVA_PATH)) {
      SourceRange fullRange = fullRange(JAVA_BODY);
      methods.add(
          new JavaDeclarationCatalog.MethodDeclarationView(
              JAVA_METHOD_KEY,
              "neutral.ReservationService",
              "calculate",
              "METHOD",
              List.of(),
              List.of(new JavaDeclarationCatalog.ParameterView(0, "itemId", "String", false, List.of())),
              "int",
              List.of(),
              JAVA_PATH,
              fullRange,
              true));
      types.add(
          new JavaDeclarationCatalog.TypeDeclaration(
              JAVA_PATH,
              fullRange,
              "neutral.ReservationService",
              "CLASS",
              List.of(),
              List.of(),
              List.of(JAVA_METHOD_KEY),
              List.of()));
    }
    JavaDeclarationCatalog catalog =
        new JavaDeclarationCatalog(
            snapshot,
            new ArrayList<>(fileTexts.keySet()),
            types,
            methods,
            List.of(),
            List.of(),
            Map.of());
    return new OntologySourceSupport(
        basis, catalog, sources, null, List.copyOf(dependencies));
  }

  static OntologySourceSupport actualProjectionSourceSupport(String page) {
    return sourceSupport(Map.of(PAGE_PATH, page), List.of());
  }

  static OntologyUseTaskPlannerTest.Fixture p06ActualProjectionFixture(String page) {
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(actualProjectionSourceSupport(page).basis());
    String entryId = "p06-actual-projection-entry";
    String sourceSha256 = sha256(page);
    ObjectNode entry = actualProjectionEntry(entryId, page, sourceSha256);
    entry.put("sourceKey", sourceKey);
    OntologySourceSupport support = actualProjectionSourceSupport(page);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(sourceKey, Map.of(entryId, entry)).withSourceSupport(support);
    OntologyUseMaterials materials = actualProjectionProjector().prepareUses(corpus);
    return new OntologyUseTaskPlannerTest.Fixture(
        corpus, materials, OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
  }

  private static ArtifactReference reference(String prefix, String digit) {
    String hex = digit.repeat(64);
    return new ArtifactReference(ArtifactId.parse(prefix + ":" + hex), Sha256Digest.parse(hex));
  }

  private static void addUnit(
      ArrayNode units,
      String unitId,
      String path,
      String sha,
      String kind,
      String text,
      String fullText,
      int start) {
    ObjectNode unit = units.addObject();
    unit.put("path", path)
        .put("sourceSha256", sha)
        .put("sourceUnitId", unitId)
        .put("sourceUnitKind", kind)
        .put("text", text);
    unit.set("sourceUnitRange", rangeInText(fullText, start, text.length()));
  }

  private static void addPageContext(
      ArrayNode pages,
      String fullPage,
      String contextId,
      String instanceKey,
      String sha,
      String requestId,
      String secondaryRequestId,
      String condition,
      String callerUnitId,
      int callerStart,
      int callerLength,
      String sharedUnitId,
      int sharedStart,
      int sharedLength,
      String clientUnitId,
      int clientStart,
      int clientLength) {
    String callerRef = unitRef(PAGE_PATH, "FUNCTION", callerStart, callerLength);
    String sharedRef =
        sharedUnitId == null
            ? null
            : unitRef(PAGE_PATH, "FUNCTION", sharedStart, sharedLength);
    String clientRef = unitRef(PAGE_PATH, "FUNCTION", clientStart, clientLength);
    ObjectNode page = pages.addObject();
    page.put("contextId", contextId)
        .put("instanceKey", instanceKey)
        .put("pagePath", PAGE_PATH)
        .put("sourceSha256", sha);
    page.putArray("requestIds").add(requestId).add(secondaryRequestId);
    ObjectNode requestCondition = page.putArray("requestConditions").addObject();
    requestCondition.put("branch", "THEN").put("expression", condition);
    requestCondition.set("range", rangeInText(fullPage, callerStart, callerLength));
    requestCondition.put("requestId", requestId).put("unitRef", callerRef);

    ArrayNode sourceUnits = page.putArray("sourceUnits");
    addPageSourceUnit(
        sourceUnits, fullPage, PAGE_PATH, sha, callerStart, callerLength, callerRef);
    if (sharedRef != null) {
      addPageSourceUnit(
          sourceUnits, fullPage, PAGE_PATH, sha, sharedStart, sharedLength, sharedRef);
    }
    addPageSourceUnit(
        sourceUnits, fullPage, PAGE_PATH, sha, clientStart, clientLength, clientRef);

    ArrayNode observations = page.putArray("observations");
    String directCall = "openPicker(selectedId)";
    int directStart = fullPage.indexOf(directCall, callerStart);
    if (directStart < 0) throw new AssertionError("picker call must be a page slice");
    ObjectNode direct = observations.addObject();
    direct
        .put("kind", "DIRECT_CALL")
        .put("observationId", contextId + ":direct-call")
        .put("callKey", contextId + ":open-picker")
        .put("fromUnitRef", callerRef)
        .put("toUnitRef", sharedRef)
        .put("detail", "variable component ref method call")
        .putNull("eventName");
    direct.putArray("formalParameters").add("selectionId");
    direct.putArray("actualArguments").add("selectedId");
    ObjectNode binding = direct.putArray("argumentBindings").addObject();
    binding
        .put("disposition", "PASSED")
        .put("expression", "selectedId")
        .put("parameterIndex", 0)
        .put("parameterName", "selectionId");
    direct.set("callRange", rangeInText(fullPage, directStart, directCall.length()));
  }

  private static void addPageSourceUnit(
      ArrayNode sourceUnits,
      String fullText,
      String path,
      String sha,
      int start,
      int length,
      String unitRef) {
    ObjectNode sourceUnit = sourceUnits.addObject();
    sourceUnit
        .put("sourcePath", path)
        .put("sourceSha256", sha)
        .put("sourceUnitKind", "FUNCTION")
        .put("unitRef", unitRef);
    sourceUnit.set("sourceUnitRange", rangeInText(fullText, start, length));
  }

  private static void addCandidate(
      ArrayNode candidates,
      ArrayNode pages,
      String requestId,
      String requestInstanceKey,
      String sha,
      List<String> sourceUnitIds,
      List<String> pageContextIds,
      String fullPage,
      int callerStart,
      int callerLength,
      String requestCall,
      String targetUnitId,
      int targetStart,
      int targetLength) {
    ObjectNode candidate = candidates.addObject();
    candidate.putArray("candidateEntryIds").add("independent-selection-entry");
    candidate.put("reason", "saved request branch is retained as a separate use");
    candidate.put("resolution", "UNRESOLVED_REQUEST");
    int requestStart = fullPage.indexOf(requestCall, callerStart);
    if (requestStart < 0) throw new AssertionError("request call must be a page slice");
    ObjectNode callerRange = rangeInText(fullPage, callerStart, callerLength);
    ObjectNode callRange = rangeInText(fullPage, requestStart, requestCall.length());
    ObjectNode savedRequest =
        request(
            PAGE_PATH,
            requestInstanceKey,
            requestId,
            sha,
            requestId.equals("request-submit")
                ? "/reservation/submit"
                : "/reservation/pick",
            requestCall,
            callRange,
            sourceUnitIds.get(0),
            callerRange,
            targetUnitId,
            rangeInText(fullPage, targetStart, targetLength));
    candidate.set("request", savedRequest);
    ArrayNode sourceUnits = candidate.putArray("sourceUnitIds");
    sourceUnitIds.forEach(sourceUnits::add);
    ArrayNode pageContextObjects = candidate.putArray("pageContexts");
    for (String pageContextId : pageContextIds) {
      JsonNode page = pageByContextId(pages, pageContextId);
      if (page == null || !page.isObject()) {
        throw new AssertionError("candidate pageContext must copy a complete page object");
      }
      pageContextObjects.add(page.deepCopy());
    }
  }

  private static ObjectNode request(
      String pagePath,
      String instanceKey,
      String requestId,
      String sha,
      String resolvedPath,
      String requestCall,
      ObjectNode callRange,
      String fromUnit,
      ObjectNode fromUnitRange,
      String toUnit,
      ObjectNode toUnitRange) {
    ObjectNode request = JSON.createObjectNode();
    ObjectNode argument = request.putArray("argumentBindings").addObject();
    argument
        .put("disposition", "PASSED")
        .put("expression", requestCall)
        .put("parameterIndex", 0)
        .put("parameterName", "payload");
    request
        .put("baseUrlExpression", "window.__CONFIG__.apiRoot")
        .put("baseUrlStaticFallback", "/api");
    request.set("callRange", callRange.deepCopy());
    request
        .put("httpMethod", "POST")
        .put("instanceKey", instanceKey)
        .put("pagePath", pagePath)
        .put("rawUrlExpression", "'" + resolvedPath + "'")
        .put("requestId", requestId)
        .put("resolvedPath", resolvedPath)
        .put("sourceSha256", sha)
        .putNull("requestOrigin");
    request.putArray("supportingSourceUnits");
    ArrayNode wrapperPath = request.putArray("wrapperPath");
    if (toUnit != null) {
      ObjectNode wrapper = wrapperPath.addObject();
      wrapper.set("callRange", callRange.deepCopy());
      wrapper
          .put("fromUnit", fromUnit)
          .put("sourcePath", pagePath)
          .put("sourceSha256", sha)
          .put("sourceUnitKind", "FUNCTION")
          .put("toUnit", toUnit);
      wrapper.set("sourceUnitRange", fromUnitRange.deepCopy());
    }
    return request;
  }

  private static ObjectNode source(String path, String text) {
    return JSON.createObjectNode()
        .put("path", path)
        .put("startLine", 1)
        .put("endLine", lineCount(text))
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", text.length())
        .put("text", text);
  }

  private static ObjectNode sourceSlice(String path, String fullText, int start, int length) {
    if (start < 0 || length < 0 || start > fullText.length() - length) {
      throw new AssertionError("fixture source range must select a real declaration");
    }
    int end = length == 0 ? start : start + length - 1;
    return JSON.createObjectNode()
        .put("path", path)
        .put("sha256", sha256(fullText))
        .put("startLine", lineNumberAt(fullText, start))
        .put("endLine", lineNumberAt(fullText, end))
        .put("startOffsetUtf16", start)
        .put("lengthUtf16", length)
        .put("text", fullText.substring(start, start + length));
  }

  private static ObjectNode range(int start, int length, int startLine, int endLine) {
    return JSON.createObjectNode()
        .put("startOffsetUtf16", start)
        .put("lengthUtf16", length)
        .put("startLine", startLine)
        .put("endLine", endLine);
  }

  private static String unitRef(String path, String kind, int start, int length) {
    return path + ":" + kind + ":" + start + ":" + length;
  }

  private static ObjectNode rangeInText(String text, int start, int length) {
    if (start < 0 || length < 0 || start > text.length() || length > text.length() - start) {
      throw new AssertionError("range must select a fixture text slice");
    }
    int endPosition = length == 0 ? start : start + length - 1;
    return range(start, length, lineNumberAt(text, start), lineNumberAt(text, endPosition));
  }

  private static int lineNumberAt(String text, int offset) {
    return 1 + (int) text.substring(0, offset).chars().filter(character -> character == '\n').count();
  }

  private static JsonNode pageByContextId(ArrayNode pages, String contextId) {
    for (JsonNode page : pages) {
      if (contextId.equals(page.path("contextId").asText())) return page;
    }
    return null;
  }

  private static String callerBody(String methodName) {
    return "function " + methodName + "(form) {\n"
        + "  const selectedId = form.selectionId;\n"
        + "  openPicker(selectedId);\n"
        + "  return post('/reservation/pick', selectedId);\n"
        + "}\n";
  }

  private static String sharedPickerBody() {
    return "function openPicker(selectionId) { return selectionId; }\n";
  }

  private static String submitBody() {
    return "function submitReservation(form) {\n"
        + "  return post('/reservation/submit', form);\n"
        + "}\n";
  }

  private static String httpClientBody() {
    return "function post(path, body) { return { path, body }; }\n";
  }

  private static String completePageText() {
    return "<template><form @submit.prevent=\"submit\"><input name=\"reservationId\" /></form></template>\n"
        + "<script>\n"
        + "const form = { fields: ['reservationId'] };\n"
        + "const registeredFields = registerReservationFields(form);\n"
        + "function submit(form) {\n"
        + "  return post('/reservation/submit', form);\n"
        + "}\n"
        + "</script>\n";
  }

  private static String completeSubmitFunction(String page) {
    int start = page.indexOf("function submit");
    int end = page.indexOf("\n}\n", start);
    if (start < 0 || end < 0) throw new AssertionError("complete submit function must be present");
    return page.substring(start, end + 2);
  }

  private static final String JAVA_BODY =
      "public int calculate(String itemId) {\n"
          + "  int total = repository.lookup(itemId);\n"
          + "  total = total + 1;\n"
          + "  return total;\n"
          + "}\n";

  private static SourceRange fullRange(String text) {
    return new SourceRange(0, text.length(), 1, lineCount(text));
  }

  private static String mediaType(String path) {
    if (path.endsWith(".java")) return "text/x-java-source";
    if (path.endsWith(".vue")) return "text/x-vue";
    return "text/javascript";
  }

  private static String sha256(String text) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception impossible) {
      throw new AssertionError(impossible);
    }
  }

  private static int lineCount(String text) {
    return 1 + (int) text.chars().filter(character -> character == '\n').count();
  }

  private static List<String> bodyTexts(JsonNode input) {
    List<String> texts = new ArrayList<>();
    for (JsonNode body : input.path("bodyStore")) texts.add(body.path("text").asText());
    return texts;
  }

  private static JsonNode rowWithField(JsonNode rows, String field, String value) {
    for (JsonNode row : rows) if (value.equals(row.path(field).asText())) return row;
    return null;
  }

  private static List<JsonNode> rowsWithRole(JsonNode rows, String role) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode row : rows) if (role.equals(row.path("role").asText())) result.add(row);
    return result;
  }

  private static List<JsonNode> gapsWithCode(JsonNode input, String code) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode gap : input.path("technicalGaps")) {
      if (code.equals(gap.path("code").asText())) result.add(gap);
    }
    return result;
  }

  private static JsonNode rowWithJsonPointer(JsonNode rows, String pointer) {
    for (JsonNode row : rows) {
      if (pointer.equals(row.path("jsonPointer").asText())) return row;
    }
    return null;
  }

  private static JsonNode rowContaining(JsonNode rows, String... fragments) {
    for (JsonNode row : rows) {
      boolean matches = true;
      for (String fragment : fragments) matches &= row.toString().contains(fragment);
      if (matches) return row;
    }
    return null;
  }

  private static String firstText(JsonNode node, String... fields) {
    for (String field : fields) {
      if (node.path(field).isTextual() && !node.path(field).asText().isBlank()) {
        return node.path(field).asText();
      }
    }
    return "";
  }

  private static String privateSourceUnitAlias(ObjectNode sourceMap, String original) {
    return sourceUnitAlias(sourceMap, original).path("alias").asText();
  }

  private static String bodyTextForUnit(ObjectNode input, String unitRef) {
    JsonNode unit = rowWithField(input.path("sourceUnits"), "unitRef", unitRef);
    assertThat(unit).as("source unit %s", unitRef).isNotNull();
    String bodyRef = unit.path("bodyRef").asText();
    JsonNode body = rowWithField(input.path("bodyStore"), "bodyRef", bodyRef);
    assertThat(body).as("body for source unit %s", unitRef).isNotNull();
    return body.path("text").asText();
  }

  private static List<String> bodyTextsForOriginal(
      ObjectNode sourceMap, ObjectNode input, String original) {
    List<String> result = new ArrayList<>();
    for (JsonNode alias : sourceMap.path("aliases").path("sourceUnits")) {
      if (original.equals(alias.path("original").asText())) {
        result.add(bodyTextForUnit(input, alias.path("alias").asText()));
      }
    }
    return result;
  }

  private static JsonNode sourceUnitAlias(ObjectNode sourceMap, String original) {
    for (JsonNode alias : sourceMap.path("aliases").path("sourceUnits")) {
      if (original.equals(alias.path("original").asText())) {
        if (!alias.path("alias").asText().isBlank()) return alias;
      }
    }
    throw new AssertionError("No private source-unit mapping for: " + original);
  }

  private static JsonNode literalNavigationEntry(ObjectNode sourceMap, String target) {
    JsonNode navigation = sourceMap.path("literalNavigation");
    if (navigation.isMissingNode()) return null;
    return findLiteralNavigationEntry(navigation, target);
  }

  private static JsonNode findLiteralNavigationEntry(JsonNode node, String target) {
    if (node.isObject()) {
      if (target.equals(node.path("target").asText())
          && node.path("ownerKey").isTextual()
          && (node.path("sourceSpan").isObject() || node.path("range").isObject())) {
        return node;
      }
      var fields = node.fields();
      while (fields.hasNext()) {
        JsonNode match = findLiteralNavigationEntry(fields.next().getValue(), target);
        if (match != null) return match;
      }
    } else if (node.isArray()) {
      for (JsonNode child : node) {
        JsonNode match = findLiteralNavigationEntry(child, target);
        if (match != null) return match;
      }
    }
    return null;
  }

  private static JsonNode namedRange(JsonNode node, String... names) {
    for (String name : names) {
      JsonNode candidate = node.path(name);
      if (candidate.isObject()
          && candidate.path("startOffsetUtf16").isInt()
          && candidate.path("lengthUtf16").isInt()) {
        return candidate;
      }
    }
    return null;
  }

  private static String slice(String source, JsonNode range) {
    int start = range.path("startOffsetUtf16").asInt(-1);
    int length = range.path("lengthUtf16").asInt(-1);
    if (start < 0 || length < 0 || start > source.length() || length > source.length() - start) {
      throw new AssertionError("range must select an exact source slice");
    }
    return source.substring(start, start + length);
  }

  private static void assertUtf16Boundary(String source, int offset) {
    if (offset <= 0 || offset >= source.length()) return;
    char previous = source.charAt(offset - 1);
    char next = source.charAt(offset);
    assertThat(previous >= '\uD800' && previous <= '\uDBFF' && next >= '\uDC00' && next <= '\uDFFF')
        .as("projection range must not split a UTF-16 surrogate pair")
        .isFalse();
  }

  private static List<JsonNode> rowsContaining(JsonNode rows, String fragment) {
    List<JsonNode> matches = new ArrayList<>();
    for (JsonNode row : rows) if (row.toString().contains(fragment)) matches.add(row);
    return matches;
  }

  private static int countRowsContaining(List<JsonNode> rows, String fragment) {
    int count = 0;
    for (JsonNode row : rows) if (row.toString().contains(fragment)) count++;
    return count;
  }

  private static JsonNode childWithText(JsonNode rows, String field, String value) {
    for (JsonNode row : rows) if (value.equals(row.path(field).asText())) return row;
    return null;
  }

  private static JsonNode recoveredSource(JsonNode rows, String path) {
    for (JsonNode row : rows) {
      if (path.equals(row.path("path").asText())
          || path.equals(row.path("frozenLocator").path("path").asText())) {
        return row;
      }
    }
    return null;
  }

  private static Set<String> textFieldValues(JsonNode rows, String field) {
    Set<String> values = new LinkedHashSet<>();
    for (JsonNode row : rows) {
      if (row.path(field).isTextual()) values.add(row.path(field).asText());
    }
    return values;
  }

  private static Set<String> keys(JsonNode rows, String... fields) {
    Set<String> values = new LinkedHashSet<>();
    for (JsonNode row : rows) {
      for (String field : fields) {
        if (row.path(field).isTextual()) values.add(row.path(field).asText());
      }
    }
    return values;
  }

  private static List<String> textValues(JsonNode values) {
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) if (value.isTextual()) result.add(value.asText());
    return result;
  }

  private static OntologyUseMaterials prepareSourceAlignedReflectively(
      OntologyEvidenceCorpus corpus) {
    Method target = null;
    for (Method method : OntologyUseMaterialPreparer.class.getDeclaredMethods()) {
      if (method.getName().equals("prepareSourceAligned")
          && method.getParameterCount() == 1
          && method.getParameterTypes()[0].equals(OntologyEvidenceCorpus.class)) {
        target = method;
        break;
      }
    }
    assertThat(target)
        .as("package-private OntologyUseMaterialPreparer.prepareSourceAligned(OntologyEvidenceCorpus)")
        .isNotNull();
    if (target == null) {
      throw new AssertionError("source-aligned preparation API is absent");
    }
    try {
      target.setAccessible(true);
      Object result = target.invoke(new OntologyUseMaterialPreparer(actualProjectionSyntaxTool()), corpus);
      assertThat(result).isInstanceOf(OntologyUseMaterials.class);
      if (!(result instanceof OntologyUseMaterials materials)) {
        throw new AssertionError("source-aligned preparation returned an unexpected type");
      }
      return materials;
    } catch (InvocationTargetException failure) {
      throw new AssertionError("source-aligned preparation failed", failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("source-aligned preparation could not be invoked", failure);
    }
  }

  private static void assertCanonicalJsonEqual(JsonNode expected, JsonNode actual) {
    assertThat(new CanonicalJsonCodec().encodeCanonical(actual).copyToByteArray())
        .containsExactly(new CanonicalJsonCodec().encodeCanonical(expected).copyToByteArray());
  }

  private static String firstBodyRef(ObjectNode input) {
    JsonNode first = input.path("bodyStore").path(0);
    assertThat(first).isNotNull();
    String bodyRef = first.path("bodyRef").asText();
    assertThat(bodyRef).isNotBlank();
    return bodyRef;
  }

  private static String bodyText(ObjectNode input, String bodyRef) {
    for (JsonNode body : input.path("bodyStore")) {
      if (bodyRef.equals(body.path("bodyRef").asText())) return body.path("text").asText();
    }
    throw new AssertionError("bodyStore has no body: " + bodyRef);
  }

  private static String originalBodyText(ObjectNode sourceMap, String bodyRef) {
    for (JsonNode body : sourceMap.path("originalBodies")) {
      if (bodyRef.equals(body.path("bodyRef").asText())) return body.path("text").asText();
    }
    throw new AssertionError("sourceMap has no original body: " + bodyRef);
  }

  private static List<JsonNode> orderedSegments(ObjectNode sourceMap, String bodyRef) {
    List<JsonNode> result = new ArrayList<>();
    for (JsonNode segment : sourceMap.path("projectionSegments")) {
      if (bodyRef.equals(segment.path("bodyRef").asText())) result.add(segment);
    }
    result.sort(Comparator.comparingInt(value -> value.path("projectedStartOffsetUtf16").asInt(-1)));
    return result;
  }

  private static Map<String, String> bodyRefsAndLanguages(ObjectNode input) {
    Map<String, String> result = new LinkedHashMap<>();
    for (JsonNode body : input.path("bodyStore")) {
      result.put(body.path("bodyRef").asText(), body.path("language").asText());
    }
    return result;
  }
}
