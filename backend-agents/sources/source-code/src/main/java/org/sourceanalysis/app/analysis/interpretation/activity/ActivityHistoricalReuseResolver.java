package org.sourceanalysis.app.analysis.interpretation.activity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Adopts verified historical Activity output without constructing a current model execution. */
public final class ActivityHistoricalReuseResolver {

  private static final String ACTIVITY_PHASE = "activity";
  private static final String DIRECT_RESULT_SCHEMA = "model-job-reviewed-result-v4";
  private static final String DIRECT_PIPELINE = "activity-draft-review-v3";
  private static final String SCOPED_RESULT_SCHEMA = "activity-packet-result-v1";
  private static final String SCOPED_PIPELINE = "activity-reading-plan-slices-v1";
  private static final String READING_PLAN = "decision-result.json";
  private static final String WHOLE_PACKET = "whole-packet";
  private static final String UNKNOWN_HISTORICAL_SCOPE = "HISTORICAL_SCOPE_UNDETERMINED";
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final ActivityExplanationProfile PROJECTION_ONLY_PROFILE =
      new ActivityExplanationProfile(1, 1, 1, 1, 1);

  private final Path journalDirectory;
  private final CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();

  public ActivityHistoricalReuseResolver(Path journalDirectory) {
    this.journalDirectory = Objects.requireNonNull(journalDirectory, "model job journal directory");
  }

  /** A published slice whose historical request and reviewed result were authenticated. */
  public static final class VerifiedSlice {
    private final ActivityReadingPlan.Slice slice;
    private final List<ReviewedActivity> activities;
    private final List<UnexplainedActivityEntry> unexplained;
    private final Set<String> substantiveGapEntryIds;

    private VerifiedSlice(
        ActivityReadingPlan.Slice slice,
        List<ReviewedActivity> activities,
        List<UnexplainedActivityEntry> unexplained,
        List<ActivityEntryCoverage> coverage) {
      this.slice = slice;
      this.activities = List.copyOf(activities);
      this.unexplained = List.copyOf(unexplained);
      this.substantiveGapEntryIds =
          coverage.stream()
              .filter(value -> "ANALYZED_WITH_GAPS".equals(value.disposition())
                  && value.reasonCode() == null)
              .map(ActivityEntryCoverage::entryId)
              .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
  }

  /** Certifies the ordinary saved DRAFT/REVIEW pair against one archived plan and publication. */
  public VerifiedSlice certifySlice(
      CodeReadingMaterialSet.Packet packet,
      ObjectNode originatingPlan,
      String sliceKey,
      AnalysisRunId owner,
      String jobKey,
      ActivityExplanationResult published) {
    requireSourceOwner(published, owner);
    ActivityReadingPlan.Slice slice = findSlice(packet, originatingPlan, sliceKey);
    PrivateModelJobResultStore results =
        new PrivateModelJobResultStore(journalDirectory, owner, ACTIVITY_PHASE);
    ObjectNode result = results.readReviewedResult(jobKey)
        .orElseThrow(ActivityHistoricalReuseResolver::provenanceInvalid);
    StagePair pair = requireScopedSliceProvenance(packet.packetId(), result, results, owner);
    if (!jobKey.equals(requiredText(result, "jobKey")) || !matchesScopedPacketRequest(slice, pair)) {
      throw provenanceInvalid();
    }
    Set<String> ids = indexedTopLevel(result.path("reviewedActivities"), "activityId").keySet();
    List<ReviewedActivity> activities = published.reviewedActivities().stream()
        .filter(activity -> ids.contains(activity.activityId()))
        .toList();
    Set<String> unexplainedIds =
        indexedTopLevel(result.path("unexplainedActivityEntries"), "entryId").keySet();
    List<UnexplainedActivityEntry> unexplained = published.unexplainedActivityEntries().stream()
        .filter(entry -> packet.packetId().equals(entry.materialId())
            && unexplainedIds.contains(entry.entryId()))
        .toList();
    requireSameTopLevelContent(JSON.valueToTree(activities), result.path("reviewedActivities"),
        "activityId");
    requireSameTopLevelContent(JSON.valueToTree(unexplained), result.path("unexplainedActivityEntries"),
        "entryId");
    return verifiedSlice(slice, activities, unexplained, published.coverage());
  }

  /** Checks a rederived, ledger-authenticated pair against its original final scope and native journal. */
  public VerifiedSlice certifySettledSlice(
      CodeReadingMaterialSet.Packet packet,
      AnalysisRunId originalRun,
      String jobKey,
      ActivityExplainer.RecoveredDraft draft,
      ActivityExplainer.CapturedReview capture,
      ActivityExplanationResult rederived) {
    ObjectNode draftRequest = draft.savedDraftRequest();
    ObjectNode draftInput = requiredObject(draftRequest, "input");
    String sliceKey = requiredText(requiredObject(draftInput, "interpretationScope"), "sliceKey");
    ActivityReadingPlan plan = reopenPlan(packet, draft.savedReadingPlan());
    ActivityReadingPlan.Slice slice = ActivityReadingCoordinator.finalHistoricalSelectionObligations(plan)
        .matchingSlicesByKey().get(sliceKey);
    if (slice == null) throw provenanceInvalid();

    var results = new PrivateModelJobResultStore(journalDirectory, originalRun, ACTIVITY_PHASE);
    ObjectNode saved = results.readReviewedResult(jobKey)
        .orElseThrow(ActivityHistoricalReuseResolver::provenanceInvalid);
    StagePair pair = requireScopedSliceProvenance(packet.packetId(), saved, results, originalRun);
    if (!jobKey.equals(requiredText(saved, "jobKey")) || !matchesScopedPacketRequest(slice, pair)
        || !draftRequest.equals(pair.draft().request())
        || !capture.savedReviewRequest().equals(pair.review().request())
        || !sameSettledResponse(draft.rawDraft(), pair.draft().rawResponse())
        || !sameSettledResponse(capture.rawReview(), pair.review().rawResponse())) {
      throw provenanceInvalid();
    }
    requireSameTopLevelContent(JSON.valueToTree(rederived.reviewedActivities()),
        saved.path("reviewedActivities"), "activityId");
    requireSameTopLevelContent(JSON.valueToTree(rederived.unexplainedActivityEntries()),
        saved.path("unexplainedActivityEntries"), "entryId");
    requireSameTopLevelContent(JSON.valueToTree(rederived.coverage()), saved.path("coverage"), "entryId");
    return verifiedSlice(slice, rederived.reviewedActivities(), rederived.unexplainedActivityEntries(),
        rederived.coverage());
  }

  private boolean sameSettledResponse(ImmutableBytes providerRaw, ImmutableBytes nativeRaw) {
    if (providerRaw.equals(nativeRaw)) return true;
    // Provider capture and the validated native stage retain their own original bytes.
    try {
      return canonicalJson.canonicalizeStrictJson(providerRaw)
          .equals(canonicalJson.canonicalizeStrictJson(nativeRaw));
    } catch (IllegalArgumentException invalidJson) {
      return false;
    }
  }

  /** Binds a separately rederived captured REVIEW to its exact historical DRAFT scope and parent. */
  public VerifiedSlice certifyReopenedSlice(
      CodeReadingMaterialSet.Packet packet,
      ActivityExplainer.RecoveredDraft recovered,
      AnalysisRunId owner,
      ActivityExplanationResult published,
      ActivityExplanationResult rederived) {
    requireSourceOwner(published, owner);
    ObjectNode draftInput = requiredObject(recovered.savedDraftRequest(), "input");
    ActivityReadingPlan.Slice slice = findSlice(
        packet, recovered.savedReadingPlan(),
        requiredText(requiredObject(draftInput, "interpretationScope"), "sliceKey"));
    if (!scopedDraftInput(slice).equals(draftInput)) {
      throw provenanceInvalid();
    }
    requireSameTopLevelContent(
        JSON.valueToTree(rederived.reviewedActivities()),
        JSON.valueToTree(published.reviewedActivities()), "activityId");
    requireSameTopLevelContent(
        JSON.valueToTree(rederived.unexplainedActivityEntries()),
        JSON.valueToTree(published.unexplainedActivityEntries()), "entryId");
    return verifiedSlice(slice, rederived.reviewedActivities(),
        rederived.unexplainedActivityEntries(), rederived.coverage());
  }

