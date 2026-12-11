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
import java.util.regex.Pattern;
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
  static final String FROZEN_ENDPOINT_USE_ORIGINS = "frozen-endpoint-definitions-with-use-origins";
  private static final List<String> RELATION_SET_ENDPOINT_CLAIM_FIELDS =
      List.of("businessName","meaning","discriminator","conditions","role","modelingKind","evidence");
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
  public static final String EXISTING_CLAIM_CONTRACT = "existing-claims-with-program-located-evidence";
  public static final String PROGRAM_MATERIAL_CONTRACT = "existing-claims-with-program-material-menu";
  public static final String READING_DRIVEN_CLAIM_CONTRACT = "ontology-reading-driven-claim-review";
  public static final String PRECISE_SECOND_READING_CONTRACT = "ontology-precise-second-reading";
  public static final String SOURCE_SCOPE_INDEPENDENT_READING_CONTRACT = "ontology-source-scope-independent-reading";
  public static final String SOURCE_SCOPE_STANDALONE_RECIPE = "source-scope-reading-task-slot";
  public static final String SOURCE_SCOPE_STANDALONE_PROMPT =
      "/prompts/evidence-ontology/source-scope-independent-reading/standalone-task.zh.txt";
  private static final Pattern FOCUS_QUESTION_LINE_BREAK = Pattern.compile("\\R");
  public static final String SAVED_MODEL_WITH_NATIVE_RECORD_REFS = "saved-model-with-native-record-refs";
  public static final String SAVED_MODEL_WITH_ENDPOINT_DEFINITIONS =
      "saved-model-with-native-record-refs-and-endpoint-definitions";

  public static boolean supportsOrdinaryInputRepresentation(String representation) {
    return SAVED_MODEL_WITH_NATIVE_RECORD_REFS.equals(representation)
        || SAVED_MODEL_WITH_ENDPOINT_DEFINITIONS.equals(representation);
  }

  private OntologyRefinementMaterial() {}

  /** Prepare the bounded live protocol. The source map stays outside the model input. */
  public static OntologyRefinementInput.PreparedRead prepareScopedLive(
      String stage, ObjectNode input, ObjectNode sourceMap) {
    if (usesSourceScopeIndependentReading(sourceMap)) return prepareSourceScopeIndependentReading(stage,input,sourceMap);
    if (usesPreciseSecondReading(sourceMap)) return preparePreciseSecondReading(stage, input, sourceMap);
    if (sourceMap.has("ordinaryInputRepresentation")) usesSavedModelOrdinaryInput(sourceMap);
    if (usesRelationSetRepair(sourceMap)) return prepareRelationSetRepair(stage,input,sourceMap);
    if (usesReadOnlyClaimReview(sourceMap)) return prepareExistingClaimReview(stage, input, sourceMap);
    if ("issue-guided-native-repair".equals(sourceMap.at("/scopedReadingTask/protocolVersion").asText()))
      return prepareNativeRepair(stage, input, sourceMap);
    if (Set.of("native-first-reading-review", "issue-guided-native-review")
        .contains(sourceMap.path("scopedReadingTask").path("protocolVersion").asText()))
      return prepareNativeReview(stage, input, sourceMap);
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
      ObjectNode verdict = closed("decision", enumeration(List.of("ACCEPT", "REJECT", "NEEDS_SOURCE")),
          "reason", string(), "evidence", array(scopedDef("evidence")));
      defs.set("verdict", verdict);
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

  static boolean usesRelationSetRepair(JsonNode map) {
    if(!map.has("nativeRelationRepairMode"))return false;
    if(!"reviewed-relation-set-replacement".equals(map.path("nativeRelationRepairMode").asText()))throw invalid("unknown relation repair mode");
    return true;
  }

  /** Explicit new CHECK contract; absence retains the historical whole-set contract. */
  private static boolean boundRelationSetEvidenceReview(JsonNode map) {
    if (!map.has("nativeRelationSetCheckMode")) return false;
    if (!Set.of("review-bound-source-evidence","review-bound-source-evidence-by-local-claim")
        .contains(map.path("nativeRelationSetCheckMode").asText()))
      throw invalid("unknown relation set check mode");
    return true;
  }

  private static boolean localRelationSetClaimReview(JsonNode map) {
    return "review-bound-source-evidence-by-local-claim".equals(map.path("nativeRelationSetCheckMode").asText());
  }

  private static boolean relationSetPrivateValidationProjection(JsonNode map,String stage) {
    if(!map.has("nativeRelationSetModelProjection"))return false;
    if(!Set.of("semantic-claims-with-private-validation-state","semantic-claims-with-scoped-validation-issues")
        .contains(map.path("nativeRelationSetModelProjection").asText())
        ||!"CHECK".equals(stage)||!localRelationSetClaimReview(map))throw invalid("relation set model projection differs");
    return true;
  }

  private static ObjectNode relationSetReplacementSubject(ObjectNode current,JsonNode coverage) {
    ObjectNode subject=JSON.objectNode()
        .put("subject", "INDEPENDENTLY_ACCEPTED_SUBGRAPH")
        .put("atomicSelection", "Only items with an independent atomic ACCEPT enter the proposed replacement")
        .put("facetOwners", "Every owner of an accepted facet must be an accepted relation")
        .put("coverage", "For each original field, judge whether the accepted statement keys sufficiently preserve or correct its original claim")
        .put("rejectedExtras", "Unneeded rejected new items remain candidates and do not enter the replacement")
        .put("retainedUnknowns", "Original unknown and unreviewed facets are retained without upgrading their status");
    ArrayNode retained=subject.putArray("retainedOriginalFieldPaths");
    for(String field:List.of("nature","limitations"))
      if(current.has(field)&&"RETAINED_UNRESOLVED".equals(coverage.path("/"+field).path("disposition").asText()))retained.add("/"+field);
    return subject;
  }

  private static OntologyRefinementInput.PreparedRead prepareRelationSetRepair(String stage,ObjectNode supplied,ObjectNode map) {
    if(!Set.of("CORRECT","CHECK").contains(stage)||!"issue-guided-native-repair".equals(map.at("/scopedReadingTask/protocolVersion").asText()))throw invalid("relation set stage");
    var target=OntologyRecordCorrectionPolicy.reopenNativeRelationSet(requiredObject(map,"nativeRelationSetPolicy"));ObjectNode policy=target.toJson(),base=target.basePolicy();
    boolean boundReview=boundRelationSetEvidenceReview(map);
    boolean localReview=localRelationSetClaimReview(map);
    boolean privateValidation=relationSetPrivateValidationProjection(map,stage);
    if(boundReview&&(!"CHECK".equals(stage)||!target.sharesSourceQuotes()))throw invalid("bound relation set evidence review requires shared-source CHECK");
    if(!base.equals(map.path("nativeRepairPolicy")))throw invalid("relation set original policy drift");
    ObjectNode input=supplied.deepCopy();Set<String> allowed=new LinkedHashSet<>(Set.of("schemaVersion","taskRef","scopeRef","sourceBasis","records","questions","acceptedRecords","allowedChanges","sourceUnits","codeUnits","sourceMenu","taskContexts","knownIssues","originalEndpointReadback","currentRelationSet","citationContexts","recordContexts","originalActualUseReadback","actualRelationReadbacks"));
    if(target.sharesSourceQuotes())restoreRelationSetSourceQuotes(input);
    if("CORRECT".equals(stage))allowed.addAll(Set.of("priorProposal","errors","lockedRecordRefs"));else allowed.addAll(Set.of("actualProposal","atoms"));
    if(boundReview)allowed.add("replacementSubject");
    if(localReview)allowed.add("endpointClaimContexts");
    var fields=input.fieldNames();while(fields.hasNext())if(!allowed.contains(fields.next()))throw invalid("relation set input field");
    if(!"ontology-native-relation-set-material".equals(input.path("schemaVersion").asText())||!stage.equals(map.at("/scopedReadingTask/stage").asText())||!input.path("taskRef").equals(map.at("/scopedReadingTask/taskKey"))||!input.path("scopeRef").equals(map.at("/scopedReadingTask/scopeRef")))throw invalid("relation set binding drift");
    ObjectNode current=null;Map<String,ObjectNode> records=new LinkedHashMap<>();for(JsonNode row:input.path("records")){String ref=requiredText(scopedRow(row),"recordRef");if(records.putIfAbsent(ref,scopedRow(row))!=null)throw invalid("relation set duplicate record");if(ref.equals(target.recordRef()))current=requiredObject(scopedRow(row),"value");}
    if(current==null||!nativeMaterialHash(current).equals(base.path("currentPreimageSha256").asText())||input.path("questions").size()!=1)throw invalid("relation set current record drift");
    target.verifyMaterialSources(input);
    for(JsonNode ref:policy.path("operationRefs"))if(!records.containsKey(ref.asText())||!"actions".equals(records.get(ref.asText()).path("category").asText()))throw invalid("relation set operation definition absent");
    for(JsonNode q:input.path("questions"))if(q.path("targetRefs").size()!=1||!target.recordRef().equals(q.at("/targetRefs/0").asText())||!textArray(scopedRow(q),"operationRefs").containsAll(textArray(policy,"operationRefs")))throw invalid("relation set question scope");
    ObjectNode endpoints=JSON.objectNode();for(String role:List.of("fromEntityRef","toEntityRef")) {
      String ref=null;for(JsonNode candidate:base.path("endpointCandidates"))if(current.path(role).equals(candidate.path("nativeRef"))){if(ref!=null)throw invalid("relation set endpoint ambiguous");ref=candidate.path("recordRef").asText();}
      if(ref==null||!records.containsKey(ref))throw invalid("relation set endpoint definition absent");endpoints.put(role,ref);
    }
    if(input.has("originalEndpointReadback")&&!input.path("originalEndpointReadback").equals(endpoints))throw invalid("relation set endpoint readback drift");input.set("originalEndpointReadback",endpoints);
    bindRelationSetReadback(input,"citationContexts",nativeCitationContexts(input,map));
    if(nativeRecordContextsSelected(map))bindRelationSetReadback(input,"recordContexts",nativeRecordContexts(input,map),privateValidation,map);
    else if(input.has("recordContexts"))throw invalid("relation set undeclared record contexts");
    bindRelationSetReadback(input,"originalActualUseReadback",nativeActualUseReadback(current,input));
    ObjectNode defs=JSON.objectNode();ArrayNode alternatives=JSON.arrayNode();for(JsonNode unit:base.path("citationUnits"))alternatives.add(closed("unitRef",constant(unit.path("unitRef").asText()),"startLine",JSON.objectNode().put("type","integer").put("const",unit.path("startLine").asInt()),"endLine",JSON.objectNode().put("type","integer").put("const",unit.path("endLine").asInt())));
    if(target.programLocatedUnits()) {
      List<String> refs=new ArrayList<>();for(JsonNode unit:base.path("citationUnits"))refs.add(unit.path("unitRef").asText());
      ObjectNode choice=JSON.objectNode();ArrayNode chunks=choice.putArray("anyOf");for(int offset=0;offset<refs.size();offset+=250)chunks.add(finiteEnum(refs.subList(offset,Math.min(offset+250,refs.size()))));
      defs.set("setEvidence",closed("unitRef",choice));
    } else defs.set("setEvidence",groupCompleteNativeProgramRanges(JSON.objectNode().set("anyOf",alternatives)));
    ObjectNode evidence=JSON.objectNode().put("$ref","#/$defs/setEvidence"),key=string().put("pattern","^[A-Za-z][A-Za-z0-9_-]{0,31}$");
    List<String> endpointIds=new ArrayList<>();for(JsonNode e:base.path("endpointCandidates")){if(!records.containsKey(e.path("recordRef").asText()))throw invalid("relation set candidate definition absent");endpointIds.add(e.path("recordRef").asText());}
    ObjectNode carrier=JSON.objectNode();carrier.putArray("anyOf").add(closed("state",constant("KNOWN"),"expression",string(),"scopeExpression",string(),"reason",JSON.objectNode().put("type","null"),"evidence",array(evidence).put("minItems",1)))
        .add(closed("state",constant("UNKNOWN"),"expression",JSON.objectNode().put("type","null"),"scopeExpression",nullable(string()),"reason",string(),"evidence",array(evidence)));
    ObjectNode fact=closed("kind",constant("RELATION_FACT"),"targetRef",constant(target.recordRef()),"localKey",key,"fromRef",finiteEnum(endpointIds),"toRef",finiteEnum(endpointIds),
        "relationKind",enumeration(List.of("REFERENCE","ASSOCIATION","PART_WHOLE","CONTAINS","PARTICIPATES_IN","GENERALIZATION","OTHER","UNKNOWN")),"businessName",string(),"meaning",string(),"mechanism",string(),"nature",enumeration(List.of("SOURCE_IMPLEMENTATION","BUSINESS_INTENT","UNKNOWN")),"scope",string(),"scopeRefs",array(finiteEnum(textArray(policy,"scopeRefs"))).put("minItems",1),"carrier",carrier,"limitations",array(string()),"evidence",array(evidence).put("minItems",1));
    ObjectNode operations=policy.path("operationRefs").isEmpty()?array(string()).put("maxItems",0):array(finiteEnum(textArray(policy,"operationRefs")));
    ObjectNode facet=closed("kind",constant("RELATION_FACET"),"targetRef",constant(target.recordRef()),"localKey",key,"facet",enumeration(List.of("CONNECTION","CONSTRAINT","CONDITION","ACTION","RESULT")),"scopeKind",enumeration(List.of("PER_RELATION","RELATION_SET")),"ownerKeys",array(key).put("minItems",1),"scope",string(),"text",string(),"expression",string(),"meaning",string(),"operationRefs",operations,"connections",array(closed("sourceField",string(),"targetField",string(),"meaning",string())),"evidence",array(evidence).put("minItems",1));
    ObjectNode statements=JSON.objectNode();statements.putArray("anyOf").add(fact).add(facet);
    ObjectNode items=JSON.objectNode();ArrayNode itemChoices=items.putArray("anyOf");itemChoices.add(closed("mode",constant("NEW_STATEMENT"),"statement",statements));
    if(!policy.path("acceptedItems").isEmpty()){List<String> refs=new ArrayList<>();for(JsonNode row:policy.path("acceptedItems"))refs.add(row.path("itemRef").asText());itemChoices.add(closed("mode",constant("REUSE_EXISTING"),"existingItemRef",finiteEnum(refs)));}
    ObjectNode coverageFields=JSON.objectNode();current.fieldNames().forEachRemaining(field->{if(!Set.of("optional","cardinality").contains(field))coverageFields.set("/"+field,closed("disposition",enumeration(List.of("MAPPED","CORRECTED_WITH_EVIDENCE","RETAINED_UNRESOLVED")),"statementKeys",array(string()),"reason",string()));});
    ObjectNode answer=closed("outcome",enumeration(List.of("PROPOSE","NEEDS_SOURCE","UNRESOLVED")),"items",array(items),"missingSources",array(string()),"originalCoverage",closedMap(coverageFields));
    List<String> questions=scopedKeys(input,"questions","questionRef");String task=requiredText(input,"taskRef");ObjectNode proposalSchema=closed("schemaVersion",constant(target.programLocatedUnits()?"ontology-native-relation-set-response-with-unit-references":"ontology-native-relation-set-response"),"taskRef",constant("CHECK".equals(stage)?requiredText(requiredObject(input,"actualProposal"),"taskRef"):task),"questionAnswers",atomicFixedMap(questions,answer));proposalSchema.set("$defs",defs.deepCopy());
    ObjectNode schema=proposalSchema;
    if("CHECK".equals(stage)){
      ObjectNode proposal=requiredObject(input,"actualProposal");if(!com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(proposalSchema).validate(proposal).isEmpty()||!scopedLiveAtoms(proposal).equals(input.path("atoms")))throw invalid("relation set actual proposal drift");
      ObjectNode after=target.materialize(current,proposal,input);if(input.has("currentRelationSet")&&!input.path("currentRelationSet").equals(after))throw invalid("relation set afterimage drift");input.set("currentRelationSet",after);
      ObjectNode readbacks=JSON.objectNode();for(JsonNode relation:after.path("relations"))readbacks.set(relation.path("localKey").asText(),nativeActualUseReadback(scopedRow(relation.path("definition")),input));
      bindRelationSetReadback(input,"actualRelationReadbacks",readbacks);
      schema=closed("schemaVersion",constant(target.programLocatedUnits()?"ontology-native-relation-set-check-with-unit-references":"ontology-native-relation-set-check-response"),"taskRef",constant(task),"atomicReviews",atomicFixedMap(scopedKeys(input,"atoms","atomRef"),closed("decision",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"reason",string(),"evidence",array(evidence))),"unansweredRequirements",atomicFixedMap(questions,array(closed("originalFragment",string(),"explanation",string()))),"replacementReview",closed("decision",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"reason",string(),"remainingIssues",array(string())));schema.set("$defs",defs.deepCopy());
      ObjectNode roles=JSON.objectNode();for(JsonNode relation:after.path("relations"))roles.set(relation.path("localKey").asText(),closed("endpoints",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"fieldDirection",enumeration("REFERENCE".equals(relation.at("/definition/relationKind").asText())?List.of("ACCEPT","REJECT","NEEDS_SOURCE"):List.of("ACCEPT","REJECT","NEEDS_SOURCE","NOT_APPLICABLE")),"conditions",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"evidenceSupport",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"reason",string(),"evidence",array(evidence).put("minItems",1)));
      ObjectNode coverage=JSON.objectNode();after.path("originalCoverage").fieldNames().forEachRemaining(k->coverage.set(k,closed("decision",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"reason",string())));
      addProperty(requiredObject(schema,"properties"),(ArrayNode)schema.path("required"),"relationReviews",closedMap(roles));
      addProperty(requiredObject(schema,"properties"),(ArrayNode)schema.path("required"),"coverageReviews",closedMap(coverage));
      if(boundReview) {
        ObjectNode subject=relationSetReplacementSubject(current,after.path("originalCoverage"));
        if(localReview)subject.put("atomicReviewKeyBasis","ACTUAL_PROPOSAL_LOCAL_KEY_OR_EXISTING_ITEM_REF")
            .put("atomicSelection","Select each exact statement.localKey, or existingItemRef for REUSE_EXISTING, from actualProposal; do not associate verdicts by position or by a different claim");
        bindRelationSetReadback(input,"replacementSubject",subject);
        if(localReview)bindRelationSetReadback(input,"endpointClaimContexts",relationSetEndpointClaimContexts(input,map,target,after),privateValidation,map);
        requiredObject(requiredObject(schema,"properties"),"schemaVersion")
            .put("const",localReview?"ontology-native-relation-set-check-by-local-claim":"ontology-native-relation-set-check-response-with-bound-source-evidence");
        if(localReview) {
          List<String> claimKeys=new ArrayList<>();Set<String> distinct=new HashSet<>();
          ObjectNode contract=JSON.objectNode().put("schemaVersion","ontology-native-relation-set-check-by-local-claim");
          for(JsonNode atom:input.path("atoms")) {
            String claimKey=OntologyRecordCorrectionPolicy.relationSetReviewKey(contract,atom);
            if(claimKey.isBlank()||!distinct.add(claimKey))throw invalid("relation set review claim key is not unique");
            claimKeys.add(claimKey);
          }
          requiredObject(schema,"properties").set("atomicReviews",atomicFixedMap(claimKeys,
              closed("decision",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"reason",string())));
        }
        for(JsonNode verdict:schema.at("/properties/atomicReviews/properties"))removeClosedProperty(scopedRow(verdict),"evidence");
        for(JsonNode verdict:schema.at("/properties/relationReviews/properties"))removeClosedProperty(scopedRow(verdict),"evidence");
        ((ObjectNode)schema.path("$defs")).remove("setEvidence");
        ObjectNode whole=scopedRow(schema.at("/properties/replacementReview"));
        addProperty(requiredObject(whole,"properties"),(ArrayNode)whole.path("required"),"subject",constant("INDEPENDENTLY_ACCEPTED_SUBGRAPH"));
        List<String> keys=new ArrayList<>();
        for(JsonNode atom:input.path("atoms"))if(atom.at("/value/statement/localKey").isTextual())keys.add(atom.at("/value/statement/localKey").asText());
        ObjectNode selectedKeys=(keys.isEmpty()?array(string()).put("maxItems",0):array(finiteEnum(keys))).put("minItems",0);
        var coverageEntries=schema.at("/properties/coverageReviews/properties").fields();
        while(coverageEntries.hasNext()) {
          var entry=coverageEntries.next();ObjectNode verdict=scopedRow(entry.getValue()),choices=selectedKeys.deepCopy();
          if(localReview) {
            List<String> ownKeys=new ArrayList<>();for(JsonNode ownKey:after.path("originalCoverage").path(entry.getKey()).path("statementKeys"))ownKeys.add(ownKey.asText());
            choices=(ownKeys.isEmpty()?array(string()).put("maxItems",0):array(finiteEnum(ownKeys))).put("minItems",0);
          }
          addProperty(requiredObject(verdict,"properties"),(ArrayNode)verdict.path("required"),"acceptedStatementKeys",choices);
        }
      }
    } else if(input.has("currentRelationSet")||input.has("actualRelationReadbacks"))throw invalid("unexpected relation set afterimage");
    schema.put("$schema","https://json-schema.org/draft/2020-12/schema");shareRepeatedStringEnums(schema,true);requireLocalSchemaReferences(schema,schema);if(nativeSchemaEnumValueCount(schema)>1000)throw invalid("relation set schema enum capacity exceeded");
    String prompt=relationSetPrompt(stage.toLowerCase(java.util.Locale.ROOT)+".zh.txt")+"\n\n"+relationSetPrompt("output.zh.txt");
    ObjectNode presented=target.sharesSourceQuotes()?presentRelationSetSourceQuotes(input):input;
    if(privateValidation) {
      // The shared-quote projection already owns its copy; never mutate full PreparedRead.input.
      if(presented==input)presented=input.deepCopy();
      projectRelationSetPrivateValidationState(presented,input,map);
    }
    var request=new StructuredModelRequest(task,"CORRECT".equals(stage)?"ONTOLOGY_SCOPED_CORRECTION":"ONTOLOGY_SCOPED_CHECK",prompt,CANONICAL.encodeCanonical(presented),CANONICAL.encodeCanonical(schema),MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request,input,schema,map,request.presentedUtf8Bytes());
  }

  private static void bindRelationSetReadback(ObjectNode input,String field,JsonNode computed) {
    if(input.has(field)&&!input.path(field).equals(computed))throw invalid("relation set generated context drift: "+field);
    input.set(field,computed);
  }

  private static void bindRelationSetReadback(ObjectNode input,String field,JsonNode computed,boolean privateValidation,ObjectNode map) {
    if(!privateValidation||!input.has(field)||input.path(field).equals(computed)) {
      bindRelationSetReadback(input,field,computed);return;
    }
    ObjectNode projection=JSON.objectNode();projection.set(field,computed.deepCopy());
    projectRelationSetPrivateValidationState(projection,input,map);
    if(!input.path(field).equals(projection.path(field)))throw invalid("relation set generated context drift: "+field);
    input.set(field,computed);
  }

  /** Only generated validation labels stay private; actual claims, issues and literal facts remain. */
  private static void projectRelationSetPrivateValidationState(ObjectNode presented,ObjectNode trustedInput,ObjectNode map) {
    boolean scoped="semantic-claims-with-scoped-validation-issues".equals(map.path("nativeRelationSetModelProjection").asText());
    Map<String,ObjectNode> endpoints=new LinkedHashMap<>();
    if(scoped) {
      Map<String,ObjectNode> records=new LinkedHashMap<>();
      for(JsonNode row:trustedInput.path("records"))records.put(row.path("recordRef").asText(),scopedRow(row));
      for(JsonNode atom:scopedLiveAtoms(requiredObject(trustedInput,"actualProposal"))) {
        JsonNode statement=atom.at("/value/statement");
        if(!"RELATION_FACT".equals(statement.path("kind").asText()))continue;
        for(String role:List.of("fromRef","toRef")) {
          String ref=statement.path(role).asText();ObjectNode record=records.get(ref);
          if(record==null)throw invalid("relation set projected endpoint absent");endpoints.put(ref,record);
        }
      }
    }
    for(JsonNode raw:presented.path("endpointClaimContexts")) {
      ObjectNode context=scopedRow(raw);context.remove("semanticAcceptance");
      for(JsonNode evidence:context.path("claimEvidence"))
        for(JsonNode position:evidence.path("locations"))scopedRow(position).remove("semanticAcceptance");
      ObjectNode endpoint=endpoints.get(context.path("recordRef").asText());
      if(scoped&&endpoint!=null&&context.path("knownIssues").isArray()) {
        ArrayNode visible=JSON.arrayNode();for(JsonNode issue:context.path("knownIssues"))
          if(keepRelationSetEndpointClaimIssue(issue.path("issue"),endpoint))visible.add(issue);
        context.set("knownIssues",visible);
      }
    }
    var contexts=presented.path("recordContexts").fields();while(contexts.hasNext()) {
      var entry=contexts.next();ObjectNode context=scopedRow(entry.getValue());context.remove("qualification");
      if(context.path("candidateState").isObject())scopedRow(context.path("candidateState")).remove("recordValidationState");
      ObjectNode endpoint=endpoints.get(entry.getKey());
      if(scoped&&endpoint!=null&&context.at("/candidateState/knownIssues").isArray()) {
        ArrayNode visible=JSON.arrayNode();for(JsonNode issue:context.at("/candidateState/knownIssues"))
          if(keepRelationSetEndpointClaimIssue(issue,endpoint))visible.add(issue);
        scopedRow(context.path("candidateState")).set("knownIssues",visible);
      }
    }
  }

  /** Unknown paths stay visible; only a known, disjoint generated diagnostic is private. */
  private static boolean keepRelationSetEndpointClaimIssue(JsonNode issue,ObjectNode record) {
    boolean direct=record.path("nativeRef").isObject();
    JsonNode nativeRef=direct?record.path("nativeRef"):record.at("/value/nativeRef");
    JsonNode definition=direct?record.path("value"):record.at("/value/definition");
    String owner=nativeRef.path("path").asText(),path=issue.path("fieldPath").asText();
    if(owner.isBlank()||path.equals(owner)||!path.startsWith(owner+"/"))return true;
    String relative=path.substring(owner.length());
    try {if(relative.equals("/")||definition.at(relative).isMissingNode())return true;}
    catch(IllegalArgumentException unknown){return true;}
    for(String field:RELATION_SET_ENDPOINT_CLAIM_FIELDS) {
      String claim="/"+field;
      if(relative.equals(claim)||relative.startsWith(claim+"/")||claim.startsWith(relative+"/"))return true;
    }
    return false;
  }

  private static void removeClosedProperty(ObjectNode schema,String field) {
    requiredObject(schema,"properties").remove(field);
    ArrayNode required=JSON.arrayNode();
    for(JsonNode name:schema.path("required"))if(!field.equals(name.asText()))required.add(name);
    schema.set("required",required);
  }

  /** A claim-scoped readback, not acceptance of an endpoint's unrelated behavior or old context. */
  private static ObjectNode relationSetEndpointClaimContexts(ObjectNode input,ObjectNode map,
      OntologyRecordCorrectionPolicy.NativeRelationSetTarget target,ObjectNode after) {
    Map<String,ObjectNode> records=new LinkedHashMap<>();
    for(JsonNode row:input.path("records"))records.put(row.path("recordRef").asText(),scopedRow(row));
    Map<String,ArrayNode> uses=new LinkedHashMap<>();
    for(JsonNode relation:after.path("relations"))for(String role:List.of("fromRef","toRef")) {
      String ref=relation.path("definition").path(role).asText();
      uses.computeIfAbsent(ref,k->JSON.arrayNode()).addObject()
          .put("localKey",relation.path("localKey").asText()).put("role",role);
    }
    ObjectNode contextInput=JSON.objectNode();ArrayNode selected=contextInput.putArray("records");
    for(String ref:uses.keySet()) {
      ObjectNode row=records.get(ref);if(row==null)throw invalid("relation set selected endpoint absent");selected.add(row);
    }
    contextInput.set("taskContexts",input.path("taskContexts"));
    ObjectNode origins=nativeRecordContexts(contextInput,map),result=JSON.objectNode();
    List<String> fields=RELATION_SET_ENDPOINT_CLAIM_FIELDS;
    for(var selectedUse:uses.entrySet()) {
      String ref=selectedUse.getKey();ObjectNode row=records.get(ref);
      boolean direct=row.path("nativeRef").isObject();
      JsonNode definition=direct?row.path("value"):row.at("/value/definition");
      JsonNode nativeRef=direct?row.path("nativeRef"):row.at("/value/nativeRef");
      if(!definition.isObject()||!nativeRef.isObject())throw invalid("relation set endpoint native definition absent");
      String task=origins.path(ref).path("useTaskRef").asText();
      ObjectNode context=result.putObject(ref).put("recordRef",ref).put("valueSha256",nativeMaterialHash(definition))
          .put("useTaskRef",task).put("semanticAcceptance","NOT_ESTABLISHED_BY_LOCATION");
      context.set("nativeRef",nativeRef.deepCopy());context.set("relationUses",selectedUse.getValue());
      ObjectNode claims=context.putObject("claims");ArrayNode paths=context.putArray("claimPaths"),evidence=context.putArray("claimEvidence");
      JsonNode aliases=map.path("nativeSourceAliases").path(task);
      for(String field:fields) {
        String path="/"+field;paths.add(path);
        if(definition.has(field)) {
          claims.set(field,definition.path(field).deepCopy());
          appendRelationSetClaimEvidence(definition.path(field),path,aliases,target,input,evidence);
        }
      }
      context.put("issueOverlapMeaning","Syntactic path overlap only; a non-overlapping issue is not semantically cleared");
      ArrayNode known=context.putArray("knownIssues");String nativePath=nativeRef.path("path").asText();
      for(JsonNode issue:origins.path(ref).at("/candidateState/knownIssues")) {
        ObjectNode item=known.addObject();item.set("issue",issue.deepCopy());
        String absolute=issue.path("fieldPath").asText();
        String relative=absolute.equals(nativePath)?"":!nativePath.isBlank()&&absolute.startsWith(nativePath+"/")?absolute.substring(nativePath.length()):null;
        if(relative==null)item.putNull("relativeFieldPath");else item.put("relativeFieldPath",relative);
        item.put("pathResolution",relative==null?"OUTSIDE_OR_UNRESOLVED_NATIVE_RECORD":"RELATIVE_TO_NATIVE_RECORD");
        ArrayNode overlap=item.putArray("overlappingClaimPaths");
        if(relative!=null)for(JsonNode claimPath:paths) {
          String claim=claimPath.asText();
          if(relative.isEmpty()||relative.equals(claim)||relative.startsWith(claim+"/")||claim.startsWith(relative+"/"))overlap.add(claim);
        }
      }
    }
    return result;
  }

  private static void appendRelationSetClaimEvidence(JsonNode value,String path,JsonNode aliases,
      OntologyRecordCorrectionPolicy.NativeRelationSetTarget target,ObjectNode input,ArrayNode evidence) {
    if(value.isObject()) {
      if(value.path("sourceRef").isTextual()&&value.path("quote").isTextual()) {
        String original=value.path("sourceRef").asText(),unit=aliases.path(original).asText("");
        ObjectNode row=evidence.addObject().put("fieldPath",path).put("originalSourceRef",original)
            .put("contextBeforeAfterStatus","NOT_VERIFIED_BY_LITERAL_LOCATION");
        row.set("originalEvidence",value.deepCopy());
        ArrayNode locations=unit.isBlank()?JSON.arrayNode():target.locateContextQuote(unit,value.path("quote").asText(),input);
        row.set("locations",locations);
        if(!unit.isBlank())row.put("unitRef",unit);
        row.put("literalStatus",unit.isBlank()?"SOURCE_ALIAS_NOT_REGISTERED":locations.isEmpty()?"NOT_LOCATED":locations.size()==1?"UNIQUE_LITERAL_MATCH":"AMBIGUOUS_LITERAL_MATCH");
      }
      var children=value.fields();while(children.hasNext()) {
        var child=children.next();appendRelationSetClaimEvidence(child.getValue(),path+"/"+child.getKey().replace("~","~0").replace("/","~1"),aliases,target,input,evidence);
      }
    } else if(value.isArray())for(int i=0;i<value.size();i++)appendRelationSetClaimEvidence(value.get(i),path+"/"+i,aliases,target,input,evidence);
  }

  /** Share only an exact complete body; source identity and the complete afterimage stay intact. */
  private static ObjectNode presentRelationSetSourceQuotes(ObjectNode input) {
    if(!input.path("currentRelationSet").isObject())return input;
    ObjectNode result=input.deepCopy(),set=requiredObject(result,"currentRelationSet");
    Map<String,JsonNode> units=new LinkedHashMap<>();for(JsonNode unit:input.path("codeUnits"))units.put(unit.path("unitRef").asText(),unit);
    Map<String,Integer> bodies=new LinkedHashMap<>();for(int i=0;i<input.path("sourceUnits").size();i++)bodies.put(input.path("sourceUnits").get(i).path("sourceRef").asText(),i);
    for(JsonNode raw:set.path("evidencePool")) {
      ObjectNode entry=scopedRow(raw);JsonNode unit=units.get(entry.at("/location/unitRef").asText());
      if(unit==null||!unit.path("sourceRef").equals(entry.path("sourceRef")))throw invalid("relation set quote source differs");
      Integer index=bodies.get(unit.path("sourceRef").asText());if(index==null)throw invalid("relation set quote body absent");
      JsonNode body=input.path("sourceUnits").get(index).path("text");
      if(body.isTextual()&&body.equals(entry.path("quote"))) {
        entry.remove("quote");entry.put("quoteRef","#/sourceUnits/"+index+"/text");
      }
    }
    set.put("schemaVersion","ontology-current-relation-set-with-shared-source-quotes");return result;
  }

  private static void restoreRelationSetSourceQuotes(ObjectNode input) {
    if(!"ontology-current-relation-set-with-shared-source-quotes".equals(input.at("/currentRelationSet/schemaVersion").asText()))return;
    ObjectNode set=requiredObject(input,"currentRelationSet");
    for(JsonNode raw:set.path("evidencePool")) {
      ObjectNode entry=scopedRow(raw);if(!entry.has("quoteRef"))continue;
      String pointer=requiredText(entry,"quoteRef");
      if(entry.has("quote")||!pointer.matches("#/sourceUnits/(0|[1-9][0-9]*)/text"))throw invalid("relation set quote reference invalid");
      JsonNode value=input.at(pointer.substring(1));if(!value.isTextual())throw invalid("relation set quote reference missing");
      entry.remove("quoteRef");entry.set("quote",value);
    }
    set.put("schemaVersion","ontology-current-relation-set");
  }

  private static String relationSetPrompt(String name) {
    try(var input=OntologyRefinementMaterial.class.getResourceAsStream("/prompts/evidence-ontology/native-relation-set-repair/"+name)) {
      if(input==null)throw new IllegalStateException("RELATION_SET_PROMPT_UNAVAILABLE");return new String(input.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
    } catch(java.io.IOException error){throw new IllegalStateException("RELATION_SET_PROMPT_UNREADABLE",error);}
  }

  static boolean usesExistingClaimReview(JsonNode sourceMap) {
    return EXISTING_CLAIM_CONTRACT.equals(sourceMap.path("nativeMemberReviewContract").asText());
  }

  static boolean usesProgramMaterialReview(JsonNode sourceMap) {
    return PROGRAM_MATERIAL_CONTRACT.equals(sourceMap.path("nativeMemberReviewContract").asText());
  }

  static boolean usesReadOnlyClaimReview(JsonNode sourceMap) {
    return usesExistingClaimReview(sourceMap) || usesProgramMaterialReview(sourceMap) || usesReadingDrivenClaimReview(sourceMap)
        || usesIndependentCandidateReading(sourceMap);
  }

  static boolean usesSourceScopeIndependentReading(JsonNode sourceMap) {
    return SOURCE_SCOPE_INDEPENDENT_READING_CONTRACT.equals(sourceMap.path("nativeMemberReviewContract").asText());
  }

  public static String sourceScopeFocusQuestion(ObjectNode owner) {
    if (!owner.has("focusQuestion")) return null;
    String question = requiredText(owner, "focusQuestion");
    if (FOCUS_QUESTION_LINE_BREAK.matcher(question).find())
      throw invalid("source scope focus question must be one line");
    return question;
  }

  static boolean usesIndependentCandidateReading(JsonNode sourceMap) {
    return usesPreciseSecondReading(sourceMap) || usesSourceScopeIndependentReading(sourceMap);
  }

  static boolean usesPreciseSecondReading(JsonNode sourceMap) {
    return PRECISE_SECOND_READING_CONTRACT.equals(sourceMap.path("nativeMemberReviewContract").asText());
  }

  static boolean usesOrdinaryIndependentReading(JsonNode sourceMap) {
    return usesReadingDrivenClaimReview(sourceMap) || usesIndependentCandidateReading(sourceMap);
  }

  /** Native job identity never changes the frozen model-visible use packet. */
  private static OntologyRefinementInput.PreparedRead prepareSourceScopeIndependentReading(
      String stage,ObjectNode input,ObjectNode map) {
    if(!Set.of("READ","CHECK").contains(stage)
        || !OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION.equals(map.path("nativeReadingRepresentation").asText()))
      throw invalid("source scope reading stage or representation differs");
    requireExactFields(input,Set.of("schemaVersion","scope","completeSourceMaterials","firstReadingAnswer"),"source scope input");
    if(!"isolated-precise-second-reading-input".equals(requiredText(input,"schemaVersion")))throw invalid("source scope model contract differs");
    ObjectNode scope=requiredObject(input,"scope"),material=requiredObject(input,"completeSourceMaterials"),
        sourceTask=requiredObject(material,"task"),first=requiredObject(input,"firstReadingAnswer"),
        authority=requiredObject(map,"preciseReadingAuthority"),nativeTask=requiredObject(map,"scopedReadingTask");
    requireExactFields(scope,Set.of("sourceRun","sourceTaskRef","entryIds","useRefs","outputTaskRef"),"source scope identity");
    String source=requiredText(scope,"sourceTaskRef"),output=requiredText(scope,"outputTaskRef"),key=requiredText(nativeTask,"taskKey");
    ObjectNode sourceSchema=requiredObject(authority,"sourceOutputSchema");
    if(!"LOCAL".equals(sourceTask.path("kind").asText()) || !"LOCAL".equals(first.path("kind").asText())
        || !"LOCAL".equals(sourceSchema.at("/properties/kind/const").asText()))
      throw invalid("source scope reading kind unsupported");
    if(!source.equals(requiredText(authority,"materialTaskRef")) || !source.equals(sourceTask.path("taskRef").asText())
        || !source.equals(first.path("taskRef").asText()) || !source.equals(sourceSchema.at("/properties/taskRef/const").asText())
        || !requiredText(scope,"sourceRun").equals(requiredText(authority,"sourceOwnerRunId"))
        || !scope.path("entryIds").equals(sourceTask.path("entryIds")) || !scope.path("useRefs").equals(sourceTask.path("useRefs"))
        || !output.equals("precise-second-reading-"+OntologyPublicationSupport.sha256Hex(source.getBytes(StandardCharsets.UTF_8)))
        || !stage.equals(requiredText(nativeTask,"stage")) || !"issue-guided-native-review".equals(requiredText(nativeTask,"protocolVersion"))
        || !textArray(nativeTask,"scopeTaskRefs").contains(source)
        || !OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(material).copyToByteArray()).equals(requiredText(authority,"modelEvidenceSha256"))
        || !OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(first).copyToByteArray()).equals(requiredText(authority,"firstReadingAnswerSha256")))
      throw invalid("source scope reading source binding differs");
    requiredArray(scope,"entryIds");requiredArray(scope,"useRefs");requiredText(nativeTask,"scopeRef");requiredObject(nativeTask,"modelConfiguration");
    boolean standalone = map.has("requestRecipe");
    if (standalone && (!SOURCE_SCOPE_STANDALONE_RECIPE.equals(requiredText(map, "requestRecipe"))
        || authority.has("modelSchemaId") || authority.has("sourceSystemInstructions")))
      throw invalid("source scope request recipe differs");
    ObjectNode schema=(ObjectNode)replaceSourceScopeIdentity(sourceSchema,source,output);
    if (standalone) {
      schema.remove("$id");
      schema.put("title", "Precise second reading candidates");
    } else {
      schema.put("$id",requiredText(authority,"modelSchemaId")).put("title","Precise second reading candidates (isolated experiment)");
    }
    requiredObject(requiredObject(schema,"properties"),"kind").put("const","PRECISE_SECOND_READING");
    if (authority.has("writingEvidence")) {
      registerWritingEvidenceSources(schema, requiredObject(authority, "writingEvidence"));
    }
    String instructions;
    if (standalone) {
      String schemaDigest = OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(schema).copyToByteArray());
      schema.put("$id", "urn:source-analysis:second-reading:" + schemaDigest);
      String question = sourceScopeFocusQuestion(map);
      String task = question == null
          ? "重新识别该用途实际支持的业务本体、关系、属性、规则、过程、维度、度量与指标。"
          : "只回答这个问题，无关类别可以留空。" + question;
      String template = sourceScopePrompt(SOURCE_SCOPE_STANDALONE_PROMPT);
      String slot = "{{readingTask}}";
      int at = template.indexOf(slot);
      if (at < 0 || template.indexOf(slot, at + slot.length()) >= 0)
        throw invalid("source scope task slot must occur exactly once");
      instructions = template.substring(0, at) + task + template.substring(at + slot.length());
    } else instructions = legacySourceScopeInstructions(authority, map);
    var request=new StructuredModelRequest(key,stage.equals("READ")?"ONTOLOGY_SCOPED_READ":"ONTOLOGY_SCOPED_CHECK",
        instructions,CANONICAL.encodeCanonical(input),CANONICAL.encodeCanonical(schema),MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request,input,schema,map,request.presentedUtf8Bytes());
  }

  private static String legacySourceScopeInstructions(ObjectNode authority, ObjectNode map) {
    String original=requiredText(authority,"sourceSystemInstructions"),marker="仅返回符合本次JSON Schema";
    int at=original.indexOf(marker);if(at<0)throw invalid("source scope prompt contract missing");
    String prefix=sourceScopePrompt("/prompts/evidence-ontology/source-scope-independent-reading/task-prefix.zh.txt");
    String focusQuestion = sourceScopeFocusQuestion(map);
    if (focusQuestion != null) {
      String broadTask = "根据给定用途的完整源码、调用、实参、条件和首轮候选，重新识别本范围的业务本体、关系、属性、规则、过程、维度、度量与指标。";
      int taskStart = prefix.indexOf(broadTask);
      if (taskStart < 0 || prefix.indexOf(broadTask, taskStart + broadTask.length()) >= 0)
        throw invalid("source scope focus task sentence must occur exactly once");
      prefix = prefix.substring(0, taskStart) + focusQuestion + prefix.substring(taskStart + broadTask.length());
    }
    return prefix+original.substring(at);
  }

  private static String sourceScopePrompt(String path) {
    try (InputStream input = OntologyRefinementMaterial.class.getResourceAsStream(path)) {
      if (input == null) throw invalid("source scope prompt resource missing");
      return new String(input.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) {
      throw new IllegalStateException("cannot read source scope prompt", failure);
    }
  }

  private static JsonNode replaceSourceScopeIdentity(JsonNode value,String source,String output) {
    if(value.isObject()) {
      ObjectNode copy=JSON.objectNode();value.fields().forEachRemaining(e->copy.set(e.getKey(),replaceSourceScopeIdentity(e.getValue(),source,output)));return copy;
    }
    if(value.isArray()) {
      ArrayNode copy=JSON.arrayNode();value.forEach(item->copy.add(replaceSourceScopeIdentity(item,source,output)));return copy;
    }
    return value.isTextual()&&source.equals(value.asText())?JSON.textNode(output):value.deepCopy();
  }

  private static void registerWritingEvidenceSources(ObjectNode schema, ObjectNode receipt) {
    ObjectNode definitions = requiredObject(schema, "$defs");
    ObjectNode evidenceFields = requiredObject(requiredObject(definitions, "evidence"), "properties");
    ObjectNode evidence = writingSourceChoice(definitions, evidenceFields);
    List<ObjectNode> sourceFields = schema.findParents("sourceRef").stream()
        .filter(fields -> fields.path("sourceRef").isObject()).map(ObjectNode.class::cast)
        .filter(fields -> evidence.equals(writingSourceChoice(definitions, fields))).toList();
    ObjectNode augmented = evidence.deepCopy();
    ArrayNode allowed = requiredArray(augmented, "enum");
    Set<String> seen = new HashSet<>(textArray(augmented, "enum"));
    for (JsonNode raw : requiredArray(receipt, "fragments")) {
      String ref = requiredText((ObjectNode) raw, "sourceRef");
      if (raw.path("reused").asBoolean()) {
        if (!seen.contains(ref)) throw invalid("reused precise writing source unavailable");
        continue;
      }
      if (!seen.add(ref)) throw invalid("duplicate precise writing source");
      allowed.add(ref);
    }
    if (evidence.equals(augmented)) return;
    JsonNode originalRef = evidenceFields.at("/sourceRef/$ref");
    if (originalRef.isTextual() && sourceFields.stream().allMatch(fields -> originalRef.equals(fields.at("/sourceRef/$ref")))
        && schema.findValues("$ref").stream().filter(originalRef::equals).count() == sourceFields.size()) {
      evidence.set("enum", allowed);
      return;
    }
    String key = "delivered-writing-evidence-sources";
    if (definitions.has(key)) throw invalid("duplicate precise writing source definition");
    definitions.set(key, augmented);
    for (ObjectNode fields : sourceFields) fields.putObject("sourceRef").put("$ref", "#/$defs/" + key);
  }

  private static ObjectNode writingSourceChoice(ObjectNode definitions, ObjectNode fields) {
    ObjectNode choice = requiredObject(fields, "sourceRef");
    if (!choice.has("$ref")) return choice;
    String ref = requiredText(choice, "$ref"), prefix = "#/$defs/";
    if (!ref.startsWith(prefix)) throw invalid("nonlocal precise source choice");
    return requiredObject(definitions, ref.substring(prefix.length()));
  }

  /** A scope reading can discover new candidates; it is never an adoption or correction. */
  private static OntologyRefinementInput.PreparedRead preparePreciseSecondReading(
      String stage, ObjectNode input, ObjectNode map) {
    if (!Set.of("READ", "CHECK").contains(stage)
        || !OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION.equals(map.path("nativeReadingRepresentation").asText()))
      throw invalid("precise reading stage or representation differs");
    requireExactFields(input, Set.of("schemaVersion", "taskRef", "scopeRef", "sourceBasis", "evidenceMaterial", "firstReadingAnswer"), "precise reading input");
    if (!PRECISE_SECOND_READING_CONTRACT.equals(requiredText(input,"schemaVersion"))) throw invalid("precise reading contract differs");
    ObjectNode task=requiredObject(map,"scopedReadingTask"), authority=requiredObject(map,"preciseReadingAuthority");
    String sourceTask=requiredText(authority,"materialTaskRef"), currentTask=requiredText(input,"taskRef");
    if (!stage.equals(requiredText(task,"stage")) || !currentTask.equals(requiredText(task,"taskKey"))
        || !input.path("scopeRef").equals(task.path("scopeRef"))
        || !"issue-guided-native-review".equals(requiredText(task,"protocolVersion"))
        || !textArray(task,"scopeTaskRefs").contains(sourceTask)
        || !sourceTask.equals(input.at("/evidenceMaterial/task/taskRef").asText())
        || !sourceTask.equals(input.at("/firstReadingAnswer/taskRef").asText())
        || !OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(input.path("evidenceMaterial")).copyToByteArray()).equals(requiredText(authority,"modelEvidenceSha256"))
        || !OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(input.path("firstReadingAnswer")).copyToByteArray()).equals(requiredText(authority,"firstReadingAnswerSha256")))
      throw invalid("precise reading source binding differs");
    requiredText(input,"sourceBasis");requiredObject(task,"modelConfiguration");
    ObjectNode context=JSON.objectNode();context.putObject("task").put("taskRef",currentTask).put("kind","LOCAL");
    ArrayNode sources=context.putArray("sourceUnits"), uses=context.putArray("uses");
    for(String ref:textArray(authority,"sourceRefs"))sources.addObject().put("unitRef",ref);
    for(String ref:textArray(authority,"useRefs"))uses.addObject().put("useRef",ref);
    context.putArray("bodyStore");context.putArray("necessaryLinks");context.putArray("technicalGaps");
    context.set("validReferenceCatalog",requiredArray(authority,"validReferenceCatalog"));
    ObjectNode schema=(ObjectNode)org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract.schemaForReadingDriven(
        org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.LOCAL,currentTask,context);
    schema.put("$id","urn:sourceanalysis:ontology-precise-second-reading-response").put("title","precise second reading candidates");
    ((ObjectNode)schema.at("/properties/kind")).put("const","PRECISE_SECOND_READING");
    String prompt;
    try(InputStream in=OntologyRefinementMaterial.class.getResourceAsStream("/prompts/evidence-ontology/precise-second-reading/read.zh.txt")) {
      if(in==null)throw invalid("missing precise reading prompt");prompt=new String(in.readAllBytes(),StandardCharsets.UTF_8);
    }catch(IOException failure){throw new IllegalStateException("cannot read precise reading prompt",failure);}
    var request=new StructuredModelRequest(currentTask,stage.equals("READ")?"ONTOLOGY_SCOPED_READ":"ONTOLOGY_SCOPED_CHECK",prompt,
        CANONICAL.encodeCanonical(input),CANONICAL.encodeCanonical(schema),MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request,input,schema,map,request.presentedUtf8Bytes());
  }

  private static void preciseReadingReferences(JsonNode value,ObjectNode answer,String ownTask) {
    if(value.isObject()) {
      if(value.has("category")&&value.has("path")&&ownTask.equals(value.path("taskRef").asText())
          && answer.at(value.path("path").asText()).isMissingNode())throw invalid("precise reading reference does not exist");
      value.elements().forEachRemaining(child->preciseReadingReferences(child,answer,ownTask));
    }else if(value.isArray())value.forEach(child->preciseReadingReferences(child,answer,ownTask));
  }

  static boolean usesReadingDrivenClaimReview(JsonNode sourceMap) {
    return READING_DRIVEN_CLAIM_CONTRACT.equals(sourceMap.path("nativeMemberReviewContract").asText());
  }

  /** Package-only projection; the current composition authenticates every argument before entry. */
  static ArrayNode prepareExistingClaimReviewGoals(ArrayNode records, ObjectNode packet, ObjectNode material,
      ObjectNode menu, ObjectNode model, String basis) {
    return prepareClaimReviewGoals(records, packet, material, menu, model, basis, null);
  }

  /** The caller supplies the original request only after authenticating its capture. */
  static ArrayNode prepareProgramMaterialReviewGoals(ArrayNode records, ObjectNode packet, ObjectNode material,
      ObjectNode menu, ObjectNode model, String basis, ObjectNode authenticatedOriginalMaterial) {
    Objects.requireNonNull(authenticatedOriginalMaterial, "authenticated original material");
    return prepareClaimReviewGoals(records, packet, material, menu, model, basis, authenticatedOriginalMaterial);
  }

  private static ArrayNode prepareClaimReviewGoals(ArrayNode records, ObjectNode packet, ObjectNode material,
      ObjectNode menu, ObjectNode model, String basis, ObjectNode authenticatedOriginalMaterial) {
    return prepareClaimReviewGoals(records, packet, material, menu, model, basis, authenticatedOriginalMaterial, false);
  }

  /** Ordinary records use the same physical source organization without historical business question kinds. */
  static ArrayNode prepareReadingDrivenClaimReviewGoals(ArrayNode records, ObjectNode packet, ObjectNode material,
      ObjectNode menu, ObjectNode model, String basis) {
    return prepareClaimReviewGoals(records, packet, material, menu, model, basis, null, true);
  }

  /** The composition authenticates both views and row bindings before this package-local handoff. */
  static ArrayNode prepareReadingDrivenClaimReviewGoals(ArrayNode records, ObjectNode packet, ObjectNode validationBasis,
      ObjectNode modelEvidence, ObjectNode menu, ObjectNode model, String basis,
      String ordinaryInputRepresentation, ObjectNode existingClaimAuthority) {
    if (!supportsOrdinaryInputRepresentation(ordinaryInputRepresentation))
      throw invalid("ordinary input representation differs");
    Objects.requireNonNull(modelEvidence, "authenticated model evidence");
    Objects.requireNonNull(existingClaimAuthority, "authenticated existing claim authority");
    if (!nativeMaterialHash(validationBasis).equals(existingClaimAuthority.path("restoredMaterialSha256").asText())
        || !nativeMaterialHash(modelEvidence).equals(existingClaimAuthority.path("modelEvidenceSha256").asText())
        || !nativeRecordBindingsSha256(records).equals(existingClaimAuthority.path("nativeRecordBindingsSha256").asText()))
      throw invalid("ordinary material authority differs");
    return prepareClaimReviewGoals(records, packet, validationBasis, menu, model, basis, null, true,
        modelEvidence, ordinaryInputRepresentation, existingClaimAuthority);
  }

  private static ArrayNode prepareClaimReviewGoals(ArrayNode records, ObjectNode packet, ObjectNode material,
      ObjectNode menu, ObjectNode model, String basis, ObjectNode authenticatedOriginalMaterial, boolean readingDriven) {
    return prepareClaimReviewGoals(records, packet, material, menu, model, basis, authenticatedOriginalMaterial,
        readingDriven, null, null, null);
  }

  private static ArrayNode prepareClaimReviewGoals(ArrayNode records, ObjectNode packet, ObjectNode material,
      ObjectNode menu, ObjectNode model, String basis, ObjectNode authenticatedOriginalMaterial, boolean readingDriven,
      ObjectNode modelEvidence, String ordinaryInputRepresentation, ObjectNode existingClaimAuthority) {
    requireExactFields(menu, Set.of("schemaVersion", "materialTaskRef", "scopeRef", "questions"), "existing claim menu");
    if (!(readingDriven ? READING_DRIVEN_CLAIM_CONTRACT + "-questions" : "ontology-existing-claim-questions").equals(requiredText(menu, "schemaVersion"))
        || !requiredText(menu, "materialTaskRef").equals(material.at("/task/taskRef").asText())) throw invalid("existing material owner differs");
    for (String field : List.of("bodyStore", "uses", "necessaryLinks", "sourceUnits", "technicalGaps"))
      if (!material.path(field).isArray()) throw invalid("existing material context missing: " + field);
    String materialKind = material.at("/task/kind").asText();
    if (!(readingDriven ? Set.of("LOCAL", "REFERENCE", "COMPUTATION", "BUSINESS_BINDING") : Set.of("LOCAL", "REFERENCE"))
        .contains(materialKind)) throw invalid("unsupported existing material kind");
    for (String field : List.of("writeBindings", "taskPrerequisites")) {
      boolean required = materialKind.equals("REFERENCE") && (!readingDriven || field.equals("taskPrerequisites"));
      if ((material.has(field) || required) && !material.path(field).isArray())
        throw invalid("existing material context missing: " + field);
    }
    Set<String> materialTasks = new HashSet<>(); materialTasks.add(material.at("/task/taskRef").asText());
    for (JsonNode prerequisite : material.path("taskPrerequisites")) if (prerequisite.path("taskRef").isTextual()) materialTasks.add(prerequisite.path("taskRef").asText());
    String scope = requiredText(menu, "scopeRef"), task = scope + ":read";
    Map<String, ObjectNode> indexed = new LinkedHashMap<>();
    for (JsonNode value : records) {
      ObjectNode row = scopedRow(value);
      if (indexed.putIfAbsent(requiredText(row, "recordRef"), row) != null) throw invalid("duplicate current claim record");
    }
    ObjectNode input = JSON.objectNode().put("schemaVersion", readingDriven ? READING_DRIVEN_CLAIM_CONTRACT : "ontology-existing-claim-material").put("taskRef", task)
        .put("scopeRef", scope).put("sourceBasis", basis);
    ArrayNode questions = input.putArray("questions"), supplied = input.putArray("records"), evidence = JSON.arrayNode();
    Set<String> included = new LinkedHashSet<>(), tasks = new LinkedHashSet<>(), evidenceSeen = new HashSet<>(), questionSeen = new HashSet<>();
    ObjectNode byQuestion = JSON.objectNode(), contexts = JSON.objectNode();
    for (JsonNode raw : requiredArray(menu, "questions")) {
      ObjectNode declared = scopedRow(raw);
      requireExactFields(declared, Set.of("questionKind", "targetRefs", "reviewedFields", "operationRefs", "sourceObservationRefs"), "declared claim question");
      List<String> targets = textArray(declared, "targetRefs"), fields = textArray(declared, "reviewedFields");
      if (targets.isEmpty() || fields.isEmpty() || !indexed.keySet().containsAll(targets)) throw invalid("unknown current claim target");
      String id = "existing-claim:" + nativeMaterialHash(declared);
      if (!questionSeen.add(id)) throw invalid("duplicate existing claim question");
      ObjectNode question = questions.addObject().put("questionRef", id).put("questionKind", requiredText(declared, "questionKind")).put("scopeRef", scope);
      for (String key : List.of("targetRefs", "reviewedFields", "operationRefs")) question.set(key, declared.path(key).deepCopy());
      ArrayNode refs = byQuestion.putArray(id);
      for (String ref : targets) {
        ObjectNode record = indexed.get(ref), value = requiredObject(record, "value");
        String owner = requiredText(requiredObject(packet, "recordSourceTasks"), ref);
        if (!materialTasks.contains(owner)) throw invalid("current claim task outside saved material context");
        tasks.add(owner); included.add(ref);
        for (String field : fields) {
          JsonNode selected = field.startsWith("/") ? value.at(field) : value.path(field);
          if (selected.isMissingNode()) throw invalid("existing claim field missing from current value");
          collectExistingEvidence(owner, ref + (field.startsWith("/") ? field : "/" + field), selected, evidence, evidenceSeen, refs);
        }
        for (String field : List.of("evidence", "discriminator")) if (value.has(field))
          collectExistingEvidence(owner, ref + "/" + field, value.path(field), evidence, evidenceSeen, refs);
        String alias = value.at("/carrier/value/context/sourceRef").asText();
        if (!alias.isBlank()) {
          String unit = packet.path("taskSourceAliases").path(owner).path(alias).asText();
          if (!unit.isBlank() && containsText(packet.path("taskCodeUnits").path(owner), unit))
            contexts.withArray(id).addObject().put("taskRef", owner).put("originalSourceRef", alias).put("unitRef", unit)
                .put("role", "DECLARED_CONTEXT_NOT_EXACT_QUOTE_OR_SEMANTIC_ACCEPTANCE");
        }
      }
      for (String operation : textArray(declared, "operationRefs")) {
        ObjectNode context = indexed.get(operation);
        if (context == null || !"actions".equals(context.path("category").asText())
            || !materialTasks.contains(packet.path("recordSourceTasks").path(operation).asText()))
          throw invalid("existing claim operation outside saved material context");
        included.add(operation); tasks.add(packet.path("recordSourceTasks").path(operation).asText());
      }
      for (JsonNode rawRef : requiredArray(declared, "sourceObservationRefs")) {
        ObjectNode ref = scopedRow(rawRef);
        requireExactFields(ref, Set.of("taskRef", "category", "path"), "existing source observation");
        String owner = requiredText(ref, "taskRef"), path = requiredText(ref, "path");
        if (!"sourceObservations".equals(requiredText(ref, "category")) || !path.matches("/sourceObservations/[^/]+"))
          throw invalid("source observation address differs");
        JsonNode selected = null;
        for (JsonNode prerequisite : material.path("taskPrerequisites")) if (owner.equals(prerequisite.path("taskRef").asText())) {
          if (selected != null) throw invalid("source observation owner ambiguous"); selected = prerequisite.path("response").at(path);
        }
        if (selected == null || !selected.isObject() || !packet.path("taskCodeUnits").has(owner)) throw invalid("source observation missing");
        tasks.add(owner);
        for (String field : List.of("evidence", "conditions")) if (selected.has(field))
          collectExistingEvidence(owner, path + "/" + field, selected.path(field), evidence, evidenceSeen, refs);
      }
    }
    for (String ref : included) supplied.add(indexed.get(ref).deepCopy());
    input.set("evidenceMaterial", (modelEvidence == null ? material : modelEvidence).deepCopy());
    ObjectNode witness = locateExistingEvidence(packet, evidence);
    witness.set("byQuestion", byQuestion); witness.set("declaredContextSources", contexts);
    ObjectNode provided = witness.deepCopy();
    for (JsonNode row : provided.path("items")) for (JsonNode match : row.path("matches"))
      ((ObjectNode) match).remove(List.of("path", "sha256", "startOffsetUtf16", "endOffsetUtf16"));
    input.set("providedEvidence", provided);
    boolean programMaterial = authenticatedOriginalMaterial != null;
    ObjectNode map = JSON.objectNode().put("nativeMemberReviewContract", readingDriven ? READING_DRIVEN_CLAIM_CONTRACT
        : programMaterial ? PROGRAM_MATERIAL_CONTRACT : EXISTING_CLAIM_CONTRACT)
        .put("nativeReadingRepresentation", OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
    map.set("existingClaimLocationWitness", witness);
    if (ordinaryInputRepresentation != null) {
      map.put("ordinaryInputRepresentation", ordinaryInputRepresentation).put("ordinaryReviewScope", "ALL_MODEL_RECORDS");
      map.set("existingClaimAuthority", existingClaimAuthority.deepCopy());
    }
    if (programMaterial) {
      input.put("schemaVersion", "ontology-existing-claim-with-program-material-menu");
      for (JsonNode value : questions) {
        ArrayNode fields = (ArrayNode) value.path("reviewedFields");
        if (!containsText(fields, "limitations")) fields.add("limitations");
      }
      map.set("programMaterialPreparation", prepareProgramMaterial(input, authenticatedOriginalMaterial));
    }
    ObjectNode binding = map.putObject("scopedReadingTask").put("protocolVersion", "issue-guided-native-review")
        .put("taskKey", task).put("stage", "READ").put("scopeRef", scope);
    ArrayNode selectedTasks = binding.putArray("scopeTaskRefs"); tasks.forEach(selectedTasks::add);
    binding.set("modelConfiguration", model.deepCopy());
    prepareScopedLive("READ", input, map);
    ObjectNode goal = JSON.objectNode().put("scopeRef", scope).put("initialStage", "READ").putNull("stableIdentity").put("nextRound", 1);
    goal.set("input", input); goal.set("sourceMap", map); return JSON.arrayNode().add(goal);
  }

  private static void collectExistingEvidence(String task, String path, JsonNode value, ArrayNode rows, Set<String> seen, ArrayNode refs) {
    if (value.isObject()) {
      if (value.path("quote").isTextual() && !value.path("quote").asText().isBlank()) {
        String key = "provided:" + nativeMaterialHash(JSON.objectNode().put("taskRef", task).put("path", path).set("value", value));
        if (seen.add(key)) {
          ObjectNode row = rows.addObject().put("evidenceRef", key).put("taskRef", task).put("recordPath", path);
          row.set("originalEvidence", value.deepCopy());
        }
        if (!containsText(refs, key)) refs.add(key);
      }
      var fields = value.fields(); while (fields.hasNext()) {
        var field = fields.next(); collectExistingEvidence(task, path + "/" + field.getKey().replace("~", "~0").replace("/", "~1"), field.getValue(), rows, seen, refs);
      }
    } else if (value.isArray()) for (int i = 0; i < value.size(); i++) collectExistingEvidence(task, path + "/" + i, value.get(i), rows, seen, refs);
  }

  private record MaterialReference(String state, String definitionPath, String taskRef, String path) {}

  private static String pointerToken(String value) { return value.replace("~", "~0").replace("/", "~1"); }

  private static List<String> programMaterialReferences(ObjectNode input) {
    List<String> refs = new ArrayList<>();
    JsonNode catalog = input.at("/evidenceMaterial/entityCatalog");
    if (catalog.isObject()) catalog.fieldNames().forEachRemaining(k -> refs.add("/evidenceMaterial/entityCatalog/" + pointerToken(k)));
    Set<String> targets = new HashSet<>();
    for (JsonNode question : input.path("questions")) for (JsonNode target : question.path("targetRefs")) targets.add(target.asText());
    int i = 0;
    for (JsonNode record : input.path("records")) {
      if (targets.contains(record.path("recordRef").asText()) && "relations".equals(record.path("category").asText()))
        for (String field : List.of("fromEntityRef", "toEntityRef"))
          if (record.path("value").has(field)) refs.add("/records/" + i + "/value/" + field);
      i++;
    }
    return refs;
  }

  private static String materialState(JsonNode value) {
    if (value.isMissingNode()) return "ABSENT";
    if (value.isNull()) return "NULL";
    if (value.isTextual() && value.asText().isEmpty()) return "EMPTY_STRING";
    if (value.isArray() && value.isEmpty()) return "EMPTY_ARRAY";
    if (value.isObject() && value.isEmpty()) return "EMPTY_OBJECT";
    return "PRESENT";
  }

  private static MaterialReference materialReference(ObjectNode input, JsonNode reference) {
    JsonNode prerequisites = input.at("/evidenceMaterial/taskPrerequisites");
    if (!prerequisites.isArray() || !reference.isObject()) return new MaterialReference("INVALID_REFERENCE", null, null, null);
    String task = null, path = null;
    if (reference.size() == 1 && reference.path("definitionPath").isTextual()) {
      String full = reference.path("definitionPath").asText();
      if (!full.matches("/evidenceMaterial/taskPrerequisites/(0|[1-9][0-9]*)/response/ontology/entities/(0|[1-9][0-9]*)"))
        return new MaterialReference("INVALID_REFERENCE", null, null, null);
      String[] parts = full.split("/");
      int owner;
      try { owner = Integer.parseInt(parts[3]); } catch (NumberFormatException e) { return new MaterialReference("INVALID_REFERENCE", null, null, null); }
      if (owner >= prerequisites.size()) return new MaterialReference("INVALID_REFERENCE", null, null, null);
      task = prerequisites.get(owner).path("taskRef").asText();
      path = "/ontology/entities/" + parts[7];
    } else if (reference.size() == 3 && reference.path("taskRef").isTextual()
        && "entities".equals(reference.path("category").asText()) && reference.path("path").isTextual()
        && reference.path("path").asText().matches("/ontology/entities/(0|[1-9][0-9]*)")) {
      task = reference.path("taskRef").asText(); path = reference.path("path").asText();
    } else return new MaterialReference("INVALID_REFERENCE", null, null, null);
    if (task.isBlank()) return new MaterialReference("INVALID_REFERENCE", null, null, null);
    int found = -1, count = 0;
    for (int i = 0; i < prerequisites.size(); i++) if (task.equals(prerequisites.get(i).path("taskRef").asText())) { found = i; count++; }
    if (count > 1) return new MaterialReference("AMBIGUOUS", null, task, path);
    if (count == 0) return new MaterialReference("ABSENT", null, task, path);
    String full = "/evidenceMaterial/taskPrerequisites/" + found + "/response" + path;
    return new MaterialReference(materialState(input.at(full)), full, task, path);
  }

  static ObjectNode withOrdinaryEndpointDefinitions(ObjectNode input) {
    Map<JsonNode, List<String>> local = new LinkedHashMap<>();
    int index = 0;
    for (JsonNode row : input.path("records")) {
      if ("entities".equals(row.path("category").asText())) {
        local.computeIfAbsent(row.path("nativeRef"), ignored -> new ArrayList<>())
            .add("/records/" + index + "/value");
      }
      index++;
    }
    ArrayNode endpoints = JSON.arrayNode();
    Map<JsonNode, ObjectNode> byReference = new LinkedHashMap<>();
    for (String at : programMaterialReferences(input)) {
      if (!at.startsWith("/records/")) continue;
      JsonNode reference = input.at(at);
      ObjectNode endpoint = byReference.get(reference);
      if (endpoint == null) {
        List<String> localPaths = local.getOrDefault(reference, List.of());
        String definitionPath;
        String state;
        if (localPaths.isEmpty()) {
          MaterialReference resolved = materialReference(input, reference);
          state = resolved.state();
          definitionPath = resolved.definitionPath();
        } else {
          state = localPaths.size() == 1 ? "PRESENT" : "AMBIGUOUS";
          definitionPath = localPaths.size() == 1 ? localPaths.get(0) : null;
        }
        endpoint = endpoints.addObject();
        endpoint.set("nativeRef", reference);
        if (definitionPath != null) endpoint.put("definitionPath", definitionPath);
        if ("PRESENT".equals(state) && input.at(definitionPath).isObject()) {
          JsonNode definition = input.at(definitionPath);
          for (String field : List.of("businessName", "meaning")) {
            if (definition.has(field)) endpoint.set(field, definition.get(field));
          }
        } else {
          endpoint.put("state", "PRESENT".equals(state) ? "INVALID_DEFINITION" : state);
        }
        endpoint.putArray("usedAt");
        byReference.put(reference, endpoint);
      }
      ((ArrayNode) endpoint.get("usedAt")).add(at);
    }
    ObjectNode base = requiredObject(input, "providedEvidence");
    if (base.has("endpointDefinitions") && !endpoints.equals(base.get("endpointDefinitions"))) {
      throw invalid("ordinary endpoint definitions differ from the supplied references");
    }
    // Preserve the input shared by both roles. PreparedRead owns the eventual defensive copies.
    ObjectNode evidence = JSON.objectNode().setAll(base);
    evidence.set("endpointDefinitions", endpoints);
    ObjectNode outbound = JSON.objectNode().setAll(input);
    outbound.set("providedEvidence", evidence);
    return outbound;
  }

  /** Recomputable delivery facts from the actual outbound JSON, never business conclusions. */
  static ObjectNode programMaterialInventory(ObjectNode input) {
    ObjectNode inventory = JSON.objectNode(), availability = inventory.putObject("definitionAvailability"), menu = inventory.putObject("materialRequestMenu");
    ArrayNode errors = inventory.putArray("preparationErrors");
    for (String at : programMaterialReferences(input)) {
      JsonNode reference = input.at(at); MaterialReference resolved = materialReference(input, reference);
      availability.put(at, resolved.state());
      if (resolved.state().equals("INVALID_REFERENCE")) { errors.addObject().put("referenceAt", at).put("fieldPath", "").put("state", resolved.state()); continue; }
      if (resolved.state().equals("PRESENT")) continue;
      JsonNode identity = resolved.definitionPath() == null ? reference : JSON.textNode(resolved.definitionPath());
      ObjectNode key = JSON.objectNode().put("scope", requiredText(input, "scopeRef"));
      key.set("definition", identity.deepCopy()); key.put("fieldPath", "").put("state", resolved.state());
      String id = "material:" + nativeMaterialHash(key).substring(0, 24);
      ObjectNode row = (ObjectNode) menu.get(id);
      if (row == null) {
        row = menu.putObject(id); row.putArray("referenceAts"); row.put("fieldPath", "").put("state", resolved.state()).put("kind", "DEFINITION");
      }
      ((ArrayNode) row.path("referenceAts")).add(at);
    }
    return inventory;
  }

  private static List<String> programMaterialChoices(ObjectNode input, ObjectNode question) {
    Set<String> targets = new HashSet<>(textArray(question, "targetRefs"));
    Set<String> direct = new HashSet<>();
    int i = 0;
    for (JsonNode record : input.path("records")) {
      if (targets.contains(record.path("recordRef").asText()) && "relations".equals(record.path("category").asText()))
        for (String field : List.of("fromEntityRef", "toEntityRef"))
          if (record.path("value").has(field)) direct.add("/records/" + i + "/value/" + field);
      i++;
    }
    List<String> choices = new ArrayList<>();
    requiredObject(requiredObject(input, "providedEvidence"), "materialRequestMenu").fields().forEachRemaining(entry -> {
      for (JsonNode at : entry.getValue().path("referenceAts")) if (direct.contains(at.asText())) {
        choices.add(entry.getKey()); break;
      }
    });
    return choices;
  }

  private static void verifyMaterialReferenceIdentity(MaterialReference current, MaterialReference source) {
    if (current.taskRef() != null && source.taskRef() != null
        && (!current.taskRef().equals(source.taskRef()) || !Objects.equals(current.path(), source.path())))
      throw invalid("definition owner or path differs from authenticated original");
    if ("PRESENT".equals(current.state())
        && (!"PRESENT".equals(source.state()) || source.definitionPath() == null))
      throw invalid("outbound definition is absent from authenticated original");
  }

  static ObjectNode prepareProgramMaterial(ObjectNode input, ObjectNode original) {
    ObjectNode material = requiredObject(input, "evidenceMaterial");
    if (!material.at("/task/taskRef").equals(original.at("/task/taskRef"))) throw invalid("original material owner differs");
    ObjectNode sourceInput = JSON.objectNode(); sourceInput.set("evidenceMaterial", original);
    ObjectNode receipt = JSON.objectNode().put("originalMaterialSha256", nativeMaterialHash(original));
    ArrayNode recovered = receipt.putArray("definitions"); Set<String> seen = new HashSet<>();
    ArrayNode preparationErrors = receipt.putArray("preparationErrors");
    for (String at : programMaterialReferences(input)) {
      if (!at.startsWith("/records/")) continue;
      JsonNode ref = input.at(at); MaterialReference current = materialReference(input, ref), source = materialReference(sourceInput, ref);
      if (current.state().equals("INVALID_REFERENCE")) throw invalid("invalid direct definition reference");
      verifyMaterialReferenceIdentity(current, source);
      if (!"PRESENT".equals(source.state()) || source.definitionPath() == null || current.definitionPath() == null) {
        preparationErrors.addObject().put("referenceAt", at).put("sourceState", source.state())
            .put("outboundState", current.state()).put("reason", "DIRECT_DEFINITION_UNAVAILABLE_OR_OWNER_UNRESOLVED");
        continue;
      }
      JsonNode definition = sourceInput.at(source.definitionPath());
      if (!definition.isObject()) {
        if ("PRESENT".equals(current.state())) throw invalid("authenticated direct definition is not an object");
        preparationErrors.addObject().put("referenceAt", at).put("sourceState", source.state())
            .put("outboundState", current.state()).put("reason", "SOURCE_DEFINITION_NOT_OBJECT");
        continue;
      }
      if ("ABSENT".equals(current.state())) {
        String parentPath = current.definitionPath().substring(0, current.definitionPath().lastIndexOf('/'));
        JsonNode parent = input.at(parentPath);
        int index;
        try { index = Integer.parseInt(current.path().substring(current.path().lastIndexOf('/') + 1)); }
        catch (NumberFormatException e) { throw invalid("invalid definition index"); }
        if (parent instanceof ArrayNode array && index == array.size()) array.add(definition.deepCopy());
        else preparationErrors.addObject().put("referenceAt", at).put("sourceState", source.state())
            .put("outboundState", current.state()).put("reason", "OUTBOUND_DEFINITION_POSITION_NOT_APPENDABLE");
      } else if ("PRESENT".equals(current.state()) && !definition.equals(input.at(current.definitionPath()))) {
        throw invalid("direct definition differs from authenticated original");
      } else if (!"PRESENT".equals(current.state())) {
        preparationErrors.addObject().put("referenceAt", at).put("sourceState", source.state())
            .put("outboundState", current.state()).put("reason", "OUTBOUND_DEFINITION_HAS_EXPLICIT_EMPTY_VALUE");
      }
      MaterialReference delivered = materialReference(input, ref);
      if ("PRESENT".equals(delivered.state()) && seen.add(delivered.definitionPath())) {
        recovered.addObject().put("taskRef", delivered.taskRef()).put("category", "entities").put("path", delivered.path())
            .put("definitionSha256", nativeMaterialHash(definition)).put("outboundDefinitionPath", delivered.definitionPath());
      }
    }
    JsonNode catalog = material.path("entityCatalog");
    if (catalog instanceof ObjectNode object) {
      List<String> names = new ArrayList<>(); object.fieldNames().forEachRemaining(names::add);
      for (String name : names) {
        JsonNode catalogReference = object.path(name);
        MaterialReference resolved = materialReference(input, catalogReference);
        if (catalogReference.has("definitionPath")) {
          MaterialReference originalReference = materialReference(sourceInput, original.path("entityCatalog").path(name));
          if (originalReference.state().equals("INVALID_REFERENCE")) throw invalid("catalog reference absent from authenticated original");
          verifyMaterialReferenceIdentity(resolved, originalReference);
        }
        if (resolved.definitionPath() != null) object.set(name, JSON.objectNode().put("definitionPath", resolved.definitionPath()));
      }
      material.put("schemaVersion", "ontology-reading-with-provided-definition-links");
    }
    ObjectNode provided = requiredObject(input, "providedEvidence"); ArrayNode cards = provided.putArray("endpointDefinitions");
    Map<String, ObjectNode> byPath = new LinkedHashMap<>();
    for (String at : programMaterialReferences(input)) {
      if (!at.startsWith("/records/")) continue;
      MaterialReference resolved = materialReference(input, input.at(at));
      if (!"PRESENT".equals(resolved.state()) || resolved.definitionPath() == null) continue;
      JsonNode value = input.at(resolved.definitionPath());
      if (!value.isObject() || !value.path("businessName").isTextual() || !value.path("role").isTextual()) continue;
      ObjectNode card = byPath.get(resolved.definitionPath());
      if (card == null) {
        card = JSON.objectNode().put("definitionPath", resolved.definitionPath()).put("businessName", value.path("businessName").asText()).put("role", value.path("role").asText());
        card.putArray("usedAt"); byPath.put(resolved.definitionPath(), card); cards.add(card);
      }
      ((ArrayNode) card.path("usedAt")).add(at);
    }
    ObjectNode inventory = programMaterialInventory(input);
    provided.set("definitionAvailability", inventory.path("definitionAvailability"));
    provided.set("materialRequestMenu", inventory.path("materialRequestMenu"));
    for (JsonNode error : inventory.path("preparationErrors")) preparationErrors.add(error.deepCopy());
    return receipt;
  }

  /** A separate, bounded judgment contract; it cannot express a PATCH or a new endpoint. */
  private static OntologyRefinementInput.PreparedRead prepareExistingClaimReview(
      String stage, ObjectNode input, ObjectNode map) {
    if (!Set.of("READ", "CHECK").contains(stage)
        || !OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION.equals(map.path("nativeReadingRepresentation").asText()))
      throw invalid("existing claim review stage or representation differs");
    requireExactFields(input, Set.of("schemaVersion", "taskRef", "scopeRef", "sourceBasis", "records", "questions",
        "evidenceMaterial", "providedEvidence"), "existing claim material");
    boolean programMaterial = usesProgramMaterialReview(map);
    boolean readingDriven = usesReadingDrivenClaimReview(map);
    boolean savedModel = usesSavedModelOrdinaryInput(map);
    if (!(readingDriven ? READING_DRIVEN_CLAIM_CONTRACT : programMaterial ? "ontology-existing-claim-with-program-material-menu" : "ontology-existing-claim-material")
        .equals(requiredText(input, "schemaVersion"))) throw invalid("existing claim schema");
    ObjectNode task = requiredObject(map, "scopedReadingTask");
    requireExactFields(task, Set.of("taskKey", "stage", "scopeRef", "scopeTaskRefs", "modelConfiguration", "protocolVersion"), "existing claim task");
    if (!stage.equals(requiredText(task, "stage")) || !requiredText(input, "taskRef").equals(requiredText(task, "taskKey"))
        || !requiredText(input, "scopeRef").equals(requiredText(task, "scopeRef"))
        || !"issue-guided-native-review".equals(requiredText(task, "protocolVersion")) || textArray(task, "scopeTaskRefs").isEmpty())
      throw invalid("existing claim task binding differs");
    requiredText(input, "sourceBasis"); requiredObject(task, "modelConfiguration");
    requiredObject(input, "evidenceMaterial"); requiredObject(input, "providedEvidence");
    List<String> records = scopedKeys(input, "records", "recordRef"), questions = scopedKeys(input, "questions", "questionRef");
    if (records.isEmpty() || questions.isEmpty()) throw invalid("empty existing claim scope");
    for (JsonNode row : input.path("records")) {
      requireExactFields(scopedRow(row), savedModel ? Set.of("recordRef", "category", "nativeRef", "value")
          : Set.of("recordRef", "category", "value"), "existing claim record");
      requiredText(scopedRow(row), "category"); requiredObject(scopedRow(row), "value");
    }
    if (savedModel) validateSavedModelOrdinaryInput(input, map);
    for (JsonNode value : input.path("questions")) {
      ObjectNode question = scopedRow(value);
      requireExactFields(question, Set.of("questionRef", "questionKind", "targetRefs", "reviewedFields", "scopeRef", "operationRefs"), "existing claim question");
      String kind = requiredText(question, "questionKind");
      List<String> targets = textArray(question, "targetRefs");
      if (!(readingDriven ? Set.of("MODEL_RECORD") : Set.of("EXISTING_RELATION_REFERENCE", "SCOPED_DEFINITION_CORRESPONDENCE")).contains(kind)
          || (readingDriven ? targets.isEmpty() : targets.size() != (kind.equals("EXISTING_RELATION_REFERENCE") ? 1 : 2))
          || new java.util.HashSet<>(targets).size() != targets.size() || !records.containsAll(targets)
          || !input.path("scopeRef").equals(question.path("scopeRef")) || textArray(question, "reviewedFields").isEmpty())
        throw invalid("existing claim question outside frozen scope");
      for (JsonNode record : input.path("records")) if (targets.contains(record.path("recordRef").asText())) {
        String category = record.path("category").asText();
        if (readingDriven ? !Set.of("entities", "identities", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics").contains(category)
            : kind.equals("EXISTING_RELATION_REFERENCE") ? !category.equals("relations") : !Set.of("entities", "objects").contains(category))
          throw invalid("existing claim question category differs");
      }
      textArray(question, "operationRefs");
    }
    if (programMaterial) return prepareProgramMaterialRequest(stage, input, map, questions);
    ObjectNode answer = closed("conclusion", finiteEnum(List.of("SUPPORTED", "CONTRADICTED", "UNRESOLVED")),
        "reason", string(), "limitations", array(string()));
    ObjectNode schema = closed("schemaVersion", constant(readingDriven ? READING_DRIVEN_CLAIM_CONTRACT + "-response" : "ontology-existing-claim-response"),
        "taskRef", constant(requiredText(input, "taskRef")), "questionAnswers", atomicFixedMap(questions, answer));
    schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
    String prompt = readingDriven ? readingDrivenClaimPrompt(map) : existingClaimPrompt("common.zh.txt") + "\n\n"
        + existingClaimPrompt(stage.toLowerCase(java.util.Locale.ROOT) + ".zh.txt") + "\n\n" + existingClaimPrompt("output.zh.txt");
    ObjectNode outbound = SAVED_MODEL_WITH_ENDPOINT_DEFINITIONS.equals(map.path("ordinaryInputRepresentation").asText())
        ? withOrdinaryEndpointDefinitions(input) : input;
    var request = new StructuredModelRequest(requiredText(input, "taskRef"), stage.equals("READ") ? "ONTOLOGY_SCOPED_READ" : "ONTOLOGY_SCOPED_CHECK",
        prompt, CANONICAL.encodeCanonical(outbound), CANONICAL.encodeCanonical(schema), MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request, outbound, schema, map, request.presentedUtf8Bytes());
  }

  private static OntologyRefinementInput.PreparedRead prepareProgramMaterialRequest(
      String stage, ObjectNode input, ObjectNode map, List<String> questions) {
    ObjectNode provided = requiredObject(input, "providedEvidence");
    ObjectNode inventory = programMaterialInventory(input);
    if (!inventory.path("preparationErrors").isEmpty()
        || !inventory.path("definitionAvailability").equals(requiredObject(provided, "definitionAvailability"))
        || !inventory.path("materialRequestMenu").equals(requiredObject(provided, "materialRequestMenu")))
      throw invalid("program material inventory differs from outbound input");
    requiredObject(provided, "materialRequestMenu");
    ObjectNode answers = closedObject(), properties = answers.putObject("properties");
    ArrayNode required = answers.putArray("required");
    for (JsonNode raw : input.path("questions")) {
      ObjectNode question = scopedRow(raw);
      List<String> fields = textArray(question, "reviewedFields");
      List<String> choices = programMaterialChoices(input, question);
      ObjectNode requests = array(choices.isEmpty() ? string() : finiteEnum(choices)).put("maxItems", choices.size());
      ObjectNode unknowns = array(closed("statement", string(), "relevantFields", array(finiteEnum(fields)).put("maxItems", 16))).put("maxItems", 16);
      ObjectNode answer = closed("conclusion", finiteEnum(List.of("SUPPORTED", "CONTRADICTED", "UNRESOLVED")),
          "reason", string(), "materialRequests", requests, "businessUnknowns", unknowns);
      addProperty(properties, required, requiredText(question, "questionRef"), answer);
    }
    ObjectNode schema = closed("schemaVersion", constant("ontology-existing-claim-with-program-material-menu-response"),
        "taskRef", constant(requiredText(input, "taskRef")), "questionAnswers", answers);
    schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
    String prompt = programMaterialPrompt("common.zh.txt") + "\n\n" + programMaterialPrompt(stage.toLowerCase(java.util.Locale.ROOT) + ".zh.txt");
    var request = new StructuredModelRequest(requiredText(input, "taskRef"), stage.equals("READ") ? "ONTOLOGY_SCOPED_READ" : "ONTOLOGY_SCOPED_CHECK",
        prompt, CANONICAL.encodeCanonical(input), CANONICAL.encodeCanonical(schema), MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request, input, schema, map, request.presentedUtf8Bytes());
  }

  private static String programMaterialPrompt(String name) {
    String path = "/prompts/evidence-ontology/program-owned-material-review/" + name;
    try (InputStream in = OntologyRefinementMaterial.class.getResourceAsStream(path)) {
      if (in == null) throw invalid("missing program material prompt");
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) { throw new IllegalStateException("cannot read program material prompt", failure); }
  }

  private static String readingDrivenClaimPrompt() {
    try (InputStream in = OntologyRefinementMaterial.class.getResourceAsStream("/prompts/evidence-ontology/reading-driven-records/review.zh.txt")) {
      if (in == null) throw invalid("missing reading-driven claim prompt");
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) { throw new IllegalStateException("cannot read reading-driven claim prompt", failure); }
  }

  private static String readingDrivenClaimPrompt(ObjectNode map) {
    String prompt = readingDrivenClaimPrompt();
    if (!usesSavedModelOrdinaryInput(map)) return prompt;
    String rule = requiredText(requiredObject(map, "existingClaimAuthority"), "sourceProjectionRule");
    if (org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1.equals(rule)) return prompt;
    prompt += "\n\n以下读法只解释 /evidenceMaterial 子树，该子树视作说明中的输入根；taskAddresses、referencePaths、evidencePaths均相对该子树，外层records、nativeRef和questions不参与解码。"
        + "原材料中关于回答taskRef的说明只解释首轮材料，不构成本轮回答义务；本轮回答严格服从当前JSON Schema和本轮taskRef。";
    prompt += "\n\n" + ordinaryReadingGuide("compact-reading");
    if (org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_SHARED_PRIOR_READING_PROJECTION.equals(rule))
      prompt += "\n\n" + ordinaryReadingGuide("shared-prior-reading");
    return prompt;
  }

  private static String ordinaryReadingGuide(String directory) {
    String path = "/prompts/evidence-ontology/" + directory + "/common.zh.txt";
    try (InputStream in = OntologyRefinementMaterial.class.getResourceAsStream(path)) {
      if (in == null) throw invalid("missing ordinary reading guide");
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) { throw new IllegalStateException("cannot read ordinary reading guide", failure); }
  }

  private static boolean usesSavedModelOrdinaryInput(ObjectNode map) {
    if (!map.has("ordinaryInputRepresentation")) return false;
    if (!supportsOrdinaryInputRepresentation(map.path("ordinaryInputRepresentation").asText())
        || !usesReadingDrivenClaimReview(map) || !"ALL_MODEL_RECORDS".equals(map.path("ordinaryReviewScope").asText()))
      throw invalid("ordinary input representation or route differs");
    return true;
  }

  private static void validateSavedModelOrdinaryInput(ObjectNode input, ObjectNode map) {
    ObjectNode authority = requiredObject(map, "existingClaimAuthority");
    for (String field : List.of("privateMaterialOutcomeSha256", "preparedMaterialSha256", "questionMenuSha256",
        "restoredMaterialSha256", "modelEvidenceSha256", "nativeRecordBindingsSha256"))
      if (!requiredText(authority, field).matches("[0-9a-f]{64}")) throw invalid("ordinary authority digest differs");
    String rule = requiredText(authority, "sourceProjectionRule");
    if (!org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.supportsScopedProjectionRule(rule))
      throw invalid("ordinary source projection rule differs");
    ObjectNode model = requiredObject(input, "evidenceMaterial");
    String expectedSchema = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_PROJECTION_V1.equals(rule)
        ? "ontology-reading-driven-input"
        : org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_SOURCE_LABELS_READING_PROJECTION.equals(rule)
        ? org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRequestFactory.SCOPED_READING_PROJECTION : rule;
    if (!expectedSchema.equals(model.path("schemaVersion").asText())
        || !nativeMaterialHash(model).equals(authority.path("modelEvidenceSha256").asText())
        || !nativeRecordBindingsSha256(requiredArray(input, "records")).equals(authority.path("nativeRecordBindingsSha256").asText()))
      throw invalid("ordinary saved model or native bindings differ");
    Set<String> tasks = new HashSet<>(textArray(requiredObject(map, "scopedReadingTask"), "scopeTaskRefs"));
    for (JsonNode row : input.path("records"))
      if (!model.at("/task/taskRef").asText().equals(row.at("/nativeRef/taskRef").asText())
          || !tasks.contains(row.at("/nativeRef/taskRef").asText())) throw invalid("ordinary native record owner differs");
  }

  static String nativeRecordBindingsSha256(ArrayNode records) {
    ArrayNode bindings = JSON.arrayNode(); Set<String> refs = new HashSet<>(), addresses = new HashSet<>();
    for (JsonNode raw : records) {
      ObjectNode row = scopedRow(raw), nativeRef = requiredObject(row, "nativeRef");
      requireExactFields(row, Set.of("recordRef", "category", "nativeRef", "value"), "ordinary claim record");
      requireExactFields(nativeRef, Set.of("taskRef", "category", "path"), "ordinary native record address");
      var address = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyRecordRef(
          requiredText(nativeRef, "taskRef"), requiredText(nativeRef, "category"), requiredText(nativeRef, "path"));
      if (!requiredText(row, "category").equals(address.category()) || !refs.add(requiredText(row, "recordRef"))
          || !addresses.add(nativeMaterialHash(nativeRef))) throw invalid("ordinary native record identity differs");
      ObjectNode binding = bindings.addObject().put("recordRef", row.path("recordRef").asText())
          .put("category", address.category()).put("valueSha256", nativeMaterialHash(requiredObject(row, "value")));
      binding.set("nativeRef", nativeRef.deepCopy());
    }
    return nativeMaterialHash(bindings);
  }

  private static String existingClaimPrompt(String name) {
    String path = "/prompts/evidence-ontology/existing-claim-review/" + name;
    try (InputStream in = OntologyRefinementMaterial.class.getResourceAsStream(path)) {
      if (in == null) throw invalid("missing existing claim prompt");
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) { throw new IllegalStateException("cannot read existing claim prompt", failure); }
  }

  /** Only a projection of an authenticated packet. The owning composition supplies its authority. */
  private static ObjectNode locateExistingEvidence(ObjectNode packet, ArrayNode evidence) {
    Map<String, ObjectNode> bodies = new LinkedHashMap<>(), units = new LinkedHashMap<>();
    for (JsonNode body : packet.path("sourceUnits")) {
      ObjectNode row = scopedRow(body); String ref = requiredText(row, "sourceRef");
      if (bodies.putIfAbsent(ref, row) != null) throw invalid("duplicate existing source");
    }
    for (JsonNode unit : packet.path("codeUnits")) {
      ObjectNode row = scopedRow(unit);
      if (units.putIfAbsent(requiredText(row, "unitRef"), row) != null) throw invalid("duplicate existing unit");
    }
    ObjectNode result = JSON.objectNode(); ArrayNode items = result.putArray("items");
    for (JsonNode value : evidence) {
      ObjectNode old = scopedRow(value), original = requiredObject(old, "originalEvidence");
      String task = requiredText(old, "taskRef"), quote = normalizeExistingLineEndings(requiredText(original, "quote"));
      Map<String, ObjectNode> matches = new LinkedHashMap<>();
      String declared = packet.path("taskSourceAliases").path(task).path(original.path("sourceRef").asText()).asText();
      for (JsonNode allowed : packet.path("taskCodeUnits").path(task)) {
        ObjectNode unit = units.get(allowed.asText()); if (unit == null) throw invalid("existing unit missing");
        ObjectNode body = bodies.get(requiredText(unit, "sourceRef")); if (body == null) throw invalid("existing body missing");
        String text = requiredText(body, "text"); ObjectNode physical = requiredObject(body, "physical");
        if (!OntologyPublicationSupport.sha256Hex(text.getBytes(StandardCharsets.UTF_8)).equals(requiredText(body, "bodySha256"))
            || !physical.at("/range/lengthUtf16").isIntegralNumber() || physical.at("/range/lengthUtf16").asInt() != text.length()
            || !physical.at("/range/startOffsetUtf16").isIntegralNumber() || physical.at("/range/startOffsetUtf16").asInt() < 0)
          throw invalid("existing body or range drift");
        String normalized = normalizeExistingLineEndings(text); int[] offsets = existingNormalizedOffsets(text);
        for (int at = normalized.indexOf(quote); at >= 0; at = normalized.indexOf(quote, at + 1)) {
          int first = 1 + (int) normalized.substring(0, at).chars().filter(c -> c == '\n').count();
          int last = first + (int) quote.chars().filter(c -> c == '\n').count();
          if (first < liveLine(unit, "startLine") || last > liveLine(unit, "endLine")) continue;
          int start = Math.addExact(physical.at("/range/startOffsetUtf16").asInt(), offsets[at]);
          int end = Math.addExact(physical.at("/range/startOffsetUtf16").asInt(), offsets[at + quote.length()]);
          String key = requiredText(physical, "path") + "\n" + requiredText(physical, "sha256") + "\n" + start + ":" + end;
          ObjectNode match = matches.get(key);
          if (match == null) {
            match = JSON.objectNode().put("path", physical.path("path").asText()).put("sha256", physical.path("sha256").asText())
                .put("startOffsetUtf16", start).put("endOffsetUtf16", end).put("quote", text.substring(offsets[at], offsets[at + quote.length()]));
            match.putArray("unitRefs"); matches.put(key, match);
          }
          ArrayNode aliases = (ArrayNode) match.path("unitRefs");
          if (!containsText(aliases, allowed.asText())) aliases.add(allowed.asText());
        }
      }
      List<ObjectNode> declaredMatches = matches.values().stream().filter(m -> !declared.isBlank() && containsText(m.path("unitRefs"), declared)).toList();
      List<ObjectNode> selected = declaredMatches.size() == 1 ? declaredMatches : new ArrayList<>(matches.values());
      ObjectNode row = items.addObject().put("evidenceRef", requiredText(old, "evidenceRef")).put("taskRef", task)
          .put("recordPath", requiredText(old, "recordPath")).put("physicalMatchCount", selected.size())
          .put("locationStatus", selected.size() == 1 ? "UNIQUE_PHYSICAL_MATCH" : selected.isEmpty() ? "NOT_LOCATED" : "AMBIGUOUS")
          .put("originalDeclaredSourceMatches", selected.size() == 1 && containsText(selected.get(0).path("unitRefs"), declared))
          .put("semanticAcceptance", "NOT_ESTABLISHED_BY_LOCATION");
      row.set("originalEvidence", original.deepCopy()); ArrayNode found = row.putArray("matches"); selected.forEach(found::add);
    }
    return result;
  }

  private static String normalizeExistingLineEndings(String text) { return text.replace("\r\n", "\n").replace('\r', '\n'); }

  private static int[] existingNormalizedOffsets(String text) {
    int[] offsets = new int[normalizeExistingLineEndings(text).length() + 1]; int normalized = 0;
    for (int original = 0; original < text.length(); original++) {
      offsets[normalized++] = original;
      if (text.charAt(original) == '\r' && original + 1 < text.length() && text.charAt(original + 1) == '\n') original++;
    }
    offsets[normalized] = text.length(); return offsets;
  }

  /** Constructs finite group material from authenticated records and their exact source slices. */
  public static ArrayNode prepareNativeReviewGoals(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      ObjectNode scopePlan, ObjectNode modelConfiguration) {
    return prepareNativeReviewGoals(handoff, scopePlan, modelConfiguration, false);
  }

  public static ArrayNode prepareIssueGuidedNativeReviewGoals(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      ObjectNode scopePlan, ObjectNode modelConfiguration) {
    return prepareIssueGuidedNativeReviewGoals(handoff,scopePlan,modelConfiguration,null);
  }
  public static ArrayNode prepareIssueGuidedNativeReviewGoals(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      ObjectNode scopePlan,ObjectNode modelConfiguration,String readingRepresentation) {
    if (!"ontology-issue-guided-native-handoff".equals(handoff.directory().path("schemaVersion").asText()))
      throw invalid("issue-guided preparation requires its authenticated directory");
    return prepareNativeReviewGoals(handoff, scopePlan, modelConfiguration, true,readingRepresentation);
  }

  private static ArrayNode prepareNativeReviewGoals(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      ObjectNode scopePlan, ObjectNode modelConfiguration, boolean issueGuided) {
    return prepareNativeReviewGoals(handoff,scopePlan,modelConfiguration,issueGuided,null);
  }
  private static ArrayNode prepareNativeReviewGoals(OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff,
      ObjectNode scopePlan,ObjectNode modelConfiguration,boolean issueGuided,String readingRepresentation) {
    Objects.requireNonNull(handoff, "native handoff"); Objects.requireNonNull(scopePlan, "scope plan");
    Objects.requireNonNull(modelConfiguration, "frozen model configuration");
    boolean businessReview=scopePlan.has("primaryReviewRole");
    if(businessReview && (!issueGuided || !"BUSINESS_DEFINITION".equals(scopePlan.path("primaryReviewRole").asText())))
      throw invalid("native primary review role differs");
    Set<String> businessRefs=businessReview?handoff.businessDefinitionRefs():Set.of();
    ObjectNode directory = handoff.directory(), sourcePacket = handoff.sourcePacket(), provenance = handoff.provenance();
    Map<String, JsonNode> records = new LinkedHashMap<>(), contexts = new LinkedHashMap<>(), units = new LinkedHashMap<>(), bodies = new LinkedHashMap<>();
    for (JsonNode row : directory.path("records")) records.put(row.path("recordRef").asText(), row);
    for (JsonNode task : directory.path("tasks")) contexts.put(task.path("taskRef").asText(), task.path("readingContext"));
    for (JsonNode unit : sourcePacket.path("codeUnits")) units.put(unit.path("unitRef").asText(), unit);
    for (JsonNode body : sourcePacket.path("sourceUnits")) bodies.put(body.path("sourceRef").asText(), body);
    Set<String> primarySeen = new HashSet<>(); ArrayNode goals = JSON.arrayNode();
    for (JsonNode scope : scopePlan.path("scopes")) {
      String scopeRef = requiredText(scopedRow(scope), "scopeRef"), taskRef = scopeRef + ":read";
      ObjectNode input = JSON.objectNode().put("schemaVersion", issueGuided
          ? "ontology-issue-guided-native-reading" : "ontology-native-reading-review-material")
          .put("taskRef", taskRef).put("scopeRef", scopeRef).put("sourceBasis", handoff.basis().snapshotId().value());
      ArrayNode supplied = input.putArray("records"), questions = input.putArray("questions"), permissions = input.putArray("allowedChanges");
      ObjectNode taskContexts = input.putObject("taskContexts");
      Set<String> included = new LinkedHashSet<>(), primary = new LinkedHashSet<>(), taskRefs = new java.util.TreeSet<>(), codeRefs = new java.util.TreeSet<>();
      for (JsonNode ref : scope.path("primaryRecordRefs")) {
        if (!records.containsKey(ref.asText()) || !primarySeen.add(ref.asText())
            || businessReview&&!businessRefs.contains(ref.asText())) throw invalid("native primary membership differs");
      }
      if(businessReview)for(JsonNode ref:scope.path("auxiliaryPrimaryRecordRefs"))
        if(!ref.isTextual() || !records.containsKey(ref.asText()) || businessRefs.contains(ref.asText())
            || !primarySeen.add(ref.asText()))throw invalid("native auxiliary membership differs");
      for (JsonNode ref : scope.path("readableRecordRefs")) {
        JsonNode record = records.get(ref.asText());
        if (record == null || !containsText(scope.path("primaryRecordRefs"), ref.asText())
            || !provenance.path("taskAuthentication").path(record.at("/nativeRef/taskRef").asText()).path("readable").asBoolean())
          throw invalid("native readable member has no capture/source authority");
        primary.add(ref.asText()); included.add(ref.asText());
      }
      for (JsonNode ref : scope.path("readableContextRecordRefs")) {
        JsonNode record = records.get(ref.asText());
        if (record == null || !provenance.path("taskAuthentication").path(record.at("/nativeRef/taskRef").asText()).path("readable").asBoolean())
          throw invalid("native context has no capture/source authority");
        included.add(ref.asText());
      }
      if(businessReview) {
        Set<String> ordered=new LinkedHashSet<>();
        for(JsonNode ref:scope.path("readingRecordOrder"))
          if(!ref.isTextual() || !included.contains(ref.asText()) || !ordered.add(ref.asText()))
            throw invalid("native reading record order differs");
        if(!ordered.equals(included))throw invalid("native reading record order omitted members");
        included=ordered;
      }
      List<String> operations = new ArrayList<>();
      for (String ref : included) if ("actions".equals(records.get(ref).path("category").asText())) operations.add(ref);
      for (String ref : included) {
        JsonNode record = records.get(ref); String task = record.at("/nativeRef/taskRef").asText(), category = record.path("category").asText();
        if (category.equals("entities")) category = "objects";
        ObjectNode value = supplied.addObject().put("recordRef", ref).put("category", category).putObject("value");
        value.set("nativeRef", record.path("nativeRef").deepCopy()); value.set("definition", record.path("nativeValue").deepCopy());
        if (issueGuided) {
          value.put("recordValidationState", record.path("recordValidationState").asText("UNCLASSIFIED"));
          ArrayNode known = value.putArray("knownIssues");
          for (JsonNode issue : record.path("issues")) {
            ObjectNode suppliedIssue = known.addObject();
            for (String key : List.of("issueRef", "fieldPath", "code", "layer", "severity", "expected", "actual"))
              if (issue.has(key)) suppliedIssue.set(key, issue.path(key).deepCopy());
          }
        }
        taskRefs.add(task);
        if (!primary.contains(ref)) continue;
        String questionRef = "member-review:" + nativeMaterialHash(JSON.objectNode().put("scope", scopeRef).put("member", ref));
        ObjectNode question = questions.addObject().put("questionRef", questionRef)
            .put("problem", "核对该原生定义的具体业务含义、归属、联系及适用范围；仅在实际原文支持时提出分项补充，不推定全局同一或唯一父对象。");
        if (issueGuided && (!value.path("knownIssues").isEmpty()
            || !"VALID_FOR_REVIEW".equals(value.path("recordValidationState").asText())))
          question.put("problem", "先逐项核对本记录knownIssues中的准确问题及隔离位置，再核具体含义、归属、联系和适用范围；未解决问题不得用KEEP掩盖。缺定义、缺原文和漏答分别说明，不预设正确后像。");
        question.putArray("targetRefs").add(ref); question.putArray("requestedFacets").add("MEMBER_REVIEW");
        ArrayNode operationRefs = question.putArray("operationRefs"); operations.forEach(operationRefs::add);
        ObjectNode permission = permissions.addObject().put("recordRef", ref); permission.putArray("fields");
        ArrayNode kinds = permission.putArray("statementKinds").add("MEMBER_REVIEW");
        if (category.equals("objects")) kinds.add("OBJECT_BOUNDARY").add("RELATION_FACT").add("DISPLAY_SUGGESTION");
        if (category.equals("relations")) kinds.add("RELATION_FACET");
      }
      for (String task : taskRefs) {
        JsonNode context = contexts.get(task); if (context == null) throw invalid("native task context missing");
        taskContexts.set(task, context.deepCopy());
        for (JsonNode unit : sourcePacket.path("taskCodeUnits").path(task)) codeRefs.add(unit.asText());
      }
      ArrayNode codeUnits = input.putArray("codeUnits"), sourceUnits = input.putArray("sourceUnits"); Set<String> sourceRefs = new LinkedHashSet<>();
      for (String ref : codeRefs) {
        JsonNode unit = units.get(ref); if (unit == null) throw invalid("native source unit missing");
        if (issueGuided) {
          ObjectNode modelUnit = codeUnits.addObject();
          for (String key : List.of("unitRef", "sourceRef", "startLine", "endLine")) modelUnit.set(key, unit.path(key).deepCopy());
        } else codeUnits.add(unit.deepCopy());
        sourceRefs.add(unit.path("sourceRef").asText());
      }
      for (String ref : sourceRefs) {
        JsonNode body = bodies.get(ref); if (body == null) throw invalid("native source body missing");
        if (issueGuided) sourceUnits.addObject().put("sourceRef", ref).put("text", body.path("text").asText());
        else sourceUnits.add(body.deepCopy());
      }
      input.putArray("acceptedRecords"); input.putArray("sourceMenu");
      ObjectNode map = JSON.objectNode(); map.putArray("supplementAuthorization"); map.putObject("supplementUnits");
      if (issueGuided) {
        ObjectNode anchors = map.putObject("nativeRecordAnchors");
        for (String ref : included) {
          JsonNode anchor = records.get(ref).path("originalAnchor");
          if (anchor.isObject()) anchors.set(ref, anchor.deepCopy());
        }
        ObjectNode aliases = map.putObject("nativeSourceAliases");
        for (String taskRefForSources : taskRefs) {
          JsonNode sourceAliases = sourcePacket.path("taskSourceAliases").path(taskRefForSources);
          if (sourceAliases.isObject()) aliases.set(taskRefForSources, sourceAliases.deepCopy());
        }
      }
      ObjectNode task = map.putObject("scopedReadingTask").put("protocolVersion", issueGuided
          ? "issue-guided-native-review" : "native-first-reading-review")
          .put("stage", "READ").put("taskKey", taskRef).put("scopeRef", scopeRef);
      ArrayNode fixedTasks = task.putArray("scopeTaskRefs"); taskRefs.forEach(fixedTasks::add);
      task.set("modelConfiguration", modelConfiguration.deepCopy());
      map.putObject("nativeHandoff").put("directorySha256", provenance.path("directorySha256").asText())
          .put("sourcePacketSha256", provenance.path("sourcePacketSha256").asText())
          .put("scopePlanSha256", nativeMaterialHash(scopePlan));
      ObjectNode goal = goals.addObject().put("scopeRef", scopeRef).put("initialStage", primary.isEmpty() ? "BLOCKED" : "READ")
          .putNull("stableIdentity").put("nextRound", 1);
      if (primary.isEmpty()) goal.put("blockReason", businessReview&&scope.path("primaryRecordRefs").isEmpty()
          ? "NO_BUSINESS_PRIMARY" : "NO_AUTHENTICATED_READABLE_MEMBERS");
      goal.set("input", input); goal.set("sourceMap", map);
      if(readingRepresentation!=null)withNativeReadingRepresentation(JSON.arrayNode().add(goal),readingRepresentation);
      if (!primary.isEmpty() && readingRepresentation==null) prepareScopedLive("READ", input, map);
    }
    for (JsonNode ref : scopePlan.path("unassignedRecordRefs"))
      if (!records.containsKey(ref.asText()) || !primarySeen.add(ref.asText())) throw invalid("native unassigned membership differs");
    if (issueGuided && scopePlan.has("unselectedPrimaryRecordRefs")) {
      for (JsonNode ref : scopePlan.path("unselectedPrimaryRecordRefs"))
        if (!ref.isTextual() || !records.containsKey(ref.asText()) || !primarySeen.add(ref.asText()))
          throw invalid("native unselected membership differs");
    }
    if (!primarySeen.equals(records.keySet())) throw invalid("native scope omitted registered members");
    if(readingRepresentation!=null) {
      boolean missingUses=false;
      if(OntologyNativeReadingHandoff.usesBusinessUseContexts(readingRepresentation))for(JsonNode goal:goals)
        for(JsonNode context:goal.at("/input/taskContexts"))missingUses|=!context.has("businessUses");
      if(missingUses)handoff.withAuthenticatedUseContexts(goals);
      for(JsonNode row:goals)if(!"BLOCKED".equals(row.path("initialStage").asText()))prepareScopedLive("READ",requiredObject(scopedRow(row),"input"),requiredObject(scopedRow(row),"sourceMap"));
    }
    return goals;
  }

  /** Authenticated observations become questions, never replacement business values or authority. */
  public static ArrayNode withNativeIssueFocus(ArrayNode originalGoals,ObjectNode focus,String declarationSha256) {
    requireExactFields(focus,Set.of("schemaVersion","author","issues"),"native issue focus");
    if (!"ontology-native-issue-focus".equals(requiredText(focus,"schemaVersion"))
        || requiredText(focus,"author").length()>256 || !declarationSha256.matches("[0-9a-f]{64}")
        || !declarationSha256.equals(nativeMaterialHash(focus)) || !focus.path("issues").isArray()
        || focus.path("issues").isEmpty() || focus.path("issues").size()>32) throw invalid("native issue focus declaration");
    ArrayNode goals=originalGoals.deepCopy(); Set<String> positions=new HashSet<>();
    for (JsonNode value : focus.path("issues")) {
      ObjectNode issue=scopedRow(value);
      requireExactFields(issue,Set.of("recordRef","nativeValueSha256","originalRawSha256","fieldPath","problem"),"native issue focus item");
      String ref=requiredText(issue,"recordRef"),problem=requiredText(issue,"problem");
      if(problem.length()>4000 || !issue.path("nativeValueSha256").asText().matches("[0-9a-f]{64}")
          || !issue.path("originalRawSha256").asText().matches("[0-9a-f]{64}")
          || !(issue.path("fieldPath").isNull() || issue.path("fieldPath").isTextual())
          || !positions.add(ref+":"+issue.path("fieldPath").toString())) throw invalid("native issue focus item");
      ObjectNode foundGoal=null,foundQuestion=null,foundRecord=null;
      for(JsonNode rawGoal:goals) {
        ObjectNode goal=scopedRow(rawGoal);
        for(JsonNode rawQuestion:goal.at("/input/questions")) if(textArray(scopedRow(rawQuestion),"targetRefs").contains(ref)) {
          if(foundQuestion!=null)throw invalid("native issue focus primary ambiguous");
          foundGoal=goal;foundQuestion=scopedRow(rawQuestion);
          for(JsonNode row:goal.at("/input/records"))if(ref.equals(row.path("recordRef").asText()))foundRecord=scopedRow(row);
        }
      }
      if(foundGoal==null || foundRecord==null || !"issue-guided-native-review".equals(foundGoal.at("/sourceMap/scopedReadingTask/protocolVersion").asText()))
        throw invalid("native issue focus outside primary scope");
      ObjectNode before=requiredObject(requiredObject(foundRecord,"value"),"definition");
      if(!nativeMaterialHash(before).equals(issue.path("nativeValueSha256").asText())
          || !issue.path("originalRawSha256").equals(foundGoal.at("/sourceMap/nativeRecordAnchors").path(ref).path("originalRawSha256")))
        throw invalid("native issue focus preimage or raw drift");
      String field=issue.path("fieldPath").isNull() ? "" : issue.path("fieldPath").asText();
      if(!field.isEmpty() && (!field.startsWith("/") || field.length()>512 || before.at(field).isMissingNode()))
        throw invalid("native issue focus field missing");
      foundQuestion.put("problem",requiredText(foundQuestion,"problem")+"\n既有源码审阅提出的具体疑点，须独立核对是否成立，不把它当成答案。位置："+(field.isEmpty()?"整个当前定义":field)+"；问题："+problem);
      ObjectNode map=requiredObject(foundGoal,"sourceMap");
      ObjectNode witness=map.path("nativeIssueFocus") instanceof ObjectNode existing ? existing : map.putObject("nativeIssueFocus")
          .put("schemaVersion","ontology-native-issue-focus-witness").put("declarationSha256",declarationSha256)
          .put("author",requiredText(focus,"author")).put("purpose","QUESTION_ONLY_NOT_BUSINESS_ACCEPTANCE");
      witness.withArray("issues").add(issue.deepCopy());
    }
    return goals;
  }

  private static String nativeMaterialHash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  /** Native group reads review existing members; they never grant batch field replacement. */
  private static OntologyRefinementInput.PreparedRead prepareNativeReview(
      String stage, ObjectNode input, ObjectNode sourceMap) {
    if (!Set.of("READ", "CHECK").contains(stage)) throw invalid("native group stage is not a field correction");
    boolean mappedReading=nativeReadingContextSelected(sourceMap);
    if(mappedReading)input=authenticateNativeRepairPresentedInput(input,sourceMap);
    Set<String> fields = new LinkedHashSet<>(Set.of("schemaVersion", "taskRef", "scopeRef", "sourceBasis",
        "records", "questions", "acceptedRecords", "allowedChanges", "sourceUnits", "codeUnits", "sourceMenu", "taskContexts"));
    if (stage.equals("CHECK")) fields.addAll(Set.of("actualProposal", "atoms"));
    requireExactFields(input, fields, "native review input");
    boolean issueGuided = "issue-guided-native-review".equals(sourceMap.at("/scopedReadingTask/protocolVersion").asText());
    String materialSchema = issueGuided ? "ontology-issue-guided-native-reading" : "ontology-native-reading-review-material";
    String responseSchema = issueGuided ? "ontology-issue-guided-native-response" : "ontology-native-reading-review-response";
    if (!materialSchema.equals(requiredText(input, "schemaVersion")))
      throw invalid("native review material schema");
    String task = requiredText(input, "taskRef"), scope = requiredText(input, "scopeRef");
    ObjectNode binding = requiredObject(sourceMap, "scopedReadingTask");
    requireExactFields(binding, Set.of("taskKey", "stage", "scopeRef", "scopeTaskRefs", "modelConfiguration", "protocolVersion"), "native task");
    if (!task.equals(requiredText(binding, "taskKey")) || !stage.equals(requiredText(binding, "stage"))
        || !scope.equals(requiredText(binding, "scopeRef")) || textArray(binding, "scopeTaskRefs").isEmpty())
      throw invalid("native task binding");
    requiredObject(binding, "modelConfiguration");
    ObjectNode contexts = requiredObject(input, "taskContexts");
    List<String> scopeTasks = textArray(binding, "scopeTaskRefs");
    validateNativeTaskContexts(contexts,scopeTasks,nativeUseContextSelected(sourceMap));

    List<String> records = scopedKeys(input, "records", "recordRef"), questions = scopedKeys(input, "questions", "questionRef"),
        accepted = scopedKeys(input, "acceptedRecords", "itemRef"), units = scopedKeys(input, "codeUnits", "unitRef");
    if (records.isEmpty() || questions.isEmpty() || units.isEmpty()) throw invalid("native review scope is empty");
    List<String> primary = new ArrayList<>(), objects = new ArrayList<>(), relations = new ArrayList<>(), operations = new ArrayList<>();
    for (JsonNode row : input.path("records")) {
      ObjectNode record = scopedRow(row);
      requireExactFields(record, Set.of("recordRef", "category", "value"), "native record");
      requiredObject(record, "value");
      if ("objects".equals(requiredText(record, "category"))) objects.add(requiredText(record, "recordRef"));
      if ("relations".equals(record.path("category").asText())) relations.add(requiredText(record, "recordRef"));
    }
    for (JsonNode row : input.path("questions")) {
      ObjectNode question = scopedRow(row);
      requireExactFields(question, Set.of("questionRef", "targetRefs", "requestedFacets", "operationRefs", "problem"), "native member question");
      List<String> targets = textArray(question, "targetRefs");
      if (targets.size() != 1 || !records.contains(targets.get(0)) || primary.contains(targets.get(0)))
        throw invalid("native member must have one exact review position");
      primary.add(targets.get(0)); requiredText(question, "problem"); textArray(question, "requestedFacets");
      for (String operation : textArray(question, "operationRefs")) if (!operations.contains(operation)) operations.add(operation);
    }
    Set<String> permitted = new HashSet<>();
    for (JsonNode row : input.path("allowedChanges")) {
      ObjectNode permission = scopedRow(row);
      requireExactFields(permission, Set.of("recordRef", "fields", "statementKinds"), "native member permission");
      String ref = requiredText(permission, "recordRef");
      List<String> kinds = textArray(permission, "statementKinds");
      if (!primary.contains(ref) || !permitted.add(ref) || !textArray(permission, "fields").isEmpty()
          || !kinds.contains("MEMBER_REVIEW")
          || !Set.of("MEMBER_REVIEW", "OBJECT_BOUNDARY", "RELATION_FACT", "RELATION_FACET", "DISPLAY_SUGGESTION").containsAll(kinds))
        throw invalid("native group cannot grant field edits or context writes");
    }
    if (permitted.size() != primary.size()) throw invalid("native member permission missing");
    List<String> sources = scopedKeys(input, "sourceUnits", "sourceRef");
    Map<String, String> bodies = new LinkedHashMap<>();
    for (JsonNode row : input.path("sourceUnits")) {
      if (issueGuided) requireExactFields(scopedRow(row), Set.of("sourceRef", "text"), "issue-guided source");
      bodies.put(requiredText(scopedRow(row), "sourceRef"), requiredText(scopedRow(row), "text"));
    }
    for (JsonNode row : input.path("codeUnits")) {
      ObjectNode unit = scopedRow(row); String ref = requiredText(unit, "sourceRef");
      if (issueGuided) requireExactFields(unit, Set.of("unitRef", "sourceRef", "startLine", "endLine"), "issue-guided code unit");
      int start = liveLine(unit, "startLine"), end = liveLine(unit, "endLine");
      if (!sources.contains(ref) || end < start || end > bodies.get(ref).split("\\n", -1).length)
        throw invalid("native source unit range");
    }
    ObjectNode defs = JSON.objectNode();
    defs.set("primaryRef", finiteEnum(primary));
    if (!issueGuided || !objects.isEmpty()) defs.set("objectRef", finiteEnum(objects));
    if (!issueGuided || !relations.isEmpty()) defs.set("relationRef", finiteEnum(relations));
    if (!issueGuided || !operations.isEmpty()) defs.set("operationRef", finiteEnum(operations));
    defs.set("evidence", closed("unitRef", finiteEnum(units), "startLine", JSON.objectNode().put("type", "integer").put("minimum", 1),
        "endLine", JSON.objectNode().put("type", "integer").put("minimum", 1)));
    ObjectNode alternatives = JSON.objectNode(); ArrayNode statements = alternatives.putArray("anyOf");
    statements.add(closed("kind", constant("MEMBER_REVIEW"), "targetRef", scopedDef("primaryRef"),
        "disposition", enumeration(List.of("KEEP", "ISSUE", "NEEDS_SOURCE", "UNRESOLVED")),
        "problemCode", enumeration(issueGuided ? List.of("NONE", "OWNER", "REFERENCE", "QUANTITY", "CONDITION", "GENERIC", "MISSING_SOURCE", "DEFINITION_REQUIRED", "OTHER")
            : List.of("NONE", "OWNER", "REFERENCE", "QUANTITY", "CONDITION", "GENERIC", "MISSING_SOURCE", "OTHER")),
        "field", nullable(string()), "scope", string(), "text", string(), "evidence", array(scopedDef("evidence"))));
    if (!issueGuided || !objects.isEmpty()) {
    statements.add(closed("kind", constant("OBJECT_BOUNDARY"), "targetRef", scopedDef("primaryRef"),
        "decision", enumeration(List.of("PART_WHOLE", "INDEPENDENT_WITH_ASSOCIATIONS", "ASSOCIATION_ONLY", "NOT_ESTABLISHED")),
        "relatedObjectRefs", array(scopedDef("objectRef")), "partRef", nullable(scopedDef("objectRef")),
        "wholeRef", nullable(scopedDef("objectRef")), "scope", string(), "text", string(), "evidence", array(scopedDef("evidence"))));
    statements.add(closed("kind", constant("RELATION_FACT"), "targetRef", scopedDef("primaryRef"),
        "relationKind", enumeration(List.of("ASSOCIATION", "PART_WHOLE")), "fromRef", scopedDef("objectRef"), "toRef", scopedDef("objectRef"),
        "scope", string(), "text", string(), "evidence", array(scopedDef("evidence"))));
    }
    if (!issueGuided || !relations.isEmpty()) {
    statements.add(closed("kind", constant("RELATION_FACET"), "targetRef", scopedDef("primaryRef"), "ownerRelationRef", scopedDef("relationRef"),
        "facet", enumeration(List.of("CONNECTION", "CONSTRAINT", "CONDITION", "ACTION", "RESULT")), "operationRefs",
        issueGuided && operations.isEmpty() ? array(string()).put("maxItems", 0) : array(scopedDef("operationRef")),
        "scope", string(), "text", string(), "connections", array(closed("sourceField", string(), "targetField", string(), "meaning", string())),
        "evidence", array(scopedDef("evidence"))));
    }
    if (!issueGuided || !objects.isEmpty()) {
    statements.add(closed("kind", constant("DISPLAY_SUGGESTION"), "targetRef", scopedDef("primaryRef"),
        "mode", enumeration(List.of("RELATED_ENTRY", "NEST")), "relatedObjectRefs", array(scopedDef("objectRef")),
        "compositionRef", issueGuided && relations.isEmpty() ? JSON.objectNode().put("type", "null") : nullable(scopedDef("relationRef")),
        "scope", string(), "text", string(), "evidence", array(scopedDef("evidence"))));
    }
    boolean newMemberRead=nativeMemberReviewSelected(sourceMap) && !sourceMap.has("savedNativeProposal");
    if(newMemberRead)while(statements.size()>1)statements.remove(statements.size()-1);
    defs.set("statement", alternatives);
    ObjectNode item = JSON.objectNode(); ArrayNode itemOptions = item.putArray("anyOf");
    itemOptions.add(closed("mode", constant("NEW_STATEMENT"), "statement", scopedDef("statement")));
    if (!accepted.isEmpty() && !newMemberRead) itemOptions.add(closed("mode", constant("REUSE_EXISTING"), "existingItemRef", finiteEnum(accepted)));
    defs.set("answer", closed("outcome", enumeration(List.of("ANSWERED", "NEEDS_SOURCE", "UNRESOLVED")),
        "items", array(item), "missingSources", array(string())));
    if(newMemberRead)
      ((ObjectNode)defs.at("/answer/properties/items")).put("minItems",1).put("maxItems",1);
    String proposalResponseSchema = responseSchema;
    if (stage.equals("CHECK") && issueGuided && sourceMap.has("savedNativeProposal")) {
      ObjectNode historical = requiredObject(sourceMap, "savedNativeProposal"), actual = requiredObject(input, "actualProposal");
      org.sourceanalysis.app.artifact.AnalysisRunId.parse(requiredText(historical, "sourceRun"));
      proposalResponseSchema = requiredText(historical, "responseSchema");
      if (!Set.of("ontology-native-reading-review-response", responseSchema).contains(proposalResponseSchema)
          || !requiredText(historical, "sourceTask").equals(actual.path("taskRef").asText())
          || !requiredText(historical, "responseSha256").equals(nativeMaterialHash(actual))) throw invalid("historical native proposal differs");
    }
    ObjectNode proposalSchema = closed("schemaVersion", constant(proposalResponseSchema),
        "taskRef", constant(stage.equals("CHECK") ? requiredText(requiredObject(input, "actualProposal"), "taskRef") : task),
        "questionAnswers", atomicFixedMap(questions, scopedDef("answer")));
    proposalSchema.put("$schema", "https://json-schema.org/draft/2020-12/schema"); proposalSchema.set("$defs", defs.deepCopy());
    ObjectNode schema = proposalSchema;
    if (stage.equals("CHECK")) {
      ObjectNode actual = requiredObject(input, "actualProposal");
      var problems = com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12)
          .getSchema(proposalSchema).validate(actual);
      if (!problems.isEmpty() || !scopedLiveAtoms(actual).equals(input.path("atoms")))
        throw invalid("native independent check must bind the actual proposal");
      List<String> atoms = scopedKeys(input, "atoms", "atomRef");
      ObjectNode verdict = closed("decision", enumeration(List.of("ACCEPT", "REJECT", "NEEDS_SOURCE")),
          "reason", string(), "evidence", array(scopedDef("evidence")));
      if (issueGuided) addProperty(requiredObject(verdict, "properties"), (ArrayNode) verdict.path("required"), "issues",
          array(closed("targetRef", finiteEnum(primary), "fieldPath", nullable(string()),
              "problemCode", enumeration(List.of("OWNER", "REFERENCE", "QUANTITY", "CONDITION", "GENERIC", "MISSING_SOURCE", "DEFINITION_REQUIRED", "OTHER")),
              "text", string(), "operationRefs", operations.isEmpty() ? array(string()).put("maxItems", 0) : array(finiteEnum(operations)))));
      defs.set("verdict", verdict);
      schema = closed("schemaVersion", constant(responseSchema), "taskRef", constant(task),
          "atomicReviews", atomicFixedMap(atoms, scopedDef("verdict")),
          "unansweredRequirements", atomicFixedMap(questions, array(closed("originalFragment", string(), "explanation", string()))));
      schema.put("$schema", "https://json-schema.org/draft/2020-12/schema"); schema.set("$defs", defs);
    }
    if(stage.equals("CHECK") && nativeMemberReviewSelected(sourceMap)) {
      ObjectNode reviews=JSON.objectNode();
      var currentFields=nativeMemberCurrentRecords(input,sourceMap).fields();while(currentFields.hasNext()) {
        var current=currentFields.next();reviews.set(current.getKey(),nativeMemberRecordReviewSchema(input,sourceMap,scopedRow(current.getValue())));
      }
      addProperty(requiredObject(schema,"properties"),(ArrayNode)schema.path("required"),"recordReviews",closedMap(reviews));
    }
    String prompt = nativeReviewPrompt("common.zh.txt") + "\n\n" + nativeReviewPrompt(stage.toLowerCase(java.util.Locale.ROOT) + ".zh.txt")
        + "\n\n" + nativeReviewPrompt("output.zh.txt");
    if (issueGuided) prompt += "\n\n已知问题必须逐项核对：records.value.knownIssues是原检查的准确问题，不能用泛读替代。"
        + "原机械隔离不能只因KEEP或引文存在而关闭。独立核对必须覆盖实际提案及这些问题；"
        + "没有允许的对象、关系或操作菜单时，不得编造引用。这里只形成提案，不授予采用或修改权限。"
        + "独立CHECK发现新问题时写入该项issues，fieldPath相对该当前定义；只报告定位和问题，不填写修改后值。READ说KEEP也必须真实核对。";
    if(nativeMemberReviewSelected(sourceMap))prompt += " 本合同将整记录结论与问题清单分开。READ每个固定问位只交一份MEMBER_REVIEW摘要；CHECK原子判定只针对旧提案，recordReviews另行直接核对currentRecords所定位的当前完整definition。当前值由程序给出，不是PATCH或模型后像。remainingIssues只选该definition内部已有的准确路径，不补业务答案；合法未知保留retainedLimits。整记录REJECT不使准确问题诊断失效，原子ACCEPT也不代表整记录正确。";
    ObjectNode presented=input;
    if(mappedReading) {
      presented=nativeRepairPresentedInput(input,sourceMap,schema);
      prompt=nativeRepairContextInstructions(prompt,sourceMap);
    }
    var request = new StructuredModelRequest(task, stage.equals("READ") ? "ONTOLOGY_SCOPED_READ" : "ONTOLOGY_SCOPED_CHECK",
        prompt, CANONICAL.encodeCanonical(presented), CANONICAL.encodeCanonical(schema), MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request, input, schema, sourceMap, request.presentedUtf8Bytes());
  }

  private static boolean nativeMemberReviewSelected(ObjectNode map) {
    if(!map.has("nativeMemberReviewContract"))return false;
    if(!"current-record-with-separate-diagnostics".equals(requiredText(map,"nativeMemberReviewContract"))
        || !"issue-guided-native-review".equals(map.at("/scopedReadingTask/protocolVersion").asText())
        || !nativeUseContextSelected(map))throw invalid("native member current contract differs");return true;
  }
  private static ObjectNode closedMap(ObjectNode properties) {
    ObjectNode schema=JSON.objectNode().put("type","object").put("additionalProperties",false);schema.set("properties",properties);
    ArrayNode required=schema.putArray("required");properties.fieldNames().forEachRemaining(required::add);return schema;
  }
  private static ObjectNode nativeMemberFlatRecords(ObjectNode input) {
    ObjectNode flat=JSON.objectNode();ArrayNode records=flat.putArray("records");
    for(JsonNode row:input.path("records")) {
      ObjectNode value=requiredObject(scopedRow(row),"value"),record=records.addObject().put("recordRef",requiredText(scopedRow(row),"recordRef"));
      record.set("nativeRef",value.path("nativeRef"));record.set("value",value.path("definition"));
    }
    return flat;
  }
  private static ObjectNode nativeMemberCurrentRecords(ObjectNode input,ObjectNode map) {
    ObjectNode records=JSON.objectNode(),flat=nativeMemberFlatRecords(input);Set<String> targets=new LinkedHashSet<>();
    for(JsonNode question:input.path("questions"))for(JsonNode ref:question.path("targetRefs"))
      if(!targets.add(ref.asText()))throw invalid("native member current target duplicated");
    for(int i=0;i<input.path("records").size();i++) {
      JsonNode row=input.path("records").get(i);String ref=row.path("recordRef").asText();if(!targets.contains(ref))continue;
      ObjectNode value=requiredObject(requiredObject(scopedRow(row),"value"),"definition");ObjectNode current=records.putObject(ref)
          .put("recordRef",ref).put("valueSha256",nativeMaterialHash(value)).put("definitionPointer","/records/"+i+"/value/definition");
      current.set("value",value.deepCopy());describeNativeCurrentClaims(current,value,flat,map);
    }
    if(records.size()!=targets.size())throw invalid("native member current target missing");return records;
  }
  private static ObjectNode nativeMemberPresentedRecords(ObjectNode input,ObjectNode map) {
    ObjectNode records=nativeMemberCurrentRecords(input,map);for(JsonNode current:records)((ObjectNode)current).remove("value");return records;
  }
  private static ArrayNode nativeMemberKnownIssues(ObjectNode input,String ref) {
    for(JsonNode row:input.path("records"))if(ref.equals(row.path("recordRef").asText())) {
      JsonNode known=requiredObject(scopedRow(row),"value").path("knownIssues");
      if(!(known instanceof ArrayNode issues))throw invalid("native current member known issues missing");return issues;
    }
    throw invalid("native member current target missing");
  }
  private static ObjectNode nativeMemberIssueStates(ObjectNode input,ObjectNode map,ObjectNode current) {
    ObjectNode states=JSON.objectNode();String ref=requiredText(current,"recordRef");JsonNode proof=map.path("currentCitationDiagnostics").path(ref);
    String root="";for(JsonNode row:input.path("records"))if(ref.equals(row.path("recordRef").asText()))root=row.at("/value/nativeRef/path").asText();
    for(JsonNode issue:nativeMemberKnownIssues(input,ref)) {
      if("ONTOLOGY_QUOTE_MISMATCH".equals(issue.path("code").asText())
          && current.path("valueSha256").equals(proof.path("valueSha256")))for(JsonNode witnessed:proof.path("issues"))
        if(witnessed.equals(issue))states.put(issue.path("issueRef").asText(),"OPEN");
      JsonNode referenceProof=map.path("currentReferenceDiagnostics").path(ref);String full=issue.path("fieldPath").asText();
      if("ONTOLOGY_RECORD_REFERENCE_INVALID".equals(issue.path("code").asText()) && !root.isEmpty() && full.startsWith(root+"/")
          && nativeTypedReference(issue.path("actual")) && referenceProof.path("namespaceReadable").asBoolean()
          && current.path("valueSha256").equals(referenceProof.path("valueSha256"))
          && issue.path("actual").equals(current.path("value").at(full.substring(root.length()))))
        for(JsonNode witnessed:referenceProof.path("issues"))if(witnessed.equals(issue))states.put(issue.path("issueRef").asText(),"OPEN");
    }
    return states;
  }
  private static ObjectNode nativeMemberRecordReviewSchema(ObjectNode input,ObjectNode map,ObjectNode current) {
    List<String> known=new ArrayList<>(),paths=new ArrayList<>(),limits=new ArrayList<>();
    for(JsonNode issue:nativeMemberKnownIssues(input,current.path("recordRef").asText()))known.add(requiredText(scopedRow(issue),"issueRef"));
    ObjectNode dispositions=atomicFixedMap(known,enumeration(List.of("RESOLVED","OPEN","NEEDS_SOURCE")));
    nativeMemberIssueStates(input,map,current).fields().forEachRemaining(e->requiredObject(dispositions,"properties").set(e.getKey(),constant(e.getValue().asText())));
    nativeMemberDefinitionPaths(current.path("value"),"",paths);current.path("declaredUnknowns").fieldNames().forEachRemaining(limits::add);
    ObjectNode evidence=closed("unitRef",finiteEnum(scopedKeys(input,"codeUnits","unitRef")),"startLine",JSON.objectNode().put("type","integer").put("minimum",1),"endLine",JSON.objectNode().put("type","integer").put("minimum",1));
    return closed("recordRef",constant(current.path("recordRef").asText()),"valueSha256",constant(current.path("valueSha256").asText()),
        "decision",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"reason",string(),"evidence",array(evidence),
        "knownIssueDispositions",dispositions,"remainingIssues",array(closed("fieldPath",finiteEnum(paths),"problemCode",enumeration(List.of("OWNER","REFERENCE","QUANTITY","CONDITION","GENERIC","MISSING_SOURCE","DEFINITION_REQUIRED","BUSINESS_RULE","OTHER")),"problem",string())),
        "semanticChecks",atomicFixedMap(nativeClaimPaths(current.path("value")),closed("decision",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"reason",string(),"evidence",array(evidence))),
        "retainedLimits",atomicFixedMap(limits,closed("disposition",enumeration(List.of("RETAIN_AS_LIMIT","BLOCKS_CLAIM","NEEDS_SOURCE")),"reason",string())));
  }
  private static void nativeMemberDefinitionPaths(JsonNode value,String path,List<String> paths) {
    paths.add(path);if(value.isObject())value.fields().forEachRemaining(e->nativeMemberDefinitionPaths(e.getValue(),path+"/"+e.getKey().replace("~","~0").replace("/","~1"),paths));
    else if(value.isArray())for(int i=0;i<value.size();i++)nativeMemberDefinitionPaths(value.get(i),path+"/"+i,paths);
  }

  private static boolean nativeUseContextSelected(ObjectNode sourceMap) {
    return OntologyNativeReadingHandoff.usesBusinessUseContexts(sourceMap.path("nativeReadingRepresentation").asText());
  }

  private static void validateNativeTaskContexts(ObjectNode contexts,List<String> scopeTasks,boolean withUses) {
    var contextFields=contexts.fields();
    while(contextFields.hasNext()) {
      var context=contextFields.next();
      if(!scopeTasks.contains(context.getKey()))throw invalid("native context outside fixed task scope");
      Set<String> keys=new HashSet<>(Set.of("entityAliases","endpointScopes","relationBindings"));
      if(withUses) {
        keys.add("businessUses");
        if(!(context.getValue().get("businessUses") instanceof ArrayNode uses))throw invalid("native business use context missing");
        Set<String> seen=new HashSet<>();
        for(JsonNode use:uses)if(!use.isObject() || !use.path("useRef").isTextual() || use.path("useRef").asText().isBlank()
            || !seen.add(use.path("useRef").asText()) || !use.path("role").isTextual() || use.path("role").asText().isBlank())throw invalid("native business use context invalid");
      }
      requireExactFields(scopedRow(context.getValue()),keys,"native task context");
    }
  }

  /** Closed native record repair; source authority is still issued and checked by the Reader. */
  private static OntologyRefinementInput.PreparedRead prepareNativeRepair(String stage, ObjectNode input, ObjectNode sourceMap) {
    input = authenticateNativeRepairPresentedInput(input, sourceMap);
    if (sourceMap.has("nativeTypePolicy")) return prepareNativeTypes(stage, input, sourceMap);
    if (!Set.of("CORRECT", "CHECK").contains(stage)) throw invalid("native repair stage");
    Set<String> fields = new HashSet<>(Set.of("schemaVersion", "taskRef", "scopeRef", "sourceBasis", "records", "questions",
        "acceptedRecords", "allowedChanges", "sourceUnits", "codeUnits", "sourceMenu"));
    fields.addAll(stage.equals("CORRECT") ? Set.of("priorProposal", "errors", "lockedRecordRefs") : Set.of("actualProposal", "atoms"));
    if (nativeUseContextSelected(sourceMap)) {
      fields.addAll(Set.of("taskContexts","knownIssues"));
      validateNativeTaskContexts(requiredObject(input,"taskContexts"),textArray(requiredObject(sourceMap,"scopedReadingTask"),"scopeTaskRefs"),true);
      scopedKeys(input,"knownIssues","issueRef");
    }
    requireExactFields(input, fields, "native repair input");
    if (!"ontology-issue-guided-native-repair".equals(requiredText(input, "schemaVersion"))) throw invalid("native repair material");
    ObjectNode policy = requiredObject(sourceMap, "nativeRepairPolicy");
    var target = OntologyRecordCorrectionPolicy.reopenNativeRepair(policy);
    if (OntologyRecordCorrectionPolicy.sourceDirectionRepair(policy)
        && (!nativeUseContextSelected(sourceMap)
            || !sameNativeDirectionContext(policy.path("sourceDirectionContext"),
                sourceMap.path("nativeSourceDirectionContexts").path(policy.path("recordRef").asText()))))
      throw invalid("native direction context is missing or differs");
    if(policy.has("sourceOperandPaths") && !nativeUseContextSelected(sourceMap))throw invalid("native source operand requires current-record review contract");
    String ref = requiredText(policy, "recordRef"), task = requiredText(input, "taskRef"), scope = requiredText(input, "scopeRef");
    ObjectNode binding = requiredObject(sourceMap, "scopedReadingTask");
    requireExactFields(binding, Set.of("taskKey", "stage", "scopeRef", "scopeTaskRefs", "modelConfiguration", "protocolVersion"), "native repair binding");
    if (!task.equals(requiredText(binding, "taskKey")) || !stage.equals(requiredText(binding, "stage"))
        || !scope.equals(requiredText(binding, "scopeRef"))
        || !requiredText(input, "sourceBasis").equals(requiredText(policy, "sourceBasisKey"))
        || !textArray(binding, "scopeTaskRefs").contains(requiredText(policy, "originalTaskKey"))) throw invalid("native repair authority binding");
    requiredObject(binding, "modelConfiguration");
    Map<String, ObjectNode> records = new LinkedHashMap<>();
    for (JsonNode row : input.path("records")) {
      ObjectNode record = scopedRow(row); requireExactFields(record, Set.of("recordRef", "category", "value", "nativeRef"), "native repair record");
      if (records.putIfAbsent(requiredText(record, "recordRef"), record) != null) throw invalid("duplicate native repair record");
    }
    ObjectNode selected = records.get(ref);
    if (selected == null || !requiredText(policy, "category").equals(requiredText(selected, "category"))
        || !nativeMaterialHash(requiredObject(selected, "value")).equals(requiredText(policy, "currentPreimageSha256"))) throw invalid("native repair before drift");
    ObjectNode originalRef = requiredObject(selected, "nativeRef");
    if (!requiredText(policy, "originalTaskKey").equals(originalRef.path("taskRef").asText())
        || !requiredText(policy, "category").equals(originalRef.path("category").asText())
        || !requiredText(policy, "recordPath").equals(originalRef.path("path").asText())) throw invalid("native repair original reference drift");
    List<String> allowed = textArray(policy, "allowedFieldPaths");
    if (allowed.contains("/fromEntityRef") || allowed.contains("/toEntityRef")) for (JsonNode candidate : policy.path("endpointCandidates")) {
      ObjectNode definition = records.get(candidate.path("recordRef").asText());
      if (definition == null || !"objects".equals(definition.path("category").asText()) || !definition.path("value").isObject()
          || definition.path("value").isEmpty() || !candidate.path("nativeRef").equals(definition.path("nativeRef")))
        throw invalid("native repair endpoint definition missing or mismatched");
    }
    for(JsonNode candidate:policy.path("operandCandidates")) {
      ObjectNode definition=records.get(candidate.path("recordRef").asText());
      if(definition==null || !"measures".equals(definition.path("category").asText())
          || !definition.path("value").isObject() || definition.path("value").isEmpty()
          || !candidate.path("nativeRef").equals(definition.path("nativeRef")))throw invalid("native repair measure definition missing or mismatched");
    }
    boolean permissionFound = false;
    for (JsonNode row : input.path("allowedChanges")) {
      ObjectNode permission = scopedRow(row); requireExactFields(permission, Set.of("recordRef", "fields", "statementKinds"), "native repair permission");
      String owner = requiredText(permission, "recordRef");
      if (!records.containsKey(owner)) throw invalid("native repair permission outside records");
      if (ref.equals(owner)) {
        if (permissionFound || !allowed.equals(textArray(permission, "fields"))
            || !List.of("NATIVE_REPAIR").equals(textArray(permission, "statementKinds"))) throw invalid("native repair permissions differ");
        permissionFound = true;
      } else if (!textArray(permission, "fields").isEmpty() || !textArray(permission, "statementKinds").isEmpty()) throw invalid("native repair sibling editable");
    }
    if (!permissionFound) throw invalid("native repair permission missing");
    List<String> questions = scopedKeys(input, "questions", "questionRef");
    if (questions.size() != 1 || !List.of(ref).equals(textArray(scopedRow(input.path("questions").get(0)), "targetRefs"))) throw invalid("native repair exact question required");
    List<String> questionOperations = textArray(scopedRow(input.path("questions").get(0)), "operationRefs");
    Set<String> boundOperations = new LinkedHashSet<>();
    for (JsonNode bound : policy.path("fieldOperationBindings")) for (String operation : textArray(scopedRow(bound), "operationRefs")) {
      ObjectNode definition = records.get(operation);
      if (definition == null || !"actions".equals(definition.path("category").asText())) throw invalid("native repair operation definition missing");
      boundOperations.add(operation);
    }
    if (!boundOperations.equals(new LinkedHashSet<>(questionOperations))) throw invalid("native repair operation scope differs");
    if (stage.equals("CORRECT")) {
      requiredObject(input, "priorProposal");
      if (!input.path("errors").isArray() || input.path("errors").isEmpty()
          || !records.keySet().containsAll(textArray(input, "lockedRecordRefs"))) throw invalid("native repair feedback");
    }
    List<String> unitRefs = scopedKeys(input, "codeUnits", "unitRef");
    if (unitRefs.isEmpty()) throw invalid("native repair source missing");
    Map<String, String> sourceBodies = new LinkedHashMap<>();
    for (JsonNode row : input.path("sourceUnits")) {
      ObjectNode body = scopedRow(row); requireExactFields(body, Set.of("sourceRef", "text"), "native repair source");
      if (sourceBodies.putIfAbsent(requiredText(body, "sourceRef"), requiredText(body, "text")) != null) throw invalid("duplicate repair source");
    }
    for (JsonNode row : input.path("codeUnits")) {
      ObjectNode unit = scopedRow(row); requireExactFields(unit, Set.of("unitRef", "sourceRef", "startLine", "endLine"), "native repair unit");
      String body = sourceBodies.get(requiredText(unit, "sourceRef")); int first = liveLine(unit, "startLine"), last = liveLine(unit, "endLine");
      if (body == null || last < first || last > body.split("\n", -1).length) throw invalid("native repair unit range");
    }
    boolean slotOwnedProgramLocations = nativeSlotOwnedProgramCitations(sourceMap);
    ObjectNode programRanges = nativeProgramCitationSelected(sourceMap)
        ? nativeProgramCitationSchema(policy, requiredObject(selected, "value"), input, false) : null;
    boolean hasCitationChanges=false;
    for(JsonNode path:policy.path("allowedFieldPaths"))hasCitationChanges |= path.asText().matches(".*/evidence/[0-9]+");
    ObjectNode writableProgramRanges = programRanges == null || !hasCitationChanges ? null
        : nativeProgramCitationSchema(policy, requiredObject(selected, "value"), input, true);
    ObjectNode changes = closedObject(); ObjectNode properties = changes.putObject("properties"); ArrayNode required = changes.putArray("required");
    List<String> endpointRefs = new ArrayList<>();
    for (JsonNode candidate : policy.path("endpointCandidates")) endpointRefs.add(requiredText(scopedRow(candidate), "recordRef"));
    for (String path : allowed) {
      ObjectNode valueSchema;
      if (OntologyRecordCorrectionPolicy.nativeLocalCallStateRepair(policy) && "/callState".equals(path))
        valueSchema = enumeration(OntologyRecordCorrectionPolicy.LOCAL_CALL_STATES);
      else if (OntologyRecordCorrectionPolicy.sourceDirectionRepair(policy) && "/direction".equals(path))
        valueSchema = enumeration(List.of("FIRST_TO_SECOND", "SECOND_TO_FIRST"));
      else if (Set.of("/fromEntityRef", "/toEntityRef").contains(path)) valueSchema = finiteEnum(endpointRefs);
      else if(OntologyRecordCorrectionPolicy.nativeSummaryRepair(policy)
          && "/valueSummary/state".equals(path))valueSchema=enumeration(List.of("COMPLETE","PARTIAL","UNRESOLVED"));
      else if(OntologyRecordCorrectionPolicy.nativeSummaryRepair(policy)
          && "/valueSummary/gaps".equals(path))valueSchema=array(string());
      else if(OntologyRecordCorrectionPolicy.nativeOperandPath(policy.path("category").asText(),path,false) && policy.has("sourceOperandPaths")) {
        ArrayNode options=JSON.arrayNode();List<String> refs=new ArrayList<>();
        for(JsonNode candidate:policy.path("operandCandidates"))if(path.equals(candidate.path("fieldPath").asText()))refs.add(candidate.path("recordRef").asText());
        if(!refs.isEmpty())options.add(closed("kind",constant("MEASURE"),"recordRef",finiteEnum(refs)));
        List<String> citations=new ArrayList<>();for(JsonNode unit:policy.path("citationUnits"))citations.add(unit.path("unitRef").asText());
        if(citations.isEmpty() || !unitRefs.containsAll(citations))throw invalid("native source operand units missing");
        options.add(closed("kind",constant("SOURCE_EXPRESSION"),"expression",string(),"unitRef",finiteEnum(citations),
            "startLine",JSON.objectNode().put("type","integer").put("minimum",1),"endLine",JSON.objectNode().put("type","integer").put("minimum",1)));
        valueSchema=JSON.objectNode();valueSchema.set("anyOf",options);
      }
      else if(path.matches("/formula/operands/[0-9]+/ref")) {
        List<String> refs=new ArrayList<>();
        for(JsonNode candidate:policy.path("operandCandidates"))if(path.equals(candidate.path("fieldPath").asText()))refs.add(candidate.path("recordRef").asText());
        if(refs.isEmpty())throw invalid("native repair operand menu missing");valueSchema=finiteEnum(refs);
      }
      else if (path.matches(".*/evidence/[0-9]+")) {
        List<String> citationRefs = new ArrayList<>();
        for (JsonNode unit : policy.path("citationUnits")) citationRefs.add(unit.path("unitRef").asText());
        if (citationRefs.isEmpty() || !unitRefs.containsAll(citationRefs)) throw invalid("native repair citation unit not supplied");
        valueSchema = closed("unitRef", finiteEnum(citationRefs), "startLine", JSON.objectNode().put("type", "integer").put("minimum", 1),
            "endLine", JSON.objectNode().put("type", "integer").put("minimum", 1));
        if(programRanges != null) valueSchema = slotOwnedProgramLocations ? nativeProgramSlotCitationReference(path) : nativeProgramCitationReference(true);
        else if(nativeCitationGrounded(sourceMap)) {
          ArrayNode locations=target.quoteLocations(requiredObject(records.get(ref),"value"),path,input);
          if(!locations.isEmpty()) {
            ArrayNode choices=JSON.arrayNode();for(JsonNode location:locations)choices.add(closed("unitRef",constant(location.path("unitRef").asText()),
                "startLine",JSON.objectNode().put("type","integer").put("minimum",location.path("unitStartLine").asInt()).put("maximum",location.path("startLine").asInt()),
                "endLine",JSON.objectNode().put("type","integer").put("minimum",location.path("endLine").asInt()).put("maximum",location.path("unitEndLine").asInt())));
            valueSchema=JSON.objectNode();valueSchema.set("anyOf",choices);
          }
        }
      } else valueSchema = string();
      properties.set(path, valueSchema); required.add(path);
    }
    ObjectNode evidence = closed("unitRef", finiteEnum(unitRefs), "startLine", JSON.objectNode().put("type", "integer").put("minimum", 1),
        "endLine", JSON.objectNode().put("type", "integer").put("minimum", 1));
    if(programRanges != null) evidence = nativeProgramCitationReference(false);
    ObjectNode statement = closed("kind", constant("NATIVE_REPAIR"), "targetRef", constant(ref), "changes", changes,
        "scope", string(), "evidence", array(evidence));
    ObjectNode answer = closed("outcome", enumeration(List.of("PROPOSE", "NEEDS_SOURCE", "UNRESOLVED")),
        "items", array(closed("mode", constant("NEW_STATEMENT"), "statement", statement)), "missingSources", array(string()));
    String proposalTask = stage.equals("CHECK") ? requiredText(requiredObject(input, "actualProposal"), "taskRef") : task;
    ObjectNode proposalSchema = closed("schemaVersion", constant("ontology-issue-guided-native-response"), "taskRef", constant(proposalTask),
        "questionAnswers", atomicFixedMap(questions, answer));
    proposalSchema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
    boolean groupedProgramRanges="slot-owned-grouped-ranges".equals(sourceMap.path("nativeProgramCitationSelection").asText());
    if(programRanges != null) bindNativeProgramCitationDefinitions(proposalSchema,programRanges,writableProgramRanges,policy,requiredObject(selected,"value"),input,slotOwnedProgramLocations,groupedProgramRanges);
    ObjectNode schema = proposalSchema;
    if (stage.equals("CHECK")) {
      ObjectNode actual = requiredObject(input, "actualProposal");
      if (task.equals(proposalTask) || !com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12)
          .getSchema(proposalSchema).validate(actual).isEmpty() || !scopedLiveAtoms(actual).equals(input.path("atoms"))) throw invalid("native repair check proposal drift");
      List<String> atoms = scopedKeys(input, "atoms", "atomRef");
      schema = closed("schemaVersion", constant("ontology-issue-guided-native-response"), "taskRef", constant(task),
          "atomicReviews", atomicFixedMap(atoms, closed("decision", enumeration(List.of("ACCEPT", "REJECT", "NEEDS_SOURCE")), "reason", string(), "evidence", array(evidence))),
          "unansweredRequirements", atomicFixedMap(questions, array(closed("originalFragment", string(), "explanation", string()))));
      schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
      if(programRanges != null) bindNativeProgramCitationDefinitions(schema,programRanges,writableProgramRanges,policy,requiredObject(selected,"value"),input,slotOwnedProgramLocations,groupedProgramRanges);
      if (nativeUseContextSelected(sourceMap)) {
        ObjectNode current=currentNativeRepairRecord(input,sourceMap);
        ((ObjectNode)schema.path("properties")).set("recordReview",closed(
            "recordRef",constant(ref),"valueSha256",constant(current.path("valueSha256").asText()),
            "decision",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"reason",string(),
            "evidence",array(evidence),"remainingIssues",array(closed("fieldPath",string(),"problemCode",string(),"problem",string())),
            "knownIssueDispositions",nativeKnownIssueDispositionSchema(input,sourceMap,current)));
        ((ArrayNode)schema.path("required")).add("recordReview");
        if(nativeCitationGrounded(sourceMap))bindNativeCitationCheckSchema(schema,input,sourceMap,current);
        if(nativeCitationSupportSelected(sourceMap))bindNativeCitationSupportSchema(schema,current);
        if(nativeClaimChecks(sourceMap)) {
          ((ObjectNode)schema.path("properties")).set("semanticChecks",atomicFixedMap(nativeClaimPaths(current.path("value")),
              closed("decision",enumeration(List.of("ACCEPT","REJECT","NEEDS_SOURCE")),"reason",string(),"evidence",array(evidence))));
          List<String> limits=new ArrayList<>();current.path("declaredUnknowns").fieldNames().forEachRemaining(limits::add);
          ((ObjectNode)schema.path("properties")).set("retainedLimits",atomicFixedMap(limits,
              closed("disposition",enumeration(List.of("RETAIN_AS_LIMIT","BLOCKS_CLAIM","NEEDS_SOURCE")),"reason",string())));
          ((ArrayNode)schema.path("required")).add("semanticChecks").add("retainedLimits");
        }
      }
    }
    String prompt = stage.equals("CHECK")
        ? "独立核对本次实际纠正提案，逐项检查已知问题、原文、允许位置和锁定值。不要替提案编写答案；未解决或缺证必须拒绝或要求补文。"
        : "只纠正指定当前记录的具名问题。仅填写许可changes中的准确位置，端点只选一次菜单项，不重复填写完整引用。不得修改兄弟、公式、单位、币种或未授权条件。缺证如实说明，不猜测业务。";
    if(stage.equals("CHECK") && nativeUseContextSelected(sourceMap))prompt += " currentRecord由程序用真实前像和本次PATCH生成。另行核对整条后像的对象、端点、条件、量口径和依赖；recordReview不能沿用PATCH结论，仍有问题时列remainingIssues并拒绝或要求补文，不填写替代业务答案。";
    if(nativeClaimChecks(sourceMap) && !nativeActualUseSelected(sourceMap))prompt += " referenceComparisons由程序按准确typed引用解析已有定义，不是新的业务结论。逐项比较实际完整计算、表达式中各输入的业务角色及关系端点；同为MEASURE或已有记录不代表可以替换。semanticChecks必须按源码核到组成后的含义，不能只查类型和引文。declaredUnknowns是记录已经明确保留的未知，limitations/gaps是声明的适用边界；未知不自动等于矛盾。没有超范围主张时用retainedLimits保留限制，不要求有界定义证明所有汇总、换算或生命周期。若未知确实阻断记录实际声称的业务结论，再拒绝并定位；不得因缺少未声称的功能而误拒。remainingIssues定位实际错误的最小字段；某个输入有错时不要把位置上升为整个公式，诊断不会自动扩大原修改权限。";
    if(nativeActualUseSelected(sourceMap) && !nativeRecordSpecificReadback(sourceMap))prompt += " actualUseReadback由程序按实际后像、输入顺序和准确引用生成；先读各出现位置实际使用的定义及展开后的组成，再回原文独立核对业务角色。currentRecord.value中的explanation/sourceExpression和已有定义中的说明都是待核主张，不是该结构已实现源码含义的证明；不能用正确说明替代实际组成。OPAQUE、BACK_REFERENCE、未选上下文及未展开限制各自保留，不能脑补展开。semanticChecks判断实际组成与来源是否一致；错误定位到原记录的最小输入位置。declaredUnknowns和limitations/gaps是已经明确保留的边界；未声称的汇总、换算或完整生命周期不能作为拒绝理由。retainedLimits分别保留合法未知，只有未知确实阻断实际主张才拒绝。";
    if(nativeRecordSpecificReadback(sourceMap))prompt += " actualUseApplicability由程序按准确后像列出支持结构核对的structuredPaths。只对列出的公式和端点，使用actualUseReadback核对实际组成、输入顺序、定义和业务角色；说明文字不能替代结构。空structuredPaths不是缺少源码，也不要求补造公式或端点。directRecordReview=REQUIRED表示仍须直接将currentRecord.value完整定义与提供的真实来源独立核对；无结构回读绝不表示自动接受。按记录实际声明的身份、职责、条件、口径及边界判断，未声称完整查询算法时，不因名称或职责没有列全筛选、分页及计算分支而拒绝。instanceLocator.fields不是SELECT输出列，而是该限定范围内的定位字段或组合条件。OPAQUE、BACK_REFERENCE和未展开限制保留；未知只在确实阻断实际主张时拒绝，否则retainedLimits保留。semanticChecks仍逐项核支持的结构；recordReview另核整条当前记录。remainingIssues必须定位currentRecord.value内部实际矛盾的最小JSON Pointer，不加/value包装，也不把程序回读位置当业务字段。";
    if(nativeMechanicalRecheckSelected(sourceMap))prompt += " knownIssueDispositions中的const由程序重新核验原机械谓词产生，不表示业务修复已正确；不得用新的业务角色错误改写原地址是否存在。业务组成仍须在semanticChecks、recordReview和remainingIssues独立判断。";
    if(Set.of("schema-scoped-actual-use","citation-grounded-actual-use","citation-location-and-business-support","program-located-citation-support").contains(sourceMap.path("nativeCurrentValidation").asText()))prompt += " assertionContract保留原首轮Assertion合同：conditions是追加的条件断言，conditions空数组不声称无过滤，也不承诺完整列举查询条件。QueryResult.filters和dynamicBranches另有职责，不能只因SQL存在未列举WHERE就判实体条件矛盾。instanceLocator.scope只限定定位语境，不自行声称查询等价或完整覆盖。明确声称无条件或完整覆盖仍须核对，包括正文或Guard中的这类主张；真实矛盾不得因条件数组为空而免责。recordReview根据实际被声称的内容、现有证据与保留边界决定，不替候选补业务答案。";
    if(nativeCitationGrounded(sourceMap))prompt += " citationFacts只证明程序已核的连续原文位置，不证明业务支持。纯引用PATCH的atomicReviews是程序机械结果，整条记录的业务正确性仍由recordReview独立核对。不要再次猜行号或用自由理由否认程序回取的字面原文；引用不支持某项主张时，remainingIssues须选实际meaning、职责、动作、定位范围等语义位置。REJECT须列至少一个真实语义问题，不能仅重复字面定位否定。旧quote零精确匹配不表示缺少源码；允许在原许可内选新的连续依据，不补业务后像。";
    if(nativeCitationSupportSelected(sourceMap))prompt += " 程序独占核验引文位置与连续性，citationFacts不表示业务支持。atomicReviews独立判断PATCH是否充分支持原业务主张，recordReview核整条记录。引文虽存在但支持不足时，可在原evidence槽报告BUSINESS_SUPPORT_INSUFFICIENT；主张矛盾用BUSINESS_CLAIM_CONTRADICTED，范围未证用SCOPE_UNDETERMINED。不得把机器连续性问题改名为业务问题。knownIssueDispositions只回答Schema列出的非机械问题，程序引文问题另行认证，不复述或覆盖。源码已存在而仅所选片段不足时，不误称缺源码；必要时在原许可范围选更充分连续依据，不预设业务后像。";
    if("ontology-native-record-repair-with-summary-completeness".equals(policy.path("schemaVersion").asText()))prompt += " 本次只允许纠正摘要对实际保留推导的完整性声明及必要缺口说明；数量表达式、阶段列表、阶段引用、所属对象和其他业务值锁定。根据已提供定义与真实材料自主选择原合同状态，不为满足COMPLETE编造阶段。摘要完整性与业务数量是否正确分开核对。";
    if(OntologyRecordCorrectionPolicy.NATIVE_EXPRESSION_WITH_KNOWN_ISSUES.equals(policy.path("schemaVersion").asText()))prompt += " 本次仅允许登记的表达式输入槽及已有摘要完整性问题；其他结构、阶段和阶段引用保持。摘要状态由已有定义和原文判断，不为满足COMPLETE编造阶段，也不以输入槽修好代替核清原摘要。";
    if(policy.has("sourceOperandPaths"))prompt = prompt.replace("不得修改兄弟、公式、单位", "不得修改兄弟、未授权公式字段、单位") + " 仅限列出的缺失操作数槽（SOURCE_EXPRESSION或MEASURE）：可以选给出的真实基础量，或选择原文连续范围并填写其中的准确表达式；程序恢复为原合同的原始表达式输入。必须核SQL中的角色、粒度和单位，不能拿金额替数量或自行新增基础量。operator、顺序及其他操作数保持。";
    else if(policy.has("operandCandidates"))prompt = prompt.replace("不得修改兄弟、公式、单位", "不得修改兄弟、未授权公式字段、单位") + " 本次仅授权已列出的缺失MEASURE引用槽；从给出的真实基础量定义选择引用，独立核对其SQL表达式、粒度和单位。不能改operator、操作数顺序或其它公式结构。";
    if (OntologyRecordCorrectionPolicy.sourceDirectionRepair(policy))
      prompt += " programRefs按原记录展示原选择、待审reference和程序解析端点；REFERENCE方向为字段持有者到被引用对象。只在原方向枚举中依据源码判断，其他字段锁定；CHECK须独立检查实际后像，程序读回不代表业务结论已证。";
    ObjectNode presented = nativeRepairPresentedInput(input, sourceMap, schema);
    prompt = nativeRepairContextInstructions(prompt,sourceMap);
    var request = new StructuredModelRequest(task, stage.equals("CORRECT") ? "ONTOLOGY_SCOPED_CORRECTION" : "ONTOLOGY_SCOPED_CHECK",
        prompt, CANONICAL.encodeCanonical(presented), CANONICAL.encodeCanonical(schema), MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request, input, schema, sourceMap, request.presentedUtf8Bytes());
  }

  private static OntologyRefinementInput.PreparedRead prepareNativeTypes(String stage, ObjectNode input, ObjectNode sourceMap) {
    if (!Set.of("CORRECT", "CHECK").contains(stage) || sourceMap.has("nativeRepairPolicy")) throw invalid("native type stage");
    Set<String> fields = new HashSet<>(Set.of("schemaVersion", "taskRef", "scopeRef", "sourceBasis", "records", "questions", "acceptedRecords", "allowedChanges", "sourceUnits", "codeUnits", "sourceMenu"));
    fields.addAll(stage.equals("CORRECT") ? Set.of("priorProposal", "errors", "lockedRecordRefs") : Set.of("actualProposal", "atoms"));
    if(nativeUseContextSelected(sourceMap)) {
      fields.add("taskContexts");
      validateNativeTaskContexts(requiredObject(input,"taskContexts"),textArray(requiredObject(sourceMap,"scopedReadingTask"),"scopeTaskRefs"),true);
    }
    requireExactFields(input, fields, "native type input");
    ObjectNode policy = requiredObject(sourceMap, "nativeTypePolicy");
    var target = OntologyRecordCorrectionPolicy.reopenNativeTypes(policy);
    String ref = requiredText(policy, "recordRef"), task = requiredText(input, "taskRef"), scope = requiredText(input, "scopeRef");
    ObjectNode binding = requiredObject(sourceMap, "scopedReadingTask");
    requireExactFields(binding, Set.of("taskKey", "stage", "scopeRef", "scopeTaskRefs", "modelConfiguration", "protocolVersion"), "native type binding");
    if (!"ontology-issue-guided-native-repair".equals(requiredText(input, "schemaVersion"))
        || !"issue-guided-native-repair".equals(requiredText(binding, "protocolVersion"))
        || !task.equals(requiredText(binding, "taskKey")) || !stage.equals(requiredText(binding, "stage"))
        || !scope.equals(requiredText(binding, "scopeRef")) || !textArray(binding, "scopeTaskRefs").contains(requiredText(policy, "originalTaskKey"))
        || !requiredText(policy, "sourceBasisKey").equals(requiredText(input, "sourceBasis"))) throw invalid("native type authority binding");
    Map<String, ObjectNode> records = new LinkedHashMap<>();
    for (JsonNode row : input.path("records")) {
      ObjectNode record = scopedRow(row); requireExactFields(record, Set.of("recordRef", "category", "value", "nativeRef"), "native type record");
      if (records.putIfAbsent(requiredText(record, "recordRef"), record) != null) throw invalid("duplicate native type context");
      requiredObject(record, "value"); requiredObject(record, "nativeRef");
    }
    ObjectNode selected = records.get(ref);
    if (selected == null || !"entities".equals(selected.path("category").asText())
        || !requiredText(policy, "originalTaskKey").equals(selected.at("/nativeRef/taskRef").asText())
        || !requiredText(policy, "recordPath").equals(selected.at("/nativeRef/path").asText())
        || !"entities".equals(selected.at("/nativeRef/category").asText())) throw invalid("native type exact target missing");
    target.verifyCurrent(requiredObject(selected, "value"));
    List<String> questions = scopedKeys(input, "questions", "questionRef");
    if (questions.size() != 1 || !List.of(ref).equals(textArray(scopedRow(input.path("questions").get(0)), "targetRefs"))) throw invalid("native type exact question required");
    if (input.path("allowedChanges").size() != 1) throw invalid("native type exact permission required");
    ObjectNode permission = scopedRow(input.path("allowedChanges").get(0));
    requireExactFields(permission, Set.of("recordRef", "fields", "statementKinds"), "native type permission");
    if (!ref.equals(requiredText(permission, "recordRef")) || !textArray(permission, "fields").isEmpty()
        || !Set.of("NATIVE_TYPE_DEFINITION", "NATIVE_TYPE_MEMBER_BINDING").equals(new HashSet<>(textArray(permission, "statementKinds")))) throw invalid("native type permission differs");
    if (stage.equals("CORRECT")) {
      requiredObject(input, "priorProposal");
      if (!input.path("errors").isArray() || input.path("errors").isEmpty()
          || !records.keySet().containsAll(textArray(input, "lockedRecordRefs"))) throw invalid("native type feedback missing");
    }
    Map<String, String> bodies = new LinkedHashMap<>();
    for (JsonNode value : input.path("sourceUnits")) {
      ObjectNode body = scopedRow(value); requireExactFields(body, Set.of("sourceRef", "text"), "native type source");
      if (bodies.putIfAbsent(requiredText(body, "sourceRef"), requiredText(body, "text")) != null) throw invalid("native type source duplicate");
    }
    List<String> units = scopedKeys(input, "codeUnits", "unitRef"); if (units.isEmpty()) throw invalid("native type source required");
    for (JsonNode value : input.path("codeUnits")) {
      ObjectNode unit = scopedRow(value); requireExactFields(unit, Set.of("unitRef", "sourceRef", "startLine", "endLine"), "native type unit");
      String body = bodies.get(requiredText(unit, "sourceRef")); int first = liveLine(unit, "startLine"), last = liveLine(unit, "endLine");
      if (body == null || last < first || last > body.split("\n", -1).length) throw invalid("native type source range");
    }
    ObjectNode evidence = closed("unitRef", finiteEnum(units), "startLine", JSON.objectNode().put("type", "integer").put("minimum", 1), "endLine", JSON.objectNode().put("type", "integer").put("minimum", 1));
    ObjectNode localKey = string().put("pattern", "^[A-Za-z][A-Za-z0-9_-]{0,31}$");
    ArrayNode alternatives = JSON.arrayNode().add(closed("kind", constant("NATIVE_TYPE_DEFINITION"), "targetRef", constant(ref), "localTypeKey", localKey,
        "name", string(), "identity", string(), "meaning", string(), "scope", string(), "evidence", array(evidence)));
    for (JsonNode candidate : policy.path("memberCandidates")) {
      ObjectNode member = records.get(candidate.path("memberRef").asText());
      if (member == null || !candidate.path("nativeRef").equals(member.path("nativeRef"))
          || !nativeMaterialHash(member.path("value")).equals(candidate.path("currentPreimageSha256").asText())
          || !member.path("value").at(candidate.path("fieldPath").asText()).equals(candidate.path("oldTypeRef"))) throw invalid("native type member preimage differs");
      alternatives.add(closed("kind", constant("NATIVE_TYPE_MEMBER_BINDING"), "targetRef", constant(ref), "localTypeKey", localKey,
          "memberRef", constant(candidate.path("memberRef").asText()), "fieldPath", constant(candidate.path("fieldPath").asText()), "scope", string(), "evidence", array(evidence)));
    }
    ObjectNode answer = closed("outcome", enumeration(List.of("PROPOSE", "NEEDS_SOURCE", "UNRESOLVED")), "items",
        array(closed("mode", constant("NEW_STATEMENT"), "statement", JSON.objectNode().set("anyOf", alternatives))), "missingSources", array(string()));
    String proposalTask = stage.equals("CHECK") ? requiredText(requiredObject(input, "actualProposal"), "taskRef") : task;
    ObjectNode schema = closed("schemaVersion", constant("ontology-issue-guided-native-response"), "taskRef", constant(proposalTask), "questionAnswers", atomicFixedMap(questions, answer));
    schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
    if (stage.equals("CHECK")) {
      if (task.equals(proposalTask) || !com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12)
          .getSchema(schema).validate(requiredObject(input, "actualProposal")).isEmpty()
          || !scopedLiveAtoms(requiredObject(input, "actualProposal")).equals(input.path("atoms"))) throw invalid("native type proposal differs");
      schema = closed("schemaVersion", constant("ontology-issue-guided-native-response"), "taskRef", constant(task), "atomicReviews",
          atomicFixedMap(scopedKeys(input, "atoms", "atomRef"), closed("decision", enumeration(List.of("ACCEPT", "REJECT", "NEEDS_SOURCE")), "reason", string(), "evidence", array(evidence))),
          "unansweredRequirements", atomicFixedMap(questions, array(closed("originalFragment", string(), "explanation", string()))));
      schema.put("$schema", "https://json-schema.org/draft/2020-12/schema");
    }
    String prompt = stage.equals("CHECK") ? "独立核对实际类型定义及逐项成员归属；类型边界、用途和依据必须明确。每项单独判断，不填写替代答案。"
        : "仅从现有原文辨明本用途的具体类型；每个类型输出一次定义，最多" + policy.path("maxTypes").asInt() + "个。不得按名称、表或外键判同。成员归属另列分项，不因定义产生而自动迁移。不预设拆分数量或名称；缺依据如实说明。";
    ObjectNode presented = nativeRepairPresentedInput(input, sourceMap, schema);
    prompt = nativeRepairContextInstructions(prompt,sourceMap);
    var request = new StructuredModelRequest(task, stage.equals("CHECK") ? "ONTOLOGY_SCOPED_CHECK" : "ONTOLOGY_SCOPED_CORRECTION", prompt,
        CANONICAL.encodeCanonical(presented), CANONICAL.encodeCanonical(schema), MAX_OUTPUT_BYTES);
    return new OntologyRefinementInput.PreparedRead(request, input, schema, sourceMap, request.presentedUtf8Bytes());
  }

  /** Binds an exact selection to operation-owned goals without copying their source-bearing inputs. */
  public static ArrayNode withNativeRepairRepresentation(ArrayNode goals,String representation) {
    if(representation==null) return goals;
    if(!"referenced-source-context".equals(representation)) throw invalid("native repair representation");
    for(JsonNode value:goals) {
      ObjectNode map=requiredObject(scopedRow(value),"sourceMap");
      if(!"issue-guided-native-review".equals(map.at("/scopedReadingTask/protocolVersion").asText()))
        throw invalid("native repair representation requires issue-guided contract");
    }
    for(JsonNode value:goals) requiredObject(scopedRow(value),"sourceMap").put("nativeRepairRepresentation",representation);
    return goals;
  }

  public static ArrayNode withNativeReadingRepresentation(ArrayNode goals,String representation) {
    if(representation==null)return goals;
    if(!Set.of("referenced-source-context",OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION,OntologyNativeReadingHandoff.NUMBERED_USE_CONTEXT_REPRESENTATION,OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION).contains(representation))throw invalid("native reading representation");
    for(JsonNode goal:goals)if(!"issue-guided-native-review".equals(goal.at("/sourceMap/scopedReadingTask/protocolVersion").asText()))
      throw invalid("native reading representation requires issue-guided contract");
    for(JsonNode goal:goals)requiredObject(scopedRow(goal),"sourceMap").put("nativeReadingRepresentation",representation);
    return goals;
  }

  private static boolean nativeReadingContextSelected(ObjectNode sourceMap) {
    if(!sourceMap.has("nativeReadingRepresentation"))return false;
    if(!Set.of("referenced-source-context",OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION,OntologyNativeReadingHandoff.NUMBERED_USE_CONTEXT_REPRESENTATION,OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION).contains(requiredText(sourceMap,"nativeReadingRepresentation"))
        || !Set.of("issue-guided-native-review","issue-guided-native-repair").contains(sourceMap.at("/scopedReadingTask/protocolVersion").asText()))
      throw invalid("native reading representation differs");
    return true;
  }

  /** New frozen representation only; legacy request and schema bytes stay untouched. */
  private static ObjectNode nativeRepairPresentedInput(ObjectNode input, ObjectNode sourceMap, ObjectNode schema) {
    boolean recordContexts = nativeRecordContextsSelected(sourceMap);
    if (hasNativeSourceDirectionContexts(sourceMap) && !nativeUseContextSelected(sourceMap))
      throw invalid("native direction requires authenticated use context");
    if (!sourceMap.has("nativeRepairRepresentation")&&!nativeReadingContextSelected(sourceMap)) return input;
    if (sourceMap.has("nativeRepairRepresentation")&&!"referenced-source-context".equals(requiredText(sourceMap,"nativeRepairRepresentation")))
      throw invalid("native repair representation");
    ObjectNode presented=input.deepCopy(); presented.set("citationContexts",nativeCitationContexts(input,sourceMap));
    if(recordContexts)presented.set("recordContexts",nativeRecordContexts(input,sourceMap));
    if(nativeUseContextSelected(sourceMap) && sourceMap.has("nativeRepairPolicy") && (input.has("actualProposal") || nativeClaimChecks(sourceMap)))
      presented.set("currentRecord",currentNativeRepairRecord(input,sourceMap));
    if(nativeMemberReviewSelected(sourceMap) && input.has("actualProposal"))presented.set("currentRecords",nativeMemberPresentedRecords(input,sourceMap));
    if (hasNativeSourceDirectionContexts(sourceMap))
      presented.set("programRefs", nativeSourceDirectionProgramRefs(input, sourceMap));
    if(numberedNativeSources(sourceMap))transformNativeSourceLines(presented,true);
    boolean closed=OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION.equals(sourceMap.path("nativeReadingRepresentation").asText());
    boolean preserveDefinitions=closed || nativeProgramCitationSelected(sourceMap);
    shareRepeatedStringEnums(schema,preserveDefinitions);
    if("slot-owned-grouped-ranges".equals(sourceMap.path("nativeProgramCitationSelection").asText())
        && nativeSchemaEnumValueCount(schema)>1000)throw invalid("native grouped citation schema enum capacity exceeded");
    if(preserveDefinitions)requireLocalSchemaReferences(schema,schema);
    return presented;
  }

  private static boolean hasNativeSourceDirectionContexts(ObjectNode sourceMap) {
    JsonNode value = sourceMap.get("nativeSourceDirectionContexts");
    if (value == null) return false;
    if (!(value instanceof ObjectNode)) throw invalid("native direction contexts must be an object");
    return !value.isEmpty();
  }

  private static boolean sameNativeDirectionContext(JsonNode left, JsonNode right) {
    return left != null && right != null && left.isObject() && right.isObject()
        && CANONICAL.encodeCanonical(left).equals(CANONICAL.encodeCanonical(right));
  }

  /** Program readback only; the source capability is independently issued by the handoff. */
  private static ObjectNode nativeSourceDirectionProgramRefs(ObjectNode input, ObjectNode sourceMap) {
    if (!nativeUseContextSelected(sourceMap)) throw invalid("native direction requires authenticated use context");
    ObjectNode contexts = requiredObject(sourceMap, "nativeSourceDirectionContexts");
    ObjectNode result = JSON.objectNode();
    for (var entry : contexts.properties()) {
      String recordRef = entry.getKey();
      ObjectNode context = scopedRow(entry.getValue());
      ObjectNode record = null;
      for (JsonNode item : input.path("records")) if (recordRef.equals(item.path("recordRef").asText())) {
        if (record != null) throw invalid("native direction record is ambiguous");
        record = scopedRow(item);
      }
      if (record == null) throw invalid("native direction record missing");
      boolean direct = record.path("nativeRef").isObject();
      ObjectNode owner = direct ? requiredObject(record, "nativeRef")
          : requiredObject(requiredObject(record, "value"), "nativeRef");
      ObjectNode before = direct ? requiredObject(record, "value")
          : requiredObject(requiredObject(record, "value"), "definition");
      if (!"relations".equals(requiredText(owner, "category"))
          || !requiredText(owner, "path").equals(requiredText(context, "bindingPath") + "/relation"))
        throw invalid("native direction target differs");
      ObjectNode beforeResolution = OntologyNativeReadingHandoff.projectSourceDirectionEndpoints(context, before);
      String task = requiredText(owner, "taskRef"), firstAlias = requiredText(context, "firstAlias"),
          secondAlias = requiredText(context, "secondAlias");
      JsonNode taskContext = input.path("taskContexts").path(task);
      JsonNode aliases = taskContext.path("entityAliases"), scopes = taskContext.path("endpointScopes");
      String[] path = requiredText(context, "bindingPath").substring(1).split("/", -1);
      String scope = path[1].replace("~1", "/").replace("~0", "~");
      boolean sourceSelection = "comparisons".equals(path[0]);
      JsonNode first = context.path("firstRef"), second = context.path("secondRef");
      if (!sameNativeDirectionContext(first, aliases.path(firstAlias))
          || !sameNativeDirectionContext(second, aliases.path(secondAlias))
          || !sameNativeDirectionContext(first, scopes.path(scope).path(sourceSelection ? "candidateDefinitions" : "leftDefinitions").path(firstAlias))
          || !sameNativeDirectionContext(second, scopes.path(scope).path(sourceSelection ? "currentDefinitions" : "rightDefinitions").path(secondAlias)))
        throw invalid("native direction pair differs from authenticated task context");
      ObjectNode firstDefinition = nativeSourceDirectionDefinition(input, first);
      ObjectNode secondDefinition = nativeSourceDirectionDefinition(input, second);
      ObjectNode view = result.putObject(recordRef).put("firstAlias", firstAlias).put("secondAlias", secondAlias);
      view.set("firstRef", first.deepCopy()); view.set("secondRef", second.deepCopy());
      view.set("reference", context.path("reference").deepCopy());
      view.set("firstDefinition", firstDefinition.deepCopy()); view.set("secondDefinition", secondDefinition.deepCopy());
      view.set("beforeResolution", beforeResolution);
      JsonNode policy = sourceMap.path("nativeRepairPolicy");
      if (OntologyRecordCorrectionPolicy.sourceDirectionRepair(policy)
          && recordRef.equals(policy.path("recordRef").asText())) {
        if (!sameNativeDirectionContext(context, policy.path("sourceDirectionContext")))
          throw invalid("native direction policy context differs");
        if (input.has("actualProposal")) {
          ObjectNode current = currentNativeRepairRecord(input, sourceMap);
          view.set("afterResolution", OntologyNativeReadingHandoff.projectSourceDirectionEndpoints(
              context, requiredObject(current, "value")));
        }
      }
    }
    return result;
  }

  private static ObjectNode nativeSourceDirectionDefinition(ObjectNode input, JsonNode nativeRef) {
    ObjectNode found = null;
    for (JsonNode value : input.path("records")) {
      ObjectNode row = scopedRow(value);
      boolean direct = row.path("nativeRef").isObject();
      JsonNode ref = direct ? row.path("nativeRef") : row.at("/value/nativeRef");
      if (!sameNativeDirectionContext(ref, nativeRef)) continue;
      if (found != null || !"objects".equals(row.path("category").asText()))
        throw invalid("native direction definition is ambiguous");
      found = direct ? requiredObject(row, "value") : requiredObject(requiredObject(row, "value"), "definition");
    }
    if (found == null) throw invalid("native direction definition is missing");
    return found;
  }

  static ObjectNode authenticateNativeRepairPresentedInput(ObjectNode input,ObjectNode sourceMap) {
    if(usesRelationSetRepair(sourceMap)) {
      var regenerated=prepareRelationSetRepair(sourceMap.at("/scopedReadingTask/stage").asText(),input,sourceMap);
      if(!CANONICAL.parseStrictJson(regenerated.request().untrustedInputJson()).equals(input))throw invalid("relation set captured context differs");
      ObjectNode original=regenerated.input().deepCopy();original.remove(List.of("citationContexts","recordContexts","originalEndpointReadback","originalActualUseReadback","actualRelationReadbacks","currentRelationSet"));
      if(boundRelationSetEvidenceReview(sourceMap))original.remove("replacementSubject");
      if(localRelationSetClaimReview(sourceMap))original.remove("endpointClaimContexts");
      return original;
    }
    boolean recordContexts=nativeRecordContextsSelected(sourceMap);
    if(input.has("recordContexts")&&!recordContexts)throw invalid("native record contexts without frozen selection");
    if(input.has("programRefs") && !hasNativeSourceDirectionContexts(sourceMap))
      throw invalid("native direction readback without authenticated context");
    if(!input.has("citationContexts") && !input.has("currentRecord") && !input.has("currentRecords") && !input.has("recordContexts") && !input.has("programRefs")) return input;
    if(!"referenced-source-context".equals(sourceMap.path("nativeRepairRepresentation").asText())
        && !nativeReadingContextSelected(sourceMap))
      throw invalid("native repair presented evidence context without frozen selection");
    ObjectNode original=input.deepCopy();original.remove(List.of("citationContexts","currentRecord","currentRecords","recordContexts","programRefs"));
    if(numberedNativeSources(sourceMap))transformNativeSourceLines(original,false);
    if(input.has("currentRecords") && (!nativeMemberReviewSelected(sourceMap) || !original.has("actualProposal")
        || !input.path("currentRecords").equals(nativeMemberPresentedRecords(original,sourceMap))))throw invalid("native member current records projection differs");
    if(input.has("currentRecord") && (!nativeUseContextSelected(sourceMap) || !sourceMap.has("nativeRepairPolicy")
        || !original.has("actualProposal") && !nativeClaimChecks(sourceMap) || !input.path("currentRecord").equals(currentNativeRepairRecord(original,sourceMap))))
      throw invalid("native current record projection differs");
    if(!input.path("citationContexts").equals(nativeCitationContexts(original,sourceMap)))
      throw invalid("native repair presented evidence context differs");
    if(recordContexts&&!input.path("recordContexts").equals(nativeRecordContexts(original,sourceMap)))
      throw invalid("native record contexts projection differs");
    if (hasNativeSourceDirectionContexts(sourceMap)
        && !sameNativeDirectionContext(input.path("programRefs"), nativeSourceDirectionProgramRefs(original, sourceMap)))
      throw invalid("native direction readback differs");
    return original;
  }

  private static boolean nativeRecordContextsSelected(ObjectNode sourceMap) {
    if(!sourceMap.has("nativeEndpointContextRepresentation")) {
      if(sourceMap.has("nativeRecordContexts"))throw invalid("native record context index without selection");
      return false;
    }
    if(!FROZEN_ENDPOINT_USE_ORIGINS.equals(sourceMap.path("nativeEndpointContextRepresentation").asText())
        || !nativeUseContextSelected(sourceMap))throw invalid("native endpoint context representation differs");
    return true;
  }

  private static ObjectNode nativeRecordContexts(ObjectNode input,ObjectNode sourceMap) {
    ObjectNode result=JSON.objectNode();
    for(JsonNode value:input.path("records")) {
      ObjectNode record=scopedRow(value);String ref=requiredText(record,"recordRef");
      boolean direct=record.path("nativeRef").isObject();
      JsonNode definition=direct?record.path("value"):record.at("/value/definition");
      JsonNode originalRef=direct?record.path("nativeRef"):record.at("/value/nativeRef");
      JsonNode indexed=sourceMap.path("nativeRecordContexts").path(ref);
      ObjectNode context;
      if(indexed.isObject()) {
        context=scopedRow(indexed).deepCopy();String qualification=requiredText(context,"qualification");
        if(!Set.of("ACCEPTED_DERIVED_TYPE","FROZEN_ENDPOINT_CANDIDATE").contains(qualification)
            || !nativeMaterialHash(definition).equals(requiredText(context,"valueSha256")))throw invalid("native record context definition drift");
        if("ACCEPTED_DERIVED_TYPE".equals(qualification)) {
          requireExactFields(context,Set.of("qualification","useTaskRef","valueSha256","originRecordRef"),"native accepted type context");
          requiredText(context,"originRecordRef");
        } else {
          requireExactFields(context,Set.of("qualification","useTaskRef","valueSha256","referenceTaskRef","scopeRef","selectedSource","candidateState"),"native frozen candidate context");
          requiredText(context,"referenceTaskRef");requiredText(context,"scopeRef");requiredObject(context,"selectedSource");requiredObject(context,"candidateState");
        }
      } else {
        context=JSON.objectNode().put("qualification","ORIGINAL_RECORD_CONTEXT")
            .put("useTaskRef",originalRef.path("taskRef").asText()).put("valueSha256",nativeMaterialHash(definition));
      }
      String useTask=requiredText(context,"useTaskRef");
      if(!input.path("taskContexts").path(useTask).isObject()
          || !textArray(requiredObject(sourceMap,"scopedReadingTask"),"scopeTaskRefs").contains(useTask))
        throw invalid("native record context use unavailable");
      if(result.has(ref))throw invalid("native record contexts duplicate record");
      result.set(ref,context);
    }
    return result;
  }

  static boolean numberedNativeSources(ObjectNode sourceMap) {
    return Set.of(OntologyNativeReadingHandoff.NUMBERED_USE_CONTEXT_REPRESENTATION,OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION).contains(sourceMap.path("nativeReadingRepresentation").asText());
  }

  private static void transformNativeSourceLines(ObjectNode input,boolean toModel) {
    for(JsonNode row:input.path("sourceUnits")) {
      ObjectNode body=scopedRow(row);String[] lines=requiredText(body,"text").split("\n",-1);
      for(int index=0;index<lines.length;index++) {
        String prefix="L"+(index+1)+"\t";
        if(toModel)lines[index]=prefix+lines[index];
        else {
          if(!lines[index].startsWith(prefix))throw invalid("native source line labels drift");
          lines[index]=lines[index].substring(prefix.length());
        }
      }
      body.put("text",String.join("\n",lines));
    }
  }

  /** Program-owned complete candidate; never accepts a model-supplied afterimage. */
  private static ObjectNode currentNativeRepairRecord(ObjectNode input,ObjectNode sourceMap) {
    ObjectNode wire=requiredObject(sourceMap,"nativeRepairPolicy");String ref=requiredText(wire,"recordRef");
    ObjectNode before=null;
    for(JsonNode record:input.path("records"))if(ref.equals(record.path("recordRef").asText())) {
      if(before!=null)throw invalid("native current record duplicated");before=requiredObject(scopedRow(record),"value");
    }
    if(before==null)throw invalid("native current record missing");
    ObjectNode changes=null;
    if(input.has("actualProposal"))for(JsonNode atom:scopedLiveAtoms(requiredObject(input,"actualProposal"))) {
      JsonNode statement=atom.at("/value/statement");
      if(!"NATIVE_REPAIR".equals(statement.path("kind").asText()) || !ref.equals(statement.path("targetRef").asText()) || changes!=null)
        throw invalid("native current record requires one exact patch");
      changes=requiredObject(scopedRow(statement),"changes");
    }
    if(changes==null && !nativeClaimChecks(sourceMap))throw invalid("native current record patch missing");
    if(!nativeMaterialHash(before).equals(wire.path("currentPreimageSha256").asText()))throw invalid("native current record preimage differs");
    ObjectNode after=changes==null?before.deepCopy():OntologyRecordCorrectionPolicy.reopenNativeRepair(wire).applyWithSources(before,changes,input);
    if(changes!=null && nativeCitationGrounded(sourceMap))verifyNativeCitationSelections(wire,before,changes,input);
    if(changes!=null && nativeProgramCitationSelected(sourceMap)) {
      boolean slots=nativeSlotOwnedProgramCitations(sourceMap);
      for(var change:changes.properties())if(change.getKey().matches(".*/evidence/[0-9]+"))
        requireNativeProgramCitation(change.getValue(),nativeProgramCitationKeys(wire,before,input,true,slots?change.getKey():null));
      verifyNativeProgramEvidence(input.path("actualProposal"),nativeProgramCitationKeys(wire,before,input,false));
    }
    ObjectNode current=JSON.objectNode().put("recordRef",ref).put("valueSha256",nativeMaterialHash(after));current.set("value",after);
    describeNativeCurrentClaims(current,after,input,sourceMap);
    if(changes!=null && (nativeCitationGrounded(sourceMap) || nativeCitationSupportSelected(sourceMap))) {
      ObjectNode facts=current.putObject("citationFacts");for(var change:changes.properties())if(change.getKey().matches(".*/evidence/[0-9]+")) {
        var fact=facts.putObject(change.getKey()).put("continuousSource",true).put("businessSupport","INDEPENDENT_REVIEW_REQUIRED");
        fact.set("selection",change.getValue().deepCopy());fact.put("oldQuoteHasExactLocation",!OntologyRecordCorrectionPolicy.reopenNativeRepair(wire).quoteLocations(before,change.getKey(),input).isEmpty());
      }
    }
    return current;
  }
  private static void describeNativeCurrentClaims(ObjectNode current,ObjectNode after,ObjectNode input,ObjectNode sourceMap) {
    if(nativeClaimChecks(sourceMap) || nativeMemberReviewSelected(sourceMap)) {
      if(nativeActualUseSelected(sourceMap) || nativeMemberReviewSelected(sourceMap))current.set("actualUseReadback",nativeActualUseReadback(after,input));
      else current.set("referenceComparisons",nativeReferenceComparisons(after,input));
      if(nativeRecordSpecificReadback(sourceMap) || nativeMemberReviewSelected(sourceMap)) {
        ObjectNode applicability=current.putObject("actualUseApplicability").put("directRecordReview","REQUIRED");
        nativeClaimPaths(after).forEach(applicability.putArray("structuredPaths")::add);
      }
      if(Set.of("schema-scoped-actual-use","citation-grounded-actual-use","citation-location-and-business-support","program-located-citation-support").contains(sourceMap.path("nativeCurrentValidation").asText()) || nativeMemberReviewSelected(sourceMap)) {
        JsonNode conditions=after.path("conditions");String state=conditions.isMissingNode()?"NOT_PROVIDED":conditions.isNull()?"EXPLICIT_NULL":conditions.isArray()?(conditions.isEmpty()?"NO_ADDITIONAL_CLAIM":"DECLARED_ADDITIONAL_CONDITIONS"):"INVALID_SHAPE";
        current.putObject("assertionContract").put("conditionsState",state).put("conditionsMeaning","ADDITIONAL_ASSERTIONS")
            .put("queryCoverage","NOT_IMPLIED_BY_CONDITIONS_ARRAY").put("unconditionalMeaning","REQUIRES_EXPLICIT_ASSERTION");
      }
      ObjectNode unknowns=current.putObject("declaredUnknowns");collectDeclaredUnknowns(after,"",unknowns);
    }
  }

  public static boolean supportsCurrentRecordValidationStrategy(String strategy) {
    return "evidence-and-references".equals(strategy) || usesNativeClaimChecksStrategy(strategy);
  }

  static boolean usesNativeClaimChecksStrategy(String strategy) {
    return Set.of("reference-closed-claim-checks","source-compared-actual-use","mechanically-grounded-actual-use","record-specific-actual-use","schema-scoped-actual-use","citation-grounded-actual-use","citation-location-and-business-support","program-located-citation-support").contains(strategy);
  }

  private static boolean nativeClaimChecks(ObjectNode map) {return usesNativeClaimChecksStrategy(map.path("nativeCurrentValidation").asText());}
  private static boolean nativeActualUseSelected(ObjectNode map) {return Set.of("source-compared-actual-use","mechanically-grounded-actual-use","record-specific-actual-use","schema-scoped-actual-use","citation-grounded-actual-use","citation-location-and-business-support","program-located-citation-support").contains(map.path("nativeCurrentValidation").asText());}
  static boolean usesMechanicallyGroundedActualUseStrategy(String strategy) {return Set.of("mechanically-grounded-actual-use","record-specific-actual-use","schema-scoped-actual-use","citation-grounded-actual-use","citation-location-and-business-support","program-located-citation-support").contains(strategy);}
  private static boolean nativeMechanicalRecheckSelected(ObjectNode map) {return usesMechanicallyGroundedActualUseStrategy(map.path("nativeCurrentValidation").asText());}
  static boolean usesRecordSpecificActualUseStrategy(String strategy) {return Set.of("record-specific-actual-use","schema-scoped-actual-use","citation-grounded-actual-use","citation-location-and-business-support","program-located-citation-support").contains(strategy);}
  private static boolean nativeCitationGrounded(ObjectNode map) {return "citation-grounded-actual-use".equals(map.path("nativeCurrentValidation").asText());}
  private static boolean nativeCitationSupportSelected(ObjectNode map) {return "citation-location-and-business-support".equals(map.path("nativeCurrentValidation").asText()) || nativeProgramCitationSelected(map);}
  private static boolean nativeRecordSpecificReadback(ObjectNode map) {return usesRecordSpecificActualUseStrategy(map.path("nativeCurrentValidation").asText());}

  private static ObjectNode nativeKnownIssueDispositionSchema(ObjectNode input,ObjectNode map,ObjectNode current) {
    ObjectNode schema=atomicFixedMap(scopedKeys(input,"knownIssues","issueRef"),enumeration(List.of("RESOLVED","OPEN","NEEDS_SOURCE")));
    if(nativeMechanicalRecheckSelected(map))mechanicalReferenceIssueDispositions(input,map,current).fields().forEachRemaining(e->
        ((ObjectNode)schema.path("properties")).set(e.getKey(),constant(e.getValue().asText()).put("description",
            "Program recheck of original exact-reference existence only; business role remains independently reviewed.")));
    if(nativeMechanicalRecheckSelected(map))mechanicalSummaryIssueDispositions(input,map,current).fields().forEachRemaining(e->
        ((ObjectNode)schema.path("properties")).set(e.getKey(),constant(e.getValue().asText()).put("description",
            "Program recheck of the exactly witnessed empty-stage completeness claim only; business quantity remains independently reviewed.")));
    if(nativeCitationGrounded(map))mechanicalCitationIssueDispositions(input,map,current).fields().forEachRemaining(e->
        ((ObjectNode)schema.path("properties")).set(e.getKey(),constant(e.getValue().asText()).put("description","Program-authenticated continuous citation only; semantic support is independently reviewed.")));
    if(nativeCitationSupportSelected(map)) {
      ObjectNode facts=mechanicalCitationIssueDispositions(input,map,current);
      String root=map.at("/nativeRepairPolicy/recordPath").asText();
      for(JsonNode issue:input.path("knownIssues"))if("ONTOLOGY_QUOTE_MISMATCH".equals(issue.path("code").asText())
          && issue.path("fieldPath").asText().startsWith(root+"/") && !facts.has(issue.path("issueRef").asText()))
        throw invalid("native citation exact program witness missing");
      for(var e:facts.properties()) {
        ((ObjectNode)schema.path("properties")).remove(e.getKey());
        var required=(ArrayNode)schema.path("required");for(int i=required.size()-1;i>=0;i--)if(e.getKey().equals(required.get(i).asText()))required.remove(i);
      }
    }
    return schema;
  }

  /** Derived consumption only: raw parsing and saved model responses stay byte/value authentic. */
  static ObjectNode nativeReviewForAdoption(OntologyRefinementInput.PreparedRead prepared,ObjectNode modelReview) {
    ObjectNode result=modelReview.deepCopy();ObjectNode map=prepared.sourceMap();
    if(usesRelationSetRepair(map))return result;
    if(!nativeCitationSupportSelected(map) || !map.has("nativeRepairPolicy")
        || !"CHECK".equals(map.at("/scopedReadingTask/stage").asText()))return result;
    ObjectNode current=currentNativeRepairRecord(prepared.input(),map);
    ObjectNode facts=mechanicalCitationIssueDispositions(prepared.input(),map,current);
    ObjectNode states=requiredObject(requiredObject(result,"recordReview"),"knownIssueDispositions");
    facts.properties().forEach(e->states.set(e.getKey(),e.getValue().deepCopy()));
    Set<String> actual=new LinkedHashSet<>();states.fieldNames().forEachRemaining(actual::add);
    if(!actual.equals(new LinkedHashSet<>(scopedKeys(prepared.input(),"knownIssues","issueRef"))))
      throw invalid("native reviewed issue disposition coverage differs");
    ObjectNode receipt=result.putObject("programCitationReview").put("kind","PROGRAM_SOURCE_CONTINUITY")
        .put("recordRef",current.path("recordRef").asText()).put("valueSha256",current.path("valueSha256").asText())
        .put("checkTaskRef",prepared.request().taskId()).put("strategy",map.path("nativeCurrentValidation").asText());
    receipt.set("issueDispositions",facts);return result;
  }

  private static void bindNativeCitationSupportSchema(ObjectNode schema,ObjectNode current) {
    List<String> paths=new ArrayList<>();nativeMemberDefinitionPaths(current.path("value"),"",paths);
    paths.removeIf(path->path.isEmpty() || path.matches(".*/evidence/[0-9]+/(sourceRef|quote|contextBefore|contextAfter)"));
    ObjectNode issue=(ObjectNode)schema.at("/properties/recordReview/properties/remainingIssues/items/properties");
    issue.set("fieldPath",finiteEnum(paths));
    issue.set("problemCode",enumeration(List.of("BUSINESS_SUPPORT_INSUFFICIENT","BUSINESS_CLAIM_CONTRADICTED","SCOPE_UNDETERMINED")));
  }

  private static boolean nativeProgramCitationSelected(ObjectNode map) {
    return "program-located-citation-support".equals(map.path("nativeCurrentValidation").asText());
  }

  private static boolean nativeSlotOwnedProgramCitations(ObjectNode map) {
    if(!map.has("nativeProgramCitationSelection"))return false;
    if(!nativeProgramCitationSelected(map) || !Set.of("slot-owned-locations","slot-owned-grouped-ranges").contains(map.path("nativeProgramCitationSelection").asText()))
      throw invalid("native program citation selection unknown");
    return true;
  }

  private static ObjectNode nativeProgramSlotCitationReference(String path) {
    return JSON.objectNode().put("$ref","#/$defs/nativeProgramCitationSlot"+nativeMaterialHash(JSON.textNode(path)));
  }

  private static ObjectNode nativeProgramCitationReference(boolean writable) {
    return JSON.objectNode().put("$ref","#/$defs/"+(writable?"nativeProgramWritableCitationRange":"nativeProgramCitationRange"));
  }

  private static void bindNativeProgramCitationDefinitions(ObjectNode schema,ObjectNode readable,ObjectNode writable,
      ObjectNode wire,ObjectNode before,ObjectNode input,boolean slots,boolean grouped) {
    ObjectNode defs=schema.putObject("$defs");defs.set("nativeProgramCitationRange",readable);
    if(writable!=null)defs.set("nativeProgramWritableCitationRange",readable.equals(writable)?nativeProgramCitationReference(false):writable);
    if(!slots || writable==null)return;
    ObjectNode wholeWrite=nativeProgramCitationSchema(wire,before,input,true,"");
    ObjectNode wholeRead=nativeProgramCitationSchema(wire,before,input,false,"");
    if(grouped) {wholeWrite=groupCompleteNativeProgramRanges(wholeWrite);wholeRead=groupCompleteNativeProgramRanges(wholeRead);}
    String writeKey="nativeProgramCompleteWritableCitationRange",readKey=wholeRead.equals(wholeWrite)?writeKey:"nativeProgramCompleteReadableCitationRange";
    defs.set(writeKey,wholeWrite);if(!readKey.equals(writeKey))defs.set(readKey,wholeRead);
    defs.set("nativeProgramCitationRange",nativeProgramSlotCitationSchema(wire,before,input,readKey,null));
    for(JsonNode path:wire.path("allowedFieldPaths"))if(path.asText().matches(".*/evidence/[0-9]+")) {
      String key=nativeProgramSlotCitationReference(path.asText()).path("$ref").asText().substring("#/$defs/".length());
      defs.set(key,nativeProgramSlotCitationSchema(wire,before,input,writeKey,path.asText()));
    }
    defs.remove("nativeProgramWritableCitationRange");
  }

  /** Group equal complete closed branches by their entire shape, preserving exact range tuples and order. */
  private static ObjectNode groupCompleteNativeProgramRanges(ObjectNode schema) {
    Map<String,ObjectNode> prototypes=new LinkedHashMap<>();Map<String,List<String>> units=new LinkedHashMap<>();
    for(JsonNode branch:schema.path("anyOf")) {
      ObjectNode original=scopedRow(branch),shape=original.deepCopy();ObjectNode unit=requiredObject(requiredObject(shape,"properties"),"unitRef");
      String ref=requiredText(unit,"const");unit.remove("const");String key=nativeMaterialHash(shape);
      prototypes.putIfAbsent(key,original);units.computeIfAbsent(key,ignored->new ArrayList<>()).add(ref);
    }
    ArrayNode alternatives=JSON.arrayNode();
    for(String key:prototypes.keySet()) {
      List<String> refs=units.get(key);ObjectNode prototype=prototypes.get(key);
      for(int first=0;first<refs.size();first+=250) {
        int end=Math.min(first+250,refs.size());ObjectNode branch=prototype.deepCopy(),unit=requiredObject(requiredObject(branch,"properties"),"unitRef");
        if(end-first==1)unit.put("const",refs.get(first));
        else {unit.remove("const");ArrayNode allowed=unit.putArray("enum");for(int i=first;i<end;i++)allowed.add(refs.get(i));}
        alternatives.add(branch);
      }
    }
    ObjectNode result=schema.deepCopy();result.set("anyOf",alternatives);return result;
  }

  private static int nativeSchemaEnumValueCount(JsonNode schema) {
    int count=schema.isObject() && schema.path("enum").isArray()?schema.path("enum").size():0;
    if(count>1000)return 1001;
    if(schema.isContainerNode())for(JsonNode child:schema) {
      count+=nativeSchemaEnumValueCount(child);if(count>1000)return 1001;
    }
    return count;
  }

  private static ObjectNode nativeProgramSlotCitationSchema(ObjectNode wire,ObjectNode before,ObjectNode input,String wholeKey,String selectedPath) {
    ArrayNode choices=JSON.arrayNode();choices.addObject().put("$ref","#/$defs/"+wholeKey);
    var target=OntologyRecordCorrectionPolicy.reopenNativeRepair(wire);Set<String> seen=new HashSet<>();
    for(JsonNode path:wire.path("allowedFieldPaths"))if(path.asText().matches(".*/evidence/[0-9]+") && (selectedPath==null || selectedPath.equals(path.asText())))
      for(JsonNode range:target.quoteLocations(before,path.asText(),input))if(seen.add(nativeProgramCitationKey(range)))choices.add(closed(
          "unitRef",constant(range.path("unitRef").asText()),
          "startLine",JSON.objectNode().put("type","integer").put("const",range.path("startLine").asInt()),
          "endLine",JSON.objectNode().put("type","integer").put("const",range.path("endLine").asInt())));
    ObjectNode schema=JSON.objectNode();schema.set("anyOf",choices);return schema;
  }

  /** Registered whole units and exact old-quote positions; no inferred business acceptance. */
  private static ArrayNode nativeProgramCitationRanges(ObjectNode wire,ObjectNode before,ObjectNode input,boolean writable) {
    return nativeProgramCitationRanges(wire,before,input,writable,null);
  }
  private static ArrayNode nativeProgramCitationRanges(ObjectNode wire,ObjectNode before,ObjectNode input,boolean writable,String selectedPath) {
    ArrayNode ranges=JSON.arrayNode();Set<String> seen=new LinkedHashSet<>();
    for(JsonNode unit:writable?wire.path("citationUnits"):input.path("codeUnits")) {
      ObjectNode range=JSON.objectNode().put("unitRef",requiredText(scopedRow(unit),"unitRef"))
          .put("startLine",liveLine(scopedRow(unit),"startLine")).put("endLine",liveLine(scopedRow(unit),"endLine"));
      if(seen.add(nativeProgramCitationKey(range)))ranges.add(range);
    }
    var target=OntologyRecordCorrectionPolicy.reopenNativeRepair(wire);
    for(JsonNode path:wire.path("allowedFieldPaths"))if(path.asText().matches(".*/evidence/[0-9]+") && (selectedPath==null || selectedPath.equals(path.asText())))
      for(JsonNode location:target.quoteLocations(before,path.asText(),input)) {
        ObjectNode range=JSON.objectNode().put("unitRef",location.path("unitRef").asText())
            .put("startLine",location.path("startLine").asInt()).put("endLine",location.path("endLine").asInt());
        if(seen.add(nativeProgramCitationKey(range)))ranges.add(range);
      }
    if(ranges.isEmpty())throw invalid("native program citation menu empty");
    return ranges;
  }

  private static ObjectNode nativeProgramCitationSchema(ObjectNode wire,ObjectNode before,ObjectNode input,boolean writable) {
    return nativeProgramCitationSchema(wire,before,input,writable,null);
  }
  private static ObjectNode nativeProgramCitationSchema(ObjectNode wire,ObjectNode before,ObjectNode input,boolean writable,String selectedPath) {
    ArrayNode alternatives=JSON.arrayNode();
    for(JsonNode range:nativeProgramCitationRanges(wire,before,input,writable,selectedPath))alternatives.add(closed(
        "unitRef",constant(range.path("unitRef").asText()),
        "startLine",JSON.objectNode().put("type","integer").put("const",range.path("startLine").asInt()),
        "endLine",JSON.objectNode().put("type","integer").put("const",range.path("endLine").asInt())));
    ObjectNode schema=JSON.objectNode();schema.set("anyOf",alternatives);return schema;
  }

  private static String nativeProgramCitationKey(JsonNode range) {
    return range.path("unitRef").asText()+"\n"+range.path("startLine").asInt()+"\n"+range.path("endLine").asInt();
  }

  private static Set<String> nativeProgramCitationKeys(ObjectNode wire,ObjectNode before,ObjectNode input,boolean writable) {
    return nativeProgramCitationKeys(wire,before,input,writable,null);
  }
  private static Set<String> nativeProgramCitationKeys(ObjectNode wire,ObjectNode before,ObjectNode input,boolean writable,String selectedPath) {
    Set<String> result=new HashSet<>();
    for(JsonNode range:nativeProgramCitationRanges(wire,before,input,writable,selectedPath))result.add(nativeProgramCitationKey(range));
    return result;
  }

  private static void requireNativeProgramCitation(JsonNode node,Set<String> menu) {
    if(!(node instanceof ObjectNode range))throw invalid("native program citation location invalid");
    requireExactFields(range,Set.of("unitRef","startLine","endLine"),"native program citation location");
    requiredText(range,"unitRef");liveLine(range,"startLine");liveLine(range,"endLine");
    if(!menu.contains(nativeProgramCitationKey(range)))throw invalid("native citation outside program locations");
  }

  private static void verifyNativeProgramEvidence(JsonNode node,Set<String> menu) {
    if(node.isObject())node.fields().forEachRemaining(field->{
      if("evidence".equals(field.getKey()) && field.getValue().isArray())
        field.getValue().forEach(value->requireNativeProgramCitation(value,menu));
      else verifyNativeProgramEvidence(field.getValue(),menu);
    });
    else if(node.isArray())node.forEach(value->verifyNativeProgramEvidence(value,menu));
  }

  private static void verifyNativeCitationSelections(ObjectNode wire,ObjectNode before,ObjectNode changes,ObjectNode input) {
    var policy=OntologyRecordCorrectionPolicy.reopenNativeRepair(wire);
    for(var change:changes.properties())if(change.getKey().matches(".*/evidence/[0-9]+")) {
      ArrayNode locations=policy.quoteLocations(before,change.getKey(),input);if(locations.isEmpty())continue;
      boolean contains=false;for(JsonNode location:locations)contains|=location.path("unitRef").equals(change.getValue().path("unitRef"))
          && change.getValue().path("startLine").asInt(Integer.MAX_VALUE)<=location.path("startLine").asInt()
          && change.getValue().path("endLine").asInt(-1)>=location.path("endLine").asInt();
      if(!contains)throw invalid("native citation selection excludes every authenticated old-quote location");
    }
  }

  private static ObjectNode mechanicalCitationIssueDispositions(ObjectNode input,ObjectNode map,ObjectNode current) {
    ObjectNode result=JSON.objectNode(),wire=requiredObject(map,"nativeRepairPolicy");String ref=requiredText(wire,"recordRef"),root=requiredText(wire,"recordPath");
    JsonNode before=null;for(JsonNode row:input.path("records"))if(ref.equals(row.path("recordRef").asText()))before=row.path("value");
    JsonNode proof=map.path("currentCitationDiagnostics").path(ref);
    if(before==null || !nativeMaterialHash(before).equals(proof.path("valueSha256").asText())
        || !nativeMaterialHash(before).equals(wire.path("currentPreimageSha256").asText()))return result;
    Set<String> changed=new LinkedHashSet<>();for(JsonNode atom:input.path("atoms"))atom.at("/value/statement/changes").fieldNames().forEachRemaining(changed::add);
    for(JsonNode issue:input.path("knownIssues")) {
      if(!"ONTOLOGY_QUOTE_MISMATCH".equals(issue.path("code").asText()))continue;
      boolean witnessed=false;for(JsonNode exact:proof.path("issues"))witnessed|=exact.equals(issue);if(!witnessed)continue;
      String full=issue.path("fieldPath").asText();if(!full.startsWith(root+"/"))continue;
      var matcher=java.util.regex.Pattern.compile("^(.*?/evidence/[0-9]+)(?:/.*)?$").matcher(full.substring(root.length()));if(!matcher.matches())continue;
      String path=matcher.group(1);if(!before.at(path).isObject())continue;
      if(changed.contains(path) && current.path("citationFacts").path(path).path("continuousSource").asBoolean())result.put(issue.path("issueRef").asText(),"RESOLVED");
      else result.put(issue.path("issueRef").asText(),"OPEN");
    }
    return result;
  }

  private static void bindNativeCitationCheckSchema(ObjectNode schema,ObjectNode input,ObjectNode map,ObjectNode current) {
    Set<String> citationPaths=new LinkedHashSet<>();
    for(JsonNode atom:input.path("atoms")) {
      JsonNode changes=atom.at("/value/statement/changes");boolean only=changes.isObject() && !changes.isEmpty();
      for(var change:changes.properties()) {
        boolean citation=change.getKey().matches(".*/evidence/[0-9]+") && current.path("citationFacts").path(change.getKey()).path("continuousSource").asBoolean();
        only &= citation;if(citation)citationPaths.add(change.getKey());
      }
      if(only) {
        ObjectNode properties=(ObjectNode)schema.at("/properties/atomicReviews/properties").path(atom.path("atomRef").asText()).path("properties");
        properties.set("decision",constant("ACCEPT").put("description","Program mechanical citation patch validation only; independent whole-record semantic acceptance is still required."));
        ArrayNode evidence=JSON.arrayNode();changes.properties().forEach(change->evidence.add(change.getValue().deepCopy()));
        ObjectNode exact=requiredObject(properties,"evidence").deepCopy();exact.set("const",evidence);properties.set("evidence",exact);
      }
    }
    if(citationPaths.isEmpty())return;
    List<String> paths=new ArrayList<>();nativeMemberDefinitionPaths(current.path("value"),"",paths);
    paths.removeIf(path->path.isEmpty() || citationPaths.stream().anyMatch(c->path.equals(c) || path.startsWith(c+"/") || c.startsWith(path+"/") && path.endsWith("/evidence")));
    ((ObjectNode)schema.at("/properties/recordReview/properties/remainingIssues/items/properties")).set("fieldPath",finiteEnum(paths));
  }

  private static ObjectNode mechanicalSummaryIssueDispositions(ObjectNode input,ObjectNode map,ObjectNode current) {
    ObjectNode states=JSON.objectNode();JsonNode policy=map.path("nativeRepairPolicy");
    if(!OntologyRecordCorrectionPolicy.nativeSummaryRepair(policy)
        || !"reviewed-structural-issue-closure".equals(map.path("nativeRevisionClosure").asText()))return states;
    String ref=policy.path("recordRef").asText();JsonNode before=null;
    for(JsonNode row:input.path("records"))if(ref.equals(row.path("recordRef").asText()))before=row.path("value");
    JsonNode receipt=map.path("currentSummaryDiagnostics").path(ref);
    for(JsonNode issue:input.path("knownIssues")) {
      if(!"ONTOLOGY_VALUE_SUMMARY_COMPLETE_INVALID".equals(issue.path("code").asText())
          || !"complete summaries retain their necessary actual stages".equals(issue.path("expected").asText())
          || !"no stage references".equals(issue.path("actual").asText())
          || !(policy.path("recordPath").asText()+"/valueSummary/state").equals(issue.path("fieldPath").asText()))continue;
      boolean exact=false;for(JsonNode witness:receipt.path("issues"))exact|=witness.equals(issue);
      if(before==null || !exact || !nativeMaterialHash(before).equals(receipt.path("valueSha256").asText())
          || !nativeMaterialHash(before).equals(policy.path("currentPreimageSha256").asText())
          || !"COMPLETE".equals(before.at("/valueSummary/state").asText()) || !before.at("/valueSummary/stageRefs").isArray()
          || !before.at("/valueSummary/stageRefs").isEmpty()) {states.put(issue.path("issueRef").asText(),"NEEDS_SOURCE");continue;}
      JsonNode after=current.path("value");boolean closed=Set.of("PARTIAL","UNRESOLVED").contains(after.at("/valueSummary/state").asText())
          && before.at("/valueSummary/stageRefs").equals(after.at("/valueSummary/stageRefs")) && before.path("valueStages").equals(after.path("valueStages"));
      states.put(issue.path("issueRef").asText(),closed?"RESOLVED":"OPEN");
    }
    return states;
  }

  /** Rechecks only an exactly witnessed original missing-address predicate, never business roles. */
  private static ObjectNode mechanicalReferenceIssueDispositions(ObjectNode input,ObjectNode map,ObjectNode current) {
    ObjectNode result=JSON.objectNode();JsonNode policy=map.path("nativeRepairPolicy");String target=policy.path("recordRef").asText(),root=policy.path("recordPath").asText();
    JsonNode before=null;for(JsonNode row:input.path("records"))if(target.equals(row.path("recordRef").asText()))before=row.path("value");
    JsonNode originalProof=map.path("currentReferenceDiagnostics").path(target);
    for(JsonNode issue:input.path("knownIssues")) {
      String full=issue.path("fieldPath").asText();JsonNode oldRef=issue.path("actual");
      if(!"ONTOLOGY_RECORD_REFERENCE_INVALID".equals(issue.path("code").asText()) || !full.startsWith(root+"/") || !nativeTypedReference(oldRef))continue;
      String path=full.substring(root.length()),state="NEEDS_SOURCE";boolean witnessed=false;
      for(JsonNode prior:originalProof.path("issues"))if(prior.equals(issue))witnessed=true;
      witnessed &= before!=null && before.isObject() && oldRef.equals(before.at(path))
          && originalProof.path("namespaceReadable").asBoolean() && originalProof.path("issues").isArray()
          && nativeMaterialHash(before).equals(originalProof.path("valueSha256").asText())
          && nativeMaterialHash(before).equals(policy.path("currentPreimageSha256").asText());
      if(witnessed) {
        JsonNode after=current.path("value").at(path);
        if(oldRef.equals(after))state="OPEN";
        else if(nativeTypedReference(after)) {
          List<JsonNode> matches=new ArrayList<>();for(JsonNode row:input.path("records"))if(after.equals(row.path("nativeRef")))matches.add(row);
          if(matches.size()==1) {
            JsonNode chosen=matches.get(0),proof=map.path("currentReferenceDiagnostics").path(chosen.path("recordRef").asText());
            if(chosen.path("value").isObject() && proof.path("issues").isArray() && proof.path("namespaceReadable").asBoolean()
                && nativeMaterialHash(chosen.path("value")).equals(proof.path("valueSha256").asText()))state="RESOLVED";
          }
        } else if(path.endsWith("/ref")) {
          String operandPath=path.substring(0,path.length()-4);JsonNode operand=current.path("value").at(operandPath);
          if(OntologyRecordCorrectionPolicy.nativeOperandPath(policy.path("category").asText(),operandPath,false) && containsText(policy.path("sourceOperandPaths"),operandPath)
              && "LITERAL".equals(operand.path("kind").asText()) && operand.path("expression").isTextual() && !operand.path("expression").asText().isBlank())state="RESOLVED";
        }
      }
      result.put(requiredText(scopedRow(issue),"issueRef"),state);
    }
    return result;
  }

  private static boolean nativeTypedReference(JsonNode node) {
    if(!node.isObject())return false;Set<String> fields=new HashSet<>();node.fieldNames().forEachRemaining(fields::add);
    return fields.equals(Set.of("taskRef","category","path")) && node.path("taskRef").isTextual() && node.path("category").isTextual() && node.path("path").isTextual();
  }

  private static List<String> nativeClaimPaths(JsonNode value) {
    List<String> result=new ArrayList<>();
    for(String field:List.of("formula","expression"))if(value.path(field).path("operator").isTextual())result.add("/"+field);
    for(String field:List.of("fromEntityRef","toEntityRef"))if(value.path(field).isObject())result.add("/"+field);
    return List.copyOf(result);
  }

  /** Only reads the already supplied definitions; no SQL parsing, source discovery or algebra. */
  private static ObjectNode nativeActualUseReadback(ObjectNode value,ObjectNode input) {
    Map<String,List<JsonNode>> records=new LinkedHashMap<>();
    for(JsonNode row:input.path("records"))if(row.path("nativeRef").isObject())
      records.computeIfAbsent(nativeMaterialHash(row.path("nativeRef")),key->new ArrayList<>()).add(row);
    ObjectNode result=JSON.objectNode();int[] used={0};
    for(String field:List.of("formula","expression"))if(value.path(field).path("operator").isTextual())
      result.set(field,nativeActualExpression(value.path(field),"/"+field,"/"+field,records,Set.of(),0,used));
    for(String field:List.of("fromEntityRef","toEntityRef"))if(value.path(field).isObject())
      result.set(field,nativeActualReference(value.path(field),"/"+field,"/"+field,"ENDPOINT",records,Set.of(),0,used));
    return result;
  }

  private static ObjectNode nativeActualNode(String path,String target,int depth,int[] used) {
    ObjectNode result=JSON.objectNode().put("occurrencePath",path).put("targetFieldPath",target);
    if(depth>6 || used[0]>=32)return result.put("state","UNEXPANDED_LIMIT");
    used[0]++;return result;
  }

  private static ObjectNode nativeActualExpression(JsonNode expression,String path,String target,
      Map<String,List<JsonNode>> records,Set<String> ancestors,int depth,int[] used) {
    ObjectNode result=nativeActualNode(path,target,depth,used);if(result.has("state"))return result;
    String operator=expression.path("operator").asText();result.put("operator",operator);
    if(Set.of("OTHER","UNKNOWN").contains(operator))return result.put("state","OPAQUE").put("operandCount",expression.path("operands").size());
    result.put("state","STRUCTURED");ArrayNode operands=result.putArray("operands");
    for(int i=0;i<expression.path("operands").size();i++) {
      JsonNode operand=expression.path("operands").get(i);String occurrence=path+"/operands/"+i;
      String slot=path.equals(target)?occurrence+("MEASURE".equals(operand.path("kind").asText())?"/ref":""):target;
      ObjectNode item;
      if("MEASURE".equals(operand.path("kind").asText()))
        item=nativeActualReference(operand.path("ref"),occurrence,slot,"MEASURE",records,ancestors,depth+1,used);
      else {
        item=nativeActualNode(occurrence,slot,depth+1,used);
        if(!item.has("state"))item.put("state","SOURCE_VALUE").put("kind",operand.path("kind").asText()).set("actualValue",operand.deepCopy());
      }
      operands.add(item);if("UNEXPANDED_LIMIT".equals(item.path("state").asText()))break;
    }
    return result;
  }

  private static ObjectNode nativeActualReference(JsonNode reference,String path,String target,String kind,
      Map<String,List<JsonNode>> records,Set<String> ancestors,int depth,int[] used) {
    ObjectNode result=nativeActualNode(path,target,depth,used);if(result.has("state"))return result;
    result.put("kind",kind).set("reference",reference.deepCopy());String key=nativeMaterialHash(reference);
    List<JsonNode> matches=records.getOrDefault(key,List.of());
    if(matches.size()!=1)return result.put("state",matches.isEmpty()?"NOT_IN_SELECTED_CONTEXT":"AMBIGUOUS");
    JsonNode record=matches.get(0),definition=record.path("value");
    result.put("recordRef",record.path("recordRef").asText()).put("definitionSha256",nativeMaterialHash(definition));
    if(ancestors.contains(key))return result.put("state","BACK_REFERENCE");
    result.put("state","RESOLVED");
    if("MEASURE".equals(kind)) {
      for(String field:List.of("quantityKind","grain","unit"))if(definition.has(field))result.set(field,definition.path(field).deepCopy());
      if(definition.path("expression").isObject()) {
        Set<String> next=new LinkedHashSet<>(ancestors);next.add(key);
        result.set("usedExpression",nativeActualExpression(definition.path("expression"),path+"/referencedExpression",target,records,next,depth+1,used));
      }
    } else {
      ObjectNode claims=result.putObject("definitionClaims");
      for(String field:List.of("businessName","name","identity","businessMeaning","meaning","scope","conditions","typeConditions"))
        if(definition.has(field))claims.set(field,definition.path(field).deepCopy());
    }
    return result;
  }

  private static void nativeActualUseReviewIssues(JsonNode node,ObjectNode current,ObjectNode input,ObjectNode map,
      String atom,ArrayNode issues) {
    if(node.isObject()) {
      String state=node.path("state").asText(),problem=null;
      if("UNEXPANDED_LIMIT".equals(state))problem="CURRENT_ACTUAL_USE_NOT_EXPANDED";
      else if(Set.of("NOT_IN_SELECTED_CONTEXT","AMBIGUOUS").contains(state))problem="CURRENT_REFERENCE_CONTEXT_NOT_RESOLVED";
      else if("MEASURE".equals(node.path("kind").asText())) {
        JsonNode definition=null;
        for(JsonNode row:input.path("records"))if(node.path("recordRef").equals(row.path("recordRef"))
            && node.path("reference").equals(row.path("nativeRef")))definition=row.path("value");
        JsonNode proof=map.path("currentReferenceDiagnostics").path(node.path("recordRef").asText());
        if(definition==null || !proof.isObject() || !proof.path("issues").isArray())problem="CURRENT_OPERAND_REFERENCE_PROOF_UNAVAILABLE";
        else if(!nativeMaterialHash(definition).equals(proof.path("valueSha256").asText()))problem="CURRENT_OPERAND_REFERENCE_PROOF_DRIFT";
        else if(!proof.path("namespaceReadable").asBoolean())problem="CURRENT_OPERAND_REFERENCE_PROOF_UNAVAILABLE";
        else for(JsonNode issue:proof.path("issues"))if("ONTOLOGY_RECORD_REFERENCE_INVALID".equals(issue.path("code").asText()))problem="CURRENT_OPERAND_REFERENCE_INVALID";
      }
      if(problem!=null) {
        boolean seen=false;
        for(JsonNode existing:issues)if(atom.equals(existing.path("atomRef").asText())
            && current.path("recordRef").equals(existing.path("targetRef")) && node.path("targetFieldPath").equals(existing.path("fieldPath"))
            && problem.equals(existing.path("problem").asText()) && node.path("reference").equals(existing.path("dependencyRef")))seen=true;
        if(!seen) {
          ObjectNode issue=issues.addObject().put("atomRef",atom).put("targetRef",current.path("recordRef").asText())
              .put("fieldPath",node.path("targetFieldPath").asText()).put("dependencyPath",node.path("occurrencePath").asText()).put("problem",problem).put("decision","REJECT");
          if(node.has("reference"))issue.set("dependencyRef",node.path("reference").deepCopy());
        }
      }
      if(node.has("operands"))for(JsonNode child:node.path("operands"))nativeActualUseReviewIssues(child,current,input,map,atom,issues);
      if(node.has("usedExpression"))nativeActualUseReviewIssues(node.path("usedExpression"),current,input,map,atom,issues);
      if(!node.has("state"))node.elements().forEachRemaining(child->nativeActualUseReviewIssues(child,current,input,map,atom,issues));
    }
  }

  private static ObjectNode nativeReferenceComparisons(ObjectNode value,ObjectNode input) {
    ObjectNode result=JSON.objectNode();
    for(String field:List.of("formula","expression","grain","unit","limitations","gaps"))if(value.has(field))result.set(field,value.path(field).deepCopy());
    ArrayNode references=result.putArray("references");collectReferenceComparisons(value,"",input,references);return result;
  }

  private static void collectReferenceComparisons(JsonNode node,String path,ObjectNode input,ArrayNode rows) {
    if(node.isObject()) {
      Set<String> keys=new HashSet<>();node.fieldNames().forEachRemaining(keys::add);
      if(keys.equals(Set.of("taskRef","category","path"))) {
        ObjectNode row=rows.addObject().put("fieldPath",path);row.set("reference",node.deepCopy());
        List<JsonNode> matches=new ArrayList<>();for(JsonNode record:input.path("records"))if(node.equals(record.path("nativeRef")))matches.add(record);
        row.put("resolution",matches.size()==1?"RESOLVED":matches.isEmpty()?"NOT_IN_CURRENT_MATERIAL":"AMBIGUOUS");
        if(matches.size()==1) {
          JsonNode record=matches.get(0);row.put("recordRef",record.path("recordRef").asText());ObjectNode facts=row.putObject("facts");
          for(String field:List.of("businessName","name","meaning","businessMeaning","identity","quantityKind","expression","sourceExpression","grain","unit","scope"))
            if(record.path("value").has(field))facts.set(field,record.path("value").path(field).deepCopy());
        }
        return;
      }
      for(String field:new java.util.TreeSet<>(keys))collectReferenceComparisons(node.path(field),path+"/"+field.replace("~","~0").replace("/","~1"),input,rows);
    } else if(node.isArray())for(int index=0;index<node.size();index++)collectReferenceComparisons(node.get(index),path+"/"+index,input,rows);
  }

  private static void collectDeclaredUnknowns(JsonNode node,String path,ObjectNode result) {
    if(node.isObject()) {
      if("UNKNOWN".equals(node.path("state").asText()) && node.has("value") && node.path("value").isNull()) {result.set(path,node.deepCopy());return;}
      Set<String> fields=new java.util.TreeSet<>();node.fieldNames().forEachRemaining(fields::add);
      for(String field:fields)collectDeclaredUnknowns(node.path(field),path+"/"+field.replace("~","~0").replace("/","~1"),result);
    }else if(node.isArray())for(int i=0;i<node.size();i++)collectDeclaredUnknowns(node.get(i),path+"/"+i,result);
  }

  private static String nativeOperandReferenceProblem(JsonNode current,JsonNode reference,ObjectNode input,ObjectNode map) {
    String path=reference.path("fieldPath").asText();
    if(!(path.startsWith("/formula/") || path.startsWith("/expression/")) || !path.endsWith("/ref")
        || !"MEASURE".equals(current.path("value").at(path.substring(0,path.length()-4)).path("kind").asText()))return null;
    JsonNode definition=null;
    for(JsonNode record:input.path("records"))if(reference.path("recordRef").equals(record.path("recordRef"))
        && reference.path("reference").equals(record.path("nativeRef")))definition=record.path("value");
    JsonNode proof=map.path("currentReferenceDiagnostics").path(reference.path("recordRef").asText());
    if(definition==null || !proof.isObject() || !proof.path("issues").isArray())return "CURRENT_OPERAND_REFERENCE_PROOF_UNAVAILABLE";
    if(!nativeMaterialHash(definition).equals(proof.path("valueSha256").asText()))return "CURRENT_OPERAND_REFERENCE_PROOF_DRIFT";
    if(!proof.path("namespaceReadable").asBoolean())return "CURRENT_OPERAND_REFERENCE_PROOF_UNAVAILABLE";
    for(JsonNode issue:proof.path("issues"))if("ONTOLOGY_RECORD_REFERENCE_INVALID".equals(issue.path("code").asText()))return "CURRENT_OPERAND_REFERENCE_INVALID";
    return null;
  }

  private static ArrayNode nativeCitationContexts(ObjectNode input,ObjectNode sourceMap) {
    ArrayNode contexts=JSON.arrayNode();
    Map<String,ObjectNode> units=new LinkedHashMap<>();
    for(JsonNode value:input.path("codeUnits")) units.put(value.path("unitRef").asText(),scopedRow(value));
    for(JsonNode value:input.path("records")) {
      ObjectNode record=scopedRow(value);
      String ref=requiredText(record,"recordRef");
      String contextTask=(record.path("nativeRef").isObject() || !nativeReadingContextSelected(sourceMap)
          ?record.at("/nativeRef/taskRef"):record.at("/value/nativeRef/taskRef")).asText();
      if(nativeRecordContextsSelected(sourceMap)&&sourceMap.path("nativeRecordContexts").path(ref).isObject())
        contextTask=sourceMap.path("nativeRecordContexts").path(ref).path("useTaskRef").asText();
      appendNativeCitationContexts(record.path("value"),"",requiredText(record,"recordRef"),
          sourceMap.path("nativeSourceAliases").path(contextTask),units,contexts);
    }
    Map<List<String>,ObjectNode> grouped=new LinkedHashMap<>();
    for(JsonNode value:contexts) {
      ObjectNode row=scopedRow(value);List<String> key=List.of(row.path("recordRef").asText(),row.path("originalSourceRef").asText());
      ObjectNode item=grouped.get(key);
      if(item==null) {item=row.deepCopy();item.remove("fieldPath");item.putArray("fieldPaths");grouped.put(key,item);}
      ((ArrayNode)item.path("fieldPaths")).add(row.path("fieldPath").asText());
    }
    ArrayNode result=JSON.arrayNode();grouped.values().forEach(result::add);return result;
  }

  private static String nativeRepairContextInstructions(String prompt,ObjectNode sourceMap) {
    if(nativeRecordContextsSelected(sourceMap))prompt+=" recordContexts由程序区分已接受类型、冻结范围内候选及原记录上下文；useTaskRef指真实原用途，定义地址保持原样。候选资格和原记录上下文不表示业务结论已接受；仍须依据原文核本次实际后像。";
    if(numberedNativeSources(sourceMap))prompt += " 源码L序号是程序生成的物理行定位标签；startLine/endLine填写相应数字。标签不属于原文，不计入表达式或业务含义。";
    return sourceMap.has("nativeRepairRepresentation") || sourceMap.has("nativeReadingRepresentation")
        ? prompt+" citationContexts仅提供旧sourceRef与已发送代码单元的定位对应，不表示原引文或业务结论已正确；新依据仍须选择允许的unitRef和连续起止行。"
        : prompt;
  }

  private static void appendNativeCitationContexts(JsonNode value,String path,String recordRef,JsonNode aliases,
      Map<String,ObjectNode> units,ArrayNode contexts) {
    if(value.isObject()) {
      if(value.path("sourceRef").isTextual()) {
        String original=value.path("sourceRef").asText(), unitRef=aliases.path(original).asText("");
        ObjectNode unit=units.get(unitRef);
        if(unitRef.isEmpty()) {
          for(ObjectNode candidate:units.values()) if(original.equals(candidate.path("sourceRef").asText())) {
            if(unit!=null) {unit=null;break;} unit=candidate;
          }
        }
        ObjectNode row=contexts.addObject().put("recordRef",recordRef).put("fieldPath",path+"/sourceRef")
            .put("originalSourceRef",original);
        if(unit==null) row.put("status",unitRef.isEmpty()?"SOURCE_ALIAS_NOT_REGISTERED":"SOURCE_UNIT_NOT_PROVIDED");
        else {
          row.put("status","SOURCE_IDENTITY_ONLY");
          for(String field:List.of("unitRef","startLine","endLine")) row.set(field,unit.path(field).deepCopy());
        }
      }
      var fields=value.fields();
      while(fields.hasNext()) {var field=fields.next();appendNativeCitationContexts(field.getValue(),
          path+"/"+field.getKey().replace("~","~0").replace("/","~1"),recordRef,aliases,units,contexts);}
    } else if(value.isArray()) for(int i=0;i<value.size();i++)
      appendNativeCitationContexts(value.get(i),path+"/"+i,recordRef,aliases,units,contexts);
  }

  private static String nativeReviewPrompt(String name) {
    String path = "/prompts/evidence-ontology/native-second-reading/" + name;
    try (InputStream input = OntologyRefinementMaterial.class.getResourceAsStream(path)) {
      if (input == null) throw new IllegalStateException("NATIVE_REVIEW_PROMPT_UNAVAILABLE");
      return new String(input.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException failure) { throw new IllegalStateException("NATIVE_REVIEW_PROMPT_UNREADABLE", failure); }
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
    if(usesIndependentCandidateReading(prepared.sourceMap())) {
      preciseReadingReferences(result,result,usesSourceScopeIndependentReading(prepared.sourceMap())
          ? prepared.input().at("/scope/outputTaskRef").asText():prepared.request().taskId());
      return result.deepCopy();
    }
    if(usesRelationSetRepair(prepared.sourceMap())) {
      if("CORRECT".equals(prepared.sourceMap().at("/scopedReadingTask/stage").asText()))
        for(JsonNode answer:result.path("questionAnswers"))if("PROPOSE".equals(answer.path("outcome").asText())) {
          var target=OntologyRecordCorrectionPolicy.reopenNativeRelationSet(requiredObject(prepared.sourceMap(),"nativeRelationSetPolicy"));
          for(JsonNode row:prepared.input().path("records"))if(target.recordRef().equals(row.path("recordRef").asText()))target.materialize(requiredObject(scopedRow(row),"value"),result,prepared.input());
        }
      return result.deepCopy();
    }
    if (usesProgramMaterialReview(prepared.sourceMap())) {
      for (JsonNode rawQuestion : prepared.input().path("questions")) {
        ObjectNode question = scopedRow(rawQuestion);
        JsonNode answer = result.path("questionAnswers").path(requiredText(question, "questionRef"));
        Set<String> allowed = new HashSet<>(programMaterialChoices(prepared.input(), question));
        Set<String> selected = new HashSet<>();
        for (JsonNode item : answer.path("materialRequests"))
          if (!allowed.contains(item.asText()) || !selected.add(item.asText())) throw invalid("invalid material request selection");
      }
    }
    if (!usesReadOnlyClaimReview(prepared.sourceMap()) && !typedReviewProtocol(prepared)) {
      validateLiveResult(prepared.input(), result);
    }
    if(nativeUseContextSelected(prepared.sourceMap()) && prepared.sourceMap().has("nativeRepairPolicy")
        && "CORRECT".equals(prepared.sourceMap().at("/scopedReadingTask/stage").asText())) {
      boolean proposed=false;for(JsonNode answer:result.path("questionAnswers"))if("PROPOSE".equals(answer.path("outcome").asText()))proposed=true;
      if(proposed) {
        ObjectNode check=prepared.input().deepCopy();check.set("actualProposal",result);
        currentNativeRepairRecord(check,prepared.sourceMap());
      }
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
    if(usesRelationSetRepair(prepared.sourceMap())) {
      ArrayNode issues=JSON.arrayNode();try{parseScopedLive(prepared,CANONICAL.encodeCanonical(proposal));}
      catch(IllegalArgumentException invalid){issues.addObject().put("problem","RELATION_SET_PROPOSAL_INVALID").put("decision","REJECT");}return issues;
    }
    if (!typedReviewProtocol(prepared))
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
        else if ("NATIVE_REPAIR".equals(kind)) {
          if (statement.path("evidence").isEmpty()) problem = "NATIVE_REPAIR_EVIDENCE_MISSING";
          try {
            ObjectNode policy = requiredObject(prepared.sourceMap(), "nativeRepairPolicy"); ObjectNode current = null;
            for (JsonNode row : input.path("records")) if (target.equals(row.path("recordRef").asText())) current = requiredObject(scopedRow(row), "value");
            OntologyRecordCorrectionPolicy.reopenNativeRepair(policy).applyWithSources(current, requiredObject(statement, "changes"), input);
          } catch (IllegalArgumentException denied) { problem = "NATIVE_REPAIR_PERMISSION_OR_PREIMAGE"; }
        }
        else if ("MEMBER_REVIEW".equals(kind)) {
          String disposition = statement.path("disposition").asText();
          if ("KEEP".equals(disposition) && (!"NONE".equals(statement.path("problemCode").asText())
              || !statement.path("field").isNull())) problem = "MEMBER_REVIEW_CONTRADICTION";
          else if (Set.of("KEEP", "ISSUE").contains(disposition) && statement.path("evidence").isEmpty())
            problem = "MEMBER_REVIEW_EVIDENCE_MISSING";
        }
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
    if (Set.of("native-first-reading-review", "issue-guided-native-review")
        .contains(prepared.sourceMap().at("/scopedReadingTask/protocolVersion").asText())) {
      for (JsonNode question : input.path("questions")) {
        String key = question.path("questionRef").asText(); int reviews = 0;
        for (JsonNode item : proposal.path("questionAnswers").path(key).path("items"))
          if ("NEW_STATEMENT".equals(item.path("mode").asText())
              && "MEMBER_REVIEW".equals(item.at("/statement/kind").asText())) reviews++;
        if (reviews != 1) issues.addObject().put("questionRef", key).put("problem", "MEMBER_REVIEW_COUNT_INVALID")
            .put("decision", "REJECT");
      }
    }
    if (prepared.sourceMap().has("nativeTypePolicy")) {
      Map<String, List<String>> definitions = new LinkedHashMap<>(), members = new LinkedHashMap<>();
      ArrayNode atoms = scopedLiveAtoms(proposal); int count = 0;
      for (JsonNode atom : atoms) {
        JsonNode statement = atom.at("/value/statement"); String atomRef = atom.path("atomRef").asText();
        if ("NATIVE_TYPE_DEFINITION".equals(statement.path("kind").asText())) {
          count++; definitions.computeIfAbsent(statement.path("localTypeKey").asText(), ignored -> new ArrayList<>()).add(atomRef);
          for (String field : List.of("name", "identity", "meaning", "scope")) if (statement.path(field).asText().isBlank())
            issues.addObject().put("atomRef", atomRef).put("problem", "NATIVE_TYPE_DEFINITION_INCOMPLETE").put("decision", "REJECT");
        } else if ("NATIVE_TYPE_MEMBER_BINDING".equals(statement.path("kind").asText()))
          members.computeIfAbsent(statement.path("memberRef").asText() + "\n" + statement.path("fieldPath").asText(), ignored -> new ArrayList<>()).add(atomRef);
      }
      int maximum = prepared.sourceMap().at("/nativeTypePolicy/maxTypes").asInt();
      for (List<String> refs : definitions.values()) for (String atom : refs)
        if (refs.size() > 1 || count > maximum) issues.addObject().put("atomRef", atom)
            .put("problem", refs.size() > 1 ? "NATIVE_TYPE_KEY_DUPLICATE" : "NATIVE_TYPE_LIMIT_EXCEEDED").put("decision", "REJECT");
      for (List<String> refs : members.values()) if (refs.size() > 1) for (String atom : refs)
        issues.addObject().put("atomRef", atom).put("problem", "NATIVE_TYPE_MEMBER_AMBIGUOUS").put("decision", "REJECT");
      for (JsonNode atom : atoms) if ("NATIVE_TYPE_MEMBER_BINDING".equals(atom.at("/value/statement/kind").asText())
          && !definitions.containsKey(atom.at("/value/statement/localTypeKey").asText()))
        issues.addObject().put("atomRef", atom.path("atomRef").asText()).put("problem", "NATIVE_TYPE_DEFINITION_REQUIRED").put("decision", "REJECT");
    }
    return issues;
  }

  private static boolean typedReviewProtocol(OntologyRefinementInput.PreparedRead prepared) {
    return Set.of("scoped-live-v2", "native-first-reading-review", "issue-guided-native-review", "issue-guided-native-repair")
        .contains(prepared.sourceMap().at("/scopedReadingTask/protocolVersion").asText());
  }

  /** Report out-of-range review citations without discarding independent atom verdicts. */
  static ObjectNode nativeMemberRecordReviewResults(OntologyRefinementInput.PreparedRead prepared,ObjectNode review) {
    if(!nativeMemberReviewSelected(prepared.sourceMap()) || !"CHECK".equals(prepared.sourceMap().at("/scopedReadingTask/stage").asText()))throw invalid("member whole check contract required");
    if(!com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(prepared.schema()).validate(review).isEmpty())throw invalid("member whole check payload differs");
    ObjectNode result=JSON.objectNode(),currents=nativeMemberCurrentRecords(prepared.input(),prepared.sourceMap()),flat=nativeMemberFlatRecords(prepared.input());
    Map<String,ObjectNode> units=new LinkedHashMap<>();for(JsonNode unit:prepared.input().path("codeUnits"))units.put(unit.path("unitRef").asText(),scopedRow(unit));
    currents.fields().forEachRemaining(entry->{
      String ref=entry.getKey();ObjectNode current=scopedRow(entry.getValue()),whole=requiredObject(requiredObject(review,"recordReviews"),ref);
      JsonNode question=null;for(JsonNode q:prepared.input().path("questions"))if(containsText(q.path("targetRefs"),ref))question=q;
      if(question==null)throw invalid("member whole check question missing");
      ObjectNode row=result.putObject(ref).put("valueSha256",current.path("valueSha256").asText());
      ArrayNode diagnostics=row.putArray("diagnostics"),unresolved=row.putArray("unresolved"),mechanical=JSON.arrayNode();
      String evidenceProblem=nativeMemberEvidenceProblem(prepared,whole.path("evidence"),units,question,ref);
      boolean evidenceValid=evidenceProblem==null;
      if(!evidenceValid)mechanical.addObject().put("fieldPath","/evidence").put("problem",evidenceProblem).put("decision","REJECT");
      boolean accepted=evidenceValid && "ACCEPT".equals(whole.path("decision").asText()) && whole.path("remainingIssues").isEmpty();
      for(JsonNode issue:whole.path("remainingIssues")) {
        if(!evidenceValid || "MISSING_SOURCE".equals(issue.path("problemCode").asText()) || issue.path("fieldPath").asText().isEmpty())unresolved.add(issue.deepCopy());else diagnostics.add(issue.deepCopy());
      }
      ObjectNode mechanicalStates=nativeMemberIssueStates(prepared.input(),prepared.sourceMap(),current);
      for(JsonNode known:nativeMemberKnownIssues(prepared.input(),ref))if(!"RESOLVED".equals(whole.path("knownIssueDispositions").path(known.path("issueRef").asText()).asText())) {
        accepted=false;
        if("OPEN".equals(mechanicalStates.path(known.path("issueRef").asText()).asText())) {
          String path=known.path("fieldPath").asText(),root="";
          for(JsonNode record:prepared.input().path("records"))if(ref.equals(record.path("recordRef").asText()))root=record.at("/value/nativeRef/path").asText();
          if(!root.isEmpty() && path.startsWith(root+"/"))path=path.substring(root.length());
          if(path.isEmpty() || current.path("value").at(path).isMissingNode())throw invalid("native current member mechanical issue location differs");
          diagnostics.addObject().put("fieldPath",path).put("problemCode","REFERENCE").put("problem","The exact current value still fails its authenticated source or namespace predicate")
              .put("author","PROGRAM_SOURCE_VALIDATION").put("issueRef",known.path("issueRef").asText());
        }
      }
      for(String path:nativeClaimPaths(current.path("value"))) {
        JsonNode semantic=whole.path("semanticChecks").path(path);
        String semanticProblem=nativeMemberEvidenceProblem(prepared,semantic.path("evidence"),units,question,ref);
        if(semanticProblem!=null)mechanical.addObject().put("fieldPath",path).put("problem",semanticProblem).put("decision","REJECT");
        if(!"ACCEPT".equals(semantic.path("decision").asText()) || semanticProblem!=null)accepted=false;
      }
      for(JsonNode reference:nativeReferenceComparisons(scopedRow(current.path("value")),flat).path("references")) {
        String problem=!"RESOLVED".equals(reference.path("resolution").asText())?"CURRENT_REFERENCE_CONTEXT_NOT_RESOLVED"
            :nativeOperandReferenceProblem(current,reference,flat,prepared.sourceMap());
        if(problem!=null) {accepted=false;diagnostics.addObject().put("fieldPath",reference.path("fieldPath").asText()).put("problemCode","REFERENCE")
            .put("problem",problem).put("author","PROGRAM_REFERENCE_VALIDATION").set("dependencyRef",reference.path("reference").deepCopy());}
      }
      var limits=current.path("declaredUnknowns").fieldNames();while(limits.hasNext())if(!"RETAIN_AS_LIMIT".equals(whole.path("retainedLimits").path(limits.next()).path("disposition").asText()))accepted=false;
      nativeActualUseReviewIssues(current.path("actualUseReadback"),current,flat,prepared.sourceMap(),ref,mechanical);
      if(!mechanical.isEmpty())accepted=false;row.set("structuralIssues",mechanical);row.put("wholeAccepted",accepted);row.set("recordReview",whole.deepCopy());
    });return result;
  }

  private static String nativeMemberEvidenceProblem(OntologyRefinementInput.PreparedRead prepared,JsonNode evidence,
      Map<String,ObjectNode> units,JsonNode question,String ref) {
    if(evidence.isEmpty())return "EVIDENCE_MISSING";
    try {liveEvidence(evidence,units);}catch(IllegalArgumentException outside){return "EVIDENCE_OUTSIDE_UNIT";}
    return liveSupplementAuthorized(prepared.input(),prepared.sourceMap(),evidence,question.path("questionRef").asText(),ref,question.path("operationRefs"))
        ?null:"SUPPLEMENT_NOT_AUTHORIZED";
  }

  public static ArrayNode scopedLiveV2ReviewIssues(
      OntologyRefinementInput.PreparedRead prepared, ObjectNode review) {
    if(usesRelationSetRepair(prepared.sourceMap())) {
      ArrayNode issues=JSON.arrayNode();
      if(!com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(prepared.schema()).validate(review).isEmpty()) {
        issues.addObject().put("problem","RELATION_SET_CHECK_SCHEMA_INVALID").put("decision","REJECT");return issues;
      }
      boolean boundReview=boundRelationSetEvidenceReview(prepared.sourceMap());
      Set<String> acceptedFacts=new HashSet<>();
      if(boundReview) {
        var target=OntologyRecordCorrectionPolicy.reopenNativeRelationSet(requiredObject(prepared.sourceMap(),"nativeRelationSetPolicy"));
        ObjectNode current=null;
        for(JsonNode row:prepared.input().path("records"))if(target.recordRef().equals(row.path("recordRef").asText()))current=requiredObject(scopedRow(row),"value");
        try {
          if(current==null)throw invalid("relation set current record absent");
          target.materializeReviewed(current,requiredObject(prepared.input(),"actualProposal"),prepared.input(),review);
        } catch(IllegalArgumentException invalid) {
          issues.addObject().put("problem","RELATION_SET_ACCEPTED_SUBGRAPH_INVALID").put("decision","REJECT");
        }
        for(JsonNode atom:prepared.input().path("atoms"))if("ACCEPT".equals(review.path("atomicReviews").path(OntologyRecordCorrectionPolicy.relationSetReviewKey(review,atom)).path("decision").asText())
            && "RELATION_FACT".equals(atom.at("/value/statement/kind").asText()))acceptedFacts.add(atom.at("/value/statement/localKey").asText());
        for(JsonNode unanswered:review.path("unansweredRequirements"))if(!unanswered.isEmpty())
          issues.addObject().put("problem","RELATION_SET_UNANSWERED_REQUIREMENT").put("decision","NEEDS_SOURCE");
      }
      JsonNode whole=review.path("replacementReview");
      if(!"ACCEPT".equals(whole.path("decision").asText())||!whole.path("remainingIssues").isEmpty())issues.addObject().put("problem",whole.path("reason").asText()).put("decision",whole.path("decision").asText());
      review.path("relationReviews").fields().forEachRemaining(e->{if(!boundReview||acceptedFacts.contains(e.getKey()))for(String field:List.of("endpoints","fieldDirection","conditions","evidenceSupport"))if(!Set.of("ACCEPT","NOT_APPLICABLE").contains(e.getValue().path(field).asText()))issues.addObject().put("problem",e.getKey()+":"+field+":"+e.getValue().path("reason").asText()).put("decision","REJECT");});
      review.path("coverageReviews").fields().forEachRemaining(e->{if(!"ACCEPT".equals(e.getValue().path("decision").asText()))issues.addObject().put("problem",e.getKey()+":"+e.getValue().path("reason").asText()).put("decision","REJECT");});
      if(!boundReview)review.path("atomicReviews").fields().forEachRemaining(e->{if("ACCEPT".equals(e.getValue().path("decision").asText())&&e.getValue().path("evidence").isEmpty())issues.addObject().put("atomRef",e.getKey()).put("problem","RELATION_SET_REVIEW_EVIDENCE_MISSING").put("decision","REJECT");});
      return issues;
    }
    if(nativeProgramCitationSelected(prepared.sourceMap()) && prepared.sourceMap().has("nativeRepairPolicy")) {
      ObjectNode wire=requiredObject(prepared.sourceMap(),"nativeRepairPolicy"),before=null;
      for(JsonNode row:prepared.input().path("records"))if(wire.path("recordRef").equals(row.path("recordRef")))
        before=requiredObject(scopedRow(row),"value");
      if(before==null)throw invalid("native program citation current record missing");
      verifyNativeProgramEvidence(review,nativeProgramCitationKeys(wire,before,prepared.input(),false));
    }
    review=nativeReviewForAdoption(prepared,review);
    ArrayNode issues = JSON.arrayNode();
    if (!typedReviewProtocol(prepared)) return issues;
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
      if ("issue-guided-native-repair".equals(prepared.sourceMap().at("/scopedReadingTask/protocolVersion").asText())
          && entry.getValue().path("evidence").isEmpty())
        issues.addObject().put("atomRef", entry.getKey()).put("problem", "NATIVE_REPAIR_CHECK_EVIDENCE_MISSING").put("decision", "REJECT");
      if ("issue-guided-native-review".equals(prepared.sourceMap().at("/scopedReadingTask/protocolVersion").asText())) {
        JsonNode diagnostics = entry.getValue().path("issues");
        JsonNode selected = null;
        for (JsonNode row : prepared.input().path("records")) if (target.equals(row.path("recordRef").asText())) selected = row;
        if (!diagnostics.isEmpty() && entry.getValue().path("evidence").isEmpty())
          issues.addObject().put("atomRef", entry.getKey()).put("problem", "NATIVE_CHECK_DIAGNOSIS_EVIDENCE_MISSING").put("decision", "REJECT");
        if (!diagnostics.isEmpty() && "ACCEPT".equals(entry.getValue().path("decision").asText())
            && "MEMBER_REVIEW".equals(statement.path("kind").asText()) && "KEEP".equals(statement.path("disposition").asText()))
          issues.addObject().put("atomRef", entry.getKey()).put("problem", "NATIVE_CHECK_KEEP_CONTRADICTION").put("decision", "REJECT");
        for (JsonNode diagnosis : diagnostics) {
          String pointer = diagnosis.path("fieldPath").asText(null); boolean valid = selected != null && target.equals(diagnosis.path("targetRef").asText());
          if (valid && pointer != null) {
            try { valid = pointer.startsWith("/") && !selected.at("/value/definition").at(pointer).isMissingNode(); }
            catch (IllegalArgumentException badPointer) { valid = false; }
          } else if (valid) valid = Set.of("DEFINITION_REQUIRED", "MISSING_SOURCE").contains(diagnosis.path("problemCode").asText());
          JsonNode chosen = null;
          for (JsonNode question : prepared.input().path("questions")) if (atom.path("questionRef").equals(question.path("questionRef"))) chosen = question;
          for (JsonNode operation : diagnosis.path("operationRefs")) if (chosen == null || !containsText(chosen.path("operationRefs"), operation.asText())) valid = false;
          if (!valid) issues.addObject().put("atomRef", entry.getKey()).put("problem", "NATIVE_CHECK_DIAGNOSIS_LOCATION_INVALID").put("decision", "REJECT");
        }
      }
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
    if(nativeMemberReviewSelected(prepared.sourceMap()))nativeMemberRecordReviewResults(prepared,review);
    if(nativeUseContextSelected(prepared.sourceMap()) && prepared.sourceMap().has("nativeRepairPolicy")) {
      ObjectNode current=currentNativeRepairRecord(prepared.input(),prepared.sourceMap());
      ObjectNode whole=requiredObject(review,"recordReview");
      boolean valid=current.path("recordRef").equals(whole.path("recordRef")) && current.path("valueSha256").equals(whole.path("valueSha256"));
      try { liveEvidence(whole.path("evidence"),units);valid &= !whole.path("evidence").isEmpty(); }
      catch(IllegalArgumentException invalidEvidence) { valid=false; }
      if(nativeMechanicalRecheckSelected(prepared.sourceMap()))for(var entry:mechanicalReferenceIssueDispositions(prepared.input(),prepared.sourceMap(),current).properties())
        if(!entry.getValue().equals(whole.path("knownIssueDispositions").path(entry.getKey())))
          for(JsonNode atom:prepared.input().path("atoms"))issues.addObject().put("atomRef",atom.path("atomRef").asText()).put("issueRef",entry.getKey())
              .put("problem","MECHANICAL_ISSUE_RECHECK_CONTRADICTION").put("decision","REJECT");
      if(nativeMechanicalRecheckSelected(prepared.sourceMap()))for(var entry:mechanicalSummaryIssueDispositions(prepared.input(),prepared.sourceMap(),current).properties())
        if(!entry.getValue().equals(whole.path("knownIssueDispositions").path(entry.getKey())))
          for(JsonNode atom:prepared.input().path("atoms"))issues.addObject().put("atomRef",atom.path("atomRef").asText()).put("issueRef",entry.getKey())
              .put("problem","MECHANICAL_SUMMARY_RECHECK_CONTRADICTION").put("decision","REJECT");
      if(nativeCitationGrounded(prepared.sourceMap()))for(var entry:mechanicalCitationIssueDispositions(prepared.input(),prepared.sourceMap(),current).properties())
        if(!entry.getValue().equals(whole.path("knownIssueDispositions").path(entry.getKey())))
          for(JsonNode atom:prepared.input().path("atoms"))issues.addObject().put("atomRef",atom.path("atomRef").asText()).put("issueRef",entry.getKey())
              .put("problem","MECHANICAL_CITATION_RECHECK_CONTRADICTION").put("decision","REJECT");
      for(JsonNode known:prepared.input().path("knownIssues"))
        valid &= "RESOLVED".equals(whole.path("knownIssueDispositions").path(known.path("issueRef").asText()).asText());
      boolean accepted=valid && "ACCEPT".equals(whole.path("decision").asText()) && whole.path("remainingIssues").isArray() && whole.path("remainingIssues").isEmpty();
      if(nativeCitationGrounded(prepared.sourceMap()) && "REJECT".equals(whole.path("decision").asText()) && whole.path("remainingIssues").isEmpty())
        for(JsonNode atom:prepared.input().path("atoms"))issues.addObject().put("atomRef",atom.path("atomRef").asText())
            .put("problem","WHOLE_RECORD_UNLOCATED_REJECTION").put("decision","REJECT");
      if(nativeClaimChecks(prepared.sourceMap())) {
        for(JsonNode atom:prepared.input().path("atoms")) {
          boolean actualUse=nativeActualUseSelected(prepared.sourceMap());
          JsonNode directReferences=actualUse?nativeReferenceComparisons(scopedRow(current.path("value")),prepared.input()).path("references"):current.at("/referenceComparisons/references");
          for(JsonNode reference:directReferences) {
            String problem=!"RESOLVED".equals(reference.path("resolution").asText())?"CURRENT_REFERENCE_CONTEXT_NOT_RESOLVED"
                :nativeOperandReferenceProblem(current,reference,prepared.input(),prepared.sourceMap());
            if(problem!=null) {
              ObjectNode issue=issues.addObject().put("atomRef",atom.path("atomRef").asText()).put("targetRef",current.path("recordRef").asText())
                  .put("fieldPath",reference.path("fieldPath").asText()).put("problem",problem).put("decision","REJECT");
              if(actualUse)issue.set("dependencyRef",reference.path("reference").deepCopy());
            }
          }
          if(actualUse)nativeActualUseReviewIssues(current.path("actualUseReadback"),current,prepared.input(),prepared.sourceMap(),atom.path("atomRef").asText(),issues);
          for(String path:nativeClaimPaths(current.path("value"))) {
            JsonNode semantic=review.path("semanticChecks").path(path);boolean supported="ACCEPT".equals(semantic.path("decision").asText());
            try{liveEvidence(semantic.path("evidence"),units);supported &= !semantic.path("evidence").isEmpty();}catch(IllegalArgumentException invalidEvidence){supported=false;}
            supported &= liveSupplementAuthorized(prepared.input(),prepared.sourceMap(),semantic.path("evidence"),
                atom.path("questionRef").asText(),current.path("recordRef").asText(),atom.at("/value/statement/operationRefs"));
            if(!supported)issues.addObject().put("atomRef",atom.path("atomRef").asText()).put("targetRef",current.path("recordRef").asText())
                .put("fieldPath",path).put("problem","SEMANTIC_CLAIM_NOT_ACCEPTED").put("decision","REJECT");
          }
          var limits=current.path("declaredUnknowns").fieldNames();while(limits.hasNext()) {
            String path=limits.next();
            if(!"RETAIN_AS_LIMIT".equals(review.path("retainedLimits").path(path).path("disposition").asText()))
              issues.addObject().put("atomRef",atom.path("atomRef").asText()).put("targetRef",current.path("recordRef").asText())
                  .put("fieldPath",path).put("problem","DECLARED_LIMIT_BLOCKS_CLAIM").put("decision","REJECT");
          }
        }
      }
      for(JsonNode atom:prepared.input().path("atoms")) {
        for(JsonNode known:prepared.input().path("knownIssues"))if(!"RESOLVED".equals(whole.path("knownIssueDispositions").path(known.path("issueRef").asText()).asText())) {
          String path=known.path("fieldPath").asText(),root=prepared.sourceMap().at("/nativeRepairPolicy/recordPath").asText();
          if(path.startsWith(root+"/"))path=path.substring(root.length());
          issues.addObject().put("atomRef",atom.path("atomRef").asText()).put("targetRef",current.path("recordRef").asText())
              .put("fieldPath",path).put("issueRef",known.path("issueRef").asText()).put("problemCode",known.path("code").asText())
              .put("problem","KNOWN_RECORD_ISSUE_OPEN").put("decision","REJECT");
        }
        boolean authorized=liveSupplementAuthorized(prepared.input(),prepared.sourceMap(),whole.path("evidence"),
            atom.path("questionRef").asText(),current.path("recordRef").asText(),atom.at("/value/statement/operationRefs"));
        if(!accepted || !authorized)issues.addObject().put("atomRef",atom.path("atomRef").asText()).put("problem","WHOLE_RECORD_NOT_ACCEPTED").put("decision","REJECT");
        for(JsonNode remaining:whole.path("remainingIssues")) {
          String pointer=remaining.path("fieldPath").asText();boolean located=pointer.isEmpty();
          try { located |= pointer.startsWith("/") && !current.path("value").at(pointer).isMissingNode(); }catch(IllegalArgumentException badPointer){located=false;}
          issues.addObject().put("atomRef",atom.path("atomRef").asText()).put("targetRef",current.path("recordRef").asText())
              .put("fieldPath",pointer).put("problem",located?remaining.path("problem").asText():"WHOLE_RECORD_ISSUE_LOCATION_INVALID")
              .put("problemCode",remaining.path("problemCode").asText()).put("decision","REJECT");
        }
      }
    }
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
  private static void shareRepeatedStringEnums(ObjectNode schema) { shareRepeatedStringEnums(schema,false); }

  private static void shareRepeatedStringEnums(ObjectNode schema,boolean preserveDefinitions) {
    Map<String, Integer> counts = new LinkedHashMap<>();
    Map<String, ObjectNode> values = new LinkedHashMap<>();
    collectStringEnums(schema, counts, values);
    List<String> repeated = new ArrayList<>();
    counts.forEach((key, count) -> { if (count > 1) repeated.add(key); });
    Collections.sort(repeated);
    if (repeated.isEmpty()) return;
    Map<String, String> names = new LinkedHashMap<>();
    ObjectNode definitions = preserveDefinitions && schema.has("$defs")?requiredObject(schema,"$defs"):JSON.objectNode();
    ObjectNode additions=JSON.objectNode();int candidate=1;
    for (int index = 0; index < repeated.size(); index++) {
      String key = repeated.get(index), name;
      do {name=preserveDefinitions?"sharedStringChoice"+candidate++:"e"+(index+1);}while(preserveDefinitions && definitions.has(name));
      names.put(key, name);additions.set(name, values.get(key).deepCopy());
    }
    replaceStringEnums(schema, names);
    additions.fields().forEachRemaining(entry->definitions.set(entry.getKey(),entry.getValue()));
    schema.set("$defs", definitions);
  }

  private static void requireLocalSchemaReferences(ObjectNode root,JsonNode node) {
    if(node.isObject()) {
      if(node.has("$ref")) {String ref=node.path("$ref").asText();
        if(!ref.startsWith("#/") || root.at(ref.substring(1)).isMissingNode())throw invalid("native output schema has an unresolved reference");}
      node.elements().forEachRemaining(child->requireLocalSchemaReferences(root,child));
    } else if(node.isArray())node.forEach(child->requireLocalSchemaReferences(root,child));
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
