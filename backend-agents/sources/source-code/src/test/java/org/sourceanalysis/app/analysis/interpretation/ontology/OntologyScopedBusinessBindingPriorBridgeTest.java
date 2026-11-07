package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementOverlay;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedCatalogCheckpoint;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRunOutput;

/** Direct RED coverage for carrying verified L/C/R prerequisites into a B refinement. */
class OntologyScopedBusinessBindingPriorBridgeTest {
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @TempDir Path temporaryDirectory;

  @Test
  void realBusinessBindingV4PreservesVerifiedPriorsThroughZeroReadingV5() throws Exception {
    Path root = temporaryDirectory.resolve("real-business-binding-v4-prior-bridge");
    Path storeRoot = root.resolve("store");
    Path journal = root.resolve("journal");
    Files.createDirectories(storeRoot);
    Files.createDirectories(journal);

    CanonicalArtifactPolicyRegistry basePolicies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    ArtifactControls baseControls = OntologyP09StorageFixture.controls(basePolicies);
    CanonicalArtifactPolicyRegistry outputPolicies =
        OntologyP09StorageFixture.policiesWithScopedStep07V4AndRefinementV5();
    ArtifactControls outputControls = OntologyP09StorageFixture.controls(outputPolicies);

    OntologyP09StorageFixture.Step05 step05;
    OntologyScopedReferencePersistenceTest.ScopedCase scoped;
    OntologyScopedBindingPublicationIntegrityTest.AuthenticScopedPublication authentic;
    ModulePublicationReference realBCheckpoint;
    OntologyPublication refinedPublication;
    ObjectNode expectedEffectiveWire;

    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(storeRoot)) {
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      var baseSteps = OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);

      scoped =
          OntologyScopedReferencePersistenceTest
              .prepareActualSourceSelectionWithBusinessEntryClosureLocalStage(
                  root, journal, baseModules, baseSteps, baseControls, basePolicies);
      step05 = scoped.step05();
      authentic =
          OntologyScopedBindingPublicationIntegrityTest.publishAuthenticScoped(
              root, journal, baseModules, baseSteps, baseControls, basePolicies, scoped);
      realBCheckpoint = authentic.businessCheckpoint();

      OntologyScopedCatalogCheckpoint reopenedB =
          new OntologyCheckpointReader(baseModules, baseSteps)
              .reopenScopedCatalog(realBCheckpoint, step05.sourceBasis());
      assertThat(reopenedB.verifiedScopedSelection().readingKind())
          .isEqualTo(OntologyUseKind.BUSINESS_BINDING);
      assertThat(reopenedB.publishedOutcomes()).isNotEmpty();
      assertThat(reopenedB.publishedOutcomes())
          .allSatisfy(
              outcome -> {
                assertThat(outcome.kind()).isEqualTo(OntologyUseKind.BUSINESS_BINDING);
                assertThat(outcome.response()).isPresent();
              });
      assertThat(reopenedB.publishedOutcomes())
          .extracting(OntologyUsePublishedOutcome::taskRef)
          .containsExactlyElementsOf(reopenedB.verifiedScopedSelection().stageTaskRefs());

      assertThat(reopenedB.prerequisiteRuns())
          .containsExactlyElementsOf(authentic.businessPriors());
      assertThat(reopenedB.verifiedPrerequisites()).hasSize(3);
      assertThat(reopenedB.verifiedPrerequisites())
          .allSatisfy(
              prior -> {
                assertThat(prior.reference().sourceKey()).isEqualTo(scoped.manifest().sourceKey());
                assertThat(prior.reference().useManifestSha256())
                    .isEqualTo(scoped.manifest().canonicalSha256());
                assertThat(prior.publishedOutcomes()).isNotEmpty();
              });
      assertThat(
              reopenedB.verifiedPrerequisites().stream()
                  .flatMap(prior -> prior.publishedOutcomes().stream())
                  .map(OntologyUsePublishedOutcome::kind)
                  .distinct()
                  .toList())
          .containsExactlyInAnyOrder(
              OntologyUseKind.LOCAL,
              OntologyUseKind.COMPUTATION,
              OntologyUseKind.REFERENCE);

