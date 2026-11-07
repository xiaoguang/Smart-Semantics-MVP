package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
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
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.runtime.OntologyRunInputs;

/** Direct RED coverage for a planner-recorded ownerless SOURCE_SELECTION reference. */
class OntologyScopedOwnerGapPersistenceTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String REFERENCE_PROTOCOL =
      "urn:sourceanalysis:ontology-reference-response-v2";
  private static final String BUSINESS_PROTOCOL =
      "urn:sourceanalysis:ontology-business-binding-response-v2";

  @TempDir Path temporaryDirectory;

  @Test
  void ownerlessSourceReferenceBlocksOnlyItsNativeDependentsAndReopensExactMixedStage()
      throws Exception {
    OntologyUseTaskPlannerTest.Fixture originalFixture = OntologyUseTestFixture.p03();
    UseTaskManifest originalManifest =
        OntologyUseTaskPlannerTest.planForTests(originalFixture);
    OwnerlessTarget target = findOwnerlessTarget(originalFixture, originalManifest);
    OntologyUseTaskPlannerTest.Fixture fixture = ownerlessFixture(originalFixture, target.selectionKey());
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    UseTaskManifest.Task plannedOwnerlessReference =
        sourceReference(manifest, target.selectionKey());

    assertOwnerlessRecipe(plannedOwnerlessReference);

    Path root = temporaryDirectory.resolve("ownerless-source-owner");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectories(storeRoot);
    Files.createDirectories(journal);
    CanonicalArtifactPolicyRegistry policies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);

    OntologyP09StorageFixture.Step05 step05;
    OntologyScopedReferencePersistenceTest.ScopedCase scoped;
    UseTaskManifest.Task ownerlessReference;
    List<String> selectedStageRefs;
    ModulePublicationReference mixedCheckpoint;
    RecordingProvider provider = new RecordingProvider();
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      scoped =
          OntologyScopedReferencePersistenceTest.prepareOwnerlessSourceLocalStage(
              root, journal, modules, steps, controls, policies, fixture, target.selectionKey());
      step05 = scoped.step05();
      ownerlessReference = sourceReference(scoped.manifest(), target.selectionKey());
      assertOwnerlessRecipe(ownerlessReference);

      List<String> finalTaskRefs = scoped.finalTaskRefs();
      List<String> computationRefs =
          finalTaskRefs.stream()
              .filter(ref -> scoped.manifest().task(ref).kind() == OntologyUseKind.COMPUTATION)
              .sorted()
              .toList();
      List<String> referenceRefs =
          finalTaskRefs.stream()
              .filter(ref -> scoped.manifest().task(ref).kind() == OntologyUseKind.REFERENCE)
              .sorted()
              .toList();
      List<String> businessRefs =
          finalTaskRefs.stream()
              .filter(ref -> scoped.manifest().task(ref).kind() == OntologyUseKind.BUSINESS_BINDING)
              .sorted()
              .toList();
      assertThat(computationRefs).as("selected C tasks").isNotEmpty();
      assertThat(referenceRefs).as("selected R tasks").contains(ownerlessReference.taskRef());
      assertThat(businessRefs).as("selected B tasks").isNotEmpty();

      List<String> dependentBusinessRefs =
          businessRefs.stream()
              .filter(
                  ref ->
                      scoped
                          .manifest()
                          .task(ref)
                          .dependencyTaskRefs()
                          .contains(ownerlessReference.taskRef()))
              .toList();
      assertThat(dependentBusinessRefs)
          .as("a real B must depend on the ownerless R")
          .isNotEmpty();
      String independentReferenceRef =
          referenceRefs.stream()
              .filter(ref -> !ref.equals(ownerlessReference.taskRef()))
              .filter(
                  ref ->
                      "SOURCE_SELECTION"
                          .equals(
                              scoped
                                  .manifest()
                                  .task(ref)
                                  .recipe()
                                  .path("kindVariant")
                                  .asText()))
              .filter(
                  ref ->
                      businessRefs.stream()
                          .anyMatch(
                              businessRef ->
                                  scoped
                                      .manifest()
                                      .task(businessRef)
                                      .dependencyTaskRefs()
                                      .contains(ref)))
              .findFirst()
              .orElseThrow(
                  () ->
                      new AssertionError(
                          "p03 must retain an independent SOURCE_SELECTION R/B branch"));
      assertThat(independentReferenceRef).isNotEqualTo(ownerlessReference.taskRef());
      assertThat(scoped.manifest().task(independentReferenceRef).recipe().path("gaps"))
          .noneMatch(gap -> "UNRESOLVED_SOURCE_OWNER".equals(gap.path("code").asText()));

      OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
      String scopeHash = canonicalSha256(scoped.selection().receipt());
      String finalHash = canonicalSha256(stringArray(finalTaskRefs));
      OntologyRunInputs.PrerequisiteRun localPrior =
          OntologyScopedReferencePersistenceTest.prerequisiteRun(scoped);
      List<OntologyRunInputs.PrerequisiteRun> localPriors = List.of(localPrior);
      OntologyRequestFactory factory = new OntologyRequestFactory();

      IllegalArgumentException ownerFailure =
          assertThrows(
              IllegalArgumentException.class,
              () ->
                  factory.prepareScopedRelationUse(
                      scoped.manifest(),
                      ownerlessReference.taskRef(),
                      scoped.scenario().fixture().corpus(),
                      scoped.scenario().fixture().materials(),
                      OntologyScopedReferencePersistenceTest.prerequisitesFor(
                          scoped, ownerlessReference.taskRef()),
                      profile,
                      OntologyUsePersistenceP09Test.actualIdentity(),
                      scopeHash,
                      finalHash,
                      OntologyUseKind.REFERENCE,
                      REFERENCE_PROTOCOL,
                      localPriors));
      assertThat(ownerFailure).hasMessage("UNRESOLVED_SOURCE_OWNER");
      assertThat(classify(ownerFailure, ownerlessReference))
          .isEqualTo("UNRESOLVED_SOURCE_OWNER");
      assertThat(classify(new IllegalArgumentException("UNRESOLVED_SOURCE_OWNER"),
              scoped.manifest().task(independentReferenceRef)))
          .isNull();

      assertPreparationMismatchGuards(
          originalFixture,
          originalManifest,
          fixture,
          scoped,
          ownerlessReference,
          profile,
          scopeHash,
          finalHash,
          localPriors,
          factory);

      Map<String, PreparedOntologyUseRequest> preparedByTask = new LinkedHashMap<>();
      Map<String, OntologyUsePrerequisites> prerequisitesByTask = new LinkedHashMap<>();
      Map<String, OntologyUsePrerequisites.Snapshot> snapshots =
          new LinkedHashMap<>(scoped.localSnapshots());
      Map<String, OntologyUseJobOutcome> outcomesByRef = new LinkedHashMap<>();

      for (String ref : computationRefs) {
        preparedByTask.put(
            ref,
            factory.prepareScopedComputationUse(
                scoped.manifest(),
                ref,
                scoped.scenario().fixture().corpus(),
                scoped.scenario().fixture().materials(),
                profile,
                OntologyUsePersistenceP09Test.actualIdentity(),
                scopeHash,
                finalHash,
                null,
                "urn:sourceanalysis:ontology-computation-response-v1"));
        prerequisitesByTask.put(ref, OntologyUsePrerequisites.none());
      }
      OntologyUseRoundResultSet computationResults =
          execute(
              journal.resolve("computation-scoped"),
              run("ownerless-computation"),
              profile,
              provider,
              preparedByTask,
              "ontologyEntryPair");
      assertSucceeded(computationResults, computationRefs);
      for (OntologyUseJobOutcome outcome : computationResults.outcomes()) {
        snapshots.put(outcome.taskRef(), outcome.snapshot().orElseThrow());
        outcomesByRef.put(outcome.taskRef(), outcome);
      }

      for (String ref : referenceRefs) {
        if (ref.equals(ownerlessReference.taskRef())) {
          outcomesByRef.put(
              ref,
              OntologyUseJobOutcome.blocked(
                  ref,
                  OntologyUseKind.REFERENCE,
                  "ontologyEntryPair",
                  "UNRESOLVED_SOURCE_OWNER"));
          continue;
        }
        OntologyUsePrerequisites prerequisites =
            OntologyScopedReferencePersistenceTest.prerequisitesFor(scoped, ref);
        prerequisitesByTask.put(ref, prerequisites);
        preparedByTask.put(
            ref,
            factory.prepareScopedRelationUse(
                scoped.manifest(),
                ref,
                scoped.scenario().fixture().corpus(),
                scoped.scenario().fixture().materials(),
                prerequisites,
                profile,
                OntologyUsePersistenceP09Test.actualIdentity(),
                scopeHash,
                finalHash,
                null,
                REFERENCE_PROTOCOL,
                localPriors));
      }
      Map<String, PreparedOntologyUseRequest> preparedReferences =
          new LinkedHashMap<>();
      referenceRefs.stream()
          .filter(ref -> !ref.equals(ownerlessReference.taskRef()))
          .forEach(ref -> preparedReferences.put(ref, preparedByTask.get(ref)));
      OntologyUseRoundResultSet referenceResults =
          execute(
              journal.resolve("reference-scoped"),
              run("ownerless-reference"),
              profile,
              provider,
              preparedReferences,
              "ontologyEntryPair");
      assertSucceeded(
          referenceResults,
          referenceRefs.stream()
              .filter(ref -> !ref.equals(ownerlessReference.taskRef()))
              .toList());
      for (OntologyUseJobOutcome outcome : referenceResults.outcomes()) {
        outcomesByRef.put(outcome.taskRef(), outcome);
        snapshots.put(outcome.taskRef(), outcome.snapshot().orElseThrow());
      }

      for (String ref : businessRefs) {
        UseTaskManifest.Task business = scoped.manifest().task(ref);
        if (business.dependencyTaskRefs().contains(ownerlessReference.taskRef())) {
          outcomesByRef.put(
              ref,
              OntologyUseJobOutcome.blocked(
                  ref,
                  OntologyUseKind.BUSINESS_BINDING,
                  "ontologyEntryPair",
                  "MISSING_REQUIRED_SOURCE"));
          continue;
        }
        List<OntologyUsePrerequisites.Snapshot> businessSnapshots =
            business.dependencyTaskRefs().stream().map(snapshots::get).toList();
        assertThat(businessSnapshots)
            .as("all non-ownerless B dependencies must be usable: %s", ref)
            .doesNotContainNull();
        List<OntologyUseJobOutcome> referenceOutcomes =
            business.dependencyTaskRefs().stream()
                .filter(dep -> scoped.manifest().task(dep).kind() == OntologyUseKind.REFERENCE)
                .map(outcomesByRef::get)
                .toList();
        OntologyUsePrerequisites prerequisites =
            OntologyUsePrerequisites.withReferenceEndpointProofs(
                businessSnapshots, referenceOutcomes);
        prerequisitesByTask.put(ref, prerequisites);
        preparedByTask.put(
            ref,
            factory.prepareScopedRelationUse(
                scoped.manifest(),
                ref,
                scoped.scenario().fixture().corpus(),
                scoped.scenario().fixture().materials(),
                prerequisites,
                profile,
                OntologyUsePersistenceP09Test.actualIdentity(),
                scopeHash,
                finalHash,
                null,
                BUSINESS_PROTOCOL,
                localPriors));
      }
      Map<String, PreparedOntologyUseRequest> preparedBusinesses = new LinkedHashMap<>();
      businessRefs.stream()
          .filter(ref -> !outcomesByRef.containsKey(ref))
          .forEach(ref -> preparedBusinesses.put(ref, preparedByTask.get(ref)));
      OntologyUseRoundResultSet businessResults =
          execute(
              journal.resolve("business-scoped"),
              run("ownerless-business"),
              profile,
              provider,
              preparedBusinesses,
              "ontologyEntryPair");
      assertSucceeded(
          businessResults,
          businessRefs.stream()
              .filter(ref -> !outcomesByRef.containsKey(ref))
              .toList());
      businessResults.outcomes().forEach(outcome -> outcomesByRef.put(outcome.taskRef(), outcome));

      List<String> stageRefs =
          finalTaskRefs.stream().filter(ref -> !scoped.manifest().task(ref).kind().equals(OntologyUseKind.LOCAL)).toList();
      selectedStageRefs = List.copyOf(stageRefs);
      assertThat(outcomesByRef.keySet()).containsExactlyInAnyOrderElementsOf(stageRefs);
      OntologyUseRoundResultSet mixedResults =
          new OntologyUseRoundResultSet(stageRefs.stream().map(outcomesByRef::get).toList());
      OntologyPublication publication =
          new OntologyCatalogPublisher(modules, steps, modules, controls)
              .publishScopedCatalog(
                  run("ownerless-mixed-catalog"),
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scoped.manifest(),
                  scoped.scenario().fixture().corpus(),
                  scoped.scenario().fixture().materials(),
                  mixedResults,
                  scoped.selection(),
                  List.of(),
                  finalTaskRefs,
                  null,
                  profile,
                  preparedByTask,
                  prerequisitesByTask,
                  localPriors);
      mixedCheckpoint = publication.checkpoint();
      assertThat(provider.requestTaskRefs()).doesNotContain(ownerlessReference.taskRef());
      assertThat(provider.requestTaskRefs()).doesNotContainAnyElementsOf(dependentBusinessRefs);

      assertThat(outcomesByRef.get(independentReferenceRef).status())
          .isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
      Map<String, OntologyUseJobOutcome> forgedByRef = new LinkedHashMap<>(outcomesByRef);
      forgedByRef.put(
          independentReferenceRef,
          OntologyUseJobOutcome.blocked(
              independentReferenceRef,
              OntologyUseKind.REFERENCE,
              "ontologyEntryPair",
              "UNRESOLVED_SOURCE_OWNER"));
      List<String> forgedDependentBusinessRefs =
          stageRefs.stream()
              .filter(ref -> scoped.manifest().task(ref).kind() == OntologyUseKind.BUSINESS_BINDING)
              .filter(
                  ref ->
                      scoped
                          .manifest()
                          .task(ref)
                          .dependencyTaskRefs()
                          .contains(independentReferenceRef))
              .toList();
      assertThat(forgedDependentBusinessRefs)
          .as("a real B must depend on the forged independent R")
          .isNotEmpty();
      for (String ref : forgedDependentBusinessRefs) {
        forgedByRef.put(
            ref,
            OntologyUseJobOutcome.blocked(
                ref,
                OntologyUseKind.BUSINESS_BINDING,
                "ontologyEntryPair",
                "MISSING_REQUIRED_SOURCE"));
      }
      OntologyUseRoundResultSet forgedResults =
          new OntologyUseRoundResultSet(stageRefs.stream().map(forgedByRef::get).toList());
      Map<String, PreparedOntologyUseRequest> forgedPreparedByTask =
          new LinkedHashMap<>(preparedByTask);
      Map<String, OntologyUsePrerequisites> forgedPrerequisitesByTask =
          new LinkedHashMap<>(prerequisitesByTask);
      forgedPreparedByTask.remove(independentReferenceRef);
      forgedPrerequisitesByTask.remove(independentReferenceRef);
      for (String ref : forgedDependentBusinessRefs) {
        forgedPreparedByTask.remove(ref);
        forgedPrerequisitesByTask.remove(ref);
      }
      assertThrows(
          IllegalArgumentException.class,
          () ->
              new OntologyCatalogPublisher(modules, steps, modules, controls)
                  .publishScopedCatalog(
                      run("ownerless-forged-independent-r"),
                      controls,
                      step05.stepReference(),
                      step05.sourceBasis(),
                      scoped.manifest(),
                      scoped.scenario().fixture().corpus(),
                      scoped.scenario().fixture().materials(),
                      forgedResults,
                      scoped.selection(),
                      List.of(),
                      finalTaskRefs,
                      null,
                      profile,
                      forgedPreparedByTask,
                      forgedPrerequisitesByTask,
                      localPriors));
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyScopedCatalogCheckpoint reopened =
          new OntologyCheckpointReader(modules, steps)
              .reopenScopedCatalog(mixedCheckpoint, step05.sourceBasis());
      List<String> stageRefs =
          reopened.verifiedScopedSelection().stageTaskRefs();
      assertThat(stageRefs).containsExactlyElementsOf(selectedStageRefs);
      assertThat(reopened.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(stageRefs);
      Map<String, OntologyUsePublishedOutcome> reopenedByRef = new LinkedHashMap<>();
      reopened.publishedOutcomes().forEach(outcome -> reopenedByRef.put(outcome.taskRef(), outcome));
      OntologyUsePublishedOutcome ownerless = reopenedByRef.get(ownerlessReference.taskRef());
      assertThat(ownerless.status())
          .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
      assertThat(ownerless.validation().path("diagnostics").path(0).path("code").asText())
          .isEqualTo("UNRESOLVED_SOURCE_OWNER");
      for (String ref : reopenedByRef.keySet()) {
        if (ref.equals(ownerlessReference.taskRef())) continue;
        UseTaskManifest.Task task = scoped.manifest().task(ref);
        if (task.kind() == OntologyUseKind.BUSINESS_BINDING
            && task.dependencyTaskRefs().contains(ownerlessReference.taskRef())) {
          assertThat(reopenedByRef.get(ref).status())
              .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
          assertThat(reopenedByRef.get(ref).validation().path("diagnostics").path(0).path("code").asText())
              .isEqualTo("MISSING_REQUIRED_SOURCE");
        } else {
          assertThat(reopenedByRef.get(ref).status())
              .isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
        }
      }
    }
  }

  private static OwnerlessTarget findOwnerlessTarget(
      OntologyUseTaskPlannerTest.Fixture fixture, UseTaskManifest manifest) {
    List<UseTaskManifest.Task> sourceReferences =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
            .toList();
    assertThat(sourceReferences).as("p03 SOURCE_SELECTION first batch").hasSize(2);
    for (UseTaskManifest.Task reference : sourceReferences) {
      String selectionKey = reference.recipe().path("selectionKey").asText();
      ObjectNode selection = selectionRow(fixture.materials().input(), selectionKey);
      if (selection.path("ownerUseRefs").size() != 1
          || selection.path("useRefs").size() == 0
          || reference.recipe().path("candidates").size() == 0) {
        continue;
      }
      boolean hasBusinessDependent =
          manifest.tasks().stream()
              .anyMatch(
                  task ->
                      task.kind() == OntologyUseKind.BUSINESS_BINDING
                          && reference.taskRef()
                              .equals(task.recipe().path("referenceTaskRef").asText()));
      if (hasBusinessDependent) return new OwnerlessTarget(selectionKey);
    }
    throw new AssertionError(
        "p03 must contain a SOURCE_SELECTION R with one owner, candidates, and a native B");
  }

  private static OntologyUseTaskPlannerTest.Fixture ownerlessFixture(
      OntologyUseTaskPlannerTest.Fixture base, String selectionKey) {
    ObjectNode input = base.materials().input();
    ObjectNode selection = selectionRow(input, selectionKey);
    ObjectNode before = selection.deepCopy();
    selection.withArray("ownerUseRefs").removeAll();
    selection.withArray("useRefs").removeAll();
    before.remove(List.of("ownerUseRefs", "useRefs"));
    ObjectNode after = selection.deepCopy();
    after.remove(List.of("ownerUseRefs", "useRefs"));
    assertThat(after).isEqualTo(before);
    return new OntologyUseTaskPlannerTest.Fixture(
        base.corpus(),
        new OntologyUseMaterials(
            base.materials().sourceKey(),
            input,
            base.materials().organizationReceipt(),
            base.materials().sourceMap()),
        base.oldPlan());
  }

  private static void assertPreparationMismatchGuards(
      OntologyUseTaskPlannerTest.Fixture originalFixture,
      UseTaskManifest originalManifest,
      OntologyUseTaskPlannerTest.Fixture ownerlessFixture,
      OntologyScopedReferencePersistenceTest.ScopedCase scoped,
      UseTaskManifest.Task ownerlessReference,
      OntologyProfile profile,
      String scopeHash,
      String finalHash,
      List<OntologyRunInputs.PrerequisiteRun> localPriors,
      OntologyRequestFactory factory) throws Exception {
    OntologyUseMaterials basisDrift =
        new OntologyUseMaterials(
            "drifted-source-basis",
            ownerlessFixture.materials().input(),
            ownerlessFixture.materials().organizationReceipt(),
            ownerlessFixture.materials().sourceMap());
    IllegalArgumentException sourceFailure =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                factory.prepareScopedRelationUse(
                    scoped.manifest(),
                    ownerlessReference.taskRef(),
                    scoped.scenario().fixture().corpus(),
                    basisDrift,
                    OntologyUsePrerequisites.none(),
                    profile,
                    OntologyUsePersistenceP09Test.actualIdentity(),
                    scopeHash,
                    finalHash,
                    OntologyUseKind.REFERENCE,
                    REFERENCE_PROTOCOL,
                    localPriors));
    assertThat(sourceFailure).hasMessageStartingWith("SOURCE_BASIS_MISMATCH:");
    assertThat(classify(sourceFailure, ownerlessReference)).isNull();

    ObjectNode materialDriftInput = scoped.scenario().fixture().materials().input();
    materialDriftInput
        .withArray("technicalGaps")
        .addObject()
        .put("code", "TEST_MATERIAL_DRIFT");
    OntologyUseMaterials materialDrift =
        new OntologyUseMaterials(
            scoped.scenario().fixture().materials().sourceKey(),
            materialDriftInput,
            scoped.scenario().fixture().materials().organizationReceipt(),
            scoped.scenario().fixture().materials().sourceMap());
    IllegalArgumentException materialFailure =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                factory.prepareScopedRelationUse(
                    scoped.manifest(),
                    ownerlessReference.taskRef(),
                    scoped.scenario().fixture().corpus(),
                    materialDrift,
                    OntologyUsePrerequisites.none(),
                    profile,
                    OntologyUsePersistenceP09Test.actualIdentity(),
                    scopeHash,
                    finalHash,
                    OntologyUseKind.REFERENCE,
                    REFERENCE_PROTOCOL,
                    localPriors));
    assertThat(materialFailure).hasMessageStartingWith("MATERIAL_FINGERPRINT_MISMATCH:");
    assertThat(classify(materialFailure, ownerlessReference)).isNull();

    IllegalArgumentException manifestFailure =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                factory.prepareScopedRelationUse(
                    originalManifest,
                    ownerlessReference.taskRef(),
                    originalFixture.corpus(),
                    originalFixture.materials(),
                    OntologyUsePrerequisites.none(),
                    profile,
                    OntologyUsePersistenceP09Test.actualIdentity(),
                    scopeHash,
                    finalHash,
                    OntologyUseKind.REFERENCE,
                    REFERENCE_PROTOCOL,
                    localPriors));
    assertThat(manifestFailure)
        .hasMessage("unknown use task reference: " + ownerlessReference.taskRef());
    assertThat(classify(manifestFailure, ownerlessReference)).isNull();
  }

  private static UseTaskManifest.Task sourceReference(UseTaskManifest manifest, String selectionKey) {
    return manifest.tasks().stream()
        .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
        .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
        .filter(task -> selectionKey.equals(task.recipe().path("selectionKey").asText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing SOURCE_SELECTION reference: " + selectionKey));
  }

  private static void assertOwnerlessRecipe(UseTaskManifest.Task reference) {
    assertThat(reference.recipe().path("currentOwnerUseRefs")).isEmpty();
    assertThat(reference.recipe().path("candidates").isArray()).isTrue();
    assertThat(reference.recipe().path("candidates")).isNotEmpty();
    assertThat(reference.recipe().path("gaps"))
        .anySatisfy(
            gap ->
                assertThat(gap)
                    .isEqualTo(
                        JSON.createObjectNode()
                            .put("code", "UNRESOLVED_SOURCE_OWNER")
                            .put(
                                "detail",
                                "The saved source selection has no exact root owner.")));
  }

  private static ObjectNode selectionRow(ObjectNode input, String selectionKey) {
    for (JsonNode row : input.path("selectionInventory")) {
      if (selectionKey.equals(row.path("selectionKey").asText())) return (ObjectNode) row;
    }
    throw new AssertionError("missing selectionInventory row: " + selectionKey);
  }

  private static String classify(IllegalArgumentException failure, UseTaskManifest.Task task)
      throws Exception {
    Method method =
        Class.forName("org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor")
            .getDeclaredMethod("localPreparationBlockCode", IllegalArgumentException.class, UseTaskManifest.Task.class);
    method.setAccessible(true);
    try {
      return (String) method.invoke(null, failure, task);
    } catch (InvocationTargetException invocation) {
      Throwable cause = invocation.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static OntologyUseRoundResultSet execute(
      Path journal,
      AnalysisRunId run,
      OntologyProfile profile,
      RecordingProvider provider,
      Map<String, PreparedOntologyUseRequest> prepared,
      String phase)
      throws Exception {
    Files.createDirectories(journal);
    provider.register(prepared);
    return new OntologyTaskExecutor(
            OntologyUsePersistenceP09Test.config(journal, provider, run, profile))
        .executeUses(new ArrayList<>(prepared.values()), phase);
  }

  private static void assertSucceeded(
      OntologyUseRoundResultSet results, List<String> expectedRefs) {
    assertThat(results.outcomes())
        .extracting(OntologyUseJobOutcome::taskRef)
        .containsExactlyElementsOf(expectedRefs);
    assertThat(results.outcomes())
        .allSatisfy(
            outcome ->
                assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
  }

  private static ArrayNode stringArray(List<String> values) {
    ArrayNode result = JSON.createArrayNode();
    values.forEach(result::add);
    return result;
  }

  private static String canonicalSha256(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(
        CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static AnalysisRunId run(String value) {
    try {
      return AnalysisRunId.parse("analysis-run:" + sha256(value));
    } catch (RuntimeException failure) {
      throw new AssertionError(failure);
    }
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

  private record OwnerlessTarget(String selectionKey) {}

  private static final class RecordingProvider implements StructuredModelProvider {
    private static final ModelRuntimeIdentityV1 RUNTIME =
        new ModelRuntimeIdentityV1("codex_subscription", "p09-fixture-model", "xhigh", "read-only");
    private final Map<String, PreparedOntologyUseRequest> preparedByTask = new LinkedHashMap<>();
    private final Set<String> requestTaskRefs = new LinkedHashSet<>();

    void register(Map<String, PreparedOntologyUseRequest> prepared) {
      prepared.forEach(
          (taskRef, request) -> {
            if (preparedByTask.put(taskRef, request) != null) {
              throw new AssertionError("duplicate scripted task registration: " + taskRef);
            }
          });
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      return generate(request, ignored -> {});
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request, Consumer<StructuredModelRawCapture> rawObserver) {
      requestTaskRefs.add(request.taskId());
      PreparedOntologyUseRequest prepared = preparedByTask.get(request.taskId());
      if (prepared == null || !prepared.request().equals(request)) {
        throw new AssertionError("scripted request differs from its prepared task: " + request.taskId());
      }
      ObjectNode responseBody =
          switch (prepared.packet().task().kind()) {
            case COMPUTATION -> OntologyUseP06Fixture.validResponse(prepared);
            case REFERENCE ->
                switch (prepared.packet().input().path("task").path("kindVariant").asText()) {
                  case "SOURCE_SELECTION" ->
                      OntologyScopedReferenceValidationTest.sourceResponse(prepared);
                  case "GENERAL_LINK" ->
                      OntologyScopedReferenceValidationTest.generalNoLinkResponseFromVisibleInput(prepared);
                  default -> throw new AssertionError("unsupported reference fixture variant");
                };
            case BUSINESS_BINDING -> OntologyScopedBindingValidationTest.businessV2Response(prepared);
            default -> throw new AssertionError("unsupported scoped fixture kind");
          };
      ImmutableBytes response = CODEC.encodeCanonical(responseBody);
      rawObserver.accept(StructuredModelRawCapture.fromActual(response));
      return new StructuredModelResponse(response, RUNTIME);
    }

    Set<String> requestTaskRefs() {
      return Set.copyOf(requestTaskRefs);
    }
  }
}
