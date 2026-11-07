import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionProfile;
import org.sourceanalysis.app.adapter.provider.CodexSubscriptionStructuredProvider;
import org.sourceanalysis.app.adapter.provider.StructuredModelProviderFailure;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ModelRuntimeIdentityV1;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Private one-call thin experiment adapter. It does not change the production Provider. */
public final class ThinModelCall {
  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final JsonNodeFactory NODES = JsonNodeFactory.instance;
  private static final long SOFT_PRESENTED_BYTES = 10_000_000L;
  private static final int PROVIDED_MATERIALS_PROMPT_CHARS = 1_048_576;
  private static final int MAX_OUTPUT_BYTES = 1_000_000;
  private static final Set<String> REQUEST_FIELDS =
      Set.of(
          "taskId", "taskKind", "systemInstructions", "input", "schema", "maxOutputBytes",
          "timeoutSeconds", "model", "reasoningEffort", "launcher", "codexHome");

  private ThinModelCall() {}

  public static void main(String[] args) throws Exception {
    if (args.length != 2) {
      System.err.println("usage: ThinModelCall request.json outputDir");
      System.exit(2);
    }
    try {
      run(Path.of(args[0]).toAbsolutePath(), Path.of(args[1]).toAbsolutePath());
    } catch (Exception failure) {
      System.err.println("ThinModelCall failed: " + failure.getClass().getSimpleName()
          + ": " + bounded(failure.getMessage()));
      System.exit(1);
    }
  }

