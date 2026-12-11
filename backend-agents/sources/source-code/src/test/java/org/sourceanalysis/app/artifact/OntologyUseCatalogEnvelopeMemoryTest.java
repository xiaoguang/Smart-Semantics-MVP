package org.sourceanalysis.app.artifact;

import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;

/** Transport-only memory and identity checks, not a semantic ontology acceptance fixture. */
class OntologyUseCatalogEnvelopeMemoryTest {
  static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  static final String TYPE = "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG";
  static final String SCHEMA = OntologyUsePublicationContract.semanticSchema("ontology-use-catalog-v2");

  static CanonicalModuleArtifactStore policyStore() {
    var policies=OntologyUsePublicationContract.policies(JSON);
    return (CanonicalModuleArtifactStore) Proxy.newProxyInstance(
        CanonicalModuleArtifactStore.class.getClassLoader(),new Class<?>[]{CanonicalModuleArtifactStore.class},
        (proxy,method,args)-> {
          if(method.getName().equals("resolveArtifactPolicy")) return policies.resolve((ArtifactPolicyKey)args[0]);
          throw new AssertionError("Encoding must not install or reopen a publication");
        });
  }

  @Test void catalogPayloadMatchesTheOldCanonicalBytesAndId() {
    var mapper=new com.fasterxml.jackson.databind.ObjectMapper();
    ObjectNode content=mapper.createObjectNode().put("schemaVersion",SCHEMA).put("sourceKey","neutral-source");
    var nativeTree=content.putObject("nativeManifestV1").put("schemaVersion","ontology-use-task-manifest-v1");
    var task=nativeTree.putArray("tasks").addObject().put("kind","LOCAL");
    task.putObject("recipe").put("unicode","\u4e2d\u6587").putArray("ordered").add("right").add("left").add("right");
    content.putArray("candidateRecords");
    var policy=policyStore().resolveArtifactPolicy(new ArtifactPolicyKey(TYPE,SCHEMA));
    var old=OntologyPublicationSupport.standaloneEnvelope(policy,TYPE,SCHEMA,content);
    var actual=OntologyPublicationSupport.standalonePayload(policyStore(),"ontology-catalog.json",TYPE,SCHEMA,content);
    assertEquals(JSON.encodeCanonical(old),actual.canonicalUtf8());
    assertEquals(old.path("artifactId").asText(),actual.artifactId().value());
    assertEquals(3,content.at("/nativeManifestV1/tasks/0/recipe/ordered").size());
  }

  @Test void storeKeepsFullIdentityAndCanonicalChecksForCatalogCarrier() throws Exception {
    var mapper=new com.fasterxml.jackson.databind.ObjectMapper();
    ObjectNode content=mapper.createObjectNode().put("schemaVersion",SCHEMA);
    content.putObject("nativeManifestV1").putArray("tasks").addObject().put("kind","LOCAL");
    var payload=OntologyPublicationSupport.standalonePayload(policyStore(),"ontology-catalog.json",TYPE,SCHEMA,content);
    var policies=OntologyUsePublicationContract.policies(JSON);
    var policy=policies.resolve(new ArtifactPolicyKey(TYPE,SCHEMA));
    var engine=new AtomicCanonicalPublicationEngine(null,JSON,policies,
        new ArtifactStoreLimits(8,1000000,4000000,16));
    var check=AtomicCanonicalPublicationEngine.class.getDeclaredMethod(
        "validateStandaloneJsonPayload",CanonicalModulePayload.class,CanonicalArtifactPolicy.class);
    check.setAccessible(true);
    assertDoesNotThrow(()->check.invoke(engine,payload,policy));
    ObjectNode changed=(ObjectNode)JSON.parseCanonical(payload.canonicalUtf8());
    changed.put("unapprovedChange",true);
    var tampered=new CanonicalModulePayload(payload.fileName(),TYPE,SCHEMA,payload.artifactId(),
        payload.mediaType(),JSON.encodeCanonical(changed));
    assertThrows(java.lang.reflect.InvocationTargetException.class,()->check.invoke(engine,tampered,policy));
    String original=new String(payload.canonicalUtf8().copyToByteArray(),StandardCharsets.UTF_8);
    for(String bad:java.util.List.of(" "+original,"{\"schemaVersion\":\""+SCHEMA+"\","+original.substring(1))) {
      var malformed=new CanonicalModulePayload(payload.fileName(),TYPE,SCHEMA,payload.artifactId(),
          payload.mediaType(),ImmutableBytes.copyOf(bad.getBytes(StandardCharsets.UTF_8)));
      assertThrows(java.lang.reflect.InvocationTargetException.class,()->check.invoke(engine,malformed,policy));
    }
  }

  @Test void catalogEnvelopeUsesBoundedMemoryForTheSameNestedManifest() throws Exception {
    String cp=System.getProperty("surefire.test.class.path");assertNotNull(cp);
    var child=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
        "-Xmx96m","-cp",cp,CatalogMemoryChild.class.getName()).redirectErrorStream(true).start();
    boolean ended=child.waitFor(60,TimeUnit.SECONDS);
    if(!ended){child.destroyForcibly();child.waitFor(5,TimeUnit.SECONDS);}
    String receipt=new String(child.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
    assertTrue(ended,receipt);assertEquals(0,child.exitValue(),receipt);
    assertTrue(receipt.contains("CATALOG_MEMORY_OK sources=512"),receipt);
  }

  public static final class CatalogMemoryChild {
    public static void main(String[] ignored) throws Exception {
      var fixture=OntologyUseManifestCanonicalStoreContractTest.class.getDeclaredMethod("boundedEnvelopeManifestContent");
      fixture.setAccessible(true);ObjectNode nativeTree=(ObjectNode)fixture.invoke(null);
      var content=new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode().put("schemaVersion",SCHEMA);
      content.set("nativeManifestV1",nativeTree);content.putArray("candidateRecords");
      var payload=OntologyPublicationSupport.standalonePayload(policyStore(),"ontology-catalog.json",TYPE,SCHEMA,content);
      int seen=0;
      try(var stream=payload.canonicalUtf8().openStream();var parser=new com.fasterxml.jackson.core.JsonFactory().createParser(stream)) {
        while(parser.nextToken()!=null) {
          if(parser.currentToken()==com.fasterxml.jackson.core.JsonToken.FIELD_NAME
              && "sharedChineseText".equals(parser.currentName())) {
            parser.nextToken();String actual=parser.getText();
            if(!actual.equals(nativeTree.at("/tasks/0/recipe/sharedChineseText").asText()))throw new AssertionError("Source text changed");
            seen++;
          }
        }
      }
      if(seen!=512||payload.canonicalUtf8().size()<30000000)throw new AssertionError("Missing nested sources");
      System.out.println("CATALOG_MEMORY_OK sources="+seen+" bytes="+payload.canonicalUtf8().size());
    }
  }
}
