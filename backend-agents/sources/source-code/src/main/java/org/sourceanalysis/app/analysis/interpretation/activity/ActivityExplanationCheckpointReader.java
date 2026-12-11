package org.sourceanalysis.app.analysis.interpretation.activity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.sourceanalysis.app.analysis.interpretation.BusinessReadingPublicationContract;

import java.util.Set;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;

/** Fresh-reopens the reviewed local activities saved before process reconstruction. */
public final class ActivityExplanationCheckpointReader {

  private static final String COVERAGE_FILE = "activity-coverage.json";
  private static final String COVERAGE_TYPE = "FLOW_INTERPRETATION_ACTIVITY_COVERAGE";
  private static final String COVERAGE_SCHEMA = "flow-interpretation-activity-coverage-v2";
  private static final String STEP05_COVERAGE_SCHEMA = "flow-interpretation-activity-coverage-v3";
  private static final String CURRENT_STEP05_COVERAGE_SCHEMA =
      "flow-interpretation-activity-coverage-v4";
  private static final String EXPLANATIONS_FILE = "activity-explanations.jsonl";
  private static final String EXPLANATIONS_TYPE = "FLOW_INTERPRETATION_ACTIVITY_EXPLANATIONS";
  private static final String EXPLANATIONS_SCHEMA = "flow-interpretation-activity-explanations-v1";
  private static final String STEP05_EXPLANATIONS_SCHEMA =
      "flow-interpretation-activity-explanations-v2";
  private static final Set<String> COVERAGE_FIELDS =
      Set.of(
          "artifactId",
          "artifactType",
          "entryCoverage",
          "schemaVersion",
          "semanticDeliveryStatus",
          "unexplainedActivityEntries");
  private static final Set<String> CURRENT_COVERAGE_FIELDS =
      Set.of(
          "artifactId",
          "artifactType",
          "entryCoverage",
          "packetCompletion",
          "schemaVersion",
          "semanticDeliveryStatus",
          "unexplainedActivityEntries");
  private static final Set<String> ENTRY_COVERAGE_FIELDS =
      Set.of("activityIds", "disposition", "entryId", "reasonCode");
  private static final Set<String> UNEXPLAINED_ENTRY_FIELDS =
      Set.of("entryId", "entryKey", "materialContext", "materialId", "reasonCode");
  private static final Set<String> PACKET_COMPLETION_FIELDS =
      Set.of(
          "completedSliceKeys",
          "completion",
          "entryIds",
          "incompleteScopes",
          "packetId",
          "requiredSliceKeys");
  private static final Set<String> INCOMPLETE_SCOPE_FIELDS =
      Set.of("entryIds", "reasonCode", "sliceKey");
  private static final Set<String> ACTIVITY_FIELDS =
      Set.of(
          "activityId",
          "activitySteps",
          "businessObjects",
          "businessPurpose",
          "businessRules",
          "certainty",
          "codeDefinedResults",
          "conditions",
          "entryIds",
          "formulasOrMetrics",
          "materialId",
          "name",
          "participants",
          "questions",
          "recordType",
          "scopeLimitations",
          "schemaVersion",
          "sourceRefs",
          "terms",
          "triggerOrInput");
  private static final Set<String> STEP05_ACTIVITY_FIELDS =
      java.util.stream.Stream.concat(
              ACTIVITY_FIELDS.stream(),
              java.util.stream.Stream.of("materialSource", "sliceKey", "originalSourceRefs"))
          .collect(java.util.stream.Collectors.toUnmodifiableSet());

  private final CanonicalModuleArtifactStore artifacts;
  private final CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();

  public ActivityExplanationCheckpointReader(CanonicalModuleArtifactStore artifacts) {
    this.artifacts = Objects.requireNonNull(artifacts, "module artifact store");
  }

