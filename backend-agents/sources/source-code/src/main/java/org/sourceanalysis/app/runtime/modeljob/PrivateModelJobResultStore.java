package org.sourceanalysis.app.runtime.modeljob;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Installs one canonical reviewed model-job result at a run-private immutable location. */
public final class PrivateModelJobResultStore {

  private final Path journalDirectory;
  private final String runDirectoryName;
  private final String runId;
  private final String phase;
  private final CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
  private static final Set<String> ONTOLOGY_FILES =
      Set.of("ontology-started.json", "ontology-outcome.json", "ontology-raw.json");
  private static final Object ONTOLOGY_REFINEMENT_BUDGET_MONITOR = new Object();
  private static final ImmutableBytes EMPTY_ONTOLOGY_REFINEMENT_LOCK =
      ImmutableBytes.copyOf(new byte[0]);
  private static final String ONTOLOGY_REFINEMENT_BUDGET_DIRECTORY = "ontology-refinement-budgets";
  private static final String ONTOLOGY_REFINEMENT_BUDGET_LIMITS_FILE = "limits.json";
  private static final String ONTOLOGY_REFINEMENT_BUDGET_LOCK_FILE = "reservation.lock";
  private static final String ONTOLOGY_REFINEMENT_BUDGET_STARTS_DIRECTORY = "starts";
  private static final String ONTOLOGY_REFINEMENT_BUDGET_FINISHED_DIRECTORY = "finished";
  private static final String ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_DIRECTORY = "record-attempts";
  private static final String ONTOLOGY_REFINEMENT_RECORD_ORIGINS_DIRECTORY = "record-origins";
  private static final String ONTOLOGY_REFINEMENT_BUDGET_SCHEMA = "ontology-refinement-budget-v1";
  private static final String ONTOLOGY_REFINEMENT_START_SCHEMA = "ontology-refinement-start-v1";
  private static final String ONTOLOGY_REFINEMENT_FINISH_SCHEMA = "ontology-refinement-finish-v1";
  private static final String ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_SCHEMA =
      "ontology-refinement-record-attempt-v1";
  private static final String ONTOLOGY_REFINEMENT_RECORD_ORIGIN_SCHEMA =
      "ontology-refinement-record-origin-v1";

  public PrivateModelJobResultStore(Path journalDirectory, AnalysisRunId runId, String phase) {
    this.journalDirectory = inspectRoot(journalDirectory);
    Objects.requireNonNull(runId, "analysis run ID");
    this.runId = runId.value();
    this.runDirectoryName = runId.value().substring("analysis-run:".length());
    if (phase == null || !phase.matches("[a-z][a-z0-9-]{0,47}")) {
      throw new IllegalArgumentException("model job phase is invalid");
    }
    this.phase = phase;
  }

  /** The configured journal phase used when reopening prior results. */
  public String phase() {
    return phase;
  }

  public boolean isBoundTo(AnalysisRunId expectedRun, String expectedPhase) {
    return expectedRun != null && runId.equals(expectedRun.value()) && phase.equals(expectedPhase);
  }

  /** Writes or idempotently reopens the exact same canonical reviewed result. */
  public void write(String jobKey, ObjectNode result) {
    requireJobKey(jobKey);
    ImmutableBytes bytes =
        canonicalJson.encodeCanonical(Objects.requireNonNull(result, "model job result"));
    Path modelJobs = childDirectory(journalDirectory, "model-jobs");
    Path run = childDirectory(modelJobs, runDirectoryName);
    Path phaseDirectory = childDirectory(run, phase);
    Path job = childDirectory(phaseDirectory, jobKey);
    writeIdempotently(job.resolve("reviewed-result.json"), bytes);
  }

  /**
   * Writes one immutable completed-or-terminal reading decision separately from a reviewed pair.
   */
  public void writeDecision(String jobKey, ObjectNode result) {
    requireJobKey(jobKey);
    ImmutableBytes bytes =
        canonicalJson.encodeCanonical(Objects.requireNonNull(result, "process reading decision"));
    Path modelJobs = childDirectory(journalDirectory, "model-jobs");
    Path run = childDirectory(modelJobs, runDirectoryName);
    Path phaseDirectory = childDirectory(run, phase);
    Path job = childDirectory(phaseDirectory, jobKey);
    writeIdempotently(job.resolve("decision-result.json"), bytes);
  }

  /** Saves one packet's terminal failure without marking any incomplete stage as reviewed. */
  public void writeTerminalFailure(String jobKey, ObjectNode failure) {
    requireJobKey(jobKey);
    ImmutableBytes bytes =
        canonicalJson.encodeCanonical(Objects.requireNonNull(failure, "model job failure"));
    Path modelJobs = childDirectory(journalDirectory, "model-jobs");
    Path run = childDirectory(modelJobs, runDirectoryName);
    Path phaseDirectory = childDirectory(run, phase);
    Path job = childDirectory(phaseDirectory, jobKey);
    writeIdempotently(job.resolve("failed-result.json"), bytes);
  }

  public Optional<ObjectNode> readTerminalFailure(String jobKey) {
    requireJobKey(jobKey);
    return readResult(jobKey, "failed-result.json");
  }

  public void writeOntologyStarted(String jobKey, ObjectNode started) {
    writeOntologyObject(jobKey, "ontology-started.json", started);
  }

  public Optional<ObjectNode> readOntologyStarted(String jobKey) {
    return readOntologyObject(jobKey, "ontology-started.json");
  }

  /** Reopens a prior start marker through the same configured journal boundary. */
  public Optional<ObjectNode> readOntologyStarted(AnalysisRunId priorRunId, String jobKey) {
    return readOntologyObject(priorRunId, jobKey, "ontology-started.json");
  }

  public void writeOntologyOutcome(String jobKey, ObjectNode outcome) {
    writeOntologyObject(jobKey, "ontology-outcome.json", outcome);
  }

  public Optional<ObjectNode> readOntologyOutcome(String jobKey) {
    return readOntologyObject(jobKey, "ontology-outcome.json");
  }

  /**
   * Reopens a prior refinement outcome only through this store's configured journal root and phase.
   * Callers supply an analysis-run identity, never a filesystem location.
   */
  public Optional<ObjectNode> readOntologyOutcome(AnalysisRunId priorRunId, String jobKey) {
    return readOntologyObject(priorRunId, jobKey, "ontology-outcome.json");
  }

  public void writeOntologyRaw(String jobKey, StructuredModelRawCapture capture) {
    requireJobKey(jobKey);
    Objects.requireNonNull(capture, "ontology raw capture");
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-raw-capture-v1");
    value.put("status", capture.status().name());
    value.put("actualBytes", capture.actualBytes());
    value.put("retentionLimitBytes", capture.retentionLimitBytes());
    if (capture.capturedUtf8() == null) value.putNull("capturedUtf8Base64");
    else
      value.put(
          "capturedUtf8Base64",
          Base64.getEncoder().encodeToString(capture.capturedUtf8().copyToByteArray()));
    writeOntologyObject(jobKey, "ontology-raw.json", value);
  }

  public Optional<StructuredModelRawCapture> readOntologyRaw(String jobKey) {
    return decodeOntologyRaw(readOntologyObject(jobKey, "ontology-raw.json"));
  }

  /** Reopens a prior raw capture through the same configured journal boundary. */
  public Optional<StructuredModelRawCapture> readOntologyRaw(
      AnalysisRunId priorRunId, String jobKey) {
    return decodeOntologyRaw(readOntologyObject(priorRunId, jobKey, "ontology-raw.json"));
  }

  private Optional<StructuredModelRawCapture> decodeOntologyRaw(Optional<ObjectNode> saved) {
    return saved.map(
        value -> {
          try {
            if (!"ontology-raw-capture-v1".equals(text(value, "schemaVersion")))
              throw failure("MODEL_JOB_RESULT_INVALID", null);
            StructuredModelRawCapture.Status status =
                StructuredModelRawCapture.Status.valueOf(text(value, "status"));
            JsonNode encoded = value.get("capturedUtf8Base64");
            ImmutableBytes bytes =
                encoded != null && encoded.isTextual()
                    ? ImmutableBytes.copyOf(Base64.getDecoder().decode(encoded.textValue()))
                    : null;
            return new StructuredModelRawCapture(
                status,
                bytes,
                value.path("actualBytes").asLong(Long.MIN_VALUE),
                value.path("retentionLimitBytes").asLong(Long.MIN_VALUE));
          } catch (IllegalArgumentException invalid) {
            throw failure("MODEL_JOB_RESULT_INVALID", invalid);
          }
        });
  }

