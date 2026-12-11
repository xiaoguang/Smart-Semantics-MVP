package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/**
 * Finite P10 ownership guards for the actual neutral multi-subject R/B v2 fixture.
 *
 * <p>This is intentionally a private-kernel test. It does not claim a publication, fresh-reader,
 * or runtime result: those consumers are a separate scope-owner handoff. The fixture data is
 * produced by the existing validated R/B tests; only the catalog-input envelope is constructed
 * reflectively so this guard does not invent a second production API.
 */
class OntologyScopedCatalogOwnershipTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final String CONSUMER =
      "org.sourceanalysis.app.analysis.knowledge.OntologyUseCatalogConsumer";
  private static final String BUSINESS_PROTOCOL =
      "urn:sourceanalysis:ontology-business-binding-response-v2";
  private static final String ZERO_SHA = "0".repeat(64);
  private static Kernel cached;

  @Test
  void catalogLocalDirectoryDoesNotExpandUnselectedRecipesAndKeepsOwners() throws Exception {
    Kernel kernel = kernel();
    List<UseTaskManifest.Task> tasks = new ArrayList<>(kernel.manifest.tasks());
    ObjectNode recipe = JSON.createObjectNode().put("kindVariant", "ROOT_USE")
        .put("rootRole", "BACKEND_OPERATION").put("currentUseRef", "use:unselected");
    ObjectNode source = recipe.putObject("sourceSet");
    source.putArray("bodies").addObject().put("bodyRef", "body:unselected")
        .put("language", "java").put("text", "class Neutral {}\n");
    source.putArray("sourceUnits").addObject().put("unitRef", "unit:unselected");
    source.putArray("necessaryLinks");
    List<String> entries = List.of("entry:unselected"), uses = List.of("use:unselected");
    String extraRef = UseTaskManifest.taskRefFor(kernel.manifest.sourceKey(), OntologyUseKind.LOCAL,
        entries, uses, recipe);
    tasks.add(new UseTaskManifest.Task(extraRef, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe));
    UseTaskManifest extended = new UseTaskManifest(kernel.manifest.sourceKey(),
        kernel.manifest.materialFingerprint(), kernel.manifest.oldManifestFingerprint(), tasks,
        Map.of(), Map.of());
    Object originalInputs = kernel.catalogInputs();
    Object extendedInputs = newCatalogInputs(kernel, kernel.rPublished, kernel.bPublished, extended);
    OntologyRecordRef relation = kernel.sourceRelationRefs().get(0);
    assertThat(ownerAvailable(kernel, originalInputs, kernel.rPublished, relation)).isTrue();
    assertThat(ownerAvailable(kernel, extendedInputs, kernel.rPublished, relation)).isTrue();

    Map<String, String> expected = new TreeMap<>();
    for (UseTaskManifest.Task task : extended.tasks()) {
      if (task.kind() == OntologyUseKind.LOCAL) {
        String use = task.recipe().path("currentUseRef").asText();
        assertThat(expected.put(use, task.taskRef())).isNull();
      }
    }
    assertThat(expected.get("use:unselected")).isEqualTo(extraRef);
    UseTaskManifest.Task unselected = extended.task(extraRef);
    long before = taskExpansionCount(unselected);
    Class<?> consumer = Class.forName(CONSUMER);
    Method localDirectory = consumer.getDeclaredMethod("localTasksByUse", nested(consumer, "CatalogInputs"));
    localDirectory.setAccessible(true);
    @SuppressWarnings("unchecked")
    Map<String, UseTaskManifest.Task> actual =
        (Map<String, UseTaskManifest.Task>) localDirectory.invoke(null, extendedInputs);
    Map<String, String> actualRefs = new TreeMap<>();
    actual.forEach((use, task) -> actualRefs.put(use, task.taskRef()));
    assertThat(actualRefs).isEqualTo(expected);
    assertThat(taskExpansionCount(unselected)).isEqualTo(before);
    assertThat(ownerAvailable(kernel, extendedInputs, kernel.rPublished, relation)).isTrue();
  }

  private static long taskExpansionCount(UseTaskManifest.Task task) throws Exception {
    var field = UseTaskManifest.Task.class.getDeclaredField("recipeExpansions");
    field.setAccessible(true);
    return ((java.util.concurrent.atomic.AtomicLong) field.get(task)).get();
  }

  @Test
  void actualSourceAndBusinessBindingsUseEachConcreteOwner() throws Exception {
    Kernel kernel = kernel();
    assertThat(kernel.bindingKeys()).containsExactly("binding-1", "binding-2");

    ObjectNode sourceCatalog = requiredObject(kernel.rPublished.sourceMap(), "useFirstEntityCatalog");
    Set<OntologyRecordRef> catalogRefs = new LinkedHashSet<>();
    sourceCatalog.elements().forEachRemaining(value -> catalogRefs.add(recordRef(value)));
    assertThat(catalogRefs).isNotEmpty();
    assertThat(localCatalogRefs(kernel)).containsAll(catalogRefs);

    Set<String> concreteRoles = new LinkedHashSet<>();
    for (OntologyRecordRef reference : catalogRefs) {
      JsonNode value = localRecordValue(kernel, reference);
      if ("BUSINESS_ENTITY".equals(value.path("modelingKind").asText())
          || "SUBTYPE".equals(value.path("modelingKind").asText())) {
        concreteRoles.add(value.path("role").asText());
      }
    }
    assertThat(concreteRoles)
        .as("the actual expanded LOCAL fixture keeps DETAIL and PARTICIPANT definitions")
        .contains("DETAIL", "PARTICIPANT");

    List<OntologyRecordRef> sourceRelations = kernel.sourceRelationRefs();
    assertThat(sourceRelations).hasSize(2);
    for (OntologyRecordRef relation : sourceRelations) {
      assertThat(ownerAvailable(kernel, kernel.catalogInputs(), kernel.rPublished, relation))
          .as("actual R relation must be owned by its exact concrete endpoint pair: %s", relation)
          .isTrue();
    }

    List<OntologyRecordRef> detailRecords = kernel.sourceDetailRefs();
    assertThat(detailRecords)
        .as("the actual R response must retain at least one catalog-keyed detail record")
        .isNotEmpty();
    for (OntologyRecordRef detail : detailRecords) {
      List<String> tokens = OntologyRecordRef.pointerTokens(detail.path());
      String detailKey = tokens.get(1);
      assertThat(sourceCatalog.has(detailKey)).isTrue();
      assertThat(ownerAvailable(kernel, kernel.catalogInputs(), kernel.rPublished, detail))
          .as("R detail ownership must use its exact entityDetails catalog key: %s", detail)
          .isTrue();
    }

    for (String bindingKey : kernel.bindingKeys()) {
      List<OntologyRecordRef> measures = kernel.businessRecords(bindingKey, "measures");
      List<OntologyRecordRef> comparisons =
          kernel.businessRecords(bindingKey, "quantityComparisons");
      assertThat(measures).as("actual B measures for %s", bindingKey).isNotEmpty();
      assertThat(comparisons).as("actual B comparisons for %s", bindingKey).isNotEmpty();
      for (OntologyRecordRef reference : measures) {
        assertThat(ownerAvailable(kernel, kernel.catalogInputs(), kernel.bPublished, reference))
            .as("B measure must remain under %s's exact binding owners", bindingKey)
            .isTrue();
      }
      for (OntologyRecordRef reference : comparisons) {
        assertThat(ownerAvailable(kernel, kernel.catalogInputs(), kernel.bPublished, reference))
            .as("B comparison must remain under %s's exact binding owners", bindingKey)
            .isTrue();
      }
    }

    List<ObjectNode> metrics = publisherProgramMetrics(kernel.bPublished);
    assertThat(metrics).hasSize(4);
    for (ObjectNode metric : metrics) {
      String bindingKey = bindingKeyForMetric(metric, kernel.bindingKeys());
      assertThat(metric.path("bindingRef"))
          .as("derived metric retains its exact B binding")
          .isEqualTo(kernel.availableBindings().path(bindingKey).path("relationRef"));
      assertThat(recordRefs(metric.path("ownerRefs")))
          .as("derived metric owners stay inside the selected binding")
          .containsExactlyInAnyOrderElementsOf(ownerRefs(kernel, bindingKey));
    }
  }

  @Test
  void actualSameLocalSourceAndCurrentKeepPreciseRoleOwnership() throws Exception {
    SameLocalScenario scenario = sameLocalScenario();
    Kernel kernel = scenario.kernel();
    ObjectNode input = kernel.rPrepared.packet().input();
    ObjectNode comparisons = requiredObject(input, "fixedComparisons");
    boolean selectedSceneFound = false;

    var comparisonEntries = comparisons.fields();
    while (comparisonEntries.hasNext()) {
      var entry = comparisonEntries.next();
      ObjectNode scene = (ObjectNode) entry.getValue();
      if (!scenario.candidateKey().equals(scene.path("candidate").path("candidateKey").asText())) {
        continue;
      }
      selectedSceneFound = true;
      assertThat(scene.path("candidateUse").asText()).isEqualTo(scenario.candidateUse());
      assertThat(scene.path("candidateTask").asText())
          .isEqualTo(scenario.localTask().taskRef());
      assertThat(scene.path("currentUse").asText()).isEqualTo(scenario.ownerUse());
      assertThat(scene.path("currentTask").asText()).isEqualTo(scenario.localTask().taskRef());

      ObjectNode projected =
          requiredObject(
              requiredObject(kernel.rPublished.sourceMap(), "useFirstEndpointCatalog"),
              entry.getKey());
      assertThat(projected.path("candidateUse").asText()).isEqualTo(scenario.candidateUse());
      assertThat(projected.path("candidateTask").asText())
          .isEqualTo(scenario.localTask().taskRef());
      assertThat(projected.path("currentUse").asText()).isEqualTo(scenario.ownerUse());
      assertThat(projected.path("currentTask").asText())
          .isEqualTo(scenario.localTask().taskRef());
      assertEndpointAliases(input, projected, scene, "candidateDefinitions", scenario.localTask());
      assertEndpointAliases(input, projected, scene, "currentDefinitions", scenario.localTask());

      ObjectNode responseScene = requiredObject(kernel.rRaw.path("comparisons"), entry.getKey());
      for (JsonNode binding : responseScene.path("bindings")) {
        String sourceAlias = binding.path("sourceEntityKey").asText();
        String currentAlias = binding.path("currentEntityKey").asText();
        assertThat(textValues(scene.path("candidateDefinitions"))).contains(sourceAlias);
        assertThat(textValues(scene.path("currentDefinitions"))).contains(currentAlias);
        OntologyRecordRef sourceRef = recordRef(input.path("entityCatalog").path(sourceAlias));
        OntologyRecordRef currentRef = recordRef(input.path("entityCatalog").path(currentAlias));
        assertThat(sourceRef.taskRef()).isEqualTo(scenario.localTask().taskRef());
        assertThat(currentRef.taskRef()).isEqualTo(scenario.localTask().taskRef());
        List<OntologyRecordRef> relationEndpoints =
            List.of(
                recordRef(binding.path("relation").path("fromEntityRef")),
                recordRef(binding.path("relation").path("toEntityRef")));
        assertThat(relationEndpoints).contains(sourceRef, currentRef);
      }
    }

    assertThat(selectedSceneFound)
        .as(
            "the selected actual SOURCE_SELECTION candidate must retain its candidate/current scene")
        .isTrue();

    ObjectNode available = requiredObject(kernel.bPrepared.packet().input(), "availableBindings");
    assertThat(available).isNotEmpty();
    var availableEntries = available.fields();
    while (availableEntries.hasNext()) {
      var entry = availableEntries.next();
      ObjectNode binding = (ObjectNode) entry.getValue();
      ObjectNode owners = requiredObject(binding, "owners");
      List<String> ownerSlots = new ArrayList<>();
      owners.fieldNames().forEachRemaining(ownerSlots::add);
      assertThat(ownerSlots).containsExactlyInAnyOrder("SOURCE", "CURRENT");
      OntologyRecordRef sourceOwner = recordRef(owners.path("SOURCE"));
      OntologyRecordRef currentOwner = recordRef(owners.path("CURRENT"));
      assertThat(sourceOwner.taskRef()).isEqualTo(scenario.localTask().taskRef());
      assertThat(currentOwner.taskRef()).isEqualTo(scenario.localTask().taskRef());

      String relationPath = binding.path("relationRef").path("path").asText();
      assertThat(relationPath).endsWith("/relation");
      JsonNode relation = kernel.rRaw.at(relationPath);
      assertThat(relation).isInstanceOf(ObjectNode.class);
      JsonNode bindingParent =
          kernel.rRaw.at(
              relationPath.substring(0, relationPath.length() - "/relation".length()));
      assertThat(bindingParent).isInstanceOf(ObjectNode.class);
      String sourceAlias = bindingParent.path("sourceEntityKey").asText();
      String currentAlias = bindingParent.path("currentEntityKey").asText();
      assertThat(sourceOwner).isEqualTo(recordRef(input.path("entityCatalog").path(sourceAlias)));
      assertThat(currentOwner).isEqualTo(recordRef(input.path("entityCatalog").path(currentAlias)));
    }

    Object inputs = kernel.catalogInputs();
    for (OntologyRecordRef relation : kernel.sourceRelationRefs()) {
      assertThat(ownerAvailable(kernel, inputs, kernel.rPublished, relation))
          .as("same-LOCAL R relation retains its exact SOURCE/CURRENT owners: %s", relation)
          .isTrue();
    }
    for (String bindingKey : kernel.bindingKeys()) {
      List<OntologyRecordRef> businessRecords =
          concat(
              kernel.businessRecords(bindingKey, "measures"),
              kernel.businessRecords(bindingKey, "quantityComparisons"));
      assertThat(businessRecords)
          .as("same-LOCAL B binding %s retains owner-bearing records", bindingKey)
          .isNotEmpty();
      for (OntologyRecordRef reference : businessRecords) {
        assertThat(ownerAvailable(kernel, inputs, kernel.bPublished, reference))
            .as("same-LOCAL B record retains SOURCE/CURRENT owner identities: %s", reference)
            .isTrue();
      }
    }
  }

  @Test
  void oneWrongEndpointCatalogMemberIsolatedWithoutErasingTheSiblingBinding() throws Exception {
    Kernel kernel = kernel();
    Mutation mutation = mutateOneSourceEndpoint(kernel);
    OntologyUsePublishedOutcome tamperedR = tamperedOutcome(kernel.rOutcome, kernel.rPrepared, mutation.sourceMap);
    Object inputs = kernel.catalogInputs(tamperedR, kernel.bPublished);

    assertThat(requiredObject(mutation.sourceMap, "useFirstEntityCatalog").path(mutation.targetAlias))
        .as("a scene-only mismatch must preserve the actual global catalog identity")
        .isEqualTo(kernel.originalRSourceMap.path("useFirstEntityCatalog").path(mutation.targetAlias));
    assertThat(
            requiredObject(
                    requiredObject(mutation.sourceMap, "useFirstEndpointCatalog")
                        .path(mutation.unaffectedScene.sceneKey()),
                    mutation.unaffectedScene.field())
                .path(mutation.targetAlias))
        .as("the actual second scene still supports the same root detail alias")
        .isEqualTo(
            requiredObject(kernel.originalRSourceMap, "useFirstEntityCatalog")
                .path(mutation.targetAlias));
    assertThat(ownerAvailable(kernel, inputs, tamperedR, mutation.affectedDetail))
        .as("the root detail survives because an unaffected actual scene still supports its alias")
        .isTrue();
    assertThat(ownerAvailable(kernel, inputs, tamperedR, mutation.siblingRelation))
        .as("an untouched R sibling remains accepted")
        .isTrue();
    assertThat(ownerAvailable(kernel, inputs, tamperedR, mutation.affectedRelation))
        .as("the R relation whose endpoint catalog member drifted is isolated")
        .isFalse();

    assertThat(requiredObject(mutation.sourceMap, "useFirstEntityCatalog"))
        .as("the scene-only tamper leaves the actual global catalog unchanged")
        .isEqualTo(requiredObject(kernel.originalRSourceMap, "useFirstEntityCatalog"));
    assertThat(
            requiredObject(mutation.sourceMap, "useFirstEndpointCatalog")
                .path(mutation.sceneKey)
                .path(mutation.changedField)
                .path(mutation.targetAlias))
        .as("the scene-only tamper changes this scene member to the actual alternate LOCAL ref")
        .isEqualTo(mutation.alternateLocalRef.toJson());
    assertThat(kernel.rPublished.sourceMap())
        .as("the actual R source map remains available as the unmutated baseline")
        .isEqualTo(kernel.originalRSourceMap);
    assertThat(kernel.rRaw)
        .as("the actual R raw response remains the unmutated baseline")
        .isEqualTo(kernel.rPublished.response().orElseThrow().toJson());

    ObjectNode globalAliasDrift = kernel.originalRSourceMap.deepCopy();
    requiredObject(globalAliasDrift, "useFirstEntityCatalog")
        .set(mutation.targetAlias, mutation.alternateLocalRef.toJson());
    assertThat(
            requiredObject(globalAliasDrift, "useFirstEndpointCatalog")
                .path(mutation.sceneKey)
                .path(mutation.changedField)
                .path(mutation.targetAlias))
        .as("the global-alias variant changes only the global catalog, not the scene member")
        .isEqualTo(
            requiredObject(kernel.originalRSourceMap, "useFirstEndpointCatalog")
                .path(mutation.sceneKey)
                .path(mutation.changedField)
                .path(mutation.targetAlias));
    OntologyUsePublishedOutcome globallyDriftedR =
        tamperedOutcome(kernel.rOutcome, kernel.rPrepared, globalAliasDrift);
    Object globalInputs = kernel.catalogInputs(globallyDriftedR, kernel.bPublished);

    assertThat(ownerAvailable(kernel, globalInputs, globallyDriftedR, mutation.affectedDetail))
        .as("drifting the root alias owner rejects the root detail")
        .isFalse();
    assertThat(ownerAvailable(kernel, globalInputs, globallyDriftedR, mutation.affectedRelation))
        .as("drifting the root alias owner rejects the affected relation")
        .isFalse();
    assertThat(ownerAvailable(kernel, globalInputs, globallyDriftedR, mutation.siblingRelation))
        .as("global alias drift does not erase the independent sibling relation")
        .isTrue();
    assertThat(requiredObject(globalAliasDrift, "useFirstEntityCatalog").path(mutation.targetAlias))
        .as("the global-alias variant uses the actual alternate concrete LOCAL reference")
        .isEqualTo(mutation.alternateLocalRef.toJson());
    assertThat(kernel.rPublished.sourceMap())
        .as("the global-alias variant does not rewrite the actual published R source map")
        .isEqualTo(kernel.originalRSourceMap);
    assertThat(kernel.rRaw)
        .as("the global-alias variant does not rewrite the actual R raw response")
        .isEqualTo(kernel.rPublished.response().orElseThrow().toJson());
  }

  @Test
  void wrongSourceCurrentOriginIsRejectedForOnlyThatBusinessBinding() throws Exception {
    Kernel kernel = kernel();
    ObjectNode originalBMap = kernel.bPublished.sourceMap();
    ObjectNode tamperedBMap = originalBMap.deepCopy();
    ObjectNode available = requiredObject(tamperedBMap, "availableBindings");
    String first = kernel.bindingKeys().get(0);
    String second = kernel.bindingKeys().get(1);
    ObjectNode firstOwners = requiredObject(available.path(first), "owners");
    JsonNode firstSource = firstOwners.path("SOURCE").deepCopy();
    JsonNode firstCurrent = firstOwners.path("CURRENT").deepCopy();
    firstOwners.set("SOURCE", firstCurrent);
    firstOwners.set("CURRENT", firstSource);

    assertThat(relationSet(originalBMap)).isEqualTo(relationSet(tamperedBMap));
    assertActualReferenceOrigin(kernel);

    OntologyUsePublishedOutcome tamperedB =
        tamperedOutcome(kernel.bOutcome, kernel.bPrepared, tamperedBMap);
    Object inputs = kernel.catalogInputs(kernel.rPublished, tamperedB);

    List<OntologyRecordRef> firstRecords =
        concat(kernel.businessRecords(first, "measures"), kernel.businessRecords(first, "quantityComparisons"));
    List<OntologyRecordRef> secondRecords =
        concat(kernel.businessRecords(second, "measures"), kernel.businessRecords(second, "quantityComparisons"));
    assertThat(firstRecords).isNotEmpty();
    assertThat(secondRecords).isNotEmpty();
    assertThat(ownerAvailable(kernel, inputs, tamperedB, firstRecords.get(0)))
        .as("swapping SOURCE/CURRENT while preserving the endpoint set rejects only binding-1")
        .isFalse();
    assertThat(ownerAvailable(kernel, inputs, tamperedB, secondRecords.get(0)))
        .as("binding-2 remains independent of binding-1 origin drift")
        .isTrue();

    assertThat(kernel.rPublished.sourceMap())
        .as("the R raw/source-map baseline is not rewritten by a B tamper")
        .isEqualTo(kernel.originalRSourceMap);
    assertThat(kernel.rRaw)
        .as("the actual R raw response remains the original validated response")
        .isEqualTo(kernel.rPublished.response().orElseThrow().toJson());
    assertThat(kernel.bPublished.sourceMap())
        .as("the actual B source-map baseline remains unchanged")
        .isEqualTo(originalBMap);
  }

  @Test
  void publisherKeepsBindingRefInNestedMetricDependencies() throws Exception {
    Kernel kernel = kernel();
    List<ObjectNode> metrics = publisherProgramMetrics(kernel.bPublished);
    assertThat(metrics).hasSize(4);

    for (ObjectNode metric : metrics) {
      String bindingKey = bindingKeyForMetric(metric, kernel.bindingKeys());
      JsonNode expectedBinding = kernel.availableBindings().path(bindingKey).path("relationRef");
      assertThat(metric.path("bindingRef")).isEqualTo(expectedBinding);

      ObjectNode dependencies = requiredObject(metric, "dependencies");
      assertThat(dependencies.path("bindingRef"))
          .as("metric dependency closure must retain binding identity")
          .isEqualTo(expectedBinding);
      assertThat(dependencies.path("comparisonRef")).isEqualTo(metric.path("comparisonRef"));
      assertThat(dependencies.path("measureRefs")).isEqualTo(metric.path("measureRefs"));
      assertThat(dependencies.path("ownerRefs")).isEqualTo(metric.path("ownerRefs"));
    }
  }

  @Test
  void rejectedSelectedSourceClosesActualReferenceAndBusinessSuccessors() throws Exception {
    Kernel kernel = kernel();
    OntologyRecordRef relation = kernel.sourceRelationRefs().stream().findFirst().orElse(null);
    assertThat(relation)
        .as("the actual R SOURCE_SELECTION scene must expose a relation")
        .isNotNull();

    OntologyRecordRef selectedSource = selectedSource(kernel, relation);
    JsonNode relationBody = kernel.rRaw.at(relation.path());
    assertThat(relationBody)
        .as("the selected R relation must be present in the actual typed response")
        .isInstanceOf(ObjectNode.class);
    Set<OntologyRecordRef> owners = new LinkedHashSet<>();
    owners.add(recordRef(relationBody.path("fromEntityRef")));
    owners.add(recordRef(relationBody.path("toEntityRef")));
    assertThat(owners)
        .as("the actual R relation must expose two concrete LOCAL owners")
        .hasSize(2);
    assertThat(localCatalogRefs(kernel)).containsAll(owners);
    assertThat(selectedSource.category()).isEqualTo("sourceObservations");
    assertThat(selectedSource.path()).startsWith("/sourceObservations/");
    assertThat(selectedSource).isNotEqualTo(relation);
    assertThat(owners).doesNotContain(selectedSource);
    assertThat(localPublishedValue(kernel, selectedSource))
        .as("the selected-source reference must name an actual LOCAL response record")
        .isInstanceOf(ObjectNode.class);

    String bindingKey = bindingKeyForRelation(kernel, relation);
    List<OntologyRecordRef> dependentBusinessRecords =
        businessRefsForBinding(kernel, bindingKey);
    assertThat(dependentBusinessRecords)
        .as("the actual B binding must expose records dependent on %s", relation)
        .isNotEmpty();
    List<ObjectNode> dependentMetrics = metricsForBinding(kernel, relation);
    assertThat(dependentMetrics)
        .as("the Publisher must expose actual metrics for %s", relation)
        .isNotEmpty();

    OntologyRecordRef independentLocalEntity =
        localCatalogRefs(kernel).stream()
            .filter(reference -> !owners.contains(reference))
            .findFirst()
            .orElse(null);
    assertThat(independentLocalEntity)
        .as("the actual neutral LOCAL fixture must retain an independent entity")
        .isNotNull();

    Object inputs = kernel.catalogInputs();
    assertThat(ownerAvailable(kernel, inputs, kernel.rPublished, relation))
        .as("the actual R relation remains owner-valid before adoption closure")
        .isTrue();
    Set<Object> eligible = new LinkedHashSet<>();
    for (OntologyRecordRef reference : actualRecordRefs(kernel)) {
      if (!selectedSource.equals(reference)) eligible.add(privateRef(reference));
    }
    assertThat(eligible)
        .as("the reviewed eligibility set must exclude the selected observation")
        .doesNotContain(privateRef(selectedSource));
    assertThat(eligible).contains(privateRef(relation));
    for (OntologyRecordRef owner : owners) assertThat(eligible).contains(privateRef(owner));
    for (OntologyRecordRef reference : dependentBusinessRecords) {
      assertThat(eligible).contains(privateRef(reference));
    }

    ObjectNode metric = dependentMetrics.get(0);
    assertThat(programDependenciesAccepted(inputs, metric, eligible))
        .as("the actual metric is accepted before dependency closure")
        .isTrue();
    closeDependencies(inputs, eligible);

    assertThat(eligible)
        .as("rejecting the actual selected source must close its R relation")
        .doesNotContain(privateRef(relation));
    for (OntologyRecordRef reference : dependentBusinessRecords) {
      assertThat(eligible)
          .as("B record must be removed with its actual R relation dependency: %s", reference)
          .doesNotContain(privateRef(reference));
    }
    for (ObjectNode dependentMetric : dependentMetrics) {
      assertThat(programDependenciesAccepted(inputs, dependentMetric, eligible))
          .as("metric must not remain accepted after its actual relation is closed")
          .isFalse();
    }
    assertThat(eligible)
        .as("an independent actual LOCAL entity must remain eligible")
        .contains(privateRef(independentLocalEntity));
  }

  @Test
  void programDependenciesRequireExactPublishedMetricContent() throws Exception {
    Kernel kernel = kernel();
    List<ObjectNode> metrics = publisherProgramMetrics(kernel.bPublished);
    assertThat(metrics)
        .as("the actual neutral Bv2 fixture must expose Publisher metrics")
        .isNotEmpty();
    ObjectNode baseline = metrics.get(0);
    String validationPointer = baseline.path("source").path("validationPointer").asText();
    assertThat(validationPointer)
        .as("the Publisher metric must retain its actual validation pointer")
        .matches("/derivedOntology/metrics/(?:0|[1-9][0-9]*)");
    JsonNode sourceMetric = kernel.bReport.toJson().at(validationPointer);
    assertThat(sourceMetric)
        .as("the Publisher metric pointer must resolve to the actual B validation metric")
        .isInstanceOf(ObjectNode.class);
    for (String field :
        List.of("comparisonRef", "family", "ownerRefs", "operator", "measureRefs", "boundaries", "bindingRef")) {
      assertThat(baseline.path(field))
          .as("Publisher field must come from the actual validation metric: %s", field)
          .isEqualTo(sourceMetric.path(field));
    }

    Object inputs = kernel.catalogInputs();
    Set<Object> accepted = privateMetricRefs(baseline);
    assertThat(accepted).isNotEmpty();
    assertThat(programDependenciesAccepted(inputs, baseline, accepted))
        .as("the actual Publisher metric must pass with its actual accepted refs")
        .isTrue();

    String alternateOperator = alternateMetricText(metrics, baseline, "operator");
    assertThat(alternateOperator)
        .as("the actual Bv2 fixture must provide another legal operator")
        .isNotNull();
    ObjectNode wrongOperator = baseline.deepCopy();
    wrongOperator.put("operator", alternateOperator);
    assertThat(programDependenciesAccepted(inputs, wrongOperator, accepted))
        .as("changing only the operator must reject the metric")
        .isFalse();

    String alternateFamily = alternateFamily(kernel, metrics, baseline);
    assertThat(alternateFamily)
        .as("the actual Bv2 fixture must provide another legal family")
        .isNotNull();
    ObjectNode wrongFamily = baseline.deepCopy();
    wrongFamily.put("family", alternateFamily);
    assertThat(programDependenciesAccepted(inputs, wrongFamily, accepted))
        .as("changing only the family must reject the metric")
        .isFalse();

    JsonNode alternateBoundaries = alternateBoundaries(metrics, baseline);
    assertThat(alternateBoundaries)
        .as("the actual Bv2 fixture must provide another boundary value")
        .isNotNull();
    ObjectNode wrongBoundaries = baseline.deepCopy();
    wrongBoundaries.set("boundaries", alternateBoundaries.deepCopy());
    assertThat(programDependenciesAccepted(inputs, wrongBoundaries, accepted))
        .as("changing only the boundaries must reject the metric")
        .isFalse();

    String alternateProgramId =
        metrics.stream()
            .map(metric -> metric.path("programId").asText())
            .filter(value -> !value.equals(baseline.path("programId").asText()))
            .findFirst()
            .orElse(null);
    assertThat(alternateProgramId)
        .as("the Publisher must expose a distinct actual program ID")
        .isNotNull();
    ObjectNode wrongProgramId = baseline.deepCopy();
    wrongProgramId.put("programId", alternateProgramId);
    assertThat(programDependenciesAccepted(inputs, wrongProgramId, accepted))
        .as("changing only the program ID must reject the metric")
        .isFalse();
  }

  @Test
  void bindingRejectsReferenceSourceMapKeyDriftEvenWhenOriginShaFollows() throws Exception {
    Kernel kernel = kernel();
    OntologyRecordRef relation = kernel.sourceRelationRefs().stream().findFirst().orElse(null);
    assertThat(relation).as("the actual R fixture must expose a relation").isNotNull();
    String bindingKey = bindingKeyForRelation(kernel, relation);
    OntologyRecordRef businessRecord = businessRefsForBinding(kernel, bindingKey).stream().findFirst().orElse(null);
    assertThat(businessRecord)
        .as("the actual B fixture must expose a record for the selected relation")
        .isNotNull();

    Object originalInputs = kernel.catalogInputs();
    assertThat(ownerAvailable(kernel, originalInputs, kernel.bPublished, businessRecord))
        .as("the unmodified actual B binding must be accepted")
        .isTrue();

    ObjectNode originalRMap = kernel.rPublished.sourceMap();
    String actualSourceKey = originalRMap.path("sourceKey").asText();
    assertThat(actualSourceKey)
        .as("the actual R source map must carry a source key")
        .isNotBlank();
    ObjectNode foreignRMap = originalRMap.deepCopy();
    String foreignSourceKey = actualSourceKey + "-foreign";
    foreignRMap.put("sourceKey", foreignSourceKey);
    assertThat(foreignRMap.path("sourceKey")).isNotEqualTo(originalRMap.path("sourceKey"));

    ObjectNode originalBMap = kernel.bPublished.sourceMap();
    ObjectNode tamperedBMap = originalBMap.deepCopy();
    ObjectNode origin =
        requiredObject(
                requiredObject(tamperedBMap, "useFirstReferenceOrigins"), kernel.rOutcome.taskRef())
            .deepCopy();
    assertThat(origin.path("sourceKey").asText()).isEqualTo(kernel.manifest.sourceKey());
    assertThat(origin.path("inputFingerprint").asText())
        .isEqualTo(kernel.rOutcome.inputFingerprint());
    assertThat(origin.path("responseFingerprint").asText())
        .isEqualTo(kernel.rOutcome.responseFingerprint());
    requiredObject(tamperedBMap, "useFirstReferenceOrigins")
        .set(kernel.rOutcome.taskRef(), origin.put("sourceMapSha256", canonicalSha(foreignRMap)));
    assertThat(
            requiredObject(tamperedBMap, "useFirstReferenceOrigins")
                .path(kernel.rOutcome.taskRef())
                .path("sourceMapSha256")
                .asText())
        .isEqualTo(canonicalSha(foreignRMap));

    OntologyUsePublishedOutcome tamperedR =
        tamperedOutcome(kernel.rOutcome, kernel.rPrepared, foreignRMap);
    OntologyUsePublishedOutcome tamperedB =
        tamperedOutcome(kernel.bOutcome, kernel.bPrepared, tamperedBMap);
    Object tamperedInputs = kernel.catalogInputs(tamperedR, tamperedB);
    assertThat(ownerAvailable(kernel, tamperedInputs, tamperedB, businessRecord))
        .as("a B origin whose SHA follows a foreign R map must still be rejected")
        .isFalse();

    assertThat(kernel.rPublished.sourceMap())
        .as("the actual R source-map baseline must remain unchanged")
        .isEqualTo(kernel.originalRSourceMap);
    assertThat(kernel.rRaw)
        .as("the actual R raw response must remain unchanged")
        .isEqualTo(kernel.rPublished.response().orElseThrow().toJson());
    assertThat(kernel.bPublished.sourceMap())
        .as("the actual B source-map baseline must remain unchanged")
        .isEqualTo(originalBMap);
    assertThat(kernel.bRaw)
        .as("the actual B raw response must remain unchanged")
        .isEqualTo(kernel.bPublished.response().orElseThrow().toJson());
  }

  @Test
  void referenceRejectsSourceMapKeyDriftWhileLocalAndBusinessBaselinesRemainIndependent()
      throws Exception {
    Kernel kernel = kernel();
    List<OntologyRecordRef> relations = kernel.sourceRelationRefs();
    List<OntologyRecordRef> details = kernel.sourceDetailRefs();
    assertThat(relations)
        .as("the actual R fixture must expose source relations")
        .isNotEmpty();
    assertThat(details)
        .as("the actual R fixture must expose root detail records")
        .isNotEmpty();

    Object originalInputs = kernel.catalogInputs();
    for (OntologyRecordRef relation : relations) {
      assertThat(ownerAvailable(kernel, originalInputs, kernel.rPublished, relation))
          .as("the unmodified actual R relation is owner-valid: %s", relation)
          .isTrue();
    }
    for (OntologyRecordRef detail : details) {
      assertThat(ownerAvailable(kernel, originalInputs, kernel.rPublished, detail))
          .as("the unmodified actual R root detail is owner-valid: %s", detail)
          .isTrue();
    }

    OntologyRecordRef independentLocal = localCatalogRefs(kernel).stream().findFirst().orElse(null);
    assertThat(independentLocal)
        .as("the actual fixture must retain an independent LOCAL value")
        .isNotNull();
    JsonNode originalLocalValue = localRecordValue(kernel, independentLocal).deepCopy();
    JsonNode originalRelationValue = kernel.rRaw.at(relations.get(0).path()).deepCopy();
    JsonNode originalDetailValue = kernel.rRaw.at(details.get(0).path()).deepCopy();

    ObjectNode originalRMap = kernel.rPublished.sourceMap();
    ObjectNode originalBMap = kernel.bPublished.sourceMap();
    JsonNode originalBRaw = kernel.bPublished.response().orElseThrow().toJson();
    String actualSourceKey = originalRMap.path("sourceKey").asText();
    assertThat(actualSourceKey)
        .as("the actual R source map must carry a source key")
        .isNotBlank();
    ObjectNode foreignRMap = originalRMap.deepCopy();
    foreignRMap.put("sourceKey", actualSourceKey + "-foreign");
    assertThat(foreignRMap.path("sourceKey")).isNotEqualTo(originalRMap.path("sourceKey"));

    OntologyUsePublishedOutcome tamperedR =
        tamperedOutcome(kernel.rOutcome, kernel.rPrepared, foreignRMap);
    Object tamperedInputs = kernel.catalogInputs(tamperedR, kernel.bPublished);
    for (OntologyRecordRef relation : relations) {
      assertThat(ownerAvailable(kernel, tamperedInputs, tamperedR, relation))
          .as("R relation ownership must reject a foreign source-map sourceKey: %s", relation)
          .isFalse();
    }
    for (OntologyRecordRef detail : details) {
      assertThat(ownerAvailable(kernel, tamperedInputs, tamperedR, detail))
          .as("R root detail ownership must reject a foreign source-map sourceKey: %s", detail)
          .isFalse();
    }

    assertThat(kernel.rPublished.sourceMap())
        .as("the actual R source-map baseline remains unchanged")
        .isEqualTo(kernel.originalRSourceMap);
    assertThat(kernel.rRaw)
        .as("the actual R response baseline remains unchanged")
        .isEqualTo(kernel.rPublished.response().orElseThrow().toJson());
    assertThat(kernel.rRaw.at(relations.get(0).path()))
        .as("the actual R relation value remains unchanged")
        .isEqualTo(originalRelationValue);
    assertThat(kernel.rRaw.at(details.get(0).path()))
        .as("the actual R root detail value remains unchanged")
        .isEqualTo(originalDetailValue);
    assertThat(localRecordValue(kernel, independentLocal))
        .as("the independent LOCAL value remains unchanged")
        .isEqualTo(originalLocalValue);
    assertThat(kernel.bPublished.sourceMap())
        .as("the untouched B source-map baseline remains unchanged")
        .isEqualTo(originalBMap);
    assertThat(kernel.bPublished.response().orElseThrow().toJson())
        .as("the untouched B response baseline remains unchanged")
        .isEqualTo(originalBRaw);
  }

  private static synchronized Kernel kernel() throws Exception {
    if (cached != null) return cached;

    Method sourceFixture = declared(OntologyScopedBindingRequestTest.class, "sourceFixture");
    Object referenceFixture = invoke(sourceFixture, null);
    Method prepareBinding =
        OntologyScopedBindingRequestTest.class
            .getDeclaredMethod("prepareBinding", sourceFixture.getReturnType());
    PreparedOntologyUseRequest preparedByRHelper =
        (PreparedOntologyUseRequest) invoke(prepareBinding, null, referenceFixture);

    OntologyUseJobOutcome rOutcome =
        (OntologyUseJobOutcome) accessor(referenceFixture, "outcome");
    PreparedOntologyUseRequest rPrepared =
        (PreparedOntologyUseRequest) accessor(referenceFixture, "prepared");
    ObjectNode rRaw = (ObjectNode) accessor(referenceFixture, "raw");
    OntologyUseValidationReport rReport =
        (OntologyUseValidationReport) accessor(referenceFixture, "report");
    Object referenceCase = accessor(referenceFixture, "reference");
    UseTaskManifest manifest =
        (UseTaskManifest) accessor(referenceCase, "manifest");
    assertThat(preparedByRHelper.packet().task().taskRef())
        .isNotEqualTo(rPrepared.packet().task().taskRef());

    Method actualBindingPrepared =
        declared(OntologyScopedBindingValidationTest.class, "actualBindingPrepared");
    PreparedOntologyUseRequest bPrepared =
        (PreparedOntologyUseRequest) invoke(actualBindingPrepared, null);
    ObjectNode bRaw =
        (ObjectNode)
            invoke(
                declared(
                    OntologyScopedBindingValidationTest.class,
                    "businessV2Response",
                    PreparedOntologyUseRequest.class),
                null,
                bPrepared);
    Object validated =
        invoke(
            declared(
                OntologyScopedBindingValidationTest.class,
                "validate",
                PreparedOntologyUseRequest.class,
                ObjectNode.class),
            null,
            bPrepared,
            bRaw);
    OntologyUseResponse bResponse =
        (OntologyUseResponse) accessor(validated, "response");
    OntologyUseValidationReport bReport =
        (OntologyUseValidationReport) accessor(validated, "report");
    OntologyUseJobOutcome bOutcome =
        new OntologyUseJobOutcome(
            bPrepared.packet().task().taskRef(),
            OntologyUseKind.BUSINESS_BINDING,
            OntologyUseJobOutcome.Status.SUCCEEDED,
            bReport.structureValid(),
            bReport.contractComplete(),
            bResponse,
            bReport.toJson(),
            OntologyUseJobOutcome.preparedSnapshot(bPrepared),
            bPrepared.fingerprint(),
            completionMetadata());

    Object fixture = accessor(referenceCase, "fixture");
    OntologyEvidenceCorpus corpus =
        (OntologyEvidenceCorpus) accessor(fixture, "corpus");
    OntologyUseMaterials materials =
        (OntologyUseMaterials) accessor(fixture, "materials");
    OntologyUsePrerequisites prerequisites =
        (OntologyUsePrerequisites) accessor(referenceCase, "prerequisites");
    List<OntologyUsePublishedOutcome> localPublished =
        localPublished(manifest, corpus, materials, prerequisites);

    cached =
        new Kernel(
            manifest,
            rPrepared,
            rOutcome,
            rReport,
            rRaw,
            OntologyUsePublishedOutcome.from(rOutcome),
            OntologyUsePublishedOutcome.from(rOutcome).sourceMap(),
            bPrepared,
            bOutcome,
            bReport,
            bRaw,
            OntologyUsePublishedOutcome.from(bOutcome),
            localPublished);
    return cached;
  }

  private static SameLocalScenario sameLocalScenario() throws Exception {
    OntologyUseTaskPlannerTest.Fixture fixture = OntologyUseTestFixture.p03();
    UseTaskManifest manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    List<SameLocalSelection> matches = new ArrayList<>();
    List<String> sourceRecipeShapes = new ArrayList<>();
    for (UseTaskManifest.Task task : manifest.tasks()) {
      if (task.kind() != OntologyUseKind.REFERENCE
          || !"SOURCE_SELECTION".equals(task.recipe().path("kindVariant").asText())) {
        continue;
      }
      JsonNode ownerUseNode = task.recipe().path("currentOwnerUseRefs");
      JsonNode candidateNode = task.recipe().path("candidates");
      if (!ownerUseNode.isArray() || !candidateNode.isArray()) {
        sourceRecipeShapes.add(
            task.taskRef() + " owners=" + ownerUseNode + " candidates=" + candidateNode);
        continue;
      }
      List<String> ownerUses = textValues(ownerUseNode);
      List<String> candidateUses = new ArrayList<>();
      for (JsonNode candidate : candidateNode) {
        String candidateUse = candidate.path("candidateUseRef").asText();
        candidateUses.add(candidateUse);
        if (ownerUses.contains(candidateUse)) {
          matches.add(
              new SameLocalSelection(
                  task, candidateUse, candidate.path("candidateKey").asText(), candidateUse));
        }
      }
      sourceRecipeShapes.add(
          task.taskRef() + " owners=" + ownerUses + " candidates=" + candidateUses);
    }
    assertThat(matches)
        .as(
            "actual P03 SOURCE_SELECTION recipes must contain a candidateUseRef in "
                + "currentOwnerUseRefs; recipes=%s",
            sourceRecipeShapes)
        .isNotEmpty();

    SameLocalSelection selected = matches.get(0);
    UseTaskManifest.Task candidateLocal = localTaskForUse(manifest, selected.candidateUse());
    UseTaskManifest.Task ownerLocal = localTaskForUse(manifest, selected.ownerUse());
    assertThat(candidateLocal.taskRef())
        .as("same-LOCAL candidate and current must resolve to one exact LOCAL task")
        .isEqualTo(ownerLocal.taskRef());
    assertThat(candidateLocal.recipe().path("currentUseRef").asText())
        .isEqualTo(ownerLocal.recipe().path("currentUseRef").asText());

    OntologyUsePrerequisites prerequisites =
        expandedSameLocalPrerequisites(fixture, manifest, selected, candidateLocal);
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        new OntologyScopedRelationRequestTest.ReferenceCase(
            fixture, manifest, selected.task(), prerequisites);
    PreparedOntologyUseRequest prepared =
        OntologyScopedRelationRequestTest.prepareScopedRelationUse(reference);
    ObjectNode raw = OntologyScopedReferenceValidationTest.sourceResponse(prepared);

    Method sourceFixture =
        declared(
            OntologyScopedBindingRequestTest.class,
            "sourceFixture",
            OntologyScopedRelationRequestTest.ReferenceCase.class,
            ObjectNode.class);
    Object referenceFixture = invoke(sourceFixture, null, reference, raw);
    PreparedOntologyUseRequest rPrepared =
        (PreparedOntologyUseRequest) accessor(referenceFixture, "prepared");
    OntologyUseJobOutcome rOutcome =
        (OntologyUseJobOutcome) accessor(referenceFixture, "outcome");
    OntologyUseValidationReport rReport =
        (OntologyUseValidationReport) accessor(referenceFixture, "report");
    ObjectNode rRaw = (ObjectNode) accessor(referenceFixture, "raw");
    OntologyUsePublishedOutcome rPublished = OntologyUsePublishedOutcome.from(rOutcome);

    List<UseTaskManifest.Task> matchingBindings =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.BUSINESS_BINDING)
            .filter(
                task ->
                    selected.task().taskRef().equals(task.recipe().path("referenceTaskRef").asText()))
            .filter(
                task -> selected.candidateKey().equals(task.recipe().path("candidateKey").asText()))
            .toList();
    assertThat(matchingBindings)
        .as(
            "actual manifest has exactly one BUSINESS_BINDING for R %s and candidate %s",
            selected.task().taskRef(),
            selected.candidateKey())
        .hasSize(1);
    UseTaskManifest.Task binding = matchingBindings.get(0);
    assertThat(binding.recipe().path("candidateUseRef").asText())
        .as("the actual B candidate must retain the selected same-LOCAL use")
        .isEqualTo(selected.candidateUse());

    @SuppressWarnings("unchecked")
    List<OntologyUsePrerequisites.Snapshot> bindingSnapshots =
        (List<OntologyUsePrerequisites.Snapshot>)
            invoke(
                declared(
                    OntologyScopedBindingRequestTest.class,
                    "bindingSnapshots",
                    sourceFixture.getReturnType(),
                    UseTaskManifest.Task.class),
                null,
                referenceFixture,
                binding);
    OntologyUsePrerequisites bindingPrerequisites =
        OntologyUsePrerequisites.withReferenceEndpointProofs(bindingSnapshots, List.of(rOutcome));
    PreparedOntologyUseRequest bPrepared =
        (PreparedOntologyUseRequest)
            invoke(
                declared(
                    OntologyScopedBindingRequestTest.class,
                    "prepareBinding",
                    OntologyScopedRelationRequestTest.ReferenceCase.class,
                    UseTaskManifest.Task.class,
                    OntologyUsePrerequisites.class,
                    OntologyUseKind.class,
                    String.class),
                null,
                reference,
                binding,
                bindingPrerequisites,
                OntologyUseKind.BUSINESS_BINDING,
                BUSINESS_PROTOCOL);
    List<String> selectedComparisonKeys = new ArrayList<>();
    rPrepared
        .packet()
        .input()
        .path("fixedComparisons")
        .fields()
        .forEachRemaining(
            entry -> {
              if (selected.candidateKey().equals(entry.getValue().path("candidateKey").asText())) {
                selectedComparisonKeys.add(entry.getKey());
              }
            });
    assertThat(selectedComparisonKeys)
        .as("the selected same-LOCAL candidate has one actual R comparison")
        .hasSize(1);
    assertThat(bPrepared.packet().input().path("contextKey").path("comparisonKey").asText())
        .as("the actual B context comparison must match the selected R candidate")
        .isEqualTo(selectedComparisonKeys.get(0));
    ObjectNode bRaw =
        (ObjectNode)
            invoke(
                declared(
                    OntologyScopedBindingValidationTest.class,
                    "businessV2Response",
                    PreparedOntologyUseRequest.class),
                null,
                bPrepared);
    Object validated =
        invoke(
            declared(
                OntologyScopedBindingValidationTest.class,
                "validate",
                PreparedOntologyUseRequest.class,
                ObjectNode.class),
            null,
            bPrepared,
            bRaw);
    OntologyUseResponse bResponse =
        (OntologyUseResponse) accessor(validated, "response");
    OntologyUseValidationReport bReport =
        (OntologyUseValidationReport) accessor(validated, "report");
    OntologyUseJobOutcome bOutcome =
        new OntologyUseJobOutcome(
            bPrepared.packet().task().taskRef(),
            OntologyUseKind.BUSINESS_BINDING,
            OntologyUseJobOutcome.Status.SUCCEEDED,
            bReport.structureValid(),
            bReport.contractComplete(),
            bReport.response().orElse(bResponse),
            bReport.toJson(),
            OntologyUseJobOutcome.preparedSnapshot(bPrepared),
            bPrepared.fingerprint(),
            completionMetadata());
    OntologyUsePublishedOutcome bPublished = OntologyUsePublishedOutcome.from(bOutcome);

    OntologyEvidenceCorpus corpus = fixture.corpus();
    OntologyUseMaterials materials = fixture.materials();
    List<OntologyUsePublishedOutcome> localPublished =
        localPublished(manifest, corpus, materials, prerequisites);
    Kernel kernel =
        new Kernel(
            manifest,
            rPrepared,
            rOutcome,
            rReport,
            rRaw,
            rPublished,
            rPublished.sourceMap(),
            bPrepared,
            bOutcome,
            bReport,
            bRaw,
            bPublished,
            localPublished);
    return new SameLocalScenario(
        kernel,
        candidateLocal,
        selected.candidateUse(),
        selected.ownerUse(),
        selected.candidateKey(),
        reference);
  }

  static OntologyScopedRelationRequestTest.ReferenceCase sameLocalReferenceCase()
      throws Exception {
    return sameLocalScenario().referenceCase();
  }

  private static OntologyUsePrerequisites expandedSameLocalPrerequisites(
      OntologyUseTaskPlannerTest.Fixture fixture,
      UseTaskManifest manifest,
      SameLocalSelection selected,
      UseTaskManifest.Task sameLocal)
      throws Exception {
    Method localPrerequisites =
        declared(
            OntologyScopedRelationRequestTest.class,
            "localPrerequisites",
            OntologyUseTaskPlannerTest.Fixture.class,
            UseTaskManifest.class,
            UseTaskManifest.Task.class,
            String.class,
            boolean.class);
    OntologyUsePrerequisites original =
        (OntologyUsePrerequisites)
            invoke(
                localPrerequisites,
                null,
                fixture,
                manifest,
                selected.task(),
                selected.candidateUse(),
                false);

    Set<String> expandedUses = new LinkedHashSet<>();
    expandedUses.add(selected.ownerUse());
    for (JsonNode candidate : selected.task().recipe().path("candidates")) {
      expandedUses.add(candidate.path("candidateUseRef").asText());
    }
    Method addMultipleConcreteEntities =
        declared(
            OntologyScopedRelationRequestTest.class,
            "addMultipleConcreteEntities",
            ObjectNode.class,
            String.class);
    OntologyRequestFactory factory = new OntologyRequestFactory();
    List<OntologyUsePrerequisites.Snapshot> snapshots = new ArrayList<>();
    int expandedSnapshotCount = 0;
    boolean sameLocalExpanded = false;
    for (OntologyUsePrerequisites.Snapshot snapshot : original.snapshots()) {
      UseTaskManifest.Task localTask = manifest.task(snapshot.taskRef());
      String useRef = localTask.recipe().path("currentUseRef").asText();
      if (!expandedUses.contains(useRef)) {
        snapshots.add(snapshot);
        continue;
      }
      ObjectNode responseJson = snapshot.response().toJson();
      invoke(addMultipleConcreteEntities, null, responseJson, useRef);
      PreparedOntologyUseRequest localPrepared =
          factory.prepareUse(
              manifest,
              localTask.taskRef(),
              fixture.corpus(),
              fixture.materials(),
              OntologyUsePrerequisites.none(),
              OntologyUseTaskPlannerTest.profile(),
              OntologyUseTestFixture.executionIdentity());
      OntologyUseResponse response =
          OntologyUseResponse.parse(
              ImmutableBytes.copyOf(responseJson.toString().getBytes(StandardCharsets.UTF_8)),
              localPrepared.schema());
      snapshots.add(
          new OntologyUsePrerequisites.Snapshot(
              snapshot.taskRef(),
              OntologyUseKind.LOCAL,
              response,
              snapshot.diagnostics(),
              OntologyUsePrerequisites.completeRecordDirectory(
                  snapshot.taskRef(), OntologyUseKind.LOCAL, response.toJson())));
      expandedSnapshotCount++;
      sameLocalExpanded |= localTask.taskRef().equals(sameLocal.taskRef());
    }
    assertThat(expandedSnapshotCount)
        .as(
            "the actual R prerequisites must expose copied LOCAL responses for candidate/current "
                + "uses; same LOCAL=%s expandedUses=%s",
            sameLocal.taskRef(),
            expandedUses)
        .isPositive();
    assertThat(sameLocalExpanded)
        .as("the selected same-LOCAL task must be one of the actual R prerequisites")
        .isTrue();
    return OntologyUsePrerequisites.of(snapshots);
  }

  private static void assertEndpointAliases(
      ObjectNode input,
      ObjectNode projected,
      ObjectNode scene,
      String field,
      UseTaskManifest.Task expectedTask) {
    List<String> aliases = textValues(scene.path(field));
    ObjectNode mapped = requiredObject(projected, field);
    List<String> mappedAliases = new ArrayList<>();
    mapped.fieldNames().forEachRemaining(mappedAliases::add);
    assertThat(mappedAliases).containsExactlyInAnyOrderElementsOf(aliases);
    for (String alias : aliases) {
      assertThat(mapped.path(alias)).isEqualTo(input.path("entityCatalog").path(alias));
      assertThat(recordRef(mapped.path(alias)).taskRef()).isEqualTo(expectedTask.taskRef());
    }
  }

  private static UseTaskManifest.Task localTaskForUse(
      UseTaskManifest manifest, String useRef) {
    List<UseTaskManifest.Task> matches =
        manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .filter(task -> useRef.equals(task.recipe().path("currentUseRef").asText()))
            .toList();
    assertThat(matches).as("exact LOCAL task for use " + useRef).hasSize(1);
    return matches.get(0);
  }

  private static List<String> textValues(JsonNode values) {
    assertThat(values).isInstanceOf(com.fasterxml.jackson.databind.node.ArrayNode.class);
    List<String> result = new ArrayList<>();
    values.forEach(value -> {
      assertThat(value.isTextual()).isTrue();
      result.add(value.asText());
    });
    return result;
  }

  private static List<OntologyUsePublishedOutcome> localPublished(
      UseTaskManifest manifest,
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      OntologyUsePrerequisites prerequisites) {
    OntologyRequestFactory factory = new OntologyRequestFactory();
    List<OntologyUsePublishedOutcome> result = new ArrayList<>();
    for (OntologyUsePrerequisites.Snapshot snapshot : prerequisites.snapshots()) {
      PreparedOntologyUseRequest prepared =
          factory.prepareUse(
              manifest,
              snapshot.taskRef(),
              corpus,
              materials,
              OntologyUsePrerequisites.none(),
              OntologyUseTaskPlannerTest.profile(),
              OntologyUseTestFixture.executionIdentity());
      OntologyUseResponse response = snapshot.response();
      OntologyUseValidationReport report =
          new OntologyResultValidator().validate(prepared, response.canonicalJson());
      assertThat(report.structureValid())
          .as("actual neutral LOCAL prerequisite remains valid: %s", snapshot.taskRef())
          .isTrue();
      OntologyUseJobOutcome outcome =
          new OntologyUseJobOutcome(
              snapshot.taskRef(),
              OntologyUseKind.LOCAL,
              OntologyUseJobOutcome.Status.SUCCEEDED,
              report.structureValid(),
              report.contractComplete(),
              report.response().orElse(response),
              report.toJson(),
              OntologyUseJobOutcome.preparedSnapshot(prepared),
              prepared.fingerprint(),
              completionMetadata());
      result.add(OntologyUsePublishedOutcome.from(outcome));
    }
    return List.copyOf(result);
  }

  private static Object catalogInputs(Kernel kernel) throws Exception {
    return kernel.catalogInputs(kernel.rPublished, kernel.bPublished);
  }

  private static boolean ownerAvailable(
      Kernel kernel, Object inputs, OntologyUsePublishedOutcome outcome, OntologyRecordRef reference)
      throws Exception {
    Class<?> consumer = Class.forName(CONSUMER);
    Class<?> inputsType = nested(consumer, "CatalogInputs");
    Class<?> recordType = nested(consumer, "Record");
    Method method = consumer.getDeclaredMethod("fixedOwnerAvailable", inputsType, recordType);
    method.setAccessible(true);
    Object privateOutcome = privateOutcome(outcome);
    Object privateRef = privateRef(reference);
    JsonNode value = outcome.response().orElseThrow().toJson().at(reference.path());
    assertThat(value).as("actual record value for %s", reference).isInstanceOf(ObjectNode.class);
    Constructor<?> recordConstructor =
        recordType.getDeclaredConstructor(nested(consumer, "Ref"), ObjectNode.class, nested(consumer, "Outcome"));
    recordConstructor.setAccessible(true);
    Object record = recordConstructor.newInstance(privateRef, value.deepCopy(), privateOutcome);
    return (Boolean) method.invoke(null, inputs, record);
  }

  private static Object privateOutcome(OntologyUsePublishedOutcome outcome) throws Exception {
    Class<?> consumer = Class.forName(CONSUMER);
    Class<?> type = nested(consumer, "Outcome");
    Constructor<?> constructor = type.getDeclaredConstructor(OntologyUsePublishedOutcome.class);
    constructor.setAccessible(true);
    return constructor.newInstance(outcome);
  }

  private static Object privateRef(OntologyRecordRef reference) throws Exception {
    Class<?> consumer = Class.forName(CONSUMER);
    Class<?> type = nested(consumer, "Ref");
    Constructor<?> constructor = type.getDeclaredConstructor(String.class, String.class, String.class);
    constructor.setAccessible(true);
    return constructor.newInstance(reference.taskRef(), reference.category(), reference.path());
  }

  private static Object newCatalogInputs(
      Kernel kernel, OntologyUsePublishedOutcome rOutcome, OntologyUsePublishedOutcome bOutcome)
      throws Exception {
    return newCatalogInputs(kernel, rOutcome, bOutcome, kernel.manifest);
  }

  private static Object newCatalogInputs(
      Kernel kernel, OntologyUsePublishedOutcome rOutcome, OntologyUsePublishedOutcome bOutcome,
      UseTaskManifest manifest) throws Exception {
    Class<?> consumer = Class.forName(CONSUMER);
    Class<?> inputsType = nested(consumer, "CatalogInputs");
    Class<?> outcomeType = nested(consumer, "Outcome");
    Class<?> recordType = nested(consumer, "Record");
    Class<?> refType = nested(consumer, "Ref");

    List<OntologyUsePublishedOutcome> published = new ArrayList<>(kernel.localPublished);
    published.add(rOutcome);
    published.add(bOutcome);
    Map<String, Object> outcomes = new TreeMap<>();
    Map<Object, Object> records = new LinkedHashMap<>();
    Constructor<?> outcomeConstructor =
        outcomeType.getDeclaredConstructor(OntologyUsePublishedOutcome.class);
    Constructor<?> refConstructor =
        refType.getDeclaredConstructor(String.class, String.class, String.class);
    Constructor<?> recordConstructor =
        recordType.getDeclaredConstructor(refType, ObjectNode.class, outcomeType);
    outcomeConstructor.setAccessible(true);
    refConstructor.setAccessible(true);
    recordConstructor.setAccessible(true);

    for (OntologyUsePublishedOutcome publishedOutcome : published) {
      Object privateOutcome = outcomeConstructor.newInstance(publishedOutcome);
      outcomes.put(publishedOutcome.taskRef(), privateOutcome);
      for (OntologyRecordRef reference : validReferences(publishedOutcome.validation())) {
        JsonNode value = publishedOutcome.response().orElseThrow().toJson().at(reference.path());
        assertThat(value).as("actual published record %s", reference).isInstanceOf(ObjectNode.class);
        Object privateRef =
            refConstructor.newInstance(reference.taskRef(), reference.category(), reference.path());
        records.put(
            privateRef,
            recordConstructor.newInstance(privateRef, value.deepCopy(), privateOutcome));
      }
    }

    Constructor<?> inputsConstructor = inputsType.getDeclaredConstructors()[0];
    inputsConstructor.setAccessible(true);
    return inputsConstructor.newInstance(
        null,
        manifest,
        outcomes,
        records,
        Map.of(),
        Map.of(),
        ZERO_SHA,
        ZERO_SHA,
        ZERO_SHA);
  }

  private static List<OntologyRecordRef> validReferences(ObjectNode validation) {
    List<OntologyRecordRef> result = new ArrayList<>();
    for (JsonNode value : validation.path("validReferenceCatalog")) {
      result.add(recordRef(value));
    }
    return result;
  }

  private static OntologyRecordRef recordRef(JsonNode value) {
    return new OntologyRecordRef(
        value.path("taskRef").asText(),
        value.path("category").asText(),
        value.path("path").asText());
  }

  private static ObjectNode requiredObject(JsonNode parent, String field) {
    JsonNode value = parent.path(field);
    assertThat(value).as("required object %s", field).isInstanceOf(ObjectNode.class);
    return (ObjectNode) value;
  }

  private static Set<OntologyRecordRef> localCatalogRefs(Kernel kernel) {
    Set<OntologyRecordRef> result = new LinkedHashSet<>();
    for (OntologyUsePublishedOutcome outcome : kernel.localPublished) {
      for (OntologyRecordRef reference : validReferences(outcome.validation())) {
        if ("entities".equals(reference.category())) result.add(reference);
      }
    }
    return result;
  }

  private static JsonNode localRecordValue(Kernel kernel, OntologyRecordRef reference) {
    for (OntologyUsePublishedOutcome outcome : kernel.localPublished) {
      if (!outcome.taskRef().equals(reference.taskRef())) continue;
      return outcome.response().orElseThrow().toJson().at(reference.path());
    }
    throw new AssertionError("LOCAL record is absent: " + reference);
  }

  private static List<OntologyRecordRef> concat(
      List<OntologyRecordRef> first, List<OntologyRecordRef> second) {
    List<OntologyRecordRef> result = new ArrayList<>(first);
    result.addAll(second);
    return result;
  }

  private static List<ObjectNode> publisherProgramMetrics(OntologyUsePublishedOutcome outcome)
      throws Exception {
    Method method =
        OntologyCatalogPublisher.class.getDeclaredMethod(
            "programMetrics", OntologyUsePublishedOutcome.class);
    method.setAccessible(true);
    @SuppressWarnings("unchecked")
    List<ObjectNode> result = (List<ObjectNode>) method.invoke(null, outcome);
    return result;
  }

  private static String bindingKeyForMetric(ObjectNode metric, List<String> bindingKeys) {
    String path = metric.path("comparisonRef").path("path").asText();
    return bindingKeys.stream()
        .filter(key -> path.contains("/bindingResults/" + pointerToken(key) + "/"))
        .findFirst()
        .orElseThrow(() -> new AssertionError("metric is not nested under a B binding: " + path));
  }

  private static List<OntologyRecordRef> ownerRefs(Kernel kernel, String bindingKey) {
    List<OntologyRecordRef> result = new ArrayList<>();
    requiredObject(kernel.availableBindings().path(bindingKey), "owners")
        .elements()
        .forEachRemaining(value -> result.add(recordRef(value)));
    return result;
  }

  private static List<OntologyRecordRef> recordRefs(JsonNode values) {
    List<OntologyRecordRef> result = new ArrayList<>();
    values.elements().forEachRemaining(value -> result.add(recordRef(value)));
    return result;
  }

  private static OntologyRecordRef selectedSource(Kernel kernel, OntologyRecordRef relation) {
    List<String> tokens = OntologyRecordRef.pointerTokens(relation.path());
    assertThat(tokens)
        .as("the actual R relation must be nested under one source scene")
        .hasSizeGreaterThan(1);
    ObjectNode scenes = requiredObject(kernel.rPublished.sourceMap(), "useFirstEndpointCatalog");
    JsonNode scene = scenes.path(tokens.get(1));
    assertThat(scene).as("the actual R scene must have an endpoint projection").isInstanceOf(ObjectNode.class);
    JsonNode selected = scene.path("selectedSource");
    assertThat(selected)
        .as("the actual R scene must carry its selected-source reference")
        .isInstanceOf(ObjectNode.class);
    assertThat(selected.path("taskRef").asText()).isNotBlank();
    assertThat(selected.path("category").asText()).isNotBlank();
    assertThat(selected.path("path").asText()).isNotBlank();
    return recordRef(selected);
  }

  private static JsonNode localPublishedValue(Kernel kernel, OntologyRecordRef reference) {
    for (OntologyUsePublishedOutcome outcome : kernel.localPublished) {
      if (!outcome.taskRef().equals(reference.taskRef())) continue;
      return outcome.response().orElseThrow().toJson().at(reference.path());
    }
    throw new AssertionError("actual LOCAL selected-source task is absent: " + reference);
  }

  private static Set<OntologyRecordRef> actualRecordRefs(Kernel kernel) {
    Set<OntologyRecordRef> result = new LinkedHashSet<>();
    for (OntologyUsePublishedOutcome outcome : kernel.localPublished) {
      result.addAll(validReferences(outcome.validation()));
    }
    for (OntologyRecordRef reference : validReferences(kernel.rPublished.validation())) {
      if (!"entities".equals(reference.category())) result.add(reference);
    }
    for (OntologyRecordRef reference : validReferences(kernel.bPublished.validation())) {
      if (!"entities".equals(reference.category())) result.add(reference);
    }
    return result;
  }

  private static List<OntologyRecordRef> businessRefsForBinding(Kernel kernel, String bindingKey) {
    String prefix = "/bindingResults/" + pointerToken(bindingKey) + "/";
    return kernel.bReport.validReferences().stream()
        .filter(reference -> !"entities".equals(reference.category()))
        .filter(reference -> reference.path().startsWith(prefix))
        .sorted(Comparator.comparing(OntologyRecordRef::path))
        .toList();
  }

  private static List<ObjectNode> metricsForBinding(
      Kernel kernel, OntologyRecordRef relation) throws Exception {
    List<ObjectNode> result = new ArrayList<>();
    JsonNode binding = relation.toJson();
    for (ObjectNode metric : publisherProgramMetrics(kernel.bPublished)) {
      if (binding.equals(metric.path("bindingRef"))) result.add(metric);
    }
    return result;
  }

  private static String bindingKeyForRelation(Kernel kernel, OntologyRecordRef relation) {
    List<String> matches = new ArrayList<>();
    for (String bindingKey : kernel.bindingKeys()) {
      if (relation.toJson().equals(kernel.availableBindings().path(bindingKey).path("relationRef"))) {
        matches.add(bindingKey);
      }
    }
    assertThat(matches)
        .as("the actual B source map must bind one key to the selected R relation")
        .hasSize(1);
    return matches.get(0);
  }

  private static void closeDependencies(Object inputs, Set<Object> eligible) throws Exception {
    Class<?> consumer = Class.forName(CONSUMER);
    Class<?> inputsType = nested(consumer, "CatalogInputs");
    Class<?> overlayType = nested(consumer, "Overlay");
    Constructor<?> constructor = overlayType.getDeclaredConstructor();
    constructor.setAccessible(true);
    Object overlay = constructor.newInstance();
    Method method =
        consumer.getDeclaredMethod("closeDependencies", inputsType, Set.class, overlayType);
    method.setAccessible(true);
    method.invoke(null, inputs, eligible, overlay);
  }

  private static boolean programDependenciesAccepted(
      Object inputs, ObjectNode metric, Set<Object> accepted) throws Exception {
    Class<?> consumer = Class.forName(CONSUMER);
    Class<?> inputsType = nested(consumer, "CatalogInputs");
    Method method =
        consumer.getDeclaredMethod("programDependenciesAccepted", inputsType, ObjectNode.class, Set.class);
    method.setAccessible(true);
    return (Boolean) method.invoke(null, inputs, metric, accepted);
  }

  private static Set<OntologyRecordRef> metricRefs(ObjectNode metric) {
    Set<OntologyRecordRef> result = new LinkedHashSet<>();
    for (String field : List.of("bindingRef", "comparisonRef")) {
      JsonNode value = metric.path(field);
      if (value.isObject()) result.add(recordRef(value));
    }
    for (String field : List.of("measureRefs", "ownerRefs")) {
      JsonNode values = metric.path(field);
      if (values.isArray()) result.addAll(recordRefs(values));
    }
    return result;
  }

  private static Set<Object> privateMetricRefs(ObjectNode metric) throws Exception {
    Set<Object> result = new LinkedHashSet<>();
    for (OntologyRecordRef reference : metricRefs(metric)) result.add(privateRef(reference));
    return result;
  }

  private static String alternateMetricText(
      List<ObjectNode> metrics, ObjectNode baseline, String field) {
    String current = baseline.path(field).asText();
    return metrics.stream()
        .map(metric -> metric.path(field).asText())
        .filter(value -> !value.isBlank() && !value.equals(current))
        .findFirst()
        .orElse(null);
  }

  private static String alternateFamily(
      Kernel kernel, List<ObjectNode> metrics, ObjectNode baseline) {
    String alternate = alternateMetricText(metrics, baseline, "family");
    if (alternate != null) return alternate;
    String current = baseline.path("family").asText();
    JsonNode bindingResults = kernel.bRaw.path("bindingResults");
    if (!bindingResults.isObject()) return null;
    var bindings = bindingResults.fields();
    while (bindings.hasNext()) {
      JsonNode families = bindings.next().getValue().path("quantityFamilies");
      if (!families.isObject()) continue;
      var fields = families.fieldNames();
      while (fields.hasNext()) {
        String family = fields.next();
        if (!family.equals(current)) return family;
      }
    }
    return null;
  }

  private static JsonNode alternateBoundaries(
      List<ObjectNode> metrics, ObjectNode baseline) {
    JsonNode current = baseline.path("boundaries");
    for (ObjectNode metric : metrics) {
      JsonNode candidate = metric.path("boundaries");
      if (!candidate.equals(current)) return candidate.deepCopy();
    }
    if (!(current instanceof ObjectNode object)) return null;
    List<Map.Entry<String, JsonNode>> entries = new ArrayList<>();
    object.fields().forEachRemaining(entries::add);
    for (int first = 0; first < entries.size(); first++) {
      for (int second = 0; second < entries.size(); second++) {
        if (first == second || entries.get(first).getValue().equals(entries.get(second).getValue())) continue;
        ObjectNode changed = object.deepCopy();
        changed.set(entries.get(first).getKey(), entries.get(second).getValue().deepCopy());
        if (!changed.equals(object)) return changed;
      }
    }
    return null;
  }

  private static Set<String> relationSet(ObjectNode sourceMap) {
    Set<String> result = new LinkedHashSet<>();
    requiredObject(sourceMap, "availableBindings")
        .elements()
        .forEachRemaining(value -> result.add(value.path("relationRef").toString()));
    return result;
  }

  private static void assertActualReferenceOrigin(Kernel kernel) {
    ObjectNode origin =
        requiredObject(
                requiredObject(kernel.bPublished.sourceMap(), "useFirstReferenceOrigins"),
                kernel.rOutcome.taskRef())
            .deepCopy();
    assertThat(origin.path("sourceKey")).isEqualTo(kernel.rPublished.sourceMap().path("sourceKey"));
    assertThat(origin.path("inputFingerprint").asText())
        .isEqualTo(kernel.rOutcome.inputFingerprint());
    assertThat(origin.path("responseFingerprint").asText())
        .isEqualTo(kernel.rOutcome.responseFingerprint());
    assertThat(origin.path("sourceMapSha256").asText())
        .isEqualTo(canonicalSha(kernel.rPublished.sourceMap()));
  }

  private static String canonicalSha(JsonNode value) {
    return OntologyUseJobOutcome.sha(
        new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray());
  }

  private static Mutation mutateOneSourceEndpoint(Kernel kernel) {
    ObjectNode sourceMap = kernel.rPublished.sourceMap();
    ObjectNode scenes = requiredObject(sourceMap, "useFirstEndpointCatalog");
    String sceneKey =
        kernel.bPrepared.packet().input().path("contextKey").path("comparisonKey").asText();
    ObjectNode scene = requiredObject(scenes, sceneKey);
    ObjectNode originalScene = scene.deepCopy();
    ObjectNode catalog = requiredObject(sourceMap, "useFirstEntityCatalog");
    ObjectNode originalCatalog = catalog.deepCopy();
    List<OntologyRecordRef> relations = kernel.sourceRelationRefs();
    assertThat(relations)
        .as("the actual R fixture must expose exactly two scene bindings")
        .hasSize(2);

    Map<String, Set<OntologyRecordRef>> relationUsersByAlias = new LinkedHashMap<>();
    List<String> bindingDescriptions = new ArrayList<>();
    for (OntologyRecordRef relation : relations) {
      String bindingPath =
          relation.path().substring(0, relation.path().length() - "/relation".length());
      JsonNode bindingValue = kernel.rRaw.at(bindingPath);
      assertThat(bindingValue)
          .as("actual R binding for %s", relation)
          .isInstanceOf(ObjectNode.class);
      ObjectNode binding = (ObjectNode) bindingValue;
      String sourceKey = binding.path("sourceEntityKey").asText();
      String currentKey = binding.path("currentEntityKey").asText();
      assertThat(sourceKey)
          .as("actual R binding source alias for %s", relation)
          .isNotBlank();
      assertThat(currentKey)
          .as("actual R binding current alias for %s", relation)
          .isNotBlank();
      bindingDescriptions.add(relation.path() + "=[" + sourceKey + ", " + currentKey + "]");
      relationUsersByAlias
          .computeIfAbsent(sourceKey, ignored -> new LinkedHashSet<>())
          .add(relation);
      relationUsersByAlias
          .computeIfAbsent(currentKey, ignored -> new LinkedHashSet<>())
          .add(relation);
    }

    Set<String> sceneAliases = new LinkedHashSet<>();
    for (String field : List.of("candidateDefinitions", "currentDefinitions")) {
      ObjectNode members = requiredObject(scene, field);
      members.fieldNames().forEachRemaining(sceneAliases::add);
    }

    List<OntologyRecordRef> details = kernel.sourceDetailRefs();
    List<String> detailDescriptions = details.stream().map(OntologyRecordRef::path).toList();
    String targetKey = null;
    OntologyRecordRef affectedDetail = null;
    SceneMembership unaffectedScene = null;
    for (OntologyRecordRef detail : details) {
      List<String> tokens = OntologyRecordRef.pointerTokens(detail.path());
      String alias = tokens.get(1);
      Set<OntologyRecordRef> users = relationUsersByAlias.get(alias);
      if (!sceneAliases.contains(alias) || users == null || users.size() != 1) continue;
      SceneMembership candidate =
          secondSceneMembership(scenes, sceneKey, alias, catalog.path(alias));
      if (candidate == null) continue;
      targetKey = alias;
      affectedDetail = detail;
      unaffectedScene = candidate;
      break;
    }
    assertThat(targetKey)
        .as(
            "actual R fixture must identify a root detail with an unaffected second scene "
                + "membership; bindings=%s details=%s scenes=%s",
            bindingDescriptions,
            detailDescriptions,
            sceneKeys(scenes))
        .isNotNull();
    assertThat(affectedDetail)
        .as("selected target alias must retain its actual entityDetails record")
        .isNotNull();
    assertThat(unaffectedScene).isNotNull();
    assertThat(sceneAliases)
        .as("selected target alias must be present in the actual scene")
        .contains(targetKey);
    assertThat(relationUsersByAlias.get(targetKey))
        .as("selected target alias must be used by exactly one of the two actual R bindings")
        .hasSize(1);

    OntologyRecordRef originalLocalRef = detailOwner(kernel, affectedDetail);
    assertThat(catalog.path(targetKey))
        .as("selected target alias must have an actual catalog record")
        .isEqualTo(originalLocalRef.toJson());
    Set<OntologyRecordRef> localRefs = localCatalogRefs(kernel);
    assertThat(localRefs)
        .as("selected target alias must point to an existing LOCAL entity record")
        .contains(originalLocalRef);
    assertThat(isConcreteLocalRecord(kernel, originalLocalRef))
        .as("selected target alias must point to a concrete LOCAL record")
        .isTrue();

    JsonNode alternate = null;
    OntologyRecordRef alternateRef = null;
    for (JsonNode value : catalog) {
      OntologyRecordRef candidate = recordRef(value);
      if (!candidate.equals(originalLocalRef)
          && localRefs.contains(candidate)
          && isConcreteLocalRecord(kernel, candidate)) {
        alternate = value;
        alternateRef = candidate;
        break;
      }
    }
    assertThat(alternate)
        .as("the actual fixture supplies a different concrete LOCAL catalog record")
        .isNotNull();
    assertThat(alternateRef).isNotNull().isNotEqualTo(originalLocalRef);
    assertThat(localRefs).contains(alternateRef);
    assertThat(isConcreteLocalRecord(kernel, alternateRef)).isTrue();

    String changedField = null;
    for (String field : List.of("candidateDefinitions", "currentDefinitions")) {
      ObjectNode members = requiredObject(scene, field);
      if (members.has(targetKey)) {
        members.set(targetKey, alternate.deepCopy());
        changedField = field;
        break;
      }
    }
    assertThat(changedField)
        .as("selected target alias must have one mutable candidate/current scene value")
        .isNotNull();
    assertThat(requiredObject(sourceMap, "useFirstEntityCatalog"))
        .as("the entity catalog remains the unmutated set of actual LOCAL references")
        .isEqualTo(originalCatalog);
    String selectedChangedField = changedField;
    String selectedTargetKey = targetKey;
    for (String field : List.of("candidateDefinitions", "currentDefinitions")) {
      ObjectNode before = requiredObject(originalScene, field);
      ObjectNode after = requiredObject(scene, field);
      before.fields()
          .forEachRemaining(
              entry -> {
                if (field.equals(selectedChangedField)
                    && entry.getKey().equals(selectedTargetKey)) return;
                assertThat(after.path(entry.getKey()))
                    .as(
                        "all other scene aliases remain unchanged: %s/%s",
                        field,
                        entry.getKey())
                    .isEqualTo(entry.getValue());
              });
    }

    OntologyRecordRef affectedRelation = relationUsersByAlias.get(targetKey).iterator().next();
    OntologyRecordRef siblingRelation =
        relations.stream()
            .filter(relation -> !relation.equals(affectedRelation))
            .findFirst()
            .orElse(null);
    assertThat(siblingRelation)
        .as("the second actual R binding remains available as the untouched sibling")
        .isNotNull();
    assertThat(unaffectedScene.sceneKey()).isNotEqualTo(sceneKey);
    assertThat(changedField).isNotNull();
    return new Mutation(
        sourceMap,
        affectedRelation,
        siblingRelation,
        affectedDetail,
        alternateRef,
        targetKey,
        sceneKey,
        changedField,
        unaffectedScene);
  }

  private static SceneMembership secondSceneMembership(
      ObjectNode scenes, String changedSceneKey, String alias, JsonNode expectedCatalogValue) {
    var entries = scenes.fields();
    while (entries.hasNext()) {
      Map.Entry<String, JsonNode> entry = entries.next();
      if (entry.getKey().equals(changedSceneKey)) continue;
      ObjectNode scene = requiredObject(scenes, entry.getKey());
      for (String field : List.of("candidateDefinitions", "currentDefinitions")) {
        ObjectNode members = requiredObject(scene, field);
        if (members.has(alias) && expectedCatalogValue.equals(members.path(alias))) {
          return new SceneMembership(entry.getKey(), field);
        }
      }
    }
    return null;
  }

  private static List<String> sceneKeys(ObjectNode scenes) {
    List<String> result = new ArrayList<>();
    scenes.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static OntologyRecordRef detailOwner(Kernel kernel, OntologyRecordRef detail) {
    String key = OntologyRecordRef.pointerTokens(detail.path()).get(1);
    return recordRef(requiredObject(kernel.rPublished.sourceMap(), "useFirstEntityCatalog").path(key));
  }

  private static boolean isConcreteLocalRecord(Kernel kernel, OntologyRecordRef reference) {
    JsonNode value = localRecordValue(kernel, reference);
    return "BUSINESS_ENTITY".equals(value.path("modelingKind").asText())
        || "SUBTYPE".equals(value.path("modelingKind").asText());
  }

  private static OntologyUsePublishedOutcome tamperedOutcome(
      OntologyUseJobOutcome outcome, PreparedOntologyUseRequest prepared, ObjectNode sourceMap) {
    PreparedUse packet =
        new PreparedUse(
            prepared.packet().task(),
            prepared.packet().input(),
            sourceMap,
            prepared.packet().organizationReceipt());
    PreparedOntologyUseRequest tamperedPrepared =
        new PreparedOntologyUseRequest(
            packet,
            prepared.request(),
            prepared.fingerprint(),
            prepared.schema(),
            prepared.measurements(),
            prepared.executionIdentity());
    OntologyUseJobOutcome tampered =
        new OntologyUseJobOutcome(
            outcome.taskRef(),
            outcome.kind(),
            outcome.status(),
            outcome.structureValid(),
            outcome.contractComplete(),
            outcome.response().orElseThrow(),
            outcome.validation(),
            OntologyUseJobOutcome.preparedSnapshot(tamperedPrepared),
            outcome.inputFingerprint(),
            outcome.completeMetadata());
    return OntologyUsePublishedOutcome.from(tampered);
  }

  private static Class<?> nested(Class<?> owner, String simpleName) {
    for (Class<?> nested : owner.getDeclaredClasses()) {
      if (nested.getSimpleName().equals(simpleName)) return nested;
    }
    throw new AssertionError("missing private nested type: " + owner.getName() + "$" + simpleName);
  }

  private static Method declared(Class<?> owner, String name, Class<?>... parameterTypes)
      throws NoSuchMethodException {
    Method method = owner.getDeclaredMethod(name, parameterTypes);
    method.setAccessible(true);
    return method;
  }

  private static Object accessor(Object value, String name) throws Exception {
    return invoke(declared(value.getClass(), name), value);
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    method.setAccessible(true);
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("reflective fixture helper failed: " + method, cause);
    }
  }

  private static String pointerToken(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static ObjectNode completionMetadata() {
    ObjectNode runtime =
        JSON.createObjectNode()
            .put("upstreamProvider", "fixture")
            .put("model", "fixture-model")
            .put("reasoningEffort", "xhigh")
            .put("sandbox", "fixture");
    ObjectNode metadata =
        JSON.createObjectNode()
            .put("providerBindingKey", "fixture-provider")
            .put("quotaScope", "fixture-quota")
            .put("phase", "ontologyEntryPair");
    metadata.set("expectedRuntimeIdentity", runtime);
    metadata.set("returnedRuntimeIdentity", runtime.deepCopy());
    metadata.put("requestStarted", true);
    metadata.put("requestEnded", true);
    metadata.put("rawCaptureStatus", "COMPLETE");
    metadata.putNull("requestedServiceTier");
    metadata.putNull("serviceTier");
    metadata.put("reused", false);
    return metadata;
  }

  private record Mutation(
      ObjectNode sourceMap,
      OntologyRecordRef affectedRelation,
      OntologyRecordRef siblingRelation,
      OntologyRecordRef affectedDetail,
      OntologyRecordRef alternateLocalRef,
      String targetAlias,
      String sceneKey,
      String changedField,
      SceneMembership unaffectedScene) {}

  private record SameLocalSelection(
      UseTaskManifest.Task task, String candidateUse, String candidateKey, String ownerUse) {}

  private record SameLocalScenario(
      Kernel kernel,
      UseTaskManifest.Task localTask,
      String candidateUse,
      String ownerUse,
      String candidateKey,
      OntologyScopedRelationRequestTest.ReferenceCase referenceCase) {}

  private record SceneMembership(String sceneKey, String field) {}

  private record Kernel(
      UseTaskManifest manifest,
      PreparedOntologyUseRequest rPrepared,
      OntologyUseJobOutcome rOutcome,
      OntologyUseValidationReport rReport,
      ObjectNode rRaw,
      OntologyUsePublishedOutcome rPublished,
      ObjectNode originalRSourceMap,
      PreparedOntologyUseRequest bPrepared,
      OntologyUseJobOutcome bOutcome,
      OntologyUseValidationReport bReport,
      ObjectNode bRaw,
      OntologyUsePublishedOutcome bPublished,
      List<OntologyUsePublishedOutcome> localPublished) {
    private Kernel {
      localPublished = List.copyOf(localPublished);
    }

    ObjectNode availableBindings() {
      return requiredObject(bPublished.sourceMap(), "availableBindings");
    }

    List<String> bindingKeys() {
      List<String> result = new ArrayList<>();
      availableBindings().fieldNames().forEachRemaining(result::add);
      result.sort(Comparator.naturalOrder());
      return result;
    }

    List<OntologyRecordRef> sourceRelationRefs() {
      String scene = bPrepared.packet().input().path("contextKey").path("comparisonKey").asText();
      String prefix = "/comparisons/" + pointerToken(scene) + "/bindings/";
      return rReport.validReferences().stream()
          .filter(reference -> "relations".equals(reference.category()))
          .filter(reference -> reference.path().startsWith(prefix))
          .filter(reference -> reference.path().endsWith("/relation"))
          .sorted(Comparator.comparing(OntologyRecordRef::path))
          .toList();
    }

    List<OntologyRecordRef> sourceDetailRefs() {
      return rReport.validReferences().stream()
          .filter(reference -> OntologyRecordRef.pointerTokens(reference.path()).size() >= 3)
          .filter(reference -> "entityDetails".equals(OntologyRecordRef.pointerTokens(reference.path()).get(0)))
          .sorted(Comparator.comparing(OntologyRecordRef::path))
          .toList();
    }

    List<OntologyRecordRef> businessRecords(String bindingKey, String category) {
      String prefix = "/bindingResults/" + pointerToken(bindingKey) + "/";
      return bReport.validReferences().stream()
          .filter(reference -> category.equals(reference.category()))
          .filter(reference -> reference.path().startsWith(prefix))
          .sorted(Comparator.comparing(OntologyRecordRef::path))
          .toList();
    }

    Object catalogInputs() throws Exception {
      return newCatalogInputs(this, rPublished, bPublished);
    }

    Object catalogInputs(
        OntologyUsePublishedOutcome rOutcome, OntologyUsePublishedOutcome bOutcome)
        throws Exception {
      return newCatalogInputs(this, rOutcome, bOutcome);
    }
  }
}
