package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyNativeReferenceRecordCorrectionGoal;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Narrow classification contract for a native target under another base checkpoint. */
class OntologyNativeHistoryBaseIsolationTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String TASK_REF = "neutral-reference-task";
  private static final String CATEGORY = "relations";
  private static final String RECORD_PATH = "/ontology/relations/neutral-relation";
  private static final String JOB_KEY = hash(TASK_REF.getBytes(StandardCharsets.UTF_8));

  @Test
  void rejectsRecordedAlternateBaseForSameStableTargetEvenWhenResponseFingerprintDiffers() {
    GoalFixture fixture = goalFixture();
    ObjectNode historicalFacet = canonicalFacet("neutral-before", "neutral-destination");
    String differentResponseFingerprint = hash("historical-response-other-round");
    ObjectNode plan =
        v7Plan(
            planModuleReference("alternate-base"),
            TASK_REF,
            CATEGORY,
            RECORD_PATH,
            historicalFacet,
            differentResponseFingerprint);

    assertThat(differentResponseFingerprint)
        .as("the response fingerprint differs while the stable target tuple is unchanged")
        .isNotEqualTo(fixture.goal().originalRecordHash("responseFingerprint"));
    assertThat(fixture.goal().originalRecordHash("canonicalPreimageSha256"))
        .isEqualTo(hash(CANONICAL.encodeCanonical(historicalFacet).copyToByteArray()));
    assertThat(
            OntologyPublicationSupport.metadataModuleReference(
                (ObjectNode) plan.path("baseCatalogCheckpoint")))
        .isNotEqualTo(fixture.goal().originalCheckpoint());

    assertThatThrownBy(() -> classify(fixture.goal(), plan, JOB_KEY, true))
        .as("a row with recorded activity and the same task/category/path/preimage cannot vanish at the base filter")
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void allowsSameBaseNoActivityAndDifferentStableTargetRowsToReachExistingAuthenticator() {
    GoalFixture fixture = goalFixture();
    ObjectNode originalFacet = canonicalFacet("neutral-before", "neutral-destination");
    ObjectNode goalBase = planModuleReference("goal-base");
    assertThat(
            OntologyPublicationSupport.metadataModuleReference(
                (ObjectNode) goalBase.deepCopy()))
        .isEqualTo(fixture.goal().originalCheckpoint());

    assertThatCode(
            () ->
                classify(
                    fixture.goal(),
                    v7Plan(
                        goalBase,
                        TASK_REF,
                        CATEGORY,
                        RECORD_PATH,
                        originalFacet,
                        fixture.goal().originalRecordHash("responseFingerprint")),
                    JOB_KEY,
                    true))
        .as("same-base history remains for the complete authenticator")
        .doesNotThrowAnyException();

    ObjectNode alternateBase = planModuleReference("alternate-base");
    assertThatCode(
            () ->
                classify(
                    fixture.goal(),
                    v7Plan(
                        alternateBase,
                        TASK_REF,
                        CATEGORY,
                        RECORD_PATH,
                        originalFacet,
                        fixture.goal().originalRecordHash("responseFingerprint")),
                    JOB_KEY,
                    false))
        .as("an alternate-base plan with no recorded activity is not counted as an attempt")
        .doesNotThrowAnyException();

    List<ObjectNode> unrelatedPlans = new ArrayList<>();
    unrelatedPlans.add(
        v7Plan(
            alternateBase,
            "neutral-other-task",
            CATEGORY,
            RECORD_PATH,
            originalFacet,
            fixture.goal().originalRecordHash("responseFingerprint")));
    unrelatedPlans.add(
        v7Plan(
            alternateBase,
            TASK_REF,
            CATEGORY,
            "/ontology/relations/other-record",
            originalFacet,
            fixture.goal().originalRecordHash("responseFingerprint")));
    unrelatedPlans.add(
        v7Plan(
            alternateBase,
            TASK_REF,
            "identities",
            "/ontology/identities/neutral-record",
            originalFacet,
            fixture.goal().originalRecordHash("responseFingerprint")));
    unrelatedPlans.add(
        v7Plan(
            alternateBase,
            TASK_REF,
            CATEGORY,
            RECORD_PATH,
            canonicalFacet("different-neutral-preimage", "neutral-destination"),
            fixture.goal().originalRecordHash("responseFingerprint")));

    for (ObjectNode unrelatedPlan : unrelatedPlans) {
      assertThatCode(() -> classify(fixture.goal(), unrelatedPlan, JOB_KEY, true))
          .as("a changed task, path, category, or preimage is not the same stable target")
          .doesNotThrowAnyException();
    }
  }

  private static GoalFixture goalFixture() {
    ObjectNode facet = canonicalFacet("neutral-before", "neutral-destination");
    ObjectNode wire = JSON.createObjectNode();
    wire.put("schemaVersion", "ontology-native-record-correction-goal-v1");
    wire.put("sourceBasisSha256", hash("neutral-source-basis"));
    wire.put("scopeReceiptSha256", hash("neutral-scope-receipt"));
    wire.put("useManifestSha256", hash("neutral-use-manifest"));
    wire.set("originalCheckpoint", goalModuleReference("goal-base"));
    wire.putObject("originalRecord")
        .put("taskRef", TASK_REF)
        .put("category", CATEGORY)
        .put("path", RECORD_PATH)
        .put("responseFingerprint", hash("goal-response"))
        .put("inputFingerprint", hash("goal-input"))
        .put("canonicalPreimageSha256", hash(CANONICAL.encodeCanonical(facet).copyToByteArray()))
        .put("rawSha256", hash("goal-captured-raw"));
    wire.putArray("historicalAttempts");
    return new GoalFixture(OntologyNativeReferenceRecordCorrectionGoal.parse(wire));
  }

  private static ObjectNode canonicalFacet(String from, String to) {
    return JSON.createObjectNode()
        .put("from", from)
        .put("to", to)
        .put("meaning", "Neutral relation preimage for history classification.");
  }

  private static ObjectNode v7Plan(
      ObjectNode baseCheckpoint,
      String targetTaskRef,
      String targetCategory,
      String targetPath,
      ObjectNode facet,
      String responseFingerprint) {
    ObjectNode target =
        JSON.createObjectNode()
            .put("sourceKind", "CURRENT_CANONICAL_RECORD_V1")
            .put("taskRef", targetTaskRef)
            .put("category", targetCategory)
            .put("path", targetPath)
            .put("responseFingerprint", responseFingerprint);

    List<String> taskRefs = new ArrayList<>(List.of(TASK_REF, targetTaskRef));
    taskRefs = taskRefs.stream().distinct().sorted().toList();
    ObjectNode task = JSON.createObjectNode();
    task.put("taskKey", JOB_KEY).put("kind", "BUILD");
    task.put("question", "Neutral frozen history classification fixture.");
    addStrings(task.putArray("scopeTaskRefs"), taskRefs);
    task.putArray("recordKinds").add("links");
    task.putObject("modelConfiguration")
        .put("model", "neutral-test-model")
        .put("reasoningEffort", "minimal")
        .put("serviceTier", "default")
        .put("fastMode", false);

    ArrayNode candidates = task.putArray("candidateMenu");
    ObjectNode candidate = candidates.addObject();
    candidate
        .put("shortKey", "candidate-neutral")
        .put("taskRef", targetTaskRef)
      .put("category", "links")
        .put("key", "neutral-candidate-key");
    candidate.set("record", facet.deepCopy());
    candidate.putArray("sourceFacets").add(target.deepCopy());

    String sourceKey = hash("neutral-source-key");
    task.putArray("sourceMenu")
        .addObject()
        .put("shortKey", "source-neutral")
        .put("sourceTaskRef", targetTaskRef)
        .put("sourceKey", sourceKey)
        .put("sourceRef", "neutral-source-ref")
        .put("blockRef", "neutral-block-ref");

    ObjectNode slot = JSON.createObjectNode();
    slot.set("targetRef", target.deepCopy());
    slot.set("facet", facet.deepCopy());
    slot.putArray("requestedKinds").add("links");
    ObjectNode roles = slot.putObject("sourceRoles");
    roles.putArray("readableSourceKeys").add(sourceKey);
    roles.putArray("supportSourceKeys").add(sourceKey);
    roles.putObject("byRole").putArray("SOURCE_CONTEXT").add(sourceKey);

    ObjectNode row = JSON.createObjectNode();
    row.set("task", task);
    row.put("sourceMenuReceiptSha256", hash("neutral-source-menu-receipt"));
    row.putObject("targetSlots").set("slot-neutral", slot);

    ObjectNode plan = JSON.createObjectNode();
    plan.put("schemaVersion", "ontology-refinement-plan-v7");
    plan.put("planId", "neutral-history-plan");
    plan.set("baseCatalogCheckpoint", baseCheckpoint.deepCopy());
    ArrayNode scopeRefs = plan.putObject("scope").putArray("taskRefs");
    addStrings(scopeRefs, taskRefs);
    plan.with("scope")
        .put("fingerprint", hash(CANONICAL.encodeCanonical(scopeRefs).copyToByteArray()));
    plan.putObject("budget").put("maxStarts", 3).put("maxConcurrency", 1);
    plan.putNull("privateImport");
    plan.putNull("historicalReplay");
    plan.putNull("reviewedSupplement");
    plan.putNull("recordCorrectionPolicy");
    plan.putArray("tasks").add(row);
    return plan;
  }

  private static ObjectNode goalModuleReference(String identity) {
    ObjectNode reference = JSON.createObjectNode();
    reference
        .putObject("address")
        .put("runId", "analysis-run:" + hash("run-" + identity))
        .put("analysisStepKey", "repository-knowledge")
        .put("moduleNumber", 6)
        .put("moduleKey", "ontology-catalog-publisher");
    reference.put("moduleArtifactRoot", "module-root:" + hash("root-" + identity));
    reference.put("moduleReceiptId", "module-receipt:" + hash("receipt-" + identity));
    reference.put("moduleReceiptSha256", hash("receipt-digest-" + identity));
    return reference;
  }

  private static ObjectNode planModuleReference(String identity) {
    ObjectNode reference = JSON.createObjectNode();
    ObjectNode address = reference.putObject("address");
    address.putObject("runId").put("value", "analysis-run:" + hash("run-" + identity));
    address.put("analysisStepKey", "REPOSITORY_KNOWLEDGE");
    address.put("moduleNumber", 6);
    address.put("moduleKey", "ontology-catalog-publisher");
    reference.putObject("moduleArtifactRoot").put("value", "module-root:" + hash("root-" + identity));
    reference.putObject("moduleReceiptId").put("value", "module-receipt:" + hash("receipt-" + identity));
    reference
        .putObject("moduleReceiptSha256")
        .put("value", hash("receipt-digest-" + identity));
    return reference;
  }

  private static void addStrings(ArrayNode target, List<String> values) {
    values.forEach(target::add);
  }

  private static void classify(
      OntologyNativeReferenceRecordCorrectionGoal goal,
      ObjectNode historicalPlan,
      String jobKey,
      boolean hasRecordedActivity) throws Exception {
    Method classifier;
    try {
      classifier =
          OntologyConfiguredRuntime.class.getDeclaredMethod(
              "rejectAlternateNativeHistoryTarget",
              OntologyNativeReferenceRecordCorrectionGoal.class,
              ObjectNode.class,
              String.class,
              boolean.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing narrow native history alternate-base classifier", missing);
    }
    classifier.setAccessible(true);
    try {
      classifier.invoke(null, goal, historicalPlan, jobKey, hasRecordedActivity);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("native history classifier invocation failed", cause);
    }
  }

  private static String hash(String value) {
    return hash(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String hash(byte[] value) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private record GoalFixture(OntologyNativeReferenceRecordCorrectionGoal goal) {}
}
