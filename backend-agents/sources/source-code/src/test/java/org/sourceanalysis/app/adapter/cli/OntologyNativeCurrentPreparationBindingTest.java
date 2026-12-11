package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Header values only; this projection is not source authentication or execution permission. */
class OntologyNativeCurrentPreparationBindingTest {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  @Test void currentIntentKeepsTheSourceFieldsWithoutInheritingTheParentsOperation() throws Exception {
    ObjectNode common = commonBinding(), parent = common.deepCopy();
    parent.put("nativeSourceSelectionMode", "affected-joint-stage");
    parent.putObject("historicalPreflightWitness").put("retainedInOriginalSource", true);
    parent.putObject("priorNativeReview").put("sourceRun", "original-source");
    parent.put("nativeContinuationBindingSha256", "a".repeat(64));
    parent.put("nativeSavedMethodPairsSha256", "b".repeat(64));
    parent.putObject("unrelatedParentOperation").put("notCurrentPermission", true);
    byte[] original = JSON.encodeCanonical(parent).copyToByteArray();

    ObjectNode current = project(parent);
    assertThat(current).isEqualTo(common);
    assertThat(JSON.encodeCanonical(parent).copyToByteArray()).isEqualTo(original);
    assertThat(parent.path("nativeSourceSelectionMode").asText()).isEqualTo("affected-joint-stage");
    assertThat(current.path("budget")).isEqualTo(parent.path("budget"));
    ((ObjectNode) current.path("budget")).put("maxStarts", 1);
    assertThat(current.path("budget")).isNotEqualTo(parent.path("budget"));
  }

  @Test void historicalCommonHeaderIsUnchangedAndMissingSourceFieldsAreRejected() throws Exception {
    ObjectNode common = commonBinding();
    assertThat(JSON.encodeCanonical(project(common))).isEqualTo(JSON.encodeCanonical(common));
    ObjectNode missing = common.deepCopy(); missing.remove("directorySha256");
    assertThatThrownBy(() -> project(missing)).isInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode commonBinding() throws Exception {
    try (var input = OntologyNativeCurrentPreparationBindingTest.class.getResourceAsStream(
        "/analysis/ontology/native-guided-frozen-header.json")) {
      assertThat(input).isNotNull();
      return ((ObjectNode) JSON.parseCanonical(ImmutableBytes.copyOf(input.readAllBytes()))
          .at("/refinementExecution/nativePreparation")).deepCopy();
    }
  }

  private static ObjectNode project(ObjectNode parent) throws Exception {
    var method = OntologyConfiguredRuntime.class.getDeclaredMethod(
        "currentNativePreparationBinding", ObjectNode.class);
    method.setAccessible(true);
    try { return (ObjectNode) method.invoke(null, parent); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception cause) throw cause;
      throw failure;
    }
  }
}
