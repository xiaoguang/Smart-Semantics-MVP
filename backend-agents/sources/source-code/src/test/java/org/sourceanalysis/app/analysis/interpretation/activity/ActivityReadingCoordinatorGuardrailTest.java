package org.sourceanalysis.app.analysis.interpretation.activity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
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
import org.sourceanalysis.app.analysis.persistence.PersistenceMaterialIndex;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.ModelJobCapacityProfile;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Direct regression tests for bounded, packet-local Activity reading guardrails. */
class ActivityReadingCoordinatorGuardrailTest {

  private static final ModelRuntimeIdentityV1 IDENTITY =
      new ModelRuntimeIdentityV1("scripted", "guardrails", "high", "read-only");

  @Test
  void retriesOnlyTheFailedReadingDecisionWithDistinctAttemptIdentity() {
    ActivityMaterialView view = neutralView(12, 40, 1_200);
    AtomicInteger calls = new AtomicInteger();
    List<String> taskIds = new ArrayList<>();
    StructuredModelProvider provider =
        request -> {
          taskIds.add(request.taskId());
          if (calls.incrementAndGet() == 1) {
            throw new StructuredModelProviderFailure("TRANSIENT_TRANSPORT", true, true);
          }
          return new StructuredModelResponse(
              ImmutableBytes.copyOf(response("[]", "[]", "[]").getBytes(StandardCharsets.UTF_8)),
              IDENTITY);
        };
    ActivityRetryProfile retry =
        new ActivityRetryProfile(2, 0, 0, 2.0, 0.0, Set.of("TRANSIENT_TRANSPORT"), Map.of());

    ActivityReadingPlan plan =
        new ActivityReadingCoordinator(provider, retry)
            .coordinate(view, boundedProfile(7_000, 3_000, 1));

    assertThat(plan.navigationPages()).hasSize(1);
    assertThat(calls).hasValue(2);
    assertThat(taskIds).doesNotHaveDuplicates();
  }

  @Test
  void rejectsUnknownNavigationPageAndUnknownUnitBeforeTheyCanChangeTheReadingPlan() {
    ActivityMaterialView view = neutralView(4, 40, 800);

    ScriptedProvider unknownPage = new ScriptedProvider(response("[\"page-999\"]", "[]", "[]"));
    assertThatThrownBy(() -> coordinate(unknownPage, view, boundedProfile(7_000, 3_000, 4)))
        .hasMessage("ACTIVITY_READING_PAGE_UNKNOWN");
    assertThat(unknownPage.taskKinds()).containsExactly("ACTIVITY_READING_PLAN");

    ScriptedProvider unknownUnit = new ScriptedProvider(response("[]", "[\"M999\"]", "[]"));
    assertThatThrownBy(() -> coordinate(unknownUnit, view, boundedProfile(7_000, 3_000, 4)))
        .hasMessage("ACTIVITY_READING_UNIT_UNKNOWN");
    assertThat(unknownUnit.taskKinds()).containsExactly("ACTIVITY_READING_PLAN");
  }

  @Test
  void configuredRetryRejectsAnUnknownUnitBeforePersistingTheSuccessfulReadingDecision() {
    ActivityMaterialView view = neutralView(4, 40, 800);
    String validSlice =
        "[{\"sliceKey\":\"selected-scope\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"read selected unit\"}]";
    ScriptedProvider provider =
        new ScriptedProvider(
            response("[]", "[\"M999\"]", "[]"),
            responseV2("[]", "[\"M2\"]", validSlice, "[\"selected-scope\"]", "[]", true));
    ActivityRetryProfile retry =
        new ActivityRetryProfile(2, 0, 0, 1.0, 0.0, Set.of("UNKNOWN_REFERENCE"), Map.of());

    ActivityReadingPlan plan =
        new ActivityReadingCoordinator(provider, retry).coordinate(view, boundedProfile(12_000, 1));

    assertThat(provider.inputs()).hasSize(2);
    assertThat(plan.slices()).singleElement();
    assertThat(plan.toPrivateRecord().path("decisions"))
        .as("an invalid response cannot become a successful reading-plan decision")
        .singleElement();
    assertThat(scalarText(plan.toPrivateRecord().path("decisions"))).doesNotContain("M999");
  }

  @Test
  void configuredRetryRejectsDuplicateSliceKeysBeforePersistingTheSuccessfulReadingDecision() {
    ActivityMaterialView view = neutralView(4, 40, 800);
    String duplicateSlices =
        "[{\"sliceKey\":\"selected-scope\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"first declaration\"},{\"sliceKey\":\"selected-scope\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"duplicate declaration\"}]";
    String validSlice =
        "[{\"sliceKey\":\"selected-scope\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"read selected unit\"}]";
    ScriptedProvider provider =
        new ScriptedProvider(
            response("[]", "[\"M2\"]", duplicateSlices),
            responseV2("[]", "[\"M2\"]", validSlice, "[\"selected-scope\"]", "[]", true));
    ActivityRetryProfile retry =
        new ActivityRetryProfile(2, 0, 0, 1.0, 0.0, Set.of("RESPONSE_SCHEMA_INVALID"), Map.of());

    ActivityReadingPlan plan =
        new ActivityReadingCoordinator(provider, retry).coordinate(view, boundedProfile(12_000, 1));

    assertThat(provider.inputs()).hasSize(2);
    assertThat(plan.slices()).singleElement();
    assertThat(plan.toPrivateRecord().path("decisions"))
        .as("a duplicate declaration cannot be installed before validation succeeds")
        .singleElement();
    assertThat(scalarText(plan.toPrivateRecord().path("decisions")))
        .doesNotContain("duplicate declaration");
  }

  @Test
  void acceptsNumericPageLabelFromTheNavigationInput() {
    ActivityMaterialView view = neutralView(12, 40, 1_200);
    ScriptedProvider provider =
        new ScriptedProvider(
            response("[\"2\"]", "[]", "[]"),
            response("[]", "[]", "[]"),
            response("[]", "[]", "[]"));

    ActivityReadingPlan plan = coordinate(provider, view, boundedProfile(7_000, 3_000, 2));

    assertThat(provider.inputs().get(0).path("navigation").path("currentPage").asInt())
        .isEqualTo(1);
    assertThat(plan.navigationPages()).hasSize(2);
  }

  @Test
  void repeatedAlreadyShownPageIsHarmlessWhileNavigationStillAdvances() {
    ActivityMaterialView view = neutralView(12, 40, 1_200);
    ScriptedProvider provider =
        new ScriptedProvider(
            response("[\"1\"]", "[]", "[]"),
            response("[]", "[]", "[]"),
            response("[]", "[]", "[]"));

    ActivityReadingPlan plan = coordinate(provider, view, boundedProfile(7_000, 3_000, 2));

    assertThat(plan.navigationPages()).hasSize(2);
    assertThat(provider.inputs()).hasSize(3);
    assertThat(provider.inputs().get(1).path("navigation").path("currentPage").asInt())
        .isEqualTo(2);
  }

  @Test
  void aFullPacketThatFitsDraftButNotMaximumReviewStillEntersBoundedReading() {
    ActivityMaterialView view = neutralView(4, 40, 1_200);
    int fullBytes = new ActivityMaterialProjector().materialize(view).modelInputJson().size();
    ScriptedProvider provider =
        new ScriptedProvider(response("[]", "[]", "[]"), response("[]", "[]", "[]"));

    ActivityReadingPlan plan =
        coordinate(provider, view, new ActivityReadingProfile(fullBytes, 2_000, 4, 1, 4));

    assertThat(plan.navigationPages()).isNotEmpty();
    assertThat(provider.taskKinds()).contains("ACTIVITY_READING_PLAN");
  }

  @Test
  void eachIndependentReadingRequestStillContainsPreviouslySelectedFullBodies() {
    ActivityMaterialView view = neutralView(40, 40, 100);
    ScriptedProvider provider =
        new ScriptedProvider(
            response("[]", "[\"M2\"]", "[]"),
            response("[]", "[]", "[]"),
            response("[]", "[]", "[]"));

    ActivityReadingPlan plan = coordinate(provider, view, boundedProfile(8_500, 3_000, 3));

    assertThat(plan.navigationPages()).hasSize(3);
    assertThat(scalarText(provider.inputs().get(1).path("completeUnits")))
        .contains(body("unit2", 100));
    assertThat(scalarText(provider.inputs().get(2).path("completeUnits")))
        .contains(body("unit2", 100));
  }

  @Test
  void finalSelectionCanLocateUnitsFromPreviouslyShownNavigationPages() {
    ActivityMaterialView view = neutralView(12, 40, 1_200);
    ScriptedProvider provider =
        new ScriptedProvider(
            response("[]", "[\"M2\"]", "[]"),
            response("[]", "[]", "[]"),
            response("[]", "[]", "[]"),
            response("[]", "[]", "[]"),
            response("[]", "[]", "[]"));

    coordinate(provider, view, boundedProfile(22_000, 3));

    JsonNode selection =
        provider.inputs().stream()
            .filter(input -> input.path("navigation").path("currentPage").asInt() == 0)
            .findFirst()
            .orElseThrow();
    assertThat(selection.path("navigation").path("currentPage").asInt()).isZero();
    assertThat(selection.path("navigation").path("availableUnits"))
        .as("the final independent model request must still know the prior pages' unit keys")
        .isNotEmpty();
    assertThat(scalarText(selection.path("navigation").path("availableUnits")))
        .contains("M3", "M12");
  }

