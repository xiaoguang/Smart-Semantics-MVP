package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import org.junit.jupiter.api.Test;

class OntologyNativeEndpointProjectionTest {
  private static final JsonNodeFactory N=JsonNodeFactory.instance;
  @Test void usesExactIssuedKeysAndDirectionWithoutChangingTheAnswer() throws Exception {
    ObjectNode context=N.objectNode(), response=N.objectNode();
    var left=ref("left-task",0);var right=ref("right-task",1);
    context.putObject("entityAliases").set("alias-a",left);
    ((ObjectNode)context.path("entityAliases")).set("alias-b",right);
    var scope=context.putObject("endpointScopes").putObject("pair/one");
    scope.putObject("leftDefinitions").set("alias-a",left);
    scope.putObject("rightDefinitions").set("alias-b",right);
    var binding=response.putObject("linkResults").putObject("pair/one").putArray("bindings").addObject()
      .put("leftEntityKey","alias-a").put("rightEntityKey","alias-b");
    var value=binding.putObject("relation").put("direction","SECOND_TO_FIRST");
    var before=response.deepCopy();
    ObjectNode projected=project("/linkResults/pair~1one/bindings/0/relation",value,response,context);
    assertThat(projected.path("fromEntityRef")).isEqualTo(right);
    assertThat(projected.path("toEntityRef")).isEqualTo(left);
    assertThat(response).isEqualTo(before);
    binding.put("leftEntityKey","alias-b");
    assertThatThrownBy(()->project("/linkResults/pair~1one/bindings/0/relation",value,response,context))
      .hasCauseInstanceOf(IllegalArgumentException.class);
  }
  @Test void sourceComparisonUsesCandidateAndCurrentNotGlobalAliasOrder() throws Exception {
    ObjectNode context=N.objectNode(),response=N.objectNode();var candidate=ref("candidate",0);var current=ref("current",0);
    var aliases=context.putObject("entityAliases");aliases.set("z",candidate);aliases.set("a",current);
    var scope=context.putObject("endpointScopes").putObject("comparison");
    scope.putObject("candidateDefinitions").set("z",candidate);scope.putObject("currentDefinitions").set("a",current);
    var binding=response.putObject("comparisons").putObject("comparison").putArray("bindings").addObject()
      .put("sourceEntityKey","z").put("currentEntityKey","a");
    var value=binding.putObject("relation").put("direction","FIRST_TO_SECOND");
    var projected=project("/comparisons/comparison/bindings/0/relation",value,response,context);
    assertThat(projected.path("fromEntityRef")).isEqualTo(candidate);
    assertThat(projected.path("toEntityRef")).isEqualTo(current);
    ((ObjectNode)context.path("entityAliases")).set("z",current);
    assertThatThrownBy(()->project("/comparisons/comparison/bindings/0/relation",value,response,context))
      .hasCauseInstanceOf(IllegalArgumentException.class);
  }
  @Test void compactSavedSessionsMustStillBindEveryActualTaskAndQuestion() throws Exception {
    var full=N.arrayNode();var session=full.addObject().put("sessionRef","scope:one");
    session.putArray("questionRefs").add("q:one");
    var row=session.putArray("readings").addObject();row.putObject("outcome").put("taskKey","actual-task");
    row.put("privateDetail","retained only in journal");
    var compact=N.arrayNode();var saved=compact.addObject().put("sessionRef","scope:one");
    saved.putArray("questionRefs").add("q:one");saved.putArray("readings").addObject().put("taskKey","actual-task");
    java.lang.reflect.Method method;
    try{method=OntologyReviewedComposition.class.getDeclaredMethod("nativeSessionClaimsMatch",com.fasterxml.jackson.databind.JsonNode.class,com.fasterxml.jackson.databind.JsonNode.class);}
    catch(NoSuchMethodException e){throw new AssertionError("Native readback must authenticate compact session claims without duplicating raw answers",e);}
    method.setAccessible(true);
    assertThat(method.invoke(null,full,full)).isEqualTo(true);
    assertThat(method.invoke(null,full,compact)).isEqualTo(true);
    ((ObjectNode)saved.path("readings").get(0)).put("taskKey","different-task");
    assertThat(method.invoke(null,full,compact)).isEqualTo(false);
    ((ObjectNode)saved.path("readings").get(0)).put("taskKey","actual-task");
    saved.putArray("questionRefs").add("different-question");
    assertThat(method.invoke(null,full,compact)).isEqualTo(false);
  }

