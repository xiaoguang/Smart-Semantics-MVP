package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyResultValidator;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseResponse;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;

/**
 * Finite P10 consumer for the four use-first response families.
 *
 * <p>This is deliberately a closed record reader. It uses only validated record addresses, the
 * finite P06 operational fields, and fixed owners saved by the request assembler. It neither
 * searches source text for business names nor infers a graph edge from natural-language content.
 */
final class OntologyUseCatalogConsumer {
  static final String VIEW_SCHEMA = "ontology-use-catalog-view-v1";
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final List<String> BUSINESS_CATEGORIES =
      List.of(
          "entities",
          "identities",
          "properties",
          "relations",
          "actions",
          "rules",
          "processes",
          "dimensions",
          "measures",
          "metrics");
  private static final Set<String> NON_ENTITY_BUSINESS =
      Set.of(
          "identities",
          "properties",
          "relations",
          "actions",
          "rules",
          "processes",
          "dimensions",
          "measures",
          "metrics");
  private static final Set<String> REVIEW_DECISIONS = Set.of("ACCEPT", "REJECT", "NOT_REVIEWED");
  private static final Set<String> REVIEW_STATES = Set.of("SOURCE_REVIEWED", "USER_REVIEWED");
  private static final Set<String> REVIEW_KINDS = Set.of("SOURCE_REVIEW", "USER_REVIEW");
  private static final Set<String> REPLACEMENT_ACTIONS =
      Set.of("REPORT_ONLY", "REPLACE_RECORD", "WITHDRAW_RECORD");
  private static final Set<String> INCOMING_ACTIONS = Set.of("REDIRECT", "QUARANTINE");

  private OntologyUseCatalogConsumer() {}

  static OntologyUseCatalogView consolidate(
      OntologyUseCheckpoint first,
      UseTaskManifest manifest,
      List<OntologyUsePublishedOutcome> pairOutcomes,
      ObjectNode catalog,
      ObjectNode admission) {
    Objects.requireNonNull(first, "first use checkpoint");
    Objects.requireNonNull(manifest, "use task manifest");
    Objects.requireNonNull(pairOutcomes, "published pair outcomes");
    Objects.requireNonNull(catalog, "use catalog");
    Objects.requireNonNull(admission, "use admission");
    if (java.util.stream.Stream.concat(first.publishedOutcomes().stream(), pairOutcomes.stream())
        .anyMatch(OntologyUseCatalogConsumer::isReadingDrivenOutcome))
      throw new IllegalArgumentException("ONTOLOGY_READING_DRIVEN_REQUIRES_NATIVE_CATALOG");
    if (first.manifest() != manifest && !sameCanonical(first.manifest().toJson(), manifest.toJson())) throw invalid();

    CatalogInputs inputs = CatalogInputs.create(first, manifest, pairOutcomes, catalog);
    Review review = Review.parse(admission, inputs);
    Overlay overlay = Overlay.create(inputs, review);
    if (review.hasBoundAdmission
        && (!review.declaredRecordRefs.equals(overlay.acceptedRawRefs)
            || !review.declaredProgramIds.equals(overlay.acceptedProgramIds))) {
      throw invalid();
    }
    return new OntologyUseCatalogView(render(inputs, review, overlay));
  }

  private static boolean isReadingDrivenOutcome(OntologyUsePublishedOutcome outcome) {
    if (outcome.response().isPresent())
      return org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract
          .isReadingDrivenSchema(outcome.response().orElseThrow().schemaVersion());
    JsonNode schema = outcome.outputSchema();
    return schema != null && org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract
        .isReadingDrivenSchema(schema.path("$id").asText());
  }

  private static ObjectNode render(CatalogInputs inputs, Review review, Overlay overlay) {
    ObjectNode root = JSON.objectNode();
    root.put("schemaVersion", VIEW_SCHEMA);
    root.put("publicationState", "CANDIDATE_UNREVIEWED");
    ObjectNode catalogSource = root.putObject("catalogSource");
    catalogSource.put("catalogSchemaVersion", "ontology-use-catalog-v1");
    catalogSource.put("catalogSha256", inputs.catalogSha256);
    catalogSource.put("scopeSha256", inputs.scopeSha256);
    catalogSource.put("responseSetSha256", inputs.responseSetSha256);
    catalogSource.set("firstCheckpoint", OntologyPublicationSupport.metadataNode(inputs.first.checkpoint()));

    ObjectNode renderedAdmission = root.putObject("admission");
    renderedAdmission.put("state", review.state);
    renderedAdmission.set("reviewBasis", review.basisJson());
    ArrayNode admittedRecords = renderedAdmission.putArray("admittedRecordRefs");
    overlay.acceptedRawRefs.forEach(ref -> admittedRecords.add(ref.toJson()));
    ArrayNode admittedPrograms = renderedAdmission.putArray("admittedProgramIds");
    overlay.acceptedProgramIds.forEach(admittedPrograms::add);
    root.set("acceptedRecordRefs", admittedRecords.deepCopy());
    root.set("acceptedProgramIds", admittedPrograms.deepCopy());

    ArrayNode sourceMaps = root.putArray("sourceMaps");
    inputs.outcomesByTask.values().stream()
        .sorted(Comparator.comparing(Outcome::taskRef))
        .forEach(
            outcome -> {
              ObjectNode map = sourceMaps.addObject();
              map.put("taskRef", outcome.taskRef());
              map.put("kind", outcome.kind().name());
              if (outcome.sourceMap() == null) {
                map.putNull("sourceMapSha256");
                map.putNull("sourceMap");
              } else {
                map.put("sourceMapSha256", hash(outcome.sourceMap()));
                map.set("sourceMap", outcome.sourceMap().deepCopy());
              }
            });

    ObjectNode directories = root.putObject("categoryDirectories");
    for (String category : BUSINESS_CATEGORIES) {
      ObjectNode directory = directories.putObject(category);
      directory.put("category", category);
      ArrayNode records = directory.putArray("records");
      inputs.records.values().stream()
          .filter(record -> category.equals(record.ref.category()))
          .sorted(Comparator.comparing(record -> record.ref))
          .forEach(record -> records.add(recordJson(record, overlay)));
    }

    ArrayNode auxiliary = root.putArray("auxiliaryRecords");
    inputs.records.values().stream()
        .filter(record -> !BUSINESS_CATEGORIES.contains(record.ref.category()))
        .sorted(Comparator.comparing(record -> record.ref))
        .forEach(record -> auxiliary.add(recordJson(record, overlay)));

    ArrayNode candidates = root.putArray("candidateRecords");
    inputs.records.values().stream()
        .sorted(Comparator.comparing(record -> record.ref))
        .forEach(record -> candidates.add(recordJson(record, overlay)));

    ArrayNode programMetrics = root.putArray("programMetrics");
    inputs.programMetrics.entrySet().stream()
        .sorted(Map.Entry.comparingByKey())
        .forEach(
            entry -> {
              ObjectNode metric = entry.getValue().deepCopy();
              metric.put(
                  "effectiveState",
                  overlay.acceptedProgramIds.contains(entry.getKey())
                      ? "ACCEPTED"
                      : "CANDIDATE_UNREVIEWED");
              programMetrics.add(metric);
            });

    ArrayNode proposalRefs = root.putArray("proposalRefs");
    inputs.proposals.values().stream()
        .sorted(Comparator.comparing(proposal -> proposal.ref))
        .forEach(proposal -> proposalRefs.add(proposalJson(proposal)));

    ArrayNode correspondences = root.putArray("correspondences");
    overlay.correspondences.forEach(correspondences::add);
    ArrayNode revisions = root.putArray("revisions");
    overlay.revisions.forEach(revisions::add);
    ArrayNode derived = root.putArray("derivedContributions");
    overlay.derivedContributions.forEach(derived::add);

    ObjectNode accepted = root.putObject("acceptedGraph");
    graph(
        accepted.putObject("entityIdentityPropertyRelation"),
        inputs,
        overlay,
        Set.of("entities", "identities", "properties", "relations"));
    graph(accepted.putObject("actionRuleProcess"), inputs, overlay, Set.of("actions", "rules", "processes"));
    graph(accepted.putObject("dimensionMeasureMetric"), inputs, overlay, Set.of("dimensions", "measures", "metrics"));

    ObjectNode candidatesDetail = root.putObject("candidateDetail");
    candidatesDetail.put("candidateCount", inputs.records.size());
    candidatesDetail.put("acceptedCount", overlay.acceptedRawRefs.size());
    candidatesDetail.put("unknownCount", overlay.unknownCount);
    candidatesDetail.put("conflictCount", overlay.conflicts.size());
    candidatesDetail.put("quarantineCount", overlay.quarantined.size());
    ArrayNode conflicts = candidatesDetail.putArray("conflicts");
    overlay.conflicts.forEach(conflicts::add);
    ArrayNode quarantined = candidatesDetail.putArray("quarantined");
    overlay.quarantined.stream().sorted().forEach(ref -> quarantined.add(ref.toJson()));
    return root;
  }

  private static ObjectNode proposalJson(Proposal proposal) {
    ObjectNode row = proposal.ref.toJson();
    row.put("responseFingerprint", proposal.outcome.compact.responseFingerprint());
    row.put("applicationState", "PENDING_REVIEW");
    row.set("correction", proposal.correction.deepCopy());
    return row;
  }

  private static ObjectNode recordJson(Record record, Overlay overlay) {
    ObjectNode row = JSON.objectNode();
    row.set("ref", record.ref.toJson());
    row.put("category", record.ref.category());
    row.put("responseFingerprint", record.responseFingerprint);
    row.put("sourceMapSha256", record.sourceMapSha256);
    row.put("origin", record.origin);
    row.put("semanticReviewState", "CANDIDATE_UNREVIEWED");
    row.put("effectiveState", overlay.state(record.ref));
    row.set("record", record.value.deepCopy());
    ArrayNode sourceRefs = row.putArray("sourceRefs");
    JsonNode evidence = record.value.path("evidence");
    if (evidence instanceof ArrayNode values) {
      for (JsonNode value : values) {
        String sourceRef = value.path("sourceRef").asText();
        if (!sourceRef.isBlank()) sourceRefs.add(sourceRef);
      }
    }
    ArrayNode dependencies = row.putArray("dependencies");
    record.dependencies.stream().sorted().forEach(dependency -> dependencies.add(dependency.toJson()));
    return row;
  }

  private static void graph(
      ObjectNode graph, CatalogInputs inputs, Overlay overlay, Set<String> categories) {
    ArrayNode nodes = graph.putArray("nodes");
    ArrayNode edges = graph.putArray("edges");
    Set<Ref> included = new LinkedHashSet<>();
    inputs.records.values().stream()
        .filter(record -> categories.contains(record.ref.category()) && overlay.acceptedRawRefs.contains(record.ref))
        .sorted(Comparator.comparing(record -> record.ref))
        .forEach(
            record -> {
              included.add(record.ref);
              ObjectNode node = nodes.addObject();
              node.set("ref", record.ref.toJson());
              node.put("category", record.ref.category());
              node.put("label", label(record));
              node.put("nature", record.value.path("nature").asText("UNKNOWN"));
              node.put("effectiveState", "ACCEPTED");
              Ref representative = overlay.representatives.get(record.ref);
              if (representative != null) node.set("representative", representative.toJson());
            });
    for (Ref source : included) {
      Record record = inputs.records.get(source);
      for (Ref target : record.dependencies) {
        if (!included.contains(target)) continue;
        ObjectNode edge = edges.addObject();
        edge.set("from", source.toJson());
        edge.set("to", target.toJson());
        edge.put("kind", "TYPED_DEPENDENCY");
      }
    }
    for (ObjectNode correspondence : overlay.correspondences) {
      if (!"UNCONDITIONAL_SAME_ACCEPTED".equals(correspondence.path("state").asText())) continue;
      if (overlay.quarantined.contains(Ref.parse(correspondence.path("ref")))) continue;
      Ref left = Ref.parse(correspondence.path("leftDefinition"));
      Ref right = Ref.parse(correspondence.path("rightDefinition"));
      if (!included.contains(left) || !included.contains(right)) continue;
      ObjectNode edge = edges.addObject();
      edge.set("from", left.toJson());
      edge.set("to", right.toJson());
      edge.put("kind", "SAME_BUSINESS_TYPE");
    }
  }

