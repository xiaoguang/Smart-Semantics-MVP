package org.sourceanalysis.app.analysis.interpretation.activity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.code.EntryCodeContext;
import org.sourceanalysis.app.analysis.code.EntrySeed;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/**
 * RED contract for the persisted reading-plan record and selected full-unit packet.
 *
 * <p>Navigation metadata is not a substitute for source text: this test only accepts a slice packet
 * when every selected unit is present in its full frozen body and every unselected unit is retained
 * as an explicit unread disposition in the versioned private plan record.
 */
class ActivityReadingPlanPersistenceTest {

  @Test
  void retainsShownPagesSelectionsAndUnprocessedUnitsInTheVersionedPrivatePlan() throws Exception {
    Object plan =
        ActivityReadingCoordinatorTest.coordinate(
            new SelectionProvider(), ActivityReadingCoordinatorTest.largeView());

    JsonNode privateRecord = privateRecord(plan);
    assertThat(privateRecord.path("schemaVersion").asText()).isEqualTo("activity-reading-plan-v2");
    assertThat(privateRecord.path("packetId").asText()).isEqualTo("packet:large-reading");
    assertThat(privateRecord.path("navigationPages").isArray()).isTrue();
    assertThat(privateRecord.path("navigationPages")).isNotEmpty();
    assertThat(privateRecord.path("finalSliceKeys")).hasSize(1);
    assertThat(privateRecord.path("finalSliceKeys").get(0).asText()).isEqualTo("slice-validation");
    assertThat(scalarText(privateRecord))
        .contains("M1", "M3", "M2", "M4")
        .doesNotContain(
            ActivityReadingCoordinatorTest.UNIT_TWO_BODY,
            ActivityReadingCoordinatorTest.UNIT_FOUR_BODY);

    List<Object> packets = objectList(plan, "readingPackets");
    assertThat(packets).singleElement().satisfies(this::assertFullSelectedPacket);
  }

  @Test
  void preparesOnlyTheInterruptedDecisionFromTwoAuthenticatedPages(@TempDir Path journal)
      throws Exception {
    ActivityMaterialView view = twoPageContinuationView();
    ActivityReadingProfile historical = new ActivityReadingProfile(7_000, 3_000, 128, 4, 10);
    ActivityReadingProfile current = new ActivityReadingProfile(12_000, 3_000, 128, 4, 10);
    ActivityRetryProfile retry = ActivityRetryProfile.defaults();
    AnalysisRunId run = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
    String job = "b".repeat(64);
    var stages = new PrivateModelJobResultStore(journal, run, "activity");
    var codec = new CanonicalJsonCodec();
    List<StructuredModelRequest> originalRequests = new ArrayList<>();
    List<ObjectNode> originalDecisions = new ArrayList<>();
    StructuredModelProvider oldProvider = request -> {
      originalRequests.add(request);
      int call = originalRequests.size();
      if (call == 3) throw new AssertionError("interruption before the shared provider");
      String unit = call == 1 ? "M2" : "M3";
      ImmutableBytes answer = ImmutableBytes.copyOf(
          response("[]", "[\"" + unit + "\"]", "[]", "[]", false)
              .getBytes(StandardCharsets.UTF_8));
      originalDecisions.add((ObjectNode) codec.parseStrictJson(answer));
      return new StructuredModelResponse(answer, ActivityReadingCoordinatorTest.IDENTITY);
    };
    assertThatThrownBy(
            () -> new ActivityReadingCoordinator(oldProvider, retry, stages, job)
                .coordinate(view, historical))
        .hasMessage("interruption before the shared provider");
    assertThat(originalRequests).extracting(StructuredModelRequest::taskId)
        .containsExactly(
            "activity-reading:packet:legacy-paged:page-1:0:attempt-1",
            "activity-reading:packet:legacy-paged:page-2:1:attempt-1",
            "activity-reading:packet:legacy-paged:selection:2:attempt-1");
    assertThat(stages.readStageAttemptRecord(job, "READING_selection_2", 1, "outcome")).isEmpty();

    var prepared = ActivityReadingCoordinator.prepareNextSelection(
        view, historical, current, retry, stages, job, null);
    assertThat(prepared.recoveredDecisions()).isEqualTo(2);
    assertThat(prepared.previousOutcome()).isEqualTo("STARTED_NO_TERMINAL");
    assertThat(prepared.previousRequest()).isEqualTo(originalRequests.get(2));
    assertThat(prepared.request().taskId())
        .isEqualTo("activity-reading:packet:legacy-paged:continuation-selection:2:attempt-1");
    JsonNode nextInput = codec.parseCanonical(prepared.request().untrustedInputJson());
    assertThat(stringList(nextInput.path("selectedUnitKeys"))).containsExactly("M1", "M2", "M3");
    assertThat(scalarText(nextInput.path("completeUnits")))
        .contains("void entry() { helper(value); }", "void helper() { target(value); }",
            "void target() { require(value); }");

    String selectedScope = """
        [{"sliceKey":"follow-call","entryKeys":["E1"],"requiredUnitKeys":["M3"],"sharedContextUnitKeys":[],"scope":"follow the selected target"}]
        """;
    ImmutableBytes raw = ImmutableBytes.copyOf(
        response("[]", "[]", selectedScope, "[\"follow-call\"]", true)
            .getBytes(StandardCharsets.UTF_8));
    List<StructuredModelRequest> resumedRequests = new ArrayList<>();
    StructuredModelProvider nextProvider = request -> {
      resumedRequests.add(request);
      return new StructuredModelResponse(raw, ActivityReadingCoordinatorTest.IDENTITY);
    };
    ObjectNode result = prepared.applyAnswer(nextProvider.generate(prepared.request()).responseJson());
    assertThat(resumedRequests).containsExactly(prepared.request());
    assertThat(result.path("decisions")).containsExactly(
        originalDecisions.get(0), originalDecisions.get(1), codec.parseStrictJson(raw));
    assertThat(result.path("finishReading").asBoolean()).isTrue();
    assertThat(stringList(result.path("finalSliceKeys"))).containsExactly("follow-call");
    var reopened = ActivityReadingCoordinator.prepareNextSelection(
        view, historical, current, retry, stages, job, null);
    assertThat(reopened.request()).isEqualTo(prepared.request());
    assertThat(reopened.applyAnswer(raw)).isEqualTo(result);
    assertThat(originalRequests).hasSize(3);
    assertThat(resumedRequests).hasSize(1);

    var legacy = new PrivateModelJobResultStore(
        Files.createDirectory(journal.resolve("without-entry-table")), run, "activity");
    var legacyUnstarted = new PrivateModelJobResultStore(
        Files.createDirectory(journal.resolve("without-entry-table-unstarted")), run, "activity");
    var mismatchedLegacy = new PrivateModelJobResultStore(
        Files.createDirectory(journal.resolve("without-entry-table-mismatched")), run, "activity");
    ImmutableBytes lastLegacyInput = null;
    for (String stage : List.of("READING_page-1_0", "READING_page-2_1", "READING_selection_2")) {
      ObjectNode historicalRequest = stages.readStageAttemptRecord(job, stage, 1, "request").orElseThrow();
      ObjectNode historicalInput = (ObjectNode) codec.parseCanonical(ImmutableBytes.copyOf(
          Base64.getDecoder().decode(historicalRequest.path("inputBase64").asText())));
      assertThat(historicalInput.remove("entries")).isNotNull();
      lastLegacyInput = codec.encodeCanonical(historicalInput);
      legacy.writeStageAttemptRecord(job, stage, 1, "request", historicalRequest.put("inputBase64",
          Base64.getEncoder().encodeToString(lastLegacyInput.copyToByteArray())));
      boolean prefix = !stage.equals("READING_selection_2");
      if (prefix) legacyUnstarted.writeStageAttemptRecord(job, stage, 1, "request", historicalRequest);
      if (stage.equals("READING_page-2_1")) {
        historicalInput.put("packetId", "packet:other");
        historicalRequest.put("inputBase64",
            Base64.getEncoder().encodeToString(codec.encodeCanonical(historicalInput).copyToByteArray()));
      }
      mismatchedLegacy.writeStageAttemptRecord(job, stage, 1, "request", historicalRequest);
      for (String phase : List.of("started", "response", "validation", "outcome")) {
        stages.readStageAttemptRecord(job, stage, 1, phase).ifPresent(event -> {
          legacy.writeStageAttemptRecord(job, stage, 1, phase, event);
          if (prefix) legacyUnstarted.writeStageAttemptRecord(job, stage, 1, phase, event);
          mismatchedLegacy.writeStageAttemptRecord(job, stage, 1, phase, event);
        });
      }
    }
    var fromLegacy = ActivityReadingCoordinator.prepareNextSelection(
        view, historical, current, retry, legacy, job, null);
    assertThat(fromLegacy.previousRequest().untrustedInputJson()).isEqualTo(lastLegacyInput);
    assertThat(fromLegacy.recoveredDecisions()).isEqualTo(prepared.recoveredDecisions());
    assertThat(fromLegacy.request()).isEqualTo(prepared.request());
    assertThat(codec.parseCanonical(fromLegacy.request().untrustedInputJson()).has("entries")).isTrue();
    assertThat(fromLegacy.applyAnswer(raw)).isEqualTo(result);
    var fromLegacyUnstarted = ActivityReadingCoordinator.prepareNextSelection(
        view, historical, current, retry, legacyUnstarted, job, null);
    assertThat(fromLegacyUnstarted.previousOutcome()).isEqualTo("NOT_STARTED");
    assertThat(fromLegacyUnstarted.previousRequest()).isEqualTo(fromLegacy.previousRequest());
    assertThat(fromLegacyUnstarted.request()).isEqualTo(prepared.request());
    assertThatThrownBy(() -> ActivityReadingCoordinator.prepareNextSelection(
        view, historical, current, retry, mismatchedLegacy, job, null))
        .hasMessage("ACTIVITY_CONTINUATION_HISTORICAL_REQUEST_MISMATCH");

    ImmutableBytes firstSavedAnswer = ImmutableBytes.copyOf(
        response("[]", "[]", selectedScope, "[\"follow-call\"]", false)
            .getBytes(StandardCharsets.UTF_8));
    var firstSaved = prepared.advance(firstSavedAnswer);
    assertThat(firstSaved.plan().toPrivateRecord().path("finishReading").asBoolean()).isFalse();
    var next = firstSaved.next();
    assertThat(next.request().taskId())
        .isEqualTo("activity-reading:packet:legacy-paged:continuation-selection:3:attempt-1");
    assertThat(next.recoveredDecisions()).isEqualTo(3);
    assertThat(codec.parseCanonical(next.request().untrustedInputJson())
        .at("/scopeState/definedSlices/0/sliceKey").asText()).isEqualTo("follow-call");
    ImmutableBytes finishExistingScope = ImmutableBytes.copyOf(
        response("[]", "[]", "[]", "[\"follow-call\"]", true)
            .getBytes(StandardCharsets.UTF_8));
    var terminal = next.advance(finishExistingScope);
    assertThat(terminal.plan().sliceKeys()).containsExactly("follow-call");
    var finalScope = ActivityReadingCoordinator.prepareContinuationSliceScopeFromSelection(
        terminal.plan(), current, "follow-call");
    assertThat(finalScope.current().readingPackets()).hasSize(1);
    assertThat(finalScope.historical()).isNull();
    assertThatThrownBy(terminal::next).hasMessage("ACTIVITY_CONTINUATION_NO_NEXT_SELECTION");
    assertThatThrownBy(() -> ActivityReadingCoordinator.prepareContinuationSliceScopeFromSelection(
        firstSaved.plan(), current, "follow-call"))
        .hasMessage("ACTIVITY_CONTINUATION_FINAL_SLICE_MISSING");

    var mismatched = new PrivateModelJobResultStore(
        Files.createDirectory(journal.resolve("mismatched")), run, "activity");
    ObjectNode wrong = stages.readStageAttemptRecord(job, "READING_page-1_0", 1, "request")
        .orElseThrow().put("inputBase64", "e30=");
    mismatched.writeStageAttemptRecord(job, "READING_page-1_0", 1, "request", wrong);
    assertThatThrownBy(() -> ActivityReadingCoordinator.prepareNextSelection(
        view, historical, current, retry, mismatched, job, null))
        .hasMessage("ACTIVITY_CONTINUATION_HISTORICAL_REQUEST_MISMATCH");
    assertThatThrownBy(() -> ActivityReadingCoordinator.prepareNextSelection(
        view, historical, current, retry, stages, "c".repeat(64), null))
        .hasMessage("ACTIVITY_CONTINUATION_AUTHENTICATED_PREFIX_MISSING");
  }

