package org.sourceanalysis.app.adapter.cli;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher;
import org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTarget;
import org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTarget.ForwardWitnesses;
import org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTarget.SourceWitness;
import org.sourceanalysis.app.analysis.knowledge.OntologyCurrentRecordTarget.VerifiedCurrentEditTarget;
import org.sourceanalysis.app.analysis.knowledge.OntologyGeneratedOriginReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionLoop;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.PolicyReference;
import org.sourceanalysis.app.analysis.knowledge.OntologySelectedCanonicalOutcomeReader;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Finite saved declarations wired into the existing bounded authentication owners. */
final class OntologyCurrentRecordAuthentication {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final String ORIGIN_ANCHORED_POLICY_SCHEMA = "ontology-record-correction-policy-v4";

  private OntologyCurrentRecordAuthentication() {}

  /** A caller-supplied policy carrier, not an authenticated source or execution capability. */
  record SavedPolicy(
      String fileName, ImmutableBytes rawBytes, OntologyRecordCorrectionPolicy policy) {}

  static List<String> sourcePaths(CurrentPolicy current, List<SavedPolicy> saved) {
    return sourcePaths(policies(current, saved));
  }

  private static List<String> sourcePaths(List<SavedPolicy> ordered) {
    Set<String> result = new TreeSet<>();
    for (int index = 0; index < ordered.size(); index++) {
      ObjectNode map = recipe(ordered.get(index), index + 1).sourceMap();
      Set<String> locators = paths(array(map.get("sourceLocators")), false);
      Set<String> readings = new TreeSet<>();
      for (JsonNode value : array(map.get("readingBlocks"))) {
        readings.add(path(object(value).path("sourceRange")));
      }
      Set<String> origins = paths(array(map.get("bodyOrigins")), true);
      require(
          !locators.isEmpty() && locators.equals(readings) && locators.equals(origins),
          "historical source path sets differ");
      result.addAll(locators);
    }
    return List.copyOf(result);
  }

  static VerifiedCurrentEditTarget authenticate(
      CanonicalModuleArtifactStore store,
      CurrentPolicy current,
      List<SavedPolicy> saved,
      VerifiedSourceTextSet sources,
      Path journal,
      ModulePublicationReference planCurrent,
      ModulePublicationReference planHandoff) {
    require(
        store != null && sources != null && journal != null && current != null,
        "authentication inputs absent");
    require(
        current.currentBaseline().viewBefore().checkpoint().equals(planCurrent)
            && current.currentBaseline().retainedNativeBefore().checkpoint().equals(planHandoff),
        "plan current/handoff differs");
    List<SavedPolicy> ordered = policies(current, saved);
    List<String> expectedPaths = sourcePaths(ordered);
    Set<String> suppliedPaths = new TreeSet<>();
    sources
        .documents()
        .forEach(
            document ->
                require(suppliedPaths.add(document.path()), "source document path duplicated"));
    require(
        expectedPaths.equals(List.copyOf(suppliedPaths)), "selected source document paths differ");
    ForwardWitnesses forward = forward(current, planCurrent, planHandoff);
    Set<String> localTasks = canonicalTasks(ordered);
    var receipt = ordered.get(0).policy().targets().get(0).originalBuildReceipt();
    ObjectNode origin = current.originAnchor().originalBuildReceipt();
    var parent =
        OntologyGeneratedOriginReader.open(
            store,
            receipt.priorV5Checkpoint(),
            receipt.taskKey(),
            text(origin.get("targetSlot")),
            current.originAnchor().recordPath(),
            localTasks);
    ObjectNode base = parent.baseCheckpoint();
    var pairRef =
        OntologyPublicationSupport.metadataModuleReference(object(base.get("catalogCheckpoint")));
    String scopeReceipt = text(base.get("scopeReceiptSha256"));
    Set<String> scopeTasks = buildScope(parent.scope(), parent.selectedReadingEvidence());
    Set<String> referenceTasks = new HashSet<>(scopeTasks);
    referenceTasks.retainAll(strings(base.get("stageTaskRefs")));
    Set<String> selected = new HashSet<>(localTasks);
    selected.addAll(referenceTasks);
    require(
        referenceTasks.size() == 1
            && selected.equals(scopeTasks)
            && strings(base.get("priorTaskRefs")).containsAll(localTasks),
        "selected native scope profile unsupported");
    var reference =
        OntologySelectedCanonicalOutcomeReader.open(
            store, pairRef, referenceTasks, current.sourceBasisKey(), scopeReceipt);
    ArrayNode prerequisites = array(reference.header().path("context").get("prerequisiteRuns"));
    require(prerequisites.size() == 1, "unique LOCAL prerequisite required");
    ModulePublicationReference localRef =
        plainCheckpoint(object(prerequisites.get(0).get("checkpoint")));
    var local =
        OntologySelectedCanonicalOutcomeReader.open(
            store, localRef, localTasks, current.sourceBasisKey(), scopeReceipt);
    var originalJournal =
        new PrivateModelJobResultStore(
            journal, AnalysisRunId.parse(receipt.priorRunId()), "ontology-refinement");
    List<OntologyCurrentRecordTarget.RecordedPatch> attempts = new ArrayList<>();
    for (int index = 0; index < ordered.size(); index++) {
      SavedPolicy policy = ordered.get(index);
      var original =
          OntologyRecordCorrectionLoop.verifyByTargetOriginal(
              parent, local, reference, policy.policy(), originalJournal);
      var claim = current.historicalAttempts().get(index);
      var attempt =
          new OntologyRecordCorrectionPolicy.HistoricalAttempt(
              claim.priorRunId(),
              claim.taskKey(),
              claim.inputFingerprint(),
              claim.outcomeSha256(),
              claim.rawSha256());
      attempts.add(
          new OntologyCurrentRecordTarget.RecordedPatch(
              policy.fileName(),
              policy.rawBytes(),
              policy.policy(),
              original,
              claim.round(),
              attempt,
              new PrivateModelJobResultStore(
                  journal, AnalysisRunId.parse(claim.priorRunId()), "ontology-refinement")));
    }
    var history = OntologyCurrentRecordTarget.authenticateRecordedHistory(attempts, sources);
    var target =
        OntologyCurrentRecordTarget.authenticateCurrent(
            store, planHandoff, planCurrent, history, forward);
    target.requireCurrentPolicy(current);
    target.requireCurrentSources(sources);
    return target;
  }

