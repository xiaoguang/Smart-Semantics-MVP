package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.util.*;
import java.lang.reflect.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.*;

/** Neutral I/O probes of exact responsibility selection, never customer afterimages. */
class OntologyAdditionalMemberReviewScopeTest {
 static final JsonNodeFactory N=JsonNodeFactory.instance;
 static ObjectNode exact(ObjectNode all,List<String> requested)throws Exception {
  Method m=OntologyReviewedComposition.class.getDeclaredMethod("selectExactMemberReviewScopes",ObjectNode.class,List.class);m.setAccessible(true);
  return (ObjectNode)m.invoke(null,all,requested);
 }
 @Test void onlyExactMembersBecomeQuestionsAndOtherPrimaryDefinitionsStayReadOnly()throws Exception {
  var full=scopes();var original=full.deepCopy();var narrowed=exact(full,List.of("new:b"));
  assertThat(full).isEqualTo(original);assertThat(narrowed.path("scopes")).hasSize(1);
  assertThat(narrowed.at("/scopes/0/primaryRecordRefs")).containsExactly(N.textNode("new:b"));
  assertThat(narrowed.at("/scopes/0/readableRecordRefs")).containsExactly(N.textNode("new:b"));
  assertThat(narrowed.at("/scopes/0/readableContextRecordRefs")).contains(N.textNode("old:a"),N.textNode("new:c"),N.textNode("sibling:d"));
  assertThat(narrowed.path("unselectedPrimaryRecordRefs")).contains(N.textNode("old:a"),N.textNode("new:c"),N.textNode("sibling:d"),N.textNode("omitted:e"));
  var handoff=handoff();var model=OntologyNativeReviewMaterialTest.binding("READ","probe").at("/scopedReadingTask/modelConfiguration");
  var goals=OntologyRefinementMaterial.prepareIssueGuidedNativeReviewGoals(handoff,narrowed,(ObjectNode)model);
  assertThat(goals).hasSize(1);assertThat(goals.at("/0/input/questions")).hasSize(1);
  assertThat(goals.at("/0/input/questions/0/targetRefs")).containsExactly(N.textNode("new:b"));
  assertThat(goals.at("/0/input/records").size()).isEqualTo(4);
 }
 @Test void unknownOrDuplicateOwnerSelectionCannotSilentlyExpand()throws Exception {
  assertThatThrownBy(()->exact(scopes(),List.of("new:b","new:b"))).hasCauseInstanceOf(IllegalArgumentException.class);
  assertThatThrownBy(()->exact(scopes(),List.of("missing"))).hasCauseInstanceOf(IllegalArgumentException.class);
 }
 @Test void extensionCannotDropAnOldTargetWhileAddingAnAuthorizedTarget()throws Exception {
  Class<?> runtime=Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");
  Method m=runtime.getDeclaredMethod("nativeCurrentSelectionCompatible",List.class,List.class,String.class,List.class);m.setAccessible(true);
  String representation="use-and-source-lines-with-closed-schema";
  assertThat(m.invoke(null,List.of("old:a","old:b"),List.of("new:c","old:a","old:b"),representation,List.of("new:c"))).isEqualTo(true);
  assertThat(m.invoke(null,List.of("old:a","old:b"),List.of("new:c","old:a"),representation,List.of("new:c"))).isEqualTo(false);
  assertThat(m.invoke(null,List.of("old:a","old:b"),List.of("new:c","old:a","old:b","unknown"),representation,List.of("new:c"))).isEqualTo(false);
 }
 @Test void newMemberRequiresFrozenExtensionButOldReviewStillNeedsExactPreimage()throws Exception {
  var handoff=handoff();var goals=OntologyRefinementMaterial.prepareIssueGuidedNativeReviewGoals(handoff,exact(scopes(),List.of("new:b")),(ObjectNode)OntologyNativeReviewMaterialTest.binding("READ","probe").at("/scopedReadingTask/modelConfiguration"));
  var view=N.objectNode();view.putObject("nativeReviews").putArray("members");
  Method m=OntologyReviewedComposition.class.getDeclaredMethod("prepareCurrentReviewGoals",ArrayNode.class,ObjectNode.class,List.class,boolean.class,Set.class);m.setAccessible(true);
  ArrayNode result=(ArrayNode)m.invoke(null,goals.deepCopy(),view,List.of("new:b"),true,Set.of("new:b"));
  assertThat(result.at("/0/initialStage").asText()).isEqualTo("READ");
  assertThat(result.at("/0/sourceMap/nativeCurrentReview")).isEmpty();
  assertThat(result.at("/0/sourceMap/nativeUnreviewedScopeReadCheckOnly").asBoolean()).isTrue();
  assertThat(result.at("/0/input/allowedChanges/0/statementKinds")).containsExactly(N.textNode("MEMBER_REVIEW"));
  assertThatThrownBy(()->m.invoke(null,goals.deepCopy(),view,List.of("new:b"),true,Set.of())).hasCauseInstanceOf(IllegalArgumentException.class);
 }
 @Test void exactExtensionBindsParentSourceAndFullUnion()throws Exception {
  Class<?> runtime=Class.forName("org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime");Method m=runtime.getDeclaredMethod("validateNativeMemberExtension",ObjectNode.class,String.class,String.class,List.class,List.class,String.class);m.setAccessible(true);
  var declaration=N.objectNode().put("schemaVersion","ontology-authorized-member-review-extension").put("baseParentRun","run:parent").put("sourceBasisKey","basis:one").put("author","operator").put("authorizationRef","approved:one");declaration.putArray("additionalRecordRefs").add("new:c");
  assertThat(m.invoke(null,declaration,"run:parent","basis:one",List.of("old:a"),List.of("new:c","old:a"),OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION)).isEqualTo(List.of("new:c"));
  assertThatThrownBy(()->m.invoke(null,declaration,"run:other","basis:one",List.of("old:a"),List.of("new:c","old:a"),OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION)).hasCauseInstanceOf(IllegalArgumentException.class);
  assertThatThrownBy(()->m.invoke(null,declaration,"run:parent","basis:other",List.of("old:a"),List.of("new:c","old:a"),OntologyNativeReadingHandoff.CLOSED_SCHEMA_USE_CONTEXT_REPRESENTATION)).hasCauseInstanceOf(IllegalArgumentException.class);
 }
 @Test void addingExactOwnersMustPreserveEveryOldPrimaryResponsibility()throws Exception {
  Method m=OntologyReviewedComposition.class.getDeclaredMethod("mergeAdditionalMemberReviewScopes",ObjectNode.class,ObjectNode.class,List.class);m.setAccessible(true);
  var parent=scopes();((ArrayNode)parent.path("scopes")).remove(2);((ArrayNode)parent.path("scopes")).remove(1);
  parent.withArray("unselectedPrimaryRecordRefs").add("new:b").add("new:c").add("sibling:d").add("omitted:e");
  var result=(ObjectNode)m.invoke(null,parent,scopes(),List.of("new:b"));
  Set<String> primaries=new LinkedHashSet<>();for(var row:result.path("scopes"))for(var ref:row.path("primaryRecordRefs"))primaries.add(ref.asText());
  assertThat(primaries).containsExactlyInAnyOrder("old:a","new:b");
  assertThat(result.at("/scopes/0/primaryRecordRefs")).containsExactly(N.textNode("old:a"));
  assertThat(result.path("unselectedPrimaryRecordRefs")).containsExactly(N.textNode("new:c"),N.textNode("omitted:e"),N.textNode("sibling:d"));
 }
 @Test void bridgedCandidateCarriesOwnDefinitionAliasesTaskAndSourceWithoutNewPermission()throws Exception {
  var input=OntologyNativeReviewMaterialTest.input(1).put("schemaVersion","ontology-issue-guided-native-reading");
  var map=OntologyNativeReviewMaterialTest.binding("READ","native-read");((ObjectNode)map.path("scopedReadingTask")).put("protocolVersion","issue-guided-native-review");
  map.putObject("nativeSourceAliases");map.putObject("nativeRecordAnchors");var goal=N.objectNode();goal.set("input",input);goal.set("sourceMap",map);var oldPermissions=input.path("allowedChanges").deepCopy();
  var candidate=N.objectNode().put("recordRef","candidate:two").put("category","entities");candidate.putObject("nativeRef").put("taskRef","local:two").put("category","entities").put("path","/ontology/entities/0");candidate.set("nativeValue",input.at("/records/0/value/definition").deepCopy());candidate.putArray("issues");candidate.putObject("originalAnchor").put("sourceBasisKey","basis:one");
  var packet=N.objectNode();packet.putArray("sourceUnits").addObject().put("sourceRef","source:foreign").put("text","SELECT target_id FROM target");packet.putArray("codeUnits").addObject().put("unitRef","unit:foreign").put("sourceRef","source:foreign").put("startLine",1).put("endLine",1);packet.putObject("taskCodeUnits").putArray("local:two").add("unit:foreign");packet.putObject("taskSourceAliases").putObject("local:two").put("S9","unit:foreign");
  var context=N.objectNode();for(String field:List.of("entityAliases","endpointScopes","relationBindings"))context.putArray(field);
  Method m=OntologyReviewedComposition.class.getDeclaredMethod("appendSharedSelectionCandidate",ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,ObjectNode.class,ArrayNode.class,boolean.class);m.setAccessible(true);
  m.invoke(null,goal,candidate,context,packet,(ObjectNode)candidate.path("nativeValue"),N.arrayNode().add(N.objectNode().put("leftTaskRef","local:one").put("rightTaskRef","local:two").put("semanticIdentity","NOT_INFERRED")),false);
  assertThat(input.path("records")).hasSize(2);assertThat(input.at("/records/1/value/definition")).isEqualTo(candidate.path("nativeValue"));
  assertThat(input.path("allowedChanges")).isEqualTo(oldPermissions);assertThat(input.path("questions")).hasSize(1);
  assertThat(input.path("taskContexts").has("local:two")).isTrue();assertThat(map.at("/nativeSourceAliases/local:two/S9").asText()).isEqualTo("unit:foreign");
  assertThat(input.path("sourceUnits").findValuesAsText("sourceRef")).contains("source:foreign");assertThat(map.at("/nativeSharedSelectionContexts/candidate:two/qualification").asText()).isEqualTo("CANDIDATE_CONTEXT_ONLY");
 }
 static ObjectNode scopes(){
  var all=N.objectNode().put("scopeCount",3);var rows=all.putArray("scopes");scope(rows,"scope:old","local:parent",List.of("old:a"),List.of());scope(rows,"scope:new","local:new",List.of("new:b","new:c","sibling:d"),List.of("old:a"));scope(rows,"scope:omitted","local:other",List.of("omitted:e"),List.of());all.putArray("unassignedRecordRefs").add("unassigned:f");all.putArray("unselectedPrimaryRecordRefs");return all;
 }
 static void scope(ArrayNode rows,String id,String task,List<String> primary,List<String> context){
  var s=rows.addObject().put("scopeRef",id).put("state","DRAFT");s.putArray("taskRefs").add(task);s.putArray("contextTaskRefs");primary.forEach(s.putArray("primaryRecordRefs")::add);primary.forEach(s.putArray("readableRecordRefs")::add);context.forEach(s.putArray("contextRecordRefs")::add);context.forEach(s.putArray("readableContextRecordRefs")::add);s.putArray("blockedRecordRefs");s.putArray("gaps");
 }
 static OntologyNativeReadingHandoff.VerifiedNativeHandoff handoff()throws Exception {
  var template=OntologyActualUseApplicabilityTest.completeEntity();var input=(ObjectNode)template.path("input");var directory=N.objectNode().put("schemaVersion","ontology-issue-guided-native-handoff").put("sourceKey","source:neutral");var rows=directory.putArray("records");var tasks=directory.putArray("tasks");
  Map<String,String> owners=new LinkedHashMap<>();owners.put("old:a","local:parent");owners.put("new:b","local:new");owners.put("new:c","local:new");owners.put("sibling:d","local:new");owners.put("omitted:e","local:other");owners.put("unassigned:f","local:unassigned");Map<String,Integer> positions=new HashMap<>();
  var provenance=N.objectNode();var auth=provenance.putObject("taskAuthentication");var packet=N.objectNode();packet.set("sourceUnits",input.path("sourceUnits").deepCopy());packet.set("codeUnits",input.path("codeUnits").deepCopy());var taskUnits=packet.putObject("taskCodeUnits");var aliases=packet.putObject("taskSourceAliases");
  for(var e:owners.entrySet()){var r=rows.addObject().put("recordRef",e.getKey()).put("category","entities").put("recordValidationState","VALID_FOR_REVIEW");r.putArray("issues");r.set("nativeValue",input.at("/records/0/value").deepCopy());int pos=positions.merge(e.getValue(),1,Integer::sum)-1;r.putObject("nativeRef").put("taskRef",e.getValue()).put("category","entities").put("path","/ontology/entities/"+pos);}
  for(String task:new LinkedHashSet<>(owners.values())){var t=tasks.addObject().put("taskRef",task);var context=((ObjectNode)input.at("/taskContexts/local:neutral")).deepCopy();context.remove("businessUses");t.set("readingContext",context);auth.putObject(task).put("readable",true);var refs=taskUnits.putArray(task);for(JsonNode unit:packet.path("codeUnits"))refs.add(unit.path("unitRef"));aliases.set(task,template.at("/sourceMap/nativeSourceAliases/local:neutral").deepCopy());}
  provenance.put("directorySha256",OntologyActualUseReadbackTest.hash(directory)).put("sourcePacketSha256",OntologyActualUseReadbackTest.hash(packet));
  Class<?> f=Class.forName("org.sourceanalysis.app.analysis.interpretation.ontology.OntologyT09T11Fixture");Method material=f.getDeclaredMethod("materialInput");material.setAccessible(true);var evidence=(org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput)material.invoke(null);
  var ctor=OntologyNativeReadingHandoff.VerifiedNativeHandoff.class.getDeclaredConstructors()[0];ctor.setAccessible(true);return (OntologyNativeReadingHandoff.VerifiedNativeHandoff)ctor.newInstance(evidence.independentlySelectedBasis(),directory,packet,provenance,List.of(),Path.of("."));
 }
}
