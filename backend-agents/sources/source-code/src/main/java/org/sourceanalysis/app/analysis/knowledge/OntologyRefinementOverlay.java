package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/**
 * Applies explicitly evidenced second-layer decisions to a typed catalog without deriving business
 * semantics from its names or free text.
 */
public final class OntologyRefinementOverlay {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> STANDARD_CATEGORIES =
      Set.of(
          "objects",
          "properties",
          "links",
          "measures",
          "metrics",
          "actions",
          "rules",
          "dimensions",
          "effects",
          "processes");
  private static final Set<String> MANAGEMENT_ARRAYS =
      Set.of("decisions", "rejectedDecisions", "quarantined", "issues", "refinementMappings");
  private static final Set<String> PRESERVED_SOURCE_FIELDS =
      Set.of("sourceFacets", "definition", "facts", "conditions", "basisRefs");
  private static final Set<String> PLURAL_OWNER_CATEGORIES =
      Set.of("measures", "metrics", "actions");
  private static final Set<String> VERIFIED_SOURCE_RECEIPT_FIELDS =
      Set.of(
          "basisRef",
          "sourceRef",
          "quote",
          "path",
          "sha256",
          "startOffsetUtf16",
          "lengthUtf16",
          "verification",
          "sourceBasisKey");
  private static final List<String> BUILD_RECORD_KINDS =
      List.of(
          "objects",
          "links",
          "actions",
          "rules",
          "measures",
          "metrics",
          "dimensions",
          "effects",
          "processes");
  private static final Set<String> EFFECTIVE_RECORD_ARRAYS =
      Set.of(
          "objects",
          "detailLines",
          "relations",
          "actions",
          "rules",
          "measures",
          "metrics",
          "dimensions",
          "effects",
          "processes");
  private static final Set<String> OBJECT_REFERENCE_CATEGORIES = Set.of("objects");
  private static final Set<String> TARGET_REFERENCE_CATEGORIES = Set.of("objects", "actions");
  private static final Set<String> OPERAND_REFERENCE_CATEGORIES = Set.of("measures", "metrics");

  private enum Kind {
    SAME,
    DIFFERENT,
    PATCH_FIELDS,
    MOVE_OWNER,
    ISOLATE,
    ADD_RECORD
  }

  private record RecordRef(String category, String key) {}

  private record Decision(
      int index,
      ObjectNode raw,
      String decisionId,
      Kind kind,
      RecordRef target,
      ObjectNode before,
      ObjectNode after,
      String leftKey,
      String rightKey) {}

  private static final class Rejection extends Exception {
    private final String reasonCode;

    Rejection(String reasonCode) {
      this.reasonCode = reasonCode;
    }

    String reasonCode() {
      return reasonCode;
    }
  }

  private OntologyRefinementOverlay() {}

  /**
   * Creates a candidate-only effective catalog from the exact frozen handoff, then applies the
   * supplied second-layer readings. The first-layer records remain complete candidates even when
   * their historical admission was withheld; this method never derives objects by names or old
   * admission flags.
   */
  public static OntologyRefinementInput.EffectiveCatalog apply(
      OntologyRefinementInput input, List<OntologyRefinementInput.ReadingResult> results) {
    Objects.requireNonNull(input, "refinement input");
    return apply(input, baselineFromInput(input), results);
  }

  /**
   * Applies readings only to a catalog bound to the exact source basis and frozen scope of {@code
   * input}. A schema-valid response is a candidate, not an adoption or formal admission.
   */
  public static OntologyRefinementInput.EffectiveCatalog apply(
      OntologyRefinementInput input,
      OntologyRefinementInput.EffectiveCatalog baseline,
      List<OntologyRefinementInput.ReadingResult> results) {
    return applyInternal(input, baseline, results, null);
  }

  /** Supplies replay observations to a verifying Reader; observations alone carry no authority. */
  public static OntologyRefinementInput.EffectiveCatalog applyWithIsolatedTrace(
      OntologyRefinementInput input, List<OntologyRefinementInput.ReadingResult> results,
      List<ObjectNode> trace) {
    Objects.requireNonNull(trace, "replay trace");
    return applyInternal(input, baselineFromInput(input), results, trace);
  }

  private static OntologyRefinementInput.EffectiveCatalog applyInternal(
      OntologyRefinementInput input, OntologyRefinementInput.EffectiveCatalog baseline,
      List<OntologyRefinementInput.ReadingResult> results, List<ObjectNode> trace) {
    Objects.requireNonNull(input, "refinement input");
    Objects.requireNonNull(baseline, "effective catalog baseline");
    Objects.requireNonNull(results, "refinement reading results");

    ObjectNode catalog = baseline.toJson();
    requireExactBinding(input, catalog);
    ensureEffectiveArrays(catalog);

    int resultIndex = 0;
    for (OntologyRefinementInput.ReadingResult result : List.copyOf(results)) {
      if (result == null) {
        appendIssue(catalog, resultIndex, "reading", null, "READING_RESULT_MISSING");
        resultIndex++;
        continue;
      }
      ObjectNode saved = result.toJson();
      appendReadingDiagnostics(catalog, saved, resultIndex);
      try {
        ResponseContext context = responseContext(saved, resultIndex, trace);
        if (context.response() == null) {
          appendIssue(catalog, resultIndex, context.kind(), null, "RESPONSE_OBJECT_REQUIRED");
        } else if ("BUILD".equals(context.kind())) {
          if ("ontology-refinement-response-v3".equals(text(context.response(), "schemaVersion"))) {
            applySourceUnitBoundBuild(input, catalog, context);
          } else if ("ontology-refinement-response-v2".equals(text(context.response(), "schemaVersion"))) {
            applyCanonicalCatalogBuild(catalog, context);
          } else {
            applyBuild(catalog, context);
          }
        } else if ("PATCH".equals(context.kind())) {
          retainPatchProposal(catalog, context);
        } else {
          appendIssue(catalog, resultIndex, context.kind(), null, "REQUEST_KIND_UNSUPPORTED");
        }
      } catch (RuntimeException invalid) {
        appendIssue(catalog, resultIndex, "reading", null, diagnosticCode(invalid));
      }
      resultIndex++;
    }
    return new OntologyRefinementInput.EffectiveCatalog(catalog);
  }

  private static OntologyRefinementInput.EffectiveCatalog baselineFromInput(
      OntologyRefinementInput input) {
    ObjectNode catalog = JSON.objectNode();
    ObjectNode inputValue = input.toJson();
    boolean v2 =
        OntologyRefinementInput.VERSION_V2.equals(inputValue.path("schemaVersion").asText());
    catalog.put(
        "schemaVersion",
        v2
            ? OntologyRefinementInput.EffectiveCatalog.VERSION_V2
            : OntologyRefinementInput.EffectiveCatalog.VERSION);
    catalog.set("sourceBasis", input.sourceBasis());
    catalog.set("scope", inputValue.path("scope").deepCopy());
    JsonNode checkpoint = inputValue.get("baseCheckpoint");
    if (checkpoint != null) {
      catalog.set("baseCheckpoint", checkpoint.deepCopy());
    }
    ObjectNode metadata = catalog.putObject("metadata");
    metadata.put("candidateState", "CANDIDATE_UNREVIEWED");
    metadata.put("adoptionState", "NOT_ADOPTED");
    metadata.put("sourceReviewState", "NOT_SOURCE_REVIEWED");
    metadata.put("formalState", "NOT_FORMALLY_ADMITTED");
    ensureEffectiveArrays(catalog);
    catalog.set("rawArtifacts", inputValue.path("rawArtifacts").deepCopy());

    ObjectNode projectionData = catalog.putObject("projectionData");
    ArrayNode candidates = projectionData.putArray("candidateRecords");
    ArrayNode unadopted = projectionData.putArray("unadoptedRecords");
    int index = 0;
    for (JsonNode recordValue : inputValue.path("records")) {
      ObjectNode record = (ObjectNode) recordValue;
      ObjectNode candidate = JSON.objectNode();
      ObjectNode identity = candidate.putObject("identity");
      copyIfPresent(record, identity, "taskRef");
      copyIfPresent(record, identity, "kind");
      copyIfPresent(record, identity, "sourceKind");
      copyIfPresent(record, identity, "responseFingerprint");
      copyIfPresent(record, identity, "inputFingerprint");
      candidate.set("recordKeys", record.path("recordKeys").deepCopy());
      candidate.set("record", record.deepCopy());
      candidate.put("candidateState", "CANDIDATE_UNREVIEWED");
      candidate.put("adoptionState", "NOT_ADOPTED");
      candidate.put("sourceReviewState", "NOT_SOURCE_REVIEWED");
      candidate.put("formalState", "NOT_FORMALLY_ADMITTED");
      candidates.add(candidate.deepCopy());
      unadopted.add(candidate);
      if (!(record.get("payload") instanceof ObjectNode)) {
        appendIssue(
            catalog,
            index,
            "input",
            text(record, "taskRef"),
            "ORIGINAL_RECORD_PAYLOAD_UNAVAILABLE");
      }
      index++;
    }
    if (v2) addTaskDispositions(inputValue, projectionData);
    return new OntologyRefinementInput.EffectiveCatalog(catalog);
  }

  private static void addTaskDispositions(ObjectNode input, ObjectNode projectionData) {
    JsonNode stage = input.path("publishedStage");
    ArrayNode dispositions = projectionData.putArray("taskDispositions");
    for (JsonNode finalRef : stage.path("finalTaskRefs")) {
      String taskRef = finalRef.asText();
      ObjectNode disposition = dispositions.addObject();
      disposition.put("taskRef", taskRef);
      JsonNode outcome = null;
      for (JsonNode item : stage.path("outcomes")) {
        if (taskRef.equals(item.path("taskRef").asText())) outcome = item;
      }
      if (outcome == null) {
        disposition.put("answerState", "NOT_IN_STAGE");
      } else {
        disposition.put("publishedStatus", outcome.path("status").asText());
        disposition.put(
            "answerState",
            outcome.path("responsePresent").booleanValue() ? "PRESENT" : "MISSING_RESPONSE");
      }
      ArrayNode artifacts = disposition.putArray("rawArtifacts");
      for (JsonNode artifact : input.path("rawArtifacts")) {
        if (taskRef.equals(artifact.path("taskRef").asText())) artifacts.add(artifact.deepCopy());
      }
      ArrayNode identities = disposition.putArray("candidates");
      for (JsonNode record : input.path("records")) {
        if (!taskRef.equals(record.path("taskRef").asText())) continue;
        ObjectNode identity = identities.addObject();
        for (String field :
            List.of(
                "taskRef",
                "kind",
                "sourceKind",
                "responseFingerprint",
                "inputFingerprint",
                "recordKeys",
                "rawParts",
                "privateMetadata",
                "outcomeMetadata",
                "sourceMapRefs")) {
          identity.set(field, record.path(field).deepCopy());
        }
        ArrayNode maps = identity.putArray("sourceMaps");
        for (JsonNode ref : record.path("sourceMapRefs")) {
          for (JsonNode sourceMap : input.path("sourceMaps")) {
            if (ref.asText().equals(sourceMap.path("ref").asText())) maps.add(sourceMap.deepCopy());
          }
        }
      }
    }
  }

  private static void requireExactBinding(OntologyRefinementInput input, ObjectNode catalog) {
    ObjectNode inputValue = input.toJson();
    boolean inputV2 =
        OntologyRefinementInput.VERSION_V2.equals(inputValue.path("schemaVersion").asText());
    boolean catalogV2 =
        OntologyRefinementInput.EffectiveCatalog.VERSION_V2.equals(
            catalog.path("schemaVersion").asText());
    if (inputV2 != catalogV2) {
      throw new IllegalArgumentException("ONTOLOGY_REFINEMENT_CATALOG_VERSION_MISMATCH");
    }
    JsonNode expectedBasis = input.sourceBasis();
    JsonNode expectedScope = inputValue.path("scope");
    if (!expectedBasis.equals(catalog.get("sourceBasis"))) {
      throw new IllegalArgumentException("ONTOLOGY_REFINEMENT_CATALOG_SOURCE_BASIS_MISMATCH");
    }
    if (!expectedScope.equals(catalog.get("scope"))) {
      throw new IllegalArgumentException("ONTOLOGY_REFINEMENT_CATALOG_SCOPE_MISMATCH");
    }
    if (inputV2) {
      JsonNode effectiveRaw = catalog.path("rawArtifacts");
      if (!(effectiveRaw instanceof ArrayNode)) {
        throw new IllegalArgumentException("ONTOLOGY_REFINEMENT_CATALOG_DISPOSITIONS_MISMATCH");
      }
      Map<List<String>, JsonNode> rawByIdentity = new LinkedHashMap<>();
      for (JsonNode raw : effectiveRaw) {
        if (!raw.path("taskRef").isTextual()
            || !raw.path("diagnostic").isTextual()
            || rawByIdentity.putIfAbsent(
                    List.of(raw.path("taskRef").textValue(), raw.path("diagnostic").textValue()),
                    raw)
                != null) {
          throw new IllegalArgumentException("ONTOLOGY_REFINEMENT_CATALOG_DISPOSITIONS_MISMATCH");
        }
      }
      for (JsonNode raw : inputValue.path("rawArtifacts")) {
        if (!raw.equals(
            rawByIdentity.get(
                List.of(raw.path("taskRef").textValue(), raw.path("diagnostic").textValue())))) {
          throw new IllegalArgumentException("ONTOLOGY_REFINEMENT_CATALOG_DISPOSITIONS_MISMATCH");
        }
      }
      ObjectNode expected = JSON.objectNode();
      addTaskDispositions(inputValue, expected);
      for (JsonNode node : expected.path("taskDispositions")) {
        ObjectNode disposition = (ObjectNode) node;
        ArrayNode rawArtifacts = disposition.putArray("rawArtifacts");
        for (JsonNode raw : effectiveRaw) {
          if (disposition.path("taskRef").equals(raw.path("taskRef"))) {
            rawArtifacts.add(raw.deepCopy());
          }
        }
      }
      if (!expected
          .path("taskDispositions")
          .equals(catalog.path("projectionData").path("taskDispositions"))) {
        throw new IllegalArgumentException("ONTOLOGY_REFINEMENT_CATALOG_DISPOSITIONS_MISMATCH");
      }
    }
  }

  private static void ensureEffectiveArrays(ObjectNode catalog) {
    for (String field : EFFECTIVE_RECORD_ARRAYS) {
      array(catalog, field);
    }
    array(catalog, "issues");
    array(catalog, "isolated");
    array(catalog, "quarantined");
    array(catalog, "rawArtifacts");
  }

  private static void appendReadingDiagnostics(
      ObjectNode catalog, ObjectNode result, int resultIndex) {
    JsonNode diagnostics = result.get("diagnostics");
    if (!(diagnostics instanceof ArrayNode values)) {
      return;
    }
    String taskKey = text(result, "taskKey");
    for (JsonNode value : values) {
      String code = value instanceof ObjectNode object ? text(object, "code") : null;
      appendIssue(
          catalog,
          resultIndex,
          "reading",
          taskKey,
          code == null ? "READING_DIAGNOSTIC_INVALID" : code);
    }
  }

  private static ResponseContext responseContext(ObjectNode saved, int resultIndex, List<ObjectNode> trace) {
    ObjectNode request = objectValue(saved.get("request"), "REQUEST_RECEIPT_REQUIRED");
    String taskKey = requiredReceiptText(request, "taskId");
    String kind = requiredReceiptText(request, "taskKind");
    if (!taskKey.equals(text(saved, "taskKey")) || !kind.equals(text(saved, "kind"))) {
      throw new IllegalArgumentException("READING_RESULT_REQUEST_IDENTITY_MISMATCH");
    }
    ObjectNode input = decodedObject(request, "inputBase64", "REQUEST_INPUT_INVALID");
    ObjectNode schema = decodedObject(request, "schemaBase64", "REQUEST_SCHEMA_INVALID");
    if (!taskKey.equals(text(input, "taskKey")) || !kind.equals(text(input, "kind"))) {
      throw new IllegalArgumentException("REQUEST_INPUT_IDENTITY_MISMATCH");
    }
    JsonNode responseNode = saved.get("response");
    ObjectNode response =
        responseNode == null || responseNode.isNull()
            ? null
            : objectValue(responseNode, "RESPONSE_OBJECT_REQUIRED");
    ObjectNode sourceMap = null;
    if (saved.get("metadata") instanceof ObjectNode metadata
        && metadata.get("sourceMap") instanceof ObjectNode storedSourceMap) {
      sourceMap = storedSourceMap.deepCopy();
    }
    return new ResponseContext(resultIndex, taskKey, kind, input, schema, response, sourceMap, trace);
  }

