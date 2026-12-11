package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.*;

class OntologyNativePublishedEvidenceBindingTest {
  private static final JsonNodeFactory N=JsonNodeFactory.instance;
  private static ArtifactReference config(char hex){return new ArtifactReference(ArtifactId.parse("model-job-execution-config:"+String.valueOf(hex).repeat(64)),Sha256Digest.parse(String.valueOf(hex).repeat(64)));}
  private static void require(ObjectNode evidence,ObjectNode published,ArtifactReference config)throws Exception {
    Method m;try{m=OntologyReviewedComposition.class.getDeclaredMethod("requireCurrentPublishedBinding",ObjectNode.class,ObjectNode.class,ArtifactReference.class);}catch(NoSuchMethodException absent){throw new AssertionError("A verified publication must retain separate actual evidence and publication configuration identities",absent);}m.setAccessible(true);m.invoke(null,evidence,published,config);
  }
  @Test void exactRepublicationKeepsOriginalEvidenceIdentityButRequiresItsActualPublicationConfiguration()throws Exception {
    var evidence=N.objectNode().put("evidenceRunId","analysis-run:"+"1".repeat(64)).put("cohortId","2".repeat(64));evidence.set("evidenceConfigurationRef",OntologyPublicationSupport.metadataNode(config('3')));
    var ordinary=evidence.deepCopy();ordinary.set("privateInputRef",OntologyPublicationSupport.metadataNode(config('3')));require(evidence,ordinary,config('3'));
    var republished=evidence.deepCopy();republished.set("privateInputRef",OntologyPublicationSupport.metadataNode(config('4')));require(evidence,republished,config('4'));
    assertThatThrownBy(()->require(evidence,republished,config('3'))).hasCauseInstanceOf(IllegalArgumentException.class);
    var wrong=republished.deepCopy().put("evidenceRunId","analysis-run:"+"5".repeat(64));assertThatThrownBy(()->require(evidence,wrong,config('4'))).hasCauseInstanceOf(IllegalArgumentException.class);
    var wrongBudget=republished.deepCopy().put("cohortId","6".repeat(64));assertThatThrownBy(()->require(evidence,wrongBudget,config('4'))).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThat(evidence.has("privateInputRef")).isFalse();
  }
}
