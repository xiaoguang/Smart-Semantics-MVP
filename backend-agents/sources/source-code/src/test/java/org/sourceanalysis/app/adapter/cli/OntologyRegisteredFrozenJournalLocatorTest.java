package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Locator-only checks; the registered bytes do not stand in for authenticated frozen content. */
class OntologyRegisteredFrozenJournalLocatorTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String RUNTIME =
      "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";
  private static final String FROZEN_PREFIX = "model-job-execution-config:";
  private static final String ROOT_ID = "neutral-archive-root";
  private static final String CONFIG_BYTES = "neutral frozen configuration bytes\n";
  private static final Set<String> DECLARATION_FIELDS =
      Set.of(
          "schemaVersion", "claim", "roots", "sourceInventory", "entries", "baselineInventories");
  private static final Set<String> ROOT_FIELDS = Set.of("rootId", "absolutePath");
  private static final Set<String> ENTRY_FIELDS =
      Set.of("rootId", "relativePath", "bytes", "sha256", "kinds", "declaredBy");

  @TempDir Path temporaryDirectory;

  @Test
  void locatesTheRegisteredOwnerJournalInsteadOfTheCurrentWorkingJournal() throws Exception {
    Fixture fixture =
        singleFixture("owner", ROOT_ID, ROOT_ID, ownerConfigPath(), null, true, false, false);
    Map<String, String> before = tree(fixture.workspace());

    Path journal =
        invokeLocator(
            locator(), fixture.declarationFile(), fixture.declarationSha256(), fixture.reference());

    assertThat(journal).isEqualTo(fixture.ownerJournal().toRealPath());
    assertThat(journal).isNotEqualTo(fixture.currentWorkingJournal().toRealPath());
    assertThat(tree(fixture.workspace())).isEqualTo(before);
  }

  @Test
  void rejectsUnregisteredMismatchedAndMisplacedConfigurationEntriesWithoutWriting()
      throws Exception {
    Method locator = locator();

    Fixture unregistered =
        singleFixture(
            "unregistered",
            ROOT_ID,
            "not-registered-root",
            ownerConfigPath(),
            null,
            true,
            false,
            false);
    assertRejectedWithoutWriting(
        locator, unregistered, unregistered.reference(), unregistered.declarationSha256());

    Fixture wrongEntryHash =
        singleFixture(
            "wrong-entry-hash",
            ROOT_ID,
            ROOT_ID,
            ownerConfigPath(),
            "f".repeat(64),
            true,
            false,
            false);
    assertRejectedWithoutWriting(
        locator, wrongEntryHash, wrongEntryHash.reference(), wrongEntryHash.declarationSha256());

    ArtifactReference unregisteredHash = frozenReference("f".repeat(64));
    Fixture noMatchingHash =
        singleFixture(
            "no-matching-hash", ROOT_ID, ROOT_ID, ownerConfigPath(), null, true, false, false);
    assertRejectedWithoutWriting(
        locator, noMatchingHash, unregisteredHash, noMatchingHash.declarationSha256());

    Fixture misplaced =
        singleFixture(
            "misplaced",
            ROOT_ID,
            ROOT_ID,
            "owner-journal/wrong-parent/" + configSha256() + ".json",
            null,
            true,
            false,
            false);
    assertRejectedWithoutWriting(
        locator, misplaced, misplaced.reference(), misplaced.declarationSha256());

    String traversal = "../outside/ontology-configurations/" + configSha256() + ".json";
    Fixture escaping =
        singleFixture("traversal", ROOT_ID, ROOT_ID, traversal, null, false, false, false);
    assertRejectedWithoutWriting(
        locator, escaping, escaping.reference(), escaping.declarationSha256());

    String absolute = temporaryDirectory.resolve("absolute-config.json").toString();
    Fixture absoluteEntry =
        singleFixture("absolute", ROOT_ID, ROOT_ID, absolute, null, false, false, false);
    assertRejectedWithoutWriting(
        locator, absoluteEntry, absoluteEntry.reference(), absoluteEntry.declarationSha256());

    Fixture actualDrift =
        singleFixture("file-drift", ROOT_ID, ROOT_ID, ownerConfigPath(), null, true, false, false);
    Files.writeString(actualDrift.configFile(), "changed neutral bytes\n", StandardCharsets.UTF_8);
    assertRejectedWithoutWriting(
        locator, actualDrift, actualDrift.reference(), actualDrift.declarationSha256());

    Fixture wrongDeclarationSha =
        singleFixture(
            "declaration-sha", ROOT_ID, ROOT_ID, ownerConfigPath(), null, true, false, false);
    assertRejectedWithoutWriting(
        locator, wrongDeclarationSha, wrongDeclarationSha.reference(), "e".repeat(64));

    Fixture wrongArtifactId =
        singleFixture("artifact-id", ROOT_ID, ROOT_ID, ownerConfigPath(), null, true, false, false);
    ArtifactReference wrongReference =
        new ArtifactReference(
            ArtifactId.parse("other-config:" + wrongArtifactId.reference().sha256().value()),
            wrongArtifactId.reference().sha256());
    assertRejectedWithoutWriting(
        locator, wrongArtifactId, wrongReference, wrongArtifactId.declarationSha256());
  }

  @Test
  void rejectsAmbiguousAndSymlinkedRegisteredConfigurationLocationsWithoutWriting()
      throws Exception {
    Method locator = locator();

    Fixture ambiguous = ambiguousFixture("ambiguous");
    assertRejectedWithoutWriting(
        locator, ambiguous, ambiguous.reference(), ambiguous.declarationSha256());

    Fixture symlinkedFile =
        singleFixture(
            "file-symlink", ROOT_ID, ROOT_ID, ownerConfigPath(), null, false, true, false);
    assertRejectedWithoutWriting(
        locator, symlinkedFile, symlinkedFile.reference(), symlinkedFile.declarationSha256());

    Fixture symlinkedRoot =
        singleFixture("root-symlink", ROOT_ID, ROOT_ID, ownerConfigPath(), null, true, false, true);
    assertRejectedWithoutWriting(
        locator, symlinkedRoot, symlinkedRoot.reference(), symlinkedRoot.declarationSha256());
  }

  private Fixture singleFixture(
      String name,
      String rootId,
      String entryRootId,
      String relativePath,
      String entrySha256,
      boolean writeFile,
      boolean symlinkFile,
      boolean symlinkRoot)
      throws Exception {
    Path actualRoot = Files.createDirectory(temporaryDirectory.resolve(name + "-root"));
    Path registeredRoot = actualRoot;
    if (symlinkRoot) {
      registeredRoot = temporaryDirectory.resolve(name + "-root-link");
      Files.createSymbolicLink(registeredRoot, actualRoot);
    }
    byte[] configBytes = CONFIG_BYTES.getBytes(StandardCharsets.UTF_8);
    String configSha = sha256(configBytes);
    Path configFile = actualRoot.resolve(relativePath).normalize();
    if (writeFile) {
      Files.createDirectories(configFile.getParent());
      if (symlinkFile) {
        Path target = temporaryDirectory.resolve(name + "-symlink-target.json");
        Files.write(target, configBytes);
        Files.createSymbolicLink(configFile, target);
      } else {
        Files.write(configFile, configBytes);
      }
    }
    Files.createDirectory(actualRoot.resolve("current-Wjournal"));
    Path declarationFile = temporaryDirectory.resolve(name + "-archive-declaration.json");
    ObjectNode declaration =
        declaration(
            roots(rootId, registeredRoot),
            entries(entry(entryRootId, relativePath, configBytes.length,
                entrySha256 == null ? configSha : entrySha256)));
    Files.write(declarationFile, CANONICAL.encodeCanonical(declaration).copyToByteArray());
    return new Fixture(
        temporaryDirectory,
        actualRoot,
        actualRoot.resolve("owner-journal"),
        actualRoot.resolve("current-Wjournal"),
        configFile,
        declarationFile,
        sha256(Files.readAllBytes(declarationFile)),
        frozenReference(configSha));
  }

  private Fixture ambiguousFixture(String name) throws Exception {
    byte[] configBytes = CONFIG_BYTES.getBytes(StandardCharsets.UTF_8);
    String configSha = sha256(configBytes);
    String relativePath = ownerConfigPath(configSha);
    Path rootA = Files.createDirectory(temporaryDirectory.resolve(name + "-root-a"));
    Path rootB = Files.createDirectory(temporaryDirectory.resolve(name + "-root-b"));
    Path fileA = rootA.resolve(relativePath);
    Path fileB = rootB.resolve(relativePath);
    Files.createDirectories(fileA.getParent());
    Files.createDirectories(fileB.getParent());
    Files.write(fileA, configBytes);
    Files.write(fileB, configBytes);
    Path declarationFile = temporaryDirectory.resolve(name + "-archive-declaration.json");
    ObjectNode declaration =
        declaration(
            roots("neutral-root-a", rootA, "neutral-root-b", rootB),
            entries(
                entry("neutral-root-a", relativePath, configBytes.length, configSha),
                entry("neutral-root-b", relativePath, configBytes.length, configSha)));
    Files.write(declarationFile, CANONICAL.encodeCanonical(declaration).copyToByteArray());
    Files.createDirectory(rootA.resolve("current-Wjournal"));
    return new Fixture(
        temporaryDirectory,
        rootA,
        rootA.resolve("owner-journal"),
        rootA.resolve("current-Wjournal"),
        fileA,
        declarationFile,
        sha256(Files.readAllBytes(declarationFile)),
        frozenReference(configSha));
  }

  private static String ownerConfigPath() throws Exception {
    return ownerConfigPath(configSha256());
  }

  private static String ownerConfigPath(String sha256) {
    return "owner-journal/ontology-configurations/" + sha256 + ".json";
  }

  private static String configSha256() throws Exception {
    return sha256(CONFIG_BYTES.getBytes(StandardCharsets.UTF_8));
  }

  private static ObjectNode declaration(ArrayNode roots, ArrayNode entries) {
    ObjectNode value =
        JSON.createObjectNode().put("schemaVersion", "ontology-semantic-archive-declaration-v1");
    value.put("claim", "ARCHIVE_BYTE_CONSERVATION_ONLY");
    value.set("roots", roots);
    value.set("sourceInventory", JSON.createObjectNode().put("basisKind", "neutral-test"));
    value.set("entries", entries);
    value.putArray("baselineInventories");
    assertThat(fieldNames(value)).isEqualTo(DECLARATION_FIELDS);
    return value;
  }

  private static ArrayNode roots(String rootId, Path root) {
    ArrayNode values = JSON.createArrayNode();
    ObjectNode value =
        values
            .addObject()
            .put("rootId", rootId)
            .put("absolutePath", root.toAbsolutePath().toString());
    assertThat(fieldNames(value)).isEqualTo(ROOT_FIELDS);
    return values;
  }

  private static ArrayNode roots(String firstId, Path first, String secondId, Path second) {
    ArrayNode values = roots(firstId, first);
    ObjectNode value =
        values
            .addObject()
            .put("rootId", secondId)
            .put("absolutePath", second.toAbsolutePath().toString());
    assertThat(fieldNames(value)).isEqualTo(ROOT_FIELDS);
    return values;
  }

  private static ArrayNode entries(ObjectNode... entries) {
    ArrayNode values = JSON.createArrayNode();
    for (ObjectNode entry : entries) values.add(entry);
    return values;
  }

  private static ObjectNode entry(String rootId, String relativePath, int bytes, String sha256) {
    ObjectNode value =
        JSON.createObjectNode()
            .put("rootId", rootId)
            .put("relativePath", relativePath)
            .put("bytes", bytes)
            .put("sha256", sha256);
    value.putArray("kinds").add("NEUTRAL_FIXTURE");
    value.putArray("declaredBy").add("unit-test");
    assertThat(fieldNames(value)).isEqualTo(ENTRY_FIELDS);
    return value;
  }

  private static ArtifactReference frozenReference(String digest) {
    return new ArtifactReference(
        ArtifactId.parse(FROZEN_PREFIX + digest), Sha256Digest.parse(digest));
  }

  private static void assertRejectedWithoutWriting(
      Method locator, Fixture fixture, ArtifactReference reference, String declarationSha256)
      throws Exception {
    Map<String, String> before = tree(fixture.workspace());
    assertThatThrownBy(
            () ->
                invokeLocator(
                    locator, fixture.declarationFile(), declarationSha256, reference))
        .isInstanceOf(RuntimeException.class);
    assertThat(tree(fixture.workspace())).isEqualTo(before);
  }

  private static Method locator() throws Exception {
    Class<?> runtime = Class.forName(RUNTIME);
    Method method =
        runtime.getDeclaredMethod(
            "locateRegisteredFrozenJournal",
            Path.class,
            String.class,
            ArtifactReference.class);
    assertThat(Modifier.isPrivate(method.getModifiers())).isTrue();
    assertThat(Modifier.isStatic(method.getModifiers())).isTrue();
    assertThat(method.getReturnType()).isEqualTo(Path.class);
    method.setAccessible(true);
    return method;
  }

  private static Path invokeLocator(
      Method locator, Path declaration, String declarationSha256, ArtifactReference reference)
      throws Exception {
    try {
      return (Path) locator.invoke(null, declaration, declarationSha256, reference);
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
                  OntologyRegisteredFrozenJournalLocatorTest::pathState,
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

  private record Fixture(
      Path workspace,
      Path root,
      Path ownerJournal,
      Path currentWorkingJournal,
      Path configFile,
      Path declarationFile,
      String declarationSha256,
      ArtifactReference reference) {}
}
