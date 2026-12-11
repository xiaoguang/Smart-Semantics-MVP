package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition;
import org.sourceanalysis.app.runtime.OntologyRunOutput;

/** Real canonical installation and reopen; these small bodies test metadata, not business semantics. */
class OntologyReviewedCompositionArtifactContractTest {
  @TempDir Path temporary;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final List<String> PARTS = List.of("admission", "catalog", "coverage", "log", "source-map");
  private static final List<String> FILES = List.of("ontology-admission.json", "ontology-catalog.json", "ontology-coverage.json", "ontology-refinement.jsonl", "ontology-source-map.jsonl");
  private static final List<String> TYPES = List.of("ADMISSION", "CATALOG", "COVERAGE", "REFINEMENT", "SOURCE_MAP");

  @Test void scopedOwnerReleasesUnselectedParentTreeAndKeepsPublicDocumentsDetached() throws Exception {
    OwnerFixture f = ownerFixture();
    var actual = scopedOwner(f.parent(), f);
    assertThat(retainsMarker(actual, f.marker())).as("unselected parent tree must be released after projection").isFalse();
    var expected = scopedOwner(f.cleanParent(), f);
    assertThat(actual.publishedScope()).isEqualTo(f.scope());
    assertThat(actual.baseCheckpoint()).isEqualTo(f.original().catalogCheckpoint());
    assertThat(actual.binding()).isEqualTo(expected.binding());
    Map<String, JsonNode> documents = OntologyReviewedComposition.documentsScopedRelations(f.run(), actual, f.privateInput());
    assertThat(documents).isEqualTo(OntologyReviewedComposition.documentsScopedRelations(f.run(), expected, f.privateInput()));
    assertDocuments(documents, f);
    actual.publishedScope().removeAll();
    actual.derivedView().removeAll();
    actual.binding().removeAll();
    mutatePublicDocuments(documents);
    assertThat(actual.publishedScope()).isEqualTo(f.scope());
    assertThat(actual.derivedView()).isEqualTo(f.view());
    assertThat(actual.binding()).isEqualTo(expected.binding());
    assertThat(OntologyReviewedComposition.documentsScopedRelations(f.run(), actual, f.privateInput()))
        .isEqualTo(OntologyReviewedComposition.documentsScopedRelations(f.run(), expected, f.privateInput()));
  }

  @Test void compositionOwnerReleasesUnselectedParentTreeAndKeepsScopeAndHandoff() throws Exception {
    OwnerFixture f = ownerFixture();
    var actual = compositionOwner(f.parent(), f);
    assertThat(retainsMarker(actual, f.marker())).as("v27 owner must retain metadata, not its complete parent").isFalse();
    var expected = compositionOwner(f.cleanParent(), f);
    assertThat(actual.publishedScope()).isEqualTo(f.scope());
    assertThat(actual.handoffCheckpoint()).isEqualTo(f.handoff());
    assertThat(actual.binding()).isEqualTo(expected.binding());
    Map<String, JsonNode> documents = OntologyReviewedComposition.documents(f.run(), actual, f.privateInput());
    assertThat(documents).isEqualTo(OntologyReviewedComposition.documents(f.run(), expected, f.privateInput()));
    assertDocuments(documents, f);
    actual.publishedScope().removeAll();
    actual.derivedView().removeAll();
    actual.binding().removeAll();
    mutatePublicDocuments(documents);
    assertThat(actual.publishedScope()).isEqualTo(f.scope());
    assertThat(actual.handoffCheckpoint()).isEqualTo(f.handoff());
    assertThat(actual.derivedView()).isEqualTo(f.view());
    assertThat(actual.binding()).isEqualTo(expected.binding());
    assertThat(OntologyReviewedComposition.documents(f.run(), actual, f.privateInput()))
        .isEqualTo(OntologyReviewedComposition.documents(f.run(), expected, f.privateInput()));
  }