  private static String label(Record record) {
    for (String field : List.of("businessName", "businessQuestion", "meaning", "purpose")) {
      JsonNode value = record.value.get(field);
      if (value != null && value.isTextual() && !value.textValue().isBlank()) return value.textValue();
    }
    return record.ref.encoded();
  }

  private static final class CatalogInputs {
    final OntologyUseCheckpoint first;
    final UseTaskManifest manifest;
    final Map<String, Outcome> outcomesByTask;
    final Map<Ref, Record> records;
    final Map<String, ObjectNode> programMetrics;
    final Map<ProposalRef, Proposal> proposals;
    final String catalogSha256;
    final String scopeSha256;
    final String responseSetSha256;

    private CatalogInputs(
        OntologyUseCheckpoint first,
        UseTaskManifest manifest,
        Map<String, Outcome> outcomesByTask,
        Map<Ref, Record> records,
        Map<String, ObjectNode> programMetrics,
        Map<ProposalRef, Proposal> proposals,
        String catalogSha256,
        String scopeSha256,
        String responseSetSha256) {
      this.first = first;
      this.manifest = manifest;
      this.outcomesByTask = Map.copyOf(outcomesByTask);
      this.records = Map.copyOf(records);
      this.programMetrics = Map.copyOf(programMetrics);
      this.proposals = Map.copyOf(proposals);
      this.catalogSha256 = catalogSha256;
      this.scopeSha256 = scopeSha256;
      this.responseSetSha256 = responseSetSha256;
    }

    static CatalogInputs create(
        OntologyUseCheckpoint first,
        UseTaskManifest manifest,
        List<OntologyUsePublishedOutcome> pairs,
        ObjectNode catalog) {
      requireCatalog(catalog, first, manifest);
      Map<String, Outcome> outcomes = new TreeMap<>();
      for (OntologyUsePublishedOutcome outcome : first.publishedOutcomes()) {
        addOutcome(outcomes, manifest, outcome, OntologyUseKind.LOCAL);
      }
      for (OntologyUsePublishedOutcome outcome : pairs) {
        addOutcome(outcomes, manifest, outcome, null);
      }
      if (outcomes.values().stream().noneMatch(value -> value.kind == OntologyUseKind.LOCAL)) throw invalid();

      Map<Ref, Record> records = new TreeMap<>();
      for (Outcome outcome : outcomes.values()) addRecords(records, outcome);
      verifyPairDirectory(catalog, outcomes, records);
      Map<String, ObjectNode> metrics = programMetrics(catalog);
      Map<ProposalRef, Proposal> proposals = proposals(catalog, manifest, outcomes, records);
      String manifestHash = OntologyCheckpointPublisher.manifestHash(manifest);
      String catalogHash = hash(catalog);
      String scope =
          scopeHash(
              manifestHash,
              text(catalog, "selectedScopeSha256"),
              OntologyPublicationSupport.metadataNode(first.checkpoint()));
      String responseSet = responseSetHash(pairs);
      return new CatalogInputs(
          first, manifest, outcomes, records, metrics, proposals, catalogHash, scope, responseSet);
    }

    private static void addOutcome(
        Map<String, Outcome> outcomes,
        UseTaskManifest manifest,
        OntologyUsePublishedOutcome outcome,
        OntologyUseKind requiredKind) {
      if (outcome == null) throw invalid();
      UseTaskManifest.Task task = manifest.task(outcome.taskRef());
      if (task.kind() != outcome.kind() || (requiredKind != null && task.kind() != requiredKind)) throw invalid();
      if (outcomes.putIfAbsent(outcome.taskRef(), new Outcome(outcome)) != null) throw invalid();
    }

    private static void addRecords(Map<Ref, Record> records, Outcome outcome) {
      if (outcome.response == null) return;
      JsonNode values = outcome.validation.path("validReferenceCatalog");
      if (!(values instanceof ArrayNode references)) throw invalid();
      for (JsonNode value : references) {
        Ref ref = Ref.parse(value);
        if (!outcome.taskRef().equals(ref.taskRef)) throw invalid();
        JsonNode recordValue = outcome.response.at(ref.path);
        if (!(recordValue instanceof ObjectNode object)) throw invalid();
        if (outcome.kind != OntologyUseKind.LOCAL && "entities".equals(ref.category)) throw invalid();
        Record record = new Record(ref, object, outcome);
        if (records.putIfAbsent(ref, record) != null) throw invalid();
      }
      for (Record record : records.values()) {
        if (record.outcome == outcome) record.dependencies.addAll(operationalDependencies(record));
      }
    }

    private static boolean actualPriorRecord(
        UseTaskManifest manifest, Map<String, Outcome> outcomes, Outcome proposalOutcome, Ref target) {
      if (proposalOutcome.taskRef.equals(target.taskRef)) return false;
      if (!manifest.task(proposalOutcome.taskRef).dependencyTaskRefs().contains(target.taskRef)) {
        return false;
      }
      Outcome prior = outcomes.get(target.taskRef);
      if (prior == null || prior.typedResponse == null) return false;
      try {
        OntologyUsePrerequisites.of(
            List.of(
                new OntologyUsePrerequisites.Snapshot(
                    prior.taskRef,
                    prior.kind,
                    prior.typedResponse,
                    prior.validation,
                    List.of(new OntologyRecordRef(target.taskRef, target.category, target.path)))));
        return true;
      } catch (IllegalArgumentException invalidPrior) {
        return false;
      }
    }
  }

  private static final class Outcome {
    final OntologyUsePublishedOutcome compact;
    final String taskRef;
    final OntologyUseKind kind;
    final OntologyUseResponse typedResponse;
    final ObjectNode response;
    final ObjectNode validation;
    final ObjectNode sourceMap;

    Outcome(OntologyUsePublishedOutcome compact) {
      this.compact = compact;
      this.taskRef = compact.taskRef();
      this.kind = compact.kind();
      this.typedResponse = compact.response().orElse(null);
      this.response = typedResponse == null ? null : typedResponse.toJson();
      this.validation = compact.validation();
      this.sourceMap = compact.sourceMap();
      if (response == null && compact.contractComplete()) throw invalid();
    }

    String taskRef() {
      return taskRef;
    }

    OntologyUseKind kind() {
      return kind;
    }

    ObjectNode sourceMap() {
      return sourceMap;
    }
  }

  private static final class Record {
    final Ref ref;
    final ObjectNode value;
    final Outcome outcome;
    final String responseFingerprint;
    final String sourceMapSha256;
    final String origin;
    final Set<Ref> dependencies = new TreeSet<>();

    Record(Ref ref, ObjectNode value, Outcome outcome) {
      this.ref = ref;
      this.value = value.deepCopy();
      this.outcome = outcome;
      this.responseFingerprint = outcome.compact.responseFingerprint();
      this.sourceMapSha256 = outcome.sourceMap == null ? "" : hash(outcome.sourceMap);
      this.origin = outcome.kind == OntologyUseKind.LOCAL ? "LOCAL" : outcome.kind.name();
    }
  }

  private static final class Review {
    final String state;
    final ObjectNode source;
    final Map<Ref, String> recordDecisions;
    final Map<String, String> programDecisions;
    final Map<Ref, String> correspondenceDecisions;
    final List<RevisionDecision> revisionDecisions;
    final Set<Ref> declaredRecordRefs;
    final Set<String> declaredProgramIds;
    final boolean hasBoundAdmission;

    Review(
        String state,
        ObjectNode source,
        Map<Ref, String> recordDecisions,
        Map<String, String> programDecisions,
        Map<Ref, String> correspondenceDecisions,
        List<RevisionDecision> revisionDecisions,
        Set<Ref> declaredRecordRefs,
        Set<String> declaredProgramIds) {
      this.state = state;
      this.source = source.deepCopy();
      this.recordDecisions = Map.copyOf(recordDecisions);
      this.programDecisions = Map.copyOf(programDecisions);
      this.correspondenceDecisions = Map.copyOf(correspondenceDecisions);
      this.revisionDecisions = List.copyOf(revisionDecisions);
      this.declaredRecordRefs = Set.copyOf(declaredRecordRefs);
      this.declaredProgramIds = Set.copyOf(declaredProgramIds);
      this.hasBoundAdmission = !declaredRecordRefs.isEmpty() || !declaredProgramIds.isEmpty();
    }

    static Review parse(ObjectNode document, CatalogInputs inputs) {
      if (!fields(document).equals(Set.of("schemaVersion", "catalogSha256", "scopeSha256", "decision"))
          || !"ontology-use-admission-v1".equals(text(document, "schemaVersion"))
          || !inputs.catalogSha256.equals(text(document, "catalogSha256"))
          || !inputs.scopeSha256.equals(text(document, "scopeSha256"))) throw invalid();
      ObjectNode decision = object(document, "decision");
      if (!fields(decision)
          .equals(
              Set.of(
                  "contractVersion",
                  "responseSetSha256",
                  "state",
                  "reviewBasis",
                  "admittedRecordRefs",
                  "admittedProgramIds"))
          || !"ontology-use-catalog-v1".equals(text(decision, "contractVersion"))
          || !inputs.responseSetSha256.equals(text(decision, "responseSetSha256"))
          || !(decision.get("admittedRecordRefs") instanceof ArrayNode)
          || !(decision.get("admittedProgramIds") instanceof ArrayNode)) throw invalid();
      String state = text(decision, "state");
      JsonNode basis = decision.get("reviewBasis");
      if ("WITHHELD".equals(state)) {
        if (!basis.isTextual() || !"UNREVIEWED".equals(basis.textValue())
            || !decision.path("admittedRecordRefs").isEmpty()
            || !decision.path("admittedProgramIds").isEmpty()) throw invalid();
        return new Review(state, decision, Map.of(), Map.of(), Map.of(), List.of(), Set.of(), Set.of());
      }
      if (!REVIEW_STATES.contains(state) || !(basis instanceof ObjectNode object)) throw invalid();
      if (!fields(object)
          .equals(
              Set.of(
                  "kind",
                  "recordDecisions",
                  "programDecisions",
                  "correspondenceDecisions",
                  "revisionDecisions"))) throw invalid();
      String kind = text(object, "kind");
      if (!REVIEW_KINDS.contains(kind)
          || ("SOURCE_REVIEWED".equals(state) != "SOURCE_REVIEW".equals(kind))) throw invalid();
      Set<Ref> declaredRecords =
          declaredAdmissionAddresses(decision.path("admittedRecordRefs"), inputs.records.keySet());
      Set<String> declaredPrograms =
          declaredProgramIds(decision.path("admittedProgramIds"), inputs.programMetrics.keySet());
      return new Review(
          state,
          decision,
          decisions(object, "recordDecisions", inputs.records.keySet(), false),
          programDecisions(object, inputs.programMetrics.keySet()),
          decisions(object, "correspondenceDecisions", inputs.records.keySet(), true),
          revisions(object, inputs),
          declaredRecords,
          declaredPrograms);
    }

    ObjectNode basisJson() {
      JsonNode basis = source.get("reviewBasis");
      return basis instanceof ObjectNode object ? object.deepCopy() : JSON.objectNode().put("kind", "UNREVIEWED");
    }
  }

