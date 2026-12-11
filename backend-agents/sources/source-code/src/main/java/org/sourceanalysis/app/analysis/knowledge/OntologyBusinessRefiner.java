package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.OntologyRefinementExecutionContext.ExactReuse;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/**
 * Executes already prepared second-layer business readings through the existing bounded model-job
 * pool.
 *
 * <p>This seam neither prepares source material nor interprets business meaning. It records each
 * actual raw receipt before strict transport validation, and leaves semantic application to the
 * overlay boundary.
 */
public final class OntologyBusinessRefiner {
  private static final String PROVIDER_KEY = "ontology-refinement";
  private static final String QUOTA_SCOPE = "ontology-refinement";
  private static final int MAX_CONCURRENCY = 6;
  private static final int MAX_STARTS = 400;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> SHARED_FAILURES =
      Set.of(
          "AUTHENTICATION_FAILED",
          "AUTHORIZATION_FAILED",
          "CREDENTIALS_INVALID",
          "RUNTIME_IDENTITY_INVALID",
          "CONFIGURATION_INVALID",
          "SOURCE_BASIS_INVALID",
          "SOURCE_BASIS_MISMATCH",
          "MISSING_REQUIRED_SOURCE",
          "INVALID_SOURCE_SHA");
  private static final Set<String> RESERVATION_DIAGNOSTICS =
      Set.of(
          "ONTOLOGY_REFINEMENT_BUDGET_EXHAUSTED",
          "ONTOLOGY_REFINEMENT_BUDGET_CONCURRENCY_EXHAUSTED",
          "ONTOLOGY_REFINEMENT_BUDGET_REQUEST_ALREADY_RESERVED",
          "ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_ALREADY_RESERVED",
          "ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_EXHAUSTED",
          "ONTOLOGY_REFINEMENT_RECORD_ORIGIN_INVALID");

  private static final Set<String> READING_RESERVATION_DIAGNOSTICS =
      Set.of(
          "ONTOLOGY_READING_REQUEST_ALREADY_RESERVED",
          "ONTOLOGY_READING_LOGICAL_TASK_IN_FLIGHT",
          "ONTOLOGY_READING_BUDGET_EXHAUSTED",
          "ONTOLOGY_READING_CONCURRENCY_EXHAUSTED",
          "ONTOLOGY_REFINEMENT_RECORD_ATTEMPT_ALREADY_RESERVED",
          "ONTOLOGY_REFINEMENT_RECORD_ATTEMPTS_EXHAUSTED");

  private final ModelJobProviderBinding binding;
  private final BoundedModelJobExecutor executor;
  private final PrivateModelJobResultStore store;

  /** Direct fixture seam. Formal runtime wiring supplies its already configured binding instead. */
  public OntologyBusinessRefiner(
      StructuredModelProvider provider,
      BoundedModelJobExecutor executor,
      PrivateModelJobResultStore store) {
    this(
        new ModelJobProviderBinding(PROVIDER_KEY, QUOTA_SCOPE, MAX_CONCURRENCY, provider, null),
        executor,
        store);
  }

  /**
   * Formal seam that preserves the configured Provider/account quota binding instead of creating
   * a second refinement scheduler or quota scope.
   */
  public OntologyBusinessRefiner(
      ModelJobProviderBinding binding,
      BoundedModelJobExecutor executor,
      PrivateModelJobResultStore store) {
    this.binding = Objects.requireNonNull(binding, "refinement provider binding");
    this.executor = Objects.requireNonNull(executor, "bounded model job executor");
    this.store = Objects.requireNonNull(store, "private model job result store");
  }

  /**
   * Executes each exact prepared reading once at most. Completed exact fingerprints are reopened
   * without a Provider call; input drift and uncertain prior physical starts fail closed.
   */
  public List<OntologyRefinementInput.ReadingResult> execute(
      OntologyRefinementInput input, List<OntologyRefinementInput.PreparedRead> preparedReads) {
    return execute(input, preparedReads, Map.of());
  }

  /**
   * Executes prepared readings, optionally reopening one exact terminal raw reading per frozen
   * task. A reuse receipt is validated before any queued Provider work can start.
   */
  public List<OntologyRefinementInput.ReadingResult> execute(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, ExactReuse> exactReuses) {
    return execute(input, preparedReads, exactReuses, Map.of());
  }

  /**
   * Private correction hook.  The optional mapping is validated against the non-model-visible
   * prepared source map and is consulted only after existing/outcome and exact-reuse branches.
   */
  public List<OntologyRefinementInput.ReadingResult> execute(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, ExactReuse> exactReuses,
      Map<String, RecordCorrectionAttempt> recordCorrectionAttempts) {
    return executeInternal(input, preparedReads, exactReuses, recordCorrectionAttempts, null, false);
  }

  /** Executes refinement under an explicitly bound shared ontology reading budget. */
  public List<OntologyRefinementInput.ReadingResult> execute(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, ExactReuse> exactReuses,
      Map<String, RecordCorrectionAttempt> recordCorrectionAttempts,
      ReadingBudgetBinding readingBudget) {
    return executeInternal(
        input, preparedReads, exactReuses, recordCorrectionAttempts,
        Objects.requireNonNull(readingBudget, "reading budget"), false);
  }

  /** Executes explicitly scoped V2 readings using their frozen fast configuration. */
  public List<OntologyRefinementInput.ReadingResult> executeScopedFast(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, ExactReuse> exactReuses) {
    Objects.requireNonNull(input, "refinement input");
    if (!OntologyRefinementInput.VERSION_V2.equals(input.toJson().path("schemaVersion").asText())) {
      throw new IllegalArgumentException("scoped fast refinement requires V2 input");
    }
    return executeInternal(input, preparedReads, exactReuses, Map.of(), null, true);
  }

  /** Executes scoped fast readings under the inherited physical reading budget. */
  public List<OntologyRefinementInput.ReadingResult> executeScopedFast(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, ExactReuse> exactReuses,
      ReadingBudgetBinding readingBudget) {
    Objects.requireNonNull(input, "refinement input");
    if (!OntologyRefinementInput.VERSION_V2.equals(input.toJson().path("schemaVersion").asText())) {
      throw new IllegalArgumentException("scoped fast refinement requires V2 input");
    }
    return executeInternal(input, preparedReads, exactReuses, Map.of(),
        Objects.requireNonNull(readingBudget, "reading budget"), true);
  }

  /** Executes an authenticated scoped fast correction under its shared reading budget. */
  public List<OntologyRefinementInput.ReadingResult> executeScopedFast(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, ExactReuse> exactReuses,
      Map<String, RecordCorrectionAttempt> recordCorrectionAttempts,
      ReadingBudgetBinding readingBudget) {
    Objects.requireNonNull(input, "refinement input");
    if (!OntologyRefinementInput.VERSION_V2.equals(input.toJson().path("schemaVersion").asText())) {
      throw new IllegalArgumentException("scoped fast refinement requires V2 input");
    }
    return executeInternal(input, preparedReads, exactReuses, recordCorrectionAttempts,
        Objects.requireNonNull(readingBudget, "reading budget"), true);
  }

