package org.sourceanalysis.app.adapter.provider;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Direct, read-only Codex CLI boundary. It never reads credentials or a customer workspace. */
final class ProcessCodexSubscriptionCommand implements CodexSubscriptionCommand {

  private static final int PROVIDED_MATERIALS_MAX_PROMPT_CHARS = 1_048_576;
  // A completed provided-materials process retains up to 1 MiB of each private stream: 512 KiB
  // from each end, with the existing omission marker in between. Timeout/IO handling is unchanged.
  private static final int PROVIDED_MATERIALS_DIAGNOSTIC_PART_BYTES = 512 * 1_024;
  private static final byte[] PROVIDED_MATERIALS_DIAGNOSTIC_OMISSION =
      "\n...[truncated]...\n".getBytes(StandardCharsets.UTF_8);

  private static final List<String> PROVIDED_MATERIALS_DISABLED_FEATURES =
      List.of(
          "shell_tool",
          "multi_agent",
          "plugins",
          "apps",
          "browser_use",
          "computer_use",
          "view_image",
          "workspace_dependencies",
          "skill_search",
          "hooks",
          "unbounded_connection_retries");

  enum Mode {
    LEGACY,
    PROVIDED_MATERIALS,
    NORMAL_REFINEMENT,
    FAST_PROVIDED_MATERIALS
  }

  private final boolean providedMaterials;
  private final Mode mode;

  ProcessCodexSubscriptionCommand() {
    this(false, false);
  }

  ProcessCodexSubscriptionCommand(boolean providedMaterials) {
    this(providedMaterials, false);
  }

  ProcessCodexSubscriptionCommand(boolean providedMaterials, boolean normalRefinement) {
    this(modeFor(providedMaterials, normalRefinement));
  }

  ProcessCodexSubscriptionCommand(Mode mode) {
    this.mode = Objects.requireNonNull(mode, "Codex process mode");
    this.providedMaterials = mode != Mode.LEGACY;
  }

  private static Mode modeFor(boolean providedMaterials, boolean normalRefinement) {
    if (normalRefinement && !providedMaterials) {
      throw new IllegalArgumentException("normal refinement requires provided materials");
    }
    if (normalRefinement) {
      return Mode.NORMAL_REFINEMENT;
    }
    return providedMaterials ? Mode.PROVIDED_MATERIALS : Mode.LEGACY;
  }

