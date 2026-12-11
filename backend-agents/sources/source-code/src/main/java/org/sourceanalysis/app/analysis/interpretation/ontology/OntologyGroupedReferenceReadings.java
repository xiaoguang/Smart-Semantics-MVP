package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.OutputStream;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Pure reconstruction of comparison-owned fields; never a model receipt or semantic authority. */
final class OntologyGroupedReferenceReadings {
  private static final JsonNodeFactory N=JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON=new CanonicalJsonCodec();

  static ObjectNode plan(ObjectNode input,ObjectNode schema,ObjectNode sourceMap,List<List<String>> groups){
    require("GENERAL_LINK".equals(input.at("/task/kindVariant").asText()),"GENERAL_LINK_REQUIRED");
    require("urn:sourceanalysis:ontology-reference-response-v3".equals(schema.path("$id").asText()),"REFERENCE_ROOT_SCHEMA_REQUIRED");
    Set<String> pairs=keys(input.path("fixedLinkPairs")),aliases=keys(input.path("entityCatalog"));
    require(!pairs.isEmpty()&&!groups.isEmpty(),"NONEMPTY_COMPARISON_PLAN_REQUIRED");
    require(input.path("entityCatalog").equals(sourceMap.path("useFirstEntityCatalog")),"ROOT_ENTITY_MAP_DIFFERS");
    require(pairs.equals(keys(sourceMap.path("useFirstEndpointCatalog"))),"ROOT_COMPARISON_MAP_DIFFERS");
    require(aliases.equals(keys(shape(schema.at("/properties/entityChecks"),schema).path("properties")))
        &&aliases.equals(keys(shape(schema.at("/properties/entityDetails"),schema).path("properties")))
        &&pairs.equals(keys(shape(schema.at("/properties/linkResults"),schema).path("properties"))),"ROOT_SCHEMA_SLOTS_DIFFER");
    List<String> useOrder=new ArrayList<>();
    for(JsonNode u:input.path("uses")){
      String use=text(u,"useRef");require(!useOrder.contains(use),"DUPLICATE_ROOT_USE");useOrder.add(use);
    }
    ObjectNode plan=N.objectNode().put("schemaVersion","ontology-reference-comparison-parts")
        .put("taskRef",text(input.path("task"),"taskRef")).put("inputSha256",sha(input))
        .put("schemaSha256",sha(schema)).put("sourceMapSha256",sha(sourceMap));
    ArrayNode specs=plan.putArray("parts");Set<String> seenPairs=new LinkedHashSet<>(),owned=new LinkedHashSet<>();
    for(int i=0;i<groups.size();i++){
      List<String> group=groups.get(i);require(group!=null&&!group.isEmpty(),"EMPTY_PART");
      ObjectNode spec=N.objectNode().put("ordinal",i);ArrayNode members=spec.putArray("pairKeys");
      Set<String> groupAliases=new LinkedHashSet<>(),groupUses=new LinkedHashSet<>();
      for(String key:group){
        require(pairs.contains(key)&&seenPairs.add(key),"UNKNOWN_OR_DUPLICATE_COMPARISON");members.add(key);
        JsonNode pair=input.path("fixedLinkPairs").path(key),mapped=sourceMap.path("useFirstEndpointCatalog").path(key);
        for(String side:List.of("left","right")){
          String use=text(pair,side+"Use");require(useOrder.contains(use),"COMPARISON_USE_NOT_IN_ROOT");groupUses.add(use);
          Set<String> defs=strings(pair.path(side+"Definitions"));require(!defs.isEmpty()&&defs.equals(keys(mapped.path(side+"Definitions"))),"COMPARISON_DEFINITIONS_DIFFER");
          for(String alias:defs){
            require(aliases.contains(alias)&&input.path("entityCatalog").path(alias).equals(mapped.path(side+"Definitions").path(alias)),"COMPARISON_ENTITY_MAP_DIFFERS");groupAliases.add(alias);
          }
        }
      }
      ArrayNode owners=spec.putArray("ownedAliases");for(String alias:aliases)if(groupAliases.contains(alias)&&owned.add(alias))owners.add(alias);
      ArrayNode uses=spec.putArray("useRefs");for(String use:useOrder)if(groupUses.contains(use))uses.add(use);
      ObjectNode identity=plan.deepCopy();identity.remove("parts");identity.set("part",spec.deepCopy());
      spec.put("partKey","reference-comparison-part:"+sha(identity));specs.add(spec);
    }
    require(seenPairs.equals(pairs)&&owned.equals(aliases),"ROOT_COVERAGE_INCOMPLETE");return plan;
  }