  private List<OntologyRefinementInput.ReadingResult> executeInternal(
      OntologyRefinementInput input,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, ExactReuse> exactReuses,
      Map<String, RecordCorrectionAttempt> recordCorrectionAttempts,
      ReadingBudgetBinding readingBudget,
      boolean scopedFast) {
    Objects.requireNonNull(input, "refinement input");
    return executeInternal(input.scope(), input.budget(), preparedReads, exactReuses,
        recordCorrectionAttempts, readingBudget, scopedFast);
  }

  /**
   * Executes the finite second-layer protocol through the same pool, journal and shared ledger.
   * Scope/source authority is authenticated by the caller; this seam never creates that authority.
   * A correction always carries its existing stable target attempt, including an initial READ
   * explicitly assigned to that correction target by the frozen scope.
   */
  public List<OntologyRefinementInput.ReadingResult> executeScopedLive(
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, RecordCorrectionAttempt> correctionAttempts,
      ReadingBudgetBinding readingBudget) {
    for (var prepared : preparedReads) {
      if (!prepared.sourceMap().has("scopedReadingTask"))
        throw new IllegalArgumentException("scoped live task binding required");
      if ("ONTOLOGY_SCOPED_CORRECTION".equals(prepared.request().taskKind())
          && !correctionAttempts.containsKey(prepared.request().taskId()))
        throw new IllegalArgumentException("scoped correction stable attempt required");
    }
    return executeInternal(scope, budget, preparedReads, Map.of(), correctionAttempts,
        Objects.requireNonNull(readingBudget, "shared reading budget"), true);
  }

  /**
   * Executes already prepared current readings with their finite scope and inherited budget only.
   * The caller must separately authenticate current/source authority before reaching this seam.
   */
  List<OntologyRefinementInput.ReadingResult> executeBoundedCurrent(
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, RecordCorrectionAttempt> recordCorrectionAttempts,
      ReadingBudgetBinding readingBudget,
      boolean scopedFast) {
    return executeInternal(scope, budget, preparedReads, Map.of(), recordCorrectionAttempts,
        Objects.requireNonNull(readingBudget, "reading budget"), scopedFast);
  }

  /** Binds the current caller to this executor's actual private journal, not an equivalent DTO. */
  void requireJournal(AnalysisRunId runId, PrivateModelJobResultStore expected) {
    if (expected != store || runId == null || !store.isBoundTo(runId, PROVIDER_KEY)) {
      throw new IllegalArgumentException("current refinement journal/run binding differs");
    }
  }

  /** Reports only starts observed by the call branches of this invocation, excluding saved reuse. */
  CurrentExecution executeBoundedCurrentWithReport(
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, RecordCorrectionAttempt> recordCorrectionAttempts,
      ReadingBudgetBinding readingBudget,
      boolean scopedFast) {
    AtomicInteger actualStarts = new AtomicInteger();
    var readings = executeInternal(scope, budget, preparedReads, Map.of(), recordCorrectionAttempts,
        Objects.requireNonNull(readingBudget, "reading budget"), scopedFast, actualStarts);
    return new CurrentExecution(readings, actualStarts.get());
  }

  record CurrentExecution(List<OntologyRefinementInput.ReadingResult> readings, int modelStarts) {
    CurrentExecution {
      readings = List.copyOf(readings);
      if (modelStarts < 0 || modelStarts > readings.size()) {
        throw new IllegalArgumentException("current invocation start count invalid");
      }
    }
  }

  private List<OntologyRefinementInput.ReadingResult> executeInternal(
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, ExactReuse> exactReuses,
      Map<String, RecordCorrectionAttempt> recordCorrectionAttempts,
      ReadingBudgetBinding readingBudget,
      boolean scopedFast) {
    return executeInternal(scope, budget, preparedReads, exactReuses, recordCorrectionAttempts,
        readingBudget, scopedFast, null);
  }

  private List<OntologyRefinementInput.ReadingResult> executeInternal(
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget,
      List<OntologyRefinementInput.PreparedRead> preparedReads,
      Map<String, ExactReuse> exactReuses,
      Map<String, RecordCorrectionAttempt> recordCorrectionAttempts,
      ReadingBudgetBinding readingBudget,
      boolean scopedFast,
      AtomicInteger actualStarts) {
    Objects.requireNonNull(scope, "refinement scope");
    Objects.requireNonNull(budget, "refinement budget");
    Objects.requireNonNull(preparedReads, "prepared refinement reads");
    exactReuses = Map.copyOf(Objects.requireNonNull(exactReuses, "refinement exact reuses"));
    recordCorrectionAttempts =
        Map.copyOf(Objects.requireNonNull(recordCorrectionAttempts, "record correction attempts"));
    if (readingBudget == null) {
      validateBudget(budget);
    } else {
      validateReadingBudget(budget, readingBudget);
      store.ontologyReadingBudget(readingBudget);
    }

    Map<String, OntologyRefinementInput.ReadingResult> completed = new HashMap<>();
    List<BoundedModelJobExecutor.ModelJob<OntologyRefinementInput.ReadingResult>> jobs =
        new ArrayList<>();
    Set<String> taskKeys = new HashSet<>();
    for (OntologyRefinementInput.PreparedRead prepared : List.copyOf(preparedReads)) {
      ExactReuse exactReuse = exactReuses.get(prepared.request().taskId());
      RecordCorrectionAttempt correction = recordCorrectionAttempts.get(prepared.request().taskId());
      if(correction!=null && correction.supplemental()!=null) {
        if(readingBudget==null)throw new IllegalArgumentException("supplemental correction requires original shared budget");
        store.verifyOntologySupplementalCorrectionBinding(correction.supplemental(),readingBudget);
      }
      Execution execution =
          execution(
              scope,
              Objects.requireNonNull(prepared, "prepared refinement read"),
              exactReuse,
              correction,
              scopedFast);
      if (!taskKeys.add(execution.taskKey())) {
        throw new IllegalArgumentException("duplicate prepared refinement task key");
      }
      OntologyRefinementInput.ReadingResult existing = existing(execution);
      if (existing != null) {
        completed.put(execution.taskKey(), existing);
        continue;
      }
      if (exactReuse != null) {
        completed.put(execution.taskKey(), reuse(execution));
        continue;
      }
      jobs.add(
          new BoundedModelJobExecutor.ModelJob<>(
              execution.taskKey(),
              execution.fingerprint(),
              binding,
              () -> {
                var result = call(budget, execution, readingBudget);
                if (actualStarts != null && result.toJson().at("/metadata/requestStarted").asBoolean()) {
                  actualStarts.incrementAndGet();
                }
                return result;
              }));
    }
    if (!taskKeys.containsAll(exactReuses.keySet())) {
      throw new IllegalArgumentException("exact reuse receipt does not bind a prepared refinement task");
    }
    if (!taskKeys.containsAll(recordCorrectionAttempts.keySet())) {
      throw new IllegalArgumentException("record correction attempt does not bind a prepared refinement task");
    }

    // The supplied executor still owns its global/account permits. Chunking only prevents this
    // consumer from asking the plan journal for more in-flight starts than its frozen budget.
    int batchSize = budget.maxConcurrency();
    for (int first = 0; first < jobs.size(); first += batchSize) {
      int end = Math.min(first + batchSize, jobs.size());
      executor.execute(
          List.copyOf(jobs.subList(first, end)),
          item -> completed.put(item.result().toJson().path("taskKey").asText(), item.result()));
    }

    List<OntologyRefinementInput.ReadingResult> ordered = new ArrayList<>();
    for (OntologyRefinementInput.PreparedRead prepared : preparedReads) {
      String taskKey = prepared.request().taskId();
      OntologyRefinementInput.ReadingResult result = completed.get(taskKey);
      if (result == null) {
        throw new IllegalStateException("ONTOLOGY_REFINEMENT_EXECUTION_RESULT_MISSING");
      }
      ordered.add(result);
    }
    return List.copyOf(ordered);
  }