  private static ObjectNode decodedObject(ObjectNode request, String field, String code) {
    String encoded = requiredReceiptText(request, field);
    try {
      JsonNode parsed =
          CANONICAL.parseStrictJson(ImmutableBytes.copyOf(Base64.getDecoder().decode(encoded)));
      return objectValue(parsed, code);
    } catch (IllegalArgumentException failure) {
      throw new IllegalArgumentException(code, failure);
    }
  }

  private static void applySourceUnitBoundBuild(
      OntologyRefinementInput input, ObjectNode catalog, ResponseContext context) {
    if (!"ontology-refinement-material-v3".equals(text(context.input(), "schemaVersion"))
        || context.sourceMap() == null
        || !(context.sourceMap().get("refinementTask") instanceof ObjectNode task)
        || !context.taskKey().equals(text(task, "taskKey"))) {
      appendIssue(catalog, context.index(), "BUILD", context.taskKey(), "V3_SOURCE_BINDING_INVALID");
      return;
    }
    Map<String, String> verified = verifiedSourceBoundCandidates(input, context.input(), task);
    applyCanonicalCatalogBuild(catalog, context, verified);
  }

  private static Map<String, String> verifiedSourceBoundCandidates(
      OntologyRefinementInput input, ObjectNode presented, ObjectNode task) {
    return verifiedCanonicalCandidates(input, presented, task, true);
  }

  private static Map<String, String> verifiedCanonicalCandidates(
      OntologyRefinementInput input, ObjectNode presented, ObjectNode task,
      boolean publicShortKeyOmitted) {
    Map<String, ObjectNode> issued = new LinkedHashMap<>();
    for (JsonNode value : task.path("candidateMenu")) {
      if (!(value instanceof ObjectNode candidate)) continue;
      String key = text(candidate, "key");
      if (key == null || issued.putIfAbsent(key, candidate) != null)
        throw new IllegalArgumentException("REQUEST_INPUT_CANDIDATES_INVALID");
    }
    Map<String, String> verified = new LinkedHashMap<>();
    Map<String, List<ObjectNode>> canonicalByTask = new LinkedHashMap<>();
    Set<String> unavailableTasks = new LinkedHashSet<>();
    Set<String> seen = new LinkedHashSet<>();
    for (JsonNode value : presented.path("candidates")) {
      if (!(value instanceof ObjectNode publicCandidate))
        throw new IllegalArgumentException("REQUEST_INPUT_CANDIDATES_INVALID");
      String key = text(publicCandidate, "key");
      if (key == null || !seen.add(key))
        throw new IllegalArgumentException("REQUEST_INPUT_CANDIDATES_INVALID");
      ObjectNode original = issued.get(key);
      if (original == null) continue;
      ObjectNode expected = original.deepCopy();
      if (publicShortKeyOmitted) expected.remove("shortKey");
      if (!expected.equals(publicCandidate)) continue;
      String taskRef = text(original, "taskRef");
      if (taskRef == null || unavailableTasks.contains(taskRef)) continue;
      try {
        List<ObjectNode> canonical = canonicalByTask.get(taskRef);
        if (canonical == null) {
          canonical = input.canonicalCandidateMenu(List.of(taskRef));
          canonicalByTask.put(taskRef, canonical);
        }
        if (OntologyRefinementInput.matchesCanonicalCandidate(canonical, original))
          verified.put(key, text(original, "category"));
      } catch (IllegalArgumentException outsideScope) {
        // A single foreign or drifted candidate cannot authorize its dependent references.
        unavailableTasks.add(taskRef);
      }
    }
    return Map.copyOf(verified);
  }

  private static void applyCanonicalCatalogBuild(ObjectNode catalog, ResponseContext context) {
    applyCanonicalCatalogBuild(catalog, context, null);
  }

  private static void applyCanonicalCatalogBuild(
      ObjectNode catalog, ResponseContext context, Map<String, String> verifiedCandidates) {
    ObjectNode response = context.response();
    if (!context.taskKey().equals(text(response, "taskKey"))
        || !matchesValueSchema(context.schema(), response)) {
      appendIssue(
          catalog,
          context.index(),
          "BUILD",
          context.taskKey(),
          "ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID");
      return;
    }
    if (!context.input().has("targetSlots")) {
      List<String> kinds = requestedRecordKinds(context.input(), context.schema());
      addCanonicalCatalogRecords(catalog, context, kinds, response, null, null, verifiedCandidates);
      return;
    }
    if (context.sourceMap() == null
        || !(context.sourceMap().get("targetSlots") instanceof ObjectNode privateSlots)) {
      appendIssue(catalog, context.index(), "BUILD", context.taskKey(), "TARGET_SLOTS_UNAVAILABLE");
      return;
    }
    ObjectNode publicSlots = privateSlots.deepCopy();
    publicSlots
        .elements()
        .forEachRemaining(
            value -> {
              if (value instanceof ObjectNode slot) slot.remove("targetRef");
            });
    if (!publicSlots.equals(context.input().path("targetSlots"))) {
      appendIssue(catalog, context.index(), "BUILD", context.taskKey(), "TARGET_SLOTS_MISMATCH");
      return;
    }
    ObjectNode targets = (ObjectNode) response.path("byTarget");
    targets
        .fields()
        .forEachRemaining(
            entry -> {
              String slotKey = entry.getKey();
              JsonNode slotInput = privateSlots.path(slotKey);
              if (verifiedCandidates != null
                  && !verifiedBuildSlotTarget(context, slotInput, verifiedCandidates)) {
                JsonNode slotRecords = entry.getValue().path("records");
                slotRecords.fields().forEachRemaining(group -> {
                  for (JsonNode value : group.getValue())
                    isolate(catalog, context, group.getKey(), value, "TARGET_REFERENCE_UNVERIFIED");
                });
                return;
              }
              if ("NO_SUPPORTED_ADDITION".equals(entry.getValue().path("status").asText())) {
                JsonNode records = entry.getValue().path("records");
                boolean hasRecords = false;
                for (JsonNode values : records) {
                  if (values.isArray() && !values.isEmpty()) {
                    hasRecords = true;
                    break;
                  }
                }
                if (hasRecords) {
                  ObjectNode isolatedSlot = ((ObjectNode) entry.getValue()).deepCopy();
                  isolatedSlot.put("targetSlot", slotKey);
                  isolatedSlot.set("targetRef", slotInput.path("targetRef").deepCopy());
                  isolate(
                      catalog,
                      context,
                      "targetSlot",
                      isolatedSlot,
                      "SLOT_STATUS_CONTRADICTS_RECORDS");
                }
                return;
              }
              List<String> kinds = new ArrayList<>();
              slotInput.path("requestedKinds").forEach(kind -> kinds.add(kind.asText()));
              addCanonicalCatalogRecords(
                  catalog,
                  context,
                  kinds,
                  entry.getValue().path("records"),
                  slotKey,
                  slotInput.path("targetRef"),
                  verifiedCandidates);
            });
  }

  private static boolean verifiedBuildSlotTarget(
      ResponseContext context, JsonNode slot, Map<String, String> verifiedCandidates) {
    JsonNode target = slot.path("targetRef");
    JsonNode facet = slot.path("facet");
    for (JsonNode candidate : context.sourceMap().path("refinementTask").path("candidateMenu")) {
      if (!verifiedCandidates.containsKey(candidate.path("key").asText())) continue;
      JsonNode facets = candidate.path("sourceFacets");
      if (facets.isArray() && facets.size() == 1 && facets.get(0).equals(target)
          && candidate.path("record").equals(facet)) return true;
    }
    return false;
  }

  private static void addCanonicalCatalogRecords(
      ObjectNode catalog,
      ResponseContext context,
      List<String> kinds,
      JsonNode records,
      String slotKey,
      JsonNode targetRef,
      Map<String, String> verifiedCandidates) {
    Map<String, List<ObjectNode>> valid = new LinkedHashMap<>();
    for (String kind : kinds) {
      List<ObjectNode> values = new ArrayList<>();
      records.path(kind).forEach(value -> values.add(((ObjectNode) value).deepCopy()));
      valid.put(kind, values);
    }
    List<ResponseRecord> responseRecords = responseRecords(kinds, valid);
    // Materialize document parents before their detail lines even when the response orders
    // a line first. All other records retain their relative order.
    List<ResponseRecord> orderedRecords = new ArrayList<>();
    for (ResponseRecord record : responseRecords) {
      if ("objects".equals(record.category()) && "DOCUMENT".equals(text(record.record(), "kind")))
        orderedRecords.add(record);
    }
    for (ResponseRecord record : responseRecords) {
      if (!("objects".equals(record.category())
          && "DOCUMENT".equals(text(record.record(), "kind")))) orderedRecords.add(record);
    }
    ResponseContext localContext =
        slotKey == null
            ? context
            : new ResponseContext(
                context.index(),
                context.taskKey() + ":" + slotKey,
                context.kind(),
                context.input(),
                context.schema(),
                context.response(),
                context.sourceMap(), context.trace());
    ResponseLocalKeyNamespace localKeys =
        responseLocalKeyNamespace(catalog, localContext, responseRecords);
    Map<String, String> candidateCategories = verifiedCandidates == null
        ? candidateCategories(context.input()) : verifiedCandidates;
    for (ResponseRecord responseRecord : orderedRecords) {
      String localKey = text(responseRecord.record(), "key");
      String rejection = localKeys.rejection(localKey);
      if (rejection != null) {
        isolate(catalog, context, responseRecord.category(), responseRecord.record(), rejection);
        continue;
      }
      ObjectNode candidate = localKeys.rewrite(responseRecord);
      String referenceFailure =
          canonicalCatalogReferenceFailure(
              catalog,
              context,
              responseRecord.category(),
              candidate,
              candidateCategories,
              localKeys);
      if (referenceFailure != null) {
        isolate(
            catalog,
            localContext,
            responseRecord.category(),
            responseRecord.record(),
            referenceFailure);
        captureIsolatedReplay(context, slotKey, records, responseRecord, candidate, localKeys, catalog);
        continue;
      }
      if (slotKey != null) {
        candidate.set("targetRef", targetRef.deepCopy());
        candidate.put("targetSlot", slotKey);
      }
      int previousIsolated = array(catalog, "isolated").size();
      addCandidateRecord(
          catalog,
          localContext,
          responseRecord.category(),
          candidate,
          candidateCategories,
          localKeys,
          localKeys.origin(responseRecord.category(), localKey));
      if (array(catalog, "isolated").size() == previousIsolated + 1)
        captureIsolatedReplay(context, slotKey, records, responseRecord, candidate, localKeys, catalog);
    }
  }

  private static void captureIsolatedReplay(
      ResponseContext context, String slotKey, JsonNode records, ResponseRecord source,
      ObjectNode rewritten, ResponseLocalKeyNamespace namespace, ObjectNode catalog) {
    if (context.trace() == null || slotKey == null) return;
    String kind = "relations".equals(source.category()) ? "links" : source.category();
    JsonNode rawValues = records.path(kind);
    if (!rawValues.isArray()) return;
    int index = -1;
    for (int i = 0; i < rawValues.size(); i++) {
      if (rawValues.get(i).equals(source.record())) {
        if (index >= 0) return;
        index = i;
      }
    }
    GeneratedKeyOrigin origin = namespace.origin(source.category(), text(source.record(), "key"));
    if (index < 0 || origin == null) return;
    ArrayNode isolated = array(catalog, "isolated");
    if (isolated.isEmpty() || !(isolated.get(isolated.size() - 1) instanceof ObjectNode row)) return;
    ObjectNode trace = JSON.objectNode();
    trace.put("taskKey", context.taskKey());
    trace.put("targetSlot", slotKey);
    trace.put("category", source.category());
    trace.put("recordPath", "/byTarget/" + slotKey.replace("~", "~0").replace("/", "~1")
        + "/records/" + kind.replace("~", "~0").replace("/", "~1") + "/" + index);
    trace.put("namespaceAddress", origin.address());
    trace.set("rawRecord", source.record().deepCopy());
    trace.set("rewrittenRecord", rewritten.deepCopy());
    trace.set("isolatedRow", row.deepCopy());
    ArrayNode recordedNamespace = trace.putArray("namespace");
    namespace.origins().values().stream().sorted(java.util.Comparator.comparing(GeneratedKeyOrigin::localKey))
        .forEach(entry -> recordedNamespace.addObject().put("localKey", entry.localKey())
            .put("category", entry.category()).put("address", entry.address()));
    context.trace().add(trace);
  }

  /** Reuses a saved replay namespace for typed projection; this transformation grants no authority. */
  public static ObjectNode rewriteWithRecordedNamespace(ObjectNode record, String category, ArrayNode recordedNamespace) {
    return recordedNamespace(recordedNamespace).rewrite(new ResponseRecord(category, record));
  }

  private static ResponseLocalKeyNamespace recordedNamespace(ArrayNode recordedNamespace) {
    Map<String, GeneratedKeyOrigin> origins = new LinkedHashMap<>();
    Map<String, String> categories = new LinkedHashMap<>();
    for (JsonNode entry : recordedNamespace) {
      if (!(entry instanceof ObjectNode row)) throw new IllegalArgumentException("invalid replay namespace");
      String key = text(row, "localKey"), kind = text(row, "category"), address = text(row, "address");
      if (key == null || kind == null || address == null || origins.putIfAbsent(key, new GeneratedKeyOrigin(kind, key, address)) != null
          || categories.putIfAbsent(address, kind) != null) throw new IllegalArgumentException("invalid replay namespace");
    }
    return new ResponseLocalKeyNamespace(Map.of(), Map.copyOf(origins), Map.copyOf(categories));
  }

  static void validateRecordedProjectedMembers(
      OntologyRefinementInput input, ObjectNode baseline, List<ObjectNode> objects, ObjectNode relation,
      ObjectNode readingResult, ArrayNode namespaceWire) {
    ObjectNode staged = JSON.objectNode().setAll(baseline);
    ArrayNode stagedObjects = JSON.arrayNode();
    stagedObjects.addAll(array(baseline, "objects"));
    staged.set("objects", stagedObjects);
    for (ObjectNode object : objects) {
      String key = text(object, "key");
      if (key == null || hasEffectiveKey(staged, key)) throw new IllegalArgumentException("dependency address collision");
      stagedObjects.add(object.deepCopy());
    }
    ResponseContext context = responseContext(readingResult, 0, null);
    ResponseLocalKeyNamespace namespace = recordedNamespace(namespaceWire);
    Map<String, String> candidates = "ontology-refinement-response-v3".equals(text(context.response(), "schemaVersion"))
        ? verifiedSourceBoundCandidates(input, context.input(), (ObjectNode) context.sourceMap().path("refinementTask"))
        : candidateCategories(context.input());
    for (ObjectNode object : objects) {
      String failure = canonicalCatalogReferenceFailure(staged, context, "objects", object, candidates, namespace);
      if (failure == null) failure = postResponseReferenceFailure(staged, "objects", object, candidates, namespace,
          "ontology-refinement-response-v3".equals(text(context.response(), "schemaVersion")));
      if (failure != null) throw new IllegalArgumentException("dependency typed reference invalid: " + failure);
    }
    if (relation != null) {
      String failure = canonicalCatalogReferenceFailure(staged, context, "relations", relation, candidates, namespace);
      Set<String> verifiedCanonicalObjects = Set.of();
      if ("ontology-refinement-response-v2".equals(text(context.response(), "schemaVersion"))) {
        JsonNode frozenTask = readingResult.path("metadata").path("frozenTask");
        if (!(frozenTask instanceof ObjectNode task)) throw new IllegalArgumentException("frozen BUILD task missing");
        Map<String, String> verified = verifiedCanonicalCandidates(input, context.input(), task, false);
        verifiedCanonicalObjects = verified.entrySet().stream()
            .filter(entry -> "objects".equals(entry.getValue()))
            .map(Map.Entry::getKey).collect(java.util.stream.Collectors.toUnmodifiableSet());
      }
      if (failure == null) failure = postResponseReferenceFailure(staged, "relations", relation, candidates, namespace,
          "ontology-refinement-response-v3".equals(text(context.response(), "schemaVersion")), verifiedCanonicalObjects);
      if (failure != null) throw new IllegalArgumentException("relation typed reference invalid: " + failure);
    }
  }

