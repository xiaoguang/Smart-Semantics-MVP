package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.*;
import com.fasterxml.jackson.databind.node.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.analysis.knowledge.*;

/** Old bytes and contract, bounded reading; no model or customer execution. */
class OntologyLegacyLocalReadMemoryTest {
  @TempDir Path temporaryDirectory;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final String TYPE = "FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST";
  private static final String SCHEMA = "ontology-use-task-manifest-v2";
  private static final CanonicalArtifactPolicy POLICY = new CanonicalArtifactPolicy(
      new ArtifactPolicyKey(TYPE, SCHEMA), "flow-interpretation-ontology-task-manifest",
      CanonicalMediaType.APPLICATION_JSON, CanonicalEnvelopeKind.STANDALONE_JSON,
      false, PublicContentExposure.PATH_FREE_COMPLETE_UTF8);

  @Test void legacyBytesAndIdentityRemainExactlyTheOriginalWriterResult() throws Exception {
    var fixture = fixture(3, "literal \u4e2d\ud83d\ude42\n");
    ObjectNode oracle = OntologyPublicationSupport.standaloneEnvelope(POLICY, TYPE, SCHEMA, fixture.content());
    assertThat(JSON.encodeCanonical(oracle)).isEqualTo(fixture.payload().canonicalUtf8());
    var reopened = read(fixture.payload());
    assertThat(reopened.canonicalSha256()).isEqualTo(fixture.manifest().canonicalSha256());
    assertThat(reopened.toJson()).isEqualTo(fixture.manifest().toJson());
    validate(fixture.payload());
  }

  @Test void legacyReaderRejectsWrongHeaderLogicalHashAndHiddenExtraFields() throws Exception {
    var fixture = fixture(2, "source");
    for (String field : List.of("nativeManifestSha256", "unapproved")) {
      ObjectNode content = fixture.content().deepCopy();
      content.put(field, "0".repeat(64));
      var payload = payload(content);
      assertThatThrownBy(() -> read(payload)).isInstanceOf(IllegalArgumentException.class);
    }
    String text = new String(fixture.payload().canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
    for (String bad : List.of(" " + text, text + "\n",
        "{\"schemaVersion\":\"" + SCHEMA + "\"," + text.substring(1))) {
      var changed = withBytes(fixture.payload(), bad.getBytes(StandardCharsets.UTF_8));
      assertThatThrownBy(() -> read(changed)).isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> validate(changed)).isInstanceOf(ArtifactStoreException.class);
    }
  }

  @Test void canonicalStoreReadsOldCarrierWithinBoundedHeap() throws Exception { child("core"); }
  @Test void typedReaderReadsOldCarrierWithinBoundedHeap() throws Exception { child("reader"); }

  @Test void canonicalWrongIdentityKeepsLegacyInvalidInstallClassification() throws Exception {
    var fixture = fixture(1, "source");
    var document = JSON.parseStrictJson(fixture.payload().canonicalUtf8());
    List<com.fasterxml.jackson.databind.JsonNode> wrong = new ArrayList<>(List.of(N.arrayNode(), N.nullNode()));
    for (String field : List.of("artifactId", "artifactType", "schemaVersion")) {
      var changed = (ObjectNode) document.deepCopy();
      changed.put(field, 7);
      wrong.add(changed);
    }
    for (var value : wrong) {
      var payload = withBytes(fixture.payload(), JSON.encodeCanonical(value).copyToByteArray());
      assertThatThrownBy(() -> validate(payload)).isInstanceOfSatisfying(ArtifactStoreException.class,
          failure -> assertThat(failure.code()).isEqualTo("MODULE_INSTALL_REQUEST_INVALID"));
    }
  }

