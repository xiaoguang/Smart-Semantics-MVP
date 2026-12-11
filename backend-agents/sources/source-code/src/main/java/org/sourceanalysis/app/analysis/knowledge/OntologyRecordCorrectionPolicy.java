package org.sourceanalysis.app.analysis.knowledge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Closed private policy for finite, record-local correction recipes. */
public final class OntologyRecordCorrectionPolicy {
  public static final String VERSION = "ontology-record-correction-policy-v1";
  public static final String VERSION_V2 = "ontology-record-correction-policy-v2";
  public static final String VERSION_V3 = "ontology-record-correction-policy-v3";
  public static final String VERSION_V5 = "ontology-record-correction-policy-v5";
  static final String NATIVE_EXPRESSION_WITH_KNOWN_ISSUES =
      "ontology-native-record-repair-with-expression-and-known-issues";
  static final String NATIVE_LOCAL_CALL_STATE =
      "ontology-native-record-repair-with-local-call-state";
  static final String NATIVE_LOCAL_CALL_STATE_WITH_SOURCE_OPERAND =
      "ontology-native-record-repair-with-local-call-state-and-source-operand";
  static final List<String> LOCAL_CALL_STATES =
      List.of("NOT_APPLICABLE", "CANDIDATE", "UNRESOLVED");
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final Set<String> TARGET_FIELDS =
      Set.of(
          "stableIdentity",
          "originalTaskKey",
          "category",
          "recordKey",
          "recordPath",
          "originalPreimageSha256",
          "lockedFields",
          "allowedPatchFields",
          "recipes",
          "historicalAttempts");
  private static final Set<String> RECIPE_FIELDS =
      Set.of(
          "round",
          "taskTemplate",
          "actualInput",
          "sourceMap",
          "requiredSourceBlocks",
          "namedErrors");
  private static final Set<String> TARGET_FIELDS_V3 =
      Set.of("stableIdentity", "originalTaskKey", "category", "recordKey", "recordPath",
          "originalPreimageSha256", "lockedFields", "allowedPatchFields", "recipes",
          "historicalAttempts", "originalBuildReceipt");
  private static final Set<String> ORIGINAL_BUILD_RECEIPT_FIELDS =
      Set.of("priorV5Checkpoint", "priorRunId", "taskKey", "startedSha256",
          "inputFingerprint", "outcomeSha256", "rawSha256");
  private static final Set<String> HISTORY_FIELDS =
      Set.of("priorRunId", "taskKey", "inputFingerprint", "outcomeSha256", "rawSha256");
  private static final Set<String> RECORD_KINDS =
      Set.of("objects", "links", "actions", "rules", "measures", "metrics", "dimensions", "effects", "processes");
  private static final Set<String> PATCH_FIELDS =
      Set.of("name", "meaning", "identity", "properties", "relationships", "owners", "conditions", "actions", "results", "formula", "businessUnit");

  private final String sourceBasisKey;
  private final String schemaVersion;
  private final List<Target> targets;
  private ObjectNode protectedV4Wire;

  private OntologyRecordCorrectionPolicy(
      String schemaVersion, String sourceBasisKey, List<Target> targets) {
    this.schemaVersion = schemaVersion;
    this.sourceBasisKey = requireText(sourceBasisKey, "source basis key");
    this.targets = List.copyOf(targets);
    if (this.targets.isEmpty()) throw invalid();
  }

  /** Finite permissions only. A parsed policy is not a Reader-issued source certificate. */
  public static final class NativeRepairTarget {
    private final ObjectNode wire;
    private final List<String> allowed;
    private final List<String> locked;
    private final java.util.Map<String, ObjectNode> endpoints;

    private NativeRepairTarget(ObjectNode wire, List<String> allowed, List<String> locked,
        java.util.Map<String, ObjectNode> endpoints) {
      this.wire = wire.deepCopy(); this.allowed = List.copyOf(allowed); this.locked = List.copyOf(locked);
      this.endpoints = java.util.Map.copyOf(endpoints);
    }

    public ObjectNode toJson() { return wire.deepCopy(); }

    /** Literal locations only, in already-authorized units. No business identity or support decision. */
    com.fasterxml.jackson.databind.node.ArrayNode quoteLocations(ObjectNode current,String path,ObjectNode sources) {
      if(current==null || !sha256(CANONICAL.encodeCanonical(current).copyToByteArray()).equals(text(wire,"currentPreimageSha256")))
        throw new IllegalArgumentException("NATIVE_REPAIR_CURRENT_PREIMAGE_DRIFT");
      if(!allowed.contains(path) || !path.matches(".*/evidence/[0-9]+") || !current.at(path).isObject())throw invalid();
      String quote=current.at(path).path("quote").asText();var result=JsonNodeFactory.instance.arrayNode();
      if(quote.isBlank())return result;
      Set<String> seen=new HashSet<>();
      for(JsonNode unit:wire.path("citationUnits")) {
        int first=unit.path("startLine").asInt(),last=unit.path("endLine").asInt();
        ObjectNode selection=JsonNodeFactory.instance.objectNode().put("unitRef",text((ObjectNode)unit,"unitRef")).put("startLine",first).put("endLine",last);
        String body=citation(selection,sources).path("quote").asText();
        for(boolean normalized:List.of(false,true)) {
          String haystack=normalized?body.replace("\r\n","\n"):body,needle=normalized?quote.replace("\r\n","\n"):quote;
          int at=haystack.indexOf(needle);
          while(at>=0) {
            int start=first,end;for(int i=0;i<at;i++)if(haystack.charAt(i)=='\n')start++;
            end=start;for(int i=0;i<needle.length();i++)if(needle.charAt(i)=='\n')end++;
            if(end<=last && seen.add(text((ObjectNode)unit,"unitRef")+":"+start+":"+end))result.addObject().put("unitRef",text((ObjectNode)unit,"unitRef"))
                .put("startLine",start).put("endLine",end).put("unitStartLine",first).put("unitEndLine",last);
            at=haystack.indexOf(needle,at+1);
          }
        }
      }
      return result;
    }

    /** Applies only the named leaves to a bounded record, never a publication or an ancestor tree. */
    public ObjectNode apply(ObjectNode current, ObjectNode changes) {
      return applyWithSources(current, changes, null);
    }

    public ObjectNode applyWithSources(ObjectNode current, ObjectNode changes, ObjectNode sources) {
      if (current == null || changes == null || changes.isEmpty()
          || !sha256(CANONICAL.encodeCanonical(current).copyToByteArray()).equals(text(wire, "currentPreimageSha256")))
        throw new IllegalArgumentException("NATIVE_REPAIR_CURRENT_PREIMAGE_DRIFT");
      ObjectNode after = current.deepCopy();
      if (nativeLocalCallStateRepair(wire)
          && (!"KNOWN".equals(current.at("/family/state").asText())
              || !"UI_CURRENT".equals(current.at("/family/value").asText())
              || !current.path("callState").isTextual()
              || !Set.of("CONFIRMED_DIRECT", "CONFIRMED_INDIRECT")
                  .contains(current.path("callState").asText())))
        throw new IllegalArgumentException("NATIVE_REPAIR_LOCAL_CALL_STATE_PREIMAGE_INVALID");
      var fields = changes.fields();
      while (fields.hasNext()) {
        var change = fields.next(); String path = change.getKey(); JsonNode replacement = change.getValue();
        if (!allowed.contains(path)) throw new IllegalArgumentException("NATIVE_REPAIR_FIELD_NOT_ALLOWED");
        if (nativeLocalCallStateRepair(wire) && "/callState".equals(path)) {
          if (!replacement.isTextual() || !LOCAL_CALL_STATES.contains(replacement.asText()))
            throw new IllegalArgumentException("NATIVE_REPAIR_LOCAL_CALL_STATE_INVALID");
        } else if (sourceDirectionRepair(wire) && "/direction".equals(path)) {
          if (!replacement.isTextual()
              || !Set.of("FIRST_TO_SECOND", "SECOND_TO_FIRST").contains(replacement.asText()))
            throw new IllegalArgumentException("NATIVE_REPAIR_DIRECTION_INVALID");
          OntologyNativeReadingHandoff.projectSourceDirectionEndpoints(object(wire, "sourceDirectionContext"), current);
        } else if (Set.of("/fromEntityRef", "/toEntityRef").contains(path)) {
          if (!replacement.isTextual() || !endpoints.containsKey(replacement.asText()) || !current.at(path).isObject())
            throw new IllegalArgumentException("NATIVE_REPAIR_ENDPOINT_OUTSIDE_MENU");
          replacement = endpoints.get(replacement.asText()).deepCopy();
        } else if (nativeOperandPath(text(wire, "category"), path, false) && wire.has("sourceOperandPaths")) {
          if (nativeExpressionOperandRepair(wire))
            nativeOperandSlot(text(wire, "category"), current, path);
          if(!current.at(path).isObject() || !"MEASURE".equals(current.at(path+"/kind").asText()) || !replacement.isObject())
            throw new IllegalArgumentException("NATIVE_REPAIR_SOURCE_OPERAND_INVALID");
          ObjectNode choice=(ObjectNode)replacement;
          if("MEASURE".equals(choice.path("kind").asText())) {
            requireFields(choice,Set.of("kind","recordRef"));JsonNode ref=null;
            for(JsonNode candidate:wire.path("operandCandidates"))if(path.equals(candidate.path("fieldPath").asText())
                && text(choice,"recordRef").equals(candidate.path("recordRef").asText()))ref=candidate.path("nativeRef");
            if(ref==null)throw new IllegalArgumentException("NATIVE_REPAIR_OPERAND_OUTSIDE_MENU");
            if(nativeExpressionOperandRepair(wire)
                && text(wire,"originalTaskKey").equals(ref.path("taskRef").asText())
                && text(wire,"category").equals(ref.path("category").asText())
                && text(wire,"recordPath").equals(ref.path("path").asText()))
              throw new IllegalArgumentException("NATIVE_REPAIR_SELF_REFERENCE");
            ObjectNode operand=JsonNodeFactory.instance.objectNode().put("kind","MEASURE");operand.set("ref",ref.deepCopy());replacement=operand;
          } else {
            requireFields(choice,Set.of("kind","expression","unitRef","startLine","endLine"));
            if(!"SOURCE_EXPRESSION".equals(text(choice,"kind")))throw new IllegalArgumentException("NATIVE_REPAIR_SOURCE_OPERAND_INVALID");
            ObjectNode locator=choice.deepCopy();locator.remove(List.of("kind","expression"));
            String expression=strictText(choice,"expression");ObjectNode source=citation(locator,sources);
            if(expression.length()>512 || !source.path("quote").asText().contains(expression))throw new IllegalArgumentException("NATIVE_REPAIR_OPERAND_NOT_IN_SOURCE");
            String expressionField=Set.of("ontology-native-record-repair-with-source-expressions",NATIVE_EXPRESSION_WITH_KNOWN_ISSUES,
                NATIVE_LOCAL_CALL_STATE_WITH_SOURCE_OPERAND)
                .contains(wire.path("schemaVersion").asText())?"expression":"value";
            replacement=JsonNodeFactory.instance.objectNode().put("kind","LITERAL").put(expressionField,expression);
          }
        } else if (path.matches("/formula/operands/[0-9]+/ref")) {
          JsonNode selected=null;
          for(JsonNode candidate:wire.path("operandCandidates"))
            if(path.equals(candidate.path("fieldPath").asText()) && replacement.isTextual()
                && replacement.asText().equals(candidate.path("recordRef").asText()))selected=candidate.path("nativeRef");
          String parent=path.substring(0,path.length()-4);
          if(selected==null || !current.at(path).isObject() || !"MEASURE".equals(current.at(parent+"/kind").asText()))
            throw new IllegalArgumentException("NATIVE_REPAIR_OPERAND_OUTSIDE_MENU");
          replacement=selected;
        } else if (path.matches(".*/evidence/[0-9]+")) {
          if (!replacement.isObject() || !current.at(path).isObject()) throw new IllegalArgumentException("NATIVE_REPAIR_CITATION_SLOT_INVALID");
          replacement = citation((ObjectNode) replacement, sources);
        } else if (nativeSummaryRepair(wire)
            && Set.of("/valueSummary/state","/valueSummary/gaps").contains(path)) {
          if(path.endsWith("/state")) {
            if(!replacement.isTextual() || !Set.of("COMPLETE","PARTIAL","UNRESOLVED").contains(replacement.asText()))
              throw new IllegalArgumentException("NATIVE_REPAIR_SUMMARY_STATE_INVALID");
          } else {
            if(!replacement.isArray() || !current.at(path).isArray())throw new IllegalArgumentException("NATIVE_REPAIR_SUMMARY_GAPS_INVALID");
            for(JsonNode gap:replacement)if(!gap.isTextual() || gap.asText().isBlank())throw new IllegalArgumentException("NATIVE_REPAIR_SUMMARY_GAPS_INVALID");
          }
        } else if (!replacement.isTextual() || !current.at(path).isTextual()) {
          throw new IllegalArgumentException("NATIVE_REPAIR_LEAF_TYPE_INVALID");
        }
        com.fasterxml.jackson.core.JsonPointer pointer = com.fasterxml.jackson.core.JsonPointer.compile(path);
        JsonNode parent = after.at(pointer.head()); String leaf = pointer.last().getMatchingProperty();
        if (parent instanceof ObjectNode object && object.has(leaf)) object.set(leaf, replacement.deepCopy());
        else if (parent instanceof ArrayNode array && pointer.last().mayMatchElement()
            && pointer.last().getMatchingIndex() >= 0 && pointer.last().getMatchingIndex() < array.size())
          array.set(pointer.last().getMatchingIndex(), replacement.deepCopy());
        else throw new IllegalArgumentException("NATIVE_REPAIR_TARGET_MISSING");
      }
      for (String path : locked)
        if (!current.at(path).equals(after.at(path))) throw new IllegalArgumentException("NATIVE_REPAIR_LOCKED_FIELD_CHANGED");
      return after;
    }

