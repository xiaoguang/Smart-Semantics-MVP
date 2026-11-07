package org.sourceanalysis.app.artifact;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Direct CLI regression for selecting fast mode on a scoped first-layer run. */
class OntologyScopedFastSelectionTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String CONFIGURED_RUNTIME_TEST =
      "org.sourceanalysis.app.artifact.OntologyUseConfiguredRuntimeTest";
  private static final String FAST_ARGUMENT = "service_tier=\"fast\"";
  private static final String DEFAULT_ARGUMENT = "service_tier=\"default\"";

  @TempDir Path temporaryDirectory;

  @BeforeEach
  void usePhysicalTemporaryDirectory() throws IOException {
    temporaryDirectory = temporaryDirectory.toRealPath();
  }

  @Test
  void scopedFastOptionIsFrozenAndUsedByProviderWhileOmissionKeepsNormalMode() throws Exception {
    Run normal = runScoped("omitted-service-tier", false);
    Run fast = runScoped("explicit-fast-service-tier", true);

    assertThat(normal.frozen().at("/useExecution/executionBinding/serviceTier").asText())
        .isEqualTo("default");
    assertThat(fast.frozen().at("/useExecution/executionBinding/serviceTier").asText())
        .isEqualTo("fast");

    List<List<String>> normalRequests = providerArguments(normal.capture());
    assertThat(normalRequests)
        .isNotEmpty()
        .allSatisfy(
            arguments -> {
              assertThat(arguments).contains(DEFAULT_ARGUMENT).doesNotContain(FAST_ARGUMENT);
              assertThat(hasAdjacentPair(arguments, "--disable", "fast_mode")).isTrue();
              assertThat(hasAdjacentPair(arguments, "--enable", "fast_mode")).isFalse();
            });

    List<List<String>> fastRequests = providerArguments(fast.capture());
    assertThat(fastRequests)
        .isNotEmpty()
        .allSatisfy(
            arguments -> {
              assertThat(arguments).contains(FAST_ARGUMENT).doesNotContain(DEFAULT_ARGUMENT);
              assertThat(hasAdjacentPair(arguments, "--enable", "fast_mode")).isTrue();
              assertThat(hasAdjacentPair(arguments, "--disable", "fast_mode")).isFalse();
            });

    OntologyConfiguredEntryTest.ConfigFixture unscoped =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(
            temporaryDirectory.resolve("unscoped-fast-rejected"));
    Invocation rejected =
        invokeFreshJvm(
            unscoped.configFile(),
            Map.of(),
            "start",
            "--target",
            "ontology-single",
            "--service-tier",
            "fast");
    assertThat(rejected.exitCode()).isNotZero();
    assertThat(Files.exists(unscoped.providerInvocationMarker())).isFalse();
  }

  private Run runScoped(String name, boolean fast) throws Exception {
    Path root = temporaryDirectory.resolve(name);
    OntologyConfiguredEntryTest.ConfigFixture fixture =
        OntologyConfiguredEntryTest.ConfigFixture.createComplete(root);
    Path capture = Files.createDirectories(root.resolve("transport-capture"));
    invokeRuntimeTestHelper(
        "addScopedStep06V4OutputPolicies", new Class<?>[] {Path.class}, fixture.configFile());
    invokeRuntimeTestHelper(
        "installActualTransport",
        new Class<?>[] {OntologyConfiguredEntryTest.ConfigFixture.class, Path.class},
        fixture,
        capture);

    Path codexHome = Files.createDirectories(root.resolve("codex-home"));
    ObjectNode configured = (ObjectNode) JSON.readTree(Files.readAllBytes(fixture.configFile()));
    configured.with("ontology").putArray("selectedSingleTaskRefs");
    configured.with("ontology").putArray("selectedPairTaskRefs");
    Files.write(fixture.configFile(), CANONICAL.encodeCanonical(configured).copyToByteArray());
    Map<String, String> environment = Map.of("P11_CODEX_HOME", codexHome.toString());

    List<String> startOptions =
        new ArrayList<>(
            List.of(
                "--target",
                "ontology-single",
                "--scope",
                "frontend-registered",
                "--include-entry",
                EntryEvidenceCanonicalStoreContractTest.entryIds(2).get(0),
                "--max-starts",
                "10"));
    if (fast) {
      startOptions.add("--service-tier");
      startOptions.add("fast");
    }
    Invocation start =
        invokeFreshJvm(fixture.configFile(), environment, "start", startOptions.toArray(String[]::new));
    assertThat(start.exitCode()).as(start.errors()).isZero();
    String runId = runId(start);
    assertThat(Files.exists(fixture.providerInvocationMarker()))
        .as("queueing a scoped run does not start provider work")
        .isFalse();

    ObjectNode frozen = findFrozen(root.resolve("journal"));
    Invocation execution =
        invokeFreshJvm(
            fixture.configFile(),
            environment,
            "execute-step",
            "--target",
            "ontology-single",
            "--run",
            runId);
    assertThat(execution.exitCode()).as(execution.errors()).isZero();
    assertThat(execution.output()).contains("lifecycleState=FINISHED");
    assertThat(Files.exists(fixture.providerInvocationMarker())).isTrue();
    return new Run(capture, frozen);
  }

  private static ObjectNode findFrozen(Path journal) throws IOException {
    try (Stream<Path> paths = Files.walk(journal)) {
      List<ObjectNode> matches =
          paths
              .filter(Files::isRegularFile)
              .map(OntologyScopedFastSelectionTest::readObject)
              .filter(value -> value != null)
              .filter(
                  value ->
                      "model-job-execution-config-v12".equals(
                          value.path("schemaVersion").asText())
                          && value.path("useExecution").isObject())
              .toList();
      assertThat(matches).as("one v12 use execution is frozen at start").hasSize(1);
      return matches.get(0);
    }
  }

  private static List<List<String>> providerArguments(Path capture) throws IOException {
    int count = Integer.parseInt(Files.readString(capture.resolve("sequence")).trim());
    List<List<String>> values = new ArrayList<>();
    for (int index = 1; index <= count; index++) {
      values.add(
          Files.readAllLines(
              capture.resolve("exec-" + index + ".args"), StandardCharsets.UTF_8));
    }
    assertThat(count).as("the scoped execution reaches the configured provider").isPositive();
    return List.copyOf(values);
  }

  private static boolean hasAdjacentPair(List<String> arguments, String first, String second) {
    for (int index = 0; index + 1 < arguments.size(); index++) {
      if (first.equals(arguments.get(index)) && second.equals(arguments.get(index + 1))) {
        return true;
      }
    }
    return false;
  }

  private static ObjectNode readObject(Path path) {
    try {
      JsonNode value = JSON.readTree(Files.readAllBytes(path));
      return value instanceof ObjectNode object ? object : null;
    } catch (IOException | RuntimeException ignored) {
      return null;
    }
  }

  private static void invokeRuntimeTestHelper(
      String methodName, Class<?>[] parameterTypes, Object... arguments) throws Exception {
    Method method =
        Class.forName(CONFIGURED_RUNTIME_TEST).getDeclaredMethod(methodName, parameterTypes);
    method.setAccessible(true);
    try {
      method.invoke(null, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof Exception exception) throw exception;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }

  private static Invocation invokeFreshJvm(
      Path config, Map<String, String> environment, String operation, String... options)
      throws Exception {
    Path frameworkHome = Path.of(".").toRealPath();
    String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    List<String> command =
        new ArrayList<>(
            List.of(
                java,
                "-Dsourceanalysis.framework.home=" + frameworkHome,
                "-cp",
                System.getProperty("java.class.path"),
                "org.sourceanalysis.app.adapter.cli.SourceAnalysisCli",
                "--config",
                config.toString(),
                operation));
    command.addAll(List.of(options));
    Path outputPath = Files.createTempFile("scoped-fast-cli-output-", ".txt");
    Path errorPath = Files.createTempFile("scoped-fast-cli-errors-", ".txt");
    ProcessBuilder builder =
        new ProcessBuilder(command)
            .redirectOutput(outputPath.toFile())
            .redirectError(errorPath.toFile());
    builder.environment().putAll(environment);
    Process process = builder.start();
    try {
      if (!process.waitFor(60, TimeUnit.SECONDS)) {
        process.destroyForcibly();
        throw new AssertionError("fresh configured CLI process timed out: " + operation);
      }
      return new Invocation(
          process.exitValue(),
          Files.readString(outputPath, StandardCharsets.UTF_8),
          Files.readString(errorPath, StandardCharsets.UTF_8));
    } finally {
      Files.deleteIfExists(outputPath);
      Files.deleteIfExists(errorPath);
      if (process.isAlive()) process.destroyForcibly();
    }
  }

  private static String runId(Invocation invocation) {
    return invocation
        .output()
        .lines()
        .filter(line -> line.startsWith("runId="))
        .findFirst()
        .orElseThrow(() -> new AssertionError("configured CLI did not return a run id"))
        .substring("runId=".length());
  }

  private record Invocation(int exitCode, String output, String errors) {}

  private record Run(Path capture, ObjectNode frozen) {}
}