  private Execution execution(
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.PreparedRead prepared,
      ExactReuse exactReuse,
      RecordCorrectionAttempt recordCorrectionAttempt,
      boolean scopedFast) {
    StructuredModelRequest request = prepared.request();
    ObjectNode sourceMap = prepared.sourceMap();
    if (sourceMap.has("scopedReadingTask")) {
      if (exactReuse != null || !scopedFast || sourceMap.has("refinementTask"))
        throw new IllegalArgumentException("scoped live protocol cannot reuse a historical recipe");
      ObjectNode live = object(sourceMap.get("scopedReadingTask"), "scoped live task");
      String stage = text(live, "stage");
      String kind = switch (stage) {
        case "READ" -> "ONTOLOGY_SCOPED_READ";
        case "CORRECT" -> "ONTOLOGY_SCOPED_CORRECTION";
        case "CHECK" -> "ONTOLOGY_SCOPED_CHECK";
        default -> throw new IllegalArgumentException("unknown scoped live stage");
      };
      boolean sourceScope = OntologyRefinementMaterial.usesSourceScopeIndependentReading(sourceMap);
      ObjectNode modelInput = prepared.input();
      boolean inputIdentityMatches = sourceScope
          ? modelInput.at("/scope/outputTaskRef").asText().equals(prepared.schema().at("/properties/taskRef/const").asText())
              && modelInput.at("/scope/sourceTaskRef").equals(sourceMap.at("/preciseReadingAuthority/materialTaskRef"))
              && modelInput.at("/scope/sourceRun").equals(sourceMap.at("/preciseReadingAuthority/sourceOwnerRunId"))
              && !modelInput.has("taskRef") && !modelInput.has("scopeRef")
          : request.taskId().equals(modelInput.path("taskRef").asText())
              && text(live,"scopeRef").equals(modelInput.path("scopeRef").asText());
      if (!Set.of("scoped-live-v1", "scoped-live-v2", "native-first-reading-review", "issue-guided-native-review", "issue-guided-native-repair").contains(live.path("protocolVersion").asText())
          || !request.taskId().equals(text(live, "taskKey"))
          || !inputIdentityMatches
          || !kind.equals(request.taskKind())
          || "CHECK".equals(stage) && recordCorrectionAttempt != null)
        throw new IllegalArgumentException("scoped live request differs from frozen stage");
      validateTaskScope(scope, live);
      ObjectNode configuration = object(live.get("modelConfiguration"), "scoped model configuration");
      // The scoped entry flag selects the protocol, not the request's frozen service tier.
      if (configuration.path("fastMode").asBoolean(false)) validateScopedFastConfiguration(configuration);
      else validateNormalConfiguration(configuration);
      verifyRecordCorrectionAttempt(sourceMap, recordCorrectionAttempt);
      return new Execution(request.taskId(), kind, prepared, live.deepCopy(),
          configuration.deepCopy(), fingerprint(request, live), sha256(request.taskId()),
          null, null, recordCorrectionAttempt);
    }
    ObjectNode task = object(sourceMap.get("refinementTask"), "prepared refinement task");
    String taskKey = text(task, "taskKey");
    String kind = text(task, "kind");
    if (!Set.of("BUILD", "PATCH").contains(kind)
        || !taskKey.equals(request.taskId())
        || !kind.equals(request.taskKind())
        || !taskKey.equals(prepared.input().path("taskKey").asText())
        || !kind.equals(prepared.input().path("kind").asText())) {
      throw new IllegalArgumentException("prepared refinement request does not match its frozen task");
    }
    validateTaskScope(scope, task);
    ObjectNode configuration = object(task.get("modelConfiguration"), "refinement model configuration");
    if (scopedFast) {
      validateScopedFastConfiguration(configuration);
    } else {
      validateNormalConfiguration(configuration);
    }
    PriorExactReuse priorExactReuse = null;
    if (exactReuse != null) {
      priorExactReuse = priorExactReuse(exactReuse, taskKey);
      prepared = replaySourceUseNavigationOrder(prepared, priorExactReuse.request());
      request = prepared.request();
    }
    verifyRecordCorrectionAttempt(prepared.sourceMap(), recordCorrectionAttempt);
    return new Execution(
        taskKey,
        kind,
        prepared,
        task.deepCopy(),
        configuration.deepCopy(),
        fingerprint(request, task),
        sha256(taskKey),
        exactReuse,
        priorExactReuse,
        recordCorrectionAttempt);
  }