    private ObjectNode citation(ObjectNode locator, ObjectNode sources) {
      requireFields(locator, Set.of("unitRef", "startLine", "endLine"));
      if (sources == null || !locator.path("startLine").isIntegralNumber() || !locator.path("startLine").canConvertToInt()
          || !locator.path("endLine").isIntegralNumber() || !locator.path("endLine").canConvertToInt())
        throw new IllegalArgumentException("NATIVE_REPAIR_CITATION_SOURCE_REQUIRED");
      ObjectNode declared = null, actual = null; String unit = text(locator, "unitRef");
      for (JsonNode row : wire.path("citationUnits")) if (unit.equals(row.path("unitRef").asText())) declared = (ObjectNode) row;
      for (JsonNode row : sources.path("codeUnits")) if (unit.equals(row.path("unitRef").asText())) {
        if (actual != null || !(row instanceof ObjectNode value)) throw invalid(); actual = value;
      }
      if (declared == null || actual == null) throw new IllegalArgumentException("NATIVE_REPAIR_CITATION_OUTSIDE_MENU");
      for (String field : List.of("sourceRef", "startLine", "endLine")) if (!declared.path(field).equals(actual.path(field)))
        throw new IllegalArgumentException("NATIVE_REPAIR_CITATION_UNIT_DRIFT");
      String body = null;
      for (JsonNode row : sources.path("sourceUnits")) if (text(declared, "sourceRef").equals(row.path("sourceRef").asText())) {
        if (body != null || !row.path("text").isTextual()) throw invalid(); body = row.path("text").asText();
      }
      if (body == null || !sha256(body.getBytes(StandardCharsets.UTF_8)).equals(text(declared, "bodySha256")))
        throw new IllegalArgumentException("NATIVE_REPAIR_CITATION_BODY_DRIFT");
      int first = locator.path("startLine").intValue(), last = locator.path("endLine").intValue(); String[] lines = body.split("\n", -1);
      if (first < declared.path("startLine").intValue() || last > declared.path("endLine").intValue()
          || last < first || first < 1 || last > lines.length) throw new IllegalArgumentException("NATIVE_REPAIR_CITATION_RANGE_INVALID");
      String quote = String.join("\n", java.util.Arrays.copyOfRange(lines, first - 1, last));
      if (quote.isBlank()) throw new IllegalArgumentException("NATIVE_REPAIR_CITATION_EMPTY");
      return JsonNodeFactory.instance.objectNode().put("sourceRef", text(declared, "sourceRef"))
          .put("quote", quote)
          .put("contextBefore", "").put("contextAfter", "");
    }
  }

  /** Finite set permissions; parsing this object is not a source or semantic certificate. */
  public static final class NativeRelationSetTarget {
    private final ObjectNode wire;
    private final NativeRepairTarget base;
    private NativeRelationSetTarget(ObjectNode wire, NativeRepairTarget base) {this.wire=wire.deepCopy();this.base=base;}
    public ObjectNode toJson(){return wire.deepCopy();}
    public ObjectNode basePolicy(){return object(wire,"baseRepairPolicy").deepCopy();}
    public String recordRef(){return text(base.wire,"recordRef");}
    public String stableIdentity(){return text(base.wire,"stableIdentity");}
    public boolean programLocatedUnits(){return Set.of("ontology-native-relation-set-policy-with-program-located-units","ontology-native-relation-set-policy-with-shared-source-quotes").contains(wire.path("schemaVersion").asText());}
    public boolean sharesSourceQuotes(){return "ontology-native-relation-set-policy-with-shared-source-quotes".equals(wire.path("schemaVersion").asText());}

    /** Literal navigation inside one frozen source alias; never a semantic or whole-object acceptance. */
    public ArrayNode locateContextQuote(String unitRef,String quote,ObjectNode sources) {
      JsonNode selected=null;for(JsonNode unit:base.wire.path("citationUnits"))if(unitRef.equals(unit.path("unitRef").asText())) {
        if(selected!=null)throw invalid();selected=unit;
      }
      if(selected==null)throw new IllegalArgumentException("RELATION_SET_CONTEXT_SOURCE_OUTSIDE_MENU");
      ObjectNode range=JsonNodeFactory.instance.objectNode().put("unitRef",unitRef).put("startLine",selected.path("startLine").asInt()).put("endLine",selected.path("endLine").asInt());
      ObjectNode full=base.citation(range,sources);ArrayNode found=JsonNodeFactory.instance.arrayNode();
      if(quote==null||quote.isBlank())return found;
      String body=full.path("quote").asText().replace("\r\n","\n"),needle=quote.replace("\r\n","\n");
      for(int at=body.indexOf(needle);at>=0;at=body.indexOf(needle,at+1)) {
        int first=range.path("startLine").asInt();for(int i=0;i<at;i++)if(body.charAt(i)=='\n')first++;
        int last=first;for(int i=0;i<needle.length();i++)if(needle.charAt(i)=='\n')last++;
        if(last<=range.path("endLine").asInt())found.addObject().put("unitRef",unitRef).put("sourceRef",full.path("sourceRef").asText())
            .put("startLine",first).put("endLine",last).put("semanticAcceptance","NOT_ESTABLISHED_BY_LOCATION");
      }
      return found;
    }

    /** One bounded index and one digest per provided body, not repeated whole-material copies. */
    public void verifyMaterialSources(ObjectNode material) {
      java.util.Map<String,JsonNode> units=new java.util.HashMap<>(),bodies=new java.util.HashMap<>();
      java.util.Map<String,String> digests=new java.util.HashMap<>();java.util.Map<String,Integer> lines=new java.util.HashMap<>();
      for(JsonNode source:material.path("sourceUnits"))if(bodies.putIfAbsent(source.path("sourceRef").asText(),source)!=null)throw invalid();
      for(JsonNode unit:material.path("codeUnits"))if(units.putIfAbsent(unit.path("unitRef").asText(),unit)!=null)throw invalid();
      for(JsonNode declared:base.wire.path("citationUnits")) {
        JsonNode unit=units.get(declared.path("unitRef").asText());String ref=declared.path("sourceRef").asText();JsonNode body=bodies.get(ref);
        if(unit==null||body==null||!body.path("text").isTextual()||!unit.path("sourceRef").equals(declared.path("sourceRef"))||!unit.path("startLine").equals(declared.path("startLine"))||!unit.path("endLine").equals(declared.path("endLine")))throw new IllegalArgumentException("RELATION_SET_SOURCE_UNIT_DRIFT");
        String actual=digests.computeIfAbsent(ref,k->sha256(body.path("text").asText().getBytes(StandardCharsets.UTF_8)));
        int count=lines.computeIfAbsent(ref,k->{String s=body.path("text").asText();int n=1;for(int i=0;i<s.length();i++)if(s.charAt(i)=='\n')n++;return n;});
        if(!actual.equals(declared.path("bodySha256").asText())||declared.path("startLine").asInt()<1||declared.path("endLine").asInt()>count)throw new IllegalArgumentException("RELATION_SET_SOURCE_BODY_DRIFT");
      }
    }

    /** Source locations come from the original frozen menu; no file is selected by name. */
    public ObjectNode materialize(ObjectNode current,ObjectNode proposal,ObjectNode sources) {
      if(!sha256(CANONICAL.encodeCanonical(current).copyToByteArray()).equals(text(base.wire,"currentPreimageSha256")))
        throw new IllegalArgumentException("RELATION_SET_PREIMAGE_DRIFT");
      if(!wire.path("inboundReferences").isEmpty())throw new IllegalArgumentException("RELATION_SET_INBOUND_AUTHORITY_REQUIRED");
      ObjectNode answers=object(proposal,"questionAnswers");if(answers.size()!=1)throw invalid();
      ObjectNode answer=(ObjectNode)answers.elements().next();if(!"PROPOSE".equals(answer.path("outcome").asText()))throw invalid();
      ObjectNode result=JsonNodeFactory.instance.objectNode().put("schemaVersion","ontology-current-relation-set")
          .put("originalRecordRef",recordRef()).put("beforeSha256",text(base.wire,"currentPreimageSha256"));
      result.set("originalValue",current.deepCopy());
      ObjectNode retained=result.putObject("retainedOriginalFacets");
      for(String field:List.of("optional","cardinality"))if(current.has(field))retained.set(field,current.path(field).deepCopy());
      result.put("retainedOriginalFacetDisposition","NOT_TRANSFERRED_TO_NEW_RELATIONS");
      ArrayNode relations=result.putArray("relations"), facets=result.putArray("facets"),reused=result.putArray("reusedRelations");
      ObjectNode pool=result.putObject("evidencePool");
      java.util.Map<String,ObjectNode> facts=new java.util.LinkedHashMap<>();Set<String> keys=new HashSet<>();
      String proposalSha=sha256(CANONICAL.encodeCanonical(proposal).copyToByteArray());
      for(JsonNode atom:OntologyRefinementMaterial.scopedLiveAtoms(proposal)) {
        ObjectNode item=object((ObjectNode)atom,"value");
        if("REUSE_EXISTING".equals(item.path("mode").asText())) {
          String ref=text(item,"existingItemRef");ObjectNode snapshot=null;
          for(JsonNode saved:wire.path("acceptedItems"))if(ref.equals(saved.path("itemRef").asText())) {if(snapshot!=null)throw invalid();snapshot=(ObjectNode)saved;}
          if(snapshot==null||!keys.add(ref))throw new IllegalArgumentException("RELATION_SET_REUSE_OUTSIDE_AUTHORITY");
          reused.add(snapshot.deepCopy());continue;
        }
        ObjectNode statement=object(item,"statement");if(!recordRef().equals(statement.path("targetRef").asText()))throw invalid();
        if(!Set.of("RELATION_FACT","RELATION_FACET").contains(statement.path("kind").asText()))throw invalid();
        String key=text(statement,"localKey");if(!key.matches("[A-Za-z][A-Za-z0-9_-]{0,31}")||!keys.add(key))throw new IllegalArgumentException("RELATION_SET_LOCAL_KEY_INVALID");
        if(!"RELATION_FACT".equals(statement.path("kind").asText()))continue;
        ObjectNode from=base.endpoints.get(statement.path("fromRef").asText()),to=base.endpoints.get(statement.path("toRef").asText());
        if(from==null||to==null)throw new IllegalArgumentException("RELATION_SET_ENDPOINT_OUTSIDE_MENU");
        if(statement.path("scopeRefs").isEmpty())throw invalid();
        for(JsonNode scope:statement.path("scopeRefs"))if(!contains(wire.path("scopeRefs"),scope.asText()))throw invalid();
        String id="derived-relation:"+sha256(CANONICAL.encodeCanonical(atom.path("atomRef")).copyToByteArray());
        ObjectNode row=relations.addObject().put("recordRef",id).put("localKey",key).put("proposalAtomRef",atom.path("atomRef").asText());
        String owner=sha256(CANONICAL.encodeCanonical(JsonNodeFactory.instance.arrayNode().add(stableIdentity()).add(proposalSha)).copyToByteArray());
        row.putObject("definitionRef").put("taskRef","derived-relation-definitions:"+owner).put("category","relations").put("path","/relations/"+key);
        ObjectNode definition=row.putObject("definition").put("schemaVersion","ontology-reviewed-derived-relation-definition");
        for(String field:List.of("businessName","meaning","relationKind","scope","mechanism","nature","limitations","scopeRefs"))definition.set(field,statement.path(field).deepCopy());
        for(String field:List.of("businessName","meaning","scope","mechanism","nature"))if(!definition.path(field).isTextual()||definition.path(field).asText().isBlank())throw invalid();
        definition.put("fromRef",statement.path("fromRef").asText()).put("toRef",statement.path("toRef").asText());
        definition.set("fromEntityRef",from.deepCopy());definition.set("toEntityRef",to.deepCopy());
        definition.set("evidence",evidence(statement.path("evidence"),sources,pool,true));
        ObjectNode carrier=object(statement,"carrier").deepCopy();
        boolean known="KNOWN".equals(carrier.path("state").asText());
        if(known&&(carrier.path("expression").asText().isBlank()||carrier.path("scopeExpression").asText().isBlank())
            ||!known&&(!"UNKNOWN".equals(carrier.path("state").asText())||carrier.path("reason").asText().isBlank()))throw invalid();
        carrier.set("evidence",evidence(carrier.path("evidence"),sources,pool,known));definition.set("carrier",carrier);
        definition.putObject("facetReviewStates").put("cardinality","NOT_REVIEWED_FOR_THIS_RELATION").put("optional","NOT_REVIEWED_FOR_THIS_RELATION");
        for(String field:List.of("connections","constraints","conditions","actions","results","jointFacetRefs"))definition.putArray(field);
        facts.put(key,row);
      }
      if(relations.isEmpty()&&reused.isEmpty())throw new IllegalArgumentException("RELATION_SET_NO_RELATIONS");
      for(JsonNode atom:OntologyRefinementMaterial.scopedLiveAtoms(proposal)) {
        JsonNode raw=atom.at("/value/statement");if(!"RELATION_FACET".equals(raw.path("kind").asText()))continue;
        ObjectNode statement=(ObjectNode)raw;String facet=text(statement,"facet"),scopeKind=text(statement,"scopeKind");
        if(!Set.of("CONNECTION","CONSTRAINT","CONDITION","ACTION","RESULT").contains(facet))throw invalid();
        Set<String> owners=new java.util.LinkedHashSet<>();for(JsonNode key:statement.path("ownerKeys"))if(!owners.add(key.asText())||!facts.containsKey(key.asText()))throw new IllegalArgumentException("RELATION_SET_FACET_OWNER_INVALID");
        if(owners.isEmpty()||"PER_RELATION".equals(scopeKind)&&owners.size()!=1||!Set.of("PER_RELATION","RELATION_SET").contains(scopeKind))throw invalid();
        for(JsonNode operation:statement.path("operationRefs"))if(!contains(wire.path("operationRefs"),operation.asText()))throw new IllegalArgumentException("RELATION_SET_OPERATION_OUTSIDE_MENU");
        if(Set.of("CONDITION","ACTION","RESULT").contains(facet)&&statement.path("operationRefs").isEmpty())throw new IllegalArgumentException("RELATION_SET_OPERATION_REQUIRED");
        if("CONNECTION".equals(facet)&&statement.path("connections").isEmpty())throw invalid();
        ObjectNode row=statement.deepCopy().put("facetRef","derived-relation-facet:"+sha256(CANONICAL.encodeCanonical(atom.path("atomRef")).copyToByteArray()));
        row.set("evidence",evidence(statement.path("evidence"),sources,pool,true));ArrayNode ownerRefs=row.putArray("ownerRefs");
        String bucket=switch(facet){case "CONNECTION"->"connections";case "CONSTRAINT"->"constraints";case "CONDITION"->"conditions";case "ACTION"->"actions";default->"results";};
        for(String key:owners){ObjectNode owner=facts.get(key);ownerRefs.add(owner.path("recordRef"));ObjectNode definition=object(owner,"definition");
          definition.withArray("RELATION_SET".equals(scopeKind)?"jointFacetRefs":bucket).add(row.path("facetRef"));}
        facets.add(row);
      }
      ObjectNode coverage=object(answer,"originalCoverage");Set<String> expected=new HashSet<>();current.fieldNames().forEachRemaining(k->{if(!Set.of("optional","cardinality").contains(k))expected.add("/"+k);});
      Set<String> actual=new HashSet<>();coverage.fieldNames().forEachRemaining(actual::add);if(!expected.equals(actual))throw new IllegalArgumentException("RELATION_SET_COVERAGE_FIELDS_DIFFER");
      for(String path:expected){ObjectNode disposition=object(coverage,path);String kind=text(disposition,"disposition");
        for(JsonNode key:disposition.path("statementKeys"))if(!keys.contains(key.asText()))throw new IllegalArgumentException("RELATION_SET_COVERAGE_TARGET_MISSING");
        if("RETAINED_UNRESOLVED".equals(kind)) {if(!programLocatedUnits()&&!"/limitations".equals(path)&&!("/conditions".equals(path)&&current.path("conditions").isEmpty()))throw new IllegalArgumentException("RELATION_SET_REQUIRED_CLAIM_UNRESOLVED");}
        else if(!Set.of("MAPPED","CORRECTED_WITH_EVIDENCE").contains(kind)||disposition.path("statementKeys").isEmpty())throw invalid();
      }
      result.set("originalCoverage",coverage.deepCopy());return result;
    }

