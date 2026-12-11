package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Ordinary C → R → B crosses the real publication prerequisites without semantic owner gates. */
class OntologyReadingDrivenBindingPublicationTest {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String POLICY = "ontology-reading-driven-basic-validation";
  private static final String PROJECTION = OntologyRequestFactory.SCOPED_PROJECTION_V1;
  private static final List<String> CATEGORIES = List.of("entities", "identities", "properties", "relations",
      "actions", "rules", "processes", "dimensions", "measures", "metrics");
  @TempDir Path temporary;

  @Test
  void formalComputationReferenceAndBindingKeepExactRecordsWithoutSemanticPrerequisiteProofs() throws Exception {
    var policies = policies();
    var controls = OntologyP09StorageFixture.controls(policies);
    Path store = Files.createDirectories(temporary.resolve("store"));
    Path journal = Files.createDirectories(temporary.resolve("journal"));
    ModulePublicationReference bindingCheckpoint;
    SelectedSourceBasis basis;
    ObjectNode witnesses = J.objectNode();
    String expectedDigest;
    try (var handle = RunStoreBootstrap.openForTest(store)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      var scoped = prepareLocalStage(journal, modules, steps, controls, policies);
      basis = scoped.step05().sourceBasis();
      var manifest = scoped.manifest().asSharedMaterials();
      var profile = OntologyUseTaskPlannerTest.profile();
      String scopeSha = hash(scoped.selection().receipt()), finalSha = hash(strings(scoped.finalTaskRefs()));
      witnesses.put("sourceBasisSha256", hash(OntologyRuntimeCodec.encodeSelectedSourceBasis(basis)))
          .put("manifestSha256", manifest.canonicalSha256()).put("scopeReceiptSha256", scopeSha);
      witnesses.set("finalTaskRefs", strings(scoped.finalTaskRefs()));
      witnesses.putArray("owners"); witnesses.putObject("sourceMaps"); witnesses.putObject("schemas");
      capture(witnesses, scoped.localCheckpoint(), scoped.localPrepared());
      var factory = new OntologyRequestFactory(PROJECTION, POLICY);
      var publisher = new OntologyCatalogPublisher(modules, steps, modules, controls,
          PROJECTION, verifier(witnesses), POLICY).withSemanticUsePublication(true);
      Map<String, OntologyUsePrerequisites.Snapshot> snapshots = new LinkedHashMap<>(scoped.localSnapshots());
      var localPrior = OntologyScopedReferencePersistenceTest.prerequisiteRun(scoped);

      Map<String, PreparedOntologyUseRequest> computations = new LinkedHashMap<>();
      for (String ref : scoped.finalTaskRefs()) if (manifest.task(ref).kind() == OntologyUseKind.COMPUTATION)
        computations.put(ref, factory.prepareScopedComputationUse(manifest, ref, scoped.scenario().fixture().corpus(),
            scoped.scenario().fixture().materials(), profile, OntologyUsePersistenceP09Test.actualIdentity(), scopeSha,
            finalSha, OntologyUseKind.COMPUTATION, OntologyUseWireContract.readingDrivenSchemaId(OntologyUseKind.COMPUTATION)));
      assertThat(computations).isNotEmpty();
      var computationResults = execute(computations, journal.resolve("ordinary-c"), "ordinary-c", profile);
      var computationPublication = publisher.publishScopedComputation(run("ordinary-c-publication"), controls,
          scoped.step05().stepReference(), basis, manifest, scoped.scenario().fixture().materials(), computationResults,
          scoped.selection(), List.of(), scoped.finalTaskRefs(), OntologyUseKind.COMPUTATION, profile, computations);
      capture(witnesses, computationPublication.checkpoint(), computations);
      computationResults.outcomes().forEach(value -> snapshots.put(value.taskRef(), value.snapshot().orElseThrow()));
      var computationPrior = prior(computationPublication.checkpoint(), manifest, computations.keySet().stream().sorted().toList());

      Map<String, PreparedOntologyUseRequest> references = new LinkedHashMap<>();
      Map<String, OntologyUsePrerequisites> referencePrerequisites = new LinkedHashMap<>();
      for (String ref : scoped.referenceTaskRefs()) {
        var prerequisites = prerequisites(manifest, ref, snapshots);
        referencePrerequisites.put(ref, prerequisites);
        references.put(ref, factory.prepareScopedRelationUse(manifest, ref, scoped.scenario().fixture().corpus(),
            scoped.scenario().fixture().materials(), prerequisites, profile, OntologyUsePersistenceP09Test.actualIdentity(),
            scopeSha, finalSha, OntologyUseKind.REFERENCE, OntologyUseWireContract.readingDrivenSchemaId(OntologyUseKind.REFERENCE),
            List.of(localPrior)));
      }
      var referenceResults = execute(references, journal.resolve("ordinary-r"), "ordinary-r", profile);
      var referencePublication = publisher.publishScopedCatalog(run("ordinary-r-publication"), controls,
          scoped.step05().stepReference(), basis, manifest, scoped.scenario().fixture().corpus(),
          scoped.scenario().fixture().materials(), referenceResults, scoped.selection(), List.of(), scoped.finalTaskRefs(),
          OntologyUseKind.REFERENCE, profile, references, referencePrerequisites, List.of(localPrior));
      capture(witnesses, referencePublication.checkpoint(), references);
      referenceResults.outcomes().forEach(value -> snapshots.put(value.taskRef(), value.snapshot().orElseThrow()));
      var referencePrior = prior(referencePublication.checkpoint(), manifest, references.keySet().stream().sorted().toList());
      var priors = List.of(localPrior, computationPrior, referencePrior).stream()
          .sorted(Comparator.comparing(OntologyRunInputs.PrerequisiteRun::referenceKey)).toList();

      Map<String, PreparedOntologyUseRequest> bindings = new LinkedHashMap<>();
      Map<String, OntologyUsePrerequisites> bindingPrerequisites = new LinkedHashMap<>();
      for (String ref : scoped.finalTaskRefs()) if (manifest.task(ref).kind() == OntologyUseKind.BUSINESS_BINDING) {
        var prerequisites = prerequisites(manifest, ref, snapshots);
        bindingPrerequisites.put(ref, prerequisites);
        bindings.put(ref, factory.prepareScopedRelationUse(manifest, ref, scoped.scenario().fixture().corpus(),
            scoped.scenario().fixture().materials(), prerequisites, profile, OntologyUsePersistenceP09Test.actualIdentity(),
            scopeSha, finalSha, OntologyUseKind.BUSINESS_BINDING,
            OntologyUseWireContract.readingDrivenSchemaId(OntologyUseKind.BUSINESS_BINDING), priors));
      }
      assertThat(bindings).isNotEmpty();
      bindings.values().forEach(value -> assertThat(value.packet().input().path("availableBindings")).isNotEmpty());
      var bindingResults = execute(bindings, journal.resolve("ordinary-b"), "ordinary-b", profile);
      var bindingPublication = publisher.publishScopedCatalog(run("ordinary-b-publication"), controls,
          scoped.step05().stepReference(), basis, manifest, scoped.scenario().fixture().corpus(),
          scoped.scenario().fixture().materials(), bindingResults, scoped.selection(), List.of(), scoped.finalTaskRefs(),
          OntologyUseKind.BUSINESS_BINDING, profile, bindings, bindingPrerequisites, priors);
      bindingCheckpoint = bindingPublication.checkpoint();
      capture(witnesses, bindingCheckpoint, bindings);
      var reopened = new OntologyCheckpointReader(modules, steps, null, verifier(witnesses))
          .reopenScopedCatalog(bindingCheckpoint, basis);
      assertThat(reopened.publishedOutcomes()).hasSize(bindings.size());
      for (var outcome : reopened.publishedOutcomes()) {
        var original = bindingResults.outcomes().stream().filter(value -> value.taskRef().equals(outcome.taskRef())).findFirst().orElseThrow();
        assertThat(outcome.response().orElseThrow().canonicalJson()).isEqualTo(original.response().orElseThrow().canonicalJson());
        assertThat(outcome.validation().path("derivedOntology").path("metrics")).isEmpty();
      }
      java.util.Set<String> expectedCandidates = new java.util.TreeSet<>();
      bindings.forEach((task, prepared) -> prepared.packet().input().path("availableBindings").fieldNames()
          .forEachRemaining(key -> {
            String base = "/bindingResults/" + escape(key) + "/ontology/";
            expectedCandidates.add(task + "|entities|" + base + "entities/0");
            expectedCandidates.add(task + "|measures|" + base + "measures/0");
          }));
      java.util.Set<String> actualCandidates = new java.util.TreeSet<>();
      for (JsonNode candidate : bindingPublication.catalog().path("candidateRecords")) {
        JsonNode ref = candidate.path("ref");
        actualCandidates.add(ref.path("taskRef").asText() + "|" + ref.path("category").asText() + "|" + ref.path("path").asText());
      }
      assertThat(actualCandidates).isEqualTo(expectedCandidates);
      assertThat(bindingPublication.catalog().path("programMetrics")).isEmpty();
      assertThat(modules.reopen(bindingCheckpoint).payloads()).hasSize(5);
      expectedDigest = digest(reopened.publishedOutcomes());
    }
    Process child = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        "-Xmx256m", "-cp", System.getProperty("surefire.test.class.path"), FreshReader.class.getName(), store.toString(),
        encode(OntologyPublicationSupport.metadataNode(bindingCheckpoint)), encode(OntologyRuntimeCodec.encodeSelectedSourceBasis(basis)),
        encode(witnesses), expectedDigest).redirectErrorStream(true).start();
    boolean ended = child.waitFor(45, TimeUnit.SECONDS);
    if (!ended) { child.destroyForcibly(); child.waitFor(5, TimeUnit.SECONDS); }
    String output = new String(child.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    assertThat(ended).as(output).isTrue(); assertThat(child.exitValue()).as(output).isZero();
    assertThat(output).contains("ORDINARY_BINDING_REOPEN_OK");
  }

