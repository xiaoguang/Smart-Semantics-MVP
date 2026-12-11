package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** P03's package-private construction of the frozen use task graph. */
final class OntologyUseTaskPlanner {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final BigInteger MAX_SAFE_INTEGER = BigInteger.valueOf(9_007_199_254_740_991L);

  private OntologyUseTaskPlanner() {}

  static UseTaskManifest plan(
      OntologyEvidenceCorpus corpus, OntologyUseMaterials materials, OntologyProfile profile) {
    Objects.requireNonNull(corpus, "corpus");
    Objects.requireNonNull(materials, "materials");
    Objects.requireNonNull(profile, "profile");
    if (!corpus.sourceKey().equals(materials.sourceKey())) {
      throw new IllegalArgumentException("use materials source basis does not match evidence corpus");
    }

    Index index = Index.from(corpus, materials);
    OntologyTaskManifest oldManifest = OntologyTaskPlanner.plan(corpus, profile);
    String materialFingerprint = materialFingerprint(materials);
    String oldManifestFingerprint = UseTaskManifest.sha256(CODEC.encodeCanonical(oldManifest.toJson()));

    List<TaskDraft> drafts = new ArrayList<>();
    Map<String, TaskDraft> localsByUse = new LinkedHashMap<>();
    for (Use use : index.rootUses()) {
      SourceScope scope = index.localScope(use);
      ObjectNode recipe = JSON.objectNode();
      recipe.put("kindVariant", "ROOT_USE");
      recipe.put("rootRole", use.role());
      recipe.put("currentUseRef", use.ref());
      recipe.set("gaps", index.gapsFor(scope));
      TaskDraft local = TaskDraft.create(OntologyUseKind.LOCAL, scope, List.of(use.ref()), recipe,
          index.sourceSet(scope), index.sharedBodies);
      if (localsByUse.put(use.ref(), local) != null) {
        throw new IllegalArgumentException("duplicate local use root: " + use.ref());
      }
      drafts.add(local);
    }

    Map<String, TaskDraft> computationsByRoot = new LinkedHashMap<>();
    for (List<BackendScope> group : index.backendGroups()) {
      SourceScope scope = SourceScope.empty();
      for (BackendScope member : group) scope = scope.union(member.scope());
      ObjectNode recipe = JSON.objectNode();
      recipe.put("kindVariant", "COMPLETE_BACKEND_GROUP");
      recipe.put("groupFingerprint", group.get(0).fingerprint());
      recipe.put("sharedScopeCount", group.size());
      ArrayNode members = recipe.putArray("backendScopes");
      for (BackendScope member : group) {
        ObjectNode value = members.addObject();
        value.put("entryId", member.entryId());
        value.put("rootUseRef", member.rootUseRef());
        value.put("physicalFingerprint", member.fingerprint());
        value.set("unitRefs", strings(member.scope().unitRefs()));
      }
      recipe.set("gaps", index.gapsFor(scope));
      TaskDraft computation = TaskDraft.create(OntologyUseKind.COMPUTATION, scope, recipe,
          index.backendSourceSet(scope), index.sharedBodies);
      drafts.add(computation);
      for (BackendScope member : group) {
        if (computationsByRoot.put(member.rootUseRef(), computation) != null) {
          throw new IllegalArgumentException("root use belongs to more than one backend computation group");
        }
      }
    }

    Map<String, List<String>> sourceTasksByEntry = new TreeMap<>();
    Map<String, List<String>> pairExpansions = new TreeMap<>();
    for (SourceSelectionPlan source : index.sourceSelectionPlans()) {
      SourceScope scope = source.scope();
      List<TaskDraft> computations = computationsFor(computationsByRoot, source.relevantRootUses());
      if (computations.isEmpty()) {
        source.addGap("NO_RELATED_COMPUTATION_GROUP", "No complete related backend source group was available.");
      }
      for (LiteralCandidate candidate : source.candidates()) {
        if (computationsFor(computationsByRoot, List.of(candidate.candidateUseRef())).isEmpty()) {
          source.addGap(
              "NO_CANDIDATE_COMPUTATION_GROUP",
              "The fixed source candidate has no complete related backend source group: "
                  + candidate.candidateKey()
                  + ".");
        }
      }
      ObjectNode recipe = JSON.objectNode();
      recipe.put("kindVariant", "SOURCE_SELECTION");
      recipe.put("selectionKey", source.selectionKey());
      recipe.put("selectionUseRef", source.selectionUseRef());
      recipe.set("currentOwnerUseRefs", strings(source.ownerUseRefs()));
      recipe.set("sourceParameters", source.parametersJson());
      recipe.set("candidates", source.candidatesJson());
      recipe.set("gaps", source.gapsJson(index.gapsFor(scope)));
      TaskDraft reference = TaskDraft.create(OntologyUseKind.REFERENCE, scope, recipe,
          index.sourceSet(scope), index.sharedBodies);
      reference.dependsOn(localsFor(localsByUse, source.relevantRootUses()));
      drafts.add(reference);
      sourceTasksByEntry.computeIfAbsent(source.entryId(), ignored -> new ArrayList<>()).add(reference.taskRef());

      for (LiteralCandidate candidate : source.candidates()) {
        List<TaskDraft> candidateComputations =
            computationsFor(computationsByRoot, List.of(candidate.candidateUseRef()));
        if (candidateComputations.isEmpty()) continue;
        SourceScope bindingScope = source.bindingScope(candidate);
        for (TaskDraft computation : candidateComputations)
          bindingScope = bindingScope.union(computation.scope());
        ObjectNode bindingRecipe = JSON.objectNode();
        bindingRecipe.put("kindVariant", "SOURCE_SELECTION");
        bindingRecipe.put("referenceTaskRef", reference.taskRef());
        bindingRecipe.put("selectionKey", source.selectionKey());
        bindingRecipe.put("candidateKey", candidate.candidateKey());
        bindingRecipe.put("candidateUseRef", candidate.candidateUseRef());
        bindingRecipe.put("currentOwnerKey", candidate.ownerKey());
        bindingRecipe.set("matchedFields", candidate.matchedFieldsJson());
        bindingRecipe.set("fieldReasons", candidate.fieldReasonsJson());
        candidate.addLegacySingleFieldFacts(bindingRecipe);
        bindingRecipe.set("computationTaskRefs", taskRefs(candidateComputations));
        bindingRecipe.set("gaps", index.gapsFor(bindingScope));
        TaskDraft binding =
            TaskDraft.create(OntologyUseKind.BUSINESS_BINDING, bindingScope, bindingRecipe,
                index.sourceSet(bindingScope), index.sharedBodies);
        binding.dependsOn(localsFor(localsByUse, source.bindingRootUses(candidate)));
        binding.dependsOn(List.of(reference));
        binding.dependsOn(candidateComputations);
        drafts.add(binding);
        sourceTasksByEntry.get(source.entryId()).add(binding.taskRef());
      }
    }

    for (OntologyTaskManifest.PairTask pair : oldManifest.pairs()) {
      List<GeneralLinkPlan> plans = index.generalLinkPlans(pair);
      List<String> expansion = new ArrayList<>();
      for (GeneralLinkPlan plan : plans) {
        if (plan.unresolved()) {
          TaskDraft gap =
              generalLinkGapTask(pair, plan, index, localsByUse);
          drafts.add(gap);
          expansion.add(gap.taskRef());
          continue;
        }

        List<TaskDraft> computations =
            computationsFor(computationsByRoot, plan.endpointUseRefs());
        TaskDraft reference =
            generalLinkReferenceTask(pair, plan, index, localsByUse, computations);
        drafts.add(reference);
        expansion.add(reference.taskRef());
        if (!computations.isEmpty()) {
          TaskDraft binding =
              generalLinkBindingTask(pair, plan, reference, index, localsByUse, computations);
          drafts.add(binding);
          expansion.add(binding.taskRef());
        }
      }
      if (expansion.isEmpty()) {
        throw new IllegalStateException("old technical pair has no preserved GENERAL_LINK expansion");
      }
      pairExpansions.put(pair.taskRef(), expansion);
    }

    Map<String, List<String>> singleExpansions = new TreeMap<>();
    for (OntologyTaskManifest.SingletonTask singleton : oldManifest.singletons()) {
      List<String> expansion = new ArrayList<>();
      for (String root : index.rootUsesForEntry(singleton.entryId())) {
        TaskDraft local = localsByUse.get(root);
        if (local != null) expansion.add(local.taskRef());
      }
      expansion.addAll(sourceTasksByEntry.getOrDefault(singleton.entryId(), List.of()));
      singleExpansions.put(singleton.taskRef(), expansion);
    }

    List<UseTaskManifest.Task> tasks = drafts.stream().map(TaskDraft::freeze).toList();
    return new UseTaskManifest(
        corpus.sourceKey(),
        materialFingerprint,
        oldManifestFingerprint,
        tasks,
        singleExpansions,
        pairExpansions);
  }

  static String materialFingerprint(OntologyUseMaterials materials) {
    return materials.materialFingerprint();
  }

  private static List<TaskDraft> localsFor(Map<String, TaskDraft> localsByUse, Collection<String> roots) {
    LinkedHashSet<TaskDraft> result = new LinkedHashSet<>();
    for (String root : roots) {
      TaskDraft local = localsByUse.get(root);
      if (local != null) result.add(local);
    }
    return result.stream().sorted(Comparator.comparing(TaskDraft::taskRef)).toList();
  }

  private static List<TaskDraft> computationsFor(
      Map<String, TaskDraft> computationsByRoot, Collection<String> roots) {
    LinkedHashSet<TaskDraft> result = new LinkedHashSet<>();
    for (String root : roots) {
      TaskDraft computation = computationsByRoot.get(root);
      if (computation != null) result.add(computation);
    }
    return result.stream().sorted(Comparator.comparing(TaskDraft::taskRef)).toList();
  }

  private static ArrayNode taskRefs(Collection<TaskDraft> tasks) {
    ArrayNode result = JSON.arrayNode();
    tasks.stream().map(TaskDraft::taskRef).sorted().forEach(result::add);
    return result;
  }