    /** Select only the subgraph explicitly checked under its own contract; never rewrite the proposal. */
    public ObjectNode materializeReviewed(ObjectNode current,ObjectNode proposal,ObjectNode sources,ObjectNode review) {
      JsonNode whole=review.path("replacementReview");
      if(!"INDEPENDENTLY_ACCEPTED_SUBGRAPH".equals(whole.path("subject").asText())
          ||!"ACCEPT".equals(whole.path("decision").asText())||!whole.path("remainingIssues").isArray()
          ||!whole.path("remainingIssues").isEmpty())throw new IllegalArgumentException("RELATION_SET_SUBGRAPH_REVIEW_REQUIRED");
      for(JsonNode unanswered:review.path("unansweredRequirements"))if(!unanswered.isArray()||!unanswered.isEmpty())
        throw new IllegalArgumentException("RELATION_SET_SUBGRAPH_REVIEW_INCOMPLETE");
      ObjectNode all=materialize(current,proposal,sources),verdicts=object(review,"atomicReviews");
      java.util.Map<String,JsonNode> statements=new java.util.LinkedHashMap<>();
      Set<String> accepted=new java.util.LinkedHashSet<>(),acceptedFacts=new java.util.LinkedHashSet<>(),expectedAtoms=new HashSet<>();
      ArrayNode isolated=JsonNodeFactory.instance.arrayNode();
      for(JsonNode atom:OntologyRefinementMaterial.scopedLiveAtoms(proposal)) {
        String atomRef=text((ObjectNode)atom,"atomRef"),reviewKey=relationSetReviewKey(review,atom);expectedAtoms.add(reviewKey);
        JsonNode value=atom.path("value"),statement=value.path("statement");
        boolean reuse="REUSE_EXISTING".equals(value.path("mode").asText());
        String key=reuse?value.path("existingItemRef").asText():statement.path("localKey").asText();
        if(key.isBlank()||statements.putIfAbsent(key,reuse?value:statement)!=null)throw invalid();
        JsonNode verdict=verdicts.path(reviewKey);String decision=verdict.path("decision").asText();
        if(!Set.of("ACCEPT","REJECT","NEEDS_SOURCE").contains(decision)||!verdict.path("reason").isTextual())
          throw new IllegalArgumentException("RELATION_SET_SUBGRAPH_REVIEW_INCOMPLETE");
        if("ACCEPT".equals(decision)) {
          accepted.add(key);if(reuse||"RELATION_FACT".equals(statement.path("kind").asText()))acceptedFacts.add(key);
        } else isolated.addObject().put("localKey",key).put("atomRef",atomRef).put("decision",decision).put("reason",verdict.path("reason").asText());
      }
      Set<String> actualAtoms=new HashSet<>();verdicts.fieldNames().forEachRemaining(actualAtoms::add);
      if(!expectedAtoms.equals(actualAtoms)||acceptedFacts.isEmpty())throw new IllegalArgumentException("RELATION_SET_SUBGRAPH_REVIEW_INCOMPLETE");
      for(String key:accepted) {
        JsonNode statement=statements.get(key);
        if("RELATION_FACET".equals(statement.path("kind").asText()))for(JsonNode owner:statement.path("ownerKeys"))
          if(!acceptedFacts.contains(owner.asText()))throw new IllegalArgumentException("RELATION_SET_SUBGRAPH_OWNER_NOT_ACCEPTED");
        if("RELATION_FACT".equals(statement.path("kind").asText())) {
          JsonNode roles=review.path("relationReviews").path(key);
          for(String field:List.of("endpoints","fieldDirection","conditions","evidenceSupport"))
            if(!"ACCEPT".equals(roles.path(field).asText())&&!("fieldDirection".equals(field)
                &&!"REFERENCE".equals(statement.path("relationKind").asText())&&"NOT_APPLICABLE".equals(roles.path(field).asText())))
              throw new IllegalArgumentException("RELATION_SET_SUBGRAPH_RELATION_NOT_ACCEPTED");
        }
      }
      ObjectNode coverage=object(all,"originalCoverage"),reviewed=object(review,"coverageReviews");
      Set<String> fields=new HashSet<>(),reviewedFields=new HashSet<>();coverage.fieldNames().forEachRemaining(fields::add);reviewed.fieldNames().forEachRemaining(reviewedFields::add);
      if(!fields.equals(reviewedFields))throw new IllegalArgumentException("RELATION_SET_SUBGRAPH_COVERAGE_FIELDS_DIFFER");
      for(String field:fields) {
        JsonNode source=coverage.path(field),checked=reviewed.path(field),keys=checked.path("acceptedStatementKeys");
        if(!"ACCEPT".equals(checked.path("decision").asText())||!checked.path("reason").isTextual()||!keys.isArray())
          throw new IllegalArgumentException("RELATION_SET_SUBGRAPH_COVERAGE_NOT_ACCEPTED");
        Set<String> seen=new HashSet<>();for(JsonNode key:keys)if(!key.isTextual()||!seen.add(key.asText())
            ||!accepted.contains(key.asText())||!contains(source.path("statementKeys"),key.asText()))
          throw new IllegalArgumentException("RELATION_SET_SUBGRAPH_COVERAGE_TARGET_NOT_ACCEPTED");
        JsonNode old=current.at(field);boolean empty=old.isContainerNode()&&old.isEmpty();
        boolean retained="RETAINED_UNRESOLVED".equals(source.path("disposition").asText())&&Set.of("/nature","/limitations").contains(field);
        if(keys.isEmpty()&&(Set.of("/fromEntityRef","/toEntityRef","/carrier","/meaning","/relationKind","/mechanism","/evidence","/businessName").contains(field)||!empty&&!retained))
          throw new IllegalArgumentException("RELATION_SET_SUBGRAPH_COVERAGE_REQUIRED");
      }
      ObjectNode result=all.deepCopy();ArrayNode relations=result.putArray("relations"),facets=result.putArray("facets"),reused=result.putArray("reusedRelations");
      Set<String> facetRefs=new HashSet<>();for(JsonNode facet:all.path("facets"))if(accepted.contains(facet.path("localKey").asText())) {facets.add(facet.deepCopy());facetRefs.add(facet.path("facetRef").asText());}
      for(JsonNode value:all.path("relations"))if(accepted.contains(value.path("localKey").asText())) {
        ObjectNode row=(ObjectNode)value.deepCopy(),definition=object(row,"definition");
        for(String bucket:List.of("connections","constraints","conditions","actions","results","jointFacetRefs")) {
          JsonNode old=definition.path(bucket);ArrayNode kept=definition.putArray(bucket);for(JsonNode ref:old)if(facetRefs.contains(ref.asText()))kept.add(ref.deepCopy());
        }
        relations.add(row);
      }
      for(JsonNode row:all.path("reusedRelations"))if(accepted.contains(row.path("itemRef").asText()))reused.add(row.deepCopy());
      result.set("reviewedCoverage",reviewed.deepCopy());result.set("isolatedItems",isolated);
      result.put("reviewedSubject","INDEPENDENTLY_ACCEPTED_SUBGRAPH").put("proposalSha256",sha256(CANONICAL.encodeCanonical(proposal).copyToByteArray()))
          .put("reviewSha256",sha256(CANONICAL.encodeCanonical(review).copyToByteArray()));
      return result;
    }

    private ArrayNode evidence(JsonNode citations,ObjectNode sources,ObjectNode pool,boolean required) {
      if(!citations.isArray()||required&&citations.isEmpty())throw new IllegalArgumentException("RELATION_SET_EVIDENCE_MISSING");
      ArrayNode refs=JsonNodeFactory.instance.arrayNode();Set<String> seen=new HashSet<>();
      for(JsonNode raw:citations){ObjectNode location=(ObjectNode)raw;
        if(programLocatedUnits()) {
          requireFields(location,Set.of("unitRef"));String selected=text(location,"unitRef");JsonNode registered=null;
          for(JsonNode unit:base.wire.path("citationUnits"))if(selected.equals(unit.path("unitRef").asText())){if(registered!=null)throw invalid();registered=unit;}
          if(registered==null)throw invalid();location=JsonNodeFactory.instance.objectNode().put("unitRef",selected).put("startLine",registered.path("startLine").asInt()).put("endLine",registered.path("endLine").asInt());
        }
        ObjectNode quote=base.citation(location,sources);String key="relation-evidence:"+sha256(CANONICAL.encodeCanonical(location).copyToByteArray());
        ObjectNode entry=quote.deepCopy();entry.set("location",location.deepCopy());JsonNode prior=pool.path(key);if(!prior.isMissingNode()&&!prior.equals(entry))throw invalid();pool.set(key,entry);
        if(seen.add(key))refs.addObject().put("evidenceRef",key);}
      return refs;
    }
    private boolean contains(JsonNode values,String value){for(JsonNode item:values)if(item.isTextual()&&value.equals(item.asText()))return true;return false;}
  }

  /** One exact local namespace already present in the answer; never a business-name lookup. */
  public static String relationSetReviewKey(ObjectNode review,JsonNode atom) {
    if(!"ontology-native-relation-set-check-by-local-claim".equals(review.path("schemaVersion").asText()))return text((ObjectNode)atom,"atomRef");
    JsonNode value=atom.path("value");String key="REUSE_EXISTING".equals(value.path("mode").asText())
        ?value.path("existingItemRef").asText():value.at("/statement/localKey").asText();
    if(key.isBlank())throw new IllegalArgumentException("RELATION_SET_LOCAL_REVIEW_KEY_REQUIRED");return key;
  }

  public static NativeRelationSetTarget reopenNativeRelationSet(ObjectNode wire) {
    requireFields(wire,Set.of("schemaVersion","baseRepairPolicy","parentCatalogSha256","operationRefs","scopeRefs","acceptedItems","inboundReferences"));
    if(!Set.of("ontology-native-relation-set-repair-policy","ontology-native-relation-set-policy-with-program-located-units","ontology-native-relation-set-policy-with-shared-source-quotes").contains(text(wire,"schemaVersion")))throw invalid();hash(text(wire,"parentCatalogSha256"));
    NativeRepairTarget base=reopenNativeRepair(object(wire,"baseRepairPolicy"));if(!"relations".equals(base.wire.path("category").asText()))throw invalid();
    for(String field:List.of("operationRefs","scopeRefs","acceptedItems","inboundReferences"))if(!wire.path(field).isArray())throw invalid();
    for(String field:List.of("operationRefs","scopeRefs")){Set<String> values=new HashSet<>();for(JsonNode value:wire.path(field))if(!value.isTextual()||value.asText().isBlank()||!values.add(value.asText()))throw invalid();}
    if(wire.path("scopeRefs").isEmpty()||!base.wire.path("citationUnits").isArray()||base.wire.path("citationUnits").isEmpty())throw invalid();
    return new NativeRelationSetTarget(wire,base);
  }

  /** New native identity: a first correction may legitimately have original == current. */
  public static final class NativeTypeTarget {
    private final ObjectNode wire;
    private NativeTypeTarget(ObjectNode wire) { this.wire = wire.deepCopy(); }
    public ObjectNode toJson() { return wire.deepCopy(); }
    public void verifyCurrent(ObjectNode current) {
      if (current == null || !sha256(CANONICAL.encodeCanonical(current).copyToByteArray()).equals(text(wire, "currentPreimageSha256")))
        throw new IllegalArgumentException("NATIVE_TYPE_CURRENT_PREIMAGE_DRIFT");
    }
    /** A derived namespace, not a claim that the type was present in an old raw response. */
    public ObjectNode definitionAddress(String localKey) {
      if (localKey == null || !localKey.matches("[A-Za-z][A-Za-z0-9_-]{0,31}")) throw invalid();
      String owner = sha256(CANONICAL.encodeCanonical(JsonNodeFactory.instance.arrayNode()
          .add(text(wire, "sourceBasisKey")).add(text(wire, "recordRef"))).copyToByteArray());
      String id = sha256(CANONICAL.encodeCanonical(JsonNodeFactory.instance.arrayNode().add(owner).add(localKey)).copyToByteArray());
      ObjectNode address = JsonNodeFactory.instance.objectNode().put("recordRef", "derived-type:" + id);
      address.putObject("definitionRef").put("taskRef", "derived-type-definitions:" + owner)
          .put("category", "entities").put("path", "/types/" + localKey);
      return address;
    }
  }

