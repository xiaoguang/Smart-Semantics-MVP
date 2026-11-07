package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTarget.RecordedAttempt;
import org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTarget.VerifiedCurrentEditTarget;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.Budget;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.PreparedRead;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.ReadingResult;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.Scope;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore.ReadingBudgetBinding;

/** The authenticated current-target seam for bounded capture and saved PATCH evaluation. */
public final class OntologyCurrentRecordCorrection {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final List<String> MIRRORS = List.of("/effectiveCatalog/relations", "/effectiveCatalog/records",
      "/presentationData/normalizedRecords/relations", "/presentationData/normalizedRecords/records");

  private OntologyCurrentRecordCorrection() {}

  /** Validates only the saved acceptance declaration; it grants no adoption authority. */
  public static void precheckAcceptanceDeclaration(ObjectNode acceptance, ObjectNode plannedCandidate,
      String expectedAuthor, String expectedCurrentEditBeforeSha256, String expectedViewBeforeSha256) {
    OntologyCurrentPatchAcceptance.precheckDeclaration(acceptance, plannedCandidate, expectedAuthor,
        expectedCurrentEditBeforeSha256, expectedViewBeforeSha256);
  }

  /**
   * Executes one issued current PATCH using the caller's frozen scope, shared budget and actual
   * configured refiner. Target/source authentication precedes preparation or journal inspection.
   * The returned capture remains a candidate and does not accept or publish a correction.
   */
  public static NewExecution executeNew(VerifiedCurrentEditTarget target, CurrentPolicy policy,
      VerifiedSourceTextSet sources, AnalysisRunId candidateRun, PrivateModelJobResultStore candidateJournal,
      Scope scope, Budget budget, ReadingBudgetBinding readingBudget,
      OntologyBusinessRefiner actualRefiner, boolean scopedFast) {
    require(target != null, "authenticated current target required");
    Objects.requireNonNull(policy, "current correction policy");
    Objects.requireNonNull(sources, "frozen source texts");
    target.requireCurrentPolicy(policy);
    target.requireCurrentSources(sources);
    return executePreparedNew(policy, sources, target.recordedAttempts(), candidateRun, candidateJournal,
        scope, budget, readingBudget, actualRefiner, scopedFast);
  }

  // Mechanical execution below the authenticated public boundary; these arguments confer no
  // independent current-target or source authority and cannot construct a saved Evaluation.
  private static NewExecution executePreparedNew(CurrentPolicy policy, VerifiedSourceTextSet sources,
      List<RecordedAttempt> recordedAttempts, AnalysisRunId candidateRun, PrivateModelJobResultStore journal,
      Scope scope, Budget budget, ReadingBudgetBinding readingBudget,
      OntologyBusinessRefiner refiner, boolean scopedFast) {
    Objects.requireNonNull(refiner, "actual current refiner").requireJournal(candidateRun, journal);
    require(policy.nextRecipe() != null, "current PATCH recipe required");
    int round = policy.nextRecipe().round();
    require(round >= 1 && round <= 3 && recordedAttempts.size() == round - 1,
        "current PATCH round does not follow authenticated history");
    PreparedRead prepared = OntologySavedCurrentPatch.prepare(policy, sources);
    String stable = policy.originAnchor().stableIdentity();
    String taskKey = prepared.request().taskId();
    String fingerprint = OntologyBusinessRefiner.fingerprint(prepared.request(), policy.nextRecipe().taskTemplate());
    ObjectNode snapshot = journal.ontologyRefinementRecordAttemptSnapshot(stable, 3);
    int used = snapshot.path("usedAttempts").asInt(-1);
    JsonNode occupied = snapshot.path("occupiedRounds");
    require(used >= 0 && used <= 3 && occupied.isArray() && occupied.size() == used,
        "current record ledger shape differs");
    for (int index = 0; index < used; index++) {
      require(occupied.get(index).isInt() && occupied.get(index).intValue() == index + 1,
          "current record ledger has a missing or additional round");
    }
    for (int index = 0; index < recordedAttempts.size(); index++) {
      RecordedAttempt prior = recordedAttempts.get(index);
      require(prior.round() == index + 1, "authenticated history order differs");
      requireOrigin(journal, stable, prior.round(), prior.runId(), prior.taskKey(), prior.inputFingerprint());
    }
    boolean existing = journal.readOntologyOutcome(taskKey).isPresent()
        || journal.readOntologyStarted(taskKey).isPresent() || journal.readOntologyRaw(taskKey).isPresent();
    require(used == round - 1 || (existing && used == round),
        "current PATCH launch would skip or repeat an occupied round");
    if (used == round) requireOrigin(journal, stable, round, candidateRun.value(), taskKey, fingerprint);
    var attempt = new OntologyBusinessRefiner.RecordCorrectionAttempt(stable, round);
    var execution = refiner.executeBoundedCurrentWithReport(scope, budget, List.of(prepared),
        Map.of(taskKey, attempt), readingBudget, scopedFast);
    require(execution.readings().size() == 1, "current PATCH execution result count differs");
    return new NewExecution(prepared, execution.readings().get(0), execution.modelStarts());
  }

