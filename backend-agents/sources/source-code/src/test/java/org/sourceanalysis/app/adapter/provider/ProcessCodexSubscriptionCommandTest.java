package org.sourceanalysis.app.adapter.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Guards the process boundary's safe failure classification without invoking Codex. */
class ProcessCodexSubscriptionCommandTest {

  @TempDir Path temporaryDirectory;

  @Test
  void observesActualNormalRefinementBytesAndArgumentsWithoutChangingTheProcessReply()
      throws Exception {
    Path captureDirectory = Files.createDirectory(temporaryDirectory.resolve("wire-capture"));
    String script =
        """
        set -eu
        if [ "$1" = "--version" ]; then printf 'codex-cli 0.1.0-fake'; exit 0; fi
        capture=%s
        count=0
        if [ -f "$capture/count" ]; then count=$(cat "$capture/count"); fi
        count=$((count + 1))
        printf '%%s' "$count" > "$capture/count"
        mkdir "$capture/$count"
        printf '%%s\\n' "$@" > "$capture/$count/argv"
        pwd > "$capture/$count/cwd"
        schema=""
        output=""
        while [ "$#" -gt 0 ]; do
          case "$1" in
            --output-schema) schema="$2"; shift 2 ;;
            --output-last-message) output="$2"; shift 2 ;;
            *) shift ;;
          esac
        done
        cp "$schema" "$capture/$count/schema"
        cat > "$capture/$count/stdin"
        printf ' { "answer" : "雪" }\\n' > "$output"
        printf 'SUCCESS_STDOUT\\n'
        printf 'SUCCESS_STDERR\\n' >&2
        """.formatted(shellQuote(captureDirectory));
    Path executable = writeObservationScript("fake-codex-wire", script);
    CodexSubscriptionProfile profile =
        new CodexSubscriptionProfile(executable, "gpt-5.6-luna", "low", Duration.ofSeconds(10));
    String prompt = "原样材料：雪😀\nrequest body";
    byte[] schemaBytes = "{ \"type\" : \"object\" }\n".getBytes(StandardCharsets.UTF_8);
    ImmutableBytes schema = ImmutableBytes.copyOf(schemaBytes);
    byte[] expectedResponse = " { \"answer\" : \"雪\" }\n".getBytes(StandardCharsets.UTF_8);
    List<Object> records = new ArrayList<>();

    ImmutableBytes unobserved =
        new ProcessCodexSubscriptionCommand(ProcessCodexSubscriptionCommand.Mode.NORMAL_REFINEMENT)
            .execute(profile, prompt, schema);
    ImmutableBytes observed =
        observingCommand(records::add).execute(profile, prompt, schema);

    assertThat(unobserved.copyToByteArray()).containsExactly(expectedResponse);
    assertThat(observed).isEqualTo(unobserved);
    assertThat(records).hasSize(2);
    ObjectNode request = observation(records.get(0)).withObject("/details");
    ObjectNode outcome = observation(records.get(1)).withObject("/details");
    assertThat(Files.readAllBytes(captureDirectory.resolve("1/stdin")))
        .containsExactly(prompt.getBytes(StandardCharsets.UTF_8));
    assertThat(Files.readAllBytes(captureDirectory.resolve("2/stdin")))
        .containsExactly(prompt.getBytes(StandardCharsets.UTF_8));
    assertThat(Files.readAllBytes(captureDirectory.resolve("2/schema")))
        .containsExactly(schemaBytes);
    assertThat(request.path("stdinUtf8Bytes").asLong())
        .isEqualTo(prompt.getBytes(StandardCharsets.UTF_8).length);
    assertThat(request.path("stdinSha256").asText())
        .isEqualTo(sha256(prompt.getBytes(StandardCharsets.UTF_8)));
    assertThat(request.path("schemaUtf8Bytes").asLong()).isEqualTo(schemaBytes.length);
    assertThat(request.path("schemaSha256").asText()).isEqualTo(sha256(schemaBytes));
    List<String> actualArgv = new ArrayList<>();
    actualArgv.add(executable.toString());
    actualArgv.addAll(Files.readAllLines(captureDirectory.resolve("2/argv")));
    List<String> recordedArgv = new ArrayList<>();
    request.path("argv").forEach(argument -> recordedArgv.add(argument.asText()));
    assertThat(recordedArgv).containsExactlyElementsOf(actualArgv);
    assertThat(recordedArgv)
        .contains("service_tier=\"default\"", "fast_mode", "--disable", "--ignore-user-config")
        .doesNotContain("--json", "--enable", "service_tier=\"fast\"");
    assertThat(recordedArgv.get(recordedArgv.indexOf("fast_mode") - 1)).isEqualTo("--disable");
    assertThat(request.path("cwd").asText())
        .isEqualTo(Files.readString(captureDirectory.resolve("2/cwd")).strip());
    assertThat(normalizedArguments(Files.readAllLines(captureDirectory.resolve("1/argv"))))
        .containsExactlyElementsOf(
            normalizedArguments(Files.readAllLines(captureDirectory.resolve("2/argv"))));
    assertThat(request.path("model").asText()).isEqualTo("gpt-5.6-luna");
    assertThat(request.path("reasoningEffort").asText()).isEqualTo("low");
    assertThat(request.path("serviceTier").asText()).isEqualTo("default");
    assertThat(request.path("fastMode").asBoolean()).isFalse();
    assertThat(request.path("launcher").path("sha256").asText())
        .isEqualTo(sha256(Files.readAllBytes(executable)));
    assertThat(outcome.path("requestStarted").asBoolean()).isTrue();
    assertThat(outcome.path("requestEnded").asBoolean()).isTrue();
    assertThat(outcome.path("exitCode").asInt(-1)).isZero();
    assertThat(outcome.path("pid").asLong()).isPositive();
    assertThat(outcome.path("response").path("actualBytes").asLong())
        .isEqualTo(expectedResponse.length);
    assertThat(outcome.path("response").path("sha256").asText())
        .isEqualTo(sha256(expectedResponse));
    assertThat(outcome.path("response").path("sha256Scope").asText()).isEqualTo("FULL");
    assertThat(decodedStream(outcome.path("stdout"))).isEqualTo("SUCCESS_STDOUT\n");
    assertThat(decodedStream(outcome.path("stderr"))).isEqualTo("SUCCESS_STDERR\n");
    assertThat(outcome.path("stdout").path("truncated").asBoolean()).isFalse();
    assertThat(outcome.path("stderr").path("truncated").asBoolean()).isFalse();
    assertThat(outcome.path("stdout").path("sha256Scope").asText()).isEqualTo("FULL");
    assertThat(outcome.path("stdout").path("sha256").asText())
        .isEqualTo(sha256("SUCCESS_STDOUT\n".getBytes(StandardCharsets.UTF_8)));
    assertThat(request.toString()).doesNotContain(prompt);
    request.put("stdinSha256", "mutated-copy");
    assertThat(observation(records.get(0)).path("details").path("stdinSha256").asText())
        .isEqualTo(sha256(prompt.getBytes(StandardCharsets.UTF_8)));
  }

