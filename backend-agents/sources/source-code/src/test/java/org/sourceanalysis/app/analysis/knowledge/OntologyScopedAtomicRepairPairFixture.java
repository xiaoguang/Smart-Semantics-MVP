package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.ModelJobProviderBinding;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/**
 * Test-only predecessor fixture for the formal scoped repair publisher. Every response is produced
 * by a scripted Provider through the real material preparer/parser and bounded job executor. The
 * legacy saved-pair documents are a fixture translation of those actual requests, raw bytes,
 * terminal events, and private budget snapshots; they are not production dispatch authority.
 */
final class OntologyScopedAtomicRepairPairFixture {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final ModelRuntimeIdentityV1 RUNTIME =
      new ModelRuntimeIdentityV1("scripted-test-provider", "scripted", "low", "fixture");
  private static final int MAX_STARTS = 10;
  private static final String PHASE = "ontology-refinement";

  private OntologyScopedAtomicRepairPairFixture() {}

  record V28(
      ObjectNode input,
      ObjectNode savedReading,
      ObjectNode supplementalHistory,
      ObjectNode response,
      ObjectNode oldHistoryDocument,
      String stableIdentity,
      String issueRef,
      String issuePointer,
      PrivateModelJobResultStore store,
      PrivateModelJobResultStore.ReadingBudgetBinding budget,
      AnalysisRunId evidenceRunId) {
    V28 {
      input = copy(input);
      savedReading = copy(savedReading);
      supplementalHistory = copy(supplementalHistory);
      response = copy(response);
      oldHistoryDocument = copy(oldHistoryDocument);
    }

    @Override public ObjectNode input() { return copy(input); }
    @Override public ObjectNode savedReading() { return copy(savedReading); }
    @Override public ObjectNode supplementalHistory() { return copy(supplementalHistory); }
    @Override public ObjectNode response() { return copy(response); }
    @Override public ObjectNode oldHistoryDocument() { return copy(oldHistoryDocument); }
  }

  record V29(ObjectNode input, ObjectNode reviewJobs, String pairId, ObjectNode correction,
      ObjectNode review, String issueRef) {
    V29 {
      input = copy(input);
      reviewJobs = copy(reviewJobs);
      correction = copy(correction);
      review = copy(review);
    }

    @Override public ObjectNode input() { return copy(input); }
    @Override public ObjectNode reviewJobs() { return copy(reviewJobs); }
    @Override public ObjectNode correction() { return copy(correction); }
    @Override public ObjectNode review() { return copy(review); }
  }

  static V28 createV28Input(JsonNode authenticatedV27Catalog, SelectedSourceBasis sourceBasis,
      VerifiedSourceTextSet sources, String v27CatalogSha256, Path journalRoot,
      AnalysisRunId evidenceRunId) {
    ArrayNode objects = (ArrayNode) authenticatedV27Catalog.at("/derivedView/effectiveCatalog/objects");
    if (objects == null || objects.isEmpty()) throw invalid("V28_FIXTURE_OBJECTS");
    return createV28Input(authenticatedV27Catalog, sourceBasis, sources, v27CatalogSha256,
        journalRoot, evidenceRunId, objectRefs(objects));
  }

  static V28 createV28Input(JsonNode authenticatedV27Catalog, SelectedSourceBasis sourceBasis,
      VerifiedSourceTextSet sources, String v27CatalogSha256, Path journalRoot,
      AnalysisRunId evidenceRunId, List<String> authenticatedBudgetEntryIds) {
    return createV28Input(authenticatedV27Catalog, sourceBasis, sources, v27CatalogSha256,
        journalRoot, evidenceRunId, authenticatedBudgetEntryIds, 1);
  }

