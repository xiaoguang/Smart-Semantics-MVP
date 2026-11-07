package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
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

  UseTaskManifest(
      String sourceKey,
      String materialFingerprint,
      String oldManifestFingerprint,
      List<Task> tasks,
      Map<String, List<String>> singleTaskExpansions,
      Map<String, List<String>> pairTaskExpansions) {
    this.sourceKey = requiredText(sourceKey, "sourceKey");
    this.materialFingerprint = requiredHash(materialFingerprint, "materialFingerprint");
    this.oldManifestFingerprint = requiredHash(oldManifestFingerprint, "oldManifestFingerprint");
    this.tasks = frozenTasks(tasks);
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

  /** Reopens only the exact closed P03 manifest version and validates its complete graph. */
  public static UseTaskManifest reopen(ImmutableBytes canonicalJson) {
    Objects.requireNonNull(canonicalJson, "canonicalJson");
    try {
      UseTaskManifest manifest =
          reopenDecoded(object(CODEC.parseStrictJson(canonicalJson), "manifest"));
      if (!sha256(canonicalJson).equals(manifest.canonicalSha256())) {
        throw new IllegalArgumentException("use task manifest contains non-derived metadata");
      }
      return manifest;
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (Exception exception) {
      throw new IllegalArgumentException("cannot reopen use task manifest", exception);
    }
  }

  /**
   * Reopens a previously canonical-decoded manifest child while preserving the closed v1 graph
   * contract.
   */
  public static UseTaskManifest reopen(ObjectNode decoded) {
    Objects.requireNonNull(decoded, "decoded");
    try {
      return reopenDecoded(decoded);
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (Exception exception) {
      throw new IllegalArgumentException("cannot reopen use task manifest", exception);
    }
  }

  private static UseTaskManifest reopenDecoded(ObjectNode root) {
    exact(root, ROOT_FIELDS, "manifest");
    if (!VERSION.equals(text(root.get("schemaVersion"), "schemaVersion"))) {
      throw new IllegalArgumentException("unsupported use task manifest schema version");
    }
    String suppliedIntegrity = text(root.get("integritySha256"), "integritySha256");
    UseTaskManifest manifest =
        new UseTaskManifest(
            text(root.get("sourceKey"), "sourceKey"),
            text(root.get("materialFingerprint"), "materialFingerprint"),
            text(root.get("oldManifestFingerprint"), "oldManifestFingerprint"),
            readTasks(array(root.get("tasks"), "tasks")),
            readExpansions(array(root.get("singleTaskExpansions"), "singleTaskExpansions")),
            readExpansions(array(root.get("pairTaskExpansions"), "pairTaskExpansions")));
    validateCounts(manifest, root);
    if (!suppliedIntegrity.equals(manifest.fingerprint())) {
      throw new IllegalArgumentException("use task manifest integrity fingerprint does not match");
    }
    return manifest;
  }

  static String taskRefFor(
      String sourceKey,
      OntologyUseKind kind,
      List<String> entryIds,
      List<String> useRefs,
      ObjectNode recipe) {
    Objects.requireNonNull(kind, "kind");
    MessageDigest digest = sha256Digest();
    updateFramed(digest, sourceKey);
    updateFramed(digest, kind.name());
    for (String entryId : entryIds) updateFramed(digest, entryId);
    updateFramed(digest, "useRefs");
    for (String useRef : useRefs) updateFramed(digest, useRef);
    byte[] recipeBytes = CODEC.encodeCanonical(recipe).copyToByteArray();
    digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(recipeBytes.length).array());
    digest.update(recipeBytes);
    return "ontology-use-"
        + kind.name().toLowerCase(java.util.Locale.ROOT)
        + "-"
        + java.util.HexFormat.of().formatHex(digest.digest());
  }

  static String sha256(ImmutableBytes bytes) {
    return java.util.HexFormat.of().formatHex(sha256Digest().digest(bytes.copyToByteArray()));
  }

  /** Immutable graph node with defensive recipe boundaries. */
  public static final class Task {
    private final String taskRef;
    private final OntologyUseKind kind;
    private final List<String> entryIds;
    private final List<String> useRefs;
    private final List<String> dependencyTaskRefs;
    private final ObjectNode recipe;

    public Task(
        String taskRef,
        OntologyUseKind kind,
        List<String> entryIds,
        List<String> useRefs,
        List<String> dependencyTaskRefs,
        ObjectNode recipe) {
      this.taskRef = requiredText(taskRef, "taskRef");
      this.kind = Objects.requireNonNull(kind, "kind");
      this.entryIds = sortedUnique(entryIds, "entryIds");
      this.useRefs = sortedUnique(useRefs, "useRefs");
      this.dependencyTaskRefs = sortedUnique(dependencyTaskRefs, "dependencyTaskRefs");
      this.recipe = Objects.requireNonNull(recipe, "recipe").deepCopy();
      rejectForbiddenRecipeFields(this.recipe);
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
      return recipe.deepCopy();
    }

    private ObjectNode toJson() {
      return taskJson(recipe.deepCopy());
    }

    /** Builds an ephemeral node for immediate canonical encoding only. */
    private ObjectNode immediateEncodeJson() {
      return taskJson(recipe);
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
    ObjectNode root = JSON.objectNode();
    root.put("schemaVersion", VERSION);
    root.put("sourceKey", sourceKey);
    root.put("materialFingerprint", materialFingerprint);
    root.put("oldManifestFingerprint", oldManifestFingerprint);
    ArrayNode taskValues = root.putArray("tasks");
    for (Task task : tasks) taskValues.add(task.toJson());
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
        int sharedScopeCount = task.recipe.path("sharedScopeCount").asInt(1);
        if (sharedScopeCount > 1) computationReuse = Math.addExact(computationReuse, sharedScopeCount - 1);
      }
      gaps = Math.addExact(gaps, countGaps(task.recipe));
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
      String expected = taskRefFor(sourceKey, task.kind, task.entryIds, task.useRefs, task.recipe);
      if (!task.taskRef.equals(expected)) {
        throw new IllegalArgumentException("use task reference does not match frozen task identity");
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

  private static List<Task> readTasks(ArrayNode values) {
    List<Task> result = new ArrayList<>();
    String previousTaskRef = null;
    for (JsonNode value : values) {
      ObjectNode task = object(value, "task");
      exact(
          task,
          Set.of("taskRef", "kind", "entryIds", "useRefs", "dependencyTaskRefs", "recipe"),
          "task");
      String taskRef = text(task.get("taskRef"), "taskRef");
      requireStrictlyAscending(previousTaskRef, taskRef, "tasks");
      previousTaskRef = taskRef;
      String kindName = text(task.get("kind"), "task kind");
      OntologyUseKind kind;
      try {
        kind = OntologyUseKind.valueOf(kindName);
      } catch (IllegalArgumentException invalid) {
        throw new IllegalArgumentException("unknown use task kind: " + kindName, invalid);
      }
      result.add(
          new Task(
              taskRef,
              kind,
              textList(array(task.get("entryIds"), "entryIds"), "entryIds"),
              textList(array(task.get("useRefs"), "useRefs"), "useRefs"),
              textList(array(task.get("dependencyTaskRefs"), "dependencyTaskRefs"), "dependencyTaskRefs"),
              object(task.get("recipe"), "recipe")));
    }
    return result;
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
      writer.writeField("schemaVersion", JSON.textNode(VERSION));
      writeExpansions(writer, "singleTaskExpansions", singleTaskExpansions);
      writer.writeField("sourceKey", JSON.textNode(sourceKey));
      writer.writeField("taskCount", JSON.numberNode(counts.taskCount()));
      writer.writeArrayFieldStart("tasks");
      boolean firstTask = true;
      for (Task task : tasks) {
        if (!firstTask) writer.writeAscii(",");
        firstTask = false;
        writer.writeJson(task.immediateEncodeJson());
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
    private final OutputStream output;
    private long byteCount;
    private boolean firstField = true;

    private ManifestWriter(OutputStream output) {
      this.output = Objects.requireNonNull(output, "output");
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

    private void writeJson(JsonNode value) throws IOException {
      write(CODEC.encodeCanonical(value).copyToByteArray());
    }

    private void writeAscii(String value) throws IOException {
      write(value.getBytes(StandardCharsets.US_ASCII));
    }

    private void write(byte[] value) throws IOException {
      byteCount = Math.addExact(byteCount, value.length);
      output.write(value);
    }

    private long byteCount() {
      return byteCount;
    }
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