  private static ArrayNode strings(Collection<String> values) {
    ArrayNode result = JSON.arrayNode();
    values.stream().sorted().forEach(result::add);
    return result;
  }

  private static List<String> sorted(Collection<String> values) {
    return values.stream().sorted().toList();
  }

  /**
   * Creates the stable program-side key for one fixed page-use pair. It intentionally includes the
   * old technical parent and both ordered use references: a same-page clue is not an entity or
   * relationship conclusion.
   */
  static String generalLinkPairKey(String pairTaskRef, String leftUseRef, String rightUseRef) {
    ObjectNode identity = JSON.objectNode();
    identity.put("pairTaskRef", pairTaskRef);
    identity.put("leftUseRef", leftUseRef);
    identity.put("rightUseRef", rightUseRef);
    return "general-link-" + UseTaskManifest.sha256(CODEC.encodeCanonical(identity));
  }

  private static TaskDraft generalLinkReferenceTask(
      OntologyTaskManifest.PairTask pair,
      GeneralLinkPlan plan,
      Index index,
      Map<String, TaskDraft> localsByUse,
      List<TaskDraft> computations) {
    SourceScope scope = plan.scope();
    ObjectNode recipe = generalLinkRecipe(pair, plan);
    ArrayNode gaps = index.gapsFor(scope);
    if (computations.isEmpty()) {
      gaps
          .addObject()
          .put("code", "NO_RELATED_COMPUTATION_GROUP")
          .put("detail", "The fixed technical pair has no complete related backend source group.");
    }
    recipe.set("gaps", gaps);
    TaskDraft reference =
        TaskDraft.create(OntologyUseKind.REFERENCE, scope, plan.endpointUseRefs(), recipe,
            index.sourceSet(scope), index.sharedBodies);
    reference.dependsOn(localsFor(localsByUse, plan.endpointUseRefs()));
    return reference;
  }

  private static TaskDraft generalLinkBindingTask(
      OntologyTaskManifest.PairTask pair,
      GeneralLinkPlan plan,
      TaskDraft reference,
      Index index,
      Map<String, TaskDraft> localsByUse,
      List<TaskDraft> computations) {
    SourceScope bindingScope = plan.scope();
    for (TaskDraft computation : computations) bindingScope = bindingScope.union(computation.scope());
    ObjectNode recipe;
    if (plan.legacyBackendPair()) {
      // Preserve the old unique-BACKEND_OPERATION recipe byte-for-byte in semantic content.
      recipe = JSON.objectNode();
      recipe.put("kindVariant", "GENERAL_LINK");
      recipe.put("referenceTaskRef", reference.taskRef());
      recipe.put("candidateKey", pair.taskRef());
      recipe.put("pairKey", pair.taskRef());
      recipe.set("technicalCandidate", technicalCandidate(pair));
    } else {
      recipe = generalLinkRecipe(pair, plan);
      recipe.put("referenceTaskRef", reference.taskRef());
      recipe.put("candidateKey", plan.pairKey());
    }
    recipe.set("computationTaskRefs", taskRefs(computations));
    recipe.set("gaps", index.gapsFor(bindingScope));
    TaskDraft binding =
        TaskDraft.create(
            OntologyUseKind.BUSINESS_BINDING,
            bindingScope,
            plan.endpointUseRefs(),
            recipe,
            index.sourceSet(bindingScope),
            index.sharedBodies);
    binding.dependsOn(localsFor(localsByUse, plan.endpointUseRefs()));
    binding.dependsOn(List.of(reference));
    binding.dependsOn(computations);
    return binding;
  }

  private static TaskDraft generalLinkGapTask(
      OntologyTaskManifest.PairTask pair,
      GeneralLinkPlan plan,
      Index index,
      Map<String, TaskDraft> localsByUse) {
    SourceScope scope = plan.scope();
    ObjectNode recipe = generalLinkRecipe(pair, plan);
    ArrayNode gaps = index.gapsFor(scope);
    ObjectNode gap = gaps.addObject();
    gap.put("code", "UNRESOLVED_USE_PAIR");
    gap.put("detail", "No exact PAGE_OPERATION use pair is available for the selected technical pair.");
    gap.set("leftUseRefs", strings(plan.leftUnpairedUseRefs()));
    gap.set("rightUseRefs", strings(plan.rightUnpairedUseRefs()));
    recipe.set("unpairedLeftUseRefs", strings(plan.leftUnpairedUseRefs()));
    recipe.set("unpairedRightUseRefs", strings(plan.rightUnpairedUseRefs()));
    recipe.set("gaps", gaps);
    TaskDraft reference =
        TaskDraft.create(OntologyUseKind.REFERENCE, scope, plan.unpairedUseRefs(), recipe,
            index.sourceSet(scope), index.sharedBodies);
    reference.dependsOn(localsFor(localsByUse, plan.unpairedUseRefs()));
    return reference;
  }

  private static ObjectNode generalLinkRecipe(
      OntologyTaskManifest.PairTask pair, GeneralLinkPlan plan) {
    ObjectNode recipe = JSON.objectNode();
    recipe.put("kindVariant", "GENERAL_LINK");
    recipe.put("pairTaskRef", pair.taskRef());
    recipe.put("pairKey", plan.pairKey());
    if (!plan.legacyBackendPair()) {
      recipe.put("leftUseRef", plan.leftUseRef());
      recipe.put("rightUseRef", plan.rightUseRef());
      recipe.set("pairingClue", plan.pairingClue());
    }
    recipe.set("technicalCandidate", technicalCandidate(pair));
    return recipe;
  }

  private static ObjectNode technicalCandidate(OntologyTaskManifest.PairTask pair) {
    ObjectNode technical = JSON.objectNode();
    technical.put("leftEntryId", pair.leftEntryId());
    technical.put("rightEntryId", pair.rightEntryId());
    technical.put("leftSize", pair.leftSize());
    technical.put("rightSize", pair.rightSize());
    technical.put("commonCount", pair.commonCount());
    technical.set("commonFeatureIds", strings(sorted(pair.commonFeatureIds())));
    technical.set("specificFeatureIds", strings(sorted(pair.specificFeatureIds())));
    ObjectNode frequencies = technical.putObject("specificFeatureFrequencies");
    new TreeMap<>(pair.specificFeatureFrequencies()).forEach(frequencies::put);
    return technical;
  }

  private static String pagePath(Use use) {
    return text(use.node(), "pagePath");
  }

  private static ObjectNode exactPagePathClue(String pagePath) {
    ObjectNode clue = JSON.objectNode();
    clue.put("kind", "EXACT_PAGE_PATH");
    clue.put("pagePath", pagePath);
    return clue;
  }

  private static final class TaskDraft {
    private final String taskRef;
    private final SourceScope scope;
    private UseTaskManifest.Task task;
    private final LinkedHashSet<String> dependencies = new LinkedHashSet<>();

    private TaskDraft(UseTaskManifest.Task task, SourceScope scope) {
      this.taskRef = task.taskRef();
      this.scope = scope;
      this.task = task;
    }

    static TaskDraft create(
        OntologyUseKind kind, SourceScope scope, ObjectNode recipe, SourceSet sourceSet,
        UseTaskManifest.BodyDictionary bodies) {
      return create(kind, scope, scope.useRefs(), recipe, sourceSet, bodies);
    }

    static TaskDraft create(
        OntologyUseKind kind, SourceScope scope, Collection<String> taskUseRefs, ObjectNode recipe,
        SourceSet sourceSet, UseTaskManifest.BodyDictionary bodies) {
      List<String> normalizedUseRefs = SourceScope.sortedDistinct(taskUseRefs);
      recipe.set("sourceSet", sourceSet.metadata());
      UseTaskManifest.FrozenRecipe frozen =
          UseTaskManifest.FrozenRecipe.fromCompact(recipe, bodies, sourceSet.navigation());
      UseTaskManifest.Task task =
          UseTaskManifest.Task.computed(
              scope.sourceKey(), kind, scope.entryIds(), normalizedUseRefs, frozen);
      return new TaskDraft(task, scope);
    }

    String taskRef() {
      return taskRef;
    }

    SourceScope scope() {
      return scope;
    }

    void dependsOn(Collection<TaskDraft> tasks) {
      for (TaskDraft task : tasks) dependencies.add(task.taskRef());
    }

    UseTaskManifest.Task freeze() {
      if (task == null) throw new IllegalStateException("task draft is already frozen");
      UseTaskManifest.Task result = task.withDependencies(dependencies.stream().sorted().toList());
      // Ownership moves as compact immutable bytes; dependency drafts retain only identity/scope.
      task = null;
      return result;
    }
  }

  private record SourceSet(ObjectNode metadata, UseTaskManifest.Navigation navigation) {}

  private record SourceScope(
      String sourceKey,
      List<String> entryIds,
      List<String> useRefs,
      List<String> selectionRefs,
      List<String> unitRefs) {
    static SourceScope empty() {
      return new SourceScope("", List.of(), List.of(), List.of(), List.of());
    }

    static SourceScope of(
        List<String> entryIds,
        Collection<String> useRefs,
        Collection<String> selectionRefs,
        Collection<String> unitRefs) {
      return new SourceScope(
          "",
          sortedDistinct(entryIds),
          sortedDistinct(useRefs),
          sortedDistinct(selectionRefs),
          sortedDistinct(unitRefs));
    }

    SourceScope withSourceKey(String sourceKey) {
      return new SourceScope(sourceKey, entryIds, useRefs, selectionRefs, unitRefs);
    }

    SourceScope union(SourceScope other) {
      String key = sourceKey.isBlank() ? other.sourceKey : sourceKey;
      if (!sourceKey.isBlank() && !other.sourceKey.isBlank() && !sourceKey.equals(other.sourceKey)) {
        throw new IllegalArgumentException("cannot combine source scopes from different bases");
      }
      return new SourceScope(
          key,
          merge(entryIds, other.entryIds),
          merge(useRefs, other.useRefs),
          merge(selectionRefs, other.selectionRefs),
          merge(unitRefs, other.unitRefs));
    }

    private static List<String> merge(Collection<String> left, Collection<String> right) {
      LinkedHashSet<String> values = new LinkedHashSet<>(left);
      values.addAll(right);
      return sortedDistinct(values);
    }

    private static List<String> sortedDistinct(Collection<String> values) {
      TreeSet<String> result = new TreeSet<>();
      for (String value : values) {
        if (value == null || value.isBlank()) continue;
        result.add(value);
      }
      return List.copyOf(result);
    }
  }

