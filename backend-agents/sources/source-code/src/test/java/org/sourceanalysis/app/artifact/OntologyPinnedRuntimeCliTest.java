package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Small existing ordinary fixture, but every real command crosses the installed shell launcher. */
class OntologyPinnedRuntimeCliTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  @TempDir Path temporary;

  @Test void declaredFormalBuildPublishesAndReopensAllRecordResultUsingTheApprovedTemplate() throws Throwable {
    Path declaration = Path.of("target/source-analysis-runtime.properties").toAbsolutePath();
    assertThat(declaration).isRegularFile();
    String previous = System.getProperty("sourceanalysis.test.ordinary-runtime-declaration");
    System.setProperty("sourceanalysis.test.ordinary-runtime-declaration", declaration.toString());
    Path root = System.getProperty("sourceanalysis.test.runtime-delivery-root") == null ? temporary
        : Files.createTempDirectory(Files.createDirectories(Path.of(System.getProperty("sourceanalysis.test.runtime-delivery-root"))), "simulated-");
    try {
      var probe = new OntologyReadingDrivenConfiguredRuntimeTest(); probe.temporaryDirectory = root;
      Method fixture = probe.getClass().getDeclaredMethod("fixture", String.class); fixture.setAccessible(true);
      Object configured = fixture.invoke(probe, "launcher-binding-proof");
      Method environment = configured.getClass().getDeclaredMethod("environment"); environment.setAccessible(true);
      assertThat(((Map<?, ?>) environment.invoke(configured)).containsKey("SOURCE_ANALYSIS_RUNTIME_DECLARATION")).isTrue();
      var all = new OntologyAllRecordsConfiguredRuntimeTest(); all.temporaryDirectory = root;
      all.actualCliReviewsAllModelRecordsAcrossOwnersWithoutManualMenus();
      Path delivery = root.resolve("ordinary-all-records-publication");
      JsonNode catalog = JSON.readTree(delivery.resolve("final-ontology.json").toFile());
      String html = Files.readString(delivery.resolve("final-ontology.html"));
      JsonNode payload = data(html, "experiment-data"), current = payload.path("data");
      assertThat(current.path("provenance").path("sourceBasis")).isEqualTo(catalog.path("sourceBasis"));
      assertThat(current.path("provenance").path("scope")).isEqualTo(catalog.path("scope"));
      assertThat(current.path("provenance").path("sourceCheckpoints")).isEqualTo(catalog.at("/derivedView/sourceCheckpoints"));
      assertThat(current.path("nativeOrigins")).isEqualTo(catalog.at("/derivedView/origins"));
      assertThat(current.path("nativeTasks")).isEqualTo(catalog.at("/derivedView/tasks"));
      for (JsonNode row : catalog.at("/derivedView/effectiveCatalog/records"))
        assertThat(current.path("nativeRecords").path(row.path("id").asText())).isEqualTo(row);
      assertThat(styleSha(html)).isEqualTo("25ca8a367677883a62eee7514efeaa14962f62326adee2f195eaab168303f4ea");
      String inner = new String(Base64.getDecoder().decode(payload.path("historicalHtmlBase64").asText()), java.nio.charset.StandardCharsets.UTF_8);
      assertThat(styleSha(inner)).isEqualTo("633f8c7542e3e6503644b66f4b06ccc010d2d0696a813404cbdd75dfdd4bea09");
      assertThat(data(inner, "share-data").path("nativeRecords")).isEqualTo(current.path("nativeRecords"));
      List<JsonNode> commands = new ArrayList<>();
      try (var entries = Files.list(delivery.resolve("runtime-cli"))) {
        for (Path entry : entries.sorted().toList()) commands.add(JSON.readTree(entry.resolve("command.json").toFile()));
      }
      assertThat(commands).isNotEmpty();
      for (JsonNode command : commands) {
        assertThat(command.path("declarationSha256").asText()).isEqualTo(sha(declaration));
        assertThat(command.path("launcher").asText()).endsWith("/bin/source-analysis");
        assertThat(command.path("exitCode").asInt()).isZero();
      }
      ObjectNode receipt = JSON.createObjectNode().put("verification", "formal-launcher-scripted-provider-ordinary-chain")
          .put("realModelStarts", 0).put("declarationSha256", sha(declaration)).put("htmlSha256", sha(delivery.resolve("final-ontology.html")))
          .put("catalogArtifactId", catalog.path("artifactId").asText()).put("independentArtifactProcesses", true)
          .put("recordCount", current.path("nativeRecords").size()).put("fixedTemplateCssEqual", true);
      receipt.set("commands", JSON.valueToTree(commands));
      Files.writeString(delivery.resolve("verification.json"), JSON.writerWithDefaultPrettyPrinter().writeValueAsString(receipt));
      System.out.println("FORMAL_RUNTIME_DELIVERY=" + delivery);
    } finally {
      if (previous == null) System.clearProperty("sourceanalysis.test.ordinary-runtime-declaration");
      else System.setProperty("sourceanalysis.test.ordinary-runtime-declaration", previous);
    }
  }

  /** Test transport only. The configured executable is a scripted fixture, never Luna. */
  static Object invoke(Path configuration, Map<String, String> environment, String operation, String... options) throws Exception {
    Path root = configuration.getParent(); Path trace = Files.createTempDirectory(Files.createDirectories(root.resolve("runtime-cli")), "call-");
    Path launcher = Path.of("bin/source-analysis").toAbsolutePath();
    List<String> argv = new ArrayList<>(List.of(launcher.toString(), "--config", configuration.toString(), operation)); argv.addAll(List.of(options));
    ProcessBuilder builder = new ProcessBuilder(argv).directory(Path.of("").toAbsolutePath().toFile());
    builder.environment().remove("SOURCE_ANALYSIS_CLASSPATH");
    builder.environment().putAll(environment);
    builder.environment().put("SOURCE_ANALYSIS_JAVA_HOME", System.getProperty("java.home"));
    Path declaration = Path.of(environment.get("SOURCE_ANALYSIS_RUNTIME_DECLARATION"));
    builder.environment().put("SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256", environment.get("SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256"));
    Path stdout = trace.resolve("stdout"), stderr = trace.resolve("stderr");
    builder.redirectOutput(stdout.toFile()).redirectError(stderr.toFile()); Process child = builder.start();
    if (!child.waitFor(150, TimeUnit.SECONDS)) { child.destroyForcibly(); throw new AssertionError("formal fixture CLI timeout: " + operation); }
    int code = child.exitValue(); String text = Files.readString(stdout), errors = Files.readString(stderr);
    ObjectNode command = JSON.createObjectNode().put("launcher", launcher.toString()).put("operation", operation)
        .put("declarationSha256", environment.get("SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256"))
        .put("exitCode", code).put("pid", child.pid());
    command.set("argv", JSON.valueToTree(argv)); Files.writeString(trace.resolve("command.json"), command.toPrettyString());
    if (code == 0 && "artifact".equals(operation)) {
      int keyAt = argv.indexOf("--key");
      String file = switch (argv.get(keyAt + 1)) {
        case "ONTOLOGY_CATALOG" -> "final-ontology.json";
        case "ONTOLOGY_COVERAGE" -> "final-coverage.json";
        case "ONTOLOGY_VIEW_HTML" -> "final-ontology.html";
        case "ONTOLOGY_VIEW_MARKDOWN" -> "final-ontology.md";
        default -> null;
      };
      if (file != null) Files.copy(stdout, root.resolve(file), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }
    return new Invocation(code, text, errors);
  }
  private record Invocation(int exitCode, String output, String errors) {}
  private static String sha(Path p) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p))); }
  private static JsonNode data(String html, String id) throws Exception {
    var match = Pattern.compile("<script id=\"" + id + "\"[^>]*>(.*?)</script>", Pattern.DOTALL).matcher(html);
    assertThat(match.find()).isTrue(); return JSON.readTree(match.group(1));
  }
  private static String styleSha(String html) throws Exception {
    var match = Pattern.compile("<style[^>]*>(.*?)</style>", Pattern.DOTALL).matcher(html);
    assertThat(match.find()).isTrue(); return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(match.group(1).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  }
}
