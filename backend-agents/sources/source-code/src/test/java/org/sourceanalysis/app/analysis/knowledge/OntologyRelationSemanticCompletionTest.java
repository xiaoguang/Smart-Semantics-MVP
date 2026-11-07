package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

class OntologyRelationSemanticCompletionTest {
  private static final ObjectMapper JSON = new ObjectMapper();

  private static ObjectNode readinessView() throws Exception {
    ObjectNode view=roleView();
    ((ObjectNode)view.path("effectiveCatalog")).set("records",quantityView().at("/effectiveCatalog/records").deepCopy());
    return view;
  }

  private static ObjectNode readinessFacts(ObjectNode view) throws Exception {
    ObjectNode facts=roleFacts(view);
    facts.set("quantityCandidates",quantityFacts(view).path("quantityCandidates").deepCopy());
    return facts;
  }

  @Test void newAssessmentRuleRetainsAllV22MechanismsBeforeAddingMetadata() throws Exception {
    ObjectNode original=readinessView(),before=original.deepCopy(),after=original.deepCopy();
    applyScoped(before,readinessFacts(before));
    ObjectNode next=readinessFacts(after).put("ruleVersion","scoped-reference-rule-v4");
    applyScoped(after,next);
    assertThat(after.path("effectiveCatalog")).as("v4 must retain local edges, both roles and raw records").isEqualTo(before.path("effectiveCatalog"));
    for(String field:java.util.List.of("quantityPresentations","relationRoleGroups","operationPairDecisions","displayGroups"))
      assertThat(after.path("semanticCorrespondenceResolution").path(field)).as(field).isEqualTo(before.path("semanticCorrespondenceResolution").path(field));
  }

  @Test void ruleV4KeepsReportV7AndDoesNotAcquireRuleV5AssessmentFields() throws Exception {
    ObjectNode view=readinessView(),facts=readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4");
    facts.putArray("effectCandidates").add(effectFacts(view,"old-link","QUERY_FILTER",false));
    applyScoped(view,facts);
    JsonNode report=view.path("semanticCorrespondenceResolution"),row=report.path("effectConditions").get(0);
    assertThat(report.path("schemaVersion").asText()).isEqualTo("ontology-semantic-correspondence-resolution-v7");
    assertThat(row.path("persistenceProven").asBoolean()).isFalse();
    assertThat(row.path("reversalProven").asBoolean()).isFalse();
    assertThat(row.path("completeAlgorithmVerified").asBoolean()).isFalse();
    for(String field:java.util.List.of("sourceAvailability","reviewState","persistenceAssessment","reversalAssessment","algorithmAssessment"))
      assertThat(row.has(field)).as(field).isFalse();
  }

  @Test void unreviewedNewFacetDoesNotRevokeExistingAdoption() throws Exception {
    ObjectNode view=readinessView(),facts=readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4");
    facts.putArray("effectCandidates");
    applyScoped(view,facts);
    assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions/0/applied").asBoolean()).isTrue();
    assertThat(view.at("/semanticCorrespondenceResolution/quantityPresentations")).hasSize(2);
    assertThat(view.at("/semanticCorrespondenceResolution/typeScopeAssessments").isArray()).isTrue();
    assertThat(view.at("/semanticCorrespondenceResolution/quantityComparability/0/state").asText()).isEqualTo("MEASUREMENT_BASIS_MISSING");
    assertThat(view.at("/semanticCorrespondenceResolution/effectConditions").isArray()).isTrue();
  }

  private static ObjectNode effectFacts(ObjectNode view,String ref,String kind,boolean withActions) throws Exception {
    ObjectNode record=(ObjectNode)view.at("/effectiveCatalog/relations/0");
    ObjectNode fact=node("{}").put("recordRef",ref).put("expectedRecordSha256",canonicalHash(record)).put("modelReviewState","CONFLICT_REVIEW");
    ObjectNode card=fact.putObject("reviewedCard").put("fromRef",record.path("from").asText()).put("toRef",record.path("to").asText()).put("businessMeaning","existing reviewed effect");
    card.set("connections",record.path("connections").deepCopy());
    card.putArray("constraints").addObject().put("kind",kind).put("text","existing operation guard");
    var actions=card.putArray("actions");if(withActions)actions.addObject().put("title","existing action");
    card.putArray("outcomes").addObject().put("text","existing reviewed result");
    ObjectNode proofs=fact.putObject("facetProofs");
    for(String part:java.util.List.of("connection","constraints","actions","outcomes")){
      card.withObject("/assessment/blocks").putObject(part).put("status","VERIFIED");proofs.putArray(part).add("verified-source");
    }
    fact.putArray("sourceQueryConditions").addObject().put("operation","QUERY").put("kind","QUERY_DYNAMIC_FILTER").put("when","approvalFlag").put("expression","and h.status = 1").put("optional",true);
    return fact;
  }

  @Test void reusesReviewedCorrespondenceWithoutPromotingTypeIdentity() throws Exception {
    ObjectNode view=readinessView();ObjectNode mapping=view.withObject("/semanticCorrespondenceResolution").withArray("representations").addObject()
        .put("memberRef","query-parent").put("representativeRef","old-parent").put("applied",true).put("authority","EXACT_ORIGINAL_TARGET_AND_DECLARED_PARENT");
    mapping.putObject("sourceAnchor").put("sourceKind","CURRENT_CANONICAL_RECORD_V1").put("responseFingerprint","a".repeat(64)).put("path","/ontology/entities/0");
    ObjectNode facts=readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4");
    ObjectNode candidate=facts.putArray("typeMappingCandidates").addObject().put("leftRef","query-parent").put("rightRef","old-parent")
        .put("expectedLeftSha256",canonicalHash(view.at("/effectiveCatalog/objects/1"))).put("expectedRightSha256",canonicalHash(view.at("/effectiveCatalog/objects/0")))
        .put("acceptedMappingSha256",canonicalHash(mapping));
    candidate.set("acceptedMapping",mapping.deepCopy());applyScoped(view,facts);
    JsonNode rows=view.at("/semanticCorrespondenceResolution/typeScopeAssessments");
    assertThat(rows.toString()).contains("REUSE_ACCEPTED_MAPPING","REPRESENTATION_IDENTITY");
    for(JsonNode row:rows)assertThat(row.path("globalTypeIdentityApplied").asBoolean()).isFalse();
  }