  public static final class FreshReader {
    public static void main(String[] args) throws Exception {
      var checkpoint = OntologyPublicationSupport.metadataModuleReference(decode(args[1]));
      var basis = OntologyRuntimeCodec.decodeSelectedSourceBasis(decode(args[2]));
      var policies = policies();
      try (var handle = RunStoreBootstrap.open(Path.of(args[0]))) {
        var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
        var steps = OntologyP09StorageFixture.stepStore(handle, policies);
        var reopened = new OntologyCheckpointReader(modules, steps, null, verifier(decode(args[3])))
            .reopenScopedCatalog(checkpoint, basis);
        if (!args[4].equals(digest(reopened.publishedOutcomes()))) throw new AssertionError("binding outcomes changed in new JVM");
        System.out.println("ORDINARY_BINDING_REOPEN_OK");
      }
    }
  }

  private static void capture(ObjectNode witnesses, ModulePublicationReference checkpoint,
      Map<String, PreparedOntologyUseRequest> prepared) {
    ObjectNode owner = witnesses.withArray("owners").addObject();
    owner.set("checkpoint", OntologyPublicationSupport.metadataNode(checkpoint));
    owner.set("taskRefs", strings(prepared.keySet().stream().sorted().toList()));
    prepared.forEach((ref, value) -> {
      ((ObjectNode) witnesses.path("sourceMaps")).put(ref, hash(value.packet().sourceMap()));
      ((ObjectNode) witnesses.path("schemas")).put(ref, value.schema().path("$id").asText());
    });
  }

