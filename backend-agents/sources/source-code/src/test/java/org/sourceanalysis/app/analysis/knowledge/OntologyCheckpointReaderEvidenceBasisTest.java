package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.lang.reflect.Proxy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseJobOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseKind;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUsePublishedOutcome;
import org.sourceanalysis.app.analysis.interpretation.ontology.UseTaskManifest;
import org.sourceanalysis.app.analysis.inventory.PreparedSourceReference;
import org.sourceanalysis.app.artifact.AnalysisStepInstallRequest;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepPublisherModuleProvenance;
import org.sourceanalysis.app.artifact.AnalysisStepReceipt;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepPayload;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.InstalledAnalysisStepPublication;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.OntologyRuntimeCodec;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Direct regression for the two persisted publication shapes accepted by Step05 evidence. */
class OntologyCheckpointReaderEvidenceBasisTest {

  private static final CanonicalJsonCodec JSON = new CanonicalJsonCodec();
  private static final ObjectMapper MAPPER = new ObjectMapper();

  @TempDir Path temporaryDirectory;

  @Test
  void scopedProjectionCallbackReceivesMarkedOutcomesWhileLegacyReaderRejectsMarkers()
      throws Exception {
    OntologyUsePublishedOutcome receiptMarked = projectionMarkerOutcome(true);
    OntologyUsePublishedOutcome digestMarked = projectionMarkerOutcome(false);
    List<OntologyUsePublishedOutcome> outcomes = List.of(receiptMarked, digestMarked);
    OntologyVerifiedScopedSelection selection =
        new OntologyVerifiedScopedSelection(
            "a".repeat(64), List.of("task"), List.of("task"), OntologyUseKind.LOCAL);
    AtomicInteger callbackCalls = new AtomicInteger();
    OntologyCheckpointReader callbackReader =
        new OntologyCheckpointReader(
            unusedStore(CanonicalModuleArtifactStore.class),
            unusedStore(CanonicalAnalysisStepArtifactStore.class),
            null,
            (checkpoint, basis, manifest, actualSelection, actualOutcomes) -> {
              callbackCalls.incrementAndGet();
              assertThat(actualSelection).isEqualTo(selection);
              assertThat(actualOutcomes).containsExactlyElementsOf(outcomes);
            });

    invokeScopedProjectionDispatch(callbackReader, selection, outcomes);

    assertThat(callbackCalls).hasValue(1);
    OntologyCheckpointReader legacyReader =
        new OntologyCheckpointReader(
            unusedStore(CanonicalModuleArtifactStore.class),
            unusedStore(CanonicalAnalysisStepArtifactStore.class),
            null);
    for (OntologyUsePublishedOutcome outcome : outcomes) {
      assertThatThrownBy(
              () -> invokeScopedProjectionDispatch(legacyReader, selection, List.of(outcome)))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ontology use checkpoint is invalid");
    }
  }

