package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

class OntologyUsePublicationContractTest {
  @Test
  void exactPublicationNamesKeepResponseShapesDistinctAndUnknownFormatsClosed() {
    String ordinary = OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v2");
    String resolved = OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v3");
    assertThat(ordinary).isNotEqualTo(resolved);
    assertThat(OntologyUsePublicationContract.matchesSchema("ontology-use-round-result-v2", ordinary)).isTrue();
    assertThat(OntologyUsePublicationContract.matchesSchema("ontology-use-round-result-v2", resolved)).isFalse();
    assertThat(OntologyUsePublicationContract.matchesSchema("ontology-use-round-result-v2", "ontology-use-round-result-v99")).isFalse();
    assertThat(OntologyUsePublicationContract.isCompleteScopedProducer("v9")).isFalse();
    assertThatThrownBy(() -> OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v1"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void exactRegisteredOutputPoliciesAcceptBothResultLayoutsWithoutLegacyAliases() {
    var policies = OntologyUsePublicationContract.policies(new CanonicalJsonCodec());
    for (String legacy : new String[] {"ontology-use-round-result-v2", "ontology-use-round-result-v3"}) {
      var policy = policies.resolve(new ArtifactPolicyKey("REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS",
          OntologyUsePublicationContract.semanticSchema(legacy)));
      assertThat(policy.artifactIdPrefix()).doesNotContain("v2", "v3");
    }
    assertThatThrownBy(() -> policies.resolve(new ArtifactPolicyKey(
        "REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS", "ontology-use-round-result-v2")))
        .isInstanceOf(org.sourceanalysis.app.artifact.ArtifactStoreException.class);
  }
}
