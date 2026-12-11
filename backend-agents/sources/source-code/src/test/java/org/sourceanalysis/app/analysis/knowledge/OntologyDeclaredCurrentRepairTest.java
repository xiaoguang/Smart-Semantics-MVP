package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Explicit current questions grant no Member acceptance and retain exact source authority. */
class OntologyDeclaredCurrentRepairTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String TARGET = "record:neutral", LOCKED = "context:selection", TASK = "local:neutral";
  @TempDir Path root;

  @Test void anUnreviewedDeclaredTargetBuildsTheSameFiniteAuthorityWithoutAMember() throws Exception {
    Fixture f = fixture(root);
    String originalGoals = hash(f.fullGoals), originalView = hash(f.view);
    var current = register(f, f.declaration);
    ObjectNode preview = current.previewCorrectionDecisions(f.store);
    assertThat(preview.path("unresolvedTargets")).isEmpty();
    assertThat(preview.path("goals")).hasSize(1);
    ObjectNode goal = (ObjectNode) preview.at("/goals/0");
    ObjectNode authorized = authority(current, f.store, null);
    assertThat(goal.path("input")).isEqualTo(authorized.path("input"));
    assertThat(goal.at("/sourceMap/nativeRepairPolicy")).isEqualTo(authorized.at("/sourceMap/nativeRepairPolicy"));
    assertThat(goal.at("/input/allowedChanges/0/fields")).containsExactly(N.textNode("/toEntityRef"), N.textNode("/evidence/0"));
    assertThat(goal.at("/input/codeUnits").findValuesAsText("unitRef")).containsExactly("unit:one");
    assertThat(goal.at("/sourceMap/nativeRepairPolicy/citationUnits")).hasSize(1);
    assertThat(goal.at("/input/records").get(goal.at("/input/records").size() - 1).path("recordRef").asText()).isEqualTo(LOCKED);
    assertThat(goal.at("/input/lockedRecordRefs")).contains(N.textNode(LOCKED));
    assertThat(goal.at("/input/priorProposal/openReviewQuestions")).hasSize(2);
    assertThat(goal.at("/input/priorProposal/confirmedIssues")).isEmpty();
    assertThat(goal.at("/sourceMap/nativeProgramCitationSelection").asText()).isEqualTo("slot-owned-locations");
    Set<String> primary = new HashSet<>();
    for (JsonNode scope : current.preparedScopes().path("scopes"))
      for (JsonNode ref : scope.path("primaryRecordRefs")) primary.add(ref.asText());
    assertThat(primary).containsExactlyInAnyOrder("object:zero", TARGET);
    assertThat(hash(f.fullGoals)).isEqualTo(originalGoals);
    assertThat(hash(f.view)).isEqualTo(originalView);
    assertThat(f.view.at("/nativeReviews/members")).isEmpty();
    assertThat(f.store.ontologyRefinementRecordAttemptSnapshot(f.stable, 3).path("usedAttempts").asInt()).isZero();
  }

  @Test void parentSourceCurrentQuestionAndSelectionDriftCannotRegisterAuthority() throws Exception {
    Fixture f = fixture(root);
    for (String fault : List.of("run", "catalog", "basis", "current", "reason", "field", "unit", "duplicate-unit", "locked-target")) {
      ObjectNode declaration = f.declaration.deepCopy(), q = (ObjectNode) declaration.at("/questions/0");
      switch (fault) {
        case "run" -> declaration.put("sourceRun", "analysis-run:" + "f".repeat(64));
        case "catalog" -> declaration.put("sourceCatalogSha256", "f".repeat(64));
        case "basis" -> declaration.put("sourceBasisKey", "source:foreign");
        case "current" -> q.put("nativeValueSha256", "f".repeat(64));
        case "reason" -> q.put("reason", "MEMBER_ACCEPTED");
        case "field" -> ((ObjectNode) q.at("/repairDiagnostics/0")).put("fieldPath", "/absent");
        case "unit" -> q.putArray("sourceUnitRefs").add("unit:absent");
        case "duplicate-unit" -> q.withArray("sourceUnitRefs").add("unit:one");
        case "locked-target" -> q.putArray("lockedContextRefs").add(TARGET);
      }
      assertThatThrownBy(() -> register(f, declaration)).as(fault).isInstanceOf(IllegalArgumentException.class);
    }
    ObjectNode supplied = (ObjectNode) f.fullGoals.get(0);
    ((ObjectNode) supplied.at("/input/sourceUnits/0")).put("text", "Changed untrusted body");
    assertThatThrownBy(() -> register(f, f.declaration)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void aDeclaredTargetMustHaveItsExactReadableProgramScope() throws Exception {
    Fixture f = fixture(root);
    ((ObjectNode) f.fullScopes.at("/scopes/0")).putArray("readableRecordRefs");
    assertThatThrownBy(() -> register(f, f.declaration)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void oneScopeKeepsOldResponsibilitiesAndAnExistingMemberCannotDuplicateTheDirectGoal() throws Exception {
    Fixture f = fixture(root, true);
    ObjectNode member = f.view.with("nativeReviews").withArray("members").addObject().put("recordRef", TARGET)
        .put("nativeValueSha256", f.declaration.at("/questions/0/nativeValueSha256").asText())
        .put("proposalRawSha256", "a".repeat(64)).put("checkRawSha256", "b".repeat(64))
        .put("reason", "MEMBER_REQUIRES_FURTHER_READING");
    member.putObject("claim").put("disposition", "ISSUE").put("field", "/toEntityRef")
        .put("text", "An existing independently checked question").put("problemCode", "REFERENCE");
    member.putObject("independentReview").put("decision", "ACCEPT");
    var current = register(f, f.declaration);
    assertThat(current.preparedScopes().path("scopes")).hasSize(1);
    assertThat(current.preparedScopes().at("/scopes/0/primaryRecordRefs"))
        .containsExactly(N.textNode("object:zero"), N.textNode(TARGET));
    ObjectNode preview = current.previewCorrectionDecisions(f.store);
    assertThat(preview.path("goals")).hasSize(1); assertThat(preview.path("unresolvedTargets")).isEmpty();
    assertThat(f.view.at("/nativeReviews/members")).hasSize(1);
  }

  @Test void currentPreimageIsUsedWhileTheOriginalAnchorAndIdentityStayFixed() throws Exception {
    Fixture f = fixture(root);
    ObjectNode before = (ObjectNode) f.fullGoals.at("/0/input/records/0/value/definition");
    ObjectNode currentValue = before.deepCopy().put("meaning", "An already adopted current description");
    f.view.with("nativeCorrections").with("currentDefinitions").set(TARGET, currentValue);
    ((ObjectNode) f.declaration.at("/questions/0")).put("nativeValueSha256", hash(currentValue));
    ObjectNode goal = (ObjectNode) register(f, f.declaration).previewCorrectionDecisions(f.store).at("/goals/0");
    assertThat(goal.at("/sourceMap/nativeRepairPolicy/originalPreimageSha256").asText()).isEqualTo(hash(before));
    assertThat(goal.at("/sourceMap/nativeRepairPolicy/currentPreimageSha256").asText()).isEqualTo(hash(currentValue));
    assertThat(goal.at("/sourceMap/nativeRepairPolicy/stableIdentity").asText()).isEqualTo(f.stable);
    assertThat(goal.at("/input/records/0/value")).isEqualTo(currentValue);
  }

  @Test void aForgedAnchorOrAChangedSelectedBodyCannotSupplySavedAuthority() throws Exception {
    Fixture f = fixture(root);
    ObjectNode anchor = (ObjectNode) f.fullGoals.at("/0/sourceMap/nativeRecordAnchors").path(TARGET);
    JsonNode raw = anchor.path("originalRawSha256"); anchor.put("originalRawSha256", "f".repeat(64));
    assertThatThrownBy(() -> register(f, f.declaration)).isInstanceOf(IllegalArgumentException.class);
    anchor.set("originalRawSha256", raw);
    var current = register(f, f.declaration);
    for (JsonNode goal : current.preparedGoals()) if (goal.at("/sourceMap/nativeDeclaredCurrentRepairQuestions").isArray())
      ((ObjectNode) goal.at("/input/sourceUnits/0")).put("text", "Changed after registration");
    assertThatThrownBy(() -> authority(current, f.store, null)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void historicalDirectoryAndModernMaterialUseTheSameAuthenticatedExpectedProjection() throws Exception {
    for (boolean sameScope : List.of(false, true)) {
      Fixture f = fixture(root.resolve(sameScope ? "same-scope" : "new-scope"), sameScope, true);
      String directoryBefore = hash(f.handoff.directory()), suppliedBefore = hash(f.fullGoals);
      assertThat(f.handoff.directory().at("/tasks/0/readingContext").has("businessUses")).isFalse();
      assertThat(f.fullGoals.at("/0/input/taskContexts").path(TASK).path("businessUses")).hasSize(1);
      assertThatCode(() -> register(f, f.declaration)).doesNotThrowAnyException();
      var current = register(f, f.declaration);
      ObjectNode goal = (ObjectNode) current.previewCorrectionDecisions(f.store).at("/goals/0");
      assertThat(goal.at("/input/taskContexts").path(TASK))
          .isEqualTo(f.fullGoals.at("/0/input/taskContexts").path(TASK));
      assertThat(goal.path("input")).isEqualTo(authority(current, f.store, null).path("input"));
      assertThat(hash(f.handoff.directory())).isEqualTo(directoryBefore);
      assertThat(hash(f.fullGoals)).isEqualTo(suppliedBefore);
    }
  }

  @Test void suppliedUseTamperingIsRejectedRatherThanOverwrittenByTheExpectedProjection() throws Exception {
    Fixture f = fixture(root, false, true);
    ((ObjectNode) f.fullGoals.at("/0/input/taskContexts").path(TASK).at("/businessUses/0"))
        .put("role", "TAMPERED_ROLE");
    String before = hash(f.fullGoals);
    assertThatThrownBy(() -> register(f, f.declaration)).isInstanceOf(IllegalArgumentException.class);
    assertThat(hash(f.fullGoals)).isEqualTo(before);
    assertThat(f.handoff.directory().at("/tasks/0/readingContext").has("businessUses")).isFalse();
  }

  @Test void registeredSupplementalAuthorityIsBoundBeforeBuildingTheScopeWithoutNewEvents() throws Exception {
    Fixture f = fixture(root);
    var budget = f.store.bindOntologyReadingBudget("a".repeat(64), List.of("entry:neutral"), 8, 1);
    ArrayNode origins = N.arrayNode();
    for (int round = 1; round <= 3; round++) {
      String task = "prior-" + round, fp = Integer.toString(round).repeat(64);
      String key = f.store.ontologyReadingAttemptKey("ontology-refinement", task, fp);
      f.store.reserveOntologyReadingRecordStart(budget, f.stable, round, key, task, fp);
      f.store.observeOntologyReadingStart(budget, key); f.store.finishOntologyReadingStart(budget, key, true);
      ObjectNode outcome = N.objectNode().put("taskKey", task);
      outcome.putObject("metadata").put("inputFingerprint", fp).put("requestStarted", true).put("requestEnded", true);
      f.store.writeOntologyOutcome(task, outcome);
      origins.add(f.store.ontologyRefinementRecordAttemptOrigin(f.stable, round, 3).orElseThrow());
    }
    f.store.bindOntologyNativeRecordCorrectionAnchor(budget, budget.sourceBasisSha256(), TASK,
        "relations", "/ontology/relations/0", "b".repeat(64), f.stable);
    ObjectNode history = N.objectNode(); history.set("snapshot", f.store.ontologyRefinementRecordAttemptSnapshot(f.stable, 3)); history.set("origins", origins);
    ObjectNode descriptor = N.objectNode().put("schemaVersion", "ontology-native-supplemental-correction-allowance")
        .put("stableIdentity", f.stable).put("cohortId", budget.cohortId()).put("sourceBasisSha256", budget.sourceBasisSha256())
        .put("originalTaskRef", TASK).put("category", "relations").put("path", "/ontology/relations/0")
        .put("originalSourceReceiptSha256", "b".repeat(64)).put("baseHistorySha256", hash(history))
        .put("authorizationSha256", "c".repeat(64)).put("mechanismGateSha256", "d".repeat(64));
    var token = f.store.bindOntologySupplementalCorrectionAllowance(budget, descriptor);
    ObjectNode before = f.store.ontologyReadingBudget(budget), slot = f.store.ontologySupplementalCorrectionSnapshot(token);
    ObjectNode goal = authority(register(f, f.declaration), f.store, token);
    assertThat(goal.path("scopeRef").asText()).isEqualTo(OntologyBusinessRefiner.supplementalCorrectionScope(token));
    assertThat(goal.at("/input/scopeRef")).isEqualTo(goal.path("scopeRef"));
    assertThat(goal.at("/sourceMap/nativeSupplementalCorrectionAllowance")).isEqualTo(descriptor);
    assertThat(f.store.ontologyReadingBudget(budget)).isEqualTo(before);
    assertThat(f.store.ontologySupplementalCorrectionSnapshot(token)).isEqualTo(slot);
  }

  @Test void declaredOperationImportsOnlyItsCompleteCurrentLockedActionWithoutExpandingScope() throws Exception {
    ActionContextFixture f = actionContextFixture();ObjectNode before = f.goal.deepCopy();
    importLockedAction(f);
    assertThat(f.goal.at("/input/records")).hasSize(2);
    JsonNode row = f.goal.at("/input/records/1");
    assertThat(row.path("recordRef").asText()).isEqualTo("action:save");
    assertThat(row.path("category").asText()).isEqualTo("actions");
    assertThat(row.at("/value/nativeRef")).isEqualTo(f.originals.get("action:save").path("nativeRef"));
    assertThat(row.at("/value/definition")).isEqualTo(f.currentValues.get("action:save"));
    assertThat(row.at("/value/knownIssues")).isEqualTo(f.originals.get("action:save").path("issues"));
    assertThat(f.goal.at("/sourceMap/nativeRecordAnchors/action:save"))
        .isEqualTo(f.originals.get("action:save").path("originalAnchor"));
    for (String pointer : List.of("/input/taskContexts", "/input/codeUnits", "/input/sourceUnits", "/input/questions",
        "/sourceMap/scopedReadingTask", "/input/allowedChanges"))assertThat(f.goal.at(pointer)).as(pointer).isEqualTo(before.at(pointer));
    ObjectNode once = f.goal.deepCopy();importLockedAction(f);assertThat(f.goal).isEqualTo(once);
  }

  @Test void missingLockedActionCannotBorrowAnotherTaskOperationOrPermission() throws Exception {
    for (String fault : List.of("not-operation", "not-text-field", "category", "native-category", "unreadable", "task-not-scoped", "task-context-missing", "no-current-value", "anchor-drift")) {
      ActionContextFixture f = actionContextFixture();
      switch (fault) {
        case "not-operation" -> ((ObjectNode) f.question.at("/repairDiagnostics/0")).putArray("operationRefs").add("action:another");
        case "not-text-field" -> ((ObjectNode) f.question.at("/repairDiagnostics/0")).put("fieldPath", "/toEntityRef");
        case "category" -> f.originals.get("action:save").put("category", "entities");
        case "native-category" -> ((ObjectNode) f.originals.get("action:save").path("nativeRef")).put("category", "entities");
        case "unreadable" -> ((ObjectNode) f.provenance.at("/taskAuthentication").path(TASK)).put("readable", false);
        case "task-not-scoped" -> ((ObjectNode) f.goal.at("/sourceMap/scopedReadingTask")).putArray("scopeTaskRefs");
        case "task-context-missing" -> ((ObjectNode) f.goal.at("/input/taskContexts")).remove(TASK);
        case "no-current-value" -> f.currentValues.clear();
        case "anchor-drift" -> ((ObjectNode) f.goal.at("/sourceMap/nativeRecordAnchors")).putObject("action:save").put("originalRawSha256", "f".repeat(64));
      }
      ObjectNode before = f.goal.deepCopy();
      assertThatThrownBy(() -> importLockedAction(f)).as(fault).isInstanceOf(IllegalArgumentException.class);
      assertThat(f.goal).as(fault).isEqualTo(before);
    }
  }

  @Test void undeclaredActionIsNotImportedAndAnExistingOriginalOrCurrentValueIsNotRewritten() throws Exception {
    ActionContextFixture unselected = actionContextFixture();unselected.question.putArray("lockedContextRefs");
    ObjectNode untouched = unselected.goal.deepCopy();importLockedAction(unselected);assertThat(unselected.goal).isEqualTo(untouched);
    for (boolean current : List.of(false, true)) {
      ActionContextFixture f = actionContextFixture();ObjectNode original = f.originals.get("action:save");
      ObjectNode row = f.goal.with("input").withArray("records").addObject().put("recordRef", "action:save").put("category", "actions");
      ObjectNode value = row.putObject("value");value.set("nativeRef", original.path("nativeRef").deepCopy());
      value.set("definition", current ? f.currentValues.get("action:save").deepCopy() : original.path("nativeValue").deepCopy());
      value.putArray("knownIssues");ObjectNode before = f.goal.deepCopy();importLockedAction(f);assertThat(f.goal).isEqualTo(before);
      ((ObjectNode) value.path("definition")).put("meaning", "Forged third value");
      assertThatThrownBy(() -> importLockedAction(f)).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test void aBadSecondLockedOperationDoesNotLeaveTheFirstOneImported() throws Exception {
    ActionContextFixture f = actionContextFixture();
    ObjectNode other = f.originals.get("action:save").deepCopy().put("recordRef", "action:other");
    ((ObjectNode) other.path("nativeRef")).put("category", "entities").put("path", "/ontology/entities/9");
    f.originals.put("action:other", other);f.currentValues.put("action:other", f.currentValues.get("action:save").deepCopy());
    f.question.withArray("lockedContextRefs").add("action:other");
    ((ObjectNode) f.question.at("/repairDiagnostics/0")).withArray("operationRefs").add("action:other");
    ObjectNode before = f.goal.deepCopy();
    assertThatThrownBy(() -> importLockedAction(f)).isInstanceOf(IllegalArgumentException.class);
    assertThat(f.goal).isEqualTo(before);
  }

  @Test void actualRepairBuilderAndMaterialKeepEveryIncludedCandidateOriginUseContext() throws Exception {
    Fixture f = fixture(root);ObjectNode group = originContextGroup(f);
    ObjectNode inputBefore = ((ObjectNode) group.path("input")).deepCopy();ObjectNode scopeBefore = ((ObjectNode) group.at("/sourceMap/scopedReadingTask")).deepCopy();
    ArrayNode goals = buildOriginContextCorrection(f, group);
    assertThat(goals).hasSize(1);ObjectNode goal = (ObjectNode) goals.get(0);
    var prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", (ObjectNode) goal.path("input"), (ObjectNode) goal.path("sourceMap"));
    JsonNode actual = JSON.parseCanonical(prepared.request().untrustedInputJson());
    for (String task : List.of(TASK, "reference:one", "local:other-use"))
      assertThat(actual.path("taskContexts").path(task)).as(task).isEqualTo(inputBefore.path("taskContexts").path(task));
    assertThat(actual.path("taskContexts").has("reference:unused")).isFalse();
    assertThat(goal.at("/sourceMap/scopedReadingTask/scopeTaskRefs")).isEqualTo(scopeBefore.path("scopeTaskRefs"));
    assertThat(goal.at("/input/sourceUnits")).isEqualTo(inputBefore.path("sourceUnits"));
    assertThat(actual.path("codeUnits")).isEqualTo(inputBefore.path("codeUnits"));
    assertThat(OntologyRefinementMaterial.authenticateNativeRepairPresentedInput((ObjectNode) actual, (ObjectNode) goal.path("sourceMap")))
        .isEqualTo(goal.path("input"));
    assertThat(actual.at("/recordContexts/object:one/valueSha256").asText()).isEqualTo(hash(inputBefore.at("/records/2/value/definition")));
    assertThat(actual.at("/allowedChanges/0/recordRef").asText()).isEqualTo(TARGET);
    assertThat(group.path("input")).isEqualTo(inputBefore);
  }

  @Test void candidateOriginCannotImportOutOfScopeMissingOrStaleContextsIntoActualMaterial() throws Exception {
    for (String fault : List.of("scope", "missing-context", "missing-uses", "origin-value", "candidate-value", "candidate-task")) {
      Fixture f = fixture(root.resolve(fault));ObjectNode group = originContextGroup(f);
      switch (fault) {
        case "scope" -> ((ObjectNode) group.at("/sourceMap/scopedReadingTask")).putArray("scopeTaskRefs").add(TASK).add("local:other-use");
        case "missing-context" -> ((ObjectNode) group.at("/input/taskContexts")).remove("reference:one");
        case "missing-uses" -> ((ObjectNode) group.at("/input/taskContexts/reference:one")).remove("businessUses");
        case "origin-value" -> ((ObjectNode) group.at("/sourceMap/nativeEndpointScopeOrigins/object:one/0")).put("valueSha256", "f".repeat(64));
        case "candidate-value" -> ((ObjectNode) group.at("/sourceMap/nativeRecordContexts/object:one")).put("valueSha256", "f".repeat(64));
        case "candidate-task" -> ((ObjectNode) group.at("/sourceMap/nativeEndpointScopeOrigins/object:one/0")).put("candidateTaskRef", "local:other-use");
      }
      assertThat(buildOriginContextCorrection(f, group)).as(fault).isEmpty();
    }
  }

  private static ObjectNode originContextGroup(Fixture f) {
    ObjectNode group = ((ObjectNode) f.fullGoals.get(0)).deepCopy(), input = (ObjectNode) group.path("input"), map = (ObjectNode) group.path("sourceMap");
    map.put("nativeEndpointContextRepresentation", "frozen-endpoint-definitions-with-use-origins");
    ObjectNode contexts = (ObjectNode) input.path("taskContexts");
    for (String task : List.of("reference:one", "local:other-use")) {
      ObjectNode context = ((ObjectNode) contexts.path(TASK)).deepCopy();
      context.withArray("businessUses").addObject().put("useRef", task + ":selection").put("role", "SOURCE_SELECTION");
      contexts.set(task, context);((ObjectNode) map.path("scopedReadingTask")).withArray("scopeTaskRefs").add(task);
    }
    ObjectNode selectedSource = N.objectNode().put("taskRef", "local:other-use").put("category", "sourceObservations").put("path", "/sourceObservations/K9");
    String sha = hash(input.at("/records/2/value/definition"));
    ObjectNode metadata = map.putObject("nativeRecordContexts").putObject("object:one").put("qualification", "FROZEN_ENDPOINT_CANDIDATE")
        .put("useTaskRef", TASK).put("valueSha256", sha).put("referenceTaskRef", "reference:one").put("scopeRef", "comparison-1");
    metadata.set("selectedSource", selectedSource.deepCopy());metadata.putObject("candidateState").put("recordValidationState", "KNOWN_ISSUE_OPEN").putArray("knownIssues");
    ObjectNode origins = map.putObject("nativeEndpointScopeOrigins");
    ObjectNode origin = origins.putArray("object:one").addObject().put("referenceTaskRef", "reference:one").put("currentTaskRef", "local:other-use")
        .put("candidateTaskRef", TASK).put("comparisonRef", "comparison-1").put("valueSha256", sha);
    origin.set("selectedSource", selectedSource);
    origins.putArray("record:unused").addObject().put("referenceTaskRef", "reference:unused").put("currentTaskRef", "local:absent")
        .put("candidateTaskRef", "local:absent").put("valueSha256", "f".repeat(64));
    return group;
  }

  private static ArrayNode buildOriginContextCorrection(Fixture f, ObjectNode group) throws Exception {
    ArrayNode goals = N.arrayNode(), unresolved = N.arrayNode();
    Method method = OntologyReviewedComposition.class.getDeclaredMethod("appendIssueGuidedRepairGoal", ArrayNode.class,
        ArrayNode.class, ObjectNode.class, ObjectNode.class, JsonNode.class, String.class, PrivateModelJobResultStore.class, boolean.class);
    method.setAccessible(true);
    try { method.invoke(null, goals, unresolved, group, group.at("/input/records/0"), f.declaration.at("/questions/0"), "source:neutral", f.store, true); }
    catch (InvocationTargetException failure) { if (failure.getCause() instanceof RuntimeException cause)throw cause;throw failure; }
    return goals;
  }

  private static ActionContextFixture actionContextFixture() {
    ObjectNode goal = N.objectNode(), input = goal.putObject("input"), map = goal.putObject("sourceMap");
    ObjectNode relation = input.putArray("records").addObject().put("recordRef", TARGET).put("category", "relations");
    relation.putObject("value").set("nativeRef", typed("relations", "/ontology/relations/0"));
    ((ObjectNode) relation.path("value")).putObject("definition").putArray("conditions").addObject().put("meaning", "Existing bounded operation condition");
    input.putObject("taskContexts").putObject(TASK).putObject("entityAliases");
    input.putArray("codeUnits");input.putArray("sourceUnits");input.putArray("questions");input.putArray("allowedChanges");
    map.putObject("scopedReadingTask").putArray("scopeTaskRefs").add(TASK);map.putObject("nativeRecordAnchors");
    ObjectNode original = N.objectNode().put("recordRef", "action:save").put("category", "actions").put("recordValidationState", "KNOWN_ISSUE_OPEN");
    original.set("nativeRef", typed("actions", "/ontology/actions/0"));original.putObject("nativeValue").put("meaning", "Original saved operation");
    original.putArray("issues").addObject().put("issueRef", "issue:original").put("code", "REVIEW_PENDING");
    original.putObject("originalAnchor").put("originalRawSha256", "a".repeat(64)).put("originalPreimageSha256", hash(original.path("nativeValue")));
    ObjectNode current = N.objectNode().put("meaning", "Already adopted current operation");
    current.putArray("effects").addObject().put("meaning", "Full existing current effect");
    ObjectNode provenance = N.objectNode();provenance.putObject("taskAuthentication").putObject(TASK).put("readable", true);
    ObjectNode question = N.objectNode().put("recordRef", TARGET);
    question.putArray("lockedContextRefs").add("action:save");
    question.putArray("repairDiagnostics").addObject().put("fieldPath", "/conditions/0/meaning").putArray("operationRefs").add("action:save");
    return new ActionContextFixture(goal, new LinkedHashMap<>(Map.of("action:save", original)), provenance,
        new LinkedHashMap<>(Map.of("action:save", current)), question);
  }

  private static void importLockedAction(ActionContextFixture f) throws Exception {
    Method method;
    try { method = OntologyReviewedComposition.class.getDeclaredMethod("appendDeclaredLockedActionContexts",
        ObjectNode.class, Map.class, ObjectNode.class, Map.class, ObjectNode.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("Missing exact locked action context consumer", missing); }
    method.setAccessible(true);
    try { method.invoke(null, f.goal, f.originals, f.provenance, f.currentValues, f.question); }
    catch (InvocationTargetException failure) { if (failure.getCause() instanceof RuntimeException cause)throw cause;throw failure; }
  }

  private record ActionContextFixture(ObjectNode goal, Map<String,ObjectNode> originals, ObjectNode provenance,
      Map<String,JsonNode> currentValues, ObjectNode question) {}

  private static OntologyReviewedComposition.NativeCurrentCorrectionContext register(Fixture f, ObjectNode declaration) throws Exception {
    Method method;
    try { method = f.context.getClass().getMethod("withDeclaredCurrentRepairQuestions", ObjectNode.class, ArrayNode.class, ObjectNode.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("Current authority cannot register an explicit question without a Member", missing); }
    try { return (OntologyReviewedComposition.NativeCurrentCorrectionContext) method.invoke(f.context, f.fullScopes, f.fullGoals, declaration); }
    catch (InvocationTargetException failed) { if (failed.getCause() instanceof Exception cause) throw cause; throw failed; }
  }

  private static ObjectNode authority(OntologyReviewedComposition.NativeCurrentCorrectionContext context,
      PrivateModelJobResultStore store, PrivateModelJobResultStore.SupplementalCorrectionBinding allowance) throws Exception {
    Method method = context.getClass().getDeclaredMethod("prepareSavedMethodGoalAuthority", String.class,
        PrivateModelJobResultStore.class, PrivateModelJobResultStore.SupplementalCorrectionBinding.class);
    method.setAccessible(true);
    try { return (ObjectNode) method.invoke(context, TARGET, store, allowance); }
    catch (InvocationTargetException failed) { if (failed.getCause() instanceof Exception cause) throw cause; throw failed; }
  }

  private record Fixture(OntologyReviewedComposition.NativeCurrentCorrectionContext context, ObjectNode fullScopes,
      ArrayNode fullGoals, ObjectNode declaration, ObjectNode view, PrivateModelJobResultStore store, String stable,
      OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff) {}

  private static Fixture fixture(Path root) throws Exception { return fixture(root, false); }

  private static Fixture fixture(Path root, boolean sameScope) throws Exception { return fixture(root, sameScope, false); }

  private static Fixture fixture(Path root, boolean sameScope, boolean legacyUses) throws Exception {
    java.nio.file.Files.createDirectories(root);
    ObjectNode before = N.objectNode().put("meaning", "A bounded relation");
    before.set("fromEntityRef", typed("entities", "/ontology/entities/0")); before.set("toEntityRef", typed("entities", "/ontology/entities/1"));
    before.putArray("evidence").addObject().put("sourceRef", "S1").put("quote", "MAIN").put("contextBefore", "").put("contextAfter", "");
    ObjectNode repair = OntologyNativeIssueRepairTest.repairInput(before);
    ObjectNode input = repair.deepCopy(); input.remove(List.of("priorProposal", "errors", "lockedRecordRefs"));
    input.put("schemaVersion", "ontology-issue-guided-native-reading").put("scopeRef", "scope:new");
    ((ObjectNode) input.at("/allowedChanges/0")).putArray("fields");
    ((ObjectNode) input.at("/allowedChanges/0")).putArray("statementKinds").add("MEMBER_REVIEW");
    ((ObjectNode) input.at("/questions/0")).putArray("requestedFacets").add("MEMBER_REVIEW");
    ArrayNode rows = input.putArray("records");
    for (JsonNode original : repair.path("records")) {
      ObjectNode row = rows.addObject().put("recordRef", original.path("recordRef").asText()).put("category", original.path("category").asText());
      ObjectNode value = row.putObject("value"); value.set("nativeRef", original.path("nativeRef").deepCopy()); value.set("definition", original.path("value").deepCopy()); value.putArray("knownIssues");
    }
    ObjectNode locked = rows.addObject().put("recordRef", LOCKED).put("category", "sourceObservations").putObject("value");
    locked.set("nativeRef", typed("sourceObservations", "/sourceObservations/K1")); locked.putObject("definition").put("meaning", "Original selector context"); locked.putArray("knownIssues");
    ObjectNode context = input.putObject("taskContexts").putObject(TASK); context.putArray("businessUses");
    for (String name : List.of("entityAliases", "endpointScopes", "relationBindings")) context.putObject(name);
    ((ObjectNode) input.at("/sourceUnits/0")).put("text", "MAIN\nCONTEXT\nEND");
    ((ObjectNode) input.at("/codeUnits/0")).put("endLine", 3);
    input.withArray("sourceUnits").addObject().put("sourceRef", "source:two").put("text", "OTHER");
    input.withArray("codeUnits").addObject().put("unitRef", "unit:two").put("sourceRef", "source:two").put("startLine", 1).put("endLine", 1);
    ObjectNode directory = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-handoff").put("sourceKey", "source:neutral");
    directory.putObject("sourceCheckpoints").putObject("base").putObject("checkpoint").putObject("moduleReceiptSha256").put("value", "b".repeat(64));
    ArrayNode originals = directory.putArray("records");
    for (JsonNode row : rows) {
      ObjectNode original = originals.addObject().put("recordRef", row.path("recordRef").asText()).put("category", row.at("/value/nativeRef/category").asText())
          .put("recordValidationState", "VALID_FOR_REVIEW").put("originCheckpointRef", "base");
      original.set("nativeRef", row.at("/value/nativeRef").deepCopy()); original.set("nativeValue", row.at("/value/definition").deepCopy()); original.putArray("issues");
    }
    directory.putArray("tasks").addObject().put("taskRef", TASK).set("readingContext", context.deepCopy());
    ObjectNode packet = N.objectNode(); packet.set("sourceUnits", input.path("sourceUnits").deepCopy()); packet.set("codeUnits", input.path("codeUnits").deepCopy());
    packet.putObject("taskCodeUnits").putArray(TASK).add("unit:one").add("unit:two"); packet.putObject("taskSourceAliases").putObject(TASK).put("S1", "unit:one").put("S2", "unit:two");
    ObjectNode provenance = N.objectNode().put("directorySha256", hash(directory)).put("sourcePacketSha256", hash(packet)); provenance.putObject("taskAuthentication").putObject(TASK).put("readable", true);
    ObjectNode map = OntologyNativeReviewMaterialTest.binding("READ", "read:new");
    map.put("nativeReadingRepresentation", OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION)
        .put("nativeRepairRepresentation", "referenced-source-context").put("nativeProgramCitationSelection", "slot-owned-locations")
        .put("nativeCurrentValidation", "program-located-citation-support");
    ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "issue-guided-native-review").put("scopeRef", "scope:new").putArray("scopeTaskRefs").add(TASK);
    map.set("nativeSourceAliases", packet.path("taskSourceAliases").deepCopy());
    ObjectNode anchor = map.putObject("nativeRecordAnchors").putObject(TARGET).put("sourceBasisKey", "source:neutral").put("originalTaskKey", TASK)
        .put("category", "relations").put("recordPath", "/ontology/relations/0").put("originalPreimageSha256", hash(before))
        .put("originalRawSha256", "a".repeat(64)).put("originalResponseSha256", "b".repeat(64));
    String stable = OntologyRecordCorrectionPolicy.identity("source:neutral", TASK, "relations", null, "/ontology/relations/0", hash(before)); anchor.put("stableIdentity", stable);
    ((ObjectNode) originals.get(0)).set("originalAnchor", anchor.deepCopy());
    provenance.put("directorySha256", hash(directory));
    ObjectNode goal = N.objectNode().put("scopeRef", "scope:new").put("initialStage", "READ"); goal.set("input", input); goal.set("sourceMap", map);
    ObjectNode fullScopes = scopes("scope:new", TARGET, rows);
    map.putObject("nativeHandoff").put("directorySha256", provenance.path("directorySha256").asText()).put("sourcePacketSha256", provenance.path("sourcePacketSha256").asText()).put("scopePlanSha256", hash(fullScopes));
    String priorScope = sameScope ? "scope:new" : "scope:old";
    ObjectNode parentScopes = scopes(priorScope, "object:zero", rows);
    ObjectNode parent = goal.deepCopy().put("scopeRef", priorScope); ((ObjectNode) parent.path("input")).put("scopeRef", priorScope);
    ((ObjectNode) parent.at("/input/questions/0")).putArray("targetRefs").add("object:zero");
    ArrayNode parents = N.arrayNode().add(parent);
    ObjectNode view = N.objectNode(); view.putObject("nativeReviews").putArray("members"); view.putObject("nativeCorrections").putObject("currentDefinitions");
    ObjectNode proof = N.objectNode().put("sourceRun", "analysis-run:" + "e".repeat(64)); proof.putObject("catalogRef").putObject("sha256").put("value", "d".repeat(64));
    var hc = OntologyNativeReadingHandoff.VerifiedNativeHandoff.class.getDeclaredConstructors()[0]; hc.setAccessible(true);
    var handoff = (OntologyNativeReadingHandoff.VerifiedNativeHandoff) hc.newInstance(
        legacyUses ? OntologyAdditionalMemberReviewScopeTest.handoff().basis() : null,
        directory, packet, provenance, List.of(), root);
    ArrayNode fullGoals = N.arrayNode().add(goal);
    if (legacyUses) {
      ((ObjectNode) directory.at("/tasks/0/readingContext")).remove("businessUses");
      ((ObjectNode) directory.at("/tasks/0")).put("originCheckpointRef", "base");
      installPreparedUses(root, directory, provenance);
      provenance.put("directorySha256", hash(directory));
      // The existing currentCorrections path authenticates its operation-owned parent goals.
      for (JsonNode parentGoal : parents) for (JsonNode taskContext : parentGoal.at("/input/taskContexts"))
        ((ObjectNode) taskContext).remove("businessUses");
      handoff.withAuthenticatedUseContexts(parents);
      fullGoals = OntologyRefinementMaterial.prepareIssueGuidedNativeReviewGoals(handoff, fullScopes,
          (ObjectNode) map.at("/scopedReadingTask/modelConfiguration"), OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION);
      ((ObjectNode) fullGoals.at("/0/sourceMap")).put("nativeProgramCitationSelection", "slot-owned-locations")
          .put("nativeCurrentValidation", "program-located-citation-support");
    }
    var vc = OntologyReviewedComposition.VerifiedNativeReviews.class.getDeclaredConstructors()[0]; vc.setAccessible(true);
    ObjectNode binding = N.objectNode().put("cohortId", "c".repeat(64)); ObjectNode report = N.objectNode().put("unknownStarts", 0); report.putArray("dispositions");
    var verified = vc.newInstance(handoff, view, parentScopes, report, binding, null, null, hash(parents), List.of("object:zero"));
    var cc = OntologyReviewedComposition.NativeCurrentCorrectionContext.class.getDeclaredConstructor(OntologyReviewedComposition.VerifiedNativeReviews.class, ArrayNode.class, ObjectNode.class, Map.class); cc.setAccessible(true);
    var current = (OntologyReviewedComposition.NativeCurrentCorrectionContext) cc.newInstance(verified, parents, proof, Map.of());
    ObjectNode declaration = N.objectNode().put("schemaVersion", "ontology-declared-current-record-repairs").put("sourceRun", proof.path("sourceRun").asText())
        .put("sourceCatalogSha256", "d".repeat(64)).put("sourceBasisKey", "source:neutral");
    ObjectNode question = declaration.putArray("questions").addObject().put("recordRef", TARGET).put("nativeValueSha256", hash(before)).put("reason", "DECLARED_REVIEW_QUESTION");
    for (String path : List.of("/toEntityRef", "/evidence/0")) question.withArray("repairDiagnostics").addObject().put("fieldPath", path).put("text", "Independently review the exact existing claim")
        .put("author", "SOURCE_REVIEW_QUESTION").put("problemCode", "UNCONFIRMED_REVIEW_QUESTION");
    question.putArray("sourceUnitRefs").add("unit:one"); question.putArray("lockedContextRefs").add(LOCKED);
    var store = new PrivateModelJobResultStore(root, AnalysisRunId.parse("analysis-run:" + "c".repeat(64)), "ontology-refinement");
    return new Fixture(current, fullScopes, fullGoals, declaration, view, store, stable, handoff);
  }

  private static void installPreparedUses(Path root, ObjectNode directory, ObjectNode provenance) throws Exception {
    String owner = "analysis-run:" + "e".repeat(64);
    ObjectNode address = ((ObjectNode) directory.at("/sourceCheckpoints/base/checkpoint")).putObject("address");
    address.putObject("runId").put("value", owner); address.put("analysisStepKey", "FLOW_INTERPRETATION");
    ObjectNode input = N.objectNode(); input.putObject("task").put("taskRef", TASK);
    input.putArray("uses").addObject().put("useRef", "use:neutral").put("role", "PAGE_OPERATION");
    ObjectNode runtime = N.objectNode().put("upstreamProvider", "fixture").put("model", "fixture")
        .put("reasoningEffort", "low").put("sandbox", "fixture");
    ObjectNode outcome = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.blocked(
        TASK, org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.LOCAL,
        "ontologySingleEntry", "NEUTRAL_PREPARED_MATERIAL").toJson();
    outcome.put("status", "CAPACITY_BLOCKED");
    ObjectNode metadata = (ObjectNode) outcome.path("completeMetadata");
    metadata.put("providerBindingKey", "fixture").put("quotaScope", "fixture"); metadata.set("expectedRuntimeIdentity", runtime);
    ObjectNode prepared = outcome.putObject("preparedSnapshot").put("schemaVersion", "ontology-use-prepared-v1")
        .put("taskRef", TASK).put("kind", "LOCAL").put("fingerprint", outcome.path("inputFingerprint").asText());
    prepared.putObject("request").put("systemInstructions", "Neutral saved material, no dispatch")
        .put("untrustedInputBase64", Base64.getEncoder().encodeToString(JSON.encodeCanonical(input).copyToByteArray()))
        .put("outputSchemaBase64", Base64.getEncoder().encodeToString(JSON.encodeCanonical(N.objectNode()).copyToByteArray()))
        .put("maxOutputBytes", 1000);
    prepared.putObject("sourceMap"); prepared.putObject("measurements");
    prepared.putObject("executionIdentity").put("providerBindingKey", "fixture").put("quotaScope", "fixture")
        .put("launcherSha256", "a".repeat(64)).putNull("serviceTier");
    ((ObjectNode) prepared.path("executionIdentity")).set("runtimeIdentity", runtime.deepCopy());
    // Validate the complete upstream envelope before the actual Handoff consumer reads it.
    outcome = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.fromJson(outcome).toJson();
    var journal = new PrivateModelJobResultStore(root, AnalysisRunId.parse(owner), "ontology-single-entry");
    journal.writeOntologyOutcome(OntologyPublicationSupport.sha256Hex(TASK.getBytes(java.nio.charset.StandardCharsets.UTF_8)), outcome);
    provenance.putObject("captureReceipts").putObject("base").putObject("chunk").putObject("prepared")
        .putArray("matched").addObject().put("taskRef", TASK).put("privateOutcomeSha256", hash(outcome))
        .put("preparedSha256", hash(outcome.path("preparedSnapshot")));
  }

  private static ObjectNode scopes(String scopeRef, String target, ArrayNode records) {
    ObjectNode result = N.objectNode().put("scopeCount", 1); result.putArray("unassignedRecordRefs"); result.putArray("unselectedPrimaryRecordRefs");
    ObjectNode scope = result.putArray("scopes").addObject().put("scopeRef", scopeRef); scope.putArray("taskRefs").add(TASK); scope.putArray("contextTaskRefs");
    scope.putArray("primaryRecordRefs").add(target); scope.putArray("readableRecordRefs").add(target); scope.putArray("blockedRecordRefs"); scope.putArray("gaps");
    for (JsonNode record : records) if (!target.equals(record.path("recordRef").asText())) {
      scope.withArray("contextRecordRefs").add(record.path("recordRef")); scope.withArray("readableContextRecordRefs").add(record.path("recordRef"));
      result.withArray("unselectedPrimaryRecordRefs").add(record.path("recordRef"));
    }
    return result;
  }

  private static ObjectNode typed(String category, String path) { return N.objectNode().put("taskRef", TASK).put("category", category).put("path", path); }
  private static String hash(JsonNode value) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()); }
}