  private static Set<Ref> declaredAdmissionAddresses(JsonNode values, Set<Ref> known) {
    if (!(values instanceof ArrayNode array)) throw invalid();
    Set<Ref> result = new TreeSet<>();
    Ref previous = null;
    for (JsonNode value : array) {
      Ref ref = Ref.parse(value);
      if (!known.contains(ref) || (previous != null && previous.compareTo(ref) >= 0)) throw invalid();
      result.add(ref);
      previous = ref;
    }
    return Set.copyOf(result);
  }

  private static Set<String> declaredProgramIds(JsonNode values, Set<String> known) {
    if (!(values instanceof ArrayNode array)) throw invalid();
    Set<String> result = new TreeSet<>();
    String previous = null;
    for (JsonNode value : array) {
      if (!value.isTextual()
          || !known.contains(value.textValue())
          || (previous != null && previous.compareTo(value.textValue()) >= 0)) throw invalid();
      result.add(value.textValue());
      previous = value.textValue();
    }
    return Set.copyOf(result);
  }

  private static final class RevisionDecision {
    final Proposal proposal;
    final Ref target;
    final String decision;
    final List<IncomingAction> incomingActions;

    RevisionDecision(Proposal proposal, Ref target, String decision, List<IncomingAction> incomingActions) {
      this.proposal = proposal;
      this.target = target;
      this.decision = decision;
      this.incomingActions = List.copyOf(incomingActions);
    }
  }

  private static final class IncomingAction {
    final Ref dependent;
    final String pointer;
    final String action;

    IncomingAction(Ref dependent, String pointer, String action) {
      this.dependent = dependent;
      this.pointer = pointer;
      this.action = action;
    }
  }

  private static final class Proposal {
    final ProposalRef ref;
    final Outcome outcome;
    final ObjectNode correction;

    Proposal(ProposalRef ref, Outcome outcome, ObjectNode correction) {
      this.ref = ref;
      this.outcome = outcome;
      this.correction = correction.deepCopy();
    }
  }

  private static final class Overlay {
    final Set<Ref> acceptedRawRefs = new TreeSet<>();
    final Set<String> acceptedProgramIds = new TreeSet<>();
    final Set<Ref> quarantined = new TreeSet<>();
    final Set<Ref> rejected = new TreeSet<>();
    final Map<Ref, Ref> representatives = new TreeMap<>();
    final List<ObjectNode> correspondences = new ArrayList<>();
    final List<ObjectNode> revisions = new ArrayList<>();
    final List<ObjectNode> derivedContributions = new ArrayList<>();
    final List<ObjectNode> conflicts = new ArrayList<>();
    int unknownCount;

    static Overlay create(CatalogInputs inputs, Review review) {
      Overlay result = new Overlay();
      if ("WITHHELD".equals(review.state)) {
        result.unknownCount = inputs.records.size();
        return result;
      }
      Set<Ref> eligible = new TreeSet<>();
      for (Ref ref : inputs.records.keySet()) {
        if ("typeCorrespondences".equals(ref.category)) continue;
        if ("ACCEPT".equals(review.recordDecisions.get(ref))) eligible.add(ref);
        else if ("REJECT".equals(review.recordDecisions.get(ref))) result.rejected.add(ref);
        else result.unknownCount++;
      }
      closeDependencies(inputs, eligible, result);
      result.acceptedRawRefs.addAll(eligible);
      for (Map.Entry<String, String> program : review.programDecisions.entrySet()) {
        if ("ACCEPT".equals(program.getValue())
            && programDependenciesAccepted(inputs, inputs.programMetrics.get(program.getKey()), eligible)) {
          result.acceptedProgramIds.add(program.getKey());
        }
      }
      applyCorrespondences(inputs, review, result);
      applyRevisions(inputs, review, result);
      result.acceptedRawRefs.removeAll(result.quarantined);
      closeDependencies(inputs, result.acceptedRawRefs, result);
      result.acceptedProgramIds.removeIf(
          programId ->
              !programDependenciesAccepted(inputs, inputs.programMetrics.get(programId), result.acceptedRawRefs));
      reconcileCorrespondenceDependencies(result);
      result.acceptedRawRefs.removeAll(result.quarantined);
      closeDependencies(inputs, result.acceptedRawRefs, result);
      result.acceptedProgramIds.removeIf(
          programId ->
              !programDependenciesAccepted(inputs, inputs.programMetrics.get(programId), result.acceptedRawRefs));
      resolveRepresentatives(result);
      result.correspondences.sort(Comparator.comparing(value -> value.path("ref").toString()));
      result.revisions.sort(Comparator.comparing(value -> value.path("proposalRef").toString()));
      result.derivedContributions.sort(Comparator.comparing(value -> value.path("derivedContributionId").asText()));
      result.conflicts.sort(Comparator.comparing(value -> value.path("code").asText()));
      return result;
    }

    String state(Ref ref) {
      if (quarantined.contains(ref)) return "QUARANTINED";
      if (acceptedRawRefs.contains(ref)) return "ACCEPTED";
      if (rejected.contains(ref)) return "REJECTED";
      return "CANDIDATE_UNREVIEWED";
    }
  }

  private static void resolveRepresentatives(Overlay overlay) {
    overlay.representatives.clear();
    Map<Ref, Ref> parents = new TreeMap<>();
    for (Ref ref : overlay.acceptedRawRefs) {
      if ("entities".equals(ref.category)) parents.put(ref, ref);
    }
    for (ObjectNode correspondence : overlay.correspondences) {
      if (!"UNCONDITIONAL_SAME_ACCEPTED".equals(correspondence.path("state").asText())) continue;
      Ref correspondenceRef = Ref.parse(correspondence.path("ref"));
      if (overlay.quarantined.contains(correspondenceRef)) continue;
      Ref left = Ref.parse(correspondence.path("leftDefinition"));
      Ref right = Ref.parse(correspondence.path("rightDefinition"));
      if (parents.containsKey(left) && parents.containsKey(right)) union(parents, left, right);
    }
    Map<Ref, Set<Ref>> differentByComponent = new TreeMap<>();
    for (ObjectNode correspondence : overlay.correspondences) {
      if (!"DIFFERENT_RETAINED".equals(correspondence.path("state").asText())) continue;
      Ref correspondenceRef = Ref.parse(correspondence.path("ref"));
      if (overlay.quarantined.contains(correspondenceRef)) continue;
      Ref left = Ref.parse(correspondence.path("leftDefinition"));
      Ref right = Ref.parse(correspondence.path("rightDefinition"));
      if (parents.containsKey(left) && parents.containsKey(right)
          && find(parents, left).equals(find(parents, right))) {
        differentByComponent.computeIfAbsent(find(parents, left), ignored -> new TreeSet<>())
            .add(correspondenceRef);
      }
    }
    Map<Ref, Set<Ref>> sameByComponent = new TreeMap<>();
    Map<Ref, Set<Ref>> definitionsByComponent = new TreeMap<>();
    for (ObjectNode correspondence : overlay.correspondences) {
      if (!"UNCONDITIONAL_SAME_ACCEPTED".equals(correspondence.path("state").asText())) continue;
      Ref correspondenceRef = Ref.parse(correspondence.path("ref"));
      if (overlay.quarantined.contains(correspondenceRef)) continue;
      Ref left = Ref.parse(correspondence.path("leftDefinition"));
      Ref right = Ref.parse(correspondence.path("rightDefinition"));
      if (!parents.containsKey(left) || !parents.containsKey(right)) continue;
      Ref component = find(parents, left);
      if (!differentByComponent.containsKey(component)) continue;
      sameByComponent.computeIfAbsent(component, ignored -> new TreeSet<>()).add(correspondenceRef);
      definitionsByComponent.computeIfAbsent(component, ignored -> new TreeSet<>()).add(left);
      definitionsByComponent.get(component).add(right);
      overlay.quarantined.add(correspondenceRef);
      correspondence.put("state", "QUARANTINED_CONFLICT");
    }
    for (Map.Entry<Ref, Set<Ref>> entry : sameByComponent.entrySet()) {
      ObjectNode conflict = JSON.objectNode();
      conflict.put("code", "CONFLICTING_ACCEPTED_TYPE_CORRESPONDENCE");
      List<Ref> definitions = new ArrayList<>(definitionsByComponent.get(entry.getKey()));
      if (definitions.size() == 2) {
        conflict.put("pairKey", new DefinitionPair(definitions.get(0), definitions.get(1)).key());
      }
      conflict.put("effectiveState", "QUARANTINED");
      Set<Ref> conflictRefs = new TreeSet<>(entry.getValue());
      conflictRefs.addAll(differentByComponent.get(entry.getKey()));
      ArrayNode refs = conflict.putArray("correspondenceRefs");
      conflictRefs.forEach(ref -> refs.add(ref.toJson()));
      overlay.conflicts.add(conflict);
    }
    parents.replaceAll((ref, ignored) -> ref);
    for (ObjectNode correspondence : overlay.correspondences) {
      if (!"UNCONDITIONAL_SAME_ACCEPTED".equals(correspondence.path("state").asText())) continue;
      Ref correspondenceRef = Ref.parse(correspondence.path("ref"));
      if (overlay.quarantined.contains(correspondenceRef)) continue;
      Ref left = Ref.parse(correspondence.path("leftDefinition"));
      Ref right = Ref.parse(correspondence.path("rightDefinition"));
      if (parents.containsKey(left) && parents.containsKey(right)) union(parents, left, right);
    }
    for (Ref ref : parents.keySet()) overlay.representatives.put(ref, find(parents, ref));
  }

  private static Ref find(Map<Ref, Ref> parents, Ref ref) {
    Ref parent = parents.get(ref);
    if (parent == null || parent.equals(ref)) return ref;
    Ref representative = find(parents, parent);
    parents.put(ref, representative);
    return representative;
  }

  private static void union(Map<Ref, Ref> parents, Ref left, Ref right) {
    Ref first = find(parents, left);
    Ref second = find(parents, right);
    if (first.equals(second)) return;
    if (first.compareTo(second) < 0) parents.put(second, first);
    else parents.put(first, second);
  }

  private static void reconcileCorrespondenceDependencies(Overlay overlay) {
    for (ObjectNode correspondence : overlay.correspondences) {
      if (!"UNCONDITIONAL_SAME_ACCEPTED".equals(correspondence.path("state").asText())) continue;
      Ref left = Ref.parse(correspondence.path("leftDefinition"));
      Ref right = Ref.parse(correspondence.path("rightDefinition"));
      if (overlay.acceptedRawRefs.contains(left) && overlay.acceptedRawRefs.contains(right)) continue;
      correspondence.put("state", "QUARANTINED_DEPENDENCY");
      overlay.quarantined.add(Ref.parse(correspondence.path("ref")));
    }
  }

  private static void closeDependencies(CatalogInputs inputs, Set<Ref> eligible, Overlay overlay) {
    boolean changed;
    do {
      changed = false;
      for (Ref ref : new ArrayList<>(eligible)) {
        Record record = inputs.records.get(ref);
        if (!fixedOwnerAvailable(inputs, record) || !dependenciesAccepted(record.dependencies, eligible)) {
          eligible.remove(ref);
          overlay.quarantined.add(ref);
          changed = true;
        }
      }
    } while (changed);
  }

  private static boolean dependenciesAccepted(Collection<Ref> dependencies, Set<Ref> eligible) {
    return dependencies.stream().allMatch(eligible::contains);
  }

  private static final String REFERENCE_V2 = "urn:sourceanalysis:ontology-reference-response-v2";
  private static boolean quotedScopedReference(String schema) {
    return REFERENCE_V2.equals(schema)
        || org.sourceanalysis.app.analysis.interpretation.ontology.ReferenceReadingCapability.SELECTED_ENDPOINTS_WITH_QUOTES.referenceProtocol().equals(schema);
  }
  private static final String BINDING_V2 = "urn:sourceanalysis:ontology-business-binding-response-v2";

