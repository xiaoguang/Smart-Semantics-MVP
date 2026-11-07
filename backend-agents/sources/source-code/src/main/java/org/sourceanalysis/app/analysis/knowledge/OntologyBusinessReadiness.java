package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicy;
import org.sourceanalysis.app.artifact.CanonicalEnvelopeKind;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.PublicContentExposure;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Bounded readiness projection over authenticated, previously published semantic material. */
public final class OntologyBusinessReadiness {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private OntologyBusinessReadiness() {}

  /** A handoff and optional stored view opened through the canonical publication store. */
  public static final class Context {
    private final OntologyBusinessViewImport.VerifiedSemanticHandoff handoff;
    private final OntologyBoundedSemanticHandoff.Result bounded;
    private final ObjectNode currentView;
    private final ObjectNode adoptionPlan;
    private final Map<String, Integer> publicationReadCounts;
    private final ModulePublicationReference currentViewCheckpoint;
    private final List<ArtifactDescriptor> currentViewDescriptors;

    private Context(
        OntologyBusinessViewImport.VerifiedSemanticHandoff handoff,
        OntologyBoundedSemanticHandoff.Result bounded,
        ObjectNode currentView,
        ObjectNode adoptionPlan,
        Map<String, Integer> publicationReadCounts,
        ModulePublicationReference currentViewCheckpoint,
        List<ArtifactDescriptor> currentViewDescriptors) {
      this.handoff = handoff;
      this.bounded = bounded;
      this.currentView = currentView;
      this.adoptionPlan = adoptionPlan;
      this.publicationReadCounts = Map.copyOf(publicationReadCounts);
      this.currentViewCheckpoint = currentViewCheckpoint;
      this.currentViewDescriptors = List.copyOf(currentViewDescriptors);
    }

    /** The stored publication was checked; this is not a claim of historical replay. */
    public String inputVerification() { return "PERSISTED_VERIFIED"; }
    public String admission() { return "WITHHELD"; }
    public ModulePublicationReference handoffCheckpoint() { return bounded == null ? handoff.checkpoint() : bounded.checkpoint(); }
    public OntologyRunOutput originalOutput() { return bounded == null ? handoff.originalOutput() : bounded.original(); }
    public OntologyRunInputs sourceInputs() { return bounded == null ? handoff.sourceInputs() : bounded.inputs(); }
    public SelectedSourceBasis sourceBasis() { return bounded == null ? handoff.sourceBasis() : bounded.basis(); }
    public ObjectNode publishedScope() { return bounded == null ? handoff.publishedScope() : bounded.scope().deepCopy(); }
    public ModulePublicationReference currentViewCheckpoint() { return currentViewCheckpoint; }
    public List<ArtifactDescriptor> handoffDescriptors() { return bounded == null ? handoff.publishedDescriptors() : bounded.descriptors(); }
    public List<ArtifactDescriptor> currentViewDescriptors() { return currentViewDescriptors; }
    public ObjectNode currentDerivedView() { return currentView == null ? null : currentView.deepCopy(); }
    public ObjectNode adoptionPlan() { return adoptionPlan == null ? null : adoptionPlan.deepCopy(); }
    public Map<String, Integer> publicationReadCounts() { return publicationReadCounts; }
    public String sourceReadState() { return "NOT_SELECTED"; }
    public Map<String, Long> materializationCounts() {
      if (bounded == null) return Map.of();
      return Map.of("metadataBytes", bounded.metadataBytes(), "largeTreesSkipped", (long) bounded.skippedTrees(),
          "sourceRawTreesMaterialized", (long) bounded.sourceTreesMaterialized(),
          "verifiedPayloadBytes", bounded.verifiedBytes(), "capturedPayloadBytes", bounded.capturedBytes());
    }
    public String recipeVersion() { return currentView == null ? null : "ontology-current-business-view-recipe-v13"; }
    public String currentDerivedViewSha256() {
      if (currentView == null) throw invalid();
      return hash(currentView);
    }
    public boolean validateCompactDerivedView(ObjectNode candidate) {
      if (currentView == null || candidate == null) throw invalid();
      Set<String> expectedFields = fields(currentView);
      expectedFields.add("businessReadinessAssessment");
      if (!fields(candidate).equals(expectedFields)) return false;
      for (String field : fields(currentView)) {
        if ("businessReadinessAssessment".equals(field) || !same(currentView.path(field), candidate.path(field))) return false;
      }
      return same(assessment(currentView, inputVerification()), candidate.path("businessReadinessAssessment"));
    }
    public String businessReading() {
      if (currentView == null) throw invalid();
      ObjectNode catalog = JsonNodeFactory.instance.objectNode();
      catalog.set("sourceBasis", OntologyPublicationSupport.metadataNode(sourceBasis()));
      catalog.set("derivedView", currentView);
      return OntologyBusinessReadingProjection.project(catalog).toString();
    }
  }

