package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;

/** Direct contract for the finite, registered-locator source-slice decoder. */
class OntologyConfiguredRuntimeSourceSliceTest {

  private static final String PATH = "src/Frozen.java";
  private static final String SOURCE = "aa😀\r\nbb";
  private static final int START = 2;
  private static final int LENGTH = 4;
  private static final String SLICE = SOURCE.substring(START, START + LENGTH);
  private static final String WRONG_HASH = "0".repeat(64);

  @Test
  void hydratesTheFourSavedLocatorShapesWithoutChangingTheLocator() throws Exception {
    VerifiedSourceTextDocument document = document(PATH, SOURCE.getBytes(StandardCharsets.UTF_8));

    ObjectNode bothHashes = rangeSourceSha256PathAndTextLocator(document);
    bothHashes.put("sha256", document.sha256().value());
    List<ObjectNode> locators =
        List.of(
            outerSha256Locator(document),
            rangeSourceSha256PathAndTextLocator(document),
            bothHashes,
            jdtPathAndTextLocator(),
            xmlRawRangeLocator());

    for (ObjectNode locator : locators) {
      ObjectNode before = locator.deepCopy();
      Object result = read(locator, document);

      assertThat(member(result, "reason")).isNull();
      assertThat(member(result, "fileSha256")).isEqualTo(document.sha256().value());
      assertThat(member(result, "startOffsetUtf16")).isEqualTo(START);
      assertThat(member(result, "lengthUtf16")).isEqualTo(LENGTH);
      assertThat((byte[]) member(result, "utf8"))
          .containsExactly(SLICE.getBytes(StandardCharsets.UTF_8));
      assertThat(locator.equals(before)).isTrue();
    }
  }

  @Test
  void rejectsExplicitHashesPathsTextDocumentsRangesAndUtf8Failures() throws Exception {
    VerifiedSourceTextDocument document = document(PATH, SOURCE.getBytes(StandardCharsets.UTF_8));

    assertRejected(
        "null outer hash with a good nested hash",
        rangeSourceSha256PathAndTextLocator(document).putNull("sha256"),
        document);
    assertRejected(
        "blank outer hash",
        outerSha256Locator(document).put("sha256", " "),
        document);
    assertRejected(
        "malformed outer hash",
        outerSha256Locator(document).put("sha256", "not-a-sha"),
        document);
    assertRejected(
        "wrong outer hash with a good nested hash",
        rangeSourceSha256PathAndTextLocator(document).put("sha256", WRONG_HASH),
        document);
    assertRejected(
        "null nested source hash with a good outer hash",
        withNullRangeHash(document),
        document);
    assertRejected(
        "blank nested source hash",
        withRangeHash(document, " "),
        document);
    assertRejected(
        "malformed nested source hash",
        withRangeHash(document, "bad"),
        document);
    assertRejected(
        "wrong nested source hash with a good outer hash",
        withRangeHash(document, WRONG_HASH),
        document);

    ObjectNode outerPathMismatch = outerSha256Locator(document).put("path", "src/Other.java");
    assertRejected("outer/document path mismatch", outerPathMismatch, document);
    ObjectNode missingOuterPath = outerSha256Locator(document);
    missingOuterPath.remove("path");
    assertRejected("missing outer path", missingOuterPath, document);
    ObjectNode rangePathMismatch = rangeSourceSha256PathAndTextLocator(document);
    range(rangePathMismatch).put("path", "src/Other.java");
    assertRejected("range/document path mismatch", rangePathMismatch, document);
    assertRejected("missing document", outerSha256Locator(document), null);
    assertRejected(
        "foreign document with the registered path",
        outerSha256Locator(document),
        document(PATH, "foreign".getBytes(StandardCharsets.UTF_8)));

    ObjectNode wrongText = rangeSourceSha256PathAndTextLocator(document);
    range(wrongText).put("text", SLICE.replace("\r\n", "\n"));
    assertRejected("range text changes CRLF", wrongText, document);

    assertRejected(
        "non-integer start",
        withStart("2"),
        document);
    assertRejected(
        "non-integer length",
        withLength("4"),
        document);
    assertRejected(
        "integer overflow",
        withStart(Long.MAX_VALUE),
        document);
    assertRejected(
        "negative start",
        withStart(-1),
        document);
    assertRejected(
        "zero length",
        withLength(0),
        document);
    assertRejected(
        "range out of bounds",
        withLength(SOURCE.length()),
        document);
    assertRejected(
        "offset plus length overflow/out of bounds",
        withStart(Integer.MAX_VALUE),
        document);
    assertRejected(
        "range starts inside a surrogate pair",
        withStart(START + 1),
        document);
    assertRejected(
        "range ends inside a surrogate pair",
        withLength(1),
        document);

    byte[] invalidUtf8 = {(byte) 0xc3, 0x28};
    VerifiedSourceTextDocument invalidDocument = document(PATH, invalidUtf8);
    ObjectNode invalidUtf8Locator = outerSha256Locator(invalidDocument);
    range(invalidUtf8Locator).put("startOffsetUtf16", 0).put("lengthUtf16", 2);
    assertRejected("correct hash but invalid UTF-8", invalidUtf8Locator, invalidDocument);
  }