  static V28 createV28Input(JsonNode authenticatedV27Catalog, SelectedSourceBasis sourceBasis,
      VerifiedSourceTextSet sources, String v27CatalogSha256, Path journalRoot,
      AnalysisRunId evidenceRunId, List<String> authenticatedBudgetEntryIds,
      int cohortMaxConcurrency) {
    Objects.requireNonNull(authenticatedV27Catalog, "authenticated v27 catalog");
    Objects.requireNonNull(sourceBasis, "selected source basis");
    Objects.requireNonNull(sources, "verified source text set");
    if (!v27CatalogSha256.matches("[0-9a-f]{64}") || journalRoot == null || evidenceRunId == null
        || cohortMaxConcurrency < 1 || cohortMaxConcurrency > 8) {
      throw invalid("V28_FIXTURE_BINDING");
    }
    List<String> budgetEntryIds = checkedBudgetEntryIds(authenticatedBudgetEntryIds);

    ObjectNode input = N.objectNode().put("schemaVersion", OntologyReviewedComposition.SCOPED_FULL_INPUT_VERSION)
        .put("sourceSnapshotId", sources.snapshotId());
    ArrayNode allSourceUnits = addSourceUnits(input, sources);
    ObjectNode preimages = input.putObject("objectPreimages");
    ArrayNode objects = (ArrayNode) authenticatedV27Catalog.at("/derivedView/effectiveCatalog/objects");
    if (objects == null || objects.isEmpty()) throw invalid("V28_FIXTURE_OBJECTS");
    for (JsonNode object : objects) preimages.put(object.path("id").asText(), hash(object));

    input.putArray("tasks");
    input.putArray("questions");
    input.putArray("selectedClaims");
    input.putArray("qualifications");
    ObjectNode review = N.objectNode().put("schemaVersion", "object-boundary-source-review-v1")
        .put("reviewer", "SOURCE_REVIEWER");
    review.putArray("accepted");
    review.putArray("rejected");
    OntologyReviewedCompositionTest.transport(input.putObject("review"), "original", review);
    input.putArray("savedReadings");
    input.putArray("history");

    VerifiedSourceTextDocument document = sources.documents().stream().findFirst()
        .orElseThrow(() -> invalid("V28_FIXTURE_SOURCES"));
    ObjectNode registeredSource = findSourceUnit(allSourceUnits, document.path());
    String sourceRef = registeredSource.path("id").asText();
    String body = body(document);
    String quote = uniqueQuote(body);
    String taskRef = "scoped-v28-reading";
    String scopeRef = "scoped-v28-source-scope";
    ObjectNode material = N.objectNode().put("schemaVersion", "ontology-scoped-relation-material-v1")
        .put("taskRef", taskRef).put("scopeRef", scopeRef);
    ArrayNode memberRefs = material.putArray("objects");
    for (JsonNode object : objects) memberRefs.addObject().put("objectRef", object.path("id").asText());
    material.putArray("evidence").addObject().put("ref", sourceRef).put("text", body);
    material.putArray("operations");
    material.putArray("questions");
    material.putArray("priorClaims");

    OntologyRefinementInput.PreparedRead prepared =
        OntologyRefinementMaterial.prepareScopedRelations(material, N.objectNode());
    ObjectNode response = readingResponse(prepared, objects, scopeRef, sourceRef, quote);
    CallReceipt read = executeActual("scoped-v28-reading", "READ", prepared.request(),
        JSON.encodeCanonical(response), raw -> OntologyRefinementMaterial.parseScopedRelations(prepared, raw),
        new PrivateModelJobResultStore(journalRoot, evidenceRunId, PHASE),
        Objects.requireNonNull(sources),
        sourceBasisSha256(sourceBasis), budgetEntryIds, cohortMaxConcurrency);

    String issuePointer = "/issues/0";
    String issueRef = "issue:" + hash(N.arrayNode().add(read.row().path("responseSha256").asText()).add(issuePointer));
    String stableIdentity = hash(N.arrayNode().add("scoped-atomic-repair-v1").add(issueRef));

    ObjectNode saved = N.objectNode().put("format", "SCOPED_RELATION_V1").put("taskRef", taskRef);
    OntologyReviewedCompositionTest.transport(saved, "request", read.request());
    OntologyReviewedCompositionTest.transport(saved, "response", response);
    saved.put("requestSha256", read.row().path("requestSha256").asText())
        .put("requestUtf8Base64", read.row().path("requestUtf8Base64").asText())
        .put("responseSha256", read.row().path("responseSha256").asText())
        .put("responseUtf8Base64", read.row().path("responseUtf8Base64").asText())
        .put("rawCaptureSha256", read.row().path("rawCaptureSha256").asText())
        .put("rawCaptureUtf8Base64", read.row().path("rawCaptureUtf8Base64").asText());
    saved.set("sourceUnits", N.arrayNode().add(registeredSource.deepCopy()));
    saved.putNull("review");
    // The same call's actual request/raw/terminal and shared-budget snapshots seed the inherited
    // cohort. The empty native prefix is an explicit isolated test document, not real history.
    ObjectNode oldHistory = N.objectNode().put("stableIdentity", stableIdentity);
    oldHistory.putArray("starts");
    ObjectNode history = supplementalHistory(stableIdentity, oldHistory, read,
        sources.snapshotId(), v27CatalogSha256, read.budgetBinding(), MAX_STARTS);
    input.withArray("savedReadings").add(saved);
    input.withArray("history").add(history);
    return new V28(input, saved, history, response, oldHistory, stableIdentity, issueRef,
        issuePointer, read.store(), read.budgetBinding(), evidenceRunId);
  }

