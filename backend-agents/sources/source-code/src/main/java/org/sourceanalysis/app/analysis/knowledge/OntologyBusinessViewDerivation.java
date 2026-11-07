package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Internal derivation from an already authenticated historical handoff. */
final class OntologyBusinessViewDerivation {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final List<String> RAW_GUARD =
      List.of(
          "review",
          "acceptedReview",
          "experiment",
          "quarantined",
          "evidenceStatus",
          "sourceReviewState",
          "candidateState",
          "adoptionState",
          "formalState",
          "sourceReview",
          "candidate",
          "adopted",
          "sourceReviewed",
          "formallyAdmitted");
  private static final List<String> FACET_GUARD =
      List.of(
          "status",
          "originalAssessment",
          "confirmedError",
          "ownerRef",
          "effectiveOwnerRef",
          "ownerRefs",
          "effectiveOwnerRefs");

  private OntologyBusinessViewDerivation() {}

  /** Complete original container, returned only by the verified import boundary. */
  static final class VerifiedState {
    private final ObjectNode original;

    VerifiedState(ObjectNode original) {
      this.original = Objects.requireNonNull(original).deepCopy();
    }
  }

  /** This value is constructed only from evidence already verified at the import boundary. */
  static final class VerifiedRecord {
    final String kind;
    final String id;
    final ObjectNode rawRecord;
    final ObjectNode facet;
    final ObjectNode sourceBasis;
    final ObjectNode provenance;
    final List<ObjectNode> witnesses;
    private final VerifiedState state;
    private final String sourceMappingStatus;

    VerifiedRecord(
        String kind,
        String id,
        ObjectNode rawRecord,
        ObjectNode facet,
        ObjectNode sourceBasis,
        ObjectNode provenance,
        List<ObjectNode> witnesses,
        VerifiedState state) {
      this(kind, id, rawRecord, facet, sourceBasis, provenance, witnesses, state, null);
    }

    VerifiedRecord(
        String kind,
        String id,
        ObjectNode rawRecord,
        ObjectNode facet,
        ObjectNode sourceBasis,
        ObjectNode provenance,
        List<ObjectNode> witnesses,
        VerifiedState state,
        String sourceMappingStatus) {
      this.kind = Objects.requireNonNull(kind);
      this.id = Objects.requireNonNull(id);
      this.rawRecord = Objects.requireNonNull(rawRecord).deepCopy();
      this.facet = Objects.requireNonNull(facet).deepCopy();
      this.sourceBasis = Objects.requireNonNull(sourceBasis).deepCopy();
      this.provenance = Objects.requireNonNull(provenance).deepCopy();
      this.witnesses =
          Objects.requireNonNull(witnesses).stream().map(ObjectNode::deepCopy).toList();
      this.state = state;
      this.sourceMappingStatus = sourceMappingStatus;
    }

    ObjectNode toJson() {
      ObjectNode result = JSON.objectNode().put("kind", kind).put("id", id);
      result.set("rawRecord", rawRecord.deepCopy());
      result.set("facet", facet.deepCopy());
      result.set("sourceBasis", sourceBasis.deepCopy());
      result.set("provenance", provenance.deepCopy());
      if (sourceMappingStatus != null) result.put("sourceMappingStatus", sourceMappingStatus);
      ArrayNode values = result.putArray("witnesses");
      witnesses.forEach(value -> values.add(value.deepCopy()));
      return result;
    }
  }

  static final class VerifiedReviewSnapshot {
    final List<VerifiedRecord> records;

    VerifiedReviewSnapshot(List<VerifiedRecord> records) {
      this.records = List.copyOf(Objects.requireNonNull(records));
    }
  }

  static final class VerifiedViewContext {
    final ObjectNode catalog;
    final VerifiedReviewSnapshot snapshot;
    final Map<String, String> reviewedOwnerAliases;

    private VerifiedViewContext(
        ObjectNode catalog, VerifiedReviewSnapshot snapshot, Map<String, String> aliases) {
      this.catalog = catalog.deepCopy();
      this.snapshot = snapshot;
      this.reviewedOwnerAliases = Map.copyOf(aliases);
    }

