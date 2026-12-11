package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;

/** Real declaration parser and file-digest seam; no captures, authority or business answer is invented. */
class OntologyNativeRelationSetSavedPairRuntimeTest {
  static final JsonNodeFactory N=JsonNodeFactory.instance;
  static final CanonicalJsonCodec C=new CanonicalJsonCodec();
  @TempDir Path root;
  int sequence;

  static String hash(byte[] bytes){return OntologyPublicationSupport.sha256Hex(bytes);}

  ObjectNode file(String name,ObjectNode value)throws Exception {
    Path path=root.resolve(name).toAbsolutePath();byte[] bytes=C.encodeCanonical(value).copyToByteArray();
    Files.write(path,bytes);return N.objectNode().put("file",path.toString()).put("sha256",hash(bytes));
  }

  static ObjectNode budget(String cohort,int starts) {
    ObjectNode budget=N.objectNode().put("cohortId",cohort.repeat(64)).put("sourceBasisSha256","8".repeat(64))
        .put("maxStarts",starts).put("maxConcurrency",1);
    budget.putArray("entryIds").add("entry:a").add("entry:b");return budget;
  }

  static ObjectNode capture(String task) {
    return N.objectNode().put("taskRef",task).put("inputFingerprint","3".repeat(64))
        .put("outcomeSha256","4".repeat(64)).put("rawSha256","5".repeat(64))
        .put("responseSha256","6".repeat(64));
  }

  ObjectNode declaration()throws Exception {
    ObjectNode declaration=N.objectNode().put("schemaVersion","ontology-saved-native-relation-set-pairs");
    ObjectNode target=declaration.putArray("targets").addObject().put("recordRef","record:target")
        .put("stableIdentity","1".repeat(64)).put("sourceRun","analysis-run:"+"a".repeat(64))
        .put("expectedCurrentSha256","2".repeat(64));
    target.set("sourceGoal",file("goal.json",N.objectNode()));
    ObjectNode correct=capture("correct:target");correct.set("sourceBudget",budget("a",2));target.set("correct",correct);
    ObjectNode check=capture("check:target").put("sourceRun","analysis-run:"+"b".repeat(64));
    check.set("sourceBudget",budget("b",1));target.set("check",check);return declaration;
  }

  ObjectNode plan(ObjectNode declaration,String target)throws Exception {
    OntologyNativeContinuationRuntimeTest fixture=new OntologyNativeContinuationRuntimeTest();fixture.root=root;
    ObjectNode plan=fixture.plan();plan.set("nativeSavedMethodPairs",file("pairs-"+(sequence++)+".json",declaration));
    plan.putArray("currentRecordTargets").add(target);return plan;
  }

  ObjectNode read(ObjectNode declaration)throws Exception {
    return readPlan(plan(declaration,"record:target"));
  }

  static ObjectNode readPlan(ObjectNode plan)throws Exception {
    Object parsed=OntologyNativeCurrentCampaignTest.parse(plan);
    Method read=OntologyConfiguredRuntime.class.getDeclaredMethod("readNativeSavedMethodDeclaration",parsed.getClass());
    read.setAccessible(true);return (ObjectNode)read.invoke(null,parsed);
  }

  @Test
  void explicitCrossOwnerDeclarationUsesItsExactFilesAndKeepsBothBudgetDescriptors()throws Exception {
    ObjectNode declaration=declaration();
    assertThatCode(()->read(declaration)).doesNotThrowAnyException();
    assertThat(read(declaration)).isEqualTo(declaration);
    assertThat(declaration.at("/targets/0/sourceRun")).isNotEqualTo(declaration.at("/targets/0/check/sourceRun"));
    assertThat(declaration.at("/targets/0/correct/sourceBudget/maxStarts").asInt()).isEqualTo(2);
    assertThat(declaration.at("/targets/0/check/sourceBudget/maxStarts").asInt()).isEqualTo(1);
    assertThat(declaration.at("/targets/0").has("sourceReport")).isFalse();
  }

  ObjectNode legacyDeclaration()throws Exception {
    ObjectNode declaration=declaration().put("schemaVersion","ontology-saved-native-method-pairs");
    ObjectNode target=(ObjectNode)declaration.at("/targets/0"),correct=(ObjectNode)target.path("correct"),check=(ObjectNode)target.path("check");
    target.set("sourceBudget",correct.remove("sourceBudget"));
    check.remove(List.of("sourceRun","sourceBudget"));
    target.set("sourceReport",file("report.json",N.objectNode()));return declaration;
  }

