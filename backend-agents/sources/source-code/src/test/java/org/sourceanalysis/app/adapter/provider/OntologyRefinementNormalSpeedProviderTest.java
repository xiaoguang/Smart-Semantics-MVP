package org.sourceanalysis.app.adapter.provider;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Captures the normal-speed Codex route without starting a real model request. */
class OntologyRefinementNormalSpeedProviderTest {

  private static final String DISABLED_TOOLS =
      "shell_tool,multi_agent,plugins,apps,browser_use,computer_use,view_image,"
          + "workspace_dependencies,skill_search,hooks,unbounded_connection_retries";

  @TempDir Path temporaryDirectory;

  @Test
  void fastProvidedMaterialsFactoryCapturesExplicitFastRefinementRequest() throws Exception {
    Path codexHome = Files.createDirectory(temporaryDirectory.resolve("fast-codex-home"));
    Path argvLog = temporaryDirectory.resolve("fast-argv.log");
    Path promptLog = temporaryDirectory.resolve("fast-prompt.log");
    Path schemaLog = temporaryDirectory.resolve("fast-schema.json");
    Path authLog = temporaryDirectory.resolve("fast-auth.log");
    Path executable =
        writeFakeExecutable(
            temporaryDirectory.resolve("fake-codex-fast"),
            argvLog,
            promptLog,
            schemaLog,
            authLog,
            codexHome);
    CodexSubscriptionProfile profile =
        new CodexSubscriptionProfile(
            executable, codexHome, "gpt-5.6-luna", "xhigh", Duration.ofSeconds(10));
    StructuredModelRequest request = request();
    AtomicReference<StructuredModelRawCapture> capture = new AtomicReference<>();

    StructuredModelResponse response =
        fastProvidedMaterialsProvider(profile).generate(request, capture::set);

    assertThat(response.responseJson().copyToByteArray())
        .containsExactly("{\"answer\":\"ok\"}".getBytes(StandardCharsets.UTF_8));
    assertThat(capture.get()).isNotNull();
    assertThat(capture.get().status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE);
    assertThat(capture.get().capturedUtf8().copyToByteArray())
        .containsExactly("{\"answer\":\"ok\"}".getBytes(StandardCharsets.UTF_8));

    List<String> argv = Files.readAllLines(argvLog, StandardCharsets.UTF_8);
    int execIndex = argv.indexOf("exec");
    assertThat(execIndex).isGreaterThan(0);
    assertThat(argv.subList(0, execIndex))
        .containsExactly("--no-daemon", "--ask-for-approval", "never");
    assertThat(argv).contains("--ignore-user-config", "--ephemeral", "--skip-git-repo-check");
    assertThat(argv).contains("--sandbox", "read-only", "--model", "gpt-5.6-luna");
    assertThat(configValues(argv))
        .containsExactly(
            "forced_login_method=\"chatgpt\"",
            "model_reasoning_effort=\"xhigh\"",
            "service_tier=\"fast\"");
    assertThat(count(argv, "service_tier=\"fast\"")).isEqualTo(1);
    assertThat(count(argv, "--enable")).isEqualTo(1);
    int enableIndex = argv.indexOf("--enable");
    assertThat(enableIndex).isGreaterThan(execIndex);
    assertThat(argv.get(enableIndex + 1)).isEqualTo("fast_mode");
    assertThat(argv).doesNotContain("service_tier=\"default\"");
    assertThat(disabledFeatures(argv)).containsExactly(DISABLED_TOOLS.split(","));
    assertThat(disabledFeatures(argv)).doesNotContain("fast_mode");

    assertThat(Files.readString(promptLog, StandardCharsets.UTF_8))
        .isEqualTo(request.presentedPrompt());
    assertThat(Files.readAllBytes(schemaLog))
        .containsExactly(request.outputJsonSchema().copyToByteArray());
    assertThat(Files.readString(authLog, StandardCharsets.UTF_8)).isEqualTo("chatgpt-no-api");
  }

  @Test
  void refinementMaterialsFactoryCapturesExplicitNormalSpeedAndProvidedMaterialsRequest()
      throws Exception {
    Path codexHome = Files.createDirectory(temporaryDirectory.resolve("refinement-codex-home"));
    Path argvLog = temporaryDirectory.resolve("refinement-argv.log");
    Path promptLog = temporaryDirectory.resolve("refinement-prompt.log");
    Path schemaLog = temporaryDirectory.resolve("refinement-schema.json");
    Path authLog = temporaryDirectory.resolve("refinement-auth.log");
    Path executable =
        writeFakeExecutable(
            temporaryDirectory.resolve("fake-codex-refinement"),
            argvLog,
            promptLog,
            schemaLog,
            authLog,
            codexHome);
    CodexSubscriptionProfile profile =
        new CodexSubscriptionProfile(
            executable, codexHome, "gpt-5.6-luna", "xhigh", Duration.ofSeconds(10));
    StructuredModelRequest request = request();

    StructuredModelResponse response =
        refinementMaterialsProvider(profile).generate(request);

    assertThat(response.responseJson().copyToByteArray())
        .containsExactly("{\"answer\":\"ok\"}".getBytes(StandardCharsets.UTF_8));
    List<String> argv = Files.readAllLines(argvLog, StandardCharsets.UTF_8);
    int execIndex = argv.indexOf("exec");
    assertThat(execIndex).isGreaterThan(0);
    assertThat(argv.subList(0, execIndex))
        .containsExactly("--no-daemon", "--ask-for-approval", "never");
    assertThat(argv).contains("--ignore-user-config", "--ephemeral", "--skip-git-repo-check");
    assertThat(argv).contains("--sandbox", "read-only", "--model", "gpt-5.6-luna");
    assertThat(configValues(argv))
        .contains(
            "forced_login_method=\"chatgpt\"",
            "model_reasoning_effort=\"xhigh\"",
            "service_tier=\"default\"");
    List<String> disabled = disabledFeatures(argv);
    assertThat(disabled).contains("fast_mode");
    assertThat(disabled).containsAll(List.of(DISABLED_TOOLS.split(",")));
    assertThat(argv)
        .doesNotContain(
            "service_tier=\"fast\"", "features.fast_mode=true", "fast_mode=true");

    assertThat(Files.readString(promptLog, StandardCharsets.UTF_8))
        .isEqualTo(request.presentedPrompt());
    assertThat(Files.readAllBytes(schemaLog))
        .containsExactly(request.outputJsonSchema().copyToByteArray());
    assertThat(Files.readString(authLog, StandardCharsets.UTF_8)).isEqualTo("chatgpt-no-api");
  }