    static VerifiedViewContext fromVerifiedEvidence(
        ObjectNode catalog, VerifiedReviewSnapshot snapshot) {
      return fromVerifiedEvidence(catalog, snapshot, Map.of());
    }

    static VerifiedViewContext fromVerifiedEvidence(
        ObjectNode catalog,
        VerifiedReviewSnapshot snapshot,
        Map<String, String> reviewedOwnerAliases) {
      return new VerifiedViewContext(
          Objects.requireNonNull(catalog),
          Objects.requireNonNull(snapshot),
          Objects.requireNonNull(reviewedOwnerAliases));
    }
  }

  enum ReviewAuthority {
    REAL_MODEL_ANSWER,
    FINITE_SOURCE_REVIEW
  }

  record TargetRef(
      String taskRef,
      String category,
      String recordPointer,
      String responseFingerprint,
      String projectionPointer) {
    ObjectNode toJson() {
      return JSON.objectNode()
          .put("taskRef", taskRef)
          .put("category", category)
          .put("recordPointer", recordPointer)
          .put("responseFingerprint", responseFingerprint)
          .put("projectionPointer", projectionPointer);
    }
  }

  sealed interface ReviewedOperation permits QuarantineMeaning, BindExistingDefinition {
    TargetRef target();

    String beforeSha256();

    ReviewAuthority authority();

    List<String> evidenceRefs();

    String definitionRef();

    String kind();
  }

  record QuarantineMeaning(
      TargetRef target,
      String beforeSha256,
      ReviewAuthority authority,
      List<String> evidenceRefs,
      String definitionRef)
      implements ReviewedOperation {
    QuarantineMeaning {
      evidenceRefs = List.copyOf(evidenceRefs);
    }

    public String kind() {
      return "QUARANTINE_MEANING";
    }
  }

  record BindExistingDefinition(
      TargetRef target,
      String beforeSha256,
      ReviewAuthority authority,
      List<String> evidenceRefs,
      String contentRef,
      String definitionRef)
      implements ReviewedOperation {
    BindExistingDefinition {
      evidenceRefs = List.copyOf(evidenceRefs);
    }

    public String kind() {
      return "BIND_EXISTING_DEFINITION";
    }
  }

  /** Created by the authenticated decision reader; the receipt is not a public wire decoder. */
  static final class VerifiedDecision {
    private final ReviewedOperation operation;
    private final ObjectNode receipt;

    VerifiedDecision(ReviewedOperation operation, ObjectNode receipt) {
      this.operation = Objects.requireNonNull(operation);
      this.receipt = Objects.requireNonNull(receipt).deepCopy();
    }
  }

  static final class ReviewedViewPlan {
    private final List<VerifiedDecision> decisions;

    private ReviewedViewPlan(List<VerifiedDecision> decisions) {
      this.decisions = List.copyOf(decisions);
    }

    static ReviewedViewPlan empty() {
      return new ReviewedViewPlan(List.of());
    }

    static ReviewedViewPlan fromVerifiedDecisions(List<VerifiedDecision> decisions) {
      return new ReviewedViewPlan(decisions);
    }
  }

  static final class DerivedView {
    private final ObjectNode value;

    private DerivedView(ObjectNode value) {
      this.value = value;
    }

    ObjectNode toJson() {
      return value.deepCopy();
    }
  }