  /** Validates the root language and field ownership, not the provenance of supplied raw values. */
  static DerivedRoot derive(ObjectNode input,ObjectNode schema,ObjectNode sourceMap,ObjectNode plan,List<ObjectNode> parts){
    List<List<String>> groups=new ArrayList<>();
    for(JsonNode p:plan.path("parts"))groups.add(new ArrayList<>(strings(p.path("pairKeys"))));
    require(plan.equals(plan(input,schema,sourceMap,groups)),"PART_PLAN_DRIFT");
    Map<String,ObjectNode> captures=new HashMap<>();
    for(ObjectNode part:parts){
      require(keys(part).equals(Set.of("partKey","response"))&&part.path("response").isObject(),"PART_VALUE_INVALID");
      require(captures.putIfAbsent(text(part,"partKey"),part)==null,"DUPLICATE_PART_VALUE");
    }
    require(captures.size()==plan.path("parts").size(),"PART_COVERAGE_INCOMPLETE");
    ObjectNode response=N.objectNode(),origins=N.objectNode();
    for(String field:List.of("entityChecks","entityDetails","typeCorrespondences","linkResults"))response.putObject(field);
    response.putArray("unknowns");ObjectNode scope=response.putObject("scopeAssessment");
    scope.putArray("readUseRefs");scope.putArray("limitations");scope.putArray("unresolvedScope");
    Map<String,List<ObjectNode>> declaredUses=new LinkedHashMap<>();
    for(JsonNode spec:plan.path("parts")){
      String key=text(spec,"partKey");ObjectNode capture=captures.remove(key);require(capture!=null,"PART_VALUE_MISSING");
      ObjectNode raw=(ObjectNode)capture.path("response");ObjectNode childSchema=partSchema(schema,spec);
      OntologyUseResponse.parse(JSON.encodeCanonical(raw),childSchema);
      require(text(input.path("task"),"taskRef").equals(text(raw,"taskRef"))&&"REFERENCE".equals(text(raw,"kind"))&&"GENERAL_LINK".equals(text(raw,"kindVariant")),"PART_TASK_DIFFERS");
      for(String field:List.of("taskRef","kind","kindVariant")){
        if(response.has(field))require(response.path(field).equals(raw.path(field)),"PART_HEADER_DIFFERS");
        else response.set(field,raw.path(field).deepCopy());
        trace(origins,"/"+field,key,"/"+field,raw.path(field));
      }
      for(String field:List.of("entityChecks","entityDetails","linkResults","typeCorrespondences")){
        ObjectNode destination=(ObjectNode)response.path(field);var it=raw.path(field).fields();
        while(it.hasNext()){
          var value=it.next();require(!destination.has(value.getKey()),"DUPLICATE_OWNED_FIELD");
          destination.set(value.getKey(),value.getValue().deepCopy());String path="/"+field+"/"+token(value.getKey());trace(origins,path,key,path,value.getValue());
        }
      }
      append((ArrayNode)response.path("unknowns"),raw.path("unknowns"),origins,"/unknowns",key,"/unknowns");
      for(String field:List.of("limitations","unresolvedScope"))append((ArrayNode)scope.path(field),raw.at("/scopeAssessment/"+field),origins,"/scopeAssessment/"+field,key,"/scopeAssessment/"+field);
      Set<String> allowedUses=strings(spec.path("useRefs"));int useIndex=0;
      for(JsonNode value:raw.at("/scopeAssessment/readUseRefs")){
        require(value.isTextual()&&allowedUses.contains(value.asText()),"PART_SCOPE_OUTSIDE_PLAN");
        declaredUses.computeIfAbsent(value.asText(),u->new ArrayList<>()).add(origin(key,"/scopeAssessment/readUseRefs/"+useIndex++));
      }
    }
    require(captures.isEmpty(),"UNKNOWN_PART_VALUE");
    for(JsonNode use:input.path("uses")){
      String id=text(use,"useRef");if(!declaredUses.containsKey(id))continue;
      int index=scope.path("readUseRefs").size();((ArrayNode)scope.path("readUseRefs")).add(id);
      ArrayNode source=origins.putArray("/scopeAssessment/readUseRefs/"+index);declaredUses.get(id).forEach(source::add);
    }
    OntologyUseResponse parsed=OntologyUseResponse.parse(JSON.encodeCanonical(response),schema);
    ObjectNode resolution=OntologyUseResponse.resolveReferenceV3(parsed,sourceMap).toJson();
    return new DerivedRoot(parsed.toJson(),resolution,origins);
  }

