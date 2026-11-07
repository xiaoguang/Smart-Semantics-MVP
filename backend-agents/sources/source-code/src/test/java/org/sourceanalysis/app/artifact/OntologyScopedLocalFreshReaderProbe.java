package org.sourceanalysis.app.artifact;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyUseCheckpoint;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Test-only fresh JVM probe for the public Step06 reader boundary. */
public final class OntologyScopedLocalFreshReaderProbe {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final ArtifactStoreLimits STORE_LIMITS =
      new ArtifactStoreLimits(1_000, 384_000_000L, 1_000_000_000L, 1_100);

  private OntologyScopedLocalFreshReaderProbe() {}

  public static void main(String[] args) throws Exception {
    if (args.length < 2 || args.length > 3) {
      throw new IllegalArgumentException("config, run ID, and optional negative mode are required");
    }
    Path configFile = Path.of(args[0]).toAbsolutePath().normalize();
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(configFile));
    AnalysisRunId runId = AnalysisRunId.parse(args[1]);
    boolean wrongSourceBasis = args.length == 3 && "wrong-source-basis".equals(args[2]);
    if (args.length == 3 && !wrongSourceBasis) {
      throw new IllegalArgumentException("unknown probe mode");
    }

    Path runStorePath = Path.of(config.path("paths").path("runStore").asText());
    try (RunStoreHandle store = RunStoreBootstrap.open(runStorePath)) {
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, runId).orElseThrow();
      if (output.ontologyOutput() == null
          || output.ontologyOutput().singleCheckpoint() == null
          || output.ontologyOutput().catalogCheckpoint() != null) {
        throw new IllegalStateException("fresh probe requires a completed LOCAL-only Step06 output");
      }
      SelectedSourceBasis sourceBasis =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, runId)
              .request()
              .selectedSourceBasis();
      if (wrongSourceBasis) {
        assertWrongSourceBasisRejected(config, store, output, sourceBasis);
        return;
      }

      CanonicalArtifactPolicyRegistry outputPolicies =
          policy(config.path("policies").path("output").asText());
      CanonicalArtifactPolicyRegistry evidencePolicies =
          policy(config.path("policies").path("evidence").asText());
      CanonicalModuleArtifactStore outputModules =
          new FileSystemCanonicalModuleArtifactStore(
              store, CODEC, outputPolicies, STORE_LIMITS);
      CanonicalAnalysisStepArtifactStore evidenceSteps =
          new FileSystemCanonicalAnalysisStepArtifactStore(
              store, CODEC, evidencePolicies, STORE_LIMITS);
      var projectionVerifier =
          OntologyConfiguredRuntime.scopedProjectionVerifier(
              store, Path.of(config.path("paths").path("journalDirectory").asText()));
      OntologyUseCheckpoint checkpoint =
          new OntologyCheckpointReader(outputModules, evidenceSteps, null, projectionVerifier)
              .reopenUses(output.ontologyOutput().singleCheckpoint(), sourceBasis);
      if (checkpoint.publishedOutcomes().isEmpty()) {
        throw new IllegalStateException("fresh Step06 reader returned no LOCAL outcomes");
      }
      System.out.println("fresh-reader=OK");
    }
  }

  private static void assertWrongSourceBasisRejected(
      ObjectNode config,
      RunStoreHandle store,
      AnalysisRunOutput output,
      SelectedSourceBasis sourceBasis) {
    CanonicalArtifactPolicyRegistry outputPolicies =
        policy(config.path("policies").path("output").asText());
    CanonicalArtifactPolicyRegistry evidencePolicies =
        policy(config.path("policies").path("evidence").asText());
    CanonicalModuleArtifactStore outputModules =
        new FileSystemCanonicalModuleArtifactStore(store, CODEC, outputPolicies, STORE_LIMITS);
    CanonicalAnalysisStepArtifactStore evidenceSteps =
        new FileSystemCanonicalAnalysisStepArtifactStore(store, CODEC, evidencePolicies, STORE_LIMITS);
    var projectionVerifier =
        OntologyConfiguredRuntime.scopedProjectionVerifier(
            store, Path.of(config.path("paths").path("journalDirectory").asText()));
    SelectedSourceBasis wrongBasis =
        new SelectedSourceBasis(
            sourceBasis.kind(),
            sourceBasis.preparedSource(),
            sourceBasis.legacyCapture(),
            sourceBasis.snapshotId(),
            Sha256Digest.parse("0".repeat(64)));
    try {
      new OntologyCheckpointReader(outputModules, evidenceSteps, null, projectionVerifier)
          .reopenUses(output.ontologyOutput().singleCheckpoint(), wrongBasis);
    } catch (RuntimeException expected) {
      System.out.println("wrong-source-basis=REJECTED");
      return;
    }
    throw new IllegalStateException("wrong source basis was accepted by the public reader");
  }

  private static CanonicalArtifactPolicyRegistry policy(String path) {
    try {
      return CanonicalArtifactPolicyRegistry.load(
          ImmutableBytes.copyOf(Files.readAllBytes(Path.of(path))), CODEC);
    } catch (Exception failure) {
      throw new IllegalStateException("could not reopen artifact policy registry", failure);
    }
  }
}