  /** Finite structural check; the caller must authenticate all inputs before using the result. */
  static List<ObjectNode> validateRecordedObjectDependencies(
      ObjectNode catalog, ArrayNode objects, ArrayNode recordedNamespace,
      Set<String> requiredRawKeys, Set<String> verifiedExternalObjects) {
    Map<String, ObjectNode> raw = new LinkedHashMap<>();
    for (JsonNode value : objects) {
      if (!(value instanceof ObjectNode object)) throw new IllegalArgumentException("invalid dependency object");
      String key = text(object, "key");
      if (key == null || raw.putIfAbsent(key, object) != null) throw new IllegalArgumentException("ambiguous dependency object");
    }
    Map<String, String> kinds = new LinkedHashMap<>(), addresses = new LinkedHashMap<>();
    for (JsonNode entry : recordedNamespace) {
      if (!(entry instanceof ObjectNode row)) throw new IllegalArgumentException("invalid replay namespace");
      String key = text(row, "localKey"), kind = text(row, "category"), address = text(row, "address");
      if (key == null || kind == null || address == null || kinds.putIfAbsent(key, kind) != null
          || addresses.putIfAbsent(key, address) != null) throw new IllegalArgumentException("invalid replay namespace");
    }
    LinkedHashSet<String> visited = new LinkedHashSet<>();
    java.util.ArrayDeque<String> pending = new java.util.ArrayDeque<>(requiredRawKeys);
    while (!pending.isEmpty()) {
      String key = pending.removeFirst();
      if (!visited.add(key)) continue;
      ObjectNode object = raw.get(key);
      if (object == null) {
        if ((kinds.containsKey(key) && !"objects".equals(kinds.get(key)))
            || !verifiedExternalObjects.contains(key)) throw new IllegalArgumentException("unknown typed object dependency");
        continue;
      }
      if (!"objects".equals(kinds.get(key)) || !addresses.containsKey(key))
        throw new IllegalArgumentException("wrong typed object dependency");
      for (String dependency : objectDependencyRefs(object)) {
        if (raw.containsKey(dependency)) pending.add(dependency);
        else if ((kinds.containsKey(dependency) && !"objects".equals(kinds.get(dependency)))
            || !verifiedExternalObjects.contains(dependency))
          throw new IllegalArgumentException("unknown typed object dependency");
      }
    }
    for (String key : visited) {
      ObjectNode object = raw.get(key);
      if (object == null || !"DETAIL_LINE".equals(text(object, "kind"))) continue;
      Set<String> parents = new HashSet<>();
      String cursor = key;
      while (raw.containsKey(cursor) && "DETAIL_LINE".equals(text(raw.get(cursor), "kind"))) {
        if (!parents.add(cursor)) throw new IllegalArgumentException("detail parent cycle");
        String next = text(raw.get(cursor), "documentRef");
        if (next == null || next.isBlank()) throw new IllegalArgumentException("detail parent unavailable");
        cursor = next;
      }
      ObjectNode parent = raw.get(cursor);
      if (parent != null) {
        if (!"DOCUMENT".equals(text(parent, "kind"))) throw new IllegalArgumentException("detail parent is not a document");
      } else {
        String address = addresses.getOrDefault(cursor, cursor);
        boolean document = false;
        for (JsonNode value : catalog.path("objects"))
          if (address.equals(value.path("key").asText()) && "DOCUMENT".equals(value.path("kind").asText())) document = true;
        if (!verifiedExternalObjects.contains(cursor) || !document) throw new IllegalArgumentException("detail parent is not a document");
      }
    }
    List<ObjectNode> projected = new ArrayList<>();
    for (JsonNode value : objects) {
      ObjectNode object = (ObjectNode) value;
      if (visited.contains(text(object, "key"))) projected.add(rewriteWithRecordedNamespace(object, "objects", recordedNamespace));
    }
    return List.copyOf(projected);
  }

  private static Set<String> objectDependencyRefs(ObjectNode record) {
    Set<String> refs = new LinkedHashSet<>();
    JsonNode parent = record.get("documentRef");
    if (parent != null && parent.isTextual()) refs.add(parent.textValue());
    for (String field : List.of("owners", "targets")) collectTextRefs(record.get(field), refs);
    for (JsonNode action : record.path("actions")) {
      collectTextRefs(action.get("owners"), refs); collectTextRefs(action.get("targets"), refs);
    }
    return refs;
  }

  private static void collectTextRefs(JsonNode values, Set<String> refs) {
    if (values == null || values.isNull()) return;
    if (!values.isArray()) throw new IllegalArgumentException("invalid typed object references");
    for (JsonNode value : values) {
      if (!value.isTextual() || value.textValue().isBlank()) throw new IllegalArgumentException("invalid typed object reference");
      refs.add(value.textValue());
    }
  }

  /** Projects a verified original BUILD member with the existing source-review semantics. */
  static ObjectNode materializeRecordedMember(ObjectNode projected, ObjectNode readingResult,
      String slot, JsonNode targetRef) {
    return materializeRecordedMember(projected, projected, readingResult, slot, targetRef);
  }

  static ObjectNode materializeRecordedMember(ObjectNode projected, ObjectNode reviewRecord,
      ObjectNode readingResult, String slot, JsonNode targetRef) {
    ResponseContext context = responseContext(readingResult, 0, null);
    SourceReview review = reviewSourceEvidence(reviewRecord, context);
    if (!review.diagnostics().isEmpty()) throw new IllegalArgumentException("dependency source evidence invalid");
    ObjectNode candidate = projected.deepCopy();
    candidate.set("targetRef", targetRef.deepCopy());
    candidate.put("targetSlot", slot);
    candidate.put("candidateState", "CANDIDATE");
    candidate.put("adoptionState", "NOT_ADOPTED");
    candidate.put("sourceReviewState", review.sourceReviewed() ? "SOURCE_REVIEWED" : "UNREVIEWED");
    candidate.put("formalState", "NOT_FORMALLY_ADMITTED");
    candidate.put("candidate", true); candidate.put("adopted", false);
    candidate.put("sourceReviewed", review.sourceReviewed()); candidate.put("formallyAdmitted", false);
    ObjectNode sourceReview = candidate.putObject("sourceReview");
    sourceReview.put("state", review.sourceReviewed() ? "SOURCE_REVIEWED" : "UNREVIEWED");
    sourceReview.set("receipts", review.receipts());
    return candidate;
  }

  private static String canonicalCatalogReferenceFailure(
      ObjectNode catalog,
      ResponseContext context,
      String category,
      ObjectNode record,
      Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys) {
    if ("objects".equals(category) && "DETAIL_LINE".equals(text(record, "kind"))) {
      String parent = text(record, "documentRef");
      if (!validObjectReference(catalog, parent, candidateCategories, localKeys)
          || !isDocumentReference(catalog, context.input(), parent)) {
        return "DETAIL_LINE_PARENT_UNRESOLVED";
      }
    }
    for (String field : List.of("referenceDirection", "businessDirection")) {
      JsonNode value = record.get(field);
      if (value instanceof ObjectNode direction
          && (!validObjectReference(
                  catalog, text(direction, "fromRef"), candidateCategories, localKeys)
              || !validObjectReference(
                  catalog, text(direction, "toRef"), candidateCategories, localKeys))) {
        return "UNKNOWN_TYPED_ENDPOINT";
      }
    }
    if (record.get("connections") instanceof ArrayNode connections) {
      for (JsonNode value : connections) {
        ObjectNode connection = (ObjectNode) value;
        if (!validObjectReference(
                catalog, text(connection, "holderRef"), candidateCategories, localKeys)
            || !validObjectReference(
                catalog, text(connection, "targetRef"), candidateCategories, localKeys)) {
          return "UNKNOWN_TYPED_ENDPOINT";
        }
      }
    }
    if (record.get("relationships") instanceof ArrayNode relationships) {
      for (JsonNode value : relationships) {
        String failure =
            canonicalCatalogReferenceFailure(
                catalog, context, "relations", (ObjectNode) value, candidateCategories, localKeys);
        if (failure != null) return failure;
      }
    }
    return null;
  }

  private static boolean isDocumentReference(ObjectNode catalog, ObjectNode input, String key) {
    if (key == null) return false;
    for (JsonNode value : array(catalog, "objects")) {
      if (key.equals(textFrom(value, "key"))) return "DOCUMENT".equals(textFrom(value, "kind"));
    }
    for (JsonNode value : input.path("candidates")) {
      if (key.equals(textFrom(value, "key")) && "objects".equals(textFrom(value, "category"))) {
        return "DOCUMENT".equals(value.path("record").path("kind").asText());
      }
    }
    return false;
  }

  private static void applyBuild(ObjectNode catalog, ResponseContext context) {
    ObjectNode response = Objects.requireNonNull(context.response(), "build response");
    if (!"ontology-refinement-response-v1".equals(text(response, "schemaVersion"))
        || !context.taskKey().equals(text(response, "taskKey"))) {
      appendIssue(
          catalog,
          context.index(),
          context.kind(),
          context.taskKey(),
          "RESPONSE_ROOT_IDENTITY_MISMATCH");
      return;
    }

    List<String> requestedKinds = requestedRecordKinds(context.input(), context.schema());
    Map<String, List<ObjectNode>> shapeValid = new LinkedHashMap<>();
    for (String kind : requestedKinds) {
      JsonNode values = response.get(kind);
      if (!(values instanceof ArrayNode records)) {
        appendIssue(
            catalog, context.index(), kind, context.taskKey(), "RESPONSE_COLLECTION_REQUIRED");
        continue;
      }
      List<ObjectNode> retained = new ArrayList<>();
      for (int recordIndex = 0; recordIndex < records.size(); recordIndex++) {
        JsonNode candidate = records.get(recordIndex);
        if (!(candidate instanceof ObjectNode record)) {
          isolate(catalog, context, kind, candidate, "RESPONSE_RECORD_NOT_OBJECT");
        } else if (!matchesRecordSchema(context.schema(), kind, record)) {
          isolate(catalog, context, kind, record, "ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID");
        } else {
          retained.add(record.deepCopy());
        }
      }
      shapeValid.put(kind, List.copyOf(retained));
    }

    List<ResponseRecord> responseRecords = responseRecords(requestedKinds, shapeValid);
    ResponseLocalKeyNamespace localKeys =
        responseLocalKeyNamespace(catalog, context, responseRecords);
    Map<String, String> candidateCategories = candidateCategories(context.input());

    for (ResponseRecord responseRecord : responseRecords) {
      String localKey = text(responseRecord.record(), "key");
      String rejection = localKeys.rejection(localKey);
      if (rejection != null) {
        isolate(catalog, context, responseRecord.category(), responseRecord.record(), rejection);
        continue;
      }
      ObjectNode candidate = localKeys.rewrite(responseRecord);
      addCandidateRecord(
          catalog,
          context,
          responseRecord.category(),
          candidate,
          candidateCategories,
          localKeys,
          localKeys.origin(responseRecord.category(), localKey));
    }
    retainExplicitDecisions(catalog, context);
  }

  private static List<ResponseRecord> responseRecords(
      List<String> requestedKinds, Map<String, List<ObjectNode>> shapeValid) {
    List<ResponseRecord> result = new ArrayList<>();
    for (ObjectNode record : shapeValid.getOrDefault("objects", List.of())) {
      result.add(new ResponseRecord("objects", record));
    }
    for (String kind : requestedKinds) {
      if ("objects".equals(kind)) {
        continue;
      }
      String category = "links".equals(kind) ? "relations" : kind;
      for (ObjectNode record : shapeValid.getOrDefault(kind, List.of())) {
        result.add(new ResponseRecord(category, record));
      }
    }
    return List.copyOf(result);
  }

  /** Replays the existing single-slot BUILD namespace rule; callers authenticate the earlier keys. */
  static ArrayNode recordedBuildNamespace(
      ObjectNode readingResult, String slot, Set<String> provenEarlierKeys) {
    if (slot == null || slot.isBlank() || provenEarlierKeys == null) {
      throw new IllegalArgumentException("recorded BUILD scope missing");
    }
    ResponseContext context = responseContext(readingResult, 0, null);
    JsonNode slots = context.sourceMap() == null ? null : context.sourceMap().path("targetSlots");
    if (!"BUILD".equals(context.kind())
        || !"ontology-refinement-material-v2".equals(text(context.input(), "schemaVersion"))
        || context.response() == null
        || !"ontology-refinement-response-v2".equals(text(context.response(), "schemaVersion"))
        || slots == null || !slots.isObject() || slots.size() != 1 || !slots.path(slot).isObject()
        || !context.response().path("byTarget").isObject()
        || context.response().path("byTarget").size() != 1
        || !context.response().path("byTarget").path(slot).isObject()) {
      throw new IllegalArgumentException("recorded BUILD profile unsupported");
    }
    JsonNode requested = slots.path(slot).path("requestedKinds");
    JsonNode rawRecords = context.response().path("byTarget").path(slot).path("records");
    if (!requested.isArray() || requested.isEmpty() || !rawRecords.isObject()) {
      throw new IllegalArgumentException("recorded BUILD collections missing");
    }
    List<String> kinds = new ArrayList<>();
    Map<String, List<ObjectNode>> records = new LinkedHashMap<>();
    for (JsonNode kind : requested) {
      if (!kind.isTextual() || !BUILD_RECORD_KINDS.contains(kind.textValue())
          || records.containsKey(kind.textValue()) || !rawRecords.path(kind.textValue()).isArray()) {
        throw new IllegalArgumentException("recorded BUILD collection invalid");
      }
      kinds.add(kind.textValue());
      List<ObjectNode> values = new ArrayList<>();
      for (JsonNode row : rawRecords.path(kind.textValue())) {
        if (!(row instanceof ObjectNode object)) throw new IllegalArgumentException("recorded BUILD row invalid");
        values.add(object);
      }
      records.put(kind.textValue(), values);
    }
    ObjectNode collisionKeys = JSON.objectNode();
    for (String category : EFFECTIVE_RECORD_ARRAYS) collisionKeys.putArray(category);
    for (String key : provenEarlierKeys) {
      if (key == null || key.isBlank()) throw new IllegalArgumentException("recorded BUILD key invalid");
      collisionKeys.withArray("objects").addObject().put("key", key);
    }
    ResponseContext local = new ResponseContext(context.index(), context.taskKey() + ":" + slot,
        context.kind(), context.input(), context.schema(), context.response(), context.sourceMap(), null);
    ResponseLocalKeyNamespace namespace =
        responseLocalKeyNamespace(collisionKeys, local, responseRecords(kinds, records));
    ArrayNode result = JSON.arrayNode();
    namespace.origins().values().stream().sorted(java.util.Comparator.comparing(GeneratedKeyOrigin::localKey))
        .forEach(origin -> result.addObject().put("localKey", origin.localKey())
            .put("category", origin.category()).put("address", origin.address()));
    return result;
  }

  private static ResponseLocalKeyNamespace responseLocalKeyNamespace(
      ObjectNode catalog, ResponseContext context, List<ResponseRecord> records) {
    Map<String, Integer> occurrences = new LinkedHashMap<>();
    Set<String> reserved = new LinkedHashSet<>(candidateKeys(context.input()));
    for (ResponseRecord responseRecord : records) {
      String key = text(responseRecord.record(), "key");
      if (key != null && !key.isBlank()) {
        occurrences.merge(key, 1, Integer::sum);
        reserved.add(key);
      }
    }

    Map<String, String> rejections = new LinkedHashMap<>();
    for (Map.Entry<String, Integer> entry : occurrences.entrySet()) {
      if (entry.getValue() > 1) {
        rejections.put(entry.getKey(), "DUPLICATE_GENERATED_KEY");
      } else if (candidateKeys(context.input()).contains(entry.getKey())) {
        rejections.put(entry.getKey(), "AMBIGUOUS_GENERATED_KEY");
      }
    }

    Map<String, GeneratedKeyOrigin> origins = new LinkedHashMap<>();
    for (ResponseRecord responseRecord : records) {
      String localKey = text(responseRecord.record(), "key");
      if (localKey == null || localKey.isBlank() || rejections.containsKey(localKey)) {
        continue;
      }
      if (!Set.of("ontology-refinement-material-v2", "ontology-refinement-material-v3")
              .contains(text(context.input(), "schemaVersion"))
          && !hasEffectiveKey(catalog, localKey)) {
        continue;
      }
      String address = responseLocalAddress(context.taskKey(), responseRecord.category(), localKey);
      for (int suffix = 2;
          reserved.contains(address) || hasEffectiveKey(catalog, address);
          suffix++) {
        address =
            responseLocalAddress(context.taskKey(), responseRecord.category(), localKey)
                + ":"
                + suffix;
      }
      reserved.add(address);
      origins.put(localKey, new GeneratedKeyOrigin(responseRecord.category(), localKey, address));
    }
    Map<String, String> categories = new LinkedHashMap<>();
    for (ResponseRecord responseRecord : records) {
      String localKey = text(responseRecord.record(), "key");
      if (localKey != null && !localKey.isBlank() && !rejections.containsKey(localKey)) {
        GeneratedKeyOrigin origin = origins.get(localKey);
        categories.put(origin == null ? localKey : origin.address(), responseRecord.category());
      }
    }
    return new ResponseLocalKeyNamespace(
        Map.copyOf(rejections), Map.copyOf(origins), Map.copyOf(categories));
  }