  static V29 createV29RepairInput(JsonNode authenticatedV28Catalog, VerifiedSourceTextSet sources,
      V28 v28) {
    Objects.requireNonNull(authenticatedV28Catalog, "authenticated v28 catalog");
    Objects.requireNonNull(sources, "verified source text set");
    Objects.requireNonNull(v28, "v28 scripted fixture");
    ObjectNode input = N.objectNode().put("schemaVersion", OntologyReviewedComposition.SCOPED_REPAIR_INPUT_VERSION)
        .put("sourceSnapshotId", sources.snapshotId());
    ArrayNode sourceUnits = addSourceUnits(input, sources);
    ObjectNode preimages = input.putObject("objectPreimages");
    ArrayNode objects = (ArrayNode) authenticatedV28Catalog.at("/derivedView/effectiveCatalog/objects");
    if (objects == null || objects.isEmpty()) throw invalid("V29_FIXTURE_OBJECTS");
    for (JsonNode object : objects) preimages.put(object.path("id").asText(), hash(object));
    input.putArray("issueOrigins").add(v28.savedReading());

    String issuePointer = v28.issuePointer();
    JsonNode original = v28.response().at(issuePointer);
    if (original.isMissingNode()) throw invalid("V29_FIXTURE_ORIGIN_POINTER");
    ObjectNode issue = N.objectNode().put("issueRef", v28.issueRef()).put("issueType", "OBJECT_BOUNDARY")
        .put("pointer", issuePointer).put("valueSha256", hash(original))
        .put("question", original.path("problem").asText());
    issue.set("originalValue", original.deepCopy());
    ArrayNode issues = N.arrayNode().add(issue);

    ObjectNode numberedSource = OntologyRefinementSourceMenu.compileAtomicUnits(sources, sourceUnits);
    ArrayNode codeUnits = (ArrayNode) numberedSource.path("codeUnits");
    if (codeUnits.isEmpty()) throw invalid("V29_FIXTURE_CODE_UNITS");
    JsonNode citationUnit = codeUnits.get(0);
    String unitRef = citationUnit.path("unitRef").asText();
    int startLine = citationUnit.path("startLine").asInt();
    int endLine = citationUnit.path("endLine").asInt();
    if (unitRef.isBlank() || startLine < 1 || endLine < startLine) throw invalid("V29_FIXTURE_CITATION");

    ObjectNode material = N.objectNode().put("schemaVersion", "scoped-atomic-correction-material-v1")
        .put("sourceBasis", sources.snapshotId());
    ArrayNode targetObjects = material.putArray("objects");
    for (JsonNode object : objects) targetObjects.addObject().put("objectRef", object.path("id").asText());
    material.set("issues", issues.deepCopy());
    material.putArray("acceptedRecords");
    material.set("codeUnits", codeUnits.deepCopy());
    material.set("sourceUnits", numberedSourceUnits(numberedSource.path("sourceUnits")));
    material.putObject("protection").put("acceptedResults", "READ_ONLY");

    String correctionTask = "scoped-v29-correction-" + v28.issueRef().substring("issue:".length(), "issue:".length() + 12);
    ObjectNode correctionResponse = N.objectNode().put("schemaVersion", "scoped-atomic-correction-response-v1");
    ObjectNode answer = correctionResponse.putObject("issueAnswers").putObject(v28.issueRef()).put("outcome", "ADD_OR_REUSE");
    answer.putArray("missingEvidence");
    ObjectNode proposal = answer.putArray("items").addObject().put("mode", "NEW_STATEMENT")
        .put("kind", "BOUNDARY").put("subjectRef", objects.get(0).path("id").asText())
        .put("boundaryDecision", "INDEPENDENT_WITH_ASSOCIATIONS").put("scope", "scripted source fixture scope")
        .put("text", "The selected record is tracked independently while associations remain explicit.");
    proposal.putNull("ownerRelationRef");
    proposal.putArray("relatedObjectRefs");
    proposal.putNull("operationUnitRef");
    proposal.putArray("evidence").addObject().put("unitRef", unitRef)
        .put("startLine", startLine).put("endLine", endLine);

    OntologyRefinementInput.PreparedRead correctionPrepared =
        OntologyRefinementMaterial.prepareScopedAtomicCorrection(material, N.objectNode());
    CallReceipt correctionCall = executeActual(correctionTask, "CORRECT", correctionPrepared.request(),
        JSON.encodeCanonical(correctionResponse), raw -> OntologyRefinementMaterial.parseScopedAtomic(correctionPrepared, raw),
        v28.store(), sources, v28.budget().sourceBasisSha256(), v28.budget().entryIds(),
        v28.budget().maxConcurrency());

    String itemPointer = "/issueAnswers/" + escapePointer(v28.issueRef()) + "/items/0";
    String atomRef = "atom:" + hash(N.arrayNode().add(correctionCall.row().path("responseSha256").asText()).add(itemPointer));
    ObjectNode reviewMaterial = material.deepCopy();
    ObjectNode actualProposal = correctionResponse.deepCopy();
    reviewMaterial.set("actualProposal", actualProposal);
    reviewMaterial.put("proposalSha256", hash(actualProposal));
    ObjectNode atom = reviewMaterial.putArray("atoms").addObject().put("atomRef", atomRef)
        .put("issueRef", v28.issueRef()).put("pointer", itemPointer).put("valueSha256", hash(proposal));
    atom.set("value", proposal.deepCopy());
    String reviewTask = correctionTask + "-review";
    ObjectNode reviewResponse = N.objectNode().put("schemaVersion", "scoped-atomic-review-response-v1");
    ObjectNode verdict = reviewResponse.putObject("atomicReviews").putObject(atomRef)
        .put("decision", "ACCEPT").put("reason", "The scripted independent review confirms the bounded source citation.");
    verdict.putArray("evidence").addObject().put("unitRef", unitRef)
        .put("startLine", startLine).put("endLine", endLine);
    reviewResponse.putObject("unansweredRequirements").putArray(v28.issueRef());
    OntologyRefinementInput.PreparedRead reviewPrepared =
        OntologyRefinementMaterial.prepareScopedAtomicReview(reviewMaterial, N.objectNode());
    CallReceipt reviewCall = executeActual(reviewTask, "CHECK", reviewPrepared.request(),
        JSON.encodeCanonical(reviewResponse), raw -> OntologyRefinementMaterial.parseScopedAtomic(reviewPrepared, raw),
        v28.store(), sources, v28.budget().sourceBasisSha256(), v28.budget().entryIds(),
        v28.budget().maxConcurrency());

    ObjectNode priorDocuments = N.objectNode();
    byte[] priorBytes = JSON.encodeCanonical(v28.oldHistoryDocument()).copyToByteArray();
    String priorSha = sha256(priorBytes);
    priorDocuments.put(priorSha, Base64.getEncoder().encodeToString(priorBytes));
    ObjectNode grant = N.objectNode().put("schemaVersion", "atomic-seven-explicit-two-call-grant-v1")
        .put("stableIdentity", v28.stableIdentity()).put("originalNativeStarts", 0)
        .put("priorSupplementalStarts", 1).put("maxAdditionalStarts", 2)
        .put("issuePlanSha256", hash(issues));
    grant.putObject("priorHistory").put(priorSha, priorSha);
    ObjectNode history = N.objectNode();
    OntologyReviewedCompositionTest.transport(history.putObject("grant"), "original", grant);
    history.set("priorDocuments", priorDocuments);
    putStageHistory(history, "correction", v28.stableIdentity(), correctionCall);
    putStageHistory(history, "review", v28.stableIdentity(), reviewCall);

    ObjectNode pair = N.objectNode().put("pairId", "pair:" + v28.issueRef().substring("issue:".length()))
        .put("format", "SAVED_ATOMIC_REPAIR_PAIR_V1");
    pair.putArray("dependsOnPairIds");
    pair.set("correction", correctionCall.row());
    pair.set("review", reviewCall.row());
    pair.set("history", history);
    input.putArray("savedRepairPairs").add(pair);

    ObjectNode jobs = N.objectNode();
    ObjectNode job = jobs.putObject(pair.path("pairId").asText())
        .put("correctionRequestSha256", correctionCall.row().path("requestSha256").asText())
        .put("reviewRequestSha256", reviewCall.row().path("requestSha256").asText())
        .put("sourceBasis", sources.snapshotId());
    job.putArray("allowedIssueRefs").add(v28.issueRef());
    if (!v28.store().readOntologyRaw(correctionTask).isPresent()
        || !v28.store().readOntologyRaw(reviewTask).isPresent()) throw invalid("V29_FIXTURE_JOURNAL_RAW");
    return new V29(input, jobs, pair.path("pairId").asText(), correctionResponse, reviewResponse, v28.issueRef());
  }

