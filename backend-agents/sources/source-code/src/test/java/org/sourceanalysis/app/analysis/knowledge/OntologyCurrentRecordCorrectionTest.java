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
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTarget.VerifiedCurrentEditTarget;
import org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTarget.RecordedAttempt;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.Scope;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.Budget;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.ReadingResult;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** Pure replacement and missing-capability boundaries only; no test fabricates a source cap. */
class OntologyCurrentRecordCorrectionTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final String ID = "current:" + "c".repeat(64);
  private static final String A = "current:" + "a".repeat(64), B = "current:" + "b".repeat(64);
  @TempDir Path directory;

  @Test
  void pureReplacementUpdatesExactMirrorsAndBeforeNameLabelsWithoutChangingRoleTopology() throws Exception {
    Fixture fixture = fixture();
    ObjectNode original = fixture.view().deepCopy();
    ObjectNode expected = original.deepCopy();
    for (String pointer : List.of("/effectiveCatalog/relations/0", "/effectiveCatalog/records/1",
        "/presentationData/normalizedRecords/relations/0", "/presentationData/normalizedRecords/records/1")) {
      replaceAt(expected, pointer, fixture.afterPublic());
    }
    for (String pointer : List.of("/effectiveCatalog/overviewGraph/edges/0",
        "/effectiveCatalog/scopes/0/view/graph/edges/0", "/effectiveCatalog/scenarios/0/view/graph/edges/0")) {
      ((ObjectNode) expected.at(pointer)).put("label", "Corrected relation name");
    }

    ObjectNode result = replace(fixture.view(), fixture.beforePublic(), fixture.afterFull());

    assertThat(result).isEqualTo(expected);
    assertThat(fixture.view()).isEqualTo(original);
    assertThat(result.at("/effectiveCatalog/relations/1")).isEqualTo(original.at("/effectiveCatalog/relations/1"));
    assertThat(result.at("/semanticCorrespondence")).isEqualTo(original.at("/semanticCorrespondence"));
    assertThat(result.at("/effectiveCatalog/overviewGraph/edges/1/label").asText()).isEqualTo("Independent role label");
    assertThat(result.at("/effectiveCatalog/overviewGraph/edges/2")).isEqualTo(original.at("/effectiveCatalog/overviewGraph/edges/2"));
    assertThat(result.at("/effectiveCatalog/relations/0/meaning").asText()).isEqualTo("Corrected current meaning");
  }

  @Test
  void pureReplacementRejectsDuplicateIdentityOrDriftedAndMissingMirrors() throws Exception {
    for (Consumer<ObjectNode> mutation : List.<Consumer<ObjectNode>>of(
        view -> view.withObject("effectiveCatalog").withArray("relations").add(view.at("/effectiveCatalog/relations/0").deepCopy()),
        view -> ((ObjectNode) view.at("/effectiveCatalog/records/1")).put("meaning", "drifted mirror"),
        view -> ((ArrayNode) view.at("/presentationData/normalizedRecords/relations")).remove(0))) {
      Fixture fixture = fixture();
      mutation.accept(fixture.view());
      ObjectNode beforeCall = fixture.view().deepCopy();
      assertThatThrownBy(() -> replace(fixture.view(), fixture.beforePublic(), fixture.afterFull()))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(fixture.view()).isEqualTo(beforeCall);
    }
    Fixture wrongIdentity = fixture();
    wrongIdentity.afterFull().put("key", "current:another-relation");
    assertThatThrownBy(() -> replace(wrongIdentity.view(), wrongIdentity.beforePublic(), wrongIdentity.afterFull()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void pureReplacementRejectsUnprovenTargetEdgeConnectionProvenanceWithoutGuessing() throws Exception {
    Fixture fixture = fixture();
    ((ObjectNode) fixture.view().at("/effectiveCatalog/scopes/0/view/graph/edges/0"))
        .putArray("fieldConnections").addObject().put("holderField", "not-the-registered-before-field");
    ObjectNode beforeCall = fixture.view().deepCopy();

    assertThatThrownBy(() -> replace(fixture.view(), fixture.beforePublic(), fixture.afterFull()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(fixture.view()).isEqualTo(beforeCall);
  }

  @Test
  void publicSavedEvaluationRequiresTheRealSourceCapabilityBeforeReadingTheJournal() throws Exception {
    var fixture = OntologyBoundedCurrentRefinerTest.fixture(directory, "missing-cap", 2);
    ObjectNode budget = fixture.store().ontologyReadingBudget(fixture.readingBudget());
    assertThatThrownBy(() -> evaluate(null, fixture.policy(), fixture.sources(), fixture.runId(), fixture.store()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(fixture.providerCalls()).isZero();
    assertThat(fixture.store().readOntologyOutcome(fixture.read().request().taskId())).isEmpty();
    assertThat(fixture.store().readOntologyStarted(fixture.read().request().taskId())).isEmpty();
    assertThat(fixture.store().ontologyReadingBudget(fixture.readingBudget())).isEqualTo(budget);
  }

  @Test
  void mechanicalNewExecutionUsesExactSavedPreparationAndReusesFinishedOrUnknownJobsWithoutStarts() throws Exception {
    var fixture = OntologyBoundedCurrentRefinerTest.fixture(directory, "new-third", 2);
    List<RecordedAttempt> prefix = storedPrefix(fixture);
    Object first = executePrepared(fixture, prefix);
    assertThat(member(first, "modelStarts")).isEqualTo(1);
    assertThat(member(first, "prepared")).isInstanceOf(OntologyRefinementInput.PreparedRead.class);
    var prepared = (OntologyRefinementInput.PreparedRead) member(first, "prepared");
    assertThat(prepared.sourceMap()).isEqualTo(OntologySavedCurrentPatch.prepare(fixture.policy(), fixture.sources()).sourceMap());
    assertThat(fixture.capturedRequest()).isEqualTo(prepared.request());
    assertThat(((ReadingResult) member(first, "reading")).toJson().at("/metadata/structureValid").asBoolean()).isTrue();
    Object reused = executePrepared(fixture, prefix);
    assertThat(member(reused, "modelStarts")).isEqualTo(0);
    assertThat(fixture.providerCalls()).isEqualTo(1);
    assertThat(fixture.store().ontologyRefinementRecordAttemptSnapshot(fixture.attempt().stableIdentity(), 3)
        .path("usedAttempts").asInt()).isEqualTo(3);

    var unknown = OntologyBoundedCurrentRefinerTest.fixture(directory, "new-unknown", 2);
    unknown.store().writeOntologyStarted(unknown.read().request().taskId(), JSON.objectNode().put("schemaVersion", "ontology-refinement-started-v1"));
    Object uncertain = executePrepared(unknown, storedPrefix(unknown));
    assertThat(member(uncertain, "modelStarts")).isEqualTo(0);
    assertThat(((ReadingResult) member(uncertain, "reading")).toJson().path("diagnostics").findValuesAsText("code"))
        .containsExactly("ONTOLOGY_REFINEMENT_JOB_UNCERTAIN_STARTED");
    assertThat(unknown.providerCalls()).isZero();
  }

  @Test
  void mechanicalNewExecutionRejectsWrongOriginPrefixAndAdditionalOccupiedRounds() throws Exception {
    var fixture = OntologyBoundedCurrentRefinerTest.fixture(directory, "new-wrong-prefix", 2);
    List<RecordedAttempt> actual = storedPrefix(fixture);
    RecordedAttempt first = actual.get(0);
    List<RecordedAttempt> wrong = List.of(new RecordedAttempt(first.round(), first.policyFileName(), first.policySha256(),
        first.runId(), "wrong-origin-task", first.inputFingerprint(), first.outcomeSha256(), first.rawSha256(), first.structureValid()), actual.get(1));
    assertThatThrownBy(() -> executePrepared(fixture, wrong)).isInstanceOf(IllegalArgumentException.class);
    assertThat(fixture.providerCalls()).isZero();
    assertThat(fixture.store().ontologyReadingBudget(fixture.readingBudget()).path("reservedStarts").asInt()).isEqualTo(2);

    var full = OntologyBoundedCurrentRefinerTest.fixture(directory, "new-extra-round", 3);
    List<RecordedAttempt> prefix = storedPrefix(full);
    assertThatThrownBy(() -> executePrepared(full, prefix)).isInstanceOf(IllegalArgumentException.class);
    full.store().writeOntologyStarted(full.read().request().taskId(), JSON.objectNode().put("schemaVersion", "ontology-refinement-started-v1"));
    assertThatThrownBy(() -> executePrepared(full, prefix)).isInstanceOf(IllegalArgumentException.class);
    assertThat(full.providerCalls()).isZero();
  }

  @Test
  void publicNewExecutionRequiresTheRealSourceCapabilityBeforeAnyJournalOrProviderAction() throws Exception {
    var fixture = OntologyBoundedCurrentRefinerTest.fixture(directory, "new-missing-cap", 2);
    ObjectNode budget = fixture.store().ontologyReadingBudget(fixture.readingBudget());
    assertThatThrownBy(() -> executeNewWithoutCap(fixture)).isInstanceOf(IllegalArgumentException.class);
    assertThat(fixture.providerCalls()).isZero();
    assertThat(fixture.store().readOntologyStarted(fixture.read().request().taskId())).isEmpty();
    assertThat(fixture.store().ontologyReadingBudget(fixture.readingBudget())).isEqualTo(budget);
  }

  // Mechanical origin facts only. These are not a fabricated VerifiedCurrentEditTarget or an
  // assertion that this small fixture independently authenticates the real source/publication chain.
  private static List<RecordedAttempt> storedPrefix(OntologyBoundedCurrentRefinerTest.Fixture fixture) {
    java.util.ArrayList<RecordedAttempt> result = new java.util.ArrayList<>();
    for (int round = 1; round <= 2; round++) {
      ObjectNode origin = fixture.store().ontologyRefinementRecordAttemptOrigin(fixture.attempt().stableIdentity(), round, 3).orElseThrow();
      result.add(new RecordedAttempt(round, "historical-" + round + ".json", "a".repeat(64),
          origin.path("runId").asText(), origin.path("taskKey").asText(), origin.path("inputFingerprint").asText(),
          "b".repeat(64), "c".repeat(64), true));
    }
    return List.copyOf(result);
  }

  private static Object executePrepared(OntologyBoundedCurrentRefinerTest.Fixture fixture,
      List<RecordedAttempt> prefix) {
    try {
      Method method = type().getDeclaredMethod("executePreparedNew", CurrentPolicy.class, VerifiedSourceTextSet.class,
          List.class, AnalysisRunId.class, PrivateModelJobResultStore.class, Scope.class, Budget.class,
          ReadingBudgetBinding.class, OntologyBusinessRefiner.class, boolean.class);
      method.setAccessible(true);
      return invoke(method, null, fixture.policy(), fixture.sources(), prefix, fixture.runId(), fixture.store(),
          fixture.scope(), fixture.budget(), fixture.readingBudget(), fixture.refiner(), false);
    } catch (NoSuchMethodException missing) { throw new AssertionError("finite current new-execution seam is missing", missing); }
  }

  private static Object executeNewWithoutCap(OntologyBoundedCurrentRefinerTest.Fixture fixture) {
    try {
      Method method = type().getMethod("executeNew", VerifiedCurrentEditTarget.class, CurrentPolicy.class,
          VerifiedSourceTextSet.class, AnalysisRunId.class, PrivateModelJobResultStore.class, Scope.class, Budget.class,
          ReadingBudgetBinding.class, OntologyBusinessRefiner.class, boolean.class);
      return invoke(method, null, null, fixture.policy(), fixture.sources(), fixture.runId(), fixture.store(),
          fixture.scope(), fixture.budget(), fixture.readingBudget(), fixture.refiner(), false);
    } catch (NoSuchMethodException missing) { throw new AssertionError("authenticated current new-execution interface is missing", missing); }
  }

  private static Object member(Object value, String name) throws Exception {
    Method method = value.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return method.invoke(value);
  }

  private static Fixture fixture() {
    ObjectNode full = JSON.objectNode().put("id", ID).put("key", ID).put("kind", "relations")
        .put("name", "Original relation name").put("meaning", "Original current meaning").put("from", A).put("to", B);
    full.putObject("sourceReview").put("state", "SOURCE_REVIEWED");
    full.putArray("support").addObject().put("sourceKey", "retained-source").put("quote", "private retained evidence");
    full.putArray("connections").addObject().put("holderRef", A).put("targetRef", B)
        .put("holderField", "parentId").put("targetIdentityField", "id");
    full.putArray("fieldConnections").addObject().put("holderRef", B).put("targetRef", A)
        .put("holderField", "backReferenceId").put("targetIdentityField", "id");
    ObjectNode objects = JSON.objectNode();
    objects.putArray("objects").addObject().put("id", A).put("key", A).put("kind", "objects").put("name", "First object");
    objects.withArray("objects").addObject().put("id", B).put("key", B).put("kind", "objects").put("name", "Second object");
    ObjectNode view = envelope(full, objects.withArray("objects"));
    ObjectNode sibling = full.deepCopy().put("id", "current:" + "d".repeat(64)).put("key", "current:" + "d".repeat(64));
    view.withObject("effectiveCatalog").withArray("relations").add(sibling);
    view.withObject("effectiveCatalog").putArray("records").add(sibling.deepCopy()).add(full.deepCopy());
    ObjectNode normalized = view.withObject("presentationData").putObject("normalizedRecords");
    normalized.putArray("relations").add(full.deepCopy()).add(sibling.deepCopy());
    normalized.putArray("records").add(sibling.deepCopy()).add(full.deepCopy());
    view = OntologyCatalogPublisher.publicCurrentBusinessViewV2(view);
    ObjectNode beforePublic = ((ObjectNode) view.at("/effectiveCatalog/relations/0")).deepCopy();
    ObjectNode afterFull = full.deepCopy().put("name", "Corrected relation name").put("meaning", "Corrected current meaning");
    ObjectNode afterPublic = (ObjectNode) OntologyCatalogPublisher.publicCurrentBusinessViewV2(
        envelope(afterFull, objects.withArray("objects"))).at("/effectiveCatalog/relations/0");
    ObjectNode effective = view.withObject("effectiveCatalog");
    ObjectNode overview = graph(beforePublic, "overview");
    ObjectNode role = ((ObjectNode) overview.path("edges").get(0)).deepCopy().put("id", "role-edge").put("label", "Independent role label");
    role.set("fieldConnections", beforePublic.path("fieldConnections").deepCopy());
    overview.withArray("edges").add(role);
    ObjectNode unrelated = ((ObjectNode) overview.path("edges").get(0)).deepCopy().put("id", "other-edge")
        .put("recordRef", sibling.path("id").asText()).put("label", beforePublic.path("name").asText());
    overview.withArray("edges").add(unrelated);
    effective.set("overviewGraph", overview);
    effective.putArray("scopes").addObject().put("id", "scope-one").putObject("view").set("graph", graph(beforePublic, "scope"));
    effective.putArray("scenarios").addObject().put("id", "scenario-one").putObject("view").set("graph", graph(beforePublic, "scenario"));
    view.putObject("semanticCorrespondence").put("oldRecordSha256", "e".repeat(64)).put("status", "HISTORICAL_REVIEW");
    return new Fixture(view, beforePublic, afterFull, afterPublic);
  }

  private static ObjectNode envelope(ObjectNode record, ArrayNode objects) {
    ObjectNode envelope = JSON.objectNode().put("schemaVersion", "ontology-derived-view-v1");
    ObjectNode effective = envelope.putObject("effectiveCatalog");
    effective.set("objects", objects.deepCopy());
    effective.putArray("relations").add(record.deepCopy());
    effective.putArray("records").add(record.deepCopy());
    envelope.putObject("presentationData");
    envelope.putArray("dispositions");
    return envelope;
  }

  private static ObjectNode graph(ObjectNode record, String id) {
    ObjectNode graph = JSON.objectNode();
    graph.putArray("nodeRefs").add("folded-parent").add(B);
    graph.putArray("nodes").addObject().put("id", "folded-parent");
    ObjectNode edge = graph.putArray("edges").addObject().put("id", id + "-edge").put("recordRef", ID)
        .put("from", "folded-parent").put("to", B).put("type", "EXISTING_ROLE")
        .put("role", "source-role").put("label", record.path("name").asText());
    edge.set("fieldConnections", record.path("connections").deepCopy());
    edge.put("historicalWitnessSha256", "f".repeat(64));
    return graph;
  }

  private static void replaceAt(ObjectNode root, String pointer, JsonNode value) {
    int slash = pointer.lastIndexOf('/');
    ((ArrayNode) root.at(pointer.substring(0, slash))).set(Integer.parseInt(pointer.substring(slash + 1)), value.deepCopy());
  }

  private static ObjectNode replace(ObjectNode view, ObjectNode before, ObjectNode after) {
    try {
      Method method = type().getDeclaredMethod("replaceAcceptedRecord", ObjectNode.class, ObjectNode.class, ObjectNode.class);
      method.setAccessible(true);
      return (ObjectNode) invoke(method, null, view, before, after);
    } catch (NoSuchMethodException missing) { throw new AssertionError("exact saved-current replacement is missing", missing); }
  }

  private static Object evaluate(VerifiedCurrentEditTarget target, CurrentPolicy policy, VerifiedSourceTextSet sources,
      AnalysisRunId run, PrivateModelJobResultStore store) {
    try {
      Method method = type().getMethod("evaluateSaved", VerifiedCurrentEditTarget.class, CurrentPolicy.class,
          VerifiedSourceTextSet.class, AnalysisRunId.class, PrivateModelJobResultStore.class, ObjectNode.class, String.class);
      return invoke(method, null, target, policy, sources, run, store, null, null);
    } catch (NoSuchMethodException missing) { throw new AssertionError("authenticated saved-current evaluation is missing", missing); }
  }

  private static Class<?> type() {
    try { return Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordCorrection"); }
    catch (ClassNotFoundException missing) { throw new AssertionError("saved-current correction source interface is missing", missing); }
  }

  private static Object invoke(Method method, Object receiver, Object... arguments) {
    try { return method.invoke(receiver, arguments); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
  }

  private record Fixture(ObjectNode view, ObjectNode beforePublic, ObjectNode afterFull, ObjectNode afterPublic) {}
}