  @Test void semanticScopedClonePreservesMetadataWithoutReacquiringParentTree() throws Exception {
    OwnerFixture f = ownerFixture();
    var old = scopedOwner(f.parent(), f);
    var semantic = old.withSemanticCitationLifecyclePublication();
    assertThat(retainsMarker(semantic, f.marker())).as("semantic clone must not retain the old parent").isFalse();
    assertThat(semantic.publishedScope()).isEqualTo(f.scope());
    assertThat(semantic.baseCheckpoint()).isEqualTo(f.original().catalogCheckpoint());
    assertThat(semantic.producerVersion()).isEqualTo("ontology-citation-lifecycle");
    ObjectNode binding = semantic.binding();
    assertThat(binding.path("schemaVersion").asText()).isEqualTo("ontology-citation-lifecycle-binding");
    assertThat(binding.path("recipeVersion").asText()).isEqualTo("adopted-citation-history-migration");
    binding.put("schemaVersion", "ontology-scoped-relation-binding-v5");
    binding.put("recipeVersion", "ontology-scoped-relation-recipe-v7");
    assertThat(binding).isEqualTo(old.binding());
    Map<String, JsonNode> expected = OntologyReviewedComposition.documentsScopedRelations(f.run(), semantic, f.privateInput());
    assertDocuments(expected, f);
    assertThat(expected.get("ontology-catalog.json").path("schemaVersion").asText())
        .isEqualTo("ontology-catalog-with-citation-lifecycle");
    Map<String, JsonNode> changed = OntologyReviewedComposition.documentsScopedRelations(f.run(), semantic, f.privateInput());
    mutatePublicDocuments(changed);
    semantic.publishedScope().removeAll();
    assertThat(OntologyReviewedComposition.documentsScopedRelations(f.run(), semantic, f.privateInput())).isEqualTo(expected);
    assertThat(old.publishedScope()).isEqualTo(f.scope());
  }

  @Test void installsFiveCompositionFilesAndReopensAfterClosingWriter() throws Exception {
    CanonicalArtifactPolicyRegistry policies = policies();
    Path root = Files.createDirectory(temporary.resolve("store"));
    ModulePublicationReference ref;
    try (var handle = RunStoreBootstrap.openForTest(root)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      ref = modules.install(request(policies, payloads(modules), "v27")).reference();
    }
    try (var handle = RunStoreBootstrap.open(root)) {
      var reopened = OntologyP09StorageFixture.moduleStore(handle, policies).reopen(ref);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo("v27");
      assertThat(reopened.payloads()).extracting(p -> p.descriptor().fileName()).containsExactlyElementsOf(FILES);
      for (int i = 0; i < PARTS.size(); i++)
        assertThat(reopened.payloads().get(i).descriptor().schemaVersion())
            .isEqualTo("ontology-reviewed-composition-" + PARTS.get(i) + "-v1");
    }
  }

