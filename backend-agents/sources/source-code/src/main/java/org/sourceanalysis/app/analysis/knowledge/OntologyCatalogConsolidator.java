package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyWireContract;
import org.sourceanalysis.app.analysis.interpretation.ontology.PriorReferenceCatalog;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;

/** Deterministic, provenance-preserving consolidation of contract-valid ontology candidates. */
public final class OntologyCatalogConsolidator {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final Set<String> AUXILIARY =
      Set.of(
          "evidenceSelections",
          "facts",
          "conditions",
          "sourceBindings",
          "valueStages",
          "businessCandidates",
          "typeAssessments",
          "quantityComparisons",
          "locationReviews",
          "valueSummaries",
          "unknowns",
          "conflicts");

  private record Key(String taskRef, String category, String localId) implements Comparable<Key> {
    @Override
    public int compareTo(Key other) {
      int task = taskRef.compareTo(other.taskRef);
      if (task != 0) return task;
      int categoryOrder = category.compareTo(other.category);
      return categoryOrder != 0 ? categoryOrder : localId.compareTo(other.localId);
    }

    String encoded() {
      return taskRef + "\u001f" + category + "\u001f" + localId;
    }
  }

  private record Target(String taskRef, String category, String localId) {
    Key key() {
      return new Key(taskRef, category, localId);
    }
  }

  private record Amendment(String taskRef, ObjectNode record) {}

  private static final class Contribution {
    final Key key;
    final ObjectNode record;
    final boolean definition;
    final Map<String, Target> aliases;
    final List<ObjectNode> lineage = new ArrayList<>();
    String state = "ACTIVE";

    Contribution(Key key, ObjectNode record, boolean definition, Map<String, Target> aliases) {
      this.key = key;
      this.record = record.deepCopy();
      this.definition = definition;
      this.aliases = aliases;
    }
  }

  private static final class Link {
    final Contribution source;
    final String fieldPath;
    final String expectedCategory;
    final Key target;
    Key redirect;

    Link(Contribution source, String fieldPath, String expectedCategory, Key target) {
      this.source = source;
      this.fieldPath = fieldPath;
      this.expectedCategory = expectedCategory;
      this.target = target;
    }
  }

  private record DependentAction(String action, Key replacement) {}

  /**
   * Builds the P10 use-first review overlay without changing the strict v1 candidate consolidator.
   */
  public OntologyUseCatalogView consolidateUses(
      OntologyUseCheckpoint first,
      UseTaskManifest manifest,
      List<OntologyUsePublishedOutcome> pairOutcomes,
      ObjectNode catalog,
      ObjectNode admission) {
    return OntologyUseCatalogConsumer.consolidate(first, manifest, pairOutcomes, catalog, admission);
  }

  public ObjectNode consolidate(
      OntologyRoundResultSet singleRound, OntologyRoundResultSet pairRound) {
    List<OntologyJobOutcome> outcomes = complete(singleRound, pairRound);
    Map<Key, Contribution> values = new LinkedHashMap<>();
    List<Amendment> amendments = new ArrayList<>();
    List<Contribution> correspondences = new ArrayList<>();

    for (OntologyJobOutcome outcome : outcomes) {
      ObjectNode response = outcome.response();
      Map<String, Target> aliases = aliases(outcome);
      ObjectNode ontology = response.path("ontology") instanceof ObjectNode node ? node : null;
      if (ontology != null) {
        for (String category : OntologyWireContract.ONTOLOGY_CATEGORIES) {
          for (JsonNode item : array(ontology, category)) {
            add(values, outcome.taskRef(), category, "localId", item, true, aliases);
          }
        }
      }
      for (String category : AUXILIARY) {
        String idField = idField(category);
        for (JsonNode item : array(response, category)) {
          add(values, outcome.taskRef(), category, idField, item, false, aliases);
        }
      }
      for (JsonNode item : array(response, "correspondences")) {
        Contribution contribution =
            add(values, outcome.taskRef(), "correspondences", "localId", item, false, aliases);
        if (contribution != null) correspondences.add(contribution);
      }
      for (JsonNode item : array(response, "amendments")) {
        if (item instanceof ObjectNode record)
          amendments.add(new Amendment(outcome.taskRef(), record.deepCopy()));
      }
    }

    ArrayNode generatedConflicts = JsonNodeFactory.instance.arrayNode();
    List<Link> links = collectLinks(values);
    applyAmendments(values, amendments, links, generatedConflicts);

    Map<Key, Key> parent = parents(values.values());
    Set<Key> contradictory = contradictory(correspondences, values, links, generatedConflicts);
    for (Contribution correspondence : correspondences) {
      ObjectNode pair = correspondence.record;
      if (!unconditional(correspondence)
          || !"SAME_BUSINESS_TYPE".equals(pair.path("decision").asText())) continue;
      Key left = effectiveCorrespondenceTarget(correspondence, "left", links);
      Key right = effectiveCorrespondenceTarget(correspondence, "right", links);
      if (contradictory.contains(correspondence.key)
          || !activeObjectType(values.get(left))
          || !activeObjectType(values.get(right))) continue;
      union(parent, left, right);
    }
    for (Contribution correspondence : correspondences) {
      if (contradictory.contains(correspondence.key)) {
        quarantine(correspondence, "CONTRADICTORY_CORRESPONDENCE", null);
      }
    }

    Map<Key, String> catalogIds = catalogIds(values.values(), parent);

    ObjectNode out = JsonNodeFactory.instance.objectNode();
    out.put("schemaVersion", "ontology-catalog-v1");
    out.put("publicationState", "CANDIDATE_UNREVIEWED");
    emitDefinitions(out.putArray("records"), values.values(), parent, catalogIds);
    emitAuxiliary(out.putArray("auxiliaryRecords"), values.values());
    emitCorrespondences(out.putArray("correspondences"), correspondences, catalogIds);
    emitResolved(out.putArray("resolvedReferences"), links, catalogIds);
    emitAmendments(out.putArray("amendments"), amendments, values);
    out.set("conflicts", generatedConflicts);

    ObjectNode coverage = out.putObject("coverage");
    coverage.put("singleExecutionComplete", singleRound.executionComplete());
    coverage.put("pairExecutionComplete", pairRound.executionComplete());
    coverage.put(
        "definitionContributions",
        values.values().stream().filter(value -> value.definition).count());
    coverage.put("unreviewed", true);
    ArrayNode isolated = out.putArray("isolatedFailures");
    Set<String> complete = new HashSet<>();
    for (OntologyJobOutcome value : outcomes) complete.add(value.taskRef());
    List<OntologyJobOutcome> every = new ArrayList<>();
    every.addAll(singleRound.outcomes());
    every.addAll(pairRound.outcomes());
    every.sort(Comparator.comparing(OntologyJobOutcome::taskRef));
    for (OntologyJobOutcome value : every)
      if (!complete.contains(value.taskRef())) {
        isolated.addObject().put("taskRef", value.taskRef()).put("status", value.status().name());
      }
    return out;
  }

