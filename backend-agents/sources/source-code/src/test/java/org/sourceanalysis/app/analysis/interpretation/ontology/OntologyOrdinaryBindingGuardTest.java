package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;

class OntologyOrdinaryBindingGuardTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec C = new CanonicalJsonCodec();
  private static final AnalysisRunId RUN = AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
  @TempDir Path root;

  @Test void supportedEmptyBindingHasNoStartAndCreatesNoLedgerOrJob() throws Exception {
    var prepared = prepared(true);
    var before = hashes();
    var result = guard(prepared).orElseThrow();
    assertThat(result.status()).isEqualTo(OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY);
    assertThat(result.completeMetadata().path("requestStarted").asBoolean()).isFalse();
    assertThat(result.response()).isEmpty();
    assertThat(hashes()).isEqualTo(before);
  }

  @Test void nonemptyBindingSiblingRemainsEligible() throws Exception {
    var prepared = prepared(false);
    assertThat(prepared.packet().input().path("availableBindings").isEmpty()).isFalse();
    assertThat(guard(prepared)).isEmpty();
    assertThat(hashes()).isEmpty();
  }

  @Test void savedEmptyBindingAnswerHasPriorityAndAllBytesRemain() throws Exception {
    var prepared = prepared(true);
    var raw = OntologyScopedBindingValidationTest.businessV2Response(prepared);
    var bytes = C.encodeCanonical(raw);
    var report = new OntologyResultValidator().validate(prepared, bytes);
    assertThat(report.structureValid()).as(report.toJson().toString()).isTrue();
    var saved = new OntologyUseJobOutcome(prepared.packet().task().taskRef(),
        OntologyUseKind.BUSINESS_BINDING, OntologyUseJobOutcome.Status.SUCCEEDED,
        report.structureValid(), report.contractComplete(), report.response().orElseThrow(),
        report.toJson(), OntologyUseJobOutcome.preparedSnapshot(prepared), prepared.fingerprint(), metadata());
    var store = new PrivateModelJobResultStore(root.toRealPath(), RUN, "ontology-entry-pair");
    String key = sha(prepared.packet().task().taskRef().getBytes(StandardCharsets.UTF_8));
    store.writeOntologyOutcome(key, saved.toJson());
    store.writeOntologyRaw(key, StructuredModelRawCapture.fromActual(bytes));
    var before = hashes();
    assertThat(C.encodeCanonical(guard(prepared).orElseThrow().toJson()))
        .isEqualTo(C.encodeCanonical(saved.toJson()));
    assertThat(hashes()).isEqualTo(before);
  }

  @Test void unknownStartedDoesNotBecomeANewBlockedOutcome() throws Exception {
    var prepared = prepared(true);
    var store = new PrivateModelJobResultStore(root.toRealPath(), RUN, "ontology-entry-pair");
    store.writeOntologyStarted(sha(prepared.packet().task().taskRef().getBytes(StandardCharsets.UTF_8)), N.objectNode());
    var before = hashes();
    assertThatThrownBy(() -> guard(prepared)).isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("ONTOLOGY_JOB_UNCERTAIN_STARTED");
    assertThat(hashes()).isEqualTo(before);
  }

  @Test void ordinaryEmptyUsesTheAuthenticatedNonDispatchReceipt() throws Exception {
    var prepared = prepared(true);
    assertThat(C.encodeCanonical(guard(prepared).orElseThrow().toJson()))
        .isEqualTo(C.encodeCanonical(OntologyUseJobOutcome.blockedNoValidatedBindings(prepared).toJson()));
    assertThat(hashes()).isEmpty();
    assertThat(root.resolve("ontology-reading-budgets-v2")).doesNotExist();
  }

  private static ObjectNode metadata() {
    var runtime = N.objectNode().put("upstreamProvider", "fixture").put("model", "fixture-model")
        .put("reasoningEffort", "xhigh").put("sandbox", "fixture");
    var metadata = N.objectNode().put("providerBindingKey", "fixture-provider").put("quotaScope", "fixture-quota")
        .put("phase", "ontologyEntryPair").put("requestStarted", true).put("requestEnded", true)
        .put("rawCaptureStatus", "COMPLETE").putNull("requestedServiceTier").putNull("serviceTier").put("reused", false);
    metadata.set("expectedRuntimeIdentity", runtime); metadata.set("returnedRuntimeIdentity", runtime.deepCopy());
    return metadata;
  }

  private static PreparedOntologyUseRequest prepared(boolean empty) {
    var identity = N.objectNode().put("providerBindingKey", "fixture-provider").put("quotaScope", "fixture-quota")
        .put("launcherSha256", "e".repeat(64)).putNull("serviceTier");
    identity.set("runtimeIdentity", metadata().get("expectedRuntimeIdentity"));
    return OntologyScopedBindingRequestTest.bindingForDispatchGuard(empty, identity);
  }

  private Optional<OntologyUseJobOutcome> guard(PreparedOntologyUseRequest prepared) throws Exception {
    try {
      var m = PersistedOntologyRunExecutor.class.getDeclaredMethod("emptyBindingOutcome",
          Path.class, AnalysisRunId.class, PreparedOntologyUseRequest.class); m.setAccessible(true);
      return (Optional<OntologyUseJobOutcome>) m.invoke(null, root.toRealPath(), RUN, prepared);
    } catch (NoSuchMethodException absent) { throw new AssertionError("Empty binding dispatch guard is unavailable", absent); }
    catch (InvocationTargetException e) {
      if (e.getCause() instanceof Exception cause) throw cause;
      throw new AssertionError(e.getCause());
    }
  }
  private Map<String,String> hashes() throws Exception {
    Map<String,String> values = new TreeMap<>();
    try (var paths = Files.walk(root)) {
      for (Path file : paths.filter(Files::isRegularFile).toList())
        values.put(root.relativize(file).toString(), sha(Files.readAllBytes(file)));
    } return values;
  }
  private static String sha(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }
}
