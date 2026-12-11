package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The installed shell entry point must reject a stale runtime before invoking Java. */
class SourceAnalysisLauncherRuntimeTest {
  @TempDir Path temporary;

  @Test void declarationSelectsRuntimeWithoutExternalClasspath() throws Exception {
    Fixture f = fixture(); Result result = invoke(f, Map.of());
    assertThat(result.code()).as(result.text()).isZero();
    assertThat(result.text()).contains("JAVA_ENTERED", f.jar().toString(), f.dependency().toString(), "artifact", "dynamic-run");
  }

  @Test void oldFormalJarCannotOverrideDeclaredRuntime() throws Exception {
    Fixture f = fixture(); Path old = f.root().resolve("target/source-code-analysis-agent-old.jar");
    Files.writeString(old, "OLD");
    Result result = invoke(f, Map.of("SOURCE_ANALYSIS_CLASSPATH", old + ":" + f.dependency()));
    assertThat(result.code()).isEqualTo(2);
    assertThat(result.text()).contains("SOURCE_ANALYSIS_RUNTIME_CLASSPATH_CONFLICT").doesNotContain("JAVA_ENTERED");
  }

  @Test void missingDeclarationCannotFallBackToAnExternalJar() throws Exception {
    Fixture f = fixture(); Files.delete(f.declaration());
    Result result = invoke(f, Map.of("SOURCE_ANALYSIS_CLASSPATH", f.jar() + ":" + f.dependency()));
    assertThat(result.code()).isEqualTo(2);
    assertThat(result.text()).contains("SOURCE_ANALYSIS_RUNTIME_DECLARATION_MISSING").doesNotContain("JAVA_ENTERED");
  }

  @Test void modifiedJarIsRejectedBeforeJava() throws Exception {
    Fixture f = fixture(); Files.writeString(f.jar(), "CHANGED"); Result result = invoke(f, Map.of());
    assertThat(result.code()).isEqualTo(2);
    assertThat(result.text()).contains("SOURCE_ANALYSIS_RUNTIME_ARTIFACT_DRIFT").doesNotContain("JAVA_ENTERED");
  }

  @Test void changedDeclarationCannotSwitchAnExistingFlow() throws Exception {
    Fixture f = fixture(); String pin = sha(f.declaration());
    Files.writeString(f.declaration(), Files.readString(f.declaration()).replace("outerTemplateSha256=" + "a".repeat(64), "outerTemplateSha256=" + "b".repeat(64)));
    Result result = invoke(f, Map.of("SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256", pin));
    assertThat(result.code()).isEqualTo(2);
    assertThat(result.text()).contains("SOURCE_ANALYSIS_RUNTIME_CHANGED").doesNotContain("JAVA_ENTERED");
  }

  @Test void dependencyListDriftIsRejectedBeforeJava() throws Exception {
    Fixture f = fixture(); Files.writeString(f.classpath(), f.dependency() + ":other");
    Result result = invoke(f, Map.of());
    assertThat(result.code()).isEqualTo(2);
    assertThat(result.text()).contains("SOURCE_ANALYSIS_RUNTIME_CLASSPATH_DRIFT").doesNotContain("JAVA_ENTERED");
  }

  @Test void dependencyReplacementAtReadCannotLaunchMixedBuild() throws Exception {
    Fixture f = fixture();
    Path replacement = f.dependency().resolveSibling("replacement.jar"); Files.writeString(replacement, "NEW DEPENDENCY");
    Path helpers = Files.createDirectory(f.root().resolve("helpers"));
    Path cat = helpers.resolve("cat");
    Files.writeString(cat, "#!/usr/bin/env bash\nif [[ \"$1\" == \"$RACE_CLASSPATH\" ]]; then printf '%s\\n' \"$RACE_REPLACEMENT\" > \"$RACE_CLASSPATH\"; fi\nexec /bin/cat \"$@\"\n");
    cat.toFile().setExecutable(true);
    Result result = invoke(f, Map.of("PATH", helpers + ":" + System.getenv("PATH"),
        "RACE_CLASSPATH", f.classpath().toString(), "RACE_REPLACEMENT", replacement.toString()));
    assertThat(result.code()).isEqualTo(2);
    assertThat(result.text()).contains("SOURCE_ANALYSIS_RUNTIME_CLASSPATH_DRIFT").doesNotContain("JAVA_ENTERED");
  }

