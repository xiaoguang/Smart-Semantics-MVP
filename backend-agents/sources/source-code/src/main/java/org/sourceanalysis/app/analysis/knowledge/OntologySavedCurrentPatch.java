package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/**
 * Exact saved-capture authentication for the current-record PATCH protocol.
 *
 * <p>This seam proves only the issued recipe, actual capture, recorded start and protected local
 * projection. A caller must separately authenticate the original/current target, history and
 * acceptance. Reopening a candidate never prepares or reserves a subsequent physical start.
 */
final class OntologySavedCurrentPatch {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private OntologySavedCurrentPatch() {}

  static OntologyRefinementInput.PreparedRead prepare(
      OntologyRecordCorrectionPolicy.CurrentPolicy policy, VerifiedSourceTextSet sources) {
    var read = OntologyRefinementMaterial.prepareCurrentPatchV4(policy, sources);
    ObjectNode map = read.sourceMap();
    map.putObject("recordCorrection").put("stableIdentity", policy.originAnchor().stableIdentity())
        .put("round", policy.nextRecipe().round());
    return new OntologyRefinementInput.PreparedRead(read.request(), read.input(), read.schema(), map,
        read.presentedUtf8Bytes());
  }

  static Candidate reopen(OntologyRecordCorrectionPolicy.CurrentPolicy policy,
      VerifiedSourceTextSet sources, AnalysisRunId runId, PrivateModelJobResultStore store) {
    Objects.requireNonNull(policy); Objects.requireNonNull(sources);
    Objects.requireNonNull(runId); Objects.requireNonNull(store);
    require(store.isBoundTo(runId, "ontology-refinement"), "JOURNAL_RUN_MISMATCH");
    var prepared = prepare(policy, sources);
    ObjectNode task = policy.nextRecipe().taskTemplate();
    String key = prepared.request().taskId();
    ObjectNode started = store.readOntologyStarted(key).orElseThrow(() -> invalid("START_MISSING"));
    ObjectNode outcome = store.readOntologyOutcome(key).orElseThrow(() -> invalid("OUTCOME_MISSING"));
    var raw = store.readOntologyRaw(key).orElseThrow(() -> invalid("RAW_MISSING"));
    ObjectNode metadata = object(outcome.path("metadata"), "METADATA_MISSING");
    String fingerprint = OntologyBusinessRefiner.fingerprint(prepared.request(), task);
    require("ontology-refinement-started-v1".equals(started.path("schemaVersion").asText())
        && OntologyRefinementInput.ReadingResult.VERSION.equals(outcome.path("schemaVersion").asText())
        && key.equals(started.path("taskKey").asText()) && key.equals(outcome.path("taskKey").asText())
        && "PATCH".equals(started.path("kind").asText()) && "PATCH".equals(outcome.path("kind").asText())
        && started.path("maxAttempts").isInt() && started.path("maxAttempts").intValue() == 1,
        "SAVED_IDENTITY_MISMATCH");
    require(same(requestReceipt(prepared), outcome.path("request"))
        && fingerprint.equals(started.path("inputFingerprint").asText())
        && fingerprint.equals(metadata.path("inputFingerprint").asText())
        && same(task, metadata.path("frozenTask"))
        && same(prepared.sourceMap(), metadata.path("sourceMap"))
        && same(task.path("modelConfiguration"), started.path("modelConfiguration"))
        && same(task.path("modelConfiguration"), metadata.path("modelConfiguration")),
        "REQUEST_OR_SOURCE_MAP_MISMATCH");
    require(text(started, "providerBindingKey").equals(text(metadata, "providerBindingKey"))
        && text(started, "quotaScope").equals(text(metadata, "quotaScope"))
        && trueBoolean(metadata, "requestStarted") && trueBoolean(metadata, "requestEnded")
        && trueBoolean(metadata, "structureValid"), "EXECUTION_NOT_VALID_COMPLETE");
    int round = policy.nextRecipe().round();
    var origin = store.ontologyRefinementRecordAttemptOrigin(policy.originAnchor().stableIdentity(), round, 3)
        .orElseThrow(() -> invalid("LEDGER_ORIGIN_MISSING"));
    require(runId.value().equals(origin.path("runId").asText())
        && key.equals(origin.path("taskKey").asText())
        && round == origin.path("round").asInt(-1)
        && fingerprint.equals(origin.path("inputFingerprint").asText()), "LEDGER_ORIGIN_MISMATCH");
    require(raw.status() == StructuredModelRawCapture.Status.COMPLETE && raw.capturedUtf8() != null
        && "COMPLETE".equals(metadata.path("rawCaptureStatus").asText())
        && "COMPLETE".equals(outcome.path("rawResponse").path("status").asText())
        && raw.actualBytes() == outcome.path("rawResponse").path("actualBytes").asLong(-1)
        && raw.retentionLimitBytes() == outcome.path("rawResponse").path("retentionLimitBytes").asLong(-1),
        "RAW_CAPTURE_INCOMPLETE_OR_DRIFTED");
    JsonNode response = JSON.parseStrictJson(raw.capturedUtf8());
    require(response instanceof ObjectNode && same(response, outcome.path("response")), "RAW_RESPONSE_MISMATCH");
    var projection = OntologyCurrentRecordPatch.project(policy, (ObjectNode) response, sources);
    return new Candidate(runId, key, fingerprint, hash(started), hash(outcome), hash(raw.capturedUtf8().copyToByteArray()),
        hash(policy.toJson()), prepared, OntologyRefinementInput.ReadingResult.reopen(outcome), projection);
  }