  private static OntologyCheckpointReader.ScopedProjectionVerifier verifier(ObjectNode witnesses) {
    return (checkpoint, basis, manifest, selection, outcomes) -> {
      JsonNode owner = null;
      for (JsonNode candidate : witnesses.path("owners"))
        if (candidate.path("checkpoint").equals(OntologyPublicationSupport.metadataNode(checkpoint))) owner = candidate;
      assertThat(owner).isNotNull();
      assertThat(hash(OntologyRuntimeCodec.encodeSelectedSourceBasis(basis))).isEqualTo(witnesses.path("sourceBasisSha256").asText());
      assertThat(manifest.canonicalSha256()).isEqualTo(witnesses.path("manifestSha256").asText());
      assertThat(selection.scopeReceiptSha256()).isEqualTo(witnesses.path("scopeReceiptSha256").asText());
      assertThat(strings(selection.finalTaskRefs())).isEqualTo(witnesses.path("finalTaskRefs"));
      assertThat(strings(selection.stageTaskRefs())).isEqualTo(owner.path("taskRefs"));
      assertThat(outcomes).hasSize(owner.path("taskRefs").size());
      for (var outcome : outcomes) {
        assertThat(outcome.response().orElseThrow().schemaVersion()).isEqualTo(witnesses.path("schemas").path(outcome.taskRef()).asText());
        assertThat(hash(outcome.sourceMap())).isEqualTo(witnesses.path("sourceMaps").path(outcome.taskRef()).asText());
      }
    };
  }

