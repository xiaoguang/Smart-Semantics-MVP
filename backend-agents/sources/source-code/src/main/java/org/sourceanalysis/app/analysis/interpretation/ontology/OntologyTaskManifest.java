package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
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
import java.util.TreeSet;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Immutable, deterministic plan for all first-round singleton and second-round pair tasks. */
public final class OntologyTaskManifest {
  private static final String VERSION = "ontology-task-manifest-v1";
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final Set<String> FIXED_FIELDS =
      Set.copyOf(
          List.of(
              "schemaVersion",
              "sourceKey",
              "profile",
              "singletons",
              "pairs",
              "selectedPairs",
              "involvedEntries",
              "totalCombinations",
              "plannedCalls",
              "excludedMethodKeys",
              "excludedMethodReasons",
              "featurePostings",
              "integritySha256"));
  private final String sourceKey;
  private final OntologyProfile profile;
  private final List<SingletonTask> singletons;
  private final List<PairTask> pairs;
  private final ObjectNode provenance;
  private final Map<String, String> excludedMethodReasons;
  private final Map<String, Set<String>> featurePostings;

  public OntologyTaskManifest(
      String sourceKey,
      OntologyProfile profile,
      List<SingletonTask> singletons,
      List<PairTask> pairs) {
    this(sourceKey, profile, singletons, pairs, JSON.objectNode(), Map.of());
  }

  public OntologyTaskManifest(
      String sourceKey,
      OntologyProfile profile,
      List<SingletonTask> singletons,
      List<PairTask> pairs,
      JsonNode provenance,
      Map<String, String> excludedMethodReasons) {
    this.sourceKey = Objects.requireNonNull(sourceKey, "sourceKey");
    this.profile = Objects.requireNonNull(profile, "profile");
    this.singletons = List.copyOf(Objects.requireNonNull(singletons, "singletons"));
    this.pairs = List.copyOf(Objects.requireNonNull(pairs, "pairs"));
    if (!(provenance instanceof ObjectNode object)) {
      throw new IllegalArgumentException("provenance must be an object");
    }
    this.provenance = object.deepCopy();
    rejectReservedOrHostFields(this.provenance);
    this.excludedMethodReasons = immutableReasons(excludedMethodReasons);
    this.featurePostings = immutablePostings(this.singletons);
  }

  public String sourceKey() {
    return sourceKey;
  }

  public OntologyProfile profile() {
    return profile;
  }

  public List<SingletonTask> singletons() {
    return singletons;
  }

  public List<PairTask> pairs() {
    return pairs;
  }

  public int plannedCalls() {
    return Math.addExact(singletons.size(), pairs.size());
  }

  public ObjectNode provenance() {
    return provenance.deepCopy();
  }

  public Map<String, String> excludedMethodReasons() {
    return excludedMethodReasons;
  }

  public ObjectNode toJson() {
    ObjectNode root = JSON.objectNode();
    root.put("schemaVersion", VERSION);
    root.put("sourceKey", sourceKey);
    TreeMap<String, JsonNode> provenanceFields = new TreeMap<>();
    provenance
        .fields()
        .forEachRemaining(field -> provenanceFields.put(field.getKey(), field.getValue()));
    provenanceFields.forEach((name, value) -> root.set(name, value.deepCopy()));
    root.set("profile", profileJson(profile));
    ArrayNode singletonJson = root.putArray("singletons");
    sortedSingletons().forEach(task -> singletonJson.add(singletonJson(task)));
    ArrayNode pairJson = root.putArray("pairs");
    sortedPairs().forEach(task -> pairJson.add(pairJson(task)));
    ArrayNode selected = root.putArray("selectedPairs");
    sortedPairs().forEach(task -> selected.add(task.taskRef()));
    ArrayNode involved = root.putArray("involvedEntries");
    involvedEntries().forEach(involved::add);
    root.put("totalCombinations", totalCombinations());
    root.put("plannedCalls", plannedCalls());
    root.set("excludedMethodKeys", strings(profile.excludedMethodKeys()));
    ObjectNode reasons = root.putObject("excludedMethodReasons");
    new TreeMap<>(excludedMethodReasons).forEach(reasons::put);
    ObjectNode postings = root.putObject("featurePostings");
    featurePostings.forEach((feature, entries) -> postings.set(feature, strings(entries)));
    root.put("integritySha256", fingerprint(root));
    return root;
  }