  private static final class Index {
    private final String sourceKey;
    private final Map<String, Use> usesByRef;
    private final Map<String, List<Use>> rootsByEntry;
    private final Map<String, Unit> unitsByRef;
    private final Map<String, SourceLocator> sourceLocatorsByUnit;
    private final Map<String, ObjectNode> bodiesByRef;
    private final Map<String, String> bodyFingerprints = new LinkedHashMap<>();
    private final UseTaskManifest.BodyDictionary sharedBodies = new UseTaskManifest.BodyDictionary();
    private final Map<Unit, Map<UnitMembership, UseTaskManifest.NavigationRow>> unitRows =
        new IdentityHashMap<>();
    private final Map<Link, UseTaskManifest.NavigationRow> linkRows = new IdentityHashMap<>();
    private final List<Link> links;
    private final Map<String, Selection> selectionsByRef;
    private final List<LiteralFact> literals;
    private final List<GapMetadata> technicalGaps;
    private final Set<String> verifiedPageUseRefs;

    private Index(
        String sourceKey,
        Map<String, Use> usesByRef,
        Map<String, List<Use>> rootsByEntry,
        Map<String, Unit> unitsByRef,
        Map<String, SourceLocator> sourceLocatorsByUnit,
        Map<String, ObjectNode> bodiesByRef,
        List<Link> links,
        Map<String, Selection> selectionsByRef,
        List<LiteralFact> literals,
        ArrayNode technicalGaps,
        Set<String> verifiedPageUseRefs) {
      this.sourceKey = sourceKey;
      this.usesByRef = usesByRef;
      this.rootsByEntry = rootsByEntry;
      this.unitsByRef = unitsByRef;
      this.sourceLocatorsByUnit = sourceLocatorsByUnit;
      this.bodiesByRef = bodiesByRef;
      this.links = links;
      this.selectionsByRef = selectionsByRef;
      this.literals = literals;
      List<GapMetadata> gapRows = new ArrayList<>();
      for (JsonNode gap : technicalGaps) {
        if (gap instanceof ObjectNode object) gapRows.add(new GapMetadata(object));
      }
      this.technicalGaps = List.copyOf(gapRows);
      this.verifiedPageUseRefs = Set.copyOf(verifiedPageUseRefs);
    }

    static Index from(OntologyEvidenceCorpus corpus, OntologyUseMaterials materials) {
      ObjectNode input = materials.plannerInput();
      ObjectNode sourceMap = materials.plannerSourceMap();
      if (!corpus.sourceKey().equals(text(sourceMap, "sourceKey"))) {
        throw new IllegalArgumentException("P02 source map basis does not match evidence corpus");
      }
      Set<String> corpusEntries = new TreeSet<>(corpus.entryIds());
      Map<String, String> useEntries = aliases(sourceMap, "uses", "alias", corpusEntries);
      Map<String, String> unitEntries = aliases(sourceMap, "sourceUnits", "alias", corpusEntries);
      Map<String, SourceLocator> sourceLocators = sourceLocators(sourceMap);
      Map<String, String> unitPhysicalIdentities = physicalIdentities(sourceLocators);
      Map<String, ObjectNode> bodies = rows(input, "bodyStore", "bodyRef");
      Map<String, Selection> selections = selections(input);
      Map<String, Use> uses = uses(input, useEntries, selections);
      Map<String, Unit> units = units(input, unitEntries, unitPhysicalIdentities, bodies, uses, selections);
      ArrayNode technicalGaps = array(input, "technicalGaps");
      Set<String> verifiedPages =
          validatePageOperationLocators(uses, units, selections, sourceLocators, technicalGaps);
      List<Link> links = links(input, units);
      Map<String, List<Use>> roots = roots(uses);
      List<LiteralFact> literals = literals(sourceMap, bodies, units, uses, selections);
      return new Index(
          corpus.sourceKey(),
          uses,
          roots,
          units,
          sourceLocators,
          bodies,
          links,
          selections,
          literals,
          technicalGaps,
          verifiedPages);
    }

    List<Use> rootUses() {
      return usesByRef.values().stream()
          .filter(Use::isRoot)
          .sorted(Comparator.comparing(Use::ref))
          .toList();
    }

    List<String> rootUsesForEntry(String entryId) {
      return rootsByEntry.getOrDefault(entryId, List.of()).stream().map(Use::ref).sorted().toList();
    }

    /**
     * Freezes only exact same-page page-operation pairs. The old technical pair remains the
     * inclusion reason; a page match is merely the recorded clue for a bounded investigation.
     */
    List<GeneralLinkPlan> generalLinkPlans(OntologyTaskManifest.PairTask pair) {
      List<Use> leftPages = allPageRoots(pair.leftEntryId());
      List<Use> rightPages = allPageRoots(pair.rightEntryId());
      List<Use> verifiedLeftPages = verifiedPageRoots(leftPages);
      List<Use> verifiedRightPages = verifiedPageRoots(rightPages);
      List<GeneralLinkPlan> result = new ArrayList<>();
      Set<String> pairedLeft = new TreeSet<>();
      Set<String> pairedRight = new TreeSet<>();
      for (Use left : verifiedLeftPages) {
        for (Use right : verifiedRightPages) {
          if (!pagePath(left).equals(pagePath(right))) continue;
          pairedLeft.add(left.ref());
          pairedRight.add(right.ref());
          SourceScope scope =
              SourceScope.of(
                      List.of(pair.leftEntryId(), pair.rightEntryId()),
                      List.of(left.ref(), right.ref()),
                      List.of(),
                      List.of())
                  .withSourceKey(sourceKey);
          result.add(
              GeneralLinkPlan.fixed(
                  scope,
                  left.ref(),
                  right.ref(),
                  generalLinkPairKey(pair.taskRef(), left.ref(), right.ref()),
                  exactPagePathClue(pagePath(left))));
        }
      }
      if (!result.isEmpty()) {
        List<String> unmatchedLeft =
            leftPages.stream().map(Use::ref).filter(ref -> !pairedLeft.contains(ref)).toList();
        List<String> unmatchedRight =
            rightPages.stream().map(Use::ref).filter(ref -> !pairedRight.contains(ref)).toList();
        if (!unmatchedLeft.isEmpty() || !unmatchedRight.isEmpty()) {
          result.add(unresolvedPlan(pair, unmatchedLeft, unmatchedRight));
        }
        result.sort(Comparator.comparing(GeneralLinkPlan::stableOrder));
        return List.copyOf(result);
      }

      List<Use> leftBackends = backendRoots(pair.leftEntryId());
      List<Use> rightBackends = backendRoots(pair.rightEntryId());
      if (leftPages.isEmpty()
          && rightPages.isEmpty()
          && leftBackends.size() == 1
          && rightBackends.size() == 1) {
        Use left = leftBackends.get(0);
        Use right = rightBackends.get(0);
        SourceScope scope =
            SourceScope.of(
                    List.of(pair.leftEntryId(), pair.rightEntryId()),
                    List.of(left.ref(), right.ref()),
                    List.of(),
                    List.of())
                .withSourceKey(sourceKey);
        return List.of(GeneralLinkPlan.legacy(scope, left.ref(), right.ref(), pair.taskRef()));
      }

      return List.of(
          unresolvedPlan(
              pair,
              merge(
                  leftPages.stream().map(Use::ref).toList(),
                  leftBackends.stream().map(Use::ref).toList()),
              merge(
                  rightPages.stream().map(Use::ref).toList(),
                  rightBackends.stream().map(Use::ref).toList())));
    }

    private GeneralLinkPlan unresolvedPlan(
        OntologyTaskManifest.PairTask pair,
        Collection<String> leftUnpaired,
        Collection<String> rightUnpaired) {
      List<String> left = sorted(leftUnpaired);
      List<String> right = sorted(rightUnpaired);
      SourceScope scope =
          SourceScope.of(
                  List.of(pair.leftEntryId(), pair.rightEntryId()),
                  merge(left, right),
                  List.of(),
                  List.of())
              .withSourceKey(sourceKey);
      return GeneralLinkPlan.unresolved(scope, left, right, pair.taskRef());
    }

    private List<Use> allPageRoots(String entryId) {
      return rootsByEntry.getOrDefault(entryId, List.of()).stream()
          .filter(use -> "PAGE_OPERATION".equals(use.role()))
          .sorted(Comparator.comparing(Use::ref))
          .toList();
    }

    private List<Use> verifiedPageRoots(List<Use> pages) {
      return pages.stream().filter(use -> verifiedPageUseRefs.contains(use.ref())).toList();
    }

    private List<Use> backendRoots(String entryId) {
      return rootsByEntry.getOrDefault(entryId, List.of()).stream()
          .filter(use -> "BACKEND_OPERATION".equals(use.role()))
          .sorted(Comparator.comparing(Use::ref))
          .toList();
    }

    /**
     * Keeps one LOCAL root while retaining only the source choices that its saved child positions
     * explicitly own. A SOURCE_SELECTION is reading context, never a second CURRENT root.
     */
    SourceScope localScope(Use root) {
      LinkedHashSet<String> useRefs = new LinkedHashSet<>();
      TreeSet<String> selectionRefs = new TreeSet<>();
      useRefs.add(root.ref());
      for (Use candidate : usesByRef.values()) {
        if (!"SOURCE_SELECTION".equals(candidate.role())
            || !root.entryId().equals(candidate.entryId())
            || !textList(array(candidate.node(), "parentUseRefs")).contains(root.ref())) {
          continue;
        }
        useRefs.add(candidate.ref());
        String selectionRef = text(candidate.node(), "selectionRef");
        if (!selectionRef.isBlank()) selectionRefs.add(selectionRef);
      }
      for (Map.Entry<String, Selection> selection : selectionsByRef.entrySet()) {
        if (selection.getValue().ownerUseRefs().contains(root.ref())) {
          selectionRefs.add(selection.getKey());
        }
      }
      return SourceScope.of(List.of(root.entryId()), useRefs, selectionRefs, List.of())
          .withSourceKey(sourceKey);
    }

