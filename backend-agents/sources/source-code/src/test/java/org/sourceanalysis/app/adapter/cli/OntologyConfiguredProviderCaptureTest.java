package org.sourceanalysis.app.adapter.cli;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.provider.StructuredModelRawCapture;
import org.sourceanalysis.app.adapter.provider.StructuredModelRequest;
import org.sourceanalysis.app.adapter.provider.StructuredModelResponse;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.runtime.modeljob.ModelJobExecutionConfiguration;

class OntologyConfiguredProviderCaptureTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String RUN_ID = "analysis-run:" + "1".repeat(64);
  private static final byte[] COMPLETE_RESPONSE =
      "{\n  \"answer\" : 1,\n  \"message\" : \"raw\"\n}\n".getBytes(StandardCharsets.UTF_8);
  private static final byte[] MALFORMED_RESPONSE =
      "{\n  \"answer\" : }\n".getBytes(StandardCharsets.UTF_8);

  @TempDir Path temporaryDirectory;

  private Path executable;
  private Path responseFile;
  private Path counterFile;
  private Path configurationFile;

  @BeforeEach
  void setUp() throws Exception {
    temporaryDirectory = temporaryDirectory.toRealPath();
    Path home = existingHome();
    Assumptions.assumeTrue(Files.isDirectory(home, LinkOption.NOFOLLOW_LINKS));

    executable = temporaryDirectory.resolve("fake-codex");
    responseFile = temporaryDirectory.resolve(".fake-response");
    counterFile = temporaryDirectory.resolve(".exec-count");
    configurationFile = temporaryDirectory.resolve("run-config.json");

    Files.writeString(
        executable, fakeCodexScript(), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
    assertTrue(executable.toFile().setExecutable(true, false));
    Files.write(responseFile, COMPLETE_RESPONSE, StandardOpenOption.CREATE_NEW);
    Files.deleteIfExists(counterFile);
    writeConfiguration();
  }

  @Test
  void capturesExactRawBytesThroughConfiguredOntologyProvider() throws Exception {
    ModelJobExecutionConfiguration execution = modelConfiguration();
    List<StructuredModelRawCapture> captures = new ArrayList<>();

    StructuredModelResponse response =
        execution
            .binding("ontologySingleEntry", 0)
            .provider()
            .generate(simpleRequest(), captures::add);

    assertEquals(1, captures.size());
    StructuredModelRawCapture capture = captures.get(0);
    assertEquals(StructuredModelRawCapture.Status.COMPLETE, capture.status());
    assertEquals(COMPLETE_RESPONSE.length, capture.actualBytes());
    assertArrayEquals(COMPLETE_RESPONSE, capture.capturedUtf8().copyToByteArray());

    byte[] canonical =
        CANONICAL
            .canonicalizeStrictJson(ImmutableBytes.copyOf(COMPLETE_RESPONSE))
            .copyToByteArray();
    assertArrayEquals(canonical, response.responseJson().copyToByteArray());
    assertFalse(
        java.util.Arrays.equals(COMPLETE_RESPONSE, response.responseJson().copyToByteArray()));
    assertEquals("1", Files.readString(counterFile, StandardCharsets.UTF_8).trim());
  }

  @Test
  void capturesMalformedRawBytesBeforeFailureAndDoesNotRetryExec() throws Exception {
    Files.write(responseFile, MALFORMED_RESPONSE, StandardOpenOption.TRUNCATE_EXISTING);

    ModelJobExecutionConfiguration execution = modelConfiguration();
    List<StructuredModelRawCapture> captures = new ArrayList<>();

    assertThrows(
        RuntimeException.class,
        () ->
            execution
                .binding("ontologySingleEntry", 0)
                .provider()
                .generate(simpleRequest(), captures::add));

    assertEquals(1, captures.size());
    StructuredModelRawCapture capture = captures.get(0);
    assertEquals(StructuredModelRawCapture.Status.COMPLETE, capture.status());
    assertEquals(MALFORMED_RESPONSE.length, capture.actualBytes());
    assertArrayEquals(MALFORMED_RESPONSE, capture.capturedUtf8().copyToByteArray());
    assertEquals("1", Files.readString(counterFile, StandardCharsets.UTF_8).trim());
  }

  private ModelJobExecutionConfiguration modelConfiguration() throws Exception {
    Class<?> configurationType =
        Class.forName(OntologyConfiguredRuntime.class.getName() + "$Configuration");
    Method load = configurationType.getDeclaredMethod("load", Path.class);
    load.setAccessible(true);
    Object configuration = invoke(load, null, configurationFile);

    Method providerExecutionIdentity =
        OntologyConfiguredRuntime.class.getDeclaredMethod(
            "providerExecutionIdentity", configurationType);
    providerExecutionIdentity.setAccessible(true);
    Object providerIdentity = invoke(providerExecutionIdentity, null, configuration);
    Method identity = providerIdentity.getClass().getDeclaredMethod("identity");
    identity.setAccessible(true);
    ObjectNode expectedUseExecutionIdentity =
        (ObjectNode) invoke(identity, providerIdentity);

    Method factory =
        OntologyConfiguredRuntime.class.getDeclaredMethod(
            "modelConfiguration",
            configurationType,
            AnalysisRunId.class,
            OntologyProfile.class,
            ObjectNode.class);
    factory.setAccessible(true);
    return (ModelJobExecutionConfiguration)
        invoke(
            factory,
            null,
            configuration,
            AnalysisRunId.parse(RUN_ID),
            new OntologyProfile(Set.of(), true, Set.of(), 1, 20, 10, 20, 2_000_000, 100_000),
            expectedUseExecutionIdentity);
  }

  private StructuredModelRequest simpleRequest() {
    return new StructuredModelRequest(
        "capture-test",
        "ontologySingleEntry",
        "Return one JSON object.",
        ImmutableBytes.copyOf("{}".getBytes(StandardCharsets.UTF_8)),
        ImmutableBytes.copyOf(
            "{\"type\":\"object\",\"required\":[\"answer\",\"message\"]}"
                .getBytes(StandardCharsets.UTF_8)),
        4096);
  }

  private void writeConfiguration() throws Exception {
    Path runStore = Files.createDirectories(temporaryDirectory.resolve("run-store"));
    Path preparedArchive = Files.createDirectories(temporaryDirectory.resolve("prepared-archive"));
    Path journal = Files.createDirectories(temporaryDirectory.resolve("journal"));
    Path evidencePolicy = Files.createFile(temporaryDirectory.resolve("evidence.policy"));
    Path technicalPolicy = Files.createFile(temporaryDirectory.resolve("technical.policy"));
    Path sourcePolicy = Files.createFile(temporaryDirectory.resolve("source.policy"));
    Path outputPolicy = Files.createFile(temporaryDirectory.resolve("output.policy"));

    ObjectNode root = JSON.createObjectNode();
    root.put("schemaVersion", "repository-run-config-v5");

    ObjectNode paths = root.putObject("paths");
    paths.put("runStore", runStore.toRealPath().toString());
    paths.put("preparedSourceArchive", preparedArchive.toRealPath().toString());
    paths.put("journalDirectory", journal.toRealPath().toString());

    ObjectNode policies = root.putObject("policies");
    policies.put("evidence", evidencePolicy.toRealPath().toString());
    policies.put("technical", technicalPolicy.toRealPath().toString());
    policies.put("sourcePreparation", sourcePolicy.toRealPath().toString());
    policies.put("output", outputPolicy.toRealPath().toString());

    ObjectNode source = root.putObject("source");
    ObjectNode publication = source.putObject("preparedPublication");
    ObjectNode address = publication.putObject("address");
    address.put("runId", RUN_ID);
    address.put("analysisStepKey", "verified-source-inventory");
    publication.put("analysisStepArtifactRoot", "analysis-step-root:" + "0".repeat(64));
    publication.put("analysisStepReceiptId", "analysis-step-receipt:" + "0".repeat(64));
    publication.put("analysisStepReceiptSha256", "0".repeat(64));

    ObjectNode ontology = root.putObject("ontology");
    ontology.putObject("evidenceInput");
    ontology.putNull("navigationPublication");
    ontology.putNull("persistencePublication");
    ObjectNode profile = ontology.putObject("profile");
    profile.put("name", "gpt-5.6-luna");
    profile.put("reasoningEffort", "high");
    ontology.put("manifestFingerprint", "placeholder-manifest");
    ontology.putArray("selectedSingleTaskRefs");
    ontology.putArray("selectedPairTaskRefs");

    ObjectNode modelJobs = root.putObject("modelJobs");
    modelJobs.put("maxConcurrentJobs", 1);
    ObjectNode provider = modelJobs.putObject("provider");
    provider.put("kind", "codexSubscription");
    provider.put("executable", executable.toRealPath().toString());
    ObjectNode auth = provider.putObject("auth");
    auth.put("mode", "chatgpt");
    auth.put("codexHomeEnv", "HOME");
    provider.put("model", "gpt-5.6-luna");
    provider.put("reasoningEffort", "high");
    provider.put("timeoutSeconds", 30);
    provider.put("quotaScope", "ontology-capture-test");
    provider.put("maxConcurrentJobs", 1);

    Files.writeString(
        configurationFile,
        JSON.writeValueAsString(root),
        StandardCharsets.UTF_8,
        StandardOpenOption.CREATE_NEW);
  }

  private Path existingHome() throws Exception {
    String configured = System.getenv("HOME");
    Assumptions.assumeTrue(configured != null && !configured.isBlank());
    Path home = Path.of(configured);
    Assumptions.assumeTrue(home.isAbsolute());
    Assumptions.assumeTrue(!Files.isSymbolicLink(home));
    Assumptions.assumeTrue(Files.isDirectory(home, LinkOption.NOFOLLOW_LINKS));
    Path real = home.toRealPath();
    Assumptions.assumeTrue(real.equals(home.normalize()));
    return real;
  }

  private static String fakeCodexScript() {
    return "#!/bin/sh\n"
        + "set -eu\n"
        + "script_dir=$(CDPATH= cd -- \"$(dirname -- \"$0\")\" && pwd -P)\n"
        + "response=\"$script_dir/.fake-response\"\n"
        + "counter=\"$script_dir/.exec-count\"\n"
        + "if [ \"${1-}\" = \"login\" ] && [ \"${2-}\" = \"status\" ]; then\n"
        + "  printf '%s\\n' 'ChatGPT'\n"
        + "  exit 0\n"
        + "fi\n"
        + "if [ -f \"$counter\" ]; then count=$(cat \"$counter\"); else count=0; fi\n"
        + "count=$((count + 1))\n"
        + "printf '%s' \"$count\" > \"$counter\"\n"
        + "cat > /dev/null\n"
        + "output=''\n"
        + "take_next=0\n"
        + "for argument in \"$@\"; do\n"
        + "  if [ \"$take_next\" -eq 1 ]; then output=\"$argument\"; take_next=0; continue; fi\n"
        + "  case \"$argument\" in\n"
        + "    --output-last-message) take_next=1 ;;\n"
        + "    --output-last-message=*) output=\"${argument#--output-last-message=}\" ;;\n"
        + "  esac\n"
        + "done\n"
        + "if [ -z \"$output\" ]; then exit 65; fi\n"
        + "cat \"$response\" > \"$output\"\n";
  }

  private static Object invoke(Method method, Object target, Object... arguments) throws Exception {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException failure) {
      Throwable cause = failure.getCause();
      if (cause instanceof RuntimeException runtime) throw runtime;
      if (cause instanceof Error error) throw error;
      throw new AssertionError(cause);
    }
  }
}