  public ImmutableBytes canonicalJson() {
    return CODEC.encodeCanonical(toJson());
  }

  public static OntologyTaskManifest reopen(ImmutableBytes canonicalJson) {
    Objects.requireNonNull(canonicalJson, "canonicalJson");
    try {
      JsonNode decoded = CODEC.parseCanonical(canonicalJson);
      if (!(decoded instanceof ObjectNode root))
        throw new IllegalArgumentException("manifest must be an object");
      if (!canonicalJson.equals(CODEC.encodeCanonical(root))) {
        throw new IllegalArgumentException("manifest bytes are not canonical");
      }
      if (!VERSION.equals(text(root.get("schemaVersion"), "schemaVersion"))) {
        throw new IllegalArgumentException("unsupported manifest schema version");
      }
      ObjectNode unsigned = root.deepCopy();
      String suppliedFingerprint = text(unsigned.remove("integritySha256"), "integritySha256");
      if (!suppliedFingerprint.equals(fingerprint(unsigned))) {
        throw new IllegalArgumentException("manifest integrity fingerprint does not match");
      }
      OntologyTaskManifest manifest =
          new OntologyTaskManifest(
              text(root.get("sourceKey"), "sourceKey"),
              readProfile(object(root.get("profile"), "profile")),
              readSingletons(array(root.get("singletons"), "singletons")),
              readPairs(array(root.get("pairs"), "pairs")),
              provenanceFrom(root),
              readReasons(object(root.get("excludedMethodReasons"), "excludedMethodReasons")));
      validateDerived(manifest);
      if (!CODEC.encodeCanonical(root).equals(manifest.canonicalJson())) {
        throw new IllegalArgumentException(
            "manifest contains non-derived or non-canonical metadata");
      }
      return manifest;
    } catch (IllegalArgumentException exception) {
      throw exception;
    } catch (Exception exception) {
      throw new IllegalArgumentException("cannot reopen ontology task manifest", exception);
    }
  }

  public record SingletonTask(
      String taskRef, String entryId, Set<String> featureIds, Set<String> specificMethodIds) {
    public SingletonTask(String taskRef, String entryId, Set<String> featureIds) {
      this(taskRef, entryId, featureIds, Set.of());
    }

    public SingletonTask {
      requireText(taskRef, "taskRef");
      requireText(entryId, "entryId");
      featureIds = immutableSet(featureIds);
      specificMethodIds = immutableSet(specificMethodIds);
      if (!featureIds.containsAll(specificMethodIds)
          || specificMethodIds.stream().anyMatch(id -> !id.startsWith("METHOD:"))) {
        throw new IllegalArgumentException("specific method ids must be method features");
      }
    }
  }

  public record PairTask(
      String taskRef,
      String leftEntryId,
      String rightEntryId,
      int leftSize,
      int rightSize,
      int commonCount,
      Set<String> commonFeatureIds,
      Set<String> specificFeatureIds,
      Map<String, Integer> specificFeatureFrequencies) {
    public PairTask {
      requireText(taskRef, "taskRef");
      requireText(leftEntryId, "leftEntryId");
      requireText(rightEntryId, "rightEntryId");
      if (leftEntryId.compareTo(rightEntryId) >= 0) {
        throw new IllegalArgumentException("pair entry ids must be canonical ascending order");
      }
      if (leftSize < 0 || rightSize < 0 || commonCount < 0) {
        throw new IllegalArgumentException("feature counts cannot be negative");
      }
      commonFeatureIds = immutableSet(commonFeatureIds);
      specificFeatureIds = immutableSet(specificFeatureIds);
      specificFeatureFrequencies = immutableFrequencyMap(specificFeatureFrequencies);
    }
  }

  private static Set<String> immutableSet(Set<String> values) {
    Objects.requireNonNull(values, "values");
    return Collections.unmodifiableSet(new LinkedHashSet<>(values));
  }

