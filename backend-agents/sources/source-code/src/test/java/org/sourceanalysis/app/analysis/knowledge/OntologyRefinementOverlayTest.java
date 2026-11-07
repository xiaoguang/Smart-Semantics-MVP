package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologySchemaFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** T04 behavior contract for the deterministic second-layer overlay and explicit additions. */
class OntologyRefinementOverlayTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String OVERLAY =
      "org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay";
  private static final String RESOURCE_ROOT = "/refinement-v1/";
  private static final String CANONICAL_TASK = "ontology-use-local-canonical-l";
  private static final String JOINT_TASK = "ontology-use-reference-joint-multi-subject";
  private static final String PRIVATE_ONLY_TASK =
      "ontology-use-local-00225406e979f5fa51f916256f108ce3baac34d1b9efe449f1f265829db9c197";

  @Test
  void baselineDispositionsRetainAllCandidateSourcesAndFailureWithoutAnswer() throws Exception {
    OntologyUsePublishedOutcome succeeded = typedSuccess(CANONICAL_TASK);
    OntologyUsePublishedOutcome failed = typedEndedFailure(JOINT_TASK, OntologyUseKind.REFERENCE);
    OntologyRefinementInput canonical =
        canonicalInput(
            succeeded.response().orElseThrow().toJson(), succeeded.responseFingerprint());
    OntologyRefinementInput imported =
        OntologyRefinementInput.importPrivateV2(
            canonical, new OntologyRefinementInput.ImportReceipt(privateBatchReceipt()));
    OntologyRefinementInput failedBase = withFailedCanonicalJointRecord(imported, failed);
    OntologyRefinementInput versioned =
        withPublishedStageV2(
            failedBase,
            List.of(CANONICAL_TASK, JOINT_TASK, PRIVATE_ONLY_TASK),
            List.of(CANONICAL_TASK, JOINT_TASK),
            List.of(succeeded, failed));

    ObjectNode result = OntologyRefinementOverlay.apply(versioned, List.of()).toJson();
    JsonNode dispositions = result.at("/projectionData/taskDispositions");

    assertThat(result.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-catalog-v2");
    assertThat(dispositions).hasSize(3);
    assertThat(dispositionTaskRefs(dispositions))
        .containsExactlyInAnyOrder(CANONICAL_TASK, JOINT_TASK, PRIVATE_ONLY_TASK);

    ObjectNode successDisposition = disposition(dispositions, CANONICAL_TASK);
    assertThat(successDisposition.path("publishedStatus").asText())
        .isEqualTo(succeeded.status().name());
    assertThat(successDisposition.path("answerState").asText()).isEqualTo("PRESENT");
    assertThat(successDisposition.findValuesAsText("responseFingerprint"))
        .contains(succeeded.responseFingerprint());
    assertThat(candidateIdentityKeys(successDisposition))
        .containsExactlyInAnyOrderElementsOf(
            candidateIdentityKeysForTask(failedBase, CANONICAL_TASK));
    List<String> canonicalPrivateRawPaths =
        rawPathsForTask(failedBase, CANONICAL_TASK, "PRIVATE_EXPERIMENT_V2");
    assertThat(rawPaths(successDisposition))
        .isNotEmpty()
        .containsAll(canonicalPrivateRawPaths);

    ObjectNode failureDisposition = disposition(dispositions, JOINT_TASK);
    assertThat(failureDisposition.path("publishedStatus").asText())
        .isEqualTo(failed.status().name());
    assertThat(failureDisposition.path("answerState").asText())
        .isEqualTo("MISSING_RESPONSE");
    assertThat(failureDisposition.path("answerState").asText()).isNotEqualTo("NO_LINK");
    assertThat(candidateIdentityKeys(failureDisposition))
        .containsExactlyInAnyOrderElementsOf(candidateIdentityKeysForTask(failedBase, JOINT_TASK));

    ObjectNode privateOnlyDisposition = disposition(dispositions, PRIVATE_ONLY_TASK);
    assertThat(privateOnlyDisposition.path("answerState").asText()).isEqualTo("NOT_IN_STAGE");
    assertThat(privateOnlyDisposition.has("publishedStatus")).isFalse();
    assertThat(candidateIdentityKeys(privateOnlyDisposition))
        .containsExactlyInAnyOrderElementsOf(
            candidateIdentityKeysForTask(failedBase, PRIVATE_ONLY_TASK));
    List<String> privateOnlyRawPaths =
        rawPathsForTask(failedBase, PRIVATE_ONLY_TASK, "PRIVATE_EXPERIMENT_V2");
    assertThat(rawPaths(privateOnlyDisposition))
        .isNotEmpty()
        .containsAll(privateOnlyRawPaths);
  }

  @Test
  void emptyV2OverlayUsesTwoInputSnapshotsAndKeepsTypedInputAndOutputDetached()
      throws Exception {
    OntologyUsePublishedOutcome succeeded = typedSuccess(CANONICAL_TASK);
    OntologyRefinementInput imported =
        OntologyRefinementInput.importPrivateV2(
            canonicalInput(
                succeeded.response().orElseThrow().toJson(), succeeded.responseFingerprint()),
            new OntologyRefinementInput.ImportReceipt(privateBatchReceipt()));
    OntologyRefinementInput versioned =
        withPublishedStageV2(
            withFailedCanonicalJointRecord(
                imported, typedEndedFailure(JOINT_TASK, OntologyUseKind.REFERENCE)),
            List.of(CANONICAL_TASK, JOINT_TASK, PRIVATE_ONLY_TASK),
            List.of(CANONICAL_TASK, JOINT_TASK),
            List.of(succeeded, typedEndedFailure(JOINT_TASK, OntologyUseKind.REFERENCE)));
    ObjectNode plainWire = versioned.toJson();
    OntologyRefinementInput plainInput = OntologyRefinementInput.reopen(plainWire.deepCopy());

    AtomicInteger inputRootCopies = new AtomicInteger();
    OntologyRefinementInput measuredInput =
        OntologyRefinementInput.reopen(countingRoot(plainWire, inputRootCopies));
    inputRootCopies.set(0); // Exclude the typed constructor's defensive copy from the operation.

    OntologyRefinementInput.EffectiveCatalog expected =
        OntologyRefinementOverlay.apply(plainInput, List.of());
    OntologyRefinementInput.EffectiveCatalog actual =
        OntologyRefinementOverlay.apply(measuredInput, List.of());

    assertThat(inputRootCopies.get())
        .as("one detached input snapshot per Overlay private method")
        .isEqualTo(2);
    assertThat(actual.toJson()).isEqualTo(expected.toJson());

    ObjectNode inputBeforeMutation = measuredInput.toJson();
    ObjectNode returnedInput = measuredInput.toJson();
    ((ObjectNode) returnedInput.path("records").get(0)).put("taskRef", "mutated-input");
    assertThat(measuredInput.toJson()).isEqualTo(inputBeforeMutation);

    ObjectNode outputBeforeMutation = actual.toJson();
    ObjectNode returnedOutput = actual.toJson();
    ((ObjectNode) returnedOutput.path("projectionData").path("candidateRecords").get(0))
        .put("candidateState", "MUTATED_OUTPUT");
    assertThat(actual.toJson()).isEqualTo(outputBeforeMutation);
    assertThat(measuredInput.toJson()).isEqualTo(inputBeforeMutation);
  }

  @Test
  void rawOnlyFinalTaskKeepsUnparsedEvidenceWithoutCandidate() throws Exception {
    OntologyUsePublishedOutcome succeeded = typedSuccess(CANONICAL_TASK);
    String rawBytes = "not valid json";
    ObjectNode rawArtifact =
        JSON.createObjectNode()
            .put("taskRef", PRIVATE_ONLY_TASK)
            .put("rawBytes", rawBytes)
            .put("diagnostic", "INVALID_JSON");
    ObjectNode v1 =
        canonicalInput(
                succeeded.response().orElseThrow().toJson(), succeeded.responseFingerprint())
            .toJson();
    ((ArrayNode) v1.path("rawArtifacts")).add(rawArtifact.deepCopy());

    OntologyRefinementInput input = OntologyRefinementInput.reopen(v1);
    assertThat(input.records())
        .noneMatch(record -> PRIVATE_ONLY_TASK.equals(record.path("taskRef").asText()));
    assertThat(input.toJson().path("rawArtifacts")).hasSize(1);
    assertThat(input.toJson().path("rawArtifacts").get(0)).isEqualTo(rawArtifact);

    OntologyRefinementInput versioned =
        withPublishedStageV2(input, List.of(PRIVATE_ONLY_TASK), List.of(), List.of());
    ObjectNode result = OntologyRefinementOverlay.apply(versioned, List.of()).toJson();
    JsonNode dispositions = result.at("/projectionData/taskDispositions");

    assertThat(dispositions).hasSize(1);
    ObjectNode disposition = disposition(dispositions, PRIVATE_ONLY_TASK);
    assertThat(disposition.path("answerState").asText()).isEqualTo("NOT_IN_STAGE");
    assertThat(disposition.path("candidates")).isEmpty();
    assertThat(disposition.has("publishedStatus")).isFalse();
    assertThat(disposition.path("rawArtifacts")).hasSize(1);
    assertThat(disposition.path("rawArtifacts").get(0)).isEqualTo(rawArtifact);

    ObjectNode withCanonicalRaw = v1.deepCopy();
    ObjectNode canonicalRawArtifact =
        rawArtifact.deepCopy()
            .put("taskRef", CANONICAL_TASK)
            .put("rawBytes", "different invalid json");
    ((ArrayNode) withCanonicalRaw.path("rawArtifacts")).add(canonicalRawArtifact.deepCopy());
    OntologyRefinementInput inputWithCanonicalRaw =
        OntologyRefinementInput.reopen(withCanonicalRaw);
    OntologyRefinementInput versionedWithCanonicalRaw =
        withPublishedStageV2(
            inputWithCanonicalRaw,
            List.of(PRIVATE_ONLY_TASK, CANONICAL_TASK),
            List.of(),
            List.of());
    ObjectNode twoTaskResult =
        OntologyRefinementOverlay.apply(versionedWithCanonicalRaw, List.of()).toJson();
    JsonNode twoTaskDispositions = twoTaskResult.at("/projectionData/taskDispositions");

    assertThat(twoTaskDispositions).hasSize(2);
    ObjectNode canonicalDisposition = disposition(twoTaskDispositions, CANONICAL_TASK);
    assertThat(canonicalDisposition.path("rawArtifacts")).hasSize(1);
    assertThat(canonicalDisposition.path("rawArtifacts").get(0)).isEqualTo(canonicalRawArtifact);
    assertThat(canonicalDisposition.path("candidates")).hasSize(1);
    ObjectNode canonicalCandidate = (ObjectNode) canonicalDisposition.path("candidates").get(0);
    ObjectNode canonicalRecord = null;
    for (ObjectNode record : inputWithCanonicalRaw.records()) {
      if (CANONICAL_TASK.equals(record.path("taskRef").asText())) {
        canonicalRecord = record;
        break;
      }
    }
    assertThat(canonicalRecord).isNotNull();
    assertThat(canonicalCandidate.path("rawParts")).isEqualTo(canonicalRecord.path("rawParts"));
    assertThat(canonicalCandidate.path("sourceMapRefs"))
        .isEqualTo(canonicalRecord.path("sourceMapRefs"));
    assertThat(canonicalCandidate.path("rawArtifacts")).isEmpty();

    ObjectNode privateOnlyDisposition = disposition(twoTaskDispositions, PRIVATE_ONLY_TASK);
    assertThat(privateOnlyDisposition.path("answerState").asText()).isEqualTo("NOT_IN_STAGE");
    assertThat(privateOnlyDisposition.path("candidates")).isEmpty();
    assertThat(privateOnlyDisposition.path("rawArtifacts")).hasSize(1);
    assertThat(privateOnlyDisposition.path("rawArtifacts").get(0)).isEqualTo(rawArtifact);
  }

  @Test
  void wrongNamedPreimageRejectsPatchAndKeepsOldRecord() throws Exception {
    ObjectNode base = baseline();
    ObjectNode patch = decision("PATCH_FIELDS", "properties", "prop-total");
    patch.set("before", base.path("properties").get(0).deepCopy());
    ((ObjectNode) patch.path("before")).put("meaning", "错误前像");
    patch.set("after", base.path("properties").get(0).deepCopy());
    ((ObjectNode) patch.path("after")).put("meaning", "不应写入");
    ObjectNode badSame = decision("SAME", "objects", "obj-alpha");
    badSame.put("leftKey", "obj-alpha").put("rightKey", "obj-beta");
    badSame.set("before", pairBefore(base, "obj-alpha", "obj-beta"));
    ((ObjectNode) badSame.path("before").path("left")).put("meaning", "错误同型前像");

    ObjectNode result = applyWire(base, decisions(patch, badSame));

    assertThat(record(result, "properties", "prop-total").path("meaning").asText())
        .isEqualTo("原总额");
    assertThat(result.path("objects")).hasSize(3);
    assertThat(result.path("rejectedDecisions")).hasSize(2);
    assertThat(result.path("rejectedDecisions").findValuesAsText("reasonCode"))
        .containsOnly("PREIMAGE_MISMATCH");
    assertThat(result.path("quarantined")).isEmpty();
  }

  @Test
  void evidencedSameKeepsAllSourceFacetsAndRewritesOnlyTypedIncomingEdges() throws Exception {
    ObjectNode base = baseline();
    ObjectNode same = decision("SAME", "objects", "obj-alpha");
    same.put("leftKey", "obj-alpha").put("rightKey", "obj-beta");
    same.set("before", pairBefore(base, "obj-alpha", "obj-beta"));
    same.putArray("basisRefs").add("evidence:alpha-1").add("evidence:beta-1");

    ObjectNode result = applyWire(base, decisions(same));
    ObjectNode representative = record(result, "objects", "obj-alpha");
    ArrayNode expectedFacets = JSON.createArrayNode();
    expectedFacets.addAll(
        ((ArrayNode) base.path("objects").get(0).path("sourceFacets")).deepCopy());
    expectedFacets.addAll(
        ((ArrayNode) base.path("objects").get(1).path("sourceFacets")).deepCopy());

    assertThat(result.path("objects")).hasSize(2);
    assertThat(recordOrNull(result, "objects", "obj-beta")).isNull();
    assertThat(representative.path("sourceFacets")).isEqualTo(expectedFacets);
    assertThat(representative.path("meaning").asText())
        .isEqualTo("alpha meaning mentions obj-beta only as free text");
    assertThat(record(result, "links", "link-to-beta").path("to").asText())
        .isEqualTo("obj-alpha");
    assertThat(record(result, "links", "link-good").path("meaning").asText())
        .isEqualTo("independent sibling link");
  }

  @Test
  void evidencedSameRewritesActualBusinessViewTypedFieldsWithoutRecursiveReplacement()
      throws Exception {
    ObjectNode base = baseline();
    ObjectNode same = decision("SAME", "objects", "obj-alpha");
    same.put("leftKey", "obj-alpha").put("rightKey", "obj-beta");
    same.set("before", pairBefore(base, "obj-alpha", "obj-beta"));
    same.putArray("basisRefs").add("evidence:alpha-1").add("evidence:beta-1");

    ObjectNode result = applyWire(base, decisions(same));

    assertThat(recordOrNull(result, "objects", "obj-beta")).isNull();
    ObjectNode representative = record(result, "objects", "obj-alpha");
    assertThat(representative.path("sourceFacets"))
        .isEqualTo(expectedFacets(base, "obj-alpha", "obj-beta"));
    assertThat(representative.path("meaning").asText())
        .isEqualTo(base.path("objects").get(0).path("meaning").asText());
    assertThat(representative.path("notes").asText())
        .isEqualTo(base.path("objects").get(0).path("notes").asText());
    assertThat(representative.path("originalSnapshot"))
        .isEqualTo(base.path("objects").get(0).path("originalSnapshot"));
    ArrayNode expectedNestedProperties = JSON.createArrayNode();
    expectedNestedProperties.addAll(
        ((ArrayNode) base.path("objects").get(0).path("properties")).deepCopy());
    expectedNestedProperties.addAll(
        ((ArrayNode) base.path("objects").get(1).path("properties")).deepCopy());
    assertThat(representative.path("properties")).isEqualTo(expectedNestedProperties);
    assertThat(representative.path("properties").findValuesAsText("key"))
        .contains("nested-beta-property");
    assertThat(representative.path("properties").findValuesAsText("meaning"))
        .contains("SYNTHETIC nested property mentions obj-beta");

    assertThat(record(result, "measures", "measure-owners").path("owners"))
        .isEqualTo(textArray("obj-alpha", "obj-gamma"));
    assertThat(record(result, "metrics", "metric-owners").path("owners"))
        .isEqualTo(textArray("obj-gamma", "obj-alpha"));
    assertThat(record(result, "actions", "action-owners").path("owners"))
        .isEqualTo(textArray("obj-alpha", "obj-gamma"));
    assertThat(record(result, "rules", "rule-applies").path("appliesTo"))
        .isEqualTo(textArray("obj-gamma", "obj-alpha"));
    assertThat(record(result, "effects", "effect-targets").path("targets"))
        .isEqualTo(textArray("obj-alpha", "obj-gamma"));

    for (String[] target :
        new String[][] {
          {"measures", "measure-owners"},
          {"metrics", "metric-owners"},
          {"actions", "action-owners"},
          {"rules", "rule-applies"},
          {"effects", "effect-targets"}
        }) {
      assertThat(record(result, target[0], target[1]).path("sourceFacets"))
          .isEqualTo(record(base, target[0], target[1]).path("sourceFacets"));
      assertThat(record(result, target[0], target[1]).path("meaning").asText())
          .isEqualTo(record(base, target[0], target[1]).path("meaning").asText());
      assertThat(record(result, target[0], target[1]).path("arbitraryRef").asText())
          .isEqualTo("obj-beta");
    }
    assertThat(record(result, "metrics", "metric-owners").path("operands"))
        .isEqualTo(record(base, "metrics", "metric-owners").path("operands"));
    assertThat(record(result, "links", "link-good").path("meaning").asText())
        .isEqualTo("independent sibling link");
  }

  @Test
  void differentConflictBlocksSameMergeAndLeavesBothObjects() throws Exception {
    ObjectNode base = baseline();
    ObjectNode same = decision("SAME", "objects", "obj-alpha");
    same.put("leftKey", "obj-alpha").put("rightKey", "obj-beta");
    same.set("before", pairBefore(base, "obj-alpha", "obj-beta"));
    same.putArray("basisRefs").add("evidence:alpha-1").add("evidence:beta-1");
    ObjectNode different = decision("DIFFERENT", "objects", "obj-alpha");
    different.put("leftKey", "obj-alpha").put("rightKey", "obj-beta");
    different.set("before", pairBefore(base, "obj-alpha", "obj-beta"));
    different.putArray("basisRefs").add("evidence:alpha-1").add("evidence:beta-1");

    ObjectNode result = applyWire(base, decisions(same, different));

    assertThat(result.path("objects")).hasSize(3);
    assertThat(record(result, "objects", "obj-alpha").path("sourceFacets")).isEqualTo(
        base.path("objects").get(0).path("sourceFacets"));
    assertThat(record(result, "objects", "obj-beta").path("sourceFacets")).isEqualTo(
        base.path("objects").get(1).path("sourceFacets"));
    assertThat(result.path("rejectedDecisions").findValuesAsText("reasonCode"))
        .contains("SAME_DIFFERENT_CONFLICT");
  }

  @Test
  void ownerMoveUsesTypedOwnerAndBadMetricOperandsKeepOrderedOriginal() throws Exception {
    ObjectNode base = baseline();
    ObjectNode move = decision("MOVE_OWNER", "properties", "prop-total");
    move.put("ownerBefore", "obj-alpha").put("ownerAfter", "obj-gamma");
    move.set("before", base.path("properties").get(0).deepCopy());
    ObjectNode metricPatch = decision("PATCH_FIELDS", "metrics", "metric-net");
    metricPatch.set("before", base.path("metrics").get(0).deepCopy());
    ObjectNode metricAfter = base.path("metrics").get(0).deepCopy();
    metricAfter.putArray("operands").add("obj-gamma").add("measure-tax");
    metricPatch.set("after", metricAfter);

    ObjectNode result = applyWire(base, decisions(move, metricPatch));

    assertThat(record(result, "properties", "prop-total").path("ownerRef").asText())
        .isEqualTo("obj-gamma");
    assertThat(record(result, "metrics", "metric-net").path("operands"))
        .isEqualTo(base.path("metrics").get(0).path("operands"));
    assertThat(result.path("rejectedDecisions").findValuesAsText("reasonCode"))
        .anyMatch(code -> code.contains("OPERAND"));
    assertThat(result.path("quarantined")).isEmpty();
  }

  @Test
  void ownerMoveUsesExplicitOwnerArrayFieldsAndPreservesOtherOwnersAndOperands() throws Exception {
    ObjectNode base = baseline();
    ObjectNode measureMove = decision("MOVE_OWNER", "measures", "measure-owners");
    measureMove.put("ownerField", "owners");
    measureMove.putArray("ownerBefore").add("obj-beta").add("obj-gamma");
    measureMove.putArray("ownerAfter").add("obj-alpha").add("obj-gamma");
    measureMove.set("before", record(base, "measures", "measure-owners").deepCopy());

    ObjectNode metricMove = decision("MOVE_OWNER", "metrics", "metric-owners");
    metricMove.put("ownerField", "owners");
    metricMove.putArray("ownerBefore").add("obj-gamma").add("obj-beta");
    metricMove.putArray("ownerAfter").add("obj-gamma").add("obj-alpha");
    metricMove.set("before", record(base, "metrics", "metric-owners").deepCopy());

    ObjectNode actionMove = decision("MOVE_OWNER", "actions", "action-owners");
    actionMove.put("ownerField", "owners");
    actionMove.putArray("ownerBefore").add("obj-beta").add("obj-gamma");
    actionMove.putArray("ownerAfter").add("obj-alpha").add("obj-gamma");
    actionMove.set("before", record(base, "actions", "action-owners").deepCopy());

    ObjectNode ruleMove = decision("MOVE_OWNER", "rules", "rule-applies");
    ruleMove.put("ownerField", "appliesTo");
    ruleMove.putArray("ownerBefore").add("obj-gamma").add("obj-beta");
    ruleMove.putArray("ownerAfter").add("obj-gamma").add("obj-alpha");
    ruleMove.set("before", record(base, "rules", "rule-applies").deepCopy());

    ObjectNode result = applyWire(base, decisions(measureMove, metricMove, actionMove, ruleMove));

    assertThat(record(result, "measures", "measure-owners").path("owners"))
        .isEqualTo(textArray("obj-alpha", "obj-gamma"));
    assertThat(record(result, "metrics", "metric-owners").path("owners"))
        .isEqualTo(textArray("obj-gamma", "obj-alpha"));
    assertThat(record(result, "actions", "action-owners").path("owners"))
        .isEqualTo(textArray("obj-alpha", "obj-gamma"));
    assertThat(record(result, "rules", "rule-applies").path("appliesTo"))
        .isEqualTo(textArray("obj-gamma", "obj-alpha"));
    assertThat(record(result, "metrics", "metric-owners").path("operands"))
        .isEqualTo(record(base, "metrics", "metric-owners").path("operands"));
    assertThat(result.path("rejectedDecisions")).isEmpty();
    assertThat(result.path("quarantined")).isEmpty();
  }

  @Test
  void addRecordAddsDependencyOrderedObjectPropertyAndMeasureWithoutOverwritingExistingKey()
      throws Exception {
    ObjectNode base = baseline();
    ObjectNode addedObject = syntheticRecord(
        "obj-added", "SYNTHETIC added object", "evidence:add-object");
    addedObject.putArray("properties");
    ObjectNode addedProperty = syntheticRecord(
        "prop-added", "SYNTHETIC added property", "evidence:add-property");
    addedProperty.put("ownerRef", "obj-added").put("valueType", "TEXT");
    ObjectNode addedMeasure = syntheticRecord(
        "measure-added", "SYNTHETIC added measure", "evidence:add-measure");
    addedMeasure.putArray("owners").add("obj-added");
    addedMeasure.put("quantityKind", "MONETARY_AMOUNT");
    ObjectNode duplicateAfter = syntheticRecord(
        "obj-alpha", "SYNTHETIC duplicate object", "evidence:add-object");
    ObjectNode duplicateObject = addRecordDecision(
        "objects", "obj-alpha", duplicateAfter, "evidence:add-object");

    ObjectNode result = applyWire(
        base,
        decisions(
            addRecordDecision("objects", "obj-added", addedObject, "evidence:add-object"),
            addRecordDecision("properties", "prop-added", addedProperty, "evidence:add-property"),
            addRecordDecision("measures", "measure-added", addedMeasure, "evidence:add-measure"),
            duplicateObject));

    assertThat(record(result, "objects", "obj-added").path("sourceFacets"))
        .isEqualTo(addedObject.path("sourceFacets"));
    assertThat(record(result, "properties", "prop-added").path("ownerRef").asText())
        .isEqualTo("obj-added");
    assertThat(record(result, "properties", "prop-added").path("sourceFacets"))
        .isEqualTo(addedProperty.path("sourceFacets"));
    assertThat(record(result, "measures", "measure-added").path("owners"))
        .isEqualTo(textArray("obj-added"));
    assertThat(record(result, "measures", "measure-added").path("sourceFacets"))
        .isEqualTo(addedMeasure.path("sourceFacets"));
    assertThat(record(result, "objects", "obj-alpha"))
        .isEqualTo(record(base, "objects", "obj-alpha"));
    assertThat(record(result, "objects", "obj-gamma"))
        .isEqualTo(record(base, "objects", "obj-gamma"));
    assertThat(record(result, "links", "link-good"))
        .isEqualTo(record(base, "links", "link-good"));
    assertThat(result.path("verifiedSourceReceipts"))
        .isEqualTo(base.path("verifiedSourceReceipts"));
    assertThat(result.path("rejectedDecisions").findValuesAsText("reasonCode"))
        .contains("DUPLICATE_KEY");
  }

  @Test
  void badAddRecordsRejectOnlyTheirOwnInvalidDependenciesAndKeepIndependentAddition() throws Exception {
    ObjectNode base = baseline();
    ObjectNode independentObject = syntheticRecord(
        "obj-independent", "SYNTHETIC independent added object", "evidence:add-independent");
    ObjectNode unknownBasisProperty = syntheticRecord(
        "prop-unknown-basis", "SYNTHETIC unknown basis property", "evidence:add-unregistered");
    unknownBasisProperty.put("ownerRef", "obj-alpha").put("valueType", "TEXT");
    ObjectNode unknownBasis = addRecordDecision(
        "properties", "prop-unknown-basis", unknownBasisProperty, "evidence:add-unregistered");
    unknownBasis
        .putObject("verifiedSourceReceipt")
        .put("basisRef", "evidence:add-unregistered")
        .put("verification", "CONTINUOUS_RAW_MATCH");
    ObjectNode duplicateAfter = syntheticRecord(
        "obj-alpha", "SYNTHETIC duplicate object", "evidence:add-object");
    ObjectNode duplicateObject = addRecordDecision(
        "objects", "obj-alpha", duplicateAfter, "evidence:add-object");
    ObjectNode missingOwnerMeasure = syntheticRecord(
        "measure-missing-owner", "SYNTHETIC measure with missing owner", "evidence:add-measure");
    missingOwnerMeasure.putArray("owners").add("obj-missing");
    missingOwnerMeasure.put("quantityKind", "MONETARY_AMOUNT");
    ObjectNode mismatchedAfter = syntheticRecord(
        "obj-mismatched-after", "SYNTHETIC mismatched ADD key", "evidence:add-independent");
    ObjectNode mismatchedKey = addRecordDecision(
        "objects", "obj-mismatched-target", mismatchedAfter, "evidence:add-independent");
    ObjectNode unsupportedAfter = syntheticRecord(
        "unsupported-added", "SYNTHETIC unsupported ADD category", "evidence:add-independent");
    ObjectNode unsupportedKind = addRecordDecision(
        "unsupported", "unsupported-added", unsupportedAfter, "evidence:add-independent");

    ObjectNode result = applyWire(
        base,
        decisions(
            unknownBasis,
            duplicateObject,
            addRecordDecision(
                "measures", "measure-missing-owner", missingOwnerMeasure, "evidence:add-measure"),
            addRecordDecision(
                "objects", "obj-independent", independentObject, "evidence:add-independent"),
            mismatchedKey,
            unsupportedKind));

    assertThat(record(result, "objects", "obj-independent").path("sourceFacets"))
        .isEqualTo(independentObject.path("sourceFacets"));
    assertThat(recordOrNull(result, "properties", "prop-unknown-basis")).isNull();
    assertThat(recordOrNull(result, "measures", "measure-missing-owner")).isNull();
    assertThat(recordOrNull(result, "objects", "obj-mismatched-after")).isNull();
    assertThat(result.path("unsupported").isMissingNode()).isTrue();
    assertThat(record(result, "objects", "obj-alpha"))
        .isEqualTo(record(base, "objects", "obj-alpha"));
    assertThat(record(result, "links", "link-good"))
        .isEqualTo(record(base, "links", "link-good"));
    assertThat(result.path("verifiedSourceReceipts"))
        .isEqualTo(base.path("verifiedSourceReceipts"));
    assertThat(result.path("rejectedDecisions").findValuesAsText("reasonCode"))
        .contains("UNKNOWN_BASIS_REF", "DUPLICATE_KEY", "INVALID_OWNER_REFERENCE");
    assertThat(result.path("rejectedDecisions").findValuesAsText("decisionId"))
        .contains("add-objects-obj-mismatched-target", "add-unsupported-unsupported-added");
  }

  @Test
  void explicitIsolationUsesTypedDependenciesAndKeepsCorrectSibling() throws Exception {
    ObjectNode base = baseline();
    ObjectNode isolate = decision("ISOLATE", "properties", "prop-bad");
    isolate.set("before", record(base, "properties", "prop-bad").deepCopy());
    isolate.putArray("basisRefs").add("evidence:prop-bad");
    isolate.putArray("reasons").add("source facet contradiction");
    isolate.putArray("dependsOn").add("link-good");

    ObjectNode result = applyWire(base, decisions(isolate));

    assertThat(result.path("quarantined").findValuesAsText("key"))
        .containsExactlyInAnyOrder("prop-bad", "link-dependent-bad");
    assertThat(recordOrNull(result, "properties", "prop-bad")).isNull();
    assertThat(recordOrNull(result, "links", "link-dependent-bad")).isNull();
    assertThat(record(result, "properties", "prop-good").path("meaning").asText())
        .isEqualTo("independent correct property");
    assertThat(record(result, "links", "link-good").path("meaning").asText())
        .isEqualTo("independent sibling link");
  }

  @Test
  void sameNameWithoutExplicitDecisionDoesNotMergeObjects() throws Exception {
    ObjectNode base = baseline();

    ObjectNode result = applyWire(base, decisions());

    assertThat(result.path("objects")).hasSize(3);
    assertThat(record(result, "objects", "obj-alpha").path("name").asText())
        .isEqualTo("同名业务对象");
    assertThat(record(result, "objects", "obj-beta").path("name").asText())
        .isEqualTo("同名业务对象");
    assertThat(record(result, "objects", "obj-alpha").path("sourceFacets"))
        .isEqualTo(base.path("objects").get(0).path("sourceFacets"));
    assertThat(record(result, "objects", "obj-beta").path("sourceFacets"))
        .isEqualTo(base.path("objects").get(1).path("sourceFacets"));
  }

  @Test
  void unknownBasisRefRejectsDecisionAndKeepsOldRecord() throws Exception {
    ObjectNode base = baseline();
    ObjectNode patch = decision("PATCH_FIELDS", "properties", "prop-good");
    patch.set("before", record(base, "properties", "prop-good").deepCopy());
    ObjectNode after = record(base, "properties", "prop-good").deepCopy();
    after.put("meaning", "不应写入");
    patch.set("after", after);
    patch.putArray("basisRefs").add("evidence:unknown-basis");

    ObjectNode result = applyWire(base, decisions(patch));

    assertThat(record(result, "properties", "prop-good"))
        .isEqualTo(record(base, "properties", "prop-good"));
    assertThat(result.path("rejectedDecisions").findValuesAsText("reasonCode"))
        .anyMatch(code -> code.contains("BASIS"));
    assertThat(result.path("quarantined")).isEmpty();
  }

  @Test
  void transitiveSameChainCannotOverrideDifferentConstraint() throws Exception {
    ObjectNode base = baseline();
    ObjectNode sameAlphaBeta = decision("SAME", "objects", "obj-alpha");
    sameAlphaBeta.put("leftKey", "obj-alpha").put("rightKey", "obj-beta");
    sameAlphaBeta.set("before", pairBefore(base, "obj-alpha", "obj-beta"));
    sameAlphaBeta.putArray("basisRefs").add("evidence:alpha-1").add("evidence:beta-1");

    ObjectNode sameBetaGamma = decision("SAME", "objects", "obj-beta");
    sameBetaGamma.put("leftKey", "obj-beta").put("rightKey", "obj-gamma");
    sameBetaGamma.set("before", pairBefore(base, "obj-beta", "obj-gamma"));
    sameBetaGamma.putArray("basisRefs").add("evidence:beta-1").add("evidence:gamma-1");

    ObjectNode differentAlphaGamma = decision("DIFFERENT", "objects", "obj-alpha");
    differentAlphaGamma.put("leftKey", "obj-alpha").put("rightKey", "obj-gamma");
    differentAlphaGamma.set("before", pairBefore(base, "obj-alpha", "obj-gamma"));
    differentAlphaGamma.putArray("basisRefs").add("evidence:alpha-1").add("evidence:gamma-1");

    ObjectNode result =
        applyWire(base, decisions(sameAlphaBeta, sameBetaGamma, differentAlphaGamma));

    assertThat(result.path("objects")).hasSize(3);
    for (int index = 0; index < 3; index++) {
      assertThat(result.path("objects").get(index).path("sourceFacets"))
          .isEqualTo(base.path("objects").get(index).path("sourceFacets"));
    }
    assertThat(result.path("rejectedDecisions").findValuesAsText("reasonCode"))
        .contains("SAME_DIFFERENT_CONFLICT");
  }

  @Test
  void sourceEvidenceStaysUnreviewedWhenTheQuoteBelongsToAnotherRegisteredBlock() throws Exception {
    ObjectNode material = readJson("material-quotes.json");
    ObjectNode actualInput = JSON.createObjectNode();
    actualInput
        .putArray("bodyStore")
        .addObject()
        .put("bodyRef", "B-quote~1")
        .put("originalBodyRef", "B-quote")
        .put("language", "JAVASCRIPT")
        .put("text", "const x='same';");
    actualInput
        .withArray("bodyStore")
        .addObject()
        .put("bodyRef", "B-quote~2")
        .put("originalBodyRef", "B-quote")
        .put("language", "JAVASCRIPT")
        .put("text", "\nconst y='same';");
    ObjectNode sourceMap = (ObjectNode) material.path("sourceMap").deepCopy();
    ((ObjectNode) sourceMap.path("readingBlocks").get(0)).put("bodyRef", "B-quote~1");
    ((ObjectNode) sourceMap.path("readingBlocks").get(1)).put("bodyRef", "B-quote~2");
    ObjectNode firstUnit = actualInput.putArray("sourceUnits").addObject();
    firstUnit
        .put("unitRef", "S-quote-first")
        .put("role", "FUNCTION")
        .putArray("useRefs")
        .add("U-first");
    firstUnit.putArray("selectionRefs");
    firstUnit
        .putArray("blocks")
        .addObject()
        .put("blockRef", "part-1")
        .put("bodyRef", "B-quote~1");
    ObjectNode secondUnit = actualInput.withArray("sourceUnits").addObject();
    secondUnit
        .put("unitRef", "S-quote-second")
        .put("role", "FUNCTION")
        .putArray("useRefs")
        .add("U-second");
    secondUnit.putArray("selectionRefs");
    secondUnit
        .putArray("blocks")
        .addObject()
        .put("blockRef", "part-2")
        .put("bodyRef", "B-quote~2");
    ObjectNode task = readJson("material-wire.json").path("buildTask").deepCopy();
    task.put("taskKey", "overlay-quote-block-boundary");
    ArrayNode sourceMenu = task.putArray("sourceMenu");
    sourceMenu
        .addObject()
        .put("shortKey", "A")
        .put("sourceTaskRef", "task-local-shared")
        .put("sourceKey", "source-basis:quote-fixture")
        .put("sourceRef", "S-quote-first")
        .put("blockRef", "part-1");
    sourceMenu
        .addObject()
        .put("shortKey", "B")
        .put("sourceTaskRef", "task-local-shared")
        .put("sourceKey", "source-basis:quote-fixture")
        .put("sourceRef", "S-quote-second")
        .put("blockRef", "part-2");

    OntologyRefinementInput.PreparedRead prepared =
        OntologyRefinementMaterial.prepareActual(
            actualInput,
            sourceMap,
            new OntologyRefinementInput.Task(task));
    ObjectNode response = schemaValue(prepared.schema());
    response.put("taskKey", prepared.request().taskId());
    ArrayNode objects = (ArrayNode) response.path("objects");
    ObjectNode generated =
        (ObjectNode) schemaValueNode(prepared.schema().at("/properties/objects/items"));
    objects.add(generated);
    generated
        .put("key", "quote.probe")
        .put("name", "订单")
        .put("meaning", "候选对象");
    generated
        .putArray("support")
        .addObject()
        .put("sourceKey", "A")
        .put("quote", "const y='same';");

    ObjectNode readingWire = JSON.createObjectNode();
    readingWire.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    readingWire.put("taskKey", prepared.request().taskId());
    readingWire.put("kind", prepared.request().taskKind());
    readingWire.set("request", requestReceipt(prepared.request()));
    readingWire.putNull("rawResponse");
    readingWire.set("response", response);
    readingWire.putArray("diagnostics");
    readingWire
        .putObject("metadata")
        .set("sourceMap", material.path("sourceMap").deepCopy());

    OntologyRefinementInput input = canonicalInput();
    OntologyRefinementInput.EffectiveCatalog baseline =
        effectiveCatalog(readJson("refined-effective-catalog.json"), input);
    OntologyRefinementInput.EffectiveCatalog result =
        OntologyRefinementOverlay.apply(
            input, baseline, List.of(new OntologyRefinementInput.ReadingResult(readingWire)));
    ObjectNode candidate = record(result.toJson(), "objects", "quote.probe");

    assertThat(
            OntologyRefinementMaterial.locateQuote(
                (ObjectNode) material.path("sourceMap").deepCopy(),
                "const y='same';",
                "S-quote-second#part-2"))
        .hasSize(1);
    assertThat(candidate.path("sourceReviewState").asText()).isEqualTo("UNREVIEWED");
    assertThat(candidate.path("sourceReviewed").asBoolean()).isFalse();
    assertThat(candidate.path("sourceReview").path("state").asText()).isEqualTo("UNREVIEWED");
    assertThat(result.toJson().path("issues").findValuesAsText("reasonCode"))
        .contains("SOURCE_EVIDENCE_REGISTERED_BLOCK_MISMATCH");
  }

  @Test
  void responseLocalKeyCollisionGetsStableTaskScopedAddressAndRewritesOnlyTypedEdges()
      throws Exception {
    OntologyRefinementInput input = canonicalInput();
    OntologyRefinementInput.EffectiveCatalog baseline =
        effectiveCatalog(readJson("refined-effective-catalog.json"), input);
    OntologyRefinementInput.ReadingResult reading =
        collisionReading("overlay-key-collision");

    ObjectNode first =
        OntologyRefinementOverlay.apply(input, baseline, List.of(reading)).toJson();
    ObjectNode replay =
        OntologyRefinementOverlay.apply(input, baseline, List.of(reading)).toJson();

    ObjectNode historical = record(first, "objects", "object-item");
    assertThat(historical).isEqualTo(record(baseline.toJson(), "objects", "object-item"));
    ObjectNode generated = null;
    for (JsonNode value : first.path("objects")) {
      if ("new generated object mentions object-item".equals(value.path("meaning").asText())) {
        generated = (ObjectNode) value;
        break;
      }
    }
    assertThat(generated).isNotNull();
    String remappedKey = generated.path("key").asText();
    assertThat(remappedKey)
        .as("a response-local collision must not adopt the unrelated historical identity")
        .isNotEqualTo("object-item");
    assertThat(record(first, "relations", "relation-generated").path("to").asText())
        .isEqualTo(remappedKey);
    assertThat(record(first, "relations", "relation-document-item"))
        .isEqualTo(record(baseline.toJson(), "relations", "relation-document-item"));
    assertThat(generated.path("meaning").asText())
        .isEqualTo("new generated object mentions object-item");
    assertThat(generated.path("sourceReview").path("receipts").get(0).path("quote").asText())
        .isEqualTo("const x='same';");
    assertThat(replay).isEqualTo(first);
  }

  @Test
  void generatedRelationCollisionDoesNotMakeItsAddressAValidOwner() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    OntologyRefinementInput.EffectiveCatalog baseline =
        effectiveCatalog(readJson("refined-effective-catalog.json"), input);
    ObjectNode wire = collisionReading("overlay-typed-owner-collision").toJson();
    ObjectNode response = (ObjectNode) wire.path("response");
    ((ArrayNode) response.path("objects")).remove(0);

    ArrayNode links = (ArrayNode) response.path("links");
    ObjectNode relation = (ObjectNode) links.get(0);
    relation
        .put("key", "object-item")
        .put("from", "generated.target")
        .put("to", "generated.target");
    ObjectNode ownerProbe = relation.deepCopy();
    ownerProbe.put("key", "owner-probe").putArray("owners").add("object-item");
    links.add(ownerProbe);

    ObjectNode result =
        OntologyRefinementOverlay.apply(
                input,
                baseline,
                List.of(new OntologyRefinementInput.ReadingResult(wire)))
            .toJson();

    assertThat(record(result, "objects", "object-item"))
        .isEqualTo(record(baseline.toJson(), "objects", "object-item"));
    assertThat(result.path("relations"))
        .anySatisfy(
            value -> {
              assertThat(value.path("meaning").asText())
                  .isEqualTo("typed edge to the new response-local record");
              assertThat(value.path("from").asText()).isEqualTo("generated.target");
              assertThat(value.path("to").asText()).isEqualTo("generated.target");
            });
    assertThat(result.path("relations").findValuesAsText("key")).doesNotContain("owner-probe");
    assertThat(result.path("isolated"))
        .anySatisfy(
            value -> {
              assertThat(value.path("record").path("key").asText()).isEqualTo("owner-probe");
              assertThat(value.path("isolationReason").asText()).isEqualTo("UNKNOWN_TYPED_OWNER");
            });
  }

  @Test
  void selfOwnedObjectsMaterializeBeforeTypedLinkAndSurviveResponseLocalRemapping()
      throws Exception {
    OntologyRefinementInput input = canonicalInput();
    OntologyRefinementInput.EffectiveCatalog baseline =
        effectiveCatalog(readJson("refined-effective-catalog.json"), input);
    ObjectNode wire = collisionReading("overlay-self-owner-positive").toJson();
    ObjectNode response = (ObjectNode) wire.path("response");
    ArrayNode objects = (ArrayNode) response.path("objects");
    ((ObjectNode) objects.get(0))
        .put("key", "object-item")
        .putArray("owners")
        .add("object-item");
    ((ObjectNode) objects.get(1))
        .put("key", "fresh-beta")
        .putArray("owners")
        .add("fresh-beta");
    ObjectNode link = (ObjectNode) response.path("links").get(0);
    link.put("from", "object-item").put("to", "fresh-beta");

    ObjectNode result =
        OntologyRefinementOverlay.apply(
                input,
                baseline,
                List.of(new OntologyRefinementInput.ReadingResult(wire)))
            .toJson();

    String remappedKey =
        "response-local:overlay-self-owner-positive:objects:object-item";
    ObjectNode remapped = record(result, "objects", remappedKey);
    ObjectNode freshBeta = record(result, "objects", "fresh-beta");
    for (ObjectNode candidate : List.of(remapped, freshBeta)) {
      assertThat(candidate.path("candidateState").asText()).isEqualTo("CANDIDATE");
      assertThat(candidate.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
      assertThat(candidate.path("formalState").asText()).isEqualTo("NOT_FORMALLY_ADMITTED");
    }
    assertThat(record(result, "relations", "relation-generated").path("from").asText())
        .isEqualTo(remappedKey);
    assertThat(record(result, "relations", "relation-generated").path("to").asText())
        .isEqualTo("fresh-beta");
    assertThat(record(result, "objects", "object-item"))
        .isEqualTo(record(baseline.toJson(), "objects", "object-item"));
    assertThat(result.path("isolated")).isEmpty();
    assertThat(result.path("issues").findValuesAsText("reasonCode"))
        .doesNotContain(
            "UNKNOWN_TYPED_OWNER", "UNKNOWN_TYPED_ENDPOINT", "UNMATERIALIZED_TYPED_ENDPOINT");
  }

  @Test
  void nonObjectSelfOwnerUnknownOwnerAndMissingEndpointStayIsolatedWithValidSiblings()
      throws Exception {
    OntologyRefinementInput input = canonicalInput();
    OntologyRefinementInput.EffectiveCatalog baseline =
        effectiveCatalog(readJson("refined-effective-catalog.json"), input);
    ObjectNode wire =
        collisionReading("overlay-self-owner-negative", "objects", "links", "measures").toJson();
    ObjectNode response = (ObjectNode) wire.path("response");
    ArrayNode objects = (ArrayNode) response.path("objects");
    ((ObjectNode) objects.get(0))
        .put("key", "fresh-alpha")
        .putArray("owners")
        .add("fresh-alpha");
    ((ObjectNode) objects.get(1))
        .put("key", "fresh-beta")
        .putArray("owners")
        .add("fresh-beta");

    ObjectNode mismatchedOwner = ((ObjectNode) objects.get(0)).deepCopy();
    mismatchedOwner.put("key", "mismatched-owner").putArray("owners").add("measure-self");
    objects.add(mismatchedOwner);
    ObjectNode unknownOwner = ((ObjectNode) objects.get(0)).deepCopy();
    unknownOwner
        .put("key", "unknown-owner")
        .putArray("owners")
        .add("unknown-owner")
        .add("missing-owner");
    objects.add(unknownOwner);

    ArrayNode links = (ArrayNode) response.path("links");
    ObjectNode validLink = (ObjectNode) links.get(0);
    validLink.put("from", "fresh-alpha").put("to", "fresh-beta");
    ObjectNode missingEndpoint = validLink.deepCopy();
    missingEndpoint.put("key", "link-missing").put("to", "missing-endpoint");
    links.add(missingEndpoint);

    ObjectNode nonObjectSelfOwner = responseRecordTemplate(wire, "measures");
    nonObjectSelfOwner
        .put("key", "measure-self")
        .put("name", "measure-self")
        .put("meaning", "SYNTHETIC non-object self owner")
        .putArray("owners")
        .add("measure-self");
    addSyntheticSupport(nonObjectSelfOwner);
    ((ArrayNode) response.path("measures")).add(nonObjectSelfOwner);

    ObjectNode result =
        OntologyRefinementOverlay.apply(
                input,
                baseline,
                List.of(new OntologyRefinementInput.ReadingResult(wire)))
            .toJson();

    assertThat(record(result, "objects", "fresh-alpha").path("candidateState").asText())
        .isEqualTo("CANDIDATE");
    assertThat(record(result, "objects", "fresh-beta").path("candidateState").asText())
        .isEqualTo("CANDIDATE");
    assertThat(record(result, "relations", "relation-generated").path("from").asText())
        .isEqualTo("fresh-alpha");
    assertThat(record(result, "relations", "relation-generated").path("to").asText())
        .isEqualTo("fresh-beta");
    assertThat(record(result, "objects", "object-item"))
        .isEqualTo(record(baseline.toJson(), "objects", "object-item"));
    assertThat(record(result, "relations", "relation-document-item"))
        .isEqualTo(record(baseline.toJson(), "relations", "relation-document-item"));
    assertThat(recordOrNull(result, "measures", "measure-self")).isNull();
    assertThat(recordOrNull(result, "relations", "link-missing")).isNull();
    assertThat(result.path("isolated").findValuesAsText("key"))
        .containsExactlyInAnyOrder(
            "mismatched-owner", "unknown-owner", "link-missing", "measure-self");
    assertThat(result.path("isolated").findValuesAsText("isolationReason"))
        .contains("UNKNOWN_TYPED_OWNER", "UNKNOWN_TYPED_ENDPOINT");
  }

  @Test
  void duplicateGeneratedKeyWithinOneAnswerIsRejectedWithoutMergingRecords() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    OntologyRefinementInput.EffectiveCatalog baseline =
        effectiveCatalog(readJson("refined-effective-catalog.json"), input);
    ObjectNode wire = collisionReading("overlay-duplicate-generated").toJson();
    ArrayNode objects = (ArrayNode) wire.path("response").path("objects");
    objects.add(objects.get(1).deepCopy());

    ObjectNode result =
        OntologyRefinementOverlay.apply(
                input,
                baseline,
                List.of(new OntologyRefinementInput.ReadingResult(wire)))
            .toJson();

    assertThat(result.path("objects").findValuesAsText("key"))
        .doesNotHaveDuplicates();
    assertThat(result.path("isolated")).anySatisfy(
        value ->
            assertThat(value.path("record").path("key").asText())
                .isEqualTo("generated.target"));
    assertThat(result.path("issues").findValuesAsText("reasonCode"))
        .contains("DUPLICATE_GENERATED_KEY");
  }

  @Test
  void generatedKeyAmbiguousWithCandidateMenuIsRejectedRatherThanMerged() throws Exception {
    OntologyRefinementInput input = canonicalInput();
    OntologyRefinementInput.EffectiveCatalog baseline =
        effectiveCatalog(readJson("refined-effective-catalog.json"), input);
    ObjectNode wire = collisionReading("overlay-candidate-key-collision").toJson();
    ObjectNode response = (ObjectNode) wire.path("response");
    ((ObjectNode) response.path("objects").get(0)).put("key", "entity.order");
    ((ObjectNode) response.path("links").get(0)).put("to", "entity.order");

    ObjectNode result =
        OntologyRefinementOverlay.apply(
                input,
                baseline,
                List.of(new OntologyRefinementInput.ReadingResult(wire)))
            .toJson();

    assertThat(recordOrNull(result, "objects", "entity.order")).isNull();
    assertThat(result.path("isolated")).anySatisfy(
        value ->
            assertThat(value.path("record").path("key").asText()).isEqualTo("entity.order"));
  }

  private static OntologyRefinementInput.ReadingResult collisionReading(String taskKey)
      throws IOException {
    return collisionReading(taskKey, "objects", "links");
  }

  private static OntologyRefinementInput.ReadingResult collisionReading(
      String taskKey, String... recordKinds) throws IOException {
    ObjectNode material = readJson("material-quotes.json");
    ObjectNode actualInput = JSON.createObjectNode();
    actualInput
        .putArray("bodyStore")
        .addObject()
        .put("bodyRef", "B-quote~1")
        .put("originalBodyRef", "B-quote")
        .put("language", "JAVASCRIPT")
        .put("text", "const x='same';");
    actualInput
        .withArray("bodyStore")
        .addObject()
        .put("bodyRef", "B-quote~2")
        .put("originalBodyRef", "B-quote")
        .put("language", "JAVASCRIPT")
        .put("text", "\nconst y='same';");
    ObjectNode sourceMap = (ObjectNode) material.path("sourceMap").deepCopy();
    ((ObjectNode) sourceMap.path("readingBlocks").get(0)).put("bodyRef", "B-quote~1");
    ((ObjectNode) sourceMap.path("readingBlocks").get(1)).put("bodyRef", "B-quote~2");
    ObjectNode firstUnit = actualInput.putArray("sourceUnits").addObject();
    firstUnit
        .put("unitRef", "S-quote-first")
        .put("role", "FUNCTION")
        .putArray("useRefs")
        .add("U-first");
    firstUnit.putArray("selectionRefs");
    firstUnit
        .putArray("blocks")
        .addObject()
        .put("blockRef", "part-1")
        .put("bodyRef", "B-quote~1");

    ObjectNode task = readJson("material-wire.json").path("buildTask").deepCopy();
    task.put("taskKey", taskKey);
    ArrayNode requestedKinds = task.putArray("recordKinds");
    for (String recordKind : recordKinds) {
      requestedKinds.add(recordKind);
    }
    ArrayNode sourceMenu = task.putArray("sourceMenu");
    sourceMenu
        .addObject()
        .put("shortKey", "A")
        .put("sourceTaskRef", "task-local-shared")
        .put("sourceKey", "source-basis:quote-fixture")
        .put("sourceRef", "S-quote-first")
        .put("blockRef", "part-1");

    OntologyRefinementInput.PreparedRead prepared =
        OntologyRefinementMaterial.prepareActual(
            actualInput, sourceMap, new OntologyRefinementInput.Task(task));
    ObjectNode response = schemaValue(prepared.schema());
    response.put("taskKey", prepared.request().taskId());
    ObjectNode collided =
        (ObjectNode) schemaValueNode(prepared.schema().at("/properties/objects/items"));
    collided
        .put("key", "object-item")
        .put("name", "new object")
        .put("meaning", "new generated object mentions object-item");
    collided.putArray("support").addObject().put("sourceKey", "A").put("quote", "const x='same';");
    ((ArrayNode) response.path("objects")).add(collided);

    ObjectNode target =
        (ObjectNode) schemaValueNode(prepared.schema().at("/properties/objects/items"));
    target
        .put("key", "generated.target")
        .put("name", "generated target")
        .put("meaning", "typed target remains distinct");
    ((ArrayNode) response.path("objects")).add(target);

    ObjectNode relation =
        (ObjectNode) schemaValueNode(prepared.schema().at("/properties/links/items"));
    relation
        .put("key", "relation-generated")
        .put("name", "generated relation")
        .put("meaning", "typed edge to the new response-local record")
        .put("from", "generated.target")
        .put("to", "object-item");
    relation.putArray("support").addObject().put("sourceKey", "A").put("quote", "const x='same';");
    ((ArrayNode) response.path("links")).add(relation);

    ObjectNode readingWire = JSON.createObjectNode();
    readingWire.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    readingWire.put("taskKey", prepared.request().taskId());
    readingWire.put("kind", prepared.request().taskKind());
    readingWire.set("request", requestReceipt(prepared.request()));
    readingWire.putNull("rawResponse");
    readingWire.set("response", response);
    readingWire.putArray("diagnostics");
    readingWire
        .putObject("metadata")
        .set("sourceMap", material.path("sourceMap").deepCopy());
    return new OntologyRefinementInput.ReadingResult(readingWire);
  }

  private static ObjectNode responseRecordTemplate(ObjectNode wire, String kind) {
    String encodedSchema = wire.path("request").path("schemaBase64").asText();
    JsonNode schema =
        CODEC.parseStrictJson(
            ImmutableBytes.copyOf(Base64.getDecoder().decode(encodedSchema)));
    return (ObjectNode) schemaValueNode(schema.path("properties").path(kind).path("items"));
  }

  private static void addSyntheticSupport(ObjectNode record) {
    record.putArray("support")
        .addObject()
        .put("sourceKey", "A")
        .put("quote", "const x='same';");
  }

  private static ObjectNode applyWire(ObjectNode baseline, ArrayNode decisions) throws Exception {
    Class<?> overlay = loadType(OVERLAY);
    Method apply = method(overlay, "applyWire", ObjectNode.class, ArrayNode.class);
    Object value = invoke(apply, null, baseline, decisions);
    if (value instanceof ObjectNode object) {
      return object;
    }
    return (ObjectNode) invoke(method(value.getClass(), "toJson"), value);
  }

  private static ObjectNode baseline() throws IOException {
    return readJson("overlay-baseline.json");
  }

  private static OntologyRefinementInput canonicalInput(
      ObjectNode canonicalResponse, String canonicalFingerprint) throws IOException {
    ObjectNode first = readJson("canonical-base.json");
    ObjectNode canonicalRecord = (ObjectNode) first.path("records").get(0);
    ((ObjectNode) canonicalRecord.path("recordKey"))
        .put("responseFingerprint", canonicalFingerprint);
    canonicalRecord.set("payload", canonicalResponse.deepCopy());
    ObjectNode sourceMap = JsonNodeFactory.instance.objectNode();
    sourceMap.set("sourceBasis", first.path("sourceBasis").deepCopy());
    sourceMap.put("inputOrigin", "CANONICAL_PUBLICATION");
    sourceMap.put("checkpointRef", "ontology-checkpoint/formal-20261020");
    sourceMap.putArray("recordKeys").add(CANONICAL_TASK).add(JOINT_TASK);
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope("scope-395-v2", extendedScopeTaskRefs());
    OntologyRefinementInput.Budget budget =
        new OntologyRefinementInput.Budget("overlay-source-evidence", 400, 6, 0);
    return OntologyRefinementInput.readCanonicalWire(
        first, List.of(readJson("joint-multi-subject.json")), sourceMap, scope, budget);
  }

  private static List<String> extendedScopeTaskRefs() throws IOException {
    LinkedHashSet<String> taskRefs = new LinkedHashSet<>();
    taskRefs.add(CANONICAL_TASK);
    taskRefs.add(JOINT_TASK);
    ObjectNode receipt = readJson("private-import-receipt.json");
    taskRefs.addAll(texts(receipt.path("dependencyTaskRefs")));
    taskRefs.addAll(texts(receipt.path("parts").findValues("logicalTaskRef")));
    taskRefs.addAll(texts(receipt.path("composites").findValues("taskRef")));
    ObjectNode batch = readJson("private-batch-items.json");
    taskRefs.addAll(texts(batch.path("items").findValues("taskRef")));
    return List.copyOf(taskRefs);
  }

  private static ObjectNode privateBatchReceipt() throws IOException {
    ObjectNode receipt = readJson("private-import-receipt.json");
    ObjectNode batch = readJson("private-batch-items.json");
    receipt.set("items", batch.path("items").deepCopy());
    return receipt;
  }

  private static OntologyRefinementInput withPublishedStageV2(
      OntologyRefinementInput base,
      List<String> finalTaskRefs,
      List<String> stageTaskRefs,
      List<OntologyUsePublishedOutcome> publishedOutcomes)
      throws Exception {
    Method factory =
        method(
            OntologyRefinementInput.class,
            "withPublishedStageV2",
            OntologyRefinementInput.class,
            List.class,
            List.class,
            List.class);
    return (OntologyRefinementInput)
        invoke(factory, null, base, finalTaskRefs, stageTaskRefs, publishedOutcomes);
  }

  private static OntologyRefinementInput withFailedCanonicalJointRecord(
      OntologyRefinementInput base, OntologyUsePublishedOutcome failed) {
    ObjectNode value = base.toJson();
    ObjectNode joint = null;
    for (JsonNode candidate : value.path("records")) {
      if (JOINT_TASK.equals(candidate.path("taskRef").asText())) {
        joint = (ObjectNode) candidate;
        break;
      }
    }
    if (joint == null) {
      throw new AssertionError("missing refinement record: " + JOINT_TASK);
    }
    joint.put("responseFingerprint", failed.responseFingerprint());
    joint.putArray("recordKeys");
    joint.putNull("payload");
    joint.set("legacyValidation", failed.validation());
    joint.set("outcomeMetadata", failed.completeMetadata());
    return OntologyRefinementInput.reopen(value);
  }

  private static ObjectNode disposition(JsonNode dispositions, String taskRef) {
    for (JsonNode value : dispositions) {
      if (taskRef.equals(value.path("taskRef").asText())) return (ObjectNode) value;
    }
    throw new AssertionError("missing task disposition: " + taskRef);
  }

  private static List<String> dispositionTaskRefs(JsonNode dispositions) {
    List<String> taskRefs = new ArrayList<>();
    for (JsonNode value : dispositions) taskRefs.add(value.path("taskRef").asText());
    return taskRefs;
  }

  private static List<String> texts(JsonNode array) {
    List<String> values = new ArrayList<>();
    array.forEach(value -> values.add(value.asText()));
    return values;
  }

  private static List<String> texts(List<JsonNode> nodes) {
    List<String> values = new ArrayList<>();
    nodes.forEach(value -> values.add(value.asText()));
    return values;
  }

  private static List<String> candidateIdentityKeys(JsonNode value) {
    LinkedHashSet<String> identities = new LinkedHashSet<>();
    collectCandidateIdentityKeys(value, identities);
    return List.copyOf(identities);
  }

  private static void collectCandidateIdentityKeys(
      JsonNode value, Set<String> identities) {
    if (value instanceof ObjectNode object) {
      if (object.has("sourceKind")
          && object.has("taskRef")
          && object.has("responseFingerprint")
          && object.has("recordKeys")) {
        identities.add(
            object.path("sourceKind").asText()
                + "\u0000"
                + object.path("taskRef").asText()
                + "\u0000"
                + nullableText(object.path("responseFingerprint"))
                + "\u0000"
                + new String(
                    CODEC.encodeCanonical(object.path("recordKeys")).copyToByteArray(),
                    StandardCharsets.UTF_8));
      }
      object.elements().forEachRemaining(child -> collectCandidateIdentityKeys(child, identities));
    } else if (value.isArray()) {
      value.forEach(child -> collectCandidateIdentityKeys(child, identities));
    }
  }

  private static List<String> candidateIdentityKeysForTask(
      OntologyRefinementInput input, String taskRef) {
    LinkedHashSet<String> identities = new LinkedHashSet<>();
    for (ObjectNode record : input.records()) {
      if (taskRef.equals(record.path("taskRef").asText())) {
        collectCandidateIdentityKeys(record, identities);
      }
    }
    return List.copyOf(identities);
  }

  private static List<String> rawPaths(JsonNode value) {
    return value.findValuesAsText("path");
  }

  private static List<String> rawPathsForTask(
      OntologyRefinementInput input, String taskRef, String sourceKind) {
    for (ObjectNode record : input.records()) {
      if (taskRef.equals(record.path("taskRef").asText())
          && sourceKind.equals(record.path("sourceKind").asText())) {
        return rawPaths(record.path("privateMetadata"));
      }
    }
    throw new AssertionError(
        "missing candidate for raw path assertion: " + sourceKind + ":" + taskRef);
  }

  private static String nullableText(JsonNode value) {
    return value == null || value.isNull() ? "<null>" : value.asText();
  }

  private static OntologyUsePublishedOutcome typedSuccess(String taskRef) throws Exception {
    ObjectNode input = neutralFixtureObject("localInput", taskRef);
    ObjectNode responseValue = neutralFixtureObject("localResponse", taskRef);
    ObjectNode schema =
        (ObjectNode) OntologySchemaFactory.forUseTask(OntologyUseKind.LOCAL, taskRef, input);
    ImmutableBytes responseBytes = CODEC.encodeCanonical(responseValue);
    OntologyUseResponse response = OntologyUseResponse.parse(responseBytes, schema);
    ObjectNode value =
        JSON.createObjectNode()
            .put("schemaVersion", OntologyUsePublishedOutcome.VERSION)
            .put("taskRef", taskRef)
            .put("kind", OntologyUseKind.LOCAL.name())
            .put("status", OntologyUseJobOutcome.Status.SUCCEEDED.name())
            .put("structureValid", true)
            .put("contractComplete", true)
            .put("inputFingerprint", sha256Text("typed-input:" + taskRef))
            .put("responseFingerprint", sha256(response.canonicalJson().copyToByteArray()));
    value.set("outputSchema", schema);
    value.set("response", response.toJson());
    value.putObject("validation").put("structureValid", true).put("contractComplete", true);
    value.putObject("completeMetadata").put("fixture", "neutral-typed-outcome");
    return OntologyUsePublishedOutcome.reopen(
        value, JSON.createObjectNode().put("fixture", "neutral-typed-source-map"));
  }

  private static OntologyUsePublishedOutcome typedEndedFailure(
      String taskRef, OntologyUseKind kind) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("schemaVersion", OntologyUsePublishedOutcome.VERSION)
            .put("taskRef", taskRef)
            .put("kind", kind.name())
            .put("status", OntologyUseJobOutcome.Status.PROVIDER_FAILED.name())
            .put("structureValid", false)
            .put("contractComplete", false)
            .put("inputFingerprint", sha256Text("typed-input:" + taskRef))
            .put("responseFingerprint", sha256(new byte[0]));
    value.putNull("outputSchema");
    value.putNull("response");
    value.putObject("validation").put("structureValid", false).put("contractComplete", false);
    value.putObject("completeMetadata").put("fixture", "neutral-ended-failure");
    return OntologyUsePublishedOutcome.reopen(value, null);
  }

  private static ObjectNode neutralFixtureObject(String methodName, String taskRef)
      throws Exception {
    Class<?> fixture =
        loadType("org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseContractTest");
    Method method = fixture.getDeclaredMethod(methodName, String.class, Set.class);
    method.setAccessible(true);
    return (ObjectNode) invoke(method, null, taskRef, Set.of("K1"));
  }

  private static String sha256Text(String value) {
    return sha256(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String sha256(byte[] value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (java.security.NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static OntologyRefinementInput canonicalInput() throws IOException {
    ObjectNode first = readJson("canonical-base.json");
    ObjectNode sourceMap = JsonNodeFactory.instance.objectNode();
    sourceMap.set("sourceBasis", first.path("sourceBasis").deepCopy());
    sourceMap.put("inputOrigin", "CANONICAL_PUBLICATION");
    sourceMap.put("checkpointRef", "ontology-checkpoint/formal-20261020");
    sourceMap.putArray("recordKeys")
        .add("ontology-use-local-canonical-l")
        .add("ontology-use-reference-joint-multi-subject");
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope(
            "scope-overlay-source-evidence",
            List.of(
                "ontology-use-local-canonical-l",
                "ontology-use-reference-joint-multi-subject"));
    OntologyRefinementInput.Budget budget =
        new OntologyRefinementInput.Budget("overlay-source-evidence", 2, 2, 0);
    return OntologyRefinementInput.readCanonicalWire(
        first, List.of(readJson("joint-multi-subject.json")), sourceMap, scope, budget);
  }

  private static OntologyRefinementInput.EffectiveCatalog effectiveCatalog(
      ObjectNode source, OntologyRefinementInput input) {
    ObjectNode value = source.deepCopy();
    value.set("sourceBasis", input.sourceBasis());
    value.set("scope", input.toJson().path("scope").deepCopy());
    for (String field :
        List.of(
            "objects",
            "detailLines",
            "relations",
            "issues",
            "isolated",
            "quarantined",
            "rawArtifacts")) {
      if (!value.has(field)) value.putArray(field);
    }
    return new OntologyRefinementInput.EffectiveCatalog(value);
  }

  private static ObjectNode schemaValue(JsonNode schema) {
    if (!"object".equals(schema.path("type").asText())) {
      throw new IllegalArgumentException("schemaValue root must be an object");
    }
    ObjectNode value = JSON.createObjectNode();
    schema.path("required").forEach(
        field ->
            value.set(
                field.asText(), schemaValueNode(schema.path("properties").path(field.asText()))));
    return value;
  }

  private static JsonNode schemaValueNode(JsonNode schema) {
    if (schema.has("const")) return schema.path("const").deepCopy();
    if (schema.path("enum").isArray() && !schema.path("enum").isEmpty()) {
      return schema.path("enum").get(0).deepCopy();
    }
    return switch (schema.path("type").asText()) {
      case "object" -> {
        ObjectNode value = JSON.createObjectNode();
        schema.path("required").forEach(
            field ->
                value.set(
                    field.asText(), schemaValueNode(schema.path("properties").path(field.asText()))));
        yield value;
      }
      case "array" -> JSON.createArrayNode();
      case "string" -> JsonNodeFactory.instance.textNode("fixture");
      case "boolean" -> JsonNodeFactory.instance.booleanNode(true);
      case "integer", "number" -> JsonNodeFactory.instance.numberNode(0);
      default -> throw new IllegalArgumentException("unsupported fixture schema: " + schema);
    };
  }

  private static ObjectNode requestReceipt(
      org.sourceanalysis.app.adapter.provider.StructuredModelRequest request) {
    return JSON.createObjectNode()
        .put("schemaVersion", "ontology-refinement-request-v1")
        .put("taskId", request.taskId())
        .put("taskKind", request.taskKind())
        .put("systemInstructions", request.systemInstructions())
        .put(
            "inputBase64",
            Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()))
        .put(
            "schemaBase64",
            Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()))
        .put("maxOutputBytes", request.maxOutputBytes())
        .put("presentedUtf8Bytes", request.presentedUtf8Bytes());
  }

  private static ArrayNode decisions(ObjectNode... values) {
    ArrayNode result = JSON.createArrayNode();
    for (ObjectNode value : values) {
      result.add(value);
    }
    return result;
  }

  private static ObjectNode decision(String kind, String targetKind, String targetKey) {
    ObjectNode value = JSON.createObjectNode();
    value.put("decisionId", kind.toLowerCase() + "-" + targetKey);
    value.put("kind", kind).put("targetKind", targetKind).put("targetKey", targetKey);
    value.putArray("basisRefs").add(fixtureBasis(targetKind, targetKey));
    return value;
  }

  private static ObjectNode addRecordDecision(
      String targetKind, String targetKey, ObjectNode after, String basisRef) {
    ObjectNode value = JSON.createObjectNode();
    value.put("decisionId", "add-" + targetKind + "-" + targetKey);
    value.put("kind", "ADD_RECORD").put("targetKind", targetKind).put("targetKey", targetKey);
    value.set("before", JSON.nullNode());
    value.set("after", after.deepCopy());
    value.putArray("basisRefs").add(basisRef);
    return value;
  }

  private static ObjectNode syntheticRecord(String key, String meaning, String basisRef) {
    ObjectNode record = JSON.createObjectNode();
    record.put("key", key).put("name", key).put("meaning", meaning);
    ObjectNode facet = record.putArray("sourceFacets").addObject();
    facet.put("facetId", "facet-" + key);
    facet.put("sourceRecordRef", "source-record-" + key);
    facet.putObject("definition").put("name", "SYNTHETIC " + key).put("meaning", meaning);
    facet.putArray("facts").add("SYNTHETIC fact for " + key);
    facet.putArray("conditions").add("SYNTHETIC condition for " + key);
    facet.putArray("basisRefs").add(basisRef);
    return record;
  }

  private static String fixtureBasis(String targetKind, String targetKey) {
    return switch (targetKey) {
      case "obj-alpha" -> "evidence:alpha-1";
      case "obj-beta" -> "evidence:beta-1";
      case "obj-gamma" -> "evidence:gamma-1";
      case "prop-total" -> "evidence:prop-total";
      case "prop-good" -> "evidence:prop-good";
      case "prop-bad" -> "evidence:prop-bad";
      case "metric-net" -> "evidence:metric-net";
      case "measure-owners" -> "evidence:measure-owners";
      case "metric-owners" -> "evidence:metric-owners";
      case "action-owners" -> "evidence:action-owners";
      case "rule-applies" -> "evidence:rule-applies";
      case "effect-targets" -> "evidence:effect-targets";
      default -> throw new AssertionError(
          "missing registered overlay basis for " + targetKind + ":" + targetKey);
    };
  }

  private static ObjectNode pairBefore(ObjectNode base, String left, String right) {
    ObjectNode before = JSON.createObjectNode();
    before.set("left", record(base, "objects", left).deepCopy());
    before.set("right", record(base, "objects", right).deepCopy());
    return before;
  }

  private static ArrayNode expectedFacets(ObjectNode base, String left, String right) {
    ArrayNode expected = JSON.createArrayNode();
    expected.addAll(((ArrayNode) record(base, "objects", left).path("sourceFacets")).deepCopy());
    expected.addAll(((ArrayNode) record(base, "objects", right).path("sourceFacets")).deepCopy());
    return expected;
  }

  private static ArrayNode textArray(String... values) {
    ArrayNode result = JSON.createArrayNode();
    for (String value : values) {
      result.add(value);
    }
    return result;
  }

  private static ObjectNode record(ObjectNode input, String kind, String key) {
    ObjectNode record = recordOrNull(input, kind, key);
    if (record == null) {
      throw new AssertionError("missing overlay record " + kind + ":" + key);
    }
    return record;
  }

  private static ObjectNode recordOrNull(ObjectNode input, String kind, String key) {
    for (JsonNode value : input.path(kind)) {
      if (key.equals(value.path("key").asText())) {
        return (ObjectNode) value;
      }
    }
    return null;
  }

  private static CountingRootObjectNode countingRoot(
      ObjectNode source, AtomicInteger rootCopies) {
    CountingRootObjectNode result = new CountingRootObjectNode(rootCopies);
    source
        .fields()
        .forEachRemaining(entry -> result.set(entry.getKey(), entry.getValue().deepCopy()));
    return result;
  }

  /** Counts only defensive copies of the input root; nested copies remain ordinary Jackson work. */
  private static final class CountingRootObjectNode extends ObjectNode {
    private final AtomicInteger rootCopies;

    private CountingRootObjectNode(AtomicInteger rootCopies) {
      super(JsonNodeFactory.instance);
      this.rootCopies = rootCopies;
    }

    @Override
    public CountingRootObjectNode deepCopy() {
      rootCopies.incrementAndGet();
      return countingRoot(this, rootCopies);
    }
  }

  private static Class<?> loadType(String name) {
    try {
      return Class.forName(name);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError("missing refinement overlay seam: " + name, missing);
    }
  }

  private static Method method(Class<?> type, String name, Class<?>... parameterTypes) {
    try {
      return type.getDeclaredMethod(name, parameterTypes);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing refinement overlay API: " + type.getName() + "." + name, missing);
    }
  }
  private static Object invoke(Method method, Object target, Object... args) throws Exception {
    try {
      method.setAccessible(true);
      return method.invoke(target, args);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) {
        throw exception;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw failure;
    }
  }

  private static String readResource(String name) throws IOException {
    try (InputStream stream = OntologyRefinementOverlayTest.class.getResourceAsStream(
        RESOURCE_ROOT + name)) {
      if (stream == null) {
        throw new IOException("missing fixture: " + name);
      }
      return new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
    }
  }

  private static ObjectNode readJson(String name) throws IOException {
    return (ObjectNode) JSON.readTree(readResource(name));
  }
}