  private static ObjectNode readingResponse(OntologyRefinementInput.PreparedRead prepared,
      ArrayNode objects, String scopeRef, String sourceRef, String quote) {
    ObjectNode response = N.objectNode().put("schemaVersion", "ontology-scoped-relation-response-v1")
        .put("taskRef", prepared.request().taskId()).put("scopeRef", scopeRef);
    ObjectNode assessments = response.putObject("objectAssessments");
    for (JsonNode object : objects) {
      ObjectNode assessment = assessments.putObject(object.path("id").asText())
          .put("identityExplanation", "The fixture retains the authenticated parent identity.");
      assessment.putArray("evidence");
      assessment.putArray("remainingQuestions");
    }
    ObjectNode relation = response.putArray("relationClaims").addObject().put("localKey", "fixture-relation")
        .put("kind", "ASSOCIATION").put("fromRef", objects.get(0).path("id").asText())
        .put("toRef", objects.size() > 1 ? objects.get(1).path("id").asText() : objects.get(0).path("id").asText())
        .put("meaning", "Scripted source-backed association candidate");
    relation.putArray("scopeRefs").add(scopeRef);
    relation.putArray("evidence").addObject().put("sourceRef", sourceRef).put("quote", quote);
    relation.putNull("existingRelationRef");
    relation.putNull("referenceDirection");
    relation.putNull("businessDirection");
    relation.putArray("connections");
    relation.putArray("conditions");
    relation.putArray("actions");
    relation.putArray("results");
    response.putArray("constraintClaims");
    response.putArray("displaySuggestions");
    ObjectNode issue = response.putArray("issues").addObject();
    issue.putNull("existingClaimRef").put("localKey", "fixture-relation")
        .put("facet", "OBJECT_BOUNDARY").putNull("operationRef")
        .put("problem", "The source leaves the selected record boundary open for independent review.");
    issue.putArray("evidence").addObject().put("sourceRef", sourceRef).put("quote", quote);
    issue.put("suggestedDisposition", "CANDIDATE");
    return response;
  }