  private static Map<String, Integer> immutableFrequencyMap(Map<String, Integer> values) {
    Objects.requireNonNull(values, "values");
    LinkedHashMap<String, Integer> copied = new LinkedHashMap<>();
    for (Map.Entry<String, Integer> entry : values.entrySet()) {
      if (entry.getKey() == null || entry.getValue() == null || entry.getValue() <= 0) {
        throw new IllegalArgumentException("specific feature frequencies must be positive");
      }
      copied.put(entry.getKey(), entry.getValue());
    }
    return Collections.unmodifiableMap(copied);
  }

  private static Map<String, String> immutableReasons(Map<String, String> values) {
    Objects.requireNonNull(values, "excludedMethodReasons");
    TreeMap<String, String> copied = new TreeMap<>();
    for (Map.Entry<String, String> entry : values.entrySet()) {
      requireText(entry.getKey(), "exclusion reason key");
      requireText(entry.getValue(), "exclusion reason");
      copied.put(entry.getKey(), entry.getValue());
    }
    return Collections.unmodifiableMap(new LinkedHashMap<>(copied));
  }

  private static Map<String, Set<String>> immutablePostings(List<SingletonTask> tasks) {
    TreeMap<String, TreeSet<String>> collected = new TreeMap<>();
    for (SingletonTask task : tasks) {
      for (String feature : task.featureIds()) {
        collected.computeIfAbsent(feature, ignored -> new TreeSet<>()).add(task.entryId());
      }
    }
    LinkedHashMap<String, Set<String>> frozen = new LinkedHashMap<>();
    collected.forEach(
        (feature, entries) ->
            frozen.put(feature, Collections.unmodifiableSet(new LinkedHashSet<>(entries))));
    return Collections.unmodifiableMap(frozen);
  }

  private static ObjectNode profileJson(OntologyProfile value) {
    ObjectNode json = JSON.objectNode();
    json.set("excludedMethodKeys", strings(value.excludedMethodKeys()));
    json.put("excludeConstructors", value.excludeConstructors());
    json.set("excludedPathFragments", strings(value.excludedPathFragments()));
    json.put("ratioNumerator", value.ratioNumerator());
    json.put("ratioDenominator", value.ratioDenominator());
    json.put("minimumCommonFeatures", value.minimumCommonFeatures());
    json.put("maxSpecificFrequency", value.maxSpecificFrequency());
    json.put("maxModelInputBytes", value.maxModelInputBytes());
    json.put("maxModelOutputBytes", value.maxModelOutputBytes());
    json.set("specificMethodPathFragments", strings(value.specificMethodPathFragments()));
    return json;
  }

  private static ObjectNode singletonJson(SingletonTask task) {
    ObjectNode json = JSON.objectNode();
    json.put("taskRef", task.taskRef());
    json.put("entryId", task.entryId());
    json.set("featureIds", strings(task.featureIds()));
    json.set("specificMethodIds", strings(task.specificMethodIds()));
    return json;
  }

  private static ObjectNode pairJson(PairTask task) {
    ObjectNode json = JSON.objectNode();
    json.put("taskRef", task.taskRef());
    json.put("leftEntryId", task.leftEntryId());
    json.put("rightEntryId", task.rightEntryId());
    json.put("leftSize", task.leftSize());
    json.put("rightSize", task.rightSize());
    json.put("commonCount", task.commonCount());
    json.set("commonFeatureIds", strings(task.commonFeatureIds()));
    json.set("specificFeatureIds", strings(task.specificFeatureIds()));
    ObjectNode frequencies = json.putObject("specificFeatureFrequencies");
    new TreeMap<>(task.specificFeatureFrequencies()).forEach(frequencies::put);
    return json;
  }

  private static ArrayNode strings(Set<String> values) {
    ArrayNode result = JSON.arrayNode();
    values.stream().sorted().forEach(result::add);
    return result;
  }

  private List<SingletonTask> sortedSingletons() {
    return singletons.stream().sorted(Comparator.comparing(SingletonTask::entryId)).toList();
  }

  private List<PairTask> sortedPairs() {
    return pairs.stream()
        .sorted(Comparator.comparing(PairTask::leftEntryId).thenComparing(PairTask::rightEntryId))
        .toList();
  }

  private List<String> involvedEntries() {
    TreeSet<String> entries = new TreeSet<>();
    for (PairTask pair : pairs) {
      entries.add(pair.leftEntryId());
      entries.add(pair.rightEntryId());
    }
    return List.copyOf(entries);
  }

