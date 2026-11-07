package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.FirstRoundInputs;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyReadingPacket;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyReadingProjector;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskExecutor;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseMaterials;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseRoundResultSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.PreparedOntologyRequest;
import org.sourceanalysis.app.analysis.interpretation.ontology.PreparedOntologyUseRequest;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;

/** Executes a selected subset of a frozen pair manifest without replanning it. */
public final class OntologyDiscoveryCoordinator {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  /**
   * The only request-preparation failures that preserve this task's denominator without stopping
   * independent ontology reading tasks. Source/configuration/identity drift is intentionally absent.
   */
  private static final List<String> TASK_LOCAL_PREPARATION_FAILURE_CODES =
      List.of(
          "CONCRETE_CURRENT_ENTITY_REQUIRED",
          "SOURCE_OBSERVATION_NOT_AVAILABLE",
          "NO_LITERAL_CANDIDATE",
          "UNRESOLVED_USE_PAIR",
          "UNRESOLVED_SOURCE_OWNER",
          "GENERAL_LINK_PAIR_AMBIGUOUS",
          "GENERAL_LINK_RESIDUAL_MEMBERSHIP_INVALID",
          "MISSING_REQUIRED_SOURCE",
          "ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED");
  private final ModelJobExecutionConfiguration configuration;
  private final CanonicalJsonCodec canonical = new CanonicalJsonCodec();

  public OntologyDiscoveryCoordinator(ModelJobExecutionConfiguration configuration) {
    this.configuration = Objects.requireNonNull(configuration, "model job execution configuration");
  }

  /**
   * Runs the reference verification, computation explanation, and business binding dependency
   * closure using only immutable typed LOCAL snapshots supplied by the same execution. It leaves
   * the legacy pair-discovery route below unchanged.
   */
  public OntologyUseRoundResultSet discoverUses(
      UseTaskManifest manifest,
      OntologyEvidenceCorpus corpus,
      OntologyUseMaterials materials,
      List<UseTaskManifest.Task> selectedClosure,
      OntologyUseRoundResultSet localResults) {
    Objects.requireNonNull(manifest, "use task manifest");
    Objects.requireNonNull(corpus, "ontology corpus");
    Objects.requireNonNull(materials, "ontology use materials");
    List<UseTaskManifest.Task> selected = List.copyOf(selectedClosure);
    Objects.requireNonNull(localResults, "local ontology use results");
    if (!manifest.sourceKey().equals(corpus.sourceKey())
        || !manifest.sourceKey().equals(materials.sourceKey())) {
      throw new IllegalArgumentException("ontology use discovery source basis is invalid");
    }
    requireSelectedClosure(manifest, selected);

    Map<String, OntologyUseJobOutcome> outcomes = new LinkedHashMap<>();
    Set<String> expectedLocals = new HashSet<>();
    for (UseTaskManifest.Task task : selected) {
      if (task.kind() == OntologyUseKind.LOCAL) expectedLocals.add(task.taskRef());
    }
    for (OntologyUseJobOutcome outcome : localResults.outcomes()) {
      if (outcome.kind() != OntologyUseKind.LOCAL
          || !expectedLocals.remove(outcome.taskRef())
          || outcomes.put(outcome.taskRef(), outcome) != null) {
        throw new IllegalArgumentException("local ontology use outcomes do not match the selected closure");
      }
    }
    if (!expectedLocals.isEmpty()) {
      throw new IllegalArgumentException("selected LOCAL task has no actual execution outcome");
    }

    List<UseTaskManifest.Task> pending =
        selected.stream()
            .filter(task -> task.kind() != OntologyUseKind.LOCAL)
            .sorted(Comparator.comparing(UseTaskManifest.Task::taskRef))
            .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    OntologyRequestFactory factory = new OntologyRequestFactory();
    OntologyTaskExecutor executor = new OntologyTaskExecutor(configuration);
    while (!pending.isEmpty()) {
      List<UseTaskManifest.Task> ready = new ArrayList<>();
      boolean changed = false;
      for (var iterator = pending.iterator(); iterator.hasNext(); ) {
        UseTaskManifest.Task task = iterator.next();
        List<OntologyUseJobOutcome> dependencies = new ArrayList<>();
        boolean unresolved = false;
        boolean unavailable = false;
        for (String dependency : task.dependencyTaskRefs()) {
          OntologyUseJobOutcome outcome = outcomes.get(dependency);
          if (outcome == null) {
            unresolved = true;
            break;
          }
          dependencies.add(outcome);
          if (outcome.snapshot().isEmpty()) unavailable = true;
        }
        if (unresolved) continue;
        iterator.remove();
        changed = true;
        if (unavailable) {
          outcomes.put(
              task.taskRef(),
              OntologyUseJobOutcome.blocked(
                  task.taskRef(),
                  task.kind(),
                  "ontologyEntryPair",
                  "BLOCKED_BY_DEPENDENCY"));
        } else {
          ready.add(task);
        }
      }
      if (!ready.isEmpty()) {
        List<PreparedOntologyUseRequest> prepared = new ArrayList<>();
        for (UseTaskManifest.Task task : ready) {
          try {
            List<OntologyUsePrerequisites.Snapshot> snapshots =
                task.dependencyTaskRefs().stream()
                    .map(outcomes::get)
                    .map(value -> value.snapshot().orElseThrow())
                    .toList();
            int dispatchOrdinal = prepared.size();
            ObjectNode executionIdentity =
                configuration
                    .binding("ontologyEntryPair", dispatchOrdinal)
                    .forJobOrdinal(dispatchOrdinal)
                    .ontologyUseExecutionIdentity();
            prepared.add(
                factory.prepareUse(
                    manifest,
                    task.taskRef(),
                    corpus,
                    materials,
                    OntologyUsePrerequisites.of(snapshots),
                    Objects.requireNonNull(configuration.ontologyProfile(), "ontology profile"),
                    executionIdentity));
          } catch (IllegalArgumentException blocked) {
            String code = taskLocalPreparationFailureCode(blocked);
            if (code == null) {
              throw blocked;
            }
            outcomes.put(
                task.taskRef(),
                OntologyUseJobOutcome.blocked(
                    task.taskRef(),
                    task.kind(),
                    "ontologyEntryPair",
                    code));
          }
        }
        if (!prepared.isEmpty()) {
          OntologyUseRoundResultSet executed = executor.executeUses(prepared, "ontologyEntryPair");
          for (OntologyUseJobOutcome outcome : executed.outcomes()) {
            if (outcomes.put(outcome.taskRef(), outcome) != null) {
              throw new IllegalStateException("duplicate P08 ontology use outcome");
            }
          }
        }
        changed = true;
      }
      if (!changed) {
        throw new IllegalStateException("selected ontology use closure has unresolved dependencies");
      }
    }

    List<OntologyUseJobOutcome> result = new ArrayList<>();
    for (UseTaskManifest.Task task : selected) {
      if (task.kind() == OntologyUseKind.LOCAL) continue;
      OntologyUseJobOutcome outcome = outcomes.get(task.taskRef());
      if (outcome == null) {
        throw new IllegalStateException("selected ontology use task has no result");
      }
      result.add(outcome);
    }
    result.sort(Comparator.comparing(OntologyUseJobOutcome::taskRef));
    return new OntologyUseRoundResultSet(result);
  }

