package org.sourceanalysis.app.adapter.cli;

import org.sourceanalysis.app.analysis.knowledge.OntologyCitationLifecycleContract;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.TechnicalRunOutput;

/** A bounded, path-free projection of the saved ontology request and output. */
final class SourceAnalysisCliCommandResult {
  private static final ObjectMapper JSON = new ObjectMapper();

  private SourceAnalysisCliCommandResult() {}

  static String nativeReviewJson(String base, ObjectNode report) throws JsonProcessingException {
    ObjectNode result = (ObjectNode) JSON.readTree(base);
    result.put("stage", "ONTOLOGY_SECOND_READING").put("admission", "WITHHELD");
    result.withObject("/scope").put("mode", "NATIVE_READING_SELECTED_DUTIES")
        .put("requiredScopeCompleteMeaning", "THIS_READING_SCOPE_COMPLETION_NOT_SEMANTIC_ADMISSION");
    ObjectNode current = result.putObject("nativeSecondReading");
    ObjectNode counts = result.withObject("/counts");
    if (report == null) current.put("state", "NOT_RECORDED");
    else {
      current.put("state", "RECORDED");
      for (String field : List.of("modelStarts", "newModelStarts", "startAttempts", "unknownStarts"))
        current.set(field, report.path(field).deepCopy());
      counts.set("physicalStarts", report.path("modelStarts").deepCopy());
      counts.set("newPhysicalStarts", report.path("newModelStarts").deepCopy());
      counts.put("stageTasks", report.path("tasks").size());
      if (report.path("dispositions").isArray()) current.set("dispositions",
          org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition.publicLiveDispositionSummary(
              (ArrayNode) report.path("dispositions")));
    }
    return JSON.writeValueAsString(result);
  }

  static String json(String operation, AnalysisRunRequest request, AnalysisRunReference run,
      AnalysisRunOutput output) throws JsonProcessingException {
    return json(operation, request, run, output, Set.of());
  }

  static String json(String operation, AnalysisRunRequest request, AnalysisRunReference run,
      AnalysisRunOutput output, Set<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind> stageKinds)
      throws JsonProcessingException {
    OntologyRunInputs inputs = request.ontologyInputs();
    OntologyRunOutput ontology = output == null ? null : output.ontologyOutput();
    ObjectNode result = JSON.createObjectNode();
    boolean scoped = inputs.scopeSelection() != null;
    result.put("schemaVersion", scoped ? "source-analysis-command-result-v4" : "source-analysis-command-result-v1");
    result.put("operation", operation);
    result.put("stage", scoped
        ? inputs.operation() == OntologyRunInputs.Operation.SINGLE ? "LOCAL"
            : stageKinds.size() > 1 ? "ONTOLOGY_CATALOG_MIXED"
            : stageKinds.size() == 1 ? stageKinds.iterator().next().name()
            : inputs.scopeSelection().readingKind() == null ? "ONTOLOGY_SCOPED_CATALOG" : inputs.scopeSelection().readingKind().name()
        : inputs.operation() == OntologyRunInputs.Operation.SINGLE ? "ONTOLOGY_SINGLE" : "ONTOLOGY_CATALOG");
    result.put("runId", run.runId().value());
    result.put("lifecycleState", run.lifecycleState().name());
    ObjectNode source = result.putObject("source");
    source.put("snapshotId", request.selectedSourceBasis().snapshotId().value());
    source.put("basisKind", request.selectedSourceBasis().kind().name());
    source.put("preparationRunId", request.selectedSourceBasis().preparedSource().publication().address().runId().value());
    ObjectNode upstream = result.putObject("upstream");
    upstream.put("materialRunId", inputs.evidenceInput().expectedRunId().value());
    checkpoint(upstream, "firstRoundCheckpoint", inputs.firstRoundCheckpoint());
    ObjectNode scope = result.putObject("scope");
    scope.put("mode", scoped ? inputs.scopeSelection().mode() : "LEGACY");
    scope.put("requiredScopeCompleteMeaning", scoped
        ? "SAVED_SCOPED_SELECTION_COVERAGE" : "SAVED_BACKGROUND_COVERAGE");
    if (ontology == null) {
      scope.putNull("requiredScopeComplete");
      result.putNull("execution");
      result.putNull("contract");
      result.putNull("semanticReview");
    } else {
      scope.put("requiredScopeComplete", ontology.requiredScopeComplete());
      result.put("execution", ontology.executionComplete());
      result.put("contract", ontology.contractComplete());
      result.put("semanticReview", ontology.semanticReviewState());
    }
    result.putNull("admission");
    ObjectNode outputs = result.putObject("outputs");
    ModulePublicationReference savedCheckpoint = ontology == null ? null
        : ontology.catalogCheckpoint() != null ? ontology.catalogCheckpoint() : ontology.singleCheckpoint();
    checkpoint(outputs, "checkpoint", savedCheckpoint);
    ArrayNode keys = outputs.putArray("queryableKeys");
    if (!scoped && ontology != null && ontology.kind() == OntologyRunOutput.Kind.ONTOLOGY_CATALOG) {
      keys.add("ONTOLOGY_CATALOG");
      keys.add("ONTOLOGY_COVERAGE");
      keys.add("ONTOLOGY_SOURCE_MAP");
      keys.add("ONTOLOGY_ADMISSION");
      if (ontology.kind() == OntologyRunOutput.Kind.ONTOLOGY_CATALOG) {
        keys.add("ONTOLOGY_VIEW_MARKDOWN");
        keys.add("ONTOLOGY_VIEW_HTML");
      }
    }
    ObjectNode counts = result.putObject("counts");
    counts.putNull("stageTasks");
    counts.putNull("physicalStarts");
    counts.putNull("reused");
    counts.putNull("validBusinessRecords");
    return JSON.writeValueAsString(result);
  }