  private static ActivityReadingPlan.Slice findSlice(
      CodeReadingMaterialSet.Packet packet, ObjectNode plan, String sliceKey) {
    ActivityReadingPlan.Slice slice = slicesByKey(reopenPlan(packet, plan).slices()).get(sliceKey);
    if (slice == null) {
      throw provenanceInvalid();
    }
    return slice;
  }

  private static ActivityReadingPlan reopenPlan(
      CodeReadingMaterialSet.Packet packet, ObjectNode plan) {
    return ActivityReadingCoordinator.reopenSaved(
        new ActivityMaterialProjector().project(packet, PROJECTION_ONLY_PROFILE), plan);
  }

  private static VerifiedSlice verifiedSlice(
      ActivityReadingPlan.Slice slice,
      List<ReviewedActivity> activities,
      List<UnexplainedActivityEntry> unexplained,
      List<ActivityEntryCoverage> coverage) {
    ActivityReadingPacket input = slice.readingPacket();
    Set<String> entryIds = Set.copyOf(input.entryIds());
    Map<String, String> sourceIds = input.sourceIdsByRef();
    Set<String> accountedFor = new HashSet<>();
    for (ReviewedActivity activity : activities) {
      if (!input.packetId().equals(activity.materialId())
          || !slice.sliceKey().equals(activity.sliceKey())
          || !entryIds.containsAll(activity.entryIds())
          || !activity.originalSourceRefs().equals(sourceIds)) {
        throw provenanceInvalid();
      }
      accountedFor.addAll(activity.entryIds());
    }
    Map<String, String> entryIdsByKey = input.entryIdsByKey();
    for (UnexplainedActivityEntry entry : unexplained) {
      if (!input.packetId().equals(entry.materialId())
          || !entry.entryId().equals(entryIdsByKey.get(entry.entryKey()))
          || !accountedFor.add(entry.entryId())) {
        throw provenanceInvalid();
      }
    }
    if (!accountedFor.equals(entryIds)) {
      throw provenanceInvalid();
    }
    return new VerifiedSlice(slice, activities, unexplained, coverage);
  }

  /**
   * Retains the audited baseline and certified slices. Only an exact current slice request can
   * discharge the corresponding current scope; a same-name older publication remains visible.
   */
  public ActivityExplanationResult aggregate(
      CodeReadingMaterialSet materials,
      ActivityExplanationResult authenticatedBaseline,
      Map<String, ObjectNode> currentPlans,
      List<VerifiedSlice> slices) {
    return aggregate(materials, authenticatedBaseline, currentPlans, slices, CumulativeCoverageBasis.AS_ARCHIVED);
  }

  public enum CumulativeCoverageBasis {
    AS_ARCHIVED,
    EXACT_SETTLED_ACTIVITY_SCOPE,
    EXACT_RETAINED_ACTIVITY_SCOPE
  }

  /** Allows an exact reviewed slice to satisfy an input-size restriction on a new dispatch. */
  public ActivityExplanationResult aggregate(
      CodeReadingMaterialSet materials,
      ActivityExplanationResult authenticatedBaseline,
      Map<String, ObjectNode> currentPlans,
      List<VerifiedSlice> slices,
      boolean allowExactPaidCapacity) {
    return aggregate(materials, authenticatedBaseline, currentPlans, slices,
        allowExactPaidCapacity ? CumulativeCoverageBasis.EXACT_SETTLED_ACTIVITY_SCOPE : CumulativeCoverageBasis.AS_ARCHIVED);
  }

  public ActivityExplanationResult aggregate(
      CodeReadingMaterialSet materials,
      ActivityExplanationResult authenticatedBaseline,
      Map<String, ObjectNode> currentPlans,
      List<VerifiedSlice> slices,
      CumulativeCoverageBasis basis) {
    Objects.requireNonNull(basis, "activity coverage basis");
    List<ActivityPacketCompletion> baselineCompletion = authenticatedBaseline.packetCompletion()
        .orElseThrow(ActivityHistoricalReuseResolver::sourceInvalid);
    ActivityPacketCompletionVerification.requireExactStep05Packets(materials, baselineCompletion);
    ActivityPacketCompletionVerification.requireInternalConsistency(baselineCompletion,
        authenticatedBaseline.reviewedActivities(), authenticatedBaseline.unexplainedActivityEntries());
    Map<String, ActivityPacketCompletion> byPacket = new HashMap<>();
    baselineCompletion.forEach(value -> byPacket.put(value.packetId(), value));
    if (!byPacket.keySet().containsAll(currentPlans.keySet())) {
      throw sourceInvalid();
    }
    Map<String, ReviewedActivity> activities = new HashMap<>();
    Map<String, UnexplainedActivityEntry> unexplained = new HashMap<>();
    authenticatedBaseline.reviewedActivities().forEach(
        activity -> putIdentical(activities, activity.activityId(), activity));
    authenticatedBaseline.unexplainedActivityEntries().forEach(
        entry -> putIdentical(unexplained, entry.entryId(), entry));
    Map<String, List<VerifiedSlice>> byEvidencePacket = new HashMap<>();
    Set<String> affectedPackets = new HashSet<>(currentPlans.keySet());
    Set<String> substantiveGapEntries = new HashSet<>();
    for (VerifiedSlice proof : slices) {
      String packetId = proof.slice.readingPacket().packetId();
      if (!byPacket.containsKey(packetId)) {
        throw sourceInvalid();
      }
      affectedPackets.add(packetId);
      byEvidencePacket.computeIfAbsent(packetId, ignored -> new ArrayList<>()).add(proof);
      proof.activities.forEach(activity -> putIdentical(activities, activity.activityId(), activity));
      proof.unexplained.forEach(entry -> putIdentical(unexplained, entry.entryId(), entry));
      substantiveGapEntries.addAll(proof.substantiveGapEntryIds);
    }
    for (CodeReadingMaterialSet.Packet packet : materials.packets()) {
      ObjectNode plan = currentPlans.get(packet.packetId());
      if (plan != null) {
        byPacket.put(packet.packetId(), cumulativePacketCompletion(
            reopenPlan(packet, plan), byEvidencePacket.getOrDefault(packet.packetId(), List.of()),
            basis));
      }
    }
    List<ActivityPacketCompletion> completions =
        materials.packets().stream().map(packet -> byPacket.get(packet.packetId())).toList();
    List<ReviewedActivity> reviewed = activities.values().stream()
        .sorted(Comparator.comparing(ReviewedActivity::activityId)).toList();
    List<UnexplainedActivityEntry> retainedUnexplained = unexplained.values().stream()
        .sorted(Comparator.comparing(UnexplainedActivityEntry::entryId)).toList();
    Map<String, ActivityEntryCoverage> baselineCoverage = new HashMap<>();
    authenticatedBaseline.coverage().forEach(entry -> baselineCoverage.put(entry.entryId(), entry));
    Map<String, List<ReviewedActivity>> activitiesByEntry = new HashMap<>();
    reviewed.forEach(activity -> activity.entryIds().forEach(entry ->
        activitiesByEntry.computeIfAbsent(entry, ignored -> new ArrayList<>()).add(activity)));
    List<ActivityEntryCoverage> coverage = new ArrayList<>();
    for (CodeReadingMaterialSet.EntryCoverage source : materials.coverage()) {
      ActivityEntryCoverage baseline = baselineCoverage.remove(source.entryId());
      if (baseline == null || !byPacket.keySet().containsAll(source.packetIds())) {
        throw sourceInvalid();
      }
      if (source.packetIds().stream().noneMatch(affectedPackets::contains)) {
        coverage.add(baseline);
      } else {
        coverage.add(cumulativeEntryCoverage(source, baseline, byPacket,
            activitiesByEntry.getOrDefault(source.entryId(), List.of()),
            unexplained.get(source.entryId()), substantiveGapEntries.contains(source.entryId())));
      }
    }
    if (!baselineCoverage.isEmpty() || !materials.coverage().stream()
        .map(CodeReadingMaterialSet.EntryCoverage::entryId)
        .collect(java.util.stream.Collectors.toSet()).containsAll(activitiesByEntry.keySet())) {
      throw sourceInvalid();
    }
    coverage.sort(Comparator.comparing(ActivityEntryCoverage::entryId));
    ActivityPacketCompletionVerification.requireInternalConsistency(
        completions, reviewed, retainedUnexplained);
    return new ActivityExplanationResult(reviewed, coverage, retainedUnexplained, completions, null);
  }

