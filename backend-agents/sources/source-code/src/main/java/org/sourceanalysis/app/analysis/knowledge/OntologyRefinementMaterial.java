package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologySourceSupport;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.knowledge.OntologyRecordCorrectionPolicy.CurrentPolicy;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/**
 * Narrow material projection for refinement reading.
 *
 * <p>This type only re-expresses already registered body and source-map information. It neither
 * opens a source file nor treats a path or digest as proof that bytes were independently read.
 * Request construction, model schemas and Provider work remain outside this boundary.
 */
public final class OntologyRefinementMaterial {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String RESPONSE_VERSION = "ontology-refinement-response-v1";
  private static final String MATERIAL_VERSION = "ontology-refinement-material-v1";
  private static final int MAX_OUTPUT_BYTES = 1_000_000;
  private static final Set<String> RECORD_KINDS =
      Set.of(
          "objects",
          "links",
          "actions",
          "rules",
          "measures",
          "metrics",
          "dimensions",
          "effects",
          "processes");
  private static final Set<String> PATCH_FIELDS =
      Set.of(
          "name",
          "meaning",
          "identity",
          "properties",
          "relationships",
          "owners",
          "conditions",
          "actions",
          "results",
          "formula",
          "businessUnit");

  /** Explicit private replay marker for the compact scoped-v2 response schema. */
  public static final String SHARED_ENUM_SCHEMA_ENCODING = "shared-enum-defs-v1";

  private OntologyRefinementMaterial() {}