  @Test
  void repartitionsOnlyTheConfirmedOversizeScopeAndKeepsExactSibling(@TempDir Path journal) {
    ActivityMaterialView view = directViewWithCall();
    var historical = new ActivityReadingProfile(21_899, 13_000, 3, 3, 8);
    var current = new ActivityReadingProfile(25_000, 13_000, 3, 3, 8);
    var retry = ActivityRetryProfile.defaults();
    var store = new PrivateModelJobResultStore(journal,
        AnalysisRunId.parse("analysis-run:" + "9".repeat(64)), "activity");
    String job = "7".repeat(64);
    String sibling = """
        {"sliceKey":"keep","entryKeys":["E1"],"requiredUnitKeys":["M3"],"sharedContextUnitKeys":[],"scope":"unchanged scope"}
        """;
    String oversized = """
        {"sliceKey":"wide","entryKeys":["E1"],"requiredUnitKeys":["M2","M4"],"sharedContextUnitKeys":[],"scope":"wide scope"}
        """;
    var codec = new CanonicalJsonCodec();
    StructuredModelProvider originalProvider = request -> {
      var navigation = codec.parseCanonical(request.untrustedInputJson()).path("navigation");
      boolean first = navigation.path("currentPage").asInt() == 1;
      String answer = response("[]", first ? "[\"M2\",\"M3\",\"M4\"]" : "[]",
          first ? "[" + sibling + "," + oversized + "]" : "[]", "[\"keep\",\"wide\"]",
          navigation.path("remainingPages").asInt() == 0);
      return new StructuredModelResponse(ImmutableBytes.copyOf(answer.getBytes(StandardCharsets.UTF_8)),
          ActivityReadingCoordinatorTest.IDENTITY);
    };
    ActivityReadingPlan original = new ActivityReadingCoordinator(originalProvider, retry, store, job)
        .coordinate(view, historical);
    ObjectNode originalRecord = original.toPrivateRecord();
    store.writeDecision(job, originalRecord);
    assertThat(stringList(originalRecord.path("currentOpenScopeIssues")))
        .anyMatch(issue -> issue.startsWith("INPUT_CAPACITY_EXCEEDED:wide:"));
    assertThat(originalRecord.at("/slices/0/readingPacket/boundaryCalls").isArray()).isTrue();
    var prepared = ActivityReadingCoordinator.prepareClosedScopeSelection(
        view, historical, current, retry, store, job, null, "wide");
    assertThat(prepared.previousOutcome()).isEqualTo("SUCCESS");
    assertThat(codec.parseCanonical(prepared.request().untrustedInputJson())
        .at("/capacityRepartition/sliceKey").asText()).isEqualTo("wide");
    String parts = """
        {"sliceKey":"part-a","entryKeys":["E1"],"requiredUnitKeys":["M2"],"sharedContextUnitKeys":[],"scope":"bounded part a"},
        {"sliceKey":"part-b","entryKeys":["E1"],"requiredUnitKeys":["M4"],"sharedContextUnitKeys":[],"scope":"bounded part b"}
        """;
    String supersession = """
        [{"sliceKey":"wide","replacementSliceKeys":["part-a","part-b"],"reason":"split original scope"}]
        """;
    String next = "[\"keep\",\"part-a\",\"part-b\"]";
    var raw = ImmutableBytes.copyOf(response("[]", "[]", "[" + parts + "]", next, supersession, true)
        .getBytes(StandardCharsets.UTF_8));
    var successor = ActivityReadingCoordinator.reopenSaved(view, prepared.applyAnswer(raw));
    assertThat(successor.sliceKeys()).containsExactly("keep", "part-a", "part-b");
    assertThat(successor.slices().get(0)).isEqualTo(original.slices().get(0));
    assertThat(store.readActivityReadingPlan(job)).contains(originalRecord);

    assertThatThrownBy(() -> ActivityReadingCoordinator.prepareClosedScopeSelection(
        view, historical, current, retry, store, job, null, "keep"))
        .hasMessage("ACTIVITY_CONTINUATION_CAPACITY_SCOPE_UNPROVEN");
    String editedSibling = sibling.replace("unchanged scope", "edited scope");
    var edited = ImmutableBytes.copyOf(response("[]", "[]", "[" + editedSibling + "," + parts + "]",
        next, supersession, true).getBytes(StandardCharsets.UTF_8));
    assertThatThrownBy(() -> prepared.applyAnswer(edited))
        .hasMessage("ACTIVITY_CONTINUATION_CAPACITY_REPARTITION_INVALID");
    var unanswered = ImmutableBytes.copyOf(response("[]", "[]", "[]", "[\"keep\",\"wide\"]", false)
        .getBytes(StandardCharsets.UTF_8));
    var unresolved = prepared.advance(unanswered);
    assertThat(stringList(unresolved.plan().toPrivateRecord().path("currentOpenScopeIssues")))
        .anyMatch(issue -> issue.startsWith("INPUT_CAPACITY_EXCEEDED:wide:"));
    assertThatThrownBy(unresolved::next).hasMessage("ACTIVITY_CONTINUATION_NO_NEXT_SELECTION");
  }

  @Test
  void reopenRejectsMissingOrTamperedV2FinalScopeState() {
    ActivityMaterialView view = ActivityReadingCoordinatorTest.largeView();
    ActivityReadingProfile profile = new ActivityReadingProfile(25_000, 13_000, 3, 3, 4);
    ActivityReadingPlan original =
        new ActivityReadingCoordinator(new SupersessionProvider()).coordinate(view, profile);
    ObjectNode saved = original.toPrivateRecord();

    assertThat(saved.path("schemaVersion").asText()).isEqualTo("activity-reading-plan-v2");
    assertThat(stringList(saved.path("finalSliceKeys")))
        .containsExactly("scope-method-two", "scope-method-three");
    assertThat(saved.path("supersededSlices"))
        .singleElement()
        .satisfies(
            item -> {
              assertThat(item.path("sliceKey").asText()).isEqualTo("scope-too-broad");
              assertThat(stringList(item.path("replacementSliceKeys")))
                  .containsExactly("scope-method-two", "scope-method-three");
            });
    assertThat(stringList(saved.path("currentOpenScopeIssues"))).isEmpty();

    ActivityReadingPlan reopened =
        new ActivityReadingCoordinator(
                request -> {
                  throw new AssertionError("reopen must not call a Provider");
                })
            .reopen(view, profile, saved);
    assertThat(reopened.sliceKeys()).containsExactly("scope-method-two", "scope-method-three");

    ObjectNode missingFinalKeys = saved.deepCopy();
    missingFinalKeys.remove("finalSliceKeys");
    assertThatThrownBy(
            () ->
                new ActivityReadingCoordinator(
                        request -> {
                          throw new AssertionError("reopen must not call a Provider");
                        })
                    .reopen(view, profile, missingFinalKeys))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");

    ObjectNode tamperedSupersession = saved.deepCopy();
    ((ObjectNode) tamperedSupersession.path("supersededSlices").get(0))
        .put("reason", "tampered after selection");
    assertThatThrownBy(
            () ->
                new ActivityReadingCoordinator(
                        request -> {
                          throw new AssertionError("reopen must not call a Provider");
                        })
                    .reopen(view, profile, tamperedSupersession))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");

    ObjectNode missingCurrentIssues = saved.deepCopy();
    missingCurrentIssues.remove("currentOpenScopeIssues");
    assertThatThrownBy(
            () ->
                new ActivityReadingCoordinator(
                        request -> {
                          throw new AssertionError("reopen must not call a Provider");
                        })
                    .reopen(view, profile, missingCurrentIssues))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");

    ObjectNode selectedUnitNotActuallyRead = saved.deepCopy();
    assertThat(stringList(selectedUnitNotActuallyRead.path("unreadUnitKeys"))).contains("M4");
    assertThat(stringList(selectedUnitNotActuallyRead.path("selectedUnitKeys")))
        .doesNotContain("M4");
    ((ArrayNode) selectedUnitNotActuallyRead.path("selectedUnitKeys")).add("M4");
    ArrayNode unread = (ArrayNode) selectedUnitNotActuallyRead.path("unreadUnitKeys");
    for (int index = 0; index < unread.size(); index++) {
      if ("M4".equals(unread.get(index).asText())) {
        unread.remove(index);
        break;
      }
    }
    int[] providerCalls = {0};
    assertThatThrownBy(
            () ->
                new ActivityReadingCoordinator(
                        request -> {
                          providerCalls[0]++;
                          throw new AssertionError("invalid v2 reopen must not call a Provider");
                        })
                    .reopen(view, profile, selectedUnitNotActuallyRead))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");
    assertThat(providerCalls[0]).isZero();
  }

