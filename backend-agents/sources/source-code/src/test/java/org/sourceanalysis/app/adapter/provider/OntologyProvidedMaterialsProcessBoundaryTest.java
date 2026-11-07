package org.sourceanalysis.app.adapter.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Bounded local process contracts for the provided-materials transport route. */
class OntologyProvidedMaterialsProcessBoundaryTest {

  private static final int MAX_PROVIDED_MATERIALS_PROMPT_CHARS = 1_048_576;
  private static final ImmutableBytes SCHEMA =
      ImmutableBytes.copyOf("{\"type\":\"object\"}".getBytes(StandardCharsets.UTF_8));

  @TempDir Path temporaryDirectory;

  @Test
  void rejectsAnOversizedUtf16PromptBeforeStartingProvidedMaterialsProcess() throws Exception {
    Path marker = temporaryDirectory.resolve("must-not-start");
    Path executable = writeScript("fake-codex-reject", "printf started > " + shellQuote(marker));
    String sourceMarker = "SOURCE_MATERIAL_MUST_NOT_APPEAR";
    String prompt = sourceMarker + "_FULL_PROMPT_" + "x".repeat(1_048_574) + "\uD83D\uDE00";
    assertThat(prompt.length()).isGreaterThan(MAX_PROVIDED_MATERIALS_PROMPT_CHARS);

    Throwable thrown =
        catchThrowable(
            () ->
                new ProcessCodexSubscriptionCommand(true)
                    .execute(profile(executable), prompt, SCHEMA));

    assertThat(thrown).isInstanceOf(StructuredModelProviderFailure.class);
    StructuredModelProviderFailure failure = (StructuredModelProviderFailure) thrown;
    assertThat(failure.reasonCode()).isEqualTo("UNKNOWN");
    assertThat(failure.requestStarted()).isFalse();
    assertThat(failure.requestEnded()).isFalse();
    assertThat(failure.getMessage())
        .doesNotContain(sourceMarker, "FULL_PROMPT", "\uD83D\uDE00");
    assertThat(Files.exists(marker)).isFalse();
  }