  @Test
  void continuationReservesTheCompleteMenuBeforeOptionalSelectedBodies() throws Exception {
    ActivityMaterialView view = neutralView(50, 40, 140);
    StructuredModelRequest request = continuationMenu(view, 14_000, 0);
    JsonNode input = new CanonicalJsonCodec().parseCanonical(request.untrustedInputJson());
    assertThat(input.at("/navigation/catalogStatus").asText()).isEqualTo("COMPLETE");
    assertThat(stringList(input.at("/navigation/availableUnits"), "unitKey")).hasSize(49);
    assertThat(input.at("/selectedUnitDirectory")).hasSize(49);
    assertThat(scalarText(input.path("completeUnits"))).contains(body("entry", 40));
    assertThat(input.path("completeUnits").size()).isLessThan(49);
    assertThat(request.systemInstructions()).contains("requiredUnitKeys");
    assertThat(new CanonicalJsonCodec().parseStrictJson(request.outputJsonSchema())
        .at("/properties/slices/items/properties/requiredUnitKeys/minItems").asInt()).isEqualTo(1);
  }

  @Test
  void forwardsRequestedMissingBodiesWithoutChangingTheArchivedRequestOrMenu(@TempDir Path journal) {
    var view = neutralView(50, 40, 140);
    var profile = new ActivityReadingProfile(20_000, 3_000, 128, 4, 32);
    var codec = new CanonicalJsonCodec();
    var previous = interruptedSelection(journal, view, profile, codec, 50);
    var archived = previous.request();
    var input = codec.parseCanonical(archived.untrustedInputJson());
    assertThat(stringList(input.path("selectedUnitKeys"))).contains("M50");
    var previousBodyRefs = stringList(input.path("completeUnits"), "ref");
    assertThat(previousBodyRefs).startsWith("M1").hasSizeGreaterThan(1).doesNotContain("M50");
    String alreadyPresented = previousBodyRefs.get(1);
    String scopes = """
        [{"sliceKey":"detail","entryKeys":["E1"],"requiredUnitKeys":["M50"],"sharedContextUnitKeys":[],"scope":"read the detail"}]
        """;
    var accepted = previous.advance(ImmutableBytes.copyOf(
        responseV2("[]", "[\"" + alreadyPresented + "\",\"M50\"]", scopes, "[\"detail\"]", "[]", false)
            .getBytes(StandardCharsets.UTF_8)));
    var defaultNext = accepted.next().request();
    var prioritized = accepted.next(ActivityReadingCoordinator.NextSelectionBodyOrder.REQUESTED_MISSING_FIRST).request();
    var standardInput = (ObjectNode) codec.parseCanonical(defaultNext.untrustedInputJson());
    var prioritizedInput = (ObjectNode) codec.parseCanonical(prioritized.untrustedInputJson());
    assertThat(stringList(standardInput.path("completeUnits"), "ref")).doesNotContain("M50");
    assertThat(stringList(prioritizedInput.path("completeUnits"), "ref")).startsWith("M1").contains("M50");
    assertThat(scalarText(prioritizedInput.path("completeUnits"))).contains(body("unit50", 140));
    assertThat(prioritized.taskId()).isEqualTo(defaultNext.taskId());
    assertThat(prioritized.systemInstructions()).isEqualTo(defaultNext.systemInstructions());
    assertThat(prioritized.outputJsonSchema()).isEqualTo(defaultNext.outputJsonSchema());
    assertThat(prioritized.untrustedInputJson().size() + prioritized.outputJsonSchema().size()
        + prioritized.systemInstructions().getBytes(StandardCharsets.UTF_8).length)
        .isLessThanOrEqualTo(profile.maxModelInputBytes());
    var bodyFields = List.of("completeUnits", "completeUnitsStatus");
    prioritizedInput.remove(bodyFields);
    standardInput.remove(bodyFields);
    assertThat(prioritizedInput).isEqualTo(standardInput);
    assertThat(accepted.next(ActivityReadingCoordinator.NextSelectionBodyOrder.SOURCE_ORDER).request()).isEqualTo(defaultNext);
    assertThat(previous.request()).isEqualTo(archived);

    var noUnsentRequest = previous.advance(ImmutableBytes.copyOf(
        responseV2("[]", "[\"" + alreadyPresented + "\"]", scopes, "[\"detail\"]", "[]", false)
            .getBytes(StandardCharsets.UTF_8)));
    assertThatThrownBy(() -> noUnsentRequest.next(ActivityReadingCoordinator.NextSelectionBodyOrder.REQUESTED_MISSING_FIRST))
        .hasMessage("ACTIVITY_CONTINUATION_REQUESTED_BODIES_UNAVAILABLE");
    assertThat(noUnsentRequest.next().request()).isEqualTo(defaultNext);
  }

  @Test
  void prospectiveSelectionKeepsPriorBodiesWithoutExtendingReadingRounds(@TempDir Path journal) {
    var view = neutralView(50, 40, 140);
    var archived = new ActivityReadingProfile(20_000, 3_000, 128, 1, 32);
    var codec = new CanonicalJsonCodec();
    var initial = interruptedSelection(journal, view, archived, codec, 50);
    var oldRequest = initial.request();
    var order = ActivityReadingCoordinator.NextSelectionBodyOrder.REQUESTED_MISSING_FIRST;
    String scopes = """
        [{"sliceKey":"detail","entryKeys":["E1"],"requiredUnitKeys":["M50"],"sharedContextUnitKeys":[],"scope":"read detail"}]
        """;
    var oldInput = codec.parseCanonical(oldRequest.untrustedInputJson());
    assertThat(oldInput.path("completeUnitsStatus").asText()).isEqualTo("PARTIAL_FOR_CAPACITY");
    var delivered = stringList(oldInput.path("completeUnits"), "ref");
    assertThat(delivered).contains("M1").doesNotContain("M50");
    var answer = ImmutableBytes.copyOf(responseV2("[]", "[\"M50\"]", scopes, "[\"detail\"]", "[]", false)
        .getBytes(StandardCharsets.UTF_8));
    var predecessor = initial.advance(answer);
    var oldLimitNext = predecessor.next(order);
    assertThat(predecessor.next(order, archived, null).request()).isEqualTo(oldLimitNext.request());

    var provider = new ModelJobCapacityProfile(125_000, 20, 200, "UTF8_BYTE_ESTIMATE");
    var wrongRounds = new ActivityReadingProfile(110_000, 3_000, 128, 2, 32);
    assertThatThrownBy(() -> predecessor.next(order, wrongRounds, provider))
        .hasMessage("ACTIVITY_CONTINUATION_SELECTION_EXECUTION_DRIFT");
    assertThatThrownBy(() -> predecessor.next(order, archived, provider))
        .hasMessage("ACTIVITY_CONTINUATION_PROSPECTIVE_CAPACITY_NOT_INCREASED");
    var tooSmall = new ActivityReadingProfile(20_001, 3_000, 128, 1, 32);
    assertThatThrownBy(() -> predecessor.next(order, tooSmall, provider))
        .hasMessage("ACTIVITY_CONTINUATION_PROSPECTIVE_BODIES_NOT_DELIVERED");

    var prospective = new ActivityReadingProfile(110_000, 3_000, 128, 1, 32);
    assertThatThrownBy(() -> predecessor.next(
        ActivityReadingCoordinator.NextSelectionBodyOrder.SOURCE_ORDER, prospective, provider))
        .hasMessage("ACTIVITY_CONTINUATION_SELECTION_LIMIT");
    var exactTrial = predecessor.next(order, prospective, provider);
    assertThat(exactTrial.recoveredDecisions()).isEqualTo(initial.recoveredDecisions() + 1);
    assertThat(exactTrial.previousRequest()).isEqualTo(oldLimitNext.previousRequest());
    assertThat(exactTrial.request().taskId()).isEqualTo(oldLimitNext.request().taskId());
    assertThat(exactTrial.previousRequest().maxOutputBytes()).isEqualTo(archived.maxModelOutputBytes());
    assertThat(exactTrial.request().outputJsonSchema()).isEqualTo(oldLimitNext.request().outputJsonSchema());
    assertThat(exactTrial.request().systemInstructions()).isEqualTo(oldLimitNext.request().systemInstructions());
    provider.requireFits(exactTrial.request());
    var delivery = codec.parseCanonical(exactTrial.request().untrustedInputJson());
    assertThat(stringList(delivery.path("completeUnits"), "ref")).containsAll(delivered).contains("M50");
    assertThat(initial.request()).isEqualTo(oldRequest);
    assertThat(initial.advance(answer).next(order).request()).isEqualTo(oldLimitNext.request());
    assertThat(initial.advance(answer).next(order, prospective, provider).request()).isEqualTo(exactTrial.request());
    assertThatThrownBy(() -> exactTrial.advance(answer).next(order, prospective, provider))
        .hasMessage("ACTIVITY_CONTINUATION_NO_NEXT_SELECTION");
  }

