package org.sourceanalysis.app.artifact;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyReadingProjector;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointPublisher;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Test-only bridge exposing the existing T10 filesystem fixtures to the ontology test package. */
public final class OntologyP09StorageFixture {
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  private OntologyP09StorageFixture() {}

  public static CanonicalArtifactPolicyRegistry policies() {
    ObjectNode registry =
        (ObjectNode)
            CODEC.parseCanonical(OntologyT10CanonicalStoreContractTest.policyRegistryBytes(CODEC));
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode values = (ArrayNode) unsigned.withArray("policies");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST",
        "ontology-use-task-manifest-v1",
        "flow-interpretation-ontology-task-manifest",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS",
        "ontology-use-round-result-v1",
        "flow-interpretation-ontology-single-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v1",
        "flow-interpretation-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-use-catalog-v1",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
        "ontology-use-round-result-v1",
        "repository-knowledge-ontology-pair-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v1",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-use-source-map-v1",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-use-admission-v1",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(unsigned).copyToByteArray()))));
    return CanonicalArtifactPolicyRegistry.load(CODEC.encodeCanonical(unsigned), CODEC);
  }

  /** Returns the existing registry plus only the scoped Step06 v4 policy combinations. */
  public static CanonicalArtifactPolicyRegistry policiesWithScopedStep06V4() {
    ObjectNode registry =
        (ObjectNode)
            CODEC.parseCanonical(OntologyT10CanonicalStoreContractTest.policyRegistryBytes(CODEC));
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode values = (ArrayNode) unsigned.withArray("policies");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST",
        "ontology-use-task-manifest-v1",
        "flow-interpretation-ontology-task-manifest",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS",
        "ontology-use-round-result-v1",
        "flow-interpretation-ontology-single-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v1",
        "flow-interpretation-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-use-catalog-v1",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
        "ontology-use-round-result-v1",
        "repository-knowledge-ontology-pair-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v1",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-use-source-map-v1",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-use-admission-v1",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST",
        "ontology-use-task-manifest-v2",
        "flow-interpretation-ontology-task-manifest",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS",
        "ontology-use-round-result-v2",
        "flow-interpretation-ontology-single-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v2",
        "flow-interpretation-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(unsigned).copyToByteArray()))));
    return CanonicalArtifactPolicyRegistry.load(CODEC.encodeCanonical(unsigned), CODEC);
  }

  /** Returns the existing registry plus the exact five scoped Step07 v4 policy combinations. */
  public static CanonicalArtifactPolicyRegistry policiesWithScopedStep07V4() {
    ObjectNode registry =
        (ObjectNode)
            CODEC.parseCanonical(OntologyT10CanonicalStoreContractTest.policyRegistryBytes(CODEC));
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode values = (ArrayNode) unsigned.withArray("policies");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-use-catalog-v2",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
        "ontology-use-round-result-v2",
        "repository-knowledge-ontology-pair-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v2",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-use-source-map-v2",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-use-admission-v2",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(unsigned).copyToByteArray()))));
    return CanonicalArtifactPolicyRegistry.load(CODEC.encodeCanonical(unsigned), CODEC);
  }

  /** Returns one registry with exactly the three Step06 v4 and five Step07 v4 policies. */
  public static CanonicalArtifactPolicyRegistry policiesWithScopedStep06AndStep07V4() {
    return CanonicalArtifactPolicyRegistry.load(
        ImmutableBytes.copyOf(policiesWithScopedStep06AndStep07V4Bytes()), CODEC);
  }

  /** Returns the canonical bytes for the exact registry used by the scoped Step05 fixture. */
  public static byte[] policiesWithScopedStep06AndStep07V4Bytes() {
    ObjectNode registry =
        (ObjectNode)
            CODEC.parseCanonical(OntologyT10CanonicalStoreContractTest.policyRegistryBytes(CODEC));
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode values = (ArrayNode) unsigned.withArray("policies");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST",
        "ontology-use-task-manifest-v2",
        "flow-interpretation-ontology-task-manifest",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS",
        "ontology-use-round-result-v2",
        "flow-interpretation-ontology-single-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v2",
        "flow-interpretation-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-use-catalog-v2",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
        "ontology-use-round-result-v2",
        "repository-knowledge-ontology-pair-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v2",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-use-source-map-v2",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-use-admission-v2",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(unsigned).copyToByteArray()))));
    return CODEC.encodeCanonical(unsigned).copyToByteArray();
  }

  /** Returns the scoped Step07 v4 registry plus the exact five refined v5 policies. */
  public static CanonicalArtifactPolicyRegistry policiesWithScopedStep07V4AndRefinementV5() {
    return CanonicalArtifactPolicyRegistry.load(
        ImmutableBytes.copyOf(scopedRefinementPolicyBytes()), CODEC);
  }

  public static byte[] scopedRefinementPolicyBytes() {
    ObjectNode registry =
        (ObjectNode)
            CODEC.parseCanonical(OntologyT10CanonicalStoreContractTest.policyRegistryBytes(CODEC));
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode values = (ArrayNode) unsigned.withArray("policies");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-use-catalog-v2",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
        "ontology-use-round-result-v2",
        "repository-knowledge-ontology-pair-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v2",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-use-source-map-v2",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-use-admission-v2",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-refinement-catalog-v2",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-refinement-coverage-v2",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
        "ontology-refinement-log-v2",
        "repository-knowledge-ontology-refinement",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-refinement-source-map-v2",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-refinement-admission-v2",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(unsigned).copyToByteArray()))));
    return CODEC.encodeCanonical(unsigned).copyToByteArray();
  }

  public static CanonicalArtifactPolicyRegistry policiesWithSemanticUseReadings(byte[] baseBytes)
      throws java.io.IOException {
    ObjectNode registry = (ObjectNode) CODEC.parseCanonical(ImmutableBytes.copyOf(baseBytes));
    registry.remove("artifactPolicyRegistryId");
    ArrayNode policies = (ArrayNode) registry.get("policies");
    try (var input = OntologyP09StorageFixture.class.getResourceAsStream(
        "/org/sourceanalysis/app/artifact/policies/ontology-use-readings-from-saved-materials.json")) {
      if (input == null) throw new java.io.IOException("semantic fixture policy unavailable");
      ObjectNode named = (ObjectNode) CODEC.parseCanonical(ImmutableBytes.copyOf(input.readAllBytes()));
      named.withArray("policies").forEach(value -> policies.add(value.deepCopy()));
    }
    List<com.fasterxml.jackson.databind.JsonNode> sorted = new ArrayList<>();
    policies.forEach(sorted::add);
    sorted.sort(Comparator.comparing((com.fasterxml.jackson.databind.JsonNode row) -> row.path("artifactType").asText())
        .thenComparing(row -> row.path("schemaVersion").asText()));
    policies.removeAll(); sorted.forEach(policies::add);
    registry.put("artifactPolicyRegistryId", "artifact-policy-registry:"
        + OntologyT10CanonicalStoreContractTest.digest(OntologyT10CanonicalStoreContractTest.concat(
            OntologyT10CanonicalStoreContractTest.frame("canonical-artifact-policy-registry-id-v2"),
            OntologyT10CanonicalStoreContractTest.frame(CODEC.encodeCanonical(registry).copyToByteArray()))));
    return CanonicalArtifactPolicyRegistry.load(CODEC.encodeCanonical(registry), CODEC);
  }

  /** Returns the scoped Step07 v4 registry plus the five business-view producer-v7 schemas. */
  public static CanonicalArtifactPolicyRegistry policiesWithScopedStep07V4AndBusinessViewV7() {
    return CanonicalArtifactPolicyRegistry.load(
        ImmutableBytes.copyOf(businessViewV7PolicyRegistryBytes()), CODEC);
  }

  /** Canonical registry bytes for a configured business-view v7 output policy. */
  public static byte[] businessViewV7PolicyRegistryBytes() {
    ObjectNode registry =
        (ObjectNode)
            CODEC.parseCanonical(OntologyT10CanonicalStoreContractTest.policyRegistryBytes(CODEC));
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode values = (ArrayNode) unsigned.withArray("policies");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-use-catalog-v2",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
        "ontology-use-round-result-v2",
        "repository-knowledge-ontology-pair-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v2",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-use-source-map-v2",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-use-admission-v2",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
        "ontology-refinement-catalog-v3",
        "repository-knowledge-ontology-catalog",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-refinement-coverage-v3",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
        "ontology-refinement-log-v3",
        "repository-knowledge-ontology-refinement",
        "application/x-ndjson",
        "CANONICAL_JSONL",
        "METADATA_ONLY");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
        "ontology-refinement-source-map-v3",
        "repository-knowledge-ontology-source-map",
        "application/x-ndjson",
        "CANONICAL_JSONL",
        "METADATA_ONLY");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
        "ontology-refinement-admission-v3",
        "repository-knowledge-ontology-admission",
        "application/json",
        "STANDALONE_JSON");
    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(unsigned).copyToByteArray()))));
    return CODEC.encodeCanonical(unsigned).copyToByteArray();
  }

  /** Adds the affected-catalog coverage and pair-results v3 policies to the business-view v7 set. */
  public static byte[] affectedCatalogV9PolicyRegistryBytes() {
    ObjectNode registry =
        (ObjectNode)
            CODEC.parseCanonical(
                ImmutableBytes.copyOf(businessViewV7PolicyRegistryBytes()));
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode values = (ArrayNode) unsigned.withArray("policies");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v3",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
        "ontology-use-round-result-v3",
        "repository-knowledge-ontology-pair-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");

    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(unsigned).copyToByteArray()))));
    return CODEC.encodeCanonical(unsigned).copyToByteArray();
  }

  /** Adds only the affected LOCAL v9 coverage policy; the three published file identities stay fixed. */
  public static byte[] affectedSingleV9PolicyRegistryBytes() {
    ObjectNode registry =
        (ObjectNode)
            CODEC.parseCanonical(
                ImmutableBytes.copyOf(businessViewV7PolicyRegistryBytes()));
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode values = (ArrayNode) unsigned.withArray("policies");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST",
        "ontology-use-task-manifest-v2",
        "flow-interpretation-ontology-task-manifest",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS",
        "ontology-use-round-result-v2",
        "flow-interpretation-ontology-single-results",
        "application/x-ndjson",
        "CANONICAL_JSONL");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v3",
        "flow-interpretation-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");

    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(unsigned).copyToByteArray()))));
    return CODEC.encodeCanonical(unsigned).copyToByteArray();
  }

  /**
   * Registry for a native V16 prerequisite chain that publishes both Step 06 and Step 07 V9
   * coverage. The configured Step 06 v4 policies are still added by the runtime fixture; this
   * composition adds only the two new coverage-v3 keys on top of the unchanged business-view v7
   * registry, avoiding duplicate Step 06 manifest/result policies.
   */
  public static byte[] affectedCatalogAndSingleV9PolicyRegistryBytes() {
    ObjectNode registry =
        (ObjectNode)
            CODEC.parseCanonical(
                ImmutableBytes.copyOf(businessViewV7PolicyRegistryBytes()));
    ObjectNode unsigned = registry.deepCopy();
    unsigned.remove("artifactPolicyRegistryId");
    ArrayNode values = (ArrayNode) unsigned.withArray("policies");
    policy(
        values,
        "FLOW_INTERPRETATION_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v3",
        "flow-interpretation-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");
    policy(
        values,
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
        "ontology-use-coverage-v3",
        "repository-knowledge-ontology-coverage",
        "application/json",
        "STANDALONE_JSON");

    List<ObjectNode> sorted = new ArrayList<>();
    values.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    values.removeAll();
    sorted.forEach(values::add);
    unsigned.put(
        "artifactPolicyRegistryId",
        "artifact-policy-registry:"
            + OntologyT10CanonicalStoreContractTest.digest(
                OntologyT10CanonicalStoreContractTest.concat(
                    OntologyT10CanonicalStoreContractTest.frame(
                        "canonical-artifact-policy-registry-id-v2"),
                    OntologyT10CanonicalStoreContractTest.frame(
                        CODEC.encodeCanonical(unsigned).copyToByteArray()))));
    return CODEC.encodeCanonical(unsigned).copyToByteArray();
  }

  public static ArtifactControls controls(CanonicalArtifactPolicyRegistry policies) {
    return EntryEvidenceCanonicalStoreContractTest.controls(policies);
  }

  public static CanonicalModuleArtifactStore moduleStore(
      RunStoreHandle handle, CanonicalArtifactPolicyRegistry policies) {
    return OntologyT10CanonicalStoreContractTest.moduleStore(handle, policies, 32);
  }

  public static CanonicalAnalysisStepArtifactStore stepStore(
      RunStoreHandle handle, CanonicalArtifactPolicyRegistry policies) {
    return OntologyT10CanonicalStoreContractTest.stepStore(handle, policies, 32);
  }

  public static Step05 frozenStep05(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies)
      throws Exception {
    OntologyT10CanonicalStoreContractTest.Step05Fixture fixture =
        OntologyT10CanonicalStoreContractTest.frozenStep05(modules, steps, controls, policies);
    return new Step05(
        fixture.stepReference(),
        fixture.publisherModuleReference(),
        fixture.sourceBasis(),
        fixture.corpus());
  }

  /** Reuses the Step05 fixture with a caller's genuinely reopened selected source basis. */
  public static Step05 frozenStep05(
      CanonicalModuleArtifactStore modules,
      CanonicalAnalysisStepArtifactStore steps,
      ArtifactControls controls,
      CanonicalArtifactPolicyRegistry policies,
      SelectedSourceBasis sourceBasis)
      throws Exception {
    OntologyT10CanonicalStoreContractTest.Step05Fixture fixture =
        OntologyT10CanonicalStoreContractTest.frozenStep05(
            modules, steps, controls, policies, sourceBasis);
    return new Step05(
        fixture.stepReference(),
        fixture.publisherModuleReference(),
        fixture.sourceBasis(),
        fixture.corpus());
  }

  public static ModulePublicationReference publishLegacyCheckpoint(
      CanonicalModuleArtifactStore modules, Step05 fixture, ArtifactControls controls) {
    OntologyTaskManifest manifest =
        OntologyT10CanonicalStoreContractTest.manifest(fixture.corpus());
    OntologyRoundResultSet results = OntologyT10CanonicalStoreContractTest.singleResults(manifest);
    return new OntologyCheckpointPublisher(modules)
        .publishSingles(
            OntologyT10CanonicalStoreContractTest.RUN,
            controls,
            fixture.stepReference(),
            fixture.sourceBasis(),
            manifest,
            results);
  }

  public static SelectedSourceBasis wrongBasis(Step05 fixture) {
    return EntryEvidenceCanonicalStoreContractTest.preparedBasis(fixture.stepReference(), '0');
  }

  /** Returns the actual v2 use manifest planned from the frozen Step05 fixture. */
  public static UseTaskManifest useManifest(Step05 fixture) {
    OntologyProfile profile =
        new OntologyProfile(Set.of(), false, Set.of(), 1, 20, 10, 20, 1_000_000, 1_000_000);
    return OntologyTaskPlanner.planUses(
        fixture.corpus(), new OntologyReadingProjector().prepareUses(fixture.corpus()), profile);
  }

  public record Step05(
      AnalysisStepPublicationReference stepReference,
      ModulePublicationReference publisherModuleReference,
      SelectedSourceBasis sourceBasis,
      OntologyEvidenceCorpus corpus) {}

  private static void policy(
      ArrayNode values,
      String artifactType,
      String schemaVersion,
      String prefix,
      String mediaType,
      String envelopeKind) {
    policy(
        values,
        artifactType,
        schemaVersion,
        prefix,
        mediaType,
        envelopeKind,
        "PATH_FREE_COMPLETE_UTF8");
  }

  private static void policy(
      ArrayNode values,
      String artifactType,
      String schemaVersion,
      String prefix,
      String mediaType,
      String envelopeKind,
      String publicContentExposure) {
    values
        .addObject()
        .put("artifactType", artifactType)
        .put("schemaVersion", schemaVersion)
        .put("artifactIdPrefix", prefix)
        .put("mediaType", mediaType)
        .put("envelopeKind", envelopeKind)
        .put("emptyJsonlAllowed", false)
        .put("publicContentExposure", publicContentExposure);
  }
}
