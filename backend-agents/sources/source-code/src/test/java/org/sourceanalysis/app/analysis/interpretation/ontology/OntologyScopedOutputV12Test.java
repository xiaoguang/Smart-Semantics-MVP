package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.AnalysisExecutionIntent;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.AnalysisStepExecutionRequest;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest;

class OntologyScopedOutputV12Test {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @TempDir Path temporaryDirectory;

  @Test
  void scopedSingleOutputPersistsAsV12WithRunOwnedStep06Reference() throws Exception {
    OntologyTaskManifest manifest = manifest();
    Set<String> selected =
        Set.of(manifest.singletons().get(0).taskRef(), manifest.singletons().get(1).taskRef());
    AnalysisRunRequest request =
        scopedRequest(OntologyRunInputs.Operation.SINGLE, selected, null, manifest);

    AnalysisRunReference queued;
    AnalysisRunOutput output;
    try (RunStoreHandle store = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      queued = RunStoreBootstrap.queueAnalysisRun(store, request);
      output = AnalysisRunOutput.ontology(scopedSingleOutput(queued.runId(), manifest));

      RunStoreBootstrap.transitionAnalysisRun(
          store,
          queued.runId(),
          AnalysisRunLifecycleState.QUEUED,
          AnalysisRunLifecycleState.RUNNING);
      RunStoreBootstrap.recordAnalysisRunOutput(store, queued.runId(), output);
      RunStoreBootstrap.transitionAnalysisRun(
          store,
          queued.runId(),
          AnalysisRunLifecycleState.RUNNING,
          AnalysisRunLifecycleState.FINISHED);
    }

    try (RunStoreHandle store = RunStoreBootstrap.open(temporaryDirectory)) {
      PersistedAnalysisRunRequest reopenedRequest =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queued.runId());
      assertThat(reopenedRequest.request()).isEqualTo(request);
      assertThat(reopenedRequest.request().ontologyInputs().scopeSelection().readingKind())
          .isNull();

      AnalysisRunOutput reopenedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, queued.runId()).orElseThrow();
      assertThat(reopenedOutput).isEqualTo(output);
      assertThat(reopenedOutput.ontologyOutput().manifestFingerprint())
          .isEqualTo(reopenedRequest.request().ontologyInputs().manifestFingerprint());
      assertThat(reopenedOutput.ontologyOutput().evidencePublication())
          .isEqualTo(reopenedRequest.request().ontologyInputs().evidenceInput().step05Reference());
      assertThat(reopenedOutput.ontologyOutput().sourceBasis())
          .isEqualTo(reopenedRequest.request().selectedSourceBasis());
      assertThat(reopenedOutput.ontologyOutput().kind().name())
          .isEqualTo("ONTOLOGY_SCOPED_SINGLE");
      assertThat(reopenedOutput.ontologyOutput().catalogCheckpoint()).isNull();
      assertThat(reopenedOutput.ontologyOutput().singleCheckpoint()).isNotNull();
      assertThat(
              ((AnalysisStepModuleAddress)
                      reopenedOutput.ontologyOutput().singleCheckpoint().address())
                  .runId())
          .isEqualTo(queued.runId());
      assertHistoricalOutputFieldsAreAbsent(reopenedOutput);
    }

    JsonNode stored =
        JSON.readTree(
            Files.readAllBytes(
                storedJsonContaining(temporaryDirectory, "analysis-run-output-v12")));
    assertThat(stored.path("schemaVersion").asText()).isEqualTo("analysis-run-output-v12");
    assertThat(stored.path("ontologyOutput").path("kind").asText())
        .isEqualTo("ONTOLOGY_SCOPED_SINGLE");
    assertHistoricalJsonFieldsAreAbsent(stored);
  }

  @Test
  void scopedCatalogOutputPersistsAsV12WithNullFirstRoundAndRejectsWrongOperation() throws Exception {
    OntologyTaskManifest manifest = manifest();
    Set<String> selected = Set.of(manifest.pairs().get(0).taskRef());
    AnalysisRunRequest request =
        scopedRequest(
            OntologyRunInputs.Operation.CATALOG,
            selected,
            OntologyUseKind.COMPUTATION,
            manifest);

    AnalysisRunReference queued;
    AnalysisRunOutput output;
    try (RunStoreHandle store = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      queued = RunStoreBootstrap.queueAnalysisRun(store, request);
      RunStoreBootstrap.transitionAnalysisRun(
          store,
          queued.runId(),
          AnalysisRunLifecycleState.QUEUED,
          AnalysisRunLifecycleState.RUNNING);

      assertThatThrownBy(
              () ->
                  RunStoreBootstrap.recordAnalysisRunOutput(
                      store,
                      queued.runId(),
                      AnalysisRunOutput.ontology(scopedSingleOutput(queued.runId(), manifest))))
          .isInstanceOf(RuntimeException.class);

      output = AnalysisRunOutput.ontology(scopedCatalogOutput(queued.runId(), manifest));
      RunStoreBootstrap.recordAnalysisRunOutput(store, queued.runId(), output);
      RunStoreBootstrap.transitionAnalysisRun(
          store,
          queued.runId(),
          AnalysisRunLifecycleState.RUNNING,
          AnalysisRunLifecycleState.FINISHED);
    }

    try (RunStoreHandle store = RunStoreBootstrap.open(temporaryDirectory)) {
      PersistedAnalysisRunRequest reopenedRequest =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queued.runId());
      assertThat(reopenedRequest.request()).isEqualTo(request);
      assertThat(reopenedRequest.request().ontologyInputs().firstRoundCheckpoint()).isNull();
      assertThat(reopenedRequest.request().ontologyInputs().scopeSelection().readingKind())
          .isEqualTo(OntologyUseKind.COMPUTATION);
      assertThat(reopenedRequest.request().ontologyInputs().scopeSelection().prerequisiteRuns())
          .isEmpty();

      AnalysisRunOutput reopenedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, queued.runId()).orElseThrow();
      assertThat(reopenedOutput).isEqualTo(output);
      assertThat(reopenedOutput.ontologyOutput().manifestFingerprint())
          .isEqualTo(reopenedRequest.request().ontologyInputs().manifestFingerprint());
      assertThat(reopenedOutput.ontologyOutput().evidencePublication())
          .isEqualTo(reopenedRequest.request().ontologyInputs().evidenceInput().step05Reference());
      assertThat(reopenedOutput.ontologyOutput().sourceBasis())
          .isEqualTo(reopenedRequest.request().selectedSourceBasis());
      assertThat(reopenedOutput.ontologyOutput().kind().name())
          .isEqualTo("ONTOLOGY_SCOPED_CATALOG");
      assertThat(reopenedOutput.ontologyOutput().singleCheckpoint()).isNull();
      assertThat(reopenedOutput.ontologyOutput().catalogCheckpoint()).isNotNull();
      assertThat(
              ((AnalysisStepModuleAddress)
                      reopenedOutput.ontologyOutput().catalogCheckpoint().address())
                  .runId())
          .isEqualTo(queued.runId());
      assertHistoricalOutputFieldsAreAbsent(reopenedOutput);
    }

    JsonNode stored =
        JSON.readTree(
            Files.readAllBytes(
                storedJsonContaining(temporaryDirectory, "analysis-run-output-v12")));
    assertThat(stored.path("schemaVersion").asText()).isEqualTo("analysis-run-output-v12");
    assertThat(stored.path("ontologyOutput").path("kind").asText())
        .isEqualTo("ONTOLOGY_SCOPED_CATALOG");
    assertThat(stored.path("ontologyOutput").path("singleCheckpoint").isNull()).isTrue();
    assertHistoricalJsonFieldsAreAbsent(stored);
  }

  @Test
  void ontologyV11AndV12WiresKeepLegacyShapesAndRejectCrossVersionKinds() {
    OntologyTaskManifest manifest = manifest();
    AnalysisRunId run = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
    OntologyRuntimeCodec codec = new OntologyRuntimeCodec();

    OntologyRunOutput legacySingle = legacySingleOutput(run, manifest);
    OntologyRunOutput legacyCatalog = legacyCatalogOutput(run, manifest);
    ObjectNode v11Single =
        canonicalTree(codec.outputJson(AnalysisRunOutput.ontology(legacySingle)));
    ObjectNode v11Catalog =
        canonicalTree(codec.outputJson(AnalysisRunOutput.ontology(legacyCatalog)));
    assertThat(v11Single.path("schemaVersion").asText())
        .isEqualTo("analysis-run-output-v11");
    assertThat(v11Catalog.path("schemaVersion").asText())
        .isEqualTo("analysis-run-output-v11");
    assertThat(codec.outputFromJson(v11Single).ontologyOutput()).isEqualTo(legacySingle);
    assertThat(codec.outputFromJson(v11Catalog).ontologyOutput()).isEqualTo(legacyCatalog);

    ObjectNode v11ScopedKind = v11Single.deepCopy();
    v11ScopedKind.with("ontologyOutput").put("kind", "ONTOLOGY_SCOPED_SINGLE");
    assertWireRejected(codec, v11ScopedKind);

    ObjectNode v11NullFirstCatalog = v11Catalog.deepCopy();
    v11NullFirstCatalog.with("ontologyOutput").putNull("singleCheckpoint");
    assertWireRejected(codec, v11NullFirstCatalog);

    OntologyRunOutput scopedSingle = scopedSingleOutput(run, manifest);
    OntologyRunOutput scopedCatalog = scopedCatalogOutput(run, manifest);
    ObjectNode v12Single =
        canonicalTree(codec.outputJson(AnalysisRunOutput.ontology(scopedSingle)));
    ObjectNode v12Catalog =
        canonicalTree(codec.outputJson(AnalysisRunOutput.ontology(scopedCatalog)));
    assertThat(v12Single.path("schemaVersion").asText())
        .isEqualTo("analysis-run-output-v12");
    assertThat(v12Catalog.path("schemaVersion").asText())
        .isEqualTo("analysis-run-output-v12");
    assertThat(codec.outputFromJson(v12Single).ontologyOutput()).isEqualTo(scopedSingle);
    assertThat(codec.outputFromJson(v12Catalog).ontologyOutput()).isEqualTo(scopedCatalog);

    ObjectNode v12LegacyKind = v12Single.deepCopy();
    v12LegacyKind.with("ontologyOutput").put("kind", "ONTOLOGY_SINGLE");
    assertWireRejected(codec, v12LegacyKind);

    ObjectNode v12InvalidPair = v12Single.deepCopy();
    ObjectNode invalidOntology = v12InvalidPair.with("ontologyOutput");
    invalidOntology.putNull("singleCheckpoint");
    invalidOntology.set(
        "catalogCheckpoint",
        v12Catalog.path("ontologyOutput").path("catalogCheckpoint").deepCopy());
    assertWireRejected(codec, v12InvalidPair);
  }

  @Test
  void scopedConsolidationIntentAllowsOnlyNullUpstreamAndMaterial() {
    AnalysisRunId run = AnalysisRunId.parse("analysis-run:" + "b".repeat(64));
    AnalysisRunId upstream = AnalysisRunId.parse("analysis-run:" + "c".repeat(64));

    assertThatThrownBy(
            () ->
                new AnalysisStepExecutionRequest(
                    run, AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY, null, null))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(
            new AnalysisStepExecutionRequest(
                run, AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY, null, null))
        .isEqualTo(
            new AnalysisStepExecutionRequest(
                run, AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY, null, null));

    assertThatThrownBy(
            () ->
                new AnalysisStepExecutionRequest(
                    run, AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY, upstream, null))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                new AnalysisStepExecutionRequest(
                    run,
                    AnalysisExecutionIntent.CONSOLIDATE_SCOPED_ONTOLOGY,
                    null,
                    "material"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static OntologyTaskManifest manifest() {
    return OntologyTaskPlanner.plan(
        OntologyT09T11Fixture.corpus(OntologyT09T11Fixture.context()),
        OntologyT09T11Fixture.PROFILE);
  }

  private static AnalysisRunRequest scopedRequest(
      OntologyRunInputs.Operation operation,
      Set<String> selected,
      OntologyUseKind readingKind,
      OntologyTaskManifest manifest) {
    OntologyRunInputs inputs =
        new OntologyRunInputs(
            operation,
            OntologyT09T11Fixture.materialInput(),
            null,
            null,
            OntologyT09T11Fixture.PROFILE,
            OntologyT09T11Fixture.manifestFingerprint(manifest),
            selected,
            null,
            OntologyT09T11Fixture.modelConfigurationRef(),
            new OntologyRunInputs.ScopedSelection(
                "FRONTEND_REGISTERED", "a".repeat(64), readingKind, List.of()));
    return AnalysisRunRequest.ontology(inputs, inputs.evidenceInput().expectedSourceBasis());
  }

  private static OntologyRunOutput scopedSingleOutput(
      AnalysisRunId run, OntologyTaskManifest manifest) {
    return new OntologyRunOutput(
        OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE,
        OntologyT09T11Fixture.singleCheckpoint(run),
        null,
        OntologyT09T11Fixture.materialInput().step05Reference(),
        OntologyT09T11Fixture.materialInput().expectedSourceBasis(),
        OntologyT09T11Fixture.manifestFingerprint(manifest),
        true,
        true,
        true,
        "CANDIDATE_UNREVIEWED");
  }

  private static OntologyRunOutput scopedCatalogOutput(
      AnalysisRunId run, OntologyTaskManifest manifest) {
    return new OntologyRunOutput(
        OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
        null,
        catalogCheckpoint(run),
        OntologyT09T11Fixture.materialInput().step05Reference(),
        OntologyT09T11Fixture.materialInput().expectedSourceBasis(),
        OntologyT09T11Fixture.manifestFingerprint(manifest),
        true,
        true,
        true,
        "CANDIDATE_UNREVIEWED");
  }

  private static OntologyRunOutput legacySingleOutput(
      AnalysisRunId run, OntologyTaskManifest manifest) {
    return new OntologyRunOutput(
        OntologyRunOutput.Kind.ONTOLOGY_SINGLE,
        OntologyT09T11Fixture.singleCheckpoint(run),
        null,
        OntologyT09T11Fixture.materialInput().step05Reference(),
        OntologyT09T11Fixture.materialInput().expectedSourceBasis(),
        OntologyT09T11Fixture.manifestFingerprint(manifest),
        true,
        true,
        true,
        "CANDIDATE_UNREVIEWED");
  }

  private static OntologyRunOutput legacyCatalogOutput(
      AnalysisRunId run, OntologyTaskManifest manifest) {
    return new OntologyRunOutput(
        OntologyRunOutput.Kind.ONTOLOGY_CATALOG,
        OntologyT09T11Fixture.singleCheckpoint(run),
        catalogCheckpoint(run),
        OntologyT09T11Fixture.materialInput().step05Reference(),
        OntologyT09T11Fixture.materialInput().expectedSourceBasis(),
        OntologyT09T11Fixture.manifestFingerprint(manifest),
        true,
        true,
        true,
        "CANDIDATE_UNREVIEWED");
  }

  private static ModulePublicationReference catalogCheckpoint(AnalysisRunId run) {
    String hash = OntologyT09T11Fixture.sha256("catalog-checkpoint-" + run.value());
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            run,
            AnalysisStepKey.REPOSITORY_KNOWLEDGE,
            6,
            "ontology-catalog-publisher"),
        ModuleArtifactRoot.parse("module-root:" + hash),
        ModuleReceiptId.parse("module-receipt:" + hash),
        Sha256Digest.parse(hash));
  }

  private static ObjectNode canonicalTree(ObjectNode value) {
    return (ObjectNode) CODEC.parseCanonical(CODEC.encodeCanonical(value));
  }

  private static void assertWireRejected(OntologyRuntimeCodec codec, ObjectNode value) {
    assertThatThrownBy(() -> codec.outputFromJson(canonicalTree(value)))
        .isInstanceOf(RuntimeException.class);
  }

  private static void assertHistoricalOutputFieldsAreAbsent(AnalysisRunOutput output) {
    assertThat(output.businessMaterialCheckpoint()).isNull();
    assertThat(output.activityCheckpoint()).isNull();
    assertThat(output.knowledgeCheckpoint()).isNull();
    assertThat(output.reportCheckpoint()).isNull();
    assertThat(output.readingMaterialCheckpoint()).isNull();
    assertThat(output.activityBatchComplete()).isFalse();
  }

  private static void assertHistoricalJsonFieldsAreAbsent(JsonNode value) {
    assertThat(value.has("businessMaterialCheckpoint")).isFalse();
    assertThat(value.has("activityCheckpoint")).isFalse();
    assertThat(value.has("knowledgeCheckpoint")).isFalse();
    assertThat(value.has("reportCheckpoint")).isFalse();
    assertThat(value.has("readingMaterialCheckpoint")).isFalse();
    assertThat(value.has("activityBatchComplete")).isFalse();
  }

  private static Path storedJsonContaining(Path root, String marker) throws Exception {
    try (var paths = Files.walk(root)) {
      return paths
          .filter(Files::isRegularFile)
          .filter(path -> path.getFileName().toString().endsWith(".json"))
          .filter(
              path -> {
                try {
                  return Files.readString(path, StandardCharsets.UTF_8).contains(marker);
                } catch (Exception failure) {
                  return false;
                }
              })
          .findFirst()
          .orElseThrow(() -> new AssertionError("no persisted JSON contains " + marker));
    }
  }
}