  private static CallReceipt executeActual(String taskKey, String stage, StructuredModelRequest request,
      ImmutableBytes responseBytes, Function<ImmutableBytes, ObjectNode> parser,
      PrivateModelJobResultStore store, VerifiedSourceTextSet sources, String sourceBasisSha256,
      List<String> budgetEntryIds, int cohortMaxConcurrency) {
    ObjectNode requestJson = requestJson(request);
    String requestSha = sha256(JSON.encodeCanonical(requestJson).copyToByteArray());
    String fingerprint = requestSha;
    String requestKey = store.ontologyReadingAttemptKey(PHASE, taskKey, fingerprint);
    PrivateModelJobResultStore.ReadingBudgetBinding budget = store.bindOntologyReadingBudget(
        sourceBasisSha256, budgetEntryIds, MAX_STARTS, cohortMaxConcurrency);
    ObjectNode before = store.ontologyReadingBudget(budget);
    ObjectNode reservation = store.reserveOntologyReadingStart(budget, requestKey, requestKey);
    ObjectNode afterReservation = store.ontologyReadingBudget(budget);
    if (!reservation.path("cohortId").asText().equals(budget.cohortId())
        || !reservation.path("requestKey").asText().equals(requestKey)) throw invalid("SCRIPTED_RESERVATION");

    AtomicReference<ObjectNode> actualStarted = new AtomicReference<>();
    AtomicReference<StructuredModelRawCapture> captured = new AtomicReference<>();
    AtomicReference<String> startedAt = new AtomicReference<>();
    AtomicReference<String> endedAt = new AtomicReference<>();
    StructuredModelProvider provider = new StructuredModelProvider() {
      @Override public StructuredModelResponse generate(StructuredModelRequest actual) {
        throw new AssertionError("the scripted fixture requires the raw-response observer");
      }

      @Override public StructuredModelResponse generate(StructuredModelRequest actual,
          java.util.function.Consumer<StructuredModelRawCapture> rawObserver) {
        if (!request.taskId().equals(actual.taskId()) || !request.taskKind().equals(actual.taskKind())
            || !request.untrustedInputJson().equals(actual.untrustedInputJson())
            || !request.outputJsonSchema().equals(actual.outputJsonSchema())) {
          throw invalid("SCRIPTED_REQUEST_DRIFT");
        }
        startedAt.set(Instant.now().toString());
        ObjectNode started = N.objectNode().put("schemaVersion", "ontology-thin-model-call-started-v1")
            .put("taskId", request.taskId()).put("taskKind", request.taskKind())
            .put("actualRequestSha256", requestSha).put("schemaSha256", hash(requestJson.path("schema")))
            .put("startedAtUtc", startedAt.get());
        actualStarted.set(started);
        store.writeOntologyStarted(taskKey, started);
        store.observeOntologyReadingStart(budget, requestKey);
        StructuredModelRawCapture raw = StructuredModelRawCapture.fromActual(responseBytes);
        captured.set(raw);
        rawObserver.accept(raw);
        endedAt.set(Instant.now().toString());
        return new StructuredModelResponse(responseBytes,
            new ModelRuntimeIdentityV1(RUNTIME.upstreamProvider(), RUNTIME.model(), RUNTIME.reasoningEffort(), RUNTIME.sandbox()));
      }
    };
    ModelJobProviderBinding binding = new ModelJobProviderBinding(
        "ontology-refinement", "isolated-scripted-fixture", 1, provider, RUNTIME);
    BoundedModelJobExecutor executor = new BoundedModelJobExecutor(1, Map.of(binding.key(), 1));
    var job = new BoundedModelJobExecutor.ModelJob<ObjectNode>(
        taskKey, fingerprint, binding, () -> {
          StructuredModelResponse actual = provider.generate(request, raw -> store.writeOntologyRaw(taskKey, raw));
          ObjectNode parsed = parser.apply(actual.responseJson());
          store.writeOntologyOutcome(taskKey, parsed);
          store.finishOntologyReadingStart(budget, requestKey, true);
          return parsed;
        });
    ObjectNode parsed = executor.execute(List.of(job), ignored -> {}).get(0).result();
    ObjectNode afterFinish = store.ontologyReadingBudget(budget);
    if (captured.get() == null || endedAt.get() == null || actualStarted.get() == null
        || afterFinish.path("inFlight").asInt(-1) != 0) {
      throw invalid("SCRIPTED_CALL_INCOMPLETE");
    }
    ObjectNode started = actualStarted.get();
    ObjectNode terminal = N.objectNode().put("schemaVersion", "ontology-thin-model-call-terminal-v1")
        .put("taskId", request.taskId()).put("taskKind", request.taskKind())
        .put("state", "SUCCEEDED").put("requestStarted", true).put("requestEnded", true)
        .put("rawActualBytes", responseBytes.size()).put("responseCanonicalBytes", responseBytes.size())
        .put("startedAtUtc", startedAt.get()).put("endedAtUtc", endedAt.get());
    terminal.putObject("runtime").put("provider", RUNTIME.upstreamProvider()).put("model", RUNTIME.model())
        .put("reasoningEffort", RUNTIME.reasoningEffort()).put("sandbox", RUNTIME.sandbox());
    store.writeDecision(taskKey, terminal);

    ObjectNode row = N.objectNode().put("requestSha256", requestSha).put("responseSha256", sha256(responseBytes.copyToByteArray()));
    OntologyReviewedCompositionTest.transport(row, "request", requestJson);
    JsonNode raw = rawWire(captured.get());
    OntologyReviewedCompositionTest.transport(row, "response", parsed);
    OntologyReviewedCompositionTest.transport(row, "rawCapture", raw);
    OntologyReviewedCompositionTest.transport(row, "started", started);
    OntologyReviewedCompositionTest.transport(row, "terminal", terminal);
    row.put("requestSha256", requestSha).put("responseSha256", sha256(responseBytes.copyToByteArray()))
        .put("rawCaptureSha256", OntologyReviewedCompositionTest.canonicalHash(raw))
        .put("startedSha256", OntologyReviewedCompositionTest.canonicalHash(started))
        .put("terminalSha256", OntologyReviewedCompositionTest.canonicalHash(terminal));
    return new CallReceipt(row, requestJson, parsed, terminal, started, store, budget,
        before, afterReservation, afterFinish, reservation, requestKey, taskKey);
  }