  @Test
  void reopensDirectV2PlanWithTheExactOriginalWholePacketIncludingCalls() {
    ActivityMaterialView view = directViewWithCall();
    ActivityReadingProfile profile = new ActivityReadingProfile(100_000, 8_000, 3, 3, 4);
    ActivityReadingPlan original =
        new ActivityReadingCoordinator(
                request -> {
                  throw new AssertionError("DIRECT coordination must not call a Provider");
                })
            .coordinate(view, profile);

    ImmutableBytes originalInput = original.readingPackets().get(0).modelInputJson();
    JsonNode originalJson = new CanonicalJsonCodec().parseCanonical(originalInput);
    assertThat(original.sliceKeys()).containsExactly("whole-packet");
    assertThat(fieldValues(originalJson.path("methods"), "ref"))
        .containsExactlyInAnyOrder("M1", "M2", "M3", "M4");
    assertThat(fieldValues(originalJson.path("allowlistedRefs"), "ref"))
        .containsExactlyInAnyOrder("S1", "S2", "S3", "S4");
    assertThat(originalJson.path("calls"))
        .singleElement()
        .satisfies(
            call -> {
              assertThat(call.path("position").isObject()).isTrue();
              assertThat(call.path("navigationPosition").isObject()).isTrue();
              assertThat(call.path("targets").get(0).path("argumentAssociations").isArray())
                  .isTrue();
            });

    ActivityReadingPlan reopened =
        new ActivityReadingCoordinator(
                request -> {
                  throw new AssertionError("DIRECT reopen must not call a Provider");
                })
            .reopen(view, profile, original.toPrivateRecord());
    assertThat(reopened.readingPackets().get(0).modelInputJson()).isEqualTo(originalInput);

    ObjectNode missingMethod = original.toPrivateRecord();
    ArrayNode methods =
        (ArrayNode) missingMethod.path("slices").get(0).path("readingPacket").path("methods");
    removeMethod(methods, "M4");
    int[] providerCalls = {0};
    assertThatThrownBy(
            () ->
                new ActivityReadingCoordinator(
                        request -> {
                          providerCalls[0]++;
                          throw new AssertionError(
                              "tampered DIRECT reopen must not call a Provider");
                        })
                    .reopen(view, profile, missingMethod))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");
    assertThat(providerCalls[0]).isZero();
  }

  @Test
  void reopensV2FinalScopeAfterCurrentExecutionLowersTheSliceCapBelowHistoricalRoundCount() {
    ActivityMaterialView view = ActivityReadingCoordinatorTest.largeView();
    ActivityReadingProfile originalProfile = new ActivityReadingProfile(25_000, 13_000, 3, 3, 3);
    ActivityReadingProfile currentProfile = new ActivityReadingProfile(25_000, 13_000, 3, 3, 2);
    ActivityReadingPlan original =
        new ActivityReadingCoordinator(new ShrinkingScopeProvider())
            .coordinate(view, originalProfile);
    ObjectNode saved = original.toPrivateRecord();

    assertThat(saved.path("schemaVersion").asText()).isEqualTo("activity-reading-plan-v2");
    assertThat(saved.path("decisions").get(0).path("finalSliceKeys")).hasSize(3);
    assertThat(stringList(saved.path("finalSliceKeys"))).containsExactly("scope-final");

    ActivityReadingPlan reopened =
        new ActivityReadingCoordinator(
                request -> {
                  throw new AssertionError("valid final-scope reopen must not call a Provider");
                })
            .reopen(view, currentProfile, saved);

    assertThat(reopened.sliceKeys()).containsExactly("scope-final");
    assertThat(reopened.toPrivateRecord()).isEqualTo(saved);
  }

  @Test
  void reopensACompleteHistoricalPagedV1RecordAndRejectsItsMissingDeclaredPacket() {
    ActivityMaterialView view = historicalPagedView();
    ActivityReadingProfile profile = new ActivityReadingProfile(10_000, 1_000, 3, 3, 4);
    ObjectNode saved = historicalPagedV1Record(view, profile);

    assertThat(saved.path("schemaVersion").asText()).isEqualTo("activity-reading-plan-v1");
    assertThat(saved.has("finalSliceKeys")).isFalse();
    assertThat(saved.path("decisions"))
        .singleElement()
        .satisfies(
            decision ->
                assertThat(fieldNames(decision))
                    .containsExactlyInAnyOrder(
                        "requestedNavigationPages", "requestedUnitKeys", "slices", "unknowns"));
    assertThat(
            fieldValues(saved.path("slices").get(0).path("readingPacket").path("methods"), "ref"))
        .containsExactlyInAnyOrder("M1", "M2", "M3");
    assertThat(stringList(saved.path("selectedUnitKeys"))).containsExactly("M1", "M2", "M3");
    assertThat(saved.path("unitDispositions"))
        .anySatisfy(
            disposition -> {
              assertThat(disposition.path("unitKey").asText()).isEqualTo("method:upstream");
              assertThat(disposition.path("disposition").asText())
                  .isEqualTo("UPSTREAM_UNAVAILABLE");
            });

    ActivityReadingPlan reopened =
        new ActivityReadingCoordinator(
                request -> {
                  throw new AssertionError("historical reopen must not call a Provider");
                })
            .reopen(view, profile, saved);
    assertThat(reopened.toPrivateRecord()).isEqualTo(saved);
    assertThat(reopened.sliceKeys()).containsExactly("legacy-validation");

    ObjectNode mismatchedSavedSlice = saved.deepCopy();
    ((ObjectNode) mismatchedSavedSlice.path("slices").get(0))
        .put("scope", "tampered without changing the raw decision");
    int[] providerCalls = {0};
    assertThatThrownBy(
            () ->
                new ActivityReadingCoordinator(
                        request -> {
                          providerCalls[0]++;
                          throw new AssertionError(
                              "invalid historical reopen must not call a Provider");
                        })
                    .reopen(view, profile, mismatchedSavedSlice))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");
    assertThat(providerCalls[0]).isZero();

    ObjectNode missingDeclaredPacket = saved.deepCopy();
    ((ObjectNode) missingDeclaredPacket.path("slices").get(0)).remove("readingPacket");
    int[] missingPacketProviderCalls = {0};
    assertThatThrownBy(
            () ->
                new ActivityReadingCoordinator(
                        request -> {
                          missingPacketProviderCalls[0]++;
                          throw new AssertionError(
                              "invalid historical reopen must not call a Provider");
                        })
                    .reopen(view, profile, missingDeclaredPacket))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");
    assertThat(missingPacketProviderCalls[0]).isZero();
  }

  @Test
  void reopensHistoricalV1FromItsSavedPacketWithoutCurrentProfileOrProvider() {
    ActivityMaterialView view = historicalPagedView();
    ActivityReadingProfile profile = new ActivityReadingProfile(10_000, 1_000, 3, 3, 4);
    ObjectNode saved = historicalPagedV1Record(view, profile);

    ActivityReadingPlan reopened = ActivityReadingCoordinator.reopenSaved(view, saved);

    assertThat(reopened.toPrivateRecord()).isEqualTo(saved);
    assertThat(reopened.sliceKeys()).containsExactly("legacy-validation");
    assertThat(reopened.readingPackets())
        .singleElement()
        .satisfies(
            packet -> {
              assertThat(packet.packetId()).isEqualTo(view.packet().packetId());
              assertThat(packet.entryIdsByKey()).containsEntry("E1", "entry:legacy");
              assertThat(packet.sourceIdsByRef())
                  .containsEntry("S1", "source:entry")
                  .containsEntry("S2", "source:helper")
                  .containsEntry("S3", "source:target");
              assertThat(packet.modelInputJson())
                  .isEqualTo(
                      new CanonicalJsonCodec()
                          .encodeCanonical(saved.path("slices").get(0).path("readingPacket")));
            });

    ObjectNode missingClaimedPacket = saved.deepCopy();
    ((ObjectNode) missingClaimedPacket.path("slices").get(0)).remove("readingPacket");
    assertThatThrownBy(() -> ActivityReadingCoordinator.reopenSaved(view, missingClaimedPacket))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");

    ObjectNode missingShownNavigationUnit = saved.deepCopy();
    ArrayNode shownUnitKeys =
        (ArrayNode) missingShownNavigationUnit.path("navigationPages").get(0).path("unitKeys");
    assertThat(stringList(shownUnitKeys)).contains("M4");
    for (int index = 0; index < shownUnitKeys.size(); index++) {
      if ("M4".equals(shownUnitKeys.get(index).asText())) {
        shownUnitKeys.remove(index);
        break;
      }
    }
    assertThatThrownBy(
            () -> ActivityReadingCoordinator.reopenSaved(view, missingShownNavigationUnit))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");
  }

  @Test
  void reviewsOnlyTheExactHistoricalDraftAndReopensWithoutEitherCall(@TempDir Path journal) {
    RecoveryFixture fixture = recoveryFixture(journal);
    List<StructuredModelRequest> calls = new ArrayList<>();
    ActivityExplainer explainer =
        fixture.destination(
            request -> {
              calls.add(request);
              return new StructuredModelResponse(fixture.reviewResponse(), fixture.normalRuntime());
            });

    var preparation = explainer.prepareRecoveredDraftReview(
        fixture.packet(), fixture.profile(), fixture.draft());
    assertThat(calls).isEmpty();
    ActivityExplanationResult result =
        explainer.reviewRecoveredDraft(fixture.packet(), fixture.profile(), fixture.draft());
    assertThat(calls).singleElement().satisfies(
        request -> {
          assertThat(request.taskKind()).isEqualTo("ACTIVITY_REVIEW");
          assertThat(request.untrustedInputJson()).isEqualTo(fixture.originalReview().untrustedInputJson());
          assertThat(request.outputJsonSchema()).isEqualTo(fixture.originalReview().outputJsonSchema());
        });
    assertThat(result.reviewedActivities()).singleElement().satisfies(
        activity -> assertThat(activity.sliceKey()).isEqualTo("whole-packet"));

    PrivateModelJobResultStore results =
        new PrivateModelJobResultStore(journal, fixture.currentRun(), "activity");
    String jobKey = preparation.jobKey();
    assertThat(results.readStageAttemptRecord(jobKey, "DRAFT", 1, "request")).isEmpty();
    assertThat(results.readStageSuccess(jobKey, "DRAFT")).isEmpty();
    assertThat(results.readStageSuccess(jobKey, "REVIEW")).isPresent();
    ObjectNode saved = results.readReviewedResult(jobKey).orElseThrow();
    assertThat(saved.at("/stageSuccesses/DRAFT").isMissingNode()).isTrue();
    assertThat(saved.at("/recoveredDraftOrigin/historicalRuntimeIdentity/upstreamProvider").asText())
        .isEqualTo("scripted");
    assertThat(saved.at("/runtimeIdentity/upstreamProvider").asText()).isEqualTo("scripted-normal");

    ActivityExplainer reader = fixture.destination(request -> {
      throw new AssertionError("opening the saved REVIEW must not dispatch");
    });
    assertThat(reader.reopenRecoveredReview(fixture.packet(), fixture.profile(), fixture.draft()))
        .isEqualTo(result);
    assertThat(reader.reviewRecoveredDraft(fixture.packet(), fixture.profile(), fixture.draft()))
        .isEqualTo(result);
    assertThat(fixture.historical().readStageAttemptRecord(
        fixture.draft().savedDraftRequest().path("jobKey").asText(), "DRAFT", 1, "request"))
        .contains(fixture.draft().savedDraftRequest());
  }