  private static List<OntologyJobOutcome> complete(
      OntologyRoundResultSet singles, OntologyRoundResultSet pairs) {
    List<OntologyJobOutcome> result = new ArrayList<>();
    for (OntologyJobOutcome outcome : concat(singles.outcomes(), pairs.outcomes())) {
      if (outcome.contractComplete()
          && (outcome.status() == OntologyJobOutcome.Status.SUCCEEDED
              || outcome.status() == OntologyJobOutcome.Status.REUSED)
          && outcome.response() != null) result.add(outcome);
    }
    result.sort(Comparator.comparing(OntologyJobOutcome::taskRef));
    return result;
  }

  private static Collection<OntologyJobOutcome> concat(
      List<OntologyJobOutcome> first, List<OntologyJobOutcome> second) {
    List<OntologyJobOutcome> result = new ArrayList<>(first);
    result.addAll(second);
    return result;
  }

  private static Contribution add(
      Map<Key, Contribution> values,
      String task,
      String category,
      String idField,
      JsonNode item,
      boolean definition,
      Map<String, Target> aliases) {
    if (!(item instanceof ObjectNode record)) return null;
    String id = record.path(idField).asText();
    if (id.isBlank()) return null;
    Key key = new Key(task, category, id);
    Contribution value = new Contribution(key, record, definition, aliases);
    return values.putIfAbsent(key, value) == null ? value : values.get(key);
  }

  private static Map<Key, Key> parents(Collection<Contribution> values) {
    Map<Key, Key> result = new HashMap<>();
    for (Contribution value : values) if (value.definition) result.put(value.key, value.key);
    return result;
  }

  private static Set<Key> contradictory(
      List<Contribution> pairs,
      Map<Key, Contribution> values,
      List<Link> links,
      ArrayNode conflicts) {
    List<Contribution> ordered = new ArrayList<>(pairs);
    ordered.sort(Comparator.comparing(value -> value.key));

    Map<Key, Key> provisional = new HashMap<>();
    for (Contribution value : values.values()) {
      if (activeObjectType(value)) provisional.put(value.key, value.key);
    }
    for (Contribution source : ordered) {
      if (!unconditional(source)
          || !"SAME_BUSINESS_TYPE".equals(source.record.path("decision").asText())) continue;
      Key left = effectiveCorrespondenceTarget(source, "left", links);
      Key right = effectiveCorrespondenceTarget(source, "right", links);
      if (provisional.containsKey(left) && provisional.containsKey(right))
        union(provisional, left, right);
    }

    Map<Key, Contribution> conflictingDifferences = new HashMap<>();
    for (Contribution source : ordered) {
      if (!unconditional(source)
          || !"DIFFERENT_BUSINESS_TYPE".equals(source.record.path("decision").asText())) continue;
      Key left = effectiveCorrespondenceTarget(source, "left", links);
      Key right = effectiveCorrespondenceTarget(source, "right", links);
      if (!provisional.containsKey(left) || !provisional.containsKey(right)) continue;
      Key leftComponent = find(provisional, left);
      if (leftComponent.equals(find(provisional, right))) {
        conflictingDifferences.putIfAbsent(leftComponent, source);
      }
    }
    if (conflictingDifferences.isEmpty()) return Set.of();

    Set<Key> result = new HashSet<>();
    List<Key> components = new ArrayList<>(conflictingDifferences.keySet());
    components.sort(Comparator.naturalOrder());
    for (Key component : components) {
      List<Contribution> implicated = new ArrayList<>();
      for (Contribution source : ordered) {
        if (!unconditional(source)) continue;
        String decision = source.record.path("decision").asText();
        if (!"SAME_BUSINESS_TYPE".equals(decision) && !"DIFFERENT_BUSINESS_TYPE".equals(decision))
          continue;
        Key left = effectiveCorrespondenceTarget(source, "left", links);
        Key right = effectiveCorrespondenceTarget(source, "right", links);
        if (!provisional.containsKey(left) || !provisional.containsKey(right)) continue;
        Key leftComponent = find(provisional, left);
        Key rightComponent = find(provisional, right);
        boolean sameInComponent =
            "SAME_BUSINESS_TYPE".equals(decision)
                && component.equals(leftComponent)
                && leftComponent.equals(rightComponent);
        boolean conflictingDifference =
            "DIFFERENT_BUSINESS_TYPE".equals(decision)
                && component.equals(leftComponent)
                && leftComponent.equals(rightComponent);
        if (!sameInComponent && !conflictingDifference) continue;
        result.add(source.key);
        implicated.add(source);
      }

      Contribution difference = conflictingDifferences.get(component);
      Key left = effectiveCorrespondenceTarget(difference, "left", links);
      Key right = effectiveCorrespondenceTarget(difference, "right", links);
      ObjectNode conflict = conflicts.addObject();
      conflict.put("code", "CONTRADICTORY_CORRESPONDENCE");
      conflict.put("effectiveState", "QUARANTINED");
      conflict.put("quarantine", true);
      conflict.put("leftRef", left.encoded());
      conflict.put("rightRef", right.encoded());
      ArrayNode taskRefs = conflict.putArray("implicatedPairTaskRefs");
      Set<String> distinctTaskRefs = new LinkedHashSet<>();
      for (Contribution source : implicated) distinctTaskRefs.add(source.key.taskRef);
      for (String taskRef : distinctTaskRefs) taskRefs.add(taskRef);
    }
    return result;
  }

