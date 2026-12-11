package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePrerequisites;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/**
 * Bounded native record projection. Publication authentication is inherited from the selected
 * reader; source-basis, raw-job authority and semantic review must still be checked by Runtime.
 * This projection alone never authorizes a correction or an adoption.
 */
public final class OntologyNativeReadingHandoff {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonNodeFactory N = JsonNodeFactory.instance;

  private OntologyNativeReadingHandoff() {}

  public static final String USE_CONTEXT_REPRESENTATION = "use-and-source-context";
  public static final String NUMBERED_USE_CONTEXT_REPRESENTATION = "use-and-numbered-source-context";
  public static final String CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION = "use-and-source-lines-with-closed-schema";
  public static boolean usesBusinessUseContexts(String representation) {
    return USE_CONTEXT_REPRESENTATION.equals(representation) || NUMBERED_USE_CONTEXT_REPRESENTATION.equals(representation) || CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION.equals(representation);
  }


  public static final String PLAN = "ontology-plan-read-review-adopt-native";
  public static final String EXECUTION_CONFIGURATION = "ontology-execution-read-review-adopt-native";
  public static final String PRODUCER = "ontology-reviewed-native-readings";
  public static final String RECIPE = "native-first-reading-with-independent-review";
  public static final String ISSUE_GUIDED_PLAN = "ontology-plan-issue-guided-native-review";
  public static final String ISSUE_GUIDED_CONFIGURATION = "ontology-execution-issue-guided-native-review";
  public static final String ISSUE_GUIDED_PRODUCER = "ontology-issue-guided-native-review";
  public static final String ISSUE_GUIDED_RECIPE = "native-review-with-protected-repair";

  public static String publicationSchema(String part) {
    return publicationSchema(part, false);
  }

  public static String publicationSchema(String part, boolean issueGuided) {
    if (!Set.of("catalog", "coverage", "admission", "log", "source-map").contains(part))
      throw new IllegalArgumentException("NATIVE_PUBLICATION_PART_UNKNOWN");
    return "ontology-" + part + (issueGuided ? "-from-issue-guided-native-review" : "-from-reviewed-native-readings");
  }

  public static String recipeForPublicationOwner(String producer, String configurationSchema) {
    if (ISSUE_GUIDED_PRODUCER.equals(producer) && ISSUE_GUIDED_CONFIGURATION.equals(configurationSchema)) return ISSUE_GUIDED_RECIPE;
    if (!PRODUCER.equals(producer) || !EXECUTION_CONFIGURATION.equals(configurationSchema))
      throw new IllegalArgumentException("NATIVE_PUBLICATION_OWNER_MISMATCH");
    return RECIPE;
  }

  public static org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry publicationPolicies(CanonicalJsonCodec json) {
    return publicationPolicies(json, false);
  }

  public static org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry publicationPolicies(CanonicalJsonCodec json, boolean issueGuided) {
    try (var input = OntologyNativeReadingHandoff.class.getResourceAsStream(
        issueGuided ? "/org/sourceanalysis/app/artifact/policies/ontology-issue-guided-native-review.json"
            : "/org/sourceanalysis/app/artifact/policies/ontology-reviewed-native-readings.json")) {
      if (input == null) throw new IllegalStateException("NATIVE_PUBLICATION_POLICY_UNAVAILABLE");
      return org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry.load(
          org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(input.readAllBytes()), json);
    } catch (java.io.IOException unavailable) { throw new IllegalStateException("NATIVE_PUBLICATION_POLICY_UNAVAILABLE", unavailable); }
  }


  /** Reader-created native provenance, not a semantic acceptance or a field-edit permission. */
  public static final class VerifiedNativeHandoff {
    private final org.sourceanalysis.app.runtime.SelectedSourceBasis basis;
    private final ObjectNode directory, view, sourcePacket, provenance;
    private final java.util.List<org.sourceanalysis.app.artifact.ArtifactReference> sourceArtifacts;
    private final java.nio.file.Path journalRoot;
    private boolean deltaSourceSelection;
    private VerifiedNativeHandoff(org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
        ObjectNode directory, ObjectNode sourcePacket, ObjectNode provenance,
        java.util.List<org.sourceanalysis.app.artifact.ArtifactReference> sourceArtifacts, java.nio.file.Path journalRoot) {
      this.journalRoot=Objects.requireNonNull(journalRoot,"authenticated journal root");
      this.sourceArtifacts = java.util.List.copyOf(sourceArtifacts);
      this.basis = basis;
      this.directory = directory;
      this.sourcePacket = sourcePacket;
      this.provenance = provenance;
      this.view = projectCurrentView(directory);
    }
    public org.sourceanalysis.app.runtime.SelectedSourceBasis basis() { return basis; }
    public boolean issueGuided() { return "ontology-issue-guided-native-handoff".equals(directory.path("schemaVersion").asText()); }
    /** Issued only after the delta factory has authenticated the exact joint stage and dependency owners. */
    public boolean isDeltaSourceSelection() { return deltaSourceSelection; }
    public ObjectNode directory() { return directory.deepCopy(); }
    public ObjectNode currentView() { return view.deepCopy(); }
    /** Program-defined business membership, without copying complete definitions or sources. */
    public Set<String> businessDefinitionRefs() {
      Set<String> refs=new java.util.LinkedHashSet<>();
      for(JsonNode record:view.at("/effectiveCatalog/records"))refs.add(record.path("id").asText());
      return Set.copyOf(refs);
    }
    public ObjectNode sourcePacket() { return sourcePacket.deepCopy(); }
    public ObjectNode provenance() { return provenance.deepCopy(); }
    public java.util.List<org.sourceanalysis.app.artifact.ArtifactReference> sourceArtifacts() { return sourceArtifacts; }

    /** Resolves one original relation citation within its authenticated task and physical slice. */
    ObjectNode resolveOriginalRelationCitation(ObjectNode origin, String pointer, ObjectNode relation) {
      JsonNode record = uniqueRow(directory.path("records"), "recordRef", origin.path("recordRef").asText());
      JsonNode nativeRef = record.path("nativeRef"), value = record.path("nativeValue"), anchor = record.path("originalAnchor");
      String taskRef = nativeRef.path("taskRef").asText();
      JsonNode task = uniqueRow(directory.path("tasks"), "taskRef", taskRef);
      JsonNode authentication = provenance.path("taskAuthentication").path(taskRef);
      if (taskRef.isBlank() || !"relations".equals(nativeRef.path("category").asText())
          || !nativeRef.equals(origin.path("nativeRef")) || !value.isObject()
          || !origin.path("nativeValueSha256").equals(record.path("nativeValueSha256"))
          || !hash(value).equals(anchor.path("originalPreimageSha256").asText())
          || !record.path("nativeValueSha256").equals(anchor.path("originalPreimageSha256"))
          || !nativeRef.path("taskRef").equals(anchor.path("originalTaskKey"))
          || !nativeRef.path("path").equals(anchor.path("recordPath"))
          || !nativeRef.path("category").equals(anchor.path("category"))
          || !directory.path("sourceKey").equals(anchor.path("sourceBasisKey"))
          || !anchor.path("originalRawSha256").asText().matches("[0-9a-f]{64}")
          || !task.path("responseFingerprint").equals(anchor.path("originalResponseSha256"))
          || !authentication.path("readable").asBoolean()
          || !task.path("originCheckpointRef").equals(authentication.path("originCheckpointRef"))) {
        throw new IllegalArgumentException("OBJECT_GROUP_ORIGINAL_RELATION_UNAUTHENTICATED");
      }
      for (String endpoint : java.util.List.of("fromEntityRef", "toEntityRef")) {
        JsonNode original = value.has(endpoint) ? value.path(endpoint) : record.path("projectionReferences").path(endpoint);
        if (!original.isObject() || !original.equals(relation.path(endpoint)))
          throw new IllegalArgumentException("OBJECT_GROUP_EVIDENCE_PARTICIPANTS_DIFFER");
      }
      if (!pointer.matches("/evidence/(0|[1-9][0-9]{0,8})") || !value.path("evidence").isArray())
        throw new IllegalArgumentException("OBJECT_GROUP_ORIGINAL_CITATION_INVALID");
      JsonNode citation = value.at(pointer);
      String alias = citation.path("sourceRef").asText(), quote = citation.path("quote").asText();
      if (!citation.isObject() || !citation.equals(relation.at(pointer)) || alias.isBlank() || quote.isBlank())
        throw new IllegalArgumentException("OBJECT_GROUP_ORIGINAL_CITATION_INVALID");
      String unitRef = sourcePacket.path("taskSourceAliases").path(taskRef).path(alias).asText();
      boolean registered = false;
      for (JsonNode unit : sourcePacket.path("taskCodeUnits").path(taskRef))
        if (unitRef.equals(unit.asText())) registered = true;
      if (unitRef.isBlank() || !registered)
        throw new IllegalArgumentException("OBJECT_GROUP_ORIGINAL_SOURCE_NOT_REGISTERED");
      JsonNode unit = uniqueRow(sourcePacket.path("codeUnits"), "unitRef", unitRef);
      String sourceRef = unit.path("sourceRef").asText();
      JsonNode source = uniqueRow(sourcePacket.path("sourceUnits"), "sourceRef", sourceRef);
      JsonNode physical = source.path("physical");
      var charset = java.nio.charset.StandardCharsets.UTF_8;
      String body = source.path("text").asText(), bodySha = source.path("bodySha256").asText();
      JsonNode start = physical.at("/range/startOffsetUtf16"), length = physical.at("/range/lengthUtf16");
      if (!"registered-physical-slice".equals(unit.path("physicalKind").asText())
          || !physical.isObject() || !sourceRef.equals("native-source:" + hash(physical))
          || !start.isIntegralNumber() || !start.canConvertToInt() || start.intValue() < 0
          || !length.isIntegralNumber() || !length.canConvertToInt() || length.intValue() != body.length()
          || start.intValue() > Integer.MAX_VALUE - body.length()
          || !bodySha.equals(OntologyPublicationSupport.sha256Hex(body.getBytes(charset))))
        throw new IllegalArgumentException("OBJECT_GROUP_ORIGINAL_SOURCE_DRIFT");
      int match = body.indexOf(quote);
      if (match < 0 || body.indexOf(quote, match + 1) >= 0)
        throw new IllegalArgumentException("OBJECT_GROUP_ORIGINAL_QUOTE_NOT_UNIQUE");
      ObjectNode resolved = N.objectNode().put("sharedSourceRef", sourceRef).put("bodySha256", bodySha)
          .put("quoteSha256", OntologyPublicationSupport.sha256Hex(quote.getBytes(charset)));
      resolved.putObject("quoteRangeInFile").put("startOffsetUtf16", start.intValue() + match)
          .put("lengthUtf16", quote.length());
      resolved.set("physical", physical.deepCopy());
      return resolved;
    }

    private static JsonNode uniqueRow(JsonNode rows, String field, String ref) {
      JsonNode found = null;
      for (JsonNode row : rows) if (ref.equals(row.path(field).asText())) {
        if (found != null) throw new IllegalArgumentException("OBJECT_GROUP_ORIGINAL_REFERENCE_AMBIGUOUS");
        found = row;
      }
      if (found == null) throw new IllegalArgumentException("OBJECT_GROUP_ORIGINAL_REFERENCE_MISSING");
      return found;
    }