  @Test
  void acceptsExactProvidedMaterialsLimitAndPreservesLegacyOversizedRoute() throws Exception {
    Path executable =
        writeScript(
            "fake-codex-accept",
            """
            set -eu
            output=""
            while [ "$#" -gt 0 ]; do
              if [ "$1" = "--output-last-message" ]; then
                output="$2"
                shift 2
              else
                shift
              fi
            done
            cat >/dev/null
            [ -n "$output" ]
            printf '{"answer":"ok"}' > "$output"
            """);
    String exact = "x".repeat(MAX_PROVIDED_MATERIALS_PROMPT_CHARS - 2) + "\uD83D\uDE00";
    String oversized = "x".repeat(MAX_PROVIDED_MATERIALS_PROMPT_CHARS - 1) + "\uD83D\uDE00";
    assertThat(exact.length()).isEqualTo(MAX_PROVIDED_MATERIALS_PROMPT_CHARS);
    assertThat(oversized.length()).isGreaterThan(MAX_PROVIDED_MATERIALS_PROMPT_CHARS);

    ImmutableBytes providedResponse =
        new ProcessCodexSubscriptionCommand(true).execute(profile(executable), exact, SCHEMA);
    ImmutableBytes legacyResponse =
        new ProcessCodexSubscriptionCommand().execute(profile(executable), oversized, SCHEMA);

    assertThat(providedResponse.copyToByteArray())
        .containsExactly("{\"answer\":\"ok\"}".getBytes(StandardCharsets.UTF_8));
    assertThat(legacyResponse.copyToByteArray())
        .containsExactly("{\"answer\":\"ok\"}".getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void keepsBoundedProvidedMaterialsDiagnosticPrefixAndTailPrivate() throws Exception {
    Path executable =
        writeScript(
            "fake-codex-long-diagnostic",
            """
            set -eu
            i=0
            printf 'STDOUT_START'
            while [ "$i" -lt 5000 ]; do printf 's'; i=$((i + 1)); done
            printf 'STDOUT_TAIL_TOKEN\\n'
            i=0
            printf 'STDERR_START' >&2
            while [ "$i" -lt 5000 ]; do printf 'e' >&2; i=$((i + 1)); done
            printf 'STDERR_TAIL_TOKEN\\n' >&2
            exit 23
            """);

    Throwable thrown =
        catchThrowable(
            () ->
                new ProcessCodexSubscriptionCommand(true)
                    .execute(profile(executable), "bounded diagnostic prompt", SCHEMA));

    assertThat(thrown).isInstanceOf(StructuredModelProviderFailure.class);
    StructuredModelProviderFailure failure = (StructuredModelProviderFailure) thrown;
    assertThat(failure.reasonCode()).isEqualTo("UNKNOWN");
    assertThat(failure.requestStarted()).isTrue();
    assertThat(failure.requestEnded()).isTrue();
    assertThat(failure.getMessage())
        .isEqualTo("CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN")
        .doesNotContain("STDERR_TAIL_TOKEN", "STDOUT_TAIL_TOKEN");
    ImmutableBytes diagnostic = failure.rawResponse().orElseThrow();
    String privateDiagnostic = new String(diagnostic.copyToByteArray(), StandardCharsets.UTF_8);
    assertThat(diagnostic.size()).isLessThanOrEqualTo(16_384);
    assertThat(privateDiagnostic)
        .contains("STDOUT_START", "STDOUT_TAIL_TOKEN", "STDERR_START", "STDERR_TAIL_TOKEN");
  }

  @Test
  void prefersARealPartialResponseOverProvidedMaterialsDiagnosticLogs() throws Exception {
    byte[] partial = "{\"partial\":true,\"marker\":\"REAL_RESPONSE\"}".getBytes(StandardCharsets.UTF_8);
    Path executable =
        writeScript(
            "fake-codex-partial-response",
            """
            set -eu
            output=""
            while [ "$#" -gt 0 ]; do
              if [ "$1" = "--output-last-message" ]; then
                output="$2"
                shift 2
              else
                shift
              fi
            done
            cat >/dev/null
            printf '{"partial":true,"marker":"REAL_RESPONSE"}' > "$output"
            printf 'STDOUT_DIAGNOSTIC_MUST_NOT_WIN\\n'
            printf 'STDERR_DIAGNOSTIC_MUST_NOT_WIN\\n' >&2
            exit 19
            """);

    Throwable thrown =
        catchThrowable(
            () ->
                new ProcessCodexSubscriptionCommand(true)
                    .execute(profile(executable), "partial response prompt", SCHEMA));

    assertThat(thrown).isInstanceOf(StructuredModelProviderFailure.class);
    StructuredModelProviderFailure failure = (StructuredModelProviderFailure) thrown;
    assertThat(failure.reasonCode()).isEqualTo("UNKNOWN");
    assertThat(failure.requestStarted()).isTrue();
    assertThat(failure.requestEnded()).isTrue();
    assertThat(failure.rawResponse()).hasValue(ImmutableBytes.copyOf(partial));
    assertThat(failure.getMessage())
        .isEqualTo("CODEX_SUBSCRIPTION_EXECUTION_FAILED:UNKNOWN")
        .doesNotContain("STDOUT_DIAGNOSTIC_MUST_NOT_WIN", "STDERR_DIAGNOSTIC_MUST_NOT_WIN");
  }

  private CodexSubscriptionProfile profile(Path executable) {
    return new CodexSubscriptionProfile(
        executable, "gpt-5.6-luna", "xhigh", Duration.ofSeconds(10));
  }

  private Path writeScript(String name, String body) throws Exception {
    Path executable = temporaryDirectory.resolve(name);
    Files.writeString(executable, "#!/bin/sh\n" + body + "\n", StandardCharsets.UTF_8);
    if (!executable.toFile().setExecutable(true, true)) {
      throw new IllegalStateException("TEST_EXECUTABLE_PERMISSION_NOT_SET");
    }
    return executable;
  }

  private static String shellQuote(Path path) {
    return "'" + path.toString().replace("'", "'\\''") + "'";
  }
}
