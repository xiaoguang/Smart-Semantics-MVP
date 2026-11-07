package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.ArtifactQuery;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.CompletedBusinessArtifactReader;
import org.sourceanalysis.app.runtime.LocalRepositoryAnalysisAgent;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRunOutput;

/** Directly proves the typed source-menu selector reaches the finished-run Agent reader. */
class OntologyScopedMenuArtifactQueryTest {

  private static final int MAX_BYTES = 4096;
  private static final BusinessOutputArtifactKey MENU_KEY =
      BusinessOutputArtifactKey.ONTOLOGY_REFINEMENT_SOURCE_MENU;

  @TempDir Path temporaryDirectory;

  @Test
  void forwardsScopedMenuQueryThroughTheTypedReaderOverload() throws Exception {
    Method typedRead = requireTypedReaderOverload();
    assertThat(typedRead.getReturnType()).isEqualTo(ArtifactView.class);
    assertThat(Modifier.isPublic(typedRead.getModifiers())).isTrue();
    assertThat(typedRead.isDefault()).isTrue();

    try (RunStoreHandle store = openStore("typed-menu-forwarding")) {
      FinishedScopedRun finished = finishScopedCatalogRun(store);
      ArtifactQuery query =
          new ArtifactQuery(
              finished.runId().value(), MENU_KEY, null, MAX_BYTES, "source-task-ref-fixture");
      ArtifactView expected = syntheticMenuView(finished.runId(), query);
      AtomicInteger typedCalls = new AtomicInteger();
      CompletedBusinessArtifactReader reader =
          (CompletedBusinessArtifactReader)
              Proxy.newProxyInstance(
                  CompletedBusinessArtifactReader.class.getClassLoader(),
                  new Class<?>[] {CompletedBusinessArtifactReader.class},
                  (proxy, method, arguments) -> {
                    if (!"read".equals(method.getName())
                        || method.getParameterCount() != 3
                        || method.getParameterTypes()[0] != AnalysisRunId.class
                        || method.getParameterTypes()[1] != AnalysisRunOutput.class
                        || method.getParameterTypes()[2] != ArtifactQuery.class) {
                      throw new AssertionError(
                          "source-menu plumbing must call the typed three-argument reader");
                    }
                    typedCalls.incrementAndGet();
                    assertThat(arguments[0]).isEqualTo(finished.runId());
                    assertThat(arguments[1]).isEqualTo(finished.output());
                    assertThat(arguments[2]).isSameAs(query);
                    assertThat(((ArtifactQuery) arguments[2]).taskRef())
                        .isEqualTo("source-task-ref-fixture");
                    assertThat(((ArtifactQuery) arguments[2]).maxBytes()).isEqualTo(MAX_BYTES);
                    return expected;
                  });

      LocalRepositoryAnalysisAgent agent =
          new LocalRepositoryAnalysisAgent(store, null, null, reader);
      ArtifactView actual = agent.artifact(query);

      assertThat(actual).isSameAs(expected);
      assertThat(actual.schemaVersion()).isEqualTo("ontology-refinement-source-menu-v1");
      assertThat(actual.mediaType()).isEqualTo("application/json");
      assertThat(typedCalls).hasValue(1);
    }
  }

  @Test
  void rejectsUnconfiguredMenuAndPreservesTheLegacyOntologyCatalogReader() throws Exception {
    try (RunStoreHandle store = openStore("menu-controls")) {
      FinishedScopedRun finished = finishScopedCatalogRun(store);
      AtomicInteger legacyCalls = new AtomicInteger();
      String legacyContent = "{\"fixture\":\"legacy-catalog-reader\"}";
      ArtifactView legacyView =
          new ArtifactView(
              finished.runId(),
              BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
              contentReference(legacyContent),
              "ontology-catalog-v1",
              "application/json",
              legacyContent);
      CompletedBusinessArtifactReader reader =
          (runId, output, key, maxBytes) -> {
            legacyCalls.incrementAndGet();
            assertThat(runId).isEqualTo(finished.runId());
            assertThat(output).isEqualTo(finished.output());
            assertThat(key).isEqualTo(BusinessOutputArtifactKey.ONTOLOGY_CATALOG);
            assertThat(maxBytes).isEqualTo(MAX_BYTES);
            return legacyView;
          };
      LocalRepositoryAnalysisAgent agent =
          new LocalRepositoryAnalysisAgent(store, null, null, reader);

      ArtifactQuery menuQuery =
          new ArtifactQuery(
              finished.runId().value(), MENU_KEY, null, MAX_BYTES, "source-task-ref-fixture");
      assertThatThrownBy(() -> agent.artifact(menuQuery))
          .isInstanceOf(IllegalStateException.class)
          .hasMessage("ONTOLOGY_REFINEMENT_SOURCE_MENU_NOT_CONFIGURED");
      assertThat(legacyCalls).hasValue(0);

      ArtifactQuery legacyQuery =
          new ArtifactQuery(
              finished.runId().value(), BusinessOutputArtifactKey.ONTOLOGY_CATALOG, MAX_BYTES);
      assertThat(agent.artifact(legacyQuery)).isSameAs(legacyView);
      assertThat(legacyCalls).hasValue(1);

      assertInvalidMenuTaskRef(finished.runId().value(), null);
      assertInvalidMenuTaskRef(finished.runId().value(), " ");
      assertThatThrownBy(
              () ->
                  new ArtifactQuery(
                      finished.runId().value(),
                      BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
                      null,
                      MAX_BYTES,
                      "unexpected-task-ref"))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("artifact query is invalid");
    }
  }

