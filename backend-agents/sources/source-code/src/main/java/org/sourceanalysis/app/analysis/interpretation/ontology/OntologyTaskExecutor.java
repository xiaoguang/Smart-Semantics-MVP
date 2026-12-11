package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Executes prepared SINGLE_ENTRY or ENTRY_PAIR ontology requests exactly once. */
public final class OntologyTaskExecutor {
  private static final Set<String> LOCAL_FAILURES =
      Set.of("RESPONSE_BUDGET_EXCEEDED", "INVALID_JSON", "RESPONSE_CONTRACT_INVALID");
  private static final Set<String> READING_ADMISSION_FAILURES =
      Set.of(
          "ONTOLOGY_READING_BUDGET_EXHAUSTED",
          "ONTOLOGY_READING_CONCURRENCY_EXHAUSTED",
          "ONTOLOGY_READING_REQUEST_ALREADY_RESERVED",
          "ONTOLOGY_READING_LOGICAL_TASK_IN_FLIGHT");
  private final ModelJobExecutionConfiguration configuration;
  private final boolean savedOutcomesOnly;
  private final CanonicalJsonCodec canonical = new CanonicalJsonCodec();

  public OntologyTaskExecutor(ModelJobExecutionConfiguration configuration) {
    this(configuration, false);
  }

  /** Restricts use-first execution to validated terminal outcomes already saved by this run. */
  public OntologyTaskExecutor(ModelJobExecutionConfiguration configuration, boolean savedOutcomesOnly) {
    this.configuration = Objects.requireNonNull(configuration, "model job execution configuration");
    this.savedOutcomesOnly = savedOutcomesOnly;
  }

  /**
   * Authenticates an existing terminal use outcome without creating an execution configuration.
   * The caller must already authenticate the preparation's source and frozen scope. No absent
   * outcome is dispatched, reserved, reused across runs, or written by this inspection.
   */
  public static java.util.Optional<OntologyUseJobOutcome> inspectSavedUse(
      PrivateModelJobResultStore store, AnalysisRunId expectedRun, String phase,
      PreparedOntologyUseRequest prepared) {
    Objects.requireNonNull(store, "saved outcome store");
    Objects.requireNonNull(prepared, "prepared request");
    requireUsePhase(phase, List.of(prepared));
    if (!store.isBoundTo(expectedRun, storagePhase(phase))) {
      throw new IllegalArgumentException("ONTOLOGY_SAVED_OUTCOME_SCOPE_INVALID");
    }
    return java.util.Optional.ofNullable(existingUse(
        store, sha(prepared.packet().task().taskRef()), prepared));
  }

  public OntologyRoundResultSet execute(List<PreparedOntologyRequest> prepared, String phase) {
    if (savedOutcomesOnly) throw new IllegalStateException("SAVED_OUTCOME_USE_ONLY");
    String expectedKind = expectedKind(phase);
    OntologyProfile profile =
        Objects.requireNonNull(configuration.ontologyProfile(), "ontology profile");
    List<PreparedOntologyRequest> values = List.copyOf(prepared);
    Set<String> refs = new HashSet<>();
    for (PreparedOntologyRequest value : values) {
      if (!refs.add(value.packet().taskRef())
          || !expectedKind.equals(value.packet().taskKind())
          || !expectedKind.equals(value.request().taskKind())
          || !value.packet().taskRef().equals(value.request().taskId())) {
        throw new IllegalArgumentException("prepared ontology request is not valid for phase");
      }
    }
    String storagePhase = storagePhase(phase);
    PrivateModelJobResultStore target =
        new PrivateModelJobResultStore(
            configuration.journalDirectory(), configuration.runId(), storagePhase);
    Map<String, OntologyJobOutcome> completed = new HashMap<>();
    List<BoundedModelJobExecutor.ModelJob<OntologyJobOutcome>> jobs = new ArrayList<>();
    for (int ordinal = 0; ordinal < values.size(); ordinal++) {
      PreparedOntologyRequest value = values.get(ordinal);
      ModelJobProviderBinding binding =
          configuration.binding(phase, ordinal).forJobOrdinal(ordinal);
      String fingerprint = fingerprint(value, profile, binding);
      String key = sha(value.packet().taskRef());
      OntologyJobOutcome same = existing(target, key, value.packet().taskRef(), fingerprint);
      if (same != null) {
        completed.put(same.taskRef(), same);
        continue;
      }
      if (value.visibleRequestUtf8Bytes() > profile.maxModelInputBytes()
          || value.request().maxOutputBytes() > profile.maxModelOutputBytes()) {
        OntologyJobOutcome outcome =
            local(
                value,
                fingerprint,
                binding,
                OntologyJobOutcome.Status.CAPACITY_BLOCKED,
                false,
                "ONTOLOGY_REQUEST_CAPACITY_EXCEEDED",
                null,
                false,
                false);
        target.writeOntologyOutcome(key, outcome.toJson());
        completed.put(outcome.taskRef(), outcome);
        continue;
      }
      OntologyJobOutcome reused = reuse(storagePhase, key, value.packet().taskRef(), fingerprint);
      if (reused != null) {
        target.writeOntologyOutcome(key, reused.toJson());
        completed.put(reused.taskRef(), reused);
        continue;
      }
      jobs.add(
          new BoundedModelJobExecutor.ModelJob<>(
              key, fingerprint, binding, () -> call(target, key, value, fingerprint, binding)));
    }
    Map<String, Integer> caps = new HashMap<>();
    configuration.providers().forEach((key, binding) -> caps.put(key, binding.maxConcurrentJobs()));
    if (!jobs.isEmpty()) {
      new BoundedModelJobExecutor(configuration.maxConcurrentJobs(), caps)
          .execute(jobs, item -> completed.put(item.result().taskRef(), item.result()));
    }
    List<OntologyJobOutcome> ordered = new ArrayList<>();
    for (PreparedOntologyRequest value : values)
      ordered.add(completed.get(value.packet().taskRef()));
    return new OntologyRoundResultSet(ordered);
  }