  private record ScopedRelationScene(String key, boolean source, String firstUse, String secondUse,
      String firstTask, String secondTask, String candidateKey, String selectionKey,
      Map<String, Ref> first, Map<String, Ref> second) {}
  private record ScopedRelationProjection(Map<String, Ref> aliases, Map<String, ScopedRelationScene> scenes) {}

  // Reproduce the assembler's insertion order from the recipe and actual LOCAL directories.
  private static ScopedRelationProjection scopedRelationProjection(CatalogInputs inputs, Outcome outcome) {
    UseTaskManifest.Task task = inputs.manifest.task(outcome.taskRef);
    ObjectNode recipe = task.recipeMetadata();
    Map<String, UseTaskManifest.Task> locals = new TreeMap<>();
    for (String dependency : task.dependencyTaskRefs()) {
      UseTaskManifest.Task local = inputs.manifest.task(dependency);
      if (local.kind() != OntologyUseKind.LOCAL) continue;
      String use = local.recipeMetadata().path("currentUseRef").asText();
      if (use.isBlank() || locals.putIfAbsent(use, local) != null) return null;
    }
    Map<String, Ref> aliases = new LinkedHashMap<>();
    Map<Ref, String> keys = new LinkedHashMap<>();
    Map<String, ScopedRelationScene> scenes = new LinkedHashMap<>();
    if ("SOURCE_SELECTION".equals(recipe.path("kindVariant").asText())) {
      String current = onlyText(recipe.path("currentOwnerUseRefs"));
      UseTaskManifest.Task owner = locals.get(current);
      String selection = recipe.path("selectionKey").asText();
      if (owner == null || selection.isBlank()) return null;
      int n = 1;
      for (ObjectNode candidate : objectRows(recipe.path("candidates"), "candidateKey")) {
        String use = candidate.path("candidateUseRef").asText();
        UseTaskManifest.Task first = locals.get(use);
        if (first == null || !task.dependencyTaskRefs().contains(first.taskRef())
            || !task.dependencyTaskRefs().contains(owner.taskRef())) return null;
        Map<String, Ref> a = scopedRelationDefinitions(inputs, first, keys, aliases);
        Map<String, Ref> b = scopedRelationDefinitions(inputs, owner, keys, aliases);
        if (a == null || b == null) return null;
        String key = "comparison-" + n++;
        scenes.put(key, new ScopedRelationScene(key, true, use, current, first.taskRef(), owner.taskRef(),
            candidate.path("candidateKey").asText(), selection, a, b));
      }
    } else if ("GENERAL_LINK".equals(recipe.path("kindVariant").asText())) {
      // Residual technical pair expansion needs material not saved in the outcome; fail closed.
      if (recipe.has("unpairedLeftUseRefs") || recipe.has("unpairedRightUseRefs")) return null;
      String leftUse = recipe.path("leftUseRef").asText();
      String rightUse = recipe.path("rightUseRef").asText();
      UseTaskManifest.Task left, right;
      if (!leftUse.isBlank() && !rightUse.isBlank()) {
        left = locals.get(leftUse); right = locals.get(rightUse);
        if (left == null || right == null || leftUse.equals(rightUse)
            || !"PAGE_OPERATION".equals(left.recipeMetadata().path("rootRole").asText())
            || !"PAGE_OPERATION".equals(right.recipeMetadata().path("rootRole").asText())
            || !"EXACT_PAGE_PATH".equals(recipe.path("pairingClue").path("kind").asText())
            || recipe.path("pairingClue").path("pagePath").asText().isBlank()) return null;
        ObjectNode identity = JSON.objectNode();
        identity.put("pairTaskRef", recipe.path("pairTaskRef").asText());
        identity.put("leftUseRef", leftUse); identity.put("rightUseRef", rightUse);
        if (!recipe.path("pairKey").asText().equals("general-link-" + hash(identity))) return null;
        JsonNode technical = recipe.path("technicalCandidate");
        if (!left.entryIds().equals(List.of(technical.path("leftEntryId").asText()))
            || !right.entryIds().equals(List.of(technical.path("rightEntryId").asText()))) return null;
      } else {
        if (recipe.has("leftUseRef") || recipe.has("rightUseRef") || recipe.has("pairingClue")
            || task.entryIds().size() != 2) return null;
        left = technicalLocal(inputs, task.entryIds().get(0));
        right = technicalLocal(inputs, task.entryIds().get(1));
        if (left == null || right == null) return null;
        leftUse = left.recipeMetadata().path("currentUseRef").asText();
        rightUse = right.recipeMetadata().path("currentUseRef").asText();
      }
      if (!task.dependencyTaskRefs().contains(left.taskRef()) || !task.dependencyTaskRefs().contains(right.taskRef())) return null;
      Map<String, Ref> a = scopedRelationDefinitions(inputs, left, keys, aliases);
      Map<String, Ref> b = scopedRelationDefinitions(inputs, right, keys, aliases);
      String key = recipe.path("pairKey").asText();
      if (a == null || b == null || key.isBlank()) return null;
      scenes.put(key, new ScopedRelationScene(key, false, leftUse, rightUse, left.taskRef(), right.taskRef(), "", "", a, b));
    } else return null;
    return scenes.isEmpty() ? null : new ScopedRelationProjection(aliases, scenes);
  }

  private static Map<String, Ref> scopedRelationDefinitions(CatalogInputs inputs, UseTaskManifest.Task task,
      Map<Ref, String> keys, Map<String, Ref> aliases) {
    Outcome local = inputs.outcomesByTask.get(task.taskRef());
    if (local == null || local.kind != OntologyUseKind.LOCAL || local.response == null) return null;
    Map<String, Ref> result = new LinkedHashMap<>();
    for (OntologyRecordRef raw : OntologyUsePrerequisites.completeRecordDirectory(task.taskRef(), local.kind, local.response)) {
      if (!"entities".equals(raw.category())) continue;
      JsonNode entity = local.response.at(raw.path());
      String kind = entity.path("modelingKind").asText();
      if (!"BUSINESS_ENTITY".equals(kind) && !"SUBTYPE".equals(kind)) continue;
      Ref ref = new Ref(raw.taskRef(), raw.category(), raw.path());
      // Pending records participate in ordering only when the real validation has diagnostics.
      if (!inputs.records.containsKey(ref) && local.validation.path("diagnostics").isEmpty()) return null;
      String key = keys.get(ref);
      if (key == null) { key = "entity-" + (keys.size() + 1); keys.put(ref, key); aliases.put(key, ref); }
      result.put(key, ref);
    }
    return result;
  }

  private static boolean scopedRelationSceneValid(CatalogInputs inputs, Outcome outcome, ScopedRelationScene scene) {
    if (outcome.sourceMap == null) return false;
    JsonNode mapped = outcome.sourceMap.path("useFirstEndpointCatalog").path(scene.key);
    String a = scene.source ? "candidate" : "left", b = scene.source ? "current" : "right";
    if (!scene.firstUse.equals(mapped.path(a + "Use").asText())
        || !scene.secondUse.equals(mapped.path(b + "Use").asText())
        || !scene.firstTask.equals(mapped.path(a + "Task").asText())
        || !scene.secondTask.equals(mapped.path(b + "Task").asText())) return false;
    if (scene.source) {
      Ref observation = new Ref(scene.secondTask, "sourceObservations", "/sourceObservations/" + escape(scene.selectionKey));
      Outcome local = inputs.outcomesByTask.get(scene.secondTask);
      if (local == null || local.response == null || !local.response.at(observation.path).isObject()
          || !OntologyUsePrerequisites.completeRecordDirectory(local.taskRef, local.kind, local.response)
              .contains(new OntologyRecordRef(observation.taskRef, observation.category, observation.path))
          || (!inputs.records.containsKey(observation) && local.validation.path("diagnostics").isEmpty())
          || !scene.selectionKey.equals(mapped.path("selectionKey").asText())
          || !scene.candidateKey.equals(mapped.path("candidateKey").asText())
          || !observation.toJson().equals(mapped.path("selectedSource"))) return false;
    }
    return true;
  }

  private static boolean scopedRelationAlias(Outcome outcome, ScopedRelationScene scene, String key, boolean first) {
    Map<String, Ref> members = first ? scene.first : scene.second;
    Ref expected = members.get(key);
    if (expected == null || outcome.sourceMap == null) return false;
    String field = scene.source ? (first ? "candidateDefinitions" : "currentDefinitions")
        : (first ? "leftDefinitions" : "rightDefinitions");
    return expected.toJson().equals(outcome.sourceMap.path("useFirstEntityCatalog").path(key))
        && expected.toJson().equals(outcome.sourceMap.path("useFirstEndpointCatalog").path(scene.key).path(field).path(key));
  }

  private static boolean scopedReferenceRecord(CatalogInputs inputs, Record record) {
    Outcome outcome = record.outcome;
    if (outcome.sourceMap == null || !outcome.sourceMap.path("sourceKey").isTextual()
        || !inputs.manifest.sourceKey().equals(outcome.sourceMap.path("sourceKey").asText())) return false;
    ScopedRelationProjection projection = scopedRelationProjection(inputs, outcome);
    if (projection == null) return false;
    List<String> path = pointerTokens(record.ref);
    if (path.size() >= 3 && "entityDetails".equals(path.get(0))) {
      String alias = path.get(1); Ref owner = projection.aliases.get(alias);
      if (owner == null) return false;
      boolean found = projection.scenes.values().stream().anyMatch(scene -> scopedRelationSceneValid(inputs, outcome, scene)
          && (scopedRelationAlias(outcome, scene, alias, true) || scopedRelationAlias(outcome, scene, alias, false)));
      if (!found) return false;
      if (record.value.has("ownerEntityRef") && !owner.toJson().equals(record.value.path("ownerEntityRef"))) return false;
      record.dependencies.add(owner);
      return true;
    }
    if (path.size() < 5 || !("comparisons".equals(path.get(0)) || "linkResults".equals(path.get(0)))
        || !"bindings".equals(path.get(2)) || !path.get(3).matches("(?:0|[1-9][0-9]*)")) return false;
    ScopedRelationScene scene = projection.scenes.get(path.get(1));
    if (scene == null || scene.source != "comparisons".equals(path.get(0)) || !scopedRelationSceneValid(inputs, outcome, scene)) return false;
    String base = "/" + escape(path.get(0)) + "/" + escape(path.get(1)) + "/bindings/" + path.get(3);
    Ref relation = new Ref(outcome.taskRef, "relations", base + "/relation");
    if (!inputs.records.containsKey(relation)) return false;
    JsonNode binding = outcome.response.at(base);
    String a = binding.path(scene.source ? "sourceEntityKey" : "leftEntityKey").asText();
    String b = binding.path(scene.source ? "currentEntityKey" : "rightEntityKey").asText();
    if (!scopedRelationAlias(outcome, scene, a, true) || !scopedRelationAlias(outcome, scene, b, false)) return false;
    Ref first = scene.first.get(a), second = scene.second.get(b);
    JsonNode rel = binding.path("relation");
    Ref from, to;
    if (OntologyUseResponse.hasProgramResolvedEndpoints(outcome.typedResponse.schemaVersion())) {
      var resolved = OntologyUseResponse.resolveReferenceEndpoints(outcome.typedResponse, outcome.sourceMap);
      from = Ref.parse(resolved.fromEntityRef(relation.path).toJson());
      to = Ref.parse(resolved.toEntityRef(relation.path).toJson());
    } else {
      if (!looksLikeRef(rel.path("fromEntityRef")) || !looksLikeRef(rel.path("toEntityRef"))) return false;
      from = Ref.parse(rel.path("fromEntityRef")); to = Ref.parse(rel.path("toEntityRef"));
    }
    if (!((first.equals(from) && second.equals(to)) || (first.equals(to) && second.equals(from)))) return false;
    JsonNode result = outcome.response.path(path.get(0)).path(scene.key);
    if (scene.source) {
      JsonNode match = result.path("sourceMatches").path(a);
      if (!"YES".equals(match.path("matchesSelectedSource").asText()) || !match.path("evidence").isArray()
          || match.path("evidence").isEmpty()) return false;
    } else if (!"HAS_BINDINGS".equals(result.path("state").asText())
        || "NO_LINK".equals(binding.path("linkAssessment").path("state").asText())) return false;
    record.dependencies.add(first); record.dependencies.add(second);
    if (scene.source && record.ref.equals(relation)) {
      record.dependencies.add(new Ref(scene.secondTask, "sourceObservations",
          "/sourceObservations/" + escape(scene.selectionKey)));
    }
    if (!record.ref.equals(relation)) record.dependencies.add(relation);
    return true;
  }