  static DerivedView derive(VerifiedViewContext context, ReviewedViewPlan plan) {
    Objects.requireNonNull(context);
    Objects.requireNonNull(plan);
    ObjectNode effective = context.catalog.deepCopy();
    ObjectNode result = JSON.objectNode().put("schemaVersion", "ontology-derived-view-v1");
    ArrayNode aliases = result.putArray("aliases");
    ArrayNode memberEvidence = result.putArray("memberEvidence");
    ArrayNode issues = result.putArray("issues");
    ArrayNode dispositions = result.putArray("dispositions");

    Map<String, VerifiedRecord> evidence = new LinkedHashMap<>();
    for (VerifiedRecord record : context.snapshot.records) {
      if (evidence.putIfAbsent(record.kind + "\u0000" + record.id, record) != null) {
        throw new IllegalArgumentException("duplicate verified record identity");
      }
      memberEvidence.add(record.toJson());
    }
    Map<JsonNode, List<ObjectNode>> candidates = new LinkedHashMap<>();
    for (JsonNode item : effective.path("records")) {
      if (!(item instanceof ObjectNode record)
          || !("properties".equals(record.path("kind").asText())
              || "dimensions".equals(record.path("kind").asText()))) {
        continue;
      }
      ObjectNode body = record.deepCopy();
      body.remove("id");
      candidates.computeIfAbsent(body, ignored -> new ArrayList<>()).add(record);
    }

    boolean unknownScopeShape = hasUnknownScopeShape(effective);
    if (unknownScopeShape) issues.addObject().put("code", "UNKNOWN_SCOPE_REFERENCE_SHAPE");
    Map<String, String> typedReplacements = new LinkedHashMap<>();
    Map<String, String> replacements = new LinkedHashMap<>();
    Map<String, Set<String>> kindsById = new LinkedHashMap<>();
    for (JsonNode record : effective.path("records")) {
      kindsById
          .computeIfAbsent(record.path("id").asText(), ignored -> new LinkedHashSet<>())
          .add(record.path("kind").asText());
    }
    Set<String> untypedRefs = untypedDisplayReferences(effective);
    for (List<ObjectNode> candidate : candidates.values()) {
      if (candidate.size() < 2) continue;
      Map<JsonNode, List<ObjectNode>> partitions = new LinkedHashMap<>();
      for (ObjectNode record : candidate) {
        String id = record.path("id").asText();
        String kind = record.path("kind").asText();
        VerifiedRecord proof = evidence.get(kind + "\u0000" + id);
        if (unknownScopeShape
            || proof == null
            || !eligible(record, proof, context.reviewedOwnerAliases)) continue;
        partitions
            .computeIfAbsent(
                guard(proof, context.reviewedOwnerAliases), ignored -> new ArrayList<>())
            .add(record);
      }
      for (List<ObjectNode> partition : partitions.values()) {
        if (partition.size() < 2) continue;
        if (partition.stream()
            .anyMatch(
                record -> {
                  String id = record.path("id").asText();
                  return kindsById.getOrDefault(id, Set.of()).size() > 1
                      && untypedRefs.contains(id);
                })) {
          issues.addObject().put("code", "AMBIGUOUS_REFERENCE_KIND");
          continue;
        }
        String canonical = partition.get(0).path("id").asText();
        ObjectNode alias =
            aliases
                .addObject()
                .put("kind", partition.get(0).path("kind").asText())
                .put("canonical", canonical);
        ArrayNode members = alias.putArray("members");
        for (ObjectNode record : partition) {
          String id = record.path("id").asText();
          members.add(id);
          if (!id.equals(canonical)) {
            typedReplacements.put(record.path("kind").asText() + "\u0000" + id, canonical);
            if (kindsById.getOrDefault(id, Set.of()).size() == 1
                && kindsById.getOrDefault(canonical, Set.of()).size() == 1)
              replacements.put(id, canonical);
          }
        }
      }
    }
    foldRecords(effective.path("records"), typedReplacements);
    for (JsonNode record : effective.path("records")) {
      foldRecords(record.path("properties"), typedReplacements);
      rewriteSet(record.path("contentRecordRefs"), replacements);
    }
    for (JsonNode object : effective.path("objects")) {
      foldRecords(object.path("properties"), typedReplacements);
      rewriteSet(object.path("contentRecordRefs"), replacements);
    }
    for (String group : List.of("scopes", "scenarios")) {
      for (JsonNode item : effective.path(group)) {
        rewriteSet(item.path("records"), replacements);
        JsonNode view = item.path("view");
        for (String key : List.of("recordRefs", "catalogRefs", "graphicalRecordRefs")) {
          rewriteSet(view.path(key), replacements);
        }
        view.path("contextGroups")
            .elements()
            .forEachRemaining(array -> rewriteSet(array, replacements));
        rewriteGraph(view.path("graph"), replacements);
      }
    }
    rewriteGraph(effective.path("overviewGraph"), replacements);
    for (JsonNode metric : effective.path("metrics")) {
      rewriteOrdered(metric.path("formula").path("operands"), replacements);
    }
    applyReviewedDecisions(effective, context.snapshot, plan, memberEvidence, dispositions);
    result.set("effectiveCatalog", effective);
    return new DerivedView(result);
  }