  private ActivityPacketCompletion cumulativePacketCompletion(
      ActivityReadingPlan plan, List<VerifiedSlice> evidence, CumulativeCoverageBasis basis) {
    CodeReadingMaterialSet.Packet packet = plan.materialView().packet();
    List<String> entryIds = entryIdsFor(packet);
    ObjectNode record = plan.toPrivateRecord();
    SavedScopeObligations reopened = savedScopeObligations(plan, record, slicesByKey(plan.slices()));
    ActivityReadingCoordinator.HistoricalSelectionObligations exact =
        ActivityReadingCoordinator.finalHistoricalSelectionObligations(plan);
    List<String> required = exact.requiredSliceKeys();
    List<String> known = ActivityExplainer.knownSliceKeys(plan, record, required);
    Set<String> verifiedKeys = new HashSet<>();
    for (VerifiedSlice proof : evidence) {
      String key = proof.slice.sliceKey();
      if (!verifiedKeys.contains(key)
          && matchesCumulativeScope(exact.matchingSlicesByKey().get(key), proof.slice, basis, canonicalJson)) {
        verifiedKeys.add(key);
      }
    }
    List<ActivityPacketCompletion.IncompleteScope> incomplete = new ArrayList<>();
    for (String issue : reopened.currentOpenScopeIssues()) {
      String sliceKey = ActivityExplainer.scopeKeyForIssue(issue, known);
      if (basis != CumulativeCoverageBasis.AS_ARCHIVED && issue.startsWith("INPUT_CAPACITY_EXCEEDED:")
          && verifiedKeys.contains(sliceKey)) {
        continue;
      }
      incomplete.add(new ActivityPacketCompletion.IncompleteScope(
          sliceKey, ActivityExplainer.entryIdsForScope(plan, record, sliceKey, entryIds), issue));
    }
    List<String> completed = new ArrayList<>();
    for (String sliceKey : required) {
      ActivityReadingPlan.Slice expected = exact.matchingSlicesByKey().get(sliceKey);
      boolean alreadyDocumented = incomplete.stream()
          .anyMatch(scope -> sliceKey.equals(scope.sliceKey()));
      if (!alreadyDocumented && verifiedKeys.contains(sliceKey)) {
        completed.add(sliceKey);
      } else if (!alreadyDocumented) {
        incomplete.add(new ActivityPacketCompletion.IncompleteScope(
            sliceKey, expected == null
                ? ActivityExplainer.entryIdsForScope(plan, record, sliceKey, entryIds)
                : entryIdsForSlice(plan.materialView(), expected),
            "ACTIVITY_SLICE_RESULT_UNEXPLAINED"));
      }
    }
    if (required.isEmpty() && incomplete.isEmpty()) {
      incomplete.add(new ActivityPacketCompletion.IncompleteScope(
          null, entryIds, "READING_SCOPE_NOT_FINALIZED"));
    }
    return new ActivityPacketCompletion(packet.packetId(), entryIds,
        incomplete.isEmpty()
            ? ActivityPacketCompletion.Completion.COMPLETE
            : ActivityPacketCompletion.Completion.INCOMPLETE,
        required, completed, incomplete);
  }

  static boolean matchesCumulativeScope(ActivityReadingPlan.Slice expected, ActivityReadingPlan.Slice paid,
      CumulativeCoverageBasis basis, CanonicalJsonCodec codec) {
    if (paid.equals(expected)) return true;
    if (basis != CumulativeCoverageBasis.EXACT_RETAINED_ACTIVITY_SCOPE || expected == null
        || !expected.sliceKey().equals(paid.sliceKey()) || !expected.entryKeys().equals(paid.entryKeys())
        || !expected.requiredUnitKeys().equals(paid.requiredUnitKeys())
        || !expected.sharedContextUnitKeys().equals(paid.sharedContextUnitKeys())
        || !expected.scope().equals(paid.scope())) return false;
    var current = expected.readingPacket();
    var input = codec.parseCanonical(current.modelInputJson());
    if (input.has("boundaryCalls") || input.has("boundaryCallFields")) return false;
    // Credit only the body actually reviewed. A new encoding cannot confer reviewed status on its extra fields.
    return ActivityReadingCoordinator.compactBoundaryCallRows(current, codec).equals(paid.readingPacket());
  }

  private static ActivityEntryCoverage cumulativeEntryCoverage(
      CodeReadingMaterialSet.EntryCoverage source,
      ActivityEntryCoverage baseline,
      Map<String, ActivityPacketCompletion> byPacket,
      List<ReviewedActivity> activities,
      UnexplainedActivityEntry unexplained,
      boolean additionalSubstantiveGap) {
    if (activities.stream().anyMatch(activity -> !source.packetIds().contains(activity.materialId()))
        || (unexplained != null && !source.packetIds().contains(unexplained.materialId()))) {
      throw sourceInvalid();
    }
    String entryId = source.entryId();
    if (activities.isEmpty()) {
      String reason = unexplained == null ? baseline.reasonCode() : "MODEL_NOT_EXPLAINED";
      return new ActivityEntryCoverage(entryId, "NOT_ANALYZED", List.of(),
          reason == null ? "ACTIVITY_READING_INCOMPLETE" : reason);
    }
    if (unexplained != null && !independentUnexplained(
        byPacket.get(unexplained.materialId()), activities)) {
      // The public contract cannot represent two independent dispositions of this entry.
      // Keep the original published inputs intact and refuse this incompatible cumulative view.
      throw new IllegalArgumentException("ACTIVITY_CUMULATIVE_UNEXPLAINED_CONFLICT");
    }
    boolean incomplete = unexplained != null || source.packetIds().stream().map(byPacket::get)
        .flatMap(packet -> packet.incompleteScopes().stream())
        .anyMatch(scope -> scope.entryIds().contains(entryId));
    boolean substantiveGap = additionalSubstantiveGap
        || "ANALYZED_WITH_GAPS".equals(baseline.disposition()) && baseline.reasonCode() == null
        || source.status() == CodeReadingMaterialSet.CoverageStatus.COLLECTED_WITH_LIMITATIONS;
    return new ActivityEntryCoverage(entryId,
        incomplete || substantiveGap ? "ANALYZED_WITH_GAPS" : "ANALYZED",
        activities.stream().map(ReviewedActivity::activityId).toList(),
        incomplete ? "ACTIVITY_READING_INCOMPLETE" : null);
  }

  private static boolean independentUnexplained(
      ActivityPacketCompletion completion, List<ReviewedActivity> activities) {
    return completion.completedSliceKeys().stream()
        .anyMatch(key -> activities.stream().noneMatch(activity -> key.equals(activity.sliceKey())))
        && activities.stream().allMatch(activity ->
            "CODE_READING_MATERIALS".equals(activity.materialSource())
                && completion.packetId().equals(activity.materialId())
                && activity.sliceKey() != null
                && completion.requiredSliceKeys().contains(activity.sliceKey())
                && (completion.completedSliceKeys().contains(activity.sliceKey())
                    || completion.incompleteScopes().stream().anyMatch(scope ->
                        activity.sliceKey().equals(scope.sliceKey())
                            && scope.entryIds().containsAll(activity.entryIds()))));
  }

  private static <T> void putIdentical(Map<String, T> values, String key, T value) {
    T previous = values.putIfAbsent(key, value);
    if (previous != null && !previous.equals(value)) {
      throw new IllegalArgumentException("ACTIVITY_CUMULATIVE_RESULT_CONFLICT");
    }
  }

  /** A recovered slice is independently rederived and checked against its private result. */
  static void requireRecoveredReview(
      PrivateModelJobResultStore results, String jobKey, ObjectNode rederived) {
    ObjectNode saved =
        results.readReviewedResult(jobKey)
            .orElseThrow(ActivityHistoricalReuseResolver::provenanceInvalid);
    if (!rederived.equals(saved)) {
      throw provenanceInvalid();
    }
  }

