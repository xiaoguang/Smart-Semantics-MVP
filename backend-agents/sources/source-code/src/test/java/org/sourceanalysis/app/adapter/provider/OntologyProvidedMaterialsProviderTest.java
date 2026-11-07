package org.sourceanalysis.app.adapter.provider;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.ImmutableBytes;

class OntologyProvidedMaterialsProviderTest {

  private static final String DISABLED_TOOLS =
      "shell_tool,multi_agent,plugins,apps,browser_use,computer_use,view_image,"
          + "workspace_dependencies,skill_search,hooks,unbounded_connection_retries";

  @TempDir Path temporaryDirectory;

  @Test
  void providedMaterialsFactoryUsesLockedDownProcessAndReturnsValidResponse() throws Exception {
    Path codexHome = Files.createDirectory(temporaryDirectory.resolve("provided-codex-home"));
    Path argvLog = temporaryDirectory.resolve("provided-argv.log");
    Path executable =
        writeFakeExecutable(temporaryDirectory.resolve("fake-codex-provided"), argvLog, codexHome);

    CodexSubscriptionProfile profile =
        new CodexSubscriptionProfile(
            executable, codexHome, "gpt-5.6-luna", "high", Duration.ofSeconds(10));

    StructuredModelResponse response =
        generateAndAssertValid(CodexSubscriptionStructuredProvider.forProvidedMaterials(profile));

    assertThat(response).isNotNull();
    List<String> argv = Files.readAllLines(argvLog, StandardCharsets.UTF_8);
    int execIndex = argv.indexOf("exec");

    assertThat(execIndex).isEqualTo(3);
    assertThat(argv.subList(0, execIndex))
        .containsExactly("--no-daemon", "--ask-for-approval", "never");
    assertThat(count(argv, "--ignore-user-config")).isEqualTo(1);
    assertThat(argv.indexOf("--ignore-user-config")).isGreaterThan(execIndex);
    assertThat(count(argv, "exec")).isEqualTo(1);

    assertThat(argv)
        .contains("--ephemeral", "--skip-git-repo-check", "--sandbox", "read-only", "--disable");
    assertThat(argv.indexOf("--ephemeral")).isGreaterThan(execIndex);
    assertThat(argv.indexOf("--skip-git-repo-check")).isGreaterThan(execIndex);
    assertThat(argv.indexOf("--sandbox")).isGreaterThan(execIndex);
    assertThat(argv.get(argv.indexOf("--sandbox") + 1)).isEqualTo("read-only");
    assertThat(argv.indexOf("--disable")).isGreaterThan(execIndex);
    var disabled = new java.util.ArrayList<String>();
    for (int i = 0; i + 1 < argv.size(); i++)
      if (argv.get(i).equals("--disable")) disabled.add(argv.get(i + 1));
    assertThat(disabled).containsExactly(DISABLED_TOOLS.split(","));
    assertThat(argv).doesNotContain("--enable", "fast_mode", "service_tier=\"fast\"");
  }

