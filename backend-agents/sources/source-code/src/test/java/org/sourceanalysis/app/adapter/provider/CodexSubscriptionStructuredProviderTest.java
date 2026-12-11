package org.sourceanalysis.app.adapter.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.fail;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.artifact.ImmutableBytes;

/** Public-seam contract for the locally logged-in, read-only Codex Subscription Provider. */
class CodexSubscriptionStructuredProviderTest {

  @TempDir Path temporaryDirectory;

  @Test
  void retainsRequestAndOutcomeObservationsForARealSuccessfulProcess() throws Exception {
    Path executable = temporaryDirectory.resolve("fake-codex-observed-success");
    Files.writeString(
        executable,
        """
        #!/bin/sh
        set -eu
        if [ "$1" = "login" ]; then
          printf 'Logged in using ChatGPT\\n'
          exit 0
        fi
        if [ "$1" = "--version" ]; then
          printf 'codex-cli 0.1.0-fake\\n'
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
        cat >/dev/null
        printf '{"answer":"ok"}' > "$output"
        printf 'SUCCESS_STDOUT\\n'
        printf 'SUCCESS_STDERR\\n' >&2
        """,
        StandardCharsets.UTF_8);
    assertThat(executable.toFile().setExecutable(true, true)).isTrue();
    List<ObjectNode> observations = new ArrayList<>();
    CodexSubscriptionStructuredProvider provider =
        observingRefinementProvider(
            new CodexSubscriptionProfile(
                executable, "gpt-5.6-luna", "low", Duration.ofSeconds(10)),
            ignored -> record -> observations.add(observationJson(record)));

    StructuredModelResponse response = provider.generate(observedRequest("native:first"));

    assertThat(new String(response.responseJson().copyToByteArray(), StandardCharsets.UTF_8))
        .isEqualTo("{\"answer\":\"ok\"}");
    assertThat(observations).as("actual process REQUEST and OUTCOME records").hasSize(2);
    assertThat(observations.get(0).path("event").asText()).isEqualTo("REQUEST");
    assertThat(observations.get(1).path("event").asText()).isEqualTo("OUTCOME");
    assertThat(observations.get(0).path("invocationId").asText()).isNotBlank();
    assertThat(observations.get(1).path("invocationId").asText())
        .isEqualTo(observations.get(0).path("invocationId").asText());
  }

  @Test
  void createsOneObserverPerActualRequestAndPreflightsOnlyOnce() throws Exception {
    Path calls = temporaryDirectory.resolve("cli-calls");
    Path executable =
        writeProviderScript(
            "fake-codex-per-request",
            "printf '%s\\n' \"$1\" >> " + shellQuote(calls),
            "{\"answer\":\"ok\"}",
            false);
    List<StructuredModelRequest> factoryRequests = new ArrayList<>();
    Map<String, List<ObjectNode>> perTask = new LinkedHashMap<>();
    CodexSubscriptionStructuredProvider provider =
        observingRefinementProvider(
            profile(executable),
            request -> {
              factoryRequests.add(request);
              List<ObjectNode> records = new ArrayList<>();
              perTask.put(request.taskId(), records);
              return record -> records.add(observationJson(record));
            });
    StructuredModelRequest first = observedRequest("native:read");
    StructuredModelRequest second = observedRequest("native:check");

    assertThat(provider.generate(first).responseJson())
        .isEqualTo(provider.generate(second).responseJson());

    assertThat(factoryRequests).containsExactly(first, second);
    assertThat(perTask.keySet()).containsExactly("native:read", "native:check");
    assertThat(perTask.get("native:read")).hasSize(2);
    assertThat(perTask.get("native:check")).hasSize(2);
    assertThat(perTask.get("native:read").get(0).path("invocationId").asText())
        .isNotEqualTo(perTask.get("native:check").get(0).path("invocationId").asText());
    ObjectNode requestDetails = (ObjectNode) perTask.get("native:read").get(0).path("details");
    assertThat(requestDetails.path("cliVersion").path("status").asText()).isEqualTo("OBSERVED");
    assertThat(requestDetails.path("cliVersion").path("text").asText())
        .isEqualTo("codex-cli 0.1.0-fake");
    assertThat(requestDetails.path("cliVersion").path("launcherSha256").asText())
        .isEqualTo(requestDetails.path("launcher").path("sha256").asText());
    List<String> cliCalls = Files.readAllLines(calls);
    assertThat(cliCalls.stream().filter("login"::equals).count()).isEqualTo(1);
    assertThat(cliCalls.stream().filter("--version"::equals).count()).isEqualTo(1);
    assertThat(cliCalls.stream().filter("--no-daemon"::equals).count()).isEqualTo(2);
  }