  ActivityExplanationResult resolve(
      CodeReadingMaterialSet verifiedMaterials,
      ActivityExplanationResult sourceActivities,
      AnalysisRunId sourceBatchId) {
    try {
      Objects.requireNonNull(verifiedMaterials, "verified Step05 materials");
      Objects.requireNonNull(sourceActivities, "source activities");
      Objects.requireNonNull(sourceBatchId, "source model batch ID");
      requireSourceOwner(sourceActivities, sourceBatchId);

      PrivateModelJobResultStore results =
          new PrivateModelJobResultStore(journalDirectory, sourceBatchId, ACTIVITY_PHASE);
      Map<String, List<ObjectNode>> byMaterial = resultsByMaterial(results.listReviewedResults());
      Map<String, List<ObjectNode>> failuresByMaterial =
          resultsByMaterial(results.listTerminalFailures());
      List<ActivityPacketCompletion> packetCompletion =
          verifiedMaterials.packets().stream()
              .map(
                  packet -> {
                    try {
                      return resolvePacket(
                          packet,
                          sourceActivities,
                          byMaterial.remove(packet.packetId()),
                          failuresByMaterial.remove(packet.packetId()),
                          results,
                          sourceBatchId);
                    } catch (RuntimeException invalid) {
                      throw provenanceInvalid(
                          new IllegalArgumentException(packet.packetId(), invalid));
                    }
                  })
              .toList();
      if (!byMaterial.isEmpty() || !failuresByMaterial.isEmpty()) {
        throw sourceInvalid();
      }
      ActivityPacketCompletionVerification.requireExactStep05Packets(
          verifiedMaterials, packetCompletion);
      ActivityPacketCompletionVerification.requireInternalConsistency(
          packetCompletion,
          sourceActivities.reviewedActivities(),
          sourceActivities.unexplainedActivityEntries());
      return new ActivityExplanationResult(
          sourceActivities.reviewedActivities(),
          sourceActivities.coverage(),
          sourceActivities.unexplainedActivityEntries(),
          packetCompletion,
          sourceActivities.checkpoint());
    } catch (IllegalArgumentException failure) {
      throw failure;
    } catch (RuntimeException failure) {
      throw provenanceInvalid(failure);
    }
  }

  private ActivityPacketCompletion resolvePacket(
      CodeReadingMaterialSet.Packet packet,
      ActivityExplanationResult sourceActivities,
      List<ObjectNode> packetResults,
      List<ObjectNode> packetFailures,
      PrivateModelJobResultStore results,
      AnalysisRunId sourceBatchId) {
    List<String> entryIds = packet.entries().stream().map(value -> value.entryId()).toList();
    packetResults = packetResults == null ? List.of() : packetResults;
    List<ObjectNode> aggregates =
        packetResults.stream()
            .filter(result -> SCOPED_RESULT_SCHEMA.equals(result.path("schemaVersion").asText()))
            .toList();
    if (aggregates.isEmpty()) {
      if (packetFailures != null && !packetFailures.isEmpty()) {
        return resolveFailedScopedPacket(
            packet, sourceActivities, packetResults, packetFailures, results, sourceBatchId);
      }
      if (packetResults.size() != 1) {
        return unknownPacketCompletion(packet.packetId(), entryIds);
      }
      ObjectNode result = packetResults.get(0);
      requireDirectProvenance(packet, result, results, sourceBatchId);
      requireRetainedContent(packet.packetId(), entryIds, sourceActivities, result);
      return new ActivityPacketCompletion(
          packet.packetId(),
          entryIds,
          ActivityPacketCompletion.Completion.COMPLETE,
          List.of(WHOLE_PACKET),
          List.of(WHOLE_PACKET),
          List.of());
    }
    if (aggregates.size() != 1) {
      throw provenanceInvalid();
    }
    return resolveScopedPacket(
        packet, sourceActivities, aggregates.get(0), packetResults, results, sourceBatchId);
  }

  private static ActivityPacketCompletion unknownPacketCompletion(
      String packetId, List<String> entryIds) {
    return new ActivityPacketCompletion(
        packetId,
        entryIds,
        ActivityPacketCompletion.Completion.UNDETERMINED,
        List.of(),
        List.of(),
        List.of(
            new ActivityPacketCompletion.IncompleteScope(
                null, entryIds, UNKNOWN_HISTORICAL_SCOPE)));
  }

  private ActivityPacketCompletion resolveScopedPacket(
      CodeReadingMaterialSet.Packet packet,
      ActivityExplanationResult sourceActivities,
      ObjectNode aggregate,
      List<ObjectNode> packetResults,
      PrivateModelJobResultStore results,
      AnalysisRunId sourceBatchId) {
    ScopedAggregateOrigin origin =
        resolveScopedAggregateOrigin(
            packet.packetId(), aggregate, packetResults, results, sourceBatchId);
    if (DIRECT_RESULT_SCHEMA.equals(origin.aggregate().path("schemaVersion").asText())) {
      requireDirectProvenance(packet, origin.aggregate(), origin.results(), origin.batchId());
      requireRetainedContent(
          packet.packetId(), entryIdsFor(packet), sourceActivities, origin.aggregate());
      return new ActivityPacketCompletion(
          packet.packetId(),
          entryIdsFor(packet),
          ActivityPacketCompletion.Completion.COMPLETE,
          List.of(WHOLE_PACKET),
          List.of(WHOLE_PACKET),
          List.of());
    }
    if (origin.packetResults().stream()
            .filter(result -> SCOPED_RESULT_SCHEMA.equals(result.path("schemaVersion").asText()))
            .count()
        != 1) {
      throw provenanceInvalid();
    }
    List<String> entryIds = packet.entries().stream().map(value -> value.entryId()).toList();
    requireRetainedContent(packet.packetId(), entryIds, sourceActivities, origin.aggregate());

    ActivityMaterialView view =
        new ActivityMaterialProjector().project(packet, PROJECTION_ONLY_PROFILE);
    ObjectNode savedPlan =
        origin
            .results()
            .readActivityReadingPlan(requiredText(origin.aggregate(), "jobKey"))
            .orElseThrow(ActivityHistoricalReuseResolver::provenanceInvalid);
    ActivityReadingPlan plan = ActivityReadingCoordinator.reopenSaved(view, savedPlan);
    return resolveScopedResults(
        packet,
        sourceActivities,
        origin.packetResults(),
        origin.results(),
        origin.batchId(),
        view,
        plan);
  }

  private ActivityPacketCompletion resolveFailedScopedPacket(
      CodeReadingMaterialSet.Packet packet,
      ActivityExplanationResult sourceActivities,
      List<ObjectNode> packetResults,
      List<ObjectNode> packetFailures,
      PrivateModelJobResultStore results,
      AnalysisRunId sourceBatchId) {
    if (packetFailures.size() != 1) {
      throw provenanceInvalid();
    }
    ObjectNode failure = packetFailures.get(0);
    requireOwnedBy(failure, sourceBatchId);
    if (!"activity-job-failure-v1".equals(requiredText(failure, "schemaVersion"))
        || !"FAILED".equals(requiredText(failure, "status"))
        || !packet.packetId().equals(requiredText(failure, "materialId"))) {
      throw provenanceInvalid();
    }
    var savedPlan = results.readActivityReadingPlan(requiredText(failure, "jobKey"));
    if (savedPlan.isEmpty()) {
      for (ObjectNode result : packetResults) {
        requireScopedSliceProvenance(packet.packetId(), result, results, sourceBatchId);
      }
      requireRetainedSliceActivities(packet.packetId(), sourceActivities, packetResults);
      List<String> entryIds = packet.entries().stream().map(value -> value.entryId()).toList();
      return new ActivityPacketCompletion(
          packet.packetId(),
          entryIds,
          ActivityPacketCompletion.Completion.INCOMPLETE,
          List.of(),
          List.of(),
          List.of(
              new ActivityPacketCompletion.IncompleteScope(
                  null, entryIds, requiredText(failure, "reasonCode"))));
    }
    ActivityMaterialView view =
        new ActivityMaterialProjector().project(packet, PROJECTION_ONLY_PROFILE);
    ActivityReadingPlan plan = ActivityReadingCoordinator.reopenSaved(view, savedPlan.get());
    return resolveScopedResults(
        packet, sourceActivities, packetResults, results, sourceBatchId, view, plan);
  }

