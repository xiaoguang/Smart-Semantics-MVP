package org.sourceanalysis.app.analysis.interpretation;

import java.io.IOException;
import java.util.Map;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Exact publication names for reviewed activities and their derived business processes. */
public final class BusinessReadingPublicationContract {

  public static final String CONFIGURATION = "repository-run-with-reviewed-business-publications";
  public static final String ACTIVITY_PRODUCER = "source-reviewed-activities-with-packet-completion";
  public static final String PROCESS_PRODUCER = "reviewed-business-processes-with-source-index";
  public static final String ACTIVITY_COVERAGE = "activity-coverage-with-packet-completion";
  public static final String ACTIVITIES = "source-reviewed-activities";

  private static final Map<String, String> PROCESS_SCHEMAS = Map.of(
      "REPOSITORY_KNOWLEDGE_BUSINESS_PROCESS_CATALOG", "reviewed-business-process-catalog",
      "REPOSITORY_KNOWLEDGE_PROCESS_COVERAGE", "reviewed-business-process-coverage",
      "REPOSITORY_KNOWLEDGE_BUSINESS_PROCESSES_MARKDOWN", "reviewed-business-process-markdown",
      "REPOSITORY_KNOWLEDGE_SOURCE_REFERENCES", "business-process-source-references",
      "REPOSITORY_KNOWLEDGE_BUSINESS_PROCESS_SOURCES_MARKDOWN", "business-process-source-index");

  private BusinessReadingPublicationContract() {}

  public static String processSchema(String artifactType) {
    String schema = PROCESS_SCHEMAS.get(artifactType);
    if (schema == null) {
      throw new IllegalArgumentException("BUSINESS_PROCESS_ARTIFACT_TYPE_INVALID");
    }
    return schema;
  }

  public static CanonicalArtifactPolicyRegistry policies(CanonicalJsonCodec json) {
    String resource = "/org/sourceanalysis/app/artifact/policies/reviewed-business-publications.json";
    try (var input = BusinessReadingPublicationContract.class.getResourceAsStream(resource)) {
      if (input == null) {
        throw new IllegalStateException("BUSINESS_READING_POLICY_UNAVAILABLE");
      }
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(input.readAllBytes()), json);
    } catch (IOException failure) {
      throw new IllegalStateException("BUSINESS_READING_POLICY_UNAVAILABLE", failure);
    }
  }
}
