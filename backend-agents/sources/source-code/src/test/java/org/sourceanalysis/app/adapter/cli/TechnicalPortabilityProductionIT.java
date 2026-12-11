package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * Opt-in native-CLI acceptance: real JDT/Node/official dependencies, no injected engine or model.
 */
class TechnicalPortabilityProductionIT {
  private static final ObjectMapper JSON = new ObjectMapper();
  private final Path framework = Path.of("").toAbsolutePath().normalize();
  private final Map<String, Object> receipts = new LinkedHashMap<>();

  @Test
  void realToolsPublishAndReopenDirectAndTransitiveEntryEvidence() throws Exception {
    Path work = requiredPath("sourceanalysis.portability.workDirectory");
    Path distribution = requiredPath("sourceanalysis.portability.jdtInstallation");
    Path toolJava = requiredPath("sourceanalysis.portability.toolJavaHome");
    Path targetJava = requiredPath("sourceanalysis.portability.targetJavaHome");
    Path node = requiredPath("sourceanalysis.portability.nodeExecutable");
    assertThat(distribution.resolve("bin/jdtls")).isRegularFile();
    assertThat(toolJava.resolve("bin/java")).isExecutable();
    assertThat(targetJava.resolve("bin/java")).isExecutable();
    assertThat(node).isExecutable();
    assertThat(
            framework.resolve(
                "tools/jdt-syntax-helper/target/source-code-analysis-jdt-syntax-helper.jar"))
        .as("real same-release helper is mandatory; never skip or inject an engine")
        .isRegularFile();
    Files.createDirectories(work);
    for (boolean transitive : List.of(false, true)) {
      Path variant = work.resolve(transitive ? "transitive" : "direct");
      Path source = variant.resolve("source");
      copyFixture(source);
      exportOfficialInputs(variant, source, transitive, targetJava);
      Path store = variant.resolve("store");
      Path preparation = variant.resolve("preparations");
      Files.createDirectories(store);
      Files.createDirectories(preparation);
      Path sourcePolicy =
          framework.resolve(
              "tools/repository-run/prepared-source-with-readiness-and-exclusions-policy-set.json");
      Path policy =
          framework.resolve(
              "tools/repository-run/technical-portability-entry-evidence-artifact-policy-set.json");
      Path prepareConfig =
          write(
              variant.resolve("prepare.yaml"),
              """
              schemaVersion: source-preparation-config-with-readiness-and-exclusions
              source:
                kind: DIRECTORY
                identity: portability-%s
                root: %s
              exclusions: [{path: target, kind: DIRECTORY}]
              limits:
                maxFiles: 64
                maxTotalBytes: 1048576
              paths:
                preparationWorkspace: %s
                runStore: %s
              policyRegistry: %s
              """
                  .formatted(
                      transitive ? "transitive" : "direct",
                      source,
                      preparation,
                      store,
                      sourcePolicy));
      String prepared =
          cli(variant, "prepare", prepareConfig, targetJava, "prepare-source", "--format", "json")
              .path("runId")
              .asText();
      assertThat(prepared).startsWith("analysis-run:");
      String storage =
          """
          source:
            preparationRunId: %s
          storage:
            root: %s
            preparedSourceArchive: %s
            sourcePreparationPolicyRegistry: %s
            artifactPolicyRegistry: %s
          """
              .formatted(
                  prepared,
                  store,
                  preparation.resolve("prepared-source-archive"),
                  sourcePolicy,
                  policy);
      Path config =
          write(
              variant.resolve("technical.yaml"),
              """
              schemaVersion: technical-analysis-config-v2
              """
                  + storage
                  + """
                  java:
                    frameworkDiscovery: admitted-module-classpath
                    compilationInput:
                      projectDirectory: %s
                      modules:
                        - modulePath: .
                          classpathFile: %s
                          classpathSeparator: ':'
                          effectivePomFile: %s
                          targetJavaHome: %s
                    jdtInstallation: %s
                    toolJavaHome: %s
                  frontend:
                    enabled: true
                    nodeExecutable: %s
                    sourceRoots: [ui]
                    configurationFiles: []
                    aliases: {}
                    httpMappings: []
                  persistence:
                    plugins: [mybatis]
                  readingMaterials:
                    maxPacketUtf8Bytes: 1048576
                    maxEntriesPerPacket: 12
                  """
                      .formatted(
                          source,
                          source.resolve("target/compile.classpath"),
                          source.resolve("target/effective-pom.xml"),
                          targetJava,
                          distribution,
                          toolJava,
                          node));
      String collected =
          completed(
              cli(variant, "collect", config, targetJava, "collect-code", "--format", "json"));
      String capability =
          artifact(variant, "capability", config, targetJava, collected, "CAPABILITY_REPORT");
      assertThat(capability)
          .contains("application-capabilities-from-admitted-classpath", "AVAILABLE");
      String entries = artifact(variant, "entries", config, targetJava, collected, "ENTRY_POINTS");
      assertThat(entries).contains("/records/list", "RecordsController");
      String frontend =
          artifact(variant, "frontend", config, targetJava, collected, "FRONTEND_HTTP_INDEX");
      assertThat(frontend)
          .contains("/records/list", "COMPONENT_METHOD_BINDING_UNRESOLVED", "ArchiveView.vue");
      String persisted =
          completed(
              cli(
                  variant,
                  "persistence",
                  config,
                  targetJava,
                  "analyze-persistence",
                  "--code-run",
                  collected,
                  "--format",
                  "json"));
      String persistence =
          artifact(variant, "sql", config, targetJava, persisted, "PERSISTENCE_MATERIAL_INDEX");
      assertThat(persistence).contains("record_item", "RecordMapper", "count");
      Path entryConfig =
          write(
              variant.resolve("entry.yaml"),
              "schemaVersion: technical-analysis-config-v3\n"
                  + storage
                  + """
                  entryEvidence:
                    httpMappings: []
                    maxEntryUtf8Bytes: 1048576
                    maxPublicationUtf8Bytes: 2097152
                    maxEntries: 16
                  """);
      String assembled =
          completed(
              cli(
                  variant,
                  "assemble",
                  entryConfig,
                  targetJava,
                  "assemble-materials",
                  "--persistence-run",
                  persisted,
                  "--product",
                  "entry-evidence-v2",
                  "--format",
                  "json"));
      String index =
          artifact(
              variant, "entry-index", entryConfig, targetJava, assembled, "ENTRY_EVIDENCE_INDEX");
      var matcher = java.util.regex.Pattern.compile("entry:[0-9a-f]{64}").matcher(index);
      assertThat(matcher.find()).as("real discovered entry was formally published").isTrue();
      String entryId = matcher.group();
      String entry =
          rawCli(
              variant,
              "entry",
              entryConfig,
              targetJava,
              "artifact",
              "--run",
              assembled,
              "--key",
              "ENTRY_EVIDENCE",
              "--entry-id",
              entryId,
              "--max-bytes",
              "2097152");
      assertThat(entry)
          .contains(
              "RecordsController",
              "RecordService",
              "RecordMapper",
              "record_item",
              "ArchiveView.vue",
              "recordClient.js",
              "endpoint",
              "COMPONENT_METHOD_BINDING_UNRESOLVED");
      JsonNode reopened =
          cli(
              variant,
              "inspect",
              entryConfig,
              targetJava,
              "inspect",
              "--run",
              assembled,
              "--format",
              "json");
      assertThat(reopened.toString()).contains(assembled, "FINISHED");
      receipts.put(
          variant.getFileName().toString(),
          Map.of(
              "preparationRun",
              prepared,
              "collectRun",
              collected,
              "persistenceRun",
              persisted,
              "entryRun",
              assembled,
              "entryId",
              entryId));
      JSON.writerWithDefaultPrettyPrinter()
          .writeValue(work.resolve("completed-variants.json").toFile(), receipts);
    }
  }