  private static ObjectNode partSchema(ObjectNode root,JsonNode spec){
    ObjectNode schema=root.deepCopy();ObjectNode props=(ObjectNode)schema.path("properties");
    for(String field:List.of("entityChecks","entityDetails","linkResults")){
      ObjectNode object=shape(props.path(field),schema).deepCopy(),all=(ObjectNode)object.path("properties"),chosen=N.objectNode();
      Set<String> owned=strings(spec.path(field.equals("linkResults")?"pairKeys":"ownedAliases"));ArrayNode required=N.arrayNode();
      for(String key:keys(all))if(owned.contains(key)){chosen.set(key,all.path(key).deepCopy());required.add(key);}
      require(chosen.size()==owned.size(),"UNKNOWN_OWNED_SCHEMA_FIELD");object.set("properties",chosen);object.set("required",required);props.set(field,object);
    }
    return schema;
  }
  private static ObjectNode shape(JsonNode n,JsonNode schema){
    Set<String> seen=new LinkedHashSet<>();
    while(n.isObject()&&n.has("$ref")){
      String ref=n.path("$ref").asText();require(ref.startsWith("#/")&&seen.add(ref),"INVALID_SCHEMA_REFERENCE");n=schema.at(ref.substring(1));
    }
    require(n.isObject(),"SCHEMA_OBJECT_REQUIRED");return (ObjectNode)n;
  }
  private static void append(ArrayNode destination,JsonNode values,ObjectNode origins,String path,String partKey,String sourcePath){
    require(values.isArray(),"ARRAY_FIELD_REQUIRED");int index=0;
    for(JsonNode value:values){int at=destination.size();destination.add(value.deepCopy());trace(origins,path+"/"+at,partKey,sourcePath+"/"+index++,value);}
  }
  private static void trace(ObjectNode origins,String target,String part,String source,JsonNode value){
    if(value.isObject()&&!value.isEmpty()){
      var it=value.fields();while(it.hasNext()){var f=it.next();trace(origins,target+"/"+token(f.getKey()),part,source+"/"+token(f.getKey()),f.getValue());}return;
    }
    if(value.isArray()&&!value.isEmpty()){
      for(int i=0;i<value.size();i++)trace(origins,target+"/"+i,part,source+"/"+i,value.get(i));return;
    }
    JsonNode prior=origins.get(target);ArrayNode entries=prior==null?origins.putArray(target):(ArrayNode)prior;
    entries.add(origin(part,source));
  }
  private static ObjectNode origin(String key,String path){return N.objectNode().put("partKey",key).put("responsePointer",path);}
  private static String token(String s){return s.replace("~","~0").replace("/","~1");}
  private static Set<String> keys(JsonNode n){require(n.isObject(),"OBJECT_FIELD_REQUIRED");Set<String>s=new TreeSet<>();n.fieldNames().forEachRemaining(s::add);return s;}
  private static Set<String> strings(JsonNode n){
    require(n.isArray(),"ARRAY_FIELD_REQUIRED");Set<String>s=new LinkedHashSet<>();for(JsonNode v:n)require(v.isTextual()&&!v.asText().isBlank()&&s.add(v.asText()),"INVALID_OR_DUPLICATE_MEMBER");return s;
  }
  private static String text(JsonNode n,String key){JsonNode v=n.path(key);require(v.isTextual()&&!v.asText().isBlank(),"TEXT_FIELD_REQUIRED:"+key);return v.asText();}
  private static String sha(JsonNode n){
    try{
      MessageDigest digest=MessageDigest.getInstance("SHA-256");
      JSON.writeCanonical(n,new DigestOutputStream(OutputStream.nullOutputStream(),digest));
      return HexFormat.of().formatHex(digest.digest());
    }catch(NoSuchAlgorithmException|IOException e){throw new IllegalStateException(e);}
  }
  private static void require(boolean b,String why){if(!b)throw new IllegalArgumentException(why);}

  static final class DerivedRoot {
    private final ObjectNode response,resolution,origins;
    private DerivedRoot(ObjectNode response,ObjectNode resolution,ObjectNode origins){this.response=response;this.resolution=resolution;this.origins=origins;}
    ObjectNode response(){return response.deepCopy();}
    ObjectNode resolution(){return resolution.deepCopy();}
    ObjectNode origins(){return origins.deepCopy();}
    boolean formalAuthority(){return false;}
  }
}
