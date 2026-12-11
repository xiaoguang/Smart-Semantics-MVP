package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Direct request behavior for the new ordinary route; no provider or store is constructed. */
class OntologyReadingDrivenRequestTest {
  private static final List<String> CATEGORIES = List.of("entities", "identities", "properties",
      "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics");
  private static final String REFERENCE =
      "urn:sourceanalysis:ontology-reference-reading-driven-response";

  @ParameterizedTest
  @ValueSource(strings = {"ontology-reading-driven-basic-validation",
      "ontology-reading-driven-literal-evidence-validation"})
  void ordinaryReferenceKeepsAllActualDefinitionsWithoutBusinessEligibilityOrCorroboration(String policy) {
    var fixture = OntologyScopedRelationRequestTest.sourceSelectionCase(true);
    var snapshots = fixture.prerequisites().snapshots().stream().map(snapshot -> {
      ObjectNode response = snapshot.response().toJson();
      response.path("ontology").path("entities").forEach(record -> {
        ((ObjectNode) record).put("modelingKind", "GENERAL_SUPPORT");
        ((ObjectNode) record).put("role", "DETAIL");
      });
      var local = new OntologyRequestFactory().prepareUse(fixture.manifest(), snapshot.taskRef(),
          fixture.fixture().corpus(), fixture.fixture().materials(), OntologyUsePrerequisites.none(),
          OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity());
      return new OntologyUsePrerequisites.Snapshot(snapshot.taskRef(), snapshot.kind(),
          OntologyUseResponse.parse(
              new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(response), local.schema()),
          snapshot.diagnostics(), snapshot.validReferences());
    }).toList();
    var prerequisites = OntologyUsePrerequisites.of(snapshots);
    var factory = new OntologyRequestFactory(OntologyRequestFactory.SCOPED_PROJECTION_V1, policy);
    var prepared = factory.prepareScopedRelationUse(fixture.manifest(), fixture.task().taskRef(),
        fixture.fixture().corpus(), fixture.fixture().materials(), prerequisites,
        OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity(),
        "a".repeat(64), "b".repeat(64), OntologyUseKind.REFERENCE, REFERENCE);

    assertThat(prepared.schema().path("$id").asText()).isEqualTo(REFERENCE);
    assertThat(prepared.schema().path("properties").has("ontology")).isTrue();
    assertThat(prepared.packet().input().path("taskPrerequisites")).hasSize(snapshots.size());
    assertThat(prepared.packet().input().path("entityCatalog").size()).isGreaterThan(0);
    assertThat(prepared.packet().sourceMap().has("referencePriorCorroboration")).isFalse();
    assertThat(prepared.packet().sourceMap().has("useFirstBindingCorroborations")).isFalse();
    assertThat(prepared.request().systemInstructions()).contains("未识别", "未知");
    assertThat(prepared.packet().input().path("sourceUnits")).isNotEmpty();
    assertThat(prepared.packet().input().path("bodyStore")).isNotEmpty();
    OntologyUseWireContract.requireProviderCompatible(prepared.schema());
  }

