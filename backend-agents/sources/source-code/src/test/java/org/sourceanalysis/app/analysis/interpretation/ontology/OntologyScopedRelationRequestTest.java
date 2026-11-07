package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** First thin RED counterexamples for the scoped REFERENCE response-v2 preparation seam. */
class OntologyScopedRelationRequestTest {
  private static final OntologyRequestFactory FACTORY = new OntologyRequestFactory();
  private static final String REFERENCE_V2 =
      "urn:sourceanalysis:ontology-reference-response-v2";
  private static final String INPUT_V2 = "ontology-use-input-v2";
  private static final String PROTOCOL_V2 = REFERENCE_V2;

  @Test
  void sourceSelectionV2KeepsConcreteDefinitionsWhenCandidateRoleIsNotCurrent() {
    ReferenceCase reference = sourceSelectionCase(true);

    // The existing v1 assembler remains intentionally strict at the unique CURRENT seam.
    assertThatThrownBy(
            () ->
                FACTORY.prepareUse(
                    reference.manifest(),
                    reference.task().taskRef(),
                    reference.fixture().corpus(),
                    reference.fixture().materials(),
                    reference.prerequisites(),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUseTestFixture.executionIdentity()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("CONCRETE_CURRENT_ENTITY_REQUIRED");

    PreparedOntologyUseRequest prepared = prepareScopedRelationUse(reference);
    ObjectNode input = prepared.packet().input();
    assertThat(input.path("schemaVersion").asText()).isEqualTo(INPUT_V2);
    assertThat(input.path("task").path("kind").asText()).isEqualTo(OntologyUseKind.REFERENCE.name());
    assertThat(input.path("task").path("kindVariant").asText()).isEqualTo("SOURCE_SELECTION");
    assertThat(prepared.request().taskKind()).isEqualTo(OntologyUseKind.REFERENCE.name());
    assertThat(prepared.schema().path("$id").asText()).isEqualTo(REFERENCE_V2);
    assertThat(prepared.request().outputJsonSchema().size()).isLessThan(100_000);
    OntologyUseWireContract.requireProviderCompatible(prepared.schema());

    ObjectNode comparisons = (ObjectNode) input.path("fixedComparisons");
    assertThat(comparisons).isNotEmpty();
    String selectionKey = reference.task().recipe().path("selectionKey").asText();
    String ownerUse = reference.task().recipe().path("currentOwnerUseRefs").path(0).asText();
    UseTaskManifest.Task owner = localTaskForUse(reference.manifest(), ownerUse);
    OntologyRecordRef selectedSource =
        new OntologyRecordRef(
            owner.taskRef(),
            "sourceObservations",
            "/sourceObservations/" + pointerToken(selectionKey));
    Map<String, JsonNode> candidatesByKey = new LinkedHashMap<>();
    for (JsonNode candidate : reference.task().recipe().path("candidates")) {
      String candidateKey = candidate.path("candidateKey").asText();
      assertThat(candidateKey).as("frozen candidate key").isNotBlank();
      assertThat(candidatesByKey.put(candidateKey, candidate))
          .as("frozen candidate keys are unique")
          .isNull();
    }
    assertThat(comparisons).hasSize(candidatesByKey.size());
    List<String> actualCandidateKeys = new ArrayList<>();

    comparisons.fields()
        .forEachRemaining(
            entry -> {
              ObjectNode comparison = (ObjectNode) entry.getValue();
              String candidateKey = comparison.path("candidateKey").asText();
              actualCandidateKeys.add(candidateKey);
              JsonNode candidate = candidatesByKey.get(candidateKey);
              assertThat(candidate).as("comparison candidate must be in the original recipe").isNotNull();
              String candidateUse = candidate.path("candidateUseRef").asText();
              UseTaskManifest.Task candidateTask = localTaskForUse(reference.manifest(), candidateUse);
              String candidateCatalogKey = catalogKey(input, entityRef(candidateTask));
              String currentCatalogKey = catalogKey(input, entityRef(owner));
              assertThat(comparison.path("candidate")).isEqualTo(candidate);
              assertThat(comparison.path("candidateUse").asText()).isEqualTo(candidateUse);
              assertThat(comparison.path("candidateTask").asText()).isEqualTo(candidateTask.taskRef());
              assertThat(comparison.path("currentUse").asText()).isEqualTo(ownerUse);
              assertThat(comparison.path("currentTask").asText()).isEqualTo(owner.taskRef());
              assertThat(comparison.path("selectionKey").asText()).isEqualTo(selectionKey);
              assertThat(comparison.path("selectedSource")).isEqualTo(selectedSource.toJson());
              assertThat(textArray(comparison, "candidateDefinitions"))
                  .contains(candidateCatalogKey);
              assertThat(textArray(comparison, "currentDefinitions"))
                  .contains(currentCatalogKey);
              for (String key : textArray(comparison, "candidateDefinitions")) {
                assertThat(input.path("entityCatalog").has(key)).isTrue();
              }
              for (String key : textArray(comparison, "currentDefinitions")) {
                assertThat(input.path("entityCatalog").has(key)).isTrue();
              }
            });
    assertThat(actualCandidateKeys)
        .as("fixed comparisons must cover exactly the frozen candidate members")
        .containsExactlyInAnyOrderElementsOf(candidatesByKey.keySet());
  }

  @Test
  void sourceSelectionV2KeepsAllConcreteDefinitionsInBoundedEndpointArrays() {
    ReferenceCase reference = multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared = prepareScopedRelationUse(reference);
    ObjectNode input = prepared.packet().input();

    assertThat(prepared.request().systemInstructions())
        .contains("SOURCE_SELECTION", "角色标签只是线索");
    PreparedOntologyUseRequest scopeDrifted =
        prepareScopedRelationUse(reference, sha256("scope-receipt-drift"), sha256("final-task-refs"));
    assertThat(scopeDrifted.fingerprint())
        .as("scope binding must participate in the v2 request fingerprint")
        .isNotEqualTo(prepared.fingerprint());

    String ownerUse = reference.task().recipe().path("currentOwnerUseRefs").path(0).asText();
    UseTaskManifest.Task owner = localTaskForUse(reference.manifest(), ownerUse);
    List<String> expectedCurrentDefinitions = concreteCatalogKeys(input, owner);
    ObjectNode comparisons = (ObjectNode) input.path("fixedComparisons");
    assertThat(comparisons).hasSize(reference.task().recipe().path("candidates").size());

    comparisons.fields()
        .forEachRemaining(
            entry -> {
              ObjectNode comparison = (ObjectNode) entry.getValue();
              String candidateKey = comparison.path("candidateKey").asText();
              JsonNode recipeCandidate = candidateByKey(reference.task(), candidateKey);
              String candidateUse = recipeCandidate.path("candidateUseRef").asText();
              UseTaskManifest.Task candidate = localTaskForUse(reference.manifest(), candidateUse);
              List<String> expectedCandidateDefinitions = concreteCatalogKeys(input, candidate);

              assertThat(comparison.path("candidateUse").asText()).isEqualTo(candidateUse);
              assertThat(comparison.path("candidateTask").asText()).isEqualTo(candidate.taskRef());
              assertThat(textArray(comparison, "candidateDefinitions"))
                  .containsExactlyInAnyOrderElementsOf(expectedCandidateDefinitions);
              assertThat(textArray(comparison, "currentDefinitions"))
                  .containsExactlyInAnyOrderElementsOf(expectedCurrentDefinitions);
              assertThat(catalogKeyIfPresent(input, entityRef(candidate, 4))).isNull();
              assertThat(catalogKeyIfPresent(input, entityRef(candidate, 5))).isNull();
              assertThat(catalogKeyIfPresent(input, entityRef(owner, 4))).isNull();
              assertThat(catalogKeyIfPresent(input, entityRef(owner, 5))).isNull();
            });
  }

  @Test
  void sourceSelectionV2DetailSlotsCoverBothFixedSides() {
    ReferenceCase reference = multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared = prepareScopedRelationUse(reference);
    ObjectNode input = prepared.packet().input();

    Set<String> expectedDetailKeys = new LinkedHashSet<>();
    input
        .path("fixedComparisons")
        .fields()
        .forEachRemaining(
            entry -> {
              ObjectNode scene = (ObjectNode) entry.getValue();
              expectedDetailKeys.addAll(textArray(scene, "candidateDefinitions"));
              expectedDetailKeys.addAll(textArray(scene, "currentDefinitions"));
            });

    ObjectNode entityDetails = (ObjectNode) prepared.schema().path("properties").path("entityDetails");
    Set<String> requiredDetailKeys = new LinkedHashSet<>();
    entityDetails.path("required").forEach(value -> requiredDetailKeys.add(value.asText()));
    Set<String> propertyDetailKeys = new LinkedHashSet<>();
    entityDetails.path("properties").fieldNames().forEachRemaining(propertyDetailKeys::add);

    assertThat(requiredDetailKeys)
        .as("entityDetails required keys must cover candidate and current fixed endpoints")
        .containsExactlyInAnyOrderElementsOf(expectedDetailKeys);
    assertThat(propertyDetailKeys)
        .as("entityDetails properties must cover candidate and current fixed endpoints")
        .containsExactlyInAnyOrderElementsOf(expectedDetailKeys);
  }

  @Test
  void fixedPageGeneralLinkV2RetainsPageEndpointsAndAllowsNoLink() {
    ReferenceCase reference = fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest prepared = prepareScopedRelationUse(reference);
    ObjectNode input = prepared.packet().input();

    assertThat(input.path("schemaVersion").asText()).isEqualTo(INPUT_V2);
    assertThat(input.path("task").path("kindVariant").asText()).isEqualTo("GENERAL_LINK");
    assertThat(input.has("fixedComparisons")).isFalse();
    ObjectNode pairs = (ObjectNode) input.path("fixedLinkPairs");
    assertThat(pairs).isNotEmpty();
    assertThat(prepared.schema().path("$id").asText()).isEqualTo(REFERENCE_V2);
    assertThat(prepared.schema().toString()).contains("NO_LINK");
    OntologyUseWireContract.requireProviderCompatible(prepared.schema());

    pairs.fields()
        .forEachRemaining(
            entry -> {
              ObjectNode pair = (ObjectNode) entry.getValue();
              String leftUse = pair.path("leftUse").asText();
              String rightUse = pair.path("rightUse").asText();
              assertThat(useRole(input, leftUse)).isEqualTo("PAGE_OPERATION");
              assertThat(useRole(input, rightUse)).isEqualTo("PAGE_OPERATION");
              assertDefinitionList(input, pair, "leftDefinitions", leftUse, reference.manifest());
              assertDefinitionList(input, pair, "rightDefinitions", rightUse, reference.manifest());
            });
  }

  @Test
  void existingReferenceV1ResponseStillParsesReopensAndRejectsDrift() {
    PreparedOntologyUseRequest prepared = OntologyUseP06Fixture.sourceReferencePrepared();
    ObjectNode valid = OntologyUseP06Fixture.validResponse(prepared);
    OntologyUseResponse parsed =
        OntologyUseResponse.parse(bytes(valid), prepared.schema());
    OntologyUseResponse reopened =
        OntologyUseResponse.reopen(parsed.canonicalJson(), prepared.schema());

    assertThat(parsed.schemaVersion()).isEqualTo(
        "urn:sourceanalysis:ontology-reference-response-v1");
    assertThat(reopened.toJson()).isEqualTo(valid);

    ObjectNode wrongSchema = (ObjectNode) prepared.schema();
    wrongSchema.put("$id", "urn:sourceanalysis:ontology-reference-response-v1-wrong");
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(valid), wrongSchema))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode wrongKind = valid.deepCopy().put("kind", OntologyUseKind.LOCAL.name());
    assertThatThrownBy(() -> OntologyUseResponse.parse(bytes(wrongKind), prepared.schema()))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode extraComparison = valid.deepCopy();
    ((ObjectNode) extraComparison.path("comparisons"))
        .putObject("comparison-not-in-fixed-input");
    assertThatThrownBy(
            () -> OntologyUseResponse.parse(bytes(extraComparison), prepared.schema()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  static PreparedOntologyUseRequest prepareScopedRelationUse(ReferenceCase reference) {
    return prepareScopedRelationUse(reference, sha256("scope-receipt"), sha256("final-task-refs"));
  }

  static PreparedOntologyUseRequest prepareScopedRelationUse(
      ReferenceCase reference, String scopeReceiptSha256, String finalTaskRefsSha256) {
    try {
      Method method =
          OntologyRequestFactory.class.getMethod(
              "prepareScopedRelationUse",
              UseTaskManifest.class,
              String.class,
              OntologyEvidenceCorpus.class,
              OntologyUseMaterials.class,
              OntologyUsePrerequisites.class,
              OntologyProfile.class,
              ObjectNode.class,
              String.class,
              String.class,
              OntologyUseKind.class,
              String.class);
      Object result =
          method.invoke(
              FACTORY,
              reference.manifest(),
              reference.task().taskRef(),
              reference.fixture().corpus(),
              reference.fixture().materials(),
              reference.prerequisites(),
              OntologyUseTaskPlannerTest.profile(),
              OntologyUseTestFixture.executionIdentity(),
              scopeReceiptSha256,
              finalTaskRefsSha256,
              OntologyUseKind.REFERENCE,
              PROTOCOL_V2);
      assertThat(result).isInstanceOf(PreparedOntologyUseRequest.class);
      return (PreparedOntologyUseRequest) result;
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError("prepareScopedRelationUse failed", cause);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("missing prepareScopedRelationUse API contract", failure);
    }
  }

  static ReferenceCase sourceSelectionCase(boolean detailCandidate) {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task task =
        manifest.tasks().stream()
            .filter(value -> value.kind() == OntologyUseKind.REFERENCE)
            .filter(value -> "SOURCE_SELECTION".equals(value.recipe().path("kindVariant").asText()))
            .filter(value -> value.recipe().path("candidates").isArray())
            .filter(value -> !value.recipe().path("candidates").isEmpty())
            .findFirst()
            .orElseThrow(() -> new AssertionError("P03 SOURCE_SELECTION candidate is unavailable"));
    String candidateUse =
        task.recipe().path("candidates").path(0).path("candidateUseRef").asText();
    OntologyUsePrerequisites prerequisites =
        localPrerequisites(fixture, manifest, task, candidateUse, detailCandidate);
    return new ReferenceCase(fixture, manifest, task, prerequisites);
  }

  static ReferenceCase multipleConcreteDefinitionsCase() {
    ReferenceCase reference = sourceSelectionCase(false);
    String ownerUse = reference.task().recipe().path("currentOwnerUseRefs").path(0).asText();
    Set<String> expandedUses = new LinkedHashSet<>();
    expandedUses.add(ownerUse);
    for (JsonNode candidate : reference.task().recipe().path("candidates")) {
      expandedUses.add(candidate.path("candidateUseRef").asText());
    }

    List<OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    for (OntologyUsePrerequisites.Snapshot original : reference.prerequisites().snapshots()) {
      UseTaskManifest.Task localTask = reference.manifest().task(original.taskRef());
      ObjectNode responseJson = original.response().toJson();
      if (expandedUses.contains(localTask.recipe().path("currentUseRef").asText())) {
        addMultipleConcreteEntities(
            responseJson, localTask.recipe().path("currentUseRef").asText());
      }
      PreparedOntologyUseRequest local =
          FACTORY.prepareUse(
              reference.manifest(),
              localTask.taskRef(),
              reference.fixture().corpus(),
              reference.fixture().materials(),
              OntologyUsePrerequisites.none(),
              OntologyUseTaskPlannerTest.profile(),
              OntologyUseTestFixture.executionIdentity());
      OntologyUseResponse response = OntologyUseResponse.parse(bytes(responseJson), local.schema());
      snapshots.add(
          new OntologyUsePrerequisites.Snapshot(
              original.taskRef(),
              OntologyUseKind.LOCAL,
              response,
              original.diagnostics(),
              OntologyUsePrerequisites.completeRecordDirectory(
                  original.taskRef(), OntologyUseKind.LOCAL, response.toJson())));
    }
    return new ReferenceCase(
        reference.fixture(),
        reference.manifest(),
        reference.task(),
        OntologyUsePrerequisites.of(snapshots));
  }

  private static void addMultipleConcreteEntities(ObjectNode response, String useRef) {
    ArrayNode entities = response.with("ontology").withArray("entities");
    ObjectNode base = (ObjectNode) entities.path(0);
    base.put("businessName", useRef + " detail entity")
        .put("role", "DETAIL")
        .put("modelingKind", "BUSINESS_ENTITY");
    addEntity(entities, base, useRef + " participant subtype", "PARTICIPANT", "SUBTYPE");
    addEntity(entities, base, useRef + " participant entity", "PARTICIPANT", "BUSINESS_ENTITY");
    addEntity(entities, base, useRef + " detail subtype", "DETAIL", "SUBTYPE");
    addEntity(entities, base, useRef + " current role", "CURRENT", "BUSINESS_ROLE");
    addEntity(entities, base, useRef + " current support", "CURRENT", "GENERAL_SUPPORT");
  }

  private static void addEntity(
      ArrayNode entities,
      ObjectNode template,
      String businessName,
      String role,
      String modelingKind) {
    ObjectNode entity = template.deepCopy();
    entity.put("businessName", businessName).put("role", role).put("modelingKind", modelingKind);
    entities.add(entity);
  }

  private static JsonNode candidateByKey(UseTaskManifest.Task task, String candidateKey) {
    for (JsonNode candidate : task.recipe().path("candidates")) {
      if (candidateKey.equals(candidate.path("candidateKey").asText())) return candidate;
    }
    throw new AssertionError("candidate is absent from the original recipe: " + candidateKey);
  }

  private static List<String> concreteCatalogKeys(
      ObjectNode input, UseTaskManifest.Task task) {
    return List.of(
        catalogKey(input, entityRef(task, 0)),
        catalogKey(input, entityRef(task, 1)),
        catalogKey(input, entityRef(task, 2)),
        catalogKey(input, entityRef(task, 3)));
  }

  static ReferenceCase fixedPageGeneralLinkCase() {
    String page = OntologyUseMaterialPreparationTest.actualProjectionPageText();
    OntologySourceSupport support =
        OntologyUseMaterialPreparationTest.actualProjectionSourceSupport(page);
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    String sourceSha256 = sha256(page);
    ObjectNode left =
        OntologyUseMaterialPreparationTest.actualProjectionEntry(
            "scoped-relation-page-left", page, sourceSha256);
    ObjectNode right =
        OntologyUseMaterialPreparationTest.actualProjectionEntry(
            "scoped-relation-page-right", page, sourceSha256);
    left.put("sourceKey", sourceKey);
    right.put("sourceKey", sourceKey);
    addIndependentBackendMaterial(left, left.path("entryId").asText());
    addIndependentBackendMaterial(right, right.path("entryId").asText());
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(left.path("entryId").asText(), left);
    entries.put(right.path("entryId").asText(), right);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(sourceKey, entries).withSourceSupport(support);
    SourceAlignedPreparation sourceAligned = prepareSourceAligned(corpus);
    OntologyUseMaterials materials = sourceAligned.materials();
    OntologyUseTaskPlannerTest.Fixture fixture =
        new OntologyUseTaskPlannerTest.Fixture(
            corpus,
            materials,
            OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
    UseTaskManifest manifest = sourceAligned.manifest();
    UseTaskManifest.Task task =
        manifest.tasks().stream()
            .filter(value -> value.kind() == OntologyUseKind.REFERENCE)
            .filter(value -> "GENERAL_LINK".equals(value.recipe().path("kindVariant").asText()))
            .filter(value -> value.recipe().path("leftUseRef").isTextual())
            .filter(value -> value.recipe().path("rightUseRef").isTextual())
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("fixed PAGE_OPERATION GENERAL_LINK fixture is unavailable"));
    return new ReferenceCase(
        fixture,
        manifest,
        task,
        localPrerequisites(fixture, manifest, task, "", false));
  }

  private static SourceAlignedPreparation prepareSourceAligned(OntologyEvidenceCorpus corpus) {
    Object syntaxTool;
    try {
      Method syntaxMethod =
          OntologyUseMaterialPreparationTest.class.getDeclaredMethod("actualProjectionSyntaxTool");
      syntaxMethod.setAccessible(true);
      syntaxTool = syntaxMethod.invoke(null);
    } catch (InvocationTargetException failure) {
      throw new AssertionError("actual projection syntax tool failed", failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("existing actual projection syntax tool is unavailable", failure);
    }

    Method target = null;
    for (Method method : OntologyUseExecutionPreparation.class.getDeclaredMethods()) {
      if (method.getName().equals("prepareSourceAligned")
          && method.getParameterCount() == 3
          && method.getParameterTypes()[0].equals(OntologyEvidenceCorpus.class)
          && method.getParameterTypes()[1].equals(OntologyProfile.class)) {
        target = method;
        break;
      }
    }
    assertThat(target)
        .as("OntologyUseExecutionPreparation.prepareSourceAligned contract")
        .isNotNull();
    if (target == null) {
      throw new AssertionError("source-aligned execution preparation API is absent");
    }
    try {
      target.setAccessible(true);
      Object result =
          target.invoke(null, corpus, OntologyUseTaskPlannerTest.profile(), syntaxTool);
      Method materialsMethod = result.getClass().getDeclaredMethod("materials");
      Method manifestMethod = result.getClass().getDeclaredMethod("manifest");
      materialsMethod.setAccessible(true);
      manifestMethod.setAccessible(true);
      Object materials = materialsMethod.invoke(result);
      Object manifest = manifestMethod.invoke(result);
      assertThat(materials).isInstanceOf(OntologyUseMaterials.class);
      assertThat(manifest).isInstanceOf(UseTaskManifest.class);
      if (!(materials instanceof OntologyUseMaterials useMaterials)
          || !(manifest instanceof UseTaskManifest useManifest)) {
        throw new AssertionError("source-aligned execution preparation returned unexpected types");
      }
      return new SourceAlignedPreparation(useMaterials, useManifest);
    } catch (InvocationTargetException failure) {
      throw new AssertionError("source-aligned execution preparation failed", failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("source-aligned execution preparation could not be read", failure);
    }
  }

  private static OntologyUsePrerequisites localPrerequisites(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task target,
      String candidateUse,
      boolean detailCandidate) {
    List<OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    for (String dependencyRef : target.dependencyTaskRefs()) {
      UseTaskManifest.Task dependency = manifest.task(dependencyRef);
      if (dependency.kind() != OntologyUseKind.LOCAL) {
        throw new AssertionError("reference fixture dependency is not LOCAL: " + dependencyRef);
      }
      PreparedOntologyUseRequest local =
          FACTORY.prepareUse(
              manifest,
              dependencyRef,
              fixture.corpus(),
              fixture.materials(),
              OntologyUsePrerequisites.none(),
              OntologyUseTaskPlannerTest.profile(),
              OntologyUseTestFixture.executionIdentity());
      ObjectNode responseJson = OntologyUseP06Fixture.validResponse(local);
      ObjectNode entity =
          (ObjectNode) responseJson.path("ontology").path("entities").path(0);
      if (detailCandidate
          && candidateUse.equals(dependency.recipe().path("currentUseRef").asText())) {
        assertThat(entity.path("role").asText()).isEqualTo("CURRENT");
        // DETAIL is a real closed LOCAL role; SOURCE/RELATED are not v1 enum values.
        entity.put("role", "DETAIL");
      }
      OntologyUseResponse response =
          OntologyUseResponse.parse(bytes(responseJson), local.schema());
      snapshots.add(
          new OntologyUsePrerequisites.Snapshot(
              dependencyRef,
              OntologyUseKind.LOCAL,
              response,
              OntologyUseTestFixture.JSON.createObjectNode().put("fixture", "neutral"),
              OntologyUseP06Fixture.minimumValidReferences(local, response)));
    }
    return OntologyUsePrerequisites.of(snapshots);
  }

  private static UseTaskManifest.Task localTaskForUse(
      UseTaskManifest manifest, String useRef) {
    List<UseTaskManifest.Task> matches = manifest.tasks().stream()
        .filter(value -> value.kind() == OntologyUseKind.LOCAL)
        .filter(value -> useRef.equals(value.recipe().path("currentUseRef").asText()))
        .toList();
    assertThat(matches).as("exact LOCAL task for use " + useRef).hasSize(1);
    return matches.get(0);
  }

  private static OntologyRecordRef entityRef(UseTaskManifest.Task task) {
    return entityRef(task, 0);
  }

  private static OntologyRecordRef entityRef(UseTaskManifest.Task task, int index) {
    return new OntologyRecordRef(task.taskRef(), "entities", "/ontology/entities/" + index);
  }

  private static String catalogKey(ObjectNode input, OntologyRecordRef reference) {
    String result = catalogKeyIfPresent(input, reference);
    if (result != null) return result;
    throw new AssertionError("entity is absent from the prepared catalog: " + reference);
  }

  private static String catalogKeyIfPresent(ObjectNode input, OntologyRecordRef reference) {
    JsonNode catalog = input.path("entityCatalog");
    var fields = catalog.fields();
    while (fields.hasNext()) {
      var entry = fields.next();
      if (reference.toJson().equals(entry.getValue())) return entry.getKey();
    }
    return null;
  }

  private static List<String> textArray(ObjectNode object, String field) {
    JsonNode values = object.path(field);
    assertThat(values.isArray()).as(field).isTrue();
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) {
      assertThat(value.isTextual()).as(field + " entry").isTrue();
      result.add(value.asText());
    }
    assertThat(result).as(field).isNotEmpty();
    return result;
  }

  private static void assertDefinitionList(
      ObjectNode input,
      ObjectNode pair,
      String field,
      String useRef,
      UseTaskManifest manifest) {
    List<String> definitions = textArray(pair, field);
    for (String definition : definitions) {
      assertThat(input.path("entityCatalog").has(definition)).isTrue();
    }
    UseTaskManifest.Task local = localTaskForUse(manifest, useRef);
    assertThat(definitions).contains(catalogKey(input, entityRef(local)));
  }

  private static String useRole(ObjectNode input, String useRef) {
    for (JsonNode use : input.path("uses")) {
      if (useRef.equals(use.path("useRef").asText())) return use.path("role").asText();
    }
    throw new AssertionError("use is absent from prepared input: " + useRef);
  }

  /** Narrow copy of the existing neutral page-pair helper's independent backend LOCAL material. */
  private static void addIndependentBackendMaterial(ObjectNode entry, String entryId) {
    ObjectNode backend =
        OntologyUseTestFixture.JSON
            .createObjectNode()
            .put("entryId", entryId)
            .put("sourceKey", "frozen-neutral-source");
    ObjectNode method = backend.putObject("java").putArray("methods").addObject();
    method
        .put("methodKey", "neutral.SharedService#run(String)")
        .put("kind", "METHOD")
        .put("declaringType", "neutral.SharedService")
        .put("name", "run")
        .put("declaredRole", "SERVICE")
        .put("bodyPresent", true)
        .set("source", source("src/main/java/neutral/SharedService.java", "public int run(String mode) {\n  return mode.length();\n}\n"));
    ObjectNode persistence = backend.putObject("persistence");
    persistence
        .putArray("resources")
        .addObject()
        .put("resourcePath", "src/main/resources/neutral-mapper.xml")
        .put("namespace", "neutral.SharedMapper")
        .put(
            "rawSource",
            "<mapper namespace=\"neutral.SharedMapper\"><select id=\"run\">select value from neutral_values</select></mapper>\n");
    persistence
        .putArray("statements")
        .addObject()
        .put("statementRef", "neutral.shared.statement")
        .put("resourceRef", "src/main/resources/neutral-mapper.xml")
        .put("statementKind", "select")
        .put("statementId", "run")
        .put("databaseId", "default")
        .putArray("dependencyRefs");
    persistence
        .putArray("bindings")
        .addObject()
        .put("bindingKey", "neutral-binding")
        .put("methodKey", "neutral.SharedService#run(String)")
        .putArray("statementRefs")
        .addObject()
        .put("statementRef", "neutral.shared.statement")
        .put("databaseId", "default");
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    entry.set("java", backend.path("java").deepCopy());
    entry.set("persistence", backend.path("persistence").deepCopy());
  }

  private static ObjectNode source(String path, String text) {
    return OntologyUseTestFixture.JSON
        .createObjectNode()
        .put("path", path)
        .put("startLine", 1)
        .put("endLine", 1 + (int) text.chars().filter(value -> value == '\n').count())
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", text.length())
        .put("sha256", sha256(text))
        .put("text", text);
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static org.sourceanalysis.app.artifact.ImmutableBytes bytes(ObjectNode value) {
    return org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(
        value.toString().getBytes(StandardCharsets.UTF_8));
  }

  private static String sha256(String value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  record ReferenceCase(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task task,
      OntologyUsePrerequisites prerequisites) {}

  private record SourceAlignedPreparation(
      OntologyUseMaterials materials, UseTaskManifest manifest) {}
}
