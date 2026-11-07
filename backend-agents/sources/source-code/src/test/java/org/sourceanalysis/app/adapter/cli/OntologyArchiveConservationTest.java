package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;

/** Bounded byte-conservation checks; a verified inventory is not source or semantic authority. */
class OntologyArchiveConservationTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String RUNTIME =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";
  private static final String CLAIM = "ARCHIVE_BYTE_CONSERVATION_ONLY";
  private static final Set<String> DECLARATION_FIELDS =
      Set.of(
          "schemaVersion", "claim", "roots", "sourceInventory", "entries", "baselineInventories");
  private static final Set<String> ROOT_FIELDS = Set.of("rootId", "absolutePath");
  private static final Set<String> ENTRY_FIELDS =
      Set.of("rootId", "relativePath", "bytes", "sha256", "kinds", "declaredBy");
  private static final Set<String> BASELINE_FIELDS =
      Set.of("schemaVersion", "sourceInputs", "entries");
  private static final Set<String> BASELINE_ENTRY_FIELDS =
      Set.of("rootId", "relativePath", "bytes", "sha256");
  private static final Set<String> BASELINE_REFERENCE_FIELDS =
      Set.of("file", "sha256", "entriesField", "memberCount");

  @TempDir Path temporaryDirectory;

  @Test
  void verifiesScopedFileBytesAndProjectsOnlySafeInventoryMetadataWithoutWriting()
      throws Exception {
    Path rootA = Files.createDirectory(temporaryDirectory.resolve("archive-a"));
    Path rootB = Files.createDirectory(temporaryDirectory.resolve("archive-b"));
    byte[] bytesA = "neutral archive member A\n".getBytes(StandardCharsets.UTF_8);
    byte[] bytesB = "neutral archive member B\n".getBytes(StandardCharsets.UTF_8);
    Files.write(rootA.resolve("one.txt"), bytesA);
    Files.createDirectories(rootB.resolve("nested"));
    Files.write(rootB.resolve("nested/two.txt"), bytesB);
    ObjectNode sourceBasis = sourceBasis();
    Path declarationFile =
        writeDeclaration(
            "complete.json",
            sourceBasis,
            roots(rootA, rootB),
            entries(
                entry("neutral-root-a", "one.txt", bytesA),
                entry("neutral-root-b", "nested/two.txt", bytesB)));
    String expectedDeclarationSha256 = sha256(Files.readAllBytes(declarationFile));
    Map<String, String> before = tree(temporaryDirectory);

    ObjectNode inventory =
        invokeVerifier(verifier(), declarationFile, expectedDeclarationSha256, sourceBasis);

    assertThat(fieldNames(inventory))
        .isEqualTo(
            Set.of(
                "schemaVersion",
                "inventorySha256",
                "claim",
                "roots",
                "sourceInventory",
                "entries"));
    assertThat(inventory.path("schemaVersion").asText())
        .isEqualTo("ontology-seal-archive-conservation-v1");
    assertThat(inventory.path("inventorySha256").asText()).isEqualTo(expectedDeclarationSha256);
    assertThat(inventory.path("claim").asText()).isEqualTo(CLAIM);
    assertThat(inventory.path("sourceInventory")).isEqualTo(sourceBasis);
    assertThat(inventory.path("roots").size()).isEqualTo(2);
    Set<String> rootIds = new HashSet<>();
    for (JsonNode root : inventory.path("roots")) {
      assertThat(fieldNames((ObjectNode) root)).isEqualTo(Set.of("rootId"));
      rootIds.add(root.path("rootId").asText());
    }
    assertThat(rootIds).containsExactlyInAnyOrder("neutral-root-a", "neutral-root-b");
    assertThat(inventory.path("entries").size()).isEqualTo(2);
    Map<String, JsonNode> entriesByPath = entriesByPath(inventory.path("entries"));
    assertEntry(entriesByPath.get("one.txt"), "neutral-root-a", "one.txt", bytesA);
    assertEntry(
        entriesByPath.get("nested/two.txt"), "neutral-root-b", "nested/two.txt", bytesB);
    String encodedInventory =
        new String(CANONICAL.encodeCanonical(inventory).copyToByteArray(), StandardCharsets.UTF_8);
    assertThat(encodedInventory).doesNotContain(rootA.toAbsolutePath().toString());
    assertThat(encodedInventory).doesNotContain(rootB.toAbsolutePath().toString());
    assertThat(tree(temporaryDirectory)).isEqualTo(before);
  }

  @Test
  void rejectsDriftMissingUnsafeDuplicateAndIncorrectHashDeclarationsWithoutWriting()
      throws Exception {
    Method verifier = verifier();
    byte[] declared = "declared neutral bytes\n".getBytes(StandardCharsets.UTF_8);
    ArchiveFixture drift =
        fixtureWithEntry("drift", "file.txt", declared, declared, "neutral-root-a");
    Files.write(
        drift.root().resolve("file.txt"),
        "changed neutral bytes\n".getBytes(StandardCharsets.UTF_8));
    assertRejectedWithoutWriting(verifier, drift, drift.declarationSha256());

    ArchiveFixture missing =
        fixtureWithEntry("missing", "missing.txt", declared, declared, "neutral-root-a");
    Files.delete(missing.root().resolve("missing.txt"));
    assertRejectedWithoutWriting(verifier, missing, missing.declarationSha256());

    ArchiveFixture badEntryHash =
        fixtureWithEntry("entry-hash", "file.txt", declared, declared, "neutral-root-a");
    ObjectNode wrongEntry =
        entry("neutral-root-a", "file.txt", declared).put("sha256", "f".repeat(64));
    badEntryHash = rewriteDeclaration(badEntryHash, entries(wrongEntry));
    assertRejectedWithoutWriting(verifier, badEntryHash, badEntryHash.declarationSha256());

    ArchiveFixture duplicate =
        fixtureWithEntry("duplicate", "file.txt", declared, declared, "neutral-root-a");
    ObjectNode conflicting =
        entry("neutral-root-a", "file.txt", "different bytes".getBytes(StandardCharsets.UTF_8));
    duplicate =
        rewriteDeclaration(
            duplicate, entries(entry("neutral-root-a", "file.txt", declared), conflicting));
    assertRejectedWithoutWriting(verifier, duplicate, duplicate.declarationSha256());

    ArchiveFixture wrongDeclarationHash =
        fixtureWithEntry("declaration-hash", "file.txt", declared, declared, "neutral-root-a");
    assertRejectedWithoutWriting(verifier, wrongDeclarationHash, "e".repeat(64));
  }

  @Test
  void rejectsEscapingAbsoluteCrossRootAndSymlinkEntriesWithoutWriting() throws Exception {
    Method verifier = verifier();
    byte[] content = "neutral protected member\n".getBytes(StandardCharsets.UTF_8);
    Path rootA = Files.createDirectory(temporaryDirectory.resolve("escape-a"));
    Path rootB = Files.createDirectory(temporaryDirectory.resolve("escape-b"));
    Path outside = temporaryDirectory.resolve("outside.txt");
    Files.write(outside, content);

    ArchiveFixture traversal =
        fixtureWithRootsAndEntries(
            "traversal",
            roots(rootA, rootB),
            entries(entry("neutral-root-a", "../outside.txt", content)),
            rootA,
            declarationSourceBasis());
    assertRejectedWithoutWriting(verifier, traversal, traversal.declarationSha256());

    Files.write(rootB.resolve("cross-root.txt"), content);
    ArchiveFixture crossRoot =
        fixtureWithRootsAndEntries(
            "cross-root",
            roots(rootA, rootB),
            entries(entry("neutral-root-a", "../escape-b/cross-root.txt", content)),
            rootA,
            declarationSourceBasis());
    assertRejectedWithoutWriting(verifier, crossRoot, crossRoot.declarationSha256());

    ArchiveFixture absolute =
        fixtureWithRootsAndEntries(
            "absolute",
            roots(rootA, rootB),
            entries(entry("neutral-root-a", outside.toAbsolutePath().toString(), content)),
            rootA,
            declarationSourceBasis());
    assertRejectedWithoutWriting(verifier, absolute, absolute.declarationSha256());

    Path linkedRoot = Files.createDirectory(temporaryDirectory.resolve("symlink-root"));
    Path linkedOutside = temporaryDirectory.resolve("symlink-target.txt");
    Files.write(linkedOutside, content);
    Files.createSymbolicLink(linkedRoot.resolve("linked.txt"), linkedOutside);
    ArchiveFixture symlink =
        fixtureWithRootsAndEntries(
            "symlink",
            roots(linkedRoot),
            entries(entry("neutral-root-a", "linked.txt", content)),
            linkedRoot,
            declarationSourceBasis());
    assertRejectedWithoutWriting(verifier, symlink, symlink.declarationSha256());
  }

  @Test
  void verifiesNonemptyFrozenBaselineAgainstDeclaredMembersWithoutWriting() throws Exception {
    Method verifier = verifier();
    byte[] memberBytes = "neutral baseline member\n".getBytes(StandardCharsets.UTF_8);
    BaselineFixture fixture =
        baselineFixture(
            "baseline-positive",
            memberBytes,
            baselineEntries(baselineEntry("neutral-root-a", "member.txt", memberBytes)),
            null,
            null);
    Map<String, String> before = tree(fixture.archive().workspace());

    ObjectNode inventory =
        invokeVerifier(
            verifier,
            fixture.archive().declarationFile(),
            fixture.archive().declarationSha256(),
            fixture.archive().sourceBasis());

    assertThat(inventory.path("claim").asText()).isEqualTo(CLAIM);
    assertThat(inventory.path("inventorySha256").asText())
        .isEqualTo(fixture.archive().declarationSha256());
    assertThat(inventory.path("sourceInventory")).isEqualTo(fixture.archive().sourceBasis());
    assertThat(inventory.path("entries").size()).isEqualTo(1);
    assertEntry(
        inventory.path("entries").get(0), "neutral-root-a", "member.txt", memberBytes);
    String encodedInventory =
        new String(CANONICAL.encodeCanonical(inventory).copyToByteArray(), StandardCharsets.UTF_8);
    assertThat(encodedInventory).doesNotContain(fixture.archive().root().toString());
    assertThat(encodedInventory).doesNotContain(fixture.baselineFile().toString());
    assertThat(tree(fixture.archive().workspace())).isEqualTo(before);
  }

  @Test
  void rejectsIncompleteConflictingAndDriftedFrozenBaselinesWithoutWriting() throws Exception {
    Method verifier = verifier();
    byte[] memberBytes = "neutral baseline member\n".getBytes(StandardCharsets.UTF_8);
    ObjectNode matchingEntry = baselineEntry("neutral-root-a", "member.txt", memberBytes);

    BaselineFixture missing =
        baselineFixture("baseline-missing", memberBytes, baselineEntries(), null, null);
    assertBaselineRejectedWithoutWriting(verifier, missing);

    ObjectNode extraEntry =
        baselineEntry(
            "neutral-root-a", "extra.txt", "neutral extra\n".getBytes(StandardCharsets.UTF_8));
    BaselineFixture extra =
        baselineFixture(
            "baseline-extra", memberBytes, baselineEntries(matchingEntry, extraEntry), null, null);
    Files.write(
        extra.archive().root().resolve("extra.txt"),
        "neutral extra\n".getBytes(StandardCharsets.UTF_8));
    assertBaselineRejectedWithoutWriting(verifier, extra);

    ObjectNode wrongHash = matchingEntry.deepCopy().put("sha256", "f".repeat(64));
    BaselineFixture digestMismatch =
        baselineFixture(
            "baseline-member-hash", memberBytes, baselineEntries(wrongHash), null, null);
    assertBaselineRejectedWithoutWriting(verifier, digestMismatch);

    ObjectNode conflictingEntry =
        baselineEntry(
            "neutral-root-a",
            "member.txt",
            "conflicting neutral bytes\n".getBytes(StandardCharsets.UTF_8));
    BaselineFixture duplicate =
        baselineFixture(
            "baseline-duplicate",
            memberBytes,
            baselineEntries(matchingEntry, conflictingEntry),
            null,
            null);
    assertBaselineRejectedWithoutWriting(verifier, duplicate);

    BaselineFixture wrongFileSha =
        baselineFixture(
            "baseline-reference-hash",
            memberBytes,
            baselineEntries(matchingEntry),
            "e".repeat(64),
            null);
    assertBaselineRejectedWithoutWriting(verifier, wrongFileSha);

    BaselineFixture wrongMemberCount =
        baselineFixture(
            "baseline-count",
            memberBytes,
            baselineEntries(matchingEntry),
            null,
            2);
    assertBaselineRejectedWithoutWriting(verifier, wrongMemberCount);

    BaselineFixture driftedBaseline =
        baselineFixture(
            "baseline-file-drift",
            memberBytes,
            baselineEntries(matchingEntry),
            null,
            null);
    Files.writeString(
        driftedBaseline.baselineFile(), "changed neutral baseline bytes\n", StandardCharsets.UTF_8);
    assertBaselineRejectedWithoutWriting(verifier, driftedBaseline);
  }

  private ArchiveFixture fixtureWithEntry(
      String name,
      String relativePath,
      byte[] diskBytes,
      byte[] declaredBytes,
      String rootId)
      throws Exception {
    Path root = Files.createDirectory(temporaryDirectory.resolve(name + "-root"));
    if (diskBytes != null) {
      Path member = root.resolve(relativePath);
      Files.createDirectories(member.getParent());
      Files.write(member, diskBytes);
    }
    ObjectNode entry = entry(rootId, relativePath, declaredBytes);
    return fixtureWithRootsAndEntries(
        name,
        roots(root),
        entries(entry),
        root,
        declarationSourceBasis());
  }

  private ArchiveFixture fixtureWithRootsAndEntries(
      String name,
      ArrayNode roots,
      ArrayNode entries,
      Path primaryRoot,
      ObjectNode sourceBasis)
      throws Exception {
    Path declaration = writeDeclaration(name + ".json", sourceBasis, roots, entries);
    return new ArchiveFixture(
        temporaryDirectory,
        primaryRoot,
        declaration,
        sourceBasis,
        sha256(Files.readAllBytes(declaration)));
  }

  private BaselineFixture baselineFixture(
      String name,
      byte[] currentBytes,
      ArrayNode baselineEntries,
      String registeredBaselineSha256,
      Integer registeredMemberCount)
      throws Exception {
    Path root = Files.createDirectory(temporaryDirectory.resolve(name + "-root"));
    Files.write(root.resolve("member.txt"), currentBytes);
    ObjectNode baseline =
        JSON.createObjectNode().put("schemaVersion", "ontology-archive-baseline-v1");
    baseline.putArray("sourceInputs");
    baseline.set("entries", baselineEntries);
    assertThat(fieldNames(baseline)).isEqualTo(BASELINE_FIELDS);
    for (JsonNode node : baseline.path("entries")) {
      assertThat(fieldNames((ObjectNode) node)).isEqualTo(BASELINE_ENTRY_FIELDS);
    }

    Path baselineFile = temporaryDirectory.resolve(name + "-baseline.json");
    Files.write(baselineFile, CANONICAL.encodeCanonical(baseline).copyToByteArray());
    String baselineSha256 = sha256(Files.readAllBytes(baselineFile));
    ArrayNode baselineInventories = JSON.createArrayNode();
    ObjectNode baselineReference =
        baselineInventories
            .addObject()
            .put("file", baselineFile.toAbsolutePath().toString())
            .put(
                "sha256",
                registeredBaselineSha256 == null
                    ? baselineSha256
                    : registeredBaselineSha256)
            .put("entriesField", "entries")
            .put(
                "memberCount",
                registeredMemberCount == null ? baselineEntries.size() : registeredMemberCount);
    assertThat(fieldNames(baselineReference)).isEqualTo(BASELINE_REFERENCE_FIELDS);

    ObjectNode source = sourceBasis();
    Path declaration =
        writeDeclaration(
            name + ".json",
            source,
            roots(root),
            entries(entry("neutral-root-a", "member.txt", currentBytes)),
            baselineInventories);
    ArchiveFixture archive =
        new ArchiveFixture(
            temporaryDirectory,
            root,
            declaration,
            source,
            sha256(Files.readAllBytes(declaration)));
    return new BaselineFixture(archive, baselineFile);
  }

  private Path writeDeclaration(
      String name, ObjectNode sourceBasis, ArrayNode roots, ArrayNode entries) throws Exception {
    return writeDeclaration(name, sourceBasis, roots, entries, JSON.createArrayNode());
  }

  private Path writeDeclaration(
      String name,
      ObjectNode sourceBasis,
      ArrayNode roots,
      ArrayNode entries,
      ArrayNode baselineInventories)
      throws Exception {
    ObjectNode declaration = declaration(sourceBasis, roots, entries, baselineInventories);
    Path file = temporaryDirectory.resolve(name);
    Files.write(file, CANONICAL.encodeCanonical(declaration).copyToByteArray());
    return file;
  }

  private ArchiveFixture rewriteDeclaration(ArchiveFixture fixture, ArrayNode entries)
      throws Exception {
    ObjectNode declaration =
        declaration(fixture.sourceBasis(), roots(fixture.root()), entries);
    Files.write(
        fixture.declarationFile(), CANONICAL.encodeCanonical(declaration).copyToByteArray());
    return new ArchiveFixture(
        fixture.workspace(),
        fixture.root(),
        fixture.declarationFile(),
        fixture.sourceBasis(),
        sha256(Files.readAllBytes(fixture.declarationFile())));
  }

  private static ObjectNode declaration(
      ObjectNode sourceBasis, ArrayNode roots, ArrayNode entries) {
    return declaration(sourceBasis, roots, entries, JSON.createArrayNode());
  }

  private static ObjectNode declaration(
      ObjectNode sourceBasis,
      ArrayNode roots,
      ArrayNode entries,
      ArrayNode baselineInventories) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("schemaVersion", "ontology-semantic-archive-declaration-v1");
    value.put("claim", CLAIM);
    value.set("roots", roots);
    value.set("sourceInventory", sourceBasis.deepCopy());
    value.set("entries", entries);
    value.set("baselineInventories", baselineInventories);
    assertThat(fieldNames(value)).isEqualTo(DECLARATION_FIELDS);
    return value;
  }

  private static ArrayNode roots(Path... paths) {
    ArrayNode roots = JSON.createArrayNode();
    for (int index = 0; index < paths.length; index++) {
      ObjectNode root =
          roots.addObject()
              .put("rootId", "neutral-root-" + (char) ('a' + index))
              .put("absolutePath", paths[index].toAbsolutePath().toString());
      assertThat(fieldNames(root)).isEqualTo(ROOT_FIELDS);
    }
    return roots;
  }

  private static ArrayNode entries(ObjectNode... entries) {
    ArrayNode values = JSON.createArrayNode();
    for (ObjectNode entry : entries) values.add(entry);
    return values;
  }

  private static ArrayNode baselineEntries(ObjectNode... entries) {
    ArrayNode values = JSON.createArrayNode();
    for (ObjectNode entry : entries) values.add(entry);
    return values;
  }

  private static ObjectNode baselineEntry(String rootId, String relativePath, byte[] bytes)
      throws Exception {
    return JSON.createObjectNode()
        .put("rootId", rootId)
        .put("relativePath", relativePath)
        .put("bytes", bytes.length)
        .put("sha256", sha256(bytes));
  }

  private static ObjectNode entry(String rootId, String relativePath, byte[] bytes)
      throws Exception {
    ObjectNode value =
        JSON.createObjectNode()
            .put("rootId", rootId)
            .put("relativePath", relativePath)
            .put("bytes", bytes.length)
            .put("sha256", sha256(bytes));
    value.putArray("kinds").add("NEUTRAL_FIXTURE");
    value.putArray("declaredBy").add("unit-test");
    return value;
  }

  private static ObjectNode sourceBasis() {
    return JSON.createObjectNode()
        .put("basisKind", "synthetic-unit-fixture")
        .put("basisSha256", "9".repeat(64));
  }

  private ObjectNode declarationSourceBasis() {
    return sourceBasis();
  }

  private static Map<String, JsonNode> entriesByPath(JsonNode entries) {
    Map<String, JsonNode> values = new HashMap<>();
    for (JsonNode entry : entries) {
      values.put(entry.path("relativePath").asText(), entry);
    }
    return values;
  }

  private static void assertEntry(
      JsonNode entry, String rootId, String relativePath, byte[] expectedBytes) throws Exception {
    assertThat(entry).isNotNull();
    assertThat(fieldNames((ObjectNode) entry)).isEqualTo(ENTRY_FIELDS);
    assertThat(entry.path("rootId").asText()).isEqualTo(rootId);
    assertThat(entry.path("relativePath").asText()).isEqualTo(relativePath);
    assertThat(entry.path("bytes").longValue()).isEqualTo(expectedBytes.length);
    assertThat(entry.path("sha256").asText()).isEqualTo(sha256(expectedBytes));
    assertThat(entry.path("kinds").size()).isEqualTo(1);
    assertThat(entry.path("kinds").get(0).asText()).isEqualTo("NEUTRAL_FIXTURE");
    assertThat(entry.path("declaredBy").size()).isEqualTo(1);
    assertThat(entry.path("declaredBy").get(0).asText()).isEqualTo("unit-test");
  }

  private static void assertBaselineRejectedWithoutWriting(
      Method verifier, BaselineFixture fixture) throws Exception {
    assertRejectedWithoutWriting(
        verifier, fixture.archive(), fixture.archive().declarationSha256());
  }

  private static void assertRejectedWithoutWriting(
      Method verifier, ArchiveFixture fixture, String expectedDeclarationSha256) throws Exception {
    Map<String, String> before = tree(fixture.workspace());
    assertThatThrownBy(
            () ->
                invokeVerifier(
                    verifier,
                    fixture.declarationFile(),
                    expectedDeclarationSha256,
                    fixture.sourceBasis()))
        .isInstanceOf(RuntimeException.class);
    assertThat(tree(fixture.workspace())).isEqualTo(before);
  }

  private static Method verifier() throws Exception {
    Class<?> runtime = Class.forName(RUNTIME);
    Method method =
        runtime.getDeclaredMethod(
            "verifyArchiveConservation", Path.class, String.class, ObjectNode.class);
    assertThat(Modifier.isPrivate(method.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(method.getModifiers())).isTrue();
    assertThat(method.getReturnType()).isEqualTo(ObjectNode.class);
    method.setAccessible(true);
    return method;
  }

  private static ObjectNode invokeVerifier(
      Method method, Path declaration, String expectedSha256, ObjectNode sourceBasis)
      throws Exception {
    try {
      return (ObjectNode) method.invoke(null, declaration, expectedSha256, sourceBasis);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static Map<String, String> tree(Path root) throws Exception {
    try (var paths = Files.walk(root)) {
      return paths
          .collect(
              Collectors.toMap(
                  path -> root.relativize(path).toString(),
                  OntologyArchiveConservationTest::pathState,
                  (first, second) -> first,
                  java.util.TreeMap::new));
    }
  }

  private static String pathState(Path path) {
    try {
      if (Files.isSymbolicLink(path)) return "LINK:" + Files.readSymbolicLink(path);
      if (Files.isDirectory(path)) return "DIRECTORY";
      byte[] bytes = Files.readAllBytes(path);
      return "FILE:" + bytes.length + ":" + sha256(bytes);
    } catch (Exception failure) {
      throw new IllegalStateException(failure);
    }
  }

  private static Set<String> fieldNames(ObjectNode value) {
    Set<String> fields = new HashSet<>();
    value.fieldNames().forEachRemaining(fields::add);
    return fields;
  }

  private static String sha256(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  private record ArchiveFixture(
      Path workspace,
      Path root,
      Path declarationFile,
      ObjectNode sourceBasis,
      String declarationSha256) {}

  private record BaselineFixture(ArchiveFixture archive, Path baselineFile) {}
}