      OntologyRefinementInput.Scope refinementScope =
          new OntologyRefinementInput.Scope(
              "real-business-binding-v4-refinement-scope",
              reopenedB.verifiedScopedSelection().finalTaskRefs());
      OntologyRefinementInput.Budget smallBudget =
          new OntologyRefinementInput.Budget("real-business-binding-v4-zero-reading", 1, 1, 0);

      // The current Reader is REFERENCE-only; this is intentionally a typed B behavior RED.
      OntologyRefinementInput input =
          new OntologyArtifactReader(baseModules, baseSteps)
              .openScopedRefinementBase(
                  realBCheckpoint, step05.sourceBasis(), refinementScope, smallBudget);
      ObjectNode inputWire = input.toJson();
      assertThat(inputWire.path("schemaVersion").asText())
          .isEqualTo(OntologyRefinementInput.VERSION_V2);
      ObjectNode baseCheckpoint = (ObjectNode) inputWire.path("baseCheckpoint");
      assertThat(baseCheckpoint.path("schemaVersion").asText())
          .isEqualTo("ontology-refinement-scoped-base-v2");
      assertThat(baseCheckpoint.path("stageProfile").asText()).isEqualTo("BUSINESS_BINDING");
      assertThat(baseCheckpoint.path("readingKind").asText()).isEqualTo("BUSINESS_BINDING");

      Map<String, OntologyUsePublishedOutcome> priorOutcomes = new LinkedHashMap<>();
      for (OntologyScopedCatalogCheckpoint.VerifiedPrerequisite prior :
          reopenedB.verifiedPrerequisites()) {
        for (OntologyUsePublishedOutcome outcome : prior.publishedOutcomes()) {
          assertThat(priorOutcomes).doesNotContainKey(outcome.taskRef());
          priorOutcomes.put(outcome.taskRef(), outcome);
        }
      }
      List<String> priorTaskRefs = new ArrayList<>(priorOutcomes.keySet());
      assertThat(priorTaskRefs).isNotEmpty();
      assertThat(priorTaskRefs).doesNotHaveDuplicates();
      assertThat(baseCheckpoint.path("priorTaskRefs")).isEqualTo(stringArray(priorTaskRefs));

      List<String> businessTaskRefs = reopenedB.verifiedScopedSelection().stageTaskRefs();
      ObjectNode publishedStage = (ObjectNode) inputWire.path("publishedStage");
      assertThat(publishedStage.path("finalTaskRefs"))
          .isEqualTo(stringArray(reopenedB.verifiedScopedSelection().finalTaskRefs()));
      assertThat(publishedStage.path("stageTaskRefs")).isEqualTo(stringArray(businessTaskRefs));
      assertThat(publishedStage.path("outcomes"))
          .extracting(value -> value.path("taskRef").asText())
          .containsExactlyElementsOf(businessTaskRefs);
      assertThat(publishedStage.path("outcomes"))
          .allSatisfy(
              value -> assertThat(value.path("kind").asText()).isEqualTo("BUSINESS_BINDING"));

