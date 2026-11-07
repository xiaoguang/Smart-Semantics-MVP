package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContext;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseSelection;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** T01 behavior tests for reopening the typed canonical base handoff. */
class OntologyRefinementCanonicalBaseTest {
  private static final AnalysisRunId CATALOG_RUN =
      AnalysisRunId.parse("analysis-run:" + "9".repeat(64));

  @TempDir Path temporaryDirectory;

  @Test
  void retainsActualLocalAndJointPayloadsWhenCatalogAdmissionIsWithheld() throws Exception {
    PublishedCatalog published = publishCatalog(temporaryDirectory.resolve("base"));
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope(
            "p09-canonical-base-scope", List.of(published.localTaskRef(), published.jointTaskRef()));
    OntologyRefinementInput.Budget budget =
        new OntologyRefinementInput.Budget("p09-canonical-base-plan", 6, 2, 0);

    OntologyRefinementInput input;
    try (RunStoreHandle handle = RunStoreBootstrap.open(published.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      input =
          readBase(
              new OntologyArtifactReader(modules, steps),
              published.catalogCheckpoint(),
              published.sourceBasis(),
              scope,
              budget);
    }

    ObjectNode wire = input.toJson();
    assertThat(published.admissionState()).isEqualTo("WITHHELD");
    assertThat(input.sourceBasis())
        .isEqualTo(OntologyPublicationSupport.metadataNode(published.sourceBasis()));
    assertThat(wire.at("/baseCheckpoint/catalogCheckpoint"))
        .isEqualTo(OntologyPublicationSupport.metadataNode(published.catalogCheckpoint()));
    assertThat(wire.path("records").size()).isEqualTo(2);

    ObjectNode local = recordFor(input, published.localTaskRef());
    ObjectNode joint = recordFor(input, published.jointTaskRef());
    assertThat(local.path("sourceKind").asText()).isEqualTo("CANONICAL_PUBLICATION");
    assertThat(joint.path("sourceKind").asText()).isEqualTo("CANONICAL_PUBLICATION");
    assertThat(local.path("payload").isObject()).isTrue();
    assertThat(joint.path("payload").isObject()).isTrue();
    assertThat(local.path("legacyValidation").isObject()).isTrue();
    assertThat(joint.path("legacyValidation").isObject()).isTrue();
    assertThat(local.has("legacyAdmission")).isTrue();
    assertThat(joint.has("legacyAdmission")).isTrue();

    JsonNode sourceMaps = wire.path("sourceMaps");
    assertThat(sourceMaps.isArray()).isTrue();
    assertThat(sourceMaps.size()).isGreaterThan(0);
    assertThat(sourceMaps.toString())
        .contains(
            published.sourceMap().schemaVersion(),
            published.sourceMap().artifactId().value(),
            published.sourceMap().sha256().value());
  }

  @Test
  void rejectsDifferentBasisAndPublicationAddressBeforeReturningInput() throws Exception {
    PublishedCatalog published = publishCatalog(temporaryDirectory.resolve("rejections"));
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope(
            "p09-canonical-base-rejection-scope",
            List.of(published.localTaskRef(), published.jointTaskRef()));
    OntologyRefinementInput.Budget budget =
        new OntologyRefinementInput.Budget("p09-canonical-base-rejection-plan", 6, 2, 0);

    try (RunStoreHandle handle = RunStoreBootstrap.open(published.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyArtifactReader reader = new OntologyArtifactReader(modules, steps);

      assertRejected(
          () ->
              readBase(
                  reader,
                  published.catalogCheckpoint(),
                  OntologyP09StorageFixture.wrongBasis(published.step05()),
                  scope,
                  budget),
          "wrong source basis");

      AnalysisStepModuleAddress catalogAddress =
          (AnalysisStepModuleAddress) published.catalogCheckpoint().address();
      ModulePublicationReference otherProducer =
          new ModulePublicationReference(
              new AnalysisStepModuleAddress(
                  catalogAddress.runId(),
                  AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                  1,
                  "business-process-publisher"),
              published.catalogCheckpoint().moduleArtifactRoot(),
              published.catalogCheckpoint().moduleReceiptId(),
              published.catalogCheckpoint().moduleReceiptSha256());
      assertRejected(
          () -> readBase(reader, otherProducer, published.sourceBasis(), scope, budget),
          "publication from another registered producer");
    }
  }

  @Test
  void acceptsAValidManifestTaskWithoutAFormalOutcomeAndRejectsUnknownScopeTasks()
      throws Exception {
    PublishedCatalog published = publishCatalog(temporaryDirectory.resolve("scope-boundary"));
    String unpublishedManifestTask =
        published.manifestTaskRefs().stream()
            .filter(taskRef -> !published.canonicalTaskRefs().contains(taskRef))
            .findFirst()
            .orElseThrow(
                () ->
                    new AssertionError(
                        "P09 manifest fixture must expose a real task outside the formal checkpoint"));
    OntologyRefinementInput.Budget budget =
        new OntologyRefinementInput.Budget("p09-canonical-scope-boundary-plan", 6, 2, 0);

    try (RunStoreHandle handle = RunStoreBootstrap.open(published.storeRoot())) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyArtifactReader reader = new OntologyArtifactReader(modules, steps);
      OntologyRefinementInput.Scope completeScope =
          new OntologyRefinementInput.Scope(
              "p09-canonical-scope-boundary",
              List.of(
                  published.localTaskRef(),
                  published.jointTaskRef(),
                  unpublishedManifestTask));

      OntologyRefinementInput input =
          readBase(
              reader,
              published.catalogCheckpoint(),
              published.sourceBasis(),
              completeScope,
              budget);
      assertThat(input.scope().taskRefs()).containsExactlyElementsOf(completeScope.taskRefs());
      assertThat(input.records()).extracting(record -> record.path("taskRef").asText())
          .containsExactlyInAnyOrder(published.localTaskRef(), published.jointTaskRef());

      OntologyRefinementInput.Scope unknownScope =
          new OntologyRefinementInput.Scope(
              "p09-canonical-unknown-task", List.of("ontology-use-task-not-in-manifest"));
      assertRejected(
          () ->
              readBase(
                  reader,
                  published.catalogCheckpoint(),
                  published.sourceBasis(),
                  unknownScope,
                  budget),
          "unknown manifest task");
    }
  }

  private static PublishedCatalog publishCatalog(Path root) throws Exception {
    Files.createDirectories(root);
    Object stored = installSuccessfulScenario(root);
    Path storeRoot = (Path) accessor(stored, "storeRoot");
    ArtifactControls controls = (ArtifactControls) accessor(stored, "controls");
    OntologyP09StorageFixture.Step05 step05 =
        (OntologyP09StorageFixture.Step05) accessor(stored, "step05");
    ModulePublicationReference firstCheckpoint =
        (ModulePublicationReference) accessor(stored, "checkpoint");
    Object scenario = accessor(stored, "scenario");
    UseTaskManifest manifest = (UseTaskManifest) accessor(scenario, "manifest");
    OntologyUseRoundResultSet pairResults =
        (OntologyUseRoundResultSet) accessor(scenario, "pairResults");
    OntologyUseSelection catalogSelection =
        (OntologyUseSelection) accessor(scenario, "catalogSelection");

    OntologyPublication publication;
    ArtifactDescriptor sourceMap;
    String localTask;
    String jointTask;
    List<String> manifestTaskRefs;
    List<String> canonicalTaskRefs;
    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyUseCheckpoint first =
          new OntologyCheckpointReader(modules, steps)
              .reopenUses(firstCheckpoint, step05.sourceBasis());
      manifestTaskRefs = manifest.tasks().stream().map(UseTaskManifest.Task::taskRef).toList();

      localTask =
          first.publishedOutcomes().stream()
              .filter(outcome -> outcome.kind() == OntologyUseKind.LOCAL)
              .filter(outcome -> outcome.response().isPresent())
              .map(OntologyUsePublishedOutcome::taskRef)
              .findFirst()
              .orElseThrow(
                  () -> new AssertionError("P09 fixture has no successful LOCAL outcome"));
      jointTask =
          pairResults.outcomes().stream()
              .filter(outcome -> outcome.kind() != OntologyUseKind.LOCAL)
              .filter(outcome -> outcome.response().isPresent())
              .map(OntologyUseJobOutcome::taskRef)
              .findFirst()
              .orElseThrow(
                  () -> new AssertionError("P09 fixture has no successful joint outcome"));
      if (!manifest.task(jointTask).dependencyTaskRefs().contains(localTask)) {
        localTask =
            first.publishedOutcomes().stream()
                .filter(outcome -> outcome.kind() == OntologyUseKind.LOCAL)
                .filter(outcome -> outcome.response().isPresent())
                .map(OntologyUsePublishedOutcome::taskRef)
                .filter(manifest.task(jointTask).dependencyTaskRefs()::contains)
                .findFirst()
                .orElseThrow(
                    () ->
                        new AssertionError(
                            "P09 joint outcome does not expose a successful local dependency"));
      }
      canonicalTaskRefs =
          java.util.stream.Stream.concat(
                  first.publishedOutcomes().stream().map(OntologyUsePublishedOutcome::taskRef),
                  pairResults.outcomes().stream().map(OntologyUseJobOutcome::taskRef))
              .distinct()
              .toList();

      Map<String, ObjectNode> sourceMaps = new LinkedHashMap<>();
      for (OntologyUseJobOutcome outcome : pairResults.outcomes()) {
        ObjectNode prepared = outcome.preparedSnapshot();
        if (prepared != null && prepared.path("sourceMap").isObject()) {
          sourceMaps.put(
              outcome.taskRef(), (ObjectNode) prepared.path("sourceMap").deepCopy());
        }
      }
      OntologyUsePublicationContext context =
          new OntologyUsePublicationContext(
              CATALOG_RUN,
              controls,
              step05.stepReference(),
              firstCheckpoint,
              step05.sourceBasis());
      publication =
          new OntologyCatalogPublisher(modules, steps, modules, controls)
              .publishUses(
                  new OntologyUseCatalogInput(
                      context,
                      first,
                      manifest,
                      pairResults,
                      sourceMaps,
                      catalogSelection));
      sourceMap =
          modules.reopen(publication.checkpoint()).payloads().stream()
              .filter(payload -> "ontology-source-map.jsonl".equals(payload.descriptor().fileName()))
              .map(VerifiedCanonicalPayload::descriptor)
              .findFirst()
              .orElseThrow(
                  () -> new AssertionError("published catalog has no source-map artifact"));
    }
    return new PublishedCatalog(
        storeRoot,
        publication.checkpoint(),
        step05.sourceBasis(),
        step05,
        localTask,
        jointTask,
        sourceMap,
        publication.admission().path("decision").path("state").asText(),
        manifestTaskRefs,
        canonicalTaskRefs);
  }