  private static void requireSelectedClosure(
      UseTaskManifest manifest, List<UseTaskManifest.Task> selected) {
    String previous = null;
    Set<String> refs = new HashSet<>();
    Set<String> selectedRefs = new HashSet<>();
    for (UseTaskManifest.Task task : selected) {
      if (task == null
          || !refs.add(task.taskRef())
          || (previous != null && previous.compareTo(task.taskRef()) >= 0)) {
        throw new IllegalArgumentException("selected ontology use closure is not stable and unique");
      }
      UseTaskManifest.Task actual = manifest.task(task.taskRef());
      if (actual.kind() != task.kind()
          || !actual.entryIds().equals(task.entryIds())
          || !actual.useRefs().equals(task.useRefs())
          || !actual.dependencyTaskRefs().equals(task.dependencyTaskRefs())
          || !actual.recipe().equals(task.recipe())) {
        throw new IllegalArgumentException("selected ontology use task is not a manifest node");
      }
      previous = task.taskRef();
      selectedRefs.add(task.taskRef());
    }
    for (UseTaskManifest.Task task : selected) {
      if (!selectedRefs.containsAll(task.dependencyTaskRefs())) {
        throw new IllegalArgumentException("selected ontology use closure omits a dependency");
      }
    }
  }

  private static String taskLocalPreparationFailureCode(IllegalArgumentException failure) {
    String message = failure.getMessage();
    if (message == null) return null;
    for (String code : TASK_LOCAL_PREPARATION_FAILURE_CODES) {
      if (message.equals(code) || message.startsWith(code + ":")) return code;
    }
    return null;
  }