  @Test void compactDirectionReadbackKeepsTheOriginalPairAndAllOtherRawFields() throws Exception {
    ObjectNode context = directionContext();
    ObjectNode relation = N.objectNode().put("direction", "FIRST_TO_SECOND").put("meaning", "fixture");
    relation.putObject("cardinality").put("state", "UNREVIEWED");
    ObjectNode before = relation.deepCopy();
    ObjectNode forward = projectCompact(context, relation);
    assertThat(forward.path("fromEntityRef")).isEqualTo(context.path("firstRef"));
    assertThat(forward.path("toEntityRef")).isEqualTo(context.path("secondRef"));
    assertThat(relation).isEqualTo(before);
    relation.put("direction", "SECOND_TO_FIRST");
    ObjectNode reverse = projectCompact(context, relation);
    assertThat(reverse.path("fromEntityRef")).isEqualTo(context.path("secondRef"));
    assertThat(reverse.path("toEntityRef")).isEqualTo(context.path("firstRef"));
    assertThat(relation.path("cardinality")).isEqualTo(before.path("cardinality"));
    ObjectNode drift = context.deepCopy(); drift.put("firstAlias", "different");
    assertThatThrownBy(() -> projectCompact(drift, relation)).hasCauseInstanceOf(IllegalArgumentException.class);
    relation.put("direction", "UNKNOWN");
    assertThatThrownBy(() -> projectCompact(context, relation)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode directionContext() {
    ObjectNode value = N.objectNode().put("bindingPath", "/comparisons/comparison/bindings/0")
        .put("firstAlias", "candidate").put("secondAlias", "current")
        .put("sourceMapSha256", "a".repeat(64));
    value.set("firstRef", ref("candidate-task", 0)); value.set("secondRef", ref("current-task", 1));
    value.putNull("reference");
    value.put("contextSha256", OntologyPublicationSupport.sha256Hex(
        new org.sourceanalysis.app.artifact.CanonicalJsonCodec().encodeCanonical(value).copyToByteArray()));
    return value;
  }

  @Test void acceptedDirectionUpdatesProjectedEndpointsWithoutUpgradingUnreviewedFields() throws Exception {
    ObjectNode context = directionContext(), view = N.objectNode();
    view.putArray("origins").addObject().put("recordRef", "candidate-record").set("nativeRef", context.path("firstRef"));
    ((ArrayNode) view.path("origins")).addObject().put("recordRef", "current-record").set("nativeRef", context.path("secondRef"));
    ObjectNode current = N.objectNode().put("id", "relation-record").put("direction", "FIRST_TO_SECOND")
        .put("fromRef", "candidate-record").put("toRef", "current-record");
    current.putObject("cardinality").put("state", "UNREVIEWED");
    current.putArray("conditions").add("original condition");
    ObjectNode before = current.deepCopy(), after = N.objectNode().put("direction", "SECOND_TO_FIRST");
    after.set("cardinality", current.path("cardinality").deepCopy());
    after.set("conditions", current.path("conditions").deepCopy());
    ObjectNode wire = N.objectNode().put("schemaVersion", "ontology-native-source-direction-repair-policy")
        .put("recordRef", "relation-record"); wire.set("sourceDirectionContext", context);
    java.lang.reflect.Method method;
    try { method = OntologyReviewedComposition.class.getDeclaredMethod("projectNativeSourceDirectionAfter",
        ObjectNode.class, ObjectNode.class, ObjectNode.class, ObjectNode.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("Accepted raw direction must update the projected current endpoints", missing); }
    method.setAccessible(true);
    ObjectNode projected = (ObjectNode) method.invoke(null, current, after, wire, view);
    assertThat(projected.path("fromRef").asText()).isEqualTo("current-record");
    assertThat(projected.path("toRef").asText()).isEqualTo("candidate-record");
    assertThat(projected.path("cardinality")).isEqualTo(before.path("cardinality"));
    assertThat(projected.path("conditions")).isEqualTo(before.path("conditions"));
    assertThat(projected.has("fromEntityRef")).isFalse();
    assertThat(current).isEqualTo(before);
    ((ArrayNode) view.path("origins")).remove(1);
    java.lang.reflect.Method checked = method;
    assertThatThrownBy(() -> checked.invoke(null, current, after, wire, view)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static ObjectNode projectCompact(ObjectNode context, ObjectNode relation) throws Exception {
    java.lang.reflect.Method method;
    try { method = OntologyNativeReadingHandoff.class.getMethod("projectSourceDirectionEndpoints", ObjectNode.class, ObjectNode.class); }
    catch (NoSuchMethodException missing) { throw new AssertionError("Direction-only repairs need the original-pair readback", missing); }
    return (ObjectNode) method.invoke(null, context, relation);
  }

  private static ObjectNode ref(String task,int position){return N.objectNode().put("taskRef",task).put("category","entities").put("path","/ontology/entities/"+position);}
  private static ObjectNode project(String path,ObjectNode value,ObjectNode response,ObjectNode context)throws Exception{
    java.lang.reflect.Method m;
    try{m=OntologyNativeReadingHandoff.class.getDeclaredMethod("projectDirectionOnlyEndpoints",String.class,ObjectNode.class,ObjectNode.class,ObjectNode.class);}
    catch(NoSuchMethodException e){throw new AssertionError("Direction-only relations need exact issued endpoint projection",e);}
    m.setAccessible(true);return(ObjectNode)m.invoke(null,path,value,response,context);
  }
}
