package org.sourceanalysis.app.adapter.cli;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Loads the source-preparation policy set through the production policy-set adapter. */
public final class SourcePreparationPolicyFixture {

  private SourcePreparationPolicyFixture() {}

  public static CanonicalArtifactPolicyRegistry load(
      Path policySet, CanonicalJsonCodec canonicalJson) {
    return SourceAnalysisExecution.loadPolicies(policySet, canonicalJson);
  }

  /** Returns the canonical registry document that the configured runtime derives from this set. */
  public static ImmutableBytes canonicalRegistryBytes(
      Path policySet, CanonicalJsonCodec canonicalJson) throws IOException {
    CanonicalArtifactPolicyRegistry expected = load(policySet, canonicalJson);
    JsonNode parsed =
        canonicalJson.parseStrictJson(
            ImmutableBytes.copyOf(Files.readAllBytes(policySet)));
    ObjectNode sourceSet = (ObjectNode) parsed;
    ObjectNode withoutId = JsonNodeFactory.instance.objectNode();
    withoutId.set("policies", sourceSet.path("policies").deepCopy());
    withoutId.put("schemaVersion", "artifact-policy-registry-v2");
    ImmutableBytes canonicalWithoutId = canonicalJson.encodeCanonical(withoutId);
    String registryId =
        "artifact-policy-registry:"
            + SourceAnalysisExecution.sha256(
                SourceAnalysisExecution.frame(
                    "canonical-artifact-policy-registry-id-v2", canonicalWithoutId));
    ObjectNode registry = withoutId.deepCopy();
    registry.put("artifactPolicyRegistryId", registryId);
    ImmutableBytes bytes = canonicalJson.encodeCanonical(registry);
    if (!CanonicalArtifactPolicyRegistry.load(bytes, canonicalJson)
        .reference()
        .equals(expected.reference())) {
      throw new IllegalStateException("canonical source policy registry changed identity");
    }
    return bytes;
  }
}