  private static boolean activeObjectType(Contribution value) {
    return value != null
        && value.definition
        && "objectTypes".equals(value.key.category)
        && "ACTIVE".equals(value.state);
  }

  private static boolean unconditional(Contribution correspondence) {
    return "ACTIVE".equals(correspondence.state)
        && array(correspondence.record, "conditionRefs").isEmpty();
  }

  private static Key correspondenceTarget(ObjectNode pair, String side) {
    String task = pair.path(side + "TaskRef").asText();
    String id = pair.path(side + "ObjectRef").asText();
    return task.isBlank() || id.isBlank() ? null : new Key(task, "objectTypes", id);
  }

  private static Key effectiveCorrespondenceTarget(
      Contribution correspondence, String side, List<Link> links) {
    Key target = correspondenceTarget(correspondence.record, side);
    if (target == null) return null;
    String fieldPath = correspondence.key.encoded() + "." + side + "ObjectRef";
    for (Link link : links) {
      if (link.source == correspondence
          && fieldPath.equals(link.fieldPath)
          && "objectTypes".equals(link.expectedCategory)) {
        return link.redirect == null ? target : link.redirect;
      }
    }
    return target;
  }

  private static String pairKey(Key left, Key right) {
    return left.compareTo(right) <= 0
        ? left.encoded() + "|" + right.encoded()
        : right.encoded() + "|" + left.encoded();
  }

  private static Key find(Map<Key, Key> parent, Key value) {
    Key root = parent.get(value);
    if (root == null || root.equals(value)) return value;
    Key result = find(parent, root);
    parent.put(value, result);
    return result;
  }

  private static void union(Map<Key, Key> parent, Key left, Key right) {
    left = find(parent, left);
    right = find(parent, right);
    if (left.equals(right)) return;
    if (left.compareTo(right) < 0) parent.put(right, left);
    else parent.put(left, right);
  }

  private static List<Link> collectLinks(Map<Key, Contribution> values) {
    List<Link> result = new ArrayList<>();
    for (Contribution value : values.values()) collect(value, values, result);
    return result;
  }

