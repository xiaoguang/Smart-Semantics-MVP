package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalEnvelopeKind;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.PublicContentExposure;
import org.sourceanalysis.app.artifact.ReopenedModulePublication;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRunInputs;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore;

/** Reopens the bounded private business-view inputs at their persisted source boundary. */
public final class OntologyBusinessViewImport {
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();

  private OntologyBusinessViewImport() {}

  /** Projects saved current semantics without authenticating the caller-supplied wrapper. */
  public static ObjectNode projectCurrentSemanticState(ObjectNode savedWrapper) {
    if (savedWrapper == null
        || !fields(savedWrapper)
            .equals(Set.of("schemaVersion", "effectiveCatalog", "derivedView", "protectedByTargetCorrection"))
        || !"ontology-protected-by-target-catalog-v1".equals(savedWrapper.path("schemaVersion").asText())) {
      throw invalid("current wrapper shape");
    }
    ObjectNode effective = object(savedWrapper.get("effectiveCatalog"));
    ObjectNode projection = object(effective.get("projectionData"));
    ObjectNode derived = object(savedWrapper.get("derivedView"));
    ObjectNode derivedEffective = object(derived.get("effectiveCatalog"));
    ArrayNode evidence = currentArray(derived, "memberEvidence");
    ArrayNode records = currentArray(derivedEffective, "records");
    object(savedWrapper.get("protectedByTargetCorrection"));

    ObjectNode result = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    result.put("schemaVersion", "ontology-current-semantic-projection-v1");
    ArrayNode sources = result.putArray("sourceRecords");
    ArrayNode candidates = result.putArray("candidateRecords");
    ArrayNode unadopted = result.putArray("unadoptedRecords");
    ArrayNode dispositions = result.putArray("taskDispositions");
    ObjectNode overlay = result.putObject("effectiveOverlay");
    ArrayNode protectedRecords = result.putArray("protectedRecords");
    ArrayNode dependencies = result.putArray("protectedDependencies");
    ArrayNode archives = result.putArray("archivedFieldRefs");
    ArrayNode issues = result.putArray("projectionIssues");

    Map<String, JsonNode> sourceBodies = new HashMap<>();
    Map<String, String> sourceRefs = new HashMap<>();
    projectCurrentCandidates(currentArray(projection, "candidateRecords"), candidates, sources,
        archives, sourceBodies, sourceRefs, "candidateRecords");
    projectCurrentCandidates(currentArray(projection, "unadoptedRecords"), unadopted, sources,
        archives, sourceBodies, sourceRefs, "unadoptedRecords");
    ArrayNode originalDispositions = currentArray(projection, "taskDispositions");
    for (int i = 0; i < originalDispositions.size(); i++) {
      ObjectNode source = object(originalDispositions.get(i));
      String path = "/effectiveCatalog/projectionData/taskDispositions/" + i;
      ObjectNode target = dispositions.addObject();
      source.fields().forEachRemaining(field -> {
        String name = field.getKey();
        if ("rawArtifacts".equals(name)) {
          currentArchive(archives, path + "/rawArtifacts", field.getValue());
        } else if ("candidates".equals(name)) {
          ArrayNode inputCandidates = currentArray(source, "candidates");
          ArrayNode outputCandidates = target.putArray("candidates");
          for (int j = 0; j < inputCandidates.size(); j++) {
            ObjectNode inputCandidate = object(inputCandidates.get(j));
            ObjectNode outputCandidate = outputCandidates.addObject();
            String candidatePath = path + "/candidates/" + j;
            inputCandidate.fields().forEachRemaining(candidateField -> {
              if ("sourceMaps".equals(candidateField.getKey())
                  || "rawParts".equals(candidateField.getKey())) {
                currentArchive(archives, candidatePath + "/" + candidateField.getKey(), candidateField.getValue());
              } else {
                outputCandidate.set(candidateField.getKey(), candidateField.getValue().deepCopy());
              }
            });
          }
        } else {
          target.set(name, field.getValue().deepCopy());
        }
      });
    }
    effective.fields().forEachRemaining(field -> {
      if ("rawArtifacts".equals(field.getKey())) {
        currentArchive(archives, "/effectiveCatalog/rawArtifacts", field.getValue());
      } else if ("projectionData".equals(field.getKey())) {
        ObjectNode projected = overlay.putObject("projectionData");
        projection.fields().forEachRemaining(value -> {
          if (!Set.of("candidateRecords", "unadoptedRecords", "taskDispositions").contains(value.getKey())) {
            projected.set(value.getKey(), value.getValue().deepCopy());
          }
        });
      } else {
        overlay.set(field.getKey(), field.getValue().deepCopy());
      }
    });
    currentArchive(archives, "/protectedByTargetCorrection", savedWrapper.get("protectedByTargetCorrection"));
    Set<String> emittedDependencies = new HashSet<>();
    for (JsonNode evidenceValue : evidence) {
      ObjectNode member = object(evidenceValue);
      String kind = required(member, "kind");
      String id = required(member, "id");
      ObjectNode protectedItem = protectedRecords.addObject();
      protectedItem.set("evidence", member.deepCopy());
      List<ObjectNode> matches = new ArrayList<>();
      for (JsonNode value : records) {
        if (value instanceof ObjectNode row && kind.equals(row.path("kind").asText())
            && id.equals(row.path("key").asText())) matches.add(row);
      }
      if (matches.size() != 1) {
        protectedItem.put("conservation", false);
        currentIssue(issues, "PROTECTED_RECORD_NOT_UNIQUE", id, id);
        continue;
      }
      ObjectNode after = matches.get(0);
      protectedItem.set("record", after.deepCopy());
      protectedItem.put("conservation", true);
      Set<String> visited = new HashSet<>();
      List<String> references = new ArrayList<>();
      currentReference(after, "from", references);
      currentReference(after, "to", references);
      currentReference(after, "documentRef", references);
      currentReference(after, "parentRef", references);
      JsonNode connections = after.path("connections");
      if (connections.isArray()) {
        for (JsonNode connection : connections) {
          currentReference(connection, "holderRef", references);
          currentReference(connection, "targetRef", references);
        }
      }
      boolean closed = true;
      if ("relations".equals(kind)) {
        for (String endpoint : List.of("from", "to")) {
          if (!after.path(endpoint).isTextual() || after.path(endpoint).asText().isBlank()) {
            currentIssue(issues, "PROTECTED_ENDPOINT_MISSING", id, endpoint);
            closed = false;
          }
        }
      }
      for (int index = 0; index < references.size(); index++) {
        String ref = references.get(index);
        if (!visited.add(ref)) continue;
        ObjectNode dependency = currentDependency(ref, records, derivedEffective, effective);
        if (dependency == null) {
          currentIssue(issues, "PROTECTED_DEPENDENCY_UNRESOLVED", id, ref);
          closed = false;
          continue;
        }
        if (emittedDependencies.add(ref)) dependencies.add(dependency.deepCopy());
        currentReference(dependency, "documentRef", references);
        currentReference(dependency, "parentRef", references);
      }
      protectedItem.put("dependenciesClosed", closed);
    }
    return result;
  }

  private static void projectCurrentCandidates(
      ArrayNode input, ArrayNode output, ArrayNode sources, ArrayNode archives,
      Map<String, JsonNode> sourceBodies, Map<String, String> sourceRefs, String collection) {
    Set<String> seen = new HashSet<>();
    for (int i = 0; i < input.size(); i++) {
      ObjectNode candidate = object(input.get(i));
      ObjectNode identity = object(candidate.get("identity"));
      ObjectNode record = object(candidate.get("record"));
      String task = required(identity, "taskRef");
      String sourceKind = required(identity, "sourceKind");
      if (!task.equals(required(record, "taskRef")) || !sourceKind.equals(required(record, "sourceKind"))) {
        throw invalid("candidate record identity");
      }
      String key = sourceKind + "\u0000" + task;
      if (!seen.add(key)) throw invalid("duplicate candidate identity");
      JsonNode previous = sourceBodies.putIfAbsent(key, record);
      if (previous != null && !previous.equals(record)) throw invalid("conflicting source record");
      String ref = sourceRefs.get(key);
      if (ref == null) {
        ObjectNode identityKey = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        identityKey.put("sourceKind", sourceKind).put("taskRef", task);
        ref = "source-record:" + canonicalHash(identityKey);
        sourceRefs.put(key, ref);
        ObjectNode source = sources.addObject();
        source.put("recordRef", ref);
        ObjectNode body = source.putObject("record");
        record.fields().forEachRemaining(field -> {
          if (!"rawParts".equals(field.getKey())) body.set(field.getKey(), field.getValue().deepCopy());
        });
      }
      if (record.has("rawParts")) {
        currentArchive(archives, "/effectiveCatalog/projectionData/" + collection + "/" + i + "/record/rawParts", record.get("rawParts"));
      }
      ObjectNode projected = output.addObject();
      candidate.fields().forEachRemaining(field -> {
        if (!"record".equals(field.getKey())) projected.set(field.getKey(), field.getValue().deepCopy());
      });
      projected.put("recordRef", ref);
    }
  }

  private static ArrayNode currentArray(ObjectNode node, String name) {
    if (!(node.get(name) instanceof ArrayNode array)) throw invalid(name + " array required");
    return array;
  }

  private static void currentArchive(ArrayNode archives, String pointer, JsonNode value) {
    archives.addObject().put("owner", "CURRENT_PUBLICATION").put("pointer", pointer)
        .put("valueKind", value.getNodeType().name());
  }

  private static void currentReference(JsonNode value, String field, List<String> references) {
    JsonNode ref = value.path(field);
    if (ref.isTextual() && !ref.textValue().isBlank()) references.add(ref.textValue());
  }

  private static void currentIssue(ArrayNode issues, String code, String target, String reference) {
    issues.addObject().put("code", code).put("target", target).put("reference", reference);
  }

  private static ObjectNode currentDependency(
      String key, ArrayNode records, ObjectNode derived, ObjectNode effective) {
    List<JsonNode> collections = List.of(records, derived.path("objects"), derived.path("detailLines"),
        effective.path("objects"), effective.path("detailLines"));
    for (int index = 0; index < collections.size(); index++) {
      JsonNode array = collections.get(index);
      if (!array.isArray()) continue;
      ObjectNode found = null;
      for (JsonNode value : array) {
        if (value instanceof ObjectNode row && key.equals(row.path("key").asText())
            && (index != 0 || "objects".equals(row.path("kind").asText()))) {
          if (found != null) return null;
          found = row;
        }
      }
      if (found != null) return found;
    }
    return null;
  }

  /** Finite derivation inputs captured only after the owning import has authenticated them. */
  private static final class ReplaySeed {
    private final String profile;
    private final ObjectNode inputs;

    private ReplaySeed(String profile, ObjectNode inputs) {
      this.profile = profile;
      this.inputs = inputs.deepCopy();
    }

    private ObjectNode toJson() {
      ObjectNode seed = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
      seed.put("schemaVersion", "ontology-reviewed-semantic-seed-v1");
      seed.put("profile", profile);
      seed.set("inputs", inputs.deepCopy());
      return seed;
    }

    private ObjectNode replay() {
      if ("BASELINE".equals(profile)) {
        return OntologyBusinessViewDerivation.derive(
                OntologyBusinessViewDerivation.VerifiedViewContext.fromVerifiedEvidence(
                    object(inputs.path("baseline")),
                    new OntologyBusinessViewDerivation.VerifiedReviewSnapshot(List.of())),
                OntologyBusinessViewDerivation.ReviewedViewPlan.empty())
            .toJson();
      }
      if ("FINITE".equals(profile)) {
        List<OntologyBusinessViewDerivation.VerifiedFiniteReview> reviews = new ArrayList<>();
        for (JsonNode value : currentArray(inputs, "reviews")) {
          ObjectNode review = object(value);
          reviews.add(new OntologyBusinessViewDerivation.VerifiedFiniteReview(
              required(review, "pointer"), object(review.path("originalRecord")),
              object(review.path("decision")), object(review.path("evidence"))));
        }
        return OntologyBusinessViewDerivation.deriveFiniteReviews(
                object(inputs.path("baseline")), reviews)
            .toJson();
      }
      if ("RETAINED".equals(profile) || "HISTORICAL".equals(profile)) {
        var context = new OntologyRetainedViewProjection.VerifiedRetainedViewContext(
            object(inputs.path("original")), object(inputs.path("presentation")),
            object(inputs.path("relations")), object(inputs.path("content")),
            object(inputs.path("isolated")), object(inputs.path("literal")),
            currentArray(inputs, "bindings"), currentArray(inputs, "meanings"),
            currentArray(inputs, "operations"), object(inputs.path("typeDecisions")));
        if ("RETAINED".equals(profile)) return OntologyRetainedViewProjection.derive(context);
        List<OntologyBusinessViewDerivation.VerifiedRecord> records = new ArrayList<>();
        for (JsonNode value : currentArray(inputs, "records")) {
          ObjectNode captured = object(value);
          ObjectNode record = object(captured.path("record"));
          ObjectNode raw = object(record.path("rawRecord"));
          List<ObjectNode> witnesses = new ArrayList<>();
          for (JsonNode witness : currentArray(record, "witnesses")) witnesses.add(object(witness));
          if (!captured.path("sourceEligible").isBoolean()) throw invalid("replay source eligibility");
          JsonNode status = record.get("sourceMappingStatus");
          records.add(new OntologyBusinessViewDerivation.VerifiedRecord(
              required(record, "kind"), required(record, "id"), raw,
              object(record.path("facet")), object(record.path("sourceBasis")),
              object(record.path("provenance")), witnesses,
              captured.path("sourceEligible").booleanValue()
                  ? new OntologyBusinessViewDerivation.VerifiedState(raw) : null,
              status == null ? null : status.textValue()));
        }
        return replayHistoricalRetained(context, records);
      }
      throw invalid("unknown replay profile");
    }
  }

  private static ReplaySeed retainedReplaySeed(
      String profile,
      OntologyRetainedViewProjection.VerifiedRetainedViewContext context,
      ArrayNode records) {
    ObjectNode seed = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    seed.set("original", context.original);
    seed.set("presentation", context.presentation);
    seed.set("relations", context.relations);
    seed.set("content", context.content);
    seed.set("isolated", context.isolated);
    seed.set("literal", context.literal);
    seed.set("bindings", context.bindings);
    seed.set("meanings", context.meanings);
    seed.set("operations", context.operations);
    seed.set("typeDecisions", context.typeDecisions);
    if (records != null) seed.set("records", records);
    return new ReplaySeed(profile, seed);
  }

  /** Opaque result of a physical import; it is not a semantic admission. */
  public static final class VerifiedBusinessView {
    private final ObjectNode recipe;
    private final ObjectNode derived;
    private final ObjectNode reviewedPlan;
    private final ReplaySeed replaySeed;
    private final int physicalFileReads;
    private final OntologyRefinementInput.Budget budget;

    private VerifiedBusinessView(
        ObjectNode recipe,
        ReplaySeed replaySeed,
        ObjectNode reviewedPlan,
        int physicalFileReads,
        OntologyRefinementInput.Budget budget) {
      this.recipe = recipe.deepCopy();
      this.replaySeed = Objects.requireNonNull(replaySeed);
      this.derived = replaySeed.replay();
      this.reviewedPlan = reviewedPlan.deepCopy();
      this.physicalFileReads = physicalFileReads;
      this.budget = Objects.requireNonNull(budget);
    }

    /** Returns the single saved derivation as a detached internal value. */
    public ObjectNode derivedView() {
      return derived.deepCopy();
    }

    /** Returns the authenticated review plan as a detached value. */
    public ObjectNode reviewedViewPlan() {
      return reviewedPlan.deepCopy();
    }

    /** Recomputes the view from the finite inputs authenticated during this import. */
    public ObjectNode replayBusinessView() {
      return replaySeed.replay();
    }

    ObjectNode privateLineage() {
      ObjectNode value = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
      value.put("schemaVersion", "ontology-business-view-private-lineage-v1");
      value.set("internalDerived", derived.deepCopy());
      value.set("reviewedViewPlan", reviewedPlan.deepCopy());
      return value;
    }

    /** Rechecks that the consuming publication uses exactly the authenticated binding. */
    public void requireBinding(
        SelectedSourceBasis basis,
        ModulePublicationReference parent,
        OntologyRefinementInput.Scope scope,
        OntologyRefinementInput.Budget expectedBudget) {
      if (!OntologyPublicationSupport.metadataNode(basis).equals(recipe.path("sourceBasis"))
          || !OntologyPublicationSupport.metadataNode(parent)
              .equals(recipe.path("parentCheckpoint"))
          || !scope.fingerprint().equals(recipe.path("scope").path("fingerprint").asText())
          || !strings(scope.taskRefs()).equals(recipe.path("scope").path("taskRefs"))
          || !budget.equals(expectedBudget)) {
        throw invalid("publication binding mismatch");
      }
    }

    boolean retainedProfile() {
      return "RETAINED_REVIEWED_VIEW".equals(recipe.path("profile").asText());
    }

    boolean sourceReviewOnly() {
      for (JsonNode item : recipe.path("recordEvidence")) {
        if (!"FINITE_SOURCE_REVIEW".equals(item.path("sourceKind").asText())) return false;
      }
      return true;
    }

    int physicalFileReads() {
      return physicalFileReads;
    }
  }

  /** A same-source in-memory handoff; publication and semantic admission are separate operations. */
  public static final class VerifiedSemanticHandoff {
    private final ObjectNode semanticState;
    private final OntologyRunInputs sourceInputs;
    private final SelectedSourceBasis sourceBasis;
    private final OntologyRunOutput originalOutput;
    private final ModulePublicationReference checkpoint;
    private final ReplaySeed replaySeed;
    private final List<ArtifactDescriptor> publishedDescriptors;
    private final boolean formalProvenance;

    private VerifiedSemanticHandoff(
        ObjectNode semanticState,
        OntologyRunInputs sourceInputs,
        SelectedSourceBasis sourceBasis,
        OntologyRunOutput originalOutput,
        ModulePublicationReference checkpoint,
        ReplaySeed replaySeed,
        List<ArtifactDescriptor> publishedDescriptors,
        boolean formalProvenance) {
      this.semanticState = semanticState;
      this.sourceInputs = sourceInputs;
      this.sourceBasis = sourceBasis;
      this.originalOutput = originalOutput;
      this.checkpoint = checkpoint;
      this.replaySeed = replaySeed;
      this.publishedDescriptors = List.copyOf(publishedDescriptors);
      this.formalProvenance = formalProvenance;
    }

    public ObjectNode semanticState() {
      return semanticState.deepCopy();
    }

    public OntologyRunInputs sourceInputs() {
      return sourceInputs;
    }

    public SelectedSourceBasis sourceBasis() {
      return sourceBasis;
    }

    public OntologyRunOutput originalOutput() {
      return originalOutput;
    }

    /** Only a freshly reopened published handoff has a publication checkpoint. */
    public ModulePublicationReference checkpoint() {
      if (checkpoint == null) throw new IllegalStateException("handoff is not published");
      return checkpoint;
    }

    public ObjectNode replayBusinessView() {
      return replaySeed.replay();
    }

    void requireFormalProvenance() {
      if (!formalProvenance) throw invalid("formal seal provenance required");
    }

    List<ArtifactDescriptor> publishedDescriptors() {
      checkpoint();
      return publishedDescriptors;
    }

    ObjectNode publishedScope() {
      checkpoint();
      return object(semanticState.path("scope")).deepCopy();
    }
  }

  /** A current view derived from one freshly reopened handoff, not a new semantic admission. */
  public static final class VerifiedCurrentBusinessView {
    private final ModulePublicationReference handoffCheckpoint;
    private final ObjectNode derivedView;
    private final VerifiedSemanticHandoff handoff;
    private final ObjectNode adoptionPlan;
    private final boolean semanticCompletion;
    private final boolean semanticResolution;
    private boolean protectedCorrespondence;
    private boolean independentSourceQualification;
    private boolean scopedSourceRecovery;
    private boolean historicalWitnessCompatibility;
    private ModulePublicationReference publishedCheckpoint;
    private ObjectNode scopedReferenceEvidence;

    private VerifiedCurrentBusinessView(
        ModulePublicationReference handoffCheckpoint, ObjectNode derivedView,
        VerifiedSemanticHandoff handoff, ObjectNode adoptionPlan, boolean semanticCompletion,
        boolean semanticResolution) {
      this.handoffCheckpoint = handoffCheckpoint;
      this.derivedView = derivedView;
      this.handoff = handoff;
      this.adoptionPlan = adoptionPlan == null ? null : adoptionPlan.deepCopy();
      this.semanticCompletion = semanticCompletion;
      this.semanticResolution = semanticResolution;
    }

    public ModulePublicationReference handoffCheckpoint() {
      return handoffCheckpoint;
    }

    public ObjectNode derivedView() {
      return derivedView.deepCopy();
    }

    /** A detached, verified private plan; absent for the legacy v12 view. */
    public ObjectNode adoptionPlan() {
      return adoptionPlan == null ? null : adoptionPlan.deepCopy();
    }

    public boolean semanticCompletionEnabled() {
      return semanticCompletion;
    }

    public boolean semanticResolutionEnabled() {
      return semanticResolution;
    }

    public boolean protectedCorrespondenceEnabled() { return protectedCorrespondence; }
    public boolean independentSourceQualificationEnabled() { return independentSourceQualification; }
    public boolean scopedSourceRecoveryEnabled() { return scopedSourceRecovery; }
    public boolean historicalWitnessCompatibilityEnabled() { return historicalWitnessCompatibility; }
    public boolean scopedReferenceAdoptionEnabled() { return scopedReferenceEvidence != null; }
    public boolean scopedGraphEdgePreservationEnabled() {
      return scopedReferenceEvidence != null && Set.of("scoped-reference-rule-v2", "scoped-reference-rule-v3", "scoped-reference-rule-v4").contains(scopedReferenceEvidence.path("ruleVersion").asText());
    }
    public boolean quantityRolePresentationEnabled() {
      return scopedReferenceEvidence != null && Set.of("scoped-reference-rule-v3", "scoped-reference-rule-v4").contains(scopedReferenceEvidence.path("ruleVersion").asText());
    }
    public boolean businessReadinessAssessmentEnabled() { return scopedReferenceEvidence != null && "scoped-reference-rule-v4".equals(scopedReferenceEvidence.path("ruleVersion").asText()); }
    public OntologyRunInputs sourceInputs() { return handoff.sourceInputs(); }
    public SelectedSourceBasis sourceBasis() { return handoff.sourceBasis(); }
    ModulePublicationReference scopedBaseCheckpoint() {
      return scopedReferenceEvidence == null ? null : OntologyPublicationSupport.metadataModuleReference(object(scopedReferenceEvidence.path("baseViewCheckpoint")));
    }

    /** The source output whose claims are retained by this derived view. */
    public OntologyRunOutput originalOutput() {
      return handoff.originalOutput();
    }

    VerifiedSemanticHandoff handoff() {
      return handoff;
    }
  }

  /** Derives a view from a published handoff while preserving the two source namespaces. */
  public static VerifiedCurrentBusinessView deriveCurrentBusinessView(
      VerifiedSemanticHandoff handoff) {
    if (handoff == null) throw invalid("published handoff required");
    ModulePublicationReference checkpoint = handoff.checkpoint();
    ObjectNode derived = handoff.replayBusinessView();
    ObjectNode current = object(handoff.semanticState.path("currentProjection"));
    ObjectNode currentOrigin = object(handoff.semanticState.path("currentOrigin"));
    ObjectNode effective = object(derived.path("effectiveCatalog"));
    ArrayNode members = currentArray(derived, "memberEvidence");
    ArrayNode issues = currentArray(derived, "issues");
    for (JsonNode issue : currentArray(current, "projectionIssues")) {
      issues.add(issue.deepCopy());
    }
    ArrayNode objects = currentViewArray(effective, "objects");
    ArrayNode records = currentViewArray(effective, "records");
    ArrayNode relations = currentViewArray(effective, "relations");
    ObjectNode presentation;
    if (derived.path("presentationData").isObject()) {
      presentation = object(derived.path("presentationData"));
    } else if (derived.has("presentationData") && !derived.path("presentationData").isNull()) {
      throw invalid("current presentation shape");
    } else {
      presentation = effective.path("data").isObject()
          ? object(effective.path("data")).deepCopy()
          : com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
      derived.set("presentationData", presentation);
    }
    ObjectNode normalized = currentViewObject(presentation, "normalizedRecords");
    ArrayNode presentedObjects = currentViewArray(normalized, "objects");
    ArrayNode presentedRelations = currentViewArray(normalized, "relations");

    Map<String, String> dependencyIds = new HashMap<>();
    for (JsonNode value : currentArray(current, "protectedDependencies")) {
      ObjectNode original = object(value);
      String key = required(original, "key");
      if (dependencyIds.putIfAbsent(key, currentViewId(currentOrigin, "objects", key)) != null)
        throw invalid("duplicate current dependency");
    }
    Set<String> newIds = new HashSet<>();
    for (JsonNode value : currentArray(current, "protectedDependencies")) {
      ObjectNode original = object(value);
      String key = required(original, "key");
      String id = dependencyIds.get(key);
      requireNewCurrentIdentity(id, objects, records, relations, newIds);
      ObjectNode projected = original.deepCopy();
      projected.put("key", id);
      projected.put("id", id);
      projected.put("displayRole", "OBSERVATION");
      rewriteCurrentReferences(projected, dependencyIds, currentOrigin, id, issues);
      objects.add(projected.deepCopy());
      records.add(projected.deepCopy());
      presentedObjects.add(projected);
      ObjectNode member = members.addObject();
      member.put("authority", "CURRENT_HANDOFF_DEPENDENCY");
      member.put("id", id);
      member.set("originalRecord", original.deepCopy());
    }
    for (JsonNode value : currentArray(current, "protectedRecords")) {
      ObjectNode item = object(value);
      ObjectNode evidence = object(item.path("evidence"));
      String originalKey = required(evidence, "id");
      if (!item.path("conservation").asBoolean()) {
        ObjectNode member = members.addObject();
        member.put("authority", "CURRENT_HANDOFF_UNRESOLVED");
        member.set("originalEvidence", evidence.deepCopy());
        ObjectNode issue = issues.addObject();
        issue.put("code", "CURRENT_PROTECTED_RECORD_UNAVAILABLE");
        issue.put("recordRef", currentViewId(currentOrigin, required(evidence, "kind"), originalKey));
        continue;
      }
      ObjectNode original = object(item.path("record"));
      String kind = required(original, "kind");
      if (!"relations".equals(kind) || !originalKey.equals(required(original, "key"))) {
        throw invalid("unsupported current protected record");
      }
      String id = currentViewId(currentOrigin, kind, originalKey);
      requireNewCurrentIdentity(id, objects, records, relations, newIds);
      ObjectNode projected = original.deepCopy();
      projected.put("key", id);
      projected.put("id", id);
      if (!projected.has("originalFrom") && original.path("from").isTextual())
        projected.set("originalFrom", original.path("from").deepCopy());
      if (!projected.has("originalTo") && original.path("to").isTextual())
        projected.set("originalTo", original.path("to").deepCopy());
      rewriteCurrentReferences(projected, dependencyIds, currentOrigin, id, issues);
      records.add(projected.deepCopy());
      relations.add(projected.deepCopy());
      presentedRelations.add(projected);
      ObjectNode member = members.addObject();
      member.put("authority", "CURRENT_HANDOFF_RECORD");
      member.put("id", id);
      member.set("originalRecord", original.deepCopy());
      member.set("originalEvidence", evidence.deepCopy());
      ObjectNode displayedEvidence = evidence.deepCopy();
      displayedEvidence.put("id", id);
      displayedEvidence.put("originalId", originalKey);
      members.add(displayedEvidence);
    }
    return new VerifiedCurrentBusinessView(checkpoint, derived, handoff, null, false, false);
  }

  /** Replays the old finite derivation and applies only individually bound view decisions. */
  public static VerifiedCurrentBusinessView deriveCurrentBusinessView(
      VerifiedSemanticHandoff handoff, ObjectNode adoptionPlan) {
    if (handoff == null || adoptionPlan == null) throw invalid("adoption inputs required");
    if (!fields(adoptionPlan).equals(Set.of("schemaVersion", "handoffCheckpoint",
        "correspondenceOutcomeSha256", "reviewInput", "decisions"))
        || !"ontology-current-view-adoption-plan-v1".equals(required(adoptionPlan, "schemaVersion"))
        || !sameCurrentCanonical(adoptionPlan.path("handoffCheckpoint"),
            OntologyPublicationSupport.metadataNode(handoff.checkpoint()))) throw invalid("adoption plan binding");
    ObjectNode state = handoff.semanticState();
    ObjectNode provenance = object(state.path("sealingProvenance"));
    ObjectNode review = object(provenance.path("correspondenceReview"));
    if (!required(adoptionPlan, "correspondenceOutcomeSha256")
        .equals(required(object(review.path("outcomeRef")), "sha256"))) throw invalid("adoption review binding");
    ObjectNode packet = readAdoptionReviewInput(object(adoptionPlan.path("reviewInput")),
        object(provenance.path("archiveInventory")));
    if (!"ontology-separated-review-packet-v1".equals(required(packet, "schemaVersion")))
      throw invalid("adoption review packet");
    Map<String, ObjectNode> targets = new HashMap<>();
    for (JsonNode node : currentArray(packet, "currentTargets")) {
      ObjectNode target = object(node);
      if (targets.putIfAbsent(required(target, "target"), target) != null) throw invalid("duplicate review target");
    }
    Set<String> proofs = new HashSet<>();
    for (JsonNode node : currentArray(packet, "proofIndex")) {
      ObjectNode proof = object(node);
      String kind = required(proof, "kind");
      Set<String> expected = switch (kind) {
        case "CONTIGUOUS_SAVED_SOURCE_UNIT" -> Set.of("proofId", "id", "kind");
        case "LEGACY_REVIEWED_FACT" -> Set.of("proofId", "id", "kind", "attachmentState");
        case "LEGACY_SOURCE_REF" -> Set.of("proofId", "id", "kind", "scopeKey");
        default -> throw invalid("review proof fields");
      };
      if (!fields(proof).equals(expected)) throw invalid("review proof fields");
      if (!proofs.add(required(proof, "proofId"))) throw invalid("duplicate review proof");
      required(proof, "id");
      if (("LEGACY_REVIEWED_FACT".equals(kind) && !proof.path("attachmentState").isTextual())
          || ("LEGACY_SOURCE_REF".equals(kind) && !proof.path("scopeKey").isTextual()))
        throw invalid("review proof fields");
    }
    VerifiedCurrentBusinessView baseline = deriveCurrentBusinessView(handoff);
    ObjectNode derived = baseline.derivedView();
    ObjectNode oldView = handoff.replayBusinessView();
    ObjectNode projection = object(state.path("currentProjection"));
    ObjectNode origin = object(state.path("currentOrigin"));
    ObjectNode response = object(review.path("parsedResponse"));
    ArrayNode dispositions = currentViewArray(derived, "dispositions");
    Map<String, Integer> idCounts = new HashMap<>();
    Map<List<String>, Integer> slotCounts = new HashMap<>();
    for (JsonNode value : currentArray(adoptionPlan, "decisions")) {
      if (value.path("decisionId").isTextual()) idCounts.merge(value.path("decisionId").textValue(), 1, Integer::sum);
      if (value.path("targetRecordRef").isTextual() && value.path("facet").isTextual() && value.path("slot").isTextual())
        slotCounts.merge(List.of(value.path("targetRecordRef").textValue(), value.path("facet").textValue(),
            value.path("slot").textValue()), 1, Integer::sum);
    }
    Set<String> decisionIds = new HashSet<>();
    Set<String> usedSlots = new HashSet<>();
    Map<String, String> appliedScopes = new java.util.LinkedHashMap<>();
    int index = 0;
    for (JsonNode value : currentArray(adoptionPlan, "decisions")) {
      String decisionId = value.path("decisionId").isTextual()
          ? value.path("decisionId").textValue() : "decision-" + index;
      index++;
      String status = "REJECT";
      String reason = "DECISION_INVALID";
      String targetRef = value.path("targetRecordRef").asText("");
      try {
        ObjectNode decision = adoptionObject(value);
        if (!fields(decision).equals(Set.of("decisionId", "targetKey", "targetRecordRef", "expectedRecordSha256",
            "facet", "slot", "disposition", "proposalPointer", "targetDefinitionRef",
            "expectedTargetDefinitionSha256", "scopeRef", "evidenceRefs", "reasonCode")))
          throw new RejectedAdoption("DECISION_FIELDS_INVALID");
        decisionId = adoptionText(decision, "decisionId");
        if (idCounts.getOrDefault(decisionId, 0) != 1 || !decisionIds.add(decisionId))
          throw new RejectedAdoption("DUPLICATE_DECISION_ID");
        String targetKey = adoptionText(decision, "targetKey");
        targetRef = adoptionText(decision, "targetRecordRef");
        String facet = adoptionText(decision, "facet");
        String slot = adoptionText(decision, "slot");
        if (slotCounts.getOrDefault(List.of(targetRef, facet, slot), 0) != 1)
          throw new RejectedAdoption("DUPLICATE_DECISION_SLOT");
        String requested = adoptionText(decision, "disposition");
        adoptionText(decision, "reasonCode");
        if (!Set.of("APPLY", "DEFER", "REJECT").contains(requested)) throw new RejectedAdoption("DISPOSITION_INVALID");
        ObjectNode target = targets.get(targetKey);
        if (target == null) throw new RejectedAdoption("TARGET_NOT_FOUND");
        ObjectNode inputRecord = adoptionObject(target.path("currentRecord"));
        String scopeRef = adoptionText(decision, "scopeRef");
        if (!targetRef.equals(adoptionText(inputRecord, "key"))
            || !scopeRef.equals(adoptionText(target, "currentRelationRef"))
            || !("current/" + targetRef).equals(scopeRef)) throw new RejectedAdoption("TARGET_BINDING_MISMATCH");
        ObjectNode protectedRecord = adoptionProtectedRecord(projection, targetRef);
        if (!canonicalHash(protectedRecord).equals(adoptionText(decision, "expectedRecordSha256")))
          throw new RejectedAdoption("RECORD_PREIMAGE_MISMATCH");
        String pointer = adoptionText(decision, "proposalPointer");
        String escapedTarget = targetKey.replace("~", "~0").replace("/", "~1");
        String member = switch (slot) { case "FROM" -> "fromBinding"; case "TO" -> "toBinding";
          case "RELATION" -> "oldObservation"; default -> throw new RejectedAdoption("SLOT_INVALID"); };
        if (!pointer.equals("/byTarget/" + escapedTarget + "/" + member)) throw new RejectedAdoption("PROPOSAL_POINTER_MISMATCH");
        ObjectNode proposal = adoptionObject(response.at(pointer));
        ArrayNode evidenceRefs = adoptionArray(decision, "evidenceRefs");
        Set<String> requestedEvidence = adoptionStrings(evidenceRefs);
        if (!requestedEvidence.isEmpty()) {
          Set<String> proposedEvidence = adoptionStrings(adoptionArray(proposal, "evidenceIds"));
          for (String evidence : requestedEvidence)
            if (!proofs.contains(evidence) || !proposedEvidence.contains(evidence)) throw new RejectedAdoption("EVIDENCE_NOT_BOUND");
        }
        if ("ENDPOINT_DEFINITION".equals(facet)) {
          if (!Set.of("FROM", "TO").contains(slot)) throw new RejectedAdoption("ENDPOINT_SLOT_INVALID");
          requireAdoptionEndpoint(target, inputRecord, protectedRecord, slot);
          if ("APPLY".equals(requested)) {
            if (evidenceRefs.isEmpty() || !"SAME_DEFINITION".equals(adoptionText(proposal, "decision"))
                || !"THIS_TARGET_ONLY".equals(adoptionText(proposal, "scope"))) throw new RejectedAdoption("ENDPOINT_NOT_AUTHORIZED");
            String definition = adoptionText(decision, "targetDefinitionRef");
            if (!definition.equals(adoptionText(proposal, "legacyDefinitionRef")) || !definition.startsWith("priorView/"))
              throw new RejectedAdoption("DEFINITION_BINDING_MISMATCH");
            String oldId = definition.substring("priorView/".length());
            if (oldId.isBlank()) throw new RejectedAdoption("DEFINITION_BINDING_MISMATCH");
            ObjectNode oldObject = adoptionOldObject(oldView, oldId);
            if (!canonicalHash(oldObject).equals(adoptionText(decision, "expectedTargetDefinitionSha256")))
              throw new RejectedAdoption("DEFINITION_PREIMAGE_MISMATCH");
            String slotKey = targetRef + "\0" + slot;
            if (usedSlots.contains(slotKey)) throw new RejectedAdoption("DUPLICATE_ENDPOINT_DECISION");
            String relationId = currentViewId(origin, "relations", targetRef);
            String existingScope = appliedScopes.get(scopeRef);
            if (existingScope != null && !existingScope.equals(relationId))
              throw new RejectedAdoption("SCOPE_BINDING_CONFLICT");
            applyAdoptionEndpoint(derived, origin, protectedRecord, slot, oldId);
            usedSlots.add(slotKey);
            appliedScopes.put(scopeRef, relationId);
          }
        } else if ("CONTENT_PARENT".equals(facet)) {
          if (!Set.of("FROM", "TO").contains(slot)) throw new RejectedAdoption("PARENT_SLOT_INVALID");
          requireAdoptionEndpoint(target, inputRecord, protectedRecord, slot);
          if (!"CONTENT_OF_PARENT".equals(adoptionText(proposal, "decision")))
            throw new RejectedAdoption("PARENT_PROPOSAL_MISMATCH");
          if ("APPLY".equals(requested)) throw new RejectedAdoption("PARENT_SCOPE_UNPROVEN");
        } else if ("RELATION_IDENTITY".equals(facet)) {
          if (!"RELATION".equals(slot)) throw new RejectedAdoption("RELATION_SLOT_INVALID");
          if ("APPLY".equals(requested)) throw new RejectedAdoption("RELATION_IDENTITY_UNPROVEN");
        } else throw new RejectedAdoption("FACET_INVALID");
        status = requested;
        reason = "APPLY".equals(requested) ? "APPLIED" : "PRESERVED";
      } catch (RejectedAdoption rejected) {
        reason = rejected.code;
      }
      ObjectNode receipt = dispositions.addObject();
      receipt.put("kind", "ADOPTION_DECISION");
      receipt.put("status", status);
      receipt.put("authority", "VIEW_ADOPTION");
      receipt.put("target", targetRef);
      receipt.put("decisionId", decisionId);
      receipt.put("reasonCode", reason);
    }
    synchronizeAdoptedOverview(derived, appliedScopes);
    return new VerifiedCurrentBusinessView(handoff.checkpoint(), derived, handoff, adoptionPlan, false, false);
  }

