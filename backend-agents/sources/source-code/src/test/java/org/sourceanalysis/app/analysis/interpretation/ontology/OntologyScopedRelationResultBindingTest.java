package org.sourceanalysis.app.analysis.interpretation.ontology;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.runtime.OntologyRunInputs;

/** Direct Factory guards for binding an actual scoped REFERENCE v2 result to its exact request. */
class OntologyScopedRelationResultBindingTest {
  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String REFERENCE_V2 =
      "urn:sourceanalysis:ontology-reference-response-v2";

  @Test
  void scopedRelationResultBindingRequiresActualPreparedRequestAndFrozenPriorDirectory() {
    OntologyScopedRelationRequestTest.ReferenceCase reference =
        OntologyScopedRelationRequestTest.multipleConcreteDefinitionsCase();
    UseTaskManifest manifest = reference.manifest();
    OntologyUseTaskPlannerTest.Fixture fixture = reference.fixture();
    OntologyProfile profile = OntologyUseTaskPlannerTest.profile();
    String scopeReceiptSha256 = sha256("scoped-relation-scope-receipt");
    String finalTaskRefsSha256 = sha256("scoped-relation-final-task-refs");
    OntologyRunInputs.PrerequisiteRun prerequisiteRun =
        actualPrerequisiteRun(reference, "scoped-relation-result-binding");
    List<OntologyRunInputs.PrerequisiteRun> prerequisiteRuns = List.of(prerequisiteRun);
    ObjectNode executionIdentity = executionIdentity();
    OntologyRequestFactory factory = new OntologyRequestFactory();

    PreparedOntologyUseRequest prepared =
        factory.prepareScopedRelationUse(
            manifest,
            reference.task().taskRef(),
            fixture.corpus(),
            fixture.materials(),
            reference.prerequisites(),
            profile,
            executionIdentity,
            scopeReceiptSha256,
            finalTaskRefsSha256,
            OntologyUseKind.REFERENCE,
            REFERENCE_V2,
            prerequisiteRuns);
    OntologyUseResponse response =
        OntologyScopedReferenceValidationTest.parseV2(
            prepared, OntologyScopedReferenceValidationTest.sourceResponse(prepared));
    OntologyUseValidationReport report =
        OntologyScopedReferenceValidationTest.validate(prepared, response);
    OntologyUseJobOutcome outcome = outcome(prepared, response, report, completionMetadata());

    factory.requireScopedRelationResultBinding(
        manifest,
        outcome,
        prepared,
        fixture.corpus(),
        fixture.materials(),
        reference.prerequisites(),
        profile,
        scopeReceiptSha256,
        finalTaskRefsSha256,
        OntologyUseKind.REFERENCE,
        REFERENCE_V2,
        prerequisiteRuns);

    OntologyRunInputs.PrerequisiteRun changedPublication =
        new OntologyRunInputs.PrerequisiteRun(
            prerequisiteRun.runId(),
            publicationReference(prerequisiteRun.runId(), "changed-prior-publication"),
            prerequisiteRun.sourceKey(),
            prerequisiteRun.useManifestSha256(),
            prerequisiteRun.outcomeTaskRefsSha256());
    assertThatThrownBy(
            () ->
                factory.requireScopedRelationResultBinding(
                    manifest,
                    outcome,
                    prepared,
                    fixture.corpus(),
                    fixture.materials(),
                    reference.prerequisites(),
                    profile,
                    scopeReceiptSha256,
                    finalTaskRefsSha256,
                    OntologyUseKind.REFERENCE,
                    REFERENCE_V2,
                    List.of(changedPublication)))
        .isInstanceOf(IllegalArgumentException.class);

    ObjectNode changedMetadata = outcome.completeMetadata();
    changedMetadata.put("providerBindingKey", "changed-provider-binding");
    OntologyUseJobOutcome changedMetadataOutcome =
        outcome(prepared, response, report, changedMetadata);
    assertThatThrownBy(
            () ->
                factory.requireScopedRelationResultBinding(
                    manifest,
                    changedMetadataOutcome,
                    prepared,
                    fixture.corpus(),
                    fixture.materials(),
                    reference.prerequisites(),
                    profile,
                    scopeReceiptSha256,
                    finalTaskRefsSha256,
                    OntologyUseKind.REFERENCE,
                    REFERENCE_V2,
                    prerequisiteRuns))
        .isInstanceOf(IllegalArgumentException.class);
  }