  /**
   * Executes prepared ontology tasks. This is deliberately separate from the legacy
   * {@link #execute(List, String)} path: its response, journal outcome, and reuse checks use the
   * independent use-first contracts.
   */
  public OntologyUseRoundResultSet executeUses(
      List<PreparedOntologyUseRequest> prepared, String phase) {
    return executeUsesInternal(prepared, phase, null, null);
  }

  /** Executes use-first tasks against a caller-verified shared reading budget. */
  public OntologyUseRoundResultSet executeUses(
      List<PreparedOntologyUseRequest> prepared,
      String phase,
      PrivateModelJobResultStore.ReadingBudgetBinding readingBudget) {
    return executeUsesInternal(prepared, phase, Objects.requireNonNull(readingBudget, "reading budget"), null);
  }

  public OntologyUseRoundResultSet executeUses(
      List<PreparedOntologyUseRequest> prepared, String phase,
      PrivateModelJobResultStore.ReadingBudgetBinding readingBudget,
      org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget correctionTarget) {
    return executeUsesInternal(prepared, phase, Objects.requireNonNull(readingBudget, "reading budget"),
        Objects.requireNonNull(correctionTarget, "native correction target"));
  }

  private OntologyUseRoundResultSet executeUsesInternal(
      List<PreparedOntologyUseRequest> prepared,
      String phase,
      PrivateModelJobResultStore.ReadingBudgetBinding readingBudget,
      org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget correctionTarget) {
    List<PreparedOntologyUseRequest> values = List.copyOf(prepared);
    if (correctionTarget != null && (values.size() != 1
        || !correctionTarget.taskRef().equals(values.get(0).packet().task().taskRef())
        || values.get(0).packet().task().kind() != OntologyUseKind.REFERENCE
        || !correctionTarget.sourceBasisSha256().equals(readingBudget.sourceBasisSha256())))
      throw new IllegalArgumentException("NATIVE_CORRECTION_TARGET_INVALID");
    requireUsePhase(phase, values);
    OntologyProfile profile =
        Objects.requireNonNull(configuration.ontologyProfile(), "ontology profile");
    List<ModelJobProviderBinding> bindings = new ArrayList<>();
    for (int ordinal = 0; ordinal < values.size(); ordinal++) {
      ModelJobProviderBinding binding = configuration.binding(phase, ordinal).forJobOrdinal(ordinal);
      verifyExecutionBinding(values.get(ordinal), binding);
      bindings.add(binding);
    }

    String storagePhase = storagePhase(phase);
    PrivateModelJobResultStore target =
        new PrivateModelJobResultStore(
            configuration.journalDirectory(), configuration.runId(), storagePhase);
    Map<String, OntologyUseJobOutcome> completed = new HashMap<>();
    List<BoundedModelJobExecutor.ModelJob<OntologyUseJobOutcome>> jobs = new ArrayList<>();
    for (int ordinal = 0; ordinal < values.size(); ordinal++) {
      PreparedOntologyUseRequest value = values.get(ordinal);
      ModelJobProviderBinding binding = bindings.get(ordinal);
      String key = sha(value.packet().task().taskRef());
      OntologyUseJobOutcome same = existingUse(target, key, value);
      if (same != null) {
        completed.put(same.taskRef(), same);
        continue;
      }
      if (savedOutcomesOnly) throw new IllegalStateException("SAVED_OUTCOME_REQUIRED");
      if (exceedsCapacity(value, profile)) {
        OntologyUseJobOutcome outcome =
            localUse(
                value,
                binding,
                phase,
                OntologyUseJobOutcome.Status.CAPACITY_BLOCKED,
                "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED",
                false,
                false,
                null);
        target.writeOntologyOutcome(key, outcome.toJson());
        completed.put(outcome.taskRef(), outcome);
        continue;
      }
      OntologyUseJobOutcome reused = correctionTarget == null
          ? reuseUse(target, storagePhase, key, value, binding) : null;
      if (reused != null) {
        target.writeOntologyOutcome(key, reused.toJson());
        completed.put(reused.taskRef(), reused);
        continue;
      }
      jobs.add(
          new BoundedModelJobExecutor.ModelJob<>(
              key,
              value.fingerprint(),
              binding,
              () -> readingBudget == null
                  ? callUse(target, key, value, phase, binding)
                  : callUseBudgeted(target, key, value, phase, binding, readingBudget, correctionTarget)));
    }
    Map<String, Integer> caps = new HashMap<>();
    configuration.providers().forEach((key, binding) -> caps.put(key, binding.maxConcurrentJobs()));
    if (!jobs.isEmpty()) {
      if (readingBudget != null) {
        if (configuration.maxConcurrentJobs() > readingBudget.maxConcurrency()) {
          throw new IllegalArgumentException("ontology reading effective pool exceeds budget ceiling");
        }
        target.ontologyReadingBudget(readingBudget);
      }
      new BoundedModelJobExecutor(configuration.maxConcurrentJobs(), caps)
          .execute(jobs, item -> completed.put(item.result().taskRef(), item.result()));
    }
    List<OntologyUseJobOutcome> ordered = new ArrayList<>();
    for (PreparedOntologyUseRequest value : values) {
      OntologyUseJobOutcome outcome = completed.get(value.packet().task().taskRef());
      if (outcome == null) {
        throw new IllegalStateException("ontology use execution did not return its prepared task");
      }
      ordered.add(outcome);
    }
    return new OntologyUseRoundResultSet(ordered);
  }