  private static OntologyUseRoundResultSet execute(Map<String, PreparedOntologyUseRequest> prepared,
      Path journal, String name, OntologyProfile profile) throws Exception {
    var result = new OntologyTaskExecutor(OntologyUsePersistenceP09Test.config(Files.createDirectories(journal),
        new OrdinaryProvider(prepared), run(name), profile)).executeUses(new ArrayList<>(prepared.values()), "ontologyEntryPair");
    assertThat(result.outcomes()).allSatisfy(value -> assertThat(value.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
    return result;
  }

  private static final class OrdinaryProvider implements StructuredModelProvider {
    private final Map<String, PreparedOntologyUseRequest> prepared;
    OrdinaryProvider(Map<String, PreparedOntologyUseRequest> prepared) { this.prepared = Map.copyOf(prepared); }
    @Override public StructuredModelResponse generate(StructuredModelRequest request) { return generate(request, ignored -> {}); }
    @Override public StructuredModelResponse generate(StructuredModelRequest request, Consumer<StructuredModelRawCapture> observer) {
      var actual = prepared.get(request.taskId());
      if (actual == null || !actual.request().equals(request)) throw new AssertionError("unprepared ordinary request");
      var task = actual.packet().task();
      ObjectNode raw = J.objectNode().put("taskRef", task.taskRef()).put("kind", task.kind().name());
      if (task.kind() != OntologyUseKind.COMPUTATION) raw.put("kindVariant", task.recipeMetadata().path("kindVariant").asText());
      raw.putArray("unknowns");
      ObjectNode scope = raw.putObject("scopeAssessment");
      scope.putArray("readUseRefs"); scope.putArray("unresolvedScope"); scope.putArray("limitations");
      if (task.kind() == OntologyUseKind.BUSINESS_BINDING) {
        ObjectNode bindings = raw.putObject("bindingResults");
        actual.packet().input().path("availableBindings").fields().forEachRemaining(entry -> {
          ObjectNode binding = bindings.putObject(entry.getKey()); binding.set("bindingRef", entry.getValue().path("relationRef").deepCopy());
          fillOntology(binding.putObject("ontology"), task.taskRef(), "/bindingResults/" + escape(entry.getKey()) + "/ontology", false);
        });
      } else fillOntology(raw.putObject("ontology"), task.taskRef(), "/ontology", task.kind() == OntologyUseKind.REFERENCE);
      ImmutableBytes bytes = JSON.encodeCanonical(raw); observer.accept(StructuredModelRawCapture.fromActual(bytes));
      return new StructuredModelResponse(bytes, new ModelRuntimeIdentityV1("codex_subscription", "p09-fixture-model", "xhigh", "read-only"));
    }
  }

  private static void fillOntology(ObjectNode ontology, String task, String base, boolean relation) {
    CATEGORIES.forEach(ontology::putArray);
    record(ontology.withArray("entities"), "model's unreviewed entity");
    ObjectNode statement = record(ontology.withArray(relation ? "relations" : "measures"), "unreviewed model statement");
    var entity = new OntologyRecordRef(task, "entities", base + "/entities/0").toJson();
    if (relation) { statement.set("fromEntityRef", entity); statement.putNull("toEntityRef"); }
    ObjectNode detail = statement.withArray("details").addObject().put("name", "expression").put("value", "opaque(a,a,a)/bananas");
    detail.putArray("relatedRefs").add(entity).add(entity.deepCopy()).add(entity.deepCopy());
  }
  private static ObjectNode record(ArrayNode values, String name) {
    ObjectNode value = values.addObject().put("businessName", name).put("meaning", "");
    value.putArray("relatedRefs"); value.putArray("conditions"); value.putArray("evidence"); value.putArray("limitations"); value.putArray("details");
    return value;
  }
  private OntologyScopedReferencePersistenceTest.ScopedCase prepareLocalStage(Path journal,
      CanonicalModuleArtifactStore modules, CanonicalAnalysisStepArtifactStore steps, ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies) throws Exception {
    var fixture = new OntologyReadingDrivenPublicationTest(); fixture.temporary = temporary;
    var method = OntologyReadingDrivenPublicationTest.class.getDeclaredMethod("prepareLocalStage", Path.class,
        CanonicalModuleArtifactStore.class, CanonicalAnalysisStepArtifactStore.class, ArtifactControls.class,
        CanonicalArtifactPolicyRegistry.class);
    method.setAccessible(true);
    return (OntologyScopedReferencePersistenceTest.ScopedCase) method.invoke(fixture, journal, modules, steps, controls, policies);
  }
  private static OntologyUsePrerequisites prerequisites(UseTaskManifest manifest, String ref,
      Map<String, OntologyUsePrerequisites.Snapshot> snapshots) {
    return OntologyUsePrerequisites.of(manifest.task(ref).dependencyTaskRefs().stream()
        .map(key -> java.util.Objects.requireNonNull(snapshots.get(key), "missing actual prerequisite " + key)).toList());
  }
  private static OntologyRunInputs.PrerequisiteRun prior(ModulePublicationReference checkpoint, UseTaskManifest manifest, List<String> refs) {
    return new OntologyRunInputs.PrerequisiteRun(((AnalysisStepModuleAddress) checkpoint.address()).runId(), checkpoint,
        manifest.sourceKey(), manifest.canonicalSha256(), hash(strings(refs)));
  }
  private static CanonicalArtifactPolicyRegistry policies() throws Exception {
    var method = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologySharedManifestPublicationTest").getDeclaredMethod("allPolicies", boolean.class);
    method.setAccessible(true); return (CanonicalArtifactPolicyRegistry) method.invoke(null, true);
  }
  private static String escape(String value) { return value.replace("~", "~0").replace("/", "~1"); }
  private static ArrayNode strings(List<String> values) { ArrayNode result = J.arrayNode(); values.forEach(result::add); return result; }
  private static String digest(List<OntologyUsePublishedOutcome> values) { ArrayNode array = J.arrayNode(); values.forEach(value -> array.add(value.toJson())); return hash(array); }
  private static String hash(JsonNode value) { return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray()); }
  private static AnalysisRunId run(String value) { return AnalysisRunId.parse("analysis-run:" + OntologyPublicationSupport.sha256Hex(value.getBytes(StandardCharsets.UTF_8))); }
  private static String encode(ObjectNode value) { return Base64.getEncoder().encodeToString(JSON.encodeCanonical(value).copyToByteArray()); }
  private static ObjectNode decode(String value) { return (ObjectNode) JSON.parseCanonical(ImmutableBytes.copyOf(Base64.getDecoder().decode(value))); }
}
