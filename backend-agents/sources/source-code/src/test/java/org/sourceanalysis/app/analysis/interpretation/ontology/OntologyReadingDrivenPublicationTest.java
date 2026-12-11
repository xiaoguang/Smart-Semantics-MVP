package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogConsolidator;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff;
import org.sourceanalysis.app.analysis.knowledge.OntologySelectedCanonicalOutcomeReader;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Real publication and independent reopening, with scripted statements and no live model. */
class OntologyReadingDrivenPublicationTest {
  private static final JsonNodeFactory J = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String POLICY = "ontology-reading-driven-basic-validation";
  private static final String PROJECTION = OntologyRequestFactory.SCOPED_PROJECTION_V1;
  private static final List<String> CATEGORIES = List.of("entities", "identities", "properties",
      "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics");
  @TempDir Path temporary;

  @Test
  void formalReferencePublicationPreservesOrdinaryRecordsAcrossStoreAndFreshJvm() throws Exception {
    runReferencePublication(false, false);
  }

  @Test
  void selectedOrdinaryReferenceRecordsReachTheSecondReadingDirectory() throws Exception {
    runReferencePublication(true, false);
  }

  @Test
  void legacyConsolidationRejectsOrdinaryRecordsBeforeSemanticAdmission() throws Exception {
    runReferencePublication(false, true);
  }

