package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.sourceanalysis.app.analysis.inventory.*;
import org.sourceanalysis.app.analysis.knowledge.OntologyReviewedComposition;
import org.sourceanalysis.app.artifact.*;

/** Actual saved-answer replay gate; does not claim to authenticate a formal publication. */
@EnabledIfSystemProperty(named="atomic.fixture",matches=".+")
class OntologyScopedAtomicReplayIntegrationTest {
  static final CanonicalJsonCodec JSON=new CanonicalJsonCodec();
  record Fixture(ObjectNode before,ObjectNode input,ObjectNode jobs,VerifiedSourceTextSet sources){}
  @Test void realSavedPairsFoldFromFormalV28WithoutUsingExperimentalCatalog()throws Exception{
    var f=fixture();var result=project(f,f.input(),f.jobs());var layer=result.path("scopedRelations");
    assertThat(layer.path("adoptedItems")).hasSize(4);
    assertThat(layer.path("facets").findValuesAsText("disposition").stream().filter("ADOPTED"::equals).count()).isEqualTo(15);
    assertThat(layer.path("boundaryDecisions")).hasSize(2);assertThat(layer.path("explanationSupplements")).hasSize(1);
    assertThat(layer.path("repairDispositions")).hasSize(13);
    assertThat(layer.path("repairDispositions")).allSatisfy(x->assertThat(x.path("state").asText()).isEqualTo("RESOLVED_AND_ADOPTED"));
    var a=f.before().deepCopy();var b=result.deepCopy();a.remove("scopedRelations");b.remove("scopedRelations");assertThat(b).isEqualTo(a);
    assertThat(layer.path("atomicIsolations")).hasSize(2);
    assertThat(f.input().path("savedRepairPairs").get(0).path("correction").path("responseUtf8Base64")).isNotNull();
  }
  @Test void changedReviewJobRawOriginOrObjectPreimageIsRejected()throws Exception{
    var f=fixture();var jobs=f.jobs().deepCopy();((ObjectNode)jobs.elements().next()).put("reviewRequestSha256","0".repeat(64));
    assertThatThrownBy(()->project(f,f.input(),jobs)).isInstanceOf(IllegalArgumentException.class);
    var input=f.input().deepCopy();((ObjectNode)input.at("/savedRepairPairs/0/correction")).put("responseSha256","0".repeat(64));
    var changed=input;assertThatThrownBy(()->project(f,changed,f.jobs())).isInstanceOf(IllegalArgumentException.class);
    input=f.input().deepCopy();((ObjectNode)input.path("objectPreimages")).put(input.path("objectPreimages").fieldNames().next(),"0".repeat(64));var bad=input;
    assertThatThrownBy(()->project(f,bad,f.jobs())).isInstanceOf(IllegalArgumentException.class);
  }
  @Test void declaredPairDependenciesDetermineOrderAndMissingPairIsRejected()throws Exception{
    var f=fixture();var reversed=f.input().deepCopy();var a=(ArrayNode)reversed.path("savedRepairPairs");var first=a.remove(0);a.add(first);
    assertThat(project(f,reversed,f.jobs())).isEqualTo(project(f,f.input(),f.jobs()));
    a.remove(1);assertThatThrownBy(()->project(f,reversed,f.jobs())).isInstanceOf(IllegalArgumentException.class);
    var cycle=f.input().deepCopy();((ArrayNode)cycle.at("/savedRepairPairs/0/dependsOnPairIds")).add(cycle.at("/savedRepairPairs/1/pairId").asText());
    assertThatThrownBy(()->project(f,cycle,f.jobs())).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("REPAIR_DEPENDENCY_CYCLE");
  }
  @Test void reviewMenuCannotDescribeADifferentValueFromItsActualProposal()throws Exception{
    for(int pairIndex:new int[]{0,1}){
      var f=fixture();var input=f.input().deepCopy();var jobs=f.jobs().deepCopy();ObjectNode pair=(ObjectNode)input.at("/savedRepairPairs/"+pairIndex),row=(ObjectNode)pair.path("review");
      var request=decoded(row,"request");String pointer=pairIndex==0?"/input/targetMenu/0/value":"/input/atoms/0/value";
      ((ObjectNode)request.at(pointer)).put("foreignClaim","not the actual proposal value");putTransport(row,"request",request);
      var started=decoded(row,"started");started.put("actualRequestSha256",row.path("requestSha256").asText());putTransport(row,"started",started);
      ((ObjectNode)jobs.path(pair.path("pairId").asText())).put("reviewRequestSha256",row.path("requestSha256").asText());
      assertThatThrownBy(()->project(f,input,jobs)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("REVIEW_TARGET_MENU");
    }
  }
  @Test void exactAcceptedMenuAndIndependentReviewGenerationCannotBeSubstituted()throws Exception{
    var f=fixture();var input=f.input().deepCopy();var jobs=f.jobs().deepCopy();var pair=(ObjectNode)input.at("/savedRepairPairs/1");var row=(ObjectNode)pair.path("correction");var request=decoded(row,"request");
    ((ObjectNode)request.at("/input/acceptedRecords/1/claim")).put("foreignClaim","not the accepted prefix");rebindRequest(row,request);
    ((ObjectNode)jobs.path(pair.path("pairId").asText())).put("correctionRequestSha256",row.path("requestSha256").asText());
    assertThatThrownBy(()->project(f,input,jobs)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("REPAIR_ACCEPTED_MENU_PREIMAGE");
    var same=f.input().deepCopy();var sameJobs=f.jobs().deepCopy();var samePair=(ObjectNode)same.at("/savedRepairPairs/1");var reviewRow=(ObjectNode)samePair.path("review");var sameRequest=decoded(reviewRow,"request");String task=decoded((ObjectNode)samePair.path("correction"),"request").path("taskId").asText();sameRequest.put("taskId",task);rebindRequest(reviewRow,sameRequest);
    var terminal=decoded(reviewRow,"terminal");terminal.put("taskId",task);putTransport(reviewRow,"terminal",terminal);var started=decoded(reviewRow,"started");started.put("taskId",task);putTransport(reviewRow,"started",started);
    ((ObjectNode)sameJobs.path(samePair.path("pairId").asText())).put("reviewRequestSha256",reviewRow.path("requestSha256").asText());
    assertThatThrownBy(()->project(f,same,sameJobs)).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("REPAIR_REVIEW_JOB_BINDING");
  }
  static void rebindRequest(ObjectNode row,ObjectNode request){putTransport(row,"request",request);var started=decoded(row,"started");started.put("actualRequestSha256",row.path("requestSha256").asText());putTransport(row,"started",started);}

  @Test void reconstructedPublicViewPassesTheRealPublisherSafetyGate()throws Exception{
    var f=fixture();var result=project(f,f.input(),f.jobs());
    var gate=org.sourceanalysis.app.analysis.knowledge.OntologyCatalogPublisher.class.getDeclaredMethod("requireCurrentPublicSafety",JsonNode.class,String.class);gate.setAccessible(true);
    try{gate.invoke(null,result,"");}catch(InvocationTargetException e){if(e.getCause()instanceof Exception x)throw x;throw e;}
  }

  static ObjectNode decoded(ObjectNode row,String field){return(ObjectNode)JSON.parseStrictJson(ImmutableBytes.copyOf(Base64.getDecoder().decode(row.path(field+"Utf8Base64").asText())));}
  static void putTransport(ObjectNode row,String field,ObjectNode value){byte[] b=JSON.encodeCanonical(value).copyToByteArray();row.put(field+"Sha256",org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport.sha256Hex(b)).put(field+"Utf8Base64",Base64.getEncoder().encodeToString(b));}

  static ObjectNode project(Fixture f,ObjectNode input,ObjectNode jobs)throws Exception{
    try{var m=OntologyReviewedComposition.class.getDeclaredMethod("projectSavedRepairs",ObjectNode.class,ObjectNode.class,VerifiedSourceTextSet.class,ObjectNode.class);m.setAccessible(true);return(ObjectNode)m.invoke(null,f.before(),input,f.sources(),jobs);}
    catch(NoSuchMethodException e){throw new AssertionError("saved atomic pair consumer missing",e);}
    catch(InvocationTargetException e){if(e.getCause()instanceof RuntimeException x)throw x;throw e;}
  }
  static Fixture fixture()throws Exception{
    Path root=Path.of(System.getProperty("atomic.fixture"));var input=read(root.resolve("replay-input.json"));var meta=read(root.resolve("fixture-metadata.json"));
    var base=read(Path.of(meta.path("baseCatalog").asText()));var docs=new ArrayList<VerifiedSourceTextDocument>();var seen=new HashSet<String>();
    for(var u:input.path("sourceUnits"))if(seen.add(u.path("relativePath").asText())){
      String h=u.path("sourceSha256").asText(),p=u.path("relativePath").asText();byte[] b=Files.readAllBytes(Path.of(meta.path("sourceBlobs").asText()).resolve(h));
      docs.add(new VerifiedSourceTextDocument(ArtifactId.parse("source-file:"+h),p,"100644","text/plain",b.length,Sha256Digest.parse(h),ImmutableBytes.copyOf(b)));
    }
    var digest=Sha256Digest.parse("b".repeat(64));var ref=new ArtifactReference(ArtifactId.parse("source-ref:"+digest.value()),digest);
    var controls=new ArtifactControls(digest,digest,digest,null,new ArtifactPolicyRegistryReference(ArtifactId.parse("artifact-policy-registry:"+digest.value()),digest));
    var sources=new VerifiedSourceTextSet(input.path("sourceSnapshotId").asText(),"COMPLETE_CAPTURE",true,ref,ref,ref,controls,docs);
    return new Fixture((ObjectNode)base.path("derivedView"),input,read(root.resolve("expected-review-jobs.json")),sources);
  }
  static ObjectNode read(Path p)throws Exception{return(ObjectNode)JSON.parseStrictJson(ImmutableBytes.copyOf(Files.readAllBytes(p)));}
}
