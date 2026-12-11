package org.sourceanalysis.app.adapter.cli;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/** Build-only metadata for the existing launcher; contains no run or business state. */
public final class SourceAnalysisRuntimeDeclaration {
  private static final String RESOURCE_ROOT = "org/sourceanalysis/app/analysis/knowledge/";
  private static final String OUTER = RESOURCE_ROOT + "approved-business-view.html";
  private static final String INNER = RESOURCE_ROOT + "approved-business-panorama.html";
  private static final String DECLARATION = "source-analysis-runtime.properties";
  private static final String CLASSPATH = "source-analysis-runtime-classpath.txt";

  private SourceAnalysisRuntimeDeclaration() {}

  /** Called only after Maven has produced the formal jar and runtime dependency list. */
  public static void main(String[] arguments) throws IOException {
    if (arguments.length != 3) throw invalid();
    Path root = Path.of(arguments[0]).toRealPath();
    Path build = Path.of(arguments[1]).toAbsolutePath().normalize();
    if (!build.equals(root.resolve("target"))
        && !build.equals(root.resolve("target/ontology-runtime"))) throw invalid();
    requireNoLinks(root, build);
    if (!Files.isDirectory(build, LinkOption.NOFOLLOW_LINKS)) throw invalid();
    String name = arguments[2];
    if (!name.startsWith("source-code-analysis-agent-") || !name.endsWith(".jar")
        || name.contains("/") || name.contains("\\") || name.contains("\r") || name.contains("\n")
        || name.endsWith("-tests.jar") || name.endsWith("-sources.jar")
        || name.endsWith("-javadoc.jar")) throw invalid();
    Path jar = build.resolve(name), classpath = build.resolve(CLASSPATH);
    requireRegular(root, jar);
    requireRegular(root, classpath);
    byte[] classpathBytes = Files.readAllBytes(classpath);
    validateRuntimeClasspath(new String(classpathBytes, StandardCharsets.UTF_8));
    String classpathSha256 = HexFormat.of().formatHex(digest().digest(classpathBytes));
    String jarSha256 = sha256(jar);
    String outerSha256, innerSha256;
    try (ZipFile archive = new ZipFile(jar.toFile())) {
      outerSha256 = verifyTemplate(root, archive, OUTER);
      innerSha256 = verifyTemplate(root, archive, INNER);
    }
    // A concurrent build must not combine one jar's templates with another jar's digest.
    if (!jarSha256.equals(sha256(jar))) throw invalid();
    Path selectedJar = retainExactJar(root, build, jar, jarSha256);
    requireRegular(root, classpath);
    if (!classpathSha256.equals(sha256(classpath))) throw invalid();
    String declaration = "format=source-analysis-formal-runtime\n"
        + "applicationJar=" + relative(root, selectedJar) + "\n"
        + "applicationSha256=" + jarSha256 + "\n"
        + "runtimeClasspathFile=" + relative(root, classpath) + "\n"
        + "runtimeClasspathSha256=" + classpathSha256 + "\n"
        + "outerTemplateSha256=" + outerSha256 + "\n"
        + "innerTemplateSha256=" + innerSha256 + "\n";
    Path target = build.resolve(DECLARATION);
    if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) requireRegular(root, target);
    Path temporary = Files.createTempFile(build, "source-analysis-runtime-", ".properties");
    try {
      Files.writeString(temporary, declaration, StandardCharsets.UTF_8);
      Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(temporary);
    }
  }

  private static Path retainExactJar(Path root, Path build, Path source, String sha256) throws IOException {
    Path selected = build.resolve("source-code-analysis-agent-runtime-" + sha256 + ".jar");
    if (Files.exists(selected, LinkOption.NOFOLLOW_LINKS)) {
      requireRegular(root, selected);
      if (!sha256.equals(sha256(selected))) throw invalid();
      return selected;
    }
    Path temporary = Files.createTempFile(build, "source-analysis-runtime-", ".jar");
    try {
      Files.copy(source, temporary, StandardCopyOption.REPLACE_EXISTING);
      if (!sha256.equals(sha256(temporary))) throw invalid();
      Files.move(temporary, selected, StandardCopyOption.ATOMIC_MOVE);
      return selected;
    } finally {
      Files.deleteIfExists(temporary);
    }
  }

  private static String verifyTemplate(Path root, ZipFile archive, String resource) throws IOException {
    Path source = root.resolve("src/main/resources").resolve(resource);
    requireRegular(root, source);
    byte[] expected = Files.readAllBytes(source);
    String text = new String(expected, StandardCharsets.UTF_8);
    String marker = "/*__DATA__*/";
    int slot = text.indexOf(marker);
    if (slot < 0 || text.indexOf(marker, slot + marker.length()) >= 0) throw invalid();
    var entry = archive.getEntry(resource);
    if (entry == null || entry.isDirectory()) throw invalid();
    try (InputStream input = archive.getInputStream(entry)) {
      if (!Arrays.equals(expected, input.readNBytes(expected.length + 1))) throw invalid();
    }
    return HexFormat.of().formatHex(digest().digest(expected));
  }

  private static void validateRuntimeClasspath(String raw) {
    String classpath = raw.stripTrailing();
    if (classpath.isBlank() || classpath.contains("\r") || classpath.contains("\n")) throw invalid();
    for (String entry : classpath.split(Pattern.quote(File.pathSeparator), -1)) {
      if (entry.isBlank() || !entry.endsWith(".jar") || !Path.of(entry).isAbsolute()
          || !Files.isRegularFile(Path.of(entry))) throw invalid();
    }
  }

  private static void requireRegular(Path root, Path path) {
    requireNoLinks(root, path);
    if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) throw invalid();
  }

  private static void requireNoLinks(Path root, Path path) {
    if (!path.startsWith(root)) throw invalid();
    Path position = root;
    for (Path part : root.relativize(path)) {
      position = position.resolve(part);
      if (Files.isSymbolicLink(position)) throw invalid();
    }
  }

  private static String relative(Path root, Path path) {
    String value = root.relativize(path).toString().replace(File.separatorChar, '/');
    if (value.contains("\r") || value.contains("\n")) throw invalid();
    return value;
  }

  private static String sha256(Path path) throws IOException {
    MessageDigest digest = digest();
    try (var input = new DigestInputStream(Files.newInputStream(path), digest)) {
      input.transferTo(OutputStream.nullOutputStream());
    }
    return HexFormat.of().formatHex(digest.digest());
  }

  private static MessageDigest digest() {
    try {
      return MessageDigest.getInstance("SHA-256");
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }

  private static IllegalArgumentException invalid() {
    return new IllegalArgumentException("SOURCE_ANALYSIS_RUNTIME_BUILD_INVALID");
  }
}
