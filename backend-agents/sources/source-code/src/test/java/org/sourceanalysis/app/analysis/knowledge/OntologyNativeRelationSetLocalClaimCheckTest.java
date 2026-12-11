package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.LinkedHashSet;
import org.junit.jupiter.api.Test;

/** Neutral public-Material examples for the explicit local-claim CHECK contract. */
class OntologyNativeRelationSetLocalClaimCheckTest {
  static final String MODE="review-bound-source-evidence-by-local-claim";
  static final String RESPONSE="ontology-native-relation-set-check-by-local-claim";

  static ObjectNode map() throws Exception {
    return OntologyNativeRelationSetBoundEvidenceCheckTest.map()
        .put("nativeRelationSetCheckMode",MODE);
  }

  static OntologyRefinementInput.PreparedRead prepared() throws Exception {
    return OntologyRefinementMaterial.prepareScopedLive("CHECK",
        OntologyNativeRelationSetBoundEvidenceCheckTest.input(),map());
  }

  static ObjectNode accepted(OntologyRefinementInput.PreparedRead prepared) {
    ObjectNode review=OntologyNativeRelationSetBoundEvidenceCheckTest.accepted(prepared);
    ObjectNode byClaim=OntologyNativeRelationSetRepairTest.N.objectNode();
    for(JsonNode atom:prepared.input().path("atoms")) {
      String key="REUSE_EXISTING".equals(atom.at("/value/mode").asText())
          ?atom.at("/value/existingItemRef").asText():atom.at("/value/statement/localKey").asText();
      byClaim.set(key,review.path("atomicReviews").path(atom.path("atomRef").asText()));
    }
    review.set("atomicReviews",byClaim);return review;
  }