  @Override
  public void preflight(CodexSubscriptionProfile profile) {
    Path temporaryDirectory = null;
    try {
      temporaryDirectory = Files.createTempDirectory("source-analysis-codex-preflight-");
      Path diagnosticFile = temporaryDirectory.resolve("login-status.txt");
      ProcessBuilder statusBuilder =
          new ProcessBuilder(profile.executable().toString(), "login", "status")
              .redirectErrorStream(true)
              .redirectOutput(diagnosticFile.toFile());
      isolateSubscriptionAuthentication(statusBuilder, profile);
      Process status = statusBuilder.start();
      if (!status.waitFor(
          profile.timeout().toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS)) {
        status.destroyForcibly();
        throw failure("CODEX_SUBSCRIPTION_PREFLIGHT_FAILED", null);
      }
      String diagnostic = readAtMost(diagnosticFile).toLowerCase(Locale.ROOT);
      if (status.exitValue() != 0
          || !diagnostic.contains("chatgpt")
          || diagnostic.contains("api key")) {
        throw failure("CODEX_SUBSCRIPTION_PREFLIGHT_FAILED", null);
      }
    } catch (IOException | InterruptedException failure) {
      if (failure instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      throw failure("CODEX_SUBSCRIPTION_PREFLIGHT_FAILED", failure);
    } finally {
      deletePreflight(temporaryDirectory);
    }
  }

  @Override
  public ImmutableBytes execute(
      CodexSubscriptionProfile profile, String prompt, ImmutableBytes outputJsonSchema) {
    if (providedMaterials && prompt.length() > PROVIDED_MATERIALS_MAX_PROMPT_CHARS) {
      throw new StructuredModelProviderFailure(
          "UNKNOWN", false, false, "CODEX_SUBSCRIPTION_INPUT_LIMIT_EXCEEDED", null);
    }
    Path temporaryDirectory = null;
    Process process = null;
    try {
      temporaryDirectory = Files.createTempDirectory("source-analysis-codex-");
      Path schema = temporaryDirectory.resolve("response-schema.json");
      Path output = temporaryDirectory.resolve("response.json");
      Path standardOutput = temporaryDirectory.resolve("stdout.txt");
      Path standardError = temporaryDirectory.resolve("stderr.txt");
      Files.write(schema, outputJsonSchema.copyToByteArray());
      ProcessBuilder processBuilder =
          new ProcessBuilder(commandArguments(profile, schema, output))
              .directory(temporaryDirectory.toFile())
              .redirectOutput(standardOutput.toFile())
              .redirectError(standardError.toFile());
      isolateSubscriptionAuthentication(processBuilder, profile);
      process = processBuilder.start();
      try (OutputStream stdin = process.getOutputStream()) {
        stdin.write(prompt.getBytes(StandardCharsets.UTF_8));
      }
      if (!process.waitFor(
          profile.timeout().toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS)) {
        boolean ended = terminateAndConfirm(process);
        throw new StructuredModelProviderFailure(
            ended ? "REQUEST_TIMEOUT" : "OUTCOME_UNKNOWN",
            true,
            ended,
            "CODEX_SUBSCRIPTION_TIMEOUT",
            null);
      }
      if (process.exitValue() != 0 || !Files.isRegularFile(output)) {
        String category =
            process.exitValue() == 0 && !Files.isRegularFile(output)
                ? "MISSING_STRUCTURED_OUTPUT"
                : "UNKNOWN";
        throw new StructuredModelProviderFailure(
            "UNKNOWN",
            true,
            true,
            "CODEX_SUBSCRIPTION_EXECUTION_FAILED:" + category,
            null,
            privateFailureBytes(output, standardOutput, standardError));
      }
      return ImmutableBytes.copyOf(Files.readAllBytes(output));
    } catch (IOException | InterruptedException failure) {
      if (failure instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      boolean started = process != null;
      boolean ended = started && terminateAndConfirm(process);
      throw new StructuredModelProviderFailure(
          started && !ended ? "OUTCOME_UNKNOWN" : "UNKNOWN",
          started,
          ended,
          "CODEX_SUBSCRIPTION_EXECUTION_FAILED",
          failure);
    } finally {
      delete(temporaryDirectory);
    }
  }

  private List<String> commandArguments(
      CodexSubscriptionProfile profile, Path schema, Path output) {
    List<String> arguments = new ArrayList<>();
    arguments.add(profile.executable().toString());
    if (providedMaterials) {
      arguments.addAll(List.of("--no-daemon", "--ask-for-approval", "never"));
    }
    arguments.add("exec");
    if (providedMaterials) arguments.add("--ignore-user-config");
    arguments.addAll(
        List.of(
            "--ephemeral",
            "--skip-git-repo-check",
            "--sandbox",
            "read-only",
            "--model",
            profile.model(),
            "--config",
            "forced_login_method=\"chatgpt\"",
            "--config",
            "model_reasoning_effort=\"" + profile.reasoningEffort() + "\"",
            "--output-schema",
            schema.toString(),
            "--output-last-message",
            output.toString()));
    if (mode == Mode.NORMAL_REFINEMENT) {
      arguments.add("--config");
      arguments.add("service_tier=\"default\"");
      arguments.add("--disable");
      arguments.add("fast_mode");
    } else if (mode == Mode.FAST_PROVIDED_MATERIALS) {
      arguments.add("--config");
      arguments.add("service_tier=\"fast\"");
      arguments.add("--enable");
      arguments.add("fast_mode");
    }
    if (providedMaterials) {
      for (String feature : PROVIDED_MATERIALS_DISABLED_FEATURES) {
        arguments.add("--disable");
        arguments.add(feature);
      }
    }
    arguments.add("-");
    return arguments;
  }

  private static boolean terminateAndConfirm(Process process) {
    if (!process.isAlive()) {
      return true;
    }
    process.destroyForcibly();
    try {
      return process.waitFor(5, java.util.concurrent.TimeUnit.SECONDS);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      return !process.isAlive();
    }
  }

  private static void isolateSubscriptionAuthentication(
      ProcessBuilder processBuilder, CodexSubscriptionProfile profile) {
    var environment = processBuilder.environment();
    environment.remove("OPENAI_API_KEY");
    environment.remove("OPENAI_ADMIN_KEY");
    environment.remove("OPENAI_BASE_URL");
    environment.remove("OPENAI_ORG_ID");
    environment.remove("OPENAI_PROJECT_ID");
    if (profile.codexHome() != null) {
      environment.put("CODEX_HOME", profile.codexHome().toString());
    }
  }

  private static void delete(Path directory) {
    if (directory == null) {
      return;
    }
    try {
      Files.deleteIfExists(directory.resolve("response.json"));
      Files.deleteIfExists(directory.resolve("response-schema.json"));
      Files.deleteIfExists(directory.resolve("stdout.txt"));
      Files.deleteIfExists(directory.resolve("stderr.txt"));
      Files.deleteIfExists(directory);
    } catch (IOException ignored) {
      // A private temporary diagnostic may remain; it is never a source or public artifact.
    }
  }

  private static void deletePreflight(Path directory) {
    if (directory == null) {
      return;
    }
    try {
      Files.deleteIfExists(directory.resolve("login-status.txt"));
      Files.deleteIfExists(directory);
    } catch (IOException ignored) {
      // The bounded preflight diagnostic contains no source material and is never published.
    }
  }

  private static IllegalStateException failure(String code, Throwable cause) {
    return new IllegalStateException(code, cause);
  }

  private ImmutableBytes privateFailureBytes(
      Path output, Path standardOutput, Path standardError) {
    byte[] actualResponse = readAtMostBytes(output);
    if (actualResponse.length > 0) {
      return ImmutableBytes.copyOf(actualResponse);
    }
    byte[] stdout =
        providedMaterials ? readHeadAndTailBytes(standardOutput) : readAtMostBytes(standardOutput);
    byte[] stderr =
        providedMaterials ? readHeadAndTailBytes(standardError) : readAtMostBytes(standardError);
    byte[] diagnostic = new byte[stdout.length + 1 + stderr.length];
    System.arraycopy(stdout, 0, diagnostic, 0, stdout.length);
    diagnostic[stdout.length] = '\n';
    System.arraycopy(stderr, 0, diagnostic, stdout.length + 1, stderr.length);
    return ImmutableBytes.copyOf(diagnostic);
  }

  private static byte[] readHeadAndTailBytes(Path file) {
    if (file == null) {
      return new byte[0];
    }
    try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
      long size = channel.size();
      if (size <= PROVIDED_MATERIALS_DIAGNOSTIC_PART_BYTES * 2L) {
        return readBytes(channel, 0, (int) size);
      }
      byte[] head = readBytes(channel, 0, PROVIDED_MATERIALS_DIAGNOSTIC_PART_BYTES);
      byte[] tail =
          readBytes(
              channel,
              size - PROVIDED_MATERIALS_DIAGNOSTIC_PART_BYTES,
              PROVIDED_MATERIALS_DIAGNOSTIC_PART_BYTES);
      byte[] excerpt =
          new byte[
              head.length
                  + PROVIDED_MATERIALS_DIAGNOSTIC_OMISSION.length
                  + tail.length];
      System.arraycopy(head, 0, excerpt, 0, head.length);
      System.arraycopy(
          PROVIDED_MATERIALS_DIAGNOSTIC_OMISSION,
          0,
          excerpt,
          head.length,
          PROVIDED_MATERIALS_DIAGNOSTIC_OMISSION.length);
      System.arraycopy(
          tail,
          0,
          excerpt,
          head.length + PROVIDED_MATERIALS_DIAGNOSTIC_OMISSION.length,
          tail.length);
      return excerpt;
    } catch (IOException ignored) {
      return new byte[0];
    }
  }

  private static byte[] readBytes(FileChannel channel, long position, int length) throws IOException {
    ByteBuffer bytes = ByteBuffer.allocate(length);
    while (bytes.hasRemaining() && channel.read(bytes, position + bytes.position()) != -1) {
      // Read only the fixed, bounded portion requested by the caller.
    }
    return bytes.hasRemaining() ? Arrays.copyOf(bytes.array(), bytes.position()) : bytes.array();
  }

  private static String readAtMost(Path file) {
    return new String(readAtMostBytes(file), StandardCharsets.UTF_8);
  }

  private static byte[] readAtMostBytes(Path file) {
    if (file == null) {
      return new byte[0];
    }
    try (var input = Files.newInputStream(file)) {
      return input.readNBytes(4_096);
    } catch (IOException ignored) {
      return new byte[0];
    }
  }
}