  private static void collect(Contribution value, Map<Key, Contribution> values, List<Link> into) {
    ObjectNode record = value.record;
    String prefix = value.key.encoded() + ".";
    common(value, values, into, record, prefix);
    switch (value.key.category) {
      case "facts" ->
          link(
              value,
              values,
              into,
              prefix + "evidenceSelectionRef",
              "evidenceSelections",
              record.path("evidenceSelectionRef").asText());
      case "conditions" -> {
        links(
            value,
            values,
            into,
            prefix + "childConditionRefs",
            "conditions",
            array(record, "childConditionRefs"));
        expression(value, values, into, record.path("expression"), prefix + "expression");
      }
      case "sourceBindings" ->
          links(value, values, into, prefix + "factRefs", "facts", array(record, "factRefs"));
      case "valueStages" -> {
        link(
            value,
            values,
            into,
            prefix + "bindingRef",
            "sourceBindings",
            record.path("bindingRef").asText());
        links(
            value,
            values,
            into,
            prefix + "applicableConditionRefs",
            "conditions",
            array(record, "applicableConditionRefs"));
      }
      case "businessCandidates" ->
          links(
              value,
              values,
              into,
              prefix + "typeConditions",
              "conditions",
              array(record, "typeConditions"));
      case "typeAssessments" -> {
        link(
            value,
            values,
            into,
            prefix + "candidateRef",
            "businessCandidates",
            record.path("candidateRef").asText());
        scoped(value, values, into, record.path("definitionRef"), prefix + "definitionRef");
        link(
            value,
            values,
            into,
            prefix + "mergeIntoCandidateRef",
            "businessCandidates",
            record.path("mergeIntoCandidateRef").asText());
      }
      case "quantityComparisons" -> {
        link(
            value,
            values,
            into,
            prefix + "leftQuantityRef",
            "measures",
            record.path("leftQuantityRef").asText());
        link(
            value,
            values,
            into,
            prefix + "rightQuantityRef",
            "measures",
            record.path("rightQuantityRef").asText());
        links(
            value,
            values,
            into,
            prefix + "conditionRefs",
            "conditions",
            array(record, "conditionRefs"));
        decision(value, values, into, record.path("difference"), prefix + "difference");
        decision(value, values, into, record.path("ratio"), prefix + "ratio");
      }
      case "locationReviews" -> {
        links(
            value,
            values,
            into,
            prefix + "readBindings",
            "sourceBindings",
            array(record, "readBindings"));
        links(
            value,
            values,
            into,
            prefix + "writeBindings",
            "sourceBindings",
            array(record, "writeBindings"));
        links(
            value,
            values,
            into,
            prefix + "quantityRefs",
            "measures",
            array(record, "quantityRefs"));
        for (int i = 0; i < array(record, "orderingClaims").size(); i++) {
          JsonNode claim = array(record, "orderingClaims").get(i);
          link(
              value,
              values,
              into,
              prefix + "orderingClaims[" + i + "].guard",
              "conditions",
              claim.path("guard").asText());
          links(
              value,
              values,
              into,
              prefix + "orderingClaims[" + i + "].basisRefs",
              "facts",
              array(claim, "basisRefs"));
        }
      }
      case "valueSummaries" -> {
        link(
            value,
            values,
            into,
            prefix + "quantityRef",
            "measures",
            record.path("quantityRef").asText());
        links(value, values, into, prefix + "stageRefs", "valueStages", array(record, "stageRefs"));
        links(
            value,
            values,
            into,
            prefix + "sourceFactRefs",
            "facts",
            array(record, "sourceFactRefs"));
      }
      case "unknowns" ->
          scoped(value, values, into, record.path("subjectRef"), prefix + "subjectRef");
      case "conflicts" -> {
        for (int i = 0; i < array(record, "subjectRefs").size(); i++)
          scoped(
              value,
              values,
              into,
              array(record, "subjectRefs").get(i),
              prefix + "subjectRefs[" + i + "]");
      }
      case "correspondences" -> {
        external(
            value,
            values,
            into,
            prefix + "leftObjectRef",
            record.path("leftTaskRef").asText(),
            "objectTypes",
            record.path("leftObjectRef").asText());
        external(
            value,
            values,
            into,
            prefix + "rightObjectRef",
            record.path("rightTaskRef").asText(),
            "objectTypes",
            record.path("rightObjectRef").asText());
        JsonNode prior = record.path("priorEntityRefs");
        ArrayNode leftPrior = array(prior, "left");
        for (int i = 0; i < leftPrior.size(); i++)
          external(
              value,
              values,
              into,
              prefix + "priorEntityRefs.left[" + i + "]",
              record.path("leftTaskRef").asText(),
              "objectTypes",
              leftPrior.get(i).asText());
        ArrayNode rightPrior = array(prior, "right");
        for (int i = 0; i < rightPrior.size(); i++)
          external(
              value,
              values,
              into,
              prefix + "priorEntityRefs.right[" + i + "]",
              record.path("rightTaskRef").asText(),
              "objectTypes",
              rightPrior.get(i).asText());
      }
      case "objectTypes" -> {
        link(
            value,
            values,
            into,
            prefix + "baseObjectRef",
            "objectTypes",
            record.path("baseObjectRef").asText());
        links(
            value,
            values,
            into,
            prefix + "candidateRefs",
            "businessCandidates",
            array(record, "candidateRefs"));
        for (int i = 0; i < array(record, "typeDiscriminators").size(); i++) {
          JsonNode discriminator = array(record, "typeDiscriminators").get(i);
          expression(
              value,
              values,
              into,
              discriminator.path("expression"),
              prefix + "typeDiscriminators[" + i + "].expression");
          links(
              value,
              values,
              into,
              prefix + "typeDiscriminators[" + i + "].factRefs",
              "facts",
              array(discriminator, "factRefs"));
        }
      }
      case "identityCandidates" ->
          link(
              value,
              values,
              into,
              prefix + "objectRef",
              "objectTypes",
              record.path("objectRef").asText());
      case "properties" -> {
        link(
            value,
            values,
            into,
            prefix + "ownerObjectRef",
            "objectTypes",
            record.path("ownerObjectRef").asText());
        links(
            value,
            values,
            into,
            prefix + "readConditionRefs",
            "conditions",
            array(record, "readConditionRefs"));
        links(
            value,
            values,
            into,
            prefix + "writeConditionRefs",
            "conditions",
            array(record, "writeConditionRefs"));
      }
      case "relations" -> {
        link(
            value,
            values,
            into,
            prefix + "sourceObjectRef",
            "objectTypes",
            record.path("sourceObjectRef").asText());
        link(
            value,
            values,
            into,
            prefix + "targetObjectRef",
            "objectTypes",
            record.path("targetObjectRef").asText());
        link(
            value,
            values,
            into,
            prefix + "sourceCandidateRef",
            "businessCandidates",
            record.path("sourceCandidateRef").asText());
        link(
            value,
            values,
            into,
            prefix + "targetCandidateRef",
            "businessCandidates",
            record.path("targetCandidateRef").asText());
        links(
            value,
            values,
            into,
            prefix + "cardinality.basisRefs",
            "facts",
            array(record.path("cardinality"), "basisRefs"));
      }
      case "actions" -> {
        links(
            value,
            values,
            into,
            prefix + "participantObjectRefs",
            "objectTypes",
            array(record, "participantObjectRefs"));
        links(
            value,
            values,
            into,
            prefix + "inputRefs",
            "sourceBindings",
            array(record, "inputRefs"));
        links(
            value,
            values,
            into,
            prefix + "outputRefs",
            "sourceBindings",
            array(record, "outputRefs"));
        links(
            value,
            values,
            into,
            prefix + "preconditionRefs",
            "conditions",
            array(record, "preconditionRefs"));
        links(value, values, into, prefix + "ruleRefs", "rules", array(record, "ruleRefs"));
      }
      case "rules" -> {
        links(value, values, into, prefix + "actionRefs", "actions", array(record, "actionRefs"));
        links(
            value, values, into, prefix + "objectRefs", "objectTypes", array(record, "objectRefs"));
        links(
            value,
            values,
            into,
            prefix + "configurationRefs",
            "sourceBindings",
            array(record, "configurationRefs"));
        links(
            value,
            values,
            into,
            prefix + "loopConditionRefs",
            "conditions",
            array(record, "loopConditionRefs"));
        expression(value, values, into, record.path("predicate"), prefix + "predicate");
      }
      case "processes" -> {
        links(value, values, into, prefix + "actionRefs", "actions", array(record, "actionRefs"));
        links(
            value,
            values,
            into,
            prefix + "entryConditionRefs",
            "conditions",
            array(record, "entryConditionRefs"));
        links(
            value,
            values,
            into,
            prefix + "exitConditionRefs",
            "conditions",
            array(record, "exitConditionRefs"));
        for (int i = 0; i < array(record, "stages").size(); i++) {
          JsonNode stage = array(record, "stages").get(i);
          links(
              value,
              values,
              into,
              prefix + "stages[" + i + "].actionRefs",
              "actions",
              array(stage, "actionRefs"));
          links(
              value,
              values,
              into,
              prefix + "stages[" + i + "].conditionRefs",
              "conditions",
              array(stage, "conditionRefs"));
          links(
              value,
              values,
              into,
              prefix + "stages[" + i + "].factRefs",
              "facts",
              array(stage, "factRefs"));
        }
        for (int i = 0; i < array(record, "transitions").size(); i++)
          links(
              value,
              values,
              into,
              prefix + "transitions[" + i + "].conditionRefs",
              "conditions",
              array(array(record, "transitions").get(i), "conditionRefs"));
      }
      case "dimensions" -> {
        link(
            value,
            values,
            into,
            prefix + "observedObjectRef",
            "objectTypes",
            record.path("observedObjectRef").asText());
        links(
            value,
            values,
            into,
            prefix + "propertyRefs",
            "properties",
            array(record, "propertyRefs"));
        links(
            value,
            values,
            into,
            prefix + "relationRefs",
            "relations",
            array(record, "relationRefs"));
      }
      case "measures" -> {
        links(
            value, values, into, prefix + "objectRefs", "objectTypes", array(record, "objectRefs"));
        links(
            value,
            values,
            into,
            prefix + "sourceBindingRefs",
            "sourceBindings",
            array(record, "sourceBindingRefs"));
        links(
            value,
            values,
            into,
            prefix + "selfBindingRefs",
            "sourceBindings",
            array(record, "selfBindingRefs"));
        links(
            value,
            values,
            into,
            prefix + "directInputBindings",
            "sourceBindings",
            array(record, "directInputBindings"));
        links(value, values, into, prefix + "stageRefs", "valueStages", array(record, "stageRefs"));
        links(
            value,
            values,
            into,
            prefix + "filterConditionRefs",
            "conditions",
            array(record, "filterConditionRefs"));
        links(
            value,
            values,
            into,
            prefix + "joinRelationRefs",
            "relations",
            array(record, "joinRelationRefs"));
        expression(value, values, into, record.path("expression"), prefix + "expression");
      }
      case "metrics" -> {
        links(
            value, values, into, prefix + "measureRefs", "measures", array(record, "measureRefs"));
        links(
            value, values, into, prefix + "operandRefs", "measures", array(record, "operandRefs"));
        links(
            value,
            values,
            into,
            prefix + "dimensionRefs",
            "dimensions",
            array(record, "dimensionRefs"));
        links(
            value,
            values,
            into,
            prefix + "filterConditionRefs",
            "conditions",
            array(record, "filterConditionRefs"));
        links(
            value,
            values,
            into,
            prefix + "comparisonRefs",
            "quantityComparisons",
            array(record, "comparisonRefs"));
        expression(value, values, into, record.path("expression"), prefix + "expression");
      }
      default -> {}
    }
  }

