package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.adapter.cli.SourceAnalysisTestPolicyRegistry;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.code.publish.JavaCodeIndexReader;
import org.sourceanalysis.app.analysis.discovery.ApplicationDiscoveryReference;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendToolIdentity;
import org.sourceanalysis.app.analysis.discovery.frontend.NodeFrontendSyntaxTool;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsReference;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader;
import org.sourceanalysis.app.analysis.inventory.SourcePreparationPublisher;
import org.sourceanalysis.app.analysis.inventory.SourcePreparationReader;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.analysis.persistence.publish.PersistenceMaterialReader;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactStoreLimits;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.FileSystemCanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.FileSystemCanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.capture.preparation.PreparedSourceArchive;
import org.sourceanalysis.app.runtime.SelectedSourceBasisProjector;

/** Read-only consumption of the native-CLI products; only the model transport is scripted. */
class TechnicalPortabilityMaterialHandoffIT {
  @Test
  void realSavedMaterialsReachTheActualRequestAndKeepDiagnosticsProgramSide() throws Exception {
    var json = new ObjectMapper();
    var canonical = new CanonicalJsonCodec();
    String selectedWork = System.getProperty("sourceanalysis.portability.workDirectory");
    assertThat(selectedWork).as("mandatory completed native acceptance directory").isNotBlank();
    Path root = Path.of(selectedWork);
    var variants = json.readTree(root.resolve("completed-variants.json").toFile());
    assertThat(variants.size()).isEqualTo(2);
    var limits = new ArtifactStoreLimits(128, 4_194_304, 16_777_216, 4096);
    var profile =
        new OntologyProfile(Set.of(), true, Set.of(), 1, 20, 10, 10, 1_000_000, 1_000_000);
    var runtime =
        new ModelRuntimeIdentityV1("codex_subscription", "p09-fixture-model", "xhigh", "read-only");
    for (String variant : List.of("direct", "transitive")) {
      Path work = root.resolve(variant);
      var owner = AnalysisRunId.parse(variants.path(variant).path("entryRun").asText());
      try (var store = RunStoreBootstrap.open(work.resolve("store"))) {
        var policies =
            SourceAnalysisTestPolicyRegistry.load(
                Path.of(
                    "tools/repository-run/technical-portability-entry-evidence-artifact-policy-set.json"),
                canonical);
        var modules =
            new FileSystemCanonicalModuleArtifactStore(store, canonical, policies, limits);
        var steps =
            new FileSystemCanonicalAnalysisStepArtifactStore(store, canonical, policies, limits);
        var sourcePolicies = SourcePreparationPublisher.semanticPolicies(canonical);
        var sourceModules =
            new FileSystemCanonicalModuleArtifactStore(store, canonical, sourcePolicies, limits);
        var sourceSteps =
            new FileSystemCanonicalAnalysisStepArtifactStore(
                store, canonical, sourcePolicies, limits);
        var archive =
            new PreparedSourceArchive(work.resolve("preparations/prepared-source-archive"));
        var sourceReader = new SourcePreparationReader(sourceModules, sourceSteps, archive);
        var request = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, owner).request();
        var basis = request.selectedSourceBasis();
        var freshBasis =
            SelectedSourceBasisProjector.fromPrepared(
                sourceReader.reopen(basis.preparedSource().publication()));
        assertThat(freshBasis).isEqualTo(basis);
        var output =
            RunStoreBootstrap.reopenAnalysisRunOutput(store, owner).orElseThrow().technicalOutput();
        var controls = steps.reopen(output.entryEvidence()).receipt().controls();
        var corpus =
            new OntologyMaterialAdapter(modules, steps, () -> freshBasis)
                .reopen(
                    new OntologyMaterialInput(
                        output.entryEvidence(),
                        owner,
                        freshBasis,
                        controls,
                        EntryEvidenceContract.V2_ENTRY_SCHEMA));
        var sourceRef = new VerifiedSourceInventoryReference(basis.preparedSource().publication());
        var sources = new PreparedVerifiedSourceTextReader(sourceReader, archive).reopen(sourceRef);
        var navigation = new ProgramGraphsReference(output.navigation());
        var code = new JavaCodeIndexReader(steps).reopen(navigation);
        var persistence =
            new PersistenceMaterialReader(steps, sourceSteps)
                .reopenOntologyTechnicalSupport(
                    output.persistence(),
                    output.persistence().address().runId(),
                    sourceRef,
                    new ApplicationDiscoveryReference(output.applicationDiscovery()),
                    navigation,
                    steps.reopen(output.navigation()).receipt().controls(),
                    steps.reopen(output.persistence()).receipt().controls(),
                    basis.snapshotId().value());
        corpus =
            corpus.withSourceSupport(
                new OntologySourceSupport(basis, code.catalog(), sources, persistence));
        var tool =
            new NodeFrontendSyntaxTool(
                Path.of(System.getProperty("sourceanalysis.portability.nodeExecutable")),
                FrontendToolIdentity.frameworkHelperScript(),
                Duration.ofSeconds(10),
                1_048_576);
        var materials = new OntologyReadingProjector(tool).prepareUses(corpus);
        var manifest = OntologyTaskPlanner.planUses(corpus, materials, profile);
        var scope = OntologyTaskPlanner.selectFrontendUses(materials, manifest, Set.of());
        assertThat(scope.hasBlockingGaps()).isFalse();
        assertThat(scope.taskRefs()).isNotEmpty();
        assertThat(scope.gaps())
            .anySatisfy(
                gap -> {
                  assertThat(gap.code()).isEqualTo("TECHNICAL_DISCOVERY_UNCONFIRMED");
                  assertThat(gap.detail())
                      .contains("ArchiveView.vue", "COMPONENT_METHOD_BINDING_UNRESOLVED");
                });
        var task =
            manifest.tasks().stream()
                .filter(t -> t.kind() == OntologyUseKind.LOCAL)
                .findFirst()
                .orElseThrow();
        var prepared =
            new OntologyRequestFactory()
                .prepareUse(
                    manifest,
                    task.taskRef(),
                    corpus,
                    materials,
                    OntologyUsePrerequisites.none(),
                    profile,
                    OntologyUsePersistenceP09Test.actualIdentity());
        var captured = new AtomicReference<StructuredModelRequest>();
        StructuredModelProvider provider =
            actual -> {
              captured.set(actual);
              // Deliberately invalid empty answer: this test verifies transport, not business
              // recognition.
              return new StructuredModelResponse(
                  ImmutableBytes.copyOf("{}".getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                  runtime);
            };
        var journal = Files.createTempDirectory(work, "scripted-handoff-journal-");
        var modelConfig = OntologyUsePersistenceP09Test.config(journal, provider, owner, profile);
        var outcomes =
            new OntologyTaskExecutor(modelConfig)
                .executeUses(List.of(prepared), "ontologySingleEntry");
        assertThat(captured.get()).isNotNull();
        assertThat(captured.get()).isEqualTo(prepared.request());
        String body =
            new String(
                captured.get().untrustedInputJson().copyToByteArray(),
                java.nio.charset.StandardCharsets.UTF_8);
        assertThat(body)
            .contains(
                "public int list(",
                "service.count(code)",
                "mapper.count(code)",
                "int count(",
                "record_item",
                "endpoint",
                "JAVA_CALL",
                "PERSISTENCE_BINDING");
        assertThat(materials.sourceMap().toString())
            .contains("RecordsController.java", "RecordService.java", "RecordMapper.java");
        assertThat(body)
            .doesNotContain("COMPONENT_METHOD_BINDING_UNRESOLVED", "technicalDiscoveryNotices");
        assertThat(outcomes.outcomes()).hasSize(1);
        assertThat(outcomes.outcomes().get(0).status())
            .isEqualTo(OntologyUseJobOutcome.Status.INVALID_CONTRACT);
        Files.write(
            work.resolve("first-layer-request.json"),
            captured.get().untrustedInputJson().copyToByteArray());
        Files.write(
            work.resolve("first-layer-schema.json"),
            captured.get().outputJsonSchema().copyToByteArray());
        json.writerWithDefaultPrettyPrinter()
            .writeValue(work.resolve("first-layer-scope.json").toFile(), scope.receipt());
        json.writerWithDefaultPrettyPrinter()
            .writeValue(work.resolve("first-layer-measurements.json").toFile(), prepared.measurements());
        json.writerWithDefaultPrettyPrinter()
            .writeValue(
                work.resolve("first-layer-scripted-outcome.json").toFile(), outcomes.toJson());
      }
    }
  }
}