    /** Enriches new goals from exact prior capture receipts; never changes the historical handoff. */
    public void withAuthenticatedUseContexts(ArrayNode goals) {
      java.util.Map<String,ArrayNode> selected=new java.util.HashMap<>();
      java.util.List<java.util.Map.Entry<ObjectNode,ArrayNode>> updates=new java.util.ArrayList<>();
      for(JsonNode value:goals) {
        JsonNode contexts=value.at("/input/taskContexts");
        if(!contexts.isObject())throw new IllegalArgumentException("NATIVE_USE_CONTEXT_TARGET_MISSING");
        var fields=contexts.fields();
        while(fields.hasNext()) {
          var context=fields.next();String task=context.getKey();
          ArrayNode uses=selected.get(task);
          if(uses==null) { uses=authenticateCapturedUses(task);selected.put(task,uses); }
          if(!context.getValue().isObject())throw new IllegalArgumentException("NATIVE_USE_CONTEXT_TARGET_INVALID");
          JsonNode old=context.getValue().get("businessUses");
          if(old!=null && !old.equals(uses))throw new IllegalArgumentException("NATIVE_USE_CONTEXT_DRIFT");
          updates.add(java.util.Map.entry((ObjectNode)context.getValue(),uses));
        }
      }
      for(var update:updates)update.getKey().set("businessUses",update.getValue().deepCopy());
    }

    /** Exact physical selector correspondence; no type identity or semantic adoption is inferred. */
    public ArrayNode sharedSelectionOrigins(String leftTask,String rightTask) {
      return matchingSourceSelectionOrigins(leftTask,authenticateCapturedPrepared(leftTask),rightTask,authenticateCapturedPrepared(rightTask));
    }
    private ArrayNode authenticateCapturedUses(String task) { return capturedBusinessUses(authenticateCapturedPrepared(task),task); }
    private ObjectNode authenticateCapturedPrepared(String task) {
      return authenticateCapturedOutcome(task).preparedSnapshot();
    }
    private org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome authenticateCapturedOutcome(String task) {
      JsonNode entry=null;
      for(JsonNode row:directory.path("tasks"))if(task.equals(row.path("taskRef").asText())) {
        if(entry!=null)throw new IllegalArgumentException("NATIVE_USE_CONTEXT_TASK_AMBIGUOUS");entry=row;
      }
      if(entry==null || !provenance.path("taskAuthentication").path(task).path("readable").asBoolean())
        throw new IllegalArgumentException("NATIVE_USE_CONTEXT_TASK_UNAUTHENTICATED");
      String checkpoint=entry.path("originCheckpointRef").asText();
      JsonNode address=directory.at("/sourceCheckpoints/"+checkpoint+"/checkpoint/address");
      String run=address.path("runId").isObject()?address.at("/runId/value").asText():address.path("runId").asText();
      String step=address.path("analysisStepKey").asText();
      String phase=switch(step) {case "FLOW_INTERPRETATION" -> "ontology-single-entry";case "REPOSITORY_KNOWLEDGE" -> "ontology-entry-pair";default -> throw new IllegalArgumentException("NATIVE_USE_CONTEXT_OWNER_INVALID");};
      var journal=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(journalRoot,
          org.sourceanalysis.app.artifact.AnalysisRunId.parse(run),phase);
      String key=OntologyPublicationSupport.sha256Hex(task.getBytes(java.nio.charset.StandardCharsets.UTF_8));
      ObjectNode saved=journal.readOntologyOutcome(key).orElseThrow(()->new IllegalArgumentException("NATIVE_USE_CONTEXT_CAPTURE_MISSING"));
      var original=org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.fromJson(saved);
      ObjectNode prepared=original.preparedSnapshot();
      if(prepared==null || !task.equals(original.taskRef()))throw new IllegalArgumentException("NATIVE_USE_CONTEXT_CAPTURE_INVALID");
      JsonNode receipt=null;
      for(JsonNode chunk:provenance.path("captureReceipts").path(checkpoint))for(JsonNode row:chunk.at("/prepared/matched"))
        if(task.equals(row.path("taskRef").asText())) {
          if(receipt!=null && !receipt.equals(row))throw new IllegalArgumentException("NATIVE_USE_CONTEXT_CAPTURE_AMBIGUOUS");receipt=row;
        }
      if(receipt==null || !hash(saved).equals(receipt.path("privateOutcomeSha256").asText())
          || !hash(prepared).equals(receipt.path("preparedSha256").asText()))throw new IllegalArgumentException("NATIVE_USE_CONTEXT_CAPTURE_DRIFT");
      return original;
    }

    /** Original binding roles from this authenticated answer, never inferred from names or the current edge. */
    public ObjectNode sourceDirectionContext(String recordRef) {
      JsonNode record = null, task = null;
      for (JsonNode row : directory.path("records")) if (recordRef.equals(row.path("recordRef").asText())) {
        if (record != null) throw new IllegalArgumentException("NATIVE_DIRECTION_RECORD_AMBIGUOUS");
        record = row;
      }
      if (record == null || !"relations".equals(record.path("category").asText()))
        throw new IllegalArgumentException("NATIVE_DIRECTION_RECORD_MISSING");
      String taskRef = record.at("/nativeRef/taskRef").asText(), path = record.at("/nativeRef/path").asText();
      for (JsonNode row : directory.path("tasks")) if (taskRef.equals(row.path("taskRef").asText())) {
        if (task != null) throw new IllegalArgumentException("NATIVE_DIRECTION_TASK_AMBIGUOUS");
        task = row;
      }
      var original = authenticateCapturedOutcome(taskRef);
      ObjectNode response = original.response().orElseThrow(() -> new IllegalArgumentException("NATIVE_DIRECTION_RESPONSE_MISSING")).toJson();
      ObjectNode map = (ObjectNode) original.preparedSnapshot().path("sourceMap");
      if (task == null || !hash(map).equals(task.path("sourceMapSha256").asText())
          || !response.at(path).equals(record.path("nativeValue")))
        throw new IllegalArgumentException("NATIVE_DIRECTION_CAPTURE_DRIFT");
      ObjectNode context = (ObjectNode) task.path("readingContext");
      ObjectNode projected = projectDirectionOnlyEndpoints(path, (ObjectNode) record.path("nativeValue"), response, context);
      if (!projected.equals(record.path("projectionReferences")))
        throw new IllegalArgumentException("NATIVE_DIRECTION_PROJECTION_DRIFT");
      String bindingPath = path.substring(0, path.lastIndexOf('/'));
      JsonNode binding = response.at(bindingPath);
      boolean source = path.startsWith("/comparisons/");
      String first = binding.path(source ? "sourceEntityKey" : "leftEntityKey").asText();
      String second = binding.path(source ? "currentEntityKey" : "rightEntityKey").asText();
      ObjectNode result = N.objectNode().put("bindingPath", bindingPath)
          .put("firstAlias", first).put("secondAlias", second).put("sourceMapSha256", hash(map));
      result.set("firstRef", context.path("entityAliases").path(first).deepCopy());
      result.set("secondRef", context.path("entityAliases").path(second).deepCopy());
      JsonNode reference = binding.get("reference");
      if (reference == null || reference.isNull()) result.putNull("reference");
      else if (reference.isObject()) result.set("reference", reference.deepCopy());
      else throw new IllegalArgumentException("NATIVE_DIRECTION_REFERENCE_INVALID");
      result.put("contextSha256", hash(result));
      projectSourceDirectionEndpoints(result, (ObjectNode) record.path("nativeValue"));
      return result;
    }

    /** Explicit new goals only; old goals and their frozen source maps remain byte-for-byte unchanged. */
    public void withAuthenticatedSourceDirectionContexts(ArrayNode goals) {
      for (JsonNode goal : goals) {
        if (!goal.path("sourceMap").isObject() || !goal.at("/input/records").isArray())
          throw new IllegalArgumentException("NATIVE_DIRECTION_GOAL_INVALID");
        ObjectNode contexts = N.objectNode();
        for (JsonNode row : goal.at("/input/records")) {
          JsonNode value = row.at("/value/definition");
          if (!value.isObject() || !value.path("direction").isTextual()
              || value.has("fromEntityRef") || value.has("toEntityRef")) continue;
          String recordRef = row.path("recordRef").asText();
          if (recordRef.isBlank() || contexts.has(recordRef))
            throw new IllegalArgumentException("NATIVE_DIRECTION_GOAL_INVALID");
          contexts.set(recordRef, sourceDirectionContext(recordRef));
        }
        ((ObjectNode) goal.path("sourceMap")).set("nativeSourceDirectionContexts", contexts);
      }
    }
  }

  /**
   * Independently reopens the registered frozen files and matches actual native captures. The
   * concrete final Reader is required; an externally assembled source DTO cannot issue authority.
   */
  public static VerifiedNativeHandoff authenticate(
      java.util.List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceReader,
      java.nio.file.Path journalRoot) {
    return authenticate(selections, basis, sourceReader, journalRoot, false, false);
  }

  public static VerifiedNativeHandoff authenticateIssueGuided(
      java.util.List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceReader,
      java.nio.file.Path journalRoot) {
    return authenticate(selections, basis, sourceReader, journalRoot, true, false);
  }

  /** Explicit new representation; legacy handoffs retain their exact context and hashes. */
  public static VerifiedNativeHandoff authenticateIssueGuided(
      java.util.List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceReader,
      java.nio.file.Path journalRoot, boolean includeUseContext) {
    return authenticate(selections, basis, sourceReader, journalRoot, true, includeUseContext);
  }

  /** Authenticate only an exact dependency closure, without rebinding older sources to newer rows. */
  public static VerifiedNativeHandoff authenticateIssueGuidedDelta(
      java.util.List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections,
      VerifiedTaskGraph graph,
      org.sourceanalysis.app.artifact.ModulePublicationReference joint,
      java.util.List<String> targetTaskRefs,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceReader,
      java.nio.file.Path journalRoot, boolean includeUseContext) {
    Objects.requireNonNull(graph, "store-authenticated task graph");
    Objects.requireNonNull(joint, "joint checkpoint");
    if (!(joint.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress))
      throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    if (selections == null || selections.isEmpty()) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    Set<String> selectedOnce = new HashSet<>();
    for (var selection : selections) {
      if (selection == null) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
      for (String ref : selection.selectedTaskRefs())
        if (!selectedOnce.add(ref)) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    }
    ObjectNode directory = combineIssueGuidedRecords(selections);
    ObjectNode graphValue = graph.toJson();
    verifyDeltaOrigins(directory, graphValue, targetTaskRefs);
    Set<String> targets = deltaRefs(targetTaskRefs);
    JsonNode jointHeader = null;
    for (JsonNode checkpoint : directory.path("sourceCheckpoints"))
      if (runtimeCheckpoint(joint).equals(checkpoint.path("checkpointWire"))) {
        if (jointHeader != null) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
        jointHeader = checkpoint.path("header").path("context");
      }
    if (jointHeader == null || !deltaRefs(jointHeader.path("selectedTaskRefs")).equals(targets))
      throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    for (JsonNode task : directory.path("tasks")) if (targets.contains(task.path("taskRef").asText())) {
      JsonNode source = directory.path("sourceCheckpoints").path(task.path("originCheckpointRef").asText());
      if (!runtimeCheckpoint(joint).equals(source.path("checkpointWire")))
        throw new IllegalArgumentException("NATIVE_DELTA_DEPENDENCY_ORIGIN_MISMATCH");
    }
    VerifiedNativeHandoff verified = authenticateIssueGuided(selections, basis, sourceReader, journalRoot, includeUseContext);
    verified.deltaSourceSelection = true;
    return verified;
  }