  /**
   * Reopens the historical outcome before request fingerprinting only for an explicitly requested
   * exact reuse. The later reuse gate still verifies the complete persisted request, task,
   * configuration, and source-map receipts.
   */
  private PriorExactReuse priorExactReuse(ExactReuse receipt, String taskKey) {
    if (!taskKey.equals(receipt.taskKey())) {
      throw new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_INPUT_DRIFT");
    }
    AnalysisRunId priorRunId;
    try {
      priorRunId = AnalysisRunId.parse(receipt.priorRunId());
    } catch (IllegalArgumentException invalid) {
      throw new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_INVALID", invalid);
    }
    if (store.readOntologyStarted(priorRunId, taskKey).isPresent()
        && store.readOntologyOutcome(priorRunId, taskKey).isEmpty()) {
      throw new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_UNKNOWN_STARTED");
    }
    ObjectNode priorWire =
        store
            .readOntologyOutcome(priorRunId, taskKey)
            .orElseThrow(
                () -> new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_OUTCOME_MISSING"));
    ObjectNode priorValue = OntologyRefinementInput.ReadingResult.reopen(priorWire).toJson();
    return new PriorExactReuse(
        priorRunId,
        priorValue,
        object(priorValue.get("request"), "prior request receipt"));
  }

  /**
   * Replays only a historical source-use navigation order. The persisted old bytes remain
   * authoritative: a permutation is accepted only when rebuilding the current input in that
   * order produces those exact canonical bytes.
   */
  private static OntologyRefinementInput.PreparedRead replaySourceUseNavigationOrder(
      OntologyRefinementInput.PreparedRead prepared, ObjectNode priorRequest) {
    StructuredModelRequest currentRequest = prepared.request();
    ObjectNode currentInput = prepared.input();
    if (!CANONICAL.encodeCanonical(currentInput).equals(currentRequest.untrustedInputJson())) {
      throw exactReuseInputDrift();
    }

    ImmutableBytes priorInputBytes = strictRequestInput(priorRequest);
    ObjectNode priorInput;
    try {
      JsonNode parsed = CANONICAL.parseStrictJson(priorInputBytes);
      if (!(parsed instanceof ObjectNode object)) {
        throw exactReuseInputDrift();
      }
      priorInput = object;
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (RuntimeException invalid) {
      throw exactReuseInputDrift(invalid);
    }

    ObjectNode reorderedInput = currentInput.deepCopy();
    try {
      LinkedHashMap<String, ObjectNode> currentSourceUses =
          sourceUsesBySourceRef(array(currentInput.get("sourceUses")));
      LinkedHashMap<String, ObjectNode> priorSourceUses =
          sourceUsesBySourceRef(array(priorInput.get("sourceUses")));
      if (!currentSourceUses.keySet().equals(priorSourceUses.keySet())) {
        throw exactReuseInputDrift();
      }

      ArrayNode reorderedSourceUses = reorderedInput.putArray("sourceUses");
      for (Map.Entry<String, ObjectNode> priorUse : priorSourceUses.entrySet()) {
        ObjectNode currentUse = currentSourceUses.get(priorUse.getKey());
        if (!CANONICAL.encodeCanonical(currentUse).equals(CANONICAL.encodeCanonical(priorUse.getValue()))) {
          throw exactReuseInputDrift();
        }
        reorderedSourceUses.add(currentUse.deepCopy());
      }
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (RuntimeException invalid) {
      throw exactReuseInputDrift(invalid);
    }

    ImmutableBytes reorderedInputBytes = CANONICAL.encodeCanonical(reorderedInput);
    if (!reorderedInputBytes.equals(priorInputBytes)) {
      throw exactReuseInputDrift();
    }
    StructuredModelRequest replayedRequest =
        new StructuredModelRequest(
            currentRequest.taskId(),
            currentRequest.taskKind(),
            currentRequest.systemInstructions(),
            priorInputBytes,
            currentRequest.outputJsonSchema(),
            currentRequest.maxOutputBytes());
    return new OntologyRefinementInput.PreparedRead(
        replayedRequest,
        reorderedInput,
        prepared.schema(),
        prepared.sourceMap(),
        replayedRequest.presentedUtf8Bytes());
  }

  private static ImmutableBytes strictRequestInput(ObjectNode priorRequest) {
    try {
      String encoded = text(priorRequest, "inputBase64");
      byte[] decoded = Base64.getDecoder().decode(encoded);
      if (!encoded.equals(Base64.getEncoder().encodeToString(decoded))) {
        throw exactReuseInputDrift();
      }
      return ImmutableBytes.copyOf(decoded);
    } catch (IllegalStateException invalid) {
      throw invalid;
    } catch (RuntimeException invalid) {
      throw exactReuseInputDrift(invalid);
    }
  }

  private static LinkedHashMap<String, ObjectNode> sourceUsesBySourceRef(ArrayNode sourceUses) {
    LinkedHashMap<String, ObjectNode> values = new LinkedHashMap<>();
    for (JsonNode sourceUse : sourceUses) {
      ObjectNode use = object(sourceUse, "source use");
      String sourceRef = text(use, "sourceRef");
      if (values.putIfAbsent(sourceRef, use) != null) {
        throw exactReuseInputDrift();
      }
    }
    return values;
  }

  private static ArrayNode array(JsonNode value) {
    if (!(value instanceof ArrayNode array)) {
      throw exactReuseInputDrift();
    }
    return array;
  }

  private static IllegalStateException exactReuseInputDrift() {
    return new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_INPUT_DRIFT");
  }

  private static IllegalStateException exactReuseInputDrift(RuntimeException cause) {
    return new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_INPUT_DRIFT", cause);
  }

  private OntologyRefinementInput.ReadingResult reuse(Execution execution) {
    ExactReuse receipt = Objects.requireNonNull(execution.exactReuse(), "exact reuse receipt");
    if (!execution.taskKey().equals(receipt.taskKey())
        || !execution.fingerprint().equals(receipt.inputFingerprint())) {
      throw new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_INPUT_DRIFT");
    }
    PriorExactReuse priorExactReuse =
        Objects.requireNonNull(execution.priorExactReuse(), "prior exact reuse");
    AnalysisRunId priorRunId = priorExactReuse.priorRunId();
    ObjectNode priorValue = priorExactReuse.priorValue();
    ObjectNode priorMetadata = object(priorValue.get("metadata"), "prior refinement metadata");
    if (!execution.taskKey().equals(text(priorValue, "taskKey"))
        || !execution.kind().equals(text(priorValue, "kind"))
        || !execution.fingerprint().equals(text(priorMetadata, "inputFingerprint"))
        || !execution.fingerprint().equals(receipt.inputFingerprint())
        || !CANONICAL
            .encodeCanonical(requestReceipt(execution))
            .equals(
                CANONICAL.encodeCanonical(
                    object(priorValue.get("request"), "prior request receipt")))
        || !execution.task().equals(object(priorMetadata.get("frozenTask"), "prior frozen task"))
        || !execution.modelConfiguration().equals(
            object(priorMetadata.get("modelConfiguration"), "prior model configuration"))
        || !execution.prepared().sourceMap().equals(
            object(priorMetadata.get("sourceMap"), "prior source map"))
        || !priorMetadata.path("requestEnded").isBoolean()
        || !priorMetadata.path("requestEnded").booleanValue()
        || !priorMetadata.path("structureValid").isBoolean()
        || !priorMetadata.path("structureValid").booleanValue()) {
      throw new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_INPUT_DRIFT");
    }

    StructuredModelRawCapture raw =
        store
            .readOntologyRaw(priorRunId, execution.taskKey())
            .orElseThrow(
                () -> new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_RAW_MISSING"));
    if (raw.status() != StructuredModelRawCapture.Status.COMPLETE || raw.capturedUtf8() == null) {
      throw new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_RAW_INCOMPLETE");
    }
    ImmutableBytes rawBytes = raw.capturedUtf8();
    if (!receipt.rawSha256().equals(sha256(rawBytes.copyToByteArray()))) {
      throw new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_RAW_DRIFT");
    }
    JsonNode parsed = CANONICAL.parseStrictJson(rawBytes);
    if (!(parsed instanceof ObjectNode response)
        || !response.equals(object(priorValue.get("response"), "prior saved response"))) {
      throw new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_RESPONSE_DRIFT");
    }

    store.writeOntologyRaw(execution.taskKey(), raw);
    ObjectNode reused =
        result(
                execution,
                raw,
                response,
                List.of(),
                false,
                true,
                true,
                null)
            .toJson();
    ObjectNode metadata = object(reused.get("metadata"), "reused refinement metadata");
    metadata.put("requestClassification", "EXACT_REUSE");
    metadata.set("exactReuse", receipt.toJson());
    JsonNode returnedIdentity = priorMetadata.get("returnedRuntimeIdentity");
    if (returnedIdentity != null) {
      metadata.set("returnedRuntimeIdentity", returnedIdentity.deepCopy());
    }
    store.writeOntologyOutcome(execution.taskKey(), reused);
    return OntologyRefinementInput.ReadingResult.reopen(
        store
            .readOntologyOutcome(execution.taskKey())
            .orElseThrow(
                () -> new IllegalStateException("ONTOLOGY_REFINEMENT_EXACT_REUSE_PERSIST_MISSING")));
  }

  private OntologyRefinementInput.ReadingResult existing(Execution execution) {
    var saved = store.readOntologyOutcome(execution.taskKey());
    if (saved.isPresent()) {
      OntologyRefinementInput.ReadingResult result =
          OntologyRefinementInput.ReadingResult.reopen(saved.orElseThrow());
      ObjectNode value = result.toJson();
      if (!execution.taskKey().equals(text(value, "taskKey"))
          || !execution.kind().equals(text(value, "kind"))
          || !execution.fingerprint().equals(text(object(value.get("metadata"), "saved metadata"), "inputFingerprint"))) {
        throw new IllegalStateException("ONTOLOGY_REFINEMENT_JOB_INPUT_DRIFT");
      }
      return result;
    }
    if (store.readOntologyStarted(execution.taskKey()).isPresent()
        || store.readOntologyRaw(execution.taskKey()).isPresent()) {
      StructuredModelRawCapture raw = store.readOntologyRaw(execution.taskKey()).orElse(null);
      return result(
          execution,
          raw,
          null,
          List.of("ONTOLOGY_REFINEMENT_JOB_UNCERTAIN_STARTED"),
          true,
          false,
          false,
          null);
    }
    return null;
  }

  private OntologyRefinementInput.ReadingResult call(
      OntologyRefinementInput.Budget budget, Execution execution,
      ReadingBudgetBinding readingBudget) {
    String physicalKey = readingBudget == null ? null
        : store.ontologyReadingAttemptKey(PROVIDER_KEY, execution.taskKey(), execution.fingerprint());
    try {
      if (readingBudget != null && execution.recordCorrectionAttempt() == null) {
        ObjectNode logicalIdentity = JsonNodeFactory.instance.objectNode();
        logicalIdentity.put("domain", "ontology-reading-refinement-logical-task-v1");
        logicalIdentity.put("taskKey", execution.taskKey());
        store.reserveOntologyReadingStart(readingBudget, physicalKey,
            sha256(CANONICAL.encodeCanonical(logicalIdentity).copyToByteArray()));
      } else if (readingBudget != null) {
        RecordCorrectionAttempt correction = execution.recordCorrectionAttempt();
        if(correction.supplemental()!=null)store.reserveOntologySupplementalCorrectionStart(readingBudget,correction.supplemental(),physicalKey,execution.taskKey(),execution.fingerprint());
        else store.reserveOntologyReadingRecordStart(readingBudget, correction.stableIdentity(),
            correction.round(), physicalKey, execution.taskKey(), execution.fingerprint());
      } else if (execution.recordCorrectionAttempt() == null) {
        store.reserveOntologyRefinementStart(
            budget.planId(), execution.reservationKey(), budget.maxStarts(), budget.maxConcurrency());
      } else {
        RecordCorrectionAttempt correction = execution.recordCorrectionAttempt();
        store.reserveOntologyRefinementRecordStart(
            budget.planId(),
            correction.stableIdentity(),
            correction.round(),
            execution.reservationKey(),
            execution.taskKey(),
            execution.fingerprint(),
            budget.maxStarts(),
            budget.maxConcurrency());
      }
    } catch (IllegalStateException rejected) {
      String code = code(rejected);
      if (readingBudget == null && RESERVATION_DIAGNOSTICS.contains(code)) {
        return result(execution, null, null, List.of(code), false, false, false, null);
      }
      if (readingBudget != null && READING_RESERVATION_DIAGNOSTICS.contains(code)) {
        OntologyRefinementInput.ReadingResult rejectedResult =
            result(execution, null, null, List.of(code), false, false, false, null);
        store.writeOntologyOutcome(execution.taskKey(), rejectedResult.toJson());
        return OntologyRefinementInput.ReadingResult.reopen(
            store.readOntologyOutcome(execution.taskKey())
                .orElseThrow(() -> new IllegalStateException("ONTOLOGY_REFINEMENT_OUTCOME_PERSIST_MISSING")));
      }
      throw rejected;
    }

    store.writeOntologyStarted(execution.taskKey(), started(execution));
    AtomicReference<StructuredModelRawCapture> observed = new AtomicReference<>();
    AtomicReference<RuntimeException> captureFailure = new AtomicReference<>();
    StructuredModelResponse reply;
    try {
      reply =
          binding
              .provider()
              .generate(
                  execution.prepared().request(),
                  raw -> {
                    if (readingBudget == null) {
                      observeRaw(execution.taskKey(), observed, raw);
                    } else {
                      try {
                        observeRaw(execution.taskKey(), observed, raw);
                      } catch (RuntimeException failure) {
                        captureFailure.compareAndSet(null, failure);
                        throw failure;
                      }
                    }
                  });
    } catch (StructuredModelProviderFailure failure) {
      if (captureFailure.get() != null) throw captureFailure.get();
      StructuredModelRawCapture raw = rawForFailure(execution.taskKey(), observed, failure);
      if (readingBudget != null
          && (failure.requestStarted() || raw.status() == StructuredModelRawCapture.Status.COMPLETE)) {
        store.observeOntologyReadingStart(readingBudget, physicalKey);
      }
      // A proven local capacity rejection has no active request. Keep its spent reservation,
      // but do not let it permanently consume a concurrency permit. Generic UNKNOWN stays open.
      boolean knownNotDispatched = "INPUT_CAPACITY_EXCEEDED".equals(failure.reasonCode())
          && !failure.requestStarted() && raw.status() == StructuredModelRawCapture.Status.NOT_AVAILABLE;
      boolean terminal = readingBudget == null
          ? !failure.requestStarted() || failure.requestEnded()
          : failure.requestEnded() || knownNotDispatched;
      OntologyRefinementInput.ReadingResult result =
          persist(
              budget,
              execution,
              result(
                  execution,
                  raw,
                  null,
                  List.of(failure.reasonCode()),
                  failure.requestStarted(),
                  failure.requestEnded(),
                  false,
                  null),
              terminal, readingBudget, physicalKey);
      if (SHARED_FAILURES.contains(failure.reasonCode())) {
        throw failure;
      }
      return result;
    } catch (RuntimeException unexpected) {
      if (captureFailure.get() != null) throw captureFailure.get();
      StructuredModelRawCapture raw = ensureRawSaved(execution.taskKey(), observed);
      if (readingBudget != null && raw.status() == StructuredModelRawCapture.Status.COMPLETE) {
        store.observeOntologyReadingStart(readingBudget, physicalKey);
      }
      return persist(
          budget,
          execution,
          result(
              execution,
              raw,
              null,
              List.of(code(unexpected, "ONTOLOGY_REFINEMENT_PROVIDER_UNCERTAIN")),
              true,
              false,
              false,
              null),
          false, readingBudget, physicalKey);
    }

    if (captureFailure.get() != null) throw captureFailure.get();
    if (readingBudget != null) {
      store.observeOntologyReadingStart(readingBudget, physicalKey);
    }
    StructuredModelRawCapture raw = ensureRawSaved(execution.taskKey(), observed);
    ResponseValidation response;
    try {
      response = validateResponse(execution.prepared(), reply, raw);
    } catch (RuntimeException invalid) {
      return persist(
          budget,
          execution,
          result(
              execution,
              raw,
              null,
              List.of(code(invalid, "ONTOLOGY_REFINEMENT_RESPONSE_INVALID")),
              true,
              true,
              false,
              reply.runtimeIdentity()),
          true, readingBudget, physicalKey);
    }
    return persist(
        budget,
        execution,
        result(
            execution,
            raw,
            response.response(),
            response.diagnosticCodes(),
            true,
            true,
            response.structureValid(),
            reply.runtimeIdentity()),
        true, readingBudget, physicalKey);
  }

  private OntologyRefinementInput.ReadingResult persist(
      OntologyRefinementInput.Budget budget,
      Execution execution,
      OntologyRefinementInput.ReadingResult result,
      boolean terminal,
      ReadingBudgetBinding readingBudget,
      String physicalKey) {
    store.writeOntologyOutcome(execution.taskKey(), result.toJson());
    OntologyRefinementInput.ReadingResult persisted =
        OntologyRefinementInput.ReadingResult.reopen(
            store
                .readOntologyOutcome(execution.taskKey())
                .orElseThrow(() -> new IllegalStateException("ONTOLOGY_REFINEMENT_OUTCOME_PERSIST_MISSING")));
    if (terminal) {
      if (readingBudget == null) {
        store.finishOntologyRefinementStart(budget.planId(), execution.reservationKey());
      } else {
        store.finishOntologyReadingStart(readingBudget, physicalKey, true);
      }
    }
    return persisted;
  }

  private void observeRaw(
      String taskKey,
      AtomicReference<StructuredModelRawCapture> observed,
      StructuredModelRawCapture raw) {
    Objects.requireNonNull(raw, "structured model raw capture");
    if (!observed.compareAndSet(null, raw)) {
      StructuredModelRawCapture first = observed.get();
      if (!first.equals(raw)) {
        throw new IllegalStateException("ONTOLOGY_REFINEMENT_RAW_CAPTURE_MULTIPLE");
      }
      return;
    }
    if (raw.status() != StructuredModelRawCapture.Status.NOT_AVAILABLE) {
      store.writeOntologyRaw(taskKey, raw);
    }
  }

  private StructuredModelRawCapture ensureRawSaved(
      String taskKey, AtomicReference<StructuredModelRawCapture> observed) {
    StructuredModelRawCapture raw = observed.get();
    if (raw == null) {
      observed.compareAndSet(null, StructuredModelRawCapture.unavailable());
      raw = Objects.requireNonNull(observed.get(), "observed raw capture");
    }
    if (raw.status() == StructuredModelRawCapture.Status.NOT_AVAILABLE) {
      store.writeOntologyRaw(taskKey, raw);
    }
    return raw;
  }

  private StructuredModelRawCapture rawForFailure(
      String taskKey,
      AtomicReference<StructuredModelRawCapture> observed,
      StructuredModelProviderFailure failure) {
    StructuredModelRawCapture raw = observed.get();
    if ((raw == null || raw.status() == StructuredModelRawCapture.Status.NOT_AVAILABLE)
        && failure.rawResponse().isPresent()) {
      raw = StructuredModelRawCapture.fromActual(failure.rawResponse().orElseThrow());
      observed.set(raw);
      store.writeOntologyRaw(taskKey, raw);
      return raw;
    }
    return ensureRawSaved(taskKey, observed);
  }

  private static ResponseValidation validateResponse(
      OntologyRefinementInput.PreparedRead prepared,
      StructuredModelResponse reply,
      StructuredModelRawCapture raw) {
    ImmutableBytes responseBytes = reply.responseJson();
    if (raw.status() == StructuredModelRawCapture.Status.COMPLETE) {
      ImmutableBytes capturedCanonical = CANONICAL.canonicalizeStrictJson(raw.capturedUtf8());
      ImmutableBytes replyCanonical = CANONICAL.canonicalizeStrictJson(responseBytes);
      if (!capturedCanonical.equals(replyCanonical)) {
        throw new IllegalArgumentException("ONTOLOGY_REFINEMENT_RAW_CAPTURE_MISMATCH");
      }
      responseBytes = raw.capturedUtf8();
    }
    JsonNode parsed = CANONICAL.parseStrictJson(responseBytes);
    if (!(parsed instanceof ObjectNode response)) {
      throw new IllegalArgumentException("ONTOLOGY_REFINEMENT_RESPONSE_NOT_OBJECT");
    }
    Schema schema =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(prepared.schema());
    if (!schema.validate(response).isEmpty()) {
      return new ResponseValidation(
          response, List.of("ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID"), false);
    }
    return new ResponseValidation(response, List.of(), true);
  }

  private OntologyRefinementInput.ReadingResult result(
      Execution execution,
      StructuredModelRawCapture raw,
      ObjectNode response,
      List<String> diagnosticCodes,
      boolean requestStarted,
      boolean requestEnded,
      boolean structureValid,
      ModelRuntimeIdentityV1 returnedIdentity) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", OntologyRefinementInput.ReadingResult.VERSION);
    value.put("taskKey", execution.taskKey());
    value.put("kind", execution.kind());
    value.set("request", requestReceipt(execution));
    if (raw == null) value.putNull("rawResponse");
    else value.set("rawResponse", rawReceipt(raw));
    if (response == null) value.putNull("response");
    else value.set("response", response.deepCopy());
    ArrayNode diagnostics = value.putArray("diagnostics");
    for (String diagnosticCode : diagnosticCodes) {
      diagnostics.addObject().put("code", diagnosticCode);
    }
    ObjectNode metadata = value.putObject("metadata");
    metadata.put("inputFingerprint", execution.fingerprint());
    metadata.put("providerBindingKey", binding.key());
    metadata.put("quotaScope", binding.quotaScope());
    metadata.set("modelConfiguration", execution.modelConfiguration().deepCopy());
    metadata.set("frozenTask", execution.task().deepCopy());
    // This private persisted map is deliberately not part of StructuredModelRequest input.  It
    // lets a reopened result prove a quoted block's continuous physical location with the
    // existing material locator instead of re-parsing, rescanning, or trusting a model address.
    metadata.set("sourceMap", execution.prepared().sourceMap());
    metadata.put("requestStarted", requestStarted);
    metadata.put("requestEnded", requestEnded);
    metadata.put("structureValid", structureValid);
    metadata.put("rawCaptureStatus", raw == null ? "NOT_AVAILABLE" : raw.status().name());
    if (returnedIdentity == null) metadata.putNull("returnedRuntimeIdentity");
    else metadata.set("returnedRuntimeIdentity", identity(returnedIdentity));
    return new OntologyRefinementInput.ReadingResult(value);
  }

  private static ObjectNode requestReceipt(Execution execution) {
    StructuredModelRequest request = execution.prepared().request();
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-refinement-request-v1");
    value.put("taskId", request.taskId());
    value.put("taskKind", request.taskKind());
    value.put("systemInstructions", request.systemInstructions());
    value.put(
        "inputBase64",
        Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()));
    value.put(
        "schemaBase64",
        Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()));
    value.put("maxOutputBytes", request.maxOutputBytes());
    value.put("presentedUtf8Bytes", request.presentedUtf8Bytes());
    return value;
  }

  private static ObjectNode rawReceipt(StructuredModelRawCapture raw) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("status", raw.status().name());
    value.put("actualBytes", raw.actualBytes());
    value.put("retentionLimitBytes", raw.retentionLimitBytes());
    return value;
  }