  @Test
  void anExplicitNewRoundRequiresAnUndeliveredFrozenBodyAndKeepsThePriorScope(@TempDir Path journal) {
    var view = neutralView(50, 40, 140);
    var oldProfile = new ActivityReadingProfile(20_000, 3_000, 128, 1, 32);
    var codec = new CanonicalJsonCodec();
    var initial = interruptedSelection(journal, view, oldProfile, codec, 3);
    var order = ActivityReadingCoordinator.NextSelectionBodyOrder.REQUESTED_MISSING_FIRST;
    String scope = """
        [{"sliceKey":"detail","entryKeys":["E1"],"requiredUnitKeys":["M50"],"sharedContextUnitKeys":[],"scope":"original detail scope"}]
        """;
    var firstAnswer = ImmutableBytes.copyOf(responseV2("[]", "[\"M50\"]", scope,
        "[\"detail\"]", "[]", false).getBytes(StandardCharsets.UTF_8));
    var archived = initial.advance(firstAnswer).next(order);
    var archiveRequest = archived.request();
    var input = codec.parseCanonical(archiveRequest.untrustedInputJson());
    assertThat(input.path("completeUnitsStatus").asText()).isEqualTo("COMPLETE");
    var priorBodies = stringList(input.path("completeUnits"), "ref");
    assertThat(priorBodies).contains("M1", "M50").doesNotContain("M49");

    var newRound = new ActivityReadingProfile(20_000, 3_000, 128, 2, 32);
    var genuineAnswer = ImmutableBytes.copyOf(responseV2("[]", "[\"M49\"]", "[]",
        "[\"detail\"]", "[]", false).getBytes(StandardCharsets.UTF_8));
    var prior = archived.advance(genuineAnswer);
    assertThatThrownBy(() -> prior.next(order)).hasMessage("ACTIVITY_CONTINUATION_NO_NEXT_SELECTION");
    assertThatThrownBy(() -> prior.next(order, oldProfile, null))
        .hasMessage("ACTIVITY_CONTINUATION_NO_NEXT_SELECTION");
    var wrongNav = new ActivityReadingProfile(20_000, 3_000, 129, 2, 32);
    assertThatThrownBy(() -> prior.next(order, wrongNav, null))
        .hasMessage("ACTIVITY_CONTINUATION_SELECTION_EXECUTION_DRIFT");

    var repeatAnswer = ImmutableBytes.copyOf(responseV2("[]", "[\"M50\"]", "[]",
        "[\"detail\"]", "[]", false).getBytes(StandardCharsets.UTF_8));
    assertThatThrownBy(() -> archived.advance(repeatAnswer).next(order, newRound, null))
        .hasMessage("ACTIVITY_CONTINUATION_REQUESTED_BODIES_UNAVAILABLE");
    var unboundAnswer = ImmutableBytes.copyOf(responseV2("[]", "[\"M51\"]", "[]",
        "[\"detail\"]", "[]", false).getBytes(StandardCharsets.UTF_8));
    assertThatThrownBy(() -> archived.advance(unboundAnswer)).hasMessage("ACTIVITY_READING_UNIT_UNKNOWN");

    var extra = prior.next(order, newRound, null);
    assertThat(extra.recoveredDecisions()).isEqualTo(archived.recoveredDecisions() + 1);
    assertThat(extra.request().taskId()).isNotEqualTo(archiveRequest.taskId());
    assertThat(extra.request().outputJsonSchema()).isEqualTo(archiveRequest.outputJsonSchema());
    var sent = codec.parseCanonical(extra.request().untrustedInputJson());
    assertThat(stringList(sent.path("completeUnits"), "ref")).containsAll(priorBodies).contains("M49");
    assertThat(sent.at("/scopeState/definedSlices/0/scope").asText()).isEqualTo("original detail scope");
    assertThat(initial.advance(firstAnswer).next(order).request()).isEqualTo(archiveRequest);
    assertThat(archived.advance(genuineAnswer).next(order, newRound, null).request()).isEqualTo(extra.request());
    assertThatThrownBy(() -> extra.advance(genuineAnswer).next(order))
        .hasMessage("ACTIVITY_CONTINUATION_NO_NEXT_SELECTION");
  }

  private static ActivityReadingCoordinator.PreparedSelection interruptedSelection(
      Path journal, ActivityMaterialView view, ActivityReadingProfile profile, CanonicalJsonCodec codec,
      int lastInitiallySelected) {
    var retry = ActivityRetryProfile.defaults();
    var stages = new PrivateModelJobResultStore(journal,
        AnalysisRunId.parse("analysis-run:" + "9".repeat(64)), "activity");
    String job = "a".repeat(64);
    String initialUnits = java.util.stream.IntStream.rangeClosed(2, lastInitiallySelected)
        .mapToObj(index -> "\"M" + index + "\"")
        .collect(java.util.stream.Collectors.joining(",", "[", "]"));
    StructuredModelProvider historical = request -> {
      int page = codec.parseCanonical(request.untrustedInputJson()).at("/navigation/currentPage").asInt();
      if (page == 0) throw new AssertionError("stop before the next historical selection");
      return new StructuredModelResponse(ImmutableBytes.copyOf(
          response("[]", page == 1 ? initialUnits : "[]", "[]").getBytes(StandardCharsets.UTF_8)), IDENTITY);
    };
    assertThatThrownBy(() -> new ActivityReadingCoordinator(historical, retry, stages, job)
        .coordinate(view, profile)).hasMessage("stop before the next historical selection");
    return ActivityReadingCoordinator.prepareNextSelection(view, profile, profile, retry, stages, job, null);
  }

  @Test
  void nativePrefixCanCarryMissingBodiesIntoTheNextUnusedSelection(@TempDir Path journal) {
    var context = nativePrefixWithMissingBody(journal, 4);
    var standard = context.prepare(ActivityReadingCoordinator.NextSelectionBodyOrder.SOURCE_ORDER);
    var preferred = context.prepare(ActivityReadingCoordinator.NextSelectionBodyOrder.REQUESTED_MISSING_FIRST);
    assertThat(preferred.previousRequest()).isEqualTo(standard.previousRequest());
    assertThat(preferred.recoveredDecisions()).isEqualTo(3);
    assertThat(preferred.request().taskId()).isEqualTo(standard.request().taskId());
    assertThat(stringList(new CanonicalJsonCodec().parseCanonical(preferred.request().untrustedInputJson())
        .path("completeUnits"), "ref")).contains("M50");
  }

  @Test
  void mayDeliverProvenMissingBodiesOnceAfterTheOrdinaryRoundLimit(@TempDir Path journal) {
    var context = nativePrefixWithMissingBody(journal, 1);
    assertThatThrownBy(() -> context.prepare(ActivityReadingCoordinator.NextSelectionBodyOrder.SOURCE_ORDER))
        .hasMessage("ACTIVITY_CONTINUATION_NO_NEXT_SELECTION");
    var preferred = context.prepare(ActivityReadingCoordinator.NextSelectionBodyOrder.REQUESTED_MISSING_FIRST);
    assertThat(preferred.request().taskId()).contains(":continuation-selection:3:");
    assertThat(stringList(new CanonicalJsonCodec().parseCanonical(preferred.request().untrustedInputJson())
        .path("completeUnits"), "ref")).contains("M50");
    var nextAnswer = responseV2("[]", "[\"M49\"]", "[]", "[]", "[]", false);
    var saved = preferred.advance(ImmutableBytes.copyOf(nextAnswer.getBytes(StandardCharsets.UTF_8)));
    assertThatThrownBy(() -> saved.next(ActivityReadingCoordinator.NextSelectionBodyOrder.REQUESTED_MISSING_FIRST))
        .hasMessage("ACTIVITY_CONTINUATION_NO_NEXT_SELECTION");
  }

  private record NativeSelectionFixture(ActivityMaterialView view, ActivityReadingProfile profile,
      ActivityRetryProfile retry, PrivateModelJobResultStore stages, String job) {
    ActivityReadingCoordinator.PreparedSelection prepare(ActivityReadingCoordinator.NextSelectionBodyOrder order) {
      return ActivityReadingCoordinator.prepareNextSelection(view, profile, profile, retry, stages, job, null, order);
    }
  }

  private static NativeSelectionFixture nativePrefixWithMissingBody(Path journal, int rounds) {
    var view = neutralView(50, 40, 140);
    var profile = new ActivityReadingProfile(20_000, 3_000, 128, rounds, 32);
    var retry = ActivityRetryProfile.defaults();
    var codec = new CanonicalJsonCodec();
    var stages = new PrivateModelJobResultStore(journal,
        AnalysisRunId.parse("analysis-run:" + "8".repeat(64)), "activity");
    String job = "a".repeat(64);
    String allOptional = java.util.stream.IntStream.rangeClosed(2, 50)
        .mapToObj(index -> "\"M" + index + "\"")
        .collect(java.util.stream.Collectors.joining(",", "[", "]"));
    StructuredModelProvider historical = request -> {
      var input = codec.parseCanonical(request.untrustedInputJson());
      int page = input.path("navigation").path("currentPage").asInt();
      if (page == 0 && !request.taskId().contains(":selection:2:")) {
        throw new AssertionError("stop before the next native selection");
      }
      if (page == 0) {
        assertThat(stringList(input.path("completeUnits"), "ref")).doesNotContain("M50");
      }
      String answer = responseV2("[]", page == 1 ? allOptional : page == 0 ? "[\"M50\"]" : "[]",
          "[]", "[]", "[]", false);
      return new StructuredModelResponse(ImmutableBytes.copyOf(answer.getBytes(StandardCharsets.UTF_8)), IDENTITY);
    };
    try {
      new ActivityReadingCoordinator(historical, retry, stages, job).coordinate(view, profile);
    } catch (AssertionError stop) {
      assertThat(stop).hasMessage("stop before the next native selection");
    }
    return new NativeSelectionFixture(view, profile, retry, stages, job);
  }

