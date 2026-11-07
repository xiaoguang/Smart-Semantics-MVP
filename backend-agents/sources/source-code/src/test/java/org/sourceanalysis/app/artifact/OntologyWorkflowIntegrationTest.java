package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.fail;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionCommand;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionProfile;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionStructuredProvider;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialAdapter;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.runtime.AnalysisExecutionIntent;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.AnalysisStepExecutionRequest;
import org.sourceanalysis.app.runtime.ArtifactQuery;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.CompletedBusinessArtifactReader;
import org.sourceanalysis.app.runtime.LocalRepositoryAnalysisAgent;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor;
import org.sourceanalysis.app.runtime.RepositoryAnalysisRunCoordinator;
import org.sourceanalysis.app.runtime.RunInspection;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;

class OntologyWorkflowIntegrationTest {
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final OntologyProfile PROFILE =
      new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 10, 20, 2_000_000, 2_000_000);
  private static final String INPUT_MARKER = "结构化输入：\n";
  private static final String SCHEMA_MARKER = "\n\n只返回与提供 JSON Schema";

  @Test
  void executesSingleThenCatalogAndReopensThePersistedOntologyCheckpoints() throws Exception {
    try (Fixture fixture = Fixture.create()) {
      OntologyT10CanonicalStoreContractTest.Step05Fixture step05 = fixture.freeze();
      OntologyTaskManifest manifest = OntologyTaskPlanner.plan(step05.corpus(), PROFILE);
      assertThat(manifest.singletons()).hasSize(2);
      assertThat(manifest.pairs()).hasSize(1);

      String manifestFingerprint =
          sha256(new String(manifest.canonicalJson().copyToByteArray(), StandardCharsets.UTF_8));
      OntologyRunInputs singleInputs =
          new OntologyRunInputs(
              OntologyRunInputs.Operation.SINGLE,
              fixture.evidenceInput(step05),
              null,
              null,
              PROFILE,
              manifestFingerprint,
              singletonRefs(manifest),
              null,
              fixture.modelConfigurationReference());

      AnalysisRunReference single =
          fixture.agent.start(AnalysisRunRequest.ontology(singleInputs, step05.sourceBasis()));
      assertThat(fixture.configurationFactoryCalls).isZero();

      AnalysisRunReference finishedSingle =
          fixture.agent.executeStep(
              new AnalysisStepExecutionRequest(
                  single.runId(), AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY, null, null));

      assertThat(finishedSingle.lifecycleState().name()).isEqualTo("FINISHED");
      assertThat(fixture.configurationFactoryCalls).isEqualTo(1);
      assertThat(fixture.command.calls()).isEqualTo(2);

      RunInspection singleInspection = fixture.agent.inspect(single.runId().value());
      AnalysisRunOutput singleOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(fixture.store, single.runId()).orElseThrow();
      assertThat(singleInspection.output()).isEqualTo(singleOutput);
      assertThat(singleOutput.ontologyOutput()).isNotNull();
      assertThat(singleOutput.ontologyOutput().singleCheckpoint()).isNotNull();
      assertThat(singleOutput.ontologyOutput().catalogCheckpoint()).isNull();
      assertThat(singleOutput.ontologyOutput().semanticReviewState())
          .isEqualTo("CANDIDATE_UNREVIEWED");
      assertThat(singleOutput.ontologyOutput().executionComplete()).isTrue();
      assertThat(singleOutput.ontologyOutput().contractComplete()).isTrue();
      assertThat(singleOutput.ontologyOutput().requiredScopeComplete()).isTrue();
      assertThat(singleOutput.businessMaterialCheckpoint()).isNull();
      assertThat(singleOutput.activityCheckpoint()).isNull();
      assertThat(singleOutput.knowledgeCheckpoint()).isNull();
      assertThat(singleOutput.reportCheckpoint()).isNull();
      assertThat(
              fixture.modules.reopen(singleOutput.ontologyOutput().singleCheckpoint()).payloads())
          .hasSize(3);
      new OntologyCheckpointReader(fixture.modules, fixture.steps)
          .reopenSingles(singleOutput.ontologyOutput().singleCheckpoint(), step05.sourceBasis());

      OntologyRunInputs catalogInputs =
          new OntologyRunInputs(
              OntologyRunInputs.Operation.CATALOG,
              fixture.evidenceInput(step05),
              null,
              null,
              PROFILE,
              manifestFingerprint,
              pairRefs(manifest),
              singleOutput.ontologyOutput().singleCheckpoint(),
              fixture.modelConfigurationReference());

      AnalysisRunReference catalog =
          fixture.agent.start(AnalysisRunRequest.ontology(catalogInputs, step05.sourceBasis()));
      fixture.agent.executeStep(
          new AnalysisStepExecutionRequest(
              catalog.runId(), AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY, single.runId(), null));

      assertThat(fixture.configurationFactoryCalls).isEqualTo(2);
      assertThat(fixture.command.calls()).isEqualTo(3);

      AnalysisRunOutput catalogOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(fixture.store, catalog.runId()).orElseThrow();
      assertThat(catalogOutput.ontologyOutput().singleCheckpoint())
          .isEqualTo(singleOutput.ontologyOutput().singleCheckpoint());
      assertThat(catalogOutput.ontologyOutput().catalogCheckpoint()).isNotNull();
      assertThat(catalogOutput.ontologyOutput().semanticReviewState())
          .isEqualTo("CANDIDATE_UNREVIEWED");
      assertThat(catalogOutput.businessMaterialCheckpoint()).isNull();
      assertThat(catalogOutput.activityCheckpoint()).isNull();
      assertThat(catalogOutput.knowledgeCheckpoint()).isNull();
      assertThat(catalogOutput.reportCheckpoint()).isNull();
      assertThat(
              fixture.modules.reopen(catalogOutput.ontologyOutput().catalogCheckpoint()).payloads())
          .hasSize(5);
      new OntologyCheckpointReader(fixture.modules, fixture.steps)
          .reopenSingles(catalogOutput.ontologyOutput().singleCheckpoint(), step05.sourceBasis());
      assertThat(
              fixture.modules.reopen(catalogOutput.ontologyOutput().catalogCheckpoint()).payloads())
          .hasSize(5);

      SelectedSourceBasis basis = fixture.sourceBasis();
      fixture.close();
      try (Fixture reopened = fixture.reopen(basis)) {
        AnalysisRunOutput freshOutput =
            RunStoreBootstrap.reopenAnalysisRunOutput(reopened.store, catalog.runId())
                .orElseThrow();
        assertThat(freshOutput.ontologyOutput().catalogCheckpoint()).isNotNull();

        ArtifactView view =
            reopened.agent.artifact(
                new ArtifactQuery(
                    catalog.runId().value(),
                    BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
                    16 * 1024 * 1024));
        assertThat(view.contentUtf8()).isNotBlank();
        assertThat(view.schemaVersion()).isEqualTo("ontology-catalog-v1");
        assertThat(view.contentUtf8()).doesNotContain("hostPath");
        assertThat(reopened.command.calls()).isZero();
        assertThat(reopened.configurationFactoryCalls).isZero();
      }
    }
  }

  @Test
  void scopedRequestCannotFallThroughLegacyExecutorWithoutUseContext() throws Exception {
    try (Fixture fixture = Fixture.create()) {
      OntologyT10CanonicalStoreContractTest.Step05Fixture step05 = fixture.freeze();
      OntologyTaskManifest manifest = OntologyTaskPlanner.plan(step05.corpus(), PROFILE);
      String manifestFingerprint =
          sha256(new String(manifest.canonicalJson().copyToByteArray(), StandardCharsets.UTF_8));
      OntologyRunInputs inputs =
          new OntologyRunInputs(
              OntologyRunInputs.Operation.SINGLE,
              fixture.evidenceInput(step05),
              null,
              null,
              PROFILE,
              manifestFingerprint,
              singletonRefs(manifest),
              null,
              fixture.modelConfigurationReference(),
              new OntologyRunInputs.ScopedSelection(
                  "FRONTEND_REGISTERED", "0".repeat(64), null, List.of()));
      AnalysisRunReference queued =
          fixture.agent.start(AnalysisRunRequest.ontology(inputs, step05.sourceBasis()));

      assertThatThrownBy(
              () ->
                  fixture.agent.executeStep(
                      new AnalysisStepExecutionRequest(
                          queued.runId(), AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY, null, null)))
          .isExactlyInstanceOf(IllegalArgumentException.class)
          .hasMessage("ONTOLOGY_SCOPED_CONTEXT_INVALID");

      assertThat(fixture.configurationFactoryCalls).isZero();
      assertThat(fixture.command.calls()).isZero();
      assertThat(RunStoreBootstrap.reopenAnalysisRunOutput(fixture.store, queued.runId()))
          .isEmpty();
    }
  }

  @Test
  void reportsIncompletePairScopeWhenOnlyOnePairIsSelectedFromTheFrozenManifest() throws Exception {
    try (Fixture fixture = Fixture.create()) {
      OntologyT10CanonicalStoreContractTest.Step05Fixture step05 = fixture.freeze(3);
      OntologyTaskManifest manifest = OntologyTaskPlanner.plan(step05.corpus(), PROFILE);
      assertThat(manifest.singletons()).hasSize(3);
      assertThat(manifest.pairs()).hasSize(3);

      String manifestFingerprint =
          sha256(new String(manifest.canonicalJson().copyToByteArray(), StandardCharsets.UTF_8));
      AnalysisRunOutput singleOutput = executeAllSingles(fixture, step05, manifest);
      assertThat(fixture.command.calls()).isEqualTo(3);
      assertThat(singleOutput.ontologyOutput().executionComplete()).isTrue();
      assertThat(singleOutput.ontologyOutput().contractComplete()).isTrue();
      assertThat(singleOutput.ontologyOutput().requiredScopeComplete()).isTrue();

      OntologyRunInputs catalogInputs =
          new OntologyRunInputs(
              OntologyRunInputs.Operation.CATALOG,
              fixture.evidenceInput(step05),
              null,
              null,
              PROFILE,
              manifestFingerprint,
              Set.of(manifest.pairs().get(0).taskRef()),
              singleOutput.ontologyOutput().singleCheckpoint(),
              fixture.modelConfigurationReference());
      AnalysisRunReference catalog =
          fixture.agent.start(AnalysisRunRequest.ontology(catalogInputs, step05.sourceBasis()));
      fixture.agent.executeStep(
          new AnalysisStepExecutionRequest(
              catalog.runId(),
              AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY,
              singleOutput.ontologyOutput().singleCheckpoint().address().runId(),
              null));

      AnalysisRunOutput catalogOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(fixture.store, catalog.runId()).orElseThrow();
      assertThat(fixture.command.calls()).isEqualTo(4);
      assertThat(catalogOutput.ontologyOutput().executionComplete()).isTrue();
      assertThat(catalogOutput.ontologyOutput().contractComplete()).isTrue();
      assertThat(catalogOutput.ontologyOutput().requiredScopeComplete()).isFalse();

      JsonNode coverage = catalogCoverage(fixture, catalogOutput);
      assertThat(coverage.path("counts").path("fullManifestPairs").asInt()).isEqualTo(3);
      assertThat(coverage.path("counts").path("selectedPairs").asInt()).isEqualTo(1);
      assertThat(coverage.path("counts").path("notSelectedPairs").asInt()).isEqualTo(2);
      assertThat(coverage.path("requiredScopeComplete").asBoolean()).isFalse();
    }
  }

  @Test
  void acceptsEmptyPairSelectionAndPublishesAFormalRetainedCatalog() throws Exception {
    try (Fixture fixture = Fixture.create()) {
      OntologyT10CanonicalStoreContractTest.Step05Fixture step05 = fixture.freeze();
      OntologyTaskManifest manifest = OntologyTaskPlanner.plan(step05.corpus(), PROFILE);
      assertThat(manifest.pairs()).hasSize(1);
      String manifestFingerprint =
          sha256(new String(manifest.canonicalJson().copyToByteArray(), StandardCharsets.UTF_8));
      AnalysisRunOutput singleOutput = executeAllSingles(fixture, step05, manifest);
      int callsAfterSingles = fixture.command.calls();

      OntologyRunInputs catalogInputs =
          new OntologyRunInputs(
              OntologyRunInputs.Operation.CATALOG,
              fixture.evidenceInput(step05),
              null,
              null,
              PROFILE,
              manifestFingerprint,
              Set.of(),
              singleOutput.ontologyOutput().singleCheckpoint(),
              fixture.modelConfigurationReference());
      AnalysisRunReference catalog =
          fixture.agent.start(AnalysisRunRequest.ontology(catalogInputs, step05.sourceBasis()));
      fixture.agent.executeStep(
          new AnalysisStepExecutionRequest(
              catalog.runId(),
              AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY,
              singleOutput.ontologyOutput().singleCheckpoint().address().runId(),
              null));

      AnalysisRunOutput catalogOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(fixture.store, catalog.runId()).orElseThrow();
      assertThat(fixture.command.calls()).isEqualTo(callsAfterSingles);
      assertThat(catalogOutput.ontologyOutput().catalogCheckpoint()).isNotNull();
      assertThat(catalogOutput.ontologyOutput().executionComplete()).isTrue();
      assertThat(catalogOutput.ontologyOutput().contractComplete()).isTrue();
      assertThat(catalogOutput.ontologyOutput().requiredScopeComplete()).isFalse();
      assertThat(
              fixture.modules.reopen(catalogOutput.ontologyOutput().catalogCheckpoint()).payloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactly(
              "ontology-admission.json",
              "ontology-catalog.json",
              "ontology-coverage.json",
              "ontology-pair-results.jsonl",
              "ontology-source-map.jsonl");
      ArtifactView view =
          fixture.agent.artifact(
              new ArtifactQuery(
                  catalog.runId().value(),
                  BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
                  16 * 1024 * 1024));
      assertThat(view.contentUtf8()).isNotBlank();
      assertThat(view.schemaVersion()).isEqualTo("ontology-catalog-v1");

      JsonNode coverage = catalogCoverage(fixture, catalogOutput);
      assertThat(coverage.path("counts").path("fullManifestPairs").asInt()).isEqualTo(1);
      assertThat(coverage.path("counts").path("selectedPairs").asInt()).isZero();
      assertThat(coverage.path("counts").path("notSelectedPairs").asInt()).isEqualTo(1);
    }

    try (Fixture fixture = Fixture.create()) {
      OntologyT10CanonicalStoreContractTest.Step05Fixture step05 = fixture.freeze(1);
      OntologyTaskManifest manifest = OntologyTaskPlanner.plan(step05.corpus(), PROFILE);
      assertThat(manifest.pairs()).isEmpty();
      String manifestFingerprint =
          sha256(new String(manifest.canonicalJson().copyToByteArray(), StandardCharsets.UTF_8));
      AnalysisRunOutput singleOutput = executeAllSingles(fixture, step05, manifest);
      int callsAfterSingles = fixture.command.calls();

      OntologyRunInputs catalogInputs =
          new OntologyRunInputs(
              OntologyRunInputs.Operation.CATALOG,
              fixture.evidenceInput(step05),
              null,
              null,
              PROFILE,
              manifestFingerprint,
              Set.of(),
              singleOutput.ontologyOutput().singleCheckpoint(),
              fixture.modelConfigurationReference());
      AnalysisRunReference catalog =
          fixture.agent.start(AnalysisRunRequest.ontology(catalogInputs, step05.sourceBasis()));
      fixture.agent.executeStep(
          new AnalysisStepExecutionRequest(
              catalog.runId(),
              AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY,
              singleOutput.ontologyOutput().singleCheckpoint().address().runId(),
              null));

      AnalysisRunOutput catalogOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(fixture.store, catalog.runId()).orElseThrow();
      assertThat(fixture.command.calls()).isEqualTo(callsAfterSingles);
      assertThat(catalogOutput.ontologyOutput().executionComplete()).isTrue();
      assertThat(catalogOutput.ontologyOutput().contractComplete()).isTrue();
      assertThat(catalogOutput.ontologyOutput().requiredScopeComplete()).isTrue();
      assertThat(
              fixture.modules.reopen(catalogOutput.ontologyOutput().catalogCheckpoint()).payloads())
          .hasSize(5);
      JsonNode coverage = catalogCoverage(fixture, catalogOutput);
      assertThat(coverage.path("counts").path("fullManifestPairs").asInt()).isZero();
      assertThat(coverage.path("counts").path("selectedPairs").asInt()).isZero();
      assertThat(coverage.path("counts").path("notSelectedPairs").asInt()).isZero();
    }
  }

  private static AnalysisRunOutput executeAllSingles(
      Fixture fixture,
      OntologyT10CanonicalStoreContractTest.Step05Fixture step05,
      OntologyTaskManifest manifest)
      throws Exception {
    OntologyRunInputs inputs =
        new OntologyRunInputs(
            OntologyRunInputs.Operation.SINGLE,
            fixture.evidenceInput(step05),
            null,
            null,
            PROFILE,
            sha256(new String(manifest.canonicalJson().copyToByteArray(), StandardCharsets.UTF_8)),
            singletonRefs(manifest),
            null,
            fixture.modelConfigurationReference());
    AnalysisRunReference run =
        fixture.agent.start(AnalysisRunRequest.ontology(inputs, step05.sourceBasis()));
    fixture.agent.executeStep(
        new AnalysisStepExecutionRequest(
            run.runId(), AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY, null, null));
    return RunStoreBootstrap.reopenAnalysisRunOutput(fixture.store, run.runId()).orElseThrow();
  }

  private static JsonNode catalogCoverage(Fixture fixture, AnalysisRunOutput output) {
    return fixture.modules.reopen(output.ontologyOutput().catalogCheckpoint()).payloads().stream()
        .filter(payload -> payload.descriptor().fileName().equals("ontology-coverage.json"))
        .map(payload -> CODEC.parseCanonical(payload.canonicalUtf8()))
        .findFirst()
        .orElseThrow();
  }

  @Test
  void queuesBeforeConfigurationAndUsesRealPromptsSchemasAndPairAnswers() throws Exception {
    try (Fixture fixture = Fixture.create()) {
      OntologyT10CanonicalStoreContractTest.Step05Fixture step05 = fixture.freeze();
      OntologyTaskManifest manifest = OntologyTaskPlanner.plan(step05.corpus(), PROFILE);
      Set<String> singletonRefs = singletonRefs(manifest);

      OntologyRunInputs inputs =
          new OntologyRunInputs(
              OntologyRunInputs.Operation.SINGLE,
              fixture.evidenceInput(step05),
              null,
              null,
              PROFILE,
              sha256(
                  new String(manifest.canonicalJson().copyToByteArray(), StandardCharsets.UTF_8)),
              singletonRefs,
              null,
              fixture.modelConfigurationReference());
      AnalysisRunReference queued =
          fixture.agent.start(AnalysisRunRequest.ontology(inputs, step05.sourceBasis()));

      assertThat(fixture.configurationFactoryCalls).isZero();
      fixture.agent.executeStep(
          new AnalysisStepExecutionRequest(
              queued.runId(), AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY, null, null));

      assertThat(fixture.configurationFactoryCalls).isEqualTo(1);
      assertThat(fixture.command.calls()).isEqualTo(2);
      assertThat(fixture.command.prompts()).hasSize(2);
      assertThat(fixture.command.responses()).hasSize(2);

      for (int i = 0; i < fixture.command.prompts().size(); i++) {
        String prompt = fixture.command.prompts().get(i);
        JsonNode input = parsePromptInput(prompt);
        JsonNode response = fixture.command.responses().get(i);

        assertThat(prompt).contains(INPUT_MARKER).contains(SCHEMA_MARKER);
        assertThat(response.path("taskRef").asText()).isIn(singletonRefs);
        assertThat(response.size()).isEqualTo(17);
        assertThat(response.path("schemaVersion").isMissingNode()).isTrue();
        assertThat(response.path("taskKind").isMissingNode()).isTrue();
        assertThat(response.path("contractVersion").isMissingNode()).isTrue();
        assertThat(response.path("semanticState").isMissingNode()).isTrue();
        assertThat(arrayFieldCount(response)).isEqualTo(14);

        for (JsonNode location : input.path("sourceLocations")) {
          JsonNode review =
              findReview(response.path("locationReviews"), location.path("locationRef").asText());
          assertThat(review).isNotNull();
          assertThat(review.path("decision").asText()).isEqualTo("NOT_RELEVANT");
          assertThat(review.path("executionContext").asText())
              .isEqualTo(location.path("executionContext").asText());
          assertThat(review.path("effectKinds").size()).isZero();
          assertThat(review.path("readBindings").size()).isZero();
          assertThat(review.path("writeBindings").size()).isZero();
          assertThat(review.path("quantityRefs").size()).isZero();
          assertThat(review.path("conditionRefs").size()).isZero();
          assertThat(review.path("orderingClaims").size()).isZero();
        }

        JsonNode unknown = response.path("unknowns").get(0);
        assertThat(unknown.path("localId").asText()).matches("[A-Za-z][A-Za-z0-9._-]*");
        assertThat(unknown.path("subjectRef").isNull()).isTrue();
        assertThat(unknown.path("question").asText()).isNotBlank();
        assertThat(unknown.path("reason").asText()).isNotBlank();
        assertThat(unknown.path("factRefs").size()).isZero();
        assertThat(unknown.path("limitations").size()).isGreaterThan(0);
      }

      assertThat(fixture.command.inputs()).hasSize(2);
    }
  }

  @Test
  void rejectsWrongQueuedManifestBeforeConfigurationOrProviderAndDoesNotRetry() throws Exception {
    try (Fixture fixture = Fixture.create()) {
      OntologyT10CanonicalStoreContractTest.Step05Fixture step05 = fixture.freeze();
      OntologyTaskManifest manifest = OntologyTaskPlanner.plan(step05.corpus(), PROFILE);
      OntologyRunInputs inputs =
          new OntologyRunInputs(
              OntologyRunInputs.Operation.SINGLE,
              fixture.evidenceInput(step05),
              null,
              null,
              PROFILE,
              "0".repeat(64),
              singletonRefs(manifest),
              null,
              fixture.modelConfigurationReference());
      AnalysisRunReference queued =
          fixture.agent.start(AnalysisRunRequest.ontology(inputs, step05.sourceBasis()));

      assertThatThrownBy(
              () ->
                  fixture.agent.executeStep(
                      new AnalysisStepExecutionRequest(
                          queued.runId(), AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY, null, null)))
          .isInstanceOf(RuntimeException.class);

      assertThat(fixture.configurationFactoryCalls).isZero();
      assertThat(fixture.command.calls()).isZero();
      assertThat(
              fixture.agent.inspect(queued.runId().value()).analysisRun().lifecycleState().name())
          .isEqualTo("FAILED");

      assertThatThrownBy(
              () ->
                  fixture.agent.executeStep(
                      new AnalysisStepExecutionRequest(
                          queued.runId(), AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY, null, null)))
          .isInstanceOf(RuntimeException.class);
      assertThat(fixture.configurationFactoryCalls).isZero();
      assertThat(fixture.command.calls()).isZero();
    }
  }

  private static OntologyMaterialAdapter newOntologyMaterialAdapter(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      Function<SelectedSourceBasis, SelectedSourceBasis> sourceBasis) {
    return new OntologyMaterialAdapter(modules, steps, () -> sourceBasis.apply(null));
  }

  private static CompletedBusinessArtifactReader newOntologyArtifactReader(
      CanonicalModuleArtifactStore modules) {
    return new org.sourceanalysis.app.runtime.OntologyArtifactReader(modules);
  }

  private static JsonNode parsePromptInput(String prompt) {
    int start = prompt.indexOf(INPUT_MARKER);
    int end = prompt.lastIndexOf(SCHEMA_MARKER);
    if (start < 0 || end <= start) {
      fail("production prompt did not contain the structured-input envelope");
    }
    return CODEC.parseStrictJson(
        ImmutableBytes.copyOf(
            prompt.substring(start + INPUT_MARKER.length(), end).getBytes(StandardCharsets.UTF_8)));
  }

  private static JsonNode findReview(JsonNode reviews, String locationRef) {
    for (JsonNode review : reviews) {
      if (locationRef.equals(review.path("locationRef").asText())) {
        return review;
      }
    }
    return null;
  }

  private static int arrayFieldCount(JsonNode object) {
    int count = 0;
    Iterator<JsonNode> values = object.elements();
    while (values.hasNext()) {
      if (values.next().isArray()) {
        count++;
      }
    }
    return count;
  }

  private static Set<String> singletonRefs(OntologyTaskManifest manifest) {
    LinkedHashSet<String> refs = new LinkedHashSet<>();
    for (OntologyTaskManifest.SingletonTask task : manifest.singletons()) {
      refs.add(task.taskRef());
    }
    return refs;
  }

  private static Set<String> pairRefs(OntologyTaskManifest manifest) {
    LinkedHashSet<String> refs = new LinkedHashSet<>();
    for (OntologyTaskManifest.PairTask task : manifest.pairs()) {
      refs.add(task.taskRef());
    }
    return refs;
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

  private static JsonNode minimalValue(JsonNode schema) {
    if (schema.has("enum") && schema.path("enum").size() > 0) {
      for (JsonNode value : schema.path("enum")) {
        String candidate = value.asText();
        if (candidate.contains("WITHIN")
            || candidate.contains("IN_SCOPE")
            || candidate.contains("SUPPORTED")
            || candidate.contains("COMPLETE")) {
          return value.deepCopy();
        }
      }
      return schema.path("enum").get(0).deepCopy();
    }
    if (schema.path("type").asText().equals("array")) {
      return JsonNodeFactory.instance.arrayNode();
    }
    if (schema.path("type").asText().equals("object")) {
      return objectForRequiredSchema(schema);
    }
    if (schema.path("type").asText().equals("boolean")) {
      return JsonNodeFactory.instance.booleanNode(false);
    }
    if (schema.path("type").asText().equals("integer")
        || schema.path("type").asText().equals("number")) {
      return JsonNodeFactory.instance.numberNode(0);
    }
    return JsonNodeFactory.instance.textNode("fixture");
  }

  private static ObjectNode objectForRequiredSchema(JsonNode schema) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    JsonNode properties = schema.path("properties");
    for (JsonNode required : schema.path("required")) {
      String name = required.asText();
      if (properties.has(name)) {
        result.set(name, minimalValue(properties.path(name)));
      }
    }
    return result;
  }

  private static void setAllowed(ObjectNode target, JsonNode schema, String name, JsonNode value) {
    if (schema.path("properties").has(name)) {
      target.set(name, value);
    }
  }

  private static final class Fixture implements AutoCloseable {
    private final Path storeRoot;
    private final RunStoreHandle store;
    private final CanonicalArtifactPolicyRegistry policies;
    private final CanonicalModuleArtifactStore modules;
    private final CanonicalAnalysisStepArtifactStore steps;
    private final ArtifactControls controls;
    private final FakeCodexCommand command;
    private final LocalRepositoryAnalysisAgent agent;
    private int configurationFactoryCalls;
    private SelectedSourceBasis sourceBasis;
    private boolean closed;

    private Fixture(
        Path storeRoot,
        RunStoreHandle store,
        CanonicalArtifactPolicyRegistry policies,
        CanonicalModuleArtifactStore modules,
        CanonicalAnalysisStepArtifactStore steps,
        ArtifactControls controls,
        FakeCodexCommand command,
        LocalRepositoryAnalysisAgent agent) {
      this.storeRoot = storeRoot;
      this.store = store;
      this.policies = policies;
      this.modules = modules;
      this.steps = steps;
      this.controls = controls;
      this.command = command;
      this.agent = agent;
    }

    static Fixture create() throws Exception {
      Path journal = Files.createTempDirectory("ontology-journal-");
      Path storeRoot = Files.createTempDirectory("ontology-store-");
      RunStoreHandle store = RunStoreBootstrap.openForTest(storeRoot);
      CanonicalArtifactPolicyRegistry policies =
          OntologyT10CanonicalStoreContractTest.policies(CODEC);
      CanonicalModuleArtifactStore modules =
          OntologyT10CanonicalStoreContractTest.moduleStore(store, policies, 512);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyT10CanonicalStoreContractTest.stepStore(store, policies, 512);
      ArtifactControls controls = EntryEvidenceCanonicalStoreContractTest.controls(policies);
      FakeCodexCommand command = new FakeCodexCommand();
      Fixture[] holder = new Fixture[1];
      Function<AnalysisRunId, ModelJobExecutionConfiguration> configFactory =
          runId -> {
            holder[0].configurationFactoryCalls++;
            return configuration(runId, journal, command);
          };
      PersistedOntologyRunExecutor executor =
          new PersistedOntologyRunExecutor(
              store,
              inputs ->
                  newOntologyMaterialAdapter(modules, steps, ignored -> holder[0].sourceBasis())
                      .reopen(inputs.evidenceInput()),
              modules,
              steps,
              configFactory);
      LocalRepositoryAnalysisAgent agent =
          new LocalRepositoryAnalysisAgent(
              store,
              RepositoryAnalysisRunCoordinator.configured(executor::execute),
              null,
              newOntologyArtifactReader(modules));
      Fixture fixture =
          new Fixture(storeRoot, store, policies, modules, steps, controls, command, agent);
      holder[0] = fixture;
      return fixture;
    }

    Fixture reopen(SelectedSourceBasis basis) throws Exception {
      RunStoreHandle reopenedStore = RunStoreBootstrap.open(storeRoot);
      CanonicalModuleArtifactStore reopenedModules =
          OntologyT10CanonicalStoreContractTest.moduleStore(reopenedStore, policies, 512);
      CanonicalAnalysisStepArtifactStore reopenedSteps =
          OntologyT10CanonicalStoreContractTest.stepStore(reopenedStore, policies, 512);
      Path journal = Files.createTempDirectory("ontology-journal-reopened-");
      FakeCodexCommand noCalls = new FakeCodexCommand();
      Fixture[] holder = new Fixture[1];
      Function<AnalysisRunId, ModelJobExecutionConfiguration> configFactory =
          runId -> {
            holder[0].configurationFactoryCalls++;
            return configuration(runId, journal, noCalls);
          };
      PersistedOntologyRunExecutor executor =
          new PersistedOntologyRunExecutor(
              reopenedStore,
              inputs ->
                  newOntologyMaterialAdapter(
                          reopenedModules, reopenedSteps, ignored -> holder[0].sourceBasis())
                      .reopen(inputs.evidenceInput()),
              reopenedModules,
              reopenedSteps,
              configFactory);
      LocalRepositoryAnalysisAgent reopenedAgent =
          new LocalRepositoryAnalysisAgent(
              reopenedStore,
              RepositoryAnalysisRunCoordinator.configured(executor::execute),
              null,
              newOntologyArtifactReader(reopenedModules));
      Fixture reopened =
          new Fixture(
              storeRoot,
              reopenedStore,
              policies,
              reopenedModules,
              reopenedSteps,
              controls,
              noCalls,
              reopenedAgent);
      reopened.sourceBasis = basis;
      holder[0] = reopened;
      return reopened;
    }

    OntologyT10CanonicalStoreContractTest.Step05Fixture freeze() throws Exception {
      OntologyT10CanonicalStoreContractTest.Step05Fixture result =
          OntologyT10CanonicalStoreContractTest.frozenStep05(modules, steps, controls, policies);
      sourceBasis = result.sourceBasis();
      return result;
    }

    OntologyT10CanonicalStoreContractTest.Step05Fixture freeze(int entryCount) throws Exception {
      OntologyT10CanonicalStoreContractTest.Step05Fixture result =
          OntologyT10CanonicalStoreContractTest.frozenStep05(
              modules, steps, controls, policies, entryCount);
      sourceBasis = result.sourceBasis();
      return result;
    }

    OntologyMaterialInput evidenceInput(
        OntologyT10CanonicalStoreContractTest.Step05Fixture step05) {
      return new OntologyMaterialInput(
          step05.stepReference(),
          step05.stepReference().address().runId(),
          step05.sourceBasis(),
          controls,
          org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract.ENTRY_SCHEMA);
    }

    SelectedSourceBasis sourceBasis() {
      if (sourceBasis == null) {
        throw new IllegalStateException("source basis has not been frozen");
      }
      return sourceBasis;
    }

    ArtifactReference modelConfigurationReference() {
      String metadata =
          "model-execution-configuration-v1\nfixture\nfixture-model\nmedium\nread-only";
      return new ArtifactReference(
          new ArtifactId("model-execution-configuration:" + sha256(metadata)),
          new Sha256Digest(sha256(metadata)));
    }

    @Override
    public void close() {
      if (!closed) {
        closed = true;
        store.close();
      }
    }
  }

  private static ModelJobExecutionConfiguration configuration(
      AnalysisRunId runId, Path journal, FakeCodexCommand command) {
    CodexSubscriptionProfile profile =
        new CodexSubscriptionProfile(
            Path.of("/usr/bin/codex"), "fixture-model", "medium", java.time.Duration.ofSeconds(5));
    ModelRuntimeIdentityV1 expectedIdentity =
        new ModelRuntimeIdentityV1("codex_subscription", "fixture-model", "medium", "read-only");
    ModelJobProviderBinding binding =
        new ModelJobProviderBinding(
            "fixture-codex",
            "fixture-quota",
            1,
            new CodexSubscriptionStructuredProvider(profile, command),
            expectedIdentity);
    Map<String, List<String>> routes = new LinkedHashMap<>();
    for (String phase :
        List.of(
            "activity",
            "processGroup",
            "repositorySummary",
            "report",
            "ontologySingleEntry",
            "ontologyEntryPair")) {
      routes.put(phase, List.of(binding.key()));
    }
    return new ModelJobExecutionConfiguration(
        1,
        Map.of(binding.key(), binding),
        routes,
        journal,
        runId,
        null,
        org.sourceanalysis.app.analysis.interpretation.activity.ActivityRetryProfile.defaults(),
        null,
        PROFILE);
  }

  private static final class FakeCodexCommand implements CodexSubscriptionCommand {
    private final List<String> prompts = new ArrayList<>();
    private final List<JsonNode> inputs = new ArrayList<>();
    private final List<JsonNode> responses = new ArrayList<>();
    private int calls;

    @Override
    public ImmutableBytes execute(
        CodexSubscriptionProfile profile, String prompt, ImmutableBytes outputJsonSchema) {
      calls++;
      prompts.add(prompt);
      JsonNode input = parsePromptInput(prompt);
      inputs.add(input);
      ObjectNode schema = (ObjectNode) CODEC.parseCanonical(outputJsonSchema);
      String taskRef = schema.path("properties").path("taskRef").path("const").asText();
      ObjectNode response = responseFor(schema, taskRef, input);
      responses.add(response.deepCopy());
      return CODEC.encodeCanonical(response);
    }

    private static ObjectNode responseFor(ObjectNode schema, String taskRef, JsonNode input) {
      ObjectNode response = JsonNodeFactory.instance.objectNode().put("taskRef", taskRef);
      for (String name :
          List.of(
              "evidenceSelections",
              "facts",
              "conditions",
              "sourceBindings",
              "valueStages",
              "businessCandidates",
              "typeAssessments",
              "quantityComparisons",
              "locationReviews",
              "valueSummaries",
              "correspondences",
              "amendments",
              "unknowns",
              "conflicts")) response.putArray(name);
      ObjectNode ontology = response.putObject("ontology");
      for (String name :
          List.of(
              "objectTypes",
              "identityCandidates",
              "properties",
              "relations",
              "actions",
              "rules",
              "processes",
              "dimensions",
              "measures",
              "metrics")) ontology.putArray(name);
      for (JsonNode location : input.path("sourceLocations")) {
        ObjectNode review = response.withArray("locationReviews").addObject();
        review.put("locationRef", location.path("locationRef").asText());
        review.put("executionContext", location.path("executionContext").asText());
        review
            .put("decision", "NOT_RELEVANT")
            .put("explanation", "Synthetic empty-business reading");
        for (String key :
            List.of(
                "effectKinds",
                "readBindings",
                "writeBindings",
                "quantityRefs",
                "conditionRefs",
                "orderingClaims")) review.putArray(key);
      }
      ObjectNode unknown = response.withArray("unknowns").addObject();
      unknown.put("localId", "unknown-call-1").putNull("subjectRef");
      unknown
          .put("question", "Unknown business meaning")
          .put("reason", "Synthetic unknown reading");
      unknown.putArray("factRefs");
      unknown.putArray("limitations").add("marker-unknown-call-1");
      response
          .putObject("scopeAssessment")
          .put("summary", "Synthetic empty-business reading")
          .put("conclusion", "INSUFFICIENT_EVIDENCE")
          .putArray("limitations");
      return response;
    }

    int calls() {
      return calls;
    }

    List<String> prompts() {
      return prompts;
    }

    List<JsonNode> inputs() {
      return inputs;
    }

    List<JsonNode> responses() {
      return responses;
    }
  }
}
