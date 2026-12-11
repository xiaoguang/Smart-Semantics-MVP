package org.sourceanalysis.app.analysis.interpretation.activity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.fail;

import com.fasterxml.jackson.databind.JsonNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/**
 * RED contract for durable, immutable Step05 Activity stage attempts.
 *
 * <p>The assertion is intentionally at the Activity boundary and private-journal filesystem rather
 * than against a proposed store helper: a successful stage must be reusable from its verified
 * per-attempt record, while a historical v2 reviewed pair cannot stand in for a v3 stage success.
 */
class ActivityStageAttemptStoreTest {

  private static final String RUN_ID = "analysis-run:" + "d".repeat(64);
  static final ModelRuntimeIdentityV1 IDENTITY =
      new ModelRuntimeIdentityV1("scripted", "retry-fixture", "xhigh", "read-only");

  @Test
  void compactReviewJsonOnlyAddsReviewInstructionsAndKeepsStageHistoryIsolated(
      @TempDir Path temporary) throws Exception {
    // Exact approved addition from activity-compact-review-format.txt; no workspace dependency.
    String compactInstructions =
        "输出格式：只返回一个紧凑、完整、可解析的 JSON 对象。JSON 结构符号与值之间不插入空格、换行、制表符或缩进，数组的左方括号后直接写第一个值或右方括号。字符串内容按 JSON"
            + " 规则正常转义；外层右花括号输出后立即结束。";
    String draftRaw = "{\"activities\":[]}";
    String reviewRaw = "{\"activities\":[],\"unexplainedEntries\":[\"E1\"]}";
    Path journal = Files.createDirectory(temporary.resolve("journal"));
    CodeReadingMaterialSet materials = persistedSinglePacket(temporary.resolve("step05"));
    ActivityExplanationProfile legacy =
        new ActivityExplanationProfile(128_000, 16_000, 2, 32, 4_000);
    RecordingProvider oldProvider = new RecordingProvider();
    ActivityExplanationResult oldResult =
        explain(configuredExplainer(oldProvider, journal), materials, legacy);
    assertThat(oldProvider.requests)
        .extracting(StructuredModelRequest::taskKind)
        .containsExactly("ACTIVITY_DRAFT", "ACTIVITY_REVIEW");
    StructuredModelRequest oldDraft = oldProvider.requests.get(0);
    StructuredModelRequest oldReview = oldProvider.requests.get(1);
    for (int index = 0; index < 2; index++) {
      String resourceName = List.of("activity-draft-v2.txt", "activity-review-v2.txt").get(index);
      try (var resource = ActivityStageAttemptStoreTest.class.getResourceAsStream(resourceName)) {
        assertThat(resource).isNotNull();
        assertThat(oldProvider.requests.get(index).systemInstructions())
            .isEqualTo(new String(resource.readAllBytes(), StandardCharsets.UTF_8).strip());
      }
    }
    Path oldDraftAttempt = assertSavedStage(journal, oldDraft, draftRaw);
    Path oldReviewAttempt = assertSavedStage(journal, oldReview, reviewRaw);
    Map<Path, byte[]> oldHistory = snapshotFiles(oldReviewAttempt.getParent().getParent());

    // Reflection keeps this test compilable before the new optional profile field exists.
    ActivityExplanationProfile explicitFalse = compactReviewProfile(false);
    RecordingProvider defaultReopen = new RecordingProvider();
    assertThat(explain(configuredExplainer(defaultReopen, journal), materials, explicitFalse))
        .isEqualTo(oldResult);
    assertThat(defaultReopen.requests)
        .as("five arguments still mean compactReviewJson=false")
        .isEmpty();

    ActivityExplanationProfile compact = compactReviewProfile(true);
    RecordingProvider newProvider = new RecordingProvider();
    ActivityExplanationResult newResult =
        explain(configuredExplainer(newProvider, journal), materials, compact);
    assertThat(newProvider.requests)
        .as("the changed REVIEW prompt cannot reuse either stage under the old job identity")
        .extracting(StructuredModelRequest::taskKind)
        .containsExactly("ACTIVITY_DRAFT", "ACTIVITY_REVIEW");
    StructuredModelRequest newDraft = newProvider.requests.get(0);
    StructuredModelRequest newReview = newProvider.requests.get(1);
    assertThat(newDraft.systemInstructions()).isEqualTo(oldDraft.systemInstructions());
    assertThat(newReview.systemInstructions()).startsWith(oldReview.systemInstructions());
    assertThat(
            newReview
                .systemInstructions()
                .substring(oldReview.systemInstructions().length())
                .strip())
        .isEqualTo(compactInstructions);
    for (int index = 0; index < 2; index++) {
      StructuredModelRequest before = oldProvider.requests.get(index);
      StructuredModelRequest after = newProvider.requests.get(index);
      assertThat(after.untrustedInputJson()).isEqualTo(before.untrustedInputJson());
      assertThat(after.outputJsonSchema()).isEqualTo(before.outputJsonSchema());
      assertThat(after.maxOutputBytes()).isEqualTo(before.maxOutputBytes());
      assertThat(after.taskId()).isNotEqualTo(before.taskId());
    }
    assertThat(newResult).isEqualTo(oldResult);
    Path newDraftAttempt = assertSavedStage(journal, newDraft, draftRaw);
    Path newReviewAttempt = assertSavedStage(journal, newReview, reviewRaw);
    assertThat(newDraftAttempt.getParent().getParent())
        .isEqualTo(newReviewAttempt.getParent().getParent());
    CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    JsonNode oldRequest = parse(canonicalJson, oldReviewAttempt.resolve("request.json"));
    JsonNode newRequest = parse(canonicalJson, newReviewAttempt.resolve("request.json"));
    assertThat(newRequest.path("jobKey")).isNotEqualTo(oldRequest.path("jobKey"));
    for (List<Path> pair :
        List.of(
            List.of(oldDraftAttempt, newDraftAttempt),
            List.of(oldReviewAttempt, newReviewAttempt))) {
      JsonNode before = parse(canonicalJson, pair.get(0).resolve("request.json"));
      JsonNode after = parse(canonicalJson, pair.get(1).resolve("request.json"));
      assertThat(after.path("stageFingerprint")).isNotEqualTo(before.path("stageFingerprint"));
      assertThat(after.path("providerBindingKey")).isEqualTo(before.path("providerBindingKey"));
      assertThat(after.path("quotaScope")).isEqualTo(before.path("quotaScope"));
    }

    Map<Path, byte[]> newHistory = snapshotFiles(newReviewAttempt.getParent().getParent());
    RecordingProvider compactReopen = new RecordingProvider();
    assertThat(explain(configuredExplainer(compactReopen, journal), materials, compact))
        .isEqualTo(newResult);
    assertThat(compactReopen.requests)
        .as("the new prompt must also reopen its own stages")
        .isEmpty();
    RecordingProvider oldReopen = new RecordingProvider();
    assertThat(explain(configuredExplainer(oldReopen, journal), materials, legacy))
        .isEqualTo(oldResult);
    assertThat(oldReopen.requests)
        .as("old stages remain reusable after compact execution")
        .isEmpty();
    for (Map<Path, byte[]> history : List.of(oldHistory, newHistory)) {
      for (Map.Entry<Path, byte[]> record : history.entrySet()) {
        assertThat(Files.readAllBytes(record.getKey())).isEqualTo(record.getValue());
      }
    }

    // Transplant into a separate journal, preserving both actual histories above byte for byte.
    Path borrowedJournal = Files.createDirectory(temporary.resolve("borrowed-journal"));
    Path newJob = newReviewAttempt.getParent().getParent();
    Path borrowedJob = borrowedJournal.resolve(journal.relativize(newJob));
    copyStage(newDraftAttempt.getParent(), borrowedJob.resolve("DRAFT"));
    copyStage(oldReviewAttempt.getParent(), borrowedJob.resolve("REVIEW"));
    RecordingProvider borrowedProvider = new RecordingProvider();
    assertThatThrownBy(
            () ->
                explain(configuredExplainer(borrowedProvider, borrowedJournal), materials, compact))
        .hasRootCauseMessage("ACTIVITY_STAGE_SUCCESS_INVALID");
    assertThat(borrowedProvider.requests)
        .as("a borrowed success must not trigger new model calls")
        .isEmpty();
  }