  public static NativeTypeTarget reopenNativeTypes(ObjectNode wire) {
    requireFields(wire, Set.of("schemaVersion", "sourceBasisKey", "originalTaskKey", "category", "recordPath", "recordRef",
        "originalPreimageSha256", "currentPreimageSha256", "originalRawSha256", "originalResponseSha256", "stableIdentity", "maxTypes", "memberCandidates"));
    if (!"ontology-native-type-refinement-policy".equals(text(wire, "schemaVersion")) || !"entities".equals(text(wire, "category"))) throw invalid();
    for (String field : List.of("sourceBasisKey", "originalTaskKey", "recordPath", "recordRef")) strictText(wire, field);
    for (String field : List.of("originalPreimageSha256", "currentPreimageSha256", "originalRawSha256", "originalResponseSha256", "stableIdentity")) hash(text(wire, field));
    if (!identity(text(wire, "sourceBasisKey"), text(wire, "originalTaskKey"), "entities", null,
        text(wire, "recordPath"), text(wire, "originalPreimageSha256")).equals(text(wire, "stableIdentity"))
        || !wire.path("maxTypes").isIntegralNumber() || !wire.path("maxTypes").canConvertToInt()
        || wire.path("maxTypes").intValue() < 1 || wire.path("maxTypes").intValue() > 4 || !wire.path("memberCandidates").isArray()) throw invalid();
    Set<String> seen = new HashSet<>();
    ObjectNode original = JsonNodeFactory.instance.objectNode().put("taskRef", text(wire, "originalTaskKey"))
        .put("category", "entities").put("path", text(wire, "recordPath"));
    for (JsonNode value : wire.path("memberCandidates")) {
      if (!(value instanceof ObjectNode member)) throw invalid();
      requireFields(member, Set.of("memberRef", "nativeRef", "currentPreimageSha256", "fieldPath", "oldTypeRef"));
      String ref = strictText(member, "memberRef"), field = strictText(member, "fieldPath");
      if (!Set.of("/ownerEntityRef", "/fromEntityRef", "/toEntityRef").contains(field)
          || !original.equals(member.path("oldTypeRef")) || !seen.add(ref + "\n" + field)) throw invalid();
      hash(text(member, "currentPreimageSha256"));
      ObjectNode nativeRef = object(member, "nativeRef"); requireFields(nativeRef, Set.of("taskRef", "category", "path"));
      for (String name : List.of("taskRef", "category", "path")) strictText(nativeRef, name);
    }
    return new NativeTypeTarget(wire);
  }

  /** New native identity: a first correction may legitimately have original == current. */
  public static NativeRepairTarget reopenNativeRepair(ObjectNode wire) {
    Set<String> nativeFields = new HashSet<>(Set.of("schemaVersion", "sourceBasisKey", "originalTaskKey", "category", "recordPath",
        "recordRef", "originalPreimageSha256", "currentPreimageSha256", "originalRawSha256", "originalResponseSha256",
        "stableIdentity", "allowedFieldPaths", "lockedFieldPaths", "endpointCandidates"));
    boolean expressionAndIssues=NATIVE_EXPRESSION_WITH_KNOWN_ISSUES.equals(wire.path("schemaVersion").asText());
    boolean localSourceOperand=NATIVE_LOCAL_CALL_STATE_WITH_SOURCE_OPERAND.equals(wire.path("schemaVersion").asText());
    boolean sourceDirection = sourceDirectionRepair(wire);
    boolean sourceOperands=expressionAndIssues || localSourceOperand || Set.of("ontology-native-record-repair-with-source-operands","ontology-native-record-repair-with-source-expressions").contains(wire.path("schemaVersion").asText());
    boolean summaryCompleteness=nativeSummaryRepair(wire);
    boolean localCallState=nativeLocalCallStateRepair(wire);
    if(sourceOperands)nativeFields.add("sourceOperandPaths");
    if(sourceDirection)nativeFields.add("sourceDirectionContext");
    if (wire.has("citationUnits")) nativeFields.add("citationUnits");
    if (wire.has("operandCandidates")) nativeFields.add("operandCandidates");
    if (wire.has("fieldOperationBindings")) nativeFields.add("fieldOperationBindings");
    requireFields(wire, nativeFields);
    if (!sourceOperands && !summaryCompleteness && !sourceDirection && !localCallState
        && !"ontology-native-record-repair-policy".equals(text(wire, "schemaVersion"))) throw invalid();
    for (String field : List.of("sourceBasisKey", "originalTaskKey", "category", "recordPath", "recordRef")) strictText(wire, field);
    for (String field : List.of("originalPreimageSha256", "currentPreimageSha256", "originalRawSha256", "originalResponseSha256", "stableIdentity"))
      hash(text(wire, field));
    String category = text(wire, "category");
    if (!Set.of("entities", "identities", "properties", "relations", "actions", "rules", "processes", "dimensions", "measures", "metrics")
        .contains(category) || !text(wire, "recordPath").startsWith("/")) throw invalid();
    if (!identity(text(wire, "sourceBasisKey"), text(wire, "originalTaskKey"), category, null,
        text(wire, "recordPath"), text(wire, "originalPreimageSha256")).equals(text(wire, "stableIdentity"))) throw invalid();
    List<String> allowed = nativePointers(wire.path("allowedFieldPaths")), locked = nativePointers(wire.path("lockedFieldPaths"));
    if (allowed.isEmpty()) throw invalid();
    if (localCallState && (!"measures".equals(category)
        || !text(wire, "recordPath").matches("/bindingResults/[^/]+/quantityFamilies/UI_CURRENT/measures/[0-9]+")
        || !allowed.contains("/callState") || locked.contains("/callState")
        || !wire.path("endpointCandidates").isArray() || !wire.path("endpointCandidates").isEmpty()))
      throw invalid();
    if (sourceDirection) {
      ObjectNode context = object(wire, "sourceDirectionContext");
      if (!"relations".equals(category) || !allowed.equals(List.of("/direction"))
          || locked.contains("/direction") || !wire.path("endpointCandidates").isArray()
          || !wire.path("endpointCandidates").isEmpty()
          || !text(wire, "recordPath").equals(context.path("bindingPath").asText() + "/relation")) throw invalid();
      // This checks the compact wire shape and digest only; it does not issue source authority.
      OntologyNativeReadingHandoff.projectSourceDirectionEndpoints(context,
          JsonNodeFactory.instance.objectNode().put("direction", "FIRST_TO_SECOND"));
    }
    if(summaryCompleteness && !expressionAndIssues && (!"measures".equals(category) || !allowed.contains("/valueSummary/state")
        || !locked.containsAll(List.of("/expression","/valueStages","/valueSummary/stageRefs","/ownerEntityRef"))))throw invalid();
    List<String> sourcePaths=sourceOperands?nativePointers(wire.path("sourceOperandPaths")):List.of();
    if(sourceOperands) {
      List<String> paths=sourcePaths;
      if((!expressionAndIssues && !localSourceOperand && !"metrics".equals(category)) || paths.isEmpty() || !allowed.containsAll(paths)
          || !wire.path("citationUnits").isArray() || wire.path("citationUnits").isEmpty())throw invalid();
      if(localSourceOperand && (paths.size()!=1 || !"measures".equals(category)))throw invalid();
      for(String path:paths)if(!nativeOperandPath(category,path,false))throw invalid();
      if(expressionAndIssues || localSourceOperand) {
        for(String path:allowed)for(String lock:locked)
          if(path.equals(lock) || path.startsWith(lock+"/") || lock.startsWith(path+"/"))throw invalid();
        if(allowed.stream().anyMatch(path->path.startsWith("/valueSummary/"))
            && (!"measures".equals(category) || !allowed.contains("/valueSummary/state")
                || !locked.containsAll(List.of("/valueStages","/valueSummary/stageRefs","/ownerEntityRef"))))throw invalid();
      }
    }

    Set<String> descriptions = Set.of("/name", "/meaning", "/identity", "/businessUnit", "/valueType", "/businessName", "/businessQuestion");
    java.util.Map<String, java.util.Set<String>> operationBindings = new java.util.LinkedHashMap<>();
    if (wire.has("fieldOperationBindings")) {
      if (!wire.path("fieldOperationBindings").isArray()) throw invalid();
      for (JsonNode value : wire.path("fieldOperationBindings")) {
        if (!(value instanceof ObjectNode binding)) throw invalid();
        requireFields(binding, Set.of("fieldPath", "operationRefs"));
        String path = strictText(binding, "fieldPath"); java.util.Set<String> refs = new java.util.LinkedHashSet<>();
        if (!allowed.contains(path) || !binding.path("operationRefs").isArray()) throw invalid();
        for (JsonNode ref : binding.path("operationRefs"))
          if (!ref.isTextual() || ref.asText().isBlank() || !refs.add(ref.asText())) throw invalid();
        if (refs.isEmpty() || operationBindings.putIfAbsent(path, refs) != null) throw invalid();
      }
    }
    for (String path : allowed) {
      boolean endpoint = "relations".equals(category) && Set.of("/fromEntityRef", "/toEntityRef").contains(path);
      boolean connection = "relations".equals(category) && Set.of("/carrier/value/expression", "/carrier/value/context/scopeExpression").contains(path);
      boolean scopedText = "relations".equals(category) && path.matches("/(conditions|actions|outcomes)/[0-9]+/(expression|meaning|text|name)");
      if (scopedText && !operationBindings.containsKey(path)) throw invalid();
      boolean citation = path.matches(".*/evidence/[0-9]+") && wire.path("citationUnits").isArray() && !wire.path("citationUnits").isEmpty();
      boolean operand="metrics".equals(category) && path.matches("/formula/operands/[0-9]+/ref")
          && wire.path("operandCandidates").isArray() && !wire.path("operandCandidates").isEmpty();
      boolean sourceOperand=sourceOperands && nativeOperandPath(category,path,false) && sourcePaths.contains(path);
      boolean summaryField=summaryCompleteness && Set.of("/valueSummary/state","/valueSummary/gaps").contains(path);
      boolean localCallField=localCallState && "/callState".equals(path);
      if (localCallState && !localCallField && !citation && !(localSourceOperand && sourceOperand)) throw invalid();
      if(summaryCompleteness && !summaryField && !citation && !(expressionAndIssues && sourceOperand))throw invalid();
      if (!descriptions.contains(path) && !endpoint && !connection && !scopedText && !citation && !operand && !sourceOperand && !summaryField
          && !(sourceDirection && "/direction".equals(path)) && !localCallField) throw invalid();
      for (String other : allowed) if (!path.equals(other) && path.startsWith(other + "/")) throw invalid();
    }
    if(wire.has("operandCandidates")) {
      java.util.Set<String> seen=new HashSet<>();java.util.Set<String> covered=new HashSet<>();
      if((!expressionAndIssues && !localSourceOperand && !"metrics".equals(category)) || !wire.path("operandCandidates").isArray() || wire.path("operandCandidates").isEmpty())throw invalid();
      for(JsonNode raw:wire.path("operandCandidates")) {
        if(!(raw instanceof ObjectNode row))throw invalid();requireFields(row,Set.of("fieldPath","recordRef","nativeRef"));
        String field=strictText(row,"fieldPath"), ref=strictText(row,"recordRef");
        if(!allowed.contains(field) || !(field.matches("/formula/operands/[0-9]+/ref") || sourceOperands && nativeOperandPath(category,field,false)) || !seen.add(field+"\n"+ref))throw invalid();
        ObjectNode nativeRef=object(row,"nativeRef");requireFields(nativeRef,Set.of("taskRef","category","path"));
        if(!text(wire,"originalTaskKey").equals(strictText(nativeRef,"taskRef")) || !"measures".equals(strictText(nativeRef,"category"))
            || !strictText(nativeRef,"path").matches("/ontology/measures/[0-9]+"))throw invalid();
        covered.add(field);
      }
      for(String field:allowed)if(field.matches("/formula/operands/[0-9]+/ref") && !covered.contains(field))throw invalid();
    }
    if (!wire.path("endpointCandidates").isArray()) throw invalid();
    java.util.Map<String, ObjectNode> endpoints = new java.util.LinkedHashMap<>();
    for (JsonNode row : wire.path("endpointCandidates")) {
      if (!(row instanceof ObjectNode entry)) throw invalid();
      requireFields(entry, Set.of("recordRef", "nativeRef")); strictText(entry, "recordRef");
      ObjectNode ref = object(entry, "nativeRef"); requireFields(ref, Set.of("taskRef", "category", "path"));
      strictText(ref, "taskRef");
      if (!"entities".equals(text(ref, "category")) || !text(ref, "path").startsWith("/")) throw invalid();
      if (endpoints.putIfAbsent(text(entry, "recordRef"), ref.deepCopy()) != null) throw invalid();
    }
    for (String path : allowed) if (Set.of("/fromEntityRef", "/toEntityRef").contains(path) && endpoints.isEmpty()) throw invalid();
    if (wire.has("citationUnits")) {
      if (!wire.path("citationUnits").isArray()) throw invalid(); Set<String> seenUnits = new HashSet<>();
      for (JsonNode row : wire.path("citationUnits")) {
        if (!(row instanceof ObjectNode unit)) throw invalid();
        requireFields(unit, Set.of("unitRef", "sourceRef", "bodySha256", "startLine", "endLine"));
        strictText(unit, "unitRef"); strictText(unit, "sourceRef"); hash(text(unit, "bodySha256"));
        if (!seenUnits.add(text(unit, "unitRef")) || !unit.path("startLine").isIntegralNumber() || !unit.path("startLine").canConvertToInt()
            || !unit.path("endLine").isIntegralNumber() || !unit.path("endLine").canConvertToInt()
            || unit.path("startLine").intValue() < 1 || unit.path("endLine").intValue() < unit.path("startLine").intValue()) throw invalid();
      }
    }
    return new NativeRepairTarget(wire, allowed, locked, endpoints);
  }

