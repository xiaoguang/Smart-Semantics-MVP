package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Neutral private-journal checks; fixtures prove record handling, not business semantics. */
class OntologySavedSemanticReviewTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String RUNTIME =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";
  private static final String PHASE = "ontology-refinement";
  private static final String TASK_KEY = "neutral-review-target";
  private static final String TARGET = TASK_KEY;
  private static final String FINGERPRINT = "1".repeat(64);
  private static final String PHYSICAL_REQUEST_KEY = "2".repeat(64);
  private static final String COHORT_ID = "3".repeat(64);
  private static final String CREATED_AT = "2026-10-31T12:00:00Z";
  private static final String FINISHED_AT = "2026-10-31T12:00:01Z";
  private static final Set<String> STARTED_FIELDS =
      Set.of(
          "domain",
          "target",
          "model",
          "reasoning",
          "serviceTier",
          "inputSha256",
          "promptSha256",
          "schemaSha256",
          "sourcePacketSha256",
          "projectionReceiptSha256",
          "maxOutputBytes",
          "schemaVersion",
          "runId",
          "inputFingerprint",
          "physicalRequestKey",
          "cohortId",
          "createdAt");
  private static final Set<String> OUTCOME_FIELDS =
      Set.of(
          "domain",
          "target",
          "model",
          "reasoning",
          "serviceTier",
          "inputSha256",
          "promptSha256",
          "schemaSha256",
          "sourcePacketSha256",
          "projectionReceiptSha256",
          "maxOutputBytes",
          "schemaVersion",
          "runId",
          "inputFingerprint",
          "physicalRequestKey",
          "cohortId",
          "createdAt",
          "status",
          "requestStarted",
          "requestEnded",
          "runtimeIdentity",
          "runtimeIdentityEvidence",
          "parsedResponse",
          "schemaValidation",
          "elapsedMillis",
          "finishedAt");
  private static final Set<String> RUNTIME_IDENTITY_FIELDS =
      Set.of("upstreamProvider", "model", "reasoningEffort", "sandbox");

  @TempDir Path temporaryDirectory;

  @Test
  void returnsCompleteNeutralReviewWithDistinctPhysicalAndCapturedHashesWithoutWriting()
      throws Exception {
    ReviewFixture fixture =
        saveReview("complete", true, response("captured"), response("captured"), true);
    Set<String> before = tree(fixture.journalDirectory());

    ObjectNode review = invokeVerifier(verifier(), fixture, fixture.outcomeSha256(), COHORT_ID);

    assertThat(review.path("runId").asText()).isEqualTo(fixture.runId().value());
    assertThat(review.path("phase").asText()).isEqualTo(PHASE);
    assertThat(review.path("taskKey").asText()).isEqualTo(TASK_KEY);
    assertThat(review.path("inputFingerprint").asText()).isEqualTo(FINGERPRINT);
    assertThat(review.path("physicalRequestKey").asText()).isEqualTo(PHYSICAL_REQUEST_KEY);
    assertThat(review.path("cohortId").asText()).isEqualTo(COHORT_ID);
    assertThat(review.path("proposalState").asText()).isEqualTo("PROPOSAL_NOT_APPLIED");
    assertThat(review.path("parsedResponse")).isEqualTo(fixture.parsedResponse());
    assertThat(review.path("rawUtf8Sha256").asText()).isEqualTo(fixture.rawUtf8Sha256());
    assertRecordReference(review, "startedRef", "ONTOLOGY_STARTED", fixture.startedPath());
    assertRecordReference(review, "outcomeRef", "ONTOLOGY_OUTCOME", fixture.outcomePath());
    assertRecordReference(review, "rawRef", "ONTOLOGY_RAW", fixture.rawPath());
    assertThat(review.path("author").path("upstreamProvider").asText()).isEqualTo("unit-provider");
    assertThat(review.path("author").path("model").asText()).isEqualTo("neutral-model");
    assertThat(review.path("author").path("reasoningEffort").asText()).isEqualTo("minimal");
    assertThat(tree(fixture.journalDirectory())).isEqualTo(before);
  }

  @Test
  void rejectsMismatchedAndIncompleteSavedReviewsWithoutChangingPrivateFiles() throws Exception {
    Method verifier = verifier();
    ReviewFixture complete =
        saveReview("negative-base", true, response("captured"), response("captured"), true);
    assertRejectedWithoutWriting(verifier, complete, complete.outcomeSha256(), "f".repeat(64));
    assertRejectedWithoutWriting(verifier, complete, "e".repeat(64), COHORT_ID);

    ReviewFixture rawMismatch =
        saveReview("raw-mismatch", true, response("captured"), response("different"), true);
    assertRejectedWithoutWriting(
        verifier, rawMismatch, rawMismatch.outcomeSha256(), COHORT_ID);

    ReviewFixture unavailableRaw =
        saveReview("unavailable-raw", true, response("captured"), response("captured"), false);
    assertRejectedWithoutWriting(
        verifier, unavailableRaw, unavailableRaw.outcomeSha256(), COHORT_ID);

    ReviewFixture missingStart =
        saveReview("missing-start", false, response("captured"), response("captured"), true);
    assertRejectedWithoutWriting(verifier, missingStart, missingStart.outcomeSha256(), COHORT_ID);
  }

  private ReviewFixture saveReview(
      String name,
      boolean writeStarted,
      ObjectNode parsedResponse,
      ObjectNode capturedResponse,
      boolean completeCapture)
      throws Exception {
    Path journal = Files.createDirectory(temporaryDirectory.resolve(name));
    AnalysisRunId runId = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
    PrivateModelJobResultStore store = new PrivateModelJobResultStore(journal, runId, PHASE);
    ObjectNode started = started(runId);
    assertThat(fieldNames(started)).isEqualTo(STARTED_FIELDS);
    if (writeStarted) store.writeOntologyStarted(TASK_KEY, started);

    byte[] capturedBytes = CANONICAL.encodeCanonical(capturedResponse).copyToByteArray();
    StructuredModelRawCapture capture =
        completeCapture
            ? StructuredModelRawCapture.fromActual(ImmutableBytes.copyOf(capturedBytes))
            : StructuredModelRawCapture.unavailable();
    store.writeOntologyRaw(TASK_KEY, capture);

    ObjectNode outcome = outcome(runId, parsedResponse);
    assertThat(fieldNames(outcome)).isEqualTo(OUTCOME_FIELDS);
    assertThat(fieldNames((ObjectNode) outcome.path("runtimeIdentity")))
        .isEqualTo(RUNTIME_IDENTITY_FIELDS);
    store.writeOntologyOutcome(TASK_KEY, outcome);
    Path job =
        journal
            .resolve("model-jobs")
            .resolve(runId.value().substring("analysis-run:".length()))
            .resolve(PHASE)
            .resolve(TASK_KEY);
    return new ReviewFixture(
        journal,
        runId,
        parsedResponse.deepCopy(),
        sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()),
        sha256(capturedBytes),
        job.resolve("ontology-started.json"),
        job.resolve("ontology-outcome.json"),
        job.resolve("ontology-raw.json"));
  }

  private static ObjectNode started(AnalysisRunId runId) {
    return commonRecord(runId, "neutral-review-started-v1").put("createdAt", CREATED_AT);
  }

  private static ObjectNode outcome(AnalysisRunId runId, ObjectNode parsedResponse) {
    ObjectNode value = commonRecord(runId, "neutral-review-outcome-v1");
    value.put("createdAt", CREATED_AT);
    value.put("status", "COMPLETED");
    value.put("requestStarted", true);
    value.put("requestEnded", true);
    value.set("runtimeIdentity", runtimeIdentity());
    value.put("runtimeIdentityEvidence", "neutral-runtime-evidence");
    value.set("parsedResponse", parsedResponse.deepCopy());
    value.put("schemaValidation", "neutral-schema-validation");
    value.put("elapsedMillis", 17);
    value.put("finishedAt", FINISHED_AT);
    return value;
  }

  private static ObjectNode commonRecord(AnalysisRunId runId, String schemaVersion) {
    return JSON.createObjectNode()
        .put("domain", "neutral-fixture")
        .put("target", TARGET)
        .put("model", "neutral-model")
        .put("reasoning", "minimal")
        .put("serviceTier", "fixture")
        .put("inputSha256", "4".repeat(64))
        .put("promptSha256", "5".repeat(64))
        .put("schemaSha256", "6".repeat(64))
        .put("sourcePacketSha256", "7".repeat(64))
        .put("projectionReceiptSha256", "8".repeat(64))
        .put("maxOutputBytes", 4_096)
        .put("schemaVersion", schemaVersion)
        .put("runId", runId.value())
        .put("inputFingerprint", FINGERPRINT)
        .put("physicalRequestKey", PHYSICAL_REQUEST_KEY)
        .put("cohortId", COHORT_ID);
  }

  private static ObjectNode runtimeIdentity() {
    return JSON.createObjectNode()
        .put("upstreamProvider", "unit-provider")
        .put("model", "neutral-model")
        .put("reasoningEffort", "minimal")
        .put("sandbox", "offline");
  }

  private static ObjectNode response(String value) {
    return JSON.createObjectNode().put("fixtureKind", "synthetic").put("value", value);
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> fields = new HashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static void assertRecordReference(
      ObjectNode review, String field, String kind, Path physicalFile) throws Exception {
    assertThat(review.path(field).path("recordKind").asText()).isEqualTo(kind);
    assertThat(review.path(field).path("sha256").asText())
        .isEqualTo(sha256(Files.readAllBytes(physicalFile)));
  }

  private static void assertRejectedWithoutWriting(
      Method verifier, ReviewFixture fixture, String expectedSha256, String expectedCohort)
      throws Exception {
    Set<String> before = tree(fixture.journalDirectory());
    assertThatThrownBy(
            () -> invokeVerifier(verifier, fixture, expectedSha256, expectedCohort))
        .isInstanceOf(RuntimeException.class);
    assertThat(tree(fixture.journalDirectory())).isEqualTo(before);
  }

  private static Method verifier() throws Exception {
    Class<?> runtime = Class.forName(RUNTIME);
    Method method =
        runtime.getDeclaredMethod(
            "verifySavedSemanticReview",
            Path.class,
            AnalysisRunId.class,
            String.class,
            String.class,
            String.class);
    assertThat(Modifier.isPrivate(method.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(method.getModifiers())).isTrue();
    assertThat(method.getReturnType()).isEqualTo(ObjectNode.class);
    method.setAccessible(true);
    return method;
  }

  private static ObjectNode invokeVerifier(
      Method method, ReviewFixture fixture, String expectedSha256, String expectedCohort)
      throws Exception {
    try {
      return (ObjectNode)
          method.invoke(
              null,
              fixture.journalDirectory(),
              fixture.runId(),
              TASK_KEY,
              expectedSha256,
              expectedCohort);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static Set<String> tree(Path root) throws Exception {
    try (var paths = Files.walk(root)) {
      return paths
          .map(root::relativize)
          .map(Path::toString)
          .collect(Collectors.toCollection(TreeSet::new));
    }
  }

  private static String sha256(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  private record ReviewFixture(
      Path journalDirectory,
      AnalysisRunId runId,
      ObjectNode parsedResponse,
      String outcomeSha256,
      String rawUtf8Sha256,
      Path startedPath,
      Path outcomePath,
      Path rawPath) {}
}