  /** Pure pre-projection guard; it does not issue source or semantic authority. */
  static void verifyDeltaOrigins(ObjectNode directory, ObjectNode graph,
      java.util.List<String> targetTaskRefs) {
    if (directory == null || graph == null || targetTaskRefs == null
        || !directory.path("sourceKey").equals(graph.path("sourceKey"))
        || !directory.path("sourceCheckpoints").isObject() || !directory.path("tasks").isArray()
        || !directory.path("records").isArray()
        || !graph.path("tasks").isArray()) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    Set<String> targets = deltaRefs(targetTaskRefs);
    java.util.Map<String, JsonNode> graphTasks = new java.util.LinkedHashMap<>();
    for (JsonNode task : graph.path("tasks")) {
      String ref = task.path("taskRef").asText();
      if (ref.isBlank() || graphTasks.putIfAbsent(ref, task) != null || !task.path("dependencyTaskRefs").isArray())
        throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    }
    java.util.Map<String, JsonNode> selected = new java.util.LinkedHashMap<>();
    for (JsonNode task : directory.path("tasks")) {
      String ref = task.path("taskRef").asText();
      JsonNode declared = graphTasks.get(ref);
      if (ref.isBlank() || selected.putIfAbsent(ref, task) != null || declared == null
          || !declared.path("kind").equals(task.path("kind")))
        throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    }
    boolean graphBound = false;
    for (JsonNode source : directory.path("sourceCheckpoints")) {
      JsonNode header = source.path("header").path("context");
      if (!header.path("sourceKey").equals(graph.path("sourceKey"))
          || !header.path("manifestSha256").equals(graph.path("manifestSha256")))
        throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
      if (source.path("checkpoint").equals(graph.path("checkpoint"))) graphBound = true;
    }
    if (!graphBound) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    Set<String> closure = new java.util.LinkedHashSet<>();
    var pending = new java.util.ArrayDeque<String>(targets);
    while (!pending.isEmpty()) {
      String ref = pending.removeFirst();
      if (!closure.add(ref)) continue;
      JsonNode task = graphTasks.get(ref);
      if (task == null) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
      pending.addAll(deltaRefsAllowEmpty(task.path("dependencyTaskRefs")));
    }
    if (!closure.equals(selected.keySet())) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    for (String ref : closure) {
      JsonNode source = directory.path("sourceCheckpoints").path(selected.get(ref).path("originCheckpointRef").asText());
      if (!source.isObject() || !source.path("checkpointWire").isObject())
        throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
      JsonNode context = source.path("header").path("context");
      Set<String> stage = deltaRefs(context.path("selectedTaskRefs"));
      if (!stage.contains(ref)) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
      for (String dependency : deltaRefsAllowEmpty(graphTasks.get(ref).path("dependencyTaskRefs"))) {
        JsonNode targetSource = directory.path("sourceCheckpoints")
            .path(selected.get(dependency).path("originCheckpointRef").asText());
        if (!targetSource.isObject() || !targetSource.path("checkpointWire").isObject())
          throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
        boolean same = source.path("checkpointWire").equals(targetSource.path("checkpointWire"));
        if (stage.contains(dependency)) {
          if (!same) throw new IllegalArgumentException("NATIVE_DELTA_DEPENDENCY_ORIGIN_MISMATCH");
          continue;
        }
        if (same)
          throw new IllegalArgumentException("NATIVE_DELTA_DEPENDENCY_ORIGIN_MISMATCH");
        JsonNode targetContext = targetSource.path("header").path("context");
        boolean matched = false;
        for (JsonNode prior : context.path("prerequisiteRuns")) {
          if (prior.path("checkpoint").equals(targetSource.path("checkpointWire"))
              && prior.path("sourceKey").equals(targetContext.path("sourceKey"))
              && prior.path("useManifestSha256").equals(targetContext.path("manifestSha256"))
              && prior.path("outcomeTaskRefsSha256").asText().equals(hash(targetContext.path("selectedTaskRefs")))) {
            if (matched) throw new IllegalArgumentException("NATIVE_DELTA_DEPENDENCY_ORIGIN_MISMATCH");
            matched = true;
          }
        }
        if (!matched) throw new IllegalArgumentException("NATIVE_DELTA_DEPENDENCY_ORIGIN_MISMATCH");
      }
    }
    for (JsonNode record : directory.path("records")) {
      String owner = record.at("/nativeRef/taskRef").asText();
      if (!selected.containsKey(owner) || !record.path("dependencyRefs").isArray())
        throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
      Set<String> declared = deltaRefsAllowEmpty(graphTasks.get(owner).path("dependencyTaskRefs"));
      for (JsonNode dependency : record.path("dependencyRefs")) {
        String ref = dependency.path("taskRef").asText();
        if (selected.containsKey(ref) && !owner.equals(ref) && !declared.contains(ref))
          throw new IllegalArgumentException("NATIVE_DELTA_DEPENDENCY_ORIGIN_MISMATCH");
      }
    }
  }

  private static Set<String> deltaRefs(java.util.List<String> values) {
    if (values == null || values.isEmpty()) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    Set<String> refs = new java.util.LinkedHashSet<>();
    for (String value : values)
      if (value == null || value.isBlank() || !refs.add(value)) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    return refs;
  }

  private static Set<String> deltaRefs(JsonNode values) {
    Set<String> refs = deltaRefsAllowEmpty(values);
    if (refs.isEmpty()) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    return refs;
  }

  private static Set<String> deltaRefsAllowEmpty(JsonNode values) {
    if (!values.isArray()) throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    Set<String> refs = new java.util.LinkedHashSet<>();
    for (JsonNode value : values)
      if (!value.isTextual() || value.asText().isBlank() || !refs.add(value.asText()))
        throw new IllegalArgumentException("NATIVE_DELTA_SCOPE_INVALID");
    return refs;
  }

