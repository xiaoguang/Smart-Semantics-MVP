package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsReference;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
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
import org.sourceanalysis.app.runtime.PersistedAnalysisRunRequest;
import org.sourceanalysis.app.runtime.ReaderCandidateRound;

class OntologyT11ContractTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @TempDir Path temporaryDirectory;

  @Test
  void ontologyInputsFreezeTheManifestProfileAndCheckpointOperation() {
    OntologyEvidenceCorpus corpus = OntologyT09T11Fixture.corpus(OntologyT09T11Fixture.context());
    OntologyTaskManifest manifest = OntologyTaskPlanner.plan(corpus, OntologyT09T11Fixture.PROFILE);
    Set<String> selected = new LinkedHashSet<>();
    selected.add(manifest.singletons().get(0).taskRef());
    selected.add(manifest.singletons().get(1).taskRef());

    OntologyRunInputs single = inputs(OntologyRunInputs.Operation.SINGLE, selected, null, manifest);

    assertThat(single.operation()).isEqualTo(OntologyRunInputs.Operation.SINGLE);
    assertThat(single.profile()).isEqualTo(OntologyT09T11Fixture.PROFILE);
    assertThat(single.manifestFingerprint())
        .isEqualTo(OntologyT09T11Fixture.manifestFingerprint(manifest));
    assertThat(single.selectedTaskRefs()).containsExactlyInAnyOrderElementsOf(selected);
    assertThat(single.firstRoundCheckpoint()).isNull();
    assertThat(JSON.valueToTree(single).toString()).doesNotContain("hostPath", "/private/");

    assertThatThrownBy(
            () ->
                inputs(
                    OntologyRunInputs.Operation.SINGLE,
                    selected,
                    OntologyT09T11Fixture.singleCheckpoint(
                        AnalysisRunId.parse("analysis-run:" + "1".repeat(64))),
                    manifest))
        .isInstanceOf(IllegalArgumentException.class);

    assertThatThrownBy(() -> inputs(OntologyRunInputs.Operation.CATALOG, selected, null, manifest))
        .isInstanceOf(IllegalArgumentException.class);

    assertThatThrownBy(
            () ->
                new OntologyRunInputs(
                    OntologyRunInputs.Operation.SINGLE,
                    OntologyT09T11Fixture.materialInput(),
                    new ProgramGraphsReference(
                        OntologyT09T11Fixture.step(AnalysisStepKey.APPLICATION_DISCOVERY)),
                    null,
                    OntologyT09T11Fixture.PROFILE,
                    OntologyT09T11Fixture.manifestFingerprint(manifest),
                    selected,
                    null,
                    OntologyT09T11Fixture.modelConfigurationRef()))
        .isInstanceOf(IllegalArgumentException.class);

    assertThatThrownBy(
            () ->
                new OntologyRunInputs(
                    OntologyRunInputs.Operation.SINGLE,
                    OntologyT09T11Fixture.materialInput(),
                    null,
                    OntologyT09T11Fixture.step(AnalysisStepKey.PROGRAM_GRAPHS),
                    OntologyT09T11Fixture.PROFILE,
                    OntologyT09T11Fixture.manifestFingerprint(manifest),
                    selected,
                    null,
                    OntologyT09T11Fixture.modelConfigurationRef()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void ontologyRequestQueuesAsV7AndReopensTheWholeFrozenDto() throws Exception {
    OntologyEvidenceCorpus corpus = OntologyT09T11Fixture.corpus(OntologyT09T11Fixture.context());
    OntologyTaskManifest manifest = OntologyTaskPlanner.plan(corpus, OntologyT09T11Fixture.PROFILE);
    Set<String> selected =
        Set.of(manifest.singletons().get(0).taskRef(), manifest.singletons().get(1).taskRef());
    OntologyRunInputs inputs = inputs(OntologyRunInputs.Operation.SINGLE, selected, null, manifest);
    AnalysisRunRequest request =
        AnalysisRunRequest.ontology(inputs, inputs.evidenceInput().expectedSourceBasis());

    assertThat(request.requestKind()).isEqualTo(AnalysisRunRequest.RequestKind.ONTOLOGY_ANALYSIS);
    assertThat(request.ontologyInputs()).isEqualTo(inputs);

    AnalysisRunReference queued;
    try (RunStoreHandle store = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      queued = RunStoreBootstrap.queueAnalysisRun(store, request);
      PersistedAnalysisRunRequest persisted =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queued.runId());
      assertThat(persisted.analysisRun()).isEqualTo(queued);
      assertThat(persisted.request()).isEqualTo(request);
      assertThat(persisted.canonicalJson().copyToByteArray())
          .asString(StandardCharsets.UTF_8)
          .contains("analysis-run-request-v7")
          .contains(inputs.manifestFingerprint())
          .contains("maxModelInputBytes", "ratioNumerator");
    }

    try (RunStoreHandle store = RunStoreBootstrap.open(temporaryDirectory)) {
      PersistedAnalysisRunRequest reopened =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queued.runId());
      assertThat(reopened.request()).isEqualTo(request);
      assertThat(reopened.request().ontologyInputs().selectedTaskRefs())
          .containsExactlyInAnyOrderElementsOf(selected);
      assertThat(reopened.request().ontologyInputs().profile())
          .isEqualTo(request.ontologyInputs().profile());
    }
  }

  @Test
  void persistedV7RequestRejectsAnUnknownTopLevelKey() throws Exception {
    OntologyTaskManifest manifest =
        OntologyTaskPlanner.plan(
            OntologyT09T11Fixture.corpus(OntologyT09T11Fixture.context()),
            OntologyT09T11Fixture.PROFILE);
    AnalysisRunRequest request =
        AnalysisRunRequest.ontology(
            inputs(
                OntologyRunInputs.Operation.SINGLE,
                Set.of(manifest.singletons().get(0).taskRef()),
                null,
                manifest),
            OntologyT09T11Fixture.materialInput().expectedSourceBasis());

    AnalysisRunReference queued;
    try (RunStoreHandle store = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      queued = RunStoreBootstrap.queueAnalysisRun(store, request);
    }

    Path requestJson = storedJsonContaining(temporaryDirectory, "analysis-run-request-v7");
    ObjectNode tampered = (ObjectNode) JSON.readTree(Files.readAllBytes(requestJson));
    tampered.put("unexpectedTopLevelKey", "bad");
    Files.write(requestJson, CODEC.encodeCanonical(tampered).copyToByteArray());

    try (RunStoreHandle store = RunStoreBootstrap.open(temporaryDirectory)) {
      assertThatThrownBy(
              () -> RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queued.runId()))
          .isInstanceOf(RuntimeException.class);
    }
  }

  @Test
  void ontologyOutputPersistsAsV11WithoutHistoricalOutputFields() throws Exception {
    OntologyTaskManifest manifest =
        OntologyTaskPlanner.plan(
            OntologyT09T11Fixture.corpus(OntologyT09T11Fixture.context()),
            OntologyT09T11Fixture.PROFILE);
    AnalysisRunRequest request =
        AnalysisRunRequest.ontology(
            inputs(
                OntologyRunInputs.Operation.SINGLE,
                Set.of(manifest.singletons().get(0).taskRef()),
                null,
                manifest),
            OntologyT09T11Fixture.materialInput().expectedSourceBasis());

    AnalysisRunReference queued;
    AnalysisRunOutput output;
    try (RunStoreHandle store = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      queued = RunStoreBootstrap.queueAnalysisRun(store, request);
      OntologyRunOutput ontologyOutput =
          new OntologyRunOutput(
              OntologyRunOutput.Kind.ONTOLOGY_SINGLE,
              OntologyT09T11Fixture.singleCheckpoint(queued.runId()),
              null,
              OntologyT09T11Fixture.materialInput().step05Reference(),
              OntologyT09T11Fixture.materialInput().expectedSourceBasis(),
              OntologyT09T11Fixture.manifestFingerprint(manifest),
              true,
              true,
              true,
              "CANDIDATE_UNREVIEWED");
      output = AnalysisRunOutput.ontology(ontologyOutput);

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

      assertThat(output.ontologyOutput()).isEqualTo(ontologyOutput);
      assertThat(output.businessMaterialCheckpoint()).isNull();
      assertThat(output.activityCheckpoint()).isNull();
      assertThat(output.knowledgeCheckpoint()).isNull();
      assertThat(output.reportCheckpoint()).isNull();
      assertThat(output.readingMaterialCheckpoint()).isNull();
      assertThat(output.activityBatchComplete()).isFalse();
      assertThat(RunStoreBootstrap.reopenAnalysisRunOutput(store, queued.runId())).contains(output);
    }

    JsonNode stored =
        JSON.readTree(
            Files.readAllBytes(
                storedJsonContaining(temporaryDirectory, "analysis-run-output-v11")));
    assertThat(stored.path("schemaVersion").asText()).isEqualTo("analysis-run-output-v11");
    assertThat(stored.path("ontologyOutput").isObject()).isTrue();
    assertThat(stored.has("businessMaterialCheckpoint")).isFalse();
    assertThat(stored.has("activityCheckpoint")).isFalse();
    assertThat(stored.has("reportCheckpoint")).isFalse();
  }

  @Test
  void legacyMaterialOutputStillRoundTripsWithoutAnOntologyField() throws Exception {
    AnalysisRunReference queued;
    AnalysisRunOutput legacyOutput;

    try (RunStoreHandle store = RunStoreBootstrap.openForTest(temporaryDirectory)) {
      queued = RunStoreBootstrap.queueAnalysisRun(store, legacyRequest());
      ModulePublicationReference materials =
          new ModulePublicationReference(
              new AnalysisStepModuleAddress(
                  queued.runId(),
                  AnalysisStepKey.FLOW_INTERPRETATION,
                  10,
                  "business-material-builder"),
              ModuleArtifactRoot.parse("module-root:" + "1".repeat(64)),
              ModuleReceiptId.parse("module-receipt:" + "2".repeat(64)),
              new Sha256Digest("3".repeat(64)));
      legacyOutput =
          new AnalysisRunOutput(queued.runId(), materials, null, null, null, null, false);

      RunStoreBootstrap.transitionAnalysisRun(
          store,
          queued.runId(),
          AnalysisRunLifecycleState.QUEUED,
          AnalysisRunLifecycleState.RUNNING);
      RunStoreBootstrap.recordAnalysisRunOutput(store, queued.runId(), legacyOutput);
      RunStoreBootstrap.transitionAnalysisRun(
          store,
          queued.runId(),
          AnalysisRunLifecycleState.RUNNING,
          AnalysisRunLifecycleState.FINISHED);

      assertThat(RunStoreBootstrap.reopenAnalysisRunOutput(store, queued.runId()))
          .contains(legacyOutput);
    }

    JsonNode stored =
        JSON.readTree(
            Files.readAllBytes(storedJsonContaining(temporaryDirectory, "analysis-run-output-v3")));
    assertThat(stored.path("schemaVersion").asText()).isEqualTo("analysis-run-output-v3");
    assertThat(stored.has("ontologyOutput")).isFalse();
  }

  @Test
  void ontologyExecutionRequestsUseOnlyTheTwoNewIntentsAndNoMaterialId() {
    AnalysisRunId run = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
    AnalysisRunId firstBatch = AnalysisRunId.parse("analysis-run:" + "b".repeat(64));

    assertThat(
            new AnalysisStepExecutionRequest(
                run, AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY, null, null))
        .isEqualTo(
            new AnalysisStepExecutionRequest(
                run, AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY, null, null));
    assertThat(
            new AnalysisStepExecutionRequest(
                run, AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY, firstBatch, null))
        .isEqualTo(
            new AnalysisStepExecutionRequest(
                run, AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY, firstBatch, null));

    assertThatThrownBy(
            () ->
                new AnalysisStepExecutionRequest(
                    run, AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY, firstBatch, null))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                new AnalysisStepExecutionRequest(
                    run, AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY, null, null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static OntologyRunInputs inputs(
      OntologyRunInputs.Operation operation,
      Set<String> selectedTaskRefs,
      ModulePublicationReference firstRoundCheckpoint,
      OntologyTaskManifest manifest) {
    return new OntologyRunInputs(
        operation,
        OntologyT09T11Fixture.materialInput(),
        null,
        null,
        OntologyT09T11Fixture.PROFILE,
        OntologyT09T11Fixture.manifestFingerprint(manifest),
        selectedTaskRefs,
        firstRoundCheckpoint,
        OntologyT09T11Fixture.modelConfigurationRef());
  }

  private static AnalysisRunRequest legacyRequest() {
    return new AnalysisRunRequest(
        ArtifactId.parse("source-registration:" + "a".repeat(64)),
        ref("frozen-repository-request", 'b'),
        ref("profile-bundle", 'c'),
        ref("resource-budget", 'd'),
        ref("toolchain", 'e'),
        ref("schema-bundle", 'f'),
        ref("prompt-bundle", '1'),
        null,
        ref("artifact-policy-registry", '2'),
        ref("candidate-series", '3'),
        ReaderCandidateRound.ROUND_1,
        null,
        List.of());
  }

  private static ArtifactReference ref(String prefix, char value) {
    return new ArtifactReference(
        ArtifactId.parse(prefix + ":" + String.valueOf(value).repeat(64)),
        new Sha256Digest(String.valueOf(value).repeat(64)));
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