  private void exportOfficialInputs(Path variant, Path source, boolean transitive, Path javaHome)
      throws Exception {
    List<String> goals =
        new ArrayList<>(List.of("mvn", "-o", "-DskipTests", "-Dmaven.test.skip=true"));
    Path buildRoot = source;
    if (transitive) {
      Path starter = variant.resolve("internal-platform");
      String original = Files.readString(source.resolve("pom.xml"));
      write(starter.resolve("pom.xml"), original.replace("records-service", "shared-runtime"));
      write(
          source.resolve("pom.xml"),
          original.replaceFirst(
              "(?s)<dependencies>.*?</dependencies>",
              """
              <dependencies><dependency><groupId>org.sourceanalysis.acceptance</groupId>
              <artifactId>shared-runtime</artifactId><version>1.0</version></dependency></dependencies>
              """));
      write(
          variant.resolve("pom.xml"),
          """
          <project xmlns="http://maven.apache.org/POM/4.0.0"><modelVersion>4.0.0</modelVersion>
          <groupId>org.sourceanalysis.acceptance</groupId><artifactId>acceptance-reactor</artifactId><version>1.0</version>
          <packaging>pom</packaging><modules><module>internal-platform</module><module>source</module></modules></project>
          """);
      buildRoot = variant;
    }
    goals.addAll(
        List.of(
            "package",
            "org.apache.maven.plugins:maven-dependency-plugin:3.7.0:build-classpath",
            "-DincludeScope=compile",
            "-Dmdep.outputFile=target/compile.classpath"));
    command(variant, "maven-classpath", buildRoot, javaHome, goals, false);
    command(
        variant,
        "maven-effective-pom",
        source,
        javaHome,
        List.of(
            "mvn",
            "-o",
            "org.apache.maven.plugins:maven-help-plugin:3.5.2:effective-pom",
            "-Doutput=target/effective-pom.xml"),
        false);
    String classpath = Files.readString(source.resolve("target/compile.classpath"));
    assertThat(classpath).contains("spring-webmvc-6.1.6.jar", "mybatis-3.5.16.jar");
    if (transitive) assertThat(classpath).contains("shared-runtime-1.0.jar");
  }

