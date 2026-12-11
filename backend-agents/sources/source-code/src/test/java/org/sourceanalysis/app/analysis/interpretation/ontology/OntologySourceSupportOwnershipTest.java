package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.analysis.code.EntryCodeContext;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.Sha256Digest;

class OntologySourceSupportOwnershipTest {
  private static final String PATH = "src/neutral/Marker.java";
  private static final String TEXT = "class Marker { void call() {} }\n";

  @Test
  void derivativesShareAuthenticatedTextAndKeepFactsAndDependenciesIsolated() {
    OntologySourceSupport base = support();
    String sha = sha256(TEXT.getBytes(StandardCharsets.UTF_8));
    String original = base.fullFile(PATH, sha).orElseThrow().text();
    SourceRange range = new SourceRange(6, 6, 1, 1);
    EntryCodeContext.CallSite call = call(range);
    List<EntryCodeContext.CallSite> calls = new ArrayList<>(List.of(call));
    Map<String, List<EntryCodeContext.CallSite>> supplied = new LinkedHashMap<>();
    supplied.put("entry:one", calls);

    OntologySourceSupport withFacts = base.withSavedCallFacts(supplied);
    var dependency = new OntologySourceSupport.FrontendDependency(
        "entry:one", "unit:one", "src/Page.vue", "a".repeat(64), "FORM_COLLECTION", true);
    List<OntologySourceSupport.FrontendDependency> dependencies = new ArrayList<>(List.of(dependency));
    OntologySourceSupport withBoth = withFacts.withFrontendDependencies(dependencies);
    calls.clear(); supplied.clear(); dependencies.clear();

    assertThat(withFacts.fullFile(PATH, sha).orElseThrow().text()).isSameAs(original);
    assertThat(withBoth.fullFile(PATH, sha).orElseThrow().text()).isSameAs(original);
    assertThat(withBoth.sources()).isSameAs(base.sources());
    assertThat(withBoth.slice(PATH, range)).isEqualTo(base.slice(PATH, range));
    assertThat(withBoth.slice(PATH, range).orElseThrow().text()).isEqualTo("Marker");
    assertThat(withBoth.fullFile(PATH, "0".repeat(64))).isEmpty();
    assertThat(base.savedCallFacts("entry:one")).isEmpty();
    assertThat(base.frontendDependencies()).isEmpty();
    assertThat(withFacts.frontendDependencies()).isEmpty();
    assertThat(withFacts.savedCallFacts("entry:one")).hasSize(1);
    assertThat(withBoth.savedCallFacts("entry:one")).isEqualTo(withFacts.savedCallFacts("entry:one"));
    assertThat(withBoth.savedCallFacts("entry:one").get(0).actualArguments())
        .containsExactly(new EntryCodeContext.ActualArgument(0, "value"));
    assertThat(withBoth.frontendDependencies()).containsExactly(dependency);
    assertThatThrownBy(() -> withBoth.frontendDependencies().clear()).isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  void derivingFrontendDependenciesReusesTheAuthenticatedText() {
    OntologySourceSupport base = support();
    String sha = sha256(TEXT.getBytes(StandardCharsets.UTF_8));
    var dependency = new OntologySourceSupport.FrontendDependency(
        "entry:one", "unit:one", "src/Page.vue", "a".repeat(64), "EVENT", true);
    OntologySourceSupport derived = base.withFrontendDependencies(List.of(dependency));
    assertThat(derived.fullFile(PATH, sha).orElseThrow().text())
        .isSameAs(base.fullFile(PATH, sha).orElseThrow().text());
  }

  @Test
  void derivedSupportRejectsInvalidOrDuplicateDependencies() {
    OntologySourceSupport base = support();
    var dependency = new OntologySourceSupport.FrontendDependency(
        "entry:one", "unit:one", "src/Page.vue", "a".repeat(64), "EVENT", true);
    assertThatThrownBy(() -> base.withFrontendDependencies(List.of(dependency, dependency)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> base.withFrontendDependencies(null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> new OntologySourceSupport.FrontendDependency(
        "entry:one", "unit:one", "../Page.vue", "a".repeat(64), "EVENT", true))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new OntologySourceSupport.FrontendDependency(
        "entry:one", "unit:one", "src/Page.vue", "not-a-sha", "EVENT", true))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(base.frontendDependencies()).isEmpty();
  }

  @Test
  void freshConstructionStillRejectsInvalidUtf8AndDuplicatePaths() {
    OntologySourceSupport base = support();
    byte[] invalidUtf8 = {(byte) 0xc3, (byte) 0x28};
    String sha = sha256(invalidUtf8);
    VerifiedSourceTextDocument invalid = new VerifiedSourceTextDocument(
        ArtifactId.parse("source-file:" + sha), PATH, "100644", "text/x-java-source",
        invalidUtf8.length, Sha256Digest.parse(sha), ImmutableBytes.copyOf(invalidUtf8));
    VerifiedSourceTextSet invalidSet = withDocuments(base.sources(), List.of(invalid));
    assertThatThrownBy(() -> new OntologySourceSupport(base.basis(), base.catalog(), invalidSet, null))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("UTF-8");
    var original = base.sources().documents().get(0);
    VerifiedSourceTextSet duplicate = withDocuments(base.sources(), List.of(original, original));
    assertThatThrownBy(() -> new OntologySourceSupport(base.basis(), base.catalog(), duplicate, null))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("unique");
    assertThatThrownBy(() -> new VerifiedSourceTextDocument(
        original.fileId(), PATH, "100644", "text/x-java-source", invalidUtf8.length,
        original.sha256(), ImmutableBytes.copyOf(invalidUtf8)))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static OntologySourceSupport support() {
    return OntologyUseMaterialPreparationTest.sourceSupport(Map.of(PATH, TEXT), List.of());
  }

  private static EntryCodeContext.CallSite call(SourceRange range) {
    return new EntryCodeContext.CallSite("call:one", "method:one", "METHOD", range, range,
        "call(value)", null, List.of(new EntryCodeContext.ActualArgument(0, "value")),
        List.of(), false, List.of(), "UNRESOLVED", "unresolved");
  }

  private static VerifiedSourceTextSet withDocuments(
      VerifiedSourceTextSet original, List<VerifiedSourceTextDocument> documents) {
    return new VerifiedSourceTextSet(original.snapshotId(), original.inventoryScopeKind(),
        original.repositoryCompletionEligible(), original.capabilityProfileRef(),
        original.sourceInventoryRef(), original.verifiedSnapshotRef(), original.controls(), documents);
  }

  private static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }
}
