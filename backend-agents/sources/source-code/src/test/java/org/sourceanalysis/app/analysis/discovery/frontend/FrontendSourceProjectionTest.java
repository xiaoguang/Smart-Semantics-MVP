package org.sourceanalysis.app.analysis.discovery.frontend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;

class FrontendSourceProjectionTest {

  private static final Path FRAMEWORK_HELPER =
      Path.of("tools/frontend-syntax-helper/main.cjs").toAbsolutePath();
  private static final Path NODE_EXECUTABLE = Path.of("node");
  private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);
  private static final int MAX_STDOUT_BYTES = 2 * 1024 * 1024;

  @Test
  void actualHelperProjectsOnlyRequestedVerifiedSliceAndKeepsUtf16SourceBounds(
      @TempDir Path temporary) throws IOException {
    String vueBody =
        "<template>\r\n"
            + "  <section class=\"static\">😀</section>\r\n"
            + "</template>\r\n"
            + "<script>\r\n"
            + "const note = \"require('node:fs').writeFileSync('source-projection-side-effect-marker-20261018', 'unexpected')\";\r\n"
            + "export default { methods: { run() { return { value: 'ok' } } } }\r\n"
            + "</script>\r\n"
            + "<style>\r\n.static { color: red; }\r\n</style>";
    String source = "/* prefix 😀 */\r\n" + vueBody + "\r\n/* suffix */";
    int bodyStart = source.indexOf(vueBody);
    Path selectedPath = Path.of("frontend/pages/Selected.vue");
    Path marker = Path.of("source-projection-side-effect-marker-20261018").toAbsolutePath();
    assertThat(Files.exists(marker)).isFalse();

    VerifiedSourceTextSet sources =
        sourceTexts(
            List.of(
                document(selectedPath.toString(), source),
                document(
                    "frontend/pages/Unselected.js",
                    "const ignored = \"this body must not cross the project boundary\";")));
    FrontendSourceProjection.Slice slice =
        slice("selected-body", selectedPath.toString(), source, bodyStart, vueBody.length(), "JAVASCRIPT");

    FrontendSourceProjection projection =
        tool(FRAMEWORK_HELPER, DEFAULT_TIMEOUT, MAX_STDOUT_BYTES).project(sources, List.of(slice));

    assertThat(projection.bodies()).hasSize(1);
    FrontendSourceProjection.Body body = projection.bodies().get(0);
    assertThat(body.bodyRef()).isEqualTo("selected-body");
    assertThat(body.bodyDigest()).isEqualTo(sha256(vueBody.getBytes(StandardCharsets.UTF_8)));
    assertThat(body.retainedSpans()).isNotEmpty();
    assertBodySpansMapToOriginal(body, vueBody, source, bodyStart);
    assertThat(Files.exists(marker)).isFalse();
  }

  @Test
  void rejectsInvalidProjectInputsBeforeSpawnAndReusesTimeoutAndStdoutBounds(
      @TempDir Path temporary) throws IOException {
    String source = "const value = 1;\n";
    String counterPath = temporary.resolve("spawn-counter").toString();
    Path counter = Path.of(counterPath);
    String validResponse = response(bodyJson("body", sha256Utf8(source), spanJson(0, source.length(), "SOURCE")));
    Path counterHelper =
        writeScript(
            temporary,
            "counter.cjs",
            "const fs = require('node:fs');\n"
                + "fs.appendFileSync(" + jsString(counterPath) + ", 'spawned');\n"
                + "process.stdin.resume();\n"
                + "process.stdin.on('end', () => process.stdout.write(" + jsString(validResponse) + "));\n");
    VerifiedSourceTextSet sources = sourceTexts(List.of(document("frontend/Selected.js", source)));
    NodeFrontendSyntaxTool counterTool =
        tool(counterHelper, DEFAULT_TIMEOUT, MAX_STDOUT_BYTES);

    assertRejected(
        () ->
            counterTool.project(
                sources,
                List.of(
                    new FrontendSourceProjection.Slice(
                        "body", "frontend/Selected.js", "0".repeat(64), range(source, 0, source.length()), "JAVASCRIPT"))));
    assertThat(Files.exists(counter)).isFalse();

    assertRejected(
        () ->
            counterTool.project(
                sources,
                List.of(
                    new FrontendSourceProjection.Slice(
                        "body",
                        "frontend/Missing.js",
                        documentHash("frontend/Selected.js", source),
                        range(source, 0, source.length()),
                        "JAVASCRIPT"))));
    assertThat(Files.exists(counter)).isFalse();

    assertRejected(
        () ->
            counterTool.project(
                sources,
                List.of(
                    new FrontendSourceProjection.Slice(
                        "body", "frontend/Selected.js", documentHash("frontend/Selected.js", source),
                        new SourceRange(source.length() + 1, 0, 1, 1), "JAVASCRIPT"))));
    assertThat(Files.exists(counter)).isFalse();

    assertRejected(
        () ->
            counterTool.project(
                sources,
                List.of(
                    slice("body", "frontend/Selected.js", source, 0, source.length(), "JAVASCRIPT"),
                    slice("body", "frontend/Selected.js", source, 0, source.length(), "JAVASCRIPT"))));
    assertThat(Files.exists(counter)).isFalse();

    String oversized = "x".repeat(2 * 1024 * 1024);
    VerifiedSourceTextSet oversizedSources =
        sourceTexts(List.of(document("frontend/Large.js", oversized)));
    assertRejected(
        () ->
            counterTool.project(
                oversizedSources,
                List.of(slice("large", "frontend/Large.js", oversized, 0, oversized.length(), "JAVASCRIPT"))));
    assertThat(Files.exists(counter)).isFalse();

    Path timeoutHelper =
        writeScript(temporary, "timeout.cjs", "setInterval(() => process.stdout.write('still-running'), 10);\n");
    assertThatThrownBy(
            () ->
                tool(timeoutHelper, Duration.ofMillis(100), MAX_STDOUT_BYTES)
                    .project(
                        sources,
                        List.of(slice("body", "frontend/Selected.js", source, 0, source.length(), "JAVASCRIPT"))))
        .isInstanceOfSatisfying(
            FrontendHttpDiscoveryException.class,
            failure -> assertThat(failure.code()).isEqualTo("FRONTEND_SYNTAX_TOOL_TIMEOUT"));

    Path outputInflationHelper =
        writeScript(temporary, "output-inflation.cjs", "process.stdout.write('x'.repeat(1024));\n");
    assertThatThrownBy(
            () ->
                tool(outputInflationHelper, DEFAULT_TIMEOUT, 128)
                    .project(
                        sources,
                        List.of(slice("body", "frontend/Selected.js", source, 0, source.length(), "JAVASCRIPT"))))
        .isInstanceOfSatisfying(
            FrontendHttpDiscoveryException.class,
            failure -> assertThat(failure.code()).isEqualTo("FRONTEND_SYNTAX_PROTOCOL_INVALID"));
  }

  @Test
  void rejectsClosedResponseProtocolAndRetainsValidSiblingUnsupportedEntries(@TempDir Path temporary)
      throws IOException {
    String first = "const first = 1;\n";
    String second = "const second = 2;\n";
    VerifiedSourceTextSet sources =
        sourceTexts(
            List.of(
                document("frontend/First.js", first),
                document("frontend/Second.js", second)));
    List<FrontendSourceProjection.Slice> slices =
        List.of(
            slice("body-a", "frontend/First.js", first, 0, first.length(), "JAVASCRIPT"),
            slice("body-b", "frontend/Second.js", second, 0, second.length(), "JAVASCRIPT"));
    String valid =
        response(
            bodyJsonWithAssignmentAndUnsupported("body-a", sha256Utf8(first), first.length(), "literal"),
            bodyJsonWithUnsupported("body-b", sha256Utf8(second), second.length(), "DYNAMIC_RHS"));

    FrontendSourceProjection projection =
        tool(writeScript(temporary, "valid.cjs", responseScript(valid)), DEFAULT_TIMEOUT, MAX_STDOUT_BYTES)
            .project(sources, slices);
    assertThat(projection.bodies()).extracting(FrontendSourceProjection.Body::bodyRef)
        .containsExactly("body-a", "body-b");
    assertThat(projection.bodies().get(0).unsupported()).singleElement()
        .satisfies(item -> assertThat(item.code()).isEqualTo("NON_LITERAL_ASSIGNMENT"));
    assertThat(projection.bodies().get(1).unsupported()).singleElement()
        .satisfies(item -> assertThat(item.code()).isEqualTo("DYNAMIC_RHS"));
    assertThatThrownBy(
            () ->
                projection
                    .bodies()
                    .get(0)
                    .retainedSpans()
                    .add(new FrontendSourceProjection.Span(0, 1, "MUTATION")))
        .isInstanceOf(UnsupportedOperationException.class);
    assertThatThrownBy(() -> projection.bodies().clear())
        .isInstanceOf(UnsupportedOperationException.class);
    assertThat(projection.bodies().get(0).assignments().get(0).value().isValueNode()).isTrue();
    assertThat(projection.bodies().get(0).assignments().get(0).value().asText()).isEqualTo("literal");

    List<String> invalidResponses =
        List.of(
            response(bodyJson("body-a", "0".repeat(64), spanJson(0, first.length(), "SOURCE")), bodyJson("body-b", sha256Utf8(second), spanJson(0, second.length(), "SOURCE"))),
            response(bodyJson("body-a", sha256Utf8(first), spanJson(0, first.length(), "SOURCE"))),
            response(bodyJson("body-a", sha256Utf8(first), spanJson(0, first.length(), "SOURCE")), bodyJson("body-a", sha256Utf8(first), spanJson(0, first.length(), "SOURCE"))),
            response(bodyJson("unknown", sha256Utf8(first), spanJson(0, first.length(), "SOURCE")), bodyJson("body-b", sha256Utf8(second), spanJson(0, second.length(), "SOURCE"))),
            response(bodyJsonWithSpans("body-a", sha256Utf8(first), List.of(spanJson(0, 10, "A")), List.of(spanJson(5, 5, "B"))), bodyJson("body-b", sha256Utf8(second), spanJson(0, second.length(), "SOURCE"))),
            response(bodyJsonWithSpans("body-a", sha256Utf8(first), List.of(spanJson(0, 2, "A")), List.of()), bodyJson("body-b", sha256Utf8(second), spanJson(0, second.length(), "SOURCE"))),
            response(bodyJsonWithSpans("body-a", sha256Utf8(first), List.of(spanJson(0, first.length() + 1, "A")), List.of()), bodyJson("body-b", sha256Utf8(second), spanJson(0, second.length(), "SOURCE"))),
            response(withExtraField(bodyJson("body-a", sha256Utf8(first), spanJson(0, first.length(), "SOURCE"))), bodyJson("body-b", sha256Utf8(second), spanJson(0, second.length(), "SOURCE"))),
            "{\"schemaVersion\":\"frontend-source-projection-v1\",\"schemaVersion\":\"frontend-source-projection-v1\",\"bodies\":[]}",
            "{\"schemaVersion\":\"frontend-source-projection-v1\",\"bodies\":[],\"extra\":true}");
    for (int index = 0; index < invalidResponses.size(); index++) {
      String invalid = invalidResponses.get(index);
      Path helper = writeScript(temporary, "invalid-" + index + ".cjs", responseScript(invalid));
      assertThatThrownBy(() -> tool(helper, DEFAULT_TIMEOUT, MAX_STDOUT_BYTES).project(sources, slices))
          .isInstanceOf(IllegalArgumentException.class);
    }
  }

  private static void assertRejected(Runnable action) {
    assertThatThrownBy(action::run).isInstanceOf(IllegalArgumentException.class);
  }

  private static void assertBodySpansMapToOriginal(
      FrontendSourceProjection.Body body, String bodyText, String sourceText, int fileOffset) {
    List<FrontendSourceProjection.Span> spans = new ArrayList<>();
    spans.addAll(body.retainedSpans());
    spans.addAll(body.movedSpans());
    spans.sort(java.util.Comparator.comparingInt(FrontendSourceProjection.Span::startOffsetUtf16));
    int cursor = 0;
    for (FrontendSourceProjection.Span span : spans) {
      assertThat(span.kind()).isNotBlank();
      assertThat(span.startOffsetUtf16()).isEqualTo(cursor);
      assertThat(span.lengthUtf16()).isGreaterThan(0);
      assertUtf16Boundary(bodyText, span.startOffsetUtf16());
      assertUtf16Boundary(bodyText, span.startOffsetUtf16() + span.lengthUtf16());
      assertThat(sourceText.substring(fileOffset + span.startOffsetUtf16(), fileOffset + span.startOffsetUtf16() + span.lengthUtf16()))
          .isEqualTo(bodyText.substring(span.startOffsetUtf16(), span.startOffsetUtf16() + span.lengthUtf16()));
      cursor += span.lengthUtf16();
    }
    assertThat(cursor).isEqualTo(bodyText.length());
    for (FrontendSourceProjection.LiteralAssignment assignment : body.assignments()) {
      assertSpanMapsToOriginal(assignment.sourceSpan(), bodyText, sourceText, fileOffset);
      assertThat(assignment.value().isValueNode()).isTrue();
    }
    for (FrontendSourceProjection.Unsupported unsupported : body.unsupported()) {
      assertSpanMapsToOriginal(unsupported.span(), bodyText, sourceText, fileOffset);
    }
  }

  private static void assertSpanMapsToOriginal(
      FrontendSourceProjection.Span span, String bodyText, String sourceText, int fileOffset) {
    assertThat(span.startOffsetUtf16()).isGreaterThanOrEqualTo(0);
    assertThat(span.lengthUtf16()).isGreaterThan(0);
    assertUtf16Boundary(bodyText, span.startOffsetUtf16());
    assertUtf16Boundary(bodyText, span.startOffsetUtf16() + span.lengthUtf16());
    assertThat(sourceText.substring(fileOffset + span.startOffsetUtf16(), fileOffset + span.startOffsetUtf16() + span.lengthUtf16()))
        .isEqualTo(bodyText.substring(span.startOffsetUtf16(), span.startOffsetUtf16() + span.lengthUtf16()));
  }

  private static void assertUtf16Boundary(String text, int offset) {
    assertThat(offset).isBetween(0, text.length());
    if (offset > 0 && offset < text.length()) {
      assertThat(Character.isHighSurrogate(text.charAt(offset - 1)) && Character.isLowSurrogate(text.charAt(offset)))
          .as("UTF-16 span must not split a surrogate pair")
          .isFalse();
    }
  }

  private static FrontendSourceProjection.Slice slice(
      String bodyRef, String path, String source, int start, int length, String language) {
    return new FrontendSourceProjection.Slice(
        bodyRef, path, documentHash(path, source), range(source, start, length), language);
  }

  private static SourceRange range(String source, int start, int length) {
    int end = start + length;
    return new SourceRange(start, length, lineAt(source, start), lineAt(source, Math.max(start, end - 1)));
  }

  private static int lineAt(String source, int offset) {
    int line = 1;
    for (int index = 0; index < offset; index++) if (source.charAt(index) == '\n') line++;
    return line;
  }

  private static String response(String... bodies) {
    return "{\"schemaVersion\":\"frontend-source-projection-v1\",\"bodies\":["
        + String.join(",", bodies)
        + "]}";
  }

  private static String bodyJson(String bodyRef, String digest, String retainedSpan) {
    return bodyJsonWithSpans(bodyRef, digest, List.of(retainedSpan), List.of());
  }

  private static String bodyJsonWithSpans(
      String bodyRef, String digest, List<String> retained, List<String> moved) {
    return "{\"bodyRef\":\""
        + bodyRef
        + "\",\"bodyDigest\":\""
        + digest
        + "\",\"retainedSpans\":["
        + String.join(",", retained)
        + "],\"movedSpans\":["
        + String.join(",", moved)
        + "],\"assignments\":[],\"unsupported\":[]}";
  }

  private static String bodyJsonWithUnsupported(
      String bodyRef, String digest, int length, String code) {
    return "{\"bodyRef\":\""
        + bodyRef
        + "\",\"bodyDigest\":\""
        + digest
        + "\",\"retainedSpans\":["
        + spanJson(0, length, "SOURCE")
        + "],\"movedSpans\":[],\"assignments\":[],\"unsupported\":[{\"code\":\""
        + code
        + "\",\"span\":"
        + spanJson(0, Math.min(length, 6), "UNSUPPORTED")
        + ",\"detail\":\"neutral detail\"}]}";
  }

  private static String withExtraField(String objectJson) {
    return objectJson.substring(0, objectJson.length() - 1) + ",\"extra\":true}";
  }

  private static String bodyJsonWithAssignmentAndUnsupported(
      String bodyRef, String digest, int length, String value) {
    return "{\"bodyRef\":\""
        + bodyRef
        + "\",\"bodyDigest\":\""
        + digest
        + "\",\"retainedSpans\":["
        + spanJson(0, length, "SOURCE")
        + "],\"movedSpans\":[],\"assignments\":[{\"ownerKey\":\"function:one\",\"target\":\"first.value\",\"value\":\""
        + value
        + "\",\"sourceSpan\":"
        + spanJson(0, Math.min(length, 5), "ASSIGNMENT")
        + ",\"conditional\":false}],\"unsupported\":[{\"code\":\"NON_LITERAL_ASSIGNMENT\",\"span\":"
        + spanJson(0, Math.min(length, 6), "UNSUPPORTED")
        + ",\"detail\":\"dynamic\"}]}";
  }

  private static String spanJson(int start, int length, String kind) {
    return "{\"startOffsetUtf16\":"
        + start
        + ",\"lengthUtf16\":"
        + length
        + ",\"kind\":\""
        + kind
        + "\"}";
  }

  private static String responseScript(String response) {
    return "process.stdout.write(" + jsString(response) + ");\n";
  }

  private static String jsString(String value) {
    return "'"
        + value.replace("\\", "\\\\").replace("'", "\\'").replace("\r", "\\r").replace("\n", "\\n")
        + "'";
  }

  private static Path writeScript(Path temporary, String name, String source) throws IOException {
    Path script = temporary.resolve(name);
    Files.writeString(script, source, StandardCharsets.UTF_8);
    return script;
  }

  private static NodeFrontendSyntaxTool tool(Path helper, Duration timeout, int maxStdoutBytes) {
    return new NodeFrontendSyntaxTool(NODE_EXECUTABLE, helper, timeout, maxStdoutBytes);
  }

  private static VerifiedSourceTextSet sourceTexts(List<VerifiedSourceTextDocument> documents) {
    return new VerifiedSourceTextSet(
        "snapshot:" + "6".repeat(64),
        "BOUNDED_PATH_SET",
        false,
        reference("capability-profile", '7'),
        reference("verified-source-inventory", '8'),
        reference("verified-snapshot", '9'),
        new ArtifactControls(
            digest('1'),
            digest('2'),
            digest('3'),
            null,
            new ArtifactPolicyRegistryReference(
                ArtifactId.parse("artifact-policy-registry:" + "4".repeat(64)), digest('4'))),
        documents);
  }

  private static VerifiedSourceTextDocument document(String path, String sourceText) {
    byte[] bytes = sourceText.getBytes(StandardCharsets.UTF_8);
    String sourceHash = sha256(bytes);
    String fileIdDigest = sha256((path + "\n" + sourceHash).getBytes(StandardCharsets.UTF_8));
    return new VerifiedSourceTextDocument(
        ArtifactId.parse("file:" + fileIdDigest),
        path,
        "100644",
        "text/plain",
        bytes.length,
        Sha256Digest.parse(sourceHash),
        ImmutableBytes.copyOf(bytes));
  }

  private static String documentHash(String path, String text) {
    return document(path, text).sha256().value();
  }

  private static String sha256Utf8(String text) {
    return sha256(text.getBytes(StandardCharsets.UTF_8));
  }

  private static String sha256(byte[] bytes) {
    try {
      return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  private static ArtifactReference reference(String prefix, char fill) {
    return new ArtifactReference(
        ArtifactId.parse(prefix + ":" + String.valueOf(fill).repeat(64)), digest(fill));
  }

  private static Sha256Digest digest(char fill) {
    return Sha256Digest.parse(String.valueOf(fill).repeat(64));
  }
}