  private long totalCombinations() {
    long count = singletons.size();
    return Math.multiplyExact(count, count - 1) / 2;
  }

  private static ObjectNode provenanceFrom(ObjectNode root) {
    ObjectNode result = JSON.objectNode();
    root.fields()
        .forEachRemaining(
            field -> {
              if (!FIXED_FIELDS.contains(field.getKey()))
                result.set(field.getKey(), field.getValue().deepCopy());
            });
    return result;
  }

  private static void rejectReservedOrHostFields(JsonNode value) {
    if (value.isObject()) {
      var fields = value.fields();
      while (fields.hasNext()) {
        var field = fields.next();
        if (FIXED_FIELDS.contains(field.getKey()) || field.getKey().equalsIgnoreCase("hostPath")) {
          throw new IllegalArgumentException("provenance contains a reserved or host-path field");
        }
        rejectNestedHostFields(field.getValue());
      }
    }
  }

  private static void rejectNestedHostFields(JsonNode value) {
    if (value.isObject()) {
      var fields = value.fields();
      while (fields.hasNext()) {
        var field = fields.next();
        if (field.getKey().equalsIgnoreCase("hostPath")) {
          throw new IllegalArgumentException("provenance contains a reserved or host-path field");
        }
        rejectNestedHostFields(field.getValue());
      }
    } else if (value.isArray()) {
      for (JsonNode child : value) rejectNestedHostFields(child);
    }
  }

  private static OntologyProfile readProfile(ObjectNode json) {
    exact(
        json,
        Set.of(
            "excludedMethodKeys",
            "excludeConstructors",
            "excludedPathFragments",
            "ratioNumerator",
            "ratioDenominator",
            "minimumCommonFeatures",
            "maxSpecificFrequency",
            "maxModelInputBytes",
            "maxModelOutputBytes",
            "specificMethodPathFragments"),
        "profile");
    JsonNode constructors = json.get("excludeConstructors");
    if (constructors == null || !constructors.isBoolean())
      throw new IllegalArgumentException("invalid excludeConstructors");
    return new OntologyProfile(
        textSet(array(json.get("excludedMethodKeys"), "excludedMethodKeys")),
        constructors.booleanValue(),
        textSet(array(json.get("excludedPathFragments"), "excludedPathFragments")),
        integer(json.get("ratioNumerator"), "ratioNumerator"),
        integer(json.get("ratioDenominator"), "ratioDenominator"),
        integer(json.get("minimumCommonFeatures"), "minimumCommonFeatures"),
        integer(json.get("maxSpecificFrequency"), "maxSpecificFrequency"),
        longValue(json.get("maxModelInputBytes"), "maxModelInputBytes"),
        longValue(json.get("maxModelOutputBytes"), "maxModelOutputBytes"),
        textSet(array(json.get("specificMethodPathFragments"), "specificMethodPathFragments")));
  }

  private static List<SingletonTask> readSingletons(ArrayNode json) {
    List<SingletonTask> tasks = new ArrayList<>();
    for (JsonNode node : json) {
      ObjectNode task = object(node, "singleton");
      exact(task, Set.of("taskRef", "entryId", "featureIds", "specificMethodIds"), "singleton");
      tasks.add(
          new SingletonTask(
              text(task.get("taskRef"), "taskRef"),
              text(task.get("entryId"), "entryId"),
              textSet(array(task.get("featureIds"), "featureIds")),
              textSet(array(task.get("specificMethodIds"), "specificMethodIds"))));
    }
    return tasks;
  }

  private static List<PairTask> readPairs(ArrayNode json) {
    List<PairTask> tasks = new ArrayList<>();
    for (JsonNode node : json) {
      ObjectNode task = object(node, "pair");
      exact(
          task,
          Set.of(
              "taskRef",
              "leftEntryId",
              "rightEntryId",
              "leftSize",
              "rightSize",
              "commonCount",
              "commonFeatureIds",
              "specificFeatureIds",
              "specificFeatureFrequencies"),
          "pair");
      ObjectNode frequencies =
          object(task.get("specificFeatureFrequencies"), "specificFeatureFrequencies");
      LinkedHashMap<String, Integer> values = new LinkedHashMap<>();
      frequencies
          .fields()
          .forEachRemaining(
              field ->
                  values.put(
                      text(JSON.textNode(field.getKey()), "frequency key"),
                      integer(field.getValue(), "frequency")));
      tasks.add(
          new PairTask(
              text(task.get("taskRef"), "taskRef"),
              text(task.get("leftEntryId"), "leftEntryId"),
              text(task.get("rightEntryId"), "rightEntryId"),
              integer(task.get("leftSize"), "leftSize"),
              integer(task.get("rightSize"), "rightSize"),
              integer(task.get("commonCount"), "commonCount"),
              textSet(array(task.get("commonFeatureIds"), "commonFeatureIds")),
              textSet(array(task.get("specificFeatureIds"), "specificFeatureIds")),
              values));
    }
    return tasks;
  }