  @Test
  void fastProvidedMaterialsFactoryUsesExplicitFastTierAndReturnsValidResponse()
      throws Exception {
    Path codexHome = Files.createDirectory(temporaryDirectory.resolve("fast-codex-home"));
    Path argvLog = temporaryDirectory.resolve("fast-argv.log");
    Path executable =
        writeFakeExecutable(temporaryDirectory.resolve("fake-codex-fast"), argvLog, codexHome);

    CodexSubscriptionProfile profile =
        new CodexSubscriptionProfile(
            executable, codexHome, "gpt-5.6-luna", "high", Duration.ofSeconds(10));

    StructuredModelResponse response =
        generateAndAssertValid(fastProvidedMaterialsProvider(profile));

    assertThat(response).isNotNull();
    List<String> argv = Files.readAllLines(argvLog, StandardCharsets.UTF_8);
    int execIndex = argv.indexOf("exec");

    assertThat(execIndex).isEqualTo(3);
    assertThat(argv.subList(0, execIndex))
        .containsExactly("--no-daemon", "--ask-for-approval", "never");
    assertThat(argv.subList(execIndex, argv.size()))
        .contains(
            "exec",
            "--ignore-user-config",
            "--ephemeral",
            "--skip-git-repo-check",
            "--sandbox",
            "read-only",
            "--model",
            "gpt-5.6-luna",
            "--config",
            "forced_login_method=\"chatgpt\"",
            "--config",
            "model_reasoning_effort=\"high\"");
    assertThat(count(argv, "--ignore-user-config")).isEqualTo(1);
    assertThat(count(argv, "exec")).isEqualTo(1);
    assertThat(argv.indexOf("--ignore-user-config")).isGreaterThan(execIndex);
    assertThat(argv.indexOf("--ephemeral")).isGreaterThan(execIndex);
    assertThat(argv.indexOf("--skip-git-repo-check")).isGreaterThan(execIndex);
    assertThat(argv.indexOf("--sandbox")).isGreaterThan(execIndex);
    assertThat(argv.get(argv.indexOf("--sandbox") + 1)).isEqualTo("read-only");

    assertThat(count(argv, "service_tier=\"fast\"")).isEqualTo(1);
    assertThat(count(argv, "service_tier=\"default\"")).isEqualTo(0);
    int fastTierIndex = argv.indexOf("service_tier=\"fast\"");
    assertThat(argv.get(fastTierIndex - 1)).isEqualTo("--config");
    assertThat(count(argv, "--enable")).isEqualTo(1);
    int enableIndex = argv.indexOf("--enable");
    assertThat(enableIndex).isGreaterThan(execIndex);
    assertThat(argv.get(enableIndex + 1)).isEqualTo("fast_mode");
    assertThat(count(argv, "--disable")).isEqualTo(DISABLED_TOOLS.split(",").length);

    var disabled = new java.util.ArrayList<String>();
    for (int i = 0; i + 1 < argv.size(); i++) {
      if (argv.get(i).equals("--disable")) disabled.add(argv.get(i + 1));
    }
    assertThat(disabled).containsExactly(DISABLED_TOOLS.split(","));
    assertThat(disabled).doesNotContain("fast_mode");
  }

  @Test
  void oneArgumentConstructorRetainsLegacyProcessRouteAndReturnsValidResponse() throws Exception {
    Path argvLog = temporaryDirectory.resolve("legacy-argv.log");
    Path executable =
        writeFakeExecutable(temporaryDirectory.resolve("fake-codex-legacy"), argvLog, null);

    CodexSubscriptionProfile profile =
        new CodexSubscriptionProfile(executable, "gpt-5.6-luna", "high", Duration.ofSeconds(10));

    StructuredModelResponse response =
        generateAndAssertValid(new CodexSubscriptionStructuredProvider(profile));

    assertThat(response).isNotNull();
    List<String> argv = Files.readAllLines(argvLog, StandardCharsets.UTF_8);

    assertThat(argv.get(0)).isEqualTo("exec");
    assertThat(count(argv, "exec")).isEqualTo(1);
    assertThat(argv)
        .doesNotContain(
            "--ignore-user-config",
            "--no-daemon",
            "--ask-for-approval",
            "never",
            "--disable",
            DISABLED_TOOLS);
    assertThat(argv).doesNotContain("--enable", "fast_mode", "service_tier=\"fast\"");
  }