  private static void run(Path requestPath, Path outputDir) throws Exception {
    Files.createDirectories(outputDir);
    Path startedPath = outputDir.resolve("started.json");
    Path terminalPath = outputDir.resolve("terminal-receipt.json");
    if (Files.exists(startedPath) && !Files.exists(terminalPath)) {
      throw new IllegalStateException("UNCERTAIN_STARTED_CALL: refuse to resend in this directory");
    }
    if (Files.exists(startedPath) || Files.exists(terminalPath)) {
      throw new IllegalStateException("EXISTING_CALL: use a new output directory");
    }
    for (String name : new String[] {
        "actual-request.json", "presented-prompt.txt", "schema.json", "metrics.json",
        "raw.json", "response.json", "error.json", "provider-failure-bytes.bin"}) {
      if (Files.exists(outputDir.resolve(name))) {
        throw new IllegalStateException("EXISTING_OUTPUT: " + name);
      }
    }

    byte[] requestFileBytes = Files.readAllBytes(requestPath);
    JsonNode parsed = JSON.parseStrictJson(ImmutableBytes.copyOf(requestFileBytes));
    if (!(parsed instanceof ObjectNode source)) throw new IllegalArgumentException("request must be an object");
    Set<String> fields = new java.util.HashSet<>();
    source.fieldNames().forEachRemaining(fields::add);
    if (!fields.equals(REQUEST_FIELDS)) throw new IllegalArgumentException("request fields do not match thin contract");
    String taskId = requiredText(source, "taskId");
    String taskKind = requiredText(source, "taskKind");
    String instructions = requiredText(source, "systemInstructions");
    String model = requiredText(source, "model");
    String effort = requiredText(source, "reasoningEffort");
    if (!"gpt-5.6-luna".equals(model) || !"low".equals(effort)) {
      throw new IllegalArgumentException("thin experiment requires gpt-5.6-luna/low");
    }
    int maxOutput = requiredInt(source, "maxOutputBytes", 1, MAX_OUTPUT_BYTES);
    int timeoutSeconds = requiredInt(source, "timeoutSeconds", 1, 86_400);
    JsonNode input = source.get("input");
    JsonNode schema = source.get("schema");
    if (!(input instanceof ObjectNode) || !(schema instanceof ObjectNode)) {
      throw new IllegalArgumentException("input and schema must be JSON objects");
    }
    Path launcher = Path.of(requiredText(source, "launcher"));
    Path codexHome = Path.of(requiredText(source, "codexHome"));
    if (!launcher.isAbsolute() || !Files.isRegularFile(launcher) || !Files.isExecutable(launcher)
        || !codexHome.isAbsolute() || !Files.isDirectory(codexHome)) {
      throw new IllegalArgumentException("absolute executable launcher and existing Codex home required");
    }

    ImmutableBytes inputBytes = JSON.encodeCanonical(input);
    ImmutableBytes schemaBytes = JSON.encodeCanonical(schema);
    StructuredModelRequest request = new StructuredModelRequest(
        taskId, taskKind, instructions, inputBytes, schemaBytes, maxOutput);
    String prompt = request.presentedPrompt();
    byte[] promptBytes = prompt.getBytes(StandardCharsets.UTF_8);
    byte[] actualSchema = schemaBytes.copyToByteArray();
    long presentedBytes = request.presentedUtf8Bytes();
    if (presentedBytes != (long) promptBytes.length + actualSchema.length) {
      throw new IllegalStateException("presented-byte accounting drift");
    }
    writeNew(outputDir.resolve("actual-request.json"), requestFileBytes);
    writeNew(outputDir.resolve("presented-prompt.txt"), promptBytes);
    writeNew(outputDir.resolve("schema.json"), actualSchema);
    ObjectNode metrics = NODES.objectNode();
    metrics.put("schemaVersion", "ontology-thin-model-call-metrics-v1");
    metrics.put("taskId", taskId);
    metrics.put("taskKind", taskKind);
    metrics.put("inputJsonUtf8Bytes", inputBytes.size());
    metrics.put("instructionsUtf8Bytes", instructions.getBytes(StandardCharsets.UTF_8).length);
    metrics.put("presentedPromptUtf8Bytes", promptBytes.length);
    metrics.put("presentedPromptUtf16CodeUnits", prompt.length());
    metrics.put("schemaUtf8Bytes", actualSchema.length);
    metrics.put("presentedUtf8BytesIncludingSchema", presentedBytes);
    metrics.put("softPresentedBytesLimit", SOFT_PRESENTED_BYTES);
    metrics.put("providerPromptUtf16CodeUnitLimit", PROVIDED_MATERIALS_PROMPT_CHARS);
    metrics.put("maxOutputBytes", maxOutput);
    metrics.put("timeoutSeconds", timeoutSeconds);
    metrics.put("inputSha256", sha(inputBytes.copyToByteArray()));
    metrics.put("presentedPromptSha256", sha(promptBytes));
    metrics.put("schemaSha256", sha(actualSchema));
    metrics.put("actualRequestSha256", sha(requestFileBytes));
    metrics.put("launcherSha256", sha(Files.readAllBytes(launcher)));
    metrics.put("overSoftPresentedBytesLimit", presentedBytes > SOFT_PRESENTED_BYTES);
    metrics.put("overProviderPromptCharacterLimit", prompt.length() > PROVIDED_MATERIALS_PROMPT_CHARS);
    writeJson(outputDir.resolve("metrics.json"), metrics);

    if (presentedBytes > SOFT_PRESENTED_BYTES
        || prompt.length() > PROVIDED_MATERIALS_PROMPT_CHARS) {
      String code = presentedBytes > SOFT_PRESENTED_BYTES
          ? "THIN_SOFT_INPUT_LIMIT_EXCEEDED"
          : "CODEX_SUBSCRIPTION_INPUT_LIMIT_EXCEEDED";
      ObjectNode error = error(code, false, false, "Measured request exceeds an existing input gate");
      writeJson(outputDir.resolve("error.json"), error);
      writeJson(terminalPath,
          terminal(taskId, taskKind, "PREFLIGHT_REJECTED", code, false, false,
              null, null, -1L, -1L, 0L, null));
      throw new IllegalArgumentException(code);
    }

    CodexSubscriptionStructuredProvider provider;
    try {
      provider = CodexSubscriptionStructuredProvider.forProvidedMaterials(
          new CodexSubscriptionProfile(launcher, codexHome, model, effort,
              Duration.ofSeconds(timeoutSeconds)));
    } catch (RuntimeException failure) {
      String code = "CODEX_SUBSCRIPTION_PREFLIGHT_FAILED";
      writeJson(outputDir.resolve("error.json"), error(code, false, false, bounded(failure.getMessage())));
      writeJson(terminalPath,
          terminal(taskId, taskKind, "PREFLIGHT_FAILED", code, false, false,
              null, null, -1L, -1L, 0L, null));
      throw failure;
    }

    Instant startedAt = Instant.now();
    long startNanos = System.nanoTime();
    ObjectNode started = NODES.objectNode();
    started.put("schemaVersion", "ontology-thin-model-call-started-v1");
    started.put("taskId", taskId);
    started.put("taskKind", taskKind);
    started.put("startedAtUtc", startedAt.toString());
    started.put("meaning", "Provider dispatch attempt recorded; CLI start is reported by terminal receipt");
    started.put("actualRequestSha256", sha(requestFileBytes));
    started.put("presentedPromptSha256", sha(promptBytes));
    started.put("schemaSha256", sha(actualSchema));
    writeJson(startedPath, started);

    AtomicReference<StructuredModelRawCapture> observed = new AtomicReference<>();
    try {
      StructuredModelResponse response = provider.generate(request, capture -> {
        if (!observed.compareAndSet(null, capture)) {
          throw new IllegalStateException("RAW_OBSERVER_CALLED_TWICE");
        }
        try {
          writeRaw(outputDir.resolve("raw.json"), capture);
        } catch (IOException writeFailure) {
          throw new UncheckedIOException(writeFailure);
        }
      });
      if (observed.get() == null) throw new IllegalStateException("RAW_OBSERVER_NOT_CALLED");
      byte[] responseBytes = response.responseJson().copyToByteArray();
      writeNew(outputDir.resolve("response.json"), responseBytes);
      writeJson(terminalPath,
          terminal(taskId, taskKind, "SUCCEEDED", null, true, true,
              startedAt, Instant.now(), observed.get().actualBytes(), responseBytes.length,
              elapsedMillis(startNanos), response.runtimeIdentity()));
      System.out.println(terminalPath);
    } catch (StructuredModelProviderFailure failure) {
      saveFailureBytes(outputDir, failure);
      ensureRaw(outputDir.resolve("raw.json"), observed.get());
      writeJson(outputDir.resolve("error.json"),
          error(failure.reasonCode(), failure.requestStarted(), failure.requestEnded(),
              bounded(failure.getMessage())));
      writeJson(terminalPath,
          terminal(taskId, taskKind, "FAILED", failure.reasonCode(),
              failure.requestStarted(), failure.requestEnded(), startedAt, Instant.now(),
              observed.get() == null ? -1L : observed.get().actualBytes(),
              -1L, elapsedMillis(startNanos), null));
      throw failure;
    } catch (Exception failure) {
      ensureRaw(outputDir.resolve("raw.json"), observed.get());
      boolean ended = observed.get() != null;
      writeJson(outputDir.resolve("error.json"),
          error("THIN_ADAPTER_FAILURE", true, ended, bounded(failure.getMessage())));
      writeJson(terminalPath,
          terminal(taskId, taskKind, ended ? "FAILED" : "OUTCOME_UNKNOWN",
              "THIN_ADAPTER_FAILURE", true, ended, startedAt, Instant.now(),
              ended ? observed.get().actualBytes() : -1L, -1L, elapsedMillis(startNanos), null));
      throw failure;
    }
  }