  static boolean nativeSummaryRepair(JsonNode policy) {
    return Set.of("ontology-native-record-repair-with-summary-completeness",NATIVE_EXPRESSION_WITH_KNOWN_ISSUES)
        .contains(policy.path("schemaVersion").asText());
  }

  static boolean nativeLocalCallStateRepair(JsonNode policy) {
    return Set.of(NATIVE_LOCAL_CALL_STATE,NATIVE_LOCAL_CALL_STATE_WITH_SOURCE_OPERAND)
        .contains(policy.path("schemaVersion").asText());
  }

  private static boolean nativeExpressionOperandRepair(JsonNode policy) {
    return Set.of(NATIVE_EXPRESSION_WITH_KNOWN_ISSUES,NATIVE_LOCAL_CALL_STATE_WITH_SOURCE_OPERAND)
        .contains(policy.path("schemaVersion").asText());
  }

  static boolean sourceDirectionRepair(JsonNode policy) {
    return "ontology-native-source-direction-repair-policy".equals(policy.path("schemaVersion").asText());
  }

  static boolean nativeOperandPath(String category,String path,boolean reference) {
    String root="metrics".equals(category)?"/formula":"measures".equals(category)?"/expression":null;
    return root!=null && path.matches(root+"/operands/[0-9]+"+(reference?"/ref":""));
  }

  record NativeOperandSlot(String root,int index,String operandPath) { }

  /** The category selects the root; callers cannot supply an arbitrary patch path. */
  static NativeOperandSlot nativeOperandSlot(String category,JsonNode before,String requestedPath) {
    boolean reference=nativeOperandPath(category,requestedPath,true);
    if(!reference && !nativeOperandPath(category,requestedPath,false))throw invalid();
    String path=reference?requestedPath.substring(0,requestedPath.length()-4):requestedPath;
    String root="metrics".equals(category)?"/formula":"/expression";
    int index;
    try { index=Integer.parseInt(path.substring((root+"/operands/").length())); }
    catch(NumberFormatException tooLarge) { throw invalid(); }
    JsonNode operands=before.at(root+"/operands");
    if(!before.at(root).isObject() || !before.at(root+"/operator").isTextual()
        || !operands.isArray() || index>=operands.size() || !operands.get(index).isObject())throw invalid();
    return new NativeOperandSlot(root,index,path);
  }

  private static List<String> nativePointers(JsonNode values) {
    if (!values.isArray()) throw invalid();
    List<String> result = new ArrayList<>(); Set<String> seen = new HashSet<>();
    for (JsonNode value : values) {
      if (!value.isTextual() || !value.asText().startsWith("/") || !seen.add(value.asText())) throw invalid();
      try { com.fasterxml.jackson.core.JsonPointer.compile(value.asText()); }
      catch (IllegalArgumentException badPointer) { throw invalid(); }
      result.add(value.asText());
    }
    return List.copyOf(result);
  }

  public static OntologyRecordCorrectionPolicy reopen(ObjectNode wire) {
    return reopenVersion(wire, false);
  }

  /** Parses the protected generated-original variant without admitting it to legacy consumers. */
  public static OntologyRecordCorrectionPolicy reopenProtectedV3(ObjectNode wire) {
    return reopenVersion(wire, true);
  }

  /** Parses the effective generated v8 target without granting source authority. */
  public static OntologyRecordCorrectionPolicy reopenProtectedV4(ObjectNode wire) {
    requireFields(wire, Set.of("schemaVersion", "sourceBasisKey", "targets"));
    if (!"ontology-record-correction-policy-v4".equals(text(wire, "schemaVersion"))) throw invalid();
    strictText(wire, "sourceBasisKey");
    String basis = text(wire, "sourceBasisKey");
    JsonNode nodes = wire.get("targets");
    if (!(nodes instanceof ArrayNode values) || values.size() != 1 || !(values.get(0) instanceof ObjectNode node)) throw invalid();
    Set<String> targetFields = new HashSet<>(TARGET_FIELDS_V3);
    targetFields.add("editableConnectionIndices");
    requireFields(node, targetFields);
    for (String field : List.of("stableIdentity", "originalTaskKey", "category", "originalPreimageSha256")) strictText(node, field);
    if (!"links".equals(text(node, "category"))) throw invalid();
    ObjectNode receipt = object(node, "originalBuildReceipt");
    boolean isolated = "ISOLATED_GENERATED".equals(text(receipt, "originKind"));
    strictText(node, isolated ? "recordPath" : "recordKey");
    String task = text(node, "originalTaskKey");
    String key = isolated ? null : text(node, "recordKey");
    String recordPath = isolated ? text(node, "recordPath") : null;
    if (isolated ? !node.path("recordKey").isNull() : !node.path("recordPath").isNull()) throw invalid();
    String targetKey = isolated ? recordPath : key;
    String preimage = hash(text(node, "originalPreimageSha256"));
    String stable = identity(basis, task, "links", key, recordPath, preimage);
    if (!stable.equals(hash(text(node, "stableIdentity")))) throw invalid();
    List<String> locked = pointers(node.get("lockedFields"), true);
    List<String> allowed = fields(node.get("allowedPatchFields"));
    Set<String> allowedV4 = Set.of("name", "meaning", "from", "to", "referenceDirection", "businessDirection", "connections");
    if (allowed.isEmpty() || !allowedV4.containsAll(allowed)) throw invalid();
    List<RoundRecipe> recipes = recipes(node.get("recipes"));
    for (RoundRecipe recipe : recipes) validateOriginalTaskAnchor(task, "links", key, recordPath, recipe.taskTemplate());
    validateObjectFieldLocks(locked, allowed, preimage, "links", key, recordPath, recipes);
    ObjectNode original = originalCandidateRecord("links", key, recordPath, recipes.get(0).taskTemplate());
    JsonNode indices = node.get("editableConnectionIndices");
    if (!(indices instanceof ArrayNode slots)) throw invalid();
    int previous = -1;
    for (JsonNode index : slots) {
      if (!index.isIntegralNumber() || !index.canConvertToInt() || index.intValue() <= previous
          || !original.path("connections").isArray() || index.intValue() >= original.path("connections").size()) throw invalid();
      previous = index.intValue();
    }
    if (allowed.contains("connections") != !slots.isEmpty()) throw invalid();
    for (RoundRecipe recipe : recipes) {
      ObjectNode taskWire = recipe.taskTemplate();
      if (!CANONICAL.encodeCanonical(slots).equals(CANONICAL.encodeCanonical(taskWire.path("editableConnectionIndices")))
          || !"PATCH".equals(taskWire.path("kind").asText())
          || !"links".equals(taskWire.path("targetKind").asText())
          || !targetKey.equals(taskWire.path("targetKey").asText())
          || !preimage.equals(taskWire.path("preimageSha256").asText())
          || !fields(taskWire.path("allowedFields")).equals(allowed)) throw invalid();
    }
    if (isolated) {
      requireFields(receipt, Set.of("priorV8Checkpoint", "priorRunId", "taskKey", "startedSha256", "inputFingerprint", "outcomeSha256", "rawSha256", "targetSlot", "recordPath", "originKind", "isolationReason", "rawRecordSha256", "isolatedRecordSha256"));
      if (!recordPath.equals(text(receipt, "recordPath"))
          || !preimage.equals(hash(text(receipt, "rawRecordSha256")))) throw invalid();
      strictText(receipt, "isolationReason"); hash(text(receipt, "isolatedRecordSha256"));
    } else {
      requireFields(receipt, Set.of("priorV8Checkpoint", "priorRunId", "taskKey", "startedSha256", "inputFingerprint", "outcomeSha256", "rawSha256", "targetSlot", "recordPath", "originKind", "effectiveKey", "beforeSha256"));
      if (!"EFFECTIVE_GENERATED".equals(text(receipt, "originKind"))
          || !key.equals(text(receipt, "effectiveKey")) || !preimage.equals(hash(text(receipt, "beforeSha256")))) throw invalid();
    }
    if (!task.equals(text(receipt, "taskKey"))) throw invalid();
    String slot = text(receipt, "targetSlot"), path = text(receipt, "recordPath");
    if (!path.startsWith("/byTarget/" + slot.replace("~", "~0").replace("/", "~1") + "/records/links/")
        || !path.substring(path.lastIndexOf('/') + 1).matches("0|[1-9][0-9]*")) throw invalid();
    ObjectNode legacyReceipt = receipt.deepCopy();
    legacyReceipt.set("priorV5Checkpoint", legacyReceipt.remove("priorV8Checkpoint"));
    legacyReceipt.remove(List.of("targetSlot", "recordPath", "originKind", "effectiveKey", "beforeSha256", "isolationReason", "rawRecordSha256", "isolatedRecordSha256"));
    OriginalBuildReceipt parsedReceipt = originalBuildReceipt(legacyReceipt);
    List<HistoricalAttempt> history = history(node.get("historicalAttempts"));
    OntologyRecordCorrectionPolicy policy = new OntologyRecordCorrectionPolicy(
        "ontology-record-correction-policy-v4", basis,
        List.of(new Target(stable, task, "links", key, recordPath, preimage, locked, allowed, recipes, history, parsedReceipt)));
    policy.protectedV4Wire = wire.deepCopy();
    return policy;
  }

  ObjectNode protectedV4Wire() {
    if (protectedV4Wire == null) throw invalid();
    return protectedV4Wire.deepCopy();
  }

  /**
   * Decodes current-record claims only. Neither this parser nor its result authenticates source
   * bytes, history, permissions, quota, a current publication, or permission to dispatch/adopt.
   */
  public static CurrentPolicy reopenCurrent(ObjectNode wire) {
    if (wire == null) throw invalid();
    requireFields(wire, Set.of("schemaVersion", "sourceBasis", "originAnchor", "currentBaseline",
        "permissions", "nextRecipe", "historicalAttempts"));
    if (!VERSION_V5.equals(strictText(wire, "schemaVersion"))) throw invalid();
    ObjectNode basis = object(wire, "sourceBasis");
    requireFields(basis, Set.of("sourceBasisKey"));
    String basisKey = strictText(basis, "sourceBasisKey");
    OriginAnchor origin = currentOrigin(object(wire, "originAnchor"), basisKey);
    CurrentBaseline baseline = currentBaseline(object(wire, "currentBaseline"));
    if (origin.originalPreimageSha256().equals(baseline.currentEditBefore().recordSha256())) {
      throw invalid();
    }
    CurrentPermissions permissions = currentPermissions(object(wire, "permissions"), baseline);
    RoundRecipe recipe = currentRecipe(object(wire, "nextRecipe"), baseline, permissions);
    return new CurrentPolicy(basisKey, origin, baseline, permissions, recipe,
        currentHistory(wire.get("historicalAttempts")), wire);
  }

  /** Immutable, unauthenticated structural claims; only a verified runtime context grants authority. */
  public static final class CurrentPolicy {
    private final String sourceBasisKey;
    private final OriginAnchor originAnchor;
    private final CurrentBaseline currentBaseline;
    private final CurrentPermissions permissions;
    private final RoundRecipe nextRecipe;
    private final List<CurrentHistoricalAttempt> historicalAttempts;
    private final ObjectNode wire;

    private CurrentPolicy(String sourceBasisKey, OriginAnchor originAnchor,
        CurrentBaseline currentBaseline, CurrentPermissions permissions, RoundRecipe nextRecipe,
        List<CurrentHistoricalAttempt> historicalAttempts, ObjectNode wire) {
      this.sourceBasisKey = sourceBasisKey;
      this.originAnchor = originAnchor;
      this.currentBaseline = currentBaseline;
      this.permissions = permissions;
      this.nextRecipe = nextRecipe;
      this.historicalAttempts = List.copyOf(historicalAttempts);
      this.wire = wire.deepCopy();
    }

    public String schemaVersion() { return VERSION_V5; }
    public String sourceBasisKey() { return sourceBasisKey; }
    public OriginAnchor originAnchor() { return originAnchor; }
    public CurrentBaseline currentBaseline() { return currentBaseline; }
    public CurrentPermissions permissions() { return permissions; }
    public RoundRecipe nextRecipe() { return nextRecipe; }
    public List<CurrentHistoricalAttempt> historicalAttempts() { return historicalAttempts; }
    public ObjectNode toJson() { return wire.deepCopy(); }
  }

  public record OriginAnchor(String stableIdentity, String originalTaskKey, String category,
      String recordKey, String recordPath, String originalPreimageSha256,
      ObjectNode originalBuildReceipt) {
    public OriginAnchor { originalBuildReceipt = requiredObject(originalBuildReceipt, "original build receipt"); }
    @Override public ObjectNode originalBuildReceipt() { return originalBuildReceipt.deepCopy(); }
  }

  public record RecordReference(ModulePublicationReference checkpoint, String fileName,
      String recordPath, String recordSha256) {}

  public record CurrentRecordBefore(ObjectNode record, String recordSha256) {
    public CurrentRecordBefore { record = requiredObject(record, "current record before"); }
    @Override public ObjectNode record() { return record.deepCopy(); }
  }

  public record ForwardWitness(String kind, RecordReference reference,
      String beforeSha256, String afterSha256) {}

  public record CurrentTargetDefinition(String category, String recordId) {}

  public record CurrentBaseline(RecordReference retainedNativeBefore,
      CurrentRecordBefore currentEditBefore, RecordReference viewBefore,
      List<ForwardWitness> forwardWitnesses, CurrentTargetDefinition targetDefinition) {
    public CurrentBaseline { forwardWitnesses = List.copyOf(forwardWitnesses); }
  }

