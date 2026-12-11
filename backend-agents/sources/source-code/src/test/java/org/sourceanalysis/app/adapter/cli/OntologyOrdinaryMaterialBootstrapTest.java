package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Configuration admission only; no technical-owner proof, run, source or model is manufactured. */
class OntologyOrdinaryMaterialBootstrapTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  @TempDir Path root;

  @Test
  void ordinaryUserMaterialOwnerLoadsWithoutCallerSuppliedProofFields() throws Exception {
    ObjectNode original = originalConfiguration();
    ObjectNode ordinary = ordinaryBootstrap(original);
    assertThat(ordinary.path("ontology").size()).isEqualTo(3);
    Object loaded = load(ordinary);
    assertThat(flag(loaded, "nativeMaterialSelection")).isTrue();
    assertThat(flag(loaded, "semanticUsePublication")).isTrue();
    assertThat(flag(loaded, "sharedMaterials")).isTrue();
    Method document = loaded.getClass().getDeclaredMethod("document"); document.setAccessible(true);
    assertThat(document.invoke(loaded)).isEqualTo(ordinary);
    assertThat(ordinary.path("ontology").has("frontendDependencyManifest")).isFalse();
    assertThat(ordinary.path("ontology").has("savedFrontendEvidence")).isFalse();

    // The exact historical native schema retains its original shared-manifest requirement.
    ObjectNode historical = ordinary.deepCopy().put("schemaVersion", "ontology-reading-from-technical-materials");
    assertThatThrownBy(() -> load(historical)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void ordinaryMaterialOwnerRejectsMixedCallerDerivedProofFields() throws Exception {
    ObjectNode original = originalConfiguration(), ordinary = ordinaryBootstrap(original);
    for (String field : List.of("evidenceInput", "manifestFingerprint", "navigationPublication", "persistencePublication")) {
      ObjectNode mixed = ordinary.deepCopy();
      ((ObjectNode) mixed.path("ontology")).set(field, original.path("ontology").path(field).deepCopy());
      assertThatThrownBy(() -> load(mixed)).as("caller-derived %s is outside the material-owner declaration", field)
          .hasCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  private ObjectNode originalConfiguration() throws Exception {
    Class<?> fixture = Class.forName("org.sourceanalysis.app.artifact.OntologyConfiguredEntryTest$ConfigFixture");
    Method create = fixture.getDeclaredMethod("createComplete", Path.class); create.setAccessible(true);
    Object created = create.invoke(null, root.toRealPath().resolve("config-only"));
    Method file = fixture.getDeclaredMethod("configFile"); file.setAccessible(true);
    return (ObjectNode) JSON.readTree(Files.readAllBytes((Path) file.invoke(created)));
  }

  private static ObjectNode ordinaryBootstrap(ObjectNode original) throws Exception {
    ObjectNode result = original.deepCopy().put("schemaVersion", OntologyUsePublicationContract.USER_CONFIGURATION);
    ((ObjectNode) result.path("policies")).put("output", Path.of(
        "src/main/resources/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json").toRealPath().toString());
    ObjectNode ontology = result.putObject("ontology")
        .put("materialRunId", original.at("/ontology/evidenceInput/expectedRunId").asText())
        .put("modelEvidenceProjection", OntologyRequestFactory.SCOPED_READING_PROJECTION);
    ontology.set("profile", original.at("/ontology/profile").deepCopy());
    return result;
  }

  private Object load(ObjectNode document) throws Exception {
    Path file = root.resolve("ordinary-bootstrap.json");
    Files.write(file, CODEC.encodeCanonical(document).copyToByteArray());
    Class<?> type = Class.forName(OntologyConfiguredRuntime.class.getName() + "$Configuration");
    Method load = type.getDeclaredMethod("load", Path.class); load.setAccessible(true);
    return load.invoke(null, file);
  }

  private static boolean flag(Object object, String name) throws Exception {
    Method method = object.getClass().getDeclaredMethod(name); method.setAccessible(true);
    return (Boolean) method.invoke(object);
  }
}
