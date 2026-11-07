package org.sourceanalysis.app.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.*;
import org.sourceanalysis.app.analysis.knowledge.OntologyPublicationSupport;

/** A normalized reviewed projection is never the original model preimage. */
class OntologyScopedLegacyOriginTest {
  private static final JsonNodeFactory N = JsonNodeFactory.instance;
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  @TempDir Path root;

  @Test void originalIsReadFromItsSignedArchiveAndNotReconstructedFromNormalizedValue() throws Exception {
    var f = fixture(); ObjectNode result = read(f.origin, f.archive);
    assertThat(result.path("originalRawRecord")).isEqualTo(f.original);
    assertThat(result.path("originalRawRecord")).isNotEqualTo(f.origin.path("rawRecord"));
    assertThat(result.path("rawOriginAuthenticated").asBoolean()).isTrue();
    assertThat(result.path("rawRecord")).isEqualTo(f.origin.path("rawRecord"));
  }

  @Test void modifiedArchiveOrWrongPointerCannotBecomeAnAuthenticatedOldClaim() throws Exception {
    var f = fixture(); Files.writeString(root.resolve("calls/old-build/response.json"), "{}");
    assertThatThrownBy(() -> read(f.origin, f.archive)).isInstanceOf(IllegalArgumentException.class);
    var g = fixture(); ((ObjectNode)g.origin.path("provenance")).put("recordPointer", "/objects/1/properties/0");
    assertThatThrownBy(() -> read(g.origin, g.archive)).isInstanceOf(IllegalArgumentException.class);
  }

  private Fixture fixture() throws Exception {
    root = root.toRealPath();
    ObjectNode original = N.objectNode().put("key", "old-p1").put("meaning", "Original incorrect claim");
    ObjectNode response = N.objectNode(); response.putArray("objects").addObject().putArray("properties").add(original);
    byte[] bytes = JSON.encodeCanonical(response).copyToByteArray();
    ObjectNode raw = N.objectNode().put("schemaVersion", "ontology-thin-model-call-raw-v1")
        .put("status", "COMPLETE").put("actualBytes", bytes.length).put("capturedBytes", bytes.length)
        .put("capturedSha256", hash(bytes)).put("capturedUtf8Base64", Base64.getEncoder().encodeToString(bytes));
    ObjectNode request = N.objectNode().put("taskId", "old-build").put("taskKind", "BUILD");
    ObjectNode archive = N.objectNode(); archive.putArray("roots").addObject().put("rootId", "archive-root:synthetic");
    ArrayNode entries = archive.putArray("entries");
    for (var part : java.util.Map.of("response.json", response, "raw.json", raw, "actual-request.json", request).entrySet()) {
      String relative = "calls/old-build/" + part.getKey(); Path file = root.resolve(relative);
      Files.createDirectories(file.getParent()); byte[] b = JSON.encodeCanonical(part.getValue()).copyToByteArray();
      Files.write(file, b);
      entries.addObject().put("rootId", "archive-root:synthetic").put("relativePath", relative).put("bytes", b.length).put("sha256", hash(b));
    }
    ObjectNode origin = N.objectNode().put("id", "normalized-p1").put("kind", "properties");
    origin.putObject("rawRecord").put("key", "normalized-p1").put("meaning", "Already reviewed correct explanation");
    origin.putObject("provenance").put("buildTask", "old-build").put("originalKey", "old-p1")
        .put("recordPointer", "/objects/0/properties/0").put("responseFingerprint", hash(bytes))
        .put("responsePath", root.resolve("calls/old-build/response.json").toString())
        .put("requestPath", root.resolve("calls/old-build/actual-request.json").toString());
    return new Fixture(origin, archive, original);
  }

  private static ObjectNode read(ObjectNode origin, ObjectNode archive) throws Exception {
    var method = OntologyArtifactReader.class.getDeclaredMethod("authenticateScopedLegacyOrigin", ObjectNode.class, ObjectNode.class);
    method.setAccessible(true);
    try { return (ObjectNode) method.invoke(null, origin, archive); }
    catch (InvocationTargetException e) { if (e.getCause() instanceof RuntimeException x) throw x; throw e; }
  }
  private static String hash(byte[] b) { return OntologyPublicationSupport.sha256Hex(b); }
  private record Fixture(ObjectNode origin, ObjectNode archive, ObjectNode original) {}
}
