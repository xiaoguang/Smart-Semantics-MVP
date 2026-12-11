package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/**
 * Drafts bounded review responsibilities from exact task-use membership. This is neither source
 * authentication nor dispatch permission: Runtime must freeze authenticated purpose/dependency
 * inputs and source authority before a model request; typed-reference closure separately gates adoption.
 */
public final class OntologySecondReadingScopePlanner {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  private OntologySecondReadingScopePlanner() {}

  /** Formal entry uses a Store-issued graph; the JSON overload remains a non-executable draft. */
  public static ObjectNode plan(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      OntologyNativeReadingHandoff.VerifiedTaskGraph graph) {
    return plan(handoff, Objects.requireNonNull(graph, "store-authenticated task graph").toJson());
  }

  public static ObjectNode plan(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      OntologyNativeReadingHandoff.VerifiedTaskGraph graph,String primaryReviewRole) {
    if(primaryReviewRole==null)return plan(handoff,graph);
    if(!"BUSINESS_DEFINITION".equals(primaryReviewRole))throw new IllegalArgumentException("SCOPE_REVIEW_ROLE_UNSUPPORTED");
    return plan(handoff,Objects.requireNonNull(graph,"store-authenticated task graph").toJson(),primaryReviewRole);
  }

  /** Builds bounded duties from a Reader-created native handoff and its streamed task index. */
  public static ObjectNode plan(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,ObjectNode graph) {
    return plan(handoff,graph,null);
  }
  public static ObjectNode planPrecise(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      OntologyNativeReadingHandoff.VerifiedTaskGraph graph) {
    return plan(handoff,Objects.requireNonNull(graph,"store-authenticated task graph").toJson(),null,true);
  }
  private static ObjectNode plan(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,ObjectNode graph,String primaryReviewRole) {
    return plan(handoff,graph,primaryReviewRole,false);
  }
  private static ObjectNode plan(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,ObjectNode graph,String primaryReviewRole,boolean preciseReading) {
    Objects.requireNonNull(handoff, "reader-created native handoff"); Objects.requireNonNull(graph, "task responsibility index");
    ObjectNode directory = handoff.directory(); boolean graphBound = false;
    for (JsonNode checkpoint : directory.path("sourceCheckpoints"))
      if (checkpoint.path("checkpoint").equals(graph.path("checkpoint"))
          && checkpoint.at("/header/context/manifestSha256").asText().equals(graph.path("manifestSha256").asText())) graphBound = true;
    if (!graphBound || !directory.path("sourceKey").equals(graph.path("sourceKey")))
      throw new IllegalArgumentException("SCOPE_TASK_GRAPH_BASIS_MISMATCH");
    Map<String, JsonNode> index = new TreeMap<>();
    for (JsonNode task : graph.path("tasks"))
      if (!task.path("taskRef").isTextual() || index.putIfAbsent(task.path("taskRef").asText(), task) != null)
        throw new IllegalArgumentException("SCOPE_DUPLICATE_TASK");
    Map<String, Set<String>> roots = new TreeMap<>();
    for (JsonNode task : directory.path("tasks")) {
      String ref = task.path("taskRef").asText(); JsonNode declared = index.get(ref);
      if (declared == null || !declared.path("kind").equals(task.path("kind"))) continue;
      var pending = new java.util.ArrayDeque<String>(); pending.add(ref);
      Set<String> visited = new TreeSet<>(), local = new TreeSet<>(); boolean complete = true;
      while (!pending.isEmpty()) {
        String next = pending.removeFirst(); if (!visited.add(next)) continue;
        JsonNode current = index.get(next);
        if (current == null) { complete = false; continue; }
        if ("LOCAL".equals(current.path("kind").asText())) local.add(next);
        else {
          if (!current.path("dependencyTaskRefs").isArray()) throw new IllegalArgumentException("SCOPE_TASK_GRAPH_INVALID");
          for (JsonNode dependency : current.path("dependencyTaskRefs")) {
            if (!dependency.isTextual() || dependency.asText().isBlank()) throw new IllegalArgumentException("SCOPE_TASK_GRAPH_INVALID");
            pending.add(dependency.asText());
          }
        }
      }
      if (complete) roots.put(ref, local);
    }
    ObjectNode result = planDirectory(directory, roots,preciseReading), authentication = handoff.provenance();
    if(!preciseReading) applySourceReadingBoundary(result, directory, authentication);
    else for(JsonNode raw:result.path("scopes")) {
      ObjectNode scope=(ObjectNode)raw;boolean readable=true;
      for(JsonNode task:scope.path("taskRefs"))readable &= authentication.path("taskAuthentication").path(task.asText()).path("readable").asBoolean();
      scope.set("readableRecordRefs",scope.path("primaryRecordRefs").deepCopy());
      scope.set("readableContextRecordRefs",scope.path("contextRecordRefs").deepCopy());
      scope.putArray("nonAdoptableRecordRefs");scope.put("state",readable?"PREPARED":"BLOCKED");
    }
    result.put("planningState", "PREPARED_REQUIRES_FROZEN_AUTHORIZATION");
    result.set("taskAuthentication", authentication.path("taskAuthentication").deepCopy());
    return primaryReviewRole==null?result:businessReviewResponsibilities(result,directory,handoff.businessDefinitionRefs());
  }