  private static CodexSubscriptionStructuredProvider fastProvidedMaterialsProvider(
      CodexSubscriptionProfile profile) {
    try {
      Method factory =
          CodexSubscriptionStructuredProvider.class.getMethod(
              "forFastProvidedMaterials", CodexSubscriptionProfile.class);
      Object provider = factory.invoke(null, profile);
      if (!(provider instanceof CodexSubscriptionStructuredProvider typed)) {
        throw new AssertionError("forFastProvidedMaterials returned the wrong provider type");
      }
      return typed;
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing approved factory: CodexSubscriptionStructuredProvider.forFastProvidedMaterials(CodexSubscriptionProfile)",
          missing);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new AssertionError("fast provided-materials factory failed", cause);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("fast provided-materials factory could not be invoked", failure);
    }
  }

  private static StructuredModelResponse generateAndAssertValid(
      CodexSubscriptionStructuredProvider provider) {
    AtomicReference<StructuredModelRawCapture> capture = new AtomicReference<>();
    StructuredModelResponse response = provider.generate(request(), capture::set);

    assertThat(capture.get()).isNotNull();
    assertThat(capture.get().status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE);
    assertThat(new String(capture.get().capturedUtf8().copyToByteArray(), StandardCharsets.UTF_8))
        .isEqualTo("{\"answer\":\"ok\"}");
    return response;
  }

  private static StructuredModelRequest request() {
    return new StructuredModelRequest(
        "ontology-provided-materials",
        "ontology_provided_materials",
        "Return the requested structured result from the provided materials only.",
        ImmutableBytes.copyOf("{\"materials\":[]}".getBytes(StandardCharsets.UTF_8)),
        ImmutableBytes.copyOf(
            "{\"type\":\"object\",\"properties\":{\"answer\":{\"type\":\"string\"}},"
                .concat("\"required\":[\"answer\"],\"additionalProperties\":false}")
                .getBytes(StandardCharsets.UTF_8)),
        4096);
  }

  private static long count(List<String> arguments, String value) {
    return arguments.stream().filter(value::equals).count();
  }

  private static Path writeFakeExecutable(Path executable, Path argvLog, Path expectedCodexHome)
      throws Exception {
    String quotedLog = shellQuote(argvLog.toString());
    StringBuilder script = new StringBuilder();
    script.append("#!/bin/sh\n");
    script.append("set -eu\n");
    script.append("if [ -n \"${OPENAI_API_KEY:-}\" ] || [ -n \"${OPENAI_ADMIN_KEY:-}\" ]; then\n");
    script.append("  exit 81\n");
    script.append("fi\n");
    script.append("if [ -n \"${OPENAI_BASE_URL:-}\" ] || [ -n \"${OPENAI_ORG_ID:-}\" ]; then\n");
    script.append("  exit 82\n");
    script.append("fi\n");
    script.append("if [ -n \"${OPENAI_PROJECT_ID:-}\" ]; then\n");
    script.append("  exit 83\n");
    script.append("fi\n");
    if (expectedCodexHome != null) {
      script
          .append("if [ \"${CODEX_HOME:-}\" != ")
          .append(shellQuote(expectedCodexHome.toString()))
          .append(" ]; then\n");
      script.append("  exit 84\n");
      script.append("fi\n");
    }
    script.append("before_exec=yes\n");
    script.append("for argument do\n");
    script.append("  if [ \"$argument\" = \"exec\" ]; then before_exec=no; fi\n");
    script.append(
        "  if [ \"$argument\" = \"--ignore-user-config\" ] && [ \"$before_exec\" = \"yes\" ]; then\n");
    script.append("    echo 'unexpected argument --ignore-user-config' >&2\n");
    script.append("    exit 2\n");
    script.append("  fi\n");
    script.append("done\n");
    script.append("login=no\n");
    script.append("for argument do\n");
    script.append("  if [ \"$argument\" = \"login\" ]; then login=yes; fi\n");
    script.append("done\n");
    script.append("if [ \"$login\" = \"yes\" ]; then\n");
    script.append("  echo 'Logged in using ChatGPT'\n");
    script.append("  exit 0\n");
    script.append("fi\n");
    script.append(": > ").append(quotedLog).append("\n");
    script.append("for argument do\n");
    script.append("  printf '%s\\n' \"$argument\" >> ").append(quotedLog).append("\n");
    script.append("done\n");
    script.append("output=\"\"\n");
    script.append("while [ \"$#\" -gt 0 ]; do\n");
    script.append("  if [ \"$1\" = \"--output-last-message\" ]; then\n");
    script.append("    output=\"$2\"\n");
    script.append("    shift 2\n");
    script.append("  else\n");
    script.append("    shift\n");
    script.append("  fi\n");
    script.append("done\n");
    script.append("[ -n \"$output\" ]\n");
    script.append("cat >/dev/null\n");
    script.append("printf '%s' '{\"answer\":\"ok\"}' > \"$output\"\n");

    Files.writeString(executable, script.toString(), StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }
    return executable;
  }

  private static String shellQuote(String value) {
    return "'" + value.replace("'", "'\\''") + "'";
  }
}
