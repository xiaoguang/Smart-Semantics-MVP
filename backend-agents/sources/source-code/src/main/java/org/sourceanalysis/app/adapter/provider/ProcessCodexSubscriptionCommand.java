package org.sourceanalysis.app.adapter.provider;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Direct, read-only Codex CLI boundary. It never reads credentials or a customer workspace. */
final class ProcessCodexSubscriptionCommand implements CodexSubscriptionCommand {

  static final int PROVIDED_MATERIALS_MAX_PROMPT_CHARS = 1_048_576;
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
  private final Consumer<CodexSubscriptionCallRecord> observer;
  private final ObjectNode cliVersion;

  ProcessCodexSubscriptionCommand() {
    this(false, false);
  }

  ProcessCodexSubscriptionCommand(boolean providedMaterials) {
    this(providedMaterials, false);
  }

  ProcessCodexSubscriptionCommand(boolean providedMaterials, boolean normalRefinement) {
    this(modeFor(providedMaterials, normalRefinement));
  }

  ProcessCodexSubscriptionCommand(Mode mode) { this(mode, null, null); }

  ProcessCodexSubscriptionCommand(Mode mode, Consumer<CodexSubscriptionCallRecord> observer) {
    this(mode, observer, null);
  }

  ProcessCodexSubscriptionCommand(Mode mode, Consumer<CodexSubscriptionCallRecord> observer, ObjectNode cliVersion) {
    this.mode = Objects.requireNonNull(mode, "Codex process mode");
    this.providedMaterials = mode != Mode.LEGACY;
    this.observer = observer;
    this.cliVersion = cliVersion == null ? null : cliVersion.deepCopy();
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
          "INPUT_CAPACITY_EXCEEDED", false, false, "CODEX_SUBSCRIPTION_INPUT_LIMIT_EXCEEDED", null);
    }
    Path temporaryDirectory = null;
    Process process = null;
    String invocationId = observer == null ? null : UUID.randomUUID().toString();
    long callStart = System.nanoTime();
    boolean requestEnded = false;
    Integer exitCode = null;
    String reasonCode = null;
    try {
      temporaryDirectory = Files.createTempDirectory("source-analysis-codex-");
      Path schema = temporaryDirectory.resolve("response-schema.json");
      Path output = temporaryDirectory.resolve("response.json");
      Path standardOutput = temporaryDirectory.resolve("stdout.txt");
      Path standardError = temporaryDirectory.resolve("stderr.txt");
      Path input = temporaryDirectory.resolve("request.stdin");
      Files.write(schema, outputJsonSchema.copyToByteArray());
      byte[] stdin = prompt.getBytes(StandardCharsets.UTF_8);
      // A child that has not read its input must still reach the bounded wait.
      Files.write(input, stdin);
      ProcessBuilder processBuilder =
          new ProcessBuilder(commandArguments(profile, schema, output))
              .directory(temporaryDirectory.toFile())
              .redirectInput(input.toFile())
              .redirectOutput(standardOutput.toFile())
              .redirectError(standardError.toFile());
      isolateSubscriptionAuthentication(processBuilder, profile);
      if (observer != null) {
        try {
        ObjectNode request = JsonNodeFactory.instance.objectNode().put("declaredCwd", temporaryDirectory.toString()).putNull("cwd")
            .put("stdinUtf8Bytes", stdin.length).put("stdinSha256", digest(stdin))
            .put("schemaUtf8Bytes", outputJsonSchema.size()).put("schemaSha256", digest(outputJsonSchema.copyToByteArray()))
            .put("model", profile.model()).put("reasoningEffort", profile.reasoningEffort())
            .put("serviceTier", mode == Mode.NORMAL_REFINEMENT ? "default" : mode == Mode.FAST_PROVIDED_MATERIALS ? "fast" : "unspecified")
            .put("fastMode", mode == Mode.FAST_PROVIDED_MATERIALS).put("timeoutMillis", profile.timeout().toMillis())
            .put("requestedAtUtc", Instant.now().toString());
        try { request.put("cwd", temporaryDirectory.toRealPath().toString()).put("cwdStatus", "RESOLVED"); }
        catch (IOException | RuntimeException unavailable) { request.put("cwdStatus", "UNAVAILABLE"); }
        var argv = request.putArray("argv"); processBuilder.command().forEach(argv::add);
        request.set("launcher", launcherSnapshot(profile.executable()));
        request.set("cliVersion", cliVersion == null ? inspectCliVersion(profile) : cliVersion);
        request.set("environment", environmentSnapshot(processBuilder));
        request.put("authenticationMode", "chatgpt");
        var removed = request.putArray("removedApiEnvironment");
        List.of("OPENAI_API_KEY", "OPENAI_ADMIN_KEY", "OPENAI_BASE_URL", "OPENAI_ORG_ID", "OPENAI_PROJECT_ID").forEach(removed::add);
        observe(invocationId, CodexSubscriptionCallRecord.Event.REQUEST, request);
        } catch (RuntimeException unavailable) { /* Observation preparation must not change dispatch. */ }
      }
      process = processBuilder.start();
      if (!process.waitFor(
          profile.timeout().toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS)) {
        boolean ended = terminateAndConfirm(process);
        requestEnded = ended;
        throw new StructuredModelProviderFailure(
            ended ? "REQUEST_TIMEOUT" : "OUTCOME_UNKNOWN",
            true,
            ended,
            "CODEX_SUBSCRIPTION_TIMEOUT",
            null);
      }
      requestEnded = true;
      exitCode = process.exitValue();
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
    } catch (StructuredModelProviderFailure failure) {
      reasonCode = failure.reasonCode();
      requestEnded = failure.requestEnded();
      throw failure;
    } catch (IOException | InterruptedException failure) {
      if (failure instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      boolean started = process != null;
      boolean ended = started && terminateAndConfirm(process);
      requestEnded = ended;
      reasonCode = started && !ended ? "OUTCOME_UNKNOWN" : "UNKNOWN";
      throw new StructuredModelProviderFailure(
          started && !ended ? "OUTCOME_UNKNOWN" : "UNKNOWN",
          started,
          ended,
          "CODEX_SUBSCRIPTION_EXECUTION_FAILED",
          failure);
    } finally {
      if (observer != null) {
        try {
          ObjectNode result = JsonNodeFactory.instance.objectNode()
              .put("requestStarted", process != null).put("requestEnded", requestEnded)
              .put("wallMillis", (System.nanoTime() - callStart) / 1_000_000)
              .put("returnedAtUtc", Instant.now().toString());
          if (process == null) result.putNull("pid"); else result.put("pid", process.pid());
          if (exitCode == null) result.putNull("exitCode"); else result.put("exitCode", exitCode);
          if (reasonCode == null) result.putNull("reasonCode"); else result.put("reasonCode", reasonCode);
          result.set("response", responseSnapshot(temporaryDirectory == null ? null : temporaryDirectory.resolve("response.json")));
          result.set("stdout", streamSnapshot(temporaryDirectory == null ? null : temporaryDirectory.resolve("stdout.txt")));
          result.set("stderr", streamSnapshot(temporaryDirectory == null ? null : temporaryDirectory.resolve("stderr.txt")));
          result.set("launcherAfter", launcherSnapshot(profile.executable()));
          observe(invocationId, CodexSubscriptionCallRecord.Event.OUTCOME, result);
        } catch (RuntimeException unavailable) {
          // Diagnostic failure must never change the original response or process lifecycle.
        }
      }
      delete(temporaryDirectory);
    }
  }

  private void observe(String id, CodexSubscriptionCallRecord.Event event, ObjectNode details) {
    if (observer == null) return;
    try { observer.accept(new CodexSubscriptionCallRecord(id, event, details)); }
    catch (RuntimeException unavailable) { /* Separate missing observation from provider failure. */ }
  }

  static ObjectNode inspectCliVersion(CodexSubscriptionProfile profile) {
    ObjectNode version = JsonNodeFactory.instance.objectNode().put("status", "UNAVAILABLE").putNull("text");
    version.set("launcherSha256", launcherSnapshot(profile.executable()).path("sha256"));
    Path folder = null; Process process = null;
    try {
      folder = Files.createTempDirectory("source-analysis-codex-version-");
      Path output = folder.resolve("version.txt");
      ProcessBuilder builder = new ProcessBuilder(profile.executable().toString(), "--version")
          .directory(folder.toFile()).redirectErrorStream(true).redirectOutput(output.toFile());
      isolateSubscriptionAuthentication(builder, profile);
      process = builder.start();
      if (process.waitFor(3, java.util.concurrent.TimeUnit.SECONDS) && process.exitValue() == 0) {
        String text = readAtMost(output).strip();
        if (!text.isEmpty() && Files.size(output) <= 4096) version.put("status", "OBSERVED").put("text", text);
      }
    } catch (IOException | RuntimeException unavailable) {
      // Version is an observation, not a provider precondition.
    } catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); }
    finally {
      if (process != null && process.isAlive()) terminateAndConfirm(process);
      if (folder != null) try { Files.deleteIfExists(folder.resolve("version.txt")); Files.deleteIfExists(folder); } catch (IOException ignored) { }
    }
    return version;
  }

  private static ObjectNode launcherSnapshot(Path file) {
    ObjectNode result = JsonNodeFactory.instance.objectNode().put("declaredPath", file.toString())
        .putNull("realPath").putNull("sha256").putNull("bytes").putNull("lastModifiedMillis");
    try {
      Path real = file.toRealPath();
      result.put("realPath", real.toString()).put("bytes", Files.size(real))
          .put("lastModifiedMillis", Files.getLastModifiedTime(real).toMillis()).put("sha256", digestFile(real));
    } catch (IOException | RuntimeException unavailable) { }
    return result;
  }

  private static ObjectNode environmentSnapshot(ProcessBuilder builder) {
    ObjectNode result = JsonNodeFactory.instance.objectNode();
    for (String key : List.of("CODEX_HOME", "PATH", "LANG", "LC_ALL", "TZ", "HTTP_PROXY", "HTTPS_PROXY", "ALL_PROXY", "NO_PROXY")) {
      String value = builder.environment().get(key);
      ObjectNode item = result.putObject(key).put("present", value != null);
      if (value == null) item.putNull("sha256"); else item.put("sha256", digest(value.getBytes(StandardCharsets.UTF_8)));
    }
    return result;
  }

  private static ObjectNode responseSnapshot(Path file) {
    ObjectNode result = JsonNodeFactory.instance.objectNode().put("present", file != null && Files.isRegularFile(file))
        .putNull("actualBytes").putNull("sha256").put("sha256Scope", "UNAVAILABLE");
    if (!result.path("present").asBoolean()) return result;
    try {
      long size = Files.size(file); result.put("actualBytes", size);
      if (size <= StructuredModelRawCapture.RETENTION_LIMIT_BYTES)
        result.put("sha256", digestFile(file)).put("sha256Scope", "FULL");
    } catch (IOException | RuntimeException unavailable) { }
    return result;
  }

  private static ObjectNode streamSnapshot(Path file) {
    ObjectNode result = JsonNodeFactory.instance.objectNode().put("actualBytes", -1)
        .put("retainedBytes", 0).put("capturedUtf8Base64", "").put("truncated", false)
        .put("headBytes", 0).put("tailBytes", 0).put("tailOffset", 0).putNull("sha256").put("sha256Scope", "UNAVAILABLE");
    if (file == null || !Files.isRegularFile(file)) return result;
    try {
      long size = Files.size(file); byte[] data = readHeadAndTailBytes(file);
      boolean truncated = size > PROVIDED_MATERIALS_DIAGNOSTIC_PART_BYTES * 2L;
      if ((!truncated && data.length != size)
          || (truncated && data.length != PROVIDED_MATERIALS_DIAGNOSTIC_PART_BYTES * 2 + PROVIDED_MATERIALS_DIAGNOSTIC_OMISSION.length))
        return result.put("actualBytes", size).put("truncated", truncated);
      result.put("actualBytes", size).put("retainedBytes", data.length)
          .put("capturedUtf8Base64", Base64.getEncoder().encodeToString(data)).put("truncated", truncated)
          .put("headBytes", truncated ? PROVIDED_MATERIALS_DIAGNOSTIC_PART_BYTES : data.length)
          .put("tailBytes", truncated ? PROVIDED_MATERIALS_DIAGNOSTIC_PART_BYTES : 0)
          .put("tailOffset", truncated ? size - PROVIDED_MATERIALS_DIAGNOSTIC_PART_BYTES : size)
          .put("sha256", digest(data)).put("sha256Scope", truncated ? "RETAINED" : "FULL");
    } catch (IOException | RuntimeException unavailable) { }
    return result;
  }

  private static String digest(byte[] value) {
    try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value)); }
    catch (NoSuchAlgorithmException unavailable) { throw new IllegalStateException("SHA-256 unavailable", unavailable); }
  }

  private static String digestFile(Path file) throws IOException {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256"); byte[] buffer = new byte[65536];
      try (var input = Files.newInputStream(file)) { int count; while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count); }
      return HexFormat.of().formatHex(digest.digest());
    } catch (NoSuchAlgorithmException unavailable) { throw new IllegalStateException("SHA-256 unavailable", unavailable); }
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
      Files.deleteIfExists(directory.resolve("request.stdin"));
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