    List<SourceSelectionPlan> sourceSelectionPlans() {
      List<SourceSelectionPlan> result = new ArrayList<>();
      for (Use selectionUse : usesByRef.values()) {
        if (!"SOURCE_SELECTION".equals(selectionUse.role())) continue;
        String selectionKey = text(selectionUse.node(), "selectionRef");
        Selection selection = selectionsByRef.get(selectionKey);
        if (selection == null) {
          throw new IllegalArgumentException("SOURCE_SELECTION has an unknown selection key: " + selectionKey);
        }
        result.add(sourceSelectionPlan(selectionUse, selection));
      }
      result.sort(Comparator.comparing(SourceSelectionPlan::selectionKey));
      return result;
    }

    List<List<BackendScope>> backendGroups() {
      TreeMap<String, List<BackendScope>> grouped = new TreeMap<>();
      for (Use root : rootUses()) {
        BackendScope scope = backendScope(root);
        if (scope == null) continue;
        grouped.computeIfAbsent(scope.fingerprint(), ignored -> new ArrayList<>()).add(scope);
      }
      List<List<BackendScope>> result = new ArrayList<>();
      for (List<BackendScope> group : grouped.values()) {
        group.sort(Comparator.comparing(BackendScope::entryId).thenComparing(BackendScope::rootUseRef));
        result.add(List.copyOf(group));
      }
      return result;
    }

    SourceSet sourceSet(SourceScope supplied) {
      return sourceSet(supplied, true);
    }

    SourceSet backendSourceSet(SourceScope supplied) {
      return sourceSet(supplied, false);
    }

    private SourceSet sourceSet(SourceScope supplied, boolean includeUseMembership) {
      SourceScope scope = supplied.withSourceKey(sourceKey);
      LinkedHashSet<String> included = new LinkedHashSet<>(scope.unitRefs());
      if (includeUseMembership) {
        for (Unit unit : unitsByRef.values()) {
          if (intersects(unit.useRefs(), scope.useRefs())
              || intersects(unit.selectionRefs(), scope.selectionRefs())) {
            included.add(unit.ref());
          }
        }
      }
      if (includeUseMembership) closeLinks(included);
      else closeBackendLinks(included);
      ObjectNode result = JSON.objectNode();
      List<UseTaskManifest.NavigationRow> units = new ArrayList<>();
      for (String unitRef : included.stream().sorted().toList()) {
        Unit unit = unitsByRef.get(unitRef);
        UnitMembership membership =
            new UnitMembership(
                intersection(unit.useRefs(), scope.useRefs()),
                intersection(unit.selectionRefs(), scope.selectionRefs()));
        units.add(unitRows.computeIfAbsent(unit, ignored -> new LinkedHashMap<>())
            .computeIfAbsent(membership, ignored -> sharedBodies.navigationRows.add(
                unit.modelJson(scope.useRefs(), scope.selectionRefs()))));
      }
      TreeSet<String> bodyRefs = new TreeSet<>();
      for (String unitRef : included) bodyRefs.add(unitsByRef.get(unitRef).bodyRef());
      ArrayNode bodies = result.putArray("bodyRefs");
      for (String bodyRef : bodyRefs) {
        ObjectNode body = bodiesByRef.get(bodyRef);
        if (body == null) throw new IllegalArgumentException("source unit body is unavailable: " + bodyRef);
        sharedBodies.add(bodyRef, text(body, "language"), textAllowEmpty(body, "text"));
        bodies.add(bodyRef);
      }
      List<UseTaskManifest.NavigationRow> linkValues = new ArrayList<>();
      for (Link link : links) {
        if (included.contains(link.fromUnitRef()) && included.contains(link.toUnitRef())) {
          linkValues.add(linkRows.computeIfAbsent(
              link, value -> sharedBodies.navigationRows.add(value.modelJson())));
        }
      }
      return new SourceSet(result, new UseTaskManifest.Navigation(units, linkValues));
    }

    private record UnitMembership(List<String> useRefs, List<String> selectionRefs) {}

    ArrayNode gapsFor(SourceScope scope) {
      ArrayNode result = JSON.arrayNode();
      for (GapMetadata gap : technicalGaps) {
        if (!intersects(gap.useRefs(), scope.useRefs())
            && !intersects(gap.selectionRefs(), scope.selectionRefs())
            && !intersects(gap.sourceUnitRefs(), scope.unitRefs())) continue;
        result.add(copyGap(gap.row));
      }
      return result;
    }

    /** Lazily decode each field so skipped malformed fields retain their legacy behavior. */
    private static final class GapMetadata {
      private final ObjectNode row;
      private List<String> useRefs;
      private List<String> selectionRefs;
      private List<String> sourceUnitRefs;

      private GapMetadata(ObjectNode row) {
        this.row = row;
      }

      private List<String> useRefs() {
        if (useRefs == null) useRefs = textList(optionalArray(row, "useRefs"));
        return useRefs;
      }

      private List<String> selectionRefs() {
        if (selectionRefs == null) selectionRefs = textList(optionalArray(row, "selectionRefs"));
        return selectionRefs;
      }

      private List<String> sourceUnitRefs() {
        if (sourceUnitRefs == null) sourceUnitRefs = textList(optionalArray(row, "sourceUnitRefs"));
        return sourceUnitRefs;
      }
    }

    private SourceSelectionPlan sourceSelectionPlan(Use selectionUse, Selection selection) {
      List<String> owners = new ArrayList<>();
      for (String owner : selection.ownerUseRefs()) {
        Use use = usesByRef.get(owner);
        if (use != null && use.isRoot() && selectionUse.entryId().equals(use.entryId())) owners.add(owner);
      }
      if (owners.isEmpty()) {
        for (String owner : selection.useRefs()) {
          Use use = usesByRef.get(owner);
          if (use != null && use.isRoot() && selectionUse.entryId().equals(use.entryId())) owners.add(owner);
        }
      }
      owners = owners.stream().distinct().sorted().toList();
      List<Gap> gaps = new ArrayList<>();
      if (owners.isEmpty()) {
        gaps.add(new Gap("UNRESOLVED_SOURCE_OWNER", "The saved source selection has no exact root owner."));
      }
      List<SourceParameter> parameters = sourceParameters(selection, gaps);
      List<SourceParameter> commonParameters = commonCurrentParameters(selectionUse.entryId(), parameters);
      List<LiteralCandidate> candidates = new ArrayList<>();
      LinkedHashSet<String> relevantRoots = new LinkedHashSet<>(owners);
      for (String root : rootUsesForEntry(selectionUse.entryId())) {
        List<FieldMatch> matchedFields = new ArrayList<>();
        TreeSet<String> currentOwners = new TreeSet<>();
        boolean matchesAllComparableFields = !commonParameters.isEmpty();
        for (SourceParameter parameter : commonParameters) {
          CurrentLiteral current = currentLiteral(selectionUse.entryId(), root, parameter.parameterName(), gaps);
          if (current == null) {
            matchesAllComparableFields = false;
            continue;
          }
          JsonNode matchingSourceValue = null;
          for (JsonNode sourceValue : parameter.values()) {
            if (sourceValue.equals(current.value())) {
              matchingSourceValue = sourceValue;
              break;
            }
          }
          if (matchingSourceValue == null) {
            matchesAllComparableFields = false;
            continue;
          }
          currentOwners.add(current.ownerKey());
          matchedFields.add(
              new FieldMatch(
                  parameter.parameterName(), sourceLiteral(parameter, matchingSourceValue), current.modelJson()));
        }
        if (!matchesAllComparableFields) continue;
        if (currentOwners.size() != 1) {
          gaps.add(
              new Gap(
                  "MULTI_OWNER_LITERAL",
                  "Comparable CURRENT fields for one candidate do not have one lexical owner."));
          continue;
        }
        LiteralCandidate candidate =
            LiteralCandidate.of(selection.ref(), root, currentOwners.first(), matchedFields);
        candidates.add(candidate);
        relevantRoots.add(root);
      }
      if (!parameters.isEmpty() && candidates.isEmpty()) {
        gaps.add(
            new Gap(
                "NO_LITERAL_CANDIDATE",
                "No CURRENT use satisfied every comparable source parameter with exact literal tokens."));
      }
      Map<String, LiteralCandidate> unique = new TreeMap<>();
      for (LiteralCandidate candidate : candidates) unique.put(candidate.candidateKey(), candidate);
      candidates = List.copyOf(unique.values());
      SourceScope scope =
          SourceScope.of(
                  List.of(selectionUse.entryId()),
                  merge(relevantRoots, List.of(selectionUse.ref())),
                  List.of(selection.ref()),
                  List.of())
              .withSourceKey(sourceKey);
      return new SourceSelectionPlan(
          selectionUse.entryId(),
          selectionUse.ref(),
          selection.ref(),
          owners,
          List.copyOf(relevantRoots.stream().sorted().toList()),
          parameters,
          candidates,
          gaps,
          scope);
    }

    private static ObjectNode sourceLiteral(SourceParameter parameter, JsonNode matchedValue) {
      ObjectNode result = JSON.objectNode();
      result.put("parameterName", parameter.parameterName());
      result.put("originalExpression", parameter.expression());
      result.set("value", matchedValue.deepCopy());
      ArrayNode acceptedValues = result.putArray("acceptedValues");
      parameter.values().forEach(value -> acceptedValues.add(value.deepCopy()));
      return result;
    }

