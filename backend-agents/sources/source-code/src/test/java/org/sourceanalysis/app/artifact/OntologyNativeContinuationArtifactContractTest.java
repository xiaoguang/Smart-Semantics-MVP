package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyNativeReadingHandoff;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRunOutput;

/** Real five-file Store boundaries; the metadata fixture is not a fabricated verified capability. */
class OntologyNativeContinuationArtifactContractTest {
  @TempDir Path temporary;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final AnalysisRunId RUN = AnalysisRunId.parse("analysis-run:" + "7".repeat(64));
  private static final ArtifactReference INPUT = new ArtifactReference(
      ArtifactId.parse("model-job-execution-config:" + "1".repeat(64)), Sha256Digest.parse("1".repeat(64)));

  @Test void continuationPublicationAcceptsOnlyTheTwoExactRecipeViewPairs() throws Exception {
    String legacyRecipe = "issue-guided-native-reviews-with-retained-reference-cores";
    String legacyView = "ontology-native-view-with-retained-reference-cores";
    String relationSetRecipe = "native-reviews-with-relation-set-replacements-and-retained-cores";
    String relationSetView = "ontology-native-view-with-reviewed-relation-sets";
    assertThat(accepts(legacyRecipe, legacyView)).isTrue();
    assertThat(accepts(relationSetRecipe, relationSetView)).isTrue();
    assertThat(accepts(legacyRecipe, relationSetView)).isFalse();
    assertThat(accepts(relationSetRecipe, legacyView)).isFalse();
    assertThat(accepts("unknown-recipe", relationSetView)).isFalse();
    assertThat(accepts(relationSetRecipe, "unknown-view")).isFalse();
    assertThat(accepts(null, relationSetView)).isFalse();
    assertThat(accepts(relationSetRecipe, null)).isFalse();
  }

  @Test void existingPolicyStoresTheRelationSetPairWithoutChangingTheFiveFiles() throws Exception {
    var policies = OntologyNativeReadingHandoff.publicationPolicies(JSON, true);
    Path root = Files.createDirectory(temporary.resolve("relation-set-policy"));
    ModulePublicationReference checkpoint;
    try (var handle = RunStoreBootstrap.openForTest(root)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      checkpoint = install(modules, policies, "native-reviews-with-relation-set-replacements-and-retained-cores",
          "ontology-native-view-with-reviewed-relation-sets");
    }
    try (var handle = RunStoreBootstrap.open(root)) {
      var reopened = OntologyP09StorageFixture.moduleStore(handle, policies).reopen(checkpoint);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo(OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER);
      assertThat(reopened.receipt().upstreamArtifacts()).containsExactly(INPUT);
      assertThat(reopened.payloads()).extracting(p -> p.descriptor().fileName()).containsExactlyInAnyOrder(
          OntologyCatalogPublisher.CATALOG_FILE, OntologyCatalogPublisher.COVERAGE_FILE, OntologyCatalogPublisher.ADMISSION_FILE,
          OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.SOURCE_MAP_FILE);
      var catalog = reopened.payloads().stream().filter(p -> p.descriptor().fileName().equals(OntologyCatalogPublisher.CATALOG_FILE)).findFirst().orElseThrow();
      var body = JSON.parseCanonical(catalog.canonicalUtf8());
      assertThat(body.path("recipeVersion").asText()).isEqualTo("native-reviews-with-relation-set-replacements-and-retained-cores");
      assertThat(body.at("/derivedView/schemaVersion").asText()).isEqualTo("ontology-native-view-with-reviewed-relation-sets");
    }
  }

  @Test void existingIssueGuidedPolicyStoresTheExactNewRecipeWithoutANewProducer() throws Exception {
    var policies = OntologyNativeReadingHandoff.publicationPolicies(JSON, true);
    Path root = Files.createDirectory(temporary.resolve("outer-policy"));
    ModulePublicationReference checkpoint;
    try (var handle = RunStoreBootstrap.openForTest(root)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      checkpoint = install(modules, policies);
    }
    try (var handle = RunStoreBootstrap.open(root)) {
      var reopened = OntologyP09StorageFixture.moduleStore(handle, policies).reopen(checkpoint);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo(OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER);
      assertThat(reopened.payloads()).hasSize(5);
      var catalog = reopened.payloads().stream().filter(p -> p.descriptor().fileName().equals(OntologyCatalogPublisher.CATALOG_FILE)).findFirst().orElseThrow();
      assertThat(JSON.parseCanonical(catalog.canonicalUtf8()).path("recipeVersion").asText())
          .isEqualTo("issue-guided-native-reviews-with-retained-reference-cores");
    }
  }

