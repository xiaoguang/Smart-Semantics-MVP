package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Existing physical locations and independent support judgment, without business-specific rules. */
class OntologyProgramLocatedCitationSupportTest {
  private static final String STRATEGY = "program-located-citation-support";

  private static ObjectNode fixture() {
    ObjectNode f = OntologyNativeCitationGroundingTest.fixture("header\nTARGET\nfooter", "TARGET", 2, 2);
    ObjectNode map = (ObjectNode) f.path("sourceMap");
    map.put("nativeCurrentValidation", STRATEGY);
    ((ObjectNode) f.at("/input/actualProposal/questionAnswers/issue:one/items/0/statement")).putArray("evidence")
        .addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 3);
    ((ObjectNode) f.path("input")).set("atoms", OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode) f.at("/input/actualProposal")));
    return f;
  }

  private static void select(ObjectNode f, String unit, int first, int last) {
    ObjectNode input = (ObjectNode) f.path("input");
    ((ObjectNode) input.at("/actualProposal/questionAnswers/issue:one/items/0/statement/changes"))
        .putObject("/evidence/0").put("unitRef", unit).put("startLine", first).put("endLine", last);
    input.set("atoms", OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode) input.path("actualProposal")));
  }

  private static void addOtherUnit(ObjectNode f) {
    String body = "another header\nUNRELATED\nanother footer";
    ((ObjectNode) f.path("input")).withArray("sourceUnits").addObject().put("sourceRef", "source:two").put("text", body);
    ((ObjectNode) f.path("input")).withArray("codeUnits").addObject().put("unitRef", "unit:two")
        .put("sourceRef", "source:two").put("startLine", 1).put("endLine", 3);
    ((ObjectNode) f.at("/sourceMap/nativeRepairPolicy")).withArray("citationUnits").addObject()
        .put("unitRef", "unit:two").put("sourceRef", "source:two").put("startLine", 1).put("endLine", 3)
        .put("bodySha256", OntologyPublicationSupport.sha256Hex(body.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  }

  @Test void explicitCombinationRetainsTheCurrentSupportContract() {
    assertThat(OntologyRefinementMaterial.supportsCurrentRecordValidationStrategy(STRATEGY)).isTrue();
    ObjectNode f = fixture();
    var prepared = OntologyActualUseReadbackTest.prepare(f);
    assertThat(prepared.schema().at("/properties/semanticChecks").isObject()).isTrue();
    assertThat(prepared.schema().at("/properties/retainedLimits").isObject()).isTrue();
    String atom = f.at("/input/atoms/0/atomRef").asText();
    assertThat(prepared.schema().at("/properties/atomicReviews/properties").path(atom)
        .at("/properties/decision/const").isMissingNode()).isTrue();
  }

  @Test void sameLineNumberInAnotherUnitIsNotAProgramLocatedSelection() {
    ObjectNode f = fixture(); addOtherUnit(f); select(f, "unit:two", 2, 2);
    assertThatThrownBy(() -> OntologyActualUseReadbackTest.prepare(f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void exactRecoveredLocationAndOtherCompleteUnitAreBothAllowed() {
    ObjectNode f = fixture(); addOtherUnit(f);
    assertThatCode(() -> OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
    select(f, "unit:two", 1, 3);
    assertThatCode(() -> OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
    select(f, "unit:two", 1, 2);
    assertThatThrownBy(() -> OntologyActualUseReadbackTest.prepare(f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void sourceLocatedButUnsupportedBusinessClaimStillCannotBeAccepted() {
    ObjectNode f = fixture(); var prepared = OntologyActualUseReadbackTest.prepare(f);
    ObjectNode response = OntologyActualUseReadbackTest.accept(prepared);
    response.putObject("semanticChecks"); response.putObject("retainedLimits");
    for (var review : response.path("atomicReviews")) ((ObjectNode) review).putArray("evidence")
        .addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 3);
    ((ObjectNode) response.path("recordReview")).putArray("evidence")
        .addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 3);
    ((ObjectNode) response.at("/recordReview/knownIssueDispositions")).remove("quote:one");
    String atom = f.at("/input/atoms/0/atomRef").asText();
    ((ObjectNode) response.path("atomicReviews").path(atom)).put("decision", "REJECT");
    ((ObjectNode) response.path("recordReview")).put("decision", "REJECT").withArray("remainingIssues").addObject()
        .put("fieldPath", "/evidence/0").put("problemCode", "BUSINESS_SUPPORT_INSUFFICIENT")
        .put("problem", "The located classification does not prove the claimed write operation");
    var parsed = OntologyRefinementMaterial.parseScopedLive(prepared, OntologyActualUseReadbackTest.C.encodeCanonical(response));
    assertThat(parsed).isEqualTo(response);
    assertThat(OntologyRefinementMaterial.scopedLiveV2ReviewIssues(prepared, parsed).toString())
        .contains("WHOLE_RECORD_NOT_ACCEPTED");
  }

  @Test void noOldMatchDoesNotInventAnExactRangeAndLegacySupportStillAllowsNewRanges() {
    ObjectNode f = OntologyNativeCitationGroundingTest.fixture("header\nOTHER\nfooter", "absent", 2, 2);
    ((ObjectNode) f.path("sourceMap")).put("nativeCurrentValidation", STRATEGY);
    ((ObjectNode) f.at("/input/actualProposal/questionAnswers/issue:one/items/0/statement")).putArray("evidence")
        .addObject().put("unitRef", "unit:one").put("startLine", 1).put("endLine", 3);
    assertThatThrownBy(() -> OntologyActualUseReadbackTest.prepare(f)).isInstanceOf(IllegalArgumentException.class);
    select(f, "unit:one", 1, 3);
    assertThatCode(() -> OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
    ((ObjectNode) f.path("sourceMap")).put("nativeCurrentValidation", "citation-location-and-business-support");
    select(f, "unit:one", 2, 2);
    assertThatCode(() -> OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
  }

  @Test void readOnlyContextUnitCannotBeAdvertisedAsWritableCitation() {
    ObjectNode f = fixture(); addOtherUnit(f);
    ((ArrayNode) f.at("/sourceMap/nativeRepairPolicy/citationUnits")).remove(1);
    ObjectNode proposal = ((ObjectNode) f.at("/input/actualProposal")).deepCopy();
    ((ObjectNode) proposal.at("/questionAnswers/issue:one/items/0/statement/changes"))
        .putObject("/evidence/0").put("unitRef", "unit:two").put("startLine", 1).put("endLine", 3);
    ObjectNode input = ((ObjectNode) f.path("input")).deepCopy(), map = ((ObjectNode) f.path("sourceMap")).deepCopy();
    input.put("taskRef", proposal.path("taskRef").asText()); input.remove(java.util.List.of("actualProposal", "atoms"));
    input.putObject("priorProposal"); input.putArray("errors").addObject().put("fieldPath", "/evidence/0"); input.putArray("lockedRecordRefs");
    ((ObjectNode) map.path("scopedReadingTask")).put("stage", "CORRECT").put("taskKey", input.path("taskRef").asText());
    var prepared = OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, map);
    var validator = com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12)
        .getSchema(prepared.schema());
    assertThat(validator.validate(proposal)).as("readable context cannot expand writable Policy").isNotEmpty();
  }

  @Test void currentMemberReviewDoesNotRequireANativePatchPolicy() {
    ObjectNode f = OntologyNativeMemberWholeReviewTest.fixture(1);
    ((ObjectNode) f.path("sourceMap")).put("nativeCurrentValidation", STRATEGY);
    var prepared = OntologyNativeMemberWholeReviewTest.check(f);
    assertThat(prepared.sourceMap().has("nativeRepairPolicy")).isFalse();
    assertThatCode(() -> OntologyRefinementMaterial.scopedLiveV2ReviewIssues(prepared,
        OntologyNativeMemberWholeReviewTest.response(prepared))).doesNotThrowAnyException();
  }

  @Test void nonClosedSourceRepresentationKeepsProgramRangeDefinitions() {
    ObjectNode f = fixture();
    ((ObjectNode) f.path("sourceMap")).put("nativeReadingRepresentation", OntologyNativeReadingHandoff.USE_CONTEXT_REPRESENTATION);
    var prepared = OntologyActualUseReadbackTest.prepare(f);
    assertThat(prepared.schema().at("/$defs/nativeProgramCitationRange").isObject()).isTrue();
  }

  @Test void endpointOrDescriptionOnlyPatchDoesNotRequireWritableCitationUnits() {
    ObjectNode f = fixture();
    ((ObjectNode) f.at("/sourceMap/nativeRepairPolicy")).remove("citationUnits");
    ((ObjectNode) f.at("/sourceMap/nativeRepairPolicy")).putArray("allowedFieldPaths").add("/meaning");
    ((ObjectNode) f.at("/input/allowedChanges/0")).putArray("fields").add("/meaning");
    ((ObjectNode) f.at("/input/actualProposal/questionAnswers/issue:one/items/0/statement/changes"))
        .removeAll().put("/meaning", "A bounded description");
    ((ObjectNode) f.path("input")).set("atoms", OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode) f.at("/input/actualProposal")));
    assertThatCode(() -> OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
  }

  @Test void completeReadUnitCannotExpandASmallerWritableRange() {
    ObjectNode f = fixture();
    ((ObjectNode) f.at("/sourceMap/nativeRepairPolicy/citationUnits/0")).put("endLine", 2);
    ObjectNode proposal = ((ObjectNode) f.at("/input/actualProposal")).deepCopy();
    ((ObjectNode) proposal.at("/questionAnswers/issue:one/items/0/statement/changes"))
        .putObject("/evidence/0").put("unitRef", "unit:one").put("startLine", 1).put("endLine", 3);
    ObjectNode input = ((ObjectNode) f.path("input")).deepCopy(), map = ((ObjectNode) f.path("sourceMap")).deepCopy();
    input.put("taskRef", proposal.path("taskRef").asText()); input.remove(java.util.List.of("actualProposal", "atoms"));
    input.putObject("priorProposal"); input.putArray("errors").addObject().put("fieldPath", "/evidence/0"); input.putArray("lockedRecordRefs");
    ((ObjectNode) map.path("scopedReadingTask")).put("stage", "CORRECT").put("taskKey", input.path("taskRef").asText());
    assertThatThrownBy(() -> OntologyRefinementMaterial.prepareScopedLive("CORRECT", input, map))
        .hasMessageContaining("NATIVE_REPAIR_CITATION_UNIT_DRIFT");
  }
  private static ObjectNode separateSlotFixture() {
    ObjectNode f=OntologyNativeCitationGroundingTest.fixture("header\nTARGET\nGUARD\nfooter","TARGET",2,2);
    ObjectNode input=(ObjectNode)f.path("input"),map=(ObjectNode)f.path("sourceMap"),before=(ObjectNode)input.at("/records/0/value"),wire=(ObjectNode)map.path("nativeRepairPolicy");
    map.put("nativeCurrentValidation",STRATEGY).put("nativeProgramCitationSelection","slot-owned-locations");
    before.putArray("conditions").addObject().putArray("evidence").addObject().put("sourceRef","source:one")
        .put("quote","GUARD").put("contextBefore","").put("contextAfter","");
    wire.put("currentPreimageSha256",OntologyActualUseReadbackTest.hash(before)).put("originalPreimageSha256",OntologyActualUseReadbackTest.hash(before));
    wire.put("stableIdentity",OntologyRecordCorrectionLoop.scopedOriginalIdentity(wire.path("sourceBasisKey").asText(),wire.path("originalTaskKey").asText(),wire.path("category").asText(),wire.path("recordPath").asText(),before));
    wire.withArray("allowedFieldPaths").add("/conditions/0/evidence/0");((ObjectNode)input.at("/allowedChanges/0")).withArray("fields").add("/conditions/0/evidence/0");
    ((ObjectNode)map.at("/currentCitationDiagnostics/record:neutral")).put("valueSha256",OntologyActualUseReadbackTest.hash(before));
    ((ObjectNode)input.at("/actualProposal/questionAnswers/issue:one/items/0/statement/changes"))
        .putObject("/conditions/0/evidence/0").put("unitRef","unit:one").put("startLine",3).put("endLine",3);
    ((ObjectNode)input.at("/actualProposal/questionAnswers/issue:one/items/0/statement")).putArray("evidence")
        .addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",4);
    input.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode)input.path("actualProposal")));return f;
  }

  @Test void aConditionExactLocationCannotBeBorrowedByTheMainEvidenceSlot() {
    ObjectNode f=separateSlotFixture();select(f,"unit:one",3,3);
    assertThatThrownBy(()->OntologyActualUseReadbackTest.prepare(f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void slotOwnedLocationsKeepTheirOwnMatchAndAllowCompleteNewEvidence() {
    ObjectNode f=separateSlotFixture();
    assertThatCode(()->OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
    select(f,"unit:one",1,4);
    assertThatCode(()->OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
    ((ObjectNode)f.at("/input/actualProposal/questionAnswers/issue:one/items/0/statement/changes"))
        .putObject("/conditions/0/evidence/0").put("unitRef","unit:one").put("startLine",2).put("endLine",2);
    ((ObjectNode)f.path("input")).set("atoms",OntologyRefinementMaterial.scopedLiveAtoms((ObjectNode)f.at("/input/actualProposal")));
    assertThatThrownBy(()->OntologyActualUseReadbackTest.prepare(f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void legacySharedMenuRemainsReadableButANewUnknownSelectionIsRejected() {
    ObjectNode f=separateSlotFixture();select(f,"unit:one",3,3);
    ((ObjectNode)f.path("sourceMap")).remove("nativeProgramCitationSelection");
    assertThatCode(()->OntologyActualUseReadbackTest.prepare(f)).doesNotThrowAnyException();
    ((ObjectNode)f.path("sourceMap")).put("nativeProgramCitationSelection","unregistered-selector");
    assertThatThrownBy(()->OntologyActualUseReadbackTest.prepare(f)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test void actualCorrectSchemaDoesNotAdvertiseACrossSlotExactLocation() {
    ObjectNode f=separateSlotFixture();select(f,"unit:one",3,3);
    ObjectNode input=((ObjectNode)f.path("input")).deepCopy(),map=((ObjectNode)f.path("sourceMap")).deepCopy();
    ObjectNode bad=((ObjectNode)input.path("actualProposal")).deepCopy();input.put("taskRef",bad.path("taskRef").asText());
    input.remove(java.util.List.of("actualProposal","atoms"));input.putObject("priorProposal");input.putArray("errors").addObject().put("fieldPath","/evidence/0");input.putArray("lockedRecordRefs");
    ((ObjectNode)map.path("scopedReadingTask")).put("stage","CORRECT").put("taskKey",input.path("taskRef").asText());
    var prepared=OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,map);
    var validator=com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(prepared.schema());
    assertThat(validator.validate(bad)).isNotEmpty();
    ((ObjectNode)bad.at("/questionAnswers/issue:one/items/0/statement/changes")).putObject("/evidence/0").put("unitRef","unit:one").put("startLine",2).put("endLine",2);
    assertThat(validator.validate(bad)).isEmpty();
  }

  @Test void groupedCompleteRangeSchemaExpandsToExactlyTheLegacyTuplesInActualCorrectRequest() {
    ObjectNode oldFixture=groupedRangeFixture("slot-owned-locations"),newFixture=groupedRangeFixture("slot-owned-grouped-ranges");
    var old=correctRequest(oldFixture);var grouped=correctRequest(newFixture);
    for(String key:List.of("nativeProgramCompleteWritableCitationRange","nativeProgramCompleteReadableCitationRange")) {
      assertThat(expandRanges(grouped.schema(),grouped.schema().path("$defs").path(key)))
          .as(key).isEqualTo(expandRanges(old.schema(),old.schema().path("$defs").path(key)));
    }
    JsonNode branches=grouped.schema().at("/$defs/nativeProgramCompleteWritableCitationRange/anyOf");
    assertThat(branches).hasSize(2);
    assertThat(resolve(grouped.schema(),branches.get(0).at("/properties/unitRef")).path("enum")).containsExactly(
        JsonNodeFactory.instance.textNode("unit:one"),JsonNodeFactory.instance.textNode("unit:two"));
    assertThat(resolve(grouped.schema(),branches.get(1).at("/properties/unitRef")).path("const").asText()).isEqualTo("unit:three");
    assertThat(grouped.request().untrustedInputJson()).isEqualTo(old.request().untrustedInputJson());
    assertThat(grouped.request().systemInstructions()).isEqualTo(old.request().systemInstructions());
    assertThat(grouped.request().outputJsonSchema()).isNotEqualTo(old.request().outputJsonSchema());
    assertThat(grouped.sourceMap().path("nativeProgramCitationSelection").asText()).isEqualTo("slot-owned-grouped-ranges");
  }

  @Test void groupedActualSchemaRejectsWrongRangeProductsAndKeepsTwoExactSlotsSeparate() {
    ObjectNode f=groupedRangeFixture("slot-owned-grouped-ranges");var prepared=correctRequest(f);
    var validator=com.networknt.schema.SchemaRegistry.withDefaultDialect(com.networknt.schema.SpecificationVersion.DRAFT_2020_12).getSchema(prepared.schema());
    ObjectNode good=((ObjectNode)f.at("/input/actualProposal")).deepCopy();
    assertThat(validator.validate(good)).isEmpty();
    for(String fault:List.of("unit-from-other-group","coordinates-from-other-group","main-borrows-condition","condition-borrows-main","read-only-unit")) {
      ObjectNode bad=good.deepCopy(),changes=(ObjectNode)bad.at("/questionAnswers/issue:one/items/0/statement/changes");
      switch(fault) {
        case "unit-from-other-group" -> changes.putObject("/evidence/0").put("unitRef","unit:three").put("startLine",1).put("endLine",4);
        case "coordinates-from-other-group" -> changes.putObject("/evidence/0").put("unitRef","unit:one").put("startLine",1).put("endLine",3);
        case "main-borrows-condition" -> changes.putObject("/evidence/0").put("unitRef","unit:one").put("startLine",3).put("endLine",3);
        case "condition-borrows-main" -> changes.putObject("/conditions/0/evidence/0").put("unitRef","unit:one").put("startLine",2).put("endLine",2);
        case "read-only-unit" -> changes.putObject("/evidence/0").put("unitRef","unit:readonly").put("startLine",1).put("endLine",2);
      }
      assertThat(validator.validate(bad)).as(fault).isNotEmpty();
    }
    ObjectNode fullUnit=good.deepCopy();((ObjectNode)fullUnit.at("/questionAnswers/issue:one/items/0/statement/changes"))
        .putObject("/evidence/0").put("unitRef","unit:two").put("startLine",1).put("endLine",4);
    assertThat(validator.validate(fullUnit)).isEmpty();
  }

  @Test void groupedCompleteMenusPreserveOrderAndBoundEachUnitEnum() {
    ObjectNode f=groupedRangeFixture("slot-owned-grouped-ranges");
    for(int i=0;i<270;i++)addRangeUnit(f,"extra-"+i,4,true);
    var grouped=correctRequest(f);JsonNode branches=grouped.schema().at("/$defs/nativeProgramCompleteWritableCitationRange/anyOf");
    List<String> units=new ArrayList<>();int enumCount=0;
    for(JsonNode branch:branches) {
      JsonNode unitSchema=resolve(grouped.schema(),branch.path("properties").path("unitRef"));
      if(unitSchema.has("enum")){assertThat(unitSchema.path("enum").size()).isLessThanOrEqualTo(250);for(JsonNode unit:unitSchema.path("enum"))units.add(unit.asText());enumCount+=unitSchema.path("enum").size();}
    }
    assertThat(enumCount).isEqualTo(272);
    assertThat(units.subList(0,4)).containsExactly("unit:one","unit:two","unit:extra-0","unit:extra-1");
    assertThat(units.get(units.size()-1)).isEqualTo("unit:extra-269");
    var oldFixture=groupedRangeFixture("slot-owned-locations");for(int i=0;i<270;i++)addRangeUnit(oldFixture,"extra-"+i,4,true);
    var old=correctRequest(oldFixture);
    assertThat(expandRanges(grouped.schema(),grouped.schema().at("/$defs/nativeProgramCompleteWritableCitationRange")))
        .isEqualTo(expandRanges(old.schema(),old.schema().at("/$defs/nativeProgramCompleteWritableCitationRange")));
  }

  @Test void oldSelectorKeepsConstBranchesAndOldExactSlotSchemaBytes() {
    ObjectNode f=groupedRangeFixture("slot-owned-locations");var old=correctRequest(f);
    JsonNode complete=old.schema().at("/$defs/nativeProgramCompleteWritableCitationRange/anyOf");
    assertThat(complete).hasSize(3);for(JsonNode branch:complete)assertThat(branch.at("/properties/unitRef").has("const")).isTrue();
    ObjectNode copy=f.deepCopy();((ObjectNode)copy.path("sourceMap")).put("nativeProgramCitationSelection","slot-owned-locations");
    assertThat(correctRequest(copy).request()).isEqualTo(old.request());
    var grouped=correctRequest(groupedRangeFixture("slot-owned-grouped-ranges"));
    for(var entry:old.schema().path("$defs").properties())if(entry.getKey().startsWith("nativeProgramCitationSlot"))
      assertThat(grouped.schema().path("$defs").path(entry.getKey())).isEqualTo(entry.getValue());
  }

  @Test void groupedSchemaExceedingPublicEnumCapacityIsRejectedBeforeDispatchWithoutTruncation() {
    ObjectNode f=groupedRangeFixture("slot-owned-grouped-ranges");
    for(int i=0;i<1100;i++)addRangeUnit(f,"capacity-"+i,4,true);
    ObjectNode before=f.deepCopy();
    assertThatThrownBy(()->correctRequest(f)).isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("native grouped citation schema enum capacity exceeded");
    assertThat(f).isEqualTo(before);
  }

  private static ObjectNode groupedRangeFixture(String selector) {
    ObjectNode f=separateSlotFixture();((ObjectNode)f.path("sourceMap")).put("nativeProgramCitationSelection",selector)
        .put("nativeReadingRepresentation",OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION);
    addRangeUnit(f,"two",4,true);addRangeUnit(f,"three",3,true);addRangeUnit(f,"readonly",2,false);return f;
  }
  private static void addRangeUnit(ObjectNode f,String id,int end,boolean writable) {
    String text=java.util.stream.IntStream.rangeClosed(1,end).mapToObj(i->"other_"+id+"_"+i).collect(java.util.stream.Collectors.joining("\n"));
    ((ObjectNode)f.path("input")).withArray("sourceUnits").addObject().put("sourceRef","source:"+id).put("text",text);
    ((ObjectNode)f.path("input")).withArray("codeUnits").addObject().put("unitRef","unit:"+id).put("sourceRef","source:"+id).put("startLine",1).put("endLine",end);
    if(writable)((ObjectNode)f.at("/sourceMap/nativeRepairPolicy")).withArray("citationUnits").addObject()
        .put("unitRef","unit:"+id).put("sourceRef","source:"+id).put("startLine",1).put("endLine",end)
        .put("bodySha256",OntologyPublicationSupport.sha256Hex(text.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  }
  private static OntologyRefinementInput.PreparedRead correctRequest(ObjectNode f) {
    ObjectNode input=((ObjectNode)f.path("input")).deepCopy(),map=((ObjectNode)f.path("sourceMap")).deepCopy();
    input.put("taskRef",input.at("/actualProposal/taskRef").asText());input.remove(List.of("actualProposal","atoms"));
    input.putObject("priorProposal");input.putArray("errors").addObject().put("fieldPath","/evidence/0");input.putArray("lockedRecordRefs");
    ((ObjectNode)map.path("scopedReadingTask")).put("stage","CORRECT").put("taskKey",input.path("taskRef").asText());
    return OntologyRefinementMaterial.prepareScopedLive("CORRECT",input,map);
  }
  private static JsonNode resolve(JsonNode root,JsonNode schema) {
    Set<String> refs=new HashSet<>();while(schema.has("$ref")){String ref=schema.path("$ref").asText();assertThat(ref).startsWith("#/");assertThat(refs.add(ref)).isTrue();schema=root.at(ref.substring(1));}return schema;
  }
  private static Set<String> expandRanges(JsonNode root,JsonNode schema) {
    schema=resolve(root,schema);Set<String> result=new LinkedHashSet<>();
    if(schema.isMissingNode())return result;
    if(schema.has("anyOf")){for(JsonNode branch:schema.path("anyOf"))result.addAll(expandRanges(root,branch));return result;}
    JsonNode properties=schema.path("properties"),unit=resolve(root,properties.path("unitRef"));
    int first=properties.at("/startLine/const").asInt(),last=properties.at("/endLine/const").asInt();
    assertThat(first).isPositive();assertThat(last).isGreaterThanOrEqualTo(first);
    if(unit.has("const"))result.add(unit.path("const").asText()+"\n"+first+"\n"+last);
    else{assertThat(unit.path("enum").isArray()).isTrue();for(JsonNode id:unit.path("enum"))result.add(id.asText()+"\n"+first+"\n"+last);}return result;
  }

}