    private List<SourceParameter> sourceParameters(Selection selection, List<Gap> gaps) {
      TreeMap<String, SourceParameter> result = new TreeMap<>();
      Set<String> declared = new TreeSet<>(selection.formalParameters());
      for (JsonNode binding : selection.argumentBindings()) {
        if (!(binding instanceof ObjectNode bindingObject)) {
          gaps.add(new Gap("MISSING_SOURCE_BINDING", "A source argument binding was not an object."));
          continue;
        }
        String parameterName = optionalText(bindingObject, "parameterName");
        String expression = optionalText(bindingObject, "expression");
        if (parameterName.isBlank() || expression.isBlank()) {
          gaps.add(new Gap("MISSING_SOURCE_LITERAL", "A source argument binding lacked its parameter name or original expression."));
          continue;
        }
        if (!declared.contains(parameterName)) {
          gaps.add(new Gap("SOURCE_PARAMETER_NOT_FORMAL", "An argument binding did not name an exact formal parameter."));
          continue;
        }
        List<JsonNode> values = parseSourceExpression(expression);
        if (values.isEmpty()) {
          gaps.add(
              new Gap(
                  "UNSUPPORTED_SOURCE_EXPRESSION",
                  "The saved source expression for " + parameterName + " is not a supported raw literal."));
          continue;
        }
        SourceParameter prior = result.putIfAbsent(parameterName, new SourceParameter(parameterName, expression, values));
        if (prior != null && !prior.expression().equals(expression)) {
          gaps.add(
              new Gap(
                  "CONFLICTING_SOURCE_EXPRESSION",
                  "More than one raw expression was bound to source parameter " + parameterName + "."));
          result.remove(parameterName);
        }
      }
      if (result.isEmpty()) {
        gaps.add(new Gap("MISSING_SOURCE_LITERAL", "No exact argument binding exposed a supported source literal."));
      }
      return List.copyOf(result.values());
    }

    private List<SourceParameter> commonCurrentParameters(
        String entryId, List<SourceParameter> parameters) {
      List<String> roots = rootUsesForEntry(entryId);
      return parameters.stream()
          .filter(
              parameter ->
                  !roots.isEmpty()
                      && roots.stream()
                          .allMatch(
                              root ->
                                  currentFieldPresent(
                                      entryId, root, parameter.parameterName())))
          .toList();
    }

    private boolean currentFieldPresent(
        String entryId, String rootUseRef, String sourceParameter) {
      return literals.stream()
          .anyMatch(
              literal ->
                  entryId.equals(literal.entryId())
                      && literal.useRefs().contains(rootUseRef)
                      && sourceParameter.equals(literal.field()));
    }

    private CurrentLiteral currentLiteral(
        String entryId, String rootUseRef, String sourceParameter, List<Gap> gaps) {
      List<LiteralFact> matching = new ArrayList<>();
      for (LiteralFact literal : literals) {
        if (!entryId.equals(literal.entryId())
            || !literal.useRefs().contains(rootUseRef)
            || !sourceParameter.equals(literal.field())) continue;
        matching.add(literal);
      }
      if (matching.isEmpty()) return null;
      TreeSet<String> owners = new TreeSet<>();
      for (LiteralFact literal : matching) owners.add(literal.ownerKey());
      if (owners.size() != 1) {
        gaps.add(new Gap("MULTI_OWNER_LITERAL", "Comparable CURRENT field has more than one lexical owner."));
        return null;
      }
      TreeSet<String> targets = new TreeSet<>();
      for (LiteralFact literal : matching) targets.add(literal.target());
      if (targets.size() != 1) {
        gaps.add(new Gap("MULTI_TARGET_LITERAL", "Comparable CURRENT field has more than one exact target."));
        return null;
      }
      if (matching.stream().anyMatch(LiteralFact::conditional)) {
        gaps.add(new Gap("CONDITIONAL_ASSIGNMENT", "Comparable CURRENT literal is conditional."));
        return null;
      }
      TreeMap<String, JsonNode> values = new TreeMap<>();
      for (LiteralFact literal : matching) {
        if (!supportedCurrentValue(literal.value())) {
          gaps.add(new Gap("UNSUPPORTED_CURRENT_LITERAL", "CURRENT literal is not a supported JSON scalar."));
          return null;
        }
        values.put(canonicalHash(literal.value()), literal.value());
      }
      if (values.size() != 1) {
        gaps.add(new Gap("CONFLICTING_LITERAL", "Comparable CURRENT field has conflicting literal values."));
        return null;
      }
      LiteralFact representative =
          matching.stream().sorted(Comparator.comparing(LiteralFact::sourceIdentity)).findFirst().orElseThrow();
      return new CurrentLiteral(
          representative.ownerKey(),
          representative.field(),
          representative.value(),
          representative.modelJson());
    }

    private BackendScope backendScope(Use root) {
      LinkedHashSet<String> unitRefs = new LinkedHashSet<>();
      for (Unit unit : unitsByRef.values()) {
        if (root.entryId().equals(unit.entryId()) && unit.isBackend() && unit.useRefs().contains(root.ref())) {
          unitRefs.add(unit.ref());
        }
      }
      if (unitRefs.isEmpty()) return null;
      closeBackendLinks(root.entryId(), unitRefs);
      SourceScope scope =
          SourceScope.of(List.of(root.entryId()), List.of(), List.of(), unitRefs)
              .withSourceKey(sourceKey);
      return new BackendScope(root.entryId(), root.ref(), scope, backendFingerprint(unitRefs));
    }

    private String backendFingerprint(Collection<String> unitRefs) {
      List<Unit> units = unitRefs.stream().map(unitsByRef::get).sorted(Comparator.comparing(Unit::ref)).toList();
      Map<String, String> physical = new LinkedHashMap<>();
      List<ObjectNode> descriptors = new ArrayList<>();
      Map<ObjectNode, String> sortKeys = new java.util.IdentityHashMap<>();
      for (Unit unit : units) {
        ObjectNode descriptor = JSON.objectNode();
        descriptor.put("role", unit.role());
        descriptor.put("technicalState", unit.technicalState());
        descriptor.put("physicalIdentity", unit.physicalIdentity());
        descriptor.put("bodyFingerprint", bodyFingerprints.computeIfAbsent(
            unit.bodyRef(), ref -> UseTaskManifest.sha256(CODEC.encodeCanonical(bodiesByRef.get(ref)))));
        String key = canonicalHash(descriptor);
        sortKeys.put(descriptor, key);
        descriptors.add(descriptor);
        physical.put(unit.ref(), key);
      }
      descriptors.sort(Comparator.comparing(sortKeys::get));
      ObjectNode signature = JSON.objectNode();
      ArrayNode unitValues = signature.putArray("units");
      descriptors.forEach(unitValues::add);
      List<ObjectNode> linkValues = new ArrayList<>();
      for (Link link : links) {
        if (!unitRefs.contains(link.fromUnitRef()) || !unitRefs.contains(link.toUnitRef())) continue;
        ObjectNode value = normalizedLinkContext(link, physical);
        sortKeys.put(value, canonicalHash(value));
        linkValues.add(value);
      }
      linkValues.sort(Comparator.comparing(sortKeys::get));
      ArrayNode connections = signature.putArray("necessaryLinks");
      linkValues.forEach(connections::add);
      return UseTaskManifest.sha256(CODEC.encodeCanonical(signature));
    }

    private static ObjectNode normalizedLinkContext(Link link, Map<String, String> physical) {
      ObjectNode value = link.raw().deepCopy();
      value.remove("linkRef");
      normalizeUnitReference(value, "fromUnitRef", physical);
      normalizeUnitReference(value, "toUnitRef", physical);
      normalizeUnitReference(value, "sourceUnitRef", physical);
      normalizeUnitReferences(value, "sourceUnitRefs", physical);
      return value;
    }

    private static void normalizeUnitReference(
        ObjectNode value, String field, Map<String, String> physical) {
      JsonNode reference = value.get(field);
      if (reference != null && reference.isTextual() && physical.containsKey(reference.textValue())) {
        value.put(field, physical.get(reference.textValue()));
      }
    }

    private static void normalizeUnitReferences(
        ObjectNode value, String field, Map<String, String> physical) {
      JsonNode references = value.get(field);
      if (!(references instanceof ArrayNode values)) return;
      ArrayNode normalized = JSON.arrayNode();
      for (JsonNode reference : values) {
        if (reference.isTextual() && physical.containsKey(reference.textValue())) {
          normalized.add(physical.get(reference.textValue()));
        } else {
          normalized.add(reference.deepCopy());
        }
      }
      value.set(field, normalized);
    }

    private void closeLinks(Set<String> units) {
      boolean changed;
      do {
        changed = false;
        for (Link link : links) {
          if (units.contains(link.fromUnitRef()) && units.add(link.toUnitRef())) changed = true;
        }
      } while (changed);
    }

    private void closeBackendLinks(String entryId, Set<String> units) {
      boolean changed;
      do {
        changed = false;
        for (Link link : links) {
          String other = null;
          if (units.contains(link.fromUnitRef())) other = link.toUnitRef();
          else if (units.contains(link.toUnitRef())) other = link.fromUnitRef();
          if (other == null) continue;
          Unit candidate = unitsByRef.get(other);
          if (candidate != null && entryId.equals(candidate.entryId()) && candidate.isBackend()) {
            changed |= units.add(other);
          }
        }
      } while (changed);
    }

    private void closeBackendLinks(Set<String> units) {
      boolean changed;
      do {
        changed = false;
        for (Link link : links) {
          String other = null;
          if (units.contains(link.fromUnitRef())) other = link.toUnitRef();
          else if (units.contains(link.toUnitRef())) other = link.fromUnitRef();
          if (other != null && unitsByRef.get(other).isBackend()) changed |= units.add(other);
        }
      } while (changed);
    }

    private static Map<String, String> aliases(
        ObjectNode sourceMap, String group, String key, Set<String> corpusEntries) {
      Map<String, String> result = new LinkedHashMap<>();
      ObjectNode aliases = object(sourceMap.get("aliases"), "aliases");
      for (JsonNode alias : array(aliases, group)) {
        String ref = text(alias, key);
        String entryId = text(alias, "entryId");
        if (!corpusEntries.contains(entryId)) {
          throw new IllegalArgumentException("P02 alias refers to an unknown corpus entry: " + entryId);
        }
        if (result.put(ref, entryId) != null) throw new IllegalArgumentException("duplicate P02 alias: " + ref);
      }
      return result;
    }

    private static Map<String, ObjectNode> rows(ObjectNode input, String field, String key) {
      Map<String, ObjectNode> result = new LinkedHashMap<>();
      for (JsonNode row : array(input, field)) {
        ObjectNode object = object(row, field + " row");
        String value = text(object, key);
        if (result.put(value, object.deepCopy()) != null) throw new IllegalArgumentException("duplicate " + field + " key: " + value);
      }
      return result;
    }