  private ActivityPacketCompletion resolveScopedResults(
      CodeReadingMaterialSet.Packet packet,
      ActivityExplanationResult sourceActivities,
      List<ObjectNode> packetResults,
      PrivateModelJobResultStore results,
      AnalysisRunId sourceBatchId,
      ActivityMaterialView view,
      ActivityReadingPlan plan) {
    List<String> entryIds = packet.entries().stream().map(value -> value.entryId()).toList();
    ObjectNode planRecord = plan.toPrivateRecord();
    Map<String, ActivityReadingPlan.Slice> slicesByKey = slicesByKey(plan.slices());
    SavedScopeObligations obligations = savedScopeObligations(plan, planRecord, slicesByKey);
    List<String> requiredSliceKeys = obligations.requiredSliceKeys();

    Map<String, StagePair> pairsBySlice = new HashMap<>();
    for (ObjectNode result : packetResults) {
      if (SCOPED_RESULT_SCHEMA.equals(result.path("schemaVersion").asText())) {
        continue;
      }
      StagePair pair =
          requireScopedSliceProvenance(packet.packetId(), result, results, sourceBatchId);
      ActivityReadingPlan.Slice slice = matchingSlice(plan.slices(), pair);
      if (pairsBySlice.put(slice.sliceKey(), pair) != null) {
        throw provenanceInvalid();
      }
    }
    requireRetainedSliceActivities(packet.packetId(), sourceActivities, packetResults);

    List<ActivityPacketCompletion.IncompleteScope> incompleteScopes = new ArrayList<>();
    List<String> knownSliceKeys =
        ActivityExplainer.knownSliceKeys(plan, planRecord, requiredSliceKeys);
    for (String issue : obligations.currentOpenScopeIssues()) {
      String sliceKey = ActivityExplainer.scopeKeyForIssue(issue, knownSliceKeys);
      incompleteScopes.add(
          new ActivityPacketCompletion.IncompleteScope(
              sliceKey,
              ActivityExplainer.entryIdsForScope(plan, planRecord, sliceKey, entryIds),
              issue));
    }
    List<String> completedSliceKeys = new ArrayList<>();
    for (String sliceKey : requiredSliceKeys) {
      ActivityReadingPlan.Slice slice = obligations.requiredSlicesByKey().get(sliceKey);
      if (pairsBySlice.containsKey(sliceKey)
          && slice != null
          && hasSemanticSliceResult(slice, sourceActivities, view)) {
        completedSliceKeys.add(sliceKey);
      } else {
        incompleteScopes.add(
            new ActivityPacketCompletion.IncompleteScope(
                sliceKey,
                slice == null ? entryIds : entryIdsForSlice(view, slice),
                "ACTIVITY_SLICE_RESULT_UNEXPLAINED"));
      }
    }
    if (requiredSliceKeys.isEmpty() && incompleteScopes.isEmpty()) {
      incompleteScopes.add(
          new ActivityPacketCompletion.IncompleteScope(
              null, entryIds, "READING_SCOPE_NOT_FINALIZED"));
    }
    ActivityPacketCompletion.Completion completion =
        incompleteScopes.isEmpty()
                && completedSliceKeys.containsAll(requiredSliceKeys)
                && !requiredSliceKeys.isEmpty()
            ? ActivityPacketCompletion.Completion.COMPLETE
            : ActivityPacketCompletion.Completion.INCOMPLETE;
    return new ActivityPacketCompletion(
        packet.packetId(),
        entryIds,
        completion,
        requiredSliceKeys,
        completedSliceKeys,
        incompleteScopes);
  }

  private static SavedScopeObligations savedScopeObligations(
      ActivityReadingPlan plan,
      ObjectNode planRecord,
      Map<String, ActivityReadingPlan.Slice> slicesByKey) {
    String schemaVersion = requiredText(planRecord, "schemaVersion");
    if ("activity-reading-plan-v2".equals(schemaVersion)) {
      List<String> requiredSliceKeys = requiredStrings(planRecord.path("finalSliceKeys"));
      List<String> currentIssues = requiredStrings(planRecord.path("currentOpenScopeIssues"));
      requireUnavailableFinalScopesExplained(
          requiredSliceKeys, slicesByKey.keySet(), currentIssues);
      Map<String, ActivityReadingPlan.Slice> requiredSlices = new LinkedHashMap<>();
      for (String sliceKey : requiredSliceKeys) {
        ActivityReadingPlan.Slice slice = slicesByKey.get(sliceKey);
        if (slice != null) {
          requiredSlices.put(sliceKey, slice);
        }
      }
      return new SavedScopeObligations(requiredSliceKeys, requiredSlices, currentIssues);
    }
    if (!"activity-reading-plan-v1".equals(schemaVersion)) {
      throw provenanceInvalid();
    }
    ActivityReadingCoordinator.HistoricalSelectionObligations finalScopes =
        ActivityReadingCoordinator.finalHistoricalSelectionObligations(plan);
    int totalPages = planRecord.path("totalNavigationPages").intValue();
    int remainingPages = planRecord.path("remainingNavigationPages").intValue();
    List<String> currentIssues =
        remainingPages == 0
            ? List.of()
            : List.of(
                "READING_NAVIGATION_INCOMPLETE:"
                    + (totalPages - remainingPages)
                    + "/"
                    + totalPages);
    return new SavedScopeObligations(
        finalScopes.requiredSliceKeys(), finalScopes.matchingSlicesByKey(), currentIssues);
  }

  static List<String> requireUnavailableFinalScopesExplained(
      List<String> finalSliceKeys, Set<String> availableSliceKeys, List<String> currentIssues) {
    List<String> missing =
        finalSliceKeys.stream().filter(key -> !availableSliceKeys.contains(key)).toList();
    for (String key : missing) {
      if (currentIssues.stream()
          .noneMatch(
              issue ->
                  issue.equals("READING_INCOMPLETE:" + key)
                      || issue.startsWith("INPUT_CAPACITY_EXCEEDED:" + key + ":"))) {
        throw provenanceInvalid();
      }
    }
    return missing;
  }

  private ScopedAggregateOrigin resolveScopedAggregateOrigin(
      String packetId,
      ObjectNode aggregate,
      List<ObjectNode> packetResults,
      PrivateModelJobResultStore results,
      AnalysisRunId sourceBatchId) {
    requireScopedAggregateRecord(packetId, aggregate);
    requireOwnedBy(aggregate, sourceBatchId);
    ObjectNode origin = aggregate;
    List<ObjectNode> originPacketResults = packetResults;
    PrivateModelJobResultStore originResults = results;
    Set<AnalysisRunId> visitedBatches = new HashSet<>();
    AnalysisRunId currentBatch = sourceBatchId;
    while (!origin.path("reusedFromModelBatchId").isNull()) {
      if (!visitedBatches.add(currentBatch)) {
        throw provenanceInvalid();
      }
      AnalysisRunId predecessorBatch = reusedFromBatch(origin);
      if (visitedBatches.contains(predecessorBatch)) {
        throw provenanceInvalid();
      }
      PrivateModelJobResultStore predecessorResults =
          new PrivateModelJobResultStore(journalDirectory, predecessorBatch, ACTIVITY_PHASE);
      ObjectNode predecessor =
          predecessorResults
              .readReviewedResult(requiredText(origin, "jobKey"))
              .orElseThrow(ActivityHistoricalReuseResolver::provenanceInvalid);
      requireOwnedBy(predecessor, predecessorBatch);
      if (DIRECT_RESULT_SCHEMA.equals(predecessor.path("schemaVersion").asText())) {
        requireDirectRecord(packetId, predecessor);
        requireSameReusedDirectAsAggregate(origin, predecessor);
      } else {
        requireScopedAggregateRecord(packetId, predecessor);
        requireSameReusedResult(origin, predecessor);
      }
      originPacketResults =
          resultsForPacket(predecessorResults.listReviewedResults(), packetId, predecessor);
      origin = predecessor;
      originResults = predecessorResults;
      currentBatch = predecessorBatch;
      if (DIRECT_RESULT_SCHEMA.equals(origin.path("schemaVersion").asText())) {
        break;
      }
    }
    if (!visitedBatches.add(currentBatch)) {
      throw provenanceInvalid();
    }
    return new ScopedAggregateOrigin(origin, originPacketResults, originResults, currentBatch);
  }