  private static StructuredModelRequest request() {
    return new StructuredModelRequest(
        "ontology-refinement-normal-speed",
        "ONTOLOGY_REFINEMENT",
        "REFINEMENT_PROMPT_MARKER: use the provided materials only.",
        ImmutableBytes.copyOf(
            "{\"materials\":[{\"taskRef\":\"synthetic-refinement-task\"}]}"
                .getBytes(StandardCharsets.UTF_8)),
        ImmutableBytes.copyOf(
            "{\"type\":\"object\",\"properties\":{\"answer\":{\"type\":\"string\"}},"
                .concat("\"required\":[\"answer\"],\"additionalProperties\":false}")
                .getBytes(StandardCharsets.UTF_8)),
        4096);
  }

  private static List<String> configValues(List<String> argv) {
    List<String> values = new ArrayList<>();
    for (int index = 0; index + 1 < argv.size(); index++) {
      if ("--config".equals(argv.get(index)) || "-c".equals(argv.get(index))) {
        values.add(argv.get(index + 1));
      }
    }
    return values;
  }

  private static List<String> disabledFeatures(List<String> argv) {
    List<String> values = new ArrayList<>();
    for (int index = 0; index + 1 < argv.size(); index++) {
      if ("--disable".equals(argv.get(index))) {
        values.add(argv.get(index + 1));
      }
    }
    return values;
  }

  private static long count(List<String> arguments, String value) {
    return arguments.stream().filter(value::equals).count();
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

  private static CodexSubscriptionStructuredProvider refinementMaterialsProvider(
      CodexSubscriptionProfile profile) {
    try {
      Method factory =
          CodexSubscriptionStructuredProvider.class.getMethod(
              "forRefinementMaterials", CodexSubscriptionProfile.class);
      Object provider = factory.invoke(null, profile);
      if (!(provider instanceof CodexSubscriptionStructuredProvider typed)) {
        throw new AssertionError("forRefinementMaterials returned the wrong provider type");
      }
      return typed;
    } catch (NoSuchMethodException missing) {
      throw new AssertionError(
          "missing approved factory: CodexSubscriptionStructuredProvider.forRefinementMaterials(CodexSubscriptionProfile)",
          missing);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) {
        throw runtime;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new AssertionError("refinement materials factory failed", cause);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("refinement materials factory could not be invoked", failure);
    }
  }

  private static Path writeFakeExecutable(
      Path executable,
      Path argvLog,
      Path promptLog,
      Path schemaLog,
      Path authLog,
      Path expectedCodexHome)
      throws Exception {
    String quotedArgv = shellQuote(argvLog.toString());
    String quotedPrompt = shellQuote(promptLog.toString());
    String quotedSchema = shellQuote(schemaLog.toString());
    String quotedAuth = shellQuote(authLog.toString());
    String quotedHome = shellQuote(expectedCodexHome.toString());
    String script =
        """
        #!/bin/sh
        set -eu
        if [ -n "${OPENAI_API_KEY:-}" ] || [ -n "${OPENAI_ADMIN_KEY:-}" ]; then exit 81; fi
        if [ -n "${OPENAI_BASE_URL:-}" ] || [ -n "${OPENAI_ORG_ID:-}" ]; then exit 82; fi
        if [ -n "${OPENAI_PROJECT_ID:-}" ]; then exit 83; fi
        if [ "${CODEX_HOME:-}" != __CODEX_HOME__ ]; then exit 84; fi
        if [ "$1" = "login" ]; then
          [ "$2" = "status" ] || exit 85
          printf 'chatgpt-no-api' > __AUTH_LOG__
          printf 'Logged in using ChatGPT\n'
          exit 0
        fi
        : > __ARGV_LOG__
        schema=''
        output=''
        while [ "$#" -gt 0 ]; do
          printf '%s\n' "$1" >> __ARGV_LOG__
          if [ "$1" = "--output-schema" ]; then schema="$2"; fi
          if [ "$1" = "--output-last-message" ]; then output="$2"; fi
          shift
        done
        [ -n "$schema" ] && cat "$schema" > __SCHEMA_LOG__
        [ -n "$output" ]
        cat > __PROMPT_LOG__
        printf '{"answer":"ok"}' > "$output"
        """
            .replace("__CODEX_HOME__", quotedHome)
            .replace("__AUTH_LOG__", quotedAuth)
            .replace("__ARGV_LOG__", quotedArgv)
            .replace("__SCHEMA_LOG__", quotedSchema)
            .replace("__PROMPT_LOG__", quotedPrompt);
    Files.writeString(executable, script, StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }
    return executable;
  }

  private static String shellQuote(String value) {
    return "'" + value.replace("'", "'\\''") + "'";
  }
}