    private static Map<String, SourceLocator> sourceLocators(ObjectNode sourceMap) {
      Map<String, SourceLocator> result = new LinkedHashMap<>();
      for (JsonNode node : array(sourceMap, "sourceLocators")) {
        ObjectNode locator = object(node, "source locator");
        String unitRef = text(locator, "unitRef");
        ObjectNode identity = JSON.objectNode();
        if (locator.path("path").isTextual()) identity.put("path", locator.path("path").textValue());
        if (locator.path("sha256").isTextual()) identity.put("sha256", locator.path("sha256").textValue());
        if (locator.path("range").isObject()) identity.set("range", locator.path("range").deepCopy());
        SourceLocator value =
            new SourceLocator(
                optionalText(locator, "path"), optionalText(locator, "sha256"), canonicalHash(identity));
        if (result.put(unitRef, value) != null) {
          throw new IllegalArgumentException("duplicate source locator unit reference: " + unitRef);
        }
      }
      return result;
    }

    private static Map<String, String> physicalIdentities(
        Map<String, SourceLocator> sourceLocators) {
      Map<String, String> result = new LinkedHashMap<>();
      sourceLocators.forEach((unitRef, locator) -> result.put(unitRef, locator.physicalIdentity()));
      return result;
    }

    private static Set<String> validatePageOperationLocators(
        Map<String, Use> uses,
        Map<String, Unit> units,
        Map<String, Selection> selections,
        Map<String, SourceLocator> sourceLocators,
        ArrayNode technicalGaps) {
      Set<String> verified = new TreeSet<>();
      for (Use use : uses.values()) {
        if (!"PAGE_OPERATION".equals(use.role())) continue;
        String path = pagePath(use);
        String sha256 = optionalText(use.node(), "sourceSha256");
        boolean located =
            units.values().stream()
                .anyMatch(
                    unit -> {
                      SourceLocator locator = sourceLocators.get(unit.ref());
                      return use.entryId().equals(unit.entryId())
                          && unit.useRefs().contains(use.ref())
                          && locator != null
                          && path.equals(locator.path())
                          && !locator.sha256().isBlank()
                          && (sha256.isBlank() || sha256.equals(locator.sha256()));
                    });
        if (located) {
          verified.add(use.ref());
          continue;
        }
        if (hasScopedMissingRequiredSourceGap(use, units, selections, technicalGaps)) continue;
        throw new IllegalArgumentException("PAGE_OPERATION_SOURCE_LOCATOR_MISMATCH: " + use.ref());
      }
      return Set.copyOf(verified);
    }

    private static boolean hasScopedMissingRequiredSourceGap(
        Use use,
        Map<String, Unit> units,
        Map<String, Selection> selections,
        ArrayNode technicalGaps) {
      Set<String> unitRefs = new TreeSet<>();
      Set<String> selectionRefs = new TreeSet<>();
      for (Unit unit : units.values()) {
        if (!use.entryId().equals(unit.entryId()) || !unit.useRefs().contains(use.ref())) continue;
        unitRefs.add(unit.ref());
        selectionRefs.addAll(unit.selectionRefs());
      }
      for (Map.Entry<String, Selection> entry : selections.entrySet()) {
        Selection selection = entry.getValue();
        if (selection.useRefs().contains(use.ref()) || selection.ownerUseRefs().contains(use.ref())) {
          selectionRefs.add(entry.getKey());
        }
      }
      for (JsonNode candidate : technicalGaps) {
        String code = candidate instanceof ObjectNode gap ? optionalText(gap, "code") : "";
        String preparationImpact =
            candidate instanceof ObjectNode gap ? optionalText(gap, "preparationImpact") : "";
        boolean recognizedPreparationGap =
            "MISSING_REQUIRED_SOURCE".equals(code)
                || "MISSING_REQUIRED_SOURCE".equals(preparationImpact)
                || ("SOURCE_SHA_MISMATCH".equals(code)
                    && "INVALID_SOURCE_SHA".equals(preparationImpact));
        if (!(candidate instanceof ObjectNode gap)
            || !recognizedPreparationGap
            || !matchesMissingPageLocator(gap, use)) {
          continue;
        }
        List<String> entries = textList(optionalArray(gap, "entryIds"));
        if (!entries.isEmpty() && !entries.contains(use.entryId())) continue;
        if (textList(optionalArray(gap, "useRefs")).contains(use.ref())
            || intersects(textList(optionalArray(gap, "selectionRefs")), selectionRefs)
            || intersects(textList(optionalArray(gap, "sourceUnitRefs")), unitRefs)) {
          return true;
        }
      }
      return false;
    }

    private static boolean matchesMissingPageLocator(ObjectNode gap, Use use) {
      JsonNode value = gap.get("locator");
      if (!(value instanceof ObjectNode locator) || !pagePath(use).equals(optionalText(locator, "path"))) {
        return false;
      }
      String useSha256 = optionalText(use.node(), "sourceSha256");
      String locatorSha256 = optionalText(locator, "sha256");
      return useSha256.isBlank() || locatorSha256.isBlank() || useSha256.equals(locatorSha256);
    }

    private static Map<String, Selection> selections(ObjectNode input) {
      Map<String, Selection> result = new LinkedHashMap<>();
      for (JsonNode node : array(input, "selectionInventory")) {
        ObjectNode selection = object(node, "selectionInventory row");
        String ref = text(selection, "selectionKey");
        Selection value =
            new Selection(
                ref,
                textList(array(selection, "useRefs")),
                textList(array(selection, "ownerUseRefs")),
                textList(array(selection, "formalParameters")),
                array(selection, "argumentBindings").deepCopy());
        if (result.put(ref, value) != null) throw new IllegalArgumentException("duplicate selection key: " + ref);
      }
      return result;
    }

    private static Map<String, Use> uses(
        ObjectNode input, Map<String, String> entries, Map<String, Selection> selections) {
      Map<String, Use> result = new LinkedHashMap<>();
      for (JsonNode node : array(input, "useInventory")) {
        ObjectNode use = object(node, "useInventory row");
        String ref = text(use, "useKey");
        String role = text(use, "role");
        String entryId = entries.get(ref);
        if (entryId == null) throw new IllegalArgumentException("use inventory row has no source-map entry alias: " + ref);
        if ("SOURCE_SELECTION".equals(role) && !selections.containsKey(text(use, "selectionRef"))) {
          throw new IllegalArgumentException("SOURCE_SELECTION use has an unknown selection ref");
        }
        if (result.put(ref, new Use(ref, entryId, role, use.deepCopy())) != null) {
          throw new IllegalArgumentException("duplicate use key: " + ref);
        }
      }
      return result;
    }

    private static Map<String, Unit> units(
        ObjectNode input,
        Map<String, String> entries,
        Map<String, String> physicalIdentities,
        Map<String, ObjectNode> bodies,
        Map<String, Use> uses,
        Map<String, Selection> selections) {
      Map<String, Unit> result = new LinkedHashMap<>();
      for (JsonNode node : array(input, "sourceUnits")) {
        ObjectNode unit = object(node, "sourceUnits row");
        String ref = text(unit, "unitRef");
        String entryId = entries.get(ref);
        if (entryId == null) throw new IllegalArgumentException("source unit has no source-map entry alias: " + ref);
        String bodyRef = text(unit, "bodyRef");
        if (!bodies.containsKey(bodyRef)) throw new IllegalArgumentException("source unit body is missing: " + bodyRef);
        List<String> useRefs = textList(array(unit, "useRefs"));
        List<String> selectionRefs = textList(array(unit, "selectionRefs"));
        for (String useRef : useRefs) if (!uses.containsKey(useRef)) throw new IllegalArgumentException("source unit has unknown use ref: " + useRef);
        for (String selectionRef : selectionRefs) if (!selections.containsKey(selectionRef)) throw new IllegalArgumentException("source unit has unknown selection ref: " + selectionRef);
        Unit value =
            new Unit(
                ref,
                entryId,
                text(unit, "role"),
                bodyRef,
                text(unit, "technicalState"),
                physicalIdentities.getOrDefault(ref, "UNLOCATED"),
                useRefs,
                selectionRefs);
        if (result.put(ref, value) != null) throw new IllegalArgumentException("duplicate source unit ref: " + ref);
      }
      return result;
    }

    private static List<Link> links(ObjectNode input, Map<String, Unit> units) {
      List<Link> result = new ArrayList<>();
      Set<String> refs = new LinkedHashSet<>();
      for (JsonNode node : array(input, "necessaryLinks")) {
        ObjectNode link = object(node, "necessaryLinks row");
        String ref = text(link, "linkRef");
        String from = text(link, "fromUnitRef");
        String to = text(link, "toUnitRef");
        if (!refs.add(ref)) throw new IllegalArgumentException("duplicate necessary link: " + ref);
        if (!units.containsKey(from) || !units.containsKey(to)) {
          throw new IllegalArgumentException("necessary link has an unknown source unit");
        }
        result.add(new Link(ref, text(link, "kind"), from, to, link.deepCopy()));
      }
      result.sort(Comparator.comparing(Link::ref));
      return List.copyOf(result);
    }

    private static Map<String, List<Use>> roots(Map<String, Use> uses) {
      Map<String, List<Use>> result = new TreeMap<>();
      for (Use use : uses.values()) {
        if (use.isRoot()) result.computeIfAbsent(use.entryId(), ignored -> new ArrayList<>()).add(use);
      }
      result.values().forEach(values -> values.sort(Comparator.comparing(Use::ref)));
      return result;
    }

