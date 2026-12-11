package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Storage ownership is independent from the exact frozen logical task graph. */
class UseTaskManifestSharedBodyStorageTest {
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();

  @Test
  void plannerHashesEachOwnedTaskOnceAndFreshReaderAuthenticatesEveryTask() throws Exception {
    var fixture = OntologyUseTestFixture.p03Scoped();
    var original = java.security.Security.getProviders("MessageDigest.SHA-256")[0];
    var counter = new java.util.concurrent.atomic.AtomicInteger();
    var owner = Thread.currentThread();
    String name = "ScopedUseTaskIdentityHashCounter";
    assertThat(java.security.Security.getProvider(name)).isNull();
    var provider = new CountingProvider(name, original, owner, counter);
    assertThat(java.security.Security.insertProviderAt(provider, 1)).isEqualTo(1);
    try {
      UseTaskManifest planned = OntologyUseTaskPlannerTest.planForTests(fixture);
      assertThat(planned.tasks()).isNotEmpty();
      assertThat(counter.get()).as("one actual framed identity hash per planner task")
          .isEqualTo(planned.tasks().size());
      assertThatThrownBy(() -> new UseTaskManifest("other-source", planned.materialFingerprint(),
          planned.oldManifestFingerprint(), planned.tasks(), Map.of(), Map.of()))
          .isInstanceOf(IllegalArgumentException.class);
      ImmutableBytes originalBytes = planned.canonicalJson();
      ImmutableBytes originalStorage = planned.asSharedMaterials().storageCanonicalJson();
      counter.set(0);
      UseTaskManifest reopened = UseTaskManifest.reopen(originalBytes);
      assertThat(counter.get()).as("fresh untrusted wire recomputes every task identity")
          .isEqualTo(planned.tasks().size());
      assertThat(reopened.canonicalJson()).isEqualTo(originalBytes);
      assertThat(reopened.asSharedMaterials().storageCanonicalJson()).isEqualTo(originalStorage);

      ObjectNode firstRecipe = JSON.objectNode();
      firstRecipe.putObject("sourceSet").putArray("bodies").addObject()
          .put("bodyRef", "shared-name").put("language", "java").put("text", "first");
      ObjectNode secondRecipe = firstRecipe.deepCopy();
      ((ObjectNode) secondRecipe.at("/sourceSet/bodies/0")).put("text", "different");
      UseTaskManifest.Task first = computedTask("neutral-source", List.of("entry-one"), List.of("use-one"), firstRecipe);
      UseTaskManifest.Task second = computedTask("neutral-source", List.of("entry-two"), List.of("use-two"), secondRecipe);
      counter.set(0);
      UseTaskManifest conflict = new UseTaskManifest("neutral-source", "a".repeat(64), "b".repeat(64),
          List.of(first, second), Map.of(), Map.of());
      assertThat(counter.get()).as("opaque conflicting body conservatively loses its private proof").isEqualTo(1);
      assertThat(conflict.task(first.taskRef()).recipe()).isEqualTo(firstRecipe);
      assertThat(conflict.task(second.taskRef()).recipe()).isEqualTo(secondRecipe);
    } finally {
      java.security.Security.removeProvider(name);
    }
    assertThat(java.security.Security.getProvider(name)).isNull();
  }

  @Test
  void ownedTaskFactoryNormalizesBeforeHashAndDependencyCopyCannotChangeIdentity() throws Exception {
    List<String> entries = new ArrayList<>(List.of("entry-z", "entry-a"));
    List<String> uses = new ArrayList<>(List.of("use-z", "use-a"));
    ObjectNode recipe = JSON.objectNode().put("opaque", "unchanged");
    UseTaskManifest.Task task = computedTask("neutral-source", entries, uses, recipe);
    String expected = UseTaskManifest.taskRefFor("neutral-source", OntologyUseKind.LOCAL,
        List.of("entry-a", "entry-z"), List.of("use-a", "use-z"), recipe);
    entries.clear(); uses.clear(); recipe.put("opaque", "mutated");
    assertThat(task.entryIds()).containsExactly("entry-a", "entry-z");
    assertThat(task.useRefs()).containsExactly("use-a", "use-z");
    assertThat(task.recipe().path("opaque").asText()).isEqualTo("unchanged");
    assertThat(task.taskRef()).isEqualTo(expected);
    var method = UseTaskManifest.Task.class.getDeclaredMethod("withDependencies", List.class);
    method.setAccessible(true);
    UseTaskManifest.Task dependent = (UseTaskManifest.Task) method.invoke(task, List.of("missing-task"));
    assertThat(dependent.taskRef()).isEqualTo(task.taskRef());
    assertThat(dependent.kind()).isEqualTo(task.kind());
    assertThat(dependent.entryIds()).isEqualTo(task.entryIds());
    assertThat(dependent.useRefs()).isEqualTo(task.useRefs());
    assertThat(dependent.recipe()).isEqualTo(task.recipe());
    assertThatThrownBy(() -> singleManifest("neutral-source", dependent)).isInstanceOf(IllegalArgumentException.class);
  }

  private static UseTaskManifest.Task computedTask(String source, List<String> entries,
      List<String> uses, ObjectNode recipe) throws Exception {
    var method = UseTaskManifest.Task.class.getDeclaredMethod("computed", String.class, OntologyUseKind.class,
        List.class, List.class, UseTaskManifest.FrozenRecipe.class);
    method.setAccessible(true);
    return (UseTaskManifest.Task) method.invoke(null, source, OntologyUseKind.LOCAL,
        entries, uses, UseTaskManifest.FrozenRecipe.fromExpanded(recipe));
  }

