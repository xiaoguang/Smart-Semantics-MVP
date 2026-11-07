package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/**
 * Direct RED contract for the P04 ontology-use wire and prerequisite API.
 *
 * <p>The fixtures deliberately use neutral unknowns and one evidence-backed CURRENT record. They
 * exercise transport closure and typed addresses only; they do not assert business correctness.
 */
class OntologyUseContractTest {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;
  private static final List<String> LOCAL_CATEGORIES =
      List.of(
          "entities",
          "identities",
          "properties",
          "relations",
          "actions",
          "rules",
          "processes",
          "dimensions",
          "measures",
          "metrics");
  private static final List<String> DETAILS =
      List.of("identities", "properties", "actions", "rules", "processes", "dimensions");
  private static final List<String> FAMILIES =
      List.of(
          "UI_CURRENT",
          "VALIDATION_NEW",
          "VALIDATION_EDIT",
          "POST_SAVE_AGGREGATE",
          "ANALYSIS_PROPOSAL");

  @Test
  void allKindsUseClosedSchemasAndRoundTripMinimalResponses() {
    for (OntologyUseKind kind : OntologyUseKind.values()) {
      String task = "minimal-" + kind.name().toLowerCase();
      ObjectNode input = inputFor(kind, task);
      JsonNode schema = OntologySchemaFactory.forUseTask(kind, task, input);

      assertThat(schema.path("$id").asText()).isEqualTo(schemaId(kind));
      assertThat(schema.path("properties").path("taskRef").path("const").asText())
          .isEqualTo(task);
      assertThat(schema.path("properties").path("kind").path("const").asText())
          .isEqualTo(kind.name());
      assertThat(schema.path("properties").has("schemaVersion")).isFalse();

      ObjectNode raw = minimalResponse(kind, task);
      assertThat(fieldNames(raw)).containsExactlyInAnyOrderElementsOf(expectedRootProperties(kind));
      OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(raw.toString()), schema);
      OntologyUseResponse reopened = OntologyUseResponse.reopen(parsed.canonicalJson(), schema);

      assertThat(parsed.kind()).isEqualTo(kind);
      assertThat(parsed.taskRef()).isEqualTo(task);
      assertThat(parsed.schemaVersion()).isNotBlank();
      assertThat(parsed.toJson()).isEqualTo(raw);
      assertThat(reopened.toJson()).isEqualTo(parsed.toJson());
      assertThat(reopened.canonicalJson().copyToByteArray())
          .containsExactly(parsed.canonicalJson().copyToByteArray());
      assertThat(parsed.toJson().has("schemaVersion")).isFalse();

      ObjectNode callerCopy = parsed.toJson();
      callerCopy.withArray("unknowns").addObject().put("description", "caller mutation");
      assertThat(parsed.toJson()).isEqualTo(raw);
      byte[] canonicalCopy = parsed.canonicalJson().copyToByteArray();
      canonicalCopy[0] = (byte) (canonicalCopy[0] ^ 1);
      assertThat(parsed.canonicalJson().copyToByteArray()).isNotEqualTo(canonicalCopy);
    }
  }

  @Test
  void localSelectionKeysAndCategoryDispositionAreExact() {
    String task = "local-selection";
    ObjectNode input = localInput(task, Set.of("K1", "K2"));
    JsonNode schema = OntologySchemaFactory.forUseTask(OntologyUseKind.LOCAL, task, input);
    ObjectNode valid = localResponse(task, Set.of("K1", "K2"));

    assertThat(fieldNames(valid.path("categoryDisposition")))
        .containsExactlyInAnyOrderElementsOf(LOCAL_CATEGORIES);
    OntologyUseResponse.parse(bytes(valid.toString()), schema);

    ObjectNode missing = valid.deepCopy();
    ((ObjectNode) missing.path("sourceObservations")).remove("K2");
    rejects(bytes(missing.toString()), schema);

    ObjectNode extra = valid.deepCopy();
    sourceObservation((ObjectNode) extra.path("sourceObservations"), "K3");
    rejects(bytes(extra.toString()), schema);

    ObjectNode extraDisposition = valid.deepCopy();
    ((ObjectNode) extraDisposition.path("categoryDisposition")).putObject("notA10thCategory");
    rejects(bytes(extraDisposition.toString()), schema);

    String emptyTask = "local-empty-source";
    JsonNode emptySchema =
        OntologySchemaFactory.forUseTask(
            OntologyUseKind.LOCAL, emptyTask, localInput(emptyTask, Set.of()));
    ObjectNode empty = localResponse(emptyTask, Set.of());
    assertThat(empty.path("sourceObservations").size()).isZero();
    assertThatCode(() -> OntologyUseResponse.parse(bytes(empty.toString()), emptySchema))
        .doesNotThrowAnyException();
  }

  @Test
  void entityDoesNotCarrySelfOwnerButInjectedSelfOwnerIsRejected() {
    String task = "entity-address-contract";
    ObjectNode input = localInput(task, Set.of("K1"));
    JsonNode schema = OntologySchemaFactory.forUseTask(OntologyUseKind.LOCAL, task, input);
    ObjectNode valid = localResponse(task, Set.of("K1"));

    assertThat(valid.path("ontology").path("entities").path(0).has("ownerEntityRef"))
        .isFalse();
    assertThatCode(() -> OntologyUseResponse.parse(bytes(valid.toString()), schema))
        .doesNotThrowAnyException();

    ObjectNode withSelfOwner = valid.deepCopy();
    ((ObjectNode) withSelfOwner.path("ontology").path("entities").path(0))
        .putObject("ownerEntityRef")
        .put("taskRef", task)
        .put("category", "entities")
        .put("path", "/ontology/entities/0");
    rejects(bytes(withSelfOwner.toString()), schema);
  }

  @Test
  void referenceVariantsUseFixedComparisonsDetailsAndNoFreeOwner() {
    String sourceTask = "reference-source";
    ObjectNode sourceInput = referenceInput(sourceTask, "SOURCE_SELECTION");
    JsonNode sourceSchema =
        OntologySchemaFactory.forUseTask(OntologyUseKind.REFERENCE, sourceTask, sourceInput);
    ObjectNode source = referenceResponse(sourceTask, "SOURCE_SELECTION");

    assertThat(fieldNames(source.path("entityChecks"))).containsExactly("E1");
    assertThat(fieldNames(source.path("typeCorrespondences"))).containsExactly("D1");
    assertThat(fieldNames(source.path("comparisons"))).containsExactly("C1");
    assertThat(fieldNames(source.path("comparisons").path("C1").path("currentDetails")))
        .containsExactlyInAnyOrderElementsOf(DETAILS);
    assertThatCode(() -> OntologyUseResponse.parse(bytes(source.toString()), sourceSchema))
        .doesNotThrowAnyException();

    ObjectNode freeOwner = source.deepCopy();
    ((ObjectNode)
            freeOwner
                .path("comparisons")
                .path("C1")
                .path("currentDetails")
                .path("identities")
                .get(0))
        .putObject("ownerEntityRef")
        .put("taskRef", "wrong-free-owner");
    rejects(bytes(freeOwner.toString()), sourceSchema);

    ObjectNode sourceWithGeneralFields = source.deepCopy();
    sourceWithGeneralFields.putObject("linkResults");
    rejects(bytes(sourceWithGeneralFields.toString()), sourceSchema);

    String generalTask = "reference-general";
    ObjectNode generalInput = referenceInput(generalTask, "GENERAL_LINK");
    JsonNode generalSchema =
        OntologySchemaFactory.forUseTask(OntologyUseKind.REFERENCE, generalTask, generalInput);
    ObjectNode general = referenceResponse(generalTask, "GENERAL_LINK");
    assertThat(fieldNames(general.path("linkResults"))).containsExactly("P1");
    assertThatCode(() -> OntologyUseResponse.parse(bytes(general.toString()), generalSchema))
        .doesNotThrowAnyException();

    ObjectNode sourceOnlyField = general.deepCopy();
    sourceOnlyField.putObject("comparisons");
    rejects(bytes(sourceOnlyField.toString()), generalSchema);

    ObjectNode wrongOwner = general.deepCopy();
    ((ObjectNode)
            wrongOwner
                .path("linkResults")
                .path("P1")
                .path("leftDetails")
                .path("identities")
                .get(0))
        .putObject("ownerEntityRef");
    rejects(bytes(wrongOwner.toString()), generalSchema);
  }

  @Test
  void computationUsesExactCandidatesAndTypedAtomicLeaves() {
    String task = "computation-typed";
    ObjectNode input = computationInput(task);
    JsonNode schema = OntologySchemaFactory.forUseTask(OntologyUseKind.COMPUTATION, task, input);
    ObjectNode valid = computationResponse(task, false);

    assertThat(fieldNames(valid.path("queryResults"))).containsExactly("Q1", "Q2");
    assertThat(fieldNames(valid.path("methodResults"))).containsExactly("M1", "M2");
    assertThat(valid.path("methodResults").path("M1").path("calls").get(0).path("arguments"))
        .hasSize(1);
    assertThat(valid.path("methodResults").path("M1").path("transforms")).hasSize(1);
    assertThat(valid.path("methodResults").path("M1").path("branches")).hasSize(1);
    assertThat(valid.path("methodResults").path("M1").path("algorithmCoverage").path("declaredCoverage").asText())
        .isEqualTo("UNRESOLVED");
    assertThatCode(() -> OntologyUseResponse.parse(bytes(valid.toString()), schema))
        .doesNotThrowAnyException();

    ObjectNode missingQuery = valid.deepCopy();
    ((ObjectNode) missingQuery.path("queryResults")).remove("Q2");
    rejects(bytes(missingQuery.toString()), schema);

    ObjectNode extraMethod = valid.deepCopy();
    ((ObjectNode) extraMethod.path("methodResults")).putObject("M3");
    rejects(bytes(extraMethod.toString()), schema);

    ObjectNode wrongCategory = computationResponse(task, true);
    rejects(bytes(wrongCategory.toString()), schema);

    ObjectNode forbiddenFactIndex = valid.deepCopy();
    forbiddenFactIndex.putArray("factIndices");
    rejects(bytes(forbiddenFactIndex.toString()), schema);
    ObjectNode forbiddenPositionReview = valid.deepCopy();
    forbiddenPositionReview.putArray("positionReviews");
    rejects(bytes(forbiddenPositionReview.toString()), schema);
  }

  @Test
  void businessBindingUsesFiveFamiliesAndVariantOwnerSlots() {
    String sourceTask = "binding-source";
    ObjectNode sourceInput = businessInput(sourceTask, "SOURCE_SELECTION");
    JsonNode sourceSchema =
        OntologySchemaFactory.forUseTask(
            OntologyUseKind.BUSINESS_BINDING, sourceTask, sourceInput);
    ObjectNode source = businessResponse(sourceTask, "SOURCE_SELECTION", "SOURCE");

    assertThat(fieldNames(source.path("quantityFamilies")))
        .containsExactlyElementsOf(FAMILIES);
    for (String family : FAMILIES) {
      JsonNode result = source.path("quantityFamilies").path(family);
      assertThat(result.path("state").asText()).isEqualTo("PROVIDED");
      assertThat(result.path("measures")).hasSize(1);
      assertThat(result.path("measures").get(0).path("ownerSlot").asText())
          .isEqualTo("SOURCE");
      assertThat(result.path("measures").get(0).path("distinct").path("value").asBoolean())
          .isFalse();
      assertThat(result.path("measures").get(0).path("expression").path("operands").get(0))
          .isEqualTo(J.objectNode().put("kind", "LITERAL").put("expression", "0"));
      assertThat(result.path("measures").get(0).path("expression").path("operands").get(1))
          .isEqualTo(J.objectNode().put("kind", "LITERAL").put("expression", "1"));
      assertThat(result.path("measures").get(0).path("valueStages")).hasSize(1);
    }
    assertThatCode(() -> OntologyUseResponse.parse(bytes(source.toString()), sourceSchema))
        .doesNotThrowAnyException();

    ObjectNode sourceWrongOwner = source.deepCopy();
    ((ObjectNode)
            sourceWrongOwner
                .path("quantityFamilies")
                .path("UI_CURRENT")
                .path("measures")
                .get(0))
        .put("ownerSlot", "LEFT");
    rejects(bytes(sourceWrongOwner.toString()), sourceSchema);

    String generalTask = "binding-general";
    JsonNode generalSchema =
        OntologySchemaFactory.forUseTask(
            OntologyUseKind.BUSINESS_BINDING,
            generalTask,
            businessInput(generalTask, "GENERAL_LINK"));
    ObjectNode general = businessResponse(generalTask, "GENERAL_LINK", "LEFT");
    assertThatCode(() -> OntologyUseResponse.parse(bytes(general.toString()), generalSchema))
        .doesNotThrowAnyException();

    ObjectNode generalWrongOwner = general.deepCopy();
    ((ObjectNode)
            generalWrongOwner
                .path("quantityFamilies")
                .path("ANALYSIS_PROPOSAL")
                .path("measures")
                .get(0))
        .put("ownerSlot", "SOURCE");
    rejects(bytes(generalWrongOwner.toString()), generalSchema);

    for (String legacy : List.of("AMOUNT", "COUNT")) {
      ObjectNode legacyShape = source.deepCopy();
      ((ObjectNode)
              legacyShape
                  .path("quantityFamilies")
                  .path("UI_CURRENT")
                  .path("measures")
                  .get(0))
          .put("quantityKind", legacy);
      rejects(bytes(legacyShape.toString()), sourceSchema);
    }
  }

  @Test
  void strictNewParserRejectsMalformedOrLegacyWire() {
    String task = "strict-new-wire";
    JsonNode schema =
        OntologySchemaFactory.forUseTask(
            OntologyUseKind.LOCAL, task, localInput(task, Set.of("K1")));
    ObjectNode valid = localResponse(task, Set.of("K1"));
    String json = valid.toString();

    String duplicateTaskRefJson =
        json.replaceFirst(
            "\"taskRef\":\"strict-new-wire\"",
            "\"taskRef\":\"strict-new-wire\",\"taskRef\":\"strict-new-wire\"");
    assertThat(duplicateTaskRefJson)
        .contains("\"taskRef\":\"strict-new-wire\",\"taskRef\":\"strict-new-wire\"");
    rejects(bytes(duplicateTaskRefJson), schema);
    rejects(bytes(json + " {}"), schema);

    ObjectNode unknownSchema = schema.deepCopy();
    unknownSchema.put("$id", "urn:sourceanalysis:unknown-response-v1");
    rejects(bytes(json), unknownSchema);

    ObjectNode mismatchedKind = valid.deepCopy();
    mismatchedKind.put("kind", "REFERENCE");
    rejects(bytes(mismatchedKind.toString()), schema);

    ObjectNode wrongTask = valid.deepCopy();
    wrongTask.put("taskRef", "other-task");
    rejects(bytes(wrongTask.toString()), schema);

    ObjectNode unknownLeaf = valid.deepCopy();
    ((ObjectNode) unknownLeaf.path("ontology").path("entities").get(0))
        .put("unknownLeaf", true);
    rejects(bytes(unknownLeaf.toString()), schema);

    OntologyValidationFixture.PreparedCase old = OntologyValidationFixture.preparedCase();
    ObjectNode oldV1 = OntologyValidationFixture.validResponse(old);
    String oldTaskRef = oldV1.path("taskRef").asText();
    String oldMaterialRef =
        oldV1.path("evidenceSelections").path(0).path("materialRef").asText();
    String oldUseRef = oldV1.path("evidenceSelections").path(0).path("useRef").asText();
    Set<String> oldLocationRefs = new LinkedHashSet<>();
    for (JsonNode review : oldV1.path("locationReviews")) {
      oldLocationRefs.add(review.path("locationRef").asText());
    }
    JsonNode oldSchema =
        OntologySchemaFactory.forTask(
            oldTaskRef,
            Set.of(oldMaterialRef),
            Set.of(oldUseRef),
            oldLocationRefs,
            Set.of(),
            FirstRoundInputs.none());
    assertThatCode(
            () -> OntologyResponse.parse(OntologyValidationFixture.bytes(oldV1), oldSchema))
        .doesNotThrowAnyException();
    JsonNode newSchemaForOldTask =
        OntologySchemaFactory.forUseTask(
            OntologyUseKind.LOCAL,
            oldTaskRef,
            localInput(oldTaskRef, Set.of("K1")));
    ObjectNode newResponseForOldTask = localResponse(oldTaskRef, Set.of("K1"));
    assertThatCode(
            () -> OntologyUseResponse.parse(bytes(newResponseForOldTask.toString()), newSchemaForOldTask))
        .doesNotThrowAnyException();
    assertThatThrownBy(
            () -> OntologyResponse.parse(bytes(newResponseForOldTask.toString()), oldSchema))
        .isInstanceOf(RuntimeException.class);
    rejects(bytes(oldV1.toString()), newSchemaForOldTask);
  }

  @Test
  void prerequisitesAllowOneOrManyTypedSnapshotsAndDefensivelyCopy() {
    OntologyUseResponse localOne = parsed(OntologyUseKind.LOCAL, "local-one", localInput("local-one", Set.of("K1")), localResponse("local-one", Set.of("K1")));
    OntologyUseResponse localTwo = parsed(OntologyUseKind.LOCAL, "local-two", localInput("local-two", Set.of("K1")), localResponse("local-two", Set.of("K1")));
    OntologyUseResponse referenceOne = parsed(OntologyUseKind.REFERENCE, "reference-one", referenceInput("reference-one", "SOURCE_SELECTION"), referenceResponse("reference-one", "SOURCE_SELECTION"));
    OntologyUseResponse referenceTwo = parsed(OntologyUseKind.REFERENCE, "reference-two", referenceInput("reference-two", "GENERAL_LINK"), referenceResponse("reference-two", "GENERAL_LINK"));
    OntologyUseResponse computationOne = parsed(OntologyUseKind.COMPUTATION, "computation-one", computationInput("computation-one"), computationResponse("computation-one", false));
    OntologyUseResponse computationTwo = parsed(OntologyUseKind.COMPUTATION, "computation-two", computationInput("computation-two"), computationResponse("computation-two", false));

    ObjectNode diagnostics = J.objectNode();
    diagnostics.putObject("complete").put("text", "full diagnostic text");
    List<OntologyUsePrerequisites.Snapshot> snapshots =
        new ArrayList<>(
            List.of(
                new OntologyUsePrerequisites.Snapshot(
                    "local-one",
                    OntologyUseKind.LOCAL,
                    localOne,
                    diagnostics,
                    List.of(record("local-one", "entities", "/ontology/entities/0"))),
                new OntologyUsePrerequisites.Snapshot(
                    "local-two", OntologyUseKind.LOCAL, localTwo, J.objectNode(), List.of()),
                new OntologyUsePrerequisites.Snapshot(
                    "reference-one",
                    OntologyUseKind.REFERENCE,
                    referenceOne,
                    J.objectNode(),
                    List.of()),
                new OntologyUsePrerequisites.Snapshot(
                    "reference-two",
                    OntologyUseKind.REFERENCE,
                    referenceTwo,
                    J.objectNode(),
                    List.of()),
                new OntologyUsePrerequisites.Snapshot(
                    "computation-one",
                    OntologyUseKind.COMPUTATION,
                    computationOne,
                    J.objectNode(),
                    List.of()),
                new OntologyUsePrerequisites.Snapshot(
                    "computation-two",
                    OntologyUseKind.COMPUTATION,
                    computationTwo,
                    J.objectNode(),
                    List.of())));

    OntologyUsePrerequisites prerequisites = OntologyUsePrerequisites.of(snapshots);
    assertThat(prerequisites.snapshots()).hasSize(6);
    assertThat(prerequisites.toJson()).hasSize(6);
    assertThat(prerequisites.toJson().get(0).path("diagnostics").path("complete").path("text").asText())
        .isEqualTo("full diagnostic text");
    assertThat(OntologyUsePrerequisites.none().snapshots()).isEmpty();

    snapshots.clear();
    assertThat(prerequisites.snapshots()).hasSize(6);
    ((ObjectNode) diagnostics.path("complete")).put("text", "caller mutation");
    ObjectNode returnedDiagnostics = prerequisites.snapshots().get(0).diagnostics();
    ((ObjectNode) returnedDiagnostics.path("complete")).put("text", "returned mutation");
    assertThat(prerequisites.toJson().get(0).path("diagnostics").path("complete").path("text").asText())
        .isEqualTo("full diagnostic text");

    assertThatThrownBy(() -> prerequisites.snapshots().clear())
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void prerequisitesRequireActualTaskKindAndRecordAddresses() {
    String task = "prerequisite-local";
    ObjectNode input = localInput(task, Set.of("K1"));
    OntologyUseResponse response =
        parsed(OntologyUseKind.LOCAL, task, input, localResponse(task, Set.of("K1")));
    ObjectNode diagnostics = J.objectNode();
    diagnostics.putObject("nested").put("text", "keep all");
    OntologyRecordRef good = record(task, "entities", "/ontology/entities/0");

    assertThat(good.toJson()).isEqualTo(refJson(task, "entities", "/ontology/entities/0"));
    assertThatCode(
            () ->
                OntologyUsePrerequisites.of(
                    List.of(
                        new OntologyUsePrerequisites.Snapshot(
                            task, OntologyUseKind.LOCAL, response, diagnostics, List.of(good)))))
        .doesNotThrowAnyException();

    assertThatThrownBy(
            () ->
                OntologyUsePrerequisites.of(
                    List.of(
                        new OntologyUsePrerequisites.Snapshot(
                            task,
                            OntologyUseKind.LOCAL,
                            response,
                            J.objectNode(),
                            List.of(record(task, "entities", "/ontology/entities/99"))))))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                OntologyUsePrerequisites.of(
                    List.of(
                        new OntologyUsePrerequisites.Snapshot(
                            task,
                            OntologyUseKind.LOCAL,
                            response,
                            J.objectNode(),
                            List.of(record(task, "relations", "/ontology/entities/0"))))))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                OntologyUsePrerequisites.of(
                    List.of(
                        new OntologyUsePrerequisites.Snapshot(
                            task,
                            OntologyUseKind.REFERENCE,
                            response,
                            J.objectNode(),
                            List.of()))))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                OntologyUsePrerequisites.of(
                    List.of(
                        new OntologyUsePrerequisites.Snapshot(
                            "other-task",
                            OntologyUseKind.LOCAL,
                            response,
                            J.objectNode(),
                            List.of()))))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () ->
                OntologyUsePrerequisites.of(
                    List.of(
                        new OntologyUsePrerequisites.Snapshot(
                            task, OntologyUseKind.LOCAL, response, J.objectNode(), List.of()),
                        new OntologyUsePrerequisites.Snapshot(
                            task, OntologyUseKind.LOCAL, response, J.objectNode(), List.of()))))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void nestedFieldPathsAndBindingsAreActualLeavesAndFlatVariantsAreRejected() {
    String localTask = "nested-leaves-local";
    ObjectNode localInput = localInput(localTask, Set.of("K1"));
    JsonNode localSchema =
        OntologySchemaFactory.forUseTask(OntologyUseKind.LOCAL, localTask, localInput);
    ObjectNode local = localResponseWithFieldAndBindingLeaves(localTask);
    assertThatCode(() -> OntologyUseResponse.parse(bytes(local.toString()), localSchema))
        .doesNotThrowAnyException();

    ObjectNode flatField =
        ((ObjectNode) local.path("ontology").path("properties").get(0).path("field"))
            .deepCopy();
    ObjectNode fieldContext = (ObjectNode) flatField.remove("context");
    flatField.setAll(fieldContext);
    ObjectNode flatFieldResponse = local.deepCopy();
    ((ObjectNode) flatFieldResponse.path("ontology").path("properties").get(0))
        .set("field", flatField);
    rejects(bytes(flatFieldResponse.toString()), localSchema);

    String bindingTask = "nested-leaves-binding";
    ObjectNode bindingInput = businessInput(bindingTask, "SOURCE_SELECTION");
    JsonNode bindingSchema =
        OntologySchemaFactory.forUseTask(
            OntologyUseKind.BUSINESS_BINDING, bindingTask, bindingInput);
    ObjectNode bindingResponse =
        businessResponse(bindingTask, "SOURCE_SELECTION", "SOURCE");
    assertThatCode(
            () -> OntologyUseResponse.parse(bytes(bindingResponse.toString()), bindingSchema))
        .doesNotThrowAnyException();

    ObjectNode flatBinding =
        ((ObjectNode)
                bindingResponse
                    .path("quantityFamilies")
                    .path("UI_CURRENT")
                    .path("measures")
                    .get(0)
                    .path("sourceBinding")
                    .path("value"))
            .deepCopy();
    ObjectNode bindingContext = (ObjectNode) flatBinding.remove("context");
    flatBinding.setAll(bindingContext);
    ObjectNode flatBindingResponse = bindingResponse.deepCopy();
    ((ObjectNode)
            flatBindingResponse
                .path("quantityFamilies")
                .path("UI_CURRENT")
                .path("measures")
                .get(0)
                .path("sourceBinding"))
        .set("value", flatBinding);
    rejects(bytes(flatBindingResponse.toString()), bindingSchema);
  }

  @Test
  void correctionsPreservePriorOwnersAndFixedDetailForms() {
    String currentTask = "correction-current";
    String localPriorTask = "correction-local-prior";
    String referencePriorTask = "correction-reference-prior";
    ObjectNode localPrior = localResponseWithIdentityAndProperty(localPriorTask);
    ObjectNode referencePrior = referenceResponse(referencePriorTask, "SOURCE_SELECTION");
    OntologyRecordRef priorLocalEntity =
        record(localPriorTask, "entities", "/ontology/entities/0");
    OntologyRecordRef priorLocalIdentity =
        record(localPriorTask, "identities", "/ontology/identities/0");
    OntologyRecordRef priorLocalProperty =
        record(localPriorTask, "properties", "/ontology/properties/0");
    OntologyRecordRef priorCurrentIdentity =
        record(
            referencePriorTask,
            "identities",
            "/comparisons/C1/currentDetails/identities/0");

    ObjectNode input = referenceInput(currentTask, "SOURCE_SELECTION");
    ArrayNode prerequisites = input.putArray("taskPrerequisites");
    prerequisites.add(
        prerequisiteSnapshot(
            localPriorTask,
            OntologyUseKind.LOCAL,
            localPrior,
            List.of(priorLocalEntity, priorLocalIdentity, priorLocalProperty)));
    prerequisites.add(
        prerequisiteSnapshot(
            referencePriorTask,
            OntologyUseKind.REFERENCE,
            referencePrior,
            List.of(priorCurrentIdentity)));
    JsonNode schema = OntologySchemaFactory.forUseTask(OntologyUseKind.REFERENCE, currentTask, input);

    ObjectNode valid = referenceResponse(currentTask, "SOURCE_SELECTION");
    ArrayNode validCorrections =
        (ArrayNode) valid.path("comparisons").path("C1").path("correctionRequests");
    validCorrections.add(
        correction(
            priorLocalIdentity,
            "REPLACE_RECORD",
            localIdentity(localPriorTask),
            currentTask));
    validCorrections.add(
        correction(
            priorLocalProperty,
            "REPLACE_RECORD",
            localProperty(localPriorTask),
            currentTask));
    validCorrections.add(
        correction(priorCurrentIdentity, "REPLACE_RECORD", identityDetail(), currentTask));
    assertThatCode(() -> OntologyUseResponse.parse(bytes(valid.toString()), schema))
        .doesNotThrowAnyException();

    ObjectNode changedLocalOwner = valid.deepCopy();
    ObjectNode wrongLocalProperty = localProperty(localPriorTask);
    ((ObjectNode) wrongLocalProperty.path("ownerEntityRef")).put("path", "/ontology/entities/1");
    ((ArrayNode)
            changedLocalOwner.path("comparisons").path("C1").path("correctionRequests"))
        .add(correction(priorLocalProperty, "REPLACE_RECORD", wrongLocalProperty, currentTask));
    rejects(bytes(changedLocalOwner.toString()), schema);

    ObjectNode changedFixedOwner = valid.deepCopy();
    ObjectNode fixedWithOwner = identityDetail();
    fixedWithOwner
        .putObject("ownerEntityRef")
        .put("taskRef", referencePriorTask)
        .put("category", "entities")
        .put("path", "/ontology/entities/0");
    ((ArrayNode)
            changedFixedOwner.path("comparisons").path("C1").path("correctionRequests"))
        .add(correction(priorCurrentIdentity, "REPLACE_RECORD", fixedWithOwner, currentTask));
    rejects(bytes(changedFixedOwner.toString()), schema);

    ObjectNode switchedFixedContext = valid.deepCopy();
    ((ArrayNode)
            switchedFixedContext.path("comparisons").path("C1").path("correctionRequests"))
        .add(
            correction(
                priorCurrentIdentity,
                "REPLACE_RECORD",
                localIdentity(localPriorTask),
                currentTask));
    rejects(bytes(switchedFixedContext.toString()), schema);
  }

  @Test
  void prerequisitesRegisterMeasureChildrenAndProcessStepsByActualOwnerPath() {
    String localTask = "prerequisite-local-children";
    ObjectNode localInput = localInput(localTask, Set.of("K1"));
    OntologyUseResponse local =
        parsed(
            OntologyUseKind.LOCAL,
            localTask,
            localInput,
            localResponseWithMeasureAndProcess(localTask));
    OntologyRecordRef localStage =
        record(localTask, "valueStages", "/ontology/measures/0/valueStages/0");
    OntologyRecordRef localSummary =
        record(localTask, "valueSummaries", "/ontology/measures/0/valueSummary");
    OntologyRecordRef localStep =
        record(localTask, "processSteps", "/ontology/processes/0/steps/0");

    String sourceTask = "prerequisite-source-reference";
    ObjectNode sourceInput = referenceInput(sourceTask, "SOURCE_SELECTION");
    OntologyUseResponse source =
        parsed(
            OntologyUseKind.REFERENCE,
            sourceTask,
            sourceInput,
            referenceResponseWithProcess(
                sourceTask,
                "SOURCE_SELECTION",
                List.of(refJson(sourceTask, "entities", "/ontology/entities/0"))));
    OntologyRecordRef sourceStep =
        record(sourceTask, "processSteps", "/comparisons/C1/currentDetails/processes/0/steps/0");

    String generalTask = "prerequisite-general-reference";
    ObjectNode generalInput = referenceInput(generalTask, "GENERAL_LINK");
    OntologyUseResponse general =
        parsed(
            OntologyUseKind.REFERENCE,
            generalTask,
            generalInput,
            referenceResponseWithProcess(
                generalTask,
                "GENERAL_LINK",
                List.of(refJson(generalTask, "entities", "/ontology/entities/0"))));
    OntologyRecordRef leftStep =
        record(generalTask, "processSteps", "/linkResults/P1/leftDetails/processes/0/steps/0");
    OntologyRecordRef rightStep =
        record(generalTask, "processSteps", "/linkResults/P1/rightDetails/processes/0/steps/0");

    String bindingTask = "prerequisite-binding-measure";
    OntologyUseResponse binding =
        parsed(
            OntologyUseKind.BUSINESS_BINDING,
            bindingTask,
            businessInput(bindingTask, "SOURCE_SELECTION"),
            businessResponse(bindingTask, "SOURCE_SELECTION", "SOURCE"));
    OntologyRecordRef bindingStage =
        record(
            bindingTask,
            "valueStages",
            "/quantityFamilies/UI_CURRENT/measures/0/valueStages/0");
    OntologyRecordRef bindingSummary =
        record(bindingTask, "valueSummaries", "/quantityFamilies/UI_CURRENT/measures/0/valueSummary");

    assertThat(local.toJson().at(localStage.path()).isMissingNode()).isFalse();
    assertThat(local.toJson().at(localSummary.path()).isMissingNode()).isFalse();
    assertThat(source.toJson().at(sourceStep.path()).isMissingNode()).isFalse();
    assertThat(general.toJson().at(leftStep.path()).isMissingNode()).isFalse();
    assertThat(general.toJson().at(rightStep.path()).isMissingNode()).isFalse();
    assertThatCode(
            () ->
                OntologyUsePrerequisites.of(
                    List.of(
                        snapshot(localTask, OntologyUseKind.LOCAL, local, localStage, localSummary, localStep),
                        snapshot(sourceTask, OntologyUseKind.REFERENCE, source, sourceStep),
                        snapshot(
                            generalTask,
                            OntologyUseKind.REFERENCE,
                            general,
                            leftStep,
                            rightStep),
                        snapshot(
                            bindingTask,
                            OntologyUseKind.BUSINESS_BINDING,
                            binding,
                            bindingStage,
                            bindingSummary))))
        .doesNotThrowAnyException();

    OntologyUsePrerequisites.Snapshot wrongCategory =
        snapshot(
            localTask,
            OntologyUseKind.LOCAL,
            local,
            record(localTask, "properties", localStage.path()));
    assertThatThrownBy(
            () -> {
              OntologyUsePrerequisites.of(List.of(wrongCategory));
            })
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void crossTaskReferencesRequireExactValidCatalogTuplesWithoutCurrentTaskCatalog() {
    String task = "finite-reference-catalog";
    ObjectNode input = referenceInput(task, "SOURCE_SELECTION");
    ((ObjectNode) input.path("entityCatalog"))
        .set("E1", refJson(task, "entities", "/ontology/entities/0"));
    ((ArrayNode) input.path("validReferenceCatalog"))
        .add(refJson("local-task", "entities", "/ontology/entities/0"));
    JsonNode schema = OntologySchemaFactory.forUseTask(OntologyUseKind.REFERENCE, task, input);
    ObjectNode valid =
        referenceResponseWithProcess(
            task,
            "SOURCE_SELECTION",
            List.of(
                refJson(task, "entities", "/ontology/entities/0"),
                refJson("local-task", "entities", "/ontology/entities/0")));
    assertThatCode(() -> OntologyUseResponse.parse(bytes(valid.toString()), schema))
        .doesNotThrowAnyException();

    ObjectNode missingCatalogTuple = valid.deepCopy();
    ((ArrayNode)
            missingCatalogTuple
                .path("comparisons")
                .path("C1")
                .path("currentDetails")
                .path("processes")
                .get(0)
                .path("steps")
                .get(0)
                .path("entityRefs"))
        .set(1, refJson("local-task", "entities", "/ontology/entities/999"));
    rejects(bytes(missingCatalogTuple.toString()), schema);
  }

  @Test
  void completePriorRecordsAreCorrectionTargetsButNotOperationalReferences() {
    String currentTask = "prior-directory-current";
    String priorTask = "prior-directory-local";
    ObjectNode priorResponse = localResponseWithIdentityAndProperty(priorTask);
    OntologyRecordRef priorEntity = record(priorTask, "entities", "/ontology/entities/0");
    OntologyRecordRef priorIdentity = record(priorTask, "identities", "/ontology/identities/0");

    ObjectNode input = referenceInput(currentTask, "SOURCE_SELECTION");
    input.putArray("taskPrerequisites")
        .add(
            prerequisiteSnapshot(
                priorTask,
                OntologyUseKind.LOCAL,
                priorResponse,
                List.of(priorEntity)));
    JsonNode schema = OntologySchemaFactory.forUseTask(OntologyUseKind.REFERENCE, currentTask, input);

    ObjectNode valid = referenceResponse(currentTask, "SOURCE_SELECTION");
    ArrayNode corrections =
        (ArrayNode) valid.path("comparisons").path("C1").path("correctionRequests");
    corrections.add(correction(priorIdentity, "REPORT_ONLY", null, currentTask));
    corrections.add(correction(priorIdentity, "WITHDRAW_RECORD", null, currentTask));
    corrections.add(
        correction(
            priorIdentity,
            "REPLACE_RECORD",
            localIdentity(priorTask),
            currentTask));
    corrections.add(correction(priorEntity, "REPORT_ONLY", null, currentTask));
    assertThatCode(() -> OntologyUseResponse.parse(bytes(valid.toString()), schema))
        .doesNotThrowAnyException();

    ObjectNode entityWithdraw = valid.deepCopy();
    ((ArrayNode)
            entityWithdraw.path("comparisons").path("C1").path("correctionRequests"))
        .add(correction(priorEntity, "WITHDRAW_RECORD", null, currentTask));
    rejects(bytes(entityWithdraw.toString()), schema);

    ObjectNode entityReplace = valid.deepCopy();
    ((ArrayNode)
            entityReplace.path("comparisons").path("C1").path("correctionRequests"))
        .add(correction(priorEntity, "REPLACE_RECORD", localIdentity(priorTask), currentTask));
    rejects(bytes(entityReplace.toString()), schema);

    ObjectNode excludedAsOperand = valid.deepCopy();
    ObjectNode targetIdentity =
        (ObjectNode)
            excludedAsOperand
                .path("comparisons")
                .path("C1")
                .path("reference")
                .path("targetIdentity");
    targetIdentity.put("state", "RESOLVED");
    targetIdentity.set("ref", priorIdentity.toJson());
    targetIdentity.putNull("reason");
    rejects(bytes(excludedAsOperand.toString()), schema);
  }

  @Test
  void excludesAnInvalidPriorEntityFromOperationalCatalogsButKeepsItsCorrectionTarget() {
    String currentTask = "prior-validity-current";
    String priorTask = "prior-validity-local";
    ObjectNode priorResponse = localResponseWithIdentityAndProperty(priorTask);
    ObjectNode excludedEntity =
        ((ObjectNode) priorResponse.path("ontology").path("entities").get(0)).deepCopy();
    excludedEntity.put("businessName", "fixture excluded prior entity");
    ((ArrayNode) priorResponse.path("ontology").path("entities")).add(excludedEntity);

    OntologyRecordRef validPriorEntity = record(priorTask, "entities", "/ontology/entities/0");
    OntologyRecordRef excludedPriorEntity = record(priorTask, "entities", "/ontology/entities/1");
    ObjectNode input = referenceInput(currentTask, "GENERAL_LINK");
    input
        .putArray("taskPrerequisites")
        .add(
            prerequisiteSnapshot(
                priorTask,
                OntologyUseKind.LOCAL,
                priorResponse,
                List.of(validPriorEntity)));
    ((ObjectNode) input.path("entityCatalog")).removeAll();
    ((ObjectNode) input.path("entityCatalog")).set("E1", validPriorEntity.toJson());
    ((ArrayNode) input.path("validReferenceCatalog")).add(validPriorEntity.toJson());
    ObjectNode fixedPair = (ObjectNode) input.path("fixedLinkPairs").path("P1");
    fixedPair.set("leftEntity", validPriorEntity.toJson());
    fixedPair.set("rightEntity", validPriorEntity.toJson());
    assertThat(input.path("taskPrerequisites").get(0).path("validReferences").toString())
        .doesNotContain("/ontology/entities/1");

    ObjectNode validResponse = referenceResponse(currentTask, "GENERAL_LINK");
    ((ArrayNode) validResponse.path("linkResults").path("P1").path("correctionRequests"))
        .add(correction(excludedPriorEntity, "REPORT_ONLY", null, currentTask));
    JsonNode validSchema =
        OntologySchemaFactory.forUseTask(OntologyUseKind.REFERENCE, currentTask, input);
    assertThatCode(
            () -> OntologyUseResponse.parse(bytes(validResponse.toString()), validSchema))
        .doesNotThrowAnyException();

    ObjectNode invalidInput = input.deepCopy();
    ((ArrayNode) invalidInput.path("validReferenceCatalog")).add(excludedPriorEntity.toJson());
    ((ObjectNode) invalidInput.path("entityCatalog")).set("E2", excludedPriorEntity.toJson());
    ((ObjectNode) invalidInput.path("fixedLinkPairs").path("P1"))
        .set("leftEntity", excludedPriorEntity.toJson());
    assertThatThrownBy(
            () ->
                OntologySchemaFactory.forUseTask(
                    OntologyUseKind.REFERENCE, currentTask, invalidInput))
        .isInstanceOf(RuntimeException.class);
  }

  @Test
  void declaredFixedPendingCandidatesOpenOnlyReferenceEndpoints() {
    String task = "pending-fixed-reference";
    ObjectNode input = pendingSourceSelectionInput(task);
    JsonNode schema = OntologySchemaFactory.forUseTask(OntologyUseKind.REFERENCE, task, input);
    OntologyRecordRef pendingEntity =
        record("pending-prior", "entities", "/ontology/entities/0");
    ObjectNode response =
        referenceResponseWithProcess(task, "SOURCE_SELECTION", List.of(pendingEntity.toJson()));

    assertThat(schema.toString())
        .contains(pendingEntity.taskRef(), pendingEntity.path(), "/sourceObservations/K1");
    assertThatCode(() -> OntologyUseResponse.parse(bytes(response.toString()), schema))
        .doesNotThrowAnyException();
    assertThat(input.path("validReferenceCatalog")).isEmpty();
    assertThat(input.path("pendingReadingCandidates")).hasSize(2);
  }

  @Test
  void rejectsFakeNonexistentUnrelatedAndGeneralPendingReadingCandidates() {
    ObjectNode fake = pendingSourceSelectionInput("pending-fake");
    ObjectNode fakeRef = (ObjectNode) fake.path("pendingReadingCandidates").path(0).path("ref");
    fakeRef.put("taskRef", "not-a-prerequisite");
    ((ObjectNode) fake.path("fixedComparisons").path("C1")).set("candidateCurrent", fakeRef.deepCopy());

    ObjectNode nonexistent = pendingSourceSelectionInput("pending-nonexistent");
    ObjectNode nonexistentRef =
        (ObjectNode) nonexistent.path("pendingReadingCandidates").path(1).path("ref");
    nonexistentRef.put("path", "/sourceObservations/K2");
    ((ObjectNode) nonexistent.path("fixedComparisons").path("C1"))
        .set("selectedSource", nonexistentRef.deepCopy());

    ObjectNode unrelated = pendingSourceSelectionInput("pending-unrelated");
    unrelated
        .withArray("pendingReadingCandidates")
        .add(pendingCandidate(record("pending-prior", "identities", "/ontology/identities/0")));

    ObjectNode general = pendingSourceSelectionInput("pending-general");
    ((ObjectNode)
            general
                .path("taskPrerequisites")
                .path(0)
                .path("response")
                .path("ontology")
                .path("entities")
                .path(0))
        .put("modelingKind", "GENERAL");

    for (ObjectNode invalid : List.of(fake, nonexistent, unrelated, general)) {
      assertThatThrownBy(
              () -> OntologySchemaFactory.forUseTask(OntologyUseKind.REFERENCE, invalid.path("task").path("taskRef").asText(), invalid))
          .isInstanceOf(RuntimeException.class);
    }
  }

  private static ObjectNode pendingSourceSelectionInput(String task) {
    String priorTask = "pending-prior";
    ObjectNode priorResponse = localResponseWithIdentityAndProperty(priorTask);
    OntologyRecordRef pendingEntity = record(priorTask, "entities", "/ontology/entities/0");
    OntologyRecordRef pendingSource =
        record(priorTask, "sourceObservations", "/sourceObservations/K1");
    ObjectNode input = referenceInput(task, "SOURCE_SELECTION");
    input
        .putArray("taskPrerequisites")
        .add(prerequisiteSnapshot(priorTask, OntologyUseKind.LOCAL, priorResponse, List.of()));
    ((ObjectNode) input.path("entityCatalog")).set("E1", pendingEntity.toJson());
    ObjectNode comparison = (ObjectNode) input.path("fixedComparisons").path("C1");
    comparison.set("selectedSource", pendingSource.toJson());
    comparison.set("candidateCurrent", pendingEntity.toJson());
    comparison.set("currentContext", pendingEntity.toJson());
    input
        .putArray("pendingReadingCandidates")
        .add(pendingCandidate(pendingEntity))
        .add(pendingCandidate(pendingSource));
    return input;
  }

  private static ObjectNode pendingCandidate(OntologyRecordRef reference) {
    ObjectNode result = J.objectNode();
    result.set("ref", reference.toJson());
    result.put("state", "UNVERIFIED_PRIOR_CANDIDATE");
    result.putArray("diagnosticCodes").add("QUOTE_NOT_UNIQUE_CONTIGUOUS");
    return result;
  }

  private static ObjectNode inputFor(OntologyUseKind kind, String task) {
    return switch (kind) {
      case LOCAL -> localInput(task, Set.of("K1"));
      case REFERENCE -> referenceInput(task, "SOURCE_SELECTION");
      case COMPUTATION -> computationInput(task);
      case BUSINESS_BINDING -> businessInput(task, "SOURCE_SELECTION");
    };
  }

  @Test
  void reportOnlyReadingKeepsExactProblemTargetsWithoutReplacementObligations() {
    for (OntologyUseKind kind : List.of(OntologyUseKind.REFERENCE, OntologyUseKind.BUSINESS_BINDING)) {
      for (String variant : List.of("SOURCE_SELECTION", "GENERAL_LINK")) {
        String task = "report-only-" + kind + "-" + variant;
        ObjectNode input = kind == OntologyUseKind.REFERENCE
            ? referenceInput(task, variant) : businessInput(task, variant);
        ((ObjectNode) input.path("task")).put("correctionPolicy", "REPORT_ONLY");
        OntologyRecordRef target = record("local-task", "identities", "/ontology/identities/0");
        input.putArray("taskPrerequisites").add(prerequisiteSnapshot(
            "local-task", OntologyUseKind.LOCAL,
            localResponseWithIdentityAndProperty("local-task"),
            List.of(record("local-task", "entities", "/ontology/entities/0"), target)));
        JsonNode schema = OntologySchemaFactory.forUseTask(kind, task, input);
        ObjectNode response = kind == OntologyUseKind.REFERENCE
            ? referenceResponse(task, variant)
            : businessResponse(task, variant, "SOURCE_SELECTION".equals(variant) ? "CURRENT" : "LEFT");
        ArrayNode corrections = kind == OntologyUseKind.BUSINESS_BINDING
            ? (ArrayNode) response.path("correctionRequests")
            : (ArrayNode) response.path("SOURCE_SELECTION".equals(variant) ? "comparisons" : "linkResults")
                .path("SOURCE_SELECTION".equals(variant) ? "C1" : "P1").path("correctionRequests");
        corrections.add(correction(target, "REPORT_ONLY", null, task));
        assertThatCode(() -> OntologyUseResponse.parse(bytes(response.toString()), schema))
            .doesNotThrowAnyException();
        ObjectNode report = (ObjectNode) corrections.get(0);
        report.put("suggestedAction", "WITHDRAW_RECORD");
        rejects(bytes(response.toString()), schema);
        report.put("suggestedAction", "REPLACE_RECORD");
        report.set("replacement", localIdentity("local-task"));
        rejects(bytes(response.toString()), schema);
        report.put("suggestedAction", "REPORT_ONLY");
        report.putNull("replacement");
        ((ObjectNode) report.path("targetPriorRef")).put("path", "/ontology/identities/999");
        rejects(bytes(response.toString()), schema);
      }
    }
  }

  @Test
  void reportOnlyReferenceUnionsFactorPathsWithoutInventingTypedAddresses() {
    for (OntologyUseKind kind : List.of(OntologyUseKind.REFERENCE, OntologyUseKind.BUSINESS_BINDING)) {
      String task = "factored-report-" + kind;
      ObjectNode input = kind == OntologyUseKind.REFERENCE
          ? referenceInput(task, "SOURCE_SELECTION") : businessInput(task, "SOURCE_SELECTION");
      ((ObjectNode) input.path("task")).put("correctionPolicy", "REPORT_ONLY");
      ObjectNode prior = localResponseWithIdentityAndProperty("local-task");
      ((ArrayNode) prior.path("ontology").path("identities"))
          .add(prior.path("ontology").path("identities").get(0).deepCopy());
      List<OntologyRecordRef> refs = List.of(
          record("local-task", "entities", "/ontology/entities/0"),
          record("local-task", "identities", "/ontology/identities/0"),
          record("local-task", "identities", "/ontology/identities/1"));
      input.putArray("taskPrerequisites").add(prerequisiteSnapshot(
          "local-task", OntologyUseKind.LOCAL, prior, refs));
      JsonNode schema = OntologySchemaFactory.forUseTask(kind, task, input);
      assertFactoredExactAddresses(schema, schema);
      ObjectNode response = kind == OntologyUseKind.REFERENCE
          ? referenceResponse(task, "SOURCE_SELECTION") : businessResponse(task, "SOURCE_SELECTION", "CURRENT");
      ArrayNode corrections = kind == OntologyUseKind.REFERENCE
          ? (ArrayNode) response.path("comparisons").path("C1").path("correctionRequests")
          : (ArrayNode) response.path("correctionRequests");
      corrections.add(correction(refs.get(1), "REPORT_ONLY", null, task));
      ObjectNode address = (ObjectNode) corrections.get(0).path("targetPriorRef");
      for (String path : List.of("/ontology/identities/0", "/ontology/identities/1")) {
        address.put("path", path);
        OntologyUseResponse parsed = OntologyUseResponse.parse(bytes(response.toString()), schema);
        assertThatCode(() -> OntologyUseResponse.reopen(parsed.canonicalJson(), schema))
            .doesNotThrowAnyException();
      }
      address.put("path", "/ontology/identities/999");
      rejects(bytes(response.toString()), schema);
      address.put("path", "/ontology/entities/0");
      rejects(bytes(response.toString()), schema);
    }
  }

  private static JsonNode resolveSchema(JsonNode node, JsonNode root) {
    Set<String> seen = new LinkedHashSet<>();
    while (node.path("$ref").asText().startsWith("#/$defs/") && seen.add(node.path("$ref").asText())) {
      node = root.at(node.path("$ref").asText().substring(1));
    }
    return node;
  }

  private static void assertFactoredExactAddresses(JsonNode node, JsonNode root) {
    if (!node.isObject()) return;
    Set<String> exactPrefixes = new LinkedHashSet<>();
    for (JsonNode branch : node.path("anyOf")) {
      JsonNode resolved = branch;
      if (branch.path("$ref").asText().startsWith("#/$defs/")) {
        resolved = root.at(branch.path("$ref").asText().substring(1));
      }
      JsonNode props = resolved.path("properties").deepCopy();
      if (props.isObject()) props.fields().forEachRemaining(e -> ((ObjectNode) props).set(e.getKey(), resolveSchema(e.getValue(), root)));
      if (!resolved.path("type").asText().equals("object") || props.size() != 3
          || !props.has("taskRef") || !props.has("category") || !props.has("path")
          || !props.path("taskRef").has("const") || !props.path("category").has("const")
          || !props.path("path").has("const")) continue;
      String prefix = props.path("taskRef").toString() + props.path("category").toString();
      assertThat(exactPrefixes.add(prefix)).as("exact typed addresses must share a path enum: %s", prefix).isTrue();
    }
    for (String map : List.of("properties", "$defs")) {
      node.path(map).elements().forEachRemaining(child -> assertFactoredExactAddresses(child, root));
    }
    if (node.has("items")) assertFactoredExactAddresses(node.path("items"), root);
    node.path("anyOf").forEach(child -> assertFactoredExactAddresses(child, root));
  }

  @Test
  void bindingCanDeferCorrectionProposalsWhileKeepingAllQuantityFamilies() {
    String task = "binding-deferred";
    ObjectNode input = businessInput(task, "SOURCE_SELECTION");
    ((ObjectNode) input.path("task")).put("correctionPolicy", "DEFERRED_TO_DIAGNOSTICS");
    OntologyRecordRef target = record("local-task", "identities", "/ontology/identities/0");
    input.putArray("taskPrerequisites").add(prerequisiteSnapshot("local-task", OntologyUseKind.LOCAL,
        localResponseWithIdentityAndProperty("local-task"), List.of(record("local-task", "entities", "/ontology/entities/0"), target)));
    JsonNode schema = OntologySchemaFactory.forUseTask(OntologyUseKind.BUSINESS_BINDING, task, input);
    ObjectNode response = businessResponse(task, "SOURCE_SELECTION", "CURRENT");
    assertThatCode(() -> OntologyUseResponse.parse(bytes(response.toString()), schema)).doesNotThrowAnyException();
    assertThat(resolveSchema(schema.path("properties").path("quantityFamilies"), schema).path("properties").size()).isEqualTo(5);
    ((ArrayNode) response.path("correctionRequests")).add(correction(target, "REPORT_ONLY", null, task));
    rejects(bytes(response.toString()), schema);
    ObjectNode invalid = referenceInput("deferred-r-invalid", "SOURCE_SELECTION");
    ((ObjectNode) invalid.path("task")).put("correctionPolicy", "DEFERRED_TO_DIAGNOSTICS");
    assertThatThrownBy(() -> OntologySchemaFactory.forUseTask(OntologyUseKind.REFERENCE, "deferred-r-invalid", invalid))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void unknownCorrectionPolicyIsRejectedInsteadOfSilentlyUsingTheLargeContract() {
    ObjectNode input = referenceInput("invalid-correction-policy", "SOURCE_SELECTION");
    ((ObjectNode) input.path("task")).put("correctionPolicy", "REPORT_ONLI");
    assertThatThrownBy(() -> OntologySchemaFactory.forUseTask(
        OntologyUseKind.REFERENCE, "invalid-correction-policy", input))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode baseInput(OntologyUseKind kind, String task) {
    ObjectNode input = J.objectNode();
    input.putObject("task").put("taskRef", task).put("kind", kind.name());
    input
        .putArray("bodyStore")
        .addObject()
        .put("bodyRef", "body-1")
        .put("language", "JAVA")
        .put("text", "neutral frozen body");
    ObjectNode unit = input.putArray("sourceUnits").addObject();
    unit
        .put("unitRef", "unit-1")
        .put("role", "BACKEND_IMPLEMENTATION")
        .put("bodyRef", "body-1")
        .putArray("useRefs")
        .add("use-1");
    unit.putArray("selectionRefs");
    unit.put("technicalState", "SAVED");
    input.putArray("uses").addObject().put("useRef", "use-1");
    input.putArray("necessaryLinks");
    input.putArray("technicalGaps");
    input.putArray("validReferenceCatalog");
    return input;
  }

  private static ObjectNode localInput(String task, Set<String> selectionKeys) {
    ObjectNode input = baseInput(OntologyUseKind.LOCAL, task);
    ArrayNode selections = input.putArray("selectionInventory");
    ArrayNode unitSelections = ((ObjectNode) input.path("sourceUnits").get(0)).withArray("selectionRefs");
    selectionKeys.forEach(
        key -> {
          selections.addObject().put("selectionKey", key);
          unitSelections.add(key);
        });
    return input;
  }

  private static ObjectNode referenceInput(String task, String variant) {
    ObjectNode input = baseInput(OntologyUseKind.REFERENCE, task);
    ((ObjectNode) input.path("task")).put("kindVariant", variant);
    input
        .putObject("entityCatalog")
        .set("E1", refJson("local-task", "entities", "/ontology/entities/0"));
    input.putObject("definitionPairs").putObject("D1");
    if ("SOURCE_SELECTION".equals(variant)) {
      input.putObject("sourceScope");
      input.putObject("currentContext");
      ObjectNode comparison = input.putObject("fixedComparisons").putObject("C1");
      comparison.putObject("selectedSource");
      comparison.putObject("candidateCurrent");
      comparison.putObject("currentContext");
      input.putArray("writeBindings").addObject().put("bindingKey", "W1");
    } else {
      ObjectNode pair = input.putObject("fixedLinkPairs").putObject("P1");
      pair.put("leftUse", "use-1");
      pair.set("leftEntity", refJson("local-task", "entities", "/ontology/entities/0"));
      pair.put("rightUse", "use-1");
      pair.set("rightEntity", refJson("local-task", "entities", "/ontology/entities/0"));
      pair.put("technicalReason", "neutral fixed candidate");
    }
    return input;
  }

  private static ObjectNode computationInput(String task) {
    ObjectNode input = baseInput(OntologyUseKind.COMPUTATION, task);
    ObjectNode queries = input.putObject("queryCandidates");
    queries.putObject("Q1").put("sourceRef", "unit-1");
    queries.putObject("Q2").put("sourceRef", "unit-1");
    ObjectNode methods = input.putObject("methodCandidates");
    methods.putObject("M1").put("sourceRef", "unit-1");
    methods.putObject("M2").put("sourceRef", "unit-1");
    input.putObject("calleeCandidates").putObject("C1");
    return input;
  }

  private static ObjectNode businessInput(String task, String variant) {
    ObjectNode input = baseInput(OntologyUseKind.BUSINESS_BINDING, task);
    ((ObjectNode) input.path("task")).put("kindVariant", variant);
    ObjectNode context = input.putObject("contextKey");
    context.put("referenceTask", "reference-task").put("kindVariant", variant);
    context.put("SOURCE_SELECTION".equals(variant) ? "comparisonKey" : "pairKey", "SOURCE_SELECTION".equals(variant) ? "C1" : "P1");
    input
        .putObject("entityCatalog")
        .set("E1", refJson("local-task", "entities", "/ontology/entities/0"));
    input
        .withArray("validReferenceCatalog")
        .add(refJson("local-task", "entities", "/ontology/entities/0"));
    return input;
  }

  private static ObjectNode minimalResponse(OntologyUseKind kind, String task) {
    return switch (kind) {
      case LOCAL -> localResponse(task, Set.of("K1"));
      case REFERENCE -> referenceResponse(task, "SOURCE_SELECTION");
      case COMPUTATION -> computationResponse(task, false);
      case BUSINESS_BINDING -> businessResponse(task, "SOURCE_SELECTION", "SOURCE");
    };
  }

  private static ObjectNode commonResponse(OntologyUseKind kind, String task) {
    ObjectNode root = J.objectNode().put("taskRef", task).put("kind", kind.name());
    root.putArray("unknowns");
    root
        .putObject("scopeAssessment")
        .putArray("readUseRefs")
        .add("use-1");
    ((ObjectNode) root.path("scopeAssessment")).putArray("unresolvedScope");
    ((ObjectNode) root.path("scopeAssessment")).putArray("limitations").add("neutral fixture only");
    return root;
  }

  static ObjectNode localResponse(String task, Set<String> selections) {
    ObjectNode root = commonResponse(OntologyUseKind.LOCAL, task);
    ObjectNode ontology = root.putObject("ontology");
    LOCAL_CATEGORIES.forEach(ontology::putArray);
    ObjectNode entity = ontology.withArray("entities").addObject();
    assertion(entity, "BUSINESS_INTERPRETATION");
    entity.put("businessName", "fixture CURRENT entity");
    entity.put("meaning", "neutral concrete current record");
    entity.put("responsibility", "fixture-local responsibility");
    entity.put("role", "CURRENT");
    entity.put("modelingKind", "BUSINESS_ENTITY");
    entity.set("parentEntity", notApplicableRef("no parent in neutral fixture"));
    ObjectNode discriminator = entity.putObject("discriminator");
    discriminator.putArray("typeValues");
    discriminator.putArray("pageConditions");
    discriminator.put("scope", "fixture scope").put("reason", "neutral fixture");
    ObjectNode locator = entity.putObject("instanceLocator");
    locator.put("kind", "UNKNOWN");
    locator.putArray("fields");
    locator.put("scope", "fixture scope").put("uniqueness", "NOT_ESTABLISHED");
    locator.putArray("evidence");
    locator.putArray("limitations").add("instance identity is outside this transport test");
    entity.putArray("behavior");

    ObjectNode observations = root.putObject("sourceObservations");
    selections.forEach(key -> sourceObservation(observations, key));
    ObjectNode disposition = root.putObject("categoryDisposition");
    for (String category : LOCAL_CATEGORIES) {
      disposition
          .putObject(category)
          .put("state", "entities".equals(category) ? "PROVIDED" : "NOT_FOUND")
          .put("reason", "neutral transport fixture");
    }
    return root;
  }

  private static ObjectNode localResponseWithFieldAndBindingLeaves(String task) {
    ObjectNode root = localResponseWithIdentityAndProperty(task);
    ObjectNode observation = (ObjectNode) root.path("sourceObservations").path("K1");
    ObjectNode fillback = J.objectNode();
    fillback.set("selectedField", knownValue(fieldPath()));
    fillback.set("targetField", fieldPath());
    fillback.put("purpose", "neutral field transfer");
    fillback.set("guard", unresolvedGuard());
    fillback.putArray("evidence");
    observation.withArray("fillbacks").add(fillback);
    return root;
  }

  private static ObjectNode localResponseWithIdentityAndProperty(String task) {
    ObjectNode root = localResponse(task, Set.of("K1"));
    ObjectNode ontology = (ObjectNode) root.path("ontology");
    ontology.withArray("identities").add(localIdentity(task));
    ontology.withArray("properties").add(localProperty(task));
    ((ObjectNode) root.path("categoryDisposition").path("identities"))
        .put("state", "PROVIDED");
    ((ObjectNode) root.path("categoryDisposition").path("properties"))
        .put("state", "PROVIDED");
    return root;
  }

  private static ObjectNode localResponseWithMeasureAndProcess(String task) {
    ObjectNode root = localResponse(task, Set.of("K1"));
    ObjectNode ontology = (ObjectNode) root.path("ontology");
    ontology.withArray("measures").add(localMeasure(task));
    ontology
        .withArray("processes")
        .add(localProcess(task, List.of(refJson(task, "entities", "/ontology/entities/0"))));
    ((ObjectNode) root.path("categoryDisposition").path("measures"))
        .put("state", "PROVIDED");
    ((ObjectNode) root.path("categoryDisposition").path("processes"))
        .put("state", "PROVIDED");
    return root;
  }

  private static void sourceObservation(ObjectNode observations, String key) {
    ObjectNode observation = observations.putObject(key);
    observation.put("state", "SUPPORTED");
    observation.set("selectedBusinessMeaning", knownValue("neutral selection observation"));
    observation.putArray("typeClues");
    observation.putArray("queryParameters");
    observation.putArray("conditions");
    observation.putArray("fillbacks");
    observation.putArray("evidence").add(evidence());
    observation.putArray("gaps");
  }

  static ObjectNode referenceResponse(String task, String variant) {
    ObjectNode root = commonResponse(OntologyUseKind.REFERENCE, task);
    root.put("kindVariant", variant);
    ObjectNode checks = root.putObject("entityChecks");
    checks.set("E1", entityCheck());
    ObjectNode correspondences = root.putObject("typeCorrespondences");
    correspondences.set("D1", typeCorrespondence());
    if ("SOURCE_SELECTION".equals(variant)) {
      ObjectNode comparisons = root.putObject("comparisons");
      comparisons.set("C1", sourceComparison());
    } else {
      ObjectNode links = root.putObject("linkResults");
      links.set("P1", generalLink());
    }
    return root;
  }

  private static ObjectNode referenceResponseWithProcess(
      String task, String variant, List<ObjectNode> entityRefs) {
    ObjectNode root = referenceResponse(task, variant);
    if ("SOURCE_SELECTION".equals(variant)) {
      ((ObjectNode) root.path("comparisons").path("C1").path("currentDetails"))
          .withArray("processes")
          .add(fixedProcess(entityRefs));
    } else {
      ((ObjectNode) root.path("linkResults").path("P1").path("leftDetails"))
          .withArray("processes")
          .add(fixedProcess(entityRefs));
      ((ObjectNode) root.path("linkResults").path("P1").path("rightDetails"))
          .withArray("processes")
          .add(fixedProcess(entityRefs));
    }
    return root;
  }

  private static ObjectNode entityCheck() {
    ObjectNode result = J.objectNode();
    result.put("state", "UNRESOLVED").put("reason", "neutral entity check");
    result.putArray("evidence");
    result.putArray("limitations").add("neutral fixture only");
    return result;
  }

  private static ObjectNode typeCorrespondence() {
    ObjectNode result = J.objectNode();
    result.put("decision", "UNRESOLVED").put("scope", "neutral definition pair");
    result.putArray("conditions");
    result.put("reason", "neutral correspondence");
    result.putArray("evidence");
    result.putArray("limitations").add("semantic type comparison is outside transport");
    return result;
  }

  private static ObjectNode sourceComparison() {
    ObjectNode result = J.objectNode();
    ObjectNode comparison = result.putObject("comparison");
    comparison.put("matchesSelectedSource", "UNRESOLVED");
    comparison.put("reason", "neutral comparison");
    comparison.putArray("evidence");
    comparison.putArray("limitations");
    result.set("reference", referenceLeaf());
    result.set("handoff", handoffLeaf());
    result.set("currentDetails", details(true));
    result.putArray("sourceEffects");
    result.putArray("correctionRequests");
    return result;
  }

  private static ObjectNode generalLink() {
    ObjectNode result = J.objectNode();
    result.set("linkAssessment", linkAssessment());
    result.set("leftDetails", details(true));
    result.set("rightDetails", details(false));
    result.putArray("correctionRequests");
    return result;
  }

  private static ObjectNode details(boolean withIdentity) {
    ObjectNode details = J.objectNode();
    DETAILS.forEach(details::putArray);
    if (withIdentity) details.withArray("identities").add(identityDetail());
    return details;
  }

  private static ObjectNode identityDetail() {
    ObjectNode result = assertion(J.objectNode(), "BUSINESS_INTERPRETATION");
    result.putArray("fields").add(fieldPath());
    result.put("identityKind", "INTERNAL_ID");
    result.put("scope", "neutral detail scope");
    result.put("uniqueness", "NOT_ESTABLISHED");
    result.set("generation", unknownValue("identity generation unavailable"));
    result.putArray("usages");
    return result;
  }

  private static ObjectNode localIdentity(String task) {
    ObjectNode result = identityDetail();
    result.putObject("ownerEntityRef")
        .put("taskRef", task)
        .put("category", "entities")
        .put("path", "/ontology/entities/0");
    return result;
  }

  private static ObjectNode localProperty(String task) {
    ObjectNode result = assertion(J.objectNode(), "BUSINESS_INTERPRETATION");
    result.putObject("ownerEntityRef")
        .put("taskRef", task)
        .put("category", "entities")
        .put("path", "/ontology/entities/0");
    result.put("businessName", "fixture property");
    result.put("meaning", "neutral concrete property");
    result.set("field", fieldPath());
    result.set("dataType", knownValue("TEXT"));
    result.put("propertyKind", "STATE");
    result.putArray("valueDomain");
    result.set("default", unknownValue("default is not asserted"));
    result.putArray("readConditions").add(condition());
    result.putArray("writeConditions").add(condition());
    return result;
  }

  private static ObjectNode localMeasure(String task) {
    ObjectNode result = measure(task, "UI_CURRENT", "SOURCE");
    result.remove("ownerSlot");
    result.putObject("ownerEntityRef")
        .put("taskRef", task)
        .put("category", "entities")
        .put("path", "/ontology/entities/0");
    result.set(
        "valueSummary",
        valueSummary(record(task, "valueStages", "/ontology/measures/0/valueStages/0")));
    return result;
  }

  private static ObjectNode localProcess(String task, List<ObjectNode> entityRefs) {
    return processRecord(task, false, entityRefs);
  }

  private static ObjectNode fixedProcess(List<ObjectNode> entityRefs) {
    return processRecord("fixed-detail", true, entityRefs);
  }

  private static ObjectNode processRecord(
      String ownerTask, boolean fixed, List<ObjectNode> entityRefs) {
    ObjectNode result = assertion(J.objectNode(), "BUSINESS_INTERPRETATION");
    if (!fixed) {
      result.putObject("ownerEntityRef")
          .put("taskRef", ownerTask)
          .put("category", "entities")
          .put("path", "/ontology/entities/0");
    }
    result.put("businessName", "fixture process");
    result.put("purpose", "neutral process purpose");
    result.put("scope", "neutral process scope");
    result.putArray("steps").add(processStep(entityRefs));
    result.putArray("handoffRefs");
    result.putArray("transitions");
    result.putArray("entryConditions");
    result.putArray("exitConditions");
    result.put("result", "neutral process result");
    result.putArray("gaps");
    return result;
  }

  private static ObjectNode processStep(List<ObjectNode> entityRefs) {
    ObjectNode result = J.objectNode();
    result.put("meaning", "neutral process step");
    ArrayNode entities = result.putArray("entityRefs");
    entityRefs.forEach(entity -> entities.add(entity.deepCopy()));
    result.putArray("actionRefs");
    result.putArray("conditions");
    result.putArray("stateChanges");
    result.put("outcome", "neutral step outcome");
    result.putArray("evidence");
    return result;
  }

  private static ObjectNode referenceLeaf() {
    ObjectNode result = assertion(J.objectNode(), "BUSINESS_INTERPRETATION");
    result.put("holderSide", "CURRENT");
    result.set("fieldPath", unknownValue("reference field is not asserted by fixture"));
    result.set("targetIdentity", unresolvedRef("target identity unavailable"));
    result.set("optional", unknownValue("optionality unavailable"));
    result.set("guard", unresolvedGuard());
    result.set("selection", referenceStage());
    result.set("assignment", referenceStage());
    result.set("request", referenceStage());
    result.set("javaBinding", referenceStage());
    result.set("writeBindingKey", unresolvedRef("write binding unavailable"));
    result.put("state", "UNRESOLVED");
    result.putArray("gaps").add("neutral fixture has no reference conclusion");
    return result;
  }

  private static ObjectNode referenceStage() {
    ObjectNode result = J.objectNode();
    result.put("state", "UNRESOLVED").put("meaning", "stage is not asserted by fixture");
    result.set("sourceBinding", unknownValue("source binding unavailable"));
    result.set("targetBinding", unknownValue("target binding unavailable"));
    result.set("guard", unresolvedGuard());
    result.putArray("evidence");
    result.putArray("gaps").add("stage evidence unavailable");
    return result;
  }

  private static ObjectNode handoffLeaf() {
    ObjectNode result = assertion(J.objectNode(), "BUSINESS_INTERPRETATION");
    result.put("state", "UNRESOLVED");
    result.set("sourceContribution", unknownValue("source contribution unavailable"));
    result.set("currentUse", unknownValue("current use unavailable"));
    result.set("businessOutcome", unknownValue("business outcome unavailable"));
    result.set("optional", unknownValue("optionality unavailable"));
    result.set("guard", unresolvedGuard());
    result.putArray("sourceEvidence");
    result.putArray("gaps").add("neutral fixture has no handoff conclusion");
    return result;
  }

  private static ObjectNode linkAssessment() {
    ObjectNode result = J.objectNode();
    result.put("mechanism", "neutral shared candidate").put("state", "UNRESOLVED");
    result.putArray("conditions");
    result.set("direction", unknownValue("direction unavailable"));
    result.putArray("evidence");
    result.putArray("gaps").add("neutral fixture has no general-link conclusion");
    return result;
  }

  static ObjectNode computationResponse(String task, boolean wrongCategory) {
    ObjectNode root = commonResponse(OntologyUseKind.COMPUTATION, task);
    ObjectNode queries = root.putObject("queryResults");
    queries.set("Q1", queryResult());
    queries.set("Q2", queryResult());
    ObjectNode methods = root.putObject("methodResults");
    methods.set("M1", methodResult(task, wrongCategory));
    methods.set("M2", methodResult(task, false));
    return root;
  }

  private static ObjectNode queryResult() {
    ObjectNode result = assertion(J.objectNode(), "SOURCE_IMPLEMENTATION");
    result.put("state", "UNRESOLVED");
    result.set("expression", unknownValue("query expression unavailable"));
    result.set("aggregation", unknownValue("aggregation unavailable"));
    result.set("distinct", unknownValue("distinctness unavailable"));
    result.putArray("sources");
    result.putArray("joins");
    result.putArray("filters");
    result.putArray("groupBy");
    result.set("grain", unknownValue("grain unavailable"));
    result.set("unit", unknownValue("unit unavailable"));
    result.set("nullPolicy", unknownValue("null policy unavailable"));
    result.set("postProcessing", unknownValue("post-processing unavailable"));
    result.putArray("dynamicBranches");
    result.putArray("gaps").add("neutral computation fixture");
    return result;
  }

  private static ObjectNode methodResult(String task, boolean wrongCategory) {
    ObjectNode result = J.objectNode();
    result.putArray("calls").add(callResult());
    ObjectNode transform = transformResult(task, wrongCategory);
    result.putArray("transforms").add(transform);
    result.putArray("branches").add(branchResult());
    result.set("algorithmCoverage", algorithmCoverage());
    return result;
  }

  private static ObjectNode callResult() {
    ObjectNode result = assertion(J.objectNode(), "SOURCE_IMPLEMENTATION");
    result.put("state", "UNRESOLVED");
    result.set("expression", unknownValue("call expression unavailable"));
    result.put("callKind", "UNRESOLVED");
    result.putArray("calleeCandidates").add("C1");
    result.set("resolvedCallee", unresolvedRef("callee unresolved"));
    result.set("queryRef", unresolvedRef("query unresolved"));
    result.putArray("arguments").add(argumentResult());
    result.putArray("intermediates");
    result.set("receiver", unknownValue("receiver unavailable"));
    result.set("guard", unresolvedGuard());
    result.putArray("gaps").add("neutral call fixture");
    return result;
  }

  private static ObjectNode argumentResult() {
    ObjectNode result = J.objectNode();
    result.set("formal", unknownValue("formal unavailable"));
    result.put("actualExpression", "neutralArgument");
    result.set("scope", executionContext());
    result.set("guard", unresolvedGuard());
    result.putArray("evidence");
    result.putArray("gaps").add("neutral argument fixture");
    return result;
  }

  private static ObjectNode transformResult(String task, boolean wrongCategory) {
    ObjectNode result = assertion(J.objectNode(), "SOURCE_IMPLEMENTATION");
    result.put("state", "UNRESOLVED");
    result.putArray("inputs").add(binding());
    result.set("expression", formula());
    result.set("defaults", unknownValue("default unavailable"));
    result.putArray("conversions");
    result.set("rounding", unknownValue("rounding unavailable"));
    result.set("resultBinding", unknownValue("result binding unavailable"));
    ArrayNode overwrittenBy = result.putArray("overwrittenBy");
    if (wrongCategory) overwrittenBy.add(record(task, "relations", "/methodResults/M1/transforms/0").toJson());
    result.set("observationExit", unknownValue("observation exit unavailable"));
    result.set("guard", unresolvedGuard());
    result.putArray("gaps").add("neutral transform fixture");
    return result;
  }

  private static ObjectNode branchResult() {
    ObjectNode result = assertion(J.objectNode(), "SOURCE_IMPLEMENTATION");
    result.put("state", "UNRESOLVED");
    result.set("condition", unknownValue("condition unavailable"));
    result.put("branchKind", "DEFAULT");
    result.putArray("ordering");
    result.putArray("effects");
    result.set("returnValue", unknownValue("return value unavailable"));
    result.set("applicableStage", unknownValue("stage unavailable"));
    result.set("guard", unresolvedGuard());
    result.putArray("gaps").add("neutral branch fixture");
    return result;
  }

  private static ObjectNode algorithmCoverage() {
    ObjectNode result = J.objectNode().put("declaredCoverage", "UNRESOLVED");
    result.putArray("branchRefs");
    result.putArray("unresolvedCases").add("neutral fixture has no completeness claim");
    result.set("reading", caseReading());
    result.putArray("limitations").add("program coverage is outside this response");
    return result;
  }

  private static ObjectNode caseReading() {
    ObjectNode result = J.objectNode();
    for (String key : List.of("defaults", "loops", "exceptions", "earlyReturns")) {
      result.putObject(key).put("state", "UNRESOLVED").put("reason", "not asserted by fixture").putArray("evidence");
    }
    return result;
  }

  static ObjectNode businessResponse(String task, String variant, String ownerSlot) {
    ObjectNode root = commonResponse(OntologyUseKind.BUSINESS_BINDING, task);
    ObjectNode families = root.putObject("quantityFamilies");
    for (String family : FAMILIES) {
      ObjectNode result = families.putObject(family).put("state", "PROVIDED");
      result.putArray("measures").add(measure(task, family, ownerSlot));
      result.putArray("comparisons");
      result.putArray("gaps");
    }
    root.putArray("comparisons");
    root.putArray("stateEffects");
    root.putArray("correctionRequests");
    return root;
  }

  private static ObjectNode measure(String task, String family, String ownerSlot) {
    ObjectNode result = assertion(J.objectNode(), "ANALYSIS_PROPOSAL");
    result.put("ownerSlot", ownerSlot);
    result.put("businessMeaning", "neutral quantity fixture");
    result.put("quantityKind", "PHYSICAL_QUANTITY");
    result.set("family", knownValue(family));
    result.set("role", unknownValue("quantity role unavailable"));
    result.set("sourceQueryRef", notApplicableRef("no query in neutral fixture"));
    result.set("callRef", notApplicableRef("no call in neutral fixture"));
    result.put("callState", "NOT_APPLICABLE");
    result.set("sourceBinding", knownValue(binding()));
    result.set("expression", formula());
    result.putArray("filters");
    result.putArray("joins");
    result.set("distinct", knownValue(false));
    result.set("grain", unknownValue("grain unavailable"));
    result.set("timeScope", unknownValue("time scope unavailable"));
    result.set("unit", unknownValue("unit unavailable"));
    result.putArray("conversions");
    result.set("nullPolicy", unknownValue("null policy unavailable"));
    result.set("default", knownValue("0"));
    result.set("rounding", unknownValue("rounding unavailable"));
    result.set("postProcessing", unknownValue("post-processing unavailable"));
    result.putArray("valueStages").add(valueStage());
    result.set(
        "valueSummary",
        valueSummary(record(task, "valueStages", "/quantityFamilies/" + family + "/measures/0/valueStages/0")));
    result.set("observationExit", unknownValue("observation exit unavailable"));
    result.putArray("gaps");
    return result;
  }

  private static ObjectNode valueStage() {
    ObjectNode result = J.objectNode();
    result.set("binding", binding());
    result.set("executionContext", executionContext());
    result.put("stage", "INITIALIZE");
    result.set("guard", unresolvedGuard());
    result.set("assignment", formula());
    result.putArray("overwrittenBy");
    result.set("observationExit", unknownValue("stage exit unavailable"));
    result.putArray("evidence");
    result.putArray("gaps").add("neutral stage fixture");
    return result;
  }

  private static ObjectNode valueSummary(OntologyRecordRef stageRef) {
    ObjectNode result = J.objectNode().put("state", "PARTIAL");
    result.putArray("stageRefs").add(stageRef.toJson());
    result.put("summary", "neutral partial value path");
    result.putArray("gaps").add("neutral fixture does not claim a complete algorithm");
    result.putArray("runtimeUnknowns");
    return result;
  }

  private static ObjectNode formula() {
    ObjectNode result = J.objectNode().put("operator", "ADD");
    result
        .putArray("operands")
        .add(J.objectNode().put("kind", "LITERAL").put("expression", "0"))
        .add(J.objectNode().put("kind", "LITERAL").put("expression", "1"));
    result.set("sourceExpression", knownValue("0 + 1"));
    result.put("explanation", "neutral ordered operands");
    return result;
  }

  private static ObjectNode assertion(ObjectNode result, String nature) {
    result.put("nature", nature);
    result.putArray("conditions");
    result.putArray("evidence").add(evidence());
    result.putArray("limitations").add("neutral fixture only");
    return result;
  }

  private static ObjectNode condition() {
    return J.objectNode()
        .put("expression", "neutral condition")
        .put("meaning", "neutral condition meaning")
        .set("evidence", J.arrayNode());
  }

  private static ObjectNode evidence() {
    return J.objectNode()
        .put("sourceRef", "unit-1")
        .put("quote", "neutral frozen body")
        .put("contextBefore", "")
        .put("contextAfter", "");
  }

  private static ObjectNode executionContext() {
    return J.objectNode().put("sourceRef", "unit-1").put("scopeExpression", "neutral scope");
  }

  private static ObjectNode fieldPath() {
    ObjectNode result = J.objectNode();
    result.set("context", executionContext());
    result.put("expression", "neutral.field");
    return result;
  }

  private static ObjectNode binding() {
    ObjectNode result = J.objectNode();
    result.set("context", executionContext());
    result.put("kind", "LITERAL");
    result.put("expression", "0");
    return result;
  }

  private static ObjectNode knownValue(Object value) {
    ObjectNode result = J.objectNode().put("state", "KNOWN");
    if (value instanceof Boolean booleanValue) result.put("value", booleanValue);
    else if (value instanceof JsonNode jsonValue) result.set("value", jsonValue.deepCopy());
    else result.put("value", String.valueOf(value));
    result.putNull("reason");
    return result;
  }

  private static ObjectNode unknownValue(String reason) {
    return J.objectNode().put("state", "UNKNOWN").putNull("value").put("reason", reason);
  }

  private static ObjectNode notApplicableRef(String reason) {
    return J.objectNode().put("state", "NOT_APPLICABLE").putNull("ref").put("reason", reason);
  }

  private static ObjectNode unresolvedRef(String reason) {
    return J.objectNode().put("state", "UNRESOLVED").putNull("ref").put("reason", reason);
  }

  private static ObjectNode unresolvedGuard() {
    ObjectNode result = J.objectNode().put("state", "UNRESOLVED");
    result.putArray("conditions");
    result.put("reason", "guard unavailable");
    return result;
  }

  private static ObjectNode correction(
      OntologyRecordRef target, String action, JsonNode replacement, String task) {
    ObjectNode result = J.objectNode();
    result.set("targetPriorRef", target.toJson());
    result.put("problem", "neutral correction problem");
    result.put("suggestedAction", action);
    if (replacement == null) result.putNull("replacement");
    else result.set("replacement", replacement.deepCopy());
    result.putArray("evidence").add(evidence());
    result.putArray("affectedScope").add(scopeTask(task));
    return result;
  }

  private static ObjectNode scopeTask(String task) {
    return J.objectNode().put("kind", "TASK").put("taskRef", task);
  }

  private static ObjectNode prerequisiteSnapshot(
      String task, OntologyUseKind kind, ObjectNode response, List<OntologyRecordRef> references) {
    ObjectNode snapshot = J.objectNode().put("taskRef", task).put("kind", kind.name());
    snapshot.set("response", response.deepCopy());
    snapshot.putObject("diagnostics");
    ArrayNode validReferences = snapshot.putArray("validReferences");
    references.forEach(reference -> validReferences.add(reference.toJson()));
    return snapshot;
  }

  private static OntologyUsePrerequisites.Snapshot snapshot(
      String task,
      OntologyUseKind kind,
      OntologyUseResponse response,
      OntologyRecordRef... references) {
    return new OntologyUsePrerequisites.Snapshot(
        task, kind, response, J.objectNode(), List.of(references));
  }

  private static OntologyRecordRef record(String task, String category, String path) {
    return new OntologyRecordRef(task, category, path);
  }

  private static ObjectNode refJson(String task, String category, String path) {
    return J.objectNode().put("taskRef", task).put("category", category).put("path", path);
  }

  private static OntologyUseResponse parsed(
      OntologyUseKind kind, String task, ObjectNode input, ObjectNode response) {
    return OntologyUseResponse.parse(
        bytes(response.toString()), OntologySchemaFactory.forUseTask(kind, task, input));
  }

  private static void rejects(ImmutableBytes raw, JsonNode schema) {
    assertThatThrownBy(() -> OntologyUseResponse.parse(raw, schema))
        .isInstanceOf(RuntimeException.class);
  }

  private static List<String> fieldNames(JsonNode object) {
    List<String> names = new ArrayList<>();
    object.fieldNames().forEachRemaining(names::add);
    return names;
  }

  private static List<String> expectedRootProperties(OntologyUseKind kind) {
    List<String> names = new ArrayList<>(List.of("taskRef", "kind", "unknowns", "scopeAssessment"));
    switch (kind) {
      case LOCAL -> names.addAll(List.of("ontology", "sourceObservations", "categoryDisposition"));
      case REFERENCE ->
          names.addAll(
              List.of("kindVariant", "entityChecks", "typeCorrespondences", "comparisons"));
      case COMPUTATION -> names.addAll(List.of("queryResults", "methodResults"));
      case BUSINESS_BINDING ->
          names.addAll(List.of("quantityFamilies", "comparisons", "stateEffects", "correctionRequests"));
    }
    return names;
  }

  private static ImmutableBytes bytes(String value) {
    return ImmutableBytes.copyOf(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String schemaId(OntologyUseKind kind) {
    String name =
        switch (kind) {
          case LOCAL -> "local";
          case REFERENCE -> "reference";
          case COMPUTATION -> "computation";
          case BUSINESS_BINDING -> "business-binding";
        };
    return "urn:sourceanalysis:ontology-" + name + "-response-v1";
  }
}