  @Test
  void observedFastFailureBelongsToItsOwnInvocationAndPreservesThePriorRaw() throws Exception {
    Path attempts = temporaryDirectory.resolve("fast-attempts");
    String attemptFile = shellQuote(attempts);
    Path executable = writeProviderScript("fake-fast-observed-failure", """
        if [ "$1" = "--no-daemon" ]; then
          printf 'exec\\n' >> %s
          if [ "$(wc -l < %s)" -gt 1 ]; then
            cat >/dev/null
            exit 19
          fi
        fi
        """.formatted(attemptFile, attemptFile), "{\"answer\":\"ok\"}", false);
    Map<String, List<ObjectNode>> perTask = new LinkedHashMap<>();
    var provider = CodexSubscriptionStructuredProvider.forFastProvidedMaterials(profile(executable), request -> {
      List<ObjectNode> records = new ArrayList<>();
      perTask.put(request.taskId(), records);
      return record -> records.add(record.toJson());
    });
    List<StructuredModelRawCapture> raw = new ArrayList<>();

    provider.generate(observedRequest("native:read"), raw::add);
    Throwable error = catchThrowable(() -> provider.generate(observedRequest("native:check"), raw::add));

    assertThat(error).isInstanceOfSatisfying(StructuredModelProviderFailure.class, failure -> {
      assertThat(failure.requestStarted()).isTrue();
      assertThat(failure.requestEnded()).isTrue();
    });
    assertThat(Files.readAllLines(attempts)).containsExactly("exec", "exec");
    assertThat(raw).hasSize(1);
    assertThat(raw.get(0).capturedUtf8()).isEqualTo(ImmutableBytes.copyOf("{\"answer\":\"ok\"}".getBytes(StandardCharsets.UTF_8)));
    assertThat(perTask.keySet()).containsExactly("native:read", "native:check");
    for (List<ObjectNode> records : perTask.values()) {
      assertThat(records).hasSize(2);
      assertThat(records.get(0).path("event").asText()).isEqualTo("REQUEST");
      assertThat(records.get(1).path("event").asText()).isEqualTo("OUTCOME");
      assertThat(records.get(0).path("invocationId")).isEqualTo(records.get(1).path("invocationId"));
      assertThat(records.get(0).at("/details/serviceTier").asText()).isEqualTo("fast");
      assertThat(records.get(0).at("/details/fastMode").asBoolean()).isTrue();
    }
    assertThat(perTask.get("native:read").get(0).path("invocationId"))
        .isNotEqualTo(perTask.get("native:check").get(0).path("invocationId"));
    assertThat(perTask.get("native:read").get(1).at("/details/exitCode").asInt(-1)).isZero();
    assertThat(perTask.get("native:check").get(1).at("/details/exitCode").asInt(-1)).isEqualTo(19);
  }

  @Test
  void observerFactoryAndConsumerFailuresPreserveSuccessfulBusinessResponse() throws Exception {
    Path executable =
        writeProviderScript("fake-codex-observer-failure", "", "{\"answer\":\"ok\"}", false);
    AtomicInteger factoryCalls = new AtomicInteger();
    CodexSubscriptionStructuredProvider failingFactory =
        observingRefinementProvider(
            profile(executable),
            request -> {
              factoryCalls.incrementAndGet();
              throw new IllegalStateException("PRIVATE_SINK_UNWRITABLE");
            });
    AtomicInteger observationCalls = new AtomicInteger();
    CodexSubscriptionStructuredProvider failingObserver =
        observingRefinementProvider(
            profile(executable),
            request ->
                record -> {
                  observationCalls.incrementAndGet();
                  throw new IllegalStateException("PRIVATE_SINK_UNWRITABLE");
                });
    StructuredModelRequest request = observedRequest("native:completed");
    List<StructuredModelRawCapture> raw = new ArrayList<>();

    StructuredModelResponse factoryResponse = failingFactory.generate(request, raw::add);
    StructuredModelResponse observerResponse = failingObserver.generate(request, raw::add);

    assertThat(factoryCalls).hasValue(1);
    assertThat(observationCalls).hasValue(2);
    assertThat(factoryResponse.responseJson()).isEqualTo(observerResponse.responseJson());
    assertThat(new String(observerResponse.responseJson().copyToByteArray(), StandardCharsets.UTF_8))
        .isEqualTo("{\"answer\":\"ok\"}");
    assertThat(raw).hasSize(2);
    assertThat(raw)
        .allSatisfy(
            capture ->
                assertThat(capture.status()).isEqualTo(StructuredModelRawCapture.Status.COMPLETE));
  }