  public record CurrentObjectCandidate(String key, ObjectNode record, String recordSha256) {
    public CurrentObjectCandidate { record = requiredObject(record, "current object candidate"); }
    @Override public ObjectNode record() { return record.deepCopy(); }
  }

  public record CurrentPermissions(List<String> namedErrors, List<String> allowedPatchFields,
      List<String> lockedFields, List<Integer> editableConnectionIndices,
      List<CurrentObjectCandidate> currentObjectCandidates) {
    public CurrentPermissions {
      namedErrors = List.copyOf(namedErrors);
      allowedPatchFields = List.copyOf(allowedPatchFields);
      lockedFields = List.copyOf(lockedFields);
      editableConnectionIndices = List.copyOf(editableConnectionIndices);
      currentObjectCandidates = List.copyOf(currentObjectCandidates);
    }
  }

  public record PolicyReference(String fileName, String sha256) {}

  public record CurrentHistoricalAttempt(int round, String policyVersion,
      PolicyReference policyReference, String materialVersion, String responseVersion,
      String priorRunId, String taskKey, String inputFingerprint,
      String outcomeSha256, String rawSha256) {}

  private static OriginAnchor currentOrigin(ObjectNode wire, String basisKey) {
    requireFields(wire, Set.of("stableIdentity", "originalTaskKey", "category", "recordKey",
        "recordPath", "originalPreimageSha256", "originalBuildReceipt"));
    String task = strictText(wire, "originalTaskKey");
    if (!"links".equals(strictText(wire, "category"))) throw invalid();
    String key = currentNullableText(wire.get("recordKey"));
    String path = currentNullableText(wire.get("recordPath"));
    if ((key == null) == (path == null)) throw invalid();
    String before = hash(strictText(wire, "originalPreimageSha256"));
    String stable = hash(strictText(wire, "stableIdentity"));
    if (!stable.equals(identity(basisKey, task, "links", key, path, before))) throw invalid();
    ObjectNode receipt = object(wire, "originalBuildReceipt");
    String kind = strictText(receipt, "originKind");
    boolean isolated = "ISOLATED_GENERATED".equals(kind);
    Set<String> receiptFields = new HashSet<>(Set.of("priorV8Checkpoint", "priorRunId", "taskKey",
        "startedSha256", "inputFingerprint", "outcomeSha256", "rawSha256", "targetSlot",
        "recordPath", "originKind"));
    receiptFields.addAll(isolated ? Set.of("isolationReason", "rawRecordSha256", "isolatedRecordSha256")
        : Set.of("effectiveKey", "beforeSha256"));
    requireFields(receipt, receiptFields);
    if (isolated) {
      if (key != null || !path.equals(strictText(receipt, "recordPath"))
          || !before.equals(hash(strictText(receipt, "rawRecordSha256")))) throw invalid();
      strictText(receipt, "isolationReason");
      hash(strictText(receipt, "isolatedRecordSha256"));
    } else if (!"EFFECTIVE_GENERATED".equals(kind) || path != null
        || !key.equals(strictText(receipt, "effectiveKey"))
        || !before.equals(hash(strictText(receipt, "beforeSha256")))) {
      throw invalid();
    }
    String slot = strictText(receipt, "targetSlot");
    String rawPath = strictText(receipt, "recordPath");
    String prefix = "/byTarget/" + slot.replace("~", "~0").replace("/", "~1") + "/records/links/";
    if (!rawPath.startsWith(prefix) || !rawPath.substring(prefix.length()).matches("0|[1-9][0-9]*")) {
      throw invalid();
    }
    ObjectNode originalReceipt = receipt.deepCopy();
    originalReceipt.set("priorV5Checkpoint", originalReceipt.remove("priorV8Checkpoint"));
    originalReceipt.remove(List.of("targetSlot", "recordPath", "originKind", "effectiveKey",
        "beforeSha256", "isolationReason", "rawRecordSha256", "isolatedRecordSha256"));
    if (!task.equals(originalBuildReceipt(originalReceipt).taskKey())) throw invalid();
    return new OriginAnchor(stable, task, "links", key, path, before, receipt);
  }

  private static CurrentBaseline currentBaseline(ObjectNode wire) {
    requireFields(wire, Set.of("retainedNativeBefore", "currentEditBefore", "viewBefore",
        "forwardWitnesses", "targetDefinition"));
    ObjectNode beforeWire = object(wire, "currentEditBefore");
    requireFields(beforeWire, Set.of("record", "recordSha256"));
    ObjectNode record = object(beforeWire, "record");
    String digest = currentRecordHash(record, strictText(beforeWire, "recordSha256"));
    ObjectNode target = object(wire, "targetDefinition");
    requireFields(target, Set.of("category", "recordId"));
    String id = strictText(target, "recordId");
    if (!"relations".equals(strictText(target, "category"))
        || !"relations".equals(strictText(record, "kind"))
        || !id.equals(strictText(record, "id")) || !id.equals(strictText(record, "key"))) {
      throw invalid();
    }
    JsonNode witnessNodes = wire.get("forwardWitnesses");
    if (!(witnessNodes instanceof ArrayNode nodes) || nodes.isEmpty()) throw invalid();
    List<ForwardWitness> witnesses = new ArrayList<>();
    for (JsonNode node : nodes) {
      if (!(node instanceof ObjectNode witness)) throw invalid();
      requireFields(witness, Set.of("kind", "reference", "beforeSha256", "afterSha256"));
      witnesses.add(new ForwardWitness(strictText(witness, "kind"),
          currentReference(object(witness, "reference")), hash(strictText(witness, "beforeSha256")),
          hash(strictText(witness, "afterSha256"))));
    }
    return new CurrentBaseline(currentReference(object(wire, "retainedNativeBefore")),
        new CurrentRecordBefore(record, digest), currentReference(object(wire, "viewBefore")),
        witnesses, new CurrentTargetDefinition("relations", id));
  }

  private static RecordReference currentReference(ObjectNode wire) {
    requireFields(wire, Set.of("checkpoint", "fileName", "recordPath", "recordSha256"));
    String path = strictText(wire, "recordPath");
    strictPointerSegments(path);
    return new RecordReference(currentCheckpoint(object(wire, "checkpoint")),
        currentFileName(strictText(wire, "fileName")), path, hash(strictText(wire, "recordSha256")));
  }

  private static ModulePublicationReference currentCheckpoint(ObjectNode wire) {
    requireFields(wire, Set.of("address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256"));
    ObjectNode address = object(wire, "address");
    requireFields(address, Set.of("runId", "analysisStepKey", "moduleNumber", "moduleKey"));
    return new ModulePublicationReference(new AnalysisStepModuleAddress(
        AnalysisRunId.parse(strictText(address, "runId")),
        AnalysisStepKey.parse(strictText(address, "analysisStepKey")), integer(address, "moduleNumber"),
        strictText(address, "moduleKey")),
        ModuleArtifactRoot.parse(strictText(wire, "moduleArtifactRoot")),
        ModuleReceiptId.parse(strictText(wire, "moduleReceiptId")),
        Sha256Digest.parse(strictText(wire, "moduleReceiptSha256")));
  }

  private static CurrentPermissions currentPermissions(ObjectNode wire, CurrentBaseline baseline) {
    requireFields(wire, Set.of("namedErrors", "allowedPatchFields", "lockedFields",
        "editableConnectionIndices", "currentObjectCandidates"));
    List<String> errors = fields(wire.get("namedErrors"));
    List<String> allowed = fields(wire.get("allowedPatchFields"));
    if (errors.isEmpty() || allowed.isEmpty() || !Set.of("name", "meaning", "from", "to",
        "referenceDirection", "businessDirection", "connections").containsAll(allowed)) throw invalid();
    List<String> locked = pointers(wire.get("lockedFields"), true);
    ObjectNode record = baseline.currentEditBefore().record();
    for (String pointer : locked) {
      List<String> segments = strictPointerSegments(pointer);
      if (segments.size() == 1 ? allowed.contains(segments.get(0)) : !allowed.contains(segments.get(0))) {
        throw invalid();
      }
      JsonNode value = record;
      for (String segment : segments) {
        if (!(value instanceof ObjectNode object) || !object.has(segment)) throw invalid();
        value = object.get(segment);
      }
    }
    List<Integer> slots = currentConnectionIndices(wire.get("editableConnectionIndices"), record);
    if (allowed.contains("connections") != !slots.isEmpty()) throw invalid();
    if (!(wire.get("currentObjectCandidates") instanceof ArrayNode candidates)) throw invalid();
    List<CurrentObjectCandidate> menu = new ArrayList<>();
    Set<String> keys = new HashSet<>();
    for (JsonNode node : candidates) {
      if (!(node instanceof ObjectNode candidate)) throw invalid();
      requireFields(candidate, Set.of("key", "record", "recordSha256"));
      String key = strictText(candidate, "key");
      ObjectNode object = object(candidate, "record");
      if (!keys.add(key) || !key.equals(strictText(object, "id"))
          || !key.equals(strictText(object, "key"))) throw invalid();
      menu.add(new CurrentObjectCandidate(key, object,
          currentRecordHash(object, strictText(candidate, "recordSha256"))));
    }
    return new CurrentPermissions(errors, allowed, locked, slots, menu);
  }

  private static List<Integer> currentConnectionIndices(JsonNode node, ObjectNode record) {
    if (!(node instanceof ArrayNode indices)) throw invalid();
    List<Integer> result = new ArrayList<>();
    int previous = -1;
    for (JsonNode index : indices) {
      if (!index.isInt() || index.intValue() <= previous || !record.path("connections").isArray()
          || index.intValue() >= record.path("connections").size()) throw invalid();
      previous = index.intValue();
      result.add(previous);
    }
    return List.copyOf(result);
  }

  private static RoundRecipe currentRecipe(ObjectNode wire, CurrentBaseline baseline,
      CurrentPermissions permissions) {
    requireFields(wire, RECIPE_FIELDS);
    for (JsonNode block : array(wire.get("requiredSourceBlocks"))) {
      if (!(block instanceof ObjectNode source)) throw invalid();
      strictText(source, "sourceRef");
      strictText(source, "blockRef");
    }
    RoundRecipe recipe = new RoundRecipe(integer(wire, "round"), object(wire, "taskTemplate"),
        object(wire, "actualInput"), object(wire, "sourceMap"),
        requiredSourceBlocks(wire.get("requiredSourceBlocks")), fields(wire.get("namedErrors")));
    ObjectNode task = recipe.taskTemplate();
    String id = baseline.targetDefinition().recordId();
    ObjectNode record = baseline.currentEditBefore().record();
    if (!"PATCH".equals(strictText(task, "kind")) || !"links".equals(strictText(task, "targetKind"))
        || !id.equals(strictText(task, "targetKey"))
        || !baseline.currentEditBefore().recordSha256().equals(hash(strictText(task, "preimageSha256")))
        || !permissions.allowedPatchFields().equals(fields(task.get("allowedFields")))
        || !permissions.namedErrors().equals(recipe.namedErrors())
        || !permissions.namedErrors().equals(fields(task.get("namedErrors")))
        || !permissions.editableConnectionIndices().equals(
            currentConnectionIndices(task.get("editableConnectionIndices"), record))) throw invalid();
    ArrayNode candidates = array(task.get("candidateMenu"));
    if (candidates.size() != 1 || !(candidates.get(0) instanceof ObjectNode candidate)
        || !"links".equals(strictText(candidate, "category"))
        || !id.equals(strictText(candidate, "key")) || !record.equals(object(candidate, "record"))) {
      throw invalid();
    }
    validateRecipeSelections(recipe);
    return recipe;
  }

  private static List<CurrentHistoricalAttempt> currentHistory(JsonNode node) {
    ArrayNode attempts = array(node);
    if (attempts.size() > 3) throw invalid();
    List<CurrentHistoricalAttempt> result = new ArrayList<>();
    Set<String> identities = new HashSet<>();
    int previousRound = 0;
    for (JsonNode value : attempts) {
      if (!(value instanceof ObjectNode wire)) throw invalid();
      requireFields(wire, Set.of("round", "policyVersion", "policyReference", "materialVersion",
          "responseVersion", "priorRunId", "taskKey", "inputFingerprint", "outcomeSha256", "rawSha256"));
      int round = integer(wire, "round");
      if (round <= previousRound || round > 3) throw invalid();
      previousRound = round;
      String policy = strictText(wire, "policyVersion");
      String material = strictText(wire, "materialVersion");
      String response = strictText(wire, "responseVersion");
      boolean old = "ontology-record-correction-policy-v4".equals(policy);
      if ((!old && !VERSION_V5.equals(policy))
          || !(old ? "ontology-refinement-material-v3" : "ontology-refinement-material-v4").equals(material)
          || !(old ? "ontology-refinement-response-v3" : "ontology-refinement-response-v4").equals(response)) {
        throw invalid();
      }
      ObjectNode reference = object(wire, "policyReference");
      requireFields(reference, Set.of("fileName", "sha256"));
      PolicyReference parsedReference = new PolicyReference(
          currentFileName(strictText(reference, "fileName")), hash(strictText(reference, "sha256")));
      HistoricalAttempt attempt = new HistoricalAttempt(strictText(wire, "priorRunId"),
          strictText(wire, "taskKey"), strictText(wire, "inputFingerprint"),
          strictText(wire, "outcomeSha256"), strictText(wire, "rawSha256"));
      if (!identities.add(attempt.priorRunId() + "\u0000" + attempt.taskKey())) throw invalid();
      result.add(new CurrentHistoricalAttempt(round, policy, parsedReference, material, response,
          attempt.priorRunId(), attempt.taskKey(), attempt.inputFingerprint(),
          attempt.outcomeSha256(), attempt.rawSha256()));
    }
    return List.copyOf(result);
  }

  private static String currentRecordHash(ObjectNode record, String declared) {
    String digest = hash(declared);
    if (!digest.equals(sha256(CANONICAL.encodeCanonical(record).copyToByteArray()))) throw invalid();
    return digest;
  }

  private static String currentNullableText(JsonNode node) {
    if (node == null) throw invalid();
    if (node.isNull()) return null;
    if (!node.isTextual()) throw invalid();
    return requireText(node.textValue(), "nullable current text");
  }