  @ParameterizedTest
  @ValueSource(strings = {"ontology-reading-driven-basic-validation",
      "ontology-reading-driven-literal-evidence-validation"})
  void ordinaryLocalAndComputationUseTheirOwnSchemaAndRejectHistoricalProtocolSelection(String policy) {
    var fixture = OntologyUseTestFixture.p03();
    var manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    var factory = new OntologyRequestFactory(OntologyRequestFactory.SCOPED_PROJECTION_V1, policy);
    for (var kind : List.of(OntologyUseKind.LOCAL, OntologyUseKind.COMPUTATION)) {
      var task = manifest.tasks().stream().filter(value -> value.kind() == kind).findFirst().orElseThrow();
      String protocol = kind == OntologyUseKind.LOCAL
          ? "urn:sourceanalysis:ontology-local-reading-driven-response"
          : "urn:sourceanalysis:ontology-computation-reading-driven-response";
      var prepared = kind == OntologyUseKind.LOCAL
          ? factory.prepareScopedLocalUse(manifest, task.taskRef(), fixture.corpus(), fixture.materials(),
              OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity(),
              "a".repeat(64), "b".repeat(64), kind, protocol)
          : factory.prepareScopedComputationUse(manifest, task.taskRef(), fixture.corpus(), fixture.materials(),
              OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity(),
              "a".repeat(64), "b".repeat(64), kind, protocol);
      assertThat(prepared.schema().path("$id").asText()).isEqualTo(protocol);
      assertThat(prepared.schema().path("properties").has("ontology")).isTrue();
      assertThat(prepared.packet().input().path("sourceUnits")).isNotEmpty();
      assertThat(prepared.packet().sourceMap().has("referencePriorCorroboration")).isFalse();
    }
    var local = manifest.tasks().stream().filter(value -> value.kind() == OntologyUseKind.LOCAL).findFirst().orElseThrow();
    assertThatThrownBy(() -> factory.prepareScopedLocalUse(manifest, local.taskRef(), fixture.corpus(),
        fixture.materials(), OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity(),
        "a".repeat(64), "b".repeat(64), OntologyUseKind.LOCAL,
        "urn:sourceanalysis:ontology-local-response-v1"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"ontology-reading-driven-basic-validation",
      "ontology-reading-driven-literal-evidence-validation"})
  void ordinaryBindingRetainsEveryActualPriorRelationWithoutEndpointOrSemanticAdmission(String policy) {
    BindingCase binding = bindingCase(policy);
    var prepared = binding.prepared();
    ObjectNode input = prepared.packet().input();
    assertThat(input.path("availableBindings").size()).isEqualTo(2);
    assertThat(input.at("/availableBindings/binding-1/relationRef/path").asText())
        .isEqualTo("/ontology/relations/0");
    assertThat(input.at("/availableBindings/binding-2/relationRef/path").asText())
        .isEqualTo("/ontology/relations/1");
    assertThat(prepared.schema().path("$id").asText())
        .isEqualTo("urn:sourceanalysis:ontology-business-binding-reading-driven-response");
    assertThat(prepared.packet().sourceMap().has("referencePriorCorroboration")).isFalse();
    assertThat(prepared.packet().sourceMap().has("useFirstReferenceOrigins")).isFalse();
    assertThat(input.path("readingContext")).isEqualTo(prepared.packet().task().recipeMetadata());
    ObjectNode raw = response(prepared);
    ObjectNode results = raw.putObject("bindingResults");
    input.path("availableBindings").fields().forEachRemaining(entry -> {
      ObjectNode result = results.putObject(entry.getKey());
      result.set("bindingRef", entry.getValue().path("relationRef"));
      emptyOntology(result.putObject("ontology"));
    });
    assertThat(OntologyUseResponse.parse(bytes(raw), prepared.schema()).toJson()).isEqualTo(raw);
  }

  @ParameterizedTest
  @ValueSource(strings = {"ontology-reading-driven-basic-validation",
      "ontology-reading-driven-literal-evidence-validation"})
  void compactOrdinaryRequestsKeepEveryFrozenBodyAndRestoreTheExactInput(String policy) {
    var fixture = OntologyScopedRelationRequestTest.sourceSelectionCase(true);
    JsonNode frozenBodies = fixture.task().recipe().path("sourceSet").path("bodies");
    for (String projection : List.of(OntologyRequestFactory.SCOPED_READING_PROJECTION,
        OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION)) {
      var prepared = new OntologyRequestFactory(projection, policy).prepareScopedRelationUse(
          fixture.manifest(), fixture.task().taskRef(), fixture.fixture().corpus(),
          fixture.fixture().materials(), fixture.prerequisites(), OntologyUseTaskPlannerTest.profile(),
          OntologyUseTestFixture.executionIdentity(), "a".repeat(64), "b".repeat(64),
          OntologyUseKind.REFERENCE, REFERENCE);
      var actualModel = new org.sourceanalysis.app.artifact.CanonicalJsonCodec()
          .parseCanonical(prepared.request().untrustedInputJson());
      assertThat(actualModel.path("bodyStore")).isEqualTo(frozenBodies);
      assertThat(prepared.packet().input().path("bodyStore")).isEqualTo(frozenBodies);
      assertThat(prepared.packet().validationBasis()).isEqualTo(prepared.packet().input());
      assertThat(actualModel.path("readingContext")).isEqualTo(fixture.task().recipeMetadata());
      OntologyRequestFactory.verifyScopedProjectionReceipt(projection, prepared.packet().task(),
          prepared.packet().modelEvidence(), prepared.packet().sourceMap());
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"ontology-reading-driven-basic-validation",
      "ontology-reading-driven-literal-evidence-validation"})
  void ordinaryAuthorityRejectsBindingMapDriftAndHistoricalSemanticMarkers(String policy) {
    BindingCase binding = bindingCase(policy);
    var prepared = binding.prepared();
    OntologyUseRequestAssembler.verifyReadingDrivenAuthority(binding.manifest(),
        prepared.packet().task().taskRef(), prepared.packet().sourceMap(), binding.prerequisites(),
        prepared.packet().input());
    ObjectNode changed = prepared.packet().sourceMap();
    ((ObjectNode) changed.at("/availableBindings/binding-1/relationRef"))
        .put("path", "/ontology/relations/99");
    assertThatThrownBy(() -> OntologyUseRequestAssembler.verifyReadingDrivenAuthority(binding.manifest(),
        prepared.packet().task().taskRef(), changed, binding.prerequisites(), prepared.packet().input()))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode semantic = prepared.packet().sourceMap();
    semantic.putObject("referencePriorCorroboration");
    assertThatThrownBy(() -> OntologyUseRequestAssembler.verifyReadingDrivenAuthority(binding.manifest(),
        prepared.packet().task().taskRef(), semantic, binding.prerequisites(), null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static BindingCase bindingCase(String policy) {
    var fixture = OntologyScopedRelationRequestTest.sourceSelectionCase(true);
    var factory = new OntologyRequestFactory(OntologyRequestFactory.SCOPED_PROJECTION_V1, policy);
    var reference = factory.prepareScopedRelationUse(fixture.manifest(), fixture.task().taskRef(),
        fixture.fixture().corpus(), fixture.fixture().materials(), fixture.prerequisites(),
        OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity(),
        "a".repeat(64), "b".repeat(64), OntologyUseKind.REFERENCE, REFERENCE);
    ObjectNode referenceRaw = response(reference);
    for (int index = 0; index < 2; index++) {
      ObjectNode relation = ((ObjectNode) referenceRaw.path("ontology")).withArray("relations")
          .addObject().put("businessName", "model relation").put("meaning", "opinion " + index);
      for (String field : List.of("relatedRefs", "conditions", "evidence", "limitations", "details"))
        relation.putArray(field);
      relation.putNull("fromEntityRef"); relation.putNull("toEntityRef");
    }
    var referenceResponse = OntologyUseResponse.parse(bytes(referenceRaw), reference.schema());
    var task = fixture.manifest().tasks().stream()
        .filter(value -> value.kind() == OntologyUseKind.BUSINESS_BINDING)
        .filter(value -> value.dependencyTaskRefs().contains(fixture.task().taskRef()))
        .findFirst().orElseThrow();
    List<OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    for (String dependency : task.dependencyTaskRefs()) {
      var dependencyTask = fixture.manifest().task(dependency);
      OntologyUseResponse prior;
      if (dependency.equals(referenceResponse.taskRef())) prior = referenceResponse;
      else {
        String protocol = OntologyUseWireContract.readingDrivenSchemaId(dependencyTask.kind());
        var prepared = dependencyTask.kind() == OntologyUseKind.LOCAL
            ? factory.prepareScopedLocalUse(fixture.manifest(), dependency, fixture.fixture().corpus(),
                fixture.fixture().materials(), OntologyUseTaskPlannerTest.profile(),
                OntologyUseTestFixture.executionIdentity(), "a".repeat(64), "b".repeat(64), null, protocol)
            : factory.prepareScopedComputationUse(fixture.manifest(), dependency, fixture.fixture().corpus(),
                fixture.fixture().materials(), OntologyUseTaskPlannerTest.profile(),
                OntologyUseTestFixture.executionIdentity(), "a".repeat(64), "b".repeat(64), null, protocol);
        prior = OntologyUseResponse.parse(bytes(response(prepared)), prepared.schema());
      }
      ObjectNode diagnostics = JsonNodeFactory.instance.objectNode();
      diagnostics.putArray("diagnostics"); diagnostics.putArray("isolatedRecords");
      snapshots.add(new OntologyUsePrerequisites.Snapshot(dependency, dependencyTask.kind(), prior,
          diagnostics, List.of()));
    }
    var prerequisites = OntologyUsePrerequisites.of(snapshots);
    var prepared = factory.prepareScopedRelationUse(fixture.manifest(), task.taskRef(),
        fixture.fixture().corpus(), fixture.fixture().materials(), prerequisites,
        OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity(),
        "a".repeat(64), "b".repeat(64), OntologyUseKind.BUSINESS_BINDING,
        "urn:sourceanalysis:ontology-business-binding-reading-driven-response");
    return new BindingCase(fixture.manifest(), prerequisites, prepared);
  }

  private static ObjectNode response(PreparedOntologyUseRequest prepared) {
    var task = prepared.packet().task();
    ObjectNode raw = JsonNodeFactory.instance.objectNode().put("taskRef", task.taskRef())
        .put("kind", task.kind().name());
    if (task.kind() == OntologyUseKind.REFERENCE || task.kind() == OntologyUseKind.BUSINESS_BINDING)
      raw.set("kindVariant", task.recipeMetadata().path("kindVariant"));
    raw.putArray("unknowns");
    ObjectNode scope = raw.putObject("scopeAssessment");
    task.useRefs().forEach(scope.putArray("readUseRefs")::add);
    scope.putArray("unresolvedScope"); scope.putArray("limitations");
    if (task.kind() != OntologyUseKind.BUSINESS_BINDING) emptyOntology(raw.putObject("ontology"));
    return raw;
  }

  private static void emptyOntology(ObjectNode ontology) {
    CATEGORIES.forEach(ontology::putArray);
  }

  private static org.sourceanalysis.app.artifact.ImmutableBytes bytes(ObjectNode value) {
    return new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(value);
  }

  private record BindingCase(UseTaskManifest manifest, OntologyUsePrerequisites prerequisites,
      PreparedOntologyUseRequest prepared) {}
}