  @Test
  void recordsUnavailableCliVersionWithoutFailingTheCompletedBusinessRequest() throws Exception {
    Path executable =
        writeProviderScript("fake-codex-no-version", "", "{\"answer\":\"ok\"}", true);
    List<ObjectNode> records = new ArrayList<>();
    CodexSubscriptionStructuredProvider provider =
        observingRefinementProvider(
            profile(executable), ignored -> record -> records.add(observationJson(record)));

    StructuredModelResponse response = provider.generate(observedRequest("native:version"));

    assertThat(new String(response.responseJson().copyToByteArray(), StandardCharsets.UTF_8))
        .isEqualTo("{\"answer\":\"ok\"}");
    assertThat(records).hasSize(2);
    assertThat(records.get(0).path("details").path("cliVersion").path("status").asText())
        .isEqualTo("UNAVAILABLE");
    assertThat(records.get(1).path("details").path("requestEnded").asBoolean()).isTrue();
  }

  @Test
  void preservesRawProcessOutcomeWhenProviderRejectsInvalidOrOversizedBusinessJson()
      throws Exception {
    assertRejectedResponseIsObserved("invalid", "not-json", 1_024, "INVALID_JSON");
    assertRejectedResponseIsObserved(
        "oversized", "{\"answer\":\"too large\"}", 8, "RESPONSE_BUDGET_EXCEEDED");
  }

  private void assertRejectedResponseIsObserved(
      String name, String responseText, int outputLimit, String reason) throws Exception {
    Path executable = writeProviderScript("fake-codex-" + name, "", responseText, false);
    List<ObjectNode> records = new ArrayList<>();
    CodexSubscriptionStructuredProvider provider =
        observingRefinementProvider(
            profile(executable), ignored -> record -> records.add(observationJson(record)));
    StructuredModelRequest ordinary = observedRequest("native:" + name);
    StructuredModelRequest request =
        new StructuredModelRequest(
            ordinary.taskId(),
            ordinary.taskKind(),
            ordinary.systemInstructions(),
            ordinary.untrustedInputJson(),
            ordinary.outputJsonSchema(),
            outputLimit);
    List<StructuredModelRawCapture> raw = new ArrayList<>();

    Throwable thrown = catchThrowable(() -> provider.generate(request, raw::add));

    assertThat(thrown).isInstanceOf(StructuredModelProviderFailure.class);
    StructuredModelProviderFailure failure = (StructuredModelProviderFailure) thrown;
    assertThat(failure.reasonCode()).isEqualTo(reason);
    assertThat(failure.requestStarted()).isTrue();
    assertThat(failure.requestEnded()).isTrue();
    assertThat(failure.rawResponse())
        .hasValue(ImmutableBytes.copyOf(responseText.getBytes(StandardCharsets.UTF_8)));
    assertThat(raw).hasSize(1);
    assertThat(records).hasSize(2);
    ObjectNode outcome = (ObjectNode) records.get(1).path("details");
    assertThat(outcome.path("requestStarted").asBoolean()).isTrue();
    assertThat(outcome.path("requestEnded").asBoolean()).isTrue();
    assertThat(outcome.path("exitCode").asInt(-1)).isZero();
    assertThat(outcome.path("response").path("sha256").asText())
        .isEqualTo(
            ProcessCodexSubscriptionCommandTest.sha256(responseText.getBytes(StandardCharsets.UTF_8)));
  }

