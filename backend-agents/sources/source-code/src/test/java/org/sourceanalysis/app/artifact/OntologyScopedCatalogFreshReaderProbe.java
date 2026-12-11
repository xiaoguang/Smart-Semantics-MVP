package org.sourceanalysis.app.artifact;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.sourceanalysis.app.adapter.cli.OntologyConfiguredRuntime;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.knowledge.OntologyCheckpointReader;
import org.sourceanalysis.app.analysis.knowledge.OntologyScopedCatalogCheckpoint;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Fresh JVM proof that a denominator-preserving empty B outcome reopens as a native catalog. */
public final class OntologyScopedCatalogFreshReaderProbe {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CODEC = new CanonicalJsonCodec();
  private static final ArtifactStoreLimits STORE_LIMITS =
      new ArtifactStoreLimits(1_000, 384_000_000L, 1_000_000_000L, 1_100);

  private OntologyScopedCatalogFreshReaderProbe() {}

  public static void main(String[] args) throws Exception {
    if (args.length != 5 && args.length != 6) {
      throw new IllegalArgumentException(
          "config, run ID, task ref, source-map SHA-256, and preparation-receipt SHA-256 are required");
    }
    Path configFile = Path.of(args[0]).toAbsolutePath().normalize();
    ObjectNode config = (ObjectNode) JSON.readTree(Files.readAllBytes(configFile));
    AnalysisRunId runId = AnalysisRunId.parse(args[1]);
    String expectedTaskRef = args[2];
    String expectedSourceMapSha256 = args[3];
    String expectedReceiptSha256 = args[4];
    int expectedCount = args.length == 6 ? Integer.parseInt(args[5]) : 1;
    if (expectedCount < 1) throw new IllegalArgumentException("positive expected stage count required");

    Path runStorePath = Path.of(config.path("paths").path("runStore").asText());
    try (RunStoreHandle store = RunStoreBootstrap.open(runStorePath)) {
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, runId).orElseThrow();
      if (output.ontologyOutput() == null
          || output.ontologyOutput().catalogCheckpoint() == null
          || output.ontologyOutput().singleCheckpoint() != null
          || output.ontologyOutput().requiredScopeComplete()) {
        throw new IllegalStateException("fresh probe requires an incomplete native catalog output");
      }
      SelectedSourceBasis sourceBasis =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, runId)
              .request()
              .selectedSourceBasis();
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
      OntologyScopedCatalogCheckpoint checkpoint =
          new OntologyCheckpointReader(outputModules, evidenceSteps, null, projectionVerifier)
              .reopenScopedCatalog(output.ontologyOutput().catalogCheckpoint(), sourceBasis);
      if (checkpoint.verifiedScopedSelection().stageTaskRefs().size() != expectedCount
          || !checkpoint.verifiedScopedSelection().stageTaskRefs().contains(expectedTaskRef)) {
        throw new IllegalStateException("fresh catalog stage does not match the queued empty binding");
      }
      if (checkpoint.publishedOutcomes().size() != expectedCount) {
        throw new IllegalStateException("fresh catalog must retain exactly the selected outcome");
      }
      OntologyUsePublishedOutcome outcome = checkpoint.publishedOutcomes().stream()
          .filter(value -> expectedTaskRef.equals(value.taskRef())).findFirst().orElseThrow();
      verifyEmptyBindingOutcome(outcome, expectedTaskRef, expectedReceiptSha256);
      verifySourceMapPayload(checkpoint, expectedSourceMapSha256);
      System.out.println("fresh-catalog-reader=OK");
    }
  }

  private static void verifyEmptyBindingOutcome(
      OntologyUsePublishedOutcome outcome, String expectedTaskRef, String expectedReceiptSha256) {
    if (!expectedTaskRef.equals(outcome.taskRef())
        || outcome.kind() != OntologyUseKind.BUSINESS_BINDING
        || outcome.status() != OntologyUseJobOutcome.Status.BLOCKED_BY_DEPENDENCY
        || outcome.structureValid()
        || outcome.contractComplete()
        || outcome.response().isPresent()
        || outcome.outputSchema() != null
        || outcome.sourceMap() != null) {
      throw new IllegalStateException("fresh catalog changed the empty binding outcome");
    }
    if (outcome.completeMetadata().path("requestStarted").asBoolean()
        || outcome.completeMetadata().path("requestEnded").asBoolean()
        || !"NOT_AVAILABLE".equals(outcome.completeMetadata().path("rawCaptureStatus").asText())) {
      throw new IllegalStateException("fresh catalog reports provider/raw activity for the empty binding");
    }

    ObjectNode publicOutcome = outcome.toJson();
    if (publicOutcome.path("response").isObject()
        || publicOutcome.path("outputSchema").isObject()
        || publicOutcome.has("preparedSnapshot")
        || publicOutcome.has("snapshot")) {
      throw new IllegalStateException("fresh catalog exposed a raw response or private snapshot");
    }
    var diagnostics = outcome.validation().path("diagnostics");
    if (!diagnostics.isArray()
        || diagnostics.size() != 1
        || !"NO_VALIDATED_BINDINGS".equals(diagnostics.path(0).path("code").asText())) {
      throw new IllegalStateException("fresh catalog lost the empty binding diagnostic");
    }
    var receipt = diagnostics.path(0).path("preparation");
    Set<String> actualFields = new HashSet<>();
    receipt.fieldNames().forEachRemaining(actualFields::add);
    Set<String> expectedFields =
        Set.of(
            "schemaVersion",
            "taskRef",
            "kind",
            "inputFingerprint",
            "blockedAt",
            "contextKey",
            "referenceOrigins",
            "availableBindingCount",
            "measurements");
    if (!actualFields.equals(expectedFields)
        || !"ontology-use-preparation-receipt-v1".equals(receipt.path("schemaVersion").asText())
        || !expectedTaskRef.equals(receipt.path("taskRef").asText())
        || !OntologyUseKind.BUSINESS_BINDING.name().equals(receipt.path("kind").asText())
        || !outcome.inputFingerprint().equals(receipt.path("inputFingerprint").asText())
        || !"BINDING_SELECTION".equals(receipt.path("blockedAt").asText())
        || !receipt.path("contextKey").isObject()
        || receipt.path("contextKey").isEmpty()
        || !receipt.path("referenceOrigins").isObject()
        || receipt.path("referenceOrigins").isEmpty()
        || receipt.path("availableBindingCount").asInt(-1) != 0
        || !receipt.path("measurements").isObject()
        || receipt.path("measurements").isEmpty()
        || !expectedReceiptSha256.equals(
            sha256(CODEC.encodeCanonical(receipt).copyToByteArray()))) {
      throw new IllegalStateException("fresh catalog changed the limited empty-binding receipt");
    }
  }

  private static void verifySourceMapPayload(
      OntologyScopedCatalogCheckpoint checkpoint, String expectedSha256) {
    List<VerifiedCanonicalPayload> sourceMaps =
        checkpoint.verifiedPayloads().stream()
            .filter(payload -> "ontology-source-map.jsonl".equals(payload.descriptor().fileName()))
            .toList();
    if (sourceMaps.size() != 1
        || !org.sourceanalysis.app.analysis.knowledge.OntologyUsePublicationContract.matchesSchema(
            "ontology-use-source-map-v2", sourceMaps.get(0).descriptor().schemaVersion())
        || !expectedSha256.equals(sha256(sourceMaps.get(0).canonicalUtf8().copyToByteArray()))) {
      throw new IllegalStateException("fresh catalog source-map payload changed");
    }
  }

  private static CanonicalArtifactPolicyRegistry policy(String path) {
    try {
      return CanonicalArtifactPolicyRegistry.load(
          ImmutableBytes.copyOf(Files.readAllBytes(Path.of(path))), CODEC);
    } catch (Exception failure) {
      throw new IllegalStateException("could not reopen artifact policy registry", failure);
    }
  }

  private static String sha256(byte[] bytes) {
    try {
      return java.util.HexFormat.of()
          .formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }
}