  @Test
  void verifyEvidenceBasisAcceptsWireAndMetadataPublicationShapesButRejectsIdentityDrift()
      throws Exception {
    Fixture source = installSourceFixture(temporaryDirectory.resolve("wire-source"));

    ReopenedAnalysisStepPublication wire = freshReopen(source.root(), source.reference());
    assertThatCode(() -> OntologyCheckpointReader.verifyEvidenceBasis(wire, source.basis()))
        .doesNotThrowAnyException();

    ReopenedAnalysisStepPublication dto =
        installVariant(
            temporaryDirectory.resolve("dto-publication"),
            source,
            header ->
                ((ObjectNode) header.get("sourceInventory"))
                    .set(
                        "publication",
                        OntologyPublicationSupport.metadataNode(
                            source.basis().preparedSource().publication())));
    assertThatCode(() -> OntologyCheckpointReader.verifyEvidenceBasis(dto, source.basis()))
        .doesNotThrowAnyException();

    ReopenedAnalysisStepPublication dtoWithUnknownPublicationField =
        installVariant(
            temporaryDirectory.resolve("dto-publication-unknown-field"),
            source,
            header -> {
              ObjectNode publication =
                  OntologyPublicationSupport.metadataNode(
                      source.basis().preparedSource().publication());
              publication.put("unknownPublicationField", "must-not-be-accepted");
              assertThat(
                      publication.equals(
                          OntologyPublicationSupport.metadataNode(
                              source.basis().preparedSource().publication())))
                  .isFalse();
              ((ObjectNode) header.get("sourceInventory")).set("publication", publication);
            });
    assertInvalid(dtoWithUnknownPublicationField, source.basis());

    ReopenedAnalysisStepPublication hybridPublication =
        installVariant(
            temporaryDirectory.resolve("hybrid-publication-identity"),
            source,
            header -> {
              ObjectNode sourceInventory = (ObjectNode) header.get("sourceInventory");
              ObjectNode wirePublication = (ObjectNode) sourceInventory.get("publication");
              ObjectNode officialWirePublication =
                  (ObjectNode)
                      OntologyRuntimeCodec.encodeSelectedSourceBasis(source.basis())
                          .path("preparedSource")
                          .path("publication");
              ObjectNode officialDtoPublication =
                  OntologyPublicationSupport.metadataNode(
                      source.basis().preparedSource().publication());
              assertThat(wirePublication.equals(officialWirePublication)).isTrue();

              ObjectNode hybrid = wirePublication.deepCopy();
              ObjectNode hybridAddress = (ObjectNode) hybrid.get("address");
              String wireAnalysisStepKey = hybridAddress.path("analysisStepKey").asText();
              String dtoAnalysisStepKey =
                  officialDtoPublication.path("address").path("analysisStepKey").asText();
              assertThat(wireAnalysisStepKey)
                  .isEqualTo(
                      source
                          .basis()
                          .preparedSource()
                          .publication()
                          .address()
                          .analysisStepKey()
                          .wireValue());
              assertThat(dtoAnalysisStepKey)
                  .isEqualTo(
                      source
                          .basis()
                          .preparedSource()
                          .publication()
                          .address()
                          .analysisStepKey()
                          .name());
              assertThat(wireAnalysisStepKey).isNotEqualTo(dtoAnalysisStepKey);
              hybridAddress.put("analysisStepKey", dtoAnalysisStepKey);
              assertThat(hybrid.equals(officialWirePublication)).isFalse();
              assertThat(hybrid.equals(officialDtoPublication)).isFalse();
              assertThat(hybrid.path("address").path("runId").asText())
                  .isEqualTo(officialWirePublication.path("address").path("runId").asText());
              assertThat(hybrid.path("analysisStepArtifactRoot").asText())
                  .isEqualTo(officialWirePublication.path("analysisStepArtifactRoot").asText());
              assertThat(hybrid.path("analysisStepReceiptId").asText())
                  .isEqualTo(officialWirePublication.path("analysisStepReceiptId").asText());
              assertThat(hybrid.path("analysisStepReceiptSha256").asText())
                  .isEqualTo(officialWirePublication.path("analysisStepReceiptSha256").asText());
              sourceInventory.set("publication", hybrid);
            });
    assertInvalid(hybridPublication, source.basis());

    AnalysisStepPublicationReference changedReceiptSha =
        changedReceiptSha(source.basis().preparedSource().publication());
    ReopenedAnalysisStepPublication changedReceiptShaPublication =
        installVariant(
            temporaryDirectory.resolve("changed-publication-sha"),
            source,
            header ->
                ((ObjectNode) header.get("sourceInventory"))
                    .set(
                        "publication",
                        OntologyPublicationSupport.metadataNode(changedReceiptSha)));
    assertInvalid(changedReceiptShaPublication, source.basis());

    ReopenedAnalysisStepPublication wrongSnapshot =
        installVariant(
            temporaryDirectory.resolve("wrong-snapshot"),
            source,
            header -> header.put("sourceSnapshotId", "snapshot:" + "b".repeat(64)));
    assertInvalid(wrongSnapshot, source.basis());

    SelectedSourceBasis wrongScope =
        new SelectedSourceBasis(
            SelectedSourceBasis.Kind.PREPARED_V1,
            source.basis().preparedSource(),
            null,
            source.basis().snapshotId(),
            new Sha256Digest("0".repeat(64)));
    assertInvalid(wire, wrongScope);

    PreparedSourceReference prepared = source.basis().preparedSource();
    SelectedSourceBasis wrongUpstream =
        new SelectedSourceBasis(
            SelectedSourceBasis.Kind.PREPARED_V1,
            new PreparedSourceReference(
                prepared.sourceVersionId(),
                changedReceiptSha,
                prepared.schemaBundleRef(),
                prepared.artifactPolicyRegistryRef()),
            null,
            source.basis().snapshotId(),
            source.basis().effectiveScopeDigest());
    assertInvalid(wire, wrongUpstream);
  }