  private static Method requireTypedReaderOverload() throws Exception {
    return CompletedBusinessArtifactReader.class.getMethod(
        "read", AnalysisRunId.class, AnalysisRunOutput.class, ArtifactQuery.class);
  }

  private RunStoreHandle openStore(String name) throws Exception {
    Path storeDirectory = temporaryDirectory.resolve(name);
    Files.createDirectory(storeDirectory);
    return RunStoreBootstrap.openForTest(storeDirectory);
  }

  private static FinishedScopedRun finishScopedCatalogRun(RunStoreHandle store) {
    OntologyTaskManifest manifest =
        OntologyT09T11Fixture.manifest(
            OntologyT09T11Fixture.corpus(OntologyT09T11Fixture.context()));
    String selectedTaskRef = manifest.pairs().get(0).taskRef();
    OntologyRunInputs inputs =
        new OntologyRunInputs(
            OntologyRunInputs.Operation.CATALOG,
            OntologyT09T11Fixture.materialInput(),
            null,
            null,
            OntologyT09T11Fixture.PROFILE,
            OntologyT09T11Fixture.manifestFingerprint(manifest),
            Set.of(selectedTaskRef),
            null,
            OntologyT09T11Fixture.modelConfigurationRef(),
            new OntologyRunInputs.ScopedSelection(
                "FRONTEND_REGISTERED", "a".repeat(64), OntologyUseKind.COMPUTATION, List.of()));
    AnalysisRunRequest request =
        AnalysisRunRequest.ontology(inputs, inputs.evidenceInput().expectedSourceBasis());
    AnalysisRunReference queued = RunStoreBootstrap.queueAnalysisRun(store, request);
    AnalysisRunOutput output =
        AnalysisRunOutput.ontology(
            new OntologyRunOutput(
                OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
                null,
                catalogCheckpoint(queued.runId()),
                OntologyT09T11Fixture.materialInput().step05Reference(),
                OntologyT09T11Fixture.materialInput().expectedSourceBasis(),
                OntologyT09T11Fixture.manifestFingerprint(manifest),
                true,
                true,
                true,
                "CANDIDATE_UNREVIEWED"));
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
    return new FinishedScopedRun(queued.runId(), output);
  }

  private static ModulePublicationReference catalogCheckpoint(AnalysisRunId run) {
    String hash = OntologyT09T11Fixture.sha256("typed-menu-catalog-" + run.value());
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

  private static ArtifactView syntheticMenuView(AnalysisRunId run, ArtifactQuery query) {
    String content =
        "{\"fixture\":\"synthetic-typed-menu-plumbing\",\"taskRef\":\""
            + query.taskRef()
            + "\"}";
    return new ArtifactView(
        run,
        MENU_KEY,
        contentReference(content),
        "ontology-refinement-source-menu-v1",
        "application/json",
        content);
  }

  private static ArtifactReference contentReference(String content) {
    String hash = OntologyT09T11Fixture.sha256(content);
    return new ArtifactReference(
        ArtifactId.parse("ontology-menu-content:" + hash), Sha256Digest.parse(hash));
  }

  private static void assertInvalidMenuTaskRef(String runId, String taskRef) {
    assertThatThrownBy(
            () -> new ArtifactQuery(runId, MENU_KEY, null, MAX_BYTES, taskRef))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("artifact query is invalid");
  }

  private record FinishedScopedRun(AnalysisRunId runId, AnalysisRunOutput output) {}
}