  private ObjectNode started(Execution execution) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("schemaVersion", "ontology-refinement-started-v1");
    value.put("taskKey", execution.taskKey());
    value.put("kind", execution.kind());
    value.put("inputFingerprint", execution.fingerprint());
    value.put("providerBindingKey", binding.key());
    value.put("quotaScope", binding.quotaScope());
    value.set("modelConfiguration", execution.modelConfiguration().deepCopy());
    value.put("maxAttempts", 1);
    return value;
  }

  /** Mechanical input witness only. The caller must separately authenticate the historical
   * implementation and its provided-materials route; this value grants no execution authority. */
  public static ObjectNode legacyNativePreflightWitness(ObjectNode outcome, ObjectNode started) {
    ObjectNode metadata = object(outcome.get("metadata"), "historical metadata"), saved = object(outcome.get("request"), "historical request");
    ObjectNode task = object(metadata.get("frozenTask"), "historical task"), model = object(metadata.get("modelConfiguration"), "historical model");
    String key = text(outcome, "taskKey");
    if (!"ontology-refinement-request-v1".equals(text(saved,"schemaVersion"))
        || !"ontology-refinement-started-v1".equals(text(started,"schemaVersion"))
        || !"ONTOLOGY_SCOPED_READ".equals(text(outcome,"kind")) || !key.equals(text(saved,"taskId"))
        || !key.equals(text(started,"taskKey")) || !key.equals(task.path("taskKey").asText())
        || !outcome.path("kind").equals(started.path("kind")) || !outcome.path("kind").equals(saved.path("taskKind"))
        || started.path("maxAttempts").asInt(-1) != 1 || !task.equals(metadata.at("/sourceMap/scopedReadingTask"))
        || !model.equals(started.path("modelConfiguration")) || !model.equals(task.path("modelConfiguration"))
        || !model.path("fastMode").asBoolean() || !"fast".equals(model.path("serviceTier").asText())
        || !"gpt-5.6-luna".equals(model.path("model").asText()) || !"low".equals(model.path("reasoningEffort").asText())
        || !metadata.path("requestStarted").isBoolean() || metadata.path("requestStarted").asBoolean()
        || !metadata.path("requestEnded").isBoolean() || metadata.path("requestEnded").asBoolean()
        || !metadata.path("structureValid").isBoolean() || metadata.path("structureValid").asBoolean()
        || !"NOT_AVAILABLE".equals(metadata.path("rawCaptureStatus").asText())
        || !"NOT_AVAILABLE".equals(outcome.at("/rawResponse/status").asText())
        || !outcome.path("diagnostics").isArray() || outcome.path("diagnostics").size() != 1
        || !"UNKNOWN".equals(outcome.at("/diagnostics/0/code").asText())
        || !metadata.path("providerBindingKey").equals(started.path("providerBindingKey"))
        || !metadata.path("quotaScope").equals(started.path("quotaScope")))
      throw new IllegalArgumentException("NATIVE_HISTORICAL_PREFLIGHT_SHAPE_INVALID");
    StructuredModelRequest request = new StructuredModelRequest(text(saved,"taskId"),text(saved,"taskKind"),text(saved,"systemInstructions"),
        ImmutableBytes.copyOf(Base64.getDecoder().decode(text(saved,"inputBase64"))),
        ImmutableBytes.copyOf(Base64.getDecoder().decode(text(saved,"schemaBase64"))),saved.path("maxOutputBytes").asInt(-1));
    String expected = fingerprint(request,task);
    int length = request.presentedPrompt().length();
    if (!expected.equals(metadata.path("inputFingerprint").asText()) || !expected.equals(started.path("inputFingerprint").asText())
        || saved.path("presentedUtf8Bytes").asLong(-1) != request.presentedUtf8Bytes() || length <= 1_048_576)
      throw new IllegalArgumentException("NATIVE_HISTORICAL_PREFLIGHT_REQUEST_NOT_PROVEN");
    return JsonNodeFactory.instance.objectNode().put("taskKey",key).put("inputFingerprint",expected)
        .put("outcomeSha256",sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()))
        .put("startedSha256",sha256(CANONICAL.encodeCanonical(started).copyToByteArray()))
        .put("promptUtf16CodeUnits",length).put("limitUtf16CodeUnits",1_048_576)
        .put("terminalKind","HISTORICAL_REJECTED_BEFORE_PROCESS_START");
  }

  static String fingerprint(StructuredModelRequest request, ObjectNode frozenTask) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("taskId", request.taskId());
    value.put("taskKind", request.taskKind());
    value.put("systemInstructions", request.systemInstructions());
    value.put(
        "inputBase64",
        Base64.getEncoder().encodeToString(request.untrustedInputJson().copyToByteArray()));
    value.put(
        "schemaBase64",
        Base64.getEncoder().encodeToString(request.outputJsonSchema().copyToByteArray()));
    value.put("maxOutputBytes", request.maxOutputBytes());
    value.set("modelConfiguration", object(frozenTask.get("modelConfiguration"), "model configuration"));
    // The full frozen recipe retains PATCH target, preimage and named-error bindings as well.
    value.set("frozenTask", frozenTask.deepCopy());
    return sha256(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  private static void validateBudget(OntologyRefinementInput.Budget budget) {
    if (budget.maxStarts() > MAX_STARTS
        || budget.maxConcurrency() > MAX_CONCURRENCY
        || budget.maxConcurrency() > budget.maxStarts()) {
      throw new IllegalArgumentException("ontology refinement budget exceeds execution limits");
    }
  }

  private static void validateReadingBudget(
      OntologyRefinementInput.Budget budget, ReadingBudgetBinding readingBudget) {
    if (budget.maxStarts() < 1 || budget.maxConcurrency() < 1
        || budget.maxConcurrency() > budget.maxStarts()
        || budget.maxStarts() > readingBudget.maxStarts()
        || budget.maxConcurrency() > readingBudget.maxConcurrency()) {
      throw new IllegalArgumentException("ontology refinement budget exceeds shared reading limits");
    }
  }

  private static void validateTaskScope(OntologyRefinementInput.Scope inputScope, ObjectNode task) {
    JsonNode values = task.get("scopeTaskRefs");
    if (!(values instanceof ArrayNode scopeTaskRefs) || scopeTaskRefs.isEmpty()) {
      throw new IllegalArgumentException("prepared refinement task scope is invalid");
    }
    for (JsonNode taskRef : scopeTaskRefs) {
      if (!taskRef.isTextual() || !inputScope.taskRefs().contains(taskRef.textValue())) {
        throw new IllegalArgumentException("prepared refinement task is outside frozen input scope");
      }
    }
  }

  private static void validateNormalConfiguration(ObjectNode configuration) {
    Set<String> fields = new HashSet<>();
    configuration.fieldNames().forEachRemaining(fields::add);
    if (!fields.equals(Set.of("model", "reasoningEffort", "serviceTier", "fastMode"))
        || text(configuration, "model").isBlank()
        || text(configuration, "reasoningEffort").isBlank()
        || !"default".equals(text(configuration, "serviceTier"))
        || !configuration.path("fastMode").isBoolean()
        || configuration.path("fastMode").booleanValue()) {
      throw new IllegalArgumentException("refinement model configuration is not normal speed");
    }
  }

  private static void validateScopedFastConfiguration(ObjectNode configuration) {
    Set<String> fields = new HashSet<>();
    configuration.fieldNames().forEachRemaining(fields::add);
    if (!fields.equals(Set.of("model", "reasoningEffort", "serviceTier", "fastMode"))
        || text(configuration, "model").isBlank()
        || text(configuration, "reasoningEffort").isBlank()
        || !"fast".equals(text(configuration, "serviceTier"))
        || !configuration.path("fastMode").isBoolean()
        || !configuration.path("fastMode").booleanValue()) {
      throw new IllegalArgumentException("refinement model configuration is not scoped fast");
    }
  }

  private static void verifyRecordCorrectionAttempt(
      ObjectNode sourceMap, RecordCorrectionAttempt correction) {
    JsonNode privateMarker = sourceMap.get("recordCorrection");
    if (correction == null) {
      if (privateMarker != null) {
        throw new IllegalArgumentException("unbound record correction prepared request");
      }
      return;
    }
    if (!(privateMarker instanceof ObjectNode marker)
        || !correction.stableIdentity().equals(marker.path("stableIdentity").asText())
        || correction.round() != marker.path("round").asInt(-1)
        || marker.size() != 2) {
      throw new IllegalArgumentException("record correction prepared request drift");
    }
    if(correction.supplemental()!=null && (!OntologyRefinementMaterial.usesMechanicallyGroundedActualUseStrategy(sourceMap.path("nativeCurrentValidation").asText())
        || !correction.supplemental().descriptor().equals(sourceMap.path("nativeSupplementalCorrectionAllowance"))
        || !supplementalCorrectionScope(correction.supplemental()).equals(sourceMap.at("/scopedReadingTask/scopeRef").asText())))
      throw new IllegalArgumentException("supplemental correction frozen binding differs");
  }

  static String supplementalCorrectionScope(PrivateModelJobResultStore.SupplementalCorrectionBinding binding) {
    return "native-record-correction:"+binding.stableIdentity()+":"+sha256(CANONICAL.encodeCanonical(binding.descriptor()).copyToByteArray());
  }

  private static ObjectNode identity(ModelRuntimeIdentityV1 runtime) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("upstreamProvider", runtime.upstreamProvider());
    value.put("model", runtime.model());
    value.put("reasoningEffort", runtime.reasoningEffort());
    value.put("sandbox", runtime.sandbox());
    return value;
  }

  private static String code(RuntimeException failure) {
    return code(failure, "ONTOLOGY_REFINEMENT_PROVIDER_UNCERTAIN");
  }

  private static String code(RuntimeException failure, String fallback) {
    String message = failure.getMessage();
    return message == null || message.isBlank() || !message.matches("[A-Z0-9_:-]{3,160}")
        ? fallback
        : message;
  }

  private static ObjectNode object(JsonNode value, String label) {
    if (!(value instanceof ObjectNode object)) {
      throw new IllegalArgumentException(label + " must be an object");
    }
    return object;
  }

  private static String text(ObjectNode value, String field) {
    JsonNode fieldValue = value.get(field);
    if (fieldValue == null || !fieldValue.isTextual() || fieldValue.textValue().isBlank()) {
      throw new IllegalArgumentException(field + " must be nonblank text");
    }
    return fieldValue.textValue();
  }

  private static String sha256(String value) {
    return sha256(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String sha256(byte[] value) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(value);
      StringBuilder result = new StringBuilder(64);
      for (byte b : digest) result.append(String.format("%02x", b));
      return result.toString();
    } catch (NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private record Execution(
      String taskKey,
      String kind,
      OntologyRefinementInput.PreparedRead prepared,
      ObjectNode task,
      ObjectNode modelConfiguration,
      String fingerprint,
      String reservationKey,
      ExactReuse exactReuse,
      PriorExactReuse priorExactReuse,
      RecordCorrectionAttempt recordCorrectionAttempt) {}

  /** Stable identity and finite round attached privately to one correction PATCH request. */
  public record RecordCorrectionAttempt(String stableIdentity, int round,
      PrivateModelJobResultStore.SupplementalCorrectionBinding supplemental) {
    public RecordCorrectionAttempt(String stableIdentity,int round) {this(stableIdentity,round,null);}
    public RecordCorrectionAttempt {
      if (stableIdentity == null || !stableIdentity.matches("[0-9a-f]{64}") || round < 1
          || supplemental==null && round>3
          || supplemental!=null && (round!=4 || !stableIdentity.equals(supplemental.stableIdentity()))) {
        throw new IllegalArgumentException("record correction attempt is invalid");
      }
    }
  }

  private record PriorExactReuse(
      AnalysisRunId priorRunId, ObjectNode priorValue, ObjectNode request) {
    private PriorExactReuse {
      priorValue = Objects.requireNonNull(priorValue, "prior exact reuse outcome").deepCopy();
      request = Objects.requireNonNull(request, "prior exact reuse request").deepCopy();
    }
  }

  private record ResponseValidation(
      ObjectNode response, List<String> diagnosticCodes, boolean structureValid) {
    private ResponseValidation {
      response = Objects.requireNonNull(response, "parsed refinement response").deepCopy();
      diagnosticCodes = List.copyOf(diagnosticCodes);
    }
  }
}