  @Test
  void continuationUsesCompactMenuThenPagesWithoutLosingSourceUnitKeys() throws Exception {
    ActivityMaterialView view = neutralView(80, 40, 140);
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    JsonNode compact = codec.parseCanonical(continuationMenu(view, 13_000, 0).untrustedInputJson());
    assertThat(compact.at("/navigation/catalogStatus").asText()).isEqualTo("KEY_NAME_ONLY");
    List<String> allKeys = stringList(compact.at("/navigation/availableUnits"), "unitKey");
    assertThat(allKeys).hasSize(79);

    JsonNode first = codec.parseCanonical(continuationMenu(view, 10_500, 0).untrustedInputJson());
    int count = first.at("/navigation/catalogPages").asInt();
    assertThat(first.at("/navigation/catalogStatus").asText()).isEqualTo("PAGED");
    assertThat(count).isGreaterThan(1);
    List<String> pagedKeys = new ArrayList<>();
    for (int index = 0; index < count; index++) {
      StructuredModelRequest request = continuationMenu(view, 10_500, index);
      JsonNode input = codec.parseCanonical(request.untrustedInputJson());
      assertThat(input.at("/navigation/catalogPage").asInt()).isEqualTo(index + 1);
      assertThat(input.at("/navigation/catalogRemainingPages").asInt())
          .isEqualTo(count - index - 1);
      assertThat(input.path("selectedUnitDirectory")).hasSize(49);
      assertThat(scalarText(input.path("completeUnits"))).contains(body("entry", 40));
      assertThat(request.untrustedInputJson().size() + request.outputJsonSchema().size()
          + request.systemInstructions().getBytes(StandardCharsets.UTF_8).length)
          .isLessThanOrEqualTo(10_500);
      pagedKeys.addAll(stringList(input.at("/navigation/availableUnits"), "unitKey"));
    }
    assertThat(pagedKeys).containsExactlyElementsOf(allKeys);
  }

  @Test
  void continuationChecksBothExactLocalAndProviderLimitsBeforeDispatch() throws Exception {
    ActivityMaterialView view = neutralView(50, 40, 140);
    StructuredModelRequest request = continuationMenu(view, 14_000, 0);
    var codec = new CanonicalJsonCodec();
    ObjectNode input = (ObjectNode) codec.parseCanonical(request.untrustedInputJson());
    ObjectNode plusOneByte = input.deepCopy();
    plusOneByte.put("completeUnitsStatus", input.path("completeUnitsStatus").asText() + "x");
    int requestBytes = request.untrustedInputJson().size();
    int exactLocal = requestBytes + request.outputJsonSchema().size()
        + request.systemInstructions().getBytes(StandardCharsets.UTF_8).length;
    ActivityReadingProfile localProfile = new ActivityReadingProfile(exactLocal, 3_000, 128, 4, 32);
    ActivityReadingCoordinator local = new ActivityReadingCoordinator(new ScriptedProvider());
    assertThat(continuationRequest(local, view, localProfile, input)).isEqualTo(request);
    String expected =
        "ACTIVITY_READING_CONTINUATION_INPUT_CAPACITY:" + (requestBytes + 1) + "/" + requestBytes;
    assertThatThrownBy(() -> continuationRequest(local, view, localProfile, plusOneByte))
        .hasRootCauseMessage(expected);

    var generous = new ModelJobCapacityProfile(100_000, 20, 150, "UTF8_BYTE_ESTIMATE");
    long exactProvider = generous.estimatedTokens(request);
    var limited = new ActivityReadingCoordinator(
        new ScriptedProvider(), ActivityRetryProfile.defaults(), null, null,
        new ModelJobCapacityProfile(exactProvider, 20, 150, "UTF8_BYTE_ESTIMATE"));
    ActivityReadingProfile providerProfile = new ActivityReadingProfile(20_000, 3_000, 128, 4, 32);
    assertThat(continuationRequest(limited, view, providerProfile, input)).isEqualTo(request);
    assertThatThrownBy(() -> continuationRequest(limited, view, providerProfile, plusOneByte))
        .hasRootCauseMessage(expected);
    assertThatThrownBy(() -> continuationMenu(neutralView(50, 2_600, 140), 14_000, 0))
        .hasRootCauseInstanceOf(IllegalStateException.class)
        .hasStackTraceContaining("ACTIVITY_READING_CONTINUATION_INPUT_CAPACITY:");
  }

  @Test
  void continuationKeepsSelectedStatementWithItsOriginalShortKeyAndCompleteXml() throws Exception {
    ActivityMaterialView view = neutralViewWithStatement();
    StructuredModelRequest request = continuationMenu(view, 14_000, 0);
    JsonNode input = new CanonicalJsonCodec().parseCanonical(request.untrustedInputJson());
    assertThat(scalarText(input.path("selectedUnitDirectory"))).contains("X1", "findById", "select");
    assertThat(scalarText(input.path("completeUnits"))).contains("X1", "SELECT * FROM sample");
  }

  private static StructuredModelRequest continuationMenu(
      ActivityMaterialView view, int inputLimit, int menuPageIndex) throws Exception {
    var codec = new CanonicalJsonCodec();
    ObjectNode full = (ObjectNode) codec.parseCanonical(
        new ActivityMaterialProjector().materialize(view).modelInputJson());
    Set<String> selected = new LinkedHashSet<>();
    full.path("methods").forEach(method -> {
      if (selected.size() < 49) selected.add(method.path("ref").asText());
    });
    full.path("statements").forEach(statement -> selected.add(statement.path("ref").asText()));
    ActivityReadingProfile profile = new ActivityReadingProfile(inputLimit, 3_000, 128, 4, 32);
    var coordinator = new ActivityReadingCoordinator(new ScriptedProvider());
    Class<?> state = Class.forName(ActivityReadingCoordinator.class.getName() + "$ReadingScopeState");
    Method empty = state.getDeclaredMethod("empty");
    empty.setAccessible(true);
    Object scope = empty.invoke(null);
    Method entries = ActivityReadingCoordinator.class.getDeclaredMethod("entryMethodRefs", ObjectNode.class);
    entries.setAccessible(true);
    Method units = ActivityReadingCoordinator.class.getDeclaredMethod("units", ObjectNode.class, Set.class);
    units.setAccessible(true);
    Method initialPages = ActivityReadingCoordinator.class.getDeclaredMethod(
        "pages", ObjectNode.class, LinkedHashMap.class, ActivityReadingProfile.class, CanonicalJsonCodec.class);
    initialPages.setAccessible(true);
    Object pages = initialPages.invoke(null, full, units.invoke(null, full, entries.invoke(null, full)),
        profile, codec);
    Method budget = ActivityReadingCoordinator.class.getDeclaredMethod("continuationSelectionBodyLimit",
        ActivityMaterialView.class, ActivityReadingProfile.class, String.class, int.class, int.class);
    budget.setAccessible(true);
    int requestBodyLimit = (int) budget.invoke(coordinator, view, profile, "selection", 2, 1);
    Method builder = ActivityReadingCoordinator.class.getDeclaredMethod("continuationSelectionInput",
        ActivityMaterialView.class, ObjectNode.class, List.class, Set.class, state, List.class,
        ActivityReadingProfile.class, int.class, int.class);
    builder.setAccessible(true);
    ObjectNode input = (ObjectNode) builder.invoke(
        coordinator, view, full, pages, selected, scope, List.of(), profile, menuPageIndex,
        requestBodyLimit);
    return continuationRequest(coordinator, view, profile, input);
  }

  private static StructuredModelRequest continuationRequest(
      ActivityReadingCoordinator coordinator,
      ActivityMaterialView view,
      ActivityReadingProfile profile,
      ObjectNode input)
      throws Exception {
    Method request = ActivityReadingCoordinator.class.getDeclaredMethod("continuationSelectionRequest",
        ActivityMaterialView.class, ActivityReadingProfile.class, String.class, int.class, int.class, ObjectNode.class);
    request.setAccessible(true);
    return (StructuredModelRequest) request.invoke(coordinator, view, profile, "selection", 2, 1, input);
  }

  @Test
  void rejectedOversizedSliceDoesNotForceAnotherReadingDecisionAfterItsNarrowerReplacementFits() {
    ActivityMaterialView view = neutralView(4, 40, 1_100);
    String broad =
        "[{\"sliceKey\":\"scope-one\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\",\"M3\"],\"sharedContextUnitKeys\":[],\"scope\":\"read two units\"}]";
    String narrow =
        "[{\"sliceKey\":\"scope-one\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"read one unit\"}]";
    ScriptedProvider provider =
        new ScriptedProvider(
            responseV2("[]", "[\"M2\",\"M3\"]", broad, "[\"scope-one\"]", "[]", false),
            responseV2("[]", "[]", narrow, "[\"scope-one\"]", "[]", true));

    ActivityReadingPlan plan =
        coordinate(provider, view, new ActivityReadingProfile(24_000, 8_000, 1, 4, 4));

    assertThat(provider.inputs())
        .as(
            "the historic INPUT_CAPACITY_EXCEEDED unknown remains visible, but it cannot keep the"
                + " current decision pending after the narrower replacement fits")
        .hasSize(2);
    assertThat(provider.inputs().get(1).path("historicalDiagnostics").toString())
        .contains("INPUT_CAPACITY_EXCEEDED:scope-one");
    assertThat(provider.inputs().get(1).path("sliceCapacity").path("maxPacketBytes").asInt())
        .isGreaterThan(0);
    assertThat(plan.readingPackets()).singleElement();
    assertThat(plan.slices().get(0).requiredUnitKeys()).contains("M2").doesNotContain("M3");
  }