  /** Recipe v4: add source-scoped display facts without changing historical adoption decisions. */
  public static VerifiedCurrentBusinessView deriveSemanticCurrentBusinessView(
      VerifiedSemanticHandoff handoff, ObjectNode adoptionPlan) {
    VerifiedCurrentBusinessView baseline = deriveCurrentBusinessView(handoff, adoptionPlan);
    ObjectNode packet = readAdoptionReviewInput(object(adoptionPlan.path("reviewInput")),
        object(handoff.semanticState.path("sealingProvenance").path("archiveInventory")));
    OntologyRelationSemanticCompletion.complete(baseline.derivedView,
        object(handoff.semanticState.path("currentProjection")), packet);
    return new VerifiedCurrentBusinessView(handoff.checkpoint(), baseline.derivedView,
        handoff, adoptionPlan, true, false);
  }

  /** Recipe v5 consumes only authenticated saved scope, representations and original proposals. */
  public static VerifiedCurrentBusinessView deriveResolvedSemanticBusinessView(
      VerifiedSemanticHandoff handoff, ObjectNode adoptionPlan) {
    VerifiedCurrentBusinessView baseline = deriveCurrentBusinessView(handoff, adoptionPlan);
    ObjectNode packet = readAdoptionReviewInput(object(adoptionPlan.path("reviewInput")),
        object(handoff.semanticState.path("sealingProvenance").path("archiveInventory")));
    ObjectNode response = object(handoff.semanticState.path("sealingProvenance")
        .path("correspondenceReview").path("parsedResponse"));
    OntologyRelationSemanticCompletion.resolve(baseline.derivedView,
        object(handoff.semanticState.path("currentProjection")), packet, response);
    return new VerifiedCurrentBusinessView(handoff.checkpoint(), baseline.derivedView,
        handoff, adoptionPlan, true, true);
  }

  /** Recipe v6: existing scoped proposals, exact archived originals and protected display adoption. */
  public static VerifiedCurrentBusinessView deriveProtectedCorrespondenceBusinessView(
      VerifiedSemanticHandoff handoff, ObjectNode adoptionPlan) {
    VerifiedCurrentBusinessView baseline = deriveCurrentBusinessView(handoff, adoptionPlan);
    ObjectNode archive = object(handoff.semanticState.path("sealingProvenance").path("archiveInventory"));
    ObjectNode input = object(adoptionPlan.path("reviewInput"));
    ObjectNode packet = readAdoptionReviewInput(input, archive);
    ObjectNode response = object(handoff.semanticState.path("sealingProvenance")
        .path("correspondenceReview").path("parsedResponse"));
    Map<String, ObjectNode> readOnce = new HashMap<>();
    VerifiedCorrespondenceContext context = qualifyLegacyCorrespondences(packet, response, (suffix, limit) ->
        readOnce.computeIfAbsent(suffix, ignored -> {
          ObjectNode member = null;
          for (JsonNode entry : archive.path("entries")) if (entry.path("relativePath").asText().endsWith(suffix)) {
            if (member != null) throw invalid("ambiguous correspondence archive member");
            member = object(entry);
          }
          if (member == null) throw invalid("missing correspondence archive member");
          ObjectNode reference = input.deepCopy();
          reference.set("rootId", member.path("rootId")); reference.set("relativePath", member.path("relativePath"));
          reference.set("sha256", member.path("sha256"));
          return readBoundArchiveObject(reference, archive, limit);
        }));
    OntologyRelationSemanticCompletion.resolveProtected(baseline.derivedView,
        object(handoff.semanticState.path("currentProjection")), packet, response, context);
    VerifiedCurrentBusinessView result = new VerifiedCurrentBusinessView(handoff.checkpoint(), baseline.derivedView,
        handoff, adoptionPlan, true, true);
    result.protectedCorrespondence = true;
    return result;
  }

  /** v7 adds source-only qualification; previously accepted operations remain protected. */
  public static VerifiedCurrentBusinessView deriveIndependentSourceBusinessView(
      VerifiedSemanticHandoff handoff, ObjectNode adoptionPlan) {
    return deriveIndependentSourceBusinessView(handoff, adoptionPlan, false);
  }

  /** v8 preserves original candidates and independently authenticates existing reviewed facets. */
  public static VerifiedCurrentBusinessView deriveScopedSourceBusinessView(
      VerifiedSemanticHandoff handoff, ObjectNode adoptionPlan) {
    return deriveIndependentSourceBusinessView(handoff, adoptionPlan, true);
  }

  private static VerifiedCurrentBusinessView deriveIndependentSourceBusinessView(
      VerifiedSemanticHandoff handoff, ObjectNode adoptionPlan, boolean followup) {
    return deriveIndependentSourceBusinessView(handoff, adoptionPlan, followup, false);
  }

  public static VerifiedCurrentBusinessView deriveCompatibleReviewedSourceBusinessView(
      VerifiedSemanticHandoff handoff, ObjectNode adoptionPlan) {
    return deriveIndependentSourceBusinessView(handoff, adoptionPlan, true, true);
  }

  private static VerifiedCurrentBusinessView deriveIndependentSourceBusinessView(
      VerifiedSemanticHandoff handoff, ObjectNode adoptionPlan, boolean followup, boolean historicalWitnesses) {
    VerifiedCurrentBusinessView result = deriveProtectedCorrespondenceBusinessView(handoff, adoptionPlan);
    ObjectNode archive = object(handoff.semanticState.path("sealingProvenance").path("archiveInventory"));
    ObjectNode input = object(adoptionPlan.path("reviewInput"));
    ObjectNode packet = readAdoptionReviewInput(input, archive);
    JsonNode declarationRef = input.path("archiveInventory");
    byte[] declaredBytes = readAdoptionFile(Path.of(required(declarationRef, "file")), 4 * 1_048_576);
    if (!OntologyRefinementImport.sha256(declaredBytes).equals(required(declarationRef, "sha256")))
      throw invalid("independent archive declaration digest");
    ObjectNode declaration = object(CANONICAL.parseStrictJson(ImmutableBytes.copyOf(declaredBytes)));
    Map<String,ObjectNode> cache = new HashMap<>();
    BiFunction<String,Set<String>,ObjectNode> reader = (path, selected) -> {
      ObjectNode member = null;
      boolean logical = path.startsWith("/calls/") || path.startsWith("/packets/")
          || Set.of("/source-witnesses.json", "/final-output/business-ontology.json").contains(path);
      for (JsonNode value : archive.path("entries")) {
        boolean match = logical && value.path("relativePath").asText().endsWith(path);
        if (!logical) for (JsonNode root : declaration.path("roots"))
          if (root.path("rootId").equals(value.path("rootId")))
            match = Path.of(root.path("absolutePath").asText()).resolve(value.path("relativePath").asText())
                .equals(Path.of(path));
        if (match) {
          if (member != null) throw invalid("ambiguous independent archive member"); member = object(value);
        }
      }
      if (member == null) throw invalid("missing independent archive member");
      String key = member.path("relativePath").asText() + "\0" + new java.util.TreeSet<>(selected);
      ObjectNode existing = cache.get(key); if (existing != null) return existing;
      ObjectNode reference = input.deepCopy();
      for (String field : List.of("rootId", "relativePath", "sha256")) reference.set(field, member.get(field));
      ObjectNode loaded = readBoundArchiveObject(reference, archive, selected.isEmpty() ? 8 * 1_048_576 : 128 * 1_048_576,
          selected.isEmpty() ? null : selected);
      cache.put(key, loaded); return loaded;
    };
    VerifiedCorrespondenceContext context = qualifyIndependentSources(packet, result.derivedView,
        object(archive.path("sourceInventory")), reader, followup, historicalWitnesses);
    OntologyRelationSemanticCompletion.applyIndependentSourceQualification(result.derivedView, context);
    result.independentSourceQualification = true;
    result.scopedSourceRecovery = followup;
    result.historicalWitnessCompatibility = historicalWitnesses;
    if (followup) OntologyRelationSemanticCompletion.applyScopedSourceRecovery(result.derivedView, context, packet, historicalWitnesses);
    return result;
  }

  /** Only this owning importer can construct a source-qualified context. Never decoded from JSON. */
  static final class VerifiedCorrespondenceContext {
    final ArrayNode records;
    private VerifiedCorrespondenceContext(ArrayNode records) { this.records = records; }
  }

  /** Constructed only after facts have been prepared from the verified archive and compared on replay. */
  static final class VerifiedScopedReferenceContext {
    final ObjectNode evidence;
    private VerifiedScopedReferenceContext(ObjectNode evidence) { this.evidence = evidence.deepCopy(); }
  }

  /** The caller selects registered identities; the owning importer produces all evidence and decisions. */
  public static ObjectNode prepareScopedReferenceEvidence(VerifiedCurrentBusinessView base, ObjectNode selection) {
    return prepareScopedReferenceEvidence(base, selection, "scoped-reference-rule-v1");
  }

  public static ObjectNode prepareScopedReferenceEvidencePreservingGraphEdges(VerifiedCurrentBusinessView base, ObjectNode selection) {
    return prepareScopedReferenceEvidence(base, selection, "scoped-reference-rule-v2");
  }

  public static ObjectNode prepareQuantityAndRoleEvidence(VerifiedCurrentBusinessView base, ObjectNode selection) {
    return prepareScopedReferenceEvidence(base, selection, "scoped-reference-rule-v3");
  }

  public static ObjectNode prepareBusinessReadinessEvidence(VerifiedCurrentBusinessView base, ObjectNode selection) {
    return prepareScopedReferenceEvidence(base, selection, "scoped-reference-rule-v4");
  }

  private static ObjectNode prepareScopedReferenceEvidence(VerifiedCurrentBusinessView base, ObjectNode selection, String ruleVersion) {
    if (base == null || base.publishedCheckpoint == null || !base.historicalWitnessCompatibility
        || base.scopedReferenceEvidence != null
        || !fields(selection).equals(Set.of("schemaVersion", "scopes"))
        || !"ontology-scoped-reference-selection-v1".equals(selection.path("schemaVersion").asText())
        || currentArray(selection, "scopes").isEmpty()) throw invalid("scoped selection or verified baseline");
    ObjectNode archive = object(base.handoff.semanticState.path("sealingProvenance").path("archiveInventory"));
    ObjectNode input = object(base.adoptionPlan.path("reviewInput"));
    BiFunction<String,Set<String>,ObjectNode> reader = scopedArchiveReader(input, archive);
    Set<String> wanted = new LinkedHashSet<>();
    Map<String,JsonNode> relations = new HashMap<>();
    for (JsonNode row : base.derivedView.path("effectiveCatalog").path("relations")) relations.put(row.path("id").asText(), row);
    Map<String,JsonNode> objects = new HashMap<>();
    for (JsonNode row : base.derivedView.path("effectiveCatalog").path("objects")) objects.put(row.path("id").asText(), row);
    for (JsonNode s : selection.path("scopes")) {
      if (!fields(s).equals(Set.of("legacyTypeRef", "queryUseRef", "pairs"))) throw invalid("scope selection fields");
      wanted.add(required(s, "legacyTypeRef"));
      for (JsonNode pair : currentArray(object(s), "pairs")) {
        if (!fields(pair).equals(Set.of("oldRecordRef", "currentRecordRef"))) throw invalid("pair selection fields");
        JsonNode old = relations.get(required(pair, "oldRecordRef"));
        if (old == null || !relations.containsKey(required(pair, "currentRecordRef"))) throw invalid("selected relation missing");
        wanted.add(old.path("id").asText()); wanted.add(old.path("from").asText()); wanted.add(old.path("to").asText());
      }
    }
    if (Set.of("scoped-reference-rule-v3", "scoped-reference-rule-v4").contains(ruleVersion)) {
      for (JsonNode selected:selection.path("scopes")) {
        String type=selected.path("legacyTypeRef").asText();
        for (JsonNode row:base.derivedView.path("effectiveCatalog").path("records"))
          if (Set.of("measures","metrics").contains(row.path("kind").asText()))
            for (JsonNode owner:row.path("owners")) if (belongsTo(owner.asText(),type,objects,base.derivedView)) wanted.add(row.path("id").asText());
        for (JsonNode row:base.derivedView.path("effectiveCatalog").path("relations"))
          if (belongsTo(row.path("from").asText(),type,objects,base.derivedView)
              && (Set.of("field-reference","condition").contains(row.path("relationFacet").asText())
                  || "scoped-reference-rule-v4".equals(ruleVersion)&&"observation".equals(row.path("relationFacet").asText()))) wanted.add(row.path("id").asText());
      }
    }
    ObjectNode legacy = reader.apply("/final-output/business-ontology.json", wanted);
    ObjectNode witnesses = reader.apply("/source-witnesses.json", Set.of());
    FrozenRangeVerifier verifier = new FrozenRangeVerifier(witnesses, object(archive.path("sourceInventory")), true);
    ObjectNode packet = readAdoptionReviewInput(input, archive);
    Map<String,ObjectNode> submitted = new HashMap<>();
    java.util.function.Function<String,ObjectNode> sourceInput = recordRef -> {
      JsonNode provenance = legacy.path("provenanceByRef").path(recordRef);
      String task = required(provenance, "buildTask");
      if (!task.matches("[A-Za-z0-9._-]+")) throw invalid("typed fact request identity");
      return submitted.computeIfAbsent(task, ignored -> decodeReadableBusinessInput(object(reader.apply("/calls/"+task+"/actual-request.json", Set.of()).path("input"))));
    };
    ObjectNode evidence = selection.objectNode().put("schemaVersion", "scoped-reference-rule-v4".equals(ruleVersion)?"ontology-scoped-reference-evidence-v3":Set.of("scoped-reference-rule-v3", "scoped-reference-rule-v4").contains(ruleVersion)?"ontology-scoped-reference-evidence-v2":"ontology-scoped-reference-evidence-v1");
    evidence.put("ruleVersion", ruleVersion);
    ObjectNode resources = evidence.putObject("resourceDigests");
    for (Class<?> owner : Set.of("scoped-reference-rule-v3", "scoped-reference-rule-v4").contains(ruleVersion)?List.of(OntologyBusinessViewImport.class, OntologyRelationSemanticCompletion.class, OntologyCatalogRenderer.class):List.of(OntologyBusinessViewImport.class, OntologyRelationSemanticCompletion.class)) {
      try (var stream = owner.getResourceAsStream(owner.getSimpleName()+".class")) {
        if (stream == null) throw invalid("missing scoped rule resource");
        resources.put(owner.getSimpleName(), OntologyRefinementImport.sha256(stream.readAllBytes()));
      } catch (IOException failure) { throw invalid("scoped rule resource"); }
    }
    try (var stream = OntologyCatalogRenderer.class.getResourceAsStream("business-view-v6.html")) {
      if (stream == null) throw invalid("missing scoped template resource");
      resources.put("template", OntologyRefinementImport.sha256(stream.readAllBytes()));
    } catch (IOException failure) { throw invalid("scoped template resource"); }
    evidence.set("selection", selection.deepCopy());
    evidence.set("baseViewCheckpoint", OntologyPublicationSupport.metadataNode(base.publishedCheckpoint));
    ArrayNode scopes = evidence.putArray("scopes");
    for (JsonNode selected : selection.path("scopes")) {
      String oldType = required(selected, "legacyTypeRef"), queryUse = required(selected, "queryUseRef");
      if (!objects.containsKey(oldType) || !objects.containsKey(queryUse)) throw invalid("scope definition missing");
      JsonNode originalType = selectedRecord(legacy.path("objects"), oldType);
      ObjectNode typed = sourceInput.apply(oldType);
      String definitionRef = required(originalType, "existingRef");
      ObjectNode scope = scopes.addObject().put("legacyTypeRef", oldType).put("queryUseRef", queryUse);
      scope.put("scopeKey", "scoped-use:"+canonicalHash(selected));
      scope.put("expectedLegacyTypeSha256", canonicalHash(objects.get(oldType)))
          .put("expectedQueryUseSha256", canonicalHash(objects.get(queryUse)));
      ArrayNode oldValues = scope.putArray("oldTypeValues"), queryValues = scope.putArray("queryTypeValues"), origins = scope.putArray("typedFactOrigins");
      Set<String> oldVectors = new HashSet<>(), queryVectors = new HashSet<>();
      Set<String> scopeCurrentKeys = new HashSet<>();
      for (JsonNode p : selected.path("pairs")) scopeCurrentKeys.add(required(p,"currentRecordRef"));
      for (JsonNode rr : typed.path("readingRecords")) {
        JsonNode record = rr.path("record"), values = record.path("discriminator").path("typeValues");
        if (!containsText(rr.path("definitionRefs"), definitionRef) || !values.isArray() || values.isEmpty()) continue;
        boolean querySource = false;
        for (JsonNode key : rr.path("sourceRefs")) for (JsonNode source : typed.path("sources")) {
          if (!key.equals(source.path("sourceKey"))) continue;
          for (JsonNode target : packet.path("currentTargets")) {
            String currentKey = target.path("currentRecord").path("key").asText();
            boolean selectedTarget = false;
            for (JsonNode member : base.derivedView.path("memberEvidence"))
              if (scopeCurrentKeys.contains(member.path("id").asText()) && currentKey.equals(member.path("originalRecord").path("key").asText())) selectedTarget = true;
            if (selectedTarget) for (ObjectNode unit : OntologyRelationSemanticCompletion.qualifiedUnits(target, packet))
              if (source.path("text").equals(unit.path("text"))) querySource = true;
          }
        }
        Set<String> vectors = querySource ? queryVectors : oldVectors;
        if (!querySource && !"SOURCE_IMPLEMENTATION".equals(record.path("nature").asText())) continue;
        if (vectors.add(canonicalHash(values))) {
          ArrayNode destination = querySource ? queryValues : oldValues;
          if (vectors.size() == 1) destination.addAll((ArrayNode)values.deepCopy()); else destination.removeAll();
          ObjectNode origin = origins.addObject().put("requestTaskRef", legacy.path("provenanceByRef").path(oldType).path("buildTask").asText())
              .put("logicalReadingRef", rr.path("key").asText()).put("authority", "ARCHIVED_SUBMITTED_TYPED_FACT")
              .put("packingVersion", "business-view-readable-packing-v1");
          origin.put("typedValuesSha256", canonicalHash(values));
        }
      }
      ArrayNode pairs = scope.putArray("pairs");
      for (JsonNode chosen : selected.path("pairs")) {
        String oldRef = required(chosen, "oldRecordRef"), currentRef = required(chosen, "currentRecordRef");
        JsonNode old = relations.get(oldRef), fresh = relations.get(currentRef);
        ObjectNode pair = pairs.addObject().put("oldRecordRef", oldRef).put("currentRecordRef", currentRef)
            .put("expectedOldRecordSha256", canonicalHash(old)).put("expectedCurrentRecordSha256", canonicalHash(fresh));
        JsonNode card = selectedCard(legacy.path("explanationLayer").path("cards"), oldRef);
        pair.set("reviewedCard", card.deepCopy());
        JsonNode qualification = null;
        for (JsonNode row : base.derivedView.path("semanticCorrespondenceResolution").path("recordCorrespondences"))
          if (oldRef.equals(row.path("oldRecordRef").asText()) && currentRef.equals(row.path("currentRecordRef").asText()) && row.has("sourceQualification")) qualification = row.path("sourceQualification");
        if (qualification == null || !canonicalHash(card).equals(qualification.path("reviewed").path("reviewedCardSha256").asText())) throw invalid("reviewed card preimage or source qualification");
        pair.set("sourceQualification", qualification.deepCopy());
        Set<String> proofIds = new LinkedHashSet<>();
        for (String facet : List.of("connection", "constraints", "actions")) {
          JsonNode assessed = card.path("assessment").path("blocks").path(facet);
          if (!"VERIFIED".equals(assessed.path("status").asText()) || assessed.path("witnessRefs").isEmpty()) continue;
          for (JsonNode ref : assessed.path("witnessRefs")) {
            JsonNode witness = null;
            for (JsonNode w : witnesses.path("witnesses")) if (ref.equals(w.path("key"))) {
              if (witness != null) throw invalid("ambiguous operation witness"); witness = w;
            }
            if (witness == null) throw invalid("missing operation witness");
            proofIds.add(verifier.verifyWitness(witness));
          }
        }
        ArrayNode proofs = pair.putArray("operationProofRefs"); proofIds.forEach(proofs::add);
        ObjectNode typedContent = sourceInput.apply(old.path("from").asText());
        pair.set("holderTables", definitionTables(typedContent, selectedRecord(legacy.path("objects"),old.path("from").asText()).path("existingRef").asText()));
        pair.set("targetTables", definitionTables(typedContent, selectedRecord(legacy.path("objects"),old.path("to").asText()).path("existingRef").asText()));
        ArrayNode bindings = pair.putArray("queryBindings");
        for (JsonNode target : packet.path("currentTargets")) {
          boolean match = false;
          for (JsonNode member : base.derivedView.path("memberEvidence"))
            if (currentRef.equals(member.path("id").asText()) && target.path("currentRecord").path("key").equals(member.path("originalRecord").path("key"))) match = true;
          if (match) for (ObjectNode unit : OntologyRelationSemanticCompletion.qualifiedUnits(target, packet))
            if (unit.path("text").asText().stripLeading().startsWith("<select")) bindings.addAll(OntologyRelationSemanticCompletion.queryReferenceFacts(unit));
        }
      }
    }
    if (Set.of("scoped-reference-rule-v3", "scoped-reference-rule-v4").contains(ruleVersion))
      prepareQuantityRoleFacts(base.derivedView,evidence,legacy,witnesses,reader,verifier);
    if("scoped-reference-rule-v4".equals(ruleVersion))prepareBusinessReadinessFacts(base.derivedView,evidence,legacy,witnesses,verifier);
    return evidence;
  }

  public static VerifiedCurrentBusinessView deriveScopedReferenceBusinessView(VerifiedCurrentBusinessView base, ObjectNode evidence) {
    String rule = required(evidence, "ruleVersion");
    if (!Set.of("scoped-reference-rule-v1", "scoped-reference-rule-v2", "scoped-reference-rule-v3", "scoped-reference-rule-v4").contains(rule)) throw invalid("scoped rule version");
    ObjectNode replay = prepareScopedReferenceEvidence(base, object(evidence.path("selection")), rule);
    if (!sameCurrentCanonical(evidence, replay)) throw invalid("scoped evidence or baseline drift");
    ObjectNode view = base.derivedView.deepCopy();
    OntologyRelationSemanticCompletion.resolveScopedReferenceOperations(view, qualifyScopedReferenceFacts(view, replay));
    VerifiedCurrentBusinessView result = new VerifiedCurrentBusinessView(base.handoffCheckpoint, view, base.handoff, replay, true, true);
    result.protectedCorrespondence = true; result.independentSourceQualification = true;
    result.scopedSourceRecovery = true; result.historicalWitnessCompatibility = true; result.scopedReferenceEvidence = replay;
    return result;
  }

  /** Facts are reconstructed from signed artifacts; callers never supply a replacement explanation. */
  private static void prepareQuantityRoleFacts(ObjectNode view,ObjectNode evidence,ObjectNode legacy,ObjectNode witnesses,
      BiFunction<String,Set<String>,ObjectNode> reader,FrozenRangeVerifier verifier) {
    Map<String,JsonNode> records=new HashMap<>();
    for(JsonNode row:view.path("effectiveCatalog").path("records"))records.put(row.path("id").asText(),row);
    ArrayNode quantities=evidence.putArray("quantityCandidates"),roles=evidence.putArray("roleCandidates");
    Map<String,ObjectNode> responses=new HashMap<>();
    for(JsonNode facet:legacy.path("facetAuditLayer").path("records")) {
      String ref=facet.path("recordRef").asText();JsonNode record=records.get(ref),card=facet.path("card");
      if(record==null || !"VERIFIED".equals(facet.path("status").asText()))continue;
      boolean common=false;
      for(JsonNode sibling:legacy.path("facetAuditLayer").path("records"))
        if(!ref.equals(sibling.path("recordRef").asText()) && !card.path("formulaExplanation").asText().isBlank()
            && card.path("unit").equals(sibling.path("card").path("unit"))
            && card.path("formulaExplanation").equals(sibling.path("card").path("formulaExplanation"))
            && card.path("decisionBasis").equals(sibling.path("card").path("decisionBasis")))common=true;
      if(!common)continue;
      ObjectNode fact=quantities.addObject().put("recordRef",ref).put("expectedRecordSha256",canonicalHash(record));
      fact.set("reviewedFacet",facet.deepCopy());ObjectNode output=fact.putObject("sourceOutput").put("qualified",false);
      try {
        JsonNode provenance=legacy.path("provenanceByRef").path(ref);String task=required(provenance,"buildTask");
        if(!task.matches("[A-Za-z0-9._-]+"))throw invalid("quantity response identity");
        ObjectNode response=responses.computeIfAbsent(task,key->{
          ObjectNode parsed=reader.apply("/calls/"+key+"/response.json",Set.of()),capture=reader.apply("/calls/"+key+"/raw.json",Set.of());
          byte[] bytes=java.util.Base64.getDecoder().decode(capture.path("capturedUtf8Base64").asText());
          if(!"COMPLETE".equals(capture.path("status").asText()) || !OntologyRefinementImport.sha256(bytes).equals(capture.path("capturedSha256").asText())
              || !parsed.equals(CANONICAL.parseStrictJson(ImmutableBytes.copyOf(bytes))))throw invalid("quantity captured answer mismatch");
          return parsed;
        });
        String pointer=required(provenance,"recordPointer");
        if(!pointer.matches("/(measures|metrics)/[0-9]+"))throw invalid("quantity pointer shape");
        JsonNode original=response.at(pointer);
        if(!original.isObject() || !original.path("key").equals(provenance.path("originalKey")))throw invalid("quantity record identity");
        fact.set("originalRecord",original.deepCopy());
        fact.putObject("sourceProvenance").put("taskRef",task).put("recordPointer",pointer).put("originalKey",original.path("key").asText());
        JsonNode fieldPath=null;
        for(JsonNode path:card.path("fieldPaths"))if(Set.of(ref+".value",ref+".formula").contains(path.path("target").asText())) {
          if(fieldPath!=null)throw invalid("quantity ambiguous target");fieldPath=path;
        }
        if(fieldPath==null)throw invalid("quantity exact output missing");
        String expression=required(fieldPath,"source");output.put("expression",expression);ArrayNode proofs=output.putArray("proofRefs");boolean matched=false;
        for(JsonNode key:fieldPath.path("witnessRefs")) {
          JsonNode witness=quantityRoleWitness(witnesses,key.asText());proofs.add(verifier.verifyWitness(witness));
          String text=lineRange(verifier.texts.get(witness.path("sourceRelativePath").asText()),witness.path("startLine").asInt(),witness.path("endLine").asInt());
          if(OntologyRelationSemanticCompletion.hasUniqueSourceOutput(text,expression))matched=true;
        }
        output.put("qualified",matched && !proofs.isEmpty());
      } catch(RuntimeException failure) { output.put("reasonCode","QUANTITY_ORIGINAL_OR_OUTPUT_NOT_QUALIFIED"); }
    }
    Map<String,JsonNode> relations=new LinkedHashMap<>();for(JsonNode row:view.path("effectiveCatalog").path("relations"))relations.put(row.path("id").asText(),row);
    for(JsonNode scope:evidence.path("scopes"))for(JsonNode original:legacy.path("links")) {
      String ref=original.path("key").asText();JsonNode record=relations.get(ref);
      if(record==null || !Set.of("field-reference","condition").contains(record.path("relationFacet").asText()))continue;
      Map<String,JsonNode> objects=new HashMap<>();for(JsonNode row:view.path("effectiveCatalog").path("objects"))objects.put(row.path("id").asText(),row);
      if(!belongsTo(record.path("from").asText(),scope.path("legacyTypeRef").asText(),objects,view))continue;
      JsonNode card=selectedCard(legacy.path("explanationLayer").path("cards"),ref);
      ObjectNode fact=roles.addObject().put("recordRef",ref).put("expectedRecordSha256",canonicalHash(record))
          .put("scopeKey",scope.path("scopeKey").asText()).put("modelReviewState",original.path("review").path("status").asText());
      fact.set("reviewedCard",card.deepCopy());ArrayNode proofs=fact.putArray("proofRefs"),operation=fact.putArray("operationWitnessRefs");
      try {
        for(String kind:List.of("connection","constraints","actions")) {
          JsonNode block=card.path("assessment").path("blocks").path(kind);
          if(!"VERIFIED".equals(block.path("status").asText()) || block.path("witnessRefs").isEmpty())throw invalid("role facet not verified");
          for(JsonNode key:block.path("witnessRefs")) {
            String proof=verifier.verifyWitness(quantityRoleWitness(witnesses,key.asText()));proofs.add(proof);
            if("connection".equals(kind))operation.add(key);
          }
        }
      } catch(RuntimeException failure) { proofs.removeAll();operation.removeAll();fact.put("reasonCode","ROLE_FACET_SOURCE_NOT_QUALIFIED"); }
    }
  }

