package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Select endpoints once without importing the separate source-unit evidence protocol. */
class OntologySelectedEndpointQuotationContractTest {
  private static final String PROTOCOL = "urn:sourceanalysis:ontology-reference-selected-endpoints-with-quotes";
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  @Test void keepsTheExistingEvidenceInputAndRemovesOnlyDuplicateEndpointFields() {
    var fixture = OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    var old = OntologyScopedRelationRequestTest.prepareScopedRelationUse(fixture);
    var next = prepare(fixture);
    assertThat(next.packet().input()).isEqualTo(old.packet().input());
    assertThat(next.packet().sourceMap()).isEqualTo(old.packet().sourceMap());
    assertThat(next.request().untrustedInputJson()).isEqualTo(old.request().untrustedInputJson());
    assertThat(next.schema().path("$id").asText()).isEqualTo(PROTOCOL);
    assertThat(next.schema().at("/$defs/relation/properties").has("fromEntityRef")).isFalse();
    assertThat(next.schema().at("/$defs/relation/properties").has("toEntityRef")).isFalse();
    assertThat(next.schema().at("/$defs/relation/properties").has("direction")).isTrue();
    assertThat(next.schema().at("/$defs/evidence")).isEqualTo(old.schema().at("/$defs/evidence"));
    assertThat(next.fingerprint()).isNotEqualTo(old.fingerprint());
    assertThat(next.request().presentedUtf8Bytes()).isLessThanOrEqualTo(old.request().presentedUtf8Bytes() + 512);
    OntologyUseWireContract.requireProviderCompatible(next.schema());
  }

