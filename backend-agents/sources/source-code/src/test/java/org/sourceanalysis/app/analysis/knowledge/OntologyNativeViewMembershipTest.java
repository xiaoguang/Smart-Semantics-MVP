package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;

class OntologyNativeViewMembershipTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;

  @Test void savedPairComparesAuthenticatedCanonicalInputRatherThanDisplayedLineLabels() throws Exception {
    var json=new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    ObjectNode core=OntologyNativeReviewMaterialTest.input(1).put("schemaVersion","ontology-issue-guided-native-reading");
    ((ObjectNode)core.at("/taskContexts/local:one")).putArray("businessUses");
    var map=OntologyNativeReviewMaterialTest.binding("READ","native-read");((ObjectNode)map.path("scopedReadingTask")).put("protocolVersion","issue-guided-native-review");
    map.put("nativeReadingRepresentation",OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION);
    var prepared=OntologyRefinementMaterial.prepareScopedLive("READ",core,map);var response=OntologyNativeReviewMaterialTest.answer(core).put("schemaVersion","ontology-issue-guided-native-response");
    var row=N.objectNode();var outcome=row.putObject("outcome").put("taskKey","native-read");
    outcome.putObject("request").put("inputBase64",java.util.Base64.getEncoder().encodeToString(prepared.request().untrustedInputJson().copyToByteArray()));
    outcome.set("response",response);row.putObject("raw").put("capturedUtf8Base64",java.util.Base64.getEncoder().encodeToString(json.encodeCanonical(response).copyToByteArray()));
    var context=OntologyReviewedComposition.class.getDeclaredMethod("nativeComparableContext",ObjectNode.class);context.setAccessible(true);
    var checkMap=map.deepCopy();var saved=checkMap.putObject("savedNativeProposal").put("sourceRun","analysis-run:"+"b".repeat(64)).put("sourceTask","native-read");
    saved.put("requestSha256",OntologyPublicationSupport.sha256Hex(json.encodeCanonical(outcome.path("request")).copyToByteArray()))
        .put("rawSha256",OntologyPublicationSupport.sha256Hex(json.encodeCanonical(response).copyToByteArray()))
        .put("responseSha256",OntologyPublicationSupport.sha256Hex(json.encodeCanonical(response).copyToByteArray()))
        .put("responseSchema",response.path("schemaVersion").asText())
        .put("contextSha256",OntologyPublicationSupport.sha256Hex(json.encodeCanonical((JsonNode)context.invoke(null,core)).copyToByteArray()));
    var pair=OntologyReviewedComposition.class.getDeclaredMethod("requireSavedNativePair",ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class);pair.setAccessible(true);
    pair.invoke(null,row,prepared.input(),core,checkMap);
    var changed=core.deepCopy();((ObjectNode)changed.at("/sourceUnits/0")).put("text","different source");
    org.assertj.core.api.Assertions.assertThatThrownBy(()->pair.invoke(null,row,prepared.input(),changed,checkMap)).hasCauseInstanceOf(IllegalArgumentException.class);
    saved.put("rawSha256","c".repeat(64));
    org.assertj.core.api.Assertions.assertThatThrownBy(()->pair.invoke(null,row,prepared.input(),core,checkMap)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void renewedCurrentMemberRequiresBothFrozenAuthorityAndExactPreviousReceipt() throws Exception {
    var json=new org.sourceanalysis.app.artifact.CanonicalJsonCodec();
    ObjectNode input=OntologyNativeReviewMaterialTest.input(1),view=N.objectNode();
    var definition=input.at("/records/0/value/definition");
    view.putObject("effectiveCatalog").putArray("records").add(((ObjectNode)definition).deepCopy().put("id","record:0").put("kind","objects"));
    view.putArray("origins").addObject().put("recordRef","record:0")
        .put("nativeValueSha256",OntologyPublicationSupport.sha256Hex(json.encodeCanonical(definition).copyToByteArray()))
        .set("nativeRef",input.at("/records/0/value/nativeRef").deepCopy());
    var old=view.putObject("nativeReviews").putArray("members").addObject().put("recordRef","record:0").put("disposition","ADOPTED");
    var sibling=((com.fasterxml.jackson.databind.node.ArrayNode)view.at("/nativeReviews/members")).addObject().put("recordRef","record:sibling").put("proof","unchanged");
    ObjectNode readMap=OntologyNativeReviewMaterialTest.binding("READ","native-read");
    readMap.putObject("nativeCurrentReview").putObject("record:0")
        .put("previousReviewSha256",OntologyPublicationSupport.sha256Hex(json.encodeCanonical(old).copyToByteArray()))
        .put("valueSha256",OntologyPublicationSupport.sha256Hex(json.encodeCanonical(definition).copyToByteArray()));
    ObjectNode proposal=OntologyNativeReviewMaterialTest.answer(input);
    var prepared=OntologyRefinementMaterial.prepareScopedLive("READ",input,readMap);
    proposal=OntologyRefinementMaterial.parseScopedLive(prepared,json.encodeCanonical(proposal));
    ObjectNode check=input.deepCopy().put("taskRef","native-check");check.set("actualProposal",proposal);
    check.set("atoms",OntologyRefinementMaterial.scopedLiveAtoms(proposal));
    var checkMap=readMap.deepCopy();((ObjectNode)checkMap.path("scopedReadingTask")).put("taskKey","native-check").put("stage","CHECK");
    var checkPrepared=OntologyRefinementMaterial.prepareScopedLive("CHECK",check,checkMap);
    ObjectNode verdict=N.objectNode().put("schemaVersion","ontology-native-reading-review-response").put("taskRef","native-check");
    var reviews=verdict.putObject("atomicReviews");
    for(var atom:check.path("atoms"))reviews.putObject(atom.path("atomRef").asText()).put("decision","ACCEPT").put("reason","The source supports this member")
        .putArray("evidence").addObject().put("unitRef","unit:one").put("startLine",1).put("endLine",1);
    var unanswered=verdict.putObject("unansweredRequirements");for(var q:check.path("questions"))unanswered.putArray(q.path("questionRef").asText());
    verdict=OntologyRefinementMaterial.parseScopedLive(checkPrepared,json.encodeCanonical(verdict));
    var sessions=N.arrayNode();var rows=sessions.addObject().put("sessionRef","scope:one").putArray("readings");
    for(int i=0;i<2;i++) {
      var row=rows.addObject();var outcome=row.putObject("outcome");outcome.put("taskKey",i==0?"native-read":"native-check");
      outcome.putObject("request").put("inputBase64",java.util.Base64.getEncoder().encodeToString(json.encodeCanonical(i==0?input:check).copyToByteArray()));
      outcome.putObject("metadata").set("sourceMap",i==0?readMap:checkMap);outcome.set("response",i==0?proposal:verdict);
      row.putObject("raw").put("capturedUtf8Base64",java.util.Base64.getEncoder().encodeToString(json.encodeCanonical(i==0?proposal:verdict).copyToByteArray()));
    }
    Method project=OntologyReviewedComposition.class.getDeclaredMethod("projectNativeReviewedMembers",ObjectNode.class,com.fasterxml.jackson.databind.node.ArrayNode.class,boolean.class,java.util.Set.class);project.setAccessible(true);
    org.assertj.core.api.Assertions.assertThatThrownBy(()->project.invoke(null,view,sessions,true,java.util.Set.of())).hasCauseInstanceOf(IllegalArgumentException.class);
    var after=(ObjectNode)project.invoke(null,view,sessions,true,java.util.Set.of("record:0"));
    assertThat(after.at("/nativeReviews/members")).hasSize(2);
    assertThat(after.at("/nativeReviews/members/0")).isEqualTo(sibling);
    assertThat(after.at("/nativeReviews/members/1/disposition").asText()).isEqualTo("ADOPTED");
    assertThat(after.at("/nativeReviews/reviewHistory/0/member")).isEqualTo(old);
    assertThat(view.at("/nativeReviews/members/0")).isEqualTo(old);
    // I/O probe: the existing consumer already accepts a genuinely new member without inventing a prior review.
    var newMemberView=view.deepCopy();((com.fasterxml.jackson.databind.node.ArrayNode)newMemberView.at("/nativeReviews/members")).remove(0);
    var newMemberSessions=sessions.deepCopy();
    for(var row:newMemberSessions.at("/0/readings"))((ObjectNode)row.at("/outcome/metadata/sourceMap")).remove("nativeCurrentReview");
    var newMemberMap=readMap.deepCopy();newMemberMap.remove("nativeCurrentReview");
    OntologyRefinementMaterial.prepareScopedLive("READ",input,newMemberMap);
    var initial=(ObjectNode)project.invoke(null,newMemberView,newMemberSessions,true,java.util.Set.of());
    assertThat(initial.at("/nativeReviews/members")).hasSize(2);assertThat(initial.at("/nativeReviews/members/0")).isEqualTo(sibling);
    assertThat(initial.at("/nativeReviews/members/1/disposition").asText()).isEqualTo("ADOPTED");
    assertThat(initial.at("/nativeReviews").has("reviewHistory")).isFalse();assertThat(newMemberView.at("/nativeReviews/members")).hasSize(1);
    for(var review:verdict.path("atomicReviews"))((ObjectNode)review).put("decision","REJECT");
    ((ObjectNode)rows.get(1).path("raw")).put("capturedUtf8Base64",java.util.Base64.getEncoder().encodeToString(json.encodeCanonical(verdict).copyToByteArray()));
    var rejected=(ObjectNode)project.invoke(null,view,sessions,true,java.util.Set.of("record:0"));
    assertThat(rejected.at("/nativeReviews/members")).as("Rejected reread cannot remove a previously adopted current member").isEqualTo(view.at("/nativeReviews/members"));
    assertThat(rejected.at("/nativeReviews/recheckCandidates")).hasSize(1);
    assertThat(rejected.at("/nativeReviews").has("reviewHistory")).isFalse();
    for(var review:verdict.path("atomicReviews"))((ObjectNode)review).put("decision","ACCEPT");
    ((ObjectNode)rows.get(1).path("raw")).put("capturedUtf8Base64",java.util.Base64.getEncoder().encodeToString(json.encodeCanonical(verdict).copyToByteArray()));
    ((ObjectNode)readMap.at("/nativeCurrentReview/record:0")).put("previousReviewSha256","c".repeat(64));
    org.assertj.core.api.Assertions.assertThatThrownBy(()->project.invoke(null,view,sessions,true,java.util.Set.of("record:0"))).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void missingReferenceClosesOnlyForTheExactAcceptedWholeRecordRevision() {
    ObjectNode directory=N.objectNode(),view=N.objectNode(),packet=N.objectNode(),scopes=N.objectNode();scopes.putArray("scopes");
    var original=directory.putArray("records").addObject().put("recordRef","metric:one").put("category","metrics").put("recordValidationState","ISOLATED");
    original.putObject("nativeRef").put("taskRef","task:one").put("category","metrics").put("path","/ontology/metrics/0");
    original.putArray("issues").addObject().put("issueRef","issue:missing").put("code","ONTOLOGY_RECORD_REFERENCE_INVALID").put("severity","ERROR")
        .put("fieldPath","/ontology/metrics/0/formula/operands/0/ref");
    var before=original.putObject("nativeValue").put("name","Per-entry value");
    var old=before.putObject("formula").put("operator","OTHER").putArray("operands").addObject().put("kind","MEASURE");
    old.putObject("ref").put("taskRef","task:one").put("category","measures").put("path","/ontology/measures/99");
    ObjectNode current=before.deepCopy();((com.fasterxml.jackson.databind.node.ArrayNode)current.at("/formula/operands")).set(0,N.objectNode().put("kind","LITERAL").put("value","unit_cost"));
    view.putObject("effectiveCatalog").putArray("records").add(current.deepCopy().put("id","metric:one").put("kind","metrics"));
    var member=view.putObject("nativeReviews").putArray("members").addObject().put("recordRef","metric:one").put("disposition","ADOPTED");
    member.putObject("claim").put("disposition","KEEP");member.putObject("independentReview").put("decision","ACCEPT");
    var layer=view.putObject("nativeCorrections");layer.putObject("currentDefinitions").set("metric:one",current);
    var receipt=layer.putArray("amendments").addObject().put("recordRef","metric:one").put("disposition","ADOPTED");
    receipt.putObject("independentReview").put("decision","ACCEPT");
    receipt.putObject("changes").putObject("/formula/operands/0").put("kind","SOURCE_EXPRESSION").put("expression","unit_cost");
    String digest=OntologyPublicationSupport.sha256Hex(new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(current).copyToByteArray());
    receipt.put("afterSha256",digest);
    var whole=receipt.putObject("recordReview").put("recordRef","metric:one").put("valueSha256",digest).put("decision","ACCEPT");
    whole.putArray("remainingIssues");whole.putObject("knownIssueDispositions").put("issue:missing","RESOLVED");
    assertThat(OntologyReviewedComposition.projectIssueGuidedMembership(directory,view,packet,scopes).path("effectiveMembership")).hasSize(1);
    whole.put("valueSha256","b".repeat(64));
    assertThat(OntologyReviewedComposition.projectIssueGuidedMembership(directory,view,packet,scopes).path("effectiveMembership")).isEmpty();
    whole.put("valueSha256",digest);((ObjectNode)whole.path("knownIssueDispositions")).put("issue:missing","OPEN");
    assertThat(OntologyReviewedComposition.projectIssueGuidedMembership(directory,view,packet,scopes).path("effectiveMembership")).isEmpty();
  }

  @Test void duplicateMemberReceiptsStayLocalAndKeepIndependentSibling() throws Exception {
    ObjectNode directory=N.objectNode(), view=N.objectNode(), packet=N.objectNode(), scopes=N.objectNode();
    scopes.putArray("scopes"); var originals=directory.putArray("records");
    var records=view.putObject("effectiveCatalog").putArray("records");
    var members=view.putObject("nativeReviews").putArray("members");
    for(String ref:java.util.List.of("object:duplicate","object:independent")) {
      var original=originals.addObject().put("recordRef",ref).put("category","entities").put("recordValidationState","VALID_FOR_REVIEW");
      original.putArray("issues"); original.putObject("nativeRef").put("taskRef","task:neutral").put("category","entities").put("path","/"+ref);
      var value=original.putObject("nativeValue").put("name","Neutral object "+ref);
      records.add(value.deepCopy().put("id",ref).put("kind","objects"));
      var member=members.addObject().put("recordRef",ref).put("atomRef","atom:"+ref).put("disposition",ref.endsWith("duplicate")?"CANDIDATE":"ADOPTED");
      member.putObject("claim").put("disposition","KEEP"); member.putObject("independentReview").put("decision","ACCEPT");
    }
    members.add(((ObjectNode)members.get(0)).deepCopy().put("atomRef","atom:other-position"));
    ObjectNode unchanged=view.deepCopy();
    ObjectNode result=OntologyReviewedComposition.projectIssueGuidedMembership(directory,view,packet,scopes);
    assertThat(result.path("effectiveMembership")).hasSize(1);
    assertThat(result.at("/effectiveMembership/0/recordRef").asText()).isEqualTo("object:independent");
    assertThat(result.at("/issueDispositions/object:duplicate/status").asText()).isEqualTo("NATIVE_MEMBER_REVIEW_DUPLICATE");
    assertThat(result.at("/nativeReviews/members")).hasSize(3);
    assertThat(view).isEqualTo(unchanged);
    assertThat(result.path("candidateMembership")).hasSize(1);
  }

  @Test void quoteIsolationClosesOnlyForItsAcceptedContinuousReplacement() throws Exception {
    ObjectNode directory = N.objectNode(), view = N.objectNode(), packet = N.objectNode(), scopes = N.objectNode(); scopes.putArray("scopes");
    ObjectNode original = directory.putArray("records").addObject().put("recordRef", "object:one").put("category", "entities").put("recordValidationState", "ISOLATED");
    original.putObject("nativeRef").put("taskRef", "task:one").put("category", "entities").put("path", "/ontology/entities/0");
    original.putArray("issues").addObject().put("issueRef", "issue:quote").put("code", "ONTOLOGY_QUOTE_MISMATCH").put("severity", "ERROR")
        .put("fieldPath", "/ontology/entities/0/evidence/0/quote");
    ObjectNode before = original.putObject("nativeValue").put("name", "Original object");
    before.putArray("evidence").addObject().put("sourceRef", "old:alias").put("quote", "wrong quote").put("contextBefore", "").put("contextAfter", "");
    ObjectNode current = before.deepCopy(); ((ObjectNode) current.at("/evidence/0")).put("sourceRef", "source:one").put("quote", "actual implementation");
    view.putObject("effectiveCatalog").putArray("records").add(current.deepCopy().put("id", "object:one").put("kind", "objects"));
    var member = view.putObject("nativeReviews").putArray("members").addObject().put("recordRef", "object:one").put("disposition", "CANDIDATE");
    member.putObject("claim").put("disposition", "ISSUE").put("field", "/evidence/0"); member.putObject("independentReview").put("decision", "ACCEPT");
    var corrections = view.putObject("nativeCorrections"); corrections.putObject("currentDefinitions").set("object:one", current);
    var patch = corrections.putArray("amendments").addObject().put("recordRef", "object:one").put("disposition", "ADOPTED"); patch.putObject("independentReview").put("decision", "ACCEPT");
    patch.putObject("changes").putObject("/evidence/0").put("unitRef", "unit:one").put("startLine", 2).put("endLine", 2);
    packet.putArray("codeUnits").addObject().put("unitRef", "unit:one").put("sourceRef", "source:one").put("startLine", 1).put("endLine", 3);
    packet.putArray("sourceUnits").addObject().put("sourceRef", "source:one").put("text", "first\nactual implementation\nlast");
    Method method = OntologyReviewedComposition.class.getDeclaredMethod("projectIssueGuidedMembership", ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class); method.setAccessible(true);
    ObjectNode result = (ObjectNode) method.invoke(null, directory, view, packet, scopes);
    assertThat(result.path("effectiveMembership")).hasSize(1);
    assertThat(result.at("/issueDispositions/object:one/issues/0/status").asText()).isEqualTo("CLOSED_BY_AUTHENTICATED_REVISION");
    assertThat(before.at("/evidence/0/quote").asText()).isEqualTo("wrong quote");
    ObjectNode sourceMissing=view.deepCopy();
    ((ObjectNode)sourceMissing.at("/nativeReviews/members/0/claim")).put("disposition","NEEDS_SOURCE");
    ((ObjectNode)sourceMissing.at("/nativeReviews/members/0/independentReview")).put("decision","NEEDS_SOURCE");
    ObjectNode citationOnly=OntologyReviewedComposition.projectIssueGuidedMembership(directory,sourceMissing,packet,scopes);
    assertThat(citationOnly.path("effectiveMembership")).as("a repaired quote cannot supply the missing business conclusion").isEmpty();
    assertThat(citationOnly.at("/issueDispositions/object:one/issues/0/status").asText()).isEqualTo("CLOSED_BY_AUTHENTICATED_REVISION");
    ObjectNode noSemanticReview = view.deepCopy(); ((ObjectNode) noSemanticReview.path("nativeReviews")).putArray("members");
    assertThat(((ObjectNode) method.invoke(null, directory, noSemanticReview, packet, scopes)).path("effectiveMembership")).isEmpty();
    ((ObjectNode) patch.path("independentReview")).put("decision", "REJECT");
    assertThat(((ObjectNode) method.invoke(null, directory, view, packet, scopes)).path("effectiveMembership")).isEmpty();
    ((ObjectNode) patch.path("independentReview")).put("decision", "ACCEPT");
    ((ObjectNode) packet.at("/sourceUnits/0")).put("text", "first\nchanged implementation\nlast");
    assertThat(((ObjectNode) method.invoke(null, directory, view, packet, scopes)).path("effectiveMembership")).isEmpty();
  }

  @Test void boundedScopeSelectionUsesExactPrimaryOwnershipRatherThanLabels() throws Exception {
    ObjectNode plan = N.objectNode(); var scopes = plan.putArray("scopes");
    for (String id : java.util.List.of("a", "b")) {
      var scope = scopes.addObject().put("scopeRef", "scope:" + id).put("name", "Same label");
      scope.putArray("primaryRecordRefs").add("record:" + id); scope.putArray("contextRecordRefs").add("record:context");
    }
    Method select;
    try { select = OntologyReviewedComposition.class.getMethod("selectNativeReviewScopes", ObjectNode.class, java.util.List.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("The finite four-case run must narrow generated duties before preparing model evidence", missing); }
    ObjectNode result = (ObjectNode) select.invoke(null, plan, java.util.List.of("record:b"));
    assertThat(result.path("scopes")).hasSize(1);
    assertThat(result.at("/scopes/0/scopeRef").asText()).isEqualTo("scope:b");
    assertThat(plan.path("scopes")).hasSize(2);
    org.assertj.core.api.Assertions.assertThatThrownBy(() -> select.invoke(null, plan, java.util.List.of("record:context")))
        .hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void unresolvedEndpointStaysCandidateAndAcceptedContextIsNotCountedTwice() throws Exception {
    ObjectNode directory = N.objectNode(), view = N.objectNode(), packet = N.objectNode();
    var rows = directory.putArray("records"); var records = view.putObject("effectiveCatalog").putArray("records");
    for (String id : java.util.List.of("object:a", "object:b", "relation:one")) {
      boolean relation = id.startsWith("relation");
      ObjectNode row = rows.addObject().put("recordRef", id).put("category", relation ? "relations" : "entities")
          .put("recordValidationState", id.equals("object:b") ? "UNMAPPED_DIAGNOSTIC" : "VALID_FOR_REVIEW"); row.putArray("issues");
      row.putObject("nativeRef").put("taskRef", "task:neutral").put("category", relation ? "relations" : "entities").put("path", "/" + id);
      ObjectNode nativeValue = row.putObject("nativeValue").put("name", "Neutral " + id).put("meaning", "Original meaning");
      if (relation) {
        nativeValue.set("fromEntityRef", rows.get(0).path("nativeRef").deepCopy()); nativeValue.set("toEntityRef", rows.get(1).path("nativeRef").deepCopy());
      }
      ObjectNode record = nativeValue.deepCopy().put("id", id).put("kind", relation ? "relations" : "objects");
      if (relation) record.put("fromRef", "object:a").put("toRef", "object:b"); records.add(record);
    }
    var reviews = view.putObject("nativeReviews").putArray("members");
    for (String ref : java.util.List.of("object:a", "object:b", "relation:one")) {
      var row = reviews.addObject().put("recordRef", ref).put("disposition", "ADOPTED");
      row.putObject("claim").put("disposition", "KEEP"); row.putObject("independentReview").put("decision", "ACCEPT");
    }
    Method method;
    try { method = OntologyReviewedComposition.class.getDeclaredMethod("projectIssueGuidedMembership", ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("New native output needs one record pool with separate qualified membership", missing); }
    method.setAccessible(true);
    ObjectNode scopes = N.objectNode(); scopes.putArray("scopes");
    ObjectNode result = (ObjectNode) method.invoke(null, directory, view, packet, scopes);
    assertThat(result.path("recordPool")).hasSize(3);
    assertThat(result.path("effectiveMembership")).hasSize(1);
    assertThat(result.at("/effectiveMembership/0/recordRef").asText()).isEqualTo("object:a");
    assertThat(result.path("candidateMembership")).hasSize(3);
    assertThat(result.at("/candidateMembership/2/contextOnly").asBoolean()).isTrue();
    assertThat(result.has("effectiveCatalog")).isFalse();
    assertThat(result.at("/issueDispositions/relation:one/status").asText()).isEqualTo("DEPENDENCY_NOT_EFFECTIVE");
    assertThat(view.at("/effectiveCatalog/records")).hasSize(3);
    Method display;
    try { display = OntologyReviewedComposition.class.getMethod("issueGuidedViewForMembership", ObjectNode.class, boolean.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("Both output queries must materialize the same authenticated record pool", missing); }
    ObjectNode active = (ObjectNode) display.invoke(null, result, false), candidate = (ObjectNode) display.invoke(null, result, true);
    assertThat(active.at("/effectiveCatalog/records")).hasSize(1);
    assertThat(active.at("/effectiveCatalog/overviewGraph/edges")).isEmpty();
    assertThat(candidate.at("/effectiveCatalog/overviewGraph/edges")).hasSize(1);
    assertThat(candidate.at("/effectiveCatalog/overviewGraph/edges/0/recordRef").asText()).isEqualTo("relation:one");
    assertThat(candidate.at("/effectiveCatalog/relations/0/fromEntityRef")).isEqualTo(view.at("/effectiveCatalog/records/2/fromEntityRef"));
  }
}