  private static List<ObjectNode> resultsForPacket(
      List<ObjectNode> results, String packetId, ObjectNode expectedAggregate) {
    List<ObjectNode> packetResults =
        results.stream()
            .filter(result -> packetId.equals(requiredText(result, "materialId")))
            .toList();
    if (packetResults.stream().noneMatch(result -> result.equals(expectedAggregate))) {
      throw provenanceInvalid();
    }
    return packetResults;
  }

  private static void requireScopedAggregateRecord(String packetId, ObjectNode result) {
    if (!SCOPED_RESULT_SCHEMA.equals(requiredText(result, "schemaVersion"))
        || !"COMPLETED".equals(requiredText(result, "status"))
        || !ACTIVITY_PHASE.equals(requiredText(result, "phase"))
        || !packetId.equals(requiredText(result, "materialId"))
        || !SCOPED_PIPELINE.equals(requiredText(result, "pipeline"))
        || !READING_PLAN.equals(requiredText(result, "readingPlan"))
        || (!result.path("reusedFromModelBatchId").isNull()
            && !result.path("reusedFromModelBatchId").isTextual())) {
      throw provenanceInvalid();
    }
    requiredText(result, "runId");
    requiredText(result, "jobKey");
    requiredText(result, "inputFingerprint");
    requiredText(result, "providerBindingKey");
    requiredText(result, "quotaScope");
    requiredObject(result, "runtimeIdentity");
    requireArray(result, "reviewedActivities");
    requireArray(result, "coverage");
    requireArray(result, "unexplainedActivityEntries");
  }

  private StagePair requireScopedSliceProvenance(
      String packetId,
      ObjectNode result,
      PrivateModelJobResultStore results,
      AnalysisRunId sourceBatchId) {
    requireDirectRecord(packetId, result);
    requireOwnedBy(result, sourceBatchId);
    if (!result.path("reusedFromModelBatchId").isNull()) {
      throw provenanceInvalid();
    }
    String jobKey = requiredText(result, "jobKey");
    String providerBindingKey = requiredText(result, "providerBindingKey");
    String quotaScope = requiredText(result, "quotaScope");
    ObjectNode runtimeIdentity = requiredObject(result, "runtimeIdentity");
    StageProvenance draft =
        requireDirectStage(
            results,
            jobKey,
            "DRAFT",
            "ACTIVITY_DRAFT",
            providerBindingKey,
            quotaScope,
            runtimeIdentity);
    StageProvenance review =
        requireDirectStage(
            results,
            jobKey,
            "REVIEW",
            "ACTIVITY_REVIEW",
            providerBindingKey,
            quotaScope,
            runtimeIdentity);
    if (!result.path("draft").equals(draft.success().path("response"))
        || !result.path("review").equals(review.success().path("response"))) {
      throw provenanceInvalid();
    }
    return new StagePair(draft, review);
  }

  private boolean matchesScopedPacketRequest(ActivityReadingPlan.Slice slice, StagePair pair) {
    ObjectNode expectedDraftInput = scopedDraftInput(slice);
    ObjectNode draftInput = requiredObject(pair.draft().request(), "input");
    ObjectNode reviewInput = requiredObject(pair.review().request(), "input");
    if (draftInput.size() == 1
        && draftInput.has("readingPacket")
        && reviewInput.size() == 3
        && reviewInput.has("readingPacket")
        && reviewInput.has("actualDraft")
        && reviewInput.path("missingEntryKeys").isArray()) {
      // Earlier scoped jobs used the saved reading packet itself as the scope identity.
      // The caller still requires exactly one matching slice in the verified reading plan.
      return expectedDraftInput.path("readingPacket").equals(draftInput.path("readingPacket"))
          && draftInput.path("readingPacket").equals(reviewInput.path("readingPacket"))
          && pair.draft().success().path("response").equals(reviewInput.path("actualDraft"));
    }
    return expectedDraftInput.equals(draftInput)
        && expectedDraftInput.path("readingPacket").equals(reviewInput.path("readingPacket"))
        && expectedDraftInput
            .path("interpretationScope")
            .equals(reviewInput.path("interpretationScope"))
        && pair.draft().success().path("response").equals(reviewInput.path("actualDraft"));
  }

  private ObjectNode scopedDraftInput(ActivityReadingPlan.Slice slice) {
    ObjectNode expected = JSON.createObjectNode();
    expected.set(
        "readingPacket", canonicalJson.parseCanonical(slice.readingPacket().modelInputJson()));
    expected.putObject("interpretationScope")
        .put("sliceKey", slice.sliceKey())
        .put("scope", slice.scope());
    return expected;
  }

  private ActivityReadingPlan.Slice matchingSlice(
      List<ActivityReadingPlan.Slice> slices, StagePair pair) {
    List<ActivityReadingPlan.Slice> matches =
        slices.stream().filter(slice -> matchesScopedPacketRequest(slice, pair)).toList();
    if (matches.size() != 1) {
      throw provenanceInvalid();
    }
    return matches.get(0);
  }

  private static Map<String, ActivityReadingPlan.Slice> slicesByKey(
      List<ActivityReadingPlan.Slice> slices) {
    Map<String, ActivityReadingPlan.Slice> byKey = new LinkedHashMap<>();
    for (ActivityReadingPlan.Slice slice : slices) {
      if (byKey.put(slice.sliceKey(), slice) != null) {
        throw provenanceInvalid();
      }
    }
    return byKey;
  }

