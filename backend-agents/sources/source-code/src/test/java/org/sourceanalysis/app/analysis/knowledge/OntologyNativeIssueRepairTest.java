package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Neutral finite repair tests; these are not prewritten customer business answers. */
class OntologyNativeIssueRepairTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  @TempDir java.nio.file.Path directory;

  @Test void missingOperandMaySelectAnActualSourceExpressionWithoutRewritingFormula() throws Exception {
    ObjectNode before=N.objectNode().put("businessQuestion","Per-entry value");
    var formula=before.putObject("formula").put("operator","MULTIPLY");
    formula.putArray("operands").addObject().put("kind","LITERAL").put("value","delta");
    ((com.fasterxml.jackson.databind.node.ArrayNode)formula.path("operands")).addObject().put("kind","MEASURE").set("ref",N.objectNode().put("taskRef","local:neutral").put("category","measures").put("path","/ontology/measures/99"));
    ObjectNode wire=policy(before,"metrics","/ontology/metrics/0","/formula/operands/1").put("schemaVersion","ontology-native-record-repair-with-source-operands");
    wire.putArray("sourceOperandPaths").add("/formula/operands/1");
    ObjectNode source=N.objectNode();source.putArray("sourceUnits").addObject().put("sourceRef","source:cost").put("text","SELECT delta * unit_cost AS amount");
    source.putArray("codeUnits").addObject().put("unitRef","unit:cost").put("sourceRef","source:cost").put("startLine",1).put("endLine",1);
    wire.putArray("citationUnits").addObject().put("unitRef","unit:cost").put("sourceRef","source:cost").put("bodySha256",OntologyPublicationSupport.sha256Hex("SELECT delta * unit_cost AS amount".getBytes(java.nio.charset.StandardCharsets.UTF_8))).put("startLine",1).put("endLine",1);
    ObjectNode changes=N.objectNode();changes.putObject("/formula/operands/1").put("kind","SOURCE_EXPRESSION").put("expression","unit_cost").put("unitRef","unit:cost").put("startLine",1).put("endLine",1);
    var after=applyWithSources(wire,before,changes,source);
    assertThat(after.at("/formula/operands/1/kind").asText()).isEqualTo("LITERAL");
    assertThat(after.at("/formula/operands/1/value").asText()).isEqualTo("unit_cost");
    assertThat(after.at("/formula/operator")).isEqualTo(before.at("/formula/operator"));
    assertThat(after.at("/formula/operands/0")).isEqualTo(before.at("/formula/operands/0"));
    ObjectNode unauthorized=changes.deepCopy();unauthorized.put("/formula/operator","SUM");
    assertThatThrownBy(()->applyWithSources(wire,before,unauthorized,source)).hasCauseInstanceOf(IllegalArgumentException.class);
    ((ObjectNode)changes.path("/formula/operands/1")).put("expression","invented_cost");
    assertThatThrownBy(()->applyWithSources(wire,before,changes,source)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode old=wire.deepCopy().put("schemaVersion","ontology-native-record-repair-policy");
    assertThatThrownBy(()->OntologyRecordCorrectionPolicy.reopenNativeRepair(old)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode material=repairInput(before);((ObjectNode)material.at("/records/0")).put("category","metrics");
    ((ObjectNode)material.at("/records/0/nativeRef")).put("category","metrics").put("path","/ontology/metrics/0");
    ((ObjectNode)material.at("/allowedChanges/0")).putArray("fields").add("/formula/operands/1");
    material.set("sourceUnits",source.path("sourceUnits").deepCopy());material.set("codeUnits",source.path("codeUnits").deepCopy());
    ObjectNode legacyMap=repairMap(wire,"CORRECT","repair:one");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CORRECT",material,legacyMap)).isInstanceOf(IllegalArgumentException.class);
    ObjectNode selectedMap=legacyMap.deepCopy().put("nativeReadingRepresentation",OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
    var context=material.putObject("taskContexts").putObject("local:neutral");context.putObject("entityAliases");context.putObject("endpointScopes");context.putObject("relationBindings");context.putArray("businessUses");
    material.putArray("knownIssues");
    var request=OntologyRefinementMaterial.prepareScopedLive("CORRECT",material,selectedMap).request();
    assertThat(request.systemInstructions()).doesNotContain("不得修改兄弟、公式、单位").contains("未授权公式字段","SOURCE_EXPRESSION");
  }

  @Test void repairedSourceOperandMustMatchTheActualFirstReadingOperandContract() throws Exception {
    ObjectNode before=N.objectNode();before.putObject("formula").putArray("operands").addObject().put("kind","MEASURE").set("ref",entity("/ontology/measures/99"));
    ObjectNode wire=policy(before,"metrics","/ontology/metrics/0","/formula/operands/0").put("schemaVersion","ontology-native-record-repair-with-source-operands");wire.putArray("sourceOperandPaths").add("/formula/operands/0");
    String body="SELECT quantity * unit_cost AS amount";
    var sources=N.objectNode();sources.putArray("sourceUnits").addObject().put("sourceRef","source:one").put("text",body);sources.putArray("codeUnits").addObject().put("unitRef","unit:one").put("sourceRef","source:one").put("startLine",1).put("endLine",1);
    wire.putArray("citationUnits").addObject().put("unitRef","unit:one").put("sourceRef","source:one").put("startLine",1).put("endLine",1).put("bodySha256",OntologyPublicationSupport.sha256Hex(body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    var changes=N.objectNode();changes.putObject("/formula/operands/0").put("kind","SOURCE_EXPRESSION").put("expression","unit_cost").put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    var input=N.objectNode();input.putObject("task").put("taskRef","local:neutral").put("kind","LOCAL");
    for(String array:java.util.List.of("sourceUnits","uses","bodyStore","necessaryLinks","technicalGaps","selectionInventory"))input.putArray(array);
    var schemaFor=org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseWireContract.class.getDeclaredMethod("schemaFor",org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.class,String.class,ObjectNode.class);schemaFor.setAccessible(true);
    JsonNode schema=(JsonNode)schemaFor.invoke(null,org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind.LOCAL,"local:neutral",input),literal=null;
    for(JsonNode branch:schema.at("/$defs/formula/properties/operands/items/anyOf"))if("LITERAL".equals(branch.at("/properties/kind/const").asText()))literal=branch;
    assertThat(literal).isNotNull();var validator=com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(literal);
    var old=applyWithSources(wire,before,changes,sources);assertThat(validator.validate(old.at("/formula/operands/0"))).as("Old wrong field is a real downstream contract mismatch").isNotEmpty();
    var correctWire=wire.deepCopy().put("schemaVersion","ontology-native-record-repair-with-source-expressions");
    var after=applyWithSources(correctWire,before,changes,sources);assertThat(validator.validate(after.at("/formula/operands/0"))).isEmpty();
    assertThat(after.at("/formula/operands/0/expression").asText()).isEqualTo("unit_cost");assertThat(after.at("/formula/operands/0/value").isMissingNode()).isTrue();
  }

  @Test void sourceDirectionRepairChangesOnlyTheRawDirectionAndReprojectsTheExactPair() throws Exception {
    String targetPath = "/comparisons/comparison-3/bindings/0/relation";
    String siblingPath = "/comparisons/comparison-3/bindings/1/relation";
    ObjectNode context = directionContext();
    ObjectNode original = directionResponse();
    ObjectNode before = (ObjectNode) original.at(targetPath);
    ObjectNode sibling = ((ObjectNode) original.at(siblingPath)).deepCopy();
    assertThat(before.has("fromEntityRef")).isFalse();
    assertThat(before.has("toEntityRef")).isFalse();
    assertThat(sibling.path("direction").asText()).isEqualTo("SECOND_TO_FIRST");

    JsonNode originalReference = original.at("/comparisons/comparison-3/bindings/0/reference");
    ObjectNode wire = directionPolicy(before, targetPath, context, originalReference);
    for (String direction : List.of("FIRST_TO_SECOND", "SECOND_TO_FIRST")) {
      ObjectNode after = OntologyRecordCorrectionPolicy.reopenNativeRepair(wire)
          .apply(before, N.objectNode().put("/direction", direction));
      assertThat(after.has("fromEntityRef")).isFalse();
      assertThat(after.has("toEntityRef")).isFalse();
      assertThat(after.path("cardinality")).isEqualTo(before.path("cardinality"));
      ObjectNode restored = after.deepCopy().put("direction", before.path("direction").asText());
      assertThat(restored).isEqualTo(before).as("the raw repair changes only direction");

      ObjectNode afterResponse = original.deepCopy();
      ((ObjectNode) afterResponse.at(targetPath.substring(0, targetPath.lastIndexOf('/'))))
          .set("relation", after.deepCopy());
      ObjectNode targetProjection = projectDirection(targetPath, after, afterResponse, context);
      JsonNode firstRef = context.at("/entityAliases/target-source");
      JsonNode secondRef = context.at("/entityAliases/target-current");
      assertThat(targetProjection.path("fromEntityRef"))
          .isEqualTo("FIRST_TO_SECOND".equals(direction) ? firstRef : secondRef);
      assertThat(targetProjection.path("toEntityRef"))
          .isEqualTo("FIRST_TO_SECOND".equals(direction) ? secondRef : firstRef);
      assertThat(projectDirection(siblingPath, sibling, afterResponse, context))
          .isEqualTo(projectDirection(siblingPath, sibling, original, context));
      assertThat(afterResponse.at(siblingPath)).isEqualTo(sibling);
    }

    ObjectNode legacy = wire.deepCopy().put("schemaVersion", "ontology-native-record-repair-policy");
    legacy.remove("sourceDirectionContext");
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(legacy))
        .as("the historical endpoint-only policy must stay closed to direction")
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode badEnum = N.objectNode().put("/direction", "LEFT_TO_RIGHT");
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(wire).apply(before, badEnum))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode badContextHash = wire.deepCopy();
    ((ObjectNode) badContextHash.path("sourceDirectionContext")).put("contextSha256", "0".repeat(64));
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(badContextHash))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongAliasContext = context.deepCopy();
    ((ObjectNode) wrongAliasContext.at("/entityAliases/target-source")).put("path", "/ontology/entities/999");
    assertThatThrownBy(() -> projectDirection(targetPath, before, original, wrongAliasContext))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(wire)
        .apply(sibling, N.objectNode().put("/direction", "SECOND_TO_FIRST")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void independentRepairCheckReceivesDerivedWholeRecordAndCannotAcceptAnOpenRecord() throws Exception {
    ObjectNode before=relation(),wire=policy(before,"relations","/ontology/relations/0","/toEntityRef");
    ObjectNode input=repairInput(before),map=repairMap(wire,"CORRECT","repair:one");
    map.put("nativeReadingRepresentation",OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
    input.putArray("knownIssues").addObject().put("issueRef","issue:known-condition").put("fieldPath","/ontology/relations/0/conditions/0").put("code","CONDITION_CONFLICT");
    ObjectNode context=input.putObject("taskContexts").putObject("local:neutral");
    context.putObject("entityAliases");context.putObject("endpointScopes");context.putObject("relationBindings");context.putArray("businessUses");
    var prepared=OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,map);
    ObjectNode proposal=N.objectNode().put("schemaVersion","ontology-issue-guided-native-response").put("taskRef","repair:one");
    var answer=proposal.putObject("questionAnswers").putObject("issue:one").put("outcome","PROPOSE");answer.putArray("missingSources");
    var statement=answer.putArray("items").addObject().put("mode","NEW_STATEMENT").putObject("statement")
        .put("kind","NATIVE_REPAIR").put("targetRef","record:neutral").put("scope","registered source");
    statement.putObject("changes").put("/toEntityRef","object:two");
    statement.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    OntologyRefinementMaterial.parseScopedLive(prepared,new CanonicalJsonCodec().encodeCanonical(proposal));
    ObjectNode check=input.deepCopy().put("taskRef","check:one");check.remove(java.util.List.of("priorProposal","errors","lockedRecordRefs"));
    check.set("actualProposal",proposal);check.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode checkMap=map.deepCopy();((ObjectNode)checkMap.path("scopedReadingTask")).put("taskKey","check:one").put("stage","CHECK");
    var checked=OntologyRefinementMaterial.prepareScopedLive("CHECK",check,checkMap);
    JsonNode sent=new CanonicalJsonCodec().parseCanonical(checked.request().untrustedInputJson());
    assertThat(sent.at("/currentRecord/value/toEntityRef")).isEqualTo(entity("/ontology/entities/2"));
    assertThat(sent.at("/currentRecord/value/conditions")).isEqualTo(before.path("conditions"));
    assertThat(sent.at("/currentRecord/valueSha256").asText()).isEqualTo(hash(sent.at("/currentRecord/value")));
    String atom=check.at("/atoms/0/atomRef").asText();
    ObjectNode review=N.objectNode().put("schemaVersion","ontology-issue-guided-native-response").put("taskRef","check:one");
    var verdict=review.putObject("atomicReviews").putObject(atom).put("decision","ACCEPT").put("reason","Allowed target change");
    verdict.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    review.putObject("unansweredRequirements").putArray("issue:one");
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(checked,new CanonicalJsonCodec().encodeCanonical(review))).isInstanceOf(IllegalArgumentException.class);
    var whole=review.putObject("recordReview").put("recordRef","record:neutral").put("valueSha256",sent.at("/currentRecord/valueSha256").asText())
        .put("decision","REJECT").put("reason","A separate condition still conflicts with the source");
    whole.putObject("knownIssueDispositions").put("issue:known-condition","OPEN");
    whole.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    whole.putArray("remainingIssues").addObject().put("fieldPath","/conditions/0").put("problemCode","BUSINESS_RULE").put("problem","Condition still needs correction");
    var parsed=OntologyRefinementMaterial.parseScopedLive(checked,new CanonicalJsonCodec().encodeCanonical(review));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,parsed).toString()).contains("WHOLE_RECORD_NOT_ACCEPTED","/conditions/0");
    whole.put("decision","ACCEPT");whole.putArray("remainingIssues");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,OntologyRefinementMaterial.parseScopedLive(checked,new CanonicalJsonCodec().encodeCanonical(review))).toString()).contains("KNOWN_RECORD_ISSUE_OPEN");
    ((ObjectNode)whole.path("knownIssueDispositions")).put("issue:known-condition","RESOLVED");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,OntologyRefinementMaterial.parseScopedLive(checked,new CanonicalJsonCodec().encodeCanonical(review)))).isEmpty();
    var drift=(ObjectNode)sent.deepCopy();((ObjectNode)drift.at("/currentRecord/value")).putArray("conditions");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CHECK",drift,checkMap)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void claimChecksResolveExactDefinitionsAndCanRetainAnExplicitUnknown() throws Exception {
    ObjectNode before=relation();before.putObject("unit").put("state","UNKNOWN").putNull("value").put("reason","Unit not supplied");
    ObjectNode wire=policy(before,"relations","/ontology/relations/0","/toEntityRef"),input=repairInput(before),map=repairMap(wire,"CORRECT","repair:one");
    map.put("nativeReadingRepresentation",OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION).put("nativeCurrentValidation","reference-closed-claim-checks");
    input.putArray("knownIssues");var context=input.putObject("taskContexts").putObject("local:neutral");context.putObject("entityAliases");context.putObject("endpointScopes");context.putObject("relationBindings");context.putArray("businessUses");
    ((ObjectNode)input.at("/records/2/value")).put("businessName","Same visible name");((ObjectNode)input.at("/records/3/value")).put("businessName","Same visible name");
    var correcting=OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,map);
    JsonNode beforeSent=new CanonicalJsonCodec().parseCanonical(correcting.request().untrustedInputJson());
    assertThat(beforeSent.at("/currentRecord/valueSha256").asText()).isEqualTo(hash(before));
    assertThat(beforeSent.at("/currentRecord/declaredUnknowns/~1unit")).isEqualTo(before.path("unit"));
    assertThat(beforeSent.at("/currentRecord/referenceComparisons/references/1/recordRef").asText()).isEqualTo("object:one");
    ObjectNode proposal=N.objectNode().put("schemaVersion","ontology-issue-guided-native-response").put("taskRef","repair:one");
    var answer=proposal.putObject("questionAnswers").putObject("issue:one").put("outcome","PROPOSE");answer.putArray("missingSources");
    var statement=answer.putArray("items").addObject().put("mode","NEW_STATEMENT").putObject("statement").put("kind","NATIVE_REPAIR").put("targetRef","record:neutral").put("scope","registered source");
    statement.putObject("changes").put("/toEntityRef","object:two");statement.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    ObjectNode check=input.deepCopy().put("taskRef","check:one");check.remove(java.util.List.of("priorProposal","errors","lockedRecordRefs"));check.set("actualProposal",proposal);check.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    ObjectNode checkMap=map.deepCopy();((ObjectNode)checkMap.path("scopedReadingTask")).put("stage","CHECK").put("taskKey","check:one");
    var checked=OntologyRefinementMaterial.prepareScopedLive("CHECK",check,checkMap);JsonNode sent=new CanonicalJsonCodec().parseCanonical(checked.request().untrustedInputJson());
    assertThat(sent.at("/currentRecord/referenceComparisons/references/1/recordRef").asText()).isEqualTo("object:two");
    assertThat(sent.at("/currentRecord/referenceComparisons/references/1/facts/identity").asText()).isEqualTo("Independent neutral identity 2");
    var tampered=(ObjectNode)sent.deepCopy();((ObjectNode)tampered.at("/currentRecord/referenceComparisons/references/1/facts")).put("identity","An invented identity");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CHECK",tampered,checkMap)).isInstanceOf(IllegalArgumentException.class);
    String atom=check.at("/atoms/0/atomRef").asText();ObjectNode review=N.objectNode().put("schemaVersion","ontology-issue-guided-native-response").put("taskRef","check:one");
    var verdict=review.putObject("atomicReviews").putObject(atom).put("decision","ACCEPT").put("reason","Exact endpoint and source agree");verdict.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    review.putObject("unansweredRequirements").putArray("issue:one");
    var whole=review.putObject("recordReview").put("recordRef","record:neutral").put("valueSha256",sent.at("/currentRecord/valueSha256").asText()).put("decision","ACCEPT").put("reason","Supported relation within declared limits");whole.putObject("knownIssueDispositions");whole.putArray("remainingIssues");whole.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    var checks=review.putObject("semanticChecks");
    for(String path:java.util.List.of("/fromEntityRef","/toEntityRef"))checks.putObject(path).put("decision","ACCEPT").put("reason","Compared referenced identity and source role").putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    review.putObject("retainedLimits").putObject("/unit").put("disposition","RETAIN_AS_LIMIT").put("reason","No unit conversion is claimed");
    var parsed=OntologyRefinementMaterial.parseScopedLive(checked,new CanonicalJsonCodec().encodeCanonical(review));assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,parsed)).isEmpty();
    ((ObjectNode)checks.path("/toEntityRef")).put("decision","REJECT");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,OntologyRefinementMaterial.parseScopedLive(checked,new CanonicalJsonCodec().encodeCanonical(review))).toString()).contains("SEMANTIC_CLAIM_NOT_ACCEPTED");
    ((ObjectNode)checks.path("/toEntityRef")).put("decision","ACCEPT");((ObjectNode)review.at("/retainedLimits/~1unit")).put("disposition","BLOCKS_CLAIM");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,OntologyRefinementMaterial.parseScopedLive(checked,new CanonicalJsonCodec().encodeCanonical(review))).toString()).contains("DECLARED_LIMIT_BLOCKS_CLAIM");
    var oldMap=checkMap.deepCopy();oldMap.remove("nativeCurrentValidation");
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(OntologyRefinementMaterial.prepareScopedLive("CHECK",check,oldMap),new CanonicalJsonCodec().encodeCanonical(review))).isInstanceOf(IllegalArgumentException.class);
    assertThat(sent.at("/currentRecord/value/unit")).isEqualTo(before.path("unit"));
  }

  @Test void acceptedClaimCannotOverrideAnInvalidOrUncertifiedOperandDefinition() throws Exception {
    ObjectNode before=relation();
    ObjectNode reference=N.objectNode().put("taskRef","local:neutral").put("category","measures").put("path","/ontology/measures/0");
    before.putObject("formula").put("operator","IDENTITY").putArray("operands").addObject().put("kind","MEASURE").set("ref",reference);
    ObjectNode input=repairInput(before),map=repairMap(policy(before,"relations","/ontology/relations/0","/toEntityRef"),"CHECK","check:one");
    input.put("taskRef","check:one");input.remove(java.util.List.of("priorProposal","errors","lockedRecordRefs"));input.putArray("knownIssues");
    map.put("nativeReadingRepresentation",OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION).put("nativeCurrentValidation","reference-closed-claim-checks");
    var context=input.putObject("taskContexts").putObject("local:neutral");context.putObject("entityAliases");context.putObject("endpointScopes");context.putObject("relationBindings");context.putArray("businessUses");
    var operand=((com.fasterxml.jackson.databind.node.ArrayNode)input.path("records")).addObject().put("recordRef","measure:neutral").put("category","measures");operand.set("nativeRef",reference);
    var definition=operand.putObject("value").put("businessMeaning","A referenced neutral value");
    definition.putObject("expression").put("operator","IDENTITY").putArray("operands").addObject().put("kind","MEASURE").set("ref",reference.deepCopy().put("path","/ontology/measures/99"));
    ObjectNode proposal=input.putObject("actualProposal").put("schemaVersion","ontology-issue-guided-native-response").put("taskRef","repair:one");
    var answer=proposal.putObject("questionAnswers").putObject("issue:one").put("outcome","PROPOSE");answer.putArray("missingSources");
    var statement=answer.putArray("items").addObject().put("mode","NEW_STATEMENT").putObject("statement").put("kind","NATIVE_REPAIR").put("targetRef","record:neutral").put("scope","registered source");
    statement.putObject("changes").put("/toEntityRef","object:two");statement.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    input.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    var checked=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map);JsonNode sent=new CanonicalJsonCodec().parseCanonical(checked.request().untrustedInputJson());
    String atom=input.at("/atoms/0/atomRef").asText();ObjectNode review=N.objectNode().put("schemaVersion","ontology-issue-guided-native-response").put("taskRef","check:one");
    review.putObject("atomicReviews").putObject(atom).put("decision","ACCEPT").put("reason","Independent acceptance").putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    review.putObject("unansweredRequirements").putArray("issue:one");
    var whole=review.putObject("recordReview").put("recordRef","record:neutral").put("valueSha256",sent.at("/currentRecord/valueSha256").asText()).put("decision","ACCEPT").put("reason","All claims accepted");whole.putObject("knownIssueDispositions");whole.putArray("remainingIssues");whole.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    var checks=review.putObject("semanticChecks");for(String path:java.util.List.of("/formula","/fromEntityRef","/toEntityRef"))checks.putObject(path).put("decision","ACCEPT").put("reason","Source agrees").putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    review.putObject("retainedLimits");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,review).toString()).contains("CURRENT_OPERAND_REFERENCE_PROOF_UNAVAILABLE");
    var proof=map.putObject("currentReferenceDiagnostics").putObject("measure:neutral").put("valueSha256",hash(definition)).put("namespaceReadable",true);
    proof.putArray("issues").addObject().put("code","ONTOLOGY_RECORD_REFERENCE_INVALID").put("fieldPath","/ontology/measures/0/expression/operands/0/ref");
    checked=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map);
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(checked,review).toString()).contains("CURRENT_OPERAND_REFERENCE_INVALID");
    definition.putObject("expression").put("operator","IDENTITY").putArray("operands").addObject().put("kind","LITERAL").put("expression","7");
    proof.put("valueSha256",hash(definition)).putArray("issues");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map),review)).isEmpty();
    proof.put("valueSha256","0".repeat(64));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map),review).toString()).contains("CURRENT_OPERAND_REFERENCE_PROOF_DRIFT");
    proof.put("valueSha256",hash(definition)).put("namespaceReadable",false);
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map),review).toString()).contains("CURRENT_OPERAND_REFERENCE_PROOF_UNAVAILABLE");
  }

  @Test void selectingBusinessScopeAccountsForEveryOmittedAuxiliaryWithoutTargetingIt() {
    ObjectNode all=N.objectNode().put("primaryReviewRole","BUSINESS_DEFINITION");
    var scopes=all.putArray("scopes");
    for(String name:java.util.List.of("expense","device")) {
      var scope=scopes.addObject().put("scopeRef","scope:"+name);
      scope.putArray("primaryRecordRefs").add("record:"+name);
      scope.putArray("auxiliaryPrimaryRecordRefs").add("query:"+name);
    }
    all.putArray("unassignedRecordRefs");
    var result=OntologyReviewedComposition.selectNativeReviewScopes(all,java.util.List.of("record:expense"));
    assertThat(result.at("/scopes/0/auxiliaryPrimaryRecordRefs").toString()).isEqualTo("[\"query:expense\"]");
    assertThat(result.path("unselectedPrimaryRecordRefs").toString()).isEqualTo("[\"query:device\",\"record:device\"]");
    assertThatThrownBy(()->OntologyReviewedComposition.selectNativeReviewScopes(all,java.util.List.of("query:expense")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(all.path("scopes")).hasSize(2);
  }

  @Test void readOnlyLegacyCorrectionMetadataNeedsProofOfZeroEffects() throws Exception {
    var verify=OntologyReviewedComposition.class.getDeclaredMethod("readOnlyCorrectionMetadata",com.fasterxml.jackson.databind.node.ArrayNode.class,com.fasterxml.jackson.databind.node.ArrayNode.class);verify.setAccessible(true);
    var groups=N.arrayNode();groups.addObject().putObject("sourceMap").put("nativeUnreviewedScopeReadCheckOnly",true);
    var rows=N.arrayNode();var report=rows.addObject().putObject("report");
    for(String field:java.util.List.of("startAttempts","unknownStarts","modelStarts","newModelStarts"))report.put(field,0);
    for(String field:java.util.List.of("sessions","tasks","supplements"))report.putArray(field);
    report.putArray("dispositions").addObject().put("state","NOT_SELECTED_FOR_CURRENT_REPAIR");
    assertThat((Boolean)verify.invoke(null,groups,rows)).isTrue();report.put("startAttempts",1);
    assertThatThrownBy(()->verify.invoke(null,groups,rows)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void currentCitationValidationFindsEveryBadSlotAndCannotBorrowAnotherTasksUnit() throws Exception {
    var method=OntologyReviewedComposition.class.getDeclaredMethod("appendCurrentCitationIssues",com.fasterxml.jackson.databind.node.ArrayNode.class,ObjectNode.class,ObjectNode.class,java.util.List.class);
    method.setAccessible(true);
    var groups=N.arrayNode();var goal=groups.addObject();var value=goal.putObject("input").putArray("records").addObject().put("recordRef","record:one").putObject("value");
    value.putObject("nativeRef").put("taskRef","task:one").put("category","metrics").put("path","/ontology/metrics/0");value.putArray("knownIssues");
    var definition=value.putObject("definition");
    definition.putArray("evidence").addObject().put("sourceRef","S1").put("quote","unit_cost").put("contextBefore","").put("contextAfter","");
    definition.putObject("boundary").putArray("evidence").addObject().put("sourceRef","S1").put("quote","invented").put("contextBefore","").put("contextAfter","");
    ((com.fasterxml.jackson.databind.node.ArrayNode)definition.path("evidence")).addObject().put("sourceRef","S2").put("quote","other").put("contextBefore","").put("contextAfter","");
    goal.putObject("sourceMap").putObject("nativeSourceAliases").putObject("task:one").put("S1","unit:one").put("S2","unit:other");
    var packet=N.objectNode();packet.putArray("sourceUnits").addObject().put("sourceRef","source:one").put("text","SELECT unit_cost\r\n");
    packet.withArray("sourceUnits").addObject().put("sourceRef","source:other").put("text","other");
    packet.putArray("codeUnits").addObject().put("unitRef","unit:one").put("sourceRef","source:one").put("startLine",1).put("endLine",1);
    packet.withArray("codeUnits").addObject().put("unitRef","unit:other").put("sourceRef","source:other").put("startLine",1).put("endLine",1);
    packet.putObject("taskCodeUnits").putArray("task:one").add("unit:one");
    value.withArray("knownIssues").addObject().put("code","ONTOLOGY_QUOTE_MISMATCH").put("issueRef","old:exact-issue").put("fieldPath","/ontology/metrics/0/boundary/evidence/0").put("severity","ERROR");
    var before=definition.deepCopy();method.invoke(null,groups,packet,N.objectNode(),java.util.List.of("record:one"));
    assertThat(value.path("knownIssues")).hasSize(2);
    assertThat(value.path("knownIssues").toString()).contains("/boundary/evidence/0","/evidence/1").doesNotContain("/metrics/0/evidence/0");
    assertThat(definition).isEqualTo(before);
    assertThat(value.path("knownIssues").toString()).contains("old:exact-issue");
    method.invoke(null,groups,packet,N.objectNode(),java.util.List.of("record:one"));
    assertThat(value.path("knownIssues")).as("Same exact slot is not appended again").hasSize(2);
    assertThat(goal.at("/sourceMap/currentCitationDiagnostics/record:one/valueSha256").asText()).isEqualTo(hash(before));
  }

  @Test void exactAdoptedCitationLocatorSurvivesRepeatedTextWithoutGrantingUnownedSource() throws Exception {
    var method=OntologyReviewedComposition.class.getDeclaredMethod("appendCurrentCitationIssues",com.fasterxml.jackson.databind.node.ArrayNode.class,ObjectNode.class,ObjectNode.class,java.util.List.class);method.setAccessible(true);
    var groups=N.arrayNode();var goal=groups.addObject();goal.putObject("sourceMap");
    var value=goal.putObject("input").putArray("records").addObject().put("recordRef","record:one").putObject("value");
    value.putObject("nativeRef").put("taskRef","task:one").put("category","metrics").put("path","/ontology/metrics/0");value.putArray("knownIssues");
    value.putObject("definition").putArray("evidence").addObject().put("sourceRef","source:one").put("quote","unit_cost").put("contextBefore","").put("contextAfter","");
    var packet=N.objectNode();packet.putArray("sourceUnits").addObject().put("sourceRef","source:one").put("text","unit_cost\nunit_cost");
    packet.putArray("codeUnits").addObject().put("unitRef","unit:one").put("sourceRef","source:one").put("startLine",1).put("endLine",2);
    packet.putObject("taskCodeUnits").putArray("task:one").add("unit:one");
    var view=N.objectNode();var amendment=view.putObject("nativeCorrections").putArray("amendments").addObject().put("recordRef","record:one").put("disposition","ADOPTED");
    amendment.putObject("independentReview").put("decision","ACCEPT");amendment.putObject("changes").putObject("/evidence/0").put("unitRef","unit:one").put("startLine",2).put("endLine",2);
    method.invoke(null,groups,packet,view,java.util.List.of("record:one"));assertThat(value.path("knownIssues")).isEmpty();
    ((com.fasterxml.jackson.databind.node.ArrayNode)packet.at("/taskCodeUnits/task:one")).removeAll();
    method.invoke(null,groups,packet,view,java.util.List.of("record:one"));assertThat(value.path("knownIssues")).hasSize(1);
    ((com.fasterxml.jackson.databind.node.ArrayNode)packet.at("/taskCodeUnits/task:one")).add("unit:one");
    packet.withArray("codeUnits").addObject().put("unitRef","unit:unowned").put("sourceRef","source:one").put("startLine",2).put("endLine",2);
    ((ObjectNode)amendment.at("/changes/~1evidence~10")).put("unitRef","unit:unowned");
    method.invoke(null,groups,packet,view,java.util.List.of("record:one"));
    assertThat(value.path("knownIssues")).as("A locator on an unowned unit cannot disambiguate repeated text").hasSize(1);
  }

  @Test void currentMechanicalDependencyCanBeRepairedWithoutInventingASecondBusinessClaim() throws Exception {
    var method=OntologyReviewedComposition.class.getDeclaredMethod("nativeRepairMembers",com.fasterxml.jackson.databind.node.ArrayNode.class,ObjectNode.class);method.setAccessible(true);
    var groups=N.arrayNode();var goal=groups.addObject();goal.putObject("input").putArray("questions").addObject().putArray("targetRefs").add("record:primary");
    var record=((ObjectNode)goal.path("input")).putArray("records").addObject().put("recordRef","record:dependency");var value=record.putObject("value");
    value.putObject("nativeRef").put("taskRef","task:one").put("category","measures").put("path","/ontology/measures/0");
    var definition=value.putObject("definition");definition.putArray("evidence").addObject().put("sourceRef","S1").put("quote","wrong");
    var issue=value.putArray("knownIssues").addObject().put("code","ONTOLOGY_QUOTE_MISMATCH").put("severity","ERROR").put("fieldPath","/ontology/measures/0/evidence/0").put("issueRef","issue:dependency");
    var map=goal.putObject("sourceMap");map.putObject("scopedReadingTask").put("protocolVersion","issue-guided-native-review");
    var proof=map.putObject("currentCitationDiagnostics").putObject("record:dependency").put("valueSha256",hash(definition));proof.putArray("issues").add(issue.deepCopy());
    var view=N.objectNode();view.putObject("nativeReviews").putArray("members").addObject().put("recordRef","record:dependency").put("proposalRawSha256","a".repeat(64)).put("checkRawSha256","b".repeat(64)).put("nativeValueSha256",hash(definition));
    JsonNode members=(JsonNode)method.invoke(null,groups,view);assertThat(members).hasSize(1);assertThat(members.at("/0/repairDiagnostics/0/fieldPath").asText()).isEqualTo("/evidence/0");
    proof.put("valueSha256","0".repeat(64));assertThat((JsonNode)method.invoke(null,groups,view)).isEmpty();
  }

  @Test void mechanicalRepairOwnershipSurvivesAFilteredReadQuestionWithoutGuessingScope() throws Exception {
    var method=OntologyReviewedComposition.class.getDeclaredMethod("nativeCorrectionGoalOwners",com.fasterxml.jackson.databind.node.ArrayNode.class);method.setAccessible(true);
    var groups=N.arrayNode();var goal=groups.addObject().put("scopeRef","scope:original");var input=goal.putObject("input");input.putArray("questions");
    var value=input.putArray("records").addObject().put("recordRef","record:dependency").putObject("value");var definition=value.putObject("definition").put("meaning","existing fact");
    var issue=value.putArray("knownIssues").addObject().put("code","ONTOLOGY_QUOTE_MISMATCH").put("fieldPath","/ontology/measures/0/evidence/0");
    var map=goal.putObject("sourceMap");map.putArray("currentValidationTargets").add("record:dependency");
    var proof=map.putObject("currentCitationDiagnostics").putObject("record:dependency").put("valueSha256",hash(definition));proof.putArray("issues").add(issue.deepCopy());
    var owners=(java.util.Map<?,?>)method.invoke(null,groups);assertThat(owners.get("record:dependency")).isSameAs(goal);
    var repeated=goal.deepCopy().put("scopeRef","scope:other");groups.add(repeated);
    assertThatThrownBy(()->method.invoke(null,groups)).hasCauseInstanceOf(IllegalArgumentException.class);groups.remove(1);
    proof.put("valueSha256","0".repeat(64));assertThatThrownBy(()->method.invoke(null,groups)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void currentMechanicalPolicyDoesNotTurnAnOldReviewQuestionIntoChangeAuthority() throws Exception {
    var method=OntologyReviewedComposition.class.getDeclaredMethod("nativeRepairMembers",com.fasterxml.jackson.databind.node.ArrayNode.class,ObjectNode.class);method.setAccessible(true);
    var groups=N.arrayNode();var goal=groups.addObject();var input=goal.putObject("input");input.putArray("questions").addObject().putArray("targetRefs").add("record:one");
    var value=input.putArray("records").addObject().put("recordRef","record:one").putObject("value");value.putArray("knownIssues");
    value.putObject("nativeRef").put("path","/ontology/metrics/0");var definition=value.putObject("definition").put("businessQuestion","existing supported question");
    var map=goal.putObject("sourceMap").put("nativeCurrentValidation","evidence-and-references");map.putObject("scopedReadingTask").put("protocolVersion","issue-guided-native-review");
    var anchor=map.putObject("nativeRecordAnchors").putObject("record:one").put("originalPreimageSha256",hash(definition)).put("originalRawSha256","a".repeat(64));
    map.putObject("nativeIssueFocus").putArray("issues").addObject().put("recordRef","record:one").put("fieldPath","/businessQuestion").put("problem","Please check, not a confirmed error").put("nativeValueSha256",hash(definition)).put("originalRawSha256","a".repeat(64));
    var view=N.objectNode();view.putObject("nativeReviews").putArray("members").addObject().put("recordRef","record:one").put("proposalRawSha256","a".repeat(64)).put("checkRawSha256","b".repeat(64)).put("nativeValueSha256",hash(definition));
    assertThat((JsonNode)method.invoke(null,groups,view)).isEmpty();
    map.remove("nativeCurrentValidation");assertThat((JsonNode)method.invoke(null,groups,view)).as("Old exact protocol keeps its previous behavior").hasSize(1);
  }

  @Test void selectableOperandNeedsExactAuthenticatedReferenceProofButOldMenuKeepsItsContract() throws Exception {
    var method=OntologyReviewedComposition.class.getDeclaredMethod("nativeOperandCandidateAllowed",ObjectNode.class,ObjectNode.class);method.setAccessible(true);
    ObjectNode map=N.objectNode().put("nativeCurrentValidation","reference-closed-claim-checks"),row=N.objectNode().put("recordRef","record:input");
    var definition=row.putObject("value").putObject("definition").put("businessMeaning","An arbitrary existing value");
    var proof=map.putObject("currentReferenceDiagnostics").putObject("record:input").put("valueSha256",hash(definition)).put("namespaceReadable",true);proof.putArray("issues");
    assertThat((boolean)method.invoke(null,map,row)).isTrue();
    proof.withArray("issues").addObject().put("code","ONTOLOGY_RECORD_REFERENCE_INVALID");assertThat((boolean)method.invoke(null,map,row)).isFalse();
    proof.putArray("issues");proof.put("namespaceReadable",false);assertThat((boolean)method.invoke(null,map,row)).isFalse();
    proof.put("namespaceReadable",true).put("valueSha256","0".repeat(64));assertThatThrownBy(()->method.invoke(null,map,row)).hasCauseInstanceOf(IllegalArgumentException.class);
    map.put("nativeCurrentValidation","evidence-and-references");assertThat((boolean)method.invoke(null,map,row)).isTrue();
  }

  @Test void currentReferenceCheckUsesFullAuthenticatedDirectoryNotOnlyTheModelMenu() throws Exception {
    var method=OntologyReviewedComposition.class.getDeclaredMethod("appendCurrentReferenceIssues",com.fasterxml.jackson.databind.node.ArrayNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,java.util.List.class);
    method.setAccessible(true);
    var groups=N.arrayNode();var goal=groups.addObject();var row=goal.putObject("input").putArray("records").addObject().put("recordRef","record:one");
    var value=row.putObject("value");value.putObject("nativeRef").put("taskRef","task:one").put("category","metrics").put("path","/ontology/metrics/0");
    value.putArray("knownIssues");var definition=value.putObject("definition");
    var ref=definition.putObject("formula").putArray("operands").addObject().put("kind","MEASURE").putObject("ref");
    ref.put("taskRef","task:one").put("category","measures").put("path","/ontology/measures/1");goal.putObject("sourceMap");
    var directory=N.objectNode();directory.putArray("records").addObject().set("nativeRef",ref.deepCopy());
    var provenance=N.objectNode();provenance.putObject("taskAuthentication").putObject("task:one").put("readable",true);
    method.invoke(null,groups,directory,provenance,N.objectNode(),java.util.List.of("record:one"));
    assertThat(value.path("knownIssues")).as("A record outside the model menu may exist in the complete captured answer").isEmpty();
    ((ObjectNode)ref).put("path","/ontology/measures/99");
    method.invoke(null,groups,directory,provenance,N.objectNode(),java.util.List.of("record:one"));
    assertThat(value.path("knownIssues")).hasSize(1);
    assertThat(value.at("/knownIssues/0/fieldPath").asText()).isEqualTo("/ontology/metrics/0/formula/operands/0/ref");
    assertThat(value.at("/definition/formula/operands/0/ref/path").asText()).isEqualTo("/ontology/measures/99");
    value.putArray("knownIssues");((ObjectNode)provenance.at("/taskAuthentication/task:one")).put("readable",false);
    method.invoke(null,groups,directory,provenance,N.objectNode(),java.util.List.of("record:one"));
    assertThat(value.path("knownIssues")).as("Missing captured answer cannot prove a record does not exist").isEmpty();
  }

  @Test void operationalTargetsDoNotShrinkTheAuthenticatedCumulativeSelection() throws Exception {
    var verifiedType=OntologyReviewedComposition.VerifiedNativeReviews.class;
    var constructor=verifiedType.getDeclaredConstructors()[0];constructor.setAccessible(true);
    var verified=constructor.newInstance(null,N.objectNode(),N.objectNode(),N.objectNode(),N.objectNode(),null,null,"a".repeat(64),java.util.List.of("record:a","record:b"));
    var contextType=OntologyReviewedComposition.NativeCurrentCorrectionContext.class;
    var contextConstructor=contextType.getDeclaredConstructor(verifiedType,com.fasterxml.jackson.databind.node.ArrayNode.class,ObjectNode.class,java.util.Map.class);
    contextConstructor.setAccessible(true);
    var context=(OntologyReviewedComposition.NativeCurrentCorrectionContext)contextConstructor.newInstance(verified,N.arrayNode(),N.objectNode(),java.util.Map.of());
    var narrowed=context.restrictCorrectionTargets(java.util.List.of("record:a"));
    var source=contextType.getDeclaredField("source");source.setAccessible(true);
    assertThat(source.get(narrowed)).as("A single operational target must keep the same cumulative authenticated parent").isSameAs(verified);
    var operation=contextType.getDeclaredMethod("operationSource");operation.setAccessible(true);
    var seeds=verifiedType.getDeclaredField("correctionSeeds");seeds.setAccessible(true);
    assertThat(seeds.get(operation.invoke(narrowed))).isEqualTo(java.util.List.of("record:a"));
    var freshView=N.objectNode().put("review","fresh authenticated findings");
    var fresh=constructor.newInstance(null,freshView,N.objectNode(),N.objectNode(),N.objectNode(),null,null,"a".repeat(64),java.util.List.of("record:a","record:b"));
    var forExecution=contextType.getMethod("forOperationalCorrections",verifiedType);var execution=forExecution.invoke(narrowed,fresh);
    var viewField=verifiedType.getDeclaredField("view");viewField.setAccessible(true);
    assertThat(viewField.get(execution)).isSameAs(freshView);
    assertThat(seeds.get(execution)).isEqualTo(java.util.List.of("record:a"));
    assertThat(seeds.get(source.get(narrowed))).isEqualTo(java.util.List.of("record:a","record:b"));
    assertThatThrownBy(()->context.restrictCorrectionTargets(java.util.List.of("record:outside"))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void currentRecheckReadsOnlySelectedCurrentValueAndBindsPreviousReceipt() throws Exception {
    var method=OntologyReviewedComposition.class.getDeclaredMethod("prepareCurrentReviewGoals",
        com.fasterxml.jackson.databind.node.ArrayNode.class,ObjectNode.class,java.util.List.class,boolean.class);
    method.setAccessible(true);
    var groups=N.arrayNode();var goal=groups.addObject().put("scopeRef","scope:one").put("initialStage","BLOCKED")
        .put("blockReason","CURRENT_NATIVE_REVIEW_ALREADY_RECORDED");
    goal.set("input",OntologyNativeReviewMaterialTest.input(3));goal.putObject("sourceMap").putObject("savedNativeProposal").put("sourceRun","historical run retained elsewhere");
    var view=N.objectNode();var previous=view.putObject("nativeReviews").putArray("members").addObject()
        .put("recordRef","record:0").put("disposition","CANDIDATE").put("proof","old exact receipt");
    var members=(com.fasterxml.jackson.databind.node.ArrayNode)view.at("/nativeReviews/members");
    members.addObject().put("recordRef","unrelated:duplicate");members.addObject().put("recordRef","unrelated:duplicate");
    view.putObject("nativeCorrections").putObject("currentDefinitions").putObject("record:0").put("meaning","current complete value");
    var original=goal.deepCopy();
    var result=(com.fasterxml.jackson.databind.node.ArrayNode)method.invoke(null,groups,view,java.util.List.of("record:0"),true);
    assertThat(result).isSameAs(groups);
    assertThat(result.at("/0/initialStage").asText()).isEqualTo("READ");
    assertThat(result.at("/0/sourceMap").has("savedNativeProposal")).as("New current reading cannot inherit saved-answer replay mode").isFalse();
    assertThat(original.at("/sourceMap").has("savedNativeProposal")).isTrue();
    assertThat(result.at("/0/input/questions")).hasSize(1);
    assertThat(result.at("/0/input/questions/0/targetRefs/0").asText()).isEqualTo("record:0");
    assertThat(result.at("/0/input/allowedChanges")).hasSize(1);
    assertThat(result.at("/0/input/allowedChanges/0/statementKinds").toString()).isEqualTo("[\"MEMBER_REVIEW\"]");
    assertThat(result.at("/0/input/records")).hasSize(3);
    assertThat(result.at("/0/input/records/0/value/definition/meaning").asText()).isEqualTo("current complete value");
    assertThat(result.at("/0/sourceMap/nativeCurrentReview/record:0/previousReviewSha256").asText())
        .isEqualTo(OntologyPublicationSupport.sha256Hex(new CanonicalJsonCodec().encodeCanonical(previous).copyToByteArray()));
    assertThat(result.at("/0/sourceMap/nativeUnreviewedScopeReadCheckOnly").asBoolean()).isTrue();
    assertThat(view.at("/nativeReviews/members/0")).isEqualTo(previous);
    assertThat(view.at("/nativeReviews/members")).hasSize(3);
    var duplicateSelected=view.deepCopy();((com.fasterxml.jackson.databind.node.ArrayNode)duplicateSelected.at("/nativeReviews/members")).add(previous.deepCopy());
    assertThatThrownBy(()->method.invoke(null,N.arrayNode().add(original.deepCopy()),duplicateSelected,java.util.List.of("record:0"),true))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->method.invoke(null,N.arrayNode().add(original),view,java.util.List.of("record:unknown"),true))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void currentReviewReplacementArchivesExactOldReceiptAndItsIssuesOnly() throws Exception {
    var method=OntologyReviewedComposition.class.getDeclaredMethod("retireCurrentNativeReview",ObjectNode.class,String.class,ObjectNode.class,String.class);
    method.setAccessible(true);
    var layer=N.objectNode();var members=layer.putArray("members");
    var old=members.addObject().put("recordRef","record:0").put("proof","old review");
    var sibling=members.addObject().put("recordRef","record:other").put("proof","sibling");
    layer.putArray("detectedIssues").addObject().put("recordRef","record:0").put("problem","old precise issue");
    layer.withArray("detectedIssues").addObject().put("recordRef","record:other").put("problem","other issue");
    var marker=N.objectNode().put("previousReviewSha256",OntologyPublicationSupport.sha256Hex(new CanonicalJsonCodec().encodeCanonical(old).copyToByteArray()))
        .put("valueSha256","a".repeat(64));
    var wrong=marker.deepCopy().put("previousReviewSha256","b".repeat(64));var before=layer.deepCopy();
    assertThatThrownBy(()->method.invoke(null,layer,"record:0",wrong,"a".repeat(64))).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThat(layer).isEqualTo(before);
    assertThatThrownBy(()->method.invoke(null,layer,"record:0",marker,"c".repeat(64))).hasCauseInstanceOf(IllegalArgumentException.class);
    method.invoke(null,layer,"record:0",marker,"a".repeat(64));
    assertThat(layer.path("members")).containsExactly(sibling);
    assertThat(layer.at("/reviewHistory/0/member")).isEqualTo(old);
    assertThat(layer.at("/reviewHistory/0/detectedIssues")).hasSize(1);
    assertThat(layer.path("detectedIssues")).hasSize(1);
    assertThat(layer.at("/detectedIssues/0/recordRef").asText()).isEqualTo("record:other");
    assertThatThrownBy(()->method.invoke(null,layer,"record:0",marker,"a".repeat(64))).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void unreviewedScopeUsesCurrentDefinitionsWithoutRedispatchingInheritedScopes() throws Exception {
    var method=OntologyReviewedComposition.class.getDeclaredMethod("prepareUnreviewedCurrentGoals",
        com.fasterxml.jackson.databind.node.ArrayNode.class,com.fasterxml.jackson.databind.node.ArrayNode.class,ObjectNode.class,boolean.class);
    method.setAccessible(true);
    var previous=N.arrayNode();previous.addObject().put("scopeRef","scope:already-read");
    var pending=N.arrayNode();var inherited=pending.addObject().put("scopeRef","scope:already-read").put("initialStage","READ");
    var oldRow=inherited.putObject("input").putArray("records").addObject().put("recordRef","record:one");
    oldRow.putObject("value").putObject("definition").put("meaning","old");
    var goal=pending.addObject().put("scopeRef","scope:new").put("initialStage","READ");
    var row=goal.putObject("input").putArray("records").addObject().put("recordRef","record:one");
    row.putObject("value").putObject("definition").put("meaning","old");
    var view=N.objectNode();view.putObject("nativeCorrections").putObject("currentDefinitions")
        .putObject("record:one").put("meaning","genuine accepted current value");
    var before=pending.get(1).path("input");var result=(com.fasterxml.jackson.databind.node.ArrayNode)method.invoke(null,previous,pending,view,true);
    assertThat(result.at("/0/initialStage").asText()).isEqualTo("BLOCKED");
    assertThat(result.at("/0/blockReason").asText()).isEqualTo("CURRENT_NATIVE_REVIEW_ALREADY_RECORDED");
    assertThat(result.at("/0/input/records/0/value/definition/meaning").asText()).isEqualTo("genuine accepted current value");
    assertThat(result.at("/1/initialStage").asText()).isEqualTo("READ");
    assertThat(result.at("/1/sourceMap/nativeUnreviewedScopeReadCheckOnly").asBoolean()).as("Pending review must not spend inherited correction rounds again").isTrue();
    assertThat(result.at("/1/input/records/0/value/definition/meaning").asText()).isEqualTo("genuine accepted current value");
    assertThat(result).as("Fresh operation-owned goals must not duplicate the full source-bearing tree").isSameAs(pending);
    assertThat(result.at("/1/input")).isSameAs(before) ;
    assertThat(previous).hasSize(1);
    var missing=N.arrayNode().add(pending.get(1));
    assertThatThrownBy(()->method.invoke(null,previous,missing,view,true)).hasCauseInstanceOf(IllegalArgumentException.class);
    var repeated=pending.deepCopy().add(pending.get(1));
    assertThatThrownBy(()->method.invoke(null,previous,repeated,view,true)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void sameTaskAddressInDifferentRunsRetainsBothAuthenticatedOwners() throws Exception {
    Method method=OntologyReviewedComposition.class.getDeclaredMethod("putNativeTaskOwner",java.util.Map.class,String.class,String.class);
    method.setAccessible(true);java.util.Map<String,String> owners=new java.util.TreeMap<>();
    String one="analysis-run:"+"1".repeat(64),two="analysis-run:"+"2".repeat(64);
    method.invoke(null,owners,"task:same-check",one);method.invoke(null,owners,"task:same-check",two);
    method.invoke(null,owners,"task:same-check",one);
    assertThat(owners).hasSize(2);assertThat(owners.values()).containsExactlyInAnyOrder(one,two);
    assertThatThrownBy(()->method.invoke(null,owners,"task:same-check","not-a-run")).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void currentContinuationDefersOnlyUnselectedTargetsAndNoPhysicalWork() throws Exception {
    Method method=OntologyReviewedComposition.class.getDeclaredMethod("verifyCurrentTargetDeferral",boolean.class,ObjectNode.class);
    method.setAccessible(true);
    ObjectNode report=N.objectNode().put("modelStarts",0).put("newModelStarts",0).put("startAttempts",0).put("unknownStarts",0);
    for(String field:java.util.List.of("tasks","sessions","supplements"))report.putArray(field);
    report.putArray("dispositions").addObject().put("scopeRef","scope:background").put("state","NOT_SELECTED_FOR_CURRENT_REPAIR");
    method.invoke(null,true,report);
    assertThatThrownBy(()->method.invoke(null,false,report)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode hidden=report.deepCopy().put("startAttempts",1);
    assertThatThrownBy(()->method.invoke(null,true,hidden)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode task=report.deepCopy();task.withArray("tasks").add("task:unexpected");
    assertThatThrownBy(()->method.invoke(null,true,task)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void frozenRepresentationSelectionIsSharedByPreparationAndReplay() throws Exception {
    var method=OntologyRefinementMaterial.class.getDeclaredMethod("withNativeRepairRepresentation",
        com.fasterxml.jackson.databind.node.ArrayNode.class,String.class);
    var original=N.arrayNode();var group=original.addObject();group.putObject("input").put("scopeRef","scope:neutral");
    group.putObject("sourceMap").putObject("scopedReadingTask").put("protocolVersion","issue-guided-native-review");
    var copy=original.deepCopy();
    assertThat(method.invoke(null,original,null)).isEqualTo(copy);
    var selected=(com.fasterxml.jackson.databind.node.ArrayNode)method.invoke(null,original,"referenced-source-context");
    assertThat(selected).as("An operation-owned selection must not copy the full source-bearing goal tree").isSameAs(original);
    assertThat(selected.at("/0/sourceMap/nativeRepairRepresentation").asText()).isEqualTo("referenced-source-context");
    assertThat(selected.at("/0/input")).isSameAs(group.path("input"));
    var restored=original.deepCopy();((ObjectNode)restored.at("/0/sourceMap")).remove("nativeRepairRepresentation");
    assertThat(restored).isEqualTo(copy);
    assertThatThrownBy(()->method.invoke(null,original,"unknown")).hasCauseInstanceOf(IllegalArgumentException.class);
    var legacy=original.deepCopy();((ObjectNode)legacy.at("/0/sourceMap/scopedReadingTask")).put("protocolVersion","scoped-live-v2");
    assertThatThrownBy(()->method.invoke(null,legacy,"referenced-source-context")).hasCauseInstanceOf(IllegalArgumentException.class);
    var mixed=copy.deepCopy();mixed.add(legacy.get(0));var mixedBefore=mixed.deepCopy();
    assertThatThrownBy(()->method.invoke(null,mixed,"referenced-source-context")).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThat(mixed).as("Reject the whole invalid selection before changing any goal registration").isEqualTo(mixedBefore);
  }

  @Test void mappedRepairEvidenceKeepsOldRequestsAndScopesAliasesByRecordTask() throws Exception {
    ObjectNode before=relation();before.putArray("evidence").addObject().put("sourceRef","S7").put("quote","unverified old quotation");
    ((ObjectNode)before.path("carrier")).putObject("context").put("sourceRef","S7");
    ObjectNode wire=policy(before,"relations","/ontology/relations/0","/toEntityRef");
    wire.withArray("allowedFieldPaths").add("/evidence/0");
    ObjectNode input=repairInput(before);((ObjectNode)input.at("/allowedChanges/0")).withArray("fields").add("/evidence/0");
    wire.putArray("citationUnits").addObject().put("unitRef","unit:one").put("sourceRef","source:one")
        .put("bodySha256",OntologyPublicationSupport.sha256Hex(input.at("/sourceUnits/0/text").asText().getBytes(java.nio.charset.StandardCharsets.UTF_8)))
        .put("startLine",1).put("endLine",1);
    ObjectNode sibling=(ObjectNode)input.at("/records/3");
    ((ObjectNode)sibling.path("nativeRef")).put("taskRef","local:other");
    ((ObjectNode)wire.at("/endpointCandidates/1/nativeRef")).put("taskRef","local:other");
    ((ObjectNode)sibling.path("value")).putArray("evidence").addObject().put("sourceRef","S7");
    ((com.fasterxml.jackson.databind.node.ArrayNode)input.path("sourceUnits")).addObject().put("sourceRef","source:two").put("text","Other neutral source.");
    ((com.fasterxml.jackson.databind.node.ArrayNode)input.path("codeUnits")).addObject().put("unitRef","unit:two").put("sourceRef","source:two").put("startLine",1).put("endLine",1);
    for(int i=0;i<20;i++) ((com.fasterxml.jackson.databind.node.ArrayNode)input.path("codeUnits")).addObject()
        .put("unitRef","unit:registered-neutral-continuous-source-"+i).put("sourceRef","source:one").put("startLine",1).put("endLine",1);
    var citationUnits=wire.putArray("citationUnits");
    for(JsonNode unit:input.path("codeUnits")) {
      String body="source:two".equals(unit.path("sourceRef").asText())?"Other neutral source.":input.at("/sourceUnits/0/text").asText();
      var row=citationUnits.addObject();row.setAll((ObjectNode)unit);row.put("bodySha256",OntologyPublicationSupport.sha256Hex(body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }
    ObjectNode map=repairMap(wire,"CORRECT","repair:one");
    var aliases=map.putObject("nativeSourceAliases");aliases.putObject("local:neutral").put("S7","unit:one");aliases.putObject("local:other").put("S7","unit:two");
    var codec=new CanonicalJsonCodec();var old=OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,map);
    assertThat(codec.parseStrictJson(old.request().untrustedInputJson()).has("citationContexts")).isFalse();
    ObjectNode mapped=map.deepCopy().put("nativeRepairRepresentation","referenced-source-context");
    var prepared=OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,mapped);
    JsonNode sent=codec.parseStrictJson(prepared.request().untrustedInputJson());
    assertThat(sent.path("citationContexts")).as("Actual model input needs the exact old-id-to-unit bridge").hasSize(2);
    assertThat(sent.at("/citationContexts/0/unitRef").asText()).isEqualTo("unit:one");
    assertThat(sent.at("/citationContexts/1/unitRef").asText()).isEqualTo("unit:two");
    assertThat(sent.at("/citationContexts/0/status").asText()).isEqualTo("SOURCE_IDENTITY_ONLY");
    assertThat(sent.at("/citationContexts/0/fieldPaths")).hasSize(2);
    assertThat(prepared.request().systemInstructions()).contains("citationContexts");
    assertThat(sent.path("records")).isEqualTo(input.path("records"));
    assertThat(sent.path("sourceUnits")).isEqualTo(input.path("sourceUnits"));
    assertThat(prepared.schema().has("$defs")).isTrue();
    assertThat(prepared.request().outputJsonSchema().size()).isLessThan(old.request().outputJsonSchema().size());
    assertThat(inlineSharedSchema(prepared.schema(),prepared.schema().path("$defs"))).isEqualTo(old.schema());
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CORRECT",(ObjectNode)sent,mapped).request()).isEqualTo(prepared.request());
    ObjectNode forged=(ObjectNode)sent.deepCopy();((ObjectNode)forged.at("/citationContexts/0")).put("unitRef","unit:two");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CORRECT",forged,mapped)).hasMessageContaining("context differs");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CORRECT",(ObjectNode)sent,map)).hasMessageContaining("without frozen selection");
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,map).request()).isEqualTo(old.request());
    ((ObjectNode)mapped.at("/nativeSourceAliases/local:other")).put("S7","unit:not-provided");
    var unavailable=codec.parseStrictJson(OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,mapped).request().untrustedInputJson());
    assertThat(unavailable.at("/citationContexts/1/status").asText()).isEqualTo("SOURCE_UNIT_NOT_PROVIDED");
    assertThat(unavailable.at("/citationContexts/1").has("unitRef")).isFalse();
    mapped.put("nativeRepairRepresentation","unknown");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,mapped)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void nativeEndpointSelectionRestoresTypedReferenceAndKeepsOtherFields() throws Exception {
    ObjectNode before = relation(), wire = policy(before, "relations", "/ontology/relations/0", "/toEntityRef");
    ObjectNode original = before.deepCopy();
    ObjectNode changes = N.objectNode().put("/toEntityRef", "object:two");
    ObjectNode after = apply(wire, before, changes);
    assertThat(after.path("toEntityRef")).isEqualTo(wire.at("/endpointCandidates/1/nativeRef"));
    assertThat(after.path("fromEntityRef")).isEqualTo(before.path("fromEntityRef"));
    assertThat(after.path("carrier")).isEqualTo(before.path("carrier"));
    assertThat(after.path("conditions")).isEqualTo(before.path("conditions"));
    assertThat(before).isEqualTo(original);
    assertThat(wire.path("originalPreimageSha256")).isEqualTo(wire.path("currentPreimageSha256"));
    assertThat(apply(wire, before, changes)).isEqualTo(after);
  }

  @Test void nativeRepairRejectsStaleBeforeUnknownEndpointAndUnauthorizedFields() throws Exception {
    ObjectNode before = relation(), wire = policy(before, "relations", "/ontology/relations/0", "/toEntityRef");
    ObjectNode stale = before.deepCopy().put("meaning", "changed since preparation");
    assertThatThrownBy(() -> apply(wire, stale, N.objectNode().put("/toEntityRef", "object:two")))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> apply(wire, before, N.objectNode().put("/toEntityRef", "outside:menu")))
        .hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode extra = N.objectNode().put("/toEntityRef", "object:two").put("/meaning", "unapproved change");
    assertThatThrownBy(() -> apply(wire, before, extra)).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode parent = N.objectNode(); parent.set("/carrier", N.objectNode());
    assertThatThrownBy(() -> apply(wire, before, parent)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void missingMeasureReferenceSelectionCannotRewriteFormulaOrOtherOperands() throws Exception {
    ObjectNode before=N.objectNode().put("businessQuestion","one row amount").put("unit","currency");
    var formula=before.putObject("formula").put("operator","MULTIPLY");var operands=formula.putArray("operands");
    ObjectNode quantity=entity("/ontology/measures/0").put("category","measures");
    ObjectNode missing=entity("/ontology/measures/9").put("category","measures");
    ObjectNode price=entity("/ontology/measures/1").put("category","measures");
    operands.addObject().put("kind","MEASURE").set("ref",quantity);operands.addObject().put("kind","MEASURE").set("ref",missing);
    String path="/formula/operands/1/ref";
    ObjectNode wire=policy(before,"metrics","/ontology/metrics/0",path);wire.putArray("endpointCandidates");
    wire.putArray("operandCandidates").addObject().put("fieldPath",path).put("recordRef","measure:price").set("nativeRef",price);
    ObjectNode input=repairInput(before);ObjectNode metric=(ObjectNode)input.at("/records/0");metric.put("category","metrics");
    metric.set("nativeRef",entity("/ontology/metrics/0").put("category","metrics"));
    var records=(com.fasterxml.jackson.databind.node.ArrayNode)input.path("records");
    var quantityRow=records.addObject().put("recordRef","measure:quantity").put("category","measures");quantityRow.set("nativeRef",quantity);quantityRow.putObject("value").put("businessName","row quantity");
    var priceRow=records.addObject().put("recordRef","measure:price").put("category","measures");priceRow.set("nativeRef",price);priceRow.putObject("value").put("businessName","row unit price");
    ((ObjectNode)input.at("/allowedChanges/0")).putArray("fields").add(path);
    var request=OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,repairMap(wire,"CORRECT","repair:one"));
    assertThat(request.schema().at("/properties/questionAnswers/properties/issue:one/properties/items/items/properties/statement/properties/changes/properties/~1formula~1operands~11~1ref/enum")).contains(N.textNode("measure:price"));
    ObjectNode missingDefinition=input.deepCopy();((com.fasterxml.jackson.databind.node.ArrayNode)missingDefinition.path("records")).remove(records.size()-1);
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CORRECT",missingDefinition,repairMap(wire,"CORRECT","repair:one"))).hasMessageContaining("measure definition");
    ObjectNode after=apply(wire,before,N.objectNode().put(path,"measure:price"));
    assertThat(after.at(path)).isEqualTo(price);
    assertThat(after.at("/formula/operator")).isEqualTo(formula.path("operator"));
    assertThat(after.at("/formula/operands/0")).isEqualTo(operands.get(0));
    assertThat(after.at("/formula/operands/1/kind").asText()).isEqualTo("MEASURE");
    assertThatThrownBy(()->apply(wire,before,N.objectNode().put(path,"measure:missing"))).hasCauseInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->apply(wire,before,N.objectNode().put(path,"measure:price").put("/formula/operator","SUM"))).hasCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode wrong=wire.deepCopy();((ObjectNode)wrong.at("/operandCandidates/0/nativeRef")).put("taskRef","local:other");
    assertThatThrownBy(()->apply(wrong,before,N.objectNode().put(path,"measure:price"))).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void quantityDescriptionRepairKeepsFormulaUnitAndRepeatedOperands() throws Exception {
    ObjectNode before = N.objectNode().put("businessQuestion", "A saved question").put("unit", "piece").put("currency", "CNY");
    before.putObject("formula").put("operator", "ADD").putArray("operands").add("quantity:one").add("quantity:one");
    before.putArray("filters").add("approved");
    ObjectNode after = apply(policy(before, "metrics", "/ontology/metrics/0", "/businessQuestion"), before,
        N.objectNode().put("/businessQuestion", "A corrected neutral question"));
    assertThat(after.path("formula")).isEqualTo(before.path("formula"));
    assertThat(after.path("unit")).isEqualTo(before.path("unit"));
    assertThat(after.path("currency")).isEqualTo(before.path("currency"));
    assertThat(after.path("filters")).isEqualTo(before.path("filters"));
    assertThatThrownBy(() -> apply(policy(before, "metrics", "/ontology/metrics/0", "/businessQuestion"), before,
        N.objectNode().put("/businessQuestion", "changed").put("/formula/operator", "SUM")))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void nativeRepairRequestAndIndependentCheckUseOneEndpointSelection() throws Exception {
    ObjectNode before = relation(), wire = policy(before, "relations", "/ontology/relations/0", "/toEntityRef");
    ObjectNode input = repairInput(before), map = repairMap(wire, "CORRECT", "repair:one");
    OntologyRefinementInput.PreparedRead prepared;
    try { prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, map); }
    catch (IllegalArgumentException unsupported) { throw new AssertionError("Native endpoint repair must reach its actual closed request", unsupported); }
    ObjectNode proposal = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-response").put("taskRef", "repair:one");
    ObjectNode answer = proposal.putObject("questionAnswers").putObject("issue:one").put("outcome", "PROPOSE");
    answer.putArray("missingSources");
    ObjectNode statement = answer.putArray("items").addObject().put("mode", "NEW_STATEMENT").putObject("statement")
        .put("kind", "NATIVE_REPAIR").put("targetRef", "record:neutral").put("scope", "one registered operation");
    statement.putObject("changes").put("/toEntityRef", "object:two");
    statement.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
    var parsed = OntologyRefinementMaterial.parseScopedLive(prepared, new CanonicalJsonCodec().encodeCanonical(proposal));
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(prepared, parsed)).isEmpty();
    assertThat(new String(prepared.request().untrustedInputJson().copyToByteArray(), java.nio.charset.StandardCharsets.UTF_8))
        .doesNotContain("originalRawSha256", "stableIdentity");
    ObjectNode check = input.deepCopy().put("taskRef", "check:one");
    check.remove(java.util.List.of("priorProposal", "errors", "lockedRecordRefs"));
    check.set("actualProposal", proposal); check.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    var checkPrepared = OntologyRefinementMaterial.prepareScopedLive("CHECK", check, repairMap(wire, "CHECK", "check:one"));
    assertThat(checkPrepared.request().taskKind()).isEqualTo("ONTOLOGY_SCOPED_CHECK");
    ObjectNode wrong = proposal.deepCopy();
    ((ObjectNode) wrong.at("/questionAnswers/issue:one/items/0/statement/changes")).put("/toEntityRef", "outside:menu");
    assertThatThrownBy(() -> OntologyRefinementMaterial.parseScopedLive(prepared, new CanonicalJsonCodec().encodeCanonical(wrong)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test void nativeRepairRunsProtectedLoopAndReopensSavedPair() throws Exception { nativeRepairLoopFixture(false); }
  @Test void nativeRepairWithoutIndependentEvidenceCannotBeAdopted() throws Exception { nativeRepairLoopFixture(true); }
  @Test void mappedRepairRunsActualProviderCheckAndSavedAuthentication() throws Exception { nativeRepairLoopFixture(false,true); }
  @Test void completeSourceContextSelectionSurvivesCorrectionCheckAndSavedAuthentication() throws Exception { nativeRepairLoopFixture(false,false,true); }

  @Test void numberedReviewSurvivesActualLoopAdoptionAndSavedSourceAuthentication() throws Exception { nativeRepairLoopFixture(false,false,false,true,false,true); }
  @Test void wholeRecordReviewSurvivesLoopAdoptionAndSavedAuthentication() throws Exception { nativeRepairLoopFixture(false,false,false,true,false); }
  @Test void unresolvedWholeRecordCannotReplaceTheEffectiveTarget() throws Exception { nativeRepairLoopFixture(false,false,false,true,true); }

  private void nativeRepairLoopFixture(boolean missingCheckEvidence) throws Exception {
    nativeRepairLoopFixture(missingCheckEvidence,false);
  }
  private void nativeRepairLoopFixture(boolean missingCheckEvidence,boolean mapped) throws Exception {
    nativeRepairLoopFixture(missingCheckEvidence,mapped,false);
  }
  private void nativeRepairLoopFixture(boolean missingCheckEvidence,boolean mapped,boolean completeSourceContext) throws Exception {
    nativeRepairLoopFixture(missingCheckEvidence,mapped,completeSourceContext,false,false);
  }
  private void nativeRepairLoopFixture(boolean missingCheckEvidence,boolean mapped,boolean completeSourceContext,boolean wholeRecord,boolean openRecord) throws Exception {
    nativeRepairLoopFixture(missingCheckEvidence,mapped,completeSourceContext,wholeRecord,openRecord,false);
  }
  private void nativeRepairLoopFixture(boolean missingCheckEvidence,boolean mapped,boolean completeSourceContext,boolean wholeRecord,boolean openRecord,boolean numbered) throws Exception {
    ObjectNode before = relation(), wire = policy(before, "relations", "/ontology/relations/0", "/toEntityRef");
    var run = org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "d".repeat(64));
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(directory, run, "ontology-refinement");
    var shared = store.bindOntologyReadingBudget("a".repeat(64), java.util.List.of("entry:neutral"), 2, 1);
    var calls = new java.util.concurrent.atomic.AtomicInteger();
    var codec = new CanonicalJsonCodec();
    org.sourceanalysis.app.adapter.provider.StructuredModelProvider provider = new org.sourceanalysis.app.adapter.provider.StructuredModelProvider() {
      public org.sourceanalysis.app.adapter.provider.StructuredModelResponse generate(org.sourceanalysis.app.adapter.provider.StructuredModelRequest request) { throw new AssertionError("capture required"); }
      public org.sourceanalysis.app.adapter.provider.StructuredModelResponse generate(org.sourceanalysis.app.adapter.provider.StructuredModelRequest request,
          java.util.function.Consumer<org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture> capture) {
        calls.incrementAndGet(); ObjectNode actual = (ObjectNode) codec.parseStrictJson(request.untrustedInputJson());
        assertThat(actual.has("citationContexts")).isEqualTo(mapped||completeSourceContext||wholeRecord);
        ObjectNode response = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-response").put("taskRef", request.taskId());
        if (request.taskKind().equals("ONTOLOGY_SCOPED_CHECK")) {
          var reviews = response.putObject("atomicReviews");
          for (var atom : actual.path("atoms")) reviews.putObject(atom.path("atomRef").asText()).put("decision", "ACCEPT")
              .put("reason", "Independent neutral endpoint review").putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
          if (missingCheckEvidence) reviews.elements().forEachRemaining(review -> ((ObjectNode) review).putArray("evidence"));
          response.putObject("unansweredRequirements").putArray("issue:one");
          if(wholeRecord) {
            var whole=response.putObject("recordReview").put("recordRef","record:neutral").put("valueSha256",actual.at("/currentRecord/valueSha256").asText())
                .put("decision",openRecord?"REJECT":"ACCEPT").put("reason","Independent whole current-record check");
            whole.putObject("knownIssueDispositions");
            whole.putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
            var remaining=whole.putArray("remainingIssues");
            if(openRecord)remaining.addObject().put("fieldPath","/conditions/0").put("problemCode","BUSINESS_RULE").put("problem","A separate condition has not been corrected");
          }
        } else {
          var answer = response.putObject("questionAnswers").putObject("issue:one").put("outcome", "PROPOSE"); answer.putArray("missingSources");
          var statement = answer.putArray("items").addObject().put("mode", "NEW_STATEMENT").putObject("statement")
              .put("kind", "NATIVE_REPAIR").put("targetRef", "record:neutral").put("scope", "registered operation");
          statement.putObject("changes").put("/toEntityRef", "object:two");
          statement.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
        }
        var raw = codec.encodeCanonical(response); capture.accept(org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.fromActual(raw));
        return new org.sourceanalysis.app.adapter.provider.StructuredModelResponse(raw,
            new org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1("scripted", "luna", "low", "neutral"));
      }
    };
    var goals = N.arrayNode(); var goal = goals.addObject().put("scopeRef", "scope:neutral").put("initialStage", "CORRECT")
        .put("stableIdentity", wire.path("stableIdentity").asText()).put("nextRound", 1);
    goal.set("input", repairInput(before)); goal.set("sourceMap", repairMap(wire, "CORRECT", "repair:one"));
    if(mapped||completeSourceContext) {
      ((ObjectNode)goal.path("sourceMap")).put(mapped?"nativeRepairRepresentation":"nativeReadingRepresentation","referenced-source-context");
      ((ObjectNode)goal.path("sourceMap")).putArray("supplementAuthorization");
      ((ObjectNode)goal.path("sourceMap")).putObject("supplementUnits");
    }
    if(wholeRecord) {
      ((ObjectNode)goal.path("sourceMap")).put("nativeReadingRepresentation",numbered?OntologyNativeReadingHandoff.NUMBERED_USE_CONTEXT_REPRESENTATION:OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
      ((ObjectNode)goal.path("input")).putArray("knownIssues");
      var context=((ObjectNode)goal.path("input")).putObject("taskContexts").putObject("local:neutral");
      context.putObject("entityAliases");context.putObject("endpointScopes");context.putObject("relationBindings");context.putArray("businessUses");
    }
    var refiner = new OntologyBusinessRefiner(provider,
        new org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor(1, java.util.Map.of("ontology-refinement", 1)), store);
    ObjectNode report;
    try { report = new OntologyRecordCorrectionLoop(store).executeScopedLive(run,
        new OntologyRefinementInput.Scope("neutral", java.util.List.of("local:neutral")),
        new OntologyRefinementInput.Budget("neutral", 2, 1, 0), shared, refiner, goals, 2); }
    catch (IllegalArgumentException missing) { throw new AssertionError("Native repair must use the real Loop, independent CHECK and saved store", missing); }
    assertThat(calls).hasValue(2);
    if (!missingCheckEvidence && !openRecord) assertThat(report.at("/dispositions/0/state").asText()).isEqualTo("CHECKED");
    if(openRecord)assertThat(report.at("/dispositions/0/state").asText()).isEqualTo("UNRESOLVED");
    assertThat(OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, run, goals, report)).hasSize(1);
    assertThat(calls).hasValue(2);
    assertThat(store.ontologyRefinementRecordAttemptSnapshot(wire.path("stableIdentity").asText(), 3).path("usedAttempts").asInt()).isEqualTo(1);
    ObjectNode view = N.objectNode(), effective = view.putObject("effectiveCatalog");
    ObjectNode projected = before.deepCopy().put("id", "record:neutral").put("kind", "relations")
        .put("from", "object:zero").put("fromRef", "object:zero").put("to", "object:one").put("toRef", "object:one");
    ObjectNode sibling = projected.deepCopy().put("id", "record:sibling").put("meaning", "another independent role");
    effective.putArray("records").add(projected).add(sibling); effective.putArray("relations").add(projected.deepCopy()).add(sibling.deepCopy());
    var sessions = OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, run, goals, report);
    var authenticate = OntologyReviewedComposition.class.getDeclaredMethod("authenticateLiveReading", ObjectNode.class, java.util.Map.class, java.util.Map.class, String.class);
    authenticate.setAccessible(true);
    var sourceBodies = java.util.Map.of("source:one", repairInput(before).at("/sourceUnits/0/text").asText());
    var sourceUnits = java.util.Map.of("unit:one", (ObjectNode) repairInput(before).at("/codeUnits/0"));
    for (var row : sessions.at("/0/readings")) {
      assertThat(authenticate.invoke(null, row, sourceBodies, sourceUnits, wire.path("sourceBasisKey").asText())).isNotNull();
      assertThatThrownBy(() -> authenticate.invoke(null, row, sourceBodies, sourceUnits, "snapshot:wrong"))
          .hasCauseInstanceOf(IllegalArgumentException.class);
    }
    try { OntologyReviewedComposition.projectNativeFieldCorrections(view, goals, sessions); }
    catch (IllegalArgumentException missing) { throw new AssertionError("Accepted native endpoint repair must reach the adopted current view", missing); }
    if (missingCheckEvidence || openRecord) {
      assertThat(view.at("/effectiveCatalog/records/0/toRef").asText()).isEqualTo("object:one");
      assertThat(view.at("/nativeCorrections/amendments")).isEmpty();
      assertThat(view.at("/nativeCorrections/candidates/0/disposition").asText()).isEqualTo("ISOLATED"); return;
    }
    assertThat(view.at("/effectiveCatalog/records/0/toRef").asText()).isEqualTo("object:two");
    assertThat(view.at("/effectiveCatalog/relations/0/toEntityRef")).isEqualTo(wire.at("/endpointCandidates/1/nativeRef"));
    assertThat(view.at("/effectiveCatalog/records/1")).isEqualTo(sibling);
    assertThat(view.at("/nativeCorrections/currentDefinitions/record:neutral/toEntityRef")).isEqualTo(wire.at("/endpointCandidates/1/nativeRef"));
    assertThat(view.at("/nativeCorrections/amendments/0/disposition").asText()).isEqualTo("ADOPTED");
  }

  @Test void citationRepairFetchesAuthenticatedContinuousLinesAndKeepsBusinessValues() throws Exception {
    ObjectNode before = relation();
    before.putArray("evidence").addObject().put("sourceRef", "old:alias").put("quote", "old incorrect quotation")
        .put("contextBefore", "old context").put("contextAfter", "old context");
    ObjectNode wire = policy(before, "relations", "/ontology/relations/0", "/evidence/0");
    String body = "first line\nactual reference line\nlast line";
    ObjectNode sources = N.objectNode(); sources.putArray("sourceUnits").addObject().put("sourceRef", "source:one").put("text", body);
    sources.putArray("codeUnits").addObject().put("unitRef", "unit:one").put("sourceRef", "source:one").put("startLine", 1).put("endLine", 3);
    wire.putArray("citationUnits").addObject().put("unitRef", "unit:one").put("sourceRef", "source:one")
        .put("bodySha256", OntologyPublicationSupport.sha256Hex(body.getBytes(java.nio.charset.StandardCharsets.UTF_8))).put("startLine", 1).put("endLine", 3);
    ObjectNode changes = N.objectNode(); changes.putObject("/evidence/0").put("unitRef", "unit:one").put("startLine", 2).put("endLine", 2);
    ObjectNode after = applyWithSources(wire, before, changes, sources);
    assertThat(after.at("/evidence/0/quote").asText()).isEqualTo("actual reference line");
    assertThat(after.at("/evidence/0/sourceRef").asText()).isEqualTo("source:one");
    assertThat(after.path("carrier")).isEqualTo(before.path("carrier"));
    assertThat(before.at("/evidence/0/quote").asText()).isEqualTo("old incorrect quotation");
    ObjectNode drifted = sources.deepCopy(); ((ObjectNode) drifted.at("/sourceUnits/0")).put("text", "forged text");
    assertThatThrownBy(() -> applyWithSources(wire, before, changes, drifted)).hasCauseInstanceOf(IllegalArgumentException.class);
    ((ObjectNode) changes.path("/evidence/0")).put("unitRef", "unit:foreign");
    assertThatThrownBy(() -> applyWithSources(wire, before, changes, sources)).hasCauseInstanceOf(IllegalArgumentException.class);
    ((ObjectNode) changes.path("/evidence/0")).put("unitRef", "unit:one").put("endLine", 99);
    assertThatThrownBy(() -> applyWithSources(wire, before, changes, sources)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode applyWithSources(ObjectNode wire, ObjectNode before, ObjectNode changes, ObjectNode sources) throws Exception {
    Method open = OntologyRecordCorrectionPolicy.class.getMethod("reopenNativeRepair", ObjectNode.class);
    Object target;
    try { target = open.invoke(null, wire); }
    catch (java.lang.reflect.InvocationTargetException missing) { throw new AssertionError("Native citation repair needs a bounded source permission", missing); }
    Method apply;
    try { apply = target.getClass().getMethod("applyWithSources", ObjectNode.class, ObjectNode.class, ObjectNode.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("Citation text must be fetched from authenticated units by the program", absent); }
    return (ObjectNode) apply.invoke(target, before, changes, sources);
  }

  @Test void nativeCitationProposalSelectsLinesRatherThanSupplyingQuoteText() {
    ObjectNode before = relation();
    before.putArray("evidence").addObject().put("sourceRef", "old:alias").put("quote", "old quotation").put("contextBefore", "").put("contextAfter", "");
    ObjectNode wire = policy(before, "relations", "/ontology/relations/0", "/evidence/0");
    ObjectNode input = repairInput(before);
    String source = input.at("/sourceUnits/0/text").asText();
    wire.putArray("citationUnits").addObject().put("unitRef", "unit:one").put("sourceRef", "source:one")
        .put("bodySha256", OntologyPublicationSupport.sha256Hex(source.getBytes(java.nio.charset.StandardCharsets.UTF_8))).put("startLine", 1).put("endLine", 1);
    ((ObjectNode) input.at("/allowedChanges/0")).putArray("fields").add("/evidence/0");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, repairMap(wire, "CORRECT", "repair:one"));
    ObjectNode proposal = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-response").put("taskRef", "repair:one");
    var answer = proposal.putObject("questionAnswers").putObject("issue:one").put("outcome", "PROPOSE"); answer.putArray("missingSources");
    var statement = answer.putArray("items").addObject().put("mode", "NEW_STATEMENT").putObject("statement")
        .put("kind", "NATIVE_REPAIR").put("targetRef", "record:neutral").put("scope", "registered source");
    statement.putObject("changes").putObject("/evidence/0").put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
    statement.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
    ObjectNode parsed;
    try { parsed = OntologyRefinementMaterial.parseScopedLive(prepared, new CanonicalJsonCodec().encodeCanonical(proposal)); }
    catch (IllegalArgumentException absent) { throw new AssertionError("Native citation request must accept only an authorized source locator", absent); }
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(prepared, parsed)).isEmpty();
    ((ObjectNode) statement.at("/changes/~1evidence~10")).put("quote", "model-invented text");
    assertThatThrownBy(() -> OntologyRefinementMaterial.parseScopedLive(prepared, new CanonicalJsonCodec().encodeCanonical(proposal)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  static ObjectNode repairInput(ObjectNode before) {
    ObjectNode input = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-repair")
        .put("taskRef", "repair:one").put("scopeRef", "scope:neutral").put("sourceBasis", "source:neutral");
    input.putArray("records").addObject().put("recordRef", "record:neutral").put("category", "relations").set("value", before.deepCopy());
    for (int index = 0; index <= 2; index++) {
      ObjectNode row = ((com.fasterxml.jackson.databind.node.ArrayNode) input.path("records")).addObject()
          .put("recordRef", index == 0 ? "object:zero" : index == 1 ? "object:one" : "object:two").put("category", "objects");
      row.putObject("value").put("businessName", "Registered object " + index).put("identity", "Independent neutral identity " + index);
      row.set("nativeRef", entity("/ontology/entities/" + index));
    }
    ((ObjectNode) input.at("/records/0")).set("nativeRef", N.objectNode().put("taskRef", "local:neutral").put("category", "relations").put("path", "/ontology/relations/0"));
    var question = input.putArray("questions").addObject().put("questionRef", "issue:one").put("problem", "The endpoint disagrees with the selected role");
    question.putArray("targetRefs").add("record:neutral"); question.putArray("requestedFacets").add("NATIVE_REPAIR"); question.putArray("operationRefs");
    var permission = input.putArray("allowedChanges").addObject().put("recordRef", "record:neutral");
    permission.putArray("fields").add("/toEntityRef"); permission.putArray("statementKinds").add("NATIVE_REPAIR");
    input.putArray("acceptedRecords"); input.putArray("sourceMenu"); input.putArray("lockedRecordRefs");
    input.putObject("priorProposal").put("recordRef", "record:neutral"); input.putArray("errors").addObject().put("fieldPath", "/toEntityRef");
    input.putArray("sourceUnits").addObject().put("sourceRef", "source:one").put("text", "The request refers to the second registered object.");
    input.putArray("codeUnits").addObject().put("unitRef", "unit:one").put("sourceRef", "source:one").put("startLine", 1).put("endLine", 1);
    return input;
  }

  @Test void endpointRepairCannotSendEnumWithoutItsAccurateObjectDefinitions() {
    ObjectNode before = relation(), wire = policy(before, "relations", "/ontology/relations/0", "/toEntityRef");
    ObjectNode input = repairInput(before);
    ((com.fasterxml.jackson.databind.node.ArrayNode) input.path("records")).remove(2);
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, repairMap(wire, "CORRECT", "repair:one")))
        .hasMessageContaining("endpoint definition");
  }

  @Test void confirmedNativeRelationIssueProducesAnAuthenticatedFiniteRepairGoal() {
    ObjectNode before = relation(), wire = policy(before, "relations", "/ontology/relations/0", "/toEntityRef");
    ObjectNode input = OntologyNativeReviewMaterialTest.input(1).put("scopeRef", "scope:neutral");
    var records = input.putArray("records");
    for (var selected : repairInput(before).path("records")) {
      var row = records.addObject().put("recordRef", selected.path("recordRef").asText()).put("category", selected.path("category").asText());
      var value = row.putObject("value"); value.set("nativeRef", selected.path("nativeRef").deepCopy());
      value.set("definition", selected.path("value").deepCopy()); value.putArray("knownIssues");
    }
    var questions = input.putArray("questions"); var question = questions.addObject().put("questionRef", "issue:one").put("problem", "Review exact member");
    question.putArray("targetRefs").add("record:neutral"); question.putArray("requestedFacets").add("MEMBER_REVIEW"); question.putArray("operationRefs");
    var map = OntologyNativeReviewMaterialTest.binding("READ", "read:group");
    ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "issue-guided-native-review").put("scopeRef", "scope:neutral");
    ((ObjectNode) map.path("scopedReadingTask")).putArray("scopeTaskRefs").add("local:neutral");
    ObjectNode anchor = wire.deepCopy();
    anchor.remove(java.util.List.of("schemaVersion", "recordRef", "currentPreimageSha256", "allowedFieldPaths", "lockedFieldPaths", "endpointCandidates"));
    map.putObject("nativeRecordAnchors").set("record:neutral", anchor);
    map.putObject("nativeSourceAliases").putObject("local:neutral").put("old:alias", "unit:one");
    var groups = N.arrayNode(); var group = groups.addObject().put("scopeRef", "scope:neutral"); group.set("input", input); group.set("sourceMap", map);
    ObjectNode view = N.objectNode(); var issue = view.putObject("nativeReviews").putArray("members").addObject()
        .put("recordRef", "record:neutral").put("nativeValueSha256", hash(before)).put("reason", "MEMBER_REQUIRES_FURTHER_READING")
        .put("proposalTaskRef", "read:group").put("checkTaskRef", "check:group").put("proposalRawSha256", "c".repeat(64)).put("checkRawSha256", "d".repeat(64));
    issue.putObject("claim").put("disposition", "ISSUE").put("problemCode", "REFERENCE").put("field", "/toEntityRef").put("text", "Selected endpoint contradicts the registered role");
    issue.putObject("independentReview").put("decision", "ACCEPT").put("reason", "The endpoint issue is supported");
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(directory,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "e".repeat(64)), "ontology-refinement");
    var result = OntologyReviewedComposition.nativeCorrectionGoals(groups, view, "source:neutral", store);
    assertThat(result.path("goals")).hasSize(1); assertThat(result.path("unresolvedTargets")).isEmpty();
    assertThat(result.at("/goals/0/sourceMap/nativeRepairPolicy/stableIdentity").asText()).isEqualTo(wire.path("stableIdentity").asText());
    assertThat(result.at("/goals/0/input/allowedChanges/0/fields").toString()).isEqualTo("[\"/toEntityRef\"]");
    var prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", (ObjectNode) result.at("/goals/0/input"), (ObjectNode) result.at("/goals/0/sourceMap"));
    assertThat(prepared.request().taskKind()).isEqualTo("ONTOLOGY_SCOPED_CORRECTION");
    assertThat(store.ontologyRefinementRecordAttemptSnapshot(wire.path("stableIdentity").asText(), 3).path("usedAttempts").asInt()).isZero();
    var contextualGroups=groups.deepCopy();ObjectNode contextualInput=(ObjectNode)contextualGroups.at("/0/input");
    ObjectNode candidate=(ObjectNode)contextualInput.at("/records/3/value");
    ((ObjectNode)candidate.path("nativeRef")).put("taskRef","local:other");
    ((ObjectNode)candidate.path("definition")).putArray("evidence").addObject().put("sourceRef","S7").put("quote","The device has a separate registered identity.");
    contextualInput.withArray("sourceUnits").addObject().put("sourceRef","source:two").put("text","The device has a separate registered identity.");
    contextualInput.withArray("codeUnits").addObject().put("unitRef","unit:two").put("sourceRef","source:two").put("startLine",1).put("endLine",1);
    ObjectNode contextualMap=(ObjectNode)contextualGroups.at("/0/sourceMap");
    ((ObjectNode)contextualMap.path("nativeSourceAliases")).putObject("local:other").put("S7","unit:two");
    ObjectNode legacyContext=OntologyReviewedComposition.nativeCorrectionGoals(contextualGroups,view,"source:neutral",store);
    assertThat(legacyContext.at("/goals/0/input/codeUnits")).hasSize(1);
    contextualMap.put("nativeReadingRepresentation","referenced-source-context");
    ObjectNode completeContext=OntologyReviewedComposition.nativeCorrectionGoals(contextualGroups,view,"source:neutral",store);
    assertThat(completeContext.at("/goals/0/input/codeUnits")).as("An endpoint menu must include the candidate's own authorized code, not only the relation's code").hasSize(2);
    assertThat(completeContext.at("/goals/0/input/allowedChanges")).isEqualTo(legacyContext.at("/goals/0/input/allowedChanges"));
    var completeRequest=OntologyRefinementMaterial.prepareScopedLive("CORRECT",(ObjectNode)completeContext.at("/goals/0/input"),(ObjectNode)completeContext.at("/goals/0/sourceMap"));
    var supplied=new CanonicalJsonCodec().parseStrictJson(completeRequest.request().untrustedInputJson());
    assertThat(supplied.path("citationContexts").findValuesAsText("unitRef")).contains("unit:two");
    contextualMap.remove("nativeReadingRepresentation");
    assertThat(OntologyReviewedComposition.nativeCorrectionGoals(contextualGroups,view,"source:neutral",store)).isEqualTo(legacyContext);
    assertThat(store.ontologyRefinementRecordAttemptSnapshot(wire.path("stableIdentity").asText(),3).path("usedAttempts").asInt()).isZero();
    ObjectNode discovered = view.deepCopy();
    ((ObjectNode) discovered.path("nativeReviews")).putArray("members");
    var diagnostic = ((ObjectNode) discovered.path("nativeReviews")).putArray("detectedIssues").addObject()
        .put("recordRef", "record:neutral").put("nativeValueSha256", hash(before));
    diagnostic.putObject("issue").put("targetRef", "record:neutral").put("fieldPath", "/toEntityRef")
        .put("problemCode", "REFERENCE").put("text", "The independent check discovered the wrong endpoint").putArray("operationRefs");
    diagnostic.putObject("verdict").put("decision", "REJECT").put("reason", "The KEEP proposal is contradicted");
    var discoveredGoals = OntologyReviewedComposition.nativeCorrectionGoals(groups, discovered, "source:neutral", store);
    assertThat(discoveredGoals.path("goals")).hasSize(1);
    assertThat(discoveredGoals.at("/goals/0/input/priorProposal/confirmedIssues/0/text").asText())
        .isEqualTo("The independent check discovered the wrong endpoint");
    assertThat(discovered.at("/nativeReviews/detectedIssues/0/verdict/decision").asText()).isEqualTo("REJECT");
    ObjectNode quoteBefore = before.deepCopy();
    quoteBefore.putArray("evidence").addObject().put("sourceRef", "old:alias").put("quote", "incorrect old quotation").put("contextBefore", "").put("contextAfter", "");
    ObjectNode quoteWire = policy(quoteBefore, "relations", "/ontology/relations/0", "/evidence/0");
    var quoteGroups = groups.deepCopy(); ObjectNode quoteValue = (ObjectNode) quoteGroups.at("/0/input/records/0/value"); quoteValue.set("definition", quoteBefore);
    quoteValue.withArray("knownIssues").addObject().put("issueRef", "known:quote").put("code", "ONTOLOGY_QUOTE_MISMATCH")
        .put("fieldPath", "/ontology/relations/0/evidence/0/quote").put("severity", "ERROR");
    ObjectNode quoteAnchor = quoteWire.deepCopy(); quoteAnchor.remove(java.util.List.of("schemaVersion", "recordRef", "currentPreimageSha256", "allowedFieldPaths", "lockedFieldPaths", "endpointCandidates"));
    ((ObjectNode) quoteGroups.at("/0/sourceMap/nativeRecordAnchors")).set("record:neutral", quoteAnchor);
    ObjectNode kept = view.deepCopy(); ObjectNode keptMember = (ObjectNode) kept.at("/nativeReviews/members/0");
    keptMember.put("nativeValueSha256", hash(quoteBefore)).put("disposition", "ADOPTED");
    ((ObjectNode) keptMember.path("claim")).put("disposition", "KEEP").put("problemCode", "NONE").putNull("field");
    var quoteGoals = OntologyReviewedComposition.nativeCorrectionGoals(quoteGroups, kept, "source:neutral", store);
    assertThat(quoteGoals.path("goals")).hasSize(1);
    assertThat(quoteGoals.at("/goals/0/input/allowedChanges/0/fields").toString()).isEqualTo("[\"/evidence/0\"]");
    assertThat(quoteGoals.at("/goals/0/input/priorProposal/confirmedIssues/0/author").asText()).isEqualTo("PROGRAM_SOURCE_VALIDATION");
    ObjectNode questioned=kept.deepCopy();
    ((ObjectNode)questioned.at("/nativeReviews/members/0/claim")).put("disposition","NEEDS_SOURCE");
    ((ObjectNode)questioned.at("/nativeReviews/members/0/independentReview")).put("decision","NEEDS_SOURCE");
    var focusWitness=((ObjectNode)quoteGroups.at("/0/sourceMap")).putObject("nativeIssueFocus")
        .put("declarationSha256","a".repeat(64)).put("author","Neutral source reviewer");
    focusWitness.putArray("issues").addObject().put("recordRef","record:neutral")
        .put("nativeValueSha256",hash(quoteBefore)).put("originalRawSha256",quoteAnchor.path("originalRawSha256").asText())
        .put("fieldPath","/toEntityRef").put("problem","Independently check the endpoint against the registered source; no answer is supplied.");
    var questionGoals=OntologyReviewedComposition.nativeCorrectionGoals(quoteGroups,questioned,"source:neutral",store);
    assertThat(questionGoals.at("/goals/0/input/allowedChanges/0/fields").toString()).contains("/toEntityRef","/evidence/0");
    assertThat(questionGoals.at("/goals/0/input/priorProposal/openReviewQuestions")).hasSize(1);
    assertThat(questionGoals.at("/goals/0/input/priorProposal/confirmedIssues")).hasSize(1);
    assertThat(questioned.at("/nativeReviews/members/0/independentReview/decision").asText()).isEqualTo("NEEDS_SOURCE");
    var invalidFocus=quoteGroups.deepCopy();
    ((ObjectNode)invalidFocus.at("/0/sourceMap/nativeIssueFocus/issues/0")).put("originalRawSha256","f".repeat(64));
    assertThatThrownBy(()->OntologyReviewedComposition.nativeCorrectionGoals(invalidFocus,questioned,"source:neutral",store))
        .hasMessageContaining("NATIVE_REVIEW_QUESTION_ORIGIN_DRIFT");
    ObjectNode typeBefore = N.objectNode().put("name", "Combined work").put("meaning", "Two contexts");
    var typeGroups = groups.deepCopy(); ObjectNode typeSelected = (ObjectNode) typeGroups.at("/0/input/records/0");
    typeSelected.put("category", "objects"); ((ObjectNode) typeSelected.path("value")).set("definition", typeBefore);
    ((ObjectNode) typeSelected.at("/value/nativeRef")).put("category", "entities").put("path", "/ontology/entities/0");
    ObjectNode typeAnchor = typePolicy(typeBefore); typeAnchor.remove(java.util.List.of("schemaVersion", "recordRef", "currentPreimageSha256", "maxTypes", "memberCandidates"));
    ((ObjectNode) typeGroups.at("/0/sourceMap/nativeRecordAnchors")).set("record:neutral", typeAnchor);
    ObjectNode typeReview = discovered.deepCopy(); ObjectNode typeIssue = (ObjectNode) typeReview.at("/nativeReviews/detectedIssues/0");
    typeIssue.put("nativeValueSha256", hash(typeBefore)); ((ObjectNode) typeIssue.path("issue")).put("problemCode", "DEFINITION_REQUIRED").putNull("fieldPath");
    var typeGoals = OntologyReviewedComposition.nativeCorrectionGoals(typeGroups, typeReview, "source:neutral", store);
    assertThat(typeGoals.path("goals")).hasSize(1);
    assertThat(typeGoals.at("/goals/0/sourceMap/nativeTypePolicy/schemaVersion").asText()).isEqualTo("ontology-native-type-refinement-policy");
    ((ObjectNode)typeIssue.path("issue")).put("problemCode","GENERIC").put("fieldPath","/name");
    var genericGoals=OntologyReviewedComposition.nativeCorrectionGoals(typeGroups,typeReview,"source:neutral",store);
    assertThat(genericGoals.at("/goals/0/sourceMap/nativeTypePolicy/schemaVersion").asText())
        .as("a generic object boundary is a type-reading question, not permission to rename the shared object")
        .isEqualTo("ontology-native-type-refinement-policy");
    map.remove("nativeRecordAnchors");
    var unauthenticated = OntologyReviewedComposition.nativeCorrectionGoals(groups, view, "source:neutral", store);
    assertThat(unauthenticated.path("goals")).isEmpty();
  }

  @Test void nativeConditionRepairRequiresAnExplicitOperationBinding() {
    ObjectNode before = relation(); before.putArray("conditions").addObject().put("text", "query filter");
    ObjectNode unbound = policy(before, "relations", "/ontology/relations/0", "/conditions/0/text");
    assertThatThrownBy(() -> OntologyRecordCorrectionPolicy.reopenNativeRepair(unbound))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode bound = unbound.deepCopy();
    bound.putArray("fieldOperationBindings").addObject().put("fieldPath", "/conditions/0/text").putArray("operationRefs").add("operation:query");
    ObjectNode input = repairInput(before);
    ((ObjectNode) input.at("/questions/0")).putArray("operationRefs").add("operation:query");
    ((ObjectNode) input.at("/allowedChanges/0")).putArray("fields").add("/conditions/0/text");
    ObjectNode missing = input.deepCopy();
    ObjectNode operation = ((com.fasterxml.jackson.databind.node.ArrayNode) input.path("records")).addObject()
        .put("recordRef", "operation:query").put("category", "actions");
    operation.putObject("nativeRef").put("taskRef", "local:neutral").put("category", "actions").put("path", "/ontology/actions/0");
    operation.putObject("value").put("name", "Query action");
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, repairMap(bound, "CORRECT", "repair:one")).request().taskKind())
        .isEqualTo("ONTOLOGY_SCOPED_CORRECTION");
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CORRECT", missing, repairMap(bound, "CORRECT", "repair:one")))
        .hasMessageContaining("operation definition");
  }

  @Test void missingConcreteTypesRequiresDefinitionBeforeRebinding() {
    ObjectNode current = N.objectNode().put("name", "Generic work record").put("meaning", "Two contexts were combined");
    ObjectNode typePolicy = typePolicy(current);
    ObjectNode input = repairInput(current);
    ((ObjectNode) input.at("/records/0")).put("category", "entities");
    ((ObjectNode) input.at("/records/0/nativeRef")).put("category", "entities").put("path", "/ontology/entities/0");
    ((ObjectNode) input.at("/allowedChanges/0")).putArray("fields");
    ((ObjectNode) input.at("/allowedChanges/0")).putArray("statementKinds").add("NATIVE_TYPE_DEFINITION").add("NATIVE_TYPE_MEMBER_BINDING");
    ObjectNode map = repairMap(typePolicy, "CORRECT", "repair:one");
    map.remove("nativeRepairPolicy"); map.set("nativeTypePolicy", typePolicy);
    OntologyRefinementInput.PreparedRead prepared;
    try { prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, map); }
    catch (IllegalArgumentException absent) { throw new AssertionError("Missing concrete types need a finite definition branch before endpoint repair", absent); }
    ObjectNode proposal = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-response").put("taskRef", "repair:one");
    ObjectNode answer = proposal.putObject("questionAnswers").putObject("issue:one").put("outcome", "PROPOSE"); answer.putArray("missingSources");
    var items = answer.putArray("items");
    var statement = items.addObject().put("mode", "NEW_STATEMENT").putObject("statement")
        .put("kind", "NATIVE_TYPE_DEFINITION").put("targetRef", "record:neutral").put("localTypeKey", "requested")
        .put("name", "Requested work").put("identity", "Request identity").put("meaning", "Requested work context").put("scope", "Request operation");
    statement.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
    var parsed = OntologyRefinementMaterial.parseScopedLive(prepared, new CanonicalJsonCodec().encodeCanonical(proposal));
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(prepared, parsed)).isEmpty();
    items.add(items.get(0).deepCopy());
    parsed = OntologyRefinementMaterial.parseScopedLive(prepared, new CanonicalJsonCodec().encodeCanonical(proposal));
    assertThat(OntologyRefinementMaterial.scopedLiveV2Issues(prepared, parsed).toString()).contains("NATIVE_TYPE_KEY_DUPLICATE");
  }

  static ObjectNode typePolicy(ObjectNode current) {
    ObjectNode wire = policy(current, "entities", "/ontology/entities/0", "/meaning");
    wire.put("schemaVersion", "ontology-native-type-refinement-policy").put("maxTypes", 4);
    wire.remove(java.util.List.of("allowedFieldPaths", "lockedFieldPaths", "endpointCandidates"));
    wire.putArray("memberCandidates"); return wire;
  }

  @Test void acceptedTypesBindOnlyTheirReviewedMembersAndKeepOriginalIdentity() throws Exception { typeRoundsFixture(false); }
  @Test void laterTypeRoundRetainsAcceptedSiblingAndAddsOnlyNewBinding() throws Exception { typeRoundsFixture(true); }

  private ObjectNode typeRoundsFixture(boolean secondRound) throws Exception {
    ObjectNode before = N.objectNode().put("name", "Combined work").put("meaning", "Two work contexts");
    ObjectNode wire = typePolicy(before), input = repairInput(before), map = repairMap(wire, "CORRECT", "repair:one");
    map.remove("nativeRepairPolicy"); map.set("nativeTypePolicy", wire);
    ((ObjectNode) input.at("/records/0")).put("category", "entities");
    ((ObjectNode) input.at("/records/0/nativeRef")).put("category", "entities").put("path", "/ontology/entities/0");
    ((ObjectNode) input.at("/allowedChanges/0")).putArray("fields");
    ((ObjectNode) input.at("/allowedChanges/0")).putArray("statementKinds").add("NATIVE_TYPE_DEFINITION").add("NATIVE_TYPE_MEMBER_BINDING");
    ObjectNode oldType = entity("/ontology/entities/0"), relation = relation(); relation.set("toEntityRef", oldType);
    var member = ((com.fasterxml.jackson.databind.node.ArrayNode) input.path("records")).addObject().put("recordRef", "relation:one").put("category", "relations");
    member.set("nativeRef", N.objectNode().put("taskRef", "local:neutral").put("category", "relations").put("path", "/ontology/relations/0")); member.set("value", relation);
    for (String path : java.util.List.of("/fromEntityRef", "/toEntityRef")) {
      var candidate = ((com.fasterxml.jackson.databind.node.ArrayNode) wire.path("memberCandidates")).addObject().put("memberRef", "relation:one")
          .put("fieldPath", path).put("currentPreimageSha256", hash(relation));
      candidate.set("nativeRef", member.path("nativeRef").deepCopy()); candidate.set("oldTypeRef", oldType.deepCopy());
    }
    var run = org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "f".repeat(64));
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(directory, run, "ontology-refinement");
    var shared = store.bindOntologyReadingBudget("a".repeat(64), java.util.List.of("entry:neutral"), secondRound ? 4 : 2, 1);
    var codec = new CanonicalJsonCodec(); var calls = new java.util.concurrent.atomic.AtomicInteger();
    org.sourceanalysis.app.adapter.provider.StructuredModelProvider provider = new org.sourceanalysis.app.adapter.provider.StructuredModelProvider() {
      public org.sourceanalysis.app.adapter.provider.StructuredModelResponse generate(org.sourceanalysis.app.adapter.provider.StructuredModelRequest request) { throw new AssertionError("capture required"); }
      public org.sourceanalysis.app.adapter.provider.StructuredModelResponse generate(org.sourceanalysis.app.adapter.provider.StructuredModelRequest request, java.util.function.Consumer<org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture> capture) {
        calls.incrementAndGet(); var actual = codec.parseStrictJson(request.untrustedInputJson());
        ObjectNode response = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-response").put("taskRef", request.taskId());
        if (request.taskKind().equals("ONTOLOGY_SCOPED_CHECK")) {
          var reviews = response.putObject("atomicReviews");
          for (var atom : actual.path("atoms")) {
            boolean rejectedType = "NATIVE_TYPE_DEFINITION".equals(atom.at("/value/statement/kind").asText()) && "fulfilled".equals(atom.at("/value/statement/localTypeKey").asText()) && (!secondRound || calls.get() < 4);
            reviews.putObject(atom.path("atomRef").asText()).put("decision", rejectedType ? "REJECT" : "ACCEPT")
                .put("reason", "Independent type and member check").putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
          }
          response.putObject("unansweredRequirements").putArray("issue:one");
        } else {
          var answer = response.putObject("questionAnswers").putObject("issue:one").put("outcome", "PROPOSE"); answer.putArray("missingSources"); var items = answer.putArray("items");
          for (String key : java.util.List.of("requested", "fulfilled")) {
            var definition = items.addObject().put("mode", "NEW_STATEMENT").putObject("statement").put("kind", "NATIVE_TYPE_DEFINITION")
                .put("targetRef", "record:neutral").put("localTypeKey", key).put("name", key + " work").put("meaning", key + " context").put("identity", key + " identity").put("scope", key + " operation");
            definition.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
            var binding = items.addObject().put("mode", "NEW_STATEMENT").putObject("statement").put("kind", "NATIVE_TYPE_MEMBER_BINDING")
                .put("targetRef", "record:neutral").put("localTypeKey", key).put("memberRef", "relation:one")
                .put("fieldPath", key.equals("requested") ? "/fromEntityRef" : "/toEntityRef").put("scope", key + " operation");
            binding.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
          }
        }
        var raw = codec.encodeCanonical(response); capture.accept(org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.fromActual(raw));
        return new org.sourceanalysis.app.adapter.provider.StructuredModelResponse(raw, new org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1("scripted", "luna", "low", "neutral"));
      }
    };
    var goals = N.arrayNode(); var goal = goals.addObject().put("scopeRef", "scope:neutral").put("initialStage", "CORRECT").put("stableIdentity", wire.path("stableIdentity").asText()).put("nextRound", 1);
    goal.set("input", input); goal.set("sourceMap", map);
    var refiner = new OntologyBusinessRefiner(provider, new org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor(1, java.util.Map.of("ontology-refinement", 1)), store);
    var report = new OntologyRecordCorrectionLoop(store).executeScopedLive(run, new OntologyRefinementInput.Scope("neutral", java.util.List.of("local:neutral")), new OntologyRefinementInput.Budget("neutral", secondRound ? 4 : 2, 1, 0), shared, refiner, goals, secondRound ? 4 : 2);
    var sessions = OntologyRecordCorrectionLoop.reopenScopedLiveSessions(store, run, goals, report);
    ObjectNode view = N.objectNode(), catalog = view.putObject("effectiveCatalog");
    ObjectNode object = before.deepCopy().put("id", "record:neutral").put("kind", "objects"), projectedRelation = relation.deepCopy().put("id", "relation:one").put("kind", "relations").put("fromRef", "record:neutral").put("toRef", "record:neutral");
    catalog.putArray("records").add(object).add(projectedRelation); catalog.putArray("objects").add(object.deepCopy()); catalog.putArray("relations").add(projectedRelation.deepCopy());
    try { OntologyReviewedComposition.projectNativeFieldCorrections(view, goals, sessions); }
    catch (IllegalArgumentException absent) { throw new AssertionError("Accepted concrete types must reach the same current projection before member binding", absent); }
    assertThat(view.at("/nativeCorrections/typeDefinitions")).hasSize(secondRound ? 2 : 1);
    String type = view.at("/nativeCorrections/typeDefinitions/0/recordRef").asText();
    assertThat(view.at("/effectiveCatalog/relations/0/fromRef").asText()).isEqualTo(type);
    if (secondRound) {
      assertThat(view.at("/effectiveCatalog/relations/0/toRef").asText()).isEqualTo(view.at("/nativeCorrections/typeDefinitions/1/recordRef").asText());
      assertThat(view.at("/effectiveCatalog/relations/0/fromRef").asText()).isEqualTo(type);
    } else assertThat(view.at("/effectiveCatalog/relations/0/toRef").asText()).isEqualTo("record:neutral");
    assertThat(view.at("/effectiveCatalog/objects/0")).isEqualTo(object);
    assertThat(calls).hasValue(secondRound ? 4 : 2);
    assertThat(store.ontologyRefinementRecordAttemptSnapshot(wire.path("stableIdentity").asText(), 3).path("usedAttempts").asInt()).isEqualTo(secondRound ? 2 : 1);
    return view;
  }

  @Test void closedSchemaEndpointRepairKeepsBothOwnersActualSourceAndCheckContext()throws Exception {
    var before=relation();before.set("toEntityRef",entity("/ontology/entities/0"));var group=relationReviewGroup(before);var base=(ObjectNode)group.path("input");var map=(ObjectNode)group.path("sourceMap");map.put("nativeReadingRepresentation",OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION);
    base.put("schemaVersion","ontology-issue-guided-native-reading");var contexts=base.putObject("taskContexts");var local=contexts.putObject("local:neutral");for(String field:java.util.List.of("entityAliases","endpointScopes","relationBindings"))local.putObject(field);local.putArray("businessUses");
    var candidate=N.objectNode().put("recordRef","foreign:head").put("category","entities");candidate.putObject("nativeRef").put("taskRef","local:foreign").put("category","entities").put("path","/ontology/entities/0");candidate.putObject("nativeValue").put("meaning","A separately registered source head");candidate.putArray("issues");candidate.putObject("originalAnchor").put("sourceBasisKey","source:neutral");
    var packet=N.objectNode();packet.putArray("sourceUnits").addObject().put("sourceRef","source:foreign").put("text","SELECT id FROM source_head");packet.putArray("codeUnits").addObject().put("unitRef","unit:foreign").put("sourceRef","source:foreign").put("startLine",1).put("endLine",1);packet.putObject("taskCodeUnits").putArray("local:foreign").add("unit:foreign");packet.putObject("taskSourceAliases").putObject("local:foreign").put("S9","unit:foreign");
    var context=local.deepCopy();var append=OntologyReviewedComposition.class.getDeclaredMethod("appendSharedSelectionCandidate",ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,com.fasterxml.jackson.databind.node.ArrayNode.class,boolean.class);append.setAccessible(true);append.invoke(null,group,candidate,context,packet,(ObjectNode)candidate.path("nativeValue"),N.arrayNode().add(N.objectNode().put("semanticIdentity","NOT_INFERRED")),true);
    var view=N.objectNode();var diagnostic=view.putObject("nativeReviews").putArray("detectedIssues").addObject().put("recordRef","relation:one").put("nativeValueSha256",hash(before));diagnostic.putObject("issue").put("targetRef","relation:one").put("fieldPath","/toEntityRef").put("problemCode","REFERENCE").put("text","Check the precise separately registered endpoint").putArray("operationRefs");
    var store=new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(directory,org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:"+"9".repeat(64)),"ontology-refinement");
    var result=OntologyReviewedComposition.nativeCorrectionGoals(N.arrayNode().add(group),view,"source:neutral",store);assertThat(result.path("goals")).as(result.path("unresolvedTargets").toString()).hasSize(1);var goal=(ObjectNode)result.at("/goals/0");
    assertThat(goal.at("/input/sourceUnits").findValuesAsText("sourceRef")).contains("source:one","source:foreign");assertThat(goal.at("/sourceMap/nativeRepairPolicy/endpointCandidates").findValuesAsText("recordRef")).contains("foreign:head");
    var correct=OntologyRefinementMaterial.prepareScopedLive("CORRECT",(ObjectNode)goal.path("input"),(ObjectNode)goal.path("sourceMap"));var codec=new CanonicalJsonCodec();var proposal=N.objectNode().put("schemaVersion","ontology-issue-guided-native-response").put("taskRef",correct.request().taskId());var answer=proposal.putObject("questionAnswers").putObject(goal.at("/input/questions/0/questionRef").asText()).put("outcome","PROPOSE");answer.putArray("missingSources");var statement=answer.putArray("items").addObject().put("mode","NEW_STATEMENT").putObject("statement").put("kind","NATIVE_REPAIR").put("targetRef","relation:one").put("scope","neutral selection");statement.putObject("changes").put("/toEntityRef","foreign:head");statement.putArray("evidence").addObject().put("unitRef","unit:foreign").put("startLine",1).put("endLine",1);OntologyRefinementMaterial.parseScopedLive(correct,codec.encodeCanonical(proposal));
    var check=((ObjectNode)goal.path("input")).deepCopy().put("taskRef","check:foreign");check.remove(java.util.List.of("priorProposal","errors","lockedRecordRefs"));check.set("actualProposal",proposal);check.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));var checkMap=((ObjectNode)goal.path("sourceMap")).deepCopy();((ObjectNode)checkMap.path("scopedReadingTask")).put("stage","CHECK").put("taskKey","check:foreign");var sent=codec.parseCanonical(OntologyRefinementMaterial.prepareScopedLive("CHECK",check,checkMap).request().untrustedInputJson());assertThat(sent.path("sourceUnits").findValuesAsText("sourceRef")).contains("source:foreign");assertThat(sent.path("taskContexts").has("local:foreign")).isTrue();
    var legacyGroup=group.deepCopy();((ObjectNode)legacyGroup.path("sourceMap")).remove("nativeSharedSelectionContexts");
    var old=OntologyReviewedComposition.nativeCorrectionGoals(N.arrayNode().add(legacyGroup),view,"source:neutral",store);
    assertThat(old.at("/goals/0/input/sourceUnits").findValuesAsText("sourceRef")).as("Unmarked historical CLOSED rules remain frozen").containsExactly("source:one");
    ((ObjectNode)legacyGroup.path("sourceMap")).put("nativeIncludedTaskSourceProjection",true);
    var selected=OntologyReviewedComposition.nativeCorrectionGoals(N.arrayNode().add(legacyGroup),view,"source:neutral",store);
    assertThat(selected.at("/goals/0/input/sourceUnits").findValuesAsText("sourceRef")).contains("source:foreign");
    map.with("nativeSharedSelectionContexts").with("foreign:head").put("qualification","CANDIDATE_CONTEXT_ONLY");var blocked=OntologyReviewedComposition.nativeCorrectionGoals(N.arrayNode().add(group),view,"source:neutral",store);assertThat(blocked.at("/goals/0/sourceMap/nativeRepairPolicy/endpointCandidates").findValuesAsText("recordRef")).doesNotContain("foreign:head");
  }

  @Test void laterRelationMenuUsesAcceptedTypesAndCurrentCompletePreimage() throws Exception {
    ObjectNode view = typeRoundsFixture(true), before = relation();
    before.set("toEntityRef", entity("/ontology/entities/0"));
    ObjectNode group = relationReviewGroup(before);
    ObjectNode diagnosis = view.putObject("nativeReviews").putArray("detectedIssues").addObject().put("recordRef", "relation:one").put("nativeValueSha256", hash(before));
    diagnosis.putObject("issue").put("targetRef", "relation:one").put("fieldPath", "/toEntityRef").put("problemCode", "REFERENCE").put("text", "Check the precise selected role").putArray("operationRefs");
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(directory,
        org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "f".repeat(64)), "ontology-refinement");
    ObjectNode result = OntologyReviewedComposition.nativeCorrectionGoals(N.arrayNode().add(group), view, "source:neutral", store);
    assertThat(result.path("goals")).as(result.path("unresolvedTargets").toString()).hasSize(1);
    ObjectNode goal = (ObjectNode) result.at("/goals/0"), current = (ObjectNode) view.at("/nativeCorrections/currentDefinitions/relation:one");
    assertThat(goal.at("/input/records/0/value")).as("accepted sibling bindings are the complete current before-image").isEqualTo(current);
    assertThat(goal.at("/sourceMap/nativeRepairPolicy/currentPreimageSha256").asText()).isEqualTo(hash(current));
    assertThat(goal.at("/sourceMap/nativeRepairPolicy/originalPreimageSha256").asText()).isEqualTo(hash(before));
    for (var type : view.at("/nativeCorrections/typeDefinitions")) {
      assertThat(goal.at("/sourceMap/nativeRepairPolicy/endpointCandidates").toString()).contains(type.path("recordRef").asText());
      assertThat(goal.at("/input/records").toString()).contains(type.path("definition").path("identity").asText());
    }
    String accepted = view.at("/nativeCorrections/typeDefinitions/0/recordRef").asText();
    ObjectNode after = OntologyRecordCorrectionPolicy.reopenNativeRepair((ObjectNode) goal.at("/sourceMap/nativeRepairPolicy"))
        .apply(current, N.objectNode().put("/toEntityRef", accepted));
    assertThat(after.path("fromEntityRef")).isEqualTo(current.path("fromEntityRef"));
    assertThat(after.path("toEntityRef")).isEqualTo(view.at("/nativeCorrections/typeDefinitions/0/definitionRef"));
    OntologyRefinementMaterial.prepareScopedLive("CORRECT", (ObjectNode) goal.path("input"), (ObjectNode) goal.path("sourceMap"));
  }

  @Test void typeThenRelationReplaysActualGoalsInDependencyOrder() throws Exception {
    ObjectNode before = relation(); before.set("toEntityRef", entity("/ontology/entities/0"));
    ObjectNode groupsObject = relationReviewGroup(before), base = (ObjectNode) groupsObject.path("input"), map = (ObjectNode) groupsObject.path("sourceMap");
    ObjectNode generic = N.objectNode().put("name", "Combined work").put("meaning", "Two work contexts");
    ObjectNode typeAnchor = typePolicy(generic); typeAnchor.remove(java.util.List.of("schemaVersion", "recordRef", "currentPreimageSha256", "maxTypes", "memberCandidates"));
    ((ObjectNode) map.path("nativeRecordAnchors")).set("record:neutral", typeAnchor);
    ObjectNode question = ((com.fasterxml.jackson.databind.node.ArrayNode) base.path("questions")).addObject().put("questionRef", "issue:type").put("problem", "Separate supported work contexts");
    question.putArray("targetRefs").add("record:neutral"); question.putArray("requestedFacets").add("MEMBER_REVIEW"); question.putArray("operationRefs");
    ObjectNode view = N.objectNode(), catalog = view.putObject("effectiveCatalog");
    var originals = catalog.putArray("records"); var objects = catalog.putArray("objects"); var relations = catalog.putArray("relations");
    for (var row : base.path("records")) {
      ObjectNode value = ((ObjectNode) row.at("/value/definition")).deepCopy().put("id", row.path("recordRef").asText()).put("kind", row.path("category").asText());
      if ("relations".equals(row.path("category").asText())) value.put("fromRef", "record:neutral").put("toRef", "record:neutral");
      originals.add(value); ("relations".equals(row.path("category").asText()) ? relations : objects).add(value.deepCopy());
    }
    var diagnoses = view.putObject("nativeReviews").putArray("detectedIssues");
    for (String ref : java.util.List.of("relation:one", "record:neutral")) {
      ObjectNode issue = diagnoses.addObject().put("recordRef", ref).put("nativeValueSha256", hash(ref.equals("relation:one") ? before : generic));
      ObjectNode detail = issue.putObject("issue").put("targetRef", ref).put("text", "A precise registered issue").put("problemCode", ref.equals("relation:one") ? "REFERENCE" : "DEFINITION_REQUIRED");
      if (ref.equals("relation:one")) detail.put("fieldPath", "/toEntityRef"); else detail.putNull("fieldPath"); detail.putArray("operationRefs");
    }
    var run = org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + "8".repeat(64));
    var store = new org.sourceanalysis.app.runtime.modeljob.PrivateModelJobResultStore(directory, run, "ontology-refinement");
    var shared = store.bindOntologyReadingBudget("a".repeat(64), java.util.List.of("entry:neutral"), 4, 1);
    var groups = N.arrayNode().add(groupsObject);
    ObjectNode generated = OntologyReviewedComposition.nativeCorrectionGoals(groups, view, "source:neutral", store);
    assertThat(generated.path("goals")).hasSize(2);
    assertThat(generated.at("/goals/0/sourceMap").has("nativeTypePolicy")).as("definition prerequisite precedes relation regardless of issue order").isTrue();
    ObjectNode directoryWire = N.objectNode().put("sourceKey", "source:neutral");
    directoryWire.putObject("sourceCheckpoints").putObject("source:receipt").putObject("checkpoint").putObject("moduleReceiptSha256").put("value", "b".repeat(64));
    ObjectNode decisions = N.objectNode().put("schemaVersion", "native-confirmed-record-target-decisions"); var targets = decisions.putArray("targets"); decisions.putArray("unresolvedTargets");
    for (var goal : generated.path("goals")) {
      var origin = goal.at("/sourceMap/nativeCorrectionOrigin"); String ref = origin.path("recordRef").asText(), stable = goal.path("stableIdentity").asText();
      directoryWire.withArray("records").addObject().put("recordRef", ref).put("originCheckpointRef", "source:receipt");
      targets.addObject().put("recordRef", ref).put("stableIdentity", stable).put("nextRound", 1).put("goalSha256", hash(goal)).put("sourceReceiptSha256", "b".repeat(64));
      var nativeRef = origin.path("nativeRef"); store.bindOntologyNativeRecordCorrectionAnchor(shared, "a".repeat(64), nativeRef.path("taskRef").asText(), nativeRef.path("category").asText(), nativeRef.path("path").asText(), "b".repeat(64), stable);
    }
    Class<?> progressType = Class.forName(OntologyReviewedComposition.class.getName() + "$NativeCorrectionProgress");
    var constructor = progressType.getDeclaredConstructors()[0]; constructor.setAccessible(true);
    ObjectNode packet = N.objectNode(); packet.set("sourceUnits", base.path("sourceUnits").deepCopy()); packet.set("codeUnits", base.path("codeUnits").deepCopy());
    Object progress = constructor.newInstance(directoryWire, packet, groups, view.deepCopy(), store, run, shared, decisions, java.util.List.of());
    Method next = progressType.getMethod("nextGoal"), accept = progressType.getMethod("acceptReport", ObjectNode.class), finish = progressType.getMethod("requireComplete");
    var codec = new CanonicalJsonCodec(); var calls = new java.util.concurrent.atomic.AtomicInteger();
    org.sourceanalysis.app.adapter.provider.StructuredModelProvider provider = new org.sourceanalysis.app.adapter.provider.StructuredModelProvider() {
      public org.sourceanalysis.app.adapter.provider.StructuredModelResponse generate(org.sourceanalysis.app.adapter.provider.StructuredModelRequest request) { throw new AssertionError("raw capture required"); }
      public org.sourceanalysis.app.adapter.provider.StructuredModelResponse generate(org.sourceanalysis.app.adapter.provider.StructuredModelRequest request, java.util.function.Consumer<org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture> capture) {
        calls.incrementAndGet(); var actual = codec.parseStrictJson(request.untrustedInputJson());
        ObjectNode response = N.objectNode().put("schemaVersion", "ontology-issue-guided-native-response").put("taskRef", request.taskId());
        if (actual.has("actualProposal")) {
          var reviews = response.putObject("atomicReviews"); for (var atom : actual.path("atoms")) reviews.putObject(atom.path("atomRef").asText()).put("decision", "ACCEPT").put("reason", "Independent neutral check").putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
          var missing = response.putObject("unansweredRequirements"); for (var q : actual.path("questions")) missing.putArray(q.path("questionRef").asText());
        } else {
          String ref = actual.at("/questions/0/targetRefs/0").asText(); var answer = response.putObject("questionAnswers").putObject(actual.at("/questions/0/questionRef").asText()).put("outcome", "PROPOSE"); answer.putArray("missingSources"); var items = answer.putArray("items");
          boolean type = actual.at("/allowedChanges/0/statementKinds").toString().contains("NATIVE_TYPE_DEFINITION");
          var statement = items.addObject().put("mode", "NEW_STATEMENT").putObject("statement").put("kind", type ? "NATIVE_TYPE_DEFINITION" : "NATIVE_REPAIR").put("targetRef", ref).put("scope", "Exact neutral operation");
          if (type) statement.put("localTypeKey", "requested").put("name", "Requested work").put("meaning", "One work context").put("identity", "Independent request identity");
          else {
            String selected = null; for (var row : actual.path("records")) if (row.path("recordRef").asText().startsWith("derived-type:")) selected = row.path("recordRef").asText();
            assertThat(selected).as("later request contains authenticated accepted type").isNotNull(); statement.putObject("changes").put("/toEntityRef", selected);
          }
          statement.putArray("evidence").addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 1);
        }
        var bytes = codec.encodeCanonical(response); capture.accept(org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture.fromActual(bytes));
        return new org.sourceanalysis.app.adapter.provider.StructuredModelResponse(bytes, new org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1("scripted", "luna", "low", "neutral"));
      }
    };
    var refiner = new OntologyBusinessRefiner(provider, new org.sourceanalysis.app.runtime.modeljob.BoundedModelJobExecutor(1, java.util.Map.of("ontology-refinement", 1)), store);
    var rows = N.arrayNode();
    for (int index = 0; index < 2; index++) {
      ObjectNode goal = (ObjectNode) next.invoke(progress); String stable = goal.path("stableIdentity").asText();
      var result = new OntologyRecordCorrectionLoop(store).executeScopedLive(run, new OntologyRefinementInput.Scope("neutral", java.util.List.of("local:neutral")), new OntologyRefinementInput.Budget("neutral", 4, 1, 0), shared, refiner, N.arrayNode().add(goal), 2);
      ObjectNode row = N.objectNode().put("stableIdentity", stable).put("preparedGoalSha256", hash(goal)); row.set("report", result); accept.invoke(progress, row); rows.add(row);
    }
    finish.invoke(progress); assertThat(calls).hasValue(4);
    Object replay = constructor.newInstance(directoryWire, packet, groups, view.deepCopy(), store, run, shared, decisions, java.util.List.of());
    for (var row : rows) accept.invoke(replay, row); finish.invoke(replay); assertThat(calls).hasValue(4);
    var state = progressType.getDeclaredField("current"); state.setAccessible(true);
    assertThat(state.get(replay)).isEqualTo(state.get(progress));
    var after = (ObjectNode) state.get(replay);
    assertThat(after.at("/effectiveCatalog/relations/0/toRef").asText()).startsWith("derived-type:");
    assertThat(after.at("/effectiveCatalog/relations/0/fromRef").asText()).isEqualTo("record:neutral");
    Object stripped = constructor.newInstance(directoryWire, packet, groups, view.deepCopy(), store, run, shared, decisions, java.util.List.of());
    accept.invoke(stripped, rows.get(0));
    ObjectNode withoutBinding = ((ObjectNode) rows.get(1)).deepCopy(); withoutBinding.remove("preparedGoalSha256");
    assertThatThrownBy(() -> accept.invoke(stripped, withoutBinding)).hasCauseInstanceOf(IllegalArgumentException.class);
    Object reversed = constructor.newInstance(directoryWire, packet, groups, view.deepCopy(), store, run, shared, decisions, java.util.List.of());
    assertThatThrownBy(() -> accept.invoke(reversed, rows.get(1))).hasCauseInstanceOf(IllegalArgumentException.class);
    Object bad = constructor.newInstance(directoryWire, packet, groups, view.deepCopy(), store, run, shared, decisions, java.util.List.of());
    ObjectNode drift = ((ObjectNode) rows.get(0)).deepCopy().put("preparedGoalSha256", "0".repeat(64));
    assertThatThrownBy(() -> accept.invoke(bad, drift)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode relationReviewGroup(ObjectNode before) {
    ObjectNode base = repairInput(before);
    ((ObjectNode) base.at("/records/0")).put("recordRef", "relation:one");
    var records = (com.fasterxml.jackson.databind.node.ArrayNode) base.path("records");
    records.remove(1);
    ObjectNode owner = records.addObject().put("recordRef", "record:neutral").put("category", "objects");
    owner.set("nativeRef", entity("/ontology/entities/0")); owner.putObject("value").put("name", "Combined work").put("meaning", "Two work contexts");
    ObjectNode groupInput = OntologyNativeReviewMaterialTest.input(1).put("scopeRef", "scope:neutral");
    var wrapped = groupInput.putArray("records");
    for (var row : base.path("records")) {
      ObjectNode target = wrapped.addObject().put("recordRef", row.path("recordRef").asText()).put("category", row.path("category").asText());
      ObjectNode value = target.putObject("value"); value.set("nativeRef", row.path("nativeRef").deepCopy()); value.set("definition", row.path("value").deepCopy()); value.putArray("knownIssues");
    }
    ObjectNode question = groupInput.putArray("questions").addObject().put("questionRef", "issue:relation").put("problem", "Review remaining endpoint");
    question.putArray("targetRefs").add("relation:one"); question.putArray("requestedFacets").add("MEMBER_REVIEW"); question.putArray("operationRefs");
    ObjectNode map = OntologyNativeReviewMaterialTest.binding("READ", "read:relation");
    ((ObjectNode) map.path("scopedReadingTask")).put("protocolVersion", "issue-guided-native-review").put("scopeRef", "scope:neutral");
    ((ObjectNode) map.path("scopedReadingTask")).putArray("scopeTaskRefs").add("local:neutral");
    ObjectNode anchor = policy(before, "relations", "/ontology/relations/0", "/toEntityRef");
    anchor.remove(java.util.List.of("schemaVersion", "recordRef", "currentPreimageSha256", "allowedFieldPaths", "lockedFieldPaths", "endpointCandidates"));
    map.putObject("nativeRecordAnchors").set("relation:one", anchor);
    map.putObject("nativeSourceAliases").putObject("local:neutral").put("old:alias", "unit:one");
    ObjectNode group = N.objectNode().put("scopeRef", "scope:neutral"); group.set("input", groupInput); group.set("sourceMap", map);
    return group;
  }

  static ObjectNode repairMap(ObjectNode wire, String stage, String task) {
    ObjectNode map = N.objectNode(); map.set("nativeRepairPolicy", wire.deepCopy());
    var binding = map.putObject("scopedReadingTask").put("protocolVersion", "issue-guided-native-repair")
        .put("stage", stage).put("taskKey", task).put("scopeRef", "scope:neutral");
    binding.putArray("scopeTaskRefs").add("local:neutral");
    binding.putObject("modelConfiguration").put("model", "luna").put("reasoningEffort", "low").put("serviceTier", "fast").put("fastMode", true);
    return map;
  }

  private static ObjectNode apply(ObjectNode wire, ObjectNode current, ObjectNode changes) throws Exception {
    Method open;
    try { open = OntologyRecordCorrectionPolicy.class.getMethod("reopenNativeRepair", ObjectNode.class); }
    catch (NoSuchMethodException absent) { throw new AssertionError("Native repairs need their own finite policy without a forged BUILD", absent); }
    Object target = open.invoke(null, wire);
    return (ObjectNode) target.getClass().getMethod("apply", ObjectNode.class, ObjectNode.class).invoke(target, current, changes);
  }

  private static ObjectNode relation() {
    ObjectNode before = N.objectNode().put("meaning", "neutral relation");
    before.set("fromEntityRef", entity("/ontology/entities/0")); before.set("toEntityRef", entity("/ontology/entities/1"));
    before.putObject("carrier").put("field", "ownerId"); before.putArray("conditions").add("query-only");
    return before;
  }

  private static ObjectNode directionResponse() {
    ObjectNode response = N.objectNode().put("taskRef", "reference:neutral").put("kindVariant", "SOURCE_SELECTION");
    ArrayNode bindings = response.putObject("comparisons").putObject("comparison-3").putArray("bindings");
    ObjectNode target = bindings.addObject().put("sourceEntityKey", "target-source")
        .put("currentEntityKey", "target-current");
    target.putObject("reference").put("kind", "PROPERTY").put("field", "ownerId");
    target.putObject("relation").put("meaning", "target relation")
        .put("direction", "FIRST_TO_SECOND").putObject("cardinality").put("from", "MANY").put("to", "ONE");
    ((ObjectNode) target.path("relation")).putArray("conditions").add("target condition");
    ObjectNode sibling = bindings.addObject().put("sourceEntityKey", "sibling-source")
        .put("currentEntityKey", "sibling-current");
    sibling.putObject("reference").put("kind", "PROPERTY").put("field", "siblingId");
    sibling.putObject("relation").put("meaning", "already correct sibling")
        .put("direction", "SECOND_TO_FIRST").putObject("cardinality").put("from", "ONE").put("to", "MANY");
    ((ObjectNode) sibling.path("relation")).putArray("conditions").add("sibling condition");
    return response;
  }

  private static ObjectNode directionContext() {
    ObjectNode context = N.objectNode();
    ObjectNode aliases = context.putObject("entityAliases");
    aliases.set("target-source", entity("/ontology/entities/0"));
    aliases.set("target-current", entity("/ontology/entities/1"));
    aliases.set("sibling-source", entity("/ontology/entities/2"));
    aliases.set("sibling-current", entity("/ontology/entities/3"));
    ObjectNode scope = context.putObject("endpointScopes").putObject("comparison-3");
    ObjectNode candidates = scope.putObject("candidateDefinitions");
    candidates.set("target-source", aliases.path("target-source").deepCopy());
    candidates.set("sibling-source", aliases.path("sibling-source").deepCopy());
    ObjectNode currents = scope.putObject("currentDefinitions");
    currents.set("target-current", aliases.path("target-current").deepCopy());
    currents.set("sibling-current", aliases.path("sibling-current").deepCopy());
    return context;
  }

  private static ObjectNode directionPolicy(ObjectNode before, String recordPath,
      ObjectNode sourceMap, JsonNode originalReference) {
    ObjectNode wire = policy(before, "relations", recordPath, "/direction")
        .put("schemaVersion", "ontology-native-source-direction-repair-policy");
    wire.putArray("allowedFieldPaths").add("/direction");
    wire.putArray("lockedFieldPaths").add("/cardinality").add("/conditions").add("/meaning");
    wire.putArray("endpointCandidates");
    String bindingPath = recordPath.substring(0, recordPath.lastIndexOf('/'));
    ObjectNode context = wire.putObject("sourceDirectionContext")
        .put("bindingPath", bindingPath).put("firstAlias", "target-source").put("secondAlias", "target-current");
    context.set("firstRef", sourceMap.at("/entityAliases/target-source").deepCopy());
    context.set("secondRef", sourceMap.at("/entityAliases/target-current").deepCopy());
    context.set("reference", originalReference.deepCopy());
    context.put("sourceMapSha256", hash(sourceMap));
    context.put("contextSha256", hash(context));
    return wire;
  }

  private static ObjectNode projectDirection(String path, ObjectNode value,
      ObjectNode response, ObjectNode context) throws Exception {
    Method method = OntologyNativeReadingHandoff.class.getDeclaredMethod(
        "projectDirectionOnlyEndpoints", String.class, ObjectNode.class, ObjectNode.class, ObjectNode.class);
    method.setAccessible(true);
    return (ObjectNode) method.invoke(null, path, value, response, context);
  }

  private static ObjectNode entity(String path) {
    return N.objectNode().put("taskRef", "local:neutral").put("category", "entities").put("path", path);
  }

  private static ObjectNode policy(ObjectNode before, String category, String path, String field) {
    String hash = hash(before);
    ObjectNode wire = N.objectNode().put("schemaVersion", "ontology-native-record-repair-policy")
        .put("sourceBasisKey", "source:neutral").put("originalTaskKey", "local:neutral").put("category", category)
        .put("recordPath", path).put("recordRef", "record:neutral").put("originalPreimageSha256", hash)
        .put("currentPreimageSha256", hash).put("originalRawSha256", "a".repeat(64)).put("originalResponseSha256", "b".repeat(64));
    wire.put("stableIdentity", OntologyRecordCorrectionPolicy.identity("source:neutral", "local:neutral", category, null, path, hash));
    wire.putArray("allowedFieldPaths").add(field); wire.putArray("lockedFieldPaths");
    var menu = wire.putArray("endpointCandidates");
    menu.addObject().put("recordRef", "object:one").set("nativeRef", entity("/ontology/entities/1"));
    menu.addObject().put("recordRef", "object:two").set("nativeRef", entity("/ontology/entities/2"));
    return wire;
  }

  private static String hash(JsonNode value) {
    return OntologyPublicationSupport.sha256Hex(new CanonicalJsonCodec().encodeCanonical(value).copyToByteArray());
  }

  private static JsonNode inlineSharedSchema(JsonNode value,JsonNode definitions) {
    if(value.isObject()) {
      if(value.has("$ref")) {
        assertThat(value.size()).isEqualTo(1);String reference=value.path("$ref").asText();
        assertThat(reference).startsWith("#/$defs/");JsonNode target=definitions.path(reference.substring(8));
        assertThat(target.isMissingNode()).isFalse();return inlineSharedSchema(target,definitions);
      }
      ObjectNode copy=N.objectNode();var fields=value.fields();
      while(fields.hasNext()) {var field=fields.next();if(!"$defs".equals(field.getKey()))copy.set(field.getKey(),inlineSharedSchema(field.getValue(),definitions));}
      return copy;
    }
    if(value.isArray()) {var copy=N.arrayNode();value.forEach(row->copy.add(inlineSharedSchema(row,definitions)));return copy;}
    return value.deepCopy();
  }
}
