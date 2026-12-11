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
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Bounded scoped BUSINESS_BINDING v2 preparation checks; execution and P10 remain separate. */
class OntologyScopedBindingRequestTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final OntologyRequestFactory FACTORY = new OntologyRequestFactory();
  private static final String BUSINESS_PROTOCOL =
      "urn:sourceanalysis:ontology-business-binding-response-v2";
  private static final String REFERENCE_CORROBORATION_PROTOCOL =
      "ontology-use-reference-v3-corroboration-v1";

  @Test
  void scopedBindingUsesTwoActualReferenceBindingsAndClosedPerBindingSchema() {
    ReferenceFixture reference = sourceFixture();
    assertThat(reference.prepared().schema().at("/$defs/sourceMatchDecisionV2").isObject()).isTrue();
    assertThat(reference.prepared().schema().at("/$defs/scopedSourceMatchDecision").isMissingNode()).isTrue();
    PreparedOntologyUseRequest prepared = prepareBinding(reference);

    ObjectNode input = prepared.packet().input();
    ObjectNode available = requiredObject(input, "availableBindings");
    UseTaskManifest.Task binding = bindingTask(reference.reference());
    String comparisonKey =
        bindingComparisonKey(reference.reference(), binding, reference.prepared().packet().input());
    List<OntologyRecordRef> relations =
        referenceRelationRefs(
            reference.report(), reference.reference().task().taskRef(), comparisonKey);
    // The actual neutral P03 SOURCE_SELECTION fixture has two LOCAL tasks, not a same-LOCAL
    // role pair; retain and assert both concrete refs rather than inventing a role inference.
    assertThat(fieldNames(available)).containsExactly("binding-1", "binding-2");
    assertThat(relations).hasSize(2);
    for (OntologyRecordRef relation : relations) {
      assertThat(available.toString())
          .as("available binding must retain the exact validated R relation %s", relation.path())
          .contains(relation.taskRef(), relation.category(), relation.path());
      JsonNode relationBody = reference.raw().at(relation.path());
      assertThat(relationBody.isObject()).isTrue();
      assertThat(available.toString())
          .as("available binding must retain both concrete endpoint refs")
          .contains(
              relationBody.path("fromEntityRef").path("taskRef").asText(),
              relationBody.path("fromEntityRef").path("path").asText(),
              relationBody.path("toEntityRef").path("taskRef").asText(),
              relationBody.path("toEntityRef").path("path").asText());
    }

    List<String> prerequisiteTasks = new ArrayList<>();
    for (JsonNode snapshot : input.path("taskPrerequisites")) {
      prerequisiteTasks.add(snapshot.path("taskRef").asText());
    }
    assertThat(prerequisiteTasks)
        .containsExactlyInAnyOrderElementsOf(
            prepared.packet().task().dependencyTaskRefs())
        .doesNotHaveDuplicates();
    for (JsonNode snapshot : input.path("taskPrerequisites")) {
      assertThat(fieldNames(snapshot))
          .containsExactlyInAnyOrder("taskRef", "kind", "response", "diagnostics", "validReferences");
      assertThat(snapshot.has("referenceEndpointProofs")).isFalse();
    }

    assertThat(input.path("schemaVersion").asText()).isEqualTo("ontology-use-input-v2");
    assertThat(input.path("contextKey").path("referenceTask").asText())
        .isEqualTo(reference.reference().task().taskRef());
    assertThat(input.path("contextKey").path("comparisonKey").asText()).isNotBlank();
    assertThat(prepared.request().taskKind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING.name());
    assertThat(prepared.request().systemInstructions())
        .contains("bindingResults")
        .doesNotContain("jshERP", "Guanyijia", "guanyijia");

    OntologyUseWireContract.requireProviderCompatible(prepared.schema());
    assertThat(prepared.measurements().path("outputSchemaUtf8Bytes").asLong())
        .isEqualTo(prepared.request().outputJsonSchema().size())
        .isLessThan(100_000);
    assertThat(prepared.schema().toString())
        .contains("bindingResults", "bindingRef", "binding-1", "binding-2");
    JsonNode bindingResultSchemas =
        prepared.schema().path("properties").path("bindingResults").path("properties");
    for (int index = 0; index < relations.size(); index++) {
      JsonNode bindingSchema = bindingResultSchemas.path("binding-" + (index + 1));
      assertThat(bindingSchema.path("properties").path("bindingRef").path("const").toString())
          .contains(relations.get(index).path());
      assertThat(fieldNames(bindingSchema.path("properties")))
          .contains("bindingRef", "quantityFamilies", "comparisons", "stateEffects", "correctionRequests");
    }

    String privateMap = prepared.packet().sourceMap().toString();
    assertThat(privateMap)
        .contains(
            "availableBindings",
            reference.reference().task().taskRef(),
            reference.outcome().inputFingerprint(),
            reference.outcome().responseFingerprint())
        .doesNotContain("taskPrerequisites", "preparedSnapshot");
  }

  @Test
  void invalidReferenceSiblingIsExcludedWhileValidatedBindingSurvives() {
    OntologyScopedRelationRequestTest.ReferenceCase referenceCase =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest referencePrepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(referenceCase);
    UseTaskManifest.Task binding = bindingTask(referenceCase);
    String comparisonKey =
        bindingComparisonKey(referenceCase, binding, referencePrepared.packet().input());
    ObjectNode raw = OntologyScopedReferenceValidationTest.sourceResponse(referencePrepared);
    OntologyUseValidationReport baselineReport =
        OntologyScopedReferenceValidationTest.validate(
            referencePrepared,
            OntologyScopedReferenceValidationTest.parseV2(
                referencePrepared, raw.deepCopy()));
    assertThat(
            referenceRelationRefs(
                baselineReport, referenceCase.task().taskRef(), comparisonKey))
        .hasSize(2);
    List<OntologyRecordRef> baselineOtherSceneRelations =
        allReferenceRelationRefs(baselineReport, referenceCase.task().taskRef()).stream()
            .filter(
                relation ->
                    !relation.path().startsWith(sceneBindingPrefix(comparisonKey)))
            .toList();
    String base = "/comparisons/" + pointerToken(comparisonKey);
    List<String> candidateKeys = textValues(referencePrepared.packet().input()
        .path("fixedComparisons").path(comparisonKey).path("candidateDefinitions"));
    List<String> currentKeys = textValues(referencePrepared.packet().input()
        .path("fixedComparisons").path(comparisonKey).path("currentDefinitions"));
    ((ObjectNode) raw.at(base + "/bindings/1/relation"))
        .set("fromEntityRef", referencePrepared.packet().input().path("entityCatalog")
            .path(candidateKeys.get(2)).deepCopy());
    ((ObjectNode) raw.at(base + "/bindings/1/relation"))
        .set("toEntityRef", referencePrepared.packet().input().path("entityCatalog")
            .path(currentKeys.get(2)).deepCopy());
    ((ObjectNode) raw.at(base + "/sourceMatches/" + pointerToken(raw.at(base + "/bindings/1/sourceEntityKey").asText())))
        .put("matchesSelectedSource", "NO");

    ReferenceFixture actual = sourceFixture(referenceCase, raw);
    OntologyRecordRef validSibling =
        relationRef(actual.reference().task().taskRef(), comparisonKey, 0);
    OntologyRecordRef invalidSibling =
        relationRef(actual.reference().task().taskRef(), comparisonKey, 1);
    assertThat(actual.report().validReferences())
        .contains(validSibling)
        .doesNotContain(invalidSibling);
    assertThat(
            referenceRelationRefs(
                actual.report(), actual.reference().task().taskRef(), comparisonKey))
        .containsExactly(validSibling);
    assertThat(actual.report().validReferences()).containsAll(baselineOtherSceneRelations);

    ObjectNode available = requiredObject(prepareBinding(actual).packet().input(), "availableBindings");
    assertThat(available.size()).isEqualTo(1);
    assertThat(available.toString()).contains(base + "/bindings/0/relation");
    assertThat(available.toString()).doesNotContain(base + "/bindings/1/relation");
  }

  @Test
  void v3BindingConsumesResolvedTypedReferencesAndExcludesAnInvalidPrior() throws Exception {
    OntologyScopedRelationRequestTest.ReferenceCase referenceCase =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest referencePrepared =
        OntologyScopedReferenceValidationTest.prepareV3(referenceCase);
    ObjectNode raw = OntologyScopedReferenceValidationTest.sourceResponseV3(referencePrepared);
    ReferenceFixture actual = sourceFixtureV3(referenceCase, referencePrepared, raw);
    UseTaskManifest.Task binding = bindingTask(referenceCase);
    String comparisonKey =
        bindingComparisonKey(referenceCase, binding, referencePrepared.packet().input());
    List<OntologyRecordRef> relations =
        referenceRelationRefs(actual.report(), referenceCase.task().taskRef(), comparisonKey);
    assertThat(relations).hasSize(2);

    Object resolution =
        OntologyScopedReferenceValidationTest.resolveReferenceV3(
            actual.response(), referencePrepared.packet().sourceMap());
    ObjectNode available =
        requiredObject(prepareBinding(actual).packet().input(), "availableBindings");
    assertThat(available).hasSize(2);
    for (int index = 0; index < relations.size(); index++) {
      OntologyRecordRef relationRef = relations.get(index);
      String relationPath = relationRef.path();
      ObjectNode relationBinding =
          (ObjectNode) raw.at(relationPath.substring(0, relationPath.length() - "/relation".length()));
      String fromAlias = relationBinding.path("sourceEntityKey").asText();
      String toAlias = relationBinding.path("currentEntityKey").asText();
      JsonNode sourceEndpoint =
          referencePrepared.packet().input().path("entityCatalog").path(fromAlias);
      JsonNode currentEndpoint =
          referencePrepared.packet().input().path("entityCatalog").path(toAlias);
      ObjectNode availableBinding = (ObjectNode) available.path("binding-" + (index + 1));
      assertThat(availableBinding.path("relationRef")).isEqualTo(relationRef.toJson());
      assertThat(availableBinding.path("owners").path("SOURCE")).isEqualTo(sourceEndpoint);
      assertThat(availableBinding.path("owners").path("CURRENT")).isEqualTo(currentEndpoint);
      assertThat(raw.at(relationPath).has("fromEntityRef")).isFalse();
      assertThat(raw.at(relationPath).has("toEntityRef")).isFalse();

      boolean forward = "FIRST_TO_SECOND".equals(raw.at(relationPath).path("direction").asText());
      OntologyRecordRef expectedFrom =
          OntologyScopedReferenceValidationTest.typedRef(
              referencePrepared.packet().input().path("entityCatalog")
                  .path(forward ? fromAlias : toAlias));
      OntologyRecordRef expectedTo =
          OntologyScopedReferenceValidationTest.typedRef(
              referencePrepared.packet().input().path("entityCatalog")
                  .path(forward ? toAlias : fromAlias));
      assertThat(
              OntologyScopedReferenceValidationTest.referenceResolutionEndpoint(
                  resolution, "fromEntityRef", relationPath))
          .isEqualTo(expectedFrom);
      assertThat(
              OntologyScopedReferenceValidationTest.referenceResolutionEndpoint(
                  resolution, "toEntityRef", relationPath))
          .isEqualTo(expectedTo);
    }
    assertThat(actual.response().toJson()).isEqualTo(raw);

    ObjectNode conflictingSourceMatch = raw.deepCopy();
    String invalidBindingPath =
        relations.get(1).path().substring(0, relations.get(1).path().length() - "/relation".length());
    String invalidSourceAlias =
        conflictingSourceMatch.at(invalidBindingPath + "/sourceEntityKey").asText();
    ((ObjectNode)
            conflictingSourceMatch.at(
                "/comparisons/" + pointerToken(comparisonKey)
                    + "/sourceMatches/" + pointerToken(invalidSourceAlias)))
        .put("matchesSelectedSource", "NO");
    ReferenceFixture invalidPrior =
        sourceFixtureV3(referenceCase, referencePrepared, conflictingSourceMatch);
    assertThat(invalidPrior.report().validReferences()).contains(relations.get(0)).doesNotContain(relations.get(1));
    ObjectNode onlyValidated =
        requiredObject(prepareBinding(invalidPrior).packet().input(), "availableBindings");
    assertThat(onlyValidated).hasSize(1);
    assertThat(onlyValidated.toString())
        .contains(relations.get(0).path())
        .doesNotContain(relations.get(1).path());
  }

  @Test
  void corroboratingReferenceV3ConfirmsExactQuoteMismatchAndOpensItsBindingOnly()
      throws Exception {
    QuoteMismatchFixture prior = quoteMismatchReferenceCase();
    OntologyScopedRelationRequestTest.ReferenceCase reference = prior.reference();
    JsonNode originalPriorWire = reference.prerequisites().toJson();
    assertThat(snapshotForTask(reference, prior.invalidEntity().taskRef()).validReferences())
        .doesNotContain(prior.invalidEntity(), prior.invalidSelection());

    PreparedOntologyUseRequest bareV3 =
        OntologyScopedReferenceValidationTest.prepareV3(reference);
    PreparedOntologyUseRequest prepared = prepareCorroboratingV3(reference);
    assertThat(prepared.packet().input().path("schemaVersion").asText())
        .isEqualTo("ontology-use-input-v3");
    assertThat(prepared.request().systemInstructions())
        .as("the new protocol sends its independent corroboration contract")
        .isNotEqualTo(bareV3.request().systemInstructions());
    assertThat(prepared.fingerprint()).isNotEqualTo(bareV3.fingerprint());

    String comparisonKey = comparisonForPrior(prepared, prior.invalidEntity());
    ObjectNode raw = corroborationResponse(prepared);
    assertThat(raw.has("priorValidityOverrides")).isFalse();
    int invalidBindingIndex =
        bindingIndexForPrior(prepared, raw, comparisonKey, prior.invalidEntity());
    corroborateBinding(prepared, raw, comparisonKey, invalidBindingIndex);
    OntologyRecordRef corroboratedRelation = relationRef(
        reference.task().taskRef(), comparisonKey, invalidBindingIndex);
    ObjectNode scene = (ObjectNode) raw.path("comparisons").path(comparisonKey);
    String sourceAlias =
        scene.path("bindings").path(invalidBindingIndex).path("sourceEntityKey").asText();
    String currentAlias =
        scene.path("bindings").path(invalidBindingIndex).path("currentEntityKey").asText();
    assertThat(
            OntologyScopedReferenceValidationTest.typedRef(
                prepared.packet().input().path("entityCatalog").path(currentAlias)))
        .as("the targeted R binding's CURRENT endpoint is the exact quote-mismatched LOCAL record")
        .isEqualTo(prior.invalidEntity());
    String selectedUnitKey =
        selectionUnitKey(prepared, prepared.packet().task().recipe().path("selectionKey").asText());
    assertThat(raw.path("entityChecks").path(sourceAlias).path("state").asText())
        .isEqualTo("CONFIRMED");
    assertThat(raw.path("entityChecks").path(currentAlias).path("state").asText())
        .isEqualTo("CONFIRMED");
    assertThat(raw.path("entityChecks").path(sourceAlias).path("evidence")).hasSize(1);
    assertThat(
            raw.path("entityChecks").path(sourceAlias).path("evidence").path(0).path("unitKey").asText())
        .isEqualTo(selectedUnitKey);
    assertThat(raw.path("entityChecks").path(currentAlias).path("evidence")).hasSize(1);
    assertThat(
            raw.path("entityChecks").path(currentAlias).path("evidence").path(0).path("unitKey").asText())
        .isEqualTo(selectedUnitKey);
    assertThat(scene.path("sourceMatches").path(sourceAlias).path("matchesSelectedSource").asText())
        .isEqualTo("YES");
    assertThat(scene.path("sourceMatches").path(sourceAlias).path("evidence")).hasSize(1);
    assertThat(
            scene.path("sourceMatches").path(sourceAlias).path("evidence").path(0).path("unitKey").asText())
        .isEqualTo(selectedUnitKey);

    OntologyUseResponse parsed = OntologyScopedReferenceValidationTest.parseV3(prepared, raw);
    OntologyUseValidationReport report =
        OntologyScopedReferenceValidationTest.validateV3(prepared, parsed);
    assertThat(report.validReferences()).contains(corroboratedRelation);
    assertThat(report.snapshot().orElseThrow().response().toJson()).isEqualTo(raw);
    assertThat(reference.prerequisites().toJson()).isEqualTo(originalPriorWire);
    JsonNode privateOldEntity = oldPrerequisite(prepared, prior.invalidEntity().taskRef());
    assertThat(privateOldEntity.path("response").at(prior.invalidEntity().path()))
        .isEqualTo(oldRecordValue(originalPriorWire, prior.invalidEntity()));
    assertThat(privateOldEntity.path("response").at(prior.invalidSelection().path()))
        .isEqualTo(oldRecordValue(originalPriorWire, prior.invalidSelection()));

    ReferenceFixture actual =
        sourceFixtureV3(reference, prepared, raw);
    UseTaskManifest.Task binding =
        bindingTaskForComparison(actual.reference(), prepared, comparisonKey);
    PreparedOntologyUseRequest business = prepareBindingForTask(actual, binding);
    ObjectNode available = requiredObject(business.packet().input(), "availableBindings");
    assertThat(available).hasSize(1);
    assertThat(objectValues(available).stream().map(value -> value.path("relationRef").toString()))
        .contains(corroboratedRelation.toJson().toString());
    JsonNode acceptedBinding = available.values().next();
    assertThat(bindingOwnerRefs(acceptedBinding)).contains(prior.invalidEntity());
    List<OntologyRecordRef> globalValidRefs =
        recordRefs(business.packet().input().path("validReferenceCatalog"));
    assertThat(globalValidRefs)
        .as("binding-local corroboration must not promote the invalid LOCAL record globally")
        .doesNotContain(prior.invalidEntity(), prior.invalidSelection());
    assertThat(globalValidRefs.stream()
            .filter(ref -> prior.invalidEntity().taskRef().equals(ref.taskRef()))
            .toList())
        .as("the complete original LOCAL validity set remains unchanged")
        .containsExactlyInAnyOrderElementsOf(
            snapshotForTask(reference, prior.invalidEntity().taskRef()).validReferences());
    assertOtherBindingsCannotReuseCorroboration(
        actual, binding, corroboratedRelation, prior.invalidEntity());
    assertThat(reference.prerequisites().toJson()).isEqualTo(originalPriorWire);
  }

  @Test
  void corroboratedCurrentOwnerSupportsAnActualValidatedBindingMeasure() throws Exception {
    QuoteMismatchFixture prior = quoteMismatchReferenceCase();
    CorroborationFixture setup = prepareCorroborationFixture(prior);
    ReferenceFixture actual =
        sourceFixtureV3(prior.reference(), setup.prepared(), setup.raw());
    UseTaskManifest.Task binding =
        bindingTaskForComparison(actual.reference(), setup.prepared(), setup.comparisonKey());
    PreparedOntologyUseRequest business = prepareBindingForTask(actual, binding);
    ObjectNode available = requiredObject(business.packet().input(), "availableBindings");
    assertThat(available).hasSize(1);

    String bindingKey = fieldNames(available).get(0);
    JsonNode currentOwner = available.path(bindingKey).path("owners").path("CURRENT");
    assertThat(OntologyScopedReferenceValidationTest.typedRef(currentOwner))
        .isEqualTo(prior.invalidEntity());
    ObjectNode raw = OntologyScopedBindingValidationTest.businessV2Response(business);
    ObjectNode bindingResult =
        (ObjectNode) raw.path("bindingResults").path(bindingKey);
    ArrayNode measures =
        (ArrayNode)
            bindingResult
                .path("quantityFamilies")
                .path("POST_SAVE_AGGREGATE")
                .path("measures");
    assertThat(measures).isNotEmpty();
    ObjectNode currentMeasure = null;
    int currentMeasureIndex = -1;
    for (int index = 0; index < measures.size(); index++) {
      ObjectNode measure = (ObjectNode) measures.get(index);
      if ("CURRENT".equals(measure.path("ownerSlot").asText())) {
        currentMeasure = measure;
        currentMeasureIndex = index;
        break;
      }
    }
    assertThat(currentMeasure)
        .as("the neutral B-v2 answer has a nonempty measure assigned to the exact CURRENT owner")
        .isNotNull();
    assertThat(currentMeasure.path("businessMeaning").asText()).isNotBlank();
    assertThat(currentMeasure.path("expression").isObject()).isTrue();
    assertThat(currentMeasure.path("expression").path("operands")).isNotEmpty();

    OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(raw), business.schema());
    OntologyUseValidationReport report =
        new OntologyResultValidator().validate(business, parsed.canonicalJson());
    OntologyRecordRef acceptedMeasure =
        new OntologyRecordRef(
            binding.taskRef(),
            "measures",
            "/bindingResults/"
                + pointerToken(bindingKey)
                + "/quantityFamilies/POST_SAVE_AGGREGATE/measures/"
                + currentMeasureIndex);
    assertThat(report.structureValid()).isTrue();
    assertThat(report.contractComplete()).isTrue();
    assertThat(report.validReferences()).contains(acceptedMeasure);
    assertThat(report.issues().stream().map(OntologyValidationReport.Issue::code))
        .doesNotContain(
            "ONTOLOGY_BUSINESS_BINDING_V2_INVALID", "ONTOLOGY_QUANTITY_OWNER_INVALID");
    assertThat(report.snapshot().orElseThrow().response().toJson()).isEqualTo(raw);
    assertThat(
            OntologyUsePrerequisites.completeRecordDirectory(
                binding.taskRef(), OntologyUseKind.BUSINESS_BINDING, raw))
        .contains(acceptedMeasure);

    List<OntologyRecordRef> globalCatalog =
        recordRefs(business.packet().input().path("validReferenceCatalog"));
    assertThat(globalCatalog).doesNotContain(prior.invalidEntity(), prior.invalidSelection());
    assertThat(
            globalCatalog.stream()
                .filter(ref -> prior.invalidEntity().taskRef().equals(ref.taskRef()))
                .toList())
        .containsExactlyInAnyOrderElementsOf(
            snapshotForTask(actual.reference(), prior.invalidEntity().taskRef()).validReferences());
    assertThat(
            globalCatalog.stream()
                .filter(ref -> prior.invalidEntity().taskRef().equals(ref.taskRef()))
                .filter(
                    ref ->
                        "identities".equals(ref.category())
                            || "properties".equals(ref.category())))
        .isEmpty();
    assertThat(parsed.toJson()).isEqualTo(raw);
  }

  @Test
  void corroborationRequiresBothSelectedEntityChecksAndKeepsTheValidSibling() throws Exception {
    QuoteMismatchFixture prior = quoteMismatchReferenceCase();
    CorroborationFixture setup =
        prepareCorroborationFixture(prior);
    ObjectNode raw = setup.raw();
    JsonNode bindings =
        raw.path("comparisons").path(setup.comparisonKey()).path("bindings");
    assertThat(bindings).hasSizeGreaterThanOrEqualTo(2);
    int siblingIndex = setup.invalidBindingIndex() == 0 ? 1 : 0;
    corroborateBinding(setup.prepared(), raw, setup.comparisonKey(), siblingIndex);
    String rejectedCurrentAlias =
        bindings.path(setup.invalidBindingIndex()).path("currentEntityKey").asText();
    assertThat(bindings.path(siblingIndex).path("currentEntityKey").asText())
        .as("the actual neutral sibling has a distinct selected CURRENT alias")
        .isNotEqualTo(rejectedCurrentAlias);
    ObjectNode rejectedCheck =
        (ObjectNode) raw.path("entityChecks").path(rejectedCurrentAlias);
    rejectedCheck.put("state", "UNRESOLVED");
    rejectedCheck.withArray("evidence").removeAll();

    OntologyUseResponse parsed =
        OntologyScopedReferenceValidationTest.parseV3(setup.prepared(), raw);
    OntologyUseValidationReport report =
        OntologyScopedReferenceValidationTest.validateV3(setup.prepared(), parsed);
    OntologyRecordRef rejectedRelation =
        relationRef(
            prior.reference().task().taskRef(),
            setup.comparisonKey(),
            setup.invalidBindingIndex());
    OntologyRecordRef validSibling =
        relationRef(prior.reference().task().taskRef(), setup.comparisonKey(), siblingIndex);
    assertThat(report.validReferences()).doesNotContain(rejectedRelation).contains(validSibling);

    ReferenceFixture actual = sourceFixtureV3(prior.reference(), setup.prepared(), raw);
    UseTaskManifest.Task binding =
        bindingTaskForComparison(actual.reference(), setup.prepared(), setup.comparisonKey());
    ObjectNode available =
        requiredObject(prepareBindingForTask(actual, binding).packet().input(), "availableBindings");
    assertThat(objectValues(available).stream().map(value -> value.path("relationRef").toString()))
        .containsExactly(validSibling.toJson().toString());
  }

  @Test
  void oldReferenceV2AndBareV3CannotUpgradeAQuoteMismatchPrior() throws Exception {
    QuoteMismatchFixture prior = quoteMismatchReferenceCase();

    PreparedOntologyUseRequest preparedV2 =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(prior.reference());
    List<String> comparisonKeysV2 =
        comparisonKeysForPrior(preparedV2, prior.invalidEntity());
    ObjectNode rawV2 = OntologyScopedReferenceValidationTest.sourceResponse(preparedV2);
    OntologyUseValidationReport reportV2 =
        OntologyScopedReferenceValidationTest.validate(
            preparedV2, OntologyScopedReferenceValidationTest.parseV2(preparedV2, rawV2));
    ReferenceFixture actualV2 = sourceFixture(prior.reference(), rawV2);
    for (String comparisonKey : comparisonKeysV2) {
      int invalidBinding =
          bindingIndexForPrior(preparedV2, rawV2, comparisonKey, prior.invalidEntity());
      OntologyRecordRef rejected =
          relationRef(prior.reference().task().taskRef(), comparisonKey, invalidBinding);
      assertThat(reportV2.validReferences()).doesNotContain(rejected);
      assertBindingDoesNotUseRelation(actualV2, comparisonKey, rejected);
    }

    PreparedOntologyUseRequest bareV3 =
        OntologyScopedReferenceValidationTest.prepareV3(prior.reference());
    OntologyRecordRef oldInvalidEntity = prior.invalidEntity();
    OntologyUsePrerequisites.Snapshot originalLocal =
        snapshotForTask(prior.reference(), oldInvalidEntity.taskRef());
    assertThat(originalLocal.validReferences()).doesNotContain(oldInvalidEntity);
    ObjectNode bareSourceMap = bareV3.packet().sourceMap().deepCopy();
    assertThat(bareSourceMap.has("referencePriorCorroboration")).isFalse();
    OntologyUseRequestAssembler.verifyReferenceAuthority(
        prior.reference().manifest(),
        bareV3.packet().task().taskRef(),
        bareSourceMap,
        prior.reference().prerequisites());
    assertThat(bareSourceMap.has("referencePriorCorroboration"))
        .as("bare R3 directory reissue cannot create the new protocol's qualification table")
        .isFalse();
    List<String> comparisonKeysV3 =
        comparisonKeysForPrior(bareV3, prior.invalidEntity());
    String comparisonKeyV3 = comparisonKeysV3.get(0);
    ObjectNode rawV3 = corroborationResponse(bareV3);
    int invalidBindingV3 =
        bindingIndexForPrior(bareV3, rawV3, comparisonKeyV3, prior.invalidEntity());
    corroborateBinding(bareV3, rawV3, comparisonKeyV3, invalidBindingV3);
    OntologyUseValidationReport reportV3 =
        OntologyScopedReferenceValidationTest.validateV3(
            bareV3, OntologyScopedReferenceValidationTest.parseV3(bareV3, rawV3));
    ReferenceFixture actualV3 = sourceFixtureV3(prior.reference(), bareV3, rawV3);
    assertThat(
            OntologyUseResponse.resolveReferenceV3(actualV3.response(), bareSourceMap)
                .toJson()
                .has("priorCorroboration"))
        .as("bare R3 resolution has no corroboration proof for the old invalid LOCAL entity")
        .isFalse();
    for (String comparisonKey : comparisonKeysV3) {
      int invalidBinding =
          bindingIndexForPrior(bareV3, rawV3, comparisonKey, prior.invalidEntity());
      OntologyRecordRef rejected =
          relationRef(prior.reference().task().taskRef(), comparisonKey, invalidBinding);
      assertThat(reportV3.validReferences()).doesNotContain(rejected);
      assertBindingDoesNotUseRelation(actualV3, comparisonKey, rejected);
    }
  }

  @Test
  void zeroValidatedReferenceBindingsIsAnExplicitEmptyCatalog() {
    OntologyScopedRelationRequestTest.ReferenceCase referenceCase =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest referencePrepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(referenceCase);
    UseTaskManifest.Task binding = bindingTask(referenceCase);
    String comparisonKey =
        bindingComparisonKey(referenceCase, binding, referencePrepared.packet().input());
    ObjectNode raw = OntologyScopedReferenceValidationTest.sourceResponse(referencePrepared);
    OntologyUseValidationReport baselineReport =
        OntologyScopedReferenceValidationTest.validate(
            referencePrepared,
            OntologyScopedReferenceValidationTest.parseV2(
                referencePrepared, raw.deepCopy()));
    List<OntologyRecordRef> baselineTargetSceneRelations =
        referenceRelationRefs(
            baselineReport, referenceCase.task().taskRef(), comparisonKey);
    List<OntologyRecordRef> baselineOtherSceneRelations =
        allReferenceRelationRefs(baselineReport, referenceCase.task().taskRef()).stream()
            .filter(
                relation ->
                    !relation.path().startsWith(sceneBindingPrefix(comparisonKey)))
            .toList();
    assertThat(baselineTargetSceneRelations).hasSize(2);
    assertThat(baselineOtherSceneRelations).isNotEmpty();
    String base = "/comparisons/" + pointerToken(comparisonKey);
    ObjectNode comparison = (ObjectNode) raw.at(base);
    comparison.path("sourceMatches").fields().forEachRemaining(
        entry -> ((ObjectNode) entry.getValue()).put("matchesSelectedSource", "NO"));

    ReferenceFixture actual = sourceFixture(referenceCase, raw);
    assertThat(
            referenceRelationRefs(
                actual.report(), actual.reference().task().taskRef(), comparisonKey))
        .isEmpty();
    assertThat(actual.report().validReferences()).containsAll(baselineOtherSceneRelations);
    ObjectNode input = prepareBinding(actual).packet().input();
    assertThat(input.has("availableBindings")).isTrue();
    assertThat(requiredObject(input, "availableBindings").isEmpty()).isTrue();
  }

  @Test
  void emptyValidatedBindingsCreateOnlyANonDispatchedDependencyOutcome() {
    OntologyScopedRelationRequestTest.ReferenceCase referenceCase =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest referencePrepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(referenceCase);
    UseTaskManifest.Task binding = bindingTask(referenceCase);
    String comparisonKey =
        bindingComparisonKey(referenceCase, binding, referencePrepared.packet().input());
    String scene = "/comparisons/" + pointerToken(comparisonKey);
    ObjectNode emptyRaw = OntologyScopedReferenceValidationTest.sourceResponse(referencePrepared);
    ((ObjectNode) emptyRaw.at(scene)).path("sourceMatches").fields().forEachRemaining(
        entry -> ((ObjectNode) entry.getValue()).put("matchesSelectedSource", "NO"));

    ReferenceFixture emptyReference = sourceFixture(referenceCase, emptyRaw);
    PreparedOntologyUseRequest emptyPrepared = prepareBinding(emptyReference);
    ObjectNode emptyInput = emptyPrepared.packet().input();
    assertThat(requiredObject(emptyInput, "availableBindings").isEmpty()).isTrue();
    assertThat(emptyPrepared.packet().task().kind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING);

    OntologyUseJobOutcome blocked = blockedNoValidatedBindings(emptyPrepared);
    assertThat(blocked.taskRef()).isEqualTo(emptyPrepared.packet().task().taskRef());
    assertThat(blocked.kind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING);
    assertThat(blocked.status()).isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
    assertThat(blocked.structureValid()).isFalse();
    assertThat(blocked.contractComplete()).isFalse();
    assertThat(blocked.response()).isEmpty();
    assertThat(blocked.snapshot()).isEmpty();
    assertThat(blocked.preparedSnapshot()).isNull();
    assertThat(blocked.completeMetadata().path("requestStarted").asBoolean()).isFalse();
    assertThat(blocked.completeMetadata().path("requestEnded").asBoolean()).isFalse();
    assertThat(blocked.completeMetadata().path("rawCaptureStatus").asText())
        .isEqualTo("NOT_AVAILABLE");
    assertThat(blocked.validation().path("admission").path("state").asText())
        .isEqualTo("WITHHELD");

    JsonNode diagnostic = null;
    for (JsonNode candidate : blocked.validation().path("diagnostics")) {
      if ("NO_VALIDATED_BINDINGS".equals(candidate.path("code").asText())) {
        diagnostic = candidate;
        break;
      }
    }
    assertThat(diagnostic)
        .as("empty validated candidates have a distinct dependency reason")
        .isNotNull();
    JsonNode receipt = diagnostic.path("preparation");
    assertThat(receipt.path("schemaVersion").asText())
        .isEqualTo("ontology-use-preparation-receipt-v1");
    assertThat(receipt.path("taskRef").asText()).isEqualTo(emptyPrepared.packet().task().taskRef());
    assertThat(receipt.path("kind").asText()).isEqualTo(OntologyUseKind.BUSINESS_BINDING.name());
    assertThat(receipt.path("inputFingerprint").asText()).isEqualTo(emptyPrepared.fingerprint());
    assertThat(receipt.path("blockedAt").asText()).isEqualTo("BINDING_SELECTION");
    assertThat(receipt.path("contextKey")).isEqualTo(emptyInput.path("contextKey"));
    assertThat(receipt.path("contextKey").path("comparisonKey").asText())
        .isEqualTo(comparisonKey);
    assertThat(receipt.path("availableBindingCount").asInt(-1)).isZero();
    assertThat(receipt.path("referenceOrigins"))
        .isEqualTo(
            emptyPrepared.packet().sourceMap().path("useFirstReferenceOrigins"));
    assertThat(receipt.path("measurements")).isEqualTo(emptyPrepared.measurements());

    PreparedOntologyUseRequest nonemptySibling = prepareBinding(sourceFixture());
    assertThat(requiredObject(nonemptySibling.packet().input(), "availableBindings").isEmpty())
        .isFalse();
    assertThatThrownBy(() -> blockedNoValidatedBindings(nonemptySibling))
        .as("only an actual empty BUSINESS_BINDING catalog can take this non-dispatch outcome")
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void missingOrMismatchedActualReferenceProofFailsClosed() {
    ReferenceFixture actual = sourceFixture();
    UseTaskManifest.Task binding = bindingTask(actual.reference());
    List<OntologyUsePrerequisites.Snapshot> snapshots = bindingSnapshots(actual, binding);
    OntologyUsePrerequisites oldCarrier = OntologyUsePrerequisites.of(snapshots);

    assertThatThrownBy(
            () ->
                prepareBinding(
                    actual.reference(), binding, oldCarrier, OntologyUseKind.BUSINESS_BINDING,
                    BUSINESS_PROTOCOL))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("REFERENCE_ENDPOINT_PROOF_MISSING");

    OntologyUsePrerequisites.Snapshot real = actual.outcome().snapshot().orElseThrow();
    ObjectNode changedResponse = actual.raw().deepCopy();
    String comparisonKey =
        bindingComparisonKey(actual.reference(), binding, actual.prepared().packet().input());
    ((ObjectNode) changedResponse.at(
            "/comparisons/" + pointerToken(comparisonKey) + "/sourceMatches/"
                + pointerToken(changedResponse.at(
                    "/comparisons/" + pointerToken(comparisonKey)
                        + "/bindings/0/sourceEntityKey").asText())))
        .put("reason", "changed-after-validation");
    OntologyUseResponse changedParsed =
        OntologyScopedReferenceValidationTest.parseV2(actual.prepared(), changedResponse);
    OntologyUsePrerequisites.Snapshot mismatched =
        new OntologyUsePrerequisites.Snapshot(
            real.taskRef(), real.kind(), changedParsed, real.diagnostics(), real.validReferences());
    List<OntologyUsePrerequisites.Snapshot> changedSnapshots = new ArrayList<>(snapshots);
    changedSnapshots.removeIf(snapshot -> snapshot.taskRef().equals(real.taskRef()));
    changedSnapshots.add(mismatched);

    assertThatThrownBy(
            () -> OntologyUsePrerequisites.withReferenceEndpointProofs(
                changedSnapshots, List.of(actual.outcome())))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("REFERENCE_ENDPOINT_PROOF_INVALID");
  }

  @Test
  void proofCarrierKeepsOldSnapshotWireAndOldBusinessBindingV1Reopens() {
    ReferenceFixture actual = sourceFixture();
    UseTaskManifest.Task binding = bindingTask(actual.reference());
    List<OntologyUsePrerequisites.Snapshot> snapshots = bindingSnapshots(actual, binding);
    OntologyUsePrerequisites oldCarrier = OntologyUsePrerequisites.of(snapshots);
    OntologyUsePrerequisites proofCarrier =
        OntologyUsePrerequisites.withReferenceEndpointProofs(snapshots, List.of(actual.outcome()));

    assertThat(proofCarrier.toJson()).isEqualTo(oldCarrier.toJson());
    for (JsonNode snapshot : proofCarrier.toJson()) {
      assertThat(fieldNames(snapshot))
          .containsExactlyInAnyOrder("taskRef", "kind", "response", "diagnostics", "validReferences");
    }

    PreparedOntologyUseRequest legacy = OntologyUseP06Fixture.businessBindingPrepared();
    ObjectNode legacyRaw = OntologyUseP06Fixture.validResponse(legacy);
    OntologyUseResponse legacyParsed =
        OntologyUseResponse.parse(bytes(legacyRaw), legacy.schema());
    OntologyUseResponse reopened =
        OntologyUseResponse.reopen(legacyParsed.canonicalJson(), legacy.schema());
    assertThat(legacyParsed.schemaVersion())
        .isEqualTo("urn:sourceanalysis:ontology-business-binding-response-v1");
    assertThat(reopened.toJson()).isEqualTo(legacyRaw);

    assertThatThrownBy(
            () ->
                prepareBinding(
                    actual.reference(), binding, proofCarrier, OntologyUseKind.BUSINESS_BINDING,
                    "urn:sourceanalysis:ontology-business-binding-response-unknown"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("invalid scoped");
  }

  static PreparedOntologyUseRequest bindingForDispatchGuard(boolean empty, ObjectNode identity) {
    var reference = OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    var prepared = OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    var binding = bindingTask(reference);
    String comparison = bindingComparisonKey(reference, binding, prepared.packet().input());
    ObjectNode raw = OntologyScopedReferenceValidationTest.sourceResponse(prepared);
    if (empty) raw.at("/comparisons/" + pointerToken(comparison) + "/sourceMatches")
        .fields().forEachRemaining(entry -> ((ObjectNode) entry.getValue()).put("matchesSelectedSource", "NO"));
    var actual = sourceFixture(reference, raw);
    var prerequisites = OntologyUsePrerequisites.withReferenceEndpointProofs(
        bindingSnapshots(actual, binding), List.of(actual.outcome()));
    return FACTORY.prepareScopedRelationUse(reference.manifest(), binding.taskRef(),
        reference.fixture().corpus(), reference.fixture().materials(), prerequisites,
        OntologyUseTaskPlannerTest.profile(), identity, sha256("binding-scope"),
        sha256("binding-final-task-refs"), OntologyUseKind.BUSINESS_BINDING, BUSINESS_PROTOCOL);
  }

  private static PreparedOntologyUseRequest prepareBinding(ReferenceFixture reference) {
    UseTaskManifest.Task binding = bindingTask(reference.reference());
    OntologyUsePrerequisites prerequisites =
        OntologyUsePrerequisites.withReferenceEndpointProofs(
            bindingSnapshots(reference, binding), List.of(reference.outcome()));
    return prepareBinding(
        reference.reference(), binding, prerequisites, OntologyUseKind.BUSINESS_BINDING,
        BUSINESS_PROTOCOL);
  }

  static PreparedOntologyUseRequest prepareBindingForProjection(OntologyRequestFactory factory) {
    ReferenceFixture reference = sourceFixture();
    UseTaskManifest.Task binding = bindingTask(reference.reference());
    OntologyUsePrerequisites prerequisites =
        OntologyUsePrerequisites.withReferenceEndpointProofs(
            bindingSnapshots(reference, binding), List.of(reference.outcome()));
    return prepareBinding(
        reference.reference(),
        binding,
        prerequisites,
        OntologyUseKind.BUSINESS_BINDING,
        BUSINESS_PROTOCOL,
        factory);
  }

  private static PreparedOntologyUseRequest prepareBindingForTask(
      ReferenceFixture reference, UseTaskManifest.Task binding) {
    OntologyUsePrerequisites prerequisites =
        OntologyUsePrerequisites.withReferenceEndpointProofs(
            bindingSnapshots(reference, binding), List.of(reference.outcome()));
    return prepareBinding(
        reference.reference(), binding, prerequisites, OntologyUseKind.BUSINESS_BINDING,
        BUSINESS_PROTOCOL);
  }

  private static PreparedOntologyUseRequest prepareCorroboratingV3(
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    return FACTORY.prepareScopedRelationUse(
        reference.manifest(),
        reference.task().taskRef(),
        reference.fixture().corpus(),
        reference.fixture().materials(),
        reference.prerequisites(),
        OntologyUseTaskPlannerTest.profile(),
        OntologyUseTestFixture.executionIdentity(),
        sha256("scoped-reference-corroboration-receipt"),
        sha256("scoped-reference-corroboration-final-task-refs"),
        OntologyUseKind.REFERENCE,
        REFERENCE_CORROBORATION_PROTOCOL);
  }

  private static CorroborationFixture prepareCorroborationFixture(QuoteMismatchFixture prior) {
    PreparedOntologyUseRequest prepared = prepareCorroboratingV3(prior.reference());
    String comparisonKey = comparisonForPrior(prepared, prior.invalidEntity());
    ObjectNode raw = corroborationResponse(prepared);
    int invalidBindingIndex =
        bindingIndexForPrior(prepared, raw, comparisonKey, prior.invalidEntity());
    corroborateBinding(prepared, raw, comparisonKey, invalidBindingIndex);
    return new CorroborationFixture(prepared, raw, comparisonKey, invalidBindingIndex);
  }

  private static void corroborateBinding(
      PreparedOntologyUseRequest prepared,
      ObjectNode raw,
      String comparisonKey,
      int bindingIndex) {
    String selectionKey = prepared.packet().task().recipe().path("selectionKey").asText();
    String unitKey = selectionUnitKey(prepared, selectionKey);
    ObjectNode scene =
        (ObjectNode) raw.path("comparisons").path(comparisonKey);
    JsonNode binding = scene.path("bindings").path(bindingIndex);
    assertThat(binding.isObject())
        .as("corroboration applies to one existing binding in the fixed scene")
        .isTrue();
    String sourceAlias = binding.path("sourceEntityKey").asText();
    String currentAlias = binding.path("currentEntityKey").asText();
    confirmEntity(raw, sourceAlias, unitKey);
    confirmEntity(raw, currentAlias, unitKey);
    ObjectNode sourceMatch = (ObjectNode) scene.path("sourceMatches").path(sourceAlias);
    assertThat(sourceMatch).as("R source match exists for selected SOURCE alias").isNotNull();
    sourceMatch.put("matchesSelectedSource", "YES");
    sourceMatch.withArray("evidence").removeAll();
    sourceMatch.withArray("evidence").addObject().put("unitKey", unitKey);
  }

  private static ObjectNode corroborationResponse(PreparedOntologyUseRequest prepared) {
    ObjectNode raw = OntologyScopedReferenceValidationTest.sourceResponseV3(prepared);
    raw.path("comparisons")
        .fields()
        .forEachRemaining(
            comparison ->
                comparison.getValue().path("sourceMatches").fields().forEachRemaining(
                    match -> {
                      ObjectNode sourceMatch = (ObjectNode) match.getValue();
                      sourceMatch.put("matchesSelectedSource", "UNRESOLVED");
                      sourceMatch.withArray("evidence").removeAll();
                    }));
    return raw;
  }

  private static void confirmEntity(ObjectNode raw, String alias, String unitKey) {
    JsonNode value = raw.path("entityChecks").path(alias);
    assertThat(value).as("new R check exists for fixed alias %s", alias).isInstanceOf(ObjectNode.class);
    ObjectNode check = (ObjectNode) value;
    check.put("state", "CONFIRMED");
    check.withArray("evidence").removeAll();
    check.withArray("evidence").addObject().put("unitKey", unitKey);
  }

  private static String selectionUnitKey(
      PreparedOntologyUseRequest prepared, String selectionKey) {
    for (JsonNode unit : prepared.packet().input().path("referenceEvidenceUnits")) {
      boolean supportsSelection = false;
      for (JsonNode selected : unit.path("selectionRefs")) {
        if (selectionKey.equals(selected.asText())) supportsSelection = true;
      }
      if (!supportsSelection) continue;
      String unitKey = unit.path("unitKey").asText();
      assertThat(prepared.packet().sourceMap().path("issuedEvidenceUnits").path(unitKey))
          .as("selected position evidence must name an issued R-v3 unit")
          .isInstanceOf(ObjectNode.class);
      return unitKey;
    }
    throw new AssertionError("R-v3 request has no issued unit for selection " + selectionKey);
  }

  private static String comparisonForPrior(
      PreparedOntologyUseRequest prepared, OntologyRecordRef prior) {
    return comparisonKeysForPrior(prepared, prior).get(0);
  }

  private static List<String> comparisonKeysForPrior(
      PreparedOntologyUseRequest prepared, OntologyRecordRef prior) {
    List<String> matches = new ArrayList<>();
    prepared.packet().input().path("fixedComparisons").fields().forEachRemaining(entry -> {
      for (JsonNode key : entry.getValue().path("currentDefinitions")) {
        JsonNode catalogRef = prepared.packet().input().path("entityCatalog").path(key.asText());
        if (catalogRef.isObject()
            && prior.equals(OntologyScopedReferenceValidationTest.typedRef(catalogRef))) {
          matches.add(entry.getKey());
          break;
        }
      }
    });
    matches.sort(String::compareTo);
    assertThat(matches)
        .as("the corrupted concrete LOCAL ref remains in one or more issued current-side scenes")
        .isNotEmpty();
    return List.copyOf(matches);
  }

  private static int bindingIndexForPrior(
      PreparedOntologyUseRequest prepared,
      ObjectNode raw,
      String comparisonKey,
      OntologyRecordRef prior) {
    JsonNode bindings = raw.path("comparisons").path(comparisonKey).path("bindings");
    for (int index = 0; index < bindings.size(); index++) {
      JsonNode binding = bindings.path(index);
      JsonNode catalogRef =
          prepared.packet().input().path("entityCatalog")
              .path(binding.path("currentEntityKey").asText());
      if (catalogRef.isObject()
          && prior.equals(OntologyScopedReferenceValidationTest.typedRef(catalogRef))) {
        return index;
      }
    }
    throw new AssertionError("R answer has no binding using exact invalid prior " + prior);
  }

  private static UseTaskManifest.Task bindingTaskForComparison(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      PreparedOntologyUseRequest prepared,
      String comparisonKey) {
    String candidateKey =
        prepared.packet().input().path("fixedComparisons").path(comparisonKey)
            .path("candidateKey").asText();
    List<UseTaskManifest.Task> matches =
        reference.manifest().tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(task -> reference.task().taskRef().equals(
                task.recipe().path("referenceTaskRef").asText()))
            .filter(task -> candidateKey.equals(task.recipe().path("candidateKey").asText()))
            .toList();
    assertThat(matches)
        .as("the frozen manifest has exactly one B for this R candidate scene")
        .hasSize(1);
    return matches.get(0);
  }

  private static QuoteMismatchFixture quoteMismatchReferenceCase() {
    OntologyScopedRelationRequestTest.ReferenceCase complete =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    String ownerUse = complete.task().recipe().path("currentOwnerUseRefs").path(0).asText();
    UseTaskManifest.Task ownerTask = localTaskForUse(complete.manifest(), ownerUse);
    String selectionKey = complete.task().recipe().path("selectionKey").asText();
    OntologyUsePrerequisites.Snapshot original =
        complete.prerequisites().snapshots().stream()
            .filter(snapshot -> ownerTask.taskRef().equals(snapshot.taskRef()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("the actual owner LOCAL snapshot is missing"));
    PreparedOntologyUseRequest local =
        FACTORY.prepareUse(
            complete.manifest(),
            ownerTask.taskRef(),
            complete.fixture().corpus(),
            complete.fixture().materials(),
            OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity());
    ObjectNode raw = original.response().toJson();
    String impossibleQuote = "quote-mismatch-neutral-fixture-" + ownerTask.taskRef();
    String entityPath = "/ontology/entities/0";
    String selectionPath = "/sourceObservations/" + pointerToken(selectionKey);
    JsonNode entityEvidence = raw.at(entityPath + "/evidence/0");
    JsonNode selectionEvidence = raw.at(selectionPath + "/evidence/0");
    assertThat(entityEvidence.path("quote").asText()).isNotEqualTo(impossibleQuote);
    assertThat(selectionEvidence.path("quote").asText()).isNotEqualTo(impossibleQuote);
    ((ObjectNode) entityEvidence).put("quote", impossibleQuote);
    ((ObjectNode) selectionEvidence).put("quote", impossibleQuote);

    OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(raw), local.schema());
    OntologyUseValidationReport report =
        new OntologyResultValidator().validate(local, parsed.canonicalJson());
    assertThat(report.structureValid()).isTrue();
    assertThat(report.issues().stream()
            .filter(issue -> issue.targetRef().startsWith(entityPath)
                || issue.targetRef().startsWith(selectionPath))
            .map(OntologyValidationReport.Issue::code))
        .containsOnly("ONTOLOGY_QUOTE_MISMATCH");
    assertThat(report.issues().stream()
            .map(OntologyValidationReport.Issue::targetRef))
        .contains(entityPath + "/evidence/0", selectionPath + "/evidence/0");

    OntologyRecordRef invalidEntity =
        new OntologyRecordRef(ownerTask.taskRef(), "entities", entityPath);
    OntologyRecordRef invalidSelection =
        new OntologyRecordRef(ownerTask.taskRef(), "sourceObservations", selectionPath);
    OntologyUsePrerequisites.Snapshot corrupted = report.snapshot().orElseThrow();
    assertThat(corrupted.validReferences()).doesNotContain(invalidEntity, invalidSelection);
    List<OntologyUsePrerequisites.Snapshot> snapshots =
        complete.prerequisites().snapshots().stream()
            .map(snapshot -> snapshot.taskRef().equals(ownerTask.taskRef()) ? corrupted : snapshot)
            .toList();
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        new OntologyScopedRelationRequestTest.ReferenceCase(
            complete.fixture(),
            complete.manifest(),
            complete.task(),
            OntologyUsePrerequisites.of(snapshots));
    return new QuoteMismatchFixture(reference, invalidEntity, invalidSelection);
  }

  private static UseTaskManifest.Task localTaskForUse(
      UseTaskManifest manifest, String useRef) {
    List<UseTaskManifest.Task> matches =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .filter(task -> useRef.equals(task.recipe().path("currentUseRef").asText()))
            .toList();
    assertThat(matches).as("one actual LOCAL owner for use %s", useRef).hasSize(1);
    return matches.get(0);
  }

  private static JsonNode oldPrerequisite(
      PreparedOntologyUseRequest prepared, String taskRef) {
    for (JsonNode prior : prepared.packet().input().path("taskPrerequisites")) {
      if (taskRef.equals(prior.path("taskRef").asText())) return prior;
    }
    throw new AssertionError("prepared R input does not retain original LOCAL snapshot " + taskRef);
  }

  private static OntologyUsePrerequisites.Snapshot snapshotForTask(
      OntologyScopedRelationRequestTest.ReferenceCase reference, String taskRef) {
    return reference.prerequisites().snapshots().stream()
        .filter(snapshot -> taskRef.equals(snapshot.taskRef()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing frozen prior snapshot " + taskRef));
  }

  private static JsonNode oldRecordValue(
      JsonNode prerequisiteWire, OntologyRecordRef record) {
    for (JsonNode prior : prerequisiteWire) {
      if (record.taskRef().equals(prior.path("taskRef").asText())) {
        return prior.path("response").at(record.path());
      }
    }
    throw new AssertionError("original local snapshot is absent for " + record.taskRef());
  }

  private static void assertBindingDoesNotUseRelation(
      ReferenceFixture actual, String comparisonKey, OntologyRecordRef rejectedRelation) {
    UseTaskManifest.Task binding =
        bindingTaskForComparison(
            actual.reference(), actual.prepared(), comparisonKey);
    ObjectNode available =
        requiredObject(prepareBindingForTask(actual, binding).packet().input(), "availableBindings");
    assertThat(objectValues(available).stream().map(value -> value.path("relationRef").toString()))
        .doesNotContain(rejectedRelation.toJson().toString());
  }

  private static void assertOtherBindingsCannotReuseCorroboration(
      ReferenceFixture reference,
      UseTaskManifest.Task authorizedBinding,
      OntologyRecordRef authorizedRelation,
      OntologyRecordRef invalidOwner) {
    List<UseTaskManifest.Task> siblingBindings =
        reference.reference().manifest().tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(task -> reference.reference().task().taskRef().equals(
                task.recipe().path("referenceTaskRef").asText()))
            .filter(task -> !task.taskRef().equals(authorizedBinding.taskRef()))
            .toList();
    assertThat(siblingBindings)
        .as("the actual neutral manifest has another B candidate under the same R")
        .isNotEmpty();
    for (UseTaskManifest.Task sibling : siblingBindings) {
      ObjectNode available =
          requiredObject(prepareBindingForTask(reference, sibling).packet().input(), "availableBindings");
      assertThat(objectValues(available).stream().map(value -> value.path("relationRef").toString()))
          .as("a binding-specific proof cannot be copied to sibling B %s", sibling.taskRef())
          .doesNotContain(authorizedRelation.toJson().toString());
    assertThat(
            objectValues(available).stream()
                .flatMap(value -> bindingOwnerRefs(value).stream())
                .toList())
          .as("a sibling binding cannot inherit the invalid old owner")
          .doesNotContain(invalidOwner);
    }
  }

  private static PreparedOntologyUseRequest prepareBinding(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      UseTaskManifest.Task binding,
      OntologyUsePrerequisites prerequisites,
      OntologyUseKind readingKind,
      String protocol) {
    return prepareBinding(reference, binding, prerequisites, readingKind, protocol, FACTORY);
  }

  private static PreparedOntologyUseRequest prepareBinding(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      UseTaskManifest.Task binding,
      OntologyUsePrerequisites prerequisites,
      OntologyUseKind readingKind,
      String protocol,
      OntologyRequestFactory factory) {
    return factory.prepareScopedRelationUse(
        reference.manifest(),
        binding.taskRef(),
        reference.fixture().corpus(),
        reference.fixture().materials(),
        prerequisites,
        OntologyUseTaskPlannerTest.profile(),
        OntologyUseTestFixture.executionIdentity(),
        sha256("binding-scope"),
        sha256("binding-final-task-refs"),
        readingKind,
        protocol);
  }

  private static OntologyUseJobOutcome blockedNoValidatedBindings(
      PreparedOntologyUseRequest prepared) {
    Method factory;
    try {
      factory =
          OntologyUseJobOutcome.class.getDeclaredMethod(
              "blockedNoValidatedBindings", PreparedOntologyUseRequest.class);
      factory.setAccessible(true);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing explicit non-dispatch outcome for empty validated BUSINESS_BINDING catalogs",
          missing);
    }
    try {
      return (OntologyUseJobOutcome) factory.invoke(null, prepared);
    } catch (InvocationTargetException invocation) {
      Throwable cause = invocation.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("empty-binding outcome factory failed", cause);
    } catch (IllegalAccessException inaccessible) {
      throw new AssertionError("empty-binding outcome factory is not accessible", inaccessible);
    }
  }

  private static ReferenceFixture sourceFixture() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    return sourceFixture(reference, OntologyScopedReferenceValidationTest.sourceResponse(prepared));
  }

  private static ReferenceFixture sourceFixtureV3(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      PreparedOntologyUseRequest prepared,
      ObjectNode raw) {
    OntologyUseResponse parsed = OntologyScopedReferenceValidationTest.parseV3(prepared, raw);
    OntologyUseValidationReport report =
        OntologyScopedReferenceValidationTest.validateV3(prepared, parsed);
    assertThat(report.structureValid()).as("actual R-v3 Validator must retain a response").isTrue();
    OntologyUseJobOutcome outcome =
        new OntologyUseJobOutcome(
            prepared.packet().task().taskRef(),
            OntologyUseKind.REFERENCE,
            OntologyUseJobOutcome.Status.SUCCEEDED,
            report.structureValid(),
            report.contractComplete(),
            report.response().orElseThrow(),
            report.toJson(),
            OntologyUseJobOutcome.preparedSnapshot(prepared),
            prepared.fingerprint(),
            completionMetadata());
    return new ReferenceFixture(reference, prepared, raw, parsed, report, outcome);
  }

  private static ReferenceFixture sourceFixture(
      OntologyScopedRelationRequestTest.ReferenceCase reference, ObjectNode raw) {
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    OntologyUseResponse parsed = OntologyScopedReferenceValidationTest.parseV2(prepared, raw);
    OntologyUseValidationReport report =
        OntologyScopedReferenceValidationTest.validate(prepared, parsed);
    assertThat(report.structureValid()).as("actual R Validator must retain a response").isTrue();
    OntologyUseJobOutcome outcome =
        new OntologyUseJobOutcome(
            prepared.packet().task().taskRef(),
            OntologyUseKind.REFERENCE,
            OntologyUseJobOutcome.Status.SUCCEEDED,
            report.structureValid(),
            report.contractComplete(),
            report.response().orElseThrow(),
            report.toJson(),
            OntologyUseJobOutcome.preparedSnapshot(prepared),
            prepared.fingerprint(),
            completionMetadata());
    return new ReferenceFixture(reference, prepared, raw, parsed, report, outcome);
  }

  private static List<OntologyUsePrerequisites.Snapshot> bindingSnapshots(
      ReferenceFixture reference, UseTaskManifest.Task binding) {
    List<OntologyUsePrerequisites.Snapshot> result = new ArrayList<>();
    for (String dependencyRef : binding.dependencyTaskRefs()) {
      if (dependencyRef.equals(reference.reference().task().taskRef())) {
        result.add(reference.outcome().snapshot().orElseThrow());
        continue;
      }
      OntologyUsePrerequisites.Snapshot existing =
          reference.reference().prerequisites().snapshots().stream()
              .filter(snapshot -> dependencyRef.equals(snapshot.taskRef()))
              .findFirst()
              .orElse(null);
      if (existing != null) {
        result.add(existing);
        continue;
      }

      UseTaskManifest.Task dependency = reference.reference().manifest().task(dependencyRef);
      assertThat(dependency.kind())
          .as("new B fixture dependencies must be actual LOCAL/R/C manifest tasks")
          .isEqualTo(OntologyUseKind.COMPUTATION);
      PreparedOntologyUseRequest prepared =
          FACTORY.prepareUse(
              reference.reference().manifest(),
              dependencyRef,
              reference.reference().fixture().corpus(),
              reference.reference().fixture().materials(),
              OntologyUsePrerequisites.none(),
              OntologyUseTaskPlannerTest.profile(),
              OntologyUseTestFixture.executionIdentity());
      ObjectNode raw = OntologyUseP06Fixture.validResponse(prepared);
      OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(raw), prepared.schema());
      OntologyUseValidationReport report =
          new OntologyResultValidator().validate(prepared, parsed.canonicalJson());
      assertThat(report.structureValid()).isTrue();
      result.add(report.snapshot().orElseThrow());
    }
    return List.copyOf(result);
  }

  private static UseTaskManifest.Task bindingTask(
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    String referenceTaskRef = reference.task().taskRef();
    List<UseTaskManifest.Task> bindings =
        reference.manifest().tasks().stream()
        .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
        .filter(task -> referenceTaskRef.equals(task.recipe().path("referenceTaskRef").asText()))
        .toList();
    assertThat(bindings)
        .as("actual manifest has a BUSINESS_BINDING candidate for R " + referenceTaskRef)
        .isNotEmpty();
    UseTaskManifest.Task binding = bindings.get(0);
    assertThat(binding.recipe().path("candidateKey").asText())
        .as("actual BUSINESS_BINDING recipe candidateKey")
        .isNotBlank();
    return binding;
  }

  private static String bindingComparisonKey(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      UseTaskManifest.Task binding,
      ObjectNode input) {
    String referenceTaskRef = binding.recipe().path("referenceTaskRef").asText();
    assertThat(referenceTaskRef).isEqualTo(reference.task().taskRef());
    String candidateKey = binding.recipe().path("candidateKey").asText();
    assertThat(candidateKey).isNotBlank();
    List<String> matches = new ArrayList<>();
    input.path("fixedComparisons")
        .fields()
        .forEachRemaining(
            entry -> {
              if (candidateKey.equals(entry.getValue().path("candidateKey").asText())) {
                matches.add(entry.getKey());
              }
            });
    assertThat(matches)
        .as("exact R fixed comparison for B candidateKey " + candidateKey)
        .hasSize(1);
    return matches.get(0);
  }

  private static List<OntologyRecordRef> referenceRelationRefs(
      OntologyUseValidationReport report, String referenceTaskRef, String comparisonKey) {
    String prefix = sceneBindingPrefix(comparisonKey);
    return report.validReferences().stream()
        .filter(reference -> "relations".equals(reference.category()))
        .filter(reference -> referenceTaskRef.equals(reference.taskRef()))
        .filter(reference -> reference.path().startsWith(prefix))
        .filter(
            reference ->
                reference.path().substring(prefix.length()).matches("(?:0|[1-9][0-9]*)/relation"))
        .sorted(java.util.Comparator.comparing(OntologyRecordRef::path))
        .toList();
  }

  private static List<OntologyRecordRef> allReferenceRelationRefs(
      OntologyUseValidationReport report, String referenceTaskRef) {
    return report.validReferences().stream()
        .filter(reference -> "relations".equals(reference.category()))
        .filter(reference -> referenceTaskRef.equals(reference.taskRef()))
        .toList();
  }

  private static OntologyRecordRef relationRef(
      String referenceTaskRef, String comparisonKey, int bindingIndex) {
    return new OntologyRecordRef(
        referenceTaskRef,
        "relations",
        sceneBindingPrefix(comparisonKey) + bindingIndex + "/relation");
  }

  private static String sceneBindingPrefix(String comparisonKey) {
    return "/comparisons/" + pointerToken(comparisonKey) + "/bindings/";
  }

  private static ObjectNode completionMetadata() {
    ObjectNode runtime =
        JSON.objectNode()
            .put("upstreamProvider", "fixture")
            .put("model", "fixture-model")
            .put("reasoningEffort", "xhigh")
            .put("sandbox", "fixture");
    ObjectNode metadata =
        JSON.objectNode()
            .put("providerBindingKey", "fixture-provider")
            .put("quotaScope", "fixture-quota")
            .put("phase", "ontologyEntryPair")
            .put("requestStarted", true)
            .put("requestEnded", true)
            .put("rawCaptureStatus", "COMPLETE")
            .putNull("requestedServiceTier")
            .putNull("serviceTier")
            .put("reused", false);
    metadata.set("expectedRuntimeIdentity", runtime);
    metadata.set("returnedRuntimeIdentity", runtime.deepCopy());
    return metadata;
  }

  private static ObjectNode requiredObject(JsonNode parent, String field) {
    JsonNode value = parent.path(field);
    assertThat(value).as("required object %s", field).isInstanceOf(ObjectNode.class);
    return (ObjectNode) value;
  }

  private static List<String> fieldNames(JsonNode object) {
    List<String> result = new ArrayList<>();
    object.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static List<String> textValues(JsonNode values) {
    assertThat(values.isArray()).isTrue();
    List<String> result = new ArrayList<>();
    values.forEach(value -> {
      assertThat(value.isTextual()).isTrue();
      result.add(value.asText());
    });
    return result;
  }

  private static List<OntologyRecordRef> recordRefs(JsonNode values) {
    assertThat(values.isArray()).isTrue();
    List<OntologyRecordRef> result = new ArrayList<>();
    for (JsonNode value : values) {
      result.add(
          new OntologyRecordRef(
              value.path("taskRef").asText(),
              value.path("category").asText(),
              value.path("path").asText()));
    }
    return result;
  }

  private static List<JsonNode> objectValues(ObjectNode object) {
    List<JsonNode> result = new ArrayList<>();
    object.elements().forEachRemaining(result::add);
    return result;
  }

  private static List<OntologyRecordRef> bindingOwnerRefs(JsonNode binding) {
    JsonNode owners = binding.path("owners");
    List<OntologyRecordRef> result = new ArrayList<>();
    owners.elements().forEachRemaining(
        owner ->
            result.add(
                new OntologyRecordRef(
                    owner.path("taskRef").asText(),
                    owner.path("category").asText(),
                    owner.path("path").asText())));
    return result;
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static ImmutableBytes bytes(ObjectNode value) {
    return ImmutableBytes.copyOf(value.toString().getBytes(StandardCharsets.UTF_8));
  }

  private static String sha256(String value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              java.security.MessageDigest.getInstance("SHA-256")
                  .digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (java.security.NoSuchAlgorithmException failure) {
      throw new AssertionError(failure);
    }
  }

  private record ReferenceFixture(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      PreparedOntologyUseRequest prepared,
      ObjectNode raw,
      OntologyUseResponse response,
      OntologyUseValidationReport report,
      OntologyUseJobOutcome outcome) {}

  private record QuoteMismatchFixture(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      OntologyRecordRef invalidEntity,
      OntologyRecordRef invalidSelection) {}

  private record CorroborationFixture(
      PreparedOntologyUseRequest prepared,
      ObjectNode raw,
      String comparisonKey,
      int invalidBindingIndex) {}
}