  @Test void unknownDeclarationFieldsAreDataNotShellCommands() throws Exception {
    Fixture f = fixture(); Path marker = f.root().resolve("should-not-exist");
    Files.writeString(f.declaration(), Files.readString(f.declaration()) + "unexpected=$(touch " + marker + ")\n");
    Result result = invoke(f, Map.of());
    assertThat(result.code()).isEqualTo(2);
    assertThat(Files.exists(marker)).isFalse();
    assertThat(result.text()).contains("SOURCE_ANALYSIS_RUNTIME_DECLARATION_INVALID").doesNotContain("JAVA_ENTERED");
  }

  @Test void exactPinnedBuildKeepsHistoricalArtifactArguments() throws Exception {
    Fixture f = fixture();
    Result result = invoke(f, Map.of("SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256", sha(f.declaration()), "SOURCE_ANALYSIS_CLASSPATH", f.jar() + ":" + f.dependency()));
    assertThat(result.code()).as(result.text()).isZero();
    assertThat(result.text()).contains("--config", "/historical config.json", "--run", "dynamic-run", "ONTOLOGY_VIEW_HTML");
  }

  private Fixture fixture() throws Exception {
    Path root = Files.createTempDirectory(temporary, "module with spaces ").toRealPath();
    Files.createDirectories(root.resolve("bin")); Files.createDirectories(root.resolve("target"));
    Files.copy(Path.of("bin/source-analysis"), root.resolve("bin/source-analysis")); root.resolve("bin/source-analysis").toFile().setExecutable(true);
    Path home = Files.createDirectories(root.resolve("home"));
    Path dependency = Files.createDirectories(home.resolve(".m2/repository/example")).resolve("runtime.jar"); Files.writeString(dependency, "DEP");
    Path jdk = Files.createDirectories(root.resolve("jdk/bin")).getParent();
    Path java = jdk.resolve("bin/java"); Files.writeString(java, "#!/usr/bin/env bash\nprintf '%s\\n' JAVA_ENTERED \"$@\"\n"); java.toFile().setExecutable(true);
    Path jar = root.resolve("target/source-code-analysis-agent-current.jar"); Files.writeString(jar, "CURRENT");
    Path cp = root.resolve("target/source-analysis-runtime-classpath.txt"); Files.writeString(cp, dependency + "\n");
    Path declaration = root.resolve("target/source-analysis-runtime.properties");
    Files.writeString(declaration, "format=source-analysis-formal-runtime\napplicationJar=target/" + jar.getFileName()
        + "\napplicationSha256=" + sha(jar) + "\nruntimeClasspathFile=target/" + cp.getFileName()
        + "\nruntimeClasspathSha256=" + sha(cp) + "\nouterTemplateSha256=" + "a".repeat(64) + "\ninnerTemplateSha256=" + "b".repeat(64) + "\n");
    return new Fixture(root, home, jdk, jar, dependency, cp, declaration);
  }

  private Result invoke(Fixture f, Map<String, String> extra) throws Exception {
    ProcessBuilder b = new ProcessBuilder(f.root().resolve("bin/source-analysis").toString(), "--config", "/historical config.json", "artifact", "--run", "dynamic-run", "--key", "ONTOLOGY_VIEW_HTML");
    b.directory(f.root().toFile()).redirectErrorStream(true);
    b.environment().remove("SOURCE_ANALYSIS_CLASSPATH"); b.environment().remove("SOURCE_ANALYSIS_RUNTIME_DECLARATION"); b.environment().remove("SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256");
    b.environment().put("HOME", f.home().toString()); b.environment().put("SOURCE_ANALYSIS_JAVA_HOME", f.jdk().toString()); b.environment().putAll(extra);
    Process p = b.start(); String text = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    return new Result(p.waitFor(), text);
  }
  private static String sha(Path p) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(p))); }
  private record Fixture(Path root, Path home, Path jdk, Path jar, Path dependency, Path classpath, Path declaration) {}
  private record Result(int code, String text) {}
}