  static ObjectNode requestReceipt(OntologyRefinementInput.PreparedRead prepared) {
    var request = prepared.request();
    ObjectNode wire = JsonNodeFactory.instance.objectNode().put("schemaVersion", "ontology-refinement-request-v1")
        .put("taskId", request.taskId()).put("taskKind", request.taskKind())
        .put("systemInstructions", request.systemInstructions());
    wire.put("inputBase64", Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()));
    wire.put("schemaBase64", Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()));
    wire.put("maxOutputBytes", request.maxOutputBytes()).put("presentedUtf8Bytes", request.presentedUtf8Bytes());
    return wire;
  }

  static final class Candidate {
    private final AnalysisRunId runId;
    private final String taskKey, inputFingerprint, startedSha256, outcomeSha256, rawSha256, policySha256;
    private final OntologyRefinementInput.PreparedRead prepared;
    private final OntologyRefinementInput.ReadingResult reading;
    private final OntologyCurrentRecordPatch.Result projection;
    private Candidate(AnalysisRunId runId, String taskKey, String inputFingerprint, String startedSha256,
        String outcomeSha256, String rawSha256, String policySha256, OntologyRefinementInput.PreparedRead prepared,
        OntologyRefinementInput.ReadingResult reading, OntologyCurrentRecordPatch.Result projection) {
      this.runId = runId; this.taskKey = taskKey; this.inputFingerprint = inputFingerprint;
      this.startedSha256 = startedSha256; this.outcomeSha256 = outcomeSha256; this.rawSha256 = rawSha256;
      this.policySha256 = policySha256; this.prepared = prepared; this.reading = reading; this.projection = projection;
    }
    AnalysisRunId runId() { return runId; }
    String taskKey() { return taskKey; }
    String inputFingerprint() { return inputFingerprint; }
    String startedSha256() { return startedSha256; }
    String outcomeSha256() { return outcomeSha256; }
    String rawSha256() { return rawSha256; }
    String afterSha256() { return hash(projection.after()); }
    String policySha256() { return policySha256; }
    ObjectNode after() { return projection.after(); }
    ArrayNode sourceReceipts() { return projection.sourceReceipts(); }
    List<String> changedFields() { return projection.changedFields(); }
    OntologyRefinementInput.PreparedRead prepared() { return prepared; }
    OntologyRefinementInput.ReadingResult reading() { return reading; }
    void requirePolicy(OntologyRecordCorrectionPolicy.CurrentPolicy policy) {
      require(policySha256.equals(hash(policy.toJson())), "CANDIDATE_POLICY_MISMATCH");
    }
  }

  private static ObjectNode object(JsonNode value, String code) {
    if (!(value instanceof ObjectNode object)) throw invalid(code);
    return object;
  }
  private static String text(ObjectNode value, String name) {
    JsonNode node = value.path(name);
    require(node.isTextual() && !node.textValue().isBlank(), "EXECUTION_IDENTITY_MISSING");
    return node.textValue();
  }
  private static boolean trueBoolean(ObjectNode value, String field) {
    return value.path(field).isBoolean() && value.path(field).booleanValue();
  }
  private static boolean same(JsonNode left, JsonNode right) {
    return JSON.encodeCanonical(left).equals(JSON.encodeCanonical(right));
  }
  private static String hash(JsonNode value) { return hash(JSON.encodeCanonical(value).copyToByteArray()); }
  private static String hash(byte[] bytes) {
    try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
    catch (NoSuchAlgorithmException unavailable) { throw new AssertionError(unavailable); }
  }
  private static void require(boolean condition, String code) { if (!condition) throw invalid(code); }
  private static IllegalArgumentException invalid(String code) {
    return new IllegalArgumentException("CURRENT_PATCH_" + code);
  }
}
