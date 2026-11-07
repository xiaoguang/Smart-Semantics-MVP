package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** Reflection-only shape check; it does not establish that Runtime minted verified provenance. */
class OntologyVerifiedSealProvenanceTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String RUNTIME =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";

  @Test
  void exposesOnlyPrivateConstructionAndDetachedMetadataRead() throws Exception {
    Class<?> provenanceType = Class.forName(RUNTIME + "$VerifiedSealProvenance");

    assertThat(Modifier.isPublic(provenanceType.getModifiers())).isTrue();
    assertThat(Modifier.isFinal(provenanceType.getModifiers())).isTrue();

    Constructor<?>[] constructors = provenanceType.getDeclaredConstructors();
    assertThat(constructors).isNotEmpty();
    assertThat(constructors).allSatisfy(
        constructor -> assertThat(Modifier.isPrivate(constructor.getModifiers())).isTrue());

    assertThat(
            Arrays.stream(provenanceType.getDeclaredMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .filter(method -> Modifier.isStatic(method.getModifiers()))
                .filter(method -> provenanceType.isAssignableFrom(method.getReturnType()))
                .toList())
        .isEmpty();

    Constructor<?> metadataConstructor = provenanceType.getDeclaredConstructor(ObjectNode.class);
    Method metadata = provenanceType.getDeclaredMethod("metadata");
    assertThat(Modifier.isPublic(metadata.getModifiers())).isTrue();
    assertThat(metadata.getReturnType()).isEqualTo(ObjectNode.class);

    ObjectNode supplied = JSON.createObjectNode().put("origin", "unit-test-only");
    metadataConstructor.setAccessible(true);
    Object provenance = metadataConstructor.newInstance(supplied);
    supplied.put("callerMutation", true);

    ObjectNode returned = (ObjectNode) metadata.invoke(provenance);
    returned.put("readerMutation", true);

    ObjectNode reread = (ObjectNode) metadata.invoke(provenance);
    assertThat(reread).isEqualTo(JSON.createObjectNode().put("origin", "unit-test-only"));
  }

  @Test
  void exposesFourArgumentFormalSealEntryAcceptingRuntimeProvenance() throws Exception {
    Class<?> importType =
        Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyBusinessViewImport");
    Class<?> businessView = Class.forName(importType.getName() + "$VerifiedBusinessView");
    Class<?> currentState =
        Class.forName(
            "org.sourceanalysis.app.runtime.OntologyArtifactReader$VerifiedCurrentSemanticState");
    Class<?> sourceInputs = Class.forName("org.sourceanalysis.app.runtime.OntologyRunInputs");
    Class<?> runtimeType = Class.forName(RUNTIME);
    Class<?> provenanceType = Class.forName(RUNTIME + "$VerifiedSealProvenance");
    Class<?> handoffType = Class.forName(importType.getName() + "$VerifiedSemanticHandoff");

    assertThat(Modifier.isPublic(runtimeType.getModifiers())).isTrue();
    assertThat(Modifier.isFinal(runtimeType.getModifiers())).isTrue();
    Method seal =
        importType.getDeclaredMethod(
            "sealSemanticHandoff", businessView, currentState, sourceInputs, provenanceType);

    assertThat(Modifier.isPublic(seal.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(seal.getModifiers())).isTrue();
    assertThat(seal.getReturnType()).isEqualTo(handoffType);
  }
}