  @Test
  void sendsOneBoundedStructuredRequestToTheConfiguredLunaHighCommandWithoutApiCredentials()
      throws Exception {
    Class<?> providerType =
        requireType("org.sourceanalysis.app.adapter.provider.CodexSubscriptionStructuredProvider");
    Class<?> profileType =
        requireType("org.sourceanalysis.app.adapter.provider.CodexSubscriptionProfile");
    Class<?> commandType =
        requireType("org.sourceanalysis.app.adapter.provider.CodexSubscriptionCommand");
    Object profile =
        profileType
            .getConstructor(Path.class, String.class, String.class, Duration.class)
            .newInstance(Path.of("/trusted/codex"), "gpt-5.6-luna", "high", Duration.ofSeconds(30));
    AtomicReference<Object[]> invocation = new AtomicReference<>();
    AtomicInteger preflightCalls = new AtomicInteger();
    Object command =
        Proxy.newProxyInstance(
            commandType.getClassLoader(),
            new Class<?>[] {commandType},
            recordingCommand(invocation, preflightCalls));
    Object provider =
        providerType.getConstructor(profileType, commandType).newInstance(profile, command);
    StructuredModelRequest request =
        new StructuredModelRequest(
            "activity:replenishment",
            "ACTIVITY_DRAFT",
            "只用中文返回 JSON。",
            ImmutableBytes.copyOf(
                "{\"allowlistedRefs\":[\"S1\"]}".getBytes(StandardCharsets.UTF_8)),
            ImmutableBytes.copyOf("{\"type\":\"object\"}".getBytes(StandardCharsets.UTF_8)),
            1_024);

    StructuredModelResponse response =
        (StructuredModelResponse)
            invoke(
                providerType.getMethod("generate", StructuredModelRequest.class),
                provider,
                request);

    assertThat(invocation.get()).isNotNull();
    assertThat(preflightCalls).hasValue(1);
    assertThat((String) invocation.get()[1])
        .contains("只用中文返回 JSON。", "allowlistedRefs", "S1")
        .doesNotContain("OPENAI_API_KEY", "api key");
    assertThat(invocation.get()[2]).isEqualTo(request.outputJsonSchema());
    assertThat(new String(response.responseJson().copyToByteArray(), StandardCharsets.UTF_8))
        .isEqualTo("{\"answer\":\"ok\"}");
    assertThat(response.runtimeIdentity().upstreamProvider()).isEqualTo("codex_subscription");
    assertThat(response.runtimeIdentity().model()).isEqualTo("gpt-5.6-luna");
    assertThat(response.runtimeIdentity().reasoningEffort()).isEqualTo("high");
    assertThat(response.runtimeIdentity().sandbox()).isEqualTo("read-only");
  }