  private static boolean scopedBindingRecord(CatalogInputs inputs, Record record) {
    List<String> path = pointerTokens(record.ref);
    if (path.size() < 3 || !"bindingResults".equals(path.get(0))) return false;
    ObjectNode recipe = inputs.manifest.task(record.ref.taskRef).recipeMetadata();
    String rTask = recipe.path("referenceTaskRef").asText();
    Outcome reference = inputs.outcomesByTask.get(rTask);
    if (reference == null || reference.typedResponse == null || !quotedScopedReference(reference.typedResponse.schemaVersion())
        || reference.sourceMap == null || record.outcome.sourceMap == null
        || !inputs.manifest.task(record.ref.taskRef).dependencyTaskRefs().contains(rTask)) return false;
    JsonNode origin = record.outcome.sourceMap.path("useFirstReferenceOrigins").path(rTask);
    if (!inputs.manifest.sourceKey().equals(origin.path("sourceKey").asText())
        || !inputs.manifest.sourceKey().equals(reference.sourceMap.path("sourceKey").asText())
        || !reference.compact.inputFingerprint().equals(origin.path("inputFingerprint").asText())
        || !reference.compact.responseFingerprint().equals(origin.path("responseFingerprint").asText())
        || !hash(reference.sourceMap).equals(origin.path("sourceMapSha256").asText())) return false;
    ScopedRelationProjection projection = scopedRelationProjection(inputs, reference);
    if (projection == null) return false;
    boolean source = "SOURCE_SELECTION".equals(recipe.path("kindVariant").asText());
    if (!recipe.path("kindVariant").equals(inputs.manifest.task(rTask).recipeMetadata().path("kindVariant"))) return false;
    String sceneKey = source ? comparisonKey(inputs.manifest.task(rTask).recipeMetadata(), recipe.path("candidateKey").asText())
        : recipe.path("pairKey").asText();
    ScopedRelationScene scene = projection.scenes.get(sceneKey);
    if (scene == null || scene.source != source || (source && (!scene.firstUse.equals(recipe.path("candidateUseRef").asText())
        || !scene.selectionKey.equals(recipe.path("selectionKey").asText())))) return false;
    UseTaskManifest.Task bindingTask = inputs.manifest.task(record.ref.taskRef);
    Set<String> expectedDeps = new TreeSet<>(List.of(rTask, scene.firstTask, scene.secondTask));
    JsonNode computations = recipe.path("computationTaskRefs");
    if (!computations.isArray()) return false;
    for (JsonNode computation : computations) {
      if (!computation.isTextual() || inputs.manifest.task(computation.asText()).kind() != OntologyUseKind.COMPUTATION
          || !expectedDeps.add(computation.asText())) return false;
    }
    if (!expectedDeps.equals(new TreeSet<>(bindingTask.dependencyTaskRefs()))
        || expectedDeps.size() != bindingTask.dependencyTaskRefs().size()) return false;
    if (source) {
      Set<String> uses = new TreeSet<>(List.of(scene.firstUse, scene.secondUse,
          inputs.manifest.task(rTask).recipeMetadata().path("selectionUseRef").asText()));
      if (uses.contains("")) return false;
      for (JsonNode computation : computations) uses.addAll(inputs.manifest.task(computation.asText()).useRefs());
      if (!uses.equals(new TreeSet<>(bindingTask.useRefs())) || uses.size() != bindingTask.useRefs().size()) return false;
    } else if (inputs.manifest.task(rTask).recipeMetadata().has("leftUseRef")) {
      ObjectNode rr = inputs.manifest.task(rTask).recipeMetadata();
      for (String field : List.of("pairTaskRef", "pairKey", "leftUseRef", "rightUseRef", "pairingClue"))
        if (!rr.path(field).equals(recipe.path(field))) return false;
    }
    String root = source ? "comparisons" : "linkResults";
    String prefix = "/" + root + "/" + escape(sceneKey) + "/bindings/";
    List<Ref> relations = inputs.records.keySet().stream().filter(ref -> ref.taskRef.equals(rTask)
        && "relations".equals(ref.category) && ref.path.startsWith(prefix)
        && ref.path.substring(prefix.length()).matches("(?:0|[1-9][0-9]*)/relation"))
        .sorted(Comparator.comparing(ref -> ref.path)).toList();
    Map<Ref, String> bAliases = new LinkedHashMap<>();
    int number = 0;
    for (Ref relation : relations) {
      number++;
      String base = relation.path.substring(0, relation.path.length() - "/relation".length());
      JsonNode binding = reference.response.at(base);
      Ref first = scene.first.get(binding.path(source ? "sourceEntityKey" : "leftEntityKey").asText());
      Ref second = scene.second.get(binding.path(source ? "currentEntityKey" : "rightEntityKey").asText());
      if (first != null) bAliases.putIfAbsent(first, "entity-" + (bAliases.size() + 1));
      if (second != null) bAliases.putIfAbsent(second, "entity-" + (bAliases.size() + 1));
      if (!("binding-" + number).equals(path.get(1))) continue;
      Record relationRecord = inputs.records.get(relation);
      if (first == null || second == null || !scopedReferenceRecord(inputs, relationRecord)) return false;
      JsonNode mapped = record.outcome.sourceMap.path("availableBindings").path(path.get(1));
      JsonNode owners = mapped.path("owners");
      if (!(mapped instanceof ObjectNode mo) || !fields(mo).equals(Set.of("relationRef", "owners"))
          || !(owners instanceof ObjectNode oo) || !fields(oo).equals(source ? Set.of("SOURCE", "CURRENT") : Set.of("LEFT", "RIGHT"))
          || !relation.toJson().equals(mapped.path("relationRef"))
          || !relation.toJson().equals(record.outcome.response.path("bindingResults").path(path.get(1)).path("bindingRef"))
          || !first.toJson().equals(owners.path(source ? "SOURCE" : "LEFT"))
          || !second.toJson().equals(owners.path(source ? "CURRENT" : "RIGHT"))
          || !first.toJson().equals(record.outcome.sourceMap.path("useFirstEntityCatalog").path(bAliases.get(first)))
          || !second.toJson().equals(record.outcome.sourceMap.path("useFirstEntityCatalog").path(bAliases.get(second)))) return false;
      record.dependencies.add(relation); record.dependencies.add(first); record.dependencies.add(second);
      return true;
    }
    return false;
  }

  private static boolean fixedOwnerAvailable(CatalogInputs inputs, Record record) {
    if (record.outcome.typedResponse != null) {
      String schema = record.outcome.typedResponse.schemaVersion();
      try {
        if (quotedScopedReference(schema)) return scopedReferenceRecord(inputs, record);
        if (BINDING_V2.equals(schema)) return scopedBindingRecord(inputs, record);
      } catch (IllegalArgumentException invalidV2) {
        return false;
      }
    }
    if (record.outcome.kind == OntologyUseKind.LOCAL || !NON_ENTITY_BUSINESS.contains(record.ref.category)) {
      return true;
    }
    ExpectedOwners expected = expectedOwners(inputs, record.outcome.taskRef);
    if (expected == null || record.outcome.sourceMap == null) return false;
    JsonNode ownersValue = record.outcome.sourceMap.get("useFirstFixedOwners");
    JsonNode catalogValue = record.outcome.sourceMap.get("useFirstEntityCatalog");
    JsonNode pairsValue = record.outcome.sourceMap.get("useFirstDefinitionPairs");
    if (!(ownersValue instanceof ObjectNode owners)
        || !(catalogValue instanceof ObjectNode catalog)
        || !(pairsValue instanceof ObjectNode)
        || !fields(owners).equals(expected.byKey.keySet())
        || !catalogReferences(catalog).equals(expected.references)) return false;
    for (Map.Entry<String, Map<String, Ref>> entry : expected.byKey.entrySet()) {
      JsonNode ownerValue = owners.get(entry.getKey());
      if (!(ownerValue instanceof ObjectNode owner) || !fields(owner).equals(entry.getValue().keySet())) {
        return false;
      }
      for (Map.Entry<String, Ref> slot : entry.getValue().entrySet()) {
        JsonNode slotValue = owner.get(slot.getKey());
        if (!(slotValue instanceof ObjectNode value)
            || !fields(value).equals(Set.of("ownerSlot", "recordRef"))
            || !slot.getKey().equals(value.path("ownerSlot").asText())
            || !slot.getValue().equals(Ref.parse(value.path("recordRef")))) return false;
      }
    }
    return true;
  }

  private static boolean programDependenciesAccepted(CatalogInputs inputs, ObjectNode metric, Set<Ref> accepted) {
    if (metric == null) return false;
    Outcome source = inputs.outcomesByTask.get(metric.path("source").path("taskRef").asText());
    if (source == null || source.typedResponse == null) return false;
    boolean v2 = BINDING_V2.equals(source.typedResponse.schemaVersion());
    JsonNode binding = metric.path("bindingRef");
    if (v2) {
      String pointer = metric.path("source").path("validationPointer").asText();
      if (!pointer.matches("/derivedOntology/metrics/(?:0|[1-9][0-9]*)")) return false;
      JsonNode raw = source.validation.at(pointer);
      JsonNode comparison = raw.get("comparisonRef"), family = raw.get("family"), owners = raw.get("ownerRefs");
      JsonNode operator = raw.get("operator"), measures = raw.get("measureRefs"), boundaries = raw.get("boundaries");
      JsonNode rawBinding = raw.get("bindingRef");
      if (!(raw instanceof ObjectNode) || comparison == null || family == null || !family.isTextual()
          || !(owners instanceof ArrayNode) || operator == null || !operator.isTextual()
          || !(measures instanceof ArrayNode) || boundaries == null || !(rawBinding instanceof ObjectNode)
          || !looksLikeRef(rawBinding)) return false;
      ObjectNode expected = JSON.objectNode();
      expected.put("programId", OntologyCatalogPublisher.programMetricId(
          source.taskRef, comparison, operator.textValue(), measures, boundaries));
      ObjectNode expectedSource = expected.putObject("source");
      expectedSource.put("taskRef", source.taskRef);
      expectedSource.put("responseFingerprint", source.compact.responseFingerprint());
      expectedSource.put("validationPointer", pointer);
      expected.set("bindingRef", rawBinding.deepCopy());
      expected.set("comparisonRef", comparison.deepCopy());
      expected.put("family", family.textValue());
      expected.set("ownerRefs", owners.deepCopy());
      expected.put("nature", "ANALYSIS_PROPOSAL");
      expected.put("operator", operator.textValue());
      expected.set("measureRefs", measures.deepCopy());
      expected.set("boundaries", boundaries.deepCopy());
      ObjectNode dependencies = expected.putObject("dependencies");
      dependencies.set("bindingRef", rawBinding.deepCopy());
      dependencies.set("comparisonRef", comparison.deepCopy());
      dependencies.set("measureRefs", measures.deepCopy());
      dependencies.set("ownerRefs", owners.deepCopy());
      expected.put("semanticReviewState", "CANDIDATE_UNREVIEWED");
      expected.put("admissionState", "WITHHELD");
      if (!expected.equals(metric)) return false;
    } else if (!binding.isMissingNode() && !looksLikeRef(binding)) return false;
    List<Ref> refs = new ArrayList<>();
    refs.addAll(references(binding));
    refs.addAll(references(metric.path("comparisonRef")));
    refs.addAll(references(metric.path("measureRefs")));
    refs.addAll(references(metric.path("ownerRefs")));
    return !refs.isEmpty() && refs.stream().allMatch(accepted::contains);
  }

