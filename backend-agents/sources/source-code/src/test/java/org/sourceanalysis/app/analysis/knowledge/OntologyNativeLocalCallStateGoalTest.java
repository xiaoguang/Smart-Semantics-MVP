package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Plain-value Goal tests; these fixtures do not issue an authenticated source capability. */
class OntologyNativeLocalCallStateGoalTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String CONTRACT = "ontology-native-record-repair-with-local-call-state";
  private static final String RECORD = "record:neutral";
  private static final String TASK = "local:neutral"; // Kind must come from the private owner, not this name.
  private static final String PATH = "/bindingResults/binding-1/quantityFamilies/UI_CURRENT/measures/0";
  private static final String ISSUE = "issue:call-state";
  @TempDir Path directory;

  @Test
  void registeredBusinessUiIssueCreatesOnlyCallStateAndExistingCitationGoal() throws Exception {
    Fixture f = fixture(); ObjectNode unchanged = f.group().deepCopy();
    ObjectNode result = derive(f);
    assertThat(result.path("goals")).as(result.path("unresolvedTargets").toString()).hasSize(1);
    ObjectNode goal = (ObjectNode) result.at("/goals/0");
    ObjectNode policy = (ObjectNode) goal.at("/sourceMap/nativeRepairPolicy");
    assertThat(policy.path("schemaVersion").asText()).isEqualTo(CONTRACT);
    assertThat(policy.path("allowedFieldPaths"))
        .isEqualTo(N.arrayNode().add("/callState").add("/conditions/0/evidence/0"));
    assertThat(policy.path("lockedFieldPaths").toString())
        .contains("/expression", "/valueSummary", "/family", "/role", "/callRef", "/sourceQueryRef", "/conditions/0/expression");
    assertThat(policy.path("endpointCandidates")).isEmpty();
    assertThat(goal.at("/input/allowedChanges/0/fields")).isEqualTo(policy.path("allowedFieldPaths"));
    assertThat(goal.at("/sourceMap/nativeLocalCallStateRepairOwner"))
        .isEqualTo(f.group().at("/sourceMap/nativeLocalCallStateRepairOwner"));
    assertThat(record(goal, RECORD).path("value"))
        .isEqualTo(f.group().at("/input/records/0/value/definition"));
    assertThat(record(goal, "record:sibling").path("value"))
        .isEqualTo(f.group().at("/input/records/1/value/definition"));
    assertThat(goal.at("/input/lockedRecordRefs").toString()).contains("record:sibling");
    assertThat(goal.at("/input/knownIssues").findValuesAsText("issueRef")).contains(ISSUE, "issue:quote");
    assertThat(f.group()).as("Goal preparation must not rewrite the supplied raw definitions").isEqualTo(unchanged);
  }

  @Test
  void unknownOwnerWrongDirectoryNonUiAndMissingProgramIssueCannotSignTheNewPolicy() throws Exception {
    for (String invalid : List.of("owner-missing", "owner-kind", "owner-task", "owner-directory",
        "non-ui", "known-issue-missing", "known-issue-address", "old-contract")) {
      Fixture f = fixture(); ObjectNode map = (ObjectNode) f.group().path("sourceMap");
      switch (invalid) {
        case "owner-missing" -> map.remove("nativeLocalCallStateRepairOwner");
        case "owner-kind" -> ((ObjectNode) map.path("nativeLocalCallStateRepairOwner")).put("kind", "UNKNOWN");
        case "owner-task" -> ((ObjectNode) map.path("nativeLocalCallStateRepairOwner")).put("taskRef", "business:other");
        case "owner-directory" -> ((ObjectNode) map.path("nativeLocalCallStateRepairOwner")).put("directorySha256", "0".repeat(64));
        case "non-ui" -> { ((ObjectNode) f.group().at("/input/records/0/value/definition/family")).put("value", "POST_SAVE_AGGREGATE"); refreshAnchor(f); }
        case "known-issue-missing" -> ((ArrayNode) f.group().at("/input/records/0/value/knownIssues")).remove(0);
        case "known-issue-address" -> ((ObjectNode) f.group().at("/input/records/0/value/knownIssues/0")).put("fieldPath", PATH + "/callRef");
        case "old-contract" -> map.remove("nativeLocalCallStateRepairContract");
        default -> throw new AssertionError(invalid);
      }
      ObjectNode result = derive(f);
      assertThat(result.path("goals")).as(invalid + ": " + result.path("unresolvedTargets")).isEmpty();
      assertThat(result.path("unresolvedTargets").findValuesAsText("recordRef")).as(invalid).contains(RECORD);
    }
  }

  @Test
  void setterIssuesTheOwnerFromItsTaskDirectoryAndRebuildsTheSamePrivateGoals() throws Exception {
    Fixture f = fixture(); ObjectNode tasks = taskDirectory("BUSINESS_BINDING");
    ((ObjectNode) f.group().path("sourceMap")).remove(List.of("nativeLocalCallStateRepairContract", "nativeLocalCallStateRepairOwner"));
    ((ObjectNode) f.group().at("/sourceMap/nativeHandoff")).put("directorySha256", hash(tasks));
    ObjectNode original = f.group().deepCopy();
    var context = context(f, tasks, false);
    var selected = selectContract(context, CONTRACT);
    JsonNode map = selected.preparedGoals().at("/0/sourceMap");
    assertThat(map.path("nativeLocalCallStateRepairContract").asText()).isEqualTo(CONTRACT);
    assertThat(map.path("nativeLocalCallStateRepairOwner"))
        .isEqualTo(N.objectNode().put("taskRef", TASK).put("kind", "BUSINESS_BINDING").put("directorySha256", hash(tasks)));
    assertThat(selected.preparedGoals().at("/0/input")).isEqualTo(original.path("input"));
    assertThat(f.group()).as("selection must not mutate historical goal input or metadata").isEqualTo(original);
    var replay = selectContract(context(f, tasks.deepCopy(), false), CONTRACT);
    assertThat(replay.preparedGoals()).isEqualTo(selected.preparedGoals());
    assertThatThrownBy(() -> selectContract(context, "invented-contract")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> selectContract(context, null)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> selectContract(context(f, tasks, true), CONTRACT)).isInstanceOf(IllegalArgumentException.class);
    for (String invalid : List.of("LOCAL", "UNKNOWN", "missing", "duplicate", "digest")) {
      Fixture bad = fixture(); ObjectNode source = taskDirectory(
          List.of("LOCAL", "UNKNOWN").contains(invalid) ? invalid : "BUSINESS_BINDING");
      if ("missing".equals(invalid)) ((ArrayNode) source.path("tasks")).removeAll();
      if ("duplicate".equals(invalid)) source.withArray("tasks").add(source.at("/tasks/0").deepCopy());
      ((ObjectNode) bad.group().path("sourceMap")).remove(List.of("nativeLocalCallStateRepairContract", "nativeLocalCallStateRepairOwner"));
      ((ObjectNode) bad.group().at("/sourceMap/nativeHandoff"))
          .put("directorySha256", "digest".equals(invalid) ? "0".repeat(64) : hash(source));
      assertThatThrownBy(() -> selectContract(context(bad, source, false), CONTRACT)).as(invalid).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void combinedGoalConsumesOnlyItsBoundUnchangedOperandWitness() throws Exception {
    Fixture f=fixture();ObjectNode map=(ObjectNode)f.group().path("sourceMap");
    ObjectNode definition=(ObjectNode)f.group().at("/input/records/0/value/definition");
    String contract="ontology-native-record-repair-with-local-call-state-and-source-operand";
    map.put("nativeLocalCallStateRepairContract",contract);
    ObjectNode witness=map.putObject("nativeLocalCallStateOperandIssues").putObject(RECORD)
        .put("recordRef",RECORD).put("currentPreimageSha256",hash(definition))
        .put("operandPath","/expression/operands/0").put("operandSha256",hash(definition.at("/expression/operands/0")))
        .put("sourceRun","analysis-run:"+"a".repeat(64)).put("proposalTaskRef","correct:neutral")
        .put("checkTaskRef","check:neutral").put("proposalRawSha256","b".repeat(64))
        .put("checkRawSha256","c".repeat(64)).put("checkResponseSha256","d".repeat(64))
        .put("issuePointer","/recordReview/remainingIssues/0");
    witness.putObject("diagnostic").put("fieldPath","/expression/operands")
        .put("problemCode","BUSINESS_SUPPORT_INSUFFICIENT").put("problem","The recorded input needs source support.");
    ObjectNode result=derive(f);
    assertThat(result.path("goals")).as(result.path("unresolvedTargets").toString()).hasSize(1);
    JsonNode goal=result.at("/goals/0"),policy=goal.at("/sourceMap/nativeRepairPolicy");
    assertThat(policy.path("schemaVersion").asText()).isEqualTo(contract);
    assertThat(policy.path("allowedFieldPaths")).isEqualTo(N.arrayNode()
        .add("/callState").add("/expression/operands/0").add("/conditions/0/evidence/0"));
    assertThat(policy.path("sourceOperandPaths")).isEqualTo(N.arrayNode().add("/expression/operands/0"));
    assertThat(policy.has("operandCandidates")).isFalse();
    assertThat(policy.path("lockedFieldPaths").toString()).contains("/expression/operator","/valueSummary");
    assertThat(goal.at("/input/priorProposal/openReviewQuestions/0/semanticAccepted").asBoolean(true)).isFalse();
    assertThat(goal.at("/input/priorProposal/openReviewQuestions/0/text").asText())
        .isEqualTo(witness.at("/diagnostic/problem").asText());
    witness.put("operandSha256","0".repeat(64));
    ObjectNode rejected=derive(f);
    assertThat(rejected.path("goals")).isEmpty();
    assertThat(rejected.path("unresolvedTargets").findValuesAsText("recordRef")).contains(RECORD);
    ((ObjectNode)map.path("nativeLocalCallStateOperandIssues")).remove(RECORD);
    assertThat(derive(f).path("goals")).isEmpty();
  }

  @Test
  void combinedSetterCannotUseAnOwnerWithoutAuthenticatedCorrectionSessions() throws Exception {
    Fixture f=fixture();ObjectNode tasks=taskDirectory("BUSINESS_BINDING");
    ((ObjectNode)f.group().at("/sourceMap/nativeHandoff")).put("directorySha256",hash(tasks));
    assertThatThrownBy(()->selectContract(context(f,tasks,false),
        "ontology-native-record-repair-with-local-call-state-and-source-operand"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void runtimeCombinationStaysOnTheSameOrdinaryCurrentRoute() throws Exception {
    ObjectNode plan=currentRuntimePlan().put("nativeLocalCallStateRepairContract",
        "ontology-native-record-repair-with-local-call-state-and-source-operand");
    Object parsed=parseRuntimePlan(plan);
    assertThat(access(parsed,"nativeContinuation")).isEqualTo(false);
    assertThat(access(parsed,"document")).isEqualTo(plan);
    ObjectNode replay=(ObjectNode)JSON.parseCanonical(JSON.encodeCanonical(plan));
    assertThat(access(parseRuntimePlan(replay),"document")).isEqualTo(plan);
    ObjectNode mixed=plan.deepCopy().put("nativeExpressionRepairContract",
        "ontology-native-record-repair-with-expression-and-known-issues");
    assertThatThrownBy(()->parseRuntimePlan(mixed)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void runtimePlanKeepsLocalCallStateOnTheOrdinaryCurrentRouteAcrossCanonicalReplay() throws Exception {
    ObjectNode plan = currentRuntimePlan().put("nativeLocalCallStateRepairContract", CONTRACT);
    Object parsed = parseRuntimePlan(plan);
    assertThat(access(parsed, "nativeContinuation")).isEqualTo(false);
    assertThat(access(parsed, "document")).isEqualTo(plan);
    ObjectNode restored = (ObjectNode) JSON.parseCanonical(JSON.encodeCanonical(plan));
    assertThat(access(parseRuntimePlan(restored), "document")).isEqualTo(access(parsed, "document"));
    for (String invalid : List.of("contract", "no-current", "initial-delta", "continuation", "saved-pairs", "expression")) {
      ObjectNode wrong = plan.deepCopy();
      switch (invalid) {
        case "contract" -> wrong.put("nativeLocalCallStateRepairContract", "invented-contract");
        case "no-current" -> wrong.remove("currentNativeReviewRun");
        case "initial-delta" -> { wrong.remove("currentNativeReviewRun"); wrong.put("nativeSourceSelectionMode", "affected-joint-stage"); }
        case "continuation" -> wrong.put("nativeViewContinuation", "native-review-with-retained-reference-cores");
        case "saved-pairs" -> wrong.putObject("nativeSavedMethodPairs").put("file", directory.resolve("pairs.json").toAbsolutePath().toString()).put("sha256", "f".repeat(64));
        case "expression" -> wrong.put("nativeExpressionRepairContract", "ontology-native-record-repair-with-expression-and-known-issues");
        default -> throw new AssertionError(invalid);
      }
      assertThatThrownBy(() -> parseRuntimePlan(wrong)).as(invalid).isInstanceOf(IllegalArgumentException.class);
    }
    assertThat(parseRuntimePlan(currentRuntimePlan())).as("the old ordinary current plan remains legal").isNotNull();
  }

  private ObjectNode derive(Fixture f) throws Exception {
    Method method = OntologyReviewedComposition.class.getDeclaredMethod("appendIssueGuidedRepairGoal",
        ArrayNode.class, ArrayNode.class, ObjectNode.class, ObjectNode.class, JsonNode.class,
        String.class, PrivateModelJobResultStore.class, boolean.class);
    method.setAccessible(true);
    ObjectNode out = N.objectNode(); ArrayNode goals = out.putArray("goals"), unresolved = out.putArray("unresolvedTargets");
    var store = new PrivateModelJobResultStore(directory,
        AnalysisRunId.parse("analysis-run:" + "c".repeat(64)), "ontology-refinement");
    try { method.invoke(null, goals, unresolved, f.group(), f.group().at("/input/records/0"),
        f.member(), "source:neutral", store, false); }
    catch (InvocationTargetException error) {
      if (error.getCause() instanceof RuntimeException runtime) throw runtime;
      if (error.getCause() instanceof Error fatal) throw fatal;
      throw error;
    }
    return out;
  }

  private static Fixture fixture() throws Exception {
    Method create = OntologyNativeLocalCallStateRepairTest.class.getDeclaredMethod("fixture");
    create.setAccessible(true); Object local = create.invoke(null);
    ObjectNode input = field(local, "input").deepCopy(), map = field(local, "sourceMap").deepCopy();
    ObjectNode anchor = field(local, "policy").deepCopy();
    input.put("schemaVersion", "ontology-issue-guided-native-reading");
    ObjectNode before = ((ObjectNode) input.at("/records/0/value")).deepCopy();
    ((ArrayNode) before.at("/expression/operands")).addObject().put("kind", "MEASURE")
        .set("ref", N.objectNode().put("taskRef", "local:dependency").put("category", "measures").put("path", "/ontology/measures/0"));
    ArrayNode wrapped = input.putArray("records");
    ObjectNode value = wrapped.addObject().put("recordRef", RECORD).put("category", "measures").putObject("value");
    value.set("definition", before);
    value.set("nativeRef", N.objectNode().put("taskRef", TASK).put("category", "measures").put("path", PATH));
    ArrayNode issues = value.putArray("knownIssues");
    issues.addObject().put("issueRef", ISSUE).put("code", "ONTOLOGY_CONFIRMED_CALL_PAIR_REQUIRED")
        .put("fieldPath", PATH + "/callState").put("authorKind", "PROGRAM_VALIDATOR")
        .put("expected", "a matching prior CONFIRMED program CallPair with query, call, and ordered arguments")
        .put("actual", "no matching confirmed CallPair").put("severity", "ERROR");
    issues.addObject().put("issueRef", "issue:quote").put("code", "ONTOLOGY_QUOTE_MISMATCH")
        .put("fieldPath", PATH + "/conditions/0/evidence/0").put("authorKind", "PROGRAM_VALIDATOR")
        .put("expected", "one continuous quote in the declared frozen source body")
        .put("actual", "quote, context, source ownership, or retained projection segment did not match").put("severity", "ERROR");
    ObjectNode sibling = wrapped.addObject().put("recordRef", "record:sibling").put("category", "measures").putObject("value");
    sibling.set("nativeRef", N.objectNode().put("taskRef", "local:dependency").put("category", "measures").put("path", "/ontology/measures/0"));
    sibling.putObject("definition").put("businessMeaning", "Retained neutral sibling")
        .putObject("expression").put("operator", "OTHER").putArray("operands");
    sibling.putArray("knownIssues");
    ((ObjectNode) input.path("taskContexts")).set("local:dependency", input.path("taskContexts").path(TASK).deepCopy());
    map.remove("nativeRepairPolicy");
    map.put("nativeCurrentSourceSha256", "c".repeat(64)).put("nativeLocalCallStateRepairContract", CONTRACT);
    map.putObject("nativeHandoff").put("directorySha256", "d".repeat(64));
    map.putObject("nativeLocalCallStateRepairOwner").put("taskRef", TASK).put("kind", "BUSINESS_BINDING").put("directorySha256", "d".repeat(64));
    ObjectNode aliases = map.with("nativeSourceAliases");
    aliases.putObject(TASK).put("S1", "unit:one");
    aliases.putObject("local:dependency").put("S1", "unit:one");
    map.putObject("nativeRecordAnchors").set(RECORD, anchor);
    ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "issue-guided-native-review").put("stage", "READ")
        .withArray("scopeTaskRefs").add("local:dependency");
    ObjectNode group = N.objectNode(); group.set("input", input); group.set("sourceMap", map);
    ObjectNode member = N.objectNode().put("recordRef", RECORD).put("reason", "KNOWN_MECHANICAL_SOURCE_ISSUE");
    member.putArray("repairDiagnostics").addObject().put("fieldPath", PATH + "/callState")
        .put("code", "ONTOLOGY_CONFIRMED_CALL_PAIR_REQUIRED").put("issueRef", ISSUE)
        .put("author", "PROGRAM_VALIDATOR").put("text", "The local quantity has no confirmed program CallPair");
    Fixture result = new Fixture(group, member); refreshAnchor(result); return result;
  }

  /** Constructor reflection supplies neutral values only; no Store/source authentication is exercised. */
  private OntologyReviewedComposition.NativeCurrentCorrectionContext context(
      Fixture f, ObjectNode source, boolean wrongGoalsHash) throws Exception {
    ArrayNode groups = N.arrayNode().add(f.group());
    var handoffConstructor = OntologyNativeReadingHandoff.VerifiedNativeHandoff.class.getDeclaredConstructor(
        org.sourceanalysis.app.runtime.SelectedSourceBasis.class, ObjectNode.class, ObjectNode.class,
        ObjectNode.class, List.class, Path.class);
    handoffConstructor.setAccessible(true);
    var handoff = (OntologyNativeReadingHandoff.VerifiedNativeHandoff) handoffConstructor.newInstance(
        null, source.deepCopy(), N.objectNode(), N.objectNode(), List.of(), directory);
    var reviewConstructor = OntologyReviewedComposition.VerifiedNativeReviews.class.getDeclaredConstructor(
        OntologyNativeReadingHandoff.VerifiedNativeHandoff.class, ObjectNode.class, ObjectNode.class,
        ObjectNode.class, ObjectNode.class, org.sourceanalysis.app.runtime.OntologyRunOutput.class,
        OntologyNativeReadingHandoff.VerifiedTaskGraph.class, String.class, List.class);
    reviewConstructor.setAccessible(true);
    var verified = (OntologyReviewedComposition.VerifiedNativeReviews) reviewConstructor.newInstance(
        handoff, N.objectNode(), N.objectNode(), N.objectNode(), N.objectNode(), null, null,
        wrongGoalsHash ? "0".repeat(64) : hash(groups), List.of(RECORD));
    var constructor = OntologyReviewedComposition.NativeCurrentCorrectionContext.class.getDeclaredConstructor(
        OntologyReviewedComposition.VerifiedNativeReviews.class, ArrayNode.class, ObjectNode.class, Map.class);
    constructor.setAccessible(true);
    return (OntologyReviewedComposition.NativeCurrentCorrectionContext) constructor.newInstance(
        verified, groups, N.objectNode(), Map.of());
  }
  private static ObjectNode taskDirectory(String kind) {
    ObjectNode source = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-handoff").put("sourceKey", "source:neutral");
    source.putArray("tasks").addObject().put("taskRef", TASK).put("kind", kind);
    source.putArray("records"); return source;
  }
  private static OntologyReviewedComposition.NativeCurrentCorrectionContext selectContract(
      OntologyReviewedComposition.NativeCurrentCorrectionContext context, String contract) throws Exception {
    final Method method;
    try { method = context.getClass().getMethod("withLocalCallStateRepairContract", String.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("local call-state contract requires an authenticated directory owner selector", missing); }
    try { return (OntologyReviewedComposition.NativeCurrentCorrectionContext) method.invoke(context, contract); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error fatal) throw fatal;
      throw failure;
    }
  }
  private static ObjectNode currentRuntimePlan() throws Exception {
    Class<?> fixture = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyNativeCurrentCampaignTest");
    var constructor = fixture.getDeclaredConstructor(); constructor.setAccessible(true);
    Method plan = fixture.getDeclaredMethod("plan"); plan.setAccessible(true);
    return ((ObjectNode) plan.invoke(constructor.newInstance())).deepCopy();
  }
  private static Object parseRuntimePlan(ObjectNode plan) throws Exception {
    Class<?> type = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime$SeparatedBusinessPlan");
    Method method = type.getDeclaredMethod("parse", Path.class, byte[].class); method.setAccessible(true);
    try { return method.invoke(null, null, JSON.encodeCanonical(plan).copyToByteArray()); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw failure;
    }
  }
  private static Object access(Object value, String name) throws Exception {
    Method method = value.getClass().getDeclaredMethod(name); method.setAccessible(true); return method.invoke(value);
  }
  private static void refreshAnchor(Fixture f) {
    JsonNode before = f.group().at("/input/records/0/value/definition"); String sha = hash(before);
    ObjectNode anchor = (ObjectNode) f.group().at("/sourceMap/nativeRecordAnchors/record:neutral");
    anchor.put("originalPreimageSha256", sha).put("currentPreimageSha256", sha)
        .put("stableIdentity", OntologyRecordCorrectionLoop.scopedOriginalIdentity("source:neutral", TASK, "measures", PATH, (ObjectNode) before));
    f.member().put("nativeValueSha256", sha);
  }
  private static ObjectNode field(Object fixture, String name) throws Exception {
    Method field = fixture.getClass().getDeclaredMethod(name); field.setAccessible(true); return (ObjectNode) field.invoke(fixture);
  }
  private static JsonNode record(ObjectNode goal, String ref) {
    for (JsonNode row : goal.at("/input/records")) if (ref.equals(row.path("recordRef").asText())) return row;
    throw new AssertionError("record missing: " + ref);
  }
  private static String hash(JsonNode value) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()); }
  private record Fixture(ObjectNode group, ObjectNode member) {}
}