  private static void common(
      Contribution source,
      Map<Key, Contribution> values,
      List<Link> links,
      ObjectNode record,
      String prefix) {
    links(
        source,
        values,
        links,
        prefix + "conditionRefs",
        "conditions",
        array(record, "conditionRefs"));
    links(source, values, links, prefix + "factRefs", "facts", array(record, "factRefs"));
  }

  private static void decision(
      Contribution source,
      Map<Key, Contribution> values,
      List<Link> links,
      JsonNode decision,
      String path) {
    link(
        source, values, links, path + ".metricRef", "metrics", decision.path("metricRef").asText());
  }

  private static void expression(
      Contribution source,
      Map<Key, Contribution> values,
      List<Link> links,
      JsonNode expression,
      String path) {
    if (!expression.isObject()) return;
    link(
        source,
        values,
        links,
        path + ".resultBindingRef",
        "sourceBindings",
        expression.path("resultBindingRef").asText());
    links(
        source,
        values,
        links,
        path + ".conditionRefs",
        "conditions",
        array(expression, "conditionRefs"));
    ArrayNode operands = array(expression, "operands");
    for (int i = 0; i < operands.size(); i++) {
      JsonNode operand = operands.get(i);
      if ("BINDING".equals(operand.path("kind").asText()))
        link(
            source,
            values,
            links,
            path + ".operands[" + i + "].bindingRef",
            "sourceBindings",
            operand.path("bindingRef").asText());
      if ("MEASURE".equals(operand.path("kind").asText()))
        link(
            source,
            values,
            links,
            path + ".operands[" + i + "].measureRef",
            "measures",
            operand.path("measureRef").asText());
      if ("EXPRESSION".equals(operand.path("kind").asText()))
        expression(
            source,
            values,
            links,
            operand.path("expression"),
            path + ".operands[" + i + "].expression");
    }
  }