  private static ObjectNode supplementalHistory(String stableIdentity, ObjectNode oldHistory,
      CallReceipt call, String sourceSnapshotId, String baseCatalogSha256,
      PrivateModelJobResultStore.ReadingBudgetBinding budget, int maxStarts) {
    ObjectNode history = N.objectNode().put("schemaVersion", "ontology-saved-supplemental-history-v1")
        .put("stableIdentity", stableIdentity);
    OntologyReviewedCompositionTest.transport(history.putObject("oldHistory"), "original", oldHistory);
    ObjectNode grant = N.objectNode().put("schemaVersion", "inventory-explicit-supplemental-grant-v1")
        .put("stableIdentity", stableIdentity).put("oldHistorySha256", history.at("/oldHistory/originalSha256").asText())
        .put("originalUsed", oldHistory.path("starts").size()).put("maxAdditionalStarts", 1)
        .put("userAuthorization", "TEST_FIXTURE_ONLY_NO_DISPATCH_AUTHORITY")
        .put("cohortId", budget.cohortId()).put("originalSharedMaxStarts", maxStarts)
        .put("sourceBasis", sourceSnapshotId).put("baseCatalogSha256", baseCatalogSha256)
        .put("officialPublicationAllowed", false);
    OntologyReviewedCompositionTest.transport(history.putObject("grant"), "original", grant);
    OntologyReviewedCompositionTest.transport(history.putObject("actualRequest"), "original", call.request());
    ObjectNode reservation = grant.deepCopy().put("requestSha256", call.row().path("requestSha256").asText())
        .put("requestKey", call.requestKey());
    reservation.set("sharedBefore", call.budgetBefore().deepCopy());
    reservation.set("sharedAfter", call.budgetAfterReservation().deepCopy());
    reservation.set("sharedReservation", call.reservation().deepCopy());
    OntologyReviewedCompositionTest.transport(history.putObject("reservation"), "original", reservation);
    ObjectNode finish = N.objectNode().put("stableIdentity", stableIdentity)
        .put("cohortId", budget.cohortId()).put("requestKey", call.requestKey());
    finish.set("after", call.budgetAfterFinish().deepCopy());
    OntologyReviewedCompositionTest.transport(history.putObject("finish"), "original", finish);
    ObjectNode terminal = call.terminal().deepCopy();
    OntologyReviewedCompositionTest.transport(history.putObject("terminal"), "original", terminal);
    return history;
  }

