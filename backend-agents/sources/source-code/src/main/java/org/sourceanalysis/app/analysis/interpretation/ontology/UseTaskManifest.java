package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/**
 * Immutable P03 graph of frozen use-first tasks.
 *
 * <p>The graph binds actual P02 material and the unchanged old technical task directory. It is a
 * plan only: neither task recipes nor manifest metadata contain a model result or an execution
 * outcome.
 */
public final class UseTaskManifest {
  private static final String VERSION = "ontology-use-task-manifest-v1";
  private static final String SHARED_VERSION =
      "ontology-use-task-manifest-with-shared-source-bodies";
  private static final String MATERIALS_VERSION = "ontology-use-task-manifest-with-shared-materials";
  private static final ObjectMapper STREAM_READER =
      new ObjectMapper(JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build());
  private static final long MAX_ARRAY_LENGTH = Integer.MAX_VALUE - 8L;
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final Set<String> ROOT_FIELDS =
      Set.of(
          "schemaVersion",
          "sourceKey",
          "materialFingerprint",
          "oldManifestFingerprint",
          "tasks",
          "singleTaskExpansions",
          "pairTaskExpansions",
          "taskCount",
          "dependencyEdgeCount",
          "computationReuseCount",
          "gapCount",
          "integritySha256");

  private final String sourceKey;
  private final String materialFingerprint;
  private final String oldManifestFingerprint;
  private final List<Task> tasks;
  private final Map<String, Task> taskByRef;
  private final Map<String, List<String>> singleTaskExpansions;
  private final Map<String, List<String>> pairTaskExpansions;
  private final Counts counts;
  private final String fingerprint;
  private final String canonicalSha256;
  private final int canonicalJsonSize;
  private final Map<String, Body> sharedBodies;
  private final boolean sharedStorage;
  private final boolean materialsStorage;
  private final Map<NavigationRow, String> navigationReferences;
  private final String storageSha256;
  private final int storageJsonSize;

  UseTaskManifest(
      String sourceKey,
      String materialFingerprint,
      String oldManifestFingerprint,
      List<Task> tasks,
      Map<String, List<String>> singleTaskExpansions,
      Map<String, List<String>> pairTaskExpansions) {
    this(sourceKey, materialFingerprint, oldManifestFingerprint, tasks,
        singleTaskExpansions, pairTaskExpansions, false);
  }

  private UseTaskManifest(
      String sourceKey,
      String materialFingerprint,
      String oldManifestFingerprint,
      List<Task> tasks,
      Map<String, List<String>> singleTaskExpansions,
      Map<String, List<String>> pairTaskExpansions,
      boolean sharedStorage) {
    this.sourceKey = requiredText(sourceKey, "sourceKey");
    this.materialFingerprint = requiredHash(materialFingerprint, "materialFingerprint");
    this.oldManifestFingerprint = requiredHash(oldManifestFingerprint, "oldManifestFingerprint");
    BodyDictionary dictionary = new BodyDictionary();
    Set<Map<String, Body>> imported = Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    for (Task task : Objects.requireNonNull(tasks, "tasks")) {
      Map<String, Body> bodies = Objects.requireNonNull(task, "task").recipe.bodies;
      if (imported.add(bodies)) for (Body body : bodies.values()) {
        if (dictionary.accepts(body)) dictionary.add(body);
        else if (sharedStorage) throw new IllegalArgumentException("conflicting shared source bodies");
      }
    }
    this.sharedBodies = dictionary.freeze();
    NavigationRows navigationRows = new NavigationRows();
    this.tasks = frozenTasks(tasks.stream().map(task -> task.withBodies(sharedBodies, navigationRows)).toList());
    this.sharedStorage = sharedStorage;
    this.materialsStorage = false;
    this.navigationReferences = Map.of();
    this.taskByRef = indexTasks(this.tasks);
    this.singleTaskExpansions = frozenExpansions(singleTaskExpansions, "singleTaskExpansions");
    this.pairTaskExpansions = frozenExpansions(pairTaskExpansions, "pairTaskExpansions");
    validateGraph();
    this.counts = deriveCounts(this.tasks);

    MessageDigest fingerprintDigest = sha256Digest();
    writeCanonicalManifest(
        new DigestOutputStream(OutputStream.nullOutputStream(), fingerprintDigest), false);
    this.fingerprint = java.util.HexFormat.of().formatHex(fingerprintDigest.digest());

    MessageDigest canonicalDigest = sha256Digest();
    long signedSize =
        writeCanonicalManifest(
            new DigestOutputStream(OutputStream.nullOutputStream(), canonicalDigest), true);
    this.canonicalSha256 = java.util.HexFormat.of().formatHex(canonicalDigest.digest());
    this.canonicalJsonSize = checkedCanonicalJsonSize(signedSize);
    if (sharedStorage) {
      MessageDigest storageDigest = sha256Digest();
      this.storageJsonSize = checkedCanonicalJsonSize(writeCanonicalManifest(
          new DigestOutputStream(OutputStream.nullOutputStream(), storageDigest), true, true));
      this.storageSha256 = java.util.HexFormat.of().formatHex(storageDigest.digest());
    } else {
      this.storageJsonSize = canonicalJsonSize;
      this.storageSha256 = canonicalSha256;
    }
  }

  private UseTaskManifest(UseTaskManifest original, boolean materials) {
    this.sourceKey = original.sourceKey;
    this.materialFingerprint = original.materialFingerprint;
    this.oldManifestFingerprint = original.oldManifestFingerprint;
    this.tasks = original.tasks;
    this.taskByRef = original.taskByRef;
    this.singleTaskExpansions = original.singleTaskExpansions;
    this.pairTaskExpansions = original.pairTaskExpansions;
    this.counts = original.counts;
    this.fingerprint = original.fingerprint;
    this.canonicalSha256 = original.canonicalSha256;
    this.canonicalJsonSize = original.canonicalJsonSize;
    this.sharedBodies = original.sharedBodies;
    this.sharedStorage = true;
    this.materialsStorage = materials;
    Map<NavigationRow, String> refs = new LinkedHashMap<>();
    if (materials) for (Task task : tasks) {
      Navigation navigation = task.recipe.navigation;
      if (navigation == null) continue;
      for (List<NavigationRow> rows : List.of(navigation.units == null ? List.<NavigationRow>of() : navigation.units,
          navigation.links == null ? List.<NavigationRow>of() : navigation.links))
        for (NavigationRow row : rows) refs.computeIfAbsent(row, ignored -> "N" + (refs.size() + 1));
    }
    this.navigationReferences = Collections.unmodifiableMap(refs);
    MessageDigest storageDigest = sha256Digest();
    this.storageJsonSize = checkedCanonicalJsonSize(writeCanonicalManifest(
        new DigestOutputStream(OutputStream.nullOutputStream(), storageDigest), true, true));
    this.storageSha256 = java.util.HexFormat.of().formatHex(storageDigest.digest());
  }

  public String sourceKey() {
    return sourceKey;
  }

  /** Returns the immutable P02 material identity embedded in this manifest. */
  public String materialFingerprint() {
    return materialFingerprint;
  }

  /** Returns the immutable old technical-manifest identity embedded in this manifest. */
  public String oldManifestFingerprint() {
    return oldManifestFingerprint;
  }

  /** Returns all graph nodes in stable task-reference order. */
  public List<Task> tasks() {
    return tasks;
  }

  /** Returns one graph node, rejecting an unknown task reference. */
  public Task task(String taskRef) {
    Task task = taskByRef.get(requiredText(taskRef, "taskRef"));
    if (task == null) throw new IllegalArgumentException("unknown use task reference: " + taskRef);
    return task;
  }

  /** Returns a defensive, complete persisted representation. */
  public ObjectNode toJson() {
    ObjectNode root = unsignedJson();
    root.put("integritySha256", fingerprint);
    return root;
  }

  /** Returns canonical UTF-8 persistence bytes. */
  public ImmutableBytes canonicalJson() {
    ExactByteArrayOutputStream output = new ExactByteArrayOutputStream(canonicalJsonSize);
    long written = writeCanonicalManifest(output, true);
    if (written != canonicalJsonSize) {
      throw new IllegalStateException("canonical use task manifest length changed during encoding");
    }
    return output.snapshot(canonicalJsonSize);
  }

  /** Selects the explicit shared-body storage contract without expanding or copying task recipes. */
  public UseTaskManifest asSharedSourceBodies() {
    if (sharedStorage && !materialsStorage) return this;
    for (Task task : tasks) {
      if (!task.recipe.shareable) {
        throw new IllegalArgumentException("legacy recipe shape cannot use shared source body storage");
      }
    }
    return new UseTaskManifest(this, false);
  }

  /** Selects the explicit shared-body and full-value navigation storage contract. */
  public UseTaskManifest asSharedMaterials() {
    if (materialsStorage) return this;
    for (Task task : tasks) if (!task.recipe.shareable)
      throw new IllegalArgumentException("legacy recipe shape cannot use shared materials storage");
    return new UseTaskManifest(this, true);
  }

  /** Returns the schema of this carrier; its logical graph always remains manifest-v1. */
  public String storageSchemaVersion() {
    return materialsStorage ? MATERIALS_VERSION : sharedStorage ? SHARED_VERSION : VERSION;
  }

