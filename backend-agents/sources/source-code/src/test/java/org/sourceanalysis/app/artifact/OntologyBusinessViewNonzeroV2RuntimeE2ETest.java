package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.io.CleanupMode;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader;
import org.sourceanalysis.app.analysis.inventory.SourcePreparationReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay;
import org.sourceanalysis.app.capture.preparation.PreparedSourceArchive;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;

/** Direct CLI/runtime regression for a fresh nonzero, slot-bound v2 refinement. */
public class OntologyBusinessViewNonzeroV2RuntimeE2ETest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String RUNTIME_CLASS =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";
  private static final String USE_RUNTIME_TEST =
      "org.sourceanalysis.app.artifact.OntologyUseConfiguredRuntimeTest";
  private static final String RESPONSE_VERSION = "ontology-refinement-response-v2";
  private static final String MATERIAL_VERSION = "ontology-refinement-material-v2";
  private static final String R2_GENERAL_LINK_BINDING_TASK_ENV =
      "P11_CONFIGURED_FAKE_R2_GENERAL_LINK_BINDING_TASK_REF";
  private static final String D1_BUILD_LINK_SLOT_ENV =
      "P11_CONFIGURED_FAKE_BUILD_LINK_SLOT";
  private static final String CUMULATIVE_ORIGIN_SIBLING_VARIANT_ENV =
      "P11_CONFIGURED_FAKE_CUMULATIVE_ORIGIN_SIBLING_VARIANT";
  private static final String D1_BUILD_LINK_SLOT = "slot-live-v2-link";
  private static final String D1_BUILD_TASK_KEY = "a-live-v2-build-task";
  private static final String D2_ISOLATED_LINK_ENV =
      "P11_CONFIGURED_FAKE_BUILD_ISOLATED_TYPED_ENDPOINT";
  private static final String D2_FORWARD_DEPENDENCY_ENV =
      "P11_CONFIGURED_FAKE_BUILD_FORWARD_TYPED_DEPENDENCY";
  private static final String D2_PROTECTED_CLOSURE_ENV =
      "P11_CONFIGURED_FAKE_BUILD_PROTECTED_ISOLATED_CLOSURE";
  private static final String D2_UNKNOWN_ENDPOINT_KEY = "d2-unissued-typed-endpoint";
  private static final String D2_FORWARD_MAIN_KEY = "d2-forward-main";
  private static final String D2_FORWARD_DETAIL_KEY = "d2-forward-detail";
  private static final String D2_FORWARD_INDEPENDENT_KEY = "d2-independent-object";
  private static final String D2_LINK_ENDPOINT_A_KEY = "d2-link-endpoint-a";
  private static final String D2_LINK_ENDPOINT_B_KEY = "d2-link-endpoint-b";

  @TempDir(cleanup = CleanupMode.NEVER) Path temporaryDirectory;

  @BeforeEach
  void usePhysicalTemporaryDirectory() throws IOException {
    temporaryDirectory = temporaryDirectory.toRealPath();
  }

  @Test
  void freshScopedLocalAndMixedV4ParentRunsV6FastBuildAndReopensItsRawSlotBoundProposal()
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(false);
  }

  @Test
  void d1ProtectedV4UsesActualSavedV8LinkTargetAndRejectsSlotAndPreimageDrift()
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(true);
  }

  @Test
  void d2ProtectedV4UsesActualIsolatedBuildLinkAndRejectsOriginDrift() throws Exception {
    runFreshScopedLocalAndMixedV4Parent(false, true);
  }

  @Test
  void d2IsolatedProjectionReplaysForwardTypedDependenciesFromSavedBuildEvidence()
      throws Exception {
    isolatedReplayEvidenceMethod();
    runFreshScopedLocalAndMixedV4Parent(false, true, false, true);
  }

  @Test
  void protectedV18PlanV9PatchesIsolatedBuildTargetAndReplaysForwardDependencyClosure()
      throws Exception {
    isolatedReplayEvidenceMethod();
    runFreshScopedLocalAndMixedV4Parent(false, true, true, true);
  }

  @Test
  void protectedV18PlanV9ExecutesActualPatchV3AndReopensProducerV10Catalog() throws Exception {
    runFreshScopedLocalAndMixedV4Parent(false, false, true);
  }

  @Test
  void protectedV18PlanV9AccumulatesTwoTargetsAcrossCurrentV10AndOriginalV8() throws Exception {
    runFreshScopedLocalAndMixedV4Parent(false, false, true, false, true);
  }

  @Test
  void protectedV18HistoryRoundTwoUsesActualWithheldAttemptWithoutResettingLedger()
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(false, false, true, false, false, true);
  }

  @Test
  void protectedV18HistoryRoundTwoAuthenticatesInvalidJsonTerminalAndRetriesWithoutResettingLedger()
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(
        false, false, true, false, false, true, false, false, true);
  }

  @Test
  void openScopedParentReusesOneValidatedV8BaseChainPerFreshCall() throws Exception {
    runFreshScopedLocalAndMixedV4Parent(false, true, false, false, false, false, true);
  }

  @Test
  void outputBoundScopedParentReopenPreservesCoverageClaimChecksWithoutDuplicateBaseRead()
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(false, true, false, false, false, false, false, true);
  }

  @Test
  void protectedTypedProjectionAcceptsIssuedCanonicalFromBeforeMaterialization() throws Exception {
    runFreshScopedLocalAndMixedV4Parent(
        false, false, false, false, false, false, false, false, false, true);
  }

  private void runFreshScopedLocalAndMixedV4Parent(boolean d1Only) throws Exception {
    runFreshScopedLocalAndMixedV4Parent(d1Only, false, false);
  }

  private void runFreshScopedLocalAndMixedV4Parent(boolean d1Only, boolean d2Only)
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(d1Only, d2Only, false);
  }

  private void runFreshScopedLocalAndMixedV4Parent(
      boolean d1Only, boolean d2Only, boolean protectedV18Only)
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(d1Only, d2Only, protectedV18Only, false);
  }

  private void runFreshScopedLocalAndMixedV4Parent(
      boolean d1Only, boolean d2Only, boolean protectedV18Only, boolean dependencyReplayOnly)
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(
        d1Only, d2Only, protectedV18Only, dependencyReplayOnly, false);
  }

  private void runFreshScopedLocalAndMixedV4Parent(
      boolean d1Only,
      boolean d2Only,
      boolean protectedV18Only,
      boolean dependencyReplayOnly,
      boolean cumulativeProtectedV18Only)
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(
        d1Only, d2Only, protectedV18Only, dependencyReplayOnly, cumulativeProtectedV18Only, false);
  }

  private void runFreshScopedLocalAndMixedV4Parent(
      boolean d1Only,
      boolean d2Only,
      boolean protectedV18Only,
      boolean dependencyReplayOnly,
      boolean cumulativeProtectedV18Only,
      boolean protectedV18HistoryRound2Only)
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(
        d1Only,
        d2Only,
        protectedV18Only,
        dependencyReplayOnly,
        cumulativeProtectedV18Only,
        protectedV18HistoryRound2Only,
        false);
  }

  private void runFreshScopedLocalAndMixedV4Parent(
      boolean d1Only,
      boolean d2Only,
      boolean protectedV18Only,
      boolean dependencyReplayOnly,
      boolean cumulativeProtectedV18Only,
      boolean protectedV18HistoryRound2Only,
      boolean countScopedParentValidationOnly)
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(
        d1Only,
        d2Only,
        protectedV18Only,
        dependencyReplayOnly,
        cumulativeProtectedV18Only,
        protectedV18HistoryRound2Only,
        countScopedParentValidationOnly,
        false);
  }

  private void runFreshScopedLocalAndMixedV4Parent(
      boolean d1Only,
      boolean d2Only,
      boolean protectedV18Only,
      boolean dependencyReplayOnly,
      boolean cumulativeProtectedV18Only,
      boolean protectedV18HistoryRound2Only,
      boolean countScopedParentValidationOnly,
      boolean outputBoundParentOnly)
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(
        d1Only,
        d2Only,
        protectedV18Only,
        dependencyReplayOnly,
        cumulativeProtectedV18Only,
        protectedV18HistoryRound2Only,
        countScopedParentValidationOnly,
        outputBoundParentOnly,
        false);
  }

  private void runFreshScopedLocalAndMixedV4Parent(
      boolean d1Only,
      boolean d2Only,
      boolean protectedV18Only,
      boolean dependencyReplayOnly,
      boolean cumulativeProtectedV18Only,
      boolean protectedV18HistoryRound2Only,
      boolean countScopedParentValidationOnly,
      boolean outputBoundParentOnly,
      boolean invalidJsonHistoryRound1Only)
      throws Exception {
    runFreshScopedLocalAndMixedV4Parent(
        d1Only,
        d2Only,
        protectedV18Only,
        dependencyReplayOnly,
        cumulativeProtectedV18Only,
        protectedV18HistoryRound2Only,
        countScopedParentValidationOnly,
        outputBoundParentOnly,
        invalidJsonHistoryRound1Only,
        false);
  }

  private void runFreshScopedLocalAndMixedV4Parent(
      boolean d1Only,
      boolean d2Only,
      boolean protectedV18Only,
      boolean dependencyReplayOnly,
      boolean cumulativeProtectedV18Only,
      boolean protectedV18HistoryRound2Only,
      boolean countScopedParentValidationOnly,
      boolean outputBoundParentOnly,
      boolean invalidJsonHistoryRound1Only,
      boolean directCanonicalTypedEndpointOnly)
      throws Exception {
    Path root =
        temporaryDirectory.resolve(
            d1Only
                ? "d1-protected-v4-real-link-parent"
                : d2Only
                    ? dependencyReplayOnly
                        ? "d2-protected-v4-forward-dependency-parent"
                        : "d2-protected-v4-isolated-link-parent"
                    : protectedV18Only
                        ? protectedV18HistoryRound2Only
                            ? invalidJsonHistoryRound1Only
                                ? "formal-protected-v18-history-invalid-json-round-two"
                                : "formal-protected-v18-history-round-two"
                            : cumulativeProtectedV18Only
                                ? "formal-protected-v18-cumulative-link-patch"
                                : "formal-protected-v18-link-patch"
                        : countScopedParentValidationOnly
                            ? "v8-parent-validation-counts"
                        : outputBoundParentOnly
                            ? "v8-output-bound-parent-validation"
                        : directCanonicalTypedEndpointOnly
                            ? "protected-canonical-source-endpoint-typed-validation"
                        : "fresh-scoped-local-mixed-v4-parent");
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root, regressionProfile());
    Path capture = Files.createDirectories(root.resolve("provider-capture"));
    invokeUseRuntimeHelper("addScopedStep06V4OutputPolicies", new Class<?>[] {Path.class}, fixture.configFile());
    addScopedV4AndRefinementV5Policies(fixture.configFile());
    addScopedReferenceV3OutputPolicies(fixture.configFile());
    addNativeAdoptionOutputPolicies(fixture.configFile());
    if (protectedV18Only) {
      addProtectedByTargetV10OutputPolicies(fixture.configFile());
      assertProtectedByTargetV10OutputPoliciesResolve(fixture.configFile());
    }
    invokeUseRuntimeHelper(
        "assertNativeAdoptionOutputPoliciesResolve", new Class<?>[] {Path.class}, fixture.configFile());
    invokeUseRuntimeHelper(
        "installActualTransport",
        new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class},
        fixture,
        capture);
    installV2AwareTransport(fixture, capture);

    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    config.with("ontology").putArray("selectedSingleTaskRefs");
    config.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), CANONICAL.encodeCanonical(config).copyToByteArray());
    Map<String, String> environment = new java.util.HashMap<>();
    environment.put("P11_CODEX_HOME", codexHome.toString());
    if (d1Only || d2Only || protectedV18Only || directCanonicalTypedEndpointOnly)
      environment.put(D1_BUILD_LINK_SLOT_ENV, D1_BUILD_LINK_SLOT);
    if (d2Only) environment.put(D2_ISOLATED_LINK_ENV, "1");
    if (dependencyReplayOnly) environment.put(D2_FORWARD_DEPENDENCY_ENV, "1");
    if (d2Only && protectedV18Only && dependencyReplayOnly) {
      environment.put(D2_PROTECTED_CLOSURE_ENV, "1");
    }

    List<String> entryIds = EntryEvidenceCanonicalStoreContractTest.entryIds(2);
    Invocation localStart =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-single",
            "--scope",
            "frontend-registered",
            "--include-entry",
            entryIds.get(0),
            "--include-entry",
            entryIds.get(1),
            "--max-starts",
            "64");
    assertThat(localStart.exitCode()).as(localStart.errors()).isZero();
    String localRun = runId(localStart);
    Invocation localExecution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            localRun);
    assertThat(localExecution.exitCode()).as(localExecution.errors()).isZero();
    assertThat(localExecution.output()).contains("lifecycleState=FINISHED");
    int providerCallsAfterLocal = requestCount(capture);
    assertThat(providerCallsAfterLocal).as("the schema-valid LOCAL fixture used its provider").isPositive();

    Object localConfiguredStores = configuredStores(fixture.configFile());
    try (AutoCloseable stores = (AutoCloseable) localConfiguredStores) {
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      PersistedAnalysisRunRequest localPersisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              runStore, AnalysisRunId.parse(localRun));
      ObjectNode localFrozen = frozenFor(root.resolve("journal"), localPersisted.request());
      var manifest =
          org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.reopen(
              (ObjectNode) localFrozen.path("useExecution").path("useManifest"));
      Set<String> selectedTasks =
          Set.copyOf(textValues(localFrozen.path("selectedScope").path("taskRefs")));
      String r2GeneralLinkTask =
          manifest.tasks().stream()
              .filter(task -> selectedTasks.contains(task.taskRef()))
              .filter(task -> "REFERENCE".equals(task.kind().name()))
              .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
              .map(
                  org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.Task
                      ::taskRef)
              .sorted()
              .findFirst()
              .orElseThrow(
                  () -> new AssertionError("the actual frozen scope has no R2 GENERAL_LINK task"));
      environment.put(R2_GENERAL_LINK_BINDING_TASK_ENV, r2GeneralLinkTask);
    }

    Invocation catalogStart =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-catalog",
            "--scope",
            "frontend-registered",
            "--include-entry",
            entryIds.get(0),
            "--include-entry",
            entryIds.get(1),
            "--prerequisite-run",
            localRun,
            "--max-starts",
            "64");
    assertThat(catalogStart.exitCode()).as(catalogStart.errors()).isZero();
    String catalogRun = runId(catalogStart);
    assertThat(requestCount(capture)).isEqualTo(providerCallsAfterLocal);

    Invocation catalogExecution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-catalog",
            "--run",
            catalogRun);
    assertThat(catalogExecution.exitCode()).as(catalogExecution.errors()).isZero();
    assertThat(catalogExecution.output()).contains("lifecycleState=FINISHED");
    int providerCallsAfterCatalog = requestCount(capture);
    assertThat(providerCallsAfterCatalog).isGreaterThan(providerCallsAfterLocal);

    ModulePublicationReference baseCheckpoint;
    SelectedSourceBasis sourceBasis;
    OntologyRefinementInput refinementBase;
    List<String> scopedTaskRefs;
    List<String> stageTaskRefs;
    ObjectNode candidate;
    ObjectNode linkEndpointCandidate;
    try (AutoCloseable stores = configuredStores(fixture.configFile())) {
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      AnalysisRunId catalogRunId = AnalysisRunId.parse(catalogRun);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, catalogRunId).orElseThrow();
      baseCheckpoint = output.ontologyOutput().catalogCheckpoint();
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(runStore, catalogRunId);
      sourceBasis = persisted.request().selectedSourceBasis();
      scopedTaskRefs =
          persisted.request().ontologyInputs().selectedTaskRefs().stream().sorted().toList();
      assertThat(baseCheckpoint).isNotNull();
      assertThat(scopedTaskRefs).isNotEmpty();

      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          component(stores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
      String scopeFingerprint = sha256(CANONICAL.encodeCanonical(JSON.valueToTree(scopedTaskRefs)));
      OntologyRefinementInput base =
          new OntologyArtifactReader(modules, evidenceSteps)
              .openScopedRefinementBase(
                  baseCheckpoint,
                  sourceBasis,
                  new OntologyRefinementInput.Scope(scopeFingerprint, scopedTaskRefs),
                  new OntologyRefinementInput.Budget("live-v6-fast-build", 1, 1, 0));
      refinementBase = base;
      JsonNode baseWire = base.toJson();
      Set<String> priorTaskRefs =
          Set.copyOf(textValues(baseWire.path("baseCheckpoint").path("priorTaskRefs")));
      assertThat(priorTaskRefs).as("the mixed CATALOG parent carries its real LOCAL prerequisite")
          .isNotEmpty();
      stageTaskRefs = textValues(baseWire.path("baseCheckpoint").path("stageTaskRefs"));
      assertThat(stageTaskRefs).isNotEmpty();
      List<ObjectNode> localObjectCandidates =
          base.canonicalCandidateMenu(scopedTaskRefs).stream()
              .filter(row -> priorTaskRefs.contains(row.path("taskRef").asText()))
              .filter(row -> "objects".equals(row.path("category").asText()))
              .filter(row -> row.path("sourceFacets").isArray() && !row.path("sourceFacets").isEmpty())
              .toList();
      candidate = localObjectCandidates.get(0).deepCopy();
      candidate
          .put("role", "PRIMARY_LOCAL_ENTITY");
      if (environment.containsKey(D1_BUILD_LINK_SLOT_ENV)) {
        assertThat(localObjectCandidates)
            .as("the independent link slot needs two already-issued LOCAL object members")
            .hasSizeGreaterThanOrEqualTo(2);
        linkEndpointCandidate = localObjectCandidates.get(1).deepCopy();
        linkEndpointCandidate.put("role", "SECONDARY_LOCAL_ENTITY");
      } else {
        linkEndpointCandidate = null;
      }
    }

    String targetTaskRef = candidate.path("taskRef").asText();
    SourceMenuSelection sourceSelection =
        sourceMenuWithLocator(fixture.configFile(), environment, catalogRun, stageTaskRefs);
    String sourceTaskRef = sourceSelection.taskRef();
    assertThat(sourceTaskRef).isNotEqualTo(targetTaskRef);
    assertThat(stageTaskRefs).doesNotContain(targetTaskRef);
    JsonNode sourceMenu = sourceSelection.menu();
    assertThat(sourceMenu.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-source-menu-v1");
    assertThat(sourceMenu.path("baseCatalogCheckpoint"))
        .isEqualTo(moduleReferenceWire(baseCheckpoint));
    JsonNode sourceAddress = sourceSelection.sourceAddress();
    assertThat(sourceAddress).as("the issued menu contains a physical source slice").isNotNull();

    String planId = "live-v6-nonzero-v2-build";
    String scopeFingerprint = sha256(CANONICAL.encodeCanonical(JSON.valueToTree(scopedTaskRefs)));
    String slotKey = "slot-live-v2-object";
    ObjectNode task = JSON.createObjectNode();
    task.put("taskKey", "z-live-v2-build-task");
    task.put("kind", "BUILD");
    task.put("question", "Describe the registered target object from the supplied source slice.");
    List<String> buildScopeTaskRefs = new ArrayList<>();
    buildScopeTaskRefs.add(targetTaskRef);
    if (linkEndpointCandidate != null) {
      buildScopeTaskRefs.add(linkEndpointCandidate.path("taskRef").asText());
    }
    buildScopeTaskRefs.add(sourceTaskRef);
    buildScopeTaskRefs.stream().distinct().sorted().forEach(task.putArray("scopeTaskRefs")::add);
    task.putArray("candidateMenu").add(candidate.deepCopy());
    if (linkEndpointCandidate != null) {
      task.withArray("candidateMenu").add(linkEndpointCandidate.deepCopy());
    }
    task.putArray("recordKinds").add("objects");
    if (environment.containsKey(D1_BUILD_LINK_SLOT_ENV)) {
      task.withArray("recordKinds").add("links");
    }
    JsonNode providerConfiguration = config.path("modelJobs").path("provider");
    task.putObject("modelConfiguration")
        .put("model", providerConfiguration.path("model").asText())
        .put("reasoningEffort", providerConfiguration.path("reasoningEffort").asText())
        .put("serviceTier", "fast")
        .put("fastMode", true);
    ObjectNode taskSource = task.putArray("sourceMenu").addObject();
    for (String field : List.of("shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef")) {
      taskSource.set(field, sourceAddress.path(field).deepCopy());
    }
    ObjectNode slot = JSON.createObjectNode();
    slot.set("targetRef", candidate.path("sourceFacets").get(0).deepCopy());
    slot.set("facet", candidate.path("record").deepCopy());
    slot.putArray("requestedKinds").add("objects");
    ObjectNode sourceRoles = slot.putObject("sourceRoles");
    String sourceShortKey = sourceAddress.path("shortKey").asText();
    sourceRoles.putArray("readableSourceKeys").add(sourceShortKey);
    sourceRoles.putArray("supportSourceKeys").add(sourceShortKey);
    sourceRoles.putObject("byRole").putArray("SOURCE").add(sourceShortKey);

    ObjectNode taskEnvelope = JSON.createObjectNode();
    taskEnvelope.set("task", task);
    taskEnvelope.put("sourceMenuReceiptSha256", sourceMenu.path("sourceMenuReceiptSha256").asText());
    ObjectNode targetSlots = taskEnvelope.putObject("targetSlots");
    targetSlots.set(slotKey, slot);
    if (environment.containsKey(D1_BUILD_LINK_SLOT_ENV)) {
      ObjectNode linkSlot = slot.deepCopy();
      linkSlot.withArray("requestedKinds").removeAll().add("objects").add("links");
      targetSlots.set(environment.get(D1_BUILD_LINK_SLOT_ENV), linkSlot);
    }
    ObjectNode secondTaskEnvelope = taskEnvelope.deepCopy();
    ((ObjectNode) secondTaskEnvelope.path("task")).put("taskKey", "a-live-v2-build-task");

    ObjectNode plan = JSON.createObjectNode();
    plan.put("schemaVersion", "ontology-refinement-plan-v6");
    plan.put("planId", planId);
    plan.set("baseCatalogCheckpoint", OntologyPublicationSupport.metadataNode(baseCheckpoint));
    ObjectNode scope = plan.putObject("scope");
    scope.put("fingerprint", scopeFingerprint);
    scope.set("taskRefs", JSON.valueToTree(scopedTaskRefs));
    plan.putObject("budget").put("maxStarts", 2).put("maxConcurrency", 1);
    plan.putNull("privateImport");
    plan.putNull("historicalReplay");
    plan.putNull("reviewedSupplement");
    plan.putNull("recordCorrectionPolicy");
    plan.putArray("tasks").add(taskEnvelope).add(secondTaskEnvelope);
    assertThat(fieldNames(plan))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "planId",
            "baseCatalogCheckpoint",
            "scope",
            "budget",
            "privateImport",
            "historicalReplay",
            "reviewedSupplement",
            "recordCorrectionPolicy",
            "tasks");

    Path planPath = root.resolve("live-v6-nonzero-plan.json");
    writeCanonical(planPath, plan);

    ObjectNode compactPlan = plan.deepCopy();
    compactPlan.put("schemaVersion", "ontology-refinement-plan-v7");
    compactPlan.put("planId", "live-v7-nonzero-v2-build");
    compactPlan.putObject("budget").put("maxStarts", 1).put("maxConcurrency", 1);
    compactPlan.putArray("tasks").add(taskEnvelope.deepCopy());
    Path compactPlanPath = root.resolve("live-v7-nonzero-plan.json");
    writeCanonical(compactPlanPath, compactPlan);

    ObjectNode fingerprintDrift = plan.deepCopy();
    ObjectNode driftCandidate =
        (ObjectNode) fingerprintDrift.at("/tasks/0/task/candidateMenu/0");
    ObjectNode driftFacet = (ObjectNode) driftCandidate.path("sourceFacets").get(0);
    driftFacet.put("responseFingerprint", "f".repeat(64));
    String driftDigest = sha256(CANONICAL.encodeCanonical(driftFacet).copyToByteArray());
    driftCandidate.put("key", "raw-record-v1-" + driftDigest);
    driftCandidate.put("shortKey", "raw-candidate-v1-" + driftDigest);
    ((ObjectNode) fingerprintDrift.at("/tasks/0/targetSlots/slot-live-v2-object"))
        .set("targetRef", driftFacet.deepCopy());
    Path fingerprintDriftPath = root.resolve("live-v6-fingerprint-drift.json");
    writeCanonical(fingerprintDriftPath, fingerprintDrift);
    int callsBeforeFingerprintDrift = requestCount(capture);
    Invocation fingerprintDriftStart =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            fingerprintDriftPath.toString());
    assertThat(fingerprintDriftStart.exitCode())
        .as("a canonical candidate with a recomputed key cannot hide response-fingerprint drift")
        .isNotZero();
    assertThat(requestCount(capture)).isEqualTo(callsBeforeFingerprintDrift);

    Path recipePath = root.resolve("legacy-v5-business-view-recipe.json");
    ObjectNode recipe =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-business-view-import-recipe-v1")
            .put("fixture", "legacy nonzero-task rejection");
    writeCanonical(recipePath, recipe);
    ObjectNode nonemptyV5 = plan.deepCopy();
    nonemptyV5.put("schemaVersion", "ontology-refinement-plan-v5");
    nonemptyV5.putObject("businessViewRecipe")
        .put("path", recipePath.toAbsolutePath().normalize().toString())
        .put("sha256", sha256(Files.readAllBytes(recipePath)));
    Path nonemptyV5Path = root.resolve("legacy-v5-nonempty-rejected.json");
    writeCanonical(nonemptyV5Path, nonemptyV5);
    int callsBeforeLegacyV5 = requestCount(capture);
    Invocation legacyV5 =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            nonemptyV5Path.toString());
    assertThat(legacyV5.exitCode()).as("historical v5 remains zero-task only").isNotZero();
    assertThat(requestCount(capture)).isEqualTo(callsBeforeLegacyV5);

    int callsBeforeRefinementStart = requestCount(capture);
    Invocation refinementStart =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            planPath.toString());
    assertThat(refinementStart.exitCode()).as(refinementStart.errors()).isZero();
    String refinementRun = runId(refinementStart);
    assertThat(refinementRun).isNotEqualTo(catalogRun);
    assertThat(requestCount(capture)).isEqualTo(callsBeforeRefinementStart);

    Invocation refinementExecution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            refinementRun,
            "--refinement-plan",
            planPath.toString());
    assertThat(refinementExecution.exitCode()).as(refinementExecution.errors()).isZero();
    assertThat(refinementExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture)).isEqualTo(callsBeforeRefinementStart + 2);

    Path latestPrompt = capture.resolve("exec-" + (callsBeforeRefinementStart + 2) + ".prompt");
    Path latestSchema = capture.resolve("exec-" + (callsBeforeRefinementStart + 2) + ".schema");
    Path latestResponse = capture.resolve("exec-" + (callsBeforeRefinementStart + 2) + ".response");
    List<String> providerArguments =
        Files.readAllLines(
            capture.resolve("exec-" + (callsBeforeRefinementStart + 2) + ".args"),
            StandardCharsets.UTF_8);
    assertThat(providerArguments).contains("service_tier=\"fast\"");
    assertThat(hasAdjacentPair(providerArguments, "--enable", "fast_mode")).isTrue();

    String prompt = Files.readString(latestPrompt, StandardCharsets.UTF_8);
    JsonNode presented = structuredInput(prompt);
    JsonNode schema = JSON.readTree(Files.readAllBytes(latestSchema));
    assertThat(presented.path("schemaVersion").asText()).isEqualTo(MATERIAL_VERSION);
    assertThat(presented.path("targetSlots").path(slotKey).has("targetRef")).isFalse();
    assertThat(presented.path("targetSlots").path(slotKey).path("facet"))
        .isEqualTo(candidate.path("record"));
    assertThat(presented.path("targetSlots").path(slotKey).path("sourceRoles"))
        .isEqualTo(slot.path("sourceRoles"));
    String linkSlotKey = environment.get(D1_BUILD_LINK_SLOT_ENV);
    if (linkSlotKey != null) {
      assertThat(textValues(presented.path("targetSlots").path(linkSlotKey).path("requestedKinds")))
          .containsExactly("objects", "links");
    }
    assertThat(schema.at("/properties/schemaVersion/const").asText()).isEqualTo(RESPONSE_VERSION);
    assertThat(schema.at("/properties/byTarget/properties").has(slotKey)).isTrue();
    if (linkSlotKey != null) {
      assertThat(schema.at("/properties/byTarget/properties").has(linkSlotKey)).isTrue();
    }

    ObjectNode response = (ObjectNode) JSON.readTree(Files.readAllBytes(latestResponse));
    assertThat(response.path("schemaVersion").asText()).isEqualTo(RESPONSE_VERSION);
    assertThat(response.path("taskKey").asText()).isEqualTo("a-live-v2-build-task");
    assertThat(response.at("/byTarget/slot-live-v2-object/records/objects")).hasSize(1);
    if (linkSlotKey != null) {
      JsonNode savedLink = response.at("/byTarget/slot-live-v2-link/records/links/0");
      assertThat(response.at("/byTarget/slot-live-v2-link/records/links")).hasSize(1);
      JsonNode linkSlotObjects = response.at("/byTarget/slot-live-v2-link/records/objects");
      List<String> sameResponseObjectKeys = new ArrayList<>();
      for (JsonNode object : linkSlotObjects) {
        sameResponseObjectKeys.add(object.path("key").asText());
      }
      if (dependencyReplayOnly) {
        assertThat(linkSlotObjects).hasSize(5);
        assertThat(sameResponseObjectKeys)
            .containsExactlyInAnyOrder(
                D2_FORWARD_MAIN_KEY,
                D2_FORWARD_DETAIL_KEY,
                D2_FORWARD_INDEPENDENT_KEY,
                D2_LINK_ENDPOINT_A_KEY,
                D2_LINK_ENDPOINT_B_KEY);
        boolean protectedClosure = environment.containsKey(D2_PROTECTED_CLOSURE_ENV);
        String expectedFrom =
            protectedClosure ? D2_FORWARD_MAIN_KEY : D2_LINK_ENDPOINT_A_KEY;
        assertThat(savedLink.path("from").asText()).isEqualTo(expectedFrom);
        assertThat(savedLink.path("referenceDirection").path("fromRef").asText())
            .isEqualTo(expectedFrom);
        assertThat(savedLink.path("to").asText()).isEqualTo(D2_UNKNOWN_ENDPOINT_KEY);
        assertThat(savedLink.path("referenceDirection").path("toRef").asText())
            .isEqualTo(D2_UNKNOWN_ENDPOINT_KEY);
        assertThat(savedLink.path("connections").path(0).path("holderRef").asText())
            .isEqualTo(expectedFrom);
        assertThat(savedLink.path("connections").path(0).path("targetRef").asText())
            .isEqualTo(D2_UNKNOWN_ENDPOINT_KEY);
      } else if (d2Only) {
        assertThat(linkSlotObjects).hasSize(2);
        assertThat(savedLink.path("from").asText()).isEqualTo(D2_LINK_ENDPOINT_A_KEY);
        assertThat(savedLink.path("to").asText()).isEqualTo(D2_UNKNOWN_ENDPOINT_KEY);
        assertThat(savedLink.path("referenceDirection").path("fromRef").asText())
            .isEqualTo(D2_LINK_ENDPOINT_A_KEY);
        assertThat(savedLink.path("referenceDirection").path("toRef").asText())
            .isEqualTo(D2_UNKNOWN_ENDPOINT_KEY);
        assertThat(sameResponseObjectKeys).contains(savedLink.path("from").asText());
      } else {
        assertThat(linkSlotObjects).hasSize(2);
        assertThat(new LinkedHashSet<>(sameResponseObjectKeys)).hasSize(2);
        assertThat(sameResponseObjectKeys)
            .contains(savedLink.path("from").asText(), savedLink.path("to").asText());
      }
      assertThat(savedLink.path("connections")).hasSize(2);
    }

    ModulePublicationReference refinedCheckpoint;
    JsonNode reopened;
    try (AutoCloseable stores = configuredStores(fixture.configFile())) {
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      AnalysisRunOutput refinedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(refinementRun))
              .orElseThrow();
      refinedCheckpoint = refinedOutput.ontologyOutput().catalogCheckpoint();
      assertThat(refinedCheckpoint).isNotNull();
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          component(stores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
      PreparedSourceArchive archive =
          new PreparedSourceArchive(component(stores, "preparedArchive", Path.class));
      PreparedVerifiedSourceTextReader sourceTextReader =
          new PreparedVerifiedSourceTextReader(
              new SourcePreparationReader(
                  component(stores, "sourceModules", CanonicalModuleArtifactStore.class),
                  component(stores, "sourceSteps", CanonicalAnalysisStepArtifactStore.class),
                  archive),
              archive);
      ReopenedModulePublication publication = modules.reopen(refinedCheckpoint);
      JsonNode log = jsonlDocument(publication, "ontology-refinement.jsonl");
      JsonNode rawArtifact = null;
      for (JsonNode row : log.path("rows")) {
        if ("a-live-v2-build-task".equals(row.path("rawArtifact").path("taskRef").asText())) {
          rawArtifact = row.path("rawArtifact");
          break;
        }
      }
      assertThat(rawArtifact).isNotNull();
      assertThat(rawArtifact.path("diagnostic").asText())
          .isEqualTo("ACTUAL_MODEL_RESPONSE_CAPTURED");
      assertThat(rawArtifact.path("rawBytes").asText())
          .isEqualTo(Files.readString(latestResponse, StandardCharsets.UTF_8));

      JsonNode privateSourceMap = jsonlDocument(publication, "ontology-source-map.jsonl");
      JsonNode readingEvidence = null;
      List<JsonNode> readingRows = new ArrayList<>();
      List<String> readingRefs = new ArrayList<>();
      for (JsonNode row : privateSourceMap.path("rows")) {
        if (row.path("ref").asText().startsWith("refinement-reading:")) {
          readingRefs.add(row.path("ref").asText());
          readingRows.add(row.path("value"));
          if ("a-live-v2-build-task".equals(row.path("value").path("taskKey").asText())) {
            readingEvidence = row.path("value");
          }
        }
      }
      assertThat(readingRefs)
          .containsExactly(
              "refinement-reading:a-live-v2-build-task",
              "refinement-reading:z-live-v2-build-task");
      List<JsonNode> readingRowsInSequence =
          readingRows.stream()
              .sorted(java.util.Comparator.comparingInt(value -> value.path("sequence").asInt(-1)))
              .toList();
      assertThat(readingRowsInSequence.stream().map(value -> value.path("taskKey").asText()).toList())
          .containsExactly("z-live-v2-build-task", "a-live-v2-build-task");
      assertThat(readingRowsInSequence.stream().map(value -> value.path("sequence").asInt(-1)).toList())
          .containsExactly(0, 1);
      assertThat(readingEvidence).isNotNull();
      assertThat(readingEvidence.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-reading-evidence-v2");
      assertThat(readingEvidence.path("taskKey").asText()).isEqualTo("a-live-v2-build-task");
      assertThat(readingEvidence.path("sequence").asInt(-1)).isEqualTo(1);
      assertThat(
              readingEvidence.at("/actualInput/targetSlots/slot-live-v2-object/targetRef"))
          .isEqualTo(slot.path("targetRef"));
      assertThat(readingEvidence.path("actualInput").path("sourceUnits")).isNotEmpty();
      assertThat(readingEvidence.path("actualInput").path("bodyStore")).isNotEmpty();
      JsonNode readingResult = readingEvidence.path("readingResult");
      assertThat(readingResult.path("schemaVersion").asText())
          .isEqualTo(OntologyRefinementInput.ReadingResult.VERSION);
      assertThat(readingResult.path("taskKey").asText()).isEqualTo("a-live-v2-build-task");
      assertThat(readingResult.path("kind").asText()).isEqualTo("BUILD");
      assertThat(readingResult.path("response")).isEqualTo(response);
      JsonNode persistedInput =
          JSON.readTree(
              Base64.getDecoder()
                  .decode(readingResult.at("/request/inputBase64").asText()));
      JsonNode persistedSchema =
          JSON.readTree(
              Base64.getDecoder()
                  .decode(readingResult.at("/request/schemaBase64").asText()));
      assertThat(persistedInput).isEqualTo(presented);
      assertThat(persistedSchema).isEqualTo(schema);
      assertThat(persistedInput.path("schemaVersion").asText())
          .isEqualTo(MATERIAL_VERSION);
      assertThat(
              readingResult
                  .at("/metadata/sourceMap/targetSlots/slot-live-v2-object/targetRef"))
          .isEqualTo(slot.path("targetRef"));
      assertThat(readingEvidence.path("rawSha256").asText())
          .isEqualTo(sha256(Files.readAllBytes(latestResponse)));

      if (countScopedParentValidationOnly) {
        assertScopedParentReusesValidatedV8Chain(
            modules,
            evidenceSteps,
            component(stores, "sourceModules", CanonicalModuleArtifactStore.class),
            component(stores, "sourceSteps", CanonicalAnalysisStepArtifactStore.class),
            archive,
            refinedCheckpoint,
            refinementBase,
            plan,
            (ObjectNode) readingEvidence.deepCopy());
        return;
      }
      if (outputBoundParentOnly) {
        assertOutputBoundScopedParentMatchesCoverageRead(
            modules,
            evidenceSteps,
            component(stores, "sourceModules", CanonicalModuleArtifactStore.class),
            component(stores, "sourceSteps", CanonicalAnalysisStepArtifactStore.class),
            archive,
            refinedCheckpoint,
            AnalysisRunId.parse(refinementRun),
            refinedOutput,
            refinementBase,
            plan,
            (ObjectNode) readingEvidence.deepCopy());
        return;
      }

      reopened =
          freshReader(modules, evidenceSteps, sourceTextReader)
              .reopenScopedRefined(refinedCheckpoint)
              .toJson();

      OntologyArtifactReader richParentReader =
          freshReader(modules, evidenceSteps, sourceTextReader);
      Object openedRichParent =
          invokeResult(
              OntologyArtifactReader.class.getMethod(
                  "openScopedRefinementParent", ModulePublicationReference.class),
              richParentReader,
              refinedCheckpoint);
      assertThat(
              invokeResult(
                  openedRichParent.getClass().getMethod("checkpoint"), openedRichParent))
          .isEqualTo(refinedCheckpoint);
      Object reopenedParentInput =
          invokeResult(openedRichParent.getClass().getMethod("input"), openedRichParent);
      ObjectNode reopenedParentInputWire =
          (ObjectNode)
              invokeResult(
                  reopenedParentInput.getClass().getMethod("toJson"), reopenedParentInput);
      Object reopenedParentEffective =
          invokeResult(
              openedRichParent.getClass().getMethod("effectiveCatalog"), openedRichParent);
      ObjectNode reopenedParentEffectiveWire =
          (ObjectNode)
              invokeResult(
                  reopenedParentEffective.getClass().getMethod("toJson"),
                  reopenedParentEffective);
      assertThat(CANONICAL.encodeCanonical(reopenedParentInputWire))
          .isEqualTo(CANONICAL.encodeCanonical(parentInputWithFrozenPlanBudget(refinementBase, plan)));
      assertThat(CANONICAL.encodeCanonical(reopenedParentEffectiveWire))
          .isEqualTo(CANONICAL.encodeCanonical(reopened));
      assertThat(reopenedParentEffectiveWire.path("rawArtifacts"))
          .anySatisfy(
              raw ->
                  assertThat(raw.path("taskRef").asText())
                      .isEqualTo("a-live-v2-build-task"));
      assertThat(reopenedParentEffectiveWire.path("objects"))
          .anySatisfy(
              record ->
                  assertThat(record.path("targetSlot").asText())
                      .isEqualTo("slot-live-v2-object"));

      Map<String, ObjectNode> evidenceByTask = new LinkedHashMap<>();
      for (JsonNode value : readingRowsInSequence) {
        evidenceByTask.put(value.path("taskKey").asText(), (ObjectNode) value.deepCopy());
      }
      assertThat(evidenceByTask.keySet())
          .containsExactly("z-live-v2-build-task", "a-live-v2-build-task");
      ArtifactControls controls = publication.receipt().controls();
      AtomicInteger parentReopens = new AtomicInteger();
      AtomicInteger installs = new AtomicInteger();
      CanonicalModuleArtifactStore observedModules =
          observingStore(modules, parentReopens, installs);
      OntologyCatalogPublisher publisher =
          new OntologyCatalogPublisher(observedModules, evidenceSteps, observedModules, controls);
      OntologyRefinementInput.EffectiveCatalog effectiveForPublish =
          OntologyRefinementInput.EffectiveCatalog.reopen((ObjectNode) reopened);

      Map<String, ObjectNode> badRawDigest = copyEvidence(evidenceByTask);
      badRawDigest.get("z-live-v2-build-task").put("rawSha256", "0".repeat(64));
      assertPublisherRejectsBeforeInstall(
          publisher,
          controls,
          refinementBase,
          effectiveForPublish,
          badRawDigest,
          parentReopens,
          installs,
          "bad-raw-digest");

      Map<String, ObjectNode> badResponse = copyEvidence(evidenceByTask);
      ((ObjectNode)
              badResponse
                  .get("z-live-v2-build-task")
                  .at("/readingResult/response/byTarget/slot-live-v2-object/records/objects/0"))
          .put("name", "response drift must not publish");
      assertPublisherRejectsBeforeInstall(
          publisher,
          controls,
          refinementBase,
          effectiveForPublish,
          badResponse,
          parentReopens,
          installs,
          "bad-response");

      Map<String, ObjectNode> badSlotFingerprint = copyEvidence(evidenceByTask);
      ((ObjectNode)
              badSlotFingerprint
                  .get("z-live-v2-build-task")
                  .at("/actualInput/targetSlots/slot-live-v2-object/targetRef"))
          .put("responseFingerprint", "e".repeat(64));
      assertPublisherRejectsBeforeInstall(
          publisher,
          controls,
          refinementBase,
          effectiveForPublish,
          badSlotFingerprint,
          parentReopens,
          installs,
          "bad-slot-fingerprint");

      Map<String, ObjectNode> duplicateSequence = copyEvidence(evidenceByTask);
      duplicateSequence.get("a-live-v2-build-task").put("sequence", 0);
      assertPublisherRejectsBeforeInstall(
          publisher,
          controls,
          refinementBase,
          effectiveForPublish,
          duplicateSequence,
          parentReopens,
          installs,
          "duplicate-sequence");

      Map<String, ObjectNode> missingSequence = copyEvidence(evidenceByTask);
      missingSequence.get("a-live-v2-build-task").remove("sequence");
      assertPublisherRejectsBeforeInstall(
          publisher,
          controls,
          refinementBase,
          effectiveForPublish,
          missingSequence,
          parentReopens,
          installs,
          "missing-sequence");

      ObjectNode changedProposalWire = effectiveForPublish.toJson();
      ObjectNode changedProposal = null;
      for (JsonNode value : changedProposalWire.path("objects")) {
        if ("slot-live-v2-object".equals(value.path("targetSlot").asText())) {
          changedProposal = (ObjectNode) value;
          break;
        }
      }
      assertThat(changedProposal).isNotNull();
      changedProposal.put("name", "proposal drift must not publish");
      OntologyRefinementInput.EffectiveCatalog changedProposalCatalog =
          OntologyRefinementInput.EffectiveCatalog.reopen(changedProposalWire);
      assertPublisherRejectsBeforeInstall(
          publisher,
          controls,
          refinementBase,
          changedProposalCatalog,
          evidenceByTask,
          parentReopens,
          installs,
          "bad-proposal");

      OntologyRefinementInput scopedBaseV1 = stageOnlyV1Base(refinementBase);
      OntologyRefinementInput.EffectiveCatalog noReadingsForV1 =
          OntologyRefinementOverlay.apply(scopedBaseV1, List.of());
      int reopensBeforeV1Attempt = parentReopens.get();
      assertThatThrownBy(
              () ->
                  publisher.publishScopedRefinedV2(
                      nextRunId("reject-v1-scoped-parent"),
                      controls,
                      scopedBaseV1,
                      noReadingsForV1,
                      true,
                      true,
                      evidenceByTask))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(parentReopens.get())
          .as("the v8 publisher rejects a scoped-base-v1 parent before reopening it")
          .isEqualTo(reopensBeforeV1Attempt);
      assertThat(installs.get()).isZero();
    }

    JsonNode rawAfterReopen = null;
    for (JsonNode artifact : reopened.path("rawArtifacts")) {
      if ("a-live-v2-build-task".equals(artifact.path("taskRef").asText())) {
        rawAfterReopen = artifact;
        break;
      }
    }
    assertThat(rawAfterReopen).isNotNull();
    assertThat(rawAfterReopen.path("rawBytes").asText())
        .isEqualTo(Files.readString(latestResponse, StandardCharsets.UTF_8));
    JsonNode proposed = null;
    for (JsonNode record : reopened.path("objects")) {
      if (slotKey.equals(record.path("targetSlot").asText())) {
        proposed = record;
        break;
      }
    }
    assertThat(proposed).as("the fresh Reader retains the slot-bound proposal").isNotNull();
    assertThat(proposed.path("targetRef")).isEqualTo(slot.path("targetRef"));
    assertThat(proposed.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(proposed.path("candidateState").asText()).isEqualTo("CANDIDATE");
    assertThat(proposed.path("sourceReviewState").asText()).isEqualTo("SOURCE_REVIEWED");

    if (directCanonicalTypedEndpointOnly) {
      assertProtectedD1V4UsesActualSavedParent(
          fixture,
          root,
          refinementRun,
          refinedCheckpoint,
          sourceBasis,
          plan,
          capture,
          environment,
          false,
          false,
          true);
      return;
    }
    if (d1Only) {
      assertProtectedD1V4UsesActualSavedParent(
          fixture,
          root,
          refinementRun,
          refinedCheckpoint,
          sourceBasis,
          plan,
          capture,
          environment,
          false);
      return;
    }
    if (d2Only) {
      assertProtectedD2V4UsesActualIsolatedSavedParent(
          fixture,
          root,
          refinementRun,
          refinedCheckpoint,
          sourceBasis,
          dependencyReplayOnly,
          protectedV18Only,
          plan,
          capture,
          environment);
      return;
    }
    if (protectedV18Only) {
      if (protectedV18HistoryRound2Only) {
        assertProtectedV18HistoryRoundTwo(
            fixture,
            root,
            capture,
            environment,
            plan,
            refinedCheckpoint,
            (ObjectNode) reopened,
            sourceBasis,
            invalidJsonHistoryRound1Only);
        return;
      }
      if (cumulativeProtectedV18Only) {
        executeCumulativeProtectedV18Targets(
            fixture,
            root,
            capture,
            environment,
            plan,
            refinementRun,
            refinedCheckpoint,
            sourceBasis);
        return;
      }
      assertProtectedD1V4UsesActualSavedParent(
          fixture,
          root,
          refinementRun,
          refinedCheckpoint,
          sourceBasis,
          plan,
          capture,
          environment,
          true);
      return;
    }

    for (String privateArtifact : List.of("ONTOLOGY_CATALOG", "ONTOLOGY_SOURCE_MAP")) {
      Invocation privateRead =
          invokeFreshJvm(
              fixture.configFile(),
              environment,
              "artifact",
              "--run",
              refinementRun,
              "--key",
              privateArtifact,
              "--max-bytes",
              "16000000");
      assertThat(privateRead.exitCode())
          .as("v8 private artifact %s is not exposed by the CLI", privateArtifact)
          .isNotZero();
      assertThat(privateRead.output() + privateRead.errors())
          .doesNotContain(
              Files.readString(latestResponse, StandardCharsets.UTF_8),
              "candidateRecords",
              "readingResult",
              "rawBytes");
    }

    Invocation htmlArtifact =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            refinementRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(htmlArtifact.exitCode()).as(htmlArtifact.errors()).isZero();
    String html = htmlArtifact.output();
    assertThat(html).startsWith("<!doctype html>").contains("<title>业务本体全景</title>");
    assertThat(html).contains("id=\"business-view-data\" type=\"application/json\"");
    JsonNode browserData = businessViewData(html);
    String originalEntityName = candidate.path("record").path("businessName").asText();
    String originalEntityResponsibility = candidate.path("record").path("responsibility").asText();
    JsonNode htmlLocalEntity =
        findObjectByTextField(browserData.path("objects"), "businessName", originalEntityName);
    if (htmlLocalEntity == null) {
      htmlLocalEntity = findObjectByTextField(browserData.path("objects"), "name", originalEntityName);
    }
    assertThat(htmlLocalEntity).as("the LOCAL entity is projected as a browser object").isNotNull();
    ObjectNode publicInstanceLocator =
        (ObjectNode) candidate.path("record").path("instanceLocator").deepCopy();
    publicInstanceLocator.remove("evidence");
    assertThat(htmlLocalEntity.path("instanceLocator"))
        .as("the v6 browser dataset retains the canonical entity's instance-locator fields")
        .isEqualTo(publicInstanceLocator);
    assertThat(htmlLocalEntity.path("instanceLocator").findValues("evidence")).isEmpty();
    assertThat(browserData.path("objects").toString())
        .as("the v6 browser dataset retains the LOCAL entity and its existing attributes")
        .contains(originalEntityName, originalEntityResponsibility);
    String localEntityKey = htmlLocalEntity.path("key").asText();
    assertThat(localEntityKey).isNotBlank();
    assertThat(browserData.path("graph").path("nodes").findValuesAsText("key"))
        .as("the browser graph node uses the exact projected LOCAL object key")
        .contains(localEntityKey);
    JsonNode htmlProposal = findObjectByTextField(browserData, "name", "Registered source object");
    assertThat(htmlProposal).as("the v6 browser dataset includes the new BUILD proposal").isNotNull();
    assertThat(htmlProposal.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(htmlProposal.path("identity").path("name").asText())
        .isEqualTo("Registered source object");
    assertThat(html)
        .doesNotContain(
            Files.readString(latestResponse, StandardCharsets.UTF_8),
            "\"actualInput\"",
            "\"readingResult\"");
    assertThat(html)
        .doesNotContain(
            root.toString(),
            capture.toString(),
            fixture.configFile().toString(),
            planPath.toString(),
            recipePath.toString());

    int callsBeforeCompactV7 = requestCount(capture);
    Invocation compactStart =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            compactPlanPath.toString());
    assertThat(compactStart.exitCode()).as(compactStart.errors()).isZero();
    String compactRun = runId(compactStart);
    Invocation compactExecution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            compactRun,
            "--refinement-plan",
            compactPlanPath.toString());
    assertThat(compactExecution.exitCode()).as(compactExecution.errors()).isZero();
    assertThat(compactExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture)).isEqualTo(callsBeforeCompactV7 + 1);

    int compactCall = callsBeforeCompactV7 + 1;
    Path compactPrompt = capture.resolve("exec-" + compactCall + ".prompt");
    Path compactSchemaPath = capture.resolve("exec-" + compactCall + ".schema");
    JsonNode compactPresented = structuredInput(Files.readString(compactPrompt, StandardCharsets.UTF_8));
    JsonNode compactSchema = JSON.readTree(Files.readAllBytes(compactSchemaPath));
    assertThat(compactPresented.path("schemaVersion").asText()).isEqualTo(MATERIAL_VERSION);
    assertThat(compactSchema.at("/properties/schemaVersion/const").asText())
        .isEqualTo(RESPONSE_VERSION);
    assertThat(compactSchema.path("$defs")).isNotEmpty();
    assertThat(CANONICAL.encodeCanonical(compactSchema).size()).isLessThan(80_000);

    JsonNode compactReopened;
    try (AutoCloseable stores = configuredStores(fixture.configFile())) {
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      AnalysisRunOutput compactOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(compactRun))
              .orElseThrow();
      ModulePublicationReference compactCheckpoint =
          compactOutput.ontologyOutput().catalogCheckpoint();
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          component(stores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
      JsonNode compactPublication =
          jsonlDocument(modules.reopen(compactCheckpoint), "ontology-source-map.jsonl");
      JsonNode compactEvidence = null;
      for (JsonNode row : compactPublication.path("rows")) {
        if ("refinement-reading:z-live-v2-build-task"
                .equals(row.path("ref").asText())
            && "z-live-v2-build-task".equals(row.path("value").path("taskKey").asText())) {
          compactEvidence = row.path("value");
          break;
        }
      }
      assertThat(compactEvidence).isNotNull();
      JsonNode compactReading = compactEvidence.path("readingResult");
      assertThat(compactReading.at("/metadata/sourceMap/schemaEncoding").asText())
          .isEqualTo("shared-enum-defs-v1");
      JsonNode persistedCompactSchema =
          JSON.readTree(
              Base64.getDecoder()
                  .decode(compactReading.at("/request/schemaBase64").asText()));
      assertThat(persistedCompactSchema).isEqualTo(compactSchema);
      assertThat(persistedCompactSchema.path("$defs")).isNotEmpty();

      PreparedSourceArchive archive =
          new PreparedSourceArchive(component(stores, "preparedArchive", Path.class));
      PreparedVerifiedSourceTextReader sourceTextReader =
          new PreparedVerifiedSourceTextReader(
              new SourcePreparationReader(
                  component(stores, "sourceModules", CanonicalModuleArtifactStore.class),
                  component(stores, "sourceSteps", CanonicalAnalysisStepArtifactStore.class),
                  archive),
              archive);
      compactReopened =
          freshReader(modules, evidenceSteps, sourceTextReader)
              .reopenScopedRefined(compactCheckpoint)
              .toJson();
    }
    JsonNode compactProposal = null;
    for (JsonNode record : compactReopened.path("objects")) {
      if (slotKey.equals(record.path("targetSlot").asText())) {
        compactProposal = record;
        break;
      }
    }
    assertThat(compactProposal).as("the fresh Reader replays the compact v7 proposal").isNotNull();
    assertThat(compactProposal.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(compactProposal.path("targetRef")).isEqualTo(slot.path("targetRef"));

    Invocation compactHtmlArtifact =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            compactRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(compactHtmlArtifact.exitCode())
        .as("the actual CLI can render the completed v7 run: " + compactHtmlArtifact.errors())
        .isZero();
    String compactHtml = compactHtmlArtifact.output();
    assertThat(compactHtml)
        .startsWith("<!doctype html>")
        .contains("<title>业务本体全景</title>", "id=\"business-view-data\" type=\"application/json\"");
    JsonNode compactBrowserData = businessViewData(compactHtml);
    JsonNode compactHtmlLocalEntity =
        findObjectByTextField(compactBrowserData.path("objects"), "businessName", originalEntityName);
    if (compactHtmlLocalEntity == null) {
      compactHtmlLocalEntity =
          findObjectByTextField(compactBrowserData.path("objects"), "name", originalEntityName);
    }
    assertThat(compactHtmlLocalEntity)
        .as("the actual v7 CLI artifact includes the registered LOCAL entity")
        .isNotNull();
    JsonNode compactHtmlProposal =
        findObjectByTextField(compactBrowserData, "name", "Registered source object");
    assertThat(compactHtmlProposal)
        .as("the actual v7 CLI artifact includes its newly published proposal")
        .isNotNull();
    assertThat(compactHtmlProposal.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(compactHtmlProposal.path("identity").path("name").asText())
        .isEqualTo("Registered source object");
    assertThat(compactHtml)
        .doesNotContain(
            Files.readString(latestResponse, StandardCharsets.UTF_8),
            "\"actualInput\"",
            "\"readingResult\"",
            root.toString(),
            capture.toString(),
            fixture.configFile().toString(),
            compactPlanPath.toString());

    assertRichV8NativeAdoptionPreservesParent(
        fixture,
        root,
        capture,
        environment,
        entryIds,
        localRun,
        catalogRun,
        baseCheckpoint,
        refinedCheckpoint,
        refinementBase,
        plan);
  }

  private static SourceMenuSelection sourceMenuWithLocator(
      Path configFile, Map<String, String> environment, String runId, List<String> taskRefs)
      throws Exception {
    List<String> tasksWithPhysicalLocators =
        stageTasksWithPhysicalLocators(configFile, runId, taskRefs);
    assertThat(tasksWithPhysicalLocators)
        .as("select a real stage outcome whose saved source map contains physical locators")
        .isNotEmpty();
    String taskRef = tasksWithPhysicalLocators.get(0);
    Invocation invocation =
        invokeFreshJvm(
            configFile,
            environment,
            "artifact",
            "--run",
            runId,
            "--key",
            "ONTOLOGY_REFINEMENT_SOURCE_MENU",
            "--task-ref",
            taskRef,
            "--max-bytes",
            "16000000");
    if (invocation.exitCode() != 0) {
      throw diagnoseSourceMenuQueryFailure(configFile, runId, taskRef, invocation);
    }
    assertThat(invocation.exitCode()).as(invocation.errors()).isZero();
    JsonNode menu = JSON.readTree(invocation.output());
    for (JsonNode item : menu.path("items")) {
      if ("LOCATOR_SLICE".equals(item.path("mode").asText())
          && taskRef.equals(item.path("sourceTaskRef").asText())) {
        return new SourceMenuSelection(taskRef, menu, item.deepCopy());
      }
    }
    throw new AssertionError(
        "selected stage task had saved physical locators but produced no LOCATOR_SLICE item: "
            + taskRef);
  }

  private static List<String> stageTasksWithPhysicalLocators(
      Path configFile, String runId, List<String> stageTaskRefs) throws Exception {
    Set<String> stage = Set.copyOf(stageTaskRefs);
    List<String> selected = new ArrayList<>();
    try (AutoCloseable stores = configuredStores(configFile)) {
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(runId))
              .orElseThrow();
      ModulePublicationReference checkpoint = output.ontologyOutput().catalogCheckpoint();
      assertThat(checkpoint).isNotNull();
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      JsonNode sourceMapRows =
          jsonlDocument(modules.reopen(checkpoint), "ontology-source-map.jsonl").path("rows");
      for (JsonNode row : sourceMapRows) {
        if (!"SOURCE_MAP".equals(row.path("recordKind").asText())) continue;
        String taskRef = row.path("taskRef").asText();
        if (!stage.contains(taskRef)) continue;
        JsonNode locators = row.path("sourceMap").path("sourceLocators");
        if (!locators.isArray()) continue;
        boolean hasPhysicalLocator = false;
        for (JsonNode locator : locators) {
          JsonNode range = locator.path("range");
          if (locator.path("path").isTextual()
              && !locator.path("path").asText().isBlank()
              && range.path("startOffsetUtf16").canConvertToInt()
              && range.path("lengthUtf16").canConvertToInt()
              && range.path("lengthUtf16").asInt() > 0) {
            hasPhysicalLocator = true;
            break;
          }
        }
        if (hasPhysicalLocator) selected.add(taskRef);
      }
    }
    return selected.stream().sorted().toList();
  }

  private static AssertionError diagnoseSourceMenuQueryFailure(
      Path configFile, String runId, String taskRef, Invocation cliQuery) {
    String context =
        "source-menu artifact query failed for run "
            + runId
            + " task "
            + taskRef
            + " with exit code "
            + cliQuery.exitCode()
            + ": "
            + cliQuery.errors();
    try {
      Class<?> runtime = Class.forName(RUNTIME_CLASS);
      Class<?> configurationType = Class.forName(RUNTIME_CLASS + "$Configuration");
      Object configuration =
          invokeResult(
              configurationType.getDeclaredMethod("load", Path.class), null, configFile);
      Class<?> storesType = Class.forName(RUNTIME_CLASS + "$OpenedStores");
      Object stores =
          invokeResult(storesType.getDeclaredMethod("open", configurationType), null, configuration);
      try (AutoCloseable ignored = (AutoCloseable) stores) {
        Method sourceMenu =
            runtime.getDeclaredMethod(
                "sourceMenu",
                configurationType,
                storesType,
                AnalysisRunId.class,
                String.class);
        try {
          byte[] direct =
              (byte[])
                  invokeResult(
                      sourceMenu, null, configuration, stores, AnalysisRunId.parse(runId), taskRef);
          return new AssertionError(
              context
                  + "; direct private sourceMenu returned "
                  + direct.length
                  + " bytes, so the failure is in the public artifact-query wrapper");
        } catch (Throwable cause) {
          AssertionError diagnostic =
              new AssertionError(
                  context
                      + "; direct private sourceMenu(Configuration, OpenedStores, AnalysisRunId, String) failed");
          diagnostic.initCause(cause);
          return diagnostic;
        }
      }
    } catch (Throwable diagnosticFailure) {
      AssertionError diagnostic =
          new AssertionError(context + "; source-menu direct diagnostic could not run");
      diagnostic.initCause(diagnosticFailure);
      return diagnostic;
    }
  }

  private static Map<String, ObjectNode> copyEvidence(Map<String, ObjectNode> source) {
    Map<String, ObjectNode> copy = new LinkedHashMap<>();
    source.forEach((taskKey, value) -> copy.put(taskKey, value.deepCopy()));
    return copy;
  }

  private static CanonicalModuleArtifactStore observingStore(
      CanonicalModuleArtifactStore delegate, AtomicInteger parentReopens, AtomicInteger installs) {
    return (CanonicalModuleArtifactStore)
        Proxy.newProxyInstance(
            CanonicalModuleArtifactStore.class.getClassLoader(),
            new Class<?>[] {CanonicalModuleArtifactStore.class},
            (proxy, method, arguments) -> {
              if ("reopen".equals(method.getName())) parentReopens.incrementAndGet();
              if ("install".equals(method.getName())) installs.incrementAndGet();
              try {
                return method.invoke(delegate, arguments);
              } catch (InvocationTargetException failure) {
                throw failure.getCause();
              }
            });
  }

  private static void assertPublisherRejectsBeforeInstall(
      OntologyCatalogPublisher publisher,
      ArtifactControls controls,
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog effective,
      Map<String, ObjectNode> evidence,
      AtomicInteger parentReopens,
      AtomicInteger installs,
      String identity) {
    int installsBefore = installs.get();
    assertThatThrownBy(
            () ->
                publisher.publishScopedRefinedV2(
                    nextRunId(identity), controls, input, effective, true, true, evidence))
        .as("invalid v8 evidence is rejected for %s", identity)
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(installs.get())
        .as("invalid v8 evidence %s is rejected before publication install", identity)
        .isEqualTo(installsBefore);
  }

  private static AnalysisRunId nextRunId(String identity) {
    return AnalysisRunId.parse(
        "analysis-run:" + sha256(identity.getBytes(StandardCharsets.UTF_8)));
  }

  private static OntologyRefinementInput stageOnlyV1Base(OntologyRefinementInput source) {
    ObjectNode wire = source.toJson();
    ObjectNode base = (ObjectNode) wire.path("baseCheckpoint");
    if (!"ontology-refinement-scoped-base-v2".equals(base.path("schemaVersion").asText())) {
      throw new AssertionError("test requires a typed scoped-base-v2 fixture");
    }
    List<String> stageTaskRefs = textValues(base.path("stageTaskRefs"));
    base.put("schemaVersion", "ontology-refinement-scoped-base-v1");
    base.remove(List.of("stageProfile", "stageKinds", "priorTaskRefs"));
    base.set("finalTaskRefs", JSON.valueToTree(stageTaskRefs));
    ObjectNode scope = (ObjectNode) wire.path("scope");
    scope.put("fingerprint", sha256(CANONICAL.encodeCanonical(JSON.valueToTree(stageTaskRefs))));
    scope.set("taskRefs", JSON.valueToTree(stageTaskRefs));
    ((ObjectNode) wire.path("publishedStage"))
        .set("finalTaskRefs", JSON.valueToTree(stageTaskRefs));
    ArrayNode records = JSON.createArrayNode();
    for (JsonNode record : wire.path("records")) {
      if (stageTaskRefs.contains(record.path("taskRef").asText())) records.add(record.deepCopy());
    }
    wire.set("records", records);
    return OntologyRefinementInput.reopen(wire);
  }

  private static JsonNode businessViewData(String html) throws IOException {
    String opening = "<script id=\"business-view-data\" type=\"application/json\">";
    int dataStart = html.indexOf(opening);
    if (dataStart < 0) throw new IOException("business-view-data script is missing");
    dataStart += opening.length();
    int dataEnd = html.indexOf("</script>", dataStart);
    if (dataEnd < dataStart) throw new IOException("business-view-data script is unterminated");
    return JSON.readTree(html.substring(dataStart, dataEnd));
  }

  private static JsonNode findObjectByTextField(JsonNode value, String field, String expected) {
    if (value.isObject()) {
      if (expected.equals(value.path(field).asText())) return value;
      var fields = value.fields();
      while (fields.hasNext()) {
        JsonNode result = findObjectByTextField(fields.next().getValue(), field, expected);
        if (result != null) return result;
      }
    } else if (value.isArray()) {
      for (JsonNode item : value) {
        JsonNode result = findObjectByTextField(item, field, expected);
        if (result != null) return result;
      }
    }
    return null;
  }

  private static void addScopedV4AndRefinementV5Policies(Path configFile) throws Exception {
    invokeUseRuntimeHelper("addScopedStep07V4OutputPolicies", new Class<?>[] {Path.class}, configFile);
    Class<?> policyType = Class.forName(USE_RUNTIME_TEST + "$ScopedV4Policy");
    Constructor<?> constructor =
        policyType.getDeclaredConstructor(
            String.class,
            String.class,
            String.class,
            String.class,
            String.class,
            String.class);
    constructor.setAccessible(true);
    String[][] definitions = {
      {"REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG", "ontology-refinement-catalog-v2", "repository-knowledge-ontology-catalog", "application/json", "STANDALONE_JSON", "METADATA_ONLY"},
      {"REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE", "ontology-refinement-coverage-v2", "repository-knowledge-ontology-coverage", "application/json", "STANDALONE_JSON", "PATH_FREE_COMPLETE_UTF8"},
      {"REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT", "ontology-refinement-log-v2", "repository-knowledge-ontology-refinement", "application/x-ndjson", "CANONICAL_JSONL", "METADATA_ONLY"},
      {"REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP", "ontology-refinement-source-map-v2", "repository-knowledge-ontology-source-map", "application/x-ndjson", "CANONICAL_JSONL", "METADATA_ONLY"},
      {"REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION", "ontology-refinement-admission-v2", "repository-knowledge-ontology-admission", "application/json", "STANDALONE_JSON", "PATH_FREE_COMPLETE_UTF8"}
    };
    Object policyArray = Array.newInstance(policyType, definitions.length);
    for (int index = 0; index < definitions.length; index++) {
      Array.set(policyArray, index, constructor.newInstance((Object[]) definitions[index]));
    }
    Method addPolicies =
        Class.forName(USE_RUNTIME_TEST)
            .getDeclaredMethod("addScopedV4OutputPolicies", Path.class, policyArray.getClass());
    invoke(addPolicies, null, configFile, policyArray);
  }

  private static void addNativeAdoptionOutputPolicies(Path configFile) throws Exception {
    Class<?> policyType = Class.forName(USE_RUNTIME_TEST + "$ScopedV4Policy");
    Constructor<?> constructor =
        policyType.getDeclaredConstructor(
            String.class, String.class, String.class, String.class, String.class);
    constructor.setAccessible(true);
    String[][] definitions = {
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-native-relation-adoption-catalog-v1",
        "ontology-native-adoption-catalog",
        "application/json",
        "STANDALONE_JSON"
      },
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-native-relation-adoption-coverage-v1",
        "ontology-native-adoption-coverage",
        "application/json",
        "STANDALONE_JSON"
      },
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
        "ontology-native-relation-adoption-log-v1",
        "ontology-native-adoption-log",
        "application/x-ndjson",
        "CANONICAL_JSONL"
      },
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-native-relation-adoption-source-map-v1",
        "ontology-native-adoption-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL"
      },
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-native-relation-adoption-admission-v1",
        "ontology-native-adoption-admission",
        "application/json",
        "STANDALONE_JSON"
      }
    };
    Object additions = Array.newInstance(policyType, definitions.length);
    for (int index = 0; index < definitions.length; index++) {
      Array.set(additions, index, constructor.newInstance((Object[]) definitions[index]));
    }
    Method addPolicies =
        Class.forName(USE_RUNTIME_TEST)
            .getDeclaredMethod("addScopedV4OutputPolicies", Path.class, additions.getClass());
    invoke(addPolicies, null, configFile, additions);
  }

  private static void assertPolicy(
      CanonicalArtifactPolicyRegistry registry,
      String artifactType,
      String schemaVersion,
      String expectedPrefix,
      CanonicalMediaType expectedMediaType,
      CanonicalEnvelopeKind expectedEnvelope,
      PublicContentExposure expectedExposure) {
    CanonicalArtifactPolicy policy =
        registry.resolve(new ArtifactPolicyKey(artifactType, schemaVersion));
    assertThat(policy.artifactIdPrefix()).isEqualTo(expectedPrefix);
    assertThat(policy.mediaType()).isEqualTo(expectedMediaType);
    assertThat(policy.envelopeKind()).isEqualTo(expectedEnvelope);
    assertThat(policy.publicContentExposure()).isEqualTo(expectedExposure);
  }

  private static void addProtectedByTargetV10OutputPolicies(Path configFile) throws Exception {
    Class<?> policyType = Class.forName(USE_RUNTIME_TEST + "$ScopedV4Policy");
    Constructor<?> constructor =
        policyType.getDeclaredConstructor(
            String.class, String.class, String.class, String.class, String.class, String.class);
    constructor.setAccessible(true);
    String[][] definitions = {
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-protected-by-target-catalog-v1",
        "ontology-protected-catalog",
        "application/json",
        "STANDALONE_JSON",
        "METADATA_ONLY"
      },
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-protected-by-target-coverage-v1",
        "ontology-protected-coverage",
        "application/json",
        "STANDALONE_JSON",
        "PATH_FREE_COMPLETE_UTF8"
      },
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
        "ontology-protected-by-target-log-v1",
        "ontology-protected-log",
        "application/x-ndjson",
        "CANONICAL_JSONL",
        "METADATA_ONLY"
      },
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-protected-by-target-source-map-v1",
        "ontology-protected-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL",
        "METADATA_ONLY"
      },
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-protected-by-target-admission-v1",
        "ontology-protected-admission",
        "application/json",
        "STANDALONE_JSON",
        "PATH_FREE_COMPLETE_UTF8"
      }
    };
    Object additions = Array.newInstance(policyType, definitions.length);
    for (int index = 0; index < definitions.length; index++) {
      Array.set(additions, index, constructor.newInstance((Object[]) definitions[index]));
    }
    Method addPolicies =
        Class.forName(USE_RUNTIME_TEST)
            .getDeclaredMethod("addScopedV4OutputPolicies", Path.class, additions.getClass());
    invoke(addPolicies, null, configFile, additions);
  }

  private static void assertProtectedByTargetV10OutputPoliciesResolve(Path configFile)
      throws IOException {
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(configFile));
    Path registryPath = Path.of(config.path("policies").path("output").asText()).toRealPath();
    CanonicalArtifactPolicyRegistry registry =
        CanonicalArtifactPolicyRegistry.load(
            ImmutableBytes.copyOf(Files.readAllBytes(registryPath)), CANONICAL);
    assertThat(
            registry
                .resolve(
                    new ArtifactPolicyKey(
                        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
                        "ontology-protected-by-target-catalog-v1"))
                .artifactIdPrefix())
        .isEqualTo("ontology-protected-catalog");
    assertThat(
            registry
                .resolve(
                    new ArtifactPolicyKey(
                        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
                        "ontology-protected-by-target-coverage-v1"))
                .artifactIdPrefix())
        .isEqualTo("ontology-protected-coverage");
    assertThat(
            registry
                .resolve(
                    new ArtifactPolicyKey(
                        "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
                        "ontology-protected-by-target-log-v1"))
                .artifactIdPrefix())
        .isEqualTo("ontology-protected-log");
    assertThat(
            registry
                .resolve(
                    new ArtifactPolicyKey(
                        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
                        "ontology-protected-by-target-source-map-v1"))
                .artifactIdPrefix())
        .isEqualTo("ontology-protected-source-map");
    assertThat(
            registry
                .resolve(
                    new ArtifactPolicyKey(
                        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
                        "ontology-protected-by-target-admission-v1"))
                .artifactIdPrefix())
        .isEqualTo("ontology-protected-admission");
  }

  private static void addScopedReferenceV3OutputPolicies(Path configFile) throws Exception {
    Class<?> policyType = Class.forName(USE_RUNTIME_TEST + "$ScopedV4Policy");
    Constructor<?> constructor =
        policyType.getDeclaredConstructor(
            String.class,
            String.class,
            String.class,
            String.class,
            String.class,
            String.class);
    constructor.setAccessible(true);
    String[][] definitions = {
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
        "ontology-use-round-result-v3",
        "repository-knowledge-ontology-pair-results",
        "application/x-ndjson",
        "CANONICAL_JSONL",
        "PATH_FREE_COMPLETE_UTF8"
      },
      {
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v3",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON",
        "PATH_FREE_COMPLETE_UTF8"
      }
    };
    Object policies = Array.newInstance(policyType, definitions.length);
    for (int index = 0; index < definitions.length; index++) {
      Array.set(policies, index, constructor.newInstance((Object[]) definitions[index]));
    }
    Method addPolicies =
        Class.forName(USE_RUNTIME_TEST)
            .getDeclaredMethod("addScopedV4OutputPolicies", Path.class, policies.getClass());
    invoke(addPolicies, null, configFile, policies);
  }

  private void assertRichV8NativeAdoptionPreservesParent(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      Path capture,
      Map<String, String> environment,
      List<String> entryIds,
      String localRun,
      String baseRun,
      ModulePublicationReference baseCheckpoint,
      ModulePublicationReference parentCheckpoint,
      OntologyRefinementInput baseInput,
      ObjectNode parentPlan)
      throws Exception {
    Object configuration = invokeConfiguredLoad(fixture.configFile());
    Object openedStores = invokeConfiguredStores(configuration);
    String proposalTaskRef;
    String effectiveKey;
    ObjectNode baseFrozen;
    ObjectNode baseRow;
    ModulePublicationReference proposalCheckpoint;
    ObjectNode proposalRow;
    ObjectNode parentEffectiveWire;
    OntologyRefinementInput.EffectiveCatalog parentEffective;
    ObjectNode adoption;
    ObjectNode plan;
    Path planFile = root.resolve("native-adoption-rich-v8-plan.json");
    Path adoptionFile = root.resolve("native-adoption-rich-v8-adoption.json");
    String proposalName = "Rich parent native relation proposal";

    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      PersistedAnalysisRunRequest basePersisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              runStore, AnalysisRunId.parse(baseRun));
      baseFrozen = frozenFor(root.resolve("journal"), basePersisted.request());
      JsonNode manifestWire = baseFrozen.path("useExecution").path("useManifest");
      org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest manifest =
          org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.reopen(
              (ObjectNode) manifestWire);
      List<String> selectedTaskRefs =
          textValues(baseFrozen.path("selectedScope").path("taskRefs"));
      proposalTaskRef =
          manifest.tasks().stream()
              .filter(task -> selectedTaskRefs.contains(task.taskRef()))
              .filter(task -> "REFERENCE".equals(task.kind().name()))
              .filter(
                  task ->
                      "GENERAL_LINK".equals(
                          task.recipe().path("kindVariant").asText()))
              .map(
                  org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.Task
                      ::taskRef)
              .sorted()
              .findFirst()
              .orElseThrow(
                  () ->
                      new AssertionError(
                          "the actual mixed parent has no selected GENERAL_LINK R3 task"));

      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      ReopenedModulePublication basePublication = modules.reopen(baseCheckpoint);
      JsonNode baseRows =
          jsonlDocument(basePublication, OntologyCatalogPublisher.PAIR_RESULTS_FILE).path("rows");
      baseRow = findOutcomeRow(baseRows, proposalTaskRef);
      assertThat(baseRow.path("outcome").path("outputSchema").path("$id").asText())
          .isEqualTo("urn:sourceanalysis:ontology-reference-response-v2");
      assertThat(environment.get(R2_GENERAL_LINK_BINDING_TASK_ENV))
          .isEqualTo(proposalTaskRef);
      OpenedParentFixture parent =
          openRichParent(freshReaderForCheckpoint(stores, fixture.configFile()), parentCheckpoint);
      assertThat(parent.checkpoint()).isEqualTo(parentCheckpoint);
      ObjectNode originalReadingEvidence = assertV8ReaderRetainsVerifiedByTargetEvidence(
          parent.opened(),
          modules,
          parentCheckpoint,
          root.resolve("journal"),
          "a-live-v2-build-task");
      ObjectNode parentInput = parent.input();
      parentEffective = parent.effectiveCatalog();
      parentEffectiveWire = parentEffective.toJson();
      assertThat(CANONICAL.encodeCanonical(parentInput))
          .isEqualTo(CANONICAL.encodeCanonical(parentInputWithFrozenPlanBudget(baseInput, parentPlan)));
      assertThat(parentEffectiveWire.path("rawArtifacts"))
          .anySatisfy(
              raw ->
                  assertThat(raw.path("taskRef").asText())
                      .isEqualTo("a-live-v2-build-task"));
      assertThat(parentEffectiveWire.path("objects"))
          .anySatisfy(
              record ->
                  assertThat(record.path("targetSlot").asText())
                      .isEqualTo("slot-live-v2-object"));
      boolean d2Only = environment.containsKey(D2_ISOLATED_LINK_ENV);
      if (environment.containsKey(D1_BUILD_LINK_SLOT_ENV) && !d2Only) {
        assertThat(parentEffectiveWire.path("relations"))
            .anySatisfy(
                record ->
                    assertThat(record.path("targetSlot").asText())
                        .isEqualTo(D1_BUILD_LINK_SLOT));
      }
      if (d2Only) {
        JsonNode isolatedBuildLink = null;
        for (JsonNode isolated : parentEffectiveWire.path("isolated")) {
          if ((D1_BUILD_TASK_KEY + ":" + D1_BUILD_LINK_SLOT)
                  .equals(isolated.path("taskKey").asText())
              && "relations".equals(isolated.path("category").asText())
              && "UNKNOWN_TYPED_ENDPOINT".equals(isolated.path("isolationReason").asText())) {
            isolatedBuildLink = isolated;
            break;
          }
        }
        assertThat(isolatedBuildLink)
            .as("the real Overlay isolates the opt-in BUILD link for its unknown typed endpoint")
            .isNotNull();
        assertThat(isolatedBuildLink.path("record").path("to").asText())
            .isEqualTo(D2_UNKNOWN_ENDPOINT_KEY);
        assertThat(parentEffectiveWire.path("relations"))
            .anySatisfy(
                record ->
                    assertThat(record.path("targetSlot").asText())
                        .isEqualTo("slot-live-v2-link"));
      }

      ObjectNode parentView =
          org.sourceanalysis.app.analysis.knowledge.OntologyFreshCandidateView.project(
              baseInput, parentEffective);
      String privateUse = privateUseDiagnostic(root.resolve("journal"), baseRun, proposalTaskRef);
      String responderStderr = responderStderrForTask(capture, proposalTaskRef);
      ObjectNode candidate =
          baseInput.canonicalCandidateMenu(selectedTaskRefs).stream()
              .filter(value -> "links".equals(value.path("category").asText()))
              .filter(
                  value ->
                      value.path("sourceFacets").findValuesAsText("taskRef")
                          .contains(proposalTaskRef))
              .findFirst()
              .orElseThrow(
                  () ->
                      new AssertionError(
                          "the actual old R2 canonical relation is missing from the parent input; "
                              + "savedLinkResults="
                              + baseRow.path("outcome").path("response").path("linkResults")
                              + ", savedValidation="
                              + baseRow.path("outcome").path("validation")
                              + ", candidateMenu="
                              + baseInput.canonicalCandidateMenu(selectedTaskRefs).stream()
                                  .map(
                                      value ->
                                          value.path("category").asText()
                                              + ":"
                                              + value.path("key").asText()
                                              + ":"
                                              + value.path("sourceFacets"))
                                  .toList()
                              + ", privateUse="
                              + privateUse
                              + ", responderStderr="
                              + responderStderr));
      JsonNode facet = sourceFacet(candidate, proposalTaskRef);
      String relationPath = facet.path("path").asText();
      effectiveKey = candidate.path("key").asText();
      JsonNode before =
          relationByKey(parentView.path("effectiveCatalog").path("relations"), effectiveKey);
      assertThat(before)
          .as("the rich parent projection contains the actual old R3 canonical relation")
          .isNotNull();
      String oldResponseDigest =
          sha256(CANONICAL.encodeCanonical(baseRow.path("outcome").path("response")).copyToByteArray());
      assertThat(facet.path("responseFingerprint").asText())
          .isEqualTo(baseRow.path("outcome").path("responseFingerprint").asText());

      List<String> referenceOptions = new ArrayList<>();
      referenceOptions.addAll(
          List.of("--target", "ontology-catalog", "--scope", "frontend-registered"));
      referenceOptions.addAll(List.of("--reading-kind", "reference"));
      for (String entryId : entryIds) {
        referenceOptions.addAll(List.of("--include-entry", entryId));
      }
      referenceOptions.addAll(List.of("--prerequisite-run", localRun));
      referenceOptions.addAll(List.of("--affected-task-ref", proposalTaskRef));
      referenceOptions.addAll(List.of("--max-starts", "64"));
      environment.put(
          "P11_CONFIGURED_FAKE_R3_GENERAL_LINK_BINDING_TASK_REF", proposalTaskRef);
      environment.put("P11_CONFIGURED_FAKE_R3_GENERAL_LINK_BINDING_NAME", proposalName);
      int providerCallsBeforeProposal = requestCount(capture);
      Invocation proposalStart =
          invokeFreshJvm(
              fixture.configFile(),
              environment,
              "start",
              referenceOptions.toArray(String[]::new));
      assertThat(proposalStart.exitCode()).as(proposalStart.errors()).isZero();
      String proposalRun = runId(proposalStart);
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeProposal);
      Invocation proposalExecution =
          invokeFreshJvm(
              fixture.configFile(),
              environment,
              "execute-step",
              "--target",
              "ontology-catalog",
              "--run",
              proposalRun);
      assertThat(proposalExecution.exitCode()).as(proposalExecution.errors()).isZero();
      assertThat(proposalExecution.output()).contains("lifecycleState=FINISHED");
      assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeProposal + 1);

      PersistedAnalysisRunRequest proposalPersisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              runStore, AnalysisRunId.parse(proposalRun));
      ObjectNode proposalFrozen =
          frozenFor(root.resolve("journal"), proposalPersisted.request());
      assertThat(proposalPersisted.request().selectedSourceBasis())
          .isEqualTo(basePersisted.request().selectedSourceBasis());
      assertThat(proposalFrozen.path("selectedScope")).isEqualTo(baseFrozen.path("selectedScope"));
      assertThat(
              proposalFrozen.path("orchestration").path("identity").path("scopeReceiptSha256"))
          .isEqualTo(baseFrozen.path("orchestration").path("identity").path("scopeReceiptSha256"));
      assertThat(proposalFrozen.path("orchestration").path("prerequisiteRuns"))
          .isEqualTo(baseFrozen.path("orchestration").path("prerequisiteRuns"));
      assertThat(proposalFrozen.path("orchestration").path("readingKind").asText())
          .isEqualTo("REFERENCE");

      AnalysisRunOutput proposalOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(proposalRun))
              .orElseThrow();
      proposalCheckpoint = proposalOutput.ontologyOutput().catalogCheckpoint();
      ReopenedModulePublication proposalPublication = modules.reopen(proposalCheckpoint);
      proposalRow =
          findOutcomeRow(
              jsonlDocument(proposalPublication, OntologyCatalogPublisher.PAIR_RESULTS_FILE)
                  .path("rows"),
              proposalTaskRef);
      ObjectNode proposalRaw = (ObjectNode) proposalRow.path("outcome").path("response");
      assertThat(proposalRaw.at(relationPath).path("businessName").asText())
          .isEqualTo(proposalName);
      assertThat(proposalRow.path("outcome").path("responseFingerprint"))
          .isNotEqualTo(baseRow.path("outcome").path("responseFingerprint"));

      ObjectNode proposalRecord = (ObjectNode) proposalRaw.at(relationPath);
      String unitKey = proposalRecord.path("evidence").path(0).path("unitKey").asText();
      assertThat(unitKey).isNotBlank();
      adoption =
          JSON.createObjectNode()
              .put("schemaVersion", "ontology-native-canonical-relation-adoption-v1")
              .put("decisionId", "rich-v8-native-canonical-adoption")
              .put("decision", "ACCEPTED")
              .put("author", "fixture-reviewer")
              .put("reason", "Apply the actual R3 proposal while retaining the verified BUILD parent.")
              .put(
                  "sourceBasisSha256",
                  baseFrozen.path("orchestration").path("budget").path("sourceBasisSha256").asText())
              .put(
                  "scopeReceiptSha256",
                  baseFrozen.path("orchestration").path("identity").path("scopeReceiptSha256").asText());
      adoption.set("baseCheckpoint", moduleReferenceWire(baseCheckpoint));
      adoption.set("proposalCheckpoint", moduleReferenceWire(proposalCheckpoint));
      adoption.set("retainedParentCheckpoint", moduleReferenceWire(parentCheckpoint));
      adoption
          .putObject("target")
          .put("originKind", "CANONICAL_RECORD")
          .put("taskRef", proposalTaskRef)
          .put("category", "relations")
          .put("path", relationPath)
          .put("responseFingerprint", baseRow.path("outcome").path("responseFingerprint").asText())
          .put("canonicalResponseSha256", oldResponseDigest)
          .put("effectiveKey", effectiveKey)
          .put("beforeSha256", sha256(CANONICAL.encodeCanonical(before).copyToByteArray()));
      ObjectNode proposalBinding = adoption.putObject("proposal");
      proposalBinding
          .put("kind", "NATIVE_REFERENCE_V3")
          .put("taskRef", proposalTaskRef)
          .put("responseFingerprint", proposalRow.path("outcome").path("responseFingerprint").asText())
          .put("canonicalResponseSha256", sha256(CANONICAL.encodeCanonical(proposalRaw).copyToByteArray()))
          .put("inputFingerprint", proposalRow.path("actualInputFingerprint").asText())
          .put("sourceMapSha256", proposalRow.path("sourceMapSha256").asText())
          .put("recordPath", relationPath)
          .put("programResolutionSha256", proposalRow.path("programResolutionSha256").asText());
      adoption.putArray("allowedFacets").add("NAME");
      adoption
          .putArray("witnesses")
          .addObject()
          .put("proposalEvidencePointer", relationPath + "/evidence/0")
          .put("unitKey", unitKey);
      ImmutableBytes adoptionBytes = CANONICAL.encodeCanonical(adoption);
      Files.write(adoptionFile, adoptionBytes.copyToByteArray());

      ObjectNode planScope = JSON.createObjectNode();
      planScope.put("fingerprint", baseInput.toJson().path("scope").path("fingerprint").asText());
      planScope.set("taskRefs", baseInput.toJson().path("scope").path("taskRefs").deepCopy());
      plan =
          JSON.createObjectNode()
              .put("schemaVersion", "ontology-refinement-plan-v8")
              .put("planId", "rich-v8-native-canonical-adoption");
      plan.set("baseCatalogCheckpoint", moduleReferenceWire(baseCheckpoint));
      plan.set("scope", planScope);
      plan.putObject("budget").put("maxStarts", 1).put("maxConcurrency", 1);
      plan.putNull("privateImport");
      plan.putNull("historicalReplay");
      plan.putNull("reviewedSupplement");
      plan.putNull("recordCorrectionPolicy");
      plan.putNull("businessViewRecipe");
      plan.putArray("tasks");
      plan.putObject("nativeRelationAdoption")
          .put("path", adoptionFile.toAbsolutePath().toString())
          .put("sha256", sha256(adoptionBytes.copyToByteArray()));
      Files.write(planFile, CANONICAL.encodeCanonical(plan).copyToByteArray());
    }

    int providerCallsBeforeAdoption = requestCount(capture);
    Invocation adoptionStart =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            planFile.toString());
    assertThat(adoptionStart.exitCode()).as(adoptionStart.errors()).isZero();
    String adoptionRun = runId(adoptionStart);
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeAdoption);
    Invocation adoptionExecution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            adoptionRun,
            "--refinement-plan",
            planFile.toString());
    assertThat(adoptionExecution.exitCode()).as(adoptionExecution.errors()).isZero();
    assertThat(adoptionExecution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture)).isEqualTo(providerCallsBeforeAdoption);

    Invocation catalogQuery =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            adoptionRun,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(catalogQuery.exitCode()).as(catalogQuery.errors()).isZero();
    ObjectNode wrapper = (ObjectNode) JSON.readTree(catalogQuery.output());
    assertThat(wrapper.path("schemaVersion").asText())
        .isEqualTo("ontology-native-relation-adoption-catalog-v1");
    assertThat(CANONICAL.encodeCanonical(wrapper.path("effectiveCatalog")))
        .isEqualTo(CANONICAL.encodeCanonical(parentEffectiveWire));
    assertThat(
            wrapper.path("nativeRelationAdoption").path("retainedParentCheckpoint"))
        .isEqualTo(moduleReferenceWire(parentCheckpoint));
    assertThat(CANONICAL.encodeCanonical(wrapper.path("nativeRelationAdoption")))
        .isEqualTo(CANONICAL.encodeCanonical(adoption));
    ObjectNode freshDerivedView = (ObjectNode) wrapper.path("derivedView");
    ObjectNode baseParentView =
        org.sourceanalysis.app.analysis.knowledge.OntologyFreshCandidateView.project(
            baseInput, parentEffective);
    invokeUseRuntimeHelper(
        "assertSingleNativeCanonicalRelationReplacement",
        new Class<?>[] {JsonNode.class, JsonNode.class, String.class, String.class},
        baseParentView,
        freshDerivedView,
        effectiveKey,
        proposalName);
    assertThat(CANONICAL.encodeCanonical(wrapper.path("effectiveCatalog").path("rawArtifacts")))
        .isEqualTo(CANONICAL.encodeCanonical(parentEffectiveWire.path("rawArtifacts")));
    try (AutoCloseable stores = configuredStores(fixture.configFile())) {
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(adoptionRun))
              .orElseThrow();
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      ModulePublicationReference childCheckpoint = output.ontologyOutput().catalogCheckpoint();
      ReopenedModulePublication childPublication = modules.reopen(childCheckpoint);
      Set<ArtifactReference> expectedUpstream = new java.util.HashSet<>();
      for (ModulePublicationReference inputCheckpoint :
          List.of(baseCheckpoint, proposalCheckpoint, parentCheckpoint)) {
        for (ArtifactDescriptor descriptor :
            modules.reopen(inputCheckpoint).receipt().payloadArtifacts()) {
          expectedUpstream.add(
              new ArtifactReference(descriptor.artifactId(), descriptor.sha256()));
        }
      }
      assertThat(childPublication.receipt().upstreamArtifacts())
          .as("the child receipt retains every original, proposal, and rich-parent payload dependency")
          .containsAll(expectedUpstream);
    }

    Invocation htmlQuery =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            adoptionRun,
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(htmlQuery.exitCode()).as(htmlQuery.errors()).isZero();
    assertThat(htmlQuery.output()).startsWith("<!doctype html>").contains(proposalName);
  }

  private static Object invokeConfiguredLoad(Path configFile) throws Exception {
    Class<?> configurationType = Class.forName(RUNTIME_CLASS + "$Configuration");
    return invokeResult(
        configurationType.getDeclaredMethod("load", Path.class), null, configFile);
  }

  private static Object invokeConfiguredStores(Object configuration) throws Exception {
    Class<?> storesType = Class.forName(RUNTIME_CLASS + "$OpenedStores");
    return invokeResult(
        storesType.getDeclaredMethod("open", configuration.getClass()), null, configuration);
  }

  private static ObjectNode frozenFor(Path journal, Object request) throws Exception {
    Method method =
        Class.forName(USE_RUNTIME_TEST)
            .getDeclaredMethod("frozenFor", Path.class, request.getClass());
    return (ObjectNode) invokeResult(method, null, journal, request);
  }

  private static OntologyArtifactReader freshReaderForCheckpoint(
      Object stores, Path configFile) throws Exception {
    CanonicalModuleArtifactStore modules =
        component(stores, "outputModules", CanonicalModuleArtifactStore.class);
    CanonicalAnalysisStepArtifactStore evidenceSteps =
        component(stores, "evidenceSteps", CanonicalAnalysisStepArtifactStore.class);
    PreparedSourceArchive archive =
        new PreparedSourceArchive(component(stores, "preparedArchive", Path.class));
    PreparedVerifiedSourceTextReader sourceTextReader =
        new PreparedVerifiedSourceTextReader(
            new SourcePreparationReader(
                component(stores, "sourceModules", CanonicalModuleArtifactStore.class),
                component(stores, "sourceSteps", CanonicalAnalysisStepArtifactStore.class),
                archive),
            archive);
    return freshReader(modules, evidenceSteps, sourceTextReader);
  }

  private static OpenedParentFixture openRichParent(
      OntologyArtifactReader reader, ModulePublicationReference checkpoint) throws Exception {
    Object opened =
        invokeResult(
            OntologyArtifactReader.class.getMethod(
                "openScopedRefinementParent", ModulePublicationReference.class),
            reader,
            checkpoint);
    ModulePublicationReference openedCheckpoint =
        (ModulePublicationReference)
            invokeResult(opened.getClass().getMethod("checkpoint"), opened);
    Object input = invokeResult(opened.getClass().getMethod("input"), opened);
    Object effective = invokeResult(opened.getClass().getMethod("effectiveCatalog"), opened);
    ObjectNode inputWire =
        (ObjectNode) invokeResult(input.getClass().getMethod("toJson"), input);
    return new OpenedParentFixture(
        opened,
        openedCheckpoint,
        inputWire,
        (OntologyRefinementInput.EffectiveCatalog) effective);
  }

  /**
   * D1 regression seam: a freshly replayed v8 parent must retain the exact BUILD evidence that
   * the protected byTarget verifier will authenticate. The private journal is reopened from the
   * actual parent run ID, never from a caller-supplied path in the artifact.
   */
  private static ObjectNode assertV8ReaderRetainsVerifiedByTargetEvidence(
      Object openedParent,
      CanonicalModuleArtifactStore modules,
      ModulePublicationReference parentCheckpoint,
      Path journal,
      String taskKey)
      throws Exception {
    ObjectNode evidence =
        (ObjectNode)
            invokeResult(
                openedParent.getClass().getMethod("readingEvidence", String.class),
                openedParent,
                taskKey);
    assertThat(evidence.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-reading-evidence-v2");
    assertThat(evidence.path("taskKey").asText()).isEqualTo(taskKey);
    JsonNode reading = evidence.path("readingResult");
    assertThat(reading.path("kind").asText()).isEqualTo("BUILD");
    assertThat(reading.path("taskKey").asText()).isEqualTo(taskKey);
    assertThat(reading.path("response").path("byTarget").isObject()).isTrue();

    JsonNode savedEvidence = null;
    for (JsonNode row :
        jsonlDocument(modules.reopen(parentCheckpoint), "ontology-source-map.jsonl").path("rows")) {
      if (("refinement-reading:" + taskKey).equals(row.path("ref").asText())) {
        savedEvidence = row.path("value");
        break;
      }
    }
    assertThat(savedEvidence).as("the exact saved v8 reading-evidence row").isNotNull();
    assertThat(CANONICAL.encodeCanonical(evidence))
        .isEqualTo(CANONICAL.encodeCanonical(savedEvidence));

    AnalysisStepModuleAddress address =
        (AnalysisStepModuleAddress) parentCheckpoint.address();
    PrivateModelJobResultStore saved =
        new PrivateModelJobResultStore(journal, address.runId(), "ontology-refinement");
    ObjectNode started = saved.readOntologyStarted(taskKey).orElseThrow();
    ObjectNode outcome = saved.readOntologyOutcome(taskKey).orElseThrow();
    var raw = saved.readOntologyRaw(taskKey).orElseThrow();
    assertThat(started.path("kind").asText()).isEqualTo("BUILD");
    assertThat(outcome.path("kind").asText()).isEqualTo("BUILD");
    assertThat(outcome.path("response")).isEqualTo(reading.path("response"));
    assertThat(raw.status().name()).isEqualTo("COMPLETE");
    assertThat(raw.capturedUtf8()).isNotNull();
    assertThat(reading.at("/response/byTarget/slot-live-v2-object/records/objects")).hasSize(1);
    return evidence;
  }

  private static ProtectedV18Publication assertProtectedD1V4UsesActualSavedParent(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      String refinementRun,
      ModulePublicationReference parentCheckpoint,
      SelectedSourceBasis sourceBasis,
      ObjectNode parentPlan,
      Path capture,
      Map<String, String> environment,
      boolean executeFormalV18)
      throws Exception {
    return assertProtectedD1V4UsesActualSavedParent(
        fixture,
        root,
        refinementRun,
        parentCheckpoint,
        sourceBasis,
        parentPlan,
        capture,
        environment,
        executeFormalV18,
        false,
        false);
  }

  private static ProtectedV18Publication assertProtectedD1V4UsesActualSavedParent(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      String refinementRun,
      ModulePublicationReference parentCheckpoint,
      SelectedSourceBasis sourceBasis,
      ObjectNode parentPlan,
      Path capture,
      Map<String, String> environment,
      boolean executeFormalV18,
      boolean invalidJsonFirstRound)
      throws Exception {
    return assertProtectedD1V4UsesActualSavedParent(
        fixture,
        root,
        refinementRun,
        parentCheckpoint,
        sourceBasis,
        parentPlan,
        capture,
        environment,
        executeFormalV18,
        invalidJsonFirstRound,
        false);
  }

  private static ProtectedV18Publication assertProtectedD1V4UsesActualSavedParent(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      String refinementRun,
      ModulePublicationReference parentCheckpoint,
      SelectedSourceBasis sourceBasis,
      ObjectNode parentPlan,
      Path capture,
      Map<String, String> environment,
      boolean executeFormalV18,
      boolean invalidJsonFirstRound,
      boolean directCanonicalTypedEndpointOnly)
      throws Exception {
    Object configuration = invokeConfiguredLoad(fixture.configFile());
    Object openedStores = invokeConfiguredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      OpenedParentFixture parent =
          openRichParent(freshReaderForCheckpoint(stores, fixture.configFile()), parentCheckpoint);
      ObjectNode evidence =
          assertV8ReaderRetainsVerifiedByTargetEvidence(
              parent.opened(), modules, parentCheckpoint, root.resolve("journal"), D1_BUILD_TASK_KEY);
      assertThat(parent.checkpoint()).isEqualTo(parentCheckpoint);
      assertThat(((AnalysisStepModuleAddress) parentCheckpoint.address()).runId().toString())
          .isEqualTo(refinementRun);
      assertThat(parent.effectiveCatalog().toJson().path("relations"))
          .anySatisfy(
              row ->
                  assertThat(row.path("targetSlot").asText()).isEqualTo(D1_BUILD_LINK_SLOT));

      JsonNode actualResponse = evidence.at("/readingResult/response");
      JsonNode savedLink =
          actualResponse.at("/byTarget/" + D1_BUILD_LINK_SLOT + "/records/links/0");
      assertThat(savedLink).isInstanceOf(ObjectNode.class);
      assertThat(savedLink.path("connections")).isNotEmpty();
      ObjectNode sourceMap =
          (ObjectNode) evidence.at("/readingResult/metadata/sourceMap").deepCopy();
      ObjectNode actualInput = (ObjectNode) evidence.path("actualInput").deepCopy();
      ObjectNode originalBuildTask =
          (ObjectNode) evidence.at("/readingResult/metadata/frozenTask");
      String targetTaskRef =
          actualInput.at("/targetSlots/" + D1_BUILD_LINK_SLOT + "/targetRef/taskRef").asText();
      assertThat(textValues(originalBuildTask.path("scopeTaskRefs"))).contains(targetTaskRef);
      ObjectNode effectiveCatalogWire = parent.effectiveCatalog().toJson();
      String actualBuildTaskKey = evidence.path("taskKey").asText();
      assertThat(actualBuildTaskKey).isEqualTo(D1_BUILD_TASK_KEY);
      String rawLocalKey = savedLink.path("key").asText();
      assertThat(rawLocalKey).isNotBlank();
      ObjectNode effectiveRow =
          effectiveLinkForOrigin(
              effectiveCatalogWire,
              actualBuildTaskKey,
              D1_BUILD_LINK_SLOT,
              rawLocalKey);
      String effectiveKey = effectiveRow.path("key").asText();
      assertThat(effectiveKey).isNotBlank();
      String fromKey = effectiveRow.path("from").asText();
      String toKey = effectiveRow.path("to").asText();
      assertThat(fromKey).isNotBlank().isNotEqualTo(toKey);
      ObjectNode fromObject = effectiveObjectForKey(effectiveCatalogWire, fromKey);
      ObjectNode toObject = effectiveObjectForKey(effectiveCatalogWire, toKey);
      assertThat(fromObject.path("targetRef").isObject()).isTrue();
      assertThat(toObject.path("targetRef").isObject()).isTrue();
      assertThat(fromObject.path("targetRef").path("taskRef").asText())
          .isEqualTo(targetTaskRef);
      assertThat(toObject.path("targetRef").path("taskRef").asText())
          .isEqualTo(targetTaskRef);
      ObjectNode fromCandidate =
          generatedD1ObjectCandidate(fromObject, "d1-generated-from", actualBuildTaskKey);
      ObjectNode toCandidate =
          generatedD1ObjectCandidate(toObject, "d1-generated-to", actualBuildTaskKey);
      OntologyRefinementInput typedParentInput =
          OntologyRefinementInput.reopen(parent.input());
      List<ObjectNode> canonicalSourceCandidates =
          typedParentInput.canonicalCandidateMenu(List.of(targetTaskRef));
      JsonNode issuedSourceFacet =
          actualInput.at("/targetSlots/" + D1_BUILD_LINK_SLOT + "/targetRef");
      List<ObjectNode> localEntityObjectCandidates =
          canonicalSourceCandidates.stream()
              .filter(candidate -> "objects".equals(candidate.path("category").asText()))
              .filter(candidate ->
                  candidate.path("sourceFacets").isArray()
                      && candidate.path("sourceFacets").size() == 1
                      && issuedSourceFacet.equals(candidate.path("sourceFacets").path(0))
                      && "entities".equals(
                          candidate.path("sourceFacets").path(0).path("category").asText()))
              .toList();
      assertThat(localEntityObjectCandidates)
          .as("the exact BUILD slot facet resolves to one source-derived LOCAL entity candidate")
          .hasSize(1);
      ObjectNode localEntityObjectCandidate = localEntityObjectCandidates.get(0).deepCopy();
      assertThat(OntologyRefinementInput.matchesCanonicalCandidate(
              canonicalSourceCandidates, localEntityObjectCandidate))
          .isTrue();
      assertThat(effectiveObjectForKeyOrNull(effectiveCatalogWire, localEntityObjectCandidate.path("key").asText()))
          .as("the source-derived object candidate is not an effective root object")
          .isNull();
      if (directCanonicalTypedEndpointOnly) {
        assertProtectedCanonicalSourceEndpointTypedValidation(
            typedParentInput,
            effectiveCatalogWire,
            (ObjectNode) evidence.path("readingResult"),
            effectiveRow,
            localEntityObjectCandidate);
        return null;
      }
      ObjectNode targetCandidate =
          JSON.createObjectNode()
              .put("shortKey", "protected-link-target")
              .put("taskRef", targetTaskRef)
              .put("category", "links")
              .put("key", effectiveKey);
      targetCandidate.set("record", effectiveRow.deepCopy());
      targetCandidate
          .putArray("sourceFacets")
          .addObject()
          .put("readingTaskKey", D1_BUILD_TASK_KEY);
      ObjectNode sourceMenuEntry =
          (ObjectNode) originalBuildTask.path("sourceMenu").path(0);
      String sourceRef = sourceMenuEntry.path("sourceRef").asText();
      String blockRef = sourceMenuEntry.path("blockRef").asText();
      assertThat(sourceRef).isNotBlank();
      assertThat(blockRef).isNotBlank();
      assertThat(sourceMap.path("readingBlocks"))
          .anySatisfy(
              block -> {
                assertThat(block.path("sourceRef").asText()).isEqualTo(sourceRef);
                assertThat(block.path("blockRef").asText()).isEqualTo(blockRef);
              });
      ObjectNode patchTask =
          JSON.createObjectNode()
              .put("taskKey", "d1-protected-link-patch-round-1")
              .put("kind", "PATCH")
              .put("question", "Review the selected protected relation fields.");
      patchTask.set("scopeTaskRefs", originalBuildTask.path("scopeTaskRefs").deepCopy());
      patchTask
          .putArray("candidateMenu")
          .add(fromCandidate)
          .add(toCandidate)
          .add(targetCandidate);
      patchTask.set("sourceMenu", originalBuildTask.path("sourceMenu").deepCopy());
      patchTask.putArray("recordKinds").add("links");
      patchTask.set("modelConfiguration", originalBuildTask.path("modelConfiguration").deepCopy());
      patchTask
          .put("targetKind", "links")
          .put("targetKey", effectiveKey)
          .put("preimageSha256", sha256(CANONICAL.encodeCanonical(effectiveRow).copyToByteArray()));
      patchTask.putArray("allowedFields")
          .add("businessDirection")
          .add("connections")
          .add("from")
          .add("referenceDirection")
          .add("to");
      patchTask.putArray("editableConnectionIndices").add(0);
      patchTask.putArray("namedErrors").add("SOURCE_QUOTE_NOT_CONTIGUOUS");
      patchTask.put("round", 1);

      String taskKey = evidence.path("taskKey").asText();
      AnalysisStepModuleAddress parentAddress =
          (AnalysisStepModuleAddress) parentCheckpoint.address();
      PrivateModelJobResultStore privateJobs =
          new PrivateModelJobResultStore(
              root.resolve("journal"), parentAddress.runId(), "ontology-refinement");
      ObjectNode started = privateJobs.readOntologyStarted(taskKey).orElseThrow();
      ObjectNode outcome = privateJobs.readOntologyOutcome(taskKey).orElseThrow();
      var raw = privateJobs.readOntologyRaw(taskKey).orElseThrow();
      String recordPath =
          "/byTarget/" + D1_BUILD_LINK_SLOT + "/records/links/0";
      String preimageSha256 = sha256(CANONICAL.encodeCanonical(effectiveRow).copyToByteArray());
      ObjectNode policyWire =
          protectedV4PolicyWire(
              OntologyPublicationSupport.sourceKeyFor(sourceBasis),
              taskKey,
              effectiveKey,
              preimageSha256,
              effectiveRow,
              patchTask,
              actualInput,
              sourceMap,
              parentCheckpoint,
              started,
              outcome,
              raw.capturedUtf8().copyToByteArray(),
              recordPath);

      String expectedOriginTaskKey = taskKey + ":" + D1_BUILD_LINK_SLOT;
      assertThat(savedLink.path("key").asText())
          .as("origin resolution uses the raw key previously read from this saved link")
          .isEqualTo(rawLocalKey);
      List<String> observedOriginTuples = new ArrayList<>();
      int matchingOriginCount = 0;
      for (JsonNode origin :
          parent.effectiveCatalog().toJson().path("metadata").path("responseLocalKeyOrigins")) {
        String originTaskKey = origin.path("taskKey").asText();
        String originCategory = origin.path("category").asText();
        String originLocalKey = origin.path("localKey").asText();
        String originAddress = origin.path("address").asText();
        observedOriginTuples.add(
            "taskKey=" + originTaskKey
                + ",category=" + originCategory
                + ",localKey=" + originLocalKey
                + ",address=" + originAddress);
        if (expectedOriginTaskKey.equals(originTaskKey)
            && "relations".equals(originCategory)
            && rawLocalKey.equals(originLocalKey)
            && effectiveKey.equals(originAddress)) {
          matchingOriginCount++;
        }
      }
      assertThat(matchingOriginCount)
          .as(
              "saved response-local origin must bind task+slot=%s, raw key=%s, category=relations, "
                  + "effective key=%s; observed origins (four identity fields only): %s",
              expectedOriginTaskKey,
              rawLocalKey,
              effectiveKey,
              observedOriginTuples)
          .isEqualTo(1);

      OntologyRecordCorrectionPolicy policy = reopenProtectedV4(policyWire);
      assertThat(policy.schemaVersion()).isEqualTo("ontology-record-correction-policy-v4");
      assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenProtectedV3(policyWire))
          .as("the old protected-v3 parser does not reinterpret the v4 wire")
          .isInstanceOf(IllegalArgumentException.class);
      Method verifier =
          requiredD1Method(
              org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.class,
              "verifyByTargetOriginal",
              OntologyArtifactReader.OpenedScopedRefinementParent.class,
              OntologyRecordCorrectionPolicy.class,
              PrivateModelJobResultStore.class);
      Object verifiedOriginal =
          invokeResult(verifier, null, parent.opened(), policy, privateJobs);
      assertThat(verifiedOriginal).isNotNull();
      ObjectNode originalRecipeInput =
          (ObjectNode) policyWire.at("/targets/0/recipes/0/actualInput");
      ObjectNode originalRecipeSourceMap =
          (ObjectNode) policyWire.at("/targets/0/recipes/0/sourceMap");
      String referencedBodyRef =
          originalRecipeSourceMap.at("/readingBlocks/0/bodyRef").asText();
      assertThat(referencedBodyRef).isNotBlank();
      List<Integer> referencedBodyIndices = new ArrayList<>();
      for (int index = 0; index < originalRecipeInput.path("bodyStore").size(); index++) {
        if (referencedBodyRef.equals(
            originalRecipeInput.path("bodyStore").path(index).path("bodyRef").asText())) {
          referencedBodyIndices.add(index);
        }
      }
      assertThat(referencedBodyIndices)
          .as("the source-map block points to one actual body in the recipe input")
          .hasSize(1);
      int referencedBodyIndex = referencedBodyIndices.get(0);
      String originalBodyText =
          originalRecipeInput.path("bodyStore").path(referencedBodyIndex).path("text").asText();
      assertThat(originalBodyText).as("the recipe binds real captured source text").isNotBlank();
      int changedCodePointOffset = 0;
      while (changedCodePointOffset < originalBodyText.length()
          && Character.isWhitespace(originalBodyText.codePointAt(changedCodePointOffset))) {
        changedCodePointOffset +=
            Character.charCount(originalBodyText.codePointAt(changedCodePointOffset));
      }
      assertThat(changedCodePointOffset).isLessThan(originalBodyText.length());
      int changedCodePoint = originalBodyText.codePointAt(changedCodePointOffset);
      String replacement = changedCodePoint == 'x' ? "y" : "x";
      String changedBodyText =
          originalBodyText.substring(0, changedCodePointOffset)
              + replacement
              + originalBodyText.substring(
                  changedCodePointOffset + Character.charCount(changedCodePoint));
      ObjectNode changedInput = policyWire.deepCopy();
      ((ObjectNode)
              changedInput.at(
                  "/targets/0/recipes/0/actualInput/bodyStore/" + referencedBodyIndex))
          .put("text", changedBodyText);
      assertThat(CANONICAL.encodeCanonical(
              changedInput.at("/targets/0/recipes/0/actualInput")))
          .as("the negative changes captured body content, not an unused marker")
          .isNotEqualTo(CANONICAL.encodeCanonical(originalRecipeInput));
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value -> {
        ObjectNode body =
            (ObjectNode)
                value.at(
                    "/targets/0/recipes/0/actualInput/bodyStore/" + referencedBodyIndex);
        body.put("text", changedBodyText);
      });

      long originalSourceOffset =
          originalRecipeSourceMap.at("/readingBlocks/0/sourceRange/sourceStartOffsetUtf16").asLong();
      ObjectNode changedSourceMapWire = policyWire.deepCopy();
      ((ObjectNode)
              changedSourceMapWire.at(
                  "/targets/0/recipes/0/sourceMap/readingBlocks/0/sourceRange"))
          .put("sourceStartOffsetUtf16", originalSourceOffset + 1);
      assertThat(CANONICAL.encodeCanonical(
              changedSourceMapWire.at("/targets/0/recipes/0/sourceMap")))
          .as("the negative changes the actual physical source range")
          .isNotEqualTo(CANONICAL.encodeCanonical(originalRecipeSourceMap));
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value -> {
        ObjectNode sourceRange =
            (ObjectNode)
                value.at(
                    "/targets/0/recipes/0/sourceMap/readingBlocks/0/sourceRange");
        sourceRange.put(
            "sourceStartOffsetUtf16",
            sourceRange.path("sourceStartOffsetUtf16").asLong() + 1);
      });

      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value -> {
        ObjectNode taskTemplate =
            (ObjectNode) value.at("/targets/0/recipes/0/taskTemplate");
        taskTemplate.putArray("editableConnectionIndices");
      });
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value -> {
        ((ArrayNode) value.at("/targets/0/editableConnectionIndices"))
            .removeAll()
            .add(0)
            .add(0);
      });
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value -> {
        int outOfRange = effectiveRow.path("connections").size();
        ((ArrayNode) value.at("/targets/0/editableConnectionIndices"))
            .removeAll()
            .add(outOfRange);
        ((ArrayNode) value.at("/targets/0/recipes/0/taskTemplate/editableConnectionIndices"))
            .removeAll()
            .add(outOfRange);
      });
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value -> {
        ObjectNode receipt =
            (ObjectNode) value.at("/targets/0/originalBuildReceipt");
        receipt.put("targetSlot", "slot-live-v2-object");
        receipt.put("recordPath", "/byTarget/slot-live-v2-object/records/links/0");
      });
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value -> {
        ObjectNode target = (ObjectNode) value.path("targets").path(0);
        ObjectNode taskTemplate =
            (ObjectNode) target.at("/recipes/0/taskTemplate");
        ObjectNode targetRecord = candidateInMenu(
            taskTemplate, "links", target.path("recordKey").asText()).with("record");
        targetRecord.put("from", "unissued-d1-preimage-drift");
        String changedPreimage = sha256(CANONICAL.encodeCanonical(targetRecord).copyToByteArray());
        target.put("originalPreimageSha256", changedPreimage);
        ((ObjectNode) target.path("originalBuildReceipt")).put("beforeSha256", changedPreimage);
        target.put(
            "stableIdentity",
            correctionIdentity(
                value.path("sourceBasisKey").asText(),
                target.path("originalTaskKey").asText(),
                target.path("category").asText(),
                target.path("recordKey").asText(),
                changedPreimage));
        ((ObjectNode) target.path("recipes").path(0).path("taskTemplate"))
            .put("preimageSha256", changedPreimage);
      });

      Method preparePatch =
          requiredD1Method(
              org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial.class,
              "prepareActualPatchV3",
              ObjectNode.class,
              ObjectNode.class,
              OntologyRefinementInput.Task.class,
              org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop
                  .VerifiedByTargetOriginal.class);
      Object preparedPatch =
          invokeResult(
              preparePatch,
              null,
              actualInput,
              sourceMap,
              new OntologyRefinementInput.Task(patchTask),
              verifiedOriginal);
      Object request = invokeResult(preparedPatch.getClass().getMethod("request"), preparedPatch);
      assertThat(invokeResult(request.getClass().getMethod("taskKind"), request)).isEqualTo("PATCH");
      String systemInstructions =
          (String) invokeResult(request.getClass().getMethod("systemInstructions"), request);
      assertThat(systemInstructions)
          .contains("你正在复核一个已登记的关系候选。", "patch.connectionEdits")
          .doesNotContain("targetSlots");
      ObjectNode preparedInput =
          (ObjectNode) invokeResult(preparedPatch.getClass().getMethod("input"), preparedPatch);
      assertThat(preparedInput.at("/patch/editableConnectionIndices"))
          .isEqualTo(JSON.valueToTree(List.of(0)));
      ObjectNode preparedSchema =
          (ObjectNode) invokeResult(preparedPatch.getClass().getMethod("schema"), preparedPatch);
      assertThat(preparedSchema.toString()).contains("connectionEdits");
      JsonNode fromEnum =
          preparedSchema.at(
              "/properties/patch/properties/connectionEdits/items/properties/replacement/anyOf/0/properties/holderRef/enum");
      JsonNode toEnum =
          preparedSchema.at(
              "/properties/patch/properties/connectionEdits/items/properties/replacement/anyOf/0/properties/targetRef/enum");
      assertThat(fromEnum.isArray()).isTrue();
      assertThat(toEnum.isArray()).isTrue();
      assertThat(textValues(fromEnum)).containsExactlyInAnyOrder(fromKey, toKey);
      assertThat(textValues(toEnum)).containsExactlyInAnyOrder(fromKey, toKey);
      assertThat(
              preparedSchema.at(
                  "/properties/patch/properties/connectionEdits/items/properties/originalIndex/enum"))
          .isEqualTo(JSON.valueToTree(List.of(0)));
      assertThat(preparedSchema.at("/properties/patch/properties/connectionEdits/minItems").asInt())
          .isEqualTo(1);
      assertThat(preparedSchema.at("/properties/patch/properties/connectionEdits/maxItems").asInt())
          .isEqualTo(1);
      assertThat(preparedSchema.at("/properties/patch/properties/changes/additionalProperties").asBoolean())
          .isFalse();
      assertThat(preparedSchema.at("/properties/patch/properties/changes/properties").has("connections"))
          .isFalse();
      assertThat(effectiveRow.path("connections")).hasSize(2);
      assertD1NormalizationPreservesUntouchedConnection(effectiveRow.path("connections"));

      assertD1PatchRejects(
          preparePatch,
          actualInput,
          sourceMap,
          patchTask,
          verifiedOriginal,
          candidateMenu -> {
            for (int index = candidateMenu.size() - 1; index >= 0; index--) {
              if ("objects".equals(candidateMenu.path(index).path("category").asText())) {
                candidateMenu.remove(index);
              }
            }
          });
      assertD1PatchRejects(
          preparePatch,
          actualInput,
          sourceMap,
          patchTask,
          verifiedOriginal,
          candidateMenu -> ((ObjectNode) candidateMenu.path(0)).put("key", "unissued-object-key"));
      assertD1PatchRejects(
          preparePatch,
          actualInput,
          sourceMap,
          patchTask,
          verifiedOriginal,
          candidateMenu ->
              ((ObjectNode) candidateMenu.path(0).path("record"))
                  .put("meaning", "unissued object record"));
      assertD1PatchRejects(
          preparePatch,
          actualInput,
          sourceMap,
          patchTask,
          verifiedOriginal,
          candidateMenu ->
              ((ObjectNode) candidateMenu.path(0)).put("taskRef", "out-of-scope-object-task"));
      assertD1PatchRejects(
          preparePatch,
          actualInput,
          sourceMap,
          patchTask,
          verifiedOriginal,
          candidateMenu ->
              ((ObjectNode) candidateMenu.path(0).path("sourceFacets").path(0))
                  .put("readingTaskKey", "different-build-task"));

      ObjectNode sourceCandidateTask = patchTask.deepCopy();
      ArrayNode sourceCandidateMenu = JSON.createArrayNode();
      for (JsonNode candidate : patchTask.path("candidateMenu")) {
        if ("links".equals(candidate.path("category").asText())) {
          sourceCandidateMenu.add(localEntityObjectCandidate.deepCopy());
        }
        sourceCandidateMenu.add(candidate.deepCopy());
      }
      sourceCandidateTask.set("candidateMenu", sourceCandidateMenu);
      ObjectNode sourceCandidatePolicyWire =
          protectedV4PolicyWire(
              OntologyPublicationSupport.sourceKeyFor(sourceBasis),
              taskKey,
              effectiveKey,
              preimageSha256,
              effectiveRow,
              sourceCandidateTask,
              actualInput,
              sourceMap,
              parentCheckpoint,
              started,
              outcome,
              raw.capturedUtf8().copyToByteArray(),
              recordPath);
      assertThat(
              OntologyRefinementInput.matchesCanonicalCandidate(
                  canonicalSourceCandidates, localEntityObjectCandidate))
          .isTrue();
      assertThat(localEntityObjectCandidate.path("category").asText()).isEqualTo("objects");
      assertThat(localEntityObjectCandidate.path("sourceFacets").path(0).path("category").asText())
          .isEqualTo("entities");
      OntologyRecordCorrectionPolicy sourceCandidatePolicy =
          reopenProtectedV4(sourceCandidatePolicyWire);
      Object sourceCandidateVerified =
          invokeResult(verifier, null, parent.opened(), sourceCandidatePolicy, privateJobs);
      assertThat(sourceCandidateVerified)
          .as("a source-derived LOCAL entities-to-objects candidate is authenticated from the parent input")
          .isNotNull();
      Object preparedSourceCandidatePatch =
          invokeResult(
              preparePatch,
              null,
              actualInput,
              sourceMap,
              new OntologyRefinementInput.Task(sourceCandidateTask),
              sourceCandidateVerified);
      ObjectNode sourceCandidateSchema =
          (ObjectNode)
              invokeResult(
                  preparedSourceCandidatePatch.getClass().getMethod("schema"),
                  preparedSourceCandidatePatch);
      assertThat(
              textValues(
                  sourceCandidateSchema.at(
                      "/properties/patch/properties/connectionEdits/items/properties/replacement/anyOf/0/properties/holderRef/enum")))
          .contains(localEntityObjectCandidate.path("key").asText());
      assertProtectedV4OriginalRejects(
          parent.opened(), sourceCandidatePolicyWire, privateJobs, value -> {
            ObjectNode candidate = localEntityObjectCandidate(
                (ObjectNode) value.at("/targets/0/recipes/0/taskTemplate"));
            ((ObjectNode) candidate.path("record")).put("meaning", "changed source record");
          });
      assertProtectedV4OriginalRejects(
          parent.opened(), sourceCandidatePolicyWire, privateJobs, value -> {
            ObjectNode candidate = localEntityObjectCandidate(
                (ObjectNode) value.at("/targets/0/recipes/0/taskTemplate"));
            ((ObjectNode) candidate.path("sourceFacets").path(0))
                .put("responseFingerprint", "0".repeat(64));
          });
      assertProtectedV4OriginalRejects(
          parent.opened(), sourceCandidatePolicyWire, privateJobs, value -> {
            ObjectNode candidate = localEntityObjectCandidate(
                (ObjectNode) value.at("/targets/0/recipes/0/taskTemplate"));
            candidate.put("taskRef", "out-of-scope-source-entity-task");
          });
      assertD1PatchRejects(
          preparePatch,
          actualInput,
          sourceMap,
          sourceCandidateTask,
          sourceCandidateVerified,
          candidateMenu -> {
            ObjectNode changedTask = JSON.createObjectNode();
            changedTask.set("candidateMenu", candidateMenu);
            ((ObjectNode) localEntityObjectCandidate(changedTask).path("record"))
                .put("meaning", "changed source record");
          });
      assertD1PatchRejects(
          preparePatch,
          actualInput,
          sourceMap,
          sourceCandidateTask,
          sourceCandidateVerified,
          candidateMenu -> {
            ObjectNode changedTask = JSON.createObjectNode();
            changedTask.set("candidateMenu", candidateMenu);
            ObjectNode candidate = localEntityObjectCandidate(changedTask);
            ((ObjectNode) candidate.path("sourceFacets").path(0))
                .put("responseFingerprint", "0".repeat(64));
          });
      assertD1PatchRejects(
          preparePatch,
          actualInput,
          sourceMap,
          sourceCandidateTask,
          sourceCandidateVerified,
          candidateMenu -> {
            ObjectNode changedTask = JSON.createObjectNode();
            changedTask.set("candidateMenu", candidateMenu);
            localEntityObjectCandidate(changedTask)
                .put("taskRef", "out-of-scope-source-entity-task");
          });
      assertThat(CANONICAL.encodeCanonical(parent.effectiveCatalog().toJson()))
          .isEqualTo(CANONICAL.encodeCanonical(effectiveCatalogWire));
      if (executeFormalV18) {
        if (invalidJsonFirstRound) {
          return executeProtectedV18PlanV9(
              fixture,
              root,
              capture,
              environment,
              parentPlan,
              parentCheckpoint,
              effectiveCatalogWire,
              policyWire,
              policy,
              patchTask,
              false,
              null,
              Map.of(),
              0,
              "round-1",
              true);
        }
        return executeProtectedV18PlanV9(
            fixture,
            root,
            capture,
            environment,
            parentPlan,
            parentCheckpoint,
            effectiveCatalogWire,
            policyWire,
            policy,
            patchTask,
            false,
            null,
            Map.of());
      }
      return null;
    }
  }

  private static void assertProtectedV18HistoryRoundTwo(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      Path capture,
      Map<String, String> environment,
      ObjectNode originPlan,
      ModulePublicationReference originCheckpoint,
      ObjectNode originEffective,
      SelectedSourceBasis sourceBasis,
      boolean invalidJsonFirstRound)
      throws Exception {
    Path firstRoundFrozenConfig =
        fixture.configFile().resolveSibling("history-round-one-frozen-config.json");
    byte[] firstRoundConfigBytes = Files.readAllBytes(fixture.configFile());
    Files.write(firstRoundFrozenConfig, firstRoundConfigBytes);
    ProtectedV18Publication first =
        assertProtectedD1V4UsesActualSavedParent(
            fixture,
            root,
            ((AnalysisStepModuleAddress) originCheckpoint.address()).runId().toString(),
            originCheckpoint,
            sourceBasis,
            originPlan,
            capture,
            environment,
            true,
            invalidJsonFirstRound);
    assertThat(Files.readAllBytes(firstRoundFrozenConfig)).isEqualTo(firstRoundConfigBytes);
    assertThat(first).isNotNull();
    if (invalidJsonFirstRound) {
      assertThat(first.checkpoint()).isNull();
      assertThat(first.wrapper()).isNull();
    } else {
      assertThat(first.checkpoint()).isNotNull();
      assertThat(first.wrapper()).isNotNull();
    }
    assertThat(first.policy().at("/targets/0/recipes")).hasSize(1);
    assertThat(first.policy().at("/targets/0/recipes/0/round").asInt()).isEqualTo(1);

    if (!invalidJsonFirstRound) {
    Invocation firstAdmissionQuery =
        invokeFreshJvm(
            firstRoundFrozenConfig,
            environment,
            "artifact",
            "--run",
            first.runId(),
            "--key",
            "ONTOLOGY_ADMISSION",
            "--max-bytes",
            "16000000");
    if (firstAdmissionQuery.exitCode() != 0) {
      String directDiagnostic;
      try {
        directDiagnostic =
            diagnoseProtectedAdmissionArtifact(
                firstRoundFrozenConfig, first.runId(), "ONTOLOGY_ADMISSION", 16_000_000);
      } catch (Throwable directFailure) {
        throw new AssertionError(
            "first-round admission CLI returned "
                + firstAdmissionQuery.exitCode()
                + "; direct production artifact method failed with the underlying cause",
            directFailure);
      }
      throw new AssertionError(
          "first-round admission CLI failed, but direct production artifact method returned: "
              + directDiagnostic
              + "; cli="
              + firstAdmissionQuery.errors());
    }
    ProtectedArtifactSnapshot firstAdmissionArtifact =
        readProtectedArtifactSnapshot(
            firstRoundFrozenConfig,
            first.runId(),
            BusinessOutputArtifactKey.ONTOLOGY_ADMISSION,
            OntologyCatalogPublisher.ADMISSION_FILE,
            Integer.MAX_VALUE);
    assertProtectedArtifactMatchesCli(firstAdmissionArtifact, firstAdmissionQuery.output());
    assertProtectedArtifactIdentity(
        firstAdmissionArtifact,
        "ontology-protected-by-target-admission-v1",
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION");
    ObjectNode firstAdmission = standaloneBody(firstAdmissionArtifact.view().contentUtf8());
    assertThat(fieldNames(firstAdmission))
        .containsExactlyInAnyOrder("schemaVersion", "catalogSha256", "coverageSha256");
    assertThat(firstAdmission.has("states"))
        .as("v10 admission wire is hash-bound and carries no legacy v6 state object")
        .isFalse();

    Invocation firstCoverageQuery =
        invokeFreshJvm(
            firstRoundFrozenConfig,
            environment,
            "artifact",
            "--run",
            first.runId(),
            "--key",
            "ONTOLOGY_COVERAGE",
            "--max-bytes",
            "16000000");
    assertThat(firstCoverageQuery.exitCode()).as(firstCoverageQuery.errors()).isZero();
    ProtectedArtifactSnapshot firstCoverageArtifact =
        readProtectedArtifactSnapshot(
            firstRoundFrozenConfig,
            first.runId(),
            BusinessOutputArtifactKey.ONTOLOGY_COVERAGE,
            OntologyCatalogPublisher.COVERAGE_FILE,
            Integer.MAX_VALUE);
    assertProtectedArtifactMatchesCli(firstCoverageArtifact, firstCoverageQuery.output());
    assertProtectedArtifactIdentity(
        firstCoverageArtifact,
        "ontology-protected-by-target-coverage-v1",
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE");
    ObjectNode firstCoverage = standaloneBody(firstCoverageArtifact.view().contentUtf8());
    assertThat(fieldNames(firstCoverage)).containsExactlyInAnyOrder("schemaVersion", "catalogSha256");
    assertThat(firstAdmission.path("catalogSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(first.wrapper()).copyToByteArray()));
    assertThat(firstCoverage.path("catalogSha256").asText())
        .isEqualTo(firstAdmission.path("catalogSha256").asText());
    assertThat(firstAdmission.path("coverageSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(firstCoverage).copyToByteArray()));
    assertThatThrownBy(
            () ->
                readProtectedArtifactSnapshot(
                    firstRoundFrozenConfig,
                    first.runId(),
                    BusinessOutputArtifactKey.ONTOLOGY_ADMISSION,
                    OntologyCatalogPublisher.ADMISSION_FILE,
                    1))
        .as("protected admission honors the requested UTF-8 byte limit")
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                readProtectedArtifactSnapshot(
                    firstRoundFrozenConfig,
                    first.runId(),
                    BusinessOutputArtifactKey.ONTOLOGY_COVERAGE,
                    OntologyCatalogPublisher.COVERAGE_FILE,
                    1))
        .as("protected coverage honors the requested UTF-8 byte limit")
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                readProtectedArtifactSnapshot(
                    firstRoundFrozenConfig,
                    first.runId(),
                    BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP,
                    OntologyCatalogPublisher.SOURCE_MAP_FILE,
                    Integer.MAX_VALUE))
        .as("source-map payload remains unavailable on the public artifact path")
        .isInstanceOf(IllegalArgumentException.class);

    try (AutoCloseable stores = configuredStores(firstRoundFrozenConfig)) {
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      ModuleReceipt receipt = modules.reopen(first.checkpoint()).receipt();
      assertThat(receipt.status())
          .as("the first published correction remains withheld from formal admission")
          .isEqualTo(ModuleCompletionStatus.SUCCEEDED_WITH_GAPS);
      assertThat(receipt.gapRefs()).contains("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD");
    }
    }

    String firstTaskKey =
        first.policy().at("/targets/0/recipes/0/taskTemplate/taskKey").asText();
    AnalysisRunId firstRunId = AnalysisRunId.parse(first.runId());
    PrivateModelJobResultStore firstJobs =
        new PrivateModelJobResultStore(root.resolve("journal"), firstRunId, "ontology-refinement");
    ObjectNode firstStarted = firstJobs.readOntologyStarted(firstTaskKey).orElseThrow();
    ObjectNode firstOutcome = firstJobs.readOntologyOutcome(firstTaskKey).orElseThrow();
    byte[] firstRaw =
        firstJobs.readOntologyRaw(firstTaskKey).orElseThrow().capturedUtf8().copyToByteArray();
    String firstFingerprint = firstStarted.path("inputFingerprint").asText();
    assertThat(firstFingerprint).matches("[0-9a-f]{64}");
    assertThat(firstOutcome.path("metadata").path("inputFingerprint").asText())
        .isEqualTo(firstFingerprint);

    ObjectNode secondPolicyWire = first.policy().deepCopy();
    ObjectNode secondTarget = (ObjectNode) secondPolicyWire.at("/targets/0");
    ArrayNode recipes = (ArrayNode) secondTarget.path("recipes");
    ObjectNode secondRecipe = (ObjectNode) recipes.path(0).deepCopy();
    secondRecipe.put("round", 2);
    ObjectNode secondTask = (ObjectNode) secondRecipe.path("taskTemplate");
    String secondTaskKey = firstTaskKey + "-next";
    secondTask.put("taskKey", secondTaskKey);
    secondTask.put("round", 2);
    recipes.add(secondRecipe);
    secondTarget
        .withArray("historicalAttempts")
        .addObject()
        .put("priorRunId", first.runId())
        .put("taskKey", firstTaskKey)
        .put("inputFingerprint", firstFingerprint)
        .put("outcomeSha256", sha256(CANONICAL.encodeCanonical(firstOutcome).copyToByteArray()))
        .put("rawSha256", sha256(firstRaw));
    assertThat(secondTaskKey).isNotEqualTo(firstTaskKey);
    assertThat(secondPolicyWire.at("/targets/0/originalBuildReceipt/priorV8Checkpoint"))
        .isEqualTo(moduleReferenceWire(originCheckpoint));
    assertThat(secondPolicyWire.at("/targets/0/recipes/1/taskTemplate/taskKey").asText())
        .isEqualTo(secondTaskKey);
    OntologyRecordCorrectionPolicy secondPolicy = reopenProtectedV4(secondPolicyWire);

    ProtectedV18Publication second =
        executeProtectedV18PlanV9(
            fixture,
            root,
            capture,
            environment,
            originPlan,
            originCheckpoint,
            originEffective,
            secondPolicyWire,
            secondPolicy,
            secondTask,
            false,
            null,
            Map.of(),
            1,
            "round-2");

    assertThat(second.runId()).isNotEqualTo(first.runId());
    assertThat(second.wrapper().path("protectedByTargetCorrection").path("retainedParentCheckpoint"))
        .isEqualTo(moduleReferenceWire(originCheckpoint));
    assertThat(rawArtifactForTask(
            second.wrapper().path("effectiveCatalog").path("rawArtifacts"), firstTaskKey))
        .as("the off-chain round-one candidate is not silently adopted as the round-two parent")
        .isNull();
    assertThat(rawArtifactForTask(
            second.wrapper().path("effectiveCatalog").path("rawArtifacts"), secondTaskKey))
        .as("round two has its own actual private response")
        .isNotNull();
    assertThat(second.wrapper().at("/effectiveCatalog/relations"))
        .as("the round-two response changes the authorized target while retaining origin siblings")
        .isNotEmpty();
    assertThat(second.wrapper().at("/effectiveCatalog/relations"))
        .anySatisfy(
            row ->
                assertThat(row.path("key").asText())
                    .isEqualTo(second.correctedEffectiveKey()));

    PrivateModelJobResultStore secondJobs =
        new PrivateModelJobResultStore(
            root.resolve("journal"), AnalysisRunId.parse(second.runId()), "ontology-refinement");
    ObjectNode ledger =
        secondJobs.ontologyRefinementRecordAttemptSnapshot(
            secondPolicy.targets().get(0).stableIdentity(), 3);
    assertThat(ledger.path("usedAttempts").asInt()).isEqualTo(2);
    assertThat(ledger.path("occupiedRounds")).isEqualTo(JSON.valueToTree(List.of(1, 2)));
    assertThat(second.wrapper().path("protectedByTargetCorrection").path("policy")
            .at("/targets/0/historicalAttempts/0/outcomeSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(firstOutcome).copyToByteArray()));
    assertThat(second.wrapper().path("protectedByTargetCorrection").path("policy")
            .at("/targets/0/historicalAttempts/0/rawSha256").asText())
        .isEqualTo(sha256(firstRaw));
  }

  private static String diagnoseProtectedAdmissionArtifact(
      Path configFile, String runId, String artifactKey, int maxBytes) throws Exception {
    Class<?> runtimeType = Class.forName(RUNTIME_CLASS);
    Class<?> configurationType = Class.forName(RUNTIME_CLASS + "$Configuration");
    Class<?> argumentsType = Class.forName(RUNTIME_CLASS + "$Arguments");
    Object configuration =
        invokeResult(configurationType.getDeclaredMethod("load", Path.class), null, configFile);
    Object arguments =
        invokeResult(
            argumentsType.getDeclaredMethod("parse", String.class, List.class),
            null,
            "artifact",
            List.of(
                "--run",
                runId,
                "--key",
                artifactKey,
                "--max-bytes",
                Integer.toString(maxBytes)));
    StringWriter body = new StringWriter();
    int exitCode =
        (Integer)
            invokeResult(
                runtimeType.getDeclaredMethod(
                    "artifact", configurationType, argumentsType, PrintWriter.class),
                null,
                configuration,
                arguments,
                new PrintWriter(body));
    return "exitCode="
        + exitCode
        + ", bodyUtf8Bytes="
        + body.toString().getBytes(StandardCharsets.UTF_8).length;
  }

  private record ProtectedArtifactSnapshot(ArtifactView view, VerifiedCanonicalPayload payload) {}

  private static ProtectedArtifactSnapshot readProtectedArtifactSnapshot(
      Path configFile,
      String runId,
      BusinessOutputArtifactKey key,
      String fileName,
      int maxBytes)
      throws Exception {
    Class<?> runtimeType = Class.forName(RUNTIME_CLASS);
    Class<?> configurationType = Class.forName(RUNTIME_CLASS + "$Configuration");
    Class<?> storesType = Class.forName(RUNTIME_CLASS + "$OpenedStores");
    Object configuration =
        invokeResult(configurationType.getDeclaredMethod("load", Path.class), null, configFile);
    Object stores = invokeResult(storesType.getDeclaredMethod("open", configurationType), null, configuration);
    try {
      AnalysisRunId analysisRunId = AnalysisRunId.parse(runId);
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, analysisRunId).orElseThrow();
      Object reader =
          invokeResult(
              runtimeType.getDeclaredMethod(
                  "configuredArtifactReader",
                  configurationType,
                  storesType,
                  AnalysisRunId.class,
                  BusinessOutputArtifactKey.class),
              null,
              configuration,
              stores,
              analysisRunId,
              key);
      ArtifactView view =
          (ArtifactView)
              invokeResult(
                  reader.getClass().getMethod(
                      "read",
                      AnalysisRunId.class,
                      AnalysisRunOutput.class,
                      BusinessOutputArtifactKey.class,
                      int.class),
                  reader,
                  analysisRunId,
                  output,
                  key,
                  maxBytes);
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      ReopenedModulePublication publication = modules.reopen(output.ontologyOutput().catalogCheckpoint());
      VerifiedCanonicalPayload payload =
          publication.payloads().stream()
              .filter(value -> fileName.equals(value.descriptor().fileName()))
              .reduce((left, right) -> {
                throw new AssertionError("duplicate protected payload: " + fileName);
              })
              .orElseThrow(() -> new AssertionError("missing protected payload: " + fileName));
      return new ProtectedArtifactSnapshot(view, payload);
    } finally {
      ((AutoCloseable) stores).close();
    }
  }

  private static void assertProtectedArtifactMatchesCli(
      ProtectedArtifactSnapshot snapshot, String cliContent) {
    assertThat(snapshot.view().contentUtf8()).isEqualTo(cliContent);
    assertThat(snapshot.payload().canonicalUtf8().copyToByteArray())
        .isEqualTo(cliContent.getBytes(StandardCharsets.UTF_8));
  }

  private static void assertProtectedArtifactIdentity(
      ProtectedArtifactSnapshot snapshot, String schemaVersion, String artifactType) {
    ArtifactDescriptor descriptor = snapshot.payload().descriptor();
    byte[] bytes = snapshot.payload().canonicalUtf8().copyToByteArray();
    assertThat(descriptor.schemaVersion()).isEqualTo(schemaVersion);
    assertThat(descriptor.artifactType()).isEqualTo(artifactType);
    assertThat(descriptor.mediaType()).isEqualTo(CanonicalMediaType.APPLICATION_JSON);
    assertThat(descriptor.sizeBytes()).isEqualTo(bytes.length);
    assertThat(descriptor.sha256().value()).isEqualTo(sha256(bytes));
    assertThat(snapshot.view().schemaVersion()).isEqualTo(schemaVersion);
    assertThat(snapshot.view().mediaType()).isEqualTo("application/json");
    assertThat(snapshot.view().immutableReference().artifactId()).isEqualTo(descriptor.artifactId());
    assertThat(snapshot.view().immutableReference().sha256()).isEqualTo(descriptor.sha256());
    assertThat(snapshot.view().contentUtf8().getBytes(StandardCharsets.UTF_8)).isEqualTo(bytes);
  }

  private static ObjectNode standaloneBody(String body) throws IOException {
    JsonNode parsed = JSON.readTree(body);
    assertThat(parsed).isInstanceOf(ObjectNode.class);
    ObjectNode result = ((ObjectNode) parsed).deepCopy();
    result.remove(List.of("artifactType", "artifactId"));
    return result;
  }

  private static ProtectedV18Publication executeProtectedV18PlanV9(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      Path capture,
      Map<String, String> environment,
      ObjectNode parentPlan,
      ModulePublicationReference parentCheckpoint,
      ObjectNode parentEffective,
      ObjectNode policyWire,
      OntologyRecordCorrectionPolicy policy,
      ObjectNode patchTask,
      boolean isolatedTarget,
      String isolatedRawLocalKey,
      Map<String, String> expectedIsolatedObjectAddresses)
      throws Exception {
    return executeProtectedV18PlanV9(
        fixture,
        root,
        capture,
        environment,
        parentPlan,
        parentCheckpoint,
        parentEffective,
        policyWire,
        policy,
        patchTask,
        isolatedTarget,
        isolatedRawLocalKey,
        expectedIsolatedObjectAddresses,
        0,
        "round-1");
  }

  private static ProtectedV18Publication executeProtectedV18PlanV9(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      Path capture,
      Map<String, String> environment,
      ObjectNode parentPlan,
      ModulePublicationReference parentCheckpoint,
      ObjectNode parentEffective,
      ObjectNode policyWire,
      OntologyRecordCorrectionPolicy policy,
      ObjectNode patchTask,
      boolean isolatedTarget,
      String isolatedRawLocalKey,
      Map<String, String> expectedIsolatedObjectAddresses,
      int recipeIndex,
      String runLabel)
      throws Exception {
    return executeProtectedV18PlanV9(
        fixture,
        root,
        capture,
        environment,
        parentPlan,
        parentCheckpoint,
        parentEffective,
        policyWire,
        policy,
        patchTask,
        isolatedTarget,
        isolatedRawLocalKey,
        expectedIsolatedObjectAddresses,
        recipeIndex,
        runLabel,
        false);
  }

  private static ProtectedV18Publication executeProtectedV18PlanV9(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      Path capture,
      Map<String, String> environment,
      ObjectNode parentPlan,
      ModulePublicationReference parentCheckpoint,
      ObjectNode parentEffective,
      ObjectNode policyWire,
      OntologyRecordCorrectionPolicy policy,
      ObjectNode patchTask,
      boolean isolatedTarget,
      String isolatedRawLocalKey,
      Map<String, String> expectedIsolatedObjectAddresses,
      int recipeIndex,
      String runLabel,
      boolean invalidJsonResponse)
      throws Exception {
    String frozenPathSuffix = "round-1".equals(runLabel) ? "" : "-" + runLabel;
    Path policyFile =
        root.resolve("protected-by-target-correction-policy-v4" + frozenPathSuffix + ".json");
    byte[] policyBytes = CANONICAL.encodeCanonical(policyWire).copyToByteArray();
    Files.write(policyFile, policyBytes);

    ObjectNode plan = parentPlan.deepCopy();
    plan.put("schemaVersion", "ontology-refinement-plan-v9");
    plan.put("planId", "formal-protected-v18-effective-link-patch");
    plan.set("baseCatalogCheckpoint", moduleReferenceWire(parentCheckpoint));
    for (String field :
        List.of("privateImport", "historicalReplay", "reviewedSupplement", "recordCorrectionPolicy", "businessViewRecipe")) {
      plan.putNull(field);
    }
    plan.putArray("tasks");
    plan.putNull("nativeRelationAdoptions");
    plan.putObject("protectedByTargetCorrection")
        .put("path", policyFile.toAbsolutePath().normalize().toString())
        .put("sha256", sha256(policyBytes));
    assertThat(fieldNames(plan))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "planId",
            "baseCatalogCheckpoint",
            "scope",
            "budget",
            "privateImport",
            "historicalReplay",
            "reviewedSupplement",
            "recordCorrectionPolicy",
            "businessViewRecipe",
            "tasks",
            "protectedByTargetCorrection",
            "nativeRelationAdoptions");
    assertThat(plan.path("baseCatalogCheckpoint")).isEqualTo(moduleReferenceWire(parentCheckpoint));
    assertThat(plan.path("protectedByTargetCorrection").path("sha256").asText())
        .isEqualTo(sha256(policyBytes));
    Path planFile = root.resolve("formal-protected-v18-plan-v9" + frozenPathSuffix + ".json");
    writeCanonical(planFile, plan);

    int callsBeforeStart = requestCount(capture);
    Invocation start =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            planFile.toString());
    if (start.exitCode() != 0) {
      try {
        diagnoseProtectedV18PreparationFailure(fixture.configFile(), planFile);
      } catch (Throwable cause) {
        throw new AssertionError(
            "plan-v9 protected start failed; direct prepareProtectedByTarget diagnostic", cause);
      }
      throw new AssertionError(
          "plan-v9 protected start returned "
              + start.exitCode()
              + " although direct prepareProtectedByTarget succeeded: "
              + start.errors());
    }
    assertThat(start.exitCode()).as("plan-v9 protected start: " + start.errors()).isZero();
    assertThat(start.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(capture)).isEqualTo(callsBeforeStart);
    String patchRun = runId(start);

    String patchTaskKey =
        policyWire.at("/targets/0/recipes/" + recipeIndex + "/taskTemplate/taskKey").asText();
    assertThat(patchTaskKey)
        .as("the configured fake task key comes from the frozen recipe taskTemplate")
        .isEqualTo(patchTask.path("taskKey").asText())
        .isNotBlank();
    environment.put("P11_CONFIGURED_FAKE_PROTECTED_V18_PATCH_TASK_KEY", patchTaskKey);
    if (invalidJsonResponse) {
      environment.put(
          "P11_CONFIGURED_FAKE_PROTECTED_V18_INVALID_JSON_PATCH_TASK_KEY", patchTaskKey);
    } else {
      environment.remove("P11_CONFIGURED_FAKE_PROTECTED_V18_INVALID_JSON_PATCH_TASK_KEY");
    }
    int callsBeforeExecute = requestCount(capture);
    Invocation execution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            patchRun,
            "--refinement-plan",
            planFile.toString());
    if (invalidJsonResponse) {
      assertThat(requestCount(capture))
          .as("the failed first round still consumed exactly one physical Provider call")
          .isEqualTo(callsBeforeStart + 1);
      PrivateModelJobResultStore failedJobs =
          new PrivateModelJobResultStore(
              root.resolve("journal"), AnalysisRunId.parse(patchRun), "ontology-refinement");
      ObjectNode started = failedJobs.readOntologyStarted(patchTaskKey).orElseThrow();
      ObjectNode outcome = failedJobs.readOntologyOutcome(patchTaskKey).orElseThrow();
      var rawCapture = failedJobs.readOntologyRaw(patchTaskKey).orElseThrow();
      byte[] raw = rawCapture.capturedUtf8().copyToByteArray();
      byte[] invalidJson = "{\"schemaVersion\":".getBytes(StandardCharsets.UTF_8);
      assertThat(rawCapture.status()).hasToString("COMPLETE");
      assertThat(rawCapture.actualBytes()).isEqualTo(invalidJson.length);
      assertThat(raw).containsExactly(invalidJson);
      assertThat(Files.readAllBytes(capture.resolve("exec-" + (callsBeforeStart + 1) + ".response")))
          .containsExactly(invalidJson);
      assertThat(started.path("inputFingerprint").asText()).matches("[0-9a-f]{64}");
      assertThat(outcome.path("metadata").path("inputFingerprint").asText())
          .isEqualTo(started.path("inputFingerprint").asText());
      assertThat(outcome.path("taskKey").asText()).isEqualTo(patchTaskKey);
      assertThat(outcome.path("response").isNull()).isTrue();
      assertThat(outcome.path("metadata").path("requestStarted").asBoolean()).isTrue();
      assertThat(outcome.path("metadata").path("requestEnded").asBoolean()).isTrue();
      assertThat(outcome.path("metadata").path("structureValid").asBoolean()).isFalse();
      assertThat(outcome.path("metadata").path("rawCaptureStatus").asText()).isEqualTo("COMPLETE");
      assertThat(outcome.findValuesAsText("code")).containsExactly("INVALID_JSON");
      assertThat(execution.exitCode())
          .as("only the persisted INVALID_JSON terminal may explain this post-execution CLI failure")
          .isEqualTo(2);
      assertThat(execution.errors()).contains("CONFIGURATION_INVALID");
      return new ProtectedV18Publication(
          patchRun, null, null, policyWire.deepCopy(), null);
    }
    if (execution.exitCode() != 0) {
      String context;
      try {
        context =
            protectedV18ExecuteFailureContext(
                fixture.configFile(),
                root,
                patchRun,
                callsBeforeExecute,
                requestCount(capture),
                execution.errors());
      } catch (Throwable diagnosticFailure) {
        context = "read-only run context failed: " + diagnosticFailure;
      }
      try {
        String jobDiagnostic =
            diagnoseProtectedV18ExecutionPreflightFailure(
                fixture.configFile(), planFile, patchRun, root, patchTaskKey);
        throw new AssertionError(
            "plan-v9 execute-step returned "
                + execution.exitCode()
                + "; "
                + context
                + "; read-only diagnostic="
                + jobDiagnostic);
      } catch (Throwable cause) {
        if (cause instanceof AssertionError assertion
            && assertion.getMessage() != null
            && assertion.getMessage().startsWith("plan-v9 execute-step returned ")) {
          throw assertion;
        }
        throw new AssertionError(
            "plan-v9 execute-step failure diagnostic; "
                + context
                + "; no retry or second execute was performed",
            cause);
      }
    }
    assertThat(execution.exitCode()).as("plan-v9 protected execute: " + execution.errors()).isZero();
    assertThat(execution.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture)).isEqualTo(callsBeforeStart + 1);

    int patchRequestIndex = callsBeforeStart + 1;
    String prompt =
        Files.readString(capture.resolve("exec-" + patchRequestIndex + ".prompt"), StandardCharsets.UTF_8);
    JsonNode schema = JSON.readTree(Files.readAllBytes(capture.resolve("exec-" + patchRequestIndex + ".schema")));
    JsonNode actualPatchInput = structuredInput(prompt);
    assertThat(actualPatchInput.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-material-v3");
    assertThat(actualPatchInput.path("taskKey").asText()).isEqualTo(patchTaskKey);
    assertThat(actualPatchInput.path("kind").asText()).isEqualTo("PATCH");
    assertThat(actualPatchInput.at("/patch/editableConnectionIndices"))
        .isEqualTo(JSON.valueToTree(List.of(0)));
    assertThat(schema.at("/properties/schemaVersion/const").asText())
        .isEqualTo("ontology-refinement-response-v3");
    assertThat(prompt).contains("patch.connectionEdits");

    Invocation catalogQuery =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "artifact",
            "--run",
            patchRun,
            "--key",
            "ONTOLOGY_CATALOG",
            "--max-bytes",
            "16000000");
    assertThat(catalogQuery.exitCode()).as(catalogQuery.errors()).isZero();
    ObjectNode wrapper = (ObjectNode) JSON.readTree(catalogQuery.output());
    assertThat(fieldNames(wrapper))
        .containsExactlyInAnyOrder(
            "schemaVersion", "effectiveCatalog", "derivedView", "protectedByTargetCorrection");
    assertThat(wrapper.path("schemaVersion").asText())
        .isEqualTo("ontology-protected-by-target-catalog-v1");
    assertThat(wrapper.path("effectiveCatalog").isObject()).isTrue();
    assertThat(wrapper.path("derivedView").isObject()).isTrue();
    ObjectNode correctionReceipt = (ObjectNode) wrapper.path("protectedByTargetCorrection");
    assertThat(fieldNames(correctionReceipt))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "retainedParentCheckpoint",
            "policy",
            "patchRunId",
            "patchResult",
            "patchStartedSha256",
            "patchOutcomeSha256",
            "patchRawSha256");
    assertThat(correctionReceipt.path("schemaVersion").asText())
        .isEqualTo("ontology-protected-by-target-receipt-v1");
    assertThat(correctionReceipt.path("retainedParentCheckpoint"))
        .isEqualTo(moduleReferenceWire(parentCheckpoint));
    assertThat(CANONICAL.encodeCanonical(correctionReceipt.path("policy")))
        .isEqualTo(CANONICAL.encodeCanonical(policyWire));
    assertThat(correctionReceipt.path("patchRunId").asText()).isEqualTo(patchRun);

    AnalysisRunId patchRunId = AnalysisRunId.parse(patchRun);
    PrivateModelJobResultStore patchJobs =
        new PrivateModelJobResultStore(root.resolve("journal"), patchRunId, "ontology-refinement");
    ObjectNode started = patchJobs.readOntologyStarted(patchTaskKey).orElseThrow();
    ObjectNode outcome = patchJobs.readOntologyOutcome(patchTaskKey).orElseThrow();
    byte[] rawBytes =
        patchJobs.readOntologyRaw(patchTaskKey).orElseThrow().capturedUtf8().copyToByteArray();
    assertThat(correctionReceipt.path("patchStartedSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(started).copyToByteArray()));
    assertThat(correctionReceipt.path("patchOutcomeSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()));
    assertThat(correctionReceipt.path("patchRawSha256").asText()).isEqualTo(sha256(rawBytes));
    JsonNode patchResult = correctionReceipt.path("patchResult");
    assertThat(patchResult.isObject()).isTrue();
    assertThat(patchResult.path("response").path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-response-v3");
    assertThat(patchResult.at("/response/patch/connectionEdits").path(0).path("originalIndex").asInt())
        .isEqualTo(0);
    assertThat(patchResult.at("/response/patch/connectionEdits/0/replacement/holderField").asText())
        .isEqualTo("protected-v18-neutral-holder-field");

    JsonNode publishedEffective = wrapper.path("effectiveCatalog");
    JsonNode originalRaw =
        rawArtifactForTask(parentEffective.path("rawArtifacts"), D1_BUILD_TASK_KEY);
    assertThat(originalRaw).isNotNull();
    assertThat(rawArtifactForTask(publishedEffective.path("rawArtifacts"), D1_BUILD_TASK_KEY))
        .isEqualTo(originalRaw);
    String effectiveTargetKey =
        isolatedTarget ? null : policy.targets().get(0).recordKey();
    JsonNode targetRelation =
        isolatedTarget
            ? effectiveLinkForOrigin(
                (ObjectNode) publishedEffective,
                D1_BUILD_TASK_KEY,
                D1_BUILD_LINK_SLOT,
                isolatedRawLocalKey)
            : effectiveRelationByKey(publishedEffective.path("relations"), effectiveTargetKey);
    if (isolatedTarget) {
      assertThat(targetRelation)
          .as("the authenticated isolated target is promoted after the actual PATCH")
          .isNotNull();
      assertThat(expectedIsolatedObjectAddresses)
          .containsKeys(D2_FORWARD_MAIN_KEY, D2_FORWARD_DETAIL_KEY);
      List<JsonNode> originalTargetCandidates = new ArrayList<>();
      String targetRecordPath = policy.targets().get(0).recordPath();
      for (JsonNode candidate : patchTask.path("candidateMenu")) {
        if ("links".equals(candidate.path("category").asText())
            && targetRecordPath.equals(candidate.path("key").asText())) {
          originalTargetCandidates.add(candidate.path("record"));
        }
      }
      assertThat(originalTargetCandidates)
          .as("the real PATCH menu includes the exact original target record once")
          .hasSize(1);
      JsonNode beforeLink = originalTargetCandidates.get(0);
      JsonNode beforeConnections = beforeLink.path("connections");
      assertThat(beforeConnections).hasSize(2);
      assertThat(beforeConnections.path(0).path("holderRef").asText())
          .isEqualTo(beforeLink.path("from").asText());
      assertThat(beforeConnections.path(0).path("targetRef").asText())
          .isEqualTo(beforeLink.path("to").asText())
          .isEqualTo(D2_UNKNOWN_ENDPOINT_KEY);
      assertThat(beforeConnections.path(1).path("holderRef").asText())
          .isEqualTo(D2_LINK_ENDPOINT_B_KEY);
      assertThat(beforeConnections.path(1).path("targetRef").asText())
          .isEqualTo(beforeLink.path("from").asText());
      assertThat(beforeLink.path("from").asText()).isEqualTo(D2_FORWARD_MAIN_KEY);
      String patchedEndpoint = patchResult.at("/response/patch/changes/to").asText();
      Set<String> issuedEndpointKeys = new LinkedHashSet<>();
      for (JsonNode candidate : patchTask.path("candidateMenu")) {
        if ("objects".equals(candidate.path("category").asText())) {
          issuedEndpointKeys.add(candidate.path("key").asText());
        }
      }
      assertThat(issuedEndpointKeys).contains(patchedEndpoint);
      List<String> detailCandidateKeys = new ArrayList<>();
      for (JsonNode candidate : patchTask.path("candidateMenu")) {
        if ("objects".equals(candidate.path("category").asText())
            && "DETAIL_LINE".equals(candidate.at("/record/kind").asText())) {
          detailCandidateKeys.add(candidate.path("key").asText());
        }
      }
      assertThat(detailCandidateKeys)
          .as("the authenticated object menu has one actual detail-line endpoint")
          .hasSize(1);
      assertThat(patchedEndpoint).isEqualTo(detailCandidateKeys.get(0));
      JsonNode patchResponse = patchResult.path("response").path("patch");
      assertThat(patchResponse.path("connectionEdits")).hasSize(1);
      assertThat(patchResponse.at("/connectionEdits/0/originalIndex").asInt()).isZero();
      assertThat(patchResponse.at("/changes/from").asText())
          .isEqualTo(beforeLink.path("from").asText());
      assertThat(patchResponse.at("/changes/to").asText()).isEqualTo(patchedEndpoint);
      assertThat(patchResponse.at("/connectionEdits/0/replacement/holderRef").asText())
          .isEqualTo(beforeConnections.path(0).path("holderRef").asText());
      assertThat(patchResponse.at("/connectionEdits/0/replacement/targetRef").asText())
          .isEqualTo(patchedEndpoint);
      assertThat(patchResponse.path("changes").has("connections")).isFalse();
      ArrayNode rawNormalizedConnections =
          normalizePatchConnections(
              beforeConnections,
              patchTask.path("editableConnectionIndices"),
              patchResponse.path("connectionEdits"));
      assertThat(rawNormalizedConnections).hasSize(2);
      assertThat(CANONICAL.encodeCanonical(rawNormalizedConnections.path(1)))
          .as("raw PATCH composition leaves unedited connection 1 byte-for-byte unchanged")
          .isEqualTo(CANONICAL.encodeCanonical(beforeConnections.path(1)));
      assertThat(rawNormalizedConnections.path(0).path("holderRef").asText())
          .isEqualTo(beforeLink.path("from").asText());
      assertThat(rawNormalizedConnections.path(0).path("targetRef").asText())
          .isEqualTo(patchedEndpoint);
      assertThat(targetRelation.path("connections")).hasSize(2);
      assertThat(targetRelation.at("/connections/0/holderRef").asText())
          .isEqualTo(expectedIsolatedObjectAddresses.get(D2_FORWARD_MAIN_KEY));
      assertThat(targetRelation.at("/connections/0/targetRef").asText())
          .isEqualTo(expectedIsolatedObjectAddresses.get(D2_FORWARD_DETAIL_KEY));

      JsonNode main = requiredRecordByKey(publishedEffective.path("objects"), targetRelation.path("from").asText());
      JsonNode detail = requiredRecordByKey(publishedEffective.path("objects"), targetRelation.path("to").asText());
      assertThat(main.path("key").asText())
          .isEqualTo(expectedIsolatedObjectAddresses.get(D2_FORWARD_MAIN_KEY));
      assertThat(detail.path("key").asText())
          .isEqualTo(expectedIsolatedObjectAddresses.get(D2_FORWARD_DETAIL_KEY));
      assertThat(textValues(main.path("actions").path(0).path("targets")))
          .containsExactly(main.path("key").asText(), detail.path("key").asText());
      assertThat(detail.path("kind").asText()).isEqualTo("DETAIL_LINE");
      assertThat(detail.path("documentRef").asText()).isEqualTo(main.path("key").asText());
      assertThat(targetRelation.path("from").asText()).isEqualTo(main.path("key").asText());
      assertThat(targetRelation.path("to").asText()).isEqualTo(detail.path("key").asText());
      JsonNode finalUneditedConnection = targetRelation.path("connections").path(1);
      ObjectNode rawUneditedNonTyped = ((ObjectNode) beforeConnections.path(1)).deepCopy();
      rawUneditedNonTyped.remove(List.of("holderRef", "targetRef"));
      ObjectNode finalUneditedNonTyped = ((ObjectNode) finalUneditedConnection).deepCopy();
      finalUneditedNonTyped.remove(List.of("holderRef", "targetRef"));
      assertThat(finalUneditedConnection.path("holderRef").asText())
          .isEqualTo(
              effectiveObjectForOrigin(
                      parentEffective,
                      D1_BUILD_TASK_KEY,
                      D1_BUILD_LINK_SLOT,
                      D2_LINK_ENDPOINT_B_KEY)
                  .path("key")
                  .asText());
      assertThat(finalUneditedConnection.path("targetRef").asText())
          .isEqualTo(main.path("key").asText());
      assertThat(CANONICAL.encodeCanonical(finalUneditedNonTyped))
          .as("only typed addresses change in the unedited connection; non-typed fields stay in place")
          .isEqualTo(CANONICAL.encodeCanonical(rawUneditedNonTyped));
      for (String unchangedKey :
          List.of(
              D2_FORWARD_INDEPENDENT_KEY,
              D2_LINK_ENDPOINT_A_KEY,
              D2_LINK_ENDPOINT_B_KEY)) {
        ObjectNode originalUnchanged =
            effectiveObjectForOrigin(
                (ObjectNode) parentEffective,
                D1_BUILD_TASK_KEY,
                D1_BUILD_LINK_SLOT,
                unchangedKey);
        ObjectNode reopenedUnchanged =
            effectiveObjectForOrigin(
                (ObjectNode) publishedEffective,
                D1_BUILD_TASK_KEY,
                D1_BUILD_LINK_SLOT,
                unchangedKey);
        assertThat(CANONICAL.encodeCanonical(reopenedUnchanged))
            .as("independent C and valid D/E endpoints remain unchanged: %s", unchangedKey)
            .isEqualTo(CANONICAL.encodeCanonical(originalUnchanged));
      }
    } else {
      OntologyRecordCorrectionPolicy.Target authorizedTarget = policy.targets().get(0);
      assertThat(authorizedTarget.recordKey()).isEqualTo(effectiveTargetKey);
      JsonNode originalTarget =
          effectiveRelationByKey(parentEffective.path("relations"), effectiveTargetKey);
      assertThat(sha256(CANONICAL.encodeCanonical(originalTarget).copyToByteArray()))
          .as("the actual prior target row matches its policy-bound preimage")
          .isEqualTo(authorizedTarget.originalPreimageSha256());
      assertThat(targetRelation.path("key").asText()).isEqualTo(effectiveTargetKey);
      assertThat(CANONICAL.encodeCanonical(targetRelation))
          .as("the signed PATCH changes the exact authorized target row")
          .isNotEqualTo(CANONICAL.encodeCanonical(originalTarget));
    }
    List<String> publishedRelationBytes = new ArrayList<>();
    for (JsonNode relation : publishedEffective.path("relations")) {
      publishedRelationBytes.add(
          new String(CANONICAL.encodeCanonical(relation).copyToByteArray(), StandardCharsets.UTF_8));
    }
    String authorizedEffectiveTargetKey = null;
    if (!isolatedTarget) {
      authorizedEffectiveTargetKey = effectiveTargetKey;
      assertThat(authorizedEffectiveTargetKey).isNotBlank();
      assertThat(targetRelation.path("key").asText())
          .as("the changed effective row is exactly the policy-authorized target")
          .isEqualTo(authorizedEffectiveTargetKey);
      assertThat(parentEffective.path("relations")).anySatisfy(
          prior -> assertThat(prior.path("key").asText()).isEqualTo(effectiveTargetKey));
      assertThat(publishedEffective.path("relations")).anySatisfy(
          current -> assertThat(current.path("key").asText()).isEqualTo(effectiveTargetKey));
    }
    for (JsonNode previousRelation : parentEffective.path("relations")) {
      if (authorizedEffectiveTargetKey != null
          && authorizedEffectiveTargetKey.equals(previousRelation.path("key").asText())) {
        // This row is intentionally corrected by the signed PATCH. Check its new fields above;
        // only the other previously valid rows are unchanged siblings.
        continue;
      }
      assertThat(publishedRelationBytes)
          .as("the published catalog retains each prior valid relation sibling outside the authorized target")
          .contains(
              new String(
                  CANONICAL.encodeCanonical(previousRelation).copyToByteArray(),
                  StandardCharsets.UTF_8));
    }
    assertThat(rawArtifactForTask(publishedEffective.path("rawArtifacts"), patchTaskKey)).isNotNull();
    for (JsonNode originalRawArtifact : parentEffective.path("rawArtifacts")) {
      String originalTaskRef = originalRawArtifact.path("taskRef").asText();
      JsonNode reopenedRawArtifact =
          rawArtifactForTask(publishedEffective.path("rawArtifacts"), originalTaskRef);
      assertThat(reopenedRawArtifact)
          .as("the new v10 catalog retains every prior raw artifact, including the first correction")
          .isEqualTo(originalRawArtifact);
    }
    for (JsonNode originalIsolated : parentEffective.path("isolated")) {
      assertThat(canonicalRows(publishedEffective.path("isolated")))
          .as("the new v10 catalog retains the complete prior isolated projection")
          .contains(canonicalText(originalIsolated));
    }
    for (JsonNode originalIssue : parentEffective.path("issues")) {
      assertThat(canonicalRows(publishedEffective.path("issues")))
          .as("the new v10 catalog retains every prior issue")
          .contains(canonicalText(originalIssue));
    }
    ModulePublicationReference publishedCheckpoint =
        catalogCheckpointForRun(fixture.configFile(), patchRun);
    assertThat(publishedCheckpoint).isNotNull();
    return new ProtectedV18Publication(
        patchRun,
        publishedCheckpoint,
        wrapper.deepCopy(),
        policyWire.deepCopy(),
        isolatedTarget ? null : effectiveTargetKey);
  }

  private static ModulePublicationReference catalogCheckpointForRun(Path configFile, String runId)
      throws Exception {
    Object configuration = invokeConfiguredLoad(configFile);
    Object openedStores = invokeConfiguredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(runId))
              .orElseThrow();
      return output.ontologyOutput().catalogCheckpoint();
    }
  }

  private static void diagnoseProtectedV18PreparationFailure(Path configFile, Path planFile)
      throws Exception {
    Class<?> runtimeType = Class.forName(RUNTIME_CLASS);
    Class<?> configurationType = Class.forName(RUNTIME_CLASS + "$Configuration");
    Class<?> storesType = Class.forName(RUNTIME_CLASS + "$OpenedStores");
    Class<?> planType = Class.forName(RUNTIME_CLASS + "$RefinementPlan");
    Object configuration =
        invokeResult(configurationType.getDeclaredMethod("load", Path.class), null, configFile);
    Object plan = invokeResult(planType.getDeclaredMethod("load", Path.class), null, planFile);
    Object stores =
        invokeResult(storesType.getDeclaredMethod("open", configurationType), null, configuration);
    try {
      invokeResult(
          runtimeType.getDeclaredMethod(
              "prepareProtectedByTarget", configurationType, storesType, planType),
          null,
          configuration,
          stores,
          plan);
    } finally {
      ((AutoCloseable) stores).close();
    }
  }

  private static String diagnoseProtectedV18ExecutionPreflightFailure(
      Path configFile, Path planFile, String runId, Path root, String taskKey)
      throws Exception {
    Class<?> runtimeType = Class.forName(RUNTIME_CLASS);
    Object configuration = invokeConfiguredLoad(configFile);
    Object stores = invokeConfiguredStores(configuration);
    try {
      AnalysisRunId analysisRunId = AnalysisRunId.parse(runId);
      PrivateModelJobResultStore privateJobs =
          new PrivateModelJobResultStore(
              root.resolve("journal"), analysisRunId, "ontology-refinement");
      ObjectNode started = privateJobs.readOntologyStarted(taskKey).orElse(null);
      ObjectNode outcome = privateJobs.readOntologyOutcome(taskKey).orElse(null);
      byte[] raw =
          privateJobs
              .readOntologyRaw(taskKey)
              .map(saved -> saved.capturedUtf8().copyToByteArray())
              .orElse(null);
      if (started != null || outcome != null || raw != null) {
        return "the exact recipe job already has persisted material; did not prepare again: taskKey="
            + taskKey
            + ", startedPresent="
            + (started != null)
            + ", outcomeStatus="
            + (outcome == null ? "<missing>" : outcome.path("status").asText("<missing>"))
            + ", outcomeHasResponse="
            + (outcome != null && outcome.path("response").isObject())
            + ", outcomeDiagnostics="
            + (outcome == null
                ? "<missing>"
                : outcome.at("/validation/diagnostics").toString())
            + ", rawBytes="
            + (raw == null ? "<missing>" : raw.length);
      }
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              runStore, analysisRunId);
      Object request = persisted.request();
      Object savedInputs = request.getClass().getMethod("ontologyInputs").invoke(request);
      Class<?> targetType = Class.forName(RUNTIME_CLASS + "$Target");
      Object refinementTarget = null;
      for (Object constant : targetType.getEnumConstants()) {
        if (constant instanceof Enum<?> enumValue && "REFINEMENT".equals(enumValue.name())) {
          refinementTarget = constant;
          break;
        }
      }
      if (refinementTarget == null) throw new AssertionError("missing refinement target enum");
      Class<?> moduleReferenceType =
          Class.forName("org.sourceanalysis.app.artifact.ModulePublicationReference");
      Method preflight =
          runtimeType.getDeclaredMethod(
              "preflightExecutor",
              configuration.getClass(),
              stores.getClass(),
              targetType,
              moduleReferenceType,
              request.getClass(),
              savedInputs.getClass(),
              Path.class);
      Object executor =
          invokeResult(
          preflight,
          null,
          configuration,
          stores,
          refinementTarget,
          null,
          request,
          savedInputs,
          planFile);
      Object profile = savedInputs.getClass().getMethod("profile").invoke(savedInputs);
      Method requireConfiguration =
          executor
              .getClass()
              .getDeclaredMethod("requireConfiguration", AnalysisRunId.class, OntologyProfile.class);
      invokeResult(requireConfiguration, executor, AnalysisRunId.parse(runId), profile);
      return "no persisted job existed; read-only requireConfiguration succeeded";
    } finally {
      ((AutoCloseable) stores).close();
    }
  }

  private static String protectedV18ExecuteFailureContext(
      Path configFile,
      Path root,
      String runId,
      int providerCallsBefore,
      int providerCallsAfter,
      String failureCode)
      throws Exception {
    Object configuration = invokeConfiguredLoad(configFile);
    Object stores = invokeConfiguredStores(configuration);
    try {
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      AnalysisRunReference run =
          RunStoreBootstrap.reopenAnalysisRun(runStore, AnalysisRunId.parse(runId));
      boolean hasOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(runStore, AnalysisRunId.parse(runId)).isPresent();
      Path journal = root.resolve("journal");
      List<String> jobFiles = new ArrayList<>();
      if (Files.isDirectory(journal)) {
        try (var entries = Files.walk(journal)) {
          jobFiles =
              entries
                  .filter(Files::isRegularFile)
                  .map(journal::relativize)
                  .map(Path::toString)
                  .sorted()
                  .limit(200)
                  .toList();
        }
      }
      return "runId="
          + runId
          + ", tempRoot="
          + root.toAbsolutePath().normalize()
          + ", providerCalls="
          + providerCallsBefore
          + "->"
          + providerCallsAfter
          + ", lifecycle="
          + run.lifecycleState()
          + ", failureCode="
          + failureCode.replace('\n', ' ').replace('\r', ' ')
          + ", hasOutput="
          + hasOutput
          + ", journalFiles="
          + jobFiles;
    } finally {
      ((AutoCloseable) stores).close();
    }
  }

  private static void assertProtectedD2V4UsesActualIsolatedSavedParent(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      String refinementRun,
      ModulePublicationReference parentCheckpoint,
      SelectedSourceBasis sourceBasis,
      boolean dependencyReplayOnly,
      boolean executeFormalV18,
      ObjectNode parentPlan,
      Path capture,
      Map<String, String> environment)
      throws Exception {
    Object configuration = invokeConfiguredLoad(fixture.configFile());
    Object openedStores = invokeConfiguredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      CanonicalModuleArtifactStore modules =
          component(stores, "outputModules", CanonicalModuleArtifactStore.class);
      OpenedParentFixture parent =
          openRichParent(freshReaderForCheckpoint(stores, fixture.configFile()), parentCheckpoint);
      ObjectNode evidence =
          assertV8ReaderRetainsVerifiedByTargetEvidence(
              parent.opened(), modules, parentCheckpoint, root.resolve("journal"), D1_BUILD_TASK_KEY);
      String taskKey = evidence.path("taskKey").asText();
      ObjectNode effectiveBefore = parent.effectiveCatalog().toJson();
      JsonNode response = evidence.at("/readingResult/response");
      String recordPath = "/byTarget/" + D1_BUILD_LINK_SLOT + "/records/links/0";
      JsonNode rawRecord = response.at(recordPath);
      assertThat(rawRecord).isInstanceOf(ObjectNode.class);
      assertThat(rawRecord.path("to").asText()).isEqualTo(D2_UNKNOWN_ENDPOINT_KEY);
      if (executeFormalV18) {
        assertThat(rawRecord.path("from").asText()).isEqualTo(D2_FORWARD_MAIN_KEY);
        assertThat(rawRecord.path("connections").path(0).path("holderRef").asText())
            .isEqualTo(D2_FORWARD_MAIN_KEY);
      }
      String rawLocalKey = rawRecord.path("key").asText();
      assertThat(rawLocalKey).isNotBlank();

      List<ObjectNode> isolatedMatches = new ArrayList<>();
      for (JsonNode value : effectiveBefore.path("isolated")) {
        if ((D1_BUILD_TASK_KEY + ":" + D1_BUILD_LINK_SLOT)
                .equals(value.path("taskKey").asText())
            && "relations".equals(value.path("category").asText())
            && "UNKNOWN_TYPED_ENDPOINT".equals(value.path("isolationReason").asText())
            && rawLocalKey.equals(value.path("record").path("key").asText())) {
          isolatedMatches.add((ObjectNode) value.deepCopy());
        }
      }
      assertThat(isolatedMatches)
          .as(
              "the source-aware Reader exposes the exact isolated row; actual isolated=%s; origins=%s",
              isolatedEvidenceSummary(effectiveBefore),
              responseLocalOriginsSummary(effectiveBefore))
          .hasSize(1);
      ObjectNode isolatedRow = isolatedMatches.get(0);
      ObjectNode isolatedRecord = (ObjectNode) isolatedRow.path("record").deepCopy();
      assertThat(isolatedRow.path("taskKey").asText())
          .isEqualTo(D1_BUILD_TASK_KEY + ":" + D1_BUILD_LINK_SLOT);
      assertThat(isolatedRow.path("category").asText()).isEqualTo("relations");
      assertThat(effectiveBefore.path("relations"))
          .anySatisfy(
              row ->
                  assertThat(row.path("targetSlot").asText())
                      .isEqualTo(D1_BUILD_LINK_SLOT));

      if (dependencyReplayOnly && !executeFormalV18) {
        assertD2ForwardDependencyParent(
            response,
            effectiveBefore,
            taskKey,
            (OntologyArtifactReader.OpenedScopedRefinementParent) parent.opened());
        return;
      }
      if (dependencyReplayOnly)
        assertD2ForwardDependencyParent(
            response,
            effectiveBefore,
            taskKey,
            (OntologyArtifactReader.OpenedScopedRefinementParent) parent.opened());

      AnalysisStepModuleAddress address =
          (AnalysisStepModuleAddress) parentCheckpoint.address();
      PrivateModelJobResultStore privateJobs =
          new PrivateModelJobResultStore(
              root.resolve("journal"), address.runId(), "ontology-refinement");
      ObjectNode started = privateJobs.readOntologyStarted(taskKey).orElseThrow();
      ObjectNode outcome = privateJobs.readOntologyOutcome(taskKey).orElseThrow();
      byte[] rawBytes = privateJobs.readOntologyRaw(taskKey).orElseThrow().capturedUtf8().copyToByteArray();
      ObjectNode sourceMap =
          (ObjectNode) evidence.at("/readingResult/metadata/sourceMap").deepCopy();
      ObjectNode actualInput = (ObjectNode) evidence.path("actualInput").deepCopy();
      ObjectNode frozenTask = (ObjectNode) evidence.at("/readingResult/metadata/frozenTask");
      String targetTaskRef =
          actualInput.at("/targetSlots/" + D1_BUILD_LINK_SLOT + "/targetRef/taskRef").asText();
      assertThat(targetTaskRef).isNotBlank();
      assertThat(textValues(frozenTask.path("scopeTaskRefs"))).contains(targetTaskRef);

      ObjectNode patchTask =
          JSON.createObjectNode()
              .put("taskKey", "d2-isolated-link-patch-round-1")
              .put("kind", "PATCH")
              .put("question", "Correct the selected isolated relation endpoint using the supplied source.");
      patchTask.set("scopeTaskRefs", frozenTask.path("scopeTaskRefs").deepCopy());
      ArrayNode candidateMenu = patchTask.putArray("candidateMenu");
      Set<String> endpointKeys = new LinkedHashSet<>();
    Map<String, String> expectedIsolatedObjectAddresses = new LinkedHashMap<>();
      String protectedIsolatedEndpointKey = null;
      List<String> endpointRawLocalKeys = new ArrayList<>();
      if (dependencyReplayOnly) {
        endpointRawLocalKeys.addAll(List.of(D2_LINK_ENDPOINT_A_KEY, D2_LINK_ENDPOINT_B_KEY));
      } else {
        for (JsonNode object :
            response.path("byTarget").path(D1_BUILD_LINK_SLOT).path("records").path("objects")) {
          endpointRawLocalKeys.add(object.path("key").asText());
        }
      }
      for (String endpointRawLocalKey : endpointRawLocalKeys) {
        assertThat(endpointRawLocalKey).isNotBlank();
        ObjectNode effectiveObject =
            effectiveObjectForOrigin(
                effectiveBefore, taskKey, D1_BUILD_LINK_SLOT, endpointRawLocalKey);
        String effectiveKey = effectiveObject.path("key").asText();
        assertThat(endpointKeys.add(effectiveKey)).isTrue();
        candidateMenu.add(
            generatedD1ObjectCandidate(
                effectiveObject, "d2-endpoint-" + endpointKeys.size(), taskKey));
      }
      if (executeFormalV18) {
        JsonNode responseObjects =
            response.path("byTarget").path(D1_BUILD_LINK_SLOT).path("records").path("objects");
        List<JsonNode> forwardObjects = forwardDependencyRawObjectPair(responseObjects);
        for (JsonNode rawObject : forwardObjects) {
          String rawKey = rawObject.path("key").asText();
          String isolationReason =
              "DETAIL_LINE".equals(rawObject.path("kind").asText())
                  ? "DETAIL_LINE_PARENT_UNRESOLVED"
                  : "UNKNOWN_TYPED_OWNER";
          if ("DETAIL_LINE".equals(rawObject.path("kind").asText())) {
            protectedIsolatedEndpointKey = rawKey;
          }
          ObjectNode replayEvidence =
              isolatedReplayEvidence(
                  (OntologyArtifactReader.OpenedScopedRefinementParent) parent.opened(),
                  response,
                  effectiveBefore,
                  taskKey,
                  D1_BUILD_LINK_SLOT,
                  "objects", rawObject, isolationReason);
          assertThat(
                  expectedIsolatedObjectAddresses.putIfAbsent(
                      rawKey, replayEvidence.path("namespaceAddress").asText()))
              .as("each real raw object has one source-aware namespace address")
              .isNull();
          JsonNode savedIsolated = replayEvidence.path("isolatedRow");
          assertThat(replayEvidence.path("rawRecordSha256").asText())
              .isEqualTo(sha256(CANONICAL.encodeCanonical(rawObject).copyToByteArray()));
          assertThat(replayEvidence.path("isolatedRecordSha256").asText())
              .isEqualTo(
                  sha256(CANONICAL.encodeCanonical(savedIsolated.path("record")).copyToByteArray()));
          ObjectNode isolatedObjectCandidate =
              JSON.createObjectNode()
                  .put("shortKey", "d2-isolated-endpoint-" + rawKey)
                  .put("taskRef", targetTaskRef)
                  .put("category", "objects")
                  .put("key", rawKey);
          isolatedObjectCandidate.set("record", rawObject.deepCopy());
          isolatedObjectCandidate
              .putArray("sourceFacets")
              .addObject()
              .put("readingTaskKey", taskKey);
          candidateMenu.add(isolatedObjectCandidate);
          assertThat(endpointKeys.add(rawKey)).isTrue();
        }
      }
      assertThat(endpointKeys).hasSize(executeFormalV18 ? 4 : 2);
      ObjectNode isolatedCandidate =
          JSON.createObjectNode()
              .put("shortKey", "d2-isolated-link-target")
              .put("taskRef", targetTaskRef)
              .put("category", "links")
              .put("key", recordPath);
      isolatedCandidate.set("record", rawRecord.deepCopy());
      isolatedCandidate.putArray("sourceFacets").addObject().put("readingTaskKey", taskKey);
      candidateMenu.add(isolatedCandidate);
      patchTask.set("sourceMenu", frozenTask.path("sourceMenu").deepCopy());
      patchTask.putArray("recordKinds").add("links");
      patchTask.set("modelConfiguration", frozenTask.path("modelConfiguration").deepCopy());
      String preimageSha256 = sha256(CANONICAL.encodeCanonical(rawRecord).copyToByteArray());
      patchTask
          .put("targetKind", "links")
          .put("targetKey", recordPath)
          .put("preimageSha256", preimageSha256);
      patchTask.putArray("allowedFields")
          .add("businessDirection")
          .add("connections")
          .add("from")
          .add("referenceDirection")
          .add("to");
      patchTask.putArray("editableConnectionIndices").add(0);
      patchTask.putArray("namedErrors").add("UNKNOWN_TYPED_ENDPOINT");
      patchTask.put("round", 1);

      ObjectNode policyWire =
          isolatedProtectedV4PolicyWire(
              OntologyPublicationSupport.sourceKeyFor(sourceBasis),
              taskKey,
              recordPath,
              preimageSha256,
              rawRecord,
              isolatedRecord,
              isolatedRow.path("isolationReason").asText(),
              patchTask,
              actualInput,
              sourceMap,
              parentCheckpoint,
              started,
              outcome,
              rawBytes);
      OntologyRecordCorrectionPolicy policy = reopenProtectedV4(policyWire);
      assertThat(policy.schemaVersion()).isEqualTo("ontology-record-correction-policy-v4");
      OntologyRecordCorrectionPolicy.Target target = policy.targets().get(0);
      assertThat(target.recordKey()).isNull();
      assertThat(target.recordPath()).isEqualTo(recordPath);
      assertThat(target.originalPreimageSha256()).isEqualTo(preimageSha256);
      assertThat(target.stableIdentity())
          .isEqualTo(correctionPathIdentity(
              policy.sourceBasisKey(), taskKey, "links", recordPath, preimageSha256));
      ObjectNode receipt = policyWire.at("/targets/0/originalBuildReceipt").deepCopy();
      assertThat(fieldNames(receipt))
          .containsExactlyInAnyOrder(
              "priorV8Checkpoint",
              "priorRunId",
              "taskKey",
              "startedSha256",
              "inputFingerprint",
              "outcomeSha256",
              "rawSha256",
              "targetSlot",
              "recordPath",
              "originKind",
              "isolationReason",
              "rawRecordSha256",
              "isolatedRecordSha256");
      assertThat(receipt.path("originKind").asText()).isEqualTo("ISOLATED_GENERATED");
      assertThat(receipt.path("recordPath").asText()).isEqualTo(recordPath);
      assertThat(receipt.path("rawRecordSha256").asText()).isEqualTo(preimageSha256);
      assertThat(receipt.path("isolatedRecordSha256").asText())
          .isEqualTo(sha256(CANONICAL.encodeCanonical(isolatedRecord).copyToByteArray()));

      Method verifier =
          requiredD1Method(
              org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.class,
              "verifyByTargetOriginal",
              OntologyArtifactReader.OpenedScopedRefinementParent.class,
              OntologyRecordCorrectionPolicy.class,
              PrivateModelJobResultStore.class);
      Object verifiedOriginal = invokeResult(verifier, null, parent.opened(), policy, privateJobs);
      assertThat(verifiedOriginal).isNotNull();
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value ->
          ((ObjectNode) value.at("/targets/0/originalBuildReceipt"))
              .put("isolationReason", "UNKNOWN_TYPED_OWNER"));
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value ->
          ((ObjectNode) value.at("/targets/0/originalBuildReceipt"))
              .put("rawRecordSha256", "0".repeat(64)));
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value ->
          ((ObjectNode) value.at("/targets/0/originalBuildReceipt"))
              .put("isolatedRecordSha256", "0".repeat(64)));
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value -> {
        ObjectNode changedTarget = (ObjectNode) value.path("targets").path(0);
        String changedPreimage = "0".repeat(64);
        changedTarget.put("originalPreimageSha256", changedPreimage);
        changedTarget.put(
            "stableIdentity",
            correctionPathIdentity(
                value.path("sourceBasisKey").asText(), taskKey, "links", recordPath, changedPreimage));
      });
      assertProtectedV4OriginalRejects(parent.opened(), policyWire, privateJobs, value -> {
        ObjectNode changedReceipt = (ObjectNode) value.at("/targets/0/originalBuildReceipt");
        changedReceipt
            .put("targetSlot", "slot-live-v2-object")
            .put("recordPath", "/byTarget/slot-live-v2-object/records/links/0");
      });

      Method preparePatch =
          requiredD1Method(
              OntologyRefinementMaterial.class,
              "prepareActualPatchV3",
              ObjectNode.class,
              ObjectNode.class,
              OntologyRefinementInput.Task.class,
              org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop
                  .VerifiedByTargetOriginal.class);
      Object prepared =
          invokeResult(
              preparePatch,
              null,
              actualInput,
              sourceMap,
              new OntologyRefinementInput.Task(patchTask),
              verifiedOriginal);
      Object request = invokeResult(prepared.getClass().getMethod("request"), prepared);
      assertThat(invokeResult(request.getClass().getMethod("taskKind"), request)).isEqualTo("PATCH");
      assertThat((String) invokeResult(request.getClass().getMethod("systemInstructions"), request))
          .contains("你正在复核一个已登记的关系候选。", "patch.connectionEdits")
          .doesNotContain("targetSlots");
      ObjectNode preparedSchema =
          (ObjectNode) invokeResult(prepared.getClass().getMethod("schema"), prepared);
      if (executeFormalV18) {
        assertThat(protectedIsolatedEndpointKey).isNotBlank();
        assertThat(endpointKeys).contains(protectedIsolatedEndpointKey);
      }
      if (executeFormalV18) {
        assertThat(textValues(preparedSchema.at(
                "/properties/patch/properties/connectionEdits/items/properties/originalIndex/enum")))
            .containsExactly("0");
        assertThat(preparedSchema.at("/properties/patch/properties/connectionEdits/maxItems").asInt())
            .isEqualTo(1);
        assertThat(preparedSchema.at("/properties/patch/properties/changes/additionalProperties").asBoolean())
            .isFalse();
        assertThat(preparedSchema.at("/properties/patch/properties/changes/properties").has("connections"))
            .isFalse();
        assertThat(textValues(preparedSchema.at(
                "/properties/patch/properties/connectionEdits/items/properties/replacement/anyOf/0/properties/targetRef/enum")))
            .doesNotContain(D2_UNKNOWN_ENDPOINT_KEY);
      }
      assertThat(textValues(preparedSchema.at(
              "/properties/patch/properties/connectionEdits/items/properties/replacement/anyOf/0/properties/holderRef/enum")))
          .containsAll(endpointKeys);
      if (dependencyReplayOnly) {
        assertThat(textValues(
                preparedSchema.at("/properties/patch/properties/changes/properties/to/enum")))
            .containsAll(endpointKeys);
      }
      assertThat(CANONICAL.encodeCanonical(parent.effectiveCatalog().toJson()))
          .isEqualTo(CANONICAL.encodeCanonical(effectiveBefore));
      if (executeFormalV18) {
        if (dependencyReplayOnly) {
          environment.put("P11_CONFIGURED_FAKE_PROTECTED_V18_ISOLATED_ENDPOINT_FIX", "1");
          environment.put(
              "P11_CONFIGURED_FAKE_PROTECTED_V18_ISOLATED_ENDPOINT_KEY",
              protectedIsolatedEndpointKey);
        }
        executeProtectedV18PlanV9(
            fixture,
            root,
            capture,
            environment,
            parentPlan,
            parentCheckpoint,
            effectiveBefore,
            policyWire,
            policy,
            patchTask,
            dependencyReplayOnly,
            dependencyReplayOnly ? rawLocalKey : null,
            dependencyReplayOnly ? expectedIsolatedObjectAddresses : Map.of());
      }
    }
  }

  private static void executeCumulativeProtectedV18Targets(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      Path capture,
      Map<String, String> environment,
      ObjectNode parentPlan,
      String originRun,
      ModulePublicationReference originV8Checkpoint,
      SelectedSourceBasis sourceBasis)
      throws Exception {
    ProtectedTargetPolicy originATarget =
        protectedPolicyForActualV8Relation(
            fixture,
            root,
            originV8Checkpoint,
            sourceBasis,
            D1_BUILD_TASK_KEY,
            null,
            "d1-cumulative-second-target-patch-round-1");
    ProtectedTargetPolicy firstTarget =
        protectedPolicyForActualV8Relation(
            fixture,
            root,
            originV8Checkpoint,
            sourceBasis,
            null,
            originATarget.target().recordKey(),
            "d1-cumulative-first-target-patch-round-1");
    assertThat(firstTarget.target().recordKey()).isNotEqualTo(originATarget.target().recordKey());
    ObjectNode originAEffective = openV8Effective(originV8Checkpoint, fixture.configFile());
    ProtectedV18Publication first =
        executeProtectedV18PlanV9(
            fixture,
            root,
            capture,
            environment,
            parentPlan,
            originV8Checkpoint,
            originAEffective,
            firstTarget.wire(),
            firstTarget.policy(),
            firstTarget.patchTask(),
            false,
            null,
            Map.of());
    assertThat(first.checkpoint()).isNotEqualTo(originV8Checkpoint);
    assertThat(first.correctedEffectiveKey()).isEqualTo(firstTarget.target().recordKey());

    AlternateV8Origin alternate =
        buildAlternateV8OriginWithRealSiblingChange(
            fixture, root, capture, environment, parentPlan, originRun);
    assertThat(alternate.checkpoint()).isNotEqualTo(originV8Checkpoint);
    ObjectNode alternateEffective = openV8Effective(alternate.checkpoint(), fixture.configFile());
    ProtectedTargetPolicy alternateTarget =
        protectedPolicyForActualV8Relation(
            fixture,
            root,
            alternate.checkpoint(),
            sourceBasis,
            D1_BUILD_TASK_KEY,
            null,
            "d1-cumulative-alternate-origin-control-patch-round-1");
    assertThat(alternateTarget.target().recordKey())
        .as("the alternate BUILD has the same stable target identity")
        .isEqualTo(originATarget.target().recordKey());
    assertThat(alternateTarget.target().originalPreimageSha256())
        .as("the protected target itself is byte-identical across the two v8 answers")
        .isEqualTo(originATarget.target().originalPreimageSha256());
    assertThat(alternateTarget.wire().path("sourceBasisKey"))
        .isEqualTo(originATarget.wire().path("sourceBasisKey"));
    assertThat(alternateTarget.wire().at("/targets/0/recipes/0/taskTemplate/scopeTaskRefs"))
        .isEqualTo(originATarget.wire().at("/targets/0/recipes/0/taskTemplate/scopeTaskRefs"));
    JsonNode originATargetRow =
        effectiveRelationByKey(
            originAEffective.path("relations"), originATarget.target().recordKey());
    JsonNode alternateTargetRow =
        effectiveRelationByKey(
            alternateEffective.path("relations"), alternateTarget.target().recordKey());
    assertThat(CANONICAL.encodeCanonical(alternateTargetRow))
        .as("the alternate parent retains the exact same target preimage")
        .isEqualTo(CANONICAL.encodeCanonical(originATargetRow));
    JsonNode originASibling =
        effectiveRelationByKey(
            originAEffective.path("relations"), firstTarget.target().recordKey());
    JsonNode alternateSibling =
        effectiveRelationByKey(
            alternateEffective.path("relations"), firstTarget.target().recordKey());
    assertThat(CANONICAL.encodeCanonical(alternateSibling))
        .as("a second actual v8 run changes only a valid sibling relation")
        .isNotEqualTo(CANONICAL.encodeCanonical(originASibling));

    JsonNode currentUntouchedTarget =
        effectiveRelationByKey(
            first.wrapper().path("effectiveCatalog").path("relations"),
            originATarget.target().recordKey());
    assertThat(CANONICAL.encodeCanonical(currentUntouchedTarget))
        .as("the current protected-v10 parent still has the same second-target preimage")
        .isEqualTo(CANONICAL.encodeCanonical(originATargetRow));
    assertThat(alternateTarget.wire().at("/targets/0/originalBuildReceipt/priorV8Checkpoint"))
        .isEqualTo(moduleReferenceWire(alternate.checkpoint()));

    assertStartRejectsBeforeProvider(
        fixture,
        capture,
        environment,
        root.resolve("alternate-origin-policy.json"),
        root.resolve("alternate-origin-plan.json"),
        parentPlan,
        (ObjectNode) moduleReferenceWire(first.checkpoint()),
        alternateTarget.wire(),
        "same-target-different-v8-origin");

    ProtectedV18Publication second =
        executeProtectedV18PlanV9(
            fixture,
            root,
            capture,
            environment,
            parentPlan,
            first.checkpoint(),
            (ObjectNode) first.wrapper().path("effectiveCatalog").deepCopy(),
            originATarget.wire(),
            originATarget.policy(),
            originATarget.patchTask(),
            false,
            null,
            Map.of());

    JsonNode receipt = second.wrapper().path("protectedByTargetCorrection");
    assertThat(receipt.path("retainedParentCheckpoint"))
        .as("the second v10 receipt binds the current protected-v10 parent")
        .isEqualTo(moduleReferenceWire(first.checkpoint()));
    assertThat(second.policy().at("/targets/0/originalBuildReceipt/priorV8Checkpoint"))
        .as("the second target keeps its independent original v8 source")
        .isEqualTo(moduleReferenceWire(originV8Checkpoint));
    assertThat(receipt.path("retainedParentCheckpoint"))
        .isNotEqualTo(second.policy().at("/targets/0/originalBuildReceipt/priorV8Checkpoint"));
    JsonNode afterFirstTarget =
        effectiveRelationByKey(
            second.wrapper().path("effectiveCatalog").path("relations"),
            first.correctedEffectiveKey());
    JsonNode beforeSecondRunFirstTarget =
        effectiveRelationByKey(
            first.wrapper().path("effectiveCatalog").path("relations"),
            first.correctedEffectiveKey());
    assertThat(CANONICAL.encodeCanonical(afterFirstTarget))
        .as("the second target adoption keeps the first protected correction")
        .isEqualTo(CANONICAL.encodeCanonical(beforeSecondRunFirstTarget));

    assertCurrentAndOriginDriftRejectBeforeProvider(
        fixture,
        capture,
        environment,
        root,
        parentPlan,
        first.checkpoint(),
        originV8Checkpoint,
        originATarget.wire());
  }

  private static ProtectedTargetPolicy protectedPolicyForActualV8Relation(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      ModulePublicationReference originV8Checkpoint,
      SelectedSourceBasis sourceBasis,
      String exactTaskKey,
      String excludedEffectiveKey,
      String patchTaskKey)
      throws Exception {
    Object configuration = invokeConfiguredLoad(fixture.configFile());
    Object openedStores = invokeConfiguredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      OpenedParentFixture origin =
          openRichParent(freshReaderForCheckpoint(stores, fixture.configFile()), originV8Checkpoint);
      ObjectNode effective = origin.effectiveCatalog().toJson();
      JsonNode selectedOrigin = null;
      String selectedTaskKey = null;
      String selectedRawKey = null;
      String suffix = ":" + D1_BUILD_LINK_SLOT;
      for (JsonNode item : effective.path("metadata").path("responseLocalKeyOrigins")) {
        if (!"relations".equals(item.path("category").asText())) continue;
        String candidateQualified = item.path("taskKey").asText();
        if (!candidateQualified.endsWith(suffix)) continue;
        String candidateTask =
            candidateQualified.substring(0, candidateQualified.length() - suffix.length());
        if (exactTaskKey != null && !exactTaskKey.equals(candidateTask)) continue;
        if (exactTaskKey == null && D1_BUILD_TASK_KEY.equals(candidateTask)) continue;
        String candidateAddress = item.path("address").asText();
        if (candidateAddress.isBlank()
            || (excludedEffectiveKey != null && excludedEffectiveKey.equals(candidateAddress))) {
          continue;
        }
        List<JsonNode> matchingRows = new ArrayList<>();
        for (JsonNode relation : effective.path("relations")) {
          if (candidateAddress.equals(relation.path("key").asText())) matchingRows.add(relation);
        }
        if (matchingRows.size() != 1) continue;
        selectedOrigin = item;
        selectedTaskKey = candidateTask;
        selectedRawKey = item.path("localKey").asText();
        break;
      }
      assertThat(selectedOrigin)
          .as("the same saved v8 parent supplies a second effective link origin")
          .isNotNull();
      assertThat(selectedTaskKey).isNotBlank();
      assertThat(selectedRawKey).isNotBlank();

      ObjectNode evidence = readingEvidence(origin.opened(), selectedTaskKey);
      assertThat(evidence.path("taskKey").asText()).isEqualTo(selectedTaskKey);
      JsonNode actualResponse = evidence.at("/readingResult/response");
      JsonNode rawLinks =
          actualResponse.at("/byTarget/" + D1_BUILD_LINK_SLOT + "/records/links");
      List<JsonNode> matchingRawRows = new ArrayList<>();
      int rawIndex = -1;
      for (int index = 0; index < rawLinks.size(); index++) {
        JsonNode row = rawLinks.path(index);
        if (selectedRawKey.equals(row.path("key").asText())) {
          matchingRawRows.add(row);
          rawIndex = index;
        }
      }
      assertThat(matchingRawRows)
          .as("the independently sourced response has the exact row named by its origin tuple")
          .hasSize(1);
      ObjectNode rawRecord = (ObjectNode) matchingRawRows.get(0).deepCopy();
      ObjectNode actualInput = (ObjectNode) evidence.path("actualInput").deepCopy();
      ObjectNode sourceMap =
          (ObjectNode) evidence.at("/readingResult/metadata/sourceMap").deepCopy();
      ObjectNode frozenTask = (ObjectNode) evidence.at("/readingResult/metadata/frozenTask");
      String targetTaskRef =
          actualInput.at("/targetSlots/" + D1_BUILD_LINK_SLOT + "/targetRef/taskRef").asText();
      assertThat(textValues(frozenTask.path("scopeTaskRefs"))).contains(targetTaskRef);
      ObjectNode effectiveRow =
          effectiveLinkForOrigin(
              effective,
              selectedTaskKey,
              D1_BUILD_LINK_SLOT,
              selectedRawKey);
      String effectiveKey = selectedOrigin.path("address").asText();
      assertThat(effectiveRow.path("key").asText()).isEqualTo(effectiveKey);
      assertThat(effectiveKey).isNotEqualTo(excludedEffectiveKey);
      String fromKey = effectiveRow.path("from").asText();
      String toKey = effectiveRow.path("to").asText();
      ObjectNode fromObject = effectiveObjectForKey(effective, fromKey);
      ObjectNode toObject = effectiveObjectForKey(effective, toKey);
      assertThat(fromObject.path("targetRef").path("taskRef").asText()).isEqualTo(targetTaskRef);
      assertThat(toObject.path("targetRef").path("taskRef").asText()).isEqualTo(targetTaskRef);
      ObjectNode patchTask =
          JSON.createObjectNode()
              .put("taskKey", patchTaskKey)
              .put("kind", "PATCH")
              .put("question", "Review this separate protected relation from its original BUILD evidence.");
      patchTask.set("scopeTaskRefs", frozenTask.path("scopeTaskRefs").deepCopy());
      patchTask
          .putArray("candidateMenu")
          .add(generatedD1ObjectCandidate(fromObject, "cumulative-second-from", selectedTaskKey))
          .add(generatedD1ObjectCandidate(toObject, "cumulative-second-to", selectedTaskKey));
      ObjectNode targetCandidate =
          JSON.createObjectNode()
              .put("shortKey", "cumulative-second-link-target")
              .put("taskRef", targetTaskRef)
              .put("category", "links")
              .put("key", effectiveKey);
      targetCandidate.set("record", effectiveRow.deepCopy());
      targetCandidate
          .putArray("sourceFacets")
          .addObject()
          .put("readingTaskKey", selectedTaskKey);
      patchTask.withArray("candidateMenu").add(targetCandidate);
      patchTask.set("sourceMenu", frozenTask.path("sourceMenu").deepCopy());
      patchTask.putArray("recordKinds").add("links");
      patchTask.set("modelConfiguration", frozenTask.path("modelConfiguration").deepCopy());
      patchTask
          .put("targetKind", "links")
          .put("targetKey", effectiveKey)
          .put("preimageSha256", sha256(CANONICAL.encodeCanonical(effectiveRow).copyToByteArray()));
      patchTask.putArray("allowedFields")
          .add("businessDirection")
          .add("connections")
          .add("from")
          .add("referenceDirection")
          .add("to");
      patchTask.putArray("editableConnectionIndices").add(0);
      patchTask.putArray("namedErrors").add("SOURCE_QUOTE_NOT_CONTIGUOUS");
      patchTask.put("round", 1);

      ModulePublicationReference originCheckpoint = origin.checkpoint();
      AnalysisStepModuleAddress originAddress =
          (AnalysisStepModuleAddress) originCheckpoint.address();
      PrivateModelJobResultStore privateJobs =
          new PrivateModelJobResultStore(
              root.resolve("journal"), originAddress.runId(), "ontology-refinement");
      ObjectNode started = privateJobs.readOntologyStarted(selectedTaskKey).orElseThrow();
      ObjectNode outcome = privateJobs.readOntologyOutcome(selectedTaskKey).orElseThrow();
      byte[] rawBytes =
          privateJobs.readOntologyRaw(selectedTaskKey).orElseThrow().capturedUtf8().copyToByteArray();
      String recordPath =
          "/byTarget/" + D1_BUILD_LINK_SLOT + "/records/links/" + rawIndex;
      String preimageSha256 = sha256(CANONICAL.encodeCanonical(effectiveRow).copyToByteArray());
      ObjectNode wire =
          protectedV4PolicyWire(
              OntologyPublicationSupport.sourceKeyFor(sourceBasis),
              selectedTaskKey,
              effectiveKey,
              preimageSha256,
              effectiveRow,
              patchTask,
              actualInput,
              sourceMap,
              originCheckpoint,
              started,
              outcome,
              rawBytes,
              recordPath);
      ObjectNode receipt = (ObjectNode) wire.at("/targets/0/originalBuildReceipt");
      receipt.put("taskKey", selectedTaskKey);
      receipt.put("targetSlot", D1_BUILD_LINK_SLOT);
      ObjectNode targetWire = (ObjectNode) wire.path("targets").path(0);
      targetWire.put("originalTaskKey", selectedTaskKey);
      targetWire.put(
          "stableIdentity",
          correctionIdentity(
              wire.path("sourceBasisKey").asText(),
              selectedTaskKey,
              "links",
              effectiveKey,
              preimageSha256));
      OntologyRecordCorrectionPolicy policy = reopenProtectedV4(wire);
      assertThat(policy.targets()).hasSize(1);
      assertThat(policy.targets().get(0).recordKey()).isEqualTo(effectiveKey);
      assertThat(policy.targets().get(0).stableIdentity())
          .isEqualTo(
              correctionIdentity(
                  wire.path("sourceBasisKey").asText(),
                  selectedTaskKey,
                  "links",
                  effectiveKey,
                  preimageSha256));
      if (!D1_BUILD_TASK_KEY.equals(selectedTaskKey)) {
        assertThat(policy.targets().get(0).stableIdentity())
            .isNotEqualTo(
                correctionIdentity(
                    wire.path("sourceBasisKey").asText(),
                    D1_BUILD_TASK_KEY,
                    "links",
                    effectiveKey,
                    preimageSha256));
      }
      return new ProtectedTargetPolicy(wire, policy, patchTask, policy.targets().get(0));
    }
  }

  private static AlternateV8Origin buildAlternateV8OriginWithRealSiblingChange(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path root,
      Path capture,
      Map<String, String> environment,
      ObjectNode originalPlan,
      String originalRunId)
      throws Exception {
    ObjectNode alternatePlan = originalPlan.deepCopy();
    alternatePlan.put("planId", "live-v6-nonzero-v2-alternate-origin-sibling");
    assertThat(alternatePlan.path("baseCatalogCheckpoint"))
        .isEqualTo(originalPlan.path("baseCatalogCheckpoint"));
    assertThat(alternatePlan.path("scope")).isEqualTo(originalPlan.path("scope"));
    assertThat(alternatePlan.path("budget")).isEqualTo(originalPlan.path("budget"));
    Path alternatePlanFile = root.resolve("alternate-origin-v8-refinement-plan-v6.json");
    writeCanonical(alternatePlanFile, alternatePlan);
    Map<String, String> alternateEnvironment = new java.util.HashMap<>(environment);
    alternateEnvironment.remove("P11_CONFIGURED_FAKE_PROTECTED_V18_PATCH_TASK_KEY");
    alternateEnvironment.put(CUMULATIVE_ORIGIN_SIBLING_VARIANT_ENV, "1");
    int beforeStart = requestCount(capture);
    Invocation start =
        invokeFreshJvm(
            fixture.configFile(),
            alternateEnvironment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            alternatePlanFile.toString());
    assertThat(start.exitCode()).as("alternate real v8 origin start: " + start.errors()).isZero();
    assertThat(start.output()).contains("lifecycleState=QUEUED");
    assertThat(requestCount(capture)).isEqualTo(beforeStart);
    String runId = runId(start);
    Invocation execute =
        invokeFreshJvm(
            fixture.configFile(),
            alternateEnvironment,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            runId,
            "--refinement-plan",
            alternatePlanFile.toString());
    assertThat(execute.exitCode()).as("alternate real v8 origin execute: " + execute.errors()).isZero();
    assertThat(execute.output()).contains("lifecycleState=FINISHED");
    assertThat(requestCount(capture))
        .as("the alternate v8 BUILD actually performs its two scripted task reads")
        .isEqualTo(beforeStart + 2);
    ModulePublicationReference checkpoint = catalogCheckpointForRun(fixture.configFile(), runId);
    Object configuration = invokeConfiguredLoad(fixture.configFile());
    Object openedStores = invokeConfiguredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      RunStoreHandle runStore = component(stores, "store", RunStoreHandle.class);
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              runStore, AnalysisRunId.parse(runId));
      PersistedAnalysisRunRequest originalPersisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
              runStore, AnalysisRunId.parse(originalRunId));
      assertThat(persisted.request().selectedSourceBasis())
          .as("both v8 answers use the same saved source basis")
          .isEqualTo(originalPersisted.request().selectedSourceBasis());
    }
    return new AlternateV8Origin(runId, checkpoint);
  }

  private static void assertCurrentAndOriginDriftRejectBeforeProvider(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path capture,
      Map<String, String> environment,
      Path root,
      ObjectNode parentPlan,
      ModulePublicationReference currentV10,
      ModulePublicationReference originV8,
      ObjectNode policyWire)
      throws Exception {
    int providerCalls = requestCount(capture);
    ObjectNode wrongOrigin = policyWire.deepCopy();
    ((ObjectNode) wrongOrigin.at("/targets/0/originalBuildReceipt"))
        .set("priorV8Checkpoint", moduleReferenceWire(currentV10));
    assertStartRejectsBeforeProvider(
        fixture,
        capture,
        environment,
        root.resolve("wrong-origin-policy.json"),
        root.resolve("wrong-origin-plan.json"),
        parentPlan,
        (ObjectNode) moduleReferenceWire(currentV10),
        wrongOrigin,
        "origin-v8-drift");

    assertThat(currentV10).isNotEqualTo(originV8);
    ObjectNode checkpoint = (ObjectNode) moduleReferenceWire(currentV10);
    checkpoint.put("moduleReceiptSha256", "0".repeat(64));
    ObjectNode badPolicy = policyWire.deepCopy();
    assertStartRejectsBeforeProvider(
        fixture,
        capture,
        environment,
        root.resolve("wrong-current-policy.json"),
        root.resolve("wrong-current-plan.json"),
        parentPlan,
        checkpoint,
        badPolicy,
        "current-v10-checkpoint-drift");
    assertThat(requestCount(capture))
        .as("current/origin drift controls fail before another scripted Provider request")
        .isEqualTo(providerCalls);
  }

  private static void assertStartRejectsBeforeProvider(
      OntologyConfiguredEntryTest.ConfigFixture fixture,
      Path capture,
      Map<String, String> environment,
      Path policyFile,
      Path planFile,
      ObjectNode originalPlan,
      ObjectNode currentCheckpoint,
      ObjectNode policy,
      String planId)
      throws Exception {
    byte[] policyBytes = CANONICAL.encodeCanonical(policy).copyToByteArray();
    Files.write(policyFile, policyBytes);
    ObjectNode plan = originalPlan.deepCopy();
    plan.put("schemaVersion", "ontology-refinement-plan-v9");
    plan.put("planId", "protected-v18-" + planId);
    plan.set("baseCatalogCheckpoint", currentCheckpoint);
    for (String field :
        List.of(
            "privateImport",
            "historicalReplay",
            "reviewedSupplement",
            "recordCorrectionPolicy",
            "businessViewRecipe")) {
      plan.putNull(field);
    }
    plan.putArray("tasks");
    plan.putNull("nativeRelationAdoptions");
    plan.putObject("protectedByTargetCorrection")
        .put("path", policyFile.toAbsolutePath().normalize().toString())
        .put("sha256", sha256(policyBytes));
    writeCanonical(planFile, plan);
    int before = requestCount(capture);
    Invocation start =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            planFile.toString());
    assertThat(start.exitCode())
        .as("%s must reject exact current/origin drift before provider dispatch: %s", planId, start.errors())
        .isNotZero();
    assertThat(requestCount(capture)).isEqualTo(before);
  }

  private static ObjectNode openV8Effective(
      ModulePublicationReference checkpoint, Path configFile) throws Exception {
    Object configuration = invokeConfiguredLoad(configFile);
    Object openedStores = invokeConfiguredStores(configuration);
    try (AutoCloseable stores = (AutoCloseable) openedStores) {
      return openRichParent(freshReaderForCheckpoint(stores, configFile), checkpoint)
          .effectiveCatalog()
          .toJson();
    }
  }

  private static ObjectNode readingEvidence(Object opened, String taskKey) throws Exception {
    Method method = opened.getClass().getMethod("readingEvidence", String.class);
    return (ObjectNode) invokeResult(method, opened, taskKey);
  }

  private static void assertD2ForwardDependencyParent(
      JsonNode response,
      ObjectNode effective,
      String taskKey,
      OntologyArtifactReader.OpenedScopedRefinementParent openedParent)
      throws Exception {
    JsonNode slot = response.path("byTarget").path(D1_BUILD_LINK_SLOT);
    JsonNode records = slot.path("records");
    List<JsonNode> forwardObjects = forwardDependencyRawObjectPair(records.path("objects"));
    JsonNode main = forwardObjects.get(0);
    JsonNode detail = forwardObjects.get(1);
    String mainKey = main.path("key").asText();
    String isolatedTaskKey = taskKey + ":" + D1_BUILD_LINK_SLOT;
    ObjectNode mainTrace =
        isolatedReplayEvidence(
            openedParent,
            response,
            effective,
            taskKey,
            D1_BUILD_LINK_SLOT,
            "objects",
            main,
            "UNKNOWN_TYPED_OWNER");
    ObjectNode detailTrace =
        isolatedReplayEvidence(
            openedParent,
            response,
            effective,
            taskKey,
            D1_BUILD_LINK_SLOT,
            "objects",
            detail,
            "DETAIL_LINE_PARENT_UNRESOLVED");
    JsonNode independent = requiredRecordByKey(records.path("objects"), D2_FORWARD_INDEPENDENT_KEY);
    assertThat(textValues(main.path("actions").path(0).path("targets")))
        .contains(mainKey, detail.path("key").asText());
    assertThat(mainTrace.path("namespaceAddress").asText())
        .isNotEqualTo(main.path("key").asText());
    assertThat(mainTrace.at("/isolatedRow/record/key").asText())
        .isEqualTo(mainTrace.path("namespaceAddress").asText());
    assertThat(detailTrace.at("/isolatedRow/record/key").asText())
        .isEqualTo(detail.path("key").asText());
    assertThat(mainTrace.path("namespaceAddress").asText())
        .startsWith("response-local:" + taskKey + ":" + D1_BUILD_LINK_SLOT + ":objects:");
    assertThat(detailTrace.path("namespaceAddress").asText())
        .startsWith("response-local:" + taskKey + ":" + D1_BUILD_LINK_SLOT + ":objects:");
    assertThat(independent.path("kind").asText()).isEqualTo("DOCUMENT");
    assertThat(mainTrace.path("isolatedRow").path("taskKey").asText()).isEqualTo(isolatedTaskKey);
    assertThat(detailTrace.path("isolatedRow").path("taskKey").asText()).isEqualTo(isolatedTaskKey);

    for (String rawKey :
        List.of(D2_FORWARD_INDEPENDENT_KEY, D2_LINK_ENDPOINT_A_KEY, D2_LINK_ENDPOINT_B_KEY)) {
      ObjectNode accepted = effectiveObjectForOrigin(effective, taskKey, D1_BUILD_LINK_SLOT, rawKey);
      assertThat(accepted.path("targetSlot").asText()).isEqualTo(D1_BUILD_LINK_SLOT);
    }
    assertThat(effective.path("relations"))
        .anySatisfy(
            relation ->
                assertThat(relation.path("targetSlot").asText())
                    .isEqualTo("slot-live-v2-link"));
  }

  private static List<JsonNode> forwardDependencyRawObjectPair(JsonNode rawObjects) {
    List<JsonNode> mainCandidates = new ArrayList<>();
    for (JsonNode object : rawObjects) {
      String key = object.path("key").asText();
      List<String> targets = textValues(object.path("actions").path(0).path("targets"));
      if (!key.isBlank() && targets.contains(key) && targets.size() > 1) {
        mainCandidates.add(object);
      }
    }
    assertThat(mainCandidates)
        .as("the actual raw BUILD records identify one self-referencing action owner")
        .hasSize(1);
    JsonNode main = mainCandidates.get(0);
    String mainKey = main.path("key").asText();
    List<JsonNode> detailCandidates = new ArrayList<>();
    for (JsonNode object : rawObjects) {
      if ("DETAIL_LINE".equals(object.path("kind").asText())
          && mainKey.equals(object.path("documentRef").asText())) {
        detailCandidates.add(object);
      }
    }
    assertThat(detailCandidates)
        .as("the actual raw BUILD records identify one forward detail child")
        .hasSize(1);
    return List.of(main, detailCandidates.get(0));
  }

  private static ObjectNode isolatedReplayEvidence(
      OntologyArtifactReader.OpenedScopedRefinementParent openedParent,
      JsonNode response,
      ObjectNode effective,
      String taskKey,
      String targetSlot,
      String category,
      JsonNode rawRecord,
      String expectedReason)
      throws Exception {
    String rawPath = rawRecordPath(response, targetSlot, category, rawRecord);
    Method traceMethod = isolatedReplayEvidenceMethod();
    ObjectNode trace =
        (ObjectNode)
            invokeResult(traceMethod, openedParent, taskKey, targetSlot, category, rawPath);
    assertThat(fieldNames(trace))
        .containsExactlyInAnyOrder(
            "schemaVersion",
            "taskKey",
            "targetSlot",
            "category",
            "recordPath",
            "rawRecordSha256",
            "namespaceAddress",
            "isolatedRecordSha256",
            "isolationReason",
            "isolatedRow");
    assertThat(trace.path("schemaVersion").asText())
        .isEqualTo("ontology-v8-isolated-replay-evidence-v1");
    assertThat(trace.path("taskKey").asText()).isEqualTo(taskKey);
    assertThat(trace.path("targetSlot").asText()).isEqualTo(targetSlot);
    assertThat(trace.path("category").asText()).isEqualTo(category);
    assertThat(trace.path("recordPath").asText()).isEqualTo(rawPath);
    assertThat(trace.path("rawRecordSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(rawRecord).copyToByteArray()));
    assertThat(trace.path("isolationReason").asText()).isEqualTo(expectedReason);
    assertThat(trace.path("namespaceAddress").asText())
        .startsWith("response-local:" + taskKey + ":" + targetSlot + ":" + category + ":");
    JsonNode row = trace.path("isolatedRow");
    assertThat(fieldNames(row))
        .containsExactlyInAnyOrder("taskKey", "kind", "category", "isolationReason", "record");
    assertThat(row.path("taskKey").asText()).isEqualTo(taskKey + ":" + targetSlot);
    assertThat(row.path("category").asText()).isEqualTo(category);
    assertThat(row.path("isolationReason").asText()).isEqualTo(expectedReason);
    assertThat(trace.path("isolatedRecordSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(row.path("record")).copyToByteArray()));

    List<JsonNode> matchingSavedRows = new ArrayList<>();
    for (JsonNode savedRow : effective.path("isolated")) {
      if ((taskKey + ":" + targetSlot).equals(savedRow.path("taskKey").asText())
          && category.equals(savedRow.path("category").asText())
          && expectedReason.equals(savedRow.path("isolationReason").asText())) {
        matchingSavedRows.add(savedRow);
      }
    }
    assertThat(matchingSavedRows)
        .as("the traced projection matches one actual saved isolated row")
        .hasSize(1);
    assertThat(CANONICAL.encodeCanonical(row))
        .isEqualTo(CANONICAL.encodeCanonical(matchingSavedRows.get(0)));

    ObjectNode stableCopy = trace.deepCopy();
    ((ObjectNode) trace.path("isolatedRow").path("record")).put("key", "test-mutated-copy");
    ObjectNode reread =
        (ObjectNode)
            invokeResult(traceMethod, openedParent, taskKey, targetSlot, category, rawPath);
    assertThat(CANONICAL.encodeCanonical(reread)).isEqualTo(CANONICAL.encodeCanonical(stableCopy));
    assertThatThrownBy(
            () ->
                invokeResult(
                    traceMethod,
                    openedParent,
                    taskKey,
                    targetSlot,
                    category,
                    rawPath + "/record/key"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () -> invokeResult(traceMethod, openedParent, taskKey, targetSlot, "relations", rawPath))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                invokeResult(
                    traceMethod,
                    openedParent,
                    taskKey,
                    targetSlot + "-unknown",
                    category,
                    rawPath))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                invokeResult(
                    traceMethod,
                    openedParent,
                    taskKey + "-foreign",
                    targetSlot,
                    category,
                    rawPath))
        .as("isolated replay evidence cannot cross to a different BUILD task")
        .isInstanceOf(IllegalArgumentException.class);
    return stableCopy;
  }

  private static String rawRecordPath(
      JsonNode response, String targetSlot, String category, JsonNode rawRecord) {
    JsonNode rows =
        response.path("byTarget").path(targetSlot).path("records").path(category);
    List<Integer> matchingIndices = new ArrayList<>();
    for (int index = 0; index < rows.size(); index++) {
      if (CANONICAL.encodeCanonical(rows.path(index))
          .equals(CANONICAL.encodeCanonical(rawRecord))) {
        matchingIndices.add(index);
      }
    }
    assertThat(matchingIndices)
        .as("the exact raw member has one original byTarget array position")
        .hasSize(1);
    return "/byTarget/"
        + escapeJsonPointerSegment(targetSlot)
        + "/records/"
        + escapeJsonPointerSegment(category)
        + "/"
        + matchingIndices.get(0);
  }

  private static String escapeJsonPointerSegment(String segment) {
    return segment.replace("~", "~0").replace("/", "~1");
  }

  private static Method isolatedReplayEvidenceMethod() {
    return requiredD1Method(
        OntologyArtifactReader.OpenedScopedRefinementParent.class,
        "isolatedReplayEvidence",
        String.class,
        String.class,
        String.class,
        String.class);
  }

  private static List<String> isolatedEvidenceSummary(JsonNode effective) {
    List<String> summary = new ArrayList<>();
    for (JsonNode row : effective.path("isolated")) {
      summary.add(
          "taskKey="
              + row.path("taskKey").asText()
              + ",category="
              + row.path("category").asText()
              + ",recordKey="
              + row.path("record").path("key").asText()
              + ",reason="
              + row.path("isolationReason").asText());
    }
    return summary;
  }

  private static List<String> responseLocalOriginsSummary(JsonNode effective) {
    List<String> summary = new ArrayList<>();
    for (JsonNode origin : effective.path("metadata").path("responseLocalKeyOrigins")) {
      summary.add(
          "taskKey="
              + origin.path("taskKey").asText()
              + ",category="
              + origin.path("category").asText()
              + ",localKey="
              + origin.path("localKey").asText()
              + ",address="
              + origin.path("address").asText());
    }
    return summary;
  }

  private static JsonNode requiredRecordByKey(JsonNode records, String key) {
    List<JsonNode> matches = new ArrayList<>();
    for (JsonNode record : records) {
      if (key.equals(record.path("key").asText())) matches.add(record);
    }
    assertThat(matches).as("actual response contains exactly one record named %s", key).hasSize(1);
    return matches.get(0);
  }

  private static ObjectNode isolatedProtectedV4PolicyWire(
      String sourceBasisKey,
      String taskKey,
      String recordPath,
      String preimageSha256,
      JsonNode rawRecord,
      ObjectNode isolatedRecord,
      String isolationReason,
      ObjectNode patchTask,
      ObjectNode actualInput,
      ObjectNode sourceMap,
      ModulePublicationReference checkpoint,
      ObjectNode started,
      ObjectNode outcome,
      byte[] rawBytes)
      throws Exception {
    Set<String> editableFields =
        Set.of("businessDirection", "connections", "from", "referenceDirection", "to");
    ObjectNode root =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-record-correction-policy-v4")
            .put("sourceBasisKey", sourceBasisKey);
    ObjectNode target = root.putArray("targets").addObject();
    target
        .put("originalTaskKey", taskKey)
        .put("category", "links")
        .putNull("recordKey")
        .put("recordPath", recordPath)
        .put("originalPreimageSha256", preimageSha256)
        .put(
            "stableIdentity",
            correctionPathIdentity(sourceBasisKey, taskKey, "links", recordPath, preimageSha256));
    ArrayNode lockedFields = target.putArray("lockedFields");
    fieldNames((ObjectNode) rawRecord).stream()
        .filter(field -> !editableFields.contains(field))
        .sorted()
        .forEach(field -> lockedFields.add("/" + field));
    target.putArray("allowedPatchFields")
        .add("businessDirection")
        .add("connections")
        .add("from")
        .add("referenceDirection")
        .add("to");
    target.putArray("editableConnectionIndices").add(0);
    ObjectNode recipe = target.putArray("recipes").addObject();
    recipe.put("round", 1);
    recipe.set("taskTemplate", patchTask.deepCopy());
    recipe.set("actualInput", actualInput.deepCopy());
    recipe.set("sourceMap", sourceMap.deepCopy());
    recipe.putArray("requiredSourceBlocks")
        .addObject()
        .put("sourceRef", patchTask.path("sourceMenu").path(0).path("sourceRef").asText())
        .put("blockRef", patchTask.path("sourceMenu").path(0).path("blockRef").asText());
    recipe.putArray("namedErrors").add("UNKNOWN_TYPED_ENDPOINT");
    target.putArray("historicalAttempts");
    String inputFingerprint = started.path("inputFingerprint").asText();
    ObjectNode receipt = target.putObject("originalBuildReceipt");
    receipt.set("priorV8Checkpoint", moduleReferenceWire(checkpoint));
    receipt
        .put("priorRunId", ((AnalysisStepModuleAddress) checkpoint.address()).runId().toString())
        .put("taskKey", taskKey)
        .put("startedSha256", sha256(CANONICAL.encodeCanonical(started).copyToByteArray()))
        .put("inputFingerprint", inputFingerprint)
        .put("outcomeSha256", sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()))
        .put("rawSha256", sha256(rawBytes))
        .put("targetSlot", D1_BUILD_LINK_SLOT)
        .put("recordPath", recordPath)
        .put("originKind", "ISOLATED_GENERATED")
        .put("isolationReason", isolationReason)
        .put("rawRecordSha256", sha256(CANONICAL.encodeCanonical(rawRecord).copyToByteArray()))
        .put(
            "isolatedRecordSha256",
            sha256(CANONICAL.encodeCanonical(isolatedRecord).copyToByteArray()));
    return root;
  }

  private static String correctionPathIdentity(
      String sourceBasisKey, String taskKey, String category, String recordPath, String preimageSha256) {
    ObjectNode identity =
        JSON.createObjectNode()
            .put("sourceBasisKey", sourceBasisKey)
            .put("originalTaskKey", taskKey)
            .put("category", category)
            .putNull("recordKey")
            .put("recordPath", recordPath)
            .put("originalPreimageSha256", preimageSha256);
    return sha256(CANONICAL.encodeCanonical(identity).copyToByteArray());
  }

  private static ObjectNode effectiveObjectForKey(ObjectNode effective, String key) {
    List<ObjectNode> matches = new ArrayList<>();
    for (JsonNode row : effective.path("objects")) {
      if (key.equals(row.path("key").asText())) matches.add((ObjectNode) row.deepCopy());
    }
    assertThat(matches)
        .as("the actual effective parent has one typed object for endpoint %s", key)
        .hasSize(1);
    return matches.get(0);
  }

  private static ObjectNode effectiveObjectForOrigin(
      ObjectNode effective, String taskKey, String slot, String rawLocalKey) {
    String expectedOriginTaskKey = taskKey + ":" + slot;
    List<String> addresses = new ArrayList<>();
    for (JsonNode origin : effective.path("metadata").path("responseLocalKeyOrigins")) {
      if (expectedOriginTaskKey.equals(origin.path("taskKey").asText())
          && "objects".equals(origin.path("category").asText())
          && rawLocalKey.equals(origin.path("localKey").asText())) {
        addresses.add(origin.path("address").asText());
      }
    }
    assertThat(addresses)
        .as(
            "saved object origin for task+slot=%s and raw local key=%s must be unique",
            expectedOriginTaskKey,
            rawLocalKey)
        .hasSize(1);
    String address = addresses.get(0);
    List<ObjectNode> rows = new ArrayList<>();
    for (JsonNode row : effective.path("objects")) {
      if (address.equals(row.path("key").asText())) rows.add((ObjectNode) row.deepCopy());
    }
    assertThat(rows)
        .as("the authenticated response-local address must identify one effective object")
        .hasSize(1);
    ObjectNode resolved = rows.get(0);
    assertThat(resolved.path("targetSlot").asText()).isEqualTo(slot);
    return resolved;
  }

  private static JsonNode rawArtifactForTask(JsonNode rawArtifacts, String taskKey) {
    for (JsonNode raw : rawArtifacts) {
      if (taskKey.equals(raw.path("taskRef").asText())) return raw;
    }
    return null;
  }

  private static List<String> canonicalRows(JsonNode rows) {
    List<String> canonical = new ArrayList<>();
    for (JsonNode row : rows) canonical.add(canonicalText(row));
    return canonical;
  }

  private static String canonicalText(JsonNode value) {
    return new String(CANONICAL.encodeCanonical(value).copyToByteArray(), StandardCharsets.UTF_8);
  }

  private static JsonNode effectiveRelationByKey(JsonNode relations, String key) {
    assertThat(key).isNotBlank();
    List<JsonNode> matches = new ArrayList<>();
    for (JsonNode relation : relations) {
      if (key.equals(relation.path("key").asText())) matches.add(relation);
    }
    assertThat(matches)
        .as("the policy target's effective relation key resolves exactly once")
        .hasSize(1);
    return matches.get(0);
  }

  private static ObjectNode effectiveObjectForKeyOrNull(ObjectNode effective, String key) {
    for (JsonNode row : effective.path("objects")) {
      if (key.equals(row.path("key").asText())) return (ObjectNode) row.deepCopy();
    }
    return null;
  }

  private static ObjectNode localEntityObjectCandidate(ObjectNode task) {
    List<ObjectNode> matches = new ArrayList<>();
    for (JsonNode candidate : task.path("candidateMenu")) {
      if ("objects".equals(candidate.path("category").asText())
          && candidate.path("sourceFacets").isArray()
          && candidate.path("sourceFacets").size() == 1
          && "entities".equals(
              candidate.path("sourceFacets").path(0).path("category").asText())) {
        matches.add((ObjectNode) candidate);
      }
    }
    assertThat(matches).hasSize(1);
    return matches.get(0);
  }

  private static ObjectNode candidateInMenu(ObjectNode task, String category, String key) {
    List<ObjectNode> matches = new ArrayList<>();
    for (JsonNode candidate : task.path("candidateMenu")) {
      if (category.equals(candidate.path("category").asText())
          && key.equals(candidate.path("key").asText())) {
        matches.add((ObjectNode) candidate);
      }
    }
    assertThat(matches).hasSize(1);
    return matches.get(0);
  }

  private static ObjectNode generatedD1ObjectCandidate(
      ObjectNode effectiveObject, String shortKey, String readingTaskKey) {
    JsonNode targetRef = effectiveObject.path("targetRef");
    assertThat(targetRef.isObject()).isTrue();
    ObjectNode candidate =
        JSON.createObjectNode()
            .put("shortKey", shortKey)
            .put("taskRef", targetRef.path("taskRef").asText())
            .put("category", "objects")
            .put("key", effectiveObject.path("key").asText());
    candidate.set("record", effectiveObject.deepCopy());
    candidate.putArray("sourceFacets").addObject().put("readingTaskKey", readingTaskKey);
    return candidate;
  }

  private static void assertD1PatchRejects(
      Method preparePatch,
      ObjectNode actualInput,
      ObjectNode sourceMap,
      ObjectNode originalTask,
      Object verifiedOriginal,
      java.util.function.Consumer<ArrayNode> mutation) {
    ObjectNode changedTask = originalTask.deepCopy();
    mutation.accept((ArrayNode) changedTask.path("candidateMenu"));
    assertThatThrownBy(
            () ->
                invokeResult(
                    preparePatch,
                    null,
                    actualInput,
                    sourceMap,
                    new OntologyRefinementInput.Task(changedTask),
                    verifiedOriginal))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static void assertD1NormalizationPreservesUntouchedConnection(JsonNode original) {
    assertThat(original).hasSizeGreaterThan(1);
    ArrayNode signedSlots = JSON.createArrayNode().add(0);
    ArrayNode edits = JSON.createArrayNode();
    edits.addObject().put("originalIndex", 0).putNull("replacement");
    try {
      Method normalize =
          requiredD1Method(
              org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial.class,
              "normalizeConnectionEdits",
              ArrayNode.class,
              ArrayNode.class,
              ArrayNode.class);
      ArrayNode normalized =
          (ArrayNode)
              invokeResult(
                  normalize,
                  null,
                  original.deepCopy(),
                  signedSlots,
                  edits);
      assertThat(normalized).hasSize(original.size() - 1);
      assertThat(CANONICAL.encodeCanonical(normalized.get(0)))
          .isEqualTo(CANONICAL.encodeCanonical(original.get(1)));
    } catch (Exception failure) {
      throw new AssertionError("cannot verify signed connection edit preservation", failure);
    }
  }

  private static ArrayNode normalizePatchConnections(
      JsonNode original, JsonNode editableIndices, JsonNode edits) {
    try {
      Method normalize =
          requiredD1Method(
              org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial.class,
              "normalizeConnectionEdits",
              ArrayNode.class,
              ArrayNode.class,
              ArrayNode.class);
      return (ArrayNode)
          invokeResult(
              normalize,
              null,
              ((ArrayNode) original).deepCopy(),
              ((ArrayNode) editableIndices).deepCopy(),
              ((ArrayNode) edits).deepCopy());
    } catch (Exception failure) {
      throw new AssertionError("cannot reconstruct raw PATCH connection slots", failure);
    }
  }

  private static ObjectNode effectiveLinkForOrigin(
      ObjectNode effective, String taskKey, String slot, String rawLocalKey) {
    String expectedOriginTaskKey = taskKey + ":" + slot;
    List<String> addresses = new ArrayList<>();
    for (JsonNode origin :
        effective.path("metadata").path("responseLocalKeyOrigins")) {
      if (expectedOriginTaskKey.equals(origin.path("taskKey").asText())
          && "relations".equals(origin.path("category").asText())
          && rawLocalKey.equals(origin.path("localKey").asText())) {
        addresses.add(origin.path("address").asText());
      }
    }
    assertThat(addresses)
        .as(
            "saved origin for task+slot=%s, category=relations, raw key=%s must be unique",
            expectedOriginTaskKey,
            rawLocalKey)
        .hasSize(1);
    String address = addresses.get(0);
    List<ObjectNode> rows = new ArrayList<>();
    for (JsonNode row : effective.path("relations")) {
      if (address.equals(row.path("key").asText())) {
        rows.add((ObjectNode) row.deepCopy());
      }
    }
    assertThat(rows)
        .as("the uniquely authenticated response-local address must identify one effective row")
        .hasSize(1);
    ObjectNode resolved = rows.get(0);
    assertThat(resolved.path("targetSlot").asText()).isEqualTo(slot);
    return resolved;
  }

  private static void assertProtectedCanonicalSourceEndpointTypedValidation(
      OntologyRefinementInput parentInput,
      ObjectNode effectiveCatalog,
      ObjectNode readingResult,
      ObjectNode targetRelation,
      ObjectNode signedCanonicalObject)
      throws Exception {
    String canonicalKey = signedCanonicalObject.path("key").asText();
    ObjectNode actualBuildInput =
        (ObjectNode)
            JSON.readTree(
                Base64.getDecoder().decode(readingResult.at("/request/inputBase64").asText()));
    List<JsonNode> signedRows = new ArrayList<>();
    for (JsonNode candidate : actualBuildInput.path("candidates")) {
      if (canonicalKey.equals(candidate.path("key").asText())) {
        signedRows.add(candidate);
      }
    }
    assertThat(signedRows)
        .as("the endpoint comes from the actual saved BUILD candidate menu")
        .hasSize(1);
    assertThat(signedRows.get(0).path("category").asText()).isEqualTo("objects");
    assertThat(effectiveObjectForKeyOrNull(effectiveCatalog, canonicalKey))
        .as("the signed canonical candidate is not yet materialized in effective.objects")
        .isNull();

    ArrayNode recordedNamespace = JSON.createArrayNode();
    String expectedOriginTaskKey =
        readingResult.path("taskKey").asText() + ":" + targetRelation.path("targetSlot").asText();
    assertThat(targetRelation.path("targetSlot").asText()).isEqualTo(D1_BUILD_LINK_SLOT);
    for (JsonNode origin : effectiveCatalog.path("metadata").path("responseLocalKeyOrigins")) {
      if (!expectedOriginTaskKey.equals(origin.path("taskKey").asText())) continue;
      ObjectNode entry = recordedNamespace.addObject();
      entry.put("localKey", origin.path("localKey").asText());
      entry.put("category", origin.path("category").asText());
      entry.put("address", origin.path("address").asText());
    }
    assertThat(recordedNamespace)
        .as("the namespace is limited to this saved BUILD task and target slot")
        .isNotEmpty();
    Method validator =
        requiredD1Method(
            OntologyRefinementOverlay.class,
            "validateRecordedProjectedMembers",
            OntologyRefinementInput.class,
            ObjectNode.class,
            List.class,
            ObjectNode.class,
            ObjectNode.class,
            ArrayNode.class);
    ObjectNode proposed = (ObjectNode) targetRelation.deepCopy();
    proposed.put("from", canonicalKey);
    String materializedToKey = proposed.path("to").asText();
    assertThat(materializedToKey).isNotBlank();
    assertThat(effectiveObjectForKeyOrNull(effectiveCatalog, materializedToKey))
        .as("the other endpoint is already materialized in this effective catalog")
        .isNotNull();
    proposed.putArray("connections");

    // This checks the typed gate using actual saved evidence. It does not issue verification
    // authority or claim that a PATCH was published.
    assertThat(
            invokeResult(
                validator,
                null,
                parentInput,
                effectiveCatalog,
                List.of(),
                proposed,
                readingResult,
                recordedNamespace))
        .as("an issued canonical source endpoint is valid before materialization")
        .isNull();

    ObjectNode unissued = (ObjectNode) proposed.deepCopy();
    unissued.put("from", "canonical-object-not-issued-by-this-build");
    assertThatThrownBy(
            () ->
                invokeResult(
                    validator,
                    null,
                    parentInput,
                    effectiveCatalog,
                    List.of(),
                    unissued,
                    readingResult,
                    recordedNamespace))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("UNKNOWN_TYPED_ENDPOINT");

    ObjectNode wrongCategoryInput = (ObjectNode) actualBuildInput.deepCopy();
    int changed = 0;
    for (JsonNode candidateNode : wrongCategoryInput.path("candidates")) {
      if (candidateNode instanceof ObjectNode candidate
          && canonicalKey.equals(candidate.path("key").asText())) {
        candidate.put("category", "links");
        changed++;
      }
    }
    assertThat(changed).isEqualTo(1);
    ObjectNode wrongCategoryReading = (ObjectNode) readingResult.deepCopy();
    ObjectNode request = (ObjectNode) wrongCategoryReading.path("request");
    request.put(
        "inputBase64",
        Base64.getEncoder()
            .encodeToString(CANONICAL.encodeCanonical(wrongCategoryInput).copyToByteArray()));
    assertThatThrownBy(
            ()
                ->
                    invokeResult(
                        validator,
                        null,
                        parentInput,
                        effectiveCatalog,
                        List.of(),
                        proposed,
                        wrongCategoryReading,
                        recordedNamespace))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("UNKNOWN_TYPED_ENDPOINT");
  }

  private static ObjectNode protectedV4PolicyWire(
      String sourceBasisKey,
      String taskKey,
      String effectiveKey,
      String preimageSha256,
      ObjectNode effectiveRow,
      ObjectNode patchTask,
      ObjectNode actualInput,
      ObjectNode sourceMap,
      ModulePublicationReference checkpoint,
      ObjectNode started,
      ObjectNode outcome,
      byte[] rawBytes,
      String recordPath)
      throws Exception {
    AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) checkpoint.address();
    ObjectNode root =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-record-correction-policy-v4")
            .put("sourceBasisKey", sourceBasisKey);
    ObjectNode target = root.putArray("targets").addObject();
    target.put("originalTaskKey", taskKey);
    target.put("category", "links");
    target.put("recordKey", effectiveKey);
    target.putNull("recordPath");
    target.put("originalPreimageSha256", preimageSha256);
    target.put("stableIdentity", correctionIdentity(sourceBasisKey, taskKey, "links", effectiveKey, preimageSha256));
    ArrayNode lockedFields = target.putArray("lockedFields");
    Set<String> editableFields =
        Set.of("businessDirection", "connections", "from", "referenceDirection", "to");
    fieldNames(effectiveRow).stream()
        .filter(field -> !editableFields.contains(field))
        .sorted()
        .forEach(field -> lockedFields.add("/" + field));
    target.putArray("allowedPatchFields")
        .add("businessDirection")
        .add("connections")
        .add("from")
        .add("referenceDirection")
        .add("to");
    target.putArray("editableConnectionIndices").add(0);
    ArrayNode recipes = target.putArray("recipes");
    ObjectNode recipe = recipes.addObject().put("round", 1);
    recipe.set("taskTemplate", patchTask.deepCopy());
    recipe.set("actualInput", actualInput.deepCopy());
    recipe.set("sourceMap", sourceMap.deepCopy());
    recipe.putArray("requiredSourceBlocks")
        .addObject()
        .put("sourceRef", patchTask.path("sourceMenu").path(0).path("sourceRef").asText())
        .put("blockRef", patchTask.path("sourceMenu").path(0).path("blockRef").asText());
    recipe.putArray("namedErrors").add("SOURCE_QUOTE_NOT_CONTIGUOUS");
    target.putArray("historicalAttempts");

    byte[] startedBytes = CANONICAL.encodeCanonical(started).copyToByteArray();
    byte[] outcomeBytes = CANONICAL.encodeCanonical(outcome).copyToByteArray();
    String inputFingerprint = started.path("inputFingerprint").asText();
    assertThat(inputFingerprint).matches("[0-9a-f]{64}");
    assertThat(started.path("taskKey").asText()).isEqualTo(taskKey);
    assertThat(outcome.path("taskKey").asText()).isEqualTo(taskKey);
    assertThat(outcome.path("metadata").path("inputFingerprint").asText())
        .as("the captured outcome repeats the actual started fingerprint in private metadata")
        .isEqualTo(inputFingerprint);
    target
        .putObject("originalBuildReceipt")
        .set("priorV8Checkpoint", moduleReferenceWire(checkpoint));
    ObjectNode receipt = (ObjectNode) target.path("originalBuildReceipt");
    receipt
        .put("priorRunId", address.runId().toString())
        .put("taskKey", taskKey)
        .put("startedSha256", sha256(startedBytes))
        .put("inputFingerprint", inputFingerprint)
        .put("outcomeSha256", sha256(outcomeBytes))
        .put("rawSha256", sha256(rawBytes))
        .put("targetSlot", D1_BUILD_LINK_SLOT)
        .put("recordPath", recordPath)
        .put("originKind", "EFFECTIVE_GENERATED")
        .put("effectiveKey", effectiveKey)
        .put("beforeSha256", preimageSha256);
    return root;
  }

  private static String correctionIdentity(
      String sourceBasisKey,
      String taskKey,
      String category,
      String effectiveKey,
      String preimageSha256) {
    ObjectNode seed =
        JSON.createObjectNode()
            .put("sourceBasisKey", sourceBasisKey)
            .put("originalTaskKey", taskKey)
            .put("category", category)
            .put("recordKey", effectiveKey)
            .putNull("recordPath")
            .put("originalPreimageSha256", preimageSha256);
    return sha256(CANONICAL.encodeCanonical(seed).copyToByteArray());
  }

  private static OntologyRecordCorrectionPolicy reopenProtectedV4(ObjectNode wire) throws Exception {
    Method method =
        requiredD1Method(
            OntologyRecordCorrectionPolicy.class, "reopenProtectedV4", ObjectNode.class);
    return (OntologyRecordCorrectionPolicy) invokeResult(method, null, wire);
  }

  private static void assertProtectedV4OriginalRejects(
      Object openedParent,
      ObjectNode originalWire,
      PrivateModelJobResultStore privateJobs,
      java.util.function.Consumer<ObjectNode> mutation)
      throws Exception {
    ObjectNode changed = originalWire.deepCopy();
    mutation.accept(changed);
    boolean rejected = false;
    try {
      OntologyRecordCorrectionPolicy changedPolicy = reopenProtectedV4(changed);
      Method verifier =
          requiredD1Method(
              org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.class,
              "verifyByTargetOriginal",
              OntologyArtifactReader.OpenedScopedRefinementParent.class,
              OntologyRecordCorrectionPolicy.class,
              PrivateModelJobResultStore.class);
      invokeResult(verifier, null, openedParent, changedPolicy, privateJobs);
    } catch (IllegalArgumentException | AssertionError invalidProtectedTarget) {
      rejected = true;
    }
    assertThat(rejected).isTrue();
  }

  private static Method requiredD1Method(
      Class<?> owner, String name, Class<?>... parameterTypes) {
    try {
      Method method = owner.getDeclaredMethod(name, parameterTypes);
      method.setAccessible(true);
      return method;
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missingAPI: " + owner.getName() + "." + name + java.util.Arrays.toString(parameterTypes),
          missing);
    }
  }

  private static ObjectNode findOutcomeRow(JsonNode rows, String taskRef) {
    for (JsonNode row : rows) {
      if (taskRef.equals(row.path("outcome").path("taskRef").asText())) {
        return (ObjectNode) row.deepCopy();
      }
    }
    throw new AssertionError("missing published use outcome for " + taskRef);
  }

  private static JsonNode relationByKey(JsonNode rows, String key) {
    for (JsonNode row : rows) {
      if (key.equals(row.path("key").asText())) return row;
    }
    return null;
  }

  private static ObjectNode parentInputWithFrozenPlanBudget(
      OntologyRefinementInput baseInput, ObjectNode frozenPlan) {
    JsonNode planBudget = frozenPlan.path("budget");
    assertThat(frozenPlan.path("planId").asText()).isNotBlank();
    assertThat(planBudget.path("maxStarts").asInt()).isPositive();
    assertThat(planBudget.path("maxConcurrency").asInt()).isPositive();
    ObjectNode expected = baseInput.toJson();
    ObjectNode expectedBudget = (ObjectNode) expected.path("budget");
    expectedBudget.put("planId", frozenPlan.path("planId").asText());
    expectedBudget.put("maxStarts", planBudget.path("maxStarts").asInt());
    expectedBudget.put("maxConcurrency", planBudget.path("maxConcurrency").asInt());
    expectedBudget.put("usedStarts", 0);
    return expected;
  }

  private static JsonNode sourceFacet(JsonNode candidate, String taskRef) {
    for (JsonNode facet : candidate.path("sourceFacets")) {
      if (taskRef.equals(facet.path("taskRef").asText())) return facet;
    }
    throw new AssertionError("candidate has no source facet for " + taskRef);
  }

  private static OntologyProfile regressionProfile() {
    return new OntologyProfile(
        new java.util.LinkedHashSet<>(List.of("alpha", "zeta")),
        false,
        new java.util.LinkedHashSet<>(List.of("alpha", "zeta")),
        1,
        20,
        10,
        20,
        2_000_000,
        2_000_000,
        new java.util.LinkedHashSet<>(List.of("alpha", "zeta")));
  }

  private static void installV2AwareTransport(
      OntologyConfiguredEntryTest.ConfigFixture fixture, Path capture) throws IOException {
    String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    String classPath =
        System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
    String responder = FakeCodex.class.getName();
    String script =
        "#!/bin/sh\n"
            + "capture=" + shellQuote(capture.toString()) + "\n"
            + "java=" + shellQuote(java) + "\n"
            + "classPath=" + shellQuote(classPath) + "\n"
            + "responder=" + shellQuote(responder) + "\n"
            + "if [ \"$1\" = \"login\" ] && [ \"$2\" = \"status\" ]; then\n"
            + "  printf '%s' logged-in > \"$capture/login-status\"\n"
            + "  printf '%s\\n' 'Logged in using ChatGPT'\n"
            + "  exit 0\n"
            + "fi\n"
            + "previous=0; if [ -f \"$capture/sequence\" ]; then read previous < \"$capture/sequence\"; fi\n"
            + "next=$((previous + 1)); printf '%s' \"$next\" > \"$capture/sequence\"\n"
            + ": > \"$capture/exec-$next.args\"; for arg in \"$@\"; do printf '%s\\n' \"$arg\" >> \"$capture/exec-$next.args\"; done\n"
            + "[ \"$1\" = \"--no-daemon\" ] && [ \"$2\" = \"--ask-for-approval\" ] && [ \"$3\" = \"never\" ] || exit 41\n"
            + "while [ \"$#\" -gt 0 ] && [ \"$1\" != \"exec\" ]; do shift; done; [ \"$1\" = \"exec\" ] || exit 41; shift\n"
            + "schema=''; output=''; while [ \"$#\" -gt 0 ]; do case \"$1\" in --output-schema) schema=\"$2\"; shift 2;; --output-last-message) output=\"$2\"; shift 2;; *) shift;; esac; done\n"
            + "[ -n \"$schema\" ] && [ -n \"$output\" ] || exit 42\n"
            + "printf '%s' started > \"$0.started\"\n"
            + "cat > \"$capture/exec-$next.prompt\"; cp \"$schema\" \"$capture/exec-$next.schema\"\n"
            + "\"$java\" -cp \"$classPath\" \"$responder\" \"$schema\" \"$output\" \"$capture/exec-$next.prompt\" 2>\"$capture/exec-$next.responder.stderr\" || exit $?\n"
            + "cp \"$output\" \"$capture/exec-$next.response\"\n";
    Files.writeString(fixture.providerExecutable(), script, StandardCharsets.UTF_8);
    if (!fixture.providerExecutable().toFile().setExecutable(true, true)) {
      throw new IOException("v2-aware configured transport could not be enabled");
    }
  }

  public static final class FakeCodex {
    private static final String INPUT_MARKER = "结构化输入：\n";
    private static final String SCHEMA_MARKER = "\n\n只返回与提供 JSON Schema";

    private FakeCodex() {}

    public static void main(String[] arguments) throws Exception {
      JsonNode schema = JSON.readTree(Files.readAllBytes(Path.of(arguments[0])));
      String declaredVersion = schema.at("/properties/schemaVersion/const").asText();
      if (!RESPONSE_VERSION.equals(declaredVersion)) {
        org.sourceanalysis.app.analysis.interpretation.ontology.ConfiguredCliFakeCodex.main(
            arguments);
        return;
      }
      String prompt = Files.readString(Path.of(arguments[2]), StandardCharsets.UTF_8);
      JsonNode input = structuredInput(prompt);
      String taskKey = schema.at("/properties/taskKey/const").asText();
      String sourceKey = input.at("/sourceUses/0/blocks/0/sourceKey").asText();
      String sourceText = input.at("/sourceBodies/0/text").asText();
      if (taskKey.isBlank() || sourceKey.isBlank() || sourceText.isBlank()) {
        throw new IllegalArgumentException("v2 fake request is missing its frozen slot/source");
      }
      String quote = sourceText.substring(0, Math.min(40, sourceText.length()));
      boolean isolateD2Target =
          D1_BUILD_TASK_KEY.equals(taskKey)
              && "1".equals(System.getenv(D2_ISOLATED_LINK_ENV));
      ObjectNode response = JSON.createObjectNode();
      response.put("schemaVersion", RESPONSE_VERSION);
      response.put("taskKey", taskKey);
      ObjectNode byTarget = response.putObject("byTarget");
      JsonNode slotProperties = schema.at("/properties/byTarget/properties");
      var slots = slotProperties.fieldNames();
      while (slots.hasNext()) {
        String slotKey = slots.next();
        JsonNode requestedKinds = input.path("targetSlots").path(slotKey).path("requestedKinds");
        if (!requestedKinds.isArray() || requestedKinds.isEmpty()) {
          throw new IllegalArgumentException("v2 fake slot has no requested record kind: " + slotKey);
        }
        ObjectNode target = byTarget.putObject(slotKey);
        target.put("status", "PROPOSED");
        ObjectNode records = target.putObject("records");
        if (textValues(requestedKinds).contains("objects")) {
          addD1ObjectRecord(
              records,
              "live-v2-proposed-object-" + taskKey,
              sourceKey,
              quote);
        }
        if (textValues(requestedKinds).contains("links")) {
          if (!textValues(requestedKinds).contains("objects")
              || records.path("objects").size() != 1) {
            throw new IllegalArgumentException(
                "D1 link fixture requires two typed object endpoints in the same BUILD response");
          }
          String from = "live-v2-proposed-object-" + taskKey;
          String to = from + "-endpoint-b";
          addD1ObjectRecord(records, to, sourceKey, quote);
          ObjectNode link = records.putArray("links").addObject();
          link.put("key", "live-v2-proposed-link-" + taskKey);
          link.put("name", "Registered source relation");
          link.put("meaning", "A scripted relation over two same-response object records.");
          if (!D1_BUILD_TASK_KEY.equals(taskKey)
              && "1".equals(System.getenv(CUMULATIVE_ORIGIN_SIBLING_VARIANT_ENV))) {
            link.put("meaning", "Alternate neutral sibling meaning for origin binding control.");
          }
          link.put("from", from);
          link.put("to", to);
          link.putArray("fields");
          link.putArray("conditions");
          link.putArray("actions");
          link.putArray("results");
          link.putArray("owners");
          link.putArray("support").addObject().put("sourceKey", sourceKey).put("quote", quote);
          link.putObject("referenceDirection").put("fromRef", from).put("toRef", to);
          link.putNull("businessDirection");
          ArrayNode connections = link.putArray("connections");
          ObjectNode connection = connections.addObject();
          connection.put("holderRef", from);
          connection.put("holderField", "neutral-holder-field");
          connection.put("targetRef", to);
          connection.put("targetIdentityField", "neutral-target-identity");
          connection.putArray("support").addObject().put("sourceKey", sourceKey).put("quote", quote);
          ObjectNode siblingConnection = connections.addObject();
          siblingConnection.put("holderRef", to);
          siblingConnection.put("holderField", "neutral-reverse-holder-field");
          siblingConnection.put("targetRef", from);
          siblingConnection.put("targetIdentityField", "neutral-reverse-target-identity");
          siblingConnection
              .putArray("support")
              .addObject()
              .put("sourceKey", sourceKey)
              .put("quote", quote);
          if (isolateD2Target) {
            link.put("to", D2_UNKNOWN_ENDPOINT_KEY);
            ((ObjectNode) link.path("referenceDirection")).put("toRef", D2_UNKNOWN_ENDPOINT_KEY);
            connection.put("targetRef", D2_UNKNOWN_ENDPOINT_KEY);
            if (!"1".equals(System.getenv(D2_FORWARD_DEPENDENCY_ENV))) {
              installD2IsolatedLinkEndpoints(records, link, sourceKey, quote);
            }
          }
          if (isolateD2Target
              && "1".equals(System.getenv(D2_FORWARD_DEPENDENCY_ENV))) {
            installD2ForwardDependencyRecords(records, link, sourceKey, quote);
          }
        }
      }
      response.putArray("readRequests");
      response.putArray("issues");
      Files.write(Path.of(arguments[1]), CANONICAL.encodeCanonical(response).copyToByteArray());
    }

    private static void addD1ObjectRecord(
        ObjectNode records, String key, String sourceKey, String quote) {
      ObjectNode object = records.withArray("objects").addObject();
      object.put("key", key);
      object.put("name", "Registered source object");
      object.put("meaning", "A deterministic object proposal grounded in the selected source.");
      ObjectNode identity = object.putObject("identity");
      identity.put("name", "Registered source object");
      identity.put("meaning", "A deterministic object proposal grounded in the selected source.");
      identity.putArray("support");
      object.putArray("properties");
      object.putArray("relationships");
      object.putArray("owners");
      object.putArray("conditions");
      object.putArray("actions");
      object.putArray("results");
      object.putArray("support").addObject().put("sourceKey", sourceKey).put("quote", quote);
      object.put("kind", "DOCUMENT");
      object.putNull("documentRef");
    }

    private static void installD2ForwardDependencyRecords(
        ObjectNode records, ObjectNode link, String sourceKey, String quote) {
      ArrayNode objects = records.putArray("objects");
      addD1ObjectRecord(records, D2_FORWARD_MAIN_KEY, sourceKey, quote);
      objects = records.withArray("objects");
      ObjectNode main = (ObjectNode) objects.get(0);
      main.put("name", "D2 forward main A");
      main.with("identity").put("name", "D2 forward main A");
      ObjectNode action = main.putArray("actions").addObject();
      action
          .put("key", "d2-action-a")
          .put("name", "Neutral self and forward action")
          .put("meaning", "A neutral action declares self and same-slot forward targets.");
      action.putArray("owners");
      action.putArray("targets").add(D2_FORWARD_MAIN_KEY).add(D2_FORWARD_DETAIL_KEY);
      action.putArray("conditions");
      action.putArray("results");
      action.putArray("support").addObject().put("sourceKey", sourceKey).put("quote", quote);

      addD1ObjectRecord(records, D2_FORWARD_DETAIL_KEY, sourceKey, quote);
      ObjectNode detail = (ObjectNode) records.path("objects").get(1);
      detail
          .put("name", "D2 forward detail B")
          .put("kind", "DETAIL_LINE")
          .put("documentRef", D2_FORWARD_MAIN_KEY);
      detail.with("identity").put("name", "D2 forward detail B");

      addD1ObjectRecord(records, D2_FORWARD_INDEPENDENT_KEY, sourceKey, quote);
      ((ObjectNode) records.path("objects").get(2))
          .put("name", "D2 independent object C");
      ((ObjectNode) records.path("objects").get(2)).with("identity").put("name", "D2 independent object C");

      addD1ObjectRecord(records, D2_LINK_ENDPOINT_A_KEY, sourceKey, quote);
      ((ObjectNode) records.path("objects").get(3)).put("name", "D2 valid link endpoint A");
      ((ObjectNode) records.path("objects").get(3)).with("identity").put("name", "D2 valid link endpoint A");
      addD1ObjectRecord(records, D2_LINK_ENDPOINT_B_KEY, sourceKey, quote);
      ((ObjectNode) records.path("objects").get(4)).put("name", "D2 valid link endpoint B");
      ((ObjectNode) records.path("objects").get(4)).with("identity").put("name", "D2 valid link endpoint B");

      ArrayNode connections = (ArrayNode) link.path("connections");
      boolean protectedClosure =
          "1".equals(System.getenv("P11_CONFIGURED_FAKE_BUILD_PROTECTED_ISOLATED_CLOSURE"));
      String from = protectedClosure ? D2_FORWARD_MAIN_KEY : D2_LINK_ENDPOINT_A_KEY;
      link.put("from", from);
      ((ObjectNode) link.path("referenceDirection")).put("fromRef", from);
      ((ObjectNode) connections.get(0)).put("holderRef", from);
      ((ObjectNode) connections.get(1))
          .put("holderRef", D2_LINK_ENDPOINT_B_KEY)
          .put("targetRef", from);
    }

    private static void installD2IsolatedLinkEndpoints(
        ObjectNode records, ObjectNode link, String sourceKey, String quote) {
      ArrayNode objects = records.withArray("objects");
      if (objects.size() != 2) {
        throw new IllegalArgumentException("D2 isolated-link fixture requires two real endpoints");
      }
      ((ObjectNode) objects.get(0)).put("key", D2_LINK_ENDPOINT_A_KEY);
      ((ObjectNode) objects.get(1)).put("key", D2_LINK_ENDPOINT_B_KEY);
      link.put("from", D2_LINK_ENDPOINT_A_KEY);
      link.put("to", D2_UNKNOWN_ENDPOINT_KEY);
      ((ObjectNode) link.path("referenceDirection"))
          .put("fromRef", D2_LINK_ENDPOINT_A_KEY)
          .put("toRef", D2_UNKNOWN_ENDPOINT_KEY);
      ArrayNode connections = (ArrayNode) link.path("connections");
      ((ObjectNode) connections.get(0))
          .put("holderRef", D2_LINK_ENDPOINT_A_KEY)
          .put("targetRef", D2_UNKNOWN_ENDPOINT_KEY);
      ((ObjectNode) connections.get(1))
          .put("holderRef", D2_LINK_ENDPOINT_B_KEY)
          .put("targetRef", D2_LINK_ENDPOINT_A_KEY);
    }
  }

  private static JsonNode jsonlDocument(ReopenedModulePublication publication, String fileName)
      throws IOException {
    VerifiedCanonicalPayload payload =
        publication.payloads().stream()
            .filter(value -> fileName.equals(value.descriptor().fileName()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("missing publication file: " + fileName));
    ArrayNode rows = JSON.createArrayNode();
    for (String line :
        new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8)
            .lines()
            .toList()) {
      if (!line.isBlank()) rows.add(JSON.readTree(line));
    }
    return JSON.createObjectNode().set("rows", rows);
  }

  private static JsonNode moduleReferenceWire(ModulePublicationReference reference)
      throws Exception {
    Method method =
        Class.forName(USE_RUNTIME_TEST)
            .getDeclaredMethod("moduleReferenceJson", ModulePublicationReference.class);
    return (JsonNode) invokeResult(method, null, reference);
  }

  private static void invokeUseRuntimeHelper(
      String methodName, Class<?>[] parameterTypes, Object... arguments) throws Exception {
    Method method = Class.forName(USE_RUNTIME_TEST).getDeclaredMethod(methodName, parameterTypes);
    invoke(method, null, arguments);
  }

  private static void invoke(Method method, Object target, Object... arguments) throws Exception {
    method.setAccessible(true);
    try {
      method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static AutoCloseable configuredStores(Path configFile) throws Exception {
    Class<?> configurationType = Class.forName(RUNTIME_CLASS + "$Configuration");
    Object configuration =
        invokeResult(configurationType.getDeclaredMethod("load", Path.class), null, configFile);
    Class<?> storesType = Class.forName(RUNTIME_CLASS + "$OpenedStores");
    return (AutoCloseable)
        invokeResult(storesType.getDeclaredMethod("open", configurationType), null, configuration);
  }

  private static Object invokeResult(Method method, Object target, Object... arguments)
      throws Exception {
    method.setAccessible(true);
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static <T> T component(Object record, String name, Class<T> type) throws Exception {
    return type.cast(invokeResult(record.getClass().getDeclaredMethod(name), record));
  }

  private static OntologyArtifactReader freshReader(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      PreparedVerifiedSourceTextReader sourceTextReader)
      throws Exception {
    Constructor<OntologyArtifactReader> constructor =
        OntologyArtifactReader.class.getDeclaredConstructor(
            CanonicalModuleArtifactStore.class,
            CanonicalAnalysisStepArtifactStore.class,
            CanonicalModuleArtifactStore.class,
            PreparedVerifiedSourceTextReader.class);
    constructor.setAccessible(true);
    try {
      return constructor.newInstance(modules, evidenceSteps, modules, sourceTextReader);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static void assertScopedParentReusesValidatedV8Chain(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      CanonicalModuleArtifactStore sourceModules,
      CanonicalAnalysisStepArtifactStore sourceSteps,
      PreparedSourceArchive archive,
      ModulePublicationReference checkpoint,
      OntologyRefinementInput refinementBase,
      ObjectNode frozenPlan,
      ObjectNode expectedReadingEvidence)
      throws Exception {
    CountingParentReader publicRead =
        countingParentReader(modules, evidenceSteps, sourceModules, sourceSteps, archive);
    ObjectNode normalEffective = publicRead.reader().reopenScopedRefined(checkpoint).toJson();
    Map<Object, Integer> normalPublicationReads = Map.copyOf(publicRead.publicationReads());
    Map<Object, Integer> normalSourceReads = Map.copyOf(publicRead.sourceReads());
    ModulePublicationReference exactBase =
        OntologyPublicationSupport.metadataModuleReference(
            (ObjectNode) normalEffective.path("baseCheckpoint").path("catalogCheckpoint"));
    int normalBaseReads = normalPublicationReads.getOrDefault(exactBase, 0);
    assertThat(normalBaseReads)
        .as("the public scoped v8 read validates its exact frozen base checkpoint")
        .isPositive();

    CountingParentReader pairedRead =
        countingParentReader(modules, evidenceSteps, sourceModules, sourceSteps, archive);
    Object opened =
        invokeResult(
            OntologyArtifactReader.class.getMethod(
                "openScopedRefinementParent", ModulePublicationReference.class),
            pairedRead.reader(),
            checkpoint);
    Object input = invokeResult(opened.getClass().getMethod("input"), opened);
    ObjectNode inputWire =
        (ObjectNode) invokeResult(input.getClass().getMethod("toJson"), input);
    Object effective = invokeResult(opened.getClass().getMethod("effectiveCatalog"), opened);
    ObjectNode pairedEffective =
        (ObjectNode) invokeResult(effective.getClass().getMethod("toJson"), effective);
    JsonNode pairedEvidence =
        (JsonNode)
            invokeResult(
                opened.getClass().getMethod("readingEvidence", String.class),
                opened,
                expectedReadingEvidence.path("taskKey").asText());
    String isolatedRecordPath =
        "/byTarget/" + D1_BUILD_LINK_SLOT + "/records/links/0";
    JsonNode originalRawLink =
        expectedReadingEvidence.at(
            "/readingResult/response/byTarget/"
                + D1_BUILD_LINK_SLOT
                + "/records/links/0");
    JsonNode isolatedTrace =
        (JsonNode)
            invokeResult(
                opened
                    .getClass()
                    .getMethod(
                        "isolatedReplayEvidence",
                        String.class,
                        String.class,
                        String.class,
                        String.class),
                opened,
                expectedReadingEvidence.path("taskKey").asText(),
                D1_BUILD_LINK_SLOT,
                "relations",
                isolatedRecordPath);
    assertThat(isolatedTrace.path("schemaVersion").asText())
        .isEqualTo("ontology-v8-isolated-replay-evidence-v1");
    assertThat(isolatedTrace.path("rawRecordSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(originalRawLink).copyToByteArray()));
    assertThat(isolatedTrace.path("isolatedRow").isObject()).isTrue();
    assertThat(CANONICAL.encodeCanonical(pairedEvidence))
        .isEqualTo(CANONICAL.encodeCanonical(expectedReadingEvidence));
    assertThat(CANONICAL.encodeCanonical(pairedEffective))
        .isEqualTo(CANONICAL.encodeCanonical(normalEffective));
    assertThat(CANONICAL.encodeCanonical(inputWire))
        .isEqualTo(
            CANONICAL.encodeCanonical(parentInputWithFrozenPlanBudget(refinementBase, frozenPlan)));

    Map<Object, Integer> pairedPublicationReads = Map.copyOf(pairedRead.publicationReads());
    Map<Object, Integer> pairedSourceReads = Map.copyOf(pairedRead.sourceReads());
    assertThat(pairedPublicationReads.getOrDefault(exactBase, 0))
        .as("opening the v8 parent reuses the already validated base-chain result")
        .isEqualTo(normalBaseReads);
    assertThat(pairedPublicationReads)
        .as("compare exact module-publication reopen counts for this base chain")
        .isEqualTo(normalPublicationReads);
    assertThat(pairedSourceReads)
        .as("compare source preparation and archive-publication read counts for the same chain")
        .isEqualTo(normalSourceReads);

    CountingParentReader freshPublicRead =
        countingParentReader(modules, evidenceSteps, sourceModules, sourceSteps, archive);
    assertThat(CANONICAL.encodeCanonical(freshPublicRead.reader().reopenScopedRefined(checkpoint).toJson()))
        .isEqualTo(CANONICAL.encodeCanonical(normalEffective));
    assertThat(freshPublicRead.publicationReads()).isEqualTo(normalPublicationReads);
    assertThat(freshPublicRead.sourceReads()).isEqualTo(normalSourceReads);

    CountingParentReader freshPairedRead =
        countingParentReader(modules, evidenceSteps, sourceModules, sourceSteps, archive);
    Object freshOpened =
        invokeResult(
            OntologyArtifactReader.class.getMethod(
                "openScopedRefinementParent", ModulePublicationReference.class),
            freshPairedRead.reader(),
            checkpoint);
    Object freshEffective = invokeResult(freshOpened.getClass().getMethod("effectiveCatalog"), freshOpened);
    assertThat(
            CANONICAL.encodeCanonical(
                (JsonNode)
                    invokeResult(freshEffective.getClass().getMethod("toJson"), freshEffective)))
        .isEqualTo(CANONICAL.encodeCanonical(normalEffective));
    Object freshInput = invokeResult(freshOpened.getClass().getMethod("input"), freshOpened);
    assertThat(
            CANONICAL.encodeCanonical(
                (JsonNode) invokeResult(freshInput.getClass().getMethod("toJson"), freshInput)))
        .isEqualTo(CANONICAL.encodeCanonical(inputWire));
    JsonNode freshEvidence =
        (JsonNode)
            invokeResult(
                freshOpened.getClass().getMethod("readingEvidence", String.class),
                freshOpened,
                expectedReadingEvidence.path("taskKey").asText());
    JsonNode freshTrace =
        (JsonNode)
            invokeResult(
                freshOpened
                    .getClass()
                    .getMethod(
                        "isolatedReplayEvidence",
                        String.class,
                        String.class,
                        String.class,
                        String.class),
                freshOpened,
                expectedReadingEvidence.path("taskKey").asText(),
                D1_BUILD_LINK_SLOT,
                "relations",
                isolatedRecordPath);
    assertThat(CANONICAL.encodeCanonical(freshEvidence))
        .isEqualTo(CANONICAL.encodeCanonical(pairedEvidence));
    assertThat(CANONICAL.encodeCanonical(freshTrace))
        .isEqualTo(CANONICAL.encodeCanonical(isolatedTrace));
    assertThat(freshPairedRead.publicationReads()).isEqualTo(pairedPublicationReads);
    assertThat(freshPairedRead.sourceReads()).isEqualTo(pairedSourceReads);
  }

  private static CountingParentReader countingParentReader(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      CanonicalModuleArtifactStore sourceModules,
      CanonicalAnalysisStepArtifactStore sourceSteps,
      PreparedSourceArchive archive)
      throws Exception {
    Map<Object, Integer> publicationReads = new LinkedHashMap<>();
    Map<Object, Integer> sourceReads = new LinkedHashMap<>();
    CanonicalModuleArtifactStore countedModules =
        countingReopenCalls(CanonicalModuleArtifactStore.class, modules, publicationReads);
    CanonicalAnalysisStepArtifactStore countedEvidenceSteps =
        countingReopenCalls(
            CanonicalAnalysisStepArtifactStore.class, evidenceSteps, publicationReads);
    CanonicalModuleArtifactStore countedSourceModules =
        countingReopenCalls(CanonicalModuleArtifactStore.class, sourceModules, sourceReads);
    CanonicalAnalysisStepArtifactStore countedSourceSteps =
        countingReopenCalls(
            CanonicalAnalysisStepArtifactStore.class, sourceSteps, sourceReads);
    PreparedVerifiedSourceTextReader sourceTextReader =
        new PreparedVerifiedSourceTextReader(
            new SourcePreparationReader(countedSourceModules, countedSourceSteps, archive), archive);
    return new CountingParentReader(
        freshReader(countedModules, countedEvidenceSteps, sourceTextReader),
        publicationReads,
        sourceReads);
  }

  private static void assertOutputBoundScopedParentMatchesCoverageRead(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      CanonicalModuleArtifactStore sourceModules,
      CanonicalAnalysisStepArtifactStore sourceSteps,
      PreparedSourceArchive archive,
      ModulePublicationReference checkpoint,
      AnalysisRunId runId,
      AnalysisRunOutput savedOutput,
      OntologyRefinementInput refinementBase,
      ObjectNode frozenPlan,
      ObjectNode expectedReadingEvidence)
      throws Exception {
    CountingParentReader publicRead =
        countingParentReader(modules, evidenceSteps, sourceModules, sourceSteps, archive);
    var coverage =
        publicRead
            .reader()
            .read(
                runId,
                savedOutput,
                org.sourceanalysis.app.runtime.BusinessOutputArtifactKey.ONTOLOGY_COVERAGE,
                Integer.MAX_VALUE);
    Map<Object, Integer> publicPublicationReads = Map.copyOf(publicRead.publicationReads());
    assertThat(coverage).isNotNull();
    assertThat(coverage.businessOutputArtifactKey())
        .isEqualTo(org.sourceanalysis.app.runtime.BusinessOutputArtifactKey.ONTOLOGY_COVERAGE);
    assertThat(coverage.schemaVersion()).isEqualTo("ontology-refinement-coverage-v2");
    assertThat(coverage.mediaType()).isEqualTo("application/json");
    byte[] coverageBytes = coverage.contentUtf8().getBytes(StandardCharsets.UTF_8);
    assertThat(coverageBytes.length).isLessThanOrEqualTo(Integer.MAX_VALUE);
    JsonNode coverageEnvelope = JSON.readTree(coverageBytes);
    assertThat(coverageEnvelope.path("schemaVersion").asText())
        .isEqualTo("ontology-refinement-coverage-v2");
    assertThat(coverageEnvelope.path("artifactType").asText())
        .isEqualTo(OntologyCatalogPublisher.COVERAGE_TYPE);
    assertThat(coverageEnvelope.path("artifactId").asText())
        .isEqualTo(coverage.immutableReference().artifactId().value());
    assertThat(CANONICAL.encodeCanonical(coverageEnvelope).copyToByteArray())
        .isEqualTo(coverageBytes);
    assertThat(sha256(coverageBytes)).isEqualTo(coverage.immutableReference().sha256().value());

    CountingParentReader outputBoundRead =
        countingParentReader(modules, evidenceSteps, sourceModules, sourceSteps, archive);
    Object outputBoundParent =
        openScopedParentWithOutput(outputBoundRead.reader(), checkpoint, runId, savedOutput);
    ObjectNode inputWire = openedParentInput(outputBoundParent);
    ObjectNode effectiveWire = openedParentEffective(outputBoundParent);
    JsonNode returnedEvidence =
        (JsonNode)
            invokeResult(
                outputBoundParent.getClass().getMethod("readingEvidence", String.class),
                outputBoundParent,
                expectedReadingEvidence.path("taskKey").asText());
    JsonNode originalRawLink =
        expectedReadingEvidence.at(
            "/readingResult/response/byTarget/" + D1_BUILD_LINK_SLOT + "/records/links/0");
    JsonNode trace = isolatedReplayEvidence(outputBoundParent, expectedReadingEvidence);
    assertThat(CANONICAL.encodeCanonical(inputWire))
        .isEqualTo(
            CANONICAL.encodeCanonical(parentInputWithFrozenPlanBudget(refinementBase, frozenPlan)));
    assertThat(CANONICAL.encodeCanonical(returnedEvidence))
        .isEqualTo(CANONICAL.encodeCanonical(expectedReadingEvidence));
    assertThat(trace.path("rawRecordSha256").asText())
        .isEqualTo(sha256(CANONICAL.encodeCanonical(originalRawLink).copyToByteArray()));
    assertThat(effectiveWire.path("isolated")).isNotEmpty();
    Map<Object, Integer> outputBoundPublicationReads =
        Map.copyOf(outputBoundRead.publicationReads());
    Map<Object, Integer> outputBoundSourceReads = Map.copyOf(outputBoundRead.sourceReads());
    CountingParentReader ordinaryReopen =
        countingParentReader(modules, evidenceSteps, sourceModules, sourceSteps, archive);
    ObjectNode ordinaryEffective = ordinaryReopen.reader().reopenScopedRefined(checkpoint).toJson();
    assertThat(CANONICAL.encodeCanonical(effectiveWire))
        .isEqualTo(CANONICAL.encodeCanonical(ordinaryEffective));
    Map<Object, Integer> ordinaryPublicationReads = Map.copyOf(ordinaryReopen.publicationReads());
    Map<Object, Integer> ordinarySourceReads = Map.copyOf(ordinaryReopen.sourceReads());
    ModulePublicationReference exactBase =
        OntologyPublicationSupport.metadataModuleReference(
            (ObjectNode) effectiveWire.path("baseCheckpoint").path("catalogCheckpoint"));
    assertThat(outputBoundPublicationReads.getOrDefault(exactBase, 0))
        .as("output-bound parent reopen validates the base exactly once, like ordinary scoped reopen")
        .isEqualTo(ordinaryPublicationReads.getOrDefault(exactBase, 0))
        .isPositive();
    assertThat(outputBoundPublicationReads)
        .as("output-bound reopen follows the same per-reference publication chain as ordinary reopen")
        .isEqualTo(ordinaryPublicationReads);
    assertThat(outputBoundSourceReads)
        .as("output-bound reopen follows the same per-reference source chain as ordinary reopen")
        .isEqualTo(ordinarySourceReads);
    assertThat(publicPublicationReads.getOrDefault(exactBase, 0))
        .as("read(COVERAGE) independently reopens the same base chain before and during parent validation")
        .isGreaterThan(outputBoundPublicationReads.getOrDefault(exactBase, 0));
    CountingParentReader boundedCoverageRead =
        countingParentReader(modules, evidenceSteps, sourceModules, sourceSteps, archive);
    assertThatThrownBy(
            () ->
                boundedCoverageRead
                    .reader()
                    .read(
                        runId,
                        savedOutput,
                        org.sourceanalysis.app.runtime.BusinessOutputArtifactKey.ONTOLOGY_COVERAGE,
                        1))
        .as("the public coverage read keeps its UTF-8 byte limit")
        .isInstanceOf(IllegalArgumentException.class);

    OntologyRunOutput actualOntology = savedOutput.ontologyOutput();
    SelectedSourceBasis changedBasis =
        new SelectedSourceBasis(
            actualOntology.sourceBasis().kind(),
            actualOntology.sourceBasis().preparedSource(),
            actualOntology.sourceBasis().legacyCapture(),
            actualOntology.sourceBasis().snapshotId(),
            Sha256Digest.parse("e".repeat(64)));
    var originalEvidence = actualOntology.evidencePublication();
    var changedEvidence =
        new AnalysisStepPublicationReference(
            originalEvidence.address(),
            originalEvidence.analysisStepArtifactRoot(),
            originalEvidence.analysisStepReceiptId(),
            Sha256Digest.parse("d".repeat(64)));
    String changedSemantic =
        "CANDIDATE_UNREVIEWED".equals(actualOntology.semanticReviewState())
            ? "REJECTED_SEMANTICS"
            : "CANDIDATE_UNREVIEWED";
    assertOutputBoundClaimRejected(
        modules,
        evidenceSteps,
        sourceModules,
        sourceSteps,
        archive,
        checkpoint,
        runId,
        savedOutput,
        changedBasis,
        new OntologyRunOutput(
            actualOntology.kind(),
            actualOntology.singleCheckpoint(),
            actualOntology.catalogCheckpoint(),
            actualOntology.evidencePublication(),
            changedBasis,
            actualOntology.manifestFingerprint(),
            actualOntology.executionComplete(),
            actualOntology.contractComplete(),
            actualOntology.requiredScopeComplete(),
            actualOntology.semanticReviewState()),
        "selected source basis");
    assertOutputBoundClaimRejected(
        modules,
        evidenceSteps,
        sourceModules,
        sourceSteps,
        archive,
        checkpoint,
        runId,
        savedOutput,
        actualOntology.sourceBasis(),
        new OntologyRunOutput(
            actualOntology.kind(),
            actualOntology.singleCheckpoint(),
            actualOntology.catalogCheckpoint(),
            actualOntology.evidencePublication(),
            actualOntology.sourceBasis(),
            "c".repeat(64),
            actualOntology.executionComplete(),
            actualOntology.contractComplete(),
            actualOntology.requiredScopeComplete(),
            actualOntology.semanticReviewState()),
        "manifest fingerprint");
    assertOutputBoundClaimRejected(
        modules,
        evidenceSteps,
        sourceModules,
        sourceSteps,
        archive,
        checkpoint,
        runId,
        savedOutput,
        actualOntology.sourceBasis(),
        new OntologyRunOutput(
            actualOntology.kind(),
            actualOntology.singleCheckpoint(),
            actualOntology.catalogCheckpoint(),
            changedEvidence,
            actualOntology.sourceBasis(),
            actualOntology.manifestFingerprint(),
            actualOntology.executionComplete(),
            actualOntology.contractComplete(),
            actualOntology.requiredScopeComplete(),
            actualOntology.semanticReviewState()),
        "evidence publication");
    assertOutputBoundClaimRejected(
        modules,
        evidenceSteps,
        sourceModules,
        sourceSteps,
        archive,
        checkpoint,
        runId,
        savedOutput,
        actualOntology.sourceBasis(),
        withOutputClaims(actualOntology, !actualOntology.executionComplete(), actualOntology.contractComplete(), actualOntology.requiredScopeComplete(), actualOntology.semanticReviewState()),
        "execution completion");
    assertOutputBoundClaimRejected(
        modules,
        evidenceSteps,
        sourceModules,
        sourceSteps,
        archive,
        checkpoint,
        runId,
        savedOutput,
        actualOntology.sourceBasis(),
        withOutputClaims(actualOntology, actualOntology.executionComplete(), !actualOntology.contractComplete(), actualOntology.requiredScopeComplete(), actualOntology.semanticReviewState()),
        "contract completion");
    assertOutputBoundClaimRejected(
        modules,
        evidenceSteps,
        sourceModules,
        sourceSteps,
        archive,
        checkpoint,
        runId,
        savedOutput,
        actualOntology.sourceBasis(),
        withOutputClaims(actualOntology, actualOntology.executionComplete(), actualOntology.contractComplete(), !actualOntology.requiredScopeComplete(), actualOntology.semanticReviewState()),
        "required-scope completion");
    assertOutputBoundClaimRejected(
        modules,
        evidenceSteps,
        sourceModules,
        sourceSteps,
        archive,
        checkpoint,
        runId,
        savedOutput,
        actualOntology.sourceBasis(),
        withOutputClaims(actualOntology, actualOntology.executionComplete(), actualOntology.contractComplete(), actualOntology.requiredScopeComplete(), changedSemantic),
        "semantic review state");

    String wrongRunWire = "analysis-run:" + "f".repeat(64);
    if (wrongRunWire.equals(runId.toString())) {
      wrongRunWire = "analysis-run:" + "0".repeat(64);
    }
    AnalysisRunId wrongRunId = AnalysisRunId.parse(wrongRunWire);
    assertThatThrownBy(
            () -> openScopedParentWithOutput(
                freshReader(modules, evidenceSteps, sourceTextReader(sourceModules, sourceSteps, archive)),
                checkpoint,
                wrongRunId,
                savedOutput))
        .as("the saved output remains bound to its actual analysis run")
        .isInstanceOf(IllegalArgumentException.class);

    String wrongReceiptSha =
        "0".repeat(64).equals(checkpoint.moduleReceiptSha256().value())
            ? "1".repeat(64)
            : "0".repeat(64);
    ModulePublicationReference wrongReceipt =
        new ModulePublicationReference(
            checkpoint.address(),
            checkpoint.moduleArtifactRoot(),
            checkpoint.moduleReceiptId(),
            Sha256Digest.parse(wrongReceiptSha));
    OntologyRunOutput wrongReceiptOntology =
        new OntologyRunOutput(
            actualOntology.kind(),
            actualOntology.singleCheckpoint(),
            wrongReceipt,
            actualOntology.evidencePublication(),
            actualOntology.sourceBasis(),
            actualOntology.manifestFingerprint(),
            actualOntology.executionComplete(),
            actualOntology.contractComplete(),
            actualOntology.requiredScopeComplete(),
            actualOntology.semanticReviewState());
    AnalysisRunOutput structurallyValidWrongReceiptOutput =
        withOntologyOutput(savedOutput, actualOntology.sourceBasis(), wrongReceiptOntology);
    assertThat(structurallyValidWrongReceiptOutput.ontologyOutput()).isNotNull();
    assertThatThrownBy(
            () -> openScopedParentWithOutput(
                freshReader(modules, evidenceSteps, sourceTextReader(sourceModules, sourceSteps, archive)),
                wrongReceipt,
                runId,
                structurallyValidWrongReceiptOutput))
        .as("the actual v8 receipt remains necessary for the output-bound parent reopen")
        .isInstanceOfSatisfying(
            ArtifactStoreException.class,
            failure -> assertThat(failure.code()).isEqualTo("MODULE_PUBLICATION_INVALID"));

    CountingParentReader freshOutputBoundRead =
        countingParentReader(modules, evidenceSteps, sourceModules, sourceSteps, archive);
    Object freshParent =
        openScopedParentWithOutput(freshOutputBoundRead.reader(), checkpoint, runId, savedOutput);
    assertThat(CANONICAL.encodeCanonical(openedParentInput(freshParent)))
        .isEqualTo(CANONICAL.encodeCanonical(inputWire));
    assertThat(CANONICAL.encodeCanonical(openedParentEffective(freshParent)))
        .isEqualTo(CANONICAL.encodeCanonical(effectiveWire));
    assertThat(CANONICAL.encodeCanonical(isolatedReplayEvidence(freshParent, expectedReadingEvidence)))
        .isEqualTo(CANONICAL.encodeCanonical(trace));
    assertThat(freshOutputBoundRead.publicationReads()).isEqualTo(outputBoundPublicationReads);
    assertThat(freshOutputBoundRead.sourceReads()).isEqualTo(outputBoundSourceReads);
  }

  private static OntologyRunOutput withOutputClaims(
      OntologyRunOutput source,
      boolean executionComplete,
      boolean contractComplete,
      boolean requiredScopeComplete,
      String semanticReviewState) {
    return new OntologyRunOutput(
        source.kind(),
        source.singleCheckpoint(),
        source.catalogCheckpoint(),
        source.evidencePublication(),
        source.sourceBasis(),
        source.manifestFingerprint(),
        executionComplete,
        contractComplete,
        requiredScopeComplete,
        semanticReviewState);
  }

  private static void assertOutputBoundClaimRejected(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore evidenceSteps,
      CanonicalModuleArtifactStore sourceModules,
      CanonicalAnalysisStepArtifactStore sourceSteps,
      PreparedSourceArchive archive,
      ModulePublicationReference checkpoint,
      AnalysisRunId runId,
      AnalysisRunOutput savedOutput,
      SelectedSourceBasis outerBasis,
      OntologyRunOutput changedOntology,
      String claimName)
      throws Exception {
    AnalysisRunOutput changedOutput = withOntologyOutput(savedOutput, outerBasis, changedOntology);
    assertThat(changedOutput.ontologyOutput()).isNotNull();
    assertThatThrownBy(
            () ->
                openScopedParentWithOutput(
                    freshReader(
                        modules,
                        evidenceSteps,
                        sourceTextReader(sourceModules, sourceSteps, archive)),
                    checkpoint,
                    runId,
                    changedOutput))
        .as("a validly encoded but mismatched " + claimName + " claim is rejected")
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static Object openScopedParentWithOutput(
      OntologyArtifactReader reader,
      ModulePublicationReference checkpoint,
      AnalysisRunId runId,
      AnalysisRunOutput output)
      throws Exception {
    Method method =
        OntologyArtifactReader.class.getMethod(
            "openScopedRefinementParent",
            ModulePublicationReference.class,
            AnalysisRunId.class,
            AnalysisRunOutput.class);
    return invokeResult(method, reader, checkpoint, runId, output);
  }

  private static ObjectNode openedParentInput(Object opened) throws Exception {
    Object input = invokeResult(opened.getClass().getMethod("input"), opened);
    return (ObjectNode) invokeResult(input.getClass().getMethod("toJson"), input);
  }

  private static ObjectNode openedParentEffective(Object opened) throws Exception {
    Object effective = invokeResult(opened.getClass().getMethod("effectiveCatalog"), opened);
    return (ObjectNode) invokeResult(effective.getClass().getMethod("toJson"), effective);
  }

  private static JsonNode isolatedReplayEvidence(Object opened, ObjectNode expectedEvidence)
      throws Exception {
    String taskKey = expectedEvidence.path("taskKey").asText();
    String recordPath = "/byTarget/" + D1_BUILD_LINK_SLOT + "/records/links/0";
    return (JsonNode)
        invokeResult(
            opened
                .getClass()
                .getMethod(
                    "isolatedReplayEvidence",
                    String.class,
                    String.class,
                    String.class,
                    String.class),
            opened,
            taskKey,
            D1_BUILD_LINK_SLOT,
            "relations",
            recordPath);
  }

  private static PreparedVerifiedSourceTextReader sourceTextReader(
      CanonicalModuleArtifactStore sourceModules,
      CanonicalAnalysisStepArtifactStore sourceSteps,
      PreparedSourceArchive archive) {
    return new PreparedVerifiedSourceTextReader(
        new SourcePreparationReader(sourceModules, sourceSteps, archive), archive);
  }

  private static AnalysisRunOutput withOntologyOutput(
      AnalysisRunOutput source, SelectedSourceBasis basis, OntologyRunOutput ontology) {
    return new AnalysisRunOutput(
        source.sourceRunId(),
        source.businessMaterialCheckpoint(),
        source.activityCheckpoint(),
        source.knowledgeCheckpoint(),
        source.reportCheckpoint(),
        source.readingMaterialCheckpoint(),
        source.activityBatchComplete(),
        source.sourcePreparationCheckpoint(),
        source.sourcePreparationReadiness(),
        basis,
        source.technicalOutput(),
        ontology);
  }

  private static <T> T countingReopenCalls(
      Class<T> api, T delegate, Map<Object, Integer> counts) {
    return api.cast(
        Proxy.newProxyInstance(
            api.getClassLoader(),
            new Class<?>[] {api},
            (proxy, method, arguments) -> {
              if ("reopen".equals(method.getName())
                  && arguments != null
                  && arguments.length > 0
                  && arguments[0] != null) {
                counts.merge(arguments[0], 1, Integer::sum);
              }
              try {
                return method.invoke(delegate, arguments);
              } catch (InvocationTargetException failure) {
                throw failure.getCause();
              }
            }));
  }

  private static Invocation invokeFreshJvm(
      Path config, Map<String, String> environment, String operation, String... options)
      throws Exception {
    Path frameworkHome =
        Path.of(System.getProperty("sourceanalysis.framework.home", ".")).toRealPath();
    List<String> command = new ArrayList<>();
    command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    command.add("-Dsourceanalysis.framework.home=" + frameworkHome);
    command.add("-cp");
    command.add(System.getProperty("surefire.test.class.path", System.getProperty("java.class.path")));
    command.add("org.sourceanalysis.app.adapter.cli.SourceAnalysisCli");
    command.add("--config");
    command.add(config.toString());
    command.add(operation);
    command.addAll(List.of(options));
    Path output = Files.createTempFile("ontology-v2-runtime-output-", ".txt");
    Path errors = Files.createTempFile("ontology-v2-runtime-errors-", ".txt");
    try {
      ProcessBuilder builder =
          new ProcessBuilder(command)
              .redirectOutput(output.toFile())
              .redirectError(errors.toFile());
      builder.environment().putAll(environment);
      Process process = builder.start();
      process.getOutputStream().close();
      if (!process.waitFor(60, TimeUnit.SECONDS)) {
        process.destroyForcibly();
        throw new AssertionError("fresh configured CLI process timed out: " + operation);
      }
      return new Invocation(
          process.exitValue(),
          Files.readString(output, StandardCharsets.UTF_8),
          Files.readString(errors, StandardCharsets.UTF_8));
    } finally {
      Files.deleteIfExists(output);
      Files.deleteIfExists(errors);
    }
  }

  private static String privateUseDiagnostic(Path journal, String runId, String taskRef) {
    PrivateModelJobResultStore saved =
        new PrivateModelJobResultStore(
            journal, AnalysisRunId.parse(runId), "ontology-entry-pair");
    ObjectNode outcome = saved.readOntologyOutcome(taskRef).orElse(null);
    if (outcome == null) return "outcome=<missing>";
    ObjectNode summary = JSON.createObjectNode();
    summary.put("status", outcome.path("status").asText("<missing>"));
    summary.put("kind", outcome.path("kind").asText("<missing>"));
    summary.set(
        "validationDiagnostics",
        outcome.path("validation").path("diagnostics").deepCopy());
    summary.set("completeMetadata", outcome.path("completeMetadata").deepCopy());
    summary.put(
        "rawStatus",
        saved.readOntologyRaw(taskRef).map(raw -> raw.status().name()).orElse("<missing>"));
    return summary.toString();
  }

  private static String responderStderrForTask(Path capture, String taskRef) throws IOException {
    try (var files = Files.list(capture)) {
      for (Path schema :
          files
              .filter(path -> path.getFileName().toString().matches("exec-[0-9]+\\.schema"))
              .toList()) {
        JsonNode declaredSchema = JSON.readTree(Files.readAllBytes(schema));
        if (!taskRef.equals(
            declaredSchema.path("properties").path("taskRef").path("const").asText())) continue;
        String name = schema.getFileName().toString().replace(".schema", ".responder.stderr");
        Path stderr = capture.resolve(name);
        if (!Files.exists(stderr)) return "<not-captured>";
        String value = Files.readString(stderr, StandardCharsets.UTF_8);
        return value.length() <= 2048 ? value : value.substring(0, 2048) + "…<truncated>";
      }
    }
    return "<no-captured-prompt-for-task>";
  }

  private static void writeCanonical(Path path, ObjectNode value) throws IOException {
    Files.write(path, CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  private static JsonNode structuredInput(String prompt) throws IOException {
    String startMarker = "结构化输入：\n";
    String endMarker = "\n\n只返回与提供 JSON Schema";
    int start = prompt.indexOf(startMarker);
    int end = prompt.lastIndexOf(endMarker);
    if (start < 0 || end <= start) throw new IOException("structured prompt envelope is missing");
    return JSON.readTree(prompt.substring(start + startMarker.length(), end));
  }

  private static int requestCount(Path capture) throws IOException {
    Path sequence = capture.resolve("sequence");
    return Files.exists(sequence) ? Integer.parseInt(Files.readString(sequence).trim()) : 0;
  }

  private static List<String> textValues(JsonNode values) {
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) result.add(value.asText());
    return List.copyOf(result);
  }

  private static String runId(Invocation invocation) {
    return invocation
        .output()
        .lines()
        .filter(line -> line.startsWith("runId="))
        .findFirst()
        .orElseThrow(() -> new AssertionError("configured CLI did not return a run id"))
        .substring("runId=".length());
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (java.security.NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static String sha256(ImmutableBytes bytes) {
    return sha256(bytes.copyToByteArray());
  }

  private static boolean hasAdjacentPair(List<String> values, String first, String second) {
    for (int index = 0; index + 1 < values.size(); index++) {
      if (first.equals(values.get(index)) && second.equals(values.get(index + 1))) return true;
    }
    return false;
  }

  private static Set<String> fieldNames(JsonNode value) {
    java.util.LinkedHashSet<String> fields = new java.util.LinkedHashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return Set.copyOf(fields);
  }

  private static String shellQuote(String value) {
    return "'" + value.replace("'", "'\\''") + "'";
  }

  private record SourceMenuSelection(String taskRef, JsonNode menu, JsonNode sourceAddress) {}

  private record OpenedParentFixture(
      Object opened,
      ModulePublicationReference checkpoint,
      ObjectNode input,
      OntologyRefinementInput.EffectiveCatalog effectiveCatalog) {}

  private record CountingParentReader(
      OntologyArtifactReader reader,
      Map<Object, Integer> publicationReads,
      Map<Object, Integer> sourceReads) {}

  private record ProtectedV18Publication(
      String runId,
      ModulePublicationReference checkpoint,
      ObjectNode wrapper,
      ObjectNode policy,
      String correctedEffectiveKey) {}

  private record ProtectedTargetPolicy(
      ObjectNode wire,
      OntologyRecordCorrectionPolicy policy,
      ObjectNode patchTask,
      OntologyRecordCorrectionPolicy.Target target) {}

  private record AlternateV8Origin(
      String runId, ModulePublicationReference checkpoint) {}

  private record Invocation(int exitCode, String output, String errors) {}
}
