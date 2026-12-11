package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Field;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Original evidence is shared only between its immutable corpus and prepared source map. */
class OntologyPreparedOriginalOwnershipTest {
  @Test
  void preparationReusesPrivateCorpusEntriesWithoutExposingThem() throws Exception {
    var fixture = OntologyUseTaskPlannerTest.fixture();
    assertOriginalOwnership(
        fixture.corpus(), new OntologyReadingProjector().prepareUses(fixture.corpus()));
  }

  @Test
  void hydrationKeepsSharedOriginalsUnchangedAndDefensive() throws Exception {
    var fixture = OntologyUseTaskPlannerTest.fixture();
    OntologySourceSupport support = OntologyUseMaterialPreparationTest.sourceSupport(
        Map.of("src/neutral/Marker.java", "class Marker {}\n"), List.of());
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    Map<String, JsonNode> entries = new LinkedHashMap<>(fixture.corpus().entries());
    for (JsonNode node : entries.values()) {
      if (node.has("sourceKey")) ((ObjectNode) node).put("sourceKey", sourceKey);
    }
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(sourceKey, entries).withSourceSupport(support);
    OntologyUseMaterials baseline = new OntologyReadingProjector().prepareUses(corpus);
    assertOriginalOwnership(corpus, baseline);
  }

  private static void assertOriginalOwnership(
      OntologyEvidenceCorpus corpus, OntologyUseMaterials baseline) throws Exception {
    Map<String, JsonNode> before = corpus.entries();
    OntologyUseMaterials materials = new OntologyReadingProjector().prepareUses(corpus);
    assertThat(corpus.entries()).isEqualTo(before);
    assertThat(materials.input()).isEqualTo(baseline.input());
    assertThat(materials.organizationReceipt()).isEqualTo(baseline.organizationReceipt());
    assertThat(materials.sourceMap()).isEqualTo(baseline.sourceMap());
    assertThat(materials.sourceMapSha256()).isEqualTo(baseline.sourceMapSha256());
    assertThat(materials.organizationReceiptSha256()).isEqualTo(baseline.organizationReceiptSha256());
    assertThat(materials.materialFingerprint()).isEqualTo(baseline.materialFingerprint());

    @SuppressWarnings("unchecked")
    Map<String, JsonNode> ownedEntries =
        (Map<String, JsonNode>) field(OntologyEvidenceCorpus.class, "entries").get(corpus);
    ObjectNode ownedMap = (ObjectNode) field(OntologyUseMaterials.class, "sourceMap").get(materials);
    JsonNode originals = ownedMap.path("originalEntries");
    assertThat(originals).hasSize(before.size());
    for (JsonNode row : originals) {
      String id = row.path("entryId").asText();
      assertThat(row.path("originalEvidence")).isEqualTo(before.get(id));
      assertThat(row.path("originalEvidence"))
          .as("prepared original %s is the corpus-owned immutable tree", id)
          .isSameAs(ownedEntries.get(id));
    }

    String firstId = corpus.entryIds().iterator().next();
    ((ObjectNode) corpus.entry(firstId)).put("callerMutation", true);
    ((ObjectNode) corpus.entries().get(firstId)).put("callerMutation", true);
    ObjectNode publicMap = materials.sourceMap();
    ((ObjectNode) publicMap.path("originalEntries").get(0).path("originalEvidence"))
        .put("callerMutation", true);
    materials.input().put("callerMutation", true);
    materials.organizationReceipt().put("callerMutation", true);
    assertThat(corpus.entries()).isEqualTo(before);
    assertThat(materials.sourceMap()).isEqualTo(baseline.sourceMap());
    assertThat(materials.input()).isEqualTo(baseline.input());
    assertThat(materials.organizationReceipt()).isEqualTo(baseline.organizationReceipt());
    materials.requireExactOriginalEntries(corpus);
  }

  private static Field field(Class<?> owner, String name) throws Exception {
    Field field = owner.getDeclaredField(name);
    field.setAccessible(true);
    return field;
  }
}