  /** A finite decision whose saved preimage and evidence were verified by the import boundary. */
  static final class VerifiedFiniteReview {
    private final String pointer;
    private final ObjectNode originalRecord;
    private final ObjectNode decision;
    private final ObjectNode evidence;

    VerifiedFiniteReview(
        String pointer, ObjectNode originalRecord, ObjectNode decision, ObjectNode evidence) {
      this.pointer = Objects.requireNonNull(pointer);
      this.originalRecord = Objects.requireNonNull(originalRecord).deepCopy();
      this.decision = Objects.requireNonNull(decision).deepCopy();
      this.evidence = Objects.requireNonNull(evidence).deepCopy();
    }
  }

  /** Derives the same view once from physically verified source-review decisions. */
  static DerivedView deriveFiniteReviews(ObjectNode baseline, List<VerifiedFiniteReview> reviews) {
    VerifiedViewContext context =
        VerifiedViewContext.fromVerifiedEvidence(baseline, new VerifiedReviewSnapshot(List.of()));
    ObjectNode result = derive(context, ReviewedViewPlan.empty()).toJson();
    ObjectNode effective = (ObjectNode) result.path("effectiveCatalog");
    ArrayNode dispositions = (ArrayNode) result.path("dispositions");
    ArrayNode memberEvidence = (ArrayNode) result.path("memberEvidence");
    for (VerifiedFiniteReview review : reviews) {
      JsonNode node = effective.at(review.pointer);
      if (!(node instanceof ObjectNode target)
          || !target.equals(review.originalRecord)
          || !target.path("meaning").isTextual()) {
        throw new IllegalArgumentException("verified source-review preimage changed");
      }
      ObjectNode member = memberEvidence.addObject();
      member.put("kind", target.path("kind").asText());
      member.put("id", target.path("key").asText());
      member.put("authority", "FINITE_SOURCE_REVIEW");
      member.set("sourceReviewedRecord", review.originalRecord.deepCopy());
      member.set("review", review.decision.deepCopy());
      member.set("evidence", review.evidence.deepCopy());
      ObjectNode disposition = dispositions.addObject();
      disposition.put("kind", "QUARANTINE_MEANING");
      disposition.put("status", "APPLIED");
      disposition.put("authority", "FINITE_SOURCE_REVIEW");
      disposition.put("projectionPointer", review.pointer);
      disposition.set("originalClaim", target.path("meaning").deepCopy());
      disposition.set("evidence", review.evidence.deepCopy());
      target.putNull("meaning");
    }
    return new DerivedView(result);
  }