  @Test
  void historicalNineFieldPairsStayStrictAndAreNotReinterpretedAsCrossOwnerPairs()throws Exception {
    ObjectNode old=legacyDeclaration();assertThat(read(old)).isEqualTo(old);
    ObjectNode missing=old.deepCopy();((ObjectNode)missing.at("/targets/0")).remove("sourceReport");
    assertThatThrownBy(()->read(missing)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode mixed=declaration();((ObjectNode)mixed.at("/targets/0"))
        .set("sourceReport",file("fabricated-report.json",N.objectNode()));
    assertThatThrownBy(()->read(mixed)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode mislabeled=declaration().put("schemaVersion","ontology-saved-native-method-pairs");
    assertThatThrownBy(()->read(mislabeled)).hasRootCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void missingOrInventedRoleFieldsAndMalformedCaptureIdentitiesAreRejected()throws Exception {
    for(String role:List.of("correct","check")) {
      ObjectNode missing=declaration();((ObjectNode)missing.at("/targets/0/"+role)).remove("sourceBudget");
      assertThatThrownBy(()->read(missing)).hasRootCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode extra=declaration();((ObjectNode)extra.at("/targets/0/"+role)).put("accepted",true);
      assertThatThrownBy(()->read(extra)).hasRootCauseInstanceOf(IllegalArgumentException.class);
      for(String field:List.of("inputFingerprint","outcomeSha256","rawSha256","responseSha256")) {
        ObjectNode bad=declaration();((ObjectNode)bad.at("/targets/0/"+role)).put(field,"not-a-digest");
        assertThatThrownBy(()->read(bad)).hasRootCauseInstanceOf(IllegalArgumentException.class);
      }
    }
    ObjectNode wrongOwner=declaration();((ObjectNode)wrongOwner.at("/targets/0/check")).put("sourceRun","not-a-run");
    assertThatThrownBy(()->read(wrongOwner)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode extraOwner=declaration();((ObjectNode)extraOwner.at("/targets/0/correct"))
        .put("sourceRun","analysis-run:"+"a".repeat(64));
    assertThatThrownBy(()->read(extraOwner)).hasRootCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void eachRoleBudgetMustRetainItsExactFiniteDescriptor()throws Exception {
    for(String role:List.of("correct","check")) {
      ObjectNode unknown=declaration();((ObjectNode)unknown.at("/targets/0/"+role+"/sourceBudget")).put("executionAuthorized",true);
      assertThatThrownBy(()->read(unknown)).hasRootCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode unsorted=declaration();((ObjectNode)unsorted.at("/targets/0/"+role+"/sourceBudget"))
          .putArray("entryIds").add("entry:b").add("entry:a");
      assertThatThrownBy(()->read(unsorted)).hasRootCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode zero=declaration();((ObjectNode)zero.at("/targets/0/"+role+"/sourceBudget")).put("maxConcurrency",0);
      assertThatThrownBy(()->read(zero)).hasRootCauseInstanceOf(IllegalArgumentException.class);
      ObjectNode overflow=declaration();((ObjectNode)overflow.at("/targets/0/"+role+"/sourceBudget"))
          .put("maxStarts",java.math.BigInteger.ONE.shiftLeft(64));
      assertThatThrownBy(()->read(overflow)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void duplicateTargetsDifferentCorrectOwnersAndMismatchedCurrentSelectionAreRejected()throws Exception {
    ObjectNode duplicate=declaration();duplicate.withArray("targets").add(duplicate.at("/targets/0").deepCopy());
    assertThatThrownBy(()->read(duplicate)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode owners=declaration();ObjectNode second=((ObjectNode)owners.at("/targets/0")).deepCopy()
        .put("recordRef","record:other").put("sourceRun","analysis-run:"+"c".repeat(64));
    owners.withArray("targets").add(second);ObjectNode plan=plan(owners,"record:other");
    plan.withArray("currentRecordTargets").add("record:target");
    assertThatThrownBy(()->readPlan(plan)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode mismatch=plan(declaration(),"record:unrelated");
    assertThatThrownBy(()->readPlan(mismatch)).hasRootCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void originalGoalAndDeclarationBytesMustMatchTheDeclaredPhysicalDigests()throws Exception {
    ObjectNode declaration=declaration(),plan=plan(declaration,"record:target");
    Files.writeString(Path.of(declaration.at("/targets/0/sourceGoal/file").asText()),"{\"changed\":true}");
    assertThatThrownBy(()->readPlan(plan)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    ObjectNode wrongDigest=plan(declaration(),"record:target");
    ((ObjectNode)wrongDigest.path("nativeSavedMethodPairs")).put("sha256","0".repeat(64));
    assertThatThrownBy(()->readPlan(wrongDigest)).hasRootCauseInstanceOf(IllegalArgumentException.class);
  }
}
