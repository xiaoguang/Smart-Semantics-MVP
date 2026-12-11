package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.util.*;
import java.lang.reflect.*;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Only physical selection correspondence, never ontology sameness or business adoption. */
class OntologySharedSelectionOriginTest {
 static final JsonNodeFactory N=JsonNodeFactory.instance;static final CanonicalJsonCodec JSON=new CanonicalJsonCodec();
 static ArrayNode match(ObjectNode a,ObjectNode b)throws Exception {
  Method m=OntologyNativeReadingHandoff.class.getDeclaredMethod("matchingSourceSelectionOrigins",String.class,ObjectNode.class,String.class,ObjectNode.class);m.setAccessible(true);
  return (ArrayNode)m.invoke(null,"local:one",a,"local:two",b);
 }
 @Test void selectionAliasesMayDifferAndParentHttpOperationsMustRemainDistinct()throws Exception {
  var a=prepared("local:one","K1","GET");var b=prepared("local:two","K9","POST");
  assertThat(match(a,b)).hasSize(1);assertThat(match(a,b).at("/0/leftSelectionRef").asText()).isEqualTo("K1");assertThat(match(a,b).at("/0/rightSelectionRef").asText()).isEqualTo("K9");
 }
 @Test void locationPageVersionOrOrderedArgumentsCannotBeBorrowed()throws Exception {
  var a=prepared("local:one","K1","GET");var b=prepared("local:two","K9","POST");
  ((ObjectNode)b.at("/sourceMap/aliases/selections/0")).put("original","views/Choice.vue:direct:999");assertThat(match(a,b)).isEmpty();
  b=prepared("local:two","K9","POST");((ObjectNode)b.at("/sourceMap/sourceLocators/0")).put("sha256","b".repeat(64));assertThat(match(a,b)).isEmpty();
  b=prepared("local:two","K9","POST");var input=input("local:two","K9","POST");((ObjectNode)input.withArray("selectionInventory").get(0)).withArray("actualArguments").removeAll().add("'open'").add("'device'");b.with("request").put("untrustedInputBase64",Base64.getEncoder().encodeToString(JSON.encodeCanonical(input).copyToByteArray()));assertThat(match(a,b)).isEmpty();
 }
 static ObjectNode prepared(String task,String alias,String method){
  var p=N.objectNode().put("taskRef",task);p.putObject("request").put("untrustedInputBase64",Base64.getEncoder().encodeToString(JSON.encodeCanonical(input(task,alias,method)).copyToByteArray()));
  var map=p.putObject("sourceMap");map.putObject("aliases").putArray("selections").addObject().put("alias",alias).put("original","views/Choice.vue:direct:123").put("pageContext","page:one");map.putArray("sourceLocators").addObject().put("path","views/Choice.vue").put("sha256","a".repeat(64));return p;
 }
 static ObjectNode input(String task,String alias,String method){
  var input=N.objectNode();input.putObject("task").put("taskRef",task);var uses=input.putArray("uses");uses.addObject().put("useRef","U1").put("role","PAGE_OPERATION").put("requestMethod",method);uses.addObject().put("useRef","U2").put("role","SOURCE_SELECTION").put("selectionRef",alias).put("pagePath","views/Choice.vue").put("instanceKey","views/Choice.vue#source").putArray("parentUseRefs").add("U1");
  var selection=input.putArray("selectionInventory").addObject().put("selectionKey",alias).put("kind","DIRECT_CALL").put("candidateState","CANDIDATE");selection.putArray("ownerUseRefs").add("U1");selection.putArray("useRefs").add("U1");selection.putArray("conditions");selection.putArray("formalParameters").add("type").add("status");selection.putArray("actualArguments").add("'device'").add("'open'");var bindings=selection.putArray("argumentBindings");bindings.addObject().put("parameterIndex",0).put("parameterName","type").put("expression","'device'").put("disposition","PASSED");bindings.addObject().put("parameterIndex",1).put("parameterName","status").put("expression","'open'").put("disposition","PASSED");return input;
 }
}