  /** Only selected sealed facets and exact applied mappings enter the assessment context. */
  private static void prepareBusinessReadinessFacts(ObjectNode view,ObjectNode evidence,ObjectNode legacy,ObjectNode witnesses,FrozenRangeVerifier verifier) {
    Map<String,JsonNode> objects=new HashMap<>(),relations=new LinkedHashMap<>();
    for(JsonNode row:view.at("/effectiveCatalog/objects"))objects.put(row.path("id").asText(),row);
    for(JsonNode row:view.at("/effectiveCatalog/relations"))relations.put(row.path("id").asText(),row);
    ArrayNode mappings=evidence.putArray("typeMappingCandidates"),effects=evidence.putArray("effectCandidates");
    for(JsonNode mapping:view.at("/semanticCorrespondenceResolution/representations")) {
      String left=mapping.path("memberRef").asText(),right=mapping.path("representativeRef").asText();
      if(!mapping.path("applied").asBoolean() || !objects.containsKey(left)||!objects.containsKey(right))continue;
      ObjectNode fact=mappings.addObject().put("leftRef",left).put("rightRef",right)
          .put("expectedLeftSha256",canonicalHash(objects.get(left))).put("expectedRightSha256",canonicalHash(objects.get(right)))
          .put("acceptedMappingSha256",canonicalHash(mapping));fact.set("acceptedMapping",mapping.deepCopy());
    }
    for(JsonNode original:legacy.path("links")) {
      String ref=original.path("key").asText();JsonNode record=relations.get(ref);if(record==null)continue;
      boolean selected=false;for(JsonNode scope:evidence.path("scopes"))
        if(belongsTo(record.path("from").asText(),scope.path("legacyTypeRef").asText(),objects,view))selected=true;
      if(!selected || !Set.of("field-reference","condition","observation").contains(record.path("relationFacet").asText()))continue;
      ObjectNode fact=effects.addObject().put("recordRef",ref).put("expectedRecordSha256",canonicalHash(record))
          .put("modelReviewState",original.at("/review/status").asText());
      ObjectNode proofs=fact.putObject("facetProofs");ArrayNode filters=fact.putArray("sourceQueryConditions"),statements=fact.putArray("sourceStatements");
      fact.put("querySourceCoverage","NOT_VERIFIED");Set<String> querySources=new LinkedHashSet<>();
      try {
        JsonNode card=selectedCard(legacy.at("/explanationLayer/cards"),ref);fact.set("reviewedCard",card.deepCopy());
        for(String facet:List.of("connection","constraints","actions","outcomes")) {
          ArrayNode ids=proofs.putArray(facet);JsonNode block=card.at("/assessment/blocks/"+facet);
          if(!"VERIFIED".equals(block.path("status").asText()))continue;
          for(JsonNode key:block.path("witnessRefs")) {
            JsonNode witness=quantityRoleWitness(witnesses,key.asText());String proof=verifier.verifyWitness(witness);ids.add(proof);
            String text=lineRange(verifier.texts.get(witness.path("sourceRelativePath").asText()),witness.path("startLine").asInt(),witness.path("endLine").asInt());
            if(!text.stripLeading().startsWith("<select") || !querySources.add(proof))continue;
            ObjectNode unit=evidence.objectNode().put("proofId",proof).put("textSha256",witness.path("textSHA").asText()).put("text",text);
            try {
              filters.addAll(OntologyRelationSemanticCompletion.explicitXmlGuards(unit));
              statements.addObject().put("sourceRef",proof).put("bodySha256",witness.path("textSHA").asText()).put("text",text);
              fact.put("querySourceCoverage","EXPLICIT_SOURCE_NODES_ONLY");
            } catch(IllegalArgumentException unsupported) {fact.put("querySourceCoverage","PARTIALLY_UNSUPPORTED_XML");}
          }
        }
      } catch(RuntimeException failure) {proofs.removeAll();filters.removeAll();statements.removeAll();fact.put("reasonCode","EFFECT_FACET_SOURCE_NOT_QUALIFIED");}
    }
  }

  private static JsonNode quantityRoleWitness(JsonNode witnesses,String key) {
    JsonNode result=null;for(JsonNode w:witnesses.path("witnesses"))if(key.equals(w.path("key").asText())) {
      if(result!=null)throw invalid("ambiguous quantity or role witness");result=w;
    }
    if(result==null)throw invalid("missing quantity or role witness");return result;
  }

  private static JsonNode selectedRecord(JsonNode records, String id) {
    JsonNode result = null;
    for (JsonNode row : records) if (id.equals(row.path("key").asText())) {
      if (result != null) throw invalid("ambiguous archived record"); result = row;
    }
    if (result == null) throw invalid("missing archived definition");
    return result;
  }

  private static JsonNode selectedCard(JsonNode cards, String id) {
    JsonNode result = null;
    for (JsonNode row : cards) if (id.equals(row.path("relationRef").asText())) {
      if (result != null) throw invalid("ambiguous archived card"); result = row;
    }
    if (result == null) throw invalid("missing reviewed card"); return result;
  }

  private static ArrayNode definitionTables(ObjectNode typed, String definitionRef) {
    ArrayNode result = typed.arrayNode(); Set<String> seen = new LinkedHashSet<>();
    for (JsonNode definition : typed.path("existingDefinitions")) if (definitionRef.equals(definition.path("key").asText()))
      for (JsonNode member : definition.path("members")) {
        String table = member.path("instanceLocator").path("scope").asText();
        if (table.matches("[A-Za-z_][A-Za-z0-9_]*") && seen.add(table)) result.add(table);
      }
    return result;
  }

  private static BiFunction<String,Set<String>,ObjectNode> scopedArchiveReader(ObjectNode input, ObjectNode signedArchive) {
    ObjectNode ref = object(input.path("archiveInventory"));
    byte[] declarationBytes = readAdoptionFile(Path.of(required(ref,"file")),4*1_048_576);
    if (!OntologyRefinementImport.sha256(declarationBytes).equals(required(ref,"sha256"))) throw invalid("scoped archive digest");
    ObjectNode declaration = object(CANONICAL.parseStrictJson(ImmutableBytes.copyOf(declarationBytes)));
    Map<String,ObjectNode> cache = new HashMap<>();
    return (suffix, selected) -> {
      String cacheKey = suffix+"\0"+new java.util.TreeSet<>(selected);
      if (cache.containsKey(cacheKey)) return cache.get(cacheKey);
      JsonNode found = null;
      for (JsonNode entry : signedArchive.path("entries")) if (entry.path("relativePath").asText().endsWith(suffix)) {
        if (found != null) throw invalid("ambiguous scoped archive path"); found = entry;
      }
      if (found == null) throw invalid("missing scoped archive material");
      ObjectNode request = input.deepCopy();
      for (String field : List.of("rootId","relativePath","sha256")) request.set(field,found.path(field).deepCopy());
      ObjectNode result = readBoundArchiveObject(request,signedArchive,selected.isEmpty()?8*1_048_576:128*1_048_576,selected.isEmpty()?null:selected);
      cache.put(cacheKey,result); return result;
    };
  }

  /** Inverts only the retained historical JSON packing protocol; no source-language analysis. */
  private static ObjectNode decodeReadableBusinessInput(ObjectNode wire) {
    if (!"business-view-readable-packing-v1".equals(wire.path("packingVersion").asText())) throw invalid("typed fact packing");
    ObjectNode result = object(decodeReadableValue(wire.path("content"), wire, 0));
    if (wire.path("sourceFieldPresent").asBoolean()) result.set("sources",wire.path("sources").deepCopy());
    return result;
  }

  private static JsonNode decodeReadableValue(JsonNode value, ObjectNode wire, int depth) {
    if (depth > 96) throw invalid("readable nesting");
    if (value.isArray()) { ArrayNode a=wire.arrayNode(); for (JsonNode v:value) a.add(decodeReadableValue(v,wire,depth+1)); return a; }
    if (!value.isObject()) return value.deepCopy();
    if (value.size()==1 && value.has("$v")) return decodeReadableValue(wire.path("sharedValues").path(value.path("$v").asInt(-1)),wire,depth+1);
    if (value.size()==1 && value.has("$text")) return wire.path("textDictionary").path(value.path("$text").asInt(-1)).deepCopy();
    if (value.size()==1 && value.has("$r")) {
      JsonNode row=value.path("$r"), columns=wire.path("objectColumns").path(row.path(0).asInt(-1)), values=row.path(1);
      if (!columns.isArray() || !values.isArray() || columns.size()!=values.size()) throw invalid("readable row");
      ObjectNode result=wire.objectNode(); for(int i=0;i<columns.size();i++) result.set(columns.get(i).asText(),decodeReadableValue(values.get(i),wire,depth+1)); return result;
    }
    if (value.size()==1 && value.has("$table")) {
      JsonNode table=value.path("$table"); ArrayNode result=wire.arrayNode();
      for(JsonNode row:table.path("rows")) {
        JsonNode layout=table.path("layouts").path(row.path(0).asInt(-1)), values=row.path(1);
        if(!layout.isArray() || layout.size()!=values.size()) throw invalid("readable table row");
        ObjectNode decoded=wire.objectNode();
        for(int i=0;i<layout.size();i++) {
          int col=layout.get(i).asInt(-1); JsonNode cell=values.get(i), dictionary=table.path("dictionaries").path(String.valueOf(col)), prefixes=table.path("prefixes").path(String.valueOf(col));
          if(dictionary.isArray()) cell=dictionary.path(cell.asInt(-1));
          if(prefixes.isArray()) cell=wire.textNode(prefixes.path(cell.path(0).asInt(-1)).asText()+cell.path(1).asText());
          decoded.set(table.path("columns").path(col).asText(),cell);
        }
        result.add(decodeReadableValue(decoded,wire,depth+1));
      }
      return result;
    }
    ObjectNode result=wire.objectNode(); JsonNode source=value.size()==1 && value.has("$literal")?value.path("$literal"):value;
    source.fields().forEachRemaining(e->result.set(e.getKey(),decodeReadableValue(e.getValue(),wire,depth+1))); return result;
  }

  private static VerifiedScopedReferenceContext qualifyScopedReferenceFacts(ObjectNode view, ObjectNode evidence) {
    if (!Set.of("ontology-scoped-reference-evidence-v1", "ontology-scoped-reference-evidence-v2", "ontology-scoped-reference-evidence-v3").contains(evidence.path("schemaVersion").asText())
        || !evidence.path("scopes").isArray()) throw invalid("scoped reference evidence shape");
    // Authority is established by prepareScopedReferenceEvidence and exact replay, never by caller flags.
    ObjectNode checked = evidence.deepCopy();
    Map<String,JsonNode> objects = new HashMap<>(), relations = new HashMap<>();
    for (JsonNode o : view.path("effectiveCatalog").path("objects")) objects.put(o.path("id").asText(), o);
    for (JsonNode r : view.path("effectiveCatalog").path("relations")) relations.put(r.path("id").asText(), r);
    Set<String> scopes = new HashSet<>(), selectedPairs = new HashSet<>();
    for (JsonNode value : checked.path("scopes")) {
      ObjectNode scope = object(value);
      if (!scopes.add(required(scope, "scopeKey"))) throw invalid("duplicate scoped range");
      String oldType = required(scope, "legacyTypeRef"), queryUse = required(scope, "queryUseRef");
      boolean scopeReady = objects.containsKey(oldType) && objects.containsKey(queryUse)
          && canonicalHash(objects.get(oldType)).equals(scope.path("expectedLegacyTypeSha256").asText())
          && canonicalHash(objects.get(queryUse)).equals(scope.path("expectedQueryUseSha256").asText())
          && !scope.path("typedFactOrigins").isEmpty()
          && OntologyRelationSemanticCompletion.compatibleTypeContext(scope.path("oldTypeValues"), scope.path("queryTypeValues"));
      scope.put("scopeQualified", scopeReady);
      for (JsonNode p : currentArray(scope, "pairs")) {
        ObjectNode pair = object(p); String oldRef = required(pair, "oldRecordRef"), currentRef = required(pair, "currentRecordRef");
        if (!selectedPairs.add(oldRef + "\0" + currentRef)) throw invalid("duplicate scoped pair");
        JsonNode old = relations.get(oldRef), fresh = relations.get(currentRef), card = pair.path("reviewedCard");
        String reason = scopeReady ? "SCOPED_RECORD_OR_SOURCE_NOT_QUALIFIED" : "TYPE_CONTEXT_NOT_QUALIFIED";
        boolean ready = scopeReady && old != null && fresh != null
            && canonicalHash(old).equals(pair.path("expectedOldRecordSha256").asText())
            && canonicalHash(fresh).equals(pair.path("expectedCurrentRecordSha256").asText())
            && "QUERY".equals(fresh.path("operation").asText())
            && old.path("from").equals(card.path("fromRef")) && old.path("to").equals(card.path("toRef"))
            && old.path("to").equals(fresh.path("to"))
            && belongsTo(old.path("from").asText(), oldType, objects, view)
            && belongsTo(fresh.path("from").asText(), queryUse, objects, view)
            && "VERIFIED".equals(pair.at("/sourceQualification/current/state").asText())
            && "VERIFIED".equals(pair.at("/sourceQualification/reviewed/state").asText());
        for (String facet : List.of("connection", "constraints", "actions"))
          ready &= "VERIFIED".equals(card.path("assessment").path("blocks").path(facet).path("status").asText());
        ObjectNode matching = null;
        if (ready && fresh.path("connections").size() == 1) {
          JsonNode connection = fresh.path("connections").get(0);
          String field = connection.path("holderField").asText(), targetField = connection.path("targetIdentityField").asText();
          ready &= connection.path("holderRef").equals(fresh.path("from")) && connection.path("targetRef").equals(fresh.path("to"));
          boolean oldField = false;
          for (JsonNode c : card.path("connections"))
            if (field.equals(technicalLeaf(c.path("source").asText())) && targetField.equals(technicalLeaf(c.path("target").asText()))) oldField = true;
          for (JsonNode binding : pair.path("queryBindings"))
            if (oldField && field.equals(binding.path("holderField").asText())
                && targetField.equals(binding.path("targetField").asText())
                && containsText(pair.path("holderTables"), binding.path("holderTable").asText())
                && containsText(pair.path("targetTables"), binding.path("targetTable").asText())) {
              if (matching != null && !matching.equals(binding)) { matching = null; break; }
              matching = object(binding);
            }
        }
        ready &= matching != null;
        for (JsonNode comparison : view.path("semanticCorrespondenceResolution").path("relationComparisons"))
          if (currentRef.equals(comparison.path("recordRef").asText())) {
            if (Set.of("REJECT", "DIFFERENT").contains(comparison.path("decision").asText())) ready = false;
            for (JsonNode candidate : comparison.path("candidateComparisons"))
              if (oldRef.equals(candidate.path("recordRef").asText())
                  && Set.of("REJECT", "DIFFERENT").contains(candidate.path("decision").asText())) ready = false;
          }
        pair.put("qualified", ready).put("reasonCode", ready ? "REVIEWED_FIELD_AND_TYPED_SCOPE_COMPATIBLE" : reason);
        if (ready) pair.set("referenceMechanism", matching.deepCopy());
      }
    }
    return new VerifiedScopedReferenceContext(checked);
  }

  private static boolean containsText(JsonNode values, String value) {
    for (JsonNode member : values) if (member.isTextual() && value.equals(member.asText())) return true;
    return false;
  }

  static String technicalLeaf(String value) {
    int dot = value.lastIndexOf('.');
    String leaf = dot < 0 ? "" : value.substring(dot + 1);
    return leaf.matches("[A-Za-z_][A-Za-z0-9_]*") ? leaf : "";
  }

  private static boolean belongsTo(String child, String parent, Map<String,JsonNode> objects, ObjectNode view) {
    Map<String,String> aliases = new HashMap<>();
    for (JsonNode a : view.path("semanticCorrespondenceResolution").path("representations"))
      if (a.path("applied").asBoolean()) aliases.put(a.path("memberRef").asText(), a.path("representativeRef").asText());
    Set<String> visited = new HashSet<>();
    while (!child.isBlank() && visited.add(child)) {
      if (parent.equals(child) || parent.equals(aliases.get(child))) return true;
      JsonNode object = objects.get(child); if (object == null) return false;
      child = object.path("contentParent").asText();
    }
    return false;
  }

  /** v7 only: authenticate each side before asking whether their scopes can be compared. */
  private static VerifiedCorrespondenceContext qualifyIndependentSources(ObjectNode packet, ObjectNode view,
      ObjectNode inventory, BiFunction<String, Set<String>, ObjectNode> reader) {
    return qualifyIndependentSources(packet, view, inventory, reader, true, true);
  }

  private static VerifiedCorrespondenceContext qualifyIndependentSources(ObjectNode packet, ObjectNode view,
      ObjectNode inventory, BiFunction<String, Set<String>, ObjectNode> reader, boolean followup) {
    return qualifyIndependentSources(packet, view, inventory, reader, followup, false);
  }

  private static VerifiedCorrespondenceContext qualifyIndependentSources(ObjectNode packet, ObjectNode view,
      ObjectNode inventory, BiFunction<String, Set<String>, ObjectNode> reader, boolean followup, boolean historicalWitnesses) {
    ArrayNode results = packet.arrayNode();
    ObjectNode legacy = null, witnesses = null; FrozenRangeVerifier frozen = null; RuntimeException unavailable = null;
    Set<String> wanted = new java.util.TreeSet<>();
    for (JsonNode candidate : view.path("semanticRelationCompletion").path("comparisonCandidates"))
      wanted.add(candidate.path("recordRef").asText());
    try {
      legacy = reader.apply("/final-output/business-ontology.json", wanted);
      witnesses = reader.apply("/source-witnesses.json", Set.of());
      frozen = new FrozenRangeVerifier(witnesses, inventory, historicalWitnesses);
    } catch (RuntimeException failure) { unavailable = failure; }
    for (JsonNode target : packet.path("currentTargets")) {
      String currentRef = "";
      for (JsonNode member : view.path("memberEvidence"))
        if (Set.of("CURRENT_HANDOFF_RECORD", "CURRENT_HANDOFF_DEPENDENCY").contains(member.path("authority").asText())
            && target.path("currentRecord").path("key").equals(member.path("originalRecord").path("key"))) {
          if (!currentRef.isEmpty() && !currentRef.equals(member.path("id").asText())) throw invalid("ambiguous current source record");
          currentRef = member.path("id").asText();
        }
      for (JsonNode candidate : view.path("semanticRelationCompletion").path("comparisonCandidates")) {
        if (!currentRef.equals(candidate.path("currentRecordRef").asText())) continue;
        String oldRef = candidate.path("recordRef").asText();
        ObjectNode row = results.addObject().put("target", target.path("target").asText())
            .put("currentKey", target.path("currentRecord").path("key").asText())
            .put("currentRecordRef", currentRef).put("oldRecordRef", oldRef);
        ObjectNode oldState = row.putObject("oldSource"), currentState = row.putObject("currentSource");
        try {
          if (unavailable != null) throw unavailable;
          ArrayNode proofs = currentState.putArray("proofRefs");
          for (ObjectNode unit : OntologyRelationSemanticCompletion.qualifiedUnits(target, packet))
            proofs.add(frozen.verify(unit.path("sourcePath").asText(), unit.path("sourceStartOffsetUtf16").asInt(-1),
                unit.path("lengthUtf16").asInt(-1), unit.path("text").asText(), unit.path("sourceFileSha256").asText()));
          if (proofs.isEmpty()) throw new UnsupportedOperationException("current source locations not supported");
          currentState.put("state", "VERIFIED").put("reasonCode", "EXACT_SUBMITTED_AND_FROZEN_RANGE");
        } catch (RuntimeException failure) { sourceFailure(currentState, failure); }
        try {
          if (unavailable != null) throw unavailable;
          JsonNode old = null;
          for (JsonNode record : legacy.path("links")) if (oldRef.equals(record.path("key").asText())) {
            if (old != null) throw invalid("ambiguous old source record"); old = record;
          }
          if (old == null) throw invalid("missing saved old source record");
          JsonNode provenance = legacy.path("provenanceByRef").path(oldRef);
          String task = required(provenance, "buildTask"), scope = required(provenance, "scopeKey");
          if (!task.matches("[A-Za-z0-9._-]+") || !scope.matches("[A-Za-z0-9._-]+")) throw invalid("source task path");
          ObjectNode request = reader.apply("/calls/" + task + "/actual-request.json", Set.of());
          ObjectNode response = reader.apply("/calls/" + task + "/response.json", Set.of());
          ObjectNode capture = reader.apply("/calls/" + task + "/raw.json", Set.of());
          byte[] captured;
          try { captured = java.util.Base64.getDecoder().decode(capture.path("capturedUtf8Base64").asText()); }
          catch (IllegalArgumentException invalidCapture) { throw invalid("raw response encoding"); }
          if (!"COMPLETE".equals(capture.path("status").asText())
              || !OntologyRefinementImport.sha256(captured).equals(capture.path("capturedSha256").asText())
              || !response.equals(CANONICAL.parseStrictJson(ImmutableBytes.copyOf(captured))))
            throw invalid("raw response capture mismatch");
          String pointer = required(provenance, "recordPointer");
          if (!pointer.matches("/links/[0-9]+")) throw new UnsupportedOperationException("old record pointer shape");
          JsonNode original = response.at(pointer);
          if (!task.equals(request.path("taskId").asText()) || !original.isObject()
              || !original.path("key").equals(provenance.path("originalKey"))
              || !original.path("existingRef").isTextual() || (!followup && original.path("existingRef").asText().isBlank())
              || !original.path("existingRef").equals(old.path("existingRef"))) throw invalid("old original identity mismatch");
          Set<String> sourceKeys = new java.util.TreeSet<>();
          List<JsonNode> supports = new ArrayList<>();
          for (JsonNode support : original.path("support")) supports.add(support);
          for (JsonNode condition : original.path("conditions"))
            for (JsonNode support : condition.path("support")) supports.add(support);
          for (JsonNode support : supports) sourceKeys.add(support.path("sourceKey").asText());
          String mapPath = "/packets/" + scope + "/private-source-map.json";
          Set<String> visited = new HashSet<>(); ObjectNode map;
          while (true) {
            if (!visited.add(mapPath) || visited.size() > 8) throw invalid("source map wrapper cycle or depth");
            map = reader.apply(mapPath, sourceKeys);
            if (map.path("sources").isObject()) break;
            if (!map.path("sourceMapPath").isTextual()) throw new UnsupportedOperationException("source map wrapper shape");
            mapPath = map.path("sourceMapPath").asText();
          }
          ArrayNode proofs = oldState.putArray("proofRefs"), quoteIssues = oldState.putArray("quoteIssues");
          Set<String> verified = new LinkedHashSet<>();
          for (JsonNode support : supports) {
            String key = support.path("sourceKey").asText(), quote = support.path("quote").asText();
            JsonNode submitted = null;
            for (JsonNode source : request.path("input").path("sources")) if (key.equals(source.path("sourceKey").asText())) {
              if (submitted != null) throw invalid("ambiguous submitted source"); submitted = source;
            }
            if (submitted == null || !submitted.path("text").isTextual()) throw invalid("missing submitted source");
            String text = submitted.path("text").asText(); JsonNode metadata = map.path("sources").path(key);
            if (!OntologyRefinementImport.sha256(text.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                .equals(metadata.path("textSha256").asText())) throw invalid("old source digest mismatch");
            if (followup && (quote.isBlank() || text.indexOf(quote) < 0 || text.indexOf(quote) != text.lastIndexOf(quote))) {
              quoteIssues.addObject().put("sourceKey", key).put("reasonCode", "ORIGINAL_QUOTE_NOT_UNIQUE_CONTIGUOUS");
              continue;
            }
            Set<String> physical = new LinkedHashSet<>();
            for (JsonNode origin : metadata.path("origins")) for (JsonNode address : origin.path("addresses")) {
              JsonNode locations = address.path("locations");
              for (JsonNode location : locations.path("sourceLocators")) {
                JsonNode range = location.path("range");
                frozen.match(physical, location.path("path").asText(), range.path("startOffsetUtf16").asInt(-1),
                    range.path("lengthUtf16").asInt(-1), text);
              }
              for (JsonNode block : locations.path("readingBlocks")) {
                JsonNode range = block.path("sourceRange");
                frozen.match(physical, range.path("path").asText(), range.path("sourceStartOffsetUtf16").asInt(-1),
                    range.path("lengthUtf16").asInt(-1), text);
              }
            }
            if (physical.isEmpty()) throw new UnsupportedOperationException("no exact frozen range for submitted source");
            if (physical.size() != 1) throw invalid("ambiguous frozen source range");
            if (quote.isBlank() || text.indexOf(quote) < 0 || text.indexOf(quote) != text.lastIndexOf(quote))
              quoteIssues.addObject().put("sourceKey", key).put("reasonCode", "ORIGINAL_QUOTE_NOT_UNIQUE_CONTIGUOUS");
            else verified.addAll(physical);
          }
          if (verified.isEmpty()) throw invalid("no unique original support witness");
          verified.forEach(proofs::add);
          oldState.put("state", "VERIFIED").put("reasonCode", "EXACT_ORIGINAL_RECORD_SUBMITTED_AND_FROZEN_SOURCE");
          row.set("recordProvenance", provenance.deepCopy());
          row.set("oldConditionObservations", original.path("conditions").deepCopy());
          row.put("legacyReference", "sealed-legacy/" + oldRef);
        } catch (RuntimeException failure) { sourceFailure(oldState, failure); }
        if (followup) {
          ObjectNode reviewed = row.putObject("reviewedSource").put("authority", "SEALED_SOURCE_REVIEW")
              .put("sourceSubjectRef", oldRef).put("facet", "connection");
          try {
            if (unavailable != null) throw unavailable;
            qualifyReviewedConnection(legacy, oldRef, witnesses, frozen, reviewed);
          } catch (RuntimeException failure) { sourceFailure(reviewed, failure); }
        }
      }
    }
    return new VerifiedCorrespondenceContext(results);
  }

  /** Source authority comes from the authenticated archive, never a caller's VERIFIED flag. */
  private static void qualifyReviewedConnection(ObjectNode legacy, String oldRef, ObjectNode witnesses,
      FrozenRangeVerifier frozen, ObjectNode result) {
    JsonNode old = null, card = null;
    for (JsonNode record : legacy.path("links")) if (oldRef.equals(record.path("key").asText())) {
      if (old != null) throw invalid("ambiguous reviewed original record"); old = record;
    }
    for (JsonNode record : legacy.path("explanationLayer").path("cards"))
      if (oldRef.equals(record.path("relationRef").asText())) {
        if (card != null) throw invalid("ambiguous reviewed relation card"); card = record;
      }
    if (old == null || card == null) throw new UnsupportedOperationException("no saved reviewed connection facet");
    if (!card.path("fromRef").isTextual() || card.path("fromRef").asText().isBlank()
        || !card.path("toRef").isTextual() || card.path("toRef").asText().isBlank()
        || !card.path("fromRef").equals(old.path("from")) || !card.path("toRef").equals(old.path("to")))
      throw invalid("reviewed connection endpoint preimage");
    JsonNode facet = card.path("assessment").path("blocks").path("connection");
    if (!"VERIFIED".equals(card.path("assessment").path("status").asText())
        || !"VERIFIED".equals(facet.path("status").asText()) || !facet.path("witnessRefs").isArray()
        || facet.path("witnessRefs").isEmpty()) throw invalid("reviewed connection decision not accepted");
    ArrayNode proofs = result.putArray("proofRefs"), refs = result.putArray("witnessRefs");
    Set<String> seen = new HashSet<>();
    for (JsonNode ref : facet.path("witnessRefs")) {
      if (!ref.isTextual() || ref.asText().isBlank() || !seen.add(ref.asText())) throw invalid("reviewed witness reference");
      JsonNode match = null;
      for (JsonNode witness : witnesses.path("witnesses")) if (ref.asText().equals(witness.path("key").asText())) {
        if (match != null) throw invalid("ambiguous reviewed witness"); match = witness;
      }
      if (match == null) throw invalid("missing reviewed witness");
      proofs.add(frozen.verifyWitness(match)); refs.add(ref.asText());
    }
    result.put("state", "VERIFIED").put("reasonCode", "EXISTING_REVIEWED_CONNECTION_AND_FROZEN_RANGE")
        .put("originalRecordSha256", canonicalHash(old)).put("reviewedCardSha256", canonicalHash(card))
        .put("claim", "Connection facet source only; original model answer and other semantic facets are unchanged.");
  }

  private static void sourceFailure(ObjectNode state, RuntimeException failure) {
    String message = failure.getMessage() == null ? "source rejected" : failure.getMessage();
    state.put("state", failure instanceof UnsupportedOperationException ? "UNSUPPORTED_SHAPE"
        : message.contains("ambiguous") ? "AMBIGUOUS" : message.contains("missing") ? "MISSING_SAVED_MATERIAL" : "REJECTED");
    state.put("reasonCode", "SOURCE_CHAIN_NOT_VERIFIED");
    state.put("detail", message);
  }

  /** Reads only selected frozen files, pinned by the sealed witness manifest and snapshot. */
  private static final class FrozenRangeVerifier {
    private final Path root;
    private final Map<String, JsonNode> entries = new HashMap<>();
    private final Map<String, String> texts = new HashMap<>();
    private final boolean historicalWitnesses;
    FrozenRangeVerifier(ObjectNode witness, ObjectNode inventory) {
      this(witness, inventory, false);
    }
    FrozenRangeVerifier(ObjectNode witness, ObjectNode inventory, boolean historicalWitnesses) {
      this.historicalWitnesses = historicalWitnesses;
      JsonNode basis = witness.path("sourceBasis");
      if (!basis.path("sourceVersionId").asText().equals(inventory.path("snapshotId").path("value").asText())
          || basis.path("sourceVersionId").asText().isBlank()) throw invalid("frozen snapshot mismatch");
      root = Path.of(required(basis, "fixedSourceRoot"));
      Path manifest = Path.of(required(basis, "manifestPath"));
      byte[] bytes = readAdoptionFile(manifest, 8 * 1_048_576);
      if (!OntologyRefinementImport.sha256(bytes).equals(required(basis, "manifestSHA"))) throw invalid("frozen manifest digest");
      JsonNode parsed = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(bytes));
      for (JsonNode entry : parsed.path("entries"))
        if (entries.putIfAbsent(entry.path("relativePath").asText(), entry) != null) throw invalid("ambiguous frozen manifest path");
    }
    String verify(String path, int start, int length, String body, String expectedFileSha) {
      JsonNode entry = entries.get(path);
      if (entry == null || !"VERIFIED_TEXT".equals(entry.path("disposition").asText())) throw invalid("missing verified frozen file");
      Path file = root.resolve(path).normalize();
      try {
        if (!root.isAbsolute() || !file.startsWith(root) || Files.isSymbolicLink(root)
            || !file.toRealPath().startsWith(root.toRealPath())) throw invalid("frozen path");
        Path member = root;
        for (Path part : root.relativize(file)) {
          member = member.resolve(part);
          if (Files.isSymbolicLink(member)) throw invalid("frozen path");
        }
      } catch (java.io.IOException failure) { throw invalid("missing frozen file"); }
      String text = texts.computeIfAbsent(path, ignored -> {
        byte[] bytes = readAdoptionFile(file, 8 * 1_048_576);
        String sha = OntologyRefinementImport.sha256(bytes);
        if (!sha.equals(entry.path("sha256").asText()) || !sha.equals(entry.path("blobRef").path("sha256").asText())
            || bytes.length != entry.path("sizeBytes").asLong(-1)) throw invalid("frozen file digest");
        return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
      });
      if (!expectedFileSha.isEmpty() && !expectedFileSha.equals(entry.path("sha256").asText())) throw invalid("frozen expected file digest");
      if (start < 0 || length < 0 || start > text.length() - length || !text.substring(start, start + length).equals(body))
        throw invalid("frozen physical range mismatch");
      return "source-proof:" + OntologyRefinementImport.sha256((entry.path("sha256").asText() + "\0" + path
          + "\0" + start + "\0" + length).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    void match(Set<String> proofs, String path, int start, int length, String body) {
      if (path.isBlank() || start < 0 || length < 0) return;
      try { proofs.add(verify(path, start, length, body, "")); }
      catch (IllegalArgumentException failure) {
        if (!failure.getMessage().contains("physical range")) throw failure;
      }
    }
    String verifyWitness(JsonNode witness) {
      if (!"FROZEN_SOURCE_RANGE".equals(witness.path("kind").asText())) throw invalid("reviewed witness kind");
      String path = required(witness, "sourceRelativePath");
      // verify() performs all safe-path, manifest, blob, byte and file checks before caching text.
      verify(path, 0, 0, "", required(witness, "fileSHA"));
      String text = texts.get(path);
      int first = witness.path("startLine").asInt(-1), last = witness.path("endLine").asInt(-1);
      String body = lineRange(text, first, last);
      if (!OntologyRefinementImport.sha256(body.getBytes(StandardCharsets.UTF_8)).equals(required(witness, "textSHA"))
          || ((!historicalWitnesses || witness.has("textBytes"))
              && (!witness.path("textBytes").isIntegralNumber()
                  || body.getBytes(StandardCharsets.UTF_8).length != witness.path("textBytes").asLong(-1))))
        throw invalid("reviewed witness range digest");
      int start = 0;
      for (int line = 1; line < first; line++) start = text.indexOf('\n', start) + 1;
      return verify(path, start, body.length(), body, required(witness, "fileSHA"));
    }
  }

  private static VerifiedCorrespondenceContext qualifyLegacyCorrespondences(ObjectNode packet, ObjectNode response,
      BiFunction<String, Integer, ObjectNode> reader) {
    ArrayNode results = packet.arrayNode();
    for (JsonNode target : packet.path("currentTargets")) {
      ObjectNode row = results.addObject().put("target", target.path("target").asText())
          .put("currentKey", target.path("currentRecord").path("key").asText()).put("qualified", false);
      JsonNode proposal = response.path("byTarget").path(target.path("target").asText()).path("oldObservation");
      if (!"SAME_REFERENCE_OBSERVATION".equals(proposal.path("decision").asText())) {
        row.put("reasonCode", "NO_REVIEWED_IDENTITY_PROPOSAL_FOR_ADDED_CANDIDATES"); continue;
      }
      try {
        String ref = proposal.path("legacyObservationRef").asText(); JsonNode candidate = null;
        for (JsonNode item : packet.path("legacyRelationCandidates")) if (ref.equals(item.path("reference").asText())) {
          if (candidate != null) throw invalid("ambiguous legacy reference"); candidate = item;
        }
        if (candidate == null) throw invalid("legacy reference not in actual review");
        JsonNode provenance = packet.path("legacyProvenanceById").path(candidate.path("publicationProvenanceId").asText());
        JsonNode inventory = packet.path("legacyProvenanceById").path(candidate.path("candidateInventoryProvenanceId").asText());
        if (!provenance.equals(inventory)) throw invalid("legacy provenance disagreement");
        String task = provenance.path("buildTask").asText(), scope = provenance.path("scopeKey").asText();
        if (!task.matches("[A-Za-z0-9._-]+") || !scope.matches("[A-Za-z0-9._-]+")) throw invalid("legacy scope identifier");
        ObjectNode request = reader.apply("/calls/" + task + "/actual-request.json", 1_048_576);
        ObjectNode original = reader.apply("/calls/" + task + "/response.json", 1_048_576);
        if (!task.equals(request.path("taskId").asText())) throw invalid("legacy request task");
        String pointer = provenance.path("recordPointer").asText();
        if (!pointer.matches("/links/[0-9]+")) throw invalid("unsupported legacy record pointer");
        JsonNode record = original.at(pointer);
        if (!record.isObject() || !record.path("key").equals(provenance.path("originalKey"))
            || !record.path("existingRef").isTextual() || record.path("existingRef").asText().isBlank()
            || !record.path("existingRef").equals(candidate.path("link").path("existingRef")))
          throw invalid("legacy original record identity");
        ObjectNode map = reader.apply("/packets/" + scope + "/private-source-map.json", 32 * 1_048_576);
        ObjectNode matched = null;
        for (JsonNode support : record.path("support")) {
          String sourceKey = support.path("sourceKey").asText(), quote = support.path("quote").asText();
          if (sourceKey.isBlank() || quote.isBlank()) continue;
          JsonNode source = null;
          for (JsonNode item : request.path("input").path("sources")) if (sourceKey.equals(item.path("sourceKey").asText())) {
            if (source != null) throw invalid("ambiguous submitted source"); source = item;
          }
          if (source == null || !source.path("text").isTextual()) continue;
          String text = source.path("text").asText(); String sha = OntologyRefinementImport.sha256(text.getBytes(StandardCharsets.UTF_8));
          JsonNode metadata = map.path("sources").path(sourceKey);
          if (!sha.equals(metadata.path("textSha256").asText()) || text.indexOf(quote) < 0
              || text.indexOf(quote) != text.lastIndexOf(quote)) continue;
          for (ObjectNode unit : OntologyRelationSemanticCompletion.qualifiedUnits(target, packet)) {
            if (!sha.equals(unit.path("textSha256").asText()) || !text.equals(unit.path("text").asText())) continue;
            boolean physical = false;
            for (JsonNode origin : metadata.path("origins")) for (JsonNode address : origin.path("addresses"))
              for (JsonNode location : address.path("locations").path("sourceLocators"))
                if (location.path("path").equals(unit.path("sourcePath"))
                    && location.path("range").path("startOffsetUtf16").equals(unit.path("sourceStartOffsetUtf16"))
                    && location.path("range").path("lengthUtf16").equals(unit.path("lengthUtf16"))) physical = true;
            if (!physical) continue;
            ObjectNode witness = packet.objectNode().put("sourceTextSha256", sha).put("quote", quote)
                .put("proofId", unit.path("proofId").asText());
            for (String field : List.of("sourcePath", "sourceFileSha256", "sourceStartOffsetUtf16", "lengthUtf16"))
              witness.set(field, unit.path(field).deepCopy());
            if (matched != null && !matched.equals(witness)) throw invalid("ambiguous physical operation witness");
            matched = witness;
          }
        }
        if (matched == null) throw invalid("legacy physical source range not matched");
        row.put("legacyReference", ref).put("oldRecordRef", candidate.path("sourceRecordKey").asText())
            .put("reasonCode", "EXACT_ORIGINAL_RECORD_AND_OPERATION_WITNESS").put("qualified", true);
        row.set("oldSignature", OntologyRelationSemanticCompletion.legacySignature(candidate.path("link")));
        row.set("oldConditionObservations", candidate.path("link").path("conditions").deepCopy());
        row.set("witness", matched); row.set("recordProvenance", provenance.deepCopy());
      } catch (RuntimeException failure) {
        row.put("reasonCode", "LEGACY_SOURCE_MAPPING_NOT_QUALIFIED");
        row.put("detail", failure.getMessage() == null ? "source mapping failure" : failure.getMessage());
      }
    }
    return new VerifiedCorrespondenceContext(results);
  }

  private static ObjectNode currentViewObject(ObjectNode parent, String field) {
    JsonNode existing = parent.get(field);
    if (existing == null) return parent.putObject(field);
    if (!(existing instanceof ObjectNode value)) throw invalid("current view object " + field);
    return value;
  }

  private static final class RejectedAdoption extends RuntimeException {
    private final String code;
    private RejectedAdoption(String code) { this.code = code; }
  }

  private static String adoptionText(ObjectNode value, String field) {
    JsonNode node = value.path(field);
    if (!node.isTextual() || node.textValue().isBlank()) throw new RejectedAdoption("DECISION_VALUE_INVALID");
    return node.textValue();
  }

  private static ObjectNode adoptionObject(JsonNode value) {
    if (!(value instanceof ObjectNode object)) throw new RejectedAdoption("DECISION_OBJECT_INVALID");
    return object;
  }

  private static ArrayNode adoptionArray(ObjectNode value, String field) {
    if (!(value.path(field) instanceof ArrayNode array)) throw new RejectedAdoption("DECISION_ARRAY_INVALID");
    return array;
  }

  private static Set<String> adoptionStrings(ArrayNode values) {
    Set<String> result = new HashSet<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || value.textValue().isBlank() || !result.add(value.textValue()))
        throw new RejectedAdoption("DECISION_ARRAY_INVALID");
    }
    return result;
  }