  @Test
  void explicitDistinctScopeReplacementClearsOnlyTheSupersededCapacityObligation() {
    ActivityMaterialView view = neutralView(4, 40, 1_100);
    String oversizedScope =
        "[{\"sliceKey\":\"scope-too-broad\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\",\"M3\"],\"sharedContextUnitKeys\":[],\"scope\":\"read two independent units together\"}]";
    String replacements =
        "[{\"sliceKey\":\"scope-method-two\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"read method two\"},{\"sliceKey\":\"scope-method-three\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M3\"],\"sharedContextUnitKeys\":[],\"scope\":\"read method three\"}]";
    ScriptedProvider provider =
        new ScriptedProvider(
            responseV2(
                "[]", "[\"M2\",\"M3\"]", oversizedScope, "[\"scope-too-broad\"]", "[]", false),
            responseV2(
                "[]",
                "[]",
                replacements,
                "[\"scope-method-two\",\"scope-method-three\"]",
                "[{\"sliceKey\":\"scope-too-broad\",\"replacementSliceKeys\":[\"scope-method-two\",\"scope-method-three\"],\"reason\":\"split independently executable scopes\"}]",
                true));

    ActivityReadingPlan plan =
        assertDoesNotThrow(
            () -> coordinate(provider, view, new ActivityReadingProfile(24_000, 8_000, 1, 4, 4)),
            "a complete v2 decision must be accepted before its final-scope behavior is applied");

    assertThat(provider.inputs())
        .as("an explicit replacement of the rejected scope needs no third repair decision")
        .hasSize(2);
    assertThat(plan.sliceKeys()).containsExactly("scope-method-two", "scope-method-three");
    ObjectNode record = plan.toPrivateRecord();
    assertThat(record.path("schemaVersion").asText()).isEqualTo("activity-reading-plan-v2");
    assertThat(stringList(record.path("finalSliceKeys")))
        .containsExactly("scope-method-two", "scope-method-three");
    assertThat(record.path("currentOpenScopeIssues").isArray()).isTrue();
    assertThat(stringList(record.path("currentOpenScopeIssues"))).isEmpty();
    assertThat(stringList(record.path("unknowns")))
        .anyMatch(issue -> issue.startsWith("INPUT_CAPACITY_EXCEEDED:scope-too-broad:"));
    assertThat(stringList(record.path("decisions").get(1).path("finalSliceKeys")))
        .containsExactly("scope-method-two", "scope-method-three");
  }

  @Test
  void subsequentReadingInputKeepsHistoricalCapacityDiagnosticsOutOfCurrentSupersededScopeIssues() {
    ActivityMaterialView view = neutralView(4, 40, 1_100);
    String oversizedScope =
        "[{\"sliceKey\":\"scope-too-broad\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\",\"M3\"],\"sharedContextUnitKeys\":[],\"scope\":\"read two independent units together\"}]";
    String replacements =
        "[{\"sliceKey\":\"scope-method-two\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"read method two\"},{\"sliceKey\":\"scope-method-three\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M3\"],\"sharedContextUnitKeys\":[],\"scope\":\"read method three\"}]";
    String finalKeys = "[\"scope-method-two\",\"scope-method-three\"]";
    String replacement =
        "[{\"sliceKey\":\"scope-too-broad\",\"replacementSliceKeys\":[\"scope-method-two\",\"scope-method-three\"],\"reason\":\"split independently executable scopes\"}]";
    ScriptedProvider provider =
        new ScriptedProvider(
            responseV2(
                "[]", "[\"M2\",\"M3\"]", oversizedScope, "[\"scope-too-broad\"]", "[]", false),
            responseV2("[]", "[]", replacements, finalKeys, replacement, false),
            responseV2("[]", "[]", "[]", finalKeys, "[]", true));

    ActivityReadingPlan plan =
        coordinate(provider, view, new ActivityReadingProfile(24_000, 7_000, 1, 4, 4));

    assertThat(provider.inputs())
        .as("the model continues only to finish the valid replacement scopes")
        .hasSize(3);
    JsonNode subsequentInput = provider.inputs().get(2);
    assertThat(subsequentInput.path("currentOpenScopeIssues").isArray()).isTrue();
    assertThat(stringList(subsequentInput.path("currentOpenScopeIssues")))
        .as("a replaced oversized scope cannot drive the next decision")
        .noneMatch(issue -> issue.startsWith("INPUT_CAPACITY_EXCEEDED:scope-too-broad:"));
    assertThat(subsequentInput.path("historicalDiagnostics").isArray()).isTrue();
    assertThat(stringList(subsequentInput.path("historicalDiagnostics")))
        .as("the prior capacity decision remains available to the next bounded request")
        .anyMatch(issue -> issue.startsWith("INPUT_CAPACITY_EXCEEDED:scope-too-broad:"));
    assertThat(stringList(plan.toPrivateRecord().path("unknowns")))
        .as("the raw historical capacity diagnostic remains available for audit")
        .anyMatch(issue -> issue.startsWith("INPUT_CAPACITY_EXCEEDED:scope-too-broad:"));
    assertThat(stringList(plan.toPrivateRecord().path("currentOpenScopeIssues"))).isEmpty();
  }

  @Test
  void pageLimitRetainsRemainingPageCountAndNavigationOnlyUnreadUnits() {
    ActivityMaterialView view = neutralView(12, 40, 1_200);
    ScriptedProvider provider = new ScriptedProvider(response("[]", "[]", "[]"));

    ActivityReadingPlan plan = coordinate(provider, view, boundedProfile(7_000, 3_000, 1));
    JsonNode record = plan.toPrivateRecord();
    int totalPages = record.path("totalNavigationPages").asInt();

    assertThat(totalPages).isGreaterThan(1);
    assertThat(record.path("navigationPages")).hasSize(1);
    assertThat(record.path("remainingNavigationPages").asInt()).isEqualTo(totalPages - 1);
    assertThat(plan.unreadUnitKeys())
        .as("unseen pages cannot be silently treated as read or irrelevant")
        .contains("M2", "M12");
    assertThat(record.path("unitDispositions").toString()).contains("NAVIGATION_ONLY");
    assertThat(provider.taskKinds()).containsExactly("ACTIVITY_READING_PLAN");
  }

  @Test
  void retainsAnUnsplittableSelectedUnitAsIncompleteWithoutAHiddenDraft() {
    ActivityMaterialView view = neutralView(2, 20, 4_000);
    ScriptedProvider provider =
        new ScriptedProvider(
            response("[]", "[\"M2\"]", "[]"),
            responseV2(
                "[]",
                "[]",
                "[{\"sliceKey\":\"oversized\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"selected full body\"}]",
                "[\"oversized\"]",
                "[]",
                true));

    ActivityReadingPlan plan = coordinate(provider, view, boundedProfile(7_000, 3_000, 4));

    assertThat(plan.slices()).isEmpty();
    assertThat(stringList(plan.toPrivateRecord().path("currentOpenScopeIssues")))
        .anyMatch(issue -> issue.startsWith("INPUT_CAPACITY_EXCEEDED:oversized:"));
    assertThat(provider.inputs().get(1).path("completeUnitsStatus").asText())
        .isEqualTo("PARTIAL_FOR_CAPACITY");
    assertThat(provider.taskKinds())
        .as("an oversized complete unit is not silently accepted as an executable slice")
        .containsExactly("ACTIVITY_READING_PLAN", "ACTIVITY_READING_PLAN")
        .doesNotContain("ACTIVITY_DRAFT");
  }

  @Test
  void selectingTheSameUnitTwiceDoesNotDuplicateItsFullSavedBody() {
    ActivityMaterialView view = neutralView(4, 40, 1_200);
    ScriptedProvider provider =
        new ScriptedProvider(
            response("[]", "[\"M2\",\"M2\"]", "[]"),
            responseV2(
                "[]",
                "[]",
                "[{\"sliceKey\":\"slice-unit-two\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M1\",\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"neutral unit two\"}]",
                "[\"slice-unit-two\"]",
                "[]",
                true));

    ActivityReadingPlan plan = coordinate(provider, view, boundedProfile(15_500, 3_000, 4));
    assertThat(provider.inputs().get(1).path("navigation").path("remainingPages").asInt())
        .as("after all navigation pages are shown, selection must not advertise them as unread")
        .isZero();
    List<JsonNode> supplementalInputs =
        provider.inputs().stream()
            .filter(input -> scalarText(input).contains(body("unit2", 1_200)))
            .toList();

    assertThat(supplementalInputs).singleElement().satisfies(this::assertSingleM2Body);
    assertThat(plan.readingPackets()).singleElement().satisfies(this::assertSingleM2ReadingPacket);
  }

  @Test
  void selectedLeafIncludesItsCompleteSavedCallerChain() throws Exception {
    ActivityMaterialView view = ActivityReadingCoordinatorTest.largeView();
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    ObjectNode full =
        (ObjectNode)
            json.parseCanonical(new ActivityMaterialProjector().materialize(view).modelInputJson());
    ObjectNode entryToMiddle = full.putArray("calls").addObject();
    entryToMiddle.put("ref", "C1");
    entryToMiddle.put("entryKey", "E1");
    entryToMiddle.put("callerMethodRef", "M1");
    entryToMiddle.putArray("targets").addObject().put("methodRef", "M2");
    ObjectNode middleToLeaf =
        ((com.fasterxml.jackson.databind.node.ArrayNode) full.path("calls")).addObject();
    middleToLeaf.put("ref", "C2");
    middleToLeaf.put("entryKey", "E1");
    middleToLeaf.put("callerMethodRef", "M2");
    middleToLeaf.putArray("targets").addObject().put("methodRef", "M3");

    ActivityReadingCoordinator coordinator =
        new ActivityReadingCoordinator(
            request -> {
              throw new AssertionError("no model request");
            });
    Method units =
        ActivityReadingCoordinator.class.getDeclaredMethod("units", ObjectNode.class, Set.class);
    units.setAccessible(true);
    @SuppressWarnings("unchecked")
    LinkedHashMap<String, JsonNode> available =
        (LinkedHashMap<String, JsonNode>) units.invoke(coordinator, full, Set.of("M1"));
    Method pages =
        ActivityReadingCoordinator.class.getDeclaredMethod(
            "pages",
            ObjectNode.class,
            LinkedHashMap.class,
            ActivityReadingProfile.class,
            CanonicalJsonCodec.class);
    pages.setAccessible(true);
    @SuppressWarnings("unchecked")
    List<List<JsonNode>> navigation =
        (List<List<JsonNode>>)
            pages.invoke(coordinator, full, available, boundedProfile(16_000, 4), json);
    JsonNode leafNavigation =
        navigation.stream()
            .flatMap(List::stream)
            .filter(item -> "M3".equals(item.path("unitKey").asText()))
            .findFirst()
            .orElseThrow();
    assertThat(stringList(leafNavigation.path("calledFrom"))).contains("M2");

    Method selectedPacket =
        ActivityReadingCoordinator.class.getDeclaredMethod(
            "selectedPacket",
            ActivityMaterialView.class,
            ObjectNode.class,
            Set.class,
            List.class,
            CanonicalJsonCodec.class);
    selectedPacket.setAccessible(true);
    ActivityReadingPacket selected =
        (ActivityReadingPacket)
            selectedPacket.invoke(coordinator, view, full, Set.of("M1", "M3"), List.of("E1"), json);
    JsonNode input = json.parseCanonical(selected.modelInputJson());

    assertThat(stringList(input.path("methods"), "ref"))
        .containsExactlyInAnyOrder("M1", "M2", "M3");
    assertThat(stringList(input.path("calls"), "ref")).containsExactly("C1", "C2");
    assertThat(stringList(input.path("allowlistedRefs"), "ref")).contains("S2");
  }