  private void child(String operation) throws Exception {
    var fixture = fixture(512, "source literal \u4e2d\ud83d\ude42\n".repeat(3072));
    var path = temporaryDirectory.resolve(operation + ".json");
    Files.write(path, fixture.payload().canonicalUtf8().copyToByteArray());
    String cp = System.getProperty("surefire.test.class.path"); assertThat(cp).isNotBlank();
    var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
        "-Xmx96m", "-cp", cp, MemoryChild.class.getName(), operation, path.toString(),
        fixture.payload().artifactId().value(), fixture.manifest().canonicalSha256()).redirectErrorStream(true).start();
    boolean ended = process.waitFor(90, TimeUnit.SECONDS);
    if (!ended) { process.destroyForcibly(); process.waitFor(5, TimeUnit.SECONDS); }
    String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    assertThat(ended).as(output).isTrue();
    assertThat(process.exitValue()).as(output).isZero();
    assertThat(output).contains("LEGACY_READ_OK " + operation);
  }

  public static final class MemoryChild {
    public static void main(String[] args) throws Exception {
      var payload = new CanonicalModulePayload("ontology-task-manifest.json", TYPE, SCHEMA,
          ArtifactId.parse(args[2]), CanonicalMediaType.APPLICATION_JSON,
          ImmutableBytes.copyOf(Files.readAllBytes(Path.of(args[1]))));
      if (payload.canonicalUtf8().size() < 30_000_000) throw new AssertionError("Fixture too small");
      System.out.println("LEGACY_READ_START " + args[0]);
      if ("core".equals(args[0])) validate(payload);
      else {
        var reopened = read(payload);
        if (!reopened.canonicalSha256().equals(args[3])
            || reopened.tasks().size() != 512) throw new AssertionError("Old value changed");
      }
      System.out.println("LEGACY_READ_OK " + args[0] + " bytes=" + payload.canonicalUtf8().size());
    }
  }

  private record Fixture(UseTaskManifest manifest, ObjectNode content, CanonicalModulePayload payload) {}
  private static Fixture fixture(int count, String body) {
    List<UseTaskManifest.Task> tasks = new ArrayList<>();
    String source = "neutral-legacy-source";
    for (int index = 0; index < count; index++) {
      List<String> entries = List.of("entry-" + index), uses = List.of("use-" + index);
      ObjectNode recipe = N.objectNode().put("kindVariant", "LOCAL").put("index", index);
      recipe.putObject("sourceSet").putArray("bodies").addObject()
          .put("bodyRef", "shared-source").put("language", "JAVA").put("text", body);
      String ref = UseTaskManifest.taskRefFor(source, OntologyUseKind.LOCAL, entries, uses, recipe);
      tasks.add(new UseTaskManifest.Task(ref, OntologyUseKind.LOCAL, entries, uses, List.of(), recipe));
    }
    var manifest = new UseTaskManifest(source, "a".repeat(64), "b".repeat(64), tasks, Map.of(), Map.of());
    ObjectNode content = N.objectNode().put("schemaVersion", SCHEMA).put("nativeManifestSha256", manifest.canonicalSha256());
    content.set("nativeManifestV1", manifest.toJson());
    return new Fixture(manifest, content, payload(content));
  }
  private static CanonicalModulePayload payload(ObjectNode content) {
    CanonicalModuleArtifactStore store = (CanonicalModuleArtifactStore) Proxy.newProxyInstance(
        OntologyLegacyLocalReadMemoryTest.class.getClassLoader(), new Class<?>[] {CanonicalModuleArtifactStore.class},
        (proxy, method, args) -> POLICY);
    return OntologyPublicationSupport.standalonePayload(store, "ontology-task-manifest.json", TYPE, SCHEMA, content);
  }
  private static CanonicalModulePayload withBytes(CanonicalModulePayload payload, byte[] bytes) {
    return new CanonicalModulePayload(payload.fileName(), payload.artifactType(), payload.schemaVersion(),
        payload.artifactId(), payload.mediaType(), ImmutableBytes.copyOf(bytes));
  }
  private static UseTaskManifest read(CanonicalModulePayload payload) throws Exception {
    MessageDigest digest = MessageDigest.getInstance("SHA-256");
    try (InputStream input = payload.canonicalUtf8().openStream()) {
      byte[] block = new byte[16 * 1024]; int count;
      while ((count = input.read(block)) != -1) digest.update(block, 0, count);
    }
    var verified = new VerifiedCanonicalPayload(new ArtifactDescriptor(payload.fileName(), TYPE, SCHEMA,
        payload.artifactId(), payload.mediaType(), payload.canonicalUtf8().size(),
        Sha256Digest.parse(HexFormat.of().formatHex(digest.digest()))), payload.canonicalUtf8());
    var method = OntologyPublicationSupport.class.getDeclaredMethod("scopedUseManifest", VerifiedCanonicalPayload.class);
    method.setAccessible(true);
    try { return (UseTaskManifest) method.invoke(null, verified); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception cause) throw cause;
      if (failure.getCause() instanceof Error cause) throw cause;
      throw new AssertionError(failure.getCause());
    }
  }
  private static void validate(CanonicalModulePayload payload) throws Exception {
    var engineType = Class.forName("org.sourceanalysis.app.artifact.AtomicCanonicalPublicationEngine");
    var constructor = engineType.getDeclaredConstructors()[0];
    constructor.setAccessible(true);
    var engine = constructor.newInstance(null, JSON, OntologyUsePublicationContract.policies(JSON),
        new ArtifactStoreLimits(8, 100_000_000, 200_000_000, 16));
    var method = engineType.getDeclaredMethod("validateStandaloneJsonPayload",
        CanonicalModulePayload.class, CanonicalArtifactPolicy.class); method.setAccessible(true);
    try { method.invoke(engine, payload, POLICY); }
    catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof Exception cause) throw cause;
      if (failure.getCause() instanceof Error cause) throw cause;
      throw new AssertionError(failure.getCause());
    }
  }
}