  @Test
  void installsImmutableStartedResponseValidationAndSuccessRecordsThenReusesVerifiedStages(
      @TempDir Path temporary) throws Exception {
    Path journal = Files.createDirectory(temporary.resolve("journal"));
    CodeReadingMaterialSet materials = persistedSinglePacket(temporary.resolve("step05"));
    SuccessfulProvider firstProvider = new SuccessfulProvider();

    explain(configuredExplainer(firstProvider, journal), materials);

    assertThat(firstProvider.callsByKind())
        .containsEntry("ACTIVITY_DRAFT", 1)
        .containsEntry("ACTIVITY_REVIEW", 1);

    List<Path> attempts;
    try (var paths = Files.walk(journal)) {
      attempts =
          paths.filter(path -> path.getFileName().toString().equals("attempt-1")).sorted().toList();
    }
    assertThat(attempts)
        .as("DRAFT and REVIEW each persist their own first immutable attempt")
        .hasSize(2);
    Map<Path, byte[]> immutableBytes = new LinkedHashMap<>();
    CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    for (Path attempt : attempts) {
      assertThat(attempt.getParent().getFileName().toString()).isIn("DRAFT", "REVIEW");
      for (String name :
          List.of(
              "request.json", "started.json", "response.json", "validation.json", "outcome.json")) {
        Path record = attempt.resolve(name);
        assertThat(record).as("attempt record %s", name).isRegularFile();
        immutableBytes.put(record, Files.readAllBytes(record));
      }
      JsonNode started = parse(canonicalJson, attempt.resolve("started.json"));
      JsonNode validation = parse(canonicalJson, attempt.resolve("validation.json"));
      JsonNode outcome = parse(canonicalJson, attempt.resolve("outcome.json"));
      assertThat(allScalarText(started)).contains("STARTED");
      assertThat(validation.isObject()).isTrue();
      assertThat(validation.size()).isPositive();
      assertThat(allScalarText(outcome)).contains("SUCCESS");
    }

    SuccessfulProvider secondProvider = new SuccessfulProvider();
    explain(configuredExplainer(secondProvider, journal), materials);

    assertThat(secondProvider.callsByKind())
        .as("the same batch may reopen only verified successful stages")
        .isEmpty();
    for (Map.Entry<Path, byte[]> record : immutableBytes.entrySet()) {
      assertThat(Files.readAllBytes(record.getKey()))
          .as("the prior attempt event is never overwritten during same-batch reuse")
          .isEqualTo(record.getValue());
    }
    try (var paths = Files.walk(journal)) {
      List<Path> reviewedResults =
          paths
              .filter(path -> path.getFileName().toString().equals("reviewed-result.json"))
              .toList();
      assertThat(reviewedResults)
          .as("the new complete record must index verified stage success, not resurrect a v2 pair")
          .singleElement()
          .satisfies(
              result ->
                  assertThat(parse(canonicalJson, result).path("schemaVersion").asText())
                      .as("new stage success must not be written as the historical complete pair")
                      .isEqualTo("model-job-reviewed-result-v4"));
    }
  }