  @Test
  void selectedReadingKeepsAllCallsAndParameterBindingsWithoutRepeatingToolNavigationMetadata()
      throws Exception {
    ActivityMaterialView view = neutralView(2, 40, 100);
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    ObjectNode full =
        (ObjectNode)
            json.parseCanonical(new ActivityMaterialProjector().materialize(view).modelInputJson());
    for (int index = 0; index < 180; index++) {
      ObjectNode call =
          ((com.fasterxml.jackson.databind.node.ArrayNode) full.path("calls")).addObject();
      call.put("ref", "C" + index);
      call.put("entryKey", "E1");
      call.put("callerMethodRef", "M1");
      call.put("expression", "service.inspect(customerId)");
      call.put("receiverExpression", "service");
      call.put("resolution", "LOCATED");
      call.put("kind", "METHOD");
      call.put("deferred", false);
      call.putArray("actualArguments")
          .addObject()
          .put("ordinal", 0)
          .put("expression", "customerId");
      call.putObject("position").put("offsetUtf16", index).put("lengthUtf16", 25);
      call.putObject("navigationPosition").put("offsetUtf16", index).put("lengthUtf16", 7);
      ObjectNode target = call.putArray("targets").addObject();
      target.put("methodRef", "M2");
      target.put(
          "displayName",
          "file:///tool-session/project/src/main/java/example/neutral/NeutralService.java"
              + "x".repeat(250));
      target.put("expansion", "BODY_INCLUDED");
      target.putArray("navigationKinds").add("DEFINITION").add("IMPLEMENTATION");
      target.putArray("roles").add("DECLARATION").add("IMPLEMENTATION");
      ObjectNode association = target.putArray("argumentAssociations").addObject();
      association.putArray("actualExpressions").add("customerId");
      association.putArray("actualOrdinals").add(0);
      association.put("formalOrdinal", 0);
      association.put("kind", "POSITIONAL");
      association
          .putObject("formalParameter")
          .put("name", "customerId")
          .put("type", "long")
          .put("ordinal", 0)
          .put("varArgs", false)
          .putArray("annotations")
          .add("@Nullable");
    }
    assertThat(json.encodeCanonical(full).size()).isGreaterThan(150_000);

    ActivityReadingCoordinator coordinator =
        new ActivityReadingCoordinator(
            request -> {
              throw new AssertionError("no model request");
            });
    Method selectedPacket =
        ActivityReadingCoordinator.class.getDeclaredMethod(
            "selectedPacket",
            ActivityMaterialView.class,
            ObjectNode.class,
            Set.class,
            List.class,
            CanonicalJsonCodec.class);
    selectedPacket.setAccessible(true);
    ActivityReadingPacket selected =
        (ActivityReadingPacket)
            selectedPacket.invoke(coordinator, view, full, Set.of("M2"), List.of("E1"), json);
    JsonNode input = json.parseCanonical(selected.modelInputJson());

    assertThat(selected.modelInputJson().size()).isLessThan(150_000);
    assertThat(input.path("calls")).hasSize(180);
    assertThat(input.path("methods").get(0).path("code").asText())
        .isEqualTo(full.path("methods").get(0).path("code").asText());
    assertThat(
            input
                .path("calls")
                .get(0)
                .path("targets")
                .get(0)
                .path("parameterBindings")
                .get(0)
                .path("actual")
                .get(0)
                .asText())
        .isEqualTo("customerId");
    assertThat(
            input
                .path("calls")
                .get(0)
                .path("targets")
                .get(0)
                .path("parameterBindings")
                .get(0)
                .path("formal")
                .asText())
        .isEqualTo("customerId:long");
    assertThat(input.path("calls").get(0).path("targets").get(0).path("methodRef").asText())
        .isEqualTo("M2");
    assertThat(full.path("calls").get(0).path("targets").get(0).path("displayName").asText())
        .startsWith("file:///");
  }

  @Test
  void unselectedTargetsRemainVisibleAsCallOutlinesWithoutRepeatingUnselectedBindings()
      throws Exception {
    ActivityMaterialView view = neutralView(3, 40, 100);
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    ObjectNode full =
        (ObjectNode)
            json.parseCanonical(new ActivityMaterialProjector().materialize(view).modelInputJson());
    for (int index = 0; index < 180; index++) {
      ObjectNode call =
          ((com.fasterxml.jackson.databind.node.ArrayNode) full.path("calls")).addObject();
      call.put("ref", "C" + index);
      call.put("entryKey", "E1");
      call.put("callerMethodRef", "M1");
      call.put("expression", "service.inspect(customerId)");
      call.put("receiverExpression", "service");
      call.put("resolution", "LOCATED");
      call.put("kind", "METHOD");
      call.put("deferred", false);
      call.putArray("actualArguments")
          .addObject()
          .put("ordinal", 0)
          .put("expression", "customerId");
      ObjectNode target = call.putArray("targets").addObject();
      target.put("methodRef", index == 0 ? "M2" : "M3");
      target.put("expansion", "BODY_INCLUDED");
      ObjectNode association = target.putArray("argumentAssociations").addObject();
      association.putArray("actualExpressions").add("customerId");
      association.putArray("actualOrdinals").add(0);
      association.put("formalOrdinal", 0);
      association.put("kind", "POSITIONAL");
      association
          .putObject("formalParameter")
          .put("name", "customerId")
          .put("type", "long")
          .put("ordinal", 0);
    }

    ActivityReadingCoordinator coordinator =
        new ActivityReadingCoordinator(
            request -> {
              throw new AssertionError("no model request");
            });
    Method selectedPacket =
        ActivityReadingCoordinator.class.getDeclaredMethod(
            "selectedPacket",
            ActivityMaterialView.class,
            ObjectNode.class,
            Set.class,
            List.class,
            CanonicalJsonCodec.class);
    selectedPacket.setAccessible(true);
    ActivityReadingPacket selected =
        (ActivityReadingPacket)
            selectedPacket.invoke(coordinator, view, full, Set.of("M2"), List.of("E1"), json);
    JsonNode input = json.parseCanonical(selected.modelInputJson());

    assertThat(input.path("calls")).hasSize(180);
    assertThat(input.path("calls").get(0).path("targets").get(0).path("parameterBindings"))
        .hasSize(1);
    assertThat(input.path("calls").get(1).path("expression").asText())
        .isEqualTo("service.inspect(customerId)");
    assertThat(input.path("calls").get(1).path("targets").get(0).path("methodRef").asText())
        .isEqualTo("M3");
    assertThat(input.path("calls").get(1).path("targets").get(0).has("parameterBindings"))
        .isFalse();
    assertThat(stringList(input.path("methods"), "ref")).containsExactlyInAnyOrder("M1", "M2");
    assertThat(selected.modelInputJson().size()).isLessThan(45_000);
  }

  @Test
  void oversizedCallOutlinesUseAReadableBoundaryDirectoryWithoutDroppingSource() throws Exception {
    ActivityMaterialView view = neutralView(3, 40, 100);
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    ObjectNode full =
        (ObjectNode)
            json.parseCanonical(new ActivityMaterialProjector().materialize(view).modelInputJson());
    for (int index = 0; index < 180; index++) {
      ObjectNode call =
          ((com.fasterxml.jackson.databind.node.ArrayNode) full.path("calls")).addObject();
      call.put("ref", "C" + index);
      call.put("entryKey", "E1");
      call.put("callerMethodRef", "M1");
      call.put("kind", "METHOD");
      call.put("expression", "service.inspect(customerId)");
      call.put("resolution", "CANDIDATES");
      call.put("deferred", true);
      call.putArray("actualArguments").addObject().put("expression", "customerId");
      ObjectNode target = call.putArray("targets").addObject();
      target.put("methodRef", index == 0 ? "M2" : "M3");
      target.put("reason", "TARGET_DECLARATION_HAS_NO_BODY");
      target.put("displayName", "file:///tool/session/" + "x".repeat(200));
    }
    ActivityReadingCoordinator coordinator =
        new ActivityReadingCoordinator(
            request -> {
              throw new AssertionError("no model request");
            });
    Method bounded =
        ActivityReadingCoordinator.class.getDeclaredMethod(
            "boundedSelectedPacket",
            ActivityMaterialView.class,
            ObjectNode.class,
            Set.class,
            List.class,
            CanonicalJsonCodec.class,
            ActivityReadingProfile.class);
    bounded.setAccessible(true);
    ActivityReadingProfile profile = ActivityReadingProfile.defaults(30_000, 1_000);
    ActivityReadingPacket selected =
        (ActivityReadingPacket)
            bounded.invoke(coordinator, view, full, Set.of("M2"), List.of("E1"), json, profile);
    JsonNode input = json.parseCanonical(selected.modelInputJson());

    assertThat(profile.fitsDraftAndMaximumReview(selected.modelInputJson().size())).isTrue();
    assertThat(input.path("methods").get(0).path("code").asText())
        .isEqualTo(full.path("methods").get(0).path("code").asText());
    assertThat(input.path("calls")).hasSize(1);
    assertThat(input.path("calls").get(0).path("targets").get(0).path("methodRef").asText())
        .isEqualTo("M2");
    assertThat(stringList(input.path("boundaryCallFields")))
        .containsExactly(
            "ref",
            "entryKey",
            "callerMethodRef",
            "kind",
            "expression",
            "resolution",
            "deferred",
            "targets");
    assertThat(input.path("boundaryCalls")).hasSize(179);
    assertThat(input.path("boundaryCalls").get(1).get(7).get(0).get(0).asText()).isEqualTo("M3");
    assertThat(input.path("boundaryCalls").get(1).get(7).get(0).get(1).asText())
        .isEqualTo("TARGET_DECLARATION_HAS_NO_BODY");
    assertThat(full.path("calls")).hasSize(180);
  }