  @Test
  void rejectsSourceDriftAndNeverRedispatchesAnUnresolvedReview(@TempDir Path journal) {
    RecoveryFixture fixture = recoveryFixture(journal);
    List<StructuredModelRequest> calls = new ArrayList<>();
    ActivityExplainer explainer =
        fixture.destination(request -> {
          calls.add(request);
          throw new StructuredModelProviderFailure("OUTCOME_UNKNOWN", true, false);
        });
    ObjectNode swapped = fixture.draft().savedDraftRequest();
    ((ObjectNode) swapped.at("/input/interpretationScope")).put("scope", "other scope");
    ActivityExplainer.RecoveredDraft wrongScope = new ActivityExplainer.RecoveredDraft(
        fixture.draft().savedReadingPlan(), swapped, fixture.draft().rawDraft(),
        fixture.draft().runtimeIdentity(), fixture.draft().origin());
    assertThatThrownBy(
        () -> explainer.reviewRecoveredDraft(fixture.packet(), fixture.profile(), wrongScope))
        .hasMessage("ACTIVITY_RECOVERED_DRAFT_SLICE_INVALID");
    assertThat(calls).isEmpty();

    assertThatThrownBy(
        () -> explainer.reviewRecoveredDraft(fixture.packet(), fixture.profile(), fixture.draft()))
        .isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
        () -> explainer.reviewRecoveredDraft(fixture.packet(), fixture.profile(), fixture.draft()))
        .hasMessage("ACTIVITY_STAGE_PRIOR_ATTEMPT_NOT_REUSABLE");
    assertThat(calls).singleElement().extracting(StructuredModelRequest::taskKind)
        .isEqualTo("ACTIVITY_REVIEW");
  }

  @Test
  void reviewsASameRuntimeSettledFailureWithOnlyCompactInstructions(@TempDir Path journal) {
    RecoveryFixture fixture = recoveryFixture(journal);
    ActivityExplanationProfile old = fixture.profile();
    var compact = new ActivityExplanationProfile(old.maxModelInputBytes(), old.maxModelOutputBytes(),
        old.maxActivitiesPerMaterial(), old.maxValuesPerField(), old.maxTextCharsPerValue(), true);
    var original = fixture.originalReview();
    var origin = fixture.draft().origin();
    var proof = origin.putObject("settledReviewFailure");
    proof.put("reviewInputSha256", recoveryTestSha256(original.untrustedInputJson().copyToByteArray()));
    proof.put("reviewSchemaSha256", recoveryTestSha256(original.outputJsonSchema().copyToByteArray()));
    proof.put("reviewPromptSha256", recoveryTestSha256(original.systemInstructions().getBytes(StandardCharsets.UTF_8)));
    var retry = new ActivityExplainer.RecoveredDraft(fixture.draft().savedReadingPlan(),
        fixture.draft().savedDraftRequest(), fixture.draft().rawDraft(), fixture.draft().runtimeIdentity(), origin);
    var runtime = fixture.draft().runtimeIdentity();
    var config = new ActivityJobExecutionConfiguration(1, "test", "old", journal, fixture.currentRun(), runtime);
    var calls = new ArrayList<StructuredModelRequest>();
    var executor = ActivityExplainer.forExecution(request -> {
      calls.add(request);
      return new StructuredModelResponse(fixture.reviewResponse(), runtime);
    }, config);

    assertThatThrownBy(() -> executor.prepareRecoveredDraftReview(fixture.packet(), compact, fixture.draft()))
        .hasMessage("ACTIVITY_RECOVERED_REVIEW_RUNTIME_INVALID");
    assertThatThrownBy(() -> executor.prepareRecoveredDraftReview(fixture.packet(), old, retry))
        .hasMessage("ACTIVITY_RECOVERED_REVIEW_RUNTIME_INVALID");
    var drift = retry.origin();
    ((ObjectNode) drift.path("settledReviewFailure")).put("reviewInputSha256", "0".repeat(64));
    var wrongProof = new ActivityExplainer.RecoveredDraft(retry.savedReadingPlan(), retry.savedDraftRequest(),
        retry.rawDraft(), runtime, drift);
    assertThatThrownBy(() -> executor.prepareRecoveredDraftReview(fixture.packet(), compact, wrongProof))
        .hasMessage("ACTIVITY_SETTLED_REVIEW_RETRY_REQUEST_MISMATCH");
    var prepared = executor.prepareRecoveredDraftReview(fixture.packet(), compact, retry);
    assertThat(calls).isEmpty();

    var written = executor.reviewRecoveredDraft(fixture.packet(), compact, retry);
    assertThat(calls).singleElement().satisfies(request -> {
      assertThat(request.taskKind()).isEqualTo("ACTIVITY_REVIEW");
      assertThat(request.untrustedInputJson()).isEqualTo(original.untrustedInputJson());
      assertThat(request.outputJsonSchema()).isEqualTo(original.outputJsonSchema());
      assertThat(request.maxOutputBytes()).isEqualTo(original.maxOutputBytes());
      assertThat(request.systemInstructions()).isEqualTo(ActivityPromptCatalog.instructionsFor("ACTIVITY_REVIEW", true))
          .startsWith(original.systemInstructions() + "\n\n");
    });
    var destination = new PrivateModelJobResultStore(journal, fixture.currentRun(), "activity");
    assertThat(destination.readStageAttemptRecord(prepared.jobKey(), "DRAFT", 1, "request")).isEmpty();
    var reader = ActivityExplainer.forExecution(request -> {
      throw new AssertionError("reopen must read the saved REVIEW");
    }, config);
    assertThat(reader.reopenRecoveredReview(fixture.packet(), compact, retry)).isEqualTo(written);
  }

  private static String recoveryTestSha256(byte[] input) {
    try {
      return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(input));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError("Java must support SHA-256", impossible);
    }
  }

  @Test
  void rederivesSettledPairForCumulativeUseWithoutPublishingASlice(@TempDir Path journal) throws Exception {
    RecoveryFixture fixture = recoveryFixture(journal);
    String jobKey = fixture.draft().savedDraftRequest().path("jobKey").asText();
    AnalysisRunId owner = AnalysisRunId.parse(fixture.draft().origin().path("runId").asText());
    ObjectNode reviewRequest = fixture.historical()
        .readStageAttemptRecord(jobKey, "REVIEW", 1, "request").orElseThrow();
    ObjectNode origin = JsonNodeFactory.instance.objectNode().put("originalRun", owner.value());
    var capture = new ActivityExplainer.CapturedReview(
        reviewRequest, fixture.reviewResponse(), fixture.draft().runtimeIdentity(), origin);
    var explainer = fixture.destination(request -> {
      throw new AssertionError("certifying a settled historical pair must not dispatch");
    });
    var resolver = new ActivityHistoricalReuseResolver(journal);
    var stored = fixture.historical().readReviewedResult(jobKey).orElseThrow();
    var nativeDraftResponse = fixture.historical().readStageAttemptRecord(jobKey, "DRAFT", 1, "response");
    var nativeReviewResponse = fixture.historical().readStageAttemptRecord(jobKey, "REVIEW", 1, "response");

    var derived = explainer.rederiveCapturedReview(fixture.packet(), fixture.profile(), fixture.draft(), capture);
    assertThat(derived.checkpoint()).isNull();
    assertThat(derived.reviewedActivities()).singleElement().satisfies(activity -> {
      assertThat(activity.name()).isEqualTo("Validate entry");
      assertThat(activity.sourceRefs()).isNotEmpty();
    });
    assertThat(resolver.certifySettledSlice(fixture.packet(), owner, jobKey, fixture.draft(), capture, derived))
        .isNotNull();

    var changedRequest = reviewRequest.deepCopy();
    ((ObjectNode) changedRequest.path("input").path("interpretationScope")).put("scope", "different scope");
    var mismatchedScope = new ActivityExplainer.CapturedReview(
        changedRequest, fixture.reviewResponse(), fixture.draft().runtimeIdentity(), origin);
    assertThatThrownBy(() -> explainer.rederiveCapturedReview(
        fixture.packet(), fixture.profile(), fixture.draft(), mismatchedScope))
        .hasMessage("ACTIVITY_CAPTURED_REVIEW_REQUEST_INVALID");

    var codec = new CanonicalJsonCodec();
    var reformattedDraft = ImmutableBytes.copyOf((codec.parseStrictJson(fixture.draft().rawDraft()).toPrettyString() + "\n")
        .getBytes(StandardCharsets.UTF_8));
    var reformattedReview = ImmutableBytes.copyOf((codec.parseStrictJson(fixture.reviewResponse()).toPrettyString() + "\n")
        .getBytes(StandardCharsets.UTF_8));
    assertThat(reformattedDraft).isNotEqualTo(fixture.draft().rawDraft());
    assertThat(reformattedReview).isNotEqualTo(fixture.reviewResponse());
    var capturedDraft = new ActivityExplainer.RecoveredDraft(fixture.draft().savedReadingPlan(),
        fixture.draft().savedDraftRequest(), reformattedDraft, fixture.draft().runtimeIdentity(), fixture.draft().origin());
    var capturedReview = new ActivityExplainer.CapturedReview(reviewRequest, reformattedReview,
        fixture.draft().runtimeIdentity(), origin);
    var formattedResult = explainer.rederiveCapturedReview(fixture.packet(), fixture.profile(), capturedDraft, capturedReview);
    assertThat(formattedResult).isEqualTo(derived);
    assertThat(resolver.certifySettledSlice(fixture.packet(), owner, jobKey, capturedDraft, capturedReview, formattedResult))
        .isNotNull();

    var changedDraft = (ObjectNode) codec.parseStrictJson(reformattedDraft);
    ((ObjectNode) changedDraft.path("activities").get(0)).put("name", "Different value");
    var changedValue = new ActivityExplainer.RecoveredDraft(fixture.draft().savedReadingPlan(),
        fixture.draft().savedDraftRequest(), codec.encodeCanonical(changedDraft),
        fixture.draft().runtimeIdentity(), fixture.draft().origin());
    assertThatThrownBy(() -> resolver.certifySettledSlice(
        fixture.packet(), owner, jobKey, changedValue, capturedReview, derived))
        .hasMessage("ACTIVITY_HISTORICAL_REUSE_PROVENANCE_INVALID");
    var wrongSchema = reviewRequest.deepCopy();
    wrongSchema.putObject("outputSchema").put("type", "integer");
    var changedSchema = new ActivityExplainer.CapturedReview(wrongSchema, reformattedReview,
        fixture.draft().runtimeIdentity(), origin);
    assertThatThrownBy(() -> resolver.certifySettledSlice(
        fixture.packet(), owner, jobKey, capturedDraft, changedSchema, derived))
        .hasMessage("ACTIVITY_HISTORICAL_REUSE_PROVENANCE_INVALID");
    var invalidJson = new ActivityExplainer.CapturedReview(reviewRequest,
        ImmutableBytes.copyOf((new String(reformattedReview.copyToByteArray(), StandardCharsets.UTF_8) + "{}")
            .getBytes(StandardCharsets.UTF_8)), fixture.draft().runtimeIdentity(), origin);
    assertThatThrownBy(() -> resolver.certifySettledSlice(
        fixture.packet(), owner, jobKey, capturedDraft, invalidJson, derived))
        .hasMessage("ACTIVITY_HISTORICAL_REUSE_PROVENANCE_INVALID");
    var tampered = new ActivityExplanationResult(List.of(), derived.coverage(),
        derived.unexplainedActivityEntries(), derived.packetCompletion().orElseThrow(), null);
    assertThatThrownBy(() -> resolver.certifySettledSlice(
        fixture.packet(), owner, jobKey, fixture.draft(), capture, tampered))
        .hasMessage("ACTIVITY_HISTORICAL_REUSE_PROVENANCE_INVALID");

    assertThat(fixture.historical().readReviewedResult(jobKey)).contains(stored);
    assertThat(fixture.historical().readStageAttemptRecord(jobKey, "DRAFT", 1, "response"))
        .isEqualTo(nativeDraftResponse);
    assertThat(fixture.historical().readStageAttemptRecord(jobKey, "REVIEW", 1, "response"))
        .isEqualTo(nativeReviewResponse);
    assertThat(new PrivateModelJobResultStore(journal, fixture.currentRun(), "activity").listReviewedResults())
        .isEmpty();
  }

  @Test
  void recoversCapturedReviewWithoutNewStageOrProvider(@TempDir Path journal) throws Exception {
    RecoveryFixture fixture = recoveryFixture(journal);
    String originalJob = fixture.draft().savedDraftRequest().path("jobKey").asText();
    ObjectNode originalRequest = fixture.historical()
        .readStageAttemptRecord(originalJob, "REVIEW", 1, "request").orElseThrow();
    String sourceRun = fixture.draft().origin().path("runId").asText().substring("analysis-run:".length());
    Path oldReview = journal.resolve("model-jobs").resolve(sourceRun).resolve("activity")
        .resolve(originalJob).resolve("REVIEW");
    Files.delete(oldReview.resolve("success.json"));
    ObjectNode origin = JsonNodeFactory.instance.objectNode()
        .put("capture", "original child").put("parentTerminalObserved", false);
    var capture = new ActivityExplainer.CapturedReview(
        originalRequest, fixture.reviewResponse(), fixture.draft().runtimeIdentity(), origin);
    ActivityExplainer writer = fixture.destination(request -> {
      throw new AssertionError("recovering a captured REVIEW must not dispatch");
    });

    var preparation = writer.prepareCapturedReview(fixture.packet(), fixture.profile(), fixture.draft(), capture);
    assertThat(preparation.reviewRuntime()).isEqualTo(fixture.draft().runtimeIdentity());
    var result = writer.recoverCapturedReview(fixture.packet(), fixture.profile(), fixture.draft(), capture);
    assertThat(result.reviewedActivities()).singleElement().satisfies(activity -> {
      assertThat(activity.sliceKey()).isEqualTo("whole-packet");
      assertThat(activity.sourceRefs()).isNotEmpty();
    });
    PrivateModelJobResultStore destination =
        new PrivateModelJobResultStore(journal, fixture.currentRun(), "activity");
    String key = preparation.jobKey();
    assertThat(destination.readStageSuccess(key, "DRAFT")).isEmpty();
    assertThat(destination.readStageSuccess(key, "REVIEW")).isEmpty();
    assertThat(destination.readStageAttemptRecord(key, "REVIEW", 1, "request")).isEmpty();
    ObjectNode saved = destination.readReviewedResult(key).orElseThrow();
    assertThat(saved.path("schemaVersion").asText()).isEqualTo("activity-captured-review-recovered-result");
    assertThat(saved.has("stageSuccesses")).isFalse();
    assertThat(saved.at("/recoveryIntent/captureOrigin/parentTerminalObserved").asBoolean(true)).isFalse();
    assertThat(fixture.historical().readStageAttemptRecord(originalJob, "REVIEW", 1, "request"))
        .contains(originalRequest);
    assertThat(fixture.historical().readStageSuccess(originalJob, "REVIEW")).isEmpty();

    ActivityExplainer reader = fixture.destination(request -> {
      throw new AssertionError("reopening the captured REVIEW must not dispatch");
    });
    assertThat(reader.reopenCapturedReview(fixture.packet(), fixture.profile(), fixture.draft(), capture))
        .isEqualTo(result);
    assertThat(reader.recoverCapturedReview(fixture.packet(), fixture.profile(), fixture.draft(), capture))
        .isEqualTo(result);
    ObjectNode wrongRequest = originalRequest.deepCopy();
    ((ObjectNode) wrongRequest.path("input")).putObject("actualDraft");
    var wrong = new ActivityExplainer.CapturedReview(
        wrongRequest, fixture.reviewResponse(), fixture.draft().runtimeIdentity(), origin);
    assertThatThrownBy(() -> reader.recoverCapturedReview(fixture.packet(), fixture.profile(), fixture.draft(), wrong))
        .hasMessage("ACTIVITY_CAPTURED_REVIEW_REQUEST_INVALID");
    var changedOrigin = new ActivityExplainer.CapturedReview(
        originalRequest, fixture.reviewResponse(), fixture.draft().runtimeIdentity(),
        origin.deepCopy().put("capture", "other child"));
    assertThatThrownBy(() -> reader.reopenCapturedReview(
            fixture.packet(), fixture.profile(), fixture.draft(), changedOrigin))
        .hasMessage("ACTIVITY_CAPTURED_REVIEW_INVALID");
  }

  @Test
  void preparesOnlyOneExactCurrentSliceWithoutStartingEitherStage(@TempDir Path journal) {
    RecoveryFixture fixture = recoveryFixture(journal);
    ActivityReadingPlan plan = ActivityReadingCoordinator.reopenSaved(
        new ActivityMaterialProjector().project(fixture.packet(), fixture.profile()),
        fixture.draft().savedReadingPlan());
    ActivityExplainer reader = fixture.destination(ignored -> {
      throw new AssertionError("preparation must not dispatch");
    });
    var preparation = reader.prepareContinuationSlice(plan, fixture.profile());
    StructuredModelRequest request = preparation.draftRequest();
    String jobKey = preparation.jobKey();
    int reviewUpper = preparation.reviewInputUpperBound();
    assertThat(request.taskKind()).isEqualTo("ACTIVITY_DRAFT");
    assertThat(request.taskId()).isEqualTo("activity:" + jobKey + ":activity_draft:attempt-1");
    assertThat(request.untrustedInputJson()).isEqualTo(new CanonicalJsonCodec().encodeCanonical(
        fixture.draft().savedDraftRequest().path("input")));
    assertThat(request.outputJsonSchema()).isEqualTo(new CanonicalJsonCodec().encodeCanonical(
        fixture.draft().savedDraftRequest().path("outputSchema")));
    assertThat(reviewUpper).isGreaterThanOrEqualTo(fixture.originalReview().untrustedInputJson().size());
    assertThat(new PrivateModelJobResultStore(journal, fixture.currentRun(), "activity")
        .readStageAttemptRecord(jobKey, "DRAFT", 1, "request")).isEmpty();
    ActivityExplanationProfile narrow = new ActivityExplanationProfile(
        reviewUpper - 1, fixture.profile().maxModelOutputBytes(),
        fixture.profile().maxActivitiesPerMaterial(), fixture.profile().maxValuesPerField(),
        fixture.profile().maxTextCharsPerValue(), fixture.profile().compactReviewJson());
    assertThatThrownBy(() -> reader.prepareContinuationSlice(plan, narrow))
        .hasMessage("ACTIVITY_REVIEW_INPUT_BUDGET");
  }

  @Test
  void continuationScopeRebuildsTheOriginalDraftIdentityAfterChangingProfileAndProvider(
      @TempDir Path journal) {
    RecoveryFixture fixture = recoveryFixture(journal);
    ActivityExplanationProfile originalProfile = fixture.profile();
    var view = new ActivityMaterialProjector().project(fixture.packet(), originalProfile);
    var historicalReading = new ActivityReadingProfile(128_000, 16_000, 3, 3, 4);
    var currentReading = new ActivityReadingProfile(160_000, 16_000, 3, 3, 4);
    var saved = fixture.draft().savedReadingPlan();
    String sliceKey = saved.path("finalSliceKeys").get(0).asText();
    var scoped = ActivityReadingCoordinator.prepareContinuationSliceScope(
        view, historicalReading, currentReading, saved, sliceKey);
    assertThat(scoped.historical()).isNotNull();
    assertThat(scoped.current().slices()).isEqualTo(scoped.historical().slices());
    var fromSuccessor = ActivityReadingCoordinator.prepareContinuationSliceScopeFromSelection(
        scoped.current(), currentReading, sliceKey, historicalReading, saved);
    assertThat(fromSuccessor.historical().readingPackets()).isEqualTo(scoped.historical().readingPackets());

    StructuredModelProvider denied = request -> {
      throw new AssertionError("both historical and current request preparation must be read only");
    };
    var originalExecutor = ActivityExplainer.forExecution(
        denied, new ActivityJobExecutionConfiguration(
            1, "test", "old", journal, AnalysisRunId.parse(fixture.draft().origin().path("runId").asText()),
            fixture.draft().runtimeIdentity()));
    var history = originalExecutor.historicalContinuationDrafts(scoped.historical(), originalProfile);
    ObjectNode savedDraft = fixture.draft().savedDraftRequest();
    assertThat(history.jobKey()).isEqualTo(savedDraft.path("jobKey").asText());
    assertThat(history.requests()).isNotEmpty();
    var codec = new CanonicalJsonCodec();
    StructuredModelRequest originalDraft = history.requests().get(0);
    assertThat(originalDraft.taskId()).isEqualTo(savedDraft.path("taskId").asText());
    assertThat(originalDraft.untrustedInputJson())
        .isEqualTo(codec.encodeCanonical(savedDraft.path("input")));
    assertThat(originalDraft.outputJsonSchema())
        .isEqualTo(codec.encodeCanonical(savedDraft.path("outputSchema")));
    assertThat(fixture.historical().readStageSuccess(history.jobKey(), "DRAFT")).isPresent();

    var currentProfile = new ActivityExplanationProfile(
        160_000, originalProfile.maxModelOutputBytes(), originalProfile.maxActivitiesPerMaterial(),
        originalProfile.maxValuesPerField(), originalProfile.maxTextCharsPerValue(),
        originalProfile.compactReviewJson());
    var current = fixture.destination(denied).prepareContinuationSlice(scoped.current(), currentProfile);
    assertThat(current.jobKey()).isNotEqualTo(history.jobKey());
    assertThat(current.draftRequest().untrustedInputJson()).isEqualTo(originalDraft.untrustedInputJson());
    assertThat(fixture.historical().readStageSuccess(current.jobKey(), "DRAFT")).isEmpty();
  }

  private static RecoveryFixture recoveryFixture(Path journal) {
    ActivityMaterialView view = historicalPagedView();
    ActivityExplanationProfile profile = new ActivityExplanationProfile(128_000, 16_000, 3, 3, 100);
    ActivityReadingPlan selected = new ActivityReadingCoordinator(request -> {
      throw new AssertionError("the fixture already fits as a single complete reading scope");
    }).coordinate(view, new ActivityReadingProfile(128_000, 16_000, 3, 3, 4));
    ObjectNode plan = selected.toPrivateRecord();
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    ObjectNode response = JsonNodeFactory.instance.objectNode();
    ObjectNode activity = response.putArray("activities").addObject();
    activity.put("activityLocalId", "a1");
    activity.putArray("entryKeys").add("E1");
    activity.put("name", "Validate entry");
    activity.put("businessPurpose", "Verify supplied value");
    activity.put("certainty", "DIRECT_CODE_BEHAVIOR");
    for (String field : List.of(
        "participants", "businessObjects", "triggerOrInput", "conditions", "businessRules",
        "formulasOrMetrics", "terms", "questions", "scopeLimitations")) {
      activity.putArray(field);
    }
    activity.putArray("activitySteps").add("Require value");
    activity.putArray("codeDefinedResults").add("Validate input");
    activity.putArray("sourceRefs").add("S1");
    ImmutableBytes raw = codec.encodeCanonical(response);
    response.putArray("unexplainedEntries");
    ImmutableBytes review = codec.encodeCanonical(response);
    List<StructuredModelRequest> original = new ArrayList<>();
    ModelRuntimeIdentityV1 historicalRuntime = ActivityStageAttemptStoreTest.IDENTITY;
    AnalysisRunId sourceRun = AnalysisRunId.parse("analysis-run:" + "1".repeat(64));
    ActivityExplainer.forExecution(
        request -> {
          original.add(request);
          return new StructuredModelResponse(
              request.taskKind().equals("ACTIVITY_DRAFT") ? raw : review, historicalRuntime);
        },
        new ActivityJobExecutionConfiguration(
            1, "test", "old", journal, sourceRun, historicalRuntime))
        .explain(selected, profile);
    PrivateModelJobResultStore historical =
        new PrivateModelJobResultStore(journal, sourceRun, "activity");
    String job = original.get(0).taskId().split(":")[1];
    ObjectNode request = historical.readStageAttemptRecord(job, "DRAFT", 1, "request").orElseThrow();
    ActivityExplainer.RecoveredDraft draft = new ActivityExplainer.RecoveredDraft(
        plan, request, raw, historicalRuntime,
        JsonNodeFactory.instance.objectNode().put("runId", sourceRun.value()).put("capture", "fixture"));
    return new RecoveryFixture(
        journal, view.packet(), profile, draft, historical, original.get(1), review,
        new ModelRuntimeIdentityV1("scripted-normal", "retry-fixture", "xhigh", "read-only"),
        AnalysisRunId.parse("analysis-run:" + "2".repeat(64)));
  }

  private record RecoveryFixture(
      Path journal,
      CodeReadingMaterialSet.Packet packet,
      ActivityExplanationProfile profile,
      ActivityExplainer.RecoveredDraft draft,
      PrivateModelJobResultStore historical,
      StructuredModelRequest originalReview,
      ImmutableBytes reviewResponse,
      ModelRuntimeIdentityV1 normalRuntime,
      AnalysisRunId currentRun) {
    ActivityExplainer destination(StructuredModelProvider provider) {
      return ActivityExplainer.forExecution(
          provider, new ActivityJobExecutionConfiguration(
              1, "test", "normal", journal, currentRun, normalRuntime));
    }
  }

  @Test
  void preservesAndValidatesFullCallFieldsInHistoricalV1SavedPacket() {
    ActivityMaterialView view = historicalPagedView();
    ActivityReadingProfile profile = new ActivityReadingProfile(10_000, 1_000, 3, 3, 4);
    ObjectNode saved = historicalPagedV1Record(view, profile, false);
    JsonNode savedPacket = saved.path("slices").get(0).path("readingPacket");
    JsonNode savedCall = savedPacket.path("calls").get(0);
    assertThat(savedCall.path("position").isObject()).isTrue();
    assertThat(savedCall.path("navigationPosition").isObject()).isTrue();
    assertThat(savedCall.path("actualArguments").isArray()).isTrue();
    assertThat(savedCall.path("targets").get(0).path("argumentAssociations").isArray()).isTrue();

    ActivityReadingPlan reopened = ActivityReadingCoordinator.reopenSaved(view, saved);

    assertThat(reopened.toPrivateRecord()).isEqualTo(saved);
    assertThat(reopened.readingPackets())
        .singleElement()
        .satisfies(
            packet ->
                assertThat(packet.modelInputJson())
                    .isEqualTo(new CanonicalJsonCodec().encodeCanonical(savedPacket)));

    ObjectNode tampered = saved.deepCopy();
    ObjectNode call =
        (ObjectNode) tampered.path("slices").get(0).path("readingPacket").path("calls").get(0);
    ((ObjectNode) call.path("navigationPosition"))
        .put("offsetUtf16", call.path("navigationPosition").path("offsetUtf16").asInt() + 1);
    assertThatThrownBy(() -> ActivityReadingCoordinator.reopenSaved(view, tampered))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");
  }

  @Test
  void reopensHistoricalV2FinalScopeFromSavedRecordWithoutCurrentProfileOrProvider() {
    ActivityMaterialView view = ActivityReadingCoordinatorTest.largeView();
    ActivityReadingProfile savedProfile = new ActivityReadingProfile(25_000, 13_000, 3, 3, 3);
    ActivityReadingPlan original =
        new ActivityReadingCoordinator(new ShrinkingScopeProvider()).coordinate(view, savedProfile);
    ObjectNode saved = original.toPrivateRecord();

    assertThat(saved.path("schemaVersion").asText()).isEqualTo("activity-reading-plan-v2");
    assertThat(stringList(saved.path("finalSliceKeys"))).containsExactly("scope-final");
    assertThat(stringList(saved.path("currentOpenScopeIssues"))).isEmpty();

    ActivityReadingPlan reopened = ActivityReadingCoordinator.reopenSaved(view, saved);

    assertThat(reopened.toPrivateRecord()).isEqualTo(saved);
    assertThat(reopened.sliceKeys()).containsExactly("scope-final");
    assertThat(reopened.readingPackets())
        .extracting(packet -> packet.modelInputJson())
        .containsExactlyElementsOf(
            original.readingPackets().stream().map(packet -> packet.modelInputJson()).toList());
  }

  @Test
  void rejectsClearedIssuesForV2RecordWhoseSavedDecisionNeverFinished() {
    ActivityMaterialView view = historicalPagedView();
    ActivityReadingProfile profile = new ActivityReadingProfile(10_000, 1_000, 1, 1, 4);
    ActivityReadingPlan incompletePlan =
        new ActivityReadingCoordinator(new NotFinishedScopeProvider()).coordinate(view, profile);
    ObjectNode saved = incompletePlan.toPrivateRecord();

    assertThat(saved.path("schemaVersion").asText()).isEqualTo("activity-reading-plan-v2");
    assertThat(saved.path("finishReading").asBoolean()).isFalse();
    assertThat(stringList(saved.path("currentOpenScopeIssues"))).contains("READING_NOT_FINISHED");
    assertThat(saved.path("requiredScopeIncomplete").asBoolean()).isTrue();
    assertThat(saved.path("slices")).isNotEmpty();

    saved.putArray("currentOpenScopeIssues");
    saved.put("requiredScopeIncomplete", false);

    assertThatThrownBy(() -> ActivityReadingCoordinator.reopenSaved(view, saved))
        .hasMessage("ACTIVITY_READING_PLAN_REUSE_INVALID");
  }

  private void assertFullSelectedPacket(Object packet) {
    try {
      Object bytes = packet.getClass().getMethod("modelInputJson").invoke(packet);
      assertThat(bytes).isInstanceOf(ImmutableBytes.class);
      JsonNode modelInput = new CanonicalJsonCodec().parseCanonical((ImmutableBytes) bytes);
      assertThat(scalarText(modelInput))
          .contains(
              ActivityReadingCoordinatorTest.ENTRY_BODY,
              ActivityReadingCoordinatorTest.UNIT_THREE_BODY)
          .doesNotContain(
              ActivityReadingCoordinatorTest.UNIT_TWO_BODY,
              ActivityReadingCoordinatorTest.UNIT_FOUR_BODY);
    } catch (ReflectiveOperationException missing) {
      throw new AssertionError(
          "reading packet must expose its immutable actual model input", missing);
    }
  }

  private static JsonNode privateRecord(Object plan) {
    try {
      Object record = plan.getClass().getMethod("toPrivateRecord").invoke(plan);
      assertThat(record).isInstanceOf(JsonNode.class);
      return (JsonNode) record;
    } catch (ReflectiveOperationException missing) {
      throw new AssertionError("missing persisted activity-reading-plan-v2 record", missing);
    }
  }

  private static List<Object> objectList(Object value, String accessor) {
    try {
      Object result = value.getClass().getMethod(accessor).invoke(value);
      assertThat(result).isInstanceOf(List.class);
      @SuppressWarnings("unchecked")
      List<Object> items = (List<Object>) result;
      return items;
    } catch (ReflectiveOperationException missing) {
      throw new AssertionError("missing Activity reading plan accessor: " + accessor, missing);
    }
  }

  private static List<String> scalarText(JsonNode value) {
    List<String> values = new ArrayList<>();
    collectText(value, values);
    return values;
  }

  private static List<String> stringList(JsonNode value) {
    List<String> values = new ArrayList<>();
    value.forEach(item -> values.add(item.asText()));
    return values;
  }

  private static List<String> fieldValues(JsonNode values, String field) {
    List<String> result = new ArrayList<>();
    values.forEach(value -> result.add(value.path(field).asText()));
    return result;
  }

  private static List<String> fieldNames(JsonNode value) {
    List<String> result = new ArrayList<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static void removeMethod(ArrayNode methods, String methodRef) {
    for (int index = 0; index < methods.size(); index++) {
      if (methodRef.equals(methods.get(index).path("ref").asText())) {
        methods.remove(index);
        return;
      }
    }
    throw new AssertionError("test fixture lacks method " + methodRef);
  }

  private static ActivityMaterialView directViewWithCall() {
    ActivityMaterialView base = ActivityReadingCoordinatorTest.largeView();
    String expression = "validator.validate(value)";
    EntryCodeContext.CallSite call =
        new EntryCodeContext.CallSite(
            "call:entry-validation",
            "method:entry",
            "METHOD",
            new SourceRange(5, expression.length(), 1, 1),
            new SourceRange(12, 8, 1, 1),
            expression,
            "validator",
            List.of(new EntryCodeContext.ActualArgument(0, "value")),
            List.of(),
            false,
            List.of(
                new EntryCodeContext.CallTarget(
                    "method:two",
                    List.of("DECLARATION"),
                    "validation target",
                    List.of("CALL_HIERARCHY"),
                    "BODY_INCLUDED",
                    null,
                    List.of(
                        new EntryCodeContext.ArgumentAssociation(List.of(0), null, "UNKNOWN")))),
            "LOCATED",
            null);
    CodeReadingMaterialSet.Packet packet =
        new CodeReadingMaterialSet.Packet(
            base.packet().packetId(),
            base.packet().entries(),
            base.packet().methods(),
            List.of(new CodeReadingMaterialSet.EntryCall("entry:large", call)),
            base.packet().persistence(),
            base.packet().sourceReferences(),
            base.packet().unselectedUnits(),
            base.packet().limitations(),
            base.packet().selfContainedUtf8Bytes());
    return new ActivityMaterialProjector().project(packet, base.profile());
  }

  private static ActivityMaterialView historicalPagedView() {
    String entryBody = "void entry() { helper(value); }";
    String helperBody = "void helper() { target(value); }";
    String targetBody = "void target() { require(value); }";
    String unreadBody = "void audit() {" + " audit".repeat(5_000) + ";}";
    EntrySeed entry =
        new EntrySeed(
            "entry:legacy",
            "method:entry",
            new SourceRange(0, entryBody.length(), 1, 1),
            "/legacy/entry");
    CodeReadingMaterialSet.Packet packet =
        new CodeReadingMaterialSet.Packet(
            "packet:legacy-paged",
            List.of(entry),
            List.of(
                historicalMethod("method:entry", "entry", entryBody),
                historicalMethod("method:helper", "helper", helperBody),
                historicalMethod("method:target", "target", targetBody),
                historicalMethod("method:zunused", "audit", unreadBody)),
            List.of(
                historicalCall(
                    "call:entry-helper", "method:entry", "helper(value)", "method:helper"),
                historicalCall(
                    "call:helper-target", "method:helper", "target(value)", "method:target")),
            new CodeReadingMaterialSet.PersistenceSelection(
                List.of(), List.of(), List.of(), List.of(), List.of()),
            List.of(
                historicalSource("source:entry", "method:entry"),
                historicalSource("source:helper", "method:helper"),
                historicalSource("source:target", "method:target"),
                historicalSource("source:zunused", "method:zunused")),
            List.of(
                new CodeReadingMaterialSet.UnselectedUnit(
                    "entry:legacy",
                    "JAVA_METHOD",
                    "method:upstream",
                    "upstream capture omitted it")),
            List.of("HISTORICAL_PAGED_V1_FIXTURE"),
            entryBody.length() + helperBody.length() + targetBody.length() + unreadBody.length());
    return new ActivityMaterialProjector()
        .project(packet, new ActivityExplanationProfile(10_000, 1_000, 3, 3, 4));
  }

  private static ActivityMaterialView twoPageContinuationView() {
    ActivityMaterialView base = historicalPagedView();
    var packet = base.packet();
    var methods = new ArrayList<>(packet.methods());
    var sources = new ArrayList<>(packet.sourceReferences());
    long bytes = packet.selfContainedUtf8Bytes();
    for (int index = 1; index <= 15; index++) {
      String key = "method:z-navigation-" + index;
      String name = "extra" + index;
      String body = "void " + name + "() {}";
      methods.add(historicalMethod(key, name, body));
      sources.add(historicalSource("source:navigation-" + index, key));
      bytes += body.length();
    }
    return new ActivityMaterialProjector().project(
        new CodeReadingMaterialSet.Packet(
            packet.packetId(), packet.entries(), methods, packet.calls(), packet.persistence(),
            sources, packet.unselectedUnits(), packet.limitations(), bytes),
        base.profile());
  }

  private static ObjectNode historicalPagedV1Record(
      ActivityMaterialView view, ActivityReadingProfile profile) {
    return historicalPagedV1Record(view, profile, true);
  }

  private static ObjectNode historicalPagedV1Record(
      ActivityMaterialView view, ActivityReadingProfile profile, boolean compactCalls) {
    CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    ObjectNode full =
        (ObjectNode)
            canonicalJson.parseCanonical(
                new ActivityMaterialProjector().materialize(view).modelInputJson());
    assertThat(profile.fitsDraftAndMaximumReview(canonicalJson.encodeCanonical(full).size()))
        .isFalse();

    ObjectNode selectedPacket = full.deepCopy();
    retainFieldValues(selectedPacket, "methods", "ref", List.of("M1", "M2", "M3"));
    retainFieldValues(selectedPacket, "allowlistedRefs", "ref", List.of("S1", "S2", "S3"));
    if (compactCalls) {
      compactSelectedHistoricalCalls(selectedPacket);
    }
    assertThat(
            profile.fitsDraftAndMaximumReview(canonicalJson.encodeCanonical(selectedPacket).size()))
        .isTrue();

    ObjectNode record = JsonNodeFactory.instance.objectNode();
    record.put("schemaVersion", "activity-reading-plan-v1");
    record.put("packetId", view.packet().packetId());
    record.put("mode", "SELECTED");
    record.put("totalNavigationPages", 1);
    record.put("remainingNavigationPages", 0);
    record
        .putArray("navigationPages")
        .addObject()
        .put("pageId", "page-1")
        .putArray("unitKeys")
        .add("M2")
        .add("M3")
        .add("M4");
    record.putArray("selectedUnitKeys").add("M1").add("M2").add("M3");
    record.putArray("unreadUnitKeys").add("M4");
    ArrayNode dispositions = record.putArray("unitDispositions");
    dispositions.addObject().put("unitKey", "M2").put("disposition", "FULL_TEXT_PROVIDED");
    dispositions.addObject().put("unitKey", "M3").put("disposition", "FULL_TEXT_PROVIDED");
    dispositions.addObject().put("unitKey", "M4").put("disposition", "NAVIGATION_ONLY");
    dispositions
        .addObject()
        .put("unitKey", "method:upstream")
        .put("disposition", "UPSTREAM_UNAVAILABLE")
        .put("reason", "upstream capture omitted it");
    record.putArray("decisions").addObject().putArray("requestedNavigationPages");
    ((ObjectNode) record.path("decisions").get(0)).putArray("requestedUnitKeys").add("M3");
    ObjectNode decisionSlice =
        ((ObjectNode) record.path("decisions").get(0)).putArray("slices").addObject();
    decisionSlice.put("sliceKey", "legacy-validation");
    decisionSlice.putArray("entryKeys").add("E1");
    decisionSlice.putArray("requiredUnitKeys").add("M3");
    decisionSlice.putArray("sharedContextUnitKeys");
    decisionSlice.put("scope", "validate persisted request");
    ((ObjectNode) record.path("decisions").get(0)).putArray("unknowns");
    ObjectNode savedSlice = record.putArray("slices").addObject();
    savedSlice.put("sliceKey", "legacy-validation");
    savedSlice.put("scope", "validate persisted request");
    savedSlice.putArray("entryKeys").add("E1");
    savedSlice.putArray("requiredUnitKeys").add("M1").add("M2").add("M3");
    savedSlice.putArray("sharedContextUnitKeys");
    savedSlice.set("readingPacket", selectedPacket);
    record.putArray("unknowns");
    return record;
  }

  private static void retainFieldValues(
      ObjectNode document, String field, String key, List<String> retained) {
    ArrayNode values = JsonNodeFactory.instance.arrayNode();
    document
        .path(field)
        .forEach(
            value -> {
              if (retained.contains(value.path(key).asText())) {
                values.add(value.deepCopy());
              }
            });
    document.set(field, values);
  }

  private static void compactSelectedHistoricalCalls(ObjectNode packet) {
    List<String> completeUnits = fieldValues(packet.path("methods"), "ref");
    for (JsonNode node : packet.path("calls")) {
      ObjectNode call = (ObjectNode) node;
      call.remove(List.of("position", "navigationPosition"));
      boolean hasSelectedTarget = false;
      for (JsonNode targetNode : call.path("targets")) {
        ObjectNode target = (ObjectNode) targetNode;
        target.remove(List.of("displayName", "navigationKinds", "roles"));
        if (!completeUnits.contains(target.path("methodRef").asText())) {
          target.remove("argumentAssociations");
          continue;
        }
        hasSelectedTarget = true;
        JsonNode associations = target.remove("argumentAssociations");
        if (associations == null || !associations.isArray()) {
          continue;
        }
        ArrayNode bindings = target.putArray("parameterBindings");
        for (JsonNode association : associations) {
          ObjectNode binding = bindings.addObject();
          binding.set("actual", association.path("actualExpressions").deepCopy());
          binding.set("actualOrdinals", association.path("actualOrdinals").deepCopy());
          binding.put("formalOrdinal", association.path("formalOrdinal").asInt());
          binding.put("kind", association.path("kind").asText());
          JsonNode formal = association.path("formalParameter");
          binding.put("formal", formal.path("name").asText() + ":" + formal.path("type").asText());
          if (formal.path("varArgs").asBoolean()) {
            binding.put("varArgs", true);
          }
        }
      }
      if (!hasSelectedTarget) {
        call.remove(
            List.of(
                "actualArguments",
                "receiverExpression",
                "enclosingControlIndexes",
                "resolutionDetail"));
      }
    }
  }

  private static CodeReadingMaterialSet.EntryCall historicalCall(
      String callKey, String callerMethodKey, String expression, String targetMethodKey) {
    EntryCodeContext.CallSite call =
        new EntryCodeContext.CallSite(
            callKey,
            callerMethodKey,
            "METHOD",
            new SourceRange(0, expression.length(), 1, 1),
            new SourceRange(1, 7, 1, 1),
            expression,
            "service",
            List.of(new EntryCodeContext.ActualArgument(0, "value")),
            List.of(),
            false,
            List.of(
                new EntryCodeContext.CallTarget(
                    targetMethodKey,
                    List.of("DECLARATION"),
                    targetMethodKey,
                    List.of("DEFINITION"),
                    "BODY_INCLUDED",
                    null,
                    List.of(
                        new EntryCodeContext.ArgumentAssociation(List.of(0), null, "UNKNOWN")))),
            "LOCATED",
            null);
    return new CodeReadingMaterialSet.EntryCall("entry:legacy", call);
  }

  private static EntryCodeContext.MethodCode historicalMethod(
      String methodKey, String name, String body) {
    return new EntryCodeContext.MethodCode(
        methodKey,
        "METHOD",
        "example.legacy.LegacyService",
        name,
        "void " + name + "()",
        null,
        List.of(),
        "void",
        List.of(),
        List.of(),
        new EntryCodeContext.SourceSource(
            "src/main/java/example/legacy/LegacyService.java", 1, 1, 0, body.length(), body),
        true,
        List.of(),
        List.of());
  }

  private static CodeReadingMaterialSet.SourceReference historicalSource(
      String sourceRef, String methodKey) {
    return new CodeReadingMaterialSet.SourceReference(
        sourceRef,
        new CodeReadingMaterialSet.UnitLocation(
            "JAVA_METHOD", methodKey, "src/main/java/example/legacy/LegacyService.java", 1, 1));
  }

  private static void collectText(JsonNode value, List<String> values) {
    if (value.isTextual()) {
      values.add(value.textValue());
    }
    value.elements().forEachRemaining(child -> collectText(child, values));
  }

  private static final class SelectionProvider implements StructuredModelProvider {
    private final CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    private boolean requestedM3;
    private boolean proposedSlice;

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      if (!"ACTIVITY_READING_PLAN".equals(request.taskKind())) {
        throw new AssertionError("unexpected task kind " + request.taskKind());
      }
      JsonNode input = canonicalJson.parseCanonical(request.untrustedInputJson());
      JsonNode navigation = input.path("navigation");
      List<String> visible = scalarText(navigation.path("items"));
      int currentPage = navigation.path("currentPage").asInt();
      int totalPages = navigation.path("totalPages").asInt();
      String response;
      if (requestedM3 && !proposedSlice) {
        proposedSlice = true;
        response =
            response(
                "[]",
                "[]",
                "[{\"sliceKey\":\"slice-validation\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M1\",\"M3\"],\"sharedContextUnitKeys\":[],\"scope\":\"validate and write\"}]",
                "[\"slice-validation\"]",
                true);
      } else if (!visible.contains("M3")) {
        if (currentPage >= totalPages) {
          throw new AssertionError("M3 was absent from the completed navigation denominator");
        }
        response = response("[\"page-" + (currentPage + 1) + "\"]", "[]", "[]", "[]", false);
      } else if (!requestedM3) {
        requestedM3 = true;
        response = response("[]", "[\"M3\"]", "[]", "[]", false);
      } else {
        throw new AssertionError("unbounded reading-plan loop");
      }
      return new StructuredModelResponse(
          ImmutableBytes.copyOf(response.getBytes(StandardCharsets.UTF_8)),
          ActivityReadingCoordinatorTest.IDENTITY);
    }
  }

  private static final class SupersessionProvider implements StructuredModelProvider {
    private final CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    private boolean proposedOversizedScope;

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      if (!"ACTIVITY_READING_PLAN".equals(request.taskKind())) {
        throw new AssertionError("unexpected task kind " + request.taskKind());
      }
      JsonNode navigation =
          canonicalJson.parseCanonical(request.untrustedInputJson()).path("navigation");
      String response;
      if (!proposedOversizedScope) {
        proposedOversizedScope = true;
        response =
            response(
                "[]",
                "[\"M2\",\"M3\"]",
                "[{\"sliceKey\":\"scope-too-broad\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\",\"M3\"],\"sharedContextUnitKeys\":[],\"scope\":\"combined validation and write\"}]",
                "[\"scope-too-broad\"]",
                "[]",
                false);
      } else if (navigation.path("remainingPages").asInt() > 0) {
        response = response("[]", "[]", "[]", "[\"scope-too-broad\"]", "[]", false);
      } else {
        response =
            response(
                "[]",
                "[]",
                "[{\"sliceKey\":\"scope-method-two\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"validate\"},{\"sliceKey\":\"scope-method-three\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M3\"],\"sharedContextUnitKeys\":[],\"scope\":\"write\"}]",
                "[\"scope-method-two\",\"scope-method-three\"]",
                "[{\"sliceKey\":\"scope-too-broad\",\"replacementSliceKeys\":[\"scope-method-two\",\"scope-method-three\"],\"reason\":\"split independent scopes\"}]",
                true);
      }
      return new StructuredModelResponse(
          ImmutableBytes.copyOf(response.getBytes(StandardCharsets.UTF_8)),
          ActivityReadingCoordinatorTest.IDENTITY);
    }
  }

  private static final class ShrinkingScopeProvider implements StructuredModelProvider {
    private final CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    private boolean definedHistoricalScopes;

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      if (!"ACTIVITY_READING_PLAN".equals(request.taskKind())) {
        throw new AssertionError("unexpected task kind " + request.taskKind());
      }
      JsonNode navigation =
          canonicalJson.parseCanonical(request.untrustedInputJson()).path("navigation");
      String response;
      if (!definedHistoricalScopes) {
        definedHistoricalScopes = true;
        String slices =
            "[{\"sliceKey\":\"scope-a\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M1\"],\"sharedContextUnitKeys\":[],\"scope\":\"historical scope a\"},{\"sliceKey\":\"scope-b\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M1\"],\"sharedContextUnitKeys\":[],\"scope\":\"historical scope b\"},{\"sliceKey\":\"scope-c\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M1\"],\"sharedContextUnitKeys\":[],\"scope\":\"historical scope c\"}]";
        response =
            response("[]", "[]", slices, "[\"scope-a\",\"scope-b\",\"scope-c\"]", "[]", false);
      } else if (navigation.path("remainingPages").asInt() > 0) {
        response = response("[]", "[]", "[]", "[\"scope-a\",\"scope-b\",\"scope-c\"]", "[]", false);
      } else {
        String finalSlice =
            "[{\"sliceKey\":\"scope-final\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M1\"],\"sharedContextUnitKeys\":[],\"scope\":\"single final scope\"}]";
        String supersessions =
            "[{\"sliceKey\":\"scope-a\",\"replacementSliceKeys\":[\"scope-final\"],\"reason\":\"consolidate historical scope\"},{\"sliceKey\":\"scope-b\",\"replacementSliceKeys\":[\"scope-final\"],\"reason\":\"consolidate historical scope\"},{\"sliceKey\":\"scope-c\",\"replacementSliceKeys\":[\"scope-final\"],\"reason\":\"consolidate historical scope\"}]";
        response = response("[]", "[]", finalSlice, "[\"scope-final\"]", supersessions, true);
      }
      return new StructuredModelResponse(
          ImmutableBytes.copyOf(response.getBytes(StandardCharsets.UTF_8)),
          ActivityReadingCoordinatorTest.IDENTITY);
    }
  }

  private static final class NotFinishedScopeProvider implements StructuredModelProvider {
    private int calls;

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      if (!"ACTIVITY_READING_PLAN".equals(request.taskKind())) {
        throw new AssertionError("unexpected task kind " + request.taskKind());
      }
      String answer =
          calls++ == 0
              ? response(
                  "[]",
                  "[\"M2\"]",
                  "[{\"sliceKey\":\"scope-validation\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"validate request\"}]",
                  "[\"scope-validation\"]",
                  false)
              : response("[]", "[]", "[]", "[\"scope-validation\"]", false);
      return new StructuredModelResponse(
          ImmutableBytes.copyOf(answer.getBytes(StandardCharsets.UTF_8)),
          ActivityReadingCoordinatorTest.IDENTITY);
    }
  }

  private static String response(
      String pages, String units, String slices, String finalSliceKeys, boolean finishReading) {
    return response(pages, units, slices, finalSliceKeys, "[]", finishReading);
  }

  private static String response(
      String pages,
      String units,
      String slices,
      String finalSliceKeys,
      String supersededSlices,
      boolean finishReading) {
    return "{\"requestedNavigationPages\":"
        + pages
        + ",\"requestedUnitKeys\":"
        + units
        + ",\"slices\":"
        + slices
        + ",\"unknowns\":[],\"finalSliceKeys\":"
        + finalSliceKeys
        + ",\"supersededSlices\":"
        + supersededSlices
        + ",\"finishReading\":"
        + finishReading
        + "}";
  }
}