  private OntologyUseJobOutcome callUseBudgeted(
      PrivateModelJobResultStore store,
      String key,
      PreparedOntologyUseRequest prepared,
      String phase,
      ModelJobProviderBinding binding,
      PrivateModelJobResultStore.ReadingBudgetBinding readingBudget,
      org.sourceanalysis.app.adapter.cli.VerifiedNativeRecordCorrectionTarget correctionTarget) {
    ObjectNode identity = JsonNodeFactory.instance.objectNode();
    identity.put("runId", configuration.runId().value());
    identity.put("phase", phase);
    identity.put("taskRef", prepared.packet().task().taskRef());
    identity.put("fingerprint", prepared.fingerprint());
    String requestKey = sha(canonical.encodeCanonical(identity).copyToByteArray());
    ObjectNode logicalIdentity = JsonNodeFactory.instance.objectNode();
    logicalIdentity.put("domain", "ontology-reading-use-logical-task-v1");
    logicalIdentity.put("phase", phase);
    logicalIdentity.put("taskRef", prepared.packet().task().taskRef());
    String logicalRequestKey = sha(canonical.encodeCanonical(logicalIdentity).copyToByteArray());
    try {
      if (correctionTarget == null) {
        store.reserveOntologyReadingStart(readingBudget, requestKey, logicalRequestKey);
      } else {
        store.bindOntologyNativeRecordCorrectionAnchor(readingBudget, correctionTarget.sourceBasisSha256(),
            correctionTarget.taskRef(), correctionTarget.category(), correctionTarget.path(),
            correctionTarget.originalReceiptSha256(), correctionTarget.stableIdentity());
        int round = 1;
        for (var historical : correctionTarget.history())
          store.seedOntologyNativeHistoricalRecordAttempt(correctionTarget.stableIdentity(), round++,
              historical.priorRunId().value(), historical.taskKey(), historical.inputFingerprint());
        store.reserveNextOntologyReadingRecordStart(readingBudget, correctionTarget.stableIdentity(), requestKey,
            key, prepared.fingerprint());
      }
    } catch (IllegalStateException admissionFailure) {
      String code = admissionFailure.getMessage();
      if (code == null || !READING_ADMISSION_FAILURES.contains(code)) {
        throw admissionFailure;
      }
      OntologyUseJobOutcome outcome = localUse(
          prepared, binding, phase, OntologyUseJobOutcome.Status.CAPACITY_BLOCKED,
          code, false, false, null);
      store.writeOntologyOutcome(key, outcome.toJson());
      return outcome;
    }
    store.writeOntologyStarted(key, startedUse(prepared, binding));
    AtomicReference<StructuredModelRawCapture> captured = new AtomicReference<>();
    StructuredModelResponse reply;
    try {
      reply = binding.provider().generate(prepared.request(), raw -> {
        captured.set(raw);
        if (raw.status() != StructuredModelRawCapture.Status.NOT_AVAILABLE) {
          store.writeOntologyRaw(key, raw);
        }
      });
    } catch (StructuredModelProviderFailure failure) {
      if (failure.requestStarted()) store.observeOntologyReadingStart(readingBudget, requestKey);
      StructuredModelRawCapture raw = captured.get();
      if ((raw == null || raw.status() == StructuredModelRawCapture.Status.NOT_AVAILABLE)
          && failure.rawResponse().isPresent()) {
        raw = StructuredModelRawCapture.fromActual(failure.rawResponse().orElseThrow());
        store.writeOntologyRaw(key, raw);
      }
      OntologyUseJobOutcome.Status status = failureStatus(failure);
      OntologyUseJobOutcome outcome;
      if (status == OntologyUseJobOutcome.Status.INVALID_CONTRACT
          && raw != null && raw.status() == StructuredModelRawCapture.Status.COMPLETE) {
        try {
          outcome = fromUseReport(prepared, binding, phase,
              new OntologyResultValidator().validate(prepared, raw.capturedUtf8()),
              failure.requestStarted(), failure.requestEnded(), raw, null);
        } catch (IllegalArgumentException invalid) {
          outcome = invalidUse(prepared, binding, phase, invalid, raw,
              failure.requestStarted(), failure.requestEnded());
        }
      } else {
        outcome = localUse(prepared, binding, phase, status, failure.reasonCode(),
            failure.requestStarted(), failure.requestEnded(), raw);
      }
      store.writeOntologyOutcome(key, outcome.toJson());
      if (failure.requestEnded()) store.finishOntologyReadingStart(readingBudget, requestKey, true);
      if (shared(failure)) throw failure;
      return outcome;
    }

    store.observeOntologyReadingStart(readingBudget, requestKey);
    if (!binding.expectedRuntimeIdentity().equals(reply.runtimeIdentity())) {
      OntologyUseJobOutcome outcome = localUse(prepared, binding, phase,
          OntologyUseJobOutcome.Status.PROVIDER_FAILED, "RUNTIME_IDENTITY_MISMATCH",
          true, true, captured.get());
      store.writeOntologyOutcome(key, outcome.toJson());
      store.finishOntologyReadingStart(readingBudget, requestKey, true);
      throw new IllegalStateException("ONTOLOGY_RUNTIME_IDENTITY_MISMATCH");
    }
    OntologyUseJobOutcome outcome;
    try {
      StructuredModelRawCapture raw = requireCompleteCapture(captured.get());
      ImmutableBytes capturedBytes = raw.capturedUtf8();
      ImmutableBytes capturedCanonical = canonical.canonicalizeStrictJson(capturedBytes);
      ImmutableBytes replyCanonical = canonical.canonicalizeStrictJson(reply.responseJson());
      if (!capturedCanonical.equals(replyCanonical)) {
        throw new IllegalArgumentException("ONTOLOGY_RAW_CAPTURE_MISMATCH");
      }
      OntologyUseValidationReport report =
          new OntologyResultValidator().validate(prepared, capturedBytes);
      outcome = fromUseReport(prepared, binding, phase, report, true, true, raw,
          reply.runtimeIdentity());
    } catch (IllegalArgumentException invalid) {
      outcome = invalidUse(prepared, binding, phase, invalid, captured.get(), true, true);
    }
    store.writeOntologyOutcome(key, outcome.toJson());
    store.finishOntologyReadingStart(readingBudget, requestKey, true);
    return outcome;
  }

  private OntologyUseJobOutcome invalidUse(
      PreparedOntologyUseRequest prepared, ModelJobProviderBinding binding, String phase,
      IllegalArgumentException invalid, StructuredModelRawCapture raw, boolean started,
      boolean ended) {
    return localUse(prepared, binding, phase, OntologyUseJobOutcome.Status.INVALID_CONTRACT,
        invalid.getMessage() == null ? "ONTOLOGY_RAW_CAPTURE_INVALID" : invalid.getMessage(),
        started, ended, raw);
  }