  static CodeReadingMaterialSet persistedSinglePacket(Path root) throws Exception {
    Method fixture =
        ActivityMaterialProjectorTest.class.getDeclaredMethod(
            "persistedStep05Material", Path.class);
    fixture.setAccessible(true);
    CodeReadingMaterialSet complete = (CodeReadingMaterialSet) fixture.invoke(null, root);
    CodeReadingMaterialSet.Packet packet = complete.packets().get(0);
    return new CodeReadingMaterialSet(
        complete.header(),
        List.of(packet),
        complete.coverage().stream()
            .filter(
                coverage ->
                    packet.entries().stream()
                        .anyMatch(entry -> entry.entryId().equals(coverage.entryId())))
            .toList());
  }

  static ActivityExplainer configuredExplainer(StructuredModelProvider provider, Path journal) {
    return ActivityExplainer.forExecution(
        provider,
        new ActivityJobExecutionConfiguration(
            1, "pro", "retry-fixture-scope", journal, new AnalysisRunId(RUN_ID), IDENTITY));
  }

  static ActivityExplanationResult explain(
      ActivityExplainer explainer, CodeReadingMaterialSet materials) throws Exception {
    return explain(
        explainer, materials, new ActivityExplanationProfile(128_000, 16_000, 2, 32, 4_000));
  }