  static String withQueryableKeys(String resultJson, List<String> queryableKeys, String moduleVersion) throws JsonProcessingException {
    ObjectNode result = (ObjectNode) JSON.readTree(resultJson);
    ArrayNode keys = (ArrayNode) result.at("/outputs/queryableKeys");
    keys.removeAll();
    queryableKeys.forEach(keys::add);
    if (Set.of("v27", "v28", "v29", "v30", "v31", "v32", OntologyCitationLifecycleContract.PRODUCER).contains(moduleVersion)) {
      ((ObjectNode) result.path("scope"))
          .put("requiredScopeCompleteMeaning", "INHERITED_SOURCE_SCOPE_COVERAGE");
      result.put("stage", Set.of("v30", "v31", "v32", OntologyCitationLifecycleContract.PRODUCER).contains(moduleVersion)
          ? "ONTOLOGY_SCOPED_LIVE_READING" : "ONTOLOGY_BUSINESS_VIEW_DERIVATION");
    }
    return JSON.writeValueAsString(result);
  }

  static String evidenceHistoryJson(String summary,
      org.sourceanalysis.app.runtime.AnalysisRunLifecycleState state,String failure) throws JsonProcessingException {
    ObjectNode result = (ObjectNode) JSON.readTree(summary);
    result.put("stage","ONTOLOGY_EVIDENCE_HISTORY_MIGRATION");
    ObjectNode counts = (ObjectNode) result.path("counts");
    counts.put("stageTasks",0).put("physicalStarts",0);
    ObjectNode migration = result.putObject("evidenceHistoryMigration");
    migration.put("state",state.name()).put("newModelStarts",0);
    if (failure!=null) migration.put("reasonCode",failure);
    if (state!=org.sourceanalysis.app.runtime.AnalysisRunLifecycleState.FINISHED)
      ((ArrayNode) result.at("/outputs/queryableKeys")).removeAll();
    return JSON.writeValueAsString(result);
  }