  private static void applyCorrespondences(CatalogInputs inputs, Review review, Overlay overlay) {
    for (Map.Entry<Ref, String> reviewDecision : review.correspondenceDecisions.entrySet()) {
      Ref ref = reviewDecision.getKey();
      Record record = inputs.records.get(ref);
      if (record == null || !"typeCorrespondences".equals(ref.category)) throw invalid();
      ObjectNode rendered = JSON.objectNode();
      rendered.set("ref", ref.toJson());
      rendered.set("record", record.value.deepCopy());
      rendered.put("reviewDecision", reviewDecision.getValue());
      DefinitionPair pair = definitionPair(inputs, record, ref);
      if (pair == null) {
        rendered.put("state", "CANDIDATE_WITHOUT_FIXED_DEFINITION_PAIR");
        overlay.correspondences.add(rendered);
        continue;
      }
      rendered.set("leftDefinition", pair.left.toJson());
      rendered.set("rightDefinition", pair.right.toJson());
      rendered.put("candidateBasis", "EXACT_NAME_LITERAL_NOT_PROOF");
      String decision = record.value.path("decision").asText();
      boolean conditional = record.value.path("conditions").isArray() && !record.value.path("conditions").isEmpty();
      if (!"ACCEPT".equals(reviewDecision.getValue())) {
        rendered.put("state", "CANDIDATE_UNREVIEWED");
      } else if (!overlay.acceptedRawRefs.contains(pair.left) || !overlay.acceptedRawRefs.contains(pair.right)) {
        rendered.put("state", "QUARANTINED_DEPENDENCY");
        overlay.quarantined.add(ref);
      } else if ("SAME_BUSINESS_TYPE".equals(decision) && !conditional) {
        rendered.put("state", "UNCONDITIONAL_SAME_ACCEPTED");
      } else if ("SAME_BUSINESS_TYPE".equals(decision)) {
        rendered.put("state", "CONDITIONAL_SAME_RETAINED");
        rendered.put("conditional", true);
      } else if ("DIFFERENT_BUSINESS_TYPE".equals(decision)) {
        rendered.put("state", "DIFFERENT_RETAINED");
      } else {
        rendered.put("state", "UNRESOLVED_RETAINED");
      }
      overlay.correspondences.add(rendered);
    }
  }

  private static void applyRevisions(CatalogInputs inputs, Review review, Overlay overlay) {
    Map<Ref, List<RevisionDecision>> acceptedByTarget = new HashMap<>();
    for (RevisionDecision revision : review.revisionDecisions) {
      ObjectNode row = JSON.objectNode();
      row.set("proposalRef", revision.proposal.ref.toJson());
      row.set("targetPriorRef", revision.target.toJson());
      row.put("decision", revision.decision);
      row.put("suggestedAction", revision.proposal.correction.path("suggestedAction").asText());
      ArrayNode incoming = row.putArray("incomingActions");
      revision.incomingActions.forEach(
          action -> {
            ObjectNode value = incoming.addObject();
            value.set("dependentRef", action.dependent.toJson());
            value.put("fieldPointer", action.pointer);
            value.put("action", action.action);
          });
      overlay.revisions.add(row);
      if ("ACCEPT".equals(revision.decision)) {
        acceptedByTarget.computeIfAbsent(revision.target, ignored -> new ArrayList<>()).add(revision);
      }
    }
    for (Map.Entry<Ref, List<RevisionDecision>> entry : acceptedByTarget.entrySet()) {
      if (entry.getValue().size() != 1) {
        entry.getValue().forEach(revision -> overlay.quarantined.add(revision.target));
        ObjectNode conflict = JSON.objectNode();
        conflict.put("code", "CONFLICTING_ACCEPTED_REVISIONS");
        conflict.set("targetPriorRef", entry.getKey().toJson());
        conflict.put("effectiveState", "QUARANTINED");
        overlay.conflicts.add(conflict);
        continue;
      }
      applyRevision(inputs, entry.getValue().get(0), overlay);
    }
  }

  private static void applyRevision(CatalogInputs inputs, RevisionDecision revision, Overlay overlay) {
    ObjectNode correction = revision.proposal.correction;
    String action = correction.path("suggestedAction").asText();
    if (!REPLACEMENT_ACTIONS.contains(action)) throw invalid();
    if (!inputs.records.containsKey(revision.target)) {
      if (!"REPORT_ONLY".equals(action)) throw invalid();
      return;
    }
    if ("REPORT_ONLY".equals(action) || "entities".equals(revision.target.category)) return;
    if (!correctionEvidenceWasP06Validated(inputs, revision.proposal)) {
      overlay.quarantined.add(revision.target);
      return;
    }
    Map<Ref, IncomingAction> specified = new TreeMap<>();
    for (IncomingAction incoming : revision.incomingActions) specified.put(incoming.dependent, incoming);
    for (Record record : inputs.records.values()) {
      List<String> pointers = dependencyPointers(record.value, revision.target);
      if (pointers.isEmpty()) continue;
      IncomingAction actionForRecord = specified.get(record.ref);
      if (actionForRecord == null || "QUARANTINE".equals(actionForRecord.action)) {
        overlay.quarantined.add(record.ref);
      }
    }
    if ("WITHDRAW_RECORD".equals(action)) {
      overlay.quarantined.add(revision.target);
      return;
    }
    JsonNode replacement = correction.get("replacement");
    if (!(replacement instanceof ObjectNode object) || !sameReplacementContext(revision.target, object)) {
      overlay.quarantined.add(revision.target);
      return;
    }
    ObjectNode contribution = JSON.objectNode();
    contribution.put(
        "derivedContributionId",
        "derived-revision-"
            + framedHash(
                "ontology-use-revision-v1",
                revision.proposal.ref.encoded().getBytes(StandardCharsets.UTF_8),
                revision.target.encoded().getBytes(StandardCharsets.UTF_8),
                revision.proposal.outcome.compact.responseFingerprint().getBytes(StandardCharsets.UTF_8)));
    contribution.set("sourceProposalRef", revision.proposal.ref.toJson());
    contribution.set("targetPriorRef", revision.target.toJson());
    contribution.put("category", revision.target.category);
    contribution.put("effectiveState", "ACCEPTED_DERIVED");
    contribution.set("record", object.deepCopy());
    overlay.derivedContributions.add(contribution);
    overlay.quarantined.add(revision.target);
  }

  private static boolean sameReplacementContext(Ref target, ObjectNode replacement) {
    // The P06 Schema has already constrained the replacement branch to the target category. This
    // finite check keeps an empty or diagnostic object from becoming a derived contribution.
    return !replacement.isEmpty() && !"entities".equals(target.category);
  }

  private static boolean correctionEvidenceWasP06Validated(CatalogInputs inputs, Proposal proposal) {
    UseTaskManifest.Task task;
    try {
      task = inputs.manifest.task(proposal.ref.taskRef);
    } catch (RuntimeException invalidTask) {
      return false;
    }
    if (task.kind() != proposal.ref.kind || proposal.outcome.sourceMap == null) return false;
    JsonNode sourceSet = task.recipe().get("sourceSet");
    if (!(sourceSet instanceof ObjectNode sources)) return false;
    return OntologyResultValidator.matchesFrozenUseEvidenceTree(
        sources, proposal.outcome.sourceMap, proposal.correction);
  }

  private static DefinitionPair definitionPair(CatalogInputs inputs, Record record, Ref correspondence) {
    if (record.outcome.kind != OntologyUseKind.REFERENCE) return null;
    ObjectNode sourceMap = record.outcome.sourceMap;
    if (sourceMap == null || !(sourceMap.get("useFirstDefinitionPairs") instanceof ObjectNode pairs)) return null;
    String key = pointerTail(correspondence.path);
    JsonNode pair = pairs.get(key);
    if (!(pair instanceof ObjectNode value)
        || !fields(value)
            .equals(
                Set.of(
                    "leftDefinition",
                    "rightDefinition",
                    "candidateBasis",
                    "leftBusinessName",
                    "rightBusinessName"))
        || !"EXACT_NAME_LITERAL_NOT_PROOF".equals(value.path("candidateBasis").asText())) return null;
    Ref left = Ref.parse(value.path("leftDefinition"));
    Ref right = Ref.parse(value.path("rightDefinition"));
    ExpectedOwners owners = expectedOwners(inputs, record.outcome.taskRef);
    if (left.equals(right)
        || !"entities".equals(left.category)
        || !"entities".equals(right.category)
        || owners == null
        || !owners.hasFixedPair(left, right)) return null;
    String leftName = concreteCurrentBusinessName(inputs, left);
    String rightName = concreteCurrentBusinessName(inputs, right);
    if (leftName == null
        || rightName == null
        || !leftName.equals(value.path("leftBusinessName").asText())
        || !rightName.equals(value.path("rightBusinessName").asText())
        || !normalizeWhitespace(leftName).equals(normalizeWhitespace(rightName))) return null;
    return new DefinitionPair(left, right);
  }

  private static ExpectedOwners expectedOwners(CatalogInputs inputs, String taskRef) {
    UseTaskManifest.Task task;
    try {
      task = inputs.manifest.task(taskRef);
    } catch (RuntimeException invalidTask) {
      return null;
    }
    if (task.kind() != OntologyUseKind.REFERENCE && task.kind() != OntologyUseKind.BUSINESS_BINDING) {
      return null;
    }
    ObjectNode targetRecipe = task.recipeMetadata();
    String variant = targetRecipe.path("kindVariant").asText();
    UseTaskManifest.Task reference = task;
    if (task.kind() == OntologyUseKind.BUSINESS_BINDING) {
      JsonNode ref = targetRecipe.get("referenceTaskRef");
      if (ref == null || !ref.isTextual()) return null;
      try {
        reference = inputs.manifest.task(ref.textValue());
      } catch (RuntimeException invalidReference) {
        return null;
      }
    }
    if (reference.kind() != OntologyUseKind.REFERENCE
        || !variant.equals(reference.recipeMetadata().path("kindVariant").asText())) return null;
    Map<String, UseTaskManifest.Task> locals = localTasksByUse(inputs);
    Map<String, Map<String, Ref>> owners = new TreeMap<>();
    if ("SOURCE_SELECTION".equals(variant)) {
      String ownerUse = onlyText(reference.recipeMetadata().path("currentOwnerUseRefs"));
      Ref current = concreteCurrent(inputs, locals.get(ownerUse));
      if (current == null) return null;
      List<ObjectNode> candidates = objectRows(reference.recipeMetadata().path("candidates"), "candidateKey");
      if (candidates.isEmpty()) return null;
      int number = 1;
      for (ObjectNode candidate : candidates) {
        UseTaskManifest.Task candidateTask = locals.get(candidate.path("candidateUseRef").asText());
        Ref source = concreteCurrent(inputs, candidateTask);
        if (source == null) return null;
        Map<String, Ref> slots = new TreeMap<>();
        slots.put("SOURCE", source);
        slots.put("CURRENT", current);
        owners.put("comparison-" + number++, Map.copyOf(slots));
      }
    } else if ("GENERAL_LINK".equals(variant)) {
      if (reference.entryIds().size() != 2) return null;
      UseTaskManifest.Task leftTask = technicalLocal(inputs, reference.entryIds().get(0));
      UseTaskManifest.Task rightTask = technicalLocal(inputs, reference.entryIds().get(1));
      Ref left = concreteCurrent(inputs, leftTask);
      Ref right = concreteCurrent(inputs, rightTask);
      String key = reference.recipeMetadata().path("pairKey").asText();
      if (left == null || right == null || key.isBlank()) return null;
      Map<String, Ref> slots = new TreeMap<>();
      slots.put("LEFT", left);
      slots.put("RIGHT", right);
      owners.put(key, Map.copyOf(slots));
    } else {
      return null;
    }
    if (task.kind() == OntologyUseKind.BUSINESS_BINDING) {
      String key = "SOURCE_SELECTION".equals(variant)
          ? targetRecipe.path("candidateKey").asText()
          : targetRecipe.path("pairKey").asText();
      if ("SOURCE_SELECTION".equals(variant)) {
        String comparison = comparisonKey(reference.recipeMetadata(), key);
        Map<String, Ref> fixed = owners.get(comparison);
        if (fixed == null) return null;
        owners = new TreeMap<>(Map.of(comparison, fixed));
      } else if (!owners.containsKey(key)) {
        return null;
      }
    }
    return new ExpectedOwners(owners);
  }

