package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Direct ownership contract for the planner's bounded view of an otherwise complete source map. */
class OntologyPlannerSourceMapSnapshotTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

  @Test
  void copiesOnlyPlannerInputsWithoutCloningTheOriginalEvidenceTree() {
    AtomicInteger excludedCopies = new AtomicInteger();
    ObjectNode source = completeSourceMap();
    CopyObservedObjectNode excluded = new CopyObservedObjectNode(excludedCopies);
    for (int index = 0; index < 64; index++) {
      excluded.putObject("entry-" + index).put("originalEvidence", "preserved original source");
    }
    source.set("originalEntries", excluded);
    source.set("originalBodies", excluded);
    source.set("writeBindings", excluded);
    source.set("projectionSegments", excluded);
    OntologyUseMaterials materials = materials(source);
    assertThat(excludedCopies.get()).as("constructor takes an owned full source-map copy").isPositive();
    excludedCopies.set(0);

    ObjectNode snapshot = materials.plannerSourceMap();

    assertThat(snapshot.fieldNames())
        .toIterable()
        .containsExactlyInAnyOrder("sourceKey", "aliases", "sourceLocators", "literalNavigation");
    for (String field : List.of("sourceKey", "aliases", "sourceLocators", "literalNavigation")) {
      assertThat(snapshot.get(field)).isEqualTo(source.get(field));
    }
    assertThat(excludedCopies.get())
        .as("bounded planner snapshot never deep-copies unrelated evidence catalogs")
        .isZero();
    assertThat(snapshot.toString()).doesNotContain("preserved original source");

    assertThat(materials.sourceMap().get("originalEntries")).isEqualTo(excluded);
    assertThat(excludedCopies.get()).as("full public source-map read remains complete").isPositive();
  }

  @Test
  void preservesMissingNullOrderAndUnknownNestedValues() {
    ObjectNode source = JSON.objectNode().put("sourceKey", "source:planner");
    source.putNull("aliases");
    source.putArray("sourceLocators")
        .addObject().put("unitRef", "second").putObject("futureLocator").putNull("optional");
    source.withArray("sourceLocators").addObject().put("unitRef", "first");
    source.put("unrelatedFutureField", "kept by full owner");
    OntologyUseMaterials materials = materials(source);

    ObjectNode snapshot = materials.plannerSourceMap();

    assertThat(snapshot.has("aliases")).isTrue();
    assertThat(snapshot.get("aliases").isNull()).isTrue();
    assertThat(snapshot.has("literalNavigation")).isFalse();
    assertThat(snapshot.path("sourceLocators")).isEqualTo(source.path("sourceLocators"));
    assertThat(snapshot.path("sourceLocators").get(0).path("futureLocator").has("optional")).isTrue();
    assertThat(snapshot.has("unrelatedFutureField")).isFalse();
    assertThat(materials.sourceMap().path("unrelatedFutureField").asText()).isEqualTo("kept by full owner");
  }

  @Test
  void returnedMutationCannotChangeFullSourceAuthorityOrAnyMaterialIdentity() {
    ObjectNode source = completeSourceMap();
    source.putArray("originalEntries").addObject().put("entryId", "entry:original");
    OntologyUseMaterials materials = materials(source);
    ObjectNode expectedFull = materials.sourceMap();
    String sourceSha = materials.sourceMapSha256();
    String materialSha = materials.materialFingerprint();
    String organizationSha = materials.organizationReceiptSha256();

    ObjectNode snapshot = materials.plannerSourceMap();
    snapshot.with("aliases").withArray("uses").removeAll();
    ((ObjectNode) snapshot.withArray("sourceLocators").get(0)).put("path", "changed");
    snapshot.withArray("literalNavigation").removeAll();
    snapshot.put("sourceKey", "changed-source");

    assertThat(materials.sourceMap()).isEqualTo(expectedFull);
    assertThat(materials.sourceMapSha256()).isEqualTo(sourceSha);
    assertThat(materials.materialFingerprint()).isEqualTo(materialSha);
    assertThat(materials.organizationReceiptSha256()).isEqualTo(organizationSha);
    assertThat(sourceSha).isEqualTo(UseTaskManifest.sha256(new CanonicalJsonCodec().encodeCanonical(expectedFull)));
    assertThat(materials.plannerSourceMap().path("aliases").path("uses")).hasSize(1);
    assertThat(materials.plannerSourceMap().path("sourceLocators").get(0).path("path").asText())
        .isEqualTo("src/Neutral.java");
  }

  private static OntologyUseMaterials materials(ObjectNode source) {
    ObjectNode input = JSON.objectNode();
    for (String field : List.of("bodyStore", "sourceUnits", "useInventory", "selectionInventory", "necessaryLinks", "technicalGaps")) {
      input.putArray(field);
    }
    return new OntologyUseMaterials("source:planner", input, JSON.objectNode().put("state", "READY"), source);
  }

  private static ObjectNode completeSourceMap() {
    ObjectNode source = JSON.objectNode().put("sourceKey", "source:planner");
    source.putObject("aliases").putArray("uses").addObject().put("alias", "use:one").put("entryId", "entry:one");
    source.putArray("sourceLocators").addObject().put("unitRef", "unit:one").put("path", "src/Neutral.java");
    source.putArray("literalNavigation").addObject().put("target", "model.mode").put("value", "alpha");
    return source;
  }

  /** Observes actual deep-copy traversal while preserving normal independent ObjectNode copies. */
  private static final class CopyObservedObjectNode extends ObjectNode {
    private final AtomicInteger copies;

    private CopyObservedObjectNode(AtomicInteger copies) {
      super(JSON);
      this.copies = copies;
    }

    @Override
    public ObjectNode deepCopy() {
      copies.incrementAndGet();
      ObjectNode copied = new CopyObservedObjectNode(copies);
      fields().forEachRemaining(field -> copied.set(field.getKey(), field.getValue().deepCopy()));
      return copied;
    }
  }
}