  private static Map<String, String> readReasons(ObjectNode json) {
    LinkedHashMap<String, String> reasons = new LinkedHashMap<>();
    json.fields()
        .forEachRemaining(
            field -> reasons.put(field.getKey(), text(field.getValue(), "exclusion reason")));
    return reasons;
  }

  private static void validateDerived(OntologyTaskManifest manifest) {
    TreeMap<String, SingletonTask> entries = new TreeMap<>();
    TreeSet<String> taskRefs = new TreeSet<>();
    String identity = profileIdentity(manifest.profile);
    for (SingletonTask task : manifest.singletons) {
      if (entries.put(task.entryId(), task) != null || !taskRefs.add(task.taskRef())) {
        throw new IllegalArgumentException("duplicate singleton entry or task reference");
      }
      if (!task.taskRef()
          .equals(stableTaskRef("single", manifest.sourceKey, identity, task.entryId()))) {
        throw new IllegalArgumentException(
            "singleton task reference does not match manifest identity");
      }
    }
    List<PairTask> expected = derivePairs(manifest.sourceKey, manifest.profile, entries);
    if (!manifest.pairs.equals(expected)) {
      throw new IllegalArgumentException("pair tasks do not match feature catalog and profile");
    }
    for (String key : manifest.profile.excludedMethodKeys()) {
      if (!manifest.excludedMethodReasons.containsKey(key)) {
        throw new IllegalArgumentException("configured exclusion has no recorded reason: " + key);
      }
    }
  }

  private static List<PairTask> derivePairs(
      String sourceKey, OntologyProfile profile, TreeMap<String, SingletonTask> entries) {
    TreeMap<String, TreeSet<String>> postings = new TreeMap<>();
    for (SingletonTask task : entries.values()) {
      for (String feature : task.featureIds())
        postings.computeIfAbsent(feature, ignored -> new TreeSet<>()).add(task.entryId());
    }
    TreeSet<PairKey> candidates = new TreeSet<>();
    for (TreeSet<String> posting : postings.values()) {
      List<String> ids = new ArrayList<>(posting);
      for (int left = 0; left < ids.size(); left++)
        for (int right = left + 1; right < ids.size(); right++)
          candidates.add(new PairKey(ids.get(left), ids.get(right)));
    }
    String identity = profileIdentity(profile);
    List<PairTask> result = new ArrayList<>();
    for (PairKey key : candidates) {
      SingletonTask left = entries.get(key.left());
      SingletonTask right = entries.get(key.right());
      TreeSet<String> common = new TreeSet<>(left.featureIds());
      common.retainAll(right.featureIds());
      if (!qualifies(left.featureIds().size(), right.featureIds().size(), common.size(), profile))
        continue;
      TreeSet<String> specific = new TreeSet<>();
      LinkedHashMap<String, Integer> frequencies = new LinkedHashMap<>();
      for (String feature : common) {
        int frequency = postings.get(feature).size();
        if (frequency <= profile.maxSpecificFrequency()
            && (feature.startsWith("STATEMENT:")
                || (feature.startsWith("METHOD:")
                    && left.specificMethodIds().contains(feature)
                    && right.specificMethodIds().contains(feature)))) {
          specific.add(feature);
          frequencies.put(feature, frequency);
        }
      }
      if (!specific.isEmpty()) {
        result.add(
            new PairTask(
                stableTaskRef("pair", sourceKey, identity, key.left(), key.right()),
                key.left(),
                key.right(),
                left.featureIds().size(),
                right.featureIds().size(),
                common.size(),
                common,
                specific,
                frequencies));
      }
    }
    return result;
  }

