package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedCatalogCheckpoint;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.runtime.OntologyRunInputs;

/** Real Planner counterexample for a GENERAL_LINK with only one residual endpoint side. */
class OntologyScopedSingleSidedGeneralLinkGapTest {
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String REFERENCE_PROTOCOL =
      "urn:sourceanalysis:ontology-reference-response-v2";
  private static final String BUSINESS_PROTOCOL =
      "urn:sourceanalysis:ontology-business-binding-response-v2";
  private static final String PAGE_PATH = "src/main/web/ReservationPage.vue";
  private static final String SECONDARY_PAGE_PATH =
      "src/main/web/ReservationPageSecondary.vue";
  private static final String RIGHT_SECONDARY_PAGE_PATH =
      "src/main/web/ReservationPageRightSecondary.vue";

  @TempDir Path temporaryDirectory;

  @Test
  void singleSidedUnresolvedPairBlocksOnlyItsNativeDependentsAndFreshReaderRejectsForgery()
      throws Exception {
    OntologyUseTaskPlannerTest.Fixture fixture = singleSidedFixture();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    OntologyTaskManifest.PairTask parent = actualPageBackendPair(fixture);

    List<UseTaskManifest.Task> generalReferences =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .filter(
                task ->
                    new LinkedHashSet<>(task.entryIds())
                        .equals(Set.of(parent.leftEntryId(), parent.rightEntryId())))
            .toList();
    assertThat(generalReferences)
        .as("the actual Planner must retain one fixed pair and one residual node")
        .hasSize(2);

    UseTaskManifest.Task fixedReference =
        generalReferences.stream()
            .filter(task -> task.recipe().path("leftUseRef").isTextual())
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("fixed PAGE_OPERATION GENERAL_LINK reference is absent"));
    UseTaskManifest.Task residualReference =
        generalReferences.stream()
            .filter(task -> task.recipe().path("unpairedLeftUseRefs").isArray())
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("single-sided UNRESOLVED_USE_PAIR reference is absent"));

    assertFixedPagePair(fixture, manifest, fixedReference, parent);
    assertSingleSidedResidual(fixture, manifest, residualReference, parent);
    // The frozen source-gap gate precedes LOCAL snapshot validation. Prove its exact code
    // without fabricating a successful LOCAL prerequisite for this preparation check.
    IllegalArgumentException directResidualFailure =
        assertThrows(
            IllegalArgumentException.class,
            () ->
                factoryForTests()
                    .prepareScopedRelationUse(
                        manifest,
                        residualReference.taskRef(),
                        fixture.corpus(),
                        fixture.materials(),
                        OntologyUsePrerequisites.none(),
                        OntologyUseTaskPlannerTest.profile(),
                        OntologyUsePersistenceP09Test.actualIdentity(),
                        "a".repeat(64),
                        "b".repeat(64),
                        OntologyUseKind.REFERENCE,
                        REFERENCE_PROTOCOL,
                        List.of()));
    assertThat(directResidualFailure).hasMessageStartingWith("UNRESOLVED_USE_PAIR:");
    assertThat(classify(directResidualFailure, residualReference, manifest, fixture.materials()))
        .isEqualTo("UNRESOLVED_USE_PAIR");
    assertOppositeSingleSidedResidualIsLocal();

    List<String> nativeDependents =
        manifest.tasks().stream()
            .filter(task -> task.dependencyTaskRefs().contains(residualReference.taskRef()))
            .map(UseTaskManifest.Task::taskRef)
            .toList();
    // generalLinkGapTask creates only R and LOCAL edges. A B is not a fictional fallback.
    assertThat(nativeDependents).isEmpty();

    OntologyScopedReferencePersistenceTest.ScopedCase scoped = prepareLocalStage(fixture);
    UseTaskManifest scopedManifest = scoped.manifest();
    UseTaskManifest.Task scopedFixed =
        scopedManifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> task.recipe().path("leftUseRef").isTextual())
            .filter(task -> task.entryIds().equals(fixedReference.entryIds()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("scoped fixed GENERAL_LINK reference is absent"));
    UseTaskManifest.Task scopedResidual =
        scopedManifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> task.recipe().path("unpairedLeftUseRefs").isArray())
            .filter(task -> task.entryIds().equals(residualReference.entryIds()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("scoped residual GENERAL_LINK reference is absent"));
    String scopedFixedRef = scopedFixed.taskRef();
    String scopedResidualRef = scopedResidual.taskRef();
    String scopedParentRef = findScopedParentRef(scopedManifest, scopedFixedRef, scopedResidualRef);
    OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
    String scopeHash = canonicalSha256(scoped.selection().receipt());
    List<String> finalTaskRefs = scopedManifest.expandLegacyRoots(List.of(scopedParentRef)).stream()
        .map(UseTaskManifest.Task::taskRef)
        .sorted()
        .toList();
    String finalHash = canonicalSha256(stringArray(finalTaskRefs));
    OntologyRunInputs.PrerequisiteRun localPrior =
        OntologyScopedReferencePersistenceTest.prerequisiteRun(scoped);
    List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns = List.of(localPrior);
    OntologyRequestFactory factory = new OntologyRequestFactory();

    Map<String, PreparedOntologyUseRequest> preparedByTask = new LinkedHashMap<>();
    Map<String, OntologyUsePrerequisites> prerequisitesByTask = new LinkedHashMap<>();
    Map<String, OntologyUsePrerequisites.Snapshot> snapshots =
        new LinkedHashMap<>(scoped.localSnapshots());
    Map<String, OntologyUseJobOutcome> outcomesByRef = new LinkedHashMap<>();
    List<String> selectedStageRefs =
        finalTaskRefs.stream()
            .filter(ref -> scopedManifest.task(ref).kind() != OntologyUseKind.LOCAL)
            .toList();
    List<String> computationRefs =
        selectedStageRefs.stream()
            .filter(ref -> scopedManifest.task(ref).kind() == OntologyUseKind.COMPUTATION)
            .toList();
    List<String> referenceRefs =
        selectedStageRefs.stream()
            .filter(ref -> scopedManifest.task(ref).kind() == OntologyUseKind.REFERENCE)
            .toList();
    List<String> businessRefs =
        selectedStageRefs.stream()
            .filter(ref -> scopedManifest.task(ref).kind() == OntologyUseKind.BUSINESS_BINDING)
            .toList();
    assertThat(computationRefs).as("the pair closure has a real C").isNotEmpty();
    assertThat(referenceRefs).as("the pair closure has real R tasks").contains(scopedFixedRef, scopedResidualRef);
    assertThat(businessRefs).as("the fixed pair has an independent B").isNotEmpty();
    assertThat(businessRefs)
        .anySatisfy(
            ref ->
                assertThat(scopedManifest.task(ref).dependencyTaskRefs())
                    .contains(scopedFixedRef)
                    .doesNotContain(scopedResidualRef));

    for (String ref : computationRefs) {
      PreparedOntologyUseRequest prepared =
          factory.prepareScopedComputationUse(
              scopedManifest,
              ref,
              scoped.scenario().fixture().corpus(),
              scoped.scenario().fixture().materials(),
              profile,
              OntologyUsePersistenceP09Test.actualIdentity(),
              scopeHash,
              finalHash,
              null,
              "urn:sourceanalysis:ontology-computation-response-v1");
      preparedByTask.put(ref, prepared);
      prerequisitesByTask.put(ref, OntologyUsePrerequisites.none());
    }

    RecordingProvider provider = new RecordingProvider(preparedByTask);
    OntologyUseRoundResultSet computationResults =
        execute(
            temporaryDirectory.resolve("computation-journal"),
            run("single-sided-computation"),
            profile,
            provider,
            new ArrayList<>(preparedByTask.values()),
            "ontologyEntryPair");
    assertThat(computationResults.outcomes())
        .extracting(OntologyUseJobOutcome::taskRef)
        .containsExactlyElementsOf(computationRefs);
    for (OntologyUseJobOutcome outcome : computationResults.outcomes()) {
      assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
      snapshots.put(outcome.taskRef(), outcome.snapshot().orElseThrow());
      outcomesByRef.put(outcome.taskRef(), outcome);
    }

    Map<String, PreparedOntologyUseRequest> preparedReferences = new LinkedHashMap<>();
    for (String ref : referenceRefs) {
      UseTaskManifest.Task task = scopedManifest.task(ref);
      OntologyUsePrerequisites prerequisites =
          OntologyScopedReferencePersistenceTest.prerequisitesFor(scoped, ref);
      if (ref.equals(scopedResidualRef)) {
        IllegalArgumentException residualFailure =
            assertThrows(
                IllegalArgumentException.class,
                () ->
                    factory.prepareScopedRelationUse(
                        scopedManifest,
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
                        prerequisiteRuns));
        assertThat(residualFailure).hasMessageStartingWith("UNRESOLVED_USE_PAIR:");
        assertThat(classify(residualFailure, task, scopedManifest, scoped.scenario().fixture().materials()))
            .isEqualTo("UNRESOLVED_USE_PAIR");
        outcomesByRef.put(
            ref,
            OntologyUseJobOutcome.blocked(
                ref,
                OntologyUseKind.REFERENCE,
                "ontologyEntryPair",
                "UNRESOLVED_USE_PAIR"));
        continue;
      }
      PreparedOntologyUseRequest prepared =
          factory.prepareScopedRelationUse(
              scopedManifest,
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
              prerequisiteRuns);
      preparedReferences.put(ref, prepared);
      preparedByTask.put(ref, prepared);
      prerequisitesByTask.put(ref, prerequisites);
    }
    // Reach the real single-sided preparation and task-local classification gate first.
    assertTwoSidedPositiveAndNegativeControls(factoryForTests());
    OntologyUseRoundResultSet referenceResults =
        execute(
            temporaryDirectory.resolve("reference-journal"),
            run("single-sided-reference"),
            profile,
            provider,
            new ArrayList<>(preparedReferences.values()),
            "ontologyEntryPair");
    assertThat(referenceResults.outcomes())
        .extracting(OntologyUseJobOutcome::taskRef)
        .containsExactlyElementsOf(
            referenceRefs.stream().filter(ref -> !ref.equals(scopedResidualRef)).toList());
    for (OntologyUseJobOutcome outcome : referenceResults.outcomes()) {
      assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
      snapshots.put(outcome.taskRef(), outcome.snapshot().orElseThrow());
      outcomesByRef.put(outcome.taskRef(), outcome);
    }

    Map<String, PreparedOntologyUseRequest> preparedBusinesses = new LinkedHashMap<>();
    for (String ref : businessRefs) {
      UseTaskManifest.Task task = scopedManifest.task(ref);
      boolean dependsOnResidual = task.dependencyTaskRefs().contains(scopedResidualRef);
      if (dependsOnResidual) {
        outcomesByRef.put(
            ref,
            OntologyUseJobOutcome.blocked(
                ref,
                OntologyUseKind.BUSINESS_BINDING,
                "ontologyEntryPair",
                "MISSING_REQUIRED_SOURCE"));
        continue;
      }
      List<OntologyUsePrerequisites.Snapshot> dependencySnapshots =
          task.dependencyTaskRefs().stream().map(snapshots::get).toList();
      assertThat(dependencySnapshots)
          .as("all actual C/R/B prerequisites must be present: " + ref)
          .doesNotContainNull();
      List<OntologyUseJobOutcome> referenceOutcomes =
          task.dependencyTaskRefs().stream()
              .filter(dep -> scopedManifest.task(dep).kind() == OntologyUseKind.REFERENCE)
              .map(outcomesByRef::get)
              .toList();
      OntologyUsePrerequisites prerequisites =
          OntologyUsePrerequisites.withReferenceEndpointProofs(
              dependencySnapshots, referenceOutcomes);
      PreparedOntologyUseRequest prepared =
          factory.prepareScopedRelationUse(
              scopedManifest,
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
              prerequisiteRuns);
      preparedBusinesses.put(ref, prepared);
      preparedByTask.put(ref, prepared);
      prerequisitesByTask.put(ref, prerequisites);
    }
    OntologyUseRoundResultSet businessResults =
        execute(
            temporaryDirectory.resolve("business-journal"),
            run("single-sided-business"),
            profile,
            provider,
            new ArrayList<>(preparedBusinesses.values()),
            "ontologyEntryPair");
    for (OntologyUseJobOutcome outcome : businessResults.outcomes()) {
      assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
      outcomesByRef.put(outcome.taskRef(), outcome);
    }

    assertThat(outcomesByRef.keySet()).containsExactlyInAnyOrderElementsOf(selectedStageRefs);
    assertThat(provider.requestTaskRefs()).doesNotContain(scopedResidualRef);
    assertThat(provider.requestTaskRefs()).contains(scopedFixedRef);

    // The independently authenticated LOCAL prerequisite was installed in this same store.
    Path storeRoot = temporaryDirectory.resolve("local-stage").resolve("store");
    CanonicalArtifactPolicyRegistry policies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    ModulePublicationReference checkpoint;
    ModulePublicationReference forgedCheckpoint;
    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyP09StorageFixture.Step05 step05 = scoped.step05();
      List<OntologyUseJobOutcome> stageOutcomes =
          selectedStageRefs.stream().map(outcomesByRef::get).toList();
      OntologyUseRoundResultSet mixedResults = new OntologyUseRoundResultSet(stageOutcomes);
      OntologyPublication publication =
          new OntologyCatalogPublisher(modules, steps, modules, controls)
              .publishScopedCatalog(
                  run("single-sided-mixed-catalog"),
                  controls,
                  step05.stepReference(),
                  step05.sourceBasis(),
                  scopedManifest,
                  scoped.scenario().fixture().corpus(),
                  scoped.scenario().fixture().materials(),
                  mixedResults,
                  scoped.selection(),
                  List.of(scopedParentRef),
                  finalTaskRefs,
                  null,
                  profile,
                  preparedByTask,
                  prerequisitesByTask,
                  prerequisiteRuns);
      checkpoint = publication.checkpoint();
      assertThat(publication.checkpoint()).isNotNull();
      assertThat(publication.catalog().path("readingKind").isNull()).isTrue();
      assertThat(publication.coverage().path("selectedScope").path("finalTaskRefs"))
          .isEqualTo(stringArray(finalTaskRefs));
      assertThat(publication.coverage().path("selectedScope").path("stageTaskRefs"))
          .isEqualTo(stringArray(selectedStageRefs));

      assertPublisherRejectsForgedResidualSignature(
          modules,
          steps,
          controls,
          step05,
          scoped,
          mixedResults,
          scopedParentRef,
          finalTaskRefs,
          profile,
          preparedByTask,
          prerequisitesByTask,
          prerequisiteRuns,
          scopedFixedRef);
      assertReaderRejectsForgedBlockedReason(scopedManifest, scopedFixed);
      forgedCheckpoint =
          installForgedResidualSignature(
              modules, publication.checkpoint(), scopedManifest, scopedFixedRef);
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyP09StorageFixture.Step05 step05 = scoped.step05();
      OntologyScopedCatalogCheckpoint reopened =
          new OntologyCheckpointReader(modules, steps)
              .reopenScopedCatalog(checkpoint, step05.sourceBasis());
      assertThat(reopened.verifiedScopedSelection().finalTaskRefs())
          .containsExactlyElementsOf(finalTaskRefs);
      assertThat(reopened.verifiedScopedSelection().stageTaskRefs())
          .containsExactlyElementsOf(selectedStageRefs);
      assertThat(reopened.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(selectedStageRefs);
      assertThat(reopened.publishedOutcomes())
          .filteredOn(outcome -> outcome.taskRef().equals(scopedResidualRef))
          .allSatisfy(
              outcome ->
                  assertThat(outcome.status())
                      .isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY));
      assertThatThrownBy(
              () ->
                  new OntologyCheckpointReader(modules, steps)
                      .reopenScopedCatalog(forgedCheckpoint, step05.sourceBasis()))
          .isInstanceOf(IllegalArgumentException.class)
          .satisfies(
              failure ->
                  assertThat(java.util.Arrays.stream(failure.getStackTrace())
                          .anyMatch(frame ->
                              frame.getClassName().equals(OntologyCheckpointReader.class.getName())
                                  && frame.getMethodName().equals("verifyMixedOutcomes")))
                      .as("the re-signed blocked row must reach the Reader reason gate")
                      .isTrue());
    }

    assertBasisAndMaterialGuards(
        fixture, manifest, fixedReference, factory, profile, OntologyUseTestFixture.p03());
  }

  private static void assertFixedPagePair(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task fixed,
      OntologyTaskManifest.PairTask parent) {
    ObjectNode recipe = fixed.recipe();
    String leftUse = recipe.path("leftUseRef").asText();
    String rightUse = recipe.path("rightUseRef").asText();
    assertThat(leftUse).isNotBlank();
    assertThat(rightUse).isNotBlank().isNotEqualTo(leftUse);
    assertThat(fixture.materials().use(leftUse).path("role").asText())
        .isEqualTo("PAGE_OPERATION");
    assertThat(fixture.materials().use(rightUse).path("role").asText())
        .isEqualTo("PAGE_OPERATION");
    assertThat(recipe.path("pairTaskRef").asText()).isEqualTo(parent.taskRef());
    assertThat(recipe.path("technicalCandidate").path("leftEntryId").asText())
        .isEqualTo(parent.leftEntryId());
    assertThat(recipe.path("technicalCandidate").path("rightEntryId").asText())
        .isEqualTo(parent.rightEntryId());
    assertThat(recipe.path("pairingClue").path("kind").asText())
        .isEqualTo("EXACT_PAGE_PATH");
    assertThat(recipe.path("pairingClue").path("pagePath").asText())
        .isEqualTo(PAGE_PATH);
    assertThat(fixed.useRefs()).containsExactlyInAnyOrder(leftUse, rightUse);
    assertThat(fixed.dependencyTaskRefs())
        .containsExactlyInAnyOrder(
            localTaskForUse(manifest, leftUse).taskRef(),
            localTaskForUse(manifest, rightUse).taskRef());
    assertThat(fixed.recipe().path("gaps").findValuesAsText("code"))
        .doesNotContain("UNRESOLVED_USE_PAIR");
  }

  private static void assertSingleSidedResidual(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task residual,
      OntologyTaskManifest.PairTask parent) {
    ObjectNode recipe = residual.recipe();
    List<String> left = textArray(recipe, "unpairedLeftUseRefs");
    JsonNode rightNode = recipe.path("unpairedRightUseRefs");
    assertThat(rightNode.isArray()).isTrue();
    assertThat(rightNode.size()).isZero();
    assertThat(left).isNotEmpty().doesNotHaveDuplicates();
    assertThat(residual.useRefs()).containsExactlyElementsOf(left);
    assertThat(recipe.path("pairTaskRef").asText()).isEqualTo(parent.taskRef());
    assertThat(recipe.path("leftUseRef").asText()).isEmpty();
    assertThat(recipe.path("rightUseRef").asText()).isEmpty();
    assertThat(recipe.path("pairingClue").isNull()).isTrue();
    assertThat(recipe.path("unpairedRightUseRefs")).isEqualTo(rightNode);
    assertThat(recipe.path("technicalCandidate").path("leftEntryId").asText())
        .isEqualTo(parent.leftEntryId());
    assertThat(recipe.path("technicalCandidate").path("rightEntryId").asText())
        .isEqualTo(parent.rightEntryId());
    JsonNode gap = null;
    for (JsonNode candidate : recipe.path("gaps")) {
      if ("UNRESOLVED_USE_PAIR".equals(candidate.path("code").asText())) {
        gap = candidate;
        break;
      }
    }
    assertThat(gap).isNotNull();
    if (gap == null) throw new AssertionError("UNRESOLVED_USE_PAIR gap is absent");
    assertThat(gap.path("detail").asText())
        .isEqualTo(
            "No exact PAGE_OPERATION use pair is available for the selected technical pair.");
    assertThat(textArray((ObjectNode) gap, "leftUseRefs")).containsExactlyElementsOf(left);
    assertThat(textArray((ObjectNode) gap, "rightUseRefs")).isEmpty();
    assertThat(recipe.path("unpairedLeftUseRefs")).isEqualTo(gap.path("leftUseRefs"));
    assertThat(recipe.path("unpairedRightUseRefs")).isEqualTo(gap.path("rightUseRefs"));
    assertThat(left)
        .allSatisfy(
            useRef -> {
              assertThat(fixture.materials().use(useRef).path("role").asText())
                  .isEqualTo("PAGE_OPERATION");
              assertThat(residual.dependencyTaskRefs())
                  .contains(localTaskForUse(manifest, useRef).taskRef());
            });
    assertThat(residual.recipe().path("gaps").findValuesAsText("code"))
        .contains("UNRESOLVED_USE_PAIR");
  }

  private static void assertOppositeSingleSidedResidualIsLocal() throws Exception {
    OntologyUseTaskPlannerTest.Fixture rightFixture = fixtureWithSecondary(false, true);
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(rightFixture);
    OntologyTaskManifest.PairTask parent = actualPageBackendPair(rightFixture);
    UseTaskManifest.Task residual = manifest.tasks().stream()
        .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
        .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
        .filter(task -> new LinkedHashSet<>(task.entryIds())
            .equals(Set.of(parent.leftEntryId(), parent.rightEntryId())))
        .filter(task -> task.recipe().path("unpairedRightUseRefs").isArray())
        .filter(task -> task.recipe().path("unpairedRightUseRefs").size() > 0)
        .findFirst().orElseThrow(() -> new AssertionError("right-only residual R is absent"));
    assertThat(textArray(residual.recipe(), "unpairedLeftUseRefs")).isEmpty();
    List<String> right = textArray(residual.recipe(), "unpairedRightUseRefs");
    assertThat(right).isNotEmpty();
    assertThat(residual.useRefs()).containsExactlyElementsOf(right);
    assertThat(residual.recipe().path("gaps").findValuesAsText("code"))
        .contains("UNRESOLVED_USE_PAIR");
    assertThat(right)
        .allSatisfy(ref -> assertThat(rightFixture.materials().use(ref).path("role").asText())
            .isEqualTo("PAGE_OPERATION"));
    IllegalArgumentException failure = assertThrows(IllegalArgumentException.class,
        () -> factoryForTests().prepareScopedRelationUse(
            manifest, residual.taskRef(), rightFixture.corpus(), rightFixture.materials(),
            OntologyUsePrerequisites.none(), OntologyUseTaskPlannerTest.profile(),
            OntologyUsePersistenceP09Test.actualIdentity(), "a".repeat(64), "b".repeat(64),
            OntologyUseKind.REFERENCE, REFERENCE_PROTOCOL, List.of()));
    assertThat(failure).hasMessageStartingWith("UNRESOLVED_USE_PAIR:");
    assertThat(classify(failure, residual, manifest, rightFixture.materials()))
        .isEqualTo("UNRESOLVED_USE_PAIR");
  }

  private static void assertPublisherRejectsForgedResidualSignature(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      OntologyP09StorageFixture.Step05 step05,
      OntologyScopedReferencePersistenceTest.ScopedCase scoped,
      OntologyUseRoundResultSet authenticResults,
      String parentTaskRef,
      List<String> finalTaskRefs,
      OntologyProfile profile,
      Map<String, PreparedOntologyUseRequest> preparedByTask,
      Map<String, OntologyUsePrerequisites> prerequisitesByTask,
      List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns,
      String fixedReferenceRef) {
    Set<String> dependentBusinesses = authenticResults.outcomes().stream()
        .filter(outcome -> outcome.kind() == OntologyUseKind.BUSINESS_BINDING)
        .map(OntologyUseJobOutcome::taskRef)
        .filter(ref -> scoped.manifest().task(ref).dependencyTaskRefs().contains(fixedReferenceRef))
        .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
    assertThat(dependentBusinesses).as("actual B dependents of the fixed R").isNotEmpty();
    List<OntologyUseJobOutcome> forgedOutcomes =
        authenticResults.outcomes().stream()
            .map(
                outcome ->
                    outcome.taskRef().equals(fixedReferenceRef)
                        ? OntologyUseJobOutcome.blocked(
                            fixedReferenceRef,
                            OntologyUseKind.REFERENCE,
                            "ontologyEntryPair",
                            "UNRESOLVED_USE_PAIR")
                        : dependentBusinesses.contains(outcome.taskRef())
                            ? OntologyUseJobOutcome.blocked(
                                outcome.taskRef(),
                                OntologyUseKind.BUSINESS_BINDING,
                                "ontologyEntryPair",
                                "MISSING_REQUIRED_SOURCE")
                        : outcome)
            .toList();
    Map<String, PreparedOntologyUseRequest> forgedPrepared = new LinkedHashMap<>(preparedByTask);
    forgedPrepared.remove(fixedReferenceRef);
    dependentBusinesses.forEach(forgedPrepared::remove);
    Map<String, OntologyUsePrerequisites> forgedPrerequisites =
        new LinkedHashMap<>(prerequisitesByTask);
    forgedPrerequisites.remove(fixedReferenceRef);
    dependentBusinesses.forEach(forgedPrerequisites::remove);
    assertThatThrownBy(
            () ->
                new OntologyCatalogPublisher(modules, steps, modules, controls)
                    .publishScopedCatalog(
                        run("single-sided-forged-r-signature"),
                        controls,
                        step05.stepReference(),
                        step05.sourceBasis(),
                        scoped.manifest(),
                        scoped.scenario().fixture().corpus(),
                        scoped.scenario().fixture().materials(),
                        new OntologyUseRoundResultSet(forgedOutcomes),
                        scoped.selection(),
                        List.of(parentTaskRef),
                        finalTaskRefs,
                        null,
                        profile,
                        forgedPrepared,
                        forgedPrerequisites,
                        prerequisiteRuns))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static void assertReaderRejectsForgedBlockedReason(
      UseTaskManifest manifest, UseTaskManifest.Task fixedReference) throws Exception {
    Method method = OntologyCheckpointReader.class.getDeclaredMethod(
        "scopedCatalogBlockedReasons", UseTaskManifest.class, UseTaskManifest.Task.class,
        boolean.class);
    method.setAccessible(true);
    @SuppressWarnings("unchecked")
    List<String> allowed = (List<String>) method.invoke(null, manifest, fixedReference, false);
    assertThat(allowed)
        .as("an independently valid fixed R cannot claim the single-sided residual code")
        .doesNotContain("UNRESOLVED_USE_PAIR");
    ObjectNode forgedBlocked = OntologyUsePublishedOutcome.from(
        OntologyUseJobOutcome.blocked(fixedReference.taskRef(), OntologyUseKind.REFERENCE,
            "ontologyEntryPair", "UNRESOLVED_USE_PAIR")).toJson();
    assertThat(allowed).noneSatisfy(reason ->
        assertThat(forgedBlocked).isEqualTo(OntologyUsePublishedOutcome.from(
            OntologyUseJobOutcome.blocked(fixedReference.taskRef(), OntologyUseKind.REFERENCE,
                "ontologyEntryPair", reason)).toJson()));
  }

  private static ModulePublicationReference installForgedResidualSignature(
      CanonicalModuleArtifactStore modules,
      ModulePublicationReference authenticCheckpoint,
      UseTaskManifest manifest,
      String referenceTaskRef) {
    ReopenedModulePublication original = modules.reopen(authenticCheckpoint);
    Set<String> dependentBusinesses = manifest.tasks().stream()
        .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
        .filter(task -> task.dependencyTaskRefs().contains(referenceTaskRef))
        .map(UseTaskManifest.Task::taskRef)
        .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
    assertThat(dependentBusinesses).as("real B dependents in forged Reader publication").isNotEmpty();
    List<CanonicalModulePayload> payloads = new ArrayList<>();
    for (var payload : original.payloads()) {
      var descriptor = payload.descriptor();
      boolean resultFile = OntologyCatalogPublisher.PAIR_RESULTS_FILE.equals(descriptor.fileName());
      boolean mapFile = OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(descriptor.fileName());
      if (!resultFile && !mapFile) {
        payloads.add(
            new CanonicalModulePayload(
                descriptor.fileName(),
                descriptor.artifactType(),
                descriptor.schemaVersion(),
                descriptor.artifactId(),
                descriptor.mediaType(),
                payload.canonicalUtf8()));
        continue;
      }
      List<ObjectNode> rows =
          OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8());
      Set<String> changed = new LinkedHashSet<>();
      for (ObjectNode row : rows) {
        String ref = resultFile ? row.path("outcome").path("taskRef").asText()
            : row.path("taskRef").asText();
        if (!referenceTaskRef.equals(ref) && !dependentBusinesses.contains(ref)) continue;
        if (resultFile) {
          OntologyUseKind kind = manifest.task(ref).kind();
          ObjectNode blocked = OntologyUsePublishedOutcome.from(
              OntologyUseJobOutcome.blocked(ref, kind, "ontologyEntryPair",
                  referenceTaskRef.equals(ref) ? "UNRESOLVED_USE_PAIR"
                      : "MISSING_REQUIRED_SOURCE")).toJson();
          row.set("outcome", blocked);
          row.put("outcomeSha256", OntologyPublicationSupport.sha256Hex(
              CODEC.encodeCanonical(blocked).copyToByteArray()));
          row.putNull("sourceMapSha256");
        } else {
          row.putNull("sourceMap");
          row.putNull("sourceMapSha256");
        }
        changed.add(ref);
      }
      assertThat(changed).as("forged R and actual B row in " + descriptor.fileName())
          .contains(referenceTaskRef).containsAll(dependentBusinesses);
      payloads.add(
          OntologyPublicationSupport.jsonlPayload(
              modules,
              descriptor.fileName(),
              resultFile ? OntologyCatalogPublisher.PAIR_RESULTS_TYPE
                  : OntologyCatalogPublisher.SOURCE_MAP_TYPE,
              resultFile ? "ontology-use-round-result-v2" : "ontology-use-source-map-v2",
              rows));
    }
    InstalledModulePublication installed =
        modules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    run("single-sided-forged-reader"),
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                original.receipt().moduleVersion(),
                original.receipt().upstreamArtifacts(),
                original.receipt().controls(),
                original.receipt().status(),
                original.receipt().gapRefs(),
                payloads));
    return installed.reference();
  }

  private static String classify(IllegalArgumentException failure, UseTaskManifest.Task task,
      UseTaskManifest manifest, OntologyUseMaterials materials)
      throws Exception {
    Method method =
        Class.forName("org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor")
            .getDeclaredMethod(
                "localPreparationBlockCode", IllegalArgumentException.class, UseTaskManifest.Task.class,
                UseTaskManifest.class, OntologyUseMaterials.class);
    method.setAccessible(true);
    try {
      return (String) method.invoke(null, failure, task, manifest, materials);
    } catch (InvocationTargetException invocation) {
      Throwable cause = invocation.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static void assertBasisAndMaterialGuards(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task fixed,
      OntologyRequestFactory factory,
      OntologyProfile profile,
      OntologyUseTaskPlannerTest.Fixture wrongBasis) {
    OntologyUsePrerequisites prerequisites = OntologyUsePrerequisites.none();
    assertThatThrownBy(
            () ->
                factory.prepareScopedRelationUse(
                    manifest,
                    fixed.taskRef(),
                    wrongBasis.corpus(),
                    wrongBasis.materials(),
                    prerequisites,
                    profile,
                    OntologyUsePersistenceP09Test.actualIdentity(),
                    "a".repeat(64),
                    "b".repeat(64),
                    OntologyUseKind.REFERENCE,
                    REFERENCE_PROTOCOL,
                    List.of()))
        .hasMessageContaining("SOURCE_BASIS_MISMATCH");

    ObjectNode changedInput = fixture.materials().input();
    changedInput.withArray("technicalGaps").addObject().put("code", "TEST_MATERIAL_DRIFT");
    OntologyUseMaterials changedMaterials =
        new OntologyUseMaterials(
            fixture.materials().sourceKey(),
            changedInput,
            fixture.materials().organizationReceipt(),
            fixture.materials().sourceMap());
    assertThatThrownBy(
            () ->
                factory.prepareScopedRelationUse(
                    manifest,
                    fixed.taskRef(),
                    fixture.corpus(),
                    changedMaterials,
                    prerequisites,
                    profile,
                    OntologyUsePersistenceP09Test.actualIdentity(),
                    "a".repeat(64),
                    "b".repeat(64),
                    OntologyUseKind.REFERENCE,
                    REFERENCE_PROTOCOL,
                    List.of()))
        .hasMessageContaining("MATERIAL_FINGERPRINT_MISMATCH");

    OntologyUsePrerequisites actualPrerequisites =
        localPrerequisitesFor(fixture, manifest, fixed);
    assertThatThrownBy(
            () ->
                factory.prepareScopedRelationUse(
                    manifest,
                    fixed.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    OntologyUsePrerequisites.none(),
                    profile,
                    OntologyUsePersistenceP09Test.actualIdentity(),
                    "a".repeat(64),
                    "b".repeat(64),
                    OntologyUseKind.REFERENCE,
                    REFERENCE_PROTOCOL,
                    List.of()))
        .hasMessageContaining("PREREQUISITE_SET_MISMATCH");
    assertThatThrownBy(
            () ->
                factory.prepareScopedRelationUse(
                    manifest,
                    fixed.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    actualPrerequisites,
                    profile,
                    OntologyUsePersistenceP09Test.actualIdentity(),
                    "not-a-scope-hash",
                    "b".repeat(64),
                    OntologyUseKind.REFERENCE,
                    REFERENCE_PROTOCOL,
                    List.of()))
        .hasMessageContaining("invalid scoped relation v2 request binding");
  }

  private static OntologyRequestFactory factoryForTests() {
    return new OntologyRequestFactory();
  }

  private static void assertTwoSidedPositiveAndNegativeControls(OntologyRequestFactory factory) {
    OntologyUseTaskPlannerTest.Fixture fixture = twoSidedFixture();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    OntologyTaskManifest.PairTask parent = actualPageBackendPair(fixture);
    List<UseTaskManifest.Task> residuals =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .filter(task -> task.recipe().path("unpairedLeftUseRefs").isArray())
            .filter(task -> task.recipe().path("unpairedRightUseRefs").isArray())
            .toList();
    assertThat(residuals).as("two-sided residual control").hasSize(1);
    UseTaskManifest.Task residual = residuals.get(0);
    List<String> left = textArray(residual.recipe(), "unpairedLeftUseRefs");
    List<String> right = textArray(residual.recipe(), "unpairedRightUseRefs");
    assertThat(left).isNotEmpty();
    assertThat(right).isNotEmpty();
    assertThat(new LinkedHashSet<>(left)).doesNotContainAnyElementsOf(right);
    assertThat(residual.useRefs()).containsExactlyInAnyOrderElementsOf(concat(left, right));
    assertThat(residual.recipe().path("pairTaskRef").asText()).isEqualTo(parent.taskRef());

    OntologyUsePrerequisites prerequisites = localPrerequisitesFor(fixture, manifest, residual);
    PreparedOntologyUseRequest prepared =
        factory.prepareScopedRelationUse(
            manifest,
            residual.taskRef(),
            fixture.corpus(),
            fixture.materials(),
            prerequisites,
            OntologyUseTaskPlannerTest.profile(),
            OntologyUsePersistenceP09Test.actualIdentity(),
            "c".repeat(64),
            "d".repeat(64),
            OntologyUseKind.REFERENCE,
            REFERENCE_PROTOCOL,
            List.of());
    assertThat(prepared.packet().task().taskRef()).isEqualTo(residual.taskRef());

    assertResidualMutationRejected(
        factory,
        fixture,
        manifest,
        residual,
        recipe -> recipe.withArray("unpairedLeftUseRefs").removeAll(),
        dependencies -> dependencies,
        "GENERAL_LINK_RESIDUAL_MEMBERSHIP_INVALID");
    assertResidualMutationRejected(
        factory,
        fixture,
        manifest,
        residual,
        recipe -> {
          ArrayNode values = recipe.withArray("unpairedRightUseRefs");
          values.insert(0, left.get(0));
        },
        dependencies -> dependencies,
        "GENERAL_LINK_RESIDUAL_MEMBERSHIP_INVALID");
    assertResidualMutationRejected(
        factory,
        fixture,
        manifest,
        residual,
        recipe ->
            recipe.with("technicalCandidate").put("leftEntryId", parent.rightEntryId()),
        dependencies -> dependencies,
        "GENERAL_LINK_RESIDUAL_MEMBERSHIP_INVALID");
    assertResidualMutationRejected(
        factory,
        fixture,
        manifest,
        residual,
        recipe -> {},
        dependencies -> dependencies.subList(0, Math.max(0, dependencies.size() - 1)),
        "GENERAL_LINK_RESIDUAL_MEMBERSHIP_INVALID");
    assertResidualMutationRejected(
        factory,
        fixture,
        manifest,
        residual,
        recipe -> {
          for (JsonNode gap : recipe.path("gaps")) {
            if ("UNRESOLVED_USE_PAIR".equals(gap.path("code").asText())) {
              ((ObjectNode) gap).withArray("leftUseRefs").removeAll();
            }
          }
        },
        dependencies -> dependencies,
        "GENERAL_LINK_RESIDUAL_MEMBERSHIP_INVALID");
    assertResidualMutationRejected(
        factory,
        fixture,
        manifest,
        residual,
        recipe -> {
          for (JsonNode gap : recipe.path("gaps")) {
            if ("UNRESOLVED_USE_PAIR".equals(gap.path("code").asText())) {
              ((ObjectNode) gap).put("detail", "forged detail");
            }
          }
        },
        dependencies -> dependencies,
        "GENERAL_LINK_RESIDUAL_MEMBERSHIP_INVALID");
  }

  private static void assertResidualMutationRejected(
      OntologyRequestFactory factory,
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task residual,
      Consumer<ObjectNode> recipeMutation,
      UnaryOperator<List<String>> dependenciesMutation,
      String code) {
    UseTaskManifest altered =
        alteredManifest(manifest, residual.taskRef(), recipeMutation, dependenciesMutation);
    UseTaskManifest.Task alteredResidual = altered.task(residualTaskRef(altered, residual));
    assertThatThrownBy(
            () ->
                factory.prepareScopedRelationUse(
                    altered,
                    alteredResidual.taskRef(),
                    fixture.corpus(),
                    fixture.materials(),
                    localPrerequisitesFor(fixture, altered, alteredResidual),
                    OntologyUseTaskPlannerTest.profile(),
                    OntologyUsePersistenceP09Test.actualIdentity(),
                    "c".repeat(64),
                    "d".repeat(64),
                    OntologyUseKind.REFERENCE,
                    REFERENCE_PROTOCOL,
                    List.of()))
        .hasMessageContaining(code);
  }

  private static String residualTaskRef(UseTaskManifest altered, UseTaskManifest.Task original) {
    return altered.tasks().stream()
        .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
        .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
        .filter(task -> task.recipe().path("unpairedLeftUseRefs").isArray())
        .filter(task -> task.recipe().path("pairTaskRef").asText().equals(original.recipe().path("pairTaskRef").asText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("altered residual task is absent"))
        .taskRef();
  }

  private static UseTaskManifest alteredManifest(
      UseTaskManifest original,
      String taskRef,
      Consumer<ObjectNode> recipeMutation,
      UnaryOperator<List<String>> dependenciesMutation) {
    Map<String, JsonNode> root = new LinkedHashMap<>();
    original.toJson().fields().forEachRemaining(field -> root.put(field.getKey(), field.getValue()));
    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    String replacementRef = null;
    for (UseTaskManifest.Task task : original.tasks()) {
      if (!task.taskRef().equals(taskRef)) {
        tasks.add(task);
        continue;
      }
      ObjectNode recipe = task.recipe();
      recipeMutation.accept(recipe);
      List<String> dependencies = dependenciesMutation.apply(new ArrayList<>(task.dependencyTaskRefs()));
      replacementRef =
          UseTaskManifest.taskRefFor(
              original.sourceKey(), task.kind(), task.entryIds(), task.useRefs(), recipe);
      tasks.add(
          new UseTaskManifest.Task(
              replacementRef, task.kind(), task.entryIds(), task.useRefs(), dependencies, recipe));
    }
    if (replacementRef == null) throw new AssertionError("mutation target is absent");
    return new UseTaskManifest(
        original.sourceKey(),
        original.materialFingerprint(),
        original.oldManifestFingerprint(),
        tasks,
        expansionMap((ArrayNode) root.get("singleTaskExpansions"), taskRef, replacementRef),
        expansionMap((ArrayNode) root.get("pairTaskExpansions"), taskRef, replacementRef));
  }

  private static Map<String, List<String>> expansionMap(
      ArrayNode values, String oldTaskRef, String newTaskRef) {
    Map<String, List<String>> result = new LinkedHashMap<>();
    for (JsonNode value : values) {
      List<String> refs = new ArrayList<>();
      for (JsonNode ref : value.path("taskRefs")) {
        refs.add(ref.asText().equals(oldTaskRef) ? newTaskRef : ref.asText());
      }
      result.put(value.path("oldTaskRef").asText(), refs);
    }
    return result;
  }

  private static OntologyUsePrerequisites localPrerequisitesFor(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      UseTaskManifest.Task task) {
    OntologyRequestFactory factory = new OntologyRequestFactory();
    List<OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    for (String dependencyRef : task.dependencyTaskRefs()) {
      UseTaskManifest.Task dependency = manifest.task(dependencyRef);
      PreparedOntologyUseRequest local =
          factory.prepareUse(
              manifest,
              dependencyRef,
              fixture.corpus(),
              fixture.materials(),
              OntologyUsePrerequisites.none(),
              OntologyUseTaskPlannerTest.profile(),
              OntologyUseTestFixture.executionIdentity());
      ObjectNode responseJson = OntologyUseP06Fixture.validResponse(local);
      OntologyUseValidationReport report =
          new OntologyResultValidator().validate(local, CODEC.encodeCanonical(responseJson));
      snapshots.add(report.snapshot().orElseThrow());
      assertThat(dependency.kind()).isEqualTo(OntologyUseKind.LOCAL);
    }
    return OntologyUsePrerequisites.of(snapshots);
  }

  private static List<String> concat(List<String> left, List<String> right) {
    List<String> result = new ArrayList<>(left);
    result.addAll(right);
    return result;
  }

  private OntologyScopedReferencePersistenceTest.ScopedCase prepareLocalStage(
      OntologyUseTaskPlannerTest.Fixture fixture) throws Exception {
    Path root = temporaryDirectory.resolve("local-stage");
    Path journal = root.resolve("single-sided-general-link");
    Files.createDirectories(root);
    Files.createDirectories(journal);
    CanonicalArtifactPolicyRegistry policies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    Path storeRoot = root.resolve("store");
    Files.createDirectories(storeRoot);
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      return OntologyScopedReferencePersistenceTest.prepareOwnerlessSourceLocalStage(
          root,
          journal,
          modules,
          steps,
          controls,
          policies,
          fixture,
          null,
          OntologyScopedSingleSidedGeneralLinkGapTest::localResponseWithRetainedQuote);
    }
  }

  private static ObjectNode localResponseWithRetainedQuote(PreparedOntologyUseRequest prepared) {
    ObjectNode response = OntologyUseP06Fixture.validResponse(prepared);
    String fullBody = OntologyUseP06Fixture.firstSourceBody(prepared);
    String sourceRef = OntologyUseP06Fixture.firstSourceRef(prepared);
    String bodyRef = null;
    for (JsonNode unit : prepared.packet().input().path("sourceUnits")) {
      if (sourceRef.equals(unit.path("unitRef").asText())) {
        bodyRef = unit.path("bodyRef").asText();
        break;
      }
    }
    assertThat(bodyRef).as("LOCAL evidence source has a frozen body").isNotBlank();
    String retainedQuote = null;
    for (JsonNode segment : prepared.packet().sourceMap().path("projectionSegments")) {
      if (!bodyRef.equals(segment.path("bodyRef").asText())) continue;
      int start = segment.path("projectedStartOffsetUtf16").asInt(-1);
      int length = segment.path("lengthUtf16").asInt(-1);
      if (start < 0 || length < 12 || start + length > fullBody.length()) continue;
      String candidate = fullBody.substring(start, start + length);
      if (!candidate.isBlank() && fullBody.indexOf(candidate) == fullBody.lastIndexOf(candidate)) {
        retainedQuote = candidate;
        break;
      }
    }
    assertThat(retainedQuote).as("one unique quote in a frozen physical projection segment").isNotBlank();
    replaceEvidenceQuote(response, fullBody, retainedQuote);
    return response;
  }

  private static void replaceEvidenceQuote(JsonNode node, String fullBody, String retainedQuote) {
    if (node instanceof ObjectNode object) {
      object.fields().forEachRemaining(entry -> {
        if ("quote".equals(entry.getKey()) && fullBody.equals(entry.getValue().asText())) {
          object.put("quote", retainedQuote);
        } else {
          replaceEvidenceQuote(entry.getValue(), fullBody, retainedQuote);
        }
      });
    } else if (node instanceof ArrayNode array) {
      array.forEach(value -> replaceEvidenceQuote(value, fullBody, retainedQuote));
    }
  }

  private static OntologyTaskManifest.PairTask actualPageBackendPair(
      OntologyUseTaskPlannerTest.Fixture fixture) {
    return fixture.oldPlan().pairs().stream()
        .filter(
            pair ->
                pair.leftEntryId().equals("scoped-relation-page-left")
                    && pair.rightEntryId().equals("scoped-relation-page-right"))
        .findFirst()
        .orElseThrow(() -> new AssertionError("actual page/backend pair is absent"));
  }

  private static UseTaskManifest.Task localTaskForUse(UseTaskManifest manifest, String useRef) {
    return manifest.tasks().stream()
        .filter(task -> task.kind() == OntologyUseKind.LOCAL)
        .filter(task -> useRef.equals(task.recipe().path("currentUseRef").asText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("LOCAL task is absent for use: " + useRef));
  }

  private static String findScopedParentRef(
      UseTaskManifest manifest, String fixedRef, String residualRef) {
    for (JsonNode expansion : manifest.toJson().path("pairTaskExpansions")) {
      List<String> refs = textArray((ObjectNode) expansion, "taskRefs");
      if (refs.contains(fixedRef) && refs.contains(residualRef)) {
        return expansion.path("oldTaskRef").asText();
      }
    }
    throw new AssertionError("scoped parent pair expansion is absent");
  }

  private static List<String> textArray(ObjectNode object, String field) {
    JsonNode value = object.path(field);
    assertThat(value.isArray()).as(field + " must be an array").isTrue();
    List<String> result = new ArrayList<>();
    for (JsonNode item : value) {
      assertThat(item.isTextual()).as(field + " item must be text").isTrue();
      result.add(item.asText());
    }
    return result;
  }

  private static OntologyUseTaskPlannerTest.Fixture singleSidedFixture() {
    return fixtureWithSecondary(false);
  }

  private static OntologyUseTaskPlannerTest.Fixture twoSidedFixture() {
    return fixtureWithSecondary(true);
  }

  private static OntologyUseTaskPlannerTest.Fixture fixtureWithSecondary(
      boolean addRightSecondary) {
    return fixtureWithSecondary(true, addRightSecondary);
  }

  private static OntologyUseTaskPlannerTest.Fixture fixtureWithSecondary(
      boolean addLeftSecondary, boolean addRightSecondary) {
    OntologyScopedRelationRequestTest.ReferenceCase base =
        OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    base.fixture().corpus().entries().forEach((entryId, value) -> entries.put(entryId, value));
    ObjectNode left = (ObjectNode) entries.get("scoped-relation-page-left");
    assertThat(left).isNotNull();
    if (addLeftSecondary) addSecondaryPageOperation(left, SECONDARY_PAGE_PATH);
    if (addRightSecondary) {
      ObjectNode right = (ObjectNode) entries.get("scoped-relation-page-right");
      assertThat(right).isNotNull();
      addSecondaryPageOperation(right, RIGHT_SECONDARY_PAGE_PATH);
    }
    String page = OntologyUseMaterialPreparationTest.actualProjectionPageText();
    Map<String, String> sourceTexts = new LinkedHashMap<>();
    sourceTexts.put(PAGE_PATH, page);
    if (addLeftSecondary) sourceTexts.put(SECONDARY_PAGE_PATH, page);
    if (addRightSecondary) sourceTexts.put(RIGHT_SECONDARY_PAGE_PATH, page);
    OntologySourceSupport support =
        OntologyUseMaterialPreparationTest.sourceSupport(
            sourceTexts, List.of());
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    entries.values().forEach(value -> ((ObjectNode) value).put("sourceKey", sourceKey));
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(sourceKey, entries).withSourceSupport(support);
    OntologyUseMaterials materials =
        OntologyUseMaterialPreparationTest.actualProjectionProjector().prepareUses(corpus);
    return new OntologyUseTaskPlannerTest.Fixture(
        corpus,
        materials,
        OntologyTaskPlanner.plan(corpus, OntologyUseTaskPlannerTest.profile()));
  }

  private static void addSecondaryPageOperation(ObjectNode entry, String secondaryPath) {
    ObjectNode frontend = (ObjectNode) entry.path("frontend");
    String entryId = entry.path("entryId").asText();
    String requestId = "request-page-secondary-" + entryId;
    String secondaryContextId = "actual-projection-context-secondary-" + entryId;
    ArrayNode units = frontend.withArray("units");
    copyUnit(units, "unit-submit", "unit-secondary-submit");
    copyUnit(units, "unit-picker", "unit-secondary-picker");
    for (JsonNode unit : units) {
      if (!(unit instanceof ObjectNode object)) continue;
      if (object.path("sourceUnitId").asText().equals("unit-secondary-submit")
          || object.path("sourceUnitId").asText().equals("unit-secondary-picker")) {
        object.put("path", secondaryPath);
      }
    }

    ObjectNode originalContext = (ObjectNode) frontend.path("pageContexts").get(0);
    ObjectNode secondaryContext = originalContext.deepCopy();
    secondaryContext
        .put("contextId", secondaryContextId)
        .put("instanceKey", "ReservationPage#actual-secondary")
        .put("pagePath", secondaryPath);
    secondaryContext.withArray("requestIds").removeAll().add(requestId);
    retargetContext(secondaryContext, secondaryContextId, secondaryPath);
    frontend.withArray("pageContexts").add(secondaryContext.deepCopy());

    ObjectNode originalCandidate =
        (ObjectNode) frontend.withArray("candidateRequestUses").get(0);
    ObjectNode secondaryCandidate = originalCandidate.deepCopy();
    secondaryCandidate
        .withArray("sourceUnitIds")
        .removeAll()
        .add("unit-secondary-submit")
        .add("unit-secondary-picker");
    ObjectNode request = (ObjectNode) secondaryCandidate.path("request");
    request
        .put("requestId", requestId)
        .put("pagePath", secondaryPath)
        .put("instanceKey", "ReservationPage#actual-secondary");
    retargetRequest(request, secondaryPath);
    secondaryCandidate.withArray("pageContexts").removeAll().add(secondaryContext.deepCopy());
    frontend.withArray("candidateRequestUses").add(secondaryCandidate);
  }

  private static void copyUnit(ArrayNode units, String originalId, String copiedId) {
    JsonNode original =
        java.util.stream.StreamSupport.stream(units.spliterator(), false)
            .filter(value -> originalId.equals(value.path("sourceUnitId").asText()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("actual source unit is absent: " + originalId));
    ObjectNode copy = ((ObjectNode) original).deepCopy();
    copy.put("sourceUnitId", copiedId);
    units.add(copy);
  }

  private static void retargetContext(
      ObjectNode context, String secondaryContextId, String secondaryPath) {
    for (JsonNode condition : context.path("requestConditions")) {
      if (condition instanceof ObjectNode object) {
        object.put("unitRef", retargetUnitRef(object.path("unitRef").asText(), secondaryPath));
      }
    }
    for (JsonNode unit : context.path("sourceUnits")) {
      if (unit instanceof ObjectNode object) {
        object
            .put("sourcePath", secondaryPath)
            .put("unitRef", retargetUnitRef(object.path("unitRef").asText(), secondaryPath));
      }
    }
    for (JsonNode observation : context.path("observations")) {
      if (observation instanceof ObjectNode object) {
        object
            .put("observationId", secondaryContextId + ":direct-call")
            .put("callKey", secondaryContextId + ":open-picker")
            .put("fromUnitRef", retargetUnitRef(object.path("fromUnitRef").asText(), secondaryPath))
            .put("toUnitRef", retargetUnitRef(object.path("toUnitRef").asText(), secondaryPath));
      }
    }
  }

  private static void retargetRequest(ObjectNode request, String secondaryPath) {
    for (JsonNode wrapper : request.path("wrapperPath")) {
      if (wrapper instanceof ObjectNode object) {
        object.put("sourcePath", secondaryPath);
      }
    }
  }

  private static String retargetUnitRef(String value, String secondaryPath) {
    return value.startsWith(PAGE_PATH + ":")
        ? secondaryPath + value.substring(PAGE_PATH.length())
        : value;
  }

  private static OntologyUseRoundResultSet execute(
      Path journal,
      AnalysisRunId run,
      OntologyProfile profile,
      RecordingProvider provider,
      List<PreparedOntologyUseRequest> prepared,
      String phase)
      throws Exception {
    Files.createDirectories(journal);
    return new OntologyTaskExecutor(
            OntologyUsePersistenceP09Test.config(journal, provider, run, profile))
        .executeUses(prepared, phase);
  }

  private static ArrayNode stringArray(List<String> values) {
    ArrayNode result = OntologyUseTestFixture.JSON.createArrayNode();
    values.forEach(result::add);
    return result;
  }

  private static String canonicalSha256(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(CODEC.encodeCanonical(value).copyToByteArray());
  }

  private static AnalysisRunId run(String value) {
    try {
      return AnalysisRunId.parse(
          "analysis-run:"
              + java.util.HexFormat.of()
                  .formatHex(
                      java.security.MessageDigest.getInstance("SHA-256")
                          .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }

  private static final class RecordingProvider implements StructuredModelProvider {
    private static final org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1 RUNTIME =
        new org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1(
            "codex_subscription", "p09-fixture-model", "xhigh", "read-only");
    private final Map<String, PreparedOntologyUseRequest> preparedByTask;
    private final Set<String> requestTaskRefs = new LinkedHashSet<>();

    private RecordingProvider(Map<String, PreparedOntologyUseRequest> preparedByTask) {
      this.preparedByTask = preparedByTask;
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
        throw new AssertionError("provider received an unregistered task: " + request.taskId());
      }
      ObjectNode response =
          switch (prepared.packet().task().kind()) {
            case COMPUTATION -> OntologyUseP06Fixture.validResponse(prepared);
            case REFERENCE ->
                switch (prepared.packet().input().path("task").path("kindVariant").asText()) {
                  case "GENERAL_LINK" ->
                      OntologyScopedReferenceValidationTest
                          .generalNoLinkResponseFromVisibleInput(prepared);
                  case "SOURCE_SELECTION" ->
                      OntologyScopedReferenceValidationTest.sourceResponse(prepared);
                  default -> throw new AssertionError("unsupported R fixture variant");
                };
            case BUSINESS_BINDING -> OntologyScopedBindingValidationTest.businessV2Response(prepared);
            default -> throw new AssertionError("unsupported provider task kind");
          };
      ImmutableBytes bytes = CODEC.encodeCanonical(response);
      rawObserver.accept(StructuredModelRawCapture.fromActual(bytes));
      return new StructuredModelResponse(bytes, RUNTIME);
    }

    Set<String> requestTaskRefs() {
      return Set.copyOf(requestTaskRefs);
    }
  }

}
