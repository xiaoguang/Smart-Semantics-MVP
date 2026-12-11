package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;
import org.junit.jupiter.api.Test;

class OntologyFrozenRepreparationDiagnosticTest {
  private static final JsonNodeFactory N=JsonNodeFactory.instance;

  @Test void exactGuardKeepsBoundedPrivateFieldDifferencesWithoutSourceOrEnvironmentValues() throws Exception {
    Class<?> runtime=Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    var method=runtime.getDeclaredMethod("requireRepreparedFrozenReference",ObjectNode.class,ObjectNode.class,ArtifactReference.class);method.setAccessible(true);
    ObjectNode before=N.objectNode().put("schemaVersion","example");before.putObject("normalizedConfig").put("sensitiveField","PRIVATE_VALUE_A");
    ObjectNode after=before.deepCopy();after.with("normalizedConfig").put("sensitiveField","PRIVATE_VALUE_B");
    String hash=OntologyPublicationDigest.canonical(before);
    var reference=new ArtifactReference(ArtifactId.parse("ontology-config:"+hash),Sha256Digest.parse(hash));
    assertThat(method.invoke(null,before,before.deepCopy(),reference)).isSameAs(reference);
    try {method.invoke(null,before,after,reference);fail("Different frozen values must still be refused");}
    catch(InvocationTargetException denied) {
      Throwable cause=denied.getCause();ObjectNode detail;
      try {var field=cause.getClass().getDeclaredField("frozenComparison");field.setAccessible(true);detail=(ObjectNode)field.get(cause);}
      catch(NoSuchFieldException missing){throw new AssertionError("Frozen reproduction refusal lacks the bounded private comparison needed to locate its cause",missing);}
      assertThat(detail.path("savedSha256").asText()).isEqualTo(hash);
      assertThat(detail.path("regeneratedSha256").asText()).isNotEqualTo(hash);
      assertThat(detail.at("/differences/0/pointer").asText()).isEqualTo("/normalizedConfig/sensitiveField");
      assertThat(detail.toString()).doesNotContain("PRIVATE_VALUE_A","PRIVATE_VALUE_B");
      assertThat(cause.getMessage()).doesNotContain("PRIVATE_VALUE");
    }
  }

  private static final class OntologyPublicationDigest {
    static String canonical(ObjectNode value) throws Exception {
      return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
          .digest(new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray()));
    }
  }
}
