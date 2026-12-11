package org.sourceanalysis.app.analysis.knowledge;

import static org.junit.jupiter.api.Assertions.*;

import java.io.InputStream;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.ArtifactPolicyKey;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Storage-format checks; the logical task graph and business outcome schemas stay unchanged. */
class OntologySharedManifestPublicationTest {
  private static final String RESOURCE =
      "/org/sourceanalysis/app/artifact/policies/ontology-use-shared-body-materials.json";
  private static final String MANIFEST_SCHEMA = "ontology-use-task-manifest-with-shared-source-bodies";
  private static final String CATALOG_SCHEMA = "ontology-use-catalog-with-shared-task-manifest";
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();

  @Test
  void navigationCarrierDispatchKeepsTheExactSemanticOwner() {
    String manifest = "ontology-use-task-manifest-with-shared-materials";
    String catalog = "ontology-use-catalog-with-shared-materials";
    assertTrue(OntologyUsePublicationContract.matchesProducerSchema(
        OntologyUsePublicationContract.PRODUCER, "ontology-use-task-manifest-v2", manifest));
    assertTrue(OntologyUsePublicationContract.matchesProducerSchema(
        OntologyUsePublicationContract.PRODUCER, "ontology-use-catalog-v2", catalog));
    assertFalse(OntologyUsePublicationContract.matchesProducerSchema("v4", "ontology-use-task-manifest-v2", manifest));
    assertFalse(OntologyUsePublicationContract.matchesProducerSchema("v4", "ontology-use-catalog-v2", catalog));
    assertFalse(OntologyUsePublicationContract.matchesProducerSchema(
        OntologyUsePublicationContract.PRODUCER, "ontology-use-task-manifest-v2", catalog));
  }