  private static void saveFailureBytes(Path outputDir, StructuredModelProviderFailure failure)
      throws IOException {
    if (failure.rawResponse().isPresent()) {
      // Failure payloads have different origins; only the Provider observer establishes model raw bytes.
      writeNew(outputDir.resolve("provider-failure-bytes.bin"),
          failure.rawResponse().orElseThrow().copyToByteArray());
    }
  }

  private static void ensureRaw(Path path, StructuredModelRawCapture capture) throws IOException {
    if (!Files.exists(path)) {
      writeRaw(path, capture == null ? StructuredModelRawCapture.unavailable() : capture);
    }
  }

  private static void writeRaw(Path path, StructuredModelRawCapture capture) throws IOException {
    ObjectNode raw = NODES.objectNode();
    raw.put("schemaVersion", "ontology-thin-model-call-raw-v1");
    raw.put("status", capture.status().name());
    raw.put("actualBytes", capture.actualBytes());
    raw.put("retentionLimitBytes", capture.retentionLimitBytes());
    if (capture.capturedUtf8() == null) {
      raw.putNull("capturedUtf8Base64");
      raw.putNull("capturedSha256");
      raw.put("capturedBytes", 0);
    } else {
      byte[] bytes = capture.capturedUtf8().copyToByteArray();
      raw.put("capturedUtf8Base64", Base64.getEncoder().encodeToString(bytes));
      raw.put("capturedSha256", sha(bytes));
      raw.put("capturedBytes", bytes.length);
    }
    writeJson(path, raw);
  }