  private static String currentFileName(String value) {
    if (!value.matches("[A-Za-z0-9][A-Za-z0-9._-]*")) throw invalid();
    return value;
  }

  private static ArrayNode array(JsonNode node) {
    if (!(node instanceof ArrayNode array)) throw invalid();
    return array;
  }

  private static OntologyRecordCorrectionPolicy reopenVersion(ObjectNode wire, boolean protectedV3) {
    if (wire == null) throw invalid();
    requireFields(wire, Set.of("schemaVersion", "sourceBasisKey", "targets"));
    String schemaVersion = text(wire, "schemaVersion");
    if (protectedV3 ? !VERSION_V3.equals(schemaVersion)
        : !VERSION.equals(schemaVersion) && !VERSION_V2.equals(schemaVersion)) throw invalid();
    if (protectedV3) {
      strictText(wire, "schemaVersion");
      strictText(wire, "sourceBasisKey");
    }
    String sourceBasisKey = text(wire, "sourceBasisKey");
    JsonNode targetsNode = wire.get("targets");
    if (!(targetsNode instanceof ArrayNode targetNodes) || targetNodes.isEmpty()) throw invalid();
    if (VERSION_V3.equals(schemaVersion) && targetNodes.size() != 1) throw invalid();
    List<Target> targets = new ArrayList<>();
    Set<String> identities = new HashSet<>();
    for (JsonNode node : targetNodes) {
      if (!(node instanceof ObjectNode targetWire)) throw invalid();
      requireFields(targetWire, VERSION_V3.equals(schemaVersion) ? TARGET_FIELDS_V3 : TARGET_FIELDS);
      if (protectedV3) {
        for (String field : List.of("stableIdentity", "originalTaskKey", "category", "recordKey",
            "originalPreimageSha256")) strictText(targetWire, field);
        if (!targetWire.get("recordPath").isNull()) throw invalid();
      }
      String task = text(targetWire, "originalTaskKey");
      String category = text(targetWire, "category");
      if (!RECORD_KINDS.contains(category)) throw invalid();
      String key = nullableText(targetWire.get("recordKey"));
      String path = nullableText(targetWire.get("recordPath"));
      if ((key == null) == (path == null)) throw invalid();
      if (VERSION_V3.equals(schemaVersion) && key == null) throw invalid();
      String preimage = hash(text(targetWire, "originalPreimageSha256"));
      String expected = identity(sourceBasisKey, task, category, key, path, preimage);
      if (!expected.equals(hash(text(targetWire, "stableIdentity")))) throw invalid();
      List<String> locked = pointers(targetWire.get("lockedFields"), true);
      List<String> allowed = fields(targetWire.get("allowedPatchFields"));
      if (allowed.isEmpty() || !PATCH_FIELDS.containsAll(allowed)) throw invalid();
      if (VERSION.equals(schemaVersion)) {
        Set<String> overlap = new HashSet<>();
        for (String lockedPath : locked) overlap.add(topLevelField(lockedPath));
        overlap.retainAll(allowed);
        if (!overlap.isEmpty()) throw invalid();
      }
      List<RoundRecipe> recipes = recipes(targetWire.get("recipes"));
      // The task component of a stable identity is not caller-selected policy text. Each frozen
      // recipe must bind it to the already authenticated candidate provenance: a real prior
      // reading facet wins, otherwise the candidate's canonical task reference is used.
      for (RoundRecipe recipe : recipes) {
        validateOriginalTaskAnchor(task, category, key, path, recipe.taskTemplate());
      }
      if (VERSION_V2.equals(schemaVersion) || VERSION_V3.equals(schemaVersion)) {
        validateObjectFieldLocks(locked, allowed, preimage, category, key, path, recipes);
      }
      List<HistoricalAttempt> history = history(targetWire.get("historicalAttempts"));
      OriginalBuildReceipt receipt = VERSION_V3.equals(schemaVersion)
          ? originalBuildReceipt(object(targetWire, "originalBuildReceipt")) : null;
      if (receipt != null && !task.equals(receipt.taskKey())) throw invalid();
      Target target =
          new Target(expected, task, category, key, path, preimage, locked, allowed, recipes, history,
              receipt);
      if (!identities.add(target.stableIdentity())) throw invalid();
      targets.add(target);
    }
    return new OntologyRecordCorrectionPolicy(schemaVersion, sourceBasisKey, targets);
  }

  public String sourceBasisKey() {
    return sourceBasisKey;
  }

  public String schemaVersion() {
    return schemaVersion;
  }

  public ObjectNode toJson() {
    if (protectedV4Wire != null) return protectedV4Wire.deepCopy();
    ObjectNode root = JsonNodeFactory.instance.objectNode();
    root.put("schemaVersion", schemaVersion);
    root.put("sourceBasisKey", sourceBasisKey);
    ArrayNode targetNodes = root.putArray("targets");
    for (Target target : targets) {
      ObjectNode wire = targetNodes.addObject();
      wire.put("stableIdentity", target.stableIdentity());
      wire.put("originalTaskKey", target.originalTaskKey());
      wire.put("category", target.category());
      if (target.recordKey() == null) wire.putNull("recordKey");
      else wire.put("recordKey", target.recordKey());
      if (target.recordPath() == null) wire.putNull("recordPath");
      else wire.put("recordPath", target.recordPath());
      wire.put("originalPreimageSha256", target.originalPreimageSha256());
      strings(wire.putArray("lockedFields"), target.lockedFields());
      strings(wire.putArray("allowedPatchFields"), target.allowedPatchFields());
      ArrayNode recipes = wire.putArray("recipes");
      for (RoundRecipe recipe : target.recipes()) {
        ObjectNode item = recipes.addObject();
        item.put("round", recipe.round());
        item.set("taskTemplate", recipe.taskTemplate());
        item.set("actualInput", recipe.actualInput());
        item.set("sourceMap", recipe.sourceMap());
        ArrayNode requiredBlocks = item.putArray("requiredSourceBlocks");
        for (RequiredSourceBlock block : recipe.requiredSourceBlocks()) {
          requiredBlocks.addObject().put("sourceRef", block.sourceRef()).put("blockRef", block.blockRef());
        }
        strings(item.putArray("namedErrors"), recipe.namedErrors());
      }
      ArrayNode history = wire.putArray("historicalAttempts");
      for (HistoricalAttempt attempt : target.historicalAttempts()) {
        ObjectNode item = history.addObject();
        item.put("priorRunId", attempt.priorRunId());
        item.put("taskKey", attempt.taskKey());
        item.put("inputFingerprint", attempt.inputFingerprint());
        item.put("outcomeSha256", attempt.outcomeSha256());
        item.put("rawSha256", attempt.rawSha256());
      }
      if (VERSION_V3.equals(schemaVersion)) {
        wire.set("originalBuildReceipt", originalBuildReceiptNode(target.originalBuildReceipt()));
      }
    }
    return root;
  }

  public List<Target> targets() {
    return targets;
  }

