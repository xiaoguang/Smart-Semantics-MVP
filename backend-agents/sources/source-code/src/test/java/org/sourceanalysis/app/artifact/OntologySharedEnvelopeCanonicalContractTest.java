package org.sourceanalysis.app.artifact;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract;

/** Proves the new token-wise Store path retains exact canonical transport and artifact identity. */
class OntologySharedEnvelopeCanonicalContractTest {
  @Test
  void sharedCarrierStillRejectsNoncanonicalBytesAndForgedArtifactIdentity() throws Exception {
    var json = new CanonicalJsonCodec();
    var policies = OntologyUsePublicationContract.sharedBodyPolicies(json);
    CanonicalModuleArtifactStore store = (CanonicalModuleArtifactStore) java.lang.reflect.Proxy.newProxyInstance(
        getClass().getClassLoader(), new Class<?>[] {CanonicalModuleArtifactStore.class},
        (proxy, method, args) -> policies.resolve((ArtifactPolicyKey) args[0]));
    String type = "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG";
    String schema = OntologyUsePublicationContract.SHARED_CATALOG_SCHEMA;
    ObjectNode content = JsonNodeFactory.instance.objectNode().put("schemaVersion", schema);
    var shared = content.putObject("sharedTaskManifest");
    shared.put("text", "中文🙂\n\t\\\"").put("integer", Long.MIN_VALUE);
    shared.putArray("tasks").addObject().putArray("ordered").add("second").add("first").add("second");
    var payload = OntologyPublicationSupport.standalonePayload(store, "ontology-catalog.json", type, schema, content);
    var policy = policies.resolve(new ArtifactPolicyKey(type, schema));
    var engine = new AtomicCanonicalPublicationEngine(null, json, policies, new ArtifactStoreLimits(8, 1000000, 4000000, 16));
    var validate = AtomicCanonicalPublicationEngine.class.getDeclaredMethod(
        "validateStandaloneJsonPayload", CanonicalModulePayload.class, CanonicalArtifactPolicy.class);
    validate.setAccessible(true);
    assertDoesNotThrow(() -> validate.invoke(engine, payload, policy));
    var oracle = OntologyPublicationSupport.standaloneEnvelope(policy, type, schema, content);
    assertEquals(json.encodeCanonical(oracle), payload.canonicalUtf8());
    String original = new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    for (String malformed : List.of(" " + original, original + "\n",
        "{\"schemaVersion\":\"" + schema + "\"," + original.substring(1),
        original.replace(Long.toString(Long.MIN_VALUE), "1.0"),
        original.replace("second", "forged"),
        original.replace("中文", "\\u4e2d\\u6587"))) {
      var changed = new CanonicalModulePayload(payload.fileName(), type, schema, payload.artifactId(), payload.mediaType(),
          ImmutableBytes.copyOf(malformed.getBytes(StandardCharsets.UTF_8)));
      assertThrows(java.lang.reflect.InvocationTargetException.class, () -> validate.invoke(engine, changed, policy));
    }
  }
}