  private static ObjectNode adoptionProtectedRecord(ObjectNode projection, String key) {
    ObjectNode result = null;
    for (JsonNode item : currentArray(projection, "protectedRecords")) {
      if (item.path("conservation").asBoolean(false) && key.equals(item.path("record").path("key").asText())) {
        if (result != null) throw new RejectedAdoption("RECORD_AMBIGUOUS");
        result = adoptionObject(item.path("record"));
      }
    }
    if (result == null) throw new RejectedAdoption("RECORD_NOT_FOUND");
    return result;
  }

  private static ObjectNode adoptionOldObject(ObjectNode oldView, String key) {
    ObjectNode result = null;
    for (JsonNode value : oldView.path("effectiveCatalog").path("objects")) {
      if ((value.path("id").isTextual() && key.equals(value.path("id").textValue()))
          || (value.path("key").isTextual() && key.equals(value.path("key").textValue()))) {
        if (result != null) throw new RejectedAdoption("DEFINITION_AMBIGUOUS");
        result = adoptionObject(value);
      }
    }
    if (result == null) throw new RejectedAdoption("DEFINITION_NOT_FOUND");
    return result;
  }

  private static void requireAdoptionEndpoint(
      ObjectNode target, ObjectNode inputRecord, ObjectNode protectedRecord, String slot) {
    String direction = "FROM".equals(slot) ? "from" : "to";
    String expected = adoptionText(inputRecord, direction);
    if (!expected.equals(adoptionText(protectedRecord, direction))) throw new RejectedAdoption("ENDPOINT_PREIMAGE_MISMATCH");
    int matches = 0;
    for (JsonNode item : adoptionArray(target, "endpointRefs")) {
      ObjectNode endpoint = adoptionObject(item);
      if (direction.equals(endpoint.path("direction").asText())) {
        matches++;
        if (!expected.equals(adoptionText(endpoint, "actualReference"))
            || !("current/" + expected).equals(adoptionText(endpoint, "currentRef")))
          throw new RejectedAdoption("ENDPOINT_BINDING_MISMATCH");
      }
    }
    if (matches != 1) throw new RejectedAdoption("ENDPOINT_BINDING_MISMATCH");
  }

  private static void applyAdoptionEndpoint(
      ObjectNode derived, ObjectNode origin, ObjectNode original, String slot, String targetId) {
    String direction = "FROM".equals(slot) ? "from" : "to";
    String other = "FROM".equals(slot) ? "to" : "from";
    String originalRef = adoptionText(original, direction);
    if (originalRef.equals(original.path(other).asText())) throw new RejectedAdoption("ENDPOINT_AMBIGUOUS");
    String sourceRef = currentViewId(origin, "objects", originalRef);
    String recordId = currentViewId(origin, "relations", adoptionText(original, "key"));
    ObjectNode effective = adoptionObject(derived.path("effectiveCatalog"));
    ObjectNode normalized = adoptionObject(derived.path("presentationData").path("normalizedRecords"));
    List<ObjectNode> rows = new ArrayList<>();
    for (JsonNode array : List.of(effective.path("relations"), effective.path("records"), normalized.path("relations"), normalized.path("records"))) {
      if (!array.isArray()) continue;
      for (JsonNode row : array) if (recordId.equals(row.path("id").asText()) || recordId.equals(row.path("key").asText()))
        rows.add(adoptionObject(row));
    }
    if (rows.size() < 2) throw new RejectedAdoption("PROJECTED_RECORD_MISSING");
    for (ObjectNode row : rows) if (!sourceRef.equals(row.path(direction).asText()))
      throw new RejectedAdoption("PROJECTED_ENDPOINT_MISMATCH");
    for (ObjectNode row : rows) {
      row.put(direction, targetId);
      for (String field : List.of("referenceDirection", "businessDirection")) {
        if (row.path(field) instanceof ObjectNode directions)
          for (String key : List.of("fromRef", "toRef"))
            if (sourceRef.equals(directions.path(key).asText())) directions.put(key, targetId);
      }
      for (String field : List.of("connections", "fieldConnections")) {
        for (JsonNode value : row.path(field)) if (value instanceof ObjectNode connection)
          for (String key : List.of("holderRef", "targetRef"))
            if (sourceRef.equals(connection.path(key).asText())) connection.put(key, targetId);
      }
    }
  }

  /** Adds only explicit current relations to the overview; existing scopes are not widened. */
  private static void synchronizeAdoptedOverview(ObjectNode derived, Map<String, String> appliedScopes) {
    ObjectNode effective = object(derived.path("effectiveCatalog"));
    Map<String, ObjectNode> objects = new HashMap<>();
    Set<String> ambiguousObjects = new HashSet<>();
    for (JsonNode node : currentArray(effective, "objects")) {
      if (!(node instanceof ObjectNode value)) continue;
      for (String field : List.of("id", "key")) {
        JsonNode reference = value.get(field);
        if (reference != null && reference.isTextual() && !reference.textValue().isBlank()) {
          ObjectNode previous = objects.putIfAbsent(reference.textValue(), value);
          if (previous != null && previous != value) ambiguousObjects.add(reference.textValue());
        }
      }
    }
    Set<String> currentRelations = new HashSet<>();
    for (JsonNode member : currentArray(derived, "memberEvidence"))
      if ("CURRENT_HANDOFF_RECORD".equals(member.path("authority").asText()) && member.path("id").isTextual())
        currentRelations.add(member.path("id").textValue());
    ObjectNode graph = currentViewObject(effective, "overviewGraph");
    ArrayNode edges = currentViewArray(graph, "edges");
    ArrayNode nodeRefs = currentViewArray(graph, "nodeRefs");
    ArrayNode nodes = graph.path("nodes") instanceof ArrayNode existing ? existing : null;
    Set<String> existingNodeRefs = new HashSet<>();
    for (JsonNode value : nodeRefs) if (value.isTextual()) existingNodeRefs.add(value.textValue());
    Set<String> existingNodes = new HashSet<>();
    if (nodes != null) for (JsonNode node : nodes) {
      if (node.path("id").isTextual()) existingNodes.add(node.path("id").textValue());
      if (node.path("key").isTextual()) existingNodes.add(node.path("key").textValue());
    }
    Set<String> existingRelations = new HashSet<>();
    for (JsonNode edge : edges) {
      if (edge.path("relationKey").isTextual()) existingRelations.add(edge.path("relationKey").textValue());
      else if (edge.path("recordRef").isTextual()) existingRelations.add(edge.path("recordRef").textValue());
    }
    for (JsonNode value : currentArray(effective, "relations")) {
      if (!(value instanceof ObjectNode relation)) continue;
      String id = relation.path("id").asText(relation.path("key").asText());
      if (!currentRelations.contains(id) || existingRelations.contains(id)) continue;
      String from = relation.path("from").asText();
      String to = relation.path("to").asText();
      ObjectNode fromObject = objects.get(from);
      ObjectNode toObject = objects.get(to);
      if (from.isBlank() || to.isBlank() || fromObject == null || toObject == null
          || ambiguousObjects.contains(from) || ambiguousObjects.contains(to)) {
        ObjectNode issue = currentViewArray(derived, "issues").addObject();
        issue.put("code", "CURRENT_GRAPH_ENDPOINT_UNRESOLVED");
        issue.put("recordRef", id);
        continue;
      }
      for (String reference : List.of(from, to)) {
        if (existingNodeRefs.add(reference)) nodeRefs.add(reference);
        if (nodes != null && existingNodes.add(reference)) nodes.add(objects.get(reference).deepCopy());
      }
      ObjectNode edge = edges.addObject();
      edge.put("id", "current-edge:" + canonicalHash(relation));
      edge.put("relationKey", id);
      edge.put("recordRef", id);
      edge.put("from", from);
      edge.put("to", to);
      for (String field : List.of("name", "title", "label")) {
        if (relation.path(field).isTextual() && !relation.path(field).textValue().isBlank()) {
          edge.set("label", relation.path(field).deepCopy());
          break;
        }
      }
      if (relation.path("connections").isArray()) edge.set("fieldConnections", relation.path("connections").deepCopy());
      existingRelations.add(id);
    }
    ArrayNode scopes = currentViewArray(effective, "scopes");
    Set<String> existingScopeIds = new HashSet<>();
    for (JsonNode value : scopes) {
      if (value.path("id").isTextual()) existingScopeIds.add(value.path("id").textValue());
      if (value.path("key").isTextual()) existingScopeIds.add(value.path("key").textValue());
    }
    for (Map.Entry<String, String> entry : appliedScopes.entrySet()) {
      String scopeRef = entry.getKey();
      String relationId = entry.getValue();
      ObjectNode relation = null;
      for (JsonNode value : currentArray(effective, "relations"))
        if (relationId.equals(value.path("id").asText()) || relationId.equals(value.path("key").asText())) {
          if (relation != null) throw invalid("current scope relation ambiguity");
          relation = object(value);
        }
      List<ObjectNode> scopeEdges = new ArrayList<>();
      for (JsonNode value : edges)
        if (relationId.equals(value.path("relationKey").asText()) || relationId.equals(value.path("recordRef").asText())) {
          scopeEdges.add(object(value));
        }
      if (relation == null || scopeEdges.isEmpty() || !existingScopeIds.add(scopeRef)) {
        ObjectNode issue = currentViewArray(derived, "issues").addObject();
        issue.put("code", relation == null || scopeEdges.isEmpty() ? "CURRENT_SCOPE_RELATION_UNRESOLVED" : "CURRENT_SCOPE_ID_CONFLICT");
        issue.put("recordRef", relationId);
        continue;
      }
      String from = required(relation, "from");
      String to = required(relation, "to");
      ObjectNode scope = scopes.addObject();
      scope.put("id", scopeRef);
      scope.put("key", scopeRef);
      for (String field : List.of("name", "title", "label")) {
        if (relation.path(field).isTextual() && !relation.path(field).textValue().isBlank()) {
          scope.set("name", relation.path(field).deepCopy());
          break;
        }
      }
      scope.putArray("records").add(relationId);
      scope.putArray("members").add(relationId);
      scope.putArray("relationRefs").add(relationId);
      ArrayNode scopeObjects = scope.putArray("objects");
      scopeObjects.add(from);
      if (!from.equals(to)) scopeObjects.add(to);
      ObjectNode view = scope.putObject("view");
      view.putArray("recordRefs").add(relationId);
      view.putArray("catalogRefs").add(relationId);
      view.putArray("relationRefs").add(relationId);
      ObjectNode scopeGraph = view.putObject("graph");
      ArrayNode refs = scopeGraph.putArray("nodeRefs");
      refs.add(from);
      if (!from.equals(to)) refs.add(to);
      ArrayNode scopedEdges = scopeGraph.putArray("edges");
      scopeEdges.forEach(value -> scopedEdges.add(value.deepCopy()));
    }
  }

  private static byte[] readAdoptionFile(Path file, int maximum) {
    try {
      if (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) throw invalid("adoption file");
      try (var input = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
        byte[] bytes = input.readNBytes(maximum + 1);
        if (bytes.length > maximum) throw invalid("adoption file size");
        return bytes;
      }
    } catch (IOException | SecurityException failure) { throw invalid("adoption file"); }
  }

  private static ObjectNode readAdoptionReviewInput(ObjectNode input, ObjectNode signedArchive) {
    return readBoundArchiveObject(input, signedArchive, 1_048_576);
  }

  private static ObjectNode readBoundArchiveObject(ObjectNode input, ObjectNode signedArchive, int limit) {
    return readBoundArchiveObject(input, signedArchive, limit, null);
  }

