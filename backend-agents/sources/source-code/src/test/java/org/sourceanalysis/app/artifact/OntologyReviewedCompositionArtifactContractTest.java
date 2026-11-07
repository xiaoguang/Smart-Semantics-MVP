package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;

/** Real canonical installation and reopen; these small bodies test metadata, not business semantics. */
class OntologyReviewedCompositionArtifactContractTest {
  @TempDir Path temporary;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final List<String> PARTS = List.of("admission", "catalog", "coverage", "log", "source-map");
  private static final List<String> FILES = List.of("ontology-admission.json", "ontology-catalog.json", "ontology-coverage.json", "ontology-refinement.jsonl", "ontology-source-map.jsonl");
  private static final List<String> TYPES = List.of("ADMISSION", "CATALOG", "COVERAGE", "REFINEMENT", "SOURCE_MAP");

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
