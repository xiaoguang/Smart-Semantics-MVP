package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.*;

/** Plan declarations are checked here; execution must authenticate the referenced scope. */
class OntologyScopedLivePlanRuntimeTest {
  @TempDir Path temporary;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String PLAN =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime$SeparatedBusinessPlan";

  @Test void frozenBudgetMetadataCopiesOnlyBoundedFieldsAndIsDefensive() throws Exception {
    var root = new CountingFrozenRoot();
    root.put("schemaVersion", "ontology-execution-source-bound-authorized-campaign");
    root.putObject("sourceBasis").put("snapshotId", "snapshot:fixture")
        .putObject("nested").put("scope", "original");
    ObjectNode orchestration = root.putObject("orchestration");
    ObjectNode budget = orchestration.putObject("budget");
    budget.put("maxStarts", 10).put("maxConcurrency", 2).put("quotaScope", "fixture-quota")
        .put("cohortId", "a".repeat(64)).put("sourceBasisSha256", "b".repeat(64))
        .put("cohortMaxConcurrency", 3);
    budget.putArray("completeGeneratedEntryIds").add("entry:a").add("entry:b");
    orchestration.putObject("scope").putObject("receipt").putArray("entryIds")
        .add("entry:a").add("entry:b");
    orchestration.putObject("unrelated").put("largeDocument", "must stay out of the budget view");
    root.putObject("normalizedConfig").putObject("paths")
        .put("journalDirectory", "/fixture/authenticated-journal").put("runStore", "/not-needed");
    ObjectNode refinement = root.putObject("refinementExecution");
    ObjectNode verifiedScope = refinement.putObject("verifiedScope");
    verifiedScope.put("cohortId", "c".repeat(64)).put("sourceBasisSha256", "b".repeat(64))
        .put("quotaScope", "fixture-quota").put("maxStarts", 10).put("maxConcurrency", 2)
        .put("cohortMaxConcurrency", 3);
    verifiedScope.putArray("completeGeneratedEntryIds").add("entry:a");
    verifiedScope.putArray("finalTaskRefs").add("unrelated-large-task-list");
    verifiedScope.putArray("stageTaskRefs").add("unrelated-stage-list");
    refinement.putObject("budgetSourceConfigurationRef").put("artifactId", "configuration:fixture")
        .put("sha256", "d".repeat(64));
    refinement.putArray("largeHistory").add("must stay out of the budget view");
    root.putObject("useExecution").putArray("largeTaskManifest").add("not budget metadata");

    Object frozen = frozenForTest(root);
    Class<?> frozenClass = frozen.getClass();
    Method metadataMethod = OntologyConfiguredRuntime.class
        .getDeclaredMethod("frozenBudgetMetadata", frozenClass);
    metadataMethod.setAccessible(true);
    ObjectNode metadata = (ObjectNode) invoke(metadataMethod, null, frozen);
    assertThat(root.rootCopies).isZero();
    ObjectNode expected = JsonNodeFactory.instance.objectNode();
    expected.set("schemaVersion", root.get("schemaVersion").deepCopy());
    expected.set("sourceBasis", root.get("sourceBasis").deepCopy());
    ObjectNode expectedOrchestration = expected.putObject("orchestration");
    expectedOrchestration.set("budget", budget.deepCopy());
    expectedOrchestration.putObject("scope").putObject("receipt")
        .set("entryIds", orchestration.at("/scope/receipt/entryIds").deepCopy());
    expected.putObject("normalizedConfig").putObject("paths")
        .set("journalDirectory", root.at("/normalizedConfig/paths/journalDirectory").deepCopy());
    ObjectNode expectedRefinement = expected.putObject("refinementExecution");
    ObjectNode expectedScope = expectedRefinement.putObject("verifiedScope");
    expectedScope.put("cohortId", "c".repeat(64)).put("sourceBasisSha256", "b".repeat(64))
        .put("quotaScope", "fixture-quota").put("maxStarts", 10).put("maxConcurrency", 2)
        .put("cohortMaxConcurrency", 3);
    expectedScope.putArray("completeGeneratedEntryIds").add("entry:a");
    expectedRefinement.set("budgetSourceConfigurationRef", refinement.get("budgetSourceConfigurationRef").deepCopy());
    assertThat(metadata).isEqualTo(expected);

    ((ObjectNode) metadata.at("/orchestration/budget")).put("maxStarts", 1);
    ((ArrayNode) metadata.at("/orchestration/scope/receipt/entryIds")).removeAll();
    ((ObjectNode) metadata.at("/sourceBasis/nested")).put("scope", "mutated");
    ((ObjectNode) metadata.at("/refinementExecution/verifiedScope")).put("cohortId", "changed");
    assertThat(invoke(metadataMethod, null, frozen)).isEqualTo(expected);
    assertThat(root.rootCopies).isZero();
    Method document = frozenClass.getDeclaredMethod("document");
    document.setAccessible(true);
    ObjectNode detached = (ObjectNode) invoke(document, frozen);
    assertThat(root.rootCopies).isEqualTo(1);
    ((ObjectNode) detached.at("/orchestration/budget")).put("maxStarts", 0);
    assertThat(root.at("/orchestration/budget/maxStarts").asInt()).isEqualTo(10);
    assertThat(invoke(metadataMethod, null, frozen)).isEqualTo(expected);
    assertThat(root.rootCopies).isEqualTo(1);
  }

  @Test void frozenBudgetMetadataPreservesMissingNullAndMalformedAncestors() throws Exception {
    Class<?> frozenClass = Class.forName(OntologyConfiguredRuntime.class.getName() + "$FrozenConfiguration");
    Method method = OntologyConfiguredRuntime.class.getDeclaredMethod("frozenBudgetMetadata", frozenClass);
    method.setAccessible(true);
    var absent = new CountingFrozenRoot();
    absent.put("schemaVersion", "fixture");
    absent.put("ignored", "not a budget field");
    ObjectNode expectedAbsent = JsonNodeFactory.instance.objectNode().put("schemaVersion", "fixture");
    assertThat(invoke(method, null, frozenForTest(absent))).isEqualTo(expectedAbsent);
    assertThat(absent.rootCopies).isZero();

    var malformed = new CountingFrozenRoot();
    malformed.put("schemaVersion", "fixture");
    malformed.putNull("sourceBasis");
    malformed.putNull("orchestration");
    malformed.put("normalizedConfig", "not-an-object");
    malformed.putNull("refinementExecution");
    ObjectNode expectedMalformed = JsonNodeFactory.instance.objectNode().put("schemaVersion", "fixture")
        .putNull("sourceBasis").putNull("orchestration").put("normalizedConfig", "not-an-object")
        .putNull("refinementExecution");
    assertThat(invoke(method, null, frozenForTest(malformed))).isEqualTo(expectedMalformed);
    assertThat(malformed.rootCopies).isZero();

    var nested = new CountingFrozenRoot();
    nested.put("schemaVersion", "fixture");
    nested.putObject("orchestration").putNull("budget").putObject("scope").putNull("receipt");
    nested.putObject("normalizedConfig").put("paths", "not-an-object");
    nested.putObject("refinementExecution").putNull("verifiedScope")
        .put("budgetSourceConfigurationRef", "not-an-object");
    ObjectNode expectedNested = JsonNodeFactory.instance.objectNode().put("schemaVersion", "fixture");
    expectedNested.putObject("orchestration").putNull("budget").putObject("scope").putNull("receipt");
    expectedNested.putObject("normalizedConfig").put("paths", "not-an-object");
    expectedNested.putObject("refinementExecution").putNull("verifiedScope")
        .put("budgetSourceConfigurationRef", "not-an-object");
    assertThat(invoke(method, null, frozenForTest(nested))).isEqualTo(expectedNested);
    assertThat(nested.rootCopies).isZero();
  }

  private static Object frozenForTest(ObjectNode root) throws Exception {
    Class<?> kindClass = Class.forName(OntologyConfiguredRuntime.class.getName() + "$FrozenConfigurationKind");
    Class<?> frozenClass = Class.forName(OntologyConfiguredRuntime.class.getName() + "$FrozenConfiguration");
    Object kind = java.util.Arrays.stream(kindClass.getEnumConstants())
        .filter(value -> "USE_TASK_READING".equals(value.toString())).findFirst().orElseThrow();
    var constructor = frozenClass.getDeclaredConstructor(kindClass, ObjectNode.class);
    constructor.setAccessible(true);
    return constructor.newInstance(kind, root);
  }

  private static final class CountingFrozenRoot extends ObjectNode {
    int rootCopies;
    CountingFrozenRoot() { super(JsonNodeFactory.instance); }
    @Override public ObjectNode deepCopy() {
      rootCopies++;
      ObjectNode detached = JsonNodeFactory.instance.objectNode();
      fields().forEachRemaining(field -> detached.set(field.getKey(), field.getValue().deepCopy()));
      return detached;
    }
  }