  private static boolean hasEffectiveKey(ObjectNode catalog, String key) {
    for (String category : EFFECTIVE_RECORD_ARRAYS) {
      if (hasKey(array(catalog, category), key)) {
        return true;
      }
    }
    return false;
  }

  private static String responseLocalAddress(String taskKey, String category, String localKey) {
    return "response-local:" + taskKey + ":" + category + ":" + localKey;
  }

  private static List<String> requestedRecordKinds(ObjectNode input, ObjectNode schema) {
    List<String> result = new ArrayList<>();
    JsonNode requested = input.get("recordKinds");
    if (!(requested instanceof ArrayNode values)) {
      throw new IllegalArgumentException("REQUEST_INPUT_RECORD_KINDS_INVALID");
    }
    for (JsonNode value : values) {
      if (!value.isTextual() || !BUILD_RECORD_KINDS.contains(value.textValue())) {
        throw new IllegalArgumentException("REQUEST_INPUT_RECORD_KINDS_INVALID");
      }
      if (!schema.path("properties").has(value.textValue())) {
        throw new IllegalArgumentException("REQUEST_SCHEMA_RECORD_KIND_INVALID");
      }
      result.add(value.textValue());
    }
    return List.copyOf(result);
  }

  private static boolean matchesRecordSchema(ObjectNode schema, String kind, ObjectNode record) {
    JsonNode item = schema.path("properties").path(kind).path("items");
    return matchesValueSchema(item, record);
  }

  private static boolean matchesValueSchema(JsonNode schema, ObjectNode value) {
    if (!schema.isObject()) {
      return false;
    }
    Schema valueSchema =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(schema);
    return valueSchema.validate(value).isEmpty();
  }

  private static void addCandidateRecord(
      ObjectNode catalog,
      ResponseContext context,
      String category,
      ObjectNode record,
      Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys,
      GeneratedKeyOrigin generatedKeyOrigin) {
    String key = text(record, "key");
    if (key == null || key.isBlank()) {
      isolate(catalog, context, category, record, "RESPONSE_RECORD_KEY_REQUIRED");
      return;
    }
    String referenceFailure =
        postResponseReferenceFailure(catalog, category, record, candidateCategories, localKeys,
            "ontology-refinement-response-v3".equals(text(context.response(), "schemaVersion")));
    if (referenceFailure != null) {
      isolate(catalog, context, category, record, referenceFailure);
      return;
    }
    ArrayNode destination = array(catalog, category);
    if (hasKey(destination, key)) {
      isolate(catalog, context, category, record, "DUPLICATE_GENERATED_KEY");
      return;
    }
    SourceReview review = reviewSourceEvidence(record, context);
    ObjectNode candidate = record.deepCopy();
    candidate.put("candidateState", "CANDIDATE");
    candidate.put("adoptionState", "NOT_ADOPTED");
    candidate.put("sourceReviewState", review.sourceReviewed() ? "SOURCE_REVIEWED" : "UNREVIEWED");
    candidate.put("formalState", "NOT_FORMALLY_ADMITTED");
    candidate.put("candidate", true);
    candidate.put("adopted", false);
    candidate.put("sourceReviewed", review.sourceReviewed());
    candidate.put("formallyAdmitted", false);
    ObjectNode sourceReview = candidate.putObject("sourceReview");
    sourceReview.put("state", review.sourceReviewed() ? "SOURCE_REVIEWED" : "UNREVIEWED");
    sourceReview.set("receipts", review.receipts());
    destination.add(candidate);
    if (generatedKeyOrigin != null) {
      retainGeneratedKeyOrigin(catalog, context, generatedKeyOrigin);
    }
    for (String diagnostic : review.diagnostics()) {
      appendIssue(catalog, context.index(), category, key, diagnostic);
    }
  }

  private static void retainGeneratedKeyOrigin(
      ObjectNode catalog, ResponseContext context, GeneratedKeyOrigin origin) {
    ObjectNode metadata;
    JsonNode value = catalog.get("metadata");
    if (value == null || value.isNull()) {
      metadata = JSON.objectNode();
      catalog.set("metadata", metadata);
    } else if (value instanceof ObjectNode object) {
      metadata = object;
    } else {
      throw new IllegalArgumentException("ONTOLOGY_REFINEMENT_CATALOG_METADATA_INVALID");
    }
    ArrayNode origins = array(metadata, "responseLocalKeyOrigins");
    ObjectNode retained = origins.addObject();
    retained.put("taskKey", context.taskKey());
    retained.put("category", origin.category());
    retained.put("localKey", origin.localKey());
    retained.put("address", origin.address());
  }

  private static void rewriteResponseLocalTypedReferences(
      ObjectNode record, ResponseLocalKeyNamespace localKeys) {
    rewriteResponseLocalReference(record, "from", localKeys, OBJECT_REFERENCE_CATEGORIES);
    rewriteResponseLocalReference(record, "to", localKeys, OBJECT_REFERENCE_CATEGORIES);
    rewriteResponseLocalReference(record, "documentRef", localKeys, OBJECT_REFERENCE_CATEGORIES);
    for (String field : List.of("referenceDirection", "businessDirection")) {
      if (record.get(field) instanceof ObjectNode direction) {
        rewriteResponseLocalReference(direction, "fromRef", localKeys, OBJECT_REFERENCE_CATEGORIES);
        rewriteResponseLocalReference(direction, "toRef", localKeys, OBJECT_REFERENCE_CATEGORIES);
      }
    }
    if (record.get("connections") instanceof ArrayNode connections) {
      for (JsonNode value : connections) {
        if (value instanceof ObjectNode connection) {
          rewriteResponseLocalReference(
              connection, "holderRef", localKeys, OBJECT_REFERENCE_CATEGORIES);
          rewriteResponseLocalReference(
              connection, "targetRef", localKeys, OBJECT_REFERENCE_CATEGORIES);
        }
      }
    }
    rewriteResponseLocalReferences(record.get("owners"), localKeys, OBJECT_REFERENCE_CATEGORIES);
    rewriteResponseLocalReferences(record.get("targets"), localKeys, TARGET_REFERENCE_CATEGORIES);

    JsonNode relationships = record.get("relationships");
    if (relationships instanceof ArrayNode values) {
      for (JsonNode value : values) {
        if (value instanceof ObjectNode relationship) {
          rewriteResponseLocalReference(
              relationship, "from", localKeys, OBJECT_REFERENCE_CATEGORIES);
          rewriteResponseLocalReference(relationship, "to", localKeys, OBJECT_REFERENCE_CATEGORIES);
          for (String field : List.of("referenceDirection", "businessDirection")) {
            if (relationship.get(field) instanceof ObjectNode direction) {
              rewriteResponseLocalReference(
                  direction, "fromRef", localKeys, OBJECT_REFERENCE_CATEGORIES);
              rewriteResponseLocalReference(
                  direction, "toRef", localKeys, OBJECT_REFERENCE_CATEGORIES);
            }
          }
          if (relationship.get("connections") instanceof ArrayNode connections) {
            for (JsonNode connectionValue : connections) {
              if (connectionValue instanceof ObjectNode connection) {
                rewriteResponseLocalReference(
                    connection, "holderRef", localKeys, OBJECT_REFERENCE_CATEGORIES);
                rewriteResponseLocalReference(
                    connection, "targetRef", localKeys, OBJECT_REFERENCE_CATEGORIES);
              }
            }
          }
          rewriteResponseLocalReferences(
              relationship.get("owners"), localKeys, OBJECT_REFERENCE_CATEGORIES);
        }
      }
    }

    JsonNode actions = record.get("actions");
    if (actions instanceof ArrayNode values) {
      for (JsonNode value : values) {
        if (value instanceof ObjectNode action) {
          rewriteResponseLocalReferences(
              action.get("owners"), localKeys, OBJECT_REFERENCE_CATEGORIES);
          rewriteResponseLocalReferences(
              action.get("targets"), localKeys, TARGET_REFERENCE_CATEGORIES);
        }
      }
    }

    JsonNode formula = record.get("formula");
    if (formula instanceof ObjectNode formulaObject
        && formulaObject.get("operands") instanceof ArrayNode operands) {
      for (JsonNode value : operands) {
        if (value instanceof ObjectNode operand) {
          rewriteResponseLocalReference(operand, "key", localKeys, OPERAND_REFERENCE_CATEGORIES);
        }
      }
    }
  }

  private static void rewriteResponseLocalReference(
      ObjectNode record,
      String field,
      ResponseLocalKeyNamespace localKeys,
      Set<String> allowedCategories) {
    JsonNode value = record.get(field);
    if (value != null && value.isTextual()) {
      String replacement = localKeys.address(value.textValue(), allowedCategories);
      if (replacement != null) {
        record.put(field, replacement);
      }
    }
  }

  private static void rewriteResponseLocalReferences(
      JsonNode values, ResponseLocalKeyNamespace localKeys, Set<String> allowedCategories) {
    if (!(values instanceof ArrayNode references)) {
      return;
    }
    for (int index = 0; index < references.size(); index++) {
      JsonNode value = references.get(index);
      if (value.isTextual()) {
        String replacement = localKeys.address(value.textValue(), allowedCategories);
        if (replacement != null) {
          references.set(index, JSON.textNode(replacement));
        }
      }
    }
  }

  private static String postResponseReferenceFailure(
      ObjectNode catalog,
      String category,
      ObjectNode record,
      Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys,
      boolean v3) {
    return postResponseReferenceFailure(catalog, category, record, candidateCategories, localKeys, v3, Set.of());
  }

  private static String postResponseReferenceFailure(
      ObjectNode catalog, String category, ObjectNode record, Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys, boolean v3, Set<String> verifiedCanonicalObjects) {
    if ("relations".equals(category)) {
      String from = text(record, "from");
      String to = text(record, "to");
      if (!validObjectReference(catalog, from, candidateCategories, localKeys)
          || !validObjectReference(catalog, to, candidateCategories, localKeys)) {
        return "UNKNOWN_TYPED_ENDPOINT";
      }
      if ((!hasKey(array(catalog, "objects"), from)
              && !(v3 && "objects".equals(candidateCategories.get(from)))
              && !verifiedCanonicalObjects.contains(from))
          || (!hasKey(array(catalog, "objects"), to)
              && !(v3 && "objects".equals(candidateCategories.get(to)))
              && !verifiedCanonicalObjects.contains(to))) {
        return "UNMATERIALIZED_TYPED_ENDPOINT";
      }
    }
    if (!topLevelOwnerReferencesAreValid(catalog, category, record, candidateCategories, localKeys)
        || !referencesOfCategory(
            catalog,
            record.get("targets"),
            TARGET_REFERENCE_CATEGORIES,
            candidateCategories,
            localKeys)
        || !actionReferencesOfCategory(
            catalog, record.get("actions"), candidateCategories, localKeys)) {
      return "UNKNOWN_TYPED_OWNER";
    }
    if (!relationshipReferencesOfCategory(
        catalog, record.get("relationships"), candidateCategories, localKeys)) {
      return "UNKNOWN_TYPED_ENDPOINT";
    }
    JsonNode formula = record.get("formula");
    if (formula instanceof ObjectNode formulaObject
        && !operandReferencesOfCategory(
            catalog, formulaObject.get("operands"), candidateCategories, localKeys)) {
      return "UNKNOWN_TYPED_OPERAND";
    }
    return null;
  }

  private static boolean topLevelOwnerReferencesAreValid(
      ObjectNode catalog,
      String category,
      ObjectNode record,
      Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys) {
    JsonNode values = record.get("owners");
    if (values == null) {
      return true;
    }
    if (!(values instanceof ArrayNode references)) {
      return false;
    }
    String recordKey = text(record, "key");
    for (JsonNode reference : references) {
      if (!reference.isTextual()) {
        return false;
      }
      String ownerKey = reference.textValue();
      if (!validObjectReference(catalog, ownerKey, candidateCategories, localKeys)
          && !isCurrentGeneratedObjectSelfOwner(category, recordKey, ownerKey, localKeys)) {
        return false;
      }
    }
    return true;
  }

  private static boolean isCurrentGeneratedObjectSelfOwner(
      String category, String recordKey, String ownerKey, ResponseLocalKeyNamespace localKeys) {
    return "objects".equals(category)
        && ownerKey.equals(recordKey)
        && "objects".equals(localKeys.category(ownerKey));
  }

  private static boolean referencesOfCategory(
      ObjectNode catalog,
      JsonNode values,
      Set<String> allowedCategories,
      Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys) {
    if (values == null) {
      return true;
    }
    if (!(values instanceof ArrayNode references)) {
      return false;
    }
    for (JsonNode reference : references) {
      if (!reference.isTextual()
          || !validReference(
              catalog, reference.textValue(), allowedCategories, candidateCategories, localKeys)) {
        return false;
      }
    }
    return true;
  }

  private static boolean relationshipReferencesOfCategory(
      ObjectNode catalog,
      JsonNode values,
      Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys) {
    if (values == null) {
      return true;
    }
    if (!(values instanceof ArrayNode relationships)) {
      return false;
    }
    for (JsonNode value : relationships) {
      if (!(value instanceof ObjectNode relationship)
          || !validObjectReference(
              catalog, text(relationship, "from"), candidateCategories, localKeys)
          || !validObjectReference(
              catalog, text(relationship, "to"), candidateCategories, localKeys)
          || !referencesOfCategory(
              catalog,
              relationship.get("owners"),
              OBJECT_REFERENCE_CATEGORIES,
              candidateCategories,
              localKeys)) {
        return false;
      }
    }
    return true;
  }

  private static boolean operandReferencesOfCategory(
      ObjectNode catalog,
      JsonNode values,
      Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys) {
    if (!(values instanceof ArrayNode operands)) {
      return false;
    }
    for (JsonNode value : operands) {
      if (!(value instanceof ObjectNode operand)
          || !validReference(
              catalog,
              text(operand, "key"),
              OPERAND_REFERENCE_CATEGORIES,
              candidateCategories,
              localKeys)) {
        return false;
      }
    }
    return true;
  }

  private static boolean actionReferencesOfCategory(
      ObjectNode catalog,
      JsonNode values,
      Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys) {
    if (!(values instanceof ArrayNode actions)) {
      return true;
    }
    for (JsonNode value : actions) {
      if (value instanceof ObjectNode action
          && (!referencesOfCategory(
                  catalog,
                  action.get("owners"),
                  OBJECT_REFERENCE_CATEGORIES,
                  candidateCategories,
                  localKeys)
              || !referencesOfCategory(
                  catalog,
                  action.get("targets"),
                  TARGET_REFERENCE_CATEGORIES,
                  candidateCategories,
                  localKeys))) {
        return false;
      }
    }
    return true;
  }

  private static boolean validObjectReference(
      ObjectNode catalog,
      String reference,
      Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys) {
    return validReference(
        catalog, reference, OBJECT_REFERENCE_CATEGORIES, candidateCategories, localKeys);
  }

  private static boolean validReference(
      ObjectNode catalog,
      String reference,
      Set<String> allowedCategories,
      Map<String, String> candidateCategories,
      ResponseLocalKeyNamespace localKeys) {
    if (reference == null || reference.isBlank()) {
      return false;
    }
    String candidateCategory = candidateCategories.get(reference);
    if (candidateCategory != null) {
      return allowedCategories.contains(candidateCategory);
    }
    String generatedCategory = localKeys.category(reference);
    return generatedCategory != null
        && allowedCategories.contains(generatedCategory)
        && hasKey(array(catalog, generatedCategory), reference);
  }