  @Test
  void aPackedBoundaryDirectoryReopensFromItsUnchangedFrozenPacket() {
    ActivityMaterialView view = withBoundaryCalls(neutralView(3, 40, 100), 180);
    String slice =
        "[{\"sliceKey\":\"selected-scope\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"read selected method\"}]";
    ScriptedProvider provider =
        new ScriptedProvider(
            responseV2("[]", "[\"M2\"]", slice, "[\"selected-scope\"]", "[]", true));
    ActivityReadingProfile profile = ActivityReadingProfile.defaults(30_000, 1_000);

    ActivityReadingPlan plan = coordinate(provider, view, profile);
    assertThat(plan.slices()).singleElement();
    assertThat(
            new CanonicalJsonCodec()
                .parseCanonical(plan.slices().get(0).readingPacket().modelInputJson())
                .path("boundaryCalls"))
        .hasSize(179);
    ActivityReadingPlan reopened =
        ActivityReadingCoordinator.reopenSaved(view, plan.toPrivateRecord());
    assertThat(reopened.slices().get(0).readingPacket().modelInputJson())
        .isEqualTo(plan.slices().get(0).readingPacket().modelInputJson());
    assertThat(provider.inputs()).hasSize(1);
  }

  @Test
  void retainedCoverageCarriesOnlyTheExactPaidBoundaryRepresentation() throws Exception {
    ActivityMaterialView view = withBoundaryCalls(neutralView(3, 40, 100), 180);
    String definition = """
        [{"sliceKey":"selected-scope","entryKeys":["E1"],"requiredUnitKeys":["M2"],"sharedContextUnitKeys":[],"scope":"read selected method"}]
        """;
    var provider = new ScriptedProvider(responseV2("[]", "[\"M2\"]", definition,
        "[\"selected-scope\"]", "[]", true));
    var compact = coordinate(provider, view, ActivityReadingProfile.defaults(30_000, 1_000)).slices().get(0);
    var codec = new CanonicalJsonCodec();
    var full = (ObjectNode) codec.parseCanonical(new ActivityMaterialProjector().materialize(view).modelInputJson());
    var selectedPacket = ActivityReadingCoordinator.class.getDeclaredMethod("selectedPacket",
        ActivityMaterialView.class, ObjectNode.class, Set.class, List.class, CanonicalJsonCodec.class);
    selectedPacket.setAccessible(true);
    var standard = (ActivityReadingPacket) selectedPacket.invoke(null, view, full,
        Set.copyOf(compact.requiredUnitKeys()), compact.entryKeys(), codec);
    assertThat(standard.modelInputJson()).isNotEqualTo(compact.readingPacket().modelInputJson());
    var current = new ActivityReadingPlan.Slice(compact.sliceKey(), compact.entryKeys(),
        compact.requiredUnitKeys(), compact.sharedContextUnitKeys(), compact.scope(), standard);
    var retained = ActivityHistoricalReuseResolver.CumulativeCoverageBasis.EXACT_RETAINED_ACTIVITY_SCOPE;
    var settled = ActivityHistoricalReuseResolver.CumulativeCoverageBasis.EXACT_SETTLED_ACTIVITY_SCOPE;
    assertThat(ActivityHistoricalReuseResolver.matchesCumulativeScope(current, compact, retained, codec)).isTrue();
    assertThat(ActivityHistoricalReuseResolver.matchesCumulativeScope(current, compact, settled, codec)).isFalse();
    assertThat(ActivityHistoricalReuseResolver.matchesCumulativeScope(compact, current, retained, codec)).isFalse();

    var changed = (ObjectNode) codec.parseCanonical(standard.modelInputJson());
    ((ObjectNode) changed.path("calls").get(0)).put("expression", "different source call");
    var changedPacket = new ActivityReadingPacket(standard.packetId(), standard.entryIdsByKey(),
        standard.sourceIdsByRef(), codec.encodeCanonical(changed), standard.hasSubstantiveLimitations());
    var changedBody = new ActivityReadingPlan.Slice(current.sliceKey(), current.entryKeys(),
        current.requiredUnitKeys(), current.sharedContextUnitKeys(), current.scope(), changedPacket);
    assertThat(ActivityHistoricalReuseResolver.matchesCumulativeScope(changedBody, compact, retained, codec)).isFalse();
    var changedScope = new ActivityReadingPlan.Slice(current.sliceKey(), current.entryKeys(),
        current.requiredUnitKeys(), current.sharedContextUnitKeys(), "a changed scope", standard);
    assertThat(ActivityHistoricalReuseResolver.matchesCumulativeScope(changedScope, compact, retained, codec)).isFalse();
  }

  @Test
  void aVerifiedIncompletePlanCanBeReassessedWithoutAnotherReadingModelCall() {
    ActivityMaterialView view = withBoundaryCalls(neutralView(3, 40, 100), 180);
    String slice =
        "[{\"sliceKey\":\"selected-scope\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"read selected method\"}]";
    ScriptedProvider provider =
        new ScriptedProvider(
            responseV2("[]", "[\"M2\"]", slice, "[\"selected-scope\"]", "[]", true));
    ActivityReadingPlan prior =
        coordinate(provider, view, ActivityReadingProfile.defaults(15_000, 1_000));
    assertThat(prior.slices()).isEmpty();
    assertThat(prior.toPrivateRecord().path("requiredScopeIncomplete").asBoolean()).isTrue();

    ActivityReadingCoordinator reader =
        new ActivityReadingCoordinator(
            request -> {
              throw new AssertionError("no model request");
            });
    ActivityReadingPlan reassessed =
        reader.reassessSavedCapacity(
            view, ActivityReadingProfile.defaults(30_000, 1_000), prior.toPrivateRecord());
    assertThat(reassessed.slices()).singleElement();
    assertThat(reassessed.toPrivateRecord().path("requiredScopeIncomplete").asBoolean()).isFalse();
    assertThat(provider.inputs()).hasSize(1);
    assertThat(ActivityReadingCoordinator.reopenSaved(view, reassessed.toPrivateRecord()).slices())
        .hasSize(1);
  }

  private static ActivityMaterialView withBoundaryCalls(ActivityMaterialView view, int count) {
    CodeReadingMaterialSet.Packet original = view.packet();
    List<CodeReadingMaterialSet.EntryCall> calls = new ArrayList<>();
    for (int index = 0; index < count; index++) {
      EntryCodeContext.CallTarget target =
          new EntryCodeContext.CallTarget(
              index == 0 ? "method:unit2" : "method:unit3",
              List.of("DECLARATION"),
              "DECLARATION_ONLY",
              "TARGET_DECLARATION_HAS_NO_BODY");
      EntryCodeContext.CallSite site =
          new EntryCodeContext.CallSite(
              "call:boundary" + index,
              "method:entry",
              "METHOD",
              new SourceRange(index, 5, 1, 1),
              new SourceRange(index, 5, 1, 1),
              "service.inspect(customerId)",
              List.of(target));
      calls.add(new CodeReadingMaterialSet.EntryCall(original.entries().get(0).entryId(), site));
    }
    CodeReadingMaterialSet.Packet packet =
        new CodeReadingMaterialSet.Packet(
            original.packetId(),
            original.entries(),
            original.methods(),
            calls,
            original.persistence(),
            original.sourceReferences(),
            original.unselectedUnits(),
            original.limitations(),
            original.selfContainedUtf8Bytes());
    return new ActivityMaterialProjector().project(packet, view.profile());
  }

  @Test
  void laterReadingDecisionCanReviseAnExistingSliceUsingItsStableKey() {
    String initial =
        "[{\"sliceKey\":\"stable-scope\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\"],\"sharedContextUnitKeys\":[],\"scope\":\"initial scope\"}]";
    String revised =
        "[{\"sliceKey\":\"stable-scope\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M3\"],\"sharedContextUnitKeys\":[],\"scope\":\"revised scope\"}]";
    ScriptedProvider provider =
        new ScriptedProvider(
            responseV2("[]", "[\"M2\"]", initial, "[\"stable-scope\"]", "[]", false),
            responseV2("[]", "[\"M3\"]", revised, "[\"stable-scope\"]", "[]", true));

    ActivityReadingPlan plan =
        coordinate(
            provider,
            neutralView(4, 40, 1_100),
            new ActivityReadingProfile(23_000, 7_000, 1, 4, 4));

    assertThat(provider.inputs()).hasSize(2);
    assertThat(plan.slices())
        .singleElement()
        .satisfies(
            slice -> {
              assertThat(slice.requiredUnitKeys()).contains("M3").doesNotContain("M2");
              assertThat(slice.scope()).isEqualTo("revised scope");
            });
    assertThat(stringList(plan.toPrivateRecord().path("finalSliceKeys")))
        .containsExactly("stable-scope");
  }