  private static Map<String, UseTaskManifest.Task> localTasksByUse(CatalogInputs inputs) {
    Map<String, UseTaskManifest.Task> result = new TreeMap<>();
    for (UseTaskManifest.Task task : inputs.manifest.tasks()) {
      if (task.kind() != OntologyUseKind.LOCAL) continue;
      String use = task.recipeMetadata().path("currentUseRef").asText();
      if (use.isBlank() || result.putIfAbsent(use, task) != null) return Map.of();
    }
    return result;
  }

  private static UseTaskManifest.Task technicalLocal(CatalogInputs inputs, String entryId) {
    List<UseTaskManifest.Task> matches =
        inputs.manifest.tasks().stream()
            .filter(task -> task.kind() == OntologyUseKind.LOCAL)
            .filter(task -> task.entryIds().equals(List.of(entryId)))
            .filter(task -> "BACKEND_OPERATION".equals(task.recipeMetadata().path("rootRole").asText()))
            .toList();
    return matches.size() == 1 ? matches.get(0) : null;
  }

  private static Ref concreteCurrent(CatalogInputs inputs, UseTaskManifest.Task task) {
    if (task == null) return null;
    List<Ref> matches =
        inputs.records.values().stream()
            .filter(record -> record.outcome.kind == OntologyUseKind.LOCAL)
            .filter(record -> task.taskRef().equals(record.ref.taskRef))
            .filter(record -> "entities".equals(record.ref.category))
            .filter(record -> "CURRENT".equals(record.value.path("role").asText()))
            .filter(
                record -> {
                  String kind = record.value.path("modelingKind").asText();
                  return "BUSINESS_ENTITY".equals(kind) || "SUBTYPE".equals(kind);
                })
            .map(record -> record.ref)
            .toList();
    return matches.size() == 1 ? matches.get(0) : null;
  }

  private static String concreteCurrentBusinessName(CatalogInputs inputs, Ref ref) {
    Record record = inputs.records.get(ref);
    if (record == null
        || record.outcome.kind != OntologyUseKind.LOCAL
        || !"entities".equals(ref.category)
        || !ref.equals(concreteCurrent(inputs, inputs.manifest.task(ref.taskRef)))) return null;
    JsonNode name = record.value.get("businessName");
    return name != null && name.isTextual() && !name.textValue().isBlank() ? name.textValue() : null;
  }

  private static Set<Ref> catalogReferences(ObjectNode catalog) {
    Set<Ref> result = new TreeSet<>();
    List<Map.Entry<String, JsonNode>> entries = new ArrayList<>();
    catalog.fields().forEachRemaining(entries::add);
    entries.sort(
        Comparator.comparingInt(
            entry -> {
              if (!entry.getKey().matches("entity-[1-9][0-9]*")) return Integer.MAX_VALUE;
              try {
                return Integer.parseInt(entry.getKey().substring("entity-".length()));
              } catch (NumberFormatException tooLarge) {
                return Integer.MAX_VALUE;
              }
            }));
    int number = 1;
    for (Map.Entry<String, JsonNode> entry : entries) {
      if (!("entity-" + number++).equals(entry.getKey()) || !(entry.getValue() instanceof ObjectNode)) {
        return Set.of();
      }
      result.add(Ref.parse(entry.getValue()));
    }
    return result;
  }