  @Test
  void checkerKeysAreExactLocalClaimsWhileOriginalAtomsAndSourceRemainUntouched() throws Exception {
    assertThatCode(()->prepared()).doesNotThrowAnyException();
    var current=prepared();
    var old=OntologyNativeRelationSetBoundEvidenceCheckTest.prepare(true);
    assertThat(current.schema().at("/properties/schemaVersion/const").asText()).isEqualTo(RESPONSE);
    assertThat(current.input().path("atoms")).isEqualTo(old.input().path("atoms"));
    assertThat(current.input().path("actualProposal")).isEqualTo(old.input().path("actualProposal"));
    assertThat(current.input().path("sourceUnits")).isEqualTo(old.input().path("sourceUnits"));
    assertThat(current.request().systemInstructions()).isEqualTo(old.request().systemInstructions());
    assertThat(current.schema().at("/properties/atomicReviews/required"))
        .extracting(JsonNode::asText).containsExactly("r1","r2","f1");
    ObjectNode review=accepted(current);
    OntologyRefinementMaterial.parseScopedLive(current,OntologyNativeRelationSetRepairTest.C.encodeCanonical(review));
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(current,review)).isEmpty();
    review.with("atomicReviews").with("r2").put("decision","REJECT");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(current,review)).isNotEmpty();
  }

  static ObjectNode[] endpointFixture() throws Exception {
    ObjectNode input=OntologyNativeRelationSetBoundEvidenceCheckTest.input(),map=map();
    ObjectNode endpoint=(ObjectNode)input.at("/records/2/value");
    endpoint.put("meaning","Neutral selected role").put("role","CURRENT").put("modelingKind","BUSINESS_ENTITY");
    endpoint.put("nature","UNKNOWN").putObject("instanceLocator").put("uniqueness","NOT_ESTABLISHED");
    endpoint.putObject("discriminator").put("expression","Neutral role discriminator");
    endpoint.putArray("conditions").addObject().put("expression","A local condition")
        .putArray("evidence").addObject().put("sourceRef","OLD").put("quote","The request refers")
        .put("contextBefore","An unverified old prefix").put("contextAfter","An unverified old suffix");
    endpoint.putArray("evidence").addObject().put("sourceRef","OLD")
        .put("quote",input.at("/sourceUnits/0/text").asText());
    endpoint.withArray("evidence").addObject().put("sourceRef","OLD").put("quote","Absent identity quote");
    endpoint.withArray("evidence").addObject().put("sourceRef","UNREGISTERED").put("quote","The request refers");
    endpoint.withArray("evidence").addObject().put("sourceRef","OLD").put("quote","e");
    endpoint.putArray("behavior").addObject().put("operation","Unreviewed behavior")
        .putArray("evidence").addObject().put("sourceRef","OLD").put("quote","Absent old behavior quote");
    ((ObjectNode)input.at("/records/4")).set("nativeRef",OntologyNativeRelationSetRepairTest.N.objectNode()
        .put("taskRef","local:neutral").put("category","actions").put("path","/ontology/actions/0"));
    map.put("nativeReadingRepresentation",OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION)
        .put("nativeEndpointContextRepresentation",OntologyRefinementMaterial.FROZEN_ENDPOINT_USE_ORIGINS);
    map.putObject("nativeSourceAliases").putObject("local:neutral").put("OLD","unit:one");
    ObjectNode context=map.putObject("nativeRecordContexts").putObject("object:one")
        .put("qualification","FROZEN_ENDPOINT_CANDIDATE").put("useTaskRef","local:neutral")
        .put("valueSha256",OntologyNativeRelationSetRepairTest.hash(endpoint))
        .put("referenceTaskRef","reference:neutral").put("scopeRef","scope:neutral");
    context.putObject("selectedSource");
    ArrayNode issues=context.putObject("candidateState").put("recordValidationState","ISOLATED").putArray("knownIssues");
    issues.addObject().put("issueRef","issue:behavior").put("code","ONTOLOGY_QUOTE_MISMATCH")
        .put("fieldPath","/ontology/entities/1/behavior/0/evidence/0");
    issues.addObject().put("issueRef","issue:condition").put("code","ONTOLOGY_QUOTE_MISMATCH")
        .put("fieldPath","/ontology/entities/1/conditions/0/evidence/0");
    // Real saved goals enter this boundary as canonical JSON, not arbitrary builder field order.
    input=(ObjectNode)OntologyNativeRelationSetRepairTest.C
        .parseStrictJson(OntologyNativeRelationSetRepairTest.C.encodeCanonical(input));
    return new ObjectNode[]{input,map};
  }

  @Test
  void selectedEndpointClaimsKeepLiteralLocationsSeparateFromBehaviorIssuesAndAcceptance() throws Exception {
    ObjectNode[] fixture=endpointFixture();ObjectNode input=fixture[0],map=fixture[1];
    JsonNode endpoint=input.at("/records/2/value"),issues=map.at("/nativeRecordContexts/object:one/candidateState/knownIssues");
    var prepared=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map);
    JsonNode selected=prepared.input().at("/endpointClaimContexts/object:one");
    assertThat(selected.path("nativeRef")).isEqualTo(input.at("/records/2/nativeRef"));
    assertThat(selected.path("valueSha256").asText()).isEqualTo(OntologyNativeRelationSetRepairTest.hash(endpoint));
    assertThat(selected.path("claims").path("businessName")).isEqualTo(endpoint.path("businessName"));
    assertThat(selected.path("claims").has("behavior")).isFalse();
    assertThat(selected.at("/knownIssues/0/issue")).isEqualTo(issues.get(0));
    assertThat(selected.at("/knownIssues/0/relativeFieldPath").asText()).isEqualTo("/behavior/0/evidence/0");
    assertThat(selected.at("/knownIssues/0/overlappingClaimPaths")).isEmpty();
    assertThat(selected.at("/knownIssues/1/overlappingClaimPaths"))
        .extracting(JsonNode::asText).containsExactly("/conditions");
    assertThat(selected.path("claimEvidence")).extracting(e->e.path("literalStatus").asText())
        .containsExactly("UNIQUE_LITERAL_MATCH","UNIQUE_LITERAL_MATCH","NOT_LOCATED",
            "SOURCE_ALIAS_NOT_REGISTERED","AMBIGUOUS_LITERAL_MATCH");
    for(JsonNode located:selected.path("claimEvidence")) {
      assertThat(located.path("contextBeforeAfterStatus").asText()).isEqualTo("NOT_VERIFIED_BY_LITERAL_LOCATION");
      for(JsonNode position:located.path("locations"))
        assertThat(position.path("semanticAcceptance").asText()).isEqualTo("NOT_ESTABLISHED_BY_LOCATION");
    }
    assertThat(prepared.input().path("records")).isEqualTo(input.path("records"));
    assertThat(prepared.input().path("knownIssues")).isEqualTo(input.path("knownIssues"));
    ObjectNode visible=(ObjectNode)OntologyNativeRelationSetRepairTest.C.parseStrictJson(prepared.request().untrustedInputJson());
    assertThat(OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(visible,map)).isEqualTo(input);
    visible.with("endpointClaimContexts").with("object:one").put("valueSha256","0".repeat(64));
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(visible,map))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void eachCoverageMenuRejectsARealClaimThatWasNotMappedToThatOriginalField() throws Exception {
    ObjectNode input=OntologyNativeRelationSetBoundEvidenceCheckTest.input();
    ((ObjectNode)input.at("/actualProposal/questionAnswers/issue:one/originalCoverage/~1mechanism"))
        .putArray("statementKeys").add("r1");
    input.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode)input.path("actualProposal")));
    var current=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map());
    ObjectNode valid=accepted(current);
    OntologyRefinementMaterial.parseScopedLive(current,OntologyNativeRelationSetRepairTest.C.encodeCanonical(valid));
    ((ObjectNode)valid.at("/coverageReviews/~1mechanism")).withArray("acceptedStatementKeys").add("r2");
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(current,
        OntologyNativeRelationSetRepairTest.C.encodeCanonical(valid))).isInstanceOf(IllegalArgumentException.class);
    ObjectNode empty=accepted(current);
    ((ObjectNode)empty.at("/coverageReviews/~1conditions")).withArray("acceptedStatementKeys").add("r1");
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(current,
        OntologyNativeRelationSetRepairTest.C.encodeCanonical(empty))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void newKeysDoNotChangeTheOldBoundContractOrForceAcceptanceOfAnExtraFacet() throws Exception {
    var current=prepared();ObjectNode review=accepted(current);
    review.with("atomicReviews").with("f1").put("decision","REJECT")
        .put("reason","This extra condition is not supported");
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(current,review)).isEmpty();
    var old=OntologyNativeRelationSetBoundEvidenceCheckTest.prepare(true);
    assertThat(old.schema().at("/properties/atomicReviews/required"))
        .allSatisfy(key->assertThat(key.asText()).startsWith("atom:"));
    assertThatThrownBy(()->OntologyRefinementMaterial.parseScopedLive(old,
        OntologyNativeRelationSetRepairTest.C.encodeCanonical(review))).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void explicitModelProjectionKeepsCompleteBackendStateAndOnlyHidesGeneratedControlLabels() throws Exception {
    ObjectNode[] fixture=endpointFixture();ObjectNode input=fixture[0],plainMap=fixture[1];
    var plain=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,plainMap);
    ObjectNode projectedMap=plainMap.deepCopy().put("nativeRelationSetModelProjection",
        "semantic-claims-with-private-validation-state");
    var projected=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,projectedMap);
    assertThat(projected.input()).isEqualTo(plain.input());
    assertThat(projected.schema()).isEqualTo(plain.schema());
    assertThat(projected.request().systemInstructions()).isEqualTo(plain.request().systemInstructions());
    ObjectNode visible=(ObjectNode)OntologyNativeRelationSetRepairTest.C.parseStrictJson(projected.request().untrustedInputJson());
    assertThat(visible.at("/endpointClaimContexts/object:one").has("semanticAcceptance")).isFalse();
    for(JsonNode evidence:visible.at("/endpointClaimContexts/object:one/claimEvidence")) {
      assertThat(evidence.path("literalStatus").isTextual()).isTrue();
      assertThat(evidence.path("contextBeforeAfterStatus").asText()).isEqualTo("NOT_VERIFIED_BY_LITERAL_LOCATION");
      for(JsonNode position:evidence.path("locations"))assertThat(position.has("semanticAcceptance")).isFalse();
    }
    assertThat(visible.at("/recordContexts/object:one").has("qualification")).isFalse();
    assertThat(visible.at("/recordContexts/object:one/candidateState").has("recordValidationState")).isFalse();
    assertThat(visible.at("/recordContexts/object:one/candidateState/knownIssues"))
        .isEqualTo(plain.input().at("/recordContexts/object:one/candidateState/knownIssues"));
    assertThat(visible.path("knownIssues")).isEqualTo(plain.input().path("knownIssues"));
    assertThat(visible.path("records")).isEqualTo(plain.input().path("records"));
    assertThat(visible.at("/records/2/value/nature").asText()).isEqualTo("UNKNOWN");
    assertThat(visible.at("/records/2/value/instanceLocator/uniqueness").asText()).isEqualTo("NOT_ESTABLISHED");
    assertThat(visible.path("sourceUnits")).isEqualTo(plain.input().path("sourceUnits"));
    assertThat(visible.path("citationContexts")).isEqualTo(plain.input().path("citationContexts"));
    assertThat(OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(visible,projectedMap)).isEqualTo(input);
    assertThat(OntologyRefinementMaterial.prepareScopedLive("CHECK",visible,projectedMap).input()).isEqualTo(projected.input());
  }

  @Test
  void projectedCaptureCannotEraseIssuesChangeBusinessUnknownOrMasqueradeAsHistoricalInput() throws Exception {
    ObjectNode[] fixture=endpointFixture();ObjectNode input=fixture[0],map=fixture[1]
        .put("nativeRelationSetModelProjection","semantic-claims-with-private-validation-state");
    var prepared=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map);
    ObjectNode visible=(ObjectNode)OntologyNativeRelationSetRepairTest.C.parseStrictJson(prepared.request().untrustedInputJson());
    ObjectNode lostIssue=visible.deepCopy();
    lostIssue.with("recordContexts").with("object:one").with("candidateState").putArray("knownIssues");
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(lostIssue,map))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode changed=visible.deepCopy();((ObjectNode)changed.at("/records/2/value")).put("nature","SOURCE_IMPLEMENTATION");
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(changed,map))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(prepared.input(),map))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode oldMap=map.deepCopy();oldMap.remove("nativeRelationSetModelProjection");
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(visible,oldMap))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode unknown=map.deepCopy().put("nativeRelationSetModelProjection","unknown-projection");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CHECK",input,unknown))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongContract=map.deepCopy().put("nativeRelationSetCheckMode","review-bound-source-evidence");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CHECK",input,wrongContract))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongStage=map.deepCopy();wrongStage.with("scopedReadingTask").put("stage","CORRECT");
    assertThatThrownBy(()->OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,wrongStage))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void scopedProjectionKeepsSelectedClaimIssuesAndUnknownPathsWithoutChangingPrivateHistory() throws Exception {
    ObjectNode[] fixture=endpointFixture();ObjectNode input=fixture[0],map=fixture[1];
    ArrayNode selectedIssues=(ArrayNode)map.at("/nativeRecordContexts/object:one/candidateState/knownIssues");
    selectedIssues.addObject().put("issueRef","issue:discriminator").put("code","ONTOLOGY_QUOTE_MISMATCH")
        .put("fieldPath","/ontology/entities/1/discriminator/typeValues/0/evidence/0");
    selectedIssues.addObject().put("issueRef","issue:whole").put("code","UNKNOWN_SCOPE")
        .put("fieldPath","/ontology/entities/1");
    selectedIssues.addObject().put("issueRef","issue:outside").put("code","UNKNOWN_SCOPE")
        .put("fieldPath","/ontology/entities/9/behavior/0/evidence/0");
    selectedIssues.addObject().put("issueRef","issue:no-path").put("code","UNKNOWN_SCOPE");
    selectedIssues.addObject().put("issueRef","issue:unknown-relative").put("code","UNKNOWN_SCOPE")
        .put("fieldPath","/ontology/entities/1/absentField/evidence/0");
    selectedIssues.addObject().put("issueRef","issue:ancestor").put("code","UNKNOWN_SCOPE")
        .put("fieldPath","/ontology/entities");
    selectedIssues.addObject().put("issueRef","issue:root").put("code","UNKNOWN_SCOPE").put("fieldPath","/");
    ObjectNode unused=map.with("nativeRecordContexts").putObject("object:zero")
        .put("qualification","FROZEN_ENDPOINT_CANDIDATE").put("useTaskRef","local:neutral")
        .put("valueSha256",OntologyNativeRelationSetRepairTest.hash(input.at("/records/1/value")))
        .put("referenceTaskRef","reference:neutral").put("scopeRef","scope:neutral");
    unused.putObject("selectedSource");
    unused.putObject("candidateState").put("recordValidationState","ISOLATED").putArray("knownIssues")
        .addObject().put("issueRef","issue:unselected-behavior").put("code","ONTOLOGY_QUOTE_MISMATCH")
        .put("fieldPath","/ontology/entities/0/behavior/0/evidence/0");
    ObjectNode oldMap=map.deepCopy().put("nativeRelationSetModelProjection",
        "semantic-claims-with-private-validation-state");
    var old=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,oldMap);
    map.put("nativeRelationSetModelProjection","semantic-claims-with-scoped-validation-issues");
    assertThatCode(()->OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map)).doesNotThrowAnyException();
    var scoped=OntologyRefinementMaterial.prepareScopedLive("CHECK",input,map);
    assertThat(scoped.input()).isEqualTo(old.input());
    assertThat(scoped.schema()).isEqualTo(old.schema());
    assertThat(scoped.request().systemInstructions()).isEqualTo(old.request().systemInstructions());
    ObjectNode visible=(ObjectNode)OntologyNativeRelationSetRepairTest.C.parseStrictJson(scoped.request().untrustedInputJson());
    assertThat(visible.at("/recordContexts/object:one/candidateState/knownIssues"))
        .extracting(i->i.path("issueRef").asText())
        .containsExactly("issue:condition","issue:discriminator","issue:whole","issue:outside","issue:no-path",
            "issue:unknown-relative","issue:ancestor","issue:root");
    assertThat(visible.at("/endpointClaimContexts/object:one/knownIssues"))
        .extracting(i->i.at("/issue/issueRef").asText())
        .containsExactly("issue:condition","issue:discriminator","issue:whole","issue:outside","issue:no-path",
            "issue:unknown-relative","issue:ancestor","issue:root");
    assertThat(visible.at("/recordContexts/object:zero/candidateState/knownIssues/0/issueRef").asText())
        .isEqualTo("issue:unselected-behavior");
    assertThat(visible.path("records")).isEqualTo(old.input().path("records"));
    assertThat(visible.path("sourceUnits")).isEqualTo(old.input().path("sourceUnits"));
    assertThat(visible.path("knownIssues")).isEqualTo(old.input().path("knownIssues"));
    assertThat(scoped.input().at("/recordContexts/object:one/candidateState/knownIssues")).hasSize(9);
    assertThat(OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(visible,map)).isEqualTo(input);
    ObjectNode hiddenRelated=visible.deepCopy();
    ((ArrayNode)hiddenRelated.at("/recordContexts/object:one/candidateState/knownIssues")).remove(0);
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(hiddenRelated,map))
        .isInstanceOf(IllegalArgumentException.class);
    ObjectNode fakeScope=visible.deepCopy();fakeScope.with("endpointClaimContexts").with("object:one")
        .putArray("claimPaths").add("/behavior");
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(fakeScope,map))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(()->OntologyRefinementMaterial.authenticateNativeRepairPresentedInput(visible,oldMap))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