  private static void putStageHistory(ObjectNode history, String stage, String stableIdentity, CallReceipt call) {
    ObjectNode reservation = call.reservation().deepCopy();
    reservation.put("stableIdentity", stableIdentity).put("requestSha256", call.row().path("requestSha256").asText())
        .put("requestKey", call.requestKey()).put("stage", stage).put("newSupplementLimit", 2);
    reservation.set("sharedBefore", call.budgetBefore().deepCopy());
    OntologyReviewedCompositionTest.transport(history.putObject(stage + "Reservation"), "original", reservation);
    ObjectNode after = call.budgetAfterFinish();
    ObjectNode finish = N.objectNode().put("schemaVersion", "object-boundary-budget-bridge-receipt-v1")
        .put("stableIdentity", stableIdentity)
        .put("cohortId", call.budgetBinding().cohortId()).put("requestKey", call.requestKey())
        .put("externalPhysicalStarts", 0)
        .put("conservativeRemaining", call.budgetBinding().maxStarts() - after.path("reservedStarts").asInt());
    finish.set("after", after.deepCopy());
    OntologyReviewedCompositionTest.transport(history.putObject(stage + "Finish"), "original", finish);
    ObjectNode observed = N.objectNode().put("stableIdentity", stableIdentity)
        .put("cohortId", call.budgetBinding().cohortId()).put("requestKey", call.requestKey());
    OntologyReviewedCompositionTest.transport(history.putObject(stage + "Observed"), "original", observed);
  }

  private static ObjectNode requestJson(StructuredModelRequest request) {
    ObjectNode result = N.objectNode().put("taskId", request.taskId()).put("taskKind", request.taskKind())
        .put("model", RUNTIME.model()).put("reasoningEffort", RUNTIME.reasoningEffort());
    result.set("input", JSON.parseStrictJson(request.untrustedInputJson()));
    result.set("schema", JSON.parseStrictJson(request.outputJsonSchema()));
    result.put("systemInstructions", request.systemInstructions()).put("maxOutputBytes", request.maxOutputBytes());
    return result;
  }

  private static ObjectNode rawWire(StructuredModelRawCapture raw) {
    if (raw.status() != StructuredModelRawCapture.Status.COMPLETE || raw.capturedUtf8() == null) {
      throw invalid("SCRIPTED_RAW_CAPTURE");
    }
    byte[] bytes = raw.capturedUtf8().copyToByteArray();
    return N.objectNode().put("schemaVersion", "ontology-thin-model-call-raw-v1").put("status", "COMPLETE")
        .put("actualBytes", raw.actualBytes()).put("capturedBytes", bytes.length)
        .put("retentionLimitBytes", raw.retentionLimitBytes())
        .put("capturedSha256", sha256(bytes)).put("capturedUtf8Base64", Base64.getEncoder().encodeToString(bytes));
  }