  public ActivityExplanationResult reopen(ModulePublicationReference checkpoint) {
    try {
      ReopenedModulePublication reopened = artifacts.reopen(checkpoint);
      CheckpointShape version = checkpointShape(checkpoint, reopened);
      Map<String, VerifiedCanonicalPayload> payloads = payloads(reopened.payloads(), version);
      CoverageCheckpoint coverage = coverage(payloads.get(COVERAGE_FILE), version);
      List<ReviewedActivity> activities =
          activities(payloads.get(EXPLANATIONS_FILE), version);
      if (version.recordsPacketCompletion()) {
        ActivityPacketCompletionVerification.requireInternalConsistency(
            coverage.packetCompletion(), activities, coverage.unexplainedEntries());
      }
      List<ActivityEntryCoverage> restoredCoverage = verifyCoverage(coverage, activities, version);
      if (version.recordsPacketCompletion()) {
        return new ActivityExplanationResult(
            activities,
            restoredCoverage,
            coverage.unexplainedEntries(),
            coverage.packetCompletion(),
            checkpoint);
      }
      return new ActivityExplanationResult(
          activities, restoredCoverage, coverage.unexplainedEntries(), checkpoint);
    } catch (ActivityCheckpointException failure) {
      throw failure;
    } catch (RuntimeException failure) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", failure);
    }
  }

  private static CheckpointShape checkpointShape(
      ModulePublicationReference checkpoint, ReopenedModulePublication reopened) {
    if (!checkpoint.equals(reopened.reference())
        || !(checkpoint.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.FLOW_INTERPRETATION
        || address.moduleNumber() != 11
        || !"activity-explainer".equals(address.moduleKey())
        || (reopened.receipt().status() != ModuleCompletionStatus.SUCCEEDED
            && reopened.receipt().status() != ModuleCompletionStatus.SUCCEEDED_WITH_GAPS)
        || reopened.payloads().size() != 2) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    if ("v2".equals(reopened.receipt().moduleVersion())) {
      return CheckpointShape.FLOW_MATERIAL_ACTIVITIES;
    }
    if ("v3".equals(reopened.receipt().moduleVersion())) {
      return CheckpointShape.CODE_READING_ACTIVITIES;
    }
    if (BusinessReadingPublicationContract.ACTIVITY_PRODUCER.equals(reopened.receipt().moduleVersion())) {
      return CheckpointShape.SOURCE_REVIEWED_ACTIVITIES;
    }
    if ("v4".equals(reopened.receipt().moduleVersion())) {
      return CheckpointShape.CODE_READING_ACTIVITIES_WITH_PACKET_COMPLETION;
    }
    throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
  }

  private static Map<String, VerifiedCanonicalPayload> payloads(
      List<VerifiedCanonicalPayload> values, CheckpointShape version) {
    Map<String, VerifiedCanonicalPayload> byName = new HashMap<>();
    for (VerifiedCanonicalPayload value : values) {
      if (byName.put(value.descriptor().fileName(), value) != null) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
    }
    if (!byName.keySet().equals(Set.of(COVERAGE_FILE, EXPLANATIONS_FILE))) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    requireDescriptor(
        byName.get(COVERAGE_FILE),
        COVERAGE_TYPE,
        version.coverageSchema(),
        CanonicalMediaType.APPLICATION_JSON);
    requireDescriptor(
        byName.get(EXPLANATIONS_FILE),
        EXPLANATIONS_TYPE,
        version.explanationsSchema(),
        CanonicalMediaType.APPLICATION_X_NDJSON);
    return Map.copyOf(byName);
  }

  private CoverageCheckpoint coverage(VerifiedCanonicalPayload payload, CheckpointShape version) {
    ObjectNode root =
        parseObject(payload, version.recordsPacketCompletion() ? CURRENT_COVERAGE_FIELDS : COVERAGE_FIELDS);
    requireIdentity(root, payload, COVERAGE_TYPE, version.coverageSchema());
    JsonNode entries = root.path("entryCoverage");
    if (!entries.isArray()) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    List<ActivityEntryCoverage> restored = new ArrayList<>();
    Set<String> entryIds = new HashSet<>();
    boolean partial = false;
    for (JsonNode entry : entries) {
      if (!(entry instanceof ObjectNode value) || !fields(value).equals(ENTRY_COVERAGE_FIELDS)) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      String disposition = requiredText(value, "disposition");
      if ("NOT_ANALYZED".equals(disposition)
          || "ACTIVITY_READING_INCOMPLETE".equals(nullableText(value.path("reasonCode")))) {
        partial = true;
      }
      ActivityEntryCoverage restoredEntry =
          new ActivityEntryCoverage(
              requiredText(value, "entryId"),
              disposition,
              strings(value.path("activityIds")),
              nullableText(value.path("reasonCode")));
      if (!entryIds.add(restoredEntry.entryId())) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      restored.add(restoredEntry);
    }
    JsonNode unexplained = root.path("unexplainedActivityEntries");
    if (!unexplained.isArray()) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    List<UnexplainedActivityEntry> restoredUnexplained = new ArrayList<>();
    Set<String> unexplainedEntryIds = new HashSet<>();
    for (JsonNode entry : unexplained) {
      if (!(entry instanceof ObjectNode value) || !fields(value).equals(UNEXPLAINED_ENTRY_FIELDS)) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      UnexplainedActivityEntry restoredEntry =
          new UnexplainedActivityEntry(
              requiredText(value, "entryId"),
              requiredText(value, "materialId"),
              requiredText(value, "entryKey"),
              requiredText(value, "materialContext"),
              requiredText(value, "reasonCode"));
      if (!unexplainedEntryIds.add(restoredEntry.entryId())) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      restoredUnexplained.add(restoredEntry);
    }
    List<ActivityPacketCompletion> packetCompletion =
        version.recordsPacketCompletion() ? packetCompletion(root.path("packetCompletion")) : List.of();
    if (packetCompletion.stream()
        .anyMatch(value -> value.completion() != ActivityPacketCompletion.Completion.COMPLETE)) {
      partial = true;
    }
    String expected = partial ? "PARTIAL" : "READY_FOR_PROCESS_EXPLANATION";
    if (!expected.equals(requiredText(root, "semanticDeliveryStatus"))) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    return new CoverageCheckpoint(
        List.copyOf(restored), List.copyOf(restoredUnexplained), packetCompletion);
  }

  private List<ReviewedActivity> activities(VerifiedCanonicalPayload payload, CheckpointShape shape) {
    boolean step05 = shape.usesCodeReadingMaterials();
    String jsonl = strictUtf8(payload.canonicalUtf8().copyToByteArray());
    if (jsonl.isEmpty()) {
      return List.of();
    }
    if (!jsonl.endsWith("\n") || jsonl.indexOf('\r') >= 0) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    List<ReviewedActivity> restored = new ArrayList<>();
    String previous = null;
    for (String line : jsonl.substring(0, jsonl.length() - 1).split("\n", -1)) {
      ObjectNode value = parseObject(line);
      if (!fields(value).equals(step05 ? STEP05_ACTIVITY_FIELDS : ACTIVITY_FIELDS)
          || !"REVIEWED_ACTIVITY".equals(requiredText(value, "recordType"))
          || !shape.explanationsSchema()
              .equals(requiredText(value, "schemaVersion"))) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      ReviewedActivity activity =
          new ReviewedActivity(
              requiredText(value, "activityId"),
              requiredText(value, "materialId"),
              strings(value.path("entryIds")),
              requiredText(value, "name"),
              requiredText(value, "businessPurpose"),
              strings(value.path("participants")),
              strings(value.path("businessObjects")),
              strings(value.path("triggerOrInput")),
              strings(value.path("conditions")),
              strings(value.path("activitySteps")),
              strings(value.path("codeDefinedResults")),
              strings(value.path("businessRules")),
              strings(value.path("formulasOrMetrics")),
              strings(value.path("terms")),
              requiredText(value, "certainty"),
              strings(value.path("sourceRefs")),
              strings(value.path("questions")),
              strings(value.path("scopeLimitations")),
              step05 ? requiredText(value, "materialSource") : "BUSINESS_MATERIALS",
              step05 ? nullableText(value.path("sliceKey")) : null,
              step05 ? sourceMapping(value.path("originalSourceRefs")) : Map.of());
      if (previous != null && previous.compareTo(activity.activityId()) >= 0) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      previous = activity.activityId();
      restored.add(activity);
    }
    return List.copyOf(restored);
  }

  private static List<ActivityEntryCoverage> verifyCoverage(
      CoverageCheckpoint coverage,
      List<ReviewedActivity> activities,
      CheckpointShape version) {
    Map<String, ReviewedActivity> activitiesById = new HashMap<>();
    for (ReviewedActivity activity : activities) {
      if (activitiesById.put(activity.activityId(), activity) != null) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
    }
    Map<String, UnexplainedActivityEntry> unexplainedByEntry = new HashMap<>();
    for (UnexplainedActivityEntry unexplained : coverage.unexplainedEntries()) {
      if (unexplainedByEntry.put(unexplained.entryId(), unexplained) != null) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
    }
    boolean scopedStep05 = version.usesCodeReadingMaterials() && version.recordsPacketCompletion();
    List<ActivityEntryCoverage> restored = new ArrayList<>();
    Set<String> seenActivityIds = new HashSet<>();
    Set<String> seenUnexplainedEntryIds = new HashSet<>();
    for (ActivityEntryCoverage entry : coverage.entries()) {
      List<ReviewedActivity> entryActivities =
          activities.stream()
              .filter(activity -> activity.entryIds().contains(entry.entryId()))
              .toList();
      List<String> expectedActivityIds =
          entryActivities.stream()
              .map(ReviewedActivity::activityId)
              .sorted()
              .toList();
      UnexplainedActivityEntry unexplainedEntry = unexplainedByEntry.get(entry.entryId());
      boolean independentUnexplained = false;
      if (scopedStep05 && unexplainedEntry != null && !entryActivities.isEmpty()) {
        ActivityPacketCompletion completion =
            coverage.packetCompletion().stream()
                .filter(value -> value.packetId().equals(unexplainedEntry.materialId()))
                .findFirst()
                .orElseThrow(() -> failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null));
        // A separate completed scope is needed: a slice cannot explain and disclaim one entry.
        independentUnexplained =
            completion.completedSliceKeys().stream()
                .anyMatch(
                    sliceKey ->
                        entryActivities.stream()
                            .noneMatch(activity -> sliceKey.equals(activity.sliceKey())))
                && entryActivities.stream()
                    .allMatch(
                        activity ->
                            "CODE_READING_MATERIALS".equals(activity.materialSource())
                                && completion.packetId().equals(activity.materialId())
                                && activity.sliceKey() != null
                                && completion.requiredSliceKeys().contains(activity.sliceKey())
                                && (completion.completedSliceKeys().contains(activity.sliceKey())
                                    || completion.incompleteScopes().stream()
                                        .anyMatch(
                                            scope ->
                                                activity.sliceKey().equals(scope.sliceKey())
                                                    && scope.entryIds()
                                                        .containsAll(activity.entryIds()))));
      }
      ActivityEntryCoverage restoredEntry = entry;
      if (independentUnexplained
          && "NOT_ANALYZED".equals(entry.disposition())
          && "MODEL_NOT_EXPLAINED".equals(entry.reasonCode())
          && entry.activityIds().isEmpty()) {
        // Only the historical empty reverse index is restored; publication bytes stay unchanged.
        restoredEntry =
            new ActivityEntryCoverage(
                entry.entryId(),
                "ANALYZED_WITH_GAPS",
                expectedActivityIds,
                "ACTIVITY_READING_INCOMPLETE");
      }
      if (!activitiesById.keySet().containsAll(entry.activityIds())
          || !restoredEntry.activityIds().equals(expectedActivityIds)) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      seenActivityIds.addAll(restoredEntry.activityIds());
      boolean unexplained = unexplainedEntry != null;
      if (unexplained
          != (("NOT_ANALYZED".equals(restoredEntry.disposition())
                  && "MODEL_NOT_EXPLAINED".equals(restoredEntry.reasonCode())
                  && restoredEntry.activityIds().isEmpty())
              || (independentUnexplained
                  && "ANALYZED_WITH_GAPS".equals(restoredEntry.disposition())
                  && "ACTIVITY_READING_INCOMPLETE".equals(restoredEntry.reasonCode())
                  && !restoredEntry.activityIds().isEmpty()))) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      if (unexplained) {
        seenUnexplainedEntryIds.add(entry.entryId());
      }
      restored.add(restoredEntry);
    }
    if (!seenActivityIds.equals(activitiesById.keySet())
        || (scopedStep05 && !seenUnexplainedEntryIds.equals(unexplainedByEntry.keySet()))) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    return List.copyOf(restored);
  }

  private static List<ActivityPacketCompletion> packetCompletion(JsonNode values) {
    if (!values.isArray()) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    List<ActivityPacketCompletion> restored = new ArrayList<>();
    Set<String> packetIds = new HashSet<>();
    for (JsonNode entry : values) {
      if (!(entry instanceof ObjectNode value) || !fields(value).equals(PACKET_COMPLETION_FIELDS)) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      List<ActivityPacketCompletion.IncompleteScope> incompleteScopes =
          incompleteScopes(value.path("incompleteScopes"));
      ActivityPacketCompletion.Completion completion =
          completion(requiredText(value, "completion"));
      ActivityPacketCompletion restoredEntry =
          new ActivityPacketCompletion(
              requiredText(value, "packetId"),
              strings(value.path("entryIds")),
              completion,
              strings(value.path("requiredSliceKeys")),
              strings(value.path("completedSliceKeys")),
              incompleteScopes);
      if (!packetIds.add(restoredEntry.packetId())) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      restored.add(restoredEntry);
    }
    return List.copyOf(restored);
  }

  private static List<ActivityPacketCompletion.IncompleteScope> incompleteScopes(JsonNode values) {
    if (!values.isArray()) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    List<ActivityPacketCompletion.IncompleteScope> restored = new ArrayList<>();
    for (JsonNode entry : values) {
      if (!(entry instanceof ObjectNode value) || !fields(value).equals(INCOMPLETE_SCOPE_FIELDS)) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      JsonNode sliceKey = value.path("sliceKey");
      restored.add(
          new ActivityPacketCompletion.IncompleteScope(
              sliceKey.isNull() ? null : requiredText(sliceKey, "sliceKey"),
              strings(value.path("entryIds")),
              requiredText(value, "reasonCode")));
    }
    return List.copyOf(restored);
  }

  private static ActivityPacketCompletion.Completion completion(String value) {
    try {
      return ActivityPacketCompletion.Completion.valueOf(value);
    } catch (IllegalArgumentException invalid) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", invalid);
    }
  }

  private record CoverageCheckpoint(
      List<ActivityEntryCoverage> entries,
      List<UnexplainedActivityEntry> unexplainedEntries,
      List<ActivityPacketCompletion> packetCompletion) {}

  private enum CheckpointShape {
    FLOW_MATERIAL_ACTIVITIES(COVERAGE_SCHEMA, EXPLANATIONS_SCHEMA, false, false),
    CODE_READING_ACTIVITIES(STEP05_COVERAGE_SCHEMA, STEP05_EXPLANATIONS_SCHEMA, true, false),
    CODE_READING_ACTIVITIES_WITH_PACKET_COMPLETION(CURRENT_STEP05_COVERAGE_SCHEMA, STEP05_EXPLANATIONS_SCHEMA, true, true),
    SOURCE_REVIEWED_ACTIVITIES(BusinessReadingPublicationContract.ACTIVITY_COVERAGE, BusinessReadingPublicationContract.ACTIVITIES, true, true);

    private final String coverageSchema;
    private final String explanationsSchema;
    private final boolean step05;
    private final boolean current;

    CheckpointShape(
        String coverageSchema, String explanationsSchema, boolean step05, boolean current) {
      this.coverageSchema = coverageSchema;
      this.explanationsSchema = explanationsSchema;
      this.step05 = step05;
      this.current = current;
    }

    String coverageSchema() {
      return coverageSchema;
    }

    String explanationsSchema() {
      return explanationsSchema;
    }

    boolean usesCodeReadingMaterials() {
      return step05;
    }

    boolean recordsPacketCompletion() {
      return current;
    }
  }

  private ObjectNode parseObject(VerifiedCanonicalPayload payload, Set<String> expectedFields) {
    JsonNode parsed = canonicalJson.parseCanonical(payload.canonicalUtf8());
    if (!(parsed instanceof ObjectNode value) || !fields(value).equals(expectedFields)) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    return value;
  }

  private ObjectNode parseObject(String json) {
    JsonNode parsed =
        canonicalJson.parseCanonical(ImmutableBytes.copyOf(json.getBytes(StandardCharsets.UTF_8)));
    if (!(parsed instanceof ObjectNode value)) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    return value;
  }

  private static void requireDescriptor(
      VerifiedCanonicalPayload payload, String type, String schema, CanonicalMediaType mediaType) {
    if (!type.equals(payload.descriptor().artifactType())
        || !schema.equals(payload.descriptor().schemaVersion())
        || payload.descriptor().mediaType() != mediaType) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
  }

  private static void requireIdentity(
      ObjectNode value, VerifiedCanonicalPayload payload, String type, String schema) {
    if (!payload.descriptor().artifactId().value().equals(requiredText(value, "artifactId"))
        || !type.equals(requiredText(value, "artifactType"))
        || !schema.equals(requiredText(value, "schemaVersion"))) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
  }

  private static List<String> strings(JsonNode node) {
    if (!node.isArray()) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    List<String> values = new ArrayList<>();
    for (JsonNode value : node) {
      if (!value.isTextual() || value.textValue().isBlank()) {
        throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
      }
      values.add(value.textValue());
    }
    return List.copyOf(values);
  }

  private static Map<String, String> sourceMapping(JsonNode node) {
    if (!(node instanceof ObjectNode object)) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    Map<String, String> values = new HashMap<>();
    object
        .fields()
        .forEachRemaining(
            entry -> {
              if (entry.getKey().isBlank()
                  || values.put(
                          entry.getKey(), requiredText(entry.getValue(), "originalSourceRefs"))
                      != null) {
                throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
              }
            });
    return Map.copyOf(values);
  }

  private static String requiredText(ObjectNode value, String field) {
    return requiredText(value.path(field), field);
  }

  private static String requiredText(JsonNode value, String field) {
    if (!value.isTextual() || value.textValue().isBlank()) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", null);
    }
    return value.textValue();
  }

  private static String nullableText(JsonNode value) {
    return value.isNull() ? null : requiredText(value, "reasonCode");
  }

  private static Set<String> fields(ObjectNode value) {
    Set<String> fields = new HashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static String strictUtf8(byte[] bytes) {
    try {
      return StandardCharsets.UTF_8
          .newDecoder()
          .onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT)
          .decode(ByteBuffer.wrap(bytes))
          .toString();
    } catch (CharacterCodingException invalid) {
      throw failure("ACTIVITY_EXPLANATION_CHECKPOINT_INVALID", invalid);
    }
  }

  private static ActivityCheckpointException failure(String code, Throwable cause) {
    return new ActivityCheckpointException(code, cause);
  }

  private static final class ActivityCheckpointException extends IllegalArgumentException {

    private ActivityCheckpointException(String code, Throwable cause) {
      super(code, cause);
    }
  }
}
