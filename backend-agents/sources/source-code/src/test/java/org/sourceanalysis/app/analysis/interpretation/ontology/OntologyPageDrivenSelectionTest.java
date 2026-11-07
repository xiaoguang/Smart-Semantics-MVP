package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OntologyPageDrivenSelectionTest {
  private static final String OLD_MANIFEST_FINGERPRINT =
      "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

  @Test
  void selectsPageRootsAndIndependentComputationWithoutTechnicalExpansion() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTaskPlannerTest.fixture();
    TaskGraph graph = taskGraph(fixture.materials());

    OntologyUseScopeSelection selection =
        OntologyTaskPlanner.selectFrontendUses(fixture.materials(), graph.manifest(), Set.of());

    assertThat(pageEntryIds(fixture.materials())).containsExactly("entry-current");
    assertThat(selection.pageEntryIds()).containsExactly("entry-current");
    assertThat(selection.additionalEntryIds()).isEmpty();
    assertThat(selection.entryIds()).containsExactly("entry-current");
    assertThat(selection.directTaskRefs())
        .containsExactlyInAnyOrder(
            graph.pageTaskRef(), graph.secondPageTaskRef(), graph.independentComputationRef());
    assertThat(selection.taskRefs())
        .containsExactlyInAnyOrder(
            graph.pageTaskRef(), graph.secondPageTaskRef(), graph.independentComputationRef());
    assertThat(selection.dependencyAdditions()).isEmpty();
    assertThat(selection.excludedTaskRefs())
        .containsExactlyInAnyOrder(
            graph.backendPeerRef(),
            graph.backendThirdRef(),
            graph.crossEntryRef(),
            graph.dependencyThirdRef(),
            graph.transitiveThirdRef(),
            graph.unrelatedNeighborRef(),
            graph.emptyEntryRef());
  }

  @Test
  void addingBackendEntrySelectsExactCrossEntryTaskAndOnlyItsDependencyClosure() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTaskPlannerTest.fixture();
    TaskGraph graph = taskGraph(fixture.materials());
    String beforeFingerprint = graph.manifest().fingerprint();
    List<String> beforeRecipes =
        graph.manifest().tasks().stream().map(task -> task.recipe().toString()).toList();

    OntologyUseScopeSelection selection =
        OntologyTaskPlanner.selectFrontendUses(
            fixture.materials(), graph.manifest(), Set.of("entry-peer"));

    assertThat(selection.entryIds()).containsExactly("entry-current", "entry-peer");
    assertThat(selection.directTaskRefs())
        .containsExactlyInAnyOrder(
            graph.pageTaskRef(),
            graph.secondPageTaskRef(),
            graph.independentComputationRef(),
            graph.backendPeerRef(),
            graph.crossEntryRef());
    assertThat(selection.taskRefs())
        .containsExactlyInAnyOrder(
            graph.pageTaskRef(),
            graph.secondPageTaskRef(),
            graph.independentComputationRef(),
            graph.backendPeerRef(),
            graph.crossEntryRef(),
            graph.dependencyThirdRef(),
            graph.transitiveThirdRef());
    assertThat(selection.dependencyAdditions())
        .extracting(addition -> addition.taskRef())
        .containsExactlyInAnyOrder(graph.dependencyThirdRef(), graph.transitiveThirdRef());
    assertThat(selection.dependencyAdditions())
        .anySatisfy(
            addition -> {
              assertThat(addition.taskRef()).isEqualTo(graph.dependencyThirdRef());
              assertThat(addition.requiredByTaskRefs()).containsExactly(graph.crossEntryRef());
            })
        .anySatisfy(
            addition -> {
              assertThat(addition.taskRef()).isEqualTo(graph.transitiveThirdRef());
              assertThat(addition.requiredByTaskRefs())
                  .containsExactly(graph.dependencyThirdRef());
            });
    assertThat(selection.excludedTaskRefs())
        .containsExactlyInAnyOrder(
            graph.backendThirdRef(), graph.unrelatedNeighborRef(), graph.emptyEntryRef());

    assertThat(graph.manifest().fingerprint()).isEqualTo(beforeFingerprint);
    assertThat(graph.manifest().tasks())
        .extracting(task -> task.recipe().toString())
        .containsExactlyElementsOf(beforeRecipes);
  }

  @Test
  void emptyEntryIdsCannotBecomeDirectSelectedTasks() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTaskPlannerTest.fixture();
    TaskGraph graph = taskGraph(fixture.materials());

    OntologyUseScopeSelection selection =
        OntologyTaskPlanner.selectFrontendUses(fixture.materials(), graph.manifest(), Set.of());

    assertThat(selection.directTaskRefs()).doesNotContain(graph.emptyEntryRef());
    assertThat(selection.taskRefs()).doesNotContain(graph.emptyEntryRef());
    assertThat(selection.excludedTaskRefs()).contains(graph.emptyEntryRef());
  }

  @Test
  void missingPageAliasCreatesGapWithoutInferringEntryFromPageMetadata() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTaskPlannerTest.fixture();
    String pageUseRef = pageUseRefs(fixture.materials()).get(0);
    OntologyUseMaterials materials = isolatedPageMaterial(fixture.materials(), pageUseRef, false);
    TaskGraph graph = taskGraph(materials);

    OntologyUseScopeSelection selection =
        OntologyTaskPlanner.selectFrontendUses(materials, graph.manifest(), Set.of());

    assertThat(selection.pageEntryIds()).isEmpty();
    assertThat(selection.directTaskRefs()).isEmpty();
    assertThat(selection.taskRefs()).isEmpty();
    assertPageAliasGap(selection, pageUseRef);
  }

  @Test
  void conflictingPageAliasCreatesGapWithoutChoosingEitherOwner() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTaskPlannerTest.fixture();
    String pageUseRef = pageUseRefs(fixture.materials()).get(0);
    OntologyUseMaterials materials = isolatedPageMaterial(fixture.materials(), pageUseRef, true);
    TaskGraph graph = taskGraph(materials);

    OntologyUseScopeSelection selection =
        OntologyTaskPlanner.selectFrontendUses(materials, graph.manifest(), Set.of());

    assertThat(selection.pageEntryIds()).isEmpty();
    assertThat(selection.directTaskRefs()).isEmpty();
    assertThat(selection.taskRefs()).isEmpty();
    assertPageAliasGap(selection, pageUseRef);
  }

  @Test
  void receiptIsStableAndDefensiveAcrossSetAndManifestInsertionOrder() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTaskPlannerTest.fixture();
    TaskGraph graph = taskGraph(fixture.materials());
    Set<String> firstAdditional =
        new LinkedHashSet<>(List.of("entry-third", "entry-peer"));
    Set<String> reversedAdditional =
        new LinkedHashSet<>(List.of("entry-peer", "entry-third"));

    OntologyUseScopeSelection first =
        OntologyTaskPlanner.selectFrontendUses(
            fixture.materials(), graph.manifest(), firstAdditional);
    OntologyUseScopeSelection second =
        OntologyTaskPlanner.selectFrontendUses(
            fixture.materials(), graph.reversedManifest(), reversedAdditional);

    assertThat(first.receipt()).isEqualTo(second.receipt());
    ObjectNode receipt = first.receipt();
    assertThat(receipt.path("sourceMapSha256").asText())
        .isEqualTo(fixture.materials().sourceMapSha256());
    assertThat(receipt.path("manifestFingerprint").asText())
        .isEqualTo(graph.manifest().fingerprint());
    assertThat(textValues(receipt.path("pageEntryIds"))).containsExactly("entry-current");
    assertThat(textValues(receipt.path("additionalEntryIds")))
        .containsExactly("entry-peer", "entry-third");
    assertThat(textValues(receipt.path("entryIds")))
        .containsExactly("entry-current", "entry-peer", "entry-third");
    assertThat(textValues(receipt.path("directTaskRefs")))
        .containsExactlyElementsOf(
            sorted(
                graph.pageTaskRef(),
                graph.secondPageTaskRef(),
                graph.independentComputationRef(),
                graph.backendPeerRef(),
                graph.backendThirdRef(),
                graph.dependencyThirdRef(),
                graph.transitiveThirdRef(),
                graph.unrelatedNeighborRef(),
                graph.crossEntryRef()));
    assertThat(textValues(receipt.path("taskRefs")))
        .containsExactlyElementsOf(textValues(receipt.path("directTaskRefs")));
    assertThat(textValues(receipt.path("excludedTaskRefs")))
        .containsExactly(graph.emptyEntryRef());
    assertThat(receipt.path("dependencyAdditions")).isEmpty();
    assertThat(receipt.path("gaps")).isEmpty();
    assertThat(first.receipt().toString())
        .contains(
            fixture.materials().sourceMapSha256(),
            graph.manifest().fingerprint(),
            graph.pageTaskRef(),
            graph.secondPageTaskRef(),
            graph.independentComputationRef(),
            graph.crossEntryRef(),
            graph.dependencyThirdRef(),
            graph.transitiveThirdRef(),
            graph.backendThirdRef(),
            graph.unrelatedNeighborRef());

    ObjectNode copy = first.receipt();
    copy.put("testMutation", true);
    assertThat(first.receipt().has("testMutation")).isFalse();
  }

  @Test
  void boundedUseReadersRemainIndependentForPageDrivenSelection() {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTaskPlannerTest.fixture();
    OntologyUseMaterials materials = fixture.materials();
    TaskGraph graph = taskGraph(materials);

    ArrayNode useRows = materials.useInventoryRows();
    ObjectNode pageUse =
        (ObjectNode)
            useRows.valueStream()
                .filter(use -> "PAGE_OPERATION".equals(use.path("role").asText()))
                .findFirst()
                .orElseThrow();
    ObjectNode originalPageUse = pageUse.deepCopy();
    String pageUseRef = pageUse.path("useKey").asText();

    ArrayNode aliasRows = materials.useAliasRows();
    ObjectNode pageAlias =
        (ObjectNode)
            aliasRows.valueStream()
                .filter(alias -> "PAGE_OPERATION".equals(alias.path("role").asText()))
                .filter(alias -> pageUseRef.equals(alias.path("alias").asText()))
                .findFirst()
                .orElseThrow();
    ObjectNode originalPageAlias = pageAlias.deepCopy();

    pageUse.put("useKey", "mutated-use-ref");
    pageAlias.put("entryId", "mutated-entry");
    useRows.removeAll();
    aliasRows.removeAll();

    assertThat(materials.useInventoryRows().valueStream().toList()).contains(originalPageUse);
    assertThat(materials.useAliasRows().valueStream().toList()).contains(originalPageAlias);

    OntologyUseScopeSelection selection =
        OntologyTaskPlanner.selectFrontendUses(materials, graph.manifest(), Set.of());

    assertThat(selection.pageEntryIds()).containsExactly("entry-current");
    assertThat(selection.directTaskRefs())
        .containsExactlyInAnyOrder(
            graph.pageTaskRef(), graph.secondPageTaskRef(), graph.independentComputationRef());
  }

  private static void assertPageAliasGap(
      OntologyUseScopeSelection selection, String expectedUseRef) {
    assertThat(selection.gaps())
        .anySatisfy(
            gap -> {
              assertThat(gap.useRef()).isEqualTo(expectedUseRef);
              assertThat(gap.code()).contains("PAGE_OPERATION").contains("ALIAS");
            });
  }

  private static OntologyUseMaterials isolatedPageMaterial(
      OntologyUseMaterials original, String pageUseRef, boolean conflictingAlias) {
    ObjectNode input = original.input();
    ArrayNode uses = input.withArray("useInventory");
    for (int index = uses.size() - 1; index >= 0; index--) {
      JsonNode use = uses.get(index);
      if ("PAGE_OPERATION".equals(use.path("role").asText())
          && !pageUseRef.equals(use.path("useKey").asText())) {
        uses.remove(index);
      }
    }

    ObjectNode sourceMap = original.sourceMap();
    ArrayNode aliases = ((ObjectNode) sourceMap.path("aliases")).withArray("uses");
    ObjectNode retainedPageAlias = null;
    for (int index = aliases.size() - 1; index >= 0; index--) {
      JsonNode alias = aliases.get(index);
      if (!"PAGE_OPERATION".equals(alias.path("role").asText())) continue;
      if (!pageUseRef.equals(alias.path("alias").asText())) {
        aliases.remove(index);
      } else {
        retainedPageAlias = (ObjectNode) alias;
      }
    }
    if (!conflictingAlias) {
      for (int index = aliases.size() - 1; index >= 0; index--) {
        if (pageUseRef.equals(aliases.get(index).path("alias").asText())) {
          aliases.remove(index);
        }
      }
    } else {
      ObjectNode conflict = retainedPageAlias.deepCopy();
      conflict.put("entryId", "entry-peer");
      aliases.add(conflict);
    }
    return new OntologyUseMaterials(
        original.sourceKey(), input, original.organizationReceipt(), sourceMap);
  }

  private static List<String> pageEntryIds(OntologyUseMaterials materials) {
    Set<String> entryIds = new LinkedHashSet<>();
    ObjectNode input = materials.input();
    ObjectNode sourceMap = materials.sourceMap();
    for (JsonNode use : input.path("useInventory")) {
      if (!"PAGE_OPERATION".equals(use.path("role").asText())) continue;
      String useKey = use.path("useKey").asText();
      for (JsonNode alias : sourceMap.path("aliases").path("uses")) {
        if (useKey.equals(alias.path("alias").asText())) {
          entryIds.add(alias.path("entryId").asText());
        }
      }
    }
    return entryIds.stream().sorted().toList();
  }

  private static List<String> textValues(JsonNode node) {
    List<String> values = new ArrayList<>();
    node.elements().forEachRemaining(value -> values.add(value.asText()));
    return values;
  }

  private static List<String> sorted(String... values) {
    return List.of(values).stream().sorted().toList();
  }

  private static List<String> pageUseRefs(OntologyUseMaterials materials) {
    return refsForRole(materials, "PAGE_OPERATION");
  }

  private static List<String> backendUseRefs(
      OntologyUseMaterials materials, String entryId) {
    ObjectNode sourceMap = materials.sourceMap();
    return sourceMap.path("aliases").path("uses").valueStream()
        .filter(alias -> entryId.equals(alias.path("entryId").asText()))
        .filter(alias -> "BACKEND_OPERATION".equals(alias.path("role").asText()))
        .map(alias -> alias.path("alias").asText())
        .sorted()
        .toList();
  }

  private static List<String> refsForRole(OntologyUseMaterials materials, String role) {
    return materials.input().path("useInventory").valueStream()
        .filter(use -> role.equals(use.path("role").asText()))
        .map(use -> use.path("useKey").asText())
        .sorted()
        .toList();
  }

  private static TaskGraph taskGraph(OntologyUseMaterials materials) {
    List<String> pageUseRefs = pageUseRefs(materials);
    String pageUseRef = pageUseRefs.get(0);
    String secondPageUseRef = pageUseRefs.size() > 1 ? pageUseRefs.get(1) : pageUseRef;
    String peerBackendUseRef = backendUseRefs(materials, "entry-peer").get(0);
    String thirdBackendUseRef = backendUseRefs(materials, "entry-third").get(0);

    UseTaskManifest.Task pageTask =
        task(
            materials.sourceKey(),
            OntologyUseKind.LOCAL,
            List.of("entry-current"),
            List.of(pageUseRef),
            List.of(),
            "page-task");
    UseTaskManifest.Task independentComputation =
        task(
            materials.sourceKey(),
            OntologyUseKind.COMPUTATION,
            List.of("entry-current"),
            List.of(pageUseRef),
            List.of(),
            "independent-computation");
    UseTaskManifest.Task secondPageTask =
        task(
            materials.sourceKey(),
            OntologyUseKind.LOCAL,
            List.of("entry-current"),
            List.of(secondPageUseRef),
            List.of(),
            "second-page-task");
    UseTaskManifest.Task backendPeer =
        task(
            materials.sourceKey(),
            OntologyUseKind.COMPUTATION,
            List.of("entry-peer"),
            List.of(peerBackendUseRef),
            List.of(),
            "backend-peer");
    UseTaskManifest.Task backendThird =
        task(
            materials.sourceKey(),
            OntologyUseKind.COMPUTATION,
            List.of("entry-third"),
            List.of(thirdBackendUseRef),
            List.of(),
            "backend-third");
    UseTaskManifest.Task dependencyThird =
        task(
            materials.sourceKey(),
            OntologyUseKind.COMPUTATION,
            List.of("entry-third"),
            List.of(thirdBackendUseRef),
            List.of(),
            "dependency-third");
    UseTaskManifest.Task transitiveThird =
        task(
            materials.sourceKey(),
            OntologyUseKind.COMPUTATION,
            List.of("entry-third"),
            List.of(thirdBackendUseRef),
            List.of(),
            "transitive-third");
    dependencyThird =
        task(
            materials.sourceKey(),
            OntologyUseKind.COMPUTATION,
            List.of("entry-third"),
            List.of(thirdBackendUseRef),
            List.of(transitiveThird.taskRef()),
            "dependency-third");
    UseTaskManifest.Task unrelatedNeighbor =
        task(
            materials.sourceKey(),
            OntologyUseKind.REFERENCE,
            List.of("entry-third"),
            List.of(thirdBackendUseRef),
            List.of(),
            "unrelated-neighbor");
    UseTaskManifest.Task crossEntry =
        task(
            materials.sourceKey(),
            OntologyUseKind.BUSINESS_BINDING,
            List.of("entry-current", "entry-peer"),
            List.of(pageUseRef, peerBackendUseRef),
            List.of(dependencyThird.taskRef()),
            "cross-entry");
    UseTaskManifest.Task emptyEntry =
        task(
            materials.sourceKey(),
            OntologyUseKind.COMPUTATION,
            List.of(),
            List.of(pageUseRef),
            List.of(),
            "empty-entry");

    List<UseTaskManifest.Task> tasks =
        List.of(
            pageTask,
            independentComputation,
            secondPageTask,
            backendPeer,
            backendThird,
            dependencyThird,
            transitiveThird,
            unrelatedNeighbor,
            crossEntry,
            emptyEntry);
    return new TaskGraph(
        new UseTaskManifest(
            materials.sourceKey(),
            materials.materialFingerprint(),
            OLD_MANIFEST_FINGERPRINT,
            tasks,
            Map.of(),
            Map.of()),
        pageTask.taskRef(),
        independentComputation.taskRef(),
        secondPageTask.taskRef(),
        backendPeer.taskRef(),
        backendThird.taskRef(),
        dependencyThird.taskRef(),
        transitiveThird.taskRef(),
        unrelatedNeighbor.taskRef(),
        crossEntry.taskRef(),
        emptyEntry.taskRef(),
        tasks);
  }

  private static UseTaskManifest.Task task(
      String sourceKey,
      OntologyUseKind kind,
      List<String> entryIds,
      List<String> useRefs,
      List<String> dependencyTaskRefs,
      String label) {
    ObjectNode recipe = JsonNodeFactory.instance.objectNode().put("fixtureTask", label);
    List<String> sortedEntryIds = entryIds.stream().sorted().toList();
    List<String> sortedUseRefs = useRefs.stream().sorted().toList();
    String taskRef =
        UseTaskManifest.taskRefFor(sourceKey, kind, sortedEntryIds, sortedUseRefs, recipe);
    return new UseTaskManifest.Task(
        taskRef, kind, sortedEntryIds, sortedUseRefs, dependencyTaskRefs, recipe);
  }

  private record TaskGraph(
      UseTaskManifest manifest,
      String pageTaskRef,
      String independentComputationRef,
      String secondPageTaskRef,
      String backendPeerRef,
      String backendThirdRef,
      String dependencyThirdRef,
      String transitiveThirdRef,
      String unrelatedNeighborRef,
      String crossEntryRef,
      String emptyEntryRef,
      List<UseTaskManifest.Task> tasks) {
    UseTaskManifest reversedManifest() {
      List<UseTaskManifest.Task> reversed = new ArrayList<>(tasks);
      reversed.sort(Comparator.comparing(UseTaskManifest.Task::taskRef).reversed());
      return new UseTaskManifest(
          manifest.sourceKey(),
          manifest.materialFingerprint(),
          manifest.oldManifestFingerprint(),
          reversed,
          Map.of(),
          Map.of());
    }
  }
}