  private static void links(
      Contribution source,
      Map<Key, Contribution> values,
      List<Link> into,
      String path,
      String category,
      ArrayNode refs) {
    for (int i = 0; i < refs.size(); i++)
      link(source, values, into, path + "[" + i + "]", category, refs.get(i).asText());
  }

  private static void link(
      Contribution source,
      Map<Key, Contribution> values,
      List<Link> into,
      String path,
      String category,
      String ref) {
    if (ref == null || ref.isBlank()) return;
    Target alias = source.aliases.get(ref);
    Key target =
        alias == null
            ? new Key(source.key.taskRef, category, ref)
            : category.equals(alias.category) ? alias.key() : null;
    if (target != null) into.add(new Link(source, path, category, target));
  }

  private static void external(
      Contribution source,
      Map<Key, Contribution> values,
      List<Link> into,
      String path,
      String task,
      String category,
      String id) {
    if (!task.isBlank() && !id.isBlank())
      into.add(new Link(source, path, category, new Key(task, category, id)));
  }

  private static void scoped(
      Contribution source,
      Map<Key, Contribution> values,
      List<Link> into,
      JsonNode ref,
      String path) {
    if (ref == null || !ref.isObject()) return;
    String task = ref.path("taskRef").asText();
    String category = ref.path("category").asText();
    String id = ref.path("localId").asText();
    if (!task.isBlank() && !category.isBlank() && !id.isBlank())
      into.add(new Link(source, path, category, new Key(task, category, id)));
  }

  private static void applyAmendments(
      Map<Key, Contribution> values,
      List<Amendment> amendments,
      List<Link> links,
      ArrayNode conflicts) {
    Map<Key, List<Amendment>> grouped = new LinkedHashMap<>();
    for (Amendment amendment : amendments) {
      Key target = scopedKey(amendment.record.path("targetTaskScopedRef"));
      if (target == null || !values.containsKey(target)) {
        conflict(conflicts, "AMENDMENT_TARGET_UNKNOWN", target, null);
      } else grouped.computeIfAbsent(target, ignored -> new ArrayList<>()).add(amendment);
    }
    Map<Key, Map<Key, DependentAction>> explicit = new HashMap<>();
    for (Map.Entry<Key, List<Amendment>> entry : grouped.entrySet()) {
      Key target = entry.getKey();
      List<Amendment> changes = entry.getValue();
      Set<String> destructive = new LinkedHashSet<>();
      for (Amendment amendment : changes) {
        String operation = amendment.record.path("operation").asText();
        if ("RETRACT".equals(operation) || "REPLACE".equals(operation))
          destructive.add(operation + ":" + replacementKey(amendment.record));
      }
      if (destructive.size() > 1) {
        quarantine(values.get(target), "CONFLICTING_AMENDMENTS", null);
        conflict(conflicts, "CONFLICTING_AMENDMENTS", target, null);
        continue;
      }
      for (Amendment amendment : changes) {
        String operation = amendment.record.path("operation").asText();
        Contribution changed = values.get(target);
        Key replacement = replacementKey(amendment.record);
        if ("REPLACE".equals(operation)
            && (replacement == null
                || !replacement.category.equals(target.category)
                || !values.containsKey(replacement))) {
          quarantine(changed, "INVALID_REPLACEMENT", null);
          conflict(conflicts, "INVALID_REPLACEMENT", target, replacement);
          continue;
        }
        if ("RETRACT".equals(operation) || "REPLACE".equals(operation)) {
          changed.state = "RETRACTED";
          lineage(changed, operation, amendment.taskRef, target, replacement);
          if (replacement != null)
            lineage(values.get(replacement), "REPLACES", amendment.taskRef, target, replacement);
        } else lineage(changed, operation, amendment.taskRef, target, replacement);
        for (JsonNode action : array(amendment.record, "dependentRefActions")) {
          Key dependent = scopedKey(action.path("dependentRef"));
          if (dependent == null || !values.containsKey(dependent)) continue;
          String kind = action.path("action").asText();
          Map<Key, DependentAction> actions =
              explicit.computeIfAbsent(target, ignored -> new HashMap<>());
          DependentAction prior =
              actions.putIfAbsent(dependent, new DependentAction(kind, replacement));
          if (prior != null
              && (!prior.action.equals(kind)
                  || !java.util.Objects.equals(prior.replacement, replacement))) {
            quarantine(values.get(dependent), "CONFLICTING_DEPENDENT_ACTIONS", null);
            conflict(conflicts, "CONFLICTING_DEPENDENT_ACTIONS", dependent, target);
          }
        }
      }
    }
    boolean changed;
    do {
      changed = false;
      for (Link link : links) {
        if (!"ACTIVE".equals(link.source.state)) continue;
        Contribution target = values.get(link.target);
        if (target == null || "ACTIVE".equals(target.state)) continue;
        DependentAction action = explicit.getOrDefault(link.target, Map.of()).get(link.source.key);
        if (action != null
            && "REDIRECT".equals(action.action)
            && action.replacement != null
            && action.replacement.category.equals(link.expectedCategory)
            && values.containsKey(action.replacement)
            && "ACTIVE".equals(values.get(action.replacement).state)) {
          link.redirect = action.replacement;
          lineage(
              link.source, "REDIRECT", link.source.key.taskRef, link.target, action.replacement);
          continue;
        }
        quarantine(link.source, "DEPENDENCY_WITHDRAWN_OR_AMBIGUOUS", link.target);
        changed = true;
      }
    } while (changed);
  }

