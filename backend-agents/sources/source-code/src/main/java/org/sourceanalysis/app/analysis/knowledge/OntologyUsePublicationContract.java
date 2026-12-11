package org.sourceanalysis.app.analysis.knowledge;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Exact publication names for the saved-material use-reading format. Model wires stay separate. */
public final class OntologyUsePublicationContract {
  public static final String SHARED_MANIFEST_SCHEMA = "ontology-use-task-manifest-with-shared-source-bodies";
  public static final String SHARED_CATALOG_SCHEMA = "ontology-use-catalog-with-shared-task-manifest";
  public static final String SHARED_MATERIALS_MANIFEST_SCHEMA = "ontology-use-task-manifest-with-shared-materials";
  public static final String SHARED_MATERIALS_CATALOG_SCHEMA = "ontology-use-catalog-with-shared-materials";
  public static final String PRODUCER = "ontology-use-readings-from-saved-materials";
  public static final String USER_CONFIGURATION = "ontology-use-reading-from-saved-materials";
  public static final String EXECUTION_CONFIGURATION =
      "ontology-execution-scoped-use-readings-with-source-validation";
  public static final String SHARED_EXECUTION_CONFIGURATION =
      "ontology-execution-scoped-use-readings-with-shared-source-bodies";
  public static final String SEPARATED_MODEL_EVIDENCE_CONFIGURATION =
      "ontology-execution-scoped-use-readings-with-separated-model-evidence";
  public static final String SOURCE_SELECTION_EXECUTION_CONFIGURATION =
      "ontology-source-selection-reading-execution";
  public static final String SOURCE_SELECTION_COVERAGE_SCHEMA =
      "ontology-use-coverage-with-source-selection-scope";
  /** Private execution shape; public first-reading payloads keep their existing format. */
  public static final String AUTHORIZED_EXECUTION_CONFIGURATION = "ontology-execution-source-bound-authorized-campaign";
  public static final String SAVED_FRONTEND_EXECUTION_CONFIGURATION = "ontology-execution-source-bound-saved-frontend";
  private static final Map<String, String> SCHEMAS = Map.ofEntries(
      Map.entry("ontology-use-task-manifest-v2", "ontology-use-task-manifest-with-prepared-materials"),
      Map.entry("ontology-use-round-result-v2", "ontology-use-results-with-published-outcomes"),
      Map.entry("ontology-use-round-result-v3", "ontology-use-reference-results-with-program-resolution"),
      Map.entry("ontology-use-coverage-v2", "ontology-use-coverage-with-execution-scope"),
      Map.entry("ontology-use-catalog-v2", "ontology-use-catalog-with-record-dispositions"),
      Map.entry("ontology-use-source-map-v2", "ontology-use-source-map-with-prerequisite-bindings"),
      Map.entry("ontology-use-admission-v2", "ontology-use-admission-with-review-boundary"));

  private OntologyUsePublicationContract() {}

  /** Both private execution formats use the same authenticated shared-body carrier. */
  public static boolean usesSharedSourceBodyConfiguration(String schema) {
    return SHARED_EXECUTION_CONFIGURATION.equals(schema)
        || SEPARATED_MODEL_EVIDENCE_CONFIGURATION.equals(schema)
        || SOURCE_SELECTION_EXECUTION_CONFIGURATION.equals(schema);
  }

  public static boolean isSharedManifestSchema(String schema) {
    return SHARED_MANIFEST_SCHEMA.equals(schema) || SHARED_MATERIALS_MANIFEST_SCHEMA.equals(schema);
  }

  public static boolean isSharedCatalogSchema(String schema) {
    return SHARED_CATALOG_SCHEMA.equals(schema) || SHARED_MATERIALS_CATALOG_SCHEMA.equals(schema);
  }

  /** Exact physical families; the old shared carrier cannot contain the new dictionary. */
  public static String sharedCatalogSchemaForManifest(String manifestSchema) {
    if (SHARED_MANIFEST_SCHEMA.equals(manifestSchema)) return SHARED_CATALOG_SCHEMA;
    if (SHARED_MATERIALS_MANIFEST_SCHEMA.equals(manifestSchema)) return SHARED_MATERIALS_CATALOG_SCHEMA;
    throw new IllegalArgumentException("unsupported shared manifest schema");
  }

  public static String sharedManifestSchemaForCatalog(String catalogSchema) {
    if (SHARED_CATALOG_SCHEMA.equals(catalogSchema)) return SHARED_MANIFEST_SCHEMA;
    if (SHARED_MATERIALS_CATALOG_SCHEMA.equals(catalogSchema)) return SHARED_MATERIALS_MANIFEST_SCHEMA;
    throw new IllegalArgumentException("unsupported shared catalog schema");
  }