      List<String> canonicalTaskRefs =
          input.records().stream().map(record -> record.path("taskRef").asText()).toList();
      List<String> expectedCanonicalTaskRefs = new ArrayList<>(priorTaskRefs);
      expectedCanonicalTaskRefs.addAll(businessTaskRefs);
      assertThat(canonicalTaskRefs)
          .containsExactlyInAnyOrderElementsOf(expectedCanonicalTaskRefs)
          .doesNotHaveDuplicates();
      for (Map.Entry<String, OntologyUsePublishedOutcome> entry : priorOutcomes.entrySet()) {
        ObjectNode priorRecord = recordFor(inputWire, entry.getKey());
        OntologyUsePublishedOutcome outcome = entry.getValue();
        assertThat(priorRecord.path("kind").asText()).isEqualTo(outcome.kind().name());
        assertThat(priorRecord.path("sourceKind").asText())
            .isEqualTo("CANONICAL_PUBLICATION");
        assertThat(priorRecord.path("payload"))
            .isEqualTo(outcome.response().orElseThrow().toJson());
        assertThat(priorRecord.path("sourceMapRefs").isArray()).isTrue();
        assertThat(priorRecord.path("sourceMapRefs")).isNotEmpty();
        ObjectNode sourceMap =
            sourceMapFor(inputWire, priorRecord.path("sourceMapRefs").path(0).asText());
        assertThat(sourceMap).isNotNull();
        assertThat(sourceMap.path("value")).isEqualTo(outcome.sourceMap());
      }
      for (String businessTaskRef : businessTaskRefs) {
        OntologyUsePublishedOutcome outcome =
            reopenedB.publishedOutcomes().stream()
                .filter(value -> businessTaskRef.equals(value.taskRef()))
                .findFirst()
                .orElseThrow();
        assertThat(recordFor(inputWire, businessTaskRef).path("kind").asText())
            .isEqualTo("BUSINESS_BINDING");
        ObjectNode businessRecord = recordFor(inputWire, businessTaskRef);
        assertThat(businessRecord.path("sourceKind").asText())
            .isEqualTo("CANONICAL_PUBLICATION");
        assertThat(businessRecord.path("payload"))
            .isEqualTo(outcome.response().orElseThrow().toJson());
        assertThat(businessRecord.path("sourceMapRefs")).isNotEmpty();
        ObjectNode sourceMap =
            sourceMapFor(inputWire, businessRecord.path("sourceMapRefs").path(0).asText());
        assertThat(sourceMap).isNotNull();
        assertThat(sourceMap.path("value")).isEqualTo(outcome.sourceMap());
      }

      OntologyRefinementInput.EffectiveCatalog effectiveCatalog =
          OntologyRefinementOverlay.apply(input, List.of());
      expectedEffectiveWire = effectiveCatalog.toJson();
      assertThat(expectedEffectiveWire.path("rawArtifacts")).isEmpty();
      for (Map.Entry<String, OntologyUsePublishedOutcome> entry : priorOutcomes.entrySet()) {
        ObjectNode disposition = dispositionFor(expectedEffectiveWire, entry.getKey());
        assertThat(disposition.path("answerState").asText()).isEqualTo("NOT_IN_STAGE");
        ObjectNode candidate = candidateFor(expectedEffectiveWire, entry.getKey());
        assertThat(candidate.path("record").path("payload"))
            .isEqualTo(recordFor(inputWire, entry.getKey()).path("payload"));
        assertThat(candidate.path("record").path("sourceMapRefs"))
            .isEqualTo(recordFor(inputWire, entry.getKey()).path("sourceMapRefs"));
        assertThat(disposition.path("candidates"))
            .anySatisfy(
                value -> {
                  assertThat(value.path("sourceKind").asText())
                      .isEqualTo("CANONICAL_PUBLICATION");
                  assertThat(value.path("sourceMaps")).isNotEmpty();
                });
      }
      for (String businessTaskRef : businessTaskRefs) {
        ObjectNode disposition = dispositionFor(expectedEffectiveWire, businessTaskRef);
        assertThat(disposition.path("answerState").asText()).isNotEqualTo("NOT_IN_STAGE");
        assertThat(disposition.path("candidates"))
            .allSatisfy(
                value -> assertThat(value.path("kind").asText()).isEqualTo("BUSINESS_BINDING"));
      }

