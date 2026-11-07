package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedCatalogCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;

/** Direct RED coverage for scoped REFERENCE publication and fresh prerequisite reopen. */
class OntologyScopedReferencePersistenceTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String REFERENCE_PROTOCOL =
      "urn:sourceanalysis:ontology-reference-response-v2";

  @TempDir Path temporaryDirectory;

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void scopedCatalogPublishesCapacityBlockedReferenceAndFreshReaderPreservesIt(boolean semantic) throws Exception {
    Path root = temporaryDirectory.resolve("capacity-blocked-reference");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectories(storeRoot);
    Files.createDirectories(journal);
    CanonicalArtifactPolicyRegistry policies =
        semantic ? OntologyP09StorageFixture.policiesWithSemanticUseReadings(
            OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4Bytes())
            : OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    ModulePublicationReference catalogCheckpoint;
    OntologyP09StorageFixture.Step05 step05;
    ScopedCase scoped;

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      scoped = prepareLocalStage(root, journal, modules, steps, controls, policies, null, null,
          OntologyUseTestFixture.p03(), null, null, null, semantic);
      step05 = scoped.step05();

      OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns = List.of(prerequisiteRun(scoped));
      Map<String, PreparedOntologyUseRequest> preparedReferences =
          prepareReferences(scoped, profile, prerequisiteRuns);
      assertThat(scoped.referenceTaskRefs()).isNotEmpty();
      assertThat(scoped.referenceTaskRefs())
          .allSatisfy(
              ref ->
                  assertThat(scoped.manifest().task(ref).dependencyTaskRefs())
                      .as("R task must retain its native L dependencies: " + ref)
                      .isNotEmpty());

      String targetRef =
          preparedReferences.keySet().stream()
              .max(
                  Comparator.comparingLong(
                      ref -> preparedReferences.get(ref).request().presentedUtf8Bytes()))
              .orElseThrow();
      PreparedOntologyUseRequest target = preparedReferences.get(targetRef);
      OntologyProfile tinyProfile =
          profileWithInputLimit(profile, target.request().presentedUtf8Bytes() - 1);
      assertThat(target.request().presentedUtf8Bytes())
          .isGreaterThan(tinyProfile.maxModelInputBytes());
      String scopeReceiptSha256 = canonicalSha256(scoped.selection().receipt());
      String finalTaskRefsSha256 = canonicalSha256(stringArray(scoped.finalTaskRefs()));
      IllegalArgumentException capacity =
          org.junit.jupiter.api.Assertions.assertThrows(
              IllegalArgumentException.class,
              () ->
                  new OntologyRequestFactory()
                      .prepareScopedRelationUse(
                          scoped.manifest(),
                          targetRef,
                          scoped.scenario().fixture().corpus(),
                          scoped.scenario().fixture().materials(),
                          prerequisitesFor(scoped, targetRef),
                          tinyProfile,
                          OntologyUsePersistenceP09Test.actualIdentity(),
                          scopeReceiptSha256,
                          finalTaskRefsSha256,
                          OntologyUseKind.REFERENCE,
                          REFERENCE_PROTOCOL,
                          prerequisiteRuns));
      assertThat(capacity).hasMessageStartingWith("ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED:");
      OntologyUseJobOutcome blockedReference =
          OntologyUseJobOutcome.blocked(
              targetRef,
              OntologyUseKind.REFERENCE,
              "ontologyEntryPair",
              "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED");
      assertThat(blockedReference.status())
          .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
      assertThat(blockedReference.validation().path("diagnostics").path(0).path("code").asText())
          .isEqualTo("ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED");
      assertThat(blockedReference.preparedSnapshot()).isNull();

      List<String> siblingRefs =
          scoped.referenceTaskRefs().stream().filter(ref -> !ref.equals(targetRef)).toList();
      Map<String, PreparedOntologyUseRequest> siblingPrepared = new LinkedHashMap<>();
      siblingRefs.forEach(ref -> siblingPrepared.put(ref, preparedReferences.get(ref)));
      Map<String, OntologyUseJobOutcome> siblingOutcomes = new LinkedHashMap<>();
      if (!siblingPrepared.isEmpty()) {
        Path siblingJournal = journal.resolve("reference-siblings");
        Files.createDirectory(siblingJournal);
        OntologyUseRoundResultSet siblings =
            new OntologyTaskExecutor(
                    config(
                        siblingJournal,
                        new ReferenceProvider(siblingPrepared),
                        run("reference-siblings"),
                        profile))
                .executeUses(new ArrayList<>(siblingPrepared.values()), "ontologyEntryPair");
        siblings.outcomes().forEach(outcome -> siblingOutcomes.put(outcome.taskRef(), outcome));
        assertThat(siblingOutcomes.values())
            .allSatisfy(
                outcome ->
                    assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
      }

      List<OntologyUseJobOutcome> referenceOutcomes = new ArrayList<>();
      for (String ref : scoped.referenceTaskRefs()) {
        referenceOutcomes.add(ref.equals(targetRef) ? blockedReference : siblingOutcomes.get(ref));
      }
      OntologyUseRoundResultSet catalogResults = new OntologyUseRoundResultSet(referenceOutcomes);
      Map<String, OntologyUsePrerequisites> prerequisitesByTask = new LinkedHashMap<>();
      for (String ref : siblingRefs) {
        prerequisitesByTask.put(ref, prerequisitesFor(scoped, ref));
      }

      // This is intentionally an unguarded success expectation: the current Publisher rejects
      // the authentic capacity-blocked R even though every listed L prior is usable.
      catalogCheckpoint =
          new OntologyCatalogPublisher(modules, steps, modules, controls)
              .withSemanticUsePublication(semantic)
              .publishScopedCatalog(
                  run("capacity-blocked-reference-catalog"),
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scoped.manifest(),
                  scoped.scenario().fixture().corpus(),
                  scoped.scenario().fixture().materials(),
                  catalogResults,
                  scoped.selection(),
                  List.of(),
                  scoped.finalTaskRefs(),
                  OntologyUseKind.REFERENCE,
                  profile,
                  siblingPrepared,
                  prerequisitesByTask,
                  prerequisiteRuns)
              .checkpoint();
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyScopedCatalogCheckpoint reopened =
          new OntologyCheckpointReader(modules, steps)
              .reopenScopedCatalog(catalogCheckpoint, step05.sourceBasis());
      assertThat(reopened.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(scoped.referenceTaskRefs());
      assertThat(reopened.publishedOutcomes())
          .filteredOn(outcome -> outcome.taskRef().equals(targetRef(reopened)))
          .allSatisfy(
              outcome ->
                  assertThat(outcome.status())
                      .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY));
      assertThat(reopened.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyElementsOf(scoped.referenceTaskRefs());
      ObjectNode coverage =
          payloadObject(modules.reopen(catalogCheckpoint), "ontology-coverage.json");
      assertThat(coverage.path("counts").path("outcomes").asInt())
          .isEqualTo(scoped.referenceTaskRefs().size());
      assertThat(coverage.path("counts").path("blocked").asInt()).isEqualTo(1);
      assertThat(coverage.path("selectedScope").path("stageTaskRefs"))
          .isEqualTo(stringArray(scoped.referenceTaskRefs()));
    }
  }

  @Test
  void freshScopedCatalogReaderRejectsReboundRPublicationWithUnusableRequiredLocal()
      throws Exception {
    Path root = temporaryDirectory.resolve("unusable-required-local");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectories(storeRoot);
    Files.createDirectories(journal);
    CanonicalArtifactPolicyRegistry policies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    OntologyP09StorageFixture.Step05 step05;
    ScopedCase scoped;
    OntologyPublication originalCatalog;
    ModulePublicationReference blockedLocalCheckpoint;
    ModulePublicationReference alteredReferenceCheckpoint;

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      scoped = prepareLocalStage(root, journal, modules, steps, controls, policies);
      step05 = scoped.step05();
      OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
      List<OntologyRunInputs.PrerequisiteRun> usablePrior = List.of(prerequisiteRun(scoped));
      Map<String, PreparedOntologyUseRequest> preparedReferences =
          prepareReferences(scoped, profile, usablePrior);
      Map<String, OntologyUsePrerequisites> prerequisitesByTask = new LinkedHashMap<>();
      preparedReferences
          .keySet()
          .forEach(ref -> prerequisitesByTask.put(ref, prerequisitesFor(scoped, ref)));
      OntologyUseRoundResultSet referenceResults =
          new OntologyTaskExecutor(
                  config(
                      referenceJournal(journal, "reference-original"),
                      new ReferenceProvider(preparedReferences),
                      run("reference-original"),
                      profile))
              .executeUses(new ArrayList<>(preparedReferences.values()), "ontologyEntryPair");
      originalCatalog =
          new OntologyCatalogPublisher(modules, steps, modules, controls)
              .publishScopedCatalog(
                  run("reference-original-catalog"),
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scoped.manifest(),
                  scoped.scenario().fixture().corpus(),
                  scoped.scenario().fixture().materials(),
                  referenceResults,
                  scoped.selection(),
                  List.of(),
                  scoped.finalTaskRefs(),
                  OntologyUseKind.REFERENCE,
                  profile,
                  preparedReferences,
                  prerequisitesByTask,
                  usablePrior);

      OntologyScopedCatalogCheckpoint originalReopened =
          new OntologyCheckpointReader(modules, steps)
              .reopenScopedCatalog(originalCatalog.checkpoint(), step05.sourceBasis());
      assertThat(originalReopened.publishedOutcomes())
          .allSatisfy(
              outcome ->
                  assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
      assertThat(originalReopened.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyElementsOf(scoped.referenceTaskRefs());

      String requiredLocalRef =
          scoped.manifest().task(scoped.referenceTaskRefs().get(0)).dependencyTaskRefs().get(0);
      assertThat(scoped.manifest().task(scoped.referenceTaskRefs().get(0)).dependencyTaskRefs())
          .contains(requiredLocalRef);
      assertThat(scoped.localSnapshots()).containsKey(requiredLocalRef);
      List<OntologyUseJobOutcome> blockedLocalOutcomes =
          scoped.localResults().outcomes().stream()
              .map(
                  outcome ->
                      outcome.taskRef().equals(requiredLocalRef)
                          ? OntologyUseJobOutcome.blocked(
                              requiredLocalRef,
                              OntologyUseKind.LOCAL,
                              "ontologySingleEntry",
                              "MISSING_REQUIRED_SOURCE")
                          : outcome)
              .toList();
      Map<String, PreparedOntologyUseRequest> blockedPrepared =
          new LinkedHashMap<>(scoped.localPrepared());
      blockedPrepared.remove(requiredLocalRef);
      blockedLocalCheckpoint =
          new org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointPublisher(modules)
              .publishScopedLocal(
                  run("blocked-local"),
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scoped.manifest(),
                  scoped.scenario().fixture().materials(),
                  new OntologyUseRoundResultSet(blockedLocalOutcomes),
                  scoped.selection(),
                  List.of(),
                  scoped.finalTaskRefs(),
                  null,
                  profile,
                  blockedPrepared);
      OntologyUseCheckpoint blockedLocal =
          new OntologyCheckpointReader(modules, steps)
              .reopenUses(blockedLocalCheckpoint, step05.sourceBasis());
      assertThat(blockedLocal.publishedOutcomes())
          .filteredOn(outcome -> outcome.taskRef().equals(requiredLocalRef))
          .allSatisfy(
              outcome ->
                  assertThat(outcome.status())
                      .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY));
      assertThat(blockedLocal.publishedOutcomes()).hasSize(scoped.localTaskRefs().size());
      assertThat(blockedLocal.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyElementsOf(scoped.localTaskRefs());

      OntologyRunInputs.PrerequisiteRun blockedPrior =
          prerequisiteRun(scoped, blockedLocalCheckpoint);
      ReopenedModulePublication original = modules.reopen(originalCatalog.checkpoint());
      ReopenedModulePublication originalLocal = modules.reopen(scoped.localCheckpoint());
      List<CanonicalModulePayload> reboundPayloads =
          reboundPrerequisitePayloads(original, blockedPrior, modules);
      List<ArtifactReference> reboundUpstream =
          reboundUpstream(original, originalLocal, modules.reopen(blockedLocalCheckpoint));
      InstalledModulePublication altered =
          modules.install(
              new ModuleInstallRequest(
                  new AnalysisStepModuleAddress(
                      run("rebound-reference-with-blocked-local"),
                      AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                      6,
                      "ontology-catalog-publisher"),
                  "v4",
                  reboundUpstream,
                  original.receipt().controls(),
                  original.receipt().status(),
                  original.receipt().gapRefs(),
                  reboundPayloads));
      alteredReferenceCheckpoint = altered.reference();

      // The positive original publication has already been freshly reopened above. The second
      // reopen must fail only because one exact manifest-declared L outcome is unusable.
      assertThat(alteredReferenceCheckpoint).isNotEqualTo(originalCatalog.checkpoint());
      assertThat(modules.reopen(alteredReferenceCheckpoint).receipt().upstreamArtifacts())
          .containsExactlyElementsOf(reboundUpstream);
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      org.assertj.core.api.Assertions.assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps)
                      .reopenScopedCatalog(alteredReferenceCheckpoint, step05.sourceBasis()))
          .isInstanceOf(RuntimeException.class);
    }
  }

  private static ScopedCase prepareLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies)
      throws Exception {
    return prepareLocalStage(root, journal, modules, steps, controls, policies, null, null);
  }

  static ScopedCase prepareActualSourceSelectionLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies)
      throws Exception {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    return prepareLocalStage(
        root,
        journal,
        modules,
        steps,
        controls,
        policies,
        new LinkedHashSet<>(reference.task().entryIds()),
        reference);
  }

  static ScopedCase prepareActualSourceSelectionLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      OntologyP09StorageFixture.Step05 selectedStep05)
      throws Exception {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    return prepareLocalStage(
        root,
        journal,
        modules,
        steps,
        controls,
        policies,
        new LinkedHashSet<>(reference.task().entryIds()),
        reference,
        OntologyUseTestFixture.p03(),
        null,
        null,
        selectedStep05);
  }

  static ScopedCase prepareActualSourceSelectionWithBusinessEntryClosureLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies)
      throws Exception {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    return prepareActualSourceSelectionWithBusinessEntryClosureLocalStage(
        root, journal, modules, steps, controls, policies, reference);
  }

  static ScopedCase prepareActualSourceSelectionWithBusinessEntryClosureLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      OntologyScopedRelationRequestTest.ReferenceCase reference)
      throws Exception {
    List<UseTaskManifest.Task> matchingBusinessTasks =
        reference.manifest().tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> task.dependencyTaskRefs().contains(reference.task().taskRef()))
            .filter(task -> !task.recipe().path("candidateKey").asText().isBlank())
            .toList();
    assertThat(matchingBusinessTasks)
        .as("actual SOURCE B candidates for R " + reference.task().taskRef())
        .isNotEmpty();

    Set<String> requestedEntryIds = new LinkedHashSet<>(reference.task().entryIds());
    matchingBusinessTasks.forEach(task -> requestedEntryIds.addAll(task.entryIds()));
    ScopedCase scoped =
        prepareLocalStage(
            root, journal, modules, steps, controls, policies, requestedEntryIds, reference);
    assertThat(scoped.finalTaskRefs())
        .anySatisfy(
            ref -> {
              UseTaskManifest.Task task = scoped.manifest().task(ref);
              assertThat(task.kind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING);
              assertThat(task.recipe().path("kindVariant").asText()).isEqualTo("SOURCE_SELECTION");
              assertThat(task.dependencyTaskRefs())
                  .anySatisfy(
                      dependencyRef ->
                          assertThat(scoped.manifest().task(dependencyRef).kind())
                              .isEqualTo(OntologyUseKind.COMPUTATION));
            });
    return scoped;
  }

  private static ScopedCase prepareLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      Set<String> requestedEntryIds,
      OntologyScopedRelationRequestTest.ReferenceCase expandedReference)
      throws Exception {
    return prepareLocalStage(
        root,
        journal,
        modules,
        steps,
        controls,
        policies,
        requestedEntryIds,
        expandedReference,
        OntologyUseTestFixture.p03(),
        null);
  }

  static ScopedCase prepareOwnerlessSourceLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      OntologyUseTaskPlannerTest.Fixture fixture,
      String ownerlessSelectionKey)
      throws Exception {
    return prepareLocalStage(
        root,
        journal,
        modules,
        steps,
        controls,
        policies,
        null,
        null,
        fixture,
        ownerlessSelectionKey);
  }

  static ScopedCase prepareOwnerlessSourceLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      OntologyUseTaskPlannerTest.Fixture fixture,
      String ownerlessSelectionKey,
      Function<PreparedOntologyUseRequest, ObjectNode> localResponse)
      throws Exception {
    return prepareLocalStage(
        root,
        journal,
        modules,
        steps,
        controls,
        policies,
        null,
        null,
        fixture,
        ownerlessSelectionKey,
        localResponse);
  }

  private static ScopedCase prepareLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      Set<String> requestedEntryIds,
      OntologyScopedRelationRequestTest.ReferenceCase expandedReference,
      OntologyUseTaskPlannerTest.Fixture fixture,
      String ownerlessSelectionKey)
      throws Exception {
    return prepareLocalStage(
        root,
        journal,
        modules,
        steps,
        controls,
        policies,
        requestedEntryIds,
        expandedReference,
        fixture,
        ownerlessSelectionKey,
        null);
  }

  private static ScopedCase prepareLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      Set<String> requestedEntryIds,
      OntologyScopedRelationRequestTest.ReferenceCase expandedReference,
      OntologyUseTaskPlannerTest.Fixture fixture,
      String ownerlessSelectionKey,
      Function<PreparedOntologyUseRequest, ObjectNode> localResponse)
      throws Exception {
    return prepareLocalStage(
        root,
        journal,
        modules,
        steps,
        controls,
        policies,
        requestedEntryIds,
        expandedReference,
        fixture,
        ownerlessSelectionKey,
        localResponse,
        null);
  }

  private static ScopedCase prepareLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      Set<String> requestedEntryIds,
      OntologyScopedRelationRequestTest.ReferenceCase expandedReference,
      OntologyUseTaskPlannerTest.Fixture fixture,
      String ownerlessSelectionKey,
      Function<PreparedOntologyUseRequest, ObjectNode> localResponse,
      OntologyP09StorageFixture.Step05 selectedStep05)
      throws Exception {
    return prepareLocalStage(root, journal, modules, steps, controls, policies, requestedEntryIds,
        expandedReference, fixture, ownerlessSelectionKey, localResponse, selectedStep05, false);
  }


  private static ScopedCase prepareLocalStage(
      Path root,
      Path journal,
      CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      Set<String> requestedEntryIds,
      OntologyScopedRelationRequestTest.ReferenceCase expandedReference,
      OntologyUseTaskPlannerTest.Fixture fixture,
      String ownerlessSelectionKey,
      Function<PreparedOntologyUseRequest, ObjectNode> localResponse,
      OntologyP09StorageFixture.Step05 selectedStep05,
      boolean semantic)
      throws Exception {
    OntologyP09StorageFixture.Step05 step05 =
        selectedStep05 == null
            ? OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies)
            : selectedStep05;
    OntologyUsePersistenceP09Test.Scenario scenario =
        OntologyUsePersistenceP09Test.actualScenario(
            journal,
            OntologyEvidenceCorpus.sourceKeyFor(step05.sourceBasis()),
            null,
            true,
            fixture);
    Set<String> additionalEntryIds = new LinkedHashSet<>();
    if (requestedEntryIds == null) {
      for (OntologyUseJobOutcome outcome : scenario.localResults().outcomes()) {
        additionalEntryIds.addAll(scenario.manifest().task(outcome.taskRef()).entryIds());
      }
    } else {
      additionalEntryIds.addAll(requestedEntryIds);
    }
    OntologyUseScopeSelection selection =
        OntologyTaskPlanner.selectFrontendUses(
            scenario.fixture().materials(), scenario.manifest(), additionalEntryIds);
    assertThat(selection.gaps()).isEmpty();
    List<String> finalTaskRefs = List.copyOf(selection.taskRefs());
    List<String> localTaskRefs =
        finalTaskRefs.stream()
            .filter(ref -> scenario.manifest().task(ref).kind() == OntologyUseKind.LOCAL)
            .toList();
    List<String> referenceTaskRefs =
        finalTaskRefs.stream()
            .filter(ref -> scenario.manifest().task(ref).kind() == OntologyUseKind.REFERENCE)
            .toList();
    assertThat(localTaskRefs).isNotEmpty();
    assertThat(referenceTaskRefs).isNotEmpty();
    String scopeReceiptSha256 = canonicalSha256(selection.receipt());
    String finalTaskRefsSha256 = canonicalSha256(stringArray(finalTaskRefs));
    OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
    Map<String, PreparedOntologyUseRequest> localPrepared = new LinkedHashMap<>();
    OntologyRequestFactory factory = new OntologyRequestFactory();
    for (String taskRef : localTaskRefs) {
      localPrepared.put(
          taskRef,
          factory.prepareScopedLocalUse(
              scenario.manifest(),
              taskRef,
              scenario.fixture().corpus(),
              scenario.fixture().materials(),
              profile,
              OntologyUsePersistenceP09Test.actualIdentity(),
              scopeReceiptSha256,
              finalTaskRefsSha256,
              null,
              "urn:sourceanalysis:ontology-local-response-v1"));
    }
    for (String referenceRef : referenceTaskRefs) {
      UseTaskManifest.Task reference = scenario.manifest().task(referenceRef);
      if (!"SOURCE_SELECTION".equals(reference.recipe().path("kindVariant").asText())) continue;
      if (reference.recipe().path("selectionKey").asText().equals(ownerlessSelectionKey)) {
        assertThat(reference.recipe().path("currentOwnerUseRefs")).isEmpty();
        continue;
      }
      String ownerUse = reference.recipe().path("currentOwnerUseRefs").path(0).asText();
      List<String> owners =
          localTaskRefs.stream()
              .filter(ref -> scenario.manifest().task(ref).useRefs().contains(ownerUse))
              .toList();
      assertThat(owners).hasSize(1);
      ObjectNode input = localPrepared.get(owners.get(0)).packet().input();
      String selectionKey = reference.recipe().path("selectionKey").asText();
      assertThat(OntologyUseP06Fixture.selectionKeys(input)).contains(selectionKey);
      boolean physicalMember = false;
      for (JsonNode unit : input.path("sourceUnits")) {
        for (JsonNode key : unit.path("selectionRefs")) {
          if (selectionKey.equals(key.asText())) physicalMember = true;
        }
      }
      assertThat(physicalMember)
          .as("SOURCE selection has no LOCAL physical unit membership: %s", selectionKey)
          .isTrue();
    }
    Path localJournal = journal.resolve("local-scoped");
    Files.createDirectory(localJournal);
    Map<String, ObjectNode> alternateLocalResponses =
        expandedReference == null
            ? Map.of()
            : rebaseExpandedLocalResponses(scenario, localTaskRefs, expandedReference);
    if (localResponse != null) {
      assertThat(alternateLocalResponses).isEmpty();
      Map<String, ObjectNode> responses = new LinkedHashMap<>();
      localPrepared.forEach(
          (taskRef, prepared) -> responses.put(taskRef, localResponse.apply(prepared)));
      alternateLocalResponses = Map.copyOf(responses);
    }
    OntologyUseRoundResultSet localResults =
        new OntologyTaskExecutor(
                OntologyUsePersistenceP09Test.config(
                    localJournal,
                    new LocalProvider(localPrepared, alternateLocalResponses),
                    run("local-scoped"),
                    profile))
            .executeUses(new ArrayList<>(localPrepared.values()), "ontologySingleEntry");
    assertThat(localResults.outcomes())
        .extracting(OntologyUseJobOutcome::taskRef)
        .containsExactlyElementsOf(localTaskRefs);
    assertThat(localResults.outcomes())
        .allSatisfy(
            outcome ->
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
    ModulePublicationReference localCheckpoint =
        new org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointPublisher(modules)
            .withSemanticPublication(semantic)
            .publishScopedLocal(
                run("local-scoped-publication"),
                controls,
                step05.stepReference(),
                step05.sourceBasis(),
                scenario.manifest(),
                scenario.fixture().materials(),
                localResults,
                selection,
                List.of(),
                finalTaskRefs,
                null,
                profile,
                localPrepared);
    OntologyUseCheckpoint reopenedLocal =
        new OntologyCheckpointReader(modules, steps)
            .reopenUses(localCheckpoint, step05.sourceBasis());
    assertThat(reopenedLocal.verifiedScopedSelection().stageTaskRefs())
        .containsExactlyElementsOf(localTaskRefs);
    assertThat(reopenedLocal.verifiedCheckpointReceipt().moduleVersion()).isEqualTo(semantic ? "ontology-use-readings-from-saved-materials" : "v4");
    assertThat(reopenedLocal.verifiedEvidenceReceipt()).isNotNull();
    assertThat(reopenedLocal.publishedOutcomes())
        .allSatisfy(
            outcome ->
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
    Map<String, OntologyUsePublishedOutcome> localByRef = new LinkedHashMap<>();
    reopenedLocal
        .publishedOutcomes()
        .forEach(outcome -> localByRef.put(outcome.taskRef(), outcome));
    for (String referenceRef : referenceTaskRefs) {
      UseTaskManifest.Task reference = scenario.manifest().task(referenceRef);
      if (!"SOURCE_SELECTION".equals(reference.recipe().path("kindVariant").asText())) continue;
      if (reference.recipe().path("selectionKey").asText().equals(ownerlessSelectionKey)) {
        assertThat(reference.recipe().path("currentOwnerUseRefs")).isEmpty();
        continue;
      }
      JsonNode ownerUses = reference.recipe().path("currentOwnerUseRefs");
      assertThat(ownerUses.size()).isEqualTo(1);
      String ownerUse = ownerUses.path(0).asText();
      List<String> owners =
          localTaskRefs.stream()
              .filter(ref -> scenario.manifest().task(ref).useRefs().contains(ownerUse))
              .toList();
      assertThat(owners).hasSize(1);
      OntologyUsePublishedOutcome owner = localByRef.get(owners.get(0));
      assertThat(owner).isNotNull();
      String selectionKey = reference.recipe().path("selectionKey").asText();
      String observationPath =
          "/sourceObservations/" + selectionKey.replace("~", "~0").replace("/", "~1");
      List<String> inputSelectionKeys =
          OntologyUseP06Fixture.selectionKeys(localPrepared.get(owner.taskRef()).packet().input());
      List<String> responseObservationKeys = new ArrayList<>();
      owner
          .response()
          .ifPresent(
              value ->
                  value
                      .toJson()
                      .path("sourceObservations")
                      .fieldNames()
                      .forEachRemaining(responseObservationKeys::add));
      boolean admitted = false;
      for (JsonNode value : owner.validation().path("validReferenceCatalog")) {
        if (owner.taskRef().equals(value.path("taskRef").asText())
            && "sourceObservations".equals(value.path("category").asText())
            && observationPath.equals(value.path("path").asText())) admitted = true;
      }
      assertThat(admitted)
          .as(
              "SOURCE prerequisite local=%s key=%s inputSelectionKeys=%s responseObservationKeys=%s validReferences=%s isolated=%s diagnostics=%s observation=%s",
              owner.taskRef(),
              selectionKey,
              inputSelectionKeys,
              responseObservationKeys,
              owner.validation().path("validReferenceCatalog"),
              owner.validation().path("isolatedRecords"),
              owner.validation().path("diagnostics"),
              owner
                  .response()
                  .map(value -> value.toJson().path("sourceObservations").path(selectionKey))
                  .orElse(null))
          .isTrue();
    }
    Map<String, OntologyUsePrerequisites.Snapshot> snapshots = snapshots(reopenedLocal);
    assertThat(snapshots.keySet()).containsExactlyElementsOf(localTaskRefs);
    return new ScopedCase(
        step05,
        scenario,
        scenario.manifest(),
        selection,
        finalTaskRefs,
        localTaskRefs,
        referenceTaskRefs,
        localResults,
        localPrepared,
        localCheckpoint,
        snapshots);
  }

  private static Map<String, ObjectNode> rebaseExpandedLocalResponses(
      OntologyUsePersistenceP09Test.Scenario scenario,
      List<String> localTaskRefs,
      OntologyScopedRelationRequestTest.ReferenceCase expandedReference) {
    Map<String, String> taskRefRebase = new LinkedHashMap<>();
    for (OntologyUsePrerequisites.Snapshot snapshot :
        expandedReference.prerequisites().snapshots()) {
      UseTaskManifest.Task originalTask = expandedReference.manifest().task(snapshot.taskRef());
      List<UseTaskManifest.Task> matches =
          scenario.manifest().tasks().stream()
              .filter(task -> task.kind() == OntologyUseKind.LOCAL)
              .filter(task -> task.entryIds().equals(originalTask.entryIds()))
              .filter(task -> task.useRefs().equals(originalTask.useRefs()))
              .filter(
                  task ->
                      task.recipe()
                          .path("currentUseRef")
                          .asText()
                          .equals(originalTask.recipe().path("currentUseRef").asText()))
              .toList();
      assertThat(matches)
          .as(
              "one P09 LOCAL task must correspond to expanded SOURCE fixture %s",
              snapshot.taskRef())
          .hasSize(1);
      taskRefRebase.put(snapshot.taskRef(), matches.get(0).taskRef());
    }

    Map<String, ObjectNode> responses = new LinkedHashMap<>();
    for (Map.Entry<String, String> entry : taskRefRebase.entrySet()) {
      if (!localTaskRefs.contains(entry.getValue())) continue;
      OntologyUsePrerequisites.Snapshot snapshot =
          expandedReference.prerequisites().snapshots().stream()
              .filter(value -> value.taskRef().equals(entry.getKey()))
              .findFirst()
              .orElseThrow();
      responses.put(entry.getValue(), replaceTaskRefs(snapshot.response().toJson(), taskRefRebase));
    }
    assertThat(responses).isNotEmpty();
    return Map.copyOf(responses);
  }

  private static ObjectNode replaceTaskRefs(ObjectNode value, Map<String, String> taskRefRebase) {
    replaceTaskRefs((JsonNode) value, taskRefRebase);
    return value;
  }

  private static void replaceTaskRefs(JsonNode value, Map<String, String> taskRefRebase) {
    if (value instanceof ObjectNode object) {
      List<Map.Entry<String, JsonNode>> entries = new ArrayList<>();
      object.fields().forEachRemaining(entries::add);
      for (Map.Entry<String, JsonNode> entry : entries) {
        JsonNode child = entry.getValue();
        if (child.isTextual() && taskRefRebase.containsKey(child.asText())) {
          object.put(entry.getKey(), taskRefRebase.get(child.asText()));
        } else {
          replaceTaskRefs(child, taskRefRebase);
        }
      }
    } else if (value instanceof ArrayNode array) {
      array.forEach(child -> replaceTaskRefs(child, taskRefRebase));
    }
  }

  static Map<String, PreparedOntologyUseRequest> prepareReferences(
      ScopedCase scoped,
      OntologyProfile profile,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns) {
    String scopeReceiptSha256 = canonicalSha256(scoped.selection().receipt());
    String finalTaskRefsSha256 = canonicalSha256(stringArray(scoped.finalTaskRefs()));
    Map<String, PreparedOntologyUseRequest> result = new LinkedHashMap<>();
    OntologyRequestFactory factory = new OntologyRequestFactory();
    for (String taskRef : scoped.referenceTaskRefs()) {
      result.put(
          taskRef,
          factory.prepareScopedRelationUse(
              scoped.scenario().manifest(),
              taskRef,
              scoped.scenario().fixture().corpus(),
              scoped.scenario().fixture().materials(),
              prerequisitesFor(scoped, taskRef),
              profile,
              OntologyUsePersistenceP09Test.actualIdentity(),
              scopeReceiptSha256,
              finalTaskRefsSha256,
              OntologyUseKind.REFERENCE,
              REFERENCE_PROTOCOL,
              prerequisiteRuns));
    }
    return result;
  }

  static OntologyUsePrerequisites prerequisitesFor(ScopedCase scoped, String taskRef) {
    UseTaskManifest.Task task = scoped.manifest().task(taskRef);
    assertThat(task.kind()).isEqualTo(OntologyUseKind.REFERENCE);
    assertThat(task.dependencyTaskRefs()).isNotEmpty();
    assertThat(task.dependencyTaskRefs())
        .allSatisfy(ref -> assertThat(scoped.localSnapshots()).containsKey(ref));
    return OntologyUsePrerequisites.of(
        task.dependencyTaskRefs().stream().map(scoped.localSnapshots()::get).toList());
  }

  private static Map<String, OntologyUsePrerequisites.Snapshot> snapshots(
      OntologyUseCheckpoint checkpoint) {
    Map<String, OntologyUsePrerequisites.Snapshot> result = new LinkedHashMap<>();
    for (OntologyUsePublishedOutcome outcome : checkpoint.publishedOutcomes()) {
      if (outcome.kind() != OntologyUseKind.LOCAL
          || outcome.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY) {
        continue;
      }
      OntologyUseResponse response = outcome.response().orElseThrow();
      ObjectNode validation = outcome.validation();
      List<OntologyRecordRef> validReferences = new ArrayList<>();
      for (JsonNode value : validation.path("validReferenceCatalog")) {
        validReferences.add(
            new OntologyRecordRef(
                value.path("taskRef").asText(),
                value.path("category").asText(),
                value.path("path").asText()));
      }
      validation.remove(
          List.of(
              "structureValid",
              "contractComplete",
              "semanticReviewState",
              "validReferenceCatalog",
              "admission"));
      result.put(
          outcome.taskRef(),
          new OntologyUsePrerequisites.Snapshot(
              outcome.taskRef(), outcome.kind(), response, validation, validReferences));
    }
    return result;
  }

  static OntologyRunInputs.PrerequisiteRun prerequisiteRun(ScopedCase scoped) {
    return prerequisiteRun(scoped, scoped.localCheckpoint());
  }

  private static OntologyRunInputs.PrerequisiteRun prerequisiteRun(
      ScopedCase scoped, ModulePublicationReference checkpoint) {
    AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) checkpoint.address();
    return new OntologyRunInputs.PrerequisiteRun(
        address.runId(),
        checkpoint,
        scoped.manifest().sourceKey(),
        scoped.manifest().canonicalSha256(),
        canonicalSha256(stringArray(scoped.localTaskRefs())));
  }

  private static OntologyProfile profileWithInputLimit(OntologyProfile base, long limit) {
    return new OntologyProfile(
        base.excludedMethodKeys(),
        base.excludeConstructors(),
        base.excludedPathFragments(),
        base.ratioNumerator(),
        base.ratioDenominator(),
        base.minimumCommonFeatures(),
        base.maxSpecificFrequency(),
        limit,
        base.maxModelOutputBytes(),
        base.specificMethodPathFragments());
  }

  private static List<CanonicalModulePayload> reboundPrerequisitePayloads(
      ReopenedModulePublication original,
      OntologyRunInputs.PrerequisiteRun rebound,
      CanonicalModuleArtifactStore modules) {
    List<CanonicalModulePayload> result = new ArrayList<>();
    for (VerifiedCanonicalPayload payload : original.payloads()) {
      if (payload.descriptor().fileName().endsWith(".jsonl")) {
        List<ObjectNode> rows =
            OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8());
        rows.forEach(row -> replacePrerequisiteRuns(row, rebound));
        result.add(
            OntologyPublicationSupport.jsonlPayload(
                modules,
                payload.descriptor().fileName(),
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                rows));
      } else {
        ObjectNode content = (ObjectNode) CODEC.parseCanonical(payload.canonicalUtf8());
        content.remove("artifactId");
        content.remove("artifactType");
        replacePrerequisiteRuns(content, rebound);
        result.add(
            OntologyPublicationSupport.standalonePayload(
                modules,
                payload.descriptor().fileName(),
                payload.descriptor().artifactType(),
                payload.descriptor().schemaVersion(),
                content));
      }
    }
    ObjectNode catalog = payloadContent(result, OntologyCatalogPublisher.CATALOG_FILE);
    ObjectNode coverage = payloadContent(result, OntologyCatalogPublisher.COVERAGE_FILE);
    ObjectNode admission = payloadContent(result, OntologyCatalogPublisher.ADMISSION_FILE);
    ObjectNode selectedScope = (ObjectNode) coverage.path("selectedScope");
    ObjectNode scopeBinding = JSON.createObjectNode();
    scopeBinding.put("manifestSha256", catalog.path("manifestSha256").asText());
    scopeBinding.put("scopeReceiptSha256", selectedScope.path("scopeReceiptSha256").asText());
    scopeBinding.put("finalTaskRefsSha256", selectedScope.path("finalTaskRefsSha256").asText());
    scopeBinding.put("stageTaskRefsSha256", selectedScope.path("stageTaskRefsSha256").asText());
    scopeBinding.put("operation", catalog.path("operation").asText());
    scopeBinding.set("readingKind", catalog.path("readingKind").deepCopy());
    scopeBinding.put("stageKind", "REFERENCE");
    scopeBinding.set("prerequisiteRuns", catalog.path("prerequisiteRuns").deepCopy());
    admission.put("catalogSha256", canonicalSha256(catalog));
    admission.put("scopeSha256", canonicalSha256(scopeBinding));
    replacePayload(
        result,
        OntologyCatalogPublisher.ADMISSION_FILE,
        OntologyPublicationSupport.standalonePayload(
            modules,
            OntologyCatalogPublisher.ADMISSION_FILE,
            OntologyCatalogPublisher.ADMISSION_TYPE,
            "ontology-use-admission-v2",
            admission));
    result.sort(Comparator.comparing(CanonicalModulePayload::fileName));
    return result;
  }

  private static ObjectNode payloadContent(List<CanonicalModulePayload> payloads, String fileName) {
    CanonicalModulePayload payload =
        payloads.stream()
            .filter(value -> value.fileName().equals(fileName))
            .findFirst()
            .orElseThrow();
    ObjectNode content = (ObjectNode) CODEC.parseCanonical(payload.canonicalUtf8());
    content.remove("artifactId");
    content.remove("artifactType");
    return content;
  }

  private static void replacePayload(
      List<CanonicalModulePayload> payloads, String fileName, CanonicalModulePayload replacement) {
    for (int index = 0; index < payloads.size(); index++) {
      if (payloads.get(index).fileName().equals(fileName)) {
        payloads.set(index, replacement);
        return;
      }
    }
    throw new AssertionError("missing payload: " + fileName);
  }

  private static void replacePrerequisiteRuns(
      JsonNode node, OntologyRunInputs.PrerequisiteRun rebound) {
    if (node instanceof ObjectNode object) {
      if (object.has("prerequisiteRuns")) {
        ArrayNode values = JSON.createArrayNode();
        values.add(OntologyRuntimeCodec.prerequisiteRunsToJson(List.of(rebound)).get(0));
        object.set("prerequisiteRuns", values);
      }
      object.fields().forEachRemaining(entry -> replacePrerequisiteRuns(entry.getValue(), rebound));
    } else if (node instanceof ArrayNode array) {
      array.forEach(value -> replacePrerequisiteRuns(value, rebound));
    }
  }

  private static List<ArtifactReference> reboundUpstream(
      ReopenedModulePublication original,
      ReopenedModulePublication originalLocal,
      ReopenedModulePublication reboundLocal) {
    Set<String> oldLocalIds =
        new HashSet<>(
            originalLocal.receipt().payloadArtifacts().stream()
                .map(value -> value.artifactId().value())
                .toList());
    List<ArtifactReference> result = new ArrayList<>();
    for (ArtifactReference ref : original.receipt().upstreamArtifacts()) {
      if (!oldLocalIds.contains(ref.artifactId().value())) result.add(ref);
    }
    reboundLocal.receipt().payloadArtifacts().stream()
        .map(value -> new ArtifactReference(value.artifactId(), value.sha256()))
        .forEach(result::add);
    result.sort(
        Comparator.comparing((ArtifactReference ref) -> ref.artifactId().value())
            .thenComparing(ref -> ref.sha256().value()));
    return List.copyOf(result);
  }

  private static ObjectNode payloadObject(ReopenedModulePublication publication, String fileName) {
    return (ObjectNode)
        CODEC.parseCanonical(
            publication.payloads().stream()
                .filter(value -> value.descriptor().fileName().equals(fileName))
                .findFirst()
                .orElseThrow()
                .canonicalUtf8());
  }

  private static ArrayNode stringArray(List<String> values) {
    ArrayNode result = JSON.createArrayNode();
    values.forEach(result::add);
    return result;
  }

  private static String canonicalSha256(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static String targetRef(OntologyScopedCatalogCheckpoint checkpoint) {
    return checkpoint.publishedOutcomes().stream()
        .filter(outcome -> outcome.status() == OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY)
        .map(OntologyUsePublishedOutcome::taskRef)
        .findFirst()
        .orElseThrow();
  }

  private static ModelJobExecutionConfiguration config(
      Path journal, StructuredModelProvider provider, AnalysisRunId run, OntologyProfile profile) {
    return OntologyUsePersistenceP09Test.config(journal, provider, run, profile);
  }

  private static Path referenceJournal(Path parent, String name) throws Exception {
    Path result = parent.resolve(name);
    Files.createDirectory(result);
    return result;
  }

  private static AnalysisRunId run(String value) {
    return AnalysisRunId.parse("analysis-run:" + sha256(value));
  }

  private static String sha256(String value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  record ScopedCase(
      OntologyP09StorageFixture.Step05 step05,
      OntologyUsePersistenceP09Test.Scenario scenario,
      UseTaskManifest manifest,
      OntologyUseScopeSelection selection,
      List<String> finalTaskRefs,
      List<String> localTaskRefs,
      List<String> referenceTaskRefs,
      OntologyUseRoundResultSet localResults,
      Map<String, PreparedOntologyUseRequest> localPrepared,
      ModulePublicationReference localCheckpoint,
      Map<String, OntologyUsePrerequisites.Snapshot> localSnapshots) {}

  static final class LocalProvider implements StructuredModelProvider {
    private static final ModelRuntimeIdentityV1 RUNTIME =
        new ModelRuntimeIdentityV1("codex_subscription", "p09-fixture-model", "xhigh", "read-only");
    private final Map<String, PreparedOntologyUseRequest> preparedByTask;

    private final Map<String, ObjectNode> responseByTask;

    LocalProvider(Map<String, PreparedOntologyUseRequest> preparedByTask) {
      this(preparedByTask, Map.of());
    }

    LocalProvider(
        Map<String, PreparedOntologyUseRequest> preparedByTask,
        Map<String, ObjectNode> responseByTask) {
      this.preparedByTask = Map.copyOf(preparedByTask);
      this.responseByTask = Map.copyOf(responseByTask);
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      return generate(request, ignored -> {});
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request, Consumer<StructuredModelRawCapture> rawObserver) {
      PreparedOntologyUseRequest prepared = preparedByTask.get(request.taskId());
      if (prepared == null
          || !prepared.request().equals(request)
          || prepared.packet().task().kind() != OntologyUseKind.LOCAL) {
        throw new AssertionError(
            "LOCAL fixture request differs from its actual scoped preparation");
      }
      ObjectNode responseBody = responseByTask.get(request.taskId());
      if (responseBody == null) responseBody = OntologyUseP06Fixture.validResponse(prepared);
      ImmutableBytes response = CODEC.encodeCanonical(responseBody);
      rawObserver.accept(StructuredModelRawCapture.fromActual(response));
      return new StructuredModelResponse(response, RUNTIME);
    }
  }

  static final class ReferenceProvider implements StructuredModelProvider {
    private static final ModelRuntimeIdentityV1 RUNTIME =
        new ModelRuntimeIdentityV1("codex_subscription", "p09-fixture-model", "xhigh", "read-only");
    private final Map<String, PreparedOntologyUseRequest> preparedByTask;
    private int calls;

    ReferenceProvider(Map<String, PreparedOntologyUseRequest> preparedByTask) {
      this.preparedByTask = Map.copyOf(preparedByTask);
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      return generate(request, ignored -> {});
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request, Consumer<StructuredModelRawCapture> rawObserver) {
      calls++;
      PreparedOntologyUseRequest prepared = preparedByTask.get(request.taskId());
      if (prepared == null || !prepared.request().equals(request)) {
        throw new AssertionError("R fixture request differs from its actual scoped preparation");
      }
      UseTaskManifest.Task task = prepared.packet().task();
      ObjectNode answer =
          switch (task.recipe().path("kindVariant").asText()) {
            case "SOURCE_SELECTION" ->
                OntologyScopedReferenceValidationTest.sourceResponse(prepared);
            case "GENERAL_LINK" ->
                OntologyScopedReferenceValidationTest.generalNoLinkResponseFromVisibleInput(
                    prepared);
            default -> throw new AssertionError("unsupported R fixture kindVariant");
          };
      ImmutableBytes response = CODEC.encodeCanonical(answer);
      rawObserver.accept(StructuredModelRawCapture.fromActual(response));
      return new StructuredModelResponse(response, RUNTIME);
    }

    int calls() {
      return calls;
    }
  }
}
