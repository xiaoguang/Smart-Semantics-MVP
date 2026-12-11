package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Pure projection/impact tests: no capability is constructed by reflection or business answer supplied. */
class OntologyNativeRetainedReferenceCoreTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;

  @Test void retainedCoreSurvivesTwoNativeProjectionsWithoutPromotingTheSourceCandidate() throws Exception {
    ObjectNode saved = savedProjection(), nativeView = nativeProjection(saved);
    ObjectNode first = project(nativeView, saved), second = project(nativeView.deepCopy(), first);
    assertThat(second.path("nativeProjection")).isEqualTo(nativeView);
    assertThat(second.path("acceptedReferenceCores")).isEqualTo(saved.path("acceptedReferenceCores"));
    assertThat(second.path("candidateSourceIndex")).isEqualTo(saved.path("candidateSourceIndex"));
    assertThat(second.has("recordPool")).isFalse();
    assertThat(OntologyReviewedComposition.acceptedReferenceCore(second, "record:target")
        .path("fieldHolderRef").path("taskRef").asText()).isEqualTo("definition-task");
    assertThat(second.at("/nativeProjection/effectiveMembership")).hasSize(1);
    assertThatThrownBy(() -> OntologyReviewedComposition.issueGuidedViewForMembership(second, false))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("PARTIAL_VALUE_NOT_SUPPORTED");
  }

  @Test void duplicateRetainedTargetAndMissingCoreDigestCannotFallBackToTheNativeCandidate() throws Exception {
    ObjectNode saved = savedProjection(), wrapper = project(nativeProjection(saved), saved);
    ((ArrayNode) wrapper.path("acceptedReferenceCores")).add(wrapper.at("/acceptedReferenceCores/0").deepCopy());
    assertThatThrownBy(() -> OntologyReviewedComposition.acceptedReferenceCore(wrapper, "record:target"))
        .isInstanceOf(IllegalArgumentException.class);
    ((ObjectNode) saved.at("/acceptedReferenceCores/0")).put("coreSha256", "0".repeat(64));
    assertThatThrownBy(() -> project(nativeProjection(saved), saved)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void targetAndEndpointIdentityChangesAreBlockedButUnrelatedFieldsAreNot() throws Exception {
    ObjectNode saved = savedProjection(), nativeView = nativeProjection(saved);
    ObjectNode before = N.objectNode().put("businessName", "Receipt").put("meaning", "A receipt");
    ObjectNode after = before.deepCopy().put("businessName", "Different identity");
    assertThat(impact(saved, nativeView, "record:target", before, after)).isTrue();
    assertThat(impact(saved, nativeView, "record:holder", before, after)).isTrue();
    assertThat(impact(saved, nativeView, "record:sibling", before, after)).isFalse();
    ObjectNode evidenceOnly = before.deepCopy(); evidenceOnly.putArray("evidence").addObject().put("quote", "Exact retained source");
    assertThat(impact(saved, nativeView, "record:holder", before, evidenceOnly)).isFalse();
    assertThat(impact(saved, nativeView, "record:target", before, before.deepCopy())).isFalse();
  }

  @Test void anUnissuedAuthorityCannotOpenAContinuation() {
    assertThatThrownBy(() -> invoke("openNativeContinuation", new Class<?>[] {
        OntologyReviewedComposition.VerifiedNativeReviews.class, OntologyReviewedComposition.VerifiedSavedReferenceCore.class,
        org.sourceanalysis.app.runtime.OntologyArtifactReader.class,
        org.sourceanalysis.app.runtime.OntologyArtifactReader.VerifiedCatalogRead.class,
        org.sourceanalysis.app.artifact.AnalysisRunId.class, org.sourceanalysis.app.runtime.AnalysisRunOutput.class,
        org.sourceanalysis.app.artifact.ArtifactReference.class, String.class},
        null, null, null, null, null, null, null, "0".repeat(64)))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("NATIVE_CONTINUATION_AUTHORITY");
  }

  @Test void cumulativeProjectionCarriesTheWholeInheritedViewAndOnlySelectedNewCandidates() throws Exception {
    ObjectNode saved = savedProjection();
    ObjectNode inherited = project(nativeProjection(saved), saved);
    ObjectNode inheritedBefore = inherited.deepCopy();
    NativeCandidates candidates = nativeCandidates(saved);
    ObjectNode newViewBefore = candidates.view().deepCopy();

    ObjectNode cumulative = cumulativeProject(
        inherited, candidates.view(), List.of("record:new-selected"));

    assertThat(cumulative.path("schemaVersion").asText())
        .isEqualTo("ontology-cumulative-reviewed-business-view");
    assertThat(cumulative.path("inheritedBusinessView")).isEqualTo(inheritedBefore);
    assertThat(cumulative.path("supplementalSourceRecords")).hasSize(1);
    assertThat(cumulative.at("/supplementalSourceRecords/0/disposition").asText())
        .isEqualTo("CANDIDATE");
    assertThat(cumulative.at("/supplementalSourceRecords/0/record"))
        .isEqualTo(candidates.selected());
    assertThat(cumulative.path("acceptedRelationSlices")).isEmpty();
    assertThat(cumulative.at("/supplementalSourceRecords/0").has("adoptionState")).isFalse();

    ((ObjectNode) cumulative.path("inheritedBusinessView").path("candidateSourceIndex").get(0))
        .put("candidateAfterSha256", "0".repeat(64));
    ((ObjectNode) cumulative.at("/supplementalSourceRecords/0/record/value"))
        .put("businessName", "Changed only in returned projection");
    assertThat(inherited).isEqualTo(inheritedBefore);
    assertThat(candidates.view()).isEqualTo(newViewBefore);
  }

  @Test void cumulativeProjectionRejectsMissingDuplicateAndInheritedNativeRecordIdentities() throws Exception {
    ObjectNode saved = savedProjection();
    ObjectNode inherited = project(nativeProjection(saved), saved);

    NativeCandidates missing = nativeCandidates(saved);
    assertThatThrownBy(() -> cumulativeProject(
        inherited, missing.view(), List.of("record:missing")))
        .isInstanceOf(IllegalArgumentException.class);

    NativeCandidates duplicateSelection = nativeCandidates(saved);
    assertThatThrownBy(() -> cumulativeProject(
        inherited, duplicateSelection.view(), List.of("record:new-selected", "record:new-selected")))
        .isInstanceOf(IllegalArgumentException.class);

    NativeCandidates duplicatePool = nativeCandidates(saved);
    ((ArrayNode) duplicatePool.view().path("recordPool")).add(duplicatePool.selected().deepCopy());
    assertThatThrownBy(() -> cumulativeProject(
        inherited, duplicatePool.view(), List.of("record:new-selected")))
        .isInstanceOf(IllegalArgumentException.class);

    NativeCandidates inheritedIdentity = nativeCandidates(saved);
    assertThatThrownBy(() -> cumulativeProject(
        inherited, inheritedIdentity.view(), List.of("record:target")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static NativeCandidates nativeCandidates(ObjectNode saved) {
    ObjectNode view = nativeProjection(saved);
    ArrayNode pool = (ArrayNode) view.path("recordPool");
    ObjectNode selected = ((ObjectNode) pool.get(0)).deepCopy().put("recordRef", "record:new-selected");
    ObjectNode decoy = ((ObjectNode) pool.get(1)).deepCopy().put("recordRef", "record:new-decoy");
    pool.add(selected.deepCopy());
    pool.add(decoy.deepCopy());
    return new NativeCandidates(view, selected, decoy);
  }

  private record NativeCandidates(ObjectNode view, ObjectNode selected, ObjectNode decoy) {}

  private static ObjectNode savedProjection() throws Exception {
    Class<?> fixtureType = OntologySavedReferenceCoreProjectionTest.class;
    Method fixture = fixtureType.getDeclaredMethod("fixture"); fixture.setAccessible(true);
    Object value = fixture.invoke(null);
    Method acceptance = value.getClass().getDeclaredMethod("acceptance"); acceptance.setAccessible(true);
    Method project = fixtureType.getDeclaredMethod("project", value.getClass(), ObjectNode.class); project.setAccessible(true);
    return (ObjectNode) project.invoke(null, value, acceptance.invoke(value));
  }

  private static ObjectNode nativeProjection(ObjectNode saved) {
    ObjectNode view = saved.deepCopy(); view.put("schemaVersion", "ontology-issue-guided-business-view");
    view.remove(java.util.List.of("acceptedReferenceCores", "candidateSourceIndex", "retainedCoreBinding", "nativeProjection"));
    ArrayNode origins = view.putArray("origins");
    ObjectNode holder = origins.addObject().put("recordRef", "record:holder");
    holder.set("nativeRef", saved.at("/acceptedReferenceCores/0/fieldHolderRef").deepCopy());
    ObjectNode target = origins.addObject().put("recordRef", "record:referenced");
    target.set("nativeRef", saved.at("/acceptedReferenceCores/0/referencedEntityRef").deepCopy());
    return view;
  }

  private static ObjectNode project(ObjectNode nativeView, ObjectNode retained) throws Exception {
    return (ObjectNode) invoke("projectNativeContinuation", new Class<?>[] {ObjectNode.class, ObjectNode.class}, nativeView, retained);
  }

  private static ObjectNode cumulativeProject(
      ObjectNode inherited, ObjectNode nativeView, List<String> selectedRefs) throws Exception {
    return (ObjectNode) invoke(
        "projectCumulativeNative",
        new Class<?>[] {ObjectNode.class, ObjectNode.class, List.class},
        inherited,
        nativeView,
        selectedRefs);
  }

  private static boolean impact(ObjectNode retained, ObjectNode nativeView, String ref, ObjectNode before, ObjectNode after) throws Exception {
    return (boolean) invoke("retainedReferenceCoreImpact", new Class<?>[] {ObjectNode.class, ObjectNode.class, String.class, ObjectNode.class, ObjectNode.class}, retained, nativeView, ref, before, after);
  }

  private static Object invoke(String name, Class<?>[] types, Object... args) throws Exception {
    Method method;
    try { method = OntologyReviewedComposition.class.getDeclaredMethod(name, types); }
    catch (NoSuchMethodException missing) { throw new AssertionError("Required retained-core consumer is missing: " + name, missing); }
    method.setAccessible(true);
    try { return method.invoke(null, args); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      throw failure;
    }
  }
}
