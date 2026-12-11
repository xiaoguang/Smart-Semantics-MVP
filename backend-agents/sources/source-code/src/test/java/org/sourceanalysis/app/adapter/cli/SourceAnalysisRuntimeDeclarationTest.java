package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SourceAnalysisRuntimeDeclarationTest {
  private static final String OUTER = "org/sourceanalysis/app/analysis/knowledge/approved-business-view.html";
  private static final String INNER = "org/sourceanalysis/app/analysis/knowledge/approved-business-panorama.html";

  @TempDir Path temporary;

  @Test void publishesOnlyTheActualFormalJarClasspathAndTemplateDigests() throws Exception {
    Fixture f = fixture("target");
    byte[] classpathBefore = Files.readAllBytes(f.classpath());
    publish(f);
    Map<String, String> fields = fields(f.declaration());
    assertThat(fields).containsExactly(
        Map.entry("format", "source-analysis-formal-runtime"),
        Map.entry("applicationJar", "target/source-code-analysis-agent-runtime-" + sha(f.jar()) + ".jar"),
        Map.entry("applicationSha256", sha(f.jar())),
        Map.entry("runtimeClasspathFile", "target/source-analysis-runtime-classpath.txt"),
        Map.entry("runtimeClasspathSha256", sha(classpathBefore)),
        Map.entry("outerTemplateSha256", sha(f.source().resolve(OUTER))),
        Map.entry("innerTemplateSha256", sha(f.source().resolve(INNER))));
    assertThat(Files.readAllBytes(f.classpath())).isEqualTo(classpathBefore);
    assertThat(Files.readString(f.declaration())).doesNotContain("analysis-run:", "model", "config", "\\");
  }

  @Test void admitsTheAlreadySupportedIsolatedFormalBuildDirectory() throws Exception {
    Fixture f = fixture("target/ontology-runtime");
    publish(f);
    assertThat(fields(f.declaration()).get("applicationJar"))
        .isEqualTo("target/ontology-runtime/source-code-analysis-agent-runtime-" + sha(f.jar()) + ".jar");
  }

  @Test void aLaterStandardJarWriteCannotMutateTheSelectedBuild() throws Exception {
    Fixture f = fixture("target"); publish(f);
    Map<String, String> fields = fields(f.declaration());
    Path selected = f.root().resolve(fields.get("applicationJar"));
    assertThat(Files.readAllBytes(selected)).isEqualTo(Files.readAllBytes(f.jar()));
    Files.writeString(f.jar(), "later incomplete package", StandardCharsets.UTF_8);
    assertThat(sha(selected)).isEqualTo(fields.get("applicationSha256"));
  }

  @Test void aConflictingContentAddressedJarCannotReplaceTheCurrentSelection() throws Exception {
    Fixture f = fixture("target");
    Path selected = f.build().resolve("source-code-analysis-agent-runtime-" + sha(f.jar()) + ".jar");
    Files.writeString(selected, "wrong existing bytes", StandardCharsets.UTF_8);
    assertThatThrownBy(() -> publish(f)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    assertThat(f.declaration()).doesNotExist();
    assertThat(Files.readString(selected)).isEqualTo("wrong existing bytes");
  }

  @Test void missingPackagedTemplateDoesNotReplaceAnExistingSelection() throws Exception {
    Fixture f = fixture("target");
    byte[] old = "previous-selection\n".getBytes(StandardCharsets.UTF_8);
    Files.write(f.declaration(), old);
    jar(f.jar(), Map.of(OUTER, Files.readAllBytes(f.source().resolve(OUTER))));
    assertThatThrownBy(() -> publish(f)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    assertThat(Files.readAllBytes(f.declaration())).isEqualTo(old);
  }

  @Test void wrongPackagedTemplateCannotActivateTheBuild() throws Exception {
    Fixture f = fixture("target");
    jar(f.jar(), Map.of(OUTER, "substitute-page".getBytes(StandardCharsets.UTF_8),
        INNER, Files.readAllBytes(f.source().resolve(INNER))));
    assertThatThrownBy(() -> publish(f)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    assertThat(f.declaration()).doesNotExist();
  }

  @Test void workspaceAndOtherBuildDirectoriesAreRejected() throws Exception {
    for (String directory : new String[] {".workspace/output", "target/other", "elsewhere"}) {
      Fixture f = fixture(directory);
      assertThatThrownBy(() -> publish(f)).hasRootCauseInstanceOf(IllegalArgumentException.class);
      assertThat(f.declaration()).doesNotExist();
    }
  }

  @Test void missingOrInvalidRuntimeDependencyListCannotActivateTheBuild() throws Exception {
    Fixture f = fixture("target");
    Files.delete(f.classpath());
    assertThatThrownBy(() -> publish(f)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    Files.writeString(f.classpath(), "missing.jar\n", StandardCharsets.UTF_8);
    assertThatThrownBy(() -> publish(f)).hasRootCauseInstanceOf(IllegalArgumentException.class);
    assertThat(f.declaration()).doesNotExist();
  }

  @Test void symbolicFormalDirectoryCannotPublishOutsideItsOwner() throws Exception {
    Path root = temporary.resolve("symlink-project"); Files.createDirectories(root.resolve("actual"));
    Files.createSymbolicLink(root.resolve("target"), root.resolve("actual"));
    assertThatThrownBy(() -> invoke(root, root.resolve("target"), "source-code-analysis-agent-test.jar"))
        .hasRootCauseInstanceOf(IllegalArgumentException.class);
    assertThat(root.resolve("actual/source-analysis-runtime.properties")).doesNotExist();
  }

  @Test void aJarNameCannotEscapeTheFormalBuildDirectory() throws Exception {
    Fixture f = fixture("target");
    assertThatThrownBy(() -> invoke(f.root(), f.build(), "../source-code-analysis-agent-test.jar"))
        .hasRootCauseInstanceOf(IllegalArgumentException.class);
    assertThat(f.declaration()).doesNotExist();
  }

  private Fixture fixture(String buildName) throws IOException {
    Path root = Files.createTempDirectory(temporary, "project-").toRealPath();
    Path build = root.resolve(buildName), source = root.resolve("src/main/resources");
    Files.createDirectories(build); Files.createDirectories(source.resolve(OUTER).getParent());
    Files.writeString(source.resolve(OUTER), "<!doctype html><script>/*__DATA__*/</script>\n", StandardCharsets.UTF_8);
    Files.writeString(source.resolve(INNER), "<!doctype html><style>original</style><script>/*__DATA__*/</script>\n", StandardCharsets.UTF_8);
    Path dependency = root.resolve("dependency.jar"); jar(dependency, Map.of("fixture.txt", new byte[] {1}));
    Path classpath = build.resolve("source-analysis-runtime-classpath.txt");
    Files.writeString(classpath, dependency.toString() + "\n", StandardCharsets.UTF_8);
    Path jar = build.resolve("source-code-analysis-agent-test.jar");
    jar(jar, Map.of(OUTER, Files.readAllBytes(source.resolve(OUTER)), INNER, Files.readAllBytes(source.resolve(INNER))));
    return new Fixture(root, build, source, jar, classpath, build.resolve("source-analysis-runtime.properties"));
  }

  private static void publish(Fixture f) throws Exception { invoke(f.root(), f.build(), f.jar().getFileName().toString()); }

  private static void invoke(Path root, Path build, String name) throws Exception {
    Class<?> producer = Class.forName("org.sourceanalysis.app.adapter.cli.SourceAnalysisRuntimeDeclaration");
    producer.getMethod("main", String[].class).invoke(null, (Object) new String[] {root.toString(), build.toString(), name});
  }

  private static void jar(Path path, Map<String, byte[]> entries) throws IOException {
    try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(path))) {
      for (var entry : entries.entrySet()) {
        output.putNextEntry(new ZipEntry(entry.getKey())); output.write(entry.getValue()); output.closeEntry();
      }
    }
  }

  private static String sha(Path p) throws Exception {
    return sha(Files.readAllBytes(p));
  }

  private static String sha(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }

  private static Map<String, String> fields(Path p) throws IOException {
    Map<String, String> fields = new LinkedHashMap<>();
    for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
      int equals = line.indexOf('='); fields.put(line.substring(0, equals), line.substring(equals + 1));
    }
    return fields;
  }

  private record Fixture(Path root, Path build, Path source, Path jar, Path classpath, Path declaration) {}
}