  /** Returns a defensive representation of the explicitly selected storage contract. */
  public ObjectNode storageJson() {
    if (!sharedStorage) return toJson();
    if (materialsStorage) return object(CODEC.parseCanonical(storageCanonicalJson()), "manifest");
    ObjectNode root = unsignedJson(true);
    root.put("integritySha256", fingerprint);
    return root;
  }

  /** Returns exact canonical bytes of the explicitly selected storage contract. */
  public ImmutableBytes storageCanonicalJson() {
    if (!sharedStorage) return canonicalJson();
    ExactByteArrayOutputStream output = new ExactByteArrayOutputStream(storageJsonSize);
    if (writeCanonicalManifest(output, true, true) != storageJsonSize) {
      throw new IllegalStateException("canonical use task storage length changed during encoding");
    }
    return output.snapshot(storageJsonSize);
  }

  /** Streams canonical storage bytes to a caller-owned sink, without retaining the full transport. */
  public void writeStorageCanonical(OutputStream output) {
    Objects.requireNonNull(output, "output");
    // Caller sinks may retain write arguments. One scratch buffer keeps owned recipe/body arrays
    // private without allocating a transfer buffer for each source-body reference.
    OutputStream isolated = new OutputStream() {
      private final byte[] scratch = new byte[8192];

      @Override public void write(int value) throws IOException {
        output.write(value);
      }

      @Override public void write(byte[] value, int offset, int length) throws IOException {
        int remaining = length;
        int sourceOffset = offset;
        while (remaining > 0) {
          int copied = Math.min(remaining, scratch.length);
          System.arraycopy(value, sourceOffset, scratch, 0, copied);
          output.write(scratch, 0, copied);
          sourceOffset += copied;
          remaining -= copied;
        }
      }
    };
    // Coalesce small field/row fragments before crossing the caller boundary. Keep isolation
    // underneath this buffer: BufferedOutputStream may directly forward a large write array.
    // Flushing isolated does not flush or close the caller-owned stream.
    java.io.BufferedOutputStream buffered = new java.io.BufferedOutputStream(isolated, 8192);
    try {
      if (writeCanonicalManifest(buffered, true, sharedStorage) != storageJsonSize) {
        throw new IllegalStateException("canonical use task storage length changed during encoding");
      }
      buffered.flush();
    } catch (IOException failure) {
      throw new IllegalStateException("cannot stream canonical use task storage", failure);
    }
  }

  /** Returns the already derived canonical storage byte length without another encoding pass. */
  public int storageJsonSize() {
    return storageJsonSize;
  }

  /** Returns the physical storage digest, distinct from the expanded logical graph digest. */
  public String storageSha256() {
    return storageSha256;
  }

  long recipeExpansionCount() {
    long result = 0;
    for (Task task : tasks) result = Math.addExact(result, task.recipeExpansions.get());
    return result;
  }

  long compactMetadataDecodeCount() {
    long result = 0;
    for (Task task : tasks) result = Math.addExact(result, task.recipe.metadataDecodes.get());
    return result;
  }

  /** Returns the integrity fingerprint of the complete graph excluding its derived integrity field. */
  public String fingerprint() {
    return fingerprint;
  }

  /** Returns the SHA-256 of complete canonical manifest-v1 bytes, including integritySha256. */
  public String canonicalSha256() {
    return canonicalSha256;
  }

  /**
   * Expands only explicitly selected old singleton/pair task references and their dependency
   * closure. A selected singleton never implies an unselected old technical pair.
   */
  public List<Task> expandSelection(
      java.util.Collection<String> selectedSingleTaskRefs,
      java.util.Collection<String> selectedPairTaskRefs) {
    Set<String> selectedSingles = uniqueSelected(selectedSingleTaskRefs, "selected singleton");
    Set<String> selectedPairs = uniqueSelected(selectedPairTaskRefs, "selected pair");
    LinkedHashSet<String> roots = new LinkedHashSet<>();
    for (String taskRef : selectedSingles) {
      List<String> expansion = singleTaskExpansions.get(taskRef);
      if (expansion == null) {
        throw new IllegalArgumentException("unknown selected singleton task reference: " + taskRef);
      }
      if (expansion.isEmpty()) {
        throw new IllegalArgumentException(
            "selected singleton task reference has no use-task expansion: " + taskRef);
      }
      roots.addAll(expansion);
    }
    for (String taskRef : selectedPairs) {
      List<String> expansion = pairTaskExpansions.get(taskRef);
      if (expansion == null) {
        throw new IllegalArgumentException("unknown selected pair task reference: " + taskRef);
      }
      roots.addAll(expansion);
    }

    LinkedHashSet<String> closure = new LinkedHashSet<>();
    for (String root : roots) addDependencies(root, closure);
    List<Task> result = new ArrayList<>();
    for (String taskRef : closure) result.add(task(taskRef));
    result.sort(Comparator.comparing(Task::taskRef));
    return List.copyOf(result);
  }

  /** Expands a flat selection of old technical roots using their manifest-owned classes. */
  public List<Task> expandLegacyRoots(java.util.Collection<String> selectedTaskRefs) {
    Set<String> selected = uniqueSelected(selectedTaskRefs, "selected legacy root");
    List<String> singles = new ArrayList<>();
    List<String> pairs = new ArrayList<>();
    for (String ref : selected) {
      boolean single = singleTaskExpansions.containsKey(ref);
      boolean pair = pairTaskExpansions.containsKey(ref);
      if (single == pair) {
        throw new IllegalArgumentException("unknown or ambiguous selected legacy root: " + ref);
      }
      (single ? singles : pairs).add(ref);
    }
    return expandSelection(singles, pairs);
  }