  static String technicalJson(String operation, AnalysisRunReference run,
      TechnicalRunOutput technical, AnalysisRunRequest.MaterialProduct materialProduct,
      boolean readinessQueryable) throws JsonProcessingException {
    ObjectNode result = JSON.createObjectNode();
    result.put("schemaVersion", "source-analysis-command-result-v1");
    result.put("operation", operation);
    result.put("stage", technical.operation().name());
    result.put("runId", run.runId().value());
    result.put("lifecycleState", run.lifecycleState().name());
    ObjectNode source = result.putObject("source");
    source.put("snapshotId", technical.selectedSourceBasis().snapshotId().value());
    source.put("basisKind", technical.selectedSourceBasis().kind().name());
    source.put("preparationRunId", technical.selectedSourceBasis().preparedSource()
        .publication().address().runId().value());
    result.putObject("upstream").put("runId", technical.upstreamPublication().address().runId().value());
    ObjectNode details = result.putObject("technical");
    details.put("inspectionStatus", technical.inspectionStatus().name());
    details.put("continuationStatus", technical.continuationStatus().name());
    if (materialProduct == null) {
      details.putNull("materialProduct");
    } else {
      details.put("materialProduct", materialProduct.name());
    }
    ArrayNode problems = details.putArray("problems");
    technical.problems().forEach(problem -> problems.addObject().put("code", problem.code()));
    result.putNull("execution");
    result.putNull("contract");
    result.putNull("semanticReview");
    result.putNull("admission");
    ObjectNode outputs = result.putObject("outputs");
    ArrayNode groups = outputs.putArray("availableOutputGroups");
    technical.availableOutputs().forEach(value -> groups.add(value.name()));
    ArrayNode keys = outputs.putArray("queryableKeys");
    if (materialProduct != null && materialProduct.publishesEntryEvidence()
        && technical.entryEvidence() != null) {
      queryableKey(keys, "ENTRY_EVIDENCE", true);
      queryableKey(keys, "ENTRY_EVIDENCE_INDEX", false);
      queryableKey(keys, "FRONTEND_EVIDENCE_COVERAGE", false);
    } else if (readinessQueryable) {
      queryableKey(keys, "JAVA_ANALYSIS_READINESS", false);
    }
    ObjectNode counts = result.putObject("counts");
    counts.putNull("stageTasks");
    counts.putNull("physicalStarts");
    counts.putNull("reused");
    counts.putNull("validBusinessRecords");
    return JSON.writeValueAsString(result);
  }

  /** Projection used only after the runtime has validated the compact v16/v28 execution. */
  static String compactBusinessViewJson(String operation, AnalysisRunRequest request,
      AnalysisRunReference run, AnalysisRunOutput output) throws JsonProcessingException {
    ObjectNode result = (ObjectNode) JSON.readTree(json(operation, request, run, output));
    result.put("schemaVersion", "source-analysis-command-result-v2");
    result.put("stage", "ONTOLOGY_BUSINESS_VIEW_DERIVATION");
    ((ObjectNode) result.path("scope"))
        .put("requiredScopeCompleteMeaning", "INHERITED_SOURCE_SCOPE_COVERAGE");
    ObjectNode counts = (ObjectNode) result.path("counts");
    counts.put("stageTasks", 0);
    counts.put("physicalStarts", 0);
    ArrayNode keys = (ArrayNode) result.at("/outputs/queryableKeys");
    keys.removeAll();
    if (run.lifecycleState() == AnalysisRunLifecycleState.FINISHED) {
      OntologyRunOutput ontology = output == null ? null : output.ontologyOutput();
      if (ontology == null || ontology.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
          || !ontology.executionComplete() || ontology.catalogCheckpoint() == null
          || !run.runId().equals(ontology.catalogCheckpoint().address().runId())
          || !request.selectedSourceBasis().equals(ontology.sourceBasis())
          || !request.ontologyInputs().evidenceInput().step05Reference().equals(ontology.evidencePublication())
          || !request.ontologyInputs().manifestFingerprint().equals(ontology.manifestFingerprint())) {
        throw new IllegalArgumentException("invalid compact business view result");
      }
      for (String key : new String[] {"ONTOLOGY_CATALOG", "ONTOLOGY_COVERAGE", "ONTOLOGY_ADMISSION",
          "ONTOLOGY_VIEW_HTML", "ONTOLOGY_VIEW_MARKDOWN", "ONTOLOGY_BUSINESS_READING"}) keys.add(key);
    }
    return JSON.writeValueAsString(result);
  }