  private static ActivityExplanationResult explain(
      ActivityExplainer explainer,
      CodeReadingMaterialSet materials,
      ActivityExplanationProfile profile)
      throws Exception {
    Class<?> requestType = requiredType("ExplainCodeReadingMaterialsRequest");
    Constructor<?> constructor =
        requestType.getConstructor(
            CodeReadingMaterialSet.class, ActivityExplanationProfile.class, int.class);
    Object request = constructor.newInstance(materials, profile, 1);
    try {
      return (ActivityExplanationResult)
          ActivityExplainer.class.getMethod("explain", requestType).invoke(explainer, request);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) {
        throw exception;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw failure;
    }
  }

  private static ActivityExplanationProfile compactReviewProfile(boolean enabled) throws Exception {
    Constructor<ActivityExplanationProfile> constructor;
    try {
      constructor =
          ActivityExplanationProfile.class.getConstructor(
              int.class, int.class, int.class, int.class, int.class, boolean.class);
    } catch (NoSuchMethodException missing) {
      return fail(
          "compactReviewJson requires the six-argument ActivityExplanationProfile constructor",
          missing);
    }
    return constructor.newInstance(128_000, 16_000, 2, 32, 4_000, enabled);
  }

  private static Path assertSavedStage(
      Path journal, StructuredModelRequest outbound, String rawResponse) throws Exception {
    CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    List<Path> requests;
    try (var paths = Files.walk(journal)) {
      requests =
          paths
              .filter(path -> path.getFileName().toString().equals("request.json"))
              .filter(
                  path ->
                      outbound.taskId().equals(parse(canonicalJson, path).path("taskId").asText()))
              .toList();
    }
    assertThat(requests).hasSize(1);
    Path attempt = requests.get(0).getParent();
    JsonNode savedRequest = parse(canonicalJson, requests.get(0));
    String stage = outbound.taskKind().equals("ACTIVITY_DRAFT") ? "DRAFT" : "REVIEW";
    String jobKey = attempt.getParent().getParent().getFileName().toString();
    assertThat(jobKey).matches("[0-9a-f]{64}");
    assertThat(savedRequest.path("stageFingerprint").asText()).matches("[0-9a-f]{64}");
    assertThat(savedRequest.path("systemInstructions").asText())
        .isEqualTo(outbound.systemInstructions());
    assertThat(savedRequest.path("input"))
        .isEqualTo(canonicalJson.parseCanonical(outbound.untrustedInputJson()));
    assertThat(savedRequest.path("outputSchema"))
        .isEqualTo(canonicalJson.parseCanonical(outbound.outputJsonSchema()));
    assertThat(savedRequest.path("maxOutputBytes").intValue()).isEqualTo(outbound.maxOutputBytes());
    assertThat(outbound.taskId())
        .isEqualTo(
            "activity:"
                + jobKey
                + ":"
                + outbound.taskKind().toLowerCase(java.util.Locale.ROOT)
                + ":attempt-1");
    for (String event : List.of("request", "started", "response", "validation", "outcome")) {
      JsonNode record = parse(canonicalJson, attempt.resolve(event + ".json"));
      assertThat(record.path("jobKey").asText()).isEqualTo(jobKey);
      assertThat(record.path("stageKey").asText()).isEqualTo(stage);
      assertThat(record.path("attemptOrdinal").intValue()).isEqualTo(1);
    }
    JsonNode response = parse(canonicalJson, attempt.resolve("response.json"));
    assertThat(response.path("responseUtf8").asText()).isEqualTo(rawResponse);
    assertThat(response.path("responseBytes").intValue())
        .isEqualTo(rawResponse.getBytes(StandardCharsets.UTF_8).length);
    assertThat(Base64.getDecoder().decode(response.path("responseBase64").asText()))
        .isEqualTo(rawResponse.getBytes(StandardCharsets.UTF_8));
    assertThat(response.path("runtimeIdentity").path("model").asText()).isEqualTo(IDENTITY.model());
    JsonNode success = parse(canonicalJson, attempt.getParent().resolve("success.json"));
    assertThat(success.path("jobKey").asText()).isEqualTo(jobKey);
    assertThat(success.path("stageKey").asText()).isEqualTo(stage);
    assertThat(success.path("stageFingerprint")).isEqualTo(savedRequest.path("stageFingerprint"));
    assertThat(success.path("status").asText()).isEqualTo("SUCCESS");
    assertThat(success.path("response"))
        .isEqualTo(
            canonicalJson.parseCanonical(
                ImmutableBytes.copyOf(rawResponse.getBytes(StandardCharsets.UTF_8))));
    return attempt;
  }

