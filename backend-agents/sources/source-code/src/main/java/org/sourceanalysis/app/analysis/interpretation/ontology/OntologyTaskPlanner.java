package org.sourceanalysis.app.analysis.interpretation.ontology;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Pure technical-feature planner for ontology singleton and pair tasks. */
public final class OntologyTaskPlanner {
  private OntologyTaskPlanner() {}

  public static OntologyTaskManifest plan(OntologyEvidenceCorpus corpus, OntologyProfile profile) {
    Objects.requireNonNull(corpus, "corpus");
    Objects.requireNonNull(profile, "profile");
    return corpus.technicalPlan(profile);
  }

  static OntologyTaskManifest computeFresh(OntologyEvidenceCorpus corpus, OntologyProfile profile) {
    TreeMap<String, EntryFeatures> byEntry = new TreeMap<>();
    TreeMap<String, String> exclusionReasons = new TreeMap<>();
    TreeSet<String> encounteredConfiguredKeys = new TreeSet<>();
    for (String entryId : corpus.entryIds()) {
      byEntry.put(
          entryId,
          collectFeatures(corpus.entry(entryId), profile, exclusionReasons, encounteredConfiguredKeys));
    }
    for (String key : profile.excludedMethodKeys()) {
      if (!encounteredConfiguredKeys.contains(key)) {
        exclusionReasons.putIfAbsent(key, "CONFIGURED_UNUSED");
      }
    }

    TreeMap<String, TreeSet<String>> postings = new TreeMap<>();
    for (Map.Entry<String, EntryFeatures> entry : byEntry.entrySet()) {
      for (String feature : entry.getValue().featureIds()) {
        postings.computeIfAbsent(feature, ignored -> new TreeSet<>()).add(entry.getKey());
      }
    }

    List<OntologyTaskManifest.SingletonTask> singletons = new ArrayList<>();
    String profileIdentity = profileIdentity(profile);
    for (Map.Entry<String, EntryFeatures> entry : byEntry.entrySet()) {
      singletons.add(
          new OntologyTaskManifest.SingletonTask(
              stableTaskRef("single", corpus.sourceKey(), profileIdentity, entry.getKey()),
              entry.getKey(),
              entry.getValue().featureIds(),
              entry.getValue().specificMethodIds()));
    }

    TreeSet<PairKey> candidates = new TreeSet<>();
    for (TreeSet<String> posting : postings.values()) {
      List<String> ids = new ArrayList<>(posting);
      for (int left = 0; left < ids.size(); left++) {
        for (int right = left + 1; right < ids.size(); right++) {
          candidates.add(new PairKey(ids.get(left), ids.get(right)));
        }
      }
    }

    List<OntologyTaskManifest.PairTask> pairs = new ArrayList<>();
    for (PairKey key : candidates) {
      EntryFeatures left = byEntry.get(key.left());
      EntryFeatures right = byEntry.get(key.right());
      TreeSet<String> common = new TreeSet<>(left.featureIds());
      common.retainAll(right.featureIds());
      int commonCount = common.size();
      if (!qualifiesByQuantity(
          left.featureIds().size(), right.featureIds().size(), commonCount, profile)) {
        continue;
      }

      TreeSet<String> specific = new TreeSet<>();
      LinkedHashMap<String, Integer> frequencies = new LinkedHashMap<>();
      for (String feature : common) {
        int frequency = postings.get(feature).size();
        if (frequency > profile.maxSpecificFrequency()) {
          continue;
        }
        if (feature.startsWith("STATEMENT:")
            || (feature.startsWith("METHOD:")
                && left.specificMethodIds().contains(feature)
                && right.specificMethodIds().contains(feature))) {
          specific.add(feature);
          frequencies.put(feature, frequency);
        }
      }
      if (specific.isEmpty()) {
        continue;
      }

      pairs.add(
          new OntologyTaskManifest.PairTask(
              stableTaskRef("pair", corpus.sourceKey(), profileIdentity, key.left(), key.right()),
              key.left(),
              key.right(),
              left.featureIds().size(),
              right.featureIds().size(),
              commonCount,
              common,
              specific,
              frequencies));
    }
    return new OntologyTaskManifest(
        corpus.sourceKey(), profile, singletons, pairs, corpus.provenance(), exclusionReasons);
  }

  /** Builds the closed P03 use graph without changing the historical planner/manifest wire. */
  public static UseTaskManifest planUses(
      OntologyEvidenceCorpus corpus, OntologyUseMaterials materials, OntologyProfile profile) {
    return OntologyUseTaskPlanner.plan(corpus, materials, profile);
  }

