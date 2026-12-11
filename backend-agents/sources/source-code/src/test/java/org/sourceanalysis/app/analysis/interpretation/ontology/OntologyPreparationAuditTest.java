package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** The audit must authenticate the complete old value without restoring its global JSON tree. */
class OntologyPreparationAuditTest {
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
  private static final String RUNTIME = "org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime";
  @TempDir Path directory;

  @Test
  void streamedManifestReconstructionMatchesTheCompleteLegacyFrozenBytes() throws Exception {
    var source = OntologyUseTestFixture.p03();
    var manifest = OntologyUseTaskPlannerTest.planForTests(source);
    ObjectNode complete = JSON.objectNode().put("schemaVersion", "transport-fixture");
    complete.putObject("kept").put("amount", 2).put("text", "界\r\n\"line\"");
    complete.putObject("useExecution").set("useManifest", manifest.toJson());
    ObjectNode header = complete.deepCopy();
    ((ObjectNode) header.get("useExecution")).set("useManifest", JSON.objectNode());
    var expected = sha(CODEC.encodeCanonical(complete));
    assertThat(hash(header, manifest)).isEqualTo(expected);
    var before = CODEC.encodeCanonical(header);
    assertThat(hash(header, manifest)).isEqualTo(expected);
    assertThat(CODEC.encodeCanonical(header)).isEqualTo(before);
    header.withObject("/kept").put("amount", 3);
    assertThat(hash(header, manifest)).isNotEqualTo(expected);
  }