  @Test void bothReaderEntrypointsRejectWholeValuesAndRequireAuthorityForJson() throws Exception {
    var policies = OntologyNativeReadingHandoff.publicationPolicies(JSON, true);
    try (var handle = RunStoreBootstrap.openForTest(Files.createDirectory(temporary.resolve("reader")))) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      var checkpoint = install(modules, policies);
      AtomicInteger verifications = new AtomicInteger();
      Supplier<OntologyReviewedComposition.VerifiedNativeContinuation> verifier = () -> {verifications.incrementAndGet(); return null;};
      OntologyArtifactReader reader = (OntologyArtifactReader) invoke(OntologyArtifactReader.class, null, "forNativeContinuation",
          new Class<?>[] {CanonicalModuleArtifactStore.class, CanonicalAnalysisStepArtifactStore.class, Supplier.class, ArtifactReference.class},
          modules, steps, verifier, INPUT);
      AnalysisRunOutput output = output(checkpoint);
      for (var key : List.of(BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML,
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN, BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING)) {
        assertThatThrownBy(() -> reader.read(RUN, checkpoint, key, 1_048_576))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("PARTIAL_VALUE_NOT_SUPPORTED");
        assertThatThrownBy(() -> reader.read(RUN, output, key, 1_048_576))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("PARTIAL_VALUE_NOT_SUPPORTED");
      }
      assertThat(verifications).hasValue(0);
      assertThatThrownBy(() -> reader.read(RUN, checkpoint, BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 1_048_576))
          .isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> reader.read(RUN, output, BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 1_048_576))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(verifications).hasValue(2);
    }
  }

  @Test void publisherCannotInstallAContinuationWithoutAnIssuedCapability() throws Exception {
    var policies = OntologyNativeReadingHandoff.publicationPolicies(JSON, true);
    try (var handle = RunStoreBootstrap.openForTest(Files.createDirectory(temporary.resolve("publisher")))) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var publisher = new OntologyCatalogPublisher(modules, OntologyP09StorageFixture.stepStore(handle, policies), modules, OntologyP09StorageFixture.controls(policies));
      assertThatThrownBy(() -> invoke(OntologyCatalogPublisher.class, publisher, "publishNativeContinuation",
          new Class<?>[] {AnalysisRunId.class, ArtifactControls.class, OntologyReviewedComposition.VerifiedNativeContinuation.class, ArtifactReference.class},
          RUN, OntologyP09StorageFixture.controls(policies), null, INPUT))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test void cumulativeReaderRequiresFreshAuthorityAndRejectsWholeViews() throws Exception {
    var policies = OntologyNativeReadingHandoff.publicationPolicies(JSON, true);
    try (var handle = RunStoreBootstrap.openForTest(Files.createDirectory(temporary.resolve("cumulative-reader")))) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      var checkpoint = install(modules, policies, "issue-guided-cumulative-native-reviews",
          "ontology-cumulative-reviewed-business-view");
      assertThat(accepts("issue-guided-cumulative-native-reviews", "ontology-cumulative-reviewed-business-view")).isFalse();
      AtomicInteger verifications = new AtomicInteger();
      Supplier<Object> verifier = () -> { verifications.incrementAndGet(); return null; };
      OntologyArtifactReader reader = (OntologyArtifactReader) invoke(OntologyArtifactReader.class, null, "forCumulativeNative",
          new Class<?>[] {CanonicalModuleArtifactStore.class, CanonicalAnalysisStepArtifactStore.class, Supplier.class, ArtifactReference.class},
          modules, steps, verifier, INPUT);
      AnalysisRunOutput output = output(checkpoint);
      for (var key : List.of(BusinessOutputArtifactKey.ONTOLOGY_VIEW_HTML, BusinessOutputArtifactKey.ONTOLOGY_CANDIDATE_VIEW_HTML,
          BusinessOutputArtifactKey.ONTOLOGY_VIEW_MARKDOWN, BusinessOutputArtifactKey.ONTOLOGY_BUSINESS_READING)) {
        assertThatThrownBy(() -> reader.read(RUN, checkpoint, key, 1_048_576))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("PARTIAL_VALUE_NOT_SUPPORTED");
        assertThatThrownBy(() -> reader.read(RUN, output, key, 1_048_576))
            .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("PARTIAL_VALUE_NOT_SUPPORTED");
      }
      assertThat(verifications).hasValue(0);
      assertThatThrownBy(() -> reader.read(RUN, checkpoint, BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 1_048_576))
          .isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> reader.read(RUN, output, BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 1_048_576))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(verifications).hasValue(2);
    }
  }

  @Test void cumulativePublisherRequiresIssuedCapability() throws Exception {
    var policies = OntologyNativeReadingHandoff.publicationPolicies(JSON, true);
    try (var handle = RunStoreBootstrap.openForTest(Files.createDirectory(temporary.resolve("cumulative-publisher")))) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var publisher = new OntologyCatalogPublisher(modules, OntologyP09StorageFixture.stepStore(handle, policies), modules,
          OntologyP09StorageFixture.controls(policies));
      Class<?> authority = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition$VerifiedCumulativeNative");
      assertThatThrownBy(() -> invoke(OntologyCatalogPublisher.class, publisher, "publishCumulativeNative",
          new Class<?>[] {AnalysisRunId.class, ArtifactControls.class, authority, ArtifactReference.class},
          RUN, OntologyP09StorageFixture.controls(policies), null, INPUT))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  private static ModulePublicationReference install(CanonicalModuleArtifactStore modules, CanonicalArtifactPolicyRegistry policies) {
    return install(modules, policies, OntologyReviewedComposition.NATIVE_CONTINUATION_RECIPE,
        OntologyReviewedComposition.NATIVE_CONTINUATION_VIEW);
  }

  private static ModulePublicationReference install(CanonicalModuleArtifactStore modules, CanonicalArtifactPolicyRegistry policies,
      String recipe, String view) {
    List<CanonicalModulePayload> payloads = new ArrayList<>();
    String[] files = {OntologyCatalogPublisher.CATALOG_FILE, OntologyCatalogPublisher.COVERAGE_FILE, OntologyCatalogPublisher.ADMISSION_FILE,
        OntologyCatalogPublisher.REFINEMENT_FILE, OntologyCatalogPublisher.SOURCE_MAP_FILE};
    String[] types = {OntologyCatalogPublisher.CATALOG_TYPE, OntologyCatalogPublisher.COVERAGE_TYPE, OntologyCatalogPublisher.ADMISSION_TYPE,
        OntologyCatalogPublisher.REFINEMENT_TYPE, OntologyCatalogPublisher.SOURCE_MAP_TYPE};
    String[] parts = {"catalog", "coverage", "admission", "log", "source-map"};
    for (int i = 0; i < files.length; i++) {
      String schema = OntologyNativeReadingHandoff.publicationSchema(parts[i], true);
      ObjectNode body = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema);
      if (i == 0) body.put("recipeVersion", recipe).putObject("derivedView").put("schemaVersion", view);
      if (i >= 3) body.put("artifactType", types[i]);
      payloads.add(i < 3 ? OntologyPublicationSupport.standalonePayload(modules, files[i], types[i], schema, body)
          : OntologyPublicationSupport.jsonlPayload(modules, files[i], types[i], schema, List.of(body)));
    }
    payloads.sort(java.util.Comparator.comparing(CanonicalModulePayload::fileName));
    return modules.install(new ModuleInstallRequest(new AnalysisStepModuleAddress(RUN, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        OntologyNativeReadingHandoff.ISSUE_GUIDED_PRODUCER, List.of(INPUT), OntologyP09StorageFixture.controls(policies),
        ModuleCompletionStatus.SUCCEEDED_WITH_GAPS, List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"), payloads)).reference();
  }

  private static boolean accepts(String recipe, String view) throws Exception {
    return (boolean) invoke(OntologyReviewedComposition.class, null, "isNativeContinuationPublication",
        new Class<?>[] {String.class, String.class}, recipe, view);
  }

  private static AnalysisRunOutput output(ModulePublicationReference checkpoint) {
    var source = step(AnalysisStepKey.VERIFIED_SOURCE_INVENTORY, '2');
    return AnalysisRunOutput.ontology(new OntologyRunOutput(OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG, null, checkpoint,
        step(AnalysisStepKey.BUSINESS_FLOWS, '3'), EntryEvidenceCanonicalStoreContractTest.preparedBasis(source, '4'),
        "5".repeat(64), true, false, false, "PARTIAL_SUPPORTED"));
  }

  private static AnalysisStepPublicationReference step(AnalysisStepKey key, char digit) {
    String hash = String.valueOf(digit).repeat(64);
    return new AnalysisStepPublicationReference(new AnalysisStepPublicationAddress(RUN, key), AnalysisStepArtifactRoot.parse("analysis-step-root:" + hash),
        AnalysisStepReceiptId.parse("analysis-step-receipt:" + hash), Sha256Digest.parse(hash));
  }

  private static Object invoke(Class<?> type, Object target, String name, Class<?>[] types, Object... args) throws Exception {
    Method method;
    try {method = type.getDeclaredMethod(name, types);}
    catch (NoSuchMethodException missing) {throw new AssertionError("Required continuation publication consumer missing: " + name, missing);}
    method.setAccessible(true);
    try {return method.invoke(target, args);}
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw failure;
    }
  }
}