  /** Source authority controls reading; semantic closure separately controls adoption. */
  private static void applySourceReadingBoundary(ObjectNode result, ObjectNode directory, ObjectNode authentication) {
    Set<String> sourceBlocked = new TreeSet<>(), nonAdoptable = new TreeSet<>();
    Map<String, String> byTyped = new TreeMap<>();
    for (JsonNode record : directory.path("records")) {
      String ref = record.path("recordRef").asText(), task = record.at("/nativeRef/taskRef").asText();
      byTyped.put(referenceKey(record.path("nativeRef")), ref);
      if (!authentication.path("taskAuthentication").path(task).path("readable").asBoolean()) sourceBlocked.add(ref);
    }
    nonAdoptable.addAll(sourceBlocked);
    for (JsonNode scope : result.path("scopes"))
      for (JsonNode record : scope.path("blockedRecordRefs")) nonAdoptable.add(record.asText());
    boolean changed;
    do {
      changed = false;
      for (JsonNode record : directory.path("records")) for (JsonNode dependency : record.path("dependencyRefs")) {
        String target = byTyped.get(referenceKey(dependency));
        if (target != null && nonAdoptable.contains(target)) changed |= nonAdoptable.add(record.path("recordRef").asText());
      }
    } while (changed);
    for (JsonNode raw : result.path("scopes")) {
      ObjectNode scope = (ObjectNode) raw;
      ArrayNode readable = scope.putArray("readableRecordRefs"), excluded = scope.putArray("blockedRecordRefs"),
          context = scope.putArray("readableContextRecordRefs"), guarded = scope.putArray("nonAdoptableRecordRefs");
      for (JsonNode ref : scope.path("primaryRecordRefs")) {
        (sourceBlocked.contains(ref.asText()) ? excluded : readable).add(ref.asText());
        if (nonAdoptable.contains(ref.asText())) guarded.add(ref.asText());
      }
      for (JsonNode ref : scope.path("contextRecordRefs")) {
        if (!sourceBlocked.contains(ref.asText())) context.add(ref.asText());
        if (nonAdoptable.contains(ref.asText())) guarded.add(ref.asText());
      }
      scope.put("state", readable.isEmpty() ? "BLOCKED"
          : excluded.isEmpty() && guarded.isEmpty() ? "PREPARED" : "PREPARED_WITH_GAPS");
    }
  }

  /** Derives use roots from the selected manifest graph, without material/recipe serialization. */
  public static ObjectNode plan(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection,
      java.util.List<org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.Task> tasks) {
    Objects.requireNonNull(selection, "authenticated publication selection");
    Objects.requireNonNull(tasks, "manifest tasks");
    var index = new TreeMap<String,
        org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.Task>();
    for (var task : tasks) {
      Objects.requireNonNull(task, "manifest task");
      if (index.putIfAbsent(task.taskRef(), task) != null)
        throw new IllegalArgumentException("SCOPE_DUPLICATE_TASK");
    }
    Map<String, Set<String>> roots = new TreeMap<>();
    for (var outcome : selection.outcomes().values()) {
      var task = index.get(outcome.taskRef());
      if (task == null || task.kind() != outcome.kind()) continue;
      var pending = new java.util.ArrayDeque<String>();
      pending.add(task.taskRef());
      Set<String> visited = new java.util.HashSet<>(), local = new TreeSet<>();
      boolean complete = true;
      while (!pending.isEmpty()) {
        var current = index.get(pending.removeFirst());
        if (current == null) { complete = false; continue; }
        if (!visited.add(current.taskRef())) continue;
        if (current.kind().name().equals("LOCAL")) local.add(current.taskRef());
        else pending.addAll(current.dependencyTaskRefs());
      }
      if (complete) roots.put(task.taskRef(), Set.copyOf(local));
    }
    return plan(selection, roots);
  }