  private static boolean qualifies(int left, int right, int common, OntologyProfile profile) {
    if (common >= profile.minimumCommonFeatures()) return true;
    BigInteger shared = BigInteger.valueOf(common);
    BigInteger numerator = BigInteger.valueOf(profile.ratioNumerator());
    BigInteger denominator = BigInteger.valueOf(profile.ratioDenominator());
    return (left > 0
            && shared.multiply(denominator).compareTo(BigInteger.valueOf(left).multiply(numerator))
                >= 0)
        || (right > 0
            && shared.multiply(denominator).compareTo(BigInteger.valueOf(right).multiply(numerator))
                >= 0);
  }

  private static String profileIdentity(OntologyProfile profile) {
    return String.join(
        "\n",
        joined(profile.excludedMethodKeys()),
        Boolean.toString(profile.excludeConstructors()),
        joined(profile.excludedPathFragments()),
        joined(profile.specificMethodPathFragments()),
        Integer.toString(profile.ratioNumerator()),
        Integer.toString(profile.ratioDenominator()),
        Integer.toString(profile.minimumCommonFeatures()),
        Integer.toString(profile.maxSpecificFrequency()),
        Long.toString(profile.maxModelInputBytes()),
        Long.toString(profile.maxModelOutputBytes()));
  }

  private static String joined(Set<String> values) {
    return values.stream().sorted().collect(java.util.stream.Collectors.joining("\u0001"));
  }

  private static String stableTaskRef(String kind, String... parts) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      updateFramed(digest, kind);
      for (String part : parts) updateFramed(digest, part);
      return "ontology-" + kind + "-" + java.util.HexFormat.of().formatHex(digest.digest());
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  private static void updateFramed(MessageDigest digest, String value) {
    byte[] bytes = Objects.requireNonNull(value, "framed value").getBytes(StandardCharsets.UTF_8);
    digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
    digest.update(bytes);
  }

  private static String fingerprint(ObjectNode unsigned) {
    try {
      return java.util.HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(CODEC.encodeCanonical(unsigned).copyToByteArray()));
    } catch (NoSuchAlgorithmException unavailable) {
      throw new IllegalStateException("SHA-256 is unavailable", unavailable);
    }
  }

  private static ObjectNode object(JsonNode node, String name) {
    if (!(node instanceof ObjectNode result))
      throw new IllegalArgumentException(name + " must be an object");
    return result;
  }

  private static ArrayNode array(JsonNode node, String name) {
    if (!(node instanceof ArrayNode result))
      throw new IllegalArgumentException(name + " must be an array");
    return result;
  }

  private static Set<String> textSet(ArrayNode values) {
    LinkedHashSet<String> result = new LinkedHashSet<>();
    for (JsonNode value : values) {
      String text = text(value, "set value");
      if (!result.add(text)) throw new IllegalArgumentException("duplicate set value: " + text);
    }
    return result;
  }

  private static String text(JsonNode node, String name) {
    if (node == null || !node.isTextual() || node.textValue().isBlank())
      throw new IllegalArgumentException(name + " must be nonblank text");
    return node.textValue();
  }

  private static int integer(JsonNode node, String name) {
    if (node == null || !node.isIntegralNumber() || !node.canConvertToInt())
      throw new IllegalArgumentException(name + " must be an integer");
    return node.intValue();
  }

  private static long longValue(JsonNode node, String name) {
    if (node == null || !node.isIntegralNumber())
      throw new IllegalArgumentException(name + " must be an integer");
    return node.longValue();
  }

  private static void exact(ObjectNode object, Set<String> fields, String name) {
    LinkedHashSet<String> actual = new LinkedHashSet<>();
    object.fieldNames().forEachRemaining(actual::add);
    if (!actual.equals(fields)) throw new IllegalArgumentException(name + " fields are not exact");
  }

  private record PairKey(String left, String right) implements Comparable<PairKey> {
    private PairKey {
      if (left.compareTo(right) >= 0)
        throw new IllegalArgumentException("pair key must be ascending");
    }

    @Override
    public int compareTo(PairKey other) {
      int comparison = left.compareTo(other.left);
      return comparison == 0 ? right.compareTo(other.right) : comparison;
    }
  }

  private static void requireText(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " must be nonblank");
    }
  }
}