      refinedPublication =
          new OntologyCatalogPublisher(baseModules, baseSteps, outputModules, outputControls)
              .publishScopedRefined(
                  run("real-business-binding-v4-zero-reading-v5"),
                  outputControls,
                  input,
                  effectiveCatalog);
      ReopenedModulePublication savedV5 = outputModules.reopen(refinedPublication.checkpoint());
      assertThat(savedV5.receipt().moduleVersion()).isEqualTo("v5");
      assertThat(savedV5.payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              OntologyCatalogPublisher.CATALOG_FILE,
              OntologyCatalogPublisher.REFINEMENT_FILE,
              OntologyCatalogPublisher.COVERAGE_FILE,
              OntologyCatalogPublisher.SOURCE_MAP_FILE,
              OntologyCatalogPublisher.ADMISSION_FILE);

      ObjectNode tamperedInputWire = input.toJson();
      ObjectNode tamperedPrior = recordFor(tamperedInputWire, priorTaskRefs.get(0));
      String originalInputFingerprint = tamperedPrior.path("inputFingerprint").asText("");
      String differentInputFingerprint = "0".repeat(64);
      if (differentInputFingerprint.equals(originalInputFingerprint)) {
        differentInputFingerprint = "1".repeat(64);
      }
      tamperedPrior.put("inputFingerprint", differentInputFingerprint);
      OntologyRefinementInput tamperedInput = OntologyRefinementInput.reopen(tamperedInputWire);
      OntologyRefinementInput.EffectiveCatalog tamperedCatalog =
          OntologyRefinementOverlay.apply(tamperedInput, List.of());
      assertThatThrownBy(
              () ->
                  new OntologyCatalogPublisher(
                          baseModules, baseSteps, outputModules, outputControls)
                      .publishScopedRefined(
                          run("real-business-binding-v4-fake-prior-v5"),
                          outputControls,
                          tamperedInput,
                          tamperedCatalog))
          .isInstanceOf(RuntimeException.class);
    }

    try (RunStoreHandle handle = RunStoreBootstrap.open(storeRoot)) {
      CanonicalModuleArtifactStore baseModules =
          OntologyP09StorageFixture.moduleStore(handle, basePolicies);
      var baseSteps = OntologyP09StorageFixture.stepStore(handle, basePolicies);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(handle, outputPolicies);
      OntologyRefinementInput.EffectiveCatalog freshCatalog =
          new OntologyArtifactReader(outputModules, baseSteps, baseModules)
              .reopenScopedRefined(refinedPublication.checkpoint());
      assertThat(CODEC.encodeCanonical(freshCatalog.toJson()).copyToByteArray())
          .isEqualTo(CODEC.encodeCanonical(expectedEffectiveWire).copyToByteArray());
      assertThat(freshCatalog.toJson().path("projectionData").path("taskDispositions"))
          .isEqualTo(expectedEffectiveWire.path("projectionData").path("taskDispositions"));
      assertThat(outputModules.reopen(refinedPublication.checkpoint()).payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactlyInAnyOrder(
              OntologyCatalogPublisher.CATALOG_FILE,
              OntologyCatalogPublisher.REFINEMENT_FILE,
              OntologyCatalogPublisher.COVERAGE_FILE,
              OntologyCatalogPublisher.SOURCE_MAP_FILE,
              OntologyCatalogPublisher.ADMISSION_FILE);

      OntologyScopedCatalogCheckpoint reopenedB =
          new OntologyCheckpointReader(baseModules, baseSteps)
              .reopenScopedCatalog(realBCheckpoint, step05.sourceBasis());
      boolean executionComplete =
          reopenedB.publishedOutcomes().stream()
              .allMatch(
                  outcome -> outcome.status() != OntologyUseJobOutcome.Status.UNCERTAIN_STARTED);
      boolean contractComplete =
          reopenedB.publishedOutcomes().stream()
              .allMatch(OntologyUsePublishedOutcome::contractComplete);
      List<String> actualManifestRefs =
          reopenedB.manifest().tasks().stream()
              .filter(task -> task.kind() == reopenedB.verifiedScopedSelection().readingKind())
              .map(UseTaskManifest.Task::taskRef)
              .sorted()
              .toList();
      List<String> actualOutcomeRefs =
          reopenedB.publishedOutcomes().stream()
              .map(OntologyUsePublishedOutcome::taskRef)
              .sorted()
              .toList();
      boolean requiredScopeComplete =
          actualManifestRefs.equals(actualOutcomeRefs) && executionComplete && contractComplete;
      AnalysisRunId outputRunId = run("real-business-binding-v4-zero-reading-v5");
      AnalysisRunOutput output =
          AnalysisRunOutput.ontology(
              new OntologyRunOutput(
                  OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
                  null,
                  refinedPublication.checkpoint(),
                  reopenedB.evidencePublication(),
                  reopenedB.sourceBasis(),
                  reopenedB.manifest().oldManifestFingerprint(),
                  executionComplete,
                  contractComplete,
                  requiredScopeComplete,
                  contractComplete ? "CANDIDATE_UNREVIEWED" : "CONTRACT_INVALID"));
      ReopenedModulePublication savedV5 = outputModules.reopen(refinedPublication.checkpoint());
      VerifiedCanonicalPayload savedCatalog =
          savedV5.payloads().stream()
              .filter(
                  payload ->
                      OntologyCatalogPublisher.CATALOG_FILE.equals(
                          payload.descriptor().fileName()))
              .findFirst()
              .orElseThrow();
      byte[] savedCatalogBytes = savedCatalog.canonicalUtf8().copyToByteArray();
      ArtifactView view =
          new OntologyArtifactReader(outputModules, baseSteps, baseModules)
              .read(
                  outputRunId,
                  output,
                  BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
                  savedCatalogBytes.length + 1024);
      assertThat(view.businessOutputArtifactKey())
          .isEqualTo(BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
      assertThat(view.immutableReference())
          .isEqualTo(
              new ArtifactReference(
                  savedCatalog.descriptor().artifactId(), savedCatalog.descriptor().sha256()));
      assertThat(view.contentUtf8())
          .isEqualTo(new String(savedCatalogBytes, StandardCharsets.UTF_8));
    }
  }

  private static ObjectNode recordFor(ObjectNode input, String taskRef) {
    for (JsonNode value : input.path("records")) {
      if (taskRef.equals(value.path("taskRef").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing canonical record: " + taskRef);
  }

  private static ObjectNode sourceMapFor(ObjectNode input, String ref) {
    for (JsonNode value : input.path("sourceMaps")) {
      if (ref.equals(value.path("ref").asText())) {
        return (ObjectNode) value;
      }
    }
    return null;
  }

  private static ObjectNode candidateFor(ObjectNode catalog, String taskRef) {
    for (JsonNode value : catalog.path("projectionData").path("candidateRecords")) {
      if (taskRef.equals(value.path("identity").path("taskRef").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing candidate record: " + taskRef);
  }

  private static ObjectNode dispositionFor(ObjectNode catalog, String taskRef) {
    for (JsonNode value : catalog.path("projectionData").path("taskDispositions")) {
      if (taskRef.equals(value.path("taskRef").asText())) {
        return (ObjectNode) value;
      }
    }
    throw new AssertionError("missing task disposition: " + taskRef);
  }

  private static ArrayNode stringArray(List<String> values) {
    ArrayNode result = JsonNodeFactory.instance.arrayNode();
    values.forEach(result::add);
    return result;
  }

  private static AnalysisRunId run(String value) {
    try {
      return AnalysisRunId.parse(
          "analysis-run:"
              + java.util.HexFormat.of()
                  .formatHex(
                      MessageDigest.getInstance("SHA-256")
                          .digest(value.getBytes(StandardCharsets.UTF_8))));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }
}