  @Test
  void oversizedSameKeyRevisionRetainsPreviouslyUsableScopeAndRecordsCurrentCapacityIssue() {
    String usable =
        "[{\"sliceKey\":\"stable-scope\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M3\"],\"sharedContextUnitKeys\":[],\"scope\":\"usable local scope\"}]";
    String oversized =
        "[{\"sliceKey\":\"stable-scope\",\"entryKeys\":[\"E1\"],\"requiredUnitKeys\":[\"M2\",\"M3\",\"M4\"],\"sharedContextUnitKeys\":[],\"scope\":\"too large combined scope\"}]";
    ScriptedProvider provider =
        new ScriptedProvider(
            responseV2("[]", "[\"M3\"]", usable, "[\"stable-scope\"]", "[]", false),
            responseV2("[]", "[\"M2\",\"M4\"]", oversized, "[\"stable-scope\"]", "[]", true));

    ActivityReadingPlan plan =
        coordinate(
            provider,
            neutralView(4, 40, 1_100),
            new ActivityReadingProfile(23_000, 7_000, 1, 4, 4));

    assertThat(provider.inputs()).hasSize(2);
    assertThat(plan.slices())
        .singleElement()
        .satisfies(
            slice -> {
              assertThat(slice.requiredUnitKeys()).contains("M3").doesNotContain("M2", "M4");
              assertThat(slice.scope()).isEqualTo("usable local scope");
            });
    assertThat(stringList(plan.toPrivateRecord().path("currentOpenScopeIssues")))
        .anyMatch(issue -> issue.startsWith("INPUT_CAPACITY_EXCEEDED:stable-scope:"));
    assertThat(plan.toPrivateRecord().path("requiredScopeIncomplete").asBoolean()).isTrue();
  }

  private void assertSingleM2Body(JsonNode input) {
    assertThat(stringList(input.path("selectedUnitKeys"))).containsExactly("M1", "M2");
    assertThat(scalarText(input).stream().filter(body("unit2", 1_200)::equals)).hasSize(1);
  }

  private void assertSingleM2ReadingPacket(ActivityReadingPacket packet) {
    JsonNode input = new CanonicalJsonCodec().parseCanonical(packet.modelInputJson());
    assertThat(scalarText(input).stream().filter(body("unit2", 1_200)::equals)).hasSize(1);
  }

  private static ActivityReadingPlan coordinate(
      StructuredModelProvider provider, ActivityMaterialView view, ActivityReadingProfile profile) {
    return new ActivityReadingCoordinator(provider).coordinate(view, profile);
  }

  private static ActivityReadingProfile boundedProfile(int maxInputBytes, int maxNavigationPages) {
    return boundedProfile(maxInputBytes, 2_000, maxNavigationPages);
  }

  private static ActivityReadingProfile boundedProfile(
      int maxInputBytes, int maxOutputBytes, int maxNavigationPages) {
    return new ActivityReadingProfile(maxInputBytes, maxOutputBytes, maxNavigationPages, 4, 4);
  }

  private static ActivityMaterialView neutralView(
      int methodCount, int entryBodyTerms, int otherBodyTerms) {
    String entryBody = body("entry", entryBodyTerms);
    EntrySeed entry =
        new EntrySeed(
            "entry:neutral",
            "method:entry",
            new SourceRange(0, entryBody.length(), 1, 1),
            "/neutral");
    List<EntryCodeContext.MethodCode> methods = new ArrayList<>();
    methods.add(method("method:entry", "entry", entryBody));
    List<CodeReadingMaterialSet.SourceReference> sources = new ArrayList<>();
    sources.add(source("S1", "method:entry"));
    LinkedHashMap<String, String> methodRefs = new LinkedHashMap<>();
    methodRefs.put("method:entry", "M1");
    LinkedHashMap<String, String> sourceRefs = new LinkedHashMap<>();
    sourceRefs.put("S1", "S1");
    long materialBytes = entryBody.length();
    for (int index = 2; index <= methodCount; index++) {
      String key = "method:unit" + index;
      String name = "unit" + index;
      String source = body(name, otherBodyTerms);
      methods.add(method(key, name, source));
      sources.add(source("S" + index, key));
      methodRefs.put(key, "M" + index);
      sourceRefs.put("S" + index, "S" + index);
      materialBytes += source.length();
    }
    CodeReadingMaterialSet.Packet packet =
        new CodeReadingMaterialSet.Packet(
            "packet:neutral-" + methodCount + "-" + otherBodyTerms,
            List.of(entry),
            methods,
            List.of(),
            new CodeReadingMaterialSet.PersistenceSelection(
                List.of(), List.of(), List.of(), List.of(), List.of()),
            sources,
            List.of(),
            List.of("NEUTRAL_GUARDRAIL_FIXTURE"),
            materialBytes);
    return new ActivityMaterialView(
        packet,
        new ActivityExplanationProfile(3_000, 2_000, 4, 32, 1_000),
        Map.of(entry.entryId(), "E1"),
        methodRefs,
        Map.of(),
        Map.of(),
        sourceRefs,
        Map.of());
  }

  private static ActivityMaterialView neutralViewWithStatement() {
    ActivityMaterialView base = neutralView(6, 40, 140);
    var original = base.packet();
    String path = "src/main/resources/NeutralMapper.xml";
    String namespace = "example.neutral.NeutralMapper";
    String key = "statement:findById";
    var text = new PersistenceMaterialIndex.XmlNode(
        PersistenceMaterialIndex.XmlNodeKind.TEXT, null, Map.of(), "SELECT * FROM sample", List.of());
    var xml = new PersistenceMaterialIndex.XmlNode(
        PersistenceMaterialIndex.XmlNodeKind.ELEMENT, "select", Map.of("id", "findById"), null,
        List.of(text));
    var statement = new PersistenceMaterialIndex.Statement(
        key, path, namespace, "findById", "select", null, xml, List.of());
    var resource = new PersistenceMaterialIndex.Resource(
        path, namespace, "<select id=\"findById\">SELECT * FROM sample</select>", List.of());
    var persistence = new CodeReadingMaterialSet.PersistenceSelection(
        List.of(resource), List.of(statement), List.of(), List.of(), List.of());
    var packet = new CodeReadingMaterialSet.Packet(
        original.packetId(), original.entries(), original.methods(), original.calls(), persistence,
        original.sourceReferences(), original.unselectedUnits(), original.limitations(),
        original.selfContainedUtf8Bytes() + resource.rawSource().length());
    return new ActivityMaterialView(
        packet, base.profile(), base.entryKeysById(), base.methodRefsByKey(), base.callRefsByIdentity(),
        Map.of(key, "X1"), base.sourceRefsById(), Map.of());
  }

  private static EntryCodeContext.MethodCode method(String key, String name, String source) {
    return new EntryCodeContext.MethodCode(
        key,
        "METHOD",
        "example.neutral.NeutralService",
        name,
        "void " + name + "()",
        null,
        List.of(),
        "void",
        List.of(),
        List.of(),
        new EntryCodeContext.SourceSource(
            "src/main/java/example/neutral/NeutralService.java", 1, 1, 0, source.length(), source),
        true,
        List.of(),
        List.of());
  }

  private static CodeReadingMaterialSet.SourceReference source(String ref, String methodKey) {
    return new CodeReadingMaterialSet.SourceReference(
        ref,
        new CodeReadingMaterialSet.UnitLocation(
            "JAVA_METHOD", methodKey, "src/main/java/example/neutral/NeutralService.java", 1, 1));
  }

  private static String body(String name, int terms) {
    return "void " + name + "() {" + (" neutral").repeat(terms) + " }";
  }

  private static String response(String pages, String units, String slices) {
    return responseV2(pages, units, slices, "[]", "[]", false);
  }

  private static String responseV2(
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

  private static List<String> scalarText(JsonNode value) {
    List<String> values = new ArrayList<>();
    collectText(value, values);
    return values;
  }

  private static void collectText(JsonNode value, List<String> values) {
    if (value.isTextual()) {
      values.add(value.textValue());
    }
    value.elements().forEachRemaining(child -> collectText(child, values));
  }

  private static List<String> stringList(JsonNode value) {
    List<String> values = new ArrayList<>();
    value.forEach(item -> values.add(item.asText()));
    return values;
  }

  private static List<String> stringList(JsonNode value, String field) {
    List<String> values = new ArrayList<>();
    value.forEach(item -> values.add(item.path(field).asText()));
    return values;
  }

  private static final class ScriptedProvider implements StructuredModelProvider {
    private final CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    private final List<String> responses;
    private final List<StructuredModelRequest> requests = new ArrayList<>();
    private int responseIndex;

    private ScriptedProvider(String... responses) {
      this.responses = List.of(responses);
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      requests.add(request);
      if (!"ACTIVITY_READING_PLAN".equals(request.taskKind())) {
        throw new AssertionError("unexpected task kind " + request.taskKind());
      }
      if (responseIndex >= responses.size()) {
        throw new AssertionError("unexpected additional reading-plan request");
      }
      return new StructuredModelResponse(
          ImmutableBytes.copyOf(responses.get(responseIndex++).getBytes(StandardCharsets.UTF_8)),
          IDENTITY);
    }

    private List<String> taskKinds() {
      return requests.stream().map(StructuredModelRequest::taskKind).toList();
    }

    private List<JsonNode> inputs() {
      return requests.stream()
          .map(request -> canonicalJson.parseCanonical(request.untrustedInputJson()))
          .toList();
    }
  }
}
