package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicy;
import org.sourceanalysis.app.artifact.CanonicalEnvelopeKind;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.PublicContentExposure;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.OntologyRunOutput;

/** Verifies the v24 publication against its two explicitly bound saved semantic inputs. */
public final class OntologyCompactBusinessViewReader {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String RECIPE = "ontology-current-business-view-recipe-v14";
  private OntologyCompactBusinessViewReader() {}

  public record Verified(ObjectNode catalog, OntologyRunOutput originalOutput,
      OntologyBusinessReadiness.Context context) {}

  public static Verified open(CanonicalModuleArtifactStore store, ModulePublicationReference ref,
      ReopenedModulePublication publication) {
    var receipt = publication.receipt();
    if (!ref.equals(publication.reference()) || !ref.address().equals(receipt.address())
        || !ref.moduleArtifactRoot().equals(receipt.moduleArtifactRoot())
        || !ref.moduleReceiptId().equals(receipt.moduleReceiptId())
        || !"v24".equals(receipt.moduleVersion())
        || receipt.status() != ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
        || !receipt.gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))
        || publication.payloads().size() != 5
        || !publication.payloads().stream().map(VerifiedCanonicalPayload::descriptor).toList()
            .equals(receipt.payloadArtifacts())) throw invalid();
    Map<String, VerifiedCanonicalPayload> payloads = new HashMap<>();
    for (var payload : publication.payloads())
      if (payloads.putIfAbsent(payload.descriptor().fileName(), payload) != null) throw invalid();
    ObjectNode catalog = document(store, payloads, OntologyCatalogPublisher.CATALOG_FILE,
        OntologyCatalogPublisher.CATALOG_TYPE, "ontology-current-business-view-catalog-v2");
    ObjectNode coverage = document(store, payloads, OntologyCatalogPublisher.COVERAGE_FILE,
        OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-current-business-view-coverage-v2");
    ObjectNode admission = document(store, payloads, OntologyCatalogPublisher.ADMISSION_FILE,
        OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-current-business-view-admission-v2");
    List<ObjectNode> log = rows(store, payloads, OntologyCatalogPublisher.REFINEMENT_FILE,
        OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-current-business-view-log-v2");
    List<ObjectNode> maps = rows(store, payloads, OntologyCatalogPublisher.SOURCE_MAP_FILE,
        OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-current-business-view-source-map-v2");
    if (log.size() != 2 || maps.size() != 2) throw invalid();
    ObjectNode map = maps.get(1);
    ModulePublicationReference handoff = OntologyPublicationSupport.metadataModuleReference(object(map.path("handoffCheckpoint")));
    ModulePublicationReference base = OntologyPublicationSupport.metadataModuleReference(object(map.path("baseViewCheckpoint")));
    OntologyBusinessReadiness.Context context = OntologyBusinessReadiness.open(
        boundedStore(store, handoff, base), handoff, base);
    ObjectNode view = object(catalog.path("derivedView"));
    String catalogHash = hash(catalog), coverageHash = hash(coverage);
    if (!fields(catalog).equals(Set.of("schemaVersion", "sourceBasis", "scope", "handoffCheckpoint", "recipeVersion", "derivedView", "adoptionPlanSha256", "dispositionCounts"))
        || !fields(coverage).equals(Set.of("schemaVersion", "catalogSha256", "historicalOutput", "execution", "counts"))
        || !fields(admission).equals(Set.of("schemaVersion", "catalogSha256", "coverageSha256", "admission", "formallyAdmitted", "semanticReviewState"))
        || !RECIPE.equals(catalog.path("recipeVersion").asText())
        || !catalog.path("handoffCheckpoint").equals(OntologyPublicationSupport.metadataNode(handoff))
        || !catalog.path("sourceBasis").equals(OntologyPublicationSupport.metadataNode(context.sourceBasis()))
        || !catalog.path("scope").equals(context.publishedScope())
        || !coverage.path("historicalOutput").equals(OntologyPublicationSupport.metadataNode(context.originalOutput()))
        || !catalogHash.equals(coverage.path("catalogSha256").asText())
        || !catalogHash.equals(admission.path("catalogSha256").asText())
        || !coverageHash.equals(admission.path("coverageSha256").asText())
        || !"WITHHELD".equals(admission.path("admission").asText())
        || !admission.path("formallyAdmitted").isBoolean() || admission.path("formallyAdmitted").asBoolean()
        || !context.originalOutput().semanticReviewState().equals(admission.path("semanticReviewState").asText())
        || !context.validateCompactDerivedView(view)) throw invalid();
    ObjectNode execution = object(coverage.path("execution")), counts = object(coverage.path("counts"));
    if (!fields(execution).equals(Set.of("tasks", "modelStarts")) || !execution.path("tasks").isArray()
        || !execution.path("tasks").isEmpty() || !execution.path("modelStarts").isIntegralNumber()
        || execution.path("modelStarts").longValue() != 0
        || !fields(counts).equals(Set.of("objects", "relations", "records", "issues"))) throw invalid();
    for (String name : List.of("objects", "relations", "records", "issues")) {
      JsonNode rows = "issues".equals(name) ? view.path(name) : view.path("effectiveCatalog").path(name);
      if (!rows.isArray() || !counts.path(name).isIntegralNumber() || counts.path(name).longValue() != rows.size()) throw invalid();
    }
    ObjectNode dispositions = object(catalog.path("dispositionCounts"));
    if (!fields(dispositions).equals(Set.of("APPLY", "DEFER", "REJECT"))) throw invalid();
    for (String state : List.of("APPLY", "DEFER", "REJECT")) {
      int count = 0;
      for (JsonNode row : view.path("dispositions"))
        if ("ADOPTION_DECISION".equals(row.path("kind").asText()) && state.equals(row.path("status").asText())) count++;
      if (!dispositions.path(state).isIntegralNumber() || dispositions.path(state).intValue() != count) throw invalid();
    }
    ObjectNode plan = context.adoptionPlan();
    ObjectNode expectedPlan = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", "ontology-refinement-plan-v16")
        .put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW");
    expectedPlan.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(handoff));
    expectedPlan.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(base));
    expectedPlan.putArray("tasks");
    if (!hash(plan).equals(catalog.path("adoptionPlanSha256").asText())
        || !hash(plan).equals(map.path("adoptionPlanSha256").asText())
        || !context.currentDerivedViewSha256().equals(map.path("currentDerivedViewSha256").asText())
        || !hash(expectedPlan).equals(map.path("planSha256").asText())
        || !"PERSISTED_VERIFIED".equals(map.path("inputVerification").asText())
        || !"NOT_SELECTED".equals(map.path("sourceReadState").asText())
        || !RECIPE.equals(map.path("recipeVersion").asText())
        || !"HANDOFF_REFERENCE".equals(map.path("recordKind").asText())
        || !fields(map).equals(Set.of("schemaVersion", "artifactType", "recordKind", "handoffCheckpoint", "baseViewCheckpoint", "recipeVersion", "adoptionPlanSha256", "planSha256", "currentDerivedViewSha256", "inputVerification", "sourceReadState", "publicationReadCounts", "materializationCounts"))) throw invalid();
    if (!log.get(0).equals(header("ontology-current-business-view-log-v2", OntologyCatalogPublisher.REFINEMENT_TYPE))
        || !maps.get(0).equals(header("ontology-current-business-view-source-map-v2", OntologyCatalogPublisher.SOURCE_MAP_TYPE))) throw invalid();
    ObjectNode expectedLog = header("ontology-current-business-view-log-v2", OntologyCatalogPublisher.REFINEMENT_TYPE)
        .put("recordKind", "CURRENT_VIEW_BINDING").put("recipeVersion", RECIPE).put("catalogSha256", catalogHash);
    expectedLog.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(handoff));
    expectedLog.set("adoptionPlan", plan);
    if (!log.get(1).equals(expectedLog)) throw invalid();
    ObjectNode reads = object(map.path("publicationReadCounts")), materialization = object(map.path("materializationCounts"));
    if (!fields(reads).equals(Set.of("handoff", "currentView", "denied"))
        || reads.path("handoff").asInt(-1) != 1 || reads.path("currentView").asInt(-1) != 1 || reads.path("denied").asInt(-1) != 0
        || !fields(materialization).equals(Set.of("metadataBytes", "largeTreesSkipped", "sourceRawTreesMaterialized", "verifiedPayloadBytes", "capturedPayloadBytes"))
        || materialization.path("sourceRawTreesMaterialized").asLong(-1) != 0) throw invalid();
    for (String name : fields(materialization))
      if (!materialization.path(name).isIntegralNumber() || materialization.path(name).longValue() < 0) throw invalid();
    Set<ArtifactReference> upstream = new HashSet<>();
    for (ArtifactDescriptor descriptor : context.handoffDescriptors()) upstream.add(new ArtifactReference(descriptor.artifactId(), descriptor.sha256()));
    for (ArtifactDescriptor descriptor : context.currentViewDescriptors()) upstream.add(new ArtifactReference(descriptor.artifactId(), descriptor.sha256()));
    for (ModulePublicationReference input : List.of(handoff, base))
      upstream.add(new ArtifactReference(ArtifactId.parse(input.moduleReceiptId().value()), input.moduleReceiptSha256()));
    if (upstream.size() != receipt.upstreamArtifacts().size() || !upstream.equals(new HashSet<>(receipt.upstreamArtifacts()))) throw invalid();
    OntologyCatalogPublisher.requireCurrentPublicSafety(catalog, "");
    OntologyCatalogPublisher.requireCurrentPublicSafety(coverage, "");
    OntologyCatalogPublisher.requireCurrentPublicSafety(admission, "");
    return new Verified(catalog, context.originalOutput(), context);
  }

  private static CanonicalModuleArtifactStore boundedStore(CanonicalModuleArtifactStore delegate,
      ModulePublicationReference handoff, ModulePublicationReference base) {
    return new CanonicalModuleArtifactStore() {
      private boolean handoffRead;
      private boolean baseRead;
      @Override public InstalledModulePublication install(ModuleInstallRequest request) { throw invalid(); }
      @Override public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) { return delegate.resolveArtifactPolicy(key); }
      @Override public VerifiedPublicationBytes readVerifiedPublicationBytes(ModulePublicationReference ref, Set<String> selected) {
        if (handoffRead || !handoff.equals(ref)) throw invalid();
        handoffRead = true;
        return delegate.readVerifiedPublicationBytes(ref, selected);
      }
      @Override public ReopenedModulePublication reopen(ModulePublicationReference ref) {
        if (!handoffRead || baseRead || !base.equals(ref)) throw invalid();
        baseRead = true;
        return delegate.reopen(ref);
      }
    };
  }

  private static ObjectNode document(CanonicalModuleArtifactStore store, Map<String, VerifiedCanonicalPayload> payloads,
      String file, String type, String schema) {
    var payload = payload(store, payloads, file, type, schema, CanonicalMediaType.APPLICATION_JSON, PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
    JsonNode parsed = JSON.parseCanonical(payload.canonicalUtf8());
    ObjectNode value = object(parsed);
    if (!type.equals(value.path("artifactType").asText()) || !schema.equals(value.path("schemaVersion").asText())
        || !payload.descriptor().artifactId().value().equals(value.path("artifactId").asText())) throw invalid();
    value.remove(List.of("artifactType", "artifactId"));
    return value;
  }

  private static List<ObjectNode> rows(CanonicalModuleArtifactStore store, Map<String, VerifiedCanonicalPayload> payloads,
      String file, String type, String schema) {
    return OntologyPublicationSupport.parseCanonicalJsonl(payload(store, payloads, file, type, schema,
        CanonicalMediaType.APPLICATION_X_NDJSON, PublicContentExposure.METADATA_ONLY).canonicalUtf8());
  }

  private static VerifiedCanonicalPayload payload(CanonicalModuleArtifactStore store, Map<String, VerifiedCanonicalPayload> payloads,
      String file, String type, String schema, CanonicalMediaType media, PublicContentExposure exposure) {
    var value = payloads.get(file);
    if (value == null || !type.equals(value.descriptor().artifactType()) || !schema.equals(value.descriptor().schemaVersion())
        || media != value.descriptor().mediaType()) throw invalid();
    var policy = store.resolveArtifactPolicy(new ArtifactPolicyKey(type, schema));
    if (policy.mediaType() != media || policy.publicContentExposure() != exposure
        || policy.envelopeKind() != (media == CanonicalMediaType.APPLICATION_JSON ? CanonicalEnvelopeKind.STANDALONE_JSON : CanonicalEnvelopeKind.CANONICAL_JSONL)
        || !value.descriptor().artifactId().value().startsWith(policy.artifactIdPrefix() + ":")) throw invalid();
    return value;
  }

  private static ObjectNode header(String schema, String type) {
    return com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", schema).put("artifactType", type).put("recordKind", "HEADER");
  }
  private static ObjectNode object(JsonNode value) { if (!(value instanceof ObjectNode object)) throw invalid(); return object; }
  private static Set<String> fields(JsonNode value) { Set<String> result = new HashSet<>(); value.fieldNames().forEachRemaining(result::add); return result; }
  private static String hash(JsonNode value) { return OntologyRefinementImport.sha256(JSON.encodeCanonical(value).copyToByteArray()); }
  private static IllegalArgumentException invalid() { return new IllegalArgumentException("invalid compact business view"); }
}