  @Test void typeScopeReviewIsSharedWithoutDroppingAcceptedPairs() throws Exception {
    ObjectNode view=readinessView();applyScoped(view,readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4"));
    JsonNode rows=view.at("/semanticCorrespondenceResolution/typeScopeAssessments");
    assertThat(rows).hasSize(2);assertThat(rows.toString()).contains("QUERY_WITHIN_TYPE","ENTITY_TYPE","UNRESOLVED","SCOPED_APPLICABILITY_ONLY");
    assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions")).hasSize(2);
  }

  @Test void typeUnknownAndDifferentStayDistinct() throws Exception {
    ObjectNode view=readinessView(),facts=readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4");
    facts.putArray("typeMappingCandidates").addObject().put("leftRef","query-parent").put("rightRef","old-parent").put("accepted",true);
    applyScoped(view,facts);String rows=view.at("/semanticCorrespondenceResolution/typeScopeAssessments").toString();
    assertThat(rows).contains("UNRESOLVED").doesNotContain("REUSE_ACCEPTED_MAPPING");
    assertThat(view.at("/effectiveCatalog/objects")).hasSize(5);
  }

  @Test void quantityComparisonRequiresMeasurementBasis() throws Exception {
    ObjectNode view=readinessView(),facts=readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4");
    for(JsonNode q:facts.path("quantityCandidates"))((ObjectNode)q.path("originalRecord")).put("unit","identical text").put("currency","CNY");
    applyScoped(view,facts);JsonNode rows=view.at("/semanticCorrespondenceResolution/quantityComparability");
    assertThat(rows).hasSize(2);for(JsonNode q:rows){assertThat(q.path("state").asText()).isEqualTo("MEASUREMENT_BASIS_MISSING");assertThat(q.path("automaticComparabilityEnabled").asBoolean()).isFalse();}
  }

  @Test void quantityInheritanceDoesNotProveAggregateComparability() throws Exception {
    ObjectNode view=readinessView();JsonNode operands=view.at("/effectiveCatalog/records/2/operands").deepCopy();
    applyScoped(view,readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4"));
    assertThat(view.at("/semanticCorrespondenceResolution/quantityComparability/0/missingEvidence").isArray()).isTrue();
    assertThat(view.at("/effectiveCatalog/records/2/operands")).isEqualTo(operands);
  }

  @Test void currencyUnknownDoesNotAcquireDefaultCurrency() throws Exception {
    ObjectNode view=readinessView();applyScoped(view,readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4"));
    JsonNode row=view.at("/semanticCorrespondenceResolution/quantityComparability/1");
    assertThat(row.path("missingEvidence").toString()).contains("CURRENCY_BASIS_NOT_DECLARED");
    assertThat(row.has("currencyCode")).isFalse();
  }

  @Test void effectGuardsRemainBoundToTheirOperationAndRole() throws Exception {
    ObjectNode view=readinessView(),facts=readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4");
    facts.putArray("effectCandidates").add(effectFacts(view,"old-link","QUERY_FILTER",false));applyScoped(view,facts);
    JsonNode row=view.at("/semanticCorrespondenceResolution/effectConditions/0");
    assertThat(row.path("state").asText()).isEqualTo("REVIEWED_FACET_AVAILABLE");
    assertThat(row.path("sourceQueryConditions").get(0).path("when").asText()).isEqualTo("approvalFlag");
    assertThat(row.path("currentFacetState").asText()).isEqualTo("SOURCE_FACET_ONLY");
    assertThat(row.path("completeAlgorithmVerified").asBoolean()).isFalse();
  }

  @Test void verifiedEmptyActionDoesNotProveStockPersistence() throws Exception {
    ObjectNode view=readinessView(),facts=readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4");
    facts.putArray("effectCandidates").add(effectFacts(view,"old-link","QUERY_FILTER",false));applyScoped(view,facts);
    JsonNode row=view.at("/semanticCorrespondenceResolution/effectConditions/0");
    assertThat(row.path("actionApplicability").asText()).isEqualTo("NOT_APPLICABLE");
    assertThat(row.path("persistenceProven").asBoolean()).isFalse();assertThat(row.path("reversalProven").asBoolean()).isFalse();
  }

  @Test void currentReviewedRejectionDoesNotRewriteHistoricalConflict() throws Exception {
    ObjectNode view=readinessView(),facts=readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4");
    facts.putArray("effectCandidates").add(effectFacts(view,"old-link","ACTION_REJECTION",true));applyScoped(view,facts);
    JsonNode row=view.at("/semanticCorrespondenceResolution/effectConditions/0");
    assertThat(row.path("originalModelReviewState").asText()).isEqualTo("CONFLICT_REVIEW");
    assertThat(row.path("operation").asText()).isEqualTo("SAVE_VALIDATION");
    assertThat(row.path("sourceQueryConditions")).isEmpty();
    assertThat(row.path("conditions").get(0).path("kind").asText()).isEqualTo("ACTION_REJECTION");
  }

  @Test void partialEffectEvidenceKeepsIndependentReferences() throws Exception {
    ObjectNode view=readinessView(),facts=readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4");JsonNode raw=view.path("effectiveCatalog").deepCopy();
    var effects=facts.putArray("effectCandidates");effects.add(effectFacts(view,"old-link","QUERY_FILTER",false));
    effects.add(effectFacts(view,"old-alt","ACTION_PRECONDITION",true).put("expectedRecordSha256","wrong"));applyScoped(view,facts);
    JsonNode rows=view.at("/semanticCorrespondenceResolution/effectConditions");assertThat(rows).hasSize(2);
    assertThat(rows.get(0).path("state").asText()).isEqualTo("REVIEWED_FACET_AVAILABLE");
    assertThat(rows.get(1).path("state").asText()).isEqualTo("REVIEW_REQUIRED");
    assertThat(view.path("effectiveCatalog").path("records")).isEqualTo(raw.path("records"));
    assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions/0/applied").asBoolean()).isTrue();
  }

  @Test void assessmentAuthorityNeedsExactSourceAndPreimage() throws Exception {
    ObjectNode view=readinessView(),facts=readinessFacts(view).put("ruleVersion","scoped-reference-rule-v4");
    ObjectNode row=effectFacts(view,"old-link","QUERY_FILTER",false);((ObjectNode)row.path("facetProofs")).removeAll();facts.putArray("effectCandidates").add(row);
    applyScoped(view,facts);assertThat(view.at("/semanticCorrespondenceResolution/effectConditions/0/state").asText()).isEqualTo("REVIEW_REQUIRED");
  }

  private static ObjectNode quantityView() throws Exception {
    ObjectNode view = preservingFixture();
    var records = ((ObjectNode)view.path("effectiveCatalog")).withArray("records");
    records.add(node("{\"id\":\"quantity-a\",\"kind\":\"measures\",\"name\":\"same label\",\"owners\":[\"old-parent\"],\"quantityKind\":\"PHYSICAL_QUANTITY\",\"formula\":\"context with both outputs\",\"unit\":\"joint unit context\"}"));
    records.add(node("{\"id\":\"quantity-b\",\"kind\":\"measures\",\"name\":\"same label\",\"owners\":[\"old-parent\"],\"quantityKind\":\"MONEY\",\"formula\":\"context with both outputs\",\"unit\":\"joint unit context\"}"));
    records.add(node("{\"id\":\"metric-b\",\"kind\":\"metrics\",\"formula\":\"sum(x.value_b)\",\"operands\":[\"quantity-b\",\"quantity-b\"],\"unit\":\"joint metric context\"}"));
    return view;
  }

  private static ObjectNode quantityFacts(ObjectNode view) throws Exception {
    ObjectNode facts = scopedFacts(view).put("ruleVersion", "scoped-reference-rule-v3");
    var candidates = facts.putArray("quantityCandidates");
    for (int i=0;i<2;i++) {
      String id=i==0?"quantity-a":"quantity-b", expr=i==0?"sum(x.value_a)":"sum(x.value_b)";
      ObjectNode q=candidates.addObject().put("recordRef",id).put("expectedRecordSha256",canonicalHash(view.at("/effectiveCatalog/records/"+i)));
      q.putObject("originalRecord").put("key","raw-"+i).put("unit",i==0?"recorded unit":"currency not declared").put("sourceMeaning",expr);
      q.putObject("sourceOutput").put("expression",expr).put("qualified",true).putArray("proofRefs").add("verified-output-source");
      ObjectNode facet=q.putObject("reviewedFacet").put("status","VERIFIED").putObject("card");
      facet.put("unit","joint unit context").put("formulaExplanation","context with both outputs");
      facet.putArray("fieldPaths").addObject().put("source",expr).put("target",id+".value");
      facet.putArray("decisionBasis").add("same-source");
    }
    return facts;
  }

  @Test void quantityPresentationUsesOnlyItsExactOutput() throws Exception {
    ObjectNode view=quantityView();JsonNode raw=view.path("effectiveCatalog").deepCopy();
    applyScoped(view,quantityFacts(view));
    JsonNode presentations=view.at("/semanticCorrespondenceResolution/quantityPresentations");
    assertThat(presentations).hasSize(2);
    assertThat(presentations.get(0).at("/fieldOverrides/formula").asText()).isEqualTo("sum(x.value_a)");
    assertThat(presentations.get(1).at("/fieldOverrides/formula").asText()).isEqualTo("sum(x.value_b)");
    assertThat(view.path("effectiveCatalog").path("records")).isEqualTo(raw.path("records"));
    assertThat(view.at("/effectiveCatalog/records/2/operands")).isEqualTo(JSON.readTree("[\"quantity-b\",\"quantity-b\"]"));
  }

  @Test void sharedQuantityExplanationDoesNotBecomeEveryRecordsUnit() throws Exception {
    ObjectNode view=quantityView();applyScoped(view,quantityFacts(view));
    JsonNode rows=view.at("/semanticCorrespondenceResolution/quantityPresentations");
    assertThat(rows).hasSize(2);
    assertThat(rows.get(0).at("/fieldOverrides/unit").asText()).isEqualTo("recorded unit");
    assertThat(rows.get(1).at("/fieldOverrides/unit").asText()).isEqualTo("currency not declared");
    assertThat(rows.get(0).path("sharedContext").toString()).contains("joint unit context");
  }

  @Test void quantityPresentationRejectsWrongPreimageAndAmbiguousOutput() throws Exception {
    ObjectNode view=quantityView(),facts=quantityFacts(view);
    ((ObjectNode)facts.at("/quantityCandidates/0")).put("expectedRecordSha256","wrong");
    applyScoped(view,facts);
    JsonNode rows=view.at("/semanticCorrespondenceResolution/quantityPresentations");
    assertThat(rows).hasSize(1);assertThat(rows.get(0).path("recordRef").asText()).isEqualTo("quantity-b");
    assertThat(view.path("issues").toString()).contains("QUANTITY_PRESENTATION_UNRESOLVED");
  }

  private static ObjectNode roleView() throws Exception {
    ObjectNode view=preservingFixture();var relations=((ObjectNode)view.path("effectiveCatalog")).withArray("relations");
    ObjectNode alternate=((ObjectNode)relations.get(0)).deepCopy().put("id","old-alt");
    ((ObjectNode)alternate.at("/connections/0")).put("source","Line.alternate_resource_id");relations.add(alternate);
    ObjectNode query=((ObjectNode)relations.get(1)).deepCopy().put("id","query-alt");
    ((ObjectNode)query.at("/connections/0")).put("holderField","alternate_resource_id");relations.add(query);
    ObjectNode dual=alternate.deepCopy().put("id","dual-link").put("relationFacet","field-reference");
    dual.withArray("connections").insert(0,relations.get(0).path("connections").get(0).deepCopy());relations.add(dual);
    relations.add(dual.deepCopy().put("id","joint-check").put("relationFacet","condition"));
    ObjectNode graph=(ObjectNode)view.at("/effectiveCatalog/overviewGraph");
    graph.withArray("edges").add(((ObjectNode)graph.at("/edges/0")).deepCopy().put("id","alternate-edge").put("relationKey","old-alt")
        .set("fieldConnections",alternate.path("connections").deepCopy()));
    for (String ref:java.util.List.of("dual-link","joint-check")) for (int i=0;i<2;i++) {
      ObjectNode edge=((ObjectNode)graph.at("/edges/0")).deepCopy().put("id",ref+"-"+i).put("relationKey",ref)
          .put("relationFacet",ref.equals("joint-check")?"condition":"field-reference");
      edge.putArray("fieldConnections").add(dual.path("connections").get(i).deepCopy());graph.withArray("edges").add(edge);
    }
    return view;
  }

  private static ObjectNode roleFacts(ObjectNode view) throws Exception {
    ObjectNode facts=scopedFacts(view).put("ruleVersion","scoped-reference-rule-v3");facts.putArray("quantityCandidates");
    ObjectNode alt=((ObjectNode)facts.at("/scopes/0/pairs/0")).deepCopy().put("oldRecordRef","old-alt").put("currentRecordRef","query-alt");
    alt.put("expectedOldRecordSha256",canonicalHash(view.at("/effectiveCatalog/relations/2")))
        .put("expectedCurrentRecordSha256",canonicalHash(view.at("/effectiveCatalog/relations/3")));
    ((ObjectNode)alt.at("/reviewedCard/connections/0")).put("source","Line.alternate_resource_id");
    ((ObjectNode)alt.at("/queryBindings/0")).put("holderField","alternate_resource_id");
    ((ObjectNode)facts.at("/scopes/0")).withArray("pairs").add(alt);
    var candidates=facts.putArray("roleCandidates");
    for (String ref:java.util.List.of("old-link","old-alt","dual-link","joint-check")) {
      JsonNode record=null;for(JsonNode v:view.at("/effectiveCatalog/relations"))if(ref.equals(v.path("id").asText()))record=v;
      ObjectNode row=candidates.addObject().put("recordRef",ref).put("expectedRecordSha256",canonicalHash(record))
          .put("scopeKey","opaque-scope").put("modelReviewState",ref.equals("joint-check")?"CONFLICT_REVIEW":"REVIEWED_CANDIDATE");
      row.putArray("proofRefs").add("verified-source");row.putArray("operationWitnessRefs").add("shared-physical-operation");
      ObjectNode card=row.putObject("reviewedCard").put("fromRef",record.path("from").asText()).put("toRef",record.path("to").asText());
      card.set("connections",record.path("connections").deepCopy());card.set("conditions",record.path("conditions").deepCopy());
      ObjectNode blocks=card.putObject("assessment").putObject("blocks");
      for(String kind:java.util.List.of("connection","constraints","actions"))blocks.putObject(kind).put("status","VERIFIED");
      card.putArray("constraints").addObject().put("text",ref.equals("joint-check")?"both resource roles must differ":"preserve this operation guard");
    }
    return facts;
  }

  @Test void roleGroupsUsePhysicalMechanismAndLocalEdgeIdentity() throws Exception {
    ObjectNode view=roleView();applyScoped(view,roleFacts(view));
    JsonNode groups=view.at("/semanticCorrespondenceResolution/relationRoleGroups");
    long roles=java.util.stream.StreamSupport.stream(groups.spliterator(),false).filter(x->"ROLE".equals(x.path("groupKind").asText())).count();
    assertThat(roles).isEqualTo(2);
    java.util.List<String> edgeIds=new java.util.ArrayList<>();for(JsonNode e:view.at("/effectiveCatalog/overviewGraph/edges"))edgeIds.add(e.path("id").asText());
    assertThat(edgeIds).contains("reference-edge","alternate-edge").doesNotContain("dual-link-0","dual-link-1");
  }

  @Test void sharedConstraintKeepsBothRolesWithoutMixingOperationConditions() throws Exception {
    ObjectNode view=roleView();JsonNode raw=view.at("/effectiveCatalog/relations").deepCopy();applyScoped(view,roleFacts(view));
    JsonNode shared=null;for(JsonNode g:view.at("/semanticCorrespondenceResolution/relationRoleGroups"))if("SHARED_CONSTRAINT".equals(g.path("groupKind").asText()))shared=g;
    assertThat(shared).isNotNull();assertThat(shared.path("constraints").toString()).contains("both resource roles must differ");
    assertThat(shared.path("roleGroupRefs")).hasSize(2);assertThat(shared.path("modelReviewState").asText()).isEqualTo("CONFLICT_REVIEW");
    assertThat(view.at("/effectiveCatalog/relations")).isEqualTo(raw);
    assertThat(view.at("/effectiveCatalog/overviewGraph/edges").toString()).contains("joint-check-0","joint-check-1");
    assertThat(view.at("/semanticCorrespondenceResolution/displayGroups/0/operationObservations/0/conditions").toString()).contains("write-only guard").doesNotContain("read-only guard");
  }

  @Test void roleGroupingLeavesBindingsAndUnselectedEdgesUnchanged() throws Exception {
    ObjectNode view=roleView();JsonNode before=nonTargetEdges(view.at("/effectiveCatalog/overviewGraph"));applyScoped(view,roleFacts(view));
    for(JsonNode edge:before)if(!edge.path("id").asText().startsWith("dual-link-")) {
      JsonNode found=null;for(JsonNode after:view.at("/effectiveCatalog/overviewGraph/edges"))if(edge.path("id").equals(after.path("id")))found=after;
      assertThat(found).as(edge.path("id").asText()).isEqualTo(edge);
    }
  }

  @Test void quantityAndRoleRulesDoNotDependOnBusinessNames() throws Exception {
    ObjectNode view=roleView();for(JsonNode r:view.at("/effectiveCatalog/relations"))((ObjectNode)r).put("name","unrelated neutral vocabulary");
    applyScoped(view,roleFacts(view));
    assertThat(view.at("/effectiveCatalog/overviewGraph/edges").toString()).doesNotContain("dual-link-0","dual-link-1");
  }

  @Test void selectedArchiveRetainsOnlyRequestedQuantityFacets(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
    ObjectNode source=node("{\"measures\":[{\"key\":\"q-a\",\"unit\":\"recorded unit\"},{\"key\":\"q-b\"}],\"metrics\":[],\"facetAuditLayer\":{\"records\":[{\"recordRef\":\"q-a\",\"status\":\"VERIFIED\"},{\"recordRef\":\"q-b\"}]},\"provenanceByRef\":{\"q-a\":{\"recordPointer\":\"/measures/0\"},\"q-b\":{}}}");
    byte[] bytes=source.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);java.nio.file.Path file=dir.resolve("archive.json");java.nio.file.Files.write(file,bytes);
    ObjectNode entry=node("{}").put("bytes",bytes.length).put("sha256",OntologyRefinementImport.sha256(bytes));
    Method m=OntologyBusinessViewImport.class.getDeclaredMethod("readSelectedArchive",java.nio.file.Path.class,ObjectNode.class,java.util.Set.class);m.setAccessible(true);
    JsonNode read=(JsonNode)m.invoke(null,file,entry,java.util.Set.of("q-a"));
    assertThat(read.path("measures")).hasSize(1);assertThat(read.at("/facetAuditLayer/records")).hasSize(1);
    assertThat(read.at("/facetAuditLayer/records/0/recordRef").asText()).isEqualTo("q-a");
    assertThat(read.toString()).doesNotContain("q-b");
  }

  @Test void sqlOutputRequiresOneExactProjectionAndRejectsUnsupportedClosure() {
    String sql="<select id='neutral'>select ifnull(sum(x.amount),0) amount,sum(x.count) quantity from lines x</select>";
    assertThat(OntologyRelationSemanticCompletion.hasUniqueSourceOutput(sql,"sum(x.amount)")).isTrue();
    assertThat(OntologyRelationSemanticCompletion.hasUniqueSourceOutput(sql,"sum(x.other_amount)")).isFalse();
    assertThat(OntologyRelationSemanticCompletion.hasUniqueSourceOutput("<select id='neutral'>select sum(x.amount) a,sum(x.amount) b from lines x</select>","sum(x.amount)")).isFalse();
    assertThat(OntologyRelationSemanticCompletion.hasUniqueSourceOutput("<select id='neutral'>select sum(x.amount) from lines x<include refid='unbound'/></select>","sum(x.amount)")).isFalse();
  }

  @Test void conflictingModelStatesCannotHideAFieldMemberEvenWhenFacetsAreVerified() throws Exception {
    ObjectNode view=roleView(),facts=roleFacts(view);
    for(JsonNode fact:facts.path("roleCandidates"))((ObjectNode)fact).put("modelReviewState","CONFLICT_REVIEW");
    applyScoped(view,facts);
    assertThat(view.at("/effectiveCatalog/overviewGraph/edges").toString()).contains("dual-link-0","dual-link-1");
  }

  @Test void badRoleSourceDoesNotRemoveCorrectSiblingOrOriginalMember() throws Exception {
    for(String fault:java.util.List.of("HASH","SOURCE","SCOPE")) {
      ObjectNode view=roleView(),facts=roleFacts(view),dual=(ObjectNode)facts.at("/roleCandidates/2");
      if(fault.equals("HASH"))dual.put("expectedRecordSha256","wrong");
      if(fault.equals("SOURCE"))dual.putArray("proofRefs");
      if(fault.equals("SCOPE"))dual.put("scopeKey","another-scope");
      applyScoped(view,facts);
      assertThat(view.at("/effectiveCatalog/overviewGraph/edges").toString()).contains("dual-link-0","dual-link-1","reference-edge","alternate-edge");
      assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions/0/applied").asBoolean()).isTrue();
    }
  }

  @Test void ambiguousQuantityTargetRetainsOriginalAndIndependentQuantity() throws Exception {
    ObjectNode view=quantityView(),facts=quantityFacts(view),card=(ObjectNode)facts.at("/quantityCandidates/0/reviewedFacet/card");
    card.withArray("fieldPaths").add(card.path("fieldPaths").get(0).deepCopy());
    applyScoped(view,facts);
    assertThat(view.at("/semanticCorrespondenceResolution/quantityPresentations")).hasSize(1);
    assertThat(view.at("/effectiveCatalog/records/0/unit").asText()).isEqualTo("joint unit context");
  }

  @Test
  void submittedReadablePackingRestoresTypedFactsWithoutInventingMissingColumns() throws Exception {
    Method method = OntologyBusinessViewImport.class.getDeclaredMethod("decodeReadableBusinessInput", ObjectNode.class);
    method.setAccessible(true);
    ObjectNode wire = node("""
        {"packingVersion":"business-view-readable-packing-v1","sourceFieldPresent":true,"sources":[],
         "objectColumns":[["expression","value"]],"textDictionary":["opaque text"],"sharedValues":[{"$r":[0,["kind","X"]]}],
         "content":{"facts":[{"$v":0}],"note":{"$text":0},"rows":{"$table":{"columns":["present","absent"],"layouts":[[0]],"rows":[[0,[null]]],"dictionaries":{},"prefixes":{}}}}}
        """);
    JsonNode decoded = (JsonNode) method.invoke(null, wire);
    assertThat(decoded.at("/facts/0/value").asText()).isEqualTo("X");
    assertThat(decoded.at("/note").asText()).isEqualTo("opaque text");
    assertThat(decoded.at("/rows/0/present").isNull()).isTrue();
    assertThat(decoded.at("/rows/0").has("absent")).isFalse();
  }

  @Test
  void scopedTypeCompatibilityDoesNotRequireGlobalTypeSameOrBusinessNames() throws Exception {
    Method method = OntologyRelationSemanticCompletion.class.getDeclaredMethod("compatibleTypeContext", JsonNode.class, JsonNode.class);
    method.setAccessible(true);
    JsonNode saved = JSON.readTree("[{\"expression\":\"kind\",\"value\":\"A\"},{\"expression\":\"category\",\"value\":\"B\"}]");
    JsonNode query = JSON.readTree("[{\"expression\":\"category\",\"value\":\"B\"}]");
    assertThat(method.invoke(null, saved, query)).isEqualTo(true);
    assertThat(method.invoke(null, saved, JSON.readTree("[{\"expression\":\"category\",\"value\":\"C\"}]"))).isEqualTo(false);
    assertThat(method.invoke(null, saved, JSON.readTree("[]"))).isEqualTo(false);
    assertThat(method.invoke(null, saved, JSON.readTree("[{\"expression\":\"category='B'\",\"value\":\"B\"}]"))).isEqualTo(false);
  }

  @Test
  void queryReferenceFactsResolvePhysicalFieldsAndKeepTwoRolesDistinct() throws Exception {
    Method method = OntologyRelationSemanticCompletion.class.getDeclaredMethod("queryReferenceFacts", ObjectNode.class);
    method.setAccessible(true);
    ObjectNode unit = node("{}");
    unit.put("text", "<select id='neutral'>select h.id from headers h left join lines x on x.header_id=h.id left join resources r on r.id=x.resource_id left join (select id as aid from resources) other on other.aid=x.alternate_resource_id where h.enabled=1</select>");
    JsonNode facts = (JsonNode) method.invoke(null, unit);
    assertThat(facts.toString()).contains("lines", "resource_id", "alternate_resource_id", "resources");
    java.util.Set<String> fields = new java.util.HashSet<>();
    for (JsonNode fact : facts) if ("lines".equals(fact.path("holderTable").asText()) && "resources".equals(fact.path("targetTable").asText())) {
      fields.add(fact.path("holderField").asText());
      assertThat(fact.path("targetField").asText()).isEqualTo("id");
    }
    assertThat(fields).containsExactlyInAnyOrder("resource_id", "alternate_resource_id");
  }

  private static ObjectNode scopedFixture() throws Exception {
    return node("""
        {"effectiveCatalog":{"objects":[
          {"id":"old-parent","displayRole":"BUSINESS"},{"id":"query-parent","displayRole":"OBSERVATION"},
          {"id":"old-child","contentParent":"old-parent"},{"id":"query-child","contentParent":"query-parent"},
          {"id":"target"}],"records":[],"relations":[
          {"id":"old-link","from":"old-child","to":"target","connections":[{"source":"Line.resource_id","target":"Resource.id"}],"conditions":["write-only guard"],"adoptionState":"NOT_ADOPTED"},
          {"id":"query-link","from":"query-child","to":"target","operation":"QUERY","connections":[{"holderField":"resource_id","holderRef":"query-child","targetRef":"target","targetIdentityField":"id"}],"conditions":[],"filters":[{"when":"readFlag","expression":"read-only guard"}],"adoptionState":"NOT_ADOPTED"}],
          "overviewGraph":{"nodes":[{"key":"old-parent"},{"key":"query-parent"},{"key":"target"}],"edges":[
            {"from":"old-parent","to":"target","relationKey":"old-link"},
            {"from":"query-parent","to":"target","relationKey":"query-link"}]}},
          "semanticCorrespondenceResolution":{"schemaVersion":"ontology-semantic-correspondence-resolution-v4","displayGroups":[],"adoptionReceipts":[],"relationComparisons":[{"recordRef":"query-link","decision":"UNRESOLVED","applied":false}]}}
        """);
  }

  private static String canonicalHash(JsonNode value) {
    return OntologyRefinementImport.sha256(new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(value).copyToByteArray());
  }

  private static ObjectNode scopedFacts(ObjectNode view) throws Exception {
    ObjectNode result = node("""
      {"schemaVersion":"ontology-scoped-reference-evidence-v1","scopes":[
        {"scopeKey":"opaque-scope","legacyTypeRef":"old-parent","queryUseRef":"query-parent",
         "oldTypeValues":[{"expression":"kind","value":"X"},{"expression":"category","value":"Y"}],
         "queryTypeValues":[{"expression":"category","value":"Y"}],
         "typedFactOrigins":[{"sha256":"original-submitted-request","logicalPointer":"/readingRecords/1"}],
         "pairs":[{"oldRecordRef":"old-link","currentRecordRef":"query-link",
            "holderTables":["lines"],"targetTables":["resources"],
            "queryBindings":[{"holderTable":"lines","holderField":"resource_id","targetTable":"resources","targetField":"id"}],
            "reviewedCard":{"fromRef":"old-child","toRef":"target","connections":[{"source":"Line.resource_id","target":"Resource.id"}],
              "assessment":{"blocks":{"connection":{"status":"VERIFIED"},"constraints":{"status":"VERIFIED"},"actions":{"status":"VERIFIED"}}}},
            "sourceQualification":{"current":{"state":"VERIFIED"},"reviewed":{"state":"VERIFIED"}}}]}]}
      """);
    ObjectNode scope = (ObjectNode) result.at("/scopes/0");
    scope.put("expectedLegacyTypeSha256", canonicalHash(view.at("/effectiveCatalog/objects/0")));
    scope.put("expectedQueryUseSha256", canonicalHash(view.at("/effectiveCatalog/objects/1")));
    ObjectNode pair = (ObjectNode) scope.at("/pairs/0");
    pair.put("expectedOldRecordSha256", canonicalHash(view.at("/effectiveCatalog/relations/0")));
    pair.put("expectedCurrentRecordSha256", canonicalHash(view.at("/effectiveCatalog/relations/1")));
    return result;
  }

  private static void applyScoped(ObjectNode view, ObjectNode facts) throws Exception {
    Method qualify = OntologyBusinessViewImport.class.getDeclaredMethod("qualifyScopedReferenceFacts", ObjectNode.class, ObjectNode.class);
    qualify.setAccessible(true);
    Object context = qualify.invoke(null, view, facts);
    Method apply = OntologyRelationSemanticCompletion.class.getDeclaredMethod("resolveScopedReferenceOperations", ObjectNode.class, context.getClass());
    apply.setAccessible(true); apply.invoke(null, view, context);
  }

  private static ObjectNode preservingFixture() throws Exception {
    ObjectNode view = scopedFixture(), graph = (ObjectNode)view.at("/effectiveCatalog/overviewGraph");
    ((ObjectNode)graph.at("/edges/0")).put("id","reference-edge");
    ((ObjectNode)graph.at("/edges/0")).set("fieldConnections",view.at("/effectiveCatalog/relations/0/connections").deepCopy());
    ((ObjectNode)graph.at("/edges/0")).putArray("path").add("old-parent").add("old-child").add("target");
    ((ObjectNode)graph.at("/edges/1")).put("id","query-edge");
    graph.withArray("nodes").addObject().put("key","base");
    graph.withArray("nodes").addObject().put("key","metric");
    graph.withArray("edges").addAll((com.fasterxml.jackson.databind.node.ArrayNode)JSON.readTree("""
      [{"id":"roles-0","recordRef":"roles","from":"old-parent","to":"target","role":"source","path":["old-parent","old-child","target"],"fieldConnections":[{"source":"source_id"}],"kind":"links"},
       {"id":"roles-1","recordRef":"roles","from":"old-parent","to":"target","role":"destination","path":["old-parent","old-child","target"],"fieldConnections":[{"source":"destination_id"}],"kind":"links"},
       {"id":"metric-owner","recordRef":"metric","from":"old-parent","to":"metric","name":"ownership","kind":"binding"},
       {"id":"metric-input","recordRef":"metric","from":"base","to":"metric","name":"input","kind":"binding","operands":["base","base"]},
       {"id":"self-loop","recordRef":"roles","from":"target","to":"target","path":["target","old-child","target"],"kind":"binding","extra":{"ordered":[2,10,2]}}]
      """));
    return view;
  }

  private static JsonNode nonTargetEdges(JsonNode graph) {
    var result = JSON.createArrayNode();
    for (JsonNode edge : graph.path("edges"))
      if (!java.util.Set.of("old-link","query-link").contains(edge.path("relationKey").asText(edge.path("recordRef").asText()))) result.add(edge.deepCopy());
    return result;
  }

  private static void applyPreserving(ObjectNode view) throws Exception {
    applyScoped(view, scopedFacts(view).put("ruleVersion","scoped-reference-rule-v2"));
  }

  @Test
  void scopedAdoptionPreservesEveryNonTargetEdge() throws Exception {
    ObjectNode view = preservingFixture();
    JsonNode original = nonTargetEdges(view.at("/effectiveCatalog/overviewGraph"));
    applyPreserving(view);
    assertThat(nonTargetEdges(view.at("/effectiveCatalog/overviewGraph"))).isEqualTo(original);
    assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions/0/applied").asBoolean()).isTrue();
    assertThat(view.at("/effectiveCatalog/overviewGraph/edges")).hasSize(6);
  }

  @Test
  void oneRecordKeepsBothRoleSpecificEdges() throws Exception {
    ObjectNode view = preservingFixture(); applyPreserving(view);
    JsonNode edges = nonTargetEdges(view.at("/effectiveCatalog/overviewGraph"));
    assertThat(edges.at("/0/id").asText()).isEqualTo("roles-0");
    assertThat(edges.at("/1/id").asText()).isEqualTo("roles-1");
    assertThat(edges.at("/1/fieldConnections/0/source").asText()).isEqualTo("destination_id");
  }

  @Test
  void metricOwnerAndInputBindingsRemainDistinct() throws Exception {
    ObjectNode view = preservingFixture(); applyPreserving(view);
    JsonNode edges = nonTargetEdges(view.at("/effectiveCatalog/overviewGraph"));
    assertThat(edges.at("/2/from").asText()).isEqualTo("old-parent");
    assertThat(edges.at("/3/id").asText()).isEqualTo("metric-input");
    assertThat(edges.at("/3/from").asText()).isEqualTo("base");
    assertThat(edges.at("/3/operands")).isEqualTo(JSON.readTree("[\"base\",\"base\"]"));
  }

  @Test
  void sameRecordInDifferentGraphsDoesNotImportFirstGlobalEdge() throws Exception {
    ObjectNode view = preservingFixture(); ObjectNode graph = ((ObjectNode)view.at("/effectiveCatalog/overviewGraph")).deepCopy();
    ((ObjectNode)graph.at("/edges/2")).put("role","different-context").put("context","local-only");
    JsonNode before = nonTargetEdges(graph);
    ((ObjectNode)view.path("effectiveCatalog")).putArray("scopes").addObject().put("id","neutral-perspective").putObject("view").set("graph",graph);
    applyPreserving(view);
    assertThat(nonTargetEdges(view.at("/effectiveCatalog/scopes/0/view/graph"))).isEqualTo(before);
  }

  @Test
  void ambiguousLocalRepresentativeKeepsOriginalEdges() throws Exception {
    ObjectNode view = preservingFixture(), graph = (ObjectNode)view.at("/effectiveCatalog/overviewGraph");
    graph.withArray("edges").add(((ObjectNode)graph.at("/edges/0")).deepCopy().put("id","reference-alternate").put("role","alternate"));
    JsonNode before = graph.deepCopy(); applyPreserving(view);
    assertThat(graph).isEqualTo(before);
    assertThat(view.path("issues").toString()).contains("SCOPED_GRAPH_PROJECTION_UNRESOLVED");
  }

  @Test
  void uniqueLocalRepresentativeWithWrongFieldKeepsOriginalEdges() throws Exception {
    for (String fault : java.util.List.of("FIELD", "TARGET", "PATH")) {
      ObjectNode view = preservingFixture(), graph = (ObjectNode)view.at("/effectiveCatalog/overviewGraph");
      if (fault.equals("FIELD")) ((ObjectNode)graph.at("/edges/0/fieldConnections/0")).put("source","Line.other_resource_id");
      if (fault.equals("TARGET")) ((ObjectNode)graph.at("/edges/0")).put("to","old-parent");
      if (fault.equals("PATH")) ((ObjectNode)graph.at("/edges/0")).putArray("path").add("old-parent").add("another-child").add("target");
      JsonNode before = graph.deepCopy(); applyPreserving(view);
      assertThat(graph).as(fault).isEqualTo(before);
      assertThat(view.path("issues").toString()).as(fault).contains("SCOPED_GRAPH_PROJECTION_UNRESOLVED");
    }
  }

  @Test
  void preservingGraphRuleDoesNotUseBusinessNames() throws Exception {
    ObjectNode view = preservingFixture();
    for (String kind : java.util.List.of("objects", "relations"))
      for (JsonNode row : view.path("effectiveCatalog").path(kind)) ((ObjectNode)row).put("name","same arbitrary name");
    JsonNode untouched = nonTargetEdges(view.at("/effectiveCatalog/overviewGraph"));
    applyPreserving(view);
    assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions/0/applied").asBoolean()).isTrue();
    assertThat(nonTargetEdges(view.at("/effectiveCatalog/overviewGraph"))).isEqualTo(untouched);
    assertThat(view.at("/effectiveCatalog/objects")).hasSize(5);
  }

  @Test
  void unacceptedAndOutOfScopePairsDoNotChangeGraphs() throws Exception {
    ObjectNode view = preservingFixture(), facts = scopedFacts(view).put("ruleVersion","scoped-reference-rule-v2");
    ((ObjectNode)facts.at("/scopes/0/pairs/0")).put("expectedOldRecordSha256","0".repeat(64));
    JsonNode before = view.at("/effectiveCatalog/overviewGraph").deepCopy(); applyScoped(view,facts);
    assertThat(view.at("/effectiveCatalog/overviewGraph")).isEqualTo(before);
    ObjectNode other = preservingFixture(), query = (ObjectNode)other.at("/effectiveCatalog/overviewGraph").deepCopy();
    query.set("nodes",JSON.readTree("[{\"key\":\"query-parent\"},{\"key\":\"target\"}]"));
    JsonNode queryBefore = query.deepCopy();
    ((ObjectNode)other.path("effectiveCatalog")).putArray("scopes").addObject().put("id","query-only").putObject("view").set("graph",query);
    applyPreserving(other); assertThat(query).isEqualTo(queryBefore);
  }

  @Test
  void distinctPathsRepeatedOperandsAndSelfLoopsSurvive() throws Exception {
    ObjectNode view = preservingFixture(); JsonNode before = nonTargetEdges(view.at("/effectiveCatalog/overviewGraph"));
    applyPreserving(view); assertThat(nonTargetEdges(view.at("/effectiveCatalog/overviewGraph"))).isEqualTo(before);
  }

  @Test
  void legalScopedPairIsActuallyAdoptedAndKeepsIndependentOperationConditions() throws Exception {
    ObjectNode view = scopedFixture(), facts = scopedFacts(view);
    JsonNode objects = view.at("/effectiveCatalog/objects").deepCopy();
    JsonNode relations = view.at("/effectiveCatalog/relations").deepCopy();
    applyScoped(view, facts);
    assertThat(view.at("/semanticCorrespondenceResolution/useScopeDecisions/0/decision").asText()).isEqualTo("APPLY_VIEW");
    assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions/0/applied").asBoolean()).isTrue();
    assertThat(view.at("/semanticCorrespondenceResolution/relationComparisons/0/decision").asText()).isEqualTo("COMPLEMENTARY");
    assertThat(view.at("/semanticCorrespondenceResolution/displayGroups/0/operationObservations/0/conditions").toString()).contains("write-only guard").doesNotContain("readFlag");
    assertThat(view.at("/semanticCorrespondenceResolution/displayGroups/0/operationObservations/1/filters").toString()).contains("readFlag").doesNotContain("write-only guard");
    assertThat(view.at("/effectiveCatalog/objects")).isEqualTo(objects);
    assertThat(view.at("/effectiveCatalog/relations")).isEqualTo(relations);
    assertThat(view.at("/effectiveCatalog/overviewGraph/edges")).hasSize(1);
    assertThat(view.at("/effectiveCatalog/overviewGraph/nodes").toString()).doesNotContain("query-parent");
  }

  @Test
  void wrongScopedFieldAndStalePreimageCannotBeAdopted() throws Exception {
    for (String fault : java.util.List.of("FIELD", "PREIMAGE", "TYPE", "REVIEW", "CONFLICT")) {
      ObjectNode view = scopedFixture(), facts = scopedFacts(view);
      if (fault.equals("FIELD")) ((ObjectNode) facts.at("/scopes/0/pairs/0/queryBindings/0")).put("holderField", "alternate_resource_id");
      if (fault.equals("PREIMAGE")) ((ObjectNode) facts.at("/scopes/0/pairs/0")).put("expectedCurrentRecordSha256", "0".repeat(64));
      if (fault.equals("TYPE")) ((ObjectNode) facts.at("/scopes/0/queryTypeValues/0")).put("value", "different");
      if (fault.equals("REVIEW")) ((ObjectNode) facts.at("/scopes/0/pairs/0/reviewedCard/assessment/blocks/constraints")).put("status", "PENDING");
      if (fault.equals("CONFLICT")) ((ObjectNode) view.at("/semanticCorrespondenceResolution/relationComparisons/0")).put("decision", "DIFFERENT");
      applyScoped(view, facts);
      assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions/0/applied").asBoolean()).as(fault).isFalse();
      assertThat(view.at("/effectiveCatalog/overviewGraph/edges")).as(fault).hasSize(2);
      if (fault.equals("CONFLICT")) assertThat(view.at("/semanticCorrespondenceResolution/relationComparisons/0/decision").asText()).isEqualTo("DIFFERENT");
    }
  }

  @Test
  void queryPerspectiveKeepsItsOwnRecordAndReadOnlyDoesNotDemoteBusinessEntities() throws Exception {
    ObjectNode view = scopedFixture(), facts = scopedFacts(view);
    ObjectNode queryGraph = view.objectNode();
    queryGraph.set("nodes", JSON.readTree("[{\"key\":\"query-parent\"},{\"key\":\"target\"}]"));
    queryGraph.set("edges", JSON.readTree("[{\"from\":\"query-parent\",\"to\":\"target\",\"relationKey\":\"query-link\"}]"));
    ((ObjectNode)view.path("effectiveCatalog")).putArray("scopes").addObject().put("key","query-perspective").putObject("view").set("graph",queryGraph);
    JsonNode originalQueryGraph = queryGraph.deepCopy();
    applyScoped(view,facts);
    assertThat(view.at("/effectiveCatalog/scopes/0/view/graph")).isEqualTo(originalQueryGraph);
    ObjectNode other = scopedFixture(); ((ObjectNode)other.at("/effectiveCatalog/objects/1")).put("displayRole","BUSINESS");
    applyScoped(other,scopedFacts(other));
    assertThat(other.at("/effectiveCatalog/objects/1/displayRole").asText()).isEqualTo("BUSINESS");
    assertThat(other.at("/effectiveCatalog/overviewGraph/nodes").toString()).contains("query-parent");
  }

  @Test
  void actualNodeRefGraphContractProjectsOnlyTheAcceptedBusinessContext() throws Exception {
    ObjectNode view = scopedFixture(), facts = scopedFacts(view);
    ObjectNode graph = (ObjectNode)view.at("/effectiveCatalog/overviewGraph");
    graph.remove("nodes");graph.putArray("nodeRefs").add("old-parent").add("query-parent").add("target");
    ObjectNode business = graph.deepCopy();
    ((ObjectNode)view.path("effectiveCatalog")).putArray("scopes").addObject().put("key","existing-business").putObject("view").set("graph",business);
    applyScoped(view,facts);
    assertThat(view.at("/effectiveCatalog/overviewGraph/nodeRefs").toString()).doesNotContain("query-parent").contains("old-parent");
    assertThat(view.at("/effectiveCatalog/overviewGraph").has("nodes")).isFalse();
    assertThat(view.at("/effectiveCatalog/scopes/0/view/graph/edges")).hasSize(1);
  }

  @Test
  void renamedAndIdenticallyNamedObjectsDoNotDriveScopedAdoptionOrEntityMerging() throws Exception {
    ObjectNode view = scopedFixture();
    for (JsonNode o : view.at("/effectiveCatalog/objects")) ((ObjectNode)o).put("name", "same arbitrary label");
    for (JsonNode r : view.at("/effectiveCatalog/relations")) ((ObjectNode)r).put("name", "same arbitrary label");
    applyScoped(view,scopedFacts(view));
    assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions/0/applied").asBoolean()).isTrue();
    assertThat(view.at("/semanticCorrespondenceResolution/useScopeDecisions/0/typeIdentityDecision").asText()).isEqualTo("NOT_REQUESTED");
    assertThat(view.at("/effectiveCatalog/objects")).hasSize(5);
  }

  @Test
  void rejectedScopedSiblingDoesNotSuppressAcceptedPairOrItsRawOrigins() throws Exception {
    ObjectNode view = scopedFixture();
    ObjectNode bad = ((ObjectNode)view.at("/effectiveCatalog/relations/1")).deepCopy().put("id","query-bad");
    ((ObjectNode)view.path("effectiveCatalog")).withArray("relations").add(bad);
    ((ObjectNode)view.at("/effectiveCatalog/overviewGraph")).withArray("edges").addObject().put("from","query-parent").put("to","target").put("relationKey","query-bad");
    ObjectNode facts = scopedFacts(view), other = ((ObjectNode)facts.at("/scopes/0/pairs/0")).deepCopy();
    other.put("currentRecordRef","query-bad").put("expectedCurrentRecordSha256",canonicalHash(bad));
    ((ObjectNode)other.at("/queryBindings/0")).put("holderField","another_resource_id");
    ((ObjectNode)facts.at("/scopes/0")).withArray("pairs").add(other);
    JsonNode raw = view.at("/effectiveCatalog/relations").deepCopy();
    applyScoped(view,facts);
    assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions/0/applied").asBoolean()).isTrue();
    assertThat(view.at("/semanticCorrespondenceResolution/operationPairDecisions/1/applied").asBoolean()).isFalse();
    assertThat(view.at("/effectiveCatalog/relations")).isEqualTo(raw);
    assertThat(view.at("/effectiveCatalog/overviewGraph/edges")).hasSize(2);
  }

  private static ObjectNode node(String json) throws Exception {
    return (ObjectNode) JSON.readTree(json);
  }

  private static void complete(ObjectNode view, ObjectNode projection, ObjectNode packet)
      throws Exception {
    Class<?> type = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyRelationSemanticCompletion");
    Method method = type.getDeclaredMethod("complete", ObjectNode.class, ObjectNode.class, ObjectNode.class);
    method.setAccessible(true);
    method.invoke(null, view, projection, packet);
  }

  private static ObjectNode view() throws Exception {
    ObjectNode result = node("""
        {"objects":[{"id":"current:p","name":"Neutral document"},
          {"id":"current:c","name":"Neutral line"},{"id":"current:other","name":"Neutral line"}],
         "relations":[],"records":[],"presentationData":{"normalizedRecords":{"objects":[],"relations":[]}},
         "overviewGraph":{"nodes":[],"edges":[]},
         "memberEvidence":[
          {"id":"current:p","authority":"CURRENT_HANDOFF_DEPENDENCY","originalRecord":{"key":"source:parent"}},
          {"id":"current:c","authority":"CURRENT_HANDOFF_DEPENDENCY","originalRecord":{"key":"source:child"}},
          {"id":"current:other","authority":"CURRENT_HANDOFF_DEPENDENCY","originalRecord":{"key":"elsewhere:child"}}]}
        """);
    ObjectNode effective = JSON.createObjectNode();
    for (String field : java.util.List.of("objects", "relations", "records", "overviewGraph"))
      effective.set(field, result.remove(field));
    result.set("effectiveCatalog", effective);
    return result;
  }

  @Test
  void preservesExactDeclaredParentWithoutMergingEqualNames() throws Exception {
    ObjectNode view = view();
    ObjectNode projection = node("""
        {"protectedDependencies":[{"key":"source:child","documentRef":"source:parent"},
         {"key":"elsewhere:child","parentRef":"missing:parent"}],"protectedRecords":[]}
        """);
    complete(view, projection, node("{\"currentTargets\":[],\"currentSourceUnits\":[]}"));
    assertThat(view.at("/effectiveCatalog/objects/1/contentParent").asText()).isEqualTo("current:p");
    assertThat(view.at("/effectiveCatalog/objects/0/contentRefs/0").asText()).isEqualTo("current:c");
    assertThat(view.at("/effectiveCatalog/objects/2").has("contentParent")).isFalse();
    assertThat(view.at("/semanticRelationCompletion/parentFacts/0/authority").asText())
        .isEqualTo("SAME_SOURCE_DECLARATION");
    assertThat(view.at("/effectiveCatalog/objects")).hasSize(3);
    assertThat(view.at("/semanticRelationCompletion/issues").toString()).contains("PARENT_DEFINITION_MISSING");
  }

  @Test
  void cyclicParentsDoNotRemoveIndependentValidParent() throws Exception {
    ObjectNode view = view();
    ObjectNode projection = node("""
        {"protectedDependencies":[{"key":"source:parent","parentRef":"source:parent"},
         {"key":"source:child","parentRef":"source:parent"}],"protectedRecords":[]}
        """);
    complete(view, projection, node("{\"currentTargets\":[],\"currentSourceUnits\":[]}"));
    assertThat(view.at("/effectiveCatalog/objects/0").has("contentParent")).isFalse();
    assertThat(view.at("/effectiveCatalog/objects/1/contentParent").asText()).isEqualTo("current:p");
    assertThat(view.at("/semanticRelationCompletion/issues").toString()).contains("PARENT_CYCLE");
  }

  @Test
  void candidatesUseExactPhysicalFieldTokensAndRetainWholeOldRecord() throws Exception {
    ObjectNode view = view();
    ((ObjectNode) view.path("effectiveCatalog")).withArray("relations").add(node("""
        {"id":"old-neutral","name":"irrelevant wording","connections":[{"source":"line.resource_id","target":"resource.id"}],
         "conditions":[{"expression":"preserve old guard"}],"adoptionState":"NOT_ADOPTED"}
        """));
    ((ObjectNode) view.path("effectiveCatalog")).withArray("relations").add(node("{\"id\":\"not-a-match\",\"connections\":[{\"source\":\"line.other_resource_id\"}]}"));
    ObjectNode projection = node("{\"protectedDependencies\":[],\"protectedRecords\":[]}");
    ObjectNode packet = node("""
        {"currentTargets":[{"target":"opaque-slot","currentRecord":{"key":"new-key",
          "connections":[{"holderField":"resourceId","targetIdentityField":"id"}]}}],"currentSourceUnits":[]}
        """);
    complete(view, projection, packet);
    JsonNode menu = view.at("/semanticRelationCompletion/comparisonCandidates");
    assertThat(menu).hasSize(1);
    assertThat(menu.get(0).path("record")).isEqualTo(view.at("/effectiveCatalog/relations").get(0));
    assertThat(menu.get(0).path("status").asText()).isEqualTo("COMPARISON_ONLY");
    assertThat(view.at("/effectiveCatalog/relations/0/adoptionState").asText()).isEqualTo("NOT_ADOPTED");
  }

  private static ObjectNode sourcePacket(ObjectNode view, String body) throws Exception {
    ((ObjectNode) view.path("effectiveCatalog")).withArray("relations").add(node("""
        {"id":"current:r","from":"current:c","to":"current:p","conditions":[{"kind":"original guard"}],
         "adoptionState":"NOT_ADOPTED","formalState":"NOT_FORMALLY_ADMITTED"}
        """));
    view.withArray("memberEvidence").add(node("{\"id\":\"current:r\",\"authority\":\"CURRENT_HANDOFF_RECORD\",\"originalRecord\":{\"key\":\"source:r\"}}"));
    ObjectNode packet = node("""
        {"currentTargets":[{"target":"opaque","currentRecord":{"key":"source:r","connections":[]},
         "sourceReview":{"receipts":[{"location":{"path":"neutral.xml","sha256":"file-sha","sourceStartOffsetUtf16":100}}]}}],
         "currentSourceUnits":[{"sourcePath":"neutral.xml","sourceFileSha256":"file-sha","sourceStartOffsetUtf16":100,"proofId":"opaque-proof"}]}
        """);
    ((ObjectNode) packet.at("/currentTargets/0/sourceReview/receipts/0")).put("quote", body);
    ObjectNode unit = (ObjectNode) packet.at("/currentSourceUnits/0");
    unit.put("text", body);
    unit.put("textSha256", java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
        .digest(body.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
    return packet;
  }

  @Test
  void queryFiltersStayOptionalAndSeparateFromBusinessConditions() throws Exception {
    ObjectNode view = view();
    ObjectNode packet = sourcePacket(view, """
        <select id="neutral">select x.id from thing x where x.created_at &gt;= #{start}
        <if test="flag">and x.status='A'</if>
        <if test="sort">order by x.id</if><if test="page">limit #{offset},#{size}</if></select>
        """);
    JsonNode original = view.at("/effectiveCatalog/relations/0/conditions").deepCopy();
    complete(view, node("{\"protectedDependencies\":[],\"protectedRecords\":[]}"), packet);
    assertThat(view.at("/effectiveCatalog/relations/0/relationFacet").asText()).isEqualTo("field-reference");
    assertThat(view.at("/effectiveCatalog/relations/0/operation").asText()).isEqualTo("QUERY");
    assertThat(view.at("/effectiveCatalog/relations/0/conditions")).isEqualTo(original);
    assertThat(view.at("/effectiveCatalog/relations/0/filters")).hasSize(2);
    assertThat(view.at("/effectiveCatalog/relations/0/filters/0/expression").asText()).contains(":start");
    assertThat(view.at("/effectiveCatalog/relations/0/filters/1/when").asText()).isEqualTo("flag");
    assertThat(view.at("/effectiveCatalog/relations/0/filters/1/optional").asBoolean()).isTrue();
    assertThat(view.at("/effectiveCatalog/relations/0/filters").toString()).doesNotContain("order by", "limit", "APPROVAL");
    assertThat(view.at("/semanticRelationCompletion/operationFacts/0/coverage").asText()).isEqualTo("NOT_VERIFIED");
  }

  @Test
  void sourceOffsetMismatchCannotBePromotedToQueryFact() throws Exception {
    ObjectNode view = view();
    ObjectNode packet = sourcePacket(view, "<select id='neutral'>select id from thing</select>");
    ((ObjectNode) packet.at("/currentTargets/0/sourceReview/receipts/0/location")).put("sourceStartOffsetUtf16", 99);
    complete(view, node("{\"protectedDependencies\":[],\"protectedRecords\":[]}"), packet);
    assertThat(view.at("/effectiveCatalog/relations/0").has("operation")).isFalse();
    assertThat(view.at("/semanticRelationCompletion/issues").toString()).contains("OPERATION_SCOPE_NOT_PROVEN");
  }

  @Test
  void supportedMutationClassificationDoesNotChangeAdoptionOrClaimFullControlFlow() throws Exception {
    ObjectNode view = view();
    String source = "void apply(){ Entry entry = get(); entry.setValue(amount); mapper.updateByPrimaryKeySelective(entry); }";
    ObjectNode packet = sourcePacket(view, source);
    ObjectNode receipt = (ObjectNode) packet.at("/currentTargets/0/sourceReview/receipts/0");
    receipt.put("quote", "entry.setValue(amount);");
    ((ObjectNode) receipt.path("location")).put("sourceStartOffsetUtf16", 100 + source.indexOf("entry.setValue"));
    complete(view, node("{\"protectedDependencies\":[],\"protectedRecords\":[]}"), packet);
    assertThat(view.at("/effectiveCatalog/relations/0/relationFacet").asText()).isEqualTo("action-result");
    assertThat(view.at("/effectiveCatalog/relations/0/adoptionState").asText()).isEqualTo("NOT_ADOPTED");
    assertThat(view.at("/effectiveCatalog/relations/0/formalState").asText()).isEqualTo("NOT_FORMALLY_ADMITTED");
    assertThat(view.at("/effectiveCatalog/relations/0/conditions/0/kind").asText()).isEqualTo("original guard");
    assertThat(view.at("/semanticRelationCompletion/operationFacts/0/coverage").asText()).isEqualTo("NOT_VERIFIED");
  }

  @Test
  void unresolvedXmlIncludesAreNotCalledComplete() throws Exception {
    ObjectNode view = view();
    ObjectNode packet = sourcePacket(view, "<select id='neutral'>select id from thing <include refid='missing'/></select>");
    complete(view, node("{\"protectedDependencies\":[],\"protectedRecords\":[]}"), packet);
    assertThat(view.at("/effectiveCatalog/relations/0").has("operation")).isFalse();
    assertThat(view.at("/semanticRelationCompletion/issues").toString()).contains("QUERY_SCOPE_UNSUPPORTED");
  }

  @Test
  void exactAcceptedEndpointNarrowsCandidatesWithoutUsingNames() throws Exception {
    ObjectNode view = view();
    ((ObjectNode) view.path("effectiveCatalog")).withArray("relations").add(node("""
        {"id":"old-good","from":"unresolved-source","to":"accepted-target","connections":[{"source":"resource_id"}]}
        """));
    ((ObjectNode) view.path("effectiveCatalog")).withArray("relations").add(node("""
        {"id":"old-other","from":"unresolved-source","to":"different-target","connections":[{"source":"resource_id"}]}
        """));
    ObjectNode packet = sourcePacket(view, "<select id='neutral'>select id from thing</select>");
    ((ObjectNode) view.at("/effectiveCatalog/relations/2")).put("to", "accepted-target");
    ((ObjectNode) packet.at("/currentTargets/0/currentRecord")).putArray("connections")
        .add(node("{\"holderField\":\"resource_id\"}"));
    complete(view, node("{\"protectedDependencies\":[],\"protectedRecords\":[]}"), packet);
    assertThat(view.at("/semanticRelationCompletion/comparisonCandidates")).hasSize(1);
    assertThat(view.at("/semanticRelationCompletion/comparisonCandidates/0/recordRef").asText()).isEqualTo("old-good");
  }

  @Test
  void unrelatedReadQuoteCannotClaimAnotherMutationInSameSourceUnit() throws Exception {
    ObjectNode view = view();
    String source = "void apply(){ Entry entry = get(); entry.setValue(amount); mapper.updateByPrimaryKeySelective(entry); }";
    ObjectNode packet = sourcePacket(view, source);
    ObjectNode receipt = (ObjectNode) packet.at("/currentTargets/0/sourceReview/receipts/0");
    receipt.put("quote", "Entry entry = get();");
    ((ObjectNode) receipt.path("location")).put("sourceStartOffsetUtf16", 100 + source.indexOf("Entry entry"));
    complete(view, node("{\"protectedDependencies\":[],\"protectedRecords\":[]}"), packet);
    assertThat(view.at("/effectiveCatalog/relations/0").has("operation")).isFalse();
  }

  @Test
  void joinsCollectionsAndNestedIfScopesArePreserved() throws Exception {
    ObjectNode view = view();
    ObjectNode packet = sourcePacket(view, """
        <select id="neutral">select x.id from thing x left join other y on y.id=x.other_id where x.active=1
        <if test="ids != null">and x.id in <foreach collection="ids" item="v" open="(" close=")" separator=",">#{v}</foreach></if>
        <if test="outerFlag"><if test="innerFlag">and y.enabled=1</if></if></select>
        """);
    complete(view, node("{\"protectedDependencies\":[],\"protectedRecords\":[]}"), packet);
    JsonNode filters = view.at("/effectiveCatalog/relations/0/filters");
    assertThat(filters.toString()).contains("QUERY_JOIN");
    assertThat(java.util.stream.StreamSupport.stream(filters.spliterator(), false)
        .filter(f -> f.path("when").asText().equals("ids != null")).findFirst().orElseThrow()
        .path("expression").asText()).contains("collection=\"ids\"", "item=\"v\"", "open=\"(\"");
    assertThat(java.util.stream.StreamSupport.stream(filters.spliterator(), false)
        .filter(f -> f.path("when").asText().contains("innerFlag")).findFirst().orElseThrow()
        .path("when").asText()).contains("outerFlag");
  }

  @Test
  void displayReusesExistingParentButLeavesActualRelationEndpointIntact() throws Exception {
    ObjectNode view = view();
    ((ObjectNode) view.at("/effectiveCatalog/objects/1")).put("contentParent", "current:p");
    ((ObjectNode) view.path("effectiveCatalog")).withArray("relations")
        .add(node("{\"id\":\"current:r\",\"from\":\"current:c\",\"to\":\"current:other\"}"));
    ((ObjectNode) view.at("/effectiveCatalog/overviewGraph")).withArray("nodes")
        .add(node("{\"key\":\"current:c\",\"name\":\"Line\"}"));
    ((ObjectNode) view.at("/effectiveCatalog/overviewGraph")).withArray("edges")
        .add(node("{\"relationKey\":\"current:r\",\"from\":\"current:c\",\"to\":\"current:other\"}"));
    complete(view, node("{\"protectedDependencies\":[],\"protectedRecords\":[]}"),
        node("{\"currentTargets\":[],\"currentSourceUnits\":[]}"));
    assertThat(view.at("/effectiveCatalog/relations/0/from").asText()).isEqualTo("current:c");
    assertThat(view.at("/effectiveCatalog/overviewGraph/edges/0/from").asText()).isEqualTo("current:p");
    assertThat(view.at("/effectiveCatalog/overviewGraph/edges/0/lineRef").asText()).isEqualTo("current:c");
    assertThat(view.at("/semanticRelationCompletion/parentFacts")).isEmpty();
  }

  private static void resolve(ObjectNode view, ObjectNode projection, ObjectNode packet,
      ObjectNode response) throws Exception {
    Method method = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyRelationSemanticCompletion")
        .getDeclaredMethod("resolve", ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class);
    method.setAccessible(true);
    method.invoke(null, view, projection, packet, response);
  }

  @Test
  void newRecipeInheritsSortingContextWithoutChangingOldRecipe() throws Exception {
    String xml = """
        <select id="neutral">select x.id from thing x where x.enabled=1
        <if test="active">and x.status=1</if>
        <if test="sort"><if test="allowed">order by x.id
        <if test="directionAllowed">${direction}</if></if></if>
        <if test="page">limit #{offset},#{size}</if></select>
        """;
    ObjectNode previous = view();
    complete(previous, node("{\"protectedDependencies\":[]}"), sourcePacket(previous, xml));
    assertThat(previous.at("/semanticRelationCompletion/operationFacts/0/filters").toString())
        .contains("QUERY_DYNAMIC_FILTER", "directionAllowed");
    ObjectNode current = view();
    resolve(current, node("{\"protectedDependencies\":[]}"), sourcePacket(current, xml), node("{}"));
    JsonNode filters = current.at("/semanticRelationCompletion/operationFacts/0/filters");
    assertThat(java.util.stream.StreamSupport.stream(filters.spliterator(), false)
        .filter(x -> x.path("when").asText().contains("directionAllowed"))
        .allMatch(x -> x.path("kind").asText().equals("QUERY_SORT_CONTROL"))).isTrue();
    assertThat(filters.toString()).contains("QUERY_SORT_CONTROL", "QUERY_PAGINATION_CONTROL");
    assertThat(current.at("/effectiveCatalog/relations/0/conditions/0/kind").asText()).isEqualTo("original guard");
  }

  @Test
  void missingReviewIsNotNoLinkAndCannotAdoptFromSimilarFields() throws Exception {
    ObjectNode current = view();
    ObjectNode packet = sourcePacket(current, "<select id='n'>select id from thing</select>");
    ((ObjectNode) current.path("effectiveCatalog")).withArray("relations").add(node("""
        {"id":"old-r","from":"current:c","to":"current:p","relationFacet":"field-reference",
         "primaryFacet":"存储引用","connections":[{"source":"line.resource_id","target":"thing.id"}]}
        """));
    ((ObjectNode) packet.at("/currentTargets/0/currentRecord")).putArray("connections")
        .add(node("{\"holderField\":\"resource_id\"}"));
    resolve(current, node("{\"protectedDependencies\":[]}"), packet, node("{}"));
    JsonNode rows = current.at("/semanticCorrespondenceResolution/relationComparisons");
    assertThat(rows).hasSize(1);
    assertThat(rows.get(0).path("decision").asText()).isEqualTo("UNRESOLVED");
    assertThat(rows.get(0).path("reviewState").asText()).isEqualTo("NEEDS_REVIEW");
    assertThat(rows.get(0).path("applied").asBoolean()).isFalse();
    assertThat(rows.toString()).doesNotContain("NO_LINK");
    assertThat(current.at("/effectiveCatalog/relations")).hasSize(2);
  }

  @Test
  void fieldObservationGroupsKeepDifferentConditionsAndParametersSeparate() throws Exception {
    ObjectNode current = view();
    ((ObjectNode) current.at("/effectiveCatalog/objects/0")).putArray("properties")
        .add(node("{\"id\":\"p1\",\"name\":\"Flag\",\"field\":{\"expression\":\"x.flag\"},\"conditions\":[\"a\"],\"sourceReviewState\":\"UNREVIEWED\"}"))
        .add(node("{\"id\":\"p2\",\"name\":\"Flag\",\"field\":{\"expression\":\"x.flag\"},\"conditions\":[\"b\"],\"sourceReviewState\":\"SOURCE_REVIEWED\"}"))
        .add(node("{\"id\":\"p3\",\"name\":\"Flag\",\"field\":{\"expression\":\"filterFlag\"}}"));
    JsonNode original = current.at("/effectiveCatalog/objects/0/properties").deepCopy();
    ObjectNode packet = sourcePacket(current, "<select id='n'>select x.id from thing x where x.flag=#{filterFlag}</select>");
    resolve(current, node("{\"protectedDependencies\":[]}"), packet, node("{}"));
    JsonNode groups = current.at("/semanticCorrespondenceResolution/propertyGroups");
    assertThat(groups).hasSize(2);
    assertThat(groups.get(0).path("memberPointers")).hasSize(2);
    assertThat(groups.get(0).path("decision").asText()).isEqualTo("KEEP_OBSERVATIONS");
    assertThat(groups.get(1).path("role").asText()).isEqualTo("QUERY_PARAMETER");
    assertThat(current.at("/effectiveCatalog/objects/0/properties")).isEqualTo(original);
  }

  private static ObjectNode representationProjection(ObjectNode current) throws Exception {
    ((ObjectNode) current.path("effectiveCatalog")).withArray("objects")
        .add(node("{\"id\":\"current:interpreted-parent\",\"name\":\"Different label\"}"))
        .add(node("{\"id\":\"current:interpreted-child\",\"name\":\"Yet another label\"}"));
    current.withArray("memberEvidence")
        .add(node("{\"id\":\"current:interpreted-parent\",\"authority\":\"CURRENT_HANDOFF_DEPENDENCY\",\"originalRecord\":{\"key\":\"interpreted:parent\"}}"))
        .add(node("{\"id\":\"current:interpreted-child\",\"authority\":\"CURRENT_HANDOFF_DEPENDENCY\",\"originalRecord\":{\"key\":\"interpreted:child\"}}"));
    return node("""
        {"protectedDependencies":[{"key":"source:parent","role":"CURRENT"},
         {"key":"source:child","role":"DETAIL","parentRef":"source:parent"},
         {"key":"interpreted:parent","sourceReviewState":"SOURCE_REVIEWED","documentRef":null,"targetRef":{"category":"entities","path":"/ontology/entities/0","responseFingerprint":"fp","sourceKind":"CURRENT_CANONICAL_RECORD_V1","taskRef":"task"}},
         {"key":"interpreted:child","documentRef":"interpreted:parent","targetRef":{"category":"entities","path":"/ontology/entities/0","responseFingerprint":"fp","sourceKind":"CURRENT_CANONICAL_RECORD_V1","taskRef":"task"}}]}
        """);
  }

  private static ObjectNode representationPacket() throws Exception {
    return node("""
        {"currentTargets":[],"currentSourceUnits":[],"actualCurrentObjectDefinitions":[
         {"definition":{"key":"source:child","sourceFacets":[{"category":"entities","path":"/ontology/entities/1","responseFingerprint":"fp","sourceKind":"CURRENT_CANONICAL_RECORD_V1","taskRef":"task"}],
           "record":{"parentEntity":{"state":"RESOLVED","ref":{"category":"entities","path":"/ontology/entities/0","taskRef":"task"}}}}}]}
        """);
  }

  @Test
  void exactParentRepresentationDoesNotConfuseRepairTargetWithChildIdentity() throws Exception {
    ObjectNode current = view();
    ObjectNode projection = representationProjection(current);
    ((ObjectNode) current.at("/effectiveCatalog/overviewGraph")).putArray("edges")
        .add(node("{\"from\":\"current:p\",\"to\":\"current:other\",\"recordRef\":\"r\"}"));
    resolve(current, projection, representationPacket(), node("{}"));
    JsonNode maps = current.at("/semanticCorrespondenceResolution/representations");
    assertThat(maps).hasSize(1);
    assertThat(maps.get(0).path("memberRef").asText()).isEqualTo("current:p");
    assertThat(maps.get(0).path("representativeRef").asText()).isEqualTo("current:interpreted-parent");
    assertThat(current.at("/effectiveCatalog/overviewGraph/edges/0/from").asText())
        .isEqualTo("current:interpreted-parent");
    assertThat(current.at("/effectiveCatalog/objects")).hasSize(5);
    assertThat(maps.toString()).doesNotContain("current:interpreted-child");
  }

  @Test
  void differentOriginalResponseFingerprintCannotMergeRepresentations() throws Exception {
    ObjectNode current = view();
    ObjectNode projection = representationProjection(current);
    ((ObjectNode) projection.at("/protectedDependencies/2/targetRef")).put("responseFingerprint", "different");
    resolve(current, projection, representationPacket(), node("{}"));
    assertThat(current.at("/semanticCorrespondenceResolution/representations")).isEmpty();
  }

  @Test
  void acceptedEndpointPreventsRepairAnchorFromAliasingAnotherRoot() throws Exception {
    ObjectNode current = view();
    ObjectNode projection = representationProjection(current);
    ObjectNode packet = representationPacket();
    ((ObjectNode) current.path("effectiveCatalog")).withArray("relations")
        .add(node("{\"id\":\"current:r\",\"from\":\"current:c\",\"to\":\"accepted-domain-object\"}"));
    current.withArray("memberEvidence").add(node("{\"id\":\"current:r\",\"originalRecord\":{\"key\":\"source:r\"}}"));
    packet.withArray("currentTargets").add(node("{\"currentRecord\":{\"key\":\"source:r\",\"to\":\"interpreted:parent\"}}"));
    resolve(current, projection, packet, node("{}"));
    assertThat(current.at("/semanticCorrespondenceResolution/representations")).isEmpty();
    assertThat(current.at("/effectiveCatalog/relations/0/to").asText()).isEqualTo("accepted-domain-object");
  }

  @Test
  void unreviewedRootInterpretationCannotBecomeDisplayRepresentative() throws Exception {
    ObjectNode current = view();
    ObjectNode projection = representationProjection(current);
    ((ObjectNode) projection.at("/protectedDependencies/2")).put("sourceReviewState", "UNREVIEWED");
    resolve(current, projection, representationPacket(), node("{}"));
    assertThat(current.at("/semanticCorrespondenceResolution/representations")).isEmpty();
  }

  private static String compareRecorded(JsonNode left, JsonNode right) throws Exception {
    Method method = Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyRelationSemanticCompletion")
        .getDeclaredMethod("compareRecordedRelations", JsonNode.class, JsonNode.class);
    method.setAccessible(true); return (String) method.invoke(null, left, right);
  }

  @Test
  void exactReviewedBindingAndScopePermitSameButEmptyConditionsDoNot() throws Exception {
    ObjectNode left = node("""
        {"from":"domain:a","to":"domain:b","operation":"ENTITY_WRITE","sourceReviewed":true,
         "sourceFacets":[{"taskRef":"task","path":"/relations/0","responseFingerprint":"fp"}],
         "conditions":[{"kind":"SCOPE","when":"permitted-domain"}],
         "connections":[{"holderField":"resource_id","targetIdentityField":"id"}]}
        """);
    ObjectNode right = left.deepCopy(); right.put("name", "Another wording");
    assertThat(compareRecorded(left, right)).isEqualTo("SAME");
    right.putArray("conditions");
    assertThat(compareRecorded(left, right)).isEqualTo("UNRESOLVED");
    right = left.deepCopy(); right.put("to", "domain:c");
    assertThat(compareRecorded(left, right)).isEqualTo("DIFFERENT");
  }

  @Test
  void qualifiedReadAndWriteAreComplementaryWithoutMixingTheirConditions() throws Exception {
    ObjectNode read = node("""
        {"from":"domain:a","to":"domain:b","operation":"QUERY","sourceReviewed":true,
         "sourceFacets":[{"taskRef":"task","path":"/relations/0","responseFingerprint":"fp"}],
         "conditions":[{"kind":"SCOPE","when":"permitted-domain"}],
         "connections":[{"holderField":"resource_id","targetIdentityField":"id"}]}
        """);
    ObjectNode write = read.deepCopy(); write.put("operation", "ENTITY_WRITE");
    assertThat(compareRecorded(read, write)).isEqualTo("COMPLEMENTARY");
    write.put("sourceReviewed", false);
    assertThat(compareRecorded(read, write)).isEqualTo("UNRESOLVED");
    assertThat(read.path("operation").asText()).isEqualTo("QUERY");
    assertThat(read.path("conditions")).hasSize(1);
  }

  @Test
  void parameterInUnrelatedQueryCannotReclassifyAnotherObjectsField() throws Exception {
    ObjectNode current = view();
    ((ObjectNode) current.at("/effectiveCatalog/objects/0")).putArray("properties")
        .add(node("{\"field\":{\"expression\":\"filterFlag\"}}"));
    ObjectNode packet = sourcePacket(current, "<select id='n'>select x.id from thing x where x.flag=#{filterFlag}</select>");
    ((ObjectNode) current.at("/effectiveCatalog/relations/0")).put("to", "current:c");
    resolve(current, node("{\"protectedDependencies\":[]}"), packet, node("{}"));
    assertThat(current.at("/semanticCorrespondenceResolution/propertyGroups/0/role").asText())
        .isEqualTo("FIELD_OBSERVATIONS");
  }

  @Test
  void resolvedGraphConsumesStoredRecordRefWithoutChangingPhysicalLineEndpoint() throws Exception {
    ObjectNode current = view(); ObjectNode projection = representationProjection(current);
    current.withArray("memberEvidence").add(node("{\"id\":\"current:r\",\"originalRecord\":{\"key\":\"source:r\"}}"));
    ((ObjectNode) current.path("effectiveCatalog")).withArray("relations")
        .add(node("{\"id\":\"current:r\",\"from\":\"current:c\",\"to\":\"current:other\"}"));
    ((ObjectNode) current.at("/effectiveCatalog/overviewGraph")).putArray("edges")
        .add(node("{\"recordRef\":\"current:r\",\"from\":\"current:c\",\"to\":\"current:other\"}"));
    ((ObjectNode) current.at("/effectiveCatalog/overviewGraph")).putArray("nodes")
        .add(node("{\"key\":\"current:c\",\"name\":\"Row\"}"))
        .add(node("{\"key\":\"current:other\",\"name\":\"Resource\"}"));
    ((ObjectNode) current.at("/effectiveCatalog/overviewGraph")).putArray("nodeRefs")
        .add("current:c").add("current:other");
    resolve(current, projection, representationPacket(), node("{}"));
    assertThat(current.at("/effectiveCatalog/overviewGraph/edges/0/from").asText())
        .isEqualTo("current:interpreted-parent");
    assertThat(current.at("/effectiveCatalog/overviewGraph/edges/0/lineRef").asText()).isEqualTo("current:c");
    assertThat(current.at("/effectiveCatalog/relations/0/from").asText()).isEqualTo("current:c");
    assertThat(current.at("/effectiveCatalog/overviewGraph/nodes").toString()).contains("current:interpreted-parent");
    assertThat(current.at("/effectiveCatalog/overviewGraph/nodeRefs").toString())
        .contains("current:interpreted-parent").doesNotContain("current:c\"");
  }

  private ObjectNode protectedFixture(boolean wrongRange, boolean conflictingEndpoint) throws Exception {
    return protectedFixture(wrongRange, conflictingEndpoint, "NONE");
  }

  private ObjectNode protectedFixture(boolean wrongRange, boolean conflictingEndpoint, String fault) throws Exception {
    ObjectNode current = view(); String body = "void persist() { service.applyEffect(item.getReference()); }";
    ObjectNode packet = sourcePacket(current, body);
    ((ObjectNode) packet.at("/currentSourceUnits/0")).put("lengthUtf16", body.length());
    ObjectNode fresh = (ObjectNode) current.at("/effectiveCatalog/relations/0");
    fresh.put("from", "old-from").put("to", "old-target").put("operation", "ENTITY_WRITE");
    fresh.putArray("conditions").add("current effect guard");
    ((ObjectNode) current.path("effectiveCatalog")).withArray("relations").add(node("""
        {"id":"legacy-r","from":"old-from","to":"old-target","meaning":"old operation",
         "conditions":["old save guard"],"adoptionState":"NOT_ADOPTED"}
        """));
    ((ObjectNode) current.at("/effectiveCatalog/overviewGraph")).putArray("edges")
        .add(node("{\"recordRef\":\"legacy-r\",\"from\":\"old-from\",\"to\":\"old-target\"}"))
        .add(node("{\"recordRef\":\"current:r\",\"from\":\"old-from\",\"to\":\"old-target\"}"));
    packet.putArray("legacyRelationCandidates").add(node("""
        {"reference":"namespace/legacy-r","sourceRecordKey":"legacy-r","publicationProvenanceId":"pv",
         "candidateInventoryProvenanceId":"pv","sourceRefKeys":["namespace/source"],
         "link":{"key":"legacy-r","from":"old-from","to":"old-target","meaning":"old operation",
          "existingRef":"origin-id","conditions":[{"when":"old save guard","kind":"WRITE_VALIDATION"}]}}
        """));
    if (conflictingEndpoint) ((ObjectNode) packet.at("/legacyRelationCandidates/0/link")).put("to", "another-target");
    packet.putObject("legacyProvenanceById").set("pv", node("""
        {"scopeKey":"neutral-scope","buildTask":"neutral-task","recordPointer":"/links/0","originalKey":"raw-r","normalizedKey":"normalized-r"}
        """));
    ObjectNode raw = node("""
        {"links":[{"key":"raw-r","existingRef":"origin-id","support":[{"sourceKey":"raw-source","quote":"service.applyEffect(item.getReference());"}]}]}
        """);
    ObjectNode request = node("{\"taskId\":\"neutral-task\",\"input\":{\"sources\":[]}}");
    ((com.fasterxml.jackson.databind.node.ArrayNode) request.at("/input/sources")).addObject().put("sourceKey","raw-source").put("text",body);
    String digest = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    ObjectNode map = node("{\"sources\":{\"raw-source\":{\"origins\":[{\"addresses\":[{\"locations\":{\"sourceLocators\":[]}}]}]}}}");
    ((ObjectNode) map.at("/sources/raw-source")).put("textSha256",digest);
    ((com.fasterxml.jackson.databind.node.ArrayNode) map.at("/sources/raw-source/origins/0/addresses/0/locations/sourceLocators"))
        .addObject().put("path","neutral.xml").putObject("range").put("startOffsetUtf16",wrongRange?101:100).put("lengthUtf16",body.length());
    if (fault.equals("TASK")) request.put("taskId", "different-task");
    if (fault.equals("RECORD")) ((ObjectNode) raw.at("/links/0")).put("key", "different-record");
    if (fault.equals("IDENTITY")) ((ObjectNode) raw.at("/links/0")).put("existingRef", "different-id");
    if (fault.equals("SOURCE_SHA")) ((ObjectNode) map.at("/sources/raw-source")).put("textSha256", "different-sha");
    if (fault.equals("PATH")) ((ObjectNode) map.at("/sources/raw-source/origins/0/addresses/0/locations/sourceLocators/0")).put("path", "other.xml");
    if (fault.equals("POINTER")) ((ObjectNode) packet.at("/legacyProvenanceById/pv")).put("recordPointer", "/links/9");
    if (fault.equals("DUPLICATE_SOURCE")) ((com.fasterxml.jackson.databind.node.ArrayNode) request.at("/input/sources")).add(request.at("/input/sources/0").deepCopy());
    if (fault.equals("QUOTE")) {
      String repeated = body + body;
      String repeatedDigest = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(repeated.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
      ((ObjectNode) request.at("/input/sources/0")).put("text", repeated);
      ((ObjectNode) packet.at("/currentSourceUnits/0")).put("text", repeated).put("textSha256", repeatedDigest).put("lengthUtf16", repeated.length());
      ((ObjectNode) map.at("/sources/raw-source")).put("textSha256", repeatedDigest);
      ((ObjectNode) map.at("/sources/raw-source/origins/0/addresses/0/locations/sourceLocators/0/range")).put("lengthUtf16", repeated.length());
    }
    ObjectNode answer=node("{\"byTarget\":{\"opaque\":{\"oldObservation\":{\"decision\":\"SAME_REFERENCE_OBSERVATION\",\"legacyObservationRef\":\"namespace/legacy-r\"}}}}");
    var method=OntologyBusinessViewImport.class.getDeclaredMethod("qualifyLegacyCorrespondences",ObjectNode.class,ObjectNode.class,java.util.function.BiFunction.class);
    method.setAccessible(true);
    java.util.function.BiFunction<String,Integer,ObjectNode> reader=(suffix,limit)->suffix.endsWith("actual-request.json")?request:suffix.endsWith("response.json")?raw:map;
    Object context=method.invoke(null,packet,answer,reader);
    Method resolve=Class.forName("org.sourceanalysis.app.analysis.knowledge.OntologyRelationSemanticCompletion")
        .getDeclaredMethod("resolveProtected",ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,context.getClass());
    resolve.setAccessible(true);resolve.invoke(null,current,node("{\"protectedDependencies\":[]}"),packet,answer,context);
    return current;
  }

  @Test
  void sourceQualifiedExistingProposalCollapsesDisplayOnlyAndKeepsOperationConditions() throws Exception {
    ObjectNode current=protectedFixture(false,false);
    assertThat(current.at("/semanticCorrespondenceResolution/schemaVersion").asText()).endsWith("-v2");
    assertThat(current.at("/semanticCorrespondenceResolution/relationComparisons/0/applied").asBoolean()).as(current.path("semanticCorrespondenceResolution").toPrettyString()).isTrue();
    assertThat(current.at("/semanticCorrespondenceResolution/displayGroups/0/memberRefs")).hasSize(2);
    assertThat(current.at("/effectiveCatalog/relations")).hasSize(2);
    assertThat(current.at("/effectiveCatalog/relations/0/conditions/0").asText()).isEqualTo("current effect guard");
    assertThat(current.at("/effectiveCatalog/relations/1/conditions/0").asText()).isEqualTo("old save guard");
    assertThat(current.at("/effectiveCatalog/overviewGraph/edges")).hasSize(1);
  }

  @Test
  void wrongPhysicalRangeCannotBeRescuedBySameQuoteOrProposal() throws Exception {
    ObjectNode current=protectedFixture(true,false);
    assertThat(current.at("/semanticCorrespondenceResolution/relationComparisons/0/applied").asBoolean()).isFalse();
    assertThat(current.at("/effectiveCatalog/overviewGraph/edges")).hasSize(2);
  }

  @Test
  void sameCodeAndProposalCannotCollapseDifferentBusinessEndpoints() throws Exception {
    ObjectNode current=protectedFixture(false,true);
    assertThat(current.at("/semanticCorrespondenceResolution/relationComparisons/0/applied").asBoolean()).isFalse();
    assertThat(current.at("/effectiveCatalog/relations")).hasSize(2);
  }
  @Test
  void sourceQualificationRejectsWrongTaskRecordIdentityPathDigestAndAmbiguousQuote() throws Exception {
    for (String fault : java.util.List.of("TASK", "RECORD", "IDENTITY", "SOURCE_SHA", "PATH", "QUOTE", "POINTER", "DUPLICATE_SOURCE")) {
      ObjectNode current = protectedFixture(false, false, fault);
      assertThat(current.at("/semanticCorrespondenceResolution/relationComparisons/0/applied").asBoolean()).as(fault).isFalse();
      assertThat(current.at("/effectiveCatalog/overviewGraph/edges")).as(fault).hasSize(2);
    }
  }

  private static ObjectNode independentFixture(String fault) throws Exception {
    var directory = java.nio.file.Files.createTempDirectory("source-qualification-");
    String oldBody = "void save(){ item.setResourceId(value); mapper.insert(item); }";
    String currentBody = "<select id=\"read\">select resource_id from item</select>";
    java.nio.file.Files.writeString(directory.resolve("Old.java"), oldBody);
    java.nio.file.Files.writeString(directory.resolve("neutral.xml"), currentBody);
    if (fault.equals("BAD_LAYOUT")) {
      java.nio.file.Files.writeString(directory.resolve("LayoutA.java"), "class Layout {}");
      java.nio.file.Files.writeString(directory.resolve("LayoutB.java"), "class Layout {}");
    }
    java.util.function.Function<String,String> hash = text -> OntologyRefinementImport.sha256(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    ObjectNode manifest = node("{\"entries\":[]}");
    for (String path : java.util.List.of("Old.java", "neutral.xml")) {
      byte[] bytes = java.nio.file.Files.readAllBytes(directory.resolve(path));
      ObjectNode entry = manifest.withArray("entries").addObject();
      entry.put("relativePath",path).put("disposition","VERIFIED_TEXT")
          .put("sha256",OntologyRefinementImport.sha256(bytes)).put("sizeBytes",bytes.length);
      entry.putObject("blobRef").put("sha256",OntologyRefinementImport.sha256(bytes));
    }
    if (fault.equals("BAD_LAYOUT")) for (String path : java.util.List.of("LayoutA.java", "LayoutB.java")) {
      byte[] bytes = java.nio.file.Files.readAllBytes(directory.resolve(path));
      ObjectNode entry = manifest.withArray("entries").addObject();
      entry.put("relativePath",path).put("disposition","VERIFIED_TEXT").put("sha256",hash.apply("class Layout {}"))
          .put("sizeBytes",bytes.length).putObject("blobRef").put("sha256",hash.apply("class Layout {}"));
    }
    java.nio.file.Path manifestFile = directory.resolve("manifest.json");
    java.nio.file.Files.writeString(manifestFile, manifest.toString());
    ObjectNode witness = node("{\"sourceBasis\":{}}");
    ((ObjectNode) witness.path("sourceBasis")).put("sourceVersionId","snapshot:neutral")
        .put("fixedSourceRoot",directory.toString()).put("manifestPath",manifestFile.toString())
        .put("manifestSHA",hash.apply(manifest.toString()));
    ObjectNode view = view(); ObjectNode packet = sourcePacket(view,currentBody);
    ObjectNode unit = (ObjectNode) packet.at("/currentSourceUnits/0");
    unit.put("sourceStartOffsetUtf16",0).put("lengthUtf16",currentBody.length())
        .put("sourceFileSha256",hash.apply(currentBody));
    ObjectNode location=(ObjectNode)packet.at("/currentTargets/0/sourceReview/receipts/0/location");
    location.put("sourceStartOffsetUtf16",0).put("sha256",hash.apply(currentBody));
    view.putObject("semanticRelationCompletion").putArray("comparisonCandidates")
        .addObject().put("currentRecordRef","current:r").put("recordRef","old-r");
    ObjectNode raw = node("""
        {"links":[{"key":"original-r","existingRef":"origin-1","support":[
          {"sourceKey":"s1","quote":"item.setResourceId(value);"}],"conditions":[]}]}
        """);
    if (fault.equals("QUOTE")) ((ObjectNode)raw.at("/links/0")).withArray("conditions")
        .addObject().putArray("support").addObject().put("sourceKey","s1").put("quote","not an actual quote");
    ObjectNode request=node("{\"taskId\":\"old-task\",\"input\":{\"sources\":[]}}");
    ((com.fasterxml.jackson.databind.node.ArrayNode)request.at("/input/sources")).addObject().put("sourceKey","s1").put("text",oldBody);
    ObjectNode legacy=node("""
        {"links":[{"key":"old-r","existingRef":"origin-1","from":"old-child","to":"old-resource"}],
         "provenanceByRef":{"old-r":{"buildTask":"old-task","scopeKey":"old-scope",
           "recordPointer":"/links/0","originalKey":"original-r","normalizedKey":"normalized-r"}}}
        """);
    if(fault.equals("IDENTITY"))((ObjectNode)raw.at("/links/0")).put("existingRef","other-origin");
    if (fault.startsWith("EMPTY")) {
      ((ObjectNode)raw.at("/links/0")).put("existingRef", "");
      if (!fault.equals("EMPTY_ONE_SIDE")) ((ObjectNode)legacy.at("/links/0")).put("existingRef", "");
    }
    if (fault.startsWith("REVIEWED")) {
      ObjectNode card = legacy.putObject("explanationLayer").putArray("cards").addObject();
      card.put("relationRef", "old-r").put("fromRef", "old-child").put("toRef", "old-resource");
      ObjectNode assessment = card.putObject("assessment").put("status", "VERIFIED");
      for (String facet : java.util.List.of("meaning", "connection", "constraints", "actions", "outcomes"))
        assessment.withObject("blocks").putObject(facet).put("status", "VERIFIED").putArray("witnessRefs").add("w1");
      ObjectNode savedWitness = witness.putArray("witnesses").addObject();
      savedWitness.put("key", "w1").put("kind", "FROZEN_SOURCE_RANGE").put("sourceRelativePath", "Old.java")
          .put("fileSHA", hash.apply(oldBody)).put("startLine", 1).put("endLine", 1)
          .put("textSHA", hash.apply(oldBody)).put("textBytes", oldBody.getBytes(java.nio.charset.StandardCharsets.UTF_8).length)
          .put("quote", "item"); // short display excerpt is deliberately repeated in the physical file
      if (fault.equals("REVIEWED_WRONG_ENDPOINT")) card.put("toRef", "another-resource");
      if (fault.equals("REVIEWED_UNREVIEWED")) assessment.put("status", "PENDING");
      if (fault.equals("REVIEWED_DRIFT")) savedWitness.put("textSHA", "0".repeat(64));
      if (fault.startsWith("REVIEWED_NO_BYTES")) savedWitness.remove("textBytes");
      if (fault.equals("REVIEWED_BAD_BYTES")) savedWitness.put("textBytes", 0);
    }
    ObjectNode alternate = raw.deepCopy();
    ((ObjectNode)alternate.at("/links/0")).put("existingRef","origin-2");
    if(fault.equals("TWO_NAMESPACES")) {
      legacy.withArray("links").add(node("{\"key\":\"old-r-2\",\"existingRef\":\"origin-2\"}"));
      ObjectNode other=((ObjectNode)legacy.at("/provenanceByRef/old-r")).deepCopy();
      other.put("buildTask","other-task").put("scopeKey","other-scope");
      ((ObjectNode)legacy.path("provenanceByRef")).set("old-r-2",other);
      ((ObjectNode)view.path("semanticRelationCompletion")).withArray("comparisonCandidates")
          .addObject().put("currentRecordRef","current:r").put("recordRef","old-r-2");
    }
    ObjectNode map=node("{\"sources\":{\"s1\":{\"origins\":[{\"addresses\":[{\"locations\":{\"sourceLocators\":[]}}]}]}}}");
    ((ObjectNode)map.at("/sources/s1")).put("textSha256",hash.apply(oldBody)).put("utf8Bytes",oldBody.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);
    ((com.fasterxml.jackson.databind.node.ArrayNode)map.at("/sources/s1/origins/0/addresses/0/locations/sourceLocators"))
        .addObject().put("path","Old.java").putObject("range").put("startOffsetUtf16",0).put("lengthUtf16",oldBody.length());
    if (fault.equals("BAD_LAYOUT")) {
      ((com.fasterxml.jackson.databind.node.ArrayNode)request.at("/input/sources")).addObject().put("sourceKey", "layout").put("text", "class Layout {}");
      ((ObjectNode)raw.at("/links/0")).withArray("support").addObject().put("sourceKey", "layout").put("quote", "not present");
      ObjectNode metadata = ((ObjectNode)map.path("sources")).putObject("layout").put("textSha256", hash.apply("class Layout {}"));
      var locators = metadata.putArray("origins").addObject().putArray("addresses").addObject().putObject("locations").putArray("sourceLocators");
      for (String path : java.util.List.of("LayoutA.java", "LayoutB.java")) locators.addObject().put("path", path)
          .putObject("range").put("startOffsetUtf16", 0).put("lengthUtf16", "class Layout {}".length());
    }
    if(fault.equals("FILE"))java.nio.file.Files.writeString(directory.resolve("Old.java"),"changed frozen bytes");
    java.util.function.BiFunction<String,java.util.Set<String>,ObjectNode> reader = (path,selected) -> {
      ObjectNode scopedRaw=path.contains("/other-task/")?alternate:raw;
      if(path.endsWith("/final-output/business-ontology.json"))return legacy;
      if(path.endsWith("/source-witnesses.json"))return witness;
      if (fault.equals("REVIEWED_MISSING_RAW") && path.contains("/calls/"))
        throw new IllegalArgumentException("missing independent archive member");
      if(path.endsWith("actual-request.json"))return path.contains("/other-task/")?request.deepCopy().put("taskId","other-task"):request;
      if(path.endsWith("response.json"))return scopedRaw;
      if(path.endsWith("raw.json")) {
        byte[] bytes=scopedRaw.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        ObjectNode capture=JSON.createObjectNode();capture.put("status","COMPLETE")
            .put("capturedUtf8Base64",java.util.Base64.getEncoder().encodeToString(bytes))
            .put("capturedSha256",OntologyRefinementImport.sha256(bytes));return capture;
      }
      if(fault.equals("WRAPPER") && path.contains("old-scope")) {
        ObjectNode wrapper=JSON.createObjectNode();wrapper.put("sourceMapPath","/declared/parent/private-source-map.json");return wrapper;
      }
      if(fault.equals("CYCLE")){ObjectNode wrapper=JSON.createObjectNode();wrapper.put("sourceMapPath",path);return wrapper;}
      return map;
    };
    Method method=OntologyBusinessViewImport.class.getDeclaredMethod("qualifyIndependentSources",ObjectNode.class,ObjectNode.class,ObjectNode.class,java.util.function.BiFunction.class);
    method.setAccessible(true);
    ObjectNode inventory=node("{\"snapshotId\":{\"value\":\"snapshot:neutral\"}}");
    Object context;
    if (fault.equals("REVIEWED_NO_BYTES_OLD_RECIPE")) {
      Method oldPolicy = OntologyBusinessViewImport.class.getDeclaredMethod("qualifyIndependentSources", ObjectNode.class, ObjectNode.class, ObjectNode.class, java.util.function.BiFunction.class, boolean.class);
      oldPolicy.setAccessible(true); context = oldPolicy.invoke(null, packet, view, inventory, reader, true);
    } else context=method.invoke(null,packet,view,inventory,reader);
    if (fault.startsWith("REPORT")) {
      ((ObjectNode)view.at("/effectiveCatalog/relations/0")).put("operation","QUERY");
      ((ObjectNode)view.path("effectiveCatalog")).withArray("relations").add(node("{\"id\":\"old-r\",\"conditions\":[\"save-only guard\"]}"));
      if (fault.equals("REPORT_ROOT_PARENT")) {
        view.withArray("memberEvidence").add(node("{\"id\":\"current:p\",\"authority\":\"CURRENT_HANDOFF_DEPENDENCY\",\"originalRecord\":{\"key\":\"source:parent\"}}"));
        packet.putArray("actualCurrentEndpointContentParents").add(node("{\"reference\":\"current/source:parent\",\"definitionSha256\":\"digest\",\"definition\":{\"key\":\"source:parent\",\"record\":{\"conditions\":[]}}}"));
      }
      ObjectNode before=((ObjectNode)view.path("effectiveCatalog")).deepCopy();
      ObjectNode report=view.putObject("semanticCorrespondenceResolution");
      report.putArray("recordCorrespondences");report.putArray("sharedParentChecks");
      if (fault.equals("REPORT_ROOT_PARENT")) report.withArray("sharedParentChecks")
          .add(node("{\"currentParentRef\":\"current:p\",\"legacyParentRef\":\"priorView/old-parent\",\"decision\":\"UNRESOLVED\",\"memberRefs\":[\"current:r\"]}"));
      report.putArray("relationComparisons").add(node("{\"recordRef\":\"current:r\",\"decision\":\"UNRESOLVED\",\"applied\":false,\"candidateComparisons\":[{\"recordRef\":\"old-r\"}]}"));
      if (fault.equals("REPORT_DIFFERENT")) ((ObjectNode)report.at("/relationComparisons/0/candidateComparisons/0"))
          .put("decision","DIFFERENT").put("reasonCode","ACCEPTED_ENDPOINT_CONFLICT");
      Method apply=OntologyRelationSemanticCompletion.class.getDeclaredMethod("applyIndependentSourceQualification",ObjectNode.class,context.getClass());
      apply.setAccessible(true);apply.invoke(null,view,context);
      if (fault.equals("REPORT_FOLLOWUP") || fault.equals("REPORT_ROOT_PARENT")) {
        Method followup = OntologyRelationSemanticCompletion.class.getDeclaredMethod("applyScopedSourceRecovery", ObjectNode.class, context.getClass(), ObjectNode.class);
        followup.setAccessible(true); followup.invoke(null, view, context, packet);
      }
      assertThat(view.path("effectiveCatalog")).isEqualTo(before);
      return view;
    }
    var field=context.getClass().getDeclaredField("records");field.setAccessible(true);
    ObjectNode result=JSON.createObjectNode();result.set("records",((JsonNode)field.get(context)).deepCopy());
    return result;
  }

  @Test void independentOldAndCurrentSourcesDoNotRequireSameBodyOrSameProposal() throws Exception {
    ObjectNode result=independentFixture("");
    assertThat(result.at("/records/0/oldSource/state").asText()).as(result.toString()).isEqualTo("VERIFIED");
    assertThat(result.at("/records/0/currentSource/state").asText()).isEqualTo("VERIFIED");
    assertThat(result.at("/records/0/oldSource/proofRefs")).isNotEmpty();
    assertThat(result.at("/records/0/oldRecordRef").asText()).isEqualTo("old-r");
  }

  @Test void declaredWrapperMapsResolveWithoutChangingOriginalResponse() throws Exception {
    assertThat(independentFixture("WRAPPER").at("/records/0/oldSource/state").asText()).isEqualTo("VERIFIED");
    assertThat(independentFixture("CYCLE").at("/records/0/oldSource/state").asText()).isEqualTo("REJECTED");
  }

  @Test void independentQualificationRejectsWrongOriginAndFrozenFile() throws Exception {
    for(String fault:java.util.List.of("FILE","IDENTITY"))
      assertThat(independentFixture(fault).at("/records/0/oldSource/state").asText()).as(fault).isEqualTo("REJECTED");
  }

  @Test void badConditionQuoteDoesNotEraseIndependentlyVerifiedWriteEvidence() throws Exception {
    ObjectNode result=independentFixture("QUOTE");
    assertThat(result.at("/records/0/oldSource/state").asText()).as(result.toString()).isEqualTo("VERIFIED");
    assertThat(result.at("/records/0/oldSource/quoteIssues")).hasSize(1);
  }

  @Test void boundArchiveStreamsSelectedSourcesBeyondOldLimitAndRejectsTamper() throws Exception {
    var root=java.nio.file.Files.createTempDirectory("selected-archive-").toRealPath();
    var file=root.resolve("map.json");
    String document="{\"sources\":{\"keep\":{\"textSha256\":\"retained\"},\"omit\":{\"ignored\":true}},\"unused\":["+"0,".repeat(17*1024*1024)+"0]}";
    java.nio.file.Files.writeString(file,document);
    String sha=OntologyRefinementImport.sha256(document.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    ObjectNode entry=node("{\"rootId\":\"root-1\",\"relativePath\":\"map.json\"}");
    entry.put("bytes",java.nio.file.Files.size(file)).put("sha256",sha);
    ObjectNode declaration=node("{\"schemaVersion\":\"ontology-semantic-archive-declaration-v1\",\"claim\":\"ARCHIVE_BYTE_CONSERVATION_ONLY\",\"roots\":[],\"sourceInventory\":{},\"entries\":[],\"baselineInventories\":[]}");
    declaration.withArray("roots").addObject().put("rootId","root-1").put("absolutePath",root.toString());
    declaration.withArray("entries").add(entry.deepCopy());
    var inventoryFile=root.resolve("inventory.json");java.nio.file.Files.writeString(inventoryFile,declaration.toString());
    String declarationSha=OntologyRefinementImport.sha256(java.nio.file.Files.readAllBytes(inventoryFile));
    ObjectNode archive=node("{\"roots\":[{\"rootId\":\"root-1\"}],\"entries\":[]}");
    archive.put("inventorySha256",declarationSha);archive.withArray("entries").add(entry.deepCopy());
    ObjectNode input=node("{\"rootId\":\"root-1\",\"relativePath\":\"map.json\",\"archiveInventory\":{}}");
    input.put("sha256",sha);((ObjectNode)input.path("archiveInventory")).put("file",inventoryFile.toString()).put("sha256",declarationSha);
    Method method=OntologyBusinessViewImport.class.getDeclaredMethod("readBoundArchiveObject",ObjectNode.class,ObjectNode.class,int.class,java.util.Set.class);method.setAccessible(true);
    JsonNode selected=(JsonNode)method.invoke(null,input,archive,128*1024*1024,java.util.Set.of("keep"));
    assertThat(selected.path("sources")).hasSize(1);assertThat(selected.at("/sources/keep/textSha256").asText()).isEqualTo("retained");
    assertThat(selected.has("unused")).isFalse();
    java.nio.file.Files.writeString(file," ",java.nio.file.StandardOpenOption.APPEND);
    org.assertj.core.api.Assertions.assertThatThrownBy(()->method.invoke(null,input,archive,128*1024*1024,java.util.Set.of("keep")))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void sourceCompleteButUnprovenScopeDoesNotMergeRelationsOrMixConditions() throws Exception {
    ObjectNode result=independentFixture("REPORT");
    assertThat(result.at("/semanticCorrespondenceResolution/schemaVersion").asText()).endsWith("-v3");
    assertThat(result.at("/semanticCorrespondenceResolution/relationComparisons/0/decision").asText()).isEqualTo("UNRESOLVED");
    assertThat(result.at("/semanticCorrespondenceResolution/relationComparisons/0/applied").asBoolean()).isFalse();
    assertThat(result.at("/semanticCorrespondenceResolution/relationComparisons/0/candidateComparisons/0/sourceQualification/old/state").asText()).isEqualTo("VERIFIED");
    assertThat(result.at("/effectiveCatalog/relations/1/conditions/0").asText()).isEqualTo("save-only guard");
  }

  @Test void sourceQualificationCannotEraseAnExistingDifferentEndpointDecision() throws Exception {
    ObjectNode result=independentFixture("REPORT_DIFFERENT");
    assertThat(result.at("/semanticCorrespondenceResolution/relationComparisons/0/candidateComparisons/0/decision").asText()).isEqualTo("DIFFERENT");
    assertThat(result.at("/semanticCorrespondenceResolution/relationComparisons/0/candidateComparisons/0/reasonCode").asText()).isEqualTo("ACCEPTED_ENDPOINT_CONFLICT");
  }

  @Test void twoValidTaskNamespacesMayReuseRawKeysWithoutBecomingOneRecord() throws Exception {
    ObjectNode result=independentFixture("TWO_NAMESPACES");
    assertThat(result.path("records")).hasSize(2);
    assertThat(result.at("/records/0/oldSource/state").asText()).isEqualTo("VERIFIED");
    assertThat(result.at("/records/1/oldSource/state").asText()).isEqualTo("VERIFIED");
    assertThat(result.at("/records/0/oldRecordRef")).isNotEqualTo(result.at("/records/1/oldRecordRef"));
    assertThat(result.at("/records/0/recordProvenance/buildTask")).isNotEqualTo(result.at("/records/1/recordProvenance/buildTask"));
  }

  @Test void emptyPriorReferenceStillRequiresExactOriginalIdentity() throws Exception {
    assertThat(independentFixture("EMPTY").at("/records/0/oldSource/state").asText()).isEqualTo("VERIFIED");
    assertThat(independentFixture("EMPTY_ONE_SIDE").at("/records/0/oldSource/state").asText()).isEqualTo("REJECTED");
  }

  @Test void absentQuoteInSharedLayoutCannotEraseAnIndependentFieldWitness() throws Exception {
    ObjectNode result = independentFixture("BAD_LAYOUT");
    assertThat(result.at("/records/0/oldSource/state").asText()).as(result.toString()).isEqualTo("VERIFIED");
    assertThat(result.at("/records/0/oldSource/quoteIssues")).hasSize(1);
  }

  @Test void reviewedSourceHasItsOwnAuthorityAndExactRangeDespiteRepeatedExcerpt() throws Exception {
    ObjectNode result = independentFixture("REVIEWED_MISSING_RAW");
    assertThat(result.at("/records/0/oldSource/state").asText()).isEqualTo("MISSING_SAVED_MATERIAL");
    assertThat(result.at("/records/0/reviewedSource/state").asText()).as(result.toString()).isEqualTo("VERIFIED");
    assertThat(result.at("/records/0/reviewedSource/authority").asText()).isEqualTo("SEALED_SOURCE_REVIEW");
    assertThat(result.at("/records/0/reviewedSource/sourceSubjectRef").asText()).isEqualTo("old-r");
  }

  @Test void reviewedSourceCannotUseAnotherEndpointUnreviewedCardOrDriftedRange() throws Exception {
    for (String fault : java.util.List.of("REVIEWED_WRONG_ENDPOINT", "REVIEWED_UNREVIEWED", "REVIEWED_DRIFT"))
      assertThat(independentFixture(fault).at("/records/0/reviewedSource/state").asText()).as(fault).isEqualTo("REJECTED");
  }

  @Test void sourceRecoveryCannotInventScopeOrMergeNeutralBusinessTypes() throws Exception {
    ObjectNode result = independentFixture("REPORT_FOLLOWUP");
    assertThat(result.at("/semanticCorrespondenceResolution/schemaVersion").asText()).endsWith("-v4");
    assertThat(result.at("/semanticCorrespondenceResolution/scopeAssessments/0/entityIdentityDecision").asText()).isEqualTo("UNRESOLVED");
    assertThat(result.at("/semanticCorrespondenceResolution/scopeAssessments/0/applied").asBoolean()).isFalse();
    assertThat(result.at("/effectiveCatalog/relations/1/conditions/0").asText()).isEqualTo("save-only guard");
  }

  @Test void comparisonSeparatesMissingEvidenceFromUnsupportedExpression() throws Exception {
    ObjectNode view=readinessView(),facts=readinessFacts(view);
    ObjectNode effect=effectFacts(view,"old-link","QUERY_FILTER",false);
    effect.put("querySourceCoverage","PARTIALLY_UNSUPPORTED_XML");effect.putArray("sourceQueryConditions");
    facts.putArray("effectCandidates").add(effect);applyScoped(view,facts.put("ruleVersion","scoped-reference-rule-v4"));
    assertThat(view.at("/semanticCorrespondenceResolution/quantityComparability/0/state").asText()).isEqualTo("MEASUREMENT_BASIS_MISSING");
    assertThat(view.at("/semanticCorrespondenceResolution/effectConditions/0/state").asText()).isEqualTo("REVIEWED_FACET_AVAILABLE");
    assertThat(view.at("/semanticCorrespondenceResolution/effectConditions/0/querySourceCoverage").asText()).isEqualTo("PARTIALLY_UNSUPPORTED_XML");
    assertThat(view.at("/semanticCorrespondenceResolution/effectConditions/0/completeAlgorithmVerified").asBoolean()).isFalse();
  }

  @Test void explicitXmlGuardsKeepIncludesPartialAndNestedGuardPaths() throws Exception {
    assertThat(java.util.Arrays.stream(OntologyRelationSemanticCompletion.class.getDeclaredMethods()).map(Method::getName)).contains("explicitXmlGuards");
    ObjectNode unit=node("{}");unit.put("proofId","source-proof:fixture").put("textSha256","a".repeat(64)).put("text","""
        <select id="read">select sum(qty) from item <include refid="warehouseFilter"/>
          <if test="approvalFlag">and h.status=1 <if test="valid">and deleted=0</if></if>
        </select>
        """);
    var filters=(com.fasterxml.jackson.databind.node.ArrayNode)OntologyRelationSemanticCompletion.class.getDeclaredMethod("explicitXmlGuards",ObjectNode.class).invoke(null,unit);
    assertThat(filters).hasSize(2);assertThat(filters.get(0).path("when").asText()).isEqualTo("approvalFlag");
    assertThat(filters.get(1).path("when").asText()).isEqualTo("(approvalFlag) && (valid)");
    assertThat(filters.findValuesAsText("xmlNodePath")).containsExactly("/select/if[1]","/select/if[1]/if[1]");
  }

  @Test void explicitXmlGuardsDoNotClaimChooseOrNonselectCoverage() throws Exception {
    assertThat(java.util.Arrays.stream(OntologyRelationSemanticCompletion.class.getDeclaredMethods()).map(Method::getName)).contains("explicitXmlGuards");
    Method method=OntologyRelationSemanticCompletion.class.getDeclaredMethod("explicitXmlGuards",ObjectNode.class);
    for(String text:java.util.List.of("<select><choose><when test='a'>select 1</when></choose></select>","<update>update t set a=1</update>")) {
      ObjectNode unit=node("{}");unit.put("text",text);
      assertThatThrownBy(()->method.invoke(null,unit)).hasCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test void locationAwareQueryFiltersDoNotTreatNestedOrderingAsBusinessFiltering() throws Exception {
    ObjectNode unit = node("{}");
    unit.put("proofId", "neutral-proof").put("textSha256", "a".repeat(64)).put("text", """
        <select id="read">select resource_id from item where active=1
          <if test="enabled">and resource_id=#{resource}</if>
          <if test="sort">order by resource_id <if test="enabled">desc</if></if>
        </select>
        """);
    var filters = JSON.createArrayNode();
    Method method = OntologyRelationSemanticCompletion.class.getDeclaredMethod("locatedQueryFilters", ObjectNode.class, com.fasterxml.jackson.databind.node.ArrayNode.class);
    method.setAccessible(true); method.invoke(null, unit, filters);
    assertThat(filters.findValuesAsText("when")).filteredOn(s -> s.contains("enabled")).containsExactly("enabled");
    assertThat(filters.findValuesAsText("expression")).noneMatch(s -> s.contains("order by") || s.contains(">desc<"));
    assertThat(filters.findValuesAsText("xmlNodePath")).contains("/select/if[1]");
  }

  @Test void historicalWitnessWithoutOptionalByteCountStillRequiresExactFileAndRangeDigest() throws Exception {
    assertThat(independentFixture("REVIEWED_NO_BYTES").at("/records/0/reviewedSource/state").asText()).isEqualTo("VERIFIED");
    assertThat(independentFixture("REVIEWED_DRIFT").at("/records/0/reviewedSource/state").asText()).isEqualTo("REJECTED");
    assertThat(independentFixture("REVIEWED_BAD_BYTES").at("/records/0/reviewedSource/state").asText()).isEqualTo("REJECTED");
    assertThat(independentFixture("REVIEWED_NO_BYTES_OLD_RECIPE").at("/records/0/reviewedSource/state").asText()).isEqualTo("REJECTED");
  }

  @Test void scopeObservationUsesExactSharedParentWhenTheRelationStartsAtTheMainObject() throws Exception {
    ObjectNode result = independentFixture("REPORT_ROOT_PARENT");
    assertThat(result.at("/semanticCorrespondenceResolution/scopeAssessments/0/currentTypeObservations/0/reference").asText()).isEqualTo("current:p");
    assertThat(result.at("/semanticCorrespondenceResolution/scopeAssessments/0/entityIdentityDecision").asText()).isEqualTo("UNRESOLVED");
  }

}