  public OntologyDiscoveryResult discover(OntologyDiscoveryRequest request) {
    Objects.requireNonNull(request, "ontology discovery request");
    OntologyEvidenceCorpus corpus = request.corpus();
    OntologyTaskManifest manifest = request.manifest();
    if (!Objects.equals(configuration.ontologyProfile(), manifest.profile())) {
      throw new IllegalArgumentException(
          "ontology execution profile must equal the frozen manifest profile");
    }
    if (!corpus.sourceKey().equals(manifest.sourceKey())
        || !corpus
            .sourceKey()
            .equals(OntologyEvidenceCorpus.sourceKeyFor(request.context().sourceBasis()))) {
      throw new IllegalArgumentException("ontology discovery inputs do not share a source basis");
    }

    Map<String, OntologyTaskManifest.SingletonTask> singletonByRef = new LinkedHashMap<>();
    Map<String, OntologyTaskManifest.SingletonTask> singletonByEntry = new LinkedHashMap<>();
    for (OntologyTaskManifest.SingletonTask task : manifest.singletons()) {
      if (singletonByRef.put(task.taskRef(), task) != null
          || singletonByEntry.put(task.entryId(), task) != null) {
        throw new IllegalArgumentException("ontology singleton manifest is not unique");
      }
    }
    Map<String, OntologyTaskManifest.PairTask> pairByRef = new LinkedHashMap<>();
    for (OntologyTaskManifest.PairTask task : manifest.pairs()) {
      if (pairByRef.put(task.taskRef(), task) != null) {
        throw new IllegalArgumentException("ontology pair manifest is not unique");
      }
    }
    for (String selected : request.selectedPairTaskRefs()) {
      if (!pairByRef.containsKey(selected)) {
        throw new IllegalArgumentException("selected ontology pair is outside the frozen manifest");
      }
    }

    Map<String, OntologyJobOutcome> firstByRef =
        validateFirstRound(request.firstRoundResults(), singletonByRef, corpus);
    OntologyReadingProjector projector = new OntologyReadingProjector();
    OntologyRequestFactory factory = new OntologyRequestFactory();
    Map<String, OntologyJobOutcome> blocked = new LinkedHashMap<>();
    List<PreparedOntologyRequest> executable = new ArrayList<>();
    Map<String, ObjectNode> sourceMaps = new LinkedHashMap<>();
    for (OntologyJobOutcome prior : request.firstRoundResults().outcomes())
      addPriorSourceMap(sourceMaps, prior);

    for (OntologyTaskManifest.PairTask pair : manifest.pairs()) {
      if (!request.selectedPairTaskRefs().contains(pair.taskRef())) {
        continue;
      }
      OntologyReadingPacket packet = projector.project(corpus, pair);
      sourceMaps.put(pair.taskRef(), packet.sourceMap());
      OntologyJobOutcome left = firstByRef.get(singletonByEntry.get(pair.leftEntryId()).taskRef());
      OntologyJobOutcome right =
          firstByRef.get(singletonByEntry.get(pair.rightEntryId()).taskRef());
      addPriorSourceMap(sourceMaps, left);
      addPriorSourceMap(sourceMaps, right);
      if (!usable(left) || !usable(right)) {
        blocked.put(pair.taskRef(), blocked(pair, packet));
        continue;
      }
      FirstRoundInputs inputs;
      try {
        inputs =
            FirstRoundInputs.pair(
                left.response(), left.validation(), right.response(), right.validation());
      } catch (IllegalArgumentException corrupt) {
        throw new IllegalArgumentException(
            "first-round result is corrupt for pair " + pair.taskRef(), corrupt);
      }
      executable.add(factory.prepareUnbounded(packet, inputs, manifest.profile()));
    }

    Map<String, OntologyJobOutcome> executed = new LinkedHashMap<>();
    if (!executable.isEmpty()) {
      OntologyRoundResultSet round =
          new OntologyTaskExecutor(configuration).execute(executable, "ontologyEntryPair");
      for (OntologyJobOutcome outcome : round.outcomes()) {
        if (executed.put(outcome.taskRef(), outcome) != null) {
          throw new IllegalStateException("duplicate executed ontology pair result");
        }
      }
    }

    List<OntologyJobOutcome> ordered = new ArrayList<>();
    for (OntologyTaskManifest.PairTask pair : manifest.pairs()) {
      if (!request.selectedPairTaskRefs().contains(pair.taskRef())) {
        continue;
      }
      OntologyJobOutcome outcome = blocked.get(pair.taskRef());
      if (outcome == null) {
        outcome = executed.get(pair.taskRef());
      }
      if (outcome == null) {
        throw new IllegalStateException("ontology pair execution did not return its planned task");
      }
      ordered.add(outcome);
    }
    OntologyRoundResultSet pairRound = new OntologyRoundResultSet(ordered);
    ObjectNode catalog =
        new OntologyCatalogConsolidator().consolidate(request.firstRoundResults(), pairRound);
    catalog.put("producerVersion", "v1");
    addCoverage(catalog, manifest, request.selectedPairTaskRefs(), pairRound);
    return new OntologyDiscoveryResult(
        request.context(), manifest, request.firstRoundResults(), pairRound, catalog, sourceMaps);
  }

