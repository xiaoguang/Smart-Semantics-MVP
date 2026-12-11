package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.runtime.OntologyUseExecutionContext;

class OntologyUseExecutionPreparationSharedManifestTest {
  @Test
  void sourceAlignedPreparationReusesTheCheckedGraphAndRechecksFreshMaterial() throws Exception {
    var fixture = OntologyUseTestFixture.p03Scoped();
    var profile = OntologyUseTaskPlannerTest.profile();
    var first = OntologyUseExecutionPreparation.prepareSourceAlignedV2(fixture.corpus(), profile, null);
    UseTaskManifest manifest = first.manifest().asSharedSourceBodies();
    var reopened = OntologyUseExecutionPreparation.prepareSourceAlignedV2(
        fixture.corpus(), profile, null, manifest);
    assertThat(reopened.manifest()).isSameAs(manifest);
    assertThat(reopened.materials()).isNotSameAs(first.materials());
    Method expansions = UseTaskManifest.class.getDeclaredMethod("recipeExpansionCount");
    expansions.setAccessible(true);
    assertThat(((Number) expansions.invoke(manifest)).longValue()).isZero();
    var wrongMaterial = new UseTaskManifest(manifest.sourceKey(), "0".repeat(64),
        manifest.oldManifestFingerprint(), manifest.tasks(), Map.of(), Map.of());
    assertThatThrownBy(() -> OntologyUseExecutionPreparation.prepareSourceAlignedV2(
        fixture.corpus(), profile, null, wrongMaterial)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void sharedSourceSemanticPublicationBindingAllowsAffectedOwnersButOrdinaryProtocolDoesNot() {
    var fixture = OntologyUseTestFixture.p03Scoped();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    var selection = OntologyTaskPlanner.selectFrontendUses(
        fixture.materials(), manifest, Set.copyOf(fixture.corpus().entryIds()));
    List<String> finalRefs = List.copyOf(selection.taskRefs());
    assertThat(finalRefs).hasSizeGreaterThanOrEqualTo(2);
    List<String> affectedRefs = finalRefs.subList(0, 2);

    assertThatThrownBy(() -> new OntologyUseExecutionContext.ScopedBinding(
        selection, List.of(), finalRefs, null, "a".repeat(64), null, affectedRefs,
        "ontology-use-reference-v3-corroboration-v2",
        OntologyRequestFactory.SCOPED_READING_PROJECTION,
        OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION, true))
        .isInstanceOf(IllegalArgumentException.class);

    assertThatCode(() -> new OntologyUseExecutionContext.ScopedBinding(
        selection, List.of(), finalRefs, null, "a".repeat(64), null, affectedRefs,
        ReferenceReadingCapability.SOURCE_SELECTION_READING.referenceProtocol(),
        OntologyRequestFactory.SCOPED_READING_PROJECTION,
        OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION, true))
        .doesNotThrowAnyException();
  }
}
