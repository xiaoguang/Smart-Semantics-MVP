package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

class OntologyExecutionIntegrityTest {
  @Test
  void actualValidatorRejectsMissingEvidenceAndTheNextIndependentRequestStillRuns(
      @TempDir Path journal) {
    OntologyT09T11Fixture.DynamicCommand command =
        new OntologyT09T11Fixture.DynamicCommand()
            .override(
                (schema, call) ->
                    call == 1
                        ? OntologyT09T11Fixture.invalidFactResponse(schema)
                        : OntologyT09T11Fixture.validResponse(schema));
    AnalysisRunId run =
        AnalysisRunId.parse("analysis-run:" + OntologyT09T11Fixture.sha256("validator"));
    var config =
        OntologyT09T11Fixture.config(journal, command, run, OntologyT09T11Fixture.IDENTITY);
    var context = OntologyT09T11Fixture.context();
    var corpus = OntologyT09T11Fixture.corpus(context);
    var manifest = OntologyT09T11Fixture.manifest(corpus);
    List<PreparedOntologyRequest> prepared =
        OntologyT09T11Fixture.realSingletonRequests(corpus, manifest).subList(0, 2);

    OntologyRoundResultSet result =
        new OntologyTaskExecutor(config).execute(prepared, "ontologySingleEntry");
    assertThat(result.outcomes().get(0).status())
        .isEqualTo(OntologyJobOutcome.Status.INVALID_CONTRACT);
    assertThat(result.outcomes().get(1).status()).isEqualTo(OntologyJobOutcome.Status.SUCCEEDED);
    assertThat(command.calls()).isEqualTo(2);
  }

  @Test
  void fromJsonRejectsTamperedResponseDigestAndUnexpectedRootFields() {
    ObjectNode response = OntologyT03T04T05Fixture.fullEmptyResponse("task", "SINGLE_ENTRY");
    OntologyJobOutcome original = OntologyT09T11Fixture.success("task", response);
    ObjectNode tampered = original.toJson();
    tampered.put("responseFingerprint", OntologyT09T11Fixture.sha256("tampered"));
    assertThatThrownBy(() -> OntologyJobOutcome.fromJson(tampered))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode extra = original.toJson();
    extra.put("unexpected", true);
    assertThatThrownBy(() -> OntologyJobOutcome.fromJson(extra))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void scopeFingerprintHashesActualUntrustedRequestBytesRatherThanQuotaScope(
      @TempDir Path journal) {
    OntologyT09T11Fixture.DynamicCommand command = new OntologyT09T11Fixture.DynamicCommand();
    AnalysisRunId run =
        AnalysisRunId.parse("analysis-run:" + OntologyT09T11Fixture.sha256("scope"));
    var config =
        OntologyT09T11Fixture.config(journal, command, run, OntologyT09T11Fixture.IDENTITY);
    var context = OntologyT09T11Fixture.context();
    var corpus = OntologyT09T11Fixture.corpus(context);
    var manifest = OntologyT09T11Fixture.manifest(corpus);
    PreparedOntologyRequest request =
        OntologyT09T11Fixture.realSingletonRequests(corpus, manifest).get(0);

    OntologyJobOutcome outcome =
        new OntologyTaskExecutor(config)
            .execute(List.of(request), "ontologySingleEntry")
            .outcomes()
            .get(0);
    assertThat(outcome.toJson().path("scopeFingerprint").asText())
        .isEqualTo(
            OntologyT09T11Fixture.sha256(request.request().untrustedInputJson().copyToByteArray()));
    assertThat(outcome.toJson().path("scopeFingerprint").asText())
        .isNotEqualTo(OntologyT09T11Fixture.sha256("fixture-quota"));
  }

  @Test
  void sharedRuntimeIdentityFailurePersistsTerminalDiagnosticBeforeThrowingAndStopsAtCapOne(
      @TempDir Path journal) {
    OntologyT09T11Fixture.DynamicCommand command = new OntologyT09T11Fixture.DynamicCommand();
    ModelRuntimeIdentityV1 wrong =
        new ModelRuntimeIdentityV1("wrong-provider", "wrong-model", "low", "read-only");
    AnalysisRunId run =
        AnalysisRunId.parse("analysis-run:" + OntologyT09T11Fixture.sha256("shared-failure"));
    var config = OntologyT09T11Fixture.config(journal, command, run, wrong);
    var context = OntologyT09T11Fixture.context();
    var corpus = OntologyT09T11Fixture.corpus(context);
    var manifest = OntologyT09T11Fixture.manifest(corpus);
    List<PreparedOntologyRequest> requests =
        OntologyT09T11Fixture.realSingletonRequests(corpus, manifest).subList(0, 2);

    assertThatThrownBy(
            () -> new OntologyTaskExecutor(config).execute(requests, "ontologySingleEntry"))
        .isInstanceOf(RuntimeException.class);
    assertThat(command.calls()).isEqualTo(1);
    String key = OntologyT09T11Fixture.taskKey(requests.get(0).packet().taskRef());
    PrivateModelJobResultStore store =
        new PrivateModelJobResultStore(journal, run, "ontology-single-entry");
    assertThat(store.readOntologyOutcome(key))
        .isPresent()
        .get()
        .satisfies(
            value -> {
              assertThat(value.path("status").asText()).isEqualTo("PROVIDER_FAILED");
              assertThat(value.path("validation").toString()).contains("RUNTIME_IDENTITY");
            });
  }

  @Test
  void uncertainStartedJournalEntryCannotBeReexecuted(@TempDir Path journal) {
    OntologyT09T11Fixture.DynamicCommand command =
        new OntologyT09T11Fixture.DynamicCommand()
            .failure(OntologyT09T11Fixture.providerFailure("PROVIDER_INTERRUPTED", true, false));
    AnalysisRunId run =
        AnalysisRunId.parse("analysis-run:" + OntologyT09T11Fixture.sha256("uncertain"));
    var config =
        OntologyT09T11Fixture.config(journal, command, run, OntologyT09T11Fixture.IDENTITY);
    var context = OntologyT09T11Fixture.context();
    var corpus = OntologyT09T11Fixture.corpus(context);
    var manifest = OntologyT09T11Fixture.manifest(corpus);
    PreparedOntologyRequest request =
        OntologyT09T11Fixture.realSingletonRequests(corpus, manifest).get(0);

    OntologyRoundResultSet first =
        new OntologyTaskExecutor(config).execute(List.of(request), "ontologySingleEntry");
    assertThat(first.outcomes())
        .singleElement()
        .extracting(OntologyJobOutcome::status)
        .isEqualTo(OntologyJobOutcome.Status.UNCERTAIN_STARTED);
    assertThatThrownBy(
            () ->
                new OntologyTaskExecutor(config)
                    .execute(List.of(request), "ontologySingleEntry"))
        .isInstanceOf(IllegalStateException.class);
    assertThat(command.calls()).isEqualTo(1);
  }
}
