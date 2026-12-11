package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

/** Configuration checks never initialize a Provider. */
class ConfiguredFastReadingBudgetTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private ObjectNode declaration() throws Exception {
    return (ObjectNode) JSON.readTree("""
        {"kind":"codexSubscription","quotaScope":"fixture","model":"gpt-6.1-terra",
         "auth":{"mode":"chatgpt","codexHomeEnv":"FIXTURE_CODEX_HOME"}}
        """);
  }
  @Test void explicitFastUsesANewExactConfigurationIdentityAndLegacyKeepsItsShape() throws Exception {
    ObjectNode legacy = declaration();
    var old = ModelJobProviderConfiguration.load(legacy);
    assertThat(old.normalizedNonSecretNode().has("serviceTier")).isFalse();
    var fast = ModelJobProviderConfiguration.load(legacy.deepCopy().put("serviceTier", "fast"));
    assertThat(fast.normalizedNonSecretNode().path("serviceTier").asText()).isEqualTo("fast");
    assertThat(fast.normalizedNonSecretNode()).isNotEqualTo(old.normalizedNonSecretNode());
  }
  @Test void unsupportedTierFailsClosed() throws Exception {
    ObjectNode value = declaration().put("serviceTier", "priority");
    assertThatThrownBy(() -> ModelJobProviderConfiguration.load(value)).hasMessage("CONFIGURATION_INVALID");
  }

  @org.junit.jupiter.api.io.TempDir java.nio.file.Path temporary;
  private static final org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1 ID =
      new org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1("codex_subscription", "fixture", "high", "read-only");
  private org.sourceanalysis.app.adapter.provider.StructuredModelRequest request(String name) {
    var bytes = org.sourceanalysis.app.artifact.ImmutableBytes.copyOf("{}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    return new org.sourceanalysis.app.adapter.provider.StructuredModelRequest(name,"fixture","fixture",bytes,bytes,1024);
  }
  private org.sourceanalysis.app.adapter.provider.StructuredModelProvider budgeted(
      org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore store,
      org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding budget,
      String seed, org.sourceanalysis.app.adapter.provider.StructuredModelProvider delegate) throws Exception {
    var type = Class.forName("org.sourceanalysis.app.adapter.cli.SharedReadingBudgetProvider");
    var constructor = type.getDeclaredConstructors()[0]; constructor.setAccessible(true);
    return (org.sourceanalysis.app.adapter.provider.StructuredModelProvider) constructor.newInstance(store,budget,seed,delegate);
  }
  @Test void journalReplayDoesNotReserveAgainAndUnknownTerminationHoldsTheSharedSlot() throws Exception {
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(temporary,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "a".repeat(64)),"activity");
    var budget = store.bindOntologyReadingBudget("b".repeat(64),java.util.List.of("c".repeat(64)),2000,6);
    var physical = new java.util.concurrent.atomic.AtomicInteger();
    var provider = budgeted(store,budget,"activity-fast",request -> {
      physical.incrementAndGet();
      return new org.sourceanalysis.app.adapter.provider.StructuredModelResponse(request.untrustedInputJson(),ID);
    });
    var journal = new RunJournalStructuredProvider(java.nio.file.Files.createDirectory(temporary.resolve("provider")),ID,provider);
    assertThat(journal.generate(request("ok"))).isEqualTo(journal.generate(request("ok")));
    assertThat(physical).hasValue(1);
    assertThat(store.ontologyReadingBudget(budget).path("reservedStarts").asInt()).isEqualTo(1);
    var failed = budgeted(store,budget,"process-fast",request -> {
      throw new org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure("fixture",true,false);
    });
    assertThatThrownBy(() -> failed.generate(request("unknown"))).hasMessage("fixture");
    assertThat(store.ontologyReadingBudget(budget).path("inFlight").asInt()).isEqualTo(1);
    assertThatThrownBy(() -> failed.generate(request("unknown"))).hasMessageContaining("ALREADY_RESERVED");
    assertThat(store.ontologyReadingBudget(budget).path("reservedStarts").asInt()).isEqualTo(2);
  }

  @Test void provenNoStartAndEndedFailureReleaseOnlyConcurrency() throws Exception {
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(temporary,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "a".repeat(64)),"activity");
    var budget = store.bindOntologyReadingBudget("b".repeat(64),java.util.List.of("c".repeat(64)),2000,6);
    for (boolean started : java.util.List.of(false,true)) {
      var provider = budgeted(store,budget,"fixture-" + started,request -> {
        throw new org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure("fixture",started,started);
      });
      assertThatThrownBy(() -> provider.generate(request("failure-" + started))).hasMessage("fixture");
    }
    var state = store.ontologyReadingBudget(budget);
    assertThat(state.path("reservedStarts").asInt()).isEqualTo(2);
    assertThat(state.path("observedStarts").asInt()).isEqualTo(1);
    assertThat(state.path("inFlight").asInt()).isZero();
  }

  @Test void activityAndProcessParallelAttemptsShareOntologyAdmissionAndSixSlots() throws Exception {
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(temporary,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "a".repeat(64)),"activity");
    var budget = store.bindOntologyReadingBudget("b".repeat(64),java.util.List.of("c".repeat(64)),2000,6);
    store.reserveOntologyReadingStart(budget,"d".repeat(64)); // Existing ontology launch owns one slot.
    store.observeOntologyReadingStart(budget,"d".repeat(64));
    var attempted = new java.util.concurrent.CountDownLatch(8);
    var release = new java.util.concurrent.CountDownLatch(1);
    var accepted = new java.util.concurrent.atomic.AtomicInteger();
    var rejected = new java.util.concurrent.atomic.AtomicInteger();
    var pool = java.util.concurrent.Executors.newFixedThreadPool(8);
    try {
      var tasks = new java.util.ArrayList<java.util.concurrent.Future<?>>();
      for (int i = 0; i < 8; i++) {
        final int index = i;
        var provider = budgeted(store,budget,i % 2 == 0 ? "activity" : "process",request -> {
          accepted.incrementAndGet(); attempted.countDown();
          try { if (!release.await(20,java.util.concurrent.TimeUnit.SECONDS)) throw new AssertionError("release timeout"); }
          catch (InterruptedException e) { throw new AssertionError(e); }
          return new org.sourceanalysis.app.adapter.provider.StructuredModelResponse(request.untrustedInputJson(),ID);
        });
        tasks.add(pool.submit(() -> {
          try { provider.generate(request("parallel-" + index)); }
          catch (org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure failure) {
            assertThat(failure.reasonCode()).isEqualTo("ONTOLOGY_READING_CONCURRENCY_EXHAUSTED");
            rejected.incrementAndGet(); attempted.countDown();
          }
        }));
      }
      assertThat(attempted.await(20,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
      assertThat(store.ontologyReadingBudget(budget).path("inFlight").asInt()).isEqualTo(6);
      release.countDown();
      for (var task : tasks) task.get(20,java.util.concurrent.TimeUnit.SECONDS);
      assertThat(accepted).hasValue(5); assertThat(rejected).hasValue(3);
      assertThat(store.ontologyReadingBudget(budget).path("reservedStarts").asInt()).isEqualTo(6);
      assertThat(store.ontologyReadingBudget(budget).path("observedStarts").asInt()).isEqualTo(6);
      assertThat(store.ontologyReadingBudget(budget).path("inFlight").asInt()).isEqualTo(1);
    } finally { release.countDown(); pool.shutdownNow(); }
  }
  @Test void freshFastCohortHasSixSlotsWhileTheLegacyDefaultStaysEight() throws Exception {
    var method=OntologyConfiguredRuntime.class.getDeclaredMethod("freshReadingConcurrencyCeiling",boolean.class,int.class);
    method.setAccessible(true);
    assertThat(method.invoke(null,true,2000)).isEqualTo(6);
    assertThat(method.invoke(null,false,2000)).isEqualTo(8);
    assertThat(method.invoke(null,true,2)).isEqualTo(2);
  }
  @Test void fastJobsFreezeTheExistingBudgetAndRejectUnbudgetedOrAlternativeRoutes() throws Exception {
    ObjectNode jobs=JSON.createObjectNode().put("maxConcurrentJobs",6);
    ObjectNode provider=declaration().put("serviceTier","fast").put("maxConcurrentJobs",6);
    jobs.putObject("providers").set("fixture",provider);
    ObjectNode routing=jobs.putObject("routing");
    for (String route:ModelJobsConfiguration.ROUTES)routing.putArray(route).add("fixture");
    ObjectNode budget=jobs.putObject("readingBudget").put("cohortId","a".repeat(64))
        .put("sourceBasisSha256","b".repeat(64)).put("maxStarts",2000).put("maxConcurrency",6);
    budget.putArray("entryIds").add("c".repeat(64));
    var loaded=ModelJobsConfiguration.load(jobs,new org.sourceanalysis.app.artifact.CanonicalJsonCodec());
    var original=loaded.readingBudget();
    budget.put("maxStarts",1);loaded.readingBudget().put("maxStarts",2);
    assertThat(loaded.readingBudget()).isEqualTo(original);
    assertThatThrownBy(()->ModelJobsConfiguration.load(jobs,new org.sourceanalysis.app.artifact.CanonicalJsonCodec()))
        .hasMessage("CONFIGURATION_INVALID");
    jobs.set("readingBudget",original);
    ObjectNode bounded=jobs.deepCopy().put("maxConcurrentJobs",3);
    ((ObjectNode)bounded.at("/providers/fixture")).put("maxConcurrentJobs",3);
    ((ObjectNode)bounded.path("readingBudget")).put("maxStarts",17).put("maxConcurrency",3);
    var boundedConfiguration=ModelJobsConfiguration.load(bounded,new org.sourceanalysis.app.artifact.CanonicalJsonCodec());
    var store=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(temporary,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"a".repeat(64)),"activity");
    var exact=store.bindOntologyReadingBudget("b".repeat(64),java.util.List.of("c".repeat(64)),17,3);
    store.reserveOntologyReadingStart(exact,"d".repeat(64));
    ObjectNode descriptor=boundedConfiguration.readingBudget().put("cohortId",exact.cohortId());
    var reopen=SourceAnalysisExecution.class.getDeclaredMethod("reopenSharedReadingBudget",
        org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.class,ObjectNode.class);
    reopen.setAccessible(true);
    var reopened=(org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding)
        reopen.invoke(null,store,descriptor);
    assertThat(reopened.cohortId()).isEqualTo(exact.cohortId());
    assertThat(reopened.maxStarts()).isEqualTo(17);
    assertThat(reopened.maxConcurrency()).isEqualTo(3);
    descriptor.put("maxStarts",18);
    assertThatThrownBy(()->reopen.invoke(null,store,descriptor)).hasCauseInstanceOf(IllegalStateException.class);
    ObjectNode unbudgeted=jobs.deepCopy();unbudgeted.remove("readingBudget");
    assertThatThrownBy(()->ModelJobsConfiguration.load(unbudgeted,new org.sourceanalysis.app.artifact.CanonicalJsonCodec()))
        .hasMessage("FAST_READING_SHARED_BUDGET_REQUIRED");
    ((ObjectNode)jobs.path("providers")).set("spare",provider.deepCopy().put("quotaScope","spare"));
    routing.withArray("processGroup").add("spare");
    assertThatThrownBy(()->ModelJobsConfiguration.load(jobs,new org.sourceanalysis.app.artifact.CanonicalJsonCodec()))
        .hasMessage("CONFIGURATION_INVALID");
  }
  @Test void exhaustedOrForeignBudgetCannotStartAnUnpaidClient() throws Exception {
    var store=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(temporary,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"a".repeat(64)),"activity");
    var budget=store.bindOntologyReadingBudget("b".repeat(64),java.util.List.of("c".repeat(64)),1,1);
    store.reserveOntologyReadingStart(budget,"d".repeat(64));
    store.observeOntologyReadingStart(budget,"d".repeat(64));store.finishOntologyReadingStart(budget,"d".repeat(64),true);
    var launches=new java.util.concurrent.atomic.AtomicInteger();
    org.sourceanalysis.app.adapter.provider.StructuredModelProvider client=request->{launches.incrementAndGet();
      return new org.sourceanalysis.app.adapter.provider.StructuredModelResponse(request.untrustedInputJson(),ID);};
    var provider=budgeted(store,budget,"activity",client);
    assertThatThrownBy(()->provider.generate(request("exhausted"))).hasMessage("ONTOLOGY_READING_BUDGET_EXHAUSTED");
    var foreign=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(java.nio.file.Files.createDirectory(temporary.resolve("foreign")),
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"a".repeat(64)),"process");
    var wrongRoot=budgeted(foreign,budget,"process",client);
    assertThatThrownBy(()->wrongRoot.generate(request("wrong-root"))).hasMessage("ONTOLOGY_READING_BUDGET_ROOT_MISMATCH");
    assertThat(launches).hasValue(0);
    assertThat(store.ontologyReadingBudget(budget).path("reservedStarts").asInt()).isEqualTo(1);
  }
  @Test void pendingJournalGuardDoesNotPayForASecondPhysicalAttempt() throws Exception {
    var store=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(temporary,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"a".repeat(64)),"activity");
    var budget=store.bindOntologyReadingBudget("b".repeat(64),java.util.List.of("c".repeat(64)),2000,6);
    var entered=new java.util.concurrent.CountDownLatch(1);var release=new java.util.concurrent.CountDownLatch(1);
    var launches=new java.util.concurrent.atomic.AtomicInteger();
    var adapter=budgeted(store,budget,"activity",request->{launches.incrementAndGet();entered.countDown();
      try { if(!release.await(20,java.util.concurrent.TimeUnit.SECONDS))throw new AssertionError("release timeout"); }
      catch(InterruptedException e){throw new AssertionError(e);}
      return new org.sourceanalysis.app.adapter.provider.StructuredModelResponse(request.untrustedInputJson(),ID);});
    var journal=new RunJournalStructuredProvider(java.nio.file.Files.createDirectory(temporary.resolve("provider")),ID,adapter);
    var worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    try {
      var first=worker.submit(()->journal.generate(request("same")));
      assertThat(entered.await(20,java.util.concurrent.TimeUnit.SECONDS)).isTrue();
      assertThatThrownBy(()->journal.generate(request("same"))).hasMessage("RUN_JOURNAL_STARTED_REPLAY_FORBIDDEN");
      assertThat(store.ontologyReadingBudget(budget).path("reservedStarts").asInt()).isEqualTo(1);
      release.countDown();var response=first.get(20,java.util.concurrent.TimeUnit.SECONDS);
      assertThat(journal.generate(request("same"))).isEqualTo(response);assertThat(launches).hasValue(1);
    }finally{release.countDown();worker.shutdownNow();}
  }
}
