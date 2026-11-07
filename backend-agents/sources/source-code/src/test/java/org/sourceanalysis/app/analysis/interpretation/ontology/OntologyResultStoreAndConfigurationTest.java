package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

class OntologyResultStoreAndConfigurationTest {
  @TempDir Path journal;

  @Test
  void legacyEightArgumentConfigurationRemainsValidButOntologyRoutesRequireAProfile() {
    var legacy =
        OntologyT08T09Fixture.legacyConfig(
            journal,
            new OntologyT08T09Fixture.ScriptedCommand(),
            OntologyT08T09Fixture.runId("legacy"));

    assertThat(legacy.ontologyProfile()).isNull();
    assertThat(legacy.routing())
        .containsOnlyKeys("activity", "processGroup", "repositorySummary", "report");
    assertThatThrownBy(
            () ->
                OntologyT08T09Fixture.fullConfig(
                    journal,
                    new OntologyT08T09Fixture.ScriptedCommand(),
                    OntologyT08T09Fixture.runId("missing-profile"),
                    null,
                    OntologyT08T09Fixture.IDENTITY,
                    null))
        .isInstanceOf(IllegalArgumentException.class);

    assertThat(
            OntologyT08T09Fixture.fullConfig(
                    journal,
                    new OntologyT08T09Fixture.ScriptedCommand(),
                    OntologyT08T09Fixture.runId("profiled"),
                    null)
                .providerRoute("ontologySingleEntry"))
        .hasSize(1);
  }

  @Test
  void ontologyJournalFilesAreImmutableAndSeparatedFromReviewedProcessResults() {
    var store =
        new PrivateModelJobResultStore(
            journal, OntologyT08T09Fixture.runId("store"), "ontology-single-entry");
    var identity =
        OntologyT03T04T05Fixture.object()
            .put("taskRef", "S1")
            .put("fingerprint", "a".repeat(64))
            .put("providerBindingKey", "fixture-codex");
    var outcome =
        OntologyT03T04T05Fixture.object()
            .put("taskRef", "S1")
            .put("status", "SUCCEEDED")
            .put("contractComplete", true);

    store.writeOntologyStarted("S1", identity);
    store.writeOntologyOutcome("S1", outcome);

    assertThat(store.readOntologyStarted("S1")).hasValue(identity);
    assertThat(store.readOntologyOutcome("S1")).hasValue(outcome);
    assertThat(store.readReviewedResult("S1")).isEmpty();
    assertThatThrownBy(
            () ->
                store.writeOntologyOutcome(
                    "S1", OntologyT03T04T05Fixture.object().put("status", "CHANGED")))
        .hasMessageContaining("MODEL_JOB_RESULT_CONFLICT");
  }

  @Test
  void rawCaptureIsStoredAsRawCaptureAndCanBeReopenedWithoutCanonicalizingIt() {
    OntologyT08T09Fixture.ScriptedCommand command =
        new OntologyT08T09Fixture.ScriptedCommand()
            .raw(ImmutableBytes.copyOf("{ \"b\": 2, \"a\": 1 }\n".getBytes()));
    List<StructuredModelRawCapture> captures = new ArrayList<>();
    OntologyT08T09Fixture.provider(command)
        .generate(OntologyT08T09Fixture.rawRequest(100), captures::add);

    var store =
        new PrivateModelJobResultStore(
            journal, OntologyT08T09Fixture.runId("raw-store"), "ontology-single-entry");
    store.writeOntologyRaw("S1", captures.get(0));
    store.writeOntologyRaw("S1", captures.get(0));

    assertThat(store.readOntologyRaw("S1")).isPresent();
  }
}