  /** Selects saved tasks from registered page owners and explicitly added entries. */
  public static OntologyUseScopeSelection selectFrontendUses(
      OntologyUseMaterials materials, UseTaskManifest manifest, Set<String> additionalEntryIds) {
    Objects.requireNonNull(materials, "materials");
    Objects.requireNonNull(manifest, "manifest");
    Objects.requireNonNull(additionalEntryIds, "additionalEntryIds");
    if (!materials.sourceKey().equals(manifest.sourceKey())) {
      throw new IllegalArgumentException("SOURCE_BASIS_MISMATCH: manifest and materials differ");
    }
    if (!materials.materialFingerprint().equals(manifest.materialFingerprint())) {
      throw new IllegalArgumentException(
          "MATERIAL_FINGERPRINT_MISMATCH: frozen P02 material drifted");
    }

    JsonNode inventory = materials.useInventoryRows();
    JsonNode useAliases = materials.useAliasRows();
    TreeMap<String, List<JsonNode>> aliases = new TreeMap<>();
    TreeSet<String> knownEntries = new TreeSet<>();
    if (useAliases != null) {
      for (JsonNode alias : useAliases) {
        String ref = selectionText(alias, "alias");
        if (!ref.isBlank()) aliases.computeIfAbsent(ref, ignored -> new ArrayList<>()).add(alias);
        String entryId = selectionText(alias, "entryId");
        if (!ref.isBlank() && !entryId.isBlank()) knownEntries.add(entryId);
      }
    }
    for (UseTaskManifest.Task task : manifest.tasks()) knownEntries.addAll(task.entryIds());

    List<OntologyUseScopeSelection.Gap> gaps = new ArrayList<>();
    var discoveryNotices = materials.discoveryNotices();
    if (discoveryNotices == null) {
      gaps.add(new OntologyUseScopeSelection.Gap("TECHNICAL_DISCOVERY_SCOPE_UNRECORDED", "",
          "Historical material did not record frontend discovery coverage"));
    } else {
      for (JsonNode notice : discoveryNotices) gaps.add(new OntologyUseScopeSelection.Gap(
          "TECHNICAL_DISCOVERY_UNCONFIRMED", "", notice.toString()));
      if ("DISABLED".equals(materials.discoveryScopeState())) gaps.add(new OntologyUseScopeSelection.Gap(
          "TECHNICAL_FRONTEND_DISABLED", "", "Frontend discovery was explicitly disabled"));
    }

    TreeSet<String> pageRefs = new TreeSet<>();
    if (inventory == null) {
      gaps.add(
          new OntologyUseScopeSelection.Gap(
              "PAGE_OPERATION_ALIAS_INVENTORY_INVALID", "", "useInventory is not an array"));
    } else {
      for (JsonNode use : inventory) {
        if (!"PAGE_OPERATION".equals(selectionText(use, "role"))) continue;
        String ref = selectionText(use, "useKey");
        if (ref.isBlank()) {
          gaps.add(
              new OntologyUseScopeSelection.Gap(
                  "PAGE_OPERATION_ALIAS_INVALID", ref, "page useKey is missing or blank"));
        } else {
          pageRefs.add(ref);
        }
      }
    }
    TreeSet<String> pages = new TreeSet<>();
    for (String ref : pageRefs) {
      List<JsonNode> owners = aliases.getOrDefault(ref, List.of());
      if (owners.size() != 1
          || !"PAGE_OPERATION".equals(selectionText(owners.get(0), "role"))
          || selectionText(owners.get(0), "entryId").isBlank()) {
        gaps.add(
            new OntologyUseScopeSelection.Gap(
                "PAGE_OPERATION_ALIAS_INVALID",
                ref,
                "missing, ambiguous, wrong-role or malformed owner"));
      } else {
        pages.add(selectionText(owners.get(0), "entryId"));
      }
    }

    TreeSet<String> additional = new TreeSet<>();
    for (String entryId : additionalEntryIds) {
      if (entryId == null || entryId.isBlank()) {
        throw new IllegalArgumentException("additionalEntryIds must contain nonblank IDs");
      }
      additional.add(entryId);
      if (!knownEntries.contains(entryId)) {
        gaps.add(
            new OntologyUseScopeSelection.Gap(
                "ADDITIONAL_ENTRY_UNKNOWN", "", "unknown additional entryId: " + entryId));
      }
    }
    TreeSet<String> entries = new TreeSet<>(pages);
    entries.addAll(additional);
    TreeMap<String, UseTaskManifest.Task> tasks = new TreeMap<>();
    TreeSet<String> direct = new TreeSet<>();
    for (UseTaskManifest.Task task : manifest.tasks()) {
      tasks.put(task.taskRef(), task);
      if (!task.entryIds().isEmpty() && entries.containsAll(task.entryIds())) {
        direct.add(task.taskRef());
      }
    }
    TreeSet<String> selected = new TreeSet<>(direct);
    ArrayDeque<String> pending = new ArrayDeque<>(direct);
    TreeMap<String, TreeSet<String>> parents = new TreeMap<>();
    while (!pending.isEmpty()) {
      String parent = pending.removeFirst();
      for (String dependency : tasks.get(parent).dependencyTaskRefs()) {
        if (!direct.contains(dependency)) {
          parents.computeIfAbsent(dependency, ignored -> new TreeSet<>()).add(parent);
        }
        if (selected.add(dependency)) pending.addLast(dependency);
      }
    }
    List<OntologyUseScopeSelection.DependencyAddition> additions = new ArrayList<>();
    parents.forEach(
        (ref, requiredBy) ->
            additions.add(
                new OntologyUseScopeSelection.DependencyAddition(ref, List.copyOf(requiredBy))));
    TreeSet<String> excluded = new TreeSet<>(tasks.keySet());
    excluded.removeAll(selected);
    gaps.sort(
        Comparator.comparing(OntologyUseScopeSelection.Gap::code)
            .thenComparing(OntologyUseScopeSelection.Gap::useRef)
            .thenComparing(OntologyUseScopeSelection.Gap::detail));
    return new OntologyUseScopeSelection(
        materials.sourceKey(),
        materials.materialFingerprint(),
        materials.sourceMapSha256(),
        manifest.fingerprint(),
        List.copyOf(pages),
        List.copyOf(additional),
        List.copyOf(entries),
        List.copyOf(direct),
        additions,
        List.copyOf(selected),
        List.copyOf(excluded),
        gaps);
  }

