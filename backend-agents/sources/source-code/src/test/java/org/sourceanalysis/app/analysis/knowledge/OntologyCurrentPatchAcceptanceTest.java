package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Exact acceptance data against a real isolated scripted capture, never a hand-made Candidate. */
class OntologyCurrentPatchAcceptanceTest {
  private static final String AUTHOR = "operator:fixture-reviewer";
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  @TempDir Path directory;

  @Test
  void acceptsTheExactSavedThirdRoundWithoutAnotherCallOrLedgerChange() throws Exception {
    Fixture fixture = fixture("apply");
    ObjectNode budget = fixture.execution().store().ontologyReadingBudget(fixture.execution().readingBudget());
    ObjectNode attempts = fixture.execution().store().ontologyRefinementRecordAttemptSnapshot(
        fixture.execution().attempt().stableIdentity(), 3);
    ObjectNode after = fixture.candidate().after();
    Object result = verify(fixture.execution().policy(), fixture.candidate(), fixture.acceptance(), AUTHOR);

    assertThat(member(result, "decision")).isEqualTo("APPLY");
    assertThat(member(result, "author")).isEqualTo(AUTHOR);
    assertThat(member(result, "allowedChangedPaths")).isEqualTo(List.of("/meaning", "/connections/0"));
    assertThat(fixture.execution().providerCalls()).isEqualTo(1);
    assertThat(fixture.execution().store().ontologyReadingBudget(fixture.execution().readingBudget())).isEqualTo(budget);
    assertThat(fixture.execution().store().ontologyRefinementRecordAttemptSnapshot(
        fixture.execution().attempt().stableIdentity(), 3)).isEqualTo(attempts);
    assertThat(attempts.path("usedAttempts").asInt()).isEqualTo(3);
    assertThat(fixture.candidate().after()).isEqualTo(after);
    ((ObjectNode) member(result, "toJson")).removeAll();
    assertThat(member(result, "toJson")).isEqualTo(fixture.acceptance());
    assertThatThrownBy(((List<?>) member(result, "allowedChangedPaths"))::clear)
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void deferAndRejectMayRecordNarrowedOrEmptyPathsWithoutApplyingAnything() throws Exception {
    Fixture fixture = fixture("defer");
    ObjectNode deferred = fixture.acceptance().deepCopy().put("decision", "DEFER");
    deferred.putArray("allowedChangedPaths").add("/meaning");
    ObjectNode before = fixture.candidate().after();
    assertThat(member(verify(fixture.execution().policy(), fixture.candidate(), deferred, AUTHOR), "decision"))
        .isEqualTo("DEFER");
    ObjectNode rejected = fixture.acceptance().deepCopy().put("decision", "REJECT");
    rejected.putArray("allowedChangedPaths");
    assertThat(member(verify(fixture.execution().policy(), fixture.candidate(), rejected, AUTHOR), "decision"))
        .isEqualTo("REJECT");
    assertThat(fixture.candidate().after()).isEqualTo(before);
    assertThat(fixture.execution().providerCalls()).isEqualTo(1);
  }

  @Test
  void requiresTheSeparatelyFrozenAuthorAndOperatorRoleRatherThanModelSelfAcceptance() throws Exception {
    Fixture fixture = fixture("author");
    for (Consumer<ObjectNode> mutation : List.<Consumer<ObjectNode>>of(
        value -> value.put("author", "another-operator"), value -> value.put("author", ""),
        value -> value.put("reason", ""), value -> value.put("sourceRole", "LLM_SELF"),
        value -> value.remove("sourceRole"), value -> value.put("decision", "AUTO_ACCEPT"))) {
      rejects(fixture, mutation);
    }
    assertThatThrownBy(() -> verify(fixture.execution().policy(), fixture.candidate(), fixture.acceptance(), ""))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(fixture.execution().providerCalls()).isEqualTo(1);
  }

  @Test
  void rejectsDriftInCurrentCheckpointBeforeImagesCandidateCaptureSourcesOrPolicy() throws Exception {
    Fixture fixture = fixture("binding");
    for (String pointer : List.of("/stableIdentity", "/currentEditBeforeSha256", "/viewBeforeSha256",
        "/sourceReceiptsSha256", "/candidate/inputFingerprint", "/candidate/outcomeSha256",
        "/candidate/rawSha256", "/candidate/afterSha256", "/currentCheckpoint/moduleReceiptSha256/value")) {
      rejects(fixture, value -> putAt(value, pointer, "f".repeat(64)));
    }
    rejects(fixture, value -> value.withObject("candidate").put("runId", "analysis-run:" + "f".repeat(64)));
    rejects(fixture, value -> value.withObject("candidate").put("taskKey", "different-task"));
    rejects(fixture, value -> value.set("currentCheckpoint",
        fixture.execution().policy().toJson().at("/currentBaseline/viewBefore/checkpoint").deepCopy()));
    ObjectNode policy = fixture.execution().policy().toJson();
    for (String pointer : List.of("/permissions", "/nextRecipe", "/nextRecipe/taskTemplate")) {
      ((ObjectNode) policy.at(pointer)).withArray("namedErrors").add("different-registered-question");
    }
    CurrentPolicy otherPolicy = OntologyRecordCorrectionPolicy.reopenCurrent(policy);
    assertThatThrownBy(() -> verify(otherPolicy, fixture.candidate(), fixture.acceptance(), AUTHOR))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(fixture.execution().providerCalls()).isEqualTo(1);
  }

  @Test
  void applyMustCoverActualChangesAndCannotWidenPermissionsToUnsignedSiblings() throws Exception {
    Fixture fixture = fixture("paths");
    rejects(fixture, value -> value.putArray("allowedChangedPaths").add("/meaning"));
    for (String invalid : List.of("/connections", "/connections/1", "/connections/00", "/connections/-1",
        "/connections/0/holderRef", "/support", "/status", "/meaning/child", "/mean~2ing", "meaning")) {
      rejects(fixture, value -> value.withArray("allowedChangedPaths").add(invalid));
    }
    rejects(fixture, value -> value.withArray("allowedChangedPaths").add("/meaning"));
    assertThat(fixture.execution().providerCalls()).isEqualTo(1);
  }

  @Test
  void closesAllAcceptanceAndMetadataBoundariesAndRejectsCoercedPrimitiveValues() throws Exception {
    Fixture fixture = fixture("closed");
    for (String pointer : List.of("", "/candidate", "/currentCheckpoint", "/currentCheckpoint/address",
        "/currentCheckpoint/address/runId")) {
      rejects(fixture, value -> ((ObjectNode) value.at(pointer)).put("verified", true));
    }
    rejects(fixture, value -> value.remove("reason"));
    rejects(fixture, value -> value.put("schemaVersion", "ontology-current-record-acceptance-v2"));
    rejects(fixture, value -> value.put("sourceRole", true));
    rejects(fixture, value -> value.put("decisionId", 42));
    rejects(fixture, value -> value.withObject("candidate").put("afterSha256", 42));
    rejects(fixture, value -> value.putArray("allowedChangedPaths").add(0));
    assertThat(fixture.execution().providerCalls()).isEqualTo(1);
  }

  @Test
  void prechecksTheSavedAcceptanceDeclarationAgainstPlanFactsWithoutTakingACandidate() throws Exception {
    Fixture fixture = fixture("precheck-declaration");
    ObjectNode plannedCandidate = (ObjectNode) fixture.acceptance().path("candidate").deepCopy();
    String currentEditBefore = fixture.acceptance().path("currentEditBeforeSha256").asText();
    String viewBefore = fixture.acceptance().path("viewBeforeSha256").asText();

    Object facts = precheckDeclaration(fixture.acceptance(), plannedCandidate, AUTHOR,
        currentEditBefore, viewBefore);

    assertThat(facts).isNotNull();
    assertThat(facts.getClass().getSimpleName()).doesNotContain("Decision");

    ObjectNode differentCandidate = plannedCandidate.deepCopy().put("taskKey", "different-declared-task");
    assertThatThrownBy(() -> precheckDeclaration(fixture.acceptance(), differentCandidate, AUTHOR,
        currentEditBefore, viewBefore)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> precheckDeclaration(fixture.acceptance(), plannedCandidate, "other-operator",
        currentEditBefore, viewBefore)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> precheckDeclaration(fixture.acceptance(), plannedCandidate, AUTHOR,
        "f".repeat(64), viewBefore)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> precheckDeclaration(fixture.acceptance(), plannedCandidate, AUTHOR,
        currentEditBefore, "f".repeat(64))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode malformedMetadata = fixture.acceptance().deepCopy();
    ((ObjectNode) malformedMetadata.at("/currentCheckpoint/address")).put("runId", true);
    assertThatThrownBy(() -> precheckDeclaration(malformedMetadata, plannedCandidate, AUTHOR,
        currentEditBefore, viewBefore)).isInstanceOf(IllegalArgumentException.class);
    assertThat(fixture.execution().providerCalls()).isEqualTo(1);
  }

  private Fixture fixture(String suffix) throws Exception {
    var execution = OntologyBoundedCurrentRefinerTest.fixture(directory, suffix, 2);
    OntologyBoundedCurrentRefinerTest.execute(execution, execution.read());
    var candidate = OntologySavedCurrentPatch.reopen(execution.policy(), execution.sources(), execution.runId(), execution.store());
    return new Fixture(execution, candidate, wire(execution.policy(), candidate));
  }

  static ObjectNode wire(CurrentPolicy policy, OntologySavedCurrentPatch.Candidate candidate) {
    ObjectNode wire = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-current-record-acceptance-v1").put("decisionId", "acceptance:one-candidate")
        .put("decision", "APPLY").put("sourceRole", "OPERATOR_ACCEPTANCE").put("author", AUTHOR)
        .put("reason", "Reviewed this exact current candidate and its finite changes.")
        .put("stableIdentity", policy.originAnchor().stableIdentity())
        .put("currentEditBeforeSha256", policy.currentBaseline().currentEditBefore().recordSha256())
        .put("viewBeforeSha256", policy.currentBaseline().viewBefore().recordSha256());
    wire.set("currentCheckpoint", OntologyPublicationSupport.metadataNode(policy.currentBaseline().viewBefore().checkpoint()));
    wire.putObject("candidate").put("runId", candidate.runId().value()).put("taskKey", candidate.taskKey())
        .put("inputFingerprint", candidate.inputFingerprint()).put("outcomeSha256", candidate.outcomeSha256())
        .put("rawSha256", candidate.rawSha256()).put("afterSha256", candidate.afterSha256());
    candidate.changedFields().forEach(wire.putArray("allowedChangedPaths")::add);
    wire.put("sourceReceiptsSha256", OntologyPublicationSupport.sha256Hex(
        CANONICAL.encodeCanonical(candidate.sourceReceipts()).copyToByteArray()));
    return wire;
  }

  private static void putAt(ObjectNode root, String pointer, String text) {
    int last = pointer.lastIndexOf('/');
    ((ObjectNode) root.at(pointer.substring(0, last))).put(pointer.substring(last + 1), text);
  }

  private static void rejects(Fixture fixture, Consumer<ObjectNode> mutation) {
    ObjectNode wire = fixture.acceptance().deepCopy();
    mutation.accept(wire);
    assertThatThrownBy(() -> verify(fixture.execution().policy(), fixture.candidate(), wire, AUTHOR))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static Object verify(CurrentPolicy policy, OntologySavedCurrentPatch.Candidate candidate,
      ObjectNode wire, String author) {
    try {
      Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyCurrentPatchAcceptance");
      Method method = type.getDeclaredMethod("verify", CurrentPolicy.class, OntologySavedCurrentPatch.Candidate.class,
          ObjectNode.class, String.class);
      method.setAccessible(true);
      return invoke(method, null, policy, candidate, wire, author);
    } catch (ClassNotFoundException | NoSuchMethodException missing) {
      throw new AssertionError("finite current PATCH acceptance verifier is missing", missing);
    }
  }

  private static Object precheckDeclaration(ObjectNode acceptance, ObjectNode plannedCandidate,
      String expectedAuthor, String expectedCurrentEditBeforeSha256, String expectedViewBeforeSha256) {
    try {
      Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyCurrentPatchAcceptance");
      Method method = type.getDeclaredMethod("precheckDeclaration", ObjectNode.class, ObjectNode.class,
          String.class, String.class, String.class);
      method.setAccessible(true);
      return invoke(method, null, acceptance, plannedCandidate, expectedAuthor,
          expectedCurrentEditBeforeSha256, expectedViewBeforeSha256);
    } catch (ClassNotFoundException | NoSuchMethodException missing) {
      throw new AssertionError("pure current PATCH acceptance declaration precheck is missing", missing);
    }
  }

  private static Object member(Object receiver, String name) throws Exception {
    Method method = receiver.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return invoke(method, receiver);
  }

  private static Object invoke(Method method, Object receiver, Object... arguments) {
    try { return method.invoke(receiver, arguments); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
  }

  private record Fixture(OntologyBoundedCurrentRefinerTest.Fixture execution,
      OntologySavedCurrentPatch.Candidate candidate, ObjectNode acceptance) {}
}