  private static Fixture installSourceFixture(Path root) throws Exception {
    Files.createDirectory(root);
    CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(root)) {
      var modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      OntologyP09StorageFixture.Step05 step =
          OntologyP09StorageFixture.frozenStep05(modules, steps, controls, policies);
      ReopenedAnalysisStepPublication reopened = steps.reopen(step.stepReference());
      List<CanonicalModulePayload> payloads =
          reopened.semanticPayloads().stream()
              .map(OntologyCheckpointReaderEvidenceBasisTest::modulePayload)
              .toList();
      return new Fixture(
          root, step.stepReference(), step.sourceBasis(), reopened.receipt(), payloads);
    }
  }

  @Test
  void downstreamBasisCheckRecognizesAuthenticatedSemanticIndexShape() throws Exception {
    Fixture source = installSourceFixture(temporaryDirectory.resolve("semantic-index-basis"));
    var old = freshReopen(source.root(), source.reference());
    // A downstream descriptor-routing fixture, not a substitute for Store authentication.
    // Actual semantic Step05 Store/readback is checked by the real-source diagnostic.
    var mapped = old.semanticPayloads().stream().map(payload -> {
      var d = payload.descriptor();
      if (!"ENTRY_EVIDENCE_INDEX".equals(d.artifactType())) return payload;
      var descriptor = new org.sourceanalysis.app.artifact.ArtifactDescriptor(
          d.fileName(), d.artifactType(),
          org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract.FRONTEND_CONTEXT_INDEX_SCHEMA,
          d.artifactId(), d.mediaType(), d.sizeBytes(), d.sha256());
      return new VerifiedCanonicalPayload(descriptor, payload.canonicalUtf8());
    }).toList();
    var semantic = new ReopenedAnalysisStepPublication(old.reference(), old.receipt(), mapped,
        old.archiveManifestPayload());
    assertThatCode(() -> OntologyCheckpointReader.verifyEvidenceBasis(semantic, source.basis()))
        .doesNotThrowAnyException();
    var basis = source.basis();
    var drift = new SelectedSourceBasis(basis.kind(), basis.preparedSource(), null,
        basis.snapshotId(), new Sha256Digest("0".repeat(64)));
    assertInvalid(semantic, drift);
  }

  private static ReopenedAnalysisStepPublication installVariant(
      Path root, Fixture source, Consumer<ObjectNode> indexHeaderMutation) throws Exception {
    Files.createDirectory(root);
    AnalysisStepPublicationReference installedReference;
    CanonicalArtifactPolicyRegistry policies = OntologyP09StorageFixture.policies();
    ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
    try (RunStoreHandle handle = RunStoreBootstrap.openForTest(root)) {
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      var steps = OntologyP09StorageFixture.stepStore(handle, policies);
      List<CanonicalModulePayload> payloads =
          source.payloads().stream()
              .map(
                  payload ->
                      "ENTRY_EVIDENCE_INDEX".equals(payload.artifactType())
                          ? reSignIndex(modules, payload, indexHeaderMutation)
                          : payload)
              .toList();
      InstalledModulePublication module =
          modules.install(
              new ModuleInstallRequest(
                  new AnalysisStepModuleAddress(
                      source.reference().address().runId(),
                      AnalysisStepKey.BUSINESS_FLOWS,
                      4,
                      "entry-evidence"),
                  "v3",
                  List.of(),
                  controls,
                  ModuleCompletionStatus.SUCCEEDED,
                  List.of(),
                  payloads));
      InstalledAnalysisStepPublication step =
          steps.install(
              new AnalysisStepInstallRequest(
                  source.reference().address(),
                  new AnalysisStepPublisherModuleProvenance(module.reference()),
                  source.receipt().upstreamAnalysisStepReferences(),
                  controls,
                  source.receipt().status(),
                  source.receipt().gapRefs(),
                  payloads.stream()
                      .map(OntologyCheckpointReaderEvidenceBasisTest::stepPayload)
                      .toList(),
                  null));
      installedReference = step.reference();
    }
    return freshReopen(root, installedReference);
  }

  private static ReopenedAnalysisStepPublication freshReopen(
      Path root, AnalysisStepPublicationReference reference) {
    try (RunStoreHandle handle = RunStoreBootstrap.open(root)) {
      return OntologyP09StorageFixture.stepStore(handle, OntologyP09StorageFixture.policies())
          .reopen(reference);
    }
  }

  private static CanonicalModulePayload reSignIndex(
      CanonicalModuleArtifactStore modules,
      CanonicalModulePayload original,
      Consumer<ObjectNode> indexHeaderMutation) {
    ObjectNode content = (ObjectNode) JSON.parseCanonical(original.canonicalUtf8()).deepCopy();
    content.remove("artifactType");
    content.remove("artifactId");
    if (!(content.get("header") instanceof ObjectNode header)) {
      throw new AssertionError("fixture index must contain a header object");
    }
    indexHeaderMutation.accept(header);
    return OntologyPublicationSupport.standalonePayload(
        modules, original.fileName(), original.artifactType(), original.schemaVersion(), content);
  }

  private static CanonicalModulePayload modulePayload(VerifiedCanonicalPayload payload) {
    var descriptor = payload.descriptor();
    return new CanonicalModulePayload(
        descriptor.fileName(),
        descriptor.artifactType(),
        descriptor.schemaVersion(),
        descriptor.artifactId(),
        descriptor.mediaType(),
        payload.canonicalUtf8());
  }

  private static CanonicalAnalysisStepPayload stepPayload(CanonicalModulePayload payload) {
    return new CanonicalAnalysisStepPayload(
        payload.fileName(),
        payload.artifactType(),
        payload.schemaVersion(),
        payload.artifactId(),
        payload.mediaType(),
        payload.canonicalUtf8());
  }

  private static AnalysisStepPublicationReference changedReceiptSha(
      AnalysisStepPublicationReference reference) {
    String candidate = "f".repeat(64);
    if (candidate.equals(reference.analysisStepReceiptSha256().value())) {
      candidate = "e".repeat(64);
    }
    return new AnalysisStepPublicationReference(
        reference.address(),
        reference.analysisStepArtifactRoot(),
        reference.analysisStepReceiptId(),
        new Sha256Digest(candidate));
  }

  private static void assertInvalid(
      ReopenedAnalysisStepPublication evidence, SelectedSourceBasis basis) {
    assertThatThrownBy(() -> OntologyCheckpointReader.verifyEvidenceBasis(evidence, basis))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("ontology use checkpoint is invalid");
  }

  private static OntologyUsePublishedOutcome projectionMarkerOutcome(boolean includeReceipt) {
    ObjectNode value = MAPPER.createObjectNode()
        .put("schemaVersion", OntologyUsePublishedOutcome.VERSION)
        .put("taskRef", "task")
        .put("kind", OntologyUseKind.LOCAL.name())
        .put("status", OntologyUseJobOutcome.Status.PROVIDER_FAILED.name())
        .put("structureValid", false)
        .put("contractComplete", false)
        .put("inputFingerprint", "a".repeat(64))
        .put("responseFingerprint", OntologyPublicationSupport.sha256Hex(new byte[0]));
    value.set("outputSchema", MAPPER.createObjectNode());
    value.putNull("response");
    value.set("validation", MAPPER.createObjectNode());
    value.set("completeMetadata", MAPPER.createObjectNode());

    ObjectNode sourceMap = MAPPER.createObjectNode();
    if (includeReceipt) sourceMap.putObject("projectionReceipt").put("taskRef", "task");
    else sourceMap.put("projectionReceiptSha256", "b".repeat(64));
    return OntologyUsePublishedOutcome.reopen(value, sourceMap);
  }

  private static void invokeScopedProjectionDispatch(
      OntologyCheckpointReader reader,
      OntologyVerifiedScopedSelection selection,
      List<OntologyUsePublishedOutcome> outcomes) {
    try {
      Method method = OntologyCheckpointReader.class.getDeclaredMethod(
          "verifyScopedProjection",
          ModulePublicationReference.class,
          SelectedSourceBasis.class,
          UseTaskManifest.class,
          OntologyVerifiedScopedSelection.class,
          List.class);
      method.setAccessible(true);
      method.invoke(reader, null, null, null, selection, outcomes);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw new AssertionError(failure.getCause());
    } catch (ReflectiveOperationException failure) {
      throw new AssertionError("scoped projection callback dispatch seam is missing", failure);
    }
  }

  private static <T> T unusedStore(Class<T> type) {
    Object proxy = Proxy.newProxyInstance(
        type.getClassLoader(), new Class<?>[] {type},
        (ignored, method, arguments) -> {
          throw new AssertionError("reader dispatch test must not access artifact stores");
        });
    return type.cast(proxy);
  }

  private record Fixture(
      Path root,
      AnalysisStepPublicationReference reference,
      SelectedSourceBasis basis,
      AnalysisStepReceipt receipt,
      List<CanonicalModulePayload> payloads) {}
}