  private static void assertRejected(
      String label, ObjectNode locator, VerifiedSourceTextDocument document) throws Exception {
    ObjectNode before = locator.deepCopy();
    Object result = read(locator, document);

    assertThat(member(result, "reason")).as(label).isNotNull();
    assertThat(locator.equals(before)).as(label + " must not mutate the locator").isTrue();
  }

  private static Object read(ObjectNode locator, VerifiedSourceTextDocument document)
      throws Exception {
    Method method;
    try {
      method =
          OntologyConfiguredRuntime.class.getDeclaredMethod(
              "readRegisteredSourceSlice", ObjectNode.class, VerifiedSourceTextDocument.class);
    } catch (NoSuchMethodException missingHelper) {
      throw new AssertionError(
          "the source-slice RED awaits OntologyConfiguredRuntime.readRegisteredSourceSlice",
          missingHelper);
    }
    method.setAccessible(true);
    try {
      return method.invoke(null, locator, document);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause() == null ? failure : failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError("source-slice helper failed", cause);
    }
  }

  private static Object member(Object result, String name) throws Exception {
    assertThat(result).as("source-slice helper result").isNotNull();
    Method accessor = result.getClass().getDeclaredMethod(name);
    accessor.setAccessible(true);
    return accessor.invoke(result);
  }

  private static ObjectNode outerSha256Locator(VerifiedSourceTextDocument document) {
    ObjectNode locator = pathLocator().put("sha256", document.sha256().value());
    putOffsets(locator);
    return locator;
  }

  private static ObjectNode rangeSourceSha256PathAndTextLocator(
      VerifiedSourceTextDocument document) {
    ObjectNode locator = pathLocator();
    ObjectNode range = locator.putObject("range");
    range.put("sourceSha256", document.sha256().value())
        .put("path", PATH)
        .put("startOffsetUtf16", START)
        .put("lengthUtf16", LENGTH)
        .put("text", SLICE);
    return locator;
  }

  private static ObjectNode jdtPathAndTextLocator() {
    ObjectNode locator = pathLocator();
    ObjectNode range = locator.putObject("range");
    range.put("path", PATH)
        .put("startOffsetUtf16", START)
        .put("lengthUtf16", LENGTH)
        .put("text", SLICE);
    return locator;
  }

  private static ObjectNode xmlRawRangeLocator() {
    ObjectNode locator = pathLocator();
    putOffsets(locator);
    return locator;
  }

  private static ObjectNode rangeWithOffsets() {
    ObjectNode locator = pathLocator();
    putOffsets(locator);
    return locator;
  }

  private static ObjectNode withNullRangeHash(VerifiedSourceTextDocument document) {
    ObjectNode locator = rangeSourceSha256PathAndTextLocator(document);
    locator.put("sha256", document.sha256().value());
    range(locator).putNull("sourceSha256");
    return locator;
  }

  private static ObjectNode withRangeHash(VerifiedSourceTextDocument document, String hash) {
    ObjectNode locator = rangeSourceSha256PathAndTextLocator(document);
    locator.put("sha256", document.sha256().value());
    range(locator).put("sourceSha256", hash);
    return locator;
  }

  private static ObjectNode withStart(int start) {
    ObjectNode locator = rangeWithOffsets();
    range(locator).put("startOffsetUtf16", start);
    return locator;
  }

  private static ObjectNode withStart(long start) {
    ObjectNode locator = rangeWithOffsets();
    range(locator).put("startOffsetUtf16", start);
    return locator;
  }

  private static ObjectNode withStart(String start) {
    ObjectNode locator = rangeWithOffsets();
    range(locator).put("startOffsetUtf16", start);
    return locator;
  }

  private static ObjectNode withLength(int length) {
    ObjectNode locator = rangeWithOffsets();
    range(locator).put("lengthUtf16", length);
    return locator;
  }

  private static ObjectNode withLength(String length) {
    ObjectNode locator = rangeWithOffsets();
    range(locator).put("lengthUtf16", length);
    return locator;
  }

  private static void putOffsets(ObjectNode locator) {
    locator.putObject("range").put("startOffsetUtf16", START).put("lengthUtf16", LENGTH);
  }

  private static ObjectNode range(ObjectNode locator) {
    return (ObjectNode) locator.path("range");
  }

  private static ObjectNode pathLocator() {
    return JsonNodeFactory.instance.objectNode().put("path", PATH);
  }

  private static VerifiedSourceTextDocument document(String path, byte[] bytes) {
    String sha256 = sha256(bytes);
    return new VerifiedSourceTextDocument(
        ArtifactId.parse("file:" + sha256((path + sha256).getBytes(StandardCharsets.UTF_8))),
        path,
        "100644",
        "text/x-java",
        bytes.length,
        new Sha256Digest(sha256),
        ImmutableBytes.copyOf(bytes));
  }

  private static String sha256(byte[] value) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }
}