  @Test
  void sharedNavigationHasItsOwnPolicyAndCannotWidenTheOldBodyOnlyFamily() throws Exception {
    String manifest = "ontology-use-task-manifest-with-shared-materials";
    String catalog = "ontology-use-catalog-with-shared-materials";
    String resource = "/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json";
    try (InputStream input = getClass().getResourceAsStream(resource)) {
      assertNotNull(input, "shared navigation needs its own immutable publication policy");
      var next = CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(input.readAllBytes()), JSON);
      var old = sharedPolicies();
      assertNotEquals(old.reference(), next.reference());
      assertEquals(manifest, next.resolve(new ArtifactPolicyKey(
          OntologyPublicationSupport.MANIFEST_TYPE, manifest)).key().schemaVersion());
      assertEquals(catalog, next.resolve(new ArtifactPolicyKey(
          OntologyCatalogPublisher.CATALOG_TYPE, catalog)).key().schemaVersion());
      assertThrows(RuntimeException.class, () -> old.resolve(new ArtifactPolicyKey(
          OntologyPublicationSupport.MANIFEST_TYPE, manifest)));
      assertThrows(RuntimeException.class, () -> next.resolve(new ArtifactPolicyKey(
          OntologyPublicationSupport.MANIFEST_TYPE, MANIFEST_SCHEMA)));
      assertThrows(RuntimeException.class, () -> next.resolve(new ArtifactPolicyKey(
          OntologyCatalogPublisher.CATALOG_TYPE, CATALOG_SCHEMA)));
    }
  }

  @Test
  void separateSharedPolicyRegistersNewManifestAndCatalogAndKeepsOtherBusinessFormats() throws Exception {
    try (InputStream input = getClass().getResourceAsStream(RESOURCE)) {
      assertNotNull(input, "shared-source-body publication needs its separately authenticated policy");
      ImmutableBytes bytes = ImmutableBytes.copyOf(input.readAllBytes());
      var registry = CanonicalArtifactPolicyRegistry.load(bytes, JSON);
      assertEquals(MANIFEST_SCHEMA, registry.resolve(new ArtifactPolicyKey(
          OntologyPublicationSupport.MANIFEST_TYPE, MANIFEST_SCHEMA)).key().schemaVersion());
      assertEquals(CATALOG_SCHEMA, registry.resolve(new ArtifactPolicyKey(
          OntologyCatalogPublisher.CATALOG_TYPE, CATALOG_SCHEMA)).key().schemaVersion());
      var document = JSON.parseCanonical(bytes);
      Set<String> expected = Set.of(MANIFEST_SCHEMA, CATALOG_SCHEMA,
          OntologyUsePublicationContract.semanticSchema("ontology-use-coverage-v2"),
          OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v2"),
          OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v3"),
          OntologyUsePublicationContract.semanticSchema("ontology-use-admission-v2"),
          OntologyUsePublicationContract.semanticSchema("ontology-use-source-map-v2"));
      Set<String> actual = new java.util.HashSet<>();
      document.path("policies").forEach(policy -> actual.add(policy.path("schemaVersion").asText()));
      assertEquals(expected, actual);
      assertThrows(RuntimeException.class, () -> registry.resolve(new ArtifactPolicyKey(
          OntologyPublicationSupport.MANIFEST_TYPE,
          OntologyUsePublicationContract.semanticSchema("ontology-use-task-manifest-v2"))));
      assertThrows(RuntimeException.class, () -> registry.resolve(new ArtifactPolicyKey(
          OntologyCatalogPublisher.CATALOG_TYPE,
          OntologyUsePublicationContract.semanticSchema("ontology-use-catalog-v2"))));
    }
  }

  @Test
  void sharedScopedPayloadRoundTripsLegacyIdentityAndRejectsMixedCarrier() throws Exception {
    var fixture = OntologyUseManifestThinOwnershipTest.class.getDeclaredMethod("validManifestContent");
    fixture.setAccessible(true);
    var original = org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest.reopen(
        (com.fasterxml.jackson.databind.node.ObjectNode) fixture.invoke(null));
    var shared = shared(original);
    var policies = sharedPolicies();
    var store = policyStore(policies);
    var payload = OntologyPublicationSupport.scopedUseManifestPayload(store, shared, MANIFEST_SCHEMA);
    var document = (com.fasterxml.jackson.databind.node.ObjectNode) JSON.parseCanonical(payload.canonicalUtf8());
    assertFalse(document.has("nativeManifestV1"), "new storage must not expand the legacy manifest");
    assertEquals(MANIFEST_SCHEMA, document.at("/sharedTaskManifest/schemaVersion").asText());
    assertEquals(original.canonicalSha256(), document.path("nativeManifestSha256").asText());
    var reopened = OntologyPublicationSupport.scopedUseManifest(verified(payload, payload.canonicalUtf8()));
    assertEquals(original.canonicalJson(), reopened.canonicalJson());
    assertEquals(original.fingerprint(), reopened.fingerprint());
    assertEquals(original.tasks().stream().map(t -> t.taskRef()).toList(),
        reopened.tasks().stream().map(t -> t.taskRef()).toList());
    document.put("nativeManifestSha256", "0".repeat(64));
    assertThrows(IllegalArgumentException.class, () -> OntologyPublicationSupport.scopedUseManifest(
        verified(payload, JSON.encodeCanonical(document))));
    document.put("nativeManifestSha256", original.canonicalSha256());
    document.set("nativeManifestV1", original.toJson());
    assertThrows(IllegalArgumentException.class, () -> OntologyPublicationSupport.scopedUseManifest(
        verified(payload, JSON.encodeCanonical(document))));
  }

  @org.junit.jupiter.api.io.TempDir java.nio.file.Path temporary;

  @Test
  void formalSharedNavigationStorePreservesIdentityAndFreshReaderOwnsTheNewDictionary() throws Exception {
    var policies = allPolicies(true);
    var controls = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.controls(policies);
    org.sourceanalysis.app.artifact.ModulePublicationReference checkpoint;
    String source, logicalSha;
    int taskCount;
    try (var handle = org.sourceanalysis.app.artifact.RunStoreBootstrap.openForTest(temporary)) {
      var modules = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.stepStore(handle, policies);
      var step05 = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);
      var manifest = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.useManifest(step05);
      var materials = (org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest)
          manifest.getClass().getMethod("asSharedMaterials").invoke(manifest);
      source = manifest.sourceKey(); logicalSha = manifest.canonicalSha256(); taskCount = manifest.tasks().size();
      String nextSchema = "ontology-use-task-manifest-with-shared-materials";
      assertThrows(RuntimeException.class, () -> OntologyPublicationSupport.scopedUseManifestPayload(
          modules, materials, MANIFEST_SCHEMA), "old outer format must reject the new inner dictionary");
      assertThrows(RuntimeException.class, () -> OntologyPublicationSupport.scopedUseManifestPayload(
          modules, shared(manifest), nextSchema), "new outer format must reject the old inner carrier");
      checkpoint = installCheckpoint(modules, controls, materials, 803);
      var reopened = modules.reopen(checkpoint);
      var saved = reopened.payloads().stream().filter(p -> p.descriptor().fileName()
          .equals(OntologyPublicationSupport.MANIFEST_FILE)).findFirst().orElseThrow();
      assertEquals(nextSchema, saved.descriptor().schemaVersion());
      var decoded = OntologyPublicationSupport.scopedUseManifest(saved);
      assertEquals(nextSchema, decoded.storageSchemaVersion());
      assertEquals(manifest.canonicalJson(), decoded.canonicalJson());
      assertEquals(materials.storageSha256(), decoded.storageSha256());
      var graph = OntologyNativeReadingHandoff.authenticateTaskGraph(modules, checkpoint, source, logicalSha).toJson();
      assertEquals(taskCount, graph.path("tasks").size());
      assertFalse(graph.toString().contains("recipe"));
    }
    String metadata = java.util.Base64.getEncoder().encodeToString(
        JSON.encodeCanonical(OntologyPublicationSupport.metadataNode(checkpoint)).copyToByteArray());
    var child = new ProcessBuilder(java.nio.file.Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        "-Xmx96m", "-cp", System.getProperty("surefire.test.class.path"), FreshTaskGraphChild.class.getName(),
        temporary.toString(), metadata, source, logicalSha, Integer.toString(taskCount), "shared-navigation")
        .redirectErrorStream(true).start();
    boolean ended = child.waitFor(45, java.util.concurrent.TimeUnit.SECONDS);
    if (!ended) { child.destroyForcibly(); child.waitFor(5, java.util.concurrent.TimeUnit.SECONDS); }
    String output = new String(child.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
    assertTrue(ended, output); assertEquals(0, child.exitValue(), output);
    assertTrue(output.contains("SHARED_TASK_GRAPH_OK"), output);
  }

  @Test
  void formalStorePublishesBothExactFamiliesAndFreshJvmReadsLogicalTaskIdentity() throws Exception {
    var policies = allPolicies();
    var controls = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.controls(policies);
    org.sourceanalysis.app.artifact.ModulePublicationReference oldCheckpoint, sharedCheckpoint;
    String source, logicalSha;
    int taskCount;
    try (var handle = org.sourceanalysis.app.artifact.RunStoreBootstrap.openForTest(temporary)) {
      var modules = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.stepStore(handle, policies);
      var step05 = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);
      var manifest = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.useManifest(step05);
      source = manifest.sourceKey(); logicalSha = manifest.canonicalSha256(); taskCount = manifest.tasks().size();
      oldCheckpoint = installCheckpoint(modules, controls, manifest, 801);
      sharedCheckpoint = installCheckpoint(modules, controls, shared(manifest), 802);
      var graph = OntologyNativeReadingHandoff.authenticateTaskGraph(modules, sharedCheckpoint, source, logicalSha).toJson();
      assertEquals(taskCount, graph.path("tasks").size());
      assertFalse(graph.toString().contains("recipe"));
      var reopened = modules.reopen(sharedCheckpoint);
      var saved = reopened.payloads().stream().filter(p -> p.descriptor().fileName()
          .equals(OntologyPublicationSupport.MANIFEST_FILE)).findFirst().orElseThrow();
      assertEquals(MANIFEST_SCHEMA, saved.descriptor().schemaVersion());
      assertEquals(manifest.canonicalJson(), OntologyPublicationSupport.scopedUseManifest(saved).canonicalJson());
    }
    for (var checkpoint : java.util.List.of(oldCheckpoint, sharedCheckpoint)) {
      String metadata = java.util.Base64.getEncoder().encodeToString(
          JSON.encodeCanonical(OntologyPublicationSupport.metadataNode(checkpoint)).copyToByteArray());
      var child = new ProcessBuilder(java.nio.file.Path.of(System.getProperty("java.home"), "bin", "java").toString(),
          "-Xmx96m", "-cp", System.getProperty("surefire.test.class.path"), FreshTaskGraphChild.class.getName(),
          temporary.toString(), metadata, source, logicalSha, Integer.toString(taskCount))
          .redirectErrorStream(true).start();
      boolean ended = child.waitFor(45, java.util.concurrent.TimeUnit.SECONDS);
      if (!ended) { child.destroyForcibly(); child.waitFor(5, java.util.concurrent.TimeUnit.SECONDS); }
      String output = new String(child.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
      assertTrue(ended, output); assertEquals(0, child.exitValue(), output);
      assertTrue(output.contains("SHARED_TASK_GRAPH_OK"), output);
    }
  }

  private static org.sourceanalysis.app.artifact.ModulePublicationReference installCheckpoint(
      org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore modules,
      org.sourceanalysis.app.artifact.ArtifactControls controls,
      org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest manifest, int digit) throws Exception {
    String storageSchema;
    try { storageSchema = (String) manifest.getClass().getMethod("storageSchemaVersion").invoke(manifest); }
    catch (NoSuchMethodException absent) { throw new AssertionError("manifest storage format must be explicit", absent); }
    String schema = Set.of(MANIFEST_SCHEMA, "ontology-use-task-manifest-with-shared-materials").contains(storageSchema) ? storageSchema
        : OntologyUsePublicationContract.semanticSchema("ontology-use-task-manifest-v2");
    var manifestPayload = OntologyPublicationSupport.scopedUseManifestPayload(modules, manifest, schema);
    var header = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", OntologyUsePublicationContract.semanticSchema("ontology-use-round-result-v2"))
        .put("artifactType", OntologyPublicationSupport.RESULTS_TYPE).put("recordKind", "HEADER");
    var results = OntologyPublicationSupport.jsonlPayload(modules, OntologyPublicationSupport.RESULTS_FILE,
        OntologyPublicationSupport.RESULTS_TYPE, header.path("schemaVersion").asText(), java.util.List.of(header));
    var coverage = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode()
        .put("schemaVersion", OntologyUsePublicationContract.semanticSchema("ontology-use-coverage-v2"))
        .put("sourceKey", manifest.sourceKey());
    var coveragePayload = OntologyPublicationSupport.standalonePayload(modules,
        OntologyPublicationSupport.COVERAGE_FILE, OntologyPublicationSupport.COVERAGE_TYPE,
        coverage.path("schemaVersion").asText(), coverage);
    return modules.install(new org.sourceanalysis.app.artifact.ModuleInstallRequest(
        new org.sourceanalysis.app.artifact.AnalysisStepModuleAddress(
            org.sourceanalysis.app.artifact.AnalysisRunId.parse("analysis-run:" + String.format("%064x", digit)),
            org.sourceanalysis.app.artifact.AnalysisStepKey.FLOW_INTERPRETATION, 12, "ontology-single-recognizer"),
        OntologyUsePublicationContract.PRODUCER, java.util.List.of(), controls,
        org.sourceanalysis.app.artifact.ModuleCompletionStatus.SUCCEEDED, java.util.List.of(),
        java.util.List.of(coveragePayload, results, manifestPayload))).reference();
  }

  private static CanonicalArtifactPolicyRegistry allPolicies() throws Exception {
    return allPolicies(false);
  }

  private static CanonicalArtifactPolicyRegistry allPolicies(boolean navigation) throws Exception {
    var root = (com.fasterxml.jackson.databind.node.ObjectNode) JSON.parseCanonical(ImmutableBytes.copyOf(
        org.sourceanalysis.app.artifact.OntologyP09StorageFixture.policiesWithScopedStep06AndStep07V4Bytes()));
    root.remove("artifactPolicyRegistryId");
    var policies = new java.util.TreeMap<String, com.fasterxml.jackson.databind.JsonNode>();
    root.path("policies").forEach(p -> policies.put(p.path("artifactType").asText() + ":" + p.path("schemaVersion").asText(), p));
    var resources = new java.util.ArrayList<>(java.util.List.of(RESOURCE,
        "/org/sourceanalysis/app/artifact/policies/ontology-use-readings-from-saved-materials.json"));
    if (navigation) resources.add("/org/sourceanalysis/app/artifact/policies/ontology-use-shared-materials.json");
    for (String resource : resources) {
      try (var input = OntologySharedManifestPublicationTest.class.getResourceAsStream(resource)) {
        assertNotNull(input, "required exact policy resource: " + resource);
        JSON.parseCanonical(ImmutableBytes.copyOf(input.readAllBytes())).path("policies")
            .forEach(p -> policies.put(p.path("artifactType").asText() + ":" + p.path("schemaVersion").asText(), p));
      }
    }
    var rows = root.putArray("policies"); policies.values().forEach(rows::add);
    var digest = java.security.MessageDigest.getInstance("SHA-256");
    for (byte[] bytes : java.util.List.of("canonical-artifact-policy-registry-id-v2".getBytes(java.nio.charset.StandardCharsets.UTF_8),
        JSON.encodeCanonical(root).copyToByteArray())) {
      digest.update(java.nio.ByteBuffer.allocate(Long.BYTES).putLong(bytes.length).array()); digest.update(bytes);
    }
    root.put("artifactPolicyRegistryId", "artifact-policy-registry:" + java.util.HexFormat.of().formatHex(digest.digest()));
    return CanonicalArtifactPolicyRegistry.load(JSON.encodeCanonical(root), JSON);
  }

  public static final class FreshTaskGraphChild {
    public static void main(String[] args) throws Exception {
      var policies = allPolicies(args.length == 6 && "shared-navigation".equals(args[5]));
      var checkpoint = OntologyPublicationSupport.metadataModuleReference(
          (com.fasterxml.jackson.databind.node.ObjectNode) JSON.parseCanonical(
              ImmutableBytes.copyOf(java.util.Base64.getDecoder().decode(args[1]))));
      try (var handle = org.sourceanalysis.app.artifact.RunStoreBootstrap.open(java.nio.file.Path.of(args[0]))) {
        var modules = org.sourceanalysis.app.artifact.OntologyP09StorageFixture.moduleStore(handle, policies);
        var graph = OntologyNativeReadingHandoff.authenticateTaskGraph(modules, checkpoint, args[2], args[3]).toJson();
        if (!args[3].equals(graph.path("manifestSha256").asText())
            || graph.path("tasks").size() != Integer.parseInt(args[4]) || graph.toString().contains("recipe"))
          throw new AssertionError("fresh Store task graph changed logical task identity");
        System.out.println("SHARED_TASK_GRAPH_OK tasks=" + graph.path("tasks").size());
      }
    }
  }

  private static org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest shared(
      org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest manifest) throws Exception {
    try {
      return (org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest)
          manifest.getClass().getMethod("asSharedSourceBodies").invoke(manifest);
    } catch (NoSuchMethodException absent) {
      throw new AssertionError("explicit shared source-body storage carrier is required", absent);
    }
  }

  private static CanonicalArtifactPolicyRegistry sharedPolicies() throws Exception {
    try (InputStream input = OntologySharedManifestPublicationTest.class.getResourceAsStream(RESOURCE)) {
      assertNotNull(input, "shared-source-body publication policy is required");
      return CanonicalArtifactPolicyRegistry.load(ImmutableBytes.copyOf(input.readAllBytes()), JSON);
    }
  }

  private static org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore policyStore(
      CanonicalArtifactPolicyRegistry policies) {
    return (org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore) java.lang.reflect.Proxy.newProxyInstance(
        OntologySharedManifestPublicationTest.class.getClassLoader(),
        new Class<?>[] {org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore.class},
        (proxy, method, args) -> {
          if (method.getName().equals("resolveArtifactPolicy"))
            return policies.resolve((ArtifactPolicyKey) args[0]);
          throw new AssertionError("test policy carrier must not invoke storage");
        });
  }

  private static org.sourceanalysis.app.artifact.VerifiedCanonicalPayload verified(
      org.sourceanalysis.app.artifact.CanonicalModulePayload payload, ImmutableBytes bytes) throws Exception {
    String hash = java.util.HexFormat.of().formatHex(
        java.security.MessageDigest.getInstance("SHA-256").digest(bytes.copyToByteArray()));
    return new org.sourceanalysis.app.artifact.VerifiedCanonicalPayload(
        new org.sourceanalysis.app.artifact.ArtifactDescriptor(payload.fileName(), payload.artifactType(),
            payload.schemaVersion(), payload.artifactId(), payload.mediaType(), bytes.size(),
            org.sourceanalysis.app.artifact.Sha256Digest.parse(hash)), bytes);
  }
}