  private static VerifiedNativeHandoff authenticate(
      java.util.List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.PreparedVerifiedSourceTextReader sourceReader,
      java.nio.file.Path journalRoot, boolean issueGuided, boolean includeUseContext) {
    Objects.requireNonNull(basis, "source basis"); Objects.requireNonNull(sourceReader, "frozen source Reader");
    ObjectNode directory = issueGuided ? combineIssueGuidedRecords(selections) : combineRecords(selections);
    if (!OntologyPublicationSupport.sourceKeyFor(basis).equals(directory.path("sourceKey").asText())
        || basis.kind() != org.sourceanalysis.app.runtime.SelectedSourceBasis.Kind.PREPARED_V1)
      throw new IllegalArgumentException("NATIVE_SOURCE_BASIS_MISMATCH");
    Set<String> paths = new java.util.TreeSet<>();
    for (var selection : selections) for (var outcome : selection.outcomes().values()) {
      ObjectNode map = outcome.sourceMap();
      if (map == null) continue;
      for (JsonNode locator : map.path("sourceLocators"))
        if (locator.path("path").isTextual() && !locator.path("path").asText().isBlank()) paths.add(locator.path("path").asText());
    }
    if (paths.isEmpty()) throw new IllegalArgumentException("NATIVE_SOURCE_PATHS_UNAVAILABLE");
    var sources = sourceReader.reopen(new org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference(
        basis.preparedSource().publication()), paths.stream().toList());
    ObjectNode packet = N.objectNode().put("schemaVersion", "ontology-native-reading-source-packet")
        .put("sourceAuthentication", "REGISTERED_SLICES_ONLY").put("materialCompleteness", "NOT_PROVEN");
    packet.set("sourceBasis", OntologyPublicationSupport.metadataNode(basis));
    if (includeUseContext) packet.put("useContextRepresentation", USE_CONTEXT_REPRESENTATION);
    ObjectNode taskUnits = packet.putObject("taskCodeUnits"), taskGaps = packet.putObject("taskSourceGaps");
    ObjectNode taskAliases = issueGuided ? packet.putObject("taskSourceAliases") : null;
    ArrayNode unavailable = packet.putArray("unavailable");
    java.util.Map<String, JsonNode> bodies = new java.util.TreeMap<>(), units = new java.util.TreeMap<>();
    ObjectNode provenance = N.objectNode().put("schemaVersion", "ontology-native-handoff-authentication")
        .put("semanticReviewState", "CANDIDATE_UNREVIEWED");
    ObjectNode captures = provenance.putObject("captureReceipts"), taskAuthentication = provenance.putObject("taskAuthentication");
    provenance.put("sourceDocumentCount", sources.documents().size());
    var upstream = new java.util.TreeMap<String, org.sourceanalysis.app.artifact.ArtifactReference>();
    for (var ref : java.util.List.of(sources.capabilityProfileRef(), sources.sourceInventoryRef(), sources.verifiedSnapshotRef()))
      upstream.put(ref.artifactId().value() + ":" + ref.sha256().value(), ref);
    for (var selection : selections) for (var descriptor : selection.descriptors())
      if (Set.of("ontology-single-results.jsonl", "ontology-pair-results.jsonl", "ontology-source-map.jsonl").contains(descriptor.fileName())) {
        var ref = new org.sourceanalysis.app.artifact.ArtifactReference(descriptor.artifactId(), descriptor.sha256());
        upstream.put(ref.artifactId().value() + ":" + ref.sha256().value(), ref);
      }
    ArrayNode upstreamRefs = provenance.putArray("upstreamArtifacts");
    upstream.values().forEach(ref -> upstreamRefs.add(OntologyPublicationSupport.metadataNode(ref)));

    for (var selection : selections) {
      String checkpointRef = "native-checkpoint:" + hash(OntologyPublicationSupport.metadataNode(selection.checkpoint()));
      ArrayNode selectedTasks = N.arrayNode(); selection.selectedTaskRefs().stream().sorted().forEach(selectedTasks::add);
      String chunkRef = "native-chunk:" + hash(selectedTasks);
      ObjectNode checkpointCaptures = captures.has(checkpointRef) ? (ObjectNode) captures.path(checkpointRef) : captures.putObject(checkpointRef);
      if (checkpointCaptures.has(chunkRef)) continue;
      var address = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) selection.checkpoint().address();
      var journal = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(journalRoot, address.runId(),
          address.analysisStepKey() == org.sourceanalysis.app.artifact.AnalysisStepKey.FLOW_INTERPRETATION
              ? "ontology-single-entry" : "ontology-entry-pair");
      ObjectNode raw = matchNativeRawCaptures(selection, journal), prepared = matchSavedPreparedOutcomes(selection, journal, includeUseContext),
          selectedSources = compileReadingSources(selection, basis, sources, issueGuided);
      ObjectNode receipt = checkpointCaptures.putObject(chunkRef);
      receipt.set("taskRefs", selectedTasks); receipt.set("raw", raw); receipt.set("prepared", prepared);
      if (includeUseContext) for (JsonNode task : directory.path("tasks")) {
        for (JsonNode captured : prepared.path("matched")) if (task.path("taskRef").equals(captured.path("taskRef")))
          ((ObjectNode) task.path("readingContext")).set("businessUses", captured.path("businessUses").deepCopy());
      }
      Set<String> rawTasks = new HashSet<>(), preparedTasks = new HashSet<>();
      for (JsonNode row : raw.path("matched")) rawTasks.add(row.path("taskRef").asText());
      for (JsonNode row : prepared.path("matched"))
        if (row.path("preparedSha256").isTextual()) preparedTasks.add(row.path("taskRef").asText());
      for (JsonNode body : selectedSources.path("sourceUnits")) {
        JsonNode old = bodies.putIfAbsent(body.path("sourceRef").asText(), body);
        if (old != null && !old.equals(body)) throw new IllegalArgumentException("NATIVE_SOURCE_SLICE_DRIFT");
      }
      for (JsonNode unit : selectedSources.path("codeUnits")) {
        JsonNode old = units.putIfAbsent(unit.path("unitRef").asText(), unit);
        if (old != null && !old.equals(unit)) throw new IllegalArgumentException("NATIVE_SOURCE_SLICE_DRIFT");
      }
      selectedSources.path("taskCodeUnits").fields().forEachRemaining(e -> taskUnits.set(e.getKey(), e.getValue()));
      selectedSources.path("taskSourceGaps").fields().forEachRemaining(e -> taskGaps.set(e.getKey(), e.getValue()));
      if (issueGuided) selectedSources.path("taskSourceAliases").fields().forEachRemaining(e -> taskAliases.set(e.getKey(), e.getValue()));
      unavailable.addAll((ArrayNode) selectedSources.path("unavailable"));
      for (String task : selection.selectedTaskRefs()) {
        ObjectNode auth = taskAuthentication.putObject(task);
        String reason = !rawTasks.contains(task) ? "RAW_NOT_AUTHENTICATED"
            : !preparedTasks.contains(task) ? "PREPARED_NOT_AUTHENTICATED"
            : !taskUnits.path(task).isArray() || taskUnits.path(task).isEmpty() ? "SOURCE_NOT_AVAILABLE" : null;
        auth.put("readable", reason == null).put("originCheckpointRef", checkpointRef);
        if (reason == null) auth.putNull("reason"); else auth.put("reason", reason);
      }
      if (issueGuided) for (JsonNode record : directory.path("records")) {
        String task = record.at("/nativeRef/taskRef").asText();
        for (JsonNode captured : raw.path("matched")) if (task.equals(captured.path("taskRef").asText())) {
          ObjectNode anchor = ((ObjectNode) record).putObject("originalAnchor");
          anchor.put("sourceBasisKey", directory.path("sourceKey").asText()).put("originalTaskKey", task)
              .put("category", record.at("/nativeRef/category").asText()).put("recordPath", record.at("/nativeRef/path").asText())
              .put("originalPreimageSha256", record.path("nativeValueSha256").asText())
              .put("originalRawSha256", captured.path("rawSha256").asText())
              .put("originalResponseSha256", captured.path("responseFingerprint").asText())
              .put("startedSha256", captured.path("startedSha256").asText());
          anchor.put("stableIdentity", OntologyRecordCorrectionLoop.scopedOriginalIdentity(directory.path("sourceKey").asText(),
              task, record.at("/nativeRef/category").asText(), record.at("/nativeRef/path").asText(), record.path("nativeValue")));
        }
      }
    }
    ArrayNode sourceRows = packet.putArray("sourceUnits"), unitRows = packet.putArray("codeUnits");
    bodies.values().forEach(sourceRows::add); units.values().forEach(unitRows::add);
    provenance.put("sourcePacketSha256", hash(packet)).put("directorySha256", hash(directory));
    return new VerifiedNativeHandoff(basis, directory, packet, provenance, java.util.List.copyOf(upstream.values()), journalRoot);
  }

  /** Store-issued task metadata authority; an external matching hash is not a substitute. */
  public static final class VerifiedTaskGraph {
    private final ObjectNode value;
    private VerifiedTaskGraph(ObjectNode value) { this.value = value; }
    public ObjectNode toJson() { return value.deepCopy(); }
    public org.sourceanalysis.app.artifact.ArtifactReference manifestArtifact() {
      JsonNode ref = value.path("payloadArtifactRef");
      return new org.sourceanalysis.app.artifact.ArtifactReference(
          org.sourceanalysis.app.artifact.ArtifactId.parse(ref.at("/artifactId/value").asText()),
          org.sourceanalysis.app.artifact.Sha256Digest.parse(ref.at("/sha256/value").asText()));
    }
  }

  public static VerifiedTaskGraph authenticateTaskGraph(
      org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore store,
      org.sourceanalysis.app.artifact.ModulePublicationReference checkpoint,
      String expectedSourceKey, String expectedManifestSha256) {
    return new VerifiedTaskGraph(openTaskGraph(store, checkpoint, expectedSourceKey, expectedManifestSha256));
  }

  /** Resolves the digest from the exact Store-authenticated publication, not caller-supplied metadata. */
  public static VerifiedTaskGraph authenticateTaskGraph(
      org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore store,
      org.sourceanalysis.app.artifact.ModulePublicationReference checkpoint,
      String expectedSourceKey) {
    return new VerifiedTaskGraph(openOwnedTaskGraph(store, checkpoint, expectedSourceKey, null));
  }

  /** Reads only task responsibility metadata; Jackson streams recipes into a digest, not a tree. */
  public static ObjectNode openTaskGraph(org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore store,
      org.sourceanalysis.app.artifact.ModulePublicationReference checkpoint,
      String expectedSourceKey, String expectedManifestSha256) {
    if (expectedManifestSha256 == null || !expectedManifestSha256.matches("[0-9a-f]{64}"))
      throw new IllegalArgumentException("NATIVE_TASK_GRAPH_BINDING_INVALID");
    return openOwnedTaskGraph(store, checkpoint, expectedSourceKey, expectedManifestSha256);
  }

  private static ObjectNode openOwnedTaskGraph(org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore store,
      org.sourceanalysis.app.artifact.ModulePublicationReference checkpoint,
      String expectedSourceKey, String expectedManifestSha256) {
    Objects.requireNonNull(store, "canonical store"); Objects.requireNonNull(checkpoint, "LOCAL checkpoint");
    if (!(checkpoint.address() instanceof org.sourceanalysis.app.artifact.AnalysisStepModuleAddress address)
        || address.analysisStepKey() != org.sourceanalysis.app.artifact.AnalysisStepKey.FLOW_INTERPRETATION
        || expectedSourceKey == null || expectedSourceKey.isBlank())
      throw new IllegalArgumentException("NATIVE_TASK_GRAPH_BINDING_INVALID");
    var visits = store.visitVerifiedPayloads(checkpoint, Set.of(OntologyPublicationSupport.MANIFEST_FILE),
        (descriptor, input) -> {
          if (!OntologyPublicationSupport.MANIFEST_TYPE.equals(descriptor.artifactType())
              || !OntologyUsePublicationContract.matchesSchema("ontology-use-task-manifest-v2", descriptor.schemaVersion()))
            throw new IllegalArgumentException("NATIVE_TASK_GRAPH_FORMAT_INVALID");
          return OntologyUsePublicationContract.isSharedManifestSchema(descriptor.schemaVersion())
              ? readSharedTaskGraph(input, expectedSourceKey, expectedManifestSha256, descriptor.artifactId().value(), descriptor.schemaVersion())
              : readTaskGraph(input, expectedSourceKey, expectedManifestSha256);
        });
    if (!visits.receipt().address().equals(checkpoint.address())
        || !OntologyUsePublicationContract.isScopedProducer(visits.receipt().moduleVersion())
        || visits.payloads().size() != 1) throw new IllegalArgumentException("NATIVE_TASK_GRAPH_PUBLICATION_INVALID");
    ObjectNode result = visits.payloads().get(0).value();
    result.set("checkpoint", OntologyPublicationSupport.metadataNode(checkpoint));
    result.put("payloadSha256", visits.payloads().get(0).descriptor().sha256().value());
    var descriptor = visits.payloads().get(0).descriptor();
    result.set("payloadArtifactRef", OntologyPublicationSupport.metadataNode(
        new org.sourceanalysis.app.artifact.ArtifactReference(descriptor.artifactId(), descriptor.sha256())));

    result.put("verifiedBytes", visits.verifiedBytes()).put("streamedBytes", visits.streamedBytes());
    return result;
  }

  private static ObjectNode readSharedTaskGraph(java.io.InputStream input, String source, String manifestSha, String artifactId, String schema)
      throws java.io.IOException {
    var carrier = OntologyPublicationSupport.readSharedUseCarrier(input, schema);
    ObjectNode header = carrier.header();
    Set<String> fields = new HashSet<>(); header.fieldNames().forEachRemaining(fields::add);
    var manifest = carrier.manifest();
    String declared = header.path("nativeManifestSha256").asText();
    if (!fields.equals(Set.of("artifactId", "artifactType", "schemaVersion", "nativeManifestSha256"))
        || !artifactId.equals(header.path("artifactId").asText())
        || !OntologyPublicationSupport.MANIFEST_TYPE.equals(header.path("artifactType").asText())
        || !schema.equals(header.path("schemaVersion").asText())
        || !manifest.canonicalSha256().equals(declared) || !source.equals(manifest.sourceKey())
        || (manifestSha != null && !manifestSha.equals(declared)) || manifest.tasks().isEmpty())
      throw new IllegalArgumentException("NATIVE_TASK_GRAPH_DIGEST_MISMATCH");
    ObjectNode result = N.objectNode().put("schemaVersion", "ontology-native-task-responsibilities")
        .put("sourceKey", source).put("manifestSha256", declared);
    ArrayNode tasks = result.putArray("tasks");
    for (var task : manifest.tasks()) {
      ObjectNode value = tasks.addObject().put("taskRef", task.taskRef()).put("kind", task.kind().name());
      task.entryIds().forEach(value.putArray("entryIds")::add);
      task.useRefs().forEach(value.putArray("useRefs")::add);
      task.dependencyTaskRefs().forEach(value.putArray("dependencyTaskRefs")::add);
    }
    return result;
  }

  private static ObjectNode readTaskGraph(java.io.InputStream input, String source, String manifestSha)
      throws java.io.IOException {
    var factory = com.fasterxml.jackson.core.JsonFactory.builder()
        .enable(com.fasterxml.jackson.core.StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .disable(com.fasterxml.jackson.core.json.JsonWriteFeature.WRITE_HEX_UPPER_CASE)
        .disable(com.fasterxml.jackson.core.json.JsonWriteFeature.ESCAPE_NON_ASCII)
        .disable(com.fasterxml.jackson.core.json.JsonWriteFeature.ESCAPE_FORWARD_SLASHES)
        .enable(com.fasterxml.jackson.core.json.JsonWriteFeature.COMBINE_UNICODE_SURROGATES_IN_UTF8).build();
    var mapper = new com.fasterxml.jackson.databind.ObjectMapper(factory);
    ObjectNode result = N.objectNode().put("schemaVersion", "ontology-native-task-responsibilities")
        .put("sourceKey", source).put("manifestSha256", manifestSha);
    ArrayNode tasks = result.putArray("tasks");
    Set<String> seen = new HashSet<>(); String declared = null, computed = null, actualSource = null;
    try (var parser = factory.createParser(input)) {
      parser.disable(com.fasterxml.jackson.core.JsonParser.Feature.AUTO_CLOSE_SOURCE);
      if (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.START_OBJECT)
        throw new IllegalArgumentException("NATIVE_TASK_GRAPH_FORMAT_INVALID");
      while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
        String field = parser.currentName(); parser.nextToken();
        if ("nativeManifestSha256".equals(field)) declared = parser.getValueAsString();
        else if ("nativeManifestV1".equals(field)) {
          if (parser.currentToken() != com.fasterxml.jackson.core.JsonToken.START_OBJECT)
            throw new IllegalArgumentException("NATIVE_TASK_GRAPH_FORMAT_INVALID");
          java.security.MessageDigest digest;
          try { digest = java.security.MessageDigest.getInstance("SHA-256"); }
          catch (java.security.NoSuchAlgorithmException absent) { throw new IllegalStateException(absent); }
          try (var generator = factory.createGenerator(new java.security.DigestOutputStream(java.io.OutputStream.nullOutputStream(), digest))) {
            generator.setCodec(mapper); generator.writeStartObject();
            while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
              String member = parser.currentName(); generator.writeFieldName(member); parser.nextToken();
              if ("tasks".equals(member)) {
                if (parser.currentToken() != com.fasterxml.jackson.core.JsonToken.START_ARRAY)
                  throw new IllegalArgumentException("NATIVE_TASK_GRAPH_FORMAT_INVALID");
                generator.writeStartArray();
                while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_ARRAY) {
                  if (parser.currentToken() != com.fasterxml.jackson.core.JsonToken.START_OBJECT)
                    throw new IllegalArgumentException("NATIVE_TASK_GRAPH_FORMAT_INVALID");
                  ObjectNode task = N.objectNode(); Set<String> taskFields = new HashSet<>();
                  generator.writeStartObject();
                  while (parser.nextToken() != com.fasterxml.jackson.core.JsonToken.END_OBJECT) {
                    String key = parser.currentName(); taskFields.add(key); generator.writeFieldName(key); parser.nextToken();
                    if ("recipe".equals(key)) generator.copyCurrentStructure(parser);
                    else {
                      if (!Set.of("taskRef", "kind", "entryIds", "useRefs", "dependencyTaskRefs").contains(key))
                        throw new IllegalArgumentException("NATIVE_TASK_GRAPH_FORMAT_INVALID");
                      JsonNode value = mapper.readTree(parser); task.set(key, value); generator.writeTree(value);
                    }
                  }
                  generator.writeEndObject();
                  if (!taskFields.equals(Set.of("taskRef", "kind", "entryIds", "useRefs", "dependencyTaskRefs", "recipe"))
                      || !task.path("taskRef").isTextual() || task.path("taskRef").asText().isBlank()
                      || !Set.of("LOCAL", "REFERENCE", "COMPUTATION", "BUSINESS_BINDING").contains(task.path("kind").asText())
                      || !seen.add(task.path("taskRef").asText()))
                    throw new IllegalArgumentException("NATIVE_TASK_GRAPH_TASK_INVALID");
                  for (String refs : java.util.List.of("entryIds", "useRefs", "dependencyTaskRefs")) {
                    if (!task.path(refs).isArray()) throw new IllegalArgumentException("NATIVE_TASK_GRAPH_TASK_INVALID");
                    Set<String> unique = new HashSet<>();
                    for (JsonNode ref : task.path(refs)) if (!ref.isTextual() || ref.asText().isBlank() || !unique.add(ref.asText()))
                      throw new IllegalArgumentException("NATIVE_TASK_GRAPH_TASK_INVALID");
                  }
                  tasks.add(task);
                }
                generator.writeEndArray();
              } else if ("sourceKey".equals(member)) {
                actualSource = parser.getValueAsString(); generator.copyCurrentStructure(parser);
              } else generator.copyCurrentStructure(parser);
            }
            generator.writeEndObject();
          }
          computed = java.util.HexFormat.of().formatHex(digest.digest());
        } else parser.skipChildren();
      }
      if (parser.nextToken() != null || !source.equals(actualSource)
          || declared == null || !declared.matches("[0-9a-f]{64}") || !declared.equals(computed)
          || (manifestSha != null && !manifestSha.equals(declared)) || tasks.isEmpty())
        throw new IllegalArgumentException("NATIVE_TASK_GRAPH_DIGEST_MISMATCH");
    }
    result.put("manifestSha256", declared);
    return result;
  }

  /**
   * Unions bounded authenticated chunks by exact task/origin identity. Checkpoints are indexed
   * once, not copied into every semantic member; display labels are never identity keys.
   */
  public static ObjectNode combineRecords(
      java.util.List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections) {
    return combineRecords(selections, false);
  }

  public static ObjectNode combineIssueGuidedRecords(
      java.util.List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections) {
    return combineRecords(selections, true);
  }

  private static ObjectNode combineRecords(
      java.util.List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections, boolean issueGuided) {
    if (selections == null || selections.isEmpty())
      throw new IllegalArgumentException("NATIVE_SELECTIONS_REQUIRED");
    ObjectNode result = N.objectNode().put("schemaVersion", issueGuided
        ? "ontology-issue-guided-native-handoff" : "ontology-native-first-reading-handoff")
        .put("sourceAuthentication", "PUBLICATION_ONLY");
    ObjectNode checkpoints = result.putObject("sourceCheckpoints");
    java.util.Map<String, ObjectNode> tasks = new java.util.TreeMap<>(), records = new java.util.TreeMap<>();
    java.util.Map<String, String> origins = new java.util.HashMap<>();
    String source = null, scope = null;
    for (var selection : selections) {
      Objects.requireNonNull(selection, "authenticated native chunk");
      ObjectNode selected = issueGuided ? selectIssueGuidedRecords(selection) : selectRecords(selection);
      String currentSource = selected.path("sourceKey").asText(), currentScope = selected.path("scopeReceiptSha256").asText();
      if (source == null) { source = currentSource; scope = currentScope; }
      else if (!source.equals(currentSource) || !scope.equals(currentScope))
        throw new IllegalArgumentException("NATIVE_SELECTION_BASIS_MISMATCH");
      String checkpointRef = "native-checkpoint:" + hash(selected.path("checkpoint"));
      if (!checkpoints.has(checkpointRef)) {
        ObjectNode binding = checkpoints.putObject(checkpointRef);
        binding.set("checkpoint", selected.path("checkpoint").deepCopy());
        binding.set("checkpointWire", runtimeCheckpoint(selection.checkpoint()));
        binding.set("header", selection.header());
      }
      for (JsonNode row : selected.path("tasks")) {
        String task = row.path("taskRef").asText();
        String previous = origins.putIfAbsent(task, checkpointRef);
        ObjectNode value = ((ObjectNode) row).deepCopy().put("originCheckpointRef", checkpointRef);
        ObjectNode old = tasks.putIfAbsent(task, value);
        if (previous != null && (!previous.equals(checkpointRef) || !hash(old).equals(hash(value))))
          throw new IllegalArgumentException("NATIVE_TASK_ORIGIN_CONFLICT");
      }
      for (JsonNode row : selected.path("records")) {
        ObjectNode value = ((ObjectNode) row).deepCopy().put("originCheckpointRef", checkpointRef);
        String ref = value.path("recordRef").asText();
        ObjectNode old = records.putIfAbsent(ref, value);
        if (old != null && !hash(old).equals(hash(value)))
          throw new IllegalArgumentException("NATIVE_RECORD_ORIGIN_CONFLICT");
      }
    }
    // When a catalog is included, its declared LOCAL prerequisite must be one of these exact
    // publication receipts. Having the same source/name does not establish this relationship.
    for (JsonNode binding : checkpoints) {
      JsonNode checkpoint = binding.path("checkpoint");
      if (!checkpoint.at("/address/analysisStepKey").asText().equals("REPOSITORY_KNOWLEDGE")) continue;
      JsonNode context = binding.at("/header/context");
      boolean independentComputation = "COMPUTATION".equals(context.path("readingKind").asText())
          || (context.path("readingKind").isNull() && !context.has("stageKinds") && !context.has("stageProfile"));
      if (independentComputation && context.path("prerequisiteRuns").isArray()
          && context.path("prerequisiteRuns").isEmpty()) continue;
      boolean found = false;
      for (JsonNode prerequisite : binding.at("/header/context/prerequisiteRuns")) {
        for (JsonNode parent : checkpoints) {
          if (parent.at("/checkpoint/address/analysisStepKey").asText().equals("FLOW_INTERPRETATION")
              && parent.path("checkpointWire").equals(prerequisite.path("checkpoint"))
              && source.equals(prerequisite.path("sourceKey").asText())
              && parent.at("/header/context/manifestSha256").asText()
                  .equals(prerequisite.path("useManifestSha256").asText())
              && hash(parent.at("/header/context/selectedTaskRefs"))
                  .equals(prerequisite.path("outcomeTaskRefsSha256").asText())) found = true;
        }
      }
      if (!found) throw new IllegalArgumentException("NATIVE_PREREQUISITE_CHECKPOINT_MISSING");
    }
    result.put("sourceKey", source).put("scopeReceiptSha256", scope);
    ArrayNode taskRows = result.putArray("tasks"), recordRows = result.putArray("records");
    tasks.values().forEach(taskRows::add);
    records.values().stream().sorted(java.util.Comparator
        .comparing((ObjectNode row) -> row.at("/nativeRef/taskRef").asText())
        .thenComparing(row -> row.at("/nativeRef/category").asText())
        .thenComparing(row -> row.at("/nativeRef/path").asText())).forEach(recordRows::add);
    return result;
  }

  /** Selects complete typed locations without opening the manifest or recursively copying jobs. */
  public static ObjectNode selectRecords(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection) {
    Objects.requireNonNull(selection, "store-authenticated selection");
    ObjectNode out = N.objectNode().put("schemaVersion", "ontology-native-first-reading-records")
        .put("sourceAuthentication", "PUBLICATION_ONLY");
    out.set("checkpoint", OntologyPublicationSupport.metadataNode(selection.checkpoint()));
    ObjectNode header = selection.header();
    out.put("sourceKey", header.path("context").path("sourceKey").asText());
    out.put("scopeReceiptSha256", header.path("context").path("scopeReceiptSha256").asText());
    ArrayNode tasks = out.putArray("tasks"), records = out.putArray("records");
    Set<String> addresses = new HashSet<>();
    selection.outcomes().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
        .forEach(entry -> {
          var outcome = entry.getValue();
          ObjectNode task = tasks.addObject().put("taskRef", entry.getKey())
              .put("kind", outcome.kind().name()).put("status", outcome.status().name())
              .put("inputFingerprint", outcome.inputFingerprint())
              .put("responseFingerprint", outcome.responseFingerprint())
              .put("structureValid", outcome.structureValid())
              .put("contractComplete", outcome.contractComplete());
          ObjectNode map = outcome.sourceMap();
          if (map == null) task.putNull("sourceMapSha256");
          else task.put("sourceMapSha256", hash(map));
          ObjectNode context = task.putObject("readingContext");
          for (String[] field : new String[][] {{"useFirstEntityCatalog", "entityAliases"},
              {"useFirstEndpointCatalog", "endpointScopes"}, {"availableBindings", "relationBindings"}}) {
            JsonNode supplied = map == null ? null : map.get(field[0]);
            if (supplied == null || supplied.isNull()) context.putObject(field[1]);
            else context.set(field[1], supplied.deepCopy());
          }
          if (outcome.response().isEmpty()) {
            task.put("disposition", "NO_PARSED_RESPONSE");
            return;
          }
          ObjectNode response = outcome.response().orElseThrow().toJson();
          java.util.List<org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef> directory;
          try {
            directory = OntologyUsePrerequisites.completeRecordDirectory(outcome.response().orElseThrow());
          } catch (IllegalArgumentException unsupportedDirectory) {
            // Keep the exact saved answer address, but do not guess locations in unsupported wire.
            task.put("disposition", "UNAVAILABLE_RECORD_DIRECTORY");
            return;
          }
          task.put("disposition", directory.isEmpty() ? "NO_REGISTERED_RECORDS" : "CANDIDATE_RECORDS");
          for (var reference : directory) {
            JsonNode value = response.at(reference.path());
            if (!value.isObject()) throw new IllegalArgumentException("NATIVE_RECORD_VALUE_INVALID");
            ObjectNode identity = N.objectNode();
            identity.set("checkpoint", out.path("checkpoint"));
            identity.set("nativeRef", reference.toJson());
            identity.put("responseFingerprint", outcome.responseFingerprint());
            String address = "native-record:" + hash(identity);
            if (!addresses.add(address)) throw new IllegalArgumentException("NATIVE_RECORD_DUPLICATE");
            ObjectNode record = records.addObject().put("recordRef", address)
                .put("category", reference.category())
                .put("semanticReviewState", "CANDIDATE_UNREVIEWED")
                .put("nativeValueSha256", hash(value));
            record.set("nativeRef", reference.toJson());
            record.set("nativeValue", value.deepCopy());
            ArrayNode dependencies = typedDependencies(value);
            if (reference.category().equals("relations") && value.has("direction")) {
              try {
                ObjectNode endpoints = projectDirectionOnlyEndpoints(reference.path(), (ObjectNode) value, response, context);
                record.set("projectionReferences", endpoints);
                Set<String> seen = new HashSet<>();
                for (JsonNode dependency : dependencies) seen.add(hash(dependency));
                for (JsonNode dependency : endpoints) if (seen.add(hash(dependency))) dependencies.add(dependency.deepCopy());
              } catch (IllegalArgumentException unresolved) {
                record.put("projectionIssue", "DIRECTION_ENDPOINT_MAPPING_INVALID");
              }
            }
            record.set("dependencyRefs", dependencies);
          }
        });
    var counts = selection.readCounts();
    out.putObject("io").put("verifiedBytes", counts.verifiedBytes())
        .put("streamedBytes", counts.streamedBytes()).put("retainedRowBytes", counts.retainedRowBytes());
    return out;
  }

  /**
   * New strategy only: retain the exact validator evidence without changing any legacy bytes.
   * This remains a candidate directory, not a source or semantic adoption certificate.
   */
  public static ObjectNode selectIssueGuidedRecords(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection) {
    ObjectNode result = selectRecords(selection);
    result.put("schemaVersion", "ontology-issue-guided-native-records");
    java.util.Map<String, ObjectNode> tasks = new java.util.HashMap<>();
    for (JsonNode value : result.path("tasks")) tasks.put(value.path("taskRef").asText(), (ObjectNode) value);
    for (var entry : selection.outcomes().entrySet()) {
      String taskRef = entry.getKey(); ObjectNode report = entry.getValue().validation();
      ObjectNode task = tasks.get(taskRef);
      if (task == null) throw new IllegalArgumentException("NATIVE_ISSUE_TASK_MISSING");
      String reportSha = hash(report); task.put("validationSha256", reportSha);
      ArrayNode unmapped = task.putArray("unmappedDiagnostics");
      java.util.List<ObjectNode> members = new java.util.ArrayList<>();
      for (JsonNode value : result.path("records"))
        if (taskRef.equals(value.at("/nativeRef/taskRef").asText())) members.add((ObjectNode) value);
      for (ObjectNode member : members) member.putArray("issues");
      var diagnosticOwners = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseValidationReport.recordDiagnosticOwners(
          report, taskRef, entry.getValue().response().map(value -> value.toJson()).orElse(null));
      int diagnosticIndex = -1;
      for (JsonNode diagnostic : report.path("diagnostics")) {
        diagnosticIndex++;
        String path = diagnostic.path("targetRef").asText(); boolean mapped = false;
        var declaredOwner = diagnosticOwners.get(diagnosticIndex);
        for (ObjectNode member : members) {
          String recordPath = member.at("/nativeRef/path").asText();
          if (declaredOwner != null
              ? !declaredOwner.toJson().equals(member.path("nativeRef"))
              : !path.equals(recordPath) && !path.startsWith(recordPath + "/")) continue;
          ObjectNode issue = ((ArrayNode) member.path("issues")).addObject();
          ObjectNode identity = N.objectNode().put("recordRef", member.path("recordRef").asText())
              .put("code", diagnostic.path("code").asText()).put("fieldPath", path);
          if (declaredOwner != null) identity.put("diagnosticSha256", hash(diagnostic));
          issue.put("issueRef", "native-issue:" + hash(identity)).put("fieldPath", path)
              .put("authorKind", "PROGRAM_VALIDATOR").put("validationSha256", reportSha);
          for (String field : java.util.List.of("code", "layer", "severity", "expected", "actual", "sourceRefs"))
            if (diagnostic.has(field)) issue.set(field, diagnostic.path(field).deepCopy());
          mapped = true;
        }
        if (!mapped) unmapped.add(diagnostic.deepCopy());
      }
      boolean unknownError = false;
      for (JsonNode diagnostic : unmapped)
        if ("ERROR".equals(diagnostic.path("severity").asText())) unknownError = true;
      for (ObjectNode member : members) {
        JsonNode ref = member.path("nativeRef");
        boolean isolated = containsExactReference(report.path("isolatedRecords"), ref);
        boolean valid = containsExactReference(report.path("validReferenceCatalog"), ref);
        String state = unknownError ? "UNMAPPED_DIAGNOSTIC" : isolated ? "ISOLATED"
            : valid ? "VALID_FOR_REVIEW" : "UNCLASSIFIED";
        member.put("recordValidationState", state).put("validationSha256", reportSha);
      }
    }
    return result;
  }

  private static boolean containsExactReference(JsonNode values, JsonNode reference) {
    if (!values.isArray()) return false;
    for (JsonNode value : values) if (value.equals(reference)) return true;
    return false;
  }

  /**
   * Produces a candidate view using only schema-defined scalar fields and exact typed references.
   * This is preparation data, not a published/adopted view or a source-authority certificate.
   */
  public static ObjectNode prepareCurrentView(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection) {
    return projectCurrentView(selectRecords(selection));
  }

  /** Consumes authenticated chunks through the same closed record projection. */
  public static ObjectNode prepareCurrentView(
      java.util.List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections) {
    return projectCurrentView(combineRecords(selections));
  }

  /** Resolves only the two keys selected in this exact binding; no semantic inference. */
  private static ObjectNode projectDirectionOnlyEndpoints(String path, ObjectNode value,
      ObjectNode response, ObjectNode context) {
    String[] tokens = path.substring(1).split("/", -1);
    if (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef.isCanonicalPointer(path)
        || tokens.length != 5 || !Set.of("comparisons", "linkResults").contains(tokens[0])
        || !"bindings".equals(tokens[2]) || !tokens[3].matches("0|[1-9][0-9]*")
        || !"relation".equals(tokens[4]) || !response.at(path).equals(value)
        || value.has("fromEntityRef") || value.has("toEntityRef"))
      throw new IllegalArgumentException("NATIVE_DIRECTION_BINDING_INVALID");
    String direction = value.path("direction").asText();
    if (!Set.of("FIRST_TO_SECOND", "SECOND_TO_FIRST").contains(direction))
      throw new IllegalArgumentException("NATIVE_DIRECTION_INVALID");
    boolean source = tokens[0].equals("comparisons");
    JsonNode binding = response.at(path.substring(0, path.lastIndexOf('/')));
    String scopeKey = tokens[1].replace("~1", "/").replace("~0", "~");
    JsonNode scope = context.path("endpointScopes").path(scopeKey);
    JsonNode[] ends = new JsonNode[2];
    for (int i = 0; i < 2; i++) {
      String key = binding.path(source ? (i == 0 ? "sourceEntityKey" : "currentEntityKey")
          : (i == 0 ? "leftEntityKey" : "rightEntityKey")).asText();
      JsonNode ref = context.path("entityAliases").path(key);
      JsonNode allowed = scope.path(source ? (i == 0 ? "candidateDefinitions" : "currentDefinitions")
          : (i == 0 ? "leftDefinitions" : "rightDefinitions")).path(key);
      if (key.isBlank() || !ref.isObject() || ref.size() != 3 || !ref.equals(allowed)
          || !"entities".equals(ref.path("category").asText()) || ref.path("taskRef").asText().isBlank()
          || !ref.path("path").asText().matches("/ontology/entities/(0|[1-9][0-9]*)"))
        throw new IllegalArgumentException("NATIVE_DIRECTION_ALIAS_NOT_IN_SCOPE");
      ends[i] = ref;
    }
    return projectDirectionPair(direction, ends[0], ends[1]);
  }

  /** Mechanical readback only. Source authority comes from the issuing handoff and is rebuilt on reopen. */
  public static ObjectNode projectSourceDirectionEndpoints(ObjectNode context, ObjectNode relation) {
    if (context == null || relation == null || context.size() != 8
        || !context.has("reference") || !(context.path("reference").isObject() || context.path("reference").isNull()))
      throw new IllegalArgumentException("NATIVE_DIRECTION_CONTEXT_INVALID");
    Set<String> fields = new HashSet<>(); context.fieldNames().forEachRemaining(fields::add);
    if (!fields.equals(Set.of("bindingPath", "firstAlias", "secondAlias", "firstRef", "secondRef", "reference", "sourceMapSha256", "contextSha256")))
      throw new IllegalArgumentException("NATIVE_DIRECTION_CONTEXT_INVALID");
    ObjectNode unsigned = context.deepCopy(); unsigned.remove("contextSha256");
    if (!hash(unsigned).equals(context.path("contextSha256").asText())
        || !context.path("sourceMapSha256").asText().matches("[0-9a-f]{64}")
        || !org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef.isCanonicalPointer(context.path("bindingPath").asText()))
      throw new IllegalArgumentException("NATIVE_DIRECTION_CONTEXT_DRIFT");
    String[] parts = context.path("bindingPath").asText().substring(1).split("/", -1);
    if (parts.length != 4 || !Set.of("comparisons", "linkResults").contains(parts[0])
        || !"bindings".equals(parts[2]) || !parts[3].matches("0|[1-9][0-9]*"))
      throw new IllegalArgumentException("NATIVE_DIRECTION_BINDING_INVALID");
    for (String name : java.util.List.of("firstAlias", "secondAlias"))
      if (!context.path(name).isTextual() || context.path(name).asText().isBlank())
        throw new IllegalArgumentException("NATIVE_DIRECTION_ALIAS_NOT_IN_SCOPE");
    for (String name : java.util.List.of("firstRef", "secondRef")) {
      JsonNode ref = context.path(name);
      if (!ref.isObject() || ref.size() != 3 || !"entities".equals(ref.path("category").asText())
          || !ref.path("taskRef").isTextual() || ref.path("taskRef").asText().isBlank()
          || !ref.path("path").asText().matches("/ontology/entities/(0|[1-9][0-9]*)"))
        throw new IllegalArgumentException("NATIVE_DIRECTION_ALIAS_NOT_IN_SCOPE");
    }
    if (relation.has("fromEntityRef") || relation.has("toEntityRef"))
      throw new IllegalArgumentException("NATIVE_DIRECTION_BINDING_INVALID");
    return projectDirectionPair(relation.path("direction").asText(), context.path("firstRef"), context.path("secondRef"));
  }

  private static ObjectNode projectDirectionPair(String direction, JsonNode first, JsonNode second) {
    if (!Set.of("FIRST_TO_SECOND", "SECOND_TO_FIRST").contains(direction))
      throw new IllegalArgumentException("NATIVE_DIRECTION_INVALID");
    boolean forward = "FIRST_TO_SECOND".equals(direction);
    ObjectNode projected = N.objectNode();
    projected.set("fromEntityRef", (forward ? first : second).deepCopy());
    projected.set("toEntityRef", (forward ? second : first).deepCopy());
    return projected;
  }

  private static ObjectNode projectCurrentView(ObjectNode source) {
    ObjectNode view = N.objectNode().put("schemaVersion", "ontology-native-first-reading-view")
        .put("projectionState", "CANDIDATE_UNREVIEWED")
        .put("sourceAuthentication", "PUBLICATION_ONLY");
    if (source.has("checkpoint")) view.set("checkpoint", source.path("checkpoint").deepCopy());
    if (source.has("sourceCheckpoints")) view.set("sourceCheckpoints", source.path("sourceCheckpoints").deepCopy());
    view.set("tasks", source.path("tasks").deepCopy());
    ObjectNode effective = view.putObject("effectiveCatalog");
    ArrayNode records = effective.putArray("records"), auxiliary = view.putArray("auxiliaryRecords"),
        issues = view.putArray("projectionIssues");
    java.util.Map<String, String> references = new java.util.HashMap<>();
    for (JsonNode row : source.path("records"))
      references.put(hash(row.path("nativeRef")), row.path("recordRef").asText());
    Set<String> business = Set.of("entities", "identities", "properties", "relations", "actions",
        "rules", "processes", "dimensions", "measures", "metrics");
    for (String category : business)
      effective.putArray(category.equals("entities") ? "objects" : category);
    ArrayNode origins = view.putArray("origins");
    for (JsonNode row : source.path("records")) {
      String category = row.path("category").asText(), id = row.path("recordRef").asText();
      if (!business.contains(category)) { auxiliary.add(row.deepCopy()); continue; }
      ObjectNode value = ((ObjectNode) row.path("nativeValue")).deepCopy();
      String kind = category.equals("entities") ? "objects" : category;
      if (value.has("id") || value.has("kind")) {
        issues.addObject().put("recordRef", id).put("reason", "RESERVED_PROJECTION_FIELD");
        auxiliary.add(row.deepCopy()); continue;
      }
      value.put("id", id).put("kind", kind);
      if (row.has("projectionIssue")) issues.addObject().put("recordRef", id)
          .put("reason", row.path("projectionIssue").asText());
      if (!value.has("name") && value.path("businessName").isTextual())
        value.set("name", value.path("businessName").deepCopy());
      if (!value.has("meaning") && value.path("businessMeaning").isTextual())
        value.set("meaning", value.path("businessMeaning").deepCopy());
      for (String[] mapping : new String[][] {{"ownerEntityRef", "ownerRef"},
          {"fromEntityRef", "fromRef"}, {"toEntityRef", "toRef"}}) {
        JsonNode typed = value.has(mapping[0]) ? value.path(mapping[0])
            : row.path("projectionReferences").path(mapping[0]);
        if (!typed.isMissingNode() && !typed.isNull()) {
          String target = references.get(hash(typed));
          if (target == null) issues.addObject().put("recordRef", id)
              .put("field", mapping[0]).put("reason", "DEPENDENCY_NOT_SELECTED");
          else value.put(mapping[1], target);
        }
      }
      if (category.equals("metrics") && value.path("formula").path("operands").isArray()) {
        ArrayNode inputs = value.putArray("inputRefs");
        for (JsonNode operand : value.path("formula").path("operands")) {
          JsonNode typed = operand.path("ref");
          if (typed.isMissingNode() || typed.isNull()) continue;
          String target = references.get(hash(typed));
          if (target != null) inputs.add(target); // multiplicity and source operand order matter
          else issues.addObject().put("recordRef", id).put("field", "formula.operands")
              .put("reason", "DEPENDENCY_NOT_SELECTED");
        }
      }
      records.add(value);
      if (effective.path(kind).isArray()) ((ArrayNode) effective.path(kind)).add(value.deepCopy());
      ObjectNode origin = origins.addObject().put("recordRef", id)
          .put("nativeValueSha256", row.path("nativeValueSha256").asText());
      origin.set("nativeRef", row.path("nativeRef").deepCopy());
    }
    return view;
  }

  /**
   * Matches saved first-layer starts/raw against publication values without changing any ledger.
   * The returned comparisons establish neither frozen-source closure nor PATCH permissions.
   */
  public static ObjectNode matchNativeRawCaptures(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection,
      org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore journal) {
    Objects.requireNonNull(selection, "store-authenticated selection");
    Objects.requireNonNull(journal, "native journal");
    var address = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) selection.checkpoint().address();
    String phase = address.analysisStepKey() == org.sourceanalysis.app.artifact.AnalysisStepKey.FLOW_INTERPRETATION
        ? "ontology-single-entry" : "ontology-entry-pair";
    if (!journal.isBoundTo(address.runId(), phase))
      throw new IllegalArgumentException("NATIVE_RAW_JOURNAL_MISMATCH");
    ObjectNode report = N.objectNode().put("schemaVersion", "ontology-native-raw-comparisons")
        .put("sourceAuthentication", "SOURCE_PENDING");
    ArrayNode matched = report.putArray("matched"), unavailable = report.putArray("unavailable");
    selection.outcomes().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(entry -> {
      var outcome = entry.getValue();
      String key = OntologyPublicationSupport.sha256Hex(outcome.taskRef().getBytes(java.nio.charset.StandardCharsets.UTF_8));
      String reason = null;
      var started = journal.readOntologyStarted(key);
      var raw = journal.readOntologyRaw(key);
      if (outcome.response().isEmpty()) reason = "NO_PARSED_RESPONSE";
      else if (outcome.completeMetadata().path("reused").asBoolean(false)) reason = "REUSED_WITHOUT_NEW_NATIVE_START";
      else if (started.isEmpty() || raw.isEmpty()) reason = "RAW_OR_START_UNAVAILABLE";
      else if (!"ontology-started-v1".equals(started.get().path("schemaVersion").asText())
          || !outcome.taskRef().equals(started.get().path("taskRef").asText())
          || !outcome.inputFingerprint().equals(started.get().path("fingerprint").asText()))
        reason = "START_FINGERPRINT_MISMATCH";
      else if (raw.get().status() != org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.Status.COMPLETE)
        reason = "RAW_CAPTURE_INCOMPLETE";
      else {
        JsonNode parsed = null;
        try { parsed = JSON.parseStrictJson(raw.get().capturedUtf8()); }
        catch (IllegalArgumentException invalidJson) { reason = "RAW_JSON_INVALID"; }
        if (parsed != null && (!outcome.responseFingerprint().equals(hash(parsed))
            || !parsed.equals(outcome.response().orElseThrow().toJson()))) reason = "RAW_RESPONSE_MISMATCH";
      }
      if (reason != null) unavailable.addObject().put("taskRef", outcome.taskRef()).put("reason", reason);
      else matched.addObject().put("taskRef", outcome.taskRef()).put("jobKey", key)
          .put("rawSha256", OntologyPublicationSupport.sha256Hex(raw.orElseThrow().capturedUtf8().copyToByteArray()))
          .put("startedSha256", hash(started.orElseThrow()))
          .put("responseFingerprint", outcome.responseFingerprint());
    });
    return report;
  }

  /**
   * Checks the original private prepared capture with its existing strict codec, then compares
   * the complete published value and source map. No private packet is retained in the receipt.
   * Frozen source and independent semantic review remain separate requirements.
   */
  public static ObjectNode matchSavedPreparedOutcomes(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection,
      org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore journal) {
    return matchSavedPreparedOutcomes(selection, journal, false);
  }

  private static ObjectNode matchSavedPreparedOutcomes(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection,
      org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore journal, boolean includeUseContext) {
    Objects.requireNonNull(selection, "store-authenticated selection");
    Objects.requireNonNull(journal, "native journal");
    var address = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) selection.checkpoint().address();
    String phase = address.analysisStepKey() == org.sourceanalysis.app.artifact.AnalysisStepKey.FLOW_INTERPRETATION
        ? "ontology-single-entry" : "ontology-entry-pair";
    if (!journal.isBoundTo(address.runId(), phase))
      throw new IllegalArgumentException("NATIVE_RAW_JOURNAL_MISMATCH");
    ObjectNode report = N.objectNode().put("schemaVersion", "ontology-native-prepared-comparisons")
        .put("sourceAuthentication", "SOURCE_PENDING");
    ArrayNode matched = report.putArray("matched"), unavailable = report.putArray("unavailable");
    selection.outcomes().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(entry -> {
      var outcome = entry.getValue();
      String key = OntologyPublicationSupport.sha256Hex(outcome.taskRef().getBytes(java.nio.charset.StandardCharsets.UTF_8));
      var saved = journal.readOntologyOutcome(key);
      if (saved.isEmpty()) {
        unavailable.addObject().put("taskRef", entry.getKey()).put("reason", "PRIVATE_OUTCOME_UNAVAILABLE");
        return;
      }
      org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome original;
      org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome publication;
      try {
        original = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome.fromJson(saved.get());
        publication = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome.from(original);
      } catch (IllegalArgumentException invalidPrivateWire) {
        unavailable.addObject().put("taskRef", entry.getKey()).put("reason", "PRIVATE_OUTCOME_INVALID");
        return;
      }
      if (!hash(publication.toJson()).equals(hash(outcome.toJson()))
          || !Objects.equals(publication.sourceMap() == null ? null : hash(publication.sourceMap()),
              outcome.sourceMap() == null ? null : hash(outcome.sourceMap()))) {
        unavailable.addObject().put("taskRef", entry.getKey()).put("reason", "PRIVATE_PUBLICATION_MISMATCH");
        return;
      }
      ArrayNode uses = null;
      if (includeUseContext) {
        try { uses = capturedBusinessUses(original.preparedSnapshot(), entry.getKey()); }
        catch (IllegalArgumentException missingContext) {
          unavailable.addObject().put("taskRef", entry.getKey()).put("reason", "PREPARED_USE_CONTEXT_UNAVAILABLE");
          return;
        }
      }
      ObjectNode receipt = matched.addObject().put("taskRef", entry.getKey())
          .put("privateOutcomeSha256", hash(saved.get()));
      if (includeUseContext) receipt.set("businessUses", uses);
      ObjectNode prepared = original.preparedSnapshot();
      if (prepared == null) receipt.putNull("preparedSha256");
      else receipt.put("preparedSha256", hash(prepared));
      if (outcome.sourceMap() == null) receipt.putNull("sourceMapSha256");
      else receipt.put("sourceMapSha256", hash(outcome.sourceMap()));
    });
    return report;
  }

  /** A deterministic projection only; the caller must first authenticate the private outcome. */
  private static ArrayNode matchingSourceSelectionOrigins(String leftTask,ObjectNode left,String rightTask,ObjectNode right) {
    ArrayNode result=N.arrayNode();ArrayNode a=physicalSelectionOrigins(leftTask,left),b=physicalSelectionOrigins(rightTask,right);
    for(JsonNode x:a)for(JsonNode y:b)if(x.path("physicalOrigin").equals(y.path("physicalOrigin"))) {
      ObjectNode proof=result.addObject().put("leftTaskRef",leftTask).put("rightTaskRef",rightTask)
          .put("leftSelectionRef",x.path("selectionRef").asText()).put("rightSelectionRef",y.path("selectionRef").asText());
      proof.set("physicalOrigin",x.path("physicalOrigin").deepCopy());proof.put("semanticIdentity","NOT_INFERRED");
    }
    return result;
  }
  private static ArrayNode physicalSelectionOrigins(String task,ObjectNode prepared) {
    ArrayNode uses=capturedBusinessUses(prepared,task);JsonNode input=JSON.parseCanonical(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(
        java.util.Base64.getDecoder().decode(prepared.at("/request/untrustedInputBase64").asText())));
    ArrayNode origins=N.arrayNode();Set<String> seen=new HashSet<>();
    for(JsonNode use:uses)if("SOURCE_SELECTION".equals(use.path("role").asText())) {
      String selection=use.path("selectionRef").asText();if(!seen.add(selection))continue;
      JsonNode alias=null,inventory=null;for(JsonNode row:prepared.at("/sourceMap/aliases/selections"))if(selection.equals(row.path("alias").asText())) {
        if(alias!=null)throw new IllegalArgumentException("NATIVE_SELECTION_ALIAS_AMBIGUOUS");alias=row;
      }
      for(JsonNode row:input.path("selectionInventory"))if(selection.equals(row.path("selectionKey").asText())) {
        if(inventory!=null)throw new IllegalArgumentException("NATIVE_SELECTION_INVENTORY_AMBIGUOUS");inventory=row;
      }
      if(alias==null || inventory==null || alias.path("original").asText().isBlank() || alias.path("pageContext").asText().isBlank())continue;
      Set<String> shas=new HashSet<>();for(JsonNode locator:prepared.at("/sourceMap/sourceLocators"))
        if(use.path("pagePath").equals(locator.path("path")))shas.add(locator.path("sha256").asText());
      if(shas.size()!=1 || !shas.iterator().next().matches("[0-9a-f]{64}"))continue;
      ObjectNode origin=origins.addObject().put("selectionRef",selection).putObject("physicalOrigin");
      origin.put("original",alias.path("original").asText()).put("pageContext",alias.path("pageContext").asText())
          .put("pageSha256",shas.iterator().next()).put("pagePath",use.path("pagePath").asText()).put("instanceKey",use.path("instanceKey").asText());
      if(use.path("instanceKey").asText().isBlank())throw new IllegalArgumentException("NATIVE_SELECTION_INSTANCE_MISSING");
      for(String field:java.util.List.of("actualArguments","formalParameters","argumentBindings")) {
        if(!inventory.path(field).isArray())throw new IllegalArgumentException("NATIVE_SELECTION_ARGUMENTS_MISSING");origin.set(field,inventory.path(field).deepCopy());
      }
    }
    return origins;
  }

  static ArrayNode capturedBusinessUses(ObjectNode prepared, String taskRef) {
    if (prepared == null || !taskRef.equals(prepared.path("taskRef").asText()))
      throw new IllegalArgumentException("NATIVE_PREPARED_USE_CONTEXT_MISMATCH");
    JsonNode input;
    try {
      input = JSON.parseCanonical(org.sourceanalysis.app.artifact.ImmutableBytes.copyOf(java.util.Base64.getDecoder()
          .decode(prepared.at("/request/untrustedInputBase64").asText())));
    } catch (IllegalArgumentException malformed) { throw new IllegalArgumentException("NATIVE_PREPARED_USE_CONTEXT_INVALID", malformed); }
    if (!taskRef.equals(input.at("/task/taskRef").asText()) || !(input.get("uses") instanceof ArrayNode uses))
      throw new IllegalArgumentException("NATIVE_PREPARED_USE_CONTEXT_MISMATCH");
    Set<String> seen = new HashSet<>();
    for (JsonNode use : uses) if (!use.isObject() || !use.path("useRef").isTextual()
        || use.path("useRef").asText().isBlank() || !seen.add(use.path("useRef").asText())
        || !use.path("role").isTextual() || use.path("role").asText().isBlank())
      throw new IllegalArgumentException("NATIVE_PREPARED_USE_CONTEXT_INVALID");
    return uses.deepCopy();
  }

  /**
   * Reuses the registered-slice verifier against independently reopened frozen source text.
   * Runtime owns the source-reader/publication binding. This result verifies only the registered
   * slices; it does not prove material completeness, semantic acceptance or correction permission.
   */
  public static ObjectNode compileVerifiedSourceMenus(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet sources) {
    Objects.requireNonNull(selection, "store-authenticated selection");
    Objects.requireNonNull(basis, "independently selected source basis");
    Objects.requireNonNull(sources, "independently reopened source text");
    String sourceKey = OntologyPublicationSupport.sourceKeyFor(basis);
    ObjectNode context = (ObjectNode) selection.header().path("context");
    if (!basis.snapshotId().value().equals(sources.snapshotId())
        || !sourceKey.equals(context.path("sourceKey").asText()))
      throw new IllegalArgumentException("NATIVE_SOURCE_BASIS_MISMATCH");
    java.util.List<String> publishedTasks = new java.util.ArrayList<>();
    for (JsonNode task : context.path("selectedTaskRefs")) publishedTasks.add(task.asText());
    var membership = new OntologyVerifiedScopedSelection(context.path("scopeReceiptSha256").asText(),
        publishedTasks, selection.selectedTaskRefs().stream().sorted().toList(), null);
    ObjectNode report = N.objectNode().put("schemaVersion", "ontology-native-source-menus")
        .put("sourceAuthentication", "REGISTERED_SLICES_ONLY")
        .put("semanticReviewState", "CANDIDATE_UNREVIEWED")
        .put("materialCompleteness", "NOT_PROVEN");
    report.set("sourceBasis", OntologyPublicationSupport.metadataNode(basis));
    ObjectNode menus = report.putObject("sourceMenus");
    ArrayNode unavailable = report.putArray("unavailable");
    selection.outcomes().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).forEach(entry -> {
      try {
        menus.set(entry.getKey(), OntologyRefinementSourceMenu.compile(selection.checkpoint(), basis,
            membership, entry.getValue(), entry.getKey(), sourceKey, sources));
      } catch (IllegalArgumentException invalidRegisteredSlice) {
        // This is a pure in-memory slice check, not a catch around Store or source Reader I/O.
        unavailable.addObject().put("taskRef", entry.getKey()).put("reason", "NATIVE_SOURCE_MENU_UNAVAILABLE");
      }
    });
    return report;
  }

  /**
   * Materializes only the menu's verified physical slices. Equal physical bodies are shared;
   * their per-task use membership remains separate. Disjoint slices never become one quotation.
   */
  public static ObjectNode compileReadingSources(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet sources) {
    return compileReadingSources(selection, basis, sources, false);
  }

  private static ObjectNode compileReadingSources(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection,
      org.sourceanalysis.app.runtime.SelectedSourceBasis basis,
      org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet sources, boolean issueGuided) {
    ObjectNode menus = compileVerifiedSourceMenus(selection, basis, sources);
    java.util.Map<String, org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument> documents = new java.util.HashMap<>();
    for (var document : sources.documents())
      if (documents.putIfAbsent(document.path(), document) != null)
        throw new IllegalArgumentException("NATIVE_SOURCE_DOCUMENT_DUPLICATE");
    ObjectNode result = N.objectNode().put("schemaVersion", "ontology-native-reading-source-packet")
        .put("sourceAuthentication", "REGISTERED_SLICES_ONLY").put("materialCompleteness", "NOT_PROVEN");
    result.set("sourceBasis", menus.path("sourceBasis").deepCopy());
    ArrayNode bodies = result.putArray("sourceUnits"), units = result.putArray("codeUnits");
    ObjectNode taskUnits = result.putObject("taskCodeUnits");
    ObjectNode taskAliases = issueGuided ? result.putObject("taskSourceAliases") : null;
    result.set("unavailable", menus.path("unavailable").deepCopy());
    ObjectNode gaps = result.putObject("taskSourceGaps");
    Set<String> materialized = new HashSet<>();
    var tasks = menus.path("sourceMenus").fields();
    while (tasks.hasNext()) {
      var task = tasks.next();
      ArrayNode refs = taskUnits.putArray(task.getKey());
      ObjectNode aliases = issueGuided ? taskAliases.putObject(task.getKey()) : null;
      gaps.set(task.getKey(), task.getValue().path("gaps").deepCopy());
      Set<String> taskSeen = new HashSet<>();
      for (JsonNode item : task.getValue().path("items")) {
        JsonNode physical = item.path("physical");
        String sourceRef = "native-source:" + hash(physical), unitRef = sourceRef + "::slice";
        if (issueGuided) {
          String originalRef = item.path("sourceRef").asText();
          if (aliases.has(originalRef) && !unitRef.equals(aliases.path(originalRef).asText()))
            throw new IllegalArgumentException("NATIVE_SOURCE_ALIAS_AMBIGUOUS");
          aliases.put(originalRef, unitRef);
        }
        if (taskSeen.add(unitRef)) refs.add(unitRef);
        if (!materialized.add(sourceRef)) continue;
        var document = documents.get(physical.path("path").asText());
        if (document == null || !document.sha256().value().equals(physical.path("sha256").asText()))
          throw new IllegalArgumentException("NATIVE_SOURCE_SLICE_DRIFT");
        String full = new String(document.rawUtf8().copyToByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        int start = physical.at("/range/startOffsetUtf16").intValue();
        int length = physical.at("/range/lengthUtf16").intValue();
        String body = full.substring(start, Math.addExact(start, length));
        byte[] utf8 = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (utf8.length != item.path("bodyByteCount").longValue()
            || !OntologyPublicationSupport.sha256Hex(utf8).equals(item.path("bodySha256").asText()))
          throw new IllegalArgumentException("NATIVE_SOURCE_SLICE_DRIFT");
        ObjectNode supplied = bodies.addObject().put("sourceRef", sourceRef).put("text", body);
        supplied.set("physical", physical.deepCopy());
        supplied.put("bodySha256", item.path("bodySha256").asText());
        units.addObject().put("unitRef", unitRef).put("sourceRef", sourceRef)
            .put("physicalKind", "registered-physical-slice")
            .put("startLine", 1).put("endLine", body.split("\\n", -1).length);
      }
    }
    return result;
  }

  /** Runtime wire and publication metadata deliberately have different scalar encodings. */
  private static ObjectNode runtimeCheckpoint(org.sourceanalysis.app.artifact.ModulePublicationReference reference) {
    var address = (org.sourceanalysis.app.artifact.AnalysisStepModuleAddress) reference.address();
    ObjectNode result = N.objectNode();
    result.putObject("address").put("runId", address.runId().value())
        .put("analysisStepKey", address.analysisStepKey().wireValue())
        .put("moduleNumber", address.moduleNumber()).put("moduleKey", address.moduleKey());
    return result.put("moduleArtifactRoot", reference.moduleArtifactRoot().value())
        .put("moduleReceiptId", reference.moduleReceiptId().value())
        .put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
  }

  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(value).copyToByteArray());
  }

  /** Indexes only the protocol's exact three-field reference shape, never text or matching names. */
  private static ArrayNode typedDependencies(JsonNode value) {
    ArrayNode references = N.arrayNode();
    var pending = new java.util.ArrayDeque<JsonNode>();
    Set<String> seen = new HashSet<>();
    pending.add(value);
    while (!pending.isEmpty()) {
      JsonNode current = pending.removeFirst();
      if (current.isObject() && current.size() == 3 && current.has("taskRef")
          && current.has("category") && current.has("path")) {
        if (seen.add(hash(current))) references.add(current.deepCopy());
      } else if (current.isContainerNode()) {
        for (JsonNode child : current) pending.addLast(child);
      }
    }
    return references;
  }
}