  private static OntologyUseJobOutcome outcome(
      PreparedOntologyUseRequest prepared,
      OntologyUseResponse response,
      OntologyUseValidationReport report,
      ObjectNode completionMetadata) {
    return new OntologyUseJobOutcome(
        prepared.packet().task().taskRef(),
        OntologyUseKind.REFERENCE,
        OntologyUseJobOutcome.Status.SUCCEEDED,
        report.structureValid(),
        report.contractComplete(),
        report.response().orElse(response),
        report.toJson(),
        OntologyUseJobOutcome.preparedSnapshot(prepared),
        prepared.fingerprint(),
        completionMetadata);
  }

  private static OntologyRunInputs.PrerequisiteRun actualPrerequisiteRun(
      OntologyScopedRelationRequestTest.ReferenceCase reference, String seed) {
    AnalysisRunId runId = AnalysisRunId.parse("analysis-run:" + sha256(seed + "-run"));
    List<String> localTaskRefs =
        reference.prerequisites().snapshots().stream()
            .map(OntologyUsePrerequisites.Snapshot::taskRef)
            .sorted()
            .toList();
    return new OntologyRunInputs.PrerequisiteRun(
        runId,
        publicationReference(runId, seed),
        reference.manifest().sourceKey(),
        reference.manifest().canonicalSha256(),
        canonicalSha256(localTaskRefs));
  }

  private static ModulePublicationReference publicationReference(AnalysisRunId runId, String seed) {
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            runId,
            AnalysisStepKey.FLOW_INTERPRETATION,
            12,
            "ontology-single-recognizer"),
        ModuleArtifactRoot.parse("module-root:" + sha256(seed + "-root")),
        ModuleReceiptId.parse("module-receipt:" + sha256(seed + "-receipt-id")),
        new Sha256Digest(sha256(seed + "-receipt")));
  }

  private static ObjectNode executionIdentity() {
    ObjectNode runtime =
        JSON.createObjectNode()
            .put("upstreamProvider", "fixture")
            .put("model", "fixture-model")
            .put("reasoningEffort", "xhigh")
            .put("sandbox", "fixture");
    ObjectNode identity =
        JSON.createObjectNode()
            .put("providerBindingKey", "fixture-provider")
            .put("quotaScope", "fixture-quota");
    identity.set("runtimeIdentity", runtime);
    identity.put("launcherSha256", "a".repeat(64));
    identity.putNull("serviceTier");
    return identity;
  }

  private static ObjectNode completionMetadata() {
    ObjectNode runtime =
        JSON.createObjectNode()
            .put("upstreamProvider", "fixture")
            .put("model", "fixture-model")
            .put("reasoningEffort", "xhigh")
            .put("sandbox", "fixture");
    ObjectNode metadata =
        JSON.createObjectNode()
            .put("providerBindingKey", "fixture-provider")
            .put("quotaScope", "fixture-quota")
            .put("phase", "ontologyEntryPair");
    metadata.set("expectedRuntimeIdentity", runtime);
    metadata.set("returnedRuntimeIdentity", runtime.deepCopy());
    metadata.put("requestStarted", true);
    metadata.put("requestEnded", true);
    metadata.put("rawCaptureStatus", "COMPLETE");
    metadata.putNull("requestedServiceTier");
    metadata.putNull("serviceTier");
    metadata.put("reused", false);
    return metadata;
  }

  private static String canonicalSha256(List<String> values) {
    var array = JSON.createArrayNode();
    values.forEach(array::add);
    return sha256(CANONICAL.encodeCanonical(array).copyToByteArray());
  }

  private static String sha256(String value) {
    return sha256(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String sha256(byte[] value) {
    try {
      return java.util.HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (Exception failure) {
      throw new AssertionError(failure);
    }
  }
}