  public static CanonicalArtifactPolicyRegistry policies(CanonicalJsonCodec json) {
    String path =
        "/org/sourceanalysis/app/artifact/policies/ontology-use-readings-from-saved-materials.json";
    try (var input = OntologyUsePublicationContract.class.getResourceAsStream(path)) {
      if (input == null) {
        throw new IllegalStateException("USE_READING_POLICY_UNAVAILABLE");
      }
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(input.readAllBytes()), json);
    } catch (IOException failure) {
      throw new IllegalStateException("USE_READING_POLICY_UNAVAILABLE", failure);
    }
  }

  /** The explicit shared-body storage family; historical policy resources remain immutable. */
  public static CanonicalArtifactPolicyRegistry sharedBodyPolicies(CanonicalJsonCodec json) {
    String path = "/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json";
    try (var input = OntologyUsePublicationContract.class.getResourceAsStream(path)) {
      if (input == null) throw new IllegalStateException("USE_SHARED_BODY_POLICY_UNAVAILABLE");
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(input.readAllBytes()), json);
    } catch (IOException failure) {
      throw new IllegalStateException("USE_SHARED_BODY_POLICY_UNAVAILABLE", failure);
    }
  }

  /** Separate authorization for navigation dictionaries; no historical resource is rewritten. */
  public static CanonicalArtifactPolicyRegistry sharedMaterialPolicies(CanonicalJsonCodec json) {
    String path = "/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json";
    try (var input = OntologyUsePublicationContract.class.getResourceAsStream(path)) {
      if (input == null) throw new IllegalStateException("USE_SHARED_MATERIAL_POLICY_UNAVAILABLE");
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(input.readAllBytes()), json);
    } catch (IOException failure) {
      throw new IllegalStateException("USE_SHARED_MATERIAL_POLICY_UNAVAILABLE", failure);
    }
  }

  /** Source-selection publications have an independently named, authenticated coverage family. */
  public static CanonicalArtifactPolicyRegistry sourceSelectionPolicies(CanonicalJsonCodec json) {
    String path = "/org/sourceanalysis/app/artifact/policies/ontology-source-selection-shared-materials.json";
    try (var input = OntologyUsePublicationContract.class.getResourceAsStream(path)) {
      if (input == null) throw new IllegalStateException("USE_SOURCE_SELECTION_POLICY_UNAVAILABLE");
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(input.readAllBytes()), json);
    } catch (IOException failure) {
      throw new IllegalStateException("USE_SOURCE_SELECTION_POLICY_UNAVAILABLE", failure);
    }
  }

  public static String sourceSelectionSchema(String legacySchema) {
    return "ontology-use-coverage-v3".equals(legacySchema)
        ? SOURCE_SELECTION_COVERAGE_SCHEMA : semanticSchema(legacySchema);
  }

  /** Call only with a coverage schema authenticated from the complete publication receipt. */
  public static boolean isSourceSelectionAffectedPublication(String producer, String authenticatedCoverageSchema) {
    return PRODUCER.equals(producer) && SOURCE_SELECTION_COVERAGE_SCHEMA.equals(authenticatedCoverageSchema);
  }

  public static String semanticSchema(String legacySchema) {
    String value = SCHEMAS.get(legacySchema);
    if (value == null) {
      throw new IllegalArgumentException("unsupported use publication schema");
    }
    return value;
  }

  /** Interprets a format only after its producer, file set and policy have been authenticated. */
  public static String legacySchemaForRead(String schema) {
    if (SOURCE_SELECTION_COVERAGE_SCHEMA.equals(schema)) return "ontology-use-coverage-v3";
    if (isSharedManifestSchema(schema)) return "ontology-use-task-manifest-v2";
    if (isSharedCatalogSchema(schema)) return "ontology-use-catalog-v2";
    return SCHEMAS.entrySet().stream()
        .filter(entry -> entry.getValue().equals(schema))
        .map(Map.Entry::getKey)
        .findFirst()
        .orElse(schema);
  }

  public static boolean matchesSchema(String expected, String actual) {
    return expected.equals(actual) || expected.equals(legacySchemaForRead(actual));
  }

  /** Shared formats are accepted only under their exact semantic publication owner. */
  public static boolean matchesProducerSchema(String producer, String expected, String actual) {
    if (schemaForProducer(producer, expected).equals(actual)) return true;
    return PRODUCER.equals(producer)
        && (("ontology-use-task-manifest-v2".equals(expected) && isSharedManifestSchema(actual))
            || ("ontology-use-catalog-v2".equals(expected) && isSharedCatalogSchema(actual)));
  }

  public static boolean isCompleteScopedProducer(String producer) {
    return "v4".equals(producer) || PRODUCER.equals(producer);
  }

  public static boolean isScopedProducer(String producer) {
    return Set.of("v4", "v9", PRODUCER).contains(producer);
  }

  public static String schemaForProducer(String producer, String legacySchema) {
    return PRODUCER.equals(producer) ? semanticSchema(legacySchema) : legacySchema;
  }
}