  private static Object installSuccessfulScenario(Path root) throws Exception {
    Class<?> testClass =
        Class.forName(
            "org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePersistenceP09Test");
    Class<?> adjustment =
        Class.forName(testClass.getName() + "$ResponseAdjustment");
    Method method =
        testClass.getDeclaredMethod("installSuccessfulScenarioForTests", Path.class, adjustment);
    method.setAccessible(true);
    return invoke(method, null, root, null);
  }

  private static OntologyRefinementInput readBase(
      OntologyArtifactReader reader,
      ModulePublicationReference catalogCheckpoint,
      SelectedSourceBasis expectedBasis,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget)
      throws Exception {
    Method method;
    try {
      method =
          reader
              .getClass()
              .getMethod(
                  "readRefinementBase",
                  ModulePublicationReference.class,
                  SelectedSourceBasis.class,
                  OntologyRefinementInput.Scope.class,
                  OntologyRefinementInput.Budget.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing public OntologyArtifactReader.readRefinementBase seam", missing);
    }
    Object result = invoke(method, reader, catalogCheckpoint, expectedBasis, scope, budget);
    if (!(result instanceof OntologyRefinementInput input)) {
      throw new AssertionError("readRefinementBase must return OntologyRefinementInput");
    }
    return input;
  }

  private static void assertRejected(CheckedCall call, String description) throws Exception {
    try {
      call.run();
    } catch (AssertionError missingSeam) {
      throw missingSeam;
    } catch (RuntimeException expected) {
      return;
    }
    throw new AssertionError("reader accepted " + description);
  }

  private static ObjectNode recordFor(OntologyRefinementInput input, String taskRef) {
    return input.records().stream()
        .filter(record -> taskRef.equals(record.path("taskRef").asText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing refinement record: " + taskRef));
  }

  private static Object accessor(Object target, String name) throws Exception {
    Method method = target.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return invoke(method, target);
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Error error) throw error;
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Exception exception) throw exception;
      throw new AssertionError("reflective P09 helper failed", cause);
    }
  }

  @FunctionalInterface
  private interface CheckedCall {
    void run() throws Exception;
  }

  private record PublishedCatalog(
      Path storeRoot,
      ModulePublicationReference catalogCheckpoint,
      SelectedSourceBasis sourceBasis,
      OntologyP09StorageFixture.Step05 step05,
      String localTaskRef,
      String jointTaskRef,
      ArtifactDescriptor sourceMap,
      String admissionState,
      List<String> manifestTaskRefs,
      List<String> canonicalTaskRefs) {}
}