  /** Reopens the sealed handoff; selected current views require their own binding checks. */
  public static Context open(
      CanonicalModuleArtifactStore store,
      ModulePublicationReference handoffRef,
      ModulePublicationReference currentViewRef) {
    if (store == null || handoffRef == null || handoffRef.equals(currentViewRef)) throw invalid();
    ReadBoundary boundary = new ReadBoundary(store, handoffRef, currentViewRef);
    if (currentViewRef == null) {
      var handoff = OntologyBusinessViewImport.reopenSemanticHandoff(boundary, handoffRef);
      return new Context(handoff, null, null, null, boundary.counts(), null, List.of());
    }
    var bounded = OntologyBoundedSemanticHandoff.open(boundary, handoffRef);
    Context base = new Context(null, bounded, null, null, boundary.counts(), null, List.of());
    return openStoredCurrentView(boundary, base, currentViewRef);
  }

  /** Rejects any publication outside the explicit handoff/current pair. */
  private static final class ReadBoundary implements CanonicalModuleArtifactStore {
    private final CanonicalModuleArtifactStore delegate;
    private final ModulePublicationReference handoff;
    private final ModulePublicationReference current;
    private int handoffReads;
    private int currentReads;
    private int deniedReads;
    private ReadBoundary(CanonicalModuleArtifactStore delegate, ModulePublicationReference handoff, ModulePublicationReference current) {
      this.delegate = delegate; this.handoff = handoff; this.current = current;
    }
    @Override public ReopenedModulePublication reopen(ModulePublicationReference ref) {
      if (handoff.equals(ref) && handoffReads == 0) handoffReads++;
      else if (current != null && current.equals(ref) && currentReads == 0) currentReads++;
      else { deniedReads++; throw invalid(); }
      return delegate.reopen(ref);
    }
    @Override public VerifiedPublicationBytes readVerifiedPublicationBytes(ModulePublicationReference ref, Set<String> selected) {
      if (!handoff.equals(ref) || handoffReads != 0 || current == null) { deniedReads++; throw invalid(); }
      handoffReads++; return delegate.readVerifiedPublicationBytes(ref, selected);
    }
    @Override public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) { return delegate.resolveArtifactPolicy(key); }
    @Override public InstalledModulePublication install(ModuleInstallRequest request) { throw invalid(); }
    private Map<String, Integer> counts() { return Map.of("handoff", handoffReads, "currentView", currentReads, "denied", deniedReads); }
  }

  private static Context openStoredCurrentView(
      CanonicalModuleArtifactStore store,
      Context handoff,
      ModulePublicationReference ref) {
    if (!(ref.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6 || !"ontology-catalog-publisher".equals(address.moduleKey()))
      throw invalid();
    ReopenedModulePublication publication = store.reopen(ref);
    var receipt = publication.receipt();
    if (!ref.equals(publication.reference()) || !ref.address().equals(receipt.address())
        || !ref.moduleArtifactRoot().equals(receipt.moduleArtifactRoot())
        || !ref.moduleReceiptId().equals(receipt.moduleReceiptId())
        || !"v23".equals(receipt.moduleVersion())
        || receipt.status() != ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
        || !receipt.gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))
        || publication.payloads().size() != 5
        || !publication.payloads().stream().map(VerifiedCanonicalPayload::descriptor).toList().equals(receipt.payloadArtifacts()))
      throw invalid();
    Map<String, VerifiedCanonicalPayload> payloads = new HashMap<>();
    for (var payload : publication.payloads())
      if (payloads.putIfAbsent(payload.descriptor().fileName(), payload) != null) throw invalid();
    ObjectNode catalog = document(store, payloads, OntologyCatalogPublisher.CATALOG_FILE, OntologyCatalogPublisher.CATALOG_TYPE, "ontology-current-business-view-catalog-v2");
    ObjectNode coverage = document(store, payloads, OntologyCatalogPublisher.COVERAGE_FILE, OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-current-business-view-coverage-v2");
    ObjectNode admission = document(store, payloads, OntologyCatalogPublisher.ADMISSION_FILE, OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-current-business-view-admission-v2");
    List<ObjectNode> log = rows(store, payloads, OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-current-business-view-log-v2");
    List<ObjectNode> maps = rows(store, payloads, OntologyCatalogPublisher.SOURCE_MAP_FILE, OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-current-business-view-source-map-v2");
    if (!fields(catalog).equals(Set.of("schemaVersion", "sourceBasis", "scope", "handoffCheckpoint", "recipeVersion", "derivedView", "adoptionPlanSha256", "dispositionCounts"))
        || !fields(coverage).equals(Set.of("schemaVersion", "catalogSha256", "historicalOutput", "execution", "counts"))
        || !fields(admission).equals(Set.of("schemaVersion", "catalogSha256", "coverageSha256", "admission", "formallyAdmitted", "semanticReviewState"))
        || !"ontology-current-business-view-recipe-v13".equals(catalog.path("recipeVersion").asText())
        || !same(catalog.path("handoffCheckpoint"), OntologyPublicationSupport.metadataNode(handoff.handoffCheckpoint()))
        || !same(catalog.path("sourceBasis"), OntologyPublicationSupport.metadataNode(handoff.sourceBasis()))
        || !same(catalog.path("scope"), handoff.publishedScope())
        || !same(coverage.path("historicalOutput"), OntologyPublicationSupport.metadataNode(handoff.originalOutput()))
        || !hash(catalog).equals(coverage.path("catalogSha256").asText())
        || !coverage.path("catalogSha256").equals(admission.path("catalogSha256"))
        || !hash(coverage).equals(admission.path("coverageSha256").asText())
        || !"WITHHELD".equals(admission.path("admission").asText())
        || !admission.path("formallyAdmitted").isBoolean() || admission.path("formallyAdmitted").asBoolean()
        || !handoff.originalOutput().semanticReviewState().equals(admission.path("semanticReviewState").asText()))
      throw invalid();
    ObjectNode execution = object(coverage.path("execution")), counts = object(coverage.path("counts"));
    ObjectNode view = object(catalog.path("derivedView"));
    if (!fields(execution).equals(Set.of("tasks", "modelStarts")) || !execution.path("tasks").isArray()
        || !execution.path("tasks").isEmpty() || !execution.path("modelStarts").isIntegralNumber()
        || execution.path("modelStarts").longValue() != 0
        || !fields(counts).equals(Set.of("objects", "relations", "records", "issues"))) throw invalid();
    for (String field : List.of("objects", "relations", "records", "issues")) {
      JsonNode values = "issues".equals(field) ? view.path(field) : view.path("effectiveCatalog").path(field);
      if (!values.isArray() || !counts.path(field).isIntegralNumber() || counts.path(field).longValue() != values.size()) throw invalid();
    }
    ObjectNode dispositions = object(catalog.path("dispositionCounts"));
    if (!fields(dispositions).equals(Set.of("APPLY", "DEFER", "REJECT"))) throw invalid();
    for (String status : List.of("APPLY", "DEFER", "REJECT")) {
      int count = 0;
      for (JsonNode row : view.path("dispositions"))
        if ("ADOPTION_DECISION".equals(row.path("kind").asText()) && status.equals(row.path("status").asText())) count++;
      if (!dispositions.path(status).isIntegralNumber() || dispositions.path(status).longValue() != count) throw invalid();
    }
    ObjectNode report = object(view.path("semanticCorrespondenceResolution"));
    List<String> reportArrays = List.of("representations", "parentComparisons", "relationComparisons", "propertyGroups",
        "recordCorrespondences", "sharedParentChecks", "adoptionReceipts", "displayGroups", "scopeAssessments",
        "useScopeDecisions", "operationPairDecisions", "quantityPresentations", "relationRoleGroups",
        "typeScopeAssessments", "quantityComparability", "effectConditions");
    Set<String> reportFields = new HashSet<>(reportArrays); reportFields.add("schemaVersion"); reportFields.add("claim");
    if (!fields(report).equals(reportFields)
        || !"ontology-semantic-correspondence-resolution-v7".equals(report.path("schemaVersion").asText())
        || !report.path("claim").isTextual()) throw invalid();
    for (String field : reportArrays) if (!report.path(field).isArray()) throw invalid();
    if (log.size() != 2 || maps.size() != 2) throw invalid();
    ObjectNode plan = object(log.get(1).path("adoptionPlan"));
    if (!hash(plan).equals(catalog.path("adoptionPlanSha256").asText())
        || !"scoped-reference-rule-v4".equals(plan.path("ruleVersion").asText())) throw invalid();
    ModulePublicationReference base = OntologyPublicationSupport.metadataModuleReference(object(plan.path("baseViewCheckpoint")));
    ObjectNode logHeader = header("ontology-current-business-view-log-v2", OntologyCatalogPublisher.REFINEMENT_TYPE);
    ObjectNode expectedLog = logHeader.deepCopy().put("recordKind", "CURRENT_VIEW_BINDING")
        .put("recipeVersion", "ontology-current-business-view-recipe-v13").put("catalogSha256", hash(catalog));
    expectedLog.set("handoffCheckpoint", catalog.path("handoffCheckpoint").deepCopy());
    expectedLog.set("adoptionPlan", plan.deepCopy());
    ObjectNode mapHeader = header("ontology-current-business-view-source-map-v2", OntologyCatalogPublisher.SOURCE_MAP_TYPE);
    ObjectNode expectedMap = mapHeader.deepCopy().put("recordKind", "HANDOFF_REFERENCE")
        .put("recipeVersion", "ontology-current-business-view-recipe-v13").put("adoptionPlanSha256", hash(plan));
    expectedMap.set("handoffCheckpoint", catalog.path("handoffCheckpoint").deepCopy());
    if (!same(log.get(0), logHeader) || !same(log.get(1), expectedLog)
        || !same(maps.get(0), mapHeader) || !same(maps.get(1), expectedMap)) throw invalid();
    Set<ArtifactReference> upstream = new HashSet<>();
    handoff.handoffDescriptors().forEach(d -> upstream.add(new ArtifactReference(d.artifactId(), d.sha256())));
    for (ModulePublicationReference parent : List.of(handoff.handoffCheckpoint(), base))
      upstream.add(new ArtifactReference(ArtifactId.parse(parent.moduleReceiptId().value()), parent.moduleReceiptSha256()));
    if (upstream.size() != receipt.upstreamArtifacts().size() || !upstream.equals(new HashSet<>(receipt.upstreamArtifacts()))) throw invalid();
    OntologyCatalogPublisher.requireCurrentPublicSafety(view, "");
    return new Context(handoff.handoff, handoff.bounded, view, plan.deepCopy(), ((ReadBoundary) store).counts(), ref, receipt.payloadArtifacts());
  }

  private static ObjectNode document(CanonicalModuleArtifactStore store, Map<String, VerifiedCanonicalPayload> payloads, String file, String type, String schema) {
    VerifiedCanonicalPayload payload = payload(store, payloads, file, type, schema, CanonicalMediaType.APPLICATION_JSON, PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
    ObjectNode value = OntologyPublicationSupport.standaloneDocument(payload, file, type, schema);
    value.remove(List.of("artifactType", "artifactId"));
    return value;
  }

  private static List<ObjectNode> rows(CanonicalModuleArtifactStore store, Map<String, VerifiedCanonicalPayload> payloads, String file, String type, String schema) {
    return OntologyPublicationSupport.parseCanonicalJsonl(payload(store, payloads, file, type, schema, CanonicalMediaType.APPLICATION_X_NDJSON, PublicContentExposure.METADATA_ONLY).canonicalUtf8());
  }

  private static VerifiedCanonicalPayload payload(CanonicalModuleArtifactStore store, Map<String, VerifiedCanonicalPayload> payloads, String file, String type, String schema, CanonicalMediaType media, PublicContentExposure exposure) {
    var value = payloads.get(file);
    if (value == null || !type.equals(value.descriptor().artifactType()) || !schema.equals(value.descriptor().schemaVersion()) || media != value.descriptor().mediaType()) throw invalid();
    var policy = store.resolveArtifactPolicy(new ArtifactPolicyKey(type, schema));
    if (policy.mediaType() != media || policy.publicContentExposure() != exposure
        || policy.envelopeKind() != (media == CanonicalMediaType.APPLICATION_JSON ? CanonicalEnvelopeKind.STANDALONE_JSON : CanonicalEnvelopeKind.CANONICAL_JSONL)
        || !value.descriptor().artifactId().value().startsWith(policy.artifactIdPrefix() + ":")) throw invalid();
    return value;
  }

  private static ObjectNode header(String schema, String type) {
    return JsonNodeFactory.instance.objectNode().put("schemaVersion", schema).put("artifactType", type).put("recordKind", "HEADER");
  }

  private static ObjectNode object(JsonNode value) { if (!(value instanceof ObjectNode result)) throw invalid(); return result; }
  private static Set<String> fields(JsonNode value) { Set<String> names = new HashSet<>(); value.fieldNames().forEachRemaining(names::add); return names; }
  private static String hash(JsonNode value) { return OntologyRefinementImport.sha256(JSON.encodeCanonical(value).copyToByteArray()); }
  private static boolean same(JsonNode a, JsonNode b) { return JSON.encodeCanonical(a).equals(JSON.encodeCanonical(b)); }

  /** Adds readiness metadata without changing the saved business records or admission. */
  public static ObjectNode derive(Context context) {
    if (context == null) throw invalid();
    ObjectNode view = context.currentView == null
        ? OntologyBusinessViewImport.deriveCurrentBusinessView(context.handoff).derivedView()
        : context.currentView.deepCopy();
    if (view.has("businessReadinessAssessment")) throw invalid();
    view.set("businessReadinessAssessment", assessment(view, context.inputVerification()));
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    result.put("inputVerification", context.inputVerification());
    result.put("admission", context.admission());
    result.set("derivedView", view);
    return result;
  }

  private static ObjectNode assessment(ObjectNode view, String inputVerification) {
    JsonNode report = view.path("semanticCorrespondenceResolution");
    ObjectNode assessment = JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-business-readiness-assessment-v1")
        .put("sourceSemanticReportVersion", report.path("schemaVersion").asText("NOT_AVAILABLE"))
        .put("inputVerification", inputVerification);
    for (String field : List.of("typeScopeAssessments", "quantityComparability")) {
      if (report.path(field).isArray()) assessment.set(field, report.path(field).deepCopy());
      else assessment.putArray(field);
    }
    ArrayNode effects = assessment.putArray("effectConditions");
    Set<String> existing = new HashSet<>();
    for (JsonNode value : report.path("effectConditions")) {
      ObjectNode row = object(value).deepCopy(); String ref = row.path("recordRef").asText();
      if (ref.isBlank() || !existing.add(ref)) throw invalid();
      appendAssessmentStates(row, "QUERY_READ".equals(row.path("operation").asText()));
      effects.add(row);
    }
    for (JsonNode value : view.at("/effectiveCatalog/relations")) {
      if (!"action-result".equals(value.path("relationFacet").asText())) continue;
      String ref = value.path("id").asText(value.path("key").asText());
      if (ref.isBlank() || !existing.add(ref)) continue;
      ObjectNode row = effects.addObject().put("recordRef", ref).put("state", "REVIEW_REQUIRED")
          .put("storedRecordSha256", hash(value)).put("semanticAdmissionChanged", false)
          .put("persistenceProven", false).put("reversalProven", false).put("completeAlgorithmVerified", false);
      for (String field : List.of("sourceReviewState", "adoptionState", "operation"))
        if (value.has(field)) row.set(field, value.path(field).deepCopy());
      appendAssessmentStates(row, false);
    }
    return assessment;
  }

  private static void appendAssessmentStates(ObjectNode row, boolean query) {
    row.put("sourceAvailability", "PERSISTED_RESULT_AVAILABLE")
        .put("sourceReadState", "NOT_SELECTED")
        .put("evidenceScope", "SAVED_SEMANTIC_RESULT")
        .put("reviewState", "REVIEWED_FACET_AVAILABLE".equals(row.path("state").asText())
            ? "REVIEWED_FACET_AVAILABLE" : "REVIEW_REQUIRED")
        .put("persistenceAssessment", query ? "NOT_APPLICABLE" : "NOT_EVALUATED")
        .put("reversalAssessment", query ? "NOT_APPLICABLE" : "NOT_EVALUATED")
        .put("algorithmAssessment", "NOT_EVALUATED");
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("invalid bounded business readiness input");
  }
}
