package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.inventory.*;
import org.sourceanalysis.app.artifact.*;

class OntologyScopedAtomicSourceMenuTest {
  @Test void twoStatementsWithSameTextRemainAddressableAndCannotCrossStatementRange() {
    var result=menu(xml(),null);assertThat(result.path("codeUnits")).hasSize(2);
    assertThat(result.at("/codeUnits/0/unitRef")).isNotEqualTo(result.at("/codeUnits/1/unitRef"));
    assertThat(result.at("/codeUnits/0/endLine").asInt()).isLessThan(result.at("/codeUnits/1/startLine").asInt());
  }
  @Test void sourceHashDriftRejectedAndCrLfUnicodeBodyIsPreserved() {
    assertThatThrownBy(()->menu(xml(),"0".repeat(64))).isInstanceOf(IllegalArgumentException.class);
    var body="保存(\"😀\");\r\n下一行();";
    assertThat(menu(body,null).at("/sourceUnits/0/text").asText()).isEqualTo(body);
  }
  @Test void externalEntityIsNeverResolved() {
    assertThatThrownBy(()->menu("<?xml version=\"1.0\"?><!DOCTYPE mapper [<!ENTITY x SYSTEM 'file:///no-such-private-file'>]><mapper><select id=\"x\">&x;</select></mapper>",null))
        .isInstanceOf(IllegalArgumentException.class);
  }
  @Test void selectedRangeCannotCrossAnotherStatementEvenWhenTheQuoteTextRepeats()throws Exception{
    var menu=menu(xml(),null);var units=new java.util.LinkedHashMap<String,ObjectNode>();for(var u:menu.path("codeUnits"))units.put(u.path("unitRef").asText(),(ObjectNode)u);
    var bodies=java.util.Map.of("s1",xml());var selected=JsonNodeFactory.instance.arrayNode();selected.addObject().put("unitRef",menu.at("/codeUnits/0/unitRef").asText())
        .put("startLine",4).put("endLine",7);
    var m=OntologyReviewedComposition.class.getDeclaredMethod("resolveAtomicEvidence",com.fasterxml.jackson.databind.JsonNode.class,java.util.Map.class,java.util.Map.class);m.setAccessible(true);
    assertThatThrownBy(()->invoke(m,selected,units,bodies)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("REPAIR_EVIDENCE_RANGE");
    ((ObjectNode)selected.get(0)).put("endLine",4);var result=(ArrayNode)invoke(m,selected,units,bodies);
    assertThat(result.at("/0/quote").asText()).isEqualTo("WHERE depot_id = #{depotId}");assertThat(result.at("/0/statementId").asText()).isEqualTo("list");
  }
  static Object invoke(java.lang.reflect.Method m,Object...args)throws Exception{
    try{return m.invoke(null,args);}catch(InvocationTargetException e){if(e.getCause()instanceof RuntimeException r)throw r;throw e;}
  }

  static String xml(){return "<?xml version=\"1.0\"?>\n<mapper>\n<select id=\"list\">\nWHERE depot_id = #{depotId}\n</select>\n<select id=\"count\">\nWHERE depot_id = #{depotId}\n</select>\n</mapper>";}
  static ObjectNode menu(String text,String declared){
    var f=OntologyReviewedCompositionTest.fixture();var old=f.sources();byte[] bytes=text.getBytes(StandardCharsets.UTF_8);String sha=OntologyReviewedCompositionTest.hash(bytes);
    var doc=new VerifiedSourceTextDocument(ArtifactId.parse("source-file:"+sha),"src/source.xml","100644","text/plain",bytes.length,Sha256Digest.parse(sha),ImmutableBytes.copyOf(bytes));
    var sources=new VerifiedSourceTextSet(old.snapshotId(),old.inventoryScopeKind(),old.repositoryCompletionEligible(),old.capabilityProfileRef(),old.sourceInventoryRef(),old.verifiedSnapshotRef(),old.controls(),List.of(doc));
    var units=JsonNodeFactory.instance.arrayNode();units.addObject().put("id","s1").put("relativePath",doc.path()).put("sourceSha256",declared==null?sha:declared)
        .put("bodySha256",sha).put("lineStart",1).put("lineEnd",text.split("\n",-1).length);
    try{return (ObjectNode)OntologyRefinementSourceMenu.class.getMethod("compileAtomicUnits",VerifiedSourceTextSet.class,ArrayNode.class).invoke(null,sources,units);}
    catch(NoSuchMethodException e){throw new AssertionError("atomic physical menu missing",e);}
    catch(InvocationTargetException e){throw (RuntimeException)e.getCause();}
    catch(ReflectiveOperationException e){throw new AssertionError(e);}
  }
}