  @Test void nativeFirstReadingPlanUsesRealLocalAndJointParentsWithoutSealedArchive() throws Exception {
    var first = new ModulePublicationReference(new AnalysisStepModuleAddress(
        AnalysisRunId.parse("analysis-run:" + "1".repeat(64)), AnalysisStepKey.FLOW_INTERPRETATION,
        12, "ontology-single-recognizer"), ModuleArtifactRoot.parse("module-root:" + "1".repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + "1".repeat(64)), Sha256Digest.parse("1".repeat(64)));
    var joint = ref("2");
    ObjectNode plan = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-plan-read-review-adopt-native")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW");
    plan.set("firstReadingCheckpoint", OntologyPublicationSupport.metadataNode(first));
    plan.set("jointReadingCheckpoint", OntologyPublicationSupport.metadataNode(joint));
    plan.putObject("readingBudget").put("maxNewStarts", 1200).put("maxConcurrency", 6);
    plan.putArray("tasks");
    Object parsed = load(plan);
    Method nativePlan = parsed.getClass().getDeclaredMethod("nativeFirstReading"); nativePlan.setAccessible(true);
    assertThat(nativePlan.invoke(parsed)).isEqualTo(true);
    Method schema = OntologyConfiguredRuntime.class.getDeclaredMethod("separatedBusinessSchema", parsed.getClass());
    schema.setAccessible(true);
    assertThat(invoke(schema, null, parsed)).isEqualTo("ontology-execution-read-review-adopt-native");
    Method persisted = OntologyConfiguredRuntime.class.getDeclaredMethod("usesPersistedSeparatedSource", parsed.getClass());
    persisted.setAccessible(true);
    assertThat(invoke(persisted, null, parsed)).isEqualTo(true);
    Method input = parsed.getClass().getDeclaredMethod("inputCheckpoint"); input.setAccessible(true);
    assertThat(input.invoke(parsed)).isEqualTo(joint);
    var campaign = plan.putObject("readingCampaign");
    var prior = campaign.putObject("priorBudget").put("cohortId", "b".repeat(64))
        .put("sourceBasisSha256", "c".repeat(64)).put("maxStarts", 407).put("maxConcurrency", 6);
    prior.putArray("entryIds").add("entry:one");
    var grant = campaign.putObject("authorization").put("schemaVersion", "ontology-authorized-reading-campaign")
        .put("authorizationId", "d".repeat(64)).put("journalRootSha256", "e".repeat(64))
        .put("sourceBasisSha256", "c".repeat(64)).put("priorCohortId", "b".repeat(64))
        .put("priorSnapshotSha256", "f".repeat(64)).put("maxNewStarts", 1200).put("maxConcurrency", 6);
    grant.putArray("entryIds").add("entry:one");
    assertThat(load(plan)).isNotNull();
    grant.put("maxNewStarts", 0);
    assertThatThrownBy(() -> load(plan)).isInstanceOf(IllegalArgumentException.class);
    grant.put("maxNewStarts", 1200);
    plan.set("firstReadingCheckpoint", OntologyPublicationSupport.metadataNode(joint));
    assertThatThrownBy(() -> load(plan)).isInstanceOf(IllegalArgumentException.class);
    plan.set("firstReadingCheckpoint", OntologyPublicationSupport.metadataNode(first));
    plan.putObject("inventedAcceptance").put("verified", true);
    assertThatThrownBy(() -> load(plan)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void cumulativeNativePlanRequiresTwoOwnersAndSealsDispatch() throws Exception {
    var first = new ModulePublicationReference(new AnalysisStepModuleAddress(
        AnalysisRunId.parse("analysis-run:" + "1".repeat(64)), AnalysisStepKey.FLOW_INTERPRETATION,
        12, "ontology-single-recognizer"), ModuleArtifactRoot.parse("module-root:" + "1".repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + "1".repeat(64)), Sha256Digest.parse("1".repeat(64)));
    ObjectNode plan = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-plan-issue-guided-native-review")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW")
        .put("serviceTier", "default")
        .put("cumulativeBusinessParentRun", "analysis-run:" + "3".repeat(64))
        .put("nativeReviewSourceRun", "analysis-run:" + "4".repeat(64));
    plan.set("firstReadingCheckpoint", OntologyPublicationSupport.metadataNode(first));
    plan.set("jointReadingCheckpoint", OntologyPublicationSupport.metadataNode(ref("2")));
    plan.putObject("readingBudget").put("maxNewStarts", 0).put("maxConcurrency", 1);
    plan.putArray("tasks");
    plan.putArray("selectedRecordRefs").add("native-record:" + "a".repeat(64));

    Object parsed = load(plan);
    Method cumulative = parsed.getClass().getDeclaredMethod("cumulativeNative"); cumulative.setAccessible(true);
    Method inputRun = parsed.getClass().getDeclaredMethod("inputSourceRun"); inputRun.setAccessible(true);
    assertThat(invoke(cumulative, parsed)).isEqualTo(true);
    assertThat(invoke(inputRun, parsed)).isEqualTo(AnalysisRunId.parse("analysis-run:" + "4".repeat(64)));

    ObjectNode missingParent = plan.deepCopy(); missingParent.remove("cumulativeBusinessParentRun");
    ObjectNode missingSource = plan.deepCopy(); missingSource.remove("nativeReviewSourceRun");
    ObjectNode invalidBudget = plan.deepCopy(); ((ObjectNode) invalidBudget.path("readingBudget")).put("maxNewStarts", 1);
    ObjectNode invalidConcurrency = plan.deepCopy(); ((ObjectNode) invalidConcurrency.path("readingBudget")).put("maxConcurrency", 2);
    ObjectNode sourceMode = plan.deepCopy(); sourceMode.put("nativeSourceSelectionMode", "affected-joint-stage");
    ObjectNode oldSaved = plan.deepCopy(); oldSaved.put("savedReviewRun", "analysis-run:" + "5".repeat(64));
    ObjectNode extraCampaign = plan.deepCopy(); extraCampaign.putObject("readingCampaign");
    ObjectNode noSelection = plan.deepCopy(); noSelection.putArray("selectedRecordRefs");
    for (ObjectNode invalid : java.util.List.of(missingParent, missingSource, invalidBudget, invalidConcurrency,
        sourceMode, oldSaved, extraCampaign, noSelection))
      assertThatThrownBy(() -> load(invalid)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void frozenKindsDescribeTheActualReadingOrDerivationRole() throws Exception {
    Class<?> kind = Class.forName(OntologyConfiguredRuntime.class.getName() + "$FrozenConfigurationKind");
    assertThat(kind.getEnumConstants()).extracting(Object::toString)
        .contains("USE_TASK_READING", "AFFECTED_SCOPED_TASK_READING", "CURRENT_RECORD_CORRECTION",
            "REVIEWED_COMPOSITIONS", "SAVED_SCOPED_RELATIONS",
            "SCOPED_LIVE_CITATION_REPLACEMENT", "ADOPTED_CITATION_HISTORY_MIGRATION", "NATIVE_FIRST_READING_REVIEW")
        .doesNotContain("V8", "V12", "V35");
  }

  @Test void semanticRecipesKeepTheirExactExecutionOwners() throws Exception {
    ObjectNode live = plan().put("schemaVersion",
        "ontology-plan-reviewed-live-citation-replacement");
    ObjectNode history = plan().put("schemaVersion",
        "ontology-plan-adopted-citation-history-migration").put("mode", "MIGRATE_SCOPED_EVIDENCE_HISTORY");
    history.remove(java.util.List.of("scopedLiveScope", "readingBudget"));
    ObjectNode choice = history.putObject("evidenceHistorySelection");
    choice.put("oldItemRef", "native:atom:" + "a".repeat(64));
    choice.put("successorItemRef", "native:atom:" + "b".repeat(64));
    choice.put("oldCitationIndex", 1).put("successorCitationIndex", 0);
    choice.set("oldAdoptionCheckpoint", OntologyPublicationSupport.metadataNode(ref("7")));
    for (ObjectNode candidate : java.util.List.of(live, history)) {
      Object parsed = load(candidate);
      Method schema = OntologyConfiguredRuntime.class.getDeclaredMethod("separatedBusinessSchema", parsed.getClass());
      schema.setAccessible(true);
      assertThat(invoke(schema, null, parsed)).isEqualTo(candidate == history
          ? "ontology-execution-adopted-citation-history-migration"
          : "ontology-execution-reviewed-live-citation-replacement");
    }
    history.withArray("tasks").add("no-new-dispatch");
    assertThatThrownBy(() -> load(history)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void v25AcceptsExactHistorySelectionAndRejectsAnyDispatchOrValueOverride() throws Exception {
    ObjectNode p = plan().put("schemaVersion","ontology-refinement-plan-v25")
        .put("mode","MIGRATE_SCOPED_EVIDENCE_HISTORY");
    p.remove(java.util.List.of("scopedLiveScope","readingBudget"));
    ObjectNode selection = p.putObject("evidenceHistorySelection").put("oldItemRef","native:atom:"+"a".repeat(64))
        .put("successorItemRef","native:atom:"+"b".repeat(64)).put("oldCitationIndex",1).put("successorCitationIndex",0);
    selection.set("oldAdoptionCheckpoint",OntologyPublicationSupport.metadataNode(ref("7")));
    assertThat(load(p)).isNotNull();
    ObjectNode withBudget = p.deepCopy();
    withBudget.putObject("readingBudget").put("maxNewStarts",1);
    assertThatThrownBy(() -> load(withBudget)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode withTask = p.deepCopy();
    withTask.withArray("tasks").add("dispatch");
    assertThatThrownBy(() -> load(withTask)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode withValue = p.deepCopy();
    withValue.withObject("/evidenceHistorySelection").put("successorValue","external override");
    assertThatThrownBy(() -> load(withValue)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode invalidSlot = p.deepCopy();
    invalidSlot.withObject("/evidenceHistorySelection").put("oldCitationIndex",-1);
    assertThatThrownBy(() -> load(invalidSlot)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void v37PublicDispositionProjectionRedactsPathsAndKeepsSafeSibling() throws Exception {
    ArrayNode rows = JsonNodeFactory.instance.arrayNode();
    rows.addObject().put("scopeRef", "/Users/example/private/scope")
        .put("state", "BLOCKED").put("reason", "unavailable at /Users/example/private/source.xml")
        .put("privateCapture", "raw model content");
    rows.addObject().put("scopeRef", "scope:safe").put("state", "RESOLVED")
        .put("reason", "reviewed successfully");

    ArrayNode projected = publicLiveProjection("publicLiveDispositionSummary", rows);

    assertThat(projected).hasSize(2);
    assertThat(projected.path(0).path("scopeRef").asText()).isEqualTo("[PATH_REDACTED]");
    assertThat(projected.path(0).path("reason").asText()).isEqualTo("[PATH_REDACTED]");
    assertThat(projected.path(0).path("state").asText()).isEqualTo("BLOCKED");
    assertThat(projected.path(0).has("privateCapture")).isFalse();
    assertThat(projected.path(1).path("scopeRef").asText()).isEqualTo("scope:safe");
    assertThat(projected.path(1).path("state").asText()).isEqualTo("RESOLVED");
    assertThat(projected.path(1).path("reason").asText()).isEqualTo("reviewed successfully");
    assertThat(projected.toString()).doesNotContain("/Users/example/", "raw model content");
  }

  @Test void v37PublicSupplementProjectionRedactsPathReferencesAndKeepsSafeSibling() throws Exception {
    ArrayNode rows = JsonNodeFactory.instance.arrayNode();
    ObjectNode unsafe = rows.addObject().put("scopeRef", "/Users/example/private/scope")
        .put("sourceRef", "/Users/example/private/source.xml")
        .put("beforeSha256", "a".repeat(64)).put("afterSha256", "b".repeat(64))
        .put("sourceSha256", "c".repeat(64)).put("state", "SUPPLIED_FROM_VERIFIED_MENU");
    unsafe.putArray("questionRefs").add("/Users/example/private/question.json");
    unsafe.putArray("operationRefs").add("/Users/example/private/operation.json");
    unsafe.put("rawCapture", "raw model content");
    ObjectNode safe = rows.addObject().put("scopeRef", "scope:safe").put("sourceRef", "source:safe")
        .put("beforeSha256", "d".repeat(64)).put("afterSha256", "e".repeat(64))
        .put("sourceSha256", "f".repeat(64)).put("state", "SUPPLIED_FROM_VERIFIED_MENU");
    safe.putArray("questionRefs").add("question:safe");
    safe.putArray("operationRefs").add("operation:safe");

    ArrayNode projected = publicLiveProjection("publicLiveSupplementSummary", rows);

    assertThat(projected).hasSize(2);
    assertThat(projected.path(0).path("scopeRef").asText()).isEqualTo("[PATH_REDACTED]");
    assertThat(projected.path(0).path("sourceRef").asText()).isEqualTo("[PATH_REDACTED]");
    assertThat(projected.path(0).path("questionRefs").path(0).asText()).isEqualTo("[PATH_REDACTED]");
    assertThat(projected.path(0).path("operationRefs").path(0).asText()).isEqualTo("[PATH_REDACTED]");
    assertThat(projected.path(0).path("beforeSha256").asText()).isEqualTo("a".repeat(64));
    assertThat(projected.path(0).path("state").asText()).isEqualTo("SUPPLIED_FROM_VERIFIED_MENU");
    assertThat(projected.path(0).has("rawCapture")).isFalse();
    assertThat(projected.path(1).path("scopeRef").asText()).isEqualTo("scope:safe");
    assertThat(projected.path(1).path("sourceRef").asText()).isEqualTo("source:safe");
    assertThat(projected.path(1).path("questionRefs").path(0).asText()).isEqualTo("question:safe");
    assertThat(projected.path(1).path("operationRefs").path(0).asText()).isEqualTo("operation:safe");
    assertThat(projected.toString()).doesNotContain("/Users/example/", "raw model content");
  }

  private static ArrayNode publicLiveProjection(String methodName, ArrayNode rows) throws Exception {
    Method method = OntologyReviewedComposition.class.getMethod(methodName, ArrayNode.class);
    return (ArrayNode) invoke(method, null, rows);
  }

  @Test void v36SemanticClosureFollowsOnlyTypedOwnerEndpointsAndFormulaInputs() throws Exception {
    ObjectNode view = JsonNodeFactory.instance.objectNode(); ObjectNode catalog = view.putObject("effectiveCatalog");
    var records = catalog.putArray("records");
    records.addObject().put("id", "property:a").put("kind", "properties").put("ownerObjectRef", "object:a")
        .putArray("inputRefs").add("property:b");
    records.addObject().put("id", "property:b").put("kind", "properties").put("ownerObjectRef", "object:a")
        .putArray("inputRefs").add("property:a");
    records.addObject().put("id", "object:a").put("kind", "objects").putArray("propertyRefs").add("property:unrelated");
    records.addObject().put("id", "object:b").put("kind", "objects");
    records.addObject().put("id", "property:unrelated").put("kind", "properties");
    records.addObject().put("id", "relation:a").put("kind", "relations").put("from", "object:a").put("to", "object:b");
    var selected = JsonNodeFactory.instance.arrayNode().add("property:a").add("relation:a");
    Method closure = org.sourceanalysis.app.runtime.OntologyArtifactReader.class.getDeclaredMethod(
        "scopedLiveSemanticClosure", ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class);
    closure.setAccessible(true);
    ObjectNode result = (ObjectNode) invoke(closure, null, view, selected);
    assertThat(result.path("recordRefs").toString()).contains("property:a", "property:b", "object:a", "object:b", "relation:a")
        .doesNotContain("property:unrelated");
    assertThat(result.path("reasons").toString()).contains("OWNER", "FORMULA_INPUT", "RELATION_ENDPOINT");
  }

  @Test void v36ClosureAuthenticatesOnlyVisitedReferences() throws Exception {
    ObjectNode view = JsonNodeFactory.instance.objectNode(); ObjectNode catalog = view.putObject("effectiveCatalog");
    var records = catalog.putArray("records");
    records.addObject().put("id", "property:a").put("kind", "properties").put("ownerObjectRef", "object:a");
    records.addObject().put("id", "object:a").put("kind", "objects");
    records.addObject().put("kind", "objects");
    records.addObject().put("id", "object:unrelated").put("kind", "objects").put("name", "first");
    catalog.putArray("objects").addObject().put("id", "object:unrelated").put("kind", "objects").put("name", "different");
    Method closure = org.sourceanalysis.app.runtime.OntologyArtifactReader.class.getDeclaredMethod(
        "scopedLiveSemanticClosure", ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class);
    closure.setAccessible(true); var selected = JsonNodeFactory.instance.arrayNode().add("property:a");
    ObjectNode result = (ObjectNode) invoke(closure, null, view, selected);
    assertThat(result.path("recordRefs").toString()).contains("property:a", "object:a").doesNotContain("object:unrelated");
    ObjectNode mismatch = view.deepCopy(); ((ObjectNode) mismatch.at("/effectiveCatalog")).withArray("objects")
        .addObject().put("id", "object:a").put("kind", "objects").put("name", "different");
    assertThatThrownBy(() -> invoke(closure, null, mismatch, selected)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode missing = view.deepCopy(); ((ObjectNode) missing.at("/effectiveCatalog/records/0")).put("ownerObjectRef", "object:missing");
    ObjectNode gap = (ObjectNode) invoke(closure, null, missing, selected);
    assertThat(gap.path("gaps").toString()).contains("object:missing", "property:a");
  }

  @Test void v36MissingSemanticDependencyBecomesOnlyItsScopesGap() throws Exception {
    ObjectNode view = JsonNodeFactory.instance.objectNode(); var rows = view.putObject("effectiveCatalog").putArray("records");
    rows.addObject().put("id", "property:a").put("kind", "properties").put("ownerObjectRef", "object:missing");
    rows.addObject().put("id", "property:b").put("kind", "properties");
    Method method = org.sourceanalysis.app.runtime.OntologyArtifactReader.class.getDeclaredMethod("scopedLiveSemanticClosure",
        ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class);
    method.setAccessible(true);
    ObjectNode affected = (ObjectNode) invoke(method, null, view, JsonNodeFactory.instance.arrayNode().add("property:a"));
    ObjectNode independent = (ObjectNode) invoke(method, null, view, JsonNodeFactory.instance.arrayNode().add("property:b"));
    assertThat(affected.path("recordRefs").toString()).contains("property:a").doesNotContain("object:missing");
    assertThat(affected.path("gaps").toString()).contains("object:missing", "property:a");
    assertThat(independent.path("gaps").isEmpty()).isTrue();
  }

  @Test void v36ClosureIncludesTypedOwnersAndTopLevelOperands() throws Exception {
    ObjectNode view = JsonNodeFactory.instance.objectNode(); var rows = view.putObject("effectiveCatalog").putArray("records");
    ObjectNode metric = rows.addObject().put("id", "metric:one").put("kind", "metrics");
    metric.putArray("owners").add("object:one"); metric.putArray("operands").add("measure:one");
    rows.addObject().put("id", "object:one").put("kind", "objects");
    rows.addObject().put("id", "measure:one").put("kind", "measures");
    Method method = org.sourceanalysis.app.runtime.OntologyArtifactReader.class.getDeclaredMethod("scopedLiveSemanticClosure",
        ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class);
    method.setAccessible(true);
    ObjectNode result = (ObjectNode) invoke(method, null, view, JsonNodeFactory.instance.arrayNode().add("metric:one"));
    assertThat(result.path("recordRefs").toString()).contains("object:one", "measure:one");
    assertThat(result.path("reasons").toString()).contains("OWNER", "FORMULA_INPUT");
  }

  @Test void v36FirstValidationAllowanceIncludesAuthenticatedPreviousStarts() throws Exception {
    Method method = OntologyConfiguredRuntime.class.getDeclaredMethod("liveValidationRemaining", int.class, int.class);
    method.setAccessible(true);
    assertThat(invoke(method, null, 4, 6)).isEqualTo(6);
    assertThatThrownBy(() -> invoke(method, null, 4, 7)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> invoke(method, null, -1, 1)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> invoke(method, null, 10, 1)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void v36AncestorAllowanceAuthenticatesAndCountsUnknownNativeStarts() throws Exception {
    var run = AnalysisRunId.parse("analysis-run:" + "e".repeat(64));
    var journal = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(temporary, run, "ontology-refinement");
    Method taskKey = org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop.class
        .getDeclaredMethod("liveTaskKey", String.class, String.class, int.class);
    taskKey.setAccessible(true); String task = (String) invoke(taskKey, null, "scope:test", "READ", 0);
    ObjectNode goal = JsonNodeFactory.instance.objectNode().put("scopeRef", "scope:test").put("initialStage", "READ")
        .putNull("stableIdentity").put("nextRound", 1);
    goal.putObject("input").putArray("questions").addObject().put("questionRef", "question:test");
    var goals = JsonNodeFactory.instance.arrayNode().add(goal);
    journal.writeOntologyStarted(task, JsonNodeFactory.instance.objectNode().put("state", "STARTED"));
    ObjectNode report = JsonNodeFactory.instance.objectNode().put("startAttempts", 1).put("modelStarts", 0).put("unknownStarts", 1);
    report.putArray("tasks").add(task);
    Method ancestor = OntologyConfiguredRuntime.class.getDeclaredMethod("liveValidationAncestorStarts", journal.getClass(),
        AnalysisRunId.class, com.fasterxml.jackson.databind.node.ArrayNode.class, ObjectNode.class);
    ancestor.setAccessible(true);
    assertThat(invoke(ancestor, null, journal, run, goals, report)).isEqualTo(1);
    report.put("startAttempts", 0);
    assertThatThrownBy(() -> invoke(ancestor, null, journal, run, goals, report)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void v36FiniteNonPropertyOriginalsRequireDisjointRegisteredHistory() throws Exception {
    HistoricalAccountingFixture fixture = historicalAccountingFixture("ontology-object-boundary");
    Method method = OntologyConfiguredRuntime.class.getDeclaredMethod("liveHistoricalAccountingForTypedRecords", ObjectNode.class,
        org.sourceanalysis.app.runtime.OntologyUseExecutionContext.ScopedReadingBudgetProof.class, ObjectNode.class, String.class);
    method.setAccessible(true);
    for (String category : java.util.List.of("rules", "measures", "metrics", "dimensions")) {
      fixture.origin().put("kind", category).put("id", "record:one");
      assertThat(((ObjectNode) invoke(method, null, fixture.scope(), fixture.proof(), fixture.origin(), "d".repeat(64)))
          .path("originalTaskRef").asText()).isEqualTo("original:one");
    }
    fixture.origin().put("kind", "unregistered");
    assertThatThrownBy(() -> invoke(method, null, fixture.scope(), fixture.proof(), fixture.origin(), "d".repeat(64)))
        .isInstanceOf(IllegalArgumentException.class);
    fixture.origin().put("kind", "rules"); ((ObjectNode) fixture.origin().path("provenance")).put("buildTask", "original:other");
    assertThatThrownBy(() -> invoke(method, null, fixture.scope(), fixture.proof(), fixture.origin(), "d".repeat(64)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void v36ParentEligibilityDoesNotChangeV35ParentPolicy() throws Exception {
    Method allowed = OntologyConfiguredRuntime.class.getDeclaredMethod("liveParentVersionAllowed", String.class, String.class);
    allowed.setAccessible(true);
    assertThat(invoke(allowed, null, "ontology-refinement-plan-v22", "model-job-execution-config-v34")).isEqualTo(true);
    assertThat(invoke(allowed, null, "ontology-refinement-plan-v22", "model-job-execution-config-v35")).isEqualTo(false);
    assertThat(invoke(allowed, null, "ontology-refinement-plan-v23", "model-job-execution-config-v35")).isEqualTo(true);
    assertThat(invoke(allowed, null, "ontology-refinement-plan-v23", "model-job-execution-config-v34")).isEqualTo(true);
    assertThat(invoke(allowed, null, "ontology-refinement-plan-v23", "model-job-execution-config-v36")).isEqualTo(true);
    assertThat(invoke(allowed, null, "ontology-refinement-plan-v23", "model-job-execution-config-v33")).isEqualTo(false);
    assertThat(invoke(allowed, null, "ontology-refinement-plan-v23", "model-job-execution-config-v37")).isEqualTo(false);
    assertThat(invoke(allowed, null, "ontology-refinement-plan-v24", "model-job-execution-config-v36")).isEqualTo(true);
    assertThat(invoke(allowed, null, "ontology-refinement-plan-v24", "model-job-execution-config-v37")).isEqualTo(true);
    assertThat(invoke(allowed, null, "ontology-refinement-plan-v24", "model-job-execution-config-v33")).isEqualTo(false);
  }

  @Test void v36NonPropertyHistoryQualifiesOnlyDisjointAuthenticatedTarget() throws Exception {
    HistoricalAccountingFixture fixture = historicalAccountingFixture("ontology-object-boundary");
    fixture.origin().put("kind", "objects").put("id", "object:two");
    Method method = OntologyConfiguredRuntime.class.getDeclaredMethod("liveHistoricalAccountingForTypedRecords", ObjectNode.class,
        org.sourceanalysis.app.runtime.OntologyUseExecutionContext.ScopedReadingBudgetProof.class, ObjectNode.class, String.class);
    method.setAccessible(true);
    ObjectNode receipt = (ObjectNode) invoke(method, null, fixture.scope(), fixture.proof(), fixture.origin(), "d".repeat(64));
    assertThat(receipt.path("originalTaskRef").asText()).isEqualTo("original:one");
    fixture.origin().put("id", "object:one");
    assertThatThrownBy(() -> invoke(method, null, fixture.scope(), fixture.proof(), fixture.origin(), "d".repeat(64)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void preLoopControlFailureSummaryIsBoundAndDoesNotDiscloseException() throws Exception {
    var run = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
    var control = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(
        temporary, run, "ontology-scoped-live-control");
    String planSha = "b".repeat(64);
    Method save = OntologyConfiguredRuntime.class.getDeclaredMethod("saveScopedLiveControlFailure",
        control.getClass(), AnalysisRunId.class, String.class, RuntimeException.class);
    Method apply = OntologyConfiguredRuntime.class.getDeclaredMethod("applyScopedLiveControlFailure",
        ObjectNode.class, ObjectNode.class, control.getClass(), AnalysisRunId.class,
        org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.class, String.class);
    save.setAccessible(true); apply.setAccessible(true);
    invoke(save, null, control, run, planSha, new IllegalStateException("secret /private/path"));
    ObjectNode summary = JsonNodeFactory.instance.objectNode().put("state", "NOT_RECORDED").putNull("modelStarts");
    ObjectNode counts = JsonNodeFactory.instance.objectNode().putNull("physicalStarts").putNull("stageTasks");
    invoke(apply, null, summary, counts, control, run,
        org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED, planSha);
    assertThat(summary.path("state").asText()).isEqualTo("CONTROL_FAILURE");
    assertThat(summary.path("reasonCode").asText()).isEqualTo("SCOPED_LIVE_CONTROL_FAILURE");
    assertThat(summary.path("modelStarts").isNull()).isTrue();
    assertThat(counts.path("physicalStarts").isNull()).isTrue();
    assertThat(counts.path("stageTasks").isNull()).isTrue();
    assertThat(summary.toString()).doesNotContain("secret", "/private/path");
    assertThat(control.readTerminalFailure("control").orElseThrow().toString()).doesNotContain("secret", "/private/path");
    assertThatThrownBy(() -> invoke(apply, null, summary, counts, control, run,
        org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED, "c".repeat(64)))
        .isInstanceOf(IllegalArgumentException.class);
    var otherRun = AnalysisRunId.parse("analysis-run:" + "d".repeat(64));
    assertThatThrownBy(() -> invoke(apply, null, summary, counts, control, otherRun,
        org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FAILED, planSha))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void livePlanUsesItsOwnFrozenVersionAndPersistedBase() throws Exception {
    Object parsed = load(plan());
    Method schema = OntologyConfiguredRuntime.class.getDeclaredMethod("separatedBusinessSchema", parsed.getClass());
    schema.setAccessible(true);
    assertThat(invoke(schema, null, parsed)).isEqualTo("model-job-execution-config-v35");
    Method persisted = OntologyConfiguredRuntime.class.getDeclaredMethod("usesPersistedSeparatedSource", parsed.getClass());
    persisted.setAccessible(true);
    assertThat(invoke(persisted, null, parsed)).isEqualTo(true);
  }

  @Test void broaderLivePlanUsesOnlyV36AndCountsNonFieldEdits() throws Exception {
    ObjectNode declaration = plan(); declaration.put("schemaVersion", "ontology-refinement-plan-v23");
    Object parsed = load(declaration);
    Method schema = OntologyConfiguredRuntime.class.getDeclaredMethod("separatedBusinessSchema", parsed.getClass());
    schema.setAccessible(true);
    assertThat(invoke(schema, null, parsed)).isEqualTo("model-job-execution-config-v36");
    ObjectNode scope = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-scoped-live-scope-v2");
    ObjectNode group = scope.putArray("scopes").addObject().put("scopeRef", "scope:one");
    group.putArray("recordRefs").add("object:one").add("relation:one");
    ObjectNode question = group.putArray("questions").addObject().put("questionRef", "q:one").put("problem", "Review");
    question.putArray("targetRefs").add("object:one"); question.putArray("requestedFacets"); question.putArray("operationRefs");
    ObjectNode change = group.putArray("allowedChanges").addObject().put("recordRef", "object:one");
    change.putArray("fields"); change.putArray("statementKinds").add("OBJECT_BOUNDARY").add("DISPLAY_SUGGESTION");
    group.putArray("sourceRefs").add("source:one"); group.putNull("correctionRecordRef");
    scope.putArray("sourceUnits").addObject().put("id", "source:one").put("relativePath", "A.java")
        .put("sourceSha256", "a".repeat(64)).put("lineStart", 1).put("lineEnd", 2).put("bodySha256", "b".repeat(64));
    Method validate = OntologyConfiguredRuntime.class.getDeclaredMethod("validateScopedLiveScope", ObjectNode.class);
    validate.setAccessible(true); invoke(validate, null, scope);
    ObjectNode second = group.withArray("allowedChanges").addObject().put("recordRef", "relation:one");
    second.putArray("fields"); second.putArray("statementKinds").add("RELATION_FACT");
    assertThatThrownBy(() -> invoke(validate, null, scope)).isInstanceOf(IllegalArgumentException.class);
    scope.put("schemaVersion", "ontology-scoped-live-scope-v1"); group.withArray("allowedChanges").remove(1);
    assertThatThrownBy(() -> invoke(validate, null, scope)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void v37DeclaresExactPriorCitationWithoutChangingLegacyScopeContracts() throws Exception {
    ObjectNode declaration = plan().put("schemaVersion", "ontology-refinement-plan-v24");
    Object parsed = load(declaration);
    Method schema = OntologyConfiguredRuntime.class.getDeclaredMethod("separatedBusinessSchema", parsed.getClass());
    schema.setAccessible(true);
    assertThat(invoke(schema, null, parsed)).isEqualTo("model-job-execution-config-v37");
    ObjectNode scope = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-scoped-live-scope-v3");
    ObjectNode group = scope.putArray("scopes").addObject().put("scopeRef", "scope:one");
    group.putArray("recordRefs").add("object:one");
    ObjectNode question = group.putArray("questions").addObject().put("questionRef", "q:one").put("problem", "Review");
    question.putArray("targetRefs").add("object:one"); question.putArray("requestedFacets"); question.putArray("operationRefs").add("operation:one");
    ObjectNode change = group.putArray("allowedChanges").addObject().put("recordRef", "object:one");
    change.putArray("fields").add("meaning"); change.putArray("statementKinds").add("RECORD_FIELD");
    group.putArray("sourceRefs").add("source:one"); group.putNull("correctionRecordRef");
    ObjectNode replacement = group.putArray("evidenceReplacements").addObject().put("questionRef", "q:one")
        .put("oldItemRef", "native:atom:one").put("oldCitationIndex", 0);
    scope.putArray("sourceUnits").addObject().put("id", "source:one").put("relativePath", "A.java")
        .put("sourceSha256", "a".repeat(64)).put("lineStart", 1).put("lineEnd", 1).put("bodySha256", "b".repeat(64));
    Method validate = OntologyConfiguredRuntime.class.getDeclaredMethod("validateScopedLiveScope", ObjectNode.class);
    validate.setAccessible(true); invoke(validate, null, scope);
    replacement.put("oldCitationIndex", -1);
    assertThatThrownBy(() -> invoke(validate, null, scope)).isInstanceOf(IllegalArgumentException.class);
    replacement.put("oldCitationIndex", 0); scope.put("schemaVersion", "ontology-scoped-live-scope-v2");
    assertThatThrownBy(() -> invoke(validate, null, scope)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void livePlanRejectsSavedModeAndOperatorProvidedAnswers() throws Exception {
    ObjectNode saved = plan(); saved.put("mode", "ADOPT_SAVED_READINGS");
    assertThatThrownBy(() -> load(saved)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode answer = plan(); answer.put("expectedParent", "operator-answer");
    assertThatThrownBy(() -> load(answer)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode tooMany = plan(); ((ObjectNode) tooMany.get("readingBudget")).put("maxNewStarts", 11);
    assertThatThrownBy(() -> load(tooMany)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void scopeIsOnlyASelectionAndRejectsOperatorPreimages() throws Exception {
    ObjectNode scope = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-scoped-live-scope-v1");
    ObjectNode group = scope.putArray("scopes").addObject().put("scopeRef", "scope:one");
    group.putArray("recordRefs").add("record:one");
    ObjectNode question = group.putArray("questions").addObject().put("questionRef", "question:one").put("problem", "Review the definition");
    question.putArray("targetRefs").add("record:one"); question.putArray("requestedFacets").add("meaning"); question.putArray("operationRefs");
    ObjectNode allowed = group.putArray("allowedChanges").addObject().put("recordRef", "record:one");
    allowed.putArray("fields").add("meaning"); allowed.putArray("statementKinds").add("RECORD_FIELD");
    group.putArray("sourceRefs").add("source:one"); group.putNull("correctionRecordRef");
    scope.putArray("sourceUnits").addObject().put("id", "source:one").put("relativePath", "A.java")
        .put("sourceSha256", "a".repeat(64)).put("lineStart", 1).put("lineEnd", 2).put("bodySha256", "b".repeat(64));
    Method validate = OntologyConfiguredRuntime.class.getDeclaredMethod("validateScopedLiveScope", ObjectNode.class);
    validate.setAccessible(true);
    invoke(validate, null, scope);
    scope.withArray("sourceUnits").addObject().put("id", "source:extra").put("relativePath", "B.java")
        .put("sourceSha256", "d".repeat(64)).put("lineStart", 1).put("lineEnd", 2).put("bodySha256", "e".repeat(64));
    ObjectNode supplemental = group.putArray("supplementSources").addObject().put("sourceRef", "source:extra");
    supplemental.putArray("questionRefs").add("question:one"); supplemental.putArray("operationRefs");
    invoke(validate, null, scope);
    supplemental.withArray("questionRefs").removeAll().add("question:elsewhere");
    assertThatThrownBy(() -> invoke(validate, null, scope)).isInstanceOf(IllegalArgumentException.class);
    supplemental.withArray("questionRefs").removeAll().add("question:one");
    ((ObjectNode) scope.path("scopes").get(0)).put("expectedParent", "prewritten-answer");
    assertThatThrownBy(() -> invoke(validate, null, scope)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void currentAndOriginalRecordsAreSelectedByTheirSealedIdentity() throws Exception {
    ObjectNode view = JsonNodeFactory.instance.objectNode();
    view.putObject("effectiveCatalog").putArray("records").addObject().put("id", "record:one").put("kind", "properties").put("meaning", "current");
    ObjectNode layer = view.putObject("scopedRelations");
    layer.putArray("adoptedItems").addObject().put("itemRef", "relation:one").put("fromRef", "record:one")
        .put("toRef", "record:other").put("disposition", "ADOPTED").putObject("originalClaim").put("text", "accepted");
    layer.withArray("adoptedItems").addObject().put("itemRef", "relation:unrelated").put("fromRef", "unrelated")
        .put("toRef", "also-unrelated").put("disposition", "ADOPTED");
    layer.putArray("facets");
    ObjectNode state = JsonNodeFactory.instance.objectNode();
    ObjectNode seed = state.putObject("reviewedKnowledge").putObject("semanticSeed").put("profile", "HISTORICAL");
    ObjectNode captured = seed.putObject("inputs").putArray("records").addObject().put("sourceEligible", true);
    ObjectNode original = captured.putObject("record").put("id", "record:one").put("kind", "properties");
    original.putObject("rawRecord").put("key", "record:one").put("meaning", "original");
    original.putObject("facet").put("recordRef", "record:one").put("kind", "properties").put("status", "VERIFIED");
    original.putObject("provenance").put("buildTask", "task:one").put("recordPointer", "/records/0")
        .put("responseFingerprint", "a".repeat(64));
    original.putArray("witnesses").addObject().put("ref", "witness:one");
    var refs = JsonNodeFactory.instance.arrayNode().add("record:one");
    Method select = org.sourceanalysis.app.runtime.OntologyArtifactReader.class
        .getDeclaredMethod("selectScopedLiveRecords", ObjectNode.class, ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class);
    select.setAccessible(true);
    ObjectNode selected = (ObjectNode) invoke(select, null, view, state, refs);
    assertThat(selected.at("/records/0/value/meaning").asText()).isEqualTo("current");
    assertThat(selected.at("/origins/record:one/rawRecord/meaning").asText()).isEqualTo("original");
    assertThat(selected.at("/acceptedRecords/0/itemRef").asText()).isEqualTo("relation:one");
    assertThat(selected.path("acceptedRecords")).hasSize(1);
    ((ObjectNode) original.path("facet")).put("recordRef", "other");
    assertThatThrownBy(() -> invoke(select, null, view, state, refs)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void identicalGenericAndTypedRecordIsOneRecordButOtherAliasesAreRejected() throws Exception {
    ObjectNode view = JsonNodeFactory.instance.objectNode(); ObjectNode catalog = view.putObject("effectiveCatalog");
    ObjectNode record = JsonNodeFactory.instance.objectNode().put("id", "object:one").put("kind", "objects").put("name", "Synthetic");
    catalog.putArray("records").add(record.deepCopy()); catalog.putArray("objects").add(record.deepCopy());
    ObjectNode state = JsonNodeFactory.instance.objectNode(); state.putObject("reviewedKnowledge").putObject("semanticSeed")
        .put("profile", "BASELINE").putObject("inputs");
    var refs = JsonNodeFactory.instance.arrayNode().add("object:one");
    Method select = org.sourceanalysis.app.runtime.OntologyArtifactReader.class
        .getDeclaredMethod("selectScopedLiveRecords", ObjectNode.class, ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class);
    select.setAccessible(true);
    ObjectNode result = (ObjectNode) invoke(select, null, view, state, refs);
    assertThat(result.at("/records/0/category").asText()).isEqualTo("objects");
    assertThat(result.at("/records/0/value")).isEqualTo(record);
    ObjectNode typedOnly = view.deepCopy(); ((ObjectNode) typedOnly.path("effectiveCatalog")).remove("records");
    ((ObjectNode) typedOnly.at("/effectiveCatalog/objects/0")).put("kind", "DOCUMENT");
    assertThat(((ObjectNode) invoke(select, null, typedOnly, state, refs)).at("/records/0/category").asText()).isEqualTo("objects");

    ObjectNode duplicate = view.deepCopy(); ((com.fasterxml.jackson.databind.node.ArrayNode) duplicate.at("/effectiveCatalog/objects")).add(record.deepCopy());
    assertThatThrownBy(() -> invoke(select, null, duplicate, state, refs)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode drift = view.deepCopy(); ((ObjectNode) drift.at("/effectiveCatalog/objects/0")).put("name", "Changed");
    assertThatThrownBy(() -> invoke(select, null, drift, state, refs)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongKind = view.deepCopy(); ((ObjectNode) wrongKind.at("/effectiveCatalog/records/0")).put("kind", "properties");
    assertThatThrownBy(() -> invoke(select, null, wrongKind, state, refs)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode crossCategory = view.deepCopy(); ((ObjectNode) crossCategory.path("effectiveCatalog")).putArray("relations").add(record.deepCopy());
    assertThatThrownBy(() -> invoke(select, null, crossCategory, state, refs)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void acceptedFacetReuseInheritsOnlyItsAuthenticatedOwnersEndpoints() throws Exception {
    ObjectNode view = JsonNodeFactory.instance.objectNode();
    view.putObject("effectiveCatalog").putArray("records").addObject()
        .put("id", "record:one").put("kind", "properties").put("meaning", "current");
    ObjectNode layer = view.putObject("scopedRelations");
    layer.putArray("adoptedItems").addObject().put("itemRef", "relation:one").put("disposition", "ADOPTED")
        .put("fromRef", "record:one").put("toRef", "record:other");
    var facets = layer.putArray("facets");
    facets.addObject().put("itemRef", "facet:one").put("disposition", "ADOPTED").put("ownerRelationRef", "relation:one");
    facets.addObject().put("itemRef", "facet:forged").put("disposition", "ADOPTED")
        .put("ownerRelationRef", "relation:missing").put("fromRef", "record:one");
    ObjectNode state = JsonNodeFactory.instance.objectNode();
    state.putObject("reviewedKnowledge").putObject("semanticSeed").put("profile", "HISTORICAL")
        .putObject("inputs").putArray("records");
    Method select = org.sourceanalysis.app.runtime.OntologyArtifactReader.class
        .getDeclaredMethod("selectScopedLiveRecords", ObjectNode.class, ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class);
    select.setAccessible(true);
    ObjectNode selection = (ObjectNode) invoke(select, null, view, state, JsonNodeFactory.instance.arrayNode().add("record:one"));

    ObjectNode scope = JsonNodeFactory.instance.objectNode();
    ObjectNode group = scope.putArray("scopes").addObject().put("scopeRef", "scope:one");
    group.putArray("recordRefs").add("record:one"); group.putArray("sourceRefs").add("source:one");
    ObjectNode question = group.putArray("questions").addObject().put("questionRef", "question:one").put("problem", "Review the definition");
    question.putArray("targetRefs").add("record:one"); question.putArray("requestedFacets").add("meaning"); question.putArray("operationRefs");
    group.putArray("allowedChanges");
    ObjectNode sources = JsonNodeFactory.instance.objectNode();
    sources.putArray("sourceUnits").addObject().put("ref", "source:one").put("text", "actual source");
    sources.putArray("codeUnits").addObject().put("unitRef", "unit:one").put("sourceRef", "source:one").put("startLine", 1).put("endLine", 1);
    ObjectNode provider = JsonNodeFactory.instance.objectNode(); provider.putObject("runtimeIdentity").put("model", "luna").put("reasoningEffort", "low");
    Method build = OntologyConfiguredRuntime.class.getDeclaredMethod("liveReadGoals", ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class, String.class);
    build.setAccessible(true);
    var goals = (com.fasterxml.jackson.databind.node.ArrayNode) invoke(build, null, scope, selection, sources, provider, "snapshot:test");
    ObjectNode goal = (ObjectNode) goals.get(0), input = (ObjectNode) goal.path("input"), sourceMap = (ObjectNode) goal.path("sourceMap");
    var prepared = org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial.prepareScopedLive("READ", input, sourceMap);
    ObjectNode response = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-scoped-relation-response-v2").put("taskRef", "pending");
    ObjectNode answer = response.putObject("questionAnswers").putObject("question:one").put("outcome", "RETAIN");
    answer.putArray("items").addObject().put("mode", "REUSE_EXISTING").put("existingItemRef", "facet:one");
    answer.putArray("missingSources");
    assertThat(org.sourceanalysis.app.analysis.knowledge.OntologyRefinementMaterial.parseScopedLive(prepared, JSON.encodeCanonical(response))).isEqualTo(response);
    assertThat(input.path("acceptedRecords").findValuesAsText("itemRef"))
        .contains("facet:one").doesNotContain("facet:forged");
    assertThat(input.path("acceptedRecords").findValuesAsText("fromRef")).contains("record:one");
  }

  @Test void v36AcceptedRelationsPreserveOnlyExplicitAuthenticatedPartWholeRoles() throws Exception {
    ObjectNode view = JsonNodeFactory.instance.objectNode();
    view.putObject("effectiveCatalog").putArray("records").addObject().put("id", "object:a").put("kind", "objects");
    var relations = view.putObject("scopedRelations").putArray("adoptedItems");
    relations.addObject().put("itemRef", "relation:roles").put("disposition", "ADOPTED")
        .put("fromRef", "object:a").put("toRef", "object:b").put("partRef", "object:a").put("wholeRef", "object:b");
    relations.addObject().put("itemRef", "relation:legacy").put("disposition", "ADOPTED")
        .put("fromRef", "object:a").put("toRef", "object:b");
    ObjectNode state = JsonNodeFactory.instance.objectNode();
    state.putObject("reviewedKnowledge").putObject("semanticSeed").put("profile", "HISTORICAL")
        .putObject("inputs").putArray("records");
    var refs = JsonNodeFactory.instance.arrayNode().add("object:a");
    Method old = org.sourceanalysis.app.runtime.OntologyArtifactReader.class.getDeclaredMethod("selectScopedLiveRecords",
        ObjectNode.class, ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class);
    Method versioned = org.sourceanalysis.app.runtime.OntologyArtifactReader.class.getDeclaredMethod("selectScopedReviewRecordsWithCompositionRoles",
        ObjectNode.class, ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class);
    old.setAccessible(true); versioned.setAccessible(true);
    ObjectNode oldSelection = (ObjectNode) invoke(old, null, view, state, refs);
    ObjectNode selection = (ObjectNode) invoke(versioned, null, view, state, refs);
    assertThat(oldSelection.at("/acceptedRecords/0/partRef").isMissingNode()).isTrue();
    assertThat(selection.at("/acceptedRecords/0/partRef").asText()).isEqualTo("object:a");
    assertThat(selection.at("/acceptedRecords/0/wholeRef").asText()).isEqualTo("object:b");
    assertThat(selection.at("/acceptedRecords/1/partRef").isMissingNode()).isTrue();
    assertThat(selection.at("/acceptedRecords/1/wholeRef").isMissingNode()).isTrue();
  }

  @Test void generatedReadUsesAuthenticatedValuesAndSelectedSource() throws Exception {
    ObjectNode scope = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-scoped-live-scope-v1");
    ObjectNode group = scope.putArray("scopes").addObject().put("scopeRef", "scope:one");
    group.putArray("recordRefs").add("record:one"); group.putArray("sourceRefs").add("source:one"); group.putNull("correctionRecordRef");
    ObjectNode q = group.putArray("questions").addObject().put("questionRef", "question:one").put("problem", "Review the definition");
    q.putArray("targetRefs").add("record:one"); q.putArray("requestedFacets").add("meaning"); q.putArray("operationRefs");
    ObjectNode change = group.putArray("allowedChanges").addObject().put("recordRef", "record:one");
    change.putArray("fields").add("meaning"); change.putArray("statementKinds").add("RECORD_FIELD");
    scope.putArray("sourceUnits");
    ObjectNode selection = JsonNodeFactory.instance.objectNode();
    selection.putArray("records").addObject().put("recordRef", "record:one").put("category", "properties")
        .putObject("value").put("id", "record:one").put("meaning", "authenticated");
    ObjectNode origin = selection.putObject("origins").putObject("record:one").put("originStatus", "HISTORICAL_SOURCE_ELIGIBLE");
    origin.putObject("provenance").put("buildTask", "original:one");
    ObjectNode source = JsonNodeFactory.instance.objectNode();
    source.putArray("sourceUnits").addObject().put("ref", "source:one").put("text", "actual source");
    source.putArray("codeUnits").addObject().put("unitRef", "unit:one").put("sourceRef", "source:one").put("startLine", 1).put("endLine", 1);
    ObjectNode model = JsonNodeFactory.instance.objectNode().putObject("runtimeIdentity").put("model", "luna").put("reasoningEffort", "low");
    ObjectNode identity = JsonNodeFactory.instance.objectNode(); identity.set("runtimeIdentity", model);
    Method build = OntologyConfiguredRuntime.class.getDeclaredMethod("liveReadGoals", ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class, String.class);
    build.setAccessible(true);
    var goals = (com.fasterxml.jackson.databind.node.ArrayNode) invoke(build, null, scope, selection, source, identity, "snapshot:test");
    assertThat(goals.at("/0/input/records/0/value/meaning").asText()).isEqualTo("authenticated");
    assertThat(goals.at("/0/input/sourceUnits/0/text").asText()).isEqualTo("actual source");
    assertThat(goals.at("/0/sourceMap/scopedReadingTask/modelConfiguration/serviceTier").asText()).isEqualTo("fast");
    assertThat(goals.at("/0/sourceMap/scopedReadingTask/scopeTaskRefs/0").asText()).isEqualTo("record:one");
    assertThat(goals.at("/0/sourceMap/originKinds/record:one").asText()).isEqualTo("CURRENT_ONLY");
    Method digests = OntologyConfiguredRuntime.class.getDeclaredMethod("liveMaterialDigests", com.fasterxml.jackson.databind.node.ArrayNode.class);
    digests.setAccessible(true);
    ObjectNode frozen = (ObjectNode) invoke(digests, null, goals);
    assertThat(frozen.path("promptBundleSha256").asText()).hasSize(64);
    assertThat(frozen.at("/initialRequests/0/schemaSha256").asText()).hasSize(64);
  }

  @Test void correctionGoalUsesOnlySealedRejectedClaimAndStableOrigin() throws Exception {
    ObjectNode goal = JsonNodeFactory.instance.objectNode().put("scopeRef", "scope:one").put("initialStage", "READ").putNull("stableIdentity").put("nextRound", 1);
    ObjectNode input = goal.putObject("input");
    input.putArray("records").addObject().put("recordRef", "record:one");
    input.withArray("records").addObject().put("recordRef", "record:sibling");
    goal.putObject("sourceMap").putObject("scopedReadingTask").put("stage", "READ");
    ObjectNode origin = JsonNodeFactory.instance.objectNode().put("originStatus", "HISTORICAL_SOURCE_ELIGIBLE").put("id", "record:one").put("kind", "properties");
    origin.putObject("rawRecord").put("key", "record:one").put("meaning", "normalized current projection");
    ObjectNode originalRaw = origin.putObject("originalRawRecord").put("key", "original:one").put("meaning", "original claim");
    origin.put("rawOriginAuthenticated", true).put("originalKey", "original:one").put("originalRawFormat", "SEALED_LEGACY_THIN_MODEL_RAW")
        .put("originalRecordSha256", java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
            .digest(JSON.encodeCanonical(originalRaw).copyToByteArray())));
    origin.putObject("facet").put("recordRef", "record:one").put("status", "VERIFIED")
        .put("confirmedError", true).put("originalAssessment", "REJECTED").put("rootCause", "REVIEWED_ERROR").put("explanation", "source review");
    origin.putObject("provenance").put("buildTask", "original:one").put("recordPointer", "/records/0").put("originalKey", "original:one");
    Method prepare = OntologyConfiguredRuntime.class.getDeclaredMethod("liveCorrectionGoal", ObjectNode.class, ObjectNode.class, String.class, int.class);
    prepare.setAccessible(true);
    ObjectNode result = (ObjectNode) invoke(prepare, null, goal, origin, "a".repeat(64), 1);
    assertThat(result.path("initialStage").asText()).isEqualTo("CORRECT");
    assertThat(result.path("stableIdentity").asText()).hasSize(64);
    assertThat(result.at("/input/priorProposal/meaning").asText()).isEqualTo("original claim");
    assertThat(result.at("/input/lockedRecordRefs/0").asText()).isEqualTo("record:sibling");
    ((ObjectNode) origin.path("facet")).put("confirmedError", false);
    assertThatThrownBy(() -> invoke(prepare, null, goal, origin, "a".repeat(64), 1)).isInstanceOf(IllegalArgumentException.class);
  }

  private record HistoricalAccountingFixture(ObjectNode scope,
      org.sourceanalysis.app.runtime.OntologyUseExecutionContext.ScopedReadingBudgetProof proof, ObjectNode origin) {}

  @Test void historicalAccountingRejectsMatchingOriginalTask() throws Exception {
    HistoricalAccountingFixture fixture = historicalAccountingFixture("ontology-refinement");
    Method method = historicalAccountingMethod();
    ObjectNode receipt = (ObjectNode) invoke(method, null, fixture.scope(), fixture.proof(), fixture.origin(), "d".repeat(64));
    assertThat(receipt.path("externalPhysicalStarts").asInt()).isEqualTo(1);
    ((ObjectNode) fixture.origin().path("provenance")).put("buildTask", "original:other");
    assertThatThrownBy(() -> invoke(method, null, fixture.scope(), fixture.proof(), fixture.origin(), "d".repeat(64)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void historicalObjectBoundaryPhaseIsReadOnlyAccountingAndUnknownPhaseIsRejected() throws Exception {
    HistoricalAccountingFixture supported = historicalAccountingFixture("ontology-object-boundary");
    Method method = historicalAccountingMethod();
    ObjectNode receipt = (ObjectNode) invoke(method, null, supported.scope(), supported.proof(), supported.origin(), "d".repeat(64));
    assertThat(receipt.path("externalPhysicalStarts").asInt()).isEqualTo(1);
    assertThat(receipt.path("historicalPhase").asText()).isEqualTo("ontology-object-boundary");
    HistoricalAccountingFixture unknown = historicalAccountingFixture("ontology-unregistered");
    assertThatThrownBy(() -> invoke(method, null, unknown.scope(), unknown.proof(), unknown.origin(), "d".repeat(64)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private Method historicalAccountingMethod() throws Exception {
    Method method = OntologyConfiguredRuntime.class.getDeclaredMethod("liveHistoricalAccounting", ObjectNode.class,
        org.sourceanalysis.app.runtime.OntologyUseExecutionContext.ScopedReadingBudgetProof.class, ObjectNode.class, String.class);
    method.setAccessible(true); return method;
  }

  private HistoricalAccountingFixture historicalAccountingFixture(String phase) throws Exception {
    ObjectNode ledger = JsonNodeFactory.instance.objectNode().put("schemaVersion", "generic-thin-call-ledger-v1");
    ledger.putArray("calls").addObject().put("taskRef", "historical-task").put("scope", "suite");
    Path ledgerFile = writeJson("ledger.json", ledger);
    ObjectNode config = JsonNodeFactory.instance.objectNode().put("schemaVersion", "object-boundary-budget-config-v1")
        .put("sourceBasisSha256", "a".repeat(64)).put("cohortId", "b".repeat(64))
        .put("maxStarts", 100).put("maxConcurrency", 8).put("externalPhysicalStarts", 1)
        .put("journalRoot", temporary.toAbsolutePath().normalize().toString())
        .put("privateAccountingRunId", "analysis-run:" + "f".repeat(64))
        .put("privateAccountingRunIsNotFormalPublication", true).put("phase", phase);
    config.putArray("entryIds").add("entry");
    config.putArray("externalLedgers").addObject().put("path", ledgerFile.toString()).put("sha256", digest(ledgerFile)).put("physicalStarts", 1);
    ObjectNode legacy = config.putObject("targets").putObject("scope").put("stableIdentity", "c".repeat(64))
        .put("historicalStartsInNativeRecordLedger", 0).put("remainingAtPreflight", 3).put("priorPurpose", "review").put("identityPolicy", "policy");
    ObjectNode descriptor = legacy.putObject("identityDescriptor").put("domain", "legacy").put("sourceBasisSha256", "a".repeat(64))
        .put("fieldFamily", "OBJECT_BOUNDARY");
    descriptor.putArray("objectRefs").add("object:one");
    legacy.put("stableIdentity", java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
        .digest(JSON.encodeCanonical(descriptor).copyToByteArray())));
    Path configFile = writeJson("history.json", config);
    ObjectNode manifest = JsonNodeFactory.instance.objectNode().put("schemaVersion", "generic-refinement-frozen-inputs-v1");
    manifest.putArray("suites").addObject().put("id", "suite").putArray("calls").add("original:other");
    manifest.putArray("sourceFiles"); manifest.putArray("excludedFromGeneration");
    Path manifestFile = writeJson("manifest.json", manifest);
    ObjectNode scope = JsonNodeFactory.instance.objectNode(); ObjectNode history = scope.putObject("historicalAccounting");
    history.putObject("configuration").put("file", configFile.toString()).put("sha256", digest(configFile));
    history.putObject("sourceManifest").put("file", manifestFile.toString()).put("sha256", digest(manifestFile));
    var proof = new org.sourceanalysis.app.runtime.OntologyUseExecutionContext.ScopedReadingBudgetProof(
        temporary.toAbsolutePath().normalize(), "b".repeat(64), "a".repeat(64), java.util.List.of("entry"), 100, 6, 8, "quota");
    ObjectNode origin = JsonNodeFactory.instance.objectNode().put("kind", "properties");
    origin.putObject("provenance").put("buildTask", "original:one");
    return new HistoricalAccountingFixture(scope, proof, origin);
  }

  private Path writeJson(String name, ObjectNode value) throws Exception {
    return Files.write(temporary.resolve(name), JSON.encodeCanonical(value).copyToByteArray()).toAbsolutePath();
  }

  private static String digest(Path file) throws Exception {
    return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
  }

  @Test void trustedParentBindsExternalStartCountToAuthenticatedRepairReceipt() throws Exception {
    ObjectNode finish = JsonNodeFactory.instance.objectNode().put("schemaVersion", "object-boundary-budget-bridge-receipt-v1")
        .put("cohortId", "b".repeat(64)).put("externalPhysicalStarts", 1).put("conservativeRemaining", 89);
    finish.putObject("after").put("maxStarts", 100).put("reservedStarts", 10);
    byte[] bytes = JSON.encodeCanonical(finish).copyToByteArray();
    ObjectNode frozen = JsonNodeFactory.instance.objectNode();
    ObjectNode transport = frozen.putObject("refinementExecution").putObject("scopedRelationInput").putArray("savedRepairPairs")
        .addObject().putObject("history").putObject("reviewFinish");
    transport.put("originalUtf8Base64", java.util.Base64.getEncoder().encodeToString(bytes))
        .put("originalSha256", java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes)));
    var proof = new org.sourceanalysis.app.runtime.OntologyUseExecutionContext.ScopedReadingBudgetProof(
        temporary.toAbsolutePath().normalize(), "b".repeat(64), "a".repeat(64), java.util.List.of("entry"), 100, 6, 8, "quota");
    Method method = OntologyConfiguredRuntime.class.getDeclaredMethod("liveTrustedExternalStarts", ObjectNode.class,
        org.sourceanalysis.app.runtime.OntologyUseExecutionContext.ScopedReadingBudgetProof.class);
    method.setAccessible(true);
    assertThat(invoke(method, null, frozen, proof)).isEqualTo(1);
    transport.put("originalSha256", "c".repeat(64));
    assertThatThrownBy(() -> invoke(method, null, frozen, proof)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void writeCapableReadIsBoundToAuthenticatedOriginalAndStableAttempt() throws Exception {
    ObjectNode goal = JsonNodeFactory.instance.objectNode().put("scopeRef", "scope:one").put("initialStage", "READ").putNull("stableIdentity").put("nextRound", 1);
    goal.putObject("input").putArray("records").addObject().put("recordRef", "current:one");
    ObjectNode origin = JsonNodeFactory.instance.objectNode().put("id", "current:one").put("kind", "properties")
        .put("originStatus", "HISTORICAL_SOURCE_ELIGIBLE").put("rawOriginAuthenticated", true)
        .put("originalKey", "original:one").put("originalRawFormat", "SEALED_LEGACY_THIN_MODEL_RAW");
    ObjectNode raw = origin.putObject("originalRawRecord").put("key", "original:one");
    origin.put("originalRecordSha256", java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
        .digest(JSON.encodeCanonical(raw).copyToByteArray())));
    origin.putObject("provenance").put("buildTask", "original:one").put("recordPointer", "/records/0").put("originalKey", "original:one");
    Method method = OntologyConfiguredRuntime.class.getDeclaredMethod("liveWriteReadGoal", ObjectNode.class, ObjectNode.class, String.class, int.class);
    method.setAccessible(true);
    ObjectNode result = (ObjectNode) invoke(method, null, goal, origin, "a".repeat(64), 1);
    assertThat(result.path("initialStage").asText()).isEqualTo("READ");
    assertThat(result.path("stableIdentity").asText()).hasSize(64);
    origin.put("rawOriginAuthenticated", false);
    assertThatThrownBy(() -> invoke(method, null, goal, origin, "a".repeat(64), 1)).isInstanceOf(IllegalArgumentException.class);
  }

  private ObjectNode plan() {
    ObjectNode p = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-refinement-plan-v22")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW")
        .put("mode", "READ_REVIEW_ADOPT")
        .put("expectedBaseCatalogSha256", "c".repeat(64));
    p.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(ref("1")));
    p.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(ref("5")));
    p.putObject("scopedLiveScope").put("file", temporary.resolve("scope.json").toAbsolutePath().toString())
        .put("sha256", "c".repeat(64));
    p.putObject("readingBudget").put("maxNewStarts", 10).put("maxConcurrency", 6);
    p.putArray("tasks");
    return p;
  }

  private static ModulePublicationReference ref(String digit) {
    return new ModulePublicationReference(new AnalysisStepModuleAddress(
        AnalysisRunId.parse("analysis-run:" + digit.repeat(64)), AnalysisStepKey.REPOSITORY_KNOWLEDGE,
        6, "ontology-catalog-publisher"), ModuleArtifactRoot.parse("module-root:" + digit.repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + digit.repeat(64)), Sha256Digest.parse(digit.repeat(64)));
  }

  private Object load(ObjectNode plan) throws Exception {
    Path path = Files.write(temporary.resolve("plan.json"), JSON.encodeCanonical(plan).copyToByteArray());
    Method method = Class.forName(PLAN).getDeclaredMethod("load", Path.class);
    method.setAccessible(true);
    return invoke(method, null, path);
  }

  private static Object invoke(Method method, Object target, Object... args) throws Exception {
    try { return method.invoke(target, args); }
    catch (InvocationTargetException e) {
      if (e.getCause() instanceof Exception x) throw x;
      if (e.getCause() instanceof Error x) throw x;
      throw new AssertionError(e.getCause());
    }
  }
}