  private static void applyReviewedDecisions(
      ObjectNode effective,
      VerifiedReviewSnapshot snapshot,
      ReviewedViewPlan plan,
      ArrayNode memberEvidence,
      ArrayNode dispositions) {
    Set<String> retained = new LinkedHashSet<>();
    memberEvidence.forEach(
        item -> retained.add(item.path("kind").asText() + "\u0000" + item.path("id").asText()));
    for (VerifiedDecision decision : plan.decisions) {
      ReviewedOperation operation = decision.operation;
      ObjectNode disposition = dispositions.addObject().put("kind", operation.kind());
      disposition.set("target", operation.target().toJson());
      disposition.put("authority", operation.authority().name());
      ArrayNode refs = disposition.putArray("evidenceRefs");
      operation.evidenceRefs().forEach(refs::add);
      if (operation.definitionRef() == null) disposition.putNull("definitionRef");
      else disposition.put("definitionRef", operation.definitionRef());
      VerifiedRecord proof = matchingRecord(snapshot, operation.target());
      if (proof != null && retained.add(proof.kind + "\u0000" + proof.id))
        memberEvidence.add(proof.toJson());
      if (!receiptMatches(decision)
          || proof == null
          || !validWitnessRefs(proof, operation.evidenceRefs())
          || !allowedProjection(operation.target())) {
        disposition.put("status", "REJECTED").put("reason", "UNVERIFIED_DECISION_OR_TARGET");
        continue;
      }
      JsonNode selected = effective.at(operation.target().projectionPointer());
      if (!(selected instanceof ObjectNode target)) {
        disposition.put("status", "REJECTED").put("reason", "TARGET_NOT_FOUND");
        continue;
      }
      if (!proof.id.equals(target.path("id").asText())
          || !proof.id.equals(proof.rawRecord.path("key").asText())
          || !proof.id.equals(proof.facet.path("recordRef").asText())
          || proof.state == null
          || !proof.state.original.equals(proof.rawRecord)
          || proof.sourceBasis.path("sourceVersionId").asText().isBlank()
          || !hash(proof.sourceBasis.path("manifestSHA").asText())) {
        disposition.put("status", "REJECTED").put("reason", "SOURCE_CONTEXT_INCOMPLETE");
        continue;
      }
      JsonNode before = operation instanceof QuarantineMeaning ? target.get("meaning") : target;
      if (before == null || !digest(before).equals(operation.beforeSha256())) {
        disposition.put("status", "REJECTED").put("reason", "BEFORE_DIGEST_MISMATCH");
        continue;
      }
      if (operation instanceof QuarantineMeaning) {
        if (!before.isTextual()) {
          disposition.put("status", "REJECTED").put("reason", "MEANING_LEAF_REQUIRED");
          continue;
        }
        disposition.set("originalClaim", before.deepCopy());
        target.putNull("meaning");
      } else if (operation instanceof BindExistingDefinition bind) {
        if (!validExistingDefinition(effective, target, bind.contentRef(), bind.definitionRef())) {
          disposition.put("status", "REJECTED").put("reason", "CONTENT_OR_DEFINITION_INVALID");
          continue;
        }
        disposition.set("originalTarget", target.deepCopy());
        target.put("contentRef", bind.contentRef());
        target.put("definitionRef", bind.definitionRef());
      }
      disposition.put("status", "APPLIED");
    }
  }

  private static boolean receiptMatches(VerifiedDecision decision) {
    ReviewedOperation op = decision.operation;
    ObjectNode r = decision.receipt;
    if (r.path("decisionId").asText().isBlank()
        || !"ACCEPTED".equals(r.path("disposition").asText())
        || !op.kind().equals(r.path("kind").asText())
        || !op.authority().name().equals(r.path("authority").asText())
        || !op.beforeSha256().equals(r.path("beforeSha256").asText())
        || !op.target().toJson().equals(r.path("target"))) return false;
    ArrayNode refs = JSON.arrayNode();
    op.evidenceRefs().forEach(refs::add);
    if (!refs.equals(r.path("evidenceRefs"))) return false;
    if (op.definitionRef() == null
        ? !r.path("definitionRef").isNull()
        : !op.definitionRef().equals(r.path("definitionRef").asText())) return false;
    return !(op instanceof BindExistingDefinition bind)
        || bind.contentRef().equals(r.path("contentRef").asText());
  }

  private static VerifiedRecord matchingRecord(VerifiedReviewSnapshot snapshot, TargetRef target) {
    VerifiedRecord found = null;
    for (VerifiedRecord proof : snapshot.records) {
      JsonNode p = proof.provenance;
      if (proof.kind.equals(target.category())
          && p.path("buildTask").asText().equals(target.taskRef())
          && p.path("recordPointer").asText().equals(target.recordPointer())
          && p.path("responseFingerprint").asText().equals(target.responseFingerprint())
          && p.path("projectionPointer").asText().equals(target.projectionPointer())) {
        if (found != null) return null;
        found = proof;
      }
    }
    return found;
  }