  private static void retainExplicitDecisions(ObjectNode catalog, ResponseContext context) {
    JsonNode values = context.response().get("explicitDecisions");
    if (!(values instanceof ArrayNode decisions)) {
      appendIssue(
          catalog,
          context.index(),
          "explicitDecisions",
          context.taskKey(),
          "RESPONSE_COLLECTION_REQUIRED");
      return;
    }
    JsonNode item = context.schema().path("properties").path("explicitDecisions").path("items");
    Schema decisionSchema =
        SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12).getSchema(item);
    Set<String> candidates = candidateKeys(context.input());
    for (JsonNode candidate : decisions) {
      if (!(candidate instanceof ObjectNode decision)
          || !decisionSchema.validate(candidate).isEmpty()
          || !candidates.contains(text(decision, "leftKey"))
          || !candidates.contains(text(decision, "rightKey"))) {
        isolate(
            catalog, context, "explicitDecisions", candidate, "EXPLICIT_DECISION_TARGET_INVALID");
        continue;
      }
      ObjectNode retained = decision.deepCopy();
      retained.put("candidateState", "CANDIDATE");
      retained.put("adoptionState", "NOT_ADOPTED");
      retained.put("formalState", "NOT_FORMALLY_ADMITTED");
      array(catalog, "modelDecisions").add(retained);
    }
  }

  private static void retainPatchProposal(ObjectNode catalog, ResponseContext context) {
    ObjectNode response = Objects.requireNonNull(context.response(), "patch response");
    if (!"ontology-refinement-response-v1".equals(text(response, "schemaVersion"))
        || !context.taskKey().equals(text(response, "taskKey"))) {
      appendIssue(
          catalog, context.index(), "PATCH", context.taskKey(), "RESPONSE_ROOT_IDENTITY_MISMATCH");
      return;
    }
    ObjectNode patchInput = objectValue(context.input().get("patch"), "PATCH_INPUT_REQUIRED");
    String targetKey = text(patchInput, "targetKey");
    if (!candidateKeys(context.input()).contains(targetKey)
        || !matchesValueSchema(
            context.schema().path("properties").path("patch"),
            objectValue(response.get("patch"), "PATCH_RESPONSE_REQUIRED"))) {
      isolate(catalog, context, "PATCH", response.get("patch"), "PATCH_TARGET_OR_SHAPE_INVALID");
      return;
    }
    ObjectNode proposal = JSON.objectNode();
    proposal.put("kind", "PATCH");
    proposal.set("target", patchInput.deepCopy());
    proposal.set("patch", response.get("patch").deepCopy());
    proposal.put("candidateState", "CANDIDATE");
    proposal.put("adoptionState", "NOT_ADOPTED");
    proposal.put("formalState", "NOT_FORMALLY_ADMITTED");
    array(catalog, "modelDecisions").add(proposal);
  }

  private static SourceReview reviewSourceEvidence(ObjectNode record, ResponseContext context) {
    List<ObjectNode> support = new ArrayList<>();
    collectSupport(record, support);
    if (support.isEmpty()) {
      return new SourceReview(false, JSON.arrayNode(), List.of("SOURCE_EVIDENCE_MISSING"));
    }
    if (context.sourceMap() == null) {
      return new SourceReview(
          false, JSON.arrayNode(), List.of("SOURCE_EVIDENCE_SOURCE_MAP_UNAVAILABLE"));
    }
    if ("ontology-refinement-response-v3".equals(text(context.response(), "schemaVersion")))
      return reviewBuildSourceUnits(support, context);
    Map<String, SourceBinding> bindings = sourceBindings(context.input());
    ArrayNode receipts = JSON.arrayNode();
    List<String> diagnostics = new ArrayList<>();
    for (ObjectNode item : support) {
      String sourceKey = text(item, "sourceKey");
      String quote = text(item, "quote");
      SourceBinding binding = bindings.get(sourceKey);
      if (binding == null || quote == null || quote.isBlank()) {
        diagnostics.add("SOURCE_EVIDENCE_UNSUPPORTED");
        continue;
      }
      List<ObjectNode> locations;
      try {
        String hint = binding.sourceRef() + "#" + binding.blockRef();
        locations =
            "ontology-refinement-response-v2".equals(text(context.response(), "schemaVersion"))
                ? OntologyRefinementMaterial.locateQuoteV2(context.sourceMap(), quote, hint)
                : OntologyRefinementMaterial.locateQuote(context.sourceMap(), quote, hint);
      } catch (RuntimeException invalid) {
        diagnostics.add("SOURCE_EVIDENCE_LOCATION_INVALID");
        continue;
      }
      if (locations.size() != 1) {
        diagnostics.add("SOURCE_EVIDENCE_QUOTE_UNRESOLVED");
        continue;
      }
      String expectedRegistration = binding.sourceRef() + "#" + binding.blockRef();
      if (!registeredHint(locations.get(0), expectedRegistration)) {
        diagnostics.add("SOURCE_EVIDENCE_REGISTERED_BLOCK_MISMATCH");
        continue;
      }
      ObjectNode receipt = receipts.addObject();
      receipt.put("sourceKey", sourceKey);
      receipt.put("quote", quote);
      receipt.set("location", locations.get(0).deepCopy());
    }
    return new SourceReview(
        diagnostics.isEmpty() && receipts.size() == support.size(),
        receipts,
        List.copyOf(diagnostics));
  }

  private static SourceReview reviewBuildSourceUnits(
      List<ObjectNode> support, ResponseContext context) {
    ArrayNode receipts = JSON.arrayNode();
    List<String> diagnostics = new ArrayList<>();
    ObjectNode actual = JSON.objectNode();
    actual.set("bodyStore", context.input().path("sourceBodies").deepCopy());
    ArrayNode units = actual.putArray("sourceUnits");
    for (JsonNode value : context.input().path("sourceUses")) {
      if (!(value instanceof ObjectNode use))
        return new SourceReview(false, receipts, List.of("SOURCE_EVIDENCE_LOCATION_INVALID"));
      ObjectNode unit = units.addObject();
      unit.set("unitRef", use.path("sourceRef").deepCopy());
      for (String field : List.of("role", "useRefs", "selectionRefs"))
        unit.set(field, use.path(field).deepCopy());
      ArrayNode blocks = unit.putArray("blocks");
      for (JsonNode block : use.path("blocks")) {
        ObjectNode entry = blocks.addObject();
        entry.set("blockRef", block.path("blockRef").deepCopy());
        entry.set("bodyRef", block.path("bodyRef").deepCopy());
      }
    }
    JsonNode task = context.sourceMap().get("refinementTask");
    if (!(task instanceof ObjectNode taskWire))
      return new SourceReview(false, receipts, List.of("SOURCE_EVIDENCE_SOURCE_MAP_UNAVAILABLE"));
    for (ObjectNode item : support) {
      String sourceKey = text(item, "sourceKey");
      if (sourceKey == null || item.size() != 1) {
        diagnostics.add("SOURCE_EVIDENCE_UNSUPPORTED");
        continue;
      }
      try {
        ObjectNode location = OntologyRefinementMaterial.resolveIssuedUnit(
            actual, context.sourceMap(), taskWire, sourceKey);
        location.remove("text");
        location.put("schemaVersion", "ontology-source-unit-location-v1");
        receipts.add(location);
      } catch (RuntimeException invalid) {
        diagnostics.add("SOURCE_EVIDENCE_LOCATION_INVALID");
      }
    }
    // Registration locates the supplied material; it is not independent source review.
    return new SourceReview(false, receipts, List.copyOf(diagnostics));
  }

  private static boolean registeredHint(ObjectNode location, String expected) {
    JsonNode hints = location.get("registeredHints");
    if (!(hints instanceof ArrayNode values)) {
      return false;
    }
    for (JsonNode value : values) {
      if (value.isTextual() && expected.equals(value.textValue())) {
        return true;
      }
    }
    return false;
  }

  private static Map<String, SourceBinding> sourceBindings(ObjectNode input) {
    Map<String, SourceBinding> result = new LinkedHashMap<>();
    JsonNode sourceUses = input.get("sourceUses");
    if (!(sourceUses instanceof ArrayNode uses)) {
      return Map.of();
    }
    for (JsonNode value : uses) {
      if (!(value instanceof ObjectNode use)) {
        continue;
      }
      String sourceRef = text(use, "sourceRef");
      if (!(use.get("blocks") instanceof ArrayNode blocks) || sourceRef == null) {
        continue;
      }
      for (JsonNode blockValue : blocks) {
        if (!(blockValue instanceof ObjectNode block)) {
          continue;
        }
        String sourceKey = text(block, "sourceKey");
        String blockRef = text(block, "blockRef");
        if (sourceKey != null && blockRef != null) {
          result.putIfAbsent(sourceKey, new SourceBinding(sourceRef, blockRef));
        }
      }
    }
    return Map.copyOf(result);
  }

  private static void collectSupport(JsonNode value, List<ObjectNode> target) {
    if (value instanceof ObjectNode object) {
      JsonNode support = object.get("support");
      if (support instanceof ArrayNode values) {
        for (JsonNode entry : values) {
          if (entry instanceof ObjectNode item) {
            target.add(item);
          }
        }
      }
      object
          .fields()
          .forEachRemaining(
              entry -> {
                if (!"support".equals(entry.getKey())) {
                  collectSupport(entry.getValue(), target);
                }
              });
    } else if (value instanceof ArrayNode values) {
      values.forEach(entry -> collectSupport(entry, target));
    }
  }

  private static Set<String> candidateKeys(ObjectNode input) {
    Set<String> keys = new LinkedHashSet<>();
    JsonNode candidates = input.get("candidates");
    if (!(candidates instanceof ArrayNode values)) {
      throw new IllegalArgumentException("REQUEST_INPUT_CANDIDATES_INVALID");
    }
    for (JsonNode value : values) {
      if (!(value instanceof ObjectNode candidate) || text(candidate, "key") == null) {
        throw new IllegalArgumentException("REQUEST_INPUT_CANDIDATES_INVALID");
      }
      keys.add(text(candidate, "key"));
    }
    return Set.copyOf(keys);
  }

  private static Map<String, String> candidateCategories(ObjectNode input) {
    Map<String, String> categories = new LinkedHashMap<>();
    JsonNode candidates = input.get("candidates");
    if (!(candidates instanceof ArrayNode values)) {
      throw new IllegalArgumentException("REQUEST_INPUT_CANDIDATES_INVALID");
    }
    for (JsonNode value : values) {
      if (!(value instanceof ObjectNode candidate)) {
        throw new IllegalArgumentException("REQUEST_INPUT_CANDIDATES_INVALID");
      }
      String key = text(candidate, "key");
      String category = text(candidate, "category");
      if (key == null
          || key.isBlank()
          || category == null
          || category.isBlank()
          || categories.putIfAbsent(key, category) != null) {
        throw new IllegalArgumentException("REQUEST_INPUT_CANDIDATES_INVALID");
      }
    }
    return Map.copyOf(categories);
  }

  private static void isolate(
      ObjectNode catalog,
      ResponseContext context,
      String category,
      JsonNode record,
      String reasonCode) {
    ObjectNode retained = JSON.objectNode();
    retained.put("taskKey", context.taskKey());
    retained.put("kind", context.kind());
    retained.put("category", category);
    retained.put("isolationReason", reasonCode);
    if (record != null) {
      retained.set("record", record.deepCopy());
    }
    array(catalog, "isolated").add(retained);
    appendIssue(catalog, context.index(), category, textFrom(record, "key"), reasonCode);
  }

  private static void appendIssue(
      ObjectNode catalog, int index, String category, String targetKey, String reasonCode) {
    ObjectNode issue = array(catalog, "issues").addObject();
    issue.put("key", "refinement-issue:" + index + ":" + array(catalog, "issues").size());
    issue.put("category", category);
    issue.put("assessment", "NEEDS_REVIEW");
    issue.put("reasonCode", reasonCode);
    if (targetKey != null && !targetKey.isBlank()) {
      issue.put("targetKey", targetKey);
    }
  }

  private static boolean hasKey(ArrayNode records, String key) {
    for (JsonNode candidate : records) {
      if (candidate instanceof ObjectNode object && key.equals(text(object, "key"))) {
        return true;
      }
    }
    return false;
  }

  private static ObjectNode objectValue(JsonNode value, String code) {
    if (value instanceof ObjectNode object) {
      return object;
    }
    throw new IllegalArgumentException(code);
  }

  private static String textFrom(JsonNode value, String field) {
    return value instanceof ObjectNode object ? text(object, field) : null;
  }

  private static void copyIfPresent(ObjectNode source, ObjectNode target, String field) {
    JsonNode value = source.get(field);
    if (value != null) {
      target.set(field, value.deepCopy());
    }
  }

  private static String diagnosticCode(RuntimeException failure) {
    String message = failure.getMessage();
    return message == null || message.isBlank() || !message.matches("[A-Z0-9_:-]{3,160}")
        ? "ONTOLOGY_REFINEMENT_RESPONSE_INVALID"
        : message;
  }

  private record ResponseContext(
      int index,
      String taskKey,
      String kind,
      ObjectNode input,
      ObjectNode schema,
      ObjectNode response,
      ObjectNode sourceMap, List<ObjectNode> trace) {}

  private record SourceBinding(String sourceRef, String blockRef) {}

  private record SourceReview(
      boolean sourceReviewed, ArrayNode receipts, List<String> diagnostics) {}

  private record ResponseRecord(String category, ObjectNode record) {}

  private record GeneratedKeyOrigin(String category, String localKey, String address) {}

  private record ResponseLocalKeyNamespace(
      Map<String, String> rejections,
      Map<String, GeneratedKeyOrigin> origins,
      Map<String, String> categories) {
    String rejection(String localKey) {
      return localKey == null ? null : rejections.get(localKey);
    }

    String address(String localKey, Set<String> allowedCategories) {
      GeneratedKeyOrigin origin = localKey == null ? null : origins.get(localKey);
      return origin != null && allowedCategories.contains(origin.category())
          ? origin.address()
          : null;
    }

    String category(String key) {
      return key == null ? null : categories.get(key);
    }

    GeneratedKeyOrigin origin(String category, String localKey) {
      GeneratedKeyOrigin origin = localKey == null ? null : origins.get(localKey);
      return origin != null && category.equals(origin.category()) ? origin : null;
    }

    ObjectNode rewrite(ResponseRecord source) {
      ObjectNode record = source.record().deepCopy();
      String localKey = text(record, "key");
      GeneratedKeyOrigin origin = origin(source.category(), localKey);
      if (origin != null) {
        record.put("key", origin.address());
      }
      rewriteResponseLocalTypedReferences(record, this);
      return record;
    }
  }

  /**
   * Applies finite decisions to a deep copy of {@code baseline}. This package-private wire seam is
   * intentionally independent of the later typed input and publication consumers.
   */
  static ObjectNode applyWire(ObjectNode baseline, ArrayNode decisions) {
    return applyWire(baseline, decisions, false);
  }

  private static ObjectNode applyWire(
      ObjectNode baseline, ArrayNode decisions, boolean reviewedAdoption) {
    if (baseline == null || decisions == null) {
      throw new IllegalArgumentException("baseline and decisions are required");
    }

    Catalog catalog = Catalog.read(baseline);
    ObjectNode result = baseline.deepCopy();
    ArrayNode accepted = array(result, "decisions");
    ArrayNode rejected = array(result, "rejectedDecisions");
    ArrayNode quarantined = array(result, "quarantined");
    array(result, "issues");

    List<Decision> parsed = new ArrayList<>();
    for (int index = 0; index < decisions.size(); index++) {
      JsonNode candidate = decisions.get(index);
      if (!(candidate instanceof ObjectNode object)) {
        reject(rejected, index, candidate, "DECISION_NOT_OBJECT");
        continue;
      }
      try {
        parsed.add(parse(index, object, catalog, reviewedAdoption));
      } catch (Rejection failure) {
        reject(rejected, index, object, failure.reasonCode());
      }
    }

    Set<Integer> conflicts = sameDifferentConflicts(parsed, catalog);
    Map<RecordRef, RecordRef> aliases = mergeSameObjects(result, parsed, conflicts, catalog);
    Set<Integer> acceptedIndexes = new HashSet<>();

    for (Decision decision : parsed) {
      if (decision.kind() == Kind.SAME) {
        if (conflicts.contains(decision.index())) {
          reject(rejected, decision.index(), decision.raw(), "SAME_DIFFERENT_CONFLICT");
        } else {
          acceptedIndexes.add(decision.index());
        }
      } else if (decision.kind() == Kind.DIFFERENT) {
        acceptedIndexes.add(decision.index());
      }
    }

    rewriteRegisteredReferences(result, aliases, catalog);

    for (Decision decision : parsed) {
      if (decision.kind() == Kind.SAME
          || decision.kind() == Kind.DIFFERENT
          || decision.kind() == Kind.ADD_RECORD) {
        continue;
      }
      try {
        switch (decision.kind()) {
          case PATCH_FIELDS -> applyPatch(result, decision, catalog);
          case MOVE_OWNER -> applyOwnerMove(result, decision, catalog);
          case ISOLATE -> applyIsolation(result, decision, aliases, catalog, quarantined);
          default -> throw new IllegalStateException("unreachable decision kind");
        }
        acceptedIndexes.add(decision.index());
      } catch (Rejection failure) {
        reject(rejected, decision.index(), decision.raw(), failure.reasonCode());
      }
    }

    applyAdditions(result, parsed, acceptedIndexes, rejected, reviewedAdoption);

    for (Decision decision : parsed) {
      if (acceptedIndexes.contains(decision.index())) {
        accepted.add(decision.raw().deepCopy());
      }
    }
    updateCounts(result, catalog, accepted, rejected, quarantined);
    return result;
  }

  /**
   * Package-private typed-review bridge. The review consumer verifies package lineage and frozen
   * source receipts before this finite wire kernel is reached; runtime callers never receive the
   * raw wire operation directly.
   */
  static ObjectNode applyReviewedAdoption(ObjectNode baseline, ArrayNode decisions) {
    return applyWire(baseline, decisions, true);
  }

  private static Decision parse(
      int index, ObjectNode value, Catalog catalog, boolean reviewedAdoption) throws Rejection {
    String decisionId = requiredText(value, "decisionId");
    Kind kind = kind(requiredText(value, "kind"));
    String category = requiredText(value, "targetKind");
    String key = requiredText(value, "targetKey");
    RecordRef target = new RecordRef(category, key);
    if (kind == Kind.ADD_RECORD) {
      return addRecordDecision(index, value, decisionId, target, catalog, reviewedAdoption);
    }
    ObjectNode current = catalog.record(target);
    if (current == null) {
      throw rejection("UNKNOWN_TARGET");
    }
    requireBasis(value, catalog);

    if (kind == Kind.SAME || kind == Kind.DIFFERENT) {
      return pairDecision(index, value, decisionId, kind, target, catalog);
    }

    ObjectNode before = object(value, "before");
    if (!current.equals(before)) {
      throw rejection("PREIMAGE_MISMATCH");
    }

    if (kind == Kind.PATCH_FIELDS) {
      ObjectNode after = object(value, "after");
      if (!key.equals(text(after, "key"))) {
        throw rejection("PATCH_IDENTITY_MISMATCH");
      }
      preserveSourceFields(current, after);
      return new Decision(index, value, decisionId, kind, target, before, after, null, null);
    }
    if (kind == Kind.MOVE_OWNER) {
      validateOwnerMove(value, target, catalog);
    } else if (kind == Kind.ISOLATE) {
      requireReasons(value);
    }
    return new Decision(index, value, decisionId, kind, target, before, null, null, null);
  }

  private static Decision addRecordDecision(
      int index,
      ObjectNode value,
      String decisionId,
      RecordRef target,
      Catalog catalog,
      boolean reviewedAdoption)
      throws Rejection {
    if (!STANDARD_CATEGORIES.contains(target.category())) {
      throw rejection("UNSUPPORTED_ADD_CATEGORY");
    }
    if (reviewedAdoption && "links".equals(target.category())) {
      target = new RecordRef("relations", target.key());
    }
    if (catalog.record(target) != null) {
      throw rejection("DUPLICATE_KEY");
    }
    if (!value.has("before") || !value.path("before").isNull()) {
      throw rejection("ADD_REQUIRES_NULL_PREIMAGE");
    }
    requireAdditionBasis(value, catalog);
    ObjectNode after = object(value, "after");
    if (!target.key().equals(text(after, "key"))) {
      throw rejection("ADD_IDENTITY_MISMATCH");
    }
    validateAddedSourceFacets(after, catalog);
    if (reviewedAdoption && !EFFECTIVE_RECORD_ARRAYS.contains(target.category())) {
      throw rejection("UNREPRESENTABLE_EFFECTIVE_CATEGORY");
    }
    return new Decision(index, value, decisionId, Kind.ADD_RECORD, target, null, after, null, null);
  }

  private static Decision pairDecision(
      int index, ObjectNode value, String decisionId, Kind kind, RecordRef target, Catalog catalog)
      throws Rejection {
    if (!"objects".equals(target.category())) {
      throw rejection("PAIR_DECISION_REQUIRES_OBJECTS");
    }
    String leftKey = requiredText(value, "leftKey");
    String rightKey = requiredText(value, "rightKey");
    if (leftKey.equals(rightKey)
        || !target.key().equals(leftKey)
        || catalog.orderOf("objects", leftKey) >= catalog.orderOf("objects", rightKey)) {
      throw rejection("INVALID_DETERMINISTIC_PAIR");
    }
    ObjectNode left = catalog.record(new RecordRef("objects", leftKey));
    ObjectNode right = catalog.record(new RecordRef("objects", rightKey));
    if (left == null || right == null) {
      throw rejection("UNKNOWN_PAIR_TARGET");
    }
    ObjectNode before = object(value, "before");
    if (!(before.get("left") instanceof ObjectNode expectedLeft)
        || !(before.get("right") instanceof ObjectNode expectedRight)
        || !left.equals(expectedLeft)
        || !right.equals(expectedRight)) {
      throw rejection("PREIMAGE_MISMATCH");
    }
    if (kind == Kind.SAME
        && (!(left.get("sourceFacets") instanceof ArrayNode)
            || !(right.get("sourceFacets") instanceof ArrayNode))) {
      throw rejection("SOURCE_FACETS_REQUIRED");
    }
    return new Decision(index, value, decisionId, kind, target, before, null, leftKey, rightKey);
  }

  private static Set<Integer> sameDifferentConflicts(List<Decision> decisions, Catalog catalog) {
    UnionFind proposed = new UnionFind(catalog.keys("objects"));
    for (Decision decision : decisions) {
      if (decision.kind() == Kind.SAME) {
        proposed.union(decision.leftKey(), decision.rightKey());
      }
    }
    Set<String> blockedComponents = new HashSet<>();
    for (Decision decision : decisions) {
      if (decision.kind() == Kind.DIFFERENT
          && proposed.find(decision.leftKey()).equals(proposed.find(decision.rightKey()))) {
        blockedComponents.add(proposed.find(decision.leftKey()));
      }
    }
    Set<Integer> rejected = new HashSet<>();
    for (Decision decision : decisions) {
      if (decision.kind() == Kind.SAME
          && blockedComponents.contains(proposed.find(decision.leftKey()))) {
        rejected.add(decision.index());
      }
    }
    return rejected;
  }

  private static Map<RecordRef, RecordRef> mergeSameObjects(
      ObjectNode result, List<Decision> decisions, Set<Integer> conflicts, Catalog catalog) {
    UnionFind merged = new UnionFind(catalog.keys("objects"));
    Map<String, List<String>> decisionIdsByMember = new HashMap<>();
    for (Decision decision : decisions) {
      if (decision.kind() == Kind.SAME && !conflicts.contains(decision.index())) {
        merged.union(decision.leftKey(), decision.rightKey());
        decisionIdsByMember
            .computeIfAbsent(decision.leftKey(), ignored -> new ArrayList<>())
            .add(decision.decisionId());
        decisionIdsByMember
            .computeIfAbsent(decision.rightKey(), ignored -> new ArrayList<>())
            .add(decision.decisionId());
      }
    }

    Map<String, List<String>> components = new LinkedHashMap<>();
    for (String key : catalog.keys("objects")) {
      components.computeIfAbsent(merged.find(key), ignored -> new ArrayList<>()).add(key);
    }

    Map<RecordRef, RecordRef> aliases = new LinkedHashMap<>();
    ArrayNode active = JSON.arrayNode();
    for (List<String> members : components.values()) {
      String representativeKey = members.get(0);
      ObjectNode representative =
          catalog.record(new RecordRef("objects", representativeKey)).deepCopy();
      if (members.size() > 1) {
        ArrayNode facets = JSON.arrayNode();
        for (String member : members) {
          ArrayNode memberFacets =
              (ArrayNode) catalog.record(new RecordRef("objects", member)).get("sourceFacets");
          for (JsonNode facet : memberFacets) {
            facets.add(facet.deepCopy());
          }
          aliases.put(
              new RecordRef("objects", member), new RecordRef("objects", representativeKey));
        }
        representative.set("sourceFacets", facets);
        mergeInheritedProperties(result, representative, representativeKey, members, catalog);
        appendMappings(result, members, representativeKey, decisionIdsByMember);
      }
      active.add(representative);
    }
    result.set("objects", active);
    return aliases;
  }

  private static void appendMappings(
      ObjectNode result,
      List<String> members,
      String representativeKey,
      Map<String, List<String>> decisionIdsByMember) {
    ArrayNode mappings = array(result, "refinementMappings");
    LinkedHashSet<String> decisionIds = new LinkedHashSet<>();
    for (String member : members) {
      decisionIds.addAll(decisionIdsByMember.getOrDefault(member, List.of()));
    }
    for (String member : members) {
      if (member.equals(representativeKey)) {
        continue;
      }
      ObjectNode mapping = mappings.addObject();
      mapping.put("targetKind", "objects");
      mapping.put("aliasKey", member);
      mapping.put("representativeKey", representativeKey);
      ArrayNode origins = mapping.putArray("decisionIds");
      for (String decisionId : decisionIds) {
        origins.add(decisionId);
      }
    }
  }

  /**
   * Carries the exact nested object-property schema from every merged source object. A duplicate
   * nested property key is not a license to choose one definition: both ordered source variants
   * remain in {@code properties}, with a deterministic issue preserving the conflict context.
   */
  private static void mergeInheritedProperties(
      ObjectNode result,
      ObjectNode representative,
      String representativeKey,
      List<String> members,
      Catalog catalog) {
    ArrayNode mergedProperties = JSON.arrayNode();
    Map<String, List<InheritedProperty>> byKey = new LinkedHashMap<>();
    for (String member : members) {
      JsonNode value = catalog.record(new RecordRef("objects", member)).get("properties");
      if (!(value instanceof ArrayNode properties)) {
        continue;
      }
      for (JsonNode property : properties) {
        JsonNode copied = property.deepCopy();
        mergedProperties.add(copied);
        if (property instanceof ObjectNode object) {
          String key = text(object, "key");
          if (key != null && !key.isBlank()) {
            byKey
                .computeIfAbsent(key, ignored -> new ArrayList<>())
                .add(new InheritedProperty(member, copied));
          }
        }
      }
    }
    if (!mergedProperties.isEmpty()) {
      representative.set("properties", mergedProperties);
    }
    for (Map.Entry<String, List<InheritedProperty>> entry : byKey.entrySet()) {
      if (conflictingVariants(entry.getValue())) {
        appendInheritedPropertyConflict(
            result, representativeKey, entry.getKey(), entry.getValue());
      }
    }
  }

  private static boolean conflictingVariants(List<InheritedProperty> variants) {
    if (variants.size() < 2) {
      return false;
    }
    JsonNode first = variants.get(0).property();
    for (int index = 1; index < variants.size(); index++) {
      if (!first.equals(variants.get(index).property())) {
        return true;
      }
    }
    return false;
  }

  private static void appendInheritedPropertyConflict(
      ObjectNode result,
      String representativeKey,
      String propertyKey,
      List<InheritedProperty> variants) {
    ObjectNode issue = array(result, "issues").addObject();
    issue.put("kind", "INHERITED_PROPERTY_KEY_CONFLICT");
    issue.put("objectKey", representativeKey);
    issue.put("propertyKey", propertyKey);
    ArrayNode preservedVariants = issue.putArray("variants");
    for (InheritedProperty variant : variants) {
      ObjectNode preserved = preservedVariants.addObject();
      preserved.put("sourceObjectKey", variant.sourceObjectKey());
      preserved.set("property", variant.property().deepCopy());
    }
  }

  private static void rewriteRegisteredReferences(
      ObjectNode result, Map<RecordRef, RecordRef> aliases, Catalog catalog) {
    if (aliases.isEmpty()) {
      return;
    }
    for (String category : catalog.categories()) {
      JsonNode values = result.get(category);
      if (!(values instanceof ArrayNode records)) {
        continue;
      }
      for (JsonNode value : records) {
        if (!(value instanceof ObjectNode record)) {
          continue;
        }
        rewriteScalar(record, "ownerRef", "objects", aliases);
        rewritePluralOwnerReferences(record, category, aliases);
        if ("links".equals(category)) {
          rewriteScalar(record, "from", "objects", aliases);
          rewriteScalar(record, "to", "objects", aliases);
          rewriteArray(record, "propertyRefs", "properties", aliases);
        }
        if ("metrics".equals(category)) {
          rewriteMetricOperands(record, aliases);
        }
      }
    }
  }

  private static void rewritePluralOwnerReferences(
      ObjectNode record, String category, Map<RecordRef, RecordRef> aliases) {
    String field = pluralOwnerField(category);
    if (field != null) {
      rewriteArray(record, field, "objects", aliases);
    }
  }

  private static void rewriteScalar(
      ObjectNode record, String field, String targetCategory, Map<RecordRef, RecordRef> aliases) {
    JsonNode value = record.get(field);
    if (value == null || !value.isTextual()) {
      return;
    }
    RecordRef replacement = aliases.get(new RecordRef(targetCategory, value.textValue()));
    if (replacement != null) {
      record.put(field, replacement.key());
    }
  }

  private static void rewriteArray(
      ObjectNode record, String field, String targetCategory, Map<RecordRef, RecordRef> aliases) {
    JsonNode value = record.get(field);
    if (!(value instanceof ArrayNode references)) {
      return;
    }
    for (int index = 0; index < references.size(); index++) {
      JsonNode reference = references.get(index);
      if (reference.isTextual()) {
        RecordRef replacement = aliases.get(new RecordRef(targetCategory, reference.textValue()));
        if (replacement != null) {
          references.set(index, JSON.textNode(replacement.key()));
        }
      }
    }
  }

  private static void rewriteMetricOperands(ObjectNode record, Map<RecordRef, RecordRef> aliases) {
    if (!(record.get("operands") instanceof ArrayNode operands)
        || !(record.get("operandKinds") instanceof ArrayNode kinds)
        || operands.size() != kinds.size()) {
      return;
    }
    for (int index = 0; index < operands.size(); index++) {
      JsonNode operand = operands.get(index);
      JsonNode kind = kinds.get(index);
      if (!operand.isTextual() || !kind.isTextual()) {
        continue;
      }
      RecordRef replacement = aliases.get(new RecordRef(kind.textValue(), operand.textValue()));
      if (replacement != null) {
        operands.set(index, JSON.textNode(replacement.key()));
      }
    }
  }

  private static void applyPatch(ObjectNode result, Decision decision, Catalog catalog)
      throws Rejection {
    ObjectNode current = currentRecord(result, decision.target());
    if (current == null || !current.equals(decision.before())) {
      throw rejection("PREIMAGE_MISMATCH");
    }
    ObjectNode after = decision.after().deepCopy();
    preserveSourceFields(current, after);
    String referenceFailure = referenceFailure(after, decision.target().category(), result);
    if (referenceFailure != null) {
      throw rejection(referenceFailure);
    }
    replaceCurrentRecord(result, decision.target(), after);
  }

  private static void applyAdditions(
      ObjectNode result,
      List<Decision> decisions,
      Set<Integer> acceptedIndexes,
      ArrayNode rejected,
      boolean reviewedAdoption) {
    List<Decision> pending = new ArrayList<>();
    for (Decision decision : decisions) {
      if (decision.kind() == Kind.ADD_RECORD) {
        pending.add(decision);
      }
    }
    Set<RecordRef> referenceView = new HashSet<>();
    Map<RecordRef, Integer> additionCounts = new HashMap<>();
    if (reviewedAdoption) {
      for (String category : EFFECTIVE_RECORD_ARRAYS) {
        JsonNode records = result.get(category);
        if (records instanceof ArrayNode array) {
          for (JsonNode value : array) {
            if (value instanceof ObjectNode record && hasNonblankText(record, "key")) {
              referenceView.add(new RecordRef(category, text(record, "key")));
            }
          }
        }
      }
      for (Decision decision : pending) {
        referenceView.add(decision.target());
        additionCounts.merge(decision.target(), 1, Integer::sum);
      }
    }
    boolean accepted;
    do {
      accepted = false;
      Iterator<Decision> iterator = pending.iterator();
      while (iterator.hasNext()) {
        Decision decision = iterator.next();
        try {
          applyAdd(result, decision, reviewedAdoption, referenceView, additionCounts);
          acceptedIndexes.add(decision.index());
          iterator.remove();
          accepted = true;
        } catch (Rejection failure) {
          if (!unavailableAdditionDependency(failure.reasonCode())) {
            reject(rejected, decision.index(), decision.raw(), failure.reasonCode());
            iterator.remove();
          }
        }
      }
    } while (accepted);

    for (Decision decision : pending) {
      try {
        applyAdd(result, decision, reviewedAdoption, referenceView, additionCounts);
        acceptedIndexes.add(decision.index());
      } catch (Rejection failure) {
        reject(rejected, decision.index(), decision.raw(), failure.reasonCode());
      }
    }
  }

  private static void applyAdd(
      ObjectNode result,
      Decision decision,
      boolean reviewedAdoption,
      Set<RecordRef> referenceView,
      Map<RecordRef, Integer> additionCounts)
      throws Rejection {
    if (currentRecord(result, decision.target()) != null
        || (reviewedAdoption && additionCounts.getOrDefault(decision.target(), 0) > 1)) {
      throw rejection("DUPLICATE_KEY");
    }
    boolean reviewedLink = reviewedAdoption && "links".equals(text(decision.raw(), "targetKind"));
    if (reviewedLink
        && (!hasNonblankText(decision.after(), "from")
            || !hasNonblankText(decision.after(), "to"))) {
      throw rejection("INVALID_TYPED_EDGE_REFERENCE");
    }
    String referenceCategory = reviewedLink ? "links" : decision.target().category();
    String referenceFailure = referenceFailure(decision.after(), referenceCategory, result);
    if (referenceFailure == null && reviewedAdoption) {
      referenceFailure =
          reviewedAdditionReferenceFailure(
              decision.after(), referenceCategory, result, referenceView);
    }
    if (referenceFailure != null) {
      throw rejection(referenceFailure);
    }
    JsonNode records = result.get(decision.target().category());
    if (records == null) {
      records = JSON.arrayNode();
      result.set(decision.target().category(), records);
    }
    if (!(records instanceof ArrayNode array)) {
      throw rejection("ADD_CATEGORY_NOT_RECORD_ARRAY");
    }
    array.add(decision.after().deepCopy());
  }

  private static String reviewedAdditionReferenceFailure(
      ObjectNode record, String category, ObjectNode result, Set<RecordRef> referenceView) {
    boolean currentOwnerShape =
        record.has("owners")
            && Set.of("objects", "rules", "dimensions", "effects", "processes").contains(category);
    boolean currentFormulaShape = record.has("formula");
    if ((record.has("owners") && (record.has("ownerRef") || record.has("appliesTo")))
        || (currentFormulaShape && record.has("appliesTo"))) {
      return "INVALID_REFERENCE_SHAPE";
    }
    if (currentFormulaShape && !record.has("owners")) {
      return "INVALID_OWNER_REFERENCE";
    }
    if (currentFormulaShape
        && (!"metrics".equals(category)
            || record.has("ownerRef")
            || record.has("operands")
            || record.has("operandKinds"))) {
      return "INVALID_REFERENCE_SHAPE";
    }
    if (currentOwnerShape && "effects".equals(category) && record.has("targets")) {
      return "INVALID_REFERENCE_SHAPE";
    }
    String failure =
        reviewedReferenceArrayFailure(
            record.get("owners"),
            OBJECT_REFERENCE_CATEGORIES,
            result,
            referenceView,
            "INVALID_OWNER_REFERENCE",
            "AMBIGUOUS_OWNER_REFERENCE");
    if (failure != null) {
      return failure;
    }
    if ("actions".equals(category)) {
      failure = reviewedTargetsFailure(record.get("targets"), result, referenceView);
      if (failure != null) {
        return failure;
      }
    } else if (record.has("targets") && !"effects".equals(category)) {
      return "INVALID_REFERENCE_SHAPE";
    }
    if (currentOwnerShape && Set.of("objects", "processes").contains(category)) {
      failure = reviewedNestedReferenceFailure(record, category, result, referenceView);
      if (failure != null) {
        return failure;
      }
    }
    if (currentFormulaShape) {
      if (!(record.get("formula") instanceof ObjectNode formula)
          || !hasOnlyFields(formula, Set.of("expression", "operands", "support"))
          || !formula.path("expression").isTextual()
          || !(formula.get("support") instanceof ArrayNode)
          || !(formula.get("operands") instanceof ArrayNode operands)) {
        return "INVALID_OPERAND_SHAPE";
      }
      for (JsonNode value : operands) {
        if (!(value instanceof ObjectNode operand)
            || !hasOnlyFields(operand, Set.of("key", "role", "support"))
            || !hasNonblankText(operand, "key")
            || !operand.path("role").isTextual()
            || !(operand.get("support") instanceof ArrayNode)) {
          return "INVALID_OPERAND_REFERENCE";
        }
        failure =
            reviewedReferenceFailure(
                text(operand, "key"),
                OPERAND_REFERENCE_CATEGORIES,
                result,
                referenceView,
                "INVALID_OPERAND_REFERENCE",
                "AMBIGUOUS_OPERAND_REFERENCE");
        if (failure != null) {
          return failure;
        }
      }
    }
    return null;
  }

  private static String reviewedNestedReferenceFailure(
      ObjectNode record, String category, ObjectNode result, Set<RecordRef> referenceView) {
    JsonNode relationships = record.get("relationships");
    if (relationships != null) {
      if (!(relationships instanceof ArrayNode values)) {
        return "INVALID_TYPED_EDGE_REFERENCE";
      }
      for (JsonNode value : values) {
        if (!(value instanceof ObjectNode relationship)) {
          return "INVALID_TYPED_EDGE_REFERENCE";
        }
        for (String field : List.of("from", "to")) {
          if (!hasNonblankText(relationship, field)) {
            return "INVALID_TYPED_EDGE_REFERENCE";
          }
          String failure =
              reviewedReferenceFailure(
                  text(relationship, field),
                  OBJECT_REFERENCE_CATEGORIES,
                  result,
                  referenceView,
                  "INVALID_TYPED_EDGE_REFERENCE",
                  "INVALID_TYPED_EDGE_REFERENCE");
          if (failure != null) {
            return failure;
          }
        }
        String failure =
            reviewedReferenceArrayFailure(
                relationship.get("owners"),
                OBJECT_REFERENCE_CATEGORIES,
                result,
                referenceView,
                "INVALID_OWNER_REFERENCE",
                "AMBIGUOUS_OWNER_REFERENCE");
        if (failure != null) {
          return failure;
        }
      }
    }
    if ("objects".equals(category) && record.has("actions")) {
      if (!(record.get("actions") instanceof ArrayNode actions)) {
        return "INVALID_REFERENCE_SHAPE";
      }
      for (JsonNode value : actions) {
        if (!(value instanceof ObjectNode action)) {
          return "INVALID_REFERENCE_SHAPE";
        }
        String failure =
            reviewedReferenceArrayFailure(
                action.get("owners"),
                OBJECT_REFERENCE_CATEGORIES,
                result,
                referenceView,
                "INVALID_OWNER_REFERENCE",
                "AMBIGUOUS_OWNER_REFERENCE");
        if (failure == null) {
          failure = reviewedTargetsFailure(action.get("targets"), result, referenceView);
        }
        if (failure != null) {
          return failure;
        }
      }
    }
    return null;
  }

  private static String reviewedTargetsFailure(
      JsonNode targets, ObjectNode result, Set<RecordRef> referenceView) {
    return reviewedReferenceArrayFailure(
        targets,
        TARGET_REFERENCE_CATEGORIES,
        result,
        referenceView,
        "INVALID_OWNER_REFERENCE",
        "AMBIGUOUS_TARGET_REFERENCE");
  }

  private static String reviewedReferenceArrayFailure(
      JsonNode values,
      Set<String> categories,
      ObjectNode result,
      Set<RecordRef> referenceView,
      String invalid,
      String ambiguous) {
    if (values == null) {
      return null;
    }
    if (!(values instanceof ArrayNode references)) {
      return invalid;
    }
    for (JsonNode value : references) {
      if (!value.isTextual() || value.textValue().isBlank()) {
        return invalid;
      }
      String failure =
          reviewedReferenceFailure(
              value.textValue(), categories, result, referenceView, invalid, ambiguous);
      if (failure != null) {
        return failure;
      }
    }
    return null;
  }

  private static String reviewedReferenceFailure(
      String key,
      Set<String> categories,
      ObjectNode result,
      Set<RecordRef> referenceView,
      String invalid,
      String ambiguous) {
    RecordRef match = null;
    for (String category : categories) {
      RecordRef candidate = new RecordRef(category, key);
      if (referenceView.contains(candidate)) {
        if (match != null) {
          return ambiguous;
        }
        match = candidate;
      }
    }
    return match != null && currentRecord(result, match) != null ? null : invalid;
  }

  private static boolean hasOnlyFields(ObjectNode record, Set<String> allowed) {
    Iterator<String> fields = record.fieldNames();
    while (fields.hasNext()) {
      if (!allowed.contains(fields.next())) {
        return false;
      }
    }
    return true;
  }

  private static boolean hasNonblankText(ObjectNode record, String field) {
    String value = text(record, field);
    return value != null && !value.isBlank();
  }

  private static boolean unavailableAdditionDependency(String reasonCode) {
    return Set.of(
            "INVALID_OWNER_REFERENCE",
            "INVALID_TYPED_EDGE_REFERENCE",
            "INVALID_PROPERTY_REFERENCE",
            "INVALID_OPERAND_REFERENCE")
        .contains(reasonCode);
  }

  private static void applyOwnerMove(ObjectNode result, Decision decision, Catalog catalog)
      throws Rejection {
    ObjectNode current = currentRecord(result, decision.target());
    if (current == null || !current.equals(decision.before())) {
      throw rejection("PREIMAGE_MISMATCH");
    }
    ObjectNode proposed = current.deepCopy();
    String ownerField = text(decision.raw(), "ownerField");
    if (ownerField == null) {
      String ownerBefore = requiredText(decision.raw(), "ownerBefore");
      String ownerAfter = requiredText(decision.raw(), "ownerAfter");
      if (!ownerBefore.equals(text(current, "ownerRef"))) {
        throw rejection("OWNER_BEFORE_MISMATCH");
      }
      if (currentRecord(result, new RecordRef("objects", ownerAfter)) == null) {
        throw rejection("OWNER_AFTER_NOT_OBJECT");
      }
      proposed.put("ownerRef", ownerAfter);
    } else {
      ArrayNode ownerBefore = textArray(decision.raw(), "ownerBefore");
      ArrayNode ownerAfter = textArray(decision.raw(), "ownerAfter");
      if (!ownerBefore.equals(current.get(ownerField))) {
        throw rejection("OWNER_BEFORE_MISMATCH");
      }
      for (JsonNode endpoint : ownerAfter) {
        if (currentRecord(result, new RecordRef("objects", endpoint.textValue())) == null) {
          throw rejection("OWNER_AFTER_NOT_OBJECT");
        }
      }
      proposed.set(ownerField, ownerAfter.deepCopy());
    }
    String referenceFailure = referenceFailure(proposed, decision.target().category(), result);
    if (referenceFailure != null) {
      throw rejection(referenceFailure);
    }
    if (ownerField == null) {
      current.put("ownerRef", text(decision.raw(), "ownerAfter"));
    } else {
      current.set(ownerField, decision.raw().get("ownerAfter").deepCopy());
    }
  }

  private static void applyIsolation(
      ObjectNode result,
      Decision decision,
      Map<RecordRef, RecordRef> aliases,
      Catalog catalog,
      ArrayNode quarantined)
      throws Rejection {
    ObjectNode current = currentRecord(result, resolveAlias(decision.target(), aliases));
    if (current == null || !current.equals(decision.before())) {
      throw rejection("PREIMAGE_MISMATCH");
    }

    Set<RecordRef> sourceClosure = typedDependentClosure(decision.target(), catalog);
    Set<RecordRef> removed = new HashSet<>();
    for (RecordRef source : sourceClosure) {
      RecordRef active = resolveAlias(source, aliases);
      if (!removed.add(active)) {
        continue;
      }
      ObjectNode record = currentRecord(result, active);
      if (record == null) {
        continue;
      }
      ObjectNode quarantinedRecord = record.deepCopy();
      quarantinedRecord.set("isolationReasons", decision.raw().get("reasons").deepCopy());
      ObjectNode provenance = quarantinedRecord.putObject("quarantineProvenance");
      provenance.put("decisionId", decision.decisionId());
      provenance.put(
          "origin", source.equals(decision.target()) ? "EXPLICIT_ISOLATE" : "TYPED_DEPENDENCY");
      provenance.put("targetKind", decision.target().category());
      provenance.put("targetKey", decision.target().key());
      provenance.set("basisRefs", decision.raw().get("basisRefs").deepCopy());
      quarantined.add(quarantinedRecord);
      removeCurrentRecord(result, active);
    }
  }

  private static Set<RecordRef> typedDependentClosure(RecordRef target, Catalog catalog) {
    LinkedHashSet<RecordRef> closure = new LinkedHashSet<>();
    closure.add(target);
    boolean changed;
    do {
      changed = false;
      for (RecordRef candidate : catalog.recordsInOrder()) {
        if (closure.contains(candidate)) {
          continue;
        }
        for (RecordRef reference : referencesFrom(candidate, catalog)) {
          if (closure.contains(reference)) {
            closure.add(candidate);
            changed = true;
            break;
          }
        }
      }
    } while (changed);
    return closure;
  }

  private static List<RecordRef> referencesFrom(RecordRef source, Catalog catalog) {
    ObjectNode record = catalog.record(source);
    List<RecordRef> result = new ArrayList<>();
    addReference(result, record.get("ownerRef"), "objects", catalog);
    String ownerArrayField = pluralOwnerField(source.category());
    if (ownerArrayField != null) {
      addReferences(result, record.get(ownerArrayField), "objects", catalog);
    }
    if ("links".equals(source.category())) {
      addReference(result, record.get("from"), "objects", catalog);
      addReference(result, record.get("to"), "objects", catalog);
      addReferences(result, record.get("propertyRefs"), "properties", catalog);
    }
    if ("metrics".equals(source.category())) {
      JsonNode operands = record.get("operands");
      JsonNode operandKinds = record.get("operandKinds");
      if (operands instanceof ArrayNode values
          && operandKinds instanceof ArrayNode kinds
          && values.size() == kinds.size()) {
        for (int index = 0; index < values.size(); index++) {
          if (kinds.get(index).isTextual()) {
            addReference(result, values.get(index), kinds.get(index).textValue(), catalog);
          }
        }
      }
    }
    return result;
  }

  private static void addReference(
      List<RecordRef> target, JsonNode value, String category, Catalog catalog) {
    if (value != null && value.isTextual()) {
      RecordRef reference = new RecordRef(category, value.textValue());
      if (catalog.record(reference) != null) {
        target.add(reference);
      }
    }
  }

  private static void addReferences(
      List<RecordRef> target, JsonNode values, String category, Catalog catalog) {
    if (values instanceof ArrayNode array) {
      for (JsonNode value : array) {
        addReference(target, value, category, catalog);
      }
    }
  }

  private static String referenceFailure(ObjectNode record, String category, ObjectNode result) {
    if (!registeredScalar(record, "ownerRef", "objects", result)) {
      return "INVALID_OWNER_REFERENCE";
    }
    String ownerArrayField = pluralOwnerField(category);
    if (ownerArrayField != null && !registeredArray(record, ownerArrayField, "objects", result)) {
      return "INVALID_OWNER_REFERENCE";
    }
    if ("links".equals(category)) {
      if (!registeredScalar(record, "from", "objects", result)
          || !registeredScalar(record, "to", "objects", result)) {
        return "INVALID_TYPED_EDGE_REFERENCE";
      }
      if (!registeredArray(record, "propertyRefs", "properties", result)) {
        return "INVALID_PROPERTY_REFERENCE";
      }
    }
    JsonNode operands = record.get("operands");
    JsonNode kinds = record.get("operandKinds");
    if ("metrics".equals(category) && (operands != null || kinds != null)) {
      if (!(operands instanceof ArrayNode operandValues)
          || !(kinds instanceof ArrayNode operandKinds)
          || operandValues.size() != operandKinds.size()) {
        return "INVALID_OPERAND_SHAPE";
      }
      for (int index = 0; index < operandValues.size(); index++) {
        JsonNode operand = operandValues.get(index);
        JsonNode kind = operandKinds.get(index);
        if (!operand.isTextual()
            || !kind.isTextual()
            || !("measures".equals(kind.textValue()) || "metrics".equals(kind.textValue()))
            || currentRecord(result, new RecordRef(kind.textValue(), operand.textValue()))
                == null) {
          return "INVALID_OPERAND_REFERENCE";
        }
      }
    }
    return null;
  }

  private static boolean registeredScalar(
      ObjectNode record, String field, String category, ObjectNode result) {
    JsonNode value = record.get(field);
    return value == null
        || (value.isTextual()
            && currentRecord(result, new RecordRef(category, value.textValue())) != null);
  }

  private static boolean registeredArray(
      ObjectNode record, String field, String category, ObjectNode result) {
    JsonNode values = record.get(field);
    if (values == null) {
      return true;
    }
    if (!(values instanceof ArrayNode array)) {
      return false;
    }
    for (JsonNode value : array) {
      if (!value.isTextual()
          || currentRecord(result, new RecordRef(category, value.textValue())) == null) {
        return false;
      }
    }
    return true;
  }

  private static RecordRef resolveAlias(RecordRef source, Map<RecordRef, RecordRef> aliases) {
    RecordRef resolved = aliases.get(source);
    return resolved == null ? source : resolved;
  }

  private static ObjectNode currentRecord(ObjectNode catalog, RecordRef reference) {
    JsonNode values = catalog.get(reference.category());
    if (!(values instanceof ArrayNode array)) {
      return null;
    }
    for (JsonNode value : array) {
      if (value instanceof ObjectNode object && reference.key().equals(text(object, "key"))) {
        return object;
      }
    }
    return null;
  }

  private static void replaceCurrentRecord(
      ObjectNode catalog, RecordRef reference, ObjectNode replacement) {
    ArrayNode values = (ArrayNode) catalog.get(reference.category());
    for (int index = 0; index < values.size(); index++) {
      JsonNode value = values.get(index);
      if (value instanceof ObjectNode object && reference.key().equals(text(object, "key"))) {
        values.set(index, replacement);
        return;
      }
    }
    throw new IllegalStateException("record disappeared before replacement");
  }

  private static void removeCurrentRecord(ObjectNode catalog, RecordRef reference) {
    ArrayNode values = (ArrayNode) catalog.get(reference.category());
    ArrayNode retained = JSON.arrayNode();
    for (JsonNode value : values) {
      if (!(value instanceof ObjectNode object) || !reference.key().equals(text(object, "key"))) {
        retained.add(value);
      }
    }
    catalog.set(reference.category(), retained);
  }

  private static void preserveSourceFields(ObjectNode before, ObjectNode after) throws Rejection {
    for (String field : PRESERVED_SOURCE_FIELDS) {
      JsonNode original = before.get(field);
      if (original != null && !original.equals(after.get(field))) {
        throw rejection("SOURCE_FACET_MUTATION");
      }
    }
  }

  private static void requireBasis(ObjectNode decision, Catalog catalog) throws Rejection {
    requireRegisteredBasisRefs(decision.get("basisRefs"), catalog.basisRefs());
  }

  private static void requireAdditionBasis(ObjectNode decision, Catalog catalog) throws Rejection {
    requireRegisteredBasisRefs(decision.get("basisRefs"), catalog.additionBasisRefs());
  }

  private static void requireRegisteredBasisRefs(JsonNode value, Set<String> registered)
      throws Rejection {
    if (!(value instanceof ArrayNode references) || references.isEmpty()) {
      throw rejection("BASIS_REFS_REQUIRED");
    }
    for (JsonNode reference : references) {
      if (!reference.isTextual() || !registered.contains(reference.textValue())) {
        throw rejection("UNKNOWN_BASIS_REF");
      }
    }
  }

  private static void validateAddedSourceFacets(ObjectNode after, Catalog catalog)
      throws Rejection {
    if (!(after.get("sourceFacets") instanceof ArrayNode facets) || facets.isEmpty()) {
      throw rejection("SOURCE_FACETS_REQUIRED");
    }
    for (JsonNode value : facets) {
      if (!(value instanceof ObjectNode facet)
          || text(facet, "facetId") == null
          || text(facet, "sourceRecordRef") == null
          || !(facet.get("definition") instanceof ObjectNode)
          || !(facet.get("facts") instanceof ArrayNode)
          || !(facet.get("conditions") instanceof ArrayNode)) {
        throw rejection("INVALID_SOURCE_FACET");
      }
      requireRegisteredBasisRefs(facet.get("basisRefs"), catalog.additionBasisRefs());
    }
  }

  private static void requireReasons(ObjectNode decision) throws Rejection {
    JsonNode value = decision.get("reasons");
    if (!(value instanceof ArrayNode reasons) || reasons.isEmpty()) {
      throw rejection("ISOLATION_REASONS_REQUIRED");
    }
    for (JsonNode reason : reasons) {
      if (!reason.isTextual() || reason.textValue().isBlank()) {
        throw rejection("ISOLATION_REASONS_REQUIRED");
      }
    }
  }

  private static Kind kind(String value) throws Rejection {
    try {
      return Kind.valueOf(value);
    } catch (IllegalArgumentException unknown) {
      throw rejection("UNKNOWN_DECISION_KIND");
    }
  }

  private static String requiredText(ObjectNode value, String field) throws Rejection {
    String text = text(value, field);
    if (text == null || text.isBlank()) {
      throw rejection("MISSING_REQUIRED_FIELD");
    }
    return text;
  }

  private static String text(ObjectNode value, String field) {
    JsonNode text = value.get(field);
    return text != null && text.isTextual() ? text.textValue() : null;
  }

  private static ObjectNode object(ObjectNode value, String field) throws Rejection {
    if (value.get(field) instanceof ObjectNode object) {
      return object;
    }
    throw rejection("MISSING_REQUIRED_FIELD");
  }

  private static Rejection rejection(String reasonCode) {
    return new Rejection(reasonCode);
  }

  private static void validateOwnerMove(ObjectNode value, RecordRef target, Catalog catalog)
      throws Rejection {
    String ownerField = text(value, "ownerField");
    if (ownerField == null) {
      requiredText(value, "ownerBefore");
      requiredText(value, "ownerAfter");
      return;
    }
    if (!ownerField.equals(pluralOwnerField(target.category()))) {
      throw rejection("INVALID_OWNER_FIELD");
    }
    textArray(value, "ownerBefore");
    ArrayNode ownerAfter = textArray(value, "ownerAfter");
    for (JsonNode endpoint : ownerAfter) {
      if (catalog.record(new RecordRef("objects", endpoint.textValue())) == null) {
        throw rejection("OWNER_AFTER_NOT_OBJECT");
      }
    }
  }

  private static String pluralOwnerField(String category) {
    if (PLURAL_OWNER_CATEGORIES.contains(category)) {
      return "owners";
    }
    if ("rules".equals(category)) {
      return "appliesTo";
    }
    if ("effects".equals(category)) {
      return "targets";
    }
    return null;
  }

  private static ArrayNode textArray(ObjectNode value, String field) throws Rejection {
    if (!(value.get(field) instanceof ArrayNode array)) {
      throw rejection("INVALID_OWNER_ARRAY");
    }
    for (JsonNode item : array) {
      if (!item.isTextual() || item.textValue().isBlank()) {
        throw rejection("INVALID_OWNER_ARRAY");
      }
    }
    return array;
  }

  private record InheritedProperty(String sourceObjectKey, JsonNode property) {}

  private static void reject(ArrayNode rejected, int index, JsonNode decision, String reasonCode) {
    ObjectNode entry = rejected.addObject();
    entry.put("decisionIndex", index);
    entry.put("reasonCode", reasonCode);
    entry.set("decision", decision.deepCopy());
  }

  private static ArrayNode array(ObjectNode node, String field) {
    JsonNode value = node.get(field);
    if (value == null) {
      ArrayNode created = JSON.arrayNode();
      node.set(field, created);
      return created;
    }
    if (value instanceof ArrayNode array) {
      return array;
    }
    throw new IllegalArgumentException(field + " must be an array");
  }

  private static void updateCounts(
      ObjectNode result,
      Catalog catalog,
      ArrayNode accepted,
      ArrayNode rejected,
      ArrayNode quarantined) {
    JsonNode value = result.get("counts");
    ObjectNode counts;
    if (value == null) {
      counts = JSON.objectNode();
      result.set("counts", counts);
    } else if (value instanceof ObjectNode object) {
      counts = object;
    } else {
      throw new IllegalArgumentException("counts must be an object");
    }
    Iterator<Map.Entry<String, JsonNode>> fields = result.fields();
    while (fields.hasNext()) {
      Map.Entry<String, JsonNode> field = fields.next();
      if (field.getValue() instanceof ArrayNode records
          && !MANAGEMENT_ARRAYS.contains(field.getKey())
          && Catalog.recordArray(field.getKey(), records)) {
        counts.put(field.getKey(), records.size());
      }
    }
    counts.put("appliedDecisions", accepted.size());
    counts.put("rejectedDecisions", rejected.size());
    counts.put("quarantinedRecords", quarantined.size());
  }

  private static final class Catalog {
    private final Map<RecordRef, ObjectNode> records;
    private final Map<String, List<String>> orderedKeys;
    private final List<RecordRef> recordsInOrder;
    private final Set<String> basisRefs;
    private final Set<String> additionBasisRefs;

    private Catalog(
        Map<RecordRef, ObjectNode> records,
        Map<String, List<String>> orderedKeys,
        List<RecordRef> recordsInOrder,
        Set<String> basisRefs,
        Set<String> additionBasisRefs) {
      this.records = records;
      this.orderedKeys = orderedKeys;
      this.recordsInOrder = recordsInOrder;
      this.basisRefs = basisRefs;
      this.additionBasisRefs = additionBasisRefs;
    }

    static Catalog read(ObjectNode baseline) {
      Map<RecordRef, ObjectNode> records = new LinkedHashMap<>();
      Map<String, List<String>> orderedKeys = new LinkedHashMap<>();
      List<RecordRef> recordsInOrder = new ArrayList<>();
      Set<String> basisRefs = new LinkedHashSet<>();
      Set<String> receiptBasisRefs = verifiedSourceReceiptBasisRefs(baseline);
      Iterator<Map.Entry<String, JsonNode>> fields = baseline.fields();
      while (fields.hasNext()) {
        Map.Entry<String, JsonNode> field = fields.next();
        if (!(field.getValue() instanceof ArrayNode values)
            || MANAGEMENT_ARRAYS.contains(field.getKey())
            || !recordArray(field.getKey(), values)) {
          continue;
        }
        List<String> keys = new ArrayList<>();
        for (JsonNode value : values) {
          ObjectNode record = (ObjectNode) value;
          String key = text(record, "key");
          RecordRef reference = new RecordRef(field.getKey(), key);
          if (records.put(reference, record) != null) {
            throw new IllegalArgumentException(
                "duplicate catalog key " + field.getKey() + ":" + key);
          }
          keys.add(key);
          recordsInOrder.add(reference);
          collectBasis(record, basisRefs);
        }
        orderedKeys.put(field.getKey(), List.copyOf(keys));
      }
      return new Catalog(
          Collections.unmodifiableMap(new LinkedHashMap<>(records)),
          Collections.unmodifiableMap(new LinkedHashMap<>(orderedKeys)),
          List.copyOf(recordsInOrder),
          Collections.unmodifiableSet(new LinkedHashSet<>(basisRefs)),
          combinedBasisRefs(basisRefs, receiptBasisRefs));
    }

    private static boolean recordArray(String category, ArrayNode values) {
      if (values.isEmpty()) return STANDARD_CATEGORIES.contains(category);
      for (JsonNode value : values) {
        if (!(value instanceof ObjectNode record)
            || text(record, "key") == null
            || text(record, "key").isBlank()) {
          return false;
        }
      }
      return true;
    }

    private static void collectBasis(ObjectNode record, Set<String> basisRefs) {
      if (!(record.get("sourceFacets") instanceof ArrayNode facets)) {
        return;
      }
      for (JsonNode value : facets) {
        if (!(value instanceof ObjectNode facet)
            || !(facet.get("basisRefs") instanceof ArrayNode references)) {
          continue;
        }
        for (JsonNode reference : references) {
          if (reference.isTextual() && !reference.textValue().isBlank()) {
            basisRefs.add(reference.textValue());
          }
        }
      }
    }

    ObjectNode record(RecordRef reference) {
      return records.get(reference);
    }

    Set<String> categories() {
      return orderedKeys.keySet();
    }

    List<String> keys(String category) {
      return orderedKeys.getOrDefault(category, List.of());
    }

    int orderOf(String category, String key) {
      return keys(category).indexOf(key);
    }

    List<RecordRef> recordsInOrder() {
      return recordsInOrder;
    }

    Set<String> basisRefs() {
      return basisRefs;
    }

    Set<String> additionBasisRefs() {
      return additionBasisRefs;
    }
  }

  private static Set<String> combinedBasisRefs(
      Set<String> facetBasisRefs, Set<String> receiptBasisRefs) {
    Set<String> result = new LinkedHashSet<>(facetBasisRefs);
    result.addAll(receiptBasisRefs);
    return Collections.unmodifiableSet(result);
  }

  private static Set<String> verifiedSourceReceiptBasisRefs(ObjectNode baseline) {
    JsonNode value = baseline.get("verifiedSourceReceipts");
    if (value == null) {
      return Set.of();
    }
    if (!(value instanceof ArrayNode receipts)) {
      throw new IllegalArgumentException("verifiedSourceReceipts must be an array");
    }
    String knownSourceBasisKey = knownSourceBasisKey(baseline);
    Set<String> basisRefs = new LinkedHashSet<>();
    for (JsonNode valueNode : receipts) {
      if (!(valueNode instanceof ObjectNode receipt)) {
        throw new IllegalArgumentException("verified source receipt must be an object");
      }
      if (!fieldNames(receipt).equals(VERIFIED_SOURCE_RECEIPT_FIELDS)) {
        throw new IllegalArgumentException("verified source receipt has unsupported fields");
      }
      String basisRef = requiredReceiptText(receipt, "basisRef");
      requiredReceiptText(receipt, "sourceRef");
      requiredReceiptText(receipt, "quote");
      requiredReceiptText(receipt, "path");
      if (!isSha256(requiredReceiptText(receipt, "sha256"))) {
        throw new IllegalArgumentException("verified source receipt sha256 is invalid");
      }
      requireReceiptOffset(receipt, "startOffsetUtf16", false);
      requireReceiptOffset(receipt, "lengthUtf16", true);
      if (!"CONTINUOUS_RAW_MATCH".equals(requiredReceiptText(receipt, "verification"))) {
        throw new IllegalArgumentException("verified source receipt verification is invalid");
      }
      String sourceBasisKey = requiredReceiptText(receipt, "sourceBasisKey");
      if (knownSourceBasisKey != null && !knownSourceBasisKey.equals(sourceBasisKey)) {
        throw new IllegalArgumentException(
            "verified source receipt source basis does not match baseline");
      }
      if (!basisRefs.add(basisRef)) {
        throw new IllegalArgumentException("duplicate verified source receipt basis reference");
      }
    }
    return Collections.unmodifiableSet(basisRefs);
  }

  private static String knownSourceBasisKey(ObjectNode baseline) {
    JsonNode value = baseline.get("sourceBasisKey");
    if (value == null) {
      return null;
    }
    if (!value.isTextual() || value.textValue().isBlank()) {
      throw new IllegalArgumentException("baseline sourceBasisKey is invalid");
    }
    return value.textValue();
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> fields = new HashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static String requiredReceiptText(ObjectNode receipt, String field) {
    String value = text(receipt, field);
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("verified source receipt " + field + " is invalid");
    }
    return value;
  }

  private static void requireReceiptOffset(ObjectNode receipt, String field, boolean positive) {
    JsonNode value = receipt.get(field);
    if (value == null
        || !value.isIntegralNumber()
        || !value.canConvertToInt()
        || value.intValue() < (positive ? 1 : 0)) {
      throw new IllegalArgumentException("verified source receipt " + field + " is invalid");
    }
  }

  private static boolean isSha256(String value) {
    if (value.length() != 64) {
      return false;
    }
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      if (!((character >= '0' && character <= '9')
          || (character >= 'a' && character <= 'f')
          || (character >= 'A' && character <= 'F'))) {
        return false;
      }
    }
    return true;
  }

  private static final class UnionFind {
    private final Map<String, String> parents = new LinkedHashMap<>();

    UnionFind(List<String> keys) {
      for (String key : keys) {
        parents.put(key, key);
      }
    }

    String find(String key) {
      String parent = parents.get(key);
      if (parent == null) {
        throw new IllegalArgumentException("unknown object key " + key);
      }
      if (!parent.equals(key)) {
        parent = find(parent);
        parents.put(key, parent);
      }
      return parent;
    }

    void union(String left, String right) {
      String leftRoot = find(left);
      String rightRoot = find(right);
      if (!leftRoot.equals(rightRoot)) {
        parents.put(rightRoot, leftRoot);
      }
    }
  }
}
