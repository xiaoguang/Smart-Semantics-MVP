package org.sourceanalysis.app.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Direct RED contracts for the persisted ontology raw-artifact publication seam. */
class PersistedOntologyRunExecutorRawArtifactsTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String CATALOG_RESOURCE = "/refinement-v1/refined-effective-catalog.json";
  private static final String PHASE = "ontology-refinement";
  private static final AnalysisRunId RUN =
      AnalysisRunId.parse("analysis-run:" + "a".repeat(64));
  private static final String SUCCESS_TASK = "ontology-use-successful-raw";
  private static final String FAILURE_TASK = "ontology-use-ended-local-failure";
  private static final String TRUNCATED_TASK = "ontology-use-ended-truncated-failure";

  @TempDir Path temporaryDirectory;

  @Test
  void appendsOnlyCompleteSuccessfulRawAndRetainsEndedLocalFailure() throws Exception {
    PrivateModelJobResultStore store = store();
    OntologyRefinementInput.EffectiveCatalog catalog = catalog();
    ObjectNode response = response(SUCCESS_TASK);
    String rawText = JSON.writeValueAsString(response);
    StructuredModelRawCapture successfulCapture =
        StructuredModelRawCapture.fromActual(
            ImmutableBytes.copyOf(rawText.getBytes(StandardCharsets.UTF_8)));
    OntologyRefinementInput.ReadingResult successful =
        reading(SUCCESS_TASK, true, true, true, response, null, successfulCapture);
    OntologyRefinementInput.ReadingResult failed =
        reading(
            FAILURE_TASK,
            true,
            true,
            false,
            null,
            "CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN",
            StructuredModelRawCapture.unavailable());
    persist(store, successful, successfulCapture);
    persist(store, failed, StructuredModelRawCapture.unavailable());

    assertReadingState(successful, SUCCESS_TASK, true, true, true, "COMPLETE");
    assertThat(successful.toJson().path("response").isObject()).isTrue();
    assertTerminalFailure(
        store,
        failed,
        FAILURE_TASK,
        "CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN",
        StructuredModelRawCapture.Status.NOT_AVAILABLE);

    OntologyRefinementInput.EffectiveCatalog result =
        appendActualRawArtifacts(catalog, store, List.of(successful, failed));
    ArrayNode rawArtifacts = (ArrayNode) result.toJson().path("rawArtifacts");
    assertThat(rawArtifacts).hasSize(2);
    assertThat(rawArtifacts.get(0)).isEqualTo(catalog.toJson().path("rawArtifacts").get(0));
    assertThat(rawArtifacts.get(1).path("taskRef").asText()).isEqualTo(SUCCESS_TASK);
    assertThat(rawArtifacts.get(1).path("diagnostic").asText())
        .isEqualTo("ACTUAL_MODEL_RESPONSE_CAPTURED");
    assertThat(rawArtifacts.get(1).path("rawBytes").asText()).isEqualTo(rawText);
    assertThat(rawArtifacts.findValuesAsText("taskRef")).doesNotContain(FAILURE_TASK);
  }

  @Test
  void endedTruncatedFailureRetainsEightMiBReceiptWithoutPublishingPrefix() throws Exception {
    PrivateModelJobResultStore store = store();
    byte[] actualResponse = new byte[(int) StructuredModelRawCapture.RETENTION_LIMIT_BYTES + 1];
    Arrays.fill(actualResponse, (byte) 'x');
    StructuredModelRawCapture truncated =
        StructuredModelRawCapture.fromActual(ImmutableBytes.copyOf(actualResponse));
    OntologyRefinementInput.ReadingResult failed =
        reading(
            TRUNCATED_TASK,
            true,
            true,
            false,
            null,
            "CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN",
            truncated);
    persist(store, failed, truncated);
    assertTerminalFailure(
        store,
        failed,
        TRUNCATED_TASK,
        "CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN",
        StructuredModelRawCapture.Status.CAPTURE_TRUNCATED);
    assertThat(store.readOntologyRaw(TRUNCATED_TASK).orElseThrow().capturedUtf8().size())
        .isEqualTo(StructuredModelRawCapture.RETENTION_LIMIT_BYTES);
    assertThat(store.readOntologyRaw(TRUNCATED_TASK).orElseThrow().actualBytes())
        .isGreaterThan(StructuredModelRawCapture.RETENTION_LIMIT_BYTES);

    OntologyRefinementInput.EffectiveCatalog result =
        appendActualRawArtifacts(catalog(), store, List.of(failed));
    assertThat(result.toJson().path("rawArtifacts"))
        .isEqualTo(catalog().toJson().path("rawArtifacts"));
    assertThat(result.toJson().path("rawArtifacts").findValuesAsText("taskRef"))
        .doesNotContain(TRUNCATED_TASK);
  }

  @Test
  void successfulResponseWithoutRequiredPrivateRawIsRejected() throws Exception {
    PrivateModelJobResultStore store = store();
    ObjectNode response = response("ontology-use-success-without-private-raw");
    String responseText = JSON.writeValueAsString(response);
    StructuredModelRawCapture claimedComplete =
        StructuredModelRawCapture.fromActual(
            ImmutableBytes.copyOf(responseText.getBytes(StandardCharsets.UTF_8)));
    OntologyRefinementInput.ReadingResult successful =
        reading(
            "ontology-use-success-without-private-raw",
            true,
            true,
            true,
            response,
            null,
            claimedComplete);
    store.writeOntologyOutcome(successful.toJson().path("taskKey").asText(), successful.toJson());

    assertThatThrownBy(() -> appendActualRawArtifacts(catalog(), store, List.of(successful)))
        .hasMessage("ONTOLOGY_REFINEMENT_RAW_CAPTURE_MISSING");
  }

  @Test
  void unresolvedStartedReadingWithNoncompleteRawIsRejected() throws Exception {
    PrivateModelJobResultStore store = store();
    String taskKey = "ontology-use-unresolved-started";
    StructuredModelRawCapture unavailable = StructuredModelRawCapture.unavailable();
    OntologyRefinementInput.ReadingResult unresolved =
        reading(
            taskKey,
            true,
            false,
            false,
            null,
            "ONTOLOGY_REFINEMENT_JOB_UNCERTAIN_STARTED",
            unavailable);
    store.writeOntologyStarted(taskKey, started(taskKey));
    persist(store, unresolved, unavailable);

    assertThatThrownBy(() -> appendActualRawArtifacts(catalog(), store, List.of(unresolved)))
        .hasMessage("ONTOLOGY_REFINEMENT_RAW_CAPTURE_INCOMPLETE");
  }

  @Test
  void noncompleteCaptureWithStructuredResponseIsRejected() throws Exception {
    PrivateModelJobResultStore store = store();
    byte[] actualResponse = new byte[(int) StructuredModelRawCapture.RETENTION_LIMIT_BYTES + 1];
    StructuredModelRawCapture truncated =
        StructuredModelRawCapture.fromActual(ImmutableBytes.copyOf(actualResponse));
    String taskKey = "ontology-use-structured-response-truncated";
    OntologyRefinementInput.ReadingResult result =
        reading(taskKey, true, true, true, response(taskKey), null, truncated);
    persist(store, result, truncated);
    assertReadingState(result, taskKey, true, true, true, "CAPTURE_TRUNCATED");

    assertThatThrownBy(() -> appendActualRawArtifacts(catalog(), store, List.of(result)))
        .hasMessage("ONTOLOGY_REFINEMENT_RAW_CAPTURE_INCOMPLETE");
  }

  @Test
  void completeRawForUnknownStartedResultIsRejected() throws Exception {
    PrivateModelJobResultStore store = store();
    String taskKey = "ontology-use-started-with-complete-raw";
    String rawText = JSON.writeValueAsString(response(taskKey));
    StructuredModelRawCapture complete =
        StructuredModelRawCapture.fromActual(
            ImmutableBytes.copyOf(rawText.getBytes(StandardCharsets.UTF_8)));
    OntologyRefinementInput.ReadingResult uncertain =
        reading(
            taskKey,
            true,
            false,
            false,
            null,
            "ONTOLOGY_REFINEMENT_JOB_UNCERTAIN_STARTED",
            complete);
    persist(store, uncertain, complete);
    assertReadingState(uncertain, taskKey, true, false, false, "COMPLETE");
    assertThat(uncertain.toJson().path("response").isNull()).isTrue();

    assertThatThrownBy(() -> appendActualRawArtifacts(catalog(), store, List.of(uncertain)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void endedLocalFailureWithoutPrivateOutcomeIsRejected() throws Exception {
    PrivateModelJobResultStore store = store();
    String taskKey = "ontology-use-ended-failure-without-outcome";
    StructuredModelRawCapture unavailable = StructuredModelRawCapture.unavailable();
    OntologyRefinementInput.ReadingResult failed =
        reading(
            taskKey,
            true,
            true,
            false,
            null,
            "CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN",
            unavailable);
    store.writeOntologyRaw(taskKey, unavailable);
    assertThat(store.readOntologyOutcome(taskKey)).isEmpty();
    assertThat(store.readOntologyRaw(taskKey)).contains(unavailable);

    assertThatThrownBy(() -> appendActualRawArtifacts(catalog(), store, List.of(failed)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void endedLocalFailureWithContradictoryPrivateOutcomeIsRejected() throws Exception {
    PrivateModelJobResultStore store = store();
    String taskKey = "ontology-use-ended-failure-with-contradictory-outcome";
    StructuredModelRawCapture unavailable = StructuredModelRawCapture.unavailable();
    OntologyRefinementInput.ReadingResult supplied =
        reading(
            taskKey,
            true,
            true,
            false,
            null,
            "CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN",
            unavailable);
    OntologyRefinementInput.ReadingResult contradictoryPrivateOutcome =
        reading(
            taskKey,
            true,
            false,
            false,
            null,
            "CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN",
            unavailable);
    persist(store, contradictoryPrivateOutcome, unavailable);

    assertThatThrownBy(() -> appendActualRawArtifacts(catalog(), store, List.of(supplied)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private PrivateModelJobResultStore store() {
    return new PrivateModelJobResultStore(temporaryDirectory, RUN, PHASE);
  }

  private static OntologyRefinementInput.EffectiveCatalog catalog() throws Exception {
    try (InputStream input =
        PersistedOntologyRunExecutorRawArtifactsTest.class.getResourceAsStream(CATALOG_RESOURCE)) {
      assertThat(input).as("synthetic effective catalog fixture").isNotNull();
      JsonNode value = JSON.readTree(input);
      assertThat(value).isInstanceOf(ObjectNode.class);
      return new OntologyRefinementInput.EffectiveCatalog((ObjectNode) value);
    }
  }

  private static void persist(
      PrivateModelJobResultStore store,
      OntologyRefinementInput.ReadingResult result,
      StructuredModelRawCapture capture) {
    String taskKey = result.toJson().path("taskKey").asText();
    store.writeOntologyOutcome(taskKey, result.toJson());
    store.writeOntologyRaw(taskKey, capture);
    assertPersistedOutcome(store, taskKey, result.toJson());
    assertThat(store.readOntologyRaw(taskKey)).contains(capture);
  }

  private static void assertPersistedOutcome(
      PrivateModelJobResultStore store, String taskKey, ObjectNode originalWire) {
    Optional<ObjectNode> savedOutcome = store.readOntologyOutcome(taskKey);
    CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    assertThat(savedOutcome).isPresent();
    assertThat(canonicalJson.encodeCanonical(savedOutcome.orElseThrow()).copyToByteArray())
        .isEqualTo(canonicalJson.encodeCanonical(originalWire).copyToByteArray());
  }

  private static void assertReadingState(
      OntologyRefinementInput.ReadingResult result,
      String taskKey,
      boolean started,
      boolean ended,
      boolean structureValid,
      String rawCaptureStatus) {
    ObjectNode wire = result.toJson();
    assertThat(wire.path("taskKey").asText()).isEqualTo(taskKey);
    assertThat(wire.path("metadata").path("requestStarted").asBoolean()).isEqualTo(started);
    assertThat(wire.path("metadata").path("requestEnded").asBoolean()).isEqualTo(ended);
    assertThat(wire.path("metadata").path("structureValid").asBoolean())
        .isEqualTo(structureValid);
    assertThat(wire.path("metadata").path("rawCaptureStatus").asText())
        .isEqualTo(rawCaptureStatus);
  }

  private static void assertTerminalFailure(
      PrivateModelJobResultStore store,
      OntologyRefinementInput.ReadingResult result,
      String taskKey,
      String diagnostic,
      StructuredModelRawCapture.Status rawStatus) {
    assertReadingState(result, taskKey, true, true, false, rawStatus.name());
    ObjectNode wire = result.toJson();
    assertThat(wire.path("response").isNull()).isTrue();
    assertThat(wire.path("diagnostics").findValuesAsText("code")).containsExactly(diagnostic);
    assertThat(wire.path("rawResponse").path("status").asText()).isEqualTo(rawStatus.name());
    assertPersistedOutcome(store, taskKey, wire);
    StructuredModelRawCapture raw = store.readOntologyRaw(taskKey).orElseThrow();
    assertThat(raw.status()).isEqualTo(rawStatus);
    assertThat(wire.path("metadata").path("rawCaptureStatus").asText())
        .isEqualTo(raw.status().name());
    if (rawStatus == StructuredModelRawCapture.Status.NOT_AVAILABLE) {
      assertThat(raw.capturedUtf8()).isNull();
    } else {
      assertThat(raw.capturedUtf8()).isNotNull();
      assertThat(raw.capturedUtf8().size())
          .isEqualTo(StructuredModelRawCapture.RETENTION_LIMIT_BYTES);
      assertThat(raw.actualBytes()).isGreaterThan(raw.retentionLimitBytes());
    }
  }

  private static OntologyRefinementInput.ReadingResult reading(
      String taskKey,
      boolean requestStarted,
      boolean requestEnded,
      boolean structureValid,
      ObjectNode response,
      String diagnostic,
      StructuredModelRawCapture capture)
      throws Exception {
    ObjectNode value = JSON.createObjectNode();
    value.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    value.put("taskKey", taskKey);
    value.put("kind", "BUILD");
    value.set("request", request(taskKey));
    if (capture == null) {
      value.putNull("rawResponse");
    } else {
      value.set("rawResponse", rawReceipt(capture));
    }
    if (response == null) {
      value.putNull("response");
    } else {
      value.set("response", response.deepCopy());
    }
    if (diagnostic == null) {
      value.putArray("diagnostics");
    } else {
      value.putArray("diagnostics").addObject().put("code", diagnostic);
    }
    ObjectNode metadata = value.putObject("metadata");
    metadata.put("inputFingerprint", "synthetic-fingerprint-" + taskKey);
    metadata.put("providerBindingKey", "synthetic-provider");
    metadata.put("quotaScope", "synthetic-quota");
    metadata.set("modelConfiguration", modelConfiguration());
    metadata.set("frozenTask", frozenTask(taskKey));
    metadata.set("sourceMap", sourceMap(taskKey));
    metadata.put("requestStarted", requestStarted);
    metadata.put("requestEnded", requestEnded);
    metadata.put("structureValid", structureValid);
    metadata.put(
        "rawCaptureStatus",
        capture == null
            ? StructuredModelRawCapture.Status.NOT_AVAILABLE.name()
            : capture.status().name());
    metadata.putNull("returnedRuntimeIdentity");
    return new OntologyRefinementInput.ReadingResult(value);
  }

  private static ObjectNode request(String taskKey) {
    return JSON.createObjectNode()
        .put("schemaVersion", "ontology-refinement-request-v1")
        .put("taskId", taskKey)
        .put("taskKind", "BUILD")
        .put("systemInstructions", "synthetic system instructions")
        .put("inputBase64", "e30=")
        .put("schemaBase64", "e30=")
        .put("maxOutputBytes", 1024)
        .put("presentedUtf8Bytes", 2);
  }

  private static ObjectNode rawReceipt(StructuredModelRawCapture capture) {
    return JSON.createObjectNode()
        .put("status", capture.status().name())
        .put("actualBytes", capture.actualBytes())
        .put("retentionLimitBytes", capture.retentionLimitBytes());
  }

  private static ObjectNode response(String taskKey) {
    return JSON.createObjectNode().put("taskKey", taskKey).put("result", "synthetic-valid");
  }

  private static ObjectNode modelConfiguration() {
    return JSON.createObjectNode()
        .put("model", "synthetic-model")
        .put("reasoningEffort", "xhigh")
        .put("serviceTier", "default")
        .put("fastMode", false);
  }

  private static ObjectNode frozenTask(String taskKey) {
    ObjectNode node = JSON.createObjectNode();
    node.put("taskKey", taskKey);
    node.put("kind", "BUILD");
    node.set("scopeTaskRefs", JSON.createArrayNode().add(taskKey));
    node.set("modelConfiguration", modelConfiguration());
    return node;
  }

  private static ObjectNode sourceMap(String taskKey) {
    return JSON.createObjectNode()
        .putObject("refinementTask")
        .put("taskKey", taskKey)
        .put("kind", "BUILD");
  }

  private static ObjectNode started(String taskKey) {
    ObjectNode node = JSON.createObjectNode();
    node.put("schemaVersion", "ontology-refinement-started-v1");
    node.put("taskKey", taskKey);
    node.put("kind", "BUILD");
    node.put("inputFingerprint", "synthetic-fingerprint-" + taskKey);
    node.put("providerBindingKey", "synthetic-provider");
    node.put("quotaScope", "synthetic-quota");
    node.set("modelConfiguration", modelConfiguration());
    node.put("maxAttempts", 1);
    return node;
  }

  private static OntologyRefinementInput.EffectiveCatalog appendActualRawArtifacts(
      OntologyRefinementInput.EffectiveCatalog catalog,
      PrivateModelJobResultStore store,
      List<OntologyRefinementInput.ReadingResult> results)
      throws Exception {
    Method method =
        PersistedOntologyRunExecutor.class.getDeclaredMethod(
            "appendActualRawArtifacts",
            OntologyRefinementInput.EffectiveCatalog.class,
            PrivateModelJobResultStore.class,
            List.class);
    try {
      method.setAccessible(true);
      return (OntologyRefinementInput.EffectiveCatalog)
          method.invoke(null, catalog, store, results);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) {
        throw exception;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw failure;
    }
  }
}