  private static boolean validWitnessRefs(VerifiedRecord record, List<String> refs) {
    if (refs.isEmpty() || !completeWitnesses(record.witnesses)) return false;
    Set<String> keys = new LinkedHashSet<>();
    for (ObjectNode witness : record.witnesses) keys.add(witness.path("key").asText());
    return refs.stream().allMatch(ref -> !ref.isBlank() && keys.contains(ref));
  }

  private static boolean allowedProjection(TargetRef ref) {
    String[] parts = ref.projectionPointer().split("/", -1);
    if ("properties".equals(ref.category()) && parts.length == 8) {
      return parts[0].isEmpty()
          && "data".equals(parts[1])
          && "typeViews".equals(parts[2])
          && index(parts[3])
          && "facets".equals(parts[4])
          && index(parts[5])
          && "properties".equals(parts[6])
          && index(parts[7]);
    }
    return "metrics".equals(ref.category())
        && parts.length == 5
        && parts[0].isEmpty()
        && "data".equals(parts[1])
        && "normalizedRecords".equals(parts[2])
        && "metrics".equals(parts[3])
        && index(parts[4]);
  }

  private static boolean index(String value) {
    if (value.isEmpty() || (value.length() > 1 && value.charAt(0) == '0')) return false;
    for (int i = 0; i < value.length(); i++)
      if (value.charAt(i) < '0' || value.charAt(i) > '9') return false;
    return true;
  }

  private static boolean validExistingDefinition(
      ObjectNode effective, ObjectNode target, String contentRef, String definitionRef) {
    if (contentRef == null
        || contentRef.isBlank()
        || definitionRef == null
        || definitionRef.isBlank()) return false;
    ObjectNode content = null;
    for (JsonNode item : effective.path("objects")) {
      if (item instanceof ObjectNode object && contentRef.equals(object.path("id").asText())) {
        if (content != null) return false;
        content = object;
      }
    }
    if (content == null
        || !"CONTENT".equals(content.path("displayRole").asText())
        || content.path("contentParent").asText().isBlank()) return false;
    boolean parentMatches = false;
    for (JsonNode owner : target.path("owners"))
      if (content.path("contentParent").asText().equals(owner.asText())) parentMatches = true;
    if (!parentMatches) return false;
    ObjectNode definition = null;
    for (JsonNode item : effective.path("records")) {
      if (item instanceof ObjectNode object
          && "properties".equals(object.path("kind").asText())
          && definitionRef.equals(object.path("id").asText())) {
        if (definition != null) return false;
        definition = object;
      }
    }
    if (definition == null) return false;
    for (JsonNode owner : definition.path("owners"))
      if (contentRef.equals(owner.asText())) return true;
    return false;
  }