  private static ObjectNode error(String code, boolean started, boolean ended, String message) {
    ObjectNode value = NODES.objectNode();
    value.put("schemaVersion", "ontology-thin-model-call-error-v1");
    value.put("reasonCode", code);
    value.put("requestStarted", started);
    value.put("requestEnded", ended);
    value.put("message", bounded(message));
    return value;
  }

  private static ObjectNode terminal(
      String taskId, String taskKind, String state, String reasonCode,
      boolean requestStarted, boolean requestEnded, Instant startedAt, Instant endedAt,
      long rawActualBytes, long responseCanonicalBytes, long elapsedMillis,
      ModelRuntimeIdentityV1 runtime) {
    ObjectNode value = NODES.objectNode();
    value.put("schemaVersion", "ontology-thin-model-call-terminal-v1");
    value.put("taskId", taskId);
    value.put("taskKind", taskKind);
    value.put("state", state);
    if (reasonCode == null) value.putNull("reasonCode");
    else value.put("reasonCode", reasonCode);
    value.put("requestStarted", requestStarted);
    value.put("requestEnded", requestEnded);
    if (startedAt == null) value.putNull("startedAtUtc");
    else value.put("startedAtUtc", startedAt.toString());
    if (endedAt == null) value.putNull("endedAtUtc");
    else value.put("endedAtUtc", endedAt.toString());
    value.put("elapsedMillis", elapsedMillis);
    value.put("rawActualBytes", rawActualBytes);
    value.put("responseCanonicalBytes", responseCanonicalBytes);
    if (runtime == null) value.putNull("runtime");
    else {
      ObjectNode observed = value.putObject("runtime");
      observed.put("upstreamProvider", runtime.upstreamProvider());
      observed.put("model", runtime.model());
      observed.put("reasoningEffort", runtime.reasoningEffort());
      observed.put("sandbox", runtime.sandbox());
    }
    return value;
  }

  private static int requiredInt(ObjectNode source, String key, int min, int max) {
    JsonNode value = source.get(key);
    if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
      throw new IllegalArgumentException("integer required: " + key);
    }
    int number = value.intValue();
    if (number < min || number > max) throw new IllegalArgumentException("out of range: " + key);
    return number;
  }

  private static String requiredText(ObjectNode source, String key) {
    JsonNode value = source.get(key);
    if (value == null || !value.isTextual() || value.textValue().isBlank()) {
      throw new IllegalArgumentException("text required: " + key);
    }
    return value.textValue();
  }

  private static String bounded(String value) {
    if (value == null) return "";
    return value.length() <= 1_024 ? value : value.substring(0, 1_024);
  }

  private static long elapsedMillis(long startNanos) {
    return Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
  }

  private static String sha(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (Exception unavailable) {
      throw new IllegalStateException("SHA-256 unavailable", unavailable);
    }
  }

  private static void writeJson(Path path, ObjectNode value) throws IOException {
    writeNew(path, JSON.encodeCanonical(value).copyToByteArray());
  }

  private static void writeNew(Path path, byte[] bytes) throws IOException {
    Files.write(path, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
  }
}