  @Test
  void canonicalizesAValidButNoncanonicalExternalJsonResponseBeforeReturningIt() throws Exception {
    Class<?> providerType =
        requireType("org.sourceanalysis.app.adapter.provider.CodexSubscriptionStructuredProvider");
    Class<?> profileType =
        requireType("org.sourceanalysis.app.adapter.provider.CodexSubscriptionProfile");
    Class<?> commandType =
        requireType("org.sourceanalysis.app.adapter.provider.CodexSubscriptionCommand");
    Object profile =
        profileType
            .getConstructor(Path.class, String.class, String.class, Duration.class)
            .newInstance(Path.of("/trusted/codex"), "gpt-5.6-luna", "high", Duration.ofSeconds(30));
    Object command =
        Proxy.newProxyInstance(
            commandType.getClassLoader(),
            new Class<?>[] {commandType},
            (proxy, method, arguments) ->
                "preflight".equals(method.getName())
                    ? null
                    : ImmutableBytes.copyOf(
                        "{\n  \"items\" : [ \"x\" ],\n  \"answer\" : \"ok\"\n}"
                            .getBytes(StandardCharsets.UTF_8)));
    Object provider =
        providerType.getConstructor(profileType, commandType).newInstance(profile, command);

    StructuredModelResponse response =
        (StructuredModelResponse)
            invoke(
                providerType.getMethod("generate", StructuredModelRequest.class),
                provider,
                new StructuredModelRequest(
                    "activity:test",
                    "ACTIVITY_DRAFT",
                    "只用中文返回 JSON。",
                    ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8)),
                    ImmutableBytes.copyOf("{\"type\":\"object\"}".getBytes(StandardCharsets.UTF_8)),
                    1_024));

    assertThat(new String(response.responseJson().copyToByteArray(), StandardCharsets.UTF_8))
        .isEqualTo("{\"answer\":\"ok\",\"items\":[\"x\"]}");
  }

  static CodexSubscriptionStructuredProvider observingRefinementProvider(
      CodexSubscriptionProfile profile,
      Function<StructuredModelRequest, Consumer<Object>> observerFactory)
      throws Exception {
    try {
      return (CodexSubscriptionStructuredProvider)
          CodexSubscriptionStructuredProvider.class
              .getMethod("forRefinementMaterials", CodexSubscriptionProfile.class, Function.class)
              .invoke(null, profile, observerFactory);
    } catch (NoSuchMethodException unavailable) {
      return CodexSubscriptionStructuredProvider.forRefinementMaterials(profile);
    } catch (InvocationTargetException failure) {
      throw new AssertionError(failure.getCause());
    }
  }

  static ObjectNode observationJson(Object record) {
    try {
      return (ObjectNode) record.getClass().getMethod("toJson").invoke(record);
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("CALL_OBSERVATION_JSON_UNAVAILABLE", failure);
    }
  }

  static StructuredModelRequest observedRequest(String taskId) {
    return new StructuredModelRequest(
        taskId,
        "ONTOLOGY_REFINEMENT_READ",
        "只返回给定材料的 JSON。",
        ImmutableBytes.copyOf("{\"neutral\":\"雪😀\"}".getBytes(StandardCharsets.UTF_8)),
        ImmutableBytes.copyOf("{\"type\":\"object\"}".getBytes(StandardCharsets.UTF_8)),
        1_024);
  }

  private CodexSubscriptionProfile profile(Path executable) {
    return new CodexSubscriptionProfile(executable, "gpt-5.6-luna", "low", Duration.ofSeconds(10));
  }

  private Path writeProviderScript(String name, String before, String response, boolean versionFails)
      throws Exception {
    Path executable = temporaryDirectory.resolve(name);
    Files.writeString(
        executable,
        "#!/bin/sh\nset -eu\n"
            + before
            + "\nif [ \"$1\" = \"login\" ]; then printf 'Logged in using ChatGPT'; exit 0; fi\n"
            + "if [ \"$1\" = \"--version\" ]; then "
            + (versionFails ? "exit 9" : "printf 'codex-cli 0.1.0-fake'; exit 0")
            + "; fi\n"
            + "output=\"\"\nwhile [ \"$#\" -gt 0 ]; do\n"
            + "  if [ \"$1\" = \"--output-last-message\" ]; then output=\"$2\"; shift 2; else shift; fi\n"
            + "done\ncat >/dev/null\nprintf '%s' "
            + shellQuote(response)
            + " > \"$output\"\nprintf 'PRIVATE_STDOUT'\nprintf 'PRIVATE_STDERR' >&2\n",
        StandardCharsets.UTF_8);
    assertThat(executable.toFile().setExecutable(true, true)).isTrue();
    return executable;
  }

  private static String shellQuote(Path path) {
    return shellQuote(path.toString());
  }

  private static String shellQuote(String value) {
    return "'" + value.replace("'", "'\\''") + "'";
  }

  private static InvocationHandler recordingCommand(
      AtomicReference<Object[]> invocation, AtomicInteger preflightCalls) {
    return (proxy, method, arguments) -> {
      if ("preflight".equals(method.getName())) {
        preflightCalls.incrementAndGet();
        return null;
      }
      if (!"execute".equals(method.getName()) || arguments.length != 3) {
        throw new AssertionError("unexpected Codex command interaction");
      }
      invocation.set(arguments.clone());
      return ImmutableBytes.copyOf("{\"answer\":\"ok\"}".getBytes(StandardCharsets.UTF_8));
    };
  }

  private static Class<?> requireType(String className) {
    try {
      return Class.forName(className);
    } catch (ClassNotFoundException missing) {
      fail("CODEX_SUBSCRIPTION_PROVIDER_NOT_IMPLEMENTED", missing);
      throw new AssertionError("unreachable");
    }
  }

  private static Object invoke(Method method, Object receiver, Object argument) throws Exception {
    try {
      return method.invoke(receiver, argument);
    } catch (InvocationTargetException failure) {
      throw new AssertionError(failure.getCause());
    }
  }
}