  @Test
  void preservesFailureClassificationsAndActualProcessStatesInObservations() throws Exception {
    assertObservedFailure(
        "nonzero", "cat >/dev/null\nprintf 'private stderr' >&2\nexit 19", "UNKNOWN", true, true, 19);
    assertObservedFailure("missing-output", "cat >/dev/null\nexit 0", "UNKNOWN", true, true, 0);
    assertObservedFailure("not-started", null, "UNKNOWN", false, false, null);
    assertObservedFailure(
        "timeout", "cat >/dev/null\nexec sleep 5", "REQUEST_TIMEOUT", true, true, null);
  }

  @Test
  void timesOutWhenTheChildDoesNotReadStandardInput() throws Exception {
    Path executable = writeObservationScript("fake-codex-unread-stdin", """
        if [ "$1" = "--version" ]; then printf 'codex-cli 0.1.0-fake'; exit 0; fi
        exec /bin/sleep 3
        """);
    CodexSubscriptionProfile profile = new CodexSubscriptionProfile(
        executable, "gpt-5.6-luna", "low", Duration.ofMillis(200));
    List<CodexSubscriptionCallRecord> records = new ArrayList<>();
    var command = new ProcessCodexSubscriptionCommand(
        ProcessCodexSubscriptionCommand.Mode.FAST_PROVIDED_MATERIALS, records::add);
    String prompt = "x".repeat(768 * 1024);
    ImmutableBytes schema = ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8));

    long startedAt = System.nanoTime();
    Throwable thrown = catchThrowable(() -> command.execute(profile, prompt, schema));
    Duration elapsed = Duration.ofNanos(System.nanoTime() - startedAt);

    assertThat(thrown).isInstanceOfSatisfying(StructuredModelProviderFailure.class, failure -> {
      assertThat(failure.reasonCode()).isEqualTo("REQUEST_TIMEOUT");
      assertThat(failure.requestStarted()).isTrue();
      assertThat(failure.requestEnded()).isTrue();
    });
    assertThat(elapsed).isLessThan(Duration.ofSeconds(2));
    assertThat(records).hasSize(2);
    ObjectNode outcome = records.get(1).toJson().withObject("/details");
    assertThat(outcome.path("reasonCode").asText()).isEqualTo("REQUEST_TIMEOUT");
    assertThat(outcome.path("requestStarted").asBoolean()).isTrue();
    assertThat(outcome.path("requestEnded").asBoolean()).isTrue();
  }

  @Test
  void recordsTheSameInterruptedProcessStateThatTheBusinessFailureReports() throws Exception {
    Path startedMarker = temporaryDirectory.resolve("interrupted-started");
    Path executable =
        writeObservationScript(
            "fake-codex-interrupted",
            "cat >/dev/null\nprintf started > " + shellQuote(startedMarker) + "\nexec sleep 5");
    List<Object> records = new ArrayList<>();
    ProcessCodexSubscriptionCommand command = observingCommand(records::add);
    CodexSubscriptionProfile profile =
        new CodexSubscriptionProfile(executable, "gpt-5.6-luna", "low", Duration.ofSeconds(10));
    AtomicReference<Throwable> caught = new AtomicReference<>();
    AtomicBoolean interruptPreserved = new AtomicBoolean();
    Thread worker =
        new Thread(
            () -> {
              caught.set(
                  catchThrowable(
                      () ->
                          command.execute(
                              profile,
                              "interrupt fixture",
                              ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8)))));
              interruptPreserved.set(Thread.currentThread().isInterrupted());
            },
            "fake-codex-interruption-observation");
    worker.start();
    try {
      long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
      while (!Files.exists(startedMarker) && System.nanoTime() < deadline) {
        Thread.sleep(10);
      }
      assertThat(Files.exists(startedMarker)).isTrue();
      worker.interrupt();
      worker.join(5_000);
      assertThat(worker.isAlive()).isFalse();
    } finally {
      if (worker.isAlive()) {
        worker.interrupt();
        worker.join(5_000);
      }
    }

    assertThat(caught.get()).isInstanceOf(StructuredModelProviderFailure.class);
    StructuredModelProviderFailure failure = (StructuredModelProviderFailure) caught.get();
    assertThat(failure.requestStarted()).isTrue();
    assertThat(interruptPreserved).isTrue();
    assertThat(records).hasSize(2);
    ObjectNode outcome = observation(records.get(1)).withObject("/details");
    assertThat(outcome.path("requestStarted").asBoolean()).isEqualTo(failure.requestStarted());
    assertThat(outcome.path("requestEnded").asBoolean()).isEqualTo(failure.requestEnded());
    assertThat(outcome.path("reasonCode").asText()).isEqualTo(failure.reasonCode());
  }

  private void assertObservedFailure(
      String name,
      String script,
      String expectedReason,
      boolean started,
      boolean ended,
      Integer expectedExit)
      throws Exception {
    Path executable =
        script == null
            ? temporaryDirectory.resolve("absent-codex")
            : writeObservationScript("fake-codex-observed-" + name, script);
    List<Object> records = new ArrayList<>();
    CodexSubscriptionProfile profile =
        new CodexSubscriptionProfile(
            executable,
            "gpt-5.6-luna",
            "low",
            "timeout".equals(name) ? Duration.ofMillis(100) : Duration.ofSeconds(5));
    Throwable thrown =
        catchThrowable(
            () ->
                observingCommand(records::add)
                    .execute(
                        profile,
                        "neutral failure fixture",
                        ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8))));
    assertThat(thrown).isInstanceOf(StructuredModelProviderFailure.class);
    StructuredModelProviderFailure failure = (StructuredModelProviderFailure) thrown;
    assertThat(failure.reasonCode()).as(name).isEqualTo(expectedReason);
    assertThat(failure.requestStarted()).as(name).isEqualTo(started);
    assertThat(failure.requestEnded()).as(name).isEqualTo(ended);
    assertThat(failure.getMessage()).doesNotContain("private stderr");
    assertThat(records).as(name).hasSize(2);
    ObjectNode outcome = observation(records.get(1)).withObject("/details");
    assertThat(outcome.path("requestStarted").asBoolean()).as(name).isEqualTo(started);
    assertThat(outcome.path("requestEnded").asBoolean()).as(name).isEqualTo(ended);
    assertThat(outcome.path("reasonCode").asText()).as(name).isEqualTo(expectedReason);
    if (expectedExit != null) {
      assertThat(outcome.path("exitCode").asInt(-1)).as(name).isEqualTo(expectedExit);
    }
    if (!started) {
      assertThat(outcome.path("pid").isNull()).isTrue();
      assertThat(outcome.path("exitCode").isNull()).isTrue();
    }
  }

  @Test
  void usesTheExplicitCodexHomeForChatgptAndStripsInheritedApiKeyAuthentication() throws Exception {
    Path codexHome = Files.createDirectory(temporaryDirectory.resolve("pro-home"));
    Path executable = temporaryDirectory.resolve("fake-codex-isolated");
    Files.writeString(
        executable,
        """
        #!/bin/sh
        if [ "$CODEX_HOME" != "$EXPECTED_CODEX_HOME" ]; then
          exit 71
        fi
        if [ -n "$OPENAI_API_KEY" ]; then
          exit 72
        fi
        if [ "$1" = "login" ]; then
          [ "$2" = "status" ] || exit 73
          echo 'Logged in using ChatGPT'
          exit 0
        fi
        output=""
        forced=""
        while [ "$#" -gt 0 ]; do
          if [ "$1" = "--output-last-message" ]; then
            output="$2"
            shift 2
          else
            case "$1" in
              forced_login_method=*chatgpt*) forced="yes" ;;
            esac
            shift
          fi
        done
        [ "$forced" = "yes" ] || exit 74
        cat >/dev/null
        printf '{"answer":"ok"}' > "$output"
        """,
        StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }
    Path marker = temporaryDirectory.resolve("isolated-command-result.txt");
    String classPath = System.getProperty("surefire.test.class.path");
    assertThat(classPath).isNotBlank();
    ProcessBuilder helperBuilder =
        new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp",
                classPath,
                CodexSubscriptionIsolationProbe.class.getName(),
                executable.toString(),
                codexHome.toString(),
                marker.toString())
            .redirectErrorStream(true)
            .redirectOutput(temporaryDirectory.resolve("isolation-probe.log").toFile());
    helperBuilder.environment().put("OPENAI_API_KEY", "must-not-reach-subscription-process");
    helperBuilder.environment().put("EXPECTED_CODEX_HOME", codexHome.toString());
    Path probeLog = temporaryDirectory.resolve("isolation-probe.log");
    helperBuilder.redirectOutput(probeLog.toFile());
    Process helper = helperBuilder.start();
    helper.getOutputStream().close();
    assertThat(helper.waitFor(10, TimeUnit.SECONDS)).isTrue();

    assertThat(helper.exitValue()).as(Files.readString(probeLog, StandardCharsets.UTF_8)).isZero();
    assertThat(Files.readString(marker, StandardCharsets.UTF_8)).isEqualTo("PASS");
  }

  @Test
  void returnsTheStructuredOutputProducedByALoggedInCliProcessWithoutInvokingALiveModel()
      throws Exception {
    Path executable = temporaryDirectory.resolve("fake-codex-success");
    Files.writeString(
        executable,
        """
        #!/bin/sh
        if [ "$1" = "login" ]; then
          echo 'Logged in using ChatGPT'
          exit 0
        fi
        output=""
        while [ "$#" -gt 0 ]; do
          if [ "$1" = "--output-last-message" ]; then
            output="$2"
            shift 2
          else
            shift
          fi
        done
        if [ -z "$output" ]; then
          exit 41
        fi
        cat >/dev/null
        printf '{"answer":"ok"}' > "$output"
        """,
        StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }

    ProcessCodexSubscriptionCommand command = new ProcessCodexSubscriptionCommand();
    CodexSubscriptionProfile profile =
        new CodexSubscriptionProfile(executable, "gpt-5.6-luna", "high", Duration.ofSeconds(10));
    command.preflight(profile);
    ImmutableBytes response =
        command.execute(
            profile,
            "only structured output",
            ImmutableBytes.copyOf("{\"type\":\"object\"}".getBytes(StandardCharsets.UTF_8)));

    assertThat(new String(response.copyToByteArray(), StandardCharsets.UTF_8))
        .isEqualTo("{\"answer\":\"ok\"}");
  }

  @Test
  void treatsFreeTextStderrAsUnknownWhileKeepingItsSensitiveContentPrivate() throws Exception {
    Path executable = temporaryDirectory.resolve("fake-codex");
    Files.writeString(
        executable,
        """
        #!/bin/sh
        if [ "$1" = "login" ]; then
          echo 'Logged in using ChatGPT'
          exit 0
        fi
        echo 'model gpt-5.6-luna is unavailable; token=not-for-output' >&2
        exit 23
        """,
        StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }

    assertThatThrownBy(
            () ->
                new ProcessCodexSubscriptionCommand()
                    .execute(
                        new CodexSubscriptionProfile(
                            executable, "gpt-5.6-luna", "high", Duration.ofSeconds(2)),
                        "untrusted prompt",
                        ImmutableBytes.copyOf(
                            "{\"type\":\"object\"}".getBytes(StandardCharsets.UTF_8))))
        .isInstanceOf(StructuredModelProviderFailure.class)
        .satisfies(
            failure -> {
              StructuredModelProviderFailure classified = (StructuredModelProviderFailure) failure;
              assertThat(classified.reasonCode()).isEqualTo("UNKNOWN");
              assertThat(classified.requestStarted()).isTrue();
              assertThat(classified.requestEnded()).isTrue();
              assertThat(classified.getMessage())
                  .isEqualTo("CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN")
                  .doesNotContain("not-for-output", "token=");
            });
  }

  @Test
  void treatsFreeTextStandardOutputAsUnknownWithoutSurfacingItsRawText() throws Exception {
    Path executable = temporaryDirectory.resolve("fake-codex-stdout");
    Files.writeString(
        executable,
        """
        #!/bin/sh
        if [ "$1" = "login" ]; then
          echo 'Logged in using ChatGPT'
          exit 0
        fi
        echo 'model gpt-5.6-luna is unavailable; token=not-for-output'
        exit 23
        """,
        StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }

    assertThatThrownBy(
            () ->
                new ProcessCodexSubscriptionCommand()
                    .execute(
                        new CodexSubscriptionProfile(
                            executable, "gpt-5.6-luna", "high", Duration.ofSeconds(2)),
                        "untrusted prompt",
                        ImmutableBytes.copyOf(
                            "{\"type\":\"object\"}".getBytes(StandardCharsets.UTF_8))))
        .isInstanceOf(StructuredModelProviderFailure.class)
        .satisfies(
            failure -> {
              StructuredModelProviderFailure classified = (StructuredModelProviderFailure) failure;
              assertThat(classified.reasonCode()).isEqualTo("UNKNOWN");
              assertThat(classified.requestStarted()).isTrue();
              assertThat(classified.requestEnded()).isTrue();
              assertThat(classified.getMessage())
                  .isEqualTo("CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN")
                  .doesNotContain("not-for-output", "token=");
            });
  }

  @Test
  void doesNotInferProviderCapacityFromFreeTextStderr() throws Exception {
    Path executable = temporaryDirectory.resolve("fake-codex-capacity");
    Files.writeString(
        executable,
        """
        #!/bin/sh
        if [ "$1" = "login" ]; then
          echo 'Logged in using ChatGPT'
          exit 0
        fi
        echo 'Selected model is at capacity. Please try a different model.' >&2
        exit 1
        """,
        StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }

    assertThatThrownBy(
            () ->
                new ProcessCodexSubscriptionCommand()
                    .execute(
                        new CodexSubscriptionProfile(
                            executable, "gpt-5.6-luna", "high", Duration.ofSeconds(2)),
                        "untrusted prompt",
                        ImmutableBytes.copyOf(
                            "{\"type\":\"object\"}".getBytes(StandardCharsets.UTF_8))))
        .isInstanceOf(StructuredModelProviderFailure.class)
        .satisfies(
            failure -> {
              StructuredModelProviderFailure classified = (StructuredModelProviderFailure) failure;
              assertThat(classified.getMessage())
                  .isEqualTo("CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN");
              assertThat(classified.reasonCode()).isEqualTo("UNKNOWN");
              assertThat(classified.requestStarted()).isTrue();
              assertThat(classified.requestEnded()).isTrue();
            });
  }

  @Test
  void doesNotMapFreeTextToRetryOrBindingReasonsWithoutExposingCliDiagnostics() throws Exception {
    assertFreeTextFailureIsUnknown("rate limit exceeded; token=private", "rate-limit");
    assertFreeTextFailureIsUnknown(
        "service temporarily unavailable; token=private", "provider-capacity");
    assertFreeTextFailureIsUnknown("quota exhausted; token=private", "quota");
    assertFreeTextFailureIsUnknown(
        "authentication credential unauthorized; token=private", "authentication");
    assertFreeTextFailureIsUnknown(
        "model reasoning output-schema is invalid; token=private", "configuration");
  }

  @Test
  void doesNotInferAnInputContextRejectionFromFreeText() throws Exception {
    Path executable = temporaryDirectory.resolve("fake-codex-context");
    Files.writeString(
        executable,
        "#!/bin/sh\necho 'Input exceeds the maximum context length; token=private' >&2\nexit 1\n",
        StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }

    assertThatThrownBy(
            () ->
                new ProcessCodexSubscriptionCommand()
                    .execute(
                        new CodexSubscriptionProfile(
                            executable, "gpt-5.6-terra", "xhigh", Duration.ofSeconds(2)),
                        "untrusted prompt",
                        ImmutableBytes.copyOf(
                            "{\"type\":\"object\"}".getBytes(StandardCharsets.UTF_8))))
        .isInstanceOf(StructuredModelProviderFailure.class)
        .satisfies(
            failure -> {
              assertThat(((StructuredModelProviderFailure) failure).reasonCode())
                  .isEqualTo("UNKNOWN");
              assertThat(failure.getMessage())
                  .isEqualTo("CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN")
                  .doesNotContain("token=private");
            });
  }

  @Test
  void rejectsAStatusThatReportsApiKeyAuthenticationDespiteExitZero() throws Exception {
    Path executable = temporaryDirectory.resolve("fake-codex-api-login");
    Files.writeString(
        executable,
        "#!/bin/sh\necho 'Logged in using an API key'\nexit 0\n",
        StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }

    assertThatThrownBy(
            () ->
                new ProcessCodexSubscriptionCommand()
                    .preflight(
                        new CodexSubscriptionProfile(
                            executable, "gpt-5.6-luna", "high", Duration.ofSeconds(2))))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("CODEX_SUBSCRIPTION_PREFLIGHT_FAILED");
  }

  static ProcessCodexSubscriptionCommand observingCommand(Consumer<Object> observer)
      throws Exception {
    try {
      Constructor<ProcessCodexSubscriptionCommand> constructor =
          ProcessCodexSubscriptionCommand.class.getDeclaredConstructor(
              ProcessCodexSubscriptionCommand.Mode.class, Consumer.class);
      return constructor.newInstance(ProcessCodexSubscriptionCommand.Mode.NORMAL_REFINEMENT, observer);
    } catch (NoSuchMethodException unavailable) {
      return new ProcessCodexSubscriptionCommand(ProcessCodexSubscriptionCommand.Mode.NORMAL_REFINEMENT);
    }
  }

  static ObjectNode observation(Object record) {
    return CodexSubscriptionStructuredProviderTest.observationJson(record);
  }

  static String sha256(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  static String decodedStream(JsonNode stream) {
    return new String(
        Base64.getDecoder().decode(stream.path("capturedUtf8Base64").asText()),
        StandardCharsets.UTF_8);
  }

  private static List<String> normalizedArguments(List<String> arguments) {
    List<String> normalized = new ArrayList<>(arguments);
    for (int index = 0; index < normalized.size() - 1; index++) {
      if (List.of("--output-schema", "--output-last-message").contains(normalized.get(index))) {
        normalized.set(index + 1, "<temporary-file>");
      }
    }
    return normalized;
  }

  private Path writeObservationScript(String name, String body) throws Exception {
    Path executable = temporaryDirectory.resolve(name);
    Files.writeString(executable, "#!/bin/sh\n" + body + "\n", StandardCharsets.UTF_8);
    assertThat(executable.toFile().setExecutable(true, true)).isTrue();
    return executable;
  }

  private static String shellQuote(Path path) {
    return "'" + path.toString().replace("'", "'\\''") + "'";
  }

  private void assertFreeTextFailureIsUnknown(String diagnostic, String fixtureName)
      throws Exception {
    Path executable = temporaryDirectory.resolve("fake-codex-" + fixtureName);
    Files.writeString(
        executable,
        "#!/bin/sh\n"
            + "if [ \"$1\" = \"login\" ]; then\n"
            + "  echo 'Logged in using ChatGPT'\n"
            + "  exit 0\n"
            + "fi\n"
            + "echo '"
            + diagnostic
            + "' >&2\n"
            + "exit 1\n",
        StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }

    assertThatThrownBy(
            () ->
                new ProcessCodexSubscriptionCommand()
                    .execute(
                        new CodexSubscriptionProfile(
                            executable, "gpt-5.6-terra", "xhigh", Duration.ofSeconds(2)),
                        "untrusted prompt",
                        ImmutableBytes.copyOf(
                            "{\"type\":\"object\"}".getBytes(StandardCharsets.UTF_8))))
        .isInstanceOf(StructuredModelProviderFailure.class)
        .satisfies(
            failure -> {
              StructuredModelProviderFailure classified = (StructuredModelProviderFailure) failure;
              assertThat(classified.getMessage())
                  .isEqualTo("CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN");
              assertThat(classified.reasonCode()).isEqualTo("UNKNOWN");
              assertThat(classified.requestStarted()).isTrue();
              assertThat(classified.requestEnded()).isTrue();
              assertThat(classified.getMessage()).doesNotContain("token=private");
            });
  }
}