  static String identity(
      String sourceBasisKey,
      String originalTaskKey,
      String category,
      String recordKey,
      String recordPath,
      String originalPreimageSha256) {
    ObjectNode value = JsonNodeFactory.instance.objectNode();
    value.put("sourceBasisKey", requireText(sourceBasisKey, "source basis key"));
    value.put("originalTaskKey", requireText(originalTaskKey, "original task key"));
    value.put("category", requireText(category, "category"));
    if (recordKey == null) value.putNull("recordKey");
    else value.put("recordKey", requireText(recordKey, "record key"));
    if (recordPath == null) value.putNull("recordPath");
    else value.put("recordPath", requireText(recordPath, "record path"));
    value.put("originalPreimageSha256", hash(originalPreimageSha256));
    return sha256(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  public record Target(
      String stableIdentity,
      String originalTaskKey,
      String category,
      String recordKey,
      String recordPath,
      String originalPreimageSha256,
      List<String> lockedFields,
      List<String> allowedPatchFields,
      List<RoundRecipe> recipes,
      List<HistoricalAttempt> historicalAttempts,
      OriginalBuildReceipt originalBuildReceipt) {
    public Target(String stableIdentity, String originalTaskKey, String category, String recordKey,
        String recordPath, String originalPreimageSha256, List<String> lockedFields,
        List<String> allowedPatchFields, List<RoundRecipe> recipes,
        List<HistoricalAttempt> historicalAttempts) {
      this(stableIdentity, originalTaskKey, category, recordKey, recordPath, originalPreimageSha256,
          lockedFields, allowedPatchFields, recipes, historicalAttempts, null);
    }
    public Target {
      stableIdentity = hash(stableIdentity);
      originalTaskKey = requireText(originalTaskKey, "original task key");
      category = requireText(category, "category");
      if ((recordKey == null) == (recordPath == null)) throw invalid();
      if (recordKey != null) recordKey = requireText(recordKey, "record key");
      if (recordPath != null) recordPath = requireText(recordPath, "record path");
      originalPreimageSha256 = hash(originalPreimageSha256);
      lockedFields = List.copyOf(lockedFields);
      allowedPatchFields = List.copyOf(allowedPatchFields);
      recipes = List.copyOf(recipes);
      historicalAttempts = List.copyOf(historicalAttempts);
    }
  }

  /** Caller-supplied claims; consumers must authenticate them against the saved run and store. */
  public record OriginalBuildReceipt(
      ModulePublicationReference priorV5Checkpoint, String priorRunId, String taskKey,
      String startedSha256, String inputFingerprint, String outcomeSha256, String rawSha256) {
    public OriginalBuildReceipt {
      if (priorV5Checkpoint == null
          || !(priorV5Checkpoint.address() instanceof AnalysisStepModuleAddress address)
          || address.analysisStepKey() != AnalysisStepKey.REPOSITORY_KNOWLEDGE
          || address.moduleNumber() != 6 || !"ontology-catalog-publisher".equals(address.moduleKey())
          || !address.runId().equals(AnalysisRunId.parse(priorRunId))
          || priorV5Checkpoint.moduleArtifactRoot() == null
          || priorV5Checkpoint.moduleReceiptId() == null
          || priorV5Checkpoint.moduleReceiptSha256() == null) throw invalid();
      taskKey = requireText(taskKey, "original build task key");
      startedSha256 = hash(startedSha256);
      inputFingerprint = hash(inputFingerprint);
      outcomeSha256 = hash(outcomeSha256);
      rawSha256 = hash(rawSha256);
    }
  }

  private static OriginalBuildReceipt originalBuildReceipt(ObjectNode wire) {
    requireFields(wire, ORIGINAL_BUILD_RECEIPT_FIELDS);
    for (String field : List.of("priorRunId", "taskKey", "startedSha256", "inputFingerprint",
        "outcomeSha256", "rawSha256")) strictText(wire, field);
    ObjectNode checkpoint = object(wire, "priorV5Checkpoint");
    requireFields(checkpoint, Set.of("address", "moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256"));
    for (String field : List.of("moduleArtifactRoot", "moduleReceiptId", "moduleReceiptSha256")) {
      strictText(checkpoint, field);
    }
    ObjectNode address = object(checkpoint, "address");
    requireFields(address, Set.of("runId", "analysisStepKey", "moduleNumber", "moduleKey"));
    for (String field : List.of("runId", "analysisStepKey", "moduleKey")) strictText(address, field);
    ModulePublicationReference reference = new ModulePublicationReference(
        new AnalysisStepModuleAddress(AnalysisRunId.parse(text(address, "runId")),
            AnalysisStepKey.parse(text(address, "analysisStepKey")), integer(address, "moduleNumber"),
            text(address, "moduleKey")),
        ModuleArtifactRoot.parse(text(checkpoint, "moduleArtifactRoot")),
        ModuleReceiptId.parse(text(checkpoint, "moduleReceiptId")),
        Sha256Digest.parse(text(checkpoint, "moduleReceiptSha256")));
    return new OriginalBuildReceipt(reference, text(wire, "priorRunId"), text(wire, "taskKey"),
        text(wire, "startedSha256"), text(wire, "inputFingerprint"), text(wire, "outcomeSha256"),
        text(wire, "rawSha256"));
  }

  private static ObjectNode originalBuildReceiptNode(OriginalBuildReceipt receipt) {
    if (receipt == null) throw invalid();
    ObjectNode wire = JsonNodeFactory.instance.objectNode();
    ModulePublicationReference reference = receipt.priorV5Checkpoint();
    AnalysisStepModuleAddress address = (AnalysisStepModuleAddress) reference.address();
    ObjectNode checkpoint = wire.putObject("priorV5Checkpoint");
    ObjectNode addressNode = checkpoint.putObject("address");
    addressNode.put("runId", address.runId().value());
    addressNode.put("analysisStepKey", address.analysisStepKey().wireValue());
    addressNode.put("moduleNumber", address.moduleNumber());
    addressNode.put("moduleKey", address.moduleKey());
    checkpoint.put("moduleArtifactRoot", reference.moduleArtifactRoot().value());
    checkpoint.put("moduleReceiptId", reference.moduleReceiptId().value());
    checkpoint.put("moduleReceiptSha256", reference.moduleReceiptSha256().value());
    wire.put("priorRunId", receipt.priorRunId());
    wire.put("taskKey", receipt.taskKey());
    wire.put("startedSha256", receipt.startedSha256());
    wire.put("inputFingerprint", receipt.inputFingerprint());
    wire.put("outcomeSha256", receipt.outcomeSha256());
    wire.put("rawSha256", receipt.rawSha256());
    return wire;
  }

  public record RoundRecipe(
      int round,
      ObjectNode taskTemplate,
      ObjectNode actualInput,
      ObjectNode sourceMap,
      List<RequiredSourceBlock> requiredSourceBlocks,
      List<String> namedErrors) {
    public RoundRecipe {
      if (round < 1 || round > 3) throw invalid();
      taskTemplate = requiredObject(taskTemplate, "task template");
      actualInput = requiredObject(actualInput, "actual input");
      sourceMap = requiredObject(sourceMap, "source map");
      requiredSourceBlocks = List.copyOf(requiredSourceBlocks);
      if (requiredSourceBlocks.isEmpty()) throw invalid();
      namedErrors = List.copyOf(namedErrors);
      if (namedErrors.isEmpty() || namedErrors.stream().anyMatch(value -> value == null || value.isBlank())) {
        throw invalid();
      }
    }

    @Override
    public ObjectNode taskTemplate() {
      return taskTemplate.deepCopy();
    }

    @Override
    public ObjectNode actualInput() {
      return actualInput.deepCopy();
    }

    @Override
    public ObjectNode sourceMap() {
      return sourceMap.deepCopy();
    }
  }

  /** Exact source range required by this recipe, never an instruction to select every inventory row. */
  public record RequiredSourceBlock(String sourceRef, String blockRef) {
    public RequiredSourceBlock {
      sourceRef = requireText(sourceRef, "required source reference");
      blockRef = requireText(blockRef, "required block reference");
    }
  }

  public record HistoricalAttempt(
      String priorRunId,
      String taskKey,
      String inputFingerprint,
      String outcomeSha256,
      String rawSha256) {
    public HistoricalAttempt {
      if (priorRunId == null || !priorRunId.matches("analysis-run:[0-9a-f]{64}")) throw invalid();
      taskKey = requireText(taskKey, "historical task key");
      inputFingerprint = hash(inputFingerprint);
      outcomeSha256 = hash(outcomeSha256);
      rawSha256 = hash(rawSha256);
    }
  }

  private static List<RoundRecipe> recipes(JsonNode node) {
    if (!(node instanceof ArrayNode array) || array.isEmpty() || array.size() > 3) throw invalid();
    List<RoundRecipe> result = new ArrayList<>();
    int expectedRound = 1;
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode wire)) throw invalid();
      requireFields(wire, RECIPE_FIELDS);
      RoundRecipe recipe =
          new RoundRecipe(
              integer(wire, "round"),
              object(wire, "taskTemplate"),
              object(wire, "actualInput"),
              object(wire, "sourceMap"),
              requiredSourceBlocks(wire.get("requiredSourceBlocks")),
              fields(wire.get("namedErrors")));
      if (recipe.round() != expectedRound++) throw invalid();
      validateRecipeSelections(recipe);
      result.add(recipe);
    }
    return List.copyOf(result);
  }

  private static List<RequiredSourceBlock> requiredSourceBlocks(JsonNode node) {
    if (!(node instanceof ArrayNode array) || array.isEmpty()) throw invalid();
    List<RequiredSourceBlock> result = new ArrayList<>();
    Set<String> identities = new HashSet<>();
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode block)) throw invalid();
      requireFields(block, Set.of("sourceRef", "blockRef"));
      RequiredSourceBlock required =
          new RequiredSourceBlock(text(block, "sourceRef"), text(block, "blockRef"));
      if (!identities.add(required.sourceRef() + "\u0000" + required.blockRef())) throw invalid();
      result.add(required);
    }
    return List.copyOf(result);
  }

  private static void validateRecipeSelections(RoundRecipe recipe) {
    JsonNode menuNode = recipe.taskTemplate().get("sourceMenu");
    JsonNode rangesNode = recipe.sourceMap().get("readingBlocks");
    if (!(menuNode instanceof ArrayNode menu) || !(rangesNode instanceof ArrayNode ranges)) throw invalid();
    Set<String> selected = new HashSet<>();
    for (JsonNode value : menu) {
      if (!(value instanceof ObjectNode selection)) throw invalid();
      selected.add(text(selection, "sourceRef") + "\u0000" + text(selection, "blockRef"));
    }
    Set<String> registered = new HashSet<>();
    for (JsonNode value : ranges) {
      if (!(value instanceof ObjectNode range)) throw invalid();
      registered.add(text(range, "sourceRef") + "\u0000" + text(range, "blockRef"));
    }
    for (RequiredSourceBlock required : recipe.requiredSourceBlocks()) {
      String identity = required.sourceRef() + "\u0000" + required.blockRef();
      if (!selected.contains(identity) || !registered.contains(identity)) throw invalid();
    }
  }

  private static void validateOriginalTaskAnchor(
      String declaredTask,
      String category,
      String recordKey,
      String recordPath,
      ObjectNode taskTemplate) {
    JsonNode candidateNode = taskTemplate.get("candidateMenu");
    if (!(candidateNode instanceof ArrayNode candidates)) throw invalid();
    String targetKey = recordKey == null ? recordPath : recordKey;
    ObjectNode selected = null;
    for (JsonNode node : candidates) {
      if (!(node instanceof ObjectNode candidate)) throw invalid();
      if (!category.equals(text(candidate, "category")) || !targetKey.equals(text(candidate, "key"))) {
        continue;
      }
      if (selected != null) throw invalid();
      selected = candidate;
    }
    if (selected == null) throw invalid();
    String anchor = null;
    JsonNode facetsNode = selected.get("sourceFacets");
    if (facetsNode != null && !facetsNode.isNull()) {
      if (!(facetsNode instanceof ArrayNode facets)) throw invalid();
      for (JsonNode node : facets) {
        if (!(node instanceof ObjectNode facet)) throw invalid();
        JsonNode readingTask = facet.get("readingTaskKey");
        if (readingTask == null || readingTask.isNull()) continue;
        if (!readingTask.isTextual() || readingTask.textValue().isBlank()) throw invalid();
        if (anchor != null && !anchor.equals(readingTask.textValue())) throw invalid();
        anchor = readingTask.textValue();
      }
    }
    if (anchor == null) anchor = text(selected, "taskRef");
    if (!declaredTask.equals(anchor)) throw invalid();
  }

  /**
   * Version two permits a lock below a replaceable top-level field only when every frozen recipe
   * has the exact same original object and that object already contains the locked child.
   */
  private static void validateObjectFieldLocks(
      List<String> locked,
      List<String> allowed,
      String expectedPreimage,
      String category,
      String recordKey,
      String recordPath,
      List<RoundRecipe> recipes) {
    ObjectNode original = null;
    for (RoundRecipe recipe : recipes) {
      ObjectNode candidate =
          originalCandidateRecord(category, recordKey, recordPath, recipe.taskTemplate());
      if (!expectedPreimage.equals(sha256(CANONICAL.encodeCanonical(candidate).copyToByteArray()))
          || (original != null && !original.equals(candidate))) {
        throw invalid();
      }
      original = candidate;
    }
    if (original == null) throw invalid();

    for (String pointer : locked) {
      List<String> segments = strictPointerSegments(pointer);
      String topLevel = segments.get(0);
      if (segments.size() == 1) {
        if (allowed.contains(topLevel)) throw invalid();
        continue;
      }
      if (!allowed.contains(topLevel)) throw invalid();
      JsonNode current = original.get(topLevel);
      for (int index = 1; index < segments.size(); index++) {
        String segment = segments.get(index);
        if ("*".equals(segment) || !(current instanceof ObjectNode object)) throw invalid();
        current = object.get(segment);
        if (current == null) throw invalid();
      }
    }
  }

  private static ObjectNode originalCandidateRecord(
      String category, String recordKey, String recordPath, ObjectNode taskTemplate) {
    JsonNode candidateNode = taskTemplate.get("candidateMenu");
    if (!(candidateNode instanceof ArrayNode candidates)) throw invalid();
    String targetKey = recordKey == null ? recordPath : recordKey;
    ObjectNode selected = null;
    for (JsonNode node : candidates) {
      if (!(node instanceof ObjectNode candidate)) throw invalid();
      if (!category.equals(text(candidate, "category")) || !targetKey.equals(text(candidate, "key"))) {
        continue;
      }
      if (selected != null || !(candidate.get("record") instanceof ObjectNode)) throw invalid();
      selected = candidate;
    }
    if (selected == null) throw invalid();
    return ((ObjectNode) selected.get("record")).deepCopy();
  }

  /**
   * Compares locked values after the sparse PATCH has been composed over the immutable original.
   * PATCH support is evidence, not a record replacement, unless support itself is explicitly
   * locked.
   */
  static List<String> lockedMutationPaths(
      ObjectNode originalPreimage,
      ObjectNode actualTopLevelPatch,
      List<String> lockedPointerPaths) {
    if (originalPreimage == null || actualTopLevelPatch == null || lockedPointerPaths == null) {
      throw new IllegalArgumentException("record correction lock comparison is invalid");
    }
    boolean supportLocked = false;
    for (String pointer : lockedPointerPaths) {
      validateLockComparisonPointer(pointer);
      supportLocked |= "support".equals(topLevelField(pointer));
    }
    boolean compareSupport = supportLocked;

    ObjectNode effectiveAfter = originalPreimage.deepCopy();
    actualTopLevelPatch
        .fields()
        .forEachRemaining(
            field -> {
              if (!"support".equals(field.getKey()) || compareSupport) {
                effectiveAfter.set(field.getKey(), field.getValue().deepCopy());
              }
            });

    return lockedValueDifferencePaths(originalPreimage, effectiveAfter, lockedPointerPaths);
  }

  /** Compares one adopted after-image with the immutable original at the registered lock paths. */
  static List<String> lockedValueDifferencePaths(
      ObjectNode originalPreimage, ObjectNode actualAfter, List<String> lockedPointerPaths) {
    if (originalPreimage == null || actualAfter == null || lockedPointerPaths == null) {
      throw new IllegalArgumentException("record correction lock comparison is invalid");
    }
    List<String> changed = new ArrayList<>();
    for (String pointer : lockedPointerPaths) {
      validateLockComparisonPointer(pointer);
      if (!originalPreimage.at(pointer).equals(actualAfter.at(pointer))) {
        changed.add(pointer);
      }
    }
    return List.copyOf(changed);
  }

  private static List<String> strictPointerSegments(String pointer) {
    if (pointer == null || !pointer.startsWith("/") || pointer.contains("//")) throw invalid();
    String[] encoded = pointer.substring(1).split("/", -1);
    List<String> result = new ArrayList<>();
    for (String segment : encoded) {
      if (segment.isEmpty()) throw invalid();
      StringBuilder decoded = new StringBuilder();
      for (int index = 0; index < segment.length(); index++) {
        char value = segment.charAt(index);
        if (value != '~') {
          decoded.append(value);
          continue;
        }
        if (++index >= segment.length()) throw invalid();
        char escape = segment.charAt(index);
        if (escape == '0') decoded.append('~');
        else if (escape == '1') decoded.append('/');
        else throw invalid();
      }
      if ("*".equals(decoded.toString())) throw invalid();
      result.add(decoded.toString());
    }
    return List.copyOf(result);
  }

  /** Preserves the policy-v1 lock-pointer admission rules for shared Jackson comparisons. */
  private static void validateLockComparisonPointer(String pointer) {
    if (pointer == null || pointer.isBlank() || !pointer.startsWith("/") || pointer.contains("//")) {
      throw invalid();
    }
  }

  private static List<HistoricalAttempt> history(JsonNode node) {
    if (!(node instanceof ArrayNode array) || array.size() > 3) throw invalid();
    List<HistoricalAttempt> result = new ArrayList<>();
    Set<String> keys = new HashSet<>();
    for (JsonNode value : array) {
      if (!(value instanceof ObjectNode wire)) throw invalid();
      requireFields(wire, HISTORY_FIELDS);
      HistoricalAttempt attempt =
          new HistoricalAttempt(
              text(wire, "priorRunId"),
              text(wire, "taskKey"),
              text(wire, "inputFingerprint"),
              text(wire, "outcomeSha256"),
              text(wire, "rawSha256"));
      if (!keys.add(attempt.priorRunId() + "\u0000" + attempt.taskKey())) throw invalid();
      result.add(attempt);
    }
    return List.copyOf(result);
  }

  private static List<String> pointers(JsonNode node, boolean mayBeEmpty) {
    List<String> result = fields(node);
    if (!mayBeEmpty && result.isEmpty()) throw invalid();
    for (String value : result) if (!value.startsWith("/") || value.contains("//")) throw invalid();
    return result;
  }

  private static String topLevelField(String pointer) {
    int delimiter = pointer.indexOf('/', 1);
    String encoded = delimiter < 0 ? pointer.substring(1) : pointer.substring(1, delimiter);
    return encoded.replace("~1", "/").replace("~0", "~");
  }

  private static List<String> fields(JsonNode node) {
    if (!(node instanceof ArrayNode array)) throw invalid();
    List<String> result = new ArrayList<>();
    Set<String> unique = new HashSet<>();
    for (JsonNode value : array) {
      if (!value.isTextual() || value.textValue().isBlank() || !unique.add(value.textValue())) throw invalid();
      result.add(value.textValue());
    }
    return List.copyOf(result);
  }

  private static ObjectNode requiredObject(ObjectNode value, String label) {
    if (value == null) throw new IllegalArgumentException(label + " is missing");
    return value.deepCopy();
  }

  private static ObjectNode object(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!(node instanceof ObjectNode object)) throw invalid();
    return object;
  }

  private static int integer(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (!node.isInt()) throw invalid();
    return node.intValue();
  }

  private static String text(ObjectNode value, String field) {
    return requireText(value.path(field).asText(null), field);
  }

  private static String strictText(ObjectNode value, String field) {
    JsonNode node = value.get(field);
    if (node == null || !node.isTextual()) throw invalid();
    return requireText(node.textValue(), field);
  }

  private static String nullableText(JsonNode value) {
    if (value == null || value.isNull()) return null;
    return requireText(value.asText(null), "nullable text");
  }

  private static String requireText(String value, String label) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is invalid");
    return value;
  }

  private static String hash(String value) {
    if (value == null || !value.matches("[0-9a-f]{64}")) throw invalid();
    return value;
  }

  private static void requireFields(ObjectNode value, Set<String> expected) {
    Set<String> actual = new HashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(expected)) throw invalid();
  }

  private static void strings(ArrayNode target, List<String> values) {
    values.forEach(target::add);
  }

  private static String sha256(byte[] value) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("correction policy hash unavailable", unavailable);
    }
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("ontology record correction policy is invalid");
  }
}