  private static void requireOrigin(PrivateModelJobResultStore journal, String stable, int round,
      String runId, String taskKey, String fingerprint) {
    ObjectNode origin = journal.ontologyRefinementRecordAttemptOrigin(stable, round, 3)
        .orElseThrow(() -> new IllegalArgumentException("current record ledger origin missing"));
    require(stable.equals(origin.path("stableIdentity").asText()) && round == origin.path("round").asInt(-1)
        && runId.equals(origin.path("runId").asText()) && taskKey.equals(origin.path("taskKey").asText())
        && fingerprint.equals(origin.path("inputFingerprint").asText()), "current record ledger origin differs");
  }

  /** Actual per-invocation capture result; no target/source/adoption authority is granted by it. */
  public static final class NewExecution {
    private final PreparedRead prepared;
    private final ReadingResult reading;
    private final int modelStarts;

    private NewExecution(PreparedRead prepared, ReadingResult reading, int modelStarts) {
      this.prepared = prepared;
      this.reading = reading;
      this.modelStarts = modelStarts;
    }

    public PreparedRead prepared() { return prepared; }
    public ReadingResult reading() { return reading; }
    public int modelStarts() { return modelStarts; }
  }

  /** Authenticates the saved capture and optional exact acceptance; never starts a new request. */
  public static Evaluation evaluateSaved(VerifiedCurrentEditTarget target, CurrentPolicy policy,
      VerifiedSourceTextSet sources, AnalysisRunId candidateRun, PrivateModelJobResultStore candidateJournal,
      ObjectNode acceptanceOrNull, String frozenAuthorOrNull) {
    require(target != null, "authenticated current target required");
    Objects.requireNonNull(policy, "current correction policy");
    Objects.requireNonNull(sources, "frozen source texts");
    require((acceptanceOrNull == null) == (frozenAuthorOrNull == null), "acceptance/author binding incomplete");
    target.requireCurrentPolicy(policy);
    target.requireCurrentSources(sources);
    var candidate = OntologySavedCurrentPatch.reopen(policy, sources, candidateRun, candidateJournal);
    OntologyCurrentPatchAcceptance.Decision acceptance = null;
    if (acceptanceOrNull != null) {
      try {
        acceptance = OntologyCurrentPatchAcceptance.verify(policy, candidate, acceptanceOrNull, frozenAuthorOrNull);
      } catch (IllegalArgumentException mismatch) {
        throw new AcceptanceMismatchException();
      }
    }
    ObjectNode before = target.fullCurrentBefore();
    ObjectNode candidateAfter = candidate.after();
    ObjectNode effectiveAfter = before;
    ObjectNode view = target.derivedView();
    ArrayNode issues = JSON.arrayNode();
    String disposition = acceptance == null ? "PENDING_ACCEPTANCE" : acceptance.decision();
    boolean applied = false;
    ObjectNode carry = null;
    if (acceptance != null && "APPLY".equals(acceptance.decision())) {
      try {
        target.requireUnchangedProjectionDependencies(candidateAfter);
      } catch (IllegalArgumentException changedDependencies) {
        disposition = "DEPENDENCIES_CHANGED";
        issue(issues, "CURRENT_PROJECTION_DEPENDENCIES_CHANGED", changedDependencies.getMessage());
      }
      if ("APPLY".equals(disposition)) {
        try {
          ObjectNode replacement = replaceAcceptedRecord(view, target.publicCurrentBefore(), candidateAfter);
          ObjectNode witness = carryForward(target, candidateAfter);
          view = replacement;
          effectiveAfter = candidateAfter;
          applied = true;
          carry = witness;
        } catch (IllegalArgumentException unsupportedProjection) {
          disposition = "VIEW_PROJECTION_UNSUPPORTED";
          issue(issues, "CURRENT_VIEW_REPLACEMENT_UNSUPPORTED", unsupportedProjection.getMessage());
        }
      }
    }
    ObjectNode receipt = JSON.objectNode().put("schemaVersion", "ontology-current-record-correction-binding-v1")
        .put("stableIdentity", target.stableIdentity()).put("policySha256", candidate.policySha256())
        .put("retainedNativeBeforeSha256", target.retainedNativeSha256())
        .put("currentEditBeforeSha256", target.fullCurrentSha256()).put("viewBeforeSha256", target.publicCurrentSha256())
        .put("disposition", disposition).put("applied", applied).put("effectiveAfterSha256", hash(effectiveAfter));
    receipt.set("currentCheckpoint", OntologyPublicationSupport.metadataNode(target.currentCheckpoint()));
    receipt.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(target.handoffCheckpoint()));
    receipt.putObject("candidate").put("runId", candidate.runId().value())
        .put("taskKey", candidate.taskKey()).put("inputFingerprint", candidate.inputFingerprint())
        .put("startedSha256", candidate.startedSha256()).put("outcomeSha256", candidate.outcomeSha256())
        .put("rawSha256", candidate.rawSha256()).put("afterSha256", candidate.afterSha256())
        .put("sourceReceiptsSha256", hash(candidate.sourceReceipts()));
    receipt.set("sourceReceipts", candidate.sourceReceipts());
    candidate.changedFields().forEach(receipt.putArray("changedFields")::add);
    receipt.set("acceptance", acceptance == null ? JSON.nullNode() : acceptance.toJson());
    receipt.set("carryForwardWitness", carry == null ? JSON.nullNode() : carry);
    receipt.set("issues", issues);
    String id = text(before, "id");
    receipt.put("publicEffectiveAfterSha256", hash(unique(view.at("/effectiveCatalog/relations"), id)));
    ObjectNode wrapper = JSON.objectNode().put("schemaVersion", "ontology-current-record-correction-wrapper-v1");
    wrapper.set("sourceBasis", OntologyPublicationSupport.metadataNode(target.sourceBasis()));
    wrapper.set("publishedScope", target.publishedScope());
    wrapper.set("derivedView", view);
    wrapper.set("currentRecordCorrection", receipt);
    ObjectNode privateRecord = wrapper.putObject("privateCurrentRecord");
    privateRecord.set("beforeFull", before);
    privateRecord.set("candidateAfterFull", candidateAfter);
    privateRecord.set("effectiveAfterFull", effectiveAfter.deepCopy());
    wrapper.set("historicalOutput", OntologyPublicationSupport.metadataNode(target.originalOutput()));
    return new Evaluation(wrapper, target.originalOutput(), target.sourceBasis(),
        List.of(target.currentCheckpoint(), target.handoffCheckpoint()));
  }

  /** The exact acceptance verifier rejected its candidate, declaration, receipts or permissions. */
  public static final class AcceptanceMismatchException extends IllegalArgumentException {
    private AcceptanceMismatchException() { super("CURRENT_PATCH_ACCEPTANCE_MISMATCH"); }
  }

  /** Issued only by the authenticated saved-candidate path; an external JSON marker is not a cap. */
  public static final class Evaluation {
    private final ObjectNode wrapper;
    private final OntologyRunOutput original;
    private final SelectedSourceBasis basis;
    private final List<ModulePublicationReference> upstream;

    private Evaluation(ObjectNode wrapper, OntologyRunOutput original, SelectedSourceBasis basis,
        List<ModulePublicationReference> upstream) {
      this.wrapper = wrapper;
      this.original = original;
      this.basis = basis;
      this.upstream = List.copyOf(upstream);
    }

    public ObjectNode wrapper() { return wrapper.deepCopy(); }
    public ObjectNode derivedView() { return ((ObjectNode) wrapper.path("derivedView")).deepCopy(); }
    public OntologyRunOutput originalOutput() { return original; }
    public SelectedSourceBasis sourceBasis() { return basis; }
    public ObjectNode publishedScope() { return ((ObjectNode) wrapper.path("publishedScope")).deepCopy(); }
    public List<ModulePublicationReference> upstreamRefs() { return upstream; }
    public ObjectNode fullCandidateAfter() { return ((ObjectNode) wrapper.at("/privateCurrentRecord/candidateAfterFull")).deepCopy(); }
    public ObjectNode candidateReceipt() { return ((ObjectNode) wrapper.at("/currentRecordCorrection/candidate")).deepCopy(); }
    public ObjectNode acceptanceOrNull() {
      JsonNode value = wrapper.at("/currentRecordCorrection/acceptance");
      return value instanceof ObjectNode object ? object.deepCopy() : null;
    }
    public String disposition() { return wrapper.at("/currentRecordCorrection/disposition").textValue(); }
    public boolean applied() { return wrapper.at("/currentRecordCorrection/applied").booleanValue(); }
  }

  /** Pure component seam. This replacement alone authenticates neither a target nor acceptance. */
  static ObjectNode replaceAcceptedRecord(ObjectNode view, ObjectNode beforePublic, ObjectNode afterFull) {
    Objects.requireNonNull(view); Objects.requireNonNull(beforePublic); Objects.requireNonNull(afterFull);
    String id = text(beforePublic, "id");
    require(id.equals(text(beforePublic, "key")) && "relations".equals(text(beforePublic, "kind"))
        && id.equals(text(afterFull, "id")) && id.equals(text(afterFull, "key"))
        && "relations".equals(text(afterFull, "kind")), "replacement identity differs");
    ObjectNode afterPublic = publicRecord(view, afterFull);
    ObjectNode result = view.deepCopy();
    for (int mirror = 0; mirror < MIRRORS.size(); mirror++) {
      JsonNode values = result.at(MIRRORS.get(mirror));
      if (values.isMissingNode() && mirror >= 2) continue;
      require(values instanceof ArrayNode, "current record mirror unavailable");
      ArrayNode rows = (ArrayNode) values;
      int selected = -1;
      for (int index = 0; index < rows.size(); index++) {
        JsonNode row = rows.get(index);
        if (!matches(row, id)) continue;
        require(selected == -1 && same(row, beforePublic), "current record mirror duplicated or drifted");
        selected = index;
      }
      require(selected >= 0, "current record mirror member missing");
      rows.set(selected, afterPublic.deepCopy());
    }
    for (ObjectNode graph : graphs(result)) {
      for (JsonNode value : graph.path("edges")) {
        if (!(value instanceof ObjectNode edge) || !edgeMatches(edge, id)) continue;
        if (edge.hasNonNull("fieldConnections")) {
          JsonNode original = edge.get("fieldConnections");
          String sourceField = same(original, beforePublic.get("connections")) ? "connections"
              : same(original, beforePublic.get("fieldConnections")) ? "fieldConnections" : null;
          require(sourceField != null && afterPublic.has(sourceField), "target edge connection provenance unsupported");
          edge.set("fieldConnections", afterPublic.get(sourceField).deepCopy());
        }
        if (beforePublic.path("name").isTextual() && edge.path("label").isTextual()
            && edge.path("label").equals(beforePublic.path("name")) && afterPublic.path("name").isTextual()) {
          edge.set("label", afterPublic.get("name").deepCopy());
        }
      }
    }
    return result;
  }

  private static ObjectNode publicRecord(ObjectNode view, ObjectNode record) {
    require(view.at("/effectiveCatalog/objects") instanceof ArrayNode, "current object menu unavailable");
    ObjectNode envelope = JSON.objectNode();
    ObjectNode effective = envelope.putObject("effectiveCatalog");
    effective.set("objects", view.at("/effectiveCatalog/objects").deepCopy());
    effective.putArray("relations").add(record.deepCopy());
    effective.putArray("records").add(record.deepCopy());
    envelope.putObject("presentationData");
    envelope.putArray("dispositions");
    return (ObjectNode) OntologyCatalogPublisher.publicCurrentBusinessViewV2(envelope).at("/effectiveCatalog/relations/0");
  }

  private static List<ObjectNode> graphs(ObjectNode view) {
    List<ObjectNode> result = new ArrayList<>();
    JsonNode effective = view.path("effectiveCatalog");
    if (effective.path("overviewGraph") instanceof ObjectNode graph) result.add(graph);
    for (String collection : List.of("scopes", "scenarios")) {
      for (JsonNode scope : effective.path(collection)) {
        if (scope.path("view").path("graph") instanceof ObjectNode graph) result.add(graph);
      }
    }
    return result;
  }

  private static boolean edgeMatches(ObjectNode edge, String id) {
    for (String field : List.of("recordRef", "relationKey", "lineRef"))
      if (id.equals(edge.path(field).asText())) return true;
    return false;
  }

  private static boolean matches(JsonNode record, String id) {
    return id.equals(record.path("id").asText()) || id.equals(record.path("key").asText());
  }

  private static ObjectNode unique(JsonNode values, String id) {
    require(values instanceof ArrayNode, "current relations unavailable");
    ObjectNode selected = null;
    for (JsonNode value : values) {
      if (!matches(value, id)) continue;
      require(selected == null && value instanceof ObjectNode, "current relation identity duplicated");
      selected = (ObjectNode) value;
    }
    require(selected != null, "current relation identity missing");
    return selected;
  }

  private static ObjectNode carryForward(VerifiedCurrentEditTarget target, ObjectNode after) {
    ObjectNode witness = JSON.objectNode().put("schemaVersion", "ontology-current-record-projection-carry-v1")
        .put("ruleVersion", "CURRENT_PROJECTION_DEPENDENCIES_V1").put("beforeSha256", target.fullCurrentSha256())
        .put("afterSha256", hash(after)).put("unchangedDependenciesSha256", hash(OntologyCurrentRecordTarget.dependencySnapshot(after)))
        .put("projectionWitnessesSha256", hash(target.projectionInputWitnesses()));
    witness.set("currentCheckpoint", OntologyPublicationSupport.metadataNode(target.currentCheckpoint()));
    return witness;
  }

  private static void issue(ArrayNode issues, String code, String detail) {
    issues.addObject().put("code", code).put("detail", detail == null ? code : detail);
  }
  private static boolean same(JsonNode left, JsonNode right) {
    return left != null && right != null && CANONICAL.encodeCanonical(left).equals(CANONICAL.encodeCanonical(right));
  }
  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(value).copyToByteArray());
  }
  private static String text(ObjectNode node, String field) {
    JsonNode value = node.get(field);
    require(value != null && value.isTextual() && !value.textValue().isBlank(), "current record field missing: " + field);
    return value.textValue();
  }
  private static void require(boolean condition, String message) {
    if (!condition) throw new IllegalArgumentException("CURRENT_RECORD_CORRECTION: " + message);
  }
}
