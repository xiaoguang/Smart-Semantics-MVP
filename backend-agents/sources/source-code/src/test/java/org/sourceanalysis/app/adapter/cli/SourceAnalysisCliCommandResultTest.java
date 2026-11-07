package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.inventory.PreparedSourceReference;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepArtifactRoot;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepReceiptId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.AnalysisRunRequestReference;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Direct formatting contract over saved-plan and saved-receipt facts; never invokes a Provider. */
class SourceAnalysisCliCommandResultTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String CANDIDATE_TEST =
      "org.sourceanalysis.app.analysis.knowledge.OntologyCurrentPatchAcceptanceTest";

  @TempDir Path directory;

  @Test
  void preservesTheExistingV1AndV2SummaryContracts() throws Exception {
    SummaryContext legacy = legacyCatalogContext(run('a'), AnalysisRunLifecycleState.QUEUED);

    JsonNode v1 = JSON.readTree(SourceAnalysisCliCommandResult.json(
        "inspect", legacy.request(), legacy.run(), legacy.output()));
    SummaryContext context = context(run('a'), AnalysisRunLifecycleState.FINISHED, true);
    JsonNode v2 = JSON.readTree(SourceAnalysisCliCommandResult.compactBusinessViewJson(
        "inspect", context.request(), context.run(), context.output()));

    assertThat(v1.path("schemaVersion").asText()).isEqualTo("source-analysis-command-result-v1");
    assertThat(v1.path("stage").asText()).isEqualTo("ONTOLOGY_CATALOG");
    assertThat(v2.path("schemaVersion").asText()).isEqualTo("source-analysis-command-result-v2");
    assertThat(v2.path("stage").asText()).isEqualTo("ONTOLOGY_BUSINESS_VIEW_DERIVATION");
    assertThat(v2.at("/scope/requiredScopeCompleteMeaning").asText())
        .isEqualTo("INHERITED_SOURCE_SCOPE_COVERAGE");
  }

  @Test
  void scopedSummaryUsesSavedKindOrBoundedFallbackAndListsNoKeysWithoutAnOutput() throws Exception {
    for (OntologyUseKind kind :
        List.of(
            OntologyUseKind.COMPUTATION,
            OntologyUseKind.REFERENCE,
            OntologyUseKind.BUSINESS_BINDING)) {
      SummaryContext context =
          context(run('e'), AnalysisRunLifecycleState.QUEUED, false, kind);
      JsonNode result =
          JSON.readTree(
              SourceAnalysisCliCommandResult.json(
                  "inspect", context.request(), context.run(), context.output()));

      assertThat(result.path("schemaVersion").asText())
          .isEqualTo("source-analysis-command-result-v4");
      assertThat(result.path("stage").asText()).isEqualTo(kind.name());
      assertThat(result.at("/scope/requiredScopeCompleteMeaning").asText())
          .isEqualTo("SAVED_SCOPED_SELECTION_COVERAGE");
      assertThat(result.at("/scope/requiredScopeComplete").isNull()).isTrue();
      assertThat(textValues(result.at("/outputs/queryableKeys"))).isEmpty();
    }

    SummaryContext unproven =
        context(run('f'), AnalysisRunLifecycleState.QUEUED, false, null);
    JsonNode fallback =
        JSON.readTree(
            SourceAnalysisCliCommandResult.json(
                "inspect", unproven.request(), unproven.run(), unproven.output()));
    assertThat(fallback.path("schemaVersion").asText())
        .isEqualTo("source-analysis-command-result-v4");
    assertThat(fallback.path("stage").asText()).isEqualTo("ONTOLOGY_SCOPED_CATALOG");
    assertThat(textValues(fallback.at("/outputs/queryableKeys"))).isEmpty();
  }

  @Test
  void reportsNewRequestAsSucceededPendingAcceptanceWithItsOneActualStart() throws Exception {
    SavedCandidate candidate = savedCandidate("new-request");
    AnalysisRunId runId = candidateRunId(candidate);
    SummaryContext context = context(runId, AnalysisRunLifecycleState.FINISHED, true);
    ObjectNode plan = plan(false, candidate, "PRIVATE_CURRENT_POLICY_CANARY");
    ObjectNode receipt = currentCorrectionReceipt(context, plan, candidate, "newRequest", 1,
        List.of(candidateTaskKey(candidate)), "PENDING_ACCEPTANCE", false, null);

    JsonNode result = currentCorrectionJson(context, plan, receipt, null);

    assertV3(result, context, "NEW_REQUEST", "SUCCEEDED");
    assertThat(result.path("operation").asText()).isEqualTo("inspect");
    assertOutputKeys(result);
    assertThat(result.at("/currentCorrection/disposition").asText()).isEqualTo("PENDING_ACCEPTANCE");
    assertThat(result.at("/currentCorrection/applied").asBoolean()).isFalse();
    assertThat(textValues(result.at("/currentCorrection/reasonCodes"))).isEmpty();
    assertThat(result.at("/currentCorrection/reasonAvailability").asText()).isEqualTo("NOT_APPLICABLE");
    assertThat(result.at("/counts/stageTasks").asInt()).isEqualTo(1);
    assertThat(result.at("/counts/physicalStarts").asInt()).isEqualTo(1);
    assertThat(result.at("/counts/reused").isNull()).isTrue();
    assertThat(result.at("/counts/validBusinessRecords").isNull()).isTrue();
    assertThat(JSON.writeValueAsString(result)).doesNotContain("PRIVATE_CURRENT_POLICY_CANARY", "/private/");
    assertInheritedSource(result);
  }

  @Test
  void reportsSavedPatchApplyWithoutCountingItsHistoricalStartAgain() throws Exception {
    SavedCandidate candidate = savedCandidate("adopt-saved-patch");
    AnalysisRunId currentRun = run('f');
    SummaryContext context = context(currentRun, AnalysisRunLifecycleState.FINISHED, true);
    ObjectNode plan = plan(true, candidate, "PRIVATE_ACCEPTANCE_CANARY");
    ObjectNode receipt = currentCorrectionReceipt(context, plan, candidate, "adoptSavedPatch", 0,
        List.of(), "APPLY", true, candidate.acceptance());

    JsonNode result = currentCorrectionJson(context, plan, receipt, null);

    assertV3(result, context, "ADOPT_SAVED_PATCH", "SUCCEEDED");
    assertOutputKeys(result);
    assertThat(result.at("/currentCorrection/disposition").asText()).isEqualTo("APPLY");
    assertThat(result.at("/currentCorrection/applied").asBoolean()).isTrue();
    assertThat(result.at("/counts/stageTasks").asInt()).isZero();
    assertThat(result.at("/counts/physicalStarts").asInt()).isZero();
    assertThat(JSON.writeValueAsString(result)).doesNotContain("PRIVATE_ACCEPTANCE_CANARY", "/private/");
    assertInheritedSource(result);
  }

  @Test
  void leavesQueuedStartCountsUnknownUntilAnExecutionReceiptExists() throws Exception {
    SummaryContext context = context(run('e'), AnalysisRunLifecycleState.QUEUED, false);
    ObjectNode plan = plan(false, null, "QUEUED_POLICY_CANARY");

    JsonNode result = currentCorrectionJson(context, "start", plan, null, null);

    assertV3(result, context, "NEW_REQUEST", "NOT_STARTED");
    assertThat(result.path("operation").asText()).isEqualTo("start");
    assertThat(result.at("/currentCorrection/disposition").isNull()).isTrue();
    assertThat(result.at("/currentCorrection/applied").isNull()).isTrue();
    assertThat(textValues(result.at("/currentCorrection/reasonCodes"))).isEmpty();
    assertThat(result.at("/currentCorrection/reasonAvailability").asText()).isEqualTo("NOT_APPLICABLE");
    assertThat(result.at("/inheritedSource/contractComplete").isNull()).isTrue();
    for (String field : List.of("stageTasks", "physicalStarts", "reused", "validBusinessRecords")) {
      assertThat(result.at("/counts/" + field).isNull()).as(field).isTrue();
    }
  }

  @Test
  void separatesTheControlledFailureReasonFromInheritedContractState() throws Exception {
    AnalysisRunId runId = run('d');
    SummaryContext context = context(runId, AnalysisRunLifecycleState.FAILED, false);
    ObjectNode plan = plan(false, null, "FAILED_POLICY_CANARY");
    ObjectNode failure = JSON.createObjectNode()
        .put("schemaVersion", "ontology-current-correction-control-failure-v1")
        .put("runId", runId.value())
        .put("planSha256", hash(plan))
        .put("reasonCode", "CURRENT_CORRECTION_EXECUTION_FAILED");
    failure.putObject("inheritedSource")
        .put("executionComplete", true)
        .put("contractComplete", false)
        .put("semanticReviewState", "CONTRACT_INVALID")
        .put("admissionState", "WITHHELD");

    JsonNode result = currentCorrectionJson(context, plan, null, failure);

    assertV3(result, context, "NEW_REQUEST", "FAILED");
    assertThat(textValues(result.at("/currentCorrection/reasonCodes")))
        .containsExactly("CURRENT_CORRECTION_EXECUTION_FAILED");
    assertThat(result.at("/currentCorrection/reasonAvailability").asText()).isEqualTo("RECORDED");
    assertThat(result.at("/currentCorrection/disposition").isNull()).isTrue();
    assertThat(result.at("/inheritedSource/executionComplete").asBoolean()).isTrue();
    assertThat(result.at("/inheritedSource/contractComplete").asBoolean()).isFalse();
    assertThat(result.at("/inheritedSource/semanticReviewState").asText()).isEqualTo("CONTRACT_INVALID");
    assertThat(result.at("/inheritedSource/admissionState").asText()).isEqualTo("WITHHELD");
    assertThat(result.at("/counts/physicalStarts").isNull()).isTrue();
    assertThat(JSON.writeValueAsString(result)).doesNotContain("FAILED_POLICY_CANARY", "/private/");
  }

  @Test
  void rejectsAFinishedCorrectionWithoutItsTerminalReceiptAndRejectsModeDrift() throws Exception {
    SummaryContext context = context(run('c'), AnalysisRunLifecycleState.FINISHED, true);
    ObjectNode adoptPlan = plan(true, savedCandidate("missing-receipt"), "MISSING_RECEIPT_CANARY");
    assertThatThrownBy(() -> currentCorrectionJson(context, adoptPlan, null, null))
        .isInstanceOf(IllegalArgumentException.class);

    SavedCandidate candidate = savedCandidate("wrong-mode");
    SummaryContext modeContext = context(candidateRunId(candidate), AnalysisRunLifecycleState.FINISHED, true);
    ObjectNode newRequestPlan = plan(false, null, "WRONG_MODE_CANARY");
    ObjectNode adoptionPlan = plan(true, candidate, "WRONG_MODE_ADOPTION_CANARY");
    ObjectNode adoptionReceipt = currentCorrectionReceipt(modeContext, adoptionPlan, candidate,
        "adoptSavedPatch", 0, List.of(), "APPLY", true, candidate.acceptance());
    assertThatThrownBy(() -> currentCorrectionJson(modeContext, newRequestPlan, adoptionReceipt, null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void readsControlFailureOnlyForFailedRunsAndReturnsNullWhenNoReceiptExists() throws Exception {
    AnalysisRunId runId = run('c');
    String planSha256 = seedHash('p');
    Path journal = Files.createDirectory(directory.resolve("terminal-control-journal"));
    PrivateModelJobResultStore store =
        new PrivateModelJobResultStore(journal, runId, "ontology-current-correction-control");
    ObjectNode failure = controlFailure(runId, planSha256);
    store.writeTerminalFailure("control", failure);

    for (AnalysisRunLifecycleState state : List.of(
        AnalysisRunLifecycleState.QUEUED,
        AnalysisRunLifecycleState.RUNNING,
        AnalysisRunLifecycleState.FINISHED)) {
      AnalysisRunReference runReference = context(runId, state, false).run();
      assertThatThrownBy(() -> currentCorrectionControlFailure(store, runReference, planSha256))
          .isInstanceOf(IllegalArgumentException.class);
    }

    AnalysisRunReference failedRun = context(runId, AnalysisRunLifecycleState.FAILED, false).run();
    assertThat(currentCorrectionControlFailure(store, failedRun, planSha256)).isEqualTo(failure);

    Path emptyJournal = Files.createDirectory(directory.resolve("missing-terminal-control-journal"));
    PrivateModelJobResultStore emptyStore =
        new PrivateModelJobResultStore(emptyJournal, runId, "ontology-current-correction-control");
    assertThat(currentCorrectionControlFailure(emptyStore, failedRun, planSha256)).isNull();
  }

  @Test
  void rejectsControlFailureReceiptsBoundToAnotherRunOrPlan() throws Exception {
    AnalysisRunId runId = run('d');
    String planSha256 = seedHash('p');
    AnalysisRunReference failedRun = context(runId, AnalysisRunLifecycleState.FAILED, false).run();

    Path wrongRunJournal = Files.createDirectory(directory.resolve("wrong-control-run-journal"));
    PrivateModelJobResultStore wrongRunStore =
        new PrivateModelJobResultStore(wrongRunJournal, runId, "ontology-current-correction-control");
    wrongRunStore.writeTerminalFailure("control", controlFailure(run('e'), planSha256));
    assertThatThrownBy(() -> currentCorrectionControlFailure(wrongRunStore, failedRun, planSha256))
        .isInstanceOf(IllegalArgumentException.class);

    Path wrongPlanJournal = Files.createDirectory(directory.resolve("wrong-control-plan-journal"));
    PrivateModelJobResultStore wrongPlanStore =
        new PrivateModelJobResultStore(wrongPlanJournal, runId, "ontology-current-correction-control");
    wrongPlanStore.writeTerminalFailure("control", controlFailure(runId, seedHash('q')));
    assertThatThrownBy(() -> currentCorrectionControlFailure(wrongPlanStore, failedRun, planSha256))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static void assertV3(JsonNode result, SummaryContext context, String mode, String state) {
    assertThat(result.path("schemaVersion").asText()).isEqualTo("source-analysis-command-result-v3");
    assertThat(result.path("stage").asText()).isEqualTo("ONTOLOGY_CURRENT_RECORD_CORRECTION");
    assertThat(result.path("runId").asText()).isEqualTo(context.run().runId().value());
    assertThat(result.path("lifecycleState").asText()).isEqualTo(context.run().lifecycleState().name());
    assertThat(result.at("/scope/requiredScopeCompleteMeaning").asText())
        .isEqualTo("INHERITED_SOURCE_SCOPE_COVERAGE");
    assertThat(result.at("/currentCorrection/mode").asText()).isEqualTo(mode);
    assertThat(result.at("/currentCorrection/executionState").asText()).isEqualTo(state);
  }

  private static void assertOutputKeys(JsonNode result) {
    assertThat(textValues(result.at("/outputs/queryableKeys")))
        .contains("ONTOLOGY_VIEW_HTML", "ONTOLOGY_VIEW_MARKDOWN", "ONTOLOGY_BUSINESS_READING")
        .doesNotContain("ONTOLOGY_SOURCE_MAP");
  }

  private static void assertInheritedSource(JsonNode result) {
    assertThat(result.at("/inheritedSource/executionComplete").asBoolean()).isTrue();
    assertThat(result.at("/inheritedSource/contractComplete").asBoolean()).isFalse();
    assertThat(result.at("/inheritedSource/semanticReviewState").asText()).isEqualTo("CONTRACT_INVALID");
    assertThat(result.at("/inheritedSource/admissionState").isNull()).isTrue();
  }

  private JsonNode currentCorrectionJson(SummaryContext context, ObjectNode plan,
      ObjectNode correctionReceipt, ObjectNode failureReceipt) throws Exception {
    return currentCorrectionJson(context, "inspect", plan, correctionReceipt, failureReceipt);
  }

  private JsonNode currentCorrectionJson(SummaryContext context, String operation, ObjectNode plan,
      ObjectNode correctionReceipt, ObjectNode failureReceipt) throws Exception {
    Method method;
    try {
      method = SourceAnalysisCliCommandResult.class.getDeclaredMethod("currentCorrectionJson",
          String.class, AnalysisRunRequest.class, AnalysisRunReference.class, AnalysisRunOutput.class,
          ObjectNode.class, ObjectNode.class, ObjectNode.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("v3 current-correction result projection is missing", missing);
    }
    method.setAccessible(true);
    try {
      return JSON.readTree((String) method.invoke(null, operation, context.request(), context.run(),
          context.output(), plan, correctionReceipt, failureReceipt));
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError(failure.getCause());
    }
  }

  private static ObjectNode controlFailure(AnalysisRunId runId, String planSha256) {
    return JSON.createObjectNode()
        .put("schemaVersion", "ontology-current-correction-control-failure-v1")
        .put("runId", runId.value())
        .put("planSha256", planSha256)
        .put("reasonCode", "CURRENT_CORRECTION_EXECUTION_FAILED")
        .putNull("inheritedSource");
  }

  private static ObjectNode currentCorrectionControlFailure(
      PrivateModelJobResultStore store, AnalysisRunReference run, String planSha256) {
    try {
      Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
      Method method = runtime.getDeclaredMethod("currentCorrectionControlFailure",
          PrivateModelJobResultStore.class, AnalysisRunReference.class, String.class);
      method.setAccessible(true);
      return (ObjectNode) method.invoke(null, store, run, planSha256);
    } catch (ClassNotFoundException | NoSuchMethodException missing) {
      throw new AssertionError("current-correction terminal control receipt reader is missing", missing);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError(failure);
    }
  }

  private static SummaryContext context(AnalysisRunId runId, AnalysisRunLifecycleState lifecycle,
      boolean includeOutput) {
    return context(runId, lifecycle, includeOutput, null);
  }

  private static SummaryContext context(
      AnalysisRunId runId,
      AnalysisRunLifecycleState lifecycle,
      boolean includeOutput,
      OntologyUseKind readingKind) {
    AnalysisRunId sourceRunId = run('b');
    AnalysisStepPublicationReference step05 = step(sourceRunId, AnalysisStepKey.BUSINESS_FLOWS, '1');
    SelectedSourceBasis basis = basis();
    ArtifactControls controls = new ArtifactControls(digest('2'), digest('3'), digest('4'),
        digest('5'), policyRegistry());
    OntologyMaterialInput material = new OntologyMaterialInput(step05, sourceRunId, basis, controls,
        EntryEvidenceContract.ENTRY_SCHEMA);
    OntologyRunInputs inputs = new OntologyRunInputs(OntologyRunInputs.Operation.CATALOG,
        material, null, null, new OntologyProfile(Set.of(), false, Set.of(), 1, 1, 1, 1, 1024, 1024),
        seedHash('6'), Set.of("task:summary-fixture"), null, artifact("model-execution-config", '7'),
        new OntologyRunInputs.ScopedSelection(
            "FRONTEND_REGISTERED", seedHash('8'), readingKind, List.of()));
    AnalysisRunRequest request = AnalysisRunRequest.ontology(inputs, basis);
    AnalysisRunReference run = new AnalysisRunReference(runId,
        new AnalysisRunRequestReference(ArtifactId.parse("run-request:" + seedHash('9')), digest('a')),
        lifecycle);
    AnalysisRunOutput output = null;
    if (includeOutput) {
      OntologyRunOutput ontology = new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
          null, checkpoint(runId, 'c'), step05, basis, inputs.manifestFingerprint(), true, false, false,
          "CONTRACT_INVALID");
      output = AnalysisRunOutput.ontology(ontology);
    }
    return new SummaryContext(request, run, output);
  }

  private static SummaryContext legacyCatalogContext(
      AnalysisRunId runId, AnalysisRunLifecycleState lifecycle) {
    AnalysisRunId sourceRunId = run('b');
    AnalysisStepPublicationReference step05 =
        step(sourceRunId, AnalysisStepKey.BUSINESS_FLOWS, '1');
    SelectedSourceBasis basis = basis();
    ArtifactControls controls =
        new ArtifactControls(digest('2'), digest('3'), digest('4'), digest('5'), policyRegistry());
    OntologyMaterialInput material =
        new OntologyMaterialInput(
            step05, sourceRunId, basis, controls, EntryEvidenceContract.ENTRY_SCHEMA);
    OntologyRunInputs inputs =
        new OntologyRunInputs(
            OntologyRunInputs.Operation.CATALOG,
            material,
            null,
            null,
            new OntologyProfile(Set.of(), false, Set.of(), 1, 1, 1, 1, 1024, 1024),
            seedHash('6'),
            Set.of(),
            singleCheckpoint(sourceRunId),
            artifact("model-execution-config", '7'));
    AnalysisRunRequest request = AnalysisRunRequest.ontology(inputs, basis);
    AnalysisRunReference run =
        new AnalysisRunReference(
            runId,
            new AnalysisRunRequestReference(
                ArtifactId.parse("run-request:" + seedHash('9')), digest('a')),
            lifecycle);
    return new SummaryContext(request, run, null);
  }

  private ObjectNode plan(boolean adopt, SavedCandidate candidate, String privateFileMarker) {
    AnalysisRunId sourceRunId = run('b');
    ObjectNode plan = JSON.createObjectNode()
        .put("schemaVersion", "ontology-refinement-plan-v17")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW");
    plan.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint(sourceRunId, 'd')));
    plan.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint(sourceRunId, 'e')));
    plan.putArray("tasks");
    ObjectNode item = plan.putArray("currentRecordCorrections").addObject();
    item.putArray("historicalPolicies");
    ObjectNode branch = item.putObject(adopt ? "adoptSavedPatch" : "newRequest");
    branch.set("policy", file(privateFileMarker + ".json", 'f'));
    if (adopt) {
      if (candidate == null) throw new IllegalArgumentException("saved patch fixture required");
      branch.set("acceptance", file("PRIVATE_ACCEPTANCE_CANARY.json", '1'));
      branch.put("expectedAuthor", candidate.acceptance().path("author").asText());
      branch.put("expectedCurrentEditBeforeSha256", candidate.acceptance().path("currentEditBeforeSha256").asText());
      branch.put("expectedViewBeforeSha256", candidate.acceptance().path("viewBeforeSha256").asText());
      branch.set("candidate", candidate.acceptance().path("candidate").deepCopy());
    }
    return plan;
  }

  private ObjectNode currentCorrectionReceipt(SummaryContext context, ObjectNode plan,
      SavedCandidate saved, String mode, int modelStarts, List<String> tasks, String disposition,
      boolean applied, ObjectNode acceptance) throws Exception {
    Object candidate = saved.candidate();
    ObjectNode candidateReceipt = candidateReceipt(candidate);
    ArrayNode sourceReceipts = (ArrayNode) invokeMember(candidate, "sourceReceipts");
    ObjectNode correction = JSON.createObjectNode()
        .put("schemaVersion", "ontology-current-record-correction-binding-v1")
        .put("stableIdentity", saved.acceptance().path("stableIdentity").asText())
        .put("policySha256", stringMember(candidate, "policySha256"))
        .put("retainedNativeBeforeSha256", saved.acceptance().path("currentEditBeforeSha256").asText())
        .put("currentEditBeforeSha256", saved.acceptance().path("currentEditBeforeSha256").asText())
        .put("viewBeforeSha256", saved.acceptance().path("viewBeforeSha256").asText())
        .put("disposition", disposition)
        .put("applied", applied)
        .put("effectiveAfterSha256", saved.acceptance().path("candidate").path("afterSha256").asText());
    correction.set("currentCheckpoint", saved.acceptance().path("currentCheckpoint").deepCopy());
    correction.set("handoffCheckpoint", plan.path("semanticHandoffCheckpoint").deepCopy());
    correction.set("candidate", candidateReceipt);
    correction.set("sourceReceipts", sourceReceipts.deepCopy());
    correction.set("changedFields", JSON.valueToTree(invokeMember(candidate, "changedFields")));
    correction.set("acceptance", acceptance == null ? JSON.getNodeFactory().nullNode() : acceptance.deepCopy());
    correction.set("carryForwardWitness", JSON.getNodeFactory().nullNode());
    correction.putArray("issues");
    correction.put("publicEffectiveAfterSha256", saved.acceptance().path("candidate").path("afterSha256").asText());
    correction.put("publicationRunId", context.run().runId().value());
    correction.set("baseViewCheckpoint", plan.path("baseViewCheckpoint").deepCopy());
    correction.put("sourceScopeSha256", seedHash('2'));
    correction.put("sourceBasisSha256", hash(OntologyPublicationSupport.metadataNode(context.request().selectedSourceBasis())));

    ObjectNode references = correction.putObject("sourceReferences")
        .put("schemaVersion", "ontology-current-record-source-references-v1");
    ObjectNode policy = (ObjectNode) plan.at("/currentRecordCorrections/0/" + mode + "/policy");
    references.putObject("policy").put("fileName", Path.of(policy.path("file").asText()).getFileName().toString())
        .put("sha256", policy.path("sha256").asText());
    references.putArray("historicalPolicies");
    references.put("sourceTextsSha256", seedHash('3'));
    references.put("projectionInputsSha256", seedHash('4'));
    references.set("candidate", candidateReceipt.deepCopy());
    if (acceptance == null) references.putNull("acceptance");
    else references.putObject("acceptance").put("fileName", "PRIVATE_ACCEPTANCE_CANARY.json")
        .put("sha256", seedHash('1'));
    ObjectNode execution = correction.putObject("execution")
        .put("mode", mode).put("modelStarts", modelStarts);
    ArrayNode taskArray = execution.putArray("tasks");
    tasks.forEach(taskArray::add);
    return correction;
  }

  private ObjectNode candidateReceipt(Object candidate) throws Exception {
    ArrayNode sources = (ArrayNode) invokeMember(candidate, "sourceReceipts");
    return JSON.createObjectNode()
        .put("runId", runIdMember(candidate).value())
        .put("taskKey", stringMember(candidate, "taskKey"))
        .put("inputFingerprint", stringMember(candidate, "inputFingerprint"))
        .put("startedSha256", stringMember(candidate, "startedSha256"))
        .put("outcomeSha256", stringMember(candidate, "outcomeSha256"))
        .put("rawSha256", stringMember(candidate, "rawSha256"))
        .put("afterSha256", stringMember(candidate, "afterSha256"))
        .put("sourceReceiptsSha256", hash(sources));
  }

  private SavedCandidate savedCandidate(String suffix) throws Exception {
    Class<?> type = Class.forName(CANDIDATE_TEST);
    Constructor<?> constructor = type.getDeclaredConstructor();
    constructor.setAccessible(true);
    Object test = constructor.newInstance();
    Field directoryField = type.getDeclaredField("directory");
    directoryField.setAccessible(true);
    directoryField.set(test, directory);
    Method fixtureMethod = type.getDeclaredMethod("fixture", String.class);
    fixtureMethod.setAccessible(true);
    Object fixture = invoke(fixtureMethod, test, suffix);
    return new SavedCandidate(invokeMember(fixture, "candidate"), (ObjectNode) invokeMember(fixture, "acceptance"));
  }

  private ObjectNode file(String name, char fill) {
    return JSON.createObjectNode().put("file", Path.of("/private", name).normalize().toString())
        .put("sha256", seedHash(fill));
  }

  private static AnalysisRunId candidateRunId(SavedCandidate candidate) {
    return runIdMember(candidate.candidate());
  }

  private static String candidateTaskKey(SavedCandidate candidate) throws Exception {
    return stringMember(candidate.candidate(), "taskKey");
  }

  private static AnalysisRunId run(char fill) {
    return AnalysisRunId.parse("analysis-run:" + seedHash(fill));
  }

  private static SelectedSourceBasis basis() {
    AnalysisRunId preparationRun = run('g');
    ArtifactId snapshot = ArtifactId.parse("snapshot:" + seedHash('h'));
    ArtifactPolicyRegistryReference registry = policyRegistry();
    PreparedSourceReference prepared = new PreparedSourceReference(snapshot,
        step(preparationRun, AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, 'i'), artifact("schema-bundle", 'j'), registry);
    return new SelectedSourceBasis(SelectedSourceBasis.Kind.PREPARED_V1, prepared, null, snapshot, digest('k'));
  }

  private static ArtifactPolicyRegistryReference policyRegistry() {
    return new ArtifactPolicyRegistryReference(
        ArtifactId.parse("artifact-policy-registry:" + seedHash('l')), digest('m'));
  }

  private static ArtifactReference artifact(String prefix, char fill) {
    return new ArtifactReference(ArtifactId.parse(prefix + ":" + seedHash(fill)), digest(fill));
  }

  private static AnalysisStepPublicationReference step(AnalysisRunId runId, AnalysisStepKey key, char fill) {
    return new AnalysisStepPublicationReference(new AnalysisStepPublicationAddress(runId, key),
        AnalysisStepArtifactRoot.parse("analysis-step-root:" + seedHash(fill)),
        AnalysisStepReceiptId.parse("analysis-step-receipt:" + seedHash(fill)), digest(fill));
  }

  private static ModulePublicationReference checkpoint(AnalysisRunId runId, char fill) {
    return new ModulePublicationReference(new AnalysisStepModuleAddress(runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE,
        6, "ontology-catalog-publisher"), ModuleArtifactRoot.parse("module-root:" + seedHash(fill)),
        ModuleReceiptId.parse("module-receipt:" + seedHash(fill)), digest(fill));
  }

  private static ModulePublicationReference singleCheckpoint(AnalysisRunId runId) {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            runId, AnalysisStepKey.FLOW_INTERPRETATION, 12, "ontology-single-recognizer"),
        ModuleArtifactRoot.parse("module-root:" + seedHash('n')),
        ModuleReceiptId.parse("module-receipt:" + seedHash('o')),
        digest('p'));
  }

  private static Sha256Digest digest(char fill) {
    return Sha256Digest.parse(seedHash(fill));
  }

  private static String seedHash(char fill) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(String.valueOf(fill).getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  private static String hash(JsonNode node) throws Exception {
    return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
        .digest(CANONICAL.encodeCanonical(node).copyToByteArray()));
  }

  private static List<String> textValues(JsonNode values) {
    java.util.ArrayList<String> result = new java.util.ArrayList<>();
    values.forEach(value -> result.add(value.asText()));
    return List.copyOf(result);
  }

  private static Object invokeMember(Object receiver, String name) throws Exception {
    Method method = receiver.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return invoke(method, receiver);
  }

  private static String stringMember(Object receiver, String name) throws Exception {
    return invokeMember(receiver, name).toString();
  }

  private static AnalysisRunId runIdMember(Object candidate) {
    try {
      return (AnalysisRunId) invokeMember(candidate, "runId");
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  private static Object invoke(Method method, Object receiver, Object... args) throws Exception {
    try {
      return method.invoke(receiver, args);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw new AssertionError(failure.getCause());
    }
  }

  private record SummaryContext(AnalysisRunRequest request, AnalysisRunReference run, AnalysisRunOutput output) {}
  private record SavedCandidate(Object candidate, ObjectNode acceptance) {}
}
