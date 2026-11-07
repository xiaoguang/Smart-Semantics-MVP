package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.interpretation.activity.ActivityRetryProfile;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** Direct guards for the same-run saved-outcomes-only recovery mode. */
class OntologySavedOutcomesOnlyTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String BINDING_KEY = "saved-outcome-provider";
  private static final String QUOTA_SCOPE = "saved-outcome-quota";
  private static final ModelRuntimeIdentityV1 RUNTIME = OntologyT08T09Fixture.IDENTITY;

  @TempDir Path journal;

  @BeforeEach
  void useCanonicalTempPath() throws IOException {
    journal = journal.toRealPath();
  }

  @Test
  void savedOnlyReopensSuccessfulPartialAndEndedProviderFailureWithoutAnyWrites() throws Exception {
    Fixture fixture = fixture();
    List<Case> cases =
        List.of(
            new Case("success", Mode.SUCCESS, OntologyUseJobOutcome.Status.SUCCEEDED, true),
            new Case(
                "partial",
                Mode.CONTRACT_INCOMPLETE,
                OntologyUseJobOutcome.Status.SUCCEEDED,
                false),
            new Case(
                "provider-failed",
                Mode.PROVIDER_FAILED,
                OntologyUseJobOutcome.Status.PROVIDER_FAILED,
                false));

    for (Case testCase : cases) {
      Path root = journal.resolve(testCase.name());
      AnalysisRunId run = run("saved-only-" + testCase.name());
      PreparedOntologyUseRequest prepared = fixture.prepared();
      ImmutableBytes responseBytes = responseBytes(prepared, testCase.mode());
      CountingProvider firstProvider = new CountingProvider(responseBytes, testCase.mode(), false);
      ReadingBudgetBinding budget = readingBudget(root, run, fixture);

      OntologyUseJobOutcome stored =
          new OntologyTaskExecutor(
                  configuration(root, run, firstProvider, fixture.profile()))
              .executeUses(List.of(prepared), "ontologySingleEntry", budget)
              .outcomes()
              .get(0);
      assertThat(firstProvider.calls()).isEqualTo(1);
      assertThat(stored.status()).isEqualTo(testCase.expectedStatus());
      assertThat(stored.contractComplete()).isEqualTo(testCase.contractComplete());
      assertThat(stored.completeMetadata().path("requestStarted").asBoolean()).isTrue();
      assertThat(stored.completeMetadata().path("requestEnded").asBoolean()).isTrue();
      if (testCase.mode() == Mode.PROVIDER_FAILED) {
        assertThat(stored.completeMetadata().path("rawCaptureStatus").asText())
            .isEqualTo("COMPLETE");
      }

      Map<String, String> before = fileHashes(root);
      CountingProvider deniedProvider = new CountingProvider(null, Mode.DENY, true);
      ReadingBudgetBinding sameBudget = readingBudget(root, run, fixture);
      OntologyUseJobOutcome reopened =
          savedOutcomesOnly(configuration(root, run, deniedProvider, fixture.profile()))
              .executeUses(List.of(prepared), "ontologySingleEntry", sameBudget)
              .outcomes()
              .get(0);

      assertThat(deniedProvider.calls()).isZero();
      assertThat(CODEC.encodeCanonical(reopened.toJson()))
          .as("the complete persisted outcome reopens with identical canonical bytes")
          .isEqualTo(CODEC.encodeCanonical(stored.toJson()));
      assertThat(fileHashes(root)).isEqualTo(before);
    }
  }

  @Test
  void savedOnlyRejectsMissingOutcomeBeforeProviderReservationOrJournalWrites() throws Exception {
    Fixture fixture = fixture();
    Path root = journal.resolve("missing-outcome");
    AnalysisRunId run = run("saved-only-missing");
    PreparedOntologyUseRequest prepared = fixture.prepared();
    ReadingBudgetBinding budget = readingBudget(root, run, fixture);
    CountingProvider deniedProvider = new CountingProvider(null, Mode.DENY, true);
    Map<String, String> before = fileHashes(root);

    Throwable failure =
        catchThrowable(
            () ->
                savedOutcomesOnly(configuration(root, run, deniedProvider, fixture.profile()))
                    .executeUses(List.of(prepared), "ontologySingleEntry", budget));

    assertThat(failure)
        .as("an absent terminal outcome is rejected before any new attempt")
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("SAVED_OUTCOME_REQUIRED");
    assertThat(deniedProvider.calls()).isZero();
    assertThat(fileHashes(root)).isEqualTo(before);
  }

  @Test
  void savedOnlyPreservesUnknownStartedRejectionWithoutAdditionalWrites() throws Exception {
    Fixture fixture = fixture();
    Path root = journal.resolve("unknown-started");
    AnalysisRunId run = run("saved-only-unknown-started");
    PreparedOntologyUseRequest prepared = fixture.prepared();
    ReadingBudgetBinding budget = readingBudget(root, run, fixture);
    String taskRef = prepared.packet().task().taskRef();
    String key = sha256(taskRef);
    new PrivateModelJobResultStore(root, run, "ontology-single-entry")
        .writeOntologyStarted(key, started(prepared));
    Map<String, String> before = fileHashes(root);
    CountingProvider deniedProvider = new CountingProvider(null, Mode.DENY, true);

    Throwable failure =
        catchThrowable(
            () ->
                savedOutcomesOnly(configuration(root, run, deniedProvider, fixture.profile()))
                    .executeUses(List.of(prepared), "ontologySingleEntry", budget));

    assertThat(failure)
        .as("an unknown started marker keeps the existing uncertain-started rejection")
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("ONTOLOGY_JOB_UNCERTAIN_STARTED");
    assertThat(deniedProvider.calls()).isZero();
    assertThat(fileHashes(root)).isEqualTo(before);
  }

  private static Fixture fixture() {
    OntologyUseTaskPlannerTest.Fixture source = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(source);
    ObjectNode identity = executionIdentity();
    PreparedOntologyUseRequest prepared =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .map(
                task ->
                    new OntologyRequestFactory()
                        .prepareUse(
                            manifest,
                            task.taskRef(),
                            source.corpus(),
                            source.materials(),
                            OntologyUsePrerequisites.none(),
                            OntologyUseTaskPlannerTest.profile(),
                            identity))
            .filter(
                value ->
                    !OntologyUseP06Fixture.selectionKeys(value.packet().input()).isEmpty())
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("saved-outcome fixture needs a LOCAL source selection"));
    return new Fixture(source, prepared, OntologyUseTaskPlannerTest.profile());
  }

  private static ImmutableBytes responseBytes(PreparedOntologyUseRequest prepared, Mode mode) {
    ObjectNode response = OntologyUseP06Fixture.validResponse(prepared);
    if (mode == Mode.CONTRACT_INCOMPLETE) {
      String selection =
          OntologyUseP06Fixture.selectionKeys(prepared.packet().input()).get(0);
      ((ObjectNode)
              response
                  .path("sourceObservations")
                  .path(selection)
                  .path("evidence")
                  .path(0))
          .put("quote", "not present in this prepared source body");
    }
    return CODEC.encodeCanonical(response);
  }

  private static ReadingBudgetBinding readingBudget(Path root, AnalysisRunId run, Fixture fixture) {
    Path canonicalRoot = createCanonicalRoot(root);
    return new PrivateModelJobResultStore(canonicalRoot, run, "ontology-single-entry")
        .bindOntologyReadingBudget(
            sha256("saved-outcome-source-basis"),
            fixture.source().corpus().entryIds().stream().sorted().toList(),
            5,
            1);
  }

  private static ModelJobExecutionConfiguration configuration(
      Path root, AnalysisRunId run, CountingProvider provider, OntologyProfile profile) {
    Path canonicalRoot = createCanonicalRoot(root);
    ObjectNode identity = executionIdentity();
    ModelJobProviderBinding binding =
        new ModelJobProviderBinding(
            BINDING_KEY,
            QUOTA_SCOPE,
            1,
            List.of(provider),
            RUNTIME,
            null,
            identity);
    Map<String, List<String>> routes =
        Map.of(
            "activity", List.of(BINDING_KEY),
            "processGroup", List.of(BINDING_KEY),
            "repositorySummary", List.of(BINDING_KEY),
            "report", List.of(BINDING_KEY),
            "ontologySingleEntry", List.of(BINDING_KEY),
            "ontologyEntryPair", List.of(BINDING_KEY));
    return new ModelJobExecutionConfiguration(
        1,
        Map.of(BINDING_KEY, binding),
        routes,
        canonicalRoot,
        run,
        null,
        ActivityRetryProfile.defaults(),
        null,
        profile);
  }

  private static Path createCanonicalRoot(Path root) {
    Path absolute = root.toAbsolutePath().normalize();
    try {
      Files.createDirectories(absolute);
      return absolute.toRealPath();
    } catch (IOException failure) {
      throw new AssertionError("cannot create canonical private fixture journal", failure);
    }
  }

  private static OntologyTaskExecutor savedOutcomesOnly(
      ModelJobExecutionConfiguration configuration) {
    try {
      return OntologyTaskExecutor.class
          .getDeclaredConstructor(ModelJobExecutionConfiguration.class, boolean.class)
          .newInstance(configuration, true);
    } catch (NoSuchMethodException notImplementedYet) {
      // Let the baseline exercise the real default path so the missing guard is a behavior RED.
      return new OntologyTaskExecutor(configuration);
    } catch (ReflectiveOperationException missingOrInvalidSeam) {
      throw new AssertionError(
          "saved-outcomes-only OntologyTaskExecutor seam could not be constructed",
          missingOrInvalidSeam);
    }
  }

  private static ObjectNode started(PreparedOntologyUseRequest prepared) {
    return JSON.objectNode()
        .put("schemaVersion", "ontology-started-v1")
        .put("taskRef", prepared.packet().task().taskRef())
        .put("fingerprint", prepared.fingerprint())
        .put("providerBindingKey", BINDING_KEY)
        .put("quotaScope", QUOTA_SCOPE)
        .put("maxAttempts", 1);
  }

  private static ObjectNode executionIdentity() {
    ObjectNode runtime = JSON.objectNode();
    runtime.put("upstreamProvider", RUNTIME.upstreamProvider());
    runtime.put("model", RUNTIME.model());
    runtime.put("reasoningEffort", RUNTIME.reasoningEffort());
    runtime.put("sandbox", RUNTIME.sandbox());
    ObjectNode identity = JSON.objectNode();
    identity.put("providerBindingKey", BINDING_KEY);
    identity.put("quotaScope", QUOTA_SCOPE);
    identity.set("runtimeIdentity", runtime);
    identity.put("launcherSha256", sha256("saved-outcomes-only-test-launcher"));
    identity.putNull("serviceTier");
    return identity;
  }

  private static Map<String, String> fileHashes(Path root) throws IOException {
    if (!Files.exists(root)) return Map.of();
    try (Stream<Path> paths = Files.walk(root)) {
      return paths
          .filter(Files::isRegularFile)
          .collect(
              java.util.stream.Collectors.toMap(
                  path -> root.relativize(path).toString(),
                  OntologySavedOutcomesOnlyTest::sha256,
                  (left, right) -> left,
                  java.util.TreeMap::new));
    }
  }

  private static String sha256(Path path) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path)));
    } catch (Exception unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static String sha256(String value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static AnalysisRunId run(String value) {
    return AnalysisRunId.parse("analysis-run:" + sha256(value));
  }

  private enum Mode {
    SUCCESS,
    CONTRACT_INCOMPLETE,
    PROVIDER_FAILED,
    DENY
  }

  private record Case(
      String name,
      Mode mode,
      OntologyUseJobOutcome.Status expectedStatus,
      boolean contractComplete) {}

  private record Fixture(
      OntologyUseTaskPlannerTest.Fixture source,
      PreparedOntologyUseRequest prepared,
      OntologyProfile profile) {}

  private static final class CountingProvider implements StructuredModelProvider {
    private final ImmutableBytes response;
    private final Mode mode;
    private final boolean deny;
    private int calls;

    private CountingProvider(ImmutableBytes response, Mode mode, boolean deny) {
      this.response = response;
      this.mode = mode;
      this.deny = deny;
    }

    int calls() {
      return calls;
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      return generate(request, ignored -> {});
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request, Consumer<StructuredModelRawCapture> rawObserver) {
      calls++;
      if (deny) throw new AssertionError("saved-outcomes-only attempted a provider call");
      ImmutableBytes actual = response;
      if (actual == null) throw new AssertionError("fixture response is required");
      rawObserver.accept(StructuredModelRawCapture.fromActual(actual));
      if (mode == Mode.PROVIDER_FAILED) {
        throw new StructuredModelProviderFailure(
            "SYNTHETIC_TERMINAL_FAILURE",
            true,
            true,
            "synthetic request ended",
            null,
            actual);
      }
      return new StructuredModelResponse(actual, RUNTIME);
    }
  }
}