  private void copyFixture(Path destination) throws IOException {
    Path fixture =
        framework.resolve("src/test/resources/analysis/technical/portability-production/project");
    try (var files = Files.walk(fixture)) {
      for (Path source : files.toList()) {
        Path target = destination.resolve(fixture.relativize(source));
        if (Files.isDirectory(source)) Files.createDirectories(target);
        else Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
      }
    }
  }

  private String artifact(
      Path variant, String phase, Path config, Path javaHome, String run, String key)
      throws Exception {
    return rawCli(
        variant,
        phase,
        config,
        javaHome,
        "artifact",
        "--run",
        run,
        "--key",
        key,
        "--max-bytes",
        "2097152");
  }

  private JsonNode cli(Path variant, String phase, Path config, Path javaHome, String... args)
      throws Exception {
    return JSON.readTree(rawCli(variant, phase, config, javaHome, args));
  }

  private String rawCli(Path variant, String phase, Path config, Path javaHome, String... args)
      throws Exception {
    List<String> command =
        new ArrayList<>(
            List.of(
                framework.resolve("bin/source-analysis").toString(),
                "--config",
                config.toString()));
    command.addAll(List.of(args));
    return command(variant, phase, framework, javaHome, command, true);
  }

  private String command(
      Path variant, String phase, Path cwd, Path javaHome, List<String> args, boolean cli)
      throws Exception {
    Path stdout = variant.resolve(phase + ".stdout");
    Path stderr = variant.resolve(phase + ".stderr");
    Files.createDirectories(variant);
    List<String> measured = new ArrayList<>();
    if (Boolean.getBoolean("sourceanalysis.portability.measure"))
      measured.addAll(List.of("/usr/bin/time", "-l"));
    measured.addAll(args);
    ProcessBuilder builder =
        new ProcessBuilder(measured)
            .directory(cwd.toFile())
            .redirectOutput(stdout.toFile())
            .redirectError(stderr.toFile());
    var environment = builder.environment();
    environment.put("JAVA_HOME", javaHome.toString());
    environment.put("SOURCE_ANALYSIS_JAVA_HOME", javaHome.toString());
    // JDT also probes installed legacy JDKs: global options must be understood by Java 8.
    environment.put("JAVA_TOOL_OPTIONS", "-Xmx768m");
    environment.remove("NODE_PATH");
    environment.remove("NODE_OPTIONS");
    environment.remove("ONTOLOGY_CODEX_HOME");
    environment.remove("OPENAI_API_KEY");
    if (cli)
      environment.put(
          "SOURCE_ANALYSIS_CLASSPATH", required("sourceanalysis.portability.runtimeClasspath"));
    long start = System.nanoTime();
    Process process = builder.start();
    if (!process.waitFor(Duration.ofMinutes(4).toMillis(), TimeUnit.MILLISECONDS)) {
      process.descendants().forEach(ProcessHandle::destroyForcibly);
      process.destroyForcibly();
      throw new AssertionError("native phase timed out: " + phase + "; see " + stderr);
    }
    JSON.writerWithDefaultPrettyPrinter()
        .writeValue(
            variant.resolve(phase + "-receipt.json").toFile(),
            Map.of(
                "command",
                args,
                "exitCode",
                process.exitValue(),
                "elapsedSeconds",
                (System.nanoTime() - start) / 1e9,
                "pid",
                process.pid(),
                "applicationRoot",
                framework.resolve("target/classes").toString()));
    assertThat(process.exitValue())
        .withFailMessage(
            "native %s failed; stderr=%s stdout=%s",
            phase, Files.readString(stderr), Files.readString(stdout))
        .isZero();
    return Files.readString(stdout);
  }

  private static String completed(JsonNode result) {
    assertThat(result.path("schemaVersion").asText())
        .isEqualTo("source-analysis-command-result-v1");
    assertThat(result.path("lifecycleState").asText())
        .as(result.toPrettyString())
        .isEqualTo("FINISHED");
    assertThat(result.path("technical").path("continuationStatus").asText()).isEqualTo("READY");
    return result.path("runId").asText();
  }

  private static Path write(Path path, String text) throws IOException {
    Files.createDirectories(path.getParent());
    return Files.writeString(path, text);
  }

  private static Path requiredPath(String name) {
    Path path = Path.of(required(name));
    assertThat(path).isAbsolute();
    return path;
  }

  private static String required(String name) {
    String value = System.getProperty(name);
    assertThat(value).as("explicit production acceptance property " + name).isNotBlank();
    return value;
  }
}