    private static List<LiteralFact> literals(
        ObjectNode sourceMap,
        Map<String, ObjectNode> bodies,
        Map<String, Unit> units,
        Map<String, Use> uses,
        Map<String, Selection> selections) {
      List<LiteralFact> result = new ArrayList<>();
      for (JsonNode node : array(sourceMap, "literalNavigation")) {
        ObjectNode literal = object(node, "literalNavigation row");
        String bodyRef = text(literal, "bodyRef");
        if (!bodies.containsKey(bodyRef)) {
          throw new IllegalArgumentException("literal navigation has an unavailable body");
        }
        String ownerKey = text(literal, "ownerKey");
        String target = text(literal, "target");
        JsonNode value = literal.get("value");
        if (value == null || !value.isValueNode()) {
          throw new IllegalArgumentException("literal navigation value must be a scalar");
        }
        List<String> unitRefs = textList(array(literal, "unitRefs"));
        Map<String, List<String>> unitRefsByEntry = new TreeMap<>();
        for (String unitRef : unitRefs) {
          Unit unit = units.get(unitRef);
          if (unit == null) throw new IllegalArgumentException("literal navigation has an unknown source unit");
          unitRefsByEntry.computeIfAbsent(unit.entryId(), ignored -> new ArrayList<>()).add(unitRef);
        }
        if (unitRefsByEntry.isEmpty()) {
          throw new IllegalArgumentException("literal navigation must map to exactly one source entry");
        }
        List<String> useRefs = textList(array(literal, "useRefs"));
        List<String> selectionRefs = textList(array(literal, "selectionRefs"));
        for (String useRef : useRefs) if (!uses.containsKey(useRef)) throw new IllegalArgumentException("literal navigation has an unknown use ref");
        for (String selectionRef : selectionRefs) if (!selections.containsKey(selectionRef)) throw new IllegalArgumentException("literal navigation has an unknown selection ref");
        ObjectNode sourceSpan = object(literal.get("sourceSpan"), "literal source span");
        if (sourceSpan.path("startOffsetUtf16").asInt(-1) < 0
            || sourceSpan.path("lengthUtf16").asInt(-1) < 0) {
          throw new IllegalArgumentException("literal navigation has an invalid source span");
        }
        for (Map.Entry<String, List<String>> entry : unitRefsByEntry.entrySet()) {
          String entryId = entry.getKey();
          List<String> entryUseRefs =
              useRefs.stream()
                  .filter(useRef -> entryId.equals(uses.get(useRef).entryId()))
                  .toList();
          List<String> entrySelectionRefs =
              selectionRefs.stream()
                  .filter(selectionRef -> selectionBelongsToEntry(selections.get(selectionRef), uses, entryId))
                  .toList();
          result.add(
              new LiteralFact(
                  entryId,
                  bodyRef,
                  ownerKey,
                  target,
                  suffix(target),
                  value.deepCopy(),
                  literal.path("conditional").asBoolean(false),
                  sourceSpan,
                  entry.getValue(),
                  entryUseRefs,
                  entrySelectionRefs));
        }
      }
      result.sort(Comparator.comparing(LiteralFact::sourceIdentity));
      return List.copyOf(result);
    }

    private static boolean selectionBelongsToEntry(
        Selection selection, Map<String, Use> uses, String entryId) {
      return merge(selection.useRefs(), selection.ownerUseRefs()).stream()
          .anyMatch(useRef -> entryId.equals(uses.get(useRef).entryId()));
    }

    private static ObjectNode copyGap(ObjectNode source) {
      ObjectNode result = JSON.objectNode();
      for (String field :
          List.of(
              "code",
              "subjectRef",
              "detail",
              "preparationImpact",
              "count",
              "locator")) {
        if (source.has(field)) result.set(field, source.get(field).deepCopy());
      }
      for (String field :
          List.of("entryIds", "originalRefs", "originalIdentities", "useRefs", "selectionRefs", "sourceUnitRefs")) {
        if (source.has(field)) result.set(field, source.get(field).deepCopy());
      }
      if (!result.has("code")) throw new IllegalArgumentException("technical gap has no code");
      return result;
    }
  }

  private record Use(String ref, String entryId, String role, ObjectNode node) {
    boolean isRoot() {
      return "PAGE_OPERATION".equals(role) || "BACKEND_OPERATION".equals(role);
    }
  }

  private record Unit(
      String ref,
      String entryId,
      String role,
      String bodyRef,
      String technicalState,
      String physicalIdentity,
      List<String> useRefs,
      List<String> selectionRefs) {
    boolean isBackend() {
      return "BACKEND_IMPLEMENTATION".equals(role) || "PERSISTENCE".equals(role);
    }

    ObjectNode modelJson(
        Collection<String> selectedUseRefs, Collection<String> selectedSelectionRefs) {
      ObjectNode value = JSON.objectNode();
      value.put("unitRef", ref);
      value.put("role", role);
      value.put("bodyRef", bodyRef);
      value.put("technicalState", technicalState);
      value.set("useRefs", strings(intersection(useRefs, selectedUseRefs)));
      value.set("selectionRefs", strings(intersection(selectionRefs, selectedSelectionRefs)));
      return value;
    }
  }

  private record Link(String ref, String kind, String fromUnitRef, String toUnitRef, ObjectNode raw) {
    ObjectNode modelJson() {
      ObjectNode value = raw.deepCopy();
      value.put("linkRef", ref);
      value.put("kind", kind);
      value.put("fromUnitRef", fromUnitRef);
      value.put("toUnitRef", toUnitRef);
      return value;
    }
  }

  private record Selection(
      String ref,
      List<String> useRefs,
      List<String> ownerUseRefs,
      List<String> formalParameters,
      ArrayNode argumentBindings) {}

  private record LiteralFact(
      String entryId,
      String bodyRef,
      String ownerKey,
      String target,
      String field,
      JsonNode value,
      boolean conditional,
      ObjectNode sourceSpan,
      List<String> unitRefs,
      List<String> useRefs,
      List<String> selectionRefs) {
    String sourceIdentity() {
      return bodyRef
          + "\u0000"
          + sourceSpan.path("startOffsetUtf16").asInt(-1)
          + "\u0000"
          + target
          + "\u0000"
          + entryId;
    }

    ObjectNode modelJson() {
      ObjectNode result = JSON.objectNode();
      result.put("bodyRef", bodyRef);
      result.put("ownerKey", ownerKey);
      result.put("target", target);
      result.put("field", field);
      result.set("value", value.deepCopy());
      result.put("conditional", conditional);
      result.set("sourceSpan", sourceSpan.deepCopy());
      result.set("unitRefs", strings(unitRefs));
      result.set("useRefs", strings(useRefs));
      result.set("selectionRefs", strings(selectionRefs));
      return result;
    }
  }

  private record SourceParameter(String parameterName, String expression, List<JsonNode> values) {
    ObjectNode modelJson() {
      ObjectNode result = JSON.objectNode();
      result.put("parameterName", parameterName);
      result.put("originalExpression", expression);
      ArrayNode literalValues = result.putArray("literalValues");
      values.forEach(value -> literalValues.add(value.deepCopy()));
      return result;
    }
  }

  private record CurrentLiteral(String ownerKey, String field, JsonNode value, ObjectNode modelJson) {}

  private record FieldMatch(String field, ObjectNode sourceLiteral, ObjectNode currentLiteral) {
    FieldMatch {
      sourceLiteral = sourceLiteral.deepCopy();
      currentLiteral = currentLiteral.deepCopy();
    }

    ObjectNode modelJson() {
      ObjectNode result = JSON.objectNode();
      result.put("field", field);
      result.set("sourceLiteral", sourceLiteral.deepCopy());
      result.set("currentLiteral", currentLiteral.deepCopy());
      return result;
    }
  }

  private record LiteralCandidate(
      String candidateKey,
      String candidateUseRef,
      String ownerKey,
      List<FieldMatch> matchedFields) {
    LiteralCandidate {
      matchedFields =
          matchedFields.stream().sorted(Comparator.comparing(FieldMatch::field)).toList();
      if (matchedFields.isEmpty()) {
        throw new IllegalArgumentException("literal candidate must retain one or more matched fields");
      }
    }

    static LiteralCandidate of(
        String selectionKey, String candidateUseRef, String ownerKey, List<FieldMatch> matchedFields) {
      ArrayNode fields = JSON.arrayNode();
      matchedFields.stream()
          .sorted(Comparator.comparing(FieldMatch::field))
          .forEach(match -> fields.add(match.modelJson()));
      ObjectNode fingerprint = JSON.objectNode();
      fingerprint.put("selectionKey", selectionKey);
      fingerprint.put("candidateUseRef", candidateUseRef);
      fingerprint.put("currentOwnerKey", ownerKey);
      fingerprint.set("matchedFields", fields);
      return new LiteralCandidate(
          UseTaskManifest.sha256(CODEC.encodeCanonical(fingerprint)),
          candidateUseRef,
          ownerKey,
          matchedFields);
    }

    ArrayNode matchedFieldsJson() {
      ArrayNode result = JSON.arrayNode();
      matchedFields.forEach(match -> result.add(match.modelJson()));
      return result;
    }

    ObjectNode fieldReasonsJson() {
      ObjectNode result = JSON.objectNode();
      matchedFields.forEach(match -> result.set(match.field(), match.modelJson()));
      return result;
    }

    void addLegacySingleFieldFacts(ObjectNode result) {
      if (matchedFields.size() != 1) return;
      FieldMatch match = matchedFields.get(0);
      result.put("field", match.field());
      result.put("sourceParameter", match.sourceLiteral().path("parameterName").asText());
      result.set("sourceLiteral", match.sourceLiteral().deepCopy());
      result.set("currentLiteral", match.currentLiteral().deepCopy());
    }

    ObjectNode modelJson() {
      ObjectNode result = JSON.objectNode();
      result.put("candidateKey", candidateKey);
      result.put("candidateUseRef", candidateUseRef);
      result.put("currentOwnerKey", ownerKey);
      result.set("matchedFields", matchedFieldsJson());
      result.set("fieldReasons", fieldReasonsJson());
      addLegacySingleFieldFacts(result);
      return result;
    }
  }

  private static final class SourceSelectionPlan {
    private final String entryId;
    private final String selectionUseRef;
    private final String selectionKey;
    private final List<String> ownerUseRefs;
    private final List<String> relevantRootUses;
    private final List<SourceParameter> parameters;
    private final List<LiteralCandidate> candidates;
    private final List<Gap> gaps;
    private final SourceScope scope;

