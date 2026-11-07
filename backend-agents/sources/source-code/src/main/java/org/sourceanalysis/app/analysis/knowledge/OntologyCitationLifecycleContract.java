package org.sourceanalysis.app.analysis.knowledge;

import java.io.IOException;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Exact publication formats shared by two independently authenticated citation recipes. */
public final class OntologyCitationLifecycleContract {
  public static final String PRODUCER = "ontology-citation-lifecycle";
  public static final String LIVE_PLAN = "ontology-plan-reviewed-live-citation-replacement";
  public static final String HISTORY_PLAN = "ontology-plan-adopted-citation-history-migration";
  public static final String LIVE_CONFIGURATION = "ontology-execution-reviewed-live-citation-replacement";
  public static final String HISTORY_CONFIGURATION = "ontology-execution-adopted-citation-history-migration";

  private OntologyCitationLifecycleContract() {}

  public static String schema(String part) {
    return switch (part) {
      case "catalog" -> "ontology-catalog-with-citation-lifecycle";
      case "coverage" -> "ontology-coverage-with-citation-lifecycle";
      case "admission" -> "ontology-admission-with-citation-lifecycle";
      case "log" -> "ontology-refinement-log-with-citation-lifecycle";
      case "source-map" -> "ontology-source-map-with-citation-lifecycle";
      default -> throw new IllegalArgumentException("UNKNOWN_CITATION_LIFECYCLE_PART");
    };
  }

  public static String recipe(boolean adoptedHistory) {
    return adoptedHistory ? "adopted-citation-history-migration" : "reviewed-live-citation-replacement";
  }

  /** Checks the exact format/owner combination after the caller has authenticated both. */
  public static String recipeForPublicationOwner(String producer, String configurationSchema) {
    if (PRODUCER.equals(producer)) {
      if (HISTORY_CONFIGURATION.equals(configurationSchema)) {
        return recipe(true);
      }
      if (LIVE_CONFIGURATION.equals(configurationSchema)) {
        return recipe(false);
      }
    } else if ("v32".equals(producer)) {
      if ("model-job-execution-config-v39".equals(configurationSchema)) {
        return recipe(true);
      }
      if ("model-job-execution-config-v37".equals(configurationSchema)) {
        return recipe(false);
      }
    }
    throw new IllegalArgumentException("CITATION_LIFECYCLE_OWNER_MISMATCH");
  }

  public static CanonicalArtifactPolicyRegistry policies(CanonicalJsonCodec json) {
    String resource = "/org/sourceanalysis/app/artifact/policies/ontology-citation-lifecycle.json";
    try (var input = OntologyCitationLifecycleContract.class.getResourceAsStream(resource)) {
      if (input == null) {
        throw new IllegalStateException("CITATION_LIFECYCLE_POLICY_UNAVAILABLE");
      }
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(input.readAllBytes()), json);
    } catch (IOException failure) {
      throw new IllegalStateException("CITATION_LIFECYCLE_POLICY_UNAVAILABLE", failure);
    }
  }
}