  private static String selectionText(JsonNode node, String field) {
    JsonNode value = node.path(field);
    return value.isTextual() ? value.textValue() : "";
  }

  private static EntryFeatures collectFeatures(
      JsonNode entry,
      OntologyProfile profile,
      Map<String, String> exclusionReasons,
      Set<String> encounteredConfiguredKeys) {
    TreeSet<String> features = new TreeSet<>();
    TreeSet<String> specificMethods = new TreeSet<>();

    JsonNode methods = entry.path("java").path("methods");
    if (methods.isArray()) {
      for (JsonNode method : methods) {
        String kind = method.path("kind").asText();
        if (!"METHOD".equals(kind) && !"CONSTRUCTOR".equals(kind)) {
          continue;
        }
        String key = method.path("methodKey").asText();
        if (key.isBlank()) {
          continue;
        }
        if (profile.excludedMethodKeys().contains(key)) encounteredConfiguredKeys.add(key);
        if ("CONSTRUCTOR".equals(kind) && profile.excludeConstructors()) {
          exclusionReasons.putIfAbsent(key, "CONSTRUCTOR");
          continue;
        }
        if (profile.excludedMethodKeys().contains(key)) {
          exclusionReasons.putIfAbsent(key, "CONFIGURED_METHOD_KEY");
          continue;
        }
        String path = method.path("source").path("path").asText("");
        if (excludedPath(path, profile.excludedPathFragments())) {
          exclusionReasons.putIfAbsent(key, "EXCLUDED_PATH_FRAGMENT");
          continue;
        }
        String feature = "METHOD:" + key;
        features.add(feature);
        if (specificMethodCue(method, path, profile)) {
          specificMethods.add(feature);
        }
      }
    }

    JsonNode persistence = entry.path("persistence");
    JsonNode statements = persistence.path("statements");
    if (statements.isArray()) {
      for (JsonNode statement : statements) {
        String statementRef = statement.path("statementRef").asText();
        if (!statementRef.isBlank()) {
          features.add("STATEMENT:" + statementRef);
        }
      }
    }
    JsonNode analyses = persistence.path("sqlAnalyses");
    if (analyses.isArray()) {
      for (JsonNode analysis : analyses) {
        collectTables(analysis.path("ast"), features);
      }
    }
    return new EntryFeatures(features, specificMethods);
  }