  private static Key replacementKey(ObjectNode amendment) {
    return scopedKey(amendment.path("replacementRecordRef"));
  }

  private static Key scopedKey(JsonNode value) {
    if (value == null || !value.isObject()) return null;
    String task = value.path("taskRef").asText();
    String category = value.path("category").asText();
    String local = value.path("localId").asText();
    return task.isBlank() || category.isBlank() || local.isBlank()
        ? null
        : new Key(task, category, local);
  }

  private static void quarantine(Contribution value, String reason, Key target) {
    if (value == null || "RETRACTED".equals(value.state)) return;
    if (!"QUARANTINED".equals(value.state)) value.state = "QUARANTINED";
    lineage(value, reason, value.key.taskRef, target, null);
  }

  private static void lineage(
      Contribution value, String event, String amendmentTask, Key target, Key replacement) {
    ObjectNode row = JsonNodeFactory.instance.objectNode();
    row.put("event", event);
    row.put("amendmentTaskRef", amendmentTask);
    if (target != null) scoped(row.putObject("target"), target);
    if (replacement != null) scoped(row.putObject("replacement"), replacement);
    value.lineage.add(row);
  }

  private static void conflict(ArrayNode target, String code, Key left, Key right) {
    ObjectNode conflict = target.addObject();
    conflict.put("code", code);
    conflict.put("effectiveState", "QUARANTINED");
    if (left != null) conflict.put("leftRef", left.encoded());
    if (right != null) conflict.put("rightRef", right.encoded());
  }

  private static Map<Key, String> catalogIds(
      Collection<Contribution> values, Map<Key, Key> parent) {
    Map<Key, List<Contribution>> groups = new LinkedHashMap<>();
    for (Contribution value : values)
      if (value.definition) {
        groups.computeIfAbsent(find(parent, value.key), ignored -> new ArrayList<>()).add(value);
      }
    Map<Key, String> result = new HashMap<>();
    for (List<Contribution> group : groups.values()) {
      group.sort(Comparator.comparing(value -> value.key));
      StringBuilder material = new StringBuilder();
      for (Contribution item : group) material.append('|').append(item.key.encoded());
      String id = "catalog-" + sha(material.toString());
      for (Contribution item : group) result.put(item.key, id);
    }
    return result;
  }

  private static void emitDefinitions(
      ArrayNode out, Collection<Contribution> values, Map<Key, Key> parent, Map<Key, String> ids) {
    Map<Key, List<Contribution>> groups = new LinkedHashMap<>();
    for (Contribution value : values)
      if (value.definition)
        groups.computeIfAbsent(find(parent, value.key), ignored -> new ArrayList<>()).add(value);
    List<List<Contribution>> ordered = new ArrayList<>(groups.values());
    for (List<Contribution> group : ordered) group.sort(Comparator.comparing(value -> value.key));
    ordered.sort(Comparator.comparing(group -> group.get(0).key));
    for (List<Contribution> group : ordered) {
      Contribution first = group.get(0);
      ObjectNode entry = out.addObject();
      entry.put("catalogId", ids.get(first.key));
      scoped(entry.putObject("taskScopedRef"), first.key);
      entry.set("record", first.record.deepCopy());
      entry.put("publicationState", "CANDIDATE_UNREVIEWED");
      entry.put("effectiveState", first.state);
      entry.set("revisionLineage", lineage(first));
      ArrayNode originals = entry.putArray("originals");
      for (Contribution source : group) {
        ObjectNode original = originals.addObject();
        scoped(original.putObject("taskScopedRef"), source.key);
        original.set("record", source.record.deepCopy());
        original.put("effectiveState", source.state);
        original.set("revisionLineage", lineage(source));
      }
    }
  }

