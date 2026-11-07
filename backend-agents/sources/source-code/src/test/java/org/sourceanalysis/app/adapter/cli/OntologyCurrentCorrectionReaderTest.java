package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.runtime.BusinessOutputArtifactKey;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;

/** Controlled metadata contract tests; actual source authentication is a separate real-data gate. */
class OntologyCurrentCorrectionReaderTest {
  @TempDir Path temporary;
  private static final org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore NO_STEPS =
      new org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore() {
        @Override public org.sourceanalysis.app.artifact.InstalledAnalysisStepPublication install(
            org.sourceanalysis.app.artifact.AnalysisStepInstallRequest request) { throw new AssertionError("no source-step installation"); }
        @Override public org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication reopen(
            org.sourceanalysis.app.artifact.AnalysisStepPublicationReference reference) { throw new AssertionError("no source-step recovery"); }
      };

  private OntologyCurrentCorrectionPublisherTest writer() {
    var writer = new OntologyCurrentCorrectionPublisherTest();
    writer.temporary = temporary;
    return writer;
  }

  @Test
  void independentlyReauthenticatesTheSavedBindingBeforeReadingAllFiveArtifacts() throws Exception {
    var writer = writer();
    try (var fixture = writer.new Fixture()) {
      var published = OntologyCurrentCorrectionPublisherTest.publish(fixture);
      var calls = new AtomicInteger();
      var verifier = new ConfiguredByTargetCorrectionVerifier(receipt -> {
        calls.incrementAndGet();
        assertThat(receipt).isEqualTo(fixture.receipt);
        return new ConfiguredByTargetCorrectionVerifier.Verified(
            fixture.wrapper, fixture.upstream, fixture.original);
      });
      var reader = new OntologyArtifactReader(fixture.modules, NO_STEPS, fixture.modules, null, null, verifier);
      for (var key : List.of(BusinessOutputArtifactKey.ONTOLOGY_CATALOG,
          BusinessOutputArtifactKey.ONTOLOGY_COVERAGE, BusinessOutputArtifactKey.ONTOLOGY_ADMISSION)) {
        var artifact = reader.read(published.checkpoint().address().runId(), published.checkpoint(), key, 8_000_000);
        assertThat(artifact.contentUtf8()).doesNotContain("/private/fixture/retained-source.java");
        if (key == BusinessOutputArtifactKey.ONTOLOGY_ADMISSION)
          assertThat(artifact.contentUtf8()).contains("WITHHELD");
      }
      assertThat(calls).hasValue(3);
      assertThatThrownBy(() -> reader.read(published.checkpoint().address().runId(), published.checkpoint(),
          BusinessOutputArtifactKey.ONTOLOGY_SOURCE_MAP, 8_000_000)).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void refusesSavedVerifiedClaimsWhenNoConfiguredVerifierIsAvailable() throws Exception {
    var writer = writer();
    try (var fixture = writer.new Fixture()) {
      var published = OntologyCurrentCorrectionPublisherTest.publish(fixture);
      assertThatThrownBy(() -> new OntologyArtifactReader(fixture.modules).read(
          published.checkpoint().address().runId(), published.checkpoint(),
          BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 8_000_000)).isInstanceOf(IllegalArgumentException.class);
    }
  }

  @Test
  void rejectsRecomputedViewOrPrivateBeforeDriftAndWrongUpstream() throws Exception {
    var writer = writer();
    for (int mutation = 0; mutation < 3; mutation++) {
      try (var fixture = writer.new Fixture()) {
        var published = OntologyCurrentCorrectionPublisherTest.publish(fixture);
        ObjectNode recomputed = fixture.wrapper.deepCopy();
        if (mutation == 0) recomputed.withObject("/derivedView").put("unexpected", true);
        if (mutation == 1) recomputed.withObject("/privateCurrentRecord/beforeFull").put("description", "drift");
        var upstream = mutation == 2 ? List.<org.sourceanalysis.app.artifact.ArtifactReference>of() : fixture.upstream;
        var verifier = new ConfiguredByTargetCorrectionVerifier(ignored ->
            new ConfiguredByTargetCorrectionVerifier.Verified(recomputed, upstream, fixture.original));
        var reader = new OntologyArtifactReader(fixture.modules, NO_STEPS, fixture.modules, null, null, verifier);
        assertThatThrownBy(() -> reader.read(published.checkpoint().address().runId(), published.checkpoint(),
            BusinessOutputArtifactKey.ONTOLOGY_CATALOG, 8_000_000)).isInstanceOf(IllegalArgumentException.class);
      }
    }
  }
}