  private static Map<String, OntologyJobOutcome> validateFirstRound(
      OntologyRoundResultSet firstRound,
      Map<String, OntologyTaskManifest.SingletonTask> singletonByRef,
      OntologyEvidenceCorpus corpus) {
    Map<String, OntologyJobOutcome> outcomes = new LinkedHashMap<>();
    for (OntologyJobOutcome outcome : firstRound.outcomes()) {
      OntologyTaskManifest.SingletonTask expected = singletonByRef.get(outcome.taskRef());
      if (expected == null || outcomes.put(outcome.taskRef(), outcome) != null) {
        throw new IllegalArgumentException(
            "first-round outcomes are not a unique singleton manifest subset");
      }
      if (usable(outcome)) {
        verifyFirstRoundFootprint(outcome, expected, corpus);
      }
    }
    return outcomes;
  }

  private static boolean usable(OntologyJobOutcome outcome) {
    return outcome != null
        && outcome.contractComplete()
        && (outcome.status() == OntologyJobOutcome.Status.SUCCEEDED
            || outcome.status() == OntologyJobOutcome.Status.REUSED)
        && outcome.response() != null
        && outcome.validation() != null;
  }

  private static void verifyFirstRoundFootprint(
      OntologyJobOutcome outcome,
      OntologyTaskManifest.SingletonTask expected,
      OntologyEvidenceCorpus corpus) {
    ObjectNode response = outcome.response();
    ObjectNode snapshot = outcome.preparedSnapshot();
    if (snapshot == null
        || !outcome.taskRef().equals(requiredText(response, "taskRef", "first-round response"))
        || !outcome.taskRef().equals(requiredText(snapshot, "taskRef", "first-round snapshot"))
        || !"SINGLE_ENTRY".equals(requiredText(snapshot, "taskKind", "first-round snapshot"))) {
      throw new IllegalArgumentException("first-round task identity is corrupt");
    }
    if (!(snapshot.get("input") instanceof ObjectNode input)
        || !(snapshot.get("sourceMap") instanceof ObjectNode sourceMap)) {
      throw new IllegalArgumentException("first-round snapshot has no saved input and source map");
    }
    if (!corpus
        .sourceKey()
        .equals(requiredText(sourceMap, "sourceKey", "first-round source map"))) {
      throw new IllegalArgumentException("first-round source map belongs to another corpus");
    }
    verifyOptionalTaskIdentity(input, outcome.taskRef(), "first-round input");
    verifyOptionalTaskIdentity(sourceMap, outcome.taskRef(), "first-round source map");
    JsonNode aliases = sourceMap.path("aliases").path("entries");
    if (!aliases.isArray()
        || aliases.size() != 1
        || !expected.entryId().equals(aliases.get(0).path("original").asText())) {
      throw new IllegalArgumentException(
          "first-round entry aliases do not match its frozen singleton");
    }
    verifyOptionalEntryScope(input, aliases.get(0).path("alias").asText(), "first-round input");
    verifyOptionalEntryScope(sourceMap, expected.entryId(), "first-round source map");
    JsonNode originals = sourceMap.path("originalEntries");
    if (!originals.isObject()
        || originals.size() != 1
        || !originals.has(expected.entryId())
        || !new CanonicalJsonCodec()
            .encodeCanonical(corpus.entry(expected.entryId()))
            .equals(
                new CanonicalJsonCodec()
                    .encodeCanonical(
                        originals.path(expected.entryId()).path("originalEvidence")))) {
      throw new IllegalArgumentException(
          "first-round original evidence does not match the frozen corpus");
    }
    JsonNode entryIds = snapshot.get("entryIds");
    if (!(entryIds instanceof ArrayNode ids)
        || ids.size() != 1
        || !ids.get(0).isTextual()
        || !expected.entryId().equals(ids.get(0).textValue())) {
      throw new IllegalArgumentException(
          "first-round snapshot does not have singleton entry scope");
    }
  }

