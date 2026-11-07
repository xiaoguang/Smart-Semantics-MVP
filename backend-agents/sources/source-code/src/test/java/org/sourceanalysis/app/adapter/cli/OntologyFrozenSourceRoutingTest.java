package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Metadata identity and streaming checks, not complete frozen-contract/source authorization. */
class OntologyFrozenSourceRoutingTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String PREFIX = "model-job-execution-config:";
  private static final ArtifactReference REGISTRY =
      new ArtifactReference(
          ArtifactId.parse("artifact-policy-registry:" + "a".repeat(64)),
          Sha256Digest.parse("b".repeat(64)));
  @TempDir Path temporaryDirectory;
  private int fixtureNumber;

  @Test
  void streamsLargeUnselectedTreesAndReturnsOnlySmallDefensiveMetadata() throws Exception {
    Path journal = newJournal();
    Path temporary = journal.resolve("unaddressed.json");
    ObjectNode selected = fixture();
    try (JsonGenerator g = JSON.getFactory().createGenerator(Files.newOutputStream(temporary))) {
      g.writeStartObject();
      g.writeStringField("schemaVersion", "model-job-execution-config-v29");
      g.writeObjectFieldStart("normalizedConfig");
      g.writeFieldName("unselectedConfig");
      largeTree(g);
      g.writeObjectFieldStart("policies");
      g.writeStringField("output", registryFile().toString());
      g.writeObjectFieldStart("unknownPolicy");
      g.writeNumberField("untouched", 7);
      g.writeEndObject();
      g.writeEndObject();
      g.writeEndObject();
      g.writeObjectField("outputControls", selected.path("outputControls"));
      g.writeObjectField("sourceBasis", selected.path("sourceBasis"));
      g.writeFieldName("manifest");
      largeTree(g);
      g.writeObjectFieldStart("useExecution");
      g.writeArrayFieldStart("unselected");
      g.writeNumber(1);
      g.writeEndArray();
      g.writeEndObject();
      g.writeEndObject();
    }
    ArtifactReference ref = reference(digest(temporary));
    Path file = frozenFile(journal, ref);
    Files.move(temporary, file);

    OntologyFrozenSourceRouting.Metadata result = OntologyFrozenSourceRouting.read(journal, ref);
    assertThat(result.schemaVersion()).isEqualTo("model-job-execution-config-v29");
    assertThat(result.outputRegistryFile()).isEqualTo(registryFile());
    assertThat(result.outputRegistryRef()).isEqualTo(REGISTRY);
    assertThat(result.sourceBasis()).isEqualTo(selected.path("sourceBasis"));
    assertThat(result.verifiedBytes()).isEqualTo(Files.size(file)).isGreaterThan(4_000_000);
    assertThat(result.selectedMetadataBytes()).isBetween(1L, 4_096L);
    assertThat(result.skippedTrees()).isEqualTo(4);
    result.sourceBasis().put("kind", "mutated-by-caller");
    assertThat(result.sourceBasis().path("kind").asText()).isEqualTo("PREPARED_V1");
    assertThat(Files.exists(registryFile())).isFalse();
    assertThat(digest(file)).isEqualTo(ref.sha256().value());
  }

  @Test
  void rejectsWrongWholeShaTrailingTokensAndDuplicatesOrMalformedSkippedBodies() throws Exception {
    ObjectNode base = fixture();
    Fixture drift = save(base.toString());
    assertThat(OntologyFrozenSourceRouting.read(drift.journal(), drift.reference())).isNotNull();
    String changedManifest = base.toString().replace("\"ignored\":1", "\"ignored\":2");
    Files.writeString(drift.file(), changedManifest, StandardCharsets.UTF_8);
    assertThatThrownBy(() -> OntologyFrozenSourceRouting.read(drift.journal(), drift.reference()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("SHA_MISMATCH");
    assertRejected(save(base + " {}"));
    assertRejected(save(base.toString().replace("\"ignored\":1", "\"ignored\":1,\"ignored\":2")));
    assertRejected(save(base.toString().replace("\"ignored\":1", "\"ignored\":[1,]")));
    assertRejected(
        save(
            base.toString()
                .replace(
                    "\"kind\":\"PREPARED_V1\"", "\"kind\":\"PREPARED_V1\",\"kind\":\"LEGACY\"")));
    ArtifactReference wrongId =
        new ArtifactReference(
            ArtifactId.parse("other-config:" + drift.reference().sha256().value()),
            drift.reference().sha256());
    assertThatThrownBy(() -> OntologyFrozenSourceRouting.read(drift.journal(), wrongId))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsSymbolicLinksAtTheFileDirectoryOrJournal() throws Exception {
    Fixture linkedFile = save(fixture().toString());
    Path actual = linkedFile.journal().resolve("actual.json");
    Files.move(linkedFile.file(), actual);
    Files.createSymbolicLink(linkedFile.file(), actual);
    assertRejected(linkedFile);

    Fixture linkedDirectory = save(fixture().toString());
    Path actualDirectory = linkedDirectory.journal().resolve("actual-configurations");
    Path expectedDirectory = linkedDirectory.file().getParent();
    Files.move(expectedDirectory, actualDirectory);
    Files.createSymbolicLink(expectedDirectory, actualDirectory);
    assertRejected(linkedDirectory);

    Fixture linkedJournal = save(fixture().toString());
    Path alias = temporaryDirectory.toRealPath().resolve("journal-alias");
    Files.createSymbolicLink(alias, linkedJournal.journal());
    assertThatThrownBy(() -> OntologyFrozenSourceRouting.read(alias, linkedJournal.reference()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void rejectsMissingOrWrongSelectedMetadataUnknownSchemasAndExplicitlyOversizedMetadata()
      throws Exception {
    for (String schema : new String[] {"v6", "v8", "v28", "v29"}) {
      Fixture valid =
          save(fixture().put("schemaVersion", "model-job-execution-config-" + schema).toString());
      assertThat(OntologyFrozenSourceRouting.read(valid.journal(), valid.reference())).isNotNull();
    }
    for (String missing :
        new String[] {"schemaVersion", "normalizedConfig", "outputControls", "sourceBasis"}) {
      ObjectNode invalid = fixture();
      invalid.remove(missing);
      assertRejected(save(invalid.toString()));
    }
    assertRejected(
        save(fixture().put("schemaVersion", "model-job-execution-config-v7").toString()));
    assertRejected(
        save(fixture().put("schemaVersion", "model-job-execution-config-v30").toString()));
    ObjectNode relative = fixture();
    ((ObjectNode) relative.path("normalizedConfig").path("policies"))
        .put("output", "relative.json");
    assertRejected(save(relative.toString()));
    ObjectNode wrongOutputType = fixture();
    ((ObjectNode) wrongOutputType.path("normalizedConfig").path("policies")).put("output", false);
    assertRejected(save(wrongOutputType.toString()));
    ObjectNode wrongRegistry = fixture();
    ((ObjectNode) wrongRegistry.path("outputControls").path("artifactPolicyRegistryRef"))
        .put("artifactId", "other-registry:" + "a".repeat(64));
    assertRejected(save(wrongRegistry.toString()));
    ObjectNode wrongBasis = fixture();
    wrongBasis.putArray("sourceBasis");
    assertRejected(save(wrongBasis.toString()));
    ObjectNode largeBasis = fixture();
    ((ObjectNode) largeBasis.path("sourceBasis")).put("oversized", "x".repeat(1_048_577));
    Fixture oversized = save(largeBasis.toString());
    assertThatThrownBy(
            () -> OntologyFrozenSourceRouting.read(oversized.journal(), oversized.reference()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("METADATA_LIMIT");
  }

  @Test
  void selectsTheOriginalScopedReadingBudgetWithoutOpeningItsJournalOrRebuildingAManifest()
      throws Exception {
    ObjectNode wire = scopedFixture();
    Fixture saved = save(wire.toString());
    var result = OntologyFrozenSourceRouting.read(saved.journal(), saved.reference());
    Object selected = scopedReading(result).orElseThrow();
    assertThat(value(selected, "originalJournalDirectory"))
        .isEqualTo(wire.at("/normalizedConfig/paths/journalDirectory").asText());
    assertThat((ObjectNode) value(selected, "budget")).isEqualTo(wire.at("/orchestration/budget"));
    assertThat(
            (com.fasterxml.jackson.databind.node.ArrayNode) value(selected, "scopeReceiptEntryIds"))
        .isEqualTo(wire.at("/orchestration/scope/receipt/entryIds"));
    ((ObjectNode) value(selected, "budget")).put("maxStarts", 1);
    ((com.fasterxml.jackson.databind.node.ArrayNode) value(selected, "scopeReceiptEntryIds"))
        .removeAll();
    assertThat(((ObjectNode) value(selected, "budget")).path("maxStarts").asInt()).isEqualTo(495);
    assertThat(
            ((com.fasterxml.jackson.databind.node.ArrayNode)
                    value(selected, "scopeReceiptEntryIds"))
                .size())
        .isEqualTo(2);
    assertThat(result.verifiedBytes()).isEqualTo(Files.size(saved.file()));
    assertThat(result.selectedMetadataBytes()).isBetween(1L, 4_096L);
    assertThat(Files.exists(Path.of((String) value(selected, "originalJournalDirectory"))))
        .isFalse();

    Fixture legacy = save(fixture().putNull("orchestration").toString());
    assertThat(
            scopedReading(OntologyFrozenSourceRouting.read(legacy.journal(), legacy.reference())))
        .isEmpty();
  }

  @Test
  void rejectsIncompleteWrongTypedOrOversizedScopedBudgetMetadata() throws Exception {
    for (Consumer<ObjectNode> mutation :
        List.<Consumer<ObjectNode>>of(
            root -> ((ObjectNode) root.at("/orchestration/budget")).remove("quotaScope"),
            root -> ((ObjectNode) root.at("/orchestration/budget")).put("unexpectedLimit", 1),
            root -> ((ObjectNode) root.at("/orchestration/budget")).put("maxStarts", "495"),
            root -> ((ObjectNode) root.at("/orchestration/budget")).put("cohortId", "wrong"),
            root ->
                ((ObjectNode) root.at("/orchestration/budget"))
                    .putArray("completeGeneratedEntryIds")
                    .add(7),
            root ->
                ((ObjectNode) root.at("/orchestration/scope/receipt"))
                    .putArray("entryIds")
                    .add(false),
            root -> ((ObjectNode) root.at("/normalizedConfig/paths")).remove("journalDirectory"),
            root -> ((ObjectNode) root.at("/orchestration/scope/receipt")).remove("entryIds"),
            root -> ((ObjectNode) root.path("orchestration")).remove("budget"),
            root -> ((ObjectNode) root.path("orchestration")).putArray("budget"))) {
      ObjectNode invalid = scopedFixture();
      mutation.accept(invalid);
      assertRejected(save(invalid.toString()));
    }
    String duplicated =
        scopedFixture()
            .toString()
            .replace("\"maxStarts\":495", "\"maxStarts\":495,\"maxStarts\":495");
    assertRejected(save(duplicated));
    ObjectNode oversized = scopedFixture();
    ((ObjectNode) oversized.at("/orchestration/budget")).put("quotaScope", "x".repeat(1_048_577));
    Fixture saved = save(oversized.toString());
    assertThatThrownBy(() -> OntologyFrozenSourceRouting.read(saved.journal(), saved.reference()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("METADATA_LIMIT");
  }

  @Test
  void capturesClosedV30ProjectionMetadataWithCanonicalExecutionBindingDigest() throws Exception {
    ObjectNode wire = v30ProjectionFixture();
    Fixture saved = saveCanonical(wire);

    OntologyFrozenSourceRouting.Metadata result =
        OntologyFrozenSourceRouting.read(saved.journal(), saved.reference());
    assertThat(result.schemaVersion()).isEqualTo("model-job-execution-config-v30");
    var projection = result.projection().orElseThrow();
    assertThat(projection.rule()).isEqualTo(wire.path("modelEvidenceProjection"));
    assertThat(projection.selectedScope()).isEqualTo(wire.path("selectedScope"));
    assertThat(projection.identity()).isEqualTo(wire.at("/orchestration/identity"));
    assertThat(result.selectedMetadataBytes()).isLessThan(4_096L);

    ObjectNode legacy = fixture().put("schemaVersion", "model-job-execution-config-v12");
    legacy.putObject("useExecution").putArray("largeButUnselected").add("kept out of metadata");
    Fixture savedLegacy = save(legacy.toString());
    assertThat(
            OntologyFrozenSourceRouting.read(savedLegacy.journal(), savedLegacy.reference())
                .projection())
        .isEmpty();
  }

  @Test
  void rejectsV30ProjectionFieldShapeAndBindingDigestDrift() throws Exception {
    List<Consumer<ObjectNode>> mutations =
        List.of(
            root -> ((ObjectNode) root.path("selectedScope")).remove("operation"),
            root -> ((ObjectNode) root.path("selectedScope")).put("unexpected", true),
            root -> ((ObjectNode) root.at("/orchestration/identity")).remove("scopeReceiptSha256"),
            root -> ((ObjectNode) root.at("/orchestration/identity")).put("unexpected", "x"),
            root -> ((ObjectNode) root.at("/useExecution/executionBinding")).remove("launcherSha256"),
            root -> ((ObjectNode) root.at("/useExecution/executionBinding")).put("unexpected", "x"),
            root -> ((ObjectNode) root.at("/useExecution/executionBinding/runtimeIdentity")).remove("model"),
            root -> ((ObjectNode) root.at("/useExecution/executionBinding/runtimeIdentity")).put("unexpected", "x"),
            root -> ((ObjectNode) root.at("/orchestration/identity")).put("executionBindingSha256", "0".repeat(64)));

    for (Consumer<ObjectNode> mutation : mutations) {
      ObjectNode invalid = v30ProjectionFixture();
      mutation.accept(invalid);
      assertRejected(saveCanonical(invalid));
    }
  }

  private ObjectNode scopedFixture() throws Exception {
    ObjectNode root = fixture();
    ((ObjectNode) root.path("normalizedConfig"))
        .putObject("paths")
        .put(
            "journalDirectory",
            temporaryDirectory.toRealPath().resolve("unopened-original-journal").toString());
    ObjectNode orchestration = root.putObject("orchestration");
    ObjectNode budget =
        orchestration
            .putObject("budget")
            .put("maxStarts", 495)
            .put("maxConcurrency", 8)
            .put("quotaScope", "saved-scope")
            .put("cohortId", "c".repeat(64))
            .put("sourceBasisSha256", "d".repeat(64))
            .put("cohortMaxConcurrency", 8);
    budget.putArray("completeGeneratedEntryIds").add("0".repeat(64)).add("1".repeat(64));
    orchestration
        .putObject("scope")
        .putObject("receipt")
        .set("entryIds", budget.path("completeGeneratedEntryIds").deepCopy());
    return root;
  }

  private ObjectNode v30ProjectionFixture() throws Exception {
    ObjectNode root = fixture().put("schemaVersion", "model-job-execution-config-v30");
    root.putObject("profile").put("profileId", "fixture-profile");
    root.putObject("upstreamRefs");
    ObjectNode selectedScope = root.putObject("selectedScope");
    selectedScope.put("operation", "SINGLE");
    selectedScope.putArray("taskRefs").add("task-one");
    root.putObject("manifest").put("fixture", true);
    root.putObject("modelSettings").put("fixture", true);
    ObjectNode executionBinding = root.putObject("useExecution").putObject("executionBinding");
    executionBinding.put("providerBindingKey", "fixture-provider");
    executionBinding.put("quotaScope", "fixture-quota");
    ObjectNode runtimeIdentity = executionBinding.putObject("runtimeIdentity");
    runtimeIdentity.put("upstreamProvider", "codex_subscription");
    runtimeIdentity.put("model", "fixture-model");
    runtimeIdentity.put("reasoningEffort", "xhigh");
    runtimeIdentity.put("sandbox", "read-only");
    executionBinding.put("launcherSha256", "e".repeat(64));
    executionBinding.put("serviceTier", "default");
    root.putNull("refinementExecution");
    ObjectNode orchestration = root.putObject("orchestration");
    ObjectNode identity = orchestration.putObject("identity");
    identity.put("sourceKey", "a".repeat(64));
    identity.put("materialFingerprint", "b".repeat(64));
    identity.put("useManifestSha256", "c".repeat(64));
    identity.put("scopeReceiptSha256", "d".repeat(64));
    identity.put(
        "executionBindingSha256",
        OntologyPublicationSupport.sha256Hex(
            CANONICAL.encodeCanonical(executionBinding).copyToByteArray()));
    root.putObject("modelEvidenceProjection")
        .put("ruleVersion", "ontology-model-evidence-projection-v1");
    return root;
  }

  private static Optional<?> scopedReading(Object result) throws Exception {
    return (Optional<?>) value(result, "scopedReading");
  }

  private static Object value(Object result, String name) throws Exception {
    Method method = result.getClass().getDeclaredMethod(name);
    method.setAccessible(true);
    return method.invoke(result);
  }

  private ObjectNode fixture() throws Exception {
    ObjectNode root = JSON.createObjectNode().put("schemaVersion", "model-job-execution-config-v8");
    ObjectNode config = root.putObject("normalizedConfig");
    config.putObject("policies").put("output", registryFile().toString());
    ObjectNode registry = root.putObject("outputControls").putObject("artifactPolicyRegistryRef");
    registry
        .put("artifactId", REGISTRY.artifactId().value())
        .put("sha256", REGISTRY.sha256().value());
    root.putObject("sourceBasis").put("kind", "PREPARED_V1").put("opaque", "not-source-validation");
    root.putObject("manifest").put("ignored", 1);
    return root;
  }

  private Path registryFile() throws Exception {
    return temporaryDirectory.toRealPath().resolve("unopened-registry.json");
  }

  private Path newJournal() throws Exception {
    Path journal =
        Files.createDirectory(temporaryDirectory.resolve("journal-" + fixtureNumber++))
            .toRealPath();
    Files.createDirectory(journal.resolve("ontology-configurations"));
    return journal;
  }

  private Fixture save(String content) throws Exception {
    Path journal = newJournal();
    byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
    ArtifactReference ref =
        reference(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)));
    Path file = frozenFile(journal, ref);
    Files.write(file, bytes);
    return new Fixture(journal, file, ref);
  }

  private Fixture saveCanonical(ObjectNode content) throws Exception {
    return save(
        new String(
            CANONICAL.encodeCanonical(content).copyToByteArray(), StandardCharsets.UTF_8));
  }

  private static ArtifactReference reference(String sha) {
    return new ArtifactReference(ArtifactId.parse(PREFIX + sha), Sha256Digest.parse(sha));
  }

  private static Path frozenFile(Path journal, ArtifactReference ref) {
    return journal.resolve("ontology-configurations").resolve(ref.sha256().value() + ".json");
  }

  private static String digest(Path path) throws Exception {
    MessageDigest sha = MessageDigest.getInstance("SHA-256");
    try (InputStream input = Files.newInputStream(path)) {
      byte[] buffer = new byte[16_384];
      for (int n; (n = input.read(buffer)) != -1; ) sha.update(buffer, 0, n);
    }
    return HexFormat.of().formatHex(sha.digest());
  }

  private static void largeTree(JsonGenerator g) throws Exception {
    g.writeStartArray();
    String value = "x".repeat(512);
    for (int i = 0; i < 4_500; i++) g.writeString(value);
    g.writeEndArray();
  }

  private static void assertRejected(Fixture fixture) {
    assertThatThrownBy(
            () -> OntologyFrozenSourceRouting.read(fixture.journal(), fixture.reference()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private record Fixture(Path journal, Path file, ArtifactReference reference) {}
}