  private static Map<Path, byte[]> snapshotFiles(Path root) throws Exception {
    Map<Path, byte[]> snapshot = new LinkedHashMap<>();
    try (var paths = Files.walk(root)) {
      for (Path path : paths.filter(Files::isRegularFile).toList()) {
        snapshot.put(path, Files.readAllBytes(path));
      }
    }
    return snapshot;
  }

  private static void copyStage(Path source, Path target) throws Exception {
    for (Map.Entry<Path, byte[]> record : snapshotFiles(source).entrySet()) {
      Path destination = target.resolve(source.relativize(record.getKey()));
      Files.createDirectories(destination.getParent());
      Files.write(destination, record.getValue());
    }
  }

  private static JsonNode parse(CanonicalJsonCodec canonicalJson, Path source) {
    try {
      return canonicalJson.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(source)));
    } catch (java.io.IOException failure) {
      throw new AssertionError(failure);
    }
  }

  private static List<String> allScalarText(JsonNode node) {
    List<String> values = new java.util.ArrayList<>();
    collectScalarText(node, values);
    return values;
  }

  private static void collectScalarText(JsonNode node, List<String> values) {
    if (node.isTextual()) {
      values.add(node.textValue());
    }
    node.elements().forEachRemaining(child -> collectScalarText(child, values));
  }

  private static Class<?> requiredType(String simpleName) {
    try {
      return Class.forName(ActivityStageAttemptStoreTest.class.getPackageName() + "." + simpleName);
    } catch (ClassNotFoundException absent) {
      return fail("missing direct Step05 Activity type: " + simpleName, absent);
    }
  }

  private static final class RecordingProvider extends SuccessfulProvider {
    private final List<StructuredModelRequest> requests = new ArrayList<>();

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      requests.add(request);
      return super.generate(request);
    }
  }

  static class SuccessfulProvider implements StructuredModelProvider {
    private final Map<String, Integer> callsByKind = new LinkedHashMap<>();

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      callsByKind.merge(request.taskKind(), 1, Integer::sum);
      String response =
          "ACTIVITY_REVIEW".equals(request.taskKind())
              ? "{\"activities\":[],\"unexplainedEntries\":[\"E1\"]}"
              : "{\"activities\":[]}";
      return new StructuredModelResponse(
          ImmutableBytes.copyOf(response.getBytes(StandardCharsets.UTF_8)), IDENTITY);
    }

    Map<String, Integer> callsByKind() {
      return Map.copyOf(callsByKind);
    }
  }
}
