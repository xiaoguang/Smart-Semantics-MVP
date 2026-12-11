package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import org.junit.jupiter.api.Test;

class OntologySecondReadingScopePlannerTest {
  private static final JsonNodeFactory N=JsonNodeFactory.instance;

  @Test void businessPrimaryKeepsTechnicalEvidenceWithoutAskingItForBusinessIdentity() throws Exception {
    ObjectNode plan=N.objectNode().put("schemaVersion","neutral-scope-plan");var scopes=plan.putArray("scopes");
    var mixed=scopes.addObject().put("scopeRef","scope:business");
    mixed.putArray("primaryRecordRefs").add("record:amount").add("record:query").add("record:algorithm");
    mixed.putArray("readableRecordRefs").add("record:amount").add("record:query").add("record:algorithm");
    mixed.putArray("contextRecordRefs").add("record:owner");mixed.putArray("readableContextRecordRefs").add("record:owner");
    mixed.putArray("blockedRecordRefs");mixed.putArray("nonAdoptableRecordRefs").add("record:algorithm");
    var technical=scopes.addObject().put("scopeRef","scope:technical");
    technical.putArray("primaryRecordRefs").add("record:branch");technical.putArray("readableRecordRefs").add("record:branch");
    for(String field:java.util.List.of("contextRecordRefs","readableContextRecordRefs","blockedRecordRefs","nonAdoptableRecordRefs"))technical.putArray(field);
    ObjectNode directory=N.objectNode();var records=directory.putArray("records");
    for(String name:java.util.List.of("amount","query","algorithm","owner","branch"))records.addObject().put("recordRef","record:"+name);
    var before=plan.deepCopy();
    var method=OntologySecondReadingScopePlanner.class.getDeclaredMethod("businessReviewResponsibilities",ObjectNode.class,ObjectNode.class,java.util.Set.class);
    method.setAccessible(true);
    var result=(ObjectNode)method.invoke(null,plan,directory,java.util.Set.of("record:amount","record:owner"));
    assertThat(plan).isEqualTo(before);
    assertThat(result.at("/scopes/0/primaryRecordRefs").toString()).isEqualTo("[\"record:amount\"]");
    assertThat(result.at("/scopes/0/auxiliaryPrimaryRecordRefs").toString()).isEqualTo("[\"record:query\",\"record:algorithm\"]");
    assertThat(result.at("/scopes/0/readableContextRecordRefs").toString()).isEqualTo("[\"record:owner\",\"record:query\",\"record:algorithm\"]");
    assertThat(result.at("/scopes/0/readingRecordOrder").toString()).isEqualTo("[\"record:amount\",\"record:query\",\"record:algorithm\",\"record:owner\"]");
    assertThat(result.at("/scopes/1/primaryRecordRefs")).isEmpty();
    assertThat(result.at("/scopes/1/auxiliaryPrimaryRecordRefs").toString()).isEqualTo("[\"record:branch\"]");
    assertThat(result.at("/scopes/1/readableContextRecordRefs")).isEmpty();
    assertThat(result.path("primaryReviewRole").asText()).isEqualTo("BUSINESS_DEFINITION");
    assertThat(result.path("businessPrimaryMemberCount").asInt()).isEqualTo(1);
    assertThat(result.path("auxiliaryPrimaryMemberCount").asInt()).isEqualTo(3);
    assertThat(result.path("businessScopeCount").asInt()).isEqualTo(1);
    var bad=directory.deepCopy();((ArrayNode)bad.path("records")).remove(0);
    assertThatThrownBy(()->method.invoke(null,plan,bad,java.util.Set.of("record:amount","record:owner"))).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test void semanticDependencyErrorsRemainReadableButCannotBeAdopted() throws Exception {
    ObjectNode plan=N.objectNode();var scope=plan.putArray("scopes").addObject();
    scope.putArray("primaryRecordRefs").add("record:a").add("record:b");
    scope.putArray("contextRecordRefs");scope.putArray("blockedRecordRefs").add("record:a");
    scope.putArray("gaps").addObject().put("recordRef","record:a").put("reason","DEPENDENCY_NOT_SELECTED");
    ObjectNode directory=N.objectNode();var rows=directory.putArray("records");
    var a=rows.addObject().put("recordRef","record:a");a.putObject("nativeRef").put("taskRef","task:a");a.putArray("dependencyRefs");
    var b=rows.addObject().put("recordRef","record:b");b.putObject("nativeRef").put("taskRef","task:b");b.putArray("dependencyRefs");
    ObjectNode authority=N.objectNode();authority.putObject("taskAuthentication").putObject("task:a").put("readable",true);
    authority.withObject("/taskAuthentication").putObject("task:b").put("readable",false);
    java.lang.reflect.Method method;
    try {method=OntologySecondReadingScopePlanner.class.getDeclaredMethod("applySourceReadingBoundary",ObjectNode.class,ObjectNode.class,ObjectNode.class);}
    catch(NoSuchMethodException absent){throw new AssertionError("Bad typed references must not prevent authentic records being read for correction",absent);}
    method.setAccessible(true);method.invoke(null,plan,directory,authority);
    assertThat(scope.path("readableRecordRefs").toString()).isEqualTo("[\"record:a\"]");
    assertThat(scope.path("blockedRecordRefs").toString()).isEqualTo("[\"record:b\"]");
    assertThat(scope.path("nonAdoptableRecordRefs").toString()).isEqualTo("[\"record:a\",\"record:b\"]");
    assertThat(scope.path("state").asText()).isEqualTo("PREPARED_WITH_GAPS");
  }
}