  private OntologyUseJobOutcome callUse(
      PrivateModelJobResultStore store,
      String key,
      PreparedOntologyUseRequest prepared,
      String phase,
      ModelJobProviderBinding binding) {
    store.writeOntologyStarted(key, startedUse(prepared, binding));
    AtomicReference<StructuredModelRawCapture> captured = new AtomicReference<>();
    try {
      StructuredModelResponse reply =
          binding
              .provider()
              .generate(
                  prepared.request(),
                  raw -> {
                    captured.set(raw);
                    if (raw.status() != StructuredModelRawCapture.Status.NOT_AVAILABLE) {
                      store.writeOntologyRaw(key, raw);
                    }
                  });
      if (!binding.expectedRuntimeIdentity().equals(reply.runtimeIdentity())) {
        OntologyUseJobOutcome outcome =
            localUse(
                prepared,
                binding,
                phase,
                OntologyUseJobOutcome.Status.PROVIDER_FAILED,
                "RUNTIME_IDENTITY_MISMATCH",
                true,
                true,
                captured.get());
        store.writeOntologyOutcome(key, outcome.toJson());
        throw new IllegalStateException("ONTOLOGY_RUNTIME_IDENTITY_MISMATCH");
      }
      StructuredModelRawCapture raw = requireCompleteCapture(captured.get());
      ImmutableBytes capturedBytes = raw.capturedUtf8();
      ImmutableBytes capturedCanonical = canonical.canonicalizeStrictJson(capturedBytes);
      ImmutableBytes replyCanonical = canonical.canonicalizeStrictJson(reply.responseJson());
      if (!capturedCanonical.equals(replyCanonical)) {
        throw new IllegalArgumentException("ONTOLOGY_RAW_CAPTURE_MISMATCH");
      }
      OntologyUseValidationReport report =
          new OntologyResultValidator().validate(prepared, capturedBytes);
      OntologyUseJobOutcome outcome =
          fromUseReport(prepared, binding, phase, report, true, true, raw, reply.runtimeIdentity());
      store.writeOntologyOutcome(key, outcome.toJson());
      return outcome;
    } catch (StructuredModelProviderFailure failure) {
      StructuredModelRawCapture raw = captured.get();
      if ((raw == null || raw.status() == StructuredModelRawCapture.Status.NOT_AVAILABLE)
          && failure.rawResponse().isPresent()) {
        raw = StructuredModelRawCapture.fromActual(failure.rawResponse().orElseThrow());
        store.writeOntologyRaw(key, raw);
      }
      OntologyUseJobOutcome.Status status = failureStatus(failure);
      OntologyUseJobOutcome outcome =
          status == OntologyUseJobOutcome.Status.INVALID_CONTRACT
                  && raw != null
                  && raw.status() == StructuredModelRawCapture.Status.COMPLETE
              ? fromUseReport(
                  prepared,
                  binding,
                  phase,
                  new OntologyResultValidator().validate(prepared, raw.capturedUtf8()),
                  failure.requestStarted(),
                  failure.requestEnded(),
                  raw,
                  null)
              : localUse(
                  prepared,
                  binding,
                  phase,
                  status,
                  failure.reasonCode(),
                  failure.requestStarted(),
                  failure.requestEnded(),
                  raw);
      store.writeOntologyOutcome(key, outcome.toJson());
      if (shared(failure)) throw failure;
      return outcome;
    } catch (IllegalArgumentException invalid) {
      OntologyUseJobOutcome outcome =
          localUse(
              prepared,
              binding,
              phase,
              OntologyUseJobOutcome.Status.INVALID_CONTRACT,
              invalid.getMessage() == null ? "ONTOLOGY_RAW_CAPTURE_INVALID" : invalid.getMessage(),
              true,
              true,
              captured.get());
      store.writeOntologyOutcome(key, outcome.toJson());
      return outcome;
    }
  }

  private OntologyUseJobOutcome reuseUse(
      PrivateModelJobResultStore target,
      String phase,
      String key,
      PreparedOntologyUseRequest prepared,
      ModelJobProviderBinding binding) {
    AnalysisRunId source = configuration.reuseFromModelBatchId();
    if (source == null) return null;
    PrivateModelJobResultStore store =
        new PrivateModelJobResultStore(configuration.journalDirectory(), source, phase);
    var saved = store.readOntologyOutcome(key);
    if (saved.isEmpty()) return null;
    OntologyUseJobOutcome outcome = OntologyUseJobOutcome.fromJson(saved.get());
    if (!outcome.matches(prepared)
        || outcome.status() != OntologyUseJobOutcome.Status.SUCCEEDED
        || !outcome.structureValid()
        || !outcome.contractComplete()) {
      return null;
    }
    verifyStoredUseRaw(store, key, outcome, prepared);
    StructuredModelRawCapture raw =
        store
            .readOntologyRaw(key)
            .filter(value -> value.status() == StructuredModelRawCapture.Status.COMPLETE)
            .orElseThrow(() -> new IllegalStateException("ONTOLOGY_RAW_CAPTURE_REOPEN_INVALID"));
    target.writeOntologyRaw(key, raw);
    verifyExecutionBinding(prepared, binding);
    return outcome.reused();
  }

  private static OntologyUseJobOutcome existingUse(
      PrivateModelJobResultStore store, String key, PreparedOntologyUseRequest prepared) {
    var saved = store.readOntologyOutcome(key);
    if (saved.isPresent()) {
      OntologyUseJobOutcome outcome = OntologyUseJobOutcome.fromJson(saved.get());
      if (!outcome.matches(prepared) || !outcome.executionComplete()) {
        throw new IllegalStateException("ONTOLOGY_JOB_REOPEN_INVALID");
      }
      if (outcome.structureValid()) verifyStoredUseRaw(store, key, outcome, prepared);
      return outcome;
    }
    if (store.readOntologyStarted(key).isPresent()) {
      throw new IllegalStateException("ONTOLOGY_JOB_UNCERTAIN_STARTED");
    }
    return null;
  }

