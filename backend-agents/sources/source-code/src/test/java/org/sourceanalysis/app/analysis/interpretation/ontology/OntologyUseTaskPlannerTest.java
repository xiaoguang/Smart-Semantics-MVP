package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/**
 * P03 direct tests for the frozen source-first use task graph.
 *
 * <p>The fixture is deliberately neutral. Its material is produced through P02's real
 * {@code prepareUses} path, then copied into the package-private material boundary so the tests
 * can add only literal-navigation rows whose spans are present in the saved bodies.
 */
class OntologyUseTaskPlannerTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String SOURCE_KEY = "frozen-neutral-source";
  private static final String METHOD_KEY = "neutral.SharedService#run(String)";
  private static final String SHARED_STATEMENT = "neutral.shared.statement";
  private static final String PAGE_PATH = "src/ui/NeutralPage.js";
  private static final String JAVA_PATH = "src/main/java/neutral/SharedService.java";
  private static final String XML_PATH = "src/main/resources/neutral-mapper.xml";
  private static final String JAVA_BODY =
      "public int run(String mode) {\n"
          + "  return mode.length();\n"
          + "}\n";
  private static final String CHANGED_JAVA_BODY =
      "public int run(String mode) {\n"
          + "  return mode.length() + 1;\n"
          + "}\n";
  private static final String PAGE_ONE_PATH = "src/ui/ScopeOnePage.js";
  private static final String PAGE_TWO_PATH = "src/ui/ScopeTwoPage.js";
  private static final String SCOPE_PICKER_BODY =
      "function sourcePicker(mode) { return mode; }\n";
  private static final String SCOPE_PICKER_TWO_BODY =
      "function sourcePicker(mode) { return mode + '-two'; }\n";
  private static final String PAGE_ONE_BODY =
      "function currentOne() {\n"
          + "  const model = {};\n"
          + "  model.mode = 'alpha';\n"
          + "  return sourcePicker('alpha');\n"
          + "}\n"
          + SCOPE_PICKER_BODY;
  private static final String PAGE_TWO_BODY =
      "function currentTwo() {\n"
          + "  const model = {};\n"
          + "  model.mode = 'beta';\n"
          + "  return sourcePicker('beta');\n"
          + "}\n"
          + SCOPE_PICKER_TWO_BODY;
  private static final String XML_BODY =
      "<mapper namespace=\"neutral.SharedMapper\">\n"
          + "  <select id=\"run\">select value from neutral_values</select>\n"
          + "</mapper>\n";

  @Test
  void plansLocalReferenceAndBindingScopesFromActualUseMaterials() {
    Fixture fixture = fixture();
    var manifest = plan(fixture);
    Map<String, UseTaskManifest.Task> byRef = tasksByRef(manifest.tasks());

    Set<String> rootUses = rootUseRefs(fixture.materials);
    assertThat(tasksOf(manifest, OntologyUseKind.LOCAL))
        .extracting(task -> task.useRefs().get(0))
        .containsExactlyInAnyOrderElementsOf(rootUses);
    assertThat(tasksOf(manifest, OntologyUseKind.LOCAL))
        .allSatisfy(task -> assertThat(task.recipe().toString()).doesNotContain("modelAnswer"));

    List<UseTaskManifest.Task> sourceReferences =
        tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
            .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
            .toList();
    assertThat(sourceReferences).hasSize(2);
    assertThat(tasksOf(manifest, OntologyUseKind.LOCAL))
        .noneMatch(task -> task.useRefs().stream().anyMatch(sourceSelectionRefs(fixture.materials)::contains));

    List<UseTaskManifest.Task> bindings = tasksOf(manifest, OntologyUseKind.BUSINESS_BINDING);
    assertThat(bindings).isNotEmpty();
    for (UseTaskManifest.Task binding : bindings) {
      Set<OntologyUseKind> dependencyKinds =
          binding.dependencyTaskRefs().stream()
              .map(byRef::get)
              .peek(dependency -> assertThat(dependency).isNotNull())
              .map(task -> task.kind())
              .collect(Collectors.toCollection(LinkedHashSet::new));
      assertThat(dependencyKinds)
          .contains(OntologyUseKind.LOCAL, OntologyUseKind.REFERENCE, OntologyUseKind.COMPUTATION);
    }

    for (UseTaskManifest.Task reference : tasksOf(manifest, OntologyUseKind.REFERENCE)) {
      assertThat(reference.dependencyTaskRefs()).isNotEmpty();
      assertThat(reference.dependencyTaskRefs()).allSatisfy(ref -> assertThat(byRef.get(ref).kind()).isEqualTo(OntologyUseKind.LOCAL));
    }
    assertThat(tasksOf(manifest, OntologyUseKind.COMPUTATION))
        .allSatisfy(task -> assertThat(task.dependencyTaskRefs()).isEmpty());

    assertEveryTaskClosesToPreparedSources(manifest, fixture.materials);
    JsonNode currentMethod =
        row(
            fixture.materials.input().path("sourceUnits"),
            "unitRef",
            sourceUnitRef(fixture.materials.sourceMap(), "entry-current", METHOD_KEY));
    JsonNode peerMethod =
        row(
            fixture.materials.input().path("sourceUnits"),
            "unitRef",
            sourceUnitRef(fixture.materials.sourceMap(), "entry-peer", METHOD_KEY));
    assertThat(currentMethod.path("bodyRef")).isEqualTo(peerMethod.path("bodyRef"));
    assertThat(textValues(currentMethod.path("useRefs")))
        .doesNotContainAnyElementsOf(textValues(peerMethod.path("useRefs")));
    assertThat(manifest.toJson().path("tasks").size()).isEqualTo(manifest.tasks().size());
    assertThat(manifest.tasks()).extracting(task -> task.taskRef()).doesNotHaveDuplicates();
  }

  @Test
  void keepsOneToManyLiteralCandidatesAndGapsWithoutGuessing() {
    Fixture fixture = fixture();
    var manifest = plan(fixture);
    List<String> currentUses = pageRootUseRefs(fixture.materials, "entry-current");
    String selectionOne =
        selectionRef(fixture.materials, "selection-current-one:direct-call");
    String selectionMany =
        selectionRef(fixture.materials, "selection-current-two:direct-call");

    UseTaskManifest.Task one = sourceReference(manifest, selectionOne);
    UseTaskManifest.Task many = sourceReference(manifest, selectionMany);
    String oneRecipe = one.recipe().toString();
    String manyRecipe = many.recipe().toString();

    assertThat(oneRecipe).contains(selectionOne, currentUses.get(0)).doesNotContain(currentUses.get(1), currentUses.get(2));
    assertThat(manyRecipe)
        .contains(selectionMany, currentUses.get(0), currentUses.get(1))
        .doesNotContain(currentUses.get(2));

    String graph = manifest.toJson().toString();
    assertThat(graph)
        .contains("NON_LITERAL_ASSIGNMENT", "CONDITIONAL_ASSIGNMENT", "CONFLICTING_LITERAL", "MULTI_OWNER_LITERAL")
        .doesNotContain("confirmedRelationship", "modelAnswer", "entityAnswer");
  }

  @Test
  void partitionsNativeSharedPhysicalLiteralByEntryOwnership() {
    Fixture fixture = nativeSharedLiteralTwoEntryFixture();
    ObjectNode input = fixture.materials.input();
    ObjectNode sourceMap = fixture.materials.sourceMap();
    JsonNode literal = row(sourceMap.path("literalNavigation"), "target", "model.kind");

    assertThat(literal).as("native projected shared literal").isNotNull();
    String sharedBody = literal.path("bodyRef").asText();
    assertThat(sharedBody).isNotBlank();
    assertThat(row(input.path("bodyStore"), "bodyRef", sharedBody)).isNotNull();
    Set<String> leftEntryUnits =
        sourceUnitRefsForEntry(input, sourceMap, "native-entry-left");
    Set<String> rightEntryUnits =
        sourceUnitRefsForEntry(input, sourceMap, "native-entry-right");
    Set<String> leftLiteralUnits =
        literalUnitRefsForEntry(literal, input, sourceMap, "native-entry-left");
    Set<String> rightLiteralUnits =
        literalUnitRefsForEntry(literal, input, sourceMap, "native-entry-right");
    assertThat(leftLiteralUnits).hasSize(3);
    assertThat(rightLiteralUnits).hasSize(3);
    assertThat(leftEntryUnits).containsAll(leftLiteralUnits);
    assertThat(rightEntryUnits).containsAll(rightLiteralUnits);
    Set<String> projectedLiteralUnits = new LinkedHashSet<>(leftLiteralUnits);
    projectedLiteralUnits.addAll(rightLiteralUnits);
    assertThat(textValues(literal.path("unitRefs")))
        .containsExactlyInAnyOrderElementsOf(projectedLiteralUnits);

    String leftRoot = pageRootUseRefs(fixture.materials, "native-entry-left").get(0);
    String rightRoot = pageRootUseRefs(fixture.materials, "native-entry-right").get(0);
    assertThat(textValues(literal.path("useRefs")))
        .contains(leftRoot, rightRoot);
    Set<String> leftSelections = sourceSelectionRefsForEntry(input, sourceMap, "native-entry-left");
    Set<String> rightSelections = sourceSelectionRefsForEntry(input, sourceMap, "native-entry-right");
    assertThat(leftSelections).hasSize(1);
    assertThat(rightSelections).hasSize(1);
    assertThat(textValues(literal.path("selectionRefs")))
        .containsExactlyInAnyOrderElementsOf(
            new LinkedHashSet<>(List.of(leftSelections.iterator().next(), rightSelections.iterator().next())));

    UseTaskManifest manifest = plan(fixture);
    List<UseTaskManifest.Task> references =
        tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
            .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
            .toList();
    assertThat(references).hasSize(2);

    UseTaskManifest.Task leftReference = taskForEntry(references, "native-entry-left");
    UseTaskManifest.Task rightReference = taskForEntry(references, "native-entry-right");
    assertThat(leftReference.recipe().path("candidates")).hasSize(1);
    assertThat(leftReference.recipe().path("candidates").get(0).path("candidateUseRef").asText())
        .isEqualTo(leftRoot);
    assertThat(rightReference.recipe().path("candidates")).isEmpty();
    assertThat(rightReference.recipe().path("gaps").toString()).contains("NO_LITERAL_CANDIDATE");

    JsonNode leftCurrent =
        leftReference.recipe().path("candidates").get(0).path("currentLiteral");
    assertThat(textValues(leftCurrent.path("unitRefs")))
        .containsExactlyInAnyOrderElementsOf(leftLiteralUnits);
    assertThat(textValues(leftCurrent.path("useRefs")))
        .contains(leftRoot)
        .doesNotContain(rightRoot);
    assertThat(textValues(leftCurrent.path("selectionRefs")))
        .containsExactly(leftSelections.iterator().next());
    assertThat(sourceUnitRefs(leftReference.recipe().path("sourceSet")))
        .containsAll(leftLiteralUnits)
        .doesNotContainAnyElementsOf(rightLiteralUnits);
    assertThat(sourceUnitRefs(rightReference.recipe().path("sourceSet")))
        .containsAll(rightLiteralUnits)
        .doesNotContainAnyElementsOf(leftLiteralUnits);
  }

  @Test
  void rejectsUnknownNativeLiteralReferencesWithoutWeakeningExistingGuards() {
    Fixture fixture = fixture();
    assertRejectsLiteralReference(
        fixture,
        literal -> {
          literal.withArray("unitRefs").removeAll().add("S-unknown");
        },
        "unknown source unit");
    assertRejectsLiteralReference(
        fixture, literal -> literal.put("bodyRef", "B-unknown"), "unavailable body");
    assertRejectsLiteralReference(
        fixture,
        literal -> literal.withArray("useRefs").removeAll().add("U-unknown"),
        "unknown use ref");
    assertRejectsLiteralReference(
        fixture,
        literal -> literal.withArray("selectionRefs").removeAll().add("K-unknown"),
        "unknown selection ref");
  }

  @Test
  void sharesComputationOnlyForIdenticalCompleteBackendScope() {
    Fixture fixture = fixture();
    assertThat(tasksOf(plan(fixture), OntologyUseKind.COMPUTATION)).hasSize(1);

    for (MaterialChange change : List.of(MaterialChange.BODY, MaterialChange.MEMBERSHIP, MaterialChange.STATE)) {
      OntologyUseMaterials changed = changedMaterials(fixture.materials, change);
      var changedManifest =
          OntologyTaskPlanner.planUses(fixture.corpus, changed, profile());
      List<UseTaskManifest.Task> computations =
          tasksOf(changedManifest, OntologyUseKind.COMPUTATION);
      assertThat(computations).as("material change %s", change).hasSize(2);
      assertThat(computations).extracting(task -> task.taskRef()).doesNotHaveDuplicates();
      assertThat(computations)
          .allSatisfy(
              task ->
                  assertThat(task.recipe().toString())
                      .doesNotContain("businessLabel", "entityAnswer", "confirmedRelationship"));
    }
  }

  @Test
  void preservesOldTechnicalCandidatesAndSeparatesGeneralLinksFromSourceSelection() {
    Fixture fixture = fixture();
    var manifest = plan(fixture);
    for (OntologyTaskManifest.PairTask pair : fixture.oldPlan.pairs()) {
      List<UseTaskManifest.Task> matches =
          tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
              .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
              .filter(task -> task.recipe().toString().contains(pair.taskRef()))
              .toList();
      assertThat(matches).hasSize(1);
      String recipe = matches.get(0).recipe().toString();
      assertThat(recipe)
          .contains(
              pair.leftEntryId(),
              pair.rightEntryId(),
              "METHOD:" + METHOD_KEY,
              "STATEMENT:" + SHARED_STATEMENT,
              Integer.toString(pair.specificFeatureFrequencies().get("METHOD:" + METHOD_KEY)),
              Integer.toString(pair.specificFeatureFrequencies().get("STATEMENT:" + SHARED_STATEMENT)))
          .doesNotContain("SOURCE_SELECTION", "confirmedRelationship", "confirmedOrder");
    }
    assertThat(tasksOf(manifest, OntologyUseKind.REFERENCE))
        .anySatisfy(task -> assertThat(task.recipe().path("kindVariant").asText()).isEqualTo("SOURCE_SELECTION"))
        .anySatisfy(task -> assertThat(task.recipe().path("kindVariant").asText()).isEqualTo("GENERAL_LINK"));
  }

  @Test
  void expandsGeneralLinkByExactPagePathWithTwoLocalClosureAndRelatedComputation() {
    Fixture fixture = actualProjectionBackendPairFixture();
    assertThat(fixture.oldPlan.pairs()).hasSize(1);
    OntologyTaskManifest.PairTask parent = fixture.oldPlan.pairs().get(0);

    UseTaskManifest manifest = plan(fixture);
    List<UseTaskManifest.Task> expanded =
        manifest.expandSelection(List.of(), List.of(parent.taskRef()));
    List<UseTaskManifest.Task> references =
        expanded.stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .toList();
    assertThat(references).hasSize(1);

    UseTaskManifest.Task reference = references.get(0);
    JsonNode recipe = reference.recipe();
    assertThat(reference.entryIds())
        .containsExactly(parent.leftEntryId(), parent.rightEntryId());
    assertThat(reference.useRefs()).hasSize(2);
    assertThat(recipe.path("pairKey").asText()).isNotBlank();
    assertThat(recipe.path("leftUseRef").asText()).isNotBlank();
    assertThat(recipe.path("rightUseRef").asText()).isNotBlank();
    assertThat(recipe.path("leftUseRef").asText())
        .isNotEqualTo(recipe.path("rightUseRef").asText());
    assertThat(reference.useRefs())
        .containsExactlyInAnyOrder(
            recipe.path("leftUseRef").asText(), recipe.path("rightUseRef").asText());
    String expectedPagePath = actualPagePathFromUseAndLocator(fixture);
    assertThat(recipe.path("pairingClue").path("pagePath").asText())
        .isEqualTo(expectedPagePath);
    assertThat(recipe.path("gaps")).isEmpty();

    List<UseTaskManifest.Task> localPrerequisites =
        reference.dependencyTaskRefs().stream()
            .map(manifest::task)
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .toList();
    assertThat(localPrerequisites).hasSize(2);
    assertThat(localPrerequisites)
        .extracting(task -> task.entryIds().get(0))
        .containsExactlyInAnyOrder(parent.leftEntryId(), parent.rightEntryId());

    List<UseTaskManifest.Task> bindings =
        expanded.stream()
            .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(
                task ->
                    reference.taskRef()
                        .equals(task.recipe().path("referenceTaskRef").asText()))
            .toList();
    assertThat(bindings).hasSize(1);
    assertThat(bindings.get(0).recipe().path("computationTaskRefs")).isNotEmpty();
    assertThat(bindings.get(0).dependencyTaskRefs()).contains(reference.taskRef());

    assertEveryTaskClosesToPreparedSources(manifest, fixture.materials);
    for (JsonNode unit : recipe.path("sourceSet").path("sourceUnits")) {
      assertThat(sourceEntryForUnit(fixture.materials.sourceMap(), unit.path("unitRef").asText()))
          .isIn(parent.leftEntryId(), parent.rightEntryId());
    }
  }

  @Test
  void retainsOneNamedUnresolvedUsePairForMixedPageAndBackendScope() {
    Fixture fixture = actualProjectionMixedBackendPageFixture();
    assertThat(fixture.oldPlan.pairs()).hasSize(1);
    OntologyTaskManifest.PairTask parent = fixture.oldPlan.pairs().get(0);

    UseTaskManifest manifest = plan(fixture);
    List<UseTaskManifest.Task> expanded =
        manifest.expandSelection(List.of(), List.of(parent.taskRef()));
    List<UseTaskManifest.Task> references =
        expanded.stream()
            .filter(task -> task.kind() == OntologyUseKind.REFERENCE)
            .filter(task -> "GENERAL_LINK".equals(task.recipe().path("kindVariant").asText()))
            .toList();
    assertThat(references).hasSize(1);
    UseTaskManifest.Task unresolved = references.get(0);
    assertThat(unresolved.recipe().path("gaps").toString())
        .contains("UNRESOLVED_USE_PAIR");
    assertThat(unresolved.recipe().path("gaps").findValuesAsText("code"))
        .contains("UNRESOLVED_USE_PAIR");
    assertThat(unresolved.entryIds())
        .containsExactly(parent.leftEntryId(), parent.rightEntryId());
    assertThat(unresolved.recipe().path("sourceSet").path("sourceUnits")).isNotEmpty();
    assertThat(expanded)
        .noneMatch(
            task ->
                task.kind() == OntologyUseKind.BUSINESS_BINDING
                    && unresolved.taskRef()
                        .equals(task.recipe().path("referenceTaskRef").asText()));

    assertThatThrownBy(
            () ->
                OntologyTaskPlanner.planUses(
                    fixture.corpus,
                    malformedMaterials(
                        fixture,
                        input ->
                            ((ObjectNode) input.path("necessaryLinks").get(0))
                                .put("fromUnitRef", "foreign-endpoint"),
                        ignored -> {}),
                    profile()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                OntologyTaskPlanner.planUses(
                    fixture.corpus,
                    malformedMaterials(
                        fixture,
                        ignored -> {},
                        sourceMap ->
                            ((ObjectNode) sourceMap.path("aliases").path("sourceUnits").get(0))
                                .put("entryId", "foreign-entry")),
                    profile()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                OntologyTaskPlanner.planUses(
                    fixture.corpus,
                    malformedMaterials(
                        fixture,
                        input -> {
                          for (JsonNode use : input.path("useInventory")) {
                            if (!"PAGE_OPERATION".equals(use.path("role").asText())) continue;
                            ((ObjectNode) use).put("pagePath", PAGE_PATH + ".wrong");
                            return;
                          }
                          throw new AssertionError("actual projection fixture has no page operation");
                        },
                        ignored -> {}),
                    profile()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void expandsOnlySelectedOldRefsAndRejectsUnknownOrDuplicateRefs() {
    Fixture fixture = fixture();
    var manifest = plan(fixture);
    OntologyTaskManifest.SingletonTask selectedSingle = fixture.oldPlan.singletons().get(0);
    OntologyTaskManifest.PairTask selectedPair = fixture.oldPlan.pairs().get(0);
    String selectedEntry = selectedSingle.entryId();

    List<UseTaskManifest.Task> expanded =
        manifest.expandSelection(List.of(selectedSingle.taskRef()), List.of(selectedPair.taskRef()));
    assertThat(expanded).isNotEmpty();
    assertThat(expanded).extracting(task -> task.taskRef()).doesNotHaveDuplicates();
    assertThat(expanded)
        .allSatisfy(
            task ->
                assertThat(task.entryIds())
                    .anyMatch(entry -> entry.equals(selectedEntry) || entry.equals(selectedPair.leftEntryId()) || entry.equals(selectedPair.rightEntryId())));
    assertThat(expanded).extracting(task -> task.kind()).doesNotContainNull();
    if (fixture.oldPlan.pairs().size() > 1) {
      String unselectedPair = fixture.oldPlan.pairs().get(1).taskRef();
      assertThat(expanded)
          .noneMatch(task -> task.recipe().toString().contains(unselectedPair));
    }

    assertThatThrownBy(() -> manifest.expandSelection(List.of("unknown-single"), List.of()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                manifest.expandSelection(
                    List.of(selectedSingle.taskRef(), selectedSingle.taskRef()), List.of()))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                manifest.expandSelection(
                    List.of(), List.of(selectedPair.taskRef(), selectedPair.taskRef())))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void keepsGraphCanonicalAcrossEntryOrderAndRejectsMalformedReopens() {
    Fixture fixture = fixture();
    var original = plan(fixture);
    var reorderedCorpus = corpusInReverseOrder();
    var reorderedMaterials = materials(reorderedCorpus);
    var reordered =
        OntologyTaskPlanner.planUses(reorderedCorpus, reorderedMaterials, profile());

    assertThat(reordered.tasks()).extracting(task -> task.taskRef()).containsExactlyElementsOf(original.tasks().stream().map(task -> task.taskRef()).toList());
    assertThat(reordered.canonicalJson()).isEqualTo(original.canonicalJson());

    OntologyUseMaterials changedMaterials =
        changedMaterials(fixture.materials, MaterialChange.BODY);
    var changed =
        OntologyTaskPlanner.planUses(fixture.corpus, changedMaterials, profile());
    assertThat(changed.fingerprint()).isNotEqualTo(original.fingerprint());
    assertThat(original.toJson().toString())
        .doesNotContain("/Users/", "hostPath", "runtimeId", "customerPath");

    assertThat(UseTaskManifest.reopen(original.canonicalJson()).canonicalJson())
        .isEqualTo(original.canonicalJson());
    assertThatThrownBy(
            () ->
                UseTaskManifest.reopen(
                    ImmutableBytes.copyOf(mutate(original.toJson(), root -> root.put("schemaVersion", "ontology-use-task-manifest-v0")))))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                UseTaskManifest.reopen(
                    ImmutableBytes.copyOf(mutate(original.toJson(), root -> root.put("integritySha256", "0")))))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                UseTaskManifest.reopen(
                    ImmutableBytes.copyOf(
                        mutate(
                            original.toJson(),
                            root -> ((ArrayNode) root.path("tasks")).add(root.path("tasks").get(0))))))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void defensivelyCopiesGraphViewsPreservesOldPlannerAndRejectsScopeMismatch() {
    Fixture fixture = fixture();
    var manifest = plan(fixture);
    ObjectNode before = manifest.toJson();
    String fingerprint = manifest.fingerprint();

    ObjectNode taskRecipe = manifest.tasks().get(0).recipe();
    taskRecipe.removeAll();
    ObjectNode manifestCopy = manifest.toJson();
    manifestCopy.removeAll();
    assertThat(manifest.toJson()).isEqualTo(before);
    assertThat(manifest.fingerprint()).isEqualTo(fingerprint);
    assertThatThrownBy(() -> manifest.tasks().clear()).isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> manifest.tasks().get(0).entryIds().clear())
        .isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> manifest.tasks().get(0).dependencyTaskRefs().clear())
        .isInstanceOf(UnsupportedOperationException.class);

    ObjectNode oldPlanBefore = fixture.oldPlan.toJson();
    OntologyTaskPlanner.plan(fixture.corpus, profile());
    assertThat(fixture.oldPlan.toJson()).isEqualTo(oldPlanBefore);

    OntologyUseMaterials wrongScope =
        new OntologyUseMaterials(
            "different-frozen-source",
            fixture.materials.input(),
            fixture.materials.organizationReceipt(),
            fixture.materials.sourceMap());
    assertThatThrownBy(
            () -> OntologyTaskPlanner.planUses(fixture.corpus, wrongScope, profile()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void isolatesOneCurrentLocalFromSiblingPageThroughSharedBackendClosure() {
    Fixture fixture = scopedSharedBackendFixture();
    UseTaskManifest manifest = plan(fixture);
    List<String> currentUses = pageRootUseRefs(fixture.materials, "entry-current");

    assertThat(currentUses).hasSize(2).doesNotHaveDuplicates();
    List<UseTaskManifest.Task> locals = tasksOf(manifest, OntologyUseKind.LOCAL);
    assertThat(locals).hasSize(2);
    assertThat(locals).extracting(task -> task.taskRef()).doesNotHaveDuplicates();
    assertThat(locals)
        .extracting(task -> task.recipe().path("currentUseRef").asText())
        .containsExactlyInAnyOrderElementsOf(currentUses);

    String selectedUse = currentUses.get(0);
    UseTaskManifest.Task selected =
        locals.stream()
            .filter(task -> selectedUse.equals(task.recipe().path("currentUseRef").asText()))
            .findFirst()
            .orElseThrow();
    JsonNode selectedSourceSet = selected.recipe().path("sourceSet");

    Set<String> expectedSourceUnits = new LinkedHashSet<>();
    expectedSourceUnits.add(sourceUnitRef(fixture.materials, "entry-current", "scope-page-one"));
    expectedSourceUnits.add(sourceUnitRef(fixture.materials, "entry-current", "scope-picker-one"));
    expectedSourceUnits.addAll(backendUnitRefs(fixture.materials, "entry-current"));

    assertThat(sourceUnitRefs(selectedSourceSet)).containsExactlyInAnyOrderElementsOf(expectedSourceUnits);
    assertThat(sourceUnitRefs(selectedSourceSet))
        .doesNotContain(sourceUnitRef(fixture.materials, "entry-current", "scope-page-two"));
    assertThat(sourceUnitRefs(selectedSourceSet))
        .doesNotContain(sourceUnitRef(fixture.materials, "entry-current", "scope-picker-two"));

    Set<String> expectedBodies = bodyRefsForUnits(fixture.materials.input(), expectedSourceUnits);
    assertThat(textFieldValues(selectedSourceSet.path("bodies"), "bodyRef"))
        .containsExactlyInAnyOrderElementsOf(expectedBodies);
    assertThat(bodyTexts(selectedSourceSet))
        .contains(PAGE_ONE_BODY, JAVA_BODY, SCOPE_PICKER_BODY)
        .doesNotContain(PAGE_TWO_BODY, SCOPE_PICKER_TWO_BODY);

    UseTaskManifest.Task computation =
        tasksOf(manifest, OntologyUseKind.COMPUTATION).stream()
            .filter(task -> task.entryIds().contains("entry-current"))
            .findFirst()
            .orElseThrow();
    assertThat(computation.recipe().path("sourceSet").path("bodies"))
        .anySatisfy(body -> assertThat(body.path("text").asText()).isEqualTo(JAVA_BODY));
  }

  @Test
  void closesRealProducerDirectCallInReverseWithoutTreatingBoundaryFixtureAsNativeBackendLink() {
    Fixture fixture = producerShapedDirectCallFixture();
    JsonNode directLink = firstLinkOfKind(fixture.materials.input(), "DIRECT_CALL");
    assertThat(directLink).isNotNull();
    assertThat(fixture.materials.input().path("necessaryLinks").toString())
        .doesNotContain("HTTP_BACKEND_METHOD");

    List<String> roots = pageRootUseRefs(fixture.materials, "entry-current");
    assertThat(roots).hasSize(2);
    UseTaskManifest.Task local =
        tasksOf(plan(fixture), OntologyUseKind.LOCAL).stream()
            .filter(task -> task.recipe().path("currentUseRef").asText().equals(roots.get(0)))
            .findFirst()
            .orElseThrow();
    Set<String> sourceUnits = sourceUnitRefs(local.recipe().path("sourceSet"));
    assertThat(sourceUnits)
        .contains(
            sourceUnitRef(fixture.materials, "entry-current", "scope-page-one"),
            sourceUnitRef(fixture.materials, "entry-current", "scope-picker-one"));
  }

  @Test
  void comparesAllCommonNeutralFieldsOnceAndKeepsPerFieldCandidateReasons() {
    Fixture fixture = fixtureWithSelectionBindings(List.of("mode", "category"), List.of("'alpha'", "'delta'"));
    UseTaskManifest.Task reference =
        sourceReference(plan(fixture), selectionRef(fixture.materials, "selection-current-one:direct-call"));
    JsonNode candidates = reference.recipe().path("candidates");

    assertThat(candidates).hasSize(1);
    assertThat(candidates.get(0).path("candidateUseRef").asText())
        .isEqualTo(pageRootUseRefs(fixture.materials, "entry-current").get(0));
    assertThat(candidates.get(0).path("fieldReasons").isObject()).isTrue();
    assertThat(textFieldNames(candidates.get(0).path("fieldReasons")))
        .containsExactlyInAnyOrder("mode", "category");
    assertThat(reference.recipe().path("sourceParameters")).hasSize(2);
  }

  @Test
  void doesNotPromoteSameOwnerDifferentTargetsFromSuffixMatch() {
    Fixture fixture = sameOwnerDifferentTargetFixture();
    UseTaskManifest.Task reference =
        sourceReference(plan(fixture), selectionRef(fixture.materials, "selection-current-one:direct-call"));
    assertThat(reference.recipe().path("candidates")).isEmpty();
    assertThat(reference.recipe().path("gaps").toString()).contains("MULTI_TARGET_LITERAL");
  }

  @Test
  void acceptsOnlyUnescapedRawSourceLiteralsAndRejectsConcatenatedOrEscapedExpressions() {
    assertSupportedSourceExpression("'plain'");
    assertSupportedSourceExpression("true");
    assertUnsupportedSourceExpression("'a' + 'b'");
    assertUnsupportedSourceExpression("'a\\n'");
    assertUnsupportedSourceExpression("\"line\nbreak\"");
  }

  @Test
  void changesComputationIdentityWhenActualLinkSemanticContextChanges() {
    Fixture fixture = fixture();
    UseTaskManifest original = plan(fixture);
    OntologyUseMaterials changedMaterials = changedMaterials(fixture.materials, MaterialChange.LINK_SEMANTICS);
    UseTaskManifest changed =
        OntologyTaskPlanner.planUses(fixture.corpus, changedMaterials, profile());
    assertThat(changed.fingerprint()).isNotEqualTo(original.fingerprint());
    List<UseTaskManifest.Task> originalComputations = tasksOf(original, OntologyUseKind.COMPUTATION);
    List<UseTaskManifest.Task> changedComputations = tasksOf(changed, OntologyUseKind.COMPUTATION);
    assertThat(originalComputations).hasSize(1);
    assertThat(changedComputations).hasSize(2);
    assertThat(changedComputations).extracting(task -> task.taskRef()).doesNotHaveDuplicates();
    String originalFingerprint =
        originalComputations.get(0).recipe().path("groupFingerprint").asText();
    assertThat(changedComputations)
        .extracting(task -> task.recipe().path("groupFingerprint").asText())
        .doesNotHaveDuplicates()
        .contains(originalFingerprint)
        .anySatisfy(fingerprint -> assertThat(fingerprint).isNotEqualTo(originalFingerprint));
  }

  @Test
  void rejectsSelectedOldSingletonWithNoNewRootInsteadOfReturningEmptyExpansion() {
    ObjectNode emptyEntry = JSON.createObjectNode().put("entryId", "entry-empty").put("sourceKey", SOURCE_KEY);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(SOURCE_KEY, Map.of("entry-empty", emptyEntry));
    OntologyUseMaterials materials = new OntologyReadingProjector().prepareUses(corpus);
    Fixture fixture = new Fixture(corpus, materials, OntologyTaskPlanner.plan(corpus, profile()));
    assertThat(fixture.oldPlan.singletons()).hasSize(1);
    assertThat(rootUseRefs(materials)).isEmpty();

    UseTaskManifest manifest = plan(fixture);
    assertThatThrownBy(
            () -> manifest.expandSelection(List.of(fixture.oldPlan.singletons().get(0).taskRef()), List.of()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void keepsEachBusinessBindingCandidateClosureSeparateFromSiblingCandidates() {
    Fixture fixture = fixture();
    UseTaskManifest manifest = plan(fixture);
    List<UseTaskManifest.Task> bindings = tasksOf(manifest, OntologyUseKind.BUSINESS_BINDING).stream()
        .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
        .toList();
    assertThat(bindings.size() >= 2).isTrue();
    Set<String> currentUses = new LinkedHashSet<>(pageRootUseRefs(fixture.materials, "entry-current"));
    for (UseTaskManifest.Task binding : bindings) {
      String candidateUse = binding.recipe().path("candidateUseRef").asText();
      assertThat(candidateUse).isIn(currentUses);
      assertThat(binding.recipe().path("computationTaskRefs")).hasSize(1);
      Set<String> selectedCandidateUnits = unitsForUse(fixture.materials.input(), candidateUse);
      UseTaskManifest.Task reference =
          manifest.task(binding.recipe().path("referenceTaskRef").asText());
      String ownerUse = reference.recipe().path("currentOwnerUseRefs").path(0).asText();
      Set<String> ownerUnits = unitsForUse(fixture.materials.input(), ownerUse);
      Set<String> sharedBackend = backendUnitRefs(fixture.materials, "entry-current");
      Set<String> siblingUnits = new LinkedHashSet<>();
      for (String sibling : currentUses) {
        if (!sibling.equals(candidateUse)) {
          siblingUnits.addAll(unitsForUse(fixture.materials.input(), sibling));
        }
      }
      Set<String> exclusiveSiblingUnits = new LinkedHashSet<>(siblingUnits);
      exclusiveSiblingUnits.removeAll(ownerUnits);
      exclusiveSiblingUnits.removeAll(selectedCandidateUnits);
      exclusiveSiblingUnits.removeAll(sharedBackend);
      assertThat(sourceUnitRefs(binding.recipe().path("sourceSet")))
          .containsAll(ownerUnits)
          .containsAll(selectedCandidateUnits)
          .doesNotContainAnyElementsOf(exclusiveSiblingUnits)
          .containsAll(sharedBackend);

      UseTaskManifest.Task computation =
          manifest.task(binding.recipe().path("computationTaskRefs").get(0).asText());
      assertThat(computation.kind()).isEqualTo(OntologyUseKind.COMPUTATION);
      Set<String> computationUnits = sourceUnitRefs(computation.recipe().path("sourceSet"));
      assertThat(computationUnits)
          .containsAll(backendUnitRefs(fixture.materials, "entry-current"));
      assertThat(computationUnits)
          .allSatisfy(
              unitRef ->
                  assertThat(row(fixture.materials.input().path("sourceUnits"), "unitRef", unitRef)
                          .path("role")
                          .asText())
                      .isIn("BACKEND_IMPLEMENTATION", "PERSISTENCE"));
    }
  }

  static UseTaskManifest planForTests(Fixture fixture) {
    return OntologyTaskPlanner.planUses(fixture.corpus, fixture.materials, profile());
  }

  private static UseTaskManifest plan(Fixture fixture) {
    return planForTests(fixture);
  }

  static OntologyProfile profile() {
    return new OntologyProfile(
        Set.of(), false, Set.of(), 1, 20, 1, 20, 1_000_000, 1_000_000, Set.of());
  }

  static Fixture fixture() {
    OntologyEvidenceCorpus corpus = baseCorpus();
    return new Fixture(corpus, materials(corpus), OntologyTaskPlanner.plan(corpus, profile()));
  }

  private static Fixture actualProjectionBackendPairFixture() {
    String page = OntologyUseMaterialPreparationTest.actualProjectionPageText();
    OntologySourceSupport support =
        OntologyUseMaterialPreparationTest.actualProjectionSourceSupport(page);
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    ObjectNode left =
        OntologyUseMaterialPreparationTest.actualProjectionEntry(
            "general-page-left", page, sha256(page));
    ObjectNode right =
        OntologyUseMaterialPreparationTest.actualProjectionEntry(
            "general-page-right", page, sha256(page));
    left.put("sourceKey", sourceKey);
    right.put("sourceKey", sourceKey);
    addBackendMaterial(left, "general-page-left");
    addBackendMaterial(right, "general-page-right");
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(left.path("entryId").asText(), left);
    entries.put(right.path("entryId").asText(), right);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(sourceKey, entries).withSourceSupport(support);
    OntologyUseMaterials materials =
        OntologyUseMaterialPreparationTest.actualProjectionProjector().prepareUses(corpus);
    return new Fixture(corpus, materials, OntologyTaskPlanner.plan(corpus, profile()));
  }

  private static Fixture actualProjectionMixedBackendPageFixture() {
    String page = OntologyUseMaterialPreparationTest.actualProjectionPageText();
    OntologySourceSupport support =
        OntologyUseMaterialPreparationTest.actualProjectionSourceSupport(page);
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    ObjectNode pageEntry =
        OntologyUseMaterialPreparationTest.actualProjectionEntry(
            "mixed-page-entry", page, sha256(page));
    pageEntry.put("sourceKey", sourceKey);
    addBackendMaterial(pageEntry, "mixed-page-entry");
    ObjectNode backendEntry = backendEntry("mixed-backend-entry", JAVA_BODY, XML_BODY);
    backendEntry.put("sourceKey", sourceKey);
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(pageEntry.path("entryId").asText(), pageEntry);
    entries.put(backendEntry.path("entryId").asText(), backendEntry);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(sourceKey, entries).withSourceSupport(support);
    OntologyUseMaterials materials =
        OntologyUseMaterialPreparationTest.actualProjectionProjector().prepareUses(corpus);
    return new Fixture(corpus, materials, OntologyTaskPlanner.plan(corpus, profile()));
  }

  private static String actualPagePathFromUseAndLocator(Fixture fixture) {
    Set<String> locatorPaths = new LinkedHashSet<>();
    for (JsonNode locator : fixture.materials.sourceMap().path("sourceLocators")) {
      if (locator.path("path").isTextual()) locatorPaths.add(locator.path("path").asText());
    }
    for (JsonNode use : fixture.materials.input().path("useInventory")) {
      String pagePath = use.path("pagePath").asText();
      if ("PAGE_OPERATION".equals(use.path("role").asText())
          && !pagePath.isBlank()
          && locatorPaths.contains(pagePath)) {
        return pagePath;
      }
    }
    throw new AssertionError("actual PAGE_OPERATION has no matching frozen source locator");
  }

  private static OntologyUseMaterials malformedMaterials(
      Fixture fixture,
      Consumer<ObjectNode> inputMutation,
      Consumer<ObjectNode> sourceMapMutation) {
    ObjectNode input = fixture.materials.input();
    ObjectNode sourceMap = fixture.materials.sourceMap();
    inputMutation.accept(input);
    sourceMapMutation.accept(sourceMap);
    return new OntologyUseMaterials(
        fixture.materials.sourceKey(),
        input,
        fixture.materials.organizationReceipt(),
        sourceMap);
  }

  private static void addBackendMaterial(ObjectNode entry, String entryId) {
    ObjectNode backend = backendEntry(entryId, JAVA_BODY, XML_BODY);
    entry.set("java", backend.path("java").deepCopy());
    entry.set("persistence", backend.path("persistence").deepCopy());
  }

  private static Fixture nativeSharedLiteralTwoEntryFixture() {
    String page = OntologyUseMaterialPreparationTest.actualProjectionPageText();
    OntologySourceSupport support =
        OntologyUseMaterialPreparationTest.actualProjectionSourceSupport(page);
    String sourceKey = OntologyEvidenceCorpus.sourceKeyFor(support.basis());
    ObjectNode left =
        OntologyUseMaterialPreparationTest.actualProjectionEntry(
            "native-entry-left", page, sha256(page));
    ObjectNode right =
        OntologyUseMaterialPreparationTest.actualProjectionEntry(
            "native-entry-right", page, sha256(page));
    left.put("sourceKey", sourceKey);
    right.put("sourceKey", sourceKey);
    rewriteSelectionArgument(left, "kind", "'alpha'");
    rewriteSelectionArgument(right, "kind", "'beta'");
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put(left.path("entryId").asText(), left);
    entries.put(right.path("entryId").asText(), right);
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(sourceKey, entries).withSourceSupport(support);
    OntologyUseMaterials materials =
        OntologyUseMaterialPreparationTest.actualProjectionProjector().prepareUses(corpus);
    return new Fixture(corpus, materials, OntologyTaskPlanner.plan(corpus, profile()));
  }

  private static void rewriteSelectionArgument(
      ObjectNode entry, String parameterName, String expression) {
    rewriteSelectionArgument(entry.path("frontend").path("pageContexts"), parameterName, expression);
    for (JsonNode candidate : entry.path("frontend").path("candidateRequestUses")) {
      rewriteSelectionArgument(candidate.path("pageContexts"), parameterName, expression);
    }
  }

  private static void rewriteSelectionArgument(
      JsonNode contexts, String parameterName, String expression) {
    for (JsonNode context : contexts) {
      for (JsonNode observation : context.path("observations")) {
        if (!(observation instanceof ObjectNode object)
            || !"DIRECT_CALL".equals(object.path("kind").asText())) continue;
        ((ArrayNode) object.path("formalParameters")).removeAll().add(parameterName);
        ((ArrayNode) object.path("actualArguments")).removeAll().add(expression);
        JsonNode bindings = object.path("argumentBindings");
        if (bindings.isArray() && !bindings.isEmpty()) {
          ObjectNode binding = (ObjectNode) bindings.get(0);
          binding.put("parameterName", parameterName).put("expression", expression);
        }
      }
    }
  }

  private static Set<String> sourceSelectionRefsForEntry(
      ObjectNode input, ObjectNode sourceMap, String entryId) {
    Set<String> selectionUseRefs = new LinkedHashSet<>();
    for (JsonNode alias : sourceMap.path("aliases").path("uses")) {
      if (entryId.equals(alias.path("entryId").asText())
          && "SOURCE_SELECTION".equals(alias.path("role").asText())) {
        selectionUseRefs.add(alias.path("alias").asText());
      }
    }
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode use : input.path("useInventory")) {
      if (selectionUseRefs.contains(use.path("useKey").asText())
          && use.path("selectionRef").isTextual()) {
        result.add(use.path("selectionRef").asText());
      }
    }
    return result;
  }

  private static UseTaskManifest.Task taskForEntry(
      List<UseTaskManifest.Task> tasks, String entryId) {
    return tasks.stream()
        .filter(task -> task.entryIds().contains(entryId))
        .findFirst()
        .orElseThrow(() -> new AssertionError("missing task for entry: " + entryId));
  }

  private static void assertRejectsLiteralReference(
      Fixture fixture, Consumer<ObjectNode> mutation, String message) {
    ObjectNode input = fixture.materials.input();
    ObjectNode sourceMap = fixture.materials.sourceMap();
    mutation.accept((ObjectNode) sourceMap.path("literalNavigation").get(0));
    OntologyUseMaterials malformed =
        new OntologyUseMaterials(
            fixture.corpus.sourceKey(), input, fixture.materials.organizationReceipt(), sourceMap);
    assertThatThrownBy(() -> OntologyTaskPlanner.planUses(fixture.corpus, malformed, profile()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(message);
  }

  static Fixture scopedSharedBackendFixture() {
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(SOURCE_KEY, Map.of("entry-current", scopedSharedBackendEntry()));
    OntologyUseMaterials prepared = new OntologyReadingProjector().prepareUses(corpus);
    ObjectNode input = prepared.input();
    String backend = sourceUnitRef(prepared, "entry-current", METHOD_KEY);
    addBackendLink(
        input,
        "scope-page-one",
        sourceUnitRef(prepared, "entry-current", "scope-page-one"),
        backend);
    addBackendLink(
        input,
        "scope-page-two",
        sourceUnitRef(prepared, "entry-current", "scope-page-two"),
        backend);
    OntologyUseMaterials materials =
        new OntologyUseMaterials(
            corpus.sourceKey(), input, prepared.organizationReceipt(), prepared.sourceMap());
    return new Fixture(corpus, materials, OntologyTaskPlanner.plan(corpus, profile()));
  }

  private static Fixture producerShapedDirectCallFixture() {
    OntologyEvidenceCorpus corpus =
        new OntologyEvidenceCorpus(SOURCE_KEY, Map.of("entry-current", scopedSharedBackendEntry()));
    OntologyUseMaterials prepared = new OntologyReadingProjector().prepareUses(corpus);
    ObjectNode input = prepared.input();
    String root = pageRootUseRefs(prepared, "entry-current").get(0);
    String page = sourceUnitRef(prepared, "entry-current", "scope-page-one");
    String picker = sourceUnitRef(prepared, "entry-current", "scope-picker-one");
    if (firstLinkOfKind(input, "DIRECT_CALL") == null) {
      // Explicit graph-boundary fixture: this link is not asserted as a native P02 producer result.
      input
          .withArray("necessaryLinks")
          .addObject()
          .put("linkRef", "fixture-direct-call-reverse-fanout")
          .put("kind", "DIRECT_CALL")
          .put("fromUnitRef", page)
          .put("toUnitRef", picker)
          .putArray("actualArguments")
          .add("'alpha'");
    }
    ArrayNode pickerUseRefs = (ArrayNode) row(input.path("sourceUnits"), "unitRef", picker).path("useRefs");
    removeText(pickerUseRefs, root);
    OntologyUseMaterials materials =
        new OntologyUseMaterials(corpus.sourceKey(), input, prepared.organizationReceipt(), prepared.sourceMap());
    return new Fixture(corpus, materials, OntologyTaskPlanner.plan(corpus, profile()));
  }

  private static Fixture fixtureWithSelectionBindings(List<String> parameters, List<String> expressions) {
    OntologyEvidenceCorpus corpus = baseCorpus();
    OntologyUseMaterials original = materials(corpus);
    ObjectNode input = original.input();
    String selection = selectionRef(original, "selection-current-one:direct-call");
    ObjectNode selectionRow = (ObjectNode) row(input.path("selectionInventory"), "selectionKey", selection);
    ArrayNode formalParameters = selectionRow.withArray("formalParameters");
    formalParameters.removeAll();
    parameters.forEach(formalParameters::add);
    ArrayNode bindings = selectionRow.withArray("argumentBindings");
    bindings.removeAll();
    for (int index = 0; index < parameters.size(); index++) {
      bindings
          .addObject()
          .put("disposition", "PASSED")
          .put("expression", expressions.get(index))
          .put("parameterIndex", index)
          .put("parameterName", parameters.get(index));
    }
    OntologyUseMaterials changed =
        new OntologyUseMaterials(corpus.sourceKey(), input, original.organizationReceipt(), original.sourceMap());
    return new Fixture(corpus, changed, OntologyTaskPlanner.plan(corpus, profile()));
  }

  private static Fixture sameOwnerDifferentTargetFixture() {
    OntologyEvidenceCorpus corpus = baseCorpus(true);
    return new Fixture(corpus, materials(corpus, true), OntologyTaskPlanner.plan(corpus, profile()));
  }

  private static OntologyEvidenceCorpus corpusInReverseOrder() {
    Map<String, JsonNode> reversed = new LinkedHashMap<>();
    List<Map.Entry<String, JsonNode>> entries = new ArrayList<>(baseCorpus().entries().entrySet());
    for (int index = entries.size() - 1; index >= 0; index--) {
      Map.Entry<String, JsonNode> entry = entries.get(index);
      reversed.put(entry.getKey(), entry.getValue());
    }
    return new OntologyEvidenceCorpus(SOURCE_KEY, reversed);
  }

  private static OntologyEvidenceCorpus baseCorpus() {
    return baseCorpus(false);
  }

  private static OntologyEvidenceCorpus baseCorpus(boolean sameOwnerDifferentTarget) {
    Map<String, JsonNode> entries = new LinkedHashMap<>();
    entries.put("entry-current", currentEntry(sameOwnerDifferentTarget));
    entries.put("entry-peer", backendEntry("entry-peer", JAVA_BODY, XML_BODY));
    entries.put("entry-third", backendEntry("entry-third", JAVA_BODY, XML_BODY));
    return new OntologyEvidenceCorpus(SOURCE_KEY, entries);
  }

  private static ObjectNode scopedSharedBackendEntry() {
    ObjectNode entry = backendEntry("entry-current", JAVA_BODY, XML_BODY);
    ObjectNode frontend = entry.putObject("frontend");
    frontend.putArray("requestUses");
    frontend.putArray("pageContexts");
    ArrayNode units = frontend.putArray("units");
    addFullPageUnit(units, "scope-page-one", PAGE_ONE_PATH, PAGE_ONE_BODY);
    addUnit(
        units,
        "scope-picker-one",
        PAGE_ONE_BODY,
        SCOPE_PICKER_BODY,
        PAGE_ONE_PATH,
        sha256(PAGE_ONE_BODY));
    addFullPageUnit(units, "scope-page-two", PAGE_TWO_PATH, PAGE_TWO_BODY);
    addUnit(
        units,
        "scope-picker-two",
        PAGE_TWO_BODY,
        SCOPE_PICKER_TWO_BODY,
        PAGE_TWO_PATH,
        sha256(PAGE_TWO_BODY));
    ArrayNode candidates = frontend.putArray("candidateRequestUses");
    addScopedCandidate(
        candidates,
        "entry-current",
        "scope-one",
        "scope-page-one",
        PAGE_ONE_PATH,
        PAGE_ONE_BODY,
        SCOPE_PICKER_BODY,
        "alpha");
    addScopedCandidate(
        candidates,
        "entry-current",
        "scope-two",
        "scope-page-two",
        PAGE_TWO_PATH,
        PAGE_TWO_BODY,
        SCOPE_PICKER_TWO_BODY,
        "beta");
    return entry;
  }

  private static void addFullPageUnit(
      ArrayNode units, String id, String path, String text) {
    addUnit(units, id, text, text, path, sha256(text));
  }

  private static void addUnit(
      ArrayNode units,
      String id,
      String fullText,
      String text,
      String path,
      String sha) {
    ObjectNode unit = units.addObject();
    int start = fullText.indexOf(text);
    unit.put("sourceUnitId", id)
        .put("sourceUnitKind", "FUNCTION")
        .put("path", path)
        .put("sourceSha256", sha)
        .put("text", text)
        .set("sourceUnitRange", range(start, text.length()));
  }

  private static void addScopedCandidate(
      ArrayNode candidates,
      String entryId,
      String suffix,
      String pageUnitId,
      String pagePath,
      String page,
      String picker,
      String argument) {
    String requestId = "scope-request-" + suffix;
    int pickerStart = page.indexOf(picker);
    String pageRef = physicalRef(0, page.length());
    String pickerRef = physicalRef(pickerStart, picker.length());
    ObjectNode context = JSON.createObjectNode();
    context
        .put("contextId", "scope-selection-" + suffix)
        .put("instanceKey", "neutral-scope-" + suffix)
        .put("pagePath", pagePath)
        .put("sourceSha256", sha256(page));
    context.putArray("requestIds").add(requestId);
    context
        .putArray("sourceUnits")
        .addObject()
        .put("sourcePath", pagePath)
        .put("sourceSha256", sha256(page))
        .put("sourceUnitKind", "FUNCTION")
        .put("unitRef", pageRef)
        .set("sourceUnitRange", range(0, page.length()));
    context
        .withArray("sourceUnits")
        .addObject()
        .put("sourcePath", pagePath)
        .put("sourceSha256", sha256(page))
        .put("sourceUnitKind", "FUNCTION")
        .put("unitRef", pickerRef)
        .set("sourceUnitRange", range(pickerStart, picker.length()));
    ObjectNode observation = context.putArray("observations").addObject();
    String call = "sourcePicker('" + argument + "')";
    int callStart = page.indexOf(call);
    observation
        .put("kind", "DIRECT_CALL")
        .put("observationId", "scope-selection-" + suffix + ":direct-call")
        .put("callKey", "scope-selection-" + suffix + ":source-picker")
        .put("fromUnitRef", pageRef)
        .put("toUnitRef", pickerRef)
        .set("callRange", range(callStart, call.length()));
    observation.putArray("formalParameters").add("mode");
    observation.putArray("actualArguments").add("'" + argument + "'");
    observation
        .putArray("argumentBindings")
        .addObject()
        .put("disposition", "PASSED")
        .put("expression", "'" + argument + "'")
        .put("parameterIndex", 0)
        .put("parameterName", "mode");

    ObjectNode candidate = candidates.addObject();
    candidate.putArray("candidateEntryIds").add(entryId);
    candidate.put("reason", "neutral saved current branch").put("resolution", "UNRESOLVED_REQUEST");
    candidate.putArray("sourceUnitIds").add(pageUnitId);
    candidate.putArray("pageContexts").add(context);
    ObjectNode request = request(requestId, suffix, page, 0, page.length());
    request.put("pagePath", pagePath).put("instanceKey", "neutral-scope-" + suffix);
    candidate.set("request", request);
  }

  private static void addBackendLink(
      ObjectNode input, String suffix, String fromUnitRef, String toUnitRef) {
    input
        .withArray("necessaryLinks")
        .addObject()
        .put("linkRef", "scope-backend-link-" + suffix)
        .put("kind", "HTTP_BACKEND_METHOD")
        .put("fromUnitRef", fromUnitRef)
        .put("toUnitRef", toUnitRef);
  }

  static OntologyUseMaterials materials(OntologyEvidenceCorpus corpus) {
    return materials(corpus, false);
  }

  private static OntologyUseMaterials materials(
      OntologyEvidenceCorpus corpus, boolean sameOwnerDifferentTarget) {
    OntologyUseMaterials prepared = new OntologyReadingProjector().prepareUses(corpus);
    ObjectNode input = prepared.input();
    ObjectNode sourceMap = prepared.sourceMap();
    addCurrentLiteralFacts(input, sourceMap, sameOwnerDifferentTarget);
    addExistingPersistenceLinkSemantics(input);
    return new OntologyUseMaterials(
        corpus.sourceKey(), input, prepared.organizationReceipt(), sourceMap);
  }

  private static Set<String> backendUnitRefs(
      OntologyUseMaterials materials, String entryId) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode unit : materials.input().path("sourceUnits")) {
      if ("BACKEND_IMPLEMENTATION".equals(unit.path("role").asText())
          || "PERSISTENCE".equals(unit.path("role").asText())) {
        String ref = unit.path("unitRef").asText();
        if (entryId.equals(sourceEntryForUnit(materials.sourceMap(), ref))) result.add(ref);
      }
    }
    return result;
  }

  private static String sourceEntryForUnit(ObjectNode sourceMap, String unitRef) {
    for (JsonNode alias : sourceMap.path("aliases").path("sourceUnits")) {
      if (unitRef.equals(alias.path("alias").asText())) return alias.path("entryId").asText();
    }
    throw new AssertionError("missing source-map entry for unit: " + unitRef);
  }

  private static Set<String> sourceUnitRefsForEntry(
      ObjectNode input, ObjectNode sourceMap, String entryId) {
    Set<String> preparedUnitRefs = textFieldValues(input.path("sourceUnits"), "unitRef");
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode alias : sourceMap.path("aliases").path("sourceUnits")) {
      String unitRef = alias.path("alias").asText();
      if (entryId.equals(alias.path("entryId").asText()) && preparedUnitRefs.contains(unitRef)) {
        result.add(unitRef);
      }
    }
    return result;
  }

  private static Set<String> literalUnitRefsForEntry(
      JsonNode literal, ObjectNode input, ObjectNode sourceMap, String entryId) {
    Set<String> entryUnits = sourceUnitRefsForEntry(input, sourceMap, entryId);
    Set<String> result = new LinkedHashSet<>();
    for (String unitRef : textValues(literal.path("unitRefs"))) {
      if (entryUnits.contains(unitRef)) result.add(unitRef);
    }
    return result;
  }

  private static Set<String> sourceUnitRefs(JsonNode sourceSet) {
    return textFieldValues(sourceSet.path("sourceUnits"), "unitRef");
  }

  private static Set<String> bodyRefsForUnits(ObjectNode input, Set<String> unitRefs) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode unit : input.path("sourceUnits")) {
      if (unitRefs.contains(unit.path("unitRef").asText())) result.add(unit.path("bodyRef").asText());
    }
    return result;
  }

  private static List<String> bodyTexts(JsonNode sourceSet) {
    List<String> result = new ArrayList<>();
    for (JsonNode body : sourceSet.path("bodies")) result.add(body.path("text").asText());
    return result;
  }

  private static void addCurrentLiteralFacts(
      ObjectNode input, ObjectNode sourceMap, boolean sameOwnerDifferentTarget) {
    String entryId = "entry-current";
    addLiteral(input, sourceMap, entryId, "unit-current-one", "currentOne", "model.mode", "alpha", false, 0);
    if (sameOwnerDifferentTarget) {
      addLiteral(input, sourceMap, entryId, "unit-current-one", "currentOne", "model.filter.mode", "alpha", false, 0);
    }
    addLiteral(input, sourceMap, entryId, "unit-current-one", "currentOne", "model.category", "delta", false, 0);
    addLiteral(input, sourceMap, entryId, "unit-current-two", "currentTwo", "model.mode", "beta", false, 0);
    addLiteral(input, sourceMap, entryId, "unit-current-two", "currentTwo", "model.category", "epsilon", false, 0);
    addLiteral(input, sourceMap, entryId, "unit-current-three", "currentThree", "model.mode", "gamma", false, 0);
    addLiteral(input, sourceMap, entryId, "unit-current-three", "currentThree", "model.category", "zeta", false, 0);
    addLiteral(input, sourceMap, entryId, "unit-current-one", "currentOne", "model.conflict", "alpha", false, 0);
    addLiteral(input, sourceMap, entryId, "unit-current-one", "currentOne", "model.conflict", "beta", false, 0);
    addLiteral(input, sourceMap, entryId, "unit-current-one", "currentOne", "model.conditional", "alpha", true, 0);
    addLiteral(input, sourceMap, entryId, "unit-current-one", "currentOne", "model.shared", "alpha", false, 0);
    addLiteral(input, sourceMap, entryId, "unit-other-owner", "otherOwner", "model.shared", "alpha", false, 0);

    String currentUse = pageRootUseRefs(input, sourceMap, entryId).get(0);
    String currentThree = pageRootUseRefs(input, sourceMap, entryId).get(2);
    addGap(input, "NON_LITERAL_ASSIGNMENT", currentThree, "model.dynamic = readMode()");
    addGap(input, "CONDITIONAL_ASSIGNMENT", currentUse, "model.conditional = 'alpha'");
    addGap(input, "CONFLICTING_LITERAL", currentUse, "model.conflict");
    addGap(input, "MULTI_OWNER_LITERAL", currentUse, "model.shared");
    addGap(input, "UNMATCHED_LITERAL", currentThree, "model.unmatched");
    addGap(input, "ESCAPED_LITERAL", currentThree, "model.escaped");
  }

  private static void addLiteral(
      ObjectNode input,
      ObjectNode sourceMap,
      String entryId,
      String unitOriginal,
      String owner,
      String target,
      String value,
      boolean conditional,
      int occurrence) {
    String unitRef = sourceUnitRef(sourceMap, entryId, unitOriginal);
    JsonNode unit = row(input.path("sourceUnits"), "unitRef", unitRef);
    assertThat(unit).as("saved source unit %s", unitOriginal).isNotNull();
    String bodyRef = unit.path("bodyRef").asText();
    JsonNode body = row(input.path("bodyStore"), "bodyRef", bodyRef);
    String exact = target + " = '" + value + "'";
    int start = occurrenceIndex(body.path("text").asText(), exact, occurrence);
    assertThat(start).as("literal span for %s", exact).isGreaterThanOrEqualTo(0);
    ObjectNode fact = sourceMap.withArray("literalNavigation").addObject();
    fact.put("bodyRef", bodyRef).put("ownerKey", owner).put("target", target);
    fact
        .put("conditional", conditional)
        .set("value", JSON.getNodeFactory().textNode(value));
    fact.set("sourceSpan", literalSourceSpan(sourceMap, unitRef, bodyRef, start, exact.length()));
    fact.putArray("unitRefs").add(unitRef);
    ArrayNode useRefs = fact.putArray("useRefs");
    for (String useRef : textValues(unit.path("useRefs"))) useRefs.add(useRef);
    ArrayNode selectionRefs = fact.putArray("selectionRefs");
    for (String selectionRef : textValues(unit.path("selectionRefs"))) selectionRefs.add(selectionRef);
  }

  private static int occurrenceIndex(String text, String value, int occurrence) {
    int from = 0;
    for (int index = 0; index <= occurrence; index++) {
      int found = text.indexOf(value, from);
      if (found < 0) return -1;
      if (index == occurrence) return found;
      from = found + value.length();
    }
    return -1;
  }

  private static ObjectNode literalSourceSpan(
      ObjectNode sourceMap, String unitRef, String bodyRef, int localStart, int length) {
    JsonNode locator = row(sourceMap.path("sourceLocators"), "unitRef", unitRef);
    JsonNode bodyOrigin = row(sourceMap.path("bodyOrigins"), "bodyRef", bodyRef);
    assertThat(locator).as("source locator for %s", unitRef).isNotNull();
    assertThat(bodyOrigin).as("body origin for %s", bodyRef).isNotNull();
    int locatorStart = locator.path("range").path("startOffsetUtf16").asInt(-1);
    int bodyStart = bodyOrigin.path("range").path("startOffsetUtf16").asInt(-1);
    assertThat(locatorStart).as("file start for %s", unitRef).isGreaterThanOrEqualTo(0);
    assertThat(bodyStart).as("file start for %s", bodyRef).isEqualTo(locatorStart);
    return literalRange(bodyStart + localStart, length);
  }

  private static ObjectNode literalRange(int start, int length) {
    return JSON.createObjectNode().put("startOffsetUtf16", start).put("lengthUtf16", length);
  }

  private static void addGap(ObjectNode input, String code, String useRef, String detail) {
    ObjectNode gap = input.withArray("technicalGaps").addObject();
    gap.put("code", code).put("detail", detail).put("preparationImpact", "PARTIAL_INDEX");
    gap.putArray("sourceUnitRefs");
    gap.putArray("useRefs").add(useRef);
  }

  private static OntologyUseMaterials changedMaterials(
      OntologyUseMaterials original, MaterialChange change) {
    ObjectNode input = original.input().deepCopy();
    ObjectNode sourceMap = original.sourceMap().deepCopy();
    String targetUnit = sourceUnitRef(sourceMap, "entry-third", METHOD_KEY);
    JsonNode unit = row(input.path("sourceUnits"), "unitRef", targetUnit);
    switch (change) {
      case BODY -> {
        String oldBodyRef = unit.path("bodyRef").asText();
        String newBodyRef = oldBodyRef + "-changed";
        input.withArray("bodyStore").addObject().put("bodyRef", newBodyRef).put("language", "JAVA").put("text", CHANGED_JAVA_BODY);
        ((ObjectNode) unit).put("bodyRef", newBodyRef);
      }
      case MEMBERSHIP -> {
        String bodyRef = unit.path("bodyRef").asText();
        ObjectNode extra = input.withArray("sourceUnits").addObject();
        extra.put("unitRef", "S-extra-backend").put("role", "BACKEND_IMPLEMENTATION").put("bodyRef", bodyRef).put("technicalState", "SAVED");
        extra.putArray("useRefs").add(rootUseRefsForEntry(sourceMap, "entry-third").get(0));
        extra.putArray("selectionRefs");
        sourceMap.with("aliases").withArray("sourceUnits").addObject().put("alias", "S-extra-backend").put("original", "neutral.SharedService#support").put("entryId", "entry-third");
      }
      case STATE -> ((ObjectNode) unit).put("technicalState", "CANDIDATE");
      case LINK_SEMANTICS -> {
        JsonNode link = firstLinkOfKind(input, "PERSISTENCE_BINDING");
        assertThat(link).as("P02 persistence link").isNotNull();
        ObjectNode changedLink = (ObjectNode) link;
        if (changedLink.path("candidateState").isTextual()) {
          changedLink.put("candidateState", changedLink.path("candidateState").asText() + "-variant");
        } else {
          changedLink.put("candidateState", "UNRESOLVED_CANDIDATE_STATE-variant");
        }
        if (changedLink.path("candidateNature").isTextual()) {
          changedLink.put("candidateNature", changedLink.path("candidateNature").asText() + "-variant");
        }
        if (changedLink.path("actualArguments").isArray()) {
          ((ArrayNode) changedLink.path("actualArguments")).add("semantic-variant");
        }
      }
    }
    return new OntologyUseMaterials(
        original.sourceKey(), input, original.organizationReceipt(), sourceMap);
  }

  private static void addExistingPersistenceLinkSemantics(ObjectNode input) {
    for (JsonNode link : input.path("necessaryLinks")) {
      if ("PERSISTENCE_BINDING".equals(link.path("kind").asText())
          && link instanceof ObjectNode object) {
        object.put("candidateNature", "EXACT_PERSISTENCE_BINDING");
        object.put("candidateState", "SAVED_CANDIDATE");
      }
    }
  }

  private static List<UseTaskManifest.Task> tasksOf(
      UseTaskManifest manifest, OntologyUseKind kind) {
    return manifest.tasks().stream().filter(task -> task.kind() == kind).toList();
  }

  private static Map<String, UseTaskManifest.Task> tasksByRef(
      List<UseTaskManifest.Task> tasks) {
    return tasks.stream().collect(Collectors.toUnmodifiableMap(task -> task.taskRef(), task -> task));
  }

  private static UseTaskManifest.Task sourceReference(
      UseTaskManifest manifest, String selectionRef) {
    return tasksOf(manifest, OntologyUseKind.REFERENCE).stream()
        .filter(task -> "SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText()))
        .filter(task -> selectionRef.equals(task.recipe().path("selectionKey").asText()))
        .findFirst()
        .orElseThrow();
  }

  private static Set<String> rootUseRefs(OntologyUseMaterials materials) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode use : materials.input().path("useInventory")) {
      if ("PAGE_OPERATION".equals(use.path("role").asText())
          || "BACKEND_OPERATION".equals(use.path("role").asText())) {
        result.add(use.path("useKey").asText());
      }
    }
    return result;
  }

  private static List<String> pageRootUseRefs(
      OntologyUseMaterials materials, String entryId) {
    return pageRootUseRefs(materials.input(), materials.sourceMap(), entryId);
  }

  private static List<String> pageRootUseRefs(
      ObjectNode input, ObjectNode sourceMap, String entryId) {
    Set<String> refs = new LinkedHashSet<>();
    for (JsonNode alias : sourceMap.path("aliases").path("uses")) {
      if (entryId.equals(alias.path("entryId").asText())
          && "PAGE_OPERATION".equals(alias.path("role").asText())) {
        refs.add(alias.path("alias").asText());
      }
    }
    return List.copyOf(refs);
  }

  private static List<String> rootUseRefsForEntry(ObjectNode sourceMap, String entryId) {
    Set<String> refs = new LinkedHashSet<>();
    for (JsonNode alias : sourceMap.path("aliases").path("uses")) {
      if (entryId.equals(alias.path("entryId").asText())
          && ("PAGE_OPERATION".equals(alias.path("role").asText())
              || "BACKEND_OPERATION".equals(alias.path("role").asText()))) {
        refs.add(alias.path("alias").asText());
      }
    }
    return List.copyOf(refs);
  }

  private static Set<String> sourceSelectionRefs(OntologyUseMaterials materials) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode use : materials.input().path("useInventory")) {
      if ("SOURCE_SELECTION".equals(use.path("role").asText())) result.add(use.path("useKey").asText());
    }
    return result;
  }

  private static String selectionRef(OntologyUseMaterials materials, String original) {
    for (JsonNode alias : materials.sourceMap().path("aliases").path("selections")) {
      if (original.equals(alias.path("original").asText())) return alias.path("alias").asText();
    }
    throw new AssertionError("missing selection alias: " + original);
  }

  private static String sourceUnitRef(
      ObjectNode sourceMap, String entryId, String original) {
    for (JsonNode alias : sourceMap.path("aliases").path("sourceUnits")) {
      if (entryId.equals(alias.path("entryId").asText())
          && original.equals(alias.path("original").asText())) return alias.path("alias").asText();
    }
    throw new AssertionError("missing source-unit alias: " + entryId + ":" + original);
  }

  private static String sourceUnitRef(
      OntologyUseMaterials materials, String entryId, String original) {
    return sourceUnitRef(materials.sourceMap(), entryId, original);
  }

  private static JsonNode row(JsonNode rows, String field, String value) {
    for (JsonNode row : rows) if (value.equals(row.path(field).asText())) return row;
    return null;
  }

  private static List<String> textValues(JsonNode values) {
    List<String> result = new ArrayList<>();
    if (values != null && values.isArray()) for (JsonNode value : values) result.add(value.asText());
    return result;
  }

  private static void assertEveryTaskClosesToPreparedSources(
      UseTaskManifest manifest, OntologyUseMaterials materials) {
    ObjectNode input = materials.input();
    Set<String> bodyRefs = textFieldValues(input.path("bodyStore"), "bodyRef");
    Set<String> unitRefs = textFieldValues(input.path("sourceUnits"), "unitRef");
    for (UseTaskManifest.Task task : manifest.tasks()) {
      JsonNode sourceSet = task.recipe().path("sourceSet");
      Set<String> recipeUnitRefs = textFieldValues(sourceSet.path("sourceUnits"), "unitRef");
      Set<String> recipeBodyRefs = textFieldValues(sourceSet.path("bodies"), "bodyRef");
      Set<String> recipeLinkRefs = textFieldValues(sourceSet.path("necessaryLinks"), "linkRef");
      for (String useRef : task.useRefs()) {
        for (JsonNode unit : input.path("sourceUnits")) {
          if (textValues(unit.path("useRefs")).contains(useRef)) {
            assertThat(unitRefs).contains(unit.path("unitRef").asText());
            assertThat(bodyRefs).contains(unit.path("bodyRef").asText());
            assertThat(recipeUnitRefs).contains(unit.path("unitRef").asText());
            assertThat(recipeBodyRefs).contains(unit.path("bodyRef").asText());
          }
        }
      }
      for (JsonNode link : input.path("necessaryLinks")) {
        if (recipeUnitRefs.contains(link.path("fromUnitRef").asText())
            && recipeUnitRefs.contains(link.path("toUnitRef").asText())) {
          assertThat(recipeLinkRefs).contains(link.path("linkRef").asText());
        }
      }
    }
  }

  private static Set<String> textFieldValues(JsonNode rows, String field) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode row : rows) if (row.path(field).isTextual()) result.add(row.path(field).asText());
    return result;
  }

  private static List<String> textFieldNames(JsonNode object) {
    List<String> result = new ArrayList<>();
    object.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static JsonNode firstLinkOfKind(ObjectNode input, String kind) {
    for (JsonNode link : input.path("necessaryLinks")) {
      if (kind.equals(link.path("kind").asText())) return link;
    }
    return null;
  }

  private static void removeText(ArrayNode values, String target) {
    for (int index = values.size() - 1; index >= 0; index--) {
      if (target.equals(values.get(index).asText())) values.remove(index);
    }
  }

  private static Set<String> unitsForUse(ObjectNode input, String useRef) {
    Set<String> result = new LinkedHashSet<>();
    for (JsonNode unit : input.path("sourceUnits")) {
      if (textValues(unit.path("useRefs")).contains(useRef)) {
        result.add(unit.path("unitRef").asText());
      }
    }
    return result;
  }

  private static void assertSupportedSourceExpression(String expression) {
    Fixture fixture = fixtureWithSelectionBindings(List.of("mode"), List.of(expression));
    UseTaskManifest.Task reference =
        sourceReference(plan(fixture), selectionRef(fixture.materials, "selection-current-one:direct-call"));
    assertThat(reference.recipe().path("sourceParameters"))
        .as("supported expression recipe: %s", reference.recipe())
        .hasSize(1);
    assertThat(reference.recipe().path("gaps").toString())
        .doesNotContain("UNSUPPORTED_SOURCE_EXPRESSION");
  }

  private static void assertUnsupportedSourceExpression(String expression) {
    Fixture fixture = fixtureWithSelectionBindings(List.of("mode"), List.of(expression));
    UseTaskManifest.Task reference =
        sourceReference(plan(fixture), selectionRef(fixture.materials, "selection-current-one:direct-call"));
    assertThat(reference.recipe().path("sourceParameters")).isEmpty();
    assertThat(reference.recipe().path("gaps").toString())
        .contains("UNSUPPORTED_SOURCE_EXPRESSION");
  }

  private static byte[] mutate(ObjectNode source, Consumer<ObjectNode> mutation) {
    ObjectNode copy = source.deepCopy();
    mutation.accept(copy);
    return CODEC.encodeCanonical(copy).copyToByteArray();
  }

  private static ObjectNode currentEntry() {
    return currentEntry(false);
  }

  private static ObjectNode currentEntry(boolean sameOwnerDifferentTarget) {
    String one =
        "function currentOne() {\n"
            + "  const model = {};\n"
            + "  model.mode = 'alpha';\n"
            + (sameOwnerDifferentTarget ? "  model.filter.mode = 'alpha';\n" : "")
            + "  model.category = 'delta';\n"
            + "  model.conflict = 'alpha';\n"
            + "  model.conflict = 'beta';\n"
            + "  if (true) {\n"
            + "    model.conditional = 'alpha';\n"
            + "  }\n"
            + "  model.shared = 'alpha';\n"
            + "  return sourcePicker('alpha');\n"
            + "}\n";
    String two =
        "function currentTwo() {\n"
            + "  const model = {};\n"
            + "  model.mode = 'beta';\n"
            + "  model.category = 'epsilon';\n"
            + "  return sourcePicker('alpha,beta');\n"
            + "}\n";
    String three =
        "function currentThree() {\n"
            + "  const model = {};\n"
            + "  model.mode = 'gamma';\n"
            + "  model.category = 'zeta';\n"
            + "  model.dynamic = readMode();\n"
            + "  model.unmatched = 'never';\n"
            + "  model.escaped = 'a\\\\n';\n"
            + "  return model;\n"
            + "}\n";
    String other =
        "function otherOwner() {\n"
            + "  const model = {};\n"
            + "  model.shared = 'alpha';\n"
            + "}\n";
    String picker = "function sourcePicker(mode) { return mode; }\n";
    String page = one + two + three + other + picker;
    ObjectNode entry = backendEntry("entry-current", JAVA_BODY, XML_BODY);
    ObjectNode frontend = entry.putObject("frontend");
    ArrayNode units = frontend.putArray("units");
    addUnit(units, "unit-current-one", page, one);
    addUnit(units, "unit-current-two", page, two);
    addUnit(units, "unit-current-three", page, three);
    addUnit(units, "unit-other-owner", page, other);
    addUnit(units, "unit-source-picker", page, picker);
    frontend.putArray("requestUses");
    frontend.putArray("pageContexts");
    ArrayNode candidates = frontend.putArray("candidateRequestUses");
    addCandidate(candidates, entry.path("entryId").asText(), page, "current-one", "unit-current-one", "alpha", true);
    addCandidate(candidates, entry.path("entryId").asText(), page, "current-two", "unit-current-two", "alpha,beta", true);
    addCandidate(candidates, entry.path("entryId").asText(), page, "current-three", "unit-current-three", null, false);
    return entry;
  }

  private static void addUnit(ArrayNode units, String id, String fullText, String text) {
    ObjectNode unit = units.addObject();
    int start = fullText.indexOf(text);
    unit.put("sourceUnitId", id)
        .put("sourceUnitKind", "FUNCTION")
        .put("path", PAGE_PATH)
        .put("sourceSha256", sha256(fullText))
        .put("text", text)
        .set("sourceUnitRange", range(start, text.length()));
  }

  private static void addCandidate(
      ArrayNode candidates,
      String entryId,
      String page,
      String suffix,
      String callerId,
      String actualArgument,
      boolean selection) {
    String requestId = "request-" + suffix;
    int callerStart = unitStart(page, callerId);
    String callerText = unitText(page, callerId);
    String callerRef = physicalRef(callerStart, callerText.length());
    String pickerText = "function sourcePicker(mode) { return mode; }\n";
    int pickerStart = page.indexOf(pickerText);
    String pickerRef = physicalRef(pickerStart, pickerText.length());
    ObjectNode context = JSON.createObjectNode();
    context.put("contextId", "selection-" + suffix)
        .put("instanceKey", "neutral-current-" + suffix)
        .put("pagePath", PAGE_PATH)
        .put("sourceSha256", sha256(page));
    context.putArray("requestIds").add(requestId);
    ArrayNode contextUnits = context.putArray("sourceUnits");
    contextUnits.addObject().put("sourcePath", PAGE_PATH).put("sourceSha256", sha256(page)).put("sourceUnitKind", "FUNCTION").put("unitRef", callerRef).set("sourceUnitRange", range(callerStart, callerText.length()));
    contextUnits.addObject().put("sourcePath", PAGE_PATH).put("sourceSha256", sha256(page)).put("sourceUnitKind", "FUNCTION").put("unitRef", pickerRef).set("sourceUnitRange", range(pickerStart, pickerText.length()));
    ArrayNode observations = context.putArray("observations");
    if (selection) {
      int callStart = page.indexOf("sourcePicker('" + actualArgument + "')", callerStart);
      String call = "sourcePicker('" + actualArgument + "')";
      ObjectNode observation = observations.addObject();
      observation.put("kind", "DIRECT_CALL")
          .put("observationId", "selection-" + suffix + ":direct-call")
          .put("callKey", "selection-" + suffix + ":source-picker")
          .put("fromUnitRef", callerRef)
          .put("toUnitRef", pickerRef)
          .put("callRange", range(callStart, call.length()));
      observation.putArray("formalParameters").add("mode");
      observation.putArray("actualArguments").add("'" + actualArgument + "'");
      observation.putArray("argumentBindings").addObject().put("disposition", "PASSED").put("expression", "'" + actualArgument + "'").put("parameterIndex", 0).put("parameterName", "mode");
    }
    ObjectNode candidate = candidates.addObject();
    candidate.putArray("candidateEntryIds").add(entryId);
    candidate
        .put("reason", "neutral saved current branch")
        .put("resolution", "UNRESOLVED_REQUEST");
    candidate.putArray("sourceUnitIds").add(callerId);
    candidate.putArray("pageContexts").add(context);
    candidate.set("request", request(requestId, suffix, page, callerStart, callerText.length()));
  }

  private static ObjectNode request(
      String requestId, String suffix, String page, int start, int length) {
    ObjectNode request = JSON.createObjectNode();
    request.put("requestId", requestId)
        .put("pagePath", PAGE_PATH)
        .put("instanceKey", "neutral-current-" + suffix)
        .put("httpMethod", "POST")
        .put("resolvedPath", "/neutral/" + suffix)
        .put("rawUrlExpression", "'/neutral/" + suffix + "'")
        .put("sourceSha256", sha256(page));
    request.set("callRange", range(start, length));
    return request;
  }

  private static String unitText(String page, String id) {
    return switch (id) {
      case "unit-current-one" -> page.substring(0, page.indexOf("function currentTwo"));
      case "unit-current-two" -> page.substring(page.indexOf("function currentTwo"), page.indexOf("function currentThree"));
      case "unit-current-three" -> page.substring(page.indexOf("function currentThree"), page.indexOf("function otherOwner"));
      default -> page.substring(page.indexOf("function sourcePicker"), page.length());
    };
  }

  private static int unitStart(String page, String id) {
    return page.indexOf(unitText(page, id));
  }

  private static String physicalRef(int start, int length) {
    return PAGE_PATH + ":FUNCTION:" + start + ":" + length;
  }

  private static ObjectNode backendEntry(String entryId, String javaBody, String xmlBody) {
    ObjectNode entry = JSON.createObjectNode().put("entryId", entryId).put("sourceKey", SOURCE_KEY);
    ObjectNode method = entry.putObject("java").putArray("methods").addObject();
    method.put("methodKey", METHOD_KEY)
        .put("kind", "METHOD")
        .put("declaringType", "neutral.SharedService")
        .put("name", "run")
        .put("declaredRole", "SERVICE")
        .put("bodyPresent", true)
        .set("source", source(JAVA_PATH, javaBody));
    ObjectNode persistence = entry.putObject("persistence");
    persistence.putArray("resources").addObject()
        .put("resourcePath", XML_PATH)
        .put("namespace", "neutral.SharedMapper")
        .put("rawSource", xmlBody);
    persistence.putArray("statements").addObject()
        .put("statementRef", SHARED_STATEMENT)
        .put("resourceRef", XML_PATH)
        .put("statementKind", "select")
        .put("statementId", "run")
        .put("databaseId", "default")
        .putArray("dependencyRefs");
    persistence.putArray("bindings").addObject()
        .put("bindingKey", "neutral-binding")
        .put("methodKey", METHOD_KEY)
        .putArray("statementRefs").addObject().put("statementRef", SHARED_STATEMENT).put("databaseId", "default");
    persistence.putArray("sqlAnalyses");
    persistence.putArray("diagnostics");
    return entry;
  }

  private static ObjectNode source(String path, String text) {
    return JSON.createObjectNode()
        .put("path", path)
        .put("startLine", 1)
        .put("endLine", lineCount(text))
        .put("startOffsetUtf16", 0)
        .put("lengthUtf16", text.length())
        .put("text", text);
  }

  private static ObjectNode range(int start, int length) {
    return JSON.createObjectNode()
        .put("startOffsetUtf16", start)
        .put("lengthUtf16", length)
        .put("startLine", 1)
        .put("endLine", 1);
  }

  private static int lineCount(String text) {
    return 1 + (int) text.chars().filter(character -> character == '\n').count();
  }

  private static String sha256(String text) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(text.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  static record Fixture(
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      OntologyTaskManifest oldPlan) {}

  private enum MaterialChange {
    BODY,
    MEMBERSHIP,
    STATE,
    LINK_SEMANTICS
  }
}
