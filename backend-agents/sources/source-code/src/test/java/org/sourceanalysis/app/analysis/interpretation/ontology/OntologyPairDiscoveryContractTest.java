package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.BusinessProcessDiscovery;
import org.sourceanalysis.app.analysis.knowledge.DefaultBusinessProcessDiscovery;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryRequest;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryResult;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryCoordinator;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationContext;
import org.sourceanalysis.app.artifact.AnalysisRunId;

class OntologyPairDiscoveryContractTest {
  @Test
  void selectedPairRunsOnlyOnePairAndPreservesFullFirstRoundInputs(@TempDir Path journal) {
    OntologyPublicationContext context = OntologyT09T11Fixture.context();
    OntologyEvidenceCorpus corpus = OntologyT09T11Fixture.corpus(context);
    OntologyTaskManifest manifest = OntologyT09T11Fixture.manifest(corpus);
    OntologyT09T11Fixture.DynamicCommand command = new OntologyT09T11Fixture.DynamicCommand();
    AnalysisRunId run =
        AnalysisRunId.parse("analysis-run:" + OntologyT09T11Fixture.sha256("pair-run"));
    var config =
        OntologyT09T11Fixture.config(journal, command, run, OntologyT09T11Fixture.IDENTITY);

    List<PreparedOntologyRequest> prepared =
        OntologyT09T11Fixture.realSingletonRequests(corpus, manifest);
    OntologyRoundResultSet first =
        new OntologyTaskExecutor(config).execute(prepared, "ontologySingleEntry");
    OntologyTaskManifest.PairTask selected = manifest.pairs().get(0);

    OntologyDiscoveryResult result =
        new OntologyDiscoveryCoordinator(config)
            .discover(
                new OntologyDiscoveryRequest(
                    corpus, manifest, first, Set.of(selected.taskRef()), context));

    assertThat(result.context()).isEqualTo(context);
    assertThat(result.manifest().sourceKey())
        .isEqualTo(OntologyEvidenceCorpus.sourceKeyFor(context.sourceBasis()));
    assertThat(result.pairResults().outcomes()).hasSize(1);
    assertThat(result.pairResults().outcomes().get(0).status())
        .isEqualTo(OntologyJobOutcome.Status.SUCCEEDED);
    assertThat(
            result.pairResults().outcomes().get(0).response().path("objectTypes").isMissingNode())
        .isTrue();
    assertThat(command.calls()).isEqualTo(4); // three singleton calls plus the selected pair
    assertThat(command.prompts().get(3))
        .contains("unknown-FULL_LEFT", "unknown-FULL_RIGHT")
        .contains(first.outcomes().get(0).taskRef(), first.outcomes().get(1).taskRef())
        .contains("firstRoundResults", "validation");
    assertThat(result.sourceMaps()).isNotEmpty();
    assertThat(result.catalog().path("isolatedFailures")).isEmpty();
  }

  @Test
  void missingOrInvalidFirstRoundBlocksBeforeAnyPairProviderCall(@TempDir Path journal) {
    OntologyPublicationContext context = OntologyT09T11Fixture.context();
    OntologyEvidenceCorpus corpus = OntologyT09T11Fixture.corpus(context);
    OntologyTaskManifest manifest = OntologyT09T11Fixture.manifest(corpus);
    OntologyTaskManifest.PairTask pair = manifest.pairs().get(0);

    OntologyT09T11Fixture.DynamicCommand missingCommand =
        new OntologyT09T11Fixture.DynamicCommand();
    var missingConfig =
        OntologyT09T11Fixture.config(
            journal.resolve("missing"),
            missingCommand,
            AnalysisRunId.parse("analysis-run:" + OntologyT09T11Fixture.sha256("missing")),
            OntologyT09T11Fixture.IDENTITY);
    OntologyDiscoveryResult missing =
        new OntologyDiscoveryCoordinator(missingConfig)
            .discover(
                new OntologyDiscoveryRequest(
                    corpus,
                    manifest,
                    new OntologyRoundResultSet(List.of()),
                    Set.of(pair.taskRef()),
                    context));
    assertThat(missing.pairResults().outcomes())
        .singleElement()
        .extracting(OntologyJobOutcome::status)
        .isEqualTo(OntologyJobOutcome.Status.BLOCKED_BY_FIRST_ROUND);
    assertThat(missingCommand.calls()).isZero();

    OntologyT09T11Fixture.DynamicCommand invalidCommand =
        new OntologyT09T11Fixture.DynamicCommand();
    var invalidConfig =
        OntologyT09T11Fixture.config(
            journal.resolve("invalid"),
            invalidCommand,
            AnalysisRunId.parse("analysis-run:" + OntologyT09T11Fixture.sha256("invalid")),
            OntologyT09T11Fixture.IDENTITY);
    OntologyJobOutcome invalid =
        new OntologyJobOutcome(
            manifest.singletons().get(0).taskRef(),
            OntologyJobOutcome.Status.INVALID_CONTRACT,
            false,
            null,
            OntologyT03T04T05Fixture.object(),
            OntologyT03T04T05Fixture.object(),
            OntologyT09T11Fixture.sha256("i"),
            OntologyT09T11Fixture.sha256("s"),
            OntologyT09T11Fixture.sha256("r"),
            OntologyT09T11Fixture.sha256("q"),
            OntologyT03T04T05Fixture.object());
    OntologyDiscoveryResult blocked =
        new OntologyDiscoveryCoordinator(invalidConfig)
            .discover(
                new OntologyDiscoveryRequest(
                    corpus,
                    manifest,
                    new OntologyRoundResultSet(List.of(invalid)),
                    Set.of(pair.taskRef()),
                    context));
    assertThat(blocked.pairResults().outcomes())
        .singleElement()
        .extracting(OntologyJobOutcome::status)
        .isEqualTo(OntologyJobOutcome.Status.BLOCKED_BY_FIRST_ROUND);
    assertThat(invalidCommand.calls()).isZero();
  }

