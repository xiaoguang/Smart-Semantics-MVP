package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Plan syntax only: no declared policy, history or acceptance file is opened. */
class OntologyCurrentCorrectionPlanRuntimeTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String PLAN_TYPE =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime$SeparatedBusinessPlan";
  @TempDir Path temporaryDirectory;

  @Test
  void selectsV29ForBothCurrentCorrectionModesInsteadOfTheLegacySeparatedBranch() throws Exception {
    for (boolean adoptSaved : new boolean[] {false, true}) {
      Object parsed = load(plan(adoptSaved));
      Method selector = OntologyConfiguredRuntime.class.getDeclaredMethod("separatedBusinessSchema", parsed.getClass());
      selector.setAccessible(true);
      assertThat(selector.invoke(null, parsed)).isEqualTo("model-job-execution-config-v29");
    }
  }

  @Test
  void resolvesCurrentSourceFromThePersistedParentRatherThanAnOmittedFrozenCopy() throws Exception {
    for (boolean adoptSaved : new boolean[] {false, true}) {
      Object parsed = load(plan(adoptSaved));
      Method selector = OntologyConfiguredRuntime.class.getDeclaredMethod("usesPersistedSeparatedSource", parsed.getClass());
      selector.setAccessible(true);
      assertThat(selector.invoke(null, parsed)).isEqualTo(true);
    }
  }

  @Test
  void checksTheActualCurrentRequestModelAndEffortBeforeLaunch() throws Exception {
    Method check = OntologyConfiguredRuntime.class.getDeclaredMethod("verifyCurrentProviderBinding",
        boolean.class, boolean.class, ObjectNode.class, ObjectNode.class);
    check.setAccessible(true);
    ObjectNode task = JSON.createObjectNode();
    task.putObject("modelConfiguration").put("model", "model-a").put("reasoningEffort", "low")
        .put("serviceTier", "fast").put("fastMode", true);
    ObjectNode binding = JSON.createObjectNode().put("serviceTier", "fast");
    binding.putObject("runtimeIdentity").put("model", "model-a").put("reasoningEffort", "low");
    check.invoke(null, true, true, task, binding);
    for (String field : new String[] {"model", "reasoningEffort"}) {
      ObjectNode different = binding.deepCopy();
      different.withObject("runtimeIdentity").put(field, "different");
      assertThatThrownBy(() -> check.invoke(null, true, true, task, different))
          .isInstanceOf(InvocationTargetException.class).hasCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void savedAdoptionDoesNotRequireTodaysProviderToMatchTheHistoricalModel() throws Exception {
    Method check = OntologyConfiguredRuntime.class.getDeclaredMethod("verifyCurrentProviderBinding",
        boolean.class, boolean.class, ObjectNode.class, ObjectNode.class);
    check.setAccessible(true);
    check.invoke(null, false, true, JSON.createObjectNode(), null);
  }

  @Test
  void detectsNewRequestAndRoutesOnlyToCurrentCorrectionUsingBaseView() throws Exception {
    Object parsed = callStatic("detect", write(plan(false)));
    assertThat(parsed).as("v17 must be detected as a separated plan").isNotNull();
    assertRouting(parsed, true, false, false);
    assertThat(call(parsed, "inputCheckpoint")).isEqualTo(reference("5"));
    assertThat(Files.exists(temporaryDirectory.resolve("unopened-policy.json"))).isFalse();
    ObjectNode document = (ObjectNode) call(parsed, "document");
    document.remove("currentRecordCorrections");
    assertThat(((ObjectNode) call(parsed, "document")).has("currentRecordCorrections")).isTrue();
  }

  @Test
  void acceptsSavedPatchWithExactCandidateReferencesButRejectsMalformedIdentity() throws Exception {
    ObjectNode plan = plan(true);
    assertRouting(load(plan), true, false, false);
    assertThat(call(load(plan), "inputCheckpoint")).isEqualTo(reference("5"));
    ObjectNode branch = (ObjectNode) item(plan).path("adoptSavedPatch");
    ((ObjectNode) branch.path("candidate")).put("runId", "a".repeat(64));
    assertInvalid(plan);
    plan = plan(true);
    ((ObjectNode) item(plan).path("adoptSavedPatch")).put("expectedViewBeforeSha256", "bad");
    assertInvalid(plan);
  }

  @Test
  void requiresIndependentExpectedAuthorAsNonblankText() throws Exception {
    ObjectNode missing = plan(true);
    ((ObjectNode) item(missing).path("adoptSavedPatch")).remove("expectedAuthor");
    assertInvalid(missing);
    ObjectNode empty = plan(true);
    ((ObjectNode) item(empty).path("adoptSavedPatch")).put("expectedAuthor", "");
    assertInvalid(empty);
    ObjectNode blank = plan(true);
    ((ObjectNode) item(blank).path("adoptSavedPatch")).put("expectedAuthor", "  ");
    assertInvalid(blank);
    ObjectNode nontext = plan(true);
    ((ObjectNode) item(nontext).path("adoptSavedPatch")).put("expectedAuthor", true);
    assertInvalid(nontext);
  }

  @Test
  void requiresExactlyOneBranchAndAnExplicitHistoricalPolicyList() throws Exception {
    assertThat(load(plan(false))).isNotNull();
    ObjectNode both = plan(false);
    item(both).set("adoptSavedPatch", item(plan(true)).path("adoptSavedPatch"));
    assertInvalid(both);
    ObjectNode neither = plan(false);
    item(neither).remove("newRequest");
    assertInvalid(neither);
    ObjectNode missingHistory = plan(false);
    item(missingHistory).remove("historicalPolicies");
    assertInvalid(missingHistory);
    ObjectNode duplicatedHistory = plan(false);
    ArrayNode history = (ArrayNode) item(duplicatedHistory).path("historicalPolicies");
    history.add(file("history.json"));
    history.add(file("history.json").put("sha256", "d".repeat(64)));
    assertInvalid(duplicatedHistory);
  }

  @Test
  void rejectsZeroOrTwoCorrectionsNonemptyTasksAndTheSealProfile() throws Exception {
    assertThat(load(plan(false))).isNotNull();
    ObjectNode empty = plan(false);
    ((ArrayNode) empty.path("currentRecordCorrections")).removeAll();
    assertInvalid(empty);
    ObjectNode two = plan(false);
    ((ArrayNode) two.path("currentRecordCorrections")).add(item(plan(true)));
    assertInvalid(two);
    ObjectNode tasks = plan(false);
    ((ArrayNode) tasks.path("tasks")).addObject().put("kind", "PATCH");
    assertInvalid(tasks);
    assertInvalid(plan(false).put("profile", "SEAL_SEMANTIC_HANDOFF"));
    ObjectNode sameCheckpoint = plan(false);
    sameCheckpoint.set("baseViewCheckpoint", sameCheckpoint.path("semanticHandoffCheckpoint"));
    assertInvalid(sameCheckpoint);
  }

  @Test
  void closesRootItemBranchCandidateAndExistingFileDeclarationFields() throws Exception {
    assertThat(load(plan(true))).isNotNull();
    assertInvalid(plan(false).put("verifyFullArchive", false));
    ObjectNode unknownItem = plan(false);
    item(unknownItem).put("targetRecordRef", "manual-target");
    assertInvalid(unknownItem);
    ObjectNode unknownBranch = plan(false);
    ((ObjectNode) item(unknownBranch).path("newRequest")).put("after", "manual-value");
    assertInvalid(unknownBranch);
    ObjectNode unknownCandidate = plan(true);
    ((ObjectNode) item(unknownCandidate).path("adoptSavedPatch").path("candidate"))
        .put("response", "manual-value");
    assertInvalid(unknownCandidate);
    ObjectNode pathAlias = plan(false);
    ObjectNode policy = (ObjectNode) item(pathAlias).path("newRequest").path("policy");
    policy.set("path", policy.remove("file"));
    assertInvalid(pathAlias);
    ObjectNode relativeFile = plan(false);
    ((ObjectNode) item(relativeFile).path("newRequest").path("policy"))
        .put("file", "relative-policy.json");
    assertInvalid(relativeFile);
  }

  @Test
  void preservesV16CompactAndV15ScopedRoutingAndRejectsV17FieldsInV16() throws Exception {
    ObjectNode v16 = common("ontology-refinement-plan-v16");
    assertRouting(load(v16), false, true, false);
    assertThat(call(load(v16), "inputCheckpoint")).isEqualTo(reference("5"));
    v16.set("currentRecordCorrections", plan(false).path("currentRecordCorrections"));
    assertInvalid(v16);
    ObjectNode v15 = common("ontology-refinement-plan-v15");
    v15.remove("semanticHandoffCheckpoint");
    v15.put("verifyFullArchive", false);
    ObjectNode selection = v15.putObject("selection");
    selection.put("schemaVersion", "ontology-scoped-reference-selection-v1");
    ObjectNode scope = selection.putArray("scopes").addObject();
    scope.put("legacyTypeRef", "old/type").put("queryUseRef", "current/query");
    scope
        .putArray("pairs")
        .addObject()
        .put("oldRecordRef", "old/record")
        .put("currentRecordRef", "current/record");
    assertRouting(load(v15), false, false, true);
    assertThat(call(load(v15), "inputCheckpoint")).isEqualTo(reference("5"));
  }

  private ObjectNode plan(boolean adopt) {
    ObjectNode plan = common("ontology-refinement-plan-v17");
    ObjectNode item = plan.putArray("currentRecordCorrections").addObject();
    item.putArray("historicalPolicies");
    ObjectNode branch = item.putObject(adopt ? "adoptSavedPatch" : "newRequest");
    branch.set("policy", file("unopened-policy.json"));
    if (adopt) {
      branch.set("acceptance", file("unopened-acceptance.json"));
      branch.put("expectedAuthor", "operator-declared-reviewer");
      branch.put("expectedCurrentEditBeforeSha256", "b".repeat(64));
      branch.put("expectedViewBeforeSha256", "c".repeat(64));
      ObjectNode candidate = branch.putObject("candidate");
      candidate.put("runId", "analysis-run:" + "a".repeat(64));
      candidate.put("taskKey", "current-correction-task");
      for (String key :
          new String[] {"inputFingerprint", "outcomeSha256", "rawSha256", "afterSha256"}) {
        candidate.put(key, "e".repeat(64));
      }
    }
    return plan;
  }

  private ObjectNode common(String schema) {
    ObjectNode plan =
        JSON.createObjectNode()
            .put("schemaVersion", schema)
            .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW");
    plan.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(reference("1")));
    plan.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(reference("5")));
    plan.putArray("tasks");
    return plan;
  }

  private ObjectNode file(String name) {
    return JSON.createObjectNode()
        .put("file", temporaryDirectory.resolve(name).toAbsolutePath().normalize().toString())
        .put("sha256", "c".repeat(64));
  }

  private static ObjectNode item(ObjectNode plan) {
    return (ObjectNode) plan.path("currentRecordCorrections").path(0);
  }

  private Path write(ObjectNode plan) throws Exception {
    return Files.write(
        temporaryDirectory.resolve("plan.json"), CANONICAL.encodeCanonical(plan).copyToByteArray());
  }

  private Object load(ObjectNode plan) throws Exception {
    return callStatic("load", write(plan));
  }

  private void assertInvalid(ObjectNode plan) {
    assertThatThrownBy(() -> load(plan)).isInstanceOf(IllegalArgumentException.class);
  }

  private static ModulePublicationReference reference(String digit) {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            AnalysisRunId.parse("analysis-run:" + digit.repeat(64)),
            AnalysisStepKey.REPOSITORY_KNOWLEDGE,
            6,
            "ontology-catalog-publisher"),
        ModuleArtifactRoot.parse("module-root:" + "2".repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + "3".repeat(64)),
        Sha256Digest.parse("4".repeat(64)));
  }

  private static void assertRouting(Object plan, boolean current, boolean compact, boolean scoped)
      throws Exception {
    assertThat(call(plan, "currentRecordCorrection")).isEqualTo(current);
    assertThat(call(plan, "compactReadiness")).isEqualTo(compact);
    assertThat(call(plan, "scopedReference")).isEqualTo(scoped);
  }

  private static Object callStatic(String methodName, Path path) throws Exception {
    Method method = Class.forName(PLAN_TYPE).getDeclaredMethod(methodName, Path.class);
    method.setAccessible(true);
    return invoke(method, null, path);
  }

  private static Object call(Object target, String methodName) throws Exception {
    Method method = target.getClass().getDeclaredMethod(methodName);
    method.setAccessible(true);
    return invoke(method, target);
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }
}