  @Test void legacyProducerCannotInstallNewShapeAndMissingMemberIsRejected() throws Exception {
    var policies = policies();
    try (var handle = RunStoreBootstrap.openForTest(Files.createDirectory(temporary.resolve("reject")))) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      List<CanonicalModulePayload> values = payloads(modules);
      assertThatThrownBy(() -> modules.install(request(policies, values, "v25")))
          .isInstanceOf(ArtifactStoreException.class);
      assertThatThrownBy(() -> modules.install(request(policies, values.subList(0, 4), "v27")))
          .isInstanceOf(ArtifactStoreException.class);
    }
  }

  /** Controlled private-constructor fixtures test retention only, not publication authentication. */
  private static OwnerFixture ownerFixture() {
    JsonNodeFactory n = JsonNodeFactory.instance;
    AnalysisRunId run = AnalysisRunId.parse("analysis-run:" + "1".repeat(64));
    AnalysisStepPublicationReference source = stepReference(run, AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '2');
    AnalysisStepPublicationReference evidence = stepReference(run, AnalysisStepKey.BUSINESS_FLOWS, '3');
    ModulePublicationReference base = moduleReference(run, '4');
    ModulePublicationReference handoff = moduleReference(run, '5');
    OntologyRunOutput original = new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
        null, base, evidence, EntryEvidenceCanonicalStoreContractTest.preparedBasis(source, '6'),
        "7".repeat(64), true, true, true, "CANDIDATE_UNREVIEWED");
    ObjectNode scope = n.objectNode().put("scopeRef", "neutral-published-scope");
    scope.putArray("taskRefs").add("neutral-task");
    ObjectNode view = n.objectNode();
    ObjectNode effective = view.putObject("effectiveCatalog");
    effective.putArray("objects").addObject().put("id", "neutral-object").put("meaning", "retained value");
    effective.putArray("relations"); effective.putArray("records");
    view.putObject("reviewedComposition").put("reviewAuthor", "NEUTRAL_REVIEWER").putArray("facts");
    ObjectNode scoped = view.putObject("scopedRelations");
    for (String field : List.of("liveReadings", "liveQuestionDispositions", "evidenceSupersessions",
        "evidenceIndex", "currentQuestionDispositions", "modelReviewReceipts", "repairDispositions"))
      scoped.putArray(field);
    ObjectNode input = n.objectNode().put("schemaVersion", "ontology-scoped-evidence-history-input-v1");
    input.putArray("sourceUnits"); input.putArray("scopeObservations");
    input.putObject("review").put("originalSha256", "8".repeat(64));
    ObjectNode cleanParent = n.objectNode(); cleanParent.set("scope", scope.deepCopy());
    cleanParent.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(handoff));
    String marker = "unselected-parent-payload:" + "x".repeat(65_536);
    ObjectNode parent = cleanParent.deepCopy(); parent.putObject("unusedParentArchive").put("body", marker);
    ArtifactReference baseArtifact = new ArtifactReference(ArtifactId.parse("ontology-current-business-view-catalog:" + "9".repeat(64)),
        Sha256Digest.parse("a".repeat(64)));
    ArtifactReference privateInput = new ArtifactReference(ArtifactId.parse("model-job-execution-config:" + "b".repeat(64)),
        Sha256Digest.parse("b".repeat(64)));
    return new OwnerFixture(run, parent, cleanParent, scope, view, input, original, handoff, baseArtifact, privateInput, marker);
  }

  private static OntologyReviewedComposition.VerifiedScopedRelations scopedOwner(ObjectNode parent, OwnerFixture f)
      throws Exception {
    Class<?> executionType = Class.forName(OntologyReviewedComposition.class.getName() + "$LiveExecution");
    var executionConstructor = executionType.getDeclaredConstructor(ArrayNode.class, int.class, int.class, int.class);
    executionConstructor.setAccessible(true);
    Object execution = executionConstructor.newInstance(JsonNodeFactory.instance.arrayNode(), 0, 0, 0);
    var constructor = OntologyReviewedComposition.VerifiedScopedRelations.class.getDeclaredConstructor(
        ObjectNode.class, ObjectNode.class, ObjectNode.class, OntologyRunOutput.class, ArtifactReference.class,
        List.class, ObjectNode.class, executionType);
    constructor.setAccessible(true);
    return constructor.newInstance(parent, f.view().deepCopy(), f.input(), f.original(), f.baseArtifact(), List.of(), null, execution);
  }

  private static OntologyReviewedComposition.Verified compositionOwner(ObjectNode parent, OwnerFixture f) throws Exception {
    var constructor = OntologyReviewedComposition.Verified.class.getDeclaredConstructor(ObjectNode.class,
        ObjectNode.class, ObjectNode.class, OntologyRunOutput.class, ArtifactReference.class, List.class);
    constructor.setAccessible(true);
    return constructor.newInstance(parent, f.view().deepCopy(), f.input(), f.original(), f.baseArtifact(), List.of());
  }

  private static void assertDocuments(Map<String, JsonNode> documents, OwnerFixture f) {
    assertThat(documents.keySet()).containsExactlyInAnyOrderElementsOf(FILES);
    JsonNode catalog = documents.get("ontology-catalog.json");
    assertThat(catalog.path("scope")).isEqualTo(f.scope());
    assertThat(catalog.path("baseViewCheckpoint")).isEqualTo(OntologyPublicationSupport.metadataNode(f.original().catalogCheckpoint()));
    assertThat(catalog.path("derivedView")).isEqualTo(f.view());
    assertThat(documents.get("ontology-admission.json").path("admission").asText()).isEqualTo("WITHHELD");
    assertThat(documents.get("ontology-admission.json").path("formallyAdmitted").asBoolean()).isFalse();
  }

  private static void mutatePublicDocuments(Map<String, JsonNode> documents) {
    ((ObjectNode) documents.get("ontology-catalog.json").path("derivedView")).removeAll();
    ((ObjectNode) documents.get("ontology-catalog.json").path("scope")).removeAll();
    ((ObjectNode) documents.get("ontology-refinement.jsonl").get(1).path("binding")).removeAll();
  }

  /** Detects copied retention as well as the original parent identity; no GC/timing assertion. */
  private static boolean retainsMarker(Object root, String marker) throws IllegalAccessException {
    return retainsMarker(root, marker, Collections.newSetFromMap(new IdentityHashMap<>()));
  }

  private static boolean retainsMarker(Object value, String marker, Set<Object> seen) throws IllegalAccessException {
    if (value == null || !seen.add(value)) return false;
    if (value instanceof String string) return marker.equals(string);
    if (value instanceof JsonNode node) {
      if (node.isTextual()) return marker.equals(node.textValue());
      for (JsonNode child : node) if (retainsMarker(child, marker, seen)) return true;
      return false;
    }
    if (value instanceof Iterable<?> values) {
      for (Object child : values) if (retainsMarker(child, marker, seen)) return true;
      return false;
    }
    if (value instanceof Map<?, ?> map) {
      for (Object child : map.values()) if (retainsMarker(child, marker, seen)) return true;
      return false;
    }
    if (!value.getClass().getName().startsWith("org.sourceanalysis.")) return false;
    for (var field : value.getClass().getDeclaredFields()) {
      if (Modifier.isStatic(field.getModifiers())) continue;
      field.setAccessible(true);
      if (retainsMarker(field.get(value), marker, seen)) return true;
    }
    return false;
  }

  private static AnalysisStepPublicationReference stepReference(AnalysisRunId run, AnalysisStepKey step, char digit) {
    String hash = String.valueOf(digit).repeat(64);
    return new AnalysisStepPublicationReference(new AnalysisStepPublicationAddress(run, step),
        AnalysisStepArtifactRoot.parse("analysis-step-root:" + hash),
        AnalysisStepReceiptId.parse("analysis-step-receipt:" + hash), Sha256Digest.parse(hash));
  }

  private static ModulePublicationReference moduleReference(AnalysisRunId run, char digit) {
    String hash = String.valueOf(digit).repeat(64);
    return new ModulePublicationReference(new AnalysisStepModuleAddress(run, AnalysisStepKey.REPOSITORY_KNOWLEDGE,
        6, "ontology-catalog-publisher"), ModuleArtifactRoot.parse("module-root:" + hash),
        ModuleReceiptId.parse("module-receipt:" + hash), Sha256Digest.parse(hash));
  }

  private record OwnerFixture(AnalysisRunId run, ObjectNode parent, ObjectNode cleanParent, ObjectNode scope,
      ObjectNode view, ObjectNode input, OntologyRunOutput original, ModulePublicationReference handoff,
      ArtifactReference baseArtifact, ArtifactReference privateInput, String marker) {}

  private static CanonicalArtifactPolicyRegistry policies() throws Exception {
    try (var in = OntologyReviewedCompositionArtifactContractTest.class.getResourceAsStream(
        "/org/sourceanalysis/app/artifact/policies/output-policy-v26.json")) {
      assertThat(in).as("reviewed composition formal registry is registered").isNotNull();
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(in.readAllBytes()), JSON);
    }
  }
  private static List<CanonicalModulePayload> payloads(CanonicalModuleArtifactStore modules) {
    List<CanonicalModulePayload> values = new ArrayList<>();
    for (int i = 0; i < PARTS.size(); i++) {
      String type = "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + TYPES.get(i);
      String schema = "ontology-reviewed-composition-" + PARTS.get(i) + "-v1";
      ObjectNode body = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema);
      if (i >= 3) body.put("artifactType", type);
      values.add(i < 3 ? OntologyPublicationSupport.standalonePayload(modules, FILES.get(i), type, schema, body)
          : OntologyPublicationSupport.jsonlPayload(modules, FILES.get(i), type, schema, List.of(body)));
    }
    return values;
  }
  private static ModuleInstallRequest request(CanonicalArtifactPolicyRegistry policies,
      List<CanonicalModulePayload> values, String version) {
    var run = AnalysisRunId.parse("analysis-run:" + "7".repeat(64));
    return new ModuleInstallRequest(new AnalysisStepModuleAddress(run, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6,
        "ontology-catalog-publisher"), version, List.of(new ArtifactReference(
            ArtifactId.parse("repository-knowledge-ontology-catalog:" + "1".repeat(64)), Sha256Digest.parse("2".repeat(64)))),
        OntologyP09StorageFixture.controls(policies), ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
        List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"), values);
  }
}