  private static void verifyStoredUseRaw(
      PrivateModelJobResultStore store,
      String key,
      OntologyUseJobOutcome outcome,
      PreparedOntologyUseRequest prepared) {
    StructuredModelRawCapture raw =
        store
            .readOntologyRaw(key)
            .filter(value -> value.status() == StructuredModelRawCapture.Status.COMPLETE)
            .orElseThrow(() -> new IllegalStateException("ONTOLOGY_RAW_CAPTURE_REOPEN_INVALID"));
    ImmutableBytes actual = raw.capturedUtf8();
    ImmutableBytes canonical = new CanonicalJsonCodec().canonicalizeStrictJson(actual);
    if (!canonical.equals(outcome.response().orElseThrow().canonicalJson())) {
      throw new IllegalStateException("ONTOLOGY_RAW_CAPTURE_REOPEN_INVALID");
    }
    OntologyUseValidationReport report = new OntologyResultValidator().validate(prepared, actual);
    if (report.structureValid() != outcome.structureValid()
        || report.contractComplete() != outcome.contractComplete()
        || !OntologyUseJobOutcome.sameCanonical(report.toJson(), outcome.validation())) {
      throw new IllegalStateException("ONTOLOGY_USE_REOPEN_VALIDATION_DRIFT");
    }
  }

  private OntologyUseJobOutcome fromUseReport(
      PreparedOntologyUseRequest prepared,
      ModelJobProviderBinding binding,
      String phase,
      OntologyUseValidationReport report,
      boolean started,
      boolean ended,
      StructuredModelRawCapture raw,
      ModelRuntimeIdentityV1 returnedRuntime) {
    return new OntologyUseJobOutcome(
        prepared.packet().task().taskRef(),
        prepared.packet().task().kind(),
        report.structureValid()
            ? OntologyUseJobOutcome.Status.SUCCEEDED
            : OntologyUseJobOutcome.Status.INVALID_CONTRACT,
        report.structureValid(),
        report.contractComplete(),
        report.response().orElse(null),
        report.toJson(),
        OntologyUseJobOutcome.preparedSnapshot(prepared),
        prepared.fingerprint(),
        useMetadata(binding, phase, started, ended, raw, returnedRuntime));
  }

  private OntologyUseJobOutcome localUse(
      PreparedOntologyUseRequest prepared,
      ModelJobProviderBinding binding,
      String phase,
      OntologyUseJobOutcome.Status status,
      String code,
      boolean started,
      boolean ended,
      StructuredModelRawCapture raw) {
    return new OntologyUseJobOutcome(
        prepared.packet().task().taskRef(),
        prepared.packet().task().kind(),
        status,
        false,
        false,
        null,
        invalidUseValidation(code),
        OntologyUseJobOutcome.preparedSnapshot(prepared),
        prepared.fingerprint(),
        useMetadata(binding, phase, started, ended, raw, null));
  }

  private static ObjectNode invalidUseValidation(String code) {
    ObjectNode validation = JsonNodeFactory.instance.objectNode();
    validation.put("structureValid", false);
    validation.put("contractComplete", false);
    validation.put("semanticReviewState", "STRUCTURE_INVALID");
    validation.putArray("validReferenceCatalog");
    ObjectNode issue = validation.putArray("diagnostics").addObject();
    issue.put("layer", "transport");
    issue.put("code", code);
    issue.putNull("targetRef");
    issue.putArray("sourceRefs");
    issue.putNull("expected");
    issue.putNull("actual");
    issue.put("severity", "ERROR");
    validation.putObject("admission").put("state", "WITHHELD");
    return validation;
  }

  private static StructuredModelRawCapture requireCompleteCapture(
      StructuredModelRawCapture capture) {
    if (capture == null || capture.status() != StructuredModelRawCapture.Status.COMPLETE) {
      throw new IllegalArgumentException("ONTOLOGY_RAW_CAPTURE_INCOMPLETE");
    }
    return capture;
  }

  private static OntologyUseJobOutcome.Status failureStatus(
      StructuredModelProviderFailure failure) {
    if (failure.requestStarted() && !failure.requestEnded()) {
      return OntologyUseJobOutcome.Status.UNCERTAIN_STARTED;
    }
    return Set.of("INVALID_JSON", "RESPONSE_CONTRACT_INVALID", "ONTOLOGY_SCHEMA_INVALID")
            .contains(failure.reasonCode())
        ? OntologyUseJobOutcome.Status.INVALID_CONTRACT
        : OntologyUseJobOutcome.Status.PROVIDER_FAILED;
  }

  private static boolean exceedsCapacity(PreparedOntologyUseRequest request, OntologyProfile profile) {
    return request.request().presentedUtf8Bytes() > profile.maxModelInputBytes()
        || request.request().maxOutputBytes() > profile.maxModelOutputBytes()
        || request.measurements().path("presentedUtf16CodeUnits").asLong(Long.MAX_VALUE)
            > 1_048_576L;
  }

  private static void requireUsePhase(String phase, List<PreparedOntologyUseRequest> values) {
    if (!Set.of("ontologySingleEntry", "ontologyEntryPair").contains(phase)) {
      throw new IllegalArgumentException("ontology use model job phase is invalid");
    }
    Set<String> refs = new HashSet<>();
    String preceding = null;
    for (PreparedOntologyUseRequest value : values) {
      Objects.requireNonNull(value, "prepared ontology use request");
      String taskRef = value.packet().task().taskRef();
      OntologyUseKind kind = value.packet().task().kind();
      boolean permitted =
          "ontologySingleEntry".equals(phase)
              ? kind == OntologyUseKind.LOCAL
              : kind != OntologyUseKind.LOCAL;
      if (!permitted
          || !refs.add(taskRef)
          || (preceding != null && preceding.compareTo(taskRef) >= 0)
          || !taskRef.equals(value.request().taskId())
          || !kind.name().equals(value.request().taskKind())) {
        throw new IllegalArgumentException("prepared ontology use request is not valid for phase");
      }
      preceding = taskRef;
    }
  }

