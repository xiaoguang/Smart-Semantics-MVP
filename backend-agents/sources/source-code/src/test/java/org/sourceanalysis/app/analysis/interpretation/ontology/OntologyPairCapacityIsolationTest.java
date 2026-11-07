package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryRequest;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryResult;
import org.sourceanalysis.app.analysis.knowledge.OntologyDiscoveryCoordinator;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationContext;
import org.sourceanalysis.app.artifact.AnalysisRunId;

class OntologyPairCapacityIsolationTest {
  @Test
  void pairCapacityBlocksWithoutRepairCallsOrManifestDrift(@TempDir Path journal) throws Exception {
    OntologyPublicationContext context = OntologyT09T11Fixture.context();
    OntologyEvidenceCorpus corpus = OntologyT09T11Fixture.corpus(context);
    OntologyProfile baselineProfile = OntologyT09T11Fixture.PROFILE;
    OntologyTaskManifest candidateManifest = OntologyTaskPlanner.plan(corpus, baselineProfile);
    assertThat(candidateManifest.singletons()).hasSize(3);
    assertThat(candidateManifest.pairs()).hasSize(3);

    OntologyTaskManifest.PairTask candidatePair = candidateManifest.pairs().get(0);
    Map<String, OntologyTaskManifest.SingletonTask> singletonByEntry = new LinkedHashMap<>();
    for (OntologyTaskManifest.SingletonTask task : candidateManifest.singletons()) {
      singletonByEntry.put(task.entryId(), task);
    }

    String largeReason = "preserved-full-raw-first-round-" + "x".repeat(32_768);
    OntologyT09T11Fixture.DynamicCommand command = new OntologyT09T11Fixture.DynamicCommand();
    command.override(
        (schema, callNumber) -> {
          ObjectNode response = OntologyT09T11Fixture.validResponse(schema);
          response
              .withArray("unknowns")
              .forEach(node -> ((ObjectNode) node).put("reason", largeReason));
          return response;
        });

    AnalysisRunId run =
        AnalysisRunId.parse(
            "analysis-run:" + OntologyT09T11Fixture.sha256("pair-capacity-isolation"));
    var configuration =
        OntologyT09T11Fixture.config(journal, command, run, OntologyT09T11Fixture.IDENTITY);
    OntologyReadingProjector projector = new OntologyReadingProjector();
    OntologyRequestFactory factory = new OntologyRequestFactory();

    List<PreparedOntologyRequest> firstRequests = new ArrayList<>();
    for (String entryId : List.of(candidatePair.leftEntryId(), candidatePair.rightEntryId())) {
      OntologyTaskManifest.SingletonTask task = singletonByEntry.get(entryId);
      firstRequests.add(
          factory.prepare(
              projector.project(corpus, task), FirstRoundInputs.none(), baselineProfile));
    }

    OntologyRoundResultSet firstRound =
        new OntologyTaskExecutor(configuration)
            .execute(firstRequests, "ontologySingleEntry");
    assertThat(firstRound.outcomes()).hasSize(2);
    for (OntologyJobOutcome outcome : firstRound.outcomes()) {
      assertThat(outcome.status()).isEqualTo(OntologyJobOutcome.Status.SUCCEEDED);
      assertThat(outcome.response()).isNotNull();
      assertThat(outcome.response().path("unknowns").get(0).path("reason").asText())
          .isEqualTo(largeReason);
      assertThat(outcome.response().has("evidenceSelections")).isTrue();
      assertThat(outcome.response().has("locationReviews")).isTrue();
      assertThat(outcome.response().has("ontology")).isTrue();
    }

    Map<String, OntologyJobOutcome> firstByTask = new LinkedHashMap<>();
    for (OntologyJobOutcome outcome : firstRound.outcomes()) {
      firstByTask.put(outcome.taskRef(), outcome);
    }
    OntologyJobOutcome left =
        firstByTask.get(singletonByEntry.get(candidatePair.leftEntryId()).taskRef());
    OntologyJobOutcome right =
        firstByTask.get(singletonByEntry.get(candidatePair.rightEntryId()).taskRef());
    FirstRoundInputs pairPriors =
        FirstRoundInputs.pair(
            left.response(), left.validation(), right.response(), right.validation());
    PreparedOntologyRequest measuredPair =
        factory.prepare(projector.project(corpus, candidatePair), pairPriors, baselineProfile);

    assertThat(
            new org.sourceanalysis.app.artifact.CanonicalJsonCodec()
                .parseCanonical(measuredPair.request().untrustedInputJson())
                .path("firstRoundResults"))
        .hasSize(2);
    assertThat(
            new org.sourceanalysis.app.artifact.CanonicalJsonCodec()
                .parseCanonical(measuredPair.request().untrustedInputJson())
                .path("firstRoundResults")
                .get(0)
                .findValue("reason")
                .asText())
        .isEqualTo(largeReason);
    long largestSingle =
        firstRequests.stream()
            .mapToLong(PreparedOntologyRequest::visibleRequestUtf8Bytes)
            .max()
            .orElseThrow();
    long measuredPairBytes = measuredPair.visibleRequestUtf8Bytes();
    assertThat(measuredPairBytes).isGreaterThan(largestSingle + 1);

    long frozenInputCap = largestSingle + (measuredPairBytes - largestSingle) / 2;
    assertThat(frozenInputCap).isGreaterThan(firstRequests.get(0).visibleRequestUtf8Bytes());
    assertThat(frozenInputCap).isGreaterThan(firstRequests.get(1).visibleRequestUtf8Bytes());
    assertThat(frozenInputCap).isLessThan(measuredPairBytes);

    OntologyProfile finalProfile =
        new OntologyProfile(
            baselineProfile.excludedMethodKeys(),
            baselineProfile.excludeConstructors(),
            baselineProfile.excludedPathFragments(),
            baselineProfile.ratioNumerator(),
            baselineProfile.ratioDenominator(),
            baselineProfile.minimumCommonFeatures(),
            baselineProfile.maxSpecificFrequency(),
            frozenInputCap,
            baselineProfile.maxModelOutputBytes(),
            baselineProfile.specificMethodPathFragments());
    OntologyTaskManifest finalManifest = OntologyTaskPlanner.plan(corpus, finalProfile);

    assertThat(finalManifest.singletons()).hasSize(3);
    assertThat(finalManifest.pairs()).hasSize(3);
    OntologyTaskManifest.PairTask selectedPair = finalManifest.pairs().get(0);
    command =
        new OntologyT09T11Fixture.DynamicCommand()
            .override(
                (schema, call) -> {
                  ObjectNode response = OntologyT09T11Fixture.validResponse(schema);
                  response
                      .withArray("unknowns")
                      .forEach(node -> ((ObjectNode) node).put("reason", largeReason));
                  return response;
                });
    java.nio.file.Files.createDirectories(journal.resolve("frozen"));
    configuration =
        OntologyT09T11Fixture.config(
            journal.resolve("frozen"), command, run, OntologyT09T11Fixture.IDENTITY);
    configuration =
        new org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration(
            configuration.maxConcurrentJobs(),
            configuration.providers(),
            configuration.routing(),
            configuration.journalDirectory(),
            configuration.runId(),
            configuration.reuseFromModelBatchId(),
            configuration.activityRetry(),
            configuration.activityReadingProfile(),
            finalProfile);
    firstRequests = new ArrayList<>();
    for (String entryId : List.of(selectedPair.leftEntryId(), selectedPair.rightEntryId())) {
      var task =
          finalManifest.singletons().stream()
              .filter(t -> entryId.equals(t.entryId()))
              .findFirst()
              .orElseThrow();
      firstRequests.add(
          factory.prepare(projector.project(corpus, task), FirstRoundInputs.none(), finalProfile));
    }
    firstRound =
        new OntologyTaskExecutor(configuration)
            .execute(firstRequests, "ontologySingleEntry");
    assertThat(firstRound.outcomes())
        .allSatisfy(
            outcome ->
                assertThat(outcome.contractComplete())
                    .as(outcome.validation().toString())
                    .isTrue());
    int callsBeforePair = command.calls();
    assertThat(callsBeforePair).isEqualTo(2);
    OntologyDiscoveryResult result =
        new OntologyDiscoveryCoordinator(configuration)
            .discover(
                new OntologyDiscoveryRequest(
                    corpus, finalManifest, firstRound, Set.of(selectedPair.taskRef()), context));

    assertThat(result.context()).isEqualTo(context);
    assertThat(result.manifest().sourceKey())
        .isEqualTo(OntologyEvidenceCorpus.sourceKeyFor(context.sourceBasis()));
    assertThat(result.manifest().singletons()).hasSize(3);
    assertThat(result.manifest().pairs()).hasSize(3);
    assertThat(result.pairResults().outcomes()).hasSize(1);

    OntologyJobOutcome blocked = result.pairResults().outcomes().get(0);
    assertThat(blocked.status()).isEqualTo(OntologyJobOutcome.Status.CAPACITY_BLOCKED);
    assertThat(blocked.response()).isNull();
    assertThat(blocked.validation()).isNotNull();
    assertThat(required(blocked.validation(), "capacityCode").asText())
        .isEqualTo("ONTOLOGY_REQUEST_CAPACITY_EXCEEDED");
    assertThat(required(blocked.validation(), "measuredActualBytes").asLong())
        .isEqualTo(measuredPairBytes);
    assertThat(required(blocked.validation(), "limit").asLong()).isEqualTo(frozenInputCap);
    assertThat(command.calls()).isEqualTo(callsBeforePair);

    JsonNode coverage = result.catalog().path("coverage");
    assertThat(coverage.path("fullPlanned").asInt()).isEqualTo(3);
    assertThat(coverage.path("sampled").asInt()).isEqualTo(1);
    assertThat(coverage.path("unselected").asInt()).isEqualTo(2);
    assertThat(coverage.path("executed").asInt()).isZero();
    assertThat(result.sourceMaps()).containsKey(selectedPair.taskRef());
  }

  private static JsonNode required(ObjectNode value, String field) {
    JsonNode found = value.findValue(field);
    assertThat(found).as("validation field %s", field).isNotNull();
    return found;
  }
}
