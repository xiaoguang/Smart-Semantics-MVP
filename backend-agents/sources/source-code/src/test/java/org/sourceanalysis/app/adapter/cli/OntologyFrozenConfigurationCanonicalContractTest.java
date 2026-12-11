package org.sourceanalysis.app.adapter.cli;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Transport-only invariants for the bounded V8/V12 frozen-configuration canonical seam. */
class OntologyFrozenConfigurationCanonicalContractTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final String V8_SCHEMA = "model-job-execution-config-v8";
  private static final String V6_SCHEMA = "model-job-execution-config-v6";
  private static final String FROZEN_PREFIX = "model-job-execution-config:";

  @Test
  void canonicalizesAndReopensCompleteNestedV8ValuesWithTheOldCodecOracle() throws Throwable {
    ObjectNode frozen = v8Fixture();
    byte[] expected = CODEC.encodeCanonical(frozen).copyToByteArray();

    byte[] actual = canonicalFrozenBytes(frozen);

    assertArrayEquals(expected, actual);
    JsonNode reopened = parseCanonicalFrozen(actual);
    assertEquals(frozen, reopened);
    assertEquals(
        frozen.path("useExecution").path("useManifest").path("tasks"),
        reopened.path("useExecution").path("useManifest").path("tasks"));
    assertEquals(
        List.of("LOCAL", "REFERENCE", "COMPUTATION", "BUSINESS_BINDING"),
        taskKinds(reopened));
    assertArrayEquals(
        CODEC
            .encodeCanonical(frozen.path("useExecution").path("useManifest"))
            .copyToByteArray(),
        CODEC
            .encodeCanonical(reopened.path("useExecution").path("useManifest"))
            .copyToByteArray());
  }

  @Test
  void keepsReferenceIdentityAndCanonicalEqualityBoundToTheOldCodecBytes() throws Throwable {
    ObjectNode frozen = v8Fixture();
    ObjectNode equivalent = withReversedRootInsertionOrder(frozen);
    ObjectNode different = frozen.deepCopy();
    ((ObjectNode)
            ((ArrayNode) different.path("useExecution").path("useManifest").path("tasks"))
                .get(2)
                .path("recipe"))
        .put("changed", true);

    assertTrue(sameCanonical(frozen, equivalent));
    assertFalse(sameCanonical(frozen, different));

    byte[] oracle = CODEC.encodeCanonical(frozen).copyToByteArray();
    String digest = sha256(oracle);
    ArtifactReference reference = referenceFor(frozen);
    assertEquals(FROZEN_PREFIX + digest, reference.artifactId().value());
    assertEquals(digest, reference.sha256().value());
  }

  @Test
  void rejectsStrictTransportVariantsBeforeAnySemanticManifestValidation() throws Throwable {
    byte[] canonical = CODEC.encodeCanonical(v8Fixture()).copyToByteArray();

    assertRejected(
        "BOM", prepend(canonical, new byte[] {(byte) 0xef, (byte) 0xbb, (byte) 0xbf}));
    assertRejected(
        "invalid UTF-8",
        new byte[] {'{', '"', 'a', '"', ':', '"', (byte) 0xc3, '"', '}'});
    assertRejected("duplicate keys", bytes("{\"a\":1,\"a\":2}"));
    assertRejected("trailing token", append(canonical, bytes("{}")));
    assertRejected("whitespace", prepend(canonical, bytes(" ")));
    assertRejected("key order", bytes("{\"b\":1,\"a\":2}"));
    assertRejected("alternate numeric form", bytes("{\"a\":1.0}"));
    assertRejected("alternate escape form", bytes("{\"a\":\"\\u0061\"}"));

    byte[] duplicateV8 =
        replaceOnce(
            canonical,
            "\"schemaVersion\":\"" + V8_SCHEMA + "\"",
            "\"schemaVersion\":\"" + V8_SCHEMA + "\",\"schemaVersion\":\"" + V8_SCHEMA + "\"");
    byte[] reversedV8 = nonCanonicalJson(withReversedRootInsertionOrder(v8Fixture()));
    byte[] numericV8 = replaceOnce(canonical, "\"taskCount\":4", "\"taskCount\":4.0");
    byte[] escapeV8 =
        replaceOnce(
            replaceOnce(
                canonical,
                "\"value\":\"local-value\"",
                "\"value\":\"local-value\",\"ascii\":\"a\""),
            "\"ascii\":\"a\"",
            "\"ascii\":\"\\u0061\"");

    assertFalse(java.util.Arrays.equals(canonical, duplicateV8));
    assertFalse(java.util.Arrays.equals(canonical, reversedV8));
    assertFalse(java.util.Arrays.equals(canonical, numericV8));
    assertFalse(java.util.Arrays.equals(canonical, escapeV8));
    assertRejected("V8 duplicate keys", duplicateV8);
    assertRejected("V8 key order", reversedV8);
    assertRejected("V8 alternate numeric form", numericV8);
    assertRejected("V8 alternate escape form", escapeV8);
  }

  @Test
  void preservesTheOldCanonicalPathForV6AndOtherSchemas() throws Throwable {
    for (ObjectNode document : List.of(v6Fixture(), otherSchemaFixture())) {
      byte[] expected = CODEC.encodeCanonical(document).copyToByteArray();

      assertArrayEquals(expected, canonicalFrozenBytes(document));
      assertEquals(document, parseCanonicalFrozen(expected));

      String digest = sha256(expected);
      ArtifactReference reference = referenceFor(document);
      assertEquals(FROZEN_PREFIX + digest, reference.artifactId().value());
      assertEquals(digest, reference.sha256().value());
    }
  }

  @Test
  void reusesVerifiedReferenceAfterExactEquivalentV8PreflightWithoutRehashingRepreparedRoot()
      throws Throwable {
    assertPreflightReferenceReuse(v8Fixture());
  }

  @Test
  void reusesVerifiedReferenceAfterExactEquivalentV12PreflightWithoutRehashingRepreparedRoot()
      throws Throwable {
    assertPreflightReferenceReuse(v12Fixture());
  }

  @Test
  void releasesOnlyOwnedVerifiedManifestAndRebuildsEntireFrozenIdentity() throws Throwable {
    for (String schema : List.of("ontology-execution-source-bound-authorized-campaign",
        "ontology-execution-source-bound-saved-frontend")) {
      ObjectNode original = v12Fixture();
      original.put("schemaVersion", schema);
      ArtifactReference reference = referenceFor(original);
      ObjectNode owned = original.deepCopy();
      assertTrue((boolean) invoke(requiredMethod("releaseVerifiedSourceManifest",
          ObjectNode.class, ArtifactReference.class), owned, reference));
      assertFalse(owned.path("useExecution").has("useManifest"));
      assertTrue(original.path("useExecution").has("useManifest"));
      assertSame(reference, invoke(requiredMethod("requireRebuiltSourceFrozenReference",
          ObjectNode.class, ArtifactReference.class), original, reference));
      for (String changedField : List.of("source", "scope", "recipe")) {
        ObjectNode changed = original.deepCopy();
        changed.put(changedField, "drift");
        assertThrows(IllegalArgumentException.class, () -> invoke(requiredMethod(
            "requireRebuiltSourceFrozenReference", ObjectNode.class, ArtifactReference.class),
            changed, reference));
      }
      ObjectNode wrong = original.deepCopy();
      wrong.put("drift", true);
      ObjectNode before = wrong.deepCopy();
      assertThrows(IllegalArgumentException.class, () -> invoke(requiredMethod(
          "releaseVerifiedSourceManifest", ObjectNode.class, ArtifactReference.class),
          wrong, reference));
      assertEquals(before, wrong);
    }
    ObjectNode old = v12Fixture();
    ObjectNode before = old.deepCopy();
    assertFalse((boolean) invoke(requiredMethod("releaseVerifiedSourceManifest",
        ObjectNode.class, ArtifactReference.class), old, referenceFor(old)));
    assertEquals(before, old);
  }

  @Test
  void prerequisiteMetadataReleasesOnlyAuthenticatedOwnedManifestWithoutCopying() throws Throwable {
    for (String schema : List.of("ontology-execution-source-bound-authorized-campaign",
        "ontology-execution-source-bound-saved-frontend", "model-job-execution-config-v12")) {
      ObjectNode original = v12Fixture();
      original.put("schemaVersion", schema);
      ObjectNode owned = original.deepCopy();
      ObjectNode metadata = (ObjectNode) invoke(requiredMethod("verifiedScopedMetadata",
          ObjectNode.class, ArtifactReference.class), owned, referenceFor(original));
      assertSame(owned, metadata);
      assertEquals(original.get("sourceBasis"), metadata.get("sourceBasis"));
      assertEquals(original.get("orchestration"), metadata.get("orchestration"));
      assertEquals(original.path("useExecution").get("useManifestSha256"),
          metadata.path("useExecution").get("useManifestSha256"));
      assertEquals(schema.equals("model-job-execution-config-v12"),
          metadata.path("useExecution").has("useManifest"));
      assertTrue(original.path("useExecution").has("useManifest"));
      if (!schema.equals("model-job-execution-config-v12")) {
        ObjectNode drift = original.deepCopy();
        drift.put("unapproved", true);
        assertThrows(IllegalArgumentException.class, () -> invoke(requiredMethod(
            "verifiedScopedMetadata", ObjectNode.class, ArtifactReference.class),
            drift, referenceFor(original)));
        assertTrue(drift.path("useExecution").has("useManifest"));
      }
    }
  }

  private static void assertPreflightReferenceReuse(ObjectNode savedFrozen) throws Throwable {
    assertArrayEquals(
        CODEC.encodeCanonical(savedFrozen).copyToByteArray(), canonicalFrozenBytes(savedFrozen));

    ObjectNode insertionOrderVariant = withReversedRootInsertionOrder(savedFrozen);
    assertTrue(sameCanonical(savedFrozen, insertionOrderVariant));

    ArtifactReference verifiedSavedReference = referenceFor(savedFrozen);
    CountingRootObjectNode reprepared = countingRoot(insertionOrderVariant);
    ArtifactReference actual =
        requireRepreparedFrozenReference(savedFrozen, reprepared, verifiedSavedReference);

    assertSame(
        verifiedSavedReference,
        actual,
        "preflight must pass through the independently verified saved reference");
    assertEquals(
        1,
        reprepared.rootFieldsCalls(),
        "exact canonical comparison must traverse the streamed reprepared root once");

    ObjectNode changed = insertionOrderVariant.deepCopy();
    ((ObjectNode)
            ((ArrayNode) changed.path("useExecution").path("useManifest").path("tasks"))
                .get(2)
                .path("recipe"))
        .put("changed", true);
    assertFalse(sameCanonical(savedFrozen, changed));
    IllegalArgumentException failure =
        assertThrows(
            IllegalArgumentException.class,
            () -> requireRepreparedFrozenReference(savedFrozen, changed, verifiedSavedReference));
    // The retained pre-change production JAR emits this specific bounded diagnostic.
    assertEquals("FROZEN_REPREPARATION_DIFFERS", failure.getMessage());
  }

  private static byte[] canonicalFrozenBytes(ObjectNode frozen) throws Throwable {
    return (byte[]) invoke(requiredMethod("canonicalFrozenBytes", ObjectNode.class), frozen);
  }

  private static JsonNode parseCanonicalFrozen(byte[] bytes) throws Throwable {
    return (JsonNode) invoke(requiredMethod("parseCanonicalFrozen", byte[].class), bytes);
  }

  private static ArtifactReference referenceFor(ObjectNode frozen) throws Throwable {
    return (ArtifactReference) invoke(requiredMethod("referenceFor", ObjectNode.class), frozen);
  }

  private static boolean sameCanonical(ObjectNode first, ObjectNode second) throws Throwable {
    return (boolean)
        invoke(
            requiredMethod("sameCanonical", ObjectNode.class, ObjectNode.class), first, second);
  }

  private static ArtifactReference requireRepreparedFrozenReference(
      ObjectNode savedFrozen,
      ObjectNode repreparedFrozen,
      ArtifactReference verifiedSavedReference)
      throws Throwable {
    return (ArtifactReference)
        invoke(
            requiredMethod(
                "requireRepreparedFrozenReference",
                ObjectNode.class,
                ObjectNode.class,
                ArtifactReference.class),
            savedFrozen,
            repreparedFrozen,
            verifiedSavedReference);
  }

  private static Method requiredMethod(String name, Class<?>... parameterTypes) {
    try {
      Method method = OntologyConfiguredRuntime.class.getDeclaredMethod(name, parameterTypes);
      method.setAccessible(true);
      return method;
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "required private canonical seam is missing: " + name, missing);
    }
  }

  private static Object invoke(Method method, Object... arguments) throws Throwable {
    try {
      return method.invoke(null, arguments);
    } catch (InvocationTargetException failure) {
      throw failure.getCause();
    }
  }

  private static void assertRejected(String caseName, byte[] bytes) throws Throwable {
    Method parser = requiredMethod("parseCanonicalFrozen", byte[].class);
    assertThrows(
        IllegalArgumentException.class,
        () -> invoke(parser, bytes),
        () -> "canonical frozen transport must reject " + caseName);
  }

  private static ObjectNode v8Fixture() {
    ObjectNode root = JSON.createObjectNode();
    root.put("schemaVersion", V8_SCHEMA);
    root.set("normalizedConfig", normalizedConfig());
    root.set(
        "profile",
        JSON.createObjectNode().put("name", "gpt-5.6-luna").put("reasoningEffort", "high"));
    root.set(
        "sourceBasis",
        JSON.createObjectNode()
            .put("kind", "PREPARED_V1")
            .put("snapshotId", "snapshot:bounded-fixture")
            .put("effectiveScopeDigest", "1".repeat(64)));
    root.set(
        "upstreamRefs",
        JSON.createObjectNode()
            .putArray("refs")
            .add("z-last")
            .add("a-first"));
    root.set(
        "selectedScope",
        JSON.createObjectNode()
            .put("operation", "SINGLE")
            .putArray("taskRefs")
            .add("selected-z")
            .add("selected-a"));
    root.set(
        "manifest",
        JSON.createObjectNode()
            .put("fingerprint", "2".repeat(64))
            .put("profileFingerprint", "3".repeat(64)));
    root.set(
        "outputControls",
        JSON.createObjectNode()
            .put("toolchainSha256", "4".repeat(64))
            .put("profileSha256", "5".repeat(64))
            .put("schemaBundleSha256", "6".repeat(64))
            .put("promptBundleSha256", "7".repeat(64)));
    ObjectNode modelSettings = JSON.createObjectNode();
    modelSettings.put("maxConcurrentJobs", 1);
    modelSettings.set("provider", JSON.createObjectNode().put("kind", "codexSubscription"));
    modelSettings.put("launcherRealPath", "/tmp/frozen-codex");
    root.set("modelSettings", modelSettings);

    ObjectNode use = JSON.createObjectNode();
    use.set("useManifest", useManifestFixture());
    use.put("useManifestSha256", "8".repeat(64));
    use.put("materialFingerprint", "9".repeat(64));
    use.putArray("expandedTaskRefs").add("expanded-z").add("expanded-a");
    use.put("expandedSelectionSha256", "a".repeat(64));
    use.set("frontendTool", JSON.createObjectNode().put("state", "NOT_REQUIRED"));
    use.set(
        "frontendLocators",
        JSON.createObjectNode().put("state", "NOT_REQUIRED").putArray("locators"));
    use.set(
        "resourceDigests",
        JSON.createObjectNode()
            .put("common.zh.txt", "b".repeat(64))
            .put("schemaBundleSha256", "c".repeat(64)));
    use.set(
        "executionBinding",
        JSON.createObjectNode()
            .put("providerBindingKey", "ontology-codex")
            .put("quotaScope", "fixture"));
    root.set("useExecution", use);
    return root;
  }

  private static ObjectNode normalizedConfig() {
    ObjectNode config = JSON.createObjectNode();
    // U+E000 must precede U+10000 under the codec's UTF-8 byte ordering.
    config.put("\uE000", "bmp-key");
    config.put("\uD800\uDC00", "supplementary-key 😀");
    config.put("controlText", "NUL\u0000\u0001\b\t\n\f\r");
    config.put("largeInteger", 9007199254740993L);
    config.put("negativeInteger", -17);
    config
        .putArray("orderedArray")
        .add("second")
        .add(2)
        .addObject()
        .put("b", true)
        .put("a", "first");
    return config;
  }

  private static ObjectNode useManifestFixture() {
    ObjectNode manifest = JSON.createObjectNode();
    manifest.put("schemaVersion", "ontology-use-task-manifest-v1");
    manifest.put("sourceKey", "source:bounded-fixture");
    manifest.put("materialFingerprint", "d".repeat(64));
    manifest.put("oldManifestFingerprint", "e".repeat(64));
    ArrayNode tasks = manifest.putArray("tasks");
    tasks.add(task("task-z", "LOCAL", "local-value"));
    tasks.add(task("task-a", "REFERENCE", "reference-value"));
    tasks.add(task("task-m", "COMPUTATION", "computation-value"));
    tasks.add(task("task-b", "BUSINESS_BINDING", "binding-value"));
    manifest.putArray("singleTaskExpansions").add(expansion("old-z", "task-z"));
    manifest.putArray("pairTaskExpansions").add(expansion("old-a", "task-a"));
    manifest.put("taskCount", 4);
    manifest.put("dependencyEdgeCount", 4);
    manifest.put("computationReuseCount", 1);
    manifest.put("gapCount", 0);
    manifest.put("integritySha256", "f".repeat(64));
    return manifest;
  }

  private static ObjectNode task(String taskRef, String kind, String value) {
    ObjectNode task = JSON.createObjectNode();
    task.put("taskRef", taskRef);
    task.put("kind", kind);
    task.putArray("entryIds").add(taskRef + "-2").add(taskRef + "-1");
    task.putArray("useRefs").add("use-z").add("use-a");
    task.putArray("dependencyTaskRefs").add(taskRef + "-dependency");
    task.set(
        "recipe",
        JSON.createObjectNode()
            .put("value", value)
            .put("control", "line\n\t\u0000")
            .put("number", 9007199254740993L));
    return task;
  }

  private static ObjectNode expansion(String oldTaskRef, String taskRef) {
    ObjectNode result = JSON.createObjectNode();
    result.put("oldTaskRef", oldTaskRef);
    result.putArray("taskRefs").add(taskRef);
    return result;
  }

  private static List<String> taskKinds(JsonNode document) {
    List<String> result = new ArrayList<>();
    for (JsonNode task : document.path("useExecution").path("useManifest").path("tasks")) {
      result.add(task.path("kind").textValue());
    }
    return result;
  }

  private static ObjectNode withReversedRootInsertionOrder(ObjectNode source) {
    ObjectNode result = JSON.createObjectNode();
    List<String> names = new ArrayList<>();
    source.fieldNames().forEachRemaining(names::add);
    for (int index = names.size() - 1; index >= 0; index--) {
      String name = names.get(index);
      result.set(name, source.get(name).deepCopy());
    }
    return result;
  }

  private static ObjectNode v6Fixture() {
    ObjectNode result = JSON.createObjectNode();
    result.put("schemaVersion", V6_SCHEMA);
    result.put("largeInteger", 9007199254740993L);
    result.putArray("orderedArray").add("second").add("first");
    return result;
  }

  private static ObjectNode v12Fixture() {
    ObjectNode result = v8Fixture();
    result.put("schemaVersion", "model-job-execution-config-v12");
    result.putNull("refinementExecution");
    ObjectNode orchestration = JSON.createObjectNode();
    orchestration.set("scope", JSON.createObjectNode().put("mode", "FRONTEND_REGISTERED"));
    orchestration.putNull("readingKind");
    orchestration
        .putArray("prerequisiteRuns")
        .add(JSON.createObjectNode().put("runId", "run:fixture"));
    orchestration.put("modelProtocol", "fixture-protocol");
    orchestration.set("budget", JSON.createObjectNode().put("maxStarts", 1));
    orchestration.set(
        "identity", JSON.createObjectNode().put("sourceKey", "source:bounded-fixture"));
    result.set("orchestration", orchestration);
    return result;
  }

  private static ObjectNode otherSchemaFixture() {
    return JSON.createObjectNode()
        .put("schemaVersion", "not-a-frozen-schema")
        .put("value", "legacy");
  }

  private static byte[] bytes(String value) {
    return value.getBytes(StandardCharsets.UTF_8);
  }

  private static byte[] nonCanonicalJson(ObjectNode value) throws Exception {
    return JSON.writeValueAsBytes(value);
  }

  private static byte[] replaceOnce(byte[] source, String expected, String replacement) {
    String text = new String(source, StandardCharsets.UTF_8);
    int offset = text.indexOf(expected);
    if (offset < 0) {
      throw new AssertionError("fixture mutation did not find expected canonical text: " + expected);
    }
    byte[] result =
        bytes(text.substring(0, offset) + replacement + text.substring(offset + expected.length()));
    if (java.util.Arrays.equals(source, result)) {
      throw new AssertionError("fixture mutation did not change canonical bytes: " + expected);
    }
    return result;
  }

  private static byte[] prepend(byte[] value, byte[] prefix) {
    return append(prefix, value);
  }

  private static byte[] append(byte[] first, byte[] second) {
    byte[] result = new byte[first.length + second.length];
    System.arraycopy(first, 0, result, 0, first.length);
    System.arraycopy(second, 0, result, first.length, second.length);
    return result;
  }

  private static String sha256(byte[] bytes) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static CountingRootObjectNode countingRoot(ObjectNode source) {
    CountingRootObjectNode result = new CountingRootObjectNode();
    source
        .fields()
        .forEachRemaining(entry -> result.set(entry.getKey(), entry.getValue().deepCopy()));
    return result;
  }

  /** Counts the root iterator calls made by the production streamed canonical writer. */
  private static final class CountingRootObjectNode extends ObjectNode {
    private int rootFieldsCalls;

    private CountingRootObjectNode() {
      super(JsonNodeFactory.instance);
    }

    @Override
    public Iterator<Map.Entry<String, JsonNode>> fields() {
      rootFieldsCalls++;
      return super.fields();
    }

    private int rootFieldsCalls() {
      return rootFieldsCalls;
    }
  }
}
