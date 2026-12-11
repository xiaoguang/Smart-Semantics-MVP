package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OntologyDiscoveryNoticeHandoffTest {
  @Test
  void actualEntryHeaderNoticesReachScopeWithoutEnteringModelMaterialsOrInventingTasks() {
    ObjectNode provenance = JsonNodeFactory.instance.objectNode();
    ObjectNode header = provenance.putObject("entryDirectory").putObject("header");
    header.put("frontendStatus", "ENABLED");
    header.putArray("frontendDiagnostics").addObject().put("code", "NO_SUPPORTED_HTTP_CHAIN_FOUND")
        .put("sourcePath", "ui/Archive.vue").put("sourceSha256", "b".repeat(64)).putNull("requestId");
    header.putObject("frontendPublication").put("moduleReceiptSha256", "c".repeat(64));
    var corpus = new OntologyEvidenceCorpus("neutral-source", Map.of(), provenance);
    var material = new OntologyReadingProjector().prepareUses(corpus);
    var manifest = OntologyTaskPlanner.planUses(corpus, material, profile());
    var selection = OntologyTaskPlanner.selectFrontendUses(material, manifest, Set.of());
    assertThat(material.organizationReceipt().path("technicalDiscoveryNotices").toString()).contains("ui/Archive.vue", "c".repeat(64));
    assertThat(selection.gaps()).anySatisfy(gap -> {
      assertThat(gap.code()).isEqualTo("TECHNICAL_DISCOVERY_UNCONFIRMED");
      assertThat(gap.detail()).contains("ui/Archive.vue", "NO_SUPPORTED_HTTP_CHAIN_FOUND", "b".repeat(64));
    });
    assertThat(selection.taskRefs()).isEmpty();
    assertThat(selection.hasBlockingGaps()).isFalse();
    assertThat(material.input().toString()).doesNotContain("NO_SUPPORTED_HTTP_CHAIN_FOUND", "technicalDiscoveryNotices");
  }

  @Test
  void oldMaterialsDoNotPretendThatDiscoveryCoverageWasVerified() {
    var corpus = new OntologyEvidenceCorpus("neutral-source", Map.of());
    var material = new OntologyReadingProjector().prepareUses(corpus);
    var manifest = OntologyTaskPlanner.planUses(corpus, material, profile());
    assertThat(OntologyTaskPlanner.selectFrontendUses(material, manifest, Set.of()).hasBlockingGaps()).isFalse();
    assertThat(OntologyTaskPlanner.selectFrontendUses(material, manifest, Set.of()).gaps())
        .anySatisfy(gap -> assertThat(gap.code()).isEqualTo("TECHNICAL_DISCOVERY_SCOPE_UNRECORDED"));
  }

  @Test
  void discoveryWarningsDoNotMakeUnknownExplicitEntriesAdmissible() {
    var corpus = new OntologyEvidenceCorpus("neutral-source", Map.of());
    var material = new OntologyReadingProjector().prepareUses(corpus);
    var manifest = OntologyTaskPlanner.planUses(corpus, material, profile());
    var selection = OntologyTaskPlanner.selectFrontendUses(material, manifest, Set.of("entry-not-in-inventory"));
    assertThat(selection.hasBlockingGaps()).isTrue();
    assertThat(selection.taskRefs()).isEmpty();
  }

  @Test
  void storedWarningLeavesRemainExactAndUnknownReasonsStillBlock() {
    var values = JsonNodeFactory.instance.arrayNode();
    var warning = values.addObject().put("code", "TECHNICAL_DISCOVERY_UNCONFIRMED");
    assertThat(OntologyUseScopeSelection.hasBlockingGaps(values)).isTrue();
    warning.put("useRef", "").put("detail", "source-bound notice");
    assertThat(OntologyUseScopeSelection.hasBlockingGaps(values)).isFalse();
    warning.put("code", "WRONG_SOURCE");
    assertThat(OntologyUseScopeSelection.hasBlockingGaps(values)).isTrue();
  }

  private static OntologyProfile profile() {
    return new OntologyProfile(Set.of(), true, Set.of(), 1, 20, 10, 10, 1_000_000, 1_000_000);
  }
}
