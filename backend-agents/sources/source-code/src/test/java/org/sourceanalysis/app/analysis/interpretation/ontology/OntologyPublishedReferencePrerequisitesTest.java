package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Cross-run R endpoint-proof checks using the actual typed published outcome. */
class OntologyPublishedReferencePrerequisitesTest {
  private static final String BUSINESS_PROTOCOL =
      "urn:sourceanalysis:ontology-business-binding-response-v2";
  private static final Set<String> SNAPSHOT_FIELDS =
      Set.of("taskRef", "kind", "response", "diagnostics", "validReferences");

  @Test
  void publishedReferenceCarrierMatchesPrivateBindingAndKeepsOldSnapshotWire() throws Exception {
    Fixture fixture = actualFixtureWithOneInvalidSibling();
    OntologyUsePrerequisites privateCarrier = privateCarrier(fixture);
    OntologyUsePrerequisites publishedCarrier = publishedCarrier(fixture);

    assertThat(fixture.rOutcome().response().orElseThrow().toJson())
        .isEqualTo(fixture.publishedR().response().orElseThrow().toJson());
    assertThat(fixture.publishedR().sourceMap())
        .isEqualTo(fixture.rOutcome().preparedSnapshot().path("sourceMap"));
    assertThat(fixture.publishedR().toJson().has("preparedSnapshot")).isFalse();
    assertThat(fixture.publishedR().toJson().has("sourceMap")).isFalse();

    assertThat(publishedCarrier.toJson()).isEqualTo(privateCarrier.toJson());
    for (JsonNode snapshot : publishedCarrier.toJson()) {
      assertThat(fields(snapshot)).containsExactlyInAnyOrderElementsOf(SNAPSHOT_FIELDS);
      assertThat(snapshot.has("referenceEndpointProofs")).isFalse();
    }

    PreparedOntologyUseRequest privateBinding = prepareBinding(fixture, privateCarrier);
    PreparedOntologyUseRequest publishedBinding = prepareBinding(fixture, publishedCarrier);
    assertThat(publishedBinding.packet().task().taskRef())
        .isEqualTo(privateBinding.packet().task().taskRef());
    assertThat(publishedBinding.packet().task().kind())
        .isEqualTo(privateBinding.packet().task().kind());
    assertThat(publishedBinding.packet().task().entryIds())
        .isEqualTo(privateBinding.packet().task().entryIds());
    assertThat(publishedBinding.packet().task().useRefs())
        .isEqualTo(privateBinding.packet().task().useRefs());
    assertThat(publishedBinding.packet().task().dependencyTaskRefs())
        .isEqualTo(privateBinding.packet().task().dependencyTaskRefs());
    assertThat(publishedBinding.packet().task().recipe())
        .isEqualTo(privateBinding.packet().task().recipe());
    assertThat(publishedBinding.packet().input())
        .isEqualTo(privateBinding.packet().input());
    assertThat(publishedBinding.packet().sourceMap())
        .isEqualTo(privateBinding.packet().sourceMap());
    assertThat(publishedBinding.packet().organizationReceipt())
        .isEqualTo(privateBinding.packet().organizationReceipt());
    assertThat(publishedBinding.schema()).isEqualTo(privateBinding.schema());
    assertThat(publishedBinding.fingerprint()).isEqualTo(privateBinding.fingerprint());

    JsonNode publishedInput = publishedBinding.packet().input();
    JsonNode availableBindings = publishedInput.path("availableBindings");
    OntologyRecordRef survivingRelation =
        fixture.rSnapshot().validReferences().stream()
            .filter(reference -> "relations".equals(reference.category()))
            .filter(
                reference ->
                    availableBindings.findValues("relationRef").stream()
                        .anyMatch(relationRef -> relationRef.equals(reference.toJson())))
            .findFirst()
            .orElseThrow();
    String comparisonKey = publishedInput.path("contextKey").path("comparisonKey").asText();
    assertThat(fixture.rSnapshot().validReferences()).contains(survivingRelation);
    assertThat(survivingRelation.taskRef())
        .isEqualTo(publishedInput.path("contextKey").path("referenceTask").asText());
    assertThat(survivingRelation.path())
        .startsWith("/comparisons/" + comparisonKey + "/bindings/");
    assertThat(availableBindings.toString())
        .contains(survivingRelation.path());
  }