  private static String digest(JsonNode value) {
    try {
      byte[] bytes = new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray();
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  private static Set<String> untypedDisplayReferences(ObjectNode catalog) {
    Set<String> refs = new LinkedHashSet<>();
    for (String collection : List.of("scopes", "scenarios")) {
      for (JsonNode item : catalog.path(collection)) {
        addTextReferences(refs, item.path("records"));
        JsonNode view = item.path("view");
        for (String field : List.of("recordRefs", "catalogRefs", "graphicalRecordRefs")) {
          addTextReferences(refs, view.path(field));
        }
        view.path("contextGroups")
            .elements()
            .forEachRemaining(array -> addTextReferences(refs, array));
        collectGraphReferences(refs, view.path("graph"));
      }
    }
    for (JsonNode object : catalog.path("objects"))
      addTextReferences(refs, object.path("contentRecordRefs"));
    for (JsonNode metric : catalog.path("metrics"))
      addTextReferences(refs, metric.path("formula").path("operands"));
    collectGraphReferences(refs, catalog.path("overviewGraph"));
    return refs;
  }

  private static void collectGraphReferences(Set<String> refs, JsonNode graph) {
    for (String field :
        List.of("path", "intermediateRefs", "nodeRefs", "coreNodeRefs", "omittedRefs")) {
      addTextReferences(refs, graph.path(field));
    }
    for (JsonNode edge : graph.path("edges")) {
      addTextReferences(refs, edge.path("path"));
      addTextReferences(refs, edge.path("intermediateRefs"));
    }
  }

  private static void rewriteGraph(JsonNode graph, Map<String, String> replacements) {
    rewriteOrdered(graph.path("path"), replacements);
    rewriteOrdered(graph.path("intermediateRefs"), replacements);
    for (String field : List.of("nodeRefs", "coreNodeRefs", "omittedRefs")) {
      rewriteSet(graph.path(field), replacements);
    }
    for (JsonNode edge : graph.path("edges")) {
      rewriteOrdered(edge.path("path"), replacements);
      rewriteOrdered(edge.path("intermediateRefs"), replacements);
    }
  }

  private static void addTextReferences(Set<String> refs, JsonNode values) {
    if (values.isArray())
      for (JsonNode value : values) if (value.isTextual()) refs.add(value.asText());
  }

  private static boolean completeWitnesses(List<ObjectNode> witnesses) {
    if (witnesses.isEmpty()) return false;
    for (ObjectNode witness : witnesses) {
      String path = witness.path("sourceRelativePath").asText();
      if (witness.path("key").asText().isBlank()
          || path.isBlank()
          || path.startsWith("/")
          || path.contains("..")
          || !hash(witness.path("fileSHA").asText())
          || !hash(witness.path("textSHA").asText())
          || !witness.path("startLine").canConvertToInt()
          || !witness.path("endLine").canConvertToInt()
          || witness.path("startLine").asInt() < 1
          || witness.path("endLine").asInt() < witness.path("startLine").asInt()) return false;
    }
    return true;
  }

  private static boolean hash(String value) {
    if (value.length() != 64) return false;
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f'))) return false;
    }
    return true;
  }

  private static boolean hasUnknownScopeShape(ObjectNode catalog) {
    for (String collection : List.of("scopes", "scenarios")) {
      for (JsonNode item : catalog.path(collection)) {
        if (!item.isObject()) return true;
        Set<String> allowed =
            "scopes".equals(collection)
                ? Set.of("id", "name", "members", "objects", "records", "view")
                : Set.of("id", "title", "objects", "relations", "steps", "view");
        var names = item.fieldNames();
        while (names.hasNext()) if (!allowed.contains(names.next())) return true;
        JsonNode view = item.path("view");
        if (!view.isMissingNode()) {
          if (!view.isObject()) return true;
          Set<String> viewFields =
              Set.of(
                  "coreObjects",
                  "sourceObjects",
                  "resourceRoles",
                  "objects",
                  "relationRefs",
                  "catalogRefs",
                  "recordRefs",
                  "graphicalRecordRefs",
                  "contextGroups",
                  "graph");
          var viewNames = view.fieldNames();
          while (viewNames.hasNext()) if (!viewFields.contains(viewNames.next())) return true;
        }
      }
    }
    return false;
  }

  private static boolean eligible(
      ObjectNode record, VerifiedRecord proof, Map<String, String> aliases) {
    if (!proof.id.equals(record.path("id").asText())
        || !proof.kind.equals(record.path("kind").asText())
        || !proof.id.equals(proof.rawRecord.path("key").asText())
        || !proof.id.equals(proof.facet.path("recordRef").asText())
        || !proof.kind.equals(proof.facet.path("kind").asText())
        || !"VERIFIED".equals(proof.facet.path("status").asText())
        || !completeWitnesses(proof.witnesses)
        || proof.state == null
        || !proof.state.original.equals(proof.rawRecord)
        || proof.sourceBasis.path("sourceVersionId").asText().isBlank()
        || proof.sourceBasis.path("manifestSHA").asText().isBlank()) return false;
    for (String field :
        List.of(
            "buildTask",
            "recordPointer",
            "originalKey",
            "requestPath",
            "responsePath",
            "sourceMapPath",
            "responseFingerprint")) {
      if (proof.provenance.path(field).asText().isBlank()) return false;
    }
    JsonNode owners =
        proof.facet.has("effectiveOwnerRefs")
            ? proof.facet.path("effectiveOwnerRefs")
            : proof.facet.path("ownerRefs");
    if (!owners.isArray()) {
      String owner =
          proof.facet.path("effectiveOwnerRef").asText(proof.facet.path("ownerRef").asText());
      ArrayNode single = JSON.arrayNode();
      if (!owner.isBlank()) single.add(owner);
      owners = single;
    }
    return canonicalOwnerValue(owners, aliases).equals(record.path("owners"));
  }

  private static ObjectNode guard(VerifiedRecord proof, Map<String, String> aliases) {
    ObjectNode value = JSON.objectNode();
    value.set("raw", pickPresent(proof.state.original, RAW_GUARD));
    ObjectNode facet = pick(proof.facet, FACET_GUARD);
    for (String field :
        List.of("ownerRef", "effectiveOwnerRef", "ownerRefs", "effectiveOwnerRefs")) {
      facet.set(field, canonicalOwnerValue(facet.path(field), aliases));
    }
    facet.set(
        "missingEvidence",
        pick(proof.facet.path("missingEvidence"), List.of("required", "classification")));
    facet.set(
        "historicalCitation",
        pick(
            proof.facet.path("historicalCitation"),
            List.of("present", "status", "verificationStatus")));
    value.set("facet", facet);
    value.set("basis", pick(proof.sourceBasis, List.of("sourceVersionId", "manifestSHA")));
    return value;
  }

  private static JsonNode canonicalOwnerValue(JsonNode value, Map<String, String> aliases) {
    if (value.isTextual())
      return JSON.textNode(aliases.getOrDefault(value.asText(), value.asText()));
    if (value.isArray()) {
      ArrayNode result = JSON.arrayNode();
      for (JsonNode member : value) result.add(canonicalOwnerValue(member, aliases));
      return result;
    }
    return value.deepCopy();
  }

  private static ObjectNode pickPresent(JsonNode source, List<String> fields) {
    ObjectNode result = JSON.objectNode();
    for (String field : fields)
      if (source.has(field)) result.set(field, source.get(field).deepCopy());
    return result;
  }

  private static ObjectNode pick(JsonNode source, List<String> fields) {
    ObjectNode result = JSON.objectNode();
    for (String field : fields)
      result.set(field, source.has(field) ? source.get(field).deepCopy() : JSON.nullNode());
    return result;
  }

  private static void foldRecords(JsonNode values, Map<String, String> replacements) {
    if (!(values instanceof ArrayNode array)) return;
    ArrayNode retained = JSON.arrayNode();
    Set<String> seen = new LinkedHashSet<>();
    for (JsonNode value : array) {
      String id = value.path("id").asText();
      String kind = value.path("kind").asText();
      String canonical = replacements.getOrDefault(kind + "\u0000" + id, id);
      if (id.isEmpty() || seen.add(kind + "\u0000" + canonical)) {
        if (!id.equals(canonical) && value instanceof ObjectNode object) {
          ObjectNode rebound = object.deepCopy();
          rebound.put("id", canonical);
          retained.add(rebound);
        } else {
          retained.add(value);
        }
      }
    }
    array.removeAll();
    array.addAll(retained);
  }

  private static void rewriteSet(JsonNode values, Map<String, String> replacements) {
    if (!(values instanceof ArrayNode array)) return;
    ArrayNode retained = JSON.arrayNode();
    Set<String> seen = new LinkedHashSet<>();
    for (JsonNode value : array) {
      if (!value.isTextual()) {
        retained.add(value);
        continue;
      }
      String id = replacements.getOrDefault(value.asText(), value.asText());
      if (seen.add(id)) retained.add(id);
    }
    array.removeAll();
    array.addAll(retained);
  }

  private static void rewriteOrdered(JsonNode values, Map<String, String> replacements) {
    if (!(values instanceof ArrayNode array)) return;
    for (int index = 0; index < array.size(); index++) {
      JsonNode value = array.get(index);
      if (value.isTextual() && replacements.containsKey(value.asText())) {
        array.set(index, JSON.textNode(replacements.get(value.asText())));
      }
    }
  }
}
