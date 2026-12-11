package org.sourceanalysis.app.analysis.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.code.JavaCompilationEnvironment;
import org.sourceanalysis.app.analysis.code.JavaCompilationModuleEnvironment;
import org.sourceanalysis.app.analysis.code.JavaCompilationTarget;
import org.sourceanalysis.app.analysis.code.JavaModuleTargetPlatform;
import org.sourceanalysis.app.analysis.code.VerifiedJavaProject;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference;
import org.sourceanalysis.app.artifact.*;

class FrameworkCapabilityEvidenceTest {
  @TempDir Path directory;

  @Test
  void detectsActualApiEntriesWithoutDependingOnStarterOrJarNames() throws Exception {
    Path jar = apiJar("ordinary-client.jar", true);
    var source = source();
    var evidence = FrameworkCapabilityEvidence.inspect(environment(source, List.of(jar), List.of()), readiness());
    assertThat(evidence.supports("first/src/Endpoint.java", FrameworkSignalKind.SPRING_MVC)).isTrue();
    assertThat(evidence.toJson().toString()).contains("AVAILABLE", digest(Files.readAllBytes(jar)));
    assertThat(evidence.toJson().toString()).doesNotContain(directory.toString(), "ordinary-client.jar");
  }

  @Test
  void doesNotBorrowAnotherModulesClasspath() throws Exception {
    var evidence = FrameworkCapabilityEvidence.inspect(environment(source(), List.of(apiJar("client.jar", true)), List.of()), readiness());
    assertThat(evidence.supports("first/src/Endpoint.java", FrameworkSignalKind.SPRING_MVC)).isTrue();
    assertThat(evidence.supports("second/src/Endpoint.java", FrameworkSignalKind.SPRING_MVC)).isFalse();
    assertThat(evidence.supports("unselected/Endpoint.java", FrameworkSignalKind.SPRING_MVC)).isFalse();
  }

  @Test
  void doesNotInferCapabilitiesFromJarFilename() throws Exception {
    var evidence = FrameworkCapabilityEvidence.inspect(environment(source(), List.of(apiJar("spring-webmvc.jar", false)), List.of()), readiness());
    assertThat(evidence.supports("first/src/Endpoint.java", FrameworkSignalKind.SPRING_MVC)).isFalse();
    assertThat(evidence.toJson().toString()).contains("NOT_DETECTED_IN_SELECTED_CLASSPATH");
  }

  @Test
  void rejectsChangedClasspathBeforeInspectingCapabilities() throws Exception {
    Path jar = apiJar("mutable.jar", true);
    var environment = environment(source(), List.of(jar), List.of());
    Files.writeString(jar, "changed dependency");
    assertThatThrownBy(() -> FrameworkCapabilityEvidence.inspect(environment, readiness()))
        .hasMessageContaining("changed");
  }

  @Test
  void retainsConflictingApiDefinitionsAsUnconfirmed() throws Exception {
    var evidence = FrameworkCapabilityEvidence.inspect(environment(source(),
        List.of(apiJar("one.jar", true), apiJar("two.jar", true)), List.of()), readiness());
    assertThat(evidence.supports("first/src/Endpoint.java", FrameworkSignalKind.SPRING_MVC)).isFalse();
    assertThat(evidence.toJson().toString()).contains("UNCONFIRMED");
  }