  @Test
  void publishedReferenceCarrierRejectsDuplicateMismatchMissingAndWrongSchemaProofs()
      throws Exception {
    Fixture fixture = actualFixtureWithOneInvalidSibling();

    assertThatThrownBy(
            () ->
                publishedCarrier(
                    List.of(fixture.publishedR(), fixture.publishedR()),
                    fixture.snapshots()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("REFERENCE_ENDPOINT_PROOF_INVALID");

    OntologyRecordRef legalButNotValid = legalRecordOutsideSnapshot(fixture);
    List<OntologyRecordRef> mismatchedReferences =
        new ArrayList<>(fixture.rSnapshot().validReferences());
    mismatchedReferences.add(legalButNotValid);
    OntologyUsePrerequisites.Snapshot referenceMismatch =
        new OntologyUsePrerequisites.Snapshot(
            fixture.rSnapshot().taskRef(),
            fixture.rSnapshot().kind(),
            fixture.rSnapshot().response(),
            fixture.rSnapshot().diagnostics(),
            mismatchedReferences);
    assertThatThrownBy(
            () ->
                publishedCarrier(
                    List.of(fixture.publishedR()), replaceR(fixture, referenceMismatch)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("REFERENCE_ENDPOINT_PROOF_INVALID");

    ObjectNode changedDiagnostics = fixture.rSnapshot().diagnostics();
    changedDiagnostics
        .withArray("isolatedRecords")
        .add(fixture.rSnapshot().validReferences().get(0).toJson());
    OntologyUsePrerequisites.Snapshot diagnosticsMismatch =
        new OntologyUsePrerequisites.Snapshot(
            fixture.rSnapshot().taskRef(),
            fixture.rSnapshot().kind(),
            fixture.rSnapshot().response(),
            changedDiagnostics,
            fixture.rSnapshot().validReferences());
    assertThatThrownBy(
            () ->
                publishedCarrier(
                    List.of(fixture.publishedR()),
                    replaceR(fixture, diagnosticsMismatch)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("REFERENCE_ENDPOINT_PROOF_INVALID");

    OntologyUsePublishedOutcome missingResponse =
        OntologyUsePublishedOutcome.from(
            OntologyUseJobOutcome.blocked(
                fixture.rOutcome().taskRef(),
                OntologyUseKind.REFERENCE,
                "published-reference-test",
                "REFERENCE_ENDPOINT_PROOF_MISSING"));
    assertThatThrownBy(
            () -> publishedCarrier(List.of(missingResponse), fixture.snapshots()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("REFERENCE_ENDPOINT_PROOF_INVALID");

    ObjectNode wrongSchema = fixture.publishedR().toJson();
    ((ObjectNode) wrongSchema.path("response"))
        .put("schemaVersion", "urn:sourceanalysis:ontology-reference-response-v1");
    assertThatThrownBy(
            () -> OntologyUsePublishedOutcome.reopen(wrongSchema, fixture.publishedR().sourceMap()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void foreignPublishedSourceMapMayReachFactoryButCannotBindSameManifest() throws Exception {
    Fixture fixture = actualFixtureWithOneInvalidSibling();
    ObjectNode foreignSourceMap = fixture.publishedR().sourceMap();
    foreignSourceMap.put(
        "sourceKey", foreignSourceMap.path("sourceKey").asText() + "-foreign");
    OntologyUsePublishedOutcome foreignPublished =
        OntologyUsePublishedOutcome.reopen(fixture.publishedR().toJson(), foreignSourceMap);

    OntologyUsePrerequisites carrier =
        publishedCarrier(List.of(foreignPublished), fixture.snapshots());
    assertThatThrownBy(() -> prepareBinding(fixture, carrier))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("REFERENCE_ENDPOINT_PROOF_INVALID");
  }

  private static OntologyUsePrerequisites privateCarrier(Fixture fixture) {
    return OntologyUsePrerequisites.withReferenceEndpointProofs(
        fixture.snapshots(), List.of(fixture.rOutcome()));
  }

  private static OntologyUsePrerequisites publishedCarrier(Fixture fixture) throws Exception {
    return publishedCarrier(List.of(fixture.publishedR()), fixture.snapshots());
  }

  private static OntologyUsePrerequisites publishedCarrier(
      List<OntologyUsePublishedOutcome> published,
      List<OntologyUsePrerequisites.Snapshot> snapshots)
      throws Exception {
    Method method =
        OntologyUsePrerequisites.class.getDeclaredMethod(
            "withPublishedReferenceEndpointProofs", List.class, List.class);
    return (OntologyUsePrerequisites) invoke(method, null, snapshots, published);
  }

  private static PreparedOntologyUseRequest prepareBinding(
      Fixture fixture, OntologyUsePrerequisites prerequisites) throws Exception {
    Method method =
        OntologyScopedBindingRequestTest.class.getDeclaredMethod(
            "prepareBinding",
            fixture.referenceCase().getClass(),
            UseTaskManifest.Task.class,
            OntologyUsePrerequisites.class,
            OntologyUseKind.class,
            String.class);
    return (PreparedOntologyUseRequest)
        invoke(
            method,
            null,
            fixture.referenceCase(),
            fixture.bindingTask(),
            prerequisites,
            OntologyUseKind.BUSINESS_BINDING,
            BUSINESS_PROTOCOL);
  }

  private static Fixture actualFixtureWithOneInvalidSibling() throws Exception {
    Method sourceFixture = declared(OntologyScopedBindingRequestTest.class, "sourceFixture");
    Object referenceFixture = invoke(sourceFixture, null);
    Object referenceCase = accessor(referenceFixture, "reference");
    PreparedOntologyUseRequest rPrepared =
        (PreparedOntologyUseRequest) accessor(referenceFixture, "prepared");

    ObjectNode raw =
        (ObjectNode)
            invoke(
                declared(
                    OntologyScopedReferenceValidationTest.class,
                    "sourceResponse",
                    PreparedOntologyUseRequest.class),
                null,
                rPrepared);
    String comparisonKey = raw.path("comparisons").fieldNames().next();
    ObjectNode comparison = (ObjectNode) raw.path("comparisons").path(comparisonKey);
    assertThat(comparison.path("bindings").size()).isGreaterThanOrEqualTo(2);
    String sourceEntityKey = comparison.path("bindings").path(1).path("sourceEntityKey").asText();
    ObjectNode sourceMatch =
        (ObjectNode) comparison.path("sourceMatches").path(sourceEntityKey);
    assertThat(sourceMatch).isNotNull();
    sourceMatch.put("matchesSelectedSource", "NO");

    referenceFixture =
        invoke(
            OntologyScopedBindingRequestTest.class.getDeclaredMethod(
                "sourceFixture", referenceCase.getClass(), ObjectNode.class),
            null,
            referenceCase,
            raw);
    referenceCase = accessor(referenceFixture, "reference");
    UseTaskManifest.Task bindingTask =
        (UseTaskManifest.Task)
            invoke(
                OntologyScopedBindingRequestTest.class.getDeclaredMethod(
                    "bindingTask", referenceCase.getClass()),
                null,
                referenceCase);
    @SuppressWarnings("unchecked")
    List<OntologyUsePrerequisites.Snapshot> snapshots =
        (List<OntologyUsePrerequisites.Snapshot>)
            invoke(
                OntologyScopedBindingRequestTest.class.getDeclaredMethod(
                    "bindingSnapshots", referenceFixture.getClass(), UseTaskManifest.Task.class),
                null,
                referenceFixture,
                bindingTask);
    OntologyUseJobOutcome rOutcome =
        (OntologyUseJobOutcome) accessor(referenceFixture, "outcome");
    OntologyUsePrerequisites.Snapshot rSnapshot = rOutcome.snapshot().orElseThrow();
    assertThat(rSnapshot.validReferences())
        .anyMatch(reference -> "relations".equals(reference.category()));
    return new Fixture(
        referenceFixture,
        referenceCase,
        bindingTask,
        snapshots,
        rSnapshot,
        rOutcome,
        OntologyUsePublishedOutcome.from(rOutcome));
  }

  private static OntologyRecordRef legalRecordOutsideSnapshot(Fixture fixture) {
    Set<OntologyRecordRef> valid = new HashSet<>(fixture.rSnapshot().validReferences());
    return OntologyUsePrerequisites.completeRecordDirectory(
            fixture.rSnapshot().taskRef(),
            fixture.rSnapshot().kind(),
            fixture.rSnapshot().response().toJson())
        .stream()
        .filter(reference -> !valid.contains(reference))
        .findFirst()
        .orElseThrow();
  }

  private static List<OntologyUsePrerequisites.Snapshot> replaceR(
      Fixture fixture, OntologyUsePrerequisites.Snapshot replacement) {
    List<OntologyUsePrerequisites.Snapshot> result = new ArrayList<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : fixture.snapshots()) {
      result.add(
          snapshot.taskRef().equals(replacement.taskRef()) ? replacement : snapshot);
    }
    return List.copyOf(result);
  }

  private static Set<String> fields(JsonNode value) {
    Set<String> result = new HashSet<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static Method declared(Class<?> type, String name, Class<?>... parameterTypes)
      throws NoSuchMethodException {
    return type.getDeclaredMethod(name, parameterTypes);
  }

  private static Object accessor(Object target, String name) throws Exception {
    return invoke(target.getClass().getDeclaredMethod(name), target);
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    method.setAccessible(true);
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw failure;
    }
  }

  private record Fixture(
      Object referenceFixture,
      Object referenceCase,
      UseTaskManifest.Task bindingTask,
      List<OntologyUsePrerequisites.Snapshot> snapshots,
      OntologyUsePrerequisites.Snapshot rSnapshot,
      OntologyUseJobOutcome rOutcome,
      OntologyUsePublishedOutcome publishedR) {}
}
