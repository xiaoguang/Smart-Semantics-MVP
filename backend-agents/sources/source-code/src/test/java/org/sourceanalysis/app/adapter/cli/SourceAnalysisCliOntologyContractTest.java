package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.RepositoryAnalysisAgent;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.AnalysisExecutionIntent;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.AnalysisRunRequestReference;
import org.sourceanalysis.app.runtime.AnalysisStepExecutionRequest;
import org.sourceanalysis.app.runtime.ArtifactQuery;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.RenderedDocumentReference;
import org.sourceanalysis.app.runtime.RunInspection;

class SourceAnalysisCliOntologyContractTest {

  private static final AnalysisRunId RUN = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
  private static final AnalysisRunId FIRST_ROUND =
      AnalysisRunId.parse("analysis-run:" + "b".repeat(64));

  @Test
  void mapsOntologySingleToRecognitionWithoutAnUpstreamOrMaterialId() {
    RecordingAgent agent = new RecordingAgent();
    SourceAnalysisCli cli = new SourceAnalysisCli(agent, writer(), writer());

    assertThat(cli.execute("execute-step", "--run", RUN.value(), "--target", "ontology-single"))
        .isZero();

    assertThat(agent.executeRequest)
        .isEqualTo(
            new AnalysisStepExecutionRequest(
                RUN, AnalysisExecutionIntent.RECOGNIZE_ONTOLOGY, null, null));
    assertThat(agent.startCalls).isZero();
  }

  @Test
  void mapsOntologyCatalogToConsolidationWithTheFirstRoundModelBatch() {
    RecordingAgent agent = new RecordingAgent();
    SourceAnalysisCli cli = new SourceAnalysisCli(agent, writer(), writer());

    assertThat(
            cli.execute(
                "execute-step",
                "--run",
                RUN.value(),
                "--target",
                "ontology-catalog",
                "--first-round-model-batch",
                FIRST_ROUND.value()))
        .isZero();

    assertThat(agent.executeRequest)
        .isEqualTo(
            new AnalysisStepExecutionRequest(
                RUN, AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY, FIRST_ROUND, null));
  }

  @Test
  void rejectsOntologyMaterialSelectionAndNeverCallsTheAgent() {
    RecordingAgent agent = new RecordingAgent();
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    PrintWriter output = new PrintWriter(bytes, true, StandardCharsets.UTF_8);
    SourceAnalysisCli cli = new SourceAnalysisCli(agent, output, output);

    assertThat(
            cli.execute(
                "execute-step",
                "--run",
                RUN.value(),
                "--target",
                "ontology-single",
                "--material-id",
                "retired-material"))
        .isNotZero();

    assertThat(agent.executeRequest).isNull();
    assertThat(bytes.toString(StandardCharsets.UTF_8))
        .doesNotContain(RUN.value(), "retired-material");
  }

  private static PrintWriter writer() {
    return new PrintWriter(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
  }

  private static final class RecordingAgent implements RepositoryAnalysisAgent {
    private AnalysisStepExecutionRequest executeRequest;
    private int startCalls;

    @Override
    public AnalysisRunReference start(AnalysisRunRequest request) {
      startCalls++;
      return reference(AnalysisRunLifecycleState.QUEUED);
    }

    @Override
    public AnalysisRunReference executeStep(AnalysisStepExecutionRequest request) {
      executeRequest = request;
      return reference(AnalysisRunLifecycleState.FINISHED);
    }

    @Override
    public RunInspection inspect(String runId) {
      return new RunInspection(reference(AnalysisRunLifecycleState.FINISHED));
    }

    @Override
    public ArtifactView artifact(ArtifactQuery query) {
      return new ArtifactView(
          RUN,
          BusinessOutputArtifactKey.DOCUMENT_MARKDOWN,
          SourceAnalysisCliOntologyContractTest.reference("artifact", 'c'),
          "document-v2",
          "text/markdown",
          "fixture");
    }

    @Override
    public RenderedDocumentReference render(String runId) {
      return new RenderedDocumentReference(
          RUN,
          checkpoint(
              "report", AnalysisStepKey.NINE_SECTION_DOCUMENT, 1, "business-report-publisher"),
          new Sha256Digest("d".repeat(64)),
          7);
    }

    private AnalysisRunReference reference(AnalysisRunLifecycleState state) {
      return new AnalysisRunReference(
          RUN,
          new AnalysisRunRequestReference(
              ArtifactId.parse("run-request:" + "e".repeat(64)), new Sha256Digest("f".repeat(64))),
          state);
    }
  }

  private static ModulePublicationReference checkpoint(
      String seed, AnalysisStepKey step, int number, String key) {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(RUN, step, number, key),
        ModuleArtifactRoot.parse("module-root:" + "c".repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + "d".repeat(64)),
        new Sha256Digest("1".repeat(64)));
  }

  private static ArtifactReference reference(String prefix, char fill) {
    return new ArtifactReference(
        ArtifactId.parse(prefix + ":" + String.valueOf(fill).repeat(64)),
        new Sha256Digest(String.valueOf(fill).repeat(64)));
  }
}