  private static ArrayNode numberedSourceUnits(JsonNode rawUnits) {
    ArrayNode result = N.arrayNode();
    for (JsonNode unit : rawUnits) {
      String sourceRef = unit.path("ref").asText();
      String body = unit.path("text").asText();
      String[] lines = body.split("\\n", -1);
      StringBuilder numbered = new StringBuilder();
      for (int i = 0; i < lines.length; i++) {
        if (i > 0) numbered.append('\n');
        numbered.append(i + 1).append('|').append(lines[i]);
      }
      result.addObject().put("sourceRef", sourceRef).put("numberedText", numbered.toString())
          .put("lineCount", lines.length);
    }
    return result;
  }

  private static ArrayNode addSourceUnits(ObjectNode input, VerifiedSourceTextSet sources) {
    ArrayNode units = input.putArray("sourceUnits");
    for (VerifiedSourceTextDocument document : sources.documents()) {
      byte[] raw = document.rawUtf8().copyToByteArray();
      String text = new String(raw, StandardCharsets.UTF_8);
      int lineCount = text.split("\\n", -1).length;
      units.addObject().put("id", "source:" + document.fileId().value())
          .put("relativePath", document.path()).put("sourceSha256", document.sha256().value())
          .put("lineStart", 1).put("lineEnd", lineCount).put("bodySha256", sha256(raw));
    }
    return units;
  }

  private static ObjectNode findSourceUnit(ArrayNode units, String path) {
    for (JsonNode unit : units) if (path.equals(unit.path("relativePath").asText())) return (ObjectNode) unit;
    throw invalid("V28_FIXTURE_SOURCE_UNIT");
  }

  private static List<String> objectRefs(ArrayNode objects) {
    List<String> sorted = new ArrayList<>();
    objects.forEach(value -> sorted.add(value.path("id").asText()));
    sorted.sort(String::compareTo);
    return List.copyOf(sorted);
  }

  private static List<String> checkedBudgetEntryIds(List<String> values) {
    if (values == null || values.isEmpty()) throw invalid("V28_FIXTURE_BUDGET_ENTRIES");
    List<String> sorted = new ArrayList<>(values);
    if (sorted.stream().anyMatch(value -> value == null || value.isBlank())) {
      throw invalid("V28_FIXTURE_BUDGET_ENTRIES");
    }
    sorted.sort(String::compareTo);
    if (new java.util.LinkedHashSet<>(sorted).size() != sorted.size()
        || !sorted.equals(values)) {
      throw invalid("V28_FIXTURE_BUDGET_ENTRIES");
    }
    return List.copyOf(sorted);
  }

  private static String body(VerifiedSourceTextDocument document) {
    return new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
  }

  private static String uniqueQuote(String body) {
    String[] lines = body.split("\\n", -1);
    for (String line : lines) {
      if (!line.isBlank() && body.indexOf(line) == body.lastIndexOf(line)) return line;
    }
    if (body.isBlank()) throw invalid("V28_FIXTURE_EMPTY_SOURCE");
    return body;
  }

  private static String sourceBasisSha256(SelectedSourceBasis sourceBasis) {
    return sha256(JSON.encodeCanonical(org.sourceanalysis.app.runtime.OntologyRuntimeCodec
        .encodeSelectedSourceBasis(sourceBasis)).copyToByteArray());
  }

  private static String escapePointer(String value) { return value.replace("~", "~0").replace("/", "~1"); }
  private static ObjectNode copy(ObjectNode value) { return value.deepCopy(); }
  private static String hash(JsonNode value) { return OntologyReviewedCompositionTest.canonicalHash(value); }
  private static String sha256(byte[] bytes) { return OntologyReviewedCompositionTest.hash(bytes); }
  private static IllegalArgumentException invalid(String code) { return new IllegalArgumentException(code); }

  private record CallReceipt(ObjectNode row, ObjectNode request, ObjectNode response, ObjectNode terminal,
      ObjectNode started, PrivateModelJobResultStore store,
      PrivateModelJobResultStore.ReadingBudgetBinding budgetBinding, ObjectNode budgetBefore,
      ObjectNode budgetAfterReservation, ObjectNode budgetAfterFinish, ObjectNode reservation,
      String requestKey, String taskKey) {}
}