  private static List<String> requiredStrings(JsonNode values) {
    if (!values.isArray()) {
      throw provenanceInvalid();
    }
    List<String> result = new ArrayList<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || value.textValue().isBlank()) {
        throw provenanceInvalid();
      }
      result.add(value.textValue());
    }
    if (new HashSet<>(result).size() != result.size()) {
      throw provenanceInvalid();
    }
    return List.copyOf(result);
  }

  private static boolean hasSemanticSliceResult(
      ActivityReadingPlan.Slice slice,
      ActivityExplanationResult sourceActivities,
      ActivityMaterialView view) {
    List<String> entryIds = entryIdsForSlice(view, slice);
    return sourceActivities.reviewedActivities().stream()
            .anyMatch(
                activity ->
                    slice.sliceKey().equals(activity.sliceKey())
                        && view.packet().packetId().equals(activity.materialId()))
        || sourceActivities.unexplainedActivityEntries().stream()
            .anyMatch(
                entry ->
                    view.packet().packetId().equals(entry.materialId())
                        && entryIds.contains(entry.entryId()));
  }

  private static List<String> entryIdsForSlice(
      ActivityMaterialView view, ActivityReadingPlan.Slice slice) {
    Set<String> entryKeys = Set.copyOf(slice.entryKeys());
    return view.packet().entries().stream()
        .map(entry -> entry.entryId())
        .filter(entryId -> entryKeys.contains(view.entryKeysById().get(entryId)))
        .toList();
  }

  private void requireDirectProvenance(
      CodeReadingMaterialSet.Packet packet,
      ObjectNode result,
      PrivateModelJobResultStore results,
      AnalysisRunId sourceBatchId) {
    String packetId = packet.packetId();
    requireDirectRecord(packetId, result);
    requireOwnedBy(result, sourceBatchId);
    ObjectNode origin = result;
    PrivateModelJobResultStore originResults = results;
    Set<AnalysisRunId> visitedBatches = new HashSet<>();
    AnalysisRunId currentBatch = sourceBatchId;
    while (!origin.path("reusedFromModelBatchId").isNull()) {
      if (!visitedBatches.add(currentBatch)) {
        throw provenanceInvalid();
      }
      AnalysisRunId predecessorBatch = reusedFromBatch(origin);
      if (visitedBatches.contains(predecessorBatch)) {
        throw provenanceInvalid();
      }
      PrivateModelJobResultStore predecessorResults =
          new PrivateModelJobResultStore(journalDirectory, predecessorBatch, ACTIVITY_PHASE);
      ObjectNode predecessor =
          predecessorResults
              .readReviewedResult(requiredText(origin, "jobKey"))
              .orElseThrow(ActivityHistoricalReuseResolver::provenanceInvalid);
      requireOwnedBy(predecessor, predecessorBatch);
      requireDirectRecord(packetId, predecessor);
      requireSameReusedResult(origin, predecessor);
      origin = predecessor;
      originResults = predecessorResults;
      currentBatch = predecessorBatch;
    }
    if (!visitedBatches.add(currentBatch)) {
      throw provenanceInvalid();
    }

    String jobKey = requiredText(origin, "jobKey");
    String providerBindingKey = requiredText(origin, "providerBindingKey");
    String quotaScope = requiredText(origin, "quotaScope");
    ObjectNode runtimeIdentity = requiredObject(origin, "runtimeIdentity");
    StageProvenance draft =
        requireDirectStage(
            originResults,
            jobKey,
            "DRAFT",
            "ACTIVITY_DRAFT",
            providerBindingKey,
            quotaScope,
            runtimeIdentity);
    StageProvenance review =
        requireDirectStage(
            originResults,
            jobKey,
            "REVIEW",
            "ACTIVITY_REVIEW",
            providerBindingKey,
            quotaScope,
            runtimeIdentity);
    if (!origin.path("draft").equals(draft.success().path("response"))
        || !origin.path("review").equals(review.success().path("response"))) {
      throw provenanceInvalid();
    }
    requireDirectPacketRequest(packet, draft.request(), review.request(), draft.success());
  }

  private static void requireDirectRecord(String packetId, ObjectNode result) {
    if (!DIRECT_RESULT_SCHEMA.equals(requiredText(result, "schemaVersion"))
        || !"COMPLETED".equals(requiredText(result, "status"))
        || !ACTIVITY_PHASE.equals(requiredText(result, "phase"))
        || !packetId.equals(requiredText(result, "materialId"))
        || !DIRECT_PIPELINE.equals(requiredText(result, "pipeline"))
        || (!result.path("reusedFromModelBatchId").isNull()
            && !result.path("reusedFromModelBatchId").isTextual())
        || !requiredStageSuccesses(result)) {
      throw provenanceInvalid();
    }
    requiredText(result, "runId");
    requiredText(result, "jobKey");
    requiredText(result, "inputFingerprint");
    requiredText(result, "providerBindingKey");
    requiredText(result, "quotaScope");
    requiredObject(result, "runtimeIdentity");
    requiredObject(result, "draft");
    requiredObject(result, "review");
    requireArray(result, "reviewedActivities");
    requireArray(result, "coverage");
    requireArray(result, "unexplainedActivityEntries");
  }

  private static void requireOwnedBy(ObjectNode result, AnalysisRunId batch) {
    if (!batch.value().equals(requiredText(result, "runId"))) {
      throw provenanceInvalid();
    }
  }

  private static AnalysisRunId reusedFromBatch(ObjectNode result) {
    try {
      return AnalysisRunId.parse(requiredText(result, "reusedFromModelBatchId"));
    } catch (IllegalArgumentException invalid) {
      throw provenanceInvalid(invalid);
    }
  }

  private static void requireSameReusedResult(ObjectNode child, ObjectNode predecessor) {
    ObjectNode expected = child.deepCopy();
    ObjectNode actual = predecessor.deepCopy();
    expected.remove("runId");
    expected.remove("reusedFromModelBatchId");
    actual.remove("runId");
    actual.remove("reusedFromModelBatchId");
    if (!expected.equals(actual)) {
      throw provenanceInvalid();
    }
  }

  private static void requireSameReusedDirectAsAggregate(ObjectNode aggregate, ObjectNode direct) {
    ObjectNode expected = aggregate.deepCopy();
    ObjectNode actual = direct.deepCopy();
    expected.remove("runId");
    expected.remove("reusedFromModelBatchId");
    expected.remove("schemaVersion");
    expected.remove("pipeline");
    expected.remove("readingPlan");
    actual.remove("runId");
    actual.remove("reusedFromModelBatchId");
    actual.remove("schemaVersion");
    actual.remove("pipeline");
    actual.remove("readingPlan");
    actual.remove("draft");
    actual.remove("review");
    actual.remove("stageSuccesses");
    if (!expected.equals(actual)) {
      throw provenanceInvalid();
    }
  }

  private static List<String> entryIdsFor(CodeReadingMaterialSet.Packet packet) {
    return packet.entries().stream().map(value -> value.entryId()).toList();
  }

  private StageProvenance requireDirectStage(
      PrivateModelJobResultStore results,
      String jobKey,
      String stageKey,
      String taskKind,
      String providerBindingKey,
      String quotaScope,
      ObjectNode expectedRuntimeIdentity) {
    ObjectNode success =
        results
            .readStageSuccess(jobKey, stageKey)
            .orElseThrow(ActivityHistoricalReuseResolver::provenanceInvalid);
    int attemptOrdinal = positiveInt(success, "attemptOrdinal");
    if (!"model-job-stage-success-v1".equals(requiredText(success, "schemaVersion"))
        || !"SUCCESS".equals(requiredText(success, "status"))
        || !jobKey.equals(requiredText(success, "jobKey"))
        || !stageKey.equals(requiredText(success, "stageKey"))
        || requiredText(success, "stageFingerprint").isBlank()
        || !(success.path("response") instanceof ObjectNode response)
        || !(success.path("runtimeIdentity") instanceof ObjectNode runtimeIdentity)) {
      throw provenanceInvalid();
    }
    if (expectedRuntimeIdentity != null && !expectedRuntimeIdentity.equals(runtimeIdentity)) {
      throw provenanceInvalid();
    }
    ObjectNode request = requiredAttempt(results, jobKey, stageKey, attemptOrdinal, "request");
    ObjectNode started = requiredAttempt(results, jobKey, stageKey, attemptOrdinal, "started");
    ObjectNode responseEvent =
        requiredAttempt(results, jobKey, stageKey, attemptOrdinal, "response");
    ObjectNode validation =
        requiredAttempt(results, jobKey, stageKey, attemptOrdinal, "validation");
    ObjectNode outcome = requiredAttempt(results, jobKey, stageKey, attemptOrdinal, "outcome");
    requireAttemptIdentity(request, jobKey, stageKey, attemptOrdinal);
    requireAttemptIdentity(started, jobKey, stageKey, attemptOrdinal);
    requireAttemptIdentity(responseEvent, jobKey, stageKey, attemptOrdinal);
    requireAttemptIdentity(validation, jobKey, stageKey, attemptOrdinal);
    requireAttemptIdentity(outcome, jobKey, stageKey, attemptOrdinal);
    ImmutableBytes rawResponse = responseBytes(responseEvent);
    if (!"model-job-stage-request-v1".equals(requiredText(request, "schemaVersion"))
        || !"model-job-stage-started-v1".equals(requiredText(started, "schemaVersion"))
        || !"model-job-stage-response-v1".equals(requiredText(responseEvent, "schemaVersion"))
        || !"model-job-stage-validation-v1".equals(requiredText(validation, "schemaVersion"))
        || !"model-job-stage-outcome-v1".equals(requiredText(outcome, "schemaVersion"))
        || !success
            .path("stageFingerprint")
            .asText()
            .equals(requiredText(request, "stageFingerprint"))
        || !taskKind.equals(requiredText(request, "taskKind"))
        || !providerBindingKey.equals(requiredText(request, "providerBindingKey"))
        || !quotaScope.equals(requiredText(request, "quotaScope"))
        || !"STARTED".equals(requiredText(started, "status"))
        || !started.path("requestStarted").asBoolean(false)
        || !"VALIDATED".equals(requiredText(validation, "status"))
        || !"SUCCESS".equals(requiredText(outcome, "status"))
        || !outcome.path("requestStarted").asBoolean(false)
        || !outcome.path("requestEnded").asBoolean(false)
        || !response.equals(responseFrom(rawResponse))
        || !runtimeIdentity.equals(requiredObject(responseEvent, "runtimeIdentity"))) {
      throw provenanceInvalid();
    }
    return new StageProvenance(success, request, rawResponse);
  }

  private void requireDirectPacketRequest(
      CodeReadingMaterialSet.Packet packet,
      ObjectNode draftRequest,
      ObjectNode reviewRequest,
      ObjectNode draftSuccess) {
    ActivityMaterialProjector projector = new ActivityMaterialProjector();
    ActivityReadingPacket readingPacket =
        projector.materialize(projector.project(packet, PROJECTION_ONLY_PROFILE));
    ObjectNode expectedDraftInput = JSON.createObjectNode();
    expectedDraftInput.set(
        "readingPacket", canonicalJson.parseCanonical(readingPacket.modelInputJson()));
    ObjectNode draftInput = requiredObject(draftRequest, "input");
    ObjectNode reviewInput = requiredObject(reviewRequest, "input");
    if (!expectedDraftInput.equals(draftInput)
        || !expectedDraftInput.path("readingPacket").equals(reviewInput.path("readingPacket"))
        || !draftSuccess.path("response").equals(reviewInput.path("actualDraft"))) {
      throw provenanceInvalid();
    }
  }

  private static ObjectNode requiredAttempt(
      PrivateModelJobResultStore results,
      String jobKey,
      String stageKey,
      int attemptOrdinal,
      String recordName) {
    return results
        .readStageAttemptRecord(jobKey, stageKey, attemptOrdinal, recordName)
        .orElseThrow(ActivityHistoricalReuseResolver::provenanceInvalid);
  }

  private static void requireAttemptIdentity(
      ObjectNode value, String jobKey, String stageKey, int attemptOrdinal) {
    if (!jobKey.equals(requiredText(value, "jobKey"))
        || !stageKey.equals(requiredText(value, "stageKey"))
        || positiveInt(value, "attemptOrdinal") != attemptOrdinal) {
      throw provenanceInvalid();
    }
  }

  private void requireRetainedContent(
      String packetId,
      List<String> entryIds,
      ActivityExplanationResult sourceActivities,
      ObjectNode result) {
    List<ReviewedActivity> reviewed =
        sourceActivities.reviewedActivities().stream()
            .filter(activity -> packetId.equals(activity.materialId()))
            .toList();
    List<ActivityEntryCoverage> coverage =
        sourceActivities.coverage().stream()
            .filter(value -> entryIds.contains(value.entryId()))
            .toList();
    List<UnexplainedActivityEntry> unexplained =
        sourceActivities.unexplainedActivityEntries().stream()
            .filter(value -> packetId.equals(value.materialId()))
            .toList();
    requireSameTopLevelContent(
        JSON.valueToTree(reviewed), result.path("reviewedActivities"), "activityId");
    requireSameTopLevelContent(JSON.valueToTree(coverage), result.path("coverage"), "entryId");
    requireSameTopLevelContent(
        JSON.valueToTree(unexplained), result.path("unexplainedActivityEntries"), "entryId");
  }

  private static void requireRetainedSliceActivities(
      String packetId, ActivityExplanationResult sourceActivities, List<ObjectNode> packetResults) {
    var sliceActivities = JSON.createArrayNode();
    for (ObjectNode result : packetResults) {
      if (DIRECT_RESULT_SCHEMA.equals(result.path("schemaVersion").asText())) {
        requireArray(result, "reviewedActivities");
        result.path("reviewedActivities").forEach(sliceActivities::add);
      }
    }
    List<ReviewedActivity> retained =
        sourceActivities.reviewedActivities().stream()
            .filter(activity -> packetId.equals(activity.materialId()))
            .toList();
    requireSameTopLevelContent(JSON.valueToTree(retained), sliceActivities, "activityId");
  }

  private static void requireSameTopLevelContent(
      JsonNode expected, JsonNode actual, String identityField) {
    if (!indexedTopLevel(expected, identityField).equals(indexedTopLevel(actual, identityField))) {
      throw provenanceInvalid();
    }
  }

  private static Map<String, JsonNode> indexedTopLevel(JsonNode values, String identityField) {
    if (!values.isArray()) {
      throw provenanceInvalid();
    }
    Map<String, JsonNode> byIdentity = new LinkedHashMap<>();
    for (JsonNode value : values) {
      if (!(value instanceof ObjectNode object)) {
        throw provenanceInvalid();
      }
      String identity = requiredText(object, identityField);
      if (byIdentity.put(identity, value) != null) {
        throw provenanceInvalid();
      }
    }
    return byIdentity;
  }

  private static Map<String, List<ObjectNode>> resultsByMaterial(List<ObjectNode> results) {
    Map<String, List<ObjectNode>> byMaterial = new HashMap<>();
    for (ObjectNode result : results) {
      String materialId = requiredText(result, "materialId");
      byMaterial.computeIfAbsent(materialId, ignored -> new ArrayList<>()).add(result);
    }
    return byMaterial;
  }

  private static void requireSourceOwner(
      ActivityExplanationResult sourceActivities, AnalysisRunId sourceBatchId) {
    if (sourceActivities.checkpoint() == null
        || !sourceBatchId.equals(sourceActivities.checkpoint().address().runId())) {
      throw sourceInvalid();
    }
  }

  private static boolean requiredStageSuccesses(ObjectNode result) {
    if (!(result.path("stageSuccesses") instanceof ObjectNode successes)) {
      return false;
    }
    java.util.Set<String> fields = new java.util.HashSet<>();
    successes.fieldNames().forEachRemaining(fields::add);
    return fields.equals(java.util.Set.of("DRAFT", "REVIEW"))
        && "DRAFT/success.json".equals(requiredText(successes, "DRAFT"))
        && "REVIEW/success.json".equals(requiredText(successes, "REVIEW"));
  }

  private static ImmutableBytes responseBytes(ObjectNode responseEvent) {
    try {
      return ImmutableBytes.copyOf(Base64.getDecoder().decode(requiredText(responseEvent, "responseBase64")));
    } catch (IllegalArgumentException invalid) {
      throw provenanceInvalid(invalid);
    }
  }

  private JsonNode responseFrom(ImmutableBytes rawResponse) {
    try {
      return canonicalJson.parseCanonical(rawResponse);
    } catch (IllegalArgumentException invalid) {
      throw provenanceInvalid(invalid);
    }
  }

  private static ObjectNode requiredObject(ObjectNode value, String field) {
    if (!(value.path(field) instanceof ObjectNode object)) {
      throw provenanceInvalid();
    }
    return object;
  }

  private static void requireArray(ObjectNode value, String field) {
    if (!value.path(field).isArray()) {
      throw provenanceInvalid();
    }
  }

  private static String requiredText(ObjectNode value, String field) {
    JsonNode node = value.path(field);
    if (!node.isTextual() || node.textValue().isBlank()) {
      throw provenanceInvalid();
    }
    return node.textValue();
  }

  private static int positiveInt(ObjectNode value, String field) {
    JsonNode node = value.path(field);
    if (!node.canConvertToInt() || !node.isIntegralNumber() || node.intValue() < 1) {
      throw provenanceInvalid();
    }
    return node.intValue();
  }

  private static IllegalArgumentException sourceInvalid() {
    return new IllegalArgumentException("ACTIVITY_HISTORICAL_REUSE_SOURCE_INVALID");
  }

  private static IllegalArgumentException provenanceInvalid() {
    return new IllegalArgumentException("ACTIVITY_HISTORICAL_REUSE_PROVENANCE_INVALID");
  }

  private static IllegalArgumentException provenanceInvalid(Throwable cause) {
    return new IllegalArgumentException("ACTIVITY_HISTORICAL_REUSE_PROVENANCE_INVALID", cause);
  }

  private record StageProvenance(ObjectNode success, ObjectNode request, ImmutableBytes rawResponse) {}

  private record StagePair(StageProvenance draft, StageProvenance review) {}

  private record SavedScopeObligations(
      List<String> requiredSliceKeys,
      Map<String, ActivityReadingPlan.Slice> requiredSlicesByKey,
      List<String> currentOpenScopeIssues) {
    private SavedScopeObligations {
      requiredSliceKeys = List.copyOf(requiredSliceKeys);
      requiredSlicesByKey = Map.copyOf(requiredSlicesByKey);
      currentOpenScopeIssues = List.copyOf(currentOpenScopeIssues);
    }
  }

  private record ScopedAggregateOrigin(
      ObjectNode aggregate,
      List<ObjectNode> packetResults,
      PrivateModelJobResultStore results,
      AnalysisRunId batchId) {}
}
