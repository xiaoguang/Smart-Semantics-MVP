package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** The inspection boundary must authenticate saved results without an execution configuration. */
class OntologyTaskExecutorSavedInspectionTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonNodeFactory NODES = JsonNodeFactory.instance;
  private static final AnalysisRunId RUN = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
  @TempDir Path root;

  @Test
  void missingSavedAnswerIsReportedWithoutCreatingAJobOrBudget() throws Exception {
    var prepared = prepared();
    var store = store();
    var before = hashes();
    assertThat(inspect(store, RUN, "ontologyEntryPair", prepared)).isEmpty();
    assertThat(hashes()).isEqualTo(before);
  }

  @Test
  void successfulSavedAnswerRevalidatesRawAndPreservesAllFiles() throws Exception {
    var prepared = prepared();
    var raw = OntologyScopedReferenceValidationTest.sourceResponse(prepared);
    var bytes = JSON.encodeCanonical(raw);
    var report = new OntologyResultValidator().validate(prepared, bytes);
    assertThat(report.structureValid()).isTrue();
    var outcome = new OntologyUseJobOutcome(prepared.packet().task().taskRef(),
        prepared.packet().task().kind(), OntologyUseJobOutcome.Status.SUCCEEDED,
        report.structureValid(), report.contractComplete(), report.response().orElseThrow(),
        report.toJson(), OntologyUseJobOutcome.preparedSnapshot(prepared),
        prepared.fingerprint(), metadata());
    var store = store();
    String key = sha(prepared.packet().task().taskRef().getBytes(StandardCharsets.UTF_8));
    store.writeOntologyOutcome(key, outcome.toJson());
    store.writeOntologyRaw(key, StructuredModelRawCapture.fromActual(bytes));
    var before = hashes();
    assertThat(JSON.encodeCanonical(inspect(store, RUN, "ontologyEntryPair", prepared)
        .orElseThrow().toJson())).isEqualTo(JSON.encodeCanonical(outcome.toJson()));
    assertThat(hashes()).isEqualTo(before);
  }

  @Test
  void savedEndedProviderFailureRemainsATerminalFailureNotAnAnswer() throws Exception {
    var prepared = prepared();
    var blocked = OntologyUseJobOutcome.blocked(prepared.packet().task().taskRef(),
        prepared.packet().task().kind(), "ontologyEntryPair", "PROVIDER_FAILED");
    var metadata = metadata().put("rawCaptureStatus", "NOT_AVAILABLE");
    var outcome = new OntologyUseJobOutcome(prepared.packet().task().taskRef(),
        prepared.packet().task().kind(), OntologyUseJobOutcome.Status.PROVIDER_FAILED,
        false, false, null, blocked.validation(), OntologyUseJobOutcome.preparedSnapshot(prepared),
        prepared.fingerprint(), metadata);
    var store = store();
    store.writeOntologyOutcome(sha(prepared.packet().task().taskRef().getBytes(StandardCharsets.UTF_8)),
        outcome.toJson());
    var before = hashes();
    var saved = inspect(store, RUN, "ontologyEntryPair", prepared).orElseThrow();
    assertThat(saved.status()).isEqualTo(OntologyUseJobOutcome.Status.PROVIDER_FAILED);
    assertThat(saved.response()).isEmpty();
    assertThat(JSON.encodeCanonical(saved.toJson())).isEqualTo(JSON.encodeCanonical(outcome.toJson()));
    assertThat(hashes()).isEqualTo(before);
  }

  @Test
  void unknownStartedCannotBeReclassifiedAsMissingOrRetried() throws Exception {
    var prepared = prepared();
    var store = store();
    store.writeOntologyStarted(sha(prepared.packet().task().taskRef().getBytes(StandardCharsets.UTF_8)),
        NODES.objectNode().put("taskRef", prepared.packet().task().taskRef()));
    var before = hashes();
    assertThatThrownBy(() -> inspect(store, RUN, "ontologyEntryPair", prepared))
        .isInstanceOf(IllegalStateException.class).hasMessageContaining("ONTOLOGY_JOB_UNCERTAIN_STARTED");
    assertThat(hashes()).isEqualTo(before);
  }

  @Test
  void wrongRunOrPhaseIsRejectedBeforeReadingAnyJob() throws Exception {
    var prepared = prepared();
    var store = store();
    var before = hashes();
    assertThatThrownBy(() -> inspect(store,
        AnalysisRunId.parse("analysis-run:" + "b".repeat(64)), "ontologyEntryPair", prepared))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> inspect(store, RUN, "ontologySingleEntry", prepared))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(hashes()).isEqualTo(before);
  }

  @Test
  void wrongSavedFingerprintCannotBecomeMissingOrBeReused() throws Exception {
    var prepared = prepared();
    var otherRequest = prepared("e".repeat(64));
    assertThat(otherRequest.packet().task().taskRef()).isEqualTo(prepared.packet().task().taskRef());
    var blocked = OntologyUseJobOutcome.blocked(prepared.packet().task().taskRef(),
        prepared.packet().task().kind(), "ontologyEntryPair", "PROVIDER_FAILED");
    var outcome = new OntologyUseJobOutcome(prepared.packet().task().taskRef(),
        prepared.packet().task().kind(), OntologyUseJobOutcome.Status.PROVIDER_FAILED,
        false, false, null, blocked.validation(), OntologyUseJobOutcome.preparedSnapshot(otherRequest),
        otherRequest.fingerprint(), metadata().put("rawCaptureStatus", "NOT_AVAILABLE"));
    var store = store();
    store.writeOntologyOutcome(sha(prepared.packet().task().taskRef().getBytes(StandardCharsets.UTF_8)), outcome.toJson());
    var before = hashes();
    assertThatThrownBy(() -> inspect(store, RUN, "ontologyEntryPair", prepared))
        .isInstanceOf(IllegalStateException.class).hasMessageContaining("ONTOLOGY_JOB_REOPEN_INVALID");
    assertThat(hashes()).isEqualTo(before);
  }

  @Test
  void mismatchedRawCannotPassEvenWhenSavedResponseAndFingerprintLookValid() throws Exception {
    var prepared = prepared();
    var raw = OntologyScopedReferenceValidationTest.sourceResponse(prepared);
    var bytes = JSON.encodeCanonical(raw);
    var report = new OntologyResultValidator().validate(prepared, bytes);
    assertThat(report.structureValid()).isTrue();
    var outcome = new OntologyUseJobOutcome(prepared.packet().task().taskRef(),
        prepared.packet().task().kind(), OntologyUseJobOutcome.Status.SUCCEEDED,
        report.structureValid(), report.contractComplete(), report.response().orElseThrow(),
        report.toJson(), OntologyUseJobOutcome.preparedSnapshot(prepared), prepared.fingerprint(), metadata());
    var store = store();
    String key = sha(prepared.packet().task().taskRef().getBytes(StandardCharsets.UTF_8));
    store.writeOntologyOutcome(key, outcome.toJson());
    store.writeOntologyRaw(key, StructuredModelRawCapture.fromActual(JSON.encodeCanonical(NODES.objectNode())));
    var before = hashes();
    assertThatThrownBy(() -> inspect(store, RUN, "ontologyEntryPair", prepared))
        .isInstanceOf(IllegalStateException.class).hasMessageContaining("ONTOLOGY_RAW_CAPTURE_REOPEN_INVALID");
    assertThat(hashes()).isEqualTo(before);
  }

  @Test
  void currentReadinessAuthenticatesHistoryButDoesNotReuseADifferentNormalRequest() throws Exception {
    var original = prepared();
    var current = prepared("c".repeat(64), "default");
    var raw = JSON.encodeCanonical(OntologyScopedReferenceValidationTest.sourceResponse(original));
    var report = new OntologyResultValidator().validate(original, raw);
    var outcome = new OntologyUseJobOutcome(original.packet().task().taskRef(),
        original.packet().task().kind(), OntologyUseJobOutcome.Status.SUCCEEDED,
        report.structureValid(), report.contractComplete(), report.response().orElseThrow(),
        report.toJson(), OntologyUseJobOutcome.preparedSnapshot(original), original.fingerprint(), metadata());
    var store = store();
    String key = sha(original.packet().task().taskRef().getBytes(StandardCharsets.UTF_8));
    store.writeOntologyOutcome(key, outcome.toJson());
    store.writeOntologyRaw(key, StructuredModelRawCapture.fromActual(raw));
    var before = hashes();
    var historicalOnly = currentHistory(store, original, current);
    assertThat((boolean) accessor(historicalOnly, "currentRequestMatches")).isFalse();
    assertThat(((OntologyUseJobOutcome) accessor(historicalOnly, "historical")).inputFingerprint())
        .isEqualTo(original.fingerprint());
    assertThat((boolean) accessor(currentHistory(store, original, original), "currentRequestMatches")).isTrue();
    assertThat(hashes()).isEqualTo(before);
    Path malformedRoot = Files.createDirectory(root.resolve("malformed-capture"));
    var malformed = new PrivateModelJobResultStore(malformedRoot.toRealPath(), RUN, "ontology-entry-pair");
    malformed.writeOntologyOutcome(key, outcome.toJson());
    malformed.writeOntologyRaw(key, StructuredModelRawCapture.fromActual(JSON.encodeCanonical(NODES.objectNode())));
    assertThatThrownBy(() -> currentHistory(malformed, original, current))
        .isInstanceOf(IllegalStateException.class).hasMessageContaining("ONTOLOGY_RAW_CAPTURE_REOPEN_INVALID");
  }

  @Test
  void currentReadinessCannotTurnUnknownStartedIntoANewRequest() throws Exception {
    var original = prepared();
    var current = prepared("c".repeat(64), "default");
    var store = store();
    store.writeOntologyStarted(sha(original.packet().task().taskRef().getBytes(StandardCharsets.UTF_8)),
        NODES.objectNode().put("taskRef", original.packet().task().taskRef()));
    var before = hashes();
    assertThatThrownBy(() -> currentHistory(store, original, current))
        .isInstanceOf(IllegalStateException.class).hasMessageContaining("ONTOLOGY_JOB_UNCERTAIN_STARTED");
    assertThat(hashes()).isEqualTo(before);
  }

  private static Object currentHistory(PrivateModelJobResultStore store,
      PreparedOntologyUseRequest original, PreparedOntologyUseRequest current) throws Exception {
    try {
      var method = org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor.class.getDeclaredMethod(
          "inspectCurrentPreparationHistory", PrivateModelJobResultStore.class, AnalysisRunId.class,
          PreparedOntologyUseRequest.class, PreparedOntologyUseRequest.class);
      method.setAccessible(true);
      return method.invoke(null, store, RUN, original, current);
    } catch (InvocationTargetException wrapped) {
      if (wrapped.getCause() instanceof Exception cause) throw cause;
      throw new AssertionError(wrapped.getCause());
    }
  }

  private static Object accessor(Object record, String name) throws Exception {
    var accessor = record.getClass().getDeclaredMethod(name); accessor.setAccessible(true);
    return accessor.invoke(record);
  }

  private PrivateModelJobResultStore store() throws Exception {
    return new PrivateModelJobResultStore(root.toRealPath(), RUN, "ontology-entry-pair");
  }

  private static PreparedOntologyUseRequest prepared() { return prepared("c".repeat(64)); }

  private static PreparedOntologyUseRequest prepared(String scopeSha) { return prepared(scopeSha, null); }

  private static PreparedOntologyUseRequest prepared(String scopeSha, String serviceTier) {
    var reference = OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    ObjectNode identity = NODES.objectNode().put("providerBindingKey", "fixture-provider")
        .put("quotaScope", "fixture-quota").put("launcherSha256", "e".repeat(64))
        .putNull("serviceTier");
    identity.set("runtimeIdentity", metadata().get("expectedRuntimeIdentity"));
    if (serviceTier != null) identity.put("serviceTier", serviceTier);
    return new OntologyRequestFactory().prepareScopedRelationUse(reference.manifest(),
        reference.task().taskRef(), reference.fixture().corpus(), reference.fixture().materials(),
        reference.prerequisites(), OntologyUseTaskPlannerTest.profile(), identity,
        scopeSha, "d".repeat(64), OntologyUseKind.REFERENCE,
        "urn:sourceanalysis:ontology-reference-response-v2");
  }

  @SuppressWarnings("unchecked")
  private static Optional<OntologyUseJobOutcome> inspect(PrivateModelJobResultStore store,
      AnalysisRunId run, String phase, PreparedOntologyUseRequest prepared) throws Exception {
    final Method method;
    try {
      method = OntologyTaskExecutor.class.getMethod("inspectSavedUse",
          PrivateModelJobResultStore.class, AnalysisRunId.class, String.class,
          PreparedOntologyUseRequest.class);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("Read-only saved-result inspection is unavailable", missing);
    }
    try {
      return (Optional<OntologyUseJobOutcome>) method.invoke(null, store, run, phase, prepared);
    } catch (InvocationTargetException e) {
      if (e.getCause() instanceof Exception failure) throw failure;
      if (e.getCause() instanceof Error failure) throw failure;
      throw new AssertionError(e.getCause());
    }
  }

  private Map<String, String> hashes() throws Exception {
    Map<String, String> hashes = new TreeMap<>();
    try (var paths = Files.walk(root)) {
      for (Path p : paths.filter(Files::isRegularFile).toList())
        hashes.put(root.relativize(p).toString(), sha(Files.readAllBytes(p)));
    }
    return hashes;
  }

  private static String sha(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  private static ObjectNode metadata() {
    var runtime = NODES.objectNode().put("upstreamProvider", "fixture")
        .put("model", "fixture-model").put("reasoningEffort", "xhigh").put("sandbox", "fixture");
    var metadata = NODES.objectNode().put("providerBindingKey", "fixture-provider")
        .put("quotaScope", "fixture-quota").put("phase", "ontologyEntryPair")
        .put("requestStarted", true).put("requestEnded", true).put("rawCaptureStatus", "COMPLETE")
        .putNull("requestedServiceTier").putNull("serviceTier").put("reused", false);
    metadata.set("expectedRuntimeIdentity", runtime);
    metadata.set("returnedRuntimeIdentity", runtime.deepCopy());
    return metadata;
  }
}
