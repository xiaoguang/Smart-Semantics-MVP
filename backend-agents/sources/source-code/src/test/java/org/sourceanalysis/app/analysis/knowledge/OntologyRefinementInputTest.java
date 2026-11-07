package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologySchemaFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/**
 * T01 behavior contract for the v1 input handoff and v2 private import receipt.
 *
 * <p>The wire adapter is invoked reflectively while the new production type is being introduced.
 * This keeps RED useful without turning an absent implementation into a compile error; the
 * adapter's argument and output contract is documented by the assertions below.
 */
class OntologyRefinementInputTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String INPUT =
      "org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput";
  private static final String CONFIGURED_RUNTIME =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";
  private static final String RESULT_STORE =
      "org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore";
  private static final String ANALYSIS_RUN_ID = "org.sourceanalysis.app.artifact.AnalysisRunId";
  private static final String BUDGET_PLAN = "ontology-refinement-budget-t03";
  private static final String RESOURCE_ROOT = "/refinement-v1/";
  private static final String CANONICAL_TASK = "ontology-use-local-canonical-l";
  private static final String COMPOSITE_TASK =
      "ontology-use-reference-0405624805b315a95005a7a4e52ec3408ec0912b6418ae288bdc89130b1a8b15";
  private static final String SECOND_COMPOSITE_TASK =
      "ontology-use-reference-3ccd25570804bf34c5f8c0f4edb8f26b6c52d464284567d611f1b7ecbd4a440c";
  private static final String ORDINARY_LOCAL_TASK =
      "ontology-use-local-00225406e979f5fa51f916256f108ce3baac34d1b9efe449f1f265829db9c197";
  private static final String ORDINARY_COMPUTATION_TASK =
      "ontology-use-computation-0832efbea24006f3c80ff7435cc477067920600cc41414d3d31590b103304d10";
  private static final String RECORD_DIRECTORY_TASK =
      "ontology-use-local-305dbffc8c243ef1ed68fedda889fb50a4f8588de19fd19c4f626ab401d31384";
  private static final List<String> COMPOSITE_DEPENDENCIES =
      List.of(
          "ontology-use-local-01fda0191e66bfa6ccdcb259349778975c4bfe07ace78a7b29711032d482f093",
          "ontology-use-local-074c076085976f2d5a212a098944367c042c32ade00ae61268965cd201385ea3",
          "ontology-use-local-3338442ef0e9e6ac076ac0c640772b85291e7eeb24df19e9c94b63401d6a2a60",
          "ontology-use-local-3387bc8b7c12958248ceca510c766574f6d3423580f659ec70606076f6f1a65d",
          "ontology-use-local-38a0a8e038b1f921679366924a0907db9b973fd4eb9b7288a09134e516fee55e",
          "ontology-use-local-56159feb594d157fd0caf8427b28addad4cd5f1442375807353d434add160dcf",
          "ontology-use-local-656b4e5308fbcb30a77cc1feea95b2df21f9e54678ebc0d6dcf9dbd2147edaa3",
          "ontology-use-local-66d7a379eaf7a6bfc476b795c89e8d0db4d4f9a4d6d008b406f1276148f9db97",
          "ontology-use-local-8ef11424087b5dad989a9f1838ed1245a672a58201486a93c2ffafe81da9747c",
          "ontology-use-local-9c4b41907cb557a33d31749206044f01ac7f6675e4bc08962e6e1e489a3967f8",
          "ontology-use-local-b412b04ac99a49e56ce28a772e6dd27532504b242f53750ca7e1900d8645ea7b",
          "ontology-use-local-d7071985c049366fc241258c22a41d262e357f6dfca59dc6f784f77e676df2ff",
          "ontology-use-local-dd9cc2a008f9682f43ec56447125ed25bad0997255c446bd02b58edeb4915f29");
  private static final List<String> SECOND_COMPOSITE_DEPENDENCIES =
      List.of(
          "ontology-use-local-01fda0191e66bfa6ccdcb259349778975c4bfe07ace78a7b29711032d482f093",
          "ontology-use-local-074c076085976f2d5a212a098944367c042c32ade00ae61268965cd201385ea3",
          "ontology-use-local-2cdd937b027de1dc29df2f2064b6779b1eb75887f928b93a9bf4342a84cf9165",
          "ontology-use-local-3338442ef0e9e6ac076ac0c640772b85291e7eeb24df19e9c94b63401d6a2a60",
          "ontology-use-local-3387bc8b7c12958248ceca510c766574f6d3423580f659ec70606076f6f1a65d",
          "ontology-use-local-38a0a8e038b1f921679366924a0907db9b973fd4eb9b7288a09134e516fee55e",
          "ontology-use-local-56159feb594d157fd0caf8427b28addad4cd5f1442375807353d434add160dcf",
          "ontology-use-local-656b4e5308fbcb30a77cc1feea95b2df21f9e54678ebc0d6dcf9dbd2147edaa3",
          "ontology-use-local-66d7a379eaf7a6bfc476b795c89e8d0db4d4f9a4d6d008b406f1276148f9db97",
          "ontology-use-local-8ef11424087b5dad989a9f1838ed1245a672a58201486a93c2ffafe81da9747c",
          "ontology-use-local-b412b04ac99a49e56ce28a772e6dd27532504b242f53750ca7e1900d8645ea7b",
          "ontology-use-local-d7071985c049366fc241258c22a41d262e357f6dfca59dc6f784f77e676df2ff",
          "ontology-use-local-dd9cc2a008f9682f43ec56447125ed25bad0997255c446bd02b58edeb4915f29");

  @Test
  void canonicalHandoffKeepsLocalAndJointMultiSubjectRecords() throws Exception {
    ObjectNode value = toJson(canonicalInput());

    assertThat(value.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-input-v1");
    assertThat(value.at("/sourceBasis/kind").asText()).isEqualTo("PREPARED_V1");
    assertThat(value.at("/sourceBasis/snapshotId").asText())
        .isEqualTo("snapshot:" + "1".repeat(64));
    assertThat(value.path("inputOrigin").asText()).isEqualTo("CANONICAL_PUBLICATION");
    assertThat(value.path("records")).hasSize(2);
    assertThat(record(value, CANONICAL_TASK).path("sourceKind").asText())
        .isEqualTo("CANONICAL_PUBLICATION");
    assertThat(record(value, CANONICAL_TASK).at("/payload/ontology/entities/0/businessName").asText())
        .isEqualTo("库存业务单据");
    assertThat(record(value, CANONICAL_TASK).at("/legacyValidation/contractComplete").asBoolean())
        .isTrue();

    ObjectNode joint = record(value, "ontology-use-reference-joint-multi-subject");
    assertThat(joint.path("sourceKind").asText()).isEqualTo("CANONICAL_PUBLICATION");
    assertThat(joint.at("/payload/subjects")).hasSize(2);
    assertThat(joint.at("/payload/subjects/0/taskRef").asText()).isEqualTo(CANONICAL_TASK);
    assertThat(joint.at("/payload/subjects/1/role").asText()).isEqualTo("rightSubject");
  }

  @Test
  void keylessCanonicalLocalEntityIsAcceptedByTheCurrentVerifierRed() throws Exception {
    OntologyRefinementInput input = keylessCanonicalInput();
    ObjectNode candidate = keylessCanonicalCandidate(input);

    assertThat(candidate.path("sourceFacets")).hasSize(1);
    assertThat(fieldNames((ObjectNode) candidate.path("sourceFacets").get(0)))
        .containsExactlyInAnyOrder(
            "sourceKind", "taskRef", "category", "path", "responseFingerprint");
    String facetDigest =
        sha256(CODEC.encodeCanonical(candidate.path("sourceFacets").get(0)).copyToByteArray());
    assertThat(candidate.path("key").asText()).isEqualTo("raw-record-v1-" + facetDigest);
    assertThat(candidate.path("shortKey").asText())
        .isEqualTo("raw-candidate-v1-" + facetDigest);
    assertThat(candidate.path("record").has("key")).isFalse();

    // RED: the existing verifier only matches a raw record when its payload object has a key.
    assertThatCode(() -> invokeCandidateVerifier(input, taskWithCandidate(candidate)))
        .doesNotThrowAnyException();
  }

  @Test
  void canonicalCandidateMenuGeneratesDeterministicKeylessCandidateWithoutAliasingInput()
      throws Exception {
    OntologyRefinementInput input = keylessCanonicalInput();
    ObjectNode before = toJson(input);
    ObjectNode sourceRecord = (ObjectNode) before.path("records").get(0);
    ObjectNode recordKey = (ObjectNode) sourceRecord.path("recordKeys").get(0);
    String taskRef = sourceRecord.path("taskRef").asText();
    String sourceCategory = recordKey.path("category").asText();
    String path = recordKey.path("path").asText();
    String responseFingerprint = recordKey.path("responseFingerprint").asText();
    ObjectNode rawRecord = (ObjectNode) sourceRecord.path("payload").at(path);
    ObjectNode facet =
        JSON.createObjectNode()
            .put("sourceKind", "CURRENT_CANONICAL_RECORD_V1")
            .put("taskRef", taskRef)
            .put("category", sourceCategory)
            .put("path", path)
            .put("responseFingerprint", responseFingerprint);
    String digest = sha256(CODEC.encodeCanonical(facet).copyToByteArray());

    var menu = input.canonicalCandidateMenu(List.of(taskRef));
    assertThat(menu).hasSize(1);
    ObjectNode candidate = (ObjectNode) menu.get(0);
    assertThat(fieldNames(candidate))
        .containsExactlyInAnyOrder(
            "shortKey", "taskRef", "category", "key", "record", "sourceFacets");
    assertThat(candidate.path("taskRef").asText()).isEqualTo(taskRef);
    assertThat(candidate.path("category").asText()).isEqualTo("objects");
    assertThat(candidate.path("key").asText()).isEqualTo("raw-record-v1-" + digest);
    assertThat(candidate.path("shortKey").asText()).isEqualTo("raw-candidate-v1-" + digest);
    assertThat(candidate.path("record")).isEqualTo(rawRecord);
    assertThat(candidate.path("sourceFacets")).hasSize(1);
    assertThat(fieldNames((ObjectNode) candidate.path("sourceFacets").get(0)))
        .containsExactlyInAnyOrder(
            "sourceKind", "taskRef", "category", "path", "responseFingerprint");
    assertThat(candidate.path("sourceFacets").get(0)).isEqualTo(facet);

    ObjectNode expected = candidate.deepCopy();
    ((ObjectNode) candidate.path("record")).put("businessName", "mutated-result-only");
    ((ObjectNode) candidate.path("sourceFacets").get(0)).put("path", "/mutated-result-only");

    var regenerated = input.canonicalCandidateMenu(List.of(taskRef));
    assertThat(toJson(input)).isEqualTo(before);
    assertThat(regenerated).hasSize(1);
    assertThat(regenerated.get(0)).isEqualTo(expected);
    assertThat(regenerated.get(0)).isNotSameAs(candidate);

    assertThatThrownBy(
            () -> input.canonicalCandidateMenu(List.of("ontology-use-local-outside-frozen-scope")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> input.canonicalCandidateMenu(List.of(taskRef, taskRef)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void oneSavedSourceRegeneratesTheSameCanonicalMenuWithoutPartialInput() throws Exception {
    OntologyRefinementInput input = keylessCanonicalInput();
    ObjectNode record = input.records().get(0);
    ObjectNode before = record.deepCopy();
    Method single;
    try {
      single = OntologyRefinementInput.class.getDeclaredMethod("canonicalCandidateRows", ObjectNode.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("RED: one-source canonical menu projection is missing", missing);
    }
    single.setAccessible(true);
    @SuppressWarnings("unchecked")
    List<ObjectNode> menu = (List<ObjectNode>) single.invoke(null, record);
    assertThat(menu).isEqualTo(input.canonicalCandidateMenu(List.of(record.path("taskRef").asText())));
    menu.get(0).put("key", "changed-only-in-detached-result");
    assertThat(record).isEqualTo(before);
    ObjectNode corrupt = record.deepCopy();
    ((ObjectNode) corrupt.path("payload")).put("unregisteredChange", true);
    assertThatThrownBy(() -> single.invoke(null, corrupt))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode duplicate = record.deepCopy();
    duplicate.withArray("recordKeys").add(duplicate.path("recordKeys").get(0).deepCopy());
    assertThatThrownBy(() -> single.invoke(null, duplicate))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void publishedOutcomeProjectsOneDetachedCanonicalSourceWithoutReopeningTheCatalog() throws Exception {
    OntologyUsePublishedOutcome outcome = typedSuccess(CANONICAL_TASK);
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope("selected-only", List.of(CANONICAL_TASK));
    Method project;
    try {
      project = OntologyRefinementInput.class.getDeclaredMethod("canonicalSourceRecord",
          OntologyUsePublishedOutcome.class, OntologyRefinementInput.Scope.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("RED: one-outcome canonical source projection is missing", missing);
    }
    project.setAccessible(true);
    ObjectNode record = (ObjectNode) project.invoke(null, outcome, scope);
    assertThat(record.path("taskRef").asText()).isEqualTo(CANONICAL_TASK);
    assertThat(record.path("payload")).isEqualTo(outcome.response().orElseThrow().toJson());
    assertThat(record.path("inputFingerprint").asText()).isEqualTo(outcome.inputFingerprint());
    assertThat(record.path("responseFingerprint").asText()).isEqualTo(outcome.responseFingerprint());
    assertThat(record.path("sourceMapRefs").get(0).asText())
        .isEqualTo("canonical-outcome:" + CANONICAL_TASK);
    ((ObjectNode) record.path("payload")).put("callerOnly", true);
    assertThat(outcome.response().orElseThrow().toJson().has("callerOnly")).isFalse();
    OntologyRefinementInput.Scope other =
        new OntologyRefinementInput.Scope("other-only", List.of("ontology-use-local-other"));
    assertThatThrownBy(() -> project.invoke(null, outcome, other))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void keylessCanonicalCandidateAddressOrValueDriftIsRejected() throws Exception {
    OntologyRefinementInput input = keylessCanonicalInput();
    ObjectNode valid = keylessCanonicalCandidate(input);

    ObjectNode wrongTask = valid.deepCopy();
    wrongTask.put("taskRef", "ontology-use-local-outside-frozen-scope");
    ((ObjectNode) wrongTask.path("sourceFacets").get(0))
        .put("taskRef", "ontology-use-local-outside-frozen-scope");
    rehashCandidateKeys(wrongTask);
    assertCandidateRejected(input, wrongTask);

    ObjectNode wrongCategory = valid.deepCopy();
    wrongCategory.put("category", "links");
    ((ObjectNode) wrongCategory.path("sourceFacets").get(0)).put("category", "relations");
    rehashCandidateKeys(wrongCategory);
    assertCandidateRejected(input, wrongCategory);

    ObjectNode wrongPath = valid.deepCopy();
    ((ObjectNode) wrongPath.path("sourceFacets").get(0)).put("path", "/ontology/entities/1");
    rehashCandidateKeys(wrongPath);
    assertCandidateRejected(input, wrongPath);

    ObjectNode wrongFingerprint = valid.deepCopy();
    ((ObjectNode) wrongFingerprint.path("sourceFacets").get(0))
        .put("responseFingerprint", "f".repeat(64));
    rehashCandidateKeys(wrongFingerprint);
    assertCandidateRejected(input, wrongFingerprint);

    ObjectNode wrongValue = valid.deepCopy();
    ((ObjectNode) wrongValue.path("record")).put("businessName", "changed-value");
    assertCandidateRejected(input, wrongValue);
  }

  @Test
  void malformedCurrentCanonicalFacetCannotFallBackToLegacyKeyedRecord() throws Exception {
    OntologyRefinementInput input = (OntologyRefinementInput) canonicalInput();
    OntologyRefinementInput.EffectiveCatalog historical =
        OntologyRefinementInput.EffectiveCatalog.reopen(readJson("refined-effective-catalog.json"));
    ObjectNode legacyRecord =
        (ObjectNode) readJson("refined-effective-catalog.json").path("objects").get(0);
    ObjectNode candidate =
        JSON.createObjectNode()
            .put("shortKey", "legacy-object")
            .put("taskRef", CANONICAL_TASK)
            .put("category", "objects")
            .put("key", legacyRecord.path("key").asText());
    candidate.set("record", legacyRecord.deepCopy());
    candidate.putArray("sourceFacets").addObject()
        .put("sourceKind", "CURRENT_CANONICAL_RECORD_V1")
        .put("taskRef", CANONICAL_TASK)
        .put("category", "entities");

    // RED: the current verifier ignores the new marker and accepts the historical keyed branch.
    assertCandidateRejected(input, historical, candidate);
  }

  @Test
  void legacyKeyedCandidateStillPassesTheCurrentVerifier() throws Exception {
    OntologyRefinementInput input = (OntologyRefinementInput) canonicalInput();
    OntologyRefinementInput.EffectiveCatalog historical =
        OntologyRefinementInput.EffectiveCatalog.reopen(readJson("refined-effective-catalog.json"));
    ObjectNode legacyRecord =
        (ObjectNode) readJson("refined-effective-catalog.json").path("objects").get(0);
    ObjectNode candidate =
        JSON.createObjectNode()
            .put("shortKey", "legacy-object")
            .put("taskRef", CANONICAL_TASK)
            .put("category", "objects")
            .put("key", legacyRecord.path("key").asText());
    candidate.set("record", legacyRecord.deepCopy());

    assertThatCode(
            () -> invokeCandidateVerifier(input, historical, taskWithCandidate(candidate)))
        .doesNotThrowAnyException();
  }

  @Test
  void ownedDetailsAndComputationRecordsCannotBecomeBusinessCandidates() throws Exception {
    OntologyRefinementInput localInput =
        inputWithRegisteredRecord(
            CANONICAL_TASK,
            "LOCAL",
            "identities",
            "/ontology/identities/0",
            contractFixture(
                "localResponseWithIdentityAndProperty", String.class, CANONICAL_TASK));
    OntologyRefinementInput computationInput =
        inputWithRegisteredRecord(
            ORDINARY_COMPUTATION_TASK,
            "COMPUTATION",
            "queryResults",
            "/queryResults/Q1",
            contractFixture(
                "computationResponse",
                String.class,
                ORDINARY_COMPUTATION_TASK,
                boolean.class,
                false));

    for (String targetCategory : List.of("objects", "measures", "effects")) {
      assertCandidateRejected(
          localInput,
          keylessCandidateForFirstRegisteredRecord(localInput, targetCategory));
      assertCandidateRejected(
          computationInput,
          keylessCandidateForFirstRegisteredRecord(computationInput, targetCategory));
    }
  }

  @Test
  void canonicalCandidateMenuOmitsUnsupportedOwnedDetailsAndComputationDirectoryEntries()
      throws Exception {
    OntologyRefinementInput identityInput =
        inputWithRegisteredRecord(
            CANONICAL_TASK,
            "LOCAL",
            "identities",
            "/ontology/identities/0",
            contractFixture("localResponseWithIdentityAndProperty", String.class, CANONICAL_TASK));
    OntologyRefinementInput computationInput =
        inputWithRegisteredRecord(
            ORDINARY_COMPUTATION_TASK,
            "COMPUTATION",
            "queryResults",
            "/queryResults/Q1",
            contractFixture(
                "computationResponse", String.class, ORDINARY_COMPUTATION_TASK, boolean.class, false));

    assertThat(identityInput.canonicalCandidateMenu(List.of(CANONICAL_TASK))).isEmpty();
    assertThat(computationInput.canonicalCandidateMenu(List.of(ORDINARY_COMPUTATION_TASK)))
        .isEmpty();
  }

  @Test
  void versionedHandoffRetainsActualPublishedStatusesAndStageSelection() throws Exception {
    OntologyUsePublishedOutcome succeeded = typedSuccess(CANONICAL_TASK);
    OntologyRefinementInput base =
        (OntologyRefinementInput)
            privateInputWithCanonicalResponse(
                succeeded.response().orElseThrow().toJson(), succeeded.responseFingerprint());
    ObjectNode baseWire = toJson(base);
    OntologyUsePublishedOutcome failed =
        typedEndedFailure(
            "ontology-use-reference-joint-multi-subject", OntologyUseKind.REFERENCE);
    OntologyRefinementInput failedBase = withFailedCanonicalJointRecord(base, failed);
    ObjectNode failedBaseWire = toJson(failedBase);
    List<String> finalTaskRefs =
        List.of(CANONICAL_TASK, "ontology-use-reference-joint-multi-subject", COMPOSITE_TASK);
    List<String> stageTaskRefs =
        List.of(CANONICAL_TASK, "ontology-use-reference-joint-multi-subject");
    List<OntologyUsePublishedOutcome> publishedOutcomes = List.of(succeeded, failed);

    OntologyRefinementInput versioned =
        withPublishedStageV2(failedBase, finalTaskRefs, stageTaskRefs, publishedOutcomes);
    ObjectNode value = toJson(versioned);
    ObjectNode publishedStage = (ObjectNode) value.path("publishedStage");

    assertThat(value.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-input-v2");
    assertThat(publishedStage.fieldNames()).toIterable()
        .containsExactlyInAnyOrder("finalTaskRefs", "stageTaskRefs", "outcomes");
    assertThat(texts(publishedStage.path("finalTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(finalTaskRefs);
    assertThat(texts(publishedStage.path("stageTaskRefs")))
        .containsExactlyInAnyOrderElementsOf(stageTaskRefs);
    assertThat(publishedStage.path("outcomes")).hasSize(2);
    assertThat(publishedStage.path("outcomes").findValuesAsText("taskRef"))
        .containsExactlyInAnyOrder(CANONICAL_TASK, "ontology-use-reference-joint-multi-subject");

    ObjectNode succeededState = outcomeState(publishedStage, CANONICAL_TASK);
    assertThat(fieldNames(succeededState))
        .containsExactlyInAnyOrder(
            "taskRef", "kind", "status", "responseFingerprint", "responsePresent");
    assertThat(succeededState.path("kind").asText()).isEqualTo(succeeded.kind().name());
    assertThat(succeededState.path("status").asText()).isEqualTo(succeeded.status().name());
    assertThat(succeededState.path("responseFingerprint").asText())
        .isEqualTo(succeeded.responseFingerprint());
    assertThat(succeededState.path("responsePresent").asBoolean()).isTrue();

    ObjectNode failedState =
        outcomeState(publishedStage, "ontology-use-reference-joint-multi-subject");
    assertThat(failedState.path("kind").asText()).isEqualTo(failed.kind().name());
    assertThat(failedState.path("status").asText()).isEqualTo(failed.status().name());
    assertThat(failedState.path("responseFingerprint").asText())
        .isEqualTo(failed.responseFingerprint());
    assertThat(failedState.path("responsePresent").asBoolean()).isFalse();

    assertThat(value.path("records")).isEqualTo(failedBaseWire.path("records"));
    assertThat(value.path("sourceMaps")).isEqualTo(failedBaseWire.path("sourceMaps"));
    assertThat(value.path("rawArtifacts")).isEqualTo(failedBaseWire.path("rawArtifacts"));
    assertThat(failedBaseWire.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-input-v1");
    ObjectNode canonicalV1 = toJson(canonicalInput());
    assertThat(canonicalV1.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-input-v1");
    assertThat(CODEC.encodeCanonical(canonicalV1).copyToByteArray())
        .containsExactly(CODEC.encodeCanonical(toJson(canonicalInput())).copyToByteArray());
    assertThat(CODEC.encodeCanonical(baseWire).copyToByteArray())
        .containsExactly(CODEC.encodeCanonical(toJson(base)).copyToByteArray());
    assertThat(toJson(failedBase)).isEqualTo(failedBaseWire);
    assertThat(value.toString()).doesNotContain("NO_LINK");

    assertThatThrownBy(
            () ->
                withPublishedStageV2(
                    failedBase,
                    finalTaskRefs,
                    List.of(CANONICAL_TASK),
                    publishedOutcomes))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void publishedStageRejectsStatusContradictingResponsePresence() throws Exception {
    OntologyUsePublishedOutcome succeeded = typedSuccess(CANONICAL_TASK);
    OntologyRefinementInput base =
        (OntologyRefinementInput)
            privateInputWithCanonicalResponse(
                succeeded.response().orElseThrow().toJson(), succeeded.responseFingerprint());
    OntologyUsePublishedOutcome failed =
        typedEndedFailure(
            "ontology-use-reference-joint-multi-subject", OntologyUseKind.REFERENCE);
    OntologyRefinementInput failedBase = withFailedCanonicalJointRecord(base, failed);
    OntologyRefinementInput valid =
        withPublishedStageV2(
            failedBase,
            List.of(CANONICAL_TASK, "ontology-use-reference-joint-multi-subject"),
            List.of(CANONICAL_TASK, "ontology-use-reference-joint-multi-subject"),
            List.of(succeeded, failed));

    assertThat(OntologyRefinementInput.reopen(valid.toJson())).isNotNull();

    ObjectNode succeededWithNullResponse = valid.toJson().deepCopy();
    outcomeState(
            (ObjectNode) succeededWithNullResponse.path("publishedStage"),
            "ontology-use-reference-joint-multi-subject")
        .put("status", OntologyUseJobOutcome.Status.SUCCEEDED.name());
    assertThatThrownBy(() -> OntologyRefinementInput.reopen(succeededWithNullResponse))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode failedWithPresentResponse = valid.toJson().deepCopy();
    outcomeState((ObjectNode) failedWithPresentResponse.path("publishedStage"), CANONICAL_TASK)
        .put("status", OntologyUseJobOutcome.Status.PROVIDER_FAILED.name());
    assertThatThrownBy(() -> OntologyRefinementInput.reopen(failedWithPresentResponse))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode originalCatalog = OntologyRefinementOverlay.apply(valid, List.of()).toJson();
    assertThat(OntologyRefinementInput.EffectiveCatalog.reopen(originalCatalog)).isNotNull();

    ObjectNode failedStatusCatalog = originalCatalog.deepCopy();
    boolean changedFailedStatus = false;
    for (JsonNode value : failedStatusCatalog.at("/projectionData/taskDispositions")) {
      if ("ontology-use-reference-joint-multi-subject".equals(value.path("taskRef").asText())) {
        assertThat(value.path("answerState").asText()).isEqualTo("MISSING_RESPONSE");
        ((ObjectNode) value)
            .put("publishedStatus", OntologyUseJobOutcome.Status.SUCCEEDED.name());
        changedFailedStatus = true;
        break;
      }
    }
    assertThat(changedFailedStatus).isTrue();
    assertThatThrownBy(() -> OntologyRefinementInput.EffectiveCatalog.reopen(failedStatusCatalog))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode successStatusCatalog = originalCatalog.deepCopy();
    boolean changedSuccessStatus = false;
    for (JsonNode value : successStatusCatalog.at("/projectionData/taskDispositions")) {
      if (CANONICAL_TASK.equals(value.path("taskRef").asText())) {
        assertThat(value.path("answerState").asText()).isEqualTo("PRESENT");
        ((ObjectNode) value)
            .put("publishedStatus", OntologyUseJobOutcome.Status.PROVIDER_FAILED.name());
        changedSuccessStatus = true;
        break;
      }
    }
    assertThat(changedSuccessStatus).isTrue();
    assertThatThrownBy(() -> OntologyRefinementInput.EffectiveCatalog.reopen(successStatusCatalog))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void privateV2ImportKeepsPartAnswersAndDoesNotInventWholeRaw() throws Exception {
    ObjectNode value = toJson(privateInput());

    assertThat(value.at("/sourceBasis")).isEqualTo(canonicalBase().at("/sourceBasis"));
    assertThat(value.path("inputOrigin").asText()).isEqualTo("MIXED");
    assertThat(value.path("records")).hasSize(3);
    assertThat(value.path("records").findValuesAsText("sourceKind"))
        .containsOnly("CANONICAL_PUBLICATION", "PRIVATE_EXPERIMENT_V2");

    ObjectNode composite = record(value, COMPOSITE_TASK);
    assertThat(composite.path("sourceKind").asText()).isEqualTo("PRIVATE_EXPERIMENT_V2");
    assertThat(composite.has("rawResponseArtifact")).isFalse();
    assertThat(composite.path("rawParts")).hasSize(2);
    assertThat(composite.at("/rawParts/0/partId").asText()).isEqualTo("part-01");
    assertThat(composite.at("/rawParts/0/logicalTaskRef").asText()).isEqualTo(COMPOSITE_TASK);
    assertThat(composite.at("/rawParts/0/summary/keys")).hasSize(3);
    assertThat(composite.at("/rawParts/0/rawResponseArtifact/path").asText())
        .isEqualTo(
            "tasks/ontology-use-reference-0405624805b315a95005a7a4e52ec3408ec0912b6418ae288bdc89130b1a8b15/reference-partition-v1/parts/part-01/generation-call/response.json");
    assertThat(composite.at("/rawParts/0/parentAnswerIdentity/sha256").asText())
        .isEqualTo("f18de7a84caddd0531482c976cbdb5a3c9a8ca1ff336d8375a2c2bcd5f6c3e00");
    assertThat(composite.at("/rawParts/1/partId").asText()).isEqualTo("part-02");
    assertThat(composite.at("/rawParts/1/logicalTaskRef").asText()).isEqualTo(COMPOSITE_TASK);
    assertThat(composite.at("/rawParts/1/summary/keys")).hasSize(2);
    assertThat(composite.at("/rawParts/1/rawResponseArtifact/path").asText())
        .isEqualTo(
            "tasks/ontology-use-reference-0405624805b315a95005a7a4e52ec3408ec0912b6418ae288bdc89130b1a8b15/reference-partition-v1/parts/part-02/generation-call/response.json");
    assertThat(composite.at("/rawParts/1/parentAnswerIdentity/sha256").asText())
        .isEqualTo("aa4d50c9360b2b5c6fa27780f48d9cb2d102ad543124517408c1de69cca2ce0b");
    assertThat(texts(composite.path("dependencyTaskRefs")))
        .containsExactlyElementsOf(COMPOSITE_DEPENDENCIES);
    assertThat(value.path("importReceipt").path("combinationRule").asText())
        .isEqualTo("COMPOSITE_REFERENCE_PHYSICAL_PARTS_ONLY");
  }

  @Test
  void privateV2BatchImportKeepsOrdinaryCandidatesAlongsideCompositeParts() throws Exception {
    ObjectNode value = toJson(invokeImport(canonicalInput(), privateBatchReceipt(false)));

    assertThat(value.path("records")).hasSize(5);
    ObjectNode local = record(value, ORDINARY_LOCAL_TASK);
    ObjectNode computation = record(value, ORDINARY_COMPUTATION_TASK);
    assertThat(local.path("kind").asText()).isEqualTo("LOCAL");
    assertThat(computation.path("kind").asText()).isEqualTo("COMPUTATION");
    assertThat(local.path("sourceKind").asText()).isEqualTo("PRIVATE_EXPERIMENT_V2");
    assertThat(computation.path("sourceKind").asText()).isEqualTo("PRIVATE_EXPERIMENT_V2");
    assertThat(local.at("/payload/ontology/entities/0/businessName").asText())
        .isEqualTo("出库单据");
    assertThat(computation.at("/payload/queryResults/query-1/sources/0/expression").asText())
        .isEqualTo("jsh_depot");
    assertThat(local.path("rawParts")).isEmpty();
    assertThat(computation.path("rawParts")).isEmpty();
    assertThat(record(value, COMPOSITE_TASK).path("rawParts")).hasSize(2);
    assertThat(partIds(record(value, COMPOSITE_TASK).path("rawParts")))
        .containsExactly("part-01", "part-02");
  }

  @Test
  void privateV2BatchImportRetainsCandidateArtifactsAndSourceIdentity() throws Exception {
    ObjectNode value = toJson(invokeImport(canonicalInput(), privateBatchReceipt(true)));

    for (String taskRef : List.of(ORDINARY_LOCAL_TASK, ORDINARY_COMPUTATION_TASK)) {
      ObjectNode candidate = record(value, taskRef);
      ObjectNode metadata = (ObjectNode) candidate.path("privateMetadata").path("candidate");
      assertThat(metadata.at("/actualRequest/exists").asBoolean()).isTrue();
      assertThat(metadata.at("/raw/exists").asBoolean()).isTrue();
      assertThat(metadata.at("/normalizedResponse/exists").asBoolean()).isTrue();
      assertThat(metadata.at("/schema/exists").asBoolean()).isTrue();
      assertThat(metadata.at("/sourceMap/exists").asBoolean()).isTrue();
      assertThat(metadata.at("/actualRequest/path").asText()).contains(taskRef);
      assertThat(metadata.at("/raw/path").asText()).contains(taskRef);
      assertThat(metadata.at("/normalizedResponse/path").asText()).contains(taskRef);
      assertThat(metadata.at("/schema/path").asText())
          .isEqualTo(metadata.at("/actualRequest/path").asText());
      assertThat(metadata.at("/schema/jsonPointer").asText()).isEqualTo("/schema");
      assertThat(metadata.at("/sourceMap/path").asText()).contains(taskRef);
      assertThat(metadata.at("/sourceIdentity/taskRef").asText()).isEqualTo(taskRef);
      assertThat(metadata.at("/sourceIdentity/inputOrigin").asText())
          .isEqualTo("PRIVATE_EXPERIMENT_V2");
      assertThat(metadata.at("/sourceIdentity/sourceMapPath").asText()).contains(taskRef);
      assertThat(metadata.at("/sourceIdentity/citationMapPath").asText()).contains(taskRef);
      assertThat(metadata.at("/sourceIdentity/referenceMapPath").asText()).contains(taskRef);
    }

    ObjectNode canonical = recordBySource(value, CANONICAL_TASK, "CANONICAL_PUBLICATION");
    ObjectNode privateSameTask = recordBySource(value, CANONICAL_TASK, "PRIVATE_EXPERIMENT_V2");
    assertThat(canonical.at("/payload/ontology/entities/0/businessName").asText())
        .isEqualTo("库存业务单据");
    assertThat(privateSameTask.at("/payload/ontology/entities/0/businessName").asText())
        .isEqualTo("出库单据");
    ObjectNode privateSameMetadata =
        (ObjectNode) privateSameTask.path("privateMetadata").path("candidate");
    assertThat(privateSameMetadata.at("/sourceIdentity/identityKind").asText())
        .isEqualTo("SYNTHETIC_LOGICAL_ALIAS");
    assertThat(privateSameMetadata.at("/sourceIdentity/syntheticProjection").asBoolean())
        .isTrue();
    ObjectNode selection = sourceSelection(value, CANONICAL_TASK);
    assertThat(texts(selection.path("availableSources")))
        .containsExactlyInAnyOrder("CANONICAL_PUBLICATION", "PRIVATE_EXPERIMENT_V2");
    assertThat(selection.path("selectedSourceKind").isNull()).isTrue();
  }

  @Test
  void privateV2BatchImportKeepsMultipleCompositeTasksAndPhysicalPartsSeparated()
      throws Exception {
    ObjectNode receipt = privateMultipleCompositeReceipt();
    assertThat(receipt.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-import-receipt-v2");
    assertThat(receipt.path("sourceBasis")).isEqualTo(canonicalBase().path("sourceBasis"));
    for (String v1RootField :
        List.of(
            "logicalTaskRef",
            "physicalPartCount",
            "selectedPhysicalPartIds",
            "dependencyTaskRefs",
            "partOrder",
            "combinationRule")) {
      assertThat(receipt.has(v1RootField)).as("v1 root field: %s", v1RootField).isFalse();
    }
    assertThat(receipt.path("composites")).hasSize(2);
    assertThat(receipt.path("parts")).hasSize(4);

    ObjectNode value = toJson(invokeImport(canonicalInput(), receipt));

    assertThat(value.at("/importReceipt/schemaVersion").asText())
        .isEqualTo("ontology-refinement-import-receipt-v2");
    assertThat(value.path("records")).hasSize(4);
    ObjectNode first = record(value, COMPOSITE_TASK);
    ObjectNode second = record(value, SECOND_COMPOSITE_TASK);
    assertThat(first.path("sourceKind").asText()).isEqualTo("PRIVATE_EXPERIMENT_V2");
    assertThat(second.path("sourceKind").asText()).isEqualTo("PRIVATE_EXPERIMENT_V2");
    assertThat(first.has("rawResponseArtifact")).isFalse();
    assertThat(second.has("rawResponseArtifact")).isFalse();
    assertThat(partIds(first.path("rawParts"))).containsExactly("part-01", "part-02");
    assertThat(partIds(second.path("rawParts"))).containsExactly("part-01", "part-02");
    assertThat(texts(first.path("rawParts").findValues("logicalTaskRef")))
        .containsOnly(COMPOSITE_TASK);
    assertThat(texts(second.path("rawParts").findValues("logicalTaskRef")))
        .containsOnly(SECOND_COMPOSITE_TASK);
    assertThat(first.at("/rawParts/0/rawResponseArtifact/path").asText())
        .contains(COMPOSITE_TASK);
    assertThat(second.at("/rawParts/0/rawResponseArtifact/path").asText())
        .contains(SECOND_COMPOSITE_TASK);
    assertThat(second.at("/rawParts/0/parentAnswerIdentity/sha256").asText())
        .isEqualTo("ccacc40634b453ab8eacb8b8fd7df94a3f1b14bd038f8c8200b3ccecdd00761a");
    assertThat(second.at("/rawParts/1/parentAnswerIdentity/sha256").asText())
        .isEqualTo("af5e0781dbaa4e5c90dd70ce1f780cf3478eaf58ff16b551d00feecdbdae9e39");
    assertThat(texts(first.path("dependencyTaskRefs"))).containsExactlyElementsOf(COMPOSITE_DEPENDENCIES);
    assertThat(texts(second.path("dependencyTaskRefs")))
        .containsExactlyElementsOf(SECOND_COMPOSITE_DEPENDENCIES);
    assertThat(texts(first.path("rawParts").findValues("logicalTaskRef")))
        .doesNotContainAnyElementsOf(COMPOSITE_DEPENDENCIES);
    assertThat(texts(second.path("rawParts").findValues("logicalTaskRef")))
        .doesNotContainAnyElementsOf(SECOND_COMPOSITE_DEPENDENCIES);
  }

  @Test
  void privateCompositeRecordDirectoryRetainsAssociationCategoryAndReopens() throws Exception {
    ObjectNode receipt = privateMultipleCompositeReceipt();
    ObjectNode item = (ObjectNode) receipt.path("items").get(0);
    String associationPath =
        "/linkResults/general-link-11658f4c2e60bb5f6493be3cf5573a65f88dbd3ed6211bade410a2bdb0fa03e8/associations/0";

    assertThat(item.at("/normalizedPayload" + associationPath).isMissingNode()).isFalse();
    assertThat(item.path("normalizedResponse"))
        .isEqualTo(receipt.at("/composites/0/selectedArtifacts/candidate"));
    assertThat(item.at("/recordDirectory/0/category").asText()).isEqualTo("associations");
    assertThat(item.at("/recordDirectory/0/path").asText()).isEqualTo(associationPath);

    ObjectNode value = toJson(invokeImport(canonicalInput(), receipt));
    ObjectNode composite = record(value, COMPOSITE_TASK);
    assertThat(composite.path("recordKeys").findValuesAsText("taskRef"))
        .containsOnly(COMPOSITE_TASK);
    assertThat(composite.path("recordKeys").findValuesAsText("category"))
        .containsExactly("associations");
    assertThat(composite.path("recordKeys").findValuesAsText("path"))
        .containsExactly(associationPath);
    assertThat(composite.at("/responseFingerprint").asText())
        .isEqualTo(item.at("/normalizedResponse/sha256").asText());
    assertThat(composite.at("/privateMetadata/candidate/normalizedResponse/path").asText())
        .isEqualTo(item.at("/normalizedResponse/path").asText());

    ObjectNode reopened = toJson(invokeStatic("reopen", new Class<?>[] {ObjectNode.class}, value));
    assertThat(record(reopened, COMPOSITE_TASK).path("recordKeys").findValuesAsText("category"))
        .containsExactly("associations");
    assertThat(record(reopened, COMPOSITE_TASK).path("recordKeys").findValuesAsText("path"))
        .containsExactly(associationPath);

    assertThatThrownBy(
            () -> new OntologyRecordRef(COMPOSITE_TASK, "associations", associationPath))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void privateV2BatchImportRejectsReceiptWithDifferentFrozenSourceBasis() throws Exception {
    ObjectNode receipt = privateMultipleCompositeReceipt();
    ((ObjectNode) receipt.path("sourceBasis")).put("snapshotId", "snapshot:" + "2".repeat(64));

    assertThatThrownBy(() -> invokeImport(canonicalInput(), receipt))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("source");
  }

  @Test
  void privateBatchRecordDirectoryResolvesRegisteredRecordsAndKeepsLocalDiagnostics()
      throws Exception {
    ObjectNode receipt = privateRecordDirectoryReceipt();
    ObjectNode item = readJson("private-record-directory-item.json").path("item").deepCopy();

    ObjectNode value = toJson(invokeImport(canonicalInput(), receipt));
    ObjectNode local = record(value, RECORD_DIRECTORY_TASK);

    assertThat(local.path("recordKeys")).hasSize(3);
    assertThat(local.path("recordKeys").findValuesAsText("taskRef"))
        .containsOnly(RECORD_DIRECTORY_TASK);
    assertThat(local.path("recordKeys").findValuesAsText("category"))
        .containsExactly("entities", "entities", "relations");
    assertThat(local.path("recordKeys").findValuesAsText("path"))
        .containsExactly(
            "/ontology/entities/0", "/ontology/entities/1", "/ontology/relations/0");
    assertThat(local.path("recordKeys").findValuesAsText("responseFingerprint"))
        .containsOnly(item.at("/normalizedResponse/sha256").asText());
    assertThat(local.at("/responseFingerprint").asText())
        .isEqualTo(item.at("/normalizedResponse/sha256").asText());
    assertThat(local.at("/privateMetadata/recordDirectoryDiagnostics/0/code").asText())
        .isEqualTo("RECORD_PATH_NOT_FOUND");
    assertThat(local.at("/privateMetadata/recordDirectoryDiagnostics/0/ref/path").asText())
        .isEqualTo("/ontology/entities/999");
    assertThat(local.at("/privateMetadata/candidate/normalizedResponse/exists").asBoolean())
        .isTrue();
    assertThat(local.at("/privateMetadata/candidate/validation/path").asText())
        .contains("validation-continuous-quote-v1.json");
    assertThat(local.at("/legacyValidation")).isEqualTo(item.path("legacyValidation"));
    assertThat(local.at("/legacyAdmission").asText()).isEqualTo("WITHHELD");
    assertThat(local.path("recordKeys").findValuesAsText("path"))
        .doesNotContain("/ontology/entities/999");

    ObjectNode composite = record(value, COMPOSITE_TASK);
    assertThat(composite.path("rawParts")).hasSize(2);
    assertThat(composite.at("/privateMetadata/candidate/recordDirectory")).isEmpty();
  }

  @Test
  void malformedPrivateJsonRemainsRawWithDiagnosticOnly() throws Exception {
    ObjectNode receipt = privateReceipt();
    receipt.putArray("parts");
    receipt.putArray("composites");
    receipt
        .putArray("rawArtifacts")
        .addObject()
        .put("taskRef", "ontology-use-local-bad-json")
        .put("rawBytes", readResource("malformed-response.json"))
        .put("diagnostic", "INVALID_JSON");

    ObjectNode value = toJson(invokeImport(canonicalInput(), receipt));
    assertThat(value.at("/rawArtifacts/0/rawBytes").asText())
        .isEqualTo(readResource("malformed-response.json"));
    assertThat(value.at("/rawArtifacts/0/diagnostic").asText()).isEqualTo("INVALID_JSON");
    assertThat(value.path("records").findValuesAsText("taskRef"))
        .doesNotContain("ontology-use-local-bad-json");
  }

  @Test
  void privateImportRejectsTaskOutsideFrozenScope() throws Exception {
    ObjectNode receipt = privateReceipt();
    String outsideTask = "outside-scope-task";
    ArrayNode outsideParts = (ArrayNode) receipt.path("parts").deepCopy();
    for (JsonNode part : outsideParts) {
      ((ObjectNode) part).put("logicalTaskRef", outsideTask);
    }
    receipt.set("parts", outsideParts);
    receipt.put("logicalTaskRef", outsideTask);
    ((ObjectNode) receipt.path("composites").get(0)).put("taskRef", outsideTask);

    assertThatThrownBy(() -> invokeImport(canonicalInput(), receipt))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("scope");
  }

  @Test
  void freshReopenPreservesLegacyVerificationAndIndependentCanonicalDefinition() throws Exception {
    ObjectNode before = toJson(privateInput());
    ObjectNode reopened = toJson(invokeStatic("reopen", new Class<?>[] {ObjectNode.class}, before));

    assertThat(reopened).isEqualTo(before);
    ObjectNode canonical = record(reopened, CANONICAL_TASK);
    assertThat(canonical.at("/legacyValidation")).isEqualTo(canonicalBase().at("/records/0/legacyValidation"));
    assertThat(canonical.at("/payload/ontology/entities/0")).isEqualTo(
        canonicalBase().at("/records/0/payload/ontology/entities/0"));
    assertThat(record(reopened, "ontology-use-reference-joint-multi-subject").at("/payload/subjects"))
        .hasSize(2);
  }

  @Test
  void ontologyRefinementBudgetRejectsThirdStartAnd401stBoundary(@TempDir Path journal)
      throws Exception {
    Object store = budgetStore(journal, "a", "ontology-refinement");
    String smallPlan = BUDGET_PLAN + "-small";
    assertThat(reserveBudget(store, smallPlan, requestKey(1), 2, 2).path("startNumber").asInt())
        .isEqualTo(1);
    assertThat(reserveBudget(store, smallPlan, requestKey(2), 2, 2).path("startNumber").asInt())
        .isEqualTo(2);
    assertBudgetRejected(store, smallPlan, requestKey(3), 2, 2);
    finishBudget(store, smallPlan, requestKey(1));
    finishBudget(store, smallPlan, requestKey(2));
    assertThat(budget(store, smallPlan).at("/usedStarts").asInt()).isEqualTo(2);
    assertThat(budget(store, smallPlan).at("/inFlight").asInt()).isZero();

    String boundaryPlan = BUDGET_PLAN + "-400";
    for (int ordinal = 1; ordinal <= 400; ordinal++) {
      String requestKey = requestKey(ordinal + 1000);
      ObjectNode reservation = reserveBudget(store, boundaryPlan, requestKey, 400, 6);
      assertThat(reservation.path("startNumber").asInt()).isEqualTo(ordinal);
      finishBudget(store, boundaryPlan, requestKey);
    }
    assertThat(budget(store, boundaryPlan).at("/usedStarts").asInt()).isEqualTo(400);
    assertThat(budget(store, boundaryPlan).at("/inFlight").asInt()).isZero();
    assertBudgetRejected(store, boundaryPlan, requestKey(1401), 400, 6);
  }

  @Test
  void ontologyRefinementBudgetPersistsAcrossRunsAndRejectsStartedReplay(@TempDir Path journal)
      throws Exception {
    String request = requestKey(2001);
    Object firstStore = budgetStore(journal, "b", "ontology-refinement-initial");
    ObjectNode first = reserveBudget(firstStore, BUDGET_PLAN, request, 4, 2);
    assertThat(first.path("requestKey").asText()).isEqualTo(request);
    assertBudgetRejected(firstStore, BUDGET_PLAN, request, 4, 2);

    Object reopenedStore = budgetStore(journal, "c", "ontology-refinement-resume");
    assertThat(budget(reopenedStore, BUDGET_PLAN).at("/usedStarts").asInt()).isEqualTo(1);
    assertThat(budget(reopenedStore, BUDGET_PLAN).at("/inFlight").asInt()).isEqualTo(1);
    assertBudgetRejected(reopenedStore, BUDGET_PLAN, request, 4, 2);

    finishBudget(reopenedStore, BUDGET_PLAN, request);
    assertThat(budget(firstStore, BUDGET_PLAN).at("/usedStarts").asInt()).isEqualTo(1);
    assertThat(budget(firstStore, BUDGET_PLAN).at("/inFlight").asInt()).isZero();
    reserveBudget(reopenedStore, BUDGET_PLAN, requestKey(2002), 4, 2);
    assertThat(budget(firstStore, BUDGET_PLAN).at("/usedStarts").asInt()).isEqualTo(2);
  }

  @Test
  void ontologyRefinementBudgetLimitsConcurrencyAndAllowsNextAfterFinish(@TempDir Path journal)
      throws Exception {
    Object store = budgetStore(journal, "d", "ontology-refinement-concurrency");
    String plan = BUDGET_PLAN + "-concurrency";
    for (int ordinal = 1; ordinal <= 6; ordinal++) {
      reserveBudget(store, plan, requestKey(3000 + ordinal), 20, 6);
    }
    assertThat(budget(store, plan).at("/usedStarts").asInt()).isEqualTo(6);
    assertThat(budget(store, plan).at("/inFlight").asInt()).isEqualTo(6);
    assertBudgetRejected(store, plan, requestKey(3007), 20, 6);

    finishBudget(store, plan, requestKey(3001));
    assertThat(budget(store, plan).at("/usedStarts").asInt()).isEqualTo(6);
    assertThat(budget(store, plan).at("/inFlight").asInt()).isEqualTo(5);
    assertThat(reserveBudget(store, plan, requestKey(3007), 20, 6).path("startNumber").asInt())
        .isEqualTo(7);
    assertThat(budget(store, plan).at("/usedStarts").asInt()).isEqualTo(7);
    assertThat(budget(store, plan).at("/inFlight").asInt()).isEqualTo(6);
  }

  @Test
  void ontologyRefinementBudgetRacesLastSlotAndRejectsLimitDrift(@TempDir Path journal)
      throws Exception {
    String plan = BUDGET_PLAN + "-race";
    Object leftStore = budgetStore(journal, "e", "ontology-refinement-race-left");
    Object rightStore = budgetStore(journal, "f", "ontology-refinement-race-right");
    String firstRequest = requestKey(4000);
    reserveBudget(leftStore, plan, firstRequest, 2, 2);
    finishBudget(rightStore, plan, firstRequest);

    ExecutorService workers = Executors.newFixedThreadPool(2);
    CyclicBarrier gate = new CyclicBarrier(2);
    Future<Object> left =
        workers.submit(
            () -> raceReservation(gate, leftStore, plan, requestKey(4001), 2, 2));
    Future<Object> right =
        workers.submit(
            () -> raceReservation(gate, rightStore, plan, requestKey(4002), 2, 2));
    Object leftResult = left.get(5, TimeUnit.SECONDS);
    Object rightResult = right.get(5, TimeUnit.SECONDS);
    workers.shutdownNow();
    assertThat(workers.awaitTermination(5, TimeUnit.SECONDS)).isTrue();

    List<Object> raceResults = List.of(leftResult, rightResult);
    assertThat(raceResults.stream().filter(ObjectNode.class::isInstance).count()).isEqualTo(1);
    assertThat(raceResults.stream().filter(Exception.class::isInstance).count()).isEqualTo(1);
    String winnerRequest =
        leftResult instanceof ObjectNode ? requestKey(4001) : requestKey(4002);
    finishBudget(leftStore, plan, winnerRequest);

    String driftPlan = BUDGET_PLAN + "-drift";
    reserveBudget(leftStore, driftPlan, requestKey(4010), 3, 2);
    finishBudget(rightStore, driftPlan, requestKey(4010));
    assertBudgetRejected(rightStore, driftPlan, requestKey(4011), 4, 2);
    assertBudgetRejected(rightStore, driftPlan, requestKey(4012), 3, 3);
  }

  private static Object budgetStore(Path journal, String runFill, String phase) throws Exception {
    Class<?> runType = loadType(ANALYSIS_RUN_ID);
    Object runId = construct(runType, "analysis-run:" + runFill.repeat(64));
    return construct(loadType(RESULT_STORE), journal, runId, phase);
  }

  private static ObjectNode reserveBudget(
      Object store, String planId, String requestKey, int maxStarts, int maxConcurrency)
      throws Exception {
    Object value =
        invoke(
            budgetMethod(
                store.getClass(),
                "reserveOntologyRefinementStart",
                String.class,
                String.class,
                int.class,
                int.class),
            store,
            planId,
            requestKey,
            maxStarts,
            maxConcurrency);
    if (value instanceof ObjectNode object) {
      return object;
    }
    throw new AssertionError("ontology refinement budget reservation must return ObjectNode");
  }

  private static void finishBudget(Object store, String planId, String requestKey)
      throws Exception {
    invoke(
        budgetMethod(
            store.getClass(), "finishOntologyRefinementStart", String.class, String.class),
        store,
        planId,
        requestKey);
  }

  private static ObjectNode budget(Object store, String planId) throws Exception {
    Object value =
        invoke(
            budgetMethod(store.getClass(), "ontologyRefinementBudget", String.class),
            store,
            planId);
    if (value instanceof ObjectNode object) {
      return object;
    }
    throw new AssertionError("ontology refinement budget query must return ObjectNode");
  }

  private static void assertBudgetRejected(
      Object store, String planId, String requestKey, int maxStarts, int maxConcurrency)
      throws Exception {
    assertThatThrownBy(
            () -> reserveBudget(store, planId, requestKey, maxStarts, maxConcurrency))
        .as("budget admission must reject plan=%s request=%s", planId, requestKey)
        .isInstanceOf(Exception.class);
  }

  private static Object raceReservation(
      CyclicBarrier gate,
      Object store,
      String planId,
      String requestKey,
      int maxStarts,
      int maxConcurrency)
      throws Exception {
    gate.await(5, TimeUnit.SECONDS);
    try {
      return reserveBudget(store, planId, requestKey, maxStarts, maxConcurrency);
    } catch (Exception rejection) {
      return rejection;
    }
  }

  private static Method budgetMethod(Class<?> type, String name, Class<?>... parameterTypes) {
    try {
      return type.getDeclaredMethod(name, parameterTypes);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing ontology refinement budget API: " + type.getName() + "." + name, missing);
    }
  }

  private static String requestKey(int ordinal) {
    return String.format("%064x", ordinal);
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

  private static ObjectNode outcomeState(ObjectNode publishedStage, String taskRef) {
    for (JsonNode value : publishedStage.path("outcomes")) {
      if (taskRef.equals(value.path("taskRef").asText())) return (ObjectNode) value;
    }
    throw new AssertionError("missing published outcome state: " + taskRef);
  }

  private static List<String> fieldNames(ObjectNode value) {
    List<String> names = new ArrayList<>();
    value.fieldNames().forEachRemaining(names::add);
    return names;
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

  private static Object canonicalInput() throws Exception {
    Class<?> input = loadType(INPUT);
    Class<?> scope = loadType(INPUT + "$Scope");
    Class<?> budget = loadType(INPUT + "$Budget");
    LinkedHashSet<String> allowedTaskRefs =
        new LinkedHashSet<>(
            List.of(
                CANONICAL_TASK,
                "ontology-use-reference-joint-multi-subject",
                ORDINARY_LOCAL_TASK,
                ORDINARY_COMPUTATION_TASK,
                RECORD_DIRECTORY_TASK));
    allowedTaskRefs.addAll(COMPOSITE_DEPENDENCIES);
    allowedTaskRefs.add(COMPOSITE_TASK);
    allowedTaskRefs.addAll(SECOND_COMPOSITE_DEPENDENCIES);
    allowedTaskRefs.add(SECOND_COMPOSITE_TASK);
    Object scopeValue = construct(scope, "scope-395-v2", List.copyOf(allowedTaskRefs));
    Object budgetValue = construct(budget, "plan-t01", 400, 6, 0);
    Method method =
        method(
            input,
            "readCanonicalWire",
            ObjectNode.class,
            List.class,
            ObjectNode.class,
            scope,
            budget);
    return invoke(
        method,
        null,
        canonicalBase(),
        List.of(jointOutcome()),
        sourceMap(),
        scopeValue,
        budgetValue);
  }

  private static Object canonicalInput(ObjectNode first) throws Exception {
    Class<?> input = loadType(INPUT);
    Class<?> scope = loadType(INPUT + "$Scope");
    Class<?> budget = loadType(INPUT + "$Budget");
    LinkedHashSet<String> allowedTaskRefs =
        new LinkedHashSet<>(
            List.of(
                CANONICAL_TASK,
                "ontology-use-reference-joint-multi-subject",
                ORDINARY_LOCAL_TASK,
                ORDINARY_COMPUTATION_TASK,
                RECORD_DIRECTORY_TASK));
    allowedTaskRefs.addAll(COMPOSITE_DEPENDENCIES);
    allowedTaskRefs.add(COMPOSITE_TASK);
    allowedTaskRefs.addAll(SECOND_COMPOSITE_DEPENDENCIES);
    allowedTaskRefs.add(SECOND_COMPOSITE_TASK);
    Object scopeValue = construct(scope, "scope-395-v2", List.copyOf(allowedTaskRefs));
    Object budgetValue = construct(budget, "plan-t01", 400, 6, 0);
    Method method =
        method(
            input,
            "readCanonicalWire",
            ObjectNode.class,
            List.class,
            ObjectNode.class,
            scope,
            budget);
    return invoke(
        method,
        null,
        first,
        List.of(jointOutcome()),
        sourceMap(),
        scopeValue,
        budgetValue);
  }

  private static Object privateInput() throws Exception {
    return invokeImport(canonicalInput(), privateReceipt());
  }

  private static Object privateInputWithCanonicalResponse(
      ObjectNode canonicalResponse, String responseFingerprint) throws Exception {
    ObjectNode base = canonicalBase().deepCopy();
    ObjectNode canonicalRecord = (ObjectNode) base.path("records").get(0);
    ((ObjectNode) canonicalRecord.path("recordKey"))
        .put("responseFingerprint", responseFingerprint);
    canonicalRecord.set("payload", canonicalResponse.deepCopy());
    return invokeImport(canonicalInput(base), privateReceipt());
  }

  private static OntologyRefinementInput withFailedCanonicalJointRecord(
      OntologyRefinementInput base, OntologyUsePublishedOutcome failed) throws Exception {
    ObjectNode value = toJson(base);
    ObjectNode joint = record(value, "ontology-use-reference-joint-multi-subject");
    joint.put("responseFingerprint", failed.responseFingerprint());
    joint.putArray("recordKeys");
    joint.putNull("payload");
    joint.set("legacyValidation", failed.validation());
    joint.set("outcomeMetadata", failed.completeMetadata());
    return OntologyRefinementInput.reopen(value);
  }

  private static Object invokeImport(Object base, ObjectNode receipt) throws Exception {
    return OntologyRefinementInput.importPrivateV2(
        (OntologyRefinementInput) base,
        new OntologyRefinementInput.ImportReceipt(receipt));
  }

  private static Class<?> loadType(String name) {
    try {
      return Class.forName(name);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError("missing refinement handoff seam: " + name, missing);
    }
  }

  private static Method method(Class<?> type, String name, Class<?>... parameterTypes) {
    try {
      return type.getDeclaredMethod(name, parameterTypes);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing refinement handoff API: " + type.getName() + "." + name, missing);
    }
  }

  private static Object construct(Class<?> type, Object... values) throws Exception {
    for (Constructor<?> constructor : type.getDeclaredConstructors()) {
      if (constructor.getParameterCount() != values.length) {
        continue;
      }
      try {
        constructor.setAccessible(true);
        return constructor.newInstance(values);
      } catch (IllegalArgumentException ignored) {
        // Try the next exact constructor shape; the assertion will report a missing API.
      }
    }
    throw new AssertionError("missing expected constructor for " + type.getName());
  }

  private static Object invokeStatic(String name, Class<?>[] parameterTypes, Object... args)
      throws Exception {
    Class<?> input = loadType(INPUT);
    return invoke(method(input, name, parameterTypes), null, args);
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

  private static ObjectNode toJson(Object input) throws Exception {
    return (ObjectNode) invoke(method(input.getClass(), "toJson"), input);
  }

  private static ObjectNode taskWithCandidate(ObjectNode candidate) {
    ObjectNode task = JSON.createObjectNode();
    task.putArray("candidateMenu").add(candidate.deepCopy());
    return task;
  }

  private static ObjectNode keylessCanonicalCandidate(OntologyRefinementInput input)
      throws Exception {
    return keylessCandidateForFirstRegisteredRecord(input, "objects");
  }

  private static void rehashCandidateKeys(ObjectNode candidate) {
    String digest =
        sha256(CODEC.encodeCanonical(candidate.path("sourceFacets").get(0)).copyToByteArray());
    candidate.put("key", "raw-record-v1-" + digest);
    candidate.put("shortKey", "raw-candidate-v1-" + digest);
  }

  private static OntologyRefinementInput keylessCanonicalInput() throws Exception {
    return inputWithRegisteredRecord(
        CANONICAL_TASK,
        "LOCAL",
        "entities",
        "/ontology/entities/0",
        contractFixture("localResponseWithIdentityAndProperty", String.class, CANONICAL_TASK));
  }

  private static ObjectNode keylessCandidateForFirstRegisteredRecord(
      OntologyRefinementInput input, String targetCategory) throws Exception {
    ObjectNode inputWire = toJson(input);
    ObjectNode sourceRecord = (ObjectNode) inputWire.path("records").get(0);
    ObjectNode recordKey = (ObjectNode) sourceRecord.path("recordKeys").get(0);
    String taskRef = sourceRecord.path("taskRef").asText();
    String sourceCategory = recordKey.path("category").asText();
    String path = recordKey.path("path").asText();
    String responseFingerprint = recordKey.path("responseFingerprint").asText();
    JsonNode rawRecord = sourceRecord.path("payload").at(path);
    assertThat(rawRecord.isObject()).isTrue();

    ObjectNode facet =
        JSON.createObjectNode()
            .put("sourceKind", "CURRENT_CANONICAL_RECORD_V1")
            .put("taskRef", taskRef)
            .put("category", sourceCategory)
            .put("path", path)
            .put("responseFingerprint", responseFingerprint);
    String digest = sha256(CODEC.encodeCanonical(facet).copyToByteArray());
    ObjectNode candidate =
        JSON.createObjectNode()
            .put("shortKey", "raw-candidate-v1-" + digest)
            .put("taskRef", taskRef)
            .put("category", targetCategory)
            .put("key", "raw-record-v1-" + digest);
    candidate.set("record", rawRecord.deepCopy());
    candidate.putArray("sourceFacets").add(facet);
    return candidate;
  }

  private static OntologyRefinementInput inputWithRegisteredRecord(
      String taskRef,
      String kind,
      String category,
      String path,
      ObjectNode payload)
      throws Exception {
    ObjectNode first = canonicalBase().deepCopy();
    ObjectNode source = (ObjectNode) first.path("records").get(0);
    source.put("kind", kind);
    source.with("recordKey")
        .put("taskRef", taskRef)
        .put("category", category)
        .put("path", path)
        .put("responseFingerprint", sha256(CODEC.encodeCanonical(payload).copyToByteArray()));
    source.set("payload", payload.deepCopy());
    return (OntologyRefinementInput) canonicalInput(first);
  }

  private static ObjectNode contractFixture(String methodName, Class<?> parameterType, Object arg)
      throws Exception {
    return contractFixture(methodName, new Class<?>[] {parameterType}, arg);
  }

  private static ObjectNode contractFixture(
      String methodName,
      Class<?> firstParameterType,
      Object firstArg,
      Class<?> secondParameterType,
      Object secondArg)
      throws Exception {
    return contractFixture(
        methodName, new Class<?>[] {firstParameterType, secondParameterType}, firstArg, secondArg);
  }

  private static ObjectNode contractFixture(
      String methodName, Class<?>[] parameterTypes, Object... args) throws Exception {
    Class<?> fixture =
        loadType("org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseContractTest");
    Method fixtureMethod = fixture.getDeclaredMethod(methodName, parameterTypes);
    return (ObjectNode) invoke(fixtureMethod, null, args);
  }

  private static void assertCandidateRejected(
      OntologyRefinementInput input, ObjectNode candidate) throws Exception {
    assertCandidateRejected(input, null, candidate);
  }

  private static void assertCandidateRejected(
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog historical,
      ObjectNode candidate)
      throws Exception {
    assertThatThrownBy(
            () -> invokeCandidateVerifier(input, historical, taskWithCandidate(candidate)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("CONFIGURATION_INVALID");
  }

  private static void invokeCandidateVerifier(
      OntologyRefinementInput input, ObjectNode task) throws Exception {
    invokeCandidateVerifier(input, null, task);
  }

  private static void invokeCandidateVerifier(
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog historical,
      ObjectNode task)
      throws Exception {
    Class<?> runtime = loadType(CONFIGURED_RUNTIME);
    Method verifier =
        runtime.getDeclaredMethod(
            "verifyRefinementTaskCandidates",
            OntologyRefinementInput.class,
            OntologyRefinementInput.EffectiveCatalog.class,
            OntologyReviewedSupplement.class,
            ObjectNode.class);
    invoke(verifier, null, input, historical, null, task);
  }

  private static ObjectNode record(ObjectNode input, String taskRef) {
    for (JsonNode record : input.path("records")) {
      if (taskRef.equals(record.path("taskRef").asText())) {
        return (ObjectNode) record;
      }
    }
    throw new AssertionError("missing refinement record: " + taskRef);
  }

  private static ObjectNode recordBySource(ObjectNode input, String taskRef, String sourceKind) {
    for (JsonNode record : input.path("records")) {
      if (taskRef.equals(record.path("taskRef").asText())
          && sourceKind.equals(record.path("sourceKind").asText())) {
        return (ObjectNode) record;
      }
    }
    throw new AssertionError("missing refinement record: " + sourceKind + ":" + taskRef);
  }

  private static ObjectNode sourceSelection(ObjectNode input, String taskRef) {
    for (JsonNode selection : input.path("sourceSelections")) {
      if (taskRef.equals(selection.path("taskRef").asText())) {
        return (ObjectNode) selection;
      }
    }
    throw new AssertionError("missing source selection: " + taskRef);
  }

  private static List<String> texts(JsonNode array) {
    List<String> values = new ArrayList<>();
    for (JsonNode value : array) {
      values.add(value.asText());
    }
    return values;
  }

  private static List<String> texts(List<JsonNode> nodes) {
    List<String> values = new ArrayList<>();
    for (JsonNode value : nodes) {
      values.add(value.asText());
    }
    return values;
  }

  private static List<String> partIds(JsonNode array) {
    List<String> values = new ArrayList<>();
    for (JsonNode value : array) {
      values.add(value.path("partId").asText());
    }
    return values;
  }

  private static ObjectNode canonicalBase() throws IOException {
    return readJson("canonical-base.json");
  }

  private static ObjectNode jointOutcome() throws IOException {
    return readJson("joint-multi-subject.json");
  }

  private static ObjectNode sourceMap() {
    ObjectNode value = JSON.createObjectNode();
    value.set("sourceBasis", canonicalBaseUnchecked().path("sourceBasis").deepCopy());
    value.put("inputOrigin", "CANONICAL_PUBLICATION");
    value.put("checkpointRef", "ontology-checkpoint/formal-20261020");
    value.putArray("recordKeys").add(CANONICAL_TASK).add("ontology-use-reference-joint-multi-subject");
    return value;
  }

  private static ObjectNode canonicalBaseUnchecked() {
    try {
      return canonicalBase();
    } catch (IOException failure) {
      throw new AssertionError("cannot load canonical refinement fixture", failure);
    }
  }

  private static ObjectNode privateReceipt() throws IOException {
    return readJson("private-import-receipt.json");
  }

  private static ObjectNode privateBatchReceipt(boolean includeSameTask) throws IOException {
    ObjectNode receipt = privateReceipt();
    ObjectNode batch = readJson("private-batch-items.json");
    ArrayNode items = (ArrayNode) batch.path("items").deepCopy();
    if (!includeSameTask) {
      items.remove(2);
    }
    receipt.set("items", items);
    return receipt;
  }

  private static ObjectNode privateMultipleCompositeReceipt() throws IOException {
    return readJson("private-batch-multiple-composites.json");
  }

  private static ObjectNode privateRecordDirectoryReceipt() throws IOException {
    ObjectNode receipt = privateMultipleCompositeReceipt();
    ArrayNode items = (ArrayNode) receipt.path("items").deepCopy();
    ObjectNode ordinary = readJson("private-record-directory-item.json").path("item").deepCopy();
    items.insert(0, ordinary);
    for (JsonNode node : items) {
      if ("COMPOSITE_REFERENCE".equals(node.path("itemKind").asText())) {
        ((ObjectNode) node).putArray("recordDirectory");
      }
    }
    receipt.set("items", items);
    return receipt;
  }

  private static String readResource(String name) throws IOException {
    try (InputStream stream = OntologyRefinementInputTest.class.getResourceAsStream(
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
