package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;

/** Reuses actual source/response fixtures; never treats a zero declaration as proof. */
class OntologyOrdinaryEmptyBindingReaderTest {
  @Test void ordinaryMixedReaderAcceptsExactlyAuthenticatedEmptySelection() throws Exception {
    var fixture = fixture(true);
    verify(fixture, published(OntologyUseJobOutcome.blockedNoValidatedBindings(fixture.prepared())), false);
  }

  @Test void supportedAffectedReadingStillAcceptsTheIdenticalReceipt() throws Exception {
    var fixture = fixture(true);
    verify(fixture, published(OntologyUseJobOutcome.blockedNoValidatedBindings(fixture.prepared())), true);
  }

  @Test void existingNonemptyRelationsCannotBeHiddenByAnEmptyReceipt() throws Exception {
    var fixture = fixture(false);
    assertThat(fixture.prepared().packet().input().path("availableBindings").isEmpty()).isFalse();
    var value = falseEmptyReceipt(fixture.prepared());
    assertThatThrownBy(() -> verify(fixture, value, false)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> verify(fixture, value, true)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void wrongOriginsContextAndReceiptFieldsAreRejected() throws Exception {
    var fixture = fixture(true);
    var good = published(OntologyUseJobOutcome.blockedNoValidatedBindings(fixture.prepared()));
    for (String mutation : List.of("origin", "context", "count", "extra", "measurements")) {
      ObjectNode changed = good.toJson();
      ObjectNode receipt = (ObjectNode) changed.at("/validation/diagnostics/0/preparation");
      switch (mutation) {
        case "origin" -> ((ObjectNode) receipt.path("referenceOrigins").elements().next())
            .put("inputFingerprint", "0".repeat(64));
        case "context" -> ((ObjectNode) receipt.path("contextKey")).put("selectionKey", "other-selection");
        case "count" -> receipt.put("availableBindingCount", 1);
        case "extra" -> receipt.put("unexpected", true);
        case "measurements" -> ((ObjectNode) receipt.path("measurements")).put("sourceTextUtf8Bytes", -1);
        default -> throw new AssertionError(mutation);
      }
      var bad = OntologyUsePublishedOutcome.reopen(changed, null);
      assertThatThrownBy(() -> verify(fixture, bad, false)).as(mutation)
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test void missingPrerequisiteCannotBeClaimedAsEmptyBusinessSelection() throws Exception {
    var fixture = fixture(true);
    var snapshots = new LinkedHashMap<>(fixture.snapshots());
    snapshots.remove(fixture.prepared().packet().task().recipeMetadata().path("referenceTaskRef").asText());
    var missing = new Fixture(fixture.manifest(), fixture.prepared(), fixture.outcomes(), snapshots,
        fixture.materialFixture());
    assertThatThrownBy(() -> verify(missing,
        published(OntologyUseJobOutcome.blockedNoValidatedBindings(fixture.prepared())), false))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void publisherRebuildsTheExactPreparationBeforeAcceptingEmptySelection() throws Exception {
    var fixture = fixture(true);
    verifyPublisher(fixture, fixture.prepared());
  }

  @Test void publisherRejectsChangedFingerprintAndMeasurements() throws Exception {
    var fixture = fixture(true);
    var original = fixture.prepared();
    for (boolean changeFingerprint : List.of(true, false)) {
      ObjectNode measurements = original.measurements();
      if (!changeFingerprint) measurements.put("sourceTextUtf8Bytes",
          measurements.path("sourceTextUtf8Bytes").asLong() + 1);
      var changed = new PreparedOntologyUseRequest(original.packet(), original.request(),
          changeFingerprint ? "0".repeat(64) : original.fingerprint(), original.schema(),
          measurements, original.executionIdentity(), original.validationPolicy());
      assertThatThrownBy(() -> verifyPublisher(fixture, changed)).isInstanceOf(IllegalArgumentException.class);
    }
  }

  private record Fixture(UseTaskManifest manifest, PreparedOntologyUseRequest prepared,
      Map<String, OntologyUsePublishedOutcome> outcomes,
      Map<String, OntologyUsePrerequisites.Snapshot> snapshots,
      OntologyUseTaskPlannerTest.Fixture materialFixture) {}

  @SuppressWarnings("unchecked")
  private static Fixture fixture(boolean empty) throws Exception {
    var reference = OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    var request = OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    var task = (UseTaskManifest.Task) invokeFixture("bindingTask", reference);
    String comparison = (String) invokeFixture("bindingComparisonKey", reference, task, request.packet().input());
    ObjectNode raw = OntologyScopedReferenceValidationTest.sourceResponse(request);
    if (empty) raw.path("comparisons").path(comparison).path("sourceMatches").elements()
        .forEachRemaining(value -> ((ObjectNode) value).put("matchesSelectedSource", "NO"));
    Object actual = invokeFixture("sourceFixture", reference, raw);
    var prepared = (PreparedOntologyUseRequest) invokeFixture("prepareBinding", actual);
    List<OntologyUsePrerequisites.Snapshot> prior =
        (List<OntologyUsePrerequisites.Snapshot>) invokeFixture("bindingSnapshots", actual, task);
    var referenceOutcome = (OntologyUseJobOutcome) component(actual, "outcome");
    Map<String, OntologyUsePublishedOutcome> outcomes = new LinkedHashMap<>();
    Map<String, OntologyUsePrerequisites.Snapshot> snapshots = new LinkedHashMap<>();
    for (var snapshot : prior) {
      snapshots.put(snapshot.taskRef(), snapshot);
      if (snapshot.kind() == OntologyUseKind.REFERENCE) {
        outcomes.put(snapshot.taskRef(), published(referenceOutcome));
      } else {
        var local = new OntologyRequestFactory().prepareUse(reference.manifest(), snapshot.taskRef(),
            reference.fixture().corpus(), reference.fixture().materials(), OntologyUsePrerequisites.none(),
            OntologyUseTaskPlannerTest.profile(), OntologyUseTestFixture.executionIdentity());
        var report = new OntologyResultValidator().validate(local, snapshot.response().canonicalJson());
        assertThat(report.structureValid()).isTrue();
        var metadata = referenceOutcome.completeMetadata();
        metadata.put("phase", snapshot.kind() == OntologyUseKind.LOCAL ? "ontologySingleEntry" : "ontologyEntryPair");
        var result = new OntologyUseJobOutcome(snapshot.taskRef(), snapshot.kind(),
            OntologyUseJobOutcome.Status.SUCCEEDED, report.structureValid(), report.contractComplete(),
            report.response().orElseThrow(), report.toJson(), OntologyUseJobOutcome.preparedSnapshot(local),
            local.fingerprint(), metadata);
        outcomes.put(snapshot.taskRef(), published(result));
      }
    }
    return new Fixture(reference.manifest(), prepared, outcomes, snapshots, reference.fixture());
  }

  private static Object component(Object record, String name) throws Exception {
    var method = record.getClass().getDeclaredMethod(name); method.setAccessible(true);
    return method.invoke(record);
  }

  private static Object invokeFixture(String name, Object... arguments) throws Exception {
    var method = Arrays.stream(OntologyScopedBindingRequestTest.class.getDeclaredMethods())
        .filter(value -> value.getName().equals(name) && value.getParameterCount() == arguments.length)
        .filter(value -> { for (int index = 0; index < arguments.length; index++)
          if (!value.getParameterTypes()[index].isInstance(arguments[index])) return false; return true; })
        .findFirst().orElseThrow();
    method.setAccessible(true);
    try { return method.invoke(null, arguments); }
    catch (InvocationTargetException failure) { throw cause(failure); }
  }

  private static OntologyUsePublishedOutcome published(OntologyUseJobOutcome value) {
    var published = OntologyUsePublishedOutcome.from(value);
    return OntologyUsePublishedOutcome.reopen(published.toJson(), published.sourceMap());
  }

  private static OntologyUsePublishedOutcome falseEmptyReceipt(PreparedOntologyUseRequest prepared) {
    ObjectNode value = published(OntologyUseJobOutcome.blocked(prepared.packet().task().taskRef(),
        OntologyUseKind.BUSINESS_BINDING, "ontologyEntryPair", "NO_VALIDATED_BINDINGS")).toJson();
    value.put("inputFingerprint", prepared.fingerprint());
    ObjectNode receipt = ((ObjectNode) value.at("/validation/diagnostics/0")).putObject("preparation");
    receipt.put("schemaVersion", "ontology-use-preparation-receipt-v1").put("taskRef", prepared.packet().task().taskRef())
        .put("kind", "BUSINESS_BINDING").put("inputFingerprint", prepared.fingerprint()).put("blockedAt", "BINDING_SELECTION")
        .put("availableBindingCount", 0);
    receipt.set("contextKey", prepared.packet().input().get("contextKey"));
    receipt.set("referenceOrigins", prepared.packet().sourceMap().get("useFirstReferenceOrigins"));
    receipt.set("measurements", prepared.measurements());
    return OntologyUsePublishedOutcome.reopen(value, null);
  }

  private static void verify(Fixture fixture, OntologyUsePublishedOutcome outcome, boolean affected) throws Exception {
    var directoryType = Arrays.stream(OntologyCheckpointReader.class.getDeclaredClasses())
        .filter(value -> value.getSimpleName().equals("BusinessPriorDirectory")).findFirst().orElseThrow();
    var constructor = directoryType.getDeclaredConstructors()[0]; constructor.setAccessible(true);
    var directory = constructor.newInstance(List.of(), List.of(), fixture.outcomes(), fixture.snapshots());
    var method = OntologyCheckpointReader.class.getDeclaredMethod("verifyMixedOutcomes", UseTaskManifest.class,
        List.class, List.class, directoryType, boolean.class); method.setAccessible(true);
    try { method.invoke(null, fixture.manifest(), fixture.manifest().tasks().stream().map(UseTaskManifest.Task::taskRef).toList(),
        List.of(outcome), directory, affected); }
    catch (InvocationTargetException failure) { throw cause(failure); }
  }

  private static void verifyPublisher(Fixture fixture, PreparedOntologyUseRequest supplied) throws Exception {
    var verified = OntologyUsePrerequisites.withPublishedReferenceEndpointProofs(
        List.copyOf(fixture.snapshots().values()), fixture.outcomes().values().stream()
            .filter(value -> value.kind() == OntologyUseKind.REFERENCE).toList());
    var method = Arrays.stream(OntologyCatalogPublisher.class.getDeclaredMethods())
        .filter(value -> value.getName().equals("verifyEmptyBindingPreparation")).findFirst().orElseThrow();
    method.setAccessible(true);
    try { method.invoke(null, new OntologyRequestFactory(), fixture.manifest(),
        OntologyUseJobOutcome.blockedNoValidatedBindings(fixture.prepared()), supplied,
        fixture.materialFixture().corpus(), fixture.materialFixture().materials(), verified,
        OntologyUseTaskPlannerTest.profile(), (String) invokeFixture("sha256", "binding-scope"),
        (String) invokeFixture("sha256", "binding-final-task-refs"), OntologyUseKind.BUSINESS_BINDING, List.of()); }
    catch (InvocationTargetException failure) { throw cause(failure); }
  }

  private static Exception cause(InvocationTargetException failure) {
    if (failure.getCause() instanceof Exception cause) return cause;
    if (failure.getCause() instanceof Error cause) throw cause;
    throw new AssertionError(failure.getCause());
  }
}