  @Test void freshFirstLayerSelectsTheNewCapabilityButFrozenOlderRulesStayUnchanged() throws Exception {
    Method selection;
    try { selection = ReferenceReadingCapability.class.getMethod("forOrdinaryReading", String.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("Normal execution must select the actual declared capability", absent); }
    assertThat(selection.invoke(null, OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION))
        .isEqualTo(ReferenceReadingCapability.forReferenceProtocol(PROTOCOL));
    assertThat(selection.invoke(null, OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2))
        .isEqualTo(ReferenceReadingCapability.SCOPED_ENDPOINTS);
    assertThat(selection.invoke(null, new Object[]{null})).isEqualTo(ReferenceReadingCapability.SCOPED_ENDPOINTS);
  }

  @Test void runtimeFreezesTheSameCapabilityThatTheNormalExecutorWillUse() throws Exception {
    var fixture = OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    Class<?> runtime = Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
    Class<?> target = Class.forName(runtime.getName() + "$Target");
    Object catalog = null;
    for (Object value : target.getEnumConstants()) if (value.toString().equals("CATALOG")) catalog = value;
    Method protocol;
    try { protocol = runtime.getDeclaredMethod("scopedProtocol", target, OntologyUseKind.class,
        java.util.List.class, java.util.List.class, String.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("Fresh and frozen preparation need an exact first-layer rule", absent); }
    protocol.setAccessible(true);
    assertThat(protocol.invoke(null, catalog, OntologyUseKind.REFERENCE, java.util.List.of(fixture.task()),
        java.util.List.of(), OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION)).isEqualTo(PROTOCOL);
    assertThat(protocol.invoke(null, catalog, OntologyUseKind.REFERENCE, java.util.List.of(fixture.task()),
        java.util.List.of(), OntologyRequestFactory.FIRST_LAYER_VALIDATION_V2))
        .isEqualTo("urn:sourceanalysis:ontology-reference-response-v2");
  }

  @Test void resolvesTheSameSelectedPairInEitherDirectionAndRejectsDuplicateAddresses() throws Exception {
    var fixture = OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    var old = OntologyScopedRelationRequestTest.prepareScopedRelationUse(fixture);
    var next = prepare(fixture);
    ObjectNode raw = OntologyScopedReferenceValidationTest.sourceResponse(old);
    JsonNode catalog = next.packet().input().path("entityCatalog");
    String path = null;
    JsonNode first = null, second = null;
    var comparisons = raw.path("comparisons").fields();
    while (comparisons.hasNext()) {
      var comparison = comparisons.next();
      for (int index = 0; index < comparison.getValue().path("bindings").size(); index++) {
        var binding = comparison.getValue().path("bindings").get(index);
        ObjectNode relation = (ObjectNode) binding.path("relation");
        JsonNode a = catalog.path(binding.path("sourceEntityKey").asText());
        JsonNode b = catalog.path(binding.path("currentEntityKey").asText());
        boolean forward = relation.path("fromEntityRef").equals(a);
        relation.remove(java.util.List.of("fromEntityRef", "toEntityRef"));
        relation.put("direction", forward ? "FIRST_TO_SECOND" : "SECOND_TO_FIRST");
        path = "/comparisons/" + comparison.getKey() + "/bindings/" + index + "/relation";
        first = a; second = b;
      }
    }
    assertThat(path).isNotNull();
    OntologyUseResponse parsed = OntologyUseResponse.parse(JSON.encodeCanonical(raw), next.schema());
    var nextReport = new OntologyResultValidator().validate(next, parsed.canonicalJson());
    var originalRaw = OntologyScopedReferenceValidationTest.sourceResponse(old);
    var originalReport = new OntologyResultValidator().validate(old, JSON.encodeCanonical(originalRaw));
    assertThat(nextReport.structureValid()).isTrue();
    assertThat(nextReport.validReferences()).isEqualTo(originalReport.validReferences());
    Method resolver;
    try { resolver = OntologyUseResponse.class.getMethod("resolveReferenceEndpoints", OntologyUseResponse.class, ObjectNode.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("Single endpoint selection must reach the actual program resolver", absent); }
    Object resolved = resolver.invoke(null, parsed, next.packet().sourceMap());
    Method from = resolved.getClass().getMethod("fromEntityRef", String.class);
    Method to = resolved.getClass().getMethod("toEntityRef", String.class);
    ObjectNode relation = (ObjectNode) raw.at(path);
    relation.put("direction", "FIRST_TO_SECOND");
    var forward = resolver.invoke(null, OntologyUseResponse.parse(JSON.encodeCanonical(raw), next.schema()), next.packet().sourceMap());
    assertThat(((OntologyRecordRef) from.invoke(forward, path)).toJson()).isEqualTo(first);
    assertThat(((OntologyRecordRef) to.invoke(forward, path)).toJson()).isEqualTo(second);
    relation.put("direction", "SECOND_TO_FIRST");
    var reverse = resolver.invoke(null, OntologyUseResponse.parse(JSON.encodeCanonical(raw), next.schema()), next.packet().sourceMap());
    assertThat(((OntologyRecordRef) from.invoke(reverse, path)).toJson()).isEqualTo(second);
    assertThat(((OntologyRecordRef) to.invoke(reverse, path)).toJson()).isEqualTo(first);
    relation.set("fromEntityRef", first);
    assertThatThrownBy(() -> OntologyUseResponse.parse(JSON.encodeCanonical(raw), next.schema())).isInstanceOf(IllegalArgumentException.class);
    assertThat(old.schema().path("$id").asText()).isEqualTo("urn:sourceanalysis:ontology-reference-response-v2");
  }

  @Test void preservesAnExplicitNoLinkWithoutCreatingAnEndpoint() {
    var fixture = OntologyScopedRelationRequestTest.fixedPageGeneralLinkCase();
    var old = OntologyScopedRelationRequestTest.prepareScopedRelationUse(fixture);
    var next = prepare(fixture);
    ObjectNode raw = OntologyScopedReferenceValidationTest.generalNoLinkResponse(old);
    var report = new OntologyResultValidator().validate(next, JSON.encodeCanonical(raw));
    assertThat(report.structureValid()).isTrue();
    assertThat(raw.path("linkResults").findValues("bindings")).allSatisfy(value -> assertThat(value).isEmpty());
  }

  @Test void businessBindingConsumesTheActuallyResolvedSelectedRelation() throws Exception {
    var fixture = OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    var old = OntologyScopedRelationRequestTest.prepareScopedRelationUse(fixture);
    var next = prepare(fixture);
    ObjectNode raw = OntologyScopedReferenceValidationTest.sourceResponse(old);
    for (JsonNode scene : raw.path("comparisons")) for (JsonNode binding : scene.path("bindings")) {
      ObjectNode relation = (ObjectNode) binding.path("relation");
      JsonNode first = next.packet().input().path("entityCatalog").path(binding.path("sourceEntityKey").asText());
      boolean forward = first.equals(relation.path("fromEntityRef"));
      relation.remove(java.util.List.of("fromEntityRef", "toEntityRef"));
      relation.put("direction", forward ? "FIRST_TO_SECOND" : "SECOND_TO_FIRST");
    }
    Method pack = OntologyScopedBindingRequestTest.class.getDeclaredMethod("sourceFixtureV3",
        OntologyScopedRelationRequestTest.ReferenceCase.class, PreparedOntologyUseRequest.class, ObjectNode.class);
    pack.setAccessible(true);
    Object actual = pack.invoke(null, fixture, next, raw);
    Method binding = OntologyScopedBindingRequestTest.class.getDeclaredMethod("prepareBinding", actual.getClass());
    binding.setAccessible(true);
    PreparedOntologyUseRequest result;
    try { result = (PreparedOntologyUseRequest) binding.invoke(null, actual); }
    catch (java.lang.reflect.InvocationTargetException problem) { throw new AssertionError("The normal next stage must accept the authentic selected-endpoint proof", problem.getCause()); }
    assertThat(result.packet().input().path("availableBindings")).isNotEmpty();
    assertThat(next.packet().input().has("referenceEvidenceUnits")).isFalse();
  }

  @Test void independentReadRecomputesTheSelectedSchemaFromTheExactModelProjection() throws Exception {
    var fixture = OntologyScopedRelationRequestTest.sourceSelectionCase(false);
    String rule = OntologyRequestFactory.SCOPED_READING_PROJECTION;
    var factory = new OntologyRequestFactory(rule, OntologyRequestFactory.DISTINCT_RECORD_ISSUES_VALIDATION);
    var prepared = factory.prepareScopedRelationUse(fixture.manifest(), fixture.task().taskRef(),
        fixture.fixture().corpus(), fixture.fixture().materials(), fixture.prerequisites(),
        OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity(),
        "a".repeat(64), "b".repeat(64), OntologyUseKind.REFERENCE, PROTOCOL);
    Method verify;
    try { verify = OntologyRequestFactory.class.getMethod("verifyScopedSelectedEndpointSchema", String.class,
        UseTaskManifest.Task.class, ObjectNode.class, ObjectNode.class, JsonNode.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("Independent reading must verify the schema behind the raw projection", absent); }
    verify.invoke(null, rule, prepared.packet().task(), prepared.packet().modelEvidence(), prepared.packet().sourceMap(), prepared.schema());
    ObjectNode drift = (ObjectNode) prepared.schema().deepCopy(); drift.put("title", "not the frozen schema");
    assertThatThrownBy(() -> verify.invoke(null, rule, prepared.packet().task(), prepared.packet().modelEvidence(), prepared.packet().sourceMap(), drift))
        .isInstanceOf(java.lang.reflect.InvocationTargetException.class).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static PreparedOntologyUseRequest prepare(OntologyScopedRelationRequestTest.ReferenceCase fixture) {
    return new OntologyRequestFactory().prepareScopedRelationUse(fixture.manifest(), fixture.task().taskRef(),
        fixture.fixture().corpus(), fixture.fixture().materials(), fixture.prerequisites(),
        OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity(),
        "a".repeat(64), "b".repeat(64), OntologyUseKind.REFERENCE, PROTOCOL);
  }
}