  private static void verifyOptionalTaskIdentity(ObjectNode value, String taskRef, String name) {
    JsonNode ref = value.get("taskRef");
    if (ref != null && (!ref.isTextual() || !taskRef.equals(ref.textValue()))) {
      throw new IllegalArgumentException(name + " task reference is outside its saved scope");
    }
    JsonNode kind = value.get("taskKind");
    if (kind != null && (!kind.isTextual() || !"SINGLE_ENTRY".equals(kind.textValue()))) {
      throw new IllegalArgumentException(name + " task kind is outside its saved scope");
    }
  }

  private static void verifyOptionalEntryScope(ObjectNode value, String entryId, String name) {
    JsonNode one = value.get("entryId");
    if (one != null && (!one.isTextual() || !entryId.equals(one.textValue()))) {
      throw new IllegalArgumentException(name + " entry is outside its saved scope");
    }
    JsonNode many = value.get("entryIds");
    if (many != null) {
      if (!(many instanceof ArrayNode entries)
          || entries.size() != 1
          || !entries.get(0).isTextual()
          || !entryId.equals(entries.get(0).textValue())) {
        throw new IllegalArgumentException(name + " entry scope is not a singleton");
      }
    }
  }

  private OntologyJobOutcome blocked(
      OntologyTaskManifest.PairTask pair, OntologyReadingPacket packet) {
    ObjectNode validation = JSON.objectNode();
    validation.put("contractComplete", false);
    validation.put("semanticReviewState", "CONTRACT_INVALID");
    validation
        .putArray("layers")
        .addObject()
        .put("layer", "firstRound")
        .put("status", "INVALID")
        .putArray("issues")
        .addObject()
        .put("code", "BLOCKED_BY_FIRST_ROUND")
        .put("severity", "ERROR");
    ObjectNode snapshot = JSON.objectNode();
    snapshot.put("schemaVersion", "ontology-prepared-snapshot-v1");
    snapshot.put("taskRef", pair.taskRef());
    snapshot.put("taskKind", "ENTRY_PAIR");
    ArrayNode entryIds = snapshot.putArray("entryIds");
    packet.entryIds().forEach(entryIds::add);
    snapshot.set("input", packet.input());
    snapshot.set("sourceMap", packet.sourceMap());
    snapshot.set("schema", JSON.objectNode());
    ObjectNode request = snapshot.putObject("request");
    request.put("systemInstructions", "not-started");
    request.put("maxOutputBytes", 1);
    request.put("untrustedInputBase64", "");
    request.put("outputSchemaBase64", "");
    ObjectNode metadata = JSON.objectNode();
    metadata.put("requestStarted", false);
    metadata.put("requestEnded", false);
    byte[] input = canonical.encodeCanonical(packet.input()).copyToByteArray();
    byte[] sourceMap = canonical.encodeCanonical(packet.sourceMap()).copyToByteArray();
    return new OntologyJobOutcome(
        pair.taskRef(),
        OntologyJobOutcome.Status.BLOCKED_BY_FIRST_ROUND,
        false,
        null,
        validation,
        snapshot,
        sha(input),
        sha(sourceMap),
        sha(new byte[0]),
        sha(input),
        metadata);
  }

  private static void addPriorSourceMap(
      Map<String, ObjectNode> target, OntologyJobOutcome outcome) {
    if (outcome == null || outcome.preparedSnapshot() == null) {
      return;
    }
    JsonNode sourceMap = outcome.preparedSnapshot().get("sourceMap");
    if (sourceMap instanceof ObjectNode object) {
      target.putIfAbsent(outcome.taskRef(), object.deepCopy());
    }
  }

  private static void addCoverage(
      ObjectNode catalog,
      OntologyTaskManifest manifest,
      Set<String> selected,
      OntologyRoundResultSet pairRound) {
    ObjectNode coverage = catalog.with("coverage");
    long providerCalls =
        pairRound.outcomes().stream()
            .filter(value -> value.completeMetadata().path("requestStarted").asBoolean(false))
            .count();
    coverage.put("fullPlanned", manifest.pairs().size());
    coverage.put("sampled", selected.size());
    coverage.put("executed", providerCalls);
    coverage.put("unselected", manifest.pairs().size() - selected.size());
  }

  private static String requiredText(ObjectNode value, String field, String name) {
    JsonNode node = value.get(field);
    if (node == null || !node.isTextual() || node.textValue().isBlank()) {
      throw new IllegalArgumentException(name + " " + field + " is invalid");
    }
    return node.textValue();
  }

  private static String sha(byte[] value) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(value);
      StringBuilder result = new StringBuilder(64);
      for (byte item : digest) {
        result.append(String.format("%02x", item));
      }
      return result.toString();
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }
}