  /**
   * Atomically reserves one new physical ontology-refinement Provider start for a frozen plan.
   *
   * <p>The plan journal is intentionally independent of this store's run and phase. A reservation
   * is immutable and consumes total budget immediately; callers must finish it only after the
   * physical attempt reaches a terminal state.
   */
  public ObjectNode reserveOntologyRefinementStart(
      String planId, String requestKey, int maxStarts, int maxConcurrency) {
    requireOntologyRefinementPlanId(planId);
    requireOntologyRefinementRequestKey(requestKey);
    requireOntologyRefinementLimits(maxStarts, maxConcurrency);
    String planDigest = ontologyRefinementPlanDigest(planId);
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path planDirectory = createOntologyRefinementPlanDirectory(planDigest);
      return withOntologyRefinementPlanLock(
          planDirectory,
          () -> {
            OntologyRefinementBudgetLimits limits =
                installOrReadOntologyRefinementLimits(
                    planDirectory, planDigest, maxStarts, maxConcurrency);
            OntologyRefinementBudgetState state =
                readOntologyRefinementBudgetState(planDirectory, planDigest, limits);
            if (state.reservations().containsKey(requestKey)) {
              throw failure("ONTOLOGY_REFINEMENT_BUDGET_REQUEST_ALREADY_RESERVED", null);
            }
            if (state.usedStarts() >= limits.maxStarts()) {
              throw failure("ONTOLOGY_REFINEMENT_BUDGET_EXHAUSTED", null);
            }
            if (state.inFlight() >= limits.maxConcurrency()) {
              throw failure("ONTOLOGY_REFINEMENT_BUDGET_CONCURRENCY_EXHAUSTED", null);
            }
            int startNumber = state.usedStarts() + 1;
            writeIdempotently(
                planDirectory
                    .resolve(ONTOLOGY_REFINEMENT_BUDGET_STARTS_DIRECTORY)
                    .resolve(requestKey + ".json"),
                canonicalJson.encodeCanonical(
                    ontologyRefinementStartEvent(planDigest, requestKey, startNumber)));
            return ontologyRefinementReservation(
                planDigest,
                requestKey,
                startNumber,
                limits,
                state.usedStarts() + 1,
                state.inFlight() + 1);
          });
    }
  }

  /** Releases only the in-flight slot of a previously reserved physical start. */
  public void finishOntologyRefinementStart(String planId, String requestKey) {
    requireOntologyRefinementPlanId(planId);
    requireOntologyRefinementRequestKey(requestKey);
    String planDigest = ontologyRefinementPlanDigest(planId);
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path planDirectory =
          existingOntologyRefinementPlanDirectory(planDigest)
              .orElseThrow(() -> failure("ONTOLOGY_REFINEMENT_BUDGET_UNKNOWN_REQUEST", null));
      withOntologyRefinementPlanLock(
          planDirectory,
          () -> {
            OntologyRefinementBudgetLimits limits =
                readOntologyRefinementLimits(planDirectory, planDigest);
            OntologyRefinementBudgetState state =
                readOntologyRefinementBudgetState(planDirectory, planDigest, limits);
            if (!state.reservations().containsKey(requestKey)) {
              throw failure("ONTOLOGY_REFINEMENT_BUDGET_UNKNOWN_REQUEST", null);
            }
            writeIdempotently(
                planDirectory
                    .resolve(ONTOLOGY_REFINEMENT_BUDGET_FINISHED_DIRECTORY)
                    .resolve(requestKey + ".json"),
                canonicalJson.encodeCanonical(
                    ontologyRefinementFinishEvent(planDigest, requestKey)));
            return null;
          });
    }
  }

  /** Reopens the frozen plan budget from immutable events rather than a mutable run counter. */
  public ObjectNode ontologyRefinementBudget(String planId) {
    requireOntologyRefinementPlanId(planId);
    String planDigest = ontologyRefinementPlanDigest(planId);
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Optional<Path> existing = existingOntologyRefinementPlanDirectory(planDigest);
      if (existing.isEmpty()) {
        return ontologyRefinementBudgetSnapshot(
            planDigest, null, OntologyRefinementBudgetState.empty());
      }
      return withOntologyRefinementPlanLock(
          existing.get(),
          () -> {
            OntologyRefinementBudgetLimits limits =
                readOntologyRefinementLimits(existing.get(), planDigest);
            return ontologyRefinementBudgetSnapshot(
                planDigest,
                limits,
                readOntologyRefinementBudgetState(existing.get(), planDigest, limits));
          });
    }
  }

  /**
   * Reserves one bounded record-local correction attempt under the same immutable plan lock as the
   * refinement budget. This records reservation intent only; callers must create the normal
   * parent-plan reservation immediately before the Provider call and distinguish a reservation from
   * a journaled physical start.
   */
  public ObjectNode reserveOntologyRefinementRecordAttempt(
      String planId, String stableIdentity, int round, int maxAttempts) {
    requireOntologyRefinementPlanId(planId);
    requireOntologyRefinementStableIdentity(stableIdentity);
    if (round < 1 || round > maxAttempts || maxAttempts < 1 || maxAttempts > 3) {
      throw new IllegalArgumentException("ontology refinement record attempt is invalid");
    }
    // Stable-record scope is deliberately independent of the parent plan ID: changing a plan or
    // task name must never reset a record's three-attempt ceiling. The normal parent-plan budget
    // remains reserved separately at the actual Provider call path.
    String recordScope = stableIdentity;
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path planDirectory = createOntologyRefinementPlanDirectory(recordScope);
      return withOntologyRefinementPlanLock(
          planDirectory,
          () -> {
            Path attempts =
                childDirectory(planDirectory, ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_DIRECTORY);
            Map<Integer, ObjectNode> existing =
                readOntologyRefinementRecordAttempts(
                    attempts, recordScope, stableIdentity, maxAttempts);
            if (existing.containsKey(round)) {
              throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_ALREADY_RESERVED", null);
            }
            if (existing.size() >= maxAttempts) {
              throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_EXHAUSTED", null);
            }
            Path event = attempts.resolve(stableIdentity + "-" + round + ".json");
            writeIdempotently(
                event,
                canonicalJson.encodeCanonical(
                    ontologyRefinementRecordAttemptEvent(
                        recordScope, stableIdentity, round, maxAttempts)));
            return ontologyRefinementRecordAttemptReservation(
                recordScope, stableIdentity, round, maxAttempts, existing.size() + 1);
          });
    }
  }

  /**
   * Idempotently imports a journal-verified historical physical start into the stable record
   * ledger. It deliberately has no parent-plan reservation: the historic provider call was already
   * counted by its own old plan and must not consume this plan's 400-start budget again.
   */
  public ObjectNode seedOntologyRefinementHistoricalRecordAttempt(
      String stableIdentity, int round, int maxAttempts) {
    requireOntologyRefinementStableIdentity(stableIdentity);
    if (round < 1 || round > maxAttempts || maxAttempts < 1 || maxAttempts > 3) {
      throw new IllegalArgumentException("ontology refinement record attempt is invalid");
    }
    String recordScope = stableIdentity;
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path planDirectory = createOntologyRefinementPlanDirectory(recordScope);
      return withOntologyRefinementPlanLock(
          planDirectory,
          () -> {
            Path attempts =
                childDirectory(planDirectory, ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_DIRECTORY);
            Map<Integer, ObjectNode> existing =
                readOntologyRefinementRecordAttempts(
                    attempts, recordScope, stableIdentity, maxAttempts);
            ObjectNode prior = existing.get(round);
            if (prior != null) {
              return ontologyRefinementRecordAttemptReservation(
                  recordScope, stableIdentity, round, maxAttempts, existing.size());
            }
            if (existing.size() >= maxAttempts) {
              throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_EXHAUSTED", null);
            }
            writeIdempotently(
                attempts.resolve(stableIdentity + "-" + round + ".json"),
                canonicalJson.encodeCanonical(
                    ontologyRefinementRecordAttemptEvent(
                        recordScope, stableIdentity, round, maxAttempts)));
            return ontologyRefinementRecordAttemptReservation(
                recordScope, stableIdentity, round, maxAttempts, existing.size() + 1);
          });
    }
  }

  /**
   * Idempotently attaches the verified historic task receipt to one already-occupied stable record
   * round. This is an append-only sidecar migration: it never rewrites the v1 attempt event and
   * refuses to guess an origin for a pre-existing occupied slot.
   */
  public ObjectNode seedOntologyRefinementHistoricalRecordAttempt(
      String stableIdentity,
      int round,
      int maxAttempts,
      String historicalRunId,
      String taskKey,
      String inputFingerprint) {
    return seedOntologyRefinementHistoricalRecordAttemptInternal(stableIdentity, round, maxAttempts,
        historicalRunId, taskKey, inputFingerprint, false);
  }

  /** Native history may never assign an origin to an already occupied unknown round. */
  public ObjectNode seedOntologyNativeHistoricalRecordAttempt(
      String stableIdentity, int round, String historicalRunId, String taskKey, String inputFingerprint) {
    return seedOntologyRefinementHistoricalRecordAttemptInternal(stableIdentity, round, 3,
        historicalRunId, taskKey, inputFingerprint, true);
  }

  private ObjectNode seedOntologyRefinementHistoricalRecordAttemptInternal(
      String stableIdentity, int round, int maxAttempts, String historicalRunId, String taskKey,
      String inputFingerprint, boolean requireKnownOrigins) {
    requireOntologyRefinementStableIdentity(stableIdentity);
    requireOntologyRefinementOrigin(round, maxAttempts, historicalRunId, taskKey, inputFingerprint);
    String recordScope = stableIdentity;
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path planDirectory = createOntologyRefinementPlanDirectory(recordScope);
      return withOntologyRefinementPlanLock(
          planDirectory,
          () -> {
            Path attempts =
                childDirectory(planDirectory, ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_DIRECTORY);
            Map<Integer, ObjectNode> existing =
                readOntologyRefinementRecordAttempts(
                    attempts, recordScope, stableIdentity, maxAttempts);
            if (requireKnownOrigins) {
              Path knownOrigins = childDirectory(planDirectory, ONTOLOGY_REFINEMENT_RECORD_ORIGINS_DIRECTORY);
              Map<Integer, ObjectNode> known = readOntologyRefinementRecordOrigins(
                  knownOrigins, recordScope, stableIdentity, maxAttempts);
              if (!existing.keySet().equals(known.keySet()))
                throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
              for (int i = 1; i <= existing.size(); i++)
                if (!existing.containsKey(i)) throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
              if (!existing.containsKey(round) && round != existing.size() + 1)
                throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
            }
            if (!existing.containsKey(round)) {
              if (existing.size() >= maxAttempts) {
                throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_EXHAUSTED", null);
              }
              writeIdempotently(
                  attempts.resolve(stableIdentity + "-" + round + ".json"),
                  canonicalJson.encodeCanonical(
                      ontologyRefinementRecordAttemptEvent(
                          recordScope, stableIdentity, round, maxAttempts)));
              existing =
                  readOntologyRefinementRecordAttempts(
                      attempts, recordScope, stableIdentity, maxAttempts);
            }
            Path origins =
                childDirectory(planDirectory, ONTOLOGY_REFINEMENT_RECORD_ORIGINS_DIRECTORY);
            Map<Integer, ObjectNode> priorOrigins =
                readOntologyRefinementRecordOrigins(
                    origins, recordScope, stableIdentity, maxAttempts);
            ObjectNode origin =
                ontologyRefinementRecordOrigin(
                    recordScope, stableIdentity, round, historicalRunId, taskKey, inputFingerprint);
            ObjectNode prior = priorOrigins.get(round);
            if (prior != null
                && !canonicalJson
                    .encodeCanonical(prior)
                    .equals(canonicalJson.encodeCanonical(origin))) {
              throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
            }
            writeIdempotently(
                origins.resolve(stableIdentity + "-" + round + ".json"),
                canonicalJson.encodeCanonical(origin));
            return ontologyRefinementRecordAttemptReservation(
                recordScope, stableIdentity, round, maxAttempts, existing.size());
          });
    }
  }

  /**
   * Reopens the immutable stable-record ledger without creating a reservation or a journal event.
   * This is intentionally independent of a currently selected plan so omitting old history from a
   * later policy cannot reset the three-round correction ceiling.
   */
  public ObjectNode ontologyRefinementRecordAttemptSnapshot(
      String stableIdentity, int maxAttempts) {
    requireOntologyRefinementStableIdentity(stableIdentity);
    if (maxAttempts < 1 || maxAttempts > 3) {
      throw new IllegalArgumentException("ontology refinement record attempt limit is invalid");
    }
    String recordScope = stableIdentity;
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Optional<Path> existing = existingOntologyRefinementPlanDirectory(recordScope);
      if (existing.isEmpty()) {
        return ontologyRefinementRecordAttemptSnapshot(
            recordScope, stableIdentity, maxAttempts, Map.of());
      }
      return withOntologyRefinementPlanLock(
          existing.get(),
          () -> {
            Path attempts = existing.get().resolve(ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_DIRECTORY);
            if (guardedExistingDirectory(attempts).isEmpty()) {
              throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_INVALID", null);
            }
            return ontologyRefinementRecordAttemptSnapshot(
                recordScope,
                stableIdentity,
                maxAttempts,
                readOntologyRefinementRecordAttempts(
                    attempts, recordScope, stableIdentity, maxAttempts));
          });
    }
  }

  /**
   * Reopens one immutable origin sidecar. A missing origin is meaningful for an old v1 occupied
   * attempt: callers must fail closed instead of reconstructing it from a task name.
   */
  public Optional<ObjectNode> ontologyRefinementRecordAttemptOrigin(
      String stableIdentity, int round, int maxAttempts) {
    requireOntologyRefinementStableIdentity(stableIdentity);
    if (round < 1 || round > maxAttempts || maxAttempts < 1 || maxAttempts > 3) {
      throw new IllegalArgumentException("ontology refinement record attempt is invalid");
    }
    String recordScope = stableIdentity;
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Optional<Path> existing = existingOntologyRefinementPlanDirectory(recordScope);
      if (existing.isEmpty()) {
        return Optional.empty();
      }
      return withOntologyRefinementPlanLock(
          existing.get(),
          () -> {
            Path attempts = existing.get().resolve(ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_DIRECTORY);
            Path origins = existing.get().resolve(ONTOLOGY_REFINEMENT_RECORD_ORIGINS_DIRECTORY);
            if (guardedExistingDirectory(attempts).isEmpty()) {
              throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_INVALID", null);
            }
            Map<Integer, ObjectNode> occupied =
                readOntologyRefinementRecordAttempts(
                    attempts, recordScope, stableIdentity, maxAttempts);
            if (!occupied.containsKey(round) || guardedExistingDirectory(origins).isEmpty()) {
              return Optional.empty();
            }
            ObjectNode origin =
                readOntologyRefinementRecordOrigins(
                        origins, recordScope, stableIdentity, maxAttempts)
                    .get(round);
            return origin == null ? Optional.empty() : Optional.of(origin.deepCopy());
          });
    }
  }

  /**
   * Reserves one fresh correction start at the Provider boundary. The parent 400/6 budget and
   * stable three-round ledger are admitted while holding the existing process monitor and both
   * immutable file locks; an exact reuse never reaches this method.
   */
  public ObjectNode reserveOntologyRefinementRecordStart(
      String planId,
      String stableIdentity,
      int round,
      String requestKey,
      String taskKey,
      String inputFingerprint,
      int maxStarts,
      int maxConcurrency) {
    requireOntologyRefinementPlanId(planId);
    requireOntologyRefinementStableIdentity(stableIdentity);
    requireOntologyRefinementRequestKey(requestKey);
    requireOntologyRefinementOrigin(round, 3, runId, taskKey, inputFingerprint);
    requireOntologyRefinementLimits(maxStarts, maxConcurrency);
    if (round < 1 || round > 3) {
      throw new IllegalArgumentException("ontology refinement record attempt is invalid");
    }
    String planDigest = ontologyRefinementPlanDigest(planId);
    String recordScope = stableIdentity;
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path parentDirectory = createOntologyRefinementPlanDirectory(planDigest);
      Path recordDirectory = createOntologyRefinementPlanDirectory(recordScope);
      return withOntologyRefinementPlanLock(
          parentDirectory,
          () ->
              withOntologyRefinementPlanLock(
                  recordDirectory,
                  () -> {
                    OntologyRefinementBudgetLimits limits =
                        installOrReadOntologyRefinementLimits(
                            parentDirectory, planDigest, maxStarts, maxConcurrency);
                    OntologyRefinementBudgetState parent =
                        readOntologyRefinementBudgetState(parentDirectory, planDigest, limits);
                    Path attempts =
                        childDirectory(
                            recordDirectory, ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_DIRECTORY);
                    Path origins =
                        childDirectory(
                            recordDirectory, ONTOLOGY_REFINEMENT_RECORD_ORIGINS_DIRECTORY);
                    Map<Integer, ObjectNode> existing =
                        readOntologyRefinementRecordAttempts(
                            attempts, recordScope, stableIdentity, 3);
                    Map<Integer, ObjectNode> existingOrigins =
                        readOntologyRefinementRecordOrigins(
                            origins, recordScope, stableIdentity, 3);
                    if (parent.reservations().containsKey(requestKey)) {
                      throw failure("ONTOLOGY_REFINEMENT_BUDGET_REQUEST_ALREADY_RESERVED", null);
                    }
                    if (parent.usedStarts() >= limits.maxStarts()) {
                      throw failure("ONTOLOGY_REFINEMENT_BUDGET_EXHAUSTED", null);
                    }
                    if (parent.inFlight() >= limits.maxConcurrency()) {
                      throw failure("ONTOLOGY_REFINEMENT_BUDGET_CONCURRENCY_EXHAUSTED", null);
                    }
                    if (existing.containsKey(round)) {
                      throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_ALREADY_RESERVED", null);
                    }
                    if (existing.size() >= 3) {
                      throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_EXHAUSTED", null);
                    }
                    if (existingOrigins.size() != existing.size()
                        || !existing.keySet().equals(existingOrigins.keySet())) {
                      throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
                    }
                    writeIdempotently(
                        attempts.resolve(stableIdentity + "-" + round + ".json"),
                        canonicalJson.encodeCanonical(
                            ontologyRefinementRecordAttemptEvent(
                                recordScope, stableIdentity, round, 3)));
                    writeIdempotently(
                        origins.resolve(stableIdentity + "-" + round + ".json"),
                        canonicalJson.encodeCanonical(
                            ontologyRefinementRecordOrigin(
                                recordScope,
                                stableIdentity,
                                round,
                                runId,
                                taskKey,
                                inputFingerprint)));
                    int startNumber = parent.usedStarts() + 1;
                    writeIdempotently(
                        parentDirectory
                            .resolve(ONTOLOGY_REFINEMENT_BUDGET_STARTS_DIRECTORY)
                            .resolve(requestKey + ".json"),
                        canonicalJson.encodeCanonical(
                            ontologyRefinementStartEvent(planDigest, requestKey, startNumber)));
                    return ontologyRefinementReservation(
                        planDigest,
                        requestKey,
                        startNumber,
                        limits,
                        parent.usedStarts() + 1,
                        parent.inFlight() + 1);
                  }));
    }
  }

  private void writeOntologyObject(String jobKey, String name, ObjectNode value) {
    requireJobKey(jobKey);
    ontologyFile(name);
    writeIdempotently(
        ontologyDirectory(jobKey).resolve(name),
        canonicalJson.encodeCanonical(Objects.requireNonNull(value, "ontology record")));
  }

  private Optional<ObjectNode> readOntologyObject(String jobKey, String name) {
    requireJobKey(jobKey);
    ontologyFile(name);
    return readResult(jobKey, name).map(ObjectNode::deepCopy);
  }

  private Optional<ObjectNode> readOntologyObject(
      AnalysisRunId selectedRunId, String jobKey, String name) {
    Objects.requireNonNull(selectedRunId, "prior analysis run ID");
    requireJobKey(jobKey);
    ontologyFile(name);
    String selectedRunDirectory = runDirectoryName(selectedRunId);
    Path jobDirectory =
        journalDirectory
            .resolve("model-jobs")
            .resolve(selectedRunDirectory)
            .resolve(phase)
            .resolve(jobKey);
    if (guardedExistingDirectory(jobDirectory).isEmpty()) {
      return Optional.empty();
    }
    return readResult(selectedRunDirectory, jobKey, name).map(ObjectNode::deepCopy);
  }

  private Path ontologyDirectory(String jobKey) {
    return childDirectory(
        childDirectory(
            childDirectory(childDirectory(journalDirectory, "model-jobs"), runDirectoryName),
            phase),
        jobKey);
  }

  private static String runDirectoryName(AnalysisRunId runId) {
    return runId.value().substring("analysis-run:".length());
  }

  private static void ontologyFile(String name) {
    if (!ONTOLOGY_FILES.contains(name))
      throw new IllegalArgumentException("ontology journal file is invalid");
  }

  /** Reads one immutable Activity reading plan without treating it as a reviewed result. */
  public Optional<ObjectNode> readActivityReadingPlan(String jobKey) {
    requireJobKey(jobKey);
    return readResult(jobKey, "decision-result.json");
  }

  /** Reopens this selected batch's reviewed results in stable job order. */
  public List<ObjectNode> listReviewedResults() {
    try {
      List<ObjectNode> results = new ArrayList<>();
      for (Path job : listJobDirectories()) {
        String jobKey =
            Objects.requireNonNull(job.getFileName(), "model job directory name").toString();
        readReviewedResult(jobKey).ifPresent(results::add);
      }
      return List.copyOf(results);
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (RuntimeException invalid) {
      throw failure("MODEL_JOB_RESULT_INVALID", invalid);
    }
  }

  /** Reads one selected batch's reviewed result through the guarded exact job directory. */
  public Optional<ObjectNode> readReviewedResult(String jobKey) {
    requireJobKey(jobKey);
    Path jobDirectory =
        journalDirectory
            .resolve("model-jobs")
            .resolve(runDirectoryName)
            .resolve(phase)
            .resolve(jobKey);
    if (guardedExistingDirectory(jobDirectory).isEmpty()) {
      return Optional.empty();
    }
    return readResult(jobKey, "reviewed-result.json")
        .map(value -> requireReviewedResult(value, jobKey));
  }

  /** Reopens this batch's saved terminal failures in stable job order. */
  public List<ObjectNode> listTerminalFailures() {
    try {
      List<ObjectNode> failures = new ArrayList<>();
      for (Path job : listJobDirectories()) {
        String jobKey =
            Objects.requireNonNull(job.getFileName(), "model job directory name").toString();
        readTerminalFailure(jobKey)
            .ifPresent(
                value -> {
                  if (!runId.equals(text(value, "runId"))
                      || !jobKey.equals(text(value, "jobKey"))) {
                    throw failure("MODEL_JOB_RESULT_INVALID", null);
                  }
                  failures.add(value.deepCopy());
                });
      }
      return List.copyOf(failures);
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (RuntimeException invalid) {
      throw failure("MODEL_JOB_RESULT_INVALID", invalid);
    }
  }

  /** A private-journal job identity; it carries no task contents or authentication claim. */
  public record OntologyRefinementJobIdentity(AnalysisRunId runId, String jobKey) {
    public OntologyRefinementJobIdentity {
      Objects.requireNonNull(runId, "runId");
      requireJobKey(jobKey);
    }
  }

  /** Lists guarded refinement job identities across runs without creating directories or reading jobs. */
  public List<OntologyRefinementJobIdentity> listOntologyRefinementJobIdentities() {
    Path root = journalDirectory.resolve("model-jobs");
    try {
      if (guardedExistingDirectory(root).isEmpty()) return List.of();
      List<OntologyRefinementJobIdentity> result = new ArrayList<>();
      try (var children = Files.list(root)) {
        for (Path run : children.sorted(Comparator.comparing(Path::toString)).toList()) {
          if (Files.isSymbolicLink(run) || !Files.isDirectory(run, LinkOption.NOFOLLOW_LINKS))
            throw failure("MODEL_JOB_RESULT_INVALID", null);
          String directory = Objects.requireNonNull(run.getFileName()).toString();
          AnalysisRunId runId = AnalysisRunId.parse("analysis-run:" + directory);
          for (Path job : listJobDirectories(directory, "ontology-refinement"))
            result.add(new OntologyRefinementJobIdentity(runId, job.getFileName().toString()));
        }
      }
      return List.copyOf(result);
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("MODEL_JOB_RESULT_INVALID", invalid);
    }
  }

  /** Lists this selected phase's immediate job directories through the same guarded boundary. */
  private List<Path> listJobDirectories() {
    return listJobDirectories(runDirectoryName, phase);
  }

  private List<Path> listJobDirectories(String selectedRunDirectory, String selectedPhase) {
    Path phaseDirectory =
        journalDirectory.resolve("model-jobs").resolve(selectedRunDirectory).resolve(selectedPhase);
    try {
      if (guardedExistingDirectory(phaseDirectory).isEmpty()) {
        return List.of();
      }
      try (var children = Files.list(phaseDirectory)) {
        List<Path> jobs = children.sorted(Comparator.comparing(Path::toString)).toList();
        for (Path job : jobs) {
          if (Files.isSymbolicLink(job) || !Files.isDirectory(job, LinkOption.NOFOLLOW_LINKS)) {
            throw failure("MODEL_JOB_RESULT_INVALID", null);
          }
          requireJobKey(
              Objects.requireNonNull(job.getFileName(), "model job directory name").toString());
        }
        return jobs;
      }
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("MODEL_JOB_RESULT_INVALID", invalid);
    }
  }

  /** Requires each existing directory under the inspected journal root to be a real directory. */
  private Optional<Path> guardedExistingDirectory(Path directory) {
    try {
      Path part = directory;
      while (part != null && !part.equals(journalDirectory)) {
        if (!Files.exists(part, LinkOption.NOFOLLOW_LINKS)) {
          return Optional.empty();
        }
        if (Files.isSymbolicLink(part) || !Files.isDirectory(part, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("MODEL_JOB_RESULT_INVALID", null);
        }
        part = part.getParent();
      }
      if (part == null) {
        throw failure("MODEL_JOB_RESULT_INVALID", null);
      }
      return Optional.of(directory);
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (RuntimeException invalid) {
      throw failure("MODEL_JOB_RESULT_INVALID", invalid);
    }
  }

  private ObjectNode requireReviewedResult(ObjectNode value, String jobKey) {
    if (!runId.equals(text(value, "runId"))
        || !phase.equals(text(value, "phase"))
        || !jobKey.equals(text(value, "jobKey"))) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
    return value.deepCopy();
  }

  /** Installs one immutable Activity stage-attempt event at its actual occurrence. */
  public void writeStageAttemptRecord(
      String jobKey, String stageKey, int attemptOrdinal, String recordName, ObjectNode record) {
    requireJobKey(jobKey);
    requireStageKey(stageKey);
    requireAttemptOrdinal(attemptOrdinal);
    requireAttemptRecordName(recordName);
    ImmutableBytes bytes =
        canonicalJson.encodeCanonical(Objects.requireNonNull(record, "stage record"));
    Path attempt = childDirectory(stageDirectory(jobKey, stageKey), "attempt-" + attemptOrdinal);
    writeIdempotently(attempt.resolve(recordName + ".json"), bytes);
  }

  /**
   * Reads a previously installed attempt event without accepting symlinks or noncanonical bytes.
   */
  public Optional<ObjectNode> readStageAttemptRecord(
      String jobKey, String stageKey, int attemptOrdinal, String recordName) {
    requireJobKey(jobKey);
    requireStageKey(stageKey);
    requireAttemptOrdinal(attemptOrdinal);
    requireAttemptRecordName(recordName);
    return readStageFile(jobKey, stageKey, "attempt-" + attemptOrdinal, recordName + ".json");
  }

  /** Saves the sole verified success index for a stage; incomplete attempts never create it. */
  public void writeStageSuccess(String jobKey, String stageKey, ObjectNode success) {
    requireJobKey(jobKey);
    requireStageKey(stageKey);
    writeIdempotently(
        stageDirectory(jobKey, stageKey).resolve("success.json"),
        canonicalJson.encodeCanonical(Objects.requireNonNull(success, "stage success")));
  }

  public Optional<ObjectNode> readStageSuccess(String jobKey, String stageKey) {
    requireJobKey(jobKey);
    requireStageKey(stageKey);
    return readStageFile(jobKey, stageKey, "success.json");
  }

  /**
   * Reads one complete v1/v2 reading decision when its actual input and provider identity match.
   */
  public Optional<ObjectNode> readCompletedDecision(
      String jobKey,
      String inputFingerprint,
      String expectedQuotaScope,
      ModelRuntimeIdentityV1 expectedRuntimeIdentity) {
    requireJobKey(jobKey);
    requireFingerprint(inputFingerprint);
    requireQuotaScope(expectedQuotaScope);
    Objects.requireNonNull(expectedRuntimeIdentity, "expected model runtime identity");
    ObjectNode value = readResult(jobKey, "decision-result.json").orElse(null);
    if (value == null || !terminalStatus(value)) {
      return Optional.empty();
    }
    requireDecision(value, jobKey);
    if (!inputFingerprint.equals(text(value, "inputFingerprint"))
        || !expectedQuotaScope.equals(text(value, "quotaScope"))
        || !runtimeIdentity(value.path("runtimeIdentity")).equals(expectedRuntimeIdentity)) {
      return Optional.empty();
    }
    return Optional.of(value.deepCopy());
  }

  /**
   * Reopens a completed legacy catalog pair as input without applying a new reading fingerprint.
   */
  public Optional<ObjectNode> readCatalogInput(String jobKey) {
    requireJobKey(jobKey);
    ObjectNode value = readResult(jobKey, "reviewed-result.json").orElse(null);
    if (value == null || !terminalStatus(value)) {
      return Optional.empty();
    }
    requireCatalogPair(value, jobKey);
    return Optional.of(value.deepCopy());
  }

  /** Reads one complete reviewed pair when its immutable input and runtime still match. */
  public Optional<ObjectNode> readCompleted(
      String jobKey,
      String inputFingerprint,
      String expectedQuotaScope,
      ModelRuntimeIdentityV1 expectedRuntimeIdentity) {
    return readCompletedActivityResult(
        jobKey,
        inputFingerprint,
        expectedQuotaScope,
        expectedRuntimeIdentity,
        Set.of("model-job-reviewed-result-v2"));
  }

  /** Reopens a complete modern Activity result, including a reviewed multi-slice packet. */
  public Optional<ObjectNode> readCompletedActivity(
      String jobKey,
      String inputFingerprint,
      String expectedQuotaScope,
      ModelRuntimeIdentityV1 expectedRuntimeIdentity) {
    return readCompletedActivityResult(
        jobKey,
        inputFingerprint,
        expectedQuotaScope,
        expectedRuntimeIdentity,
        Set.of("model-job-reviewed-result-v4", "activity-packet-result-v1"));
  }

  /**
   * Reads an Activity packet completion claim at its exact derived job key.
   *
   * <p>Unlike the generic cache lookup, a present scoped claim cannot degrade to a cache miss when
   * its own persisted identity is corrupt. This narrow path is used only when reopening the plan
   * and stage files named by that claim.
   */
  public Optional<ObjectNode> readClaimedScopedActivity(
      String jobKey,
      String inputFingerprint,
      String expectedQuotaScope,
      ModelRuntimeIdentityV1 expectedRuntimeIdentity) {
    requireJobKey(jobKey);
    requireFingerprint(inputFingerprint);
    requireQuotaScope(expectedQuotaScope);
    Objects.requireNonNull(expectedRuntimeIdentity, "expected model runtime identity");
    ObjectNode value = readResult(jobKey, "reviewed-result.json").orElse(null);
    if (value == null || !terminalStatus(value)) {
      return Optional.empty();
    }
    if (!"activity-packet-result-v1".equals(text(value, "schemaVersion"))) {
      // This path is only used after the caller derived an oversized scoped Activity job key.
      // There is no historical alternate scoped schema at that location; a completed record with
      // another schema is therefore a corrupt claim, not an optional cache miss.
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
    requireCompleteScopedActivity(value);
    if (!runId.equals(text(value, "runId"))
        || !phase.equals(text(value, "phase"))
        || !jobKey.equals(text(value, "jobKey"))
        || !inputFingerprint.equals(text(value, "inputFingerprint"))
        || !expectedQuotaScope.equals(text(value, "quotaScope"))
        || !runtimeIdentity(value.path("runtimeIdentity")).equals(expectedRuntimeIdentity)) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
    text(value, "materialId");
    text(value, "providerBindingKey");
    return Optional.of(value.deepCopy());
  }

  private Optional<ObjectNode> readCompletedActivityResult(
      String jobKey,
      String inputFingerprint,
      String expectedQuotaScope,
      ModelRuntimeIdentityV1 expectedRuntimeIdentity,
      Set<String> allowedSchemas) {
    requireJobKey(jobKey);
    if (inputFingerprint == null || !inputFingerprint.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("model job input fingerprint is invalid");
    }
    if (expectedQuotaScope == null || expectedQuotaScope.isBlank()) {
      throw new IllegalArgumentException("expected quota scope is invalid");
    }
    Objects.requireNonNull(expectedRuntimeIdentity, "expected model runtime identity");
    Path result =
        journalDirectory
            .resolve("model-jobs")
            .resolve(runDirectoryName)
            .resolve(phase)
            .resolve(jobKey)
            .resolve("reviewed-result.json");
    try {
      if (!Files.exists(result, LinkOption.NOFOLLOW_LINKS)) {
        return Optional.empty();
      }
      if (Files.isSymbolicLink(result)
          || !Files.isRegularFile(result, LinkOption.NOFOLLOW_LINKS)
          || Files.size(result) > 32L * 1_048_576L) {
        throw failure("MODEL_JOB_RESULT_INVALID", null);
      }
      JsonNode parsed =
          canonicalJson.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(result)));
      if (!(parsed instanceof ObjectNode value)) {
        throw failure("MODEL_JOB_RESULT_INVALID", null);
      }
      JsonNode status = value.path("status");
      if (!status.isTextual()) {
        throw failure("MODEL_JOB_RESULT_INVALID", null);
      }
      if (!"COMPLETED".equals(status.textValue())) {
        return Optional.empty();
      }
      String schema = text(value, "schemaVersion");
      if (!allowedSchemas.contains(schema)
          || !inputFingerprint.equals(text(value, "inputFingerprint"))
          || !expectedQuotaScope.equals(text(value, "quotaScope"))) {
        return Optional.empty();
      }
      if (!runtimeIdentity(value.path("runtimeIdentity")).equals(expectedRuntimeIdentity)) {
        return Optional.empty();
      }
      if ("activity-packet-result-v1".equals(schema)) {
        requireCompleteScopedActivity(value);
      } else {
        requireCompletePair(value);
      }
      return Optional.of(value.deepCopy());
    } catch (IllegalStateException failure) {
      throw failure;
    } catch (IOException | RuntimeException invalid) {
      throw failure("MODEL_JOB_RESULT_INVALID", invalid);
    }
  }

  private static void requireCompleteScopedActivity(ObjectNode value) {
    if (!"activity-reading-plan-slices-v1".equals(text(value, "pipeline"))
        || !"decision-result.json".equals(text(value, "readingPlan"))
        || !value.path("reviewedActivities").isArray()
        || !value.path("coverage").isArray()
        || !value.path("unexplainedActivityEntries").isArray()) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
  }

  private static void requireCompletePair(ObjectNode value) {
    Set<String> fields = new java.util.HashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    if (!fields.containsAll(
            Set.of(
                "schemaVersion",
                "status",
                "inputFingerprint",
                "providerBindingKey",
                "runtimeIdentity",
                "draft",
                "review"))
        || !value.path("draft").isObject()
        || !value.path("review").isObject()) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
  }

  /** Reopens only complete candidate three-stage results; historical pairs are not triples. */
  public Optional<ObjectNode> readCompletedProcess(
      String jobKey,
      String inputFingerprint,
      String expectedQuotaScope,
      ModelRuntimeIdentityV1 expectedRuntimeIdentity) {
    requireJobKey(jobKey);
    requireFingerprint(inputFingerprint);
    requireQuotaScope(expectedQuotaScope);
    Objects.requireNonNull(expectedRuntimeIdentity, "expected model runtime identity");
    ObjectNode value = readResult(jobKey, "reviewed-result.json").orElse(null);
    if (value == null || !terminalStatus(value)) return Optional.empty();
    if ("model-job-reviewed-result-v2".equals(text(value, "schemaVersion"))) {
      requireCompletePair(value);
      return Optional.empty();
    }
    if (!"model-job-reviewed-result-v3".equals(text(value, "schemaVersion"))
        || !"business-reasoning-writing-rule-review-v1".equals(text(value, "pipeline"))
        || !runId.equals(text(value, "runId"))
        || !phase.equals(text(value, "phase"))
        || !"business-process".equals(phase)
        || !jobKey.equals(text(value, "jobKey"))
        || !(value.path("draft") instanceof ObjectNode)
        || !(value.path("writing") instanceof ObjectNode)
        || !(value.path("review") instanceof ObjectNode review)
        || !(review.path("processResult") instanceof ObjectNode)
        || !(review.path("corrections") instanceof com.fasterxml.jackson.databind.node.ArrayNode)
        || !(value.path("input") instanceof ObjectNode input)
        || !(input.path("candidate") instanceof ObjectNode)
        || !(input.path("readingPacket") instanceof ObjectNode packet)
        || !"process-reading-packet-v1".equals(text(packet, "schemaVersion"))
        || !(input.path("investigationContext") instanceof ObjectNode)
        || !(input.path("readingSelections") instanceof ObjectNode)
        || !packet.equals(value.path("readingPacket"))
        || !value.path("sourceReferenceMapping").isArray()) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
    requireFingerprint(text(value, "inputFingerprint"));
    text(value, "providerBindingKey");
    requireQuotaScope(text(value, "quotaScope"));
    ModelRuntimeIdentityV1 identity = runtimeIdentity(value.path("runtimeIdentity"));
    if (!inputFingerprint.equals(text(value, "inputFingerprint"))
        || !expectedQuotaScope.equals(text(value, "quotaScope"))
        || !expectedRuntimeIdentity.equals(identity)) return Optional.empty();
    return Optional.of(value.deepCopy());
  }

  /** Opens only the local-reference three-stage contract; valid historical triples do not match. */
  public Optional<ObjectNode> readCompletedProcessV5(
      String jobKey,
      String inputFingerprint,
      String expectedQuotaScope,
      ModelRuntimeIdentityV1 expectedRuntimeIdentity) {
    requireJobKey(jobKey);
    requireFingerprint(inputFingerprint);
    requireQuotaScope(expectedQuotaScope);
    Objects.requireNonNull(expectedRuntimeIdentity, "expected model runtime identity");
    ObjectNode value = readResult(jobKey, "reviewed-result.json").orElse(null);
    if (value == null || !terminalStatus(value)) return Optional.empty();
    String version = text(value, "schemaVersion");
    if ("model-job-reviewed-result-v2".equals(version)
        || "model-job-reviewed-result-v3".equals(version)) {
      readCompletedProcess(jobKey, inputFingerprint, expectedQuotaScope, expectedRuntimeIdentity);
      return Optional.empty();
    }
    if (!"model-job-reviewed-result-v5".equals(version)
        || !"business-reasoning-writing-rule-review-v2".equals(text(value, "pipeline"))
        || !"v5".equals(text(value, "producerVersion"))
        || !"process-local-reference-map-v1".equals(text(value, "inputEncodingVersion"))
        || !runId.equals(text(value, "runId"))
        || !phase.equals(text(value, "phase"))
        || !"business-process".equals(phase)
        || !jobKey.equals(text(value, "jobKey"))
        || !(value.path("draft") instanceof ObjectNode)
        || !(value.path("writing") instanceof ObjectNode)
        || !(value.path("review") instanceof ObjectNode review)
        || !(review.path("processResult") instanceof ObjectNode)
        || !(review.path("corrections") instanceof com.fasterxml.jackson.databind.node.ArrayNode)
        || !(value.path("input") instanceof ObjectNode input)
        || !(input.path("candidate") instanceof ObjectNode)
        || !(input.path("readingPacket") instanceof ObjectNode packet)
        || !"process-reading-packet-v2".equals(text(packet, "schemaVersion"))
        || !(input.path("investigationContext") instanceof ObjectNode)
        || !(input.path("readingSelections") instanceof ObjectNode)
        || !packet.equals(value.path("readingPacket"))
        || !(value.path("localReferenceMap") instanceof ObjectNode localMap)
        || !"process-local-reference-map-v1".equals(text(localMap, "schemaVersion"))
        || !(localMap.path("activities") instanceof com.fasterxml.jackson.databind.node.ArrayNode)
        || !(localMap.path("statements") instanceof com.fasterxml.jackson.databind.node.ArrayNode)
        || !(localMap.path("sources") instanceof com.fasterxml.jackson.databind.node.ArrayNode)
        || !value.path("sourceReferenceMapping").isArray()) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
    requireFingerprint(text(value, "inputFingerprint"));
    text(value, "providerBindingKey");
    requireQuotaScope(text(value, "quotaScope"));
    ModelRuntimeIdentityV1 identity = runtimeIdentity(value.path("runtimeIdentity"));
    if (!inputFingerprint.equals(text(value, "inputFingerprint"))
        || !expectedQuotaScope.equals(text(value, "quotaScope"))
        || !expectedRuntimeIdentity.equals(identity)) return Optional.empty();
    return Optional.of(value.deepCopy());
  }

  /** Immutable mechanical binding; completeness of the entry scope is established by Runtime. */
  public static final class ReadingBudgetBinding {
    private final Path journalRoot;
    private final String cohortId;
    private final String sourceBasisSha256;
    private final List<String> entryIds;
    private final int maxStarts;
    private final int maxConcurrency;

    private ReadingBudgetBinding(
        Path root,
        String cohort,
        String source,
        List<String> entries,
        int starts,
        int concurrency) {
      journalRoot = root;
      cohortId = cohort;
      sourceBasisSha256 = source;
      entryIds = List.copyOf(entries);
      maxStarts = starts;
      maxConcurrency = concurrency;
    }

    public String cohortId() {
      return cohortId;
    }

    public String sourceBasisSha256() {
      return sourceBasisSha256;
    }

    public List<String> entryIds() {
      return entryIds;
    }

    public int maxStarts() {
      return maxStarts;
    }

    public int maxConcurrency() {
      return maxConcurrency;
    }
  }

  public ReadingBudgetBinding bindOntologyReadingBudget(
      String sourceBasisSha256,
      List<String> completeGeneratedEntryIds,
      int maxStarts,
      int cohortConcurrencyCeiling) {
    requireFingerprint(sourceBasisSha256);
    if (completeGeneratedEntryIds == null
        || completeGeneratedEntryIds.isEmpty()
        || maxStarts < 1
        || cohortConcurrencyCeiling < 1
        || cohortConcurrencyCeiling > 8
        || cohortConcurrencyCeiling > maxStarts) {
      throw new IllegalArgumentException("ontology reading budget binding is invalid");
    }
    String previous = null;
    for (String entry : completeGeneratedEntryIds) {
      if (entry == null
          || entry.isBlank()
          || (previous != null && previous.compareTo(entry) >= 0)) {
        throw new IllegalArgumentException("ontology reading entry IDs are invalid");
      }
      previous = entry;
    }
    List<String> entries = List.copyOf(completeGeneratedEntryIds);
    ObjectNode identity = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    identity.put("sourceBasisSha256", sourceBasisSha256);
    var array = identity.putArray("entryIds");
    entries.forEach(array::add);
    String cohort;
    try {
      cohort =
          java.util.HexFormat.of()
              .formatHex(
                  MessageDigest.getInstance("SHA-256")
                      .digest(canonicalJson.encodeCanonical(identity).copyToByteArray()));
    } catch (NoSuchAlgorithmException unavailable) {
      throw failure("ONTOLOGY_READING_BUDGET_HASH_UNAVAILABLE", unavailable);
    }
    return new ReadingBudgetBinding(
        journalDirectory, cohort, sourceBasisSha256, entries, maxStarts, cohortConcurrencyCeiling);
  }

  /** Builds a physical attempt identity using this store's actual run. */
  public String ontologyReadingAttemptKey(String phase, String taskKey, String inputFingerprint) {
    requireStageKey(phase);
    requireJobKey(taskKey);
    requireFingerprint(inputFingerprint);
    ObjectNode identity = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    identity.put("domain", "ontology-reading-physical-attempt-v1");
    identity.put("runId", runId);
    identity.put("phase", phase);
    identity.put("taskKey", taskKey);
    identity.put("inputFingerprint", inputFingerprint);
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(canonicalJson.encodeCanonical(identity).copyToByteArray()));
    } catch (NoSuchAlgorithmException unavailable) {
      throw failure("ONTOLOGY_READING_BUDGET_HASH_UNAVAILABLE", unavailable);
    }
  }

  public ObjectNode reserveOntologyReadingStart(ReadingBudgetBinding binding, String requestKey) {
    return reserveOntologyReadingStart(binding, requestKey, requestKey);
  }

  public ObjectNode reserveOntologyReadingStart(
      ReadingBudgetBinding binding, String requestKey, String logicalRequestKey) {
    requireReadingBinding(binding);
    requireOntologyRefinementRequestKey(requestKey);
    requireOntologyRefinementRequestKey(logicalRequestKey);
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path directory = createReadingBudgetDirectory(binding);
      return withReadingBudgetLock(
          directory,
          () -> {
            ReadingBudgetState state = readReadingBudget(directory, binding);
            requireReadingCapacity(binding, state, requestKey, logicalRequestKey);
            return writeReadingReservation(
                directory, binding, state, requestKey, logicalRequestKey);
          });
    }
  }

  public void observeOntologyReadingStart(ReadingBudgetBinding binding, String requestKey) {
    readingTerminalEvent(binding, requestKey, "observed", "ontology-reading-observed-v2");
  }

  public void finishOntologyReadingStart(
      ReadingBudgetBinding binding, String requestKey, boolean requestEnded) {
    if (!requestEnded) {
      throw new IllegalArgumentException("ontology reading request has not ended");
    }
    readingTerminalEvent(binding, requestKey, "finished", "ontology-reading-finished-v2");
  }

  public ObjectNode ontologyReadingBudget(ReadingBudgetBinding binding) {
    requireReadingBinding(binding);
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path directory = createReadingBudgetDirectory(binding);
      return withReadingBudgetLock(
          directory, () -> readingSnapshot(binding, readReadingBudget(directory, binding)));
    }
  }

  /** Verifies one completed native non-correction job without creating ledger entries. */
  public void verifyCompletedOntologyReadingStart(
      ReadingBudgetBinding binding, String taskKey, String inputFingerprint) {
    requireReadingBinding(binding);
    requireJobKey(taskKey);
    requireFingerprint(inputFingerprint);
    String requestKey = ontologyReadingAttemptKey("ontology-refinement", taskKey, inputFingerprint);
    ObjectNode logical = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    logical.put("domain", "ontology-reading-refinement-logical-task-v1");
    logical.put("taskKey", taskKey);
    String logicalKey;
    try {
      logicalKey = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(canonicalJson.encodeCanonical(logical).copyToByteArray()));
    } catch (NoSuchAlgorithmException unavailable) {
      throw failure("ONTOLOGY_READING_BUDGET_HASH_UNAVAILABLE", unavailable);
    }
    Path root = journalDirectory.resolve("ontology-reading-budgets-v2");
    if (guardedExistingDirectory(root).isEmpty()) throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
    Path directory = root.resolve(binding.cohortId);
    if (guardedExistingDirectory(directory).isEmpty()) throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
    validateReadingDirectory(directory, true);
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      withReadingBudgetLock(directory, () -> {
        ReadingBudgetState state = readReadingBudget(directory, binding);
        if (!state.reservations().containsKey(requestKey)
            || !logicalKey.equals(state.logicalRequests().get(requestKey))
            || !state.observed().contains(requestKey) || !state.finished().contains(requestKey))
          throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
        return null;
      });
    }
  }

  /** Verifies the exact completed native correction reservation without creating ledger entries. */
  public void verifyCompletedOntologyReadingRecordStart(
      ReadingBudgetBinding binding, String stableIdentity, String requestKey) {
    requireReadingBinding(binding);
    requireOntologyRefinementStableIdentity(stableIdentity);
    requireOntologyRefinementRequestKey(requestKey);
    ObjectNode logical = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    logical.put("domain", "ontology-reading-record-logical-task-v1");
    logical.put("stableIdentity", stableIdentity);
    String logicalKey;
    try {
      logicalKey = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(canonicalJson.encodeCanonical(logical).copyToByteArray()));
    } catch (NoSuchAlgorithmException unavailable) {
      throw failure("ONTOLOGY_READING_BUDGET_HASH_UNAVAILABLE", unavailable);
    }
    Path root = journalDirectory.resolve("ontology-reading-budgets-v2");
    if (guardedExistingDirectory(root).isEmpty()) throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
    Path directory = root.resolve(binding.cohortId);
    if (guardedExistingDirectory(directory).isEmpty()) throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
    validateReadingDirectory(directory, true);
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      withReadingBudgetLock(directory, () -> {
        ReadingBudgetState state = readReadingBudget(directory, binding);
        if (!state.reservations().containsKey(requestKey)
            || !logicalKey.equals(state.logicalRequests().get(requestKey))
            || !state.observed().contains(requestKey) || !state.finished().contains(requestKey))
          throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
        return null;
      });
    }
  }

  /** Pins the first authenticated native source receipt and derived identity for one record. */
  public void bindOntologyNativeRecordCorrectionAnchor(
      ReadingBudgetBinding binding, String sourceBasisSha256, String originalTaskRef,
      String category, String path, String originalSourceReceiptSha256, String stableIdentity) {
    requireReadingBinding(binding);
    requireFingerprint(sourceBasisSha256);
    requireFingerprint(originalSourceReceiptSha256);
    requireOntologyRefinementStableIdentity(stableIdentity);
    if (!sourceBasisSha256.equals(binding.sourceBasisSha256())
        || originalTaskRef == null || originalTaskRef.isBlank()
        || category == null || category.isBlank() || path == null || !path.startsWith("/"))
      throw failure("ONTOLOGY_NATIVE_RECORD_ANCHOR_INVALID", null);
    ObjectNode key = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    key.put("domain", "ontology-native-record-anchor-key-v1");
    key.put("sourceBasisSha256", sourceBasisSha256);
    key.put("taskRef", originalTaskRef);
    key.put("category", category);
    key.put("path", path);
    String anchorKey;
    try {
      anchorKey = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(canonicalJson.encodeCanonical(key).copyToByteArray()));
    } catch (NoSuchAlgorithmException unavailable) {
      throw failure("ONTOLOGY_READING_BUDGET_HASH_UNAVAILABLE", unavailable);
    }
    ObjectNode pin = key.deepCopy();
    pin.put("originalSourceReceiptSha256", originalSourceReceiptSha256);
    pin.put("stableIdentity", stableIdentity);
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path directory = createReadingBudgetDirectory(binding);
      withReadingBudgetLock(directory, () -> {
        readReadingBudget(directory, binding);
        Path anchors = childDirectory(journalDirectory, "ontology-native-record-anchors-v1");
        writeIdempotently(anchors.resolve(anchorKey + ".json"), canonicalJson.encodeCanonical(pin));
        return null;
      });
    }
  }

  /** Read-only verification of the already pinned native correction anchor. */
  public void verifyOntologyNativeRecordCorrectionAnchor(
      String sourceBasisSha256, String originalTaskRef, String category, String path,
      String originalSourceReceiptSha256, String stableIdentity) {
    requireFingerprint(sourceBasisSha256);
    requireFingerprint(originalSourceReceiptSha256);
    requireOntologyRefinementStableIdentity(stableIdentity);
    if (originalTaskRef == null || originalTaskRef.isBlank() || category == null || category.isBlank()
        || path == null || !path.startsWith("/")) throw failure("ONTOLOGY_NATIVE_RECORD_ANCHOR_INVALID", null);
    ObjectNode key = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    key.put("domain", "ontology-native-record-anchor-key-v1");
    key.put("sourceBasisSha256", sourceBasisSha256);
    key.put("taskRef", originalTaskRef);
    key.put("category", category);
    key.put("path", path);
    String anchorKey;
    try {
      anchorKey = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(canonicalJson.encodeCanonical(key).copyToByteArray()));
    } catch (NoSuchAlgorithmException unavailable) {
      throw failure("ONTOLOGY_READING_BUDGET_HASH_UNAVAILABLE", unavailable);
    }
    ObjectNode expected = key.deepCopy();
    expected.put("originalSourceReceiptSha256", originalSourceReceiptSha256);
    expected.put("stableIdentity", stableIdentity);
    Path directory = journalDirectory.resolve("ontology-native-record-anchors-v1");
    if (guardedExistingDirectory(directory).isEmpty()
        || !canonicalJson.encodeCanonical(expected).equals(canonicalJson.encodeCanonical(
            readOntologyRefinementBudgetObject(directory.resolve(anchorKey + ".json"))))) {
      throw failure("ONTOLOGY_NATIVE_RECORD_ANCHOR_INVALID", null);
    }
  }

  public ObjectNode reserveOntologyReadingRecordStart(
      ReadingBudgetBinding binding,
      String stableIdentity,
      int round,
      String requestKey,
      String taskKey,
      String inputFingerprint) {
    if (round < 1) throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
    return reserveOntologyReadingRecordStartInternal(binding, stableIdentity, round, requestKey, taskKey, inputFingerprint);
  }

  /** Selects the next contiguous correction round under the same locks as the reservation. */
  public ObjectNode reserveNextOntologyReadingRecordStart(
      ReadingBudgetBinding binding, String stableIdentity, String requestKey,
      String taskKey, String inputFingerprint) {
    return reserveOntologyReadingRecordStartInternal(binding, stableIdentity, 0, requestKey, taskKey, inputFingerprint);
  }

  private ObjectNode reserveOntologyReadingRecordStartInternal(
      ReadingBudgetBinding binding, String stableIdentity, int requestedRound, String requestKey,
      String taskKey, String inputFingerprint) {
    requireReadingBinding(binding);
    requireOntologyRefinementStableIdentity(stableIdentity);
    requireOntologyRefinementRequestKey(requestKey);
    requireOntologyRefinementOrigin(Math.max(1, requestedRound), 3, runId, taskKey, inputFingerprint);
    ObjectNode logicalIdentity =
        com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    logicalIdentity.put("domain", "ontology-reading-record-logical-task-v1");
    logicalIdentity.put("stableIdentity", stableIdentity);
    String logicalRequestKey;
    try {
      logicalRequestKey =
          java.util.HexFormat.of()
              .formatHex(
                  MessageDigest.getInstance("SHA-256")
                      .digest(canonicalJson.encodeCanonical(logicalIdentity).copyToByteArray()));
    } catch (NoSuchAlgorithmException unavailable) {
      throw failure("ONTOLOGY_READING_BUDGET_HASH_UNAVAILABLE", unavailable);
    }
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path directory = createReadingBudgetDirectory(binding);
      Path recordDirectory = createOntologyRefinementPlanDirectory(stableIdentity);
      return withReadingBudgetLock(
          directory,
          () ->
              withOntologyRefinementPlanLock(
                  recordDirectory,
                  () -> {
                    ReadingBudgetState state = readReadingBudget(directory, binding);
                    requireReadingCapacity(binding, state, requestKey, logicalRequestKey);
                    Path attempts =
                        childDirectory(
                            recordDirectory, ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_DIRECTORY);
                    Path origins =
                        childDirectory(
                            recordDirectory, ONTOLOGY_REFINEMENT_RECORD_ORIGINS_DIRECTORY);
                    Map<Integer, ObjectNode> existing =
                        readOntologyRefinementRecordAttempts(
                            attempts, stableIdentity, stableIdentity, 3);
                    Map<Integer, ObjectNode> existingOrigins =
                        readOntologyRefinementRecordOrigins(
                            origins, stableIdentity, stableIdentity, 3);
                    if (!existing.keySet().equals(existingOrigins.keySet())) {
                      throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
                    }
                    for (int i = 1; i <= existing.size(); i++)
                      if (!existing.containsKey(i)) throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
                    int round = requestedRound == 0 ? existing.size() + 1 : requestedRound;
                    if (round != existing.size() + 1 || existing.size() >= 3) {
                      throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_EXHAUSTED", null);
                    }
                    writeIdempotently(
                        attempts.resolve(stableIdentity + "-" + round + ".json"),
                        canonicalJson.encodeCanonical(
                            ontologyRefinementRecordAttemptEvent(
                                stableIdentity, stableIdentity, round, 3)));
                    writeIdempotently(
                        origins.resolve(stableIdentity + "-" + round + ".json"),
                        canonicalJson.encodeCanonical(
                            ontologyRefinementRecordOrigin(
                                stableIdentity,
                                stableIdentity,
                                round,
                                runId,
                                taskKey,
                                inputFingerprint)));
                    return writeReadingReservation(
                        directory, binding, state, requestKey, logicalRequestKey);
                  }));
    }
  }

  private void requireReadingBinding(ReadingBudgetBinding binding) {
    if (binding == null || !journalDirectory.equals(binding.journalRoot)) {
      throw failure("ONTOLOGY_READING_BUDGET_ROOT_MISMATCH", null);
    }
  }

  private Path createReadingBudgetDirectory(ReadingBudgetBinding binding) {
    Path root = childDirectory(journalDirectory, "ontology-reading-budgets-v2");
    validateOntologyRefinementBudgetRoot(root);
    Path directory = childDirectory(root, binding.cohortId);
    validateReadingDirectory(directory, false);
    writeIdempotently(directory.resolve("reservation.lock"), EMPTY_ONTOLOGY_REFINEMENT_LOCK);
    return directory;
  }

  private <T> T withReadingBudgetLock(
      Path directory, OntologyRefinementBudgetOperation<T> operation) {
    Path lock = directory.resolve("reservation.lock");
    try {
      validateReadingDirectory(directory, false);
      if (Files.isSymbolicLink(lock)
          || !Files.isRegularFile(lock, LinkOption.NOFOLLOW_LINKS)
          || Files.size(lock) != 0) {
        throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
      }
      try (FileChannel channel = FileChannel.open(lock, StandardOpenOption.WRITE);
          FileLock ignored = channel.lock()) {
        return operation.run();
      }
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("ONTOLOGY_READING_BUDGET_LOCK_FAILED", invalid);
    }
  }

  private void validateReadingDirectory(Path directory, boolean complete) {
    Set<String> names = new HashSet<>();
    try (var children = Files.list(directory)) {
      for (Path child : children.toList()) {
        String name = child.getFileName().toString();
        boolean isDirectory = Set.of("starts", "observed", "finished").contains(name);
        if (!names.add(name)
            || !Set.of(
                    "reservation.lock",
                    "initialization.json",
                    "limits.json",
                    "starts",
                    "observed",
                    "finished")
                .contains(name)
            || Files.isSymbolicLink(child)
            || (isDirectory
                ? !Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)
                : !Files.isRegularFile(child, LinkOption.NOFOLLOW_LINKS))) {
          throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
        }
      }
      if (complete
          && !names.containsAll(
              Set.of(
                  "reservation.lock",
                  "initialization.json",
                  "limits.json",
                  "starts",
                  "observed",
                  "finished"))) {
        throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
      }
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("ONTOLOGY_READING_BUDGET_INVALID", invalid);
    }
  }

  private ReadingBudgetState readReadingBudget(Path directory, ReadingBudgetBinding binding) {
    validateReadingDirectory(directory, false);
    Path limits = directory.resolve("limits.json");
    Path initialization = directory.resolve("initialization.json");
    if (!Files.exists(limits, LinkOption.NOFOLLOW_LINKS)) {
      if (Files.exists(initialization, LinkOption.NOFOLLOW_LINKS)) {
        throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
      }
      for (String name : List.of("starts", "observed", "finished")) {
        Path events = childDirectory(directory, name);
        if (!listOntologyRefinementBudgetEvents(events).isEmpty()) {
          throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
        }
      }
      writeIdempotently(initialization, canonicalJson.encodeCanonical(readingLimits(binding)));
      writeIdempotently(limits, canonicalJson.encodeCanonical(readingLimits(binding)));
    }
    validateReadingDirectory(directory, true);
    ObjectNode actualInitialization = readOntologyRefinementBudgetObject(initialization);
    if (!canonicalJson
        .encodeCanonical(actualInitialization)
        .equals(canonicalJson.encodeCanonical(readingLimits(binding)))) {
      throw failure("ONTOLOGY_READING_BUDGET_LIMIT_OR_IDENTITY_DRIFT", null);
    }
    ObjectNode actualLimits = readOntologyRefinementBudgetObject(limits);
    if (!canonicalJson
        .encodeCanonical(actualLimits)
        .equals(canonicalJson.encodeCanonical(readingLimits(binding)))) {
      throw failure("ONTOLOGY_READING_BUDGET_LIMIT_OR_IDENTITY_DRIFT", null);
    }
    Map<String, Integer> reservations = new HashMap<>();
    Map<String, String> logicalRequests = new HashMap<>();
    Set<Integer> numbers = new HashSet<>();
    for (Path path : listOntologyRefinementBudgetEvents(directory.resolve("starts"))) {
      String key = ontologyRefinementRequestKeyFromFile(path);
      ObjectNode event = readOntologyRefinementBudgetObject(path);
      requireOntologyRefinementBudgetFields(
          event,
          Set.of(
              "schemaVersion",
              "cohortId",
              "sourceBasisSha256",
              "requestKey",
              "logicalRequestKey",
              "startNumber"));
      requireReadingEvent(event, binding, key, "ontology-reading-start-v2");
      String logicalKey = ontologyRefinementBudgetText(event, "logicalRequestKey");
      if (!logicalKey.matches("[0-9a-f]{64}"))
        throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
      int number = ontologyRefinementBudgetInteger(event, "startNumber");
      if (number < 1
          || number > binding.maxStarts
          || !numbers.add(number)
          || reservations.put(key, number) != null) {
        throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
      }
      logicalRequests.put(key, logicalKey);
    }
    for (int i = 1; i <= reservations.size(); i++) {
      if (!numbers.contains(i)) throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
    }
    Set<String> observed =
        readReadingEvents(
            directory, binding, reservations, "observed", "ontology-reading-observed-v2");
    Set<String> finished =
        readReadingEvents(
            directory, binding, reservations, "finished", "ontology-reading-finished-v2");
    ReadingBudgetState state =
        new ReadingBudgetState(
            Map.copyOf(reservations), Map.copyOf(logicalRequests), observed, finished);
    if (state.inFlight() > binding.maxConcurrency)
      throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
    return state;
  }

  private Set<String> readReadingEvents(
      Path directory,
      ReadingBudgetBinding binding,
      Map<String, Integer> reservations,
      String name,
      String schema) {
    Set<String> result = new HashSet<>();
    for (Path path : listOntologyRefinementBudgetEvents(directory.resolve(name))) {
      String key = ontologyRefinementRequestKeyFromFile(path);
      ObjectNode event = readOntologyRefinementBudgetObject(path);
      requireOntologyRefinementBudgetFields(
          event, Set.of("schemaVersion", "cohortId", "sourceBasisSha256", "requestKey"));
      requireReadingEvent(event, binding, key, schema);
      if (!reservations.containsKey(key) || !result.add(key))
        throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
    }
    return Set.copyOf(result);
  }

  private void requireReadingEvent(
      ObjectNode event, ReadingBudgetBinding binding, String key, String schema) {
    if (!schema.equals(ontologyRefinementBudgetText(event, "schemaVersion"))
        || !binding.cohortId.equals(ontologyRefinementBudgetText(event, "cohortId"))
        || !binding.sourceBasisSha256.equals(
            ontologyRefinementBudgetText(event, "sourceBasisSha256"))
        || !key.equals(ontologyRefinementBudgetText(event, "requestKey"))) {
      throw failure("ONTOLOGY_READING_BUDGET_INVALID", null);
    }
  }

  private ObjectNode readingLimits(ReadingBudgetBinding binding) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-reading-budget-limits-v2");
    value.put("cohortId", binding.cohortId);
    value.put("sourceBasisSha256", binding.sourceBasisSha256);
    var entries = value.putArray("entryIds");
    binding.entryIds.forEach(entries::add);
    value.put("maxStarts", binding.maxStarts);
    value.put("maxConcurrency", binding.maxConcurrency);
    return value;
  }

  private ObjectNode readingEvent(ReadingBudgetBinding binding, String key, String schema) {
    ObjectNode event = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    event.put("schemaVersion", schema);
    event.put("cohortId", binding.cohortId);
    event.put("sourceBasisSha256", binding.sourceBasisSha256);
    event.put("requestKey", key);
    return event;
  }

  private void requireReadingCapacity(
      ReadingBudgetBinding binding, ReadingBudgetState state, String key, String logicalKey) {
    if (state.reservations.containsKey(key))
      throw failure("ONTOLOGY_READING_REQUEST_ALREADY_RESERVED", null);
    for (Map.Entry<String, String> entry : state.logicalRequests.entrySet()) {
      if (!state.finished.contains(entry.getKey()) && entry.getValue().equals(logicalKey)) {
        throw failure("ONTOLOGY_READING_LOGICAL_TASK_IN_FLIGHT", null);
      }
    }
    if (state.reservations.size() >= binding.maxStarts)
      throw failure("ONTOLOGY_READING_BUDGET_EXHAUSTED", null);
    if (state.inFlight() >= binding.maxConcurrency)
      throw failure("ONTOLOGY_READING_CONCURRENCY_EXHAUSTED", null);
  }

  private ObjectNode writeReadingReservation(
      Path directory,
      ReadingBudgetBinding binding,
      ReadingBudgetState state,
      String key,
      String logicalKey) {
    ObjectNode event = readingEvent(binding, key, "ontology-reading-start-v2");
    event.put("logicalRequestKey", logicalKey);
    event.put("startNumber", state.reservations.size() + 1);
    writeIdempotently(
        directory.resolve("starts").resolve(key + ".json"), canonicalJson.encodeCanonical(event));
    ObjectNode result = event.deepCopy();
    result.put("maxStarts", binding.maxStarts);
    result.put("maxConcurrency", binding.maxConcurrency);
    result.put("reservedStarts", state.reservations.size() + 1);
    result.put("inFlight", state.inFlight() + 1);
    return result;
  }

  private void readingTerminalEvent(
      ReadingBudgetBinding binding, String key, String directoryName, String schema) {
    requireReadingBinding(binding);
    requireOntologyRefinementRequestKey(key);
    synchronized (ONTOLOGY_REFINEMENT_BUDGET_MONITOR) {
      Path directory = createReadingBudgetDirectory(binding);
      withReadingBudgetLock(
          directory,
          () -> {
            ReadingBudgetState state = readReadingBudget(directory, binding);
            if (!state.reservations.containsKey(key))
              throw failure("ONTOLOGY_READING_REQUEST_UNKNOWN", null);
            writeIdempotently(
                directory.resolve(directoryName).resolve(key + ".json"),
                canonicalJson.encodeCanonical(readingEvent(binding, key, schema)));
            return null;
          });
    }
  }

  private ObjectNode readingSnapshot(ReadingBudgetBinding binding, ReadingBudgetState state) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-reading-budget-snapshot-v2");
    value.put("cohortId", binding.cohortId);
    value.put("reservedStarts", state.reservations.size());
    value.put("observedStarts", state.observed.size());
    value.put("inFlight", state.inFlight());
    value.put("maxStarts", binding.maxStarts);
    value.put("maxConcurrency", binding.maxConcurrency);
    return value;
  }

  private record ReadingBudgetState(
      Map<String, Integer> reservations,
      Map<String, String> logicalRequests,
      Set<String> observed,
      Set<String> finished) {
    int inFlight() {
      return reservations.size() - finished.size();
    }
  }

  private Path createOntologyRefinementPlanDirectory(String planDigest) {
    Path root = childDirectory(journalDirectory, ONTOLOGY_REFINEMENT_BUDGET_DIRECTORY);
    validateOntologyRefinementBudgetRoot(root);
    Path planDirectory = childDirectory(root, planDigest);
    validateOntologyRefinementPlanDirectory(planDirectory, false);
    writeIdempotently(
        planDirectory.resolve(ONTOLOGY_REFINEMENT_BUDGET_LOCK_FILE),
        EMPTY_ONTOLOGY_REFINEMENT_LOCK);
    validateOntologyRefinementPlanDirectory(planDirectory, false);
    return planDirectory;
  }

  private Optional<Path> existingOntologyRefinementPlanDirectory(String planDigest) {
    Path root = journalDirectory.resolve(ONTOLOGY_REFINEMENT_BUDGET_DIRECTORY);
    if (guardedExistingDirectory(root).isEmpty()) {
      return Optional.empty();
    }
    validateOntologyRefinementBudgetRoot(root);
    Path planDirectory = root.resolve(planDigest);
    if (guardedExistingDirectory(planDirectory).isEmpty()) {
      return Optional.empty();
    }
    validateOntologyRefinementPlanDirectory(planDirectory, false);
    return Optional.of(planDirectory);
  }

  private <T> T withOntologyRefinementPlanLock(
      Path planDirectory, OntologyRefinementBudgetOperation<T> operation) {
    Path lock = planDirectory.resolve(ONTOLOGY_REFINEMENT_BUDGET_LOCK_FILE);
    try {
      validateOntologyRefinementPlanDirectory(planDirectory, false);
      if (!Files.isRegularFile(lock, LinkOption.NOFOLLOW_LINKS)
          || Files.isSymbolicLink(lock)
          || Files.size(lock) != 0) {
        throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
      }
      try (FileChannel channel = FileChannel.open(lock, StandardOpenOption.WRITE);
          FileLock ignored = channel.lock()) {
        return operation.run();
      }
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_LOCK_FAILED", invalid);
    }
  }

  private OntologyRefinementBudgetLimits installOrReadOntologyRefinementLimits(
      Path planDirectory, String planDigest, int maxStarts, int maxConcurrency) {
    validateOntologyRefinementPlanDirectory(planDirectory, false);
    Path starts = childDirectory(planDirectory, ONTOLOGY_REFINEMENT_BUDGET_STARTS_DIRECTORY);
    Path finished = childDirectory(planDirectory, ONTOLOGY_REFINEMENT_BUDGET_FINISHED_DIRECTORY);
    Path limitsFile = planDirectory.resolve(ONTOLOGY_REFINEMENT_BUDGET_LIMITS_FILE);
    OntologyRefinementBudgetLimits limits;
    if (Files.exists(limitsFile, LinkOption.NOFOLLOW_LINKS)) {
      limits = readOntologyRefinementLimits(planDirectory, planDigest);
    } else {
      writeIdempotently(
          limitsFile,
          canonicalJson.encodeCanonical(
              ontologyRefinementLimitsEvent(planDigest, maxStarts, maxConcurrency)));
      limits = new OntologyRefinementBudgetLimits(maxStarts, maxConcurrency);
    }
    if (limits.maxStarts() != maxStarts || limits.maxConcurrency() != maxConcurrency) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_LIMIT_DRIFT", null);
    }
    if (!Files.isDirectory(starts, LinkOption.NOFOLLOW_LINKS)
        || !Files.isDirectory(finished, LinkOption.NOFOLLOW_LINKS)) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
    }
    validateOntologyRefinementPlanDirectory(planDirectory, true);
    return limits;
  }

  private OntologyRefinementBudgetLimits readOntologyRefinementLimits(
      Path planDirectory, String planDigest) {
    validateOntologyRefinementPlanDirectory(planDirectory, true);
    ObjectNode value =
        readOntologyRefinementBudgetObject(
            planDirectory.resolve(ONTOLOGY_REFINEMENT_BUDGET_LIMITS_FILE));
    requireOntologyRefinementBudgetFields(
        value, Set.of("schemaVersion", "planIdSha256", "maxStarts", "maxConcurrency"));
    if (!ONTOLOGY_REFINEMENT_BUDGET_SCHEMA.equals(
            ontologyRefinementBudgetText(value, "schemaVersion"))
        || !planDigest.equals(ontologyRefinementBudgetText(value, "planIdSha256"))) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
    }
    int maxStarts = ontologyRefinementBudgetInteger(value, "maxStarts");
    int maxConcurrency = ontologyRefinementBudgetInteger(value, "maxConcurrency");
    requireOntologyRefinementLimits(maxStarts, maxConcurrency);
    return new OntologyRefinementBudgetLimits(maxStarts, maxConcurrency);
  }

  private OntologyRefinementBudgetState readOntologyRefinementBudgetState(
      Path planDirectory, String planDigest, OntologyRefinementBudgetLimits limits) {
    validateOntologyRefinementPlanDirectory(planDirectory, true);
    Map<String, Integer> reservations = new HashMap<>();
    Set<Integer> startNumbers = new HashSet<>();
    for (Path start :
        listOntologyRefinementBudgetEvents(
            planDirectory.resolve(ONTOLOGY_REFINEMENT_BUDGET_STARTS_DIRECTORY))) {
      String requestKey = ontologyRefinementRequestKeyFromFile(start);
      ObjectNode value = readOntologyRefinementBudgetObject(start);
      requireOntologyRefinementBudgetFields(
          value, Set.of("schemaVersion", "planIdSha256", "requestKey", "startNumber"));
      if (!ONTOLOGY_REFINEMENT_START_SCHEMA.equals(
              ontologyRefinementBudgetText(value, "schemaVersion"))
          || !planDigest.equals(ontologyRefinementBudgetText(value, "planIdSha256"))
          || !requestKey.equals(ontologyRefinementBudgetText(value, "requestKey"))) {
        throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
      }
      int startNumber = ontologyRefinementBudgetInteger(value, "startNumber");
      if (startNumber < 1
          || startNumber > limits.maxStarts()
          || reservations.put(requestKey, startNumber) != null
          || !startNumbers.add(startNumber)) {
        throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
      }
    }
    if (reservations.size() > limits.maxStarts()) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
    }
    for (int expected = 1; expected <= reservations.size(); expected++) {
      if (!startNumbers.contains(expected)) {
        throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
      }
    }

    Set<String> finished = new HashSet<>();
    for (Path completion :
        listOntologyRefinementBudgetEvents(
            planDirectory.resolve(ONTOLOGY_REFINEMENT_BUDGET_FINISHED_DIRECTORY))) {
      String requestKey = ontologyRefinementRequestKeyFromFile(completion);
      ObjectNode value = readOntologyRefinementBudgetObject(completion);
      requireOntologyRefinementBudgetFields(
          value, Set.of("schemaVersion", "planIdSha256", "requestKey"));
      if (!ONTOLOGY_REFINEMENT_FINISH_SCHEMA.equals(
              ontologyRefinementBudgetText(value, "schemaVersion"))
          || !planDigest.equals(ontologyRefinementBudgetText(value, "planIdSha256"))
          || !requestKey.equals(ontologyRefinementBudgetText(value, "requestKey"))
          || !reservations.containsKey(requestKey)
          || !finished.add(requestKey)) {
        throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
      }
    }
    return new OntologyRefinementBudgetState(Map.copyOf(reservations), Set.copyOf(finished));
  }

  private void validateOntologyRefinementBudgetRoot(Path root) {
    try (var children = Files.list(root)) {
      for (Path child : children.toList()) {
        String name =
            Objects.requireNonNull(child.getFileName(), "budget plan directory name").toString();
        if (!name.matches("[0-9a-f]{64}")
            || Files.isSymbolicLink(child)
            || !Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
        }
      }
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", invalid);
    }
  }

  private void validateOntologyRefinementPlanDirectory(Path planDirectory, boolean complete) {
    Set<String> seen = new HashSet<>();
    try (var children = Files.list(planDirectory)) {
      for (Path child : children.toList()) {
        String name =
            Objects.requireNonNull(child.getFileName(), "budget plan entry name").toString();
        if (!seen.add(name)
            || !Set.of(
                    ONTOLOGY_REFINEMENT_BUDGET_LOCK_FILE,
                    ONTOLOGY_REFINEMENT_BUDGET_LIMITS_FILE,
                    ONTOLOGY_REFINEMENT_BUDGET_STARTS_DIRECTORY,
                    ONTOLOGY_REFINEMENT_BUDGET_FINISHED_DIRECTORY,
                    ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_DIRECTORY,
                    ONTOLOGY_REFINEMENT_RECORD_ORIGINS_DIRECTORY)
                .contains(name)
            || Files.isSymbolicLink(child)) {
          throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
        }
        boolean directory =
            ONTOLOGY_REFINEMENT_BUDGET_STARTS_DIRECTORY.equals(name)
                || ONTOLOGY_REFINEMENT_BUDGET_FINISHED_DIRECTORY.equals(name)
                || ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_DIRECTORY.equals(name)
                || ONTOLOGY_REFINEMENT_RECORD_ORIGINS_DIRECTORY.equals(name);
        if (directory != Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)
            || !directory && !Files.isRegularFile(child, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
        }
      }
      if (complete
          && !seen.containsAll(
              Set.of(
                  ONTOLOGY_REFINEMENT_BUDGET_LOCK_FILE,
                  ONTOLOGY_REFINEMENT_BUDGET_LIMITS_FILE,
                  ONTOLOGY_REFINEMENT_BUDGET_STARTS_DIRECTORY,
                  ONTOLOGY_REFINEMENT_BUDGET_FINISHED_DIRECTORY))) {
        throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
      }
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", invalid);
    }
  }

  private List<Path> listOntologyRefinementBudgetEvents(Path directory) {
    try (var children = Files.list(directory)) {
      List<Path> events = children.sorted(Comparator.comparing(Path::toString)).toList();
      for (Path event : events) {
        String name =
            Objects.requireNonNull(event.getFileName(), "budget event file name").toString();
        if (!name.matches("[0-9a-f]{64}\\.json")
            || Files.isSymbolicLink(event)
            || !Files.isRegularFile(event, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
        }
      }
      return events;
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", invalid);
    }
  }

  private Map<Integer, ObjectNode> readOntologyRefinementRecordAttempts(
      Path directory, String planDigest, String stableIdentity, int maxAttempts) {
    Map<Integer, ObjectNode> attempts = new HashMap<>();
    try (var children = Files.list(directory)) {
      for (Path file : children.toList()) {
        String name =
            Objects.requireNonNull(file.getFileName(), "record attempt file name").toString();
        if (!name.matches("[0-9a-f]{64}-[1-9][0-9]*\\.json")
            || Files.isSymbolicLink(file)
            || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_INVALID", null);
        }
        if (!name.startsWith(stableIdentity + "-")) {
          continue;
        }
        ObjectNode value = readOntologyRefinementBudgetObject(file);
        requireOntologyRefinementBudgetFields(
            value,
            Set.of("schemaVersion", "planIdSha256", "stableIdentity", "round", "maxAttempts"));
        if (!ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_SCHEMA.equals(
                ontologyRefinementBudgetText(value, "schemaVersion"))
            || !planDigest.equals(ontologyRefinementBudgetText(value, "planIdSha256"))
            || !stableIdentity.equals(ontologyRefinementBudgetText(value, "stableIdentity"))
            || ontologyRefinementBudgetInteger(value, "maxAttempts") != maxAttempts) {
          throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_INVALID", null);
        }
        int round = ontologyRefinementBudgetInteger(value, "round");
        if (round < 1 || round > maxAttempts || attempts.put(round, value) != null) {
          throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_INVALID", null);
        }
      }
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_INVALID", invalid);
    }
    return Map.copyOf(attempts);
  }

  private Map<Integer, ObjectNode> readOntologyRefinementRecordOrigins(
      Path directory, String planDigest, String stableIdentity, int maxAttempts) {
    Map<Integer, ObjectNode> origins = new HashMap<>();
    try (var children = Files.list(directory)) {
      for (Path file : children.toList()) {
        String name =
            Objects.requireNonNull(file.getFileName(), "record origin file name").toString();
        if (!name.matches("[0-9a-f]{64}-[1-9][0-9]*\\.json")
            || Files.isSymbolicLink(file)
            || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
        }
        if (!name.startsWith(stableIdentity + "-")) {
          continue;
        }
        ObjectNode value = readOntologyRefinementBudgetObject(file);
        requireOntologyRefinementBudgetFields(
            value,
            Set.of(
                "schemaVersion",
                "planIdSha256",
                "stableIdentity",
                "round",
                "runId",
                "taskKey",
                "inputFingerprint"));
        if (!ONTOLOGY_REFINEMENT_RECORD_ORIGIN_SCHEMA.equals(
                ontologyRefinementBudgetText(value, "schemaVersion"))
            || !planDigest.equals(ontologyRefinementBudgetText(value, "planIdSha256"))
            || !stableIdentity.equals(ontologyRefinementBudgetText(value, "stableIdentity"))) {
          throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
        }
        int round = ontologyRefinementBudgetInteger(value, "round");
        try {
          requireOntologyRefinementOrigin(
              round,
              maxAttempts,
              ontologyRefinementBudgetText(value, "runId"),
              ontologyRefinementBudgetText(value, "taskKey"),
              ontologyRefinementBudgetText(value, "inputFingerprint"));
        } catch (IllegalArgumentException invalid) {
          throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", invalid);
        }
        if (origins.put(round, value) != null) {
          throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", null);
        }
      }
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID", invalid);
    }
    return Map.copyOf(origins);
  }

  private ObjectNode readOntologyRefinementBudgetObject(Path file) {
    try {
      if (Files.isSymbolicLink(file)
          || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
          || Files.size(file) > 1_048_576L) {
        throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
      }
      JsonNode parsed =
          canonicalJson.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(file)));
      if (!(parsed instanceof ObjectNode value)) {
        throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
      }
      return value;
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", invalid);
    }
  }

  private static void requireOntologyRefinementBudgetFields(
      ObjectNode value, Set<String> expected) {
    Set<String> actual = new HashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
    }
  }

  private static String ontologyRefinementBudgetText(ObjectNode value, String field) {
    JsonNode fieldValue = value.path(field);
    if (!fieldValue.isTextual() || fieldValue.textValue().isBlank()) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
    }
    return fieldValue.textValue();
  }

  private static int ontologyRefinementBudgetInteger(ObjectNode value, String field) {
    JsonNode fieldValue = value.path(field);
    if (!fieldValue.isInt()) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_INVALID", null);
    }
    return fieldValue.intValue();
  }

  private static String ontologyRefinementRequestKeyFromFile(Path event) {
    String name = Objects.requireNonNull(event.getFileName(), "budget event file name").toString();
    String requestKey = name.substring(0, name.length() - ".json".length());
    requireOntologyRefinementRequestKey(requestKey);
    return requestKey;
  }

  private ObjectNode ontologyRefinementLimitsEvent(
      String planDigest, int maxStarts, int maxConcurrency) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", ONTOLOGY_REFINEMENT_BUDGET_SCHEMA);
    value.put("planIdSha256", planDigest);
    value.put("maxStarts", maxStarts);
    value.put("maxConcurrency", maxConcurrency);
    return value;
  }

  private ObjectNode ontologyRefinementStartEvent(
      String planDigest, String requestKey, int startNumber) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", ONTOLOGY_REFINEMENT_START_SCHEMA);
    value.put("planIdSha256", planDigest);
    value.put("requestKey", requestKey);
    value.put("startNumber", startNumber);
    return value;
  }

  private ObjectNode ontologyRefinementFinishEvent(String planDigest, String requestKey) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", ONTOLOGY_REFINEMENT_FINISH_SCHEMA);
    value.put("planIdSha256", planDigest);
    value.put("requestKey", requestKey);
    return value;
  }

  private ObjectNode ontologyRefinementRecordAttemptEvent(
      String planDigest, String stableIdentity, int round, int maxAttempts) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_SCHEMA);
    value.put("planIdSha256", planDigest);
    value.put("stableIdentity", stableIdentity);
    value.put("round", round);
    value.put("maxAttempts", maxAttempts);
    return value;
  }

  private ObjectNode ontologyRefinementRecordOrigin(
      String planDigest,
      String stableIdentity,
      int round,
      String originRunId,
      String taskKey,
      String inputFingerprint) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", ONTOLOGY_REFINEMENT_RECORD_ORIGIN_SCHEMA);
    value.put("planIdSha256", planDigest);
    value.put("stableIdentity", stableIdentity);
    value.put("round", round);
    value.put("runId", originRunId);
    value.put("taskKey", taskKey);
    value.put("inputFingerprint", inputFingerprint);
    return value;
  }

  private ObjectNode ontologyRefinementRecordAttemptReservation(
      String planDigest, String stableIdentity, int round, int maxAttempts, int usedAttempts) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-refinement-record-attempt-reservation-v1");
    value.put("planIdSha256", planDigest);
    value.put("stableIdentity", stableIdentity);
    value.put("round", round);
    value.put("maxAttempts", maxAttempts);
    value.put("usedAttempts", usedAttempts);
    return value;
  }

  private ObjectNode ontologyRefinementRecordAttemptSnapshot(
      String planDigest,
      String stableIdentity,
      int maxAttempts,
      Map<Integer, ObjectNode> attempts) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-refinement-record-attempt-snapshot-v1");
    value.put("planIdSha256", planDigest);
    value.put("stableIdentity", stableIdentity);
    value.put("maxAttempts", maxAttempts);
    value.put("usedAttempts", attempts.size());
    var rounds = value.putArray("occupiedRounds");
    attempts.keySet().stream().sorted().forEach(rounds::add);
    return value;
  }

  private ObjectNode ontologyRefinementReservation(
      String planDigest,
      String requestKey,
      int startNumber,
      OntologyRefinementBudgetLimits limits,
      int usedStarts,
      int inFlight) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-refinement-reservation-v1");
    value.put("planIdSha256", planDigest);
    value.put("requestKey", requestKey);
    value.put("startNumber", startNumber);
    value.put("maxStarts", limits.maxStarts());
    value.put("maxConcurrency", limits.maxConcurrency());
    value.put("usedStarts", usedStarts);
    value.put("inFlight", inFlight);
    return value;
  }

  private ObjectNode ontologyRefinementBudgetSnapshot(
      String planDigest,
      OntologyRefinementBudgetLimits limits,
      OntologyRefinementBudgetState state) {
    ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-refinement-budget-snapshot-v1");
    value.put("planIdSha256", planDigest);
    value.put("usedStarts", state.usedStarts());
    value.put("inFlight", state.inFlight());
    if (limits != null) {
      value.put("maxStarts", limits.maxStarts());
      value.put("maxConcurrency", limits.maxConcurrency());
    }
    return value;
  }

  private String ontologyRefinementPlanDigest(String planId) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(
                      canonicalJson
                          .encodeCanonical(
                              com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.textNode(
                                  planId))
                          .copyToByteArray()));
    } catch (NoSuchAlgorithmException unavailable) {
      throw failure("ONTOLOGY_REFINEMENT_BUDGET_HASH_UNAVAILABLE", unavailable);
    }
  }

  private static void requireOntologyRefinementPlanId(String planId) {
    if (planId == null || planId.isBlank() || planId.length() > 512) {
      throw new IllegalArgumentException("ontology refinement plan ID is invalid");
    }
  }

  private static void requireOntologyRefinementStableIdentity(String stableIdentity) {
    if (stableIdentity == null || !stableIdentity.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("ontology refinement stable identity is invalid");
    }
  }

  private static void requireOntologyRefinementRequestKey(String requestKey) {
    if (requestKey == null || !requestKey.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("ontology refinement request key is invalid");
    }
  }

  private static void requireOntologyRefinementOrigin(
      int round, int maxAttempts, String originRunId, String taskKey, String inputFingerprint) {
    if (round < 1
        || round > maxAttempts
        || maxAttempts < 1
        || maxAttempts > 3
        || originRunId == null
        || !originRunId.matches("analysis-run:[0-9a-f]{64}")) {
      throw new IllegalArgumentException("ontology refinement record origin is invalid");
    }
    requireJobKey(taskKey);
    requireFingerprint(inputFingerprint);
  }

  private static void requireOntologyRefinementLimits(int maxStarts, int maxConcurrency) {
    if (maxStarts < 1 || maxStarts > 400 || maxConcurrency < 1 || maxConcurrency > 6) {
      throw new IllegalArgumentException("ontology refinement budget limits are invalid");
    }
  }

  @FunctionalInterface
  private interface OntologyRefinementBudgetOperation<T> {
    T run();
  }

  private record OntologyRefinementBudgetLimits(int maxStarts, int maxConcurrency) {}

  private record OntologyRefinementBudgetState(
      Map<String, Integer> reservations, Set<String> finished) {
    static OntologyRefinementBudgetState empty() {
      return new OntologyRefinementBudgetState(Map.of(), Set.of());
    }

    int usedStarts() {
      return reservations.size();
    }

    int inFlight() {
      return reservations.size() - finished.size();
    }
  }

  private Path stageDirectory(String jobKey, String stageKey) {
    Path modelJobs = childDirectory(journalDirectory, "model-jobs");
    Path run = childDirectory(modelJobs, runDirectoryName);
    Path phaseDirectory = childDirectory(run, phase);
    Path job = childDirectory(phaseDirectory, jobKey);
    return childDirectory(job, stageKey);
  }

  private Optional<ObjectNode> readStageFile(String jobKey, String stageKey, String... suffix) {
    Path directory =
        journalDirectory
            .resolve("model-jobs")
            .resolve(runDirectoryName)
            .resolve(phase)
            .resolve(jobKey)
            .resolve(stageKey);
    try {
      Path part = directory;
      while (part != null && !part.equals(journalDirectory)) {
        if (!Files.exists(part, LinkOption.NOFOLLOW_LINKS)) {
          return Optional.empty();
        }
        if (Files.isSymbolicLink(part) || !Files.isDirectory(part, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("MODEL_JOB_STAGE_RECORD_INVALID", null);
        }
        part = part.getParent();
      }
      if (part == null) {
        throw failure("MODEL_JOB_STAGE_RECORD_INVALID", null);
      }
      for (int index = 0; index < suffix.length - 1; index++) {
        directory = directory.resolve(suffix[index]);
        if (!Files.exists(directory, LinkOption.NOFOLLOW_LINKS)) {
          return Optional.empty();
        }
        if (Files.isSymbolicLink(directory)
            || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("MODEL_JOB_STAGE_RECORD_INVALID", null);
        }
      }
      Path file = directory.resolve(suffix[suffix.length - 1]);
      if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
        return Optional.empty();
      }
      if (Files.isSymbolicLink(file)
          || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
          || Files.size(file) > 32L * 1_048_576L) {
        throw failure("MODEL_JOB_STAGE_RECORD_INVALID", null);
      }
      JsonNode parsed =
          canonicalJson.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(file)));
      if (!(parsed instanceof ObjectNode value)) {
        throw failure("MODEL_JOB_STAGE_RECORD_INVALID", null);
      }
      return Optional.of(value.deepCopy());
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (IOException | RuntimeException invalid) {
      throw failure("MODEL_JOB_STAGE_RECORD_INVALID", invalid);
    }
  }

  private Optional<ObjectNode> readResult(String jobKey, String fileName) {
    return readResult(runDirectoryName, jobKey, fileName);
  }

  private Optional<ObjectNode> readResult(
      String selectedRunDirectory, String jobKey, String fileName) {
    Path result =
        journalDirectory
            .resolve("model-jobs")
            .resolve(selectedRunDirectory)
            .resolve(phase)
            .resolve(jobKey)
            .resolve(fileName);
    try {
      if (!Files.exists(result, LinkOption.NOFOLLOW_LINKS)) {
        return Optional.empty();
      }
      if (Files.isSymbolicLink(result)
          || !Files.isRegularFile(result, LinkOption.NOFOLLOW_LINKS)
          || Files.size(result) > 32L * 1_048_576L) {
        throw failure("MODEL_JOB_RESULT_INVALID", null);
      }
      JsonNode parsed =
          canonicalJson.parseCanonical(ImmutableBytes.copyOf(Files.readAllBytes(result)));
      if (!(parsed instanceof ObjectNode value)) {
        throw failure("MODEL_JOB_RESULT_INVALID", null);
      }
      return Optional.of(value);
    } catch (IllegalStateException failure) {
      throw failure;
    } catch (IOException | RuntimeException invalid) {
      throw failure("MODEL_JOB_RESULT_INVALID", invalid);
    }
  }

  private static boolean terminalStatus(ObjectNode value) {
    JsonNode status = value.path("status");
    if (!status.isTextual()) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
    return "COMPLETED".equals(status.textValue());
  }

  private void requireDecision(ObjectNode value, String jobKey) {
    String version = text(value, "schemaVersion");
    String producer = text(value, "producerVersion");
    boolean supportedVersion =
        ("process-reading-decision-v1".equals(version) && "v3".equals(producer))
            || ("process-reading-decision-v2".equals(version) && "v4".equals(producer));
    if (!supportedVersion
        || !runId.equals(text(value, "runId"))
        || !phase.equals(text(value, "phase"))
        || !jobKey.equals(text(value, "jobKey"))
        || !Set.of("PROCESS_MATERIAL_SELECTION", "PROCESS_READING_CHECK")
            .contains(text(value, "taskKind"))
        || !(value.path("input") instanceof ObjectNode)
        || !(value.path("response") instanceof ObjectNode)) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
    requireFingerprint(text(value, "inputFingerprint"));
    text(value, "providerBindingKey");
    requireQuotaScope(text(value, "quotaScope"));
    runtimeIdentity(value.path("runtimeIdentity"));
  }

  private void requireCatalogPair(ObjectNode value, String jobKey) {
    if (!"model-job-reviewed-result-v2".equals(text(value, "schemaVersion"))
        || !runId.equals(text(value, "runId"))
        || !phase.equals(text(value, "phase"))
        || !jobKey.equals(text(value, "jobKey"))
        || !(value.path("draft") instanceof ObjectNode)
        || !(value.path("review") instanceof ObjectNode)) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
    requireFingerprint(text(value, "inputFingerprint"));
    text(value, "providerBindingKey");
    requireQuotaScope(text(value, "quotaScope"));
    runtimeIdentity(value.path("runtimeIdentity"));
  }

  private static void requireFingerprint(String inputFingerprint) {
    if (inputFingerprint == null || !inputFingerprint.matches("[0-9a-f]{64}")) {
      throw new IllegalArgumentException("model job input fingerprint is invalid");
    }
  }

  private static void requireQuotaScope(String quotaScope) {
    if (quotaScope == null || quotaScope.isBlank()) {
      throw new IllegalArgumentException("expected quota scope is invalid");
    }
  }

  private static String text(ObjectNode value, String field) {
    JsonNode node = value.path(field);
    if (!node.isTextual() || node.textValue().isBlank()) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
    return node.textValue();
  }

  private static ModelRuntimeIdentityV1 runtimeIdentity(JsonNode value) {
    if (!(value instanceof ObjectNode identity)) {
      throw failure("MODEL_JOB_RESULT_INVALID", null);
    }
    return new ModelRuntimeIdentityV1(
        text(identity, "upstreamProvider"),
        text(identity, "model"),
        text(identity, "reasoningEffort"),
        text(identity, "sandbox"));
  }

  private static void requireJobKey(String jobKey) {
    if (jobKey == null || !jobKey.matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,127}")) {
      throw new IllegalArgumentException("model job key is invalid");
    }
  }

  private static void requireStageKey(String stageKey) {
    if (stageKey == null || !stageKey.matches("[A-Za-z][A-Za-z0-9._-]{0,127}")) {
      throw new IllegalArgumentException("model job stage key is invalid");
    }
  }

  private static void requireAttemptOrdinal(int attemptOrdinal) {
    if (attemptOrdinal < 1 || attemptOrdinal > 1_000_000) {
      throw new IllegalArgumentException("model job attempt ordinal is invalid");
    }
  }

  private static void requireAttemptRecordName(String recordName) {
    if (!Set.of("request", "started", "response", "validation", "outcome").contains(recordName)) {
      throw new IllegalArgumentException("model job stage record name is invalid");
    }
  }

  private static Path inspectRoot(Path directory) {
    Objects.requireNonNull(directory, "model job journal directory");
    try {
      if (!directory.isAbsolute()
          || Files.isSymbolicLink(directory)
          || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
        throw failure("MODEL_JOB_RESULT_DIRECTORY_INVALID", null);
      }
      return directory.toRealPath();
    } catch (IOException | SecurityException invalid) {
      throw failure("MODEL_JOB_RESULT_DIRECTORY_INVALID", invalid);
    }
  }

  private static Path childDirectory(Path parent, String name) {
    Path child = parent.resolve(name);
    try {
      if (Files.exists(child, LinkOption.NOFOLLOW_LINKS)) {
        if (Files.isSymbolicLink(child) || !Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) {
          throw failure("MODEL_JOB_RESULT_DIRECTORY_INVALID", null);
        }
      } else {
        try {
          Files.createDirectory(child);
        } catch (FileAlreadyExistsException raced) {
          if (Files.isSymbolicLink(child) || !Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) {
            throw failure("MODEL_JOB_RESULT_DIRECTORY_INVALID", raced);
          }
        }
      }
      return child;
    } catch (IOException | SecurityException invalid) {
      throw failure("MODEL_JOB_RESULT_DIRECTORY_INVALID", invalid);
    }
  }

  private static void writeIdempotently(Path destination, ImmutableBytes expected) {
    Path temporary = null;
    try {
      if (Files.isSymbolicLink(destination)) {
        throw failure("MODEL_JOB_RESULT_DESTINATION_INVALID", null);
      }
      if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
        requireIdentical(destination, expected);
        return;
      }
      Path parent = Objects.requireNonNull(destination.getParent(), "model job result parent");
      temporary = Files.createTempFile(parent, ".model-job-", ".tmp");
      Files.write(temporary, expected.copyToByteArray());
      try {
        Files.createLink(destination, temporary);
      } catch (FileAlreadyExistsException raced) {
        requireIdentical(destination, expected);
      }
    } catch (IOException | SecurityException | UnsupportedOperationException writeFailure) {
      throw failure("MODEL_JOB_RESULT_WRITE_FAILED", writeFailure);
    } finally {
      if (temporary != null) {
        try {
          Files.deleteIfExists(temporary);
        } catch (IOException ignored) {
          // The completed destination or rejected conflict remains authoritative.
        }
      }
    }
  }

  private static void requireIdentical(Path destination, ImmutableBytes expected)
      throws IOException {
    if (!Files.isRegularFile(destination, LinkOption.NOFOLLOW_LINKS)
        || Files.isSymbolicLink(destination)
        || !Arrays.equals(expected.copyToByteArray(), Files.readAllBytes(destination))) {
      throw failure("MODEL_JOB_RESULT_CONFLICT", null);
    }
  }

  private static IllegalStateException failure(String code, Throwable cause) {
    return new IllegalStateException(code, cause);
  }
}
