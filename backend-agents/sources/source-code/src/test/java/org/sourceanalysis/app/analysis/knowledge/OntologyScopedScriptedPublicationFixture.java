package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Test-only scripted Provider fixture for the real scoped-live loop and native journal. */
public final class OntologyScopedScriptedPublicationFixture {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final int MAX_STARTS = 10;

  private OntologyScopedScriptedPublicationFixture() {}

  public enum Protocol { V2, V3 }

  /** Inclusive physical source lines in the supplied verified snapshot. */
  public record SourceSpan(String relativePath, int lineStart, int lineEnd) {
    public SourceSpan {
      if (relativePath == null || relativePath.isBlank() || lineStart < 1 || lineEnd < lineStart) {
        throw invalid("SOURCE_SPAN");
      }
    }
  }

  /** The exact current item and citation slot selected for a V3 supersession. */
  public record ReplacementSelector(String oldItemRef, int oldCitationIndex) {
    public ReplacementSelector {
      if (oldItemRef == null || oldItemRef.isBlank() || oldCitationIndex < 0) {
        throw invalid("REPLACEMENT_SELECTOR");
      }
    }
  }

  /** Artifacts and runtime objects needed by the real v2/v3 native reader. */
  public record Result(
      ObjectNode scopeDeclaration,
      ObjectNode frozenLive,
      ObjectNode input,
      ObjectNode report,
      ArrayNode sessions,
      ArrayNode taskRefs,
      PrivateModelJobResultStore store,
      PrivateModelJobResultStore.ReadingBudgetBinding sharedBudget,
      AnalysisRunId runId,
      ArtifactReference privateInputRef,
      ReplacementSelector replacementSelector) {
    public Result {
      scopeDeclaration = copy(scopeDeclaration);
      frozenLive = copy(frozenLive);
      input = copy(input);
      report = copy(report);
      sessions = copy(sessions);
      taskRefs = copy(taskRefs);
    }

    @Override public ObjectNode scopeDeclaration() { return copy(scopeDeclaration); }
    @Override public ObjectNode frozenLive() { return copy(frozenLive); }
    @Override public ObjectNode input() { return copy(input); }
    @Override public ObjectNode report() { return copy(report); }
    @Override public ArrayNode sessions() { return copy(sessions); }
    @Override public ArrayNode taskRefs() { return copy(taskRefs); }
  }