  private static ObjectNode readBoundArchiveObject(ObjectNode input, ObjectNode signedArchive, int limit,
      Set<String> selected) {
    if (!fields(input).equals(Set.of("archiveInventory", "rootId", "relativePath", "sha256"))) throw invalid("adoption input fields");
    ObjectNode reference = object(input.path("archiveInventory"));
    if (!fields(reference).equals(Set.of("file", "sha256"))
        || !required(reference, "sha256").equals(required(signedArchive, "inventorySha256"))) throw invalid("adoption inventory reference");
    String expectedSha = required(input, "sha256");
    String rootId = required(input, "rootId");
    String relative = required(input, "relativePath");
    if (!expectedSha.matches("[0-9a-f]{64}") || !rootId.matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,127}")
        || relative.startsWith("/") || relative.matches("^[a-zA-Z]:.*") || relative.contains("\\")
        || relative.indexOf('\0') >= 0
        || java.util.Arrays.stream(relative.split("/", -1)).anyMatch(part -> part.isEmpty() || part.equals(".") || part.equals("..")))
      throw invalid("adoption input path");
    Path declaration = Path.of(required(reference, "file"));
    if (!declaration.isAbsolute() || !declaration.normalize().equals(declaration)) throw invalid("adoption inventory path");
    byte[] bytes = readAdoptionFile(declaration, 4 * 1_048_576);
    if (!OntologyRefinementImport.sha256(bytes).equals(required(reference, "sha256"))) throw invalid("adoption inventory digest");
    JsonNode parsed = CANONICAL.parseStrictJson(ImmutableBytes.copyOf(bytes));
    ObjectNode inventory = object(parsed);
    if (!fields(inventory).equals(Set.of("schemaVersion", "claim", "roots", "sourceInventory", "entries", "baselineInventories"))
        || !"ontology-semantic-archive-declaration-v1".equals(required(inventory, "schemaVersion"))
        || !"ARCHIVE_BYTE_CONSERVATION_ONLY".equals(required(inventory, "claim"))) throw invalid("adoption inventory");
    int signedRootCount = 0;
    for (JsonNode root : currentArray(signedArchive, "roots")) if (rootId.equals(root.path("rootId").asText())) signedRootCount++;
    if (signedRootCount != 1) throw invalid("adoption root binding");
    Path root = null;
    for (JsonNode value : currentArray(inventory, "roots")) if (rootId.equals(value.path("rootId").asText())) {
      if (root != null) throw invalid("adoption root ambiguity");
      ObjectNode entry = object(value);
      if (!fields(entry).equals(Set.of("rootId", "absolutePath"))) throw invalid("adoption root fields");
      root = Path.of(required(entry, "absolutePath"));
    }
    if (root == null || !root.isAbsolute() || !root.normalize().equals(root)
        || Files.isSymbolicLink(root) || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) throw invalid("adoption root");
    ObjectNode signedEntry = null;
    for (JsonNode value : currentArray(signedArchive, "entries"))
      if (rootId.equals(value.path("rootId").asText()) && relative.equals(value.path("relativePath").asText())) {
        if (signedEntry != null) throw invalid("adoption member ambiguity");
        signedEntry = object(value);
      }
    ObjectNode declaredEntry = null;
    for (JsonNode value : currentArray(inventory, "entries"))
      if (rootId.equals(value.path("rootId").asText()) && relative.equals(value.path("relativePath").asText())) {
        if (declaredEntry != null) throw invalid("adoption member ambiguity");
        declaredEntry = object(value);
      }
    if (signedEntry == null || declaredEntry == null || !sameCurrentCanonical(signedEntry, declaredEntry)
        || !expectedSha.equals(required(signedEntry, "sha256"))
        || !signedEntry.path("bytes").isIntegralNumber() || !signedEntry.path("bytes").canConvertToInt()
        || signedEntry.path("bytes").intValue() < 0 || signedEntry.path("bytes").intValue() > limit)
      throw invalid("adoption member binding");
    Path file = root;
    String[] parts = relative.split("/");
    for (int i = 0; i < parts.length; i++) {
      file = file.resolve(parts[i]);
      if (Files.isSymbolicLink(file) || (i < parts.length - 1 && !Files.isDirectory(file, LinkOption.NOFOLLOW_LINKS)))
        throw invalid("adoption member path");
    }
    if (selected != null) return readSelectedArchive(file, signedEntry, selected);
    byte[] packet = readAdoptionFile(file, limit);
    if (packet.length != signedEntry.path("bytes").intValue() || !OntologyRefinementImport.sha256(packet).equals(expectedSha))
      throw invalid("adoption member digest");
    return object(CANONICAL.parseStrictJson(ImmutableBytes.copyOf(packet)));
  }

  /** Jackson streams the entire authenticated file; only requested source/record members survive. */
  private static ObjectNode readSelectedArchive(Path file, ObjectNode entry, Set<String> selected) {
    try {
      if (Files.size(file) != entry.path("bytes").asLong(-1)) throw invalid("adoption member bytes");
      var digest = java.security.MessageDigest.getInstance("SHA-256");
      var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
      mapper.getFactory().enable(com.fasterxml.jackson.core.JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
      ObjectNode result = mapper.createObjectNode();
      try (var stream = new java.security.DigestInputStream(Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS), digest);
          var parser = mapper.getFactory().createParser(stream)) {
        if (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.START_OBJECT) throw invalid("archive object");
        while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
          String field = parser.currentName(); var token = parser.nextToken();
          if (Set.of("sources", "provenanceByRef").contains(field) && token == com.fasterxml.jackson.core.JsonToken.START_OBJECT) {
            ObjectNode members = result.putObject(field);
            while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
              String key = parser.currentName(); parser.nextToken();
              if (selected.contains(key)) members.set(key, mapper.readTree(parser)); else parser.skipChildren();
            }
          } else if ("explanationLayer".equals(field) && token == com.fasterxml.jackson.core.JsonToken.START_OBJECT) {
            ObjectNode layer = result.putObject(field);
            while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
              String nested = parser.currentName(); var nestedToken = parser.nextToken();
              if ("cards".equals(nested) && nestedToken == com.fasterxml.jackson.core.JsonToken.START_ARRAY) {
                ArrayNode cards = layer.putArray("cards");
                while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_ARRAY) {
                  JsonNode card = mapper.readTree(parser);
                  if (selected.contains(card.path("relationRef").asText())) cards.add(card);
                }
              } else parser.skipChildren();
            }
          } else if ("facetAuditLayer".equals(field) && token == com.fasterxml.jackson.core.JsonToken.START_OBJECT) {
            while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
              String nested=parser.currentName();var nestedToken=parser.nextToken();
              if ("records".equals(nested) && nestedToken==com.fasterxml.jackson.core.JsonToken.START_ARRAY) {
                while(parser.nextToken()!=com.fasterxml.jackson.core.JsonToken.END_ARRAY) {
                  JsonNode row=mapper.readTree(parser);
                  if(selected.contains(row.path("recordRef").asText()))
                    currentViewObject(result,"facetAuditLayer").withArray("records").add(row);
                }
              } else parser.skipChildren();
            }
          } else if (Set.of("measures", "metrics").contains(field) && token == com.fasterxml.jackson.core.JsonToken.START_ARRAY) {
            while(parser.nextToken()!=com.fasterxml.jackson.core.JsonToken.END_ARRAY) {
              JsonNode row=mapper.readTree(parser);if(selected.contains(row.path("key").asText()))result.withArray(field).add(row);
            }
          } else if (Set.of("links", "objects").contains(field) && token == com.fasterxml.jackson.core.JsonToken.START_ARRAY) {
            ArrayNode members = result.putArray(field);
            while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_ARRAY) {
              JsonNode member = mapper.readTree(parser);
              if (selected.contains(member.path("key").asText())) members.add(member);
            }
          } else if (Set.of("parentScope", "sourceMapPath", "sourceConservation").contains(field))
            result.set(field, mapper.readTree(parser));
          else parser.skipChildren();
        }
        if (parser.nextToken() != null) throw invalid("archive trailing content");
      }
      if (!java.util.HexFormat.of().formatHex(digest.digest()).equals(entry.path("sha256").asText()))
        throw invalid("adoption member digest");
      return result;
    } catch (java.io.IOException | java.security.NoSuchAlgorithmException failure) {
      throw invalid("selected archive read");
    }
  }

  private static ArrayNode currentViewArray(ObjectNode parent, String field) {
    JsonNode existing = parent.get(field);
    if (existing == null) return parent.putArray(field);
    if (!(existing instanceof ArrayNode value)) throw invalid("current view array " + field);
    return value;
  }

  private static String currentViewId(ObjectNode origin, String kind, String key) {
    ObjectNode identity = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    identity.set("checkpoint", origin.path("checkpoint").deepCopy());
    identity.put("kind", kind);
    identity.put("key", key);
    return "current:" + canonicalHash(identity);
  }

  private static void requireNewCurrentIdentity(
      String id, ArrayNode objects, ArrayNode records, ArrayNode relations, Set<String> newIds) {
    if (!newIds.add(id)) throw invalid("duplicate current view identity");
    for (ArrayNode values : List.of(objects, records, relations)) {
      for (JsonNode value : values) {
        if (id.equals(value.path("key").asText()) || id.equals(value.path("id").asText()))
          throw invalid("current view identity collision");
      }
    }
  }

  private static void rewriteCurrentReferences(
      ObjectNode record, Map<String, String> dependencies, ObjectNode origin,
      String targetId, ArrayNode issues) {
    for (String field : List.of("from", "to", "documentRef", "parentRef", "ownerRef", "contentParent")) {
      rewriteCurrentReference(record, field, dependencies, origin, targetId, issues);
    }
    for (String directionField : List.of("referenceDirection", "businessDirection")) {
      if (record.path(directionField) instanceof ObjectNode direction) {
        for (String field : List.of("fromRef", "toRef"))
          rewriteCurrentReference(direction, field, dependencies, origin, targetId, issues);
      }
    }
    if (record.path("connections").isArray()) {
      for (JsonNode value : record.path("connections")) {
        if (!(value instanceof ObjectNode connection)) continue;
        for (String field : List.of("holderRef", "targetRef"))
          rewriteCurrentReference(connection, field, dependencies, origin, targetId, issues);
      }
    }
  }

  private static void rewriteCurrentReference(
      ObjectNode record, String field, Map<String, String> dependencies, ObjectNode origin,
      String targetId, ArrayNode issues) {
    JsonNode original = record.path(field);
    if (!original.isTextual() || original.textValue().isBlank()) return;
    String key = original.textValue();
    String target = dependencies.get(key);
    if (target == null) {
      target = currentViewId(origin, "objects", key);
      ObjectNode issue = issues.addObject();
      issue.put("code", "CURRENT_DEPENDENCY_UNRESOLVED");
      issue.put("recordRef", targetId);
      issue.put("sourceRef", key);
    }
    record.put(field, target);
  }

  /** Combines separately authenticated inputs without asserting cross-source equivalence. */
  public static VerifiedSemanticHandoff sealSemanticHandoff(
      VerifiedBusinessView reviewed,
      OntologyArtifactReader.VerifiedCurrentSemanticState current,
      OntologyRunInputs sourceInputs) {
    if (reviewed == null || current == null || sourceInputs == null) {
      throw invalid("handoff inputs required");
    }
    OntologyRunOutput original = current.originalOutput();
    SelectedSourceBasis basis = original.sourceBasis();
    ObjectNode projection = current.semanticProjection();
    JsonNode overlay = projection.path("effectiveOverlay");
    JsonNode scope = overlay.path("scope");
    JsonNode reviewedScope = reviewed.recipe.path("scope");
    if (original.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || sourceInputs.operation() != OntologyRunInputs.Operation.CATALOG
        || sourceInputs.scopeSelection() == null
        || !sourceInputs.evidenceInput().expectedSourceBasis().equals(basis)
        || !sourceInputs.evidenceInput().step05Reference().equals(original.evidencePublication())
        || !sourceInputs.manifestFingerprint().equals(original.manifestFingerprint())
        || !OntologyPublicationSupport.metadataNode(basis).equals(reviewed.recipe.path("sourceBasis"))
        || !OntologyPublicationSupport.metadataNode(basis).equals(overlay.path("sourceBasis"))
        || !scope.isObject()
        || !scope.path("fingerprint").equals(reviewedScope.path("fingerprint"))
        || !scope.path("taskRefs").equals(reviewedScope.path("taskRefs"))) {
      throw invalid("handoff source or scope binding");
    }
    ObjectNode state = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    state.put("schemaVersion", "ontology-semantic-handoff-state-v1");
    state.set("currentProjection", projection);
    ObjectNode knowledge = state.putObject("reviewedKnowledge");
    knowledge.set("derivedView", reviewed.derivedView());
    knowledge.set("reviewedViewPlan", reviewed.reviewedPlan.deepCopy());
    knowledge.set("semanticSeed", reviewed.replaySeed.toJson());
    state.set("sourceRequest", new OntologyRuntimeCodec().requestJson(
        AnalysisRunRequest.ontology(sourceInputs, basis)));
    state.set("originalOutput", OntologyPublicationSupport.metadataNode(original));
    state.set("sourceBasis", OntologyPublicationSupport.metadataNode(basis));
    state.set("scope", scope.deepCopy());
    ObjectNode origin = state.putObject("currentOrigin");
    origin.set("checkpoint", OntologyPublicationSupport.metadataNode(current.checkpoint()));
    origin.set("catalogDescriptor", OntologyPublicationSupport.metadataNode(current.catalogDescriptor()));
    ObjectNode binding = state.putObject("reviewedBinding");
    binding.set("sourceBasis", reviewed.recipe.path("sourceBasis").deepCopy());
    binding.set("parentCheckpoint", reviewed.recipe.path("parentCheckpoint").deepCopy());
    binding.set("scope", reviewedScope.deepCopy());
    binding.set("budget", reviewed.budget.toJson());
    return new VerifiedSemanticHandoff(state, sourceInputs, basis, original, null, reviewed.replaySeed, List.of(), false);
  }

  /** Binds the component handoff to provenance authenticated by the configured runtime. */
  public static VerifiedSemanticHandoff sealSemanticHandoff(
      VerifiedBusinessView reviewed,
      OntologyArtifactReader.VerifiedCurrentSemanticState current,
      OntologyRunInputs sourceInputs,
      OntologyConfiguredRuntime.VerifiedSealProvenance provenance) {
    if (provenance == null) throw invalid("seal provenance required");
    VerifiedSemanticHandoff component = sealSemanticHandoff(reviewed, current, sourceInputs);
    ObjectNode metadata = provenance.metadata();
    validateSealProvenance(metadata, component.semanticState, current.checkpoint(), current.originalOutput());
    ObjectNode state = component.semanticState.deepCopy();
    state.set("sealingProvenance", metadata);
    return new VerifiedSemanticHandoff(state, sourceInputs, component.sourceBasis,
        component.originalOutput, null, component.replaySeed, List.of(), true);
  }

  private static void validateSealProvenance(
      ObjectNode provenance, ObjectNode state,
      ModulePublicationReference currentCheckpoint, OntologyRunOutput original) {
    if (!fields(provenance).equals(Set.of("schemaVersion", "actualRun", "correspondenceReview",
            "archiveInventory", "budgetLedger"))
        || !"ontology-seal-provenance-v1".equals(required(provenance, "schemaVersion"))) {
      throw invalid("seal provenance fields");
    }
    ObjectNode run = object(provenance.path("actualRun"));
    if (!fields(run).equals(Set.of("runId", "requestRef", "request", "currentCheckpoint",
            "currentOutput", "sourceBasis", "scope", "lifecycleState"))
        || !"FINISHED".equals(required(run, "lifecycleState"))
        || !(currentCheckpoint.address() instanceof AnalysisStepModuleAddress address)
        || !address.runId().value().equals(required(run, "runId"))
        || !sameCurrentCanonical(run.path("request"), state.path("sourceRequest"))
        || !sameCurrentCanonical(run.path("currentCheckpoint"), state.path("currentOrigin").path("checkpoint"))
        || !sameCurrentCanonical(run.path("sourceBasis"), state.path("sourceBasis"))
        || !sameCurrentCanonical(run.path("scope"), state.path("scope"))) {
      throw invalid("seal source run binding");
    }
    OntologyRunOutput expected = new OntologyRunOutput(original.kind(), null, currentCheckpoint,
        original.evidencePublication(), original.sourceBasis(), original.manifestFingerprint(),
        original.executionComplete(), original.contractComplete(), original.requiredScopeComplete(),
        original.semanticReviewState());
    if (!sameCurrentCanonical(run.path("currentOutput"), OntologyPublicationSupport.metadataNode(expected)))
      throw invalid("seal source output binding");
    ObjectNode reference = object(run.path("requestRef"));
    byte[] request = CANONICAL.encodeCanonical(run.path("request")).copyToByteArray();
    byte[] domain = "analysis-run-request-id-v7".getBytes(StandardCharsets.UTF_8);
    byte[] framed = java.nio.ByteBuffer.allocate(2 * Long.BYTES + domain.length + request.length)
        .putLong(domain.length).put(domain).putLong(request.length).put(request).array();
    if (!fields(reference).equals(Set.of("artifactId", "sha256"))
        || !OntologyRefinementImport.sha256(request).equals(required(reference, "sha256"))
        || !("run-request:" + OntologyRefinementImport.sha256(framed)).equals(required(reference, "artifactId")))
      throw invalid("seal source request reference");
    validateSealReview(object(provenance.path("correspondenceReview")));
    validateSealArchive(object(provenance.path("archiveInventory")), state.path("sourceBasis"));
    validateSealBudget(object(provenance.path("budgetLedger")),
        object(provenance.path("correspondenceReview")), original.sourceBasis());
  }

  private static void validateSealReview(ObjectNode review) {
    if (!fields(review).equals(Set.of("runId", "phase", "taskKey", "startedRef", "outcomeRef",
            "rawRef", "rawUtf8Sha256", "inputFingerprint", "physicalRequestKey", "cohortId",
            "author", "parsedResponse", "proposalState"))
        || !"ontology-refinement".equals(required(review, "phase"))
        || !"PROPOSAL_NOT_APPLIED".equals(required(review, "proposalState"))
        || !required(review, "taskKey").matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,127}"))
      throw invalid("seal review fields");
    AnalysisRunId.parse(required(review, "runId"));
    for (String field : List.of("rawUtf8Sha256", "inputFingerprint", "physicalRequestKey", "cohortId"))
      requireSealSha(review, field);
    for (Map.Entry<String, String> entry : Map.of("startedRef", "ONTOLOGY_STARTED",
        "outcomeRef", "ONTOLOGY_OUTCOME", "rawRef", "ONTOLOGY_RAW").entrySet()) {
      ObjectNode ref = object(review.path(entry.getKey()));
      if (!fields(ref).equals(Set.of("recordKind", "sha256"))
          || !entry.getValue().equals(required(ref, "recordKind"))) throw invalid("seal review reference");
      requireSealSha(ref, "sha256");
    }
    ObjectNode author = object(review.path("author"));
    if (!fields(author).equals(Set.of("upstreamProvider", "model", "reasoningEffort", "sandbox")))
      throw invalid("seal review author");
    for (String field : fields(author)) required(author, field);
    object(review.path("parsedResponse"));
  }

  private static void validateSealArchive(ObjectNode archive, JsonNode basis) {
    if (!fields(archive).equals(Set.of("schemaVersion", "inventorySha256", "claim", "roots",
            "sourceInventory", "entries"))
        || !"ontology-seal-archive-conservation-v1".equals(required(archive, "schemaVersion"))
        || !"ARCHIVE_BYTE_CONSERVATION_ONLY".equals(required(archive, "claim"))
        || !sameCurrentCanonical(archive.path("sourceInventory"), basis))
      throw invalid("seal archive fields");
    requireSealSha(archive, "inventorySha256");
    Set<String> roots = new HashSet<>();
    for (JsonNode item : currentArray(archive, "roots")) {
      ObjectNode root = object(item);
      if (!fields(root).equals(Set.of("rootId"))
          || !required(root, "rootId").matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,127}")
          || !roots.add(required(root, "rootId")))
        throw invalid("seal archive root");
    }
    if (roots.isEmpty()) throw invalid("seal archive roots");
    Set<String> members = new HashSet<>();
    for (JsonNode item : currentArray(archive, "entries")) {
      ObjectNode entry = object(item);
      if (!fields(entry).equals(Set.of("rootId", "relativePath", "bytes", "sha256", "kinds", "declaredBy")))
        throw invalid("seal archive entry fields");
      String root = required(entry, "rootId"), path = required(entry, "relativePath");
      if (!roots.contains(root) || path.startsWith("/") || path.matches("^[a-zA-Z]:.*")
          || path.contains("\\") || path.indexOf('\0') >= 0
          || List.of(path.split("/", -1)).stream().anyMatch(part -> part.isEmpty() || part.equals(".") || part.equals(".."))
          || !members.add(root + "\0" + path) || !entry.path("bytes").isIntegralNumber()
          || !entry.path("bytes").canConvertToLong() || entry.path("bytes").longValue() < 0)
        throw invalid("seal archive member");
      requireSealSha(entry, "sha256");
      requireSealStringArray(entry, "kinds");
      requireSealStringArray(entry, "declaredBy");
    }
    if (members.isEmpty()) throw invalid("seal archive members");
  }

  private static void validateSealBudget(ObjectNode budget, ObjectNode review, SelectedSourceBasis basis) {
    if (!fields(budget).equals(Set.of("cohortId", "sourceBasisSha256", "readingSnapshot", "stableTargetAttempts"))
        || !required(budget, "cohortId").equals(required(review, "cohortId"))
        || !required(budget, "sourceBasisSha256").equals(canonicalHash(OntologyRuntimeCodec.encodeSelectedSourceBasis(basis))))
      throw invalid("seal budget binding");
    requireSealSha(budget, "cohortId");
    ObjectNode snapshot = object(budget.path("readingSnapshot"));
    if (!fields(snapshot).equals(Set.of("schemaVersion", "cohortId", "reservedStarts", "observedStarts",
            "inFlight", "maxStarts", "maxConcurrency"))
        || !"ontology-reading-budget-snapshot-v2".equals(required(snapshot, "schemaVersion"))
        || !required(budget, "cohortId").equals(required(snapshot, "cohortId")))
      throw invalid("seal budget snapshot");
    long reserved = sealNonnegative(snapshot, "reservedStarts"), observed = sealNonnegative(snapshot, "observedStarts");
    long inFlight = sealNonnegative(snapshot, "inFlight"), max = sealNonnegative(snapshot, "maxStarts");
    long concurrency = sealNonnegative(snapshot, "maxConcurrency");
    if (max < 1 || concurrency < 1 || concurrency > 8 || concurrency > max
        || reserved > max || observed > reserved || inFlight > reserved || inFlight > concurrency)
      throw invalid("seal budget counts");
    Set<String> identities = new HashSet<>();
    for (JsonNode item : currentArray(budget, "stableTargetAttempts")) {
      ObjectNode attempt = object(item);
      if (!fields(attempt).equals(Set.of("schemaVersion", "planIdSha256", "stableIdentity", "maxAttempts", "usedAttempts", "occupiedRounds"))
          || !"ontology-refinement-record-attempt-snapshot-v1".equals(required(attempt, "schemaVersion")))
        throw invalid("seal attempt fields");
      requireSealSha(attempt, "planIdSha256");
      requireSealSha(attempt, "stableIdentity");
      if (!identities.add(required(attempt, "stableIdentity"))) throw invalid("seal duplicate target");
      long maximum = sealNonnegative(attempt, "maxAttempts"), used = sealNonnegative(attempt, "usedAttempts");
      ArrayNode rounds = currentArray(attempt, "occupiedRounds");
      if (maximum < 1 || maximum > 3 || used != rounds.size() || used > maximum) throw invalid("seal attempts");
      long previous = 0;
      for (JsonNode round : rounds) {
        if (!round.isIntegralNumber() || !round.canConvertToLong() || round.longValue() <= previous
            || round.longValue() > maximum) throw invalid("seal attempt rounds");
        previous = round.longValue();
      }
    }
  }

  private static void requireSealSha(JsonNode node, String field) {
    if (!required(node, field).matches("[0-9a-f]{64}")) throw invalid("seal digest");
  }

  private static long sealNonnegative(JsonNode node, String field) {
    JsonNode value = node.path(field);
    if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() < 0)
      throw invalid("seal count");
    return value.longValue();
  }

  private static void requireSealStringArray(ObjectNode node, String field) {
    ArrayNode values = currentArray(node, field);
    Set<String> unique = new HashSet<>();
    if (values.isEmpty()) throw invalid("seal string array");
    for (JsonNode value : values)
      if (!value.isTextual() || value.textValue().isBlank() || !unique.add(value.textValue()))
        throw invalid("seal string array");
  }

  /** Reopens one v11 handoff using a trusted configured module store, without historical reads. */
  public static VerifiedSemanticHandoff reopenSemanticHandoff(
      CanonicalModuleArtifactStore store, ModulePublicationReference checkpoint) {
    if (store == null || checkpoint == null) throw invalid("handoff store or checkpoint");
    requireHandoffCatalogAddress(checkpoint);
    ReopenedModulePublication publication = store.reopen(checkpoint);
    if (!checkpoint.equals(publication.reference())
        || !checkpoint.address().equals(publication.receipt().address())
        || !checkpoint.moduleArtifactRoot().equals(publication.receipt().moduleArtifactRoot())
        || !checkpoint.moduleReceiptId().equals(publication.receipt().moduleReceiptId())
        || !"v11".equals(publication.receipt().moduleVersion())
        || publication.receipt().status() != ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
        || !publication.receipt().gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))
        || publication.payloads().size() != 5) throw invalid("handoff publication identity");
    Map<String, VerifiedCanonicalPayload> payloads = new HashMap<>();
    for (VerifiedCanonicalPayload payload : publication.payloads()) {
      if (payloads.putIfAbsent(payload.descriptor().fileName(), payload) != null)
        throw invalid("duplicate handoff payload");
    }
    if (!publication.payloads().stream().map(VerifiedCanonicalPayload::descriptor).toList()
        .equals(publication.receipt().payloadArtifacts())) throw invalid("handoff receipt descriptors");
    ObjectNode catalog = handoffDocument(store, payloads, OntologyCatalogPublisher.CATALOG_FILE,
        OntologyCatalogPublisher.CATALOG_TYPE, "ontology-semantic-handoff-catalog-v1");
    ObjectNode coverage = handoffDocument(store, payloads, OntologyCatalogPublisher.COVERAGE_FILE,
        OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-semantic-handoff-coverage-v1");
    ObjectNode admission = handoffDocument(store, payloads, OntologyCatalogPublisher.ADMISSION_FILE,
        OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-semantic-handoff-admission-v1");
    List<ObjectNode> log = handoffRows(store, payloads, OntologyCatalogPublisher.REFINEMENT_FILE,
        OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-semantic-handoff-log-v1");
    List<ObjectNode> maps = handoffRows(store, payloads, OntologyCatalogPublisher.SOURCE_MAP_FILE,
        OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-semantic-handoff-source-map-v1");
    if (!fields(catalog).equals(Set.of("schemaVersion", "sourceBasis", "scope", "semanticState"))
        || !fields(coverage).equals(Set.of("schemaVersion", "catalogSha256", "semanticStateSha256", "sealingProvenanceSha256", "historicalOutput", "execution", "counts"))
        || !fields(admission).equals(Set.of("schemaVersion", "catalogSha256", "coverageSha256", "admission", "formallyAdmitted", "semanticReviewState"))) {
      throw invalid("handoff document fields");
    }
    ObjectNode state = object(catalog.path("semanticState"));
    if (!fields(state).equals(Set.of("schemaVersion", "currentProjection", "reviewedKnowledge", "sourceRequest", "originalOutput", "sourceBasis", "scope", "currentOrigin", "reviewedBinding", "sealingProvenance"))
        || !"ontology-semantic-handoff-state-v1".equals(required(state, "schemaVersion"))
        || !catalog.path("sourceBasis").equals(state.path("sourceBasis"))
        || !catalog.path("scope").equals(state.path("scope"))
        || !canonicalHash(catalog).equals(required(coverage, "catalogSha256"))
        || !canonicalHash(state).equals(required(coverage, "semanticStateSha256"))
        || !canonicalHash(object(state.path("sealingProvenance"))).equals(required(coverage, "sealingProvenanceSha256"))
        || !coverage.path("historicalOutput").equals(state.path("originalOutput"))
        || !coverage.path("catalogSha256").equals(admission.path("catalogSha256"))
        || !canonicalHash(coverage).equals(required(admission, "coverageSha256"))
        || !"WITHHELD".equals(required(admission, "admission"))
        || !admission.path("formallyAdmitted").isBoolean()
        || admission.path("formallyAdmitted").booleanValue()) throw invalid("handoff digest or admission");
    ObjectNode execution = object(coverage.path("execution"));
    if (!fields(execution).equals(Set.of("tasks", "modelStarts"))
        || !currentArray(execution, "tasks").isEmpty()
        || !execution.path("modelStarts").isIntegralNumber()
        || execution.path("modelStarts").longValue() != 0) throw invalid("handoff execution");

    AnalysisRunRequest request = new OntologyRuntimeCodec().requestFromJson(object(state.path("sourceRequest")));
    OntologyRunInputs inputs = request.ontologyInputs();
    SelectedSourceBasis basis = request.selectedSourceBasis();
    ObjectNode savedOutput = object(state.path("originalOutput"));
    if (!fields(savedOutput).equals(Set.of("kind", "singleCheckpoint", "catalogCheckpoint", "evidencePublication", "sourceBasis", "manifestFingerprint", "executionComplete", "contractComplete", "requiredScopeComplete", "semanticReviewState"))
        || !savedOutput.path("singleCheckpoint").isNull()
        || !savedOutput.path("executionComplete").isBoolean()
        || !savedOutput.path("contractComplete").isBoolean()
        || !savedOutput.path("requiredScopeComplete").isBoolean()) throw invalid("handoff output fields");
    ModulePublicationReference originalCheckpoint = OntologyPublicationSupport.metadataModuleReference(object(savedOutput.path("catalogCheckpoint")));
    OntologyRunOutput original = new OntologyRunOutput(
        OntologyRunOutput.Kind.valueOf(required(savedOutput, "kind")), null, originalCheckpoint,
        inputs.evidenceInput().step05Reference(), basis, inputs.manifestFingerprint(),
        savedOutput.path("executionComplete").booleanValue(),
        savedOutput.path("contractComplete").booleanValue(),
        savedOutput.path("requiredScopeComplete").booleanValue(), required(savedOutput, "semanticReviewState"));
    if (original.kind() != OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG
        || inputs.operation() != OntologyRunInputs.Operation.CATALOG || inputs.scopeSelection() == null
        || !OntologyPublicationSupport.metadataNode(original).equals(savedOutput)
        || !OntologyPublicationSupport.metadataNode(basis).equals(state.path("sourceBasis"))
        || !original.semanticReviewState().equals(required(admission, "semanticReviewState"))) {
      throw invalid("handoff output binding");
    }
    ObjectNode projection = object(state.path("currentProjection"));
    ObjectNode overlay = object(projection.path("effectiveOverlay"));
    ObjectNode binding = object(state.path("reviewedBinding"));
    ObjectNode origin = object(state.path("currentOrigin"));
    if (!fields(binding).equals(Set.of("sourceBasis", "parentCheckpoint", "scope", "budget"))
        || !fields(origin).equals(Set.of("checkpoint", "catalogDescriptor"))
        || !state.path("sourceBasis").equals(overlay.path("sourceBasis"))
        || !state.path("sourceBasis").equals(binding.path("sourceBasis"))
        || !state.path("scope").equals(overlay.path("scope"))
        || !state.path("scope").equals(binding.path("scope"))) throw invalid("handoff source or scope");
    OntologyRefinementInput.Scope.reopen(object(state.path("scope")));
    OntologyRefinementInput.Budget.reopen(object(binding.path("budget")));
    validateCurrentProjection(projection, object(state.path("scope")), object(coverage.path("counts")));

    ModulePublicationReference currentCheckpoint = OntologyPublicationSupport.metadataModuleReference(object(origin.path("checkpoint")));
    ModulePublicationReference reviewedCheckpoint = OntologyPublicationSupport.metadataModuleReference(object(binding.path("parentCheckpoint")));
    requireHandoffCatalogAddress(currentCheckpoint);
    requireHandoffCatalogAddress(reviewedCheckpoint);
    validateSealProvenance(object(state.path("sealingProvenance")), state, currentCheckpoint, original);
    ArtifactDescriptor descriptor = OntologyPublicationSupport.metadataValue(object(origin.path("catalogDescriptor")), ArtifactDescriptor.class);
    if (!OntologyCatalogPublisher.CATALOG_FILE.equals(descriptor.fileName())
        || !OntologyCatalogPublisher.CATALOG_TYPE.equals(descriptor.artifactType())
        || !"ontology-protected-by-target-catalog-v1".equals(descriptor.schemaVersion())
        || descriptor.mediaType() != CanonicalMediaType.APPLICATION_JSON) throw invalid("handoff origin descriptor");
    Set<ArtifactReference> upstream = new HashSet<>();
    upstream.add(new ArtifactReference(descriptor.artifactId(), descriptor.sha256()));
    for (ModulePublicationReference ref : List.of(currentCheckpoint, reviewedCheckpoint))
      upstream.add(new ArtifactReference(ArtifactId.parse(ref.moduleReceiptId().value()), ref.moduleReceiptSha256()));
    if (upstream.size() != publication.receipt().upstreamArtifacts().size()
        || !upstream.equals(new HashSet<>(publication.receipt().upstreamArtifacts()))) throw invalid("handoff upstream");

    ObjectNode expectedLogHeader = handoffHeader("ontology-semantic-handoff-log-v1", OntologyCatalogPublisher.REFINEMENT_TYPE);
    ObjectNode expectedLog = expectedLogHeader.deepCopy().put("recordKind", "HANDOFF_BINDING")
        .put("catalogSha256", required(coverage, "catalogSha256"))
        .put("semanticStateSha256", required(coverage, "semanticStateSha256"))
        .put("sealingProvenanceSha256", required(coverage, "sealingProvenanceSha256"));
    ObjectNode expectedMapHeader = handoffHeader("ontology-semantic-handoff-source-map-v1", OntologyCatalogPublisher.SOURCE_MAP_TYPE);
    ObjectNode expectedMap = expectedMapHeader.deepCopy().put("recordKind", "HANDOFF_ORIGINS");
    expectedMap.set("currentOrigin", origin.deepCopy());
    expectedMap.set("reviewedBinding", binding.deepCopy());
    expectedMap.set("archivedFieldRefs", currentArray(projection, "archivedFieldRefs").deepCopy());
    expectedMap.put("sealingProvenanceSha256", required(coverage, "sealingProvenanceSha256"));
    if (!log.equals(List.of(expectedLogHeader, expectedLog))
        || !maps.equals(List.of(expectedMapHeader, expectedMap))) throw invalid("handoff provenance");

    ObjectNode knowledge = object(state.path("reviewedKnowledge"));
    ObjectNode seedWire = object(knowledge.path("semanticSeed"));
    if (!fields(knowledge).equals(Set.of("derivedView", "reviewedViewPlan", "semanticSeed"))
        || !fields(seedWire).equals(Set.of("schemaVersion", "profile", "inputs"))
        || !"ontology-reviewed-semantic-seed-v1".equals(required(seedWire, "schemaVersion"))
        || !fields(knowledge.path("reviewedViewPlan")).equals(Set.of("schemaVersion", "operations"))
        || !"ontology-reviewed-view-plan-v1".equals(knowledge.path("reviewedViewPlan").path("schemaVersion").asText())
        || !knowledge.path("reviewedViewPlan").path("operations").isArray()) throw invalid("handoff reviewed seed");
    ReplaySeed seed = new ReplaySeed(required(seedWire, "profile"), object(seedWire.path("inputs")));
    if (!seed.replay().equals(knowledge.path("derivedView"))) throw invalid("handoff replay mismatch");
    return new VerifiedSemanticHandoff(state.deepCopy(), inputs, basis, original, checkpoint, seed,
        publication.receipt().payloadArtifacts(), true);
  }

  /** Reopens a v12 publication and derives its private view again from its v11 handoff. */
  public static VerifiedCurrentBusinessView reopenCurrentBusinessView(
      CanonicalModuleArtifactStore store, ModulePublicationReference checkpoint) {
    if (store == null || checkpoint == null) throw invalid("current view store or checkpoint");
    requireHandoffCatalogAddress(checkpoint);
    ReopenedModulePublication publication = store.reopen(checkpoint);
    boolean v23 = "v23".equals(publication.receipt().moduleVersion());
    boolean v22 = v23 || "v22".equals(publication.receipt().moduleVersion());
    boolean v21 = v22 || "v21".equals(publication.receipt().moduleVersion());
    boolean v20 = v21 || "v20".equals(publication.receipt().moduleVersion());
    boolean v19 = v20 || "v19".equals(publication.receipt().moduleVersion());
    boolean v18 = v19 || "v18".equals(publication.receipt().moduleVersion());
    boolean v17 = v18 || "v17".equals(publication.receipt().moduleVersion());
    boolean v16 = v17 || "v16".equals(publication.receipt().moduleVersion());
    boolean v15 = v16 || "v15".equals(publication.receipt().moduleVersion());
    boolean v14 = v15 || "v14".equals(publication.receipt().moduleVersion());
    boolean v13 = v14 || "v13".equals(publication.receipt().moduleVersion());
    String family = v13 ? "v2" : "v1";
    String recipe = v23 ? "ontology-current-business-view-recipe-v13" : v22 ? "ontology-current-business-view-recipe-v12" : v21 ? "ontology-current-business-view-recipe-v11" : v20 ? "ontology-current-business-view-recipe-v10" : v19 ? "ontology-current-business-view-recipe-v9" : v18 ? "ontology-current-business-view-recipe-v8" : v17 ? "ontology-current-business-view-recipe-v7" : v16 ? "ontology-current-business-view-recipe-v6" : v15 ? "ontology-current-business-view-recipe-v5" : v14 ? "ontology-current-business-view-recipe-v4"
        : v13 ? "ontology-current-business-view-recipe-v3" : "ontology-current-business-view-recipe-v2";
    if (!checkpoint.equals(publication.reference())
        || !checkpoint.address().equals(publication.receipt().address())
        || !checkpoint.moduleArtifactRoot().equals(publication.receipt().moduleArtifactRoot())
        || !checkpoint.moduleReceiptId().equals(publication.receipt().moduleReceiptId())
        || !("v12".equals(publication.receipt().moduleVersion()) || v13)
        || publication.receipt().status() != ModuleCompletionStatus.SUCCEEDED_WITH_GAPS
        || !publication.receipt().gapRefs().equals(List.of("ONTOLOGY_REFINEMENT_FORMAL_ADMISSION_WITHHELD"))
        || publication.payloads().size() != 5
        || !publication.payloads().stream().map(VerifiedCanonicalPayload::descriptor).toList()
            .equals(publication.receipt().payloadArtifacts())) throw invalid("current view receipt");
    Map<String, VerifiedCanonicalPayload> payloads = new HashMap<>();
    for (VerifiedCanonicalPayload payload : publication.payloads()) {
      if (payloads.putIfAbsent(payload.descriptor().fileName(), payload) != null)
        throw invalid("duplicate current view payload");
    }
    ObjectNode catalog = handoffDocument(store, payloads, OntologyCatalogPublisher.CATALOG_FILE,
        OntologyCatalogPublisher.CATALOG_TYPE, "ontology-current-business-view-catalog-" + family, PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
    ObjectNode coverage = handoffDocument(store, payloads, OntologyCatalogPublisher.COVERAGE_FILE,
        OntologyCatalogPublisher.COVERAGE_TYPE, "ontology-current-business-view-coverage-" + family, PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
    ObjectNode admission = handoffDocument(store, payloads, OntologyCatalogPublisher.ADMISSION_FILE,
        OntologyCatalogPublisher.ADMISSION_TYPE, "ontology-current-business-view-admission-" + family, PublicContentExposure.PATH_FREE_COMPLETE_UTF8);
    OntologyCatalogPublisher.requireCurrentPublicSafety(catalog, "");
    OntologyCatalogPublisher.requireCurrentPublicSafety(coverage, "");
    OntologyCatalogPublisher.requireCurrentPublicSafety(admission, "");
    List<ObjectNode> log = handoffRows(store, payloads, OntologyCatalogPublisher.REFINEMENT_FILE,
        OntologyCatalogPublisher.REFINEMENT_TYPE, "ontology-current-business-view-log-" + family);
    List<ObjectNode> maps = handoffRows(store, payloads, OntologyCatalogPublisher.SOURCE_MAP_FILE,
        OntologyCatalogPublisher.SOURCE_MAP_TYPE, "ontology-current-business-view-source-map-" + family);
    Set<String> catalogFields = new HashSet<>(Set.of("schemaVersion", "sourceBasis", "scope", "handoffCheckpoint", "recipeVersion", "derivedView"));
    if (v13) catalogFields.addAll(Set.of("adoptionPlanSha256", "dispositionCounts"));
    if (!fields(catalog).equals(catalogFields)
        || !recipe.equals(required(catalog, "recipeVersion"))
        || !fields(coverage).equals(Set.of("schemaVersion", "catalogSha256", "historicalOutput", "execution", "counts"))
        || !fields(admission).equals(Set.of("schemaVersion", "catalogSha256", "coverageSha256", "admission", "formallyAdmitted", "semanticReviewState"))
        || !canonicalHash(catalog).equals(required(coverage, "catalogSha256"))
        || !coverage.path("catalogSha256").equals(admission.path("catalogSha256"))
        || !canonicalHash(coverage).equals(required(admission, "coverageSha256"))
        || !"WITHHELD".equals(required(admission, "admission"))
        || !admission.path("formallyAdmitted").isBoolean()
        || admission.path("formallyAdmitted").booleanValue()) throw invalid("current view documents");
    ObjectNode execution = object(coverage.path("execution"));
    if (!fields(execution).equals(Set.of("tasks", "modelStarts"))
        || !currentArray(execution, "tasks").isEmpty()
        || !execution.path("modelStarts").isIntegralNumber()
        || execution.path("modelStarts").longValue() != 0) throw invalid("current view execution");
    ObjectNode publicView = object(catalog.path("derivedView"));
    ObjectNode counts = object(coverage.path("counts"));
    if (!fields(counts).equals(Set.of("objects", "relations", "records", "issues")))
      throw invalid("current view counts");
    for (String field : List.of("objects", "relations", "records", "issues")) {
      JsonNode values = "issues".equals(field) ? publicView.path("issues")
          : publicView.path("effectiveCatalog").path(field);
      if (!counts.path(field).isIntegralNumber() || counts.path(field).longValue() != values.size())
        throw invalid("current view count mismatch");
    }
    ModulePublicationReference handoffCheckpoint =
        OntologyPublicationSupport.metadataModuleReference(object(catalog.path("handoffCheckpoint")));
    ObjectNode expectedLogHeader = handoffHeader("ontology-current-business-view-log-" + family, OntologyCatalogPublisher.REFINEMENT_TYPE);
    ObjectNode expectedLog = expectedLogHeader.deepCopy().put("recordKind", "CURRENT_VIEW_BINDING");
    expectedLog.set("handoffCheckpoint", catalog.path("handoffCheckpoint").deepCopy());
    expectedLog.put("recipeVersion", recipe);
    expectedLog.put("catalogSha256", required(coverage, "catalogSha256"));
    ObjectNode capturedPlan = null;
    if (v13) {
      if (log.size() != 2) throw invalid("current view plan log");
      capturedPlan = object(log.get(1).path("adoptionPlan"));
      if (!canonicalHash(capturedPlan).equals(required(catalog, "adoptionPlanSha256"))) throw invalid("current view plan digest");
      expectedLog.set("adoptionPlan", capturedPlan.deepCopy());
    }
    ObjectNode expectedMapHeader = handoffHeader("ontology-current-business-view-source-map-" + family, OntologyCatalogPublisher.SOURCE_MAP_TYPE);
    ObjectNode expectedMap = expectedMapHeader.deepCopy().put("recordKind", "HANDOFF_REFERENCE");
    expectedMap.set("handoffCheckpoint", catalog.path("handoffCheckpoint").deepCopy());
    expectedMap.put("recipeVersion", recipe);
    if (v13) expectedMap.put("adoptionPlanSha256", required(catalog, "adoptionPlanSha256"));
    if (!log.equals(List.of(expectedLogHeader, expectedLog))
        || !maps.equals(List.of(expectedMapHeader, expectedMap))) throw invalid("current view provenance");

    if (v20 && !(v23 ? "scoped-reference-rule-v4" : v22 ? "scoped-reference-rule-v3" : v21 ? "scoped-reference-rule-v2" : "scoped-reference-rule-v1").equals(capturedPlan.path("ruleVersion").asText()))
      throw invalid("scoped producer rule mismatch");
    VerifiedCurrentBusinessView scopedBase = v20 ? reopenCurrentBusinessView(store,
        OntologyPublicationSupport.metadataModuleReference(object(capturedPlan.path("baseViewCheckpoint")))) : null;
    VerifiedSemanticHandoff handoff = scopedBase == null ? reopenSemanticHandoff(store, handoffCheckpoint) : scopedBase.handoff;
    if (scopedBase != null && !handoffCheckpoint.equals(scopedBase.handoffCheckpoint)) throw invalid("scoped handoff mismatch");
    if (!sameCurrentCanonical(catalog.path("sourceBasis"), OntologyPublicationSupport.metadataNode(handoff.sourceBasis()))
        || !sameCurrentCanonical(catalog.path("scope"), handoff.publishedScope())
        || !sameCurrentCanonical(coverage.path("historicalOutput"), OntologyPublicationSupport.metadataNode(handoff.originalOutput()))
        || !handoff.originalOutput().semanticReviewState().equals(required(admission, "semanticReviewState")))
      throw invalid("current view handoff binding");
    Set<ArtifactReference> upstream = new HashSet<>();
    for (ArtifactDescriptor descriptor : handoff.publishedDescriptors())
      upstream.add(new ArtifactReference(descriptor.artifactId(), descriptor.sha256()));
    upstream.add(new ArtifactReference(ArtifactId.parse(handoffCheckpoint.moduleReceiptId().value()),
        handoffCheckpoint.moduleReceiptSha256()));
    if (scopedBase != null) upstream.add(new ArtifactReference(
        ArtifactId.parse(scopedBase.publishedCheckpoint.moduleReceiptId().value()), scopedBase.publishedCheckpoint.moduleReceiptSha256()));
    if (upstream.size() != publication.receipt().upstreamArtifacts().size()
        || !upstream.equals(new HashSet<>(publication.receipt().upstreamArtifacts())))
      throw invalid("current view upstream");
    VerifiedCurrentBusinessView derived = v20 ? deriveScopedReferenceBusinessView(scopedBase, capturedPlan)
        : v19 ? deriveCompatibleReviewedSourceBusinessView(handoff, capturedPlan)
        : v18 ? deriveScopedSourceBusinessView(handoff, capturedPlan)
        : v17 ? deriveIndependentSourceBusinessView(handoff, capturedPlan)
        : v16 ? deriveProtectedCorrespondenceBusinessView(handoff, capturedPlan)
        : v15 ? deriveResolvedSemanticBusinessView(handoff, capturedPlan)
        : v14 ? deriveSemanticCurrentBusinessView(handoff, capturedPlan)
        : v13 ? deriveCurrentBusinessView(handoff, capturedPlan) : deriveCurrentBusinessView(handoff);
    ObjectNode replayedView = derived.derivedView();
    ObjectNode expectedView = v15 ? OntologyCatalogPublisher.publicResolvedSemanticBusinessView(replayedView)
        : v14 ? OntologyCatalogPublisher.publicSemanticCurrentBusinessView(replayedView)
        : v13 ? OntologyCatalogPublisher.publicCurrentBusinessViewV2(replayedView)
        : OntologyCatalogPublisher.publicBusinessView(replayedView);
    if (!sameCurrentCanonical(publicView, expectedView))
      throw invalid("current view replay mismatch");
    if (v13) {
      ObjectNode countsByDisposition = object(catalog.path("dispositionCounts"));
      if (!fields(countsByDisposition).equals(Set.of("APPLY", "DEFER", "REJECT"))) throw invalid("current view decision counts");
      for (String disposition : List.of("APPLY", "DEFER", "REJECT")) {
        int count = 0;
        for (JsonNode row : replayedView.path("dispositions"))
          if ("ADOPTION_DECISION".equals(row.path("kind").asText()) && disposition.equals(row.path("status").asText())) count++;
        if (!countsByDisposition.path(disposition).isIntegralNumber() || countsByDisposition.path(disposition).asInt() != count)
          throw invalid("current view decision count mismatch");
      }
    }
    derived.publishedCheckpoint = checkpoint;
    return derived;
  }

  private static boolean sameCurrentCanonical(JsonNode left, JsonNode right) {
    return left != null && right != null
        && CANONICAL.encodeCanonical(left).equals(CANONICAL.encodeCanonical(right));
  }

  private static void requireHandoffCatalogAddress(ModulePublicationReference reference) {
    if (!(reference.address() instanceof AnalysisStepModuleAddress address)
        || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
        || address.moduleNumber() != 6
        || !"ontology-catalog-publisher".equals(address.moduleKey())) throw invalid("handoff address");
  }

  private static VerifiedCanonicalPayload handoffPayload(
      CanonicalModuleArtifactStore store, Map<String, VerifiedCanonicalPayload> payloads,
      String file, String type, String schema, CanonicalMediaType media, PublicContentExposure exposure) {
    VerifiedCanonicalPayload payload = payloads.get(file);
    if (payload == null || !type.equals(payload.descriptor().artifactType())
        || !schema.equals(payload.descriptor().schemaVersion()) || payload.descriptor().mediaType() != media)
      throw invalid("handoff payload descriptor");
    var policy = store.resolveArtifactPolicy(new ArtifactPolicyKey(type, schema));
    if (policy.publicContentExposure() != exposure || policy.mediaType() != media
        || policy.envelopeKind() != (media == CanonicalMediaType.APPLICATION_JSON
            ? CanonicalEnvelopeKind.STANDALONE_JSON : CanonicalEnvelopeKind.CANONICAL_JSONL)
        || !payload.descriptor().artifactId().value().startsWith(policy.artifactIdPrefix() + ":"))
      throw invalid("handoff policy");
    return payload;
  }

  private static ObjectNode handoffDocument(
      CanonicalModuleArtifactStore store, Map<String, VerifiedCanonicalPayload> payloads,
      String file, String type, String schema) {
    PublicContentExposure exposure = OntologyCatalogPublisher.CATALOG_FILE.equals(file)
        ? PublicContentExposure.METADATA_ONLY : PublicContentExposure.PATH_FREE_COMPLETE_UTF8;
    return handoffDocument(store, payloads, file, type, schema, exposure);
  }

  private static ObjectNode handoffDocument(
      CanonicalModuleArtifactStore store, Map<String, VerifiedCanonicalPayload> payloads,
      String file, String type, String schema, PublicContentExposure exposure) {
    VerifiedCanonicalPayload payload = handoffPayload(store, payloads, file, type, schema,
        CanonicalMediaType.APPLICATION_JSON, exposure);
    ObjectNode document = object(CANONICAL.parseCanonical(payload.canonicalUtf8()));
    if (!schema.equals(required(document, "schemaVersion"))
        || !type.equals(required(document, "artifactType"))
        || !payload.descriptor().artifactId().value().equals(required(document, "artifactId")))
      throw invalid("handoff envelope");
    document.remove(List.of("artifactType", "artifactId"));
    return document;
  }

  private static List<ObjectNode> handoffRows(
      CanonicalModuleArtifactStore store, Map<String, VerifiedCanonicalPayload> payloads,
      String file, String type, String schema) {
    VerifiedCanonicalPayload payload = handoffPayload(store, payloads, file, type, schema,
        CanonicalMediaType.APPLICATION_X_NDJSON, PublicContentExposure.METADATA_ONLY);
    return OntologyPublicationSupport.parseCanonicalJsonl(payload.canonicalUtf8());
  }

  private static ObjectNode handoffHeader(String schema, String type) {
    return com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", schema).put("artifactType", type).put("recordKind", "HEADER");
  }

  private static void validateCurrentProjection(ObjectNode projection, ObjectNode scope, ObjectNode counts) {
    List<String> arrays = List.of("sourceRecords", "candidateRecords", "unadoptedRecords",
        "taskDispositions", "protectedRecords", "protectedDependencies", "archivedFieldRefs", "projectionIssues");
    Set<String> expectedFields = new HashSet<>(arrays);
    expectedFields.add("schemaVersion");
    expectedFields.add("effectiveOverlay");
    if (!fields(projection).equals(expectedFields) || !fields(counts).equals(new HashSet<>(arrays))
        || !"ontology-current-semantic-projection-v1".equals(required(projection, "schemaVersion")))
      throw invalid("handoff projection fields");
    for (String name : arrays) {
      if (!counts.path(name).isIntegralNumber() || counts.path(name).longValue() != currentArray(projection, name).size())
        throw invalid("handoff projection counts");
    }
    Map<String, ObjectNode> sources = new HashMap<>();
    Set<String> identities = new HashSet<>();
    for (JsonNode node : currentArray(projection, "sourceRecords")) {
      ObjectNode row = object(node);
      if (!fields(row).equals(Set.of("recordRef", "record"))) throw invalid("handoff source row");
      ObjectNode record = object(row.path("record"));
      String identity = required(record, "sourceKind") + "\u0000" + required(record, "taskRef");
      ObjectNode identityWire = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
      identityWire.put("sourceKind", required(record, "sourceKind"));
      identityWire.put("taskRef", required(record, "taskRef"));
      if (!("source-record:" + canonicalHash(identityWire)).equals(required(row, "recordRef"))
          || !identities.add(identity) || sources.putIfAbsent(required(row, "recordRef"), record) != null)
        throw invalid("handoff source identity");
    }
    Set<String> used = new HashSet<>();
    for (String name : List.of("candidateRecords", "unadoptedRecords")) {
      Set<String> seen = new HashSet<>();
      for (JsonNode node : currentArray(projection, name)) {
        ObjectNode row = object(node);
        String ref = required(row, "recordRef");
        ObjectNode record = sources.get(ref);
        ObjectNode identity = object(row.path("identity"));
        if (record == null || !seen.add(ref) || row.has("record")
            || !identity.path("taskRef").equals(record.path("taskRef"))
            || !identity.path("sourceKind").equals(record.path("sourceKind"))
            || !identity.path("kind").equals(record.path("kind"))
            || !identity.path("responseFingerprint").equals(record.path("responseFingerprint"))
            || !identity.path("inputFingerprint").equals(record.path("inputFingerprint"))
            || !row.path("recordKeys").equals(record.path("recordKeys"))) throw invalid("handoff candidate reference");
        used.add(ref);
      }
    }
    if (!used.equals(sources.keySet())) throw invalid("handoff unreferenced source");
    Set<String> tasks = new HashSet<>();
    Set<String> scoped = new HashSet<>();
    for (JsonNode task : currentArray(scope, "taskRefs")) {
      if (!task.isTextual() || !scoped.add(task.textValue())) throw invalid("handoff scope tasks");
    }
    for (ObjectNode record : sources.values()) {
      if (!scoped.contains(required(record, "taskRef"))) throw invalid("handoff source outside scope");
    }
    for (JsonNode node : currentArray(projection, "taskDispositions")) {
      ObjectNode disposition = object(node);
      String task = required(disposition, "taskRef");
      if (!scoped.contains(task) || !tasks.add(task) || disposition.has("rawArtifacts")) throw invalid("handoff disposition");
      for (JsonNode value : currentArray(disposition, "candidates")) {
        ObjectNode candidate = object(value);
        if (candidate.has("sourceMaps") || candidate.has("rawParts")
            || !task.equals(required(candidate, "taskRef"))
            || !identities.contains(required(candidate, "sourceKind") + "\u0000" + task))
          throw invalid("handoff disposition candidate");
      }
    }
    Set<String> pointers = new HashSet<>();
    for (JsonNode node : currentArray(projection, "archivedFieldRefs")) {
      ObjectNode archive = object(node);
      if (!fields(archive).equals(Set.of("owner", "pointer", "valueKind"))
          || !"CURRENT_PUBLICATION".equals(required(archive, "owner"))
          || !required(archive, "pointer").startsWith("/")
          || !pointers.add(required(archive, "pointer"))
          || required(archive, "valueKind").isBlank()) throw invalid("handoff archive reference");
    }
    Set<String> dependencyKeys = new HashSet<>();
    for (JsonNode node : currentArray(projection, "protectedDependencies")) {
      if (!dependencyKeys.add(required(object(node), "key"))) throw invalid("handoff dependency identity");
    }
    for (JsonNode node : currentArray(projection, "protectedRecords")) {
      ObjectNode item = object(node);
      ObjectNode evidence = object(item.path("evidence"));
      String kind = required(evidence, "kind");
      String id = required(evidence, "id");
      if (!item.path("conservation").isBoolean()) throw invalid("handoff conservation state");
      if (item.path("conservation").booleanValue()) {
        ObjectNode record = object(item.path("record"));
        if (!kind.equals(required(record, "kind")) || !id.equals(required(record, "key"))
            || !item.path("dependenciesClosed").isBoolean()) throw invalid("handoff protected identity");
        if (item.path("dependenciesClosed").booleanValue()) {
          List<String> refs = new ArrayList<>();
          currentReference(record, "from", refs);
          currentReference(record, "to", refs);
          currentReference(record, "documentRef", refs);
          currentReference(record, "parentRef", refs);
          for (JsonNode connection : record.path("connections")) {
            currentReference(connection, "holderRef", refs);
            currentReference(connection, "targetRef", refs);
          }
          if (!dependencyKeys.containsAll(refs)) throw invalid("handoff protected dependency");
        }
      } else if (item.has("record")) throw invalid("handoff ambiguous protected record");
    }
  }

  /**
   * Reopens the configured parent and prepared source before checking saved answer bytes. The
   * supplied job store comes from the frozen runtime, never from a path in the recipe.
   */
  public static VerifiedBusinessView open(
      Path recipeFile,
      String expectedSha256,
      OntologyCheckpointReader checkpointReader,
      ModulePublicationReference parent,
      PreparedVerifiedSourceTextReader sourceReader,
      SelectedSourceBasis basis,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget,
      PrivateModelJobResultStore jobStore) {
    return open(
        recipeFile,
        expectedSha256,
        checkpointReader,
        parent,
        sourceReader,
        basis,
        scope,
        budget,
        jobStore,
        OntologyUseKind.REFERENCE);
  }

  /** Selects the exact published parent profile; no cross-profile fallback is attempted. */
  public static VerifiedBusinessView open(
      Path recipeFile,
      String expectedSha256,
      OntologyCheckpointReader checkpointReader,
      ModulePublicationReference parent,
      PreparedVerifiedSourceTextReader sourceReader,
      SelectedSourceBasis basis,
      OntologyRefinementInput.Scope scope,
      OntologyRefinementInput.Budget budget,
      PrivateModelJobResultStore jobStore,
      OntologyUseKind parentKind) {
    Objects.requireNonNull(recipeFile);
    Objects.requireNonNull(checkpointReader);
    Objects.requireNonNull(parent);
    Objects.requireNonNull(sourceReader);
    Objects.requireNonNull(basis);
    Objects.requireNonNull(scope);
    Objects.requireNonNull(budget);
    Objects.requireNonNull(jobStore);
    FileReads files = new FileReads();
    byte[] bytes = files.read(recipeFile, "business-view recipe");
    if (!OntologyRefinementImport.sha256(bytes).equals(expectedSha256))
      throw invalid("recipe digest");
    ObjectNode recipe = object(OntologyRefinementImport.parseJson(bytes, "business-view recipe"));
    boolean retainedProfile = "RETAINED_REVIEWED_VIEW".equals(recipe.path("profile").asText());
    Set<String> recipeFields =
        new HashSet<>(
            Set.of(
                "schemaVersion",
                "sourceBasis",
                "parentCheckpoint",
                "scope",
                "priorView",
                "priorPayload",
                "reviewedViewPlan",
                "recordEvidence"));
    if (retainedProfile) {
      recipeFields.add("profile");
      recipeFields.add("retainedEvidence");
    }
    if (!fields(recipe).equals(recipeFields)
        || !"ontology-business-view-import-recipe-v1".equals(recipe.path("schemaVersion").asText())
        || !OntologyPublicationSupport.metadataNode(basis).equals(recipe.path("sourceBasis"))
        || !OntologyPublicationSupport.metadataNode(parent)
            .equals(recipe.path("parentCheckpoint"))) {
      throw invalid("parent or source binding");
    }
    JsonNode scopeNode = recipe.path("scope");
    if (!fields(scopeNode).equals(Set.of("fingerprint", "taskRefs"))
        || !scope.fingerprint().equals(scopeNode.path("fingerprint").asText())
        || !strings(scope.taskRefs()).equals(scopeNode.path("taskRefs")))
      throw invalid("scope binding");
    VerifiedParent checkpoint;
    if (parentKind == OntologyUseKind.COMPUTATION) {
      var computation = checkpointReader.reopenScopedComputation(parent, basis);
      OntologyRefinementInput.readScopedCanonical(
          computation.sourceBasis(),
          computation.checkpoint(),
          computation.evidencePublication(),
          computation.controls(),
          computation.verifiedScopedSelection(),
          computation.publishedOutcomes(),
          scope,
          budget);
      checkpoint =
          new VerifiedParent(
              computation.publishedOutcomes(), List.of(), computation.verifiedScopedSelection());
    } else {
      var catalog = checkpointReader.reopenScopedCatalog(parent, basis);
      if (parentKind != catalog.verifiedScopedSelection().readingKind())
        throw invalid("parent profile mismatch");
      OntologyRefinementInput.readScopedCatalog(catalog, scope, budget);
      checkpoint =
          new VerifiedParent(
              catalog.publishedOutcomes(),
              catalog.verifiedPrerequisites(),
              catalog.verifiedScopedSelection());
    }
    if (basis.kind() != SelectedSourceBasis.Kind.PREPARED_V1 || basis.preparedSource() == null) {
      throw invalid("prepared source required");
    }
    VerifiedSourceTextSet source =
        sourceReader.reopen(
            new VerifiedSourceInventoryReference(basis.preparedSource().publication()));
    if (!source.snapshotId().equals(basis.snapshotId().value())) throw invalid("source snapshot");
    ObjectNode view =
        retainedProfile
            ? object(files.select(recipe.path("priorView"), "prior view"))
            : files.readRef(recipe.path("priorView"), "prior view");
    ObjectNode payload =
        retainedProfile
            ? object(files.select(recipe.path("priorPayload"), "prior payload"))
            : files.readRef(recipe.path("priorPayload"), "prior payload");
    ObjectNode plan =
        retainedProfile
            ? object(files.select(recipe.path("reviewedViewPlan"), "reviewed view plan"))
            : files.readRef(recipe.path("reviewedViewPlan"), "reviewed view plan");
    if (retainedProfile) {
      verifyRetainedReferences(recipe, checkpoint, files, plan);
      ReplaySeed seed =
          deriveRetained(recipe, view, payload, plan, checkpoint, files, source, basis, jobStore);
      return new VerifiedBusinessView(recipe, seed, plan, files.count(), budget);
    }
    if (!"ontology-business-view-baseline-v1".equals(view.path("schemaVersion").asText())
        || !"ontology-reviewed-view-plan-v1".equals(plan.path("schemaVersion").asText())
        || !fields(plan).equals(Set.of("schemaVersion", "operations"))
        || !plan.path("operations").isArray()
        || !view.path("effectiveCatalog").isObject()
        || !view.path("effectiveCatalog").equals(payload.path("effectiveCatalog"))) {
      throw invalid("unsupported baseline or reviewed plan");
    }
    JsonNode entries = recipe.path("recordEvidence");
    if (!entries.isArray() || entries.isEmpty()) throw invalid("record evidence required");
    if (!plan.path("operations").isEmpty()) {
      ArrayNode reviews = verifyFiniteReviews(recipe, view, plan, checkpoint, files);
      ObjectNode seed = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
      seed.set("baseline", view.path("effectiveCatalog").deepCopy());
      seed.set("reviews", reviews);
      return new VerifiedBusinessView(recipe, new ReplaySeed("FINITE", seed), plan, files.count(), budget);
    }
    Map<String, JsonNode> records = new HashMap<>();
    for (JsonNode item : entries) {
      String id = required(item, "id");
      if (records.putIfAbsent(id, verifyEntry(item, source, checkpoint, jobStore, files)) != null) {
        throw invalid("duplicate record identity");
      }
    }
    JsonNode catalog = view.path("effectiveCatalog");
    if (catalog.size() != 1 || !catalog.path("records").isArray())
      throw invalid("baseline records");
    for (JsonNode record : catalog.path("records")) {
      JsonNode original = records.remove(record.path("id").asText());
      if (original == null || !sameClaim(record, original))
        throw invalid("unproven baseline claim");
    }
    if (!records.isEmpty()) throw invalid("unmapped evidence");
    ObjectNode seed = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    seed.set("baseline", view.path("effectiveCatalog").deepCopy());
    return new VerifiedBusinessView(recipe, new ReplaySeed("BASELINE", seed), plan, files.count(), budget);
  }

  private static JsonNode verifyEntry(
      JsonNode entry,
      VerifiedSourceTextSet source,
      VerifiedParent checkpoint,
      PrivateModelJobResultStore jobStore,
      FileReads files) {
    if (!fields(entry)
        .equals(
            Set.of(
                "kind",
                "id",
                "request",
                "response",
                "sourceMap",
                "schemaSha256",
                "recordPointer",
                "originalKey",
                "normalizedKey",
                "projectionPointer",
                "rawRecord",
                "facet",
                "witnesses",
                "modelJobResult"))) throw invalid("record evidence fields");
    String id = required(entry, "id");
    String kind = required(entry, "kind");
    ObjectNode request = files.readRef(entry.path("request"), "request");
    ObjectNode response = files.readRef(entry.path("response"), "response");
    ObjectNode sourceMap = files.readRef(entry.path("sourceMap"), "source map");
    ObjectNode rawContainer = files.readRef(entry.path("rawRecord"), "raw record");
    ObjectNode facetContainer = files.readRef(entry.path("facet"), "facet");
    String pointer = required(entry, "recordPointer");
    JsonNode original = response.at(pointer);
    if (!original.isObject()
        || !required(entry, "originalKey").equals(original.path("key").asText())
        || !id.equals(required(entry, "normalizedKey"))
        || !rawContainer.at(required(entry.path("rawRecord"), "pointer")).equals(original)) {
      throw invalid("raw answer pointer");
    }
    JsonNode facet = facetContainer.at(required(entry.path("facet"), "pointer"));
    if (!kind.equals(facet.path("kind").asText()) || !id.equals(facet.path("recordRef").asText())) {
      throw invalid("facet identity");
    }
    JsonNode schema = request.path("schema");
    if (!schema.isObject()
        || hasExternalSchemaReference(schema)
        || !OntologyRefinementImport.sha256(CANONICAL.encodeCanonical(schema).copyToByteArray())
            .equals(required(entry, "schemaSha256"))
        || !SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(schema)
            .validate(response)
            .isEmpty()) throw invalid("response schema");
    JsonNode link = entry.path("modelJobResult");
    if (!fields(link)
            .equals(
                Set.of(
                    "sourceKind",
                    "runId",
                    "phase",
                    "jobKey",
                    "outcomeSha256",
                    "rawSha256",
                    "requestFingerprint",
                    "responsePointer"))
        || !"PRIVATE_MODEL_JOB".equals(link.path("sourceKind").asText())
        || !jobStore.phase().equals(required(link, "phase"))) throw invalid("job link");
    AnalysisRunId run = AnalysisRunId.parse(required(link, "runId"));
    String jobKey = required(link, "jobKey");
    ObjectNode outcome =
        jobStore.readOntologyOutcome(run, jobKey).orElseThrow(() -> invalid("outcome missing"));
    StructuredModelRawCapture capture =
        jobStore.readOntologyRaw(run, jobKey).orElseThrow(() -> invalid("raw missing"));
    if (capture.status() != StructuredModelRawCapture.Status.COMPLETE
        || !OntologyRefinementImport.sha256(capture.capturedUtf8().copyToByteArray())
            .equals(required(link, "rawSha256"))
        || !OntologyRefinementImport.sha256(CANONICAL.encodeCanonical(outcome).copyToByteArray())
            .equals(required(link, "outcomeSha256"))
        || !required(link, "requestFingerprint")
            .equals(outcome.path("metadata").path("inputFingerprint").asText())
        || !jobKey.equals(outcome.path("taskKey").asText())
        || !outcome.path("metadata").path("structureValid").asBoolean(false)
        || !pointer.equals(required(link, "responsePointer"))
        || !response.equals(outcome.path("response"))
        || !response.equals(
            OntologyRefinementImport.parseJson(
                capture.capturedUtf8().copyToByteArray(), "saved raw"))
        || !original.equals(outcome.path("response").at(required(link, "responsePointer")))
        || !request.path("taskId").equals(outcome.path("request").path("taskId"))
        || !request.path("input").equals(decode(outcome.path("request").path("inputBase64")))
        || !schema.equals(decode(outcome.path("request").path("schemaBase64")))) {
      throw invalid("saved job mismatch");
    }
    verifySources(request, sourceMap, entry.path("witnesses"), source, checkpoint);
    String[] parts = pointer.split("/", -1);
    if (parts.length != 5
        || !parts[0].isEmpty()
        || !"objects".equals(parts[1])
        || !index(parts[2])
        || !"properties".equals(parts[3])
        || !index(parts[4])) {
      throw invalid("unsupported raw record pointer");
    }
    String owner = response.at("/objects/" + parts[2]).path("key").asText();
    if (owner.isBlank()) throw invalid("raw owner missing");
    ObjectNode result = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    result.put("kind", kind).put("owner", owner);
    result.set("original", original.deepCopy());
    return result;
  }

  private static void verifySources(
      ObjectNode request,
      ObjectNode map,
      JsonNode witnesses,
      VerifiedSourceTextSet source,
      VerifiedParent checkpoint) {
    if (!"business-view-experiment-v1".equals(map.path("schemaVersion").asText())
        || !map.path("sources").isObject()
        || !map.path("useTaskMapping").isObject()
        || !map.path("originReceipts").isArray()
        || !map.path("originReceipts").isEmpty()
        || !witnesses.isArray()
        || witnesses.isEmpty()) throw invalid("source map profile");
    Map<String, String> sent = new HashMap<>();
    for (JsonNode block : request.path("input").path("sources")) {
      String key = required(block, "sourceKey");
      String text = required(block, "text");
      JsonNode mapped = map.path("sources").path(key);
      boolean linked = false;
      for (JsonNode origin : mapped.path("origins")) {
        for (JsonNode address : origin.path("addresses")) {
          String task = address.path("taskRef").asText();
          OntologyUsePublishedOutcome parentOutcome = parentTask(checkpoint, task);
          String sourceMapPath = address.path("sourceMapPath").asText();
          if (parentOutcome != null
              && !sourceMapPath.isBlank()
              && map.path("useTaskMapping").path(task).isArray()
              && origin.path("textSha256").asText().equals(mapped.path("textSha256").asText())) {
            Path parentMap =
                OntologyRefinementImport.metadataPath(sourceMapPath, "parent source map");
            byte[] parentBytes =
                OntologyRefinementImport.readRegularFile(parentMap, "parent source map");
            JsonNode actualParentMap =
                OntologyRefinementImport.parseJson(parentBytes, "parent source map");
            if (actualParentMap.equals(parentOutcome.sourceMap())) linked = true;
          }
        }
      }
      if (!linked) throw invalid("source origin not bound to parent");
      byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
      if (!OntologyRefinementImport.sha256(bytes).equals(mapped.path("textSha256").asText())
          || mapped.path("utf8Bytes").asLong(-1) != bytes.length
          || sent.putIfAbsent(key, text) != null) throw invalid("sent source mismatch");
    }
    if (sent.isEmpty()) throw invalid("sent source missing");
    for (JsonNode witness : witnesses) {
      String path = required(witness, "sourceRelativePath");
      VerifiedSourceTextDocument document =
          source.documents().stream()
              .filter(d -> d.path().equals(path))
              .findFirst()
              .orElseThrow(() -> invalid("witness source missing"));
      if (!document.sha256().value().equals(required(witness, "fileSHA")))
        throw invalid("witness file digest");
      String full = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      String range =
          lineRange(full, witness.path("startLine").asInt(), witness.path("endLine").asInt());
      if (!OntologyRefinementImport.sha256(range.getBytes(StandardCharsets.UTF_8))
              .equals(required(witness, "textSHA"))
          || sent.values().stream().noneMatch(range::contains)) throw invalid("witness range");
    }
    // This initial private-job profile accepts no historical derived origins. A later profile must
    // authenticate the explicitly used historical receipts before it can be opened.
    if (checkpoint.selection() == null) throw invalid("parent scope missing");
  }

  private static String lineRange(String text, int start, int end) {
    if (start < 1 || end < start) throw invalid("witness lines");
    int line = 1, begin = 0, finish = -1;
    for (int i = 0; i < text.length(); i++) {
      if (text.charAt(i) == '\n') {
        if (line == end) {
          finish = i + 1;
          break;
        }
        line++;
        if (line == start) begin = i + 1;
      }
    }
    if (finish < 0 && line == end) finish = text.length();
    if (finish < 0 || line < start) throw invalid("witness lines out of bounds");
    return text.substring(begin, finish);
  }

  private static boolean sameClaim(JsonNode record, JsonNode evidence) {
    if (!record.isObject()
        || record.size() != 5
        || !record.has("id")
        || !record.has("kind")
        || !record.has("name")
        || !record.has("meaning")
        || !record.has("owners")) return false;
    JsonNode raw = evidence.path("original");
    if (!raw.isObject()
        || raw.size() != 4
        || !raw.has("key")
        || !raw.has("kind")
        || !raw.has("meaning")
        || !(raw.has("businessName") ^ raw.has("name"))) return false;
    String name =
        raw.has("businessName") ? raw.path("businessName").asText() : raw.path("name").asText();
    return evidence.path("kind").equals(record.path("kind"))
        && raw.path("kind").equals(record.path("kind"))
        && name.equals(record.path("name").asText())
        && raw.path("meaning").equals(record.path("meaning"))
        && record.path("owners").isArray()
        && record.path("owners").size() == 1
        && evidence.path("owner").equals(record.path("owners").get(0));
  }

  private record VerifiedParent(
      List<OntologyUsePublishedOutcome> publishedOutcomes,
      List<OntologyScopedCatalogCheckpoint.VerifiedPrerequisite> prerequisites,
      OntologyVerifiedScopedSelection selection) {}

  private static OntologyUsePublishedOutcome parentTask(VerifiedParent checkpoint, String task) {
    if (task.isBlank()) return null;
    OntologyUsePublishedOutcome match = null;
    for (OntologyUsePublishedOutcome outcome : checkpoint.publishedOutcomes()) {
      if (task.equals(outcome.taskRef())) match = outcome;
    }
    for (var prior : checkpoint.prerequisites()) {
      for (OntologyUsePublishedOutcome outcome : prior.publishedOutcomes()) {
        if (task.equals(outcome.taskRef())) {
          if (match != null) return null;
          match = outcome;
        }
      }
    }
    return match;
  }

  private static boolean index(String value) {
    if (value.isEmpty() || (value.length() > 1 && value.charAt(0) == '0')) return false;
    for (int i = 0; i < value.length(); i++)
      if (value.charAt(i) < '0' || value.charAt(i) > '9') return false;
    return true;
  }

  private static boolean hasExternalSchemaReference(JsonNode node) {
    if (node.isObject()) {
      var fields = node.fields();
      while (fields.hasNext()) {
        var field = fields.next();
        if (("$ref".equals(field.getKey()) || "$dynamicRef".equals(field.getKey()))
            && (!field.getValue().isTextual() || !field.getValue().asText().startsWith("#")))
          return true;
        if (hasExternalSchemaReference(field.getValue())) return true;
      }
    } else if (node.isArray()) {
      for (JsonNode item : node) if (hasExternalSchemaReference(item)) return true;
    }
    return false;
  }

  private static final class FileReads {
    private final Map<Path, byte[]> bytes = new HashMap<>();
    private final Map<Path, JsonNode> parsed = new HashMap<>();
    private final Map<Path, String> digests = new HashMap<>();
    private final Map<Path, ObjectNode> sourceMaps = new HashMap<>();
    private final Set<Path> streamed = new HashSet<>();

    byte[] read(Path path, String label) {
      Path key = path.toAbsolutePath().normalize();
      return bytes.computeIfAbsent(
          key, ignored -> OntologyRefinementImport.readRegularFile(key, label));
    }

    ObjectNode readRef(JsonNode ref, String label) {
      Set<String> expected =
          ("raw record".equals(label)
                  || "facet".equals(label)
                  || "original record".equals(label)
                  || "review record".equals(label)
                  || "formula evidence".equals(label))
              ? Set.of("path", "sha256", "pointer")
              : Set.of("path", "sha256");
      if (!fields(ref).equals(expected)) throw invalid(label + " fields");
      Path path =
          OntologyRefinementImport.metadataPath(required(ref, "path"), label)
              .toAbsolutePath()
              .normalize();
      byte[] content = read(path, label);
      String digest =
          digests.computeIfAbsent(path, ignored -> OntologyRefinementImport.sha256(content));
      if (!digest.equals(required(ref, "sha256"))) throw invalid(label + " digest");
      return object(
          parsed.computeIfAbsent(
              path, ignored -> OntologyRefinementImport.parseJson(content, label)));
    }

    JsonNode select(JsonNode ref, String label) {
      if (!fields(ref).equals(Set.of("path", "sha256", "pointer")))
        throw invalid(label + " fields");
      Path path =
          OntologyRefinementImport.metadataPath(required(ref, "path"), label)
              .toAbsolutePath()
              .normalize();
      byte[] content = read(path, label);
      String digest =
          digests.computeIfAbsent(path, ignored -> OntologyRefinementImport.sha256(content));
      if (!digest.equals(required(ref, "sha256")) || !ref.path("pointer").isTextual())
        throw invalid(label + " digest or pointer");
      JsonNode root =
          parsed.computeIfAbsent(
              path, ignored -> OntologyRefinementImport.parseJson(content, label));
      JsonNode value;
      try {
        value = root.at(ref.path("pointer").asText());
      } catch (IllegalArgumentException ex) {
        throw invalid(label + " pointer");
      }
      if (value.isMissingNode()) throw invalid(label + " pointer");
      return value;
    }

    ObjectNode historicalSourceMap(JsonNode ref) {
      if (!fields(ref).equals(Set.of("path", "sha256", "pointer"))
          || !"".equals(ref.path("pointer").asText())) {
        throw invalid("historical source map reference");
      }
      Path path =
          OntologyRefinementImport.metadataPath(required(ref, "path"), "historical source map")
              .toAbsolutePath()
              .normalize();
      ObjectNode cached = sourceMaps.get(path);
      if (cached != null) {
        if (!required(ref, "sha256").equals(digests.get(path)))
          throw invalid("historical source map digest");
        return cached;
      }
      try {
        if (!java.nio.file.Files.isRegularFile(path, java.nio.file.LinkOption.NOFOLLOW_LINKS)
            || java.nio.file.Files.isSymbolicLink(path))
          throw invalid("historical source map file");
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        var factory =
            com.fasterxml.jackson.core.JsonFactory.builder()
                .enable(com.fasterxml.jackson.core.StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .build();
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper(factory);
        ObjectNode result = mapper.createObjectNode();
        boolean discoverySources = false;
        try (var input =
                new java.security.DigestInputStream(
                    java.nio.file.Files.newInputStream(path), digest);
            var parser = factory.createParser(input)) {
          if (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.START_OBJECT)
            throw invalid("historical source map object");
          while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
            if (parser.currentToken() != com.fasterxml.jackson.core.JsonToken.FIELD_NAME)
              throw invalid("historical source map field");
            String name = parser.currentName();
            parser.nextToken();
            if ("sources".equals(name)) {
              if (parser.currentToken() == com.fasterxml.jackson.core.JsonToken.START_ARRAY) {
                discoverySources = true;
                ArrayNode sources = result.putArray("sources");
                while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_ARRAY) {
                  if (parser.currentToken() != com.fasterxml.jackson.core.JsonToken.START_OBJECT)
                    throw invalid("historical discovery source shape");
                  ObjectNode source = sources.addObject();
                  while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
                    String field = parser.currentName();
                    parser.nextToken();
                    if ("sourceKey".equals(field) || "textSha256".equals(field))
                      source.set(field, mapper.readTree(parser));
                    else parser.skipChildren();
                  }
                }
                continue;
              }
              if (parser.currentToken() != com.fasterxml.jackson.core.JsonToken.START_OBJECT)
                throw invalid("historical sources shape");
              ObjectNode sources = result.putObject("sources");
              while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
                String key = parser.currentName();
                parser.nextToken();
                if (parser.currentToken() != com.fasterxml.jackson.core.JsonToken.START_OBJECT)
                  throw invalid("historical source shape");
                ObjectNode source = sources.putObject(key);
                while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
                  String field = parser.currentName();
                  parser.nextToken();
                  if ("textSha256".equals(field) || "utf8Bytes".equals(field))
                    source.set(field, mapper.readTree(parser));
                  else if ("origins".equals(field)) {
                    if (parser.currentToken() != com.fasterxml.jackson.core.JsonToken.START_ARRAY)
                      throw invalid("historical origins shape");
                    ArrayNode compact = source.putArray("origins");
                    while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_ARRAY) {
                      if (parser.currentToken()
                          != com.fasterxml.jackson.core.JsonToken.START_OBJECT)
                        throw invalid("historical origin shape");
                      ObjectNode origin = compact.addObject();
                      while (parser.nextToken()
                          != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
                        String originField = parser.currentName();
                        parser.nextToken();
                        if (Set.of("taskKey", "sourceKey", "textSha256").contains(originField))
                          origin.set(originField, mapper.readTree(parser));
                        else parser.skipChildren();
                      }
                    }
                  } else parser.skipChildren();
                }
              }
            } else if (Set.of(
                    "schemaVersion",
                    "taskKey",
                    "originReceipts",
                    "parentScope",
                    "sourceMapPath",
                    "sourceConservation",
                    "sourceSelection",
                    "sourceSelectionReceiptPath",
                    "supplementInputPath",
                    "supplementInputSha256",
                    "supplementSourceMapPath")
                .contains(name)) {
              result.set(name, mapper.readTree(parser));
            } else parser.skipChildren();
          }
          if (parser.nextToken() != null) throw invalid("historical source map trailing data");
        }
        if (discoverySources
            && !"business-view-person-discovery-v1".equals(result.path("schemaVersion").asText()))
          throw invalid("historical discovery source profile");
        String actual = java.util.HexFormat.of().formatHex(digest.digest());
        if (!actual.equals(required(ref, "sha256"))) throw invalid("historical source map digest");
        streamed.add(path);
        digests.put(path, actual);
        sourceMaps.put(path, result);
        return result;
      } catch (java.io.IOException | java.security.NoSuchAlgorithmException ex) {
        throw invalid("historical source map cannot be verified");
      }
    }

    int count() {
      Set<Path> paths = new HashSet<>(bytes.keySet());
      paths.addAll(streamed);
      return paths.size();
    }
  }

  private static void verifyRetainedReferences(
      ObjectNode recipe, VerifiedParent parent, FileReads files, ObjectNode plan) {
    JsonNode retained = recipe.path("retainedEvidence");
    if (!fields(retained)
        .equals(
            Set.of(
                "run4OriginalReviewedRecords",
                "sourceWitnesses",
                "relationGroups",
                "contentGroup",
                "recordDispositions",
                "literalSavedInputs",
                "completeStateIndex",
                "ownerBindings",
                "meaningDispositions",
                "operations",
                "typeViewDecisions",
                "auxiliaryEvidence"))) {
      throw invalid("retained profile fields");
    }
    for (String key :
        List.of(
            "run4OriginalReviewedRecords",
            "sourceWitnesses",
            "relationGroups",
            "contentGroup",
            "recordDispositions",
            "literalSavedInputs",
            "completeStateIndex")) {
      files.select(retained.path(key), "retained " + key);
    }
    if (!files.select(retained.path("operations"), "retained operations").equals(plan))
      throw invalid("retained operations binding");
    for (String key : List.of("ownerBindings", "meaningDispositions")) {
      if (!retained.path(key).isArray()) throw invalid("retained decisions");
      for (JsonNode ref : retained.path(key)) files.select(ref, "retained " + key);
    }
    if (!retained.path("typeViewDecisions").isObject()
        || !retained.path("auxiliaryEvidence").isArray()) {
      throw invalid("retained auxiliary evidence");
    }
    retained
        .path("typeViewDecisions")
        .elements()
        .forEachRemaining(ref -> files.select(ref, "retained type decision"));
    Set<String> seen = new HashSet<>();
    for (JsonNode entry : retained.path("auxiliaryEvidence")) {
      if (!fields(entry).equals(Set.of("role", "taskKey", "ref")))
        throw invalid("auxiliary fields");
      String role = required(entry, "role"), task = required(entry, "taskKey");
      if (!Set.of(
                  "ONTOLOGY_OUTCOME",
                  "ONTOLOGY_RAW",
                  "SENT_REQUEST",
                  "RESPONSE",
                  "SOURCE_MAP",
                  "REVIEW_DECISION",
                  "MODEL_TERMINAL_RECEIPT",
                  "MODEL_SCHEMA",
                  "MODEL_STARTED_RECEIPT",
                  "MODEL_CHECKS",
                  "SOURCE_SELECTION_RECEIPT",
                  "SOURCE_SUPPLEMENT_INPUT")
              .contains(role)
          || !seen.add(role + "\u0000" + task)) throw invalid("auxiliary identity");
      boolean historicalMap =
          "SOURCE_MAP".equals(role)
              && !"FINITE_SOURCE_REVIEW"
                  .equals(recipe.path("recordEvidence").path(0).path("sourceKind").asText());
      JsonNode selected =
          historicalMap
              ? files.historicalSourceMap(entry.path("ref"))
              : files.select(entry.path("ref"), "retained auxiliary");
      if ("SOURCE_MAP".equals(role) && !historicalMap) {
        OntologyUsePublishedOutcome outcome = parentTask(parent, task);
        if (outcome != null && !selected.equals(outcome.sourceMap()))
          throw invalid("parent source map mismatch");
      }
    }
  }

  private static ReplaySeed deriveRetained(
      ObjectNode recipe,
      ObjectNode view,
      ObjectNode payload,
      ObjectNode plan,
      VerifiedParent parent,
      FileReads files,
      VerifiedSourceTextSet source,
      SelectedSourceBasis basis,
      PrivateModelJobResultStore jobStore) {
    if (!fields(plan).equals(Set.of("schemaVersion", "operations"))
        || !"ontology-reviewed-view-plan-v1".equals(plan.path("schemaVersion").asText())
        || !plan.path("operations").isArray()
        || !payload.path("data").isObject()
        || !view.path("objects").isArray()
        || !view.path("relations").isArray()
        || !view.path("records").isArray()
        || !view.path("scopes").isArray()
        || !view.path("scenarios").isArray()) throw invalid("retained baseline shape");
    JsonNode retained = recipe.path("retainedEvidence");
    ArrayNode bindings =
        retainedSelections(retained.path("ownerBindings"), files, "retained owner decision");
    ArrayNode meanings =
        retainedSelections(
            retained.path("meaningDispositions"), files, "retained meaning decision");
    verifyRetainedOperations(plan.path("operations"), bindings.size(), meanings.size());
    JsonNode entries = recipe.path("recordEvidence");
    if (!entries.isArray() || entries.isEmpty()) throw invalid("retained record evidence");
    boolean finiteOnly = true;
    for (JsonNode entry : entries)
      if (!"FINITE_SOURCE_REVIEW".equals(entry.path("sourceKind").asText())) finiteOnly = false;
    if (!finiteOnly)
      return deriveHistoricalRetained(
          recipe, view, payload, plan, files, source, basis, jobStore, bindings, meanings);
    Set<String> matchedMeaningPointers = new HashSet<>();
    for (int i = 0; i < meanings.size(); i++) {
      JsonNode decision = meanings.get(i);
      String rawPointer = required(decision, "rawPointer");
      if (!matchedMeaningPointers.add(rawPointer))
        throw invalid("duplicate retained meaning target");
      if (!rawPointer.endsWith("/meaning")) throw invalid("retained meaning target");
      String recordPointer = rawPointer.substring(0, rawPointer.length() - "/meaning".length());
      JsonNode matching = null;
      for (JsonNode entry : entries)
        if (recordPointer.equals(entry.path("recordPointer").asText())) {
          if (matching != null) throw invalid("duplicate retained source review");
          matching = entry;
        }
      if (matching == null
          || !"metrics".equals(matching.path("kind").asText())
          || !recordPointer.equals(matching.path("projectionPointer").asText())
          || !parent.selection().finalTaskRefs().contains(required(matching, "taskRef"))
          || !retained.path("meaningDispositions").get(i).equals(matching.path("reviewRecord"))
          || !recordPointer.equals(matching.path("originalRecord").path("pointer").asText())
          || !matching
              .path("responseFingerprint")
              .equals(matching.path("originalRecord").path("sha256"))) {
        throw invalid("retained source review binding");
      }
      JsonNode original = files.select(matching.path("originalRecord"), "retained original record");
      if (!original.isObject()
          || !required(matching, "id").equals(original.path("key").asText())
          || !original.equals(payload.at(recordPointer))
          || !original.path("meaning").equals(decision.path("before"))
          || !original.path("formula").equals(decision.path("formula"))
          || !"SUBTRACTION_EXPLANATION_HAS_DIVISION_BOUNDARY".equals(decision.path("kind").asText())
          || !"APPROVED_NAMED_CONFLICT_ISOLATION_NOT_FORMULA_ACCEPTANCE"
              .equals(decision.path("authority").asText())) {
        throw invalid("retained source review preimage");
      }
    }
    ObjectNode types = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    retained
        .path("typeViewDecisions")
        .fields()
        .forEachRemaining(
            e ->
                types.set(
                    e.getKey(), files.select(e.getValue(), "retained type decision").deepCopy()));
    var context =
        new OntologyRetainedViewProjection.VerifiedRetainedViewContext(
            view,
            payload,
            object(files.select(retained.path("relationGroups"), "retained relations")),
            object(files.select(retained.path("contentGroup"), "retained content")),
            object(files.select(retained.path("recordDispositions"), "retained dispositions")),
            object(files.select(retained.path("literalSavedInputs"), "retained literal inputs")),
            bindings,
            meanings,
            (ArrayNode) plan.path("operations"),
            types);
    return retainedReplaySeed("RETAINED", context, null);
  }

  private static ReplaySeed deriveHistoricalRetained(
      ObjectNode recipe,
      ObjectNode view,
      ObjectNode payload,
      ObjectNode plan,
      FileReads files,
      VerifiedSourceTextSet source,
      SelectedSourceBasis basis,
      PrivateModelJobResultStore jobStore,
      ArrayNode bindings,
      ArrayNode meanings) {
    JsonNode retained = recipe.path("retainedEvidence");
    ObjectNode run4 =
        object(files.select(retained.path("run4OriginalReviewedRecords"), "run4 review"));
    ObjectNode witnessDocument =
        object(files.select(retained.path("sourceWitnesses"), "source witnesses"));
    ObjectNode witnessBasis = object(witnessDocument.path("sourceBasis"));
    if (!source.snapshotId().equals(witnessBasis.path("sourceVersionId").asText())
        || !source.snapshotId().equals(basis.snapshotId().value())
        || !witnessDocument.path("witnesses").isArray()) {
      throw invalid("retained frozen source identity");
    }
    Map<String, ObjectNode> witnesses = new HashMap<>();
    for (JsonNode value : witnessDocument.path("witnesses")) {
      ObjectNode witness = object(value);
      if (witnesses.putIfAbsent(required(witness, "key"), witness) != null)
        throw invalid("duplicate witness");
    }
    Map<String, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument> documents =
        new HashMap<>();
    for (var document : source.documents())
      if (documents.putIfAbsent(document.path(), document) != null)
        throw invalid("duplicate source document");
    Map<String, JsonNode> auxiliary = new HashMap<>();
    for (JsonNode item : retained.path("auxiliaryEvidence")) {
      String key = required(item, "role") + "\u0000" + required(item, "taskKey");
      if (auxiliary.putIfAbsent(key, item.path("ref")) != null)
        throw invalid("duplicate auxiliary input");
    }
    Map<String, Boolean> verifiedWitnesses = new HashMap<>();
    Map<String, JsonNode> verifiedJobs = new HashMap<>();
    Map<String, JsonNode> verifiedMaps = new HashMap<>();
    Set<String> verifiedSourceTasks = new HashSet<>();
    Map<String, ObjectNode> historicalRequests = new HashMap<>(),
        historicalResponses = new HashMap<>();
    Map<String, JsonNode> historicalRequestRefs = new HashMap<>();
    ArrayNode capturedRecords = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    Set<String> identities = new HashSet<>();
    for (JsonNode entry : recipe.path("recordEvidence")) {
      if (!fields(entry)
          .equals(
              Set.of(
                  "id",
                  "kind",
                  "request",
                  "response",
                  "sourceMap",
                  "recordPointer",
                  "originalKey",
                  "normalizedKey",
                  "run4Pointer",
                  "facetPointer",
                  "witnessKeys",
                  "originReceipts"))) {
        throw invalid("retained historical record fields");
      }
      String id = required(entry, "id"), kind = required(entry, "kind");
      if (!identities.add(kind + "\u0000" + id))
        throw invalid("duplicate retained historical identity");
      JsonNode raw = run4.at(required(entry, "run4Pointer"));
      JsonNode facet = run4.at(required(entry, "facetPointer"));
      JsonNode provenance = run4.path("provenanceByRef").path(id);
      if (!(raw instanceof ObjectNode rawObject)
          || !(facet instanceof ObjectNode facetObject)
          || !(provenance instanceof ObjectNode provenanceObject)
          || !id.equals(raw.path("key").asText())
          || !id.equals(facet.path("recordRef").asText())
          || !kind.equals(facet.path("kind").asText())
          || !entry.path("recordPointer").equals(provenance.path("recordPointer"))
          || !entry.path("originalKey").equals(provenance.path("originalKey"))
          || !entry.path("normalizedKey").equals(provenance.path("normalizedKey"))) {
        throw invalid("retained normalized record binding");
      }
      ObjectNode request = object(files.select(entry.path("request"), "historical request"));
      ObjectNode response = object(files.select(entry.path("response"), "historical response"));
      ObjectNode sourceMap = files.historicalSourceMap(entry.path("sourceMap"));
      String task = required(request, "taskId");
      if (!task.equals(provenance.path("buildTask").asText()))
        throw invalid("historical task identity");
      boolean packed =
          "business-view-readable-packing-v1"
              .equals(request.path("input").path("packingVersion").asText());
      boolean eligibleSource =
          packed
              && "business-view-experiment-v1".equals(sourceMap.path("schemaVersion").asText())
              && sourceMap.path("taskKey").equals(provenance.path("scopeKey"));
      ObjectNode effectiveMap = sourceMap;
      if (packed && !eligibleSource && sourceMap.path("parentScope").isTextual()) {
        JsonNode parentRef = auxiliary.get("SOURCE_MAP\u0000" + task);
        if (parentRef != null
            && sameDeclaredPath(sourceMap.path("sourceMapPath"), parentRef.path("path"))) {
          ObjectNode reopenedParent = files.historicalSourceMap(parentRef);
          if ("business-view-experiment-v1".equals(reopenedParent.path("schemaVersion").asText())
              && sourceMap.path("parentScope").equals(reopenedParent.path("taskKey"))
              && verifyHistoricalSelection(
                  sourceMap, request, task, auxiliary, files, reopenedParent)) {
            effectiveMap = reopenedParent;
            eligibleSource = true;
          }
        }
      }
      JsonNode original = response.at(required(entry, "recordPointer"));
      boolean originalKeyMatched =
          original.isObject() && entry.path("originalKey").equals(original.path("key"));
      // The saved provenance can itself contain a stale pre-review pointer. Its exact pointer is
      // bound above to run4; retain the complete state but never use it as an eligible alias.
      if (!originalKeyMatched) eligibleSource = false;
      JsonNode priorResponse = verifiedJobs.get(task);
      if (priorResponse == null) {
        verifyHistoricalBuild(task, request, response, entry.path("request"), auxiliary, files);
        verifiedJobs.put(task, entry.path("response").deepCopy());
        historicalRequests.put(task, request);
        historicalResponses.put(task, response);
        historicalRequestRefs.put(task, entry.path("request").deepCopy());
      } else if (!priorResponse.equals(entry.path("response"))
          || !historicalRequestRefs.get(task).equals(entry.path("request")))
        throw invalid("historical task response collision");
      JsonNode parentMapRef = auxiliary.get("SOURCE_MAP\u0000" + task);
      String mapKey =
          effectiveMap == sourceMap
              ? required(entry.path("sourceMap"), "path")
              : required(parentMapRef, "path");
      JsonNode priorOrigins = verifiedMaps.get(mapKey);
      if (priorOrigins == null) {
        if (eligibleSource)
          verifyHistoricalSourceMap(request, effectiveMap, entry.path("originReceipts"), files);
        else if (!entry.path("originReceipts").isArray())
          throw invalid("held historical source map references");
        verifiedMaps.put(mapKey, entry.path("originReceipts").deepCopy());
      } else if (!priorOrigins.equals(entry.path("originReceipts")))
        throw invalid("historical source map collision");
      else if (eligibleSource && !verifiedSourceTasks.contains(task))
        verifySentHistoricalSources(request, effectiveMap);
      if (eligibleSource) verifiedSourceTasks.add(task);
      Set<String> declared = new java.util.LinkedHashSet<>();
      if (!entry.path("witnessKeys").isArray()) throw invalid("historical witness keys");
      for (JsonNode key : entry.path("witnessKeys"))
        if (!key.isTextual() || !declared.add(key.asText()))
          throw invalid("historical witness identity");
      Set<String> used = new java.util.LinkedHashSet<>();
      collectFacetWitnessKeys(facet.path("card"), used);
      if (!declared.equals(used)) throw invalid("historical witness mapping");
      List<ObjectNode> verified = new ArrayList<>();
      for (String key : declared) {
        ObjectNode witness = witnesses.get(key);
        if (witness == null) throw invalid("historical witness missing");
        if (!verifiedWitnesses.containsKey(key)) {
          verifyHistoricalWitness(witness, documents);
          verifiedWitnesses.put(key, true);
        }
        verified.add(witness);
      }
      ObjectNode provenanceCopy = provenanceObject.deepCopy();
      provenanceCopy.put("responseFingerprint", required(entry.path("response"), "sha256"));
      String mappingStatus =
          eligibleSource
              ? null
              : originalKeyMatched
                  ? "HELD_UNSUPPORTED_HISTORICAL_PROFILE"
                  : "HELD_ORIGINAL_KEY_MISMATCH";
      var verifiedRecord =
          new OntologyBusinessViewDerivation.VerifiedRecord(
              kind,
              id,
              rawObject,
              facetObject,
              witnessBasis,
              provenanceCopy,
              verified,
              eligibleSource ? new OntologyBusinessViewDerivation.VerifiedState(rawObject) : null,
              mappingStatus);
      ObjectNode captured = capturedRecords.addObject();
      captured.set("record", verifiedRecord.toJson());
      captured.put("sourceEligible", eligibleSource);
    }
    verifyRetainedHistoricalDecisions(
        retained,
        view,
        historicalRequests,
        historicalResponses,
        historicalRequestRefs,
        files,
        source);
    // T and E source decisions must be independently bound before the retained handle is exposed.
    verifyRetainedPresentationInputs(
        retained, payload, bindings, meanings, auxiliary, files, source, jobStore);
    verifyRetainedLatestReviewed(payload, auxiliary, files, source);
    ObjectNode types = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    retained
        .path("typeViewDecisions")
        .fields()
        .forEachRemaining(
            e ->
                types.set(
                    e.getKey(), files.select(e.getValue(), "retained type decision").deepCopy()));
    ObjectNode content = object(files.select(retained.path("contentGroup"), "retained content"));
    var context =
        new OntologyRetainedViewProjection.VerifiedRetainedViewContext(
            view,
            payload,
            object(files.select(retained.path("relationGroups"), "retained relations")),
            content,
            object(files.select(retained.path("recordDispositions"), "retained dispositions")),
            object(files.select(retained.path("literalSavedInputs"), "retained literal inputs")),
            bindings,
            meanings,
            (ArrayNode) plan.path("operations"),
            types);
    return retainedReplaySeed("HISTORICAL", context, capturedRecords);
  }

  private static ObjectNode replayHistoricalRetained(
      OntologyRetainedViewProjection.VerifiedRetainedViewContext context,
      List<OntologyBusinessViewDerivation.VerifiedRecord> records) {
    ObjectNode result = OntologyRetainedViewProjection.derive(context);
    Map<String, String> ownerAliases = new HashMap<>();
    for (JsonNode disposition : result.path("dispositions"))
      if ("REVIEWED_CONTENT_GROUP".equals(disposition.path("kind").asText())
          && "APPLIED".equals(disposition.path("status").asText())) {
        String canonical = context.content.path("canonical").asText();
        for (JsonNode member : context.content.path("members"))
          if (!canonical.equals(member.asText())) ownerAliases.put(member.asText(), canonical);
      }
    var snapshot = new OntologyBusinessViewDerivation.VerifiedReviewSnapshot(records);
    ObjectNode folded =
        OntologyBusinessViewDerivation.derive(
                OntologyBusinessViewDerivation.VerifiedViewContext.fromVerifiedEvidence(
                    object(result.path("effectiveCatalog")), snapshot, ownerAliases),
                OntologyBusinessViewDerivation.ReviewedViewPlan.empty())
            .toJson();
    result.set("effectiveCatalog", folded.path("effectiveCatalog"));
    refreshRetainedPresentation(result);
    ((ArrayNode) result.path("aliases")).addAll((ArrayNode) folded.path("aliases"));
    ((ArrayNode) result.path("memberEvidence")).addAll((ArrayNode) folded.path("memberEvidence"));
    ((ArrayNode) result.path("issues")).addAll((ArrayNode) folded.path("issues"));
    Set<String> identities = new HashSet<>();
    for (var record : records) identities.add(record.kind + "\u0000" + record.id);
    for (JsonNode row : context.original.path("records")) {
      String identity = row.path("kind").asText() + "\u0000" + row.path("id").asText();
      if (!identities.contains(identity))
        ((ArrayNode) result.path("memberEvidence"))
            .addObject()
            .put("authority", "HISTORICAL_VIEW")
            .put("status", "SOURCE_CONTEXT_UNAVAILABLE")
            .set("originalRecord", row.deepCopy());
    }
    return result;
  }

  private static void refreshRetainedPresentation(ObjectNode derived) {
    JsonNode effective = derived.path("effectiveCatalog");
    for (JsonNode value : derived.path("presentationData").path("typeViews")) {
      if (!(value instanceof ObjectNode type) || !type.path("oldObjectRef").isTextual()) continue;
      JsonNode head = null;
      for (JsonNode object : effective.path("objects"))
        if (type.path("oldObjectRef").asText().equals(object.path("id").asText())) {
          if (head != null) throw invalid("ambiguous retained display object");
          head = object;
        }
      if (head == null
          || !head.path("properties").isArray()
          || !head.path("contentRefs").isArray()) {
        ((ArrayNode) derived.path("issues"))
            .addObject()
            .put("code", "RETAINED_TYPE_DISPLAY_CONTEXT_UNAVAILABLE")
            .put("typeKey", type.path("key").asText());
        continue;
      }
      type.set("referenceProperties", head.path("properties").deepCopy());
      ArrayNode contents = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
      for (JsonNode ref : head.path("contentRefs")) {
        JsonNode selected = null;
        for (JsonNode object : effective.path("objects"))
          if (ref.asText().equals(object.path("id").asText())) {
            if (selected != null) throw invalid("ambiguous retained content");
            selected = object;
          }
        if (selected == null) {
          ((ArrayNode) derived.path("issues"))
              .addObject()
              .put("code", "RETAINED_CONTENT_CONTEXT_UNAVAILABLE");
          continue;
        }
        ObjectNode item = contents.addObject();
        item.set("object", selected.deepCopy());
        ArrayNode relations = item.putArray("relations");
        for (JsonNode relation : effective.path("relations")) {
          if (ref.asText().equals(relation.path("from").asText())
              || ref.asText().equals(relation.path("to").asText())) {
            relations.add(relation.deepCopy());
          }
        }
        item.put("source", "EXISTING_CONTENT_IDENTITY_AND_ORIGINAL_DEFINITIONS");
      }
      type.set("contents", contents);
    }
  }

  private static void verifyHistoricalBuild(
      String task,
      ObjectNode request,
      ObjectNode response,
      JsonNode requestRef,
      Map<String, JsonNode> auxiliary,
      FileReads files) {
    JsonNode started = selectAuxiliary(auxiliary, "MODEL_STARTED_RECEIPT", task, files);
    JsonNode terminal = selectAuxiliary(auxiliary, "MODEL_TERMINAL_RECEIPT", task, files);
    JsonNode schemaRef = auxiliary.get("MODEL_SCHEMA\u0000" + task);
    if (schemaRef == null) throw invalid("historical schema missing");
    JsonNode schema = files.select(schemaRef, "historical schema");
    JsonNode raw = selectAuxiliary(auxiliary, "ONTOLOGY_RAW", task, files);
    String taskKind = required(request, "taskKind");
    if (!"ontology-thin-model-call-started-v1".equals(started.path("schemaVersion").asText())
        || !task.equals(started.path("taskId").asText())
        || !taskKind.equals(started.path("taskKind").asText())
        || !requestRef.path("sha256").equals(started.path("actualRequestSha256"))
        || !schemaRef.path("sha256").equals(started.path("schemaSha256"))
        || !schema.equals(request.path("schema"))
        || !"ontology-thin-model-call-terminal-v1".equals(terminal.path("schemaVersion").asText())
        || !task.equals(terminal.path("taskId").asText())
        || !taskKind.equals(terminal.path("taskKind").asText())
        || !"SUCCEEDED".equals(terminal.path("state").asText())
        || !terminal.path("requestStarted").asBoolean(false)
        || !terminal.path("requestEnded").asBoolean(false)
        || !"COMPLETE".equals(raw.path("status").asText())
        || !terminal.path("startedAtUtc").equals(started.path("startedAtUtc")))
      throw invalid("historical build receipt");
    try {
      var start = java.time.Instant.parse(required(terminal, "startedAtUtc"));
      var end = java.time.Instant.parse(required(terminal, "endedAtUtc"));
      if (end.isBefore(start)) throw invalid("historical build chronology");
    } catch (java.time.format.DateTimeParseException ex) {
      throw invalid("historical build chronology");
    }
    byte[] captured;
    try {
      captured = java.util.Base64.getDecoder().decode(required(raw, "capturedUtf8Base64"));
    } catch (IllegalArgumentException ex) {
      throw invalid("historical raw base64");
    }
    if (raw.path("capturedBytes").asLong(-1) != captured.length
        || raw.path("actualBytes").asLong(-1) != captured.length
        || terminal.path("rawActualBytes").asLong(-1) != captured.length
        || terminal.path("responseCanonicalBytes").asLong(-1)
            != CANONICAL.encodeCanonical(response).size()
        || !OntologyRefinementImport.sha256(captured).equals(raw.path("capturedSha256").asText())
        || !response.equals(
            OntologyRefinementImport.parseJson(captured, "historical raw answer"))) {
      throw invalid("historical raw answer binding");
    }
    JsonNode checksRef = auxiliary.get("MODEL_CHECKS\u0000" + task);
    if (checksRef != null
        && !task.equals(files.select(checksRef, "historical checks").path("taskKey").asText())) {
      throw invalid("historical checks task binding");
    }
  }

  private static JsonNode selectAuxiliary(
      Map<String, JsonNode> auxiliary, String role, String task, FileReads files) {
    JsonNode ref = auxiliary.get(role + "\u0000" + task);
    if (ref == null) throw invalid("required historical receipt missing");
    return files.select(ref, "historical " + role);
  }

  private static void verifyHistoricalSourceMap(
      ObjectNode request, ObjectNode map, JsonNode origins, FileReads files) {
    if (!map.path("sources").isObject()
        || !map.path("originReceipts").isArray()
        || !origins.isArray()
        || origins.size() != map.path("originReceipts").size()
        || !request.path("input").path("sources").isArray())
      throw invalid("historical source map shape");
    verifySentHistoricalSources(request, map);
    Set<Integer> indices = new HashSet<>();
    for (JsonNode ref : origins) {
      if (!fields(ref).equals(Set.of("rawResponse", "originReceipt", "sourceMapIndex"))
          || !ref.path("sourceMapIndex").isInt()) throw invalid("historical origin fields");
      int index = ref.path("sourceMapIndex").asInt();
      if (index < 0 || index >= origins.size() || !indices.add(index))
        throw invalid("historical origin index");
      JsonNode origin = map.path("originReceipts").get(index),
          rawRef = ref.path("rawResponse"),
          receiptRef = ref.path("originReceipt");
      if (!origin.path("sha256").equals(rawRef.path("sha256"))
          || !origin.path("rawResponsePointer").equals(rawRef.path("pointer"))
          || !origin.path("originReceiptSha256").equals(receiptRef.path("sha256"))
          || !origin
              .path("originReceipt")
              .equals(files.select(receiptRef, "historical origin receipt"))) {
        throw invalid("historical origin receipt binding");
      }
      files.select(rawRef, "historical origin answer");
    }
  }

  private static void verifySentHistoricalSources(ObjectNode request, ObjectNode map) {
    Set<String> sent = new HashSet<>();
    for (JsonNode block : request.path("input").path("sources")) {
      String key = required(block, "sourceKey");
      if (!block.path("text").isTextual()) throw invalid("historical source text shape");
      String text = block.path("text").asText();
      JsonNode mapped = map.path("sources").path(key);
      byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
      if (!sent.add(key)
          || !OntologyRefinementImport.sha256(bytes).equals(mapped.path("textSha256").asText())
          || mapped.path("utf8Bytes").asLong(-1) != bytes.length
          || !mapped.path("origins").isArray()) {
        throw invalid("historical sent source mismatch");
      }
    }
  }

  private static boolean verifyHistoricalSelection(
      ObjectNode wrapper,
      ObjectNode request,
      String task,
      Map<String, JsonNode> auxiliary,
      FileReads files,
      ObjectNode parentMap) {
    JsonNode sources = request.path("input").path("sources");
    if (!sources.isArray()) return false;
    if (wrapper.path("sourceConservation").isObject()) {
      JsonNode receipt = wrapper.path("sourceConservation");
      long total = 0;
      for (JsonNode source : sources)
        total += source.path("text").asText().getBytes(StandardCharsets.UTF_8).length;
      return receipt.path("strictSourceArrayEquals").asBoolean(false)
          && receipt.path("perSourceUtf8BytesEqual").asBoolean(false)
          && receipt.path("sourceCount").asInt(-1) == sources.size()
          && receipt.path("sourceTextUtf8Bytes").asLong(-1) == total
          && sources.size() == parentMap.path("sources").size();
    }
    JsonNode selection = wrapper.path("sourceSelection");
    if (wrapper.path("sourceSelectionReceiptPath").isTextual()) {
      JsonNode ref = auxiliary.get("SOURCE_SELECTION_RECEIPT\u0000" + task);
      if (ref == null
          || !sameDeclaredPath(wrapper.path("sourceSelectionReceiptPath"), ref.path("path")))
        return false;
      JsonNode saved = files.select(ref, "historical source selection");
      if (!sources.equals(saved.path("input").path("sources"))) return false;
      selection = saved.path("receipt");
    }
    return selection.isObject()
        && selection.path("selectedBodiesUnchanged").asBoolean(false)
        && !selection.path("semanticSufficiencyClaimed").asBoolean(true)
        && selection.path("selectedSources").asInt(-1) == sources.size();
  }

  private static boolean sameDeclaredPath(JsonNode embedded, JsonNode declared) {
    if (!embedded.isTextual() || !declared.isTextual()) return false;
    try {
      return Path.of(embedded.asText())
          .toAbsolutePath()
          .normalize()
          .equals(
              OntologyRefinementImport.metadataPath(declared.asText(), "declared historical path")
                  .toAbsolutePath()
                  .normalize());
    } catch (RuntimeException invalid) {
      return false;
    }
  }

  private static void collectFacetWitnessKeys(JsonNode value, Set<String> keys) {
    if (value.isObject())
      value
          .fields()
          .forEachRemaining(
              entry -> {
                if (("decisionBasis".equals(entry.getKey()) || "witnessRefs".equals(entry.getKey()))
                    && entry.getValue().isArray()) {
                  for (JsonNode key : entry.getValue()) if (key.isTextual()) keys.add(key.asText());
                } else if (entry.getValue().isContainerNode())
                  collectFacetWitnessKeys(entry.getValue(), keys);
              });
    else if (value.isArray()) for (JsonNode child : value) collectFacetWitnessKeys(child, keys);
  }

  private static void verifyHistoricalWitness(
      ObjectNode witness,
      Map<String, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument> documents) {
    var document = documents.get(required(witness, "sourceRelativePath"));
    if (document == null
        || !"FROZEN_SOURCE_RANGE".equals(witness.path("kind").asText())
        || !document.sha256().value().equals(required(witness, "fileSHA"))
        || !document.fileId().value().equals(required(witness, "manifestFileId")))
      throw invalid("historical witness source");
    String text = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    String range =
        lineRange(text, witness.path("startLine").asInt(), witness.path("endLine").asInt());
    if (!OntologyRefinementImport.sha256(range.getBytes(StandardCharsets.UTF_8))
            .equals(required(witness, "textSHA"))
        || (witness.path("quote").isTextual() && !range.contains(witness.path("quote").asText()))) {
      throw invalid("historical witness range");
    }
  }

  private static void verifyRetainedPresentationInputs(
      JsonNode retained,
      ObjectNode payload,
      ArrayNode bindings,
      ArrayNode meanings,
      Map<String, JsonNode> auxiliary,
      FileReads files,
      VerifiedSourceTextSet source,
      PrivateModelJobResultStore jobStore) {
    JsonNode types = retained.path("typeViewDecisions");
    Set<String> names =
        Set.of(
            "reviewed-type-view-decision.json",
            "record-rebinding-receipt.json",
            "original-records.json",
            "verified-source-evidence.json",
            "additional-sent-status-evidence.json");
    if (!fields(types).equals(names)) throw invalid("retained type decision inputs");
    JsonNode typeDecision =
        files.select(types.path("reviewed-type-view-decision.json"), "type review");
    JsonNode typeOriginal = files.select(types.path("original-records.json"), "type original");
    JsonNode sourceDecision =
        files.select(types.path("verified-source-evidence.json"), "type source evidence");
    JsonNode rebinding =
        files.select(types.path("record-rebinding-receipt.json"), "type rebinding");
    if (!"GROUP_TYPE_VIEWS_ONLY".equals(typeDecision.path("decision").asText())
        || !typeDecision.path("sourceBasisKey").equals(sourceDecision.path("sourceBasisKey"))
        || rebinding.path("formalSameApplied").asBoolean(true)
        || rebinding.path("canonicalPublicationModified").asBoolean(true)
        || !rebinding.path("allOriginalObjectFacetsRetained").asBoolean(false)
        || !rebinding.path("rewrites").isArray()
        || !typeDecision.path("members").isArray()) {
      throw invalid("type review boundary");
    }
    JsonNode originalRecords = payload.path("data").path("originalRecords");
    JsonNode normalizedRecords = payload.path("data").path("normalizedRecords");
    for (String kind :
        List.of(
            "objects",
            "relations",
            "actions",
            "rules",
            "measures",
            "metrics",
            "dimensions",
            "processes",
            "effects")) {
      if (!typeOriginal.path(kind).equals(originalRecords.path(kind)))
        throw invalid("type original records binding");
    }
    ObjectNode reconstructed = object(originalRecords).deepCopy();
    Set<String> rewriteTargets = new HashSet<>();
    for (JsonNode rewrite : rebinding.path("rewrites")) {
      String pointer = required(rewrite, "at");
      String[] parts = pointer.split("/", -1);
      boolean allowed =
          parts.length == 4
              && Set.of("objects", "relations", "actions", "measures", "metrics", "dimensions")
                  .contains(parts[1])
              && Set.of("owners", "from", "to", "targets").contains(parts[3]);
      if (!allowed
          || !rewriteTargets.add(pointer)
          || !rewrite.path("before").equals(reconstructed.at(pointer))
          || !rewrite.path("after").equals(normalizedRecords.at(pointer)))
        throw invalid("type rebinding preimage");
      JsonNode parent = reconstructed.at(pointer.substring(0, pointer.lastIndexOf('/')));
      if (!(parent instanceof ObjectNode target)) throw invalid("type rebinding target");
      target.set(parts[3], rewrite.path("after").deepCopy());
    }
    if (!reconstructed.equals(normalizedRecords)) throw invalid("unrecorded type rebinding");
    String canonical = required(typeDecision, "canonicalKey");
    JsonNode selectedView = null;
    for (JsonNode candidate : payload.path("data").path("typeViews"))
      if (canonical.equals(candidate.path("key").asText())) {
        if (selectedView != null) throw invalid("duplicate type view");
        selectedView = candidate;
      }
    if (selectedView == null) throw invalid("type canonical view missing");
    Set<String> members = new HashSet<>();
    for (JsonNode member : typeDecision.path("members")) {
      if (!member.isTextual() || !members.add(member.asText())) throw invalid("type group member");
      JsonNode original = findByKey(typeOriginal.path("objects"), member.asText());
      JsonNode facet = findByKey(selectedView.path("facets"), member.asText());
      if (!original.isObject() || !original.equals(facet))
        throw invalid("type original facet mismatch");
    }
    if (!members.contains(canonical) || members.size() < 2) throw invalid("type group canonical");
    AnalysisRunId run = AnalysisRunId.parse(required(sourceDecision, "runId"));
    Map<String, ObjectNode> outcomes = new HashMap<>();
    for (JsonNode proof : typeDecision.path("proof")) {
      String task = required(proof, "taskKey");
      ObjectNode outcome = object(selectAuxiliary(auxiliary, "ONTOLOGY_OUTCOME", task, files));
      ObjectNode saved =
          jobStore
              .readOntologyOutcome(run, task)
              .orElseThrow(() -> invalid("type model outcome missing"));
      StructuredModelRawCapture raw =
          jobStore.readOntologyRaw(run, task).orElseThrow(() -> invalid("type model raw missing"));
      JsonNode declaredRaw = selectAuxiliary(auxiliary, "ONTOLOGY_RAW", task, files);
      if (!saved.equals(outcome)
          || !task.equals(outcome.path("taskKey").asText())
          || !outcome.path("metadata").path("structureValid").asBoolean(false)
          || raw.status() != StructuredModelRawCapture.Status.COMPLETE
          || !"COMPLETE".equals(declaredRaw.path("status").asText())
          || !outcome
              .path("request")
              .equals(selectAuxiliary(auxiliary, "SENT_REQUEST", task, files))
          || !outcome
              .path("response")
              .equals(selectAuxiliary(auxiliary, "RESPONSE", task, files))) {
        throw invalid("type saved model receipt");
      }
      byte[] rawBytes;
      try {
        rawBytes =
            java.util.Base64.getDecoder().decode(required(declaredRaw, "capturedUtf8Base64"));
      } catch (IllegalArgumentException ex) {
        throw invalid("type raw capture encoding");
      }
      if (!java.util.Arrays.equals(rawBytes, raw.capturedUtf8().copyToByteArray())
          || !outcome
              .path("response")
              .equals(OntologyRefinementImport.parseJson(rawBytes, "type raw answer"))) {
        throw invalid("type raw capture binding");
      }
      JsonNode original =
          findByKey(outcome.path("response").path("objects"), required(proof, "originalObjectKey"));
      if (!original.isObject()
          || !canonicalHash(original).equals(required(proof, "recordJsonSha256"))) {
        throw invalid("type original answer proof");
      }
      outcomes.put(task, outcome);
    }
    if (outcomes.isEmpty()) throw invalid("type answer proof missing");
    Map<String, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument> documents =
        new HashMap<>();
    for (var document : source.documents()) documents.put(document.path(), document);
    ObjectNode witnessDocument =
        object(files.select(retained.path("sourceWitnesses"), "source witnesses"));
    Map<String, ObjectNode> witnesses = new HashMap<>();
    for (JsonNode value : witnessDocument.path("witnesses"))
      witnesses.put(value.path("key").asText(), object(value));
    Set<String> verified = new HashSet<>();
    for (JsonNode proof : typeDecision.path("proof")) {
      ObjectNode outcome = outcomes.get(proof.path("taskKey").asText());
      for (JsonNode evidence : proof.path("evidence"))
        verifyTypeSentEvidence(evidence, outcome, documents);
    }
    JsonNode additional =
        files.select(types.path("additional-sent-status-evidence.json"), "type status evidence");
    if (!additional.isArray()) throw invalid("type additional evidence");
    for (JsonNode evidence : additional) {
      ObjectNode outcome = outcomes.get(evidence.path("taskKey").asText());
      if (outcome == null) throw invalid("type status task missing");
      verifyTypeSentEvidence(evidence, outcome, documents);
    }
    for (JsonNode binding : bindings) {
      String pointer = required(binding, "rawPointer");
      if (!binding.path("before").equals(payload.at(pointer))
          || !binding.path("key").equals(payload.at(pointer).path("key"))) {
        throw invalid("owner binding preimage");
      }
      for (JsonNode evidence : binding.path("evidence"))
        verifyRetainedSourceEvidence(
            evidence, outcomes, auxiliary, witnesses, documents, verified, files);
    }
    for (JsonNode meaning : meanings) {
      String pointer = required(meaning, "rawPointer");
      if (!meaning.path("before").equals(payload.at(pointer)))
        throw invalid("meaning before mismatch");
      if (meaning.has("formula")) {
        int slash = pointer.lastIndexOf('/');
        if (slash < 0
            || !meaning
                .path("formula")
                .equals(payload.at(pointer.substring(0, slash)).path("formula"))) {
          throw invalid("meaning formula mismatch");
        }
      }
      for (JsonNode evidence : meaning.path("evidence"))
        verifyRetainedSourceEvidence(
            evidence, outcomes, auxiliary, witnesses, documents, verified, files);
    }
  }

  private static void verifyRetainedHistoricalDecisions(
      JsonNode retained,
      ObjectNode view,
      Map<String, ObjectNode> requests,
      Map<String, ObjectNode> responses,
      Map<String, JsonNode> requestRefs,
      FileReads files,
      VerifiedSourceTextSet source) {
    JsonNode relations = files.select(retained.path("relationGroups"), "retained relations");
    if (!view.path("relations").equals(relations.path("originalRelations")))
      throw invalid("retained original relations");
    JsonNode content = files.select(retained.path("contentGroup"), "retained content decision");
    String methodHash = required(content, "sharedMethodSha256"),
        frontendHash = required(content, "sharedFrontendSha256");
    int supportedTasks = 0;
    Map<String, String> approvedBodies = new HashMap<>();
    for (var entry : requests.entrySet()) {
      Set<String> hashes = new HashSet<>();
      for (JsonNode sent : entry.getValue().path("input").path("sources")) {
        if (!sent.path("text").isTextual()) continue;
        String body = sent.path("text").asText();
        String hash = OntologyRefinementImport.sha256(body.getBytes(StandardCharsets.UTF_8));
        hashes.add(hash);
        if (methodHash.equals(hash) || frontendHash.equals(hash))
          approvedBodies.putIfAbsent(hash, body);
      }
      if (hashes.contains(methodHash) && hashes.contains(frontendHash)) {
        boolean detail = false;
        for (JsonNode object : responses.get(entry.getKey()).path("objects"))
          if ("DETAIL".equals(object.path("viewRole").asText())) detail = true;
        if (detail) supportedTasks++;
      }
    }
    if (supportedTasks < 2
        || !frozenContains(source, approvedBodies.get(methodHash))
        || !frozenContains(source, approvedBodies.get(frontendHash)))
      throw invalid("retained content source proof");
    JsonNode saved = files.select(retained.path("literalSavedInputs"), "retained literal input");
    String requestPath = required(saved, "sourcePath"), key = required(saved, "sourceKey");
    ObjectNode request = null;
    Path expected =
        OntologyRefinementImport.metadataPath(requestPath, "literal input request")
            .toAbsolutePath()
            .normalize();
    // Resolve the path only against declared request refs; it is never opened from the decision.
    for (var entry : requestRefs.entrySet()) {
      Path declared =
          OntologyRefinementImport.metadataPath(
                  required(entry.getValue(), "path"), "declared request")
              .toAbsolutePath()
              .normalize();
      if (expected.equals(declared)) {
        if (request != null) throw invalid("literal input ambiguous");
        request = requests.get(entry.getKey());
      }
    }
    if (request == null) throw invalid("literal input source missing");
    JsonNode body = null;
    for (JsonNode block : request.path("input").path("sources"))
      if (key.equals(block.path("sourceKey").asText())) body = block;
    if (body == null
        || !body.path("text").isTextual()
        || !frozenContains(source, body.path("text").asText())
        || !OntologyRefinementImport.sha256(
                body.path("text").asText().getBytes(StandardCharsets.UTF_8))
            .equals(saved.path("bodySha256").asText())) {
      throw invalid("literal source key missing");
    }
    String text = body.path("text").asText();
    int start = saved.path("startOffsetUtf16").asInt(-1),
        end = saved.path("endOffsetUtf16").asInt(-1);
    if (start < 0
        || end < start
        || end > text.length()
        || !text.substring(start, end).equals(saved.path("quote").asText())) {
      throw invalid("literal source range mismatch");
    }
    for (JsonNode column : saved.path("columns")) {
      String quote = required(column, "quote");
      if (!saved.path("quote").asText().contains(quote))
        throw invalid("literal source column mismatch");
      var matcher =
          java.util.regex.Pattern.compile(
                  "\\{\\s*title\\s*:\\s*'([^'\\r\\n]*)'\\s*,\\s*key\\s*:\\s*'([^'\\r\\n]*)'")
              .matcher(quote);
      if (!matcher.find()
          || !column.path("title").asText().equals(matcher.group(1))
          || !column.path("key").asText().equals(matcher.group(2)))
        throw invalid("literal source column fields");
    }
    JsonNode isolation =
        files.select(retained.path("recordDispositions"), "retained record disposition");
    for (JsonNode record : isolation.path("records")) {
      boolean found = false;
      for (JsonNode existing : view.path("records")) if (record.equals(existing)) found = true;
      if (!found) throw invalid("retained isolation preimage");
    }
    for (JsonNode sibling : isolation.path("correctSiblingRefs")) {
      boolean found = false;
      for (JsonNode existing : view.path("records"))
        if (sibling.asText().equals(existing.path("id").asText())) found = true;
      if (!found) throw invalid("retained isolation sibling");
    }
  }

  private static boolean frozenContains(VerifiedSourceTextSet source, String body) {
    if (body == null || body.isEmpty()) return false;
    for (var document : source.documents()) {
      String text = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      if (text.contains(body)) return true;
    }
    return false;
  }

  private static void verifyTypeSentEvidence(
      JsonNode evidence,
      ObjectNode outcome,
      Map<String, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument> documents) {
    if (outcome == null) throw invalid("type sent outcome missing");
    JsonNode input = decode(outcome.path("request").path("inputBase64"));
    String sourceRef = required(evidence, "sourceRef"), bodyRef = required(evidence, "bodyRef");
    boolean used = false;
    for (JsonNode use : input.path("sourceUses"))
      if (sourceRef.equals(use.path("sourceRef").asText()))
        for (JsonNode block : use.path("blocks"))
          if (bodyRef.equals(block.path("bodyRef").asText())) used = true;
    JsonNode body = null;
    for (JsonNode candidate : input.path("sourceBodies"))
      if (bodyRef.equals(candidate.path("bodyRef").asText())) {
        if (body != null) throw invalid("duplicate type source body");
        body = candidate;
      }
    var document = documents.get(required(evidence, "physicalPath"));
    if (!used
        || body == null
        || !body.path("text").isTextual()
        || document == null
        || !document.sha256().value().equals(required(evidence, "physicalFileSha256")))
      throw invalid("type source mapping");
    String full = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8),
        text = body.path("text").asText();
    JsonNode range = evidence.path("physicalRangeUtf16");
    int start = range.path("startOffsetUtf16").asInt(-1),
        length = range.path("lengthUtf16").asInt(-1);
    if (start < 0
        || length < 0
        || start > full.length() - length
        || !full.substring(start, start + length).equals(text)
        || !OntologyRefinementImport.sha256(text.getBytes(StandardCharsets.UTF_8))
            .equals(required(evidence, "sentBodyUtf8Sha256"))) {
      throw invalid("type source body preimage");
    }
    JsonNode lines = evidence.path("sentBodyLines");
    if (!lines.isArray() || lines.size() != 2) throw invalid("type source line range");
    String quote = lineRange(text, lines.get(0).asInt(), lines.get(1).asInt());
    if (!quote.equals(required(evidence, "exactSlice"))
        || !OntologyRefinementImport.sha256(quote.getBytes(StandardCharsets.UTF_8))
            .equals(required(evidence, "exactSliceUtf8Sha256"))) {
      throw invalid("type source evidence preimage");
    }
  }

  private record ReviewedDelta(ObjectNode request, ObjectNode response, JsonNode review) {}

  private static void verifyRetainedLatestReviewed(
      ObjectNode payload,
      Map<String, JsonNode> auxiliary,
      FileReads files,
      VerifiedSourceTextSet source) {
    JsonNode rows = payload.path("data").path("latestReviewed");
    if (!rows.isArray()) throw invalid("retained reviewed statements missing");
    Map<String, ReviewedDelta> deltas = new HashMap<>();
    for (var entry : auxiliary.entrySet()) {
      String prefix = "REVIEW_DECISION\u0000accepted-literal-delta:";
      if (!entry.getKey().startsWith(prefix)) continue;
      String task = entry.getKey().substring(prefix.length());
      JsonNode requestRef = auxiliary.get("SENT_REQUEST\u0000" + task);
      if (requestRef == null) throw invalid("reviewed statement request missing");
      ObjectNode request = object(files.select(requestRef, "reviewed statement request"));
      ObjectNode response = object(selectAuxiliary(auxiliary, "RESPONSE", task, files));
      JsonNode review = files.select(entry.getValue(), "reviewed statement decision");
      if (!task.equals(request.path("taskId").asText()) || !review.path("results").isArray()) {
        throw invalid("reviewed statement identity");
      }
      verifyHistoricalBuild(task, request, response, requestRef, auxiliary, files);
      deltas.put(task, new ReviewedDelta(request, response, review));
    }
    if (!rows.isEmpty() && deltas.isEmpty()) throw invalid("reviewed statement receipts missing");
    Map<String, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument> documents =
        new HashMap<>();
    for (var document : source.documents()) documents.put(document.path(), document);
    for (JsonNode row : rows) {
      String path = required(row, "path"),
          scope = required(row, "scopeKey"),
          recordRef = required(row, "recordRef");
      String[] parts = path.split("/", -1);
      if (parts.length < 4 || !("updates".equals(parts[1]) || "byTarget".equals(parts[1]))) {
        throw invalid("reviewed statement pointer shape");
      }
      ReviewedDelta matched = null;
      String matchedTask = null;
      for (var candidate : deltas.entrySet()) {
        ReviewedDelta delta = candidate.getValue();
        if (!scope.equals(delta.response().path("scopeKey").asText())
            || !row.path("raw").equals(delta.response().at(path))) continue;
        JsonNode proposal = delta.response().at("/" + parts[1] + "/" + parts[2]);
        for (JsonNode result : delta.review().path("results")) {
          if (scope.equals(result.path("scopeKey").asText())
              && recordRef.equals(result.path("recordRef").asText())
              && candidate.getKey().equals(result.path("taskId").asText())
              && result.path("applied").asBoolean(false)
              && proposal.equals(result.path("proposal"))) {
            if (matched != null) throw invalid("reviewed statement ambiguous");
            matched = delta;
            matchedTask = candidate.getKey();
          }
        }
      }
      if (matched == null
          || matchedTask == null
          || !row.path("raw").path("statement").isTextual()
          || !row.path("raw").path("evidence").isArray()
          || !row.path("witnesses").isArray()
          || row.path("raw").path("evidence").size() != row.path("witnesses").size()) {
        throw invalid("reviewed statement receipt binding");
      }
      for (int i = 0; i < row.path("witnesses").size(); i++) {
        JsonNode witness = row.path("witnesses").get(i);
        if (!witness
            .path("unitRef")
            .equals(row.path("raw").path("evidence").get(i).path("unitRef"))) {
          throw invalid("reviewed statement witness order");
        }
        verifyReviewedStatementWitness(witness, matched.request(), documents);
      }
    }
  }

  private static void verifyReviewedStatementWitness(
      JsonNode witness,
      ObjectNode request,
      Map<String, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument> documents) {
    String unitRef = required(witness, "unitRef"), sourceRef = required(witness, "sourceRef");
    String symbol = witness.path("symbol").asText("");
    JsonNode unit = null, source = null;
    for (JsonNode candidate : request.path("input").path("evidenceUnits"))
      if (unitRef.equals(candidate.path("unitRef").asText())) {
        if (unit != null) throw invalid("reviewed statement unit duplicate");
        unit = candidate;
      }
    for (JsonNode candidate : request.path("input").path("sources"))
      if (sourceRef.equals(candidate.path("sourceRef").asText())) {
        if (source != null) throw invalid("reviewed statement source duplicate");
        source = candidate;
      }
    if (unit == null
        || source == null
        || !sourceRef.equals(unit.path("sourceRef").asText())
        || (!symbol.isBlank() && !symbol.equals(unit.path("label").asText()))
        || !source.path("text").isTextual()) throw invalid("reviewed statement source binding");
    int separator = symbol.indexOf('#');
    String path = separator < 0 ? symbol : symbol.substring(0, separator);
    String expectedSha = required(witness, "bodySha256");
    String rawBody = source.path("text").asText(), body = rawBody.replace("\r\n", "\n");
    String[] lines = body.split("\n", -1);
    boolean tagged = lines.length > 0 && lines[0].startsWith("L") && lines[0].contains(" | ");
    StringBuilder plain = new StringBuilder();
    if (tagged) {
      int previous = -1;
      for (int i = 0; i < lines.length; i++) {
        String line = lines[i];
        if (i == lines.length - 1 && line.isEmpty()) break;
        int separatorIndex = line.indexOf(" | ");
        if (separatorIndex < 2 || line.charAt(0) != 'L')
          throw invalid("reviewed source line label");
        int lineNumber;
        try {
          lineNumber = Integer.parseInt(line.substring(1, separatorIndex));
        } catch (NumberFormatException ex) {
          throw invalid("reviewed source line label");
        }
        if (lineNumber < 1 || (previous >= 0 && lineNumber != previous + 1))
          throw invalid("reviewed source line order");
        previous = lineNumber;
        if (plain.length() > 0) plain.append('\n');
        plain.append(line.substring(separatorIndex + 3));
      }
    } else plain.append(body);
    String selectedBody = plain.toString();
    String digestBoundBody = null;
    for (String candidate : List.of(rawBody, selectedBody, selectedBody.replace("\n", "\r\n"))) {
      if (OntologyRefinementImport.sha256(candidate.getBytes(StandardCharsets.UTF_8))
          .equals(expectedSha)) {
        digestBoundBody = candidate;
        break;
      }
    }
    boolean bodyDigest = digestBoundBody != null;
    org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument document = null;
    if (!symbol.isBlank()) document = documents.get(path);
    else {
      for (var candidate : documents.values())
        if (expectedSha.equals(candidate.sha256().value())) {
          document = candidate;
          break;
        }
      if (document == null && bodyDigest) {
        for (var candidate : documents.values()) {
          String candidateText =
              new String(candidate.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
          if (candidateText.contains(digestBoundBody)) {
            document = candidate;
            break;
          }
        }
      }
    }
    if (document == null || (!expectedSha.equals(document.sha256().value()) && !bodyDigest)) {
      throw invalid("reviewed statement source binding");
    }
    String physicalText = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    String full = physicalText.replace("\r\n", "\n");
    if (!full.contains(selectedBody)
        || (bodyDigest
            && !expectedSha.equals(document.sha256().value())
            && !physicalText.contains(digestBoundBody))) {
      throw invalid("reviewed source body");
    }
    String quote = required(witness, "quote").replace("\r\n", "\n");
    if (!selectedBody.contains(quote)) throw invalid("reviewed source quote");
  }

  private static JsonNode findByKey(JsonNode records, String key) {
    JsonNode found = null;
    for (JsonNode row : records)
      if (key.equals(row.path("key").asText())) {
        if (found != null) throw invalid("duplicate original key");
        found = row;
      }
    return found == null
        ? com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.missingNode()
        : found;
  }

  private static void verifyRetainedSourceEvidence(
      JsonNode evidence,
      Map<String, ObjectNode> outcomes,
      Map<String, JsonNode> auxiliary,
      Map<String, ObjectNode> witnesses,
      Map<String, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument> documents,
      Set<String> verified,
      FileReads files) {
    String witnessKey = required(evidence, "witnessRef");
    ObjectNode witness = witnesses.get(witnessKey);
    if (witness == null) throw invalid("review witness missing");
    if (verified.add(witnessKey)) verifyHistoricalWitness(witness, documents);
    String requestPath = required(evidence, "requestRef"), selectedTask = null;
    Path requested =
        OntologyRefinementImport.metadataPath(requestPath, "review request")
            .toAbsolutePath()
            .normalize();
    for (String task : outcomes.keySet()) {
      JsonNode ref = auxiliary.get("ONTOLOGY_OUTCOME\u0000" + task);
      if (ref != null
          && requested.equals(
              OntologyRefinementImport.metadataPath(required(ref, "path"), "outcome ref")
                  .toAbsolutePath()
                  .normalize())) {
        if (selectedTask != null) throw invalid("review request ambiguous");
        selectedTask = task;
      }
    }
    if (selectedTask == null) throw invalid("review request not declared");
    JsonNode input = decode(outcomes.get(selectedTask).path("request").path("inputBase64"));
    String sourceRef = required(evidence, "sourceRef"), bodyRef = required(evidence, "bodyRef");
    boolean used = false;
    for (JsonNode use : input.path("sourceUses"))
      if (sourceRef.equals(use.path("sourceRef").asText()))
        for (JsonNode block : use.path("blocks"))
          if (bodyRef.equals(block.path("bodyRef").asText())) used = true;
    JsonNode body = null;
    for (JsonNode value : input.path("sourceBodies"))
      if (bodyRef.equals(value.path("bodyRef").asText())) {
        if (body != null) throw invalid("duplicate review body");
        body = value;
      }
    if (!used || body == null || !body.path("text").isTextual())
      throw invalid("review sent source mapping");
    String text = body.path("text").asText();
    var document = documents.get(witness.path("sourceRelativePath").asText());
    String full = new String(document.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    if (!full.contains(text)
        || !OntologyRefinementImport.sha256(text.getBytes(StandardCharsets.UTF_8))
            .equals(required(evidence, "bodySha256"))) {
      throw invalid("review sent body source binding");
    }
    int start = evidence.path("startLine").asInt(), end = evidence.path("endLine").asInt();
    String[] lines = text.split("\\r?\\n", -1);
    if (start < 1 || end < start || end > lines.length) throw invalid("review sent source range");
    String quote = String.join("\n", java.util.Arrays.copyOfRange(lines, start - 1, end));
    if (!quote.equals(required(evidence, "quote"))) throw invalid("review sent source quote");
  }

  private static ArrayNode retainedSelections(JsonNode refs, FileReads files, String label) {
    ArrayNode result = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    for (JsonNode ref : refs) result.add(files.select(ref, label).deepCopy());
    return result;
  }

  private static void verifyRetainedOperations(
      JsonNode operations, int bindingCount, int meaningCount) {
    Set<String> seen = new HashSet<>();
    for (JsonNode op : operations) {
      if (!fields(op).equals(Set.of("kind", "decisionKey", "index")))
        throw invalid("retained operation fields");
      String kind = required(op, "kind"), key = required(op, "decisionKey");
      boolean indexRequired =
          switch (kind) {
            case "BIND_EXISTING_DEFINITION", "LITERAL_SOURCE_OBSERVATION" ->
                "ownerBindings".equals(key);
            case "QUARANTINE_MEANING" -> "meaningDispositions".equals(key);
            default -> false;
          };
      boolean singleton =
          switch (kind) {
            case "REVIEWED_RELATION_DISPLAY_GROUPS" -> "relationGroups".equals(key);
            case "REVIEWED_CONTENT_GROUP" -> "contentGroup".equals(key);
            case "QUARANTINE_RECORD" -> "recordDispositions".equals(key);
            case "LITERAL_SOURCE_INPUTS" -> "literalSavedInputs".equals(key);
            case "REVIEWED_TYPE_DISPLAY_GROUP" -> "typeViewDecisions".equals(key);
            default -> false;
          };
      int idx = op.path("index").asInt(-1);
      if ((!singleton && !indexRequired)
          || (singleton && !op.path("index").isNull())
          || (indexRequired
              && (!op.path("index").isInt()
                  || idx < 0
                  || idx >= ("ownerBindings".equals(key) ? bindingCount : meaningCount)))
          || !seen.add(key + "\u0000" + (singleton ? "singleton" : idx)))
        throw invalid("retained operation identity");
    }
  }

  private static ArrayNode verifyFiniteReviews(
      ObjectNode recipe,
      ObjectNode view,
      ObjectNode plan,
      VerifiedParent checkpoint,
      FileReads files) {
    JsonNode entries = recipe.path("recordEvidence");
    JsonNode operations = plan.path("operations");
    if (entries.size() != operations.size()) throw invalid("review decision count");
    Set<String> targets = new HashSet<>();
    ArrayNode reviews = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    ObjectNode reconstructedData =
        com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
    var reconstructedMetrics = reconstructedData.putObject("normalizedRecords").putArray("metrics");
    for (int i = 0; i < entries.size(); i++) {
      JsonNode entry = entries.get(i);
      if (!fields(entry)
              .equals(
                  Set.of(
                      "sourceKind",
                      "kind",
                      "id",
                      "taskRef",
                      "recordPointer",
                      "responseFingerprint",
                      "projectionPointer",
                      "originalRecord",
                      "reviewRecord",
                      "witnesses"))
          || !"FINITE_SOURCE_REVIEW".equals(entry.path("sourceKind").asText())
          || !"metrics".equals(entry.path("kind").asText())
          || !entry.path("witnesses").isArray()
          || !entry.path("witnesses").isEmpty()
          || checkpoint.selection() == null
          || !checkpoint.selection().finalTaskRefs().contains(required(entry, "taskRef"))) {
        throw invalid("source review identity");
      }
      String pointer = required(entry, "projectionPointer");
      if (!pointer.equals("/data/normalizedRecords/metrics/" + i)
          || !pointer.equals(required(entry, "recordPointer"))
          || !targets.add(pointer)) {
        throw invalid("source review pointer");
      }
      JsonNode originalRef = entry.path("originalRecord");
      ObjectNode originalFile = files.readRef(originalRef, "original record");
      if (!pointer.equals(required(originalRef, "pointer"))
          || !required(originalRef, "sha256").equals(required(entry, "responseFingerprint"))) {
        throw invalid("source review original binding");
      }
      JsonNode original = originalFile.at(pointer);
      if (!original.isObject()
          || !"metrics".equals(original.path("kind").asText())
          || !required(entry, "id").equals(original.path("key").asText())
          || !original.equals(view.path("effectiveCatalog").at(pointer)))
        throw invalid("source review preimage");
      JsonNode operation = operations.get(i);
      if (!fields(operation)
              .equals(
                  Set.of(
                      "kind",
                      "authority",
                      "target",
                      "beforeSha256",
                      "review",
                      "evidence",
                      "definitionRef"))
          || !"QUARANTINE_MEANING".equals(operation.path("kind").asText())
          || !"FINITE_SOURCE_REVIEW".equals(operation.path("authority").asText())
          || !operation.path("definitionRef").isNull()) throw invalid("review operation");
      JsonNode target = operation.path("target");
      if (!fields(target)
              .equals(
                  Set.of(
                      "taskRef",
                      "category",
                      "recordPointer",
                      "responseFingerprint",
                      "projectionPointer"))
          || !entry.path("taskRef").equals(target.path("taskRef"))
          || !entry.path("kind").equals(target.path("category"))
          || !entry.path("recordPointer").equals(target.path("recordPointer"))
          || !entry.path("responseFingerprint").equals(target.path("responseFingerprint"))
          || !entry.path("projectionPointer").equals(target.path("projectionPointer"))
          || !original.path("meaning").isTextual()
          || !canonicalHash(original.path("meaning")).equals(required(operation, "beforeSha256"))) {
        throw invalid("review target binding");
      }
      JsonNode reviewRef = operation.path("review");
      if (!reviewRef.equals(entry.path("reviewRecord"))) throw invalid("review reference binding");
      JsonNode review =
          files.readRef(reviewRef, "review record").at(required(reviewRef, "pointer"));
      if (!"SUBTRACTION_EXPLANATION_HAS_DIVISION_BOUNDARY".equals(review.path("kind").asText())
          || !"APPROVED_NAMED_CONFLICT_ISOLATION_NOT_FORMULA_ACCEPTANCE"
              .equals(review.path("authority").asText())
          || !(pointer + "/meaning").equals(review.path("rawPointer").asText())
          || !original.path("meaning").equals(review.path("before"))
          || !original.path("formula").equals(review.path("formula")))
        throw invalid("saved review mismatch");
      JsonNode evidence = operation.path("evidence");
      if (!evidence.isArray()
          || evidence.size() != 1
          || !fields(evidence.get(0)).equals(Set.of("kind", "record", "valueSha256"))
          || !"ORIGINAL_RECORD_FIELD".equals(evidence.get(0).path("kind").asText()))
        throw invalid("review evidence");
      JsonNode formulaRef = evidence.get(0).path("record");
      if (!originalRef.path("path").equals(formulaRef.path("path"))
          || !originalRef.path("sha256").equals(formulaRef.path("sha256"))
          || !(pointer + "/formula").equals(formulaRef.path("pointer").asText())
          || !original
              .path("formula")
              .equals(files.readRef(formulaRef, "formula evidence").at(pointer + "/formula"))
          || !canonicalHash(original.path("formula"))
              .equals(required(evidence.get(0), "valueSha256"))) {
        throw invalid("formula evidence mismatch");
      }
      ObjectNode verifiedReview = reviews.addObject();
      verifiedReview.put("pointer", pointer);
      verifiedReview.set("originalRecord", original.deepCopy());
      verifiedReview.set("decision", review.deepCopy());
      verifiedReview.set("evidence", evidence.get(0).deepCopy());
      reconstructedMetrics.add(original.deepCopy());
    }
    JsonNode catalog = view.path("effectiveCatalog");
    if (!fields(catalog).equals(Set.of("data"))
        || !catalog.path("data").equals(reconstructedData)) {
      throw invalid("unproven source review baseline");
    }
    return reviews;
  }

  private static String canonicalHash(JsonNode value) {
    return OntologyRefinementImport.sha256(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  private static JsonNode decode(JsonNode encoded) {
    if (!encoded.isTextual()) throw invalid("saved request missing");
    try {
      return CANONICAL.parseStrictJson(
          ImmutableBytes.copyOf(Base64.getDecoder().decode(encoded.asText())));
    } catch (IllegalArgumentException invalid) {
      throw invalid("saved request encoding");
    }
  }

  private static ObjectNode object(JsonNode node) {
    if (!(node instanceof ObjectNode value)) throw invalid("object required");
    return value;
  }

  private static String required(JsonNode value, String field) {
    JsonNode item = value.path(field);
    if (!item.isTextual() || item.asText().isBlank()) throw invalid(field + " required");
    return item.asText();
  }

  private static Set<String> fields(JsonNode node) {
    if (!node.isObject()) return Set.of();
    Set<String> names = new HashSet<>();
    node.fieldNames().forEachRemaining(names::add);
    return names;
  }

  private static JsonNode strings(Iterable<String> values) {
    var array = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
    values.forEach(array::add);
    return array;
  }

  private static IllegalArgumentException invalid(String reason) {
    return new IllegalArgumentException("ontology business-view import invalid: " + reason);
  }
}