  /** Prepare the bounded live protocol. The source map stays outside the model input. */
  public static OntologyRefinementInput.PreparedRead prepareScopedLive(
      String stage, ObjectNode input, ObjectNode sourceMap) {
    if ("scoped-live-v2".equals(sourceMap.path("scopedReadingTask").path("protocolVersion").asText())) {
      return prepareTypedScopedReview(stage, input, sourceMap);
    }
    Objects.requireNonNull(input, "live material");
    Objects.requireNonNull(sourceMap, "verified source map");
    String materialVersion = switch (stage) {
      case "READ" -> "ontology-scoped-relation-material-v2";
      case "CORRECT" -> "scoped-atomic-correction-material-v2";
      case "CHECK" -> "scoped-atomic-review-material-v2";
      default -> throw invalid("unknown live stage");
    };
    Set<String> fields = new LinkedHashSet<>(Set.of("schemaVersion", "taskRef", "scopeRef", "sourceBasis",
        "records", "questions", "acceptedRecords", "allowedChanges", "sourceUnits", "codeUnits", "sourceMenu"));
    if (stage.equals("CORRECT")) fields.addAll(Set.of("priorProposal", "errors", "lockedRecordRefs"));
    if (stage.equals("CHECK")) fields.addAll(Set.of("actualProposal", "atoms"));
    requireExactFields(input, fields, "live material");
    if (!materialVersion.equals(requiredText(input, "schemaVersion"))) throw invalid("live material version");
    String task = requiredText(input, "taskRef"), scope = requiredText(input, "scopeRef");
    JsonNode sourceBasis = input.path("sourceBasis");
    if (!(sourceBasis.isTextual() && !sourceBasis.asText().isBlank())
        && !(sourceBasis.isObject() && !sourceBasis.isEmpty())) throw invalid("live source basis required");
    ObjectNode binding = requiredObject(sourceMap, "scopedReadingTask");
    requireExactFields(binding, Set.of("taskKey", "stage", "scopeRef", "scopeTaskRefs", "modelConfiguration", "protocolVersion"), "live task");
    if (!task.equals(requiredText(binding, "taskKey")) || !scope.equals(requiredText(binding, "scopeRef"))
        || !stage.equals(requiredText(binding, "stage")) || !"scoped-live-v1".equals(requiredText(binding, "protocolVersion"))
        || textArray(binding, "scopeTaskRefs").isEmpty()) throw invalid("live task binding");
    requiredObject(binding, "modelConfiguration");
    List<String> records = scopedKeys(input, "records", "recordRef");
    List<String> questions = scopedKeys(input, "questions", "questionRef");
    List<String> accepted = scopedKeys(input, "acceptedRecords", "itemRef");
    List<String> sources = scopedKeys(input, "sourceUnits", "sourceRef");
    List<String> units = scopedKeys(input, "codeUnits", "unitRef");
    if (records.isEmpty() || questions.isEmpty()) throw invalid("empty live scope");
    List<String> objects = new ArrayList<>();
    for (JsonNode n : input.path("records")) {
      ObjectNode row = scopedRow(n);
      requireExactFields(row, Set.of("recordRef", "category", "value"), "live record");
      String category = requiredText(row, "category");
      requiredObject(row, "value");
      if ("objects".equals(category)) objects.add(requiredText(row, "recordRef"));
    }
    for (JsonNode n : input.path("questions")) {
      ObjectNode row = scopedRow(n);
      requireExactFields(row, Set.of("questionRef", "targetRefs", "requestedFacets", "operationRefs", "problem"), "live question");
      List<String> targets = textArray(row, "targetRefs");
      if (targets.isEmpty() || !records.containsAll(targets)) throw invalid("question target outside scope");
      textArray(row, "requestedFacets"); textArray(row, "operationRefs"); requiredText(row, "problem");
    }
    Map<String, String> bodies = new LinkedHashMap<>();
    for (JsonNode n : input.path("sourceUnits")) {
      ObjectNode row = scopedRow(n); requireExactFields(row, Set.of("sourceRef", "text"), "live source");
      bodies.put(requiredText(row, "sourceRef"), requiredText(row, "text"));
    }
    for (JsonNode n : input.path("codeUnits")) {
      ObjectNode row = scopedRow(n); requireExactFields(row, Set.of("unitRef", "sourceRef", "startLine", "endLine"), "live code unit");
      String source = requiredText(row, "sourceRef");
      int first = liveLine(row, "startLine"), last = liveLine(row, "endLine");
      if (!sources.contains(source) || last < first || last > bodies.get(source).split("\\n", -1).length)
        throw invalid("live code unit range");
    }
    if (!input.path("sourceMenu").isArray()) throw invalid("source menu required");
    if (stage.equals("CORRECT")) {
      requiredObject(input, "priorProposal");
      if (!input.path("errors").isArray()) throw invalid("correction errors required");
      if (!records.containsAll(textArray(input, "lockedRecordRefs"))) throw invalid("locked record outside scope");
    }
    ObjectNode defs = JSON.objectNode();
    defs.set("evidence", closed("unitRef", finiteEnum(units), "startLine", JSON.objectNode().put("type", "integer").put("minimum", 1),
        "endLine", JSON.objectNode().put("type", "integer").put("minimum", 1)));
    ObjectNode alternatives = JSON.objectNode(); ArrayNode choices = alternatives.putArray("anyOf");
    if (!accepted.isEmpty()) choices.add(closed("mode", constant("REUSE_EXISTING"), "existingItemRef", finiteEnum(accepted)));
    Set<String> changeRecords = new LinkedHashSet<>();
    if (!input.path("allowedChanges").isArray()) throw invalid("allowed changes required");
    for (JsonNode n : input.path("allowedChanges")) {
      ObjectNode row = scopedRow(n); requireExactFields(row, Set.of("recordRef", "fields", "statementKinds"), "allowed change");
      String ref = requiredText(row, "recordRef");
      if (!records.contains(ref) || !changeRecords.add(ref)) throw invalid("allowed record outside scope or duplicated");
      List<String> allowedFields = textArray(row, "fields"), kinds = textArray(row, "statementKinds");
      for (String field : allowedFields) {
        if (!Set.of("meaning", "name", "identity", "businessUnit", "valueType", "owners").contains(field)) throw invalid("unsupported live field");
        if (!kinds.contains("RECORD_FIELD")) continue;
        ObjectNode value = field.equals("owners") ? array(finiteEnum(objects)) : string();
        choices.add(closed("mode", constant("NEW_STATEMENT"), "statement", closed("kind", constant("RECORD_FIELD"),
            "targetRef", constant(ref), "field", constant(field), "value", value, "scope", string(), "evidence", array(scopedDef("evidence")))));
      }
    }
    if (choices.isEmpty()) { alternatives.remove("anyOf"); alternatives.set("not", JSON.objectNode()); }
    defs.set("item", alternatives);
    defs.set("answer", closed("outcome", enumeration(List.of("RETAIN", "PROPOSE", "NEEDS_SOURCE", "UNRESOLVED")),
        "items", array(scopedDef("item")), "missingSources", array(string())));
    ObjectNode schema;
    if (stage.equals("CHECK")) {
      ObjectNode proposal = requiredObject(input, "actualProposal");
      String proposalTask = requiredText(proposal, "taskRef");
      ObjectNode proposalSchema = closed("schemaVersion", enumeration(List.of("ontology-scoped-relation-response-v2", "scoped-atomic-correction-response-v2")),
          "taskRef", constant(proposalTask), "questionAnswers", atomicFixedMap(questions, scopedDef("answer")));
      proposalSchema.put("$schema", "https://json-schema.org/draft/2020-12/schema"); proposalSchema.set("$defs", defs.deepCopy());
      var proposalErrors = com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12)
          .getSchema(proposalSchema).validate(proposal);
      if (!proposalErrors.isEmpty()) throw invalid("live review proposal schema mismatch");
      validateLiveResult(input, proposal);
      ArrayNode expected = scopedLiveAtoms(proposal);
      Map<String, JsonNode> expectedAtoms = new LinkedHashMap<>();
      for (JsonNode atom : expected) expectedAtoms.put(atom.path("atomRef").asText(), atom);
      List<String> atoms = scopedKeys(input, "atoms", "atomRef");
      if (atoms.size() != expectedAtoms.size()) throw invalid("live review atom count mismatch");
      for (JsonNode atom : input.path("atoms"))
        if (!atom.equals(expectedAtoms.get(atom.path("atomRef").asText()))) throw invalid("live review atoms do not bind actual proposal");
      defs.set("verdict", closed("decision", enumeration(List.of("ACCEPT", "REJECT", "NEEDS_SOURCE")),
          "reason", string(), "evidence", array(scopedDef("evidence"))));
      schema = closed("schemaVersion", constant("scoped-atomic-review-response-v2"), "taskRef", constant(task),
          "atomicReviews", atomicFixedMap(atoms, scopedDef("verdict")),
          "unansweredRequirements", atomicFixedMap(questions, array(closed("originalFragment", string(), "explanation", string()))));
    } else {
      schema = closed("schemaVersion", constant(stage.equals("READ") ? "ontology-scoped-relation-response-v2" : "scoped-atomic-correction-response-v2"),
          "taskRef", constant(task), "questionAnswers", atomicFixedMap(questions, scopedDef("answer")));
    }
    schema.put("$schema", "https://json-schema.org/draft/2020-12/schema"); schema.set("$defs", defs);
    String prompt = livePrompt("common.zh.txt") + "\n\n" + livePrompt(stage.toLowerCase(java.util.Locale.ROOT) + ".zh.txt")
        + "\n\n" + livePrompt("output.zh.txt");
    String kind = switch (stage) { case "READ" -> "ONTOLOGY_SCOPED_READ"; case "CORRECT" -> "ONTOLOGY_SCOPED_CORRECTION"; default -> "ONTOLOGY_SCOPED_CHECK"; };
    var request = new StructuredModelRequest(task, kind, prompt, CANONICAL.encodeCanonical(input), CANONICAL.encodeCanonical(schema), MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request, input, schema, sourceMap, request.presentedUtf8Bytes());
  }

  /** Prepare the separately versioned typed live protocol. */
  private static OntologyRefinementInput.PreparedRead prepareTypedScopedReview(
      String stage, ObjectNode input, ObjectNode sourceMap) {
    Objects.requireNonNull(input, "live material");
    Objects.requireNonNull(sourceMap, "verified source map");
    String materialVersion = switch (stage) {
      case "READ" -> "ontology-scoped-relation-material-v3";
      case "CORRECT" -> "scoped-atomic-correction-material-v3";
      case "CHECK" -> "scoped-atomic-review-material-v3";
      default -> throw invalid("unknown live stage");
    };
    Set<String> fields = new LinkedHashSet<>(Set.of("schemaVersion", "taskRef", "scopeRef", "sourceBasis",
        "records", "questions", "acceptedRecords", "allowedChanges", "sourceUnits", "codeUnits", "sourceMenu"));
    if (stage.equals("CORRECT")) fields.addAll(Set.of("priorProposal", "errors", "lockedRecordRefs"));
    if (stage.equals("CHECK")) fields.addAll(Set.of("actualProposal", "atoms"));
    requireExactFields(input, fields, "live material");
    if (!materialVersion.equals(requiredText(input, "schemaVersion"))) throw invalid("live material version");
    String task = requiredText(input, "taskRef"), scope = requiredText(input, "scopeRef");
    JsonNode sourceBasis = input.path("sourceBasis");
    if (!(sourceBasis.isTextual() && !sourceBasis.asText().isBlank())
        && !(sourceBasis.isObject() && !sourceBasis.isEmpty())) throw invalid("live source basis required");
    ObjectNode binding = requiredObject(sourceMap, "scopedReadingTask");
    requireExactFields(binding, Set.of("taskKey", "stage", "scopeRef", "scopeTaskRefs", "modelConfiguration", "protocolVersion"), "live task");
    if (!task.equals(requiredText(binding, "taskKey")) || !scope.equals(requiredText(binding, "scopeRef"))
        || !stage.equals(requiredText(binding, "stage")) || !"scoped-live-v2".equals(requiredText(binding, "protocolVersion"))
        || textArray(binding, "scopeTaskRefs").isEmpty()) throw invalid("live task binding");
    requiredObject(binding, "modelConfiguration");
    List<String> records = scopedKeys(input, "records", "recordRef");
    List<String> questions = scopedKeys(input, "questions", "questionRef");
    List<String> accepted = scopedKeys(input, "acceptedRecords", "itemRef");
    List<String> sources = scopedKeys(input, "sourceUnits", "sourceRef");
    List<String> units = scopedKeys(input, "codeUnits", "unitRef");
    if (records.isEmpty() || questions.isEmpty()) throw invalid("empty live scope");
    List<String> objects = new ArrayList<>();
    List<String> operations = new ArrayList<>();
    for (JsonNode n : input.path("records")) {
      ObjectNode row = scopedRow(n);
      requireExactFields(row, Set.of("recordRef", "category", "value"), "live record");
      String category = requiredText(row, "category");
      requiredObject(row, "value");
      if ("objects".equals(category)) objects.add(requiredText(row, "recordRef"));
    }
    for (JsonNode n : input.path("questions")) {
      ObjectNode row = scopedRow(n);
      requireExactFields(row, Set.of("questionRef", "targetRefs", "requestedFacets", "operationRefs", "problem"), "live question");
      List<String> targets = textArray(row, "targetRefs");
      if (targets.isEmpty() || !records.containsAll(targets)) throw invalid("question target outside scope");
      textArray(row, "requestedFacets");
      for (String operation : textArray(row, "operationRefs")) if (!operations.contains(operation)) operations.add(operation);
      requiredText(row, "problem");
    }
    Map<String, String> bodies = new LinkedHashMap<>();
    for (JsonNode n : input.path("sourceUnits")) {
      ObjectNode row = scopedRow(n); requireExactFields(row, Set.of("sourceRef", "text"), "live source");
      bodies.put(requiredText(row, "sourceRef"), requiredText(row, "text"));
    }
    for (JsonNode n : input.path("codeUnits")) {
      ObjectNode row = scopedRow(n); requireExactFields(row, Set.of("unitRef", "sourceRef", "startLine", "endLine"), "live code unit");
      String source = requiredText(row, "sourceRef");
      int first = liveLine(row, "startLine"), last = liveLine(row, "endLine");
      if (!sources.contains(source) || last < first || last > bodies.get(source).split("\\n", -1).length)
        throw invalid("live code unit range");
    }
    if (!input.path("sourceMenu").isArray()) throw invalid("source menu required");
    if (stage.equals("CORRECT")) {
      requiredObject(input, "priorProposal");
      if (!input.path("errors").isArray()) throw invalid("correction errors required");
      if (!records.containsAll(textArray(input, "lockedRecordRefs"))) throw invalid("locked record outside scope");
    }
    ObjectNode defs = JSON.objectNode();
    defs.set("evidence", closed("unitRef", finiteEnum(units), "startLine", JSON.objectNode().put("type", "integer").put("minimum", 1),
        "endLine", JSON.objectNode().put("type", "integer").put("minimum", 1)));
    ObjectNode alternatives = JSON.objectNode(); ArrayNode choices = alternatives.putArray("anyOf");
    if (!accepted.isEmpty()) choices.add(closed("mode", constant("REUSE_EXISTING"), "existingItemRef", finiteEnum(accepted)));
    List<String> relations = new ArrayList<>();
    for (JsonNode n : input.path("acceptedRecords")) {
      ObjectNode row = scopedRow(n);
      String relationKind = row.path("kind").asText();
      if (Set.of("ASSOCIATION", "PART_WHOLE").contains(relationKind)) {
        String relationRef = requiredText(row, "itemRef");
        relations.add(relationRef);
      }
    }
    Set<String> changeRecords = new LinkedHashSet<>();
    List<String> allFields = List.of("meaning", "name", "identity", "businessUnit", "valueType", "owners");
    List<String> allKinds = List.of("RECORD_FIELD", "OBJECT_BOUNDARY", "RELATION_FACT", "RELATION_FACET", "DISPLAY_SUGGESTION");
    if (!input.path("allowedChanges").isArray()) throw invalid("allowed changes required");
    for (JsonNode n : input.path("allowedChanges")) {
      ObjectNode row = scopedRow(n); requireExactFields(row, Set.of("recordRef", "fields", "statementKinds"), "allowed change");
      String ref = requiredText(row, "recordRef");
      if (!records.contains(ref) || !changeRecords.add(ref)) throw invalid("allowed record outside scope or duplicated");
      List<String> allowedFields = textArray(row, "fields"), kinds = textArray(row, "statementKinds");
      for (String field : allowedFields) {
        if (!Set.of("meaning", "name", "identity", "businessUnit", "valueType", "owners").contains(field)) throw invalid("unsupported live field");
      }
      if (!Set.of("RECORD_FIELD", "OBJECT_BOUNDARY", "RELATION_FACT", "RELATION_FACET", "DISPLAY_SUGGESTION").containsAll(kinds)) throw invalid("unsupported live statement kind");
    }
    for (String ref : records) {
      List<String> kinds = List.copyOf(allKinds);
      for (String field : allFields) {
        if (!kinds.contains("RECORD_FIELD")) continue;
        ObjectNode value = field.equals("owners") ? array(finiteEnum(objects)) : string();
        choices.add(closed("mode", constant("NEW_STATEMENT"), "statement", closed("kind", constant("RECORD_FIELD"),
            "targetRef", constant(ref), "field", constant(field), "value", value, "scope", string(), "evidence", array(scopedDef("evidence")))));
      }
      ObjectNode objectRefs = array(finiteEnum(objects));
      if (kinds.contains("OBJECT_BOUNDARY")) choices.add(closed("mode", constant("NEW_STATEMENT"), "statement", closed(
          "kind", constant("OBJECT_BOUNDARY"), "targetRef", constant(ref), "decision", enumeration(List.of("PART_WHOLE", "INDEPENDENT_WITH_ASSOCIATIONS", "ASSOCIATION_ONLY", "NOT_ESTABLISHED")),
          "relatedObjectRefs", objectRefs, "partRef", nullable(finiteEnum(objects)), "wholeRef", nullable(finiteEnum(objects)),
          "scope", string(), "text", string(), "evidence", array(scopedDef("evidence")))));
      if (kinds.contains("RELATION_FACT")) choices.add(closed("mode", constant("NEW_STATEMENT"), "statement", closed(
          "kind", constant("RELATION_FACT"), "targetRef", constant(ref), "relationKind", enumeration(List.of("ASSOCIATION", "PART_WHOLE")),
          "fromRef", finiteEnum(objects), "toRef", finiteEnum(objects), "scope", string(), "text", string(), "evidence", array(scopedDef("evidence")))));
      if (kinds.contains("RELATION_FACET")) choices.add(closed("mode", constant("NEW_STATEMENT"), "statement", closed(
          "kind", constant("RELATION_FACET"), "targetRef", constant(ref), "ownerRelationRef", finiteEnum(relations),
          "facet", enumeration(List.of("CONNECTION", "CONSTRAINT", "CONDITION", "ACTION", "RESULT")), "operationRefs", array(finiteEnum(operations)),
          "scope", string(), "text", string(), "connections", array(closed("sourceField", string(), "targetField", string(), "meaning", string())),
          "evidence", array(scopedDef("evidence")))));
      if (kinds.contains("DISPLAY_SUGGESTION")) choices.add(closed("mode", constant("NEW_STATEMENT"), "statement", closed(
          "kind", constant("DISPLAY_SUGGESTION"), "targetRef", constant(ref), "mode", enumeration(List.of("RELATED_PANEL", "SEPARATE", "NEST")),
          "relatedObjectRefs", objectRefs.deepCopy(), "compositionRef", nullable(finiteEnum(relations)), "scope", string(), "text", string(), "evidence", array(scopedDef("evidence")))));
    }
    if (choices.isEmpty()) { alternatives.remove("anyOf"); alternatives.set("not", JSON.objectNode()); }
    defs.set("item", alternatives);
    defs.set("answer", closed("outcome", enumeration(List.of("RETAIN", "PROPOSE", "NEEDS_SOURCE", "UNRESOLVED")),
        "items", array(scopedDef("item")), "missingSources", array(string())));
    ObjectNode schema;
    if (stage.equals("CHECK")) {
      ObjectNode proposal = requiredObject(input, "actualProposal");
      String proposalTask = requiredText(proposal, "taskRef");
      ObjectNode proposalSchema = closed("schemaVersion", enumeration(List.of("ontology-scoped-relation-response-v3", "scoped-atomic-correction-response-v3")),
          "taskRef", constant(proposalTask), "questionAnswers", atomicFixedMap(questions, scopedDef("answer")));
      proposalSchema.put("$schema", "https://json-schema.org/draft/2020-12/schema"); proposalSchema.set("$defs", defs.deepCopy());
      var proposalErrors = com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12)
          .getSchema(proposalSchema).validate(proposal);
      if (!proposalErrors.isEmpty()) throw invalid("live review proposal schema mismatch");
      ArrayNode expected = scopedLiveAtoms(proposal);
      Map<String, JsonNode> expectedAtoms = new LinkedHashMap<>();
      for (JsonNode atom : expected) expectedAtoms.put(atom.path("atomRef").asText(), atom);
      List<String> atoms = scopedKeys(input, "atoms", "atomRef");
      if (atoms.size() != expectedAtoms.size()) throw invalid("live review atom count mismatch");
      for (JsonNode atom : input.path("atoms"))
        if (!atom.equals(expectedAtoms.get(atom.path("atomRef").asText()))) throw invalid("live review atoms do not bind actual proposal");
      defs.set("verdict", closed("decision", enumeration(List.of("ACCEPT", "REJECT", "NEEDS_SOURCE")),
          "reason", string(), "evidence", array(scopedDef("evidence"))));
      schema = closed("schemaVersion", constant("scoped-atomic-review-response-v3"), "taskRef", constant(task),
          "atomicReviews", atomicFixedMap(atoms, scopedDef("verdict")),
          "unansweredRequirements", atomicFixedMap(questions, array(closed("originalFragment", string(), "explanation", string()))));
    } else {
      schema = closed("schemaVersion", constant(stage.equals("READ") ? "ontology-scoped-relation-response-v3" : "scoped-atomic-correction-response-v3"),
          "taskRef", constant(task), "questionAnswers", atomicFixedMap(questions, scopedDef("answer")));
    }
    schema.put("$schema", "https://json-schema.org/draft/2020-12/schema"); schema.set("$defs", defs);
    String prompt = typedScopedReviewPrompt("common.zh.txt") + "\n\n" + typedScopedReviewPrompt(stage.toLowerCase(java.util.Locale.ROOT) + ".zh.txt")
        + "\n\n" + typedScopedReviewPrompt("output.zh.txt");
    String kind = switch (stage) { case "READ" -> "ONTOLOGY_SCOPED_READ"; case "CORRECT" -> "ONTOLOGY_SCOPED_CORRECTION"; default -> "ONTOLOGY_SCOPED_CHECK"; };
    var request = new StructuredModelRequest(task, kind, prompt, CANONICAL.encodeCanonical(input), CANONICAL.encodeCanonical(schema), MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request, input, schema, sourceMap, request.presentedUtf8Bytes());
  }

  /** Issue stable identities for every item at its actual proposal JSON pointer. */
  public static ArrayNode scopedLiveAtoms(ObjectNode actualProposal) {
    ObjectNode answers = requiredObject(actualProposal, "questionAnswers");
    String hash = OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(actualProposal).copyToByteArray());
    ArrayNode atoms = JSON.arrayNode();
    answers.fields().forEachRemaining(entry -> {
      ObjectNode answer = scopedRow(entry.getValue());
      JsonNode items = answer.path("items");
      if (!items.isArray()) throw invalid("proposal items required");
      String escaped = entry.getKey().replace("~", "~0").replace("/", "~1");
      for (int i = 0; i < items.size(); i++) {
        String pointer = "/questionAnswers/" + escaped + "/items/" + i;
        ArrayNode identity = JSON.arrayNode().add(hash).add(pointer);
        String id = "atom:" + OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(identity).copyToByteArray());
        ObjectNode atom = atoms.addObject().put("atomRef", id).put("questionRef", entry.getKey()).put("pointer", pointer);
        atom.set("value", items.get(i).deepCopy());
      }
    });
    return atoms;
  }

  /** Parse closed live responses and enforce question permissions and physical citation bounds. */
  public static ObjectNode parseScopedLive(OntologyRefinementInput.PreparedRead prepared, ImmutableBytes raw) {
    if (raw.size() > prepared.request().maxOutputBytes()) throw invalid("live response too large");
    JsonNode parsed = CANONICAL.parseStrictJson(raw);
    var errors = com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12)
        .getSchema(prepared.schema()).validate(parsed);
    if (!errors.isEmpty() || !(parsed instanceof ObjectNode result)) throw invalid("live response schema mismatch");
    if (!"scoped-live-v2".equals(prepared.sourceMap().path("scopedReadingTask").path("protocolVersion").asText())) {
      validateLiveResult(prepared.input(), result);
    }
    return result.deepCopy();
  }

  private static void validateLiveResult(ObjectNode input, ObjectNode result) {
    Map<String, ObjectNode> units = new LinkedHashMap<>(), accepted = new LinkedHashMap<>();
    for (JsonNode n : input.path("codeUnits")) units.put(requiredText(scopedRow(n), "unitRef"), scopedRow(n));
    for (JsonNode n : input.path("acceptedRecords")) accepted.put(requiredText(scopedRow(n), "itemRef"), scopedRow(n));
    if (result.has("questionAnswers")) {
      for (JsonNode q : input.path("questions")) {
        ObjectNode question = scopedRow(q), answer = scopedRow(result.path("questionAnswers").path(requiredText(question, "questionRef")));
        List<String> targets = textArray(question, "targetRefs");
        for (JsonNode item : answer.path("items")) {
          if ("NEW_STATEMENT".equals(item.path("mode").asText())) {
            ObjectNode statement = scopedRow(item.path("statement"));
            if (!targets.contains(requiredText(statement, "targetRef"))) throw invalid("statement target outside question");
            liveEvidence(statement.path("evidence"), units);
          } else {
            ObjectNode prior = accepted.get(item.path("existingItemRef").asText());
            boolean relevant = false;
            for (String key : List.of("recordRef", "targetRef", "subjectRef", "fromRef", "toRef"))
              if (prior != null && prior.path(key).isTextual() && targets.contains(prior.path(key).asText())) relevant = true;
            if (!relevant) throw invalid("reused item outside question");
          }
        }
        for (JsonNode missing : answer.path("missingSources")) if (!missing.isTextual() || missing.asText().isBlank()) throw invalid("missing source description required");
      }
    } else {
      for (JsonNode review : result.path("atomicReviews")) liveEvidence(review.path("evidence"), units);
    }
  }

  /** Report deterministic per-atom permission and evidence failures for a structurally valid v2 proposal. */
  /** Historical public Java entry for the typed scoped proposal check. */
  public static ArrayNode scopedLiveV2Issues(OntologyRefinementInput.PreparedRead prepared, ObjectNode proposal) {
    return validateTypedScopedProposalIssues(prepared, proposal);
  }

  static ArrayNode validateTypedScopedProposalIssues(OntologyRefinementInput.PreparedRead prepared, ObjectNode proposal) {
    if (!"scoped-live-v2".equals(prepared.sourceMap().path("scopedReadingTask").path("protocolVersion").asText()))
      throw invalid("v2 issue check requires scoped-live-v2");
    ObjectNode input = prepared.input();
    Map<String, ObjectNode> questions = new LinkedHashMap<>(), permissions = new LinkedHashMap<>(), units = new LinkedHashMap<>(), accepted = new LinkedHashMap<>();
    for (JsonNode n : input.path("questions")) questions.put(requiredText(scopedRow(n), "questionRef"), scopedRow(n));
    for (JsonNode n : input.path("allowedChanges")) permissions.put(requiredText(scopedRow(n), "recordRef"), scopedRow(n));
    for (JsonNode n : input.path("codeUnits")) units.put(requiredText(scopedRow(n), "unitRef"), scopedRow(n));
    for (JsonNode n : input.path("acceptedRecords")) accepted.put(requiredText(scopedRow(n), "itemRef"), scopedRow(n));
    ArrayNode issues = JSON.arrayNode();
    for (JsonNode n : scopedLiveAtoms(proposal)) {
      ObjectNode atom = scopedRow(n), item = scopedRow(atom.path("value")), question = questions.get(atom.path("questionRef").asText());
      String problem = null;
      if (question == null) throw invalid("proposal question outside scope");
      List<String> targets = textArray(question, "targetRefs");
      if ("NEW_STATEMENT".equals(item.path("mode").asText())) {
        ObjectNode statement = scopedRow(item.path("statement"));
        String target = requiredText(statement, "targetRef"), kind = requiredText(statement, "kind");
        ObjectNode permission = permissions.get(target);
        if (!targets.contains(target)) problem = "TARGET_OUTSIDE_QUESTION";
        else if (permission == null || !textArray(permission, "statementKinds").contains(kind)) problem = "STATEMENT_NOT_ALLOWED";
        else if ("RECORD_FIELD".equals(kind) && !textArray(permission, "fields").contains(requiredText(statement, "field"))) problem = "FIELD_NOT_ALLOWED";
        else if ("OBJECT_BOUNDARY".equals(kind)) {
          boolean partWhole = "PART_WHOLE".equals(statement.path("decision").asText());
          String part = statement.path("partRef").asText(null), whole = statement.path("wholeRef").asText(null);
          if (partWhole ? part == null || whole == null || part.equals(whole) || !(target.equals(part) || target.equals(whole))
              : part != null || whole != null) problem = "BOUNDARY_ROLES_INVALID";
        }
        if (problem == null && "RELATION_FACET".equals(kind) && !textArray(question, "operationRefs").containsAll(textArray(statement, "operationRefs"))) problem = "OPERATION_OUTSIDE_QUESTION";
        else if ("DISPLAY_SUGGESTION".equals(kind) && "NEST".equals(statement.path("mode").asText())
            && !"PART_WHOLE".equals(accepted.getOrDefault(statement.path("compositionRef").asText(), JSON.objectNode()).path("kind").asText())) problem = "NEST_REQUIRES_COMPOSITION";
        if (problem == null) {
          try { liveEvidence(statement.path("evidence"), units); }
          catch (IllegalArgumentException failure) { problem = "EVIDENCE_OUTSIDE_UNIT"; }
        }
        if (problem == null && !liveSupplementAuthorized(prepared.input(), prepared.sourceMap(), statement.path("evidence"),
            atom.path("questionRef").asText(), target, statement.path("operationRefs")))
          problem = "SUPPLEMENT_NOT_AUTHORIZED";
      } else {
        ObjectNode prior = accepted.get(item.path("existingItemRef").asText());
        boolean relevant = false;
        for (String key : List.of("recordRef", "targetRef", "subjectRef", "fromRef", "toRef"))
          if (prior != null && prior.path(key).isTextual() && targets.contains(prior.path(key).asText())) relevant = true;
        if (!relevant) problem = "REUSED_ITEM_OUTSIDE_QUESTION";
      }
      if (problem != null) issues.addObject().put("atomRef", requiredText(atom, "atomRef")).put("problem", problem).put("decision", "REJECT");
    }
    return issues;
  }

  /** Report out-of-range review citations without discarding independent atom verdicts. */
  public static ArrayNode scopedLiveV2ReviewIssues(
      OntologyRefinementInput.PreparedRead prepared, ObjectNode review) {
    ArrayNode issues = JSON.arrayNode();
    if (!"scoped-live-v2".equals(prepared.sourceMap().path("scopedReadingTask").path("protocolVersion").asText())) return issues;
    Map<String, ObjectNode> units = new LinkedHashMap<>();
    for (JsonNode n : prepared.input().path("codeUnits")) units.put(requiredText(scopedRow(n), "unitRef"), scopedRow(n));
    Map<String, ObjectNode> atoms = new LinkedHashMap<>();
    for (JsonNode atom : prepared.input().path("atoms")) atoms.put(atom.path("atomRef").asText(), scopedRow(atom));
    requiredObject(review, "atomicReviews").fields().forEachRemaining(entry -> {
      try { liveEvidence(entry.getValue().path("evidence"), units); }
      catch (IllegalArgumentException failure) {
        issues.addObject().put("atomRef", entry.getKey()).put("problem", "EVIDENCE_OUTSIDE_UNIT").put("decision", "REJECT");
        return;
      }
      ObjectNode atom = atoms.get(entry.getKey());
      if (atom == null) throw invalid("review atom outside proposal");
      JsonNode statement = atom.path("value").path("statement");
      String target = statement.path("targetRef").asText();
      if (target.isBlank() && "REUSE_EXISTING".equals(atom.path("value").path("mode").asText())) {
        String question = atom.path("questionRef").asText(), priorRef = atom.path("value").path("existingItemRef").asText();
        JsonNode chosen = null, prior = null;
        for (JsonNode q : prepared.input().path("questions")) if (question.equals(q.path("questionRef").asText())) chosen = q;
        for (JsonNode existing : prepared.input().path("acceptedRecords")) if (priorRef.equals(existing.path("itemRef").asText())) prior = existing;
        if (chosen != null && prior != null && chosen.path("targetRefs").size() == 1) {
          String only = chosen.path("targetRefs").get(0).asText();
          for (String field : List.of("recordRef", "targetRef", "subjectRef", "fromRef", "toRef"))
            if (only.equals(prior.path(field).asText())) target = only;
        }
      }
      if (!liveSupplementAuthorized(prepared.input(), prepared.sourceMap(), entry.getValue().path("evidence"),
          atom.path("questionRef").asText(), target, statement.path("operationRefs")))
        issues.addObject().put("atomRef", entry.getKey()).put("problem", "SUPPLEMENT_NOT_AUTHORIZED").put("decision", "REJECT");
    });
    return issues;
  }

  private static boolean liveSupplementAuthorized(ObjectNode input, ObjectNode map, JsonNode evidence, String question,
      String target, JsonNode operations) {
    JsonNode grants = map.path("supplementAuthorization");
    if (!grants.isArray()) return true; // Historical source maps have no per-question grant.
    for (JsonNode citation : evidence) {
      String unit = citation.path("unitRef").asText();
      boolean supplemental = false, permitted = false;
      for (JsonNode menu : map.path("supplementUnits"))
        for (JsonNode entry : menu.path("codeUnits"))
          if (unit.equals(entry.path("unitRef").asText())) supplemental = true;
      for (JsonNode grant : grants) {
        if (!unit.equals(grant.path("unitRef").asText())) continue;
        supplemental = true;
        if (!question.equals(grant.path("questionRef").asText()) || !containsText(grant.path("targetRefs"), target)) continue;
        JsonNode effectiveOperations = operations;
        if (!operations.isArray() || operations.isEmpty()) {
          effectiveOperations = null;
          for (JsonNode q : input.path("questions")) if (question.equals(q.path("questionRef").asText())) effectiveOperations = q.path("operationRefs");
          if (effectiveOperations == null || !effectiveOperations.isArray() || effectiveOperations.size() != 1) continue;
        }
        boolean operationsAllowed = true;
        for (JsonNode operation : effectiveOperations) if (!containsText(grant.path("operationRefs"), operation.asText())) operationsAllowed = false;
        if (operationsAllowed) permitted = true;
      }
      if (supplemental && !permitted) return false;
    }
    return true;
  }

  private static String typedScopedReviewPrompt(String name) {
    String path = "/prompts/evidence-ontology/scoped-live-v2/" + name;
    try (InputStream in = OntologyRefinementMaterial.class.getResourceAsStream(path)) {
      if (in == null) throw new IllegalStateException("LIVE_PROMPT_UNAVAILABLE:" + path);
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) { throw new IllegalStateException("LIVE_PROMPT_UNREADABLE:" + path, failure); }
  }

  private static int liveLine(ObjectNode row, String field) {
    JsonNode value = row.path(field);
    if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 1) throw invalid("invalid live line");
    return value.intValue();
  }

  private static void liveEvidence(JsonNode evidence, Map<String, ObjectNode> units) {
    for (JsonNode n : evidence) {
      ObjectNode row = scopedRow(n), unit = units.get(requiredText(row, "unitRef"));
      int first = liveLine(row, "startLine"), last = liveLine(row, "endLine");
      if (unit == null || first < liveLine(unit, "startLine") || last > liveLine(unit, "endLine") || last < first)
        throw invalid("live evidence outside code unit");
    }
  }

  private static String livePrompt(String name) {
    String path = "/prompts/evidence-ontology/scoped-live-v1/" + name;
    try (InputStream in = OntologyRefinementMaterial.class.getResourceAsStream(path)) {
      if (in == null) throw new IllegalStateException("LIVE_PROMPT_UNAVAILABLE:" + path);
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) { throw new IllegalStateException("LIVE_PROMPT_UNREADABLE:" + path, failure); }
  }

  /** Finite second-layer reading only. Authentication and dispatch remain with their existing owners. */
  public static OntologyRefinementInput.PreparedRead prepareScopedRelations(
      ObjectNode actualInput, ObjectNode sourceMap) {
    Objects.requireNonNull(sourceMap, "verified source map");
    requireExactFields(actualInput, Set.of("schemaVersion", "taskRef", "scopeRef", "objects", "evidence",
        "operations", "questions", "priorClaims"), "scoped material");
    if (!"ontology-scoped-relation-material-v1".equals(requiredText(actualInput, "schemaVersion")))
      throw invalid("unsupported scoped material");
    String task = requiredText(actualInput, "taskRef"), scope = requiredText(actualInput, "scopeRef");
    List<String> objects = scopedKeys(actualInput, "objects", "objectRef");
    List<String> sources = scopedKeys(actualInput, "evidence", "ref");
    List<String> operations = scopedKeys(actualInput, "operations", "ref");
    if (objects.isEmpty() || sources.isEmpty()) throw invalid("scoped objects and evidence required");
    for (JsonNode op : actualInput.path("operations")) {
      for (String ref : textArray(scopedRow(op), "objectRefs")) if (!objects.contains(ref)) throw invalid("operation object outside task");
      for (String ref : textArray(scopedRow(op), "sourceRefs")) if (!sources.contains(ref)) throw invalid("operation source outside task");
    }
    if (!actualInput.path("questions").isArray() || !actualInput.path("priorClaims").isArray())
      throw invalid("scoped questions and prior claims required");
    ObjectNode defs = JSON.objectNode();
    defs.set("objectRef", finiteEnum(objects)); defs.set("sourceRef", finiteEnum(sources));
    defs.set("operationRef", finiteEnum(operations));
    defs.set("evidence", closed("sourceRef", scopedDef("sourceRef"), "quote", string()));
    ObjectNode evidence = array(scopedDef("evidence"));
    ObjectNode facet = closed("localKey", string(), "operationRef", nullable(scopedDef("operationRef")),
        "text", string(), "evidence", evidence);
    defs.set("facet", facet);
    List<String> existingRelations = new ArrayList<>();
    for (JsonNode prior : actualInput.path("priorClaims"))
      if ("relations".equals(prior.path("category").asText())) existingRelations.add(requiredText(scopedRow(prior), "ref"));
    defs.set("existingRelationRef", finiteEnum(existingRelations));
    defs.set("direction", closed("fromRef", scopedDef("objectRef"), "toRef", scopedDef("objectRef")));
    defs.set("connection", closed("localKey", string(), "operationRef", nullable(scopedDef("operationRef")),
        "fromRef", scopedDef("objectRef"), "fromField", string(), "toRef", scopedDef("objectRef"), "toField", string(),
        "text", string(), "evidence", evidence));
    ObjectNode assessments = closedObject(), props = assessments.putObject("properties");
    ArrayNode required = assessments.putArray("required");
    for (String id : objects) addProperty(props, required, id,
        closed("identityExplanation", string(), "evidence", evidence, "remainingQuestions", array(string())));
    ObjectNode relation = closed("localKey", string(), "kind", enumeration(List.of("ASSOCIATION", "PART_WHOLE")),
        "fromRef", scopedDef("objectRef"), "toRef", scopedDef("objectRef"), "meaning", string(),
        "scopeRefs", array(constant(scope)), "evidence", evidence, "existingRelationRef", nullable(scopedDef("existingRelationRef")),
        "referenceDirection", nullable(scopedDef("direction")), "businessDirection", nullable(scopedDef("direction")),
        "connections", array(scopedDef("connection")), "conditions", array(scopedDef("facet")),
        "actions", array(scopedDef("facet")), "results", array(scopedDef("facet")));
    var cardinality = enumeration(List.of("ZERO_OR_ONE", "EXACTLY_ONE", "ZERO_OR_MANY", "ONE_OR_MANY", "UNKNOWN"));
    ObjectNode constraint = closed("localKey", string(), "relationLocalKey", string(),
        "cardinality", closed("from", cardinality, "to", cardinality),
        "exclusiveComposition", enumeration(List.of("NOT_ASSERTED", "EXCLUSIVE_AT_SAME_TIME", "UNKNOWN")),
        "scopeRefs", array(constant(scope)), "evidence", evidence, "limitations", array(string()));
    ObjectNode display = closed("targetObjectRef", scopedDef("objectRef"), "entryObjectRef", scopedDef("objectRef"),
        "mode", enumeration(List.of("RELATED_PANEL", "SEPARATE", "NEST")),
        "compositionRef", nullable(string()), "reason", string());
    ObjectNode issue = closed("existingClaimRef", nullable(string()), "localKey", nullable(string()),
        "facet", string(), "operationRef", nullable(scopedDef("operationRef")), "problem", string(),
        "evidence", evidence, "suggestedDisposition", enumeration(List.of("RETAIN", "CANDIDATE", "ISOLATE", "NEEDS_SOURCE")));
    ObjectNode schema = closed("schemaVersion", constant("ontology-scoped-relation-response-v1"),
        "taskRef", constant(task), "scopeRef", constant(scope), "objectAssessments", assessments,
        "relationClaims", array(relation), "constraintClaims", array(constraint),
        "displaySuggestions", array(display), "issues", array(issue));
    schema.put("$schema", "https://json-schema.org/draft/2020-12/schema"); schema.set("$defs", defs);
    String prompt = scopedPrompt("common.zh.txt") + "\n\n" + scopedPrompt("read.zh.txt")
        + "\n\n" + scopedPrompt("output.zh.txt");
    var request = new StructuredModelRequest(task, "ONTOLOGY_SCOPED_RELATION", prompt,
        CANONICAL.encodeCanonical(actualInput), CANONICAL.encodeCanonical(schema), MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request, actualInput, schema, sourceMap, request.presentedUtf8Bytes());
  }

  /** Closed-schema parsing. Source/semantic review is deliberately not implied by this result. */
  public static ObjectNode parseScopedRelations(OntologyRefinementInput.PreparedRead prepared, ImmutableBytes raw) {
    if (raw.size() > prepared.request().maxOutputBytes()) throw invalid("scoped response too large");
    JsonNode value = CANONICAL.parseStrictJson(raw);
    var errors = com.networknt.schema.SchemaRegistry.withDefaultDialect(
        com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(prepared.schema()).validate(value);
    if (!errors.isEmpty() || !(value instanceof ObjectNode result)) throw invalid("scoped response schema mismatch");
    Set<String> relationKeys = new LinkedHashSet<>();
    for (JsonNode relation : result.path("relationClaims")) {
      if (!relationKeys.add(requiredText(scopedRow(relation), "localKey"))) throw invalid("duplicate relation local key");
      for (String facet : List.of("connections", "conditions", "actions", "results"))
        scopedKeys((ObjectNode) relation, facet, "localKey");
    }
    scopedKeys(result, "constraintClaims", "localKey");
    for (JsonNode constraint : result.path("constraintClaims"))
      if (!relationKeys.contains(requiredText(scopedRow(constraint), "relationLocalKey"))) throw invalid("unknown constraint relation");
    Set<String> existing = new HashSet<>();
    for (JsonNode claim : prepared.input().path("priorClaims")) existing.add(requiredText(scopedRow(claim), "ref"));
    for (JsonNode issue : result.path("issues")) {
      boolean old = issue.path("existingClaimRef").isTextual(), local = issue.path("localKey").isTextual();
      if (old == local || old && !existing.contains(issue.path("existingClaimRef").asText())
          || local && !relationKeys.contains(issue.path("localKey").asText())) throw invalid("issue target outside task");
    }
    return result.deepCopy();
  }

  /** Atomic correction and review share the same fixed issue/source namespaces. No dispatch. */
  public static OntologyRefinementInput.PreparedRead prepareScopedAtomicCorrection(ObjectNode input, ObjectNode sourceMap) {
    return prepareScopedAtomic(input, sourceMap, false);
  }
  public static OntologyRefinementInput.PreparedRead prepareScopedAtomicReview(ObjectNode input, ObjectNode sourceMap) {
    return prepareScopedAtomic(input, sourceMap, true);
  }
  private static OntologyRefinementInput.PreparedRead prepareScopedAtomic(ObjectNode input, ObjectNode sourceMap, boolean review) {
    Objects.requireNonNull(sourceMap, "verified source map");
    Set<String> fields=new LinkedHashSet<>(Set.of("schemaVersion","sourceBasis","objects","issues","acceptedRecords","sourceUnits","codeUnits","protection"));
    if(review)fields.addAll(Set.of("actualProposal","proposalSha256","atoms"));
    requireExactFields(input,fields,"atomic material");
    if(review&&!OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(scopedRow(input.path("actualProposal"))).copyToByteArray()).equals(requiredText(input,"proposalSha256")))throw invalid("atomic proposal digest mismatch");
    if (!"scoped-atomic-correction-material-v1".equals(requiredText(input,"schemaVersion"))) throw invalid("atomic material version");
    List<String> objects=scopedKeys(input,"objects","objectRef"), issues=scopedKeys(input,"issues","issueRef"),
        units=scopedKeys(input,"codeUnits","unitRef"), records=scopedKeys(input,"acceptedRecords","itemRef");
    if(objects.isEmpty()||issues.isEmpty()||units.isEmpty()) throw invalid("empty atomic scope");
    ObjectNode defs=JSON.objectNode();
    defs.set("objectRef",finiteEnum(objects));defs.set("unitRef",finiteEnum(units));defs.set("recordRef",finiteEnum(records));
    List<String> relations=new ArrayList<>();for(JsonNode r:input.path("acceptedRecords"))
      if("ASSOCIATION".equals(r.path("kind").asText()))relations.add(requiredText(scopedRow(r),"itemRef"));
    defs.set("relationRef",finiteEnum(relations));
    defs.set("evidence",closed("unitRef",scopedDef("unitRef"),"startLine",JSON.objectNode().put("type","integer").put("minimum",1),
        "endLine",JSON.objectNode().put("type","integer").put("minimum",1)));
    ObjectNode schema;
    if(!review){
      ObjectNode item=JSON.objectNode(); item.putArray("anyOf")
          .add(closed("mode",constant("REUSE_EXISTING"),"existingItemRef",scopedDef("recordRef")))
          .add(closed("mode",constant("NEW_STATEMENT"),"kind",enumeration(List.of("BOUNDARY","CONDITION","ACTION","CONSTRAINT","LIMITATION")),
              "subjectRef",scopedDef("objectRef"),"ownerRelationRef",nullable(scopedDef("relationRef")),
              "boundaryDecision",nullable(enumeration(List.of("PART_WHOLE","INDEPENDENT_WITH_ASSOCIATIONS","ASSOCIATION_ONLY","UNRESOLVED"))),
              "relatedObjectRefs",array(scopedDef("objectRef")),"scope",string(),"text",string(),
              "operationUnitRef",nullable(scopedDef("unitRef")),"evidence",array(scopedDef("evidence"))));
      defs.set("item",item);defs.set("answer",closed("outcome",enumeration(List.of("ADD_OR_REUSE","INSUFFICIENT")),
          "items",array(scopedDef("item")),"missingEvidence",array(string())));
      schema=closed("schemaVersion",constant("scoped-atomic-correction-response-v1"),"issueAnswers",atomicFixedMap(issues,scopedDef("answer")));
    } else {
      List<String> atoms=scopedKeys(input,"atoms","atomRef");if(atoms.isEmpty())throw invalid("empty atomic review");
      defs.set("verdict",closed("decision",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"reason",string(),"evidence",array(scopedDef("evidence"))));
      schema=closed("schemaVersion",constant("scoped-atomic-review-response-v1"),
          "atomicReviews",atomicFixedMap(atoms,scopedDef("verdict")),"unansweredRequirements",atomicFixedMap(issues,array(closed("originalFragment",string(),"explanation",string()))));
    }
    schema.put("$schema","https://json-schema.org/draft/2020-12/schema");schema.set("$defs",defs);
    String prompt=atomicPrompt("common.zh.txt")+"\n\n"+atomicPrompt(review?"check.zh.txt":"correct.zh.txt")+"\n\n"+atomicPrompt("output.zh.txt");
    String task="atomic-"+(review?"review-":"correction-")+OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(input).copyToByteArray());
    var request=new StructuredModelRequest(task,review?"ONTOLOGY_ATOMIC_INDEPENDENT_REVIEW":"ONTOLOGY_ATOMIC_CORRECTION",prompt,
        CANONICAL.encodeCanonical(input),CANONICAL.encodeCanonical(schema),MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request,input,schema,sourceMap,request.presentedUtf8Bytes());
  }
  private static ObjectNode atomicFixedMap(List<String> keys,ObjectNode value) {
    ObjectNode result=closedObject(),p=result.putObject("properties");ArrayNode r=result.putArray("required");
    for(String key:keys)addProperty(p,r,key,value);return result;
  }
  public static ObjectNode parseScopedAtomic(OntologyRefinementInput.PreparedRead prepared,ImmutableBytes raw) {
    if(raw.size()>prepared.request().maxOutputBytes())throw invalid("atomic response too large");
    JsonNode value=CANONICAL.parseStrictJson(raw);
    var errors=com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12)
        .getSchema(prepared.schema()).validate(value);
    if(!errors.isEmpty()||!(value instanceof ObjectNode result))throw invalid("atomic response schema mismatch");
    return result.deepCopy();
  }
  private static String atomicPrompt(String name) {
    String path="/prompts/evidence-ontology/scoped-atomic-v1/"+name;
    try(InputStream in=OntologyRefinementMaterial.class.getResourceAsStream(path)){
      if(in==null)throw new IllegalStateException("ATOMIC_PROMPT_UNAVAILABLE:"+path);
      return new String(in.readAllBytes(),StandardCharsets.UTF_8);
    }catch(IOException e){throw new IllegalStateException("ATOMIC_PROMPT_UNREADABLE:"+path,e);}
  }

  private static ObjectNode scopedRow(JsonNode row) {
    if (!(row instanceof ObjectNode object)) throw invalid("scoped object required"); return object;
  }
  private static List<String> scopedKeys(ObjectNode input, String field, String key) {
    if (!input.path(field).isArray()) throw invalid("scoped array required: " + field);
    Set<String> values = new LinkedHashSet<>();
    for (JsonNode row : input.path(field)) if (!values.add(requiredText(scopedRow(row), key))) throw invalid("duplicate scoped key");
    return List.copyOf(values);
  }
  private static ObjectNode scopedDef(String key) { return JSON.objectNode().put("$ref", "#/$defs/" + key); }
  private static ObjectNode finiteEnum(List<String> values) {
    ObjectNode result = string(); ArrayNode allowed = result.putArray("enum"); values.forEach(allowed::add); return result;
  }
  private static String scopedPrompt(String name) {
    String path = "/prompts/evidence-ontology/scoped-relations-v1/" + name;
    try (InputStream in = OntologyRefinementMaterial.class.getResourceAsStream(path)) {
      if (in == null) throw new IllegalStateException("SCOPED_PROMPT_UNAVAILABLE:" + path);
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) { throw new IllegalStateException("SCOPED_PROMPT_UNREADABLE:" + path, failure); }
  }

  /** Structural composition only; callers must first verify replacement schemas and source units. */
  static ArrayNode normalizeConnectionEdits(ArrayNode original, ArrayNode signedSlots, ArrayNode edits) {
    Objects.requireNonNull(original); Objects.requireNonNull(signedSlots); Objects.requireNonNull(edits);
    Map<Integer, JsonNode> replacements = new LinkedHashMap<>();
    Set<Integer> signed = new LinkedHashSet<>();
    int previous = -1;
    for (JsonNode value : signedSlots) {
      if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() <= previous
          || value.intValue() >= original.size()) throw invalid("invalid signed connection slot");
      previous = value.intValue();
      signed.add(previous);
    }
    for (JsonNode value : edits) {
      if (!(value instanceof ObjectNode edit)) throw invalid("invalid connection edit");
      requireExactFields(edit, Set.of("originalIndex", "replacement"), "connection edit");
      JsonNode index = edit.get("originalIndex"), replacement = edit.get("replacement");
      if (index == null || !index.isIntegralNumber() || !index.canConvertToInt()
          || !signed.contains(index.intValue()) || replacements.containsKey(index.intValue())
          || replacement == null || !(replacement.isNull() || replacement.isObject()))
        throw invalid("invalid connection edit slot");
      replacements.put(index.intValue(), replacement.deepCopy());
    }
    if (!replacements.keySet().equals(signed)) throw invalid("connection edits do not cover signed slots");
    ArrayNode result = JSON.arrayNode();
    for (int index = 0; index < original.size(); index++) {
      JsonNode replacement = replacements.get(index);
      if (replacement == null) result.add(original.get(index).deepCopy());
      else if (!replacement.isNull()) result.add(replacement.deepCopy());
    }
    return result;
  }

  /**
   * Prepares a typed task whose owning frozen-material boundary has already supplied its exact
   * source recipe. This method does not use {@code source} as a live or implicit lookup path.
   */
  public static OntologyRefinementInput.PreparedRead prepare(
      OntologyRefinementInput input,
      OntologyRefinementInput.Task task,
      OntologySourceSupport source) {
    Objects.requireNonNull(input, "refinement input");
    Objects.requireNonNull(task, "refinement task");
    Objects.requireNonNull(source, "frozen source support");
    ObjectNode taskWire = task.task();
    for (String taskRef : textArray(taskWire, "scopeTaskRefs")) {
      if (!input.scope().taskRefs().contains(taskRef)) {
        throw invalid("task scope is outside its frozen refinement input");
      }
    }
    if (!task.hasVerifiedSourceRecipe()) {
      throw new IllegalStateException("REFINEMENT_VERIFIED_SOURCE_RECIPE_UNAVAILABLE");
    }
    return prepareActual(task.verifiedActualInput(), task.verifiedSourceMap(), task);
  }

  /**
   * Public formal-assembler seam for already verified material. It performs no file access or
   * source-byte verification; that remains the caller's frozen Reader responsibility.
   */
  public static OntologyRefinementInput.PreparedRead prepareActual(
      ObjectNode actualInput, ObjectNode sourceMap, OntologyRefinementInput.Task task) {
    Objects.requireNonNull(task, "refinement task");
    return prepare(actualInput, sourceMap, task.task(), false);
  }

  /** Prepares a finite v3 PATCH from a frozen recipe; authorization remains with the caller. */
  public static OntologyRefinementInput.PreparedRead prepareActualPatchV3(
      ObjectNode actualInput, ObjectNode sourceMap, OntologyRefinementInput.Task task,
      OntologyRecordCorrectionLoop.VerifiedByTargetOriginal verifiedOriginal) {
    Objects.requireNonNull(actualInput); Objects.requireNonNull(sourceMap); Objects.requireNonNull(task);
    Objects.requireNonNull(verifiedOriginal).requireRecipe(task.task(), actualInput, sourceMap);
    return prepareProtectedPatch(actualInput, sourceMap, task, "ontology-refinement-material-v3",
        "ontology-refinement-response-v3", protectedOriginalPatchPrompt(), null);
  }

  /**
   * Assembles the current-policy request against supplied frozen text. This verifies the physical
   * source recipe and structural bindings, never current-view, history, quota or dispatch authority.
   */
  public static OntologyRefinementInput.PreparedRead prepareCurrentPatchV4(
      CurrentPolicy policy, VerifiedSourceTextSet frozenSources) {
    Objects.requireNonNull(policy, "current correction policy");
    Objects.requireNonNull(frozenSources, "frozen source texts");
    var recipe = policy.nextRecipe();
    ObjectNode task = recipe.taskTemplate();
    ObjectNode actual = recipe.actualInput();
    ObjectNode sourceMap = recipe.sourceMap();
    verifyProtectedPatchV3SourceRecipe(actual, sourceMap, task, frozenSources);
    if (recipe.round() != requiredPositiveInteger(task, "round")
        || !policy.sourceBasisKey().equals(requiredText(sourceMap, "sourceKey"))) {
      throw invalid("current PATCH recipe round or source basis differs");
    }
    return prepareProtectedPatch(actual, sourceMap, new OntologyRefinementInput.Task(task),
        "ontology-refinement-material-v4", "ontology-refinement-response-v4", currentRecordPatchPrompt(), policy);
  }

  private static OntologyRefinementInput.PreparedRead prepareProtectedPatch(
      ObjectNode actualInput, ObjectNode sourceMap, OntologyRefinementInput.Task task,
      String materialVersion, String responseVersion, String systemInstructions,
      CurrentPolicy currentPolicy) {
    ObjectNode taskWire = task.task();
    JsonNode indices = taskWire.remove("editableConnectionIndices");
    if (!(indices instanceof ArrayNode slots)) throw invalid("PATCH connection slots required");
    int previous = -1;
    for (JsonNode item : slots) {
      if (!item.isIntegralNumber() || !item.canConvertToInt() || item.intValue() <= previous)
        throw invalid("PATCH connection slots must be sorted and unique");
      previous = item.intValue();
    }
    boolean fast = taskWire.path("modelConfiguration").path("fastMode").asBoolean(false);
    TaskSpec spec = TaskSpec.parse(taskWire, fast, true);
    if (!"PATCH".equals(spec.kind()) || !"links".equals(spec.patch().targetKind())
        || spec.patch().allowedFields().contains("connections") != !slots.isEmpty())
      throw invalid("protected link PATCH required");
    SelectedMaterial selected = selectMaterial(actualInput, sourceMap, spec);
    ObjectNode input = presentedInput(spec, selected, projectBlocks(selected.actualInput(), selected.sourceMap()));
    input.put("schemaVersion", materialVersion);
    ((ObjectNode) input.path("patch")).set("editableConnectionIndices", slots.deepCopy());
    ArrayNode currentObjectReferences = null;
    if (currentPolicy != null) {
      var origin = currentPolicy.originAnchor();
      input.putObject("originAnchor").put("stableIdentity", origin.stableIdentity())
          .put("originalTaskKey", origin.originalTaskKey())
          .put("originalPreimageSha256", origin.originalPreimageSha256());
      strings(((ObjectNode) input.path("patch")).putArray("lockedFields"), currentPolicy.permissions().lockedFields());
      currentObjectReferences = appendCurrentObjectCandidates(input, currentPolicy);
    }
    List<String> objects = new ArrayList<>();
    List<String> candidateKeys = new ArrayList<>();
    for (JsonNode candidate : input.withArray("candidates")) {
      candidateKeys.add(candidate.path("key").asText());
      if ("objects".equals(candidate.path("category").asText())) objects.add(candidate.path("key").asText());
      ((ObjectNode) candidate).remove("shortKey");
    }
    if (objects.isEmpty() && spec.patch().allowedFields().stream().anyMatch(
        field -> Set.of("from", "to", "referenceDirection", "businessDirection", "connections").contains(field)))
      throw invalid("PATCH object endpoints unavailable");
    ObjectNode root = closedObject(), properties = root.putObject("properties");
    ArrayNode required = root.putArray("required");
    addProperty(properties, required, "schemaVersion", constant(responseVersion));
    addProperty(properties, required, "taskKey", constant(spec.taskKey()));
    ObjectNode patch = closedObject(), patchProps = patch.putObject("properties");
    ArrayNode patchRequired = patch.putArray("required");
    addProperty(patchProps, patchRequired, "support", array(supportSchema(spec.sourceKeys())));
    ObjectNode changes = closedObject(), changeProps = changes.putObject("properties");
    ArrayNode changeRequired = changes.putArray("required");
    for (String field : spec.patch().allowedFields()) {
      ObjectNode fieldSchema;
      if ("connections".equals(field)) continue;
      if ("from".equals(field) || "to".equals(field)) fieldSchema = issuedObjectReference(objects, false);
      else if ("referenceDirection".equals(field) || "businessDirection".equals(field))
        fieldSchema = nullable(closed("fromRef", issuedObjectReference(objects, false), "toRef", issuedObjectReference(objects, false)));
      else fieldSchema = patchFieldSchema(field, spec.sourceKeys(), candidateKeys);
      addProperty(changeProps, changeRequired, field, fieldSchema);
    }
    addProperty(patchProps, patchRequired, "changes", changes);
    if (!slots.isEmpty()) {
      ObjectNode number = JSON.objectNode().put("type", "integer");
      ArrayNode signed = number.putArray("enum"); slots.forEach(signed::add);
      ObjectNode connection = closed("holderRef", issuedObjectReference(objects, false), "holderField", string(),
          "targetRef", issuedObjectReference(objects, false), "targetIdentityField", string(),
          "support", array(supportSchema(spec.sourceKeys())));
      ObjectNode edits = array(closed("originalIndex", number, "replacement", nullable(connection)));
      edits.put("minItems", slots.size()); edits.put("maxItems", slots.size());
      addProperty(patchProps, patchRequired, "connectionEdits", edits);
    }
    addProperty(properties, required, "patch", patch);
    addProperty(properties, required, "readRequests", array(readRequestSchema(spec.sourceKeys(), candidateKeys)));
    addProperty(properties, required, "issues", array(issueSchema(spec.sourceKeys(), candidateKeys)));
    constrainSourceUnitSupport(root);
    ObjectNode executionSourceMap = selected.sourceMap().deepCopy();
    executionSourceMap.set("refinementTask", task.task());
    if (currentObjectReferences != null) executionSourceMap.set("currentObjectCandidates", currentObjectReferences);
    StructuredModelRequest request = new StructuredModelRequest(spec.taskKey(), "PATCH", systemInstructions,
        CANONICAL.encodeCanonical(input), CANONICAL.encodeCanonical(root), MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request, input, root, executionSourceMap, request.presentedUtf8Bytes());
  }

  private static ArrayNode appendCurrentObjectCandidates(ObjectNode input, CurrentPolicy policy) {
    ArrayNode candidates = input.withArray("candidates");
    Set<String> keys = new HashSet<>();
    for (JsonNode candidate : candidates) keys.add(requiredText(requiredObject(candidate, "presented candidate"), "key"));
    var reference = policy.currentBaseline().viewBefore().checkpoint();
    if (!(reference.address() instanceof AnalysisStepModuleAddress address)) {
      throw invalid("current object view checkpoint must be an analysis module");
    }
    ObjectNode checkpoint = JSON.objectNode();
    checkpoint.putObject("address").put("runId", address.runId().value())
        .put("analysisStepKey", address.analysisStepKey().wireValue())
        .put("moduleNumber", address.moduleNumber()).put("moduleKey", address.moduleKey());
    checkpoint.put("moduleArtifactRoot", reference.moduleArtifactRoot().value())
        .put("moduleReceiptId", reference.moduleReceiptId().value())
        .put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
    ArrayNode mappings = JSON.arrayNode();
    for (var object : policy.permissions().currentObjectCandidates()) {
      if (!keys.add(object.key())) throw invalid("current object candidate collides with a target key");
      ObjectNode candidate = candidates.addObject().put("category", "objects").put("key", object.key());
      candidate.set("record", object.record());
      ObjectNode facet = candidate.putArray("sourceFacets").addObject()
          .put("sourceKind", "CURRENT_VIEW_RECORD_V1").put("category", "objects")
          .put("recordId", object.key()).put("recordSha256", object.recordSha256());
      facet.set("checkpoint", checkpoint.deepCopy());
      ObjectNode mapping = mappings.addObject().put("key", object.key()).put("recordSha256", object.recordSha256());
      mapping.set("sourceFacets", candidate.path("sourceFacets").deepCopy());
    }
    return mappings;
  }

  /** Prepares the fixed-target V2 BUILD contract from an already verified source recipe. */
  public static OntologyRefinementInput.PreparedRead prepareActualV2(
      ObjectNode actualInput, ObjectNode sourceMap, OntologyRefinementInput.Task task) {
    return prepareCanonicalCatalogReading(actualInput, sourceMap, task, false);
  }

  /** Prepares the V3 object-reference contract from the same verified material as V2. */
  public static OntologyRefinementInput.PreparedRead prepareActualV3(
      ObjectNode actualInput, ObjectNode sourceMap, OntologyRefinementInput.Task task) {
    boolean scopedFast = task.task().path("modelConfiguration").path("fastMode").asBoolean(false);
    OntologyRefinementInput.PreparedRead v2 =
        prepareCanonicalCatalogReading(actualInput, sourceMap, task, scopedFast);
    ObjectNode input = v2.input();
    input.put("schemaVersion", "ontology-refinement-material-v3");
    List<String> objectKeys = new ArrayList<>();
    List<String> targetKeys = new ArrayList<>();
    for (JsonNode value : input.withArray("candidates")) {
      ObjectNode candidate = (ObjectNode) value;
      String category = candidate.path("category").asText();
      if ("objects".equals(category)) objectKeys.add(candidate.path("key").asText());
      if ("objects".equals(category) || "actions".equals(category))
        targetKeys.add(candidate.path("key").asText());
      candidate.remove("shortKey");
    }
    ObjectNode schema = v2.schema();
    constrainSourceUnitSupport(schema);
    ((ObjectNode) schema.path("properties")).set(
        "schemaVersion", constant("ontology-refinement-response-v3"));
    JsonNode slots = input.path("targetSlots");
    if (slots.isObject()) {
      slots.fields().forEachRemaining(entry -> {
        JsonNode kinds = entry.getValue().path("requestedKinds");
        boolean permitsLocal = containsText(kinds, "objects");
        boolean permitsLocalTarget = permitsLocal || containsText(kinds, "actions");
        JsonNode records = schema.path("properties").path("byTarget").path("properties")
            .path(entry.getKey()).path("properties").path("records").path("properties");
        records.elements().forEachRemaining(value ->
            constrainIssuedObjectReferences(value, objectKeys, targetKeys, permitsLocal, permitsLocalTarget));
      });
    } else {
      boolean permitsLocal = containsText(input.path("recordKinds"), "objects");
      boolean permitsLocalTarget = permitsLocal || containsText(input.path("recordKinds"), "actions");
      for (JsonNode kind : input.path("recordKinds")) {
        constrainIssuedObjectReferences(
            schema.path("properties").path(kind.asText()), objectKeys, targetKeys,
            permitsLocal, permitsLocalTarget);
      }
    }
    StructuredModelRequest request = new StructuredModelRequest(
        task.task().path("taskKey").asText(), task.task().path("kind").asText(),
        sourceUnitBuildPrompt(), CANONICAL.encodeCanonical(input), CANONICAL.encodeCanonical(schema),
        v2.request().maxOutputBytes());
    return new OntologyRefinementInput.PreparedRead(
        request, input, schema, v2.sourceMap(), request.presentedUtf8Bytes());
  }

  private static void constrainSourceUnitSupport(JsonNode schema) {
    if (schema instanceof ObjectNode node) {
      if (node.path("properties") instanceof ObjectNode fields
          && fields.has("sourceKey") && fields.has("quote")) {
        fields.remove("quote");
        ArrayNode required = (ArrayNode) node.path("required");
        for (int index = required.size() - 1; index >= 0; index--) {
          if ("quote".equals(required.get(index).asText())) required.remove(index);
        }
      }
      node.elements().forEachRemaining(OntologyRefinementMaterial::constrainSourceUnitSupport);
    } else if (schema instanceof ArrayNode array) {
      array.elements().forEachRemaining(OntologyRefinementMaterial::constrainSourceUnitSupport);
    }
  }

  private static boolean containsText(JsonNode values, String expected) {
    for (JsonNode value : values) if (expected.equals(value.asText())) return true;
    return false;
  }

  private static void constrainIssuedObjectReferences(
      JsonNode schema, List<String> objectKeys, List<String> targetKeys,
      boolean permitsLocal, boolean permitsLocalTarget) {
    if (!(schema instanceof ObjectNode node)) return;
    if (node.path("properties") instanceof ObjectNode fields) {
      if (fields.has("documentRef") && fields.has("identity")) {
        fields.set("key", localObjectKey());
        fields.set("documentRef", nullable(issuedObjectReference(objectKeys, permitsLocal)));
      }
      if (fields.has("from") && fields.has("to") && fields.has("fields")) {
        fields.set("from", issuedObjectReference(objectKeys, permitsLocal));
        fields.set("to", issuedObjectReference(objectKeys, permitsLocal));
      }
      if (fields.has("holderRef") && fields.has("targetRef")) {
        fields.set("holderRef", issuedObjectReference(objectKeys, permitsLocal));
        fields.set("targetRef", issuedObjectReference(objectKeys, permitsLocal));
      }
      if (fields.has("fromRef") && fields.has("toRef")) {
        fields.set("fromRef", issuedObjectReference(objectKeys, permitsLocal));
        fields.set("toRef", issuedObjectReference(objectKeys, permitsLocal));
      }
      if (fields.path("owners") instanceof ObjectNode owners
          && "array".equals(owners.path("type").asText()))
        owners.set("items", issuedObjectReference(objectKeys, permitsLocal));
      if (fields.path("targets") instanceof ObjectNode targets
          && "array".equals(targets.path("type").asText()))
        targets.set("items", issuedObjectReference(targetKeys, permitsLocalTarget));
      fields.elements().forEachRemaining(child ->
          constrainIssuedObjectReferences(child, objectKeys, targetKeys, permitsLocal, permitsLocalTarget));
    }
    if (node.has("items"))
      constrainIssuedObjectReferences(node.path("items"), objectKeys, targetKeys, permitsLocal, permitsLocalTarget);
    for (String branch : List.of("anyOf", "oneOf"))
      for (JsonNode child : node.path(branch))
        constrainIssuedObjectReferences(child, objectKeys, targetKeys, permitsLocal, permitsLocalTarget);
  }

  private static ObjectNode localObjectKey() {
    return string().put("pattern", "^local:[^\\s]+$");
  }

  private static ObjectNode issuedObjectReference(List<String> objectKeys, boolean permitsLocal) {
    ObjectNode issued = string();
    ArrayNode allowed = issued.putArray("enum");
    objectKeys.forEach(allowed::add);
    if (!permitsLocal) return issued;
    ObjectNode either = JSON.objectNode();
    either.putArray("anyOf").add(issued).add(localObjectKey());
    return either;
  }

  private static String sourceUnitBuildPrompt() {
    String resource = "/prompts/evidence-ontology/refinement-v3/build.zh.txt";
    try (InputStream input = OntologyRefinementMaterial.class.getResourceAsStream(resource)) {
      if (input == null)
        throw new IllegalStateException("REFINEMENT_PROMPT_RESOURCE_UNAVAILABLE: " + resource);
      return new String(input.readAllBytes(), StandardCharsets.UTF_8).strip();
    } catch (IOException failure) {
      throw new IllegalStateException("REFINEMENT_PROMPT_RESOURCE_UNREADABLE: " + resource, failure);
    }
  }

  private static String protectedOriginalPatchPrompt() {
    String resource = "/prompts/evidence-ontology/refinement-v3/patch.zh.txt";
    try (InputStream input = OntologyRefinementMaterial.class.getResourceAsStream(resource)) {
      if (input == null) throw new IllegalStateException("REFINEMENT_PROMPT_RESOURCE_UNAVAILABLE: " + resource);
      return new String(input.readAllBytes(), StandardCharsets.UTF_8).strip();
    } catch (IOException failure) {
      throw new IllegalStateException("REFINEMENT_PROMPT_RESOURCE_UNREADABLE: " + resource, failure);
    }
  }

  private static String currentRecordPatchPrompt() {
    String resource = "/prompts/evidence-ontology/refinement-v4/patch.zh.txt";
    try (InputStream input = OntologyRefinementMaterial.class.getResourceAsStream(resource)) {
      if (input == null) throw new IllegalStateException("REFINEMENT_PROMPT_RESOURCE_UNAVAILABLE: " + resource);
      return new String(input.readAllBytes(), StandardCharsets.UTF_8).strip();
    } catch (IOException failure) {
      throw new IllegalStateException("REFINEMENT_PROMPT_RESOURCE_UNREADABLE: " + resource, failure);
    }
  }

  /** Prepares V2 with the existing explicitly scoped fast configuration boundary. */
  public static OntologyRefinementInput.PreparedRead prepareScopedFastV2(
      ObjectNode actualInput, ObjectNode sourceMap, OntologyRefinementInput.Task task) {
    return prepareCanonicalCatalogReading(actualInput, sourceMap, task, true);
  }

  private static OntologyRefinementInput.PreparedRead prepareCanonicalCatalogReading(
      ObjectNode actualInput,
      ObjectNode sourceMap,
      OntologyRefinementInput.Task task,
      boolean scopedFast) {
    Objects.requireNonNull(actualInput, "actual input");
    Objects.requireNonNull(sourceMap, "source map");
    Objects.requireNonNull(task, "refinement task");
    JsonNode encoding = sourceMap.get("schemaEncoding");
    if (encoding != null
        && (!scopedFast || !encoding.isTextual()
            || !SHARED_ENUM_SCHEMA_ENCODING.equals(encoding.textValue()))) {
      throw invalid("unsupported refinement schema encoding");
    }
    ObjectNode taskWire = task.task();
    TaskSpec specification = TaskSpec.parse(taskWire, scopedFast);
    if (!"BUILD".equals(specification.kind())) throw invalid("V2 requires a BUILD task");
    ObjectNode slots =
        actualInput.has("targetSlots") ? requiredObject(actualInput, "targetSlots") : null;
    if (slots != null && slots.isEmpty()) throw invalid("targetSlots must not be empty");
    SelectedMaterial selected = selectMaterial(actualInput, sourceMap, specification);
    ObjectNode input =
        presentedInput(
            specification, selected, projectBlocks(selected.actualInput(), selected.sourceMap()));
    input.put("schemaVersion", "ontology-refinement-material-v2");
    if (slots != null) {
      ObjectNode presentedSlots = JSON.objectNode();
      slots
          .fields()
          .forEachRemaining(
              entry -> {
                ObjectNode publicSlot = requiredObject(entry.getValue(), "target slot").deepCopy();
                publicSlot.remove("targetRef");
                presentedSlots.set(entry.getKey(), publicSlot);
              });
      input.set("targetSlots", presentedSlots);
    }
    ObjectNode schema = canonicalCatalogResponseSchema(specification, slots);
    if (encoding != null) shareRepeatedStringEnums(schema);
    StructuredModelRequest request =
        new StructuredModelRequest(
            specification.taskKey(),
            specification.kind(),
            canonicalCatalogInstructions(),
            CANONICAL.encodeCanonical(input),
            CANONICAL.encodeCanonical(schema),
            MAX_OUTPUT_BYTES);
    ObjectNode executionSourceMap = selected.sourceMap().deepCopy();
    if (slots != null) executionSourceMap.set("targetSlots", slots.deepCopy());
    executionSourceMap.set("refinementTask", taskWire.deepCopy());
    return new OntologyRefinementInput.PreparedRead(
        request, input, schema, executionSourceMap, request.presentedUtf8Bytes());
  }

  /** Interns identical finite string schemas only after the full V2 schema has been built. */
  private static void shareRepeatedStringEnums(ObjectNode schema) {
    Map<String, Integer> counts = new LinkedHashMap<>();
    Map<String, ObjectNode> values = new LinkedHashMap<>();
    collectStringEnums(schema, counts, values);
    List<String> repeated = new ArrayList<>();
    counts.forEach((key, count) -> { if (count > 1) repeated.add(key); });
    Collections.sort(repeated);
    if (repeated.isEmpty()) return;
    Map<String, String> names = new LinkedHashMap<>();
    ObjectNode definitions = JSON.objectNode();
    for (int index = 0; index < repeated.size(); index++) {
      String key = repeated.get(index), name = "e" + (index + 1);
      names.put(key, name);
      definitions.set(name, values.get(key).deepCopy());
    }
    replaceStringEnums(schema, names);
    schema.set("$defs", definitions);
  }

  private static String stringEnumKey(JsonNode value) {
    if (!(value instanceof ObjectNode object) || object.size() != 2
        || !"string".equals(object.path("type").asText())
        || !(object.get("enum") instanceof ArrayNode allowed)) return null;
    for (JsonNode item : allowed) if (!item.isTextual()) return null;
    return new String(CANONICAL.encodeCanonical(object).copyToByteArray(), StandardCharsets.UTF_8);
  }

  private static void collectStringEnums(
      JsonNode node, Map<String, Integer> counts, Map<String, ObjectNode> values) {
    String key = stringEnumKey(node);
    if (key != null) {
      counts.merge(key, 1, Integer::sum);
      values.putIfAbsent(key, (ObjectNode) node);
      return;
    }
    if (node instanceof ObjectNode object)
      object.elements().forEachRemaining(child -> collectStringEnums(child, counts, values));
    else if (node instanceof ArrayNode array)
      array.elements().forEachRemaining(child -> collectStringEnums(child, counts, values));
  }

  private static JsonNode replaceStringEnums(JsonNode node, Map<String, String> names) {
    String key = stringEnumKey(node);
    if (key != null && names.containsKey(key))
      return JSON.objectNode().put("$ref", "#/$defs/" + names.get(key));
    if (node instanceof ObjectNode object) {
      List<String> fields = new ArrayList<>();
      object.fieldNames().forEachRemaining(fields::add);
      for (String field : fields) object.set(field, replaceStringEnums(object.get(field), names));
    } else if (node instanceof ArrayNode array) {
      for (int index = 0; index < array.size(); index++)
        array.set(index, replaceStringEnums(array.get(index), names));
    }
    return node;
  }

  private static ObjectNode canonicalCatalogResponseSchema(TaskSpec task, ObjectNode slots) {
    ObjectNode root = closedObject();
    ObjectNode properties = root.putObject("properties");
    ArrayNode required = root.putArray("required");
    addProperty(properties, required, "schemaVersion", constant("ontology-refinement-response-v2"));
    addProperty(properties, required, "taskKey", constant(task.taskKey()));
    if (slots == null) {
      for (String kind : task.recordKinds()) {
        ObjectNode record = recordSchema(kind, task.sourceKeys(), task.candidateKeys(), true);
        addBusinessOwnershipAndRelationFields(record);
        addProperty(properties, required, kind, array(record));
      }
      addProperty(
          properties,
          required,
          "readRequests",
          array(readRequestSchema(task.sourceKeys(), task.candidateKeys())));
      addProperty(
          properties,
          required,
          "issues",
          array(issueSchema(task.sourceKeys(), task.candidateKeys())));
      return root;
    }
    ObjectNode targets = closedObject();
    ObjectNode targetProperties = targets.putObject("properties");
    ArrayNode targetRequired = targets.putArray("required");
    slots
        .fields()
        .forEachRemaining(
            entry -> {
              if (entry.getKey().isBlank()) throw invalid("slot key must be nonblank");
              ObjectNode slot = requiredObject(entry.getValue(), "target slot");
              Set<String> fields = new HashSet<>();
              slot.fieldNames().forEachRemaining(fields::add);
              if (!fields.equals(Set.of("targetRef", "facet", "requestedKinds", "sourceRoles")))
                throw invalid("target slot fields are invalid");
              requiredObject(slot, "targetRef");
              requiredObject(slot, "facet");
              List<String> kinds = textArray(slot, "requestedKinds");
              if (kinds.isEmpty() || !task.recordKinds().containsAll(kinds))
                throw invalid("slot kinds are invalid");
              ObjectNode roles = requiredObject(slot, "sourceRoles");
              Set<String> roleFields = new HashSet<>();
              roles.fieldNames().forEachRemaining(roleFields::add);
              if (!roleFields.equals(Set.of("readableSourceKeys", "supportSourceKeys", "byRole")))
                throw invalid("slot source roles are invalid");
              List<String> readable = textArray(roles, "readableSourceKeys");
              List<String> support = textArray(roles, "supportSourceKeys");
              if (!task.sourceKeys().containsAll(readable) || !readable.containsAll(support))
                throw invalid("slot source keys are outside the reading menu");
              ObjectNode byRole = requiredObject(roles, "byRole");
              byRole
                  .fields()
                  .forEachRemaining(
                      role -> {
                        if (role.getKey().isBlank() || !(role.getValue() instanceof ArrayNode))
                          throw invalid("slot source role is invalid");
                        if (!readable.containsAll(textArray(byRole, role.getKey())))
                          throw invalid("slot role source keys are outside the reading menu");
                      });
              ObjectNode records = closedObject();
              ObjectNode recordProperties = records.putObject("properties");
              ArrayNode recordRequired = records.putArray("required");
              for (String kind : kinds) {
                ObjectNode record = recordSchema(kind, support, task.candidateKeys(), true);
                addBusinessOwnershipAndRelationFields(record);
                addProperty(recordProperties, recordRequired, kind, array(record));
              }
              addProperty(
                  targetProperties,
                  targetRequired,
                  entry.getKey(),
                  closed(
                      "status",
                      enumeration(List.of("PROPOSED", "NO_SUPPORTED_ADDITION")),
                      "records",
                      records));
            });
    addProperty(properties, required, "byTarget", targets);
    addProperty(
        properties,
        required,
        "readRequests",
        array(readRequestSchema(task.sourceKeys(), task.candidateKeys())));
    addProperty(
        properties,
        required,
        "issues",
        array(issueSchema(task.sourceKeys(), task.candidateKeys())));
    return root;
  }

  private static void addBusinessOwnershipAndRelationFields(ObjectNode schema) {
    JsonNode properties = schema.path("properties");
    if (properties instanceof ObjectNode fields) {
      if (fields.has("sourceKey") && fields.has("quote")) {
        ObjectNode key = (ObjectNode) fields.path("sourceKey");
        if (!key.has("enum")) key.putArray("enum");
      }
      if (fields.has("when") && fields.has("meaning") && fields.has("support")) {
        addProperty(fields, (ArrayNode) schema.path("required"), "kind", string());
        addProperty(
            fields,
            (ArrayNode) schema.path("required"),
            "operationScope",
            enumeration(
                List.of(
                    "RELATION_ESTABLISHMENT",
                    "PAGE_SELECTION",
                    "SAVE_PERMISSION",
                    "ACTION_TRIGGER",
                    "RESULT_WRITEBACK",
                    "UNRESOLVED")));
      }
      if (fields.has("identity") && fields.has("properties") && fields.has("relationships")) {
        addProperty(
            fields,
            (ArrayNode) schema.path("required"),
            "kind",
            enumeration(List.of("DOCUMENT", "DETAIL_LINE")));
        addProperty(fields, (ArrayNode) schema.path("required"), "documentRef", nullable(string()));
      }
      if (fields.has("from") && fields.has("to") && fields.has("fields")) {
        addProperty(
            fields,
            (ArrayNode) schema.path("required"),
            "referenceDirection",
            nullable(closed("fromRef", string(), "toRef", string())));
        addProperty(
            fields,
            (ArrayNode) schema.path("required"),
            "businessDirection",
            nullable(closed("fromRef", string(), "toRef", string())));
        // Use the same citation allowlist as the containing relation.
        JsonNode support = fields.path("support").path("items").deepCopy();
        addProperty(
            fields,
            (ArrayNode) schema.path("required"),
            "connections",
            array(
                closed(
                    "holderRef",
                    string(),
                    "holderField",
                    string(),
                    "targetRef",
                    string(),
                    "targetIdentityField",
                    string(),
                    "support",
                    array(support))));
      }
      List<JsonNode> children = new ArrayList<>();
      fields.elements().forEachRemaining(children::add);
      for (JsonNode child : children)
        if (child instanceof ObjectNode object) addBusinessOwnershipAndRelationFields(object);
    }
    if (schema.path("items") instanceof ObjectNode item) addBusinessOwnershipAndRelationFields(item);
  }

  private static ObjectNode nullable(ObjectNode schema) {
    ObjectNode result = JSON.objectNode();
    result.putArray("anyOf").add(schema).add(JSON.objectNode().put("type", "null"));
    return result;
  }

  private static String canonicalCatalogInstructions() {
    return canonicalCatalogPrompt("common.zh.txt")
        + "\n\n"
        + canonicalCatalogPrompt("build.zh.txt")
        + "\n\n"
        + canonicalCatalogPrompt("output.zh.txt");
  }

  private static String canonicalCatalogPrompt(String name) {
    String resource = "/prompts/evidence-ontology/refinement-v2/" + name;
    try (InputStream input = OntologyRefinementMaterial.class.getResourceAsStream(resource)) {
      if (input == null)
        throw new IllegalStateException("REFINEMENT_PROMPT_RESOURCE_UNAVAILABLE: " + resource);
      return new String(input.readAllBytes(), StandardCharsets.UTF_8).strip();
    } catch (IOException failure) {
      throw new IllegalStateException(
          "REFINEMENT_PROMPT_RESOURCE_UNREADABLE: " + resource, failure);
    }
  }

  /** Explicit fast route reserved for verified scoped-v4 material. */
  public static OntologyRefinementInput.PreparedRead prepareScopedFast(
      ObjectNode actualInput, ObjectNode sourceMap, OntologyRefinementInput.Task task) {
    Objects.requireNonNull(task, "refinement task");
    return prepare(actualInput, sourceMap, task.task(), true);
  }

  /**
   * Verifies one private plan recipe against the exact documents reopened from its frozen source
   * basis. This is intentionally a preflight-only check: it does not construct provider input or
   * treat the recipe's paths, digests, or body text as proof by themselves.
   */
  public static void verifyFrozenSourceRecipe(
      ObjectNode actualInput,
      ObjectNode sourceMap,
      ObjectNode task,
      VerifiedSourceTextSet frozenSourceTexts) {
    verifyFrozenSourceRecipe(actualInput, sourceMap, task, frozenSourceTexts, false, false);
  }

  /** Verifies a scoped-v4 recipe while enforcing its fast model configuration. */
  public static void verifyScopedFastFrozenSourceRecipe(
      ObjectNode actualInput,
      ObjectNode sourceMap,
      ObjectNode task,
      VerifiedSourceTextSet frozenSourceTexts) {
    verifyFrozenSourceRecipe(actualInput, sourceMap, task, frozenSourceTexts, true, false);
  }

  static void verifyProtectedPatchV3SourceRecipe(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode task, VerifiedSourceTextSet frozenSourceTexts) {
    ObjectNode wire = task.deepCopy();
    if (!(wire.remove("editableConnectionIndices") instanceof ArrayNode)) throw invalid("PATCH connection slots required");
    verifyFrozenSourceRecipe(actualInput, sourceMap, wire, frozenSourceTexts,
        wire.path("modelConfiguration").path("fastMode").asBoolean(false), true);
  }

  private static void verifyFrozenSourceRecipe(
      ObjectNode actualInput,
      ObjectNode sourceMap,
      ObjectNode task,
      VerifiedSourceTextSet frozenSourceTexts,
      boolean scopedFast, boolean protectedLinkV3) {
    Objects.requireNonNull(actualInput, "actual input");
    Objects.requireNonNull(sourceMap, "source map");
    Objects.requireNonNull(task, "refinement task");
    Objects.requireNonNull(frozenSourceTexts, "frozen source texts");

    TaskSpec specification = TaskSpec.parse(task, scopedFast, protectedLinkV3);
    SelectedMaterial selected = selectMaterial(actualInput, sourceMap, specification);
    // Retains the established continuous-projection and registered-range checks before comparing
    // any declared text to the independently reopened frozen bytes.
    projectBlocks(selected.actualInput(), selected.sourceMap());

    Map<String, VerifiedSourceTextDocument> documents = verifiedDocuments(frozenSourceTexts);
    Map<String, Body> explicitOriginals = explicitOriginalBodies(selected.sourceMap());
    Map<String, Body> originals = originalBodies(selected.sourceMap());
    Map<String, Locator> locators = locators(selected.sourceMap());
    Map<String, ReadingBlock> readings =
        readingBlocks(selected.sourceMap(), originals, bodyOrigins(selected.sourceMap()), locators);

    for (ReadingBlock reading : readings.values()) {
      Body original = explicitOriginals.get(reading.originalBodyRef());
      if (original == null) {
        throw invalid("selected reading block lacks an explicit frozen original body");
      }
      String frozen = frozenText(documents, reading.path(), reading.sha256());
      if (!original.text().equals(frozen)) {
        throw invalid("selected original body differs from its frozen source document");
      }
      Locator locator = locators.get(reading.sourceRef());
      if (locator == null) {
        throw invalid("selected reading block lacks a frozen source locator");
      }
      String located = frozenText(documents, locator.path(), locator.sha256());
      verifyRange(located, locator.startOffsetUtf16(), locator.lengthUtf16(), "source locator");
      if (locator.text() != null
          && !locator
              .text()
              .equals(
                  located.substring(
                      locator.startOffsetUtf16(),
                      locator.startOffsetUtf16() + locator.lengthUtf16()))) {
        throw invalid("source locator text differs from its frozen source document");
      }
      verifyRange(frozen, reading.sourceStartOffsetUtf16(), reading.lengthUtf16(), "reading block");
      verifyRange(
          original.text(),
          reading.projectedStartOffsetUtf16(),
          reading.lengthUtf16(),
          "reading block");
      String projected =
          original
              .text()
              .substring(
                  reading.projectedStartOffsetUtf16(),
                  reading.projectedStartOffsetUtf16() + reading.lengthUtf16());
      String physical =
          frozen.substring(
              reading.sourceStartOffsetUtf16(),
              reading.sourceStartOffsetUtf16() + reading.lengthUtf16());
      if (!projected.equals(physical)) {
        throw invalid("selected reading block differs from its frozen source range");
      }
    }
  }

  /** Synthetic fixture seam for direct material contract tests. */
  static OntologyRefinementInput.PreparedRead prepareWire(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode task) {
    return prepareActual(actualInput, sourceMap, new OntologyRefinementInput.Task(task));
  }

  private static OntologyRefinementInput.PreparedRead prepare(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode task, boolean scopedFast) {
    Objects.requireNonNull(actualInput, "actual input");
    Objects.requireNonNull(sourceMap, "source map");
    TaskSpec specification = TaskSpec.parse(task, scopedFast);
    SelectedMaterial selected = selectMaterial(actualInput, sourceMap, specification);
    List<ObjectNode> projected = projectBlocks(selected.actualInput(), selected.sourceMap());
    ObjectNode input = presentedInput(specification, selected, projected);
    ObjectNode schema =
        responseSchema(specification, selected.sourceKeys(), selected.candidateKeys());
    ImmutableBytes inputBytes = CANONICAL.encodeCanonical(input);
    ImmutableBytes schemaBytes = CANONICAL.encodeCanonical(schema);
    StructuredModelRequest request =
        new StructuredModelRequest(
            specification.taskKey(),
            specification.kind(),
            instructions(specification.kind()),
            inputBytes,
            schemaBytes,
            MAX_OUTPUT_BYTES);
    // This is private execution metadata, not model input.  The selected source map remains the
    // registered-material projection, while the frozen recipe keeps normal-mode configuration
    // and PATCH preimage/error bindings available to the later execution seam.
    ObjectNode executionSourceMap = selected.sourceMap().deepCopy();
    executionSourceMap.set("refinementTask", task.deepCopy());
    return new OntologyRefinementInput.PreparedRead(
        request, input, schema, executionSourceMap, request.presentedUtf8Bytes());
  }

  private static SelectedMaterial selectMaterial(
      ObjectNode actualInput, ObjectNode sourceMap, TaskSpec task) {
    Map<String, ObjectNode> bodies = rowsByText(actualInput, "bodyStore", "bodyRef", "body");
    Map<String, ObjectNode> sourceUnits =
        rowsByText(actualInput, "sourceUnits", "unitRef", "source unit");
    Map<String, ObjectNode> readingBlocks = new LinkedHashMap<>();
    for (JsonNode row : requiredArray(sourceMap, "readingBlocks")) {
      ObjectNode block = requiredObject(row, "reading block");
      String key =
          registrationKey(requiredText(block, "sourceRef"), requiredText(block, "blockRef"));
      if (readingBlocks.putIfAbsent(key, block) != null) {
        throw invalid("duplicate registered reading block");
      }
    }

    LinkedHashMap<String, List<SourceSelection>> selectionsBySource = new LinkedHashMap<>();
    LinkedHashSet<String> selectedPairs = new LinkedHashSet<>();
    LinkedHashSet<String> selectedBodyRefs = new LinkedHashSet<>();
    LinkedHashSet<String> selectedOriginalBodyRefs = new LinkedHashSet<>();
    for (SourceSelection selection : task.sourceMenu()) {
      ObjectNode sourceUnit = sourceUnits.get(selection.sourceRef());
      if (sourceUnit == null) {
        throw invalid("source menu references an unavailable source unit");
      }
      String pair = registrationKey(selection.sourceRef(), selection.blockRef());
      if (!selectedPairs.add(pair)) {
        throw invalid("source menu selects the same registered block more than once");
      }
      ObjectNode unitBlock = unitBlock(sourceUnit, selection.blockRef());
      ObjectNode readingBlock = readingBlocks.get(pair);
      if (readingBlock == null) {
        throw invalid("source menu references an unregistered source block");
      }
      String bodyRef = requiredText(unitBlock, "bodyRef");
      if (!bodyRef.equals(requiredText(readingBlock, "bodyRef")) || !bodies.containsKey(bodyRef)) {
        throw invalid("source menu block does not have a registered available body");
      }
      selectedBodyRefs.add(bodyRef);
      selectedOriginalBodyRefs.add(requiredText(readingBlock, "originalBodyRef"));
      selectionsBySource
          .computeIfAbsent(selection.sourceRef(), ignored -> new ArrayList<>())
          .add(selection);
    }

    ObjectNode selectedInput = actualInput.deepCopy();
    ArrayNode selectedBodies = selectedInput.putArray("bodyStore");
    for (JsonNode node : requiredArray(actualInput, "bodyStore")) {
      ObjectNode body = requiredObject(node, "body");
      if (selectedBodyRefs.contains(requiredText(body, "bodyRef"))) {
        selectedBodies.add(body.deepCopy());
      }
    }
    ArrayNode selectedUnits = selectedInput.putArray("sourceUnits");
    for (Map.Entry<String, List<SourceSelection>> entry : selectionsBySource.entrySet()) {
      ObjectNode sourceUnit = sourceUnits.get(entry.getKey()).deepCopy();
      ArrayNode selectedBlocks = sourceUnit.putArray("blocks");
      for (SourceSelection selection : entry.getValue()) {
        selectedBlocks.add(
            unitBlock(sourceUnits.get(entry.getKey()), selection.blockRef()).deepCopy());
      }
      selectedUnits.add(sourceUnit);
    }

    ObjectNode selectedSourceMap = sourceMap.deepCopy();
    ArrayNode selectedReadingBlocks = selectedSourceMap.putArray("readingBlocks");
    for (SourceSelection selection : task.sourceMenu()) {
      selectedReadingBlocks.add(
          readingBlocks
              .get(registrationKey(selection.sourceRef(), selection.blockRef()))
              .deepCopy());
    }
    filterSourceMapRows(
        selectedSourceMap, "sourceLocators", "unitRef", selectionsBySource.keySet());
    filterSourceMapRows(selectedSourceMap, "bodyOrigins", "bodyRef", selectedOriginalBodyRefs);
    filterSourceMapRows(selectedSourceMap, "originalBodies", "bodyRef", selectedOriginalBodyRefs);
    LinkedHashMap<String, List<SourceSelection>> immutableSelectionsBySource =
        new LinkedHashMap<>();
    selectionsBySource.forEach(
        (sourceRef, selections) ->
            immutableSelectionsBySource.put(sourceRef, List.copyOf(selections)));
    return new SelectedMaterial(
        selectedInput,
        selectedSourceMap,
        Collections.unmodifiableMap(immutableSelectionsBySource),
        List.copyOf(selectedBodyRefs),
        task.sourceKeys(),
        task.candidateKeys());
  }

  private static void filterSourceMapRows(
      ObjectNode sourceMap, String field, String keyField, Set<String> selectedKeys) {
    JsonNode existing = sourceMap.get(field);
    if (existing == null) {
      return;
    }
    ArrayNode sourceRows = requiredArray(sourceMap, field).deepCopy();
    ArrayNode filtered = JSON.arrayNode();
    for (JsonNode node : sourceRows) {
      ObjectNode row = requiredObject(node, field + " row");
      if (selectedKeys.contains(requiredText(row, keyField))) {
        filtered.add(row);
      }
    }
    sourceMap.set(field, filtered);
  }

  private static ObjectNode presentedInput(
      TaskSpec task, SelectedMaterial selected, List<ObjectNode> projected) {
    Map<String, ObjectNode> projectedByPair = new LinkedHashMap<>();
    Map<String, ObjectNode> projectedByBody = new LinkedHashMap<>();
    for (ObjectNode row : projected) {
      String pair = registrationKey(text(row, "sourceRef"), text(row, "blockRef"));
      if (projectedByPair.putIfAbsent(pair, row) != null) {
        throw invalid("selected projection has duplicate source blocks");
      }
      projectedByBody.putIfAbsent(text(row, "bodyRef"), row);
    }

    ObjectNode value = JSON.objectNode();
    value.put("schemaVersion", MATERIAL_VERSION);
    value.put("taskKey", task.taskKey());
    value.put("kind", task.kind());
    value.put("question", task.question());
    strings(value.putArray("scopeTaskRefs"), task.scopeTaskRefs());
    ArrayNode candidates = value.putArray("candidates");
    task.candidateMenu().forEach(candidate -> candidates.add(candidate.deepCopy()));
    strings(value.putArray("recordKinds"), task.recordKinds());

    ArrayNode bodies = value.putArray("sourceBodies");
    for (String bodyRef : selected.bodyRefs()) {
      ObjectNode body = projectedByBody.get(bodyRef);
      if (body == null) {
        throw invalid("selected body was not projected");
      }
      ObjectNode modelBody = JSON.objectNode();
      modelBody.put("bodyRef", text(body, "bodyRef"));
      modelBody.put("originalBodyRef", text(body, "originalBodyRef"));
      modelBody.put("language", text(body, "language"));
      modelBody.put("text", text(body, "text"));
      bodies.add(modelBody);
    }

    ArrayNode sourceUses = value.putArray("sourceUses");
    for (Map.Entry<String, List<SourceSelection>> source :
        selected.selectionsBySource().entrySet()) {
      ObjectNode first =
          requiredProjected(
              projectedByPair,
              registrationKey(source.getKey(), source.getValue().get(0).blockRef()));
      ObjectNode use = JSON.objectNode();
      use.put("sourceRef", source.getKey());
      use.put("role", text(first, "role"));
      strings(use.putArray("useRefs"), textArray(first, "useRefs"));
      strings(use.putArray("selectionRefs"), textArray(first, "selectionRefs"));
      ArrayNode blockRefs = use.putArray("blockRefs");
      ArrayNode blocks = use.putArray("blocks");
      for (SourceSelection selection : source.getValue()) {
        ObjectNode projectedBlock =
            requiredProjected(
                projectedByPair, registrationKey(selection.sourceRef(), selection.blockRef()));
        blockRefs.add(selection.blockRef());
        ObjectNode block = JSON.objectNode();
        block.put("sourceKey", selection.shortKey());
        block.put("blockRef", selection.blockRef());
        block.put("bodyRef", text(projectedBlock, "bodyRef"));
        blocks.add(block);
      }
      sourceUses.add(use);
    }

    if (task.patch() != null) {
      PatchSpec patch = task.patch();
      ObjectNode patchInput = value.putObject("patch");
      patchInput.put("targetKind", patch.targetKind());
      patchInput.put("targetKey", patch.targetKey());
      patchInput.put("preimageSha256", patch.preimageSha256());
      strings(patchInput.putArray("allowedFields"), patch.allowedFields());
      strings(patchInput.putArray("namedErrors"), patch.namedErrors());
      patchInput.put("round", patch.round());
    }
    return value;
  }

  private static ObjectNode responseSchema(
      TaskSpec task, List<String> sourceKeys, List<String> candidateKeys) {
    if ("BUILD".equals(task.kind())) {
      return buildSchema(task, sourceKeys, candidateKeys);
    }
    return patchSchema(task, sourceKeys, candidateKeys);
  }

  private static ObjectNode buildSchema(
      TaskSpec task, List<String> sourceKeys, List<String> candidateKeys) {
    ObjectNode root = closedObject();
    ObjectNode properties = root.putObject("properties");
    ArrayNode required = root.putArray("required");
    addProperty(properties, required, "schemaVersion", constant(RESPONSE_VERSION));
    addProperty(properties, required, "taskKey", constant(task.taskKey()));
    addProperty(
        properties,
        required,
        "explicitDecisions",
        array(explicitDecisionSchema(sourceKeys, candidateKeys)));
    addProperty(
        properties, required, "readRequests", array(readRequestSchema(sourceKeys, candidateKeys)));
    addProperty(properties, required, "issues", array(issueSchema(sourceKeys, candidateKeys)));
    for (String kind : task.recordKinds()) {
      addProperty(
          properties, required, kind, array(recordSchema(kind, sourceKeys, candidateKeys, true)));
    }
    return root;
  }

  private static ObjectNode patchSchema(
      TaskSpec task, List<String> sourceKeys, List<String> candidateKeys) {
    PatchSpec patch = Objects.requireNonNull(task.patch(), "patch task");
    ObjectNode root = closedObject();
    ObjectNode properties = root.putObject("properties");
    ArrayNode required = root.putArray("required");
    addProperty(properties, required, "schemaVersion", constant(RESPONSE_VERSION));
    addProperty(properties, required, "taskKey", constant(task.taskKey()));
    addProperty(
        properties, required, "patch", patchPayloadSchema(patch, sourceKeys, candidateKeys));
    addProperty(
        properties, required, "readRequests", array(readRequestSchema(sourceKeys, candidateKeys)));
    addProperty(properties, required, "issues", array(issueSchema(sourceKeys, candidateKeys)));
    return root;
  }

  private static ObjectNode patchPayloadSchema(
      PatchSpec patch, List<String> sourceKeys, List<String> candidateKeys) {
    ObjectNode schema = closedObject();
    ObjectNode properties = schema.putObject("properties");
    ArrayNode required = schema.putArray("required");
    addProperty(properties, required, "support", array(supportSchema(sourceKeys)));
    for (String field : patch.allowedFields()) {
      addProperty(properties, required, field, patchFieldSchema(field, sourceKeys, candidateKeys));
    }
    return schema;
  }

  private static ObjectNode patchFieldSchema(
      String field, List<String> sourceKeys, List<String> candidateKeys) {
    return switch (field) {
      case "name", "meaning" -> string();
      case "identity" -> identitySchema(sourceKeys);
      case "properties" -> array(propertySchema(sourceKeys));
      case "relationships" -> array(relationshipSchema(sourceKeys, candidateKeys, false));
      case "owners" -> references(candidateKeys, false);
      case "conditions" -> array(conditionSchema(sourceKeys));
      case "actions" -> array(actionSchema(sourceKeys, candidateKeys, false));
      case "results" -> array(string());
      case "formula" -> formulaSchema(sourceKeys, candidateKeys, false);
      case "businessUnit" -> businessUnitSchema(sourceKeys);
      default -> throw invalid("patch field is unsupported");
    };
  }

  private static ObjectNode recordSchema(
      String kind,
      List<String> sourceKeys,
      List<String> candidateKeys,
      boolean permitsLocalDefinitions) {
    return switch (kind) {
      case "objects" -> objectSchema(sourceKeys, candidateKeys, permitsLocalDefinitions);
      case "links" -> relationshipSchema(sourceKeys, candidateKeys, permitsLocalDefinitions);
      case "actions" -> actionSchema(sourceKeys, candidateKeys, permitsLocalDefinitions);
      case "rules" -> ruleSchema(sourceKeys, candidateKeys, permitsLocalDefinitions);
      case "measures" -> measureSchema(sourceKeys, candidateKeys, permitsLocalDefinitions);
      case "metrics" -> metricSchema(sourceKeys, candidateKeys, permitsLocalDefinitions);
      case "dimensions" -> dimensionSchema(sourceKeys, candidateKeys, permitsLocalDefinitions);
      case "effects" -> effectSchema(sourceKeys, candidateKeys, permitsLocalDefinitions);
      case "processes" -> processSchema(sourceKeys, candidateKeys, permitsLocalDefinitions);
      default -> throw invalid("unsupported requested record kind");
    };
  }

  private static ObjectNode objectSchema(
      List<String> sourceKeys, List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return closed(
        "key", reference(candidateKeys, permitsLocalDefinitions),
        "name", string(),
        "meaning", string(),
        "identity", identitySchema(sourceKeys),
        "properties", array(propertySchema(sourceKeys)),
        "relationships",
            array(relationshipSchema(sourceKeys, candidateKeys, permitsLocalDefinitions)),
        "owners", references(candidateKeys, permitsLocalDefinitions),
        "conditions", array(conditionSchema(sourceKeys)),
        "actions", array(actionSchema(sourceKeys, candidateKeys, permitsLocalDefinitions)),
        "results", array(string()),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode relationshipSchema(
      List<String> sourceKeys, List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return closed(
        "key", string(),
        "name", string(),
        "meaning", string(),
        "from", reference(candidateKeys, permitsLocalDefinitions),
        "to", reference(candidateKeys, permitsLocalDefinitions),
        "fields", array(propertySchema(sourceKeys)),
        "conditions", array(conditionSchema(sourceKeys)),
        "actions", array(string()),
        "results", array(string()),
        "owners", references(candidateKeys, permitsLocalDefinitions),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode actionSchema(
      List<String> sourceKeys, List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return closed(
        "key", string(),
        "name", string(),
        "meaning", string(),
        "owners", references(candidateKeys, permitsLocalDefinitions),
        "targets", references(candidateKeys, permitsLocalDefinitions),
        "conditions", array(conditionSchema(sourceKeys)),
        "results", array(string()),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode ruleSchema(
      List<String> sourceKeys, List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return closed(
        "key", string(),
        "name", string(),
        "meaning", string(),
        "owners", references(candidateKeys, permitsLocalDefinitions),
        "conditions", array(conditionSchema(sourceKeys)),
        "actions", array(string()),
        "results", array(string()),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode measureSchema(
      List<String> sourceKeys, List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return closed(
        "key", string(),
        "name", string(),
        "meaning", string(),
        "owners", references(candidateKeys, permitsLocalDefinitions),
        "conditions", array(conditionSchema(sourceKeys)),
        "businessUnit", businessUnitSchema(sourceKeys),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode metricSchema(
      List<String> sourceKeys, List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return closed(
        "key", string(),
        "name", string(),
        "meaning", string(),
        "owners", references(candidateKeys, permitsLocalDefinitions),
        "formula", formulaSchema(sourceKeys, candidateKeys, permitsLocalDefinitions),
        "businessUnit", businessUnitSchema(sourceKeys),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode dimensionSchema(
      List<String> sourceKeys, List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return closed(
        "key", string(),
        "name", string(),
        "meaning", string(),
        "owners", references(candidateKeys, permitsLocalDefinitions),
        "fields", array(propertySchema(sourceKeys)),
        "conditions", array(conditionSchema(sourceKeys)),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode effectSchema(
      List<String> sourceKeys, List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return closed(
        "key", string(),
        "name", string(),
        "meaning", string(),
        "owners", references(candidateKeys, permitsLocalDefinitions),
        "conditions", array(conditionSchema(sourceKeys)),
        "actions", array(string()),
        "results", array(string()),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode processSchema(
      List<String> sourceKeys, List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return closed(
        "key", string(),
        "name", string(),
        "meaning", string(),
        "owners", references(candidateKeys, permitsLocalDefinitions),
        "relationships",
            array(relationshipSchema(sourceKeys, candidateKeys, permitsLocalDefinitions)),
        "conditions", array(conditionSchema(sourceKeys)),
        "actions", array(string()),
        "results", array(string()),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode identitySchema(List<String> sourceKeys) {
    return closed(
        "name", string(), "meaning", string(), "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode propertySchema(List<String> sourceKeys) {
    return closed(
        "key", string(),
        "name", string(),
        "meaning", string(),
        "conditions", array(conditionSchema(sourceKeys)),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode conditionSchema(List<String> sourceKeys) {
    return closed(
        "when", string(), "meaning", string(), "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode businessUnitSchema(List<String> sourceKeys) {
    return closed(
        "name",
        string(),
        "symbol",
        string(),
        "meaning",
        string(),
        "support",
        array(supportSchema(sourceKeys)));
  }

  private static ObjectNode formulaSchema(
      List<String> sourceKeys, List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return closed(
        "expression",
        string(),
        "operands",
        array(
            closed(
                "key", reference(candidateKeys, permitsLocalDefinitions),
                "role", string(),
                "support", array(supportSchema(sourceKeys)))),
        "support",
        array(supportSchema(sourceKeys)));
  }

  private static ObjectNode explicitDecisionSchema(
      List<String> sourceKeys, List<String> candidateKeys) {
    return closed(
        "decision", enumeration(List.of("SAME", "DIFFERENT")),
        "leftKey", reference(candidateKeys),
        "rightKey", reference(candidateKeys),
        "reason", string(),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode readRequestSchema(List<String> sourceKeys, List<String> candidateKeys) {
    return closed(
        "question", string(),
        "affectedKeys", references(candidateKeys),
        "whyCurrentMaterialIsInsufficient", string(),
        "existingSourceKeys", array(enumeration(sourceKeys)));
  }

  private static ObjectNode issueSchema(List<String> sourceKeys, List<String> candidateKeys) {
    return closed(
        "key", string(),
        "affectedKeys", references(candidateKeys),
        "problem", string(),
        "support", array(supportSchema(sourceKeys)));
  }

  private static ObjectNode supportSchema(List<String> sourceKeys) {
    return closed("sourceKey", enumeration(sourceKeys), "quote", string());
  }

  private static ObjectNode closed(Object... fields) {
    if (fields.length == 0 || fields.length % 2 != 0) {
      throw new IllegalArgumentException("closed schema fields must be nonempty key/schema pairs");
    }
    ObjectNode value = closedObject();
    ObjectNode properties = value.putObject("properties");
    ArrayNode required = value.putArray("required");
    for (int index = 0; index < fields.length; index += 2) {
      String name = (String) fields[index];
      addProperty(properties, required, name, (JsonNode) fields[index + 1]);
    }
    return value;
  }

  private static ObjectNode closedObject() {
    return JSON.objectNode().put("type", "object").put("additionalProperties", false);
  }

  private static void addProperty(
      ObjectNode properties, ArrayNode required, String name, JsonNode schema) {
    properties.set(name, schema);
    required.add(name);
  }

  private static ObjectNode constant(String value) {
    return JSON.objectNode().put("type", "string").put("const", value);
  }

  private static ObjectNode string() {
    return JSON.objectNode().put("type", "string");
  }

  private static ObjectNode enumeration(List<String> values) {
    ObjectNode schema = string();
    if (!values.isEmpty()) {
      ArrayNode allowed = schema.putArray("enum");
      values.forEach(allowed::add);
    }
    return schema;
  }

  private static ObjectNode references(List<String> candidateKeys) {
    return references(candidateKeys, false);
  }

  private static ObjectNode reference(List<String> candidateKeys) {
    return reference(candidateKeys, false);
  }

  private static ObjectNode references(
      List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return array(reference(candidateKeys, permitsLocalDefinitions));
  }

  private static ObjectNode reference(List<String> candidateKeys, boolean permitsLocalDefinitions) {
    return permitsLocalDefinitions ? string() : enumeration(candidateKeys);
  }

  private static ObjectNode array(JsonNode items) {
    return JSON.objectNode().put("type", "array").set("items", items);
  }

  private static ObjectNode requiredProjected(Map<String, ObjectNode> projected, String pair) {
    ObjectNode value = projected.get(pair);
    if (value == null) {
      throw invalid("selected source block was not projected");
    }
    return value;
  }

  private static ObjectNode unitBlock(ObjectNode sourceUnit, String blockRef) {
    ObjectNode result = null;
    for (JsonNode node : requiredArray(sourceUnit, "blocks")) {
      ObjectNode block = requiredObject(node, "source unit block");
      if (blockRef.equals(requiredText(block, "blockRef"))) {
        if (result != null) {
          throw invalid("source unit has duplicate block references");
        }
        result = block;
      }
    }
    if (result == null) {
      throw invalid("source menu block is not in its source unit");
    }
    return result;
  }

  private static Map<String, ObjectNode> rowsByText(
      ObjectNode parent, String field, String keyField, String description) {
    Map<String, ObjectNode> values = new LinkedHashMap<>();
    for (JsonNode node : requiredArray(parent, field)) {
      ObjectNode row = requiredObject(node, description);
      String key = requiredText(row, keyField);
      if (values.putIfAbsent(key, row) != null) {
        throw invalid("duplicate " + description + " identity");
      }
    }
    return Map.copyOf(values);
  }

  private static String instructions(String kind) {
    String taskResource = "BUILD".equals(kind) ? "build.zh.txt" : "patch.zh.txt";
    return prompt("common.zh.txt")
        + "\n\n"
        + prompt(taskResource)
        + "\n\n"
        + prompt("output.zh.txt");
  }

  private static String prompt(String name) {
    String resource = "/prompts/evidence-ontology/refinement-v1/" + name;
    try (InputStream input = OntologyRefinementMaterial.class.getResourceAsStream(resource)) {
      if (input == null) {
        throw new IllegalStateException("REFINEMENT_PROMPT_RESOURCE_UNAVAILABLE: " + resource);
      }
      return new String(input.readAllBytes(), StandardCharsets.UTF_8).strip();
    } catch (IOException failure) {
      throw new IllegalStateException(
          "REFINEMENT_PROMPT_RESOURCE_UNREADABLE: " + resource, failure);
    }
  }

  private record SourceSelection(
      String shortKey, String sourceTaskRef, String sourceKey, String sourceRef, String blockRef) {}

  private record PatchSpec(
      String targetKind,
      String targetKey,
      String preimageSha256,
      List<String> allowedFields,
      List<String> namedErrors,
      int round) {}

  private record SelectedMaterial(
      ObjectNode actualInput,
      ObjectNode sourceMap,
      Map<String, List<SourceSelection>> selectionsBySource,
      List<String> bodyRefs,
      List<String> sourceKeys,
      List<String> candidateKeys) {}

  private record TaskSpec(
      String taskKey,
      String kind,
      String question,
      List<String> scopeTaskRefs,
      List<ObjectNode> candidateMenu,
      List<SourceSelection> sourceMenu,
      List<String> recordKinds,
      List<String> sourceKeys,
      List<String> candidateKeys,
      PatchSpec patch) {
    static TaskSpec parse(ObjectNode value, boolean scopedFast) {
      return parse(value, scopedFast, false);
    }
    static TaskSpec parse(ObjectNode value, boolean scopedFast, boolean protectedLinkV3) {
      ObjectNode task = Objects.requireNonNull(value, "task").deepCopy();
      String kind = requiredText(task, "kind");
      if (!Set.of("BUILD", "PATCH").contains(kind)) {
        throw invalid("task kind must be BUILD or PATCH");
      }
      Set<String> expected =
          new HashSet<>(
              Set.of(
                  "taskKey",
                  "kind",
                  "question",
                  "scopeTaskRefs",
                  "candidateMenu",
                  "sourceMenu",
                  "recordKinds",
                  "modelConfiguration"));
      if ("PATCH".equals(kind)) {
        expected.addAll(
            Set.of(
                "targetKind",
                "targetKey",
                "preimageSha256",
                "allowedFields",
                "namedErrors",
                "round"));
      }
      requireExactFields(task, expected, "refinement task");
      ObjectNode configuration = requiredObject(task, "modelConfiguration");
      if (scopedFast) validateScopedFastConfiguration(configuration);
      else validateNormalConfiguration(configuration);
      List<String> scope = nonemptyTexts(task, "scopeTaskRefs", "task scope reference");
      List<String> requestedKinds = nonemptyTexts(task, "recordKinds", "requested record kind");
      for (String recordKind : requestedKinds) {
        if (!RECORD_KINDS.contains(recordKind)) {
          throw invalid("task requested an unsupported record kind");
        }
      }

      LinkedHashSet<String> allShortKeys = new LinkedHashSet<>();
      LinkedHashSet<String> candidateKeys = new LinkedHashSet<>();
      List<ObjectNode> candidates = new ArrayList<>();
      for (JsonNode node : requiredArray(task, "candidateMenu")) {
        ObjectNode candidate = requiredObject(node, "candidate menu entry");
        Set<String> candidateFields = fieldNames(candidate);
        Set<String> candidateAllowed =
            Set.of("shortKey", "taskRef", "category", "role", "key", "record", "sourceFacets");
        if (!candidateFields.containsAll(
                Set.of("shortKey", "taskRef", "category", "key", "record", "sourceFacets"))
            || !candidateAllowed.containsAll(candidateFields)) {
          throw invalid("candidate menu has unsupported fields");
        }
        String shortKey = requiredText(candidate, "shortKey");
        if (!allShortKeys.add(shortKey)) {
          throw invalid("task has duplicate candidate or source menu keys");
        }
        if (!scope.contains(requiredText(candidate, "taskRef"))
            || !RECORD_KINDS.contains(requiredText(candidate, "category"))) {
          throw invalid("candidate menu is outside task scope or has an unknown category");
        }
        String candidateKey = requiredText(candidate, "key");
        if (!candidateKeys.add(candidateKey)) {
          throw invalid("candidate menu has duplicate record keys");
        }
        requiredObject(candidate, "record");
        requiredArray(candidate, "sourceFacets");
        if (candidate.has("role")) {
          requiredText(candidate, "role");
        }
        candidates.add(candidate.deepCopy());
      }

      List<SourceSelection> sources = new ArrayList<>();
      LinkedHashSet<String> sourceKeys = new LinkedHashSet<>();
      for (JsonNode node : requiredArray(task, "sourceMenu")) {
        ObjectNode source = requiredObject(node, "source menu entry");
        requireExactFields(
            source,
            Set.of("shortKey", "sourceTaskRef", "sourceKey", "sourceRef", "blockRef"),
            "source menu entry");
        String shortKey = requiredText(source, "shortKey");
        if (!allShortKeys.add(shortKey) || !sourceKeys.add(shortKey)) {
          throw invalid("task has duplicate candidate or source menu keys");
        }
        String sourceTaskRef = requiredText(source, "sourceTaskRef");
        if (!scope.contains(sourceTaskRef)) {
          throw invalid("source menu is outside task scope");
        }
        sources.add(
            new SourceSelection(
                shortKey,
                sourceTaskRef,
                requiredText(source, "sourceKey"),
                requiredText(source, "sourceRef"),
                requiredText(source, "blockRef")));
      }
      if (sources.isEmpty()) {
        throw invalid("task source menu must not be empty");
      }

      PatchSpec patch = null;
      if ("PATCH".equals(kind)) {
        String targetKind = requiredText(task, "targetKind");
        String targetKey = requiredText(task, "targetKey");
        if (!RECORD_KINDS.contains(targetKind)
            || candidates.stream()
                .noneMatch(
                    candidate ->
                        targetKind.equals(requiredText(candidate, "category"))
                            && targetKey.equals(requiredText(candidate, "key")))) {
          throw invalid("patch target is not in the task candidate menu");
        }
        String preimage = requiredHash(task, "preimageSha256");
        List<String> allowedFields = nonemptyTexts(task, "allowedFields", "patch allowed field");
        for (String allowed : allowedFields) {
          if (!PATCH_FIELDS.contains(allowed) && !(protectedLinkV3 && "links".equals(targetKind)
              && Set.of("from", "to", "referenceDirection", "businessDirection", "connections").contains(allowed))) {
            throw invalid("patch allowed field is unsupported");
          }
        }
        List<String> errors = nonemptyTexts(task, "namedErrors", "patch named error");
        int round = requiredPositiveInteger(task, "round");
        if (round > 3) {
          throw invalid("patch round exceeds the approved limit");
        }
        patch = new PatchSpec(targetKind, targetKey, preimage, allowedFields, errors, round);
      }
      return new TaskSpec(
          requiredText(task, "taskKey"),
          kind,
          requiredText(task, "question"),
          scope,
          List.copyOf(candidates),
          List.copyOf(sources),
          requestedKinds,
          List.copyOf(sourceKeys),
          List.copyOf(candidateKeys),
          patch);
    }
  }

  private static void validateScopedFastConfiguration(ObjectNode configuration) {
    requireExactFields(
        configuration,
        Set.of("model", "reasoningEffort", "serviceTier", "fastMode"),
        "refinement model configuration");
    requiredText(configuration, "model");
    requiredText(configuration, "reasoningEffort");
    if (!"fast".equals(requiredText(configuration, "serviceTier"))
        || !requiredBoolean(configuration, "fastMode")) {
      throw invalid("scoped refinement requires fast service and fast mode");
    }
  }

  private static void validateNormalConfiguration(ObjectNode configuration) {
    requireExactFields(
        configuration,
        Set.of("model", "reasoningEffort", "serviceTier", "fastMode"),
        "refinement model configuration");
    requiredText(configuration, "model");
    requiredText(configuration, "reasoningEffort");
    if (!"default".equals(requiredText(configuration, "serviceTier"))
        || requiredBoolean(configuration, "fastMode")) {
      throw invalid("refinement request must use normal default service with fast mode disabled");
    }
  }

  private static List<String> nonemptyTexts(ObjectNode parent, String field, String description) {
    List<String> values = textArray(parent, field);
    if (values.isEmpty()) {
      throw invalid(description + " must not be empty");
    }
    return values;
  }

  private static void requireExactFields(
      ObjectNode value, Set<String> expected, String description) {
    if (!fieldNames(value).equals(expected)) {
      throw invalid(description + " has unsupported fields");
    }
  }

  private static Set<String> fieldNames(ObjectNode value) {
    LinkedHashSet<String> result = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(result::add);
    return Set.copyOf(result);
  }

  private static boolean requiredBoolean(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isBoolean()) {
      throw invalid(field + " must be boolean");
    }
    return value.booleanValue();
  }

  private static String text(ObjectNode parent, String field) {
    return requiredText(parent, field);
  }

  /**
   * Projects each registered source-unit block independently, preserving omission boundaries and
   * its exact use/selection role.
   */
  static List<ObjectNode> projectBlocks(ObjectNode actualInput, ObjectNode sourceMap) {
    Objects.requireNonNull(actualInput, "actual input");
    Objects.requireNonNull(sourceMap, "source map");
    Map<String, Body> bodies = bodies(actualInput, "bodyStore", false);
    Map<String, Locator> locators = locators(sourceMap);
    Map<String, BodyOrigin> origins = bodyOrigins(sourceMap);
    Map<String, Body> originalBodies = originalBodies(sourceMap);
    Map<String, ReadingBlock> registered =
        readingBlocks(sourceMap, originalBodies, origins, locators);

    List<ObjectNode> result = new ArrayList<>();
    for (JsonNode node : requiredArray(actualInput, "sourceUnits")) {
      ObjectNode sourceUnit = requiredObject(node, "source unit");
      String sourceRef = requiredText(sourceUnit, "unitRef");
      String role = requiredText(sourceUnit, "role");
      List<String> useRefs = textArray(sourceUnit, "useRefs");
      List<String> selectionRefs = textArray(sourceUnit, "selectionRefs");
      for (JsonNode blockNode : requiredArray(sourceUnit, "blocks")) {
        ObjectNode block = requiredObject(blockNode, "source unit block");
        String blockRef = requiredText(block, "blockRef");
        String bodyRef = requiredText(block, "bodyRef");
        Body body = bodies.get(bodyRef);
        ReadingBlock reading = registered.get(registrationKey(sourceRef, blockRef));
        if (body == null || reading == null || !bodyRef.equals(reading.bodyRef())) {
          throw invalid("source unit block is not registered against its body");
        }
        verifyContinuousBody(body, reading, originalBodies);
        verifyLocator(reading, locators.get(sourceRef));

        ObjectNode row = JSON.objectNode();
        row.put("bodyRef", body.bodyRef());
        row.put("originalBodyRef", body.originalBodyRef());
        row.put("language", body.language());
        row.put("text", body.text());
        row.put("sourceRef", sourceRef);
        ArrayNode sourceRefs = row.putArray("sourceRefs");
        sourceRefs.add(sourceRef);
        row.put("blockRef", blockRef);
        row.put("role", role);
        strings(row.putArray("useRefs"), useRefs);
        strings(row.putArray("selectionRefs"), selectionRefs);
        row.put("path", reading.path());
        row.put("sha256", reading.sha256());
        row.put("projectedStartOffsetUtf16", reading.projectedStartOffsetUtf16());
        row.put("sourceStartOffsetUtf16", reading.sourceStartOffsetUtf16());
        row.put("lengthUtf16", reading.lengthUtf16());
        result.add(row);
      }
    }
    return List.copyOf(result);
  }

  /** Resolves an issued menu key to its registered continuous block, without reopening source bytes. */
  static ObjectNode resolveIssuedUnit(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode taskWire, String issuedSourceKey) {
    return resolveIssuedUnit(actualInput, sourceMap, taskWire, issuedSourceKey, false);
  }

  static ObjectNode resolveProtectedPatchV3Unit(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode taskWire, String issuedSourceKey) {
    ObjectNode wire = taskWire.deepCopy();
    if (!(wire.remove("editableConnectionIndices") instanceof ArrayNode)) throw invalid("PATCH connection slots required");
    return resolveIssuedUnit(actualInput, sourceMap, wire, issuedSourceKey, true);
  }

  private static ObjectNode resolveIssuedUnit(
      ObjectNode actualInput, ObjectNode sourceMap, ObjectNode taskWire, String issuedSourceKey,
      boolean protectedLinkV3) {
    boolean scopedFast = taskWire.path("modelConfiguration").path("fastMode").asBoolean(false);
    TaskSpec task = TaskSpec.parse(taskWire, scopedFast, protectedLinkV3);
    SourceSelection selection =
        task.sourceMenu().stream()
            .filter(source -> source.shortKey().equals(issuedSourceKey))
            .findFirst()
            .orElseThrow(() -> invalid("source key is not in the issued menu"));
    SelectedMaterial selected = selectMaterial(actualInput, sourceMap, task);
    List<ObjectNode> projected = projectBlocks(selected.actualInput(), selected.sourceMap());
    ObjectNode block = null;
    for (ObjectNode row : projected) {
      if (selection.sourceRef().equals(text(row, "sourceRef"))
          && selection.blockRef().equals(text(row, "blockRef"))) {
        if (block != null) throw invalid("duplicate projected source block");
        block = row;
      }
    }
    if (block == null) throw invalid("issued source block was not projected");

    BodyOrigin origin = bodyOrigins(selected.sourceMap()).get(text(block, "originalBodyRef"));
    if (origin != null) {
      if ((origin.path() != null && !origin.path().equals(text(block, "path")))
          || (origin.sha256() != null && !origin.sha256().equals(text(block, "sha256")))
          || (origin.startOffsetUtf16() != null
              && (long) origin.startOffsetUtf16() + block.path("projectedStartOffsetUtf16").asInt()
                  != block.path("sourceStartOffsetUtf16").asInt())) {
        throw invalid("reading block conflicts with its registered body origin");
      }
    }
    JsonNode originRows = selected.sourceMap().path("bodyOrigins");
    for (JsonNode row : originRows) {
      ObjectNode originRow = requiredObject(row, "body origin");
      if (text(block, "originalBodyRef").equals(requiredText(originRow, "bodyRef"))) {
        String originHash = sourceHash(originRow);
        if (originHash != null && !originHash.equals(text(block, "sha256"))) {
          throw invalid("reading block conflicts with its registered body origin hash");
        }
      }
    }
    Locator locator = locators(selected.sourceMap()).get(selection.sourceRef());
    if (locator != null) {
      long relativeStart = (long) block.path("sourceStartOffsetUtf16").asInt()
          - locator.startOffsetUtf16();
      long end = relativeStart + block.path("lengthUtf16").asInt();
      if (relativeStart < 0 || end > locator.lengthUtf16()
          || (locator.text() != null
              && (end > locator.text().length()
                  || !locator.text().substring((int) relativeStart, (int) end)
                      .equals(text(block, "text"))))) {
        throw invalid("reading block conflicts with its registered locator range");
      }
    }
    ObjectNode receipt = JSON.objectNode();
    receipt.put("schemaVersion", "ontology-source-unit-receipt-v1");
    receipt.put("verification", "REGISTERED_CONTINUOUS_UNIT");
    receipt.put("sourceKey", selection.shortKey());
    receipt.put("sourceTaskRef", selection.sourceTaskRef());
    receipt.put("sourceBasisKey", selection.sourceKey());
    for (String field : List.of("sourceRef", "blockRef", "path", "sha256", "text")) {
      receipt.put(field, text(block, field));
    }
    receipt.put("sourceStartOffsetUtf16", block.path("sourceStartOffsetUtf16").asInt());
    receipt.put("lengthUtf16", block.path("lengthUtf16").asInt());
    return receipt;
  }

  /**
   * Finds quote locations only inside one registered continuous projection segment.
   *
   * <p>Offsets use Java {@link String} indexes, i.e. UTF-16 code-unit offsets. No newline or
   * Unicode normalization is performed.
   */
  static List<ObjectNode> locateQuote(ObjectNode sourceMap, String quote, String hint) {
    return locateQuote(sourceMap, quote, hint, false);
  }

  static List<ObjectNode> locateQuoteV2(ObjectNode sourceMap, String quote, String hint) {
    return locateQuote(sourceMap, quote, hint, true);
  }

  private static List<ObjectNode> locateQuote(
      ObjectNode sourceMap, String quote, String hint, boolean preserveRegistrationOrder) {
    Objects.requireNonNull(sourceMap, "source map");
    if (quote == null || quote.isEmpty()) {
      throw invalid("quote must be nonempty");
    }
    Map<String, Locator> locators = locators(sourceMap);
    Map<String, BodyOrigin> origins = bodyOrigins(sourceMap);
    Map<String, Body> originalBodies = originalBodies(sourceMap);
    Map<String, ReadingBlock> registered =
        readingBlocks(sourceMap, originalBodies, origins, locators);
    LinkedHashMap<String, PhysicalLocation> locations = new LinkedHashMap<>();

    List<ReadingBlock> ordered = new ArrayList<>();
    if (preserveRegistrationOrder) {
      for (JsonNode value : requiredArray(sourceMap, "readingBlocks")) {
        ObjectNode block = requiredObject(value, "reading block");
        ordered.add(registered.get(registrationKey(
            requiredText(block, "sourceRef"), requiredText(block, "blockRef"))));
      }
    } else {
      ordered.addAll(registered.values());
    }
    for (ReadingBlock reading : ordered) {
      verifyLocator(reading, locators.get(reading.sourceRef()));
      Body original = originalBodies.get(reading.originalBodyRef());
      int searchFrom = 0;
      while (searchFrom <= original.text().length() - quote.length()) {
        int projectedStart = original.text().indexOf(quote, searchFrom);
        if (projectedStart < 0) {
          break;
        }
        int projectedEnd = projectedStart + quote.length();
        if (reading.containsProjectedRange(projectedStart, projectedEnd)) {
          int physicalStart =
              reading.sourceStartOffsetUtf16()
                  + (projectedStart - reading.projectedStartOffsetUtf16());
          String physicalKey =
              reading.path()
                  + '\u0000'
                  + reading.sha256()
                  + '\u0000'
                  + physicalStart
                  + '\u0000'
                  + quote.length();
          PhysicalLocation location =
              locations.computeIfAbsent(
                  physicalKey,
                  ignored ->
                      new PhysicalLocation(
                          reading.path(),
                          reading.sha256(),
                          projectedStart,
                          physicalStart,
                          quote.length()));
          location.add(reading.sourceRef(), reading.blockRef());
        }
        searchFrom = projectedStart + 1;
      }
    }

    boolean registeredHint =
        hint != null
            && !hint.isBlank()
            && locations.values().stream()
                .anyMatch(location -> location.registeredHints().contains(hint));
    List<PhysicalLocation> selected =
        locations.values().stream()
            .filter(location -> !registeredHint || location.registeredHints().contains(hint))
            .toList();
    List<ObjectNode> result = new ArrayList<>();
    boolean preserveHint = selected.size() == 1 && hint != null && !hint.isBlank();
    for (PhysicalLocation location : selected) {
      result.add(location.toJson(preserveHint ? hint : null));
    }
    return List.copyOf(result);
  }

  private static Map<String, Body> bodies(
      ObjectNode parent, String field, boolean sourceBodyRequired) {
    Map<String, Body> values = new LinkedHashMap<>();
    for (JsonNode node : requiredArray(parent, field)) {
      ObjectNode body = requiredObject(node, field + " body");
      String bodyRef = requiredText(body, "bodyRef");
      String originalBodyRef =
          sourceBodyRequired ? bodyRef : optionalText(body, "originalBodyRef", bodyRef);
      Body value =
          new Body(
              bodyRef, originalBodyRef, requiredText(body, "language"), requiredText(body, "text"));
      if (values.putIfAbsent(bodyRef, value) != null) {
        throw invalid("duplicate body reference: " + bodyRef);
      }
    }
    return Map.copyOf(values);
  }

  private static Map<String, Body> originalBodies(ObjectNode sourceMap) {
    Map<String, Body> values = new LinkedHashMap<>();
    if (sourceMap.has("originalBodies")) {
      values.putAll(bodies(sourceMap, "originalBodies", false));
    }
    for (BodyOrigin origin : bodyOrigins(sourceMap).values()) {
      if (origin.text() != null) {
        Body body = new Body(origin.bodyRef(), origin.bodyRef(), "", origin.text());
        Body existing = values.putIfAbsent(origin.bodyRef(), body);
        if (existing != null && !existing.text().equals(body.text())) {
          throw invalid("body origin conflicts with its explicit original body");
        }
      }
    }
    return values;
  }

  private static Map<String, Body> explicitOriginalBodies(ObjectNode sourceMap) {
    if (!(sourceMap.get("originalBodies") instanceof ArrayNode)) {
      throw invalid("selected material has no explicit original bodies");
    }
    return bodies(sourceMap, "originalBodies", false);
  }

  private static Map<String, VerifiedSourceTextDocument> verifiedDocuments(
      VerifiedSourceTextSet frozenSourceTexts) {
    Map<String, VerifiedSourceTextDocument> documents = new LinkedHashMap<>();
    for (VerifiedSourceTextDocument document : frozenSourceTexts.documents()) {
      if (documents.putIfAbsent(document.path(), document) != null) {
        throw invalid("frozen source documents have duplicate paths");
      }
    }
    return Map.copyOf(documents);
  }

  private static String frozenText(
      Map<String, VerifiedSourceTextDocument> documents, String path, String sha256) {
    VerifiedSourceTextDocument document = documents.get(path);
    if (document == null || !sha256.equals(document.sha256().value())) {
      throw invalid("selected source path or SHA-256 is not in the frozen source basis");
    }
    try {
      return StandardCharsets.UTF_8
          .newDecoder()
          .onMalformedInput(CodingErrorAction.REPORT)
          .onUnmappableCharacter(CodingErrorAction.REPORT)
          .decode(ByteBuffer.wrap(document.rawUtf8().copyToByteArray()))
          .toString();
    } catch (CharacterCodingException malformed) {
      throw invalid("frozen source document is not strict UTF-8");
    }
  }

  private static void verifyRange(String text, int start, int length, String label) {
    if (start > text.length() || length > text.length() - start) {
      throw invalid(label + " is outside its frozen source document");
    }
  }

  private static Map<String, BodyOrigin> bodyOrigins(ObjectNode sourceMap) {
    JsonNode rows = sourceMap.get("bodyOrigins");
    if (rows == null) {
      return Map.of();
    }
    if (!(rows instanceof ArrayNode array)) {
      throw invalid("bodyOrigins must be an array");
    }
    Map<String, BodyOrigin> values = new LinkedHashMap<>();
    for (JsonNode node : array) {
      ObjectNode origin = requiredObject(node, "body origin");
      String bodyRef = requiredText(origin, "bodyRef");
      ObjectNode range = requiredObject(origin, "range");
      BodyOrigin value =
          new BodyOrigin(
              bodyRef,
              optionalText(range, "text", null),
              firstPresent(optionalText(range, "path", null), optionalText(origin, "path", null)),
              sourceHash(range),
              optionalNonnegativeInteger(range, "startOffsetUtf16"));
      if (values.putIfAbsent(bodyRef, value) != null) {
        throw invalid("duplicate body origin");
      }
    }
    return Map.copyOf(values);
  }

  private static Map<String, ReadingBlock> readingBlocks(
      ObjectNode sourceMap,
      Map<String, Body> originalBodies,
      Map<String, BodyOrigin> origins,
      Map<String, Locator> locators) {
    Map<String, ReadingBlock> values = new LinkedHashMap<>();
    for (JsonNode node : requiredArray(sourceMap, "readingBlocks")) {
      ObjectNode block = requiredObject(node, "reading block");
      String sourceRef = requiredText(block, "sourceRef");
      String blockRef = requiredText(block, "blockRef");
      String bodyRef = requiredText(block, "bodyRef");
      String originalBodyRef = requiredText(block, "originalBodyRef");
      ObjectNode range = requiredObject(block, "sourceRange");
      String rangeBodyRef = optionalText(range, "bodyRef", originalBodyRef);
      if (!originalBodyRef.equals(rangeBodyRef)) {
        throw invalid("reading block source range has a different original body");
      }
      BodyOrigin origin = origins.get(originalBodyRef);
      Locator locator = locators.get(sourceRef);
      Body original = originalBodies.get(originalBodyRef);
      if (original == null) {
        String text =
            firstPresent(
                origin == null ? null : origin.text(), locator == null ? null : locator.text());
        if (text == null) {
          throw invalid("reading block references an unavailable original body");
        }
        original = new Body(originalBodyRef, originalBodyRef, "", text);
        originalBodies.put(originalBodyRef, original);
      }
      int projectedStart = requiredNonnegativeInteger(range, "projectedStartOffsetUtf16");
      int length = requiredPositiveInteger(range, "lengthUtf16");
      String path =
          firstPresent(
              optionalText(range, "path", null),
              origin == null ? null : origin.path(),
              locator == null ? null : locator.path());
      String sha256 =
          firstPresent(
              sourceHash(range),
              origin == null ? null : origin.sha256(),
              locator == null ? null : locator.sha256());
      Integer explicitSourceStart = optionalNonnegativeInteger(range, "sourceStartOffsetUtf16");
      Integer sourceBase =
          origin != null && origin.startOffsetUtf16() != null
              ? origin.startOffsetUtf16()
              : locator == null ? null : locator.startOffsetUtf16();
      if (path == null || sha256 == null || (explicitSourceStart == null && sourceBase == null)) {
        throw invalid("reading block has no registered physical source range");
      }
      ReadingBlock value =
          new ReadingBlock(
              sourceRef,
              blockRef,
              bodyRef,
              originalBodyRef,
              projectedStart,
              explicitSourceStart == null ? sourceBase + projectedStart : explicitSourceStart,
              length,
              path,
              sha256);
      String key = registrationKey(sourceRef, blockRef);
      if (values.putIfAbsent(key, value) != null) {
        throw invalid("duplicate reading block registration");
      }
    }
    return Map.copyOf(values);
  }

  private static Map<String, Locator> locators(ObjectNode sourceMap) {
    JsonNode rows = sourceMap.get("sourceLocators");
    if (rows == null) {
      return Map.of();
    }
    if (!(rows instanceof ArrayNode array)) {
      throw invalid("sourceLocators must be an array");
    }
    Map<String, Locator> values = new LinkedHashMap<>();
    for (JsonNode node : array) {
      ObjectNode locator = requiredObject(node, "source locator");
      String sourceRef = requiredText(locator, "unitRef");
      ObjectNode range = requiredObject(locator, "range");
      String sha256 = firstPresent(sourceHash(range), sourceHash(locator));
      if (sha256 == null) {
        throw invalid("source locator has no source hash");
      }
      Locator value =
          new Locator(
              requiredText(locator, "path"),
              sha256,
              requiredNonnegativeInteger(range, "startOffsetUtf16"),
              requiredPositiveInteger(range, "lengthUtf16"),
              optionalText(range, "text", null));
      if (values.putIfAbsent(sourceRef, value) != null) {
        throw invalid("duplicate source locator");
      }
    }
    return Map.copyOf(values);
  }

  private static void verifyContinuousBody(
      Body body, ReadingBlock reading, Map<String, Body> originalBodies) {
    if (!body.originalBodyRef().equals(reading.originalBodyRef())) {
      throw invalid("body and reading block have different original bodies");
    }
    Body original = originalBodies.get(reading.originalBodyRef());
    int start = reading.projectedStartOffsetUtf16();
    int end = start + reading.lengthUtf16();
    if (end > original.text().length()
        || !body.text().equals(original.text().substring(start, end))) {
      throw invalid("reading block is not a continuous registered body segment");
    }
  }

  private static void verifyLocator(ReadingBlock reading, Locator locator) {
    if (locator == null) {
      return;
    }
    int sourceEnd = reading.sourceStartOffsetUtf16() + reading.lengthUtf16();
    int locatorEnd = locator.startOffsetUtf16() + locator.lengthUtf16();
    if (!reading.path().equals(locator.path())
        || !reading.sha256().equals(locator.sha256())
        || reading.sourceStartOffsetUtf16() < locator.startOffsetUtf16()
        || sourceEnd > locatorEnd) {
      throw invalid("reading block is outside its registered source locator");
    }
  }

  private static String registrationKey(String sourceRef, String blockRef) {
    return sourceRef + '\u0000' + blockRef;
  }

  private static void strings(ArrayNode target, List<String> values) {
    values.forEach(target::add);
  }

  private static ArrayNode requiredArray(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (!(value instanceof ArrayNode array)) {
      throw invalid(field + " must be an array");
    }
    return array;
  }

  private static ObjectNode requiredObject(JsonNode value, String description) {
    if (!(value instanceof ObjectNode object)) {
      throw invalid(description + " must be an object");
    }
    return object;
  }

  private static ObjectNode requiredObject(ObjectNode parent, String field) {
    return requiredObject(parent.get(field), field);
  }

  private static String requiredText(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw invalid(field + " must be nonblank text");
    }
    return value.textValue();
  }

  private static String optionalText(ObjectNode parent, String field, String fallback) {
    JsonNode value = parent.get(field);
    if (value == null || value.isNull()) {
      return fallback;
    }
    if (!value.isTextual() || value.textValue().isBlank()) {
      throw invalid(field + " must be nonblank text when supplied");
    }
    return value.textValue();
  }

  private static int requiredNonnegativeInteger(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null
        || !value.isIntegralNumber()
        || !value.canConvertToInt()
        || value.intValue() < 0) {
      throw invalid(field + " must be a nonnegative integer");
    }
    return value.intValue();
  }

  private static Integer optionalNonnegativeInteger(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || value.isNull()) {
      return null;
    }
    if (!value.isIntegralNumber() || !value.canConvertToInt() || value.intValue() < 0) {
      throw invalid(field + " must be a nonnegative integer when supplied");
    }
    return value.intValue();
  }

  private static int requiredPositiveInteger(ObjectNode parent, String field) {
    int value = requiredNonnegativeInteger(parent, field);
    if (value < 1) {
      throw invalid(field + " must be a positive integer");
    }
    return value;
  }

  private static String requiredHash(ObjectNode parent, String field) {
    String value = requiredText(parent, field);
    if (!value.matches("[0-9a-f]{64}")) {
      throw invalid(field + " must be a lowercase SHA-256");
    }
    return value;
  }

  private static String sourceHash(ObjectNode value) {
    String sourceSha256 = optionalHash(value, "sourceSha256");
    return sourceSha256 == null ? optionalHash(value, "sha256") : sourceSha256;
  }

  private static String optionalHash(ObjectNode parent, String field) {
    JsonNode value = parent.get(field);
    if (value == null || value.isNull()) {
      return null;
    }
    if (!value.isTextual() || !value.textValue().matches("[0-9a-f]{64}")) {
      throw invalid(field + " must be a lowercase SHA-256 when supplied");
    }
    return value.textValue();
  }

  private static String firstPresent(String... values) {
    for (String value : values) {
      if (value != null) {
        return value;
      }
    }
    return null;
  }

  private static List<String> textArray(ObjectNode parent, String field) {
    List<String> values = new ArrayList<>();
    LinkedHashSet<String> distinct = new LinkedHashSet<>();
    for (JsonNode value : requiredArray(parent, field)) {
      if (!value.isTextual() || value.textValue().isBlank() || !distinct.add(value.textValue())) {
        throw invalid(field + " must contain distinct nonblank texts");
      }
      values.add(value.textValue());
    }
    return List.copyOf(values);
  }

  private static IllegalArgumentException invalid(String message) {
    return new IllegalArgumentException("ontology refinement material is invalid: " + message);
  }

  private record Body(String bodyRef, String originalBodyRef, String language, String text) {}

  private record BodyOrigin(
      String bodyRef, String text, String path, String sha256, Integer startOffsetUtf16) {}

  private record ReadingBlock(
      String sourceRef,
      String blockRef,
      String bodyRef,
      String originalBodyRef,
      int projectedStartOffsetUtf16,
      int sourceStartOffsetUtf16,
      int lengthUtf16,
      String path,
      String sha256) {
    boolean containsProjectedRange(int start, int end) {
      return start >= projectedStartOffsetUtf16 && end <= projectedStartOffsetUtf16 + lengthUtf16;
    }
  }

  private record Locator(
      String path, String sha256, int startOffsetUtf16, int lengthUtf16, String text) {}

  private static final class PhysicalLocation {
    private final String path;
    private final String sha256;
    private final int projectedStartOffsetUtf16;
    private final int startOffsetUtf16;
    private final int sourceStartOffsetUtf16;
    private final int lengthUtf16;
    private final LinkedHashSet<String> sourceRefs = new LinkedHashSet<>();
    private final LinkedHashSet<String> blockRefs = new LinkedHashSet<>();
    private final LinkedHashSet<String> registeredHints = new LinkedHashSet<>();

    private PhysicalLocation(
        String path,
        String sha256,
        int projectedStartOffsetUtf16,
        int sourceStartOffsetUtf16,
        int lengthUtf16) {
      this.path = path;
      this.sha256 = sha256;
      this.projectedStartOffsetUtf16 = projectedStartOffsetUtf16;
      this.startOffsetUtf16 = sourceStartOffsetUtf16;
      this.sourceStartOffsetUtf16 = sourceStartOffsetUtf16;
      this.lengthUtf16 = lengthUtf16;
    }

    private void add(String sourceRef, String blockRef) {
      sourceRefs.add(sourceRef);
      blockRefs.add(blockRef);
      registeredHints.add(sourceRef + "#" + blockRef);
    }

    private LinkedHashSet<String> registeredHints() {
      return registeredHints;
    }

    private ObjectNode toJson(String originalHint) {
      ObjectNode value = JSON.objectNode();
      value.put("path", path);
      value.put("sha256", sha256);
      value.put("projectedStartOffsetUtf16", projectedStartOffsetUtf16);
      value.put("startOffsetUtf16", startOffsetUtf16);
      value.put("sourceStartOffsetUtf16", sourceStartOffsetUtf16);
      value.put("lengthUtf16", lengthUtf16);
      value.put("blockRef", blockRefs.iterator().next());
      strings(value.putArray("sourceRefs"), List.copyOf(sourceRefs));
      strings(value.putArray("blockRefs"), List.copyOf(blockRefs));
      strings(value.putArray("registeredHints"), List.copyOf(registeredHints));
      if (originalHint != null) {
        value.put("originalHint", originalHint);
      }
      return value;
    }
  }
}