  @Test
  void headerReadVerifiesAllBytesAndRetainsNoManifestTree() throws Exception {
    ObjectNode full = JSON.objectNode().put("schemaVersion", "transport-fixture");
    full.putObject("useExecution").putObject("useManifest")
        .putArray("tasks").addObject().put("large", "界".repeat(100_000));
    full.putObject("sourceBasis").put("identity", "kept-source");
    ImmutableBytes bytes = CODEC.encodeCanonical(full);
    String sha = sha(bytes);
    Path journal = directory.toRealPath();
    Path configs = Files.createDirectories(journal.resolve("ontology-configurations"));
    Files.write(configs.resolve(sha + ".json"), bytes.copyToByteArray());
    ObjectNode header = read(journal, reference(sha));
    assertThat(header.path("sourceBasis")).isEqualTo(full.path("sourceBasis"));
    assertThat(header.path("useExecution").path("useManifest").isObject()).isTrue();
    assertThat(header.path("useExecution").path("useManifest").isEmpty()).isTrue();
    assertThat(CODEC.encodeCanonical(header).size()).isLessThan(1024);
    Files.writeString(configs.resolve(sha + ".json"), "{}");
    assertThatThrownBy(() -> read(journal, reference(sha)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void duplicateKeysInsideSkippedManifestCannotPassHeaderAuthentication() throws Exception {
    String raw = "{\"schemaVersion\":\"transport-fixture\",\"useExecution\":{"
        + "\"useManifest\":{\"hidden\":1,\"hidden\":2}}}";
    var bytes = ImmutableBytes.copyOf(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    String sha = sha(bytes);
    Path journal = directory.toRealPath();
    Files.createDirectories(journal.resolve("ontology-configurations"));
    Files.write(journal.resolve("ontology-configurations").resolve(sha + ".json"),
        bytes.copyToByteArray());
    assertThatThrownBy(() -> read(journal, reference(sha)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void aDifferentManifestCannotAuthorizeBoundedPrerequisitePolicyReading() throws Exception {
    var manifest = OntologyUseTaskPlannerTest.planForTests(OntologyUseTestFixture.p03());
    ObjectNode full = JSON.objectNode().put("schemaVersion", "transport-fixture");
    full.putObject("useExecution").putObject("useManifest").put("foreign", "manifest");
    var bytes = CODEC.encodeCanonical(full);
    String digest = sha(bytes);
    Path journal = directory.toRealPath();
    Files.createDirectories(journal.resolve("ontology-configurations"));
    Files.write(journal.resolve("ontology-configurations").resolve(digest + ".json"), bytes.copyToByteArray());
    assertThatThrownBy(() -> invoke("authenticatePreparationFrozen", new Class<?>[] {
        Path.class, ArtifactReference.class, UseTaskManifest.class}, journal, reference(digest), manifest))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("ONTOLOGY_PREPARATION_FROZEN_IDENTITY_NOT_REPRODUCED");
  }

  @Test
  void missingSourceAndUnknownExceptionRemainDifferentWithoutAnyStoreSideEffect() throws Exception {
    var fixture = OntologyUseTestFixture.p03();
    var manifest = OntologyUseTaskPlannerTest.planForTests(fixture);
    var task = manifest.tasks().get(0);
    ObjectNode correctSibling = JSON.objectNode().put("disposition", "READY_MISSING_OUTCOME");
    var originalSibling = CODEC.encodeCanonical(correctSibling);
    ObjectNode missing = JSON.objectNode();
    classify(missing, new IllegalArgumentException("MISSING_REQUIRED_SOURCE: neutral missing body"), task, manifest, fixture.materials());
    assertThat(missing.path("disposition").asText()).isEqualTo("BLOCKED_SOURCE_OR_DEPENDENCY");
    assertThat(missing.path("code").asText()).isEqualTo("MISSING_REQUIRED_SOURCE");
    ObjectNode unknown = JSON.objectNode();
    classify(unknown, new IllegalStateException("neutral unexpected private cause"), task, manifest, fixture.materials());
    assertThat(unknown.path("disposition").asText()).isEqualTo("ERROR");
    assertThat(unknown.path("code").asText()).isEqualTo("ERROR");
    assertThat(unknown.path("privateCause").asText()).contains("neutral unexpected private cause");
    assertThat(CODEC.encodeCanonical(correctSibling)).isEqualTo(originalSibling);
    try (var files = Files.list(directory)) { assertThat(files.count()).isZero(); }
  }

  private static void classify(ObjectNode row, RuntimeException failure, UseTaskManifest.Task task,
      UseTaskManifest manifest, OntologyUseMaterials materials) throws Exception {
    try {
      var method = Class.forName("org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor")
          .getDeclaredMethod("inspectPreparationFailure", ObjectNode.class, RuntimeException.class,
              UseTaskManifest.Task.class, UseTaskManifest.class, OntologyUseMaterials.class);
      method.setAccessible(true); method.invoke(null, row, failure, task, manifest, materials);
    } catch (InvocationTargetException wrapped) {
      if (wrapped.getCause() instanceof Exception cause) throw cause;
      throw new AssertionError(wrapped.getCause());
    }
  }

  @Test
  void boundedFormatRoutingIsNotFullAuthenticationAndCannotFollowASymlink() throws Exception {
    Path journal = directory.toRealPath();
    Path configs = Files.createDirectories(journal.resolve("ontology-configurations"));
    String claimed = "a".repeat(64);
    Path input = configs.resolve(claimed + ".json");
    Files.writeString(input, "{\"schemaVersion\":\"model-job-execution-config-v38\",\"useExecution\":{\"useManifest\":{}}}");
    assertThat(invoke("usesBoundedSavedCatalogConfiguration", new Class<?>[] {Path.class, ArtifactReference.class},
        journal, reference(claimed))).isEqualTo(true);
    assertThatThrownBy(() -> read(journal, reference(claimed))).isInstanceOf(IllegalArgumentException.class);
    Path actual = directory.resolve("other.json"); Files.move(input, actual); Files.createSymbolicLink(input, actual);
    assertThatThrownBy(() -> invoke("usesBoundedSavedCatalogConfiguration",
        new Class<?>[] {Path.class, ArtifactReference.class}, journal, reference(claimed)))
        .isInstanceOf(IllegalArgumentException.class);
    Files.delete(input); Files.createDirectory(input);
    assertThatThrownBy(() -> invoke("usesBoundedSavedCatalogConfiguration",
        new Class<?>[] {Path.class, ArtifactReference.class}, journal, reference(claimed)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void currentReadinessSealedCohortKeepsHistoricalArithmeticButHasNoDispatchBalance() throws Exception {
    ObjectNode budget = continuationBudget(800, 789);
    ImmutableBytes original = CODEC.encodeCanonical(budget);
    ObjectNode current = currentBudget(budget, true);
    assertThat(current.path("historicalArithmeticRemainingStarts").asInt()).isEqualTo(11);
    assertThat(current.path("frozenCohortSealPresent").asBoolean()).isTrue();
    assertEffectiveBudget(current, 0);
    assertThat(CODEC.encodeCanonical(current.path("originalBudgetSnapshot")))
        .isEqualTo(CODEC.encodeCanonical(budget.path("originalBudgetSnapshot")));
    assertThat(CODEC.encodeCanonical(budget)).isEqualTo(original);
  }

  @Test
  void currentReadinessUnsealedCohortReportsOnlyItsOwnRemainingBalance() throws Exception {
    ObjectNode current = currentBudget(continuationBudget(800, 789), false);
    assertThat(current.path("historicalArithmeticRemainingStarts").asInt()).isEqualTo(11);
    assertThat(current.path("frozenCohortSealPresent").asBoolean()).isFalse();
    assertEffectiveBudget(current, 11);
  }

  @Test
  void currentReadinessExhaustedCohortNeverBecomesANewAllowance() throws Exception {
    ObjectNode current = currentBudget(continuationBudget(2, 2), false);
    assertThat(current.path("historicalArithmeticRemainingStarts").asInt()).isZero();
    assertEffectiveBudget(current, 0);
  }

  private static void assertEffectiveBudget(ObjectNode value, int expected) {
    assertThat(value.path("currentDispatchRemainingStarts").asInt(-1)).isEqualTo(expected);
    assertThat(value.path("remainingSharedStarts").asInt(-1)).isEqualTo(expected);
    assertThat(value.path("maximumFutureStartsUnderCurrentSharedBalance").asInt(-1)).isEqualTo(expected);
    assertThat(value.path("correctionPool").path("sharedUpperBoundIncludingEveryRole").asInt(-1))
        .isEqualTo(expected);
    assertThat(value.path("executionAuthorizedStarts").asInt(-1)).isZero();
    assertThat(value.path("newReservations").asInt(-1)).isZero();
  }

  private static ObjectNode continuationBudget(int maxStarts, int reservedStarts) {
    int remaining = Math.max(0, maxStarts - reservedStarts);
    ObjectNode budget = JSON.objectNode().put("executionAuthorizedStarts", 0).put("newReservations", 0)
        .put("remainingSharedStarts", remaining)
        .put("maximumFutureStartsUnderCurrentSharedBalance", remaining);
    budget.putObject("originalBudgetSnapshot").put("maxStarts", maxStarts)
        .put("reservedStarts", reservedStarts).put("fixture", "unchanged-old-ledger");
    budget.putObject("correctionPool").put("sharedUpperBoundIncludingEveryRole", remaining);
    return budget;
  }

  private static ObjectNode currentBudget(ObjectNode budget, boolean sealed) throws Exception {
    try {
      var method = Class.forName("org.sourceanalysis.app.runtime.PersistedOntologyRunExecutor")
          .getDeclaredMethod("adjustCurrentReadinessBudget", ObjectNode.class, boolean.class);
      method.setAccessible(true);
      return (ObjectNode) method.invoke(null, budget, sealed);
    } catch (InvocationTargetException wrapped) {
      if (wrapped.getCause() instanceof Exception cause) throw cause;
      throw new AssertionError(wrapped.getCause());
    }
  }

  private static String hash(ObjectNode header, UseTaskManifest manifest) throws Exception {
    return (String) invoke("preparationFrozenSha256", new Class<?>[] {ObjectNode.class,
        UseTaskManifest.class}, header, manifest);
  }

  private static ObjectNode read(Path journal, ArtifactReference reference) throws Exception {
    return (ObjectNode) invoke("readPreparationFrozenHeader", new Class<?>[] {Path.class,
        ArtifactReference.class}, journal, reference);
  }

  private static Object invoke(String method, Class<?>[] types, Object... arguments) throws Exception {
    try {
      var m = Class.forName(RUNTIME).getDeclaredMethod(method, types);
      m.setAccessible(true);
      return m.invoke(null, arguments);
    } catch (NoSuchMethodException missing) {
      throw new AssertionError("Bounded preparation authentication is unavailable", missing);
    } catch (InvocationTargetException e) {
      if (e.getCause() instanceof Exception failure) throw failure;
      if (e.getCause() instanceof Error failure) throw failure;
      throw new AssertionError(e.getCause());
    }
  }

  private static ArtifactReference reference(String digest) {
    return new ArtifactReference(ArtifactId.parse("model-job-execution-config:" + digest),
        Sha256Digest.parse(digest));
  }

  private static String sha(ImmutableBytes value) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
        .digest(value.copyToByteArray()));
  }
}