  private static void emitAuxiliary(ArrayNode out, Collection<Contribution> values) {
    List<Contribution> ordered =
        values.stream()
            .filter(value -> !value.definition && AUXILIARY.contains(value.key.category))
            .sorted(Comparator.comparing(value -> value.key))
            .toList();
    for (Contribution value : ordered) {
      ObjectNode entry = out.addObject();
      entry.put(
          "recordRef",
          value.key.taskRef + ":" + value.key.category + ":" + sha(value.key.encoded()));
      entry.put("taskRef", value.key.taskRef);
      entry.put("category", value.key.category);
      scoped(entry.putObject("taskScopedRef"), value.key);
      entry.set("record", value.record.deepCopy());
      entry.put("publicationState", "CANDIDATE_UNREVIEWED");
      entry.put("effectiveState", value.state);
      entry.set("revisionLineage", lineage(value));
    }
  }

  private static void emitCorrespondences(
      ArrayNode out, List<Contribution> values, Map<Key, String> ids) {
    values.sort(Comparator.comparing(value -> value.key));
    for (Contribution value : values) {
      ObjectNode copy = value.record.deepCopy();
      Key left = correspondenceTarget(copy, "left");
      Key right = correspondenceTarget(copy, "right");
      if (left != null && ids.containsKey(left)) copy.put("leftCatalogRef", ids.get(left));
      if (right != null && ids.containsKey(right)) copy.put("rightCatalogRef", ids.get(right));
      copy.put("publicationState", "CANDIDATE_UNREVIEWED");
      copy.put("effectiveState", value.state);
      copy.set("revisionLineage", lineage(value));
      out.add(copy);
    }
  }

  private static void emitResolved(ArrayNode out, List<Link> links, Map<Key, String> ids) {
    links.sort(
        Comparator.comparing((Link value) -> value.source.key)
            .thenComparing(value -> value.fieldPath)
            .thenComparing(value -> value.target));
    Set<String> emitted = new HashSet<>();
    for (Link link : links) {
      String signature =
          link.source.key.encoded() + "\u0000" + link.fieldPath + "\u0000" + link.target.encoded();
      if (!emitted.add(signature)) continue;
      ObjectNode value = out.addObject();
      value.put("fieldPath", link.fieldPath);
      scoped(value.putObject("source"), link.source.key);
      scoped(value.putObject("target"), link.target);
      if (ids.containsKey(link.target)) value.put("catalogId", ids.get(link.target));
      if (link.redirect != null) scoped(value.putObject("redirectTarget"), link.redirect);
    }
  }

  private static void emitAmendments(
      ArrayNode out, List<Amendment> amendments, Map<Key, Contribution> values) {
    amendments.sort(
        Comparator.comparing(Amendment::taskRef)
            .thenComparing(value -> value.record.path("operation").asText()));
    for (Amendment value : amendments) {
      ObjectNode entry = out.addObject();
      entry.put("taskRef", value.taskRef);
      entry.put("publicationState", "CANDIDATE_UNREVIEWED");
      entry.set("amendment", value.record.deepCopy());
      Key target = scopedKey(value.record.path("targetTaskScopedRef"));
      ObjectNode lineage = entry.putObject("revisionLineage");
      lineage.put("operation", value.record.path("operation").asText());
      if (target != null) scoped(lineage.putObject("target"), target);
      Contribution contribution = target == null ? null : values.get(target);
      lineage.put("effectiveState", contribution == null ? "QUARANTINED" : contribution.state);
    }
  }

  private static Map<String, Target> aliases(OntologyJobOutcome outcome) {
    JsonNode request = outcome.preparedSnapshot().path("request");
    String encoded = request.path("untrustedInputJsonBase64").asText();
    if (encoded.isBlank()) encoded = request.path("untrustedInputBase64").asText();
    if (encoded.isBlank()) return Map.of();
    try {
      JsonNode input = JSON.readTree(Base64.getDecoder().decode(encoded));
      PriorReferenceCatalog catalog = PriorReferenceCatalog.fromModelInput(input);
      if (!catalog.validTransport()) return Map.of();
      Map<String, Target> result = new LinkedHashMap<>();
      for (PriorReferenceCatalog.Entry entry : catalog.entries()) {
        result.put(entry.ref(), new Target(entry.taskRef(), entry.category(), entry.localId()));
      }
      return Map.copyOf(result);
    } catch (RuntimeException | java.io.IOException ignored) {
      return Map.of();
    }
  }

  private static ArrayNode array(JsonNode value, String field) {
    JsonNode node = value == null ? null : value.get(field);
    return node instanceof ArrayNode array ? array : JsonNodeFactory.instance.arrayNode();
  }

  private static String idField(String category) {
    return PriorReferenceCatalog.idField(category);
  }

  private static void scoped(ObjectNode target, Key value) {
    target.put("taskRef", value.taskRef);
    target.put("category", value.category);
    target.put("localId", value.localId);
  }

  private static ArrayNode lineage(Contribution value) {
    ArrayNode result = JsonNodeFactory.instance.arrayNode();
    for (ObjectNode item : value.lineage) result.add(item.deepCopy());
    return result;
  }

  private static String sha(String text) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
      StringBuilder out = new StringBuilder(64);
      for (byte value : digest) out.append(String.format("%02x", Byte.toUnsignedInt(value)));
      return out.toString();
    } catch (Exception impossible) {
      throw new AssertionError(impossible);
    }
  }
}