  private static void verifyExecutionBinding(
      PreparedOntologyUseRequest prepared, ModelJobProviderBinding binding) {
    ObjectNode preparedIdentity = prepared.executionIdentity();
    ObjectNode descriptor = binding.ontologyUseExecutionIdentity();
    validateExecutionIdentity(preparedIdentity, binding);
    validateExecutionIdentity(descriptor, binding);
    if (!preparedIdentity.equals(descriptor)) {
      throw new IllegalArgumentException("ONTOLOGY_USE_EXECUTION_IDENTITY_MISMATCH");
    }
  }

  private static void validateExecutionIdentity(
      ObjectNode identity, ModelJobProviderBinding binding) {
    if (identity == null
        || !fieldNames(identity)
            .equals(
                Set.of(
                    "providerBindingKey",
                    "quotaScope",
                    "runtimeIdentity",
                    "launcherSha256",
                    "serviceTier"))
        || !binding.key().equals(text(identity, "providerBindingKey"))
        || !binding.quotaScope().equals(text(identity, "quotaScope"))
        || !identity.path("launcherSha256").isTextual()
        || !identity.path("launcherSha256").textValue().matches("[0-9a-f]{64}")
        || !(identity.get("serviceTier") == null
            || identity.get("serviceTier").isNull()
            || (identity.get("serviceTier").isTextual()
                && !identity.get("serviceTier").textValue().isBlank()))) {
      throw new IllegalArgumentException("ONTOLOGY_USE_EXECUTION_IDENTITY_INVALID");
    }
    ObjectNode runtime = object(identity, "runtimeIdentity");
    if (!fieldNames(runtime).equals(Set.of("upstreamProvider", "model", "reasoningEffort", "sandbox"))
        || !identity(binding.expectedRuntimeIdentity()).equals(runtime)) {
      throw new IllegalArgumentException("ONTOLOGY_USE_EXECUTION_IDENTITY_INVALID");
    }
  }

