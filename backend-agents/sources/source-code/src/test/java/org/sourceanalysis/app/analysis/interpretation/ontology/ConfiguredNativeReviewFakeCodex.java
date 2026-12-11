package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import org.sourceanalysis.app.artifact.*;

/** Isolated transport fixture. Never invokes an account or claims business semantic validation. */
public final class ConfiguredNativeReviewFakeCodex {
  private static final CanonicalJsonCodec J=new CanonicalJsonCodec();
  public static void main(String[] args)throws Exception {
    JsonNode schema=J.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(Path.of(args[0]))));
    String responseKind=schema.at("/properties/schemaVersion/const").asText();
    boolean programMaterialMenu="ontology-existing-claim-with-program-material-menu-response".equals(responseKind);
    if ("ontology-existing-claim-response".equals(responseKind) || programMaterialMenu) {
      ObjectNode output = JsonNodeFactory.instance.objectNode().put("schemaVersion", responseKind)
          .put("taskRef", schema.at("/properties/taskRef/const").asText());
      ObjectNode answers = output.putObject("questionAnswers");
      schema.at("/properties/questionAnswers/properties").fieldNames().forEachRemaining(id -> {
        ObjectNode answer=answers.putObject(id).put("conclusion", "UNRESOLVED")
            .put("reason", "SCRIPTED engineering response; no customer business judgment");
        if(programMaterialMenu) {
          answer.putArray("materialRequests");
          answer.putArray("businessUnknowns").addObject()
              .put("statement", "SCRIPTED engineering uncertainty; not a customer answer").putArray("relevantFields");
        } else answer.putArray("limitations").add("Not a Luna reading or business adoption");
      });
      Files.write(Path.of(args[1]), J.encodeCanonical(output).copyToByteArray()); return;
    }
    boolean guided="ontology-issue-guided-native-response".equals(responseKind);
    boolean typed=java.util.Set.of("scoped-atomic-correction-response-v3","scoped-atomic-review-response-v3").contains(responseKind);
    if(!"ontology-native-reading-review-response".equals(responseKind) && !typed && !guided) {
      ConfiguredCliFakeCodex.main(args);return;
    }
    String prompt=Files.readString(Path.of(args[2]),StandardCharsets.UTF_8);
    String begin="结构化输入：\n",end="\n\n只返回与提供 JSON Schema";
    int a=prompt.indexOf(begin),b=prompt.lastIndexOf(end);
    if(a<0||b<=a)throw new IllegalArgumentException("ENGINEERING_PROMPT_ENVELOPE_MISSING");
    JsonNode input=J.parseStrictJson(ImmutableBytes.copyOf(prompt.substring(a+begin.length(),b).getBytes(StandardCharsets.UTF_8)));
    ObjectNode output=JsonNodeFactory.instance.objectNode().put("schemaVersion",responseKind)
      .put("taskRef",schema.at("/properties/taskRef/const").asText());
    JsonNode unit=input.path("codeUnits").get(0);if(unit==null)throw new IllegalArgumentException("ENGINEERING_SOURCE_REQUIRED");
    String unitRef=unit.path("unitRef").asText();int line=unit.path("startLine").asInt();
    if(input.has("actualProposal")) {
      var reviews=output.putObject("atomicReviews");
      for(JsonNode atom:input.path("atoms")) {
        var review=reviews.putObject(atom.path("atomRef").asText()).put("decision","ACCEPT").put("reason","Engineering transport fixture; not a business review");
        review.putArray("evidence").addObject().put("unitRef",unitRef).put("startLine",line).put("endLine",line);
        if(guided && "ontology-issue-guided-native-reading".equals(input.path("schemaVersion").asText()))review.putArray("issues");
      }
      var missing=output.putObject("unansweredRequirements");
      for(JsonNode question:input.path("questions"))missing.putArray(question.path("questionRef").asText());
    } else {
      var answers=output.putObject("questionAnswers");
      for(JsonNode question:input.path("questions")) {
        if(guided && "ontology-issue-guided-native-repair".equals(input.path("schemaVersion").asText())) {
          String ref=question.path("targetRefs").get(0).asText();JsonNode permission=null;
          for(JsonNode row:input.path("allowedChanges"))if(ref.equals(row.path("recordRef").asText()))permission=row;
          if(permission==null)throw new IllegalArgumentException("ENGINEERING_PERMISSION_MISSING");
          var answer=answers.putObject(question.path("questionRef").asText()).put("outcome","PROPOSE");answer.putArray("missingSources");
          var statement=answer.putArray("items").addObject().put("mode","NEW_STATEMENT").putObject("statement")
              .put("kind","NATIVE_REPAIR").put("targetRef",ref).put("scope","Engineering fixture");
          var changes=statement.putObject("changes");
          for(JsonNode field:permission.path("fields")) {
            String path=field.asText();
            JsonNode valueSchema=schema.path("properties").path("questionAnswers").path("properties").path(question.path("questionRef").asText())
                .path("properties").path("items").path("items").path("properties").path("statement").path("properties").path("changes").path("properties").path(path);
            if("object".equals(valueSchema.path("type").asText()))changes.putObject(path).put("unitRef",unitRef).put("startLine",line).put("endLine",line);
            else if(valueSchema.path("enum").isArray())changes.set(path,valueSchema.path("enum").get(valueSchema.path("enum").size()-1));
            else changes.put(path,"Engineering corrected neutral meaning");
          }
          statement.putArray("evidence").addObject().put("unitRef",unitRef).put("startLine",line).put("endLine",line);continue;
        }
        if(typed) {
          String ref=question.path("targetRefs").get(0).asText();JsonNode selected=null,permission=null;
          for(JsonNode row:input.path("records"))if(ref.equals(row.path("recordRef").asText()))selected=row;
          for(JsonNode row:input.path("allowedChanges"))if(ref.equals(row.path("recordRef").asText()))permission=row;
          if(selected==null || permission==null)throw new IllegalArgumentException("ENGINEERING_TARGET_MISSING");
          String field=permission.path("fields").get(0).asText();
          var answer=answers.putObject(question.path("questionRef").asText()).put("outcome","PROPOSE");answer.putArray("missingSources");
          var statement=answer.putArray("items").addObject().put("mode","NEW_STATEMENT").putObject("statement")
              .put("kind","RECORD_FIELD").put("targetRef",ref).put("field",field)
              .put("value","Engineering corrected neutral meaning").put("scope","Engineering fixture");
          statement.putArray("evidence").addObject().put("unitRef",unitRef).put("startLine",line).put("endLine",line);
          continue;
        }
        var answer=answers.putObject(question.path("questionRef").asText()).put("outcome","ANSWERED");answer.putArray("missingSources");
        var statement=answer.putArray("items").addObject().put("mode","NEW_STATEMENT").putObject("statement")
          .put("kind","MEMBER_REVIEW").put("targetRef",question.path("targetRefs").get(0).asText())
          .put("disposition","KEEP").put("problemCode","NONE").putNull("field")
          .put("scope","Engineering fixture").put("text","Protocol exercise; not a business semantic judgment");
        if("1".equals(System.getenv("ENGINEERING_NATIVE_CORRECTION"))) {
          String ref=question.path("targetRefs").get(0).asText();
          for(JsonNode row:input.path("records"))if(ref.equals(row.path("recordRef").asText())
              && row.at("/value/definition/meaning").isTextual())
            statement.put("disposition","ISSUE").put("problemCode","OTHER").put("field","/meaning")
                .put("text","Neutral fixture requires the meaning field correction");
        }
        statement.putArray("evidence").addObject().put("unitRef",unitRef).put("startLine",line).put("endLine",line);
      }
    }
    Files.write(Path.of(args[1]),J.encodeCanonical(output).copyToByteArray());
  }
}