  /**
   * Runs a same-value field reading against one authenticated parent catalog.
   * V2 uses only {@code newCitationSpan}; V3 may select one current parent citation for
   * supersession, in which case {@code oldCitationSpan} must reopen that citation's source unit.
   * A null V3 selector deliberately means that the scope performs no replacement.
   */
  public static Result run(
      ObjectNode authenticatedParentCatalog,
      SelectedSourceBasis parentSourceBasis,
      VerifiedSourceTextSet sources,
      String recordRef,
      String field,
      SourceSpan oldCitationSpan,
      SourceSpan newCitationSpan,
      ReplacementSelector replacementOrNull,
      Protocol protocol,
      Path journalRoot,
      AnalysisRunId runId) {
    if (authenticatedParentCatalog == null || parentSourceBasis == null || sources == null
        || recordRef == null || recordRef.isBlank()
        || field == null || !Set.of("meaning", "name", "identity", "businessUnit", "valueType").contains(field)
        || newCitationSpan == null || protocol == null || journalRoot == null || runId == null) {
      throw invalid("INPUT");
    }
    if ((protocol == Protocol.V2 && (oldCitationSpan != null || replacementOrNull != null))
        || (replacementOrNull != null && oldCitationSpan == null)) {
      throw invalid("PROTOCOL_REPLACEMENT_SHAPE");
    }

    ObjectNode view = object(authenticatedParentCatalog, "derivedView");
    ObjectNode catalog = object(view, "effectiveCatalog");
    if (!OntologyPublicationSupport.metadataNode(parentSourceBasis)
            .equals(object(authenticatedParentCatalog, "sourceBasis"))
        || !sources.snapshotId().equals(parentSourceBasis.snapshotId().value())) {
      throw invalid("SOURCE_SNAPSHOT");
    }
    RecordTarget target = findRecord(catalog, recordRef);
    JsonNode sameValue = target.value().get(field);
    if (sameValue == null || !sameValue.isTextual() || sameValue.textValue().isBlank()) {
      throw invalid("CURRENT_FIELD_VALUE");
    }

    ArrayNode sourceUnits = N.arrayNode();
    SourceUnit oldSource = oldCitationSpan == null ? null : registeredUnit(sources, oldCitationSpan, "source:" + recordFileId(sources, oldCitationSpan));
    String newId = "source:" + recordFileId(sources, newCitationSpan);
    if (oldSource != null && oldSource.id().equals(newId)) {
      newId += ":new:" + sha256((newCitationSpan.relativePath() + "\n" + newCitationSpan.lineStart()
          + "\n" + newCitationSpan.lineEnd()).getBytes(StandardCharsets.UTF_8)).substring(0, 12);
    }
    SourceUnit newSource = registeredUnit(sources, newCitationSpan, newId);
    if (oldSource != null) sourceUnits.add(oldSource.declaration());
    sourceUnits.add(newSource.declaration());
    ObjectNode sourceProjection = OntologyRefinementSourceMenu.compileAtomicUnits(sources, sourceUnits);

    ObjectNode declaration = buildDeclaration(
        sourceUnits, recordRef, field, protocol, replacementOrNull);
    ArrayNode replacementWitnesses = protocol == Protocol.V3
        ? OntologyReviewedComposition.freezeLiveReplacementWitnesses(authenticatedParentCatalog, declaration)
        : N.arrayNode();
    if (replacementOrNull != null) validateSelectedCitation(sourceProjection, oldSource, authenticatedParentCatalog,
        replacementOrNull, recordRef, field, sameValue);

    ObjectNode selectedRecord = N.objectNode().put("recordRef", recordRef).put("category", target.category());
    selectedRecord.set("value", target.value().deepCopy());
    ObjectNode recordPreimages = N.objectNode().put(recordRef, hash(target.value()));
    ObjectNode selection = N.objectNode();
    selection.putArray("records").add(selectedRecord.deepCopy());
    selection.set("recordPreimages", recordPreimages.deepCopy());
    selection.putArray("acceptedRecords");
    for (JsonNode amendment : view.at("/scopedRelations/liveAmendments")) {
      if (recordRef.equals(amendment.path("recordRef").asText())) {
        ((ArrayNode) selection.path("acceptedRecords")).add(amendment.deepCopy());
      }
    }

    String questionRef = declaration.at("/scopes/0/questions/0/questionRef").asText();
    ArrayNode goals = buildGoals(declaration, selection, sourceProjection, sources.snapshotId(), recordRef,
        questionRef, field, sameValue.textValue(), newSource.id(), newSource.lineCount(), protocol);
    String sourceBasisSha = sourceBasisSha256(parentSourceBasis);
    PrivateModelJobResultStore store = new PrivateModelJobResultStore(journalRoot, runId, "ontology-refinement");
    PrivateModelJobResultStore.ReadingBudgetBinding shared = store.bindOntologyReadingBudget(
        sourceBasisSha, List.of(recordRef), MAX_STARTS, 1);
    var scope = new OntologyRefinementInput.Scope(hash(declaration), List.of(recordRef));
    var budget = new OntologyRefinementInput.Budget("scoped-live:" + shared.cohortId(), MAX_STARTS, 1, 0);
    var provider = new SameValueProvider(recordRef, field, sameValue.textValue(), newSource.id(), newSource.lineCount());
    var refiner = new OntologyBusinessRefiner(provider,
        new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), store);
    ObjectNode actualReport = new OntologyRecordCorrectionLoop(store).executeScopedLive(
        runId, scope, budget, shared, refiner, goals, MAX_STARTS);
    store.writeDecision("scoped-live-execution", reportWithoutRaw(actualReport));
    ObjectNode savedReport = store.readActivityReadingPlan("scoped-live-execution").orElseThrow(
        () -> invalid("SAVED_REPORT_MISSING"));
    ArrayNode sessions = OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, runId, goals, savedReport);
    ArrayNode taskRefs = startedTaskRefs(store, savedReport);
    if (sessions.isEmpty() || taskRefs.size() != 2) throw invalid("SCRIPTED_PAIR_INCOMPLETE");

    ObjectNode input = buildNativeInput(protocol, sources.snapshotId(), recordPreimages,
        (ArrayNode) sourceUnits.deepCopy(), sessions, taskRefs);
    if (protocol == Protocol.V3) {
      input.set("scopeObservations", OntologyRecordCorrectionLoop.reopenScopedLiveObservations(
          store, runId, goals, savedReport, MAX_STARTS));
      ArrayNode selectors = input.putArray("evidenceReplacements");
      for (JsonNode group : declaration.path("scopes"))
        if (group.path("evidenceReplacements").isArray()) selectors.addAll((ArrayNode) group.path("evidenceReplacements"));
    }

    ObjectNode frozenLive = N.objectNode();
    frozenLive.set("scopeDeclaration", declaration.deepCopy());
    frozenLive.set("selection", selection.deepCopy());
    frozenLive.set("sourceProjection", sourceProjection.deepCopy());
    frozenLive.putObject("providerIdentity").put("provider", "scripted-test-provider")
        .put("mode", "NO_EXTERNAL_CALLS");
    frozenLive.set("replacementWitnesses", replacementWitnesses.deepCopy());
    frozenLive.putObject("sharedBudget").put("cohortId", shared.cohortId())
        .put("sourceBasisSha256", shared.sourceBasisSha256()).put("maxStarts", shared.maxStarts())
        .put("maxConcurrency", shared.maxConcurrency());
    frozenLive.set("goals", goals.deepCopy());
    ArrayNode scopeTasks = frozenLive.putArray("scopeTaskRefs"); scopeTasks.add(recordRef);

    ObjectNode inputBundle = N.objectNode();
    inputBundle.set("scopeDeclaration", declaration.deepCopy());
    inputBundle.set("frozenLive", frozenLive.deepCopy());
    inputBundle.set("nativeInput", input.deepCopy());
    inputBundle.set("savedReport", savedReport.deepCopy());
    ArtifactReference privateInputRef = privateInputReference(inputBundle);
    return new Result(declaration, frozenLive, input, savedReport, sessions, taskRefs, store, shared,
        runId, privateInputRef, replacementOrNull);
  }

  private static ObjectNode buildDeclaration(ArrayNode sourceUnits, String recordRef, String field,
      Protocol protocol, ReplacementSelector replacement) {
    ObjectNode declaration = N.objectNode().put("schemaVersion",
        protocol == Protocol.V3 ? "ontology-scoped-live-scope-v3" : "ontology-scoped-live-scope-v2");
    declaration.set("sourceUnits", sourceUnits.deepCopy());
    ObjectNode group = declaration.putArray("scopes").addObject().put("scopeRef", "scope:"
        + sha256(JSON.encodeCanonical(N.arrayNode().add(recordRef).add(field).add(sourceUnits)).copyToByteArray()));
    group.putArray("recordRefs").add(recordRef);
    ObjectNode question = group.putArray("questions").addObject().put("questionRef", "question:"
        + sha256((recordRef + "\n" + field).getBytes(StandardCharsets.UTF_8)));
    question.putArray("targetRefs").add(recordRef);
    question.putArray("requestedFacets").add(field);
    question.putArray("operationRefs");
    question.put("problem", "Confirm the selected record's " + field + " from the registered source units.");
    ObjectNode change = group.putArray("allowedChanges").addObject().put("recordRef", recordRef);
    change.putArray("fields").add(field);
    change.putArray("statementKinds").add("RECORD_FIELD");
    ArrayNode refs = group.putArray("sourceRefs");
    for (JsonNode source : sourceUnits) refs.add(source.path("id").asText());
    group.putNull("correctionRecordRef");
    if (protocol == Protocol.V3) {
      ArrayNode replacements = group.putArray("evidenceReplacements");
      if (replacement != null) replacements.addObject().put("questionRef", question.path("questionRef").asText())
          .put("oldItemRef", replacement.oldItemRef()).put("oldCitationIndex", replacement.oldCitationIndex());
    }
    return canonicalObject(declaration);
  }

  private static ArrayNode buildGoals(ObjectNode declaration, ObjectNode selection, ObjectNode sourceProjection,
      String snapshotId, String recordRef, String questionRef, String field, String value,
      String newSourceRef, int newLineCount, Protocol protocol) {
    String scopeRef = declaration.at("/scopes/0/scopeRef").asText();
    ObjectNode input = N.objectNode().put("schemaVersion", "ontology-scoped-relation-material-v3")
        .put("taskRef", "pending").put("scopeRef", scopeRef).put("sourceBasis", snapshotId);
    ArrayNode records = input.putArray("records");
    for (JsonNode row : selection.path("records")) records.add(row.deepCopy());
    ArrayNode accepted = input.putArray("acceptedRecords");
    for (JsonNode row : selection.path("acceptedRecords")) accepted.add(row.deepCopy());
    input.set("questions", declaration.at("/scopes/0/questions").deepCopy());
    input.set("allowedChanges", declaration.at("/scopes/0/allowedChanges").deepCopy());
    ArrayNode sourceBodies = input.putArray("sourceUnits");
    for (JsonNode source : sourceProjection.path("sourceUnits")) {
      sourceBodies.addObject().put("sourceRef", source.path("ref").asText()).put("text", source.path("text").asText());
    }
    ArrayNode codeUnits = input.putArray("codeUnits");
    for (JsonNode unit : sourceProjection.path("codeUnits")) {
      codeUnits.addObject().put("unitRef", unit.path("unitRef").asText()).put("sourceRef", unit.path("sourceRef").asText())
          .set("startLine", unit.path("startLine").deepCopy());
      ((ObjectNode) codeUnits.get(codeUnits.size() - 1)).set("endLine", unit.path("endLine").deepCopy());
    }
    input.putArray("sourceMenu");

    ObjectNode goal = N.objectNode().put("scopeRef", scopeRef).put("initialStage", "READ").putNull("stableIdentity").put("nextRound", 1);
    goal.set("input", input);
    ObjectNode sourceMap = goal.putObject("sourceMap");
    sourceMap.putObject("originKinds").put(recordRef, "CURRENT_ONLY");
    sourceMap.putObject("supplementUnits");
    if (protocol == Protocol.V3) sourceMap.putArray("supplementAuthorization");
    ObjectNode task = sourceMap.putObject("scopedReadingTask").put("taskKey", "pending").put("stage", "READ")
        .put("scopeRef", scopeRef).put("protocolVersion", "scoped-live-v2");
    task.putArray("scopeTaskRefs").add(recordRef);
    task.putObject("modelConfiguration").put("model", "luna").put("reasoningEffort", "low")
        .put("serviceTier", "fast").put("fastMode", true);
    return N.arrayNode().add(goal);
  }

  private static ObjectNode buildNativeInput(Protocol protocol, String snapshotId, ObjectNode preimages,
      ArrayNode sourceUnits, ArrayNode sessions, ArrayNode taskRefs) {
    ObjectNode input = N.objectNode().put("schemaVersion", protocol == Protocol.V3
        ? "ontology-scoped-reading-input-v3" : "ontology-scoped-reading-input-v2").put("sourceSnapshotId", snapshotId);
    input.set("recordPreimages", preimages.deepCopy()); input.set("sourceUnits", sourceUnits.deepCopy());
    input.set("sessions", sessions.deepCopy()); input.set("executionTaskRefs", taskRefs.deepCopy());
    return input;
  }

  private static final class SameValueProvider implements StructuredModelProvider {
    private final String recordRef;
    private final String field;
    private final String value;
    private final String sourceRef;
    private final int sourceLineCount;

    private SameValueProvider(String recordRef, String field, String value, String sourceRef, int sourceLineCount) {
      this.recordRef = recordRef; this.field = field; this.value = value;
      this.sourceRef = sourceRef; this.sourceLineCount = sourceLineCount;
    }

    @Override public StructuredModelResponse generate(StructuredModelRequest request) {
      throw new AssertionError("scripted scoped Provider requires raw capture observation");
    }

    @Override public StructuredModelResponse generate(StructuredModelRequest request,
        Consumer<StructuredModelRawCapture> observer) {
      ObjectNode packet = asObject(JSON.parseStrictJson(request.untrustedInputJson()));
      ObjectNode response = request.taskKind().equals("ONTOLOGY_SCOPED_CHECK")
          ? check(request, packet) : proposal(request, packet);
      ImmutableBytes raw = JSON.encodeCanonical(response);
      observer.accept(StructuredModelRawCapture.fromActual(raw));
      return new StructuredModelResponse(raw,
          new ModelRuntimeIdentityV1("scripted-test-provider", "luna", "low", "test-only"));
    }

    private ObjectNode proposal(StructuredModelRequest request, ObjectNode packet) {
      ObjectNode response = N.objectNode().put("schemaVersion", "ontology-scoped-relation-response-v3")
          .put("taskRef", request.taskId());
      ObjectNode answers = response.putObject("questionAnswers");
      for (JsonNode question : packet.path("questions")) {
        String ref = text(question, "questionRef");
        ObjectNode answer = answers.putObject(ref).put("outcome", "PROPOSE");
        ObjectNode statement = answer.putArray("items").addObject().put("mode", "NEW_STATEMENT")
            .putObject("statement").put("kind", "RECORD_FIELD").put("targetRef", recordRef)
            .put("field", field).put("value", value).put("scope", "Selected verified source span");
        statement.putArray("evidence").addObject().put("unitRef", sourceRef + "::source")
            .put("startLine", 1).put("endLine", sourceLineCount);
        answer.putArray("missingSources");
      }
      return response;
    }

    private ObjectNode check(StructuredModelRequest request, ObjectNode packet) {
      ObjectNode response = N.objectNode().put("schemaVersion", "scoped-atomic-review-response-v3")
          .put("taskRef", request.taskId());
      ObjectNode reviews = response.putObject("atomicReviews");
      for (JsonNode atom : packet.path("atoms")) {
        JsonNode statement = atom.at("/value/statement");
        boolean supported = recordRef.equals(statement.path("targetRef").asText())
            && field.equals(statement.path("field").asText()) && value.equals(statement.path("value").asText())
            && validNewEvidence(statement.path("evidence"));
        ObjectNode review = reviews.putObject(text(atom, "atomRef"))
            .put("decision", supported ? "ACCEPT" : "REJECT")
            .put("reason", supported ? "The registered source supports the unchanged current value."
                : "The proposed value or citation differs from the frozen source and current record.");
        review.putArray("evidence").addObject().put("unitRef", sourceRef + "::source")
            .put("startLine", 1).put("endLine", sourceLineCount);
      }
      ObjectNode unanswered = response.putObject("unansweredRequirements");
      for (JsonNode question : packet.path("questions")) unanswered.putArray(text(question, "questionRef"));
      return response;
    }

    private boolean validNewEvidence(JsonNode evidence) {
      if (!evidence.isArray() || evidence.isEmpty()) return false;
      for (JsonNode row : evidence) if (!(sourceRef + "::source").equals(row.path("unitRef").asText())
          || row.path("startLine").asInt(-1) < 1 || row.path("endLine").asInt(-1) > sourceLineCount) return false;
      return true;
    }
  }

  private static SourceUnit registeredUnit(VerifiedSourceTextSet sources, SourceSpan span, String id) {
    VerifiedSourceTextDocument document = document(sources, span.relativePath());
    String text = decode(document.rawUtf8().copyToByteArray());
    String[] lines = text.split("\n", -1);
    if (span.lineEnd() > lines.length) throw invalid("SOURCE_SPAN_RANGE");
    String body = String.join("\n", java.util.Arrays.copyOfRange(lines, span.lineStart() - 1, span.lineEnd()));
    if (span.lineEnd() < lines.length) body += "\n";
    if (body.isBlank()) throw invalid("EMPTY_SOURCE_SPAN");
    ObjectNode declaration = N.objectNode().put("id", id).put("relativePath", document.path())
        .put("sourceSha256", document.sha256().value()).put("bodySha256", sha256(body.getBytes(StandardCharsets.UTF_8)))
        .put("lineStart", span.lineStart()).put("lineEnd", span.lineEnd());
    return new SourceUnit(id, declaration, body, span.lineEnd() - span.lineStart() + 1);
  }

  private static String recordFileId(VerifiedSourceTextSet sources, SourceSpan span) {
    return document(sources, span.relativePath()).fileId().value();
  }

  private static VerifiedSourceTextDocument document(VerifiedSourceTextSet sources, String path) {
    VerifiedSourceTextDocument found = null;
    for (VerifiedSourceTextDocument document : sources.documents()) if (path.equals(document.path())) {
      if (found != null) throw invalid("DUPLICATE_SOURCE_PATH");
      found = document;
    }
    if (found == null) throw invalid("SOURCE_DOCUMENT_MISSING");
    return found;
  }

  private static void validateSelectedCitation(ObjectNode sourceProjection, SourceUnit oldSource,
      ObjectNode parentCatalog, ReplacementSelector selector, String recordRef, String field, JsonNode currentValue) {
    ObjectNode selected = null;
    for (JsonNode amendment : parentCatalog.at("/derivedView/scopedRelations/liveAmendments"))
      if (selector.oldItemRef().equals(amendment.path("itemRef").asText())) {
        if (selected != null) throw invalid("OLD_ITEM_DUPLICATE");
        selected = asObject(amendment);
      }
    if (selected == null || !recordRef.equals(selected.path("recordRef").asText())
        || !field.equals(selected.path("field").asText()) || !selected.path("after").equals(currentValue)
        || selector.oldCitationIndex() >= selected.path("evidence").size()) throw invalid("OLD_ITEM_TARGET");
    JsonNode citation = selected.path("evidence").get(selector.oldCitationIndex());
    String unitRef = text(citation, "unitRef");
    if (oldSource == null || !unitRef.startsWith(oldSource.id() + "::")) throw invalid("OLD_CITATION_SOURCE");
    boolean unitFound = false;
    for (JsonNode unit : sourceProjection.path("codeUnits")) if (unitRef.equals(unit.path("unitRef").asText())) {
      int start = citation.path("startLine").asInt(-1), end = citation.path("endLine").asInt(-1);
      unitFound = start >= unit.path("startLine").asInt(1) && end <= unit.path("endLine").asInt(-1) && start <= end;
    }
    if (!unitFound) throw invalid("OLD_CITATION_SPAN");
  }

  private static RecordTarget findRecord(ObjectNode catalog, String ref) {
    RecordTarget found = null;
    for (String bucket : List.of("objects", "properties", "records", "detailLines", "relations", "actions",
        "rules", "measures", "metrics", "dimensions", "effects", "processes")) {
      JsonNode rows = catalog.path(bucket);
      if (!rows.isArray()) continue;
      for (JsonNode node : rows) if (ref.equals(node.path("id").asText()) || ref.equals(node.path("key").asText())) {
        ObjectNode value = asObject(node);
        String category = "records".equals(bucket) ? text(value, "kind") : bucket;
        if (found != null && (!found.category().equals(category) || !found.value().equals(value))) {
          throw invalid("RECORD_ALIAS");
        }
        found = new RecordTarget(category, value);
      }
    }
    if (found == null) throw invalid("RECORD_MISSING");
    return found;
  }

  private static ArrayNode startedTaskRefs(PrivateModelJobResultStore store, ObjectNode report) {
    ArrayNode result = N.arrayNode(); Set<String> seen = new LinkedHashSet<>();
    for (JsonNode task : report.path("tasks")) {
      if (!task.isTextual() || task.asText().isBlank() || !seen.add(task.asText())) throw invalid("TASK_LIST");
      if (store.readOntologyStarted(task.asText()).isPresent()) result.add(task.asText());
    }
    return result;
  }

  private static ObjectNode reportWithoutRaw(ObjectNode report) {
    ObjectNode out = N.objectNode();
    for (String key : List.of("modelStarts", "newModelStarts", "startAttempts", "unknownStarts", "tasks", "dispositions", "supplements"))
      out.set(key, report.path(key).deepCopy());
    if (report.has("scopeDecisionEvidence")) out.set("scopeDecisionEvidence", report.path("scopeDecisionEvidence").deepCopy());
    ArrayNode sessions = out.putArray("sessions");
    for (JsonNode session : report.path("sessions")) {
      ObjectNode row = sessions.addObject().put("sessionRef", session.path("sessionRef").asText());
      row.set("questionRefs", session.path("questionRefs").deepCopy());
      ArrayNode readings = row.putArray("readings");
      for (JsonNode reading : session.path("readings")) readings.addObject().put("taskKey", reading.at("/outcome/taskKey").asText());
    }
    return out;
  }

  private static ArtifactReference privateInputReference(ObjectNode inputBundle) {
    String digest = hash(inputBundle);
    return new ArtifactReference(ArtifactId.parse("ontology-scoped-input:" + digest), Sha256Digest.parse(digest));
  }

  private static String sourceBasisSha256(SelectedSourceBasis basis) {
    return sha256(JSON.encodeCanonical(OntologyRuntimeCodec.encodeSelectedSourceBasis(basis)).copyToByteArray());
  }

  private static ObjectNode canonicalObject(ObjectNode value) {
    return asObject(JSON.parseCanonical(JSON.encodeCanonical(value)));
  }

  private static String hash(JsonNode value) { return sha256(JSON.encodeCanonical(value).copyToByteArray()); }
  private static String sha256(byte[] value) { return OntologyPublicationSupport.sha256Hex(value); }
  private static String decode(byte[] bytes) {
    try {
      return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
    } catch (CharacterCodingException malformed) { throw invalid("SOURCE_UTF8"); }
  }
  private static ObjectNode copy(ObjectNode value) { return value.deepCopy(); }
  private static ArrayNode copy(ArrayNode value) { return value.deepCopy(); }
  private static ObjectNode object(JsonNode node, String field) { return asObject(node.path(field)); }
  private static ObjectNode asObject(JsonNode node) {
    if (!(node instanceof ObjectNode value)) throw invalid("OBJECT");
    return value;
  }
  private static String text(JsonNode node, String field) {
    if (!node.path(field).isTextual() || node.path(field).asText().isBlank()) throw invalid("TEXT:" + field);
    return node.path(field).textValue();
  }
  private static IllegalArgumentException invalid(String reason) {
    return new IllegalArgumentException("SCOPED_SCRIPTED_PUBLICATION_FIXTURE:" + reason);
  }

  private record RecordTarget(String category, ObjectNode value) {}
  private record SourceUnit(String id, ObjectNode declaration, String body, int lineCount) {}
}