  /** Projects only the supplied, runtime-bound v17 plan and saved v25 correction facts. */
  static String currentCorrectionJson(String operation, AnalysisRunRequest request,
      AnalysisRunReference run, AnalysisRunOutput output, ObjectNode plan,
      ObjectNode correction, ObjectNode failure) throws JsonProcessingException {
    if (plan == null || !"ontology-refinement-plan-v17".equals(requiredText(plan, "schemaVersion"))) throw invalidCorrection();
    JsonNode corrections = plan.path("currentRecordCorrections");
    if (!corrections.isArray() || corrections.size() != 1 || !(corrections.get(0) instanceof ObjectNode item)) throw invalidCorrection();
    boolean newRequest = item.has("newRequest");
    if (newRequest == item.has("adoptSavedPatch")) throw invalidCorrection();
    String wireMode = newRequest ? "newRequest" : "adoptSavedPatch";
    if (!(item.get(wireMode) instanceof ObjectNode)) throw invalidCorrection();
    AnalysisRunLifecycleState state = run.lifecycleState();
    if (state == AnalysisRunLifecycleState.FINISHED) {
      OntologyRunOutput ontology = output == null ? null : output.ontologyOutput();
      if (correction == null || failure != null || ontology == null
          || ontology.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
          || !ontology.executionComplete() || ontology.catalogCheckpoint() == null
          || !run.runId().equals(ontology.catalogCheckpoint().address().runId())
          || !request.selectedSourceBasis().equals(ontology.sourceBasis())
          || !request.ontologyInputs().evidenceInput().step05Reference().equals(ontology.evidencePublication())
          || !request.ontologyInputs().manifestFingerprint().equals(ontology.manifestFingerprint())) throw invalidCorrection();
    } else if (correction != null || output != null || (state != AnalysisRunLifecycleState.FAILED && failure != null)) {
      throw invalidCorrection();
    }

    ObjectNode result = (ObjectNode) JSON.readTree(json(operation, request, run, output));
    result.put("schemaVersion", "source-analysis-command-result-v3");
    result.put("stage", "ONTOLOGY_CURRENT_RECORD_CORRECTION");
    result.remove(List.of("execution", "contract", "semanticReview", "admission"));
    ((ObjectNode) result.path("scope")).put("requiredScopeCompleteMeaning", "INHERITED_SOURCE_SCOPE_COVERAGE");
    ObjectNode current = result.putObject("currentCorrection");
    current.put("mode", newRequest ? "NEW_REQUEST" : "ADOPT_SAVED_PATCH");
    current.put("executionState", switch (state) {
      case QUEUED -> "NOT_STARTED";
      case RUNNING -> "RUNNING";
      case FINISHED -> "SUCCEEDED";
      case FAILED -> "FAILED";
    });
    current.putNull("disposition");
    current.putNull("applied");
    current.putNull("changedFields");
    ArrayNode reasons = current.putArray("reasonCodes");
    current.put("reasonAvailability", state == AnalysisRunLifecycleState.FAILED
        ? "LEGACY_REASON_NOT_RECORDED" : "NOT_APPLICABLE");
    ObjectNode inherited = result.putObject("inheritedSource");
    inherited.putNull("executionComplete");
    inherited.putNull("contractComplete");
    inherited.putNull("semanticReviewState");
    inherited.putNull("admissionState");
    ObjectNode counts = (ObjectNode) result.path("counts");
    ArrayNode keys = (ArrayNode) result.at("/outputs/queryableKeys");
    keys.removeAll();

    if (correction != null) {
      if (!"ontology-current-record-correction-binding-v1".equals(requiredText(correction, "schemaVersion"))
          || !run.runId().value().equals(requiredText(correction, "publicationRunId"))
          || !plan.path("baseViewCheckpoint").equals(correction.path("baseViewCheckpoint"))
          || !plan.path("semanticHandoffCheckpoint").equals(correction.path("handoffCheckpoint"))) throw invalidCorrection();
      JsonNode execution = correction.path("execution");
      if (!execution.isObject() || !wireMode.equals(execution.path("mode").textValue())
          || !execution.path("modelStarts").isInt() || !execution.path("tasks").isArray()) throw invalidCorrection();
      int starts = execution.path("modelStarts").intValue();
      ArrayNode tasks = (ArrayNode) execution.path("tasks");
      if ((newRequest && (starts < 0 || starts > 1 || tasks.size() != 1))
          || (!newRequest && (starts != 0 || !tasks.isEmpty()))) throw invalidCorrection();
      for (JsonNode task : tasks) if (!task.isTextual() || task.textValue().isBlank()) throw invalidCorrection();
      if (newRequest && !tasks.get(0).textValue().equals(correction.path("candidate").path("taskKey").textValue()))
        throw invalidCorrection();
      String disposition = requiredText(correction, "disposition");
      JsonNode applied = correction.path("applied");
      if (!Set.of("PENDING_ACCEPTANCE", "APPLY", "DEFER", "REJECT", "DEPENDENCIES_CHANGED", "VIEW_PROJECTION_UNSUPPORTED").contains(disposition)
          || !applied.isBoolean() || applied.booleanValue() != "APPLY".equals(disposition)
          || (newRequest != "PENDING_ACCEPTANCE".equals(disposition))
          || (newRequest ? !correction.path("acceptance").isNull() : !correction.path("acceptance").isObject())) throw invalidCorrection();
      JsonNode changes = correction.path("changedFields");
      if (!changes.isArray()) throw invalidCorrection();
      for (JsonNode change : changes) if (!change.isTextual() || change.textValue().isBlank()) throw invalidCorrection();
      current.put("disposition", disposition);
      current.put("applied", applied.booleanValue());
      current.set("changedFields", changes.deepCopy());
      counts.put("stageTasks", tasks.size());
      counts.put("physicalStarts", starts);
      OntologyRunOutput ontology = output.ontologyOutput();
      inherited.put("executionComplete", ontology.executionComplete());
      inherited.put("contractComplete", ontology.contractComplete());
      inherited.put("semanticReviewState", ontology.semanticReviewState());
      for (String key : new String[] {"ONTOLOGY_CATALOG", "ONTOLOGY_COVERAGE", "ONTOLOGY_ADMISSION",
          "ONTOLOGY_VIEW_HTML", "ONTOLOGY_VIEW_MARKDOWN", "ONTOLOGY_BUSINESS_READING"}) keys.add(key);
    }
    if (failure != null) {
      requireFields(failure, Set.of("schemaVersion", "runId", "planSha256", "reasonCode", "inheritedSource"));
      if (!"ontology-current-correction-control-failure-v1".equals(requiredText(failure, "schemaVersion"))
          || !run.runId().value().equals(requiredText(failure, "runId"))
          || !requiredText(failure, "planSha256").matches("[0-9a-f]{64}")) throw invalidCorrection();
      String code = requiredText(failure, "reasonCode");
      if (!Set.of("CURRENT_PATCH_ACCEPTANCE_MISMATCH", "CURRENT_CORRECTION_SOURCE_BINDING_FAILED",
          "CURRENT_CORRECTION_PROVIDER_FAILED", "CURRENT_CORRECTION_RESPONSE_INVALID", "CURRENT_CORRECTION_EXECUTION_FAILED").contains(code)) throw invalidCorrection();
      reasons.add(code);
      current.put("reasonAvailability", "RECORDED");
      JsonNode savedInherited = failure.get("inheritedSource");
      if (!savedInherited.isNull()) {
        if (!(savedInherited instanceof ObjectNode fields)) throw invalidCorrection();
        requireFields(fields, Set.of("executionComplete", "contractComplete", "semanticReviewState", "admissionState"));
        for (String field : List.of("executionComplete", "contractComplete")) {
          JsonNode value = fields.get(field);
          if (!value.isNull() && !value.isBoolean()) throw invalidCorrection();
          inherited.set(field, value.deepCopy());
        }
        for (String field : List.of("semanticReviewState", "admissionState")) {
          JsonNode value = fields.get(field);
          if (!value.isNull() && (!value.isTextual() || !value.textValue().matches("[A-Z][A-Z_]*"))) throw invalidCorrection();
          inherited.set(field, value.deepCopy());
        }
      }
    }
    return JSON.writeValueAsString(result);
  }

  private static String requiredText(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isTextual() || node.textValue().isBlank()) throw invalidCorrection();
    return node.textValue();
  }

  private static void requireFields(ObjectNode value, Set<String> expected) {
    Set<String> actual = new HashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) throw invalidCorrection();
  }

  private static IllegalArgumentException invalidCorrection() {
    return new IllegalArgumentException("CURRENT_CORRECTION_SUMMARY_INVALID");
  }

  private static void queryableKey(ArrayNode keys, String key, boolean requiresEntryId) {
    keys.addObject().put("key", key).put("requiresEntryId", requiresEntryId);
  }

  private static void checkpoint(ObjectNode parent, String field, ModulePublicationReference reference) {
    if (reference == null) {
      parent.putNull(field);
      return;
    }
    AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) reference.address();
    ObjectNode value = parent.putObject(field);
    value.put("runId", address.runId().value());
    value.put("step", address.analysisStepKey().wireValue());
    value.put("moduleNumber", address.moduleNumber());
    value.put("moduleKey", address.moduleKey());
    value.put("receiptId", reference.moduleReceiptId().value());
    value.put("receiptSha256", reference.moduleReceiptSha256().value());
  }
}