  @Test
  void untrustedTasksStillRejectWrongHashedFieldsAndDependencyErrors() {
    String source = "neutral-source";
    List<String> entries = List.of("entry-one"), uses = List.of("use-one");
    ObjectNode recipe = JSON.objectNode().put("identity", "before");
    recipe.putArray("gaps");
    String ref = UseTaskManifest.taskRefFor(source, OntologyUseKind.LOCAL, entries, uses, recipe);
    UseTaskManifest.Task accepted = new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe);
    recipe.put("identity", "caller-mutated");
    UseTaskManifest baseline = singleManifest(source, accepted);
    assertThat(baseline.task(ref).recipe().path("identity").asText()).isEqualTo("before");
    assertThat(UseTaskManifest.reopen(baseline.canonicalJson()).canonicalJson()).isEqualTo(baseline.canonicalJson());
    ObjectNode actual = accepted.recipe();
    List<UseTaskManifest.Task> forged = List.of(
        new UseTaskManifest.Task("forged-task", OntologyUseKind.LOCAL, entries, uses, List.of(), actual),
        new UseTaskManifest.Task(ref, OntologyUseKind.REFERENCE, entries, uses, List.of(), actual),
        new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, List.of("other-entry"), uses, List.of(), actual),
        new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, List.of("other-use"), List.of(), actual),
        new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), actual.deepCopy().put("identity", "changed")));
    for (UseTaskManifest.Task task : forged)
      assertThatThrownBy(() -> singleManifest(source, task)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> singleManifest("different-source", accepted)).isInstanceOf(IllegalArgumentException.class);
    for (String dependency : List.of("missing-task", ref)) {
      UseTaskManifest.Task task = new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(dependency), actual);
      assertThatThrownBy(() -> singleManifest(source, task)).isInstanceOf(IllegalArgumentException.class);
    }
    List<String> otherEntries = List.of("entry-two"), otherUses = List.of("use-two");
    String otherRef = UseTaskManifest.taskRefFor(source, OntologyUseKind.LOCAL, otherEntries, otherUses, actual);
    UseTaskManifest.Task left = new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(otherRef), actual);
    UseTaskManifest.Task right = new UseTaskManifest.Task(otherRef, OntologyUseKind.LOCAL, otherEntries, otherUses, List.of(ref), actual);
    assertThatThrownBy(() -> new UseTaskManifest(source, "a".repeat(64), "b".repeat(64),
        List.of(left, right), Map.of(), Map.of())).isInstanceOf(IllegalArgumentException.class);
  }

  private static UseTaskManifest singleManifest(String source, UseTaskManifest.Task task) {
    return new UseTaskManifest(source, "a".repeat(64), "b".repeat(64), List.of(task), Map.of(), Map.of());
  }

  private static final class CountingProvider extends java.security.Provider {
    CountingProvider(String name, java.security.Provider delegate, Thread owner,
        java.util.concurrent.atomic.AtomicInteger counter) {
      super(name, "1.0", "scoped test-only task identity hash observation");
      putService(new java.security.Provider.Service(this, "MessageDigest", "SHA-256",
          CountingDigest.class.getName(), List.of(), Map.of()) {
        @Override public Object newInstance(Object ignored) {
          return new CountingDigest(delegate, owner, counter);
        }
      });
    }
  }

  private static final class CountingDigest extends java.security.MessageDigestSpi {
    private final MessageDigest delegate;
    private final Thread owner;
    private final java.util.concurrent.atomic.AtomicInteger counter;
    CountingDigest(java.security.Provider original, Thread owner, java.util.concurrent.atomic.AtomicInteger counter) {
      try { this.delegate = MessageDigest.getInstance("SHA-256", original); }
      catch (java.security.NoSuchAlgorithmException failure) { throw new AssertionError(failure); }
      this.owner = owner;
      this.counter = counter;
    }
    @Override protected void engineUpdate(byte value) { delegate.update(value); }
    @Override protected void engineUpdate(byte[] bytes, int offset, int length) { delegate.update(bytes, offset, length); }
    @Override protected byte[] engineDigest() {
      if (Thread.currentThread() == owner && java.util.Arrays.stream(Thread.currentThread().getStackTrace())
          .anyMatch(frame -> frame.getClassName().equals(UseTaskManifest.class.getName())
              && frame.getMethodName().equals("taskRefFor"))) counter.incrementAndGet();
      return delegate.digest();
    }
    @Override protected void engineReset() { delegate.reset(); }
  }

  @Test
  void sharedStorageIsExplicitAndLegacyCarrierKeepsItsWireFormat() {
    UseTaskManifest shared = manifest();
    UseTaskManifest legacy = UseTaskManifest.reopen(shared.canonicalJson());
    assertThat(invoke(legacy, "storageSchemaVersion")).isEqualTo("ontology-use-task-manifest-v1");
    assertThat(storage(legacy)).isEqualTo(legacy.toJson());
    assertThat(storageBytes(legacy)).isEqualTo(legacy.canonicalJson());
    assertThat(invoke(legacy, "storageSha256")).isEqualTo(legacy.canonicalSha256());
    assertThat(storageBytes(shared(legacy))).isEqualTo(storageBytes(shared));
  }

  @Test
  void storesSharedBodiesOnceWhilePreservingExactLegacyLogicalBytesAndDefensiveRecipes() {
    UseTaskManifest manifest = manifest();
    ObjectNode logical = manifest.toJson();
    ImmutableBytes logicalBytes = CODEC.encodeCanonical(logical);
    ObjectNode storage = storage(manifest);
    assertThat(storage.path("schemaVersion").asText())
        .isEqualTo("ontology-use-task-manifest-with-shared-source-bodies");
    assertThat(storage.path("sharedBodies")).hasSize(2);
    for (var task : storage.path("tasks")) {
      assertThat(task.path("recipe").path("sourceSet").has("bodies")).isFalse();
      assertThat(task.path("recipe").path("sourceSet").path("bodyRefs")).hasSize(2);
    }
    assertThat(manifest.canonicalJson()).isEqualTo(logicalBytes);
    assertThat(storageBytes(manifest)).isEqualTo(CODEC.encodeCanonical(storage));
    assertThat(((Number) invoke(manifest, "storageJsonSize")).intValue())
        .isEqualTo(storageBytes(manifest).size());
    assertThat(storageBytes(manifest).size()).isLessThan(logicalBytes.size());
    assertThat(invoke(manifest, "storageSha256"))
        .isEqualTo(UseTaskManifest.sha256(storageBytes(manifest)));
    assertThat(invoke(manifest, "storageSchemaVersion"))
        .isEqualTo(storage.path("schemaVersion").asText());
    UseTaskManifest reopened = UseTaskManifest.reopen(storageBytes(manifest));
    assertThat(reopened.canonicalJson()).isEqualTo(logicalBytes);
    assertThat(reopened.fingerprint()).isEqualTo(manifest.fingerprint());
    assertThat(reopened.canonicalSha256()).isEqualTo(manifest.canonicalSha256());
    assertThat(reopened.toJson()).isEqualTo(logical);
    assertThat(storage(shared(UseTaskManifest.reopen(logicalBytes)))).isEqualTo(storage);
    ObjectNode recipe = reopened.tasks().get(0).recipe();
    assertThat(recipe.path("sourceSet").path("bodies"))
        .extracting(body -> body.path("bodyRef").asText()).containsExactly("body-z", "body-a");
    assertThat(recipe.has("explicitNull")).isTrue();
    assertThat(recipe.path("explicitNull").isNull()).isTrue();
    ((ObjectNode) recipe.path("sourceSet").path("bodies").get(0)).put("text", "mutated");
    assertThat(reopened.toJson()).isEqualTo(logical);
    assertThat(reopened.tasks().stream().map(UseTaskManifest.Task::recipe).toList())
        .isEqualTo(manifest.tasks().stream().map(UseTaskManifest.Task::recipe).toList());
  }

  @Test
  void sharedReaderRejectsUnknownMissingConflictingAndUnusedBodiesAndClosedFields() {
    UseTaskManifest manifest = manifest();
    ObjectNode unknown = storage(manifest);
    ((ArrayNode) unknown.path("tasks").get(0).path("recipe").path("sourceSet").path("bodyRefs"))
        .set(0, JSON.textNode("missing-body"));
    reject(unknown);
    ObjectNode absent = storage(manifest);
    absent.remove("sharedBodies");
    reject(absent);
    ObjectNode conflicting = storage(manifest);
    ArrayNode bodies = (ArrayNode) conflicting.path("sharedBodies");
    ObjectNode duplicate = ((ObjectNode) bodies.get(0)).deepCopy();
    duplicate.put("text", "different source bytes");
    bodies.add(duplicate);
    reject(conflicting);
    ObjectNode unused = storage(manifest);
    ((ArrayNode) unused.path("sharedBodies")).addObject()
        .put("bodyRef", "unused").put("language", "java").put("text", "unused");
    reject(unused);
    ObjectNode extra = storage(manifest);
    extra.put("unknown", true);
    reject(extra);
    ObjectNode extraBody = storage(manifest);
    ((ObjectNode) extraBody.path("sharedBodies").get(0)).put("unknown", true);
    reject(extraBody);
    String raw = new String(storageBytes(manifest).copyToByteArray(), StandardCharsets.UTF_8);
    assertThatThrownBy(() -> UseTaskManifest.reopen(bytes(" " + raw)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> UseTaskManifest.reopen(bytes("{\"sharedBodies\":[]," + raw.substring(1))))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void legacyReaderPreservesArbitraryExtraSourceBodyFieldsUntilExplicitSharedConversion() {
    ObjectNode recipe = JSON.objectNode();
    recipe.putObject("sourceSet").putArray("bodies").addObject()
        .put("bodyRef", "legacy-body").put("language", "java").put("text", "legacy source")
        .put("legacyExtra", "must survive");
    assertOpaqueLegacyShape(recipe);
  }

  @Test
  void legacyReaderPreservesReservedBodyRefsCollisionUntilExplicitSharedConversion() {
    ObjectNode recipe = JSON.objectNode();
    ObjectNode source = recipe.putObject("sourceSet");
    source.putArray("bodies").addObject()
        .put("bodyRef", "legacy-body").put("language", "java").put("text", "legacy source");
    source.putArray("bodyRefs").add("legacy-owned-metadata");
    assertOpaqueLegacyShape(recipe);
  }

  @Test
  void legacyReaderPreservesConflictingBodyRowsWithoutInventingASharedDictionary() {
    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    List<ObjectNode> originals = new ArrayList<>();
    for (int index = 0; index < 2; index++) {
      ObjectNode recipe = JSON.objectNode();
      recipe.putObject("sourceSet").putArray("bodies").addObject()
          .put("bodyRef", "same-legacy-ref").put("language", "java").put("text", "source-" + index);
      List<String> entries = List.of("entry-" + index);
      List<String> uses = List.of("use-" + index);
      String ref = legacyTaskRef("shared-test", entries, uses, recipe);
      tasks.add(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe));
      originals.add(recipe);
    }
    UseTaskManifest legacy = new UseTaskManifest(
        "shared-test", "a".repeat(64), "b".repeat(64), tasks, Map.of(), Map.of());
    UseTaskManifest reopened = UseTaskManifest.reopen(legacy.canonicalJson());
    for (int index = 0; index < tasks.size(); index++) {
      assertThat(reopened.task(tasks.get(index).taskRef()).recipe()).isEqualTo(originals.get(index));
    }
    assertThat(reopened.canonicalJson()).isEqualTo(legacy.canonicalJson());
    assertThatThrownBy(legacy::asSharedSourceBodies).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> materials(legacy)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  private static void assertOpaqueLegacyShape(ObjectNode recipe) {
    List<String> entries = List.of("legacy-entry");
    List<String> uses = List.of("legacy-use");
    String ref = legacyTaskRef("shared-test", entries, uses, recipe);
    UseTaskManifest legacy = new UseTaskManifest(
        "shared-test", "a".repeat(64), "b".repeat(64),
        List.of(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe)),
        Map.of(), Map.of());
    assertThat(legacy.tasks().get(0).recipe()).isEqualTo(recipe);
    assertThat(UseTaskManifest.reopen(legacy.canonicalJson()).tasks().get(0).recipe()).isEqualTo(recipe);
    assertThat(UseTaskManifest.reopen(legacy.toJson()).canonicalJson()).isEqualTo(legacy.canonicalJson());
    assertThat(storageBytes(legacy)).isEqualTo(legacy.canonicalJson());
    assertThatThrownBy(legacy::asSharedSourceBodies).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> materials(legacy)).hasCauseInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void nestedReaderConsumesExactlyTheManifestObjectAndKeepsRecipesUnexpanded() throws Exception {
    UseTaskManifest manifest = manifest();
    String nested = "{\"manifest\":" + new String(storageBytes(manifest).copyToByteArray(), StandardCharsets.UTF_8)
        + ",\"tail\":true}";
    try (var parser = new ObjectMapper().createParser(nested)) {
      assertThat(parser.nextToken()).isEqualTo(JsonToken.START_OBJECT);
      assertThat(parser.nextToken()).isEqualTo(JsonToken.FIELD_NAME);
      assertThat(parser.nextToken()).isEqualTo(JsonToken.START_OBJECT);
      UseTaskManifest reopened = UseTaskManifest.reopen(parser);
      assertThat(parser.currentToken()).isEqualTo(JsonToken.END_OBJECT);
      assertThat(parser.nextToken()).isEqualTo(JsonToken.FIELD_NAME);
      assertThat(parser.currentName()).isEqualTo("tail");
      assertThat(((Number) invoke(reopened, "recipeExpansionCount")).longValue()).isZero();
      assertThat(reopened.canonicalSha256()).isEqualTo(manifest.canonicalSha256());
    }
  }

  @Test
  void rawReaderRejectsAlternateScalarSpellingNumericFormsBomAndMalformedUtf8() {
    UseTaskManifest manifest = manifest();
    String canonical = new String(storageBytes(manifest).copyToByteArray(), StandardCharsets.UTF_8);
    for (String wire : List.of(
        canonical.replace("\"scope\":0", "\"scope\":-0"),
        canonical.replace("\"scope\":0", "\"scope\":0.0"),
        canonical.replace("\"language\":\"java\"", "\"language\":\"j\\u0061va\""),
        "\ufeff" + canonical,
        canonical + "null")) {
      assertThat(wire).isNotEqualTo(canonical);
      assertThatThrownBy(() -> UseTaskManifest.reopen(bytes(wire)))
          .isInstanceOf(IllegalArgumentException.class);
    }
    byte[] malformed = storageBytes(manifest).copyToByteArray();
    boolean changed = false;
    for (int index = 0; index < malformed.length; index++) {
      if (malformed[index] < 0) {
        malformed[index] = (byte) 0xff;
        changed = true;
        break;
      }
    }
    assertThat(changed).isTrue();
    assertThatThrownBy(() -> UseTaskManifest.reopen(ImmutableBytes.copyOf(malformed)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void compactStoragePreservesMissingNullAndEmptySourceBodies() {
    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    List<ObjectNode> originals = new ArrayList<>();
    for (int shape = 0; shape < 4; shape++) {
      ObjectNode recipe = JSON.objectNode().put("shape", shape);
      if (shape == 1) recipe.putNull("sourceSet");
      if (shape == 2) recipe.putObject("sourceSet").putNull("bodies");
      if (shape == 3) recipe.putObject("sourceSet").putArray("bodies");
      List<String> entries = List.of("entry-" + shape);
      List<String> uses = List.of("use-" + shape);
      String ref = legacyTaskRef("shared-test", entries, uses, recipe);
      tasks.add(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe));
      originals.add(recipe);
    }
    UseTaskManifest manifest = shared(new UseTaskManifest(
        "shared-test", "a".repeat(64), "b".repeat(64), tasks, Map.of(), Map.of()));
    UseTaskManifest reopened = UseTaskManifest.reopen(storageBytes(manifest));
    for (UseTaskManifest.Task task : reopened.tasks()) {
      int shape = task.recipe().path("shape").asInt();
      assertThat(task.recipe()).isEqualTo(originals.get(shape));
    }
  }

  @Test
  void storageStreamingCoalescesSmallWritesWithoutFlushingOrClosingCallerSink() {
    UseTaskManifest manifest = manifest();
    ImmutableBytes expected = storageBytes(manifest);
    class CountingSink extends java.io.OutputStream {
      final java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
      int writes;
      int flushes;
      int closes;
      @Override public void write(int value) { writes++; bytes.write(value); }
      @Override public void write(byte[] value, int offset, int length) {
        writes++; bytes.write(value, offset, length);
      }
      @Override public void flush() { flushes++; }
      @Override public void close() { closes++; }
    }
    CountingSink sink = new CountingSink();
    manifest.writeStorageCanonical(sink);
    assertThat(ImmutableBytes.copyOf(sink.bytes.toByteArray())).isEqualTo(expected);
    assertThat(sink.flushes).isZero();
    assertThat(sink.closes).isZero();
    assertThat(sink.writes)
        .as("small canonical fragments should be coalesced into bounded output writes")
        .isLessThanOrEqualTo((expected.size() + 4095) / 4096 + 2);
  }

  @Test
  void storageStreamingPropagatesCallerWriteFailureWithoutClosingOrFlushing() {
    UseTaskManifest manifest = manifest();
    class FailingSink extends java.io.OutputStream {
      int flushes;
      int closes;
      @Override public void write(int value) throws java.io.IOException {
        throw new java.io.IOException("caller write failed");
      }
      @Override public void write(byte[] value, int offset, int length) throws java.io.IOException {
        throw new java.io.IOException("caller write failed");
      }
      @Override public void flush() { flushes++; }
      @Override public void close() { closes++; }
    }
    FailingSink sink = new FailingSink();
    assertThatThrownBy(() -> manifest.writeStorageCanonical(sink))
        .isInstanceOf(IllegalStateException.class)
        .hasRootCauseInstanceOf(java.io.IOException.class)
        .hasRootCauseMessage("caller write failed");
    assertThat(sink.flushes).isZero();
    assertThat(sink.closes).isZero();
  }

  @Test
  void callerStorageSinkCannotRetainAndMutateOwnedRecipeOrBodyBytes() {
    UseTaskManifest manifest = manifest();
    ImmutableBytes expectedStorage = storageBytes(manifest);
    ImmutableBytes expectedLogical = manifest.canonicalJson();
    List<String> expectedRefs = manifest.tasks().stream().map(UseTaskManifest.Task::taskRef).toList();
    List<byte[]> retained = new ArrayList<>();
    manifest.writeStorageCanonical(new java.io.OutputStream() {
      @Override public void write(int value) {}
      @Override public void write(byte[] value, int offset, int length) {
        retained.add(value);
      }
    });
    assertThat(retained).isNotEmpty();
    retained.forEach(bytes -> java.util.Arrays.fill(bytes, (byte) '!'));
    assertThat(storageBytes(manifest)).isEqualTo(expectedStorage);
    assertThat(manifest.canonicalJson()).isEqualTo(expectedLogical);
    assertThat(manifest.tasks().stream().map(UseTaskManifest.Task::taskRef).toList()).isEqualTo(expectedRefs);
  }

  @Test
  void normalPlanningLogicalHashesAndStorageNeverDecodeCompactRecipeMetadata() {
    UseTaskManifest planned = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03Scoped());
    long afterPlan = ((Number) invoke(planned, "compactMetadataDecodeCount")).longValue();
    assertThat(afterPlan).as("actual compact metadata tree decodes during planning").isZero();
    UseTaskManifest shared = shared(planned);
    shared.canonicalJson();
    shared.writeStorageCanonical(java.io.OutputStream.nullOutputStream());
    assertThat(((Number) invoke(shared, "compactMetadataDecodeCount")).longValue()).isZero();
    UseTaskManifest reopened = UseTaskManifest.reopen(storageBytes(shared));
    assertThat(((Number) invoke(reopened, "compactMetadataDecodeCount")).longValue()).isZero();
    assertThat(reopened.canonicalSha256()).isEqualTo(planned.canonicalSha256());
  }

  @Test
  void canonicalByteSpliceUsesUtf8OffsetsAndOnlyTheTopLevelSourceSetAcrossFieldPositions() {
    for (int position = 0; position < 3; position++) {
      ObjectNode recipe = JSON.objectNode().put("aUnicode", "汉🙂\n\"").put("zTail", "suffix");
      recipe.putObject("aNested").putObject("sourceSet").putArray("bodyRefs").add("unrelated-nested-ref");
      ObjectNode source = recipe.putObject("sourceSet");
      if (position > 0) source.put("aMetadata", "前缀🙂");
      if (position < 2) source.put("zMetadata", "后缀汉");
      ArrayNode bodies = source.putArray("bodies");
      if (position != 1) {
        bodies.addObject().put("bodyRef", "body-z").put("language", "java").put("text", "汉🙂\n");
        bodies.addObject().put("bodyRef", "body-a").put("language", "java").put("text", "");
      }
      List<String> entries = List.of("entry-" + position);
      List<String> uses = List.of("use-" + position);
      String ref = legacyTaskRef("shared-test", entries, uses, recipe);
      UseTaskManifest manifest = shared(new UseTaskManifest(
          "shared-test", "a".repeat(64), "b".repeat(64),
          List.of(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe)),
          Map.of(), Map.of()));
      assertThat(((Number) invoke(manifest, "compactMetadataDecodeCount")).longValue()).isZero();
      assertThat(manifest.task(ref).recipe()).isEqualTo(recipe);
      UseTaskManifest reopened = UseTaskManifest.reopen(storageBytes(manifest));
      assertThat(((Number) invoke(reopened, "compactMetadataDecodeCount")).longValue()).isZero();
      assertThat(reopened.task(ref).recipe()).isEqualTo(recipe);
    }
  }

  @Test
  void unusualSourceSetKeyOrderStreamsExactLegacyBytesWithoutMetadataDecodes() {
    ObjectNode recipe = JSON.objectNode().put("Unicode-🙂", "保留\n\"");
    ObjectNode source = recipe.putObject("sourceSet");
    source.put("bodyMiddle", "must move after bodies in expanded canonical order");
    source.putArray("bodies").addObject().put("bodyRef", "body-order")
        .put("language", "java").put("text", "汉🙂 source");
    source.putArray("sourceUnits").addObject().put("unitRef", "unit-order").putNull("extension");
    source.putArray("necessaryLinks").addObject().put("linkRef", "link-order").put("role", "read");
    List<String> entries = List.of("entry-order");
    List<String> uses = List.of("use-order");
    String ref = legacyTaskRef("shared-test", entries, uses, recipe);
    UseTaskManifest manifest = shared(new UseTaskManifest(
        "shared-test", "a".repeat(64), "b".repeat(64),
        List.of(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe)),
        Map.of(), Map.of()));
    assertThat(((Number) invoke(manifest, "compactMetadataDecodeCount")).longValue()).isZero();
    ObjectNode independent = JSON.objectNode();
    independent.put("schemaVersion", "ontology-use-task-manifest-v1");
    independent.put("sourceKey", "shared-test");
    independent.put("materialFingerprint", "a".repeat(64));
    independent.put("oldManifestFingerprint", "b".repeat(64));
    ObjectNode task = independent.putArray("tasks").addObject();
    task.put("taskRef", ref).put("kind", "LOCAL");
    task.putArray("entryIds").add("entry-order");
    task.putArray("useRefs").add("use-order");
    task.putArray("dependencyTaskRefs");
    task.set("recipe", recipe);
    independent.putArray("singleTaskExpansions");
    independent.putArray("pairTaskExpansions");
    independent.put("taskCount", 1).put("dependencyEdgeCount", 0).put("computationReuseCount", 0).put("gapCount", 0);
    independent.put("integritySha256", UseTaskManifest.sha256(CODEC.encodeCanonical(independent)));
    ImmutableBytes logical = CODEC.encodeCanonical(independent);
    ObjectNode physical = independent.deepCopy();
    physical.put("schemaVersion", "ontology-use-task-manifest-with-shared-source-bodies");
    physical.putArray("sharedBodies").add(source.path("bodies").get(0).deepCopy());
    ObjectNode compactSource = (ObjectNode) physical.path("tasks").get(0).path("recipe").path("sourceSet");
    compactSource.remove("bodies");
    compactSource.putArray("bodyRefs").add("body-order");
    ImmutableBytes storage = CODEC.encodeCanonical(physical);
    assertThat(manifest.fingerprint()).isEqualTo(independent.path("integritySha256").asText());
    assertThat(manifest.task(ref).taskRef()).isEqualTo(ref);
    assertThat(manifest.canonicalJson()).isEqualTo(logical);
    assertThat(storageBytes(manifest)).isEqualTo(storage);
    manifest.writeStorageCanonical(java.io.OutputStream.nullOutputStream());
    assertThat(((Number) invoke(manifest, "compactMetadataDecodeCount")).longValue()).isZero();
    UseTaskManifest reopened = UseTaskManifest.reopen(storage);
    assertThat(reopened.canonicalJson()).isEqualTo(logical);
    assertThat(storageBytes(reopened)).isEqualTo(storage);
    assertThat(((Number) invoke(reopened, "compactMetadataDecodeCount")).longValue()).isZero();
    assertThat(manifest.task(ref).recipe()).isEqualTo(recipe);
    assertThat(reopened.task(ref).recipe()).isEqualTo(recipe);
  }

  @Test
  void plannerNeverExpandsARecipeBeforeExplicitRecipeAccess() {
    UseTaskManifest planned = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03Scoped());
    assertThat(((Number) invoke(planned, "recipeExpansionCount")).longValue()).isZero();
    planned.expandLegacyRoots(List.of());
    storageBytes(planned);
    assertThat(((Number) invoke(planned, "recipeExpansionCount")).longValue()).isZero();
    planned.tasks().get(0).recipe();
    assertThat(((Number) invoke(planned, "recipeExpansionCount")).longValue()).isEqualTo(1);
  }

  @Test
  void navigationRowsAreSharedByFullValueForEveryTaskAndFreshReopen() throws Exception {
    var fixture = navigationFixture();
    UseTaskManifest manifest = fixture.manifest();
    assertNavigationBytesAndIdentity(fixture, manifest);
    assertNavigationOwnership(manifest, fixture.recipes(), true);

    UseTaskManifest reopened = UseTaskManifest.reopen(storageBytes(manifest));
    assertNavigationBytesAndIdentity(fixture, reopened);
    assertNavigationOwnership(reopened, fixture.recipes(), true);
    UseTaskManifest legacy = UseTaskManifest.reopen(fixture.expectedLogical());
    assertNavigationOwnership(legacy, fixture.recipes(), true);
    assertThat(legacy.canonicalJson()).isEqualTo(fixture.expectedLogical());
    assertNavigationBytesAndIdentity(fixture, shared(legacy));
    ObjectNode snapshot = reopened.tasks().get(0).recipe();
    ((ArrayNode) snapshot.path("sourceSet").path("sourceUnits")).removeAll();
    assertNavigationBytesAndIdentity(fixture, reopened);
  }

  @Test
  void sharedMaterialsUsesOneCanonicalDictionaryAndPreservesEveryLogicalOccurrence() throws Exception {
    NavigationFixture fixture = navigationFixture();
    UseTaskManifest old = fixture.manifest();
    UseTaskManifest compact = materials(old);
    assertThat(compact.storageSchemaVersion()).isEqualTo("ontology-use-task-manifest-with-shared-materials");
    assertThat(compact.canonicalJson()).isEqualTo(fixture.expectedLogical());
    assertThat(compact.canonicalSha256()).isEqualTo(old.canonicalSha256());
    assertThat(compact.fingerprint()).isEqualTo(old.fingerprint());
    ObjectNode stored = storage(compact);
    assertThat(storageBytes(compact)).isEqualTo(CODEC.encodeCanonical(stored));
    assertThat(compact.storageSha256()).isEqualTo(UseTaskManifest.sha256(storageBytes(compact)));
    assertThat(storageBytes(shared(compact))).isEqualTo(fixture.expectedStorage());
    Map<ImmutableBytes, String> refsByValue = new java.util.LinkedHashMap<>();
    Map<String, JsonNode> valuesByRef = new java.util.LinkedHashMap<>();
    int count = 0;
    for (JsonNode row : stored.path("sharedNavigation")) {
      assertThat(row.fieldNames()).toIterable().containsExactlyInAnyOrder("ref", "value");
      String ref = "N" + (++count);
      assertThat(row.path("ref").asText()).isEqualTo(ref);
      ImmutableBytes bytes = CODEC.encodeCanonical(row.get("value"));
      assertThat(refsByValue.put(bytes, ref)).as("no repeated dictionary value").isNull();
      valuesByRef.put(ref, row.get("value"));
    }
    Map<ImmutableBytes, String> firstSeen = new java.util.LinkedHashMap<>();
    for (JsonNode task : stored.path("tasks")) {
      String taskRef = task.path("taskRef").asText();
      ObjectNode original = fixture.recipes().get(taskRef);
      for (String field : List.of("sourceUnits", "necessaryLinks")) {
        JsonNode rows = original.path("sourceSet").path(field);
        JsonNode refs = task.path("navigation").path(field);
        assertThat(task.path("recipe").path("sourceSet").has(field)).isFalse();
        assertThat(refs).hasSize(rows.size());
        for (int i = 0; i < rows.size(); i++) {
          ImmutableBytes bytes = CODEC.encodeCanonical(rows.get(i));
          String expected = firstSeen.computeIfAbsent(bytes, ignored -> "N" + (firstSeen.size() + 1));
          assertThat(refs.get(i).asText()).isEqualTo(expected);
          assertThat(valuesByRef.get(expected)).isEqualTo(rows.get(i));
        }
      }
    }
    assertThat(firstSeen).isEqualTo(refsByValue);
    long markerRows = valuesByRef.values().stream()
        .filter(value -> value.toString().contains("UNIQUE-SHARED-ROW-MARKER")).count();
    assertThat(markerRows).isPositive();
    assertThat(new String(storageBytes(compact).copyToByteArray(), StandardCharsets.UTF_8)
        .split("UNIQUE-SHARED-ROW-MARKER", -1)).hasSize((int) markerRows + 1);
    for (UseTaskManifest reopened : List.of(UseTaskManifest.reopen(storageBytes(compact)),
        UseTaskManifest.reopen(stored))) {
      assertThat(reopened.canonicalJson()).isEqualTo(fixture.expectedLogical());
      assertThat(storageBytes(reopened)).isEqualTo(storageBytes(compact));
      assertThat(storageBytes(shared(reopened))).isEqualTo(fixture.expectedStorage());
      assertNavigationOwnership(reopened, fixture.recipes(), true);
      for (var task : reopened.tasks()) {
        assertThat(task.recipe()).isEqualTo(fixture.recipes().get(task.taskRef()));
        assertThat(task.taskRef()).isEqualTo(legacyTaskRef("shared-test", task.entryIds(), task.useRefs(), task.recipe()));
      }
      ObjectNode detached = reopened.tasks().get(0).recipe();
      ((ArrayNode) detached.path("sourceSet").path("sourceUnits")).removeAll();
      assertThat(reopened.canonicalJson()).isEqualTo(fixture.expectedLogical());
    }
    String nested = "{\"manifest\":" + new String(storageBytes(compact).copyToByteArray(), StandardCharsets.UTF_8)
        + ",\"tail\":true}";
    int[] markerTextReads = {0};
    try (var parser = new com.fasterxml.jackson.core.util.JsonParserDelegate(new ObjectMapper().createParser(nested)) {
      @Override public String getText() throws java.io.IOException {
        String value = super.getText();
        if (currentToken() == JsonToken.VALUE_STRING && "UNIQUE-SHARED-ROW-MARKER".equals(value))
          markerTextReads[0]++;
        return value;
      }
    }) {
      parser.nextToken(); parser.nextToken(); parser.nextToken();
      UseTaskManifest reopened = UseTaskManifest.reopen(parser);
      assertThat(parser.currentToken()).isEqualTo(JsonToken.END_OBJECT);
      assertThat(parser.nextToken()).isEqualTo(JsonToken.FIELD_NAME);
      assertThat(parser.currentName()).isEqualTo("tail");
      assertThat(reopened.canonicalJson()).isEqualTo(fixture.expectedLogical());
    }
    assertThat(markerTextReads[0]).as("each dictionary marker is decoded once per nested reopen")
        .isEqualTo((int) markerRows);
  }

  @Test
  void sharedMaterialsReaderRejectsMalformedDuplicateDanglingAndUnusedDictionaryRows() {
    UseTaskManifest manifest = materials(navigationFixture().manifest());
    ObjectNode missing = storage(manifest);
    missing.remove("sharedNavigation");
    reject(missing);
    ObjectNode missingRef = storage(manifest);
    ((ArrayNode) missingRef.path("tasks").get(0).path("navigation").path("sourceUnits"))
        .set(0, JSON.textNode("N999999"));
    reject(missingRef);
    ObjectNode unused = storage(manifest);
    ArrayNode unusedRows = (ArrayNode) unused.path("sharedNavigation");
    String unusedRef = "N" + (unusedRows.size() + 1);
    unusedRows.addObject().put("ref", unusedRef).putObject("value").put("unused", true);
    reject(unused);
    ObjectNode duplicate = storage(manifest);
    ArrayNode duplicateRows = (ArrayNode) duplicate.path("sharedNavigation");
    ObjectNode duplicateRow = ((ObjectNode) duplicateRows.get(0)).deepCopy();
    duplicateRow.put("ref", "N" + (duplicateRows.size() + 1));
    duplicateRows.add(duplicateRow);
    reject(duplicate);
    ObjectNode reusedId = storage(manifest);
    ((ObjectNode) reusedId.path("sharedNavigation").get(1)).put("ref", "N1");
    reject(reusedId);
    ObjectNode nonSequential = storage(manifest);
    ((ObjectNode) nonSequential.path("sharedNavigation").get(0)).put("ref", "N0");
    reject(nonSequential);
    ObjectNode reordered = storage(manifest);
    ArrayNode dictionary = (ArrayNode) reordered.path("sharedNavigation");
    JsonNode firstValue = dictionary.get(0).get("value").deepCopy();
    ((ObjectNode) dictionary.get(0)).set("value", dictionary.get(1).get("value").deepCopy());
    ((ObjectNode) dictionary.get(1)).set("value", firstValue);
    for (JsonNode task : reordered.path("tasks")) {
      for (String name : List.of("sourceUnits", "necessaryLinks")) {
        ArrayNode refs = (ArrayNode) task.path("navigation").path(name);
        for (int index = 0; index < refs.size(); index++) {
          if ("N1".equals(refs.get(index).asText())) refs.set(index, JSON.textNode("N2"));
          else if ("N2".equals(refs.get(index).asText())) refs.set(index, JSON.textNode("N1"));
        }
      }
    }
    reject(reordered);
    ObjectNode extraRowField = storage(manifest);
    ((ObjectNode) extraRowField.path("sharedNavigation").get(0)).put("unknown", true);
    reject(extraRowField);
    ObjectNode inlineAndRef = storage(manifest);
    ((ObjectNode) inlineAndRef.path("tasks").get(0).path("recipe").path("sourceSet"))
        .putArray("sourceUnits");
    reject(inlineAndRef);
    ObjectNode malformed = storage(manifest);
    ((ObjectNode) malformed.path("tasks").get(0).path("navigation")).put("sourceUnits", "N1");
    reject(malformed);
    ObjectNode extra = storage(manifest);
    ((ObjectNode) extra.path("tasks").get(0).path("navigation")).put("unknown", true);
    reject(extra);
    String canonical = new String(storageBytes(manifest).copyToByteArray(), StandardCharsets.UTF_8);
    assertThatThrownBy(() -> UseTaskManifest.reopen(bytes(" " + canonical)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> UseTaskManifest.reopen(bytes("{\"sharedNavigation\":[]," + canonical.substring(1))))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void plannedAndReopenedTasksRetainSharedRowsRatherThanPerTaskNavigationBuffers() throws Exception {
    UseTaskManifest planned = shared(OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03Scoped()));
    Map<String, ObjectNode> recipes = new java.util.LinkedHashMap<>();
    for (var task : planned.tasks()) recipes.put(task.taskRef(), task.recipe());
    var logical = planned.canonicalJson();
    var physical = storageBytes(planned);
    assertNavigationOwnership(planned, recipes, false);
    UseTaskManifest reopened = UseTaskManifest.reopen(physical);
    assertNavigationOwnership(reopened, recipes, false);
    assertThat(reopened.canonicalJson()).isEqualTo(logical);
    assertThat(storageBytes(reopened)).isEqualTo(physical);
    for (var task : reopened.tasks()) assertThat(task.recipe()).isEqualTo(recipes.get(task.taskRef()));
  }

  @Test
  void legacyUnfamiliarNavigationShapesPreserveMissingNullAndNonArrayValues() {
    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    Map<String, ObjectNode> recipes = new java.util.LinkedHashMap<>();
    for (int shape = 0; shape < 5; shape++) {
      ObjectNode recipe = JSON.objectNode().put("shape", shape);
      if (shape == 0) recipe.putNull("sourceSet");
      if (shape >= 1) {
        ObjectNode source = recipe.putObject("sourceSet");
        if (shape == 1) source.putNull("sourceUnits");
        if (shape == 2) source.putObject("sourceUnits").put("extension", "retained");
        if (shape == 3) source.put("necessaryLinks", "legacy scalar");
        if (shape == 4) {
          source.putArray("sourceUnits").addNull().add("legacy scalar").addObject().put("extra", "retained");
          source.putNull("necessaryLinks");
        }
      }
      List<String> entries = List.of("shape-entry-" + shape), uses = List.of("shape-use-" + shape);
      String ref = legacyTaskRef("shared-test", entries, uses, recipe);
      tasks.add(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe));
      recipes.put(ref, recipe.deepCopy());
    }
    UseTaskManifest legacy = new UseTaskManifest("shared-test", "a".repeat(64), "b".repeat(64),
        tasks, Map.of(), Map.of());
    var logical = legacy.canonicalJson();
    var physical = storageBytes(shared(legacy));
    UseTaskManifest compact = materials(legacy);
    for (UseTaskManifest actual : List.of(legacy, UseTaskManifest.reopen(logical),
        UseTaskManifest.reopen(physical), compact, UseTaskManifest.reopen(storageBytes(compact)))) {
      assertThat(actual.canonicalJson()).isEqualTo(logical);
      for (var task : actual.tasks()) assertThat(task.recipe()).isEqualTo(recipes.get(task.taskRef()));
    }
    assertThat(storageBytes(shared(UseTaskManifest.reopen(physical)))).isEqualTo(physical);
  }

  private record NavigationFixture(UseTaskManifest manifest, Map<String, ObjectNode> recipes,
      ImmutableBytes expectedLogical, ImmutableBytes expectedStorage) {}

  private static NavigationFixture navigationFixture() {
    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    Map<String, ObjectNode> recipes = new java.util.LinkedHashMap<>();
    ObjectNode body = JSON.objectNode().put("bodyRef", "body-common")
        .put("language", "java").put("text", "原文🙂\n");
    for (int i = 0; i < 24; i++) {
      ObjectNode recipe = JSON.objectNode().put("kindVariant", "fixture").put("scope", i);
      recipe.putObject("navigation").put("unknownOriginal", "must survive");
      recipe.putNull("explicitNull");
      recipe.putObject("unknownExtension").put("retained", "完整");
      recipe.putArray("gaps").addObject().put("code", "unresolved");
      ObjectNode source = recipe.putObject("sourceSet");
      source.put("bodyMiddle", "preserve unusual field order");
      source.putArray("bodies").add(body.deepCopy());
      ArrayNode units = source.putArray("sourceUnits");
      ObjectNode common = JSON.objectNode().put("unitRef", "same-unit")
          .put("note", "UNIQUE-SHARED-ROW-MARKER");
      common.putArray("useRefs").add("left");
      common.putNull("optional");
      units.add(common.deepCopy());
      units.add(common.deepCopy());
      ObjectNode variant = common.deepCopy();
      ((ArrayNode) variant.path("useRefs")).set(0, JSON.textNode(i % 2 == 0 ? "left" : "right"));
      units.add(variant);
      units.add(common.deepCopy());
      units.addObject().put("unitRef", "collision-unit").put("payload", i % 2 == 0 ? "Aa" : "BB");
      ArrayNode links = source.putArray("necessaryLinks");
      links.addObject().put("linkRef", "same-link").put("from", "a").put("to", "b")
          .put("role", i % 2 == 0 ? "read" : "write");
      links.add(links.get(0).deepCopy());
      List<String> entries = List.of("entry-" + i), uses = List.of("use-" + i);
      String ref = legacyTaskRef("shared-test", entries, uses, recipe);
      tasks.add(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe));
      recipes.put(ref, recipe.deepCopy());
    }
    UseTaskManifest manifest = shared(new UseTaskManifest("shared-test", "a".repeat(64),
        "b".repeat(64), tasks, Map.of(), Map.of()));
    ObjectNode logical = JSON.objectNode().put("schemaVersion", "ontology-use-task-manifest-v1")
        .put("sourceKey", "shared-test").put("materialFingerprint", "a".repeat(64))
        .put("oldManifestFingerprint", "b".repeat(64));
    ArrayNode expectedTasks = logical.putArray("tasks");
    tasks.stream().sorted(java.util.Comparator.comparing(UseTaskManifest.Task::taskRef)).forEach(task -> {
      ObjectNode row = expectedTasks.addObject().put("taskRef", task.taskRef()).put("kind", "LOCAL");
      row.putArray("entryIds").add(task.entryIds().get(0));
      row.putArray("useRefs").add(task.useRefs().get(0));
      row.putArray("dependencyTaskRefs");
      row.set("recipe", recipes.get(task.taskRef()).deepCopy());
    });
    logical.putArray("singleTaskExpansions");
    logical.putArray("pairTaskExpansions");
    logical.put("taskCount", 24).put("dependencyEdgeCount", 0).put("computationReuseCount", 0).put("gapCount", 24);
    logical.put("integritySha256", UseTaskManifest.sha256(CODEC.encodeCanonical(logical)));
    ObjectNode physical = logical.deepCopy();
    physical.put("schemaVersion", "ontology-use-task-manifest-with-shared-source-bodies");
    physical.putArray("sharedBodies").add(body.deepCopy());
    for (JsonNode task : physical.path("tasks")) {
      ObjectNode source = (ObjectNode) task.path("recipe").path("sourceSet");
      source.remove("bodies");
      source.putArray("bodyRefs").add("body-common");
    }
    return new NavigationFixture(manifest, recipes, CODEC.encodeCanonical(logical), CODEC.encodeCanonical(physical));
  }

  private static void assertNavigationBytesAndIdentity(NavigationFixture fixture, UseTaskManifest manifest) {
    assertThat(manifest.canonicalJson()).isEqualTo(fixture.expectedLogical());
    assertThat(storageBytes(manifest)).isEqualTo(fixture.expectedStorage());
    for (var task : manifest.tasks()) {
      ObjectNode expected = fixture.recipes().get(task.taskRef());
      assertThat(task.recipe()).isEqualTo(expected);
      assertThat(task.taskRef()).isEqualTo(legacyTaskRef("shared-test", task.entryIds(), task.useRefs(), expected));
    }
  }

  private static void assertNavigationOwnership(UseTaskManifest manifest, Map<String, ObjectNode> recipes,
      boolean expectSharing) throws Exception {
    Map<ImmutableBytes, Object> interned = new java.util.HashMap<>();
    int rowCount = 0, sharedRows = 0;
    for (var task : manifest.tasks()) {
      JsonNode source = recipes.get(task.taskRef()).path("sourceSet");
      if (!source.isObject()) continue;
      Object frozen = field(task, "recipe");
      Object navigation = field(frozen, "navigation");
      assertThat(navigation).as("navigation references exist for task %s", task.taskRef()).isNotNull();
      for (String name : List.of("sourceUnits", "necessaryLinks")) {
        JsonNode expectedRows = source.path(name);
        if (!expectedRows.isArray()) continue;
        @SuppressWarnings("unchecked")
        List<Object> references = (List<Object>) field(navigation, name.equals("sourceUnits") ? "units" : "links");
        assertThat(references).hasSize(expectedRows.size());
        for (int i = 0; i < references.size(); i++) {
          ImmutableBytes bytes = CODEC.encodeCanonical(expectedRows.get(i));
          Object compact = optionalField(frozen, "compact");
          if (compact instanceof byte[] retained) {
            assertThat(new String(retained, StandardCharsets.UTF_8))
                .as("task-local metadata must not retain the complete navigation row")
                .doesNotContain(new String(bytes.copyToByteArray(), StandardCharsets.UTF_8));
          }
          Object previous = interned.putIfAbsent(bytes, references.get(i));
          if (previous != null) {
            sharedRows++;
            assertThat(references.get(i)).as("equal canonical rows share the same owner").isSameAs(previous);
          }
          rowCount++;
        }
      }
      Object compact = optionalField(frozen, "compact");
      if (compact instanceof byte[] bytes) {
        assertThat(new String(bytes, StandardCharsets.UTF_8)).doesNotContain("UNIQUE-SHARED-ROW-MARKER");
      }
    }
    assertThat(rowCount).isPositive();
    if (expectSharing) assertThat(sharedRows).as("fixture must actually exercise repeated full rows").isPositive();
    ObjectNode aa = JSON.objectNode().put("unitRef", "collision-unit").put("payload", "Aa");
    ObjectNode bb = JSON.objectNode().put("unitRef", "collision-unit").put("payload", "BB");
    ImmutableBytes first = CODEC.encodeCanonical(aa), second = CODEC.encodeCanonical(bb);
    assertThat(first.hashCode()).isEqualTo(second.hashCode());
    if (expectSharing) {
      assertThat(interned).containsKeys(first, second);
      assertThat(first).isNotEqualTo(second);
      assertThat(interned.get(first)).isNotSameAs(interned.get(second));
    }
  }

  private static Object field(Object target, String name) throws Exception {
    Object result = optionalField(target, name);
    assertThat(result).as("shared navigation field %s", name).isNotNull();
    return result;
  }

  private static Object optionalField(Object target, String name) throws Exception {
    try {
      var field = target.getClass().getDeclaredField(name);
      field.setAccessible(true);
      return field.get(target);
    } catch (NoSuchFieldException missing) {
      return null;
    }
  }

  private static UseTaskManifest manifest() {
    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    for (int i = 0; i < 4; i++) {
      ObjectNode recipe = JSON.objectNode().put("kindVariant", "fixture").put("scope", i);
      recipe.putNull("explicitNull");
      recipe.putArray("gaps").addObject().put("code", "still-unresolved");
      ObjectNode source = recipe.putObject("sourceSet");
      ArrayNode bodies = source.putArray("bodies");
      // Preserve body array order independently of the sorted dictionary order.
      bodies.addObject().put("bodyRef", "body-z").put("language", "java").put("text", "汉🙂\\\"\n".repeat(500));
      bodies.addObject().put("bodyRef", "body-a").put("language", "javascript").put("text", "");
      source.putArray("sourceUnits").addObject().put("unitRef", "unit-" + i)
          .putArray("useRefs").add("scope-use-" + i);
      ((ObjectNode) source.path("sourceUnits").get(0)).putArray("selectionRefs").add("scope-selection-" + i);
      source.putArray("necessaryLinks");
      List<String> entries = List.of("entry-" + i);
      List<String> uses = List.of("use-" + i);
      String ref = legacyTaskRef("shared-test", entries, uses, recipe);
      tasks.add(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe));
    }
    return shared(new UseTaskManifest("shared-test", "a".repeat(64), "b".repeat(64), tasks, Map.of(), Map.of()));
  }

  private static String legacyTaskRef(
      String source, List<String> entries, List<String> uses, ObjectNode recipe) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      List<String> framed = new ArrayList<>();
      framed.add(source);
      framed.add(OntologyUseKind.LOCAL.name());
      framed.addAll(entries);
      framed.add("useRefs");
      framed.addAll(uses);
      for (String value : framed) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        digest.update(ByteBuffer.allocate(4).putInt(bytes.length).array());
        digest.update(bytes);
      }
      byte[] bytes = CODEC.encodeCanonical(recipe).copyToByteArray();
      digest.update(ByteBuffer.allocate(4).putInt(bytes.length).array());
      digest.update(bytes);
      return "ontology-use-local-" + java.util.HexFormat.of().formatHex(digest.digest());
    } catch (java.security.NoSuchAlgorithmException unavailable) {
      throw new AssertionError(unavailable);
    }
  }

  private static UseTaskManifest shared(UseTaskManifest manifest) {
    return (UseTaskManifest) invoke(manifest, "asSharedSourceBodies");
  }

  private static UseTaskManifest materials(UseTaskManifest manifest) {
    return (UseTaskManifest) invoke(manifest, "asSharedMaterials");
  }

  private static ObjectNode storage(UseTaskManifest manifest) {
    return (ObjectNode) invoke(manifest, "storageJson");
  }

  private static ImmutableBytes storageBytes(UseTaskManifest manifest) {
    return (ImmutableBytes) invoke(manifest, "storageCanonicalJson");
  }

  private static Object invoke(UseTaskManifest manifest, String name) {
    try {
      var method = UseTaskManifest.class.getDeclaredMethod(name);
      method.setAccessible(true);
      return method.invoke(manifest);
    } catch (InvocationTargetException failed) {
      throw new AssertionError(failed.getCause());
    } catch (ReflectiveOperationException missing) {
      throw new AssertionError("missing shared-body storage contract: " + name, missing);
    }
  }

  private static void reject(ObjectNode value) {
    assertThatThrownBy(() -> UseTaskManifest.reopen(value)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> UseTaskManifest.reopen(CODEC.encodeCanonical(value)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static ImmutableBytes bytes(String value) {
    return ImmutableBytes.copyOf(value.getBytes(StandardCharsets.UTF_8));
  }
}
