package org.sourceanalysis.app.analysis.knowledge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.adapter.cli.ConfiguredByTargetCorrectionVerifier;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepArtifactRoot;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepReceiptId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.OntologyP09StorageFixture;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.capture.localgit.SourceRegistrationReference;
import org.sourceanalysis.app.runtime.OntologyArtifactReader;
import org.sourceanalysis.app.runtime.OntologyRunOutput;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;

/** Direct Reader seam test over a small real-filesystem v10 publication and a test verifier. */
public class OntologySemanticHandoffTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final CanonicalJsonCodec CANONICAL = new CanonicalJsonCodec();
  private static final String CATALOG_SCHEMA = "ontology-protected-by-target-catalog-v1";
  private static final String COVERAGE_SCHEMA = "ontology-protected-by-target-coverage-v1";
  private static final String ADMISSION_SCHEMA = "ontology-protected-by-target-admission-v1";
  private static final String LOG_SCHEMA = "ontology-protected-by-target-log-v1";
  private static final String MAP_SCHEMA = "ontology-protected-by-target-source-map-v1";

  @TempDir Path temporaryDirectory;

  /**
   * Test-only bridge to a small real-filesystem v10 Reader carrier. The configured verifier is
   * synthetic and proves only that the Reader uses its source-aware verification seam.
   */
  public static SyntheticCurrentFixture openSyntheticCurrentFixture(
      Path root,
      SelectedSourceBasis basis,
      org.sourceanalysis.app.artifact.AnalysisStepPublicationReference evidence,
      String manifestFingerprint,
      OntologyRefinementInput.Scope scope)
      throws Exception {
    return openSyntheticCurrentFixture(root, basis, evidence, manifestFingerprint, scope, true);
  }

  /** Same real v10 fixture with a caller-selected historical execution flag for status separation. */
  public static SyntheticCurrentFixture openSyntheticCurrentFixture(
      Path root,
      SelectedSourceBasis basis,
      org.sourceanalysis.app.artifact.AnalysisStepPublicationReference evidence,
      String manifestFingerprint,
      OntologyRefinementInput.Scope scope,
      boolean historicalExecutionComplete)
      throws Exception {
    return openSyntheticCurrentFixture(root, basis, evidence, manifestFingerprint, scope,
        historicalExecutionComplete, false);
  }

  /** Opens the same v10 test carrier in a RunStore already initialized by source preparation. */
  public static SyntheticCurrentFixture openSyntheticCurrentFixtureInExistingStore(
      Path root,
      SelectedSourceBasis basis,
      org.sourceanalysis.app.artifact.AnalysisStepPublicationReference evidence,
      String manifestFingerprint,
      OntologyRefinementInput.Scope scope,
      boolean historicalExecutionComplete)
      throws Exception {
    return openSyntheticCurrentFixture(root, basis, evidence, manifestFingerprint, scope,
        historicalExecutionComplete, true);
  }

  private static SyntheticCurrentFixture openSyntheticCurrentFixture(
      Path root,
      SelectedSourceBasis basis,
      org.sourceanalysis.app.artifact.AnalysisStepPublicationReference evidence,
      String manifestFingerprint,
      OntologyRefinementInput.Scope scope,
      boolean historicalExecutionComplete,
      boolean existingStore)
      throws Exception {
    Files.createDirectories(root);
    Path runStoreRoot = Files.createDirectories(root.resolve("run-store"));
    RunStoreHandle handle = existingStore
        ? RunStoreBootstrap.open(runStoreRoot)
        : RunStoreBootstrap.openForTest(runStoreRoot);
    try {
      CanonicalArtifactPolicyRegistry policies = v10Policies();
      CanonicalModuleArtifactStore modules =
          OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps =
          OntologyP09StorageFixture.stepStore(handle, policies);
      ArtifactControls controls = OntologyP09StorageFixture.controls(policies);
      AnalysisRunId runId = runId('8');
      ObjectNode receipt = correctionReceipt(runId);
      ObjectNode wrapper = currentWrapper(basis, receipt, scope);
      ModulePublicationReference checkpoint = installV10(modules, controls, runId, wrapper);
      OntologyRunOutput originalOutput =
          new OntologyRunOutput(
              OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
              null,
              checkpoint,
              evidence,
              basis,
              manifestFingerprint,
              historicalExecutionComplete,
              false,
              true,
              "PARTIAL_SUPPORTED");
      AtomicInteger verifierCalls = new AtomicInteger();
      ConfiguredByTargetCorrectionVerifier verifier =
          testByTargetVerifier(receipt, wrapper, basis, originalOutput, verifierCalls);
      OntologyArtifactReader reader =
          new OntologyArtifactReader(modules, steps, modules, null, null, verifier);
      OntologyArtifactReader.VerifiedCurrentSemanticState state =
          reader.reopenCurrentSemanticState(checkpoint, originalOutput);
      if (verifierCalls.get() != 1) {
        throw new AssertionError("expected one source-aware verifier call");
      }
      return new SyntheticCurrentFixture(handle, checkpoint, originalOutput, state);
    } catch (Exception failure) {
      handle.close();
      throw failure;
    } catch (Error failure) {
      handle.close();
      throw failure;
    }
  }

  public static final class SyntheticCurrentFixture implements AutoCloseable {
    private final RunStoreHandle handle;
    private final ModulePublicationReference checkpoint;
    private final OntologyRunOutput output;
    private final OntologyArtifactReader.VerifiedCurrentSemanticState state;
    private boolean closed;

    private SyntheticCurrentFixture(
        RunStoreHandle handle,
        ModulePublicationReference checkpoint,
        OntologyRunOutput output,
        OntologyArtifactReader.VerifiedCurrentSemanticState state) {
      this.handle = handle;
      this.checkpoint = checkpoint;
      this.output = output;
      this.state = state;
    }

    public ModulePublicationReference checkpoint() {
      return checkpoint;
    }

    public OntologyRunOutput output() {
      return output;
    }

    public OntologyArtifactReader.VerifiedCurrentSemanticState state() {
      return state;
    }

    public RunStoreHandle runStoreHandle() {
      return handle;
    }

    public void closeStore() throws Exception {
      if (!closed) {
        closed = true;
        handle.close();
      }
    }

    @Override
    public void close() throws Exception {
      closeStore();
    }
  }

  @Test
  void reopensCurrentV10AsOpaqueOutputBoundStateAndRejectsMismatchedOutputAndV7()
      throws Exception {
    Files.createDirectories(temporaryDirectory.resolve("run-store"));
    try (RunStoreHandle handle =
        RunStoreBootstrap.openForTest(temporaryDirectory.resolve("run-store"))) {
      CanonicalArtifactPolicyRegistry policies = v10Policies();
      CanonicalModuleArtifactStore modules = OntologyP09StorageFixture.moduleStore(handle, policies);
      CanonicalAnalysisStepArtifactStore steps = OntologyP09StorageFixture.stepStore(handle, policies);
      ArtifactControls controls = OntologyP09StorageFixture.controls(policies);

      AnalysisRunId runId = runId('1');
      SelectedSourceBasis basis = sourceBasis('2');
      ObjectNode receipt = correctionReceipt(runId);
      ObjectNode wrapper = currentWrapper(basis, receipt);
      ModulePublicationReference checkpoint =
          installV10(modules, controls, runId, wrapper);
      AnalysisStepPublicationReference evidence = evidencePublication(runId);
      OntologyRunOutput originalOutput = output(checkpoint, evidence, basis, '3');
      AtomicInteger verifierCalls = new AtomicInteger();
      ConfiguredByTargetCorrectionVerifier verifier =
          testByTargetVerifier(receipt, wrapper, basis, originalOutput, verifierCalls);
      OntologyArtifactReader reader =
          new OntologyArtifactReader(modules, steps, modules, null, null, verifier);

      ObjectNode wrapperBefore = wrapper.deepCopy();
      ObjectNode expectedProjection =
          OntologyBusinessViewImport.projectCurrentSemanticState(wrapper.deepCopy());
      Method reopen = currentStateMethod();
      Class<?> carrierType = reopen.getReturnType();
      assertThat(carrierType.getSimpleName()).isEqualTo("VerifiedCurrentSemanticState");
      assertThat(Modifier.isFinal(carrierType.getModifiers())).isTrue();
      assertThat(carrierType.getConstructors()).isEmpty();
      assertThat(carrierType.getDeclaredConstructors()).hasSize(1);
      assertThat(Modifier.isPrivate(carrierType.getDeclaredConstructors()[0].getModifiers()))
          .isTrue();
      assertThat(carrierType.getMethod("checkpoint").getReturnType())
          .isEqualTo(ModulePublicationReference.class);
      assertThat(carrierType.getMethod("originalOutput").getReturnType())
          .isEqualTo(OntologyRunOutput.class);
      assertThat(carrierType.getMethod("semanticProjection").getReturnType())
          .isEqualTo(ObjectNode.class);
      Class<?> oldV7Carrier =
          Class.forName("org.sourceanalysis.app.runtime.OntologyArtifactReader$VerifiedBusinessViewLineage");
      assertThat(carrierType).isNotEqualTo(oldV7Carrier);
      assertThat(oldV7Carrier.isAssignableFrom(carrierType)).isFalse();
      assertThat(OntologyBusinessViewImport.class
              .getMethod("projectCurrentSemanticState", ObjectNode.class)
              .getReturnType())
          .isEqualTo(ObjectNode.class);

      Object current = invokeCurrent(reopen, reader, checkpoint, originalOutput);
      assertThat(current.getClass()).isEqualTo(carrierType);
      assertThat(invoke(current, "checkpoint")).isEqualTo(checkpoint);
      assertThat(invoke(current, "originalOutput")).isEqualTo(originalOutput);
      ObjectNode projection = (ObjectNode) invoke(current, "semanticProjection");
      assertThat(projection).isEqualTo(expectedProjection);
      projection.put("testOnlyDetachedMutation", true);
      assertThat(invoke(current, "semanticProjection")).isEqualTo(expectedProjection);
      assertThat(wrapper).isEqualTo(wrapperBefore);
      assertThat(verifierCalls.get()).isEqualTo(1);

      OntologyRunOutput wrongBasis =
          copyOutput(
              originalOutput,
              checkpoint,
              sourceBasis('4'),
              originalOutput.manifestFingerprint());
      assertThatThrownBy(() -> invokeCurrent(reopen, reader, checkpoint, wrongBasis))
          .isInstanceOf(IllegalArgumentException.class);
      OntologyRunOutput wrongManifest =
          copyOutput(originalOutput, checkpoint, basis, "5".repeat(64));
      assertThatThrownBy(() -> invokeCurrent(reopen, reader, checkpoint, wrongManifest))
          .isInstanceOf(IllegalArgumentException.class);
      ModulePublicationReference otherCheckpoint =
          new ModulePublicationReference(
              checkpoint.address(),
              checkpoint.moduleArtifactRoot(),
              checkpoint.moduleReceiptId(),
              Sha256Digest.parse("6".repeat(64)));
      OntologyRunOutput wrongCheckpoint =
          copyOutput(originalOutput, otherCheckpoint, basis, originalOutput.manifestFingerprint());
      assertThatThrownBy(() -> invokeCurrent(reopen, reader, checkpoint, wrongCheckpoint))
          .isInstanceOf(IllegalArgumentException.class);
      assertThat(verifierCalls.get()).isEqualTo(4);

      ModulePublicationReference v7Reference =
          installV7(modules, controls, runId('7'));
      int beforeV7 = verifierCalls.get();
      assertThatThrownBy(() -> invokeCurrent(reopen, reader, v7Reference, originalOutput))
          .isInstanceOf(RuntimeException.class);
      assertThat(verifierCalls.get()).isEqualTo(beforeV7);
    }
  }

  private static Method currentStateMethod() throws Exception {
    return OntologyArtifactReader.class.getMethod(
        "reopenCurrentSemanticState", ModulePublicationReference.class, OntologyRunOutput.class);
  }

  private static Object invokeCurrent(
      Method method,
      OntologyArtifactReader reader,
      ModulePublicationReference checkpoint,
      OntologyRunOutput output)
      throws Exception {
    try {
      return method.invoke(reader, checkpoint, output);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw failure;
    }
  }

  private static Object invoke(Object target, String methodName) throws Exception {
    try {
      return target.getClass().getMethod(methodName).invoke(target);
    } catch (InvocationTargetException failure) {
      if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
      if (failure.getCause() instanceof Error error) throw error;
      throw failure;
    }
  }

  private static ConfiguredByTargetCorrectionVerifier testByTargetVerifier(
      ObjectNode expectedReceipt,
      ObjectNode expectedWrapper,
      SelectedSourceBasis expectedBasis,
      OntologyRunOutput originalOutput,
      AtomicInteger calls)
      throws Exception {
    Function<ObjectNode, ConfiguredByTargetCorrectionVerifier.Verified> function =
        savedReceipt -> {
          calls.incrementAndGet();
          if (!CANONICAL.encodeCanonical(expectedReceipt).equals(CANONICAL.encodeCanonical(savedReceipt))
              || !sourceBasisWire(expectedBasis)
                  .equals(expectedWrapper.path("effectiveCatalog").path("sourceBasis"))) {
            throw new IllegalArgumentException("synthetic source-aware verifier rejected v10 receipt");
          }
          try {
            return verifiedWrapper(expectedWrapper, originalOutput);
          } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException(failure);
          }
        };
    Constructor<ConfiguredByTargetCorrectionVerifier> constructor =
        ConfiguredByTargetCorrectionVerifier.class.getDeclaredConstructor(Function.class);
    constructor.setAccessible(true);
    return constructor.newInstance(function);
  }

  private static ConfiguredByTargetCorrectionVerifier.Verified verifiedWrapper(
      ObjectNode wrapper, OntologyRunOutput output) throws ReflectiveOperationException {
    Constructor<ConfiguredByTargetCorrectionVerifier.Verified> constructor =
        ConfiguredByTargetCorrectionVerifier.Verified.class.getDeclaredConstructor(
            ObjectNode.class, List.class, OntologyRunOutput.class);
    constructor.setAccessible(true);
    return constructor.newInstance(wrapper, List.of(), output);
  }

  private static ModulePublicationReference installV10(
      CanonicalModuleArtifactStore modules,
      ArtifactControls controls,
      AnalysisRunId runId,
      ObjectNode wrapper) {
    ObjectNode saved = wrapper.deepCopy();
    ObjectNode coverage = JSON.createObjectNode();
    coverage.put("schemaVersion", COVERAGE_SCHEMA);
    coverage.put("catalogSha256", hash(saved));
    ObjectNode admission = JSON.createObjectNode();
    admission.put("schemaVersion", ADMISSION_SCHEMA);
    admission.put("catalogSha256", hash(saved));
    admission.put("coverageSha256", hash(coverage));
    ObjectNode log = header(LOG_SCHEMA, OntologyCatalogPublisher.REFINEMENT_TYPE);
    ObjectNode map = header(MAP_SCHEMA, OntologyCatalogPublisher.SOURCE_MAP_TYPE);
    List<CanonicalModulePayload> payloads =
        new ArrayList<>(
            List.of(
                OntologyPublicationSupport.standalonePayload(
                    modules,
                    OntologyCatalogPublisher.CATALOG_FILE,
                    OntologyCatalogPublisher.CATALOG_TYPE,
                    CATALOG_SCHEMA,
                    saved),
                OntologyPublicationSupport.standalonePayload(
                    modules,
                    OntologyCatalogPublisher.COVERAGE_FILE,
                    OntologyCatalogPublisher.COVERAGE_TYPE,
                    COVERAGE_SCHEMA,
                    coverage),
                OntologyPublicationSupport.standalonePayload(
                    modules,
                    OntologyCatalogPublisher.ADMISSION_FILE,
                    OntologyCatalogPublisher.ADMISSION_TYPE,
                    ADMISSION_SCHEMA,
                    admission),
                OntologyPublicationSupport.jsonlPayload(
                    modules,
                    OntologyCatalogPublisher.REFINEMENT_FILE,
                    OntologyCatalogPublisher.REFINEMENT_TYPE,
                    LOG_SCHEMA,
                    List.of(log)),
                OntologyPublicationSupport.jsonlPayload(
                    modules,
                    OntologyCatalogPublisher.SOURCE_MAP_FILE,
                    OntologyCatalogPublisher.SOURCE_MAP_TYPE,
                    MAP_SCHEMA,
                    List.of(map))));
    payloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
    return modules
        .install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
                "v10",
                List.of(),
                controls,
                ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                List.of("SYNTHETIC_HANDOFF_FIXTURE"),
                payloads))
        .reference();
  }

  private static ModulePublicationReference installV7(
      CanonicalModuleArtifactStore modules, ArtifactControls controls, AnalysisRunId runId) {
    ObjectNode catalog = JSON.createObjectNode();
    catalog.put("schemaVersion", "ontology-refinement-catalog-v3");
    catalog.put("fixture", "synthetic-v7-reference-only");
    ObjectNode coverage =
        JSON.createObjectNode().put("schemaVersion", "ontology-refinement-coverage-v3");
    ObjectNode admission =
        JSON.createObjectNode().put("schemaVersion", "ontology-refinement-admission-v3");
    List<CanonicalModulePayload> payloads =
        new ArrayList<>(
            List.of(
                OntologyPublicationSupport.standalonePayload(
                    modules,
                    OntologyCatalogPublisher.CATALOG_FILE,
                    OntologyCatalogPublisher.CATALOG_TYPE,
                    "ontology-refinement-catalog-v3",
                    catalog),
                OntologyPublicationSupport.standalonePayload(
                    modules,
                    OntologyCatalogPublisher.COVERAGE_FILE,
                    OntologyCatalogPublisher.COVERAGE_TYPE,
                    "ontology-refinement-coverage-v3",
                    coverage),
                OntologyPublicationSupport.standalonePayload(
                    modules,
                    OntologyCatalogPublisher.ADMISSION_FILE,
                    OntologyCatalogPublisher.ADMISSION_TYPE,
                    "ontology-refinement-admission-v3",
                    admission),
                OntologyPublicationSupport.jsonlPayload(
                    modules,
                    OntologyCatalogPublisher.REFINEMENT_FILE,
                    OntologyCatalogPublisher.REFINEMENT_TYPE,
                    "ontology-refinement-log-v3",
                    List.of(
                        header(
                            "ontology-refinement-log-v3",
                            OntologyCatalogPublisher.REFINEMENT_TYPE))),
                OntologyPublicationSupport.jsonlPayload(
                    modules,
                    OntologyCatalogPublisher.SOURCE_MAP_FILE,
                    OntologyCatalogPublisher.SOURCE_MAP_TYPE,
                    "ontology-refinement-source-map-v3",
                    List.of(
                        header(
                            "ontology-refinement-source-map-v3",
                            OntologyCatalogPublisher.SOURCE_MAP_TYPE)))));
    payloads.sort(Comparator.comparing(CanonicalModulePayload::fileName));
    return modules
        .install(
            new ModuleInstallRequest(
                new AnalysisStepModuleAddress(
                    runId, AnalysisStepKey.REPOSITORY_KNOWLEDGE, 6, "ontology-catalog-publisher"),
                "v7",
                List.of(),
                controls,
                ModuleCompletionStatus.SUCCEEDED_WITH_GAPS,
                List.of("SYNTHETIC_V7_REFERENCE"),
                payloads))
        .reference();
  }

  private static ObjectNode header(String schema, String artifactType) {
    return JSON.createObjectNode()
        .put("schemaVersion", schema)
        .put("artifactType", artifactType)
        .put("recordKind", "HEADER");
  }

  private static ObjectNode currentWrapper(
      SelectedSourceBasis basis, ObjectNode receipt) {
    ObjectNode wrapper = JSON.createObjectNode();
    wrapper.put("schemaVersion", CATALOG_SCHEMA);
    ObjectNode effective = wrapper.putObject("effectiveCatalog");
    effective.put("schemaVersion", "ontology-refinement-catalog-v2");
    effective.set("sourceBasis", sourceBasisWire(basis));
    effective.putArray("rawArtifacts");
    effective.putArray("relations").addObject()
        .put("kind", "relations").put("key", "old-overlay-relation");
    effective.putArray("objects").addObject()
        .put("kind", "objects").put("key", "document-1").put("meaning", "synthetic document");
    ObjectNode projection = effective.putObject("projectionData");
    projection.putArray("candidateRecords");
    projection.putArray("unadoptedRecords");
    projection.putArray("taskDispositions");

    ObjectNode derived = wrapper.putObject("derivedView");
    derived.put("schemaVersion", "ontology-derived-view-v1");
    derived.putArray("memberEvidence").addObject()
        .put("kind", "relations").put("id", "current-relation").put("authority", "SYNTHETIC");
    ObjectNode derivedEffective = derived.putObject("effectiveCatalog");
    derivedEffective.putArray("records").addObject()
        .put("kind", "relations").put("key", "current-relation")
        .put("from", "document-1").put("to", "document-1");

    wrapper.set("protectedByTargetCorrection", receipt.deepCopy());
    return wrapper;
  }

  private static ObjectNode currentWrapper(
      SelectedSourceBasis basis,
      ObjectNode receipt,
      OntologyRefinementInput.Scope scope) {
    ObjectNode wrapper = currentWrapper(basis, receipt);
    ObjectNode effective = (ObjectNode) wrapper.path("effectiveCatalog");
    effective.set("scope", scope.toJson());
    ArrayNode evidence = (ArrayNode) wrapper.path("derivedView").path("memberEvidence");
    ArrayNode records =
        (ArrayNode) wrapper.path("derivedView").path("effectiveCatalog").path("records");
    evidence.removeAll();
    records.removeAll();
    for (int index = 1; index <= 4; index++) {
      String key = "current-relation-" + index;
      evidence
          .addObject()
          .put("kind", "relations")
          .put("id", key)
          .put("authority", "SYNTHETIC_CURRENT_PATCH_" + index);
      records
          .addObject()
          .put("kind", "relations")
          .put("key", key)
          .put("from", "document-1")
          .put("to", "document-1")
          .put("genericPostimage", "corrected-postimage-" + index);
    }
    return wrapper;
  }

  private static ObjectNode correctionReceipt(AnalysisRunId patchRun) {
    ObjectNode receipt = JSON.createObjectNode();
    receipt.put("schemaVersion", "ontology-protected-by-target-receipt-v1");
    receipt.put("patchRunId", patchRun.value());
    receipt.putObject("retainedParentCheckpoint").put("synthetic", true);
    receipt.putObject("policy").put("sourceBasisKey", "synthetic-source-basis");
    receipt.putObject("patchResult").put("taskKey", "synthetic-patch-task");
    receipt.put("patchStartedSha256", "a".repeat(64));
    receipt.put("patchOutcomeSha256", "b".repeat(64));
    receipt.put("patchRawSha256", "c".repeat(64));
    return receipt;
  }

  private static SelectedSourceBasis sourceBasis(char marker) {
    String hex = String.valueOf(marker).repeat(64);
    ArtifactId snapshotId = ArtifactId.parse("snapshot:" + hex);
    SourceRegistrationReference capture =
        new SourceRegistrationReference(
            ArtifactId.parse("source-registration:" + hex),
            snapshotId.value(),
            new ArtifactReference(
                ArtifactId.parse("source-manifest:" + hex), Sha256Digest.parse(hex)),
            new ArtifactReference(
                ArtifactId.parse("source-capture-receipt:" + hex), Sha256Digest.parse(hex)));
    return new SelectedSourceBasis(
        SelectedSourceBasis.Kind.LEGACY_CAPTURE_V1,
        null,
        capture,
        snapshotId,
        Sha256Digest.parse(hex));
  }

  private static ObjectNode sourceBasisWire(SelectedSourceBasis basis) {
    return OntologyPublicationSupport.metadataNode(basis);
  }

  private static AnalysisStepPublicationReference evidencePublication(AnalysisRunId runId) {
    return new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(runId, AnalysisStepKey.BUSINESS_FLOWS),
        AnalysisStepArtifactRoot.parse("analysis-step-root:" + "d".repeat(64)),
        AnalysisStepReceiptId.parse("analysis-step-receipt:" + "e".repeat(64)),
        Sha256Digest.parse("f".repeat(64)));
  }

  private static OntologyRunOutput output(
      ModulePublicationReference checkpoint,
      AnalysisStepPublicationReference evidence,
      SelectedSourceBasis basis,
      char manifestMarker) {
    return new OntologyRunOutput(
        OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG,
        null,
        checkpoint,
        evidence,
        basis,
        String.valueOf(manifestMarker).repeat(64),
        true,
        true,
        true,
        "PARTIAL_SUPPORTED");
  }

  private static OntologyRunOutput copyOutput(
      OntologyRunOutput source,
      ModulePublicationReference checkpoint,
      SelectedSourceBasis basis,
      String manifest) {
    return new OntologyRunOutput(
        source.kind(),
        source.singleCheckpoint(),
        checkpoint,
        source.evidencePublication(),
        basis,
        manifest,
        source.executionComplete(),
        source.contractComplete(),
        source.requiredScopeComplete(),
        source.semanticReviewState());
  }

  private static AnalysisRunId runId(char marker) {
    return AnalysisRunId.parse("analysis-run:" + String.valueOf(marker).repeat(64));
  }

  private static CanonicalArtifactPolicyRegistry v10Policies() throws Exception {
    return policyRegistry(v10PolicyRows());
  }

  /** Registry for the synthetic v11 handoff publisher and the reserved v12 family. */
  public static CanonicalArtifactPolicyRegistry semanticHandoffOutputPolicies()
      throws Exception {
    return policyRegistry(semanticHandoffOutputPolicyRows());
  }

  /** Test-only registry that additionally supports the stored v23 view contract. */
  public static CanonicalArtifactPolicyRegistry semanticHandoffAndStoredV23Policies()
      throws Exception {
    return policyRegistry(semanticHandoffAndStoredV23PolicyRows());
  }

  public static byte[] semanticHandoffAndStoredV23PolicyRegistryBytes() throws Exception {
    return CANONICAL.encodeCanonical(policyRegistryDocument(semanticHandoffAndStoredV23PolicyRows())).copyToByteArray();
  }

  private static List<String[]> semanticHandoffAndStoredV23PolicyRows() {
    List<String[]> rows = new ArrayList<>(semanticHandoffOutputPolicyRows());
    for (String[] row : List.of(
        policyRow("REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG", "ontology-current-business-view-catalog-v2", "ontology-current-business-view-catalog", "application/json", "STANDALONE_JSON", "PATH_FREE_COMPLETE_UTF8"),
        policyRow("REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT", "ontology-current-business-view-log-v2", "ontology-current-business-view-log", "application/x-ndjson", "CANONICAL_JSONL", "METADATA_ONLY"),
        policyRow("REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP", "ontology-current-business-view-source-map-v2", "ontology-current-business-view-source-map", "application/x-ndjson", "CANONICAL_JSONL", "METADATA_ONLY"),
        policyRow("REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE", "ontology-current-business-view-coverage-v2", "ontology-current-business-view-coverage", "application/json", "STANDALONE_JSON", "PATH_FREE_COMPLETE_UTF8"),
        policyRow("REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION", "ontology-current-business-view-admission-v2", "ontology-current-business-view-admission", "application/json", "STANDALONE_JSON", "PATH_FREE_COMPLETE_UTF8"))) rows.add(row);
    return List.copyOf(rows);
  }

  /** Exact canonical bytes for the synthetic v11/v12 policy registry used by CLI config tests. */
  public static byte[] semanticHandoffOutputPolicyRegistryBytes() throws Exception {
    return CANONICAL
        .encodeCanonical(policyRegistryDocument(semanticHandoffOutputPolicyRows()))
        .copyToByteArray();
  }

  private static List<String[]> semanticHandoffOutputPolicyRows() {
    List<String[]> rows = new ArrayList<>(v10PolicyRows());
    rows.addAll(
        List.of(
            policyRow(
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
                "ontology-semantic-handoff-catalog-v1",
                "ontology-semantic-handoff-catalog",
                "application/json",
                "STANDALONE_JSON",
                "METADATA_ONLY"),
            policyRow(
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
                "ontology-semantic-handoff-log-v1",
                "ontology-semantic-handoff-log",
                "application/x-ndjson",
                "CANONICAL_JSONL",
                "METADATA_ONLY"),
            policyRow(
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
                "ontology-semantic-handoff-source-map-v1",
                "ontology-semantic-handoff-source-map",
                "application/x-ndjson",
                "CANONICAL_JSONL",
                "METADATA_ONLY"),
            policyRow(
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
                "ontology-semantic-handoff-coverage-v1",
                "ontology-semantic-handoff-coverage",
                "application/json",
                "STANDALONE_JSON",
                "PATH_FREE_COMPLETE_UTF8"),
            policyRow(
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
                "ontology-semantic-handoff-admission-v1",
                "ontology-semantic-handoff-admission",
                "application/json",
                "STANDALONE_JSON",
                "PATH_FREE_COMPLETE_UTF8"),
            policyRow(
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
                "ontology-current-business-view-catalog-v1",
                "ontology-current-business-view-catalog",
                "application/json",
                "STANDALONE_JSON",
                "PATH_FREE_COMPLETE_UTF8"),
            policyRow(
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
                "ontology-current-business-view-log-v1",
                "ontology-current-business-view-log",
                "application/x-ndjson",
                "CANONICAL_JSONL",
                "METADATA_ONLY"),
            policyRow(
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
                "ontology-current-business-view-source-map-v1",
                "ontology-current-business-view-source-map",
                "application/x-ndjson",
                "CANONICAL_JSONL",
                "METADATA_ONLY"),
            policyRow(
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
                "ontology-current-business-view-coverage-v1",
                "ontology-current-business-view-coverage",
                "application/json",
                "STANDALONE_JSON",
                "PATH_FREE_COMPLETE_UTF8"),
            policyRow(
                "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
                "ontology-current-business-view-admission-v1",
                "ontology-current-business-view-admission",
                "application/json",
                "STANDALONE_JSON",
                "PATH_FREE_COMPLETE_UTF8")));
    return List.copyOf(rows);
  }

  private static List<String[]> v10PolicyRows() {
    return List.of(
        policyRow(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG",
            CATALOG_SCHEMA,
            "ontology-protected-catalog",
            "application/json",
            "STANDALONE_JSON",
            "METADATA_ONLY"),
        policyRow(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE",
            COVERAGE_SCHEMA,
            "ontology-protected-coverage",
            "application/json",
            "STANDALONE_JSON",
            "PATH_FREE_COMPLETE_UTF8"),
        policyRow(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION",
            ADMISSION_SCHEMA,
            "ontology-protected-admission",
            "application/json",
            "STANDALONE_JSON",
            "PATH_FREE_COMPLETE_UTF8"),
        policyRow(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT",
            LOG_SCHEMA,
            "ontology-protected-log",
            "application/x-ndjson",
            "CANONICAL_JSONL",
            "METADATA_ONLY"),
        policyRow(
            "REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP",
            MAP_SCHEMA,
            "ontology-protected-source-map",
            "application/x-ndjson",
            "CANONICAL_JSONL",
            "METADATA_ONLY"));
  }

  private static String[] policyRow(
      String artifactType,
      String schemaVersion,
      String prefix,
      String mediaType,
      String envelopeKind,
      String exposure) {
    return new String[] {artifactType, schemaVersion, prefix, mediaType, envelopeKind, exposure};
  }

  private static CanonicalArtifactPolicyRegistry policyRegistry(List<String[]> rows)
      throws Exception {
    return CanonicalArtifactPolicyRegistry.load(
        ImmutableBytes.copyOf(CANONICAL.encodeCanonical(policyRegistryDocument(rows)).copyToByteArray()),
        CANONICAL);
  }

  private static ObjectNode policyRegistryDocument(List<String[]> rows) {
    ObjectNode registry =
        (ObjectNode)
            CANONICAL.parseCanonical(
                ImmutableBytes.copyOf(OntologyP09StorageFixture.businessViewV7PolicyRegistryBytes()));
    registry.remove("artifactPolicyRegistryId");
    ArrayNode policies = (ArrayNode) registry.path("policies");
    for (String[] row : rows) {
      addPolicy(policies, row[0], row[1], row[2], row[3], row[4], row[5]);
    }
    List<ObjectNode> sorted = new ArrayList<>();
    policies.forEach(value -> sorted.add((ObjectNode) value));
    sorted.sort(
        Comparator.comparing((ObjectNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    policies.removeAll();
    sorted.forEach(policies::add);
    String identity = "artifact-policy-registry:" + sha256(frame(
        "canonical-artifact-policy-registry-id-v2".getBytes(StandardCharsets.UTF_8),
        CANONICAL.encodeCanonical(registry).copyToByteArray()));
    registry.put("artifactPolicyRegistryId", identity);
    return registry;
  }

  private static void addPolicy(
      ArrayNode policies,
      String artifactType,
      String schemaVersion,
      String prefix,
      String mediaType,
      String envelopeKind,
      String exposure) {
    ObjectNode policy = policies.addObject();
    policy.put("artifactType", artifactType);
    policy.put("schemaVersion", schemaVersion);
    policy.put("artifactIdPrefix", prefix);
    policy.put("mediaType", mediaType);
    policy.put("envelopeKind", envelopeKind);
    policy.put("emptyJsonlAllowed", false);
    policy.put("publicContentExposure", exposure);
  }

  private static byte[] frame(byte[] domain, byte[] content) {
    byte[] framedDomain = ByteBuffer.allocate(Long.BYTES + domain.length)
        .order(ByteOrder.BIG_ENDIAN).putLong(domain.length).put(domain).array();
    byte[] framedContent = ByteBuffer.allocate(Long.BYTES + content.length)
        .order(ByteOrder.BIG_ENDIAN).putLong(content.length).put(content).array();
    byte[] combined = new byte[framedDomain.length + framedContent.length];
    System.arraycopy(framedDomain, 0, combined, 0, framedDomain.length);
    System.arraycopy(framedContent, 0, combined, framedDomain.length, framedContent.length);
    return combined;
  }

  private static String hash(JsonNode value) {
    return sha256(CANONICAL.encodeCanonical(value).copyToByteArray());
  }

  private static String sha256(byte[] value) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new IllegalStateException(impossible);
    }
  }
}