  /** Reopens exact canonical legacy or explicitly shared-body storage bytes. */
  public static UseTaskManifest reopen(ImmutableBytes canonicalJson) {
    Objects.requireNonNull(canonicalJson, "canonicalJson");
    try (InputStream input = canonicalJson.openStream();
        JsonParser parser = STREAM_READER.createParser(input)) {
      UseTaskManifest manifest = reopen(parser);
      if (parser.nextToken() != null || !sha256(canonicalJson).equals(manifest.storageSha256())) {
        throw new IllegalArgumentException("use task manifest contains non-derived metadata");
      }
      return manifest;
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (IOException exception) {
      throw new IllegalArgumentException("cannot reopen use task manifest", exception);
    }
  }

  /** Reads one child object without consuming the parent's following token. */
  public static UseTaskManifest reopen(JsonParser parser) {
    Objects.requireNonNull(parser, "parser");
    parser.enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
    try {
      if (parser.currentToken() == null) parser.nextToken();
      if (parser.currentToken() != JsonToken.START_OBJECT) {
        throw new IllegalArgumentException("manifest must be an object");
      }
      ObjectNode metadata = JSON.objectNode();
      List<Task> tasks = new ArrayList<>();
      BodyDictionary dictionary = new BodyDictionary();
      Set<String> seen = new LinkedHashSet<>();
      // Canonical field order places schemaVersion and sharedBodies before tasks.
      while (parser.nextToken() != JsonToken.END_OBJECT) {
        if (parser.currentToken() != JsonToken.FIELD_NAME) {
          throw new IllegalArgumentException("manifest must contain named fields");
        }
        String field = parser.currentName();
        if (!seen.add(field)) throw new IllegalArgumentException("duplicate manifest field");
        parser.nextToken();
        if ("tasks".equals(field)) {
          if (parser.currentToken() != JsonToken.START_ARRAY) throw new IllegalArgumentException("tasks must be an array");
          boolean materials = MATERIALS_VERSION.equals(metadata.path("schemaVersion").asText());
          boolean shared = materials || SHARED_VERSION.equals(metadata.path("schemaVersion").asText());
          String previous = null;
          while (parser.nextToken() != JsonToken.END_ARRAY) {
            ObjectNode value = object(STREAM_READER.readTree(parser), "task");
            Task task = readTask(value, shared, materials, dictionary);
            requireStrictlyAscending(previous, task.taskRef, "tasks");
            previous = task.taskRef;
            tasks.add(task);
          }
          metadata.set(field, JSON.arrayNode());
        } else if ("sharedNavigation".equals(field)) {
          if (parser.currentToken() != JsonToken.START_ARRAY) throw new IllegalArgumentException("sharedNavigation must be an array");
          while (parser.nextToken() != JsonToken.END_ARRAY)
            dictionary.addNavigation(object(STREAM_READER.readTree(parser), "shared navigation row"));
          metadata.set(field, JSON.arrayNode());
        } else if ("sharedBodies".equals(field)) {
          if (parser.currentToken() != JsonToken.START_ARRAY) throw new IllegalArgumentException("sharedBodies must be an array");
          String previous = null;
          while (parser.nextToken() != JsonToken.END_ARRAY) {
            Body body = Body.read(object(STREAM_READER.readTree(parser), "shared body"));
            requireStrictlyAscending(previous, body.ref, "sharedBodies");
            previous = body.ref;
            dictionary.add(body);
          }
          metadata.set(field, JSON.arrayNode());
        } else {
          if (!ROOT_FIELDS.contains(field)) throw new IllegalArgumentException("manifest has an invalid field set");
          metadata.set(field, STREAM_READER.readTree(parser));
        }
      }
      return reopenParts(metadata, tasks, dictionary);
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (IOException exception) {
      throw new IllegalArgumentException("cannot reopen use task manifest", exception);
    }
  }

  /** Reopens a previously decoded child while keeping each version's exact closed contract. */
  public static UseTaskManifest reopen(ObjectNode decoded) {
    Objects.requireNonNull(decoded, "decoded");
    boolean materials = MATERIALS_VERSION.equals(decoded.path("schemaVersion").asText());
    boolean shared = materials || SHARED_VERSION.equals(decoded.path("schemaVersion").asText());
    BodyDictionary dictionary = new BodyDictionary();
    if (shared) {
      String previous = null;
      for (JsonNode value : array(decoded.get("sharedBodies"), "sharedBodies")) {
        Body body = Body.read(object(value, "shared body"));
        requireStrictlyAscending(previous, body.ref, "sharedBodies");
        previous = body.ref;
        dictionary.add(body);
      }
    }
    if (materials) for (JsonNode value : array(decoded.get("sharedNavigation"), "sharedNavigation"))
      dictionary.addNavigation(object(value, "shared navigation row"));
    List<Task> tasks = new ArrayList<>();
    String previous = null;
    for (JsonNode value : array(decoded.get("tasks"), "tasks")) {
      Task task = readTask(object(value, "task"), shared, materials, dictionary);
      requireStrictlyAscending(previous, task.taskRef, "tasks");
      previous = task.taskRef;
      tasks.add(task);
    }
    return reopenParts(decoded, tasks, dictionary);
  }

  private static UseTaskManifest reopenParts(
      ObjectNode root, List<Task> tasks, BodyDictionary dictionary) {
    String version = text(root.get("schemaVersion"), "schemaVersion");
    boolean materials = MATERIALS_VERSION.equals(version);
    boolean shared = materials || SHARED_VERSION.equals(version);
    Set<String> fields = new LinkedHashSet<>(ROOT_FIELDS);
    if (shared) fields.add("sharedBodies");
    if (materials) fields.add("sharedNavigation");
    exact(root, fields, "manifest");
    if (!VERSION.equals(version) && !shared) {
      throw new IllegalArgumentException("unsupported use task manifest schema version");
    }
    if (shared) {
      Set<String> referenced = new LinkedHashSet<>();
      for (Task task : tasks) {
        if (task.recipe.bodyRefs != null) referenced.addAll(task.recipe.bodyRefs);
      }
      if (!referenced.equals(dictionary.view().keySet())) {
        throw new IllegalArgumentException("shared source body dictionary has missing or unused references");
      }
    }
    if (materials && dictionary.usedNavigation.size() != dictionary.navigationByRef.size())
      throw new IllegalArgumentException("shared navigation has unused references");
    UseTaskManifest manifest = new UseTaskManifest(
        text(root.get("sourceKey"), "sourceKey"),
        text(root.get("materialFingerprint"), "materialFingerprint"),
        text(root.get("oldManifestFingerprint"), "oldManifestFingerprint"),
        tasks,
        readExpansions(array(root.get("singleTaskExpansions"), "singleTaskExpansions")),
        readExpansions(array(root.get("pairTaskExpansions"), "pairTaskExpansions")), shared);
    if (materials) manifest = manifest.asSharedMaterials();
    validateCounts(manifest, root);
    if (!text(root.get("integritySha256"), "integritySha256").equals(manifest.fingerprint())) {
      throw new IllegalArgumentException("use task manifest integrity fingerprint does not match");
    }
    return manifest;
  }

  static String taskRefFor(
      String sourceKey, OntologyUseKind kind, List<String> entryIds,
      List<String> useRefs, ObjectNode recipe) {
    return taskRefFor(sourceKey, kind, entryIds, useRefs, FrozenRecipe.fromExpanded(recipe));
  }

  static String taskRefFor(
      String sourceKey, OntologyUseKind kind, List<String> entryIds,
      List<String> useRefs, FrozenRecipe recipe) {
    Objects.requireNonNull(kind, "kind");
    MessageDigest digest = sha256Digest();
    updateFramed(digest, sourceKey);
    updateFramed(digest, kind.name());
    for (String entryId : entryIds) updateFramed(digest, entryId);
    updateFramed(digest, "useRefs");
    for (String useRef : useRefs) updateFramed(digest, useRef);
    digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(recipe.expandedSize).array());
    recipe.writeExpanded(new DigestOutputStream(OutputStream.nullOutputStream(), digest));
    return "ontology-use-" + kind.name().toLowerCase(java.util.Locale.ROOT) + "-"
        + java.util.HexFormat.of().formatHex(digest.digest());
  }

  static String sha256(ImmutableBytes bytes) {
    MessageDigest digest = sha256Digest();
    try (InputStream input = bytes.openStream()) {
      input.transferTo(new DigestOutputStream(OutputStream.nullOutputStream(), digest));
    } catch (IOException exception) {
      throw new IllegalStateException("cannot hash immutable JSON", exception);
    }
    return java.util.HexFormat.of().formatHex(digest.digest());
  }

  /** Immutable graph node with defensive recipe boundaries. */
  public static final class Task {
    private final String taskRef;
    private final OntologyUseKind kind;
    private final List<String> entryIds;
    private final List<String> useRefs;
    private final List<String> dependencyTaskRefs;
    private final FrozenRecipe recipe;
    private final AtomicLong recipeExpansions;
    private final String computedSourceKey;

    public Task(
        String taskRef,
        OntologyUseKind kind,
        List<String> entryIds,
        List<String> useRefs,
        List<String> dependencyTaskRefs,
        ObjectNode recipe) {
      this(taskRef, kind, entryIds, useRefs, dependencyTaskRefs,
          FrozenRecipe.fromExpanded(recipe));
    }

    Task(String taskRef, OntologyUseKind kind, List<String> entryIds, List<String> useRefs,
        List<String> dependencyTaskRefs, FrozenRecipe recipe) {
      this(taskRef, kind, entryIds, useRefs, dependencyTaskRefs, recipe, new AtomicLong());
    }

    private Task(String taskRef, OntologyUseKind kind, List<String> entryIds, List<String> useRefs,
        List<String> dependencyTaskRefs, FrozenRecipe recipe, AtomicLong recipeExpansions) {
      this(taskRef, kind, entryIds, useRefs, dependencyTaskRefs, recipe, recipeExpansions, null);
    }

    private Task(String taskRef, OntologyUseKind kind, List<String> entryIds, List<String> useRefs,
        List<String> dependencyTaskRefs, FrozenRecipe recipe, AtomicLong recipeExpansions,
        String computedSourceKey) {
      this.taskRef = requiredText(taskRef, "taskRef");
      this.kind = Objects.requireNonNull(kind, "kind");
      this.entryIds = sortedUnique(entryIds, "entryIds");
      this.useRefs = sortedUnique(useRefs, "useRefs");
      this.dependencyTaskRefs = sortedUnique(dependencyTaskRefs, "dependencyTaskRefs");
      this.recipe = Objects.requireNonNull(recipe, "recipe");
      this.recipeExpansions = recipeExpansions;
      this.computedSourceKey = computedSourceKey;
    }

    static Task computed(String sourceKey, OntologyUseKind kind, List<String> entryIds,
        List<String> useRefs, FrozenRecipe recipe) {
      String ownedSourceKey = requiredText(sourceKey, "sourceKey");
      OntologyUseKind ownedKind = Objects.requireNonNull(kind, "kind");
      List<String> ownedEntries = sortedUnique(entryIds, "entryIds");
      List<String> ownedUses = sortedUnique(useRefs, "useRefs");
      FrozenRecipe ownedRecipe = Objects.requireNonNull(recipe, "recipe");
      String taskRef = taskRefFor(ownedSourceKey, ownedKind, ownedEntries, ownedUses, ownedRecipe);
      return new Task(taskRef, ownedKind, ownedEntries, ownedUses, List.of(), ownedRecipe,
          new AtomicLong(), ownedSourceKey);
    }

    Task withDependencies(List<String> dependencyTaskRefs) {
      return new Task(taskRef, kind, entryIds, useRefs, dependencyTaskRefs, recipe,
          recipeExpansions, computedSourceKey);
    }

    private Task withBodies(Map<String, Body> bodies, NavigationRows rows) {
      FrozenRecipe ownedRecipe = recipe.withBodies(bodies, rows);
      String ownedSourceKey = recipe.shareable && !ownedRecipe.shareable ? null : computedSourceKey;
      return new Task(taskRef, kind, entryIds, useRefs, dependencyTaskRefs,
          ownedRecipe, recipeExpansions, ownedSourceKey);
    }

    public String taskRef() {
      return taskRef;
    }

    public OntologyUseKind kind() {
      return kind;
    }

    public List<String> entryIds() {
      return entryIds;
    }

    public List<String> useRefs() {
      return useRefs;
    }

    public List<String> dependencyTaskRefs() {
      return dependencyTaskRefs;
    }

    public ObjectNode recipe() {
      recipeExpansions.incrementAndGet();
      return recipe.expand();
    }

    /** Returns a detached recipe view without the top-level sourceSet. */
    public ObjectNode recipeMetadata() {
      return recipe.metadata();
    }

    private ObjectNode toJson() {
      return taskJson(recipe());
    }

    private ObjectNode storageJson() {
      return taskJson(recipe.compactJson());
    }

    private void writeCanonical(ManifestWriter writer, boolean compact) throws IOException {
      writer.writeAscii("{");
      ManifestWriter fields = new ManifestWriter(writer.sink);
      fields.writeField("dependencyTaskRefs", strings(dependencyTaskRefs));
      fields.writeField("entryIds", strings(entryIds));
      fields.writeField("kind", JSON.textNode(kind.name()));
      fields.writeFieldPrefix("recipe");
      if (compact) recipe.writeCompact(fields.sink);
      else recipe.writeExpanded(fields.sink);
      fields.writeField("taskRef", JSON.textNode(taskRef));
      fields.writeField("useRefs", strings(useRefs));
      writer.writeAscii("}");
    }

    private void writeMaterials(ManifestWriter writer, Map<NavigationRow, String> refs) throws IOException {
      writer.writeAscii("{");
      ManifestWriter fields = new ManifestWriter(writer.sink);
      fields.writeField("dependencyTaskRefs", strings(dependencyTaskRefs));
      fields.writeField("entryIds", strings(entryIds));
      fields.writeField("kind", JSON.textNode(kind.name()));
      if (recipe.navigation != null) {
        ObjectNode navigation = JSON.objectNode();
        if (recipe.navigation.links != null) navigation.set("necessaryLinks", navigationRefs(recipe.navigation.links, refs));
        if (recipe.navigation.units != null) navigation.set("sourceUnits", navigationRefs(recipe.navigation.units, refs));
        fields.writeField("navigation", navigation);
      }
      fields.writeFieldPrefix("recipe");
      fields.sink.write(recipe.compact);
      fields.writeField("taskRef", JSON.textNode(taskRef));
      fields.writeField("useRefs", strings(useRefs));
      writer.writeAscii("}");
    }

    private static ArrayNode navigationRefs(List<NavigationRow> rows, Map<NavigationRow, String> refs) {
      ArrayNode values = JSON.arrayNode();
      for (NavigationRow row : rows) {
        String ref = refs.get(row);
        if (ref == null) throw new IllegalStateException("missing shared navigation row");
        values.add(ref);
      }
      return values;
    }

    private ObjectNode taskJson(ObjectNode recipeValue) {
      ObjectNode value = JSON.objectNode();
      value.put("taskRef", taskRef);
      value.put("kind", kind.name());
      value.set("entryIds", strings(entryIds));
      value.set("useRefs", strings(useRefs));
      value.set("dependencyTaskRefs", strings(dependencyTaskRefs));
      value.set("recipe", recipeValue);
      return value;
    }
  }

  private ObjectNode unsignedJson() {
    return unsignedJson(false);
  }

  private ObjectNode unsignedJson(boolean shared) {
    ObjectNode root = JSON.objectNode();
    root.put("schemaVersion", shared ? SHARED_VERSION : VERSION);
    root.put("sourceKey", sourceKey);
    root.put("materialFingerprint", materialFingerprint);
    root.put("oldManifestFingerprint", oldManifestFingerprint);
    ArrayNode taskValues = root.putArray("tasks");
    for (Task task : tasks) taskValues.add(shared ? task.storageJson() : task.toJson());
    if (shared) {
      ArrayNode bodies = root.putArray("sharedBodies");
      sharedBodies.values().forEach(body -> bodies.add(body.json()));
    }
    root.set("singleTaskExpansions", expansionsJson(singleTaskExpansions));
    root.set("pairTaskExpansions", expansionsJson(pairTaskExpansions));
    root.put("taskCount", counts.taskCount());
    root.put("dependencyEdgeCount", counts.dependencyEdgeCount());
    root.put("computationReuseCount", counts.computationReuseCount());
    root.put("gapCount", counts.gapCount());
    return root;
  }

  private ArrayNode expansionsJson(Map<String, List<String>> expansions) {
    ArrayNode values = JSON.arrayNode();
    for (Map.Entry<String, List<String>> expansion : expansions.entrySet()) {
      values.add(expansionJson(expansion));
    }
    return values;
  }

  private ObjectNode expansionJson(Map.Entry<String, List<String>> expansion) {
    ObjectNode value = JSON.objectNode();
    value.put("oldTaskRef", expansion.getKey());
    value.set("taskRefs", strings(expansion.getValue()));
    return value;
  }

  private static Counts deriveCounts(List<Task> tasks) {
    int dependencies = 0;
    int computationReuse = 0;
    int gaps = 0;
    for (Task task : tasks) {
      dependencies = Math.addExact(dependencies, task.dependencyTaskRefs.size());
      if (task.kind == OntologyUseKind.COMPUTATION) {
        int sharedScopeCount = task.recipe.sharedScopeCount;
        if (sharedScopeCount > 1) computationReuse = Math.addExact(computationReuse, sharedScopeCount - 1);
      }
      gaps = Math.addExact(gaps, task.recipe.gapCount);
    }
    return new Counts(tasks.size(), dependencies, computationReuse, gaps);
  }

  private static int countGaps(JsonNode value) {
    if (value.isObject()) {
      int count = 0;
      var fields = value.fields();
      while (fields.hasNext()) {
        Map.Entry<String, JsonNode> field = fields.next();
        if ("gaps".equals(field.getKey()) && field.getValue().isArray()) count += field.getValue().size();
        else count += countGaps(field.getValue());
      }
      return count;
    }
    if (value.isArray()) {
      int count = 0;
      for (JsonNode child : value) count += countGaps(child);
      return count;
    }
    return 0;
  }

  private void validateGraph() {
    for (Task task : tasks) {
      if (!sourceKey.equals(task.computedSourceKey)) {
        String expected = taskRefFor(sourceKey, task.kind, task.entryIds, task.useRefs, task.recipe);
        if (!task.taskRef.equals(expected)) {
          throw new IllegalArgumentException("use task reference does not match frozen task identity");
        }
      }
      for (String dependency : task.dependencyTaskRefs) {
        if (!taskByRef.containsKey(dependency)) {
          throw new IllegalArgumentException("use task has a dangling dependency: " + dependency);
        }
        if (task.taskRef.equals(dependency)) {
          throw new IllegalArgumentException("use task cannot depend on itself");
        }
      }
    }
    assertAcyclic();
    validateExpansions(singleTaskExpansions, "singleTaskExpansions");
    validateExpansions(pairTaskExpansions, "pairTaskExpansions");
  }

  private void validateExpansions(Map<String, List<String>> expansions, String name) {
    for (Map.Entry<String, List<String>> expansion : expansions.entrySet()) {
      requiredText(expansion.getKey(), name + " old task reference");
      for (String taskRef : expansion.getValue()) {
        if (!taskByRef.containsKey(taskRef)) {
          throw new IllegalArgumentException(name + " contains an unknown use task: " + taskRef);
        }
      }
    }
  }

  private void assertAcyclic() {
    Map<String, Visit> visits = new LinkedHashMap<>();
    for (Task task : tasks) visit(task.taskRef, visits);
  }

  private void visit(String taskRef, Map<String, Visit> visits) {
    Visit state = visits.get(taskRef);
    if (state == Visit.ACTIVE) throw new IllegalArgumentException("use task graph contains a dependency cycle");
    if (state == Visit.DONE) return;
    visits.put(taskRef, Visit.ACTIVE);
    for (String dependency : task(taskRef).dependencyTaskRefs) visit(dependency, visits);
    visits.put(taskRef, Visit.DONE);
  }

  private void addDependencies(String taskRef, Set<String> closure) {
    if (!closure.add(taskRef)) return;
    for (String dependency : task(taskRef).dependencyTaskRefs) addDependencies(dependency, closure);
  }

  private static List<Task> frozenTasks(List<Task> values) {
    Objects.requireNonNull(values, "tasks");
    List<Task> copied = new ArrayList<>();
    for (Task task : values) copied.add(Objects.requireNonNull(task, "task"));
    copied.sort(Comparator.comparing(Task::taskRef));
    return List.copyOf(copied);
  }

  private static Map<String, Task> indexTasks(List<Task> tasks) {
    LinkedHashMap<String, Task> result = new LinkedHashMap<>();
    for (Task task : tasks) {
      if (result.put(task.taskRef, task) != null) {
        throw new IllegalArgumentException("duplicate use task reference: " + task.taskRef);
      }
    }
    return Collections.unmodifiableMap(result);
  }

  private static Map<String, List<String>> frozenExpansions(
      Map<String, List<String>> values, String name) {
    Objects.requireNonNull(values, name);
    TreeMap<String, List<String>> sorted = new TreeMap<>();
    for (Map.Entry<String, List<String>> value : values.entrySet()) {
      String key = requiredText(value.getKey(), name + " key");
      if (sorted.put(key, sortedUnique(value.getValue(), name + " task refs")) != null) {
        throw new IllegalArgumentException("duplicate " + name + " key: " + key);
      }
    }
    return Collections.unmodifiableMap(new LinkedHashMap<>(sorted));
  }

  private static Set<String> uniqueSelected(
      java.util.Collection<String> values, String description) {
    Objects.requireNonNull(values, description + " task references");
    LinkedHashSet<String> result = new LinkedHashSet<>();
    for (String value : values) {
      String ref = requiredText(value, description + " task reference");
      if (!result.add(ref)) throw new IllegalArgumentException("duplicate " + description + " task reference: " + ref);
    }
    return result;
  }

  private static Task readTask(ObjectNode task, boolean shared, boolean materials, BodyDictionary bodies) {
    Set<String> fields = new LinkedHashSet<>(Set.of("taskRef", "kind", "entryIds", "useRefs", "dependencyTaskRefs", "recipe"));
    if (materials && task.has("navigation")) fields.add("navigation");
    exact(task, fields, "task");
    String kindName = text(task.get("kind"), "task kind");
    OntologyUseKind kind;
    try {
      kind = OntologyUseKind.valueOf(kindName);
    } catch (IllegalArgumentException invalid) {
      throw new IllegalArgumentException("unknown use task kind: " + kindName, invalid);
    }
    ObjectNode recipe = object(task.get("recipe"), "recipe");
    if (materials && recipe.get("sourceSet") instanceof ObjectNode source
        && (source.path("sourceUnits").isArray() || source.path("necessaryLinks").isArray()))
      throw new IllegalArgumentException("shared materials task contains inline navigation arrays");
    Navigation navigation = materials && task.has("navigation")
        ? bodies.readNavigation(object(task.get("navigation"), "navigation"), recipe) : null;
    return new Task(text(task.get("taskRef"), "taskRef"), kind,
        textList(array(task.get("entryIds"), "entryIds"), "entryIds"),
        textList(array(task.get("useRefs"), "useRefs"), "useRefs"),
        textList(array(task.get("dependencyTaskRefs"), "dependencyTaskRefs"), "dependencyTaskRefs"),
        shared ? FrozenRecipe.fromCompact(recipe, bodies, navigation) : FrozenRecipe.fromExpanded(recipe, bodies));
  }

  private static Map<String, List<String>> readExpansions(ArrayNode values) {
    LinkedHashMap<String, List<String>> result = new LinkedHashMap<>();
    String previousOldTaskRef = null;
    for (JsonNode value : values) {
      ObjectNode expansion = object(value, "task expansion");
      exact(expansion, Set.of("oldTaskRef", "taskRefs"), "task expansion");
      String oldTaskRef = text(expansion.get("oldTaskRef"), "oldTaskRef");
      requireStrictlyAscending(previousOldTaskRef, oldTaskRef, "task expansions");
      previousOldTaskRef = oldTaskRef;
      if (result.put(oldTaskRef, textList(array(expansion.get("taskRefs"), "taskRefs"), "taskRefs"))
          != null) {
        throw new IllegalArgumentException("duplicate old task expansion: " + oldTaskRef);
      }
    }
    return result;
  }

  private static void validateCounts(UseTaskManifest manifest, ObjectNode root) {
    Counts counts = manifest.counts;
    if (integer(root.get("taskCount"), "taskCount") != counts.taskCount()
        || integer(root.get("dependencyEdgeCount"), "dependencyEdgeCount")
            != counts.dependencyEdgeCount()
        || integer(root.get("computationReuseCount"), "computationReuseCount")
            != counts.computationReuseCount()
        || integer(root.get("gapCount"), "gapCount") != counts.gapCount()) {
      throw new IllegalArgumentException("use task manifest count is not derived from its graph");
    }
  }

  private static void rejectForbiddenRecipeFields(JsonNode value) {
    if (value.isObject()) {
      var fields = value.fields();
      while (fields.hasNext()) {
        Map.Entry<String, JsonNode> field = fields.next();
        String normalized = field.getKey().replace("_", "").toLowerCase(java.util.Locale.ROOT);
        if (normalized.equals("hostpath")
            || normalized.equals("runtimeid")
            || normalized.equals("runid")
            || normalized.equals("modelanswer")
            || normalized.equals("entityanswer")) {
          throw new IllegalArgumentException("task recipe contains a forbidden execution or answer field");
        }
        rejectForbiddenRecipeFields(field.getValue());
      }
    } else if (value.isArray()) {
      for (JsonNode child : value) rejectForbiddenRecipeFields(child);
    }
  }

  private static List<String> sortedUnique(List<String> values, String name) {
    Objects.requireNonNull(values, name);
    TreeMap<String, Boolean> sorted = new TreeMap<>();
    for (String value : values) {
      String text = requiredText(value, name + " value");
      if (sorted.put(text, Boolean.TRUE) != null) {
        throw new IllegalArgumentException("duplicate " + name + " value: " + text);
      }
    }
    return List.copyOf(sorted.keySet());
  }

  private static ArrayNode strings(List<String> values) {
    ArrayNode result = JSON.arrayNode();
    for (String value : values) result.add(value);
    return result;
  }

  private static String requiredText(String value, String name) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " must be nonblank");
    return value;
  }

  private static String requiredHash(String value, String name) {
    String hash = requiredText(value, name);
    if (!hash.matches("[0-9a-f]{64}")) throw new IllegalArgumentException(name + " must be SHA-256 hex");
    return hash;
  }

  private static ObjectNode object(JsonNode value, String name) {
    if (!(value instanceof ObjectNode object)) throw new IllegalArgumentException(name + " must be an object");
    return object;
  }

  private static ArrayNode array(JsonNode value, String name) {
    if (!(value instanceof ArrayNode array)) throw new IllegalArgumentException(name + " must be an array");
    return array;
  }

  private static String text(JsonNode value, String name) {
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw new IllegalArgumentException(name + " must be nonblank text");
    }
    return value.textValue();
  }

  private static int integer(JsonNode value, String name) {
    if (value == null || !value.canConvertToInt() || !value.isIntegralNumber()) {
      throw new IllegalArgumentException(name + " must be an integer");
    }
    return value.intValue();
  }

  private static List<String> textList(ArrayNode values, String name) {
    List<String> result = new ArrayList<>();
    String previous = null;
    for (JsonNode value : values) {
      String current = text(value, name + " value");
      requireStrictlyAscending(previous, current, name);
      previous = current;
      result.add(current);
    }
    return result;
  }

  private static void requireStrictlyAscending(String previous, String current, String name) {
    if (previous != null && previous.compareTo(current) >= 0) {
      throw new IllegalArgumentException(name + " must be strictly ascending unique text");
    }
  }

  private static void exact(ObjectNode value, Set<String> fields, String name) {
    Set<String> actual = new LinkedHashSet<>();
    value.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(fields)) throw new IllegalArgumentException(name + " has an invalid field set");
  }

  private static MessageDigest sha256Digest() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  private static void updateFramed(MessageDigest digest, String value) {
    byte[] bytes = requiredText(value, "framed value").getBytes(StandardCharsets.UTF_8);
    digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
    digest.update(bytes);
  }

  private long writeCanonicalManifest(OutputStream output, boolean includeIntegrity) {
    return writeCanonicalManifest(output, includeIntegrity, false);
  }

  private long writeCanonicalManifest(OutputStream output, boolean includeIntegrity, boolean shared) {
    try {
      ManifestWriter writer = new ManifestWriter(output);
      writer.writeAscii("{");
      writer.writeField("computationReuseCount", JSON.numberNode(counts.computationReuseCount()));
      writer.writeField("dependencyEdgeCount", JSON.numberNode(counts.dependencyEdgeCount()));
      writer.writeField("gapCount", JSON.numberNode(counts.gapCount()));
      if (includeIntegrity) writer.writeField("integritySha256", JSON.textNode(fingerprint));
      writer.writeField("materialFingerprint", JSON.textNode(materialFingerprint));
      writer.writeField("oldManifestFingerprint", JSON.textNode(oldManifestFingerprint));
      writeExpansions(writer, "pairTaskExpansions", pairTaskExpansions);
      writer.writeField("schemaVersion", JSON.textNode(shared ? (materialsStorage ? MATERIALS_VERSION : SHARED_VERSION) : VERSION));
      if (shared) {
        writer.writeArrayFieldStart("sharedBodies");
        boolean firstBody = true;
        for (Body body : sharedBodies.values()) {
          if (!firstBody) writer.writeAscii(",");
          firstBody = false;
          writer.sink.write(body.canonical);
        }
        writer.writeAscii("]");
        if (materialsStorage) {
          writer.writeArrayFieldStart("sharedNavigation");
          boolean firstRow = true;
          for (Map.Entry<NavigationRow, String> entry : navigationReferences.entrySet()) {
            if (!firstRow) writer.writeAscii(",");
            firstRow = false;
            writer.writeAscii("{\"ref\":");
            CODEC.writeCanonical(JSON.textNode(entry.getValue()), writer.sink);
            writer.writeAscii(",\"value\":");
            writer.sink.write(entry.getKey().canonical);
            writer.writeAscii("}");
          }
          writer.writeAscii("]");
        }
      }
      writeExpansions(writer, "singleTaskExpansions", singleTaskExpansions);
      writer.writeField("sourceKey", JSON.textNode(sourceKey));
      writer.writeField("taskCount", JSON.numberNode(counts.taskCount()));
      writer.writeArrayFieldStart("tasks");
      boolean firstTask = true;
      for (Task task : tasks) {
        if (!firstTask) writer.writeAscii(",");
        firstTask = false;
        if (shared && materialsStorage) task.writeMaterials(writer, navigationReferences);
        else task.writeCanonical(writer, shared);
      }
      writer.writeAscii("]");
      writer.writeAscii("}");
      return writer.byteCount();
    } catch (IOException exception) {
      throw new IllegalStateException("cannot encode use task manifest", exception);
    }
  }

  private void writeExpansions(
      ManifestWriter writer, String name, Map<String, List<String>> expansions) throws IOException {
    writer.writeArrayFieldStart(name);
    boolean firstExpansion = true;
    for (Map.Entry<String, List<String>> expansion : expansions.entrySet()) {
      if (!firstExpansion) writer.writeAscii(",");
      firstExpansion = false;
      writer.writeJson(expansionJson(expansion));
    }
    writer.writeAscii("]");
  }

  private static int checkedCanonicalJsonSize(long size) {
    if (size < 0 || size > MAX_ARRAY_LENGTH) {
      throw new IllegalStateException("canonical use task manifest exceeds the Java byte-array limit");
    }
    return (int) size;
  }

  private static final class ManifestWriter {
    private final OutputStream sink;
    private long byteCount;
    private boolean firstField = true;

    private ManifestWriter(OutputStream output) {
      Objects.requireNonNull(output, "output");
      this.sink = new OutputStream() {
        @Override public void write(int value) throws IOException {
          byteCount = Math.addExact(byteCount, 1);
          output.write(value);
        }
        @Override public void write(byte[] value, int offset, int length) throws IOException {
          byteCount = Math.addExact(byteCount, length);
          output.write(value, offset, length);
        }
      };
    }

    private void writeField(String name, JsonNode value) throws IOException {
      writeFieldPrefix(name);
      writeJson(value);
    }

    private void writeArrayFieldStart(String name) throws IOException {
      writeFieldPrefix(name);
      writeAscii("[");
    }

    private void writeFieldPrefix(String name) throws IOException {
      if (!firstField) writeAscii(",");
      firstField = false;
      writeAscii("\"");
      writeAscii(name);
      writeAscii("\":");
    }

    private void writeFieldPrefixCanonical(String name) throws IOException {
      if (!firstField) writeAscii(",");
      firstField = false;
      writeJson(JSON.textNode(name));
      writeAscii(":");
    }

    private void writeJson(JsonNode value) throws IOException {
      CODEC.writeCanonical(value, sink);
    }

    private void writeAscii(String value) throws IOException {
      write(value.getBytes(StandardCharsets.US_ASCII));
    }

    private void write(byte[] value) throws IOException {
      sink.write(value);
    }

    private long byteCount() {
      return byteCount;
    }
  }

  /** Mutable only while one planner/reader builds its immutable graph. */
  static final class BodyDictionary {
    private final Map<String, Body> bodies = new TreeMap<>();
    final NavigationRows navigationRows = new NavigationRows();
    private final Map<String, NavigationRow> navigationByRef = new LinkedHashMap<>();
    private final Set<String> usedNavigation = new LinkedHashSet<>();
    private final Map<String, Body> view = Collections.unmodifiableMap(bodies);

    void add(String ref, String language, String source) {
      Body old = bodies.get(ref);
      if (old != null) {
        if (!old.language.equals(language) || !old.source.equals(source)) {
          throw new IllegalArgumentException("source body reference has conflicting language or text: " + ref);
        }
        return;
      }
      add(Body.create(ref, language, source));
    }

    private boolean accepts(Body body) {
      Body previous = bodies.get(body.ref);
      return previous == null || previous.sameContent(body);
    }

    private void add(Body body) {
      Body previous = bodies.putIfAbsent(body.ref, body);
      if (previous != null && (!previous.language.equals(body.language) || !previous.source.equals(body.source))) {
        throw new IllegalArgumentException("source body reference has conflicting language or text: " + body.ref);
      }
    }

    private Map<String, Body> view() { return view; }

    private void addNavigation(ObjectNode value) {
      exact(value, Set.of("ref", "value"), "shared navigation row");
      String ref = text(value.get("ref"), "navigation reference");
      if (!ref.equals("N" + (navigationByRef.size() + 1)))
        throw new IllegalArgumentException("shared navigation references are not sequential");
      int before = navigationRows.rows.size();
      NavigationRow row = navigationRows.add(value.get("value"));
      if (navigationRows.rows.size() != before + 1)
        throw new IllegalArgumentException("duplicate shared navigation value");
      navigationByRef.put(ref, row);
    }

    private Navigation readNavigation(ObjectNode value, ObjectNode recipe) {
      Set<String> names = new LinkedHashSet<>();
      value.fieldNames().forEachRemaining(names::add);
      if (names.isEmpty() || !Set.of("sourceUnits", "necessaryLinks").containsAll(names)
          || !(recipe.get("sourceSet") instanceof ObjectNode source))
        throw new IllegalArgumentException("invalid shared navigation references");
      for (String name : names) if (source.has(name))
        throw new IllegalArgumentException("inline and shared navigation overlap");
      List<NavigationRow> units = value.has("sourceUnits") ? navigationRefs(value.get("sourceUnits")) : null;
      List<NavigationRow> links = value.has("necessaryLinks") ? navigationRefs(value.get("necessaryLinks")) : null;
      return new Navigation(units, links);
    }

    private List<NavigationRow> navigationRefs(JsonNode value) {
      List<NavigationRow> result = new ArrayList<>();
      for (JsonNode item : array(value, "navigation references")) {
        String ref = text(item, "navigation reference");
        NavigationRow row = navigationByRef.get(ref);
        if (row == null) throw new IllegalArgumentException("unknown shared navigation reference");
        if (!usedNavigation.contains(ref)) {
          if (!ref.equals("N" + (usedNavigation.size() + 1)))
            throw new IllegalArgumentException("shared navigation references are not in first-use order");
          usedNavigation.add(ref);
        }
        result.add(row);
      }
      return List.copyOf(result);
    }

    private Map<String, Body> freeze() {
      return Collections.unmodifiableMap(new LinkedHashMap<>(bodies));
    }
  }

  private static final class Body {
    private final String ref;
    private final String language;
    private final String source;
    private final byte[] canonical;

    private Body(String ref, String language, String source, byte[] canonical) {
      this.ref = ref;
      this.language = language;
      this.source = source;
      this.canonical = canonical;
    }

    private static Body create(String ref, String language, String source) {
      ObjectNode value = JSON.objectNode();
      value.put("bodyRef", requiredText(ref, "bodyRef"));
      value.put("language", requiredText(language, "language"));
      value.put("text", Objects.requireNonNull(source, "body text"));
      return new Body(ref, language, source, CODEC.encodeCanonical(value).copyToByteArray());
    }

    private static Body read(ObjectNode value) {
      exact(value, Set.of("bodyRef", "language", "text"), "shared body");
      JsonNode source = value.get("text");
      if (source == null || !source.isTextual()) throw new IllegalArgumentException("body text must be text");
      return create(text(value.get("bodyRef"), "bodyRef"), text(value.get("language"), "language"), source.textValue());
    }

    private boolean sameContent(Body other) {
      return other != null && language.equals(other.language) && source.equals(other.source);
    }

    private ObjectNode json() {
      try {
        return object(STREAM_READER.readTree(canonical), "body");
      } catch (IOException exception) {
        throw new IllegalStateException("cannot decode immutable source body", exception);
      }
    }
  }

  /** Complete canonical row values are shared only after byte-for-byte equality. */
  static final class NavigationRows {
    private final Map<NavigationRow, NavigationRow> rows = new LinkedHashMap<>();

    NavigationRow add(JsonNode value) {
      rejectForbiddenRecipeFields(value);
      NavigationRow candidate = new NavigationRow(CODEC.encodeCanonical(value).copyToByteArray(), countGaps(value));
      NavigationRow existing = rows.putIfAbsent(candidate, candidate);
      return existing == null ? candidate : existing;
    }

    NavigationRow add(NavigationRow value) {
      NavigationRow existing = rows.putIfAbsent(value, value);
      return existing == null ? value : existing;
    }
  }

  static final class NavigationRow {
    private final byte[] canonical;
    private final int gaps;
    private NavigationRow(byte[] canonical, int gaps) { this.canonical = canonical; this.gaps = gaps; }
    @Override public int hashCode() { return java.util.Arrays.hashCode(canonical); }
    @Override public boolean equals(Object other) {
      return other instanceof NavigationRow row && java.util.Arrays.equals(canonical, row.canonical);
    }
  }

  /** Null denotes an absent or non-array field, rather than an empty array. */
  static final class Navigation {
    final List<NavigationRow> units;
    final List<NavigationRow> links;
    Navigation(List<NavigationRow> units, List<NavigationRow> links) {
      this.units = units == null ? null : List.copyOf(units);
      this.links = links == null ? null : List.copyOf(links);
    }
    private int gapCount() {
      int count = 0;
      if (units != null) for (NavigationRow row : units) count = Math.addExact(count, row.gaps);
      if (links != null) for (NavigationRow row : links) count = Math.addExact(count, row.gaps);
      return count;
    }
    private Navigation withRows(NavigationRows rows) {
      return new Navigation(units == null ? null : units.stream().map(rows::add).toList(),
          links == null ? null : links.stream().map(rows::add).toList());
    }
  }

  /** Owns small canonical metadata and ordered references to immutable complete navigation rows. */
  static final class FrozenRecipe {
    private static final byte[] BODIES_PREFIX = "\"bodies\":[".getBytes(StandardCharsets.US_ASCII);
    private final byte[] compact;
    private final int bodyRefsStart;
    private final int bodyRefsEnd;
    private final Map<String, Body> bodies;
    private final List<String> bodyRefs;
    private final int expandedSize;
    private final int gapCount;
    private final int sharedScopeCount;
    private final boolean shareable;
    private final AtomicLong metadataDecodes;
    private final Navigation navigation;
    private final Map<String, byte[]> recipeFields;
    private final Map<String, byte[]> sourceFields;

    private FrozenRecipe(ObjectNode value, Map<String, Body> bodies, List<String> bodyRefs,
        boolean shareable, Navigation supplied, NavigationRows rows) {
      this.metadataDecodes = new AtomicLong();
      rejectForbiddenRecipeFields(value);
      this.shareable = shareable;
      this.bodies = bodies;
      this.bodyRefs = bodyRefs;
      this.sharedScopeCount = value.path("sharedScopeCount").asInt(1);
      ObjectNode small = value.deepCopy();
      Navigation captured = supplied;
      JsonNode node = small.get("sourceSet");
      if (shareable && node instanceof ObjectNode source) {
        List<NavigationRow> units = captureRows(source, "sourceUnits", rows);
        List<NavigationRow> links = captureRows(source, "necessaryLinks", rows);
        if (captured != null && (units != null || links != null))
          throw new IllegalArgumentException("duplicate navigation ownership");
        if (captured == null && (units != null || links != null)) captured = new Navigation(units, links);
      }
      this.navigation = captured;
      this.gapCount = Math.addExact(countGaps(small), captured == null ? 0 : captured.gapCount());
      this.compact = CODEC.encodeCanonical(small).copyToByteArray();
      int[] range = captured == null && bodyRefs != null && preservesBodyFieldOrder(small)
          ? locateBodyRefs(compact) : new int[] {-1, -1};
      this.bodyRefsStart = range[0];
      this.bodyRefsEnd = range[1];
      if (captured == null) {
        recipeFields = null;
        sourceFields = null;
      } else {
        ObjectNode source = object(small.get("sourceSet"), "sourceSet");
        recipeFields = canonicalValues(small, "sourceSet");
        sourceFields = canonicalValues(source, null);
      }
      ManifestWriter counter = new ManifestWriter(OutputStream.nullOutputStream());
      writeExpanded(counter.sink);
      this.expandedSize = checkedCanonicalJsonSize(counter.byteCount());
    }

    private FrozenRecipe(FrozenRecipe original, Map<String, Body> bodies, NavigationRows rows) {
      this.compact = original.compact;
      this.bodyRefsStart = original.bodyRefsStart;
      this.bodyRefsEnd = original.bodyRefsEnd;
      this.metadataDecodes = original.metadataDecodes;
      this.bodies = bodies;
      this.bodyRefs = original.bodyRefs;
      this.expandedSize = original.expandedSize;
      this.gapCount = original.gapCount;
      this.sharedScopeCount = original.sharedScopeCount;
      this.shareable = original.shareable;
      this.navigation = original.navigation == null ? null : original.navigation.withRows(rows);
      this.recipeFields = original.recipeFields;
      this.sourceFields = original.sourceFields;
      if (bodyRefs != null) for (String ref : bodyRefs) requireBody(ref);
    }

    private FrozenRecipe opaque() {
      ExactByteArrayOutputStream output = new ExactByteArrayOutputStream(expandedSize);
      writeExpanded(output);
      return new FrozenRecipe(output.snapshot(expandedSize).copyToByteArray(), expandedSize, gapCount,
          sharedScopeCount, metadataDecodes);
    }

    private FrozenRecipe(byte[] opaque, int size, int gaps, int reuse, AtomicLong metadataDecodes) {
      this.compact = opaque;
      this.bodyRefsStart = -1;
      this.bodyRefsEnd = -1;
      this.metadataDecodes = metadataDecodes;
      this.expandedSize = size;
      this.gapCount = gaps;
      this.sharedScopeCount = reuse;
      this.bodies = Map.of();
      this.bodyRefs = null;
      this.shareable = false;
      this.navigation = null;
      this.recipeFields = null;
      this.sourceFields = null;
    }

    private static List<NavigationRow> captureRows(ObjectNode source, String name, NavigationRows rows) {
      if (!(source.get(name) instanceof ArrayNode array)) return null;
      List<NavigationRow> values = new ArrayList<>();
      for (JsonNode value : array) values.add(rows.add(value));
      source.remove(name);
      return List.copyOf(values);
    }

    private static Map<String, byte[]> canonicalValues(ObjectNode node, String omitted) {
      Map<String, byte[]> result = new LinkedHashMap<>();
      for (String name : canonicalFieldNames(node))
        if (!name.equals(omitted)) result.put(name, CODEC.encodeCanonical(node.get(name)).copyToByteArray());
      return Collections.unmodifiableMap(result);
    }

    static FrozenRecipe fromExpanded(ObjectNode recipe) {
      return fromExpanded(recipe, new BodyDictionary());
    }

    private static FrozenRecipe fromExpanded(ObjectNode recipe, BodyDictionary dictionary) {
      Objects.requireNonNull(recipe, "recipe");
      if (!supportsSharing(recipe, dictionary)) {
        return new FrozenRecipe(recipe, Map.of(), null, false, null, dictionary.navigationRows);
      }
      ObjectNode compact = recipe.deepCopy();
      JsonNode source = compact.get("sourceSet");
      List<String> refs = null;
      if (source instanceof ObjectNode sourceSet && sourceSet.get("bodies") instanceof ArrayNode values) {
        if (sourceSet.has("bodyRefs")) throw new IllegalArgumentException("sourceSet contains both bodies and bodyRefs");
        refs = new ArrayList<>();
        ArrayNode references = JSON.arrayNode();
        for (JsonNode item : values) {
          ObjectNode body = object(item, "source body");
          exact(body, Set.of("bodyRef", "language", "text"), "source body");
          String ref = text(body.get("bodyRef"), "bodyRef");
          JsonNode sourceText = body.get("text");
          if (sourceText == null || !sourceText.isTextual()) throw new IllegalArgumentException("body text must be text");
          dictionary.add(ref, text(body.get("language"), "language"), sourceText.textValue());
          refs.add(ref);
          references.add(ref);
        }
        sourceSet.remove("bodies");
        sourceSet.set("bodyRefs", references);
      }
      return new FrozenRecipe(compact, dictionary.view(), refs == null ? null : List.copyOf(refs),
          true, null, dictionary.navigationRows);
    }

    static FrozenRecipe fromCompact(ObjectNode value, BodyDictionary dictionary) {
      return fromCompact(value, dictionary, null);
    }

    static FrozenRecipe fromCompact(ObjectNode value, BodyDictionary dictionary, Navigation navigation) {
      Map<String, Body> bodies = dictionary.view();
      List<String> refs = null;
      if (value.get("sourceSet") instanceof ObjectNode sourceSet) {
        if (sourceSet.has("bodies") && sourceSet.has("bodyRefs")) {
          throw new IllegalArgumentException("sourceSet contains both bodies and bodyRefs");
        }
        if (sourceSet.has("bodies") && !sourceSet.get("bodies").isNull()) {
          throw new IllegalArgumentException("shared recipe contains expanded source bodies");
        }
        if (sourceSet.has("bodyRefs")) {
          refs = new ArrayList<>();
          for (JsonNode ref : array(sourceSet.get("bodyRefs"), "bodyRefs")) refs.add(text(ref, "bodyRef"));
        }
      }
      return new FrozenRecipe(value, bodies, refs == null ? null : List.copyOf(refs),
          true, navigation, dictionary.navigationRows);
    }

    private FrozenRecipe withBodies(Map<String, Body> shared, NavigationRows rows) {
      if (!shareable) return this;
      if (bodyRefs != null) for (String ref : bodyRefs) {
        if (!requireBody(ref).sameContent(shared.get(ref))) return opaque();
      }
      return new FrozenRecipe(this, shared, rows);
    }

    private static boolean supportsSharing(ObjectNode recipe, BodyDictionary dictionary) {
      if (!(recipe.get("sourceSet") instanceof ObjectNode sourceSet)) return true;
      if (sourceSet.has("bodyRefs")) return false;
      JsonNode bodies = sourceSet.get("bodies");
      if (bodies == null || bodies.isNull()) return true;
      if (!(bodies instanceof ArrayNode values)) return false;
      Map<String, ObjectNode> seen = new LinkedHashMap<>();
      for (JsonNode item : values) {
        if (!(item instanceof ObjectNode body) || body.size() != 3
            || !body.has("bodyRef") || !body.has("language") || !body.has("text")) return false;
        JsonNode ref = body.get("bodyRef");
        JsonNode language = body.get("language");
        JsonNode text = body.get("text");
        if (!ref.isTextual() || ref.textValue().isBlank()
            || !language.isTextual() || language.textValue().isBlank() || !text.isTextual()) return false;
        Body shared = dictionary.bodies.get(ref.textValue());
        if (shared != null && (!shared.language.equals(language.textValue())
            || !shared.source.equals(text.textValue()))) return false;
        ObjectNode previous = seen.putIfAbsent(ref.textValue(), body);
        if (previous != null && (!previous.get("language").equals(language)
            || !previous.get("text").equals(text))) return false;
      }
      return true;
    }

    private static boolean preservesBodyFieldOrder(ObjectNode recipe) {
      ObjectNode sourceSet = object(recipe.get("sourceSet"), "sourceSet");
      List<String> compactFields = canonicalFieldNames(sourceSet);
      int index = compactFields.indexOf("bodyRefs");
      if (index < 0) throw new IllegalStateException("compact source body references are missing");
      List<String> expandedFields = new ArrayList<>(compactFields);
      expandedFields.set(index, "bodies");
      expandedFields.sort((left, right) -> java.util.Arrays.compareUnsigned(
          left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8)));
      return expandedFields.indexOf("bodies") == index;
    }

    /** Locates one owned canonical field with Jackson; metadata values are never decoded to trees. */
    private static int[] locateBodyRefs(byte[] canonical) {
      try (JsonParser parser = STREAM_READER.createParser(canonical)) {
        if (parser.nextToken() != JsonToken.START_OBJECT) throw new IllegalStateException("recipe is not an object");
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          String field = parser.currentName();
          parser.nextToken();
          if (!"sourceSet".equals(field) || parser.currentToken() != JsonToken.START_OBJECT) {
            parser.skipChildren();
            continue;
          }
          while (parser.nextToken() != JsonToken.END_OBJECT) {
            String child = parser.currentName();
            long start = parser.currentTokenLocation().getByteOffset();
            parser.nextToken();
            if ("bodyRefs".equals(child)) {
              if (parser.currentToken() != JsonToken.START_ARRAY) throw new IllegalStateException("bodyRefs is not an array");
              parser.skipChildren();
              return new int[] {Math.toIntExact(start), Math.toIntExact(parser.currentLocation().getByteOffset())};
            }
            parser.skipChildren();
          }
        }
        throw new IllegalStateException("canonical source body references are missing");
      } catch (IOException exception) {
        throw new IllegalStateException("cannot locate immutable source body references", exception);
      }
    }

    private Body requireBody(String ref) {
      Body body = bodies.get(ref);
      if (body == null) throw new IllegalArgumentException("unknown shared source body reference: " + ref);
      return body;
    }

    /** Reads only metadata values; even opaque recipes skip the whole sourceSet subtree. */
    private ObjectNode metadata() {
      metadataDecodes.incrementAndGet();
      try (JsonParser parser = STREAM_READER.createParser(compact)) {
        if (parser.nextToken() != JsonToken.START_OBJECT)
          throw new IllegalStateException("immutable recipe is not an object");
        ObjectNode result = JSON.objectNode();
        while (parser.nextToken() != JsonToken.END_OBJECT) {
          if (parser.currentToken() != JsonToken.FIELD_NAME)
            throw new IllegalStateException("immutable recipe field is invalid");
          String name = parser.currentName();
          parser.nextToken();
          if ("sourceSet".equals(name)) parser.skipChildren();
          else result.set(name, STREAM_READER.readTree(parser));
        }
        if (parser.nextToken() != null) throw new IllegalStateException("immutable recipe has trailing content");
        return result;
      } catch (IOException exception) {
        throw new IllegalStateException("cannot decode immutable recipe metadata", exception);
      }
    }

    private ObjectNode compactJson() {
      metadataDecodes.incrementAndGet();
      try {
        if (navigation == null) return object(STREAM_READER.readTree(compact), "recipe");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        writeCompact(output);
        return object(STREAM_READER.readTree(output.toByteArray()), "recipe");
      } catch (IOException exception) {
        throw new IllegalStateException("cannot decode immutable compact recipe", exception);
      }
    }

    private ObjectNode expand() {
      if (navigation != null) {
        metadataDecodes.incrementAndGet();
        try {
          ByteArrayOutputStream output = new ByteArrayOutputStream();
          writeExpanded(output);
          return object(STREAM_READER.readTree(output.toByteArray()), "recipe");
        } catch (IOException exception) {
          throw new IllegalStateException("cannot decode immutable expanded recipe", exception);
        }
      }
      ObjectNode value = compactJson();
      if (bodyRefs != null) {
        ObjectNode sourceSet = object(value.get("sourceSet"), "sourceSet");
        sourceSet.remove("bodyRefs");
        ArrayNode expanded = sourceSet.putArray("bodies");
        for (String ref : bodyRefs) expanded.add(requireBody(ref).json());
      }
      return value;
    }

    private void writeCompact(OutputStream output) {
      if (navigation == null) {
        try { output.write(compact); } catch (IOException failure) { throw new IllegalStateException(failure); }
      } else writeNavigationRecipe(output, false);
    }

    private void writeExpanded(OutputStream output) {
      if (navigation != null) { writeNavigationRecipe(output, true); return; }
      try {
        if (bodyRefs == null) { output.write(compact); return; }
        if (bodyRefsStart >= 0) {
          output.write(compact, 0, bodyRefsStart);
          output.write(BODIES_PREFIX);
          boolean first = true;
          for (String ref : bodyRefs) {
            if (!first) output.write(',');
            first = false;
            output.write(requireBody(ref).canonical);
          }
          output.write(']');
          output.write(compact, bodyRefsEnd, compact.length - bodyRefsEnd);
          return;
        }
        ObjectNode recipe = compactJson();
        ObjectNode source = object(recipe.get("sourceSet"), "sourceSet");
        source.remove("bodyRefs");
        ArrayNode expanded = source.putArray("bodies");
        for (String ref : bodyRefs) expanded.add(requireBody(ref).json());
        CODEC.writeCanonical(recipe, output);
      } catch (IOException failure) { throw new IllegalStateException("cannot stream expanded task recipe", failure); }
    }

    private void writeNavigationRecipe(OutputStream output, boolean expanded) {
      try {
        ManifestWriter writer = new ManifestWriter(output);
        writer.writeAscii("{");
        List<String> names = new ArrayList<>(recipeFields.keySet());
        names.add("sourceSet");
        names.sort(FrozenRecipe::compareNames);
        for (String name : names) {
          writer.writeFieldPrefixCanonical(name);
          if (!"sourceSet".equals(name)) writer.sink.write(recipeFields.get(name));
          else writeNavigationSource(writer.sink, expanded);
        }
        writer.writeAscii("}");
      } catch (IOException failure) { throw new IllegalStateException("cannot stream navigation recipe", failure); }
    }

    private void writeNavigationSource(OutputStream output, boolean expanded) throws IOException {
      ManifestWriter writer = new ManifestWriter(output);
      writer.writeAscii("{");
      List<String> names = new ArrayList<>(sourceFields.keySet());
      if (navigation.units != null) names.add("sourceUnits");
      if (navigation.links != null) names.add("necessaryLinks");
      if (expanded && bodyRefs != null) { names.remove("bodyRefs"); names.add("bodies"); }
      names.sort(FrozenRecipe::compareNames);
      for (String name : names) {
        writer.writeFieldPrefixCanonical(name);
        if ("sourceUnits".equals(name) && navigation.units != null) writeRows(writer.sink, navigation.units);
        else if ("necessaryLinks".equals(name) && navigation.links != null) writeRows(writer.sink, navigation.links);
        else if (expanded && bodyRefs != null && "bodies".equals(name)) {
          writer.writeAscii("[");
          boolean first = true;
          for (String ref : bodyRefs) {
            if (!first) writer.writeAscii(",");
            first = false;
            writer.sink.write(requireBody(ref).canonical);
          }
          writer.writeAscii("]");
        } else writer.sink.write(sourceFields.get(name));
      }
      writer.writeAscii("}");
    }

    private static void writeRows(OutputStream output, List<NavigationRow> rows) throws IOException {
      output.write('[');
      boolean first = true;
      for (NavigationRow row : rows) {
        if (!first) output.write(',');
        first = false;
        output.write(row.canonical);
      }
      output.write(']');
    }

    private static int compareNames(String left, String right) {
      return java.util.Arrays.compareUnsigned(left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8));
    }
  }

  private static List<String> canonicalFieldNames(ObjectNode value) {
    List<String> names = new ArrayList<>();
    value.fieldNames().forEachRemaining(names::add);
    names.sort((left, right) -> java.util.Arrays.compareUnsigned(
        left.getBytes(StandardCharsets.UTF_8), right.getBytes(StandardCharsets.UTF_8)));
    return names;
  }

  private static final class ExactByteArrayOutputStream extends ByteArrayOutputStream {
    private ExactByteArrayOutputStream(int exactSize) {
      super(exactSize);
    }

    private ImmutableBytes snapshot(int expectedSize) {
      if (count != expectedSize || buf.length != expectedSize) {
        throw new IllegalStateException("canonical use task manifest length changed during encoding");
      }
      return ImmutableBytes.copyOf(buf);
    }
  }

  private enum Visit {
    ACTIVE,
    DONE
  }

  private record Counts(
      int taskCount, int dependencyEdgeCount, int computationReuseCount, int gapCount) {}
}