  @Test
  void validUnreviewedFirstRoundIsAllowedButWrongTaskOrSourceFootprintIsRejected(
      @TempDir Path journal) {
    OntologyPublicationContext context = OntologyT09T11Fixture.context();
    OntologyEvidenceCorpus corpus = OntologyT09T11Fixture.corpus(context);
    OntologyTaskManifest manifest = OntologyT09T11Fixture.manifest(corpus);
    OntologyT09T11Fixture.DynamicCommand command = new OntologyT09T11Fixture.DynamicCommand();
    var config =
        OntologyT09T11Fixture.config(
            journal,
            command,
            AnalysisRunId.parse("analysis-run:" + OntologyT09T11Fixture.sha256("footprint")),
            OntologyT09T11Fixture.IDENTITY);
    List<PreparedOntologyRequest> prepared =
        OntologyT09T11Fixture.realSingletonRequests(corpus, manifest);
    OntologyRoundResultSet first =
        new OntologyTaskExecutor(config).execute(prepared, "ontologySingleEntry");
    OntologyTaskManifest.PairTask pair = manifest.pairs().get(0);

    OntologyJobOutcome swapped =
        OntologyT09T11Fixture.retag(first.outcomes().get(0), first.outcomes().get(1).taskRef());
    assertThatThrownBy(
            () ->
                new OntologyDiscoveryCoordinator(config)
                    .discover(
                        new OntologyDiscoveryRequest(
                            corpus,
                            manifest,
                            new OntologyRoundResultSet(
                                List.of(swapped, first.outcomes().get(0), first.outcomes().get(2))),
                            Set.of(pair.taskRef()),
                            context)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(command.calls()).isEqualTo(3);

    var tamperedSnapshot = first.outcomes().get(0).preparedSnapshot();
    tamperedSnapshot.putObject("sourceMap").put("sourceKey", "different-source");
    OntologyJobOutcome tampered =
        OntologyT09T11Fixture.withSnapshot(first.outcomes().get(0), tamperedSnapshot);
    assertThatThrownBy(
            () ->
                new OntologyDiscoveryCoordinator(config)
                    .discover(
                        new OntologyDiscoveryRequest(
                            corpus,
                            manifest,
                            new OntologyRoundResultSet(
                                List.of(
                                    tampered, first.outcomes().get(1), first.outcomes().get(2))),
                            Set.of(pair.taskRef()),
                            context)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(command.calls()).isEqualTo(3);

    assertThatThrownBy(
            () ->
                new OntologyDiscoveryCoordinator(config)
                    .discover(
                        new OntologyDiscoveryRequest(
                            corpus,
                            manifest,
                            first,
                            Set.of("ontology-pair-does-not-exist"),
                            context)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(command.calls()).isEqualTo(3);
  }

  @Test
  void typedBusinessProcessDiscoveryOverloadDelegatesThePublicationContextRequest(
      @TempDir Path journal) throws Exception {
    assertThat(
            BusinessProcessDiscovery.class
                .getMethod("discover", OntologyDiscoveryRequest.class)
                .getReturnType())
        .isEqualTo(OntologyDiscoveryResult.class);

    OntologyPublicationContext context = OntologyT09T11Fixture.context();
    OntologyEvidenceCorpus corpus = OntologyT09T11Fixture.corpus(context);
    OntologyTaskManifest manifest = OntologyT09T11Fixture.manifest(corpus);
    var config =
        OntologyT09T11Fixture.config(
            journal,
            new OntologyT09T11Fixture.DynamicCommand(),
            AnalysisRunId.parse("analysis-run:" + OntologyT09T11Fixture.sha256("typed-overload")),
            OntologyT09T11Fixture.IDENTITY);
    BusinessProcessDiscovery discovery = DefaultBusinessProcessDiscovery.withModelJobs(config);
    OntologyDiscoveryResult result =
        discovery.discover(
            new OntologyDiscoveryRequest(
                corpus, manifest, new OntologyRoundResultSet(List.of()), Set.of(), context));
    assertThat(result.context()).isEqualTo(context);
    assertThat(result.manifest()).isEqualTo(manifest);
  }
}