  private static Set<String> canonicalTasks(List<SavedPolicy> policies) {
    Set<String> tasks = new TreeSet<>();
    for (int index = 0; index < policies.size(); index++)
      for (JsonNode value :
          array(recipe(policies.get(index), index + 1).taskTemplate().get("candidateMenu"))) {
        ObjectNode candidate = object(value);
        for (JsonNode node : array(candidate.get("sourceFacets"))) {
          ObjectNode facet = object(node);
          if ("CURRENT_CANONICAL_RECORD_V1".equals(facet.path("sourceKind").asText())) {
            String task = text(facet.get("taskRef"));
            require(task.equals(text(candidate.get("taskRef"))), "canonical facet task differs");
            tasks.add(task);
          }
        }
      }
    require(!tasks.isEmpty(), "canonical LOCAL candidates absent");
    return Set.copyOf(tasks);
  }

  private static Set<String> buildScope(
      ObjectNode parentScope, ObjectNode selectedReadingEvidence) {
    Set<String> selected =
        strings(
            selectedReadingEvidence
                .path("readingResult")
                .path("metadata")
                .path("frozenTask")
                .get("scopeTaskRefs"));
    require(
        !selected.isEmpty() && strings(parentScope.get("taskRefs")).containsAll(selected),
        "selected BUILD scope is outside the parent scope");
    return selected;
  }

  private record Location(ModulePublicationReference checkpoint, String file, String pointer) {}

