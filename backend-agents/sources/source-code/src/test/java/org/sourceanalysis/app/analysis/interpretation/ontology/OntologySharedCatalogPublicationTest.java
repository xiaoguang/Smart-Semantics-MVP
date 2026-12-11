package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologySelectedCanonicalOutcomeReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.adapter.cli.VerifiedSourceSelectionReading;

/** Real Publisher → Store → Reader conservation with scripted blocked outcomes and no model. */
class OntologySharedCatalogPublicationTest {
  @TempDir Path temporary;

  @org.junit.jupiter.params.ParameterizedTest
  @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
  void publisherSavesFullSharedCarrierAndReturnsOnlyBusinessProjectionWithExactOldValues(boolean sharedNavigation) throws Exception {
    var policiesMethod = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologySharedManifestPublicationTest")
        .getDeclaredMethod("allPolicies", boolean.class);
    policiesMethod.setAccessible(true);
    var policies = (CanonicalArtifactPolicyRegistry) policiesMethod.invoke(null, sharedNavigation);
    var controls = OntologyP09StorageFixture.controls(policies);
    Path storeRoot = Files.createDirectory(temporary.resolve("store"));
    try (var handle = RunStoreBootstrap.openForTest(storeRoot)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      var step05 = OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);
      var base = OntologyUseTestFixture.p03Scoped();
      String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(step05.sourceBasis());
      Map<String, JsonNode> entries = new LinkedHashMap<>();
      base.corpus().entries().forEach((id, document) -> {
        ObjectNode copy = (ObjectNode) document.deepCopy(); copy.put("sourceKey", sourceKey); entries.put(id, copy);
      });
      var corpus = new OntologyEvidenceCorpus(sourceKey, entries);
      ObjectNode sourceMap = base.materials().sourceMap(); sourceMap.put("sourceKey", sourceKey);
      // Preserve the same authenticated original entries, as the existing P09 conservation fixture.
      var rebind = OntologyUsePersistenceP09Test.class.getDeclaredMethod("rebindOriginalEntries", ObjectNode.class, OntologyEvidenceCorpus.class);
      rebind.setAccessible(true); rebind.invoke(null, sourceMap, corpus);
      ObjectNode receipt = base.materials().organizationReceipt(); receipt.put("sourceKey", sourceKey);
      var materials = new OntologyUseMaterials(sourceKey, base.materials().input(), receipt, sourceMap);
      materials.requireExactOriginalEntries(corpus);
      var profile = OntologyUseTaskPlannerTest.profile();
      var fixture = new OntologyUseTaskPlannerTest.Fixture(corpus, materials, OntologyTaskPlanner.plan(corpus, profile));
      var manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
      var shared = sharedNavigation ? manifest.asSharedMaterials() : manifest.asSharedSourceBodies();
      var selection = OntologyTaskPlanner.selectFrontendUses(materials, shared, Set.of("entry-current"));
      // Historical fixture material has no saved discovery-coverage receipt; its warning is nonblocking.
      assertFalse(selection.hasBlockingGaps(), () -> selection.gaps().toString());
      var finalRefs = List.copyOf(selection.taskRefs());
      var refs = finalRefs.stream().filter(ref -> shared.task(ref).kind() == OntologyUseKind.COMPUTATION).toList();
      assertFalse(refs.isEmpty());
      var outcomes = new OntologyUseRoundResultSet(refs.stream().map(ref -> OntologyUseJobOutcome.blocked(
          ref, OntologyUseKind.COMPUTATION, "ontologyEntryPair", "SOURCE_MISSING")).toList());
      var publisher = new OntologyCatalogPublisher(modules, steps, modules, controls).withSemanticUsePublication(true);
      var oldPublication = publisher.publishScopedComputation(run(811), controls, step05.stepReference(), step05.sourceBasis(),
          manifest, materials, outcomes, selection, List.of(), finalRefs, OntologyUseKind.COMPUTATION, profile, Map.of());
      var publication = publisher.publishScopedComputation(run(812), controls, step05.stepReference(), step05.sourceBasis(),
          shared, materials, outcomes, selection, List.of(), finalRefs, OntologyUseKind.COMPUTATION, profile, Map.of());
      assertFalse(publication.catalog().has("nativeManifestV1"));
      assertFalse(publication.catalog().has("sharedTaskManifest"));
      ObjectNode oldBusiness = oldPublication.catalog(); oldBusiness.remove("nativeManifestV1"); oldBusiness.remove("schemaVersion");
      ObjectNode newBusiness = publication.catalog(); newBusiness.remove("schemaVersion");
      assertEquals(oldBusiness, newBusiness);
      assertEquals(oldPublication.coverage(), publication.coverage());
      assertEquals(oldPublication.sourceMaps(), publication.sourceMaps());
      var reopened = modules.reopen(publication.checkpoint());
      var catalog = reopened.payloads().stream().filter(p -> p.descriptor().fileName().equals(OntologyCatalogPublisher.CATALOG_FILE))
          .findFirst().orElseThrow();
      assertEquals(OntologyUsePublicationContract.sharedCatalogSchemaForManifest(shared.storageSchemaVersion()), catalog.descriptor().schemaVersion());
      var saved = new CanonicalJsonCodec().parseCanonical(catalog.canonicalUtf8());
      assertEquals(shared.storageSchemaVersion(), saved.at("/sharedTaskManifest/schemaVersion").asText());
      assertFalse(saved.has("nativeManifestV1"));
      assertEquals(manifest.canonicalSha256(), saved.path("manifestSha256").asText());
      var checkpoint = new OntologyCheckpointReader(modules, steps).reopenScopedComputation(publication.checkpoint(), step05.sourceBasis());
      assertEquals(manifest.canonicalJson(), checkpoint.manifest().canonicalJson());
      assertEquals(refs, checkpoint.publishedOutcomes().stream().map(o -> o.taskRef()).toList());
    }
  }

  @Test
  void publishesAffectedSourceSelectionOwnersWithSharedMaterialsAndSelectedReader() throws Exception {
    var json = new CanonicalJsonCodec();
    var sourcePolicies = OntologyUsePublicationContract.sourceSelectionPolicies(json);
    var sourceControls = OntologyP09StorageFixture.controls(sourcePolicies);
    var basePoliciesMethod = Class.forName(
        "org.sourceanalysis.app.analysis.knowledge.OntologySharedManifestPublicationTest")
        .getDeclaredMethod("allPolicies", boolean.class);
    basePoliciesMethod.setAccessible(true);
    var basePolicies = (CanonicalArtifactPolicyRegistry) basePoliciesMethod.invoke(null, true);
    var baseControls = OntologyP09StorageFixture.controls(basePolicies);
    Path storeRoot = Files.createDirectory(temporary.resolve("source-selection-store"));
    try (var handle = RunStoreBootstrap.openForTest(storeRoot)) {
      var baseModules = OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      var baseSteps = OntologyP09StorageFixture.stepStore(handle, basePolicies);
      var sourceModules = OntologyP09StorageFixture.moduleStore(handle, sourcePolicies);
      var step05 = OntologyP09StorageFixture.frozenStep05(
          baseModules, baseSteps, baseControls, basePolicies);
      var base = OntologyUseTestFixture.p03();
      String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(step05.sourceBasis());
      Map<String, JsonNode> entries = new LinkedHashMap<>();
      base.corpus().entries().forEach((id, document) -> {
        ObjectNode copy = (ObjectNode) document.deepCopy();
        copy.put("sourceKey", sourceKey);
        entries.put(id, copy);
      });
      var corpus = new OntologyEvidenceCorpus(sourceKey, entries);
      ObjectNode sourceMap = base.materials().sourceMap();
      sourceMap.put("sourceKey", sourceKey);
      var rebind = OntologyUsePersistenceP09Test.class.getDeclaredMethod(
          "rebindOriginalEntries", ObjectNode.class, OntologyEvidenceCorpus.class);
      rebind.setAccessible(true);
      rebind.invoke(null, sourceMap, corpus);
      ObjectNode receipt = base.materials().organizationReceipt();
      receipt.put("sourceKey", sourceKey);
      var materials = new OntologyUseMaterials(sourceKey, base.materials().input(), receipt, sourceMap);
      materials.requireExactOriginalEntries(corpus);
      var profile = OntologyUseTaskPlannerTest.profile();
      var fixture = new OntologyUseTaskPlannerTest.Fixture(
          corpus, materials, OntologyTaskPlanner.plan(corpus, profile));
      UseTaskManifest shared = OntologyUseTaskPlannerTest.planForTests(fixture).asSharedMaterials();
      Set<String> selectedEntryIds = Set.copyOf(corpus.entries().keySet());
      List<UseTaskManifest.Task> plannedSourceBindings = shared.tasks().stream()
          .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
          .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
          .filter(task -> task.dependencyTaskRefs().stream().map(shared::task)
              .filter(dependency -> dependency.kind() == OntologyUseKind.LOCAL).count() == 2)
          .filter(task -> task.dependencyTaskRefs().stream().map(shared::task)
              .filter(dependency -> dependency.kind() == OntologyUseKind.COMPUTATION).count() == 1)
          .toList();
      assertFalse(plannedSourceBindings.isEmpty(), "fixture needs a SOURCE binding with C, R, and two LOCAL dependencies");
      var selection = OntologyTaskPlanner.selectFrontendUses(materials, shared, selectedEntryIds);
      assertFalse(selection.hasBlockingGaps(), () -> selection.gaps().toString());
      List<String> finalRefs = List.copyOf(selection.taskRefs());
      List<String> localRefs = finalRefs.stream()
          .filter(ref -> shared.task(ref).kind() == OntologyUseKind.LOCAL).toList();
      assertFalse(localRefs.isEmpty());

      UseTaskManifest.Task binding = plannedSourceBindings.stream()
          .filter(task -> selectedEntryIds.containsAll(task.entryIds()))
          .findFirst().orElseThrow();
      assertTrue(selectedEntryIds.containsAll(binding.entryIds()));
      assertTrue(finalRefs.contains(binding.taskRef()));
      UseTaskManifest.Task sourceReference = shared.task(
          binding.recipe().path("referenceTaskRef").asText());
      assertEquals(OntologyUseKind.REFERENCE, sourceReference.kind());
      assertEquals("SOURCE_SELECTION", sourceReference.recipe().path("kindVariant").asText());
      assertTrue(finalRefs.contains(sourceReference.taskRef()));
      assertTrue(finalRefs.containsAll(binding.dependencyTaskRefs()));
      assertTrue(binding.dependencyTaskRefs().contains(sourceReference.taskRef()));
      List<String> bindingLocalRefs = binding.dependencyTaskRefs().stream().map(shared::task)
          .filter(task -> task.kind() == OntologyUseKind.LOCAL)
          .map(UseTaskManifest.Task::taskRef).toList();
      List<String> bindingComputationRefs = binding.dependencyTaskRefs().stream().map(shared::task)
          .filter(task -> task.kind() == OntologyUseKind.COMPUTATION)
          .map(UseTaskManifest.Task::taskRef).toList();
      assertEquals(2, bindingLocalRefs.size());
      assertEquals(1, bindingComputationRefs.size());
      assertEquals(1, binding.recipe().path("computationTaskRefs").size());
      List<String> exactDependencies = new java.util.ArrayList<>(bindingLocalRefs);
      exactDependencies.addAll(bindingComputationRefs);
      exactDependencies.add(sourceReference.taskRef());
      assertEquals(exactDependencies.stream().sorted().toList(), binding.dependencyTaskRefs());
      List<String> affectedRefs = List.of(sourceReference.taskRef(), binding.taskRef()).stream().sorted().toList();
      String scopeReceipt = OntologyPublicationSupport.sha256Hex(
          json.encodeCanonical(selection.receipt()).copyToByteArray());

      List<OntologyUseJobOutcome> localOutcomes = localRefs.stream()
          .map(ref -> OntologyUseJobOutcome.blocked(
              ref, OntologyUseKind.LOCAL, "ontologySingleEntry", "MISSING_REQUIRED_SOURCE"))
          .toList();
      var localCheckpoint = new OntologyCheckpointPublisher(baseModules).withSemanticPublication(true)
          .publishScopedLocal(run(813), baseControls, step05.stepReference(), step05.sourceBasis(), shared,
              materials, new OntologyUseRoundResultSet(localOutcomes), selection, List.of(), finalRefs,
              null, profile, Map.of());
      var reopenedLocal = new OntologyCheckpointReader(baseModules, baseSteps)
          .reopenUses(localCheckpoint, step05.sourceBasis());
      assertEquals(localRefs, reopenedLocal.publishedOutcomes().stream()
          .map(org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome::taskRef)
          .toList());
      var localRun = new OntologyRunInputs.PrerequisiteRun(
          run(813), localCheckpoint, sourceKey, shared.canonicalSha256(), selectionHash(json, localRefs));
      List<String> computationRefs = finalRefs.stream()
          .filter(ref -> shared.task(ref).kind() == OntologyUseKind.COMPUTATION).toList();
      assertFalse(computationRefs.isEmpty());
      var computationCheckpoint = new OntologyCatalogPublisher(
          baseModules, baseSteps, baseModules, baseControls)
          .withSemanticUsePublication(true)
          .publishScopedComputation(run(812), baseControls, step05.stepReference(), step05.sourceBasis(),
              shared, materials, new OntologyUseRoundResultSet(computationRefs.stream()
                  .map(ref -> OntologyUseJobOutcome.blocked(
                      ref, OntologyUseKind.COMPUTATION, "ontologyEntryPair", "SOURCE_MISSING"))
                  .toList()), selection, List.of(), finalRefs, OntologyUseKind.COMPUTATION,
              profile, Map.of());
      var computationRun = new OntologyRunInputs.PrerequisiteRun(
          run(812), computationCheckpoint.checkpoint(), sourceKey, shared.canonicalSha256(),
          selectionHash(json, computationRefs));
      List<OntologyRunInputs.PrerequisiteRun> priorRuns = List.of(localRun, computationRun).stream()
          .sorted(Comparator.comparing(OntologyRunInputs.PrerequisiteRun::referenceKey)).toList();

      // This boundary value isolates Publisher/Reader wire compatibility; it does not test issuance.
      var fakePrivateBoundary = sourceSelectionReadingForTest(
          sourceReference.taskRef(),
          OntologyPublicationSupport.sha256Hex(json.encodeCanonical(
              OntologyRuntimeCodec.encodeSelectedSourceBasis(step05.sourceBasis())).copyToByteArray()),
          sourceReference.recipe().path("selectionKey").asText());
      List<OntologyUseJobOutcome> deltaOutcomes = affectedRefs.stream()
          .map(ref -> OntologyUseJobOutcome.blocked(
              ref, shared.task(ref).kind(), "ontologyEntryPair", "MISSING_REQUIRED_SOURCE"))
          .toList();
      var publisher = new OntologyCatalogPublisher(baseModules, baseSteps, sourceModules, sourceControls)
          .withSemanticUsePublication(true);
      var publication = publisher.publishScopedCatalog(
          run(814), sourceControls, step05.stepReference(), step05.sourceBasis(), shared, corpus, materials,
          new OntologyUseRoundResultSet(deltaOutcomes), selection, List.of(), finalRefs, null,
          profile, Map.of(), Map.of(), priorRuns, affectedRefs, null,
          org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability
              .SOURCE_SELECTION_READING.referenceProtocol(), null, fakePrivateBoundary);

      var saved = sourceModules.reopen(publication.checkpoint());
      var savedCatalog = saved.payloads().stream()
          .filter(payload -> payload.descriptor().fileName().equals(OntologyCatalogPublisher.CATALOG_FILE))
          .findFirst().orElseThrow();
      assertEquals(OntologyUsePublicationContract.SHARED_MATERIALS_CATALOG_SCHEMA,
          savedCatalog.descriptor().schemaVersion());
      ObjectNode wire = (ObjectNode) json.parseCanonical(savedCatalog.canonicalUtf8());
      assertEquals(shared.canonicalSha256(), wire.path("manifestSha256").asText());
      assertTrue(wire.path("sharedTaskManifest").isObject());
      assertFalse(wire.has("nativeManifestV1"));
      assertEquals(OntologyUsePublicationContract.SHARED_MATERIALS_MANIFEST_SCHEMA,
          wire.path("sharedTaskManifest").path("schemaVersion").asText());
      UseTaskManifest reopenedShared = UseTaskManifest.reopen((ObjectNode) wire.get("sharedTaskManifest"));
      assertEquals(shared.canonicalSha256(), reopenedShared.canonicalSha256());
      assertEquals(OntologyUsePublicationContract.SOURCE_SELECTION_COVERAGE_SCHEMA,
          saved.payloads().stream()
              .filter(payload -> payload.descriptor().fileName().equals(OntologyCatalogPublisher.COVERAGE_FILE))
              .findFirst().orElseThrow().descriptor().schemaVersion());
      assertEquals(OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v3"),
          saved.payloads().stream()
              .filter(payload -> payload.descriptor().fileName().equals(OntologyCatalogPublisher.PAIR_RESULTS_FILE))
              .findFirst().orElseThrow().descriptor().schemaVersion());

      var selected = OntologySelectedCanonicalOutcomeReader.openWithFailedDispositions(
          sourceModules, publication.checkpoint(), Set.copyOf(affectedRefs), sourceKey, scopeReceipt);
      assertEquals(Set.copyOf(affectedRefs), selected.selectedTaskRefs());

      assertThrows(IllegalArgumentException.class, () ->
          new OntologyCatalogPublisher(baseModules, baseSteps, sourceModules, sourceControls)
              .withSemanticUsePublication(true)
              .publishScopedCatalog(
                  run(815), sourceControls, step05.stepReference(), step05.sourceBasis(), shared,
                  corpus, materials, new OntologyUseRoundResultSet(deltaOutcomes), selection,
                  List.of(), finalRefs, null, profile, Map.of(), Map.of(), priorRuns, affectedRefs,
                  null, ReferenceReadingCapability.SOURCE_SELECTION_READING.referenceProtocol(), null, null));
      assertThrows(IllegalArgumentException.class, () ->
          new OntologyCatalogPublisher(baseModules, baseSteps, sourceModules, sourceControls)
              .withSemanticUsePublication(true)
              .publishScopedCatalog(
                  run(816), sourceControls, step05.stepReference(), step05.sourceBasis(), shared,
                  corpus, materials, new OntologyUseRoundResultSet(deltaOutcomes), selection,
                  List.of(), finalRefs, null, profile, Map.of(), Map.of(), priorRuns, affectedRefs,
                  null, ReferenceReadingCapability.PRIOR_CORROBORATION.referenceProtocol(), null,
                  fakePrivateBoundary));
    }
  }

  private static String selectionHash(CanonicalJsonCodec json, List<String> refs) {
    var values = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    refs.stream().sorted().forEach(values::add);
    return OntologyPublicationSupport.sha256Hex(json.encodeCanonical(values).copyToByteArray());
  }

  private static VerifiedSourceSelectionReading sourceSelectionReadingForTest(
      String taskRef, String sourceBasisSha256, String comparisonKey) throws Exception {
    ObjectNode feedback = new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode()
        .put("targetComparison", comparisonKey)
        .put("testBoundary", "publisher-reader contract only");
    var issue = VerifiedSourceSelectionReading.class.getDeclaredMethod(
        "authenticated", String.class, String.class, String.class, String.class, String.class,
        ObjectNode.class);
    issue.setAccessible(true);
    return (VerifiedSourceSelectionReading) issue.invoke(null, taskRef, sourceBasisSha256,
        "a".repeat(64), comparisonKey, "b".repeat(64), feedback);
  }

  private static AnalysisRunId run(int digit) {
    return AnalysisRunId.parse("analysis-run:" + String.format("%064x", digit));
  }
}
