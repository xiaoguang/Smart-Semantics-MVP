package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Finite preparation regressions for SOURCE BUSINESS_BINDING v2 candidate continuity. */
class OntologyScopedBindingPreparationReviewTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final String PENDING_DIAGNOSTIC = "QUOTE_NOT_UNIQUE_CONTIGUOUS";

  @Test
  void sourceBindingRetainsPendingFixedObservationWhenChosenSceneHasNoRelations() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        pendingSourceObservationCase();
    PreparedOntologyUseRequest preparedReference =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    UseTaskManifest.Task binding = bindingTask(reference);
    String comparisonKey =
        comparisonKey(
            preparedReference.packet().input(),
            requiredText(binding.recipe(), "candidateKey", "BUSINESS_BINDING recipe"));
    List<OntologyRecordRef> rawOtherSceneRelations =
        relationRefs(
            OntologyScopedReferenceValidationTest.sourceResponse(preparedReference),
            preparedReference.packet().task().taskRef(),
            comparisonKey,
            false);
    assertThat(rawOtherSceneRelations)
        .as("the neutral R fixture retains raw relations in another fixed scene")
        .isNotEmpty();

    ObjectNode response = OntologyScopedReferenceValidationTest.sourceResponse(preparedReference);
    ObjectNode chosenScene =
        (ObjectNode) response.path("comparisons").path(comparisonKey);
    assertThat(chosenScene.path("bindings")).isNotEmpty();
    chosenScene
        .path("sourceMatches")
        .fields()
        .forEachRemaining(
            entry -> ((ObjectNode) entry.getValue()).put("matchesSelectedSource", "NO"));

    OntologyUseResponse parsed =
        OntologyScopedReferenceValidationTest.parseV2(preparedReference, response);
    OntologyUseValidationReport report =
        OntologyScopedReferenceValidationTest.validate(preparedReference, parsed);
    assertThat(report.structureValid()).isTrue();
    assertThat(report.validReferences())
        .as("the shared invalid SOURCE observation isolates all dependent R relations")
        .doesNotContainAnyElementsOf(rawOtherSceneRelations);
    assertThat(report.validReferences())
        .noneMatch(
            value ->
                "relations".equals(value.category())
                    && value.path().startsWith(scenePrefix(comparisonKey)));

    Object referenceFixture = invokeSourceFixture(reference, response);
    PreparedOntologyUseRequest preparedBinding =
        invokePrepareBinding(referenceFixture, reference, binding);
    ObjectNode input = preparedBinding.packet().input();
    OntologyRecordRef selectedSource = selectedSource(reference);

    assertThat(pendingReferences(input)).containsExactly(selectedSource);
    assertThat(recordList(input.path("validReferenceCatalog")))
        .doesNotContain(selectedSource);
    assertThat(input.path("availableBindings")).isEmpty();
    assertThat(input.path("entityCatalog")).isEmpty();
    assertThat(preparedBinding.schema().toString())
        .as("typed pending contexts must be able to name the exact SOURCE observation")
        .contains(selectedSource.taskRef(), selectedSource.path());
  }

  @Test
  void sourceBindingRejectsAnExistingUnrelatedPageOperationUse() {
    Object normalFixture = invokeSourceFixture();
    PreparedOntologyUseRequest normalBinding = invokePrepareBinding(normalFixture);
    assertThat(normalBinding.packet().input().path("availableBindings")).isNotEmpty();

    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    UseTaskManifest.Task originalBinding = bindingTask(reference);
    String candidateUse = requiredText(originalBinding.recipe(), "candidateUseRef", "binding recipe");
    String ownerUse = reference.task().recipe().path("currentOwnerUseRefs").path(0).asText();
    assertThat(originalBinding.useRefs())
        .as("the untouched SOURCE binding carries its fixed candidate and owner uses")
        .contains(candidateUse, ownerUse);

    String unrelatedPageUse =
        unrelatedPageOperationUse(reference.fixture().materials(), Set.of(candidateUse, ownerUse));
    assertThat(originalBinding.useRefs())
        .as("the selected extra is an existing unrelated PAGE_OPERATION")
        .doesNotContain(unrelatedPageUse);

    UseTaskManifest forgedManifest =
        manifestWithAdditionalUse(reference.manifest(), originalBinding, unrelatedPageUse);
    UseTaskManifest.Task forgedBinding =
        bindingTaskForCandidate(
            forgedManifest,
            reference.task().taskRef(),
            candidateUse,
            originalBinding.recipe().path("candidateKey").asText());
    assertThat(forgedBinding.recipe()).isEqualTo(originalBinding.recipe());
    assertThat(forgedBinding.dependencyTaskRefs())
        .containsExactlyInAnyOrderElementsOf(originalBinding.dependencyTaskRefs());
    OntologyScopedRelationRequestTest.ReferenceCase forgedReference =
        new OntologyScopedRelationRequestTest.ReferenceCase(
            reference.fixture(), forgedManifest, reference.task(), reference.prerequisites());
    PreparedOntologyUseRequest preparedReference =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(forgedReference);
    ObjectNode response = OntologyScopedReferenceValidationTest.sourceResponse(preparedReference);
    Object forgedFixture = invokeSourceFixture(forgedReference, response);

    assertThatThrownBy(
            () -> invokePrepareBinding(forgedFixture, forgedReference, forgedBinding))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("REFERENCE_ENDPOINT_PROOF_INVALID");
  }

  private static OntologyScopedRelationRequestTest.ReferenceCase pendingSourceObservationCase() {
    OntologyScopedRelationRequestTest.ReferenceCase original =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    OntologyRecordRef selectedSource = selectedSource(original);
    List<OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    boolean replaced = false;
    for (OntologyUsePrerequisites.Snapshot snapshot : original.prerequisites().snapshots()) {
      if (!snapshot.taskRef().equals(selectedSource.taskRef())) {
        snapshots.add(snapshot);
        continue;
      }
      replaced = true;
      List<OntologyRecordRef> retained =
          snapshot.validReferences().stream()
              .filter(reference -> !reference.equals(selectedSource))
              .toList();
      assertThat(snapshot.validReferences()).contains(selectedSource);
      assertThat(retained)
          .as("the real LOCAL snapshot still exposes concrete definitions")
          .anyMatch(reference -> "entities".equals(reference.category()));
      ObjectNode diagnostics = JSON.objectNode();
      diagnostics
          .putArray("diagnostics")
          .addObject()
          .put("code", PENDING_DIAGNOSTIC)
          .put("targetRef", selectedSource.path());
      snapshots.add(
          new OntologyUsePrerequisites.Snapshot(
              snapshot.taskRef(),
              snapshot.kind(),
              snapshot.response(),
              diagnostics,
              retained));
    }
    assertThat(replaced).as("the actual owner LOCAL snapshot for the fixed observation").isTrue();
    return new OntologyScopedRelationRequestTest.ReferenceCase(
        original.fixture(),
        original.manifest(),
        original.task(),
        OntologyUsePrerequisites.of(snapshots));
  }

  private static OntologyRecordRef selectedSource(
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    String ownerUse = reference.task().recipe().path("currentOwnerUseRefs").path(0).asText();
    UseTaskManifest.Task owner = localTaskForUse(reference.manifest(), ownerUse);
    String selectionKey = requiredText(reference.task().recipe(), "selectionKey", "REFERENCE recipe");
    return new OntologyRecordRef(
        owner.taskRef(),
        "sourceObservations",
        "/sourceObservations/" + pointerToken(selectionKey));
  }

  private static UseTaskManifest.Task bindingTask(
      OntologyScopedRelationRequestTest.ReferenceCase reference) {
    String referenceTaskRef = reference.task().taskRef();
    List<UseTaskManifest.Task> bindings =
        reference.manifest().tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(
                task ->
                    referenceTaskRef.equals(
                        task.recipe().path("referenceTaskRef").asText()))
            .toList();
    assertThat(bindings)
        .as("actual manifest BUSINESS_BINDING candidate for R " + referenceTaskRef)
        .isNotEmpty();
    return bindings.get(0);
  }

  private static UseTaskManifest.Task localTaskForUse(
      UseTaskManifest manifest, String useRef) {
    List<UseTaskManifest.Task> matches =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .filter(task -> useRef.equals(task.recipe().path("currentUseRef").asText()))
            .toList();
    assertThat(matches).as("actual LOCAL task for use " + useRef).hasSize(1);
    return matches.get(0);
  }

  private static UseTaskManifest.Task bindingTaskForCandidate(
      UseTaskManifest manifest, String referenceTaskRef, String candidateUse, String candidateKey) {
    List<UseTaskManifest.Task> matches =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(
                task ->
                    referenceTaskRef.equals(
                        task.recipe().path("referenceTaskRef").asText()))
            .filter(task -> candidateUse.equals(task.recipe().path("candidateUseRef").asText()))
            .filter(task -> candidateKey.equals(task.recipe().path("candidateKey").asText()))
            .toList();
    assertThat(matches).as("forged SOURCE binding candidate").hasSize(1);
    return matches.get(0);
  }

  private static String comparisonKey(ObjectNode input, String candidateKey) {
    List<String> matches = new ArrayList<>();
    input.path("fixedComparisons")
        .fields()
        .forEachRemaining(
            entry -> {
              if (candidateKey.equals(entry.getValue().path("candidateKey").asText())) {
                matches.add(entry.getKey());
              }
            });
    assertThat(matches).as("one fixed R scene for candidate " + candidateKey).hasSize(1);
    return matches.get(0);
  }

  private static List<OntologyRecordRef> relationRefs(
      ObjectNode response, String taskRef, String comparisonKey, boolean chosen) {
    String prefix = scenePrefix(comparisonKey);
    return OntologyUsePrerequisites.completeRecordDirectory(
            taskRef, OntologyUseKind.REFERENCE, response).stream()
        .filter(reference -> "relations".equals(reference.category()))
        .filter(reference -> reference.path().startsWith(prefix) == chosen)
        .sorted(Comparator.comparing(OntologyRecordRef::path))
        .toList();
  }

  private static String scenePrefix(String comparisonKey) {
    return "/comparisons/" + pointerToken(comparisonKey) + "/bindings/";
  }

  private static Set<OntologyRecordRef> pendingReferences(JsonNode input) {
    Set<OntologyRecordRef> result = new LinkedHashSet<>();
    for (JsonNode candidate : input.path("pendingReadingCandidates")) {
      result.add(recordFrom(candidate.path("ref")));
    }
    return result;
  }

  private static List<OntologyRecordRef> recordList(JsonNode values) {
    List<OntologyRecordRef> result = new ArrayList<>();
    for (JsonNode value : values) result.add(recordFrom(value));
    return result;
  }

  private static OntologyRecordRef recordFrom(JsonNode value) {
    return new OntologyRecordRef(
        value.path("taskRef").asText(),
        value.path("category").asText(),
        value.path("path").asText());
  }

  private static String unrelatedPageOperationUse(
      OntologyUseMaterials materials, Set<String> fixedUses) {
    for (JsonNode use : materials.useInventoryRows()) {
      String useRef = use.path("useKey").asText();
      if ("PAGE_OPERATION".equals(use.path("role").asText())
          && !fixedUses.contains(useRef)
          && !useRef.isBlank()) {
        return useRef;
      }
    }
    throw new AssertionError("actual neutral fixture has no unrelated PAGE_OPERATION use");
  }

  private static UseTaskManifest manifestWithAdditionalUse(
      UseTaskManifest original, UseTaskManifest.Task binding, String additionalUse) {
    List<String> useRefs = new ArrayList<>(binding.useRefs());
    useRefs.add(additionalUse);
    useRefs = useRefs.stream().distinct().sorted().toList();
    String forgedTaskRef =
        UseTaskManifest.taskRefFor(
            original.sourceKey(),
            binding.kind(),
            binding.entryIds(),
            useRefs,
            binding.recipe());

    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    for (UseTaskManifest.Task task : original.tasks()) {
      String taskRef = task.taskRef().equals(binding.taskRef()) ? forgedTaskRef : task.taskRef();
      List<String> dependencies =
          task.dependencyTaskRefs().stream()
              .map(
                  dependency ->
                      dependency.equals(binding.taskRef()) ? forgedTaskRef : dependency)
              .toList();
      if (task.taskRef().equals(binding.taskRef())) {
        tasks.add(
            new UseTaskManifest.Task(
                forgedTaskRef,
                task.kind(),
                task.entryIds(),
                useRefs,
                dependencies,
                task.recipe()));
      } else {
        tasks.add(
            new UseTaskManifest.Task(
                taskRef,
                task.kind(),
                task.entryIds(),
                task.useRefs(),
                dependencies,
                task.recipe()));
      }
    }

    ObjectNode persisted = original.toJson();
    return new UseTaskManifest(
        original.sourceKey(),
        persisted.path("materialFingerprint").asText(),
        persisted.path("oldManifestFingerprint").asText(),
        tasks,
        expansions(persisted.path("singleTaskExpansions"), binding.taskRef(), forgedTaskRef),
        expansions(persisted.path("pairTaskExpansions"), binding.taskRef(), forgedTaskRef));
  }

  private static Map<String, List<String>> expansions(
      JsonNode values, String oldTaskRef, String newTaskRef) {
    Map<String, List<String>> result = new LinkedHashMap<>();
    for (JsonNode value : values) {
      String oldRoot = value.path("oldTaskRef").asText();
      List<String> taskRefs = new ArrayList<>();
      for (JsonNode taskRef : value.path("taskRefs")) {
        taskRefs.add(
            oldTaskRef.equals(taskRef.asText()) ? newTaskRef : taskRef.asText());
      }
      result.put(oldRoot, List.copyOf(taskRefs));
    }
    return result;
  }

  private static Object invokeSourceFixture(
      OntologyScopedRelationRequestTest.ReferenceCase reference, ObjectNode response) {
    try {
      Method method =
          OntologyScopedBindingRequestTest.class.getDeclaredMethod(
              "sourceFixture",
              OntologyScopedRelationRequestTest.ReferenceCase.class,
              ObjectNode.class);
      method.setAccessible(true);
      return method.invoke(null, reference, response);
    } catch (InvocationTargetException failure) {
      throw unwrap("actual R sourceFixture(reference,response) failed", failure);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("actual R sourceFixture(reference,response) API is unavailable", failure);
    }
  }

  private static Object invokeSourceFixture() {
    try {
      Method method =
          OntologyScopedBindingRequestTest.class.getDeclaredMethod("sourceFixture");
      method.setAccessible(true);
      return method.invoke(null);
    } catch (InvocationTargetException failure) {
      throw unwrap("actual R sourceFixture() failed", failure);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("actual R sourceFixture() API is unavailable", failure);
    }
  }

  private static PreparedOntologyUseRequest invokePrepareBinding(Object referenceFixture) {
    try {
      Method method =
          OntologyScopedBindingRequestTest.class.getDeclaredMethod(
              "prepareBinding", referenceFixture.getClass());
      method.setAccessible(true);
      Object prepared = method.invoke(null, referenceFixture);
      assertThat(prepared).isInstanceOf(PreparedOntologyUseRequest.class);
      return (PreparedOntologyUseRequest) prepared;
    } catch (InvocationTargetException failure) {
      throw unwrap("actual B prepareBinding helper failed", failure);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("actual B prepareBinding helper API is unavailable", failure);
    }
  }

  private static PreparedOntologyUseRequest invokePrepareBinding(
      Object referenceFixture,
      OntologyScopedRelationRequestTest.ReferenceCase reference,
      UseTaskManifest.Task binding) {
    try {
      Method snapshotsMethod =
          OntologyScopedBindingRequestTest.class.getDeclaredMethod(
              "bindingSnapshots", referenceFixture.getClass(), UseTaskManifest.Task.class);
      snapshotsMethod.setAccessible(true);
      @SuppressWarnings("unchecked")
      List<OntologyUsePrerequisites.Snapshot> snapshots =
          (List<OntologyUsePrerequisites.Snapshot>)
              snapshotsMethod.invoke(null, referenceFixture, binding);

      Method outcomeMethod = referenceFixture.getClass().getDeclaredMethod("outcome");
      outcomeMethod.setAccessible(true);
      OntologyUseJobOutcome outcome =
          (OntologyUseJobOutcome) outcomeMethod.invoke(referenceFixture);
      OntologyUsePrerequisites prerequisites =
          OntologyUsePrerequisites.withReferenceEndpointProofs(snapshots, List.of(outcome));

      Method prepareMethod =
          OntologyScopedBindingRequestTest.class.getDeclaredMethod(
              "prepareBinding",
              OntologyScopedRelationRequestTest.ReferenceCase.class,
              UseTaskManifest.Task.class,
              OntologyUsePrerequisites.class,
              OntologyUseKind.class,
              String.class);
      prepareMethod.setAccessible(true);
      Object prepared =
          prepareMethod.invoke(
              null,
              reference,
              binding,
              prerequisites,
              OntologyUseKind.BUSINESS_BINDING,
              "urn:sourceanalysis:ontology-business-binding-response-v2");
      assertThat(prepared).isInstanceOf(PreparedOntologyUseRequest.class);
      return (PreparedOntologyUseRequest) prepared;
    } catch (InvocationTargetException failure) {
      throw unwrap("actual targeted B prepareBinding helper failed", failure);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError(
          "actual targeted B prepareBinding helper API is unavailable", failure);
    }
  }

  private static RuntimeException unwrap(String message, InvocationTargetException failure) {
    Throwable cause = failure.getCause();
    if (cause instanceof RuntimeException runtime) return runtime;
    if (cause instanceof Error error) throw error;
    throw new AssertionError(message, cause);
  }

  private static String requiredText(JsonNode parent, String field, String location) {
    JsonNode value = parent.path(field);
    if (!value.isTextual() || value.asText().isBlank()) {
      throw new AssertionError(location + " missing " + field);
    }
    return value.asText();
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }
}
