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
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Finite v2 record-directory and contextual-isolation counterexamples. */
class OntologyScopedReferenceValidationTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final String REFERENCE_V3 =
      "urn:sourceanalysis:ontology-reference-response-v3";
  private static final String CORROBORATION_V1 =
      "ontology-use-reference-v3-corroboration-v1";
  private static final String CORROBORATION_V2 =
      "ontology-use-reference-v3-corroboration-v2";

  @Test
  void sourceV2DirectoryAndValidatorKeepTwoBindingsAndIndependentDetails() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    ObjectNode raw = sourceResponse(prepared);

    OntologyUseResponse parsed = parseV2(prepared, raw);
    assertThat(parsed.schemaVersion())
        .isEqualTo("urn:sourceanalysis:ontology-reference-response-v2");
    assertThat(parsed.toJson()).isEqualTo(raw);

    String comparisonKey = firstField(prepared.packet().input().path("fixedComparisons"));
    ObjectNode scene =
        (ObjectNode) prepared.packet().input().path("fixedComparisons").path(comparisonKey);
    List<String> candidateKeys = textValues(scene.path("candidateDefinitions"));
    List<String> currentKeys = textValues(scene.path("currentDefinitions"));
    assertThat(candidateKeys).hasSizeGreaterThanOrEqualTo(2);
    assertThat(currentKeys).hasSizeGreaterThanOrEqualTo(2);
    String detailKey = candidateKeys.get(0);
    String comparisonBase = "/comparisons/" + pointerToken(comparisonKey);
    List<OntologyRecordRef> directory =
        OntologyUsePrerequisites.completeRecordDirectory(
            prepared.packet().task().taskRef(), OntologyUseKind.REFERENCE, raw);

    assertThat(directory)
        .contains(
            record(prepared, "relations", comparisonBase + "/bindings/0/relation"),
            record(prepared, "reference", comparisonBase + "/bindings/0/reference"),
            record(prepared, "handoff", comparisonBase + "/bindings/0/handoff"),
            record(prepared, "sourceEffects", comparisonBase + "/bindings/0/sourceEffects/0"),
            record(prepared, "relations", comparisonBase + "/bindings/1/relation"),
            record(prepared, "reference", comparisonBase + "/bindings/1/reference"),
            record(prepared, "handoff", comparisonBase + "/bindings/1/handoff"),
            record(prepared, "sourceEffects", comparisonBase + "/bindings/1/sourceEffects/0"),
            record(
                prepared,
                "identities",
                "/entityDetails/" + pointerToken(detailKey) + "/identities/0"),
            record(
                prepared,
                "properties",
                "/entityDetails/" + pointerToken(detailKey) + "/properties/0"));

    OntologyUseValidationReport report = validate(prepared, parsed);
    assertThat(report.contractComplete()).isTrue();
    assertThat(report.validReferences())
        .contains(
            record(prepared, "relations", comparisonBase + "/bindings/0/relation"),
            record(prepared, "relations", comparisonBase + "/bindings/1/relation"),
            record(
                prepared,
                "identities",
                "/entityDetails/" + pointerToken(detailKey) + "/identities/0"),
            record(
                prepared,
                "properties",
                "/entityDetails/" + pointerToken(detailKey) + "/properties/0"));
    assertThat(report.snapshot().orElseThrow().response().toJson()).isEqualTo(raw);
  }

  @Test
  void configuredNeutralGeneralLinkBindingMatchesActualReferenceV3OutputSchema() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest prepared = prepareV3(reference);
    assertThat(prepared.packet().task().recipe().path("kindVariant").asText())
        .isEqualTo("GENERAL_LINK");
    JsonNode menu = prepared.packet().input().path("referenceEvidenceUnits");
    assertThat(menu.isArray()).isTrue();
    String unitKey = menu.path(0).path("unitKey").asText();
    assertThat(unitKey).isNotBlank();

    ObjectNode raw = ConfiguredCliFakeCodex.neutralGeneralLinkV3BindingResponse(prepared, unitKey);
    String pairKey = firstField(prepared.packet().input().path("fixedLinkPairs"));
    assertThat(raw.path("linkResults").path(pairKey).path("state").asText())
        .isEqualTo("HAS_BINDINGS");
    assertThat(raw.path("linkResults").path(pairKey).path("bindings")).hasSize(1);

    OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(raw), prepared.schema());
    assertThat(parsed.schemaVersion()).isEqualTo(REFERENCE_V3);
    assertThat(parsed.toJson()).isEqualTo(raw);
  }

  @Test
  void validatorKeepsIssuedReferenceEvidenceAfterCapturedRequestReopen() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        sourceSelectionWithNestedMissingCondition();
    PreparedOntologyUseRequest prepared =
        prepareCorroboratingV3(reference, CORROBORATION_V2, validCapturedExecutionIdentity());
    ObjectNode raw = sourceSelectionV3Response(prepared);
    OntologyUseResponse response = OntologyUseResponse.parse(bytes(raw), prepared.schema());
    OntologyUseValidationReport originalReport = validate(prepared, response);

    ObjectNode snapshot = OntologyUseJobOutcome.preparedSnapshot(prepared);
    PreparedOntologyUseRequest reopened =
        OntologyRequestFactory.reopenCapturedReferenceRequest(reference.manifest(), snapshot);
    List<String> responseUnitKeys = raw.findValuesAsText("unitKey");
    assertThat(responseUnitKeys).isNotEmpty();
    String evidenceUnitKey = responseUnitKeys.get(0);
    JsonNode visibleUnit = null;
    for (JsonNode unit : OntologyUseRequestAssembler.referenceEvidenceMenu(reopened.packet().input())) {
      if (evidenceUnitKey.equals(unit.path("unitKey").asText())) {
        visibleUnit = unit;
        break;
      }
    }
    assertThat(visibleUnit).isNotNull();
    JsonNode visibleOffset = visibleUnit.path("projectedStartOffsetUtf16");
    JsonNode issuedOffset =
        reopened.packet().sourceMap().path("issuedEvidenceUnits")
            .path(evidenceUnitKey).path("projectedStartOffsetUtf16");
    assertThat(visibleOffset.asLong()).isEqualTo(issuedOffset.asLong());
    assertThat(visibleOffset.getClass())
        .as("the saved base64 input is reparsed while the captured private map retains its generated numeric node")
        .isNotEqualTo(issuedOffset.getClass());

    OntologyUseValidationReport reopenedReport =
        validate(reopened, OntologyUseResponse.parse(bytes(raw), reopened.schema()));
    String comparisonKey = firstField(reopened.packet().input().path("fixedComparisons"));
    String bindingBase = "/comparisons/" + pointerToken(comparisonKey) + "/bindings/0";
    assertThat(originalReport.validReferences())
        .contains(
            record(prepared, "relations", bindingBase + "/relation"),
            record(prepared, "handoff", bindingBase + "/handoff"));
    assertThat(reopenedReport.validReferences())
        .as("snapshot recovery must not drop evidence whose JSON values are unchanged")
        .containsExactlyElementsOf(originalReport.validReferences());
  }

  @Test
  void sourceV3KeepsAliasDirectionAndUnitEvidenceSeparateFromRawTypedResolution()
      throws Exception {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared = prepareV3(reference);
    assertThat(prepared.packet().input().path("schemaVersion").asText())
        .isEqualTo("ontology-use-input-v3");
    assertThat(prepared.schema().path("$id").asText()).isEqualTo(REFERENCE_V3);

    ObjectNode raw = sourceResponseV3(prepared);
    assertThat(raw.findValues("fromEntityRef")).isEmpty();
    assertThat(raw.findValues("toEntityRef")).isEmpty();
    assertThat(raw.findValues("quote")).isEmpty();
    assertThat(raw.toString()).contains("FIRST_TO_SECOND", "SECOND_TO_FIRST", "unitKey");
    OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(raw), prepared.schema());
    assertThat(parsed.schemaVersion()).isEqualTo(REFERENCE_V3);
    assertThat(parsed.toJson()).isEqualTo(raw);
    ImmutableBytes canonicalRaw = new CanonicalJsonCodec().encodeCanonical(raw);
    assertThat(parsed.canonicalJson()).isEqualTo(canonicalRaw);
    assertThat(OntologyUseResponse.reopen(canonicalRaw, prepared.schema()).toJson())
        .isEqualTo(raw);

    String comparisonKey = firstField(prepared.packet().input().path("fixedComparisons"));
    String relationPath =
        "/comparisons/" + pointerToken(comparisonKey) + "/bindings/0/relation";
    ObjectNode binding =
        (ObjectNode) raw.at("/comparisons/" + pointerToken(comparisonKey) + "/bindings/0");
    JsonNode scene = prepared.packet().input().path("fixedComparisons").path(comparisonKey);
    String sourceAlias = binding.path("sourceEntityKey").asText();
    String currentAlias = binding.path("currentEntityKey").asText();
    boolean forward = "FIRST_TO_SECOND".equals(raw.at(relationPath).path("direction").asText());
    OntologyRecordRef expectedFrom =
        typedRef(prepared.packet().input().path("entityCatalog").path(forward ? sourceAlias : currentAlias));
    OntologyRecordRef expectedTo =
        typedRef(prepared.packet().input().path("entityCatalog").path(forward ? currentAlias : sourceAlias));

    Object resolution = resolveReferenceV3(parsed, prepared.packet().sourceMap());
    assertThat(referenceResolutionEndpoint(resolution, "fromEntityRef", relationPath))
        .isEqualTo(expectedFrom);
    assertThat(referenceResolutionEndpoint(resolution, "toEntityRef", relationPath))
        .isEqualTo(expectedTo);
    ObjectNode resolutionWire = (ObjectNode) referenceResolutionJson(resolution);
    String sourceMapSha = sha256(new CanonicalJsonCodec().encodeCanonical(
        prepared.packet().sourceMap()).copyToByteArray());
    String rawSha = sha256(parsed.canonicalJson().copyToByteArray());
    assertThat(resolutionWire.toString()).contains(sourceMapSha, rawSha);
    assertThat(resolutionWire.findValuesAsText("taskRef"))
        .contains(prepared.packet().task().taskRef());
    assertThat(resolutionWire.findValue("text"))
        .as("the resolver persists a unit location, never a duplicate source body")
        .isNull();
    assertThat(parsed.toJson()).isEqualTo(raw);

    List<String> candidateAliases = textValues(scene.path("candidateDefinitions"));
    List<String> currentAliases = textValues(scene.path("currentDefinitions"));
    JsonNode rawBindings = raw.path("comparisons").path(comparisonKey).path("bindings");
    List<String> issuedAliasesOutsideCurrent =
        candidateAliases.stream().filter(alias -> !currentAliases.contains(alias)).toList();
    boolean hasIssuedOppositeSideAlias = !issuedAliasesOutsideCurrent.isEmpty();
    String invalidAlias =
        hasIssuedOppositeSideAlias
            ? issuedAliasesOutsideCurrent.get(0)
            : "unissued-cross-scene-test-alias";
    int invalidBindingIndex = 0;
    if (hasIssuedOppositeSideAlias) {
      for (int index = 0; index < rawBindings.size(); index++) {
        if (!invalidAlias.equals(rawBindings.path(index).path("sourceEntityKey").asText())) {
          invalidBindingIndex = index;
          break;
        }
      }
    } else {
      assertThat(prepared.packet().input().path("entityCatalog").has(invalidAlias)).isFalse();
    }
    String invalidRelationPath =
        "/comparisons/"
            + pointerToken(comparisonKey)
            + "/bindings/"
            + invalidBindingIndex
            + "/relation";
    ObjectNode invalidAliasResponse = raw.deepCopy();
    ((ObjectNode)
            invalidAliasResponse.at(
                "/comparisons/"
                    + pointerToken(comparisonKey)
                    + "/bindings/"
                    + invalidBindingIndex))
        .put("currentEntityKey", invalidAlias);
    OntologyRecordRef relationRef = record(prepared, "relations", invalidRelationPath);
    boolean rejected = false;
    try {
      OntologyUseResponse invalidParsed =
          OntologyUseResponse.parse(bytes(invalidAliasResponse), prepared.schema());
      OntologyUseValidationReport invalidReport = validate(prepared, invalidParsed);
      rejected = !invalidReport.validReferences().contains(relationRef);
    } catch (IllegalArgumentException invalidAliasOrSchema) {
      rejected = true;
    }
    assertThat(rejected)
        .as(
            hasIssuedOppositeSideAlias
                ? "an issued alias absent from this scene's current side cannot validate"
                : "an unissued alias is rejected; this fixture has no issued cross-scene alias")
        .isTrue();
  }

  @Test
  void corroborationV1KeepsItsDirectConditionExceptionNarrow() {
    OntologyScopedRelationRequestTest.ReferenceCase clean =
        OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    PreparedOntologyUseRequest cleanPrepared = prepareCorroboratingV3(clean);
    assertThat(eligibleRecords(cleanPrepared))
        .as("v1 keeps its eligibility exception limited to invalid observations")
        .doesNotContain(selectedObservation(clean));
    assertThat(clean.prerequisites().snapshots().stream()
            .flatMap(snapshot -> snapshot.validReferences().stream()))
        .as("the clean observation remains available through the ordinary valid-reference set")
        .contains(selectedObservation(clean));
    ObjectNode cleanRaw = sourceSelectionV3Response(cleanPrepared);
    OntologyUseValidationReport cleanReport =
        validate(cleanPrepared, OntologyUseResponse.parse(bytes(cleanRaw), cleanPrepared.schema()));
    String comparisonKey = firstField(cleanPrepared.packet().input().path("fixedComparisons"));
    assertThat(cleanReport.validReferences())
        .as(
            "the existing v1 clean control should retain the selected relation; diagnostics=%s",
            cleanReport.toJson().path("diagnostics"))
        .contains(record(cleanPrepared, "relations", "/comparisons/" + pointerToken(comparisonKey) + "/bindings/0/relation"));

    OntologyScopedRelationRequestTest.ReferenceCase nestedBroken =
        sourceSelectionWithNestedMissingCondition();
    PreparedOntologyUseRequest v1BrokenPrepared = prepareCorroboratingV3(nestedBroken);
    OntologyRecordRef selectedObservation = selectedObservation(nestedBroken);
    assertThat(v1BrokenPrepared.packet().sourceMap().path("referencePriorCorroboration").path("schemaVersion").asText())
        .isEqualTo("ontology-reference-prior-corroboration-v1");
    assertThat(eligibleRecords(v1BrokenPrepared)).doesNotContain(selectedObservation);
    ObjectNode v1BrokenRaw = sourceSelectionV3Response(v1BrokenPrepared);
    OntologyUseValidationReport v1BrokenReport =
        validate(
            v1BrokenPrepared,
            OntologyUseResponse.parse(bytes(v1BrokenRaw), v1BrokenPrepared.schema()));
    assertThat(v1BrokenReport.validReferences())
        .doesNotContain(
            record(
                v1BrokenPrepared,
                "relations",
                "/comparisons/"
                    + pointerToken(firstField(v1BrokenPrepared.packet().input().path("fixedComparisons")))
                    + "/bindings/0/relation"));
    assertNestedObservationRemainsInvalid(nestedBroken, selectedObservation);
  }

  @Test
  void corroborationV2AcceptsOnlyTheNestedConditionLocationAndKeepsIndependentRecords() {
    OntologyScopedRelationRequestTest.ReferenceCase nestedBroken =
        sourceSelectionWithNestedMissingCondition();
    OntologyRecordRef selectedObservation = selectedObservation(nestedBroken);
    PreparedOntologyUseRequest prepared = prepareCorroboratingV3(nestedBroken, CORROBORATION_V2);
    assertThat(prepared.packet().sourceMap().path("referencePriorCorroboration").path("schemaVersion").asText())
        .isEqualTo("ontology-reference-prior-corroboration-v2");
    assertThat(eligibleRecords(prepared)).contains(selectedObservation);
    assertNestedObservationRemainsInvalid(nestedBroken, selectedObservation);

    String comparisonKey = firstField(prepared.packet().input().path("fixedComparisons"));
    String bindingBase = "/comparisons/" + pointerToken(comparisonKey) + "/bindings/0";
    ObjectNode raw = sourceSelectionV3Response(prepared);
    OntologyUseValidationReport positive =
        validate(prepared, OntologyUseResponse.parse(bytes(raw), prepared.schema()));
    OntologyRecordRef relation = record(prepared, "relations", bindingBase + "/relation");
    OntologyRecordRef handoff = record(prepared, "handoff", bindingBase + "/handoff");
    assertThat(positive.validReferences())
        .as(
            "fresh R3 source match and issued physical unit authorize the independently checked scene; diagnostics=%s",
            positive.toJson().path("diagnostics"))
        .contains(relation, handoff);

    ObjectNode wrongUnit = raw.deepCopy();
    String sourceAlias = wrongUnit.at(bindingBase).path("sourceEntityKey").asText();
    ((ObjectNode)
            wrongUnit.at(
                "/comparisons/"
                    + pointerToken(comparisonKey)
                    + "/sourceMatches/"
                    + pointerToken(sourceAlias)))
        .withArray("evidence")
        .removeAll()
        .addObject()
        .put("unitKey", "unissued-physical-unit");
    boolean wrongUnitRejected = false;
    try {
      OntologyUseValidationReport wrongUnitReport =
          validate(prepared, OntologyUseResponse.parse(bytes(wrongUnit), prepared.schema()));
      wrongUnitRejected =
          !wrongUnitReport.validReferences().contains(relation)
              && !wrongUnitReport.validReferences().contains(handoff);
    } catch (IllegalArgumentException invalidUnit) {
      wrongUnitRejected = true;
    }
    assertThat(wrongUnitRejected)
        .as("a unit not issued for this prepared request cannot corroborate either sibling")
        .isTrue();

    ObjectNode missingConditionEvidence = raw.deepCopy();
    ObjectNode targetIdentity =
        (ObjectNode) missingConditionEvidence.at(bindingBase + "/reference/targetIdentity");
    String currentTaskRef = prepared.packet().task().taskRef();
    String missingIdentityPath = "/ontology/identities/999";
    assertThat(prepared.packet().input().path("entityCatalog").findValuesAsText("path"))
        .as("the syntactically valid current-task identity address is not present in the issued catalog")
        .doesNotContain(missingIdentityPath);
    targetIdentity.put("state", "RESOLVED");
    targetIdentity
        .putObject("ref")
        .put("taskRef", currentTaskRef)
        .put("category", "identities")
        .put("path", missingIdentityPath);
    targetIdentity.putNull("reason");
    OntologyUseValidationReport nonexistentIdentity =
        validate(
            prepared,
            OntologyUseResponse.parse(bytes(missingConditionEvidence), prepared.schema()));
    assertThat(nonexistentIdentity.validReferences())
        .as("a missing targetIdentity isolates its own reference while retaining independent siblings")
        .contains(relation, handoff)
        .doesNotContain(record(prepared, "reference", bindingBase + "/reference"));

    assertV2DoesNotCorroborateUnexpectedDiagnostic(nestedBroken, selectedObservation, "UNEXPECTED_DIAGNOSTIC", null);
    assertV2DoesNotCorroborateUnexpectedDiagnostic(
        nestedBroken,
        selectedObservation,
        "ONTOLOGY_CONDITION_EVIDENCE_REQUIRED",
        "/sourceObservations/"
            + pointerToken(selectedObservationSelectionKey(nestedBroken))
            + "/fillbacks/0/guard/conditions/0/meaning");
  }

  @Test
  void frozenCorroborationProtocolMustMatchFactoryInputAndPriorPolicyVersion() throws Exception {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    PreparedOntologyUseRequest v1 = prepareCorroboratingV3(reference, CORROBORATION_V1);
    PreparedOntologyUseRequest v2 = prepareCorroboratingV3(reference, CORROBORATION_V2);

    assertThat(v1.schema().path("$id").asText()).isEqualTo(REFERENCE_V3);
    assertThat(v1.packet().input().path("schemaVersion").asText())
        .isEqualTo("ontology-use-input-v3");
    assertThat(v1.packet().sourceMap().at("/referencePriorCorroboration/schemaVersion").asText())
        .isEqualTo("ontology-reference-prior-corroboration-v1");
    assertThat(v2.schema().path("$id").asText()).isEqualTo(REFERENCE_V3);
    assertThat(v2.packet().input().path("schemaVersion").asText())
        .isEqualTo("ontology-use-input-v4");
    assertThat(v2.packet().sourceMap().at("/referencePriorCorroboration/schemaVersion").asText())
        .isEqualTo("ontology-reference-prior-corroboration-v2");

    // Preserve the legacy four-argument behavior while binding new calls to frozen outer protocol.
    verifyReferenceAuthority(
        reference.manifest(),
        reference.task().taskRef(),
        v1.packet().sourceMap(),
        reference.prerequisites(),
        false);
    verifyReferenceAuthority(
        reference.manifest(),
        reference.task().taskRef(),
        v2.packet().sourceMap(),
        reference.prerequisites(),
        false);

    verifyReferenceAuthorityWithProtocol(reference, v1, CORROBORATION_V1);
    verifyReferenceAuthorityWithProtocol(reference, v2, CORROBORATION_V2);
    assertThatThrownBy(
            () -> verifyReferenceAuthorityWithProtocol(reference, v2, CORROBORATION_V1))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () -> verifyReferenceAuthorityWithProtocol(reference, v1, CORROBORATION_V2))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void issuedEvidenceMenuMustMatchTheActualPreparedInputForBothLayouts() throws Exception {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    PreparedOntologyUseRequest v1 = prepareCorroboratingV3(reference, CORROBORATION_V1);
    PreparedOntologyUseRequest v2 = prepareCorroboratingV3(reference, CORROBORATION_V2);

    assertThat(v1.packet().input().path("schemaVersion").asText())
        .isEqualTo("ontology-use-input-v3");
    assertThat(v2.packet().input().path("schemaVersion").asText())
        .isEqualTo("ontology-use-input-v4");
    assertThat(v1.packet().sourceMap().path("issuedEvidenceUnits").size()).isPositive();
    assertThat(v2.packet().sourceMap().path("issuedEvidenceUnits").size())
        .isEqualTo(v1.packet().sourceMap().path("issuedEvidenceUnits").size());

    verifyReferenceEvidenceMenu(v1.packet().input(), v1.packet().sourceMap());
    verifyReferenceEvidenceMenu(v2.packet().input(), v2.packet().sourceMap());

    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    ObjectNode canonicalReopenedV4Input =
        (ObjectNode) codec.parseCanonical(codec.encodeCanonical(v2.packet().input()));
    assertThat(canonical(canonicalReopenedV4Input))
        .as("canonical persistence preserves the v4 menu's JSON values")
        .isEqualTo(canonical(v2.packet().input()));
    verifyReferenceEvidenceMenu(canonicalReopenedV4Input, v2.packet().sourceMap());

    ObjectNode missingV3Unit = v1.packet().input();
    ((ArrayNode) missingV3Unit.path("referenceEvidenceUnits")).remove(0);
    assertThatThrownBy(
            () -> verifyReferenceEvidenceMenu(missingV3Unit, v1.packet().sourceMap()))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode missingV4Unit = v2.packet().input();
    ObjectNode firstBodyWithMenu = firstBodyWithReferenceEvidenceObject(missingV4Unit);
    ((ArrayNode) firstBodyWithMenu.path("referenceEvidenceUnits")).remove(0);
    assertThatThrownBy(
            () -> verifyReferenceEvidenceMenu(missingV4Unit, v2.packet().sourceMap()))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode wrongBodyV4 = v2.packet().input();
    JsonNode firstBody = firstBodyWithReferenceEvidence(wrongBodyV4);
    JsonNode firstUnit = firstBody.path("referenceEvidenceUnits").path(0);
    ObjectNode otherBody = null;
    for (JsonNode body : wrongBodyV4.path("bodyStore")) {
      if (!body.path("bodyRef").equals(firstBody.path("bodyRef"))) {
        otherBody = (ObjectNode) body;
        break;
      }
    }
    assertThat(otherBody).as("v4 fixture has a distinct body to test wrong ownership").isNotNull();
    otherBody.withArray("referenceEvidenceUnits").add(firstUnit.deepCopy());
    assertThatThrownBy(() -> verifyReferenceEvidenceMenu(wrongBodyV4, v2.packet().sourceMap()))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode changedUntrustedProjection = v2.packet().input();
    ObjectNode changedBody = firstBodyWithReferenceEvidenceObject(changedUntrustedProjection);
    ObjectNode changedUnit = (ObjectNode) changedBody.path("referenceEvidenceUnits").path(0);
    changedUnit.put(
        "projectedStartOffsetUtf16",
        changedUnit.path("projectedStartOffsetUtf16").asInt() + 1);
    assertThatThrownBy(
            () ->
                verifyReferenceEvidenceMenu(
                    changedUntrustedProjection, v2.packet().sourceMap()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void corroborationV2MovesEvidenceMenusByBodyWithoutChangingV3Units() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    PreparedOntologyUseRequest legacyV3 = prepareV3(reference);
    PreparedOntologyUseRequest prepared = prepareCorroboratingV3(reference, CORROBORATION_V2);
    ObjectNode input = prepared.packet().input();

    assertThat(legacyV3.packet().input().path("schemaVersion").asText())
        .as("the existing v3 input wire remains supported")
        .isEqualTo("ontology-use-input-v3");
    assertThat(legacyV3.schema().path("$id").asText()).isEqualTo(REFERENCE_V3);
    assertThat(legacyV3.packet().input().path("referenceEvidenceUnits").isArray()).isTrue();
    assertThat(input.path("schemaVersion").asText()).isEqualTo("ontology-use-input-v4");
    assertThat(prepared.schema().path("$id").asText()).isEqualTo(REFERENCE_V3);
    assertThat(input.has("referenceEvidenceUnits")).isFalse();

    Map<String, ArrayNode> expectedByBody = new LinkedHashMap<>();
    for (JsonNode unit : legacyV3.packet().input().path("referenceEvidenceUnits")) {
      String bodyRef = unit.path("bodyRef").asText();
      expectedByBody.computeIfAbsent(bodyRef, ignored -> JSON.arrayNode()).add(unit.deepCopy());
    }
    for (JsonNode body : input.path("bodyStore")) {
      String bodyRef = body.path("bodyRef").asText();
      ArrayNode expected = expectedByBody.get(bodyRef);
      if (expected == null) {
        assertThat(body.has("referenceEvidenceUnits")).isFalse();
        continue;
      }
      assertThat(canonical(body.path("referenceEvidenceUnits")))
          .as("all prior units for body %s are moved without rewriting their rows", bodyRef)
          .isEqualTo(canonical(expected));
      for (JsonNode unit : body.path("referenceEvidenceUnits")) {
        assertThat(unit.path("bodyRef").asText()).isEqualTo(bodyRef);
      }
    }
    assertThat(expectedByBody.keySet())
        .as("every prior menu body must still be represented by exactly one bodyStore row")
        .allSatisfy(
            bodyRef ->
                assertThat(input.path("bodyStore").findValues("bodyRef"))
                    .anySatisfy(value -> assertThat(value.asText()).isEqualTo(bodyRef)));
    assertThat(canonical(input.path("sourceUnits")))
        .isEqualTo(canonical(legacyV3.packet().input().path("sourceUnits")));
    assertThat(canonical(prepared.packet().sourceMap().path("issuedEvidenceUnits")))
        .isEqualTo(canonical(legacyV3.packet().sourceMap().path("issuedEvidenceUnits")));

    List<String> bodyMenuKeys = referenceEvidenceUnits(input).stream()
        .map(unit -> unit.path("unitKey").asText())
        .sorted()
        .toList();
    List<String> schemaKeys = textValues(prepared.schema().at("/$defs/evidence/properties/unitKey/enum"))
        .stream()
        .sorted()
        .toList();
    assertThat(schemaKeys).containsExactlyElementsOf(bodyMenuKeys);
  }

  @Test
  void corroborationV4RejectsUnknownBodiesAndDuplicateBodyMenuUnits() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    PreparedOntologyUseRequest prepared = prepareCorroboratingV3(reference, CORROBORATION_V2);
    ObjectNode input = prepared.packet().input();
    assertThat(input.path("schemaVersion").asText()).isEqualTo("ontology-use-input-v4");

    ObjectNode unknownBody = input.deepCopy();
    JsonNode firstUnit = firstReferenceEvidenceUnit(unknownBody);
    String unknownBodyRef = "body-not-in-the-prepared-store";
    ((ObjectNode) firstUnit).put("bodyRef", unknownBodyRef);
    assertCorruptedV4MenuIsRejected(prepared, unknownBody, "unknown body reference");

    ObjectNode duplicateUnit = input.deepCopy();
    ObjectNode firstBody = (ObjectNode) firstBodyWithReferenceEvidence(duplicateUnit);
    ObjectNode secondBody = (ObjectNode) secondBodyWithDifferentRef(duplicateUnit, firstBody);
    JsonNode duplicate = firstBody.path("referenceEvidenceUnits").path(0).deepCopy();
    ((ObjectNode) duplicate).put("bodyRef", secondBody.path("bodyRef").asText());
    secondBody.withArray("referenceEvidenceUnits").add(duplicate);
    assertCorruptedV4MenuIsRejected(prepared, duplicateUnit, "duplicate unit key across body menus");
  }

  @Test
  void sourceV3RegistrationAcceptsSpanWhenFileShaWasNotCaptured() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared = prepareV3(reference);
    ObjectNode sourceMap = prepared.packet().sourceMap().deepCopy();
    JsonNode menuUnit = prepared.packet().input().path("referenceEvidenceUnits").path(0);
    String unitKey = menuUnit.path("unitKey").asText();
    String sourceRef = menuUnit.path("sourceRef").asText();
    ObjectNode unit = issuedUnit(sourceMap, unitKey);
    ObjectNode locator = sourceLocator(sourceMap, sourceRef);
    JsonNode range = locator.path("range");

    assertThat(menuUnit.path("projectedStartOffsetUtf16").isIntegralNumber()).isTrue();
    assertThat(menuUnit.findValue("sourceStartOffsetUtf16")).isNull();
    assertThat(unit.path("sourceStartOffsetUtf16").isIntegralNumber()).isTrue();
    assertThat(unit.path("lengthUtf16").asInt(-1)).isPositive();
    assertThat(range.path("startOffsetUtf16").isIntegralNumber()).isTrue();
    assertThat(range.path("lengthUtf16").asInt(-1)).isPositive();
    locator.remove("sha256");
    unit.remove("sha256");

    assertThat(OntologyUseResponse.referenceV3UnitIsRegistered(
            sourceMap, unitKey, prepared.packet().task().taskRef()))
        .as("a registered physical span remains usable when the locator has no file SHA")
        .isTrue();
    assertThat(locator.has("sha256")).isFalse();
    assertThat(unit.has("sha256")).isFalse();
  }

  @Test
  void sourceV3RegistrationRejectsBodyRefRangeAndShaContradictingRetainedOrigin() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared = prepareV3(reference);
    ObjectNode originalMap = prepared.packet().sourceMap().deepCopy();
    JsonNode menuUnit = prepared.packet().input().path("referenceEvidenceUnits").path(0);
    String unitKey = menuUnit.path("unitKey").asText();
    String sourceRef = menuUnit.path("sourceRef").asText();
    String taskRef = prepared.packet().task().taskRef();

    ObjectNode wrongBodyMap = originalMap.deepCopy();
    issuedUnit(wrongBodyMap, unitKey).put("bodyRef", "body-not-registered-for-source");
    assertThat(OntologyUseResponse.referenceV3UnitIsRegistered(wrongBodyMap, unitKey, taskRef))
        .as("the private unit must retain its registered body identity")
        .isFalse();

    ObjectNode wrongRangeMap = originalMap.deepCopy();
    ObjectNode wrongRangeUnit = issuedUnit(wrongRangeMap, unitKey);
    ObjectNode wrongRangeLocator = sourceLocator(wrongRangeMap, sourceRef);
    long locatorEnd =
        wrongRangeLocator.path("range").path("startOffsetUtf16").asLong()
            + wrongRangeLocator.path("range").path("lengthUtf16").asLong();
    wrongRangeUnit.put("sourceStartOffsetUtf16", locatorEnd);
    assertThat(OntologyUseResponse.referenceV3UnitIsRegistered(wrongRangeMap, unitKey, taskRef))
        .as("the private unit cannot point beyond its registered locator span")
        .isFalse();

    ObjectNode forgedShaMap = originalMap.deepCopy();
    ObjectNode forgedUnit = issuedUnit(forgedShaMap, unitKey);
    ObjectNode forgedLocator = sourceLocator(forgedShaMap, sourceRef);
    String physicalPath = sourceLocator(originalMap, sourceRef).path("path").asText();
    List<String> unchangedOriginHashes = new ArrayList<>();
    for (JsonNode origin : originalMap.path("bodyOrigins")) {
      JsonNode range = origin.path("range");
      String originPath = origin.path("path").asText();
      if (originPath.isBlank()) originPath = range.path("path").asText();
      if (!physicalPath.equals(originPath)) continue;
      for (JsonNode owner : List.of(origin, range)) {
        for (String field : List.of("sha256", "sourceSha256")) {
          JsonNode hash = owner.get(field);
          if (hash != null && hash.isTextual()) unchangedOriginHashes.add(hash.asText());
        }
      }
    }
    assertThat(unchangedOriginHashes)
        .as("the fixture retains an independent source-map hash for the same physical path")
        .isNotEmpty();
    String forgedSha = sha256("forged-file-sha-for-r3-test");
    assertThat(unchangedOriginHashes).doesNotContain(forgedSha);
    forgedLocator.put("sha256", forgedSha);
    forgedUnit.put("sha256", forgedSha);
    assertThat(OntologyUseResponse.referenceV3LocatorMatchesKnownOrigins(forgedShaMap, forgedLocator))
        .as("coherently changed locator/unit hashes contradict the unchanged body-origin anchor")
        .isFalse();
    assertThat(OntologyUseResponse.referenceV3UnitIsRegistered(forgedShaMap, unitKey, taskRef))
        .as("registration rejects the SHA that conflicts with retained same-path origin metadata")
        .isFalse();
  }

  @Test
  void sourceV2WrongConcreteEndpointsIsolateOnlyThatBindingAndItsDescendants() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    ObjectNode positive = sourceResponse(prepared);
    OntologyUseResponse parsedPositive = parseV2(prepared, positive);
    OntologyUseValidationReport positiveReport = validate(prepared, parsedPositive);
    assertThat(positiveReport.contractComplete()).isTrue();

    String comparisonKey = firstField(prepared.packet().input().path("fixedComparisons"));
    ObjectNode scene =
        (ObjectNode) prepared.packet().input().path("fixedComparisons").path(comparisonKey);
    List<String> candidateKeys = textValues(scene.path("candidateDefinitions"));
    List<String> currentKeys = textValues(scene.path("currentDefinitions"));
    assertThat(candidateKeys).hasSizeGreaterThanOrEqualTo(3);
    assertThat(currentKeys).hasSizeGreaterThanOrEqualTo(3);
    String base = "/comparisons/" + pointerToken(comparisonKey);
    OntologyRecordRef correctRelation = record(prepared, "relations", base + "/bindings/0/relation");
    assertThat(positiveReport.validReferences()).contains(correctRelation);

    ObjectNode corrupted = positive.deepCopy();
    ObjectNode wrongRelation =
        (ObjectNode) corrupted.at(base + "/bindings/1/relation");
    wrongRelation.set(
        "fromEntityRef",
        prepared.packet().input().path("entityCatalog").path(candidateKeys.get(2)).deepCopy());
    wrongRelation.set(
        "toEntityRef",
        prepared.packet().input().path("entityCatalog").path(currentKeys.get(2)).deepCopy());

    OntologyUseResponse parsedCorrupted = parseV2(prepared, corrupted);
    OntologyUseValidationReport report = validate(prepared, parsedCorrupted);
    OntologyRecordRef wrongRelationRef = record(prepared, "relations", base + "/bindings/1/relation");
    assertThat(report.validReferences()).contains(correctRelation);
    assertThat(report.validReferences())
        .doesNotContain(
            wrongRelationRef,
            record(prepared, "reference", base + "/bindings/1/reference"),
            record(prepared, "handoff", base + "/bindings/1/handoff"),
            record(prepared, "sourceEffects", base + "/bindings/1/sourceEffects/0"));
    assertThat(isolatedPaths(report))
        .contains(
            wrongRelationRef.path(),
            base + "/bindings/1/reference",
            base + "/bindings/1/handoff",
            base + "/bindings/1/sourceEffects/0");
    assertThat(report.validReferences())
        .contains(
            record(
                prepared,
                "properties",
                "/entityDetails/"
                    + pointerToken(candidateKeys.get(0))
                    + "/properties/0"));
    assertThat(report.snapshot().orElseThrow().response().toJson()).isEqualTo(corrupted);
  }

  @Test
  void sourceV2NoOrUnresolvedSourceMatchRejectsOnlyItsBinding() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    ObjectNode raw = sourceResponse(prepared);
    String comparisonKey = firstField(prepared.packet().input().path("fixedComparisons"));
    String base = "/comparisons/" + pointerToken(comparisonKey);
    String rejectedSourceKey = raw.at(base + "/bindings/1/sourceEntityKey").asText();
    ((ObjectNode) raw.at(base + "/sourceMatches/" + pointerToken(rejectedSourceKey)))
        .put("matchesSelectedSource", "NO");

    OntologyUseResponse parsed = parseV2(prepared, raw);
    OntologyUseValidationReport report = validate(prepared, parsed);
    assertThat(report.validReferences())
        .contains(
            record(prepared, "relations", base + "/bindings/0/relation"),
            record(
                prepared,
                "identities",
                "/entityDetails/"
                    + pointerToken(firstField(raw.path("entityDetails")))
                    + "/identities/0"));
    assertThat(report.validReferences())
        .doesNotContain(
            record(prepared, "relations", base + "/bindings/1/relation"),
            record(prepared, "reference", base + "/bindings/1/reference"),
            record(prepared, "handoff", base + "/bindings/1/handoff"),
            record(prepared, "sourceEffects", base + "/bindings/1/sourceEffects/0"));
    assertThat(isolatedPaths(report))
        .contains(
            base + "/bindings/1/relation",
            base + "/bindings/1/reference",
            base + "/bindings/1/handoff",
            base + "/bindings/1/sourceEffects/0");
    assertThat(report.snapshot().orElseThrow().response().toJson()).isEqualTo(raw);
  }

  @Test
  void generalV2PageNoLinkKeepsDetailsAndRejectsSyntheticBindings() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    ObjectNode raw = generalNoLinkResponse(prepared);
    OntologyUseResponse parsed = parseV2(prepared, raw);

    String pairKey = firstField(prepared.packet().input().path("fixedLinkPairs"));
    ObjectNode pair =
        (ObjectNode) prepared.packet().input().path("fixedLinkPairs").path(pairKey);
    String leftKey = textValues(pair.path("leftDefinitions")).get(0);
    String rightKey = textValues(pair.path("rightDefinitions")).get(0);
    String base = "/linkResults/" + pointerToken(pairKey);
    List<OntologyRecordRef> directory =
        OntologyUsePrerequisites.completeRecordDirectory(
            prepared.packet().task().taskRef(), OntologyUseKind.REFERENCE, raw);
    assertThat(directory)
        .contains(
            record(
                prepared,
                "identities",
                "/entityDetails/" + pointerToken(leftKey) + "/identities/0"),
            record(
                prepared,
                "properties",
                "/entityDetails/" + pointerToken(leftKey) + "/properties/0"))
        .noneMatch(value -> "relations".equals(value.category()))
        .noneMatch(value -> "linkAssessment".equals(value.category()));
    assertThat(raw.at(base + "/bindings")).isEmpty();

    OntologyUseValidationReport noLinkReport = validate(prepared, parsed);
    assertThat(noLinkReport.validReferences())
        .contains(
            record(
                prepared,
                "identities",
                "/entityDetails/" + pointerToken(leftKey) + "/identities/0"),
            record(
                prepared,
                "properties",
                "/entityDetails/" + pointerToken(leftKey) + "/properties/0"));
    assertThat(noLinkReport.validReferences())
        .noneMatch(value -> "relations".equals(value.category()))
        .noneMatch(value -> "linkAssessment".equals(value.category()));
    assertThat(noLinkReport.snapshot().orElseThrow().response().toJson()).isEqualTo(raw);

    ObjectNode invalidNoLink = raw.deepCopy();
    ObjectNode invalidLink = (ObjectNode) invalidNoLink.at(base);
    ObjectNode binding = invalidLink.withArray("bindings").addObject();
    binding.put("leftEntityKey", leftKey).put("rightEntityKey", rightKey);
    binding.set(
        "relation",
        relation(
            prepared,
            prepared.packet().input().path("entityCatalog").path(leftKey),
            prepared.packet().input().path("entityCatalog").path(rightKey),
            0));
    binding.set("linkAssessment", noLinkAssessment(prepared));
    OntologyUseResponse parsedInvalid = parseV2(prepared, invalidNoLink);
    OntologyUseValidationReport invalidReport = validate(prepared, parsedInvalid);
    assertThat(invalidReport.validReferences())
        .doesNotContain(record(prepared, "relations", base + "/bindings/0/relation"));
    assertThat(isolatedPaths(invalidReport))
        .contains(
            base + "/bindings/0/relation",
            base + "/bindings/0/linkAssessment");
    assertThat(invalidReport.validReferences())
        .contains(
            record(
                prepared,
                "properties",
                "/entityDetails/" + pointerToken(leftKey) + "/properties/0"));
  }

  @Test
  void corroboratingR3AuthorityReissuesFixedPagePairAndRejectsIncompleteIdentity() throws Exception {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    PreparedOntologyUseRequest prepared = prepareCorroboratingV3(reference);
    ObjectNode input = prepared.packet().input();
    ObjectNode savedMap = prepared.packet().sourceMap().deepCopy();
    String pairKey = firstField(input.path("fixedLinkPairs"));
    ObjectNode pair = (ObjectNode) input.path("fixedLinkPairs").path(pairKey);
    UseTaskManifest.Task task = reference.manifest().task(prepared.packet().task().taskRef());
    String leftUse = pair.path("leftUse").asText();
    String rightUse = pair.path("rightUse").asText();
    assertThat(task.recipe().path("kindVariant").asText()).isEqualTo("GENERAL_LINK");
    assertThat(task.recipe().path("leftUseRef").asText()).isEqualTo(leftUse);
    assertThat(task.recipe().path("rightUseRef").asText()).isEqualTo(rightUse);
    assertThat(task.recipe().has("pairingClue")).isTrue();
    assertThat(pair.path("pairKey").asText())
        .isEqualTo(task.recipe().path("pairKey").asText());
    assertThat(task.useRefs()).contains(leftUse, rightUse);
    JsonNode technicalCandidate = task.recipe().path("technicalCandidate");
    assertThat(task.entryIds())
        .contains(
            technicalCandidate.path("leftEntryId").asText(),
            technicalCandidate.path("rightEntryId").asText());
    assertThat(task.dependencyTaskRefs())
        .containsExactlyInAnyOrderElementsOf(
            reference.prerequisites().snapshots().stream()
                .map(OntologyUsePrerequisites.Snapshot::taskRef)
                .toList());
    assertThat(savedMap.path("referencePriorCorroboration").path("schemaVersion").asText())
        .isEqualTo("ontology-reference-prior-corroboration-v1");

    ObjectNode sideCatalog =
        (ObjectNode) savedMap.path("useFirstEndpointCatalog").path(pairKey);
    assertThat(sideCatalog.path("leftUse").asText()).isEqualTo(leftUse);
    assertThat(sideCatalog.path("rightUse").asText()).isEqualTo(rightUse);
    assertThat(sideCatalog.path("leftTask").asText()).isEqualTo(pair.path("leftTask").asText());
    assertThat(sideCatalog.path("rightTask").asText()).isEqualTo(pair.path("rightTask").asText());
    ObjectNode taskReceipt = (ObjectNode) savedMap.path("preparationReceipt");
    assertThat(taskReceipt.path("schemaVersion").asText())
        .isEqualTo("ontology-use-task-receipt-v1");
    assertThat(textValues(taskReceipt.path("entryIds")))
        .containsExactlyInAnyOrderElementsOf(task.entryIds());
    assertThat(textValues(taskReceipt.path("useRefs")))
        .containsExactlyInAnyOrderElementsOf(task.useRefs());
    assertThat(localTaskForUse(reference.manifest(), leftUse).recipe().path("rootRole").asText())
        .isEqualTo("PAGE_OPERATION");
    assertThat(localTaskForUse(reference.manifest(), rightUse).recipe().path("rootRole").asText())
        .isEqualTo("PAGE_OPERATION");

    verifyReferenceAuthority(
        reference.manifest(), task.taskRef(), savedMap, reference.prerequisites(), false);

    ObjectNode wrongPairKey = savedMap.deepCopy();
    ObjectNode wrongPairEndpoints = (ObjectNode) wrongPairKey.path("useFirstEndpointCatalog");
    JsonNode originalPairEndpoints = wrongPairEndpoints.remove(pairKey);
    wrongPairEndpoints.set(pairKey + "-altered", originalPairEndpoints);
    verifyReferenceAuthority(
        reference.manifest(), task.taskRef(), wrongPairKey, reference.prerequisites(), true);

    ObjectNode wrongUse = savedMap.deepCopy();
    ((ObjectNode) wrongUse.path("useFirstEndpointCatalog").path(pairKey))
        .put("leftUse", "unissued-left-use");
    verifyReferenceAuthority(
        reference.manifest(), task.taskRef(), wrongUse, reference.prerequisites(), true);

    ObjectNode missingTaskIdentity = savedMap.deepCopy();
    ((ObjectNode) missingTaskIdentity.path("useFirstEndpointCatalog").path(pairKey))
        .remove("leftTask");
    verifyReferenceAuthority(
        reference.manifest(), task.taskRef(), missingTaskIdentity, reference.prerequisites(), true);

    UseTaskManifest missingLocalRole = manifestWithoutLocalRole(reference, leftUse);
    verifyReferenceAuthority(
        missingLocalRole, task.taskRef(), savedMap, reference.prerequisites(), true);

    List<OntologyUsePrerequisites.Snapshot> incompleteSnapshots =
        new ArrayList<>(reference.prerequisites().snapshots());
    assertThat(incompleteSnapshots).hasSizeGreaterThan(1);
    incompleteSnapshots.remove(0);
    verifyReferenceAuthority(
        reference.manifest(),
        task.taskRef(),
        savedMap,
        OntologyUsePrerequisites.of(incompleteSnapshots),
        true);
  }

  static ObjectNode sourceResponse(PreparedOntologyUseRequest prepared) {
    ObjectNode legacy = OntologyUseP06Fixture.validResponse(prepared);
    ObjectNode input = prepared.packet().input();
    ObjectNode result = legacy.deepCopy();
    result.set("typeCorrespondences", JSON.objectNode());
    ObjectNode comparisons = JSON.objectNode();
    ObjectNode detailsByKey = JSON.objectNode();

    input.path("fixedComparisons")
        .fields()
        .forEachRemaining(
            entry -> {
              String comparisonKey = entry.getKey();
              ObjectNode scene = (ObjectNode) entry.getValue();
              ObjectNode legacyComparison =
                  (ObjectNode) legacy.path("comparisons").path(comparisonKey);
              List<String> candidateKeys = textValues(scene.path("candidateDefinitions"));
              List<String> currentKeys = textValues(scene.path("currentDefinitions"));
              ObjectNode comparison = JSON.objectNode();
              ObjectNode sourceMatches = comparison.putObject("sourceMatches");
              for (int index = 0; index < candidateKeys.size(); index++) {
                sourceMatches.set(
                    candidateKeys.get(index),
                    sourceMatch(prepared, index < 2 ? "YES" : "UNRESOLVED"));
                putIfAbsent(
                    detailsByKey,
                    candidateKeys.get(index),
                    details(JSON.objectNode(), prepared, false));
              }
              for (String currentKey : currentKeys) {
                putIfAbsent(detailsByKey, currentKey, details(JSON.objectNode(), prepared, false));
              }
              ArrayNode bindings = comparison.putArray("bindings");
              int bindingCount = Math.min(2, Math.min(candidateKeys.size(), currentKeys.size()));
              if (bindingCount == 0) {
                throw new IllegalStateException(
                    "P06 fixture requires at least one positional source/current definition pair for "
                        + comparisonKey);
              }
              for (int index = 0; index < bindingCount; index++) {
                ObjectNode binding = bindings.addObject();
                String sourceKey = candidateKeys.get(index);
                String currentKey = currentKeys.get(index);
                binding.put("sourceEntityKey", sourceKey).put("currentEntityKey", currentKey);
                binding.set(
                    "relation",
                    relation(
                        prepared,
                        input.path("entityCatalog").path(sourceKey),
                        input.path("entityCatalog").path(currentKey),
                        index));
                ObjectNode oldComparison = legacyComparison;
                ObjectNode reference = (ObjectNode) oldComparison.path("reference").deepCopy();
                reference.put("holderSide", index == 0 ? "CURRENT" : "SOURCE");
                binding.set("reference", reference);
                binding.set("handoff", oldComparison.path("handoff").deepCopy());
                binding.putArray("sourceEffects").add(sourceEffect(prepared));
              }
              comparison.putArray("correctionRequests");
              comparisons.set(comparisonKey, comparison);
              putIfAbsent(
                  detailsByKey,
                  currentKeys.get(0),
                  details(
                      legacyComparison.path("currentDetails"),
                      prepared,
                      true));
            });
    String detailKey = firstField(detailsByKey);
    detailsByKey.set(
        detailKey,
        details(
            firstComparisonDetails(legacy),
            prepared,
            true));
    result.set("entityDetails", detailsByKey);
    result.set("comparisons", comparisons);
    return result;
  }

  static PreparedOntologyUseRequest prepareV3(
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    return new OntologyRequestFactory()
        .prepareScopedRelationUse(
            reference.manifest(),
            reference.task().taskRef(),
            reference.fixture().corpus(),
            reference.fixture().materials(),
            reference.prerequisites(),
            OntologyUseTaskPlannerTest.profile(),
            OntologyUseTestFixture.executionIdentity(),
            sha256("scoped-reference-v3-receipt"),
            sha256("scoped-reference-v3-final-refs"),
            OntologyUseKind.REFERENCE,
            REFERENCE_V3);
  }

  /** Builds the V3 counterpart of the existing neutral P03 response fixture. */
  static ObjectNode sourceResponseV3(PreparedOntologyUseRequest prepared) {
    ObjectNode raw = sourceResponse(prepared);
    String sourceRef = raw.findValue("sourceRef").asText();
    List<JsonNode> issuedUnits = referenceEvidenceUnits(prepared.packet().input());
    assertThat(issuedUnits)
        .as("R-v3 request has a bounded issued continuous source-unit menu")
        .isNotEmpty();
    JsonNode issuedUnit = null;
    if ("SOURCE_SELECTION"
        .equals(prepared.packet().task().recipe().path("kindVariant").asText())) {
      String selectionKey = prepared.packet().task().recipe().path("selectionKey").asText();
      List<JsonNode> selectedUnits =
          issuedUnits.stream()
              .filter(unit -> containsTextValue(unit.path("selectionRefs"), selectionKey))
              .toList();
      assertThat(selectedUnits)
          .as("SOURCE_SELECTION must cite a physical unit issued for this exact selection")
          .isNotEmpty();
      issuedUnit = selectedUnits.get(0);
      sourceRef = issuedUnit.path("sourceRef").asText();
    } else {
      for (JsonNode unit : issuedUnits) {
        if (sourceRef.equals(unit.path("sourceRef").asText())) {
          issuedUnit = unit;
          break;
        }
      }
    }
    assertThat(issuedUnit).isNotNull();
    assertThat(issuedUnit.path("unitKey").asText()).isNotBlank();
    assertThat(issuedUnit.path("sourceRef").asText()).isNotBlank();
    assertThat(issuedUnit.path("bodyRef").asText()).isNotBlank();
    assertThat(issuedUnit.path("projectedStartOffsetUtf16").isIntegralNumber()).isTrue();
    assertThat(issuedUnit.path("lengthUtf16").asInt(-1)).isPositive();
    assertThat(issuedUnit.findValue("text")).isNull();
    for (String privateField :
        List.of("path", "sha256", "sourceBasisKey", "sourceTaskRef", "sourceStartOffsetUtf16")) {
      assertThat(issuedUnit.findValue(privateField))
          .as("the model menu must not expose private physical source field %s", privateField)
          .isNull();
    }
    String unitKey = issuedUnit.path("unitKey").asText();

    ObjectNode input = prepared.packet().input();
    input.path("fixedComparisons")
        .fields()
        .forEachRemaining(
            comparison -> {
              for (JsonNode value : raw.path("comparisons").path(comparison.getKey()).path("bindings")) {
                ObjectNode binding = (ObjectNode) value;
                ObjectNode relation = (ObjectNode) binding.path("relation");
                JsonNode first = input.path("entityCatalog").path(binding.path("sourceEntityKey").asText());
                JsonNode second = input.path("entityCatalog").path(binding.path("currentEntityKey").asText());
                boolean firstToSecond = relation.path("fromEntityRef").equals(first);
                boolean secondToFirst =
                    relation.path("fromEntityRef").equals(second)
                        && relation.path("toEntityRef").equals(first);
                if (!firstToSecond && !secondToFirst) {
                  throw new AssertionError("neutral relation endpoints do not match their scene aliases");
                }
                relation.put("direction", firstToSecond ? "FIRST_TO_SECOND" : "SECOND_TO_FIRST");
                relation.remove(List.of("fromEntityRef", "toEntityRef"));
              }
            });
    replaceQuotedEvidence(raw, unitKey);
    return raw;
  }

  @Test
  void r3AuthorityReissuesSameSideAliasesAndCorroborationFromActualPrerequisites()
      throws Exception {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    PreparedOntologyUseRequest prepared = prepareCorroboratingV3(reference);
    assertThat(prepared.request().taskKind()).isEqualTo(OntologyUseKind.REFERENCE.name());
    assertThat(prepared.request().outputJsonSchema().size()).isPositive();
    assertThat(prepared.packet().sourceMap().path("referencePriorCorroboration").path("schemaVersion").asText())
        .isEqualTo("ontology-reference-prior-corroboration-v1");

    ObjectNode raw = sourceResponseV3(prepared);
    OntologyUseResponse response = parseV3(prepared, raw);
    OntologyUseValidationReport report = validateV3(prepared, response);
    assertThat(report.structureValid()).isTrue();
    assertThat(response.toJson()).isEqualTo(raw);

    ObjectNode issuedMap = prepared.packet().sourceMap().deepCopy();
    verifyReferenceAuthority(
        reference.manifest(), prepared.packet().task().taskRef(), issuedMap,
        reference.prerequisites(), false);

    String comparisonKey = firstField(prepared.packet().input().path("fixedComparisons"));
    ObjectNode inputScene =
        (ObjectNode) prepared.packet().input().path("fixedComparisons").path(comparisonKey);
    ObjectNode rawScene = (ObjectNode) raw.path("comparisons").path(comparisonKey);
    List<String> currentAliases = textValues(inputScene.path("currentDefinitions"));
    JsonNode bindings = rawScene.path("bindings");
    int bindingIndex = -1;
    String selectedAlias = null;
    for (int index = 0; index < bindings.size(); index++) {
      String candidateAlias = bindings.path(index).path("currentEntityKey").asText();
      if (currentAliases.contains(candidateAlias)) {
        bindingIndex = index;
        selectedAlias = candidateAlias;
        break;
      }
    }
    assertThat(bindingIndex)
        .as("the actual neutral raw selects an alias on the scene's current side")
        .isGreaterThanOrEqualTo(0);
    String actualSelectedAlias = selectedAlias;
    String siblingAlias =
        currentAliases.stream()
            .filter(alias -> !alias.equals(actualSelectedAlias))
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("the concrete current side must contain a second issued alias"));
    JsonNode originalCatalog = issuedMap.path("useFirstEntityCatalog");
    OntologyRecordRef selectedRef = typedRef(originalCatalog.path(actualSelectedAlias));
    OntologyRecordRef siblingRef = typedRef(originalCatalog.path(siblingAlias));
    String currentTask = inputScene.path("currentTask").asText();
    assertThat(selectedRef.taskRef()).isEqualTo(currentTask);
    assertThat(siblingRef.taskRef()).isEqualTo(currentTask);
    assertThat(selectedRef.category()).isEqualTo("entities");
    assertThat(siblingRef.category()).isEqualTo("entities");
    assertThat(selectedRef).isNotEqualTo(siblingRef);

    String relationPath =
        "/comparisons/"
            + pointerToken(comparisonKey)
            + "/bindings/"
            + bindingIndex
            + "/relation";
    String direction = raw.at(relationPath).path("direction").asText();
    String selectedEndpoint =
        "FIRST_TO_SECOND".equals(direction) ? "toEntityRef" : "fromEntityRef";
    Object originalResolution = resolveReferenceV3(response, issuedMap);
    assertThat(
            referenceResolutionEndpoint(originalResolution, selectedEndpoint, relationPath))
        .isEqualTo(selectedRef);

    ObjectNode swappedMap = issuedMap.deepCopy();
    ObjectNode swappedEntityCatalog =
        (ObjectNode) swappedMap.path("useFirstEntityCatalog");
    JsonNode originalSelected = swappedEntityCatalog.path(actualSelectedAlias).deepCopy();
    JsonNode originalSibling = swappedEntityCatalog.path(siblingAlias).deepCopy();
    swappedEntityCatalog.set(actualSelectedAlias, originalSibling);
    swappedEntityCatalog.set(siblingAlias, originalSelected);
    ObjectNode sideCatalogs = (ObjectNode) swappedMap.path("useFirstEndpointCatalog");
    for (String endpointSceneKey : fieldNames(sideCatalogs)) {
      ObjectNode endpointScene = (ObjectNode) sideCatalogs.path(endpointSceneKey);
      for (String side : List.of("candidateDefinitions", "currentDefinitions")) {
        ObjectNode sideCatalog = (ObjectNode) endpointScene.path(side);
        if (sideCatalog.has(actualSelectedAlias)) {
          sideCatalog.set(
              actualSelectedAlias, swappedEntityCatalog.path(actualSelectedAlias).deepCopy());
        }
        if (sideCatalog.has(siblingAlias)) {
          sideCatalog.set(siblingAlias, swappedEntityCatalog.path(siblingAlias).deepCopy());
        }
      }
    }

    assertThat(swappedEntityCatalog.size()).isEqualTo(originalCatalog.size());
    assertThat(
            swappedMap
                .path("useFirstEndpointCatalog")
                .path(comparisonKey)
                .path("currentTask")
                .asText())
        .isEqualTo(currentTask);
    assertThat(swappedMap.path("referencePriorCorroboration"))
        .isEqualTo(issuedMap.path("referencePriorCorroboration"));
    assertThat(raw).isEqualTo(response.toJson());
    assertThat(prepared.schema().path("$id").asText()).isEqualTo(REFERENCE_V3);
    Object forgedResolution = resolveReferenceV3(response, swappedMap);
    OntologyRecordRef forgedEndpoint =
        (OntologyRecordRef)
            referenceResolutionEndpoint(forgedResolution, selectedEndpoint, relationPath);
    assertThat(forgedEndpoint)
        .as("the same issued raw alias now resolves to the other real entity on the same LOCAL side")
        .isEqualTo(siblingRef)
        .isNotEqualTo(selectedRef);
    assertThat(referenceResolutionJson(forgedResolution).path("sourceMapSha256").asText())
        .isNotEqualTo(
            referenceResolutionJson(originalResolution).path("sourceMapSha256").asText());
    verifyReferenceAuthority(
        reference.manifest(), prepared.packet().task().taskRef(), swappedMap,
        reference.prerequisites(), true);

    ObjectNode swappedSnapshotIdentity = issuedMap.deepCopy();
    ArrayNode snapshotIdentities =
        (ArrayNode)
            swappedSnapshotIdentity
                .path("referencePriorCorroboration")
                .path("snapshotIdentities");
    assertThat(snapshotIdentities).isNotEmpty();
    ObjectNode firstIdentity = (ObjectNode) snapshotIdentities.path(0);
    String oldFingerprint = firstIdentity.path("responseFingerprint").asText();
    firstIdentity.put(
        "responseFingerprint",
        (oldFingerprint.startsWith("0") ? "1" : "0") + oldFingerprint.substring(1));
    verifyReferenceAuthority(
        reference.manifest(), prepared.packet().task().taskRef(), swappedSnapshotIdentity,
        reference.prerequisites(), true);

    OntologyUsePrerequisites.Snapshot localSnapshot = reference.prerequisites().snapshots().get(0);
    OntologyRecordRef alreadyValidEntity =
        localSnapshot.validReferences().stream()
            .filter(value -> "entities".equals(value.category()))
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("actual LOCAL fixture must have a valid entity record"));
    ObjectNode forgedEligibility = issuedMap.deepCopy();
    ArrayNode eligibleRecords =
        (ArrayNode)
            forgedEligibility
                .path("referencePriorCorroboration")
                .path("eligibleRecords");
    ObjectNode forgedEligibleRecord = eligibleRecords.addObject();
    forgedEligibleRecord.set("ref", alreadyValidEntity.toJson());
    forgedEligibleRecord.put(
        "responseFingerprint",
        OntologyUseJobOutcome.sha(localSnapshot.response().canonicalJson().copyToByteArray()));
    forgedEligibleRecord.put(
        "diagnosticsSha256",
        OntologyUseJobOutcome.sha(
            new CanonicalJsonCodec()
                .encodeCanonical(localSnapshot.diagnostics())
                .copyToByteArray()));
    forgedEligibleRecord.set(
        "blockingDiagnostics", JsonNodeFactory.instance.arrayNode());
    verifyReferenceAuthority(
        reference.manifest(), prepared.packet().task().taskRef(), forgedEligibility,
        reference.prerequisites(), true);
  }

  private static PreparedOntologyUseRequest prepareCorroboratingV3(
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    return prepareCorroboratingV3(reference, CORROBORATION_V1);
  }

  private static PreparedOntologyUseRequest prepareCorroboratingV3(
      OntologyScopedRelationRequestTest.ReferenceCase reference, String modelProtocol) {
    return prepareCorroboratingV3(
        reference, modelProtocol, OntologyUseTestFixture.executionIdentity());
  }

  private static PreparedOntologyUseRequest prepareCorroboratingV3(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      String modelProtocol,
      ObjectNode executionIdentity) {
    return new OntologyRequestFactory()
        .prepareScopedRelationUse(
            reference.manifest(),
            reference.task().taskRef(),
            reference.fixture().corpus(),
            reference.fixture().materials(),
            reference.prerequisites(),
            OntologyUseTaskPlannerTest.profile(),
            executionIdentity,
            sha256("r3-authority-scope-receipt"),
            sha256("r3-authority-final-task-refs"),
            OntologyUseKind.REFERENCE,
            modelProtocol);
  }

  private static ObjectNode validCapturedExecutionIdentity() {
    ObjectNode runtime =
        JSON.objectNode()
            .put("upstreamProvider", "fixture")
            .put("model", "fixture-model")
            .put("reasoningEffort", "xhigh")
            .put("sandbox", "fixture");
    ObjectNode identity =
        JSON.objectNode()
            .put("providerBindingKey", "snapshot-roundtrip-provider")
            .put("quotaScope", "snapshot-roundtrip-quota");
    identity.set("runtimeIdentity", runtime);
    identity.put("launcherSha256", "d".repeat(64));
    identity.putNull("serviceTier");
    return identity;
  }

  private static OntologyScopedRelationRequestTest.ReferenceCase
      sourceSelectionWithNestedMissingCondition() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    String ownerUse = reference.task().recipe().path("currentOwnerUseRefs").path(0).asText();
    UseTaskManifest.Task owner = localTaskForUse(reference.manifest(), ownerUse);
    OntologyUsePrerequisites.Snapshot original =
        reference.prerequisites().snapshots().stream()
            .filter(snapshot -> owner.taskRef().equals(snapshot.taskRef()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("selected source owner snapshot is missing"));
    PreparedOntologyUseRequest localPrepared =
        new OntologyRequestFactory()
            .prepareUse(
                reference.manifest(),
                owner.taskRef(),
                reference.fixture().corpus(),
                reference.fixture().materials(),
                OntologyUsePrerequisites.none(),
                OntologyUseTaskPlannerTest.profile(),
                OntologyUseTestFixture.executionIdentity());
    ObjectNode localRaw = original.response().toJson();
    String selectionKey = reference.task().recipe().path("selectionKey").asText();
    ObjectNode observation =
        (ObjectNode) localRaw.path("sourceObservations").path(selectionKey);
    assertThat(observation.isObject()).isTrue();
    JsonNode oldEvidence = observation.path("evidence").path(0);
    assertThat(oldEvidence.path("sourceRef").asText()).isNotBlank();
    String sourceRef = oldEvidence.path("sourceRef").asText();
    ObjectNode fieldPath = JSON.objectNode();
    fieldPath
        .putObject("context")
        .put("sourceRef", sourceRef)
        .put("scopeExpression", "neutral fixture selection");
    fieldPath.put("expression", "neutral.selectedField");
    ObjectNode fillback = observation.withArray("fillbacks").addObject();
    fillback
        .putObject("selectedField")
        .put("state", "KNOWN")
        .set("value", fieldPath.deepCopy());
    ((ObjectNode) fillback.path("selectedField")).putNull("reason");
    fillback.set("targetField", fieldPath.deepCopy());
    fillback.put("purpose", "neutral source observation fillback");
    ObjectNode guard = fillback.putObject("guard");
    guard.put("state", "CONDITIONAL");
    guard.putNull("reason");
    guard
        .putArray("conditions")
        .addObject()
        .put("expression", "neutral conditional expression")
        .put("meaning", "neutral conditional meaning")
        .putArray("evidence");
    fillback.putArray("evidence").add(oldEvidence.deepCopy());

    OntologyUseResponse parsedLocal =
        OntologyUseResponse.parse(bytes(localRaw), localPrepared.schema());
    OntologyUseValidationReport localReport = validate(localPrepared, parsedLocal);
    OntologyRecordRef observationRef =
        new OntologyRecordRef(
            owner.taskRef(),
            "sourceObservations",
            "/sourceObservations/" + pointerToken(selectionKey));
    String exactTarget =
        "/sourceObservations/"
            + pointerToken(selectionKey)
            + "/fillbacks/0/guard/conditions/0/evidence";
    assertThat(localReport.issues())
        .anySatisfy(
            issue ->
                assertThat(issue.code()).isEqualTo("ONTOLOGY_CONDITION_EVIDENCE_REQUIRED"));
    assertThat(localReport.issues())
        .anySatisfy(issue -> assertThat(issue.targetRef()).isEqualTo(exactTarget));
    assertThat(localReport.toJson().path("isolatedRecords"))
        .anySatisfy(value -> assertThat(value).isEqualTo(observationRef.toJson()));
    assertThat(localReport.validReferences()).doesNotContain(observationRef);
    OntologyUsePrerequisites.Snapshot brokenSnapshot = localReport.snapshot().orElseThrow();

    List<OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : reference.prerequisites().snapshots()) {
      snapshots.add(
          owner.taskRef().equals(snapshot.taskRef()) ? brokenSnapshot : snapshot);
    }
    return new OntologyScopedRelationRequestTest.ReferenceCase(
        reference.fixture(),
        reference.manifest(),
        reference.task(),
        OntologyUsePrerequisites.of(snapshots));
  }

  private static OntologyRecordRef selectedObservation(
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    String ownerUse = reference.task().recipe().path("currentOwnerUseRefs").path(0).asText();
    UseTaskManifest.Task owner = localTaskForUse(reference.manifest(), ownerUse);
    return new OntologyRecordRef(
        owner.taskRef(),
        "sourceObservations",
        "/sourceObservations/"
            + pointerToken(reference.task().recipe().path("selectionKey").asText()));
  }

  private static String selectedObservationSelectionKey(
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    return reference.task().recipe().path("selectionKey").asText();
  }

  private static List<OntologyRecordRef> eligibleRecords(
      PreparedOntologyUseRequest prepared) {
    List<OntologyRecordRef> result = new ArrayList<>();
    for (JsonNode row :
        prepared.packet().sourceMap().path("referencePriorCorroboration").path("eligibleRecords")) {
      JsonNode ref = row.path("ref");
      result.add(
          new OntologyRecordRef(
              ref.path("taskRef").asText(),
              ref.path("category").asText(),
              ref.path("path").asText()));
    }
    return result;
  }

  private static ImmutableBytes canonical(JsonNode value) {
    return new CanonicalJsonCodec().encodeCanonical(value);
  }

  static List<JsonNode> referenceEvidenceUnits(ObjectNode input) {
    List<JsonNode> result = new ArrayList<>();
    JsonNode global = input.path("referenceEvidenceUnits");
    if (global.isArray()) {
      global.forEach(result::add);
      return List.copyOf(result);
    }
    for (JsonNode body : input.path("bodyStore")) {
      JsonNode bodyUnits = body.path("referenceEvidenceUnits");
      if (bodyUnits.isArray()) bodyUnits.forEach(result::add);
    }
    return List.copyOf(result);
  }

  private static boolean containsTextValue(JsonNode values, String expected) {
    if (!values.isArray()) return false;
    for (JsonNode value : values) {
      if (value.isTextual() && expected.equals(value.asText())) return true;
    }
    return false;
  }

  private static JsonNode firstReferenceEvidenceUnit(ObjectNode input) {
    return referenceEvidenceUnits(input).stream()
        .findFirst()
        .orElseThrow(() -> new AssertionError("prepared R3 input has no issued reference unit"));
  }

  private static JsonNode firstBodyWithReferenceEvidence(ObjectNode input) {
    for (JsonNode body : input.path("bodyStore")) {
      if (body.path("referenceEvidenceUnits").isArray()
          && !body.path("referenceEvidenceUnits").isEmpty()) return body;
    }
    throw new AssertionError("prepared input has no body-scoped reference units");
  }

  private static ObjectNode firstBodyWithReferenceEvidenceObject(ObjectNode input) {
    return (ObjectNode) firstBodyWithReferenceEvidence(input);
  }

  private static JsonNode secondBodyWithDifferentRef(ObjectNode input, JsonNode firstBody) {
    String firstRef = firstBody.path("bodyRef").asText();
    for (JsonNode body : input.path("bodyStore")) {
      if (!firstRef.equals(body.path("bodyRef").asText())) return body;
    }
    throw new AssertionError("body-scoped menu fixture needs a second distinct body");
  }

  private static void assertCorruptedV4MenuIsRejected(
      PreparedOntologyUseRequest original, ObjectNode input, String mutation) {
    JsonNode schema;
    try {
      schema =
          OntologyUseWireContract.schemaFor(
              OntologyUseKind.REFERENCE, original.packet().task().taskRef(), input);
    } catch (IllegalArgumentException invalidMenu) {
      return;
    }
    PreparedUse packet =
        new PreparedUse(
            original.packet().task(),
            input,
            original.packet().sourceMap(),
            original.packet().organizationReceipt());
    org.sourceanalysis.app.adapter.provider.StructuredModelRequest request =
        new org.sourceanalysis.app.adapter.provider.StructuredModelRequest(
            original.request().taskId(),
            original.request().taskKind(),
            original.request().systemInstructions(),
            canonical(input),
            canonical(schema),
            original.request().maxOutputBytes());
    PreparedOntologyUseRequest mutated =
        new PreparedOntologyUseRequest(
            packet,
            request,
            original.fingerprint(),
            schema,
            original.measurements(),
            original.executionIdentity());
    ObjectNode raw = sourceSelectionV3Response(mutated);
    String comparisonKey = firstField(input.path("fixedComparisons"));
    String bindingBase = "/comparisons/" + pointerToken(comparisonKey) + "/bindings/0";
    OntologyRecordRef relation = record(mutated, "relations", bindingBase + "/relation");
    OntologyRecordRef handoff = record(mutated, "handoff", bindingBase + "/handoff");
    boolean rejected = false;
    try {
      OntologyUseValidationReport report =
          validate(mutated, OntologyUseResponse.parse(bytes(raw), schema));
      rejected =
          !report.validReferences().contains(relation)
              && !report.validReferences().contains(handoff);
    } catch (IllegalArgumentException invalidResponse) {
      rejected = true;
    }
    assertThat(rejected)
        .as("v4 validator rejects %s even when the response reuses a valid unitKey", mutation)
        .isTrue();
  }

  private static ObjectNode sourceSelectionV3Response(PreparedOntologyUseRequest prepared) {
    ObjectNode raw = sourceResponseV3(prepared);
    String selectionKey = prepared.packet().task().recipe().path("selectionKey").asText();
    String comparisonKey = firstField(raw.path("comparisons"));
    ObjectNode comparison = (ObjectNode) raw.path("comparisons").path(comparisonKey);
    for (JsonNode bindingNode : comparison.path("bindings")) {
      String sourceAlias = bindingNode.path("sourceEntityKey").asText();
      String currentAlias = bindingNode.path("currentEntityKey").asText();
      JsonNode physicalUnit =
          comparison.path("sourceMatches").path(sourceAlias).path("evidence").path(0);
      assertThat(physicalUnit.path("unitKey").asText())
          .as("source selection corroboration uses the issued physical code unit")
          .isNotBlank();
      JsonNode issuedUnit =
          referenceEvidenceUnits(prepared.packet().input()).stream()
              .filter(unit -> unit.path("unitKey").asText().equals(physicalUnit.path("unitKey").asText()))
              .findFirst()
              .orElseThrow(() -> new AssertionError("R3 response references an unissued unit"));
      assertThat(textValues(issuedUnit.path("selectionRefs")))
          .as("the source match unit is scoped to this exact selection")
          .contains(selectionKey);
      for (String alias : List.of(sourceAlias, currentAlias)) {
        ObjectNode check = (ObjectNode) raw.path("entityChecks").path(alias);
        check.put("state", "CONFIRMED");
        check.withArray("evidence").removeAll().add(physicalUnit.deepCopy());
      }
    }
    return raw;
  }

  private static void assertNestedObservationRemainsInvalid(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      OntologyRecordRef selectedObservation) {
    OntologyUsePrerequisites.Snapshot snapshot =
        reference.prerequisites().snapshots().stream()
            .filter(value -> selectedObservation.taskRef().equals(value.taskRef()))
            .findFirst()
            .orElseThrow();
    assertThat(snapshot.validReferences()).doesNotContain(selectedObservation);
    assertThat(snapshot.diagnostics().path("isolatedRecords"))
        .anySatisfy(value -> assertThat(value).isEqualTo(selectedObservation.toJson()));
    assertThat(snapshot.diagnostics().path("diagnostics"))
        .anySatisfy(
            issue ->
                assertThat(issue.path("targetRef").asText())
                    .isEqualTo(
                        selectedObservation.path()
                            + "/fillbacks/0/guard/conditions/0/evidence"));
  }

  private static void assertV2DoesNotCorroborateUnexpectedDiagnostic(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      OntologyRecordRef selectedObservation,
      String code,
      String targetRef) {
    OntologyUsePrerequisites.Snapshot original =
        reference.prerequisites().snapshots().stream()
            .filter(value -> selectedObservation.taskRef().equals(value.taskRef()))
            .findFirst()
            .orElseThrow();
    ObjectNode diagnostics = original.diagnostics();
    boolean changed = false;
    for (JsonNode node : diagnostics.path("diagnostics")) {
      if (!"ONTOLOGY_CONDITION_EVIDENCE_REQUIRED".equals(node.path("code").asText())
          || !(node instanceof ObjectNode issue)
          || !selectedObservation
              .path()
              .concat("/fillbacks/0/guard/conditions/0/evidence")
              .equals(issue.path("targetRef").asText())) continue;
      if (targetRef != null) issue.put("targetRef", targetRef);
      else issue.put("code", code);
      changed = true;
    }
    assertThat(changed).isTrue();
    OntologyUsePrerequisites.Snapshot changedSnapshot =
        new OntologyUsePrerequisites.Snapshot(
            original.taskRef(),
            original.kind(),
            original.response(),
            diagnostics,
            original.validReferences());
    List<OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : reference.prerequisites().snapshots()) {
      snapshots.add(
          selectedObservation.taskRef().equals(snapshot.taskRef()) ? changedSnapshot : snapshot);
    }
    OntologyScopedRelationRequestTest.ReferenceCase mutated =
        new OntologyScopedRelationRequestTest.ReferenceCase(
            reference.fixture(),
            reference.manifest(),
            reference.task(),
            OntologyUsePrerequisites.of(snapshots));
    PreparedOntologyUseRequest prepared = prepareCorroboratingV3(mutated, CORROBORATION_V2);
    assertThat(eligibleRecords(prepared)).doesNotContain(selectedObservation);
  }

  private static void verifyReferenceAuthority(
      UseTaskManifest manifest,
      String taskRef,
      ObjectNode sourceMap,
      OntologyUsePrerequisites prerequisites,
      boolean expectRejection)
      throws Exception {
    Method verifier;
    try {
      verifier =
          OntologyUseRequestAssembler.class.getMethod(
              "verifyReferenceAuthority",
              UseTaskManifest.class,
              String.class,
              ObjectNode.class,
              OntologyUsePrerequisites.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing R3 authority gate that reissues side aliases and corroboration from actual prerequisites",
          missing);
    }
    try {
      verifier.invoke(null, manifest, taskRef, sourceMap, prerequisites);
      if (expectRejection) {
        throw new AssertionError(
            "R3 authority gate accepted a self-consistent but unauthorized source map");
      }
    } catch (InvocationTargetException rejected) {
      if (!expectRejection) {
        throw new AssertionError(
            "R3 authority gate rejected the source map issued from actual prerequisites",
            rejected.getCause());
      }
      assertThat(rejected.getCause()).isInstanceOf(RuntimeException.class);
    }
  }

  private static void verifyReferenceAuthorityWithProtocol(
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      PreparedOntologyUseRequest prepared,
      String expectedProtocol)
      throws Exception {
    Method verifier;
    try {
      verifier =
          OntologyUseRequestAssembler.class.getMethod(
              "verifyReferenceAuthority",
              UseTaskManifest.class,
              String.class,
              ObjectNode.class,
              OntologyUsePrerequisites.class,
              String.class,
              ObjectNode.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing protocol-bound R3 authority gate for frozen protocol and actual input", missing);
    }
    try {
      verifier.invoke(
          null,
          reference.manifest(),
          reference.task().taskRef(),
          prepared.packet().sourceMap(),
          reference.prerequisites(),
          expectedProtocol,
          prepared.packet().input());
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("protocol-bound R3 authority gate failed", cause);
    }
  }

  private static void verifyReferenceEvidenceMenu(ObjectNode input, ObjectNode sourceMap)
      throws Exception {
    Method verifier;
    try {
      verifier =
          OntologyUseRequestAssembler.class.getMethod(
              "verifyReferenceEvidenceMenu", ObjectNode.class, ObjectNode.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing source-map-bound validator for the complete reference evidence menu", missing);
    }
    try {
      verifier.invoke(null, input, sourceMap);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("reference evidence menu verification failed", cause);
    }
  }

  private static List<String> fieldNames(JsonNode object) {
    List<String> names = new ArrayList<>();
    object.fieldNames().forEachRemaining(names::add);
    return names;
  }

  private static UseTaskManifest.Task localTaskForUse(UseTaskManifest manifest, String useRef) {
    List<UseTaskManifest.Task> matches =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .filter(task -> useRef.equals(task.recipe().path("currentUseRef").asText()))
            .toList();
    assertThat(matches).as("exact LOCAL task for use %s", useRef).hasSize(1);
    return matches.get(0);
  }

  private static UseTaskManifest manifestWithoutLocalRole(
      OntologyScopedRelationRequestTest.ReferenceCase reference, String useRef) {
    UseTaskManifest manifest = reference.manifest();
    UseTaskManifest.Task referenceTask = manifest.task(reference.task().taskRef());
    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    List<String> dependencyRefs = new ArrayList<>();
    boolean removedRole = false;
    for (String dependencyRef : referenceTask.dependencyTaskRefs()) {
      UseTaskManifest.Task local = manifest.task(dependencyRef);
      assertThat(local.kind()).isEqualTo(OntologyUseKind.LOCAL);
      assertThat(local.dependencyTaskRefs()).as("frozen LOCAL prerequisite has no upstream task").isEmpty();
      if (useRef.equals(local.recipe().path("currentUseRef").asText())) {
        ObjectNode recipe = local.recipe();
        assertThat(recipe.path("rootRole").asText()).isEqualTo("PAGE_OPERATION");
        recipe.remove("rootRole");
        String changedRef =
            UseTaskManifest.taskRefFor(
                manifest.sourceKey(),
                local.kind(),
                local.entryIds(),
                local.useRefs(),
                recipe);
        local =
            new UseTaskManifest.Task(
                changedRef,
                local.kind(),
                local.entryIds(),
                local.useRefs(),
                local.dependencyTaskRefs(),
                recipe);
        removedRole = true;
      }
      tasks.add(local);
      dependencyRefs.add(local.taskRef());
    }
    assertThat(removedRole).isTrue();
    tasks.add(
        new UseTaskManifest.Task(
            referenceTask.taskRef(),
            referenceTask.kind(),
            referenceTask.entryIds(),
            referenceTask.useRefs(),
            dependencyRefs,
            referenceTask.recipe()));
    return new UseTaskManifest(
        manifest.sourceKey(),
        manifest.materialFingerprint(),
        manifest.oldManifestFingerprint(),
        tasks,
        java.util.Map.of(),
        java.util.Map.of());
  }

  static OntologyUseResponse parseV3(
      PreparedOntologyUseRequest prepared, ObjectNode raw) {
    return OntologyUseResponse.parse(bytes(raw), prepared.schema());
  }

  static OntologyUseValidationReport validateV3(
      PreparedOntologyUseRequest prepared, OntologyUseResponse response) {
    return new OntologyResultValidator().validate(prepared, response.canonicalJson());
  }

  static Object resolveReferenceV3(
      OntologyUseResponse response, ObjectNode verifiedSourceMap) throws Exception {
    Method resolver;
    try {
      resolver =
          OntologyUseResponse.class.getMethod(
              "resolveReferenceV3", OntologyUseResponse.class, ObjectNode.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing narrow R-v3 typed endpoint and source-unit resolver", missing);
    }
    try {
      return resolver.invoke(null, response, verifiedSourceMap);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("R-v3 reference resolver failed", cause);
    }
  }

  static Object referenceResolutionEndpoint(
      Object resolution, String accessor, String relationPath) throws Exception {
    Method method = resolution.getClass().getMethod(accessor, String.class);
    method.setAccessible(true);
    return method.invoke(resolution, relationPath);
  }

  private static JsonNode referenceResolutionJson(Object resolution) throws Exception {
    Method method = resolution.getClass().getMethod("toJson");
    method.setAccessible(true);
    return (JsonNode) method.invoke(resolution);
  }

  static OntologyRecordRef typedRef(JsonNode ref) {
    return new OntologyRecordRef(
        ref.path("taskRef").asText(), ref.path("category").asText(), ref.path("path").asText());
  }

  private static void replaceQuotedEvidence(JsonNode value, String unitKey) {
    if (value instanceof ObjectNode object) {
      if (object.has("sourceRef") && object.has("quote")) {
        object.removeAll();
        object.put("unitKey", unitKey);
        return;
      }
      List<JsonNode> children = new ArrayList<>();
      object.elements().forEachRemaining(children::add);
      children.forEach(child -> replaceQuotedEvidence(child, unitKey));
    } else if (value instanceof ArrayNode array) {
      array.forEach(child -> replaceQuotedEvidence(child, unitKey));
    }
  }

  static ObjectNode generalNoLinkResponse(PreparedOntologyUseRequest prepared) {
    ObjectNode legacy = OntologyUseP06Fixture.validResponse(prepared);
    ObjectNode input = prepared.packet().input();
    ObjectNode result = legacy.deepCopy();
    result.set("typeCorrespondences", JSON.objectNode());
    ObjectNode links = JSON.objectNode();
    ObjectNode detailsByKey = JSON.objectNode();
    input.path("fixedLinkPairs")
        .fields()
        .forEachRemaining(
            entry -> {
              String pairKey = entry.getKey();
              ObjectNode pair = (ObjectNode) entry.getValue();
              ObjectNode legacyLink = (ObjectNode) legacy.path("linkResults").path(pairKey);
              ObjectNode link = JSON.objectNode();
              link.put("state", "NO_LINK");
              link.putArray("evidence").add(evidence(prepared));
              link.putArray("gaps").add("P06 fixture does not establish a page link");
              link.putArray("bindings");
              link.putArray("correctionRequests");
              links.set(pairKey, link);
              List<String> leftKeys = textValues(pair.path("leftDefinitions"));
              List<String> rightKeys = textValues(pair.path("rightDefinitions"));
              for (String key : leftKeys) {
                putIfAbsent(
                    detailsByKey,
                    key,
                    details(legacyLink.path("leftDetails"), prepared, key.equals(leftKeys.get(0))));
              }
              for (String key : rightKeys) {
                putIfAbsent(detailsByKey, key, details(legacyLink.path("rightDetails"), prepared, false));
              }
            });
    String detailKey = firstField(detailsByKey);
    String firstPairKey = firstField(input.path("fixedLinkPairs"));
    detailsByKey.set(
        detailKey,
        details(
            legacy.path("linkResults").path(firstPairKey).path("leftDetails"),
            prepared,
            true));
    result.set("entityDetails", detailsByKey);
    result.set("linkResults", links);
    return result;
  }

  /**
   * Fake Provider response for the configured CLI child, built only from its visible input.
   * This deliberately does not prove that a private source-map projection exists.
   */
  static ObjectNode generalNoLinkResponseFromVisibleInput(
      PreparedOntologyUseRequest prepared) {
    ObjectNode legacy = OntologyUseP06Fixture.validResponse(prepared);
    ObjectNode input = prepared.packet().input();
    String sourceRef = OntologyUseP06Fixture.firstSourceRef(prepared);
    String quote = OntologyUseP06Fixture.firstSourceBody(prepared);
    assertThat(sourceRef).as("visible-input GENERAL sourceRef").isNotBlank();
    assertThat(quote).as("visible-input GENERAL evidence quote").isNotEmpty();

    ObjectNode result = legacy.deepCopy();
    result.set("typeCorrespondences", JSON.objectNode());
    ObjectNode links = JSON.objectNode();
    ObjectNode detailsByKey = JSON.objectNode();
    ObjectNode emptyTemplate = JSON.objectNode();
    input
        .path("fixedLinkPairs")
        .fields()
        .forEachRemaining(
            entry -> {
              String pairKey = entry.getKey();
              ObjectNode pair = (ObjectNode) entry.getValue();
              ObjectNode link = JSON.objectNode();
              link.put("state", "NO_LINK");
              link.putArray("evidence").add(visibleInputEvidence(sourceRef, quote));
              link.putArray("gaps").add("P06 fixture does not establish a page link");
              link.putArray("bindings");
              link.putArray("correctionRequests");
              links.set(pairKey, link);

              for (String key : textValues(pair.path("leftDefinitions"))) {
                assertThat(input.path("entityCatalog").path(key).isObject())
                    .as("GENERAL left definition must be in the visible entityCatalog: %s", key)
                    .isTrue();
                putIfAbsent(detailsByKey, key, details(emptyTemplate, prepared, false));
              }
              for (String key : textValues(pair.path("rightDefinitions"))) {
                assertThat(input.path("entityCatalog").path(key).isObject())
                    .as("GENERAL right definition must be in the visible entityCatalog: %s", key)
                    .isTrue();
                putIfAbsent(detailsByKey, key, details(emptyTemplate, prepared, false));
              }
            });
    String detailKey = firstField(detailsByKey);
    detailsByKey.set(detailKey, details(emptyTemplate, prepared, false));
    result.set("entityDetails", detailsByKey);
    result.set("linkResults", links);
    return result;
  }

  static ObjectNode generalHasBindingResponseFromVisibleInput(
      PreparedOntologyUseRequest prepared) {
    ObjectNode response = generalNoLinkResponseFromVisibleInput(prepared);
    ObjectNode input = prepared.packet().input();
    String pairKey = firstField(input.path("fixedLinkPairs"));
    ObjectNode pair = (ObjectNode) input.path("fixedLinkPairs").path(pairKey);
    String leftKey = textValues(pair.path("leftDefinitions")).get(0);
    String rightKey = textValues(pair.path("rightDefinitions")).get(0);
    JsonNode left = input.path("entityCatalog").path(leftKey);
    JsonNode right = input.path("entityCatalog").path(rightKey);
    if (!left.isObject() || !right.isObject()) {
      throw new IllegalArgumentException(
          "test-only R2 GENERAL_LINK fixture lacks issued endpoint refs");
    }

    ObjectNode link = (ObjectNode) response.path("linkResults").path(pairKey);
    link.put("state", "HAS_BINDINGS");
    link.withArray("gaps").removeAll();
    ObjectNode binding = link.withArray("bindings").addObject();
    binding.put("leftEntityKey", leftKey).put("rightEntityKey", rightKey);
    binding.set(
        "relation",
        visibleInputRelation(
            left,
            right,
            link.path("evidence").path(0)));
    ObjectNode assessment = JSON.objectNode();
    assessment.put("mechanism", "P06 fixed page pair");
    assessment.put("state", "SUPPORTED");
    assessment.putArray("conditions");
    assessment.set("direction", knownValue("LEFT_TO_RIGHT"));
    assessment.putArray("evidence").add(link.path("evidence").path(0).deepCopy());
    assessment.putArray("gaps");
    binding.set("linkAssessment", assessment);
    return response;
  }

  private static ObjectNode visibleInputRelation(
      JsonNode left, JsonNode right, JsonNode visibleEvidence) {
    ObjectNode relation = JSON.objectNode();
    relation.put("nature", "BUSINESS_INTERPRETATION");
    relation.putArray("conditions");
    relation.putArray("evidence").add(visibleEvidence.deepCopy());
    relation.putArray("limitations").add("Test-only old R2 endpoint fixture.");
    relation
        .put("businessName", "Neutral test-only GENERAL_LINK relation")
        .put("meaning", "One test-only relation between two issued fixed endpoints.");
    relation.set("fromEntityRef", left.deepCopy());
    relation.set("toEntityRef", right.deepCopy());
    relation.put("relationKind", "REFERENCE");
    relation.set("carrier", unknownValue("Test fixture does not assert a carrier."));
    relation.put("mechanism", "Neutral configured test fixture.");
    relation.set("optional", unknownValue("Test fixture does not assert optionality."));
    ObjectNode cardinality = relation.putObject("cardinality");
    cardinality.set("from", multiplicity());
    cardinality.set("to", multiplicity());
    return relation;
  }

  private static ObjectNode visibleInputEvidence(String sourceRef, String quote) {
    return JSON.objectNode()
        .put("sourceRef", sourceRef)
        .put("quote", quote)
        .put("contextBefore", "")
        .put("contextAfter", "");
  }

  private static ObjectNode sourceMatch(PreparedOntologyUseRequest prepared, String state) {
    ObjectNode result =
        JSON.objectNode()
            .put("matchesSelectedSource", state)
            .put("reason", "P06 fixture source comparison");
    result.putArray("limitations");
    result.putArray("evidence").add(evidence(prepared));
    return result;
  }

  private static void putIfAbsent(ObjectNode object, String key, JsonNode value) {
    if (!object.has(key)) object.set(key, value);
  }

  private static ObjectNode details(
      JsonNode template, PreparedOntologyUseRequest prepared, boolean independent) {
    ObjectNode result = JSON.objectNode();
    result.putArray("identities");
    result.putArray("properties");
    result.putArray("actions");
    result.putArray("rules");
    result.putArray("processes");
    result.putArray("dimensions");
    if (template != null && template.path("identities").isArray() && !template.path("identities").isEmpty()) {
      ObjectNode identity = (ObjectNode) template.path("identities").path(0).deepCopy();
      identity.set("evidence", JSON.arrayNode().add(evidence(prepared)));
      result.withArray("identities").add(identity);
    }
    if (independent) result.withArray("properties").add(property(prepared));
    return result;
  }

  private static JsonNode firstComparisonDetails(ObjectNode legacy) {
    String key = firstField(legacy.path("comparisons"));
    return legacy.path("comparisons").path(key).path("currentDetails");
  }

  private static ObjectNode property(PreparedOntologyUseRequest prepared) {
    ObjectNode result = assertion(prepared);
    result.put("businessName", "P06 fixture independent property");
    result.put("meaning", "P06 fixture independent detail");
    result.set("field", fieldPath(prepared));
    result.set("dataType", knownValue("text"));
    result.put("propertyKind", "VALUE");
    result.putArray("valueDomain");
    result.set("default", unknownValue("P06 fixture default is not asserted"));
    result.putArray("readConditions");
    result.putArray("writeConditions");
    return result;
  }

  private static ObjectNode relation(
      PreparedOntologyUseRequest prepared,
      JsonNode from,
      JsonNode to,
      int index) {
    ObjectNode result = assertion(prepared);
    result.put("businessName", "P06 fixture relation " + index);
    result.put("meaning", "P06 fixture concrete endpoint relation");
    result.set("fromEntityRef", index == 0 ? from.deepCopy() : to.deepCopy());
    result.set("toEntityRef", index == 0 ? to.deepCopy() : from.deepCopy());
    result.put("relationKind", "REFERENCE");
    result.set("carrier", knownValue(fieldPath(prepared)));
    result.put("mechanism", "P06 fixture concrete relation");
    result.set("optional", unknownValue("P06 fixture optionality is not asserted"));
    ObjectNode cardinality = result.putObject("cardinality");
    cardinality.set("from", multiplicity());
    cardinality.set("to", multiplicity());
    return result;
  }

  private static ObjectNode multiplicity() {
    ObjectNode result = JSON.objectNode();
    result.set("minimum", knownValue(0));
    result.set("maximum", knownValue(JSON.objectNode().put("kind", "UNBOUNDED")));
    result.put("scope", "P06 fixture scope");
    return result;
  }

  private static ObjectNode sourceEffect(PreparedOntologyUseRequest prepared) {
    ObjectNode result = assertion(prepared);
    result.put("effectKind", "FIELD_UPDATE");
    result.put("meaning", "P06 fixture source effect");
    result.set(
        "fieldOrAction",
        JSON.objectNode().put("kind", "FIELD").set("binding", binding(prepared)));
    result.putArray("gaps");
    return result;
  }

  private static ObjectNode noLinkAssessment(PreparedOntologyUseRequest prepared) {
    ObjectNode result = JSON.objectNode();
    result.put("mechanism", "P06 fixed page pair");
    result.put("state", "NO_LINK");
    result.putArray("conditions");
    result.set("direction", notApplicableValue("NO_LINK has no direction"));
    result.putArray("evidence").add(evidence(prepared));
    result.putArray("gaps").add("P06 fixture does not establish a page link");
    return result;
  }

  private static ObjectNode assertion(PreparedOntologyUseRequest prepared) {
    ObjectNode result = JSON.objectNode();
    result.put("nature", "BUSINESS_INTERPRETATION");
    result.putArray("conditions");
    result.putArray("evidence").add(evidence(prepared));
    result.putArray("limitations").add("P06 fixture only");
    return result;
  }

  private static ObjectNode fieldPath(PreparedOntologyUseRequest prepared) {
    ObjectNode result = JSON.objectNode();
    ObjectNode context = JSON.objectNode();
    context
        .put("sourceRef", physicalEvidence(prepared).sourceRef())
        .put("scopeExpression", "P06 fixture scope");
    result.set("context", context);
    result.put("expression", "neutral.field");
    return result;
  }

  private static ObjectNode binding(PreparedOntologyUseRequest prepared) {
    ObjectNode result = JSON.objectNode();
    ObjectNode context = JSON.objectNode();
    context
        .put("sourceRef", physicalEvidence(prepared).sourceRef())
        .put("scopeExpression", "P06 fixture scope");
    result.set("context", context);
    result.put("kind", "LITERAL");
    result.put("expression", "0");
    return result;
  }

  private static ObjectNode evidence(PreparedOntologyUseRequest prepared) {
    PhysicalEvidence actual = physicalEvidence(prepared);
    return JSON.objectNode()
        .put("sourceRef", actual.sourceRef())
        .put("quote", actual.quote())
        .put("contextBefore", "")
        .put("contextAfter", "");
  }

  private static PhysicalEvidence physicalEvidence(PreparedOntologyUseRequest prepared) {
    ObjectNode input = prepared.packet().input();
    ObjectNode sourceMap = prepared.packet().sourceMap();
    String sourceRef = OntologyUseP06Fixture.firstSourceRef(prepared);
    String kindVariant = input.path("task").path("kindVariant").asText();
    JsonNode projectionSegments = sourceMap.path("projectionSegments");
    boolean hasProjectionSegments =
        projectionSegments.isArray() && !projectionSegments.isEmpty();
    if ("GENERAL_LINK".equals(kindVariant)) {
      assertThat(hasProjectionSegments)
          .as("GENERAL evidence must retain a nonempty physical projection mapping")
          .isTrue();
    }
    boolean hasNoProjectionMapping =
        projectionSegments.isMissingNode()
            || (projectionSegments.isArray() && projectionSegments.isEmpty());
    if (!hasProjectionSegments) {
      assertThat(hasNoProjectionMapping)
          .as("plain source evidence must not hide a malformed projection mapping")
          .isTrue();
      assertThat(kindVariant)
          .as("unprojected plain source evidence is limited to SOURCE_SELECTION")
          .isEqualTo("SOURCE_SELECTION");
      return new PhysicalEvidence(sourceRef, OntologyUseP06Fixture.firstSourceBody(prepared));
    }

    JsonNode sourceUnit = null;
    for (JsonNode candidate : input.path("sourceUnits")) {
      if (sourceRef.equals(candidate.path("unitRef").asText())) {
        sourceUnit = candidate;
        break;
      }
    }
    assertThat(sourceUnit).as("selected sourceRef must have a source unit").isNotNull();
    if (sourceUnit == null) {
      throw new AssertionError("selected sourceRef has no source unit: " + sourceRef);
    }
    String bodyRef = sourceUnit.path("bodyRef").asText();
    assertThat(bodyRef).as("selected source unit bodyRef").isNotBlank();

    JsonNode body = null;
    for (JsonNode candidate : input.path("bodyStore")) {
      if (bodyRef.equals(candidate.path("bodyRef").asText())) {
        body = candidate;
        break;
      }
    }
    assertThat(body).as("selected source body must be retained").isNotNull();
    if (body == null) {
      throw new AssertionError("selected source unit has no body: " + bodyRef);
    }
    String projectedText = body.path("text").asText();
    assertThat(projectedText).as("selected source body text").isNotEmpty();

    JsonNode locator = null;
    for (JsonNode candidate : sourceMap.path("sourceLocators")) {
      if (sourceRef.equals(candidate.path("unitRef").asText())) {
        locator = candidate;
        break;
      }
    }
    assertThat(locator).as("selected sourceRef must have a source locator").isNotNull();
    if (locator == null) {
      throw new AssertionError("selected sourceRef has no source locator: " + sourceRef);
    }
    String originalIdentity = locator.path("originalIdentity").asText();
    assertThat(originalIdentity).as("source locator original identity").isNotBlank();

    JsonNode origin = null;
    for (JsonNode candidate : sourceMap.path("bodyOrigins")) {
      if (bodyRef.equals(candidate.path("bodyRef").asText())
          && originalIdentity.equals(candidate.path("originalIdentity").asText())) {
        origin = candidate;
        break;
      }
    }
    assertThat(origin).as("selected body must have a matching source-map origin").isNotNull();
    if (origin == null) {
      throw new AssertionError("selected body has no source-map origin: " + bodyRef);
    }

    String originalText = null;
    for (JsonNode candidate : sourceMap.path("originalBodies")) {
      if (bodyRef.equals(candidate.path("bodyRef").asText())
          && candidate.path("text").isTextual()) {
        originalText = candidate.path("text").asText();
        break;
      }
    }
    assertThat(originalText).as("selected source has retained original text").isNotNull();
    if (originalText == null) {
      throw new AssertionError("selected source has no original text: " + bodyRef);
    }

    boolean sawSegment = false;
    for (JsonNode segment : sourceMap.path("projectionSegments")) {
      if (!bodyRef.equals(segment.path("bodyRef").asText())) continue;
      sawSegment = true;
      int projectedStart = segment.path("projectedStartOffsetUtf16").asInt(-1);
      int sourceStart = segment.path("sourceStartOffsetUtf16").asInt(-1);
      int length = segment.path("lengthUtf16").asInt(-1);
      if (projectedStart < 0 || sourceStart < 0 || length <= 0
          || projectedStart + length > projectedText.length()
          || sourceStart + length > originalText.length()) {
        continue;
      }
      if (locator.path("path").isTextual()
          && !locator.path("path").asText().equals(segment.path("path").asText())) {
        continue;
      }
      if (locator.path("sha256").isTextual()
          && !locator.path("sha256").asText().equals(segment.path("sha256").asText())) {
        continue;
      }
      assertThat(utf16Boundary(originalText, sourceStart))
          .as("source-map segment starts on a UTF-16 boundary")
          .isTrue();
      assertThat(utf16Boundary(originalText, sourceStart + length))
          .as("source-map segment ends on a UTF-16 boundary")
          .isTrue();
      String quote = originalText.substring(sourceStart, sourceStart + length);
      assertThat(quote).isNotEmpty();
      assertThat(projectedText.substring(projectedStart, projectedStart + length))
          .as("retained projection segment must equal its physical source slice")
          .isEqualTo(quote);
      return new PhysicalEvidence(sourceRef, quote);
    }

    assertThat(sawSegment).as("source-map segments for selected source body").isTrue();
    throw new AssertionError("selected source has no valid physical projection segment: " + bodyRef);
  }

  private static boolean utf16Boundary(String value, int offset) {
    return offset >= 0
        && offset <= value.length()
        && (offset == 0 || !Character.isHighSurrogate(value.charAt(offset - 1)))
        && (offset == value.length() || !Character.isLowSurrogate(value.charAt(offset)));
  }

  private static ObjectNode knownValue(Object value) {
    ObjectNode result = JSON.objectNode().put("state", "KNOWN").putNull("reason");
    if (value instanceof JsonNode node) result.set("value", node.deepCopy());
    else if (value instanceof Integer integer) result.put("value", integer);
    else result.put("value", String.valueOf(value));
    return result;
  }

  private static ObjectNode unknownValue(String reason) {
    return JSON.objectNode().put("state", "UNKNOWN").putNull("value").put("reason", reason);
  }

  private static ObjectNode notApplicableValue(String reason) {
    return JSON.objectNode().put("state", "NOT_APPLICABLE").putNull("value").put("reason", reason);
  }

  static OntologyUseResponse parseV2(
      PreparedOntologyUseRequest prepared, ObjectNode raw) {
    return OntologyUseResponse.parse(bytes(raw), prepared.schema());
  }

  static OntologyUseValidationReport validate(
      PreparedOntologyUseRequest prepared, OntologyUseResponse response) {
    return new OntologyResultValidator().validate(prepared, response.canonicalJson());
  }

  private static ObjectNode issuedUnit(ObjectNode sourceMap, String unitKey) {
    JsonNode unit = sourceMap.path("issuedEvidenceUnits").path(unitKey);
    assertThat(unit).as("private source-unit registration exists").isInstanceOf(ObjectNode.class);
    if (!(unit instanceof ObjectNode object))
      throw new AssertionError("private source-unit registration is absent: " + unitKey);
    return object;
  }

  private static ObjectNode sourceLocator(ObjectNode sourceMap, String sourceRef) {
    ObjectNode match = null;
    for (JsonNode node : sourceMap.path("sourceLocators")) {
      if (!sourceRef.equals(node.path("unitRef").asText())) continue;
      assertThat(match).as("source locator is unique for the registered unit").isNull();
      if (match != null) throw new AssertionError("duplicate source locator for " + sourceRef);
      match = (ObjectNode) node;
    }
    assertThat(match).as("source locator exists for the registered unit").isNotNull();
    if (match == null) throw new AssertionError("missing source locator for " + sourceRef);
    return match;
  }

  private static OntologyRecordRef record(
      PreparedOntologyUseRequest prepared, String category, String path) {
    return new OntologyRecordRef(prepared.packet().task().taskRef(), category, path);
  }

  private static String sha256(String value) {
    return sha256(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String sha256(byte[] value) {
    try {
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (java.security.NoSuchAlgorithmException failure) {
      throw new AssertionError(failure);
    }
  }

  private static List<String> isolatedPaths(OntologyUseValidationReport report) {
    List<String> result = new ArrayList<>();
    report.toJson().path("isolatedRecords").forEach(value -> result.add(value.path("path").asText()));
    return result;
  }

  private static String firstField(JsonNode object) {
    Iterator<String> fields = object.fieldNames();
    if (!fields.hasNext()) throw new AssertionError("expected a non-empty fixed map");
    return fields.next();
  }

  private static List<String> textValues(JsonNode values) {
    if (!values.isArray() || values.isEmpty()) {
      throw new AssertionError("expected a non-empty text array: " + values);
    }
    List<String> result = new ArrayList<>();
    values.forEach(value -> {
      if (!value.isTextual()) throw new AssertionError("expected text catalog key: " + value);
      result.add(value.asText());
    });
    return result;
  }

  private record PhysicalEvidence(String sourceRef, String quote) {}

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static ImmutableBytes bytes(ObjectNode value) {
    return ImmutableBytes.copyOf(value.toString().getBytes(StandardCharsets.UTF_8));
  }
}