    private SourceSelectionPlan(
        String entryId,
        String selectionUseRef,
        String selectionKey,
        List<String> ownerUseRefs,
        List<String> relevantRootUses,
        List<SourceParameter> parameters,
        List<LiteralCandidate> candidates,
        List<Gap> gaps,
        SourceScope scope) {
      this.entryId = entryId;
      this.selectionUseRef = selectionUseRef;
      this.selectionKey = selectionKey;
      this.ownerUseRefs = List.copyOf(ownerUseRefs);
      this.relevantRootUses = List.copyOf(relevantRootUses);
      this.parameters = List.copyOf(parameters);
      this.candidates = List.copyOf(candidates);
      this.gaps = new ArrayList<>(gaps);
      this.scope = scope;
    }

    String entryId() {
      return entryId;
    }

    String selectionUseRef() {
      return selectionUseRef;
    }

    String selectionKey() {
      return selectionKey;
    }

    List<String> ownerUseRefs() {
      return ownerUseRefs;
    }

    List<String> relevantRootUses() {
      return relevantRootUses;
    }

    List<LiteralCandidate> candidates() {
      return candidates;
    }

    List<String> bindingRootUses(LiteralCandidate candidate) {
      return merge(ownerUseRefs, List.of(candidate.candidateUseRef()));
    }

    SourceScope bindingScope(LiteralCandidate candidate) {
      return SourceScope.of(
              List.of(entryId),
              merge(bindingRootUses(candidate), List.of(selectionUseRef)),
              List.of(selectionKey),
              List.of())
          .withSourceKey(scope.sourceKey());
    }

    SourceScope scope() {
      return scope;
    }

    void addGap(String code, String detail) {
      gaps.add(new Gap(code, detail));
    }

    ArrayNode parametersJson() {
      ArrayNode result = JSON.arrayNode();
      parameters.stream().sorted(Comparator.comparing(SourceParameter::parameterName)).forEach(value -> result.add(value.modelJson()));
      return result;
    }

    ArrayNode candidatesJson() {
      ArrayNode result = JSON.arrayNode();
      candidates.stream().sorted(Comparator.comparing(LiteralCandidate::candidateKey)).forEach(value -> result.add(value.modelJson()));
      return result;
    }

    ArrayNode gapsJson(ArrayNode actualGaps) {
      TreeMap<String, ObjectNode> values = new TreeMap<>();
      for (Gap gap : gaps) values.put(gap.code() + "\u0000" + gap.detail(), gap.modelJson());
      for (JsonNode gap : actualGaps) {
        ObjectNode object = (ObjectNode) gap;
        values.put(canonicalHash(object), object.deepCopy());
      }
      ArrayNode result = JSON.arrayNode();
      values.values().forEach(result::add);
      return result;
    }
  }

  private record BackendScope(String entryId, String rootUseRef, SourceScope scope, String fingerprint) {}

  private record SourceLocator(String path, String sha256, String physicalIdentity) {}

  /** One exact GENERAL_LINK investigation or its single denominator-preserving unresolved node. */
  private record GeneralLinkPlan(
      SourceScope scope,
      String leftUseRef,
      String rightUseRef,
      String pairKey,
      ObjectNode pairingClue,
      List<String> leftUnpairedUseRefs,
      List<String> rightUnpairedUseRefs,
      boolean legacyBackendPair) {
    GeneralLinkPlan {
      pairingClue = pairingClue == null ? null : pairingClue.deepCopy();
      leftUnpairedUseRefs = sorted(leftUnpairedUseRefs);
      rightUnpairedUseRefs = sorted(rightUnpairedUseRefs);
    }

    static GeneralLinkPlan fixed(
        SourceScope scope,
        String leftUseRef,
        String rightUseRef,
        String pairKey,
        ObjectNode pairingClue) {
      return new GeneralLinkPlan(
          scope,
          leftUseRef,
          rightUseRef,
          pairKey,
          pairingClue,
          List.of(),
          List.of(),
          false);
    }

    static GeneralLinkPlan legacy(
        SourceScope scope, String leftUseRef, String rightUseRef, String pairKey) {
      return new GeneralLinkPlan(
          scope,
          leftUseRef,
          rightUseRef,
          pairKey,
          null,
          List.of(),
          List.of(),
          true);
    }

    static GeneralLinkPlan unresolved(
        SourceScope scope,
        List<String> leftUnpairedUseRefs,
        List<String> rightUnpairedUseRefs,
        String parentPairTaskRef) {
      return new GeneralLinkPlan(
          scope,
          "",
          "",
          parentPairTaskRef,
          null,
          leftUnpairedUseRefs,
          rightUnpairedUseRefs,
          false);
    }

    boolean unresolved() {
      return !leftUnpairedUseRefs.isEmpty() || !rightUnpairedUseRefs.isEmpty();
    }

    List<String> endpointUseRefs() {
      return List.of(leftUseRef, rightUseRef);
    }

    List<String> unpairedUseRefs() {
      return merge(leftUnpairedUseRefs, rightUnpairedUseRefs);
    }

    String stableOrder() {
      return unresolved() ? "~unresolved" : leftUseRef + "\u0000" + rightUseRef;
    }
  }

  private record Gap(String code, String detail) {
    ObjectNode modelJson() {
      return JSON.objectNode().put("code", code).put("detail", detail);
    }
  }

  private static boolean intersects(Collection<String> left, Collection<String> right) {
    if (left.isEmpty() || right.isEmpty()) return false;
    Collection<String> smallerValues = left.size() <= right.size() ? left : right;
    Collection<String> largerValues = left.size() <= right.size() ? right : left;
    if (smallerValues.size() <= 4) {
      for (String candidate : smallerValues)
        for (String value : largerValues)
          if (java.util.Objects.equals(candidate, value)) return true;
      return false;
    }
    Set<String> smaller = left.size() <= right.size() ? new LinkedHashSet<>(left) : new LinkedHashSet<>(right);
    Collection<String> larger = left.size() <= right.size() ? right : left;
    for (String value : larger) if (smaller.contains(value)) return true;
    return false;
  }

  private static List<String> merge(Collection<String> left, Collection<String> right) {
    LinkedHashSet<String> values = new LinkedHashSet<>(left);
    values.addAll(right);
    return values.stream().sorted().toList();
  }

  private static List<String> intersection(Collection<String> left, Collection<String> right) {
    TreeSet<String> values = new TreeSet<>(left);
    values.retainAll(new LinkedHashSet<>(right));
    return List.copyOf(values);
  }

  private static String canonicalHash(JsonNode value) {
    return UseTaskManifest.sha256(CODEC.encodeCanonical(value));
  }

  private static List<JsonNode> parseSourceExpression(String expression) {
    if (expression == null || expression.isBlank()) return List.of();
    if ((expression.startsWith("'") && expression.endsWith("'"))
        || (expression.startsWith("\"") && expression.endsWith("\""))) {
      char delimiter = expression.charAt(0);
      String raw = expression.substring(1, expression.length() - 1);
      if (raw.indexOf('\\') >= 0
          || raw.indexOf(delimiter) >= 0
          || raw.indexOf('\n') >= 0
          || raw.indexOf('\r') >= 0) return List.of();
      String[] tokens = raw.split(",", -1);
      List<JsonNode> result = new ArrayList<>();
      for (String token : tokens) {
        if (token.isEmpty()) return List.of();
        result.add(JSON.textNode(token));
      }
      return List.copyOf(result);
    }
    if ("true".equals(expression)) return List.of(JSON.booleanNode(true));
    if ("false".equals(expression)) return List.of(JSON.booleanNode(false));
    if ("null".equals(expression)) return List.of(JSON.nullNode());
    if (!expression.matches("-?(0|[1-9][0-9]*)") || "-0".equals(expression)) return List.of();
    BigInteger value = new BigInteger(expression);
    if (value.abs().compareTo(MAX_SAFE_INTEGER) > 0) return List.of();
    return List.of(JSON.numberNode(value.longValueExact()));
  }

  private static boolean supportedCurrentValue(JsonNode value) {
    if (value == null || !(value.isTextual() || value.isBoolean() || value.isNull() || value.isIntegralNumber())) {
      return false;
    }
    return !value.isIntegralNumber() || value.bigIntegerValue().abs().compareTo(MAX_SAFE_INTEGER) <= 0;
  }

  private static String suffix(String target) {
    int separator = target.lastIndexOf('.');
    return separator >= 0 ? target.substring(separator + 1) : target;
  }

  private static ObjectNode object(JsonNode value, String name) {
    if (!(value instanceof ObjectNode object)) throw new IllegalArgumentException(name + " must be an object");
    return object;
  }

  private static ArrayNode array(ObjectNode value, String field) {
    JsonNode child = value.get(field);
    if (!(child instanceof ArrayNode array)) throw new IllegalArgumentException(field + " must be an array");
    return array;
  }

  private static ArrayNode optionalArray(ObjectNode value, String field) {
    JsonNode child = value.get(field);
    return child == null || child.isNull() ? JSON.arrayNode() : array(value, field);
  }

  private static String text(ObjectNode value, String field) {
    JsonNode child = value.get(field);
    if (child == null || !child.isTextual() || child.textValue().isBlank()) {
      throw new IllegalArgumentException(field + " must be nonblank text");
    }
    return child.textValue();
  }

  private static String text(JsonNode value, String field) {
    if (!(value instanceof ObjectNode object)) throw new IllegalArgumentException(field + " must be an object field");
    return text(object, field);
  }

  private static String textAllowEmpty(ObjectNode value, String field) {
    JsonNode child = value.get(field);
    if (child == null || !child.isTextual()) throw new IllegalArgumentException(field + " must be text");
    return child.textValue();
  }

  private static String optionalText(ObjectNode value, String field) {
    JsonNode child = value.get(field);
    return child != null && child.isTextual() ? child.textValue() : "";
  }

  private static List<String> textList(ArrayNode values) {
    List<String> result = new ArrayList<>();
    Set<String> seen = new LinkedHashSet<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || value.textValue().isBlank()) throw new IllegalArgumentException("array value must be nonblank text");
      if (!seen.add(value.textValue())) throw new IllegalArgumentException("array contains duplicate text value");
      result.add(value.textValue());
    }
    return result.stream().sorted().toList();
  }
}