  private void runReferencePublication(boolean verifyHandoff, boolean verifyLegacyGuard) throws Exception {
    var policies = policies();
    var controls = OntologyP09StorageFixture.controls(policies);
    Path storeRoot = Files.createDirectories(temporary.resolve("store"));
    Path journal = Files.createDirectories(temporary.resolve("journal"));
    ModulePublicationReference checkpoint;
    SelectedSourceBasis sourceBasis;
    String responseDigest;
    ObjectNode projectionWitness;
    try (var handle = RunStoreBootstrap.openForTest(storeRoot)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      var scoped = prepareLocalStage(journal, modules, steps, controls, policies);
      sourceBasis = scoped.step05().sourceBasis();
      UseTaskManifest manifest = scoped.manifest().asSharedMaterials();
      var profile = OntologyUseTaskPlannerTest.profile();
      var priorRuns = List.of(OntologyScopedReferencePersistenceTest.prerequisiteRun(scoped));
      String scopeHash = hash(scoped.selection().receipt());
      ArrayNode finalRefs = J.arrayNode();
      scoped.finalTaskRefs().forEach(finalRefs::add);
      String finalHash = hash(finalRefs);
      var factory = new OntologyRequestFactory(PROJECTION, POLICY);
      Map<String, PreparedOntologyUseRequest> prepared = new LinkedHashMap<>();
      Map<String, OntologyUsePrerequisites> prerequisites = new LinkedHashMap<>();
      for (String ref : scoped.referenceTaskRefs()) {
        var previous = OntologyScopedReferencePersistenceTest.prerequisitesFor(scoped, ref);
        prerequisites.put(ref, previous);
        prepared.put(ref, factory.prepareScopedRelationUse(manifest, ref,
            scoped.scenario().fixture().corpus(), scoped.scenario().fixture().materials(), previous,
            profile, OntologyUsePersistenceP09Test.actualIdentity(), scopeHash, finalHash,
            OntologyUseKind.REFERENCE, OntologyUseWireContract.readingDrivenSchemaId(OntologyUseKind.REFERENCE),
            priorRuns));
      }
      assertThat(prepared).isNotEmpty();
      projectionWitness = J.objectNode().put("sourceBasisSha256",
          hash(OntologyRuntimeCodec.encodeSelectedSourceBasis(sourceBasis)))
          .put("manifestSha256", manifest.canonicalSha256()).put("scopeReceiptSha256", scopeHash);
      ArrayNode stageRefs = projectionWitness.putArray("stageTaskRefs"); prepared.keySet().stream().sorted().forEach(stageRefs::add);
      projectionWitness.set("finalTaskRefs", finalRefs.deepCopy());
      projectionWitness.set("localCheckpoint", OntologyPublicationSupport.metadataNode(scoped.localCheckpoint()));
      ArrayNode localRefs = projectionWitness.putArray("localTaskRefs"); scoped.localTaskRefs().forEach(localRefs::add);
      ObjectNode maps = projectionWitness.putObject("sourceMaps");
      ObjectNode schemas = projectionWitness.putObject("schemas");
      scoped.localPrepared().forEach((ref, request) -> {
        maps.put(ref, hash(request.packet().sourceMap()));
        schemas.put(ref, request.schema().path("$id").asText());
      });
      prepared.forEach((ref, request) -> maps.put(ref, hash(request.packet().sourceMap())));
      prepared.forEach((ref, request) -> schemas.put(ref, request.schema().path("$id").asText()));
      var projectionVerifier = projectionVerifier(projectionWitness);
      var results = new OntologyTaskExecutor(OntologyUsePersistenceP09Test.config(
          Files.createDirectories(journal.resolve("ordinary")), new OrdinaryProvider(prepared),
          run("ordinary-reference-execution"), profile))
          .executeUses(new ArrayList<>(prepared.values()), "ontologyEntryPair");
      assertThat(results.outcomes()).allSatisfy(outcome -> {
        assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED);
        assertThat(outcome.response().orElseThrow().toJson().at("/ontology/entities/0/businessName").asText())
            .isEqualTo("unreviewed model entity");
      });
      var publication = new OntologyCatalogPublisher(modules, steps, modules, controls,
          PROJECTION, projectionVerifier, POLICY)
          .withSemanticUsePublication(true).publishScopedCatalog(run("ordinary-reference-publication"),
              controls, scoped.step05().stepReference(), sourceBasis, manifest,
              scoped.scenario().fixture().corpus(), scoped.scenario().fixture().materials(), results,
              scoped.selection(), List.of(), scoped.finalTaskRefs(), OntologyUseKind.REFERENCE,
              profile, prepared, prerequisites, priorRuns);
      checkpoint = publication.checkpoint();
      projectionWitness.set("referenceCheckpoint", OntologyPublicationSupport.metadataNode(checkpoint));
      assertThat(modules.reopen(checkpoint).payloads()).extracting(p -> p.descriptor().fileName())
          .containsExactlyInAnyOrder(OntologyCatalogPublisher.CATALOG_FILE,
              OntologyCatalogPublisher.PAIR_RESULTS_FILE, OntologyCatalogPublisher.COVERAGE_FILE,
              OntologyCatalogPublisher.SOURCE_MAP_FILE, OntologyCatalogPublisher.ADMISSION_FILE);
      var reopened = new OntologyCheckpointReader(modules, steps, null, projectionVerifier(projectionWitness))
          .reopenScopedCatalog(checkpoint, sourceBasis);
      assertThat(reopened.publishedOutcomes()).hasSize(results.outcomes().size());
      for (var outcome : reopened.publishedOutcomes()) {
        assertThat(outcome.response().orElseThrow().canonicalJson())
            .isEqualTo(results.outcomes().stream().filter(value -> value.taskRef().equals(outcome.taskRef()))
                .findFirst().orElseThrow().response().orElseThrow().canonicalJson());
        assertThat(outcome.validation().path("derivedOntology").path("metrics")).isEmpty();
      }
      assertThat(publication.catalog().path("candidateRecords")).hasSize(2 * prepared.size());
      assertThat(publication.catalog().path("programMetrics")).isEmpty();
      responseDigest = digest(reopened.publishedOutcomes());
      if (verifyLegacyGuard) {
        var first = new OntologyCheckpointReader(modules, steps, null, projectionVerifier(projectionWitness))
            .reopenUses(scoped.localCheckpoint(), sourceBasis);
        assertThatThrownBy(() -> new OntologyCatalogConsolidator().consolidateUses(first, manifest,
            reopened.publishedOutcomes(), J.objectNode(), J.objectNode()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("ONTOLOGY_READING_DRIVEN_REQUIRES_NATIVE_CATALOG");
        return;
      }
      if (verifyHandoff) {
        var selected = OntologySelectedCanonicalOutcomeReader.open(modules, checkpoint,
            prepared.keySet(), manifest.sourceKey(), scopeHash);
        for (var outcome : selected.outcomes().values())
          assertThat(outcome.response().orElseThrow().schemaVersion())
              .isEqualTo(OntologyUseWireContract.readingDrivenSchemaId(OntologyUseKind.REFERENCE));
        ObjectNode directory = OntologyNativeReadingHandoff.selectRecords(selected);
        assertThat(directory.path("records")).hasSize(2 * prepared.size());
        assertThat(directory.path("records").findValuesAsText("category"))
            .contains("entities", "relations");
        for (JsonNode record : directory.path("records")) {
          var original = selected.outcomes().get(record.path("nativeRef").path("taskRef").asText());
          assertThat(record.path("nativeValue"))
              .isEqualTo(original.response().orElseThrow().toJson().at(record.path("nativeRef").path("path").asText()));
        }
        return;
      }
    }
    Process child = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        "-Xmx256m", "-cp", System.getProperty("surefire.test.class.path"), FreshReader.class.getName(),
        storeRoot.toString(), encode(OntologyPublicationSupport.metadataNode(checkpoint)),
        encode(OntologyRuntimeCodec.encodeSelectedSourceBasis(sourceBasis)), responseDigest,
        encode(projectionWitness))
        .redirectErrorStream(true).start();
    boolean ended = child.waitFor(45, TimeUnit.SECONDS);
    if (!ended) { child.destroyForcibly(); child.waitFor(5, TimeUnit.SECONDS); }
    String output = new String(child.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    assertThat(ended).as(output).isTrue();
    assertThat(child.exitValue()).as(output).isZero();
    assertThat(output).contains("ORDINARY_REOPEN_OK");
  }

  public static final class FreshReader {
    public static void main(String[] args) throws Exception {
      var policies = policies();
      var checkpoint = OntologyPublicationSupport.metadataModuleReference(decode(args[1]));
      var basis = OntologyRuntimeCodec.decodeSelectedSourceBasis(decode(args[2]));
      var verifier = projectionVerifier(decode(args[4]));
      try (var handle = RunStoreBootstrap.open(Path.of(args[0]))) {
        var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
        var steps = OntologyP09StorageFixture.stepStore(handle, policies);
        var reopened = new OntologyCheckpointReader(modules, steps, null, verifier).reopenScopedCatalog(checkpoint, basis);
        if (!args[3].equals(digest(reopened.publishedOutcomes())))
          throw new AssertionError("ordinary outcomes changed in the new JVM");
        System.out.println("ORDINARY_REOPEN_OK");
      }
    }
  }

  private static OntologyCheckpointReader.ScopedProjectionVerifier projectionVerifier(ObjectNode actualWitness) {
    ObjectNode witness = actualWitness.deepCopy();
    return (checkpoint, basis, manifest, selection, outcomes) -> {
      ObjectNode owner = OntologyPublicationSupport.metadataNode(checkpoint);
      boolean local = owner.equals(witness.path("localCheckpoint"));
      if (!local) assertThat(owner).isEqualTo(witness.path("referenceCheckpoint"));
      assertThat(hash(OntologyRuntimeCodec.encodeSelectedSourceBasis(basis)))
          .isEqualTo(witness.path("sourceBasisSha256").asText());
      assertThat(manifest.canonicalSha256()).isEqualTo(witness.path("manifestSha256").asText());
      assertThat(selection.scopeReceiptSha256()).isEqualTo(witness.path("scopeReceiptSha256").asText());
      ArrayNode stage = J.arrayNode(); selection.stageTaskRefs().forEach(stage::add);
      ArrayNode scope = J.arrayNode(); selection.finalTaskRefs().forEach(scope::add);
      assertThat(stage).isEqualTo(witness.path(local ? "localTaskRefs" : "stageTaskRefs"));
      assertThat(scope).isEqualTo(witness.path("finalTaskRefs"));
      assertThat(outcomes).hasSize(witness.path(local ? "localTaskRefs" : "stageTaskRefs").size());
      for (var outcome : outcomes) {
        assertThat(outcome.response().orElseThrow().schemaVersion())
            .isEqualTo(witness.path("schemas").path(outcome.taskRef()).asText());
        assertThat(hash(outcome.sourceMap())).isEqualTo(witness.path("sourceMaps").path(outcome.taskRef()).asText());
      }
    };
  }

  private static final class OrdinaryProvider implements StructuredModelProvider {
    private final Map<String, PreparedOntologyUseRequest> prepared;
    OrdinaryProvider(Map<String, PreparedOntologyUseRequest> prepared) { this.prepared = Map.copyOf(prepared); }
    @Override public StructuredModelResponse generate(StructuredModelRequest request) {
      return generate(request, ignored -> {});
    }
    @Override public StructuredModelResponse generate(StructuredModelRequest request,
        Consumer<StructuredModelRawCapture> observer) {
      var actual = prepared.get(request.taskId());
      if (actual == null || !actual.request().equals(request)) throw new AssertionError("unprepared ordinary request");
      String task = actual.packet().task().taskRef();
      ObjectNode raw = J.objectNode().put("taskRef", task).put("kind", "REFERENCE")
          .put("kindVariant", actual.packet().input().path("task").path("kindVariant").asText());
      raw.putArray("unknowns");
      ObjectNode scope = raw.putObject("scopeAssessment");
      scope.putArray("readUseRefs"); scope.putArray("unresolvedScope"); scope.putArray("limitations");
      ObjectNode ontology = raw.putObject("ontology");
      CATEGORIES.forEach(ontology::putArray);
      record(ontology.withArray("entities"), "unreviewed model entity");
      ObjectNode relation = record(ontology.withArray("relations"), "unreviewed model relation");
      relation.set("fromEntityRef", new OntologyRecordRef(task, "entities", "/ontology/entities/0").toJson());
      relation.putNull("toEntityRef");
      relation.withArray("details").addObject().put("name", "expression").put("value", "odd(a,a,a)/bananas")
          .putArray("relatedRefs");
      ImmutableBytes bytes = JSON.encodeCanonical(raw);
      observer.accept(StructuredModelRawCapture.fromActual(bytes));
      return new StructuredModelResponse(bytes,
          new ModelRuntimeIdentityV1("codex_subscription", "p09-fixture-model", "xhigh", "read-only"));
    }
  }

  private static ObjectNode record(ArrayNode records, String name) {
    ObjectNode value = records.addObject().put("businessName", name).put("meaning", "");
    value.putArray("relatedRefs"); value.putArray("conditions"); value.putArray("evidence");
    value.putArray("limitations"); value.putArray("details");
    return value;
  }

  private static CanonicalArtifactPolicyRegistry policies() throws Exception {
    var method = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologySharedManifestPublicationTest")
        .getDeclaredMethod("allPolicies", boolean.class);
    method.setAccessible(true);
    return (CanonicalArtifactPolicyRegistry) method.invoke(null, true);
  }

  private OntologyScopedReferencePersistenceTest.ScopedCase prepareLocalStage(
      Path journal, org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore steps,
      org.sourceanalysis.app.artifact.ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies) throws Exception {
    var step05 = OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);
    var scenario = OntologyUsePersistenceP09Test.actualScenario(journal,
        OntologyEvidenceCorpus.sourceKeyFor(step05.sourceBasis()), null, false,
        OntologyUseTestFixture.p03());
    var manifest = scenario.manifest();
    var selection = OntologyTaskPlanner.selectFrontendUses(scenario.fixture().materials(), manifest,
        scenario.fixture().corpus().entries().keySet());
    // Retain the legacy fixture's actual UNRECORDED notice in its saved receipt.
    assertThat(selection.hasBlockingGaps()).isFalse();
    List<String> finalRefs = List.copyOf(selection.taskRefs());
    List<String> locals = finalRefs.stream().filter(ref -> manifest.task(ref).kind() == OntologyUseKind.LOCAL).toList();
    List<String> references = finalRefs.stream().filter(ref -> manifest.task(ref).kind() == OntologyUseKind.REFERENCE).toList();
    assertThat(references).isNotEmpty();
    ArrayNode finalArray = J.arrayNode(); finalRefs.forEach(finalArray::add);
    var profile = OntologyUseTaskPlannerTest.profile();
    var factory = new OntologyRequestFactory();
    Map<String, PreparedOntologyUseRequest> prepared = new LinkedHashMap<>();
    for (String ref : locals)
      prepared.put(ref, factory.prepareScopedLocalUse(manifest, ref, scenario.fixture().corpus(),
          scenario.fixture().materials(), profile, OntologyUsePersistenceP09Test.actualIdentity(),
          hash(selection.receipt()), hash(finalArray), null, "urn:sourceanalysis:ontology-local-response-v1"));
    var results = new OntologyTaskExecutor(OntologyUsePersistenceP09Test.config(
        Files.createDirectories(journal.resolve("local-scoped")),
        new OntologyScopedReferencePersistenceTest.LocalProvider(prepared), run("ordinary-legacy-prior"), profile))
        .executeUses(new ArrayList<>(prepared.values()), "ontologySingleEntry");
    assertThat(results.outcomes()).allSatisfy(outcome ->
        assertThat(outcome.status()).isEqualTo(OntologyUseJobOutcome.Status.SUCCEEDED));
    var checkpoint = new OntologyCheckpointPublisher(modules).publishScopedLocal(
        run("ordinary-legacy-local-publication"), controls, step05.stepReference(), step05.sourceBasis(),
        manifest, scenario.fixture().materials(), results, selection, List.of(), finalRefs, null, profile, prepared);
    Map<String, OntologyUsePrerequisites.Snapshot> snapshots = new LinkedHashMap<>();
    results.outcomes().forEach(outcome -> snapshots.put(outcome.taskRef(), outcome.snapshot().orElseThrow()));
    return new OntologyScopedReferencePersistenceTest.ScopedCase(step05, scenario, manifest, selection,
        finalRefs, locals, references, results, prepared, checkpoint, snapshots);
  }

  private static String digest(List<OntologyUsePublishedOutcome> outcomes) {
    ArrayNode values = J.arrayNode(); outcomes.forEach(value -> values.add(value.toJson()));
    return hash(values);
  }
  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray());
  }
  private static AnalysisRunId run(String value) {
    return AnalysisRunId.parse("analysis-run:" + OntologyPublicationSupport.sha256Hex(value.getBytes(StandardCharsets.UTF_8)));
  }
  private static String encode(ObjectNode value) {
    return Base64.getEncoder().encodeToString(JSON.encodeCanonical(value).copyToByteArray());
  }
  private static ObjectNode decode(String value) {
    return (ObjectNode) JSON.parseCanonical(ImmutableBytes.copyOf(Base64.getDecoder().decode(value)));
  }
}
