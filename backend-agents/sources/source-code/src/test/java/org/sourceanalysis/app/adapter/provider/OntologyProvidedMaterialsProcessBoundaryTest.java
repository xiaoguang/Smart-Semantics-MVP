package org.sourceanalysis.app.adapter.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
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
  void boundsEachSuccessfulPrivateStreamToItsHeadAndTailAndMarksTheRetainedDigest()
      throws Exception {
    byte[] stdout =
        ("STDOUT_HEAD_雪\n" + "s".repeat(1_100_000) + "\nSTDOUT_TAIL_雪")
            .getBytes(StandardCharsets.UTF_8);
    byte[] stderr =
        ("STDERR_HEAD_雪\n" + "e".repeat(1_100_000) + "\nSTDERR_TAIL_雪")
            .getBytes(StandardCharsets.UTF_8);
    Path stdoutFixture = temporaryDirectory.resolve("stdout-fixture");
    Path stderrFixture = temporaryDirectory.resolve("stderr-fixture");
    Files.write(stdoutFixture, stdout);
    Files.write(stderrFixture, stderr);
    Path executable =
        writeScript(
            "fake-codex-large-success-streams",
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
            printf '{"answer":"ok"}' > "$output"
            cat %s
            cat %s >&2
            """.formatted(shellQuote(stdoutFixture), shellQuote(stderrFixture)));
    List<Object> records = new ArrayList<>();

    ImmutableBytes response =
        ProcessCodexSubscriptionCommandTest.observingCommand(records::add)
            .execute(profile(executable), "bounded observation prompt", SCHEMA);

    assertThat(new String(response.copyToByteArray(), StandardCharsets.UTF_8))
        .isEqualTo("{\"answer\":\"ok\"}");
    assertThat(records).hasSize(2);
    ObjectNode outcome = ProcessCodexSubscriptionCommandTest.observation(records.get(1));
    assertRetainedHeadAndTail(outcome.path("details").path("stdout"), stdout);
    assertRetainedHeadAndTail(outcome.path("details").path("stderr"), stderr);
  }

  @Test
  void keepsActualPartialResponseIdentitySeparateFromBothFailureDiagnosticStreams()
      throws Exception {
    String partial = "{\"partial\":true,\"marker\":\"ACTUAL_RAW\"}";
    Path executable =
        writeScript(
            "fake-codex-observed-partial",
            """
            set -eu
            output=""
            while [ "$#" -gt 0 ]; do
              if [ "$1" = "--output-last-message" ]; then output="$2"; shift 2; else shift; fi
            done
            cat >/dev/null
            printf '{"partial":true,"marker":"ACTUAL_RAW"}' > "$output"
            printf 'STDOUT_PRIVATE'
            printf 'STDERR_PRIVATE' >&2
            exit 19
            """);
    List<Object> records = new ArrayList<>();

    Throwable thrown =
        catchThrowable(
            () ->
                ProcessCodexSubscriptionCommandTest.observingCommand(records::add)
                    .execute(profile(executable), "partial observation prompt", SCHEMA));

    assertThat(thrown).isInstanceOf(StructuredModelProviderFailure.class);
    StructuredModelProviderFailure failure = (StructuredModelProviderFailure) thrown;
    assertThat(failure.reasonCode()).isEqualTo("UNKNOWN");
    assertThat(failure.rawResponse())
        .hasValue(ImmutableBytes.copyOf(partial.getBytes(StandardCharsets.UTF_8)));
    assertThat(records).hasSize(2);
    ObjectNode outcome =
        ProcessCodexSubscriptionCommandTest.observation(records.get(1)).withObject("/details");
    assertThat(outcome.path("response").path("present").asBoolean()).isTrue();
    assertThat(outcome.path("response").path("sha256").asText())
        .isEqualTo(
            ProcessCodexSubscriptionCommandTest.sha256(partial.getBytes(StandardCharsets.UTF_8)));
    assertThat(ProcessCodexSubscriptionCommandTest.decodedStream(outcome.path("stdout")))
        .isEqualTo("STDOUT_PRIVATE");
    assertThat(ProcessCodexSubscriptionCommandTest.decodedStream(outcome.path("stderr")))
        .isEqualTo("STDERR_PRIVATE");
  }

  @Test
  void doesNotClaimAFullResponseDigestBeyondTheExistingRawCaptureLimit() throws Exception {
    byte[] response = new byte[(int) StructuredModelRawCapture.RETENTION_LIMIT_BYTES + 1];
    Arrays.fill(response, (byte) 'x');
    response[0] = '"';
    response[response.length - 1] = '"';
    Path responseFixture = temporaryDirectory.resolve("response-beyond-capture-limit");
    Files.write(responseFixture, response);
    Path executable =
        writeScript(
            "fake-codex-response-beyond-capture-limit",
            """
            set -eu
            output=""
            while [ "$#" -gt 0 ]; do
              if [ "$1" = "--output-last-message" ]; then output="$2"; shift 2; else shift; fi
            done
            cat >/dev/null
            cp %s "$output"
            """.formatted(shellQuote(responseFixture)));
    List<Object> records = new ArrayList<>();

    ImmutableBytes actual =
        ProcessCodexSubscriptionCommandTest.observingCommand(records::add)
            .execute(profile(executable), "large response observation", SCHEMA);

    assertThat(actual.copyToByteArray()).containsExactly(response);
    assertThat(records).hasSize(2);
    JsonNode responseObservation =
        ProcessCodexSubscriptionCommandTest.observation(records.get(1))
            .path("details")
            .path("response");
    assertThat(responseObservation.path("present").asBoolean()).isTrue();
    assertThat(responseObservation.path("actualBytes").asLong()).isEqualTo(response.length);
    assertThat(responseObservation.path("sha256").isNull()).isTrue();
    assertThat(responseObservation.path("sha256Scope").asText()).isEqualTo("UNAVAILABLE");
  }

  private static void assertRetainedHeadAndTail(JsonNode stream, byte[] full) throws Exception {
    byte[] retained = Base64.getDecoder().decode(stream.path("capturedUtf8Base64").asText());
    int headBytes = stream.path("headBytes").asInt();
    int tailBytes = stream.path("tailBytes").asInt();
    assertThat(stream.path("actualBytes").asLong()).isEqualTo(full.length);
    assertThat(stream.path("retainedBytes").asLong()).isEqualTo(retained.length);
    assertThat(stream.path("truncated").asBoolean()).isTrue();
    assertThat(headBytes).isEqualTo(512 * 1_024);
    assertThat(tailBytes).isEqualTo(512 * 1_024);
    assertThat(stream.path("tailOffset").asLong()).isEqualTo(full.length - tailBytes);
    assertThat(retained.length).isLessThanOrEqualTo(1_048_576 + 64);
    assertThat(Arrays.copyOfRange(retained, 0, headBytes))
        .containsExactly(Arrays.copyOfRange(full, 0, headBytes));
    assertThat(Arrays.copyOfRange(retained, retained.length - tailBytes, retained.length))
        .containsExactly(Arrays.copyOfRange(full, full.length - tailBytes, full.length));
    assertThat(stream.path("sha256Scope").asText()).isEqualTo("RETAINED");
    assertThat(stream.path("sha256").asText())
        .isEqualTo(ProcessCodexSubscriptionCommandTest.sha256(retained));
  }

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
    assertThat(failure.reasonCode()).isEqualTo("INPUT_CAPACITY_EXCEEDED");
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