  private static List<ObjectNode> objectRows(JsonNode values, String sortField) {
    if (!(values instanceof ArrayNode array)) return List.of();
    List<ObjectNode> result = new ArrayList<>();
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode object) || object.path(sortField).asText().isBlank()) return List.of();
      result.add(object);
    }
    result.sort(Comparator.comparing(value -> value.path(sortField).asText()));
    return List.copyOf(result);
  }

  private static String onlyText(JsonNode values) {
    return values instanceof ArrayNode array
            && array.size() == 1
            && array.get(0).isTextual()
            && !array.get(0).textValue().isBlank()
        ? array.get(0).textValue()
        : "";
  }

  private static String comparisonKey(ObjectNode recipe, String candidateKey) {
    int number = 1;
    for (ObjectNode candidate : objectRows(recipe.path("candidates"), "candidateKey")) {
      if (candidateKey.equals(candidate.path("candidateKey").asText())) return "comparison-" + number;
      number++;
    }
    return "";
  }

  private static String normalizeWhitespace(String value) {
    return value.replaceAll("\\s+", "");
  }

  private static final class ExpectedOwners {
    final Map<String, Map<String, Ref>> byKey;
    final Set<Ref> references;

    ExpectedOwners(Map<String, Map<String, Ref>> byKey) {
      this.byKey = Map.copyOf(byKey);
      Set<Ref> all = new TreeSet<>();
      byKey.values().forEach(slots -> all.addAll(slots.values()));
      this.references = Set.copyOf(all);
    }

    boolean hasFixedPair(Ref first, Ref second) {
      for (Map<String, Ref> slots : byKey.values()) {
        Set<Ref> values = Set.copyOf(slots.values());
        if (values.size() == 2 && values.contains(first) && values.contains(second)) return true;
      }
      return false;
    }
  }

  private static List<Ref> operationalDependencies(Record record) {
    List<Ref> result = new ArrayList<>();
    ObjectNode value = record.value;
    switch (record.ref.category) {
      case "identities", "properties" -> add(result, value.path("ownerEntityRef"));
      case "relations" -> {
        add(result, value.path("fromEntityRef"));
        add(result, value.path("toEntityRef"));
      }
      case "actions" -> {
        addAll(result, value.path("participantEntityRefs"));
        addAll(result, value.path("ruleRefs"));
      }
      case "rules" -> addAll(result, value.path("actionRefs"));
      case "dimensions" -> {
        addAll(result, value.path("propertyRefs"));
        addAll(result, value.path("relationRefs"));
      }
      case "metrics" -> {
        addAll(result, value.path("dimensionRefs"));
        addFormulaOperands(result, value.path("formula"));
      }
      case "measures" -> addFormulaOperands(result, value.path("expression"));
      case "valueStages" -> {
        addFormulaOperands(result, value.path("assignment"));
        addAll(result, value.path("overwrittenBy"));
      }
      case "valueSummaries" -> addAll(result, value.path("stageRefs"));
      case "quantityComparisons" -> {
        addResolved(result, value.path("baselineRole"));
        addResolved(result, value.path("cumulativeRole"));
      }
      case "calls" -> addResolved(result, value.path("queryRef"));
      case "transforms" -> addAll(result, value.path("overwrittenBy"));
      case "branches" -> {
        for (JsonNode order : value.path("ordering")) add(result, order.path("other"));
      }
      case "algorithmCoverage" -> addAll(result, value.path("branchRefs"));
      case "reference" -> addResolved(result, value.path("targetIdentity"));
      default -> {
        // This is intentionally the P06 finite dependency registry, not a recursive reference scan.
      }
    }
    return List.copyOf(new TreeSet<>(result));
  }

  private static void addFormulaOperands(List<Ref> target, JsonNode formula) {
    for (JsonNode operand : formula.path("operands")) {
      if ("MEASURE".equals(operand.path("kind").asText())) add(target, operand.path("ref"));
    }
  }

  private static void addResolved(List<Ref> target, JsonNode slot) {
    if ("RESOLVED".equals(slot.path("state").asText())) add(target, slot.path("ref"));
  }

  private static void addAll(List<Ref> target, JsonNode values) {
    if (values instanceof ArrayNode array) array.forEach(value -> add(target, value));
  }

  private static void add(List<Ref> target, JsonNode value) {
    if (looksLikeRef(value)) target.add(Ref.parse(value));
  }

  private static List<Ref> references(JsonNode values) {
    List<Ref> result = new ArrayList<>();
    if (looksLikeRef(values)) result.add(Ref.parse(values));
    else if (values instanceof ArrayNode array) array.forEach(value -> add(result, value));
    return result;
  }

  private static List<String> dependencyPointers(ObjectNode record, Ref target) {
    List<String> result = new ArrayList<>();
    dependencyPointers(record, target, "", result);
    return result;
  }

  private static void dependencyPointers(JsonNode node, Ref target, String pointer, List<String> into) {
    if (node instanceof ObjectNode object) {
      if (looksLikeRef(object) && target.equals(Ref.parse(object))) into.add(pointer.isEmpty() ? "/" : pointer);
      object
          .fields()
          .forEachRemaining(
              entry -> dependencyPointers(entry.getValue(), target, pointer + "/" + escape(entry.getKey()), into));
    } else if (node instanceof ArrayNode array) {
      for (int index = 0; index < array.size(); index++) {
        dependencyPointers(array.get(index), target, pointer + "/" + index, into);
      }
    }
  }

  private static Map<Ref, String> decisions(
      ObjectNode basis, String field, Set<Ref> known, boolean correspondence) {
    JsonNode values = basis.get(field);
    if (!(values instanceof ArrayNode array)) throw invalid();
    Map<Ref, String> result = new TreeMap<>();
    Ref previous = null;
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode object) || !fields(object).equals(Set.of("ref", "decision"))) throw invalid();
      Ref ref = Ref.parse(object.path("ref"));
      String decision = text(object, "decision");
      if (!known.contains(ref)
          || (correspondence != "typeCorrespondences".equals(ref.category))
          || !REVIEW_DECISIONS.contains(decision)
          || (previous != null && previous.compareTo(ref) >= 0)
          || result.putIfAbsent(ref, decision) != null) throw invalid();
      previous = ref;
    }
    return result;
  }

  private static Map<String, String> programDecisions(ObjectNode basis, Set<String> known) {
    JsonNode values = basis.get("programDecisions");
    if (!(values instanceof ArrayNode array)) throw invalid();
    Map<String, String> result = new TreeMap<>();
    String previous = null;
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode object)
          || !fields(object).equals(Set.of("programId", "decision"))) throw invalid();
      String id = text(object, "programId");
      String decision = text(object, "decision");
      if (!known.contains(id)
          || !REVIEW_DECISIONS.contains(decision)
          || (previous != null && previous.compareTo(id) >= 0)
          || result.putIfAbsent(id, decision) != null) throw invalid();
      previous = id;
    }
    return result;
  }

  private static List<RevisionDecision> revisions(ObjectNode basis, CatalogInputs inputs) {
    JsonNode values = basis.get("revisionDecisions");
    if (!(values instanceof ArrayNode array)) throw invalid();
    List<RevisionDecision> result = new ArrayList<>();
    String previous = null;
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode object)
          || !fields(object)
              .equals(
                  Set.of(
                      "proposalRef",
                      "proposalResponseFingerprint",
                      "targetPriorRef",
                      "decision",
                      "incomingActions"))) throw invalid();
      ProposalRef proposalRef = ProposalRef.parse(object.path("proposalRef"));
      Proposal proposal = inputs.proposals.get(proposalRef);
      Ref target = Ref.parse(object.path("targetPriorRef"));
      String decision = text(object, "decision");
      boolean validTarget = inputs.records.containsKey(target);
      if (proposal == null
          || !proposal.outcome.compact.responseFingerprint().equals(text(object, "proposalResponseFingerprint"))
          || !target.toJson().equals(proposal.correction.path("targetPriorRef"))
          || !REVIEW_DECISIONS.contains(decision)
          || (!validTarget
              && (!"REPORT_ONLY".equals(proposal.correction.path("suggestedAction").asText())
                  || !CatalogInputs.actualPriorRecord(
                      inputs.manifest, inputs.outcomesByTask, proposal.outcome, target)))
          || (previous != null && previous.compareTo(proposalRef.encoded()) >= 0)) throw invalid();
      List<IncomingAction> actions = incomingActions(object.path("incomingActions"), target, inputs.records);
      if (!validTarget && !actions.isEmpty()) throw invalid();
      result.add(new RevisionDecision(proposal, target, decision, actions));
      previous = proposalRef.encoded();
    }
    return result;
  }

  private static List<IncomingAction> incomingActions(
      JsonNode values, Ref target, Map<Ref, Record> records) {
    if (!(values instanceof ArrayNode array)) throw invalid();
    List<IncomingAction> result = new ArrayList<>();
    String previous = null;
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode object)
          || !fields(object).equals(Set.of("dependentRef", "fieldPointer", "action"))) throw invalid();
      Ref dependent = Ref.parse(object.path("dependentRef"));
      String pointer = text(object, "fieldPointer");
      String action = text(object, "action");
      Record record = records.get(dependent);
      if (record == null
          || !INCOMING_ACTIONS.contains(action)
          || !dependencyPointers(record.value, target).contains(pointer)
          || (previous != null && previous.compareTo(dependent.encoded() + pointer) >= 0)) throw invalid();
      result.add(new IncomingAction(dependent, pointer, action));
      previous = dependent.encoded() + pointer;
    }
    return result;
  }

  private static Map<String, ObjectNode> programMetrics(ObjectNode catalog) {
    Map<String, ObjectNode> result = new TreeMap<>();
    JsonNode values = catalog.get("programMetrics");
    if (!(values instanceof ArrayNode array)) throw invalid();
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode object)) throw invalid();
      String id = text(object, "programId");
      if (!id.startsWith("program-metric-") || result.putIfAbsent(id, object.deepCopy()) != null) throw invalid();
    }
    return result;
  }

  private static Map<ProposalRef, Proposal> proposals(
      ObjectNode catalog,
      UseTaskManifest manifest,
      Map<String, Outcome> outcomes,
      Map<Ref, Record> records) {
    Map<ProposalRef, Proposal> result = new TreeMap<>();
    JsonNode values = catalog.get("proposalRefs");
    if (!(values instanceof ArrayNode array)) throw invalid();
    for (JsonNode value : array) {
      ProposalRef ref = ProposalRef.fromCatalog(value);
      Outcome outcome = outcomes.get(ref.taskRef);
      if (outcome == null || outcome.response == null || outcome.kind != ref.kind) throw invalid();
      JsonNode candidate = outcome.response.at(ref.path);
      if (!(candidate instanceof ObjectNode object)) throw invalid();
      if (ref.path.contains("/correctionRequests/")) {
        if (!looksLikeRef(object.path("targetPriorRef"))
            || !REPLACEMENT_ACTIONS.contains(object.path("suggestedAction").asText())) throw invalid();
        Ref target = Ref.parse(object.path("targetPriorRef"));
        String action = object.path("suggestedAction").asText();
        if (!records.containsKey(target)
            && (!"REPORT_ONLY".equals(action)
                || !CatalogInputs.actualPriorRecord(manifest, outcomes, outcome, target))) throw invalid();
        if (result.putIfAbsent(ref, new Proposal(ref, outcome, object)) != null) throw invalid();
      }
    }
    return result;
  }

  private static void verifyPairDirectory(
      ObjectNode catalog, Map<String, Outcome> outcomes, Map<Ref, Record> records) {
    Set<Ref> expected = new TreeSet<>();
    for (Record record : records.values()) {
      if (record.outcome.kind != OntologyUseKind.LOCAL) expected.add(record.ref);
    }
    Set<Ref> actual = new TreeSet<>();
    JsonNode values = catalog.get("candidateRecords");
    if (!(values instanceof ArrayNode array)) throw invalid();
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode item)
          || !fields(item)
              .equals(
                  Set.of(
                      "ref",
                      "responseFingerprint",
                      "sourceMapSha256",
                      "semanticReviewState",
                      "admissionState"))
          || !"CANDIDATE_UNREVIEWED".equals(item.path("semanticReviewState").asText())
          || !"WITHHELD".equals(item.path("admissionState").asText())) throw invalid();
      Ref ref = Ref.parse(item.path("ref"));
      Record record = records.get(ref);
      if (record == null
          || record.outcome.kind == OntologyUseKind.LOCAL
          || !record.responseFingerprint.equals(text(item, "responseFingerprint"))
          || !record.sourceMapSha256.equals(text(item, "sourceMapSha256"))
          || !actual.add(ref)) throw invalid();
    }
    if (!expected.equals(actual)) throw invalid();
  }

  private static void requireCatalog(
      ObjectNode catalog, OntologyUseCheckpoint first, UseTaskManifest manifest) {
    if (!fields(catalog)
            .equals(
                Set.of(
                    "schemaVersion",
                    "sourceKey",
                    "manifestSha256",
                    "firstCheckpoint",
                    "selectedScopeSha256",
                    "publicationState",
                    "candidateRecords",
                    "programMetrics",
                    "proposalRefs",
                    "isolatedFailures"))
        || !"ontology-use-catalog-v1".equals(text(catalog, "schemaVersion"))
        || !manifest.sourceKey().equals(text(catalog, "sourceKey"))
        || !OntologyCheckpointPublisher.manifestHash(manifest).equals(text(catalog, "manifestSha256"))
        || !OntologyPublicationSupport.metadataNode(first.checkpoint()).equals(catalog.path("firstCheckpoint"))
        || !"CANDIDATE_UNREVIEWED".equals(text(catalog, "publicationState"))
        || !hashText(catalog, "selectedScopeSha256")) throw invalid();
  }

  private static String responseSetHash(List<OntologyUsePublishedOutcome> outcomes) {
    ArrayNode values = JSON.arrayNode();
    outcomes.stream()
        .sorted(Comparator.comparing(OntologyUsePublishedOutcome::taskRef))
        .forEach(outcome -> values.add(outcome.toJson()));
    return hash(values);
  }

  private static String scopeHash(String manifestHash, String selectionHash, ObjectNode checkpoint) {
    return framedHash(
        "ontology-use-catalog-scope-v1",
        manifestHash.getBytes(StandardCharsets.UTF_8),
        selectionHash.getBytes(StandardCharsets.UTF_8),
        canonical(checkpoint));
  }

  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(canonical(value));
  }

  private static byte[] canonical(JsonNode value) {
    return OntologyPublicationSupport.json().encodeCanonical(value).copyToByteArray();
  }

  private static String framedHash(String domain, byte[]... values) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      digest.update(frame(domain.getBytes(StandardCharsets.UTF_8)));
      for (byte[] value : values) digest.update(frame(value));
      return java.util.HexFormat.of().formatHex(digest.digest());
    } catch (Exception unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  private static byte[] frame(byte[] value) {
    return ByteBuffer.allocate(Long.BYTES + value.length).putLong(value.length).put(value).array();
  }

  private static boolean sameCanonical(JsonNode left, JsonNode right) {
    return java.util.Arrays.equals(canonical(left), canonical(right));
  }

  private static boolean looksLikeRef(JsonNode value) {
    return value instanceof ObjectNode object
        && fields(object).equals(Set.of("taskRef", "category", "path"));
  }

  private static Set<String> fields(ObjectNode value) {
    Set<String> result = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(result::add);
    return result;
  }

  private static ObjectNode object(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ObjectNode object)) throw invalid();
    return object;
  }

  private static String text(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) throw invalid();
    return value.textValue();
  }

  private static boolean hashText(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    return value != null && value.isTextual() && value.textValue().matches("[0-9a-f]{64}");
  }

  private static List<String> pointerTokens(Ref ref) {
    return java.util.Arrays.stream(ref.path.substring(1).split("/", -1))
        .map(token -> token.replace("~1", "/").replace("~0", "~"))
        .toList();
  }

  private static String pointerTail(String pointer) {
    int index = pointer.lastIndexOf('/');
    if (index < 0 || index == pointer.length() - 1) throw invalid();
    return pointer.substring(index + 1).replace("~1", "/").replace("~0", "~");
  }

  private static String escape(String value) {
    return value.replace("~", "~0").replace("/", "~1");
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ontology use catalog consumer is invalid");
  }

  private record Ref(String taskRef, String category, String path) implements Comparable<Ref> {
    Ref {
      new OntologyRecordRef(taskRef, category, path);
    }

    static Ref parse(JsonNode value) {
      if (!looksLikeRef(value)) throw invalid();
      return new Ref(value.path("taskRef").asText(), value.path("category").asText(), value.path("path").asText());
    }

    ObjectNode toJson() {
      return JSON.objectNode().put("taskRef", taskRef).put("category", category).put("path", path);
    }

    String encoded() {
      return taskRef + "\u001f" + category + "\u001f" + path;
    }

    @Override
    public int compareTo(Ref other) {
      return encoded().compareTo(other.encoded());
    }
  }

  private record ProposalRef(String taskRef, OntologyUseKind kind, String path)
      implements Comparable<ProposalRef> {
    static ProposalRef parse(JsonNode value) {
      if (!(value instanceof ObjectNode object)
          || !fields(object).equals(Set.of("taskRef", "kind", "path"))) throw invalid();
      return new ProposalRef(text(object, "taskRef"), kind(text(object, "kind")), pointer(text(object, "path")));
    }

    static ProposalRef fromCatalog(JsonNode value) {
      if (!(value instanceof ObjectNode object)
          || !fields(object).equals(Set.of("taskRef", "kind", "path", "applicationState"))
          || !"PENDING_REVIEW".equals(text(object, "applicationState"))) throw invalid();
      return new ProposalRef(text(object, "taskRef"), kind(text(object, "kind")), pointer(text(object, "path")));
    }

    ObjectNode toJson() {
      return JSON.objectNode().put("taskRef", taskRef).put("kind", kind.name()).put("path", path);
    }

    String encoded() {
      return taskRef + "\u001f" + kind.name() + "\u001f" + path;
    }

    @Override
    public int compareTo(ProposalRef other) {
      return encoded().compareTo(other.encoded());
    }

    private static OntologyUseKind kind(String value) {
      try {
        return OntologyUseKind.valueOf(value);
      } catch (IllegalArgumentException invalid) {
        throw invalid();
      }
    }

    private static String pointer(String value) {
      if (!value.startsWith("/")) throw invalid();
      return value;
    }
  }

  private record DefinitionPair(Ref left, Ref right) {
    String key() {
      return left.compareTo(right) < 0 ? left.encoded() + "|" + right.encoded() : right.encoded() + "|" + left.encoded();
    }
  }
}
