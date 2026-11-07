package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;

/** Installation metadata only; synthetic bodies do not prove current-correction semantics. */
class OntologyCurrentCorrectionArtifactContractTest {
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final AnalysisRunId RUN = AnalysisRunId.parse("analysis-run:" + "6".repeat(64));
  private static final List<FileContract> FILES =
      List.of(
          new FileContract("ontology-admission.json", "ADMISSION", "admission", false),
          new FileContract("ontology-catalog.json", "CATALOG", "catalog", false),
          new FileContract("ontology-coverage.json", "COVERAGE", "coverage", false),
          new FileContract("ontology-refinement.jsonl", "REFINEMENT", "log", true),
          new FileContract("ontology-source-map.jsonl", "SOURCE_MAP", "source-map", true));
  private static final List<ArtifactReference> UPSTREAM =
      List.of(
          new ArtifactReference(
              ArtifactId.parse("repository-knowledge-ontology-catalog:" + "1".repeat(64)),
              Sha256Digest.parse("2".repeat(64))),
          new ArtifactReference(
              ArtifactId.parse("repository-knowledge-ontology-source-map:" + "3".repeat(64)),
              Sha256Digest.parse("4".repeat(64))));

  @TempDir Path temporaryDirectory;

  @Test
  void installsExactV25FiveFileV3AndFreshReopensByteVerifiedMetadata() throws Exception {
    CanonicalArtifactPolicyRegistry policies = policies(ignored -> {});
    ModulePublicationReference reference;
    List<CanonicalModulePayload> expected;
    Path root = Files.createDirectory(temporaryDirectory.resolve("fresh-reopen"));
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(root)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      expected = payloads(modules, "v3");
      reference = modules.install(request("v25", policies, UPSTREAM, expected)).reference();
    }
    try (RunStoreHandle handle = RunStoreBootstrap.open(root)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      ReopenedModulePublication reopened = modules.reopen(reference);
      assertThat(reopened.receipt().moduleVersion()).isEqualTo("v25");
      assertThat(reopened.receipt().upstreamArtifacts()).containsExactlyElementsOf(UPSTREAM);
      assertThat(reopened.receipt().controls())
          .isEqualTo(OntologyP09StorageFixture.controls(policies));
      assertThat(reopened.payloads())
          .extracting(value -> value.descriptor().fileName())
          .containsExactly(
              "ontology-admission.json",
              "ontology-catalog.json",
              "ontology-coverage.json",
              "ontology-refinement.jsonl",
              "ontology-source-map.jsonl");
      assertThat(reopened.payloads())
          .extracting(value -> value.descriptor().schemaVersion())
          .containsExactly(
              "ontology-current-business-view-admission-v3",
              "ontology-current-business-view-catalog-v3",
              "ontology-current-business-view-coverage-v3",
              "ontology-current-business-view-log-v3",
              "ontology-current-business-view-source-map-v3");
      assertThat(reopened.payloads())
          .extracting(value -> value.descriptor().artifactType())
          .containsExactly(
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
              "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP");
      assertThat(reopened.payloads())
          .extracting(value -> value.descriptor().mediaType())
          .containsExactly(
              CanonicalMediaType.APPLICATION_JSON,
              CanonicalMediaType.APPLICATION_JSON,
              CanonicalMediaType.APPLICATION_JSON,
              CanonicalMediaType.APPLICATION_X_NDJSON,
              CanonicalMediaType.APPLICATION_X_NDJSON);
      assertThat(reopened.payloads())
          .extracting(VerifiedCanonicalPayload::canonicalUtf8)
          .containsExactlyElementsOf(
              expected.stream().map(CanonicalModulePayload::canonicalUtf8).toList());
    }
  }

  @Test
  void rejectsEachMissingFileAndAnyAdditionalFile() throws Exception {
    withValidStore(
        (modules, policies, valid) -> {
          for (int index = 0; index < FILES.size(); index++) {
            List<CanonicalModulePayload> missing = new ArrayList<>(valid);
            missing.remove(index);
            reject(modules, request("v25", policies, UPSTREAM, missing));
          }
          List<CanonicalModulePayload> extra = new ArrayList<>(valid);
          CanonicalModulePayload catalog = valid.get(1);
          extra.add(copy(catalog, "ontology-z-extra.json", catalog.mediaType()));
          reject(modules, request("v25", policies, UPSTREAM, extra));
        });
  }

  @Test
  void rejectsEveryMixedSchemaAndV3UnderAnyHistoricalProducer() throws Exception {
    withValidStore(
        (modules, policies, valid) -> {
          for (String oldSchema : List.of("v1", "v2")) {
            List<CanonicalModulePayload> old = payloads(modules, oldSchema);
            reject(modules, request("v25", policies, UPSTREAM, old));
            for (int index = 0; index < FILES.size(); index++) {
              List<CanonicalModulePayload> mixed = new ArrayList<>(valid);
              mixed.set(index, old.get(index));
              reject(modules, request("v25", policies, UPSTREAM, mixed));
            }
          }
          for (int version = 1; version <= 24; version++) {
            reject(modules, request("v" + version, policies, UPSTREAM, valid));
          }
          reject(modules, request("v26", policies, UPSTREAM, valid));
        });
  }

  @Test
  void preservesExactV12V1AndV13ThroughV24V2ProducerContracts() throws Exception {
    CanonicalArtifactPolicyRegistry policies = policies(ignored -> {});
    for (int version = 12; version <= 24; version++) {
      Path root = Files.createDirectory(temporaryDirectory.resolve("old-v" + version));
      try (RunStoreHandle handle = RunStoreBootstrap.openForTest(root)) {
        CanonicalModuleArtifactStore modules =
            OntologyP09StorageFixture.moduleStore(handle, policies);
        List<CanonicalModulePayload> valid = payloads(modules, version == 12 ? "v1" : "v2");
        ModuleInstallRequest request = request("v" + version, policies, UPSTREAM, valid);
        InstalledModulePublication installed = modules.install(request);
        assertThat(modules.reopen(installed.reference()).receipt().moduleVersion())
            .isEqualTo("v" + version);
      }
    }
  }

  @Test
  void rejectsWrongTypeFileIdentityAndMediaForEveryV3Payload() throws Exception {
    withValidStore(
        (modules, policies, valid) -> {
          for (int index = 0; index < FILES.size(); index++) {
            CanonicalModulePayload original = valid.get(index);
            CanonicalModulePayload other = valid.get((index + 1) % FILES.size());
            List<CanonicalModulePayload> wrongType = new ArrayList<>(valid);
            wrongType.set(index, copy(other, original.fileName(), other.mediaType()));
            reject(modules, request("v25", policies, UPSTREAM, wrongType));
            List<CanonicalModulePayload> wrongMedia = new ArrayList<>(valid);
            wrongMedia.set(
                index,
                copy(
                    original,
                    original.fileName(),
                    original.mediaType() == CanonicalMediaType.APPLICATION_JSON
                        ? CanonicalMediaType.APPLICATION_X_NDJSON
                        : CanonicalMediaType.APPLICATION_JSON));
            reject(modules, request("v25", policies, UPSTREAM, wrongMedia));
          }
        });
  }

  @Test
  void requiresEachExactPolicyAndMatchingFrozenRegistryReference() throws Exception {
    withValidStore(
        (modules, goodPolicies, valid) -> {
          for (FileContract file : FILES) {
            CanonicalArtifactPolicyRegistry missing =
                policies(
                    values -> {
                      for (int index = values.size() - 1; index >= 0; index--) {
                        if (file.schema("v3")
                            .equals(values.get(index).path("schemaVersion").asText())) {
                          values.remove(index);
                        }
                      }
                    });
            try (RunStoreHandle handle =
                RunStoreBootstrap.openForTest(
                    Files.createTempDirectory(temporaryDirectory, "missing-policy-"))) {
              CanonicalModuleArtifactStore missingStore =
                  OntologyP09StorageFixture.moduleStore(handle, missing);
              assertThatThrownBy(
                      () -> missingStore.install(request("v25", missing, UPSTREAM, valid)))
                  .isInstanceOf(ArtifactStoreException.class)
                  .hasMessage("ARTIFACT_POLICY_NOT_FOUND");
              reject(missingStore, request("v25", goodPolicies, UPSTREAM, valid));
            }
            CanonicalArtifactPolicyRegistry wrongEnvelope =
                policies(
                    values ->
                        values.forEach(
                            value -> {
                              if (file.schema("v3").equals(value.path("schemaVersion").asText())) {
                                ((ObjectNode) value)
                                    .put(
                                        "envelopeKind",
                                        file.jsonl() ? "STANDALONE_JSON" : "MODULE_ARTIFACT_JSON");
                                ((ObjectNode) value).put("mediaType", "application/json");
                              }
                            }));
            try (RunStoreHandle handle =
                RunStoreBootstrap.openForTest(
                    Files.createTempDirectory(temporaryDirectory, "wrong-envelope-"))) {
              reject(
                  OntologyP09StorageFixture.moduleStore(handle, wrongEnvelope),
                  request("v25", wrongEnvelope, UPSTREAM, valid));
            }
          }
        });
  }

  @Test
  void keepsStrictUpstreamOrderAndDuplicateRejectionForV25() throws Exception {
    withValidStore(
        (modules, policies, valid) -> {
          reject(
              modules, request("v25", policies, List.of(UPSTREAM.get(0), UPSTREAM.get(0)), valid));
          List<ArtifactReference> reversed = new ArrayList<>(UPSTREAM);
          Collections.reverse(reversed);
          reject(modules, request("v25", policies, reversed, valid));
        });
  }

  private void withValidStore(StoreCheck check) throws Exception {
    CanonicalArtifactPolicyRegistry policies = policies(ignored -> {});
    Path root = Files.createTempDirectory(temporaryDirectory, "metadata-");
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(root)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      check.run(modules, policies, payloads(modules, "v3"));
    }
  }

  private static void reject(CanonicalModuleArtifactStore modules, ModuleInstallRequest request) {
    assertThatThrownBy(() -> modules.install(request)).isInstanceOf(ArtifactStoreException.class);
  }

  private static ModuleInstallRequest request(
      String version,
      CanonicalArtifactPolicyRegistry policies,
      List<ArtifactReference> upstream,
      List<CanonicalModulePayload> payloads) {
    return new ModuleInstallRequest(
        new AnalysisStepModuleAddress(
            RUN, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
        version,
        upstream,
        OntologyP09StorageFixture.controls(policies),
        ModuleCompletionStatus.SUCCEEDED,
        List.of(),
        payloads);
  }

  private static List<CanonicalModulePayload> payloads(
      CanonicalModuleArtifactStore modules, String version) {
    return FILES.stream()
        .map(
            file -> {
              ObjectNode content =
                  JsonNodeFactory.instance
                      .objectNode()
                      .put("schemaVersion", file.schema(version))
                      .put("fixture", "synthetic-installation-metadata-only");
              return file.jsonl()
                  ? OntologyPublicationSupport.jsonlPayload(
                      modules, file.name(), file.type(), file.schema(version), List.of(content))
                  : OntologyPublicationSupport.standalonePayload(
                      modules, file.name(), file.type(), file.schema(version), content);
            })
        .toList();
  }

  private static CanonicalModulePayload copy(
      CanonicalModulePayload payload, String file, CanonicalMediaType media) {
    return new CanonicalModulePayload(
        file,
        payload.artifactType(),
        payload.schemaVersion(),
        payload.artifactId(),
        media,
        payload.canonicalUtf8());
  }

  private static CanonicalArtifactPolicyRegistry policies(Consumer<ArrayNode> change) {
    ObjectNode document =
        (ObjectNode)
            CODEC.parseCanonical(
                ImmutableBytes.copyOf(
                    OntologyP09StorageFixture.businessViewV7PolicyRegistryBytes()));
    document.remove("artifactPolicyRegistryId");
    ArrayNode values = document.withArray("policies");
    for (String version : List.of("v1", "v2", "v3")) {
      for (FileContract file : FILES) {
        values
            .addObject()
            .put("artifactType", file.type())
            .put("schemaVersion", file.schema(version))
            .put(
                "artifactIdPrefix",
                "repository-knowledge-ontology-"
                    + (file.jsonl() && file.part().equals("log") ? "refinement" : file.part()))
            .put("mediaType", file.jsonl() ? "application/x-ndjson" : "application/json")
            .put("envelopeKind", file.jsonl() ? "CANONICAL_JSONL" : "STANDALONE_JSON")
            .put("emptyJsonlAllowed", false)
            .put(
                "publicContentExposure",
                file.jsonl() ? "METADATA_ONLY" : "PATH_FREE_COMPLETE_UTF8");
      }
    }
    change.accept(values);
    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    document.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(document).copyToByteArray()))));
    return CanonicalArtifactPolicyRegistry.load(CODEC.encodeCanonical(document), CODEC);
  }

  private record FileContract(String name, String suffix, String part, boolean jsonl) {
    String type() {
      return "REPOSITORY_KNOWLEDGE_ONTOLOGY_" + suffix;
    }

    String schema(String version) {
      return "ontology-current-business-view-" + part + "-" + version;
    }
  }

  @FunctionalInterface
  private interface StoreCheck {
    void run(
        CanonicalModuleArtifactStore modules,
        CanonicalArtifactPolicyRegistry policies,
        List<CanonicalModulePayload> valid)
        throws Exception;
  }
}