  /** Traverses only the explicitly modeled SQL AST children, never arbitrary attributes. */
  private static void collectTables(JsonNode ast, Set<String> features) {
    if (!ast.isObject()) {
      return;
    }
    if ("TABLE".equals(ast.path("kind").asText()) && ast.path("value").isTextual()) {
      String qualifiedName = ast.path("value").textValue();
      if (!qualifiedName.isBlank()) {
        features.add("TABLE:" + qualifiedName);
      }
    }
    JsonNode children = ast.get("children");
    if (children != null && children.isArray()) {
      for (JsonNode child : children) {
        collectTables(child, features);
      }
    }
  }

  private static boolean excludedPath(String path, Set<String> fragments) {
    for (String fragment : fragments) {
      if (path.contains(fragment)) {
        return true;
      }
    }
    return false;
  }

  private static boolean specificMethodCue(JsonNode method, String path, OntologyProfile profile) {
    if ("CONSTRUCTOR".equals(method.path("kind").asText())) return false;
    String declaredRole = method.path("declaredRole").asText();
    if ("SERVICE".equals(declaredRole) || "MAPPER".equals(declaredRole)) {
      return true;
    }
    String normalized = path.replace('\\', '/');
    for (String fragment : profile.specificMethodPathFragments()) {
      if (normalized.contains(fragment.replace('\\', '/'))) return true;
    }
    return false;
  }

  private static boolean qualifiesByQuantity(
      int left, int right, int common, OntologyProfile profile) {
    if (common >= profile.minimumCommonFeatures()) {
      return true;
    }
    BigInteger commonValue = BigInteger.valueOf(common);
    BigInteger numerator = BigInteger.valueOf(profile.ratioNumerator());
    BigInteger denominator = BigInteger.valueOf(profile.ratioDenominator());
    return (left > 0
            && commonValue
                    .multiply(denominator)
                    .compareTo(BigInteger.valueOf(left).multiply(numerator))
                >= 0)
        || (right > 0
            && commonValue
                    .multiply(denominator)
                    .compareTo(BigInteger.valueOf(right).multiply(numerator))
                >= 0);
  }

  private static String profileIdentity(OntologyProfile profile) {
    List<String> methods = new ArrayList<>(profile.excludedMethodKeys());
    List<String> paths = new ArrayList<>(profile.excludedPathFragments());
    List<String> specificPaths = new ArrayList<>(profile.specificMethodPathFragments());
    methods.sort(Comparator.naturalOrder());
    paths.sort(Comparator.naturalOrder());
    specificPaths.sort(Comparator.naturalOrder());
    return String.join(
        "\n",
        String.join("\u0001", methods),
        Boolean.toString(profile.excludeConstructors()),
        String.join("\u0001", paths),
        String.join("\u0001", specificPaths),
        Integer.toString(profile.ratioNumerator()),
        Integer.toString(profile.ratioDenominator()),
        Integer.toString(profile.minimumCommonFeatures()),
        Integer.toString(profile.maxSpecificFrequency()),
        Long.toString(profile.maxModelInputBytes()),
        Long.toString(profile.maxModelOutputBytes()));
  }

  /** Length-framed SHA-256 input prevents source/profile or entry-id concatenation ambiguity. */
  private static String stableTaskRef(String kind, String... parts) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      updateFramed(digest, kind);
      for (String part : parts) {
        updateFramed(digest, part);
      }
      byte[] bytes = digest.digest();
      StringBuilder hex = new StringBuilder(bytes.length * 2);
      for (byte value : bytes) {
        hex.append(Character.forDigit((value >>> 4) & 0x0f, 16));
        hex.append(Character.forDigit(value & 0x0f, 16));
      }
      return "ontology-" + kind + "-" + hex;
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 is unavailable", exception);
    }
  }

  private static void updateFramed(MessageDigest digest, String value) {
    byte[] bytes = Objects.requireNonNull(value, "framed value").getBytes(StandardCharsets.UTF_8);
    digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
    digest.update(bytes);
  }

  private record EntryFeatures(Set<String> featureIds, Set<String> specificMethodIds) {
    private EntryFeatures {
      featureIds = Set.copyOf(featureIds);
      specificMethodIds = Set.copyOf(specificMethodIds);
    }
  }

  private record PairKey(String left, String right) implements Comparable<PairKey> {
    private PairKey {
      if (left.compareTo(right) >= 0) {
        throw new IllegalArgumentException("pair key must be ascending");
      }
    }

    @Override
    public int compareTo(PairKey other) {
      int first = left.compareTo(other.left);
      return first != 0 ? first : right.compareTo(other.right);
    }
  }
}
