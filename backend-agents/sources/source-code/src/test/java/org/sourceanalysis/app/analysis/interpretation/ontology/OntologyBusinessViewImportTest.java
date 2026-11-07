package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader;
import org.sourceanalysis.app.analysis.inventory.SavedSourcePreparation;
import org.sourceanalysis.app.analysis.inventory.SourcePreparationReader;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceFileActivationRangeR0Fixture;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyBusinessRefiner;
import org.sourceanalysis.app.analysis.knowledge.OntologyBusinessViewImport;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogRenderer;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublication;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput;
import org.sourceanalysis.app.analysis.knowledge.OntologyRefinementInput.PreparedRead;
import org.sourceanalysis.app.analysis.knowledge.OntologySemanticHandoffTest;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedSecondLayerPublicationIntegrationTest;
import org.sourceanalysis.app.adapter.cli.SourceAnalysisCli;
import org.sourceanalysis.app.adapter.cli.SourcePreparationPolicyFixture;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ArtifactStoreLimits;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicy;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.FileSystemCanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.FileSystemCanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceipt;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.PublicContentExposure;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.capture.preparation.PreparedSourceArchive;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.ArtifactView;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.SelectedSourceBasisProjector;
import org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Physical import boundary tests with a tiny saved source chain and scoped v4 parent. */
class OntologyBusinessViewImportTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String IMPORTER =
      "org.sourceanalysis.app.analysis.knowledge.OntologyBusinessViewImport";
  private static final String HANDLE = IMPORTER + "$VerifiedBusinessView";
  private static final String SOURCE_TEXT =
      "package fixture.service;\n"
          + "final class ServiceDocument {\n"
          + "  String identifier() { return \"record-1\"; }\n"
          + "}\n";
  private static final String SOURCE_PATH = "src/main/java/fixture/service/ServiceDocument.java";

  @TempDir Path temporaryDirectory;

  @Test
  void rejectsStandaloneHashOnlyResponseAndTamperedRawPointerAndSourceMap() throws Exception {
    Method open = importOpenMethod();
    try (PhysicalFixture fixture = physicalFixture()) {
      RecipeFiles files = writeRecipe(fixture);
      PrivateModelJobResultStore emptyStore = emptyJobStore(fixture, "standalone");

      assertThatThrownBy(
              () ->
                  callOpen(
                      open,
                      fixture,
                      files.recipePath(),
                      sha256(Files.readAllBytes(files.recipePath())),
                      emptyStore))
          .as("a response and self-authored hashes do not prove a persisted scripted job")
          .isInstanceOf(IllegalArgumentException.class);

      ObjectNode wrongPointer = files.recipe().deepCopy();
      ((ObjectNode) wrongPointer.path("recordEvidence").get(0))
          .put("recordPointer", "/objects/9/properties/0");
      writeCanonical(files.recipePath(), wrongPointer);
      assertThatThrownBy(
              () ->
                  callOpen(
                      open,
                      fixture,
                      files.recipePath(),
                      sha256(Files.readAllBytes(files.recipePath())),
                      emptyStore))
          .isInstanceOf(IllegalArgumentException.class);

      ObjectNode alteredMap = files.sourceMap().deepCopy();
      alteredMap.with("sources").with("s1").put("textSha256", "0".repeat(64));
      Path alteredMapPath = files.workspace().resolve("altered-source-map.json");
      writeCanonical(alteredMapPath, alteredMap);
      ObjectNode wrongSource = files.recipe().deepCopy();
      ObjectNode sourceRef =
          (ObjectNode) wrongSource.path("recordEvidence").get(0).path("sourceMap");
      sourceRef.put("path", relativeToModule(alteredMapPath));
      sourceRef.put("sha256", sha256(Files.readAllBytes(alteredMapPath)));
      writeCanonical(files.recipePath(), wrongSource);
      assertThatThrownBy(
              () ->
                  callOpen(
                      open,
                      fixture,
                      files.recipePath(),
                      sha256(Files.readAllBytes(files.recipePath())),
                      emptyStore))
          .isInstanceOf(IllegalArgumentException.class);

      assertThatThrownBy(
              () -> callOpen(open, fixture, files.recipePath(), "0".repeat(64), emptyStore))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void opensFiniteSourceReviewFromExactFormulaPreimageWithoutModelJobOrFakeWitness()
      throws Exception {
    Method open = importOpenMethod();
    try (PhysicalFixture fixture = physicalFixture()) {
      SourceReviewFiles files = writeFiniteSourceReviewRecipe(fixture);
      PrivateModelJobResultStore emptyStore = emptyJobStore(fixture, "finite-review");
      Object verified =
          callOpen(
              open,
              fixture,
              files.recipePath(),
              sha256(Files.readAllBytes(files.recipePath())),
              emptyStore);

      assertThat(verified).isNotNull();
      assertThat(verified.getClass().getName()).isEqualTo(HANDLE);
      assertThat(files.recipe().path("recordEvidence").get(0).path("witnesses")).isEmpty();
      assertThat(files.recipe().path("recordEvidence").get(0).has("modelJobResult")).isFalse();
      assertThat(files.plan().at("/operations/0/evidence/0/kind").asText())
          .isEqualTo("ORIGINAL_RECORD_FIELD");
      assertThat(files.plan().at("/operations/0/evidence/0/record/pointer").asText())
          .endsWith("/formula");
      assertThat(physicalFileReads(verified)).isEqualTo(6);

      ObjectNode derived = deriveView(verified);
      JsonNode originalMetrics = files.originalAnswer().at("/data/normalizedRecords/metrics");
      JsonNode effectiveMetrics = derived.at("/effectiveCatalog/data/normalizedRecords/metrics");
      assertThat(derived.path("schemaVersion").asText()).isEqualTo("ontology-derived-view-v1");
      assertThat(effectiveMetrics.size()).isEqualTo(2);
      for (int index = 0; index < originalMetrics.size(); index++) {
        JsonNode original = originalMetrics.get(index);
        JsonNode effective = effectiveMetrics.get(index);
        assertThat(effective.path("meaning").isNull()).isTrue();
        assertThat(effective.path("formula")).isEqualTo(original.path("formula"));
        for (String state :
            List.of("candidateState", "adoptionState", "formalState", "sourceReviewState")) {
          assertThat(effective.path(state)).isEqualTo(original.path(state));
        }
        assertThat(original.path("meaning").asText())
            .isEqualTo(files.review().at("/quarantines/" + index + "/before").asText());
        assertThat(original.path("formula"))
            .isEqualTo(files.review().at("/quarantines/" + index + "/formula"));
      }
      assertThat(derived.path("memberEvidence").size()).isEqualTo(2);
      assertThat(derived.path("dispositions")).hasSize(2);
      assertThat(derived.path("dispositions").findValuesAsText("status"))
          .containsExactly("APPLIED", "APPLIED");
      assertThat(derived.path("dispositions").get(0).path("originalClaim").asText())
          .isEqualTo(originalMetrics.get(0).path("meaning").asText());
      assertThat(derived.path("dispositions").get(0).path("authority").asText())
          .isEqualTo("FINITE_SOURCE_REVIEW");

      ObjectNode wrongEvidence = files.plan().deepCopy();
      ((ObjectNode) wrongEvidence.at("/operations/0/evidence/0/record"))
          .put("pointer", "/data/normalizedRecords/metrics/0/meaning");
      writeCanonical(files.planPath(), wrongEvidence);
      ObjectNode changedPlanRef = files.recipe().deepCopy();
      changedPlanRef.set("reviewedViewPlan", fileRef(files.planPath()));
      writeCanonical(files.recipePath(), changedPlanRef);
      assertThatThrownBy(
              () ->
                  callOpen(
                      open,
                      fixture,
                      files.recipePath(),
                      sha256(Files.readAllBytes(files.recipePath())),
                      emptyStore))
          .as("the reviewed formula evidence must point to the actual formula preimage")
          .isInstanceOf(IllegalArgumentException.class);

      Files.writeString(files.reviewPath(), "{}", StandardCharsets.UTF_8);
      assertThatThrownBy(
              () ->
                  callOpen(
                      open,
                      fixture,
                      files.recipePath(),
                      sha256(Files.readAllBytes(files.recipePath())),
                      emptyStore))
          .as("a fresh open must reread and recheck the saved review bytes")
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void opensTinyRetainedReviewProfileAgainstMatchingScopedParentAndRejectsWrongReviewPointer()
      throws Exception {
    Method open = importOpenMethod();
    try (PhysicalFixture fixture = physicalFixture()) {
      SourceReviewFiles files = writeTinyRetainedReviewRecipe(fixture);
      PrivateModelJobResultStore emptyStore = emptyJobStore(fixture, "tiny-retained-review");
      Object verified =
          callOpen(
              open,
              fixture,
              files.recipePath(),
              sha256(Files.readAllBytes(files.recipePath())),
              emptyStore);

      assertThat(verified).isNotNull();
      ObjectNode derived = deriveView(verified);
      JsonNode originalMetrics = files.originalAnswer().at("/data/normalizedRecords/metrics");
      JsonNode effectiveMetrics = derived.at("/presentationData/normalizedRecords/metrics");
      assertThat(effectiveMetrics).hasSize(2);
      for (int index = 0; index < originalMetrics.size(); index++) {
        assertThat(effectiveMetrics.get(index).path("meaning").isNull()).isTrue();
        assertThat(effectiveMetrics.get(index).path("formula"))
            .isEqualTo(originalMetrics.get(index).path("formula"));
        for (String state :
            List.of("candidateState", "adoptionState", "formalState", "sourceReviewState")) {
          assertThat(effectiveMetrics.get(index).path(state))
              .isEqualTo(originalMetrics.get(index).path(state));
        }
      }
      assertThat(derived.path("dispositions").findValuesAsText("status"))
          .containsExactly("APPLIED", "APPLIED");

      ObjectNode wrongReviewPointer = files.recipe().deepCopy();
      ((ObjectNode) wrongReviewPointer.path("retainedEvidence").path("meaningDispositions").get(0))
          .put("pointer", "/quarantines/1");
      writeCanonical(files.recipePath(), wrongReviewPointer);
      assertThatThrownBy(
              () ->
                  callOpen(
                      open,
                      fixture,
                      files.recipePath(),
                      sha256(Files.readAllBytes(files.recipePath())),
                      emptyStore))
          .as("a retained decision ref must match its own operation and exact preimage")
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void exposesDetachedReplayBusinessViewForVerifiedFiniteAndRetainedImports() throws Exception {
    Method open = importOpenMethod();
    try (PhysicalFixture fixture = physicalFixture()) {
      List<SourceReviewFiles> imports =
          List.of(
              writeFiniteSourceReviewRecipe(fixture),
              writeTinyRetainedReviewRecipe(fixture));
      for (int index = 0; index < imports.size(); index++) {
        SourceReviewFiles files = imports.get(index);
        Object verified =
            callOpen(
                open,
                fixture,
                files.recipePath(),
                sha256(Files.readAllBytes(files.recipePath())),
                emptyJobStore(fixture, "replay-business-view-" + index));
        assertThat(verified.getClass())
            .isEqualTo(OntologyBusinessViewImport.VerifiedBusinessView.class);

        Method replay = verified.getClass().getMethod("replayBusinessView");
        assertThat(replay.getReturnType()).isEqualTo(ObjectNode.class);
        Method reviewedPlan = verified.getClass().getMethod("reviewedViewPlan");
        assertThat(reviewedPlan.getReturnType()).isEqualTo(ObjectNode.class);
        ObjectNode expectedPlan = files.plan();
        ObjectNode returnedPlan = (ObjectNode) reviewedPlan.invoke(verified);
        assertCanonicalJsonEqual(expectedPlan, returnedPlan);
        returnedPlan.put("testOnlyDetachedMutation", true);
        assertCanonicalJsonEqual(expectedPlan, (JsonNode) reviewedPlan.invoke(verified));

        ObjectNode expected = deriveView(verified);
        ObjectNode replayed = (ObjectNode) replay.invoke(verified);
        assertThat(replayed).isEqualTo(expected);

        replayed.put("testOnlyDetachedMutation", true);
        assertThat(replay.invoke(verified)).isEqualTo(expected);
      }
    }
  }

  @Test
  void rewritesTypedCurrentDirectionReferencesWithSameDependencyMap() throws Exception {
    ObjectNode record = JSON.createObjectNode();
    record.put("kind", "relations");
    record.put("key", "neutral-relation");
    record.put("from", "neutral-from");
    record.put("to", "neutral-to");
    ObjectNode referenceDirection = record.putObject("referenceDirection");
    referenceDirection.put("fromRef", "neutral-from");
    referenceDirection.put("toRef", "neutral-to");
    referenceDirection.put("label", "reference order");
    referenceDirection.putArray("orderedEnds").add("from").add("to");
    ObjectNode businessDirection = record.putObject("businessDirection");
    businessDirection.put("fromRef", "neutral-to");
    businessDirection.put("toRef", "neutral-from");
    businessDirection.put("label", "business inverse");
    businessDirection.putArray("orderedEnds").add("to").add("from");

    Map<String, String> dependencies =
        Map.of("neutral-from", "current:neutral-from-id", "neutral-to", "current:neutral-to-id");
    ArrayNode issues = JSON.createArrayNode();
    Method rewrite =
        OntologyBusinessViewImport.class.getDeclaredMethod(
            "rewriteCurrentReferences",
            ObjectNode.class,
            Map.class,
            ObjectNode.class,
            String.class,
            ArrayNode.class);
    rewrite.setAccessible(true);
    invoke(rewrite, null, record, dependencies, JSON.createObjectNode(), "current:neutral-relation", issues);

    assertThat(record.path("from").asText()).isEqualTo("current:neutral-from-id");
    assertThat(record.path("to").asText()).isEqualTo("current:neutral-to-id");
    ObjectNode expectedReferenceDirection = JSON.createObjectNode();
    expectedReferenceDirection.put("fromRef", "current:neutral-from-id");
    expectedReferenceDirection.put("toRef", "current:neutral-to-id");
    expectedReferenceDirection.put("label", "reference order");
    expectedReferenceDirection.putArray("orderedEnds").add("from").add("to");
    assertCanonicalJsonEqual(expectedReferenceDirection, record.path("referenceDirection"));
    ObjectNode expectedBusinessDirection = JSON.createObjectNode();
    expectedBusinessDirection.put("fromRef", "current:neutral-to-id");
    expectedBusinessDirection.put("toRef", "current:neutral-from-id");
    expectedBusinessDirection.put("label", "business inverse");
    expectedBusinessDirection.putArray("orderedEnds").add("to").add("from");
    assertCanonicalJsonEqual(expectedBusinessDirection, record.path("businessDirection"));
    assertThat(issues).isEmpty();
  }

  @Test
  void publicCurrentBusinessViewV2RetainsTypedConnectionFieldsAndV6Columns() throws Exception {
    ObjectNode derived = typedConnectionProjectionFixture();
    Method projection =
        OntologyCatalogPublisher.class.getMethod(
            "publicCurrentBusinessViewV2", ObjectNode.class);
    assertThat(projection.getReturnType()).isEqualTo(ObjectNode.class);
    assertThat(Modifier.isStatic(projection.getModifiers())).isTrue();

    ObjectNode projected = (ObjectNode) invoke(projection, null, derived);

    assertTypedConnectionProjection(
        projected.at("/effectiveCatalog/relations/0"));
    assertTypedConnectionProjection(
        projected.at("/presentationData/normalizedRecords/relations/0"));
    assertTypedGraphConnections(
        projected.at("/effectiveCatalog/overviewGraph/edges/0"));
  }

  @Test
  void preloadedPublicationStoreAllowsOneV11DependencyForV13Once() throws Exception {
    ModulePublicationReference currentCheckpoint = neutralCheckpoint('a', '1', '2', '3');
    ModulePublicationReference handoffCheckpoint = neutralCheckpoint('b', '4', '5', '6');
    ModulePublicationReference unrelatedCheckpoint = neutralCheckpoint('c', '7', '8', '9');
    ReopenedModulePublication currentPublication = neutralPublication(currentCheckpoint, "v13");
    ReopenedModulePublication handoffPublication = neutralPublication(handoffCheckpoint, "v11");
    int[] dependencyReopens = {0};
    CanonicalModuleArtifactStore dependencyStore =
        new CanonicalModuleArtifactStore() {
          @Override
          public org.sourceanalysis.app.artifact.InstalledModulePublication install(
              ModuleInstallRequest request) {
            throw new AssertionError("preloaded reader must not install a publication");
          }

          @Override
          public org.sourceanalysis.app.artifact.CanonicalArtifactPolicy resolveArtifactPolicy(
              ArtifactPolicyKey key) {
            throw new AssertionError("preloaded gate test does not resolve artifact policies");
          }

          @Override
          public ReopenedModulePublication reopen(ModulePublicationReference reference) {
            dependencyReopens[0]++;
            if (!handoffCheckpoint.equals(reference)) {
              throw new AssertionError("preloaded gate delegated an unexpected reference");
            }
            return handoffPublication;
          }
        };
    OntologyArtifactReader reader = new OntologyArtifactReader(dependencyStore);
    Method preload =
        OntologyArtifactReader.class.getDeclaredMethod(
            "preloadedPublicationStore",
            ModulePublicationReference.class,
            ReopenedModulePublication.class);
    preload.setAccessible(true);
    CanonicalModuleArtifactStore preloaded =
        (CanonicalModuleArtifactStore) invoke(preload, reader, currentCheckpoint, currentPublication);

    assertThatThrownBy(() -> preloaded.reopen(handoffCheckpoint))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(dependencyReopens[0]).isZero();
    assertThat(preloaded.reopen(currentCheckpoint)).isSameAs(currentPublication);
    assertThat(preloaded.reopen(handoffCheckpoint)).isSameAs(handoffPublication);
    assertThat(handoffPublication.receipt().moduleVersion()).isEqualTo("v11");
    assertThat(dependencyReopens[0]).isEqualTo(1);

    assertThatThrownBy(() -> preloaded.reopen(handoffCheckpoint))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> preloaded.reopen(unrelatedCheckpoint))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> preloaded.reopen(currentCheckpoint))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(dependencyReopens[0]).isEqualTo(1);
  }

  private static ModulePublicationReference neutralCheckpoint(
      char runSeed, char rootSeed, char receiptSeed, char digestSeed) {
    String runDigest = String.valueOf(runSeed).repeat(64);
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            AnalysisRunId.parse("analysis-run:" + runDigest),
            AnalysisStepKey.REPOSITORY_KNOWLEDGE,
            6,
            "ontology-catalog-publisher"),
        ModuleArtifactRoot.parse("module-root:" + String.valueOf(rootSeed).repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + String.valueOf(receiptSeed).repeat(64)),
        Sha256Digest.parse(String.valueOf(digestSeed).repeat(64)));
  }

  private static ReopenedModulePublication neutralPublication(
      ModulePublicationReference reference, String moduleVersion) {
    ModuleReceipt receipt =
        new ModuleReceipt(
            "neutral-module-receipt-v1",
            reference.moduleReceiptId(),
            reference.address(),
            moduleVersion,
            List.of(),
            null,
            ModuleCompletionStatus.SUCCEEDED,
            List.of(),
            reference.moduleArtifactRoot(),
            List.of());
    return new ReopenedModulePublication(reference, receipt, List.of());
  }

  @Test
  void publicCurrentBusinessViewV2RejectsUnknownTypedGraphEndpoint() throws Exception {
    ObjectNode derived = typedConnectionProjectionFixture();
    ((ObjectNode)
            derived.at("/effectiveCatalog/overviewGraph/edges/0/fieldConnections/1"))
        .put("targetRef", "neutral-unregistered-target-id");
    Method projection =
        OntologyCatalogPublisher.class.getMethod(
            "publicCurrentBusinessViewV2", ObjectNode.class);

    assertThatThrownBy(() -> invoke(projection, null, derived))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode typedConnectionProjectionFixture() {
    ObjectNode derived = JSON.createObjectNode();
    ObjectNode catalog = derived.putObject("effectiveCatalog");
    catalog.put("schemaVersion", "neutral-effective-catalog");
    addNeutralTypedConnectionObjects(catalog.putArray("objects"));
    catalog.putArray("relations").add(neutralTypedConnectionRelation());
    catalog.putArray("records").add(neutralTypedConnectionRelation());
    ObjectNode graphEdge =
        catalog
            .putObject("overviewGraph")
            .putArray("edges")
            .addObject()
            .put("recordRef", "neutral-relation-id");
    graphEdge.putArray("fieldConnections")
        .add(neutralTypedConnection("neutral-holder-field", "neutral-target-identity-field"))
        .add(neutralTypedConnection("neutral-holder-secondary-field", "neutral-target-secondary-field"));

    ObjectNode presentation = derived.putObject("presentationData");
    presentation.put("schemaVersion", "neutral-presentation-data");
    ObjectNode normalized = presentation.putObject("normalizedRecords");
    normalized.put("schemaVersion", "neutral-v6-normalized-records");
    addNeutralTypedConnectionObjects(normalized.putArray("objects"));
    normalized.putArray("relations").add(neutralTypedConnectionRelation());
    normalized.putArray("records").add(neutralTypedConnectionRelation());
    return derived;
  }

  private static void addNeutralTypedConnectionObjects(ArrayNode objects) {
    objects
        .addObject()
        .put("id", "neutral-item-id")
        .put("key", "neutral-item-key")
        .put("name", "Neutral Item");
    objects
        .addObject()
        .put("id", "neutral-target-id")
        .put("key", "neutral-target-key")
        .put("name", "Neutral Target");
  }

  private static ObjectNode neutralTypedConnectionRelation() {
    ObjectNode relation = JSON.createObjectNode();
    relation.put("kind", "relations");
    relation.put("key", "neutral-relation-key");
    relation.put("id", "neutral-relation-id");
    relation.put("from", "neutral-relation-from");
    relation.put("to", "neutral-relation-to");
    ObjectNode referenceDirection = relation.putObject("referenceDirection");
    referenceDirection.put("fromRef", "neutral-reference-from");
    referenceDirection.put("toRef", "neutral-reference-to");
    ObjectNode businessDirection = relation.putObject("businessDirection");
    businessDirection.put("fromRef", "neutral-business-from");
    businessDirection.put("toRef", "neutral-business-to");
    relation.putArray("connections")
        .add(neutralTypedConnection("neutral-holder-field", "neutral-target-identity-field"))
        .add(neutralTypedConnection("neutral-holder-secondary-field", "neutral-target-secondary-field"));
    return relation;
  }

  private static ObjectNode neutralTypedConnection(String holderField, String targetField) {
    ObjectNode connection = JSON.createObjectNode();
    connection.put("holderField", holderField);
    connection.put("holderRef", "neutral-item-id");
    connection.put("targetIdentityField", targetField);
    connection.put("targetRef", "neutral-target-id");
    return connection;
  }

  private static void assertTypedConnectionProjection(JsonNode relation) {
    assertThat(relation.path("referenceDirection").path("fromRef").asText())
        .isEqualTo("neutral-reference-from");
    assertThat(relation.path("referenceDirection").path("toRef").asText())
        .isEqualTo("neutral-reference-to");
    assertThat(relation.path("businessDirection").path("fromRef").asText())
        .isEqualTo("neutral-business-from");
    assertThat(relation.path("businessDirection").path("toRef").asText())
        .isEqualTo("neutral-business-to");
    assertTypedConnectionColumns(relation.path("connections"));
  }

  private static void assertTypedGraphConnections(JsonNode edge) {
    assertThat(edge.path("recordRef").asText()).isEqualTo("neutral-relation-id");
    assertTypedConnectionColumns(edge.path("fieldConnections"));
  }

  private static void assertTypedConnectionColumns(JsonNode connections) {
    assertThat(connections).hasSize(2);
    JsonNode first = connections.get(0);
    assertThat(first.path("holderField").asText()).isEqualTo("neutral-holder-field");
    assertThat(first.path("holderRef").asText()).isEqualTo("neutral-item-id");
    assertThat(first.path("targetIdentityField").asText())
        .isEqualTo("neutral-target-identity-field");
    assertThat(first.path("targetRef").asText()).isEqualTo("neutral-target-id");
    assertThat(first.path("source").asText()).isEqualTo("Neutral Item.neutral-holder-field");
    assertThat(first.path("target").asText())
        .isEqualTo("Neutral Target.neutral-target-identity-field");
    JsonNode second = connections.get(1);
    assertThat(second.path("holderField").asText())
        .isEqualTo("neutral-holder-secondary-field");
    assertThat(second.path("holderRef").asText()).isEqualTo("neutral-item-id");
    assertThat(second.path("targetIdentityField").asText())
        .isEqualTo("neutral-target-secondary-field");
    assertThat(second.path("targetRef").asText()).isEqualTo("neutral-target-id");
    assertThat(second.path("source").asText())
        .isEqualTo("Neutral Item.neutral-holder-secondary-field");
    assertThat(second.path("target").asText())
        .isEqualTo("Neutral Target.neutral-target-secondary-field");
  }

  @Test
  void sealsVerifiedImportsWithCurrentProjectionAndRejectsWrongBasisOrScope() throws Exception {
    try (PhysicalFixture fixture = physicalFixture()) {
      SourceReviewFiles files = writeFiniteSourceReviewRecipe(fixture);
      OntologyBusinessViewImport.VerifiedBusinessView imported =
          (OntologyBusinessViewImport.VerifiedBusinessView)
              callOpen(
                  importOpenMethod(),
                  fixture,
                  files.recipePath(),
                  sha256(Files.readAllBytes(files.recipePath())),
                  emptyJobStore(fixture, "seal-semantic-handoff"));
      OntologyRunInputs sourceInputs = fixture.runInputs();
      try (OntologySemanticHandoffTest.SyntheticCurrentFixture current =
          OntologySemanticHandoffTest.openSyntheticCurrentFixture(
              fixture.workspace().resolve("current-publication-valid"),
              fixture.basis(),
              sourceInputs.evidenceInput().step05Reference(),
              sourceInputs.manifestFingerprint(),
              fixture.scope())) {
        Method seal =
            OntologyBusinessViewImport.class.getMethod(
                "sealSemanticHandoff",
                OntologyBusinessViewImport.VerifiedBusinessView.class,
                OntologyArtifactReader.VerifiedCurrentSemanticState.class,
                OntologyRunInputs.class);
        Class<?> carrierType = seal.getReturnType();
        assertThat(carrierType.getSimpleName()).isEqualTo("VerifiedSemanticHandoff");
        assertThat(Modifier.isFinal(carrierType.getModifiers())).isTrue();
        assertThat(carrierType.getConstructors()).isEmpty();
        assertThat(carrierType.getDeclaredConstructors()).hasSize(1);
        assertThat(Modifier.isPrivate(carrierType.getDeclaredConstructors()[0].getModifiers()))
            .isTrue();
        assertThat(carrierType.getMethod("semanticState").getReturnType()).isEqualTo(ObjectNode.class);
        assertThat(carrierType.getMethod("sourceInputs").getReturnType())
            .isEqualTo(OntologyRunInputs.class);
        assertThat(carrierType.getMethod("sourceBasis").getReturnType())
            .isEqualTo(SelectedSourceBasis.class);
        assertThat(carrierType.getMethod("originalOutput").getReturnType())
            .isEqualTo(OntologyRunOutput.class);

        Object handoff = invoke(seal, null, imported, current.state(), sourceInputs);
        assertThat(handoff.getClass()).isEqualTo(carrierType);
        assertThat(invoke(carrierType.getMethod("sourceInputs"), handoff)).isEqualTo(sourceInputs);
        assertThat(invoke(carrierType.getMethod("sourceBasis"), handoff)).isEqualTo(fixture.basis());
        assertThat(invoke(carrierType.getMethod("originalOutput"), handoff))
            .isEqualTo(current.output());

        Method semanticState = carrierType.getMethod("semanticState");
        ObjectNode state = (ObjectNode) invoke(semanticState, handoff);
        assertThat(state.path("schemaVersion").asText())
            .isEqualTo("ontology-semantic-handoff-state-v1");
        assertThat(state.path("sourceRequest"))
            .isEqualTo(
                new OntologyRuntimeCodec()
                    .requestJson(AnalysisRunRequest.ontology(sourceInputs, current.output().sourceBasis())));
        assertThat(state.path("sourceBasis"))
            .isEqualTo(OntologyPublicationSupport.metadataNode(fixture.basis()));
        assertThat(state.path("originalOutput"))
            .isEqualTo(OntologyPublicationSupport.metadataNode(current.output()));
        ObjectNode expectedProjection = current.state().semanticProjection();
        assertThat(state.path("currentProjection")).isEqualTo(expectedProjection);
        assertThat(state.path("currentProjection").path("protectedRecords")).hasSize(4);
        assertThat(state.path("currentProjection").findValuesAsText("genericPostimage"))
            .containsExactly(
                "corrected-postimage-1",
                "corrected-postimage-2",
                "corrected-postimage-3",
                "corrected-postimage-4");
        JsonNode reviewed = state.path("reviewedKnowledge");
        assertThat(reviewed.path("derivedView")).isEqualTo(imported.derivedView());
        assertThat(reviewed.path("reviewedViewPlan")).isEqualTo(files.plan());
        assertThat(reviewed.path("semanticSeed").path("schemaVersion").asText())
            .isEqualTo("ontology-reviewed-semantic-seed-v1");
        assertThat(reviewed.path("semanticSeed").path("profile").asText()).isEqualTo("FINITE");
        assertThat(reviewed.path("semanticSeed").path("inputs").isObject()).isTrue();

        state.put("testOnlyDetachedMutation", true);
        assertThat(invoke(semanticState, handoff)).isNotEqualTo(state);
        ObjectNode detachedProjection =
            (ObjectNode) ((ObjectNode) invoke(semanticState, handoff)).path("currentProjection");
        detachedProjection.put("testOnlyDetachedProjectionMutation", true);
        assertThat(((ObjectNode) invoke(semanticState, handoff)).path("currentProjection"))
            .isEqualTo(expectedProjection);

        SelectedSourceBasis wrongBasis = OntologyP09StorageFixture.wrongBasis(fixture.step05());
        OntologyRunInputs wrongBasisInputs = withBasis(sourceInputs, wrongBasis);
        assertThatThrownBy(() -> invoke(seal, null, imported, current.state(), wrongBasisInputs))
            .isInstanceOf(IllegalArgumentException.class);
      }

      OntologyRefinementInput.Scope otherScope =
          new OntologyRefinementInput.Scope(
              fixture.scope().fingerprint() + "-other", fixture.scope().taskRefs());
      try (OntologySemanticHandoffTest.SyntheticCurrentFixture wrongScope =
          OntologySemanticHandoffTest.openSyntheticCurrentFixture(
              fixture.workspace().resolve("current-publication-wrong-scope"),
              fixture.basis(),
              sourceInputs.evidenceInput().step05Reference(),
              sourceInputs.manifestFingerprint(),
              otherScope)) {
        Method seal =
            OntologyBusinessViewImport.class.getMethod(
                "sealSemanticHandoff",
                OntologyBusinessViewImport.VerifiedBusinessView.class,
                OntologyArtifactReader.VerifiedCurrentSemanticState.class,
                OntologyRunInputs.class);
        assertThatThrownBy(() -> invoke(seal, null, imported, wrongScope.state(), sourceInputs))
            .isInstanceOf(IllegalArgumentException.class);
      }
    }
  }

  @Test
  void publishesSealedSemanticHandoffAsFreshlyReopenedV11FiveFileModule() throws Exception {
    Path sharedFixtureRoot = temporaryDirectory.resolve("configured-second-layer");
    try (PhysicalFixture fixture = physicalFixture(sharedFixtureRoot)) {
      SourceReviewFiles files = writeFiniteSourceReviewRecipe(fixture);
      OntologyBusinessViewImport.VerifiedBusinessView imported =
          (OntologyBusinessViewImport.VerifiedBusinessView)
              callOpen(
                  importOpenMethod(),
                  fixture,
                  files.recipePath(),
                  sha256(Files.readAllBytes(files.recipePath())),
                  emptyJobStore(fixture, "publish-semantic-handoff"));
      OntologyRunInputs sourceInputs = fixture.runInputs();
      Path currentRoot = sharedFixtureRoot;
      Path storeRoot = currentRoot.resolve("run-store");
      try (OntologySemanticHandoffTest.SyntheticCurrentFixture current =
          OntologySemanticHandoffTest.openSyntheticCurrentFixtureInExistingStore(
              currentRoot,
              fixture.basis(),
              sourceInputs.evidenceInput().step05Reference(),
              sourceInputs.manifestFingerprint(),
              fixture.scope(),
              false)) {
        Method seal =
            OntologyBusinessViewImport.class.getMethod(
                "sealSemanticHandoff",
                OntologyBusinessViewImport.VerifiedBusinessView.class,
                OntologyArtifactReader.VerifiedCurrentSemanticState.class,
                OntologyRunInputs.class);
        Object componentHandoff = invoke(seal, null, imported, current.state(), sourceInputs);
        ObjectNode componentState =
            (ObjectNode) invoke(componentHandoff.getClass().getMethod("semanticState"), componentHandoff);
        Method reopenSemanticHandoff =
            OntologyArtifactReader.class.getMethod(
                "reopenSemanticHandoff", ModulePublicationReference.class);
        assertThat(reopenSemanticHandoff.getReturnType())
            .isEqualTo(OntologyBusinessViewImport.VerifiedSemanticHandoff.class);
        Method deriveCurrentBusinessView =
            OntologyBusinessViewImport.class.getMethod(
                "deriveCurrentBusinessView",
                OntologyBusinessViewImport.VerifiedSemanticHandoff.class);
        Class<?> currentBusinessViewType = deriveCurrentBusinessView.getReturnType();
        assertThat(deriveCurrentBusinessView.getParameterTypes())
            .containsExactly(OntologyBusinessViewImport.VerifiedSemanticHandoff.class);
        assertThat(currentBusinessViewType.getSimpleName()).isEqualTo("VerifiedCurrentBusinessView");
        assertThat(Modifier.isFinal(currentBusinessViewType.getModifiers())).isTrue();
        assertThat(currentBusinessViewType.getConstructors()).isEmpty();
        assertThat(currentBusinessViewType.getDeclaredConstructors()).hasSize(1);
        assertThat(Modifier.isPrivate(currentBusinessViewType.getDeclaredConstructors()[0].getModifiers()))
            .isTrue();
        assertThatThrownBy(() -> invoke(deriveCurrentBusinessView, null, componentHandoff))
            .isInstanceOf(RuntimeException.class);
        Method unpublishedCheckpoint = componentHandoff.getClass().getMethod("checkpoint");
        assertThatThrownBy(() -> invoke(unpublishedCheckpoint, componentHandoff))
            .isInstanceOf(RuntimeException.class);

        byte[] outputPolicyBytes = outputPolicyV31Bytes();
        CanonicalArtifactPolicyRegistry outputPolicies =
            CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(outputPolicyBytes), CANONICAL);
        Path configRoot = Files.createDirectories(fixture.workspace().resolve("normal-derive-cli"));
        Path outputPolicyFile = configRoot.resolve("output-policies-v31.json");
        Files.write(outputPolicyFile, outputPolicyBytes);
        Path evidencePolicyFile = configRoot.resolve("evidence-policies-scoped-step06-step07-v4.json");
        Files.write(
            evidencePolicyFile,
            OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4Bytes());
        Path sourcePreparationPolicySet = Path.of(
            "tools/repository-run/source-preparation-artifact-policy-set-v1.json")
            .toAbsolutePath().normalize();
        Path sourcePreparationPolicy = configRoot.resolve("source-preparation-policy-registry-v2.json");
        ImmutableBytes sourcePreparationRegistry =
            SourcePreparationPolicyFixture.canonicalRegistryBytes(
                sourcePreparationPolicySet, CANONICAL);
        Files.write(sourcePreparationPolicy, sourcePreparationRegistry.copyToByteArray());
        assertThat(
                CanonicalArtifactPolicyRegistry.load(sourcePreparationRegistry, CANONICAL)
                    .reference())
            .isEqualTo(fixture.publishedSource().policies().reference());
        String initialFreezeEntry =
            fixture.step05().corpus().entries().entrySet().stream()
                .filter(entry -> "ASSEMBLED".equals(entry.getValue().path("assemblyStatus").asText()))
                .map(Map.Entry::getKey)
                .sorted()
                .findFirst()
                .orElseThrow(() -> new AssertionError("Step05 fixture has no assembled entry"));
        String initialFreezeManifestFingerprint =
            sha256(
                OntologyTaskPlanner.plan(fixture.step05().corpus(), sourceInputs.profile())
                    .canonicalJson()
                    .copyToByteArray());
        OntologyRunInputs initialFreezeInputs =
            new OntologyRunInputs(
                sourceInputs.operation(),
                sourceInputs.evidenceInput(),
                sourceInputs.navigationPublication(),
                sourceInputs.persistencePublication(),
                sourceInputs.profile(),
                initialFreezeManifestFingerprint,
                sourceInputs.selectedTaskRefs(),
                sourceInputs.firstRoundCheckpoint(),
                sourceInputs.modelExecutionConfigurationRef(),
                sourceInputs.scopeSelection());
        OntologyConfiguredInitialFreezeFixture.Result initialFreeze =
            OntologyConfiguredInitialFreezeFixture.start(
                configRoot.resolve("initial-v38"),
                storeRoot,
                fixture.publishedSource().archiveRoot(),
                evidencePolicyFile,
                outputPolicyFile,
                sourcePreparationPolicy,
                outputPolicyFile,
                initialFreezeInputs,
                fixture.basis(),
                initialFreezeEntry);
        assertThat(initialFreeze.run().lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);
        assertThat(initialFreeze.frozenConfiguration().path("schemaVersion").asText())
            .isEqualTo("model-job-execution-config-v38");
        assertThat(initialFreeze.frozenConfiguration().at("/orchestration/budget/completeGeneratedEntryIds"))
            .contains(JSON.getNodeFactory().textNode(initialFreezeEntry));
        ArtifactControls outputControls = OntologyP09StorageFixture.controls(outputPolicies);
        CanonicalModuleArtifactStore outputModules =
            OntologyP09StorageFixture.moduleStore(current.runStoreHandle(), outputPolicies);
        CanonicalAnalysisStepArtifactStore outputSteps =
            OntologyP09StorageFixture.stepStore(current.runStoreHandle(), outputPolicies);
        assertThat(
                outputPolicies
                    .resolve(new ArtifactPolicyKey(
                        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
                        "ontology-semantic-handoff-catalog-v1"))
                    .publicContentExposure())
            .isEqualTo(PublicContentExposure.METADATA_ONLY);
        assertThat(
                outputPolicies
                    .resolve(new ArtifactPolicyKey(
                        "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
                        "ontology-semantic-handoff-log-v1"))
                    .publicContentExposure())
            .isEqualTo(PublicContentExposure.METADATA_ONLY);
        assertThat(
                outputPolicies
                    .resolve(new ArtifactPolicyKey(
                        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
                        "ontology-semantic-handoff-source-map-v1"))
                    .publicContentExposure())
            .isEqualTo(PublicContentExposure.METADATA_ONLY);
        assertThat(
                outputPolicies
                    .resolve(new ArtifactPolicyKey(
                        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
                        "ontology-semantic-handoff-coverage-v1"))
                    .publicContentExposure())
            .isEqualTo(PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
        assertThat(
                outputPolicies
                    .resolve(new ArtifactPolicyKey(
                        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
                        "ontology-semantic-handoff-admission-v1"))
                    .publicContentExposure())
            .isEqualTo(PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
        assertPolicyExposure(
            outputPolicies,
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
            "ontology-current-business-view-catalog-v1",
            PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
        assertPolicyExposure(
            outputPolicies,
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
            "ontology-current-business-view-log-v1",
            PublicContentExposure.METADATA_ONLY);
        assertPolicyExposure(
            outputPolicies,
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
            "ontology-current-business-view-source-map-v1",
            PublicContentExposure.METADATA_ONLY);
        assertPolicyExposure(
            outputPolicies,
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
            "ontology-current-business-view-coverage-v1",
            PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
        assertPolicyExposure(
            outputPolicies,
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
            "ontology-current-business-view-admission-v1",
            PublicContentExposure.PATH_FREE_COMPLETE_UTF8);

        OntologyCatalogPublisher publisher =
            new OntologyCatalogPublisher(
                outputModules, outputSteps, outputModules, outputControls);
        Method publish =
            OntologyCatalogPublisher.class.getMethod(
                "publishSemanticHandoff",
                AnalysisRunId.class,
                ArtifactControls.class,
                OntologyBusinessViewImport.VerifiedSemanticHandoff.class);
        assertThat(publish.getReturnType()).isEqualTo(OntologyPublication.class);
        assertThatThrownBy(
                () ->
                    invoke(
                        publish,
                        publisher,
                        runId("component-handoff-cannot-publish-v11"),
                        outputControls,
                        componentHandoff))
            .as("the three-argument component seal is not formal provenance")
            .isInstanceOf(IllegalArgumentException.class);

        ObjectNode testOnlyProvenance = syntheticSealProvenance(componentState, current.state());
        ObjectNode unknownProvenance = testOnlyProvenance.deepCopy();
        unknownProvenance.put("unknownField", "reject");
        ObjectNode changedProvenance = testOnlyProvenance.deepCopy();
        // Mutate one authenticated binding without changing its shape or digest format.
        ((ObjectNode) changedProvenance.path("budgetLedger"))
            .put("sourceBasisSha256", sha256("different-source-basis".getBytes(StandardCharsets.UTF_8)));
        Class<?> verifiedProvenanceType =
            Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime$VerifiedSealProvenance");
        Method formalSeal =
            OntologyBusinessViewImport.class.getMethod(
                "sealSemanticHandoff",
                OntologyBusinessViewImport.VerifiedBusinessView.class,
                OntologyArtifactReader.VerifiedCurrentSemanticState.class,
                OntologyRunInputs.class,
                verifiedProvenanceType);
        Object unknownToken = testOnlySealProvenance(unknownProvenance);
        Object changedToken = testOnlySealProvenance(changedProvenance);
        assertThatThrownBy(
                () -> invoke(formalSeal, null, imported, current.state(), sourceInputs, unknownToken))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                () -> invoke(formalSeal, null, imported, current.state(), sourceInputs, changedToken))
            .isInstanceOf(IllegalArgumentException.class);

        // Reflection here creates only a neutral test token; it does not prove Runtime authenticated it.
        Object formalHandoff =
            invoke(
                formalSeal,
                null,
                imported,
                current.state(),
                sourceInputs,
                testOnlySealProvenance(testOnlyProvenance));
        ObjectNode semanticState =
            (ObjectNode) invoke(formalHandoff.getClass().getMethod("semanticState"), formalHandoff);
        assertCanonicalJsonEqual(semanticState.path("reviewedKnowledge"), componentState.path("reviewedKnowledge"));
        assertCanonicalJsonEqual(semanticState.path("sealingProvenance"), testOnlyProvenance);
        assertThat(semanticState.path("sealingProvenance").path("correspondenceReview").path("proposalState").asText())
            .isEqualTo("PROPOSAL_NOT_APPLIED");

        Object handoff = formalHandoff;
        assertThat(current.output().executionComplete()).isFalse();
        OntologyRunInputs v11OwnerInputs =
            new OntologyRunInputs(
                sourceInputs.operation(),
                sourceInputs.evidenceInput(),
                sourceInputs.navigationPublication(),
                sourceInputs.persistencePublication(),
                sourceInputs.profile(),
                sourceInputs.manifestFingerprint(),
                sourceInputs.selectedTaskRefs(),
                sourceInputs.firstRoundCheckpoint(),
                initialFreeze.frozenConfigurationRef(),
                sourceInputs.scopeSelection());
        AnalysisRunReference v11Owner =
            RunStoreBootstrap.queueAnalysisRun(
                current.runStoreHandle(),
                AnalysisRunRequest.ontology(v11OwnerInputs, current.output().sourceBasis()));
        assertThat(v11Owner.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);
        assertThat(
                RunStoreBootstrap.reopenPersistedAnalysisRunRequest(
                        current.runStoreHandle(), v11Owner.runId())
                    .request()
                    .ontologyInputs()
                    .modelExecutionConfigurationRef())
            .isEqualTo(initialFreeze.frozenConfigurationRef());
        RunStoreBootstrap.transitionAnalysisRun(
            current.runStoreHandle(),
            v11Owner.runId(),
            AnalysisRunLifecycleState.QUEUED,
            AnalysisRunLifecycleState.RUNNING);
        OntologyPublication publication =
            (OntologyPublication)
                invoke(
                    publish,
                    publisher,
                    v11Owner.runId(),
                    outputControls,
                    handoff);
        Class<?> readinessType = businessReadinessType();
        Method readinessOpen =
            readinessType.getMethod(
                "open",
                CanonicalModuleArtifactStore.class,
                ModulePublicationReference.class,
                ModulePublicationReference.class);
        Class<?> readinessContextType =
            java.util.Arrays.stream(readinessType.getDeclaredClasses())
                .filter(type -> "Context".equals(type.getSimpleName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("RED: OntologyBusinessReadiness.Context is missing"));
        Method readinessDerive = readinessType.getMethod("derive", readinessContextType);
        Object readinessContext = invoke(readinessOpen, null, outputModules, publication.checkpoint(), null);
        assertThat(invoke(readinessContext.getClass().getMethod("inputVerification"), readinessContext).toString())
            .isEqualTo("PERSISTED_VERIFIED");
        assertThat(invoke(readinessContext.getClass().getMethod("admission"), readinessContext).toString())
            .isEqualTo("WITHHELD");
        ObjectNode readiness = (ObjectNode) invoke(readinessDerive, null, readinessContext);
        JsonNode readinessView = readiness.path("derivedView");
        JsonNode readinessReport = readinessView.path("businessReadinessAssessment");
        assertThat(readinessReport.path("schemaVersion").asText())
            .isEqualTo("ontology-business-readiness-assessment-v1");
        for (String field : List.of("typeScopeAssessments", "quantityComparability", "effectConditions")) {
          JsonNode assessments = readinessReport.path(field);
          assertThat(assessments.isArray()).as(field + " is an array").isTrue();
          assertThat(assessments.size()).as(field + " has no qualified candidates").isZero();
        }
        ObjectNode canonicalCurrentView =
            OntologyBusinessViewImport.deriveCurrentBusinessView(
                    OntologyBusinessViewImport.reopenSemanticHandoff(outputModules, publication.checkpoint()))
                .derivedView();
        assertThat(readinessView.path("effectiveCatalog"))
            .isEqualTo(canonicalCurrentView.path("effectiveCatalog"));

        ModulePublicationReference storedViewRef = installStoredReadinessFixture(
            outputModules, publication, canonicalCurrentView, current.output().catalogCheckpoint(), false, false, false);
        CanonicalModuleArtifactStore boundedStore = new CanonicalModuleArtifactStore() {
          @Override public InstalledModulePublication install(ModuleInstallRequest request) { throw new AssertionError("not an installer"); }
          @Override public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) { return outputModules.resolveArtifactPolicy(key); }
          @Override public ReopenedModulePublication reopen(ModulePublicationReference reference) {
            if (!reference.equals(storedViewRef)) throw new AssertionError("historical full reopen forbidden");
            return outputModules.reopen(reference);
          }
          @Override public VerifiedPublicationBytes readVerifiedPublicationBytes(ModulePublicationReference reference, Set<String> selected) {
            if (!reference.equals(publication.checkpoint())) throw new AssertionError("unexpected byte read");
            return outputModules.readVerifiedPublicationBytes(reference, selected);
          }
        };
        Object storedContext = invoke(readinessOpen, null, boundedStore, publication.checkpoint(), storedViewRef);
        ModulePublicationReference wrongCountsRef = installStoredReadinessFixture(
            outputModules, publication, canonicalCurrentView, current.output().catalogCheckpoint(), false, true, false);
        assertThatThrownBy(() -> invoke(readinessOpen, null, outputModules, publication.checkpoint(), wrongCountsRef))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(invoke(storedContext.getClass().getMethod("inputVerification"), storedContext))
            .isEqualTo("PERSISTED_VERIFIED");
        assertThat(((ObjectNode) invoke(storedContext.getClass().getMethod("currentDerivedView"), storedContext))
                .at("/semanticCorrespondenceResolution/schemaVersion").asText())
            .isEqualTo("ontology-semantic-correspondence-resolution-v7");
        Method readingMethod = requiredReadinessMethod(storedContext.getClass(), "businessReading");
        Method recipeMethod = requiredReadinessMethod(storedContext.getClass(), "recipeVersion");
        ObjectNode storedBefore = (ObjectNode) invoke(storedContext.getClass().getMethod("currentDerivedView"), storedContext);
        ObjectNode nextView = (ObjectNode) ((ObjectNode) invoke(readinessDerive, null, storedContext)).path("derivedView");
        assertThat(nextView.path("semanticCorrespondenceResolution")).isEqualTo(storedBefore.path("semanticCorrespondenceResolution"));
        JsonNode assessment = nextView.path("businessReadinessAssessment");
        assertThat(assessment.path("schemaVersion").asText()).isEqualTo("ontology-business-readiness-assessment-v1");
        assertThat(assessment.path("sourceSemanticReportVersion").asText()).isEqualTo("ontology-semantic-correspondence-resolution-v7");
        JsonNode effect = null, query = null;
        for (JsonNode row : assessment.path("effectConditions")) {
          if ("neutral-effect".equals(row.path("recordRef").asText())) effect = row;
          if ("neutral-query".equals(row.path("recordRef").asText())) query = row;
        }
        assertThat(effect).isNotNull(); assertThat(query).isNotNull();
        assertThat(effect.path("sourceAvailability").asText()).isEqualTo("PERSISTED_RESULT_AVAILABLE");
        assertThat(effect.path("sourceReadState").asText()).isEqualTo("NOT_SELECTED");
        assertThat(effect.path("adoptionState").asText()).isEqualTo("NOT_ADOPTED");
        assertThat(effect.path("reviewState").asText()).isEqualTo("REVIEW_REQUIRED");
        assertThat(effect.path("persistenceProven").asBoolean()).isFalse();
        assertThat(effect.path("reversalProven").asBoolean()).isFalse();
        assertThat(effect.path("completeAlgorithmVerified").asBoolean()).isFalse();

        assertThat(effect.path("evidenceScope").asText()).isEqualTo("SAVED_SEMANTIC_RESULT");
        assertThat(query.path("reviewState").asText()).isEqualTo("REVIEWED_FACET_AVAILABLE");
        assertThat(effect.path("persistenceAssessment").asText()).isEqualTo("NOT_EVALUATED");
        assertThat(effect.path("reversalAssessment").asText()).isEqualTo("NOT_EVALUATED");
        assertThat(query.path("persistenceAssessment").asText()).isEqualTo("NOT_APPLICABLE");
        assertThat(query.path("reversalAssessment").asText()).isEqualTo("NOT_APPLICABLE");
        assertThat(nextView.path("effectiveCatalog")).isEqualTo(storedBefore.path("effectiveCatalog"));
        JsonNode storedReading = JSON.readTree((String) invoke(readingMethod, storedContext));
        assertThat(invoke(recipeMethod, storedContext)).isEqualTo("ontology-current-business-view-recipe-v13");
        assertThat(storedReading.at("/effectiveCatalog/records")).isEqualTo(storedBefore.at("/effectiveCatalog/records"));
        assertThat(storedReading.path("sourceBasis")).isEqualTo(publication.catalog().path("sourceBasis"));
        assertThat(invoke(storedContext.getClass().getMethod("currentDerivedView"), storedContext)).isEqualTo(storedBefore);
        OntologyArtifactReader storedReader = new OntologyArtifactReader(boundedStore);
        ArtifactView storedArtifact = storedReader.read(storedViewRef.address().runId(), storedViewRef,
            BusinessOutputArtifactKey.valueOf("ONTOLOGY_BUSINESS_READING"), 16_000_000);
        JsonNode storedExport = JSON.readTree(storedArtifact.contentUtf8());
        assertThat(storedArtifact.schemaVersion()).isEqualTo("ontology-business-reading-v1");
        assertThat(storedArtifact.mediaType()).isEqualTo("application/json");
        assertThat(storedExport.path("dataset")).isEqualTo(storedReading);
        assertThat(storedExport.at("/sourceCatalog/inputVerification").asText()).isEqualTo("PERSISTED_VERIFIED");
        assertThat(storedExport.at("/sourceCatalog/recipeVersion").asText()).isEqualTo("ontology-current-business-view-recipe-v13");
        assertThat(storedExport.at("/sourceCatalog/artifactId").asText()).isEqualTo(storedArtifact.immutableReference().artifactId().value());
        assertThat(storedExport.at("/sourceCatalog/sha256").asText()).isEqualTo(storedArtifact.immutableReference().sha256().value());
        assertThat(storedExport.at("/sourceCatalog/handoffCheckpoint"))
            .isEqualTo(OntologyPublicationSupport.metadataNode(publication.checkpoint()));
        assertThat(storedArtifact.contentUtf8()).doesNotContain("rawArtifacts", "reviewedViewPlan", "semanticSeed");
        assertThatThrownBy(() -> storedReader.read(storedViewRef.address().runId(), storedViewRef,
            BusinessOutputArtifactKey.valueOf("ONTOLOGY_BUSINESS_READING"), 1))
            .isInstanceOf(IllegalArgumentException.class);
        Method publishCompact = OntologyCatalogPublisher.class.getMethod(
            "publishCurrentBusinessView", AnalysisRunId.class, ArtifactControls.class,
            readinessContextType, String.class);
        ObjectNode exactCompactPlan = JSON.createObjectNode()
            .put("schemaVersion", "ontology-refinement-plan-v16").put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW");
        exactCompactPlan.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(publication.checkpoint()));
        exactCompactPlan.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(storedViewRef));
        exactCompactPlan.putArray("tasks");
        String exactPlanHash = sha256(CANONICAL.encodeCanonical(exactCompactPlan).copyToByteArray());
        OntologyPublication compact = (OntologyPublication) invoke(publishCompact, publisher,
            runId("stored-readiness-compact"), outputControls, storedContext, exactPlanHash);
        ReopenedModulePublication compactModule = outputModules.reopen(compact.checkpoint());
        assertThat(compactModule.receipt().moduleVersion()).isEqualTo("v24");
        assertThat(compactModule.payloads()).hasSize(5);
        assertThat(compact.catalog().path("recipeVersion").asText())
            .isEqualTo("ontology-current-business-view-recipe-v14");
        assertThat(compact.catalog().at("/derivedView/effectiveCatalog"))
            .isEqualTo(storedBefore.path("effectiveCatalog"));
        assertThat(compact.coverage().at("/execution/modelStarts").isIntegralNumber()).isTrue();
        assertThat(compact.coverage().at("/execution/modelStarts").asInt()).isZero();
        assertThat(compact.admission().path("admission").asText()).isEqualTo("WITHHELD");
        Class<?> summaryType = Class.forName("org.sourceanalysis.app.adapter.cli.SourceAnalysisCliCommandResult");
        Method compactSummary;
        try {
          compactSummary = summaryType.getDeclaredMethod("compactBusinessViewJson", String.class,
              AnalysisRunRequest.class, AnalysisRunReference.class, AnalysisRunOutput.class);
        } catch (NoSuchMethodException missing) {
          throw new AssertionError("compact business view requires its own truthful summary", missing);
        }
        compactSummary.setAccessible(true);
        AnalysisRunRequest summaryRequest = AnalysisRunRequest.ontology(sourceInputs, fixture.basis());
        AnalysisRunId compactRunId = compact.checkpoint().address().runId();
        AnalysisRunReference compactFinished = new AnalysisRunReference(compactRunId,
            v11Owner.analysisRunRequestReference(), AnalysisRunLifecycleState.FINISHED);
        OntologyRunOutput compactOutput = new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
            null, compact.checkpoint(), sourceInputs.evidenceInput().step05Reference(), fixture.basis(),
            sourceInputs.manifestFingerprint(), true, false, false, "CONTRACT_INVALID");
        JsonNode summary = JSON.readTree((String) invoke(compactSummary, null, "inspect", summaryRequest,
            compactFinished, AnalysisRunOutput.ontology(compactOutput)));
        assertThat(summary.path("schemaVersion").asText()).isEqualTo("source-analysis-command-result-v2");
        assertThat(summary.path("stage").asText()).isEqualTo("ONTOLOGY_BUSINESS_VIEW_DERIVATION");
        assertThat(summary.at("/scope/requiredScopeCompleteMeaning").asText()).isEqualTo("INHERITED_SOURCE_SCOPE_COVERAGE");
        assertThat(summary.path("contract").isBoolean()).isTrue();
        assertThat(summary.path("contract").asBoolean()).isFalse();
        assertThat(summary.path("semanticReview").asText()).isEqualTo("CONTRACT_INVALID");
        assertThat(summary.at("/counts/stageTasks").isIntegralNumber()).isTrue();
        assertThat(summary.at("/counts/stageTasks").intValue()).isZero();
        assertThat(summary.at("/counts/physicalStarts").isIntegralNumber()).isTrue();
        assertThat(summary.at("/counts/physicalStarts").intValue()).isZero();
        assertThat(summary.at("/counts/reused").isNull()).isTrue();
        assertThat(summary.at("/counts/validBusinessRecords").isNull()).isTrue();
        List<String> summaryKeys = new ArrayList<>();
        summary.at("/outputs/queryableKeys").forEach(value -> summaryKeys.add(value.asText()));
        assertThat(summaryKeys).containsExactly(
            "ONTOLOGY_CATALOG", "ONTOLOGY_COVERAGE", "ONTOLOGY_ADMISSION", "ONTOLOGY_VIEW_HTML",
            "ONTOLOGY_VIEW_MARKDOWN", "ONTOLOGY_BUSINESS_READING");
        AnalysisRunReference compactQueued = new AnalysisRunReference(compactRunId,
            v11Owner.analysisRunRequestReference(), AnalysisRunLifecycleState.QUEUED);
        JsonNode pendingSummary = JSON.readTree((String) invoke(compactSummary, null, "start", summaryRequest,
            compactQueued, null));
        assertThat(pendingSummary.at("/outputs/queryableKeys")).isEmpty();
        AnalysisRunReference wrongRun = new AnalysisRunReference(runId("summary-wrong-run"),
            v11Owner.analysisRunRequestReference(), AnalysisRunLifecycleState.FINISHED);
        assertThatThrownBy(() -> invoke(compactSummary, null, "inspect", summaryRequest, wrongRun,
            AnalysisRunOutput.ontology(compactOutput))).isInstanceOf(IllegalArgumentException.class);
        Method oldSummary = summaryType.getDeclaredMethod("json", String.class, AnalysisRunRequest.class,
            AnalysisRunReference.class, AnalysisRunOutput.class);
        oldSummary.setAccessible(true);
        JsonNode oldResult = JSON.readTree((String) invoke(oldSummary, null, "inspect", summaryRequest,
            compactFinished, AnalysisRunOutput.ontology(compactOutput)));
        assertThat(oldResult.path("schemaVersion").asText()).isEqualTo("source-analysis-command-result-v4");
        assertThat(oldResult.path("stage").asText()).isEqualTo("REFERENCE");
        Class<?> configuredRuntime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
        Method inspectSummary;
        try {
          inspectSummary = configuredRuntime.getDeclaredMethod("inspectOntologySummary", AnalysisRunRequest.class,
              AnalysisRunReference.class, AnalysisRunOutput.class, Path.class, java.util.function.Supplier.class);
        } catch (NoSuchMethodException missing) {
          throw new AssertionError("ordinary inspect must not reopen a frozen configuration", missing);
        }
        inspectSummary.setAccessible(true);
        int[] freezeReads = {0};
        java.util.function.Supplier<ObjectNode> forbiddenRead = () -> {
          freezeReads[0]++;
          throw new AssertionError("ordinary inspect reopened frozen configuration");
        };
        JsonNode ordinaryInspect = JSON.readTree((String) invoke(inspectSummary, null, summaryRequest,
            compactFinished, AnalysisRunOutput.ontology(compactOutput), null, forbiddenRead));
        assertThat(ordinaryInspect.path("schemaVersion").asText()).isEqualTo("source-analysis-command-result-v4");
        assertThat(freezeReads[0]).isZero();
        Path compactPlanFile = fixture.workspace().resolve("summary-plan-v16.json");
        Files.write(compactPlanFile, CANONICAL.encodeCanonical(exactCompactPlan).copyToByteArray());
        ObjectNode frozenSummary = JSON.createObjectNode();
        frozenSummary.put("schemaVersion", "model-job-execution-config-v28");
        ObjectNode frozenExecution = frozenSummary.putObject("refinementExecution");
        frozenExecution.set("plan", exactCompactPlan.deepCopy());
        frozenExecution.put("planSha256", exactPlanHash);
        java.util.function.Supplier<ObjectNode> verifiedFreeze = () -> { freezeReads[0]++; return frozenSummary; };
        JsonNode explicitInspect = JSON.readTree((String) invoke(inspectSummary, null, summaryRequest,
            compactFinished, AnalysisRunOutput.ontology(compactOutput), compactPlanFile, verifiedFreeze));
        assertThat(explicitInspect.path("schemaVersion").asText()).isEqualTo("source-analysis-command-result-v2");
        assertThat(freezeReads[0]).isEqualTo(1);
        ObjectNode wrongFrozen = frozenSummary.deepCopy();
        ((ObjectNode) wrongFrozen.path("refinementExecution")).put("planSha256", "f".repeat(64));
        assertThatThrownBy(() -> invoke(inspectSummary, null, summaryRequest, compactFinished,
            AnalysisRunOutput.ontology(compactOutput), compactPlanFile,
            (java.util.function.Supplier<ObjectNode>) () -> wrongFrozen))
            .isInstanceOf(IllegalArgumentException.class);
        ObjectNode wrongInspectPlan = exactCompactPlan.deepCopy();
        ModulePublicationReference alteredBase = new ModulePublicationReference(storedViewRef.address(),
            storedViewRef.moduleArtifactRoot(), storedViewRef.moduleReceiptId(), Sha256Digest.parse("f".repeat(64)));
        wrongInspectPlan.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(alteredBase));
        Path wrongPlanFile = fixture.workspace().resolve("summary-wrong-plan-v16.json");
        Files.write(wrongPlanFile, CANONICAL.encodeCanonical(wrongInspectPlan).copyToByteArray());
        assertThatThrownBy(() -> invoke(inspectSummary, null, summaryRequest, compactFinished,
            AnalysisRunOutput.ontology(compactOutput), wrongPlanFile, verifiedFreeze))
            .isInstanceOf(IllegalArgumentException.class);
        Class<?> argType = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime$Arguments");
        Method parseArgs = argType.getDeclaredMethod("parse", String.class, List.class);
        parseArgs.setAccessible(true);
        assertThat(invoke(parseArgs, null, "inspect", List.of("--run", compactRunId.value(), "--target",
            "ontology-refinement", "--refinement-plan", compactPlanFile.toAbsolutePath().toString(), "--format", "json"))).isNotNull();
        assertThatThrownBy(() -> invoke(parseArgs, null, "inspect", List.of("--run", compactRunId.value(),
            "--refinement-plan", compactPlanFile.toAbsolutePath().toString(), "--format", "json")))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(compactModule.receipt().upstreamArtifacts())
            .contains(new ArtifactReference(ArtifactId.parse(storedViewRef.moduleReceiptId().value()),
                storedViewRef.moduleReceiptSha256()));
        var compactMapPayload = compactModule.payloads().stream()
            .filter(payload -> "ontology-source-map.jsonl".equals(payload.descriptor().fileName()))
            .findFirst().orElseThrow();
        JsonNode compactMap = OntologyPublicationSupport.parseCanonicalJsonl(compactMapPayload.canonicalUtf8()).get(1);
        assertThat(compactMap.path("handoffCheckpoint"))
            .isEqualTo(OntologyPublicationSupport.metadataNode(publication.checkpoint()));
        assertThat(compactMap.path("baseViewCheckpoint"))
            .isEqualTo(OntologyPublicationSupport.metadataNode(storedViewRef));
        assertThat(compactMap.path("planSha256").asText()).isEqualTo(exactPlanHash);
        assertThat(compactMap.at("/publicationReadCounts/handoff").asInt(-1)).isEqualTo(1);
        assertThat(compactMap.at("/publicationReadCounts/currentView").asInt(-1)).isEqualTo(1);
        assertThat(compactMap.at("/publicationReadCounts/denied").asInt(-1)).isZero();
        Method matchesCompact = storedContext.getClass().getMethod("validateCompactDerivedView", ObjectNode.class);
        ObjectNode compactDerived = (ObjectNode) compact.catalog().path("derivedView");
        assertThat(invoke(matchesCompact, storedContext, compactDerived)).isEqualTo(true);
        ObjectNode modifiedCompact = compactDerived.deepCopy();
        ((ObjectNode) modifiedCompact.path("effectiveCatalog")).put("unexpectedField", "altered");
        assertThat(invoke(matchesCompact, storedContext, modifiedCompact)).isEqualTo(false);
        ObjectNode modifiedAssessment = compactDerived.deepCopy();
        ((ObjectNode) modifiedAssessment.path("businessReadinessAssessment")).put("unexpectedField", "altered");
        assertThat(invoke(matchesCompact, storedContext, modifiedAssessment)).isEqualTo(false);
        List<String> compactReads = new ArrayList<>();
        CanonicalModuleArtifactStore compactStore = new CanonicalModuleArtifactStore() {
          @Override public InstalledModulePublication install(ModuleInstallRequest request) { throw new AssertionError("not an installer"); }
          @Override public CanonicalArtifactPolicy resolveArtifactPolicy(ArtifactPolicyKey key) { return outputModules.resolveArtifactPolicy(key); }
          @Override public ReopenedModulePublication reopen(ModulePublicationReference ref) {
            if (ref.equals(compact.checkpoint())) compactReads.add("compact");
            else if (ref.equals(storedViewRef)) compactReads.add("base");
            else throw new AssertionError("historical full reopen forbidden");
            return outputModules.reopen(ref);
          }
          @Override public VerifiedPublicationBytes readVerifiedPublicationBytes(ModulePublicationReference ref, Set<String> selected) {
            if (!ref.equals(publication.checkpoint())) throw new AssertionError("unexpected selected-byte read");
            compactReads.add("handoffBytes");
            return outputModules.readVerifiedPublicationBytes(ref, selected);
          }
        };
        OntologyArtifactReader compactReader = new OntologyArtifactReader(compactStore);
        AnalysisRunId compactRun = compact.checkpoint().address().runId();
        OntologyRunOutput compactClaims = new OntologyRunOutput(
            OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG, null, compact.checkpoint(),
            current.output().evidencePublication(), current.output().sourceBasis(), current.output().manifestFingerprint(),
            true, current.output().contractComplete(), current.output().requiredScopeComplete(), current.output().semanticReviewState());
        AnalysisRunOutput compactDraftOutput = new AnalysisRunOutput(
            sourceInputs.evidenceInput().expectedRunId(), null, null, null, null, null, false,
            null, null, current.output().sourceBasis(), null, compactClaims);
        ArtifactView missingDraft = new OntologyArtifactReader(outputModules).read(compactRun, compactDraftOutput,
            new org.sourceanalysis.app.runtime.ArtifactQuery(compactRun.value(), BusinessOutputArtifactKey.ONTOLOGY_CORRECTION_DRAFT,
                null, 1_000_000, "explicit-task-without-native-outcome"));
        JsonNode missingDraftJson = JSON.readTree(missingDraft.contentUtf8());
        assertThat(missingDraftJson.path("state").asText()).isEqualTo("missingSelectedOutcomeRef");
        assertThat(missingDraftJson.path("selectionVerified").asBoolean()).isFalse();
        assertThat(missingDraftJson.path("dispatchAllowed").asBoolean()).isFalse();
        assertThat(missingDraftJson.path("drafts").size()).isZero();
        ArtifactView compactReading = compactReader.read(compactRun, compact.checkpoint(),
            BusinessOutputArtifactKey.valueOf("ONTOLOGY_BUSINESS_READING"), 16_000_000);
        JsonNode compactReadingJson = JSON.readTree(compactReading.contentUtf8());
        assertThat(compactReadingJson.at("/dataset/businessReadinessAssessment"))
            .isEqualTo(compact.catalog().at("/derivedView/businessReadinessAssessment"));
        assertThat(compactReadingJson.at("/dataset/effectiveCatalog"))
            .isEqualTo(compact.catalog().at("/derivedView/effectiveCatalog"));
        assertThat(compactReadingJson.at("/sourceCatalog/recipeVersion").asText())
            .isEqualTo("ontology-current-business-view-recipe-v14");
        assertThat(compactReads).containsExactly("compact", "handoffBytes", "base");
        compactReads.clear();
        ArtifactView compactHtml = compactReader.read(compactRun, compact.checkpoint(),
            BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, 16_000_000);
        JsonNode compactHtmlData = embeddedBusinessViewDataset(compactHtml.contentUtf8());
        assertReadingBusinessRecords(compactReadingJson.path("dataset"), compactHtmlData);
        assertThat(compactHtmlData.path("semanticCorrespondenceResolution"))
            .isEqualTo(compact.catalog().at("/derivedView/semanticCorrespondenceResolution"));
        assertThat(compactReads).containsExactly("compact", "handoffBytes", "base");
        compactReads.clear();
        ArtifactView compactOriginal = compactReader.read(compactRun, compact.checkpoint(),
            BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 16_000_000);
        assertThat(compactOriginal.contentUtf8()).isEqualTo(new String(
            compactModule.payloads().stream().filter(p -> "ontology-catalog.json".equals(p.descriptor().fileName()))
                .findFirst().orElseThrow().canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8));
        assertThat(compactReads).containsExactly("compact", "handoffBytes", "base");

        OntologyPublication wrongPlan = (OntologyPublication) invoke(publishCompact, publisher,
            runId("stored-readiness-wrong-plan"), outputControls, storedContext, "e".repeat(64));
        OntologyArtifactReader wrongPlanReader = new OntologyArtifactReader(outputModules);
        assertThatThrownBy(() -> wrongPlanReader.read(wrongPlan.checkpoint().address().runId(),
            wrongPlan.checkpoint(), BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 16_000_000))
            .isInstanceOf(IllegalArgumentException.class);

        ModulePublicationReference malformedReportRef = installStoredReadinessFixture(
            outputModules, publication, canonicalCurrentView, current.output().catalogCheckpoint(), false, false, true);
        assertThatThrownBy(() -> invoke(readinessOpen, null, outputModules, publication.checkpoint(), malformedReportRef))
            .isInstanceOf(IllegalArgumentException.class);

        ModulePublicationReference wrongBasisRef = installStoredReadinessFixture(
            outputModules, publication, canonicalCurrentView, current.output().catalogCheckpoint(), true, false, false);
        assertThatThrownBy(() -> invoke(readinessOpen, null, outputModules, publication.checkpoint(), wrongBasisRef))
            .isInstanceOf(IllegalArgumentException.class);

        ModulePublicationReference publishedHandoffRef = publication.checkpoint();
        String forgedDigest =
            "0".repeat(64).equals(publishedHandoffRef.moduleReceiptSha256().value())
                ? "1".repeat(64)
                : "0".repeat(64);
        ModulePublicationReference forgedHandoffRef =
            new ModulePublicationReference(
                publishedHandoffRef.address(),
                publishedHandoffRef.moduleArtifactRoot(),
                publishedHandoffRef.moduleReceiptId(),
                Sha256Digest.parse(forgedDigest));
        assertThatThrownBy(() -> invoke(readinessOpen, null, outputModules, forgedHandoffRef, null))
            .isInstanceOf(RuntimeException.class);

        assertThat(publication.catalog().path("semanticState")).isEqualTo(semanticState);
        assertThat(publication.coverage().path("historicalOutput"))
            .isEqualTo(OntologyPublicationSupport.metadataNode(current.output()));
        assertThat(
                publication
                    .coverage()
                    .path("historicalOutput")
                    .path("executionComplete")
                    .asBoolean())
            .isFalse();
        assertThat(
                publication
                    .coverage()
                    .path("historicalOutput")
                    .path("contractComplete")
                    .asBoolean())
            .isFalse();
        assertThat(
                publication
                    .coverage()
                    .path("historicalOutput")
                    .path("requiredScopeComplete")
                    .asBoolean())
            .isTrue();
        assertThat(
                publication
                    .coverage()
                    .path("historicalOutput")
                    .path("semanticReviewState")
                    .asText())
            .isEqualTo("PARTIAL_SUPPORTED");
        assertThat(publication.coverage().path("execution").path("tasks").isArray()).isTrue();
        assertThat(publication.coverage().path("execution").path("tasks")).isEmpty();
        assertThat(publication.coverage().path("execution").path("modelStarts").isIntegralNumber())
            .isTrue();
        assertThat(publication.coverage().path("execution").path("modelStarts").asInt())
            .isZero();
        assertThat(publication.coverage().path("catalogSha256").asText())
            .isEqualTo(sha256(CANONICAL.encodeCanonical(publication.catalog()).copyToByteArray()));
        assertThat(publication.coverage().path("semanticStateSha256").asText())
            .isEqualTo(sha256(CANONICAL.encodeCanonical(semanticState).copyToByteArray()));
        assertThat(publication.admission().path("catalogSha256").asText())
            .isEqualTo(publication.coverage().path("catalogSha256").asText());
        assertThat(publication.admission().path("coverageSha256").asText())
            .isEqualTo(sha256(CANONICAL.encodeCanonical(publication.coverage()).copyToByteArray()));
        assertThat(publication.admission().path("admission").asText()).isEqualTo("WITHHELD");
        assertThat(publication.admission().has("formallyAdmitted")).isTrue();
        assertThat(publication.admission().path("formallyAdmitted").isBoolean()).isTrue();
        assertThat(publication.admission().path("formallyAdmitted").asBoolean()).isFalse();
        assertThat(publication.admission().path("semanticReviewState").asText())
            .isEqualTo(current.output().semanticReviewState());

        OntologyRunOutput v11OwnerOntologyOutput =
            new OntologyRunOutput(
                OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
                null,
                publication.checkpoint(),
                sourceInputs.evidenceInput().step05Reference(),
                fixture.basis(),
                sourceInputs.manifestFingerprint(),
                true,
                current.output().contractComplete(),
                current.output().requiredScopeComplete(),
                current.output().semanticReviewState());
        AnalysisRunOutput v11OwnerOutput =
            new AnalysisRunOutput(
                sourceInputs.evidenceInput().expectedRunId(),
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                fixture.basis(),
                null,
                v11OwnerOntologyOutput);
        RunStoreBootstrap.recordAnalysisRunOutput(
            current.runStoreHandle(), v11Owner.runId(), v11OwnerOutput);
        assertThat(v11OwnerOntologyOutput.executionComplete()).isTrue();
        AnalysisRunReference finishedV11Owner =
            RunStoreBootstrap.transitionAnalysisRun(
                current.runStoreHandle(),
                v11Owner.runId(),
                AnalysisRunLifecycleState.RUNNING,
                AnalysisRunLifecycleState.FINISHED);
        assertThat(finishedV11Owner.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FINISHED);
        AnalysisRunOutput persistedV11Output =
            RunStoreBootstrap.reopenAnalysisRunOutput(current.runStoreHandle(), v11Owner.runId())
                .orElseThrow();
        assertThat(persistedV11Output.ontologyOutput().catalogCheckpoint())
            .isEqualTo(publication.checkpoint());
        assertThat(persistedV11Output.ontologyOutput().executionComplete()).isTrue();

        current.closeStore();
        try (RunStoreHandle freshHandle = RunStoreBootstrap.open(storeRoot)) {
          CanonicalModuleArtifactStore freshModules =
              OntologyP09StorageFixture.moduleStore(freshHandle, outputPolicies);
          ReopenedModulePublication reopened = freshModules.reopen(publication.checkpoint());
          assertThat(reopened.receipt().moduleVersion()).isEqualTo("v11");
          assertThat(reopened.receipt().payloadArtifacts())
              .extracting(OntologyBusinessViewImportTest::artifactDescriptorSummary)
              .containsExactly(
                  artifactDescriptorSummary(
                      "ontology-admission.json",
                      "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
                      "ontology-semantic-handoff-admission-v1",
                      "application/json"),
                  artifactDescriptorSummary(
                      "ontology-catalog.json",
                      "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
                      "ontology-semantic-handoff-catalog-v1",
                      "application/json"),
                  artifactDescriptorSummary(
                      "ontology-coverage.json",
                      "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
                      "ontology-semantic-handoff-coverage-v1",
                      "application/json"),
                  artifactDescriptorSummary(
                      "ontology-refinement.jsonl",
                      "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
                      "ontology-semantic-handoff-log-v1",
                      "application/x-ndjson"),
                  artifactDescriptorSummary(
                      "ontology-source-map.jsonl",
                      "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
                      "ontology-semantic-handoff-source-map-v1",
                      "application/x-ndjson"));
          assertThat(reopened.receipt().payloadArtifacts())
              .allSatisfy(
                  descriptor -> {
                    assertThat(descriptor.artifactId()).isNotNull();
                    assertThat(descriptor.sizeBytes()).isPositive();
                    assertThat(descriptor.sha256()).isNotNull();
                  });

          int[] reopenCount = {0};
          CanonicalModuleArtifactStore v11OnlyModules =
              new CanonicalModuleArtifactStore() {
                @Override
                public org.sourceanalysis.app.artifact.InstalledModulePublication install(
                    ModuleInstallRequest request) {
                  throw new AssertionError("handoff reopen must not publish a module");
                }

                @Override
                public org.sourceanalysis.app.artifact.CanonicalArtifactPolicy
                    resolveArtifactPolicy(ArtifactPolicyKey key) {
                  return freshModules.resolveArtifactPolicy(key);
                }

                @Override
                public ReopenedModulePublication reopen(ModulePublicationReference reference) {
                  if (!publication.checkpoint().equals(reference) || ++reopenCount[0] != 1) {
                    throw new AssertionError("handoff reopen must read only the v11 module once");
                  }
                  return freshModules.reopen(reference);
                }

                @Override
                public CanonicalModuleArtifactStore.PublicationBytesVerification verifyPublicationBytes(
                    ModulePublicationReference reference, Set<String> selectedPayloadFileNames) {
                  if (!publication.checkpoint().equals(reference)) {
                    throw new AssertionError("handoff verification changed the v11 reference");
                  }
                  return freshModules.verifyPublicationBytes(reference, selectedPayloadFileNames);
                }
              };
          CanonicalAnalysisStepArtifactStore noStepReads =
              new CanonicalAnalysisStepArtifactStore() {
                @Override
                public org.sourceanalysis.app.artifact.InstalledAnalysisStepPublication install(
                    org.sourceanalysis.app.artifact.AnalysisStepInstallRequest request) {
                  throw new AssertionError("handoff reopen must not publish a step");
                }

                @Override
                public org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication reopen(
                    org.sourceanalysis.app.artifact.AnalysisStepPublicationReference reference) {
                  throw new AssertionError("handoff reopen must not read a historical step");
                }
              };
          OntologyArtifactReader freshReader =
              new OntologyArtifactReader(v11OnlyModules, noStepReads, v11OnlyModules);
          Object reopenedHandoff =
              invoke(reopenSemanticHandoff, freshReader, publication.checkpoint());
          assertThat(Modifier.isFinal(reopenedHandoff.getClass().getModifiers())).isTrue();
          assertThat(reopenedHandoff.getClass().getConstructors()).isEmpty();
          assertThat(invoke(reopenedHandoff.getClass().getMethod("checkpoint"), reopenedHandoff))
              .isEqualTo(publication.checkpoint());
          ObjectNode reopenedSemanticState =
              (ObjectNode)
                  invoke(reopenedHandoff.getClass().getMethod("semanticState"), reopenedHandoff);
          assertThat(CANONICAL.encodeCanonical(reopenedSemanticState).copyToByteArray())
              .containsExactly(CANONICAL.encodeCanonical(semanticState).copyToByteArray());
          Method replayBusinessView =
              reopenedHandoff.getClass().getMethod("replayBusinessView");
          ObjectNode replayed = (ObjectNode) invoke(replayBusinessView, reopenedHandoff);
          assertThat(replayed).isEqualTo(imported.replayBusinessView());
          assertThat(replayed)
              .isEqualTo(reopenedSemanticState.path("reviewedKnowledge").path("derivedView"));
          replayed.put("testOnlyMutation", true);
          assertThat(invoke(replayBusinessView, reopenedHandoff))
              .isEqualTo(imported.replayBusinessView());
          assertThat(reopenCount[0]).isEqualTo(1);

          Object verifiedCurrentBusinessView =
              invoke(deriveCurrentBusinessView, null, reopenedHandoff);
          assertThat(verifiedCurrentBusinessView.getClass()).isEqualTo(currentBusinessViewType);
          Method derivedCurrentView = currentBusinessViewType.getMethod("derivedView");
          assertThat(derivedCurrentView.getReturnType()).isEqualTo(ObjectNode.class);
          assertThat(
                  invoke(
                      currentBusinessViewType.getMethod("handoffCheckpoint"),
                      verifiedCurrentBusinessView))
              .isEqualTo(publication.checkpoint());
          ObjectNode currentDerivedView = (ObjectNode) invoke(derivedCurrentView, verifiedCurrentBusinessView);
          ObjectNode oldDerivedView =
              (ObjectNode) reopenedSemanticState.path("reviewedKnowledge").path("derivedView");
          for (String pointer :
              List.of(
                  "/effectiveCatalog/data",
                  "/effectiveCatalog/overviewGraph",
                  "/presentationData/typeViews",
                  "/effectiveCatalog/scopes",
                  "/effectiveCatalog/scenarios",
                  "/effectiveCatalog/metrics",
                  "/effectiveCatalog/rules",
                  "/effectiveCatalog/measures",
                  "/presentationData/normalizedRecords/actions",
                  "/presentationData/normalizedRecords/rules",
                  "/presentationData/normalizedRecords/measures",
                  "/presentationData/normalizedRecords/metrics",
                  "/presentationData/normalizedRecords/dimensions")) {
            assertJsonPointerPreserved(oldDerivedView, currentDerivedView, pointer);
          }
          ArrayNode oldMemberEvidence = (ArrayNode) oldDerivedView.path("memberEvidence");
          ArrayNode currentMemberEvidence = (ArrayNode) currentDerivedView.path("memberEvidence");
          assertThat(currentMemberEvidence.size()).isGreaterThanOrEqualTo(oldMemberEvidence.size());
          for (int index = 0; index < oldMemberEvidence.size(); index++) {
            assertCanonicalJsonEqual(oldMemberEvidence.get(index), currentMemberEvidence.get(index));
          }

          JsonNode currentProjection = reopenedSemanticState.path("currentProjection");
          ArrayNode protectedRecords = (ArrayNode) currentProjection.path("protectedRecords");
          ArrayNode protectedDependencies = (ArrayNode) currentProjection.path("protectedDependencies");
          assertThat(protectedRecords).isNotEmpty();
          assertThat(protectedDependencies).isNotEmpty();
          JsonNode effectiveCatalog = currentDerivedView.path("effectiveCatalog");
          JsonNode normalizedRecords =
              currentDerivedView.path("presentationData").path("normalizedRecords");
          Map<String, String> dependencyNamespaces = new LinkedHashMap<>();
          for (JsonNode protectedDependency : protectedDependencies) {
            JsonNode originalDependency = protectedDependency;
            String originalKey = originalDependency.path("key").asText();
            JsonNode member = uniqueCurrentMember(
                currentMemberEvidence, "CURRENT_HANDOFF_DEPENDENCY", originalDependency);
            String namespacedKey = member.path("id").asText();
            assertCanonicalJsonEqual(originalDependency, member.path("originalRecord"));
            JsonNode observedObject = uniqueRecordById(effectiveCatalog.path("objects"), namespacedKey);
            JsonNode presentedObject = uniqueRecordById(normalizedRecords.path("objects"), namespacedKey);
            assertThat(observedObject.path("displayRole").asText()).isEqualTo("OBSERVATION");
            assertThat(presentedObject.path("displayRole").asText()).isEqualTo("OBSERVATION");
            assertThat(observedObject.path("key").asText()).isEqualTo(namespacedKey);
            assertThat(observedObject.path("id").asText()).isEqualTo(namespacedKey);
            assertThat(presentedObject.path("key").asText()).isEqualTo(namespacedKey);
            assertThat(presentedObject.path("id").asText()).isEqualTo(namespacedKey);
            assertThat(namespacedKey).isNotEqualTo(originalKey);
            assertThat(dependencyNamespaces.putIfAbsent(originalKey, namespacedKey)).isNull();
            assertThat(containsCanonicalSubtree(currentDerivedView, originalDependency))
                .as("full original current dependency remains available alongside its derived copy")
                .isTrue();
          }
          for (JsonNode protectedRecord : protectedRecords) {
            JsonNode originalRecord = protectedRecord.path("record");
            assertThat(protectedRecord.path("conservation").asBoolean()).isTrue();
            String originalKey = originalRecord.path("key").asText();
            JsonNode member = uniqueCurrentMember(
                currentMemberEvidence, "CURRENT_HANDOFF_RECORD", originalRecord);
            String namespacedKey = member.path("id").asText();
            assertCanonicalJsonEqual(originalRecord, member.path("originalRecord"));
            assertCanonicalJsonEqual(protectedRecord.path("evidence"), member.path("originalEvidence"));
            JsonNode relation = uniqueRecordById(effectiveCatalog.path("records"), namespacedKey);
            JsonNode catalogRelation = uniqueRecordById(effectiveCatalog.path("relations"), namespacedKey);
            JsonNode presentedRelation = uniqueRecordById(normalizedRecords.path("relations"), namespacedKey);
            assertNamespacedRelation(relation, originalRecord, namespacedKey, dependencyNamespaces);
            assertNamespacedRelation(catalogRelation, originalRecord, namespacedKey, dependencyNamespaces);
            assertNamespacedRelation(presentedRelation, originalRecord, namespacedKey, dependencyNamespaces);
            assertThat(containsCanonicalSubtree(currentDerivedView, protectedRecord.path("evidence")))
                .as("current protected member evidence remains available")
                .isTrue();
            assertThat(containsCanonicalSubtree(currentDerivedView, originalRecord))
                .as("full original current record remains available alongside its derived copy")
                .isTrue();
          }
          ObjectNode detachedCurrentView = (ObjectNode) invoke(derivedCurrentView, verifiedCurrentBusinessView);
          detachedCurrentView.put("testOnlyMutation", true);
          assertCanonicalJsonEqual(
              (ObjectNode) invoke(derivedCurrentView, verifiedCurrentBusinessView),
              currentDerivedView);
          assertThat(reopenCount[0]).isEqualTo(1);

          CanonicalAnalysisStepArtifactStore v12Steps =
              OntologyP09StorageFixture.stepStore(freshHandle, outputPolicies);
          OntologyCatalogPublisher currentPublisher =
              new OntologyCatalogPublisher(freshModules, v12Steps, freshModules, outputControls);
          Method publishCurrentBusinessView =
              OntologyCatalogPublisher.class.getMethod(
                  "publishCurrentBusinessView",
                  AnalysisRunId.class,
                  ArtifactControls.class,
                  currentBusinessViewType);
          assertThat(publishCurrentBusinessView.getReturnType()).isEqualTo(OntologyPublication.class);
          AnalysisRunId currentRunId = runId("semantic-current-business-view-v12-publication");
          OntologyPublication currentPublication =
              (OntologyPublication)
                  invoke(
                      publishCurrentBusinessView,
                      currentPublisher,
                      currentRunId,
                      outputControls,
                      verifiedCurrentBusinessView);
          ObjectNode currentCatalog = currentPublication.catalog();
          assertThat(currentCatalog.path("schemaVersion").asText())
              .isEqualTo("ontology-current-business-view-catalog-v1");
          assertCanonicalJsonEqual(
              OntologyPublicationSupport.metadataNode(publication.checkpoint()),
              currentCatalog.path("handoffCheckpoint"));
          assertThat(currentCatalog.path("recipeVersion").asText())
              .isEqualTo("ontology-current-business-view-recipe-v2");
          assertCanonicalJsonEqual(
              reopenedSemanticState.path("sourceBasis"), currentCatalog.path("sourceBasis"));
          assertCanonicalJsonEqual(reopenedSemanticState.path("scope"), currentCatalog.path("scope"));
          assertCanonicalJsonEqual(
              OntologyCatalogPublisher.publicBusinessView(currentDerivedView),
              currentCatalog.path("derivedView"));
          assertThat(currentCatalog.has("semanticState")).isFalse();
          assertThat(currentCatalog.has("currentProjection")).isFalse();
          assertThat(currentCatalog.findValue("semanticSeed")).isNull();
          String currentCatalogJson =
              new String(
                  CANONICAL.encodeCanonical(currentCatalog).copyToByteArray(),
                  StandardCharsets.UTF_8);
          assertNoPrivateEvidencePaths(currentCatalogJson, files);
          assertThat(currentCatalogJson)
              .doesNotContain(
                  "semanticSeed",
                  "sourceRequest",
                  "currentProjection",
                  "reviewedViewPlan",
                  "originalRecord",
                  "rawArtifacts",
                  "sourceMaps");
          assertCanonicalJsonEqual(
              reopenedSemanticState.path("originalOutput"),
              currentPublication.coverage().path("historicalOutput"));
          assertThat(currentPublication.coverage().path("execution").path("tasks")).isEmpty();
          assertThat(currentPublication.coverage().path("execution").path("modelStarts").isIntegralNumber())
              .isTrue();
          assertThat(currentPublication.coverage().path("execution").path("modelStarts").asInt())
              .isZero();
          assertThat(currentPublication.coverage().path("catalogSha256").asText())
              .isEqualTo(sha256(CANONICAL.encodeCanonical(currentCatalog).copyToByteArray()));
          assertThat(currentPublication.admission().path("catalogSha256").asText())
              .isEqualTo(currentPublication.coverage().path("catalogSha256").asText());
          assertThat(currentPublication.admission().path("coverageSha256").asText())
              .isEqualTo(
                  sha256(CANONICAL.encodeCanonical(currentPublication.coverage()).copyToByteArray()));
          assertThat(currentPublication.admission().path("admission").asText())
              .isEqualTo("WITHHELD");
          assertThat(currentPublication.admission().path("formallyAdmitted").isBoolean()).isTrue();
          assertThat(currentPublication.admission().path("formallyAdmitted").asBoolean()).isFalse();
          assertThat(currentPublication.admission().path("semanticReviewState").asText())
              .isEqualTo(reopenedSemanticState.path("originalOutput").path("semanticReviewState").asText());

          ReopenedModulePublication reopenedCurrentPublication =
              freshModules.reopen(currentPublication.checkpoint());
          assertThat(reopenedCurrentPublication.receipt().moduleVersion()).isEqualTo("v12");
          assertThat(reopenedCurrentPublication.receipt().payloadArtifacts())
              .extracting(OntologyBusinessViewImportTest::artifactDescriptorSummary)
              .containsExactly(
                  artifactDescriptorSummary(
                      "ontology-admission.json",
                      "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
                      "ontology-current-business-view-admission-v1",
                      "application/json"),
                  artifactDescriptorSummary(
                      "ontology-catalog.json",
                      "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
                      "ontology-current-business-view-catalog-v1",
                      "application/json"),
                  artifactDescriptorSummary(
                      "ontology-coverage.json",
                      "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
                      "ontology-current-business-view-coverage-v1",
                      "application/json"),
                  artifactDescriptorSummary(
                      "ontology-refinement.jsonl",
                      "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
                      "ontology-current-business-view-log-v1",
                      "application/x-ndjson"),
                  artifactDescriptorSummary(
                      "ontology-source-map.jsonl",
                      "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
                      "ontology-current-business-view-source-map-v1",
                      "application/x-ndjson"));
          assertThat(reopenedCurrentPublication.receipt().payloadArtifacts())
              .allSatisfy(
                  descriptor -> {
                    assertThat(descriptor.artifactId()).isNotNull();
                    assertThat(descriptor.sizeBytes()).isPositive();
                    assertThat(descriptor.sha256()).isNotNull();
                  });

          Method reopenCurrentBusinessView =
              OntologyArtifactReader.class.getMethod(
                  "reopenCurrentBusinessView", ModulePublicationReference.class);
          assertThat(reopenCurrentBusinessView.getReturnType()).isEqualTo(currentBusinessViewType);
          int[] currentViewReopenCount = {0};
          int[] handoffReopenCount = {0};
          List<ModulePublicationReference> currentReaderReferences = new ArrayList<>();
          CanonicalModuleArtifactStore currentReaderModules =
              new CanonicalModuleArtifactStore() {
                @Override
                public org.sourceanalysis.app.artifact.InstalledModulePublication install(
                    ModuleInstallRequest request) {
                  throw new AssertionError("current view reopen must not publish a module");
                }

                @Override
                public org.sourceanalysis.app.artifact.CanonicalArtifactPolicy
                    resolveArtifactPolicy(ArtifactPolicyKey key) {
                  return freshModules.resolveArtifactPolicy(key);
                }

                @Override
                public ReopenedModulePublication reopen(ModulePublicationReference reference) {
                  if (currentPublication.checkpoint().equals(reference)
                      && ++currentViewReopenCount[0] == 1) {
                    currentReaderReferences.add(reference);
                    return freshModules.reopen(reference);
                  }
                  if (publication.checkpoint().equals(reference)
                      && ++handoffReopenCount[0] == 1) {
                    currentReaderReferences.add(reference);
                    return freshModules.reopen(reference);
                  }
                  throw new AssertionError("current view reader may reopen only v12 then its v11 handoff");
                }

                @Override
                public CanonicalModuleArtifactStore.PublicationBytesVerification verifyPublicationBytes(
                    ModulePublicationReference reference, Set<String> selectedPayloadFileNames) {
                  if (!currentPublication.checkpoint().equals(reference)
                      && !publication.checkpoint().equals(reference)) {
                    throw new AssertionError("current view reader may verify only v12 and its v11 handoff");
                  }
                  return freshModules.verifyPublicationBytes(reference, selectedPayloadFileNames);
                }
              };
          OntologyArtifactReader currentReader =
              new OntologyArtifactReader(currentReaderModules, noStepReads, currentReaderModules);
          Object reopenedCurrentView =
              invoke(reopenCurrentBusinessView, currentReader, currentPublication.checkpoint());
          assertThat(Modifier.isFinal(reopenedCurrentView.getClass().getModifiers())).isTrue();
          assertThat(reopenedCurrentView.getClass().getConstructors()).isEmpty();
          assertThat(invoke(reopenedCurrentView.getClass().getMethod("handoffCheckpoint"), reopenedCurrentView))
              .isEqualTo(publication.checkpoint());
          ObjectNode reopenedDerivedCurrentView =
              (ObjectNode) invoke(reopenedCurrentView.getClass().getMethod("derivedView"), reopenedCurrentView);
          assertCanonicalJsonEqual(currentDerivedView, reopenedDerivedCurrentView);
          reopenedDerivedCurrentView.put("testOnlyMutation", true);
          assertCanonicalJsonEqual(
              currentDerivedView,
              (ObjectNode) invoke(reopenedCurrentView.getClass().getMethod("derivedView"), reopenedCurrentView));
          assertThat(currentViewReopenCount[0]).isEqualTo(1);
          assertThat(handoffReopenCount[0]).isEqualTo(1);
          assertThat(currentReaderReferences)
              .containsExactly(currentPublication.checkpoint(), publication.checkpoint());

          OntologyScopedSecondLayerPublicationIntegrationTest.verifyV12ThroughV29(
              freshHandle,
              new OntologyArtifactReader(freshModules, v12Steps),
              currentPublication.checkpoint(),
              current.output(),
              fixture.sourceTexts(),
              fixture.publishedSource(),
              temporaryDirectory.resolve("second-layer-p3"),
              storeRoot,
              outputPolicyBytes);

          OntologyCatalogRenderer renderer = new OntologyCatalogRenderer();
          String currentHtml = renderer.htmlBusinessView(currentCatalog);
          JsonNode currentBrowserDataset = embeddedBusinessViewDataset(currentHtml);
          ObjectNode oldPublicView = OntologyCatalogPublisher.publicBusinessView(oldDerivedView);
          JsonNode oldBrowserDataset =
              embeddedBusinessViewDataset(renderer.htmlBusinessView(oldPublicView));
          for (String pointer :
              List.of(
                  "/typeViews",
                  "/scopes",
                  "/scenarios",
                  "/normalizedRecords/actions",
                  "/normalizedRecords/rules",
                  "/normalizedRecords/measures",
                  "/normalizedRecords/metrics",
                  "/normalizedRecords/dimensions",
                  "/normalizedRecords/processes",
                  "/normalizedRecords/effects")) {
            assertCanonicalJsonEqual(oldBrowserDataset.at(pointer), currentBrowserDataset.at(pointer));
          }
          List<String> renderedCurrentRelations = new ArrayList<>();
          for (JsonNode protectedRecord : protectedRecords) {
            JsonNode originalRecord = protectedRecord.path("record");
            JsonNode member = uniqueCurrentMember(
                currentMemberEvidence, "CURRENT_HANDOFF_RECORD", originalRecord);
            String id = member.path("id").asText();
            renderedCurrentRelations.add(id);
            JsonNode relation = uniqueRecordById(currentBrowserDataset.path("relations"), id);
            assertThat(relation.path("from").asText())
                .isEqualTo(dependencyNamespaces.get(originalRecord.path("from").asText()));
            assertThat(relation.path("to").asText())
                .isEqualTo(dependencyNamespaces.get(originalRecord.path("to").asText()));
          }
          assertThat(renderedCurrentRelations).hasSize(protectedRecords.size()).doesNotHaveDuplicates();
          for (String dependencyId : dependencyNamespaces.values()) {
            JsonNode observedEndpoint = uniqueRecordById(currentBrowserDataset.path("objects"), dependencyId);
            assertThat(observedEndpoint.path("displayRole").asText()).isEqualTo("OBSERVATION");
          }
          assertNoPrivateEvidencePaths(currentHtml, files);
          assertThat(currentHtml)
              .doesNotContain(
                  "semanticSeed",
                  "sourceRequest",
                  "currentProjection",
                  "reviewedViewPlan",
                  "originalRecord",
                  "rawArtifacts",
                  "sourceMaps");

          OntologyRunOutput sourceClaims = current.output();
          assertThat(sourceClaims.executionComplete()).isFalse();
          OntologyRunOutput publishedCurrentClaims =
              new OntologyRunOutput(
                  OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
                  null,
                  currentPublication.checkpoint(),
                  sourceClaims.evidencePublication(),
                  sourceClaims.sourceBasis(),
                  sourceClaims.manifestFingerprint(),
                  true,
                  sourceClaims.contractComplete(),
                  sourceClaims.requiredScopeComplete(),
                  sourceClaims.semanticReviewState());
          assertThat(publishedCurrentClaims.executionComplete()).isTrue();
          AnalysisRunOutput publishedCurrentOutput =
              new AnalysisRunOutput(
                  sourceInputs.evidenceInput().expectedRunId(),
                  null,
                  null,
                  null,
                  null,
                  null,
                  false,
                  null,
                  null,
                  sourceClaims.sourceBasis(),
                  null,
                  publishedCurrentClaims);
          currentViewReopenCount[0] = 0;
          handoffReopenCount[0] = 0;
          currentReaderReferences.clear();
          ArtifactView readCurrentHtml =
              currentReader.read(
                  currentRunId,
                  publishedCurrentOutput,
                  BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
                  16_000_000);
          assertThat(readCurrentHtml.schemaVersion()).isEqualTo("ontology-view-html-v1");
          assertThat(readCurrentHtml.mediaType()).isEqualTo("text/html");
          String readHtml = readCurrentHtml.contentUtf8();
          assertThat(readHtml)
              .contains(
                  "<!doctype html>",
                  "<script id=\"business-view-data\" type=\"application/json\">",
                  "</html>");
          assertThat(embeddedBusinessViewDataset(readHtml)).isEqualTo(currentBrowserDataset);
          assertThat(currentViewReopenCount[0]).isEqualTo(1);
          assertThat(handoffReopenCount[0]).isEqualTo(1);
          assertThat(currentReaderReferences)
              .containsExactly(currentPublication.checkpoint(), publication.checkpoint());

          currentViewReopenCount[0] = 0;
          handoffReopenCount[0] = 0;
          currentReaderReferences.clear();
          ArtifactView reading = currentReader.read(currentRunId, publishedCurrentOutput,
              BusinessOutputArtifactKey.valueOf("ONTOLOGY_BUSINESS_READING"), 16_000_000);
          JsonNode readingDocument = JSON.readTree(reading.contentUtf8());
          assertThat(reading.schemaVersion()).isEqualTo("ontology-business-reading-v1");
          assertThat(reading.mediaType()).isEqualTo("application/json");
          assertReadingBusinessRecords(readingDocument.path("dataset"), embeddedBusinessViewDataset(readHtml));
          assertThat(readingDocument.at("/sourceCatalog/artifactId").asText())
              .isEqualTo(readCurrentHtml.immutableReference().artifactId().value());
          assertThat(readingDocument.at("/sourceCatalog/sha256").asText())
              .isEqualTo(readCurrentHtml.immutableReference().sha256().value());
          assertThat(readingDocument.at("/sourceCatalog/recipeVersion").asText())
              .isEqualTo(currentCatalog.path("recipeVersion").asText());
          assertThat(readingDocument.at("/sourceCatalog/handoffCheckpoint"))
              .isEqualTo(currentCatalog.path("handoffCheckpoint"));
          assertThat(currentViewReopenCount[0]).isEqualTo(1);
          assertThat(handoffReopenCount[0]).isEqualTo(1);
          assertThat(currentReaderReferences).containsExactly(currentPublication.checkpoint(), publication.checkpoint());
          assertNoPrivateEvidencePaths(reading.contentUtf8(), files);

          currentViewReopenCount[0] = 0;
          handoffReopenCount[0] = 0;
          currentReaderReferences.clear();
          ArtifactView originalCatalog = currentReader.read(currentRunId, publishedCurrentOutput,
              BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 16_000_000);
          assertThat(originalCatalog.contentUtf8()).isEqualTo(new String(
              reopenedCurrentPublication.payloads().stream()
                  .filter(p -> "ontology-catalog.json".equals(p.descriptor().fileName()))
                  .findFirst().orElseThrow().canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8));

          ObjectNode originalPublishedState =
              (ObjectNode) publication.catalog().path("semanticState");
          ObjectNode seedTamperedState = originalPublishedState.deepCopy();
          ObjectNode seedInputs =
              (ObjectNode) seedTamperedState.at("/reviewedKnowledge/semanticSeed/inputs");
          ArrayNode reviews = (ArrayNode) seedInputs.path("reviews");
          ObjectNode firstReview = (ObjectNode) reviews.get(0);
          String firstPointer = firstReview.path("pointer").asText();
          String changedMeaning = "Changed synthetic reviewed source meaning";
          ((ObjectNode) seedInputs.path("baseline").at(firstPointer)).put("meaning", changedMeaning);
          ((ObjectNode) firstReview.path("originalRecord")).put("meaning", changedMeaning);
          assertThat(
                  CANONICAL
                      .encodeCanonical(seedTamperedState.path("reviewedKnowledge").path("derivedView"))
                      .copyToByteArray())
              .containsExactly(
                  CANONICAL
                      .encodeCanonical(originalPublishedState.path("reviewedKnowledge").path("derivedView"))
                      .copyToByteArray());
          ModulePublicationReference changedSeedReference =
              installRehashedV11SemanticState(
                  freshModules, reopened, publication, seedTamperedState, "seed-changed");
          assertThat(freshModules.reopen(changedSeedReference).receipt().payloadArtifacts())
              .hasSize(5);
          OntologyArtifactReader seedTamperReader =
              new OntologyArtifactReader(freshModules, noStepReads, freshModules);
          assertThatThrownBy(
                  () -> invoke(reopenSemanticHandoff, seedTamperReader, changedSeedReference))
              .isInstanceOf(RuntimeException.class);

          ObjectNode bindingTamperedState = originalPublishedState.deepCopy();
          ArrayNode boundTaskRefs =
              (ArrayNode) bindingTamperedState.at("/reviewedBinding/scope/taskRefs");
          assertThat(boundTaskRefs).isNotEmpty();
          boundTaskRefs.set(0, JSON.getNodeFactory().textNode("synthetic-wrong-reviewed-scope"));
          ModulePublicationReference changedBindingReference =
              installRehashedV11SemanticState(
                  freshModules, reopened, publication, bindingTamperedState, "binding-changed");
          assertThat(freshModules.reopen(changedBindingReference).receipt().payloadArtifacts())
              .hasSize(5);
          OntologyArtifactReader bindingTamperReader =
              new OntologyArtifactReader(freshModules, noStepReads, freshModules);
          assertThatThrownBy(
                  () ->
                      invoke(
                          reopenSemanticHandoff, bindingTamperReader, changedBindingReference))
              .isInstanceOf(RuntimeException.class);
        }

        OntologyScopedSecondLayerPublicationIntegrationTest.ConfiguredV34Result configuredV34 =
            assertNormalDeriveCliUsesTheFinishedV11Owner(
                fixture,
                sourceInputs,
                publication,
                outputPolicies,
                storeRoot,
                initialFreeze.journalDirectory(),
                sourcePreparationPolicy,
                initialFreeze);
        JsonNode configuredCatalog = configuredV34.v29Catalog();
        JsonNode objects = configuredCatalog.at("/derivedView/effectiveCatalog/objects");
        assertThat(objects.isArray()).isTrue();
        assertThat(objects.size()).isPositive();
        String selectedRecord = objects.get(0).path("id").asText();
        assertThat(selectedRecord).isNotBlank();
        JsonNode sourceUnits = configuredV34.v29Input().path("sourceUnits");
        assertThat(sourceUnits.isArray()).isTrue();
        assertThat(sourceUnits.size()).isPositive();
        JsonNode selectedSource = sourceUnits.get(0);
        assertThat(selectedSource.path("id").asText()).isNotBlank();
        String configuredV37Run = OntologyConfiguredScopedLiveV37Fixture.verifyReadOnly(
            initialFreeze,
            fixture.workspace().resolve("configured-v37-read-only"),
            publication.checkpoint(),
            configuredV34.v29Output().catalogCheckpoint(),
            configuredV34.v29CatalogSha256(),
            configuredCatalog,
            selectedRecord,
            selectedSource,
            configuredV34.sourceBasisSha256());
        assertThat(configuredV37Run).startsWith("analysis-run:");
      }
    }
  }

  @Test
  void publishesAndFreshlyReopensTheVerifiedDerivedViewWithV7Schemas() throws Exception {
    try (PhysicalFixture fixture = physicalFixture()) {
      SourceReviewFiles files = writeFiniteSourceReviewRecipe(fixture);
      Object verified =
          callOpen(
              importOpenMethod(),
              fixture,
              files.recipePath(),
              sha256(Files.readAllBytes(files.recipePath())),
              emptyJobStore(fixture, "publish-review"));
      ObjectNode expectedView = deriveView(verified);

      var reopenedParent =
          fixture
              .checkpointReader()
              .reopenScopedCatalog(fixture.parentCheckpoint(), fixture.basis());
      OntologyRefinementInput input =
          OntologyRefinementInput.readScopedCatalog(
              reopenedParent, fixture.scope(), fixture.budget());
      CanonicalArtifactPolicyRegistry inputPolicies =
          OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
      CanonicalModuleArtifactStore inputModules =
          OntologyP09StorageFixture.moduleStore(fixture.parentHandle(), inputPolicies);
      CanonicalAnalysisStepArtifactStore inputSteps =
          OntologyP09StorageFixture.stepStore(fixture.parentHandle(), inputPolicies);
      CanonicalArtifactPolicyRegistry outputPolicies =
          OntologyP09StorageFixture.policiesWithScopedStep07V4AndBusinessViewV7();
      assertThat(
              outputPolicies
                  .resolve(
                      new ArtifactPolicyKey(
                          "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT", "ontology-refinement-log-v3"))
                  .publicContentExposure())
          .isEqualTo(PublicContentExposure.METADATA_ONLY);
      assertThat(
              outputPolicies
                  .resolve(
                      new ArtifactPolicyKey(
                          "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
                          "ontology-refinement-source-map-v3"))
                  .publicContentExposure())
          .isEqualTo(PublicContentExposure.METADATA_ONLY);
      CanonicalModuleArtifactStore outputModules =
          OntologyP09StorageFixture.moduleStore(fixture.parentHandle(), outputPolicies);
      CanonicalAnalysisStepArtifactStore outputSteps =
          OntologyP09StorageFixture.stepStore(fixture.parentHandle(), outputPolicies);
      ArtifactControls outputControls = OntologyP09StorageFixture.controls(outputPolicies);
      OntologyCatalogPublisher publisher =
          new OntologyCatalogPublisher(inputModules, inputSteps, outputModules, outputControls);

      Method publish =
          OntologyCatalogPublisher.class.getMethod(
              "publishBusinessView",
              AnalysisRunId.class,
              ArtifactControls.class,
              OntologyRefinementInput.class,
              OntologyBusinessViewImport.VerifiedBusinessView.class,
              boolean.class,
              boolean.class);
      SourceReviewFiles privatePathFiles =
          writeFiniteSourceReviewRecipe(fixture, "-private-path", true);
      Object privatePathVerified =
          callOpen(
              importOpenMethod(),
              fixture,
              privatePathFiles.recipePath(),
              sha256(Files.readAllBytes(privatePathFiles.recipePath())),
              emptyJobStore(fixture, "publish-private-path"));
      String privatePath =
          privatePathFiles.originalAnswer().at(metricPointer(0) + "/privatePath").asText();
      assertThat(
              deriveView(privatePathVerified)
                  .at("/effectiveCatalog" + metricPointer(0) + "/privatePath")
                  .asText())
          .isEqualTo(privatePath);
      assertThatThrownBy(
              () ->
                  invoke(
                      publish,
                      publisher,
                      runId("business-view-v7-private-field"),
                      outputControls,
                      input,
                      privatePathVerified,
                      true,
                      true))
          .as("public v7 catalogs must reject unclassified private record fields")
          .isInstanceOf(IllegalArgumentException.class);

      OntologyRefinementInput mismatchedBudgetInput =
          OntologyRefinementInput.readScopedCatalog(
              reopenedParent,
              fixture.scope(),
              new OntologyRefinementInput.Budget("different-view-budget", 1, 1, 0));
      assertThatThrownBy(
              () ->
                  invoke(
                      publish,
                      publisher,
                      runId("business-view-v7-budget-mismatch"),
                      outputControls,
                      mismatchedBudgetInput,
                      verified,
                      true,
                      true))
          .as("a verified view must retain and enforce the exact import budget binding")
          .isInstanceOf(IllegalArgumentException.class);

      AnalysisRunId outputRunId = runId("business-view-v7-publication");
      OntologyPublication publication =
          (OntologyPublication)
              invoke(publish, publisher, outputRunId, outputControls, input, verified, true, true);

      var installed = outputModules.reopen(publication.checkpoint());
      assertThat(installed.receipt().moduleVersion()).isEqualTo("v7");
      assertThat(publication.admission().at("/states/formallyAdmitted").asText())
          .isEqualTo("WITHHELD");
      List<ArtifactReference> expectedUpstream =
          reopenedParent.verifiedCheckpointReceipt().payloadArtifacts().stream()
              .map(
                  descriptor -> new ArtifactReference(descriptor.artifactId(), descriptor.sha256()))
              .toList();
      assertThat(installed.receipt().upstreamArtifacts())
          .containsExactlyInAnyOrderElementsOf(expectedUpstream);
      assertThat(publication.coverage().at("/counts/rawArtifacts").asInt())
          .isEqualTo(input.toJson().path("rawArtifacts").size());
      assertThat(installed.receipt().payloadArtifacts())
          .extracting(descriptor -> descriptor.fileName() + ":" + descriptor.schemaVersion())
          .containsExactlyInAnyOrder(
              "ontology-catalog.json:ontology-refinement-catalog-v3",
              "ontology-refinement.jsonl:ontology-refinement-log-v3",
              "ontology-coverage.json:ontology-refinement-coverage-v3",
              "ontology-source-map.jsonl:ontology-refinement-source-map-v3",
              "ontology-admission.json:ontology-refinement-admission-v3");

      OntologyArtifactReader freshReader =
          new OntologyArtifactReader(outputModules, inputSteps, inputModules);
      Object lineage = reopenBusinessViewLineage(freshReader, publication.checkpoint());
      assertThat(Modifier.isFinal(lineage.getClass().getModifiers())).isTrue();
      assertThat(lineage.getClass().getConstructors()).isEmpty();
      assertThat(invokeLineageAccessor(lineage, "checkpoint"))
          .isEqualTo(publication.checkpoint());
      ObjectNode lineageDerived =
          (ObjectNode) invokeLineageAccessor(lineage, "derivedView");
      ObjectNode lineagePlan =
          (ObjectNode) invokeLineageAccessor(lineage, "reviewedViewPlan");
      assertThat(lineageDerived).isEqualTo(expectedView);
      assertThat(lineagePlan).isEqualTo(files.plan());
      lineageDerived.put("testOnlyMutation", true);
      lineagePlan.put("testOnlyMutation", true);
      assertThat(invokeLineageAccessor(lineage, "derivedView")).isEqualTo(expectedView);
      assertThat(invokeLineageAccessor(lineage, "reviewedViewPlan")).isEqualTo(files.plan());

      ModulePublicationReference missingLineage =
          installV7WithSourceMapMutation(
              outputModules,
              installed,
              "missing-lineage",
              rows -> {
                ObjectNode row = businessViewLineageRow(rows);
                row.put("ref", "business-view:missing-lineage");
                row.put("verificationState", "UNVERIFIED");
              });
      assertThatThrownBy(() -> reopenBusinessViewLineage(freshReader, missingLineage))
          .isInstanceOf(RuntimeException.class);

      ModulePublicationReference duplicateLineage =
          installV7WithSourceMapMutation(
              outputModules,
              installed,
              "duplicate-lineage",
              rows -> rows.add(businessViewLineageRow(rows).deepCopy()));
      assertThatThrownBy(() -> reopenBusinessViewLineage(freshReader, duplicateLineage))
          .isInstanceOf(RuntimeException.class);

      ModulePublicationReference mismatchedLineage =
          installV7WithSourceMapMutation(
              outputModules,
              installed,
              "mismatched-lineage",
              rows -> {
                ObjectNode row = businessViewLineageRow(rows);
                ((ObjectNode) row.path("value").path("internalDerived"))
                    .put("testOnlyLineageMutation", true);
                row.put(
                    "valueSha256",
                    sha256(CANONICAL.encodeCanonical(row.path("value")).copyToByteArray()));
              });
      assertThatThrownBy(() -> reopenBusinessViewLineage(freshReader, mismatchedLineage))
          .isInstanceOf(RuntimeException.class);

      Method reopenBusinessView =
          OntologyArtifactReader.class.getMethod(
              "reopenBusinessView", ModulePublicationReference.class);
      ObjectNode reopenedView =
          (ObjectNode) invoke(reopenBusinessView, freshReader, publication.checkpoint());
      assertThat(reopenedView).isEqualTo(expectedView);
      assertThat(reopenedView.path("schemaVersion").asText()).isEqualTo("ontology-derived-view-v1");
      assertThat(reopenedView.path("memberEvidence")).hasSize(2);
      assertThat(
              reopenedView
                  .at("/effectiveCatalog/data/normalizedRecords/metrics/0/meaning")
                  .isNull())
          .isTrue();
      for (int index = 0; index < 2; index++) {
        JsonNode member = reopenedView.path("memberEvidence").get(index);
        assertThat(member.path("sourceReviewedRecord"))
            .isEqualTo(files.originalAnswer().at(metricPointer(index)));
        assertThat(member.path("review")).isEqualTo(files.review().at("/quarantines/" + index));
        assertThat(member.path("evidence"))
            .isEqualTo(files.plan().at("/operations/" + index + "/evidence/0"));
      }

      ArtifactView publicCatalog =
          freshReader.read(
              outputRunId,
              publication.checkpoint(),
              BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
              16_000_000);
      assertThat(publicCatalog.schemaVersion()).isEqualTo("ontology-refinement-catalog-v3");
      assertPublicCatalogHasSafeLineage(publicCatalog.contentUtf8(), files, fixture.basis());
      assertThatThrownBy(
              () ->
                  freshReader.read(
                      outputRunId,
                      publication.checkpoint(),
                      BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP,
                      16_000_000))
          .as("the private v7 source map is not a public artifact body")
          .isInstanceOf(IllegalArgumentException.class);
      ArtifactView publicHtml =
          freshReader.read(
              outputRunId,
              publication.checkpoint(),
              BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML,
              16_000_000);
      assertThat(publicHtml.schemaVersion()).isEqualTo("ontology-view-html-v1");
      assertThat(publicHtml.contentUtf8()).startsWith("<!doctype html>");
      assertPublicHtmlUsesOnlyCurrentClaims(publicHtml.contentUtf8(), files, fixture.basis());

      ArtifactView publicMarkdown =
          freshReader.read(
              outputRunId,
              publication.checkpoint(),
              BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN,
              16_000_000);
      assertThat(publicMarkdown.schemaVersion()).isEqualTo("ontology-view-markdown-v1");
      assertThat(publicMarkdown.mediaType()).isEqualTo("text/markdown");
      assertPublicMarkdownUsesOnlyCurrentClaims(
          publicMarkdown.contentUtf8(), files, fixture.basis());
    }
  }

  private static void assertPublicCatalogHasSafeLineage(
      String publicContent, SourceReviewFiles files, SelectedSourceBasis basis) throws Exception {
    JsonNode catalog = JSON.readTree(publicContent);
    JsonNode derivedView = catalog.path("derivedView");
    assertThat(catalog.path("sourceBasis").path("preparedSource").path("sourceVersionId").asText())
        .isEqualTo(basis.preparedSource().sourceVersionId().value());
    assertThat(derivedView.path("effectiveCatalog").at(metricPointer(0) + "/meaning").isNull())
        .isTrue();
    JsonNode publicMembers = derivedView.path("memberEvidence");
    assertThat(publicMembers.findValuesAsText("authority"))
        .containsExactly("FINITE_SOURCE_REVIEW", "FINITE_SOURCE_REVIEW");
    for (JsonNode member : publicMembers) {
      assertThat(member.has("sourceReviewedRecord")).isFalse();
      assertThat(member.has("review")).isFalse();
      assertThat(member.has("rawRecord")).isFalse();
    }
    assertNoPrivateEvidencePaths(publicContent, files);
    assertThat(publicContent)
        .doesNotContain("APPROVED_NAMED_CONFLICT_ISOLATION_NOT_FORMULA_ACCEPTANCE");
  }

  private static void assertPublicHtmlUsesOnlyCurrentClaims(
      String html, SourceReviewFiles files, SelectedSourceBasis basis) throws Exception {
    String marker = "<script id=\"business-view-data\" type=\"application/json\">";
    int dataStart = html.indexOf(marker);
    int dataEnd = html.indexOf("</script>", dataStart + marker.length());
    assertThat(dataStart).isGreaterThanOrEqualTo(0);
    assertThat(dataEnd).isGreaterThan(dataStart);
    JsonNode renderedData = JSON.readTree(html.substring(dataStart + marker.length(), dataEnd));
    JsonNode currentMetrics = renderedData.path("normalizedRecords").path("metrics");
    assertThat(currentMetrics).hasSize(2);
    for (JsonNode currentMetric : currentMetrics) {
      assertThat(currentMetric.path("meaning").asText())
          .doesNotContain(
              files.originalAnswer().at(metricPointer(0) + "/meaning").asText(),
              files.originalAnswer().at(metricPointer(1) + "/meaning").asText());
    }
    assertThat(html).contains(basis.snapshotId().value());
    assertNoPrivateEvidencePaths(html, files);
    assertThat(html).doesNotContain("APPROVED_NAMED_CONFLICT_ISOLATION_NOT_FORMULA_ACCEPTANCE");
  }

  private static void assertPublicMarkdownUsesOnlyCurrentClaims(
      String markdown, SourceReviewFiles files, SelectedSourceBasis basis) {
    assertThat(markdown)
        .contains(
            "metric-remaining-amount",
            "metric-remaining-time",
            "FINITE_SOURCE_REVIEW",
            basis.snapshotId().value())
        .doesNotContain(
            files.originalAnswer().at(metricPointer(0) + "/meaning").asText(),
            files.originalAnswer().at(metricPointer(1) + "/meaning").asText(),
            "APPROVED_NAMED_CONFLICT_ISOLATION_NOT_FORMULA_ACCEPTANCE");
    assertNoPrivateEvidencePaths(markdown, files);
  }

  private static void assertNoPrivateEvidencePaths(String publicContent, SourceReviewFiles files) {
    for (Path privatePath : List.of(files.originalPath(), files.reviewPath(), files.planPath())) {
      assertThat(publicContent)
          .as("public business-view output must not expose a private evidence path")
          .doesNotContain(relativeToModule(privatePath));
    }
  }

  @Test
  void opensScriptedProviderResultFromConfiguredStoreAndRejectsReplacedSavedAnswer()
      throws Exception {
    Method open = importOpenMethod();
    try (PhysicalFixture fixture = physicalFixture()) {
      SavedJobFiles files = writePersistedJobRecipe(fixture);
      Object verified =
          callOpen(
              open,
              fixture,
              files.recipeFiles().recipePath(),
              sha256(Files.readAllBytes(files.recipeFiles().recipePath())),
              files.store());

      assertThat(verified).isNotNull();
      assertThat(verified.getClass().getName()).isEqualTo(HANDLE);
      assertThat(files.provider().calls()).isEqualTo(1);
      assertThat(files.store().readOntologyOutcome("build-tiny-service-view")).isPresent();
      assertThat(files.store().readOntologyRaw("build-tiny-service-view")).isPresent();

      ObjectNode changedRaw = (ObjectNode) files.response().deepCopy();
      ((ObjectNode) changedRaw.at("/objects/0/properties/0"))
          .put("meaning", "Changed after the scripted result was persisted.");
      Files.write(files.responsePath(), JSON.writeValueAsBytes(changedRaw));
      ObjectNode changedRecipe = files.recipeFiles().recipe().deepCopy();
      ObjectNode entry = (ObjectNode) changedRecipe.path("recordEvidence").get(0);
      ((ObjectNode) entry.path("response"))
          .put("sha256", sha256(Files.readAllBytes(files.responsePath())));
      ((ObjectNode) entry.path("rawRecord"))
          .put("sha256", sha256(Files.readAllBytes(files.responsePath())));
      writeCanonical(files.recipeFiles().recipePath(), changedRecipe);

      assertThatThrownBy(
              () ->
                  callOpen(
                      open,
                      fixture,
                      files.recipeFiles().recipePath(),
                      sha256(Files.readAllBytes(files.recipeFiles().recipePath())),
                      files.store()))
          .as(
              "updated caller hashes cannot replace the exact answer saved by the configured job store")
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  private PhysicalFixture physicalFixture() throws Exception {
    return physicalFixture(null);
  }

  private PhysicalFixture physicalFixture(Path sharedFixtureRoot) throws Exception {
    Path moduleRoot = Path.of("").toAbsolutePath().normalize();
    Path workspace =
        Files.createDirectories(
            moduleRoot
                .resolve(".workspace/business-view-production-migration-20261028")
                .resolve("import-fixture-" + UUID.randomUUID()));

    Path sourceFixtureRoot = sharedFixtureRoot == null
        ? temporaryDirectory.resolve("prepared-source")
        : sharedFixtureRoot;
    String sourceFixtureLabel = sharedFixtureRoot == null ? "tiny-service-source" : "run";
    VerifiedSourceFileActivationRangeR0Fixture.PublishedSource publishedSource =
        VerifiedSourceFileActivationRangeR0Fixture.publish(
            sourceFixtureRoot,
            sourceFixtureLabel,
            "<project><modelVersion>4.0.0</modelVersion></project>\n",
            "tiny-source-report",
            Map.of(
                SOURCE_PATH,
                SOURCE_TEXT,
                "src/main/resources/fixture/service.xml",
                "<service name=\"record-1\"/>\n",
                "web/ServicePanel.vue",
                "<template><section>Service records</section></template>\n"));

    RunStoreHandle sourceHandle = RunStoreBootstrap.open(publishedSource.storeRoot());
    CanonicalArtifactPolicyRegistry sourcePolicies = publishedSource.policies();
    CanonicalModuleArtifactStore sourceModules =
        new FileSystemCanonicalModuleArtifactStore(
            sourceHandle,
            CANONICAL,
            sourcePolicies,
            new ArtifactStoreLimits(16, 1_000_000, 2_000_000, 16));
    CanonicalAnalysisStepArtifactStore sourceSteps =
        new FileSystemCanonicalAnalysisStepArtifactStore(
            sourceHandle,
            CANONICAL,
            sourcePolicies,
            new ArtifactStoreLimits(16, 1_000_000, 2_000_000, 16));
    PreparedSourceArchive archive = new PreparedSourceArchive(publishedSource.archiveRoot());
    SourcePreparationReader preparations =
        new SourcePreparationReader(sourceModules, sourceSteps, archive);
    SavedSourcePreparation saved = preparations.reopen(publishedSource.reportReference());
    SelectedSourceBasis basis = SelectedSourceBasisProjector.fromPrepared(saved);
    PreparedVerifiedSourceTextReader sourceReader =
        new PreparedVerifiedSourceTextReader(preparations, archive);
    VerifiedSourceTextSet sourceTexts =
        sourceReader.reopen(
            new VerifiedSourceInventoryReference(publishedSource.reportReference()));
    VerifiedSourceTextDocument sourceDocument =
        sourceTexts.documents().stream()
            .filter(document -> SOURCE_PATH.equals(document.path()))
            .findFirst()
            .orElseThrow();

    Path parentStoreRoot = sharedFixtureRoot == null
        ? temporaryDirectory.resolve("scoped-parent-store")
        : publishedSource.storeRoot();
    Files.createDirectories(parentStoreRoot);
    RunStoreHandle parentHandle = sharedFixtureRoot == null
        ? RunStoreBootstrap.openForTest(parentStoreRoot)
        : RunStoreBootstrap.open(parentStoreRoot);
    CanonicalArtifactPolicyRegistry parentPolicies =
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4();
    CanonicalModuleArtifactStore parentModules =
        OntologyP09StorageFixture.moduleStore(parentHandle, parentPolicies);
    CanonicalAnalysisStepArtifactStore parentSteps =
        OntologyP09StorageFixture.stepStore(parentHandle, parentPolicies);
    ArtifactControls controls = OntologyP09StorageFixture.controls(parentPolicies);
    Path parentRoot = Files.createDirectories(temporaryDirectory.resolve("scoped-parent"));
    Path journal = Files.createDirectories(parentRoot.resolve("journal"));
    OntologyP09StorageFixture.Step05 step05 =
        OntologyP09StorageFixture.frozenStep05(
            parentModules, parentSteps, controls, parentPolicies, basis);
    OntologyScopedReferencePersistenceTest.ScopedCase scoped =
        OntologyScopedReferencePersistenceTest.prepareActualSourceSelectionLocalStage(
            parentRoot, journal, parentModules, parentSteps, controls, parentPolicies, step05);

    OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
    List<OntologyRunInputs.PrerequisiteRun> prerequisites =
        List.of(OntologyScopedReferencePersistenceTest.prerequisiteRun(scoped));
    OntologyRunInputs runInputs =
        new OntologyRunInputs(
            OntologyRunInputs.Operation.CATALOG,
            new OntologyMaterialInput(
                step05.stepReference(),
                step05.stepReference().address().runId(),
                basis,
                controls,
                EntryEvidenceContract.ENTRY_SCHEMA),
            null,
            null,
            profile,
            scoped.manifest().oldManifestFingerprint(),
            Set.copyOf(scoped.finalTaskRefs()),
            null,
            OntologyT09T11Fixture.modelConfigurationRef(),
            new OntologyRunInputs.ScopedSelection(
                "FRONTEND_REGISTERED",
                sha256(CANONICAL.encodeCanonical(scoped.selection().receipt()).copyToByteArray()),
                OntologyUseKind.REFERENCE,
                prerequisites));
    var queued =
        RunStoreBootstrap.queueAnalysisRun(
            parentHandle, AnalysisRunRequest.ontology(runInputs, basis));
    Map<String, PreparedOntologyUseRequest> preparedReferences =
        OntologyScopedReferencePersistenceTest.prepareReferences(scoped, profile, prerequisites);
    Map<String, OntologyUsePrerequisites> prerequisitesByTask = new LinkedHashMap<>();
    for (String taskRef : preparedReferences.keySet()) {
      prerequisitesByTask.put(
          taskRef, OntologyScopedReferencePersistenceTest.prerequisitesFor(scoped, taskRef));
    }
    Path referenceJournal = Files.createDirectories(journal.resolve("reference-v4"));
    OntologyUseRoundResultSet referenceResults =
        new OntologyTaskExecutor(
                OntologyUsePersistenceP09Test.config(
                    referenceJournal,
                    new OntologyScopedReferencePersistenceTest.ReferenceProvider(
                        preparedReferences),
                    runId("business-view-import-reference"),
                    profile))
            .executeUses(new ArrayList<>(preparedReferences.values()), "ontologyEntryPair");
    ModulePublicationReference parentCheckpoint =
        new OntologyCatalogPublisher(parentModules, parentSteps, parentModules, controls)
            .publishScopedCatalog(
                queued.runId(),
                controls,
                step05.stepReference(),
                basis,
                scoped.manifest(),
                scoped.scenario().fixture().corpus(),
                scoped.scenario().fixture().materials(),
                referenceResults,
                scoped.selection(),
                List.of(),
                scoped.finalTaskRefs(),
                OntologyUseKind.REFERENCE,
                profile,
                preparedReferences,
                prerequisitesByTask,
                prerequisites)
            .checkpoint();
    OntologyCheckpointReader checkpointReader =
        new OntologyCheckpointReader(parentModules, parentSteps);
    checkpointReader.reopenScopedCatalog(parentCheckpoint, basis);

    List<String> parentTaskRefs = scoped.finalTaskRefs();
    OntologyRefinementInput.Scope scope =
        new OntologyRefinementInput.Scope("tiny-import-scope", parentTaskRefs);
    OntologyRefinementInput.Budget budget =
        new OntologyRefinementInput.Budget("tiny-import-zero-read", 1, 1, 0);
    String parentTaskRef = scoped.localTaskRefs().get(0);
    UseTaskManifest.Task parentTask = scoped.manifest().task(parentTaskRef);
    String parentUseRef = parentTask.useRefs().get(0);
    PreparedOntologyUseRequest parentPrepared = scoped.localPrepared().get(parentTaskRef);
    Path parentRequestPath = workspace.resolve("parent-use-request.json");
    Path parentSourceMapPath = workspace.resolve("parent-use-source-map.json");
    writeCanonical(parentRequestPath, modelRequestNode(parentPrepared.request()));
    writeCanonical(parentSourceMapPath, parentPrepared.packet().sourceMap());

    return new PhysicalFixture(
        workspace,
        sourceHandle,
        parentHandle,
        publishedSource,
        sourceReader,
        basis,
        sourceTexts,
        sourceDocument,
        parentCheckpoint,
        checkpointReader,
        scope,
        budget,
        parentTaskRef,
        parentUseRef,
        parentRequestPath,
        parentSourceMapPath,
        step05,
        runInputs);
  }

  private RecipeFiles writeRecipe(PhysicalFixture fixture) throws Exception {
    ObjectNode schema = responseSchema();
    ObjectNode request = JSON.createObjectNode();
    request.put("taskId", "build-tiny-service-view");
    request.put("taskKind", "BUSINESS_VIEW_BUILD");
    request.put("systemInstructions", "Read only the supplied synthetic service material.");
    request.put("maxOutputBytes", 32_768);
    request.put("timeoutSeconds", 30);
    request.put("model", "scripted-fixture");
    request.put("reasoningEffort", "minimal");
    request.put("launcher", "fixture");
    request.put("codexHome", "fixture");
    ObjectNode input = request.putObject("input");
    input.put("packingVersion", "business-view-readable-packing-v1");
    input
        .putArray("sources")
        .addObject()
        .put("sourceKey", "s1")
        .put("language", "JAVA")
        .put("text", SOURCE_TEXT);
    input.putObject("content").putArray("definitions");
    request.set("schema", schema.deepCopy());

    ObjectNode response = JSON.createObjectNode();
    ObjectNode document =
        response
            .putArray("objects")
            .addObject()
            .put("key", "service-document")
            .put("kind", "DOCUMENT")
            .put("name", "Service record");
    document
        .putArray("properties")
        .addObject()
        .put("key", "duration")
        .put("kind", "properties")
        .put("businessName", "Duration")
        .put("meaning", "Elapsed service time recorded for one service record.");
    response.putArray("relations");

    ObjectNode priorCatalog = JSON.createObjectNode();
    priorCatalog
        .putArray("records")
        .addObject()
        .put("id", "service-duration")
        .put("kind", "properties")
        .put("name", "Duration")
        .put("meaning", "Elapsed service time recorded for one service record.")
        .putArray("owners")
        .add("service-document");
    ObjectNode priorView =
        JSON.createObjectNode().put("schemaVersion", "ontology-business-view-baseline-v1");
    priorView.set("effectiveCatalog", priorCatalog.deepCopy());
    priorView.putArray("aliases");
    priorView.putArray("memberEvidence");
    priorView.putArray("issues");
    priorView.putArray("dispositions");
    ObjectNode priorPayload =
        JSON.createObjectNode().put("schemaVersion", "ontology-business-view-payload-v1");
    priorPayload.set("effectiveCatalog", priorCatalog.deepCopy());

    String requestRelative = "actual-request.json";
    String responseRelative = "response.json";
    String sourceMapRelative = "private-source-map.json";
    String facetRelative = "review-context.json";
    String priorViewRelative = "prior-view.json";
    String priorPayloadRelative = "prior-payload.json";
    String planRelative = "reviewed-view-plan.json";
    Path requestPath = fixture.workspace().resolve(requestRelative);
    Path responsePath = fixture.workspace().resolve(responseRelative);
    Path sourceMapPath = fixture.workspace().resolve(sourceMapRelative);
    Path facetPath = fixture.workspace().resolve(facetRelative);
    Path priorViewPath = fixture.workspace().resolve(priorViewRelative);
    Path priorPayloadPath = fixture.workspace().resolve(priorPayloadRelative);
    Path planPath = fixture.workspace().resolve(planRelative);
    writeCanonical(requestPath, request);
    writeCanonical(responsePath, response);
    writeCanonical(priorViewPath, priorView);
    writeCanonical(priorPayloadPath, priorPayload);
    ObjectNode plan =
        JSON.createObjectNode().put("schemaVersion", "ontology-reviewed-view-plan-v1");
    plan.putArray("operations");
    writeCanonical(planPath, plan);

    String textSha = sha256(SOURCE_TEXT.getBytes(StandardCharsets.UTF_8));
    ObjectNode sourceMap = sourceMap(fixture, requestRelative, sourceMapRelative, textSha);
    writeCanonical(sourceMapPath, sourceMap);
    ObjectNode facetFile =
        JSON.createObjectNode().put("schemaVersion", "ontology-review-context-v1");
    ObjectNode facet =
        facetFile
            .putArray("facets")
            .addObject()
            .put("kind", "properties")
            .put("recordRef", "service-duration")
            .put("status", "VERIFIED")
            .put("originalAssessment", "VERIFIED")
            .put("confirmedError", false);
    facet.putArray("ownerRefs").add("service-document");
    facet.putArray("effectiveOwnerRefs").add("service-document");
    facet.putObject("missingEvidence").put("required", false).put("classification", "NONE");
    facet.putObject("historicalCitation").put("present", false).putNull("status");
    writeCanonical(facetPath, facetFile);

    ObjectNode recipe = JSON.createObjectNode();
    recipe.put("schemaVersion", "ontology-business-view-import-recipe-v1");
    recipe.set("sourceBasis", OntologyPublicationSupport.metadataNode(fixture.basis()));
    recipe.set(
        "parentCheckpoint", OntologyPublicationSupport.metadataNode(fixture.parentCheckpoint()));
    ObjectNode wireScope = recipe.putObject("scope");
    wireScope.put("fingerprint", fixture.scope().fingerprint());
    ArrayNode refs = wireScope.putArray("taskRefs");
    fixture.scope().taskRefs().forEach(refs::add);
    recipe.set("scope", wireScope);
    recipe.set("priorView", fileRef(priorViewPath));
    recipe.set("priorPayload", fileRef(priorPayloadPath));
    recipe.set("reviewedViewPlan", fileRef(planPath));
    ObjectNode item = recipe.putArray("recordEvidence").addObject();
    item.put("kind", "properties");
    item.put("id", "service-duration");
    item.set("request", fileRef(requestPath));
    item.set("response", fileRef(responsePath));
    item.set("sourceMap", fileRef(sourceMapPath));
    item.put("schemaSha256", sha256(CANONICAL.encodeCanonical(schema).copyToByteArray()));
    item.put("recordPointer", "/objects/0/properties/0");
    item.put("originalKey", "duration");
    item.put("normalizedKey", "service-duration");
    item.put("projectionPointer", "/records/0");
    ObjectNode raw = item.putObject("rawRecord");
    raw.put("path", relativeToModule(responsePath));
    raw.put("sha256", sha256(Files.readAllBytes(responsePath)));
    raw.put("pointer", "/objects/0/properties/0");
    ObjectNode facetRef = item.putObject("facet");
    facetRef.put("path", relativeToModule(facetPath));
    facetRef.put("sha256", sha256(Files.readAllBytes(facetPath)));
    facetRef.put("pointer", "/facets/0");
    ObjectNode witness = item.putArray("witnesses").addObject();
    witness.put("key", "service-duration-source");
    witness.put("sourceRelativePath", SOURCE_PATH);
    witness.put("fileSHA", fixture.sourceDocument().sha256().value());
    witness.put("textSHA", textSha);
    witness.put("startLine", 1);
    witness.put("endLine", 4);

    Path recipePath = fixture.workspace().resolve("import-recipe.json");
    writeCanonical(recipePath, recipe);
    return new RecipeFiles(fixture.workspace(), recipePath, recipe, sourceMap);
  }

  private SavedJobFiles writePersistedJobRecipe(PhysicalFixture fixture) throws Exception {
    RecipeFiles base = writeRecipe(fixture);
    Path requestPath = fixture.workspace().resolve("actual-request.json");
    Path responsePath = fixture.workspace().resolve("response.json");
    ObjectNode requestWire = (ObjectNode) JSON.readTree(Files.readAllBytes(requestPath));
    ObjectNode input = (ObjectNode) requestWire.path("input").deepCopy();
    input.put("taskKey", "build-tiny-service-view");
    input.put("kind", "BUILD");
    ObjectNode schema = (ObjectNode) requestWire.path("schema").deepCopy();
    byte[] responseBytes = Files.readAllBytes(responsePath);
    ObjectNode response = (ObjectNode) JSON.readTree(responseBytes);
    StructuredModelRequest request =
        new StructuredModelRequest(
            "build-tiny-service-view",
            "BUILD",
            "Read only the supplied synthetic service material.",
            CANONICAL.encodeCanonical(input),
            CANONICAL.encodeCanonical(schema),
            32_768);
    ObjectNode task = JSON.createObjectNode();
    task.put("taskKey", request.taskId());
    task.put("kind", request.taskKind());
    task.putArray("scopeTaskRefs").add("ontology-use-local-canonical-l");
    ObjectNode modelConfiguration = task.putObject("modelConfiguration");
    modelConfiguration.put("model", "scripted-fixture");
    modelConfiguration.put("reasoningEffort", "minimal");
    modelConfiguration.put("serviceTier", "default");
    modelConfiguration.put("fastMode", false);
    ObjectNode preparedSourceMap = base.sourceMap().deepCopy();
    preparedSourceMap.set("refinementTask", task);
    PreparedRead prepared =
        new PreparedRead(request, input, schema, preparedSourceMap, request.presentedUtf8Bytes());
    OntologyRefinementInput.Scope modelScope =
        new OntologyRefinementInput.Scope(
            "tiny-scripted-job-scope", List.of("ontology-use-local-canonical-l"));
    OntologyRefinementInput.Budget modelBudget =
        new OntologyRefinementInput.Budget("tiny-scripted-job-plan", 1, 1, 0);
    OntologyRefinementInput inputRoot =
        readCanonicalInput(base.sourceMap(), modelScope, modelBudget);
    AnalysisRunId run = runId("business-view-import-scripted-job");
    Path journal = Files.createDirectories(fixture.workspace().resolve("scripted-job-journal"));
    PrivateModelJobResultStore jobStore =
        new PrivateModelJobResultStore(journal, run, "ontology-refinement");
    ScriptedBuildProvider provider = new ScriptedBuildProvider(responseBytes);
    OntologyBusinessRefiner refiner =
        new OntologyBusinessRefiner(
            provider, new BoundedModelJobExecutor(1, Map.of("ontology-refinement", 1)), jobStore);
    OntologyRefinementInput.ReadingResult result =
        refiner.execute(inputRoot, List.of(prepared)).get(0);
    if (!result.toJson().path("metadata").path("structureValid").asBoolean()) {
      throw new AssertionError(
          "scripted import response must pass its actual saved request schema");
    }

    writeCanonical(requestPath, modelRequestNode(request));
    StructuredModelRawCapture capture = jobStore.readOntologyRaw(request.taskId()).orElseThrow();
    ObjectNode outcome = jobStore.readOntologyOutcome(request.taskId()).orElseThrow();
    ObjectNode recipe = base.recipe().deepCopy();
    ObjectNode entry = (ObjectNode) recipe.path("recordEvidence").get(0);
    entry.set("request", fileRef(requestPath));
    entry.set("response", fileRef(responsePath));
    ObjectNode rawRef = (ObjectNode) entry.path("rawRecord");
    rawRef.put("sha256", sha256(Files.readAllBytes(responsePath)));
    ObjectNode jobRef = entry.putObject("modelJobResult");
    jobRef.put("sourceKind", "PRIVATE_MODEL_JOB");
    jobRef.put("runId", run.value());
    jobRef.put("phase", jobStore.phase());
    jobRef.put("jobKey", request.taskId());
    jobRef.put("outcomeSha256", sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray()));
    jobRef.put("rawSha256", sha256(capture.capturedUtf8().copyToByteArray()));
    jobRef.put("requestFingerprint", outcome.path("metadata").path("inputFingerprint").asText());
    jobRef.put("responsePointer", "/objects/0/properties/0");
    writeCanonical(base.recipePath(), recipe);
    return new SavedJobFiles(base, jobStore, provider, responsePath, response);
  }

  private static OntologyRefinementInput readCanonicalInput(
      ObjectNode sourceMap,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget)
      throws Exception {
    ObjectNode first;
    try (InputStream input =
        OntologyBusinessViewImportTest.class.getResourceAsStream(
            "/refinement-v1/canonical-base.json")) {
      if (input == null) throw new IOException("missing canonical-base fixture");
      first = (ObjectNode) JSON.readTree(input);
    }
    Method reader =
        OntologyRefinementInput.class.getDeclaredMethod(
            "readCanonicalWire",
            ObjectNode.class,
            List.class,
            ObjectNode.class,
            OntologyRefinementInput.Scope.class,
            OntologyRefinementInput.Budget.class);
    reader.setAccessible(true);
    return (OntologyRefinementInput)
        reader.invoke(null, first, List.of(), sourceMap, scope, budget);
  }

  private SourceReviewFiles writeFiniteSourceReviewRecipe(PhysicalFixture fixture)
      throws Exception {
    return writeFiniteSourceReviewRecipe(fixture, "", false);
  }

  private SourceReviewFiles writeFiniteSourceReviewRecipe(
      PhysicalFixture fixture, String suffix, boolean addUnknownPrivatePath) throws Exception {
    List<String> meanings =
        List.of(
            "The amount difference always requires division by zero.",
            "The time difference always requires division by zero.");
    List<ObjectNode> formulas =
        List.of(
            formula("requested amount - completed amount", "requested-amount", "completed-amount"),
            formula("estimated time - elapsed time", "estimated-time", "elapsed-time"));
    ArrayNode metrics = JSON.createArrayNode();
    for (int index = 0; index < meanings.size(); index++) {
      ObjectNode metric = JSON.createObjectNode();
      metric.put("key", index == 0 ? "metric-remaining-amount" : "metric-remaining-time");
      metric.put("kind", "metrics");
      metric.put("name", index == 0 ? "Remaining amount" : "Remaining time");
      metric.put("meaning", meanings.get(index));
      metric.set("formula", formulas.get(index).deepCopy());
      metric.put("candidateState", "CANDIDATE");
      metric.put("adoptionState", "NOT_ADOPTED");
      metric.put("formalState", "NOT_FORMALLY_ADMITTED");
      metric.put("sourceReviewState", "SOURCE_REVIEWED");
      if (addUnknownPrivatePath) {
        metric.put(
            "privatePath",
            fixture.workspace().resolve("restricted-source-file.java").toAbsolutePath().toString());
      }
      metrics.add(metric);
    }
    ObjectNode originalAnswer = JSON.createObjectNode();
    originalAnswer.putObject("data").putObject("normalizedRecords").set("metrics", metrics);
    Path originalPath =
        fixture.workspace().resolve("source-review-original-answer" + suffix + ".json");
    writeCanonical(originalPath, originalAnswer);
    String responseFingerprint = sha256(Files.readAllBytes(originalPath));

    ObjectNode effectiveCatalog = JSON.createObjectNode();
    effectiveCatalog.set("data", originalAnswer.path("data").deepCopy());
    ObjectNode priorPayload = JSON.createObjectNode();
    priorPayload.set("effectiveCatalog", effectiveCatalog.deepCopy());
    Path priorPayloadPath =
        fixture.workspace().resolve("source-review-prior-payload" + suffix + ".json");
    writeCanonical(priorPayloadPath, priorPayload);
    ObjectNode priorView =
        JSON.createObjectNode().put("schemaVersion", "ontology-business-view-baseline-v1");
    priorView.set("effectiveCatalog", effectiveCatalog.deepCopy());
    Path priorViewPath = fixture.workspace().resolve("source-review-prior-view" + suffix + ".json");
    writeCanonical(priorViewPath, priorView);

    ObjectNode review = JSON.createObjectNode().put("schemaVersion", "ontology-source-review-v1");
    ArrayNode reviewRows = review.putArray("quarantines");
    for (int index = 0; index < meanings.size(); index++) {
      ObjectNode decision = JSON.createObjectNode();
      decision.put("kind", "SUBTRACTION_EXPLANATION_HAS_DIVISION_BOUNDARY");
      decision.put("rawPointer", metricPointer(index) + "/meaning");
      decision.put("before", meanings.get(index));
      decision.set("formula", formulas.get(index).deepCopy());
      decision.put("authority", "APPROVED_NAMED_CONFLICT_ISOLATION_NOT_FORMULA_ACCEPTANCE");
      reviewRows.add(decision);
    }
    Path reviewPath = fixture.workspace().resolve("source-review-decisions" + suffix + ".json");
    writeCanonical(reviewPath, review);

    ObjectNode plan =
        JSON.createObjectNode().put("schemaVersion", "ontology-reviewed-view-plan-v1");
    ArrayNode operations = plan.putArray("operations");
    for (int index = 0; index < meanings.size(); index++) {
      String targetPointer = metricPointer(index);
      ObjectNode target = JSON.createObjectNode();
      target.put("taskRef", fixture.parentTaskRef());
      target.put("category", "metrics");
      target.put("recordPointer", targetPointer);
      target.put("responseFingerprint", responseFingerprint);
      target.put("projectionPointer", targetPointer);
      ObjectNode evidence = JSON.createObjectNode();
      evidence.put("kind", "ORIGINAL_RECORD_FIELD");
      ObjectNode fieldRef = evidence.putObject("record");
      fieldRef.put("path", relativeToModule(originalPath));
      fieldRef.put("sha256", sha256(Files.readAllBytes(originalPath)));
      fieldRef.put("pointer", targetPointer + "/formula");
      evidence.put(
          "valueSha256", sha256(CANONICAL.encodeCanonical(formulas.get(index)).copyToByteArray()));
      ObjectNode operation = JSON.createObjectNode();
      operation.put("kind", "QUARANTINE_MEANING");
      operation.put("authority", "FINITE_SOURCE_REVIEW");
      operation.set("target", target);
      operation.put(
          "beforeSha256",
          sha256(
              CANONICAL
                  .encodeCanonical(JSON.getNodeFactory().textNode(meanings.get(index)))
                  .copyToByteArray()));
      ObjectNode reviewRef = operation.putObject("review");
      reviewRef.put("path", relativeToModule(reviewPath));
      reviewRef.put("sha256", sha256(Files.readAllBytes(reviewPath)));
      reviewRef.put("pointer", "/quarantines/" + index);
      operation.putArray("evidence").add(evidence);
      operation.putNull("definitionRef");
      operations.add(operation);
    }
    Path planPath = fixture.workspace().resolve("source-review-reviewed-plan" + suffix + ".json");
    writeCanonical(planPath, plan);

    ObjectNode recipe = JSON.createObjectNode();
    recipe.put("schemaVersion", "ontology-business-view-import-recipe-v1");
    recipe.set("sourceBasis", OntologyPublicationSupport.metadataNode(fixture.basis()));
    recipe.set(
        "parentCheckpoint", OntologyPublicationSupport.metadataNode(fixture.parentCheckpoint()));
    ObjectNode wireScope = recipe.putObject("scope");
    wireScope.put("fingerprint", fixture.scope().fingerprint());
    ArrayNode scopeRefs = wireScope.putArray("taskRefs");
    fixture.scope().taskRefs().forEach(scopeRefs::add);
    recipe.set("priorView", fileRef(priorViewPath));
    recipe.set("priorPayload", fileRef(priorPayloadPath));
    recipe.set("reviewedViewPlan", fileRef(planPath));
    ArrayNode evidenceRows = recipe.putArray("recordEvidence");
    for (int index = 0; index < meanings.size(); index++) {
      String targetPointer = metricPointer(index);
      ObjectNode entry = evidenceRows.addObject();
      entry.put("sourceKind", "FINITE_SOURCE_REVIEW");
      entry.put("kind", "metrics");
      entry.put("id", index == 0 ? "metric-remaining-amount" : "metric-remaining-time");
      entry.put("taskRef", fixture.parentTaskRef());
      entry.put("recordPointer", targetPointer);
      entry.put("responseFingerprint", responseFingerprint);
      entry.put("projectionPointer", targetPointer);
      ObjectNode originalRef = entry.putObject("originalRecord");
      originalRef.put("path", relativeToModule(originalPath));
      originalRef.put("sha256", sha256(Files.readAllBytes(originalPath)));
      originalRef.put("pointer", targetPointer);
      ObjectNode reviewRecord = entry.putObject("reviewRecord");
      reviewRecord.put("path", relativeToModule(reviewPath));
      reviewRecord.put("sha256", sha256(Files.readAllBytes(reviewPath)));
      reviewRecord.put("pointer", "/quarantines/" + index);
      entry.putArray("witnesses");
    }
    Path recipePath = fixture.workspace().resolve("source-review-import-recipe" + suffix + ".json");
    writeCanonical(recipePath, recipe);
    return new SourceReviewFiles(
        fixture.workspace(),
        recipePath,
        recipe,
        originalAnswer,
        originalPath,
        reviewPath,
        review,
        planPath,
        plan);
  }

  private SourceReviewFiles writeTinyRetainedReviewRecipe(PhysicalFixture fixture)
      throws Exception {
    SourceReviewFiles files = writeFiniteSourceReviewRecipe(fixture, "-tiny-retained", false);
    ObjectNode originalView = JSON.createObjectNode();
    originalView.putArray("objects");
    originalView.putArray("relations");
    originalView.putArray("records");
    originalView.putArray("scopes");
    originalView.putArray("scenarios");
    Path priorViewPath = fixture.workspace().resolve("tiny-retained-h-original-view.json");
    writeCanonical(priorViewPath, originalView);
    ObjectNode priorPayload = JSON.createObjectNode();
    priorPayload.set("data", files.originalAnswer().path("data").deepCopy());
    Path priorPayloadPath = fixture.workspace().resolve("tiny-retained-h-prior-payload.json");
    writeCanonical(priorPayloadPath, priorPayload);

    Path witnessesPath = fixture.workspace().resolve("tiny-retained-source-witnesses.json");
    Path relationGroupsPath = fixture.workspace().resolve("tiny-retained-relation-groups.json");
    Path contentGroupPath = fixture.workspace().resolve("tiny-retained-content-group.json");
    Path recordDispositionsPath =
        fixture.workspace().resolve("tiny-retained-record-dispositions.json");
    Path literalInputsPath = fixture.workspace().resolve("tiny-retained-literal-inputs.json");
    ObjectNode witnesses = JSON.createObjectNode();
    witnesses.putArray("witnesses");
    writeCanonical(witnessesPath, witnesses);
    ObjectNode relationGroups =
        JSON.createObjectNode().put("schemaVersion", "tiny-relation-groups-v1");
    relationGroups.putArray("groups");
    relationGroups.putArray("postContentIdentityGroups");
    writeCanonical(relationGroupsPath, relationGroups);
    ObjectNode contentGroup =
        JSON.createObjectNode()
            .put("schemaVersion", "tiny-content-group-v1")
            .put("decision", "NO_CONTENT_GROUP_REVIEWED");
    contentGroup.putArray("members");
    writeCanonical(contentGroupPath, contentGroup);
    ObjectNode recordDispositions =
        JSON.createObjectNode().put("schemaVersion", "tiny-record-dispositions-v1");
    recordDispositions.putArray("records");
    writeCanonical(recordDispositionsPath, recordDispositions);
    ObjectNode literalInputs =
        JSON.createObjectNode().put("schemaVersion", "tiny-literal-inputs-v1");
    literalInputs.putArray("columns");
    writeCanonical(literalInputsPath, literalInputs);

    ObjectNode operations =
        JSON.createObjectNode().put("schemaVersion", "ontology-reviewed-view-plan-v1");
    ArrayNode operationRows = operations.putArray("operations");
    for (int index = 0; index < 2; index++) {
      operationRows
          .addObject()
          .put("kind", "QUARANTINE_MEANING")
          .put("decisionKey", "meaningDispositions")
          .put("index", index);
    }
    Path operationsPath = fixture.workspace().resolve("tiny-retained-reviewed-operations.json");
    writeCanonical(operationsPath, operations);

    ObjectNode recipe = files.recipe().deepCopy();
    recipe.put("profile", "RETAINED_REVIEWED_VIEW");
    recipe.set("priorView", fileRef(priorViewPath, ""));
    recipe.set("priorPayload", fileRef(priorPayloadPath, ""));
    recipe.set("reviewedViewPlan", fileRef(operationsPath, ""));
    ObjectNode retained = recipe.putObject("retainedEvidence");
    retained.set("run4OriginalReviewedRecords", fileRef(priorViewPath, ""));
    retained.set("sourceWitnesses", fileRef(witnessesPath, ""));
    retained.set("relationGroups", fileRef(relationGroupsPath, ""));
    retained.set("contentGroup", fileRef(contentGroupPath, ""));
    retained.set("recordDispositions", fileRef(recordDispositionsPath, ""));
    retained.set("literalSavedInputs", fileRef(literalInputsPath, ""));
    retained.set("completeStateIndex", fileRef(files.originalPath(), ""));
    retained.putArray("ownerBindings");
    ArrayNode meaningRefs = retained.putArray("meaningDispositions");
    for (int index = 0; index < 2; index++) {
      meaningRefs.add(fileRef(files.reviewPath(), "/quarantines/" + index));
    }
    retained.set("operations", fileRef(operationsPath, ""));
    retained.set("typeViewDecisions", JSON.createObjectNode());

    ArrayNode auxiliary = retained.putArray("auxiliaryEvidence");
    addAuxiliaryEvidence(
        auxiliary, "SENT_REQUEST", fixture.parentTaskRef(), fixture.parentRequestPath(), "");
    addAuxiliaryEvidence(
        auxiliary, "SOURCE_MAP", fixture.parentTaskRef(), fixture.parentSourceMapPath(), "");
    addAuxiliaryEvidence(
        auxiliary, "REVIEW_DECISION", "tiny-source-review", files.reviewPath(), "/quarantines");

    writeCanonical(files.recipePath(), recipe);
    return new SourceReviewFiles(
        files.workspace(),
        files.recipePath(),
        recipe,
        files.originalAnswer(),
        files.originalPath(),
        files.reviewPath(),
        files.review(),
        operationsPath,
        operations);
  }

  private static String metricPointer(int index) {
    return "/data/normalizedRecords/metrics/" + index;
  }

  private static ObjectNode formula(String expression, String firstKey, String secondKey) {
    ObjectNode formula = JSON.createObjectNode();
    formula.put("expression", expression);
    ArrayNode operands = formula.putArray("operands");
    operands.addObject().put("key", firstKey).put("role", "first");
    operands.addObject().put("key", secondKey).put("role", "second");
    return formula;
  }

  private ObjectNode sourceMap(
      PhysicalFixture fixture, String requestRelative, String sourceMapRelative, String textSha) {
    ObjectNode value = JSON.createObjectNode();
    value.put("schemaVersion", "business-view-experiment-v1");
    value.put("taskKey", "build-tiny-service-view");
    ObjectNode scope = value.putObject("scope");
    scope.put("key", "build-tiny-service-view");
    scope.put("name", "Service record facts");
    scope.put("purpose", "Read the supplied service document and its elapsed-time property.");
    scope.put("reason", "Tiny synthetic physical-import fixture.");
    scope.putNull("anchorDefinitionRef");
    scope.putArray("definitionRefs");
    scope.putArray("useRefs").add(fixture.parentUseRef());
    scope.putArray("questions").add("What does one service record measure?");
    value.put("catalogPath", "prior-payload.json");
    value.put("catalogSha256", "0".repeat(64));
    value.putArray("candidates");
    value.putArray("contextDefinitions");
    value.putArray("definitionMetadata");
    value.putArray("facts");
    value.putArray("members");
    value.putArray("sourceFacets");
    value.putArray("originReceipts");

    ObjectNode source = value.putObject("sources").putObject("s1");
    source.put("textSha256", textSha);
    source.put("utf8Bytes", SOURCE_TEXT.getBytes(StandardCharsets.UTF_8).length);
    ObjectNode origin = source.putArray("origins").addObject();
    origin.put("taskKey", fixture.parentTaskRef());
    origin.put("requestPath", relativeToModule(fixture.parentRequestPath()));
    origin.put("sourceKey", "s1");
    origin.put("textSha256", textSha);
    origin.put("provenancePath", relativeToModule(fixture.parentSourceMapPath()));
    origin.put("provenancePointer", "/sources/0");
    ObjectNode address = origin.putArray("addresses").addObject();
    address.put("taskRef", fixture.parentTaskRef());
    address.put("requestPath", relativeToModule(fixture.parentRequestPath()));
    address.put("sourceMapPath", relativeToModule(fixture.parentSourceMapPath()));
    address.put("sourceRef", "S1");
    address.put("blockRef", "part-1");
    address.put("bodyRef", "B1");
    ObjectNode alias = address.putArray("catalogAliases").addObject();
    alias.put("sourceKey", "s1");
    alias.put("sourceRef", "S1");
    alias.put("blockRef", "part-1");
    alias.put("bodyRef", "B1");
    alias.putArray("useRefs").add(fixture.parentUseRef());
    alias.putArray("selectionRefs");
    ObjectNode locations = address.putObject("locations");
    ObjectNode locator = locations.putArray("sourceLocators").addObject();
    locator.put("unitRef", "S1");
    locator.put("originalIdentity", "fixture-service-record-1");
    locator.put("path", SOURCE_PATH);
    locator.putObject("range").put("startOffsetUtf16", 0).put("lengthUtf16", SOURCE_TEXT.length());
    ObjectNode reading = locations.putArray("readingBlocks").addObject();
    reading.put("sourceRef", "S1");
    reading.put("blockRef", "part-1");
    reading.put("bodyRef", "B1");
    reading.put("originalBodyRef", "B1");
    reading
        .putObject("sourceRange")
        .put("projectedStartOffsetUtf16", 0)
        .put("lengthUtf16", SOURCE_TEXT.length());
    ObjectNode bodyOrigin = locations.putArray("bodyOrigins").addObject();
    bodyOrigin.put("bodyRef", "B1");
    bodyOrigin.put("originalIdentity", "fixture-service-record-1");
    bodyOrigin.put("path", SOURCE_PATH);
    bodyOrigin
        .putObject("range")
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", SOURCE_TEXT.length());
    locations.putArray("projectionSegments");
    ObjectNode useMapping = value.putObject("useTaskMapping");
    useMapping.putArray(fixture.parentTaskRef()).add(fixture.parentUseRef());
    return value;
  }

  private static ObjectNode responseSchema() {
    ObjectNode propertySchema = JSON.createObjectNode().put("type", "object");
    propertySchema.put("additionalProperties", true);
    propertySchema.putObject("properties").putObject("key").put("type", "string");
    ObjectNode itemSchema = JSON.createObjectNode().put("type", "object");
    itemSchema.put("additionalProperties", true);
    ObjectNode itemProperties = itemSchema.putObject("properties");
    itemProperties.putObject("key").put("type", "string");
    itemProperties.putObject("kind").put("type", "string");
    itemProperties.putObject("businessName").put("type", "string");
    itemProperties.putObject("meaning").put("type", "string");
    ObjectNode objectSchema = JSON.createObjectNode().put("type", "object");
    objectSchema.put("additionalProperties", true);
    ObjectNode objectProperties = objectSchema.putObject("properties");
    objectProperties.putObject("key").put("type", "string");
    objectProperties.putObject("properties").put("type", "array").set("items", itemSchema);
    ObjectNode root = JSON.createObjectNode().put("type", "object");
    root.put("additionalProperties", true);
    ObjectNode rootProperties = root.putObject("properties");
    rootProperties.putObject("objects").put("type", "array").set("items", objectSchema);
    rootProperties
        .putObject("relations")
        .put("type", "array")
        .set("items", JSON.createObjectNode().put("type", "object"));
    root.putArray("required").add("objects").add("relations");
    return root;
  }

  private static ObjectNode modelRequestNode(StructuredModelRequest request) {
    ObjectNode value = JSON.createObjectNode();
    value.put("taskId", request.taskId());
    value.put("taskKind", request.taskKind());
    value.put("systemInstructions", request.systemInstructions());
    value.put("maxOutputBytes", request.maxOutputBytes());
    try {
      value.set("input", JSON.readTree(request.untrustedInputJson().copyToByteArray()));
      value.set("schema", JSON.readTree(request.outputJsonSchema().copyToByteArray()));
    } catch (Exception invalid) {
      throw new AssertionError(invalid);
    }
    return value;
  }

  private static Method importOpenMethod() throws Exception {
    Class<?> importer = type(IMPORTER);
    return importer.getDeclaredMethod(
        "open",
        Path.class,
        String.class,
        OntologyCheckpointReader.class,
        ModulePublicationReference.class,
        PreparedVerifiedSourceTextReader.class,
        SelectedSourceBasis.class,
        OntologyRefinementInput.Scope.class,
        OntologyRefinementInput.Budget.class,
        PrivateModelJobResultStore.class);
  }

  private static void assertJsonPointerPreserved(JsonNode original, JsonNode derived, String pointer) {
    JsonNode expected = original.at(pointer);
    if (expected.isMissingNode()) return;
    JsonNode actual = derived.at(pointer);
    assertThat(actual.isMissingNode()).as("preserved JSON pointer " + pointer).isFalse();
    assertCanonicalJsonEqual(expected, actual);
  }

  private static void assertCanonicalJsonEqual(JsonNode expected, JsonNode actual) {
    assertThat(CANONICAL.encodeCanonical(actual).copyToByteArray())
        .containsExactly(CANONICAL.encodeCanonical(expected).copyToByteArray());
  }

  private static void assertReadingBusinessRecords(JsonNode reading, JsonNode browser) {
    JsonNode records = reading.at("/effectiveCatalog/records");
    assertThat(records.isArray()).isTrue();
    int matched = 0;
    for (JsonNode shown : browser.at("/effectiveCatalog/records")) {
      String id = shown.path("id").asText(shown.path("key").asText());
      JsonNode found = null;
      for (JsonNode row : records)
        if (id.equals(row.path("id").asText(row.path("key").asText()))) { found = row; break; }
      assertThat(found).as("record " + id).isNotNull();
      for (String field : List.of("name", "formula", "unit", "from", "to"))
        if (shown.has(field)) assertThat(found.path(field)).as(id + "." + field).isEqualTo(shown.path(field));
      matched++;
    }
    assertThat(matched).isPositive();
  }

  private static JsonNode embeddedBusinessViewDataset(String html) throws Exception {
    String marker = "<script id=\"business-view-data\" type=\"application/json\">";
    int start = html.indexOf(marker);
    int end = html.indexOf("</script>", start + marker.length());
    assertThat(start).as("business view embeds its reader dataset").isGreaterThanOrEqualTo(0);
    assertThat(end).isGreaterThan(start);
    return JSON.readTree(html.substring(start + marker.length(), end));
  }

  private static JsonNode uniqueCurrentMember(
      JsonNode members, String authority, JsonNode originalRecord) {
    List<JsonNode> matches = new ArrayList<>();
    if (members.isArray()) {
      for (JsonNode member : members) {
        if (authority.equals(member.path("authority").asText())
            && canonicalJsonEqual(originalRecord, member.path("originalRecord"))) {
          matches.add(member);
        }
      }
    }
    assertThat(matches)
        .as("one member-evidence identity for " + authority)
        .hasSize(1);
    return matches.get(0);
  }

  private static JsonNode uniqueRecordById(JsonNode rows, String expectedId) {
    List<JsonNode> matches = new ArrayList<>();
    if (rows.isArray()) {
      for (JsonNode row : rows) {
        if (expectedId.equals(row.path("key").asText())
            || expectedId.equals(row.path("id").asText())) {
          matches.add(row);
        }
      }
    }
    assertThat(matches).as("one renderer record for current identity " + expectedId).hasSize(1);
    return matches.get(0);
  }

  private static String assertNamespacedRelation(
      JsonNode derived, JsonNode original, String expectedId, Map<String, String> dependencyNamespaces) {
    assertThat(derived.path("kind").asText()).isEqualTo(original.path("kind").asText());
    assertThat(derived.path("key").asText()).isEqualTo(expectedId);
    assertThat(derived.path("id").asText()).isEqualTo(expectedId);
    assertThat(expectedId).isNotEqualTo(original.path("key").asText());
    for (String field : List.of("from", "to", "documentRef", "parentRef")) {
      assertTypedReferenceRewritten(derived, original, field, dependencyNamespaces);
    }
    JsonNode originalConnections = original.path("connections");
    JsonNode derivedConnections = derived.path("connections");
    if (originalConnections.isArray()) {
      assertThat(derivedConnections).hasSize(originalConnections.size());
      for (int index = 0; index < originalConnections.size(); index++) {
        for (String field : List.of("holderRef", "targetRef")) {
          assertTypedReferenceRewritten(
              derivedConnections.get(index), originalConnections.get(index), field, dependencyNamespaces);
        }
      }
    }
    return expectedId;
  }

  private static void assertTypedReferenceRewritten(
      JsonNode derived,
      JsonNode original,
      String field,
      Map<String, String> dependencyNamespaces) {
    JsonNode originalReference = original.path(field);
    if (!originalReference.isTextual() || originalReference.asText().isBlank()) return;
    String sourceId = originalReference.asText();
    assertThat(dependencyNamespaces)
        .as("protected dependency for typed reference " + field + "=" + sourceId)
        .containsKey(sourceId);
    assertThat(derived.path(field).asText()).isEqualTo(dependencyNamespaces.get(sourceId));
  }

  private static boolean containsCanonicalSubtree(JsonNode tree, JsonNode expected) {
    if (expected == null || expected.isMissingNode()) return false;
    if (canonicalJsonEqual(tree, expected)) return true;
    if (tree.isArray()) {
      for (JsonNode child : tree) {
        if (containsCanonicalSubtree(child, expected)) return true;
      }
    } else if (tree.isObject()) {
      var fields = tree.fields();
      while (fields.hasNext()) {
        if (containsCanonicalSubtree(fields.next().getValue(), expected)) return true;
      }
    }
    return false;
  }

  private static boolean canonicalJsonEqual(JsonNode left, JsonNode right) {
    return java.util.Arrays.equals(
        CANONICAL.encodeCanonical(left).copyToByteArray(),
        CANONICAL.encodeCanonical(right).copyToByteArray());
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static Class<?> businessReadinessType() {
    try {
      return Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyBusinessReadiness");
    } catch (ClassNotFoundException missing) {
      throw new AssertionError(
          "RED: OntologyBusinessReadiness.open(store, handoffRef, optionalCurrentViewRef) is missing",
          missing);
    }
  }

  private static Method requiredReadinessMethod(Class<?> type, String name) {
    try { return type.getMethod(name); }
    catch (NoSuchMethodException missing) { throw new AssertionError("RED: readiness " + name + " is missing", missing); }
  }

  /** Registered v23-shaped bytes for checking stored bindings, not a historical replay fixture. */
  private static ModulePublicationReference installStoredReadinessFixture(
      CanonicalModuleArtifactStore store, OntologyPublication handoff, ObjectNode originalView,
      ModulePublicationReference base, boolean wrongBasis, boolean wrongCounts, boolean malformedReport) {
    ObjectNode view = OntologyCatalogPublisher.publicBusinessView(originalView);
    for (String name : List.of("neutral-effect", "neutral-query")) {
      ObjectNode row = JSON.createObjectNode().put("id", name).put("key", name).put("kind", "relations")
          .put("relationFacet", name.equals("neutral-effect") ? "action-result" : "field-reference")
          .put("sourceReviewState", "UNREVIEWED").put("adoptionState", "NOT_ADOPTED");
      ((ObjectNode) view.path("effectiveCatalog")).withArray("relations").add(row.deepCopy());
      ((ObjectNode) view.path("effectiveCatalog")).withArray("records").add(row.deepCopy());
    }
    ObjectNode report = view.putObject("semanticCorrespondenceResolution");
    report.put("schemaVersion", "ontology-semantic-correspondence-resolution-v7").put("claim", "fixture saved decisions");
    for (String name : List.of("representations", "parentComparisons", "relationComparisons", "propertyGroups",
        "recordCorrespondences", "sharedParentChecks", "adoptionReceipts", "displayGroups", "scopeAssessments",
        "useScopeDecisions", "operationPairDecisions", "quantityPresentations", "relationRoleGroups",
        "typeScopeAssessments", "quantityComparability", "effectConditions"))
      report.putArray(name);
    if (malformedReport) report.remove("relationRoleGroups");
    report.withArray("effectConditions").addObject().put("recordRef", "neutral-query").put("operation", "QUERY_READ")
        .put("state", "REVIEWED_FACET_AVAILABLE").put("persistenceProven", false).put("reversalProven", false).put("completeAlgorithmVerified", false);
    ObjectNode plan = JSON.createObjectNode().put("ruleVersion", "scoped-reference-rule-v4");
    plan.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(base));
    String planHash = sha256(CANONICAL.encodeCanonical(plan).copyToByteArray());
    ObjectNode catalog = JSON.createObjectNode().put("schemaVersion", "ontology-current-business-view-catalog-v2")
        .put("recipeVersion", "ontology-current-business-view-recipe-v13").put("adoptionPlanSha256", planHash);
    catalog.set("sourceBasis", handoff.catalog().path("sourceBasis").deepCopy());
    if (wrongBasis) ((ObjectNode) catalog.path("sourceBasis")).put("testMismatch", true);
    catalog.set("scope", handoff.catalog().path("scope").deepCopy());
    catalog.set("handoffCheckpoint", OntologyPublicationSupport.metadataNode(handoff.checkpoint()));
    catalog.set("derivedView", view);
    ObjectNode dispositions = catalog.putObject("dispositionCounts");
    for (String disposition : List.of("APPLY", "DEFER", "REJECT")) {
      int count = 0;
      for (JsonNode row : view.path("dispositions"))
        if ("ADOPTION_DECISION".equals(row.path("kind").asText()) && disposition.equals(row.path("status").asText())) count++;
      dispositions.put(disposition, count + (wrongCounts && disposition.equals("APPLY") ? 1 : 0));
    }
    String catalogHash = sha256(CANONICAL.encodeCanonical(catalog).copyToByteArray());
    ObjectNode coverage = JSON.createObjectNode().put("schemaVersion", "ontology-current-business-view-coverage-v2")
        .put("catalogSha256", catalogHash);
    coverage.set("historicalOutput", handoff.coverage().path("historicalOutput").deepCopy());
    coverage.putObject("execution").putArray("tasks");
    ((ObjectNode) coverage.path("execution")).put("modelStarts", 0);
    ObjectNode counts = coverage.putObject("counts");
    for (String name : List.of("objects", "relations", "records"))
      counts.put(name, view.path("effectiveCatalog").path(name).size());
    counts.put("issues", view.path("issues").size());
    ObjectNode admission = JSON.createObjectNode().put("schemaVersion", "ontology-current-business-view-admission-v2")
        .put("catalogSha256", catalogHash).put("coverageSha256", sha256(CANONICAL.encodeCanonical(coverage).copyToByteArray()))
        .put("admission", "WITHHELD").put("formallyAdmitted", false)
        .put("semanticReviewState", handoff.admission().path("semanticReviewState").asText());
    String logSchema = "ontology-current-business-view-log-v2", mapSchema = "ontology-current-business-view-source-map-v2";
    ObjectNode logHeader = JSON.createObjectNode().put("schemaVersion", logSchema).put("artifactType", OntologyCatalogPublisher.REFINEMENT_TYPE).put("recordKind", "HEADER");
    ObjectNode log = logHeader.deepCopy().put("recordKind", "CURRENT_VIEW_BINDING").put("recipeVersion", "ontology-current-business-view-recipe-v13").put("catalogSha256", catalogHash);
    log.set("handoffCheckpoint", catalog.path("handoffCheckpoint").deepCopy()); log.set("adoptionPlan", plan);
    ObjectNode mapHeader = JSON.createObjectNode().put("schemaVersion", mapSchema).put("artifactType", OntologyCatalogPublisher.SOURCE_MAP_TYPE).put("recordKind", "HEADER");
    ObjectNode map = mapHeader.deepCopy().put("recordKind", "HANDOFF_REFERENCE").put("recipeVersion", "ontology-current-business-view-recipe-v13").put("adoptionPlanSha256", planHash);
    map.set("handoffCheckpoint", catalog.path("handoffCheckpoint").deepCopy());
    List<CanonicalModulePayload> payloads = new ArrayList<>();
    payloads.add(OntologyPublicationSupport.standalonePayload(store, OntologyCatalogPublisher.CATALOG_FILE, OntologyCatalogPublisher.CATALOG_TYPE, "ontology-current-business-view-catalog-v2", catalog));
    payloads.add(OntologyPublicationSupport.standalonePayload(store, OntologyCatalogPublisher.COVERAGE_FILE, OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-current-business-view-coverage-v2", coverage));
    payloads.add(OntologyPublicationSupport.standalonePayload(store, OntologyCatalogPublisher.ADMISSION_FILE, OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-current-business-view-admission-v2", admission));
    payloads.add(OntologyPublicationSupport.jsonlPayload(store, OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.REFINEMENT_TYPE, logSchema, List.of(logHeader, log)));
    payloads.add(OntologyPublicationSupport.jsonlPayload(store, OntologyCatalogPublisher.SOURCE_MAP_FILE, OntologyCatalogPublisher.SOURCE_MAP_TYPE, mapSchema, List.of(mapHeader, map)));
    payloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
    ReopenedModulePublication sealed = store.reopen(handoff.checkpoint());
    List<org.sourceanalysis.app.artifact.ArtifactReference> upstream = new ArrayList<>();
    for (var descriptor : sealed.receipt().payloadArtifacts())
      upstream.add(new org.sourceanalysis.app.artifact.ArtifactReference(descriptor.artifactId(), descriptor.sha256()));
    for (ModulePublicationReference ref : List.of(handoff.checkpoint(), base))
      upstream.add(new org.sourceanalysis.app.artifact.ArtifactReference(org.sourceanalysis.app.artifact.ArtifactId.parse(ref.moduleReceiptId().value()), ref.moduleReceiptSha256()));
    upstream.sort(Comparator.comparing((org.sourceanalysis.app.artifact.ArtifactReference ref) -> ref.artifactId().value()).thenComparing(ref -> ref.sha256().value()));
    return store.install(new ModuleInstallRequest(new AnalysisStepModuleAddress(runId("stored-readiness-" + wrongBasis + "-" + wrongCounts + "-" + malformedReport), AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"), "v23", upstream, sealed.receipt().controls(), sealed.receipt().status(), sealed.receipt().gapRefs(), payloads)).reference();
  }

  private static OntologyRunInputs withBasis(
      OntologyRunInputs source, SelectedSourceBasis basis) {
    var originalMaterial = source.evidenceInput();
    var changedMaterial =
        new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput(
            originalMaterial.step05Reference(),
            originalMaterial.expectedRunId(),
            basis,
            originalMaterial.expectedControls(),
            originalMaterial.entrySchema());
    return new OntologyRunInputs(
        source.operation(),
        changedMaterial,
        source.navigationPublication(),
        source.persistencePublication(),
        source.profile(),
        source.manifestFingerprint(),
        source.selectedTaskRefs(),
        source.firstRoundCheckpoint(),
        source.modelExecutionConfigurationRef(),
        source.scopeSelection());
  }

  private static void assertPolicyExposure(
      CanonicalArtifactPolicyRegistry policies,
      String artifactType,
      String schemaVersion,
      PublicContentExposure exposure) {
    assertThat(policies.resolve(new ArtifactPolicyKey(artifactType, schemaVersion)).publicContentExposure())
        .isEqualTo(exposure);
  }

  private static ModulePublicationReference installRehashedV11SemanticState(
      CanonicalModuleArtifactStore modules,
      ReopenedModulePublication original,
      OntologyPublication publication,
      ObjectNode semanticState,
      String runSeed) {
    ObjectNode catalog = publication.catalog();
    catalog.set("semanticState", semanticState.deepCopy());
    catalog.set("sourceBasis", semanticState.path("sourceBasis").deepCopy());
    catalog.set("scope", semanticState.path("scope").deepCopy());
    String catalogHash = sha256(CANONICAL.encodeCanonical(catalog).copyToByteArray());
    String semanticStateHash = sha256(CANONICAL.encodeCanonical(semanticState).copyToByteArray());

    ObjectNode coverage = publication.coverage();
    coverage.put("catalogSha256", catalogHash);
    coverage.put("semanticStateSha256", semanticStateHash);
    ObjectNode admission = publication.admission();
    admission.put("catalogSha256", catalogHash);
    admission.put("coverageSha256", sha256(CANONICAL.encodeCanonical(coverage).copyToByteArray()));

    List<ObjectNode> logRows =
        new ArrayList<>(
            OntologyPublicationSupport.parseCanonicalJsonl(
                canonicalPayload(original, OntologyCatalogPublisher.REFINEMENT_FILE)));
    if (logRows.size() != 2) throw new AssertionError("v11 fixture log must have two rows");
    logRows.get(1).put("catalogSha256", catalogHash);
    logRows.get(1).put("semanticStateSha256", semanticStateHash);

    List<ObjectNode> mapRows =
        new ArrayList<>(
            OntologyPublicationSupport.parseCanonicalJsonl(
                canonicalPayload(original, OntologyCatalogPublisher.SOURCE_MAP_FILE)));
    if (mapRows.size() != 2) throw new AssertionError("v11 fixture source map must have two rows");
    ObjectNode provenance = mapRows.get(1);
    provenance.set("currentOrigin", semanticState.path("currentOrigin").deepCopy());
    provenance.set("reviewedBinding", semanticState.path("reviewedBinding").deepCopy());
    provenance.set(
        "archivedFieldRefs",
        semanticState.path("currentProjection").path("archivedFieldRefs").deepCopy());

    List<CanonicalModulePayload> payloads = new ArrayList<>();
    payloads.add(
        OntologyPublicationSupport.standalonePayload(
            modules,
            OntologyCatalogPublisher.CATALOG_FILE,
            OntologyCatalogPublisher.CATALOG_TYPE,
            "ontology-semantic-handoff-catalog-v1",
            catalog));
    payloads.add(
        OntologyPublicationSupport.standalonePayload(
            modules,
            OntologyCatalogPublisher.COVERAGE_FILE,
            OntologyCatalogPublisher.COVERAGE_TYPE,
            "ontology-semantic-handoff-coverage-v1",
            coverage));
    payloads.add(
        OntologyPublicationSupport.standalonePayload(
            modules,
            OntologyCatalogPublisher.ADMISSION_FILE,
            OntologyCatalogPublisher.ADMISSION_TYPE,
            "ontology-semantic-handoff-admission-v1",
            admission));
    payloads.add(
        OntologyPublicationSupport.jsonlPayload(
            modules,
            OntologyCatalogPublisher.REFINEMENT_FILE,
            OntologyCatalogPublisher.REFINEMENT_TYPE,
            "ontology-semantic-handoff-log-v1",
            logRows));
    payloads.add(
        OntologyPublicationSupport.jsonlPayload(
            modules,
            OntologyCatalogPublisher.SOURCE_MAP_FILE,
            OntologyCatalogPublisher.SOURCE_MAP_TYPE,
            "ontology-semantic-handoff-source-map-v1",
            mapRows));
    payloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));

    var receipt = original.receipt();
    var installed =
        modules.install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    runId("semantic-handoff-tampered-v11-" + runSeed),
                    AnalysisStepKey.REPOSITORY_KNOWLEDGE,
                    6,
                    "ontology-catalog-publisher"),
                "v11",
                receipt.upstreamArtifacts(),
                receipt.controls(),
                receipt.status(),
                receipt.gapRefs(),
                payloads));
    return installed.reference();
  }

  private static org.sourceanalysis.app.artifact.ImmutableBytes canonicalPayload(
      ReopenedModulePublication publication, String fileName) {
    return publication.payloads().stream()
        .filter(payload -> fileName.equals(payload.descriptor().fileName()))
        .map(org.sourceanalysis.app.artifact.VerifiedCanonicalPayload::canonicalUtf8)
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing canonical fixture payload: " + fileName));
  }

  /** Builds structurally valid, neutral test metadata for exercising the closed seal binding. */
  private static ObjectNode syntheticSealProvenance(
      ObjectNode componentState, OntologyArtifactReader.VerifiedCurrentSemanticState current) {
    ObjectNode provenance = JSON.createObjectNode();
    provenance.put("schemaVersion", "ontology-seal-provenance-v1");

    ObjectNode request = ((ObjectNode) componentState.path("sourceRequest")).deepCopy();
    byte[] requestBytes = CANONICAL.encodeCanonical(request).copyToByteArray();
    byte[] domain = "analysis-run-request-id-v7".getBytes(StandardCharsets.UTF_8);
    byte[] framedRequest =
        ByteBuffer.allocate(2 * Long.BYTES + domain.length + requestBytes.length)
            .putLong(domain.length)
            .put(domain)
            .putLong(requestBytes.length)
            .put(requestBytes)
            .array();
    ObjectNode actualRun = provenance.putObject("actualRun");
    actualRun.put(
        "runId", ((AnalysisStepModuleAddress) current.checkpoint().address()).runId().value());
    ObjectNode requestRef = actualRun.putObject("requestRef");
    requestRef.put("artifactId", "run-request:" + sha256(framedRequest));
    requestRef.put("sha256", sha256(requestBytes));
    actualRun.set("request", request);
    actualRun.set("currentCheckpoint", OntologyPublicationSupport.metadataNode(current.checkpoint()));
    OntologyRunOutput original = current.originalOutput();
    OntologyRunOutput completedCurrentOutput =
        new OntologyRunOutput(
            original.kind(),
            original.singleCheckpoint(),
            current.checkpoint(),
            original.evidencePublication(),
            original.sourceBasis(),
            original.manifestFingerprint(),
            original.executionComplete(),
            original.contractComplete(),
            original.requiredScopeComplete(),
            original.semanticReviewState());
    actualRun.set("currentOutput", OntologyPublicationSupport.metadataNode(completedCurrentOutput));
    actualRun.set("sourceBasis", componentState.path("sourceBasis").deepCopy());
    actualRun.set("scope", componentState.path("scope").deepCopy());
    actualRun.put("lifecycleState", "FINISHED");

    String cohortId = sha256("neutral-test-cohort".getBytes(StandardCharsets.UTF_8));
    ObjectNode review = provenance.putObject("correspondenceReview");
    review.put("runId", runId("neutral-review-run").value());
    review.put("phase", "ontology-refinement");
    review.put("taskKey", "neutral-record-review");
    putSealReference(review.putObject("startedRef"), "ONTOLOGY_STARTED", "neutral-started");
    putSealReference(review.putObject("outcomeRef"), "ONTOLOGY_OUTCOME", "neutral-outcome");
    putSealReference(review.putObject("rawRef"), "ONTOLOGY_RAW", "neutral-raw");
    review.put("rawUtf8Sha256", sha256("neutral raw bytes".getBytes(StandardCharsets.UTF_8)));
    review.put("inputFingerprint", sha256("neutral input".getBytes(StandardCharsets.UTF_8)));
    review.put("physicalRequestKey", sha256("neutral physical request".getBytes(StandardCharsets.UTF_8)));
    review.put("cohortId", cohortId);
    ObjectNode author = review.putObject("author");
    author.put("upstreamProvider", "synthetic-test-only");
    author.put("model", "neutral-model");
    author.put("reasoningEffort", "low");
    author.put("sandbox", "neutral-sandbox");
    review.putObject("parsedResponse").put("decision", "UNRESOLVED");
    review.put("proposalState", "PROPOSAL_NOT_APPLIED");

    ObjectNode archive = provenance.putObject("archiveInventory");
    archive.put("schemaVersion", "ontology-seal-archive-conservation-v1");
    archive.put("claim", "ARCHIVE_BYTE_CONSERVATION_ONLY");
    archive.set("sourceInventory", componentState.path("sourceBasis").deepCopy());
    ArrayNode roots = archive.putArray("roots");
    roots.addObject().put("rootId", "neutral-source-root");
    ArrayNode entries = archive.putArray("entries");
    ObjectNode entry = entries.addObject();
    entry.put("rootId", "neutral-source-root");
    entry.put("relativePath", "fixture/source.txt");
    entry.put("bytes", 1);
    entry.put("sha256", sha256("x".getBytes(StandardCharsets.UTF_8)));
    entry.putArray("kinds").add("fixture-source");
    entry.putArray("declaredBy").add("synthetic-test-only");
    ObjectNode archiveDigestInput = JSON.createObjectNode();
    archiveDigestInput.set("sourceInventory", archive.path("sourceInventory").deepCopy());
    archiveDigestInput.set("roots", roots.deepCopy());
    archiveDigestInput.set("entries", entries.deepCopy());
    archive.put(
        "inventorySha256",
        sha256(CANONICAL.encodeCanonical(archiveDigestInput).copyToByteArray()));

    ObjectNode budget = provenance.putObject("budgetLedger");
    budget.put("cohortId", cohortId);
    budget.put(
        "sourceBasisSha256",
        sha256(
            CANONICAL
                .encodeCanonical(OntologyRuntimeCodec.encodeSelectedSourceBasis(original.sourceBasis()))
                .copyToByteArray()));
    ObjectNode snapshot = budget.putObject("readingSnapshot");
    snapshot.put("schemaVersion", "ontology-reading-budget-snapshot-v2");
    snapshot.put("cohortId", cohortId);
    snapshot.put("reservedStarts", 1);
    snapshot.put("observedStarts", 1);
    snapshot.put("inFlight", 0);
    snapshot.put("maxStarts", 1);
    snapshot.put("maxConcurrency", 1);
    ArrayNode attempts = budget.putArray("stableTargetAttempts");
    ObjectNode attempt = attempts.addObject();
    attempt.put("schemaVersion", "ontology-refinement-record-attempt-snapshot-v1");
    attempt.put("planIdSha256", sha256("neutral-plan".getBytes(StandardCharsets.UTF_8)));
    attempt.put("stableIdentity", sha256("neutral-target".getBytes(StandardCharsets.UTF_8)));
    attempt.put("maxAttempts", 1);
    attempt.put("usedAttempts", 1);
    attempt.putArray("occupiedRounds").add(1);
    return provenance;
  }

  private static void putSealReference(ObjectNode target, String kind, String seed) {
    target.put("recordKind", kind);
    target.put("sha256", sha256(seed.getBytes(StandardCharsets.UTF_8)));
  }

  private static Object testOnlySealProvenance(ObjectNode metadata) throws Exception {
    Class<?> type =
        Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime$VerifiedSealProvenance");
    Constructor<?> constructor = type.getDeclaredConstructor(ObjectNode.class);
    constructor.setAccessible(true);
    return constructor.newInstance(metadata);
  }

  private static String artifactDescriptorSummary(ArtifactDescriptor descriptor) {
    return artifactDescriptorSummary(
        descriptor.fileName(),
        descriptor.artifactType(),
        descriptor.schemaVersion(),
        descriptor.mediaType().wireValue());
  }

  private static String artifactDescriptorSummary(
      String fileName, String artifactType, String schemaVersion, String mediaType) {
    return String.join(":", fileName, artifactType, schemaVersion, mediaType);
  }

  private static Object reopenBusinessViewLineage(
      OntologyArtifactReader reader, ModulePublicationReference checkpoint) throws Exception {
    Method open =
        OntologyArtifactReader.class.getMethod(
            "reopenBusinessViewLineage", ModulePublicationReference.class);
    return invoke(open, reader, checkpoint);
  }

  private static Object invokeLineageAccessor(Object lineage, String name) throws Exception {
    return invoke(lineage.getClass().getMethod(name), lineage);
  }

  private static ModulePublicationReference installV7WithSourceMapMutation(
      CanonicalModuleArtifactStore modules,
      ReopenedModulePublication original,
      String runIdSuffix,
      Consumer<List<ObjectNode>> mutation) {
    List<ObjectNode> sourceRows =
        new ArrayList<>(
            OntologyPublicationSupport.parseCanonicalJsonl(
                original.payloads().stream()
                    .filter(
                        payload ->
                            OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(
                                payload.descriptor().fileName()))
                    .findFirst()
                    .orElseThrow()
                    .canonicalUtf8()));
    mutation.accept(sourceRows);
    CanonicalModulePayload changedSourceMap =
        OntologyPublicationSupport.jsonlPayload(
            modules,
            OntologyCatalogPublisher.SOURCE_MAP_FILE,
            OntologyCatalogPublisher.SOURCE_MAP_TYPE,
            "ontology-refinement-source-map-v3",
            sourceRows);
    List<CanonicalModulePayload> payloads =
        original.payloads().stream()
            .map(
                payload -> {
                  if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(
                      payload.descriptor().fileName())) {
                    return changedSourceMap;
                  }
                  var descriptor = payload.descriptor();
                  return new CanonicalModulePayload(
                      descriptor.fileName(),
                      descriptor.artifactType(),
                      descriptor.schemaVersion(),
                      descriptor.artifactId(),
                      descriptor.mediaType(),
                      payload.canonicalUtf8());
                })
            .sorted(Comparator.comparing(CanonicalModulePayload::fileName))
            .toList();
    var receipt = original.receipt();
    AnalysisStepModuleAddress originalAddress =
        (AnalysisStepModuleAddress) original.reference().address();
    AnalysisStepModuleAddress changedAddress =
        new AnalysisStepModuleAddress(
            runId("business-view-v7-lineage-" + runIdSuffix),
            originalAddress.analysisStepKey(),
            originalAddress.moduleNumber(),
            originalAddress.moduleKey());
    return modules
        .install(
            new ModuleInstallRequest(
                changedAddress,
                receipt.moduleVersion(),
                receipt.upstreamArtifacts(),
                receipt.controls(),
                receipt.status(),
                receipt.gapRefs(),
                payloads))
        .reference();
  }

  private static ObjectNode businessViewLineageRow(List<ObjectNode> rows) {
    return rows.stream()
        .filter(row -> "business-view:verified-evidence".equals(row.path("ref").asText()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("the synthetic v7 fixture must have one lineage row"));
  }

  private static Object callOpen(
      Method open,
      PhysicalFixture fixture,
      Path recipe,
      String digest,
      PrivateModelJobResultStore jobStore)
      throws Exception {
    try {
      return open.invoke(
          null,
          recipe,
          digest,
          fixture.checkpointReader(),
          fixture.parentCheckpoint(),
          fixture.sourceReader(),
          fixture.basis(),
          fixture.scope(),
          fixture.budget(),
          jobStore);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private PrivateModelJobResultStore emptyJobStore(PhysicalFixture fixture, String suffix)
      throws Exception {
    Path journal = Files.createDirectories(fixture.workspace().resolve("job-journal-" + suffix));
    return new PrivateModelJobResultStore(
        journal, runId("business-view-import-" + suffix), "ontology-refinement");
  }

  private static int physicalFileReads(Object verified) throws Exception {
    Method counter = verified.getClass().getDeclaredMethod("physicalFileReads");
    counter.setAccessible(true);
    return ((Number) counter.invoke(verified)).intValue();
  }

  private static ObjectNode deriveView(Object verified) throws Exception {
    Method derive = verified.getClass().getMethod("derivedView");
    Object value = derive.invoke(verified);
    if (!(value instanceof ObjectNode object)) {
      throw new AssertionError(
          "VerifiedBusinessView.derivedView() must return a detached JSON object");
    }
    return object;
  }

  private static Class<?> type(String name) {
    try {
      return Class.forName(name);
    } catch (ClassNotFoundException missing) {
      throw new AssertionError("Expected production seam to exist: " + name, missing);
    }
  }

  private static ObjectNode fileRef(Path path) throws Exception {
    return JSON.createObjectNode()
        .put("path", relativeToModule(path))
        .put("sha256", sha256(Files.readAllBytes(path)));
  }

  private static ObjectNode fileRef(Path path, String pointer) throws Exception {
    return fileRef(path).put("pointer", pointer);
  }

  private static void addAuxiliaryEvidence(
      ArrayNode evidence, String role, String taskKey, Path path, String pointer) throws Exception {
    ObjectNode item = evidence.addObject();
    item.put("role", role);
    item.put("taskKey", taskKey);
    item.set("ref", fileRef(path, pointer));
  }

  private static String relativeToModule(Path path) {
    return Path.of("")
        .toAbsolutePath()
        .normalize()
        .relativize(path.toAbsolutePath().normalize())
        .toString()
        .replace('\\', '/');
  }

  private static void writeCanonical(Path path, ObjectNode value) throws Exception {
    Files.createDirectories(path.getParent());
    Files.write(path, CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  private static byte[] outputPolicyV31Bytes() throws IOException {
    try (InputStream input =
        OntologyBusinessViewImportTest.class.getResourceAsStream(
            "/org/sourceanalysis/app/artifact/policies/output-policy-v31.json")) {
      if (input == null) throw new AssertionError("v31 output policy fixture is missing");
      return input.readAllBytes();
    }
  }

  private static OntologyScopedSecondLayerPublicationIntegrationTest.ConfiguredV34Result
      assertNormalDeriveCliUsesTheFinishedV11Owner(
      PhysicalFixture fixture,
      OntologyRunInputs sourceInputs,
      OntologyPublication handoff,
      CanonicalArtifactPolicyRegistry outputPolicies,
      Path runStoreRoot,
      Path journalDirectory,
      Path sourcePreparationPolicy,
      OntologyConfiguredInitialFreezeFixture.Result initialFreeze)
      throws Exception {
    Path configRoot = Files.createDirectories(fixture.workspace().resolve("normal-derive-cli")).toRealPath();
    Path sourceArchive = fixture.publishedSource().archiveRoot().toRealPath();
    Path runStore = runStoreRoot.toRealPath();
    Path journal = Files.createDirectories(journalDirectory).toRealPath();
    byte[] policyBytes = outputPolicyV31Bytes();
    Path policyFile = configRoot.resolve("output-policies.json");
    Files.write(policyFile, policyBytes);
    Path evidencePolicyFile = configRoot.resolve("evidence-policies-scoped-step06-step07-v4.json");
    Files.write(
        evidencePolicyFile,
        OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4Bytes());
    CanonicalArtifactPolicyRegistry configuredPolicies =
        CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(policyBytes), CANONICAL);
    assertThat(configuredPolicies.reference()).isEqualTo(outputPolicies.reference());
    Path outputPolicyFile = policyFile.toRealPath();
    Path evidencePolicyPath = evidencePolicyFile.toRealPath();
    Path sourcePreparationPolicyPath = sourcePreparationPolicy.toRealPath();

    ObjectNode sourceRequest =
        new OntologyRuntimeCodec()
            .requestJson(AnalysisRunRequest.ontology(sourceInputs, fixture.basis()));
    ObjectNode config = JSON.createObjectNode();
    config.put("schemaVersion", "repository-run-config-v5");
    ObjectNode paths = config.putObject("paths");
    paths.put("runStore", runStore.toString());
    paths.put("preparedSourceArchive", sourceArchive.toString());
    paths.put("journalDirectory", journal.toString());
    ObjectNode policies = config.putObject("policies");
    policies.put("evidence", evidencePolicyPath.toString());
    policies.put("technical", outputPolicyFile.toString());
    policies.put("sourcePreparation", sourcePreparationPolicyPath.toString());
    policies.put("output", outputPolicyFile.toString());
    ObjectNode source = config.putObject("source");
    source.set(
        "preparedPublication",
        sourceRequest.path("selectedSourceBasis").path("preparedSource").path("publication").deepCopy());
    ObjectNode ontology = config.putObject("ontology");
    JsonNode ontologyRequest = sourceRequest.path("ontologyInputs");
    ontology.set("evidenceInput", ontologyRequest.path("evidenceInput").deepCopy());
    ontology.putNull("navigationPublication");
    ontology.putNull("persistencePublication");
    ontology.set("profile", ontologyRequest.path("profile").deepCopy());
    ontology.put("manifestFingerprint", sourceInputs.manifestFingerprint());
    ontology.putArray("selectedSingleTaskRefs");
    ontology.putArray("selectedPairTaskRefs");
    ObjectNode modelJobs = config.putObject("modelJobs");
    modelJobs.put("maxConcurrentJobs", 1);
    ObjectNode provider = modelJobs.putObject("provider");
    provider.put("kind", "codexSubscription");
    provider.put("executable", "/bin/false");
    provider.put("quotaScope", "semantic-handoff-no-provider");
    provider.putObject("auth")
        .put("mode", "chatgpt")
        .put("codexHomeEnv", "MISSING_CODEX_HOME_FOR_SEPARATED_DERIVE_TEST");
    provider.put("timeoutSeconds", 5);
    provider.put("model", "fixture-model");
    provider.put("reasoningEffort", "medium");
    provider.put("maxConcurrentJobs", 1);
    Path configFile = configRoot.resolve("repository-run-config.json");
    writeCanonical(configFile, config);

    ObjectNode plan = JSON.createObjectNode();
    plan.put("schemaVersion", "ontology-refinement-plan-v10");
    plan.put("profile", "DERIVE_REVIEWED_BUSINESS_VIEW");
    plan.set("semanticHandoffCheckpoint", OntologyPublicationSupport.metadataNode(handoff.checkpoint()));
    plan.put("verifyFullArchive", false);
    plan.putArray("tasks");
    Path planFile = configRoot.resolve("derive-plan.json");
    writeCanonical(planFile, plan);

    ConfiguredInvocation started =
        invokeConfiguredCli(
            configFile,
            "start",
            "--target",
            "ontology-refinement",
            "--refinement-plan",
            planFile.toAbsolutePath().toString());
    String privateStartDiagnostic =
        started.exitCode() == 0 ? "" : diagnoseConfiguredDeriveStart(configFile, planFile);
    assertThat(started.exitCode())
        .withFailMessage(
            "configured derive start failed: stdout=%s, stderr=%s\nprivate start cause:\n%s",
            started.output(),
            started.errors(),
            privateStartDiagnostic)
        .isZero();
    assertThat(started.errors()).isEmpty();
    assertThat(started.output()).contains("lifecycleState=QUEUED");
    AnalysisRunId deriveRunId = runIdFromCliOutput(started.output());

    ConfiguredInvocation executed =
        invokeConfiguredCli(
            configFile,
            "execute-step",
            "--target",
            "ontology-refinement",
            "--run",
            deriveRunId.value(),
            "--refinement-plan",
            planFile.toAbsolutePath().toString());
    assertThat(executed.exitCode())
        .withFailMessage(
            "configured derive execute failed: stdout=%s, stderr=%s",
            executed.output(),
            executed.errors())
        .isZero();
    assertThat(executed.errors()).isEmpty();
    assertThat(executed.output()).contains("lifecycleState=FINISHED");

    ConfiguredInvocation html =
        invokeConfiguredCli(
            configFile,
            "artifact",
            "--run",
            deriveRunId.value(),
            "--key",
            "ONTOLOGY_VIEW_HTML",
            "--max-bytes",
            "16000000");
    assertThat(html.exitCode())
        .withFailMessage(
            "configured derive HTML artifact failed: stdout=%s, stderr=%s",
            html.output(),
            html.errors())
        .isZero();
    assertThat(html.errors()).isEmpty();
    assertThat(html.output())
        .contains("<!doctype html>", "<script id=\"business-view-data\" type=\"application/json\">")
        .doesNotContain("semanticSeed", "reviewedViewPlan", "sourceMaps", "rawArtifacts");

    ConfiguredInvocation reading = invokeConfiguredCli(configFile, "artifact", "--run",
        deriveRunId.value(), "--key", "ONTOLOGY_BUSINESS_READING", "--max-bytes", "16000000");
    assertThat(reading.exitCode()).isZero();
    assertThat(reading.errors()).isEmpty();
    JsonNode readingJson = JSON.readTree(reading.output());
    assertThat(readingJson.path("schemaVersion").asText()).isEqualTo("ontology-business-reading-v1");
    assertReadingBusinessRecords(readingJson.path("dataset"), embeddedBusinessViewDataset(html.output()));
    assertThat(reading.output()).doesNotContain("semanticSeed", "reviewedViewPlan", "sourceMaps", "rawArtifacts");

    try (RunStoreHandle fresh = RunStoreBootstrap.open(runStoreRoot)) {
      AnalysisRunReference finished = RunStoreBootstrap.reopenAnalysisRun(fresh, deriveRunId);
      assertThat(finished.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FINISHED);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(fresh, deriveRunId).orElseThrow();
      assertThat(output.ontologyOutput().catalogCheckpoint().address().runId())
          .isEqualTo(deriveRunId);
      ReopenedModulePublication currentView =
          OntologyP09StorageFixture.moduleStore(fresh, outputPolicies)
              .reopen(output.ontologyOutput().catalogCheckpoint());
      JsonNode coverage =
          currentView.payloads().stream()
              .filter(payload -> "ontology-coverage.json".equals(payload.descriptor().fileName()))
              .map(payload -> parseCanonical(payload.canonicalUtf8()))
              .findFirst()
              .orElseThrow();
      assertThat(coverage.path("execution").path("modelStarts").asInt()).isZero();
      assertThat(coverage.path("execution").path("tasks")).isEmpty();

      return OntologyScopedSecondLayerPublicationIntegrationTest.verifyConfiguredV19V27V34(
          fresh,
          configFile.toRealPath(),
          fixture.workspace().resolve("configured-v27-v34"),
          deriveRunId,
          output.ontologyOutput(),
          output.ontologyOutput().catalogCheckpoint(),
          handoff.checkpoint(),
          fixture.sourceTexts(),
          initialFreeze.frozenConfiguration());
    }
  }

  private static String diagnoseConfiguredDeriveStart(Path configFile, Path planFile) {
    StringWriter output = new StringWriter();
    try {
      Class<?> runtime =
          Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
      Class<?> configurationType = Class.forName(runtime.getName() + "$Configuration");
      Method load = configurationType.getDeclaredMethod("load", Path.class);
      load.setAccessible(true);
      Object configuration = invoke(load, null, configFile);

      Class<?> argumentsType = Class.forName(runtime.getName() + "$Arguments");
      Method parse = argumentsType.getDeclaredMethod("parse", String.class, List.class);
      parse.setAccessible(true);
      Object arguments =
          invoke(
              parse,
              null,
              "start",
              List.of(
                  "--target",
                  "ontology-refinement",
                  "--refinement-plan",
                  planFile.toAbsolutePath().toString()));
      Method start =
          runtime.getDeclaredMethod("start", configurationType, argumentsType, PrintWriter.class);
      start.setAccessible(true);
      int result =
          (int) invoke(start, null, configuration, arguments, new PrintWriter(output, true));
      return "private start returned " + result + ": " + output;
    } catch (Throwable failure) {
      failure.printStackTrace(new PrintWriter(output, true));
      return output.toString();
    }
  }

  private static ConfiguredInvocation invokeConfiguredCli(Path config, String operation, String... options) {
    List<String> arguments = new ArrayList<>();
    arguments.add("--config");
    arguments.add(config.toAbsolutePath().toString());
    arguments.add(operation);
    arguments.addAll(List.of(options));
    StringWriter output = new StringWriter();
    StringWriter errors = new StringWriter();
    int exitCode =
        SourceAnalysisCli.executeConfigured(
            arguments.toArray(String[]::new), new PrintWriter(output), new PrintWriter(errors));
    return new ConfiguredInvocation(exitCode, output.toString(), errors.toString());
  }

  private static AnalysisRunId runIdFromCliOutput(String output) {
    String value =
        output.lines()
            .filter(line -> line.startsWith("runId="))
            .findFirst()
            .orElseThrow(() -> new AssertionError("configured start did not report runId="))
            .substring("runId=".length());
    return AnalysisRunId.parse(value);
  }

  private static JsonNode parseCanonical(ImmutableBytes bytes) {
    return CANONICAL.parseCanonical(bytes);
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (Exception unavailable) {
      throw new IllegalStateException(unavailable);
    }
  }

  private static AnalysisRunId runId(String seed) {
    return AnalysisRunId.parse("analysis-run:" + sha256(seed.getBytes(StandardCharsets.UTF_8)));
  }

  private static void deleteTree(Path root) throws Exception {
    if (!Files.exists(root)) return;
    try (var entries = Files.walk(root)) {
      for (Path entry : entries.sorted(Comparator.reverseOrder()).toList())
        Files.deleteIfExists(entry);
    }
  }

  private record RecipeFiles(
      Path workspace, Path recipePath, ObjectNode recipe, ObjectNode sourceMap) {}

  private record ConfiguredInvocation(int exitCode, String output, String errors) {}

  private record SourceReviewFiles(
      Path workspace,
      Path recipePath,
      ObjectNode recipe,
      ObjectNode originalAnswer,
      Path originalPath,
      Path reviewPath,
      ObjectNode review,
      Path planPath,
      ObjectNode plan) {}

  private record SavedJobFiles(
      RecipeFiles recipeFiles,
      PrivateModelJobResultStore store,
      ScriptedBuildProvider provider,
      Path responsePath,
      ObjectNode response) {}

  private static final class ScriptedBuildProvider implements StructuredModelProvider {
    private static final ModelRuntimeIdentityV1 IDENTITY =
        new ModelRuntimeIdentityV1("scripted", "tiny-service-fixture", "minimal", "read-only");
    private final byte[] response;
    private int calls;

    private ScriptedBuildProvider(byte[] response) {
      this.response = response.clone();
    }

    @Override
    public StructuredModelResponse generate(StructuredModelRequest request) {
      throw new AssertionError("scripted Provider must receive the raw capture observer");
    }

    @Override
    public StructuredModelResponse generate(
        StructuredModelRequest request,
        java.util.function.Consumer<StructuredModelRawCapture> rawObserver) {
      calls++;
      ImmutableBytes bytes = ImmutableBytes.copyOf(response);
      rawObserver.accept(StructuredModelRawCapture.fromActual(bytes));
      return new StructuredModelResponse(bytes, IDENTITY);
    }

    private int calls() {
      return calls;
    }
  }

  private record PhysicalFixture(
      Path workspace,
      RunStoreHandle sourceHandle,
      RunStoreHandle parentHandle,
      VerifiedSourceFileActivationRangeR0Fixture.PublishedSource publishedSource,
      PreparedVerifiedSourceTextReader sourceReader,
      SelectedSourceBasis basis,
      VerifiedSourceTextSet sourceTexts,
      VerifiedSourceTextDocument sourceDocument,
      ModulePublicationReference parentCheckpoint,
      OntologyCheckpointReader checkpointReader,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget,
      String parentTaskRef,
      String parentUseRef,
      Path parentRequestPath,
      Path parentSourceMapPath,
      OntologyP09StorageFixture.Step05 step05,
      OntologyRunInputs runInputs)
      implements AutoCloseable {
    @Override
    public void close() throws Exception {
      parentHandle.close();
      sourceHandle.close();
      deleteTree(workspace);
    }
  }
}