  @Test
  void actualCapabilitiesEnterTheNewProfileIdentityWithoutForgingPomSignals() throws Exception {
    var source = source();
    var evidence = FrameworkCapabilityEvidence.inspect(environment(source, List.of(apiJar("plain.jar", true)), List.of()), readiness());
    var detector = new ApplicationProfileDetector(reference -> source);
    var frozen = new VerifiedSourceInventoryReference(new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(AnalysisRunId.parse("analysis-run:" + "8".repeat(64)), AnalysisStepKey.VERIFIED_SOURCE_INVENTORY),
        AnalysisStepArtifactRoot.parse("analysis-step-root:" + "9".repeat(64)),
        AnalysisStepReceiptId.parse("analysis-step-receipt:" + "a".repeat(64)), Sha256Digest.parse("b".repeat(64))));
    var legacy = detector.detect(frozen, DiscoveryProfile.standard());
    var actual = detector.detectWithCapabilities(frozen, DiscoveryProfile.classpathCapabilities(), source.controls(), evidence);
    assertThat(actual.applicationProfileId()).isNotEqualTo(legacy.applicationProfileId());
    assertThat(actual.frameworkSignals()).isEmpty();
    assertThat(evidence.supports("first/src/Endpoint.java", FrameworkSignalKind.SPRING_MVC)).isTrue();
  }

  @Test
  void rejectsCapabilitiesFromAnotherInventoryEvenWhenSnapshotNamesMatch() throws Exception {
    var source = source();
    var evidence = FrameworkCapabilityEvidence.inspect(environment(source, List.of(apiJar("source.jar", true)), List.of()), readiness());
    var wrong = new VerifiedSourceTextSet(source.snapshotId(), source.inventoryScopeKind(), source.repositoryCompletionEligible(),
        source.capabilityProfileRef(), ref("verified-source-inventory-source-inventory", 'f'), source.verifiedSnapshotRef(),
        source.controls(), source.documents());
    assertThatThrownBy(() -> evidence.requireSource(wrong)).hasMessageContaining("FRAMEWORK_CAPABILITY");
  }

  @Test
  void versionedOnlyApiEntriesRemainExplicitlyUnconfirmed() throws Exception {
    Path path = directory.resolve("multi-release.jar");
    try (var out = new JarOutputStream(Files.newOutputStream(path))) {
      out.putNextEntry(new JarEntry("META-INF/versions/17/org/springframework/web/servlet/DispatcherServlet.class"));
      out.write(new byte[] {0}); out.closeEntry();
    }
    var evidence = FrameworkCapabilityEvidence.inspect(environment(source(), List.of(path), List.of()), readiness());
    assertThat(evidence.toJson().toString()).contains("MULTI_RELEASE_API_UNCONFIRMED");
    assertThat(evidence.supports("first/src/Endpoint.java", FrameworkSignalKind.SPRING_MVC)).isFalse();
  }

  @Test
  void sourceDependencyNamesAndManagementDeclarationsCannotForgeClasspathCapability() throws Exception {
    for (String pom : List.of(
        "<project><dependencies><dependency><groupId>unrelated</groupId><artifactId>spring-webmvc</artifactId></dependency></dependencies></project>",
        "<project><dependencyManagement><dependencies><dependency><groupId>org.springframework</groupId><artifactId>spring-webmvc</artifactId></dependency></dependencies></dependencyManagement></project>")) {
      var base = source();
      var documents = new java.util.ArrayList<>(base.documents()); documents.set(0, text("pom.xml", pom));
      var source = new VerifiedSourceTextSet(base.snapshotId(), base.inventoryScopeKind(), base.repositoryCompletionEligible(),
          base.capabilityProfileRef(), base.sourceInventoryRef(), base.verifiedSnapshotRef(), base.controls(), documents);
      var evidence = FrameworkCapabilityEvidence.inspect(environment(source, List.of(), List.of()), readiness());
      var frozen = new VerifiedSourceInventoryReference(new AnalysisStepPublicationReference(
          new AnalysisStepPublicationAddress(AnalysisRunId.parse("analysis-run:" + "8".repeat(64)), AnalysisStepKey.VERIFIED_SOURCE_INVENTORY),
          AnalysisStepArtifactRoot.parse("analysis-step-root:" + "9".repeat(64)),
          AnalysisStepReceiptId.parse("analysis-step-receipt:" + "a".repeat(64)), Sha256Digest.parse("b".repeat(64))));
      var profile = new ApplicationProfileDetector(reference -> source).detectWithCapabilities(
          frozen, DiscoveryProfile.classpathCapabilities(), source.controls(), evidence);
      assertThat(profile.frameworkSignals()).noneMatch(signal -> signal.disposition() == SignalDisposition.SUPPORTED);
      assertThat(evidence.supports("first/src/Endpoint.java", FrameworkSignalKind.SPRING_MVC)).isFalse();
    }
  }

  private Path apiJar(String name, boolean supported) throws Exception {
    Path path = directory.resolve(name);
    try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(path))) {
      List<String> entries = supported ? List.of(
          "org/springframework/web/servlet/DispatcherServlet.class",
          "org/springframework/web/bind/annotation/RequestMapping.class") : List.of("ordinary/Client.class");
      for (String entry : entries) {
        out.putNextEntry(new JarEntry(entry));
        out.write(name.getBytes(StandardCharsets.UTF_8));
        out.closeEntry();
      }
    }
    return path;
  }

  private static JavaCompilationEnvironment environment(VerifiedSourceTextSet source, List<Path> first, List<Path> second) {
    return new JavaCompilationEnvironment(source.snapshotId(), List.of(module(source, "first", first), module(source, "second", second)));
  }

  private static JavaCompilationModuleEnvironment module(VerifiedSourceTextSet source, String name, List<Path> jars) {
    var project = VerifiedJavaProject.fromVerifiedSourceTextSetPartition(source,
        List.of(name + "/src"), List.of(name + "/src/Endpoint.java"), jars, "17");
    return new JavaCompilationModuleEnvironment(name, project, "1".repeat(64),
        new JavaModuleTargetPlatform(name, "JavaSE-17", Path.of(System.getProperty("java.home")), "17"),
        new JavaCompilationTarget("17", null, null), List.of());
  }

  private static ModulePublicationReference readiness() {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(AnalysisRunId.parse("analysis-run:" + "1".repeat(64)), AnalysisStepKey.APPLICATION_DISCOVERY, 5, "java-analysis-readiness"),
        ModuleArtifactRoot.parse("module-root:" + "2".repeat(64)),
        ModuleReceiptId.parse("module-receipt:" + "3".repeat(64)), Sha256Digest.parse("4".repeat(64)));
  }

  private static VerifiedSourceTextSet source() throws Exception {
    return new VerifiedSourceTextSet("snapshot:" + "a".repeat(64), "COMPLETE_CAPTURE", true,
        ref("capability-profile", '5'), ref("verified-source-inventory-source-inventory", '6'), ref("verified-snapshot", '7'),
        new ArtifactControls(Sha256Digest.parse("a".repeat(64)), Sha256Digest.parse("b".repeat(64)), Sha256Digest.parse("c".repeat(64)), null,
            new ArtifactPolicyRegistryReference(ArtifactId.parse("artifact-policy-registry:" + "d".repeat(64)), Sha256Digest.parse("d".repeat(64)))),
        List.of(text("pom.xml", "<project><dependencies><dependency><groupId>example</groupId><artifactId>internal-starter</artifactId></dependency></dependencies></project>"),
            text("first/src/Endpoint.java", "class Endpoint {}"), text("second/src/Endpoint.java", "class Endpoint {}")));
  }

  private static VerifiedSourceTextDocument text(String path, String value) throws Exception {
    byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
    String hash = digest(bytes);
    return new VerifiedSourceTextDocument(ArtifactId.parse("file:" + digest((path + hash).getBytes(StandardCharsets.UTF_8))), path,
        "100644", "text/plain", bytes.length, Sha256Digest.parse(hash), ImmutableBytes.copyOf(bytes));
  }

  private static ArtifactReference ref(String prefix, char digit) {
    return new ArtifactReference(ArtifactId.parse(prefix + ":" + String.valueOf(digit).repeat(64)), Sha256Digest.parse(String.valueOf(digit).repeat(64)));
  }

  private static String digest(byte[] bytes) throws Exception {
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
  }
}