  /** Empty roots are meaningful only for an explicitly independent computation. */
  public static ObjectNode plan(
      OntologySelectedCanonicalOutcomeReader.VerifiedSelection selection,
      Map<String, Set<String>> localRootsByTask) {
    Objects.requireNonNull(selection, "authenticated publication selection");
    Objects.requireNonNull(localRootsByTask, "exact local-use membership");
    return planDirectory(OntologyNativeReadingHandoff.selectRecords(selection), localRootsByTask);
  }

  /** A draft across the exact LOCAL/CATALOG publication union, never a dispatch grant. */
  public static ObjectNode plan(
      java.util.List<OntologySelectedCanonicalOutcomeReader.VerifiedSelection> selections,
      Map<String, Set<String>> localRootsByTask) {
    return planDirectory(OntologyNativeReadingHandoff.combineRecords(selections),
        Objects.requireNonNull(localRootsByTask, "exact local-use membership"));
  }

  private static ObjectNode planDirectory(ObjectNode records, Map<String, Set<String>> localRootsByTask) {
    return planDirectory(records,localRootsByTask,false);
  }

  private static ObjectNode planDirectory(ObjectNode records, Map<String, Set<String>> localRootsByTask,boolean preciseReading) {
    Map<String, String> kinds = new TreeMap<>(), taskOrigins = new TreeMap<>();
    for (JsonNode row : records.path("tasks")) {
      kinds.put(row.path("taskRef").asText(), row.path("kind").asText());
      String origin = row.path("originCheckpointRef").asText();
      if (origin.isEmpty()) origin = "native-checkpoint:" + OntologyPublicationSupport.sha256Hex(
          JSON.encodeCanonical(records.path("checkpoint")).copyToByteArray());
      taskOrigins.put(row.path("taskRef").asText(), origin);
    }
    if (!kinds.keySet().containsAll(localRootsByTask.keySet()))
      throw new IllegalArgumentException("SCOPE_MEMBERSHIP_OUTSIDE_SELECTION");
    ObjectNode result = N.objectNode().put("schemaVersion", "ontology-second-reading-scope-draft")
        .put("planningState", "REQUIRES_SOURCE_AUTHENTICATION");
    if (records.has("checkpoint")) result.set("checkpoint", records.path("checkpoint").deepCopy());
    if (records.has("sourceCheckpoints")) result.set("sourceCheckpoints", records.path("sourceCheckpoints").deepCopy());
    ArrayNode scopes = result.putArray("scopes"), blocked = result.putArray("blockedTasks");
    Map<String, ObjectNode> byAnchor = new TreeMap<>();
    Map<String, String> anchors = new TreeMap<>();
    for (JsonNode task : records.path("tasks")) {
      String ref = task.path("taskRef").asText(), kind = task.path("kind").asText();
      Set<String> supplied = localRootsByTask.get(ref);
      String problem = null;
      if (supplied == null) problem = "PURPOSE_MEMBERSHIP_UNAVAILABLE";
      else if (supplied.stream().anyMatch(root -> root == null
          || !"LOCAL".equals(kinds.get(root))))
        problem = "LOCAL_ROOT_UNAVAILABLE";
      else if (kind.equals("LOCAL") && !supplied.equals(Set.of(ref)))
        problem = "LOCAL_ROOT_IDENTITY_MISMATCH";
      else if (supplied.isEmpty() && !kind.equals("COMPUTATION"))
        problem = "PURPOSE_MEMBERSHIP_EMPTY";
      else if (!task.path("disposition").asText().equals("CANDIDATE_RECORDS")
          && !(preciseReading && task.path("disposition").asText().equals("NO_REGISTERED_RECORDS")))
        problem = task.path("disposition").asText();
      if (problem != null) {
        blocked.addObject().put("taskRef", ref).put("reason", problem);
        continue;
      }
      // One exact local use can own dependent review. Multi-use relationships and independent
      // calculations retain their own responsibility; shared source text is never a merge key.
      Set<String> roots = new TreeSet<>(supplied);
      String anchor = preciseReading ? ref : roots.size() == 1 ? roots.iterator().next() : ref;
      anchors.put(ref, anchor);
      ObjectNode scope = byAnchor.computeIfAbsent(anchor, value -> {
        ObjectNode identity = N.objectNode().put("anchorTaskRef", value);
        identity.put("originCheckpointRef", taskOrigins.get(value));
        ObjectNode row = N.objectNode().put("scopeRef", "reading-scope:"
            + OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(identity).copyToByteArray()))
            .put("anchorTaskRef", value).put("state", "DRAFT");
        row.putArray("taskRefs");
        row.putArray("primaryRecordRefs");
        row.putArray("contextTaskRefs");
        return row;
      });
      ((ArrayNode) scope.path("taskRefs")).add(ref);
      for (String root : roots) {
        ArrayNode context = (ArrayNode) scope.path("contextTaskRefs");
        boolean present = false;
        for (JsonNode previous : context) if (previous.asText().equals(root)) present = true;
        if (!present && !root.equals(anchor)) context.add(root);
      }
    }
    int assigned = 0;
    ArrayNode unassigned = result.putArray("unassignedRecordRefs");
    for (JsonNode record : records.path("records")) {
      String task = record.path("nativeRef").path("taskRef").asText();
      String anchor = anchors.get(task);
      if (anchor == null) unassigned.add(record.path("recordRef").asText());
      else {
        ((ArrayNode) byAnchor.get(anchor).path("primaryRecordRefs"))
            .add(record.path("recordRef").asText());
        assigned++;
      }
    }
    Map<String, JsonNode> byRecord = new TreeMap<>();
    Map<String, String> byTypedReference = new TreeMap<>();
    for (JsonNode record : records.path("records")) {
      String ref = record.path("recordRef").asText();
      byRecord.put(ref, record);
      byTypedReference.put(referenceKey(record.path("nativeRef")), ref);
    }
    for (ObjectNode scope : byAnchor.values()) {
      Set<String> primary = new TreeSet<>(), visited = new java.util.HashSet<>(), context = new TreeSet<>();
      var pending = new java.util.ArrayDeque<String>();
      for (JsonNode ref : scope.path("primaryRecordRefs")) {
        primary.add(ref.asText()); pending.addLast(ref.asText());
      }
      // Exact declared use roots contribute read-only definitions even when a response uses
      // issued aliases rather than inline typed endpoint references. They are not new members.
      Set<String> contextTasks = new java.util.HashSet<>();
      for (JsonNode task : scope.path("contextTaskRefs")) contextTasks.add(task.asText());
      for (JsonNode record : records.path("records"))
        if (contextTasks.contains(record.at("/nativeRef/taskRef").asText())
            && Set.of("entities", "identities").contains(record.path("category").asText())) {
          String ref = record.path("recordRef").asText();
          if (!primary.contains(ref)) { context.add(ref); pending.add(ref); }
        }
      ArrayNode gaps = scope.putArray("gaps");
      while (!pending.isEmpty()) {
        String ref = pending.removeFirst();
        if (!visited.add(ref)) continue;
        for (JsonNode dependency : byRecord.get(ref).path("dependencyRefs")) {
          String target = byTypedReference.get(referenceKey(dependency));
          if (target == null) {
            ObjectNode gap = gaps.addObject().put("recordRef", ref).put("reason", "DEPENDENCY_NOT_SELECTED");
            gap.set("nativeRef", dependency.deepCopy());
          } else {
            if (!primary.contains(target)) context.add(target);
            pending.addLast(target);
          }
        }
      }
      ArrayNode contextual = scope.putArray("contextRecordRefs");
      context.forEach(contextual::add);
      Set<String> blockedRecords = new java.util.HashSet<>();
      for (JsonNode gap : gaps) blockedRecords.add(gap.path("recordRef").asText());
      boolean changed;
      do {
        changed = false;
        for (String ref : visited) {
          if (blockedRecords.contains(ref)) continue;
          for (JsonNode dependency : byRecord.get(ref).path("dependencyRefs")) {
            String target = byTypedReference.get(referenceKey(dependency));
            if (target != null && blockedRecords.contains(target)) {
              changed |= blockedRecords.add(ref);
              break;
            }
          }
        }
      } while (changed);
      ArrayNode blockedMembers = scope.putArray("blockedRecordRefs"), readable = scope.putArray("readableRecordRefs"),
          readableContext = scope.putArray("readableContextRecordRefs");
      for (JsonNode ref : scope.path("primaryRecordRefs")) {
        (blockedRecords.contains(ref.asText()) ? blockedMembers : readable).add(ref.asText());
      }
      for (String ref : context) if (!blockedRecords.contains(ref)) readableContext.add(ref);
      if (!gaps.isEmpty()) scope.put("state", readable.isEmpty() ? "BLOCKED" : "DRAFT_WITH_GAPS");
      scopes.add(scope);
    }
    result.put("memberCount", records.path("records").size())
        .put("assignedMemberCount", assigned).put("scopeCount", scopes.size());
    return result;
  }

  /** Same source duties, with native technical records retained as context rather than business targets. */
  private static ObjectNode businessReviewResponsibilities(ObjectNode original,ObjectNode directory,Set<String> business) {
    Set<String> registered=new java.util.HashSet<>();
    for(JsonNode record:directory.path("records"))if(!record.path("recordRef").isTextual()
        || !registered.add(record.path("recordRef").asText()))throw new IllegalArgumentException("SCOPE_RECORD_DIRECTORY_INVALID");
    if(!registered.containsAll(business))throw new IllegalArgumentException("SCOPE_BUSINESS_MEMBERS_OUTSIDE_DIRECTORY");
    ObjectNode result=original.deepCopy().put("primaryReviewRole","BUSINESS_DEFINITION");
    int businessMembers=0,auxiliaryMembers=0,businessScopes=0;Set<String> assigned=new java.util.HashSet<>();
    for(JsonNode raw:result.path("scopes")) {
      ObjectNode scope=(ObjectNode)raw;
      ArrayNode oldPrimary=((ArrayNode)scope.path("primaryRecordRefs")).deepCopy();
      ArrayNode oldReadable=((ArrayNode)scope.path("readableRecordRefs")).deepCopy();
      ArrayNode oldContext=((ArrayNode)scope.path("contextRecordRefs")).deepCopy();
      ArrayNode oldReadableContext=((ArrayNode)scope.path("readableContextRecordRefs")).deepCopy();
      ArrayNode primary=scope.putArray("primaryRecordRefs"),auxiliary=scope.putArray("auxiliaryPrimaryRecordRefs"),readable=scope.putArray("readableRecordRefs");
      Set<String> readableRefs=new java.util.HashSet<>();oldReadable.forEach(ref->readableRefs.add(ref.asText()));
      for(JsonNode ref:oldPrimary) {
        if(!ref.isTextual() || !registered.contains(ref.asText()) || !assigned.add(ref.asText()))
          throw new IllegalArgumentException("SCOPE_PRIMARY_MEMBERSHIP_INVALID");
        if(business.contains(ref.asText())){primary.add(ref);if(readableRefs.contains(ref.asText()))readable.add(ref);businessMembers++;}
        else {auxiliary.add(ref);auxiliaryMembers++;}
      }
      ArrayNode context=scope.putArray("contextRecordRefs"),readableContext=scope.putArray("readableContextRecordRefs"),order=scope.putArray("readingRecordOrder");
      if(primary.isEmpty()){scope.put("businessReadingRequired",false);continue;}
      businessScopes++;scope.put("businessReadingRequired",true);
      Set<String> contextSeen=new java.util.LinkedHashSet<>(),readableSeen=new java.util.LinkedHashSet<>(),orderSeen=new java.util.LinkedHashSet<>();
      for(JsonNode ref:oldContext)if(contextSeen.add(ref.asText()))context.add(ref);
      for(JsonNode ref:oldReadableContext)if(readableSeen.add(ref.asText()))readableContext.add(ref);
      for(JsonNode ref:auxiliary) {
        if(contextSeen.add(ref.asText()))context.add(ref);
        if(readableRefs.contains(ref.asText())&&readableSeen.add(ref.asText()))readableContext.add(ref);
      }
      for(ArrayNode refs:java.util.List.of(oldReadable,oldReadableContext))for(JsonNode ref:refs)
        if(orderSeen.add(ref.asText()))order.add(ref);
    }
    return result.put("businessPrimaryMemberCount",businessMembers).put("auxiliaryPrimaryMemberCount",auxiliaryMembers).put("businessScopeCount",businessScopes);
  }

  private static String referenceKey(JsonNode reference) {
    return OntologyPublicationSupport.sha256Hex(JSON.encodeCanonical(reference).copyToByteArray());
  }
}