  private static ForwardWitnesses forward(
      CurrentPolicy policy,
      ModulePublicationReference current,
      ModulePublicationReference handoff) {
    var declarations = policy.currentBaseline().forwardWitnesses();
    require(declarations.size() == 9, "exact nine projection inputs required");
    SourceWitness currentBase = null,
        previousBase = null,
        adoptedHandoff = null,
        operation = null,
        origin = null;
    List<SourceWitness> decisions = new ArrayList<>(), definitions = new ArrayList<>();
    Set<Location> locations = new HashSet<>();
    for (var declaration : declarations) {
      var ref = declaration.reference();
      require(
          "REGISTERED_CURRENT_PROJECTION_INPUT".equals(declaration.kind())
              && policy
                  .currentBaseline()
                  .retainedNativeBefore()
                  .recordSha256()
                  .equals(declaration.beforeSha256())
              && policy
                  .currentBaseline()
                  .currentEditBefore()
                  .recordSha256()
                  .equals(declaration.afterSha256())
              && locations.add(new Location(ref.checkpoint(), ref.fileName(), ref.recordPath())),
          "projection input kind/hash/identity differs");
      boolean jsonl = ref.fileName().endsWith(".jsonl");
      require(!jsonl || ref.recordPath().startsWith("/1/"), "projection JSONL row unsupported");
      String pointer = jsonl ? ref.recordPath().substring(2) : ref.recordPath();
      SourceWitness witness =
          new SourceWitness(
              ref.checkpoint(), ref.fileName(), jsonl ? 1 : -1, pointer, ref.recordSha256());
      if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(ref.fileName())
          && "/baseViewCheckpoint".equals(pointer)) {
        require(
            currentBase == null && current.equals(ref.checkpoint()), "current base input differs");
        currentBase = witness;
      } else if (OntologyCatalogPublisher.SOURCE_MAP_FILE.equals(ref.fileName())
          && "/currentOrigin".equals(pointer)) {
        require(origin == null && handoff.equals(ref.checkpoint()), "handoff origin input differs");
        origin = witness;
      } else if (OntologyCatalogPublisher.REFINEMENT_FILE.equals(ref.fileName())
          && "/adoptionPlan/baseViewCheckpoint".equals(pointer)) {
        require(previousBase == null, "previous base input duplicated");
        previousBase = witness;
      } else if (OntologyCatalogPublisher.REFINEMENT_FILE.equals(ref.fileName())
          && "/adoptionPlan/handoffCheckpoint".equals(pointer)) {
        require(adoptedHandoff == null, "adopted handoff input duplicated");
        adoptedHandoff = witness;
      } else if (OntologyCatalogPublisher.REFINEMENT_FILE.equals(ref.fileName())
          && pointer.matches("/adoptionPlan/decisions/(0|[1-9][0-9]*)")) {
        decisions.add(witness);
      } else if (OntologyCatalogPublisher.CATALOG_FILE.equals(ref.fileName())
          && pointer.matches("/derivedView/effectiveCatalog/objects/(0|[1-9][0-9]*)")) {
        definitions.add(witness);
      } else if (OntologyCatalogPublisher.CATALOG_FILE.equals(ref.fileName())
          && pointer.matches(
              "/derivedView/semanticRelationCompletion/operationFacts/(0|[1-9][0-9]*)")) {
        require(operation == null, "operation input duplicated");
        operation = witness;
      } else
        throw new IllegalArgumentException(
            "CURRENT_RECORD_AUTHENTICATION_INVALID: projection input path unsupported");
    }
    require(
        currentBase != null
            && previousBase != null
            && adoptedHandoff != null
            && origin != null
            && operation != null
            && decisions.size() == 2
            && definitions.size() == 2,
        "projection input profile incomplete");
    var adopted = adoptedHandoff.checkpoint();
    require(
        operation.checkpoint().equals(adopted)
            && decisions.stream().allMatch(witness -> witness.checkpoint().equals(adopted))
            && definitions.stream().allMatch(witness -> witness.checkpoint().equals(adopted)),
        "adopted projection input checkpoint differs");
    return new ForwardWitnesses(
        currentBase, previousBase, adoptedHandoff, decisions, definitions, operation);
  }

  private static ModulePublicationReference plainCheckpoint(ObjectNode wire) {
    ObjectNode address = object(wire.get("address"));
    require(
        wire.size() == 4 && address.size() == 4 && address.path("moduleNumber").isInt(),
        "native prerequisite checkpoint shape differs");
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            AnalysisRunId.parse(text(address.get("runId"))),
            AnalysisStepKey.parse(text(address.get("analysisStepKey"))),
            address.path("moduleNumber").intValue(),
            text(address.get("moduleKey"))),
        ModuleArtifactRoot.parse(text(wire.get("moduleArtifactRoot"))),
        ModuleReceiptId.parse(text(wire.get("moduleReceiptId"))),
        Sha256Digest.parse(text(wire.get("moduleReceiptSha256"))));
  }

  private static Set<String> strings(JsonNode node) {
    Set<String> result = new HashSet<>();
    for (JsonNode value : array(node))
      require(result.add(text(value)), "native scope task duplicated");
    return result;
  }

  private static List<SavedPolicy> policies(CurrentPolicy current, List<SavedPolicy> saved) {
    require(
        current != null
            && saved != null
            && saved.size() == 2
            && current.historicalAttempts().size() == 2,
        "exact two historical policies required");
    Map<PolicyReference, SavedPolicy> available = new HashMap<>();
    Set<String> fileNames = new TreeSet<>();
    for (SavedPolicy value : saved) {
      require(
          value != null
              && value.rawBytes() != null
              && value.policy() != null
              && value.fileName() != null
              && fileNames.add(value.fileName()),
          "historical policy duplicated or absent");
      ObjectNode wire = object(JSON.parseStrictJson(value.rawBytes()));
      require(
          wire.equals(value.policy().toJson())
              && ORIGIN_ANCHORED_POLICY_SCHEMA.equals(value.policy().schemaVersion())
              && value.policy().targets().size() == 1,
          "historical policy bytes differ");
      var target = value.policy().targets().get(0);
      require(
          current.sourceBasisKey().equals(value.policy().sourceBasisKey())
              && current.originAnchor().stableIdentity().equals(target.stableIdentity())
              && current
                  .originAnchor()
                  .originalBuildReceipt()
                  .equals(wire.at("/targets/0/originalBuildReceipt"))
              && "ISOLATED_GENERATED"
                  .equals(wire.at("/targets/0/originalBuildReceipt/originKind").asText()),
          "historical original anchor differs");
      PolicyReference identity = new PolicyReference(value.fileName(), hash(value.rawBytes()));
      require(available.put(identity, value) == null, "historical policy duplicated");
    }
    List<SavedPolicy> result = new ArrayList<>();
    for (int index = 0; index < 2; index++) {
      var claim = current.historicalAttempts().get(index);
      require(
          claim.round() == index + 1
              && ORIGIN_ANCHORED_POLICY_SCHEMA.equals(claim.policyVersion())
              && "ontology-refinement-material-v3".equals(claim.materialVersion())
              && "ontology-refinement-response-v3".equals(claim.responseVersion()),
          "historical contract profile unsupported");
      SavedPolicy selected = available.remove(claim.policyReference());
      require(selected != null, "historical policy file or SHA differs");
      recipe(selected, claim.round());
      result.add(selected);
    }
    require(available.isEmpty(), "unselected historical policy supplied");
    return List.copyOf(result);
  }

  private static OntologyRecordCorrectionPolicy.RoundRecipe recipe(SavedPolicy saved, int round) {
    var recipes = saved.policy().targets().get(0).recipes();
    require(
        recipes.size() >= round && recipes.get(round - 1).round() == round,
        "historical recipe unavailable");
    return recipes.get(round - 1);
  }

  private static Set<String> paths(ArrayNode rows, boolean ranges) {
    Set<String> result = new TreeSet<>();
    for (JsonNode value : rows) result.add(path(ranges ? object(value).path("range") : value));
    return result;
  }

  private static String path(JsonNode node) {
    String path = text(object(node).get("path"));
    require(!path.startsWith("/") && !path.contains(".."), "historical source path invalid");
    return path;
  }

  private static ObjectNode object(JsonNode node) {
    require(node instanceof ObjectNode, "object required");
    return (ObjectNode) node;
  }

  private static ArrayNode array(JsonNode node) {
    require(node instanceof ArrayNode, "array required");
    return (ArrayNode) node;
  }

  private static String text(JsonNode node) {
    require(node != null && node.isTextual() && !node.textValue().isBlank(), "text required");
    return node.textValue();
  }

  private static String hash(ImmutableBytes bytes) {
    return OntologyPublicationSupport.sha256Hex(bytes.copyToByteArray());
  }

  private static void require(boolean condition, String reason) {
    if (!condition)
      throw new IllegalArgumentException("CURRENT_RECORD_AUTHENTICATION_INVALID: " + reason);
  }
}
