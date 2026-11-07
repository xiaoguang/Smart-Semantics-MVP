package org.sourceanalysis.app.analysis.knowledge;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Exact publication names for the saved-material use-reading format. Model wires stay separate. */
public final class OntologyUsePublicationContract {
  public static final String PRODUCER = "ontology-use-readings-from-saved-materials";
  public static final String USER_CONFIGURATION = "ontology-use-reading-from-saved-materials";
  public static final String EXECUTION_CONFIGURATION =
      "ontology-execution-scoped-use-readings-with-source-validation";
  private static final Map<String, String> SCHEMAS = Map.ofEntries(
      Map.entry("ontology-use-task-manifest-v2", "ontology-use-task-manifest-with-prepared-materials"),
      Map.entry("ontology-use-round-result-v2", "ontology-use-results-with-published-outcomes"),
      Map.entry("ontology-use-round-result-v3", "ontology-use-reference-results-with-program-resolution"),
      Map.entry("ontology-use-coverage-v2", "ontology-use-coverage-with-execution-scope"),
      Map.entry("ontology-use-catalog-v2", "ontology-use-catalog-with-record-dispositions"),
      Map.entry("ontology-use-source-map-v2", "ontology-use-source-map-with-prerequisite-bindings"),
      Map.entry("ontology-use-admission-v2", "ontology-use-admission-with-review-boundary"));

  private OntologyUsePublicationContract() {}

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

  public static String semanticSchema(String legacySchema) {
    String value = SCHEMAS.get(legacySchema);
    if (value == null) {
      throw new IllegalArgumentException("unsupported use publication schema");
    }
    return value;
  }

  /** Interprets a format only after its producer, file set and policy have been authenticated. */
  public static String legacySchemaForRead(String schema) {
    return SCHEMAS.entrySet().stream()
        .filter(entry -> entry.getValue().equals(schema))
        .map(Map.Entry::getKey)
        .findFirst()
        .orElse(schema);
  }

  public static boolean matchesSchema(String expected, String actual) {
    return expected.equals(actual) || expected.equals(legacySchemaForRead(actual));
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