  private ObjectNode startedUse(PreparedOntologyUseRequest prepared, ModelJobProviderBinding binding) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-started-v1");
    value.put("taskRef", prepared.packet().task().taskRef());
    value.put("fingerprint", prepared.fingerprint());
    value.put("providerBindingKey", binding.key());
    value.put("quotaScope", binding.quotaScope());
    value.put("maxAttempts", 1);
    return value;
  }

  private static ObjectNode useMetadata(
      ModelJobProviderBinding binding,
      String phase,
      boolean started,
      boolean ended,
      StructuredModelRawCapture raw,
      ModelRuntimeIdentityV1 returnedRuntime) {
    ObjectNode metadata = JsonNodeFactory.instance.objectNode();
    ObjectNode descriptor = binding.ontologyUseExecutionIdentity();
    metadata.put("providerBindingKey", binding.key());
    metadata.put("quotaScope", binding.quotaScope());
    metadata.put("phase", phase);
    metadata.set("expectedRuntimeIdentity", identity(binding.expectedRuntimeIdentity()));
    if (returnedRuntime == null) metadata.putNull("returnedRuntimeIdentity");
    else metadata.set("returnedRuntimeIdentity", identity(returnedRuntime));
    metadata.put("requestStarted", started);
    metadata.put("requestEnded", ended);
    metadata.put(
        "rawCaptureStatus", raw == null ? "NOT_AVAILABLE" : raw.status().name());
    JsonNode serviceTier = descriptor == null ? null : descriptor.get("serviceTier");
    if (serviceTier == null || serviceTier.isNull()) metadata.putNull("requestedServiceTier");
    else metadata.put("requestedServiceTier", serviceTier.textValue());
    // No provider receipt currently proves a returned service tier.
    metadata.putNull("serviceTier");
    metadata.put("reused", false);
    return metadata;
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> result = new HashSet<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static ObjectNode object(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException("ONTOLOGY_USE_EXECUTION_IDENTITY_INVALID");
    }
    return object;
  }

  private static String text(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw new IllegalArgumentException("ONTOLOGY_USE_EXECUTION_IDENTITY_INVALID");
    }
    return value.textValue();
  }

  private OntologyJobOutcome call(
      PrivateModelJobResultStore store,
      String key,
      PreparedOntologyRequest prepared,
      String fingerprint,
      ModelJobProviderBinding binding) {
    store.writeOntologyStarted(key, started(prepared, fingerprint, binding));
    AtomicReference<StructuredModelRawCapture> capture = new AtomicReference<>();
    ObjectNode response = null;
    try {
      StructuredModelResponse reply =
          binding
              .provider()
              .generate(
                  prepared.request(),
                  raw -> {
                    store.writeOntologyRaw(key, raw);
                    capture.set(raw);
                  });
      if (!binding.expectedRuntimeIdentity().equals(reply.runtimeIdentity())) {
        OntologyJobOutcome outcome =
            local(
                prepared,
                fingerprint,
                binding,
                OntologyJobOutcome.Status.PROVIDER_FAILED,
                false,
                "RUNTIME_IDENTITY_MISMATCH",
                null,
                true,
                true);
        store.writeOntologyOutcome(key, outcome.toJson());
        throw new IllegalStateException("ONTOLOGY_RUNTIME_IDENTITY_MISMATCH");
      }
      response = response(reply.responseJson());
      OntologyValidationReport report =
          validate(prepared, response, reply.responseJson(), capture.get());
      OntologyJobOutcome outcome =
          new OntologyJobOutcome(
              prepared.packet().taskRef(),
              report.contractComplete()
                  ? OntologyJobOutcome.Status.SUCCEEDED
                  : OntologyJobOutcome.Status.INVALID_CONTRACT,
              report.contractComplete(),
              response,
              report.toJson(),
              snapshot(prepared),
              fingerprint,
              sha(canonical.encodeCanonical(prepared.packet().sourceMap()).copyToByteArray()),
              responseFingerprint(response),
              scopeFingerprint(prepared),
              metadata(binding, true, true));
      store.writeOntologyOutcome(key, outcome.toJson());
      return outcome;
    } catch (StructuredModelProviderFailure failure) {
      OntologyJobOutcome.Status status =
          failure.requestStarted() && !failure.requestEnded()
              ? OntologyJobOutcome.Status.UNCERTAIN_STARTED
              : OntologyJobOutcome.Status.PROVIDER_FAILED;
      OntologyJobOutcome outcome =
          local(
              prepared,
              fingerprint,
              binding,
              status,
              false,
              failure.reasonCode(),
              response,
              failure.requestStarted(),
              failure.requestEnded());
      store.writeOntologyOutcome(key, outcome.toJson());
      if (shared(failure)) throw failure;
      return outcome;
    } catch (IllegalArgumentException invalidResponse) {
      OntologyJobOutcome outcome =
          local(
              prepared,
              fingerprint,
              binding,
              OntologyJobOutcome.Status.INVALID_CONTRACT,
              false,
              "INVALID_JSON",
              response,
              true,
              true);
      store.writeOntologyOutcome(key, outcome.toJson());
      return outcome;
    }
  }

  private OntologyJobOutcome reuse(String phase, String key, String taskRef, String fingerprint) {
    AnalysisRunId source = configuration.reuseFromModelBatchId();
    if (source == null) return null;
    PrivateModelJobResultStore store =
        new PrivateModelJobResultStore(configuration.journalDirectory(), source, phase);
    return store
        .readOntologyOutcome(key)
        .map(OntologyJobOutcome::fromJson)
        .filter(
            value ->
                value.taskRef().equals(taskRef)
                    && value.inputFingerprint().equals(fingerprint)
                    && value.status() == OntologyJobOutcome.Status.SUCCEEDED
                    && value.contractComplete())
        .map(OntologyJobOutcome::reused)
        .orElse(null);
  }

  private static OntologyJobOutcome existing(
      PrivateModelJobResultStore store, String key, String taskRef, String fingerprint) {
    var saved = store.readOntologyOutcome(key);
    if (saved.isPresent()) {
      OntologyJobOutcome outcome = OntologyJobOutcome.fromJson(saved.get());
      if (!taskRef.equals(outcome.taskRef())
          || !fingerprint.equals(outcome.inputFingerprint())
          || !outcome.executionComplete()) {
        throw new IllegalStateException("ONTOLOGY_JOB_REOPEN_INVALID");
      }
      return outcome;
    }
    if (store.readOntologyStarted(key).isPresent())
      throw new IllegalStateException("ONTOLOGY_JOB_UNCERTAIN_STARTED");
    return null;
  }

  private OntologyJobOutcome local(
      PreparedOntologyRequest p,
      String fingerprint,
      ModelJobProviderBinding binding,
      OntologyJobOutcome.Status status,
      boolean complete,
      String code,
      ObjectNode response,
      boolean started,
      boolean ended) {
    ObjectNode validation = JsonNodeFactory.instance.objectNode();
    validation.put("contractComplete", false);
    validation.put("semanticReviewState", "CONTRACT_INVALID");
    validation.putArray("resolvedSelections");
    validation.putArray("derivedQuantityLocations");
    if (status == OntologyJobOutcome.Status.CAPACITY_BLOCKED) {
      validation.put("capacityCode", "ONTOLOGY_REQUEST_CAPACITY_EXCEEDED");
      validation.put("actualVisibleRequestUtf8Bytes", p.visibleRequestUtf8Bytes());
      validation.put("maxModelInputBytes", configuration.ontologyProfile().maxModelInputBytes());
      validation.put("measuredActualBytes", p.visibleRequestUtf8Bytes());
      validation.put("limit", configuration.ontologyProfile().maxModelInputBytes());
    }
    validation
        .putArray("layers")
        .addObject()
        .put("layer", "transport")
        .put("status", "INVALID")
        .putArray("issues")
        .addObject()
        .put("code", code)
        .put("severity", "ERROR");
    return new OntologyJobOutcome(
        p.packet().taskRef(),
        status,
        complete,
        response,
        validation,
        snapshot(p),
        fingerprint,
        sha(canonical.encodeCanonical(p.packet().sourceMap()).copyToByteArray()),
        responseFingerprint(response),
        scopeFingerprint(p),
        metadata(binding, started, ended));
  }

  private OntologyValidationReport validate(
      PreparedOntologyRequest p,
      ObjectNode response,
      ImmutableBytes bytes,
      StructuredModelRawCapture raw) {
    OntologyValidationReport checked = new OntologyResultValidator().validate(p, bytes);
    if (raw == null || raw.status() != StructuredModelRawCapture.Status.CAPTURE_TRUNCATED)
      return checked;
    List<OntologyValidationReport.Issue> issues = new ArrayList<>(checked.issues());
    issues.add(issue("RAW_CAPTURE_TRUNCATED"));
    return new OntologyValidationReport(issues, response, null, p.packet().input());
  }

  private static OntologyValidationReport.Issue issue(String code) {
    return new OntologyValidationReport.Issue(
        "contract", code, null, List.of(), null, null, "ERROR");
  }

  private ObjectNode response(ImmutableBytes bytes) {
    JsonNode node = canonical.parseCanonical(bytes);
    if (!(node instanceof ObjectNode result))
      throw new IllegalArgumentException("ontology response must be an object");
    return result.deepCopy();
  }

  private static boolean shared(StructuredModelProviderFailure failure) {
    return Set.of(
            "AUTHENTICATION_FAILED",
            "AUTHORIZATION_FAILED",
            "CREDENTIALS_INVALID",
            "RUNTIME_IDENTITY_INVALID",
            "CONFIGURATION_INVALID",
            "SOURCE_BASIS_INVALID",
            "SOURCE_BASIS_MISMATCH",
            "MISSING_REQUIRED_SOURCE",
            "INVALID_SOURCE_SHA")
        .contains(failure.reasonCode());
  }

  private static String expectedKind(String phase) {
    return switch (phase) {
      case "ontologySingleEntry" -> "SINGLE_ENTRY";
      case "ontologyEntryPair" -> "ENTRY_PAIR";
      default -> throw new IllegalArgumentException("ontology model job phase is invalid");
    };
  }

  private static String storagePhase(String phase) {
    return switch (phase) {
      case "ontologySingleEntry" -> "ontology-single-entry";
      case "ontologyEntryPair" -> "ontology-entry-pair";
      default -> throw new IllegalArgumentException("ontology model job phase is invalid");
    };
  }

  private ObjectNode started(
      PreparedOntologyRequest p, String fingerprint, ModelJobProviderBinding b) {
    ObjectNode out = JsonNodeFactory.instance.objectNode();
    out.put("schemaVersion", "ontology-started-v1");
    out.put("taskRef", p.packet().taskRef());
    out.put("fingerprint", fingerprint);
    out.put("providerBindingKey", b.key());
    out.put("quotaScope", b.quotaScope());
    out.put("maxAttempts", 1);
    return out;
  }

  private ObjectNode metadata(ModelJobProviderBinding b, boolean started, boolean ended) {
    ObjectNode out = JsonNodeFactory.instance.objectNode();
    out.put("providerBindingKey", b.key());
    out.put("quotaScope", b.quotaScope());
    out.put("maxAttempts", 1);
    out.put("requestStarted", started);
    out.put("requestEnded", ended);
    out.set("runtimeIdentity", identity(b.expectedRuntimeIdentity()));
    return out;
  }

  private ObjectNode snapshot(PreparedOntologyRequest p) {
    ObjectNode out = JsonNodeFactory.instance.objectNode();
    out.put("schemaVersion", "ontology-prepared-snapshot-v1");
    out.put("taskRef", p.packet().taskRef());
    out.put("taskKind", p.packet().taskKind());
    out.put("actualVisibleRequestUtf8Bytes", p.visibleRequestUtf8Bytes());
    out.put("inputUtf8Bytes", p.inputUtf8Bytes());
    out.put("schemaUtf8Bytes", p.schemaUtf8Bytes());
    out.put("instructionsUtf8Bytes", p.instructionsUtf8Bytes());
    out.put("outputReserveBytes", p.outputReserveBytes());
    ArrayNode entryIds = out.putArray("entryIds");
    p.packet().entryIds().forEach(entryIds::add);
    out.set("input", p.packet().input());
    out.set("sourceMap", p.packet().sourceMap());
    out.set("schema", p.schema());
    ObjectNode request = out.putObject("request");
    request.put("systemInstructions", p.request().systemInstructions());
    request.put("maxOutputBytes", p.request().maxOutputBytes());
    request.put("actualVisibleRequestUtf8Bytes", p.visibleRequestUtf8Bytes());
    request.put(
        "untrustedInputBase64",
        Base64.getEncoder().encodeToString(p.request().untrustedInputJson().copyToByteArray()));
    request.put(
        "outputSchemaBase64",
        Base64.getEncoder().encodeToString(p.request().outputJsonSchema().copyToByteArray()));
    return out;
  }

  private String responseFingerprint(ObjectNode response) {
    return sha(
        response == null ? new byte[0] : canonical.encodeCanonical(response).copyToByteArray());
  }

  private static String scopeFingerprint(PreparedOntologyRequest request) {
    return sha(request.request().untrustedInputJson().copyToByteArray());
  }

  private String fingerprint(
      PreparedOntologyRequest p, OntologyProfile profile, ModelJobProviderBinding binding) {
    ObjectNode all = JsonNodeFactory.instance.objectNode();
    all.put("preparedFingerprint", p.fingerprint());
    ObjectNode request = all.putObject("request");
    request.put("taskId", p.request().taskId());
    request.put("taskKind", p.request().taskKind());
    request.put("systemInstructions", p.request().systemInstructions());
    request.put(
        "untrustedInputBase64",
        Base64.getEncoder().encodeToString(p.request().untrustedInputJson().copyToByteArray()));
    request.put(
        "outputSchemaBase64",
        Base64.getEncoder().encodeToString(p.request().outputJsonSchema().copyToByteArray()));
    request.put("maxOutputBytes", p.request().maxOutputBytes());
    ObjectNode packet = all.putObject("privatePacket");
    packet.set("input", p.packet().input());
    packet.set("sourceMap", p.packet().sourceMap());
    ObjectNode prof = all.putObject("profile");
    array(prof, "excludedMethodKeys", profile.excludedMethodKeys());
    prof.put("excludeConstructors", profile.excludeConstructors());
    array(prof, "excludedPathFragments", profile.excludedPathFragments());
    prof.put("ratioNumerator", profile.ratioNumerator());
    prof.put("ratioDenominator", profile.ratioDenominator());
    prof.put("minimumCommonFeatures", profile.minimumCommonFeatures());
    prof.put("maxSpecificFrequency", profile.maxSpecificFrequency());
    prof.put("maxModelInputBytes", profile.maxModelInputBytes());
    prof.put("maxModelOutputBytes", profile.maxModelOutputBytes());
    array(prof, "specificMethodPathFragments", profile.specificMethodPathFragments());
    ObjectNode bind = all.putObject("binding");
    bind.put("key", binding.key());
    bind.put("quotaScope", binding.quotaScope());
    bind.set("expectedRuntimeIdentity", identity(binding.expectedRuntimeIdentity()));
    return sha(canonical.encodeCanonical(all).copyToByteArray());
  }

  private static void array(ObjectNode into, String name, Set<String> values) {
    ArrayNode array = into.putArray(name);
    values.stream().sorted().forEach(array::add);
  }

  private static ObjectNode identity(ModelRuntimeIdentityV1 value) {
    ObjectNode out = JsonNodeFactory.instance.objectNode();
    out.put("upstreamProvider", value.upstreamProvider());
    out.put("model", value.model());
    out.put("reasoningEffort", value.reasoningEffort());
    out.put("sandbox", value.sandbox());
    return out;
  }

  private static String sha(String value) {
    return sha(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String sha(byte[] value) {
    try {
      byte[] d = MessageDigest.getInstance("SHA-256").digest(value);
      StringBuilder out = new StringBuilder(64);
      for (byte b : d) out.append(String.format("%02x", b));
      return out.toString();
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }
}
