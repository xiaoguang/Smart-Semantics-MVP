package org.sourceanalysis.app.adapter.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.SoftAssertions.assertSoftly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;
import org.apache.maven.model.Model;
import org.apache.maven.model.io.xpp3.MavenXpp3Reader;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sourceanalysis.app.analysis.code.EngineDescriptor;
import org.sourceanalysis.app.analysis.code.EntryCodeContext;
import org.sourceanalysis.app.analysis.code.EntrySeed;
import org.sourceanalysis.app.analysis.code.JavaCodeSession;
import org.sourceanalysis.app.analysis.code.JavaCompilationEnvironment;
import org.sourceanalysis.app.analysis.code.JavaCompilationModuleEnvironment;
import org.sourceanalysis.app.analysis.code.JavaDeclarationCatalog;
import org.sourceanalysis.app.analysis.code.JavaReadinessPreparation;
import org.sourceanalysis.app.analysis.code.SourceRange;
import org.sourceanalysis.app.analysis.code.publish.JavaCodeIndex;
import org.sourceanalysis.app.analysis.code.publish.JavaCodeIndexReader;
import org.sourceanalysis.app.analysis.discovery.ApplicationDiscoveryReference;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendEntryLinkRecord;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendHttpIndex;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendHttpIndexModulePublisher;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendRequestObservation;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendSourceFileDisposition;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendSourceUnits;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendSyntaxScan;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendSyntaxTool;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendToolIdentity;
import org.sourceanalysis.app.analysis.discovery.frontend.FrontendWrapperCall;
import org.sourceanalysis.app.analysis.discovery.frontend.NodeFrontendSyntaxTool;
import org.sourceanalysis.app.analysis.graph.ProgramGraphsReference;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextDocument;
import org.sourceanalysis.app.analysis.inventory.VerifiedSourceTextSet;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialAdapter;
import org.sourceanalysis.app.analysis.interpretation.ontology.OntologyMaterialInput;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialMarkdown;
import org.sourceanalysis.app.analysis.material.CodeReadingMaterialSet;
import org.sourceanalysis.app.analysis.material.publish.CodeReadingMaterialReader;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceContract;
import org.sourceanalysis.app.analysis.material.publish.EntryEvidenceReader;
import org.sourceanalysis.app.analysis.persistence.PersistenceMaterialIndex;
import org.sourceanalysis.app.analysis.persistence.publish.PersistenceMaterialReader;
import org.sourceanalysis.app.artifact.AnalysisRunId;
import org.sourceanalysis.app.artifact.AnalysisStepArtifactRoot;
import org.sourceanalysis.app.artifact.AnalysisStepInstallRequest;
import org.sourceanalysis.app.artifact.AnalysisStepKey;
import org.sourceanalysis.app.artifact.AnalysisStepModuleAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationAddress;
import org.sourceanalysis.app.artifact.AnalysisStepPublicationReference;
import org.sourceanalysis.app.artifact.AnalysisStepPublisherModuleProvenance;
import org.sourceanalysis.app.artifact.AnalysisStepReceiptId;
import org.sourceanalysis.app.artifact.ArtifactControls;
import org.sourceanalysis.app.artifact.ArtifactDescriptor;
import org.sourceanalysis.app.artifact.ArtifactId;
import org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference;
import org.sourceanalysis.app.artifact.ArtifactReference;
import org.sourceanalysis.app.artifact.ArtifactStoreLimits;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalAnalysisStepPayload;
import org.sourceanalysis.app.artifact.CanonicalArtifactPolicyRegistry;
import org.sourceanalysis.app.artifact.CanonicalJsonCodec;
import org.sourceanalysis.app.artifact.CanonicalMediaType;
import org.sourceanalysis.app.artifact.CanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.CanonicalModulePayload;
import org.sourceanalysis.app.artifact.FileSystemCanonicalAnalysisStepArtifactStore;
import org.sourceanalysis.app.artifact.FileSystemCanonicalModuleArtifactStore;
import org.sourceanalysis.app.artifact.ImmutableBytes;
import org.sourceanalysis.app.artifact.InstalledAnalysisStepPublication;
import org.sourceanalysis.app.artifact.InstalledModulePublication;
import org.sourceanalysis.app.artifact.ModuleArtifactRoot;
import org.sourceanalysis.app.artifact.ModuleCompletionStatus;
import org.sourceanalysis.app.artifact.ModuleInstallRequest;
import org.sourceanalysis.app.artifact.ModulePublicationReference;
import org.sourceanalysis.app.artifact.ModuleReceiptId;
import org.sourceanalysis.app.artifact.ReopenedAnalysisStepPublication;
import org.sourceanalysis.app.artifact.RunStoreBootstrap;
import org.sourceanalysis.app.artifact.RunStoreHandle;
import org.sourceanalysis.app.artifact.Sha256Digest;
import org.sourceanalysis.app.artifact.VerifiedCanonicalPayload;
import org.sourceanalysis.app.runtime.AnalysisExecutionIntent;
import org.sourceanalysis.app.runtime.AnalysisRunLifecycleState;
import org.sourceanalysis.app.runtime.AnalysisRunOutput;
import org.sourceanalysis.app.runtime.AnalysisRunReference;
import org.sourceanalysis.app.runtime.AnalysisRunRequest;
import org.sourceanalysis.app.runtime.AnalysisStepExecutionRequest;
import org.sourceanalysis.app.runtime.LocalRepositoryAnalysisAgent;
import org.sourceanalysis.app.runtime.RepositoryAnalysisRunCoordinator;
import org.sourceanalysis.app.runtime.SelectedSourceBasis;
import org.sourceanalysis.app.runtime.TechnicalContinuationStatus;
import org.sourceanalysis.app.runtime.TechnicalInspectionStatus;
import org.sourceanalysis.app.runtime.TechnicalOutputArtifactKey;
import org.sourceanalysis.app.runtime.TechnicalProblemReference;
import org.sourceanalysis.app.runtime.TechnicalRunOutput;

/** Direct CLI admission tests against real, persisted source-preparation runs. */
class TechnicalAnalysisSourceAdmissionTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final Path SOURCE_PREPARATION_POLICY_SET =
      Path.of("tools/repository-run/source-preparation-artifact-policy-set-v1.json")
          .toAbsolutePath();
  private static final Path BASE_TECHNICAL_POLICY_SET =
      Path.of("tools/repository-run/jdt-artifact-policy-set-v1.json").toAbsolutePath();

  private boolean semanticPreparedSource;
  private boolean discoveryNoticeHandoff;

  private Path selectedSourcePreparationPolicySet() {
    return semanticPreparedSource
        ? Path.of("tools/repository-run/prepared-source-with-readiness-and-exclusions-policy-set.json").toAbsolutePath()
        : SOURCE_PREPARATION_POLICY_SET;
  }

  @TempDir Path temporaryDirectory;

  @Test
  void savedButUnreadyNamedPreparationIsRejectedBeforeToolsOrTechnicalRunRegistration()
      throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("empty-source"));
    Path preparationWorkspace = Files.createDirectory(physicalRoot.resolve("preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("analysis-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isEqualTo(3);
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    String preparationRunId = preparedEnvelope.path("runId").asText();
    assertThat(preparationRunId).matches("analysis-run:[0-9a-f]{64}");
    assertThat(preparedEnvelope.path("persistenceStatus").asText()).isEqualTo("SAVED");
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("NO_ANALYZABLE_TEXT");

    CliResult reopened = execute(preparationConfig, "inspect", "--run", preparationRunId);
    assertThat(reopened.exitCode()).withFailMessage("stage=%s", reopened.stderr()).isZero();
    assertThat(reopened.stdout())
        .contains(preparationRunId, "persistenceStatus=SAVED", "NO_ANALYZABLE_TEXT");
    Map<String, String> storeBeforeTechnicalAttempt = storeSnapshot(runStore);

    Path launchMarkers = temporaryDirectory.resolve("unexpected-tool-starts.log");
    Path jdtInstallation = temporaryDirectory.resolve("jdt-installation");
    Path jdtLauncher = jdtInstallation.resolve("bin/jdtls");
    writeMarkerScript(jdtLauncher, "jdt", launchMarkers);
    Path nodeExecutable = temporaryDirectory.resolve("node");
    writeMarkerScript(nodeExecutable, "node", launchMarkers);
    Path resolverTool = temporaryDirectory.resolve("fixed-dependency-helper");
    writeMarkerScript(resolverTool, "resolver", launchMarkers);

    Path technicalPolicySet = writeTechnicalPolicySet();
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            ".",
            physicalRoot.resolve("unready-classpath.txt"),
            physicalRoot.resolve("unready-effective-pom.xml"),
            physicalRoot.resolve("unready-target-jdk"),
            jdtInstallation,
            technicalPolicySet);

    CliResult collect = execute(technicalConfig, "collect-code");
    String publicResult = collect.stdout() + collect.stderr();
    Map<String, String> storeAfterTechnicalAttempt = storeSnapshot(runStore);
    assertSoftly(
        softly -> {
          softly.assertThat(collect.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("SOURCE_PREPARATION_NOT_READY")
              .doesNotContain("TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly.assertThat(storeAfterTechnicalAttempt).isEqualTo(storeBeforeTechnicalAttempt);
        });
  }

  @Test
  void selectedReadyRunCannotBeReopenedAgainstAnotherSourceVersionsArchive() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceA = Files.createDirectory(physicalRoot.resolve("source-a"));
    Path sourceB = Files.createDirectory(physicalRoot.resolve("source-b"));
    writeReadySource(sourceA, "Alpha");
    writeReadySource(sourceB, "Beta");
    Path preparationWorkspaceA = Files.createDirectory(physicalRoot.resolve("preparations-a"));
    Path preparationWorkspaceB = Files.createDirectory(physicalRoot.resolve("preparations-b"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("analysis-store"));
    Path preparationConfigA =
        writeSourcePreparationConfig(
            "source-preparation-a.yaml", sourceA, preparationWorkspaceA, runStore);
    Path preparationConfigB =
        writeSourcePreparationConfig(
            "source-preparation-b.yaml", sourceB, preparationWorkspaceB, runStore);

    CliResult preparedA = execute(preparationConfigA, "prepare-source", "--format", "json");
    CliResult preparedB = execute(preparationConfigB, "prepare-source", "--format", "json");
    assertThat(preparedA.exitCode()).withFailMessage("stage=%s", preparedA.stderr()).isZero();
    assertThat(preparedB.exitCode()).withFailMessage("stage=%s", preparedB.stderr()).isZero();
    String runA = JSON.readTree(preparedA.stdout()).path("runId").asText();
    String runB = JSON.readTree(preparedB.stdout()).path("runId").asText();
    assertThat(runA).matches("analysis-run:[0-9a-f]{64}").isNotEqualTo(runB);
    String versionA = assertIndependentlyReopenableReadyR0(preparationConfigA, runA);
    String versionB = assertIndependentlyReopenableReadyR0(preparationConfigB, runB);
    assertThat(versionA).startsWith("snapshot:").isNotEqualTo(versionB);

    Map<String, String> storeBeforeTechnicalAttempt = storeSnapshot(runStore);
    Path launchMarkers = temporaryDirectory.resolve("wrong-archive-tool-starts.log");
    Path jdtInstallation = temporaryDirectory.resolve("wrong-archive-jdt");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path nodeExecutable = temporaryDirectory.resolve("wrong-archive-node");
    writeMarkerScript(nodeExecutable, "node", launchMarkers);
    Path resolverTool = temporaryDirectory.resolve("wrong-archive-resolver");
    writeMarkerScript(resolverTool, "resolver", launchMarkers);

    Path technicalPolicySet = writeTechnicalPolicySet();
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            runA,
            runStore,
            preparationWorkspaceB.resolve("prepared-source-archive"),
            sourceA,
            ".",
            physicalRoot.resolve("wrong-archive-classpath.txt"),
            physicalRoot.resolve("wrong-archive-effective-pom.xml"),
            physicalRoot.resolve("wrong-archive-target-jdk"),
            jdtInstallation,
            technicalPolicySet);
    CliResult collect = execute(technicalConfig, "collect-code");
    String publicResult = collect.stdout() + collect.stderr();
    Map<String, String> storeAfterTechnicalAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(collect.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("SOURCE_PREPARATION_NOT_READY")
              .doesNotContain("TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly.assertThat(storeAfterTechnicalAttempt).isEqualTo(storeBeforeTechnicalAttempt);
        });
  }

  @Test
  void analyzePersistencePreservesCodeRunAndRequiresOnlyPersistenceConfiguration()
      throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("source"));
    writeReadySource(sourceRoot, "Persistence");
    Path preparationWorkspace = Files.createDirectory(physicalRoot.resolve("preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("analysis-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("READY");
    String sourcePreparationRunId = preparedEnvelope.path("runId").asText();

    String absentCodeRunId = "analysis-run:" + "0".repeat(64);
    assertThat(absentCodeRunId).isNotEqualTo(sourcePreparationRunId);
    Path technicalConfig =
        writePersistenceOnlyTechnicalConfig(
            sourcePreparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"));
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);

    CliResult result =
        execute(technicalConfig, "analyze-persistence", "--code-run", absentCodeRunId);
    String publicResult = result.stdout() + result.stderr();
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("TECHNICAL_UPSTREAM_NOT_READY")
              .doesNotContain(
                  "TECHNICAL_CONFIGURATION_INVALID", "TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
        });
  }

  @Test
  void finishedSourcePreparationRunIsRejectedAsPersistenceUpstreamBeforeRunMutation()
      throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("persistence-upstream-source"));
    writeReadySource(sourceRoot, "WrongPersistenceUpstream");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("persistence-upstream-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("persistence-upstream-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "persistence-upstream-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String sourcePreparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, sourcePreparationRunId);

    Path technicalConfig =
        writePersistenceOnlyTechnicalConfig(
            sourcePreparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"));
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);

    CliResult result =
        execute(technicalConfig, "analyze-persistence", "--code-run", sourcePreparationRunId);
    String publicResult = result.stdout() + result.stderr();
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("TECHNICAL_UPSTREAM_NOT_READY")
              .doesNotContain(
                  "TECHNICAL_CONFIGURATION_INVALID", "TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
        });
  }

  @Test
  void finishedCollectRunWithoutInstalledPublicationsIsRejectedAsPersistenceUpstream()
      throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("uninstalled-r1-source"));
    writeReadySource(sourceRoot, "UninstalledR1");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("uninstalled-r1-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("uninstalled-r1-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "uninstalled-r1-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String sourcePreparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertThat(JSON.readTree(prepared.stdout()).path("readiness").asText()).isEqualTo("READY");
    assertIndependentlyReopenableReadyR0(preparationConfig, sourcePreparationRunId);

    AnalysisRunId sourcePreparationId = AnalysisRunId.parse(sourcePreparationRunId);
    AnalysisRunId collectRunId;
    AnalysisStepPublicationReference step02;
    AnalysisStepPublicationReference step03;
    ModulePublicationReference readiness;
    ModulePublicationReference frontend;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunOutput sourceOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, sourcePreparationId).orElseThrow();
      assertThat(sourceOutput.selectedSourceBasis()).isNotNull();
      AnalysisStepPublicationReference sourceStep01 = sourceOutput.sourcePreparationCheckpoint();
      assertThat(sourceStep01).isNotNull();
      AnalysisRunRequest collectRequest =
          AnalysisRunRequest.technical(
              sourceOutput.selectedSourceBasis(),
              new AnalysisRunRequest.TechnicalAnalysisInputs(
                  AnalysisRunRequest.TechnicalOperation.COLLECT_CODE,
                  technicalReference("technical-profile", 'a'),
                  technicalReference("resource-budget", 'b'),
                  technicalReference("schema-bundle", 'c'),
                  technicalReference("toolchain", 'd'),
                  technicalReference("artifact-policy-registry", 'e'),
                  sourceStep01));
      AnalysisRunReference queued = RunStoreBootstrap.queueAnalysisRun(store, collectRequest);
      collectRunId = queued.runId();
      RunStoreBootstrap.transitionAnalysisRun(
          store, collectRunId, AnalysisRunLifecycleState.QUEUED, AnalysisRunLifecycleState.RUNNING);

      readiness = modulePublication(collectRunId, 5, "java-analysis-readiness", '1');
      frontend = modulePublication(collectRunId, 6, "frontend-http-discovery", '2');
      step02 = analysisStepPublication(collectRunId, AnalysisStepKey.APPLICATION_DISCOVERY, '3');
      step03 = analysisStepPublication(collectRunId, AnalysisStepKey.PROGRAM_GRAPHS, '4');
      AnalysisRunOutput collectOutput =
          AnalysisRunOutput.technical(
              new TechnicalRunOutput(
                  AnalysisRunRequest.TechnicalOperation.COLLECT_CODE,
                  collectRunId,
                  sourceOutput.selectedSourceBasis(),
                  sourceStep01,
                  TechnicalInspectionStatus.CHECKS_COMPLETE,
                  TechnicalContinuationStatus.READY,
                  readiness,
                  frontend,
                  step02,
                  step03,
                  null,
                  null,
                  List.of()));
      RunStoreBootstrap.recordAnalysisRunOutput(store, collectRunId, collectOutput);
      RunStoreBootstrap.transitionAnalysisRun(
          store,
          collectRunId,
          AnalysisRunLifecycleState.RUNNING,
          AnalysisRunLifecycleState.FINISHED);

      assertThat(RunStoreBootstrap.reopenAnalysisRun(store, collectRunId).lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FINISHED);
      AnalysisRunOutput reopenedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, collectRunId).orElseThrow();
      assertThat(reopenedOutput.technicalOutput()).isEqualTo(collectOutput.technicalOutput());

      CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(BASE_TECHNICAL_POLICY_SET, canonicalJson);
      ArtifactStoreLimits limits = new ArtifactStoreLimits(8, 1_000_000, 2_000_000, 64);
      CanonicalAnalysisStepArtifactStore stepStore =
          new FileSystemCanonicalAnalysisStepArtifactStore(store, canonicalJson, policies, limits);
      CanonicalModuleArtifactStore moduleStore =
          new FileSystemCanonicalModuleArtifactStore(store, canonicalJson, policies, limits);
      assertThatThrownBy(() -> stepStore.reopen(step02)).isInstanceOf(RuntimeException.class);
      assertThatThrownBy(() -> stepStore.reopen(step03)).isInstanceOf(RuntimeException.class);
      assertThatThrownBy(() -> moduleStore.reopen(readiness)).isInstanceOf(RuntimeException.class);
      assertThatThrownBy(() -> moduleStore.reopen(frontend)).isInstanceOf(RuntimeException.class);
    }

    Path technicalConfig =
        writePersistenceOnlyTechnicalConfig(
            sourcePreparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"));
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);
    CliResult result =
        execute(technicalConfig, "analyze-persistence", "--code-run", collectRunId.value());
    String publicResult = result.stdout() + result.stderr();
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("TECHNICAL_UPSTREAM_NOT_READY")
              .doesNotContain(
                  "TECHNICAL_CONFIGURATION_INVALID", "TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
        });
  }

  @Test
  void finishedCollectRunWithInstalledPublicationsPassesPersistenceUpstreamAdmission()
      throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("installed-r1-source"));
    writeReadySource(sourceRoot, "InstalledR1");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("installed-r1-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("installed-r1-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "installed-r1-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String sourcePreparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertThat(JSON.readTree(prepared.stdout()).path("readiness").asText()).isEqualTo("READY");
    assertIndependentlyReopenableReadyR0(preparationConfig, sourcePreparationRunId);

    Path technicalPolicySet = writeTechnicalPolicySet();
    AnalysisRunId collectRunId;
    AnalysisRunRequest.TechnicalOperation collectOperation =
        AnalysisRunRequest.TechnicalOperation.COLLECT_CODE;
    AnalysisStepPublicationReference step02Reference;
    AnalysisStepPublicationReference step03Reference;
    ModulePublicationReference readinessReference;
    ModulePublicationReference frontendReference;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunId sourceRunId = AnalysisRunId.parse(sourcePreparationRunId);
      AnalysisRunOutput sourceOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, sourceRunId).orElseThrow();
      AnalysisStepPublicationReference sourceStep01 = sourceOutput.sourcePreparationCheckpoint();
      assertThat(sourceStep01).isNotNull();

      CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, canonicalJson);
      ArtifactControls controls = canonicalControls(policies);
      ArtifactStoreLimits limits =
          new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096);
      CanonicalAnalysisStepArtifactStore steps =
          new FileSystemCanonicalAnalysisStepArtifactStore(store, canonicalJson, policies, limits);
      CanonicalModuleArtifactStore modules =
          new FileSystemCanonicalModuleArtifactStore(store, canonicalJson, policies, limits);

      AnalysisRunRequest collectRequest =
          AnalysisRunRequest.technical(
              sourceOutput.selectedSourceBasis(),
              new AnalysisRunRequest.TechnicalAnalysisInputs(
                  collectOperation,
                  technicalReference("technical-profile", 'a'),
                  technicalReference("resource-budget", 'b'),
                  technicalReference("schema-bundle", 'c'),
                  technicalReference("toolchain", 'd'),
                  new ArtifactReference(
                      policies.reference().artifactId(), policies.reference().sha256()),
                  sourceStep01));
      AnalysisRunReference queued = RunStoreBootstrap.queueAnalysisRun(store, collectRequest);
      collectRunId = queued.runId();
      RunStoreBootstrap.transitionAnalysisRun(
          store, collectRunId, AnalysisRunLifecycleState.QUEUED, AnalysisRunLifecycleState.RUNNING);

      List<CanonicalModulePayload> applicationPayloads =
          List.of(
              standalonePayload(
                  canonicalJson,
                  "application-profile.json",
                  "APPLICATION_DISCOVERY_APPLICATION_PROFILE",
                  "application-discovery-application-profile-v2",
                  "application-discovery-application-profile",
                  "{\"fixture\":\"profile\"}"),
              standalonePayload(
                  canonicalJson,
                  "capability-report.json",
                  "APPLICATION_DISCOVERY_CAPABILITY_REPORT",
                  "application-discovery-capability-report-v2",
                  "application-discovery-capability-report",
                  "{\"fixture\":\"capabilities\"}"),
              jsonlPayload(
                  "entry-points.jsonl",
                  "APPLICATION_DISCOVERY_ENTRY_POINTS",
                  "application-discovery-entry-points-v3",
                  "application-discovery-entry-points",
                  "{\"fixture\":\"entry-point\"}\n"),
              jsonlPayload(
                  "mapper-catalog.jsonl",
                  "APPLICATION_DISCOVERY_MAPPER_CATALOG",
                  "application-discovery-mapper-catalog-v2",
                  "application-discovery-mapper-catalog",
                  "{\"fixture\":\"mapper\"}\n"));
      InstalledModulePublication applicationPublisher =
          installPublisherModule(
              modules,
              collectRunId,
              AnalysisStepKey.APPLICATION_DISCOVERY,
              4,
              "publish",
              controls,
              applicationPayloads);
      InstalledAnalysisStepPublication applicationStep =
          installStep(
              steps,
              collectRunId,
              AnalysisStepKey.APPLICATION_DISCOVERY,
              applicationPublisher,
              applicationPayloads,
              List.of(sourceStep01),
              controls);
      step02Reference = applicationStep.reference();

      List<CanonicalModulePayload> readinessPayloads =
          List.of(
              standalonePayload(
                  canonicalJson,
                  "java-analysis-readiness.json",
                  "APPLICATION_DISCOVERY_JAVA_ANALYSIS_READINESS",
                  "java-analysis-readiness-v1",
                  "java-analysis-readiness",
                  "{\"readiness\":\"READY\"}"),
              standalonePayload(
                  canonicalJson,
                  "java-compilation-environment.json",
                  "APPLICATION_DISCOVERY_JAVA_COMPILATION_ENVIRONMENT",
                  "java-compilation-environment-v1",
                  "java-compilation-environment",
                  "{\"targetJdkVersion\":\"17\"}"));
      readinessReference =
          installPublisherModule(
                  modules,
                  collectRunId,
                  AnalysisStepKey.APPLICATION_DISCOVERY,
                  5,
                  "java-analysis-readiness",
                  controls,
                  readinessPayloads)
              .reference();

      CanonicalModulePayload frontendPayload =
          jsonlPayload(
              "frontend-http-index.jsonl",
              "APPLICATION_DISCOVERY_FRONTEND_HTTP_INDEX",
              "frontend-http-index-v1",
              "frontend-http-index",
              "{\"route\":\"/fixture\"}\n");
      frontendReference =
          installPublisherModule(
                  modules,
                  collectRunId,
                  AnalysisStepKey.APPLICATION_DISCOVERY,
                  6,
                  "frontend-http-discovery",
                  controls,
                  List.of(frontendPayload))
              .reference();

      CanonicalModulePayload codeIndexPayload =
          jsonlPayload(
              "java-code-index.jsonl",
              "PROGRAM_GRAPHS_JAVA_CODE_INDEX",
              "java-code-index-v2",
              "java-code-index",
              "{\"fixture\":\"java-code-index\"}\n");
      InstalledModulePublication graphPublisher =
          installPublisherModule(
              modules,
              collectRunId,
              AnalysisStepKey.PROGRAM_GRAPHS,
              7,
              "java-code-index",
              controls,
              List.of(codeIndexPayload));
      InstalledAnalysisStepPublication graphStep =
          installStep(
              steps,
              collectRunId,
              AnalysisStepKey.PROGRAM_GRAPHS,
              graphPublisher,
              List.of(codeIndexPayload),
              List.of(sourceStep01, step02Reference),
              controls);
      step03Reference = graphStep.reference();

      assertThat(steps.reopen(step02Reference).semanticPayloads()).hasSize(4);
      assertThat(steps.reopen(step03Reference).semanticPayloads())
          .extracting(payload -> payload.descriptor().fileName())
          .containsExactly("java-code-index.jsonl");
      assertThat(modules.reopen(readinessReference).payloads()).hasSize(2);
      assertThat(modules.reopen(frontendReference).payloads()).hasSize(1);

      AnalysisRunOutput collectOutput =
          AnalysisRunOutput.technical(
              new TechnicalRunOutput(
                  collectOperation,
                  collectRunId,
                  sourceOutput.selectedSourceBasis(),
                  sourceStep01,
                  TechnicalInspectionStatus.CHECKS_COMPLETE,
                  TechnicalContinuationStatus.READY,
                  readinessReference,
                  frontendReference,
                  step02Reference,
                  step03Reference,
                  null,
                  null,
                  List.of()));
      RunStoreBootstrap.recordAnalysisRunOutput(store, collectRunId, collectOutput);
      RunStoreBootstrap.transitionAnalysisRun(
          store,
          collectRunId,
          AnalysisRunLifecycleState.RUNNING,
          AnalysisRunLifecycleState.FINISHED);
      assertThat(RunStoreBootstrap.reopenAnalysisRunOutput(store, collectRunId).orElseThrow())
          .isEqualTo(collectOutput);
    }

    Path technicalConfig =
        writePersistenceOnlyTechnicalConfig(
            sourcePreparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            technicalPolicySet);
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);
    CliResult result =
        execute(technicalConfig, "analyze-persistence", "--code-run", collectRunId.value());
    String publicResult = result.stdout() + result.stderr();
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);
    List<String> newlyRegisteredRunIds =
        newlyRegisteredAnalysisRunIds(storeBeforeAttempt, storeAfterAttempt);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("TECHNICAL_CONFIGURATION_INVALID")
              .doesNotContain("TECHNICAL_UPSTREAM_NOT_READY", "TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(storeAfterAttempt).isNotEqualTo(storeBeforeAttempt);
          softly.assertThat(newlyRegisteredRunIds).hasSize(1);
          if (newlyRegisteredRunIds.size() == 1) {
            try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
              softly
                  .assertThat(
                      RunStoreBootstrap.reopenAnalysisRun(
                              store, AnalysisRunId.parse(newlyRegisteredRunIds.get(0)))
                          .lifecycleState())
                  .isEqualTo(AnalysisRunLifecycleState.FAILED);
            }
          }
        });
  }

  @Test
  void classpathOnlyExternalCompilationInputSavesBlockedR1BeforeFailingRun() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("blocked-plugin-source"));
    Path pluginMarker = physicalRoot.resolve("plugin-execution-ran.marker");
    writeSourceWithUnsupportedPrecompilePlugin(sourceRoot, "BlockedPlugin", pluginMarker);
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("blocked-plugin-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("blocked-plugin-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "blocked-plugin-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("READY");
    String sourcePreparationRunId = preparedEnvelope.path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, sourcePreparationRunId);

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, sourcePreparationRunId));
    JsonNode module =
        JSON.readTree(compilationInput.compilationInput().toFile()).path("modules").path(0);
    Path effectivePomFile = Path.of(module.path("effectivePomFile").asText());
    Files.writeString(effectivePomFile, "<project><broken></project>\n", StandardCharsets.UTF_8);

    Path technicalPolicySet = writeTechnicalPolicySet();
    Path launchMarkers = physicalRoot.resolve("blocked-plugin-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("blocked-plugin-jdt-installation");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            sourcePreparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            module.path("modulePath").asText(),
            Path.of(module.path("classpathFile").asText()),
            effectivePomFile,
            Path.of(module.path("targetJdkHome").asText()),
            jdtInstallation,
            technicalPolicySet);

    CliResult result = execute(technicalConfig, "collect-code", "--format", "json");
    SoftAssertions softly = new SoftAssertions();
    softly.assertThat(result.exitCode()).as("a saved admission block uses exit 3").isEqualTo(3);
    softly.assertThat(result.stderr()).isEmpty();
    softly.assertThat(Files.exists(pluginMarker)).as("customer plugin code is never run").isFalse();
    softly
        .assertThat(Files.exists(launchMarkers))
        .as("no JDT or resolver tool is launched")
        .isFalse();

    JsonNode publicResult = null;
    try {
      if (!result.stdout().isBlank()) {
        publicResult = JSON.readTree(result.stdout());
      }
    } catch (IOException malformedResult) {
      // Keep a malformed/missing public result as a test assertion failure, not a fixture error.
    }
    softly
        .assertThat(publicResult)
        .as("collect-code returns its saved technical result as JSON")
        .isNotNull();
    if (publicResult == null || !publicResult.isObject()) {
      softly.assertAll();
      return;
    }

    String runId = publicResult.path("runId").asText();
    softly
        .assertThat(publicResult.path("schemaVersion").asText())
        .isEqualTo("source-analysis-command-result-v1");
    softly.assertThat(runId).matches("analysis-run:[0-9a-f]{64}");
    softly.assertThat(publicResult.path("operation").asText()).isEqualTo("collect-code");
    softly.assertThat(publicResult.path("stage").asText()).isEqualTo("COLLECT_CODE");
    softly.assertThat(publicResult.path("lifecycleState").asText()).isEqualTo("FAILED");
    softly
        .assertThat(publicResult.path("technical").path("inspectionStatus").asText())
        .isEqualTo("CHECKS_COMPLETE");
    softly
        .assertThat(publicResult.path("technical").path("continuationStatus").asText())
        .isEqualTo("BLOCKED");
    softly.assertThat(publicResult.hasNonNull("semanticReview")).isFalse();
    softly.assertThat(publicResult.hasNonNull("admission")).isFalse();
    softly.assertThat(publicResult.hasNonNull("contract")).isFalse();
    List<String> availableOutputs = new ArrayList<>();
    publicResult
        .path("outputs")
        .path("availableOutputGroups")
        .forEach(value -> availableOutputs.add(value.asText()));
    softly
        .assertThat(availableOutputs)
        .contains("JAVA_ANALYSIS_READINESS")
        .doesNotContain("APPLICATION_DISCOVERY", "JAVA_CODE_INDEX");
    softly
        .assertThat(publicResult.path("technical").path("problems").toString())
        .contains("JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED");

    if (!runId.matches("analysis-run:[0-9a-f]{64}")) {
      softly.assertAll();
      return;
    }

    AnalysisRunId technicalRunId = AnalysisRunId.parse(runId);
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunReference technicalRun =
          RunStoreBootstrap.reopenAnalysisRun(store, technicalRunId);
      softly.assertThat(technicalRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FAILED);

      AnalysisRunRequest technicalRequest =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, technicalRunId).request();
      softly
          .assertThat(technicalRequest.requestKind())
          .isEqualTo(AnalysisRunRequest.RequestKind.TECHNICAL_ANALYSIS);
      softly
          .assertThat(technicalRequest.technicalAnalysisInputs().operation())
          .isEqualTo(AnalysisRunRequest.TechnicalOperation.COLLECT_CODE);
      softly
          .assertThat(technicalRequest.selectedSourceBasis().snapshotId().value())
          .isEqualTo(sourceVersion);

      AnalysisRunOutput savedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, technicalRunId).orElse(null);
      softly
          .assertThat(savedOutput)
          .as("R1 output is recorded before FAILED transition")
          .isNotNull();
      if (savedOutput != null && savedOutput.technicalOutput() != null) {
        TechnicalRunOutput technicalOutput = savedOutput.technicalOutput();
        softly
            .assertThat(technicalOutput.operation())
            .isEqualTo(AnalysisRunRequest.TechnicalOperation.COLLECT_CODE);
        softly.assertThat(technicalOutput.outputRunId()).isEqualTo(technicalRunId);
        softly
            .assertThat(technicalOutput.continuationStatus())
            .isEqualTo(TechnicalContinuationStatus.BLOCKED);
        softly.assertThat(technicalOutput.readinessReport()).isNotNull();
        softly.assertThat(technicalOutput.applicationDiscovery()).isNull();
        softly.assertThat(technicalOutput.navigation()).isNull();
        softly
            .assertThat(technicalOutput.problems())
            .extracting(TechnicalProblemReference::code)
            .contains("JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED");

        CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
        CanonicalArtifactPolicyRegistry policies =
            SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, canonicalJson);
        CanonicalModuleArtifactStore modules =
            new FileSystemCanonicalModuleArtifactStore(
                store,
                canonicalJson,
                policies,
                new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096));
        try {
          List<org.sourceanalysis.app.artifact.VerifiedCanonicalPayload> readinessPayloads =
              modules.reopen(technicalOutput.readinessReport()).payloads();
          softly
              .assertThat(
                  readinessPayloads.stream()
                      .map(payload -> payload.descriptor().fileName())
                      .toList())
              .contains("java-compilation-environment.json", "java-analysis-readiness.json");
          String readinessJson =
              readinessPayloads.stream()
                  .filter(
                      payload ->
                          payload.descriptor().fileName().equals("java-analysis-readiness.json"))
                  .findFirst()
                  .map(
                      payload ->
                          new String(
                              payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8))
                  .orElse("");
          softly.assertThat(readinessJson).contains("\"readiness\":\"BLOCKED\"");
          softly
              .assertThat(readinessJson)
              .contains("JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED");
        } catch (RuntimeException missingCanonicalReadiness) {
          softly.fail("module5 readiness must fresh-reopen from its canonical receipt");
        }
      }
    }
    softly.assertAll();
  }

  @Test
  void collectCodeConfigurationForwardsExternalCompilationTargetIntoReadiness() throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("target-platform-source"));
    writeReadySource(sourceRoot, "TargetPlatform");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>target-platform-source</artifactId>
          <version>1.0</version>
          <packaging>jar</packaging>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("target-platform-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("target-platform-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "target-platform-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("READY");
    String preparationRunId = preparedEnvelope.path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    Path targetJdkHome = writeFixtureJava8Home(physicalRoot.resolve("target-platform-jdk8"));
    Path technicalPolicySet = writeTechnicalPolicySet();
    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    JsonNode module =
        JSON.readTree(compilationInput.compilationInput().toFile()).path("modules").path(0);
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            module.path("modulePath").asText(),
            Path.of(module.path("classpathFile").asText()),
            Path.of(module.path("effectivePomFile").asText()),
            targetJdkHome,
            physicalRoot.resolve("target-platform-jdt"),
            technicalPolicySet);

    JavaReadinessPreparation.V2Request readinessRequest =
        v2ReadinessRequestFromConfiguredRuntime(technicalConfig);
    JavaReadinessPreparation.Result readinessProbe =
        new JavaReadinessPreparation().prepare(readinessRequest);
    List<String> readinessProbeCodes =
        readinessProbe.problems().stream().map(JavaReadinessPreparation.Problem::code).toList();

    assertSoftly(
        softly -> {
          softly
              .assertThat(readinessRequest.compilationInput().projectDirectory())
              .isEqualTo(sourceRoot.toAbsolutePath().normalize());
          softly
              .assertThat(readinessProbe.status())
              .isEqualTo(JavaReadinessPreparation.Status.BLOCKED);
          softly
              .assertThat(readinessProbeCodes)
              .contains("JAVA_COMPILATION_TARGET_UNRESOLVED")
              .doesNotContain("JAVA_TARGET_PLATFORM_INVALID");
          readinessProbe
              .problems()
              .forEach(
                  problem ->
                      softly.assertThat(problem.detail()).doesNotContain(physicalRoot.toString()));
        });
  }

  @Test
  void collectCodePersistsExternalInputReadinessProblems() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("canonical-gaps-source"));
    writeReadySource(sourceRoot, "CanonicalGaps");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("canonical-gaps-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("canonical-gaps-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "canonical-gaps-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("READY");
    String preparationRunId = preparedEnvelope.path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    Path technicalPolicySet = writeTechnicalPolicySet();
    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    ObjectNode input =
        (ObjectNode) JSON.readTree(Files.readAllBytes(compilationInput.compilationInput()));
    Path unavailableTargetHome = physicalRoot.resolve("canonical-gaps-absent-jdk");
    ((ObjectNode) input.path("modules").get(0))
        .put("targetJdkHome", unavailableTargetHome.toAbsolutePath().toString());
    JSON.writeValue(compilationInput.compilationInput().toFile(), input);
    Path launchMarkers = physicalRoot.resolve("canonical-gaps-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("canonical-gaps-jdt-installation");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            jdtInstallation,
            technicalPolicySet);

    CliResult collected = execute(technicalConfig, "collect-code");
    assertThat(collected.exitCode()).withFailMessage("stderr=%s", collected.stderr()).isEqualTo(3);
    assertThat(collected.stderr()).isEmpty();
    JsonNode envelope = JSON.readTree(collected.stdout());
    String runId = envelope.path("runId").asText();
    assertThat(runId).matches("analysis-run:[0-9a-f]{64}");
    assertThat(envelope.path("continuationStatus").asText()).isEqualTo("BLOCKED");
    assertThat(Files.exists(launchMarkers)).isFalse();

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunId analysisRunId = AnalysisRunId.parse(runId);
      assertThat(RunStoreBootstrap.reopenAnalysisRun(store, analysisRunId).lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput savedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, analysisRunId).orElseThrow();
      TechnicalRunOutput technicalOutput = savedOutput.technicalOutput();
      assertThat(technicalOutput).isNotNull();
      assertThat(technicalOutput.readinessReport()).isNotNull();

      CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, canonicalJson);
      CanonicalModuleArtifactStore modules =
          new FileSystemCanonicalModuleArtifactStore(
              store,
              canonicalJson,
              policies,
              new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096));
      var readinessPublication = modules.reopen(technicalOutput.readinessReport());
      assertThat(readinessPublication.receipt().gapRefs())
          .containsExactly("JAVA_TARGET_PLATFORM_INVALID")
          .doesNotHaveDuplicates();

      String readinessJson =
          readinessPublication.payloads().stream()
              .filter(
                  payload -> payload.descriptor().fileName().equals("java-analysis-readiness.json"))
              .findFirst()
              .map(
                  payload ->
                      new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8))
              .orElseThrow();
      JsonNode report = JSON.readTree(readinessJson);
      assertThat(report.path("readiness").asText()).isEqualTo("BLOCKED");
      assertThat(report.path("problems").size()).isEqualTo(1);
      assertThat(report.path("problems").findValuesAsText("code"))
          .containsExactly("JAVA_TARGET_PLATFORM_INVALID");
      String reportText = report.toString();
      assertThat(reportText).contains("module .", "target JDK");
      assertThat(reportText).doesNotContain(physicalRoot.toString());
    }
  }

  @Test
  void collectCodePersistsUnavailableTargetJdkAsBlockedReadinessReport() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("unavailable-target-source"));
    writeReadySource(sourceRoot, "UnavailableTarget");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("unavailable-target-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("unavailable-target-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "unavailable-target-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("READY");
    String preparationRunId = preparedEnvelope.path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    Path technicalPolicySet = writeTechnicalPolicySet();
    Path unavailableTargetHome = physicalRoot.resolve("absent-target-jdk-home").toAbsolutePath();
    assertThat(unavailableTargetHome).doesNotExist();
    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    ObjectNode input =
        (ObjectNode) JSON.readTree(Files.readAllBytes(compilationInput.compilationInput()));
    ((ObjectNode) input.path("modules").get(0))
        .put("targetJdkHome", unavailableTargetHome.toString());
    JSON.writeValue(compilationInput.compilationInput().toFile(), input);
    Path launchMarkers = physicalRoot.resolve("unavailable-target-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("target-platform-jdt");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            jdtInstallation,
            technicalPolicySet);

    CliResult collected = execute(technicalConfig, "collect-code");
    JsonNode envelope = null;
    try {
      if (!collected.stdout().isBlank()) {
        envelope = JSON.readTree(collected.stdout());
      }
    } catch (IOException malformedResult) {
      // Preserve malformed/missing public output as a behavioral assertion failure.
    }
    SoftAssertions softly = new SoftAssertions();
    softly.assertThat(collected.exitCode()).as("a saved readiness block uses exit 3").isEqualTo(3);
    softly.assertThat(collected.stderr()).isEmpty();
    softly.assertThat(envelope).isNotNull();
    softly.assertThat(Files.exists(launchMarkers)).isFalse();
    if (envelope == null) {
      softly.assertAll();
      return;
    }

    String runId = envelope.path("runId").asText();
    softly.assertThat(runId).matches("analysis-run:[0-9a-f]{64}");
    softly.assertThat(envelope.path("continuationStatus").asText()).isEqualTo("BLOCKED");
    if (!runId.matches("analysis-run:[0-9a-f]{64}")) {
      softly.assertAll();
      return;
    }

    AnalysisRunId analysisRunId = AnalysisRunId.parse(runId);
    CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    CanonicalArtifactPolicyRegistry policies =
        SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, canonicalJson);
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      softly
          .assertThat(RunStoreBootstrap.reopenAnalysisRun(store, analysisRunId).lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, analysisRunId).orElse(null);
      softly.assertThat(output).isNotNull();
      if (output != null && output.technicalOutput() != null) {
        ModulePublicationReference readinessReference = output.technicalOutput().readinessReport();
        softly.assertThat(readinessReference).isNotNull();
        if (readinessReference != null) {
          CanonicalModuleArtifactStore modules =
              new FileSystemCanonicalModuleArtifactStore(
                  store,
                  canonicalJson,
                  policies,
                  new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096));
          var publication = modules.reopen(readinessReference);
          String readinessJson =
              publication.payloads().stream()
                  .filter(
                      payload ->
                          payload.descriptor().fileName().equals("java-analysis-readiness.json"))
                  .findFirst()
                  .map(
                      payload ->
                          new String(
                              payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8))
                  .orElse("");
          JsonNode report = JSON.readTree(readinessJson);
          softly.assertThat(report.path("readiness").asText()).isEqualTo("BLOCKED");
          softly
              .assertThat(report.path("problems").findValuesAsText("code"))
              .contains("JAVA_TARGET_PLATFORM_INVALID");
          softly.assertThat(report.toString()).doesNotContain(unavailableTargetHome.toString());

          Map<String, String> storeBeforeInspect = storeSnapshot(runStore);
          CliResult inspected = execute(technicalConfig, "inspect", "--run", runId);
          CliResult artifact =
              execute(
                  technicalConfig,
                  "artifact",
                  "--run",
                  runId,
                  "--key",
                  "JAVA_ANALYSIS_READINESS",
                  "--max-bytes",
                  "65536");
          softly.assertThat(inspected.exitCode()).isZero();
          softly.assertThat(inspected.stdout()).contains(runId, "FAILED", "BLOCKED");
          softly.assertThat(artifact.exitCode()).isZero();
          softly.assertThat(artifact.stderr()).isEmpty();
          softly.assertThat(artifact.stdout()).contains("JAVA_TARGET_PLATFORM_INVALID");
          softly.assertThat(artifact.stdout()).doesNotContain(unavailableTargetHome.toString());
          softly.assertThat(storeSnapshot(runStore)).isEqualTo(storeBeforeInspect);
        }
      }
    }
    softly.assertAll();
  }

  @Test
  void v2CollectCodePersistsBlockedR1WhenConfiguredEffectivePomIsMissing() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path projectDirectory = Files.createDirectory(physicalRoot.resolve("v2-missing-pom-source"));
    writeReadySource(projectDirectory, "V2MissingEffectivePom");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("v2-missing-pom-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("v2-missing-pom-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "v2-missing-pom-source-preparation.yaml",
            projectDirectory,
            preparationWorkspace,
            runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("READY");
    String preparationRunId = preparedEnvelope.path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    Path dependencyJar = physicalRoot.resolve("v2-dependency.jar");
    writeFixtureJar(dependencyJar, (byte) 1);
    Path classpathFile = physicalRoot.resolve("v2.classpath");
    Files.writeString(
        classpathFile,
        dependencyJar.toAbsolutePath().normalize().toString(),
        StandardCharsets.UTF_8);
    Path targetJavaHome = writeFixtureJava8Home(physicalRoot.resolve("v2-target-jdk"));
    Path missingEffectivePom = physicalRoot.resolve("missing-effective-pom.xml");
    assertThat(missingEffectivePom).doesNotExist();

    Path technicalPolicySet = writeTechnicalPolicySet();
    Path launchMarkers = physicalRoot.resolve("v2-missing-pom-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("v2-missing-pom-jdt-installation");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            projectDirectory,
            ".",
            classpathFile,
            missingEffectivePom,
            targetJavaHome,
            jdtInstallation,
            technicalPolicySet);

    CliResult collected = execute(technicalConfig, "collect-code");

    assertThat(collected.exitCode()).withFailMessage("stderr=%s", collected.stderr()).isEqualTo(3);
    assertThat(collected.stderr()).isEmpty();
    JsonNode envelope = JSON.readTree(collected.stdout());
    String runId = envelope.path("runId").asText();
    assertThat(runId).matches("analysis-run:[0-9a-f]{64}");
    assertThat(envelope.path("continuationStatus").asText()).isEqualTo("BLOCKED");
    assertThat(envelope.path("availableOutputs").toString()).contains("JAVA_ANALYSIS_READINESS");
    assertThat(envelope.path("problems").findValuesAsText("code"))
        .contains("JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED");
    assertThat(Files.exists(launchMarkers)).isFalse();

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunId analysisRunId = AnalysisRunId.parse(runId);
      assertThat(RunStoreBootstrap.reopenAnalysisRun(store, analysisRunId).lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput savedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, analysisRunId).orElseThrow();
      assertThat(savedOutput.technicalOutput()).isNotNull();
      assertThat(savedOutput.technicalOutput().continuationStatus())
          .isEqualTo(TechnicalContinuationStatus.BLOCKED);
      assertThat(savedOutput.technicalOutput().readinessReport()).isNotNull();
      assertThat(savedOutput.technicalOutput().applicationDiscovery()).isNull();
      assertThat(savedOutput.technicalOutput().navigation()).isNull();
    }

    CliResult inspected = execute(technicalConfig, "inspect", "--run", runId);
    CliResult artifact =
        execute(
            technicalConfig,
            "artifact",
            "--run",
            runId,
            "--key",
            "JAVA_ANALYSIS_READINESS",
            "--max-bytes",
            "65536");
    assertThat(inspected.exitCode()).isZero();
    assertThat(inspected.stdout()).contains(runId, "FAILED", "BLOCKED", "JAVA_ANALYSIS_READINESS");
    assertThat(artifact.exitCode()).isZero();
    assertThat(artifact.stderr()).isEmpty();
    assertThat(artifact.stdout())
        .contains("JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED", "effective POM");
  }

  @Test
  void v1CollectCodeIsRejectedWhileHistoricalR1InspectAndArtifactRemainReadable() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("v1-history-source"));
    writeReadySource(sourceRoot, "V1History");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("v1-history-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("v1-history-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "v1-history-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    Path dependencyJar = physicalRoot.resolve("v1-history-dependency.jar");
    writeFixtureJar(dependencyJar, (byte) 1);
    Path classpathFile = physicalRoot.resolve("v1-history.classpath");
    Files.writeString(
        classpathFile,
        dependencyJar.toAbsolutePath().normalize().toString(),
        StandardCharsets.UTF_8);
    Path targetJavaHome = writeFixtureJava8Home(physicalRoot.resolve("v1-history-target-jdk"));
    Path missingEffectivePom = physicalRoot.resolve("v1-history-missing-effective-pom.xml");
    Path technicalPolicySet = writeTechnicalPolicySet();
    Path jdtInstallation = physicalRoot.resolve("v1-history-jdt");
    writeMarkerScript(
        jdtInstallation.resolve("bin/jdtls"),
        "jdt",
        physicalRoot.resolve("v1-history-tool-starts.log"));
    Path v2Config =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            ".",
            classpathFile,
            missingEffectivePom,
            targetJavaHome,
            jdtInstallation,
            technicalPolicySet);

    CliResult blocked = execute(v2Config, "collect-code");
    assertThat(blocked.exitCode()).isEqualTo(3);
    JsonNode blockedEnvelope = JSON.readTree(blocked.stdout());
    String historicalRunId = blockedEnvelope.path("runId").asText();
    assertThat(historicalRunId).matches("analysis-run:[0-9a-f]{64}");
    assertThat(blockedEnvelope.path("continuationStatus").asText()).isEqualTo("BLOCKED");

    Path v1Config =
        writeExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            writeDeferredCompilationInput("v1-history-deferred-input.json"),
            jdtInstallation,
            technicalPolicySet);
    CliResult inspected = execute(v1Config, "inspect", "--run", historicalRunId);
    CliResult artifact =
        execute(
            v1Config,
            "artifact",
            "--run",
            historicalRunId,
            "--key",
            "JAVA_ANALYSIS_READINESS",
            "--max-bytes",
            "65536");
    assertThat(inspected.exitCode()).isZero();
    assertThat(inspected.stdout())
        .contains(historicalRunId, "FAILED", "BLOCKED", "JAVA_ANALYSIS_READINESS");
    assertThat(artifact.exitCode()).isZero();
    assertThat(artifact.stdout()).contains("JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED");

    Map<String, String> beforeRejectedCollect = storeSnapshot(runStore);
    CliResult rejectedCollect = execute(v1Config, "collect-code");
    Map<String, String> afterRejectedCollect = storeSnapshot(runStore);
    assertThat(rejectedCollect.exitCode()).isEqualTo(2);
    assertThat(rejectedCollect.stdout()).isEmpty();
    assertThat(rejectedCollect.stderr()).contains("TECHNICAL_V2_COMPILATION_INPUT_REQUIRED");
    assertThat(afterRejectedCollect).isEqualTo(beforeRejectedCollect);
  }

  @Test
  void technicalConfigInspectReopensFailedBlockedR1WithoutToolsOrStoreMutation() throws Exception {
    BlockedR1Fixture fixture = createBlockedR1Fixture();
    Map<String, String> storeBeforeInspect = storeSnapshot(fixture.runStore());

    CliResult inspected = execute(fixture.technicalConfig(), "inspect", "--run", fixture.runId());
    Map<String, String> storeAfterInspect = storeSnapshot(fixture.runStore());

    assertSoftly(
        softly -> {
          softly.assertThat(inspected.exitCode()).isZero();
          softly.assertThat(inspected.stderr()).isEmpty();
          softly
              .assertThat(inspected.stdout())
              .contains(fixture.runId(), "FAILED", "BLOCKED", "JAVA_ANALYSIS_READINESS");
          softly.assertThat(storeAfterInspect).isEqualTo(storeBeforeInspect);
          softly.assertThat(Files.exists(fixture.pluginMarker())).isFalse();
          softly.assertThat(Files.exists(fixture.launchMarkers())).isFalse();
        });

    Map<String, String> storeBeforeJsonInspect = storeSnapshot(fixture.runStore());
    CliResult inspectedJson =
        execute(
            fixture.technicalConfig(),
            "inspect",
            "--run",
            fixture.runId(),
            "--format",
            "json");
    Map<String, String> storeAfterJsonInspect = storeSnapshot(fixture.runStore());
    JsonNode inspectedJsonResult = JSON.readTree(inspectedJson.stdout());
    List<String> availableOutputGroups = new ArrayList<>();
    inspectedJsonResult
        .path("outputs")
        .path("availableOutputGroups")
        .forEach(value -> availableOutputGroups.add(value.asText()));
    assertSoftly(
        softly -> {
          softly.assertThat(inspectedJson.exitCode()).isZero();
          softly.assertThat(inspectedJson.stderr()).isEmpty();
          softly
              .assertThat(inspectedJsonResult.path("schemaVersion").asText())
              .isEqualTo("source-analysis-command-result-v1");
          softly.assertThat(inspectedJsonResult.path("operation").asText()).isEqualTo("inspect");
          softly.assertThat(inspectedJsonResult.path("stage").asText()).isEqualTo("COLLECT_CODE");
          softly.assertThat(inspectedJsonResult.path("runId").asText()).isEqualTo(fixture.runId());
          softly
              .assertThat(inspectedJsonResult.path("lifecycleState").asText())
              .isEqualTo("FAILED");
          softly
              .assertThat(inspectedJsonResult.path("technical").path("inspectionStatus").asText())
              .isEqualTo("CHECKS_COMPLETE");
          softly
              .assertThat(inspectedJsonResult.path("technical").path("continuationStatus").asText())
              .isEqualTo("BLOCKED");
          softly.assertThat(availableOutputGroups).containsExactly("JAVA_ANALYSIS_READINESS");
          softly
              .assertThat(inspectedJsonResult.path("outputs").path("queryableKeys").toString())
              .contains("JAVA_ANALYSIS_READINESS");
          softly.assertThat(inspectedJsonResult.hasNonNull("semanticReview")).isFalse();
          softly.assertThat(inspectedJsonResult.hasNonNull("admission")).isFalse();
          softly.assertThat(inspectedJsonResult.hasNonNull("contract")).isFalse();
          softly
              .assertThat(inspectedJsonResult.toString())
              .doesNotContain("\"READY\"", fixture.runStore().toString());
          softly.assertThat(storeAfterJsonInspect).isEqualTo(storeBeforeJsonInspect);
          softly.assertThat(Files.exists(fixture.pluginMarker())).isFalse();
          softly.assertThat(Files.exists(fixture.launchMarkers())).isFalse();
        });

    Map<String, String> storeBeforeRejectedFormat = storeSnapshot(fixture.runStore());
    CliResult rejectedFormat =
        execute(
            fixture.technicalConfig(),
            "inspect",
            "--run",
            fixture.runId(),
            "--format",
            "yaml");
    Map<String, String> storeAfterRejectedFormat = storeSnapshot(fixture.runStore());
    assertThat(rejectedFormat.exitCode()).isEqualTo(2);
    assertThat(rejectedFormat.stdout()).isEmpty();
    assertThat(rejectedFormat.stderr()).contains("TECHNICAL_ARGUMENTS_INVALID");
    assertThat(storeAfterRejectedFormat).isEqualTo(storeBeforeRejectedFormat);
    assertThat(Files.exists(fixture.pluginMarker())).isFalse();
    assertThat(Files.exists(fixture.launchMarkers())).isFalse();
  }

  @Test
  void technicalConfigArtifactReadsInstalledBlockedReadinessAndActionableSafeDetail()
      throws Exception {
    BlockedR1Fixture fixture = createBlockedR1Fixture();
    Map<String, String> storeBeforeQuery = storeSnapshot(fixture.runStore());

    CliResult artifact =
        execute(
            fixture.technicalConfig(),
            "artifact",
            "--run",
            fixture.runId(),
            "--key",
            "JAVA_ANALYSIS_READINESS",
            "--max-bytes",
            "65536");

    JsonNode readiness = null;
    try {
      if (!artifact.stdout().isBlank()) {
        readiness = JSON.readTree(artifact.stdout());
      }
    } catch (IOException malformedArtifact) {
      // Keep malformed output as a behavioral assertion failure.
    }
    SoftAssertions softly = new SoftAssertions();
    softly.assertThat(artifact.exitCode()).isZero();
    softly.assertThat(artifact.stderr()).isEmpty();
    softly.assertThat(readiness).isNotNull();
    if (readiness != null) {
      softly.assertThat(readiness.path("readiness").asText()).isEqualTo("BLOCKED");
      JsonNode problem = readiness.path("problems").path(0);
      softly
          .assertThat(problem.path("code").asText())
          .isEqualTo("JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED");
      String detail = problem.path("detail").asText();
      softly.assertThat(detail).contains("Maven evaluated project settings");
      softly.assertThat(detail).doesNotContain(fixture.privateRoot().toString());
      softly.assertThat(detail).doesNotContain(fixture.pluginMarker().toString());
    }
    softly.assertThat(storeSnapshot(fixture.runStore())).isEqualTo(storeBeforeQuery);
    softly.assertThat(Files.exists(fixture.pluginMarker())).isFalse();
    softly.assertThat(Files.exists(fixture.launchMarkers())).isFalse();
    softly.assertAll();
  }

  @Test
  void collectCodeAcceptsOnlyItsConfigurationSectionsAndDoesNotLaunchTools() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("collect-source"));
    writeReadySource(sourceRoot, "Collect");
    Path preparationWorkspace = Files.createDirectory(physicalRoot.resolve("collect-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("collect-analysis-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "collect-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("READY");
    String preparationRunId = preparedEnvelope.path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    Path launchMarkers = physicalRoot.resolve("collect-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("collect-jdt-installation");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path nodeExecutable = physicalRoot.resolve("collect-node");
    writeMarkerScript(nodeExecutable, "node", launchMarkers);
    Path resolverTool = physicalRoot.resolve("collect-fixed-resolver");
    writeMarkerScript(resolverTool, "resolver", launchMarkers);
    Path technicalPolicySet = writeTechnicalPolicySet();
    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            jdtInstallation,
            technicalPolicySet);
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);

    CliResult result = execute(technicalConfig, "collect-code");
    String publicResult = result.stdout() + result.stderr();
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);
    List<String> newlyRegisteredRunIds =
        newlyRegisteredAnalysisRunIds(storeBeforeAttempt, storeAfterAttempt);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("ENGINE_CONFIGURATION_INVALID")
              .doesNotContain(
                  "TECHNICAL_EXECUTION_NOT_CONNECTED", "TECHNICAL_CONFIGURATION_INVALID");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly.assertThat(newlyRegisteredRunIds).hasSize(1);
          if (newlyRegisteredRunIds.size() == 1) {
            AnalysisRunId runId = AnalysisRunId.parse(newlyRegisteredRunIds.get(0));
            try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
              AnalysisRunReference failedRun = RunStoreBootstrap.reopenAnalysisRun(store, runId);
              softly
                  .assertThat(failedRun.lifecycleState())
                  .isEqualTo(AnalysisRunLifecycleState.FAILED);
              AnalysisRunRequest failedRequest =
                  RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, runId).request();
              softly
                  .assertThat(failedRequest.requestKind())
                  .isEqualTo(AnalysisRunRequest.RequestKind.TECHNICAL_ANALYSIS);
              softly
                  .assertThat(failedRequest.technicalAnalysisInputs().operation())
                  .isEqualTo(AnalysisRunRequest.TechnicalOperation.COLLECT_CODE);
              softly
                  .assertThat(failedRequest.selectedSourceBasis().snapshotId().value())
                  .isEqualTo(sourceVersion);
            }
          }
        });
  }

  @Test
  void collectCodeExecutesTheNamedQueuedRunInsteadOfRegisteringAnother() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("named-run-source"));
    writeReadySource(sourceRoot, "NamedRun");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("named-run-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("named-run-analysis-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "named-run-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    Path launchMarkers = physicalRoot.resolve("named-run-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("named-run-jdt-installation");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path technicalPolicySet = writeTechnicalPolicySet();
    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            jdtInstallation,
            technicalPolicySet);

    AnalysisRunReference queuedRun;
    AnalysisRunRequest queuedRequest;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
      assertThat(
              RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queuedRun.runId())
                  .request())
          .isEqualTo(queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);
    List<String> runIdsBeforeAttempt = analysisRunIds(storeBeforeAttempt);

    CliResult result = execute(technicalConfig, "collect-code", "--run", queuedRun.runId().value());
    String publicResult = result.stdout() + result.stderr();
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);
    List<String> runIdsAfterAttempt = analysisRunIds(storeAfterAttempt);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("ENGINE_CONFIGURATION_INVALID")
              .doesNotContain("TECHNICAL_ARGUMENTS_INVALID", "TECHNICAL_CONFIGURATION_INVALID");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly
              .assertThat(runIdsAfterAttempt)
              .as("executing --run must reuse its queued run instead of creating another ID")
              .containsExactlyElementsOf(runIdsBeforeAttempt);
          softly.assertThat(storeAfterAttempt).isNotEqualTo(storeBeforeAttempt);
          try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
            AnalysisRunReference executedRun =
                RunStoreBootstrap.reopenAnalysisRun(store, queuedRun.runId());
            softly
                .assertThat(executedRun.lifecycleState())
                .isEqualTo(AnalysisRunLifecycleState.FAILED);
            softly
                .assertThat(
                    RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queuedRun.runId())
                        .request())
                .isEqualTo(queuedRequest);
          }
        });
  }

  @Test
  void queuedCollectRunWithDifferentConfigurationFingerprintIsRejectedBeforeMutation()
      throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("fingerprint-source"));
    writeReadySource(sourceRoot, "Fingerprint");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("fingerprint-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("fingerprint-analysis-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "fingerprint-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertThat(assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId))
        .isNotBlank();

    Path launchMarkers = physicalRoot.resolve("fingerprint-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("fingerprint-jdt-installation");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path technicalPolicySet = writeTechnicalPolicySet();
    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            jdtInstallation,
            technicalPolicySet);
    AnalysisRunRequest requestMatchingCurrentConfig =
        collectRequestFromConfiguredRuntime(technicalConfig);

    AnalysisRunReference queuedRun;
    AnalysisRunRequest mismatchedRequest;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      mismatchedRequest =
          queuedCollectCodeRequestWithMismatchedConfiguration(requestMatchingCurrentConfig);
      AnalysisRunRequest.TechnicalAnalysisInputs expected =
          requestMatchingCurrentConfig.technicalAnalysisInputs();
      AnalysisRunRequest.TechnicalAnalysisInputs actual =
          mismatchedRequest.technicalAnalysisInputs();
      assertThat(mismatchedRequest.selectedSourceBasis())
          .isEqualTo(requestMatchingCurrentConfig.selectedSourceBasis());
      assertThat(actual.operation()).isEqualTo(expected.operation());
      assertThat(actual.upstreamPublication()).isEqualTo(expected.upstreamPublication());
      assertThat(actual.schemaBundleRef()).isEqualTo(expected.schemaBundleRef());
      assertThat(actual.artifactPolicyRegistryRef())
          .isEqualTo(expected.artifactPolicyRegistryRef());
      assertThat(actual.resourceBudgetRef()).isNotEqualTo(expected.resourceBudgetRef());
      assertThat(actual.toolchainRef()).isNotEqualTo(expected.toolchainRef());
      queuedRun = RunStoreBootstrap.queueAnalysisRun(store, mismatchedRequest);
      assertThat(
              RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queuedRun.runId())
                  .request())
          .isEqualTo(mismatchedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);

    CliResult result = execute(technicalConfig, "collect-code", "--run", queuedRun.runId().value());
    String publicResult = result.stdout() + result.stderr();
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("TECHNICAL_ARGUMENTS_INVALID")
              .doesNotContain(
                  "TECHNICAL_EXECUTION_NOT_CONNECTED",
                  "TECHNICAL_CONFIGURATION_INVALID",
                  "SOURCE_PREPARATION_NOT_READY");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
          try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
            AnalysisRunReference stillQueued =
                RunStoreBootstrap.reopenAnalysisRun(store, queuedRun.runId());
            softly
                .assertThat(stillQueued.lifecycleState())
                .isEqualTo(AnalysisRunLifecycleState.QUEUED);
            softly
                .assertThat(
                    RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queuedRun.runId())
                        .request())
                .isEqualTo(mismatchedRequest);
          }
        });
  }

  @Test
  void queuedCollectRunWithChangedJdtInstallationLauncherIsRejectedBeforeSessionOpener()
      throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("toolchain-identity-source"));
    writeReadySource(sourceRoot, "ToolchainIdentity");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("toolchain-identity-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("toolchain-identity-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "toolchain-identity-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    byte[] compilationInputBefore = Files.readAllBytes(compilationInput.compilationInput());
    Path jdtInstallation = physicalRoot.resolve("toolchain-identity-jdt");
    Path jdtLauncher = jdtInstallation.resolve("bin/jdtls");
    Files.createDirectories(jdtLauncher.getParent());
    Files.writeString(jdtLauncher, "fixture launcher bytes revision one\n", StandardCharsets.UTF_8);
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            jdtInstallation,
            writeTechnicalPolicySet());
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

    Files.writeString(jdtLauncher, "fixture launcher bytes revision two\n", StandardCharsets.UTF_8);
    AnalysisRunRequest requestAfterToolchainChange =
        collectRequestFromConfiguredRuntime(technicalConfig);
    byte[] compilationInputAfter = Files.readAllBytes(compilationInput.compilationInput());
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);
    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    AtomicInteger sessionOpenCount = new AtomicInteger();
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            technicalConfig,
            "collect-code",
            List.of("--run", queuedRun.runId().value()),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              sessionOpenCount.incrementAndGet();
              return emptyCatalogSession(environment);
            });
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly
              .assertThat(queuedRequest.technicalAnalysisInputs().toolchainRef())
              .isNotEqualTo(requestAfterToolchainChange.technicalAnalysisInputs().toolchainRef());
          softly
              .assertThat(sha256Hex(compilationInputAfter))
              .isEqualTo(sha256Hex(compilationInputBefore));
          softly.assertThat(exitCode).isEqualTo(2);
          softly
              .assertThat(errorBytes.toString(StandardCharsets.UTF_8))
              .contains("TECHNICAL_ARGUMENTS_INVALID")
              .doesNotContain("TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(outputBytes.toString(StandardCharsets.UTF_8)).isEmpty();
          softly.assertThat(sessionOpenCount).hasValue(0);
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
          try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
            softly
                .assertThat(
                    RunStoreBootstrap.reopenAnalysisRun(store, queuedRun.runId()).lifecycleState())
                .isEqualTo(AnalysisRunLifecycleState.QUEUED);
            softly
                .assertThat(
                    RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queuedRun.runId())
                        .request())
                .isEqualTo(queuedRequest);
          }
        });
  }

  @Test
  void queuedCollectRunWithChangedToolJavaLauncherIsRejectedBeforeSessionOpener() throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("tool-java-release-source"));
    writeReadySource(sourceRoot, "ToolJavaRelease");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("tool-java-release-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("tool-java-release-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "tool-java-release-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    byte[] compilationInputBefore = Files.readAllBytes(compilationInput.compilationInput());
    Path jdtInstallation = physicalRoot.resolve("tool-java-release-jdt");
    Path jdtLauncher = jdtInstallation.resolve("bin/jdtls");
    Files.createDirectories(jdtLauncher.getParent());
    Files.writeString(jdtLauncher, "fixture JDT launcher; never execute\n", StandardCharsets.UTF_8);
    Path toolJavaHome = physicalRoot.resolve("tool-java-release-home");
    Path toolJavaLauncher = toolJavaHome.resolve("bin/java");
    Files.createDirectories(toolJavaLauncher.getParent());
    Files.writeString(
        toolJavaLauncher,
        "fixture tool Java launcher revision one; never execute\n",
        StandardCharsets.UTF_8);
    Path toolJavaRelease = toolJavaHome.resolve("release");
    String initialRelease = "JAVA_VERSION=\"17.0.1\"\n";
    Files.writeString(toolJavaRelease, initialRelease, StandardCharsets.UTF_8);
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            jdtInstallation,
            writeTechnicalPolicySet(),
            toolJavaHome);
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

    Files.writeString(toolJavaRelease, "JAVA_VERSION=\"21.0.1\"\n", StandardCharsets.UTF_8);
    AnalysisRunRequest requestAfterReleaseChange =
        collectRequestFromConfiguredRuntime(technicalConfig);
    Files.writeString(toolJavaRelease, initialRelease, StandardCharsets.UTF_8);
    Files.writeString(
        toolJavaLauncher,
        "fixture tool Java launcher revision two; never execute\n",
        StandardCharsets.UTF_8);
    AnalysisRunRequest requestAfterLauncherChange =
        collectRequestFromConfiguredRuntime(technicalConfig);
    byte[] compilationInputAfter = Files.readAllBytes(compilationInput.compilationInput());
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);
    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    AtomicInteger sessionOpenCount = new AtomicInteger();
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            technicalConfig,
            "collect-code",
            List.of("--run", queuedRun.runId().value()),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              sessionOpenCount.incrementAndGet();
              return emptyCatalogSession(environment);
            });
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly
              .assertThat(queuedRequest.technicalAnalysisInputs().toolchainRef())
              .isNotEqualTo(requestAfterReleaseChange.technicalAnalysisInputs().toolchainRef());
          softly
              .assertThat(queuedRequest.technicalAnalysisInputs().toolchainRef())
              .isNotEqualTo(requestAfterLauncherChange.technicalAnalysisInputs().toolchainRef());
          softly
              .assertThat(sha256Hex(compilationInputAfter))
              .isEqualTo(sha256Hex(compilationInputBefore));
          softly.assertThat(exitCode).isEqualTo(2);
          softly
              .assertThat(errorBytes.toString(StandardCharsets.UTF_8))
              .contains("TECHNICAL_ARGUMENTS_INVALID")
              .doesNotContain("TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(outputBytes.toString(StandardCharsets.UTF_8)).isEmpty();
          softly.assertThat(sessionOpenCount).hasValue(0);
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
          try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
            softly
                .assertThat(
                    RunStoreBootstrap.reopenAnalysisRun(store, queuedRun.runId()).lifecycleState())
                .isEqualTo(AnalysisRunLifecycleState.QUEUED);
            softly
                .assertThat(
                    RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queuedRun.runId())
                        .request())
                .isEqualTo(queuedRequest);
          }
        });
  }

  @Test
  void queuedCollectRunWithChangedJava8PlatformArchiveIsRejectedBeforeSessionOpener()
      throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned JDK platform archive requires POSIX fixture files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("java8-platform-source"));
    writeReadySource(sourceRoot, "Java8Platform");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>java8-platform-source</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("java8-platform-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("java8-platform-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "java8-platform-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    V2OfficialCompilationOutputs official =
        writeV2OfficialCompilationOutputs(physicalRoot, sourceRoot);
    Files.writeString(
        official.effectivePomFile(),
        Files.readString(official.effectivePomFile())
            .replace("<release>17</release>", "<release>8</release>"),
        StandardCharsets.UTF_8);
    Path targetJavaHome = writeFixtureJava8Home(physicalRoot.resolve("java8-platform-jdk"));
    Path platformArchive = targetJavaHome.resolve("jre/lib/rt.jar");
    Files.createDirectories(platformArchive.getParent());
    writeFixtureJar(platformArchive, (byte) 1);

    Path technicalPolicySet = writeTechnicalPolicySet();
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("java8-platform-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            ".",
            official.classpathFile(),
            official.effectivePomFile(),
            targetJavaHome,
            fakeToolchain.jdtInstallation(),
            technicalPolicySet,
            fakeToolchain.toolJavaHome());
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(
            new JavaReadinessPreparation()
                .prepare(v2ReadinessRequestFromConfiguredRuntime(technicalConfig))
                .status())
        .isEqualTo(JavaReadinessPreparation.Status.READY);

    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

    writeFixtureJar(platformArchive, (byte) 2);
    AtomicInteger sessionOpenCount = new AtomicInteger();
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      LocalRepositoryAnalysisAgent agent =
          configuredTechnicalAgent(
              technicalConfig,
              store,
              environment -> {
                sessionOpenCount.incrementAndGet();
                return emptyCatalogSession(environment);
              });
      AnalysisRunReference completed =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queuedRun.runId(), AnalysisExecutionIntent.COLLECT_CODE, null, null));

      assertThat(completed.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput saved = agent.inspect(queuedRun.runId().value()).output();
      assertThat(saved).isNotNull();
      assertThat(saved.technicalOutput()).isNotNull();
      assertThat(saved.technicalOutput().continuationStatus())
          .isEqualTo(TechnicalContinuationStatus.BLOCKED);
      assertThat(saved.technicalOutput().problems())
          .extracting(TechnicalProblemReference::code)
          .containsExactly("JAVA_COMPILATION_INPUT_CHANGED");
    }
    assertThat(sessionOpenCount).as("JDT session opener must not run").hasValue(0);
  }

  @Test
  void queuedCollectRunWithChangedJava17PlatformArchiveIsRejectedBeforeSessionOpener()
      throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned JDK platform archives require POSIX fixture files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("java17-platform-source"));
    writeReadySource(sourceRoot, "Java17Platform");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>java17-platform-source</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("java17-platform-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("java17-platform-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "java17-platform-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    V2OfficialCompilationOutputs official =
        writeV2OfficialCompilationOutputs(physicalRoot, sourceRoot);
    Path jrtFsJar = official.targetJavaHome().resolve("lib/jrt-fs.jar");
    Path modules = official.targetJavaHome().resolve("lib/modules");
    Files.createDirectories(jrtFsJar.getParent());
    writeFixtureJar(jrtFsJar, (byte) 1);
    Files.write(modules, new byte[] {1});

    Path technicalPolicySet = writeTechnicalPolicySet();
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("java17-platform-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            ".",
            official.classpathFile(),
            official.effectivePomFile(),
            official.targetJavaHome(),
            fakeToolchain.jdtInstallation(),
            technicalPolicySet,
            fakeToolchain.toolJavaHome());
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(
            new JavaReadinessPreparation()
                .prepare(v2ReadinessRequestFromConfiguredRuntime(technicalConfig))
                .status())
        .isEqualTo(JavaReadinessPreparation.Status.READY);

    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

    writeFixtureJar(jrtFsJar, (byte) 2);
    AtomicInteger sessionOpenCount = new AtomicInteger();
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      LocalRepositoryAnalysisAgent agent =
          configuredTechnicalAgent(
              technicalConfig,
              store,
              environment -> {
                sessionOpenCount.incrementAndGet();
                return emptyCatalogSession(environment);
              });
      AnalysisRunReference completed =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queuedRun.runId(), AnalysisExecutionIntent.COLLECT_CODE, null, null));

      assertThat(completed.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput saved = agent.inspect(queuedRun.runId().value()).output();
      assertThat(saved).isNotNull();
      assertThat(saved.technicalOutput()).isNotNull();
      assertThat(saved.technicalOutput().continuationStatus())
          .isEqualTo(TechnicalContinuationStatus.BLOCKED);
      assertThat(saved.technicalOutput().problems())
          .extracting(TechnicalProblemReference::code)
          .containsExactly("JAVA_COMPILATION_INPUT_CHANGED");
    }
    assertThat(sessionOpenCount).as("JDT session opener must not run").hasValue(0);
  }

  @Test
  void readyCollectCodePersistsR1FrontendAndStep02Step03ThroughTheAgent() throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("ready-r1-source"));
    writeReadySource(sourceRoot, "ReadyR1");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>ready-r1-source</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("ready-r1-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("ready-r1-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "ready-r1-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    Path technicalPolicySet = writeTechnicalPolicySet();
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("ready-r1-fake-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            fakeToolchain.jdtInstallation(),
            technicalPolicySet,
            fakeToolchain.toolJavaHome());
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(
            new JavaReadinessPreparation()
                .prepare(v2ReadinessRequestFromConfiguredRuntime(technicalConfig))
                .status())
        .isEqualTo(JavaReadinessPreparation.Status.READY);
    assertThat(queuedRequest.selectedSourceBasis().snapshotId().value()).isEqualTo(sourceVersion);

    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    AtomicInteger sessionOpenCount = new AtomicInteger();
    AtomicInteger frontendToolSupplierCalls = new AtomicInteger();
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            technicalConfig,
            "collect-code",
            List.of("--run", queuedRun.runId().value()),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              sessionOpenCount.incrementAndGet();
              assertThat(environment.sourceSnapshotId()).isEqualTo(sourceVersion);
              return emptyCatalogSession(environment);
            },
            () -> {
              frontendToolSupplierCalls.incrementAndGet();
              throw new AssertionError("disabled frontend must not request a syntax tool");
            });

    assertThat(exitCode).withFailMessage("stdout=%s stderr=%s", outputBytes, errorBytes).isZero();
    assertThat(errorBytes.toString(StandardCharsets.UTF_8)).isEmpty();
    assertThat(outputBytes.toString(StandardCharsets.UTF_8)).contains(queuedRun.runId().value());
    assertThat(sessionOpenCount).hasValue(1);
    assertThat(frontendToolSupplierCalls).hasValue(0);
    assertThat(Files.readString(fakeToolchain.jdtLauncher()))
        .isEqualTo("test-only JDT launcher identity; never execute\n");
    assertThat(Files.readString(fakeToolchain.jdtPluginMarker()))
        .isEqualTo("test-only JDT distribution identity; never execute\n");
    assertThat(Files.readString(fakeToolchain.toolJavaLauncher()))
        .isEqualTo("test-only tool-Java launcher identity; never execute\n");
    assertThat(Files.readString(fakeToolchain.toolJavaRelease()))
        .isEqualTo("JAVA_VERSION=\"17.0.1\"\n");

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store);
      var inspection = agent.inspect(queuedRun.runId().value());
      assertThat(inspection.analysisRun().lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FINISHED);
      assertThat(inspection.output())
          .isEqualTo(
              RunStoreBootstrap.reopenAnalysisRunOutput(store, queuedRun.runId()).orElseThrow());

      AnalysisRunOutput saved = inspection.output();
      assertThat(saved).isNotNull();
      assertThat(saved.sourceRunId())
          .isEqualTo(
              queuedRequest.selectedSourceBasis().preparedSource().publication().address().runId());
      TechnicalRunOutput technical = saved.technicalOutput();
      assertThat(technical).isNotNull();
      assertThat(technical.outputRunId()).isEqualTo(queuedRun.runId());
      assertThat(technical.outputRunId()).isNotEqualTo(saved.sourceRunId());
      assertThat(technical.selectedSourceBasis()).isEqualTo(queuedRequest.selectedSourceBasis());
      assertThat(technical.upstreamPublication())
          .isEqualTo(queuedRequest.technicalAnalysisInputs().upstreamPublication());
      assertThat(technical.continuationStatus())
          .isIn(
              TechnicalContinuationStatus.READY,
              TechnicalContinuationStatus.READY_WITH_LIMITATIONS);
      assertThat(technical.inspectionStatus()).isEqualTo(TechnicalInspectionStatus.CHECKS_COMPLETE);
      assertThat(technical.readinessReport()).isNotNull();
      assertThat(technical.frontendIndex()).isNotNull();
      assertThat(technical.applicationDiscovery()).isNotNull();
      assertThat(technical.navigation()).isNotNull();
      assertThat(technical.persistence()).isNull();
      assertThat(technical.readingMaterials()).isNull();
      assertThat(technical.availableOutputs())
          .containsExactly(
              TechnicalOutputArtifactKey.JAVA_ANALYSIS_READINESS,
              TechnicalOutputArtifactKey.FRONTEND_HTTP_INDEX,
              TechnicalOutputArtifactKey.APPLICATION_DISCOVERY,
              TechnicalOutputArtifactKey.JAVA_CODE_INDEX);
      assertThat(technical.readinessReport().address())
          .isInstanceOfSatisfying(
              AnalysisStepModuleAddress.class,
              address -> assertThat(address.runId()).isEqualTo(queuedRun.runId()));
      assertThat(technical.frontendIndex().address())
          .isInstanceOfSatisfying(
              AnalysisStepModuleAddress.class,
              address -> assertThat(address.runId()).isEqualTo(queuedRun.runId()));
      assertThat(technical.applicationDiscovery().address().runId()).isEqualTo(queuedRun.runId());
      assertThat(technical.navigation().address().runId()).isEqualTo(queuedRun.runId());

      CanonicalJsonCodec json = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, json);
      ArtifactStoreLimits limits =
          new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096);
      CanonicalModuleArtifactStore modules =
          new FileSystemCanonicalModuleArtifactStore(store, json, policies, limits);
      CanonicalAnalysisStepArtifactStore steps =
          new FileSystemCanonicalAnalysisStepArtifactStore(store, json, policies, limits);
      AnalysisRunRequest.TechnicalAnalysisInputs inputs = queuedRequest.technicalAnalysisInputs();
      ArtifactControls controls =
          new ArtifactControls(
              inputs.toolchainRef().sha256(),
              inputs.technicalProfileRef().sha256(),
              inputs.schemaBundleRef().sha256(),
              null,
              new ArtifactPolicyRegistryReference(
                  inputs.artifactPolicyRegistryRef().artifactId(),
                  inputs.artifactPolicyRegistryRef().sha256()));
      FrontendHttpIndex frontend =
          new FrontendHttpIndexModulePublisher(modules)
              .reopen(
                  technical.frontendIndex(),
                  queuedRun.runId(),
                  queuedRequest.selectedSourceBasis(),
                  controls);
      assertThat(frontend.status()).isEqualTo(FrontendHttpIndex.Status.DISABLED);
      assertThat(frontend.files()).isEmpty();
      assertThat(frontend.requests()).isEmpty();
      assertThat(frontend.entryLinks()).isEmpty();
      assertThat(frontend.diagnostics()).isEmpty();

      var applicationDiscovery = steps.reopen(technical.applicationDiscovery());
      assertThat(applicationDiscovery.semanticPayloads())
          .extracting(payload -> payload.descriptor().fileName())
          .contains("entry-points.jsonl");
      String entryPoints =
          applicationDiscovery.semanticPayloads().stream()
              .filter(payload -> payload.descriptor().fileName().equals("entry-points.jsonl"))
              .findFirst()
              .map(
                  payload ->
                      new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8))
              .orElseThrow();
      assertThat(entryPoints).isBlank();
      var javaIndex =
          new JavaCodeIndexReader(steps).reopen(new ProgramGraphsReference(technical.navigation()));
      assertThat(javaIndex.snapshotId()).isEqualTo(sourceVersion);
      assertThat(javaIndex.catalog().files()).contains("src/main/java/fixture/Entry.java");
      assertThat(javaIndex.entries()).isEmpty();
    }
  }

  @Test
  void v2ReadyCollectCodeDerivesEnvironmentFromOfficialOutputsAndPersistsR1() throws Exception {
    verifyReadyCollectCode(false);
  }

  @Test
  void admittedClasspathDiscoveryFlowsThroughTheConfiguredCliAndArtifactQuery() throws Exception {
    verifyReadyCollectCode(true);
  }

  private void verifyReadyCollectCode(boolean admittedClasspath) throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("v2-ready-source"));
    writeReadySource(sourceRoot, "V2Ready");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>source-v2ready</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    if (admittedClasspath) Files.writeString(sourceRoot.resolve("pom.xml"),
        Files.readString(sourceRoot.resolve("pom.xml")).replace("org.springframework", "neutral.runtime").replace("spring-webmvc", "internal-platform"));
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("v2-ready-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("v2-ready-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "v2-ready-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    V2OfficialCompilationOutputs official =
        writeV2OfficialCompilationOutputs(physicalRoot, sourceRoot);
    Path technicalPolicySet = writeTechnicalPolicySet();
    if (admittedClasspath) {
      try (var jar = new java.util.jar.JarOutputStream(Files.newOutputStream(official.dependencyJar()))) {
        for (String entry : List.of("org/springframework/web/servlet/DispatcherServlet.class", "org/springframework/web/bind/annotation/RequestMapping.class")) {
          jar.putNextEntry(new java.util.jar.JarEntry(entry)); jar.write(new byte[] {0}); jar.closeEntry();
        }
      }
      Files.writeString(technicalPolicySet, Files.readString(Path.of("tools/repository-run/technical-portability-artifact-policy-set.json")));
    }

    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("v2-ready-fake-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            ".",
            official.classpathFile(),
            official.effectivePomFile(),
            official.targetJavaHome(),
            fakeToolchain.jdtInstallation(),
            technicalPolicySet,
            fakeToolchain.toolJavaHome());

    if (admittedClasspath) Files.writeString(technicalConfig,
        Files.readString(technicalConfig).replace("java:\n", "java:\n  frameworkDiscovery: admitted-module-classpath\n"));
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    JavaReadinessPreparation.Result readiness =
        new JavaReadinessPreparation()
            .prepare(v2ReadinessRequestFromConfiguredRuntime(technicalConfig));
    assertThat(readiness.status()).isEqualTo(JavaReadinessPreparation.Status.READY);
    assertThat(queuedRequest.selectedSourceBasis().snapshotId().value()).isEqualTo(sourceVersion);

    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    AtomicInteger sessionOpenCount = new AtomicInteger();
    AtomicInteger frontendToolSupplierCalls = new AtomicInteger();
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            technicalConfig,
            "collect-code",
            List.of("--run", queuedRun.runId().value()),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              sessionOpenCount.incrementAndGet();
              assertThat(environment.sourceSnapshotId()).isEqualTo(sourceVersion);
              JavaCompilationModuleEnvironment module = environment.modules().get(0);
              assertThat(module.modulePath()).isEqualTo(".");
              assertThat(module.project().sourceRoots()).containsExactly("src/main/java");
              assertThat(module.compilationTarget().release()).isEqualTo("17");
              return emptyCatalogSession(environment);
            },
            () -> {
              frontendToolSupplierCalls.incrementAndGet();
              throw new AssertionError("disabled frontend must not request a syntax tool");
            });

    assertThat(exitCode).withFailMessage("stdout=%s stderr=%s", outputBytes, errorBytes).isZero();
    assertThat(errorBytes.toString(StandardCharsets.UTF_8)).isEmpty();
    assertThat(outputBytes.toString(StandardCharsets.UTF_8)).contains(queuedRun.runId().value());
    assertThat(sessionOpenCount).hasValue(1);
    assertThat(frontendToolSupplierCalls).hasValue(0);

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunReference inspected =
          RunStoreBootstrap.reopenAnalysisRun(store, queuedRun.runId());
      AnalysisRunOutput saved =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, queuedRun.runId()).orElseThrow();
      assertThat(inspected.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FINISHED);
      assertThat(saved.technicalOutput()).isNotNull();
      assertThat(saved.technicalOutput().continuationStatus())
          .isIn(
              TechnicalContinuationStatus.READY,
              TechnicalContinuationStatus.READY_WITH_LIMITATIONS);
      assertThat(saved.technicalOutput().readinessReport()).isNotNull();
      assertThat(saved.technicalOutput().applicationDiscovery()).isNotNull();
      assertThat(saved.technicalOutput().navigation()).isNotNull();
    }
    if (admittedClasspath) {
      CliResult report = execute(technicalConfig, "artifact", "--run", queuedRun.runId().value(),
          "--key", "CAPABILITY_REPORT", "--max-bytes", "100000");
      assertThat(report.exitCode()).withFailMessage(report.stderr()).isZero();
      assertThat(report.stdout()).contains("application-capabilities-from-admitted-classpath", "AVAILABLE");
    }

  }

  @Test
  void analyzePersistencePublishesR2Step04FromExactR1WithoutJdtOrNode() throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRootA = Files.createDirectory(physicalRoot.resolve("r2-source-a"));
    writeReadySource(sourceRootA, "R2SourceA");
    Files.writeString(
        sourceRootA.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>r2-source-a</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path workspaceA = Files.createDirectory(physicalRoot.resolve("r2-preparations-a"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("r2-analysis-store"));
    Path preparationConfigA =
        writeSourcePreparationConfig(
            "r2-source-preparation-a.yaml", sourceRootA, workspaceA, runStore);
    CliResult preparedA = execute(preparationConfigA, "prepare-source", "--format", "json");
    assertThat(preparedA.exitCode()).withFailMessage("stage=%s", preparedA.stderr()).isZero();
    String preparationRunA = JSON.readTree(preparedA.stdout()).path("runId").asText();
    String sourceVersionA =
        assertIndependentlyReopenableReadyR0(preparationConfigA, preparationRunA);

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRootA, selectedSourceBasis(runStore, preparationRunA));
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("r2-fake-toolchain"));
    Path technicalPolicySet = writeTechnicalPolicySet();
    Path collectConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunA,
            runStore,
            workspaceA.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            fakeToolchain.jdtInstallation(),
            technicalPolicySet,
            fakeToolchain.toolJavaHome());
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(collectConfig);
    AnalysisRunReference r1;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      r1 = queueConfiguredCollectCodeRun(collectConfig, store, queuedRequest);
    }

    AtomicInteger javaSessionOpens = new AtomicInteger();
    AtomicInteger frontendToolRequests = new AtomicInteger();
    ByteArrayOutputStream collectOut = new ByteArrayOutputStream();
    ByteArrayOutputStream collectErr = new ByteArrayOutputStream();
    int collectExit =
        TechnicalAnalysisConfiguredRuntime.execute(
            collectConfig,
            "collect-code",
            List.of("--run", r1.runId().value()),
            new PrintWriter(collectOut, true, StandardCharsets.UTF_8),
            new PrintWriter(collectErr, true, StandardCharsets.UTF_8),
            environment -> {
              javaSessionOpens.incrementAndGet();
              assertThat(environment.sourceSnapshotId()).isEqualTo(sourceVersionA);
              return emptyCatalogSession(environment);
            },
            () -> {
              frontendToolRequests.incrementAndGet();
              throw new AssertionError("disabled frontend must not request a syntax tool");
            });
    assertThat(collectExit).withFailMessage("stdout=%s stderr=%s", collectOut, collectErr).isZero();
    assertThat(javaSessionOpens).hasValue(1);
    assertThat(frontendToolRequests).hasValue(0);

    AnalysisRunOutput r1Output;
    TechnicalRunOutput r1Technical;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      assertThat(RunStoreBootstrap.reopenAnalysisRun(store, r1.runId()).lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FINISHED);
      r1Output = RunStoreBootstrap.reopenAnalysisRunOutput(store, r1.runId()).orElseThrow();
      r1Technical = r1Output.technicalOutput();
      assertThat(r1Technical.operation())
          .isEqualTo(AnalysisRunRequest.TechnicalOperation.COLLECT_CODE);
      assertThat(r1Technical.selectedSourceBasis()).isEqualTo(queuedRequest.selectedSourceBasis());
      assertThat(r1Technical.outputRunId()).isEqualTo(r1.runId());
      assertThat(r1Technical.navigation()).isNotNull();
      assertThat(r1Technical.applicationDiscovery()).isNotNull();
      assertThat(r1Technical.persistence()).isNull();
    }

    Path persistenceConfigA =
        writePersistenceOnlyTechnicalConfig(
            preparationRunA,
            runStore,
            workspaceA.resolve("prepared-source-archive"),
            technicalPolicySet);
    ByteArrayOutputStream persistenceOut = new ByteArrayOutputStream();
    ByteArrayOutputStream persistenceErr = new ByteArrayOutputStream();
    int persistenceExit =
        TechnicalAnalysisConfiguredRuntime.execute(
            persistenceConfigA,
            "analyze-persistence",
            List.of("--code-run", r1.runId().value()),
            new PrintWriter(persistenceOut, true, StandardCharsets.UTF_8),
            new PrintWriter(persistenceErr, true, StandardCharsets.UTF_8),
            environment -> {
              javaSessionOpens.incrementAndGet();
              throw new AssertionError("R2 must reopen Step03 and must not initialize JDT");
            },
            () -> {
              frontendToolRequests.incrementAndGet();
              throw new AssertionError("R2 must reuse saved frontend output without Node");
            });
    assertThat(persistenceExit)
        .withFailMessage("stdout=%s stderr=%s", persistenceOut, persistenceErr)
        .isZero();
    assertThat(persistenceErr.toString(StandardCharsets.UTF_8)).isEmpty();
    assertThat(javaSessionOpens).hasValue(1);
    assertThat(frontendToolRequests).hasValue(0);

    JsonNode r2Envelope = JSON.readTree(persistenceOut.toString(StandardCharsets.UTF_8));
    assertThat(r2Envelope.path("operation").asText()).isEqualTo("ANALYZE_PERSISTENCE");
    assertThat(r2Envelope.path("resultStatus").asText()).isEqualTo("COMPLETED");
    AnalysisRunId r2RunId = AnalysisRunId.parse(r2Envelope.path("runId").asText());
    AnalysisRunId r0RunId =
        queuedRequest.selectedSourceBasis().preparedSource().publication().address().runId();
    assertThat(r2RunId).isNotEqualTo(r1.runId()).isNotEqualTo(r0RunId);

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store);
      var r2Inspection = agent.inspect(r2RunId.value());
      assertThat(r2Inspection.analysisRun().lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FINISHED);
      AnalysisRunOutput r2Output = r2Inspection.output();
      assertThat(r2Output).isNotNull();
      assertThat(r2Output.sourceRunId()).isEqualTo(r0RunId);
      assertThat(r2Output.selectedSourceBasis()).isEqualTo(queuedRequest.selectedSourceBasis());

      TechnicalRunOutput r2Technical = r2Output.technicalOutput();
      assertThat(r2Technical).isNotNull();
      assertThat(r2Technical.operation())
          .isEqualTo(AnalysisRunRequest.TechnicalOperation.ANALYZE_PERSISTENCE);
      assertThat(r2Technical.outputRunId()).isEqualTo(r2RunId);
      assertThat(r2Technical.upstreamPublication()).isEqualTo(r1Technical.navigation());
      assertThat(r2Technical.readinessReport()).isEqualTo(r1Technical.readinessReport());
      assertThat(r2Technical.frontendIndex()).isEqualTo(r1Technical.frontendIndex());
      assertThat(r2Technical.applicationDiscovery()).isEqualTo(r1Technical.applicationDiscovery());
      assertThat(r2Technical.navigation()).isEqualTo(r1Technical.navigation());
      assertThat(r2Technical.persistence()).isNotNull();
      assertThat(r2Technical.persistence().address().runId()).isEqualTo(r2RunId);
      assertThat(r2Technical.persistence().address().analysisStepKey())
          .isEqualTo(AnalysisStepKey.PROVEN_CODE_FACTS);
      assertThat(r2Technical.readingMaterials()).isNull();
      assertThat(r2Technical.availableOutputs())
          .containsExactly(
              TechnicalOutputArtifactKey.JAVA_ANALYSIS_READINESS,
              TechnicalOutputArtifactKey.FRONTEND_HTTP_INDEX,
              TechnicalOutputArtifactKey.APPLICATION_DISCOVERY,
              TechnicalOutputArtifactKey.JAVA_CODE_INDEX,
              TechnicalOutputArtifactKey.PERSISTENCE_MATERIAL_INDEX);

      CanonicalJsonCodec json = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, json);
      ArtifactStoreLimits limits =
          new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096);
      CanonicalAnalysisStepArtifactStore steps =
          new FileSystemCanonicalAnalysisStepArtifactStore(store, json, policies, limits);
      PersistenceMaterialIndex persistenceIndex =
          new PersistenceMaterialReader(steps).reopen(r2Technical.persistence());
      assertThat(persistenceIndex.header().sourceSnapshotId()).isEqualTo(sourceVersionA);
      assertThat(persistenceIndex.header().navigationPublication())
          .isEqualTo(new ProgramGraphsReference(r1Technical.navigation()));
      assertThat(persistenceIndex.header().status())
          .isEqualTo(PersistenceMaterialIndex.Status.ENABLED);
      assertThat(persistenceIndex.resources()).isEmpty();
      assertThat(persistenceIndex.statements()).isEmpty();
      assertThat(persistenceIndex.bindings()).isEmpty();
      assertThat(persistenceIndex.sqlAnalyses()).isEmpty();
    }

    Path sourceRootB = Files.createDirectory(physicalRoot.resolve("r2-source-b"));
    writeReadySource(sourceRootB, "R2SourceB");
    Path workspaceB = Files.createDirectory(physicalRoot.resolve("r2-preparations-b"));
    Path preparationConfigB =
        writeSourcePreparationConfig(
            "r2-source-preparation-b.yaml", sourceRootB, workspaceB, runStore);
    CliResult preparedB = execute(preparationConfigB, "prepare-source", "--format", "json");
    assertThat(preparedB.exitCode()).withFailMessage("stage=%s", preparedB.stderr()).isZero();
    String preparationRunB = JSON.readTree(preparedB.stdout()).path("runId").asText();
    assertThat(AnalysisRunId.parse(preparationRunB)).isNotEqualTo(r0RunId);

    Path persistenceConfigB =
        writePersistenceOnlyTechnicalConfig(
            preparationRunB,
            runStore,
            workspaceB.resolve("prepared-source-archive"),
            technicalPolicySet);
    Map<String, String> beforeMismatchedBasis = storeSnapshot(runStore);
    ByteArrayOutputStream mismatchOut = new ByteArrayOutputStream();
    ByteArrayOutputStream mismatchErr = new ByteArrayOutputStream();
    int mismatchExit =
        TechnicalAnalysisConfiguredRuntime.execute(
            persistenceConfigB,
            "analyze-persistence",
            List.of("--code-run", r1.runId().value()),
            new PrintWriter(mismatchOut, true, StandardCharsets.UTF_8),
            new PrintWriter(mismatchErr, true, StandardCharsets.UTF_8),
            environment -> {
              javaSessionOpens.incrementAndGet();
              throw new AssertionError("mismatched R0 must fail before JDT");
            },
            () -> {
              frontendToolRequests.incrementAndGet();
              throw new AssertionError("mismatched R0 must fail before Node");
            });
    assertThat(mismatchExit).isEqualTo(2);
    assertThat(mismatchErr.toString(StandardCharsets.UTF_8))
        .contains("TECHNICAL_UPSTREAM_NOT_READY")
        .doesNotContain("TECHNICAL_CONFIGURATION_INVALID", "TECHNICAL_EXECUTION_NOT_CONNECTED");
    assertThat(mismatchOut.toString(StandardCharsets.UTF_8)).isEmpty();
    assertThat(storeSnapshot(runStore)).isEqualTo(beforeMismatchedBasis);
    assertThat(javaSessionOpens).hasValue(1);
    assertThat(frontendToolRequests).hasValue(0);
  }

  private String businessReadingServiceTier;

  @Test
  void freshTechnicalReadingMaterialsDriveBusinessCliWithSharedFastBudget() throws Exception {
    businessReadingServiceTier = "fast";
    assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools(false);
  }

  @Test
  void freshTechnicalReadingMaterialsDriveBusinessCliWithSharedNormalBudget() throws Exception {
    businessReadingServiceTier = "default";
    assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools(false);
  }

  @Test
  void assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools() throws Exception {
    assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools(false);
  }

  @Test
  void semanticPreparedSourceFlowsThroughActualTechnicalAndOntologyConsumersWithoutTools() throws Exception {
    semanticPreparedSource = true;
    assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools(false);
  }

  @Test
  void actualNodeDiagnosticsReachSavedEntryEvidenceAndOntologyScope() throws Exception {
    discoveryNoticeHandoff = true;
    assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools(false);
  }

  @Test
  void configuredEntryCountLimitBlocksTwoEntriesAndReopensIndependently() throws Exception {
    assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools(true);
  }

  private void assembleMaterialsPublishesR3FromExactR0R1R2WithoutTools(boolean countLimit)
      throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("r3-source"));
    writeReadySource(sourceRoot, "R3Source");
    String baseControllerServiceSource =
        """
        package fixture;

        import org.springframework.web.bind.annotation.GetMapping;
        import org.springframework.web.bind.annotation.RequestMapping;

        @RequestMapping("/orders")
        final class Controller {
          private final OrderService orderService = new OrderService();
          @GetMapping("/list")
          public String list() { return orderService.list(); }
        }

        final class OrderService {
          String list() { return "ok"; }
        }
        """;
    String controllerServiceSource =
        countLimit
            ? baseControllerServiceSource.replace(
                "  public String list() { return orderService.list(); }\n}",
                "  public String list() { return orderService.list(); }\n"
                    + "  @GetMapping(\"/find\")\n"
                    + "  public String find() { return \"found\"; }\n}")
            : baseControllerServiceSource;
    Files.writeString(
        sourceRoot.resolve("src/main/java/fixture/Entry.java"),
        controllerServiceSource,
        StandardCharsets.UTF_8);
    Files.writeString(
        sourceRoot.resolve("src/main/java/fixture/OrderMapper.java"),
        """
        package fixture;

        public interface OrderMapper {
          String selectOrders();
        }
        """,
        StandardCharsets.UTF_8);
    Files.createDirectories(sourceRoot.resolve("src/main/resources/fixture"));
    Files.writeString(
        sourceRoot.resolve("src/main/resources/fixture/OrderMapper.xml"),
        """
        <?xml version="1.0" encoding="UTF-8" ?>
        <mapper namespace="fixture.OrderMapper">
          <select id="selectOrders" resultType="string">
            SELECT id, name FROM orders
          </select>
        </mapper>
        """,
        StandardCharsets.UTF_8);
    String frontendSource =
        """
        <template><button @click="load">load</button></template>
        <script>
        export default {
          name: "OrdersPage",
          methods: {
            load() { return this.$http.get('/orders/list'); /* FULL_FRONTEND_FUNCTION_END */ }
          }
        };
        </script>
        """;
    String frontendPagePath = "web/src/pages/Orders.vue";
    Path frontendPage = sourceRoot.resolve(frontendPagePath);
    Files.createDirectories(frontendPage.getParent());
    Files.writeString(frontendPage, frontendSource, StandardCharsets.UTF_8);
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>r3-source</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    if (discoveryNoticeHandoff) {
      Files.createDirectories(sourceRoot.resolve("web/src/unresolved"));
      Files.writeString(sourceRoot.resolve("web/src/unresolved/DynamicPage.vue"),
          "<script>export default { methods: { load() { return fetch(`/dynamic/${this.id}`) } } }</script>");
      Files.writeString(sourceRoot.resolve("web/src/unresolved/TypedPage.ts"), "export const value: number = 1;");
    }
    Path preparationWorkspace = Files.createDirectory(physicalRoot.resolve("r3-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("r3-analysis-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "r3-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);
    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);
    SelectedSourceBasis sourceBasis = selectedSourceBasis(runStore, preparationRunId);
    AnalysisRunId r0RunId = sourceBasis.preparedSource().publication().address().runId();

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(physicalRoot, sourceRoot, sourceBasis);
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("r3-fake-toolchain"));
    Path technicalPolicySet = writeTechnicalPolicySet();
    Path collectConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            fakeToolchain.jdtInstallation(),
            technicalPolicySet,
            fakeToolchain.toolJavaHome());
    Path nodeLaunchMarker = physicalRoot.resolve("r3-node-launched.marker");
    Path nodeExecutable = physicalRoot.resolve("r3-node");
    writeMarkerScript(nodeExecutable, "node", nodeLaunchMarker);
    writeEnabledFrontendSettings(
        collectConfig,
        nodeExecutable,
        "web/src",
        "@/",
        "web/src/",
        "fixture-ui",
        "https://api.example.test",
        "/jshERP-boot",
        "",
        List.of());
    AnalysisRunRequest r1Request = collectRequestFromConfiguredRuntime(collectConfig);
    AnalysisRunReference r1;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      r1 = queueConfiguredCollectCodeRun(collectConfig, store, r1Request);
    }

    AtomicInteger javaSessionOpens = new AtomicInteger();
    AtomicInteger frontendToolRequests = new AtomicInteger();
    AtomicReference<VerifiedSourceTextDocument> r0FrontendPage = new AtomicReference<>();
    List<EntrySeed> collectedSeeds = new ArrayList<>();
    ByteArrayOutputStream collectOut = new ByteArrayOutputStream();
    ByteArrayOutputStream collectErr = new ByteArrayOutputStream();
    int collectExit =
        TechnicalAnalysisConfiguredRuntime.execute(
            collectConfig,
            "collect-code",
            List.of("--run", r1.runId().value()),
            new PrintWriter(collectOut, true, StandardCharsets.UTF_8),
            new PrintWriter(collectErr, true, StandardCharsets.UTF_8),
            environment -> {
              javaSessionOpens.incrementAndGet();
              assertThat(environment.sourceSnapshotId()).isEqualTo(sourceVersion);
              return controllerServiceSession(
                  environment,
                  "src/main/java/fixture/Entry.java",
                  controllerServiceSource,
                  collectedSeeds,
                  countLimit);
            },
            () -> {
              frontendToolRequests.incrementAndGet();
              FrontendSyntaxTool knownChain = controllerServiceFrontendTool(r0FrontendPage);
              if (!discoveryNoticeHandoff) return knownChain;
              return (input, config) -> {
                var saved = knownChain.scan(input, config);
                var actual = new org.sourceanalysis.app.analysis.discovery.frontend.NodeFrontendSyntaxTool(
                    Path.of("node"), Path.of("tools/frontend-syntax-helper/main.cjs").toAbsolutePath(),
                    java.time.Duration.ofSeconds(10), 2 * 1024 * 1024).scan(input, config);
                return new org.sourceanalysis.app.analysis.discovery.frontend.FrontendSyntaxScan(
                    actual.parsedSourcePaths(), saved.requestObservations(), actual.diagnostics(), actual.fileDispositions());
              };
            });
    assertThat(collectExit).withFailMessage("stdout=%s stderr=%s", collectOut, collectErr).isZero();
    assertThat(javaSessionOpens).hasValue(1);
    assertThat(frontendToolRequests).hasValue(1);
    assertThat(Files.exists(nodeLaunchMarker)).isFalse();
    if (countLimit) {
      assertThat(collectedSeeds)
          .extracting(EntrySeed::methodKey)
          .containsExactlyInAnyOrder("method:controller-list", "method:controller-find");
    } else {
      assertThat(collectedSeeds)
          .singleElement()
          .satisfies(seed -> assertThat(seed.methodKey()).isEqualTo("method:controller-list"));
    }

    AnalysisRunOutput r1Output;
    TechnicalRunOutput r1Technical;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      assertThat(RunStoreBootstrap.reopenAnalysisRun(store, r1.runId()).lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FINISHED);
      r1Output = RunStoreBootstrap.reopenAnalysisRunOutput(store, r1.runId()).orElseThrow();
      r1Technical = r1Output.technicalOutput();
      assertThat(r1Output.sourceRunId()).isEqualTo(r0RunId);
      assertThat(r1Technical.outputRunId()).isEqualTo(r1.runId());
      assertThat(r1Technical.selectedSourceBasis()).isEqualTo(sourceBasis);
      assertThat(r1Technical.navigation()).isNotNull();
      assertThat(r1Technical.persistence()).isNull();
    }

    Path persistenceConfig =
        writePersistenceOnlyTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            technicalPolicySet);
    ByteArrayOutputStream persistenceOut = new ByteArrayOutputStream();
    ByteArrayOutputStream persistenceErr = new ByteArrayOutputStream();
    int persistenceExit =
        TechnicalAnalysisConfiguredRuntime.execute(
            persistenceConfig,
            "analyze-persistence",
            List.of("--code-run", r1.runId().value(), "--format", "json"),
            new PrintWriter(persistenceOut, true, StandardCharsets.UTF_8),
            new PrintWriter(persistenceErr, true, StandardCharsets.UTF_8),
            environment -> {
              javaSessionOpens.incrementAndGet();
              throw new AssertionError("R2 must not initialize JDT");
            },
            () -> {
              frontendToolRequests.incrementAndGet();
              throw new AssertionError("R2 must not start Node");
            });
    assertThat(persistenceExit)
        .withFailMessage("stdout=%s stderr=%s", persistenceOut, persistenceErr)
        .isZero();
    assertThat(persistenceErr.toString(StandardCharsets.UTF_8)).isEmpty();
    JsonNode r2Envelope = JSON.readTree(persistenceOut.toString(StandardCharsets.UTF_8));
    assertThat(r2Envelope.path("schemaVersion").asText())
        .isEqualTo("source-analysis-command-result-v1");
    assertThat(r2Envelope.path("operation").asText()).isEqualTo("analyze-persistence");
    assertThat(r2Envelope.path("stage").asText()).isEqualTo("ANALYZE_PERSISTENCE");
    AnalysisRunId r2RunId = AnalysisRunId.parse(r2Envelope.path("runId").asText());
    assertThat(r2Envelope.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(r2Envelope.path("technical").path("inspectionStatus").asText())
        .isEqualTo("CHECKS_COMPLETE");
    assertThat(r2Envelope.path("technical").path("continuationStatus").asText())
        .isEqualTo("READY");
    assertThat(r2Envelope.hasNonNull("semanticReview")).isFalse();
    assertThat(r2Envelope.hasNonNull("admission")).isFalse();
    assertThat(r2Envelope.hasNonNull("contract")).isFalse();
    assertThat(r2Envelope.path("upstream").toString()).contains(r1.runId().value());
    assertThat(r2RunId).isNotEqualTo(r1.runId()).isNotEqualTo(r0RunId);

    AnalysisRunOutput r2Output;
    TechnicalRunOutput r2Technical;
    PersistenceMaterialIndex r2PersistenceIndex;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store);
      var inspection = agent.inspect(r2RunId.value());
      assertThat(inspection.analysisRun().lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FINISHED);
      r2Output = inspection.output();
      r2Technical = r2Output.technicalOutput();
      assertThat(r2Technical.outputRunId()).isEqualTo(r2RunId);
      assertThat(r2Technical.selectedSourceBasis()).isEqualTo(sourceBasis);
      assertThat(r2Technical.upstreamPublication()).isEqualTo(r1Technical.navigation());
      assertThat(r2Technical.navigation()).isEqualTo(r1Technical.navigation());
      assertThat(r2Technical.persistence().address().runId()).isEqualTo(r2RunId);

      CanonicalJsonCodec json = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, json);
      ArtifactStoreLimits limits =
          new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096);
      CanonicalAnalysisStepArtifactStore steps =
          new FileSystemCanonicalAnalysisStepArtifactStore(store, json, policies, limits);
      r2PersistenceIndex = new PersistenceMaterialReader(steps).reopen(r2Technical.persistence());
      assertThat(r2PersistenceIndex.resources())
          .anySatisfy(
              resource -> {
                assertThat(resource.resourcePath())
                    .isEqualTo("src/main/resources/fixture/OrderMapper.xml");
                assertThat(resource.rawSource()).contains("SELECT id, name FROM orders");
              });
      assertThat(r2PersistenceIndex.statements())
          .anySatisfy(
              statement -> {
                assertThat(statement.statementId()).isEqualTo("selectOrders");
                assertThat(statement.statementKind()).isEqualTo("select");
              });
      assertThat(r2PersistenceIndex.sqlAnalyses())
          .anySatisfy(
              analysis ->
                  assertThat(analysis.analysisCopy()).contains("SELECT id, name FROM orders"));
    }
    assertThat(javaSessionOpens).hasValue(1);
    assertThat(frontendToolRequests).hasValue(1);

    if (countLimit) {
      Path baseEntryEvidenceConfig =
          writeEntryEvidenceV2TechnicalConfig(
              preparationRunId,
              runStore,
              preparationWorkspace.resolve("prepared-source-archive"),
              technicalPolicySet);
      Path countLimitConfig =
          writeEntryEvidenceCapacityConfig(
              baseEntryEvidenceConfig, "entry-evidence-count-capacity.yaml", 65_536L,
              1_048_576L, 1);
      CliResult countLimitFailure =
          execute(
              countLimitConfig,
              "assemble-materials",
              "--persistence-run",
              r2RunId.value(),
              "--product",
              "entry-evidence-v2",
              "--format",
              "json");
      JsonNode failure =
          assertCapacityFailureEnvelope(
              countLimitFailure,
              3,
              1L,
              null,
              "ENTRY_EVIDENCE_ENTRY_COUNT_LIMIT_EXCEEDED");
      assertThat(failure.at("/technical/capacityFailure/actual").asInt()).isEqualTo(2);
      String failedRunId = failure.path("runId").asText();

      Map<String, String> beforeInspect = storeSnapshot(runStore);
      CliResult inspected =
          execute(countLimitConfig, "inspect", "--run", failedRunId, "--format", "json");
      JsonNode inspectedFailure =
          assertCapacityFailureEnvelope(
              inspected,
              0,
              1L,
              null,
              "ENTRY_EVIDENCE_ENTRY_COUNT_LIMIT_EXCEEDED");
      assertThat(inspectedFailure.at("/technical/capacityFailure"))
          .isEqualTo(failure.at("/technical/capacityFailure"));
      assertThat(inspectedFailure.path("lifecycleState").asText()).isEqualTo("FAILED");
      assertThat(storeSnapshot(runStore)).isEqualTo(beforeInspect);

      try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
        var independentInspection = new LocalRepositoryAnalysisAgent(store).inspect(failedRunId);
        assertThat(independentInspection.analysisRun().lifecycleState())
            .isEqualTo(AnalysisRunLifecycleState.FAILED);
        assertThat(independentInspection.output().technicalOutput().continuationStatus())
            .isEqualTo(TechnicalContinuationStatus.BLOCKED);
        assertThat(independentInspection.output().technicalOutput().entryEvidence()).isNull();
      }
      return;
    }

    Path readingMaterialsConfig =
        writeReadingMaterialsOnlyTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            technicalPolicySet);
    Files.writeString(
        readingMaterialsConfig,
        Files.readString(readingMaterialsConfig, StandardCharsets.UTF_8)
            .replace("maxPacketUtf8Bytes: 4096", "maxPacketUtf8Bytes: 16384"),
        StandardCharsets.UTF_8);
    ByteArrayOutputStream materialsOut = new ByteArrayOutputStream();
    ByteArrayOutputStream materialsErr = new ByteArrayOutputStream();
    int materialsExit =
        TechnicalAnalysisConfiguredRuntime.execute(
            readingMaterialsConfig,
            "assemble-materials",
            List.of("--persistence-run", r2RunId.value(), "--format", "json"),
            new PrintWriter(materialsOut, true, StandardCharsets.UTF_8),
            new PrintWriter(materialsErr, true, StandardCharsets.UTF_8),
            environment -> {
              javaSessionOpens.incrementAndGet();
              throw new AssertionError("R3 must reopen saved navigation without JDT");
            },
            () -> {
              frontendToolRequests.incrementAndGet();
              throw new AssertionError("R3 must reopen saved frontend output without Node");
            });
    assertThat(materialsExit)
        .withFailMessage("stdout=%s stderr=%s", materialsOut, materialsErr)
        .isZero();
    assertThat(materialsErr.toString(StandardCharsets.UTF_8)).isEmpty();
    assertThat(javaSessionOpens).hasValue(1);
    assertThat(frontendToolRequests).hasValue(1);

    JsonNode r3Envelope = JSON.readTree(materialsOut.toString(StandardCharsets.UTF_8));
    assertThat(r3Envelope.path("schemaVersion").asText())
        .isEqualTo("source-analysis-command-result-v1");
    assertThat(r3Envelope.path("operation").asText()).isEqualTo("assemble-materials");
    assertThat(r3Envelope.path("stage").asText()).isEqualTo("ASSEMBLE_MATERIALS");
    AnalysisRunId r3RunId = AnalysisRunId.parse(r3Envelope.path("runId").asText());
    assertThat(r3Envelope.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(r3Envelope.path("technical").path("inspectionStatus").asText())
        .isEqualTo("CHECKS_COMPLETE");
    assertThat(r3Envelope.path("technical").path("continuationStatus").asText())
        .isEqualTo("READY");
    assertThat(r3Envelope.hasNonNull("semanticReview")).isFalse();
    assertThat(r3Envelope.hasNonNull("admission")).isFalse();
    assertThat(r3Envelope.hasNonNull("contract")).isFalse();
    assertThat(r3Envelope.path("upstream").toString()).contains(r2RunId.value());
    assertThat(r3RunId).isNotEqualTo(r2RunId).isNotEqualTo(r1.runId()).isNotEqualTo(r0RunId);

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store);
      var r3Inspection = agent.inspect(r3RunId.value());
      assertThat(r3Inspection.analysisRun().lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FINISHED);
      AnalysisRunOutput r3Output = r3Inspection.output();
      assertThat(r3Output).isNotNull();
      assertThat(r3Output.sourceRunId()).isEqualTo(r0RunId);
      assertThat(r3Output.selectedSourceBasis()).isEqualTo(sourceBasis);

      if (businessReadingServiceTier != null) {
      // B1 consumes the actual assembled output through the saved production authentication.
      var consumer = TechnicalAnalysisConfiguredRuntime.class.getDeclaredMethod(
          "reopenBusinessReadingMaterials", Path.class, Path.class, RunStoreHandle.class,
          AnalysisRunId.class, SelectedSourceBasis.class);
      consumer.setAccessible(true);
      Object authenticated = consumer.invoke(null, readingMaterialsConfig, runStore, store, r3RunId, sourceBasis);
      var materialAccessor = authenticated.getClass().getDeclaredMethod("materials");
      materialAccessor.setAccessible(true);
      CodeReadingMaterialSet businessMaterials = (CodeReadingMaterialSet) materialAccessor.invoke(authenticated);
      assertThat(businessMaterials.header().sourceInventory().publication().address().runId()).isEqualTo(r0RunId);
      assertThat(businessMaterials.header().navigationPublication().publication().address().runId()).isEqualTo(r1.runId());
      assertThat(businessMaterials.header().persistencePublication().address().runId()).isEqualTo(r2RunId);
      assertThat(businessMaterials.packets()).isNotEmpty();
      assertThatThrownBy(() -> consumer.invoke(null, readingMaterialsConfig, runStore, store, r2RunId, sourceBasis))
          .isInstanceOf(InvocationTargetException.class);

        Path wrongProductConfiguration = writeEntryEvidenceV2TechnicalConfig(preparationRunId,
            runStore, preparationWorkspace.resolve("prepared-source-archive"), technicalPolicySet);
        CliResult wrongProductAssembly = execute(wrongProductConfiguration, "assemble-materials",
            "--persistence-run", r2RunId.value(), "--product", "entry-evidence-v2", "--format", "json");
        assertThat(wrongProductAssembly.exitCode()).as(wrongProductAssembly.stderr()).isZero();
        AnalysisRunId wrongProductRun = AnalysisRunId.parse(JSON.readTree(wrongProductAssembly.stdout()).path("runId").asText());
        FreshTechnicalBusinessCliFixture.verify(physicalRoot, runStore, preparationWorkspace,
            readingMaterialsConfig, technicalPolicySet, r3RunId, sourceBasis, businessMaterials,
            wrongProductRun, businessReadingServiceTier);
        return;
      }

      TechnicalRunOutput r3Technical = r3Output.technicalOutput();
      assertThat(r3Technical).isNotNull();
      assertThat(r3Technical.operation())
          .isEqualTo(AnalysisRunRequest.TechnicalOperation.ASSEMBLE_MATERIALS);
      assertThat(r3Technical.outputRunId()).isEqualTo(r3RunId);
      assertThat(r3Technical.upstreamPublication()).isEqualTo(r2Technical.persistence());
      assertThat(r3Technical.readinessReport()).isEqualTo(r1Technical.readinessReport());
      assertThat(r3Technical.frontendIndex()).isEqualTo(r1Technical.frontendIndex());
      assertThat(r3Technical.applicationDiscovery()).isEqualTo(r1Technical.applicationDiscovery());
      assertThat(r3Technical.navigation()).isEqualTo(r1Technical.navigation());
      assertThat(r3Technical.persistence()).isEqualTo(r2Technical.persistence());
      assertThat(r3Technical.readingMaterials()).isNotNull();
      assertThat(r3Technical.readingMaterials().address().runId()).isEqualTo(r3RunId);
      assertThat(r3Technical.readingMaterials().address().analysisStepKey())
          .isEqualTo(AnalysisStepKey.BUSINESS_FLOWS);
      assertThat(r3Technical.availableOutputs())
          .containsExactly(
              TechnicalOutputArtifactKey.JAVA_ANALYSIS_READINESS,
              TechnicalOutputArtifactKey.FRONTEND_HTTP_INDEX,
              TechnicalOutputArtifactKey.APPLICATION_DISCOVERY,
              TechnicalOutputArtifactKey.JAVA_CODE_INDEX,
              TechnicalOutputArtifactKey.PERSISTENCE_MATERIAL_INDEX,
              TechnicalOutputArtifactKey.CODE_READING_MATERIALS);

      CanonicalJsonCodec json = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, json);
      ArtifactStoreLimits limits =
          new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096);
      CanonicalAnalysisStepArtifactStore steps =
          new FileSystemCanonicalAnalysisStepArtifactStore(store, json, policies, limits);
      AnalysisRunRequest r2Request =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, r2RunId).request();
      AnalysisRunRequest r3Request =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, r3RunId).request();
      ArtifactControls r1Controls = artifactControls(r1Request);
      ArtifactControls r2Controls = artifactControls(r2Request);
      ArtifactControls r3Controls = artifactControls(r3Request);
      CanonicalArtifactPolicyRegistry sourcePolicies =
          SourceAnalysisTestPolicyRegistry.load(selectedSourcePreparationPolicySet(), json);
      CanonicalAnalysisStepArtifactStore sourceSteps =
          new FileSystemCanonicalAnalysisStepArtifactStore(store, json, sourcePolicies, limits);
      // Exercise the exact technical-support reader used by configured ontology hydration
      // against the R1/R2 artifacts just produced above.
      PersistenceMaterialIndex hydratedPersistence =
          new PersistenceMaterialReader(steps, sourceSteps)
              .reopenOntologyTechnicalSupport(
                  r2Technical.persistence(),
                  r2RunId,
                  new org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference(
                      sourceBasis.preparedSource().publication()),
                  new ApplicationDiscoveryReference(r1Technical.applicationDiscovery()),
                  new ProgramGraphsReference(r1Technical.navigation()),
                  r1Controls,
                  r2Controls,
                  sourceBasis.snapshotId().value());
      assertThat(hydratedPersistence).isEqualTo(r2PersistenceIndex);
      ArtifactControls wrongCollectionControls =
          new ArtifactControls(digest('a'), r1Controls.profileSha256(),
              r1Controls.schemaBundleSha256(), r1Controls.promptBundleSha256(),
              r1Controls.artifactPolicyRegistryRef());
      assertThat(wrongCollectionControls).isNotEqualTo(r1Controls);
      assertThatThrownBy(
              () -> new PersistenceMaterialReader(steps, sourceSteps)
                  .reopenOntologyTechnicalSupport(
                      r2Technical.persistence(), r2RunId,
                      new org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference(
                          sourceBasis.preparedSource().publication()),
                      new ApplicationDiscoveryReference(r1Technical.applicationDiscovery()),
                      new ProgramGraphsReference(r1Technical.navigation()), wrongCollectionControls,
                      r2Controls, sourceBasis.snapshotId().value()))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("PERSISTENCE_MATERIAL_INDEX_INVALID");
      assertThatThrownBy(
              () -> new PersistenceMaterialReader(steps, sourceSteps)
                  .reopenOntologyTechnicalSupport(
                      r2Technical.persistence(), r2RunId,
                      new org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference(
                          r1Technical.applicationDiscovery()),
                      new ApplicationDiscoveryReference(r1Technical.applicationDiscovery()),
                      new ProgramGraphsReference(r1Technical.navigation()), r1Controls, r2Controls,
                      sourceBasis.snapshotId().value()))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("PERSISTENCE_MATERIAL_INDEX_INVALID");
      for (String variant : List.of("unknown-descriptor", "mixed-producer", "wrong-header-source")) {
        CanonicalAnalysisStepArtifactStore projected =
            persistencePayloadVariant(steps, r2Technical.persistence(), variant);
        assertThatThrownBy(
                () -> new PersistenceMaterialReader(projected, sourceSteps)
                    .reopenOntologyTechnicalSupport(
                        r2Technical.persistence(), r2RunId,
                        new org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference(
                            sourceBasis.preparedSource().publication()),
                        new ApplicationDiscoveryReference(r1Technical.applicationDiscovery()),
                        new ProgramGraphsReference(r1Technical.navigation()), r1Controls, r2Controls,
                        sourceBasis.snapshotId().value()))
            .as(variant)
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("PERSISTENCE_MATERIAL_INDEX_INVALID");
      }
      assertThatThrownBy(
              () -> new PersistenceMaterialReader(steps, sourceSteps)
                  .reopenOntologyTechnicalSupport(
                      r2Technical.persistence(), r2RunId,
                      new org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference(
                          sourceBasis.preparedSource().publication()),
                      new ApplicationDiscoveryReference(r1Technical.applicationDiscovery()),
                      new ProgramGraphsReference(r1Technical.navigation()), r1Controls, r2Controls,
                      "snapshot:" + "0".repeat(64)))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("PERSISTENCE_MATERIAL_INDEX_INVALID");
      CanonicalModuleArtifactStore modules =
          new FileSystemCanonicalModuleArtifactStore(store, json, policies, limits);
      CodeReadingMaterialReader strictMaterialReader =
          new CodeReadingMaterialReader(modules, steps, sourceSteps);
      CodeReadingMaterialSet readingMaterials =
          strictMaterialReader.reopenTechnical(
              r3Technical.readingMaterials(),
              r3RunId,
              sourceBasis,
              new ApplicationDiscoveryReference(r1Technical.applicationDiscovery()),
              new ProgramGraphsReference(r1Technical.navigation()),
              r2Technical.persistence(),
              r1Controls,
              r2Controls,
              r3Controls);
      assertThat(readingMaterials.header().sourceInventory().publication())
          .isEqualTo(sourceBasis.preparedSource().publication());
      assertThat(readingMaterials.header().frontendPublication())
          .isEqualTo(r1Technical.frontendIndex());
      assertThat(readingMaterials.header().navigationPublication())
          .isEqualTo(new ProgramGraphsReference(r1Technical.navigation()));
      assertThat(readingMaterials.header().persistencePublication())
          .isEqualTo(r2Technical.persistence());
      assertThat(readingMaterials.header().sourceSnapshotId()).isEqualTo(sourceVersion);
      SelectedSourceBasis wrongR0Basis =
          new SelectedSourceBasis(
              SelectedSourceBasis.Kind.PREPARED_V1,
              sourceBasis.preparedSource(),
              null,
              sourceBasis.snapshotId(),
              digest('e'));
      assertThatThrownBy(
              () ->
                  strictMaterialReader.reopenTechnical(
                      r3Technical.readingMaterials(),
                      r3RunId,
                      wrongR0Basis,
                      new ApplicationDiscoveryReference(r1Technical.applicationDiscovery()),
                      new ProgramGraphsReference(r1Technical.navigation()),
                      r2Technical.persistence(),
                      r1Controls,
                      r2Controls,
                      r3Controls))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("CODE_READING_MATERIAL_SET_INVALID");
      assertThat(readingMaterials.packets())
          .singleElement()
          .satisfies(
              packet -> {
                assertThat(packet.entries())
                    .singleElement()
                    .satisfies(
                        entry -> assertThat(entry.methodKey()).isEqualTo("method:controller-list"));
                assertThat(packet.frontendSelection().requestUses())
                    .singleElement()
                    .satisfies(
                        use -> {
                          assertThat(use.entryId()).isEqualTo(packet.entries().get(0).entryId());
                          assertThat(use.requestId()).isEqualTo("request:orders-list");
                          assertThat(use.instanceKey()).isEqualTo("OrdersPage");
                          assertThat(use.request().resolvedPath()).isEqualTo("/orders/list");
                          assertThat(use.entryLink().resolution())
                              .isEqualTo(FrontendEntryLinkRecord.Resolution.MATCHED_UNIQUE);
                        });
              });
      CodeReadingMaterialSet.Packet packet = readingMaterials.packets().get(0);
      assertThat(readingMaterials.coverage())
          .singleElement()
          .satisfies(
              coverage -> {
                assertThat(coverage.entryId()).isEqualTo(packet.entries().get(0).entryId());
                assertThat(coverage.packetIds()).containsExactly(packet.packetId());
                assertThat(coverage.status())
                    .isEqualTo(CodeReadingMaterialSet.CoverageStatus.COLLECTED);
              });
      assertThat(readingMaterials.frontendCoverage())
          .singleElement()
          .satisfies(
              coverage ->
                  assertThat(coverage.status())
                      .isEqualTo(CodeReadingMaterialSet.FrontendCoverage.Status.SELECTED));

      FrontendHttpIndexModulePublisher frontendPublisher =
          new FrontendHttpIndexModulePublisher(modules);
      FrontendHttpIndex frontend =
          frontendPublisher.reopen(
              r1Technical.frontendIndex(), r1.runId(), sourceBasis, r1Controls);
      assertThat(frontend.status()).isEqualTo(FrontendHttpIndex.Status.ENABLED);
      assertThat(frontend.files())
          .anySatisfy(file -> assertThat(file.path()).isEqualTo(frontendPagePath));
      assertThat(frontend.requests())
          .singleElement()
          .satisfies(
              request -> {
                assertThat(request.pagePath()).isEqualTo(frontendPagePath);
                assertThat(request.instanceKey()).isEqualTo("OrdersPage");
                assertThat(request.httpMethod()).isEqualTo("GET");
                assertThat(request.resolvedPath()).isEqualTo("/orders/list");
                assertThat(request.wrapperPath())
                    .singleElement()
                    .satisfies(
                        wrapper -> {
                          assertThat(wrapper.sourcePath()).isEqualTo(frontendPagePath);
                          assertThat(wrapper.sourceSha256())
                              .isEqualTo(r0FrontendPage.get().sha256().value());
                          assertThat(wrapper.sourceUnitKind())
                              .isEqualTo(FrontendWrapperCall.SourceUnitKind.FUNCTION);
                          assertThat(wrapper.sourceUnitRange().startOffsetUtf16())
                              .isLessThanOrEqualTo(wrapper.callRange().startOffsetUtf16());
                          assertThat(
                                  wrapper.sourceUnitRange().startOffsetUtf16()
                                      + wrapper.sourceUnitRange().lengthUtf16())
                              .isGreaterThanOrEqualTo(
                                  wrapper.callRange().startOffsetUtf16()
                                      + wrapper.callRange().lengthUtf16());
                        });
              });
      JavaCodeIndex reopenedJavaIndex =
          new JavaCodeIndexReader(steps)
              .reopen(new ProgramGraphsReference(r1Technical.navigation()));
      String entryId =
          reopenedJavaIndex.entries().stream()
              .filter(entry -> entry.seed().methodKey().equals("method:controller-list"))
              .map(entry -> entry.seed().entryId())
              .findFirst()
              .orElseThrow();
      assertThat(frontend.entryLinks())
          .singleElement()
          .satisfies(
              link -> {
                assertThat(link.requestId()).isEqualTo("request:orders-list");
                assertThat(link.resolution())
                    .isEqualTo(FrontendEntryLinkRecord.Resolution.MATCHED_UNIQUE);
                assertThat(link.entryIds()).containsExactly(ArtifactId.parse(entryId));
              });
      VerifiedSourceTextDocument pageFromR0 = r0FrontendPage.get();
      assertThat(pageFromR0).isNotNull();
      String r0PageText =
          new String(pageFromR0.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      CodeReadingMaterialSet.FrontendRequestUse use =
          packet.frontendSelection().requestUses().get(0);
      FrontendSourceUnits.Unit selectedUnit =
          packet.frontendSelection().sourceUnits().stream()
              .filter(unit -> unit.sourceUnitId().equals(use.sourceUnitId()))
              .findFirst()
              .orElseThrow();
      FrontendWrapperCall pageWrapper = frontend.requests().get(0).wrapperPath().get(0);
      int unitStart = pageWrapper.sourceUnitRange().startOffsetUtf16();
      int unitEnd = unitStart + pageWrapper.sourceUnitRange().lengthUtf16();
      assertThat(selectedUnit.path()).isEqualTo(pageFromR0.path());
      assertThat(selectedUnit.sourceSha256()).isEqualTo(pageFromR0.sha256().value());
      assertThat(selectedUnit.sourceUnitRange()).isEqualTo(pageWrapper.sourceUnitRange());
      assertThat(selectedUnit.sourceUnitKind())
          .isEqualTo(FrontendWrapperCall.SourceUnitKind.FUNCTION);
      assertThat(selectedUnit.text()).isEqualTo(r0PageText.substring(unitStart, unitEnd));
      assertThat(selectedUnit.text()).contains("FULL_FRONTEND_FUNCTION_END");
      assertThat(CodeReadingMaterialMarkdown.renderPacket(packet)).contains(selectedUnit.text());

      assertThat(new PersistenceMaterialReader(steps).reopen(r3Technical.persistence()))
          .isEqualTo(r2PersistenceIndex);
    }

    Map<String, String> beforeWrongPredecessor = storeSnapshot(runStore);
    ByteArrayOutputStream wrongPredecessorOut = new ByteArrayOutputStream();
    ByteArrayOutputStream wrongPredecessorErr = new ByteArrayOutputStream();
    int wrongPredecessorExit =
        TechnicalAnalysisConfiguredRuntime.execute(
            readingMaterialsConfig,
            "assemble-materials",
            List.of("--persistence-run", r1.runId().value()),
            new PrintWriter(wrongPredecessorOut, true, StandardCharsets.UTF_8),
            new PrintWriter(wrongPredecessorErr, true, StandardCharsets.UTF_8),
            environment -> {
              javaSessionOpens.incrementAndGet();
              throw new AssertionError("wrong predecessor must fail before JDT");
            },
            () -> {
              frontendToolRequests.incrementAndGet();
              throw new AssertionError("wrong predecessor must fail before Node");
            });
    assertThat(wrongPredecessorExit).isEqualTo(2);
    assertThat(wrongPredecessorErr.toString(StandardCharsets.UTF_8))
        .contains("TECHNICAL_UPSTREAM_NOT_READY")
        .doesNotContain("TECHNICAL_CONFIGURATION_INVALID", "TECHNICAL_EXECUTION_NOT_CONNECTED");
    assertThat(wrongPredecessorOut.toString(StandardCharsets.UTF_8)).isEmpty();
    assertThat(storeSnapshot(runStore)).isEqualTo(beforeWrongPredecessor);
    assertThat(javaSessionOpens).hasValue(1);
    assertThat(frontendToolRequests).hasValue(1);

    Map<String, String> beforeCompletedQueries = storeSnapshot(runStore);
    for (AnalysisRunId completedRun : List.of(r1.runId(), r2RunId, r3RunId)) {
      CliResult inspected =
          executeConfiguredQueryWithoutTools(
              readingMaterialsConfig,
              "inspect",
              completedRun.value(),
              null,
              javaSessionOpens,
              frontendToolRequests);
      assertThat(inspected.exitCode())
          .withFailMessage("inspect run=%s stderr=%s", completedRun, inspected.stderr())
          .isZero();
      assertThat(inspected.stderr()).isEmpty();
      assertThat(inspected.stdout())
          .contains(
              "runId=" + completedRun.value(), "lifecycle=FINISHED", "continuationStatus=READY");
    }
    CliResult r1FrontendArtifact =
        executeConfiguredQueryWithoutTools(
            readingMaterialsConfig,
            "artifact",
            r1.runId().value(),
            "FRONTEND_HTTP_INDEX",
            javaSessionOpens,
            frontendToolRequests);
    assertThat(r1FrontendArtifact.exitCode())
        .withFailMessage("R1 artifact stderr=%s", r1FrontendArtifact.stderr())
        .isZero();
    assertThat(r1FrontendArtifact.stderr()).isEmpty();
    assertThat(r1FrontendArtifact.stdout())
        .contains("frontend-http-index-v1", "request:orders-list");

    CliResult r2PersistenceArtifact =
        executeConfiguredQueryWithoutTools(
            readingMaterialsConfig,
            "artifact",
            r2RunId.value(),
            "PERSISTENCE_MATERIAL_INDEX",
            javaSessionOpens,
            frontendToolRequests);
    assertThat(r2PersistenceArtifact.exitCode())
        .withFailMessage("R2 artifact stderr=%s", r2PersistenceArtifact.stderr())
        .isZero();
    assertThat(r2PersistenceArtifact.stderr()).isEmpty();
    assertThat(r2PersistenceArtifact.stdout()).contains("persistence-material-index-v1");

    CliResult r3MaterialsArtifact =
        executeConfiguredQueryWithoutTools(
            readingMaterialsConfig,
            "artifact",
            r3RunId.value(),
            "CODE_READING_MATERIALS_V2",
            javaSessionOpens,
            frontendToolRequests);
    assertThat(r3MaterialsArtifact.exitCode())
        .withFailMessage("R3 artifact stderr=%s", r3MaterialsArtifact.stderr())
        .isZero();
    assertThat(r3MaterialsArtifact.stderr()).isEmpty();
    assertThat(r3MaterialsArtifact.stdout())
        .contains(
            "code-reading-material-set-v2",
            "request:orders-list",
            "OrdersPage",
            "FULL_FRONTEND_FUNCTION_END");
    Path markdownOutput = physicalRoot.resolve("r3-code-reading-materials.md");
    CliResult renderedMarkdown =
        execute(
            readingMaterialsConfig,
            "artifact",
            "--run",
            r3RunId.value(),
            "--key",
            "CODE_READING_MATERIALS_V2",
            "--max-bytes",
            "65536",
            "--format",
            "markdown",
            "--output",
            markdownOutput.toString());
    assertThat(renderedMarkdown.exitCode())
        .withFailMessage(
            "markdown stdout=%s stderr=%s", renderedMarkdown.stdout(), renderedMarkdown.stderr())
        .isZero();
    assertThat(renderedMarkdown.stderr()).isEmpty();
    assertThat(renderedMarkdown.stdout()).contains("artifactOutput=" + markdownOutput);
    assertThat(Files.readString(markdownOutput, StandardCharsets.UTF_8))
        .contains(
            "request:orders-list",
            "src/main/resources/fixture/OrderMapper.xml",
            "SELECT id, name FROM orders",
            "### Mapper XML",
            "### SQL analysis copies");
    assertThat(storeSnapshot(runStore)).isEqualTo(beforeCompletedQueries);
    assertThat(javaSessionOpens).hasValue(1);
    assertThat(frontendToolRequests).hasValue(1);
    assertThat(Files.exists(nodeLaunchMarker)).isFalse();

    Path entryEvidenceConfig =
        writeEntryEvidenceV2TechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            technicalPolicySet);
    ByteArrayOutputStream entryEvidenceOut = new ByteArrayOutputStream();
    ByteArrayOutputStream entryEvidenceErr = new ByteArrayOutputStream();
    int entryEvidenceExit =
        TechnicalAnalysisConfiguredRuntime.execute(
            entryEvidenceConfig,
            "assemble-materials",
            List.of(
                "--persistence-run",
                r2RunId.value(),
                "--product",
                "entry-evidence-v2"),
            new PrintWriter(entryEvidenceOut, true, StandardCharsets.UTF_8),
            new PrintWriter(entryEvidenceErr, true, StandardCharsets.UTF_8),
            environment -> {
              javaSessionOpens.incrementAndGet();
              throw new AssertionError("v2 R3 must reopen saved navigation without JDT");
            },
            () -> {
              frontendToolRequests.incrementAndGet();
              throw new AssertionError("v2 R3 must reopen saved frontend output without Node");
            });
    assertThat(entryEvidenceExit)
        .withFailMessage(
            "v2 stdout=%s stderr=%s", entryEvidenceOut, entryEvidenceErr)
        .isZero();
    assertThat(entryEvidenceErr.toString(StandardCharsets.UTF_8)).isEmpty();
    assertThat(javaSessionOpens).hasValue(1);
    assertThat(frontendToolRequests).hasValue(1);

    JsonNode entryEvidenceEnvelope =
        JSON.readTree(entryEvidenceOut.toString(StandardCharsets.UTF_8));
    assertThat(entryEvidenceEnvelope.path("operation").asText())
        .isEqualTo("ASSEMBLE_MATERIALS");
    assertThat(entryEvidenceEnvelope.path("resultStatus").asText()).isEqualTo("COMPLETED");
    AnalysisRunId entryEvidenceRunId =
        AnalysisRunId.parse(entryEvidenceEnvelope.path("runId").asText());
    assertThat(entryEvidenceRunId)
        .isNotEqualTo(r3RunId)
        .isNotEqualTo(r2RunId)
        .isNotEqualTo(r1.runId())
        .isNotEqualTo(r0RunId);
    List<String> envelopeOutputNames = new ArrayList<>();
    entryEvidenceEnvelope
        .path("availableOutputs")
        .forEach(value -> envelopeOutputNames.add(value.asText()));
    assertThat(envelopeOutputNames)
        .contains("ENTRY_EVIDENCE", "ENTRY_EVIDENCE_INDEX", "FRONTEND_EVIDENCE_COVERAGE")
        .doesNotContain("CODE_READING_MATERIALS");

    Path semanticEntryConfig = physicalRoot.resolve("semantic-entry-evidence.yaml");
    Files.writeString(semanticEntryConfig, Files.readString(entryEvidenceConfig)
        .replace("technical-analysis-config-v3", "technical-analysis-config-with-entry-evidence"));
    CliResult semanticAssembly = execute(semanticEntryConfig, "assemble-materials", "--persistence-run",
        r2RunId.value(), "--product", "entry-evidence", "--format", "json");
    assertThat(semanticAssembly.exitCode()).withFailMessage("%s", semanticAssembly.stderr()).isZero();
    String semanticRun = JSON.readTree(semanticAssembly.stdout()).path("runId").asText();
    assertThat(semanticRun).isNotEqualTo(entryEvidenceRunId.value());
    CliResult semanticIndex = executeOntologyFresh(physicalRoot, semanticEntryConfig, Map.of(),
        "artifact", "--run", semanticRun,
        "--key", "ENTRY_EVIDENCE_INDEX", "--max-bytes", "65536");
    assertThat(semanticIndex.exitCode()).withFailMessage("%s", semanticIndex.stderr()).isZero();
    var semanticDirectory = JSON.readTree(semanticIndex.stdout());
    assertThat(semanticDirectory.path("schemaVersion").asText())
        .isEqualTo("entry-evidence-index-with-frontend-request-context");
    String semanticEntryId = semanticDirectory.at("/entries/0/entryId").asText();
    CliResult semanticEntry = execute(semanticEntryConfig, "artifact", "--run", semanticRun,
        "--key", "ENTRY_EVIDENCE", "--entry-id", semanticEntryId, "--max-bytes", "65536");
    assertThat(semanticEntry.exitCode()).withFailMessage("%s", semanticEntry.stderr()).isZero();
    CliResult originalEntry = execute(entryEvidenceConfig, "artifact", "--run", entryEvidenceRunId.value(),
        "--key", "ENTRY_EVIDENCE", "--entry-id", semanticEntryId, "--max-bytes", "65536");
    assertThat(originalEntry.exitCode()).withFailMessage("%s", originalEntry.stderr()).isZero();
    var semanticEntryJson = (ObjectNode) JSON.readTree(semanticEntry.stdout());
    var originalEntryJson = (ObjectNode) JSON.readTree(originalEntry.stdout());
    assertThat(semanticEntryJson.path("schemaVersion").asText())
        .isEqualTo("entry-evidence-with-frontend-request-context");
    assertThat(originalEntryJson.path("schemaVersion").asText()).isEqualTo("entry-evidence-v2");
    ObjectNode semanticHeader = (ObjectNode) semanticEntryJson.path("header");
    ObjectNode legacyHeader = (ObjectNode) originalEntryJson.path("header");
    assertThat(legacyHeader.has("v2PageContextCount")).isTrue();
    assertThat(legacyHeader.has("frontendPageContextCount")).isFalse();
    assertThat(semanticHeader.has("frontendPageContextCount")).isTrue();
    assertThat(semanticHeader.has("v2PageContextCount")).isFalse();
    semanticHeader.set("v2PageContextCount", semanticHeader.remove("frontendPageContextCount"));
    semanticEntryJson.remove(List.of("schemaVersion", "producer", "artifactId"));
    originalEntryJson.remove(List.of("schemaVersion", "producer", "artifactId"));
    assertThat(semanticEntryJson).isEqualTo(originalEntryJson);
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunId owner = AnalysisRunId.parse(semanticRun);
      var savedRequest = RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, owner).request();
      var semanticOutput = RunStoreBootstrap.reopenAnalysisRunOutput(store, owner).orElseThrow().technicalOutput();
      var semanticPolicies = EntryEvidenceContract.frontendContextPolicies(new CanonicalJsonCodec());
      var semanticModules = new FileSystemCanonicalModuleArtifactStore(store, new CanonicalJsonCodec(),
          semanticPolicies, new ArtifactStoreLimits(128, 1_048_576L, 16_777_216L, 4096));
      var semanticSteps = new FileSystemCanonicalAnalysisStepArtifactStore(store, new CanonicalJsonCodec(),
          semanticPolicies, new ArtifactStoreLimits(128, 1_048_576L, 16_777_216L, 4096));
      var adapter = new OntologyMaterialAdapter(semanticModules, semanticSteps, () -> sourceBasis);
      var material = new OntologyMaterialInput(semanticOutput.entryEvidence(), owner, sourceBasis,
          artifactControls(savedRequest), EntryEvidenceContract.FRONTEND_CONTEXT_ENTRY_SCHEMA);
      assertThat(adapter.reopen(material).entries()).containsKey(semanticEntryId);
      var reader = new EntryEvidenceReader(semanticModules, semanticSteps);
      assertThatThrownBy(() -> reader.reopenV2(semanticOutput.entryEvidence(), owner, sourceBasis,
          artifactControls(savedRequest))).hasMessage("ENTRY_EVIDENCE_READER_INVALID");
    }

    assertThat(execute(entryEvidenceConfig, "assemble-materials", "--persistence-run",
        r2RunId.value(), "--product", "entry-evidence").exitCode()).isNotZero();
    assertThat(execute(semanticEntryConfig, "assemble-materials", "--persistence-run",
        r2RunId.value(), "--product", "entry-evidence-v2").exitCode()).isNotZero();

    // A second valid R2 on the same R0/R1 is not the R2 named by this Step05.
    ByteArrayOutputStream alternateR2Out = new ByteArrayOutputStream();
    ByteArrayOutputStream alternateR2Err = new ByteArrayOutputStream();
    int alternateR2Exit = TechnicalAnalysisConfiguredRuntime.execute(
        persistenceConfig, "analyze-persistence", List.of("--code-run", r1.runId().value(), "--format", "json"),
        new PrintWriter(alternateR2Out, true, StandardCharsets.UTF_8),
        new PrintWriter(alternateR2Err, true, StandardCharsets.UTF_8),
        environment -> { throw new AssertionError("alternate R2 must not initialize JDT"); },
        () -> { throw new AssertionError("alternate R2 must not start Node"); });
    assertThat(alternateR2Exit).withFailMessage("%s", alternateR2Err).isZero();
    AnalysisRunId alternateR2RunId = AnalysisRunId.parse(
        JSON.readTree(alternateR2Out.toString(StandardCharsets.UTF_8)).path("runId").asText());
    assertThat(alternateR2RunId).isNotEqualTo(r2RunId);

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunOutput entryEvidenceOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, entryEvidenceRunId).orElseThrow();
      AnalysisRunRequest entryEvidenceRequest =
          RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, entryEvidenceRunId).request();
      TechnicalRunOutput entryEvidenceTechnical = entryEvidenceOutput.technicalOutput();
      assertThat(entryEvidenceOutput.sourceRunId()).isEqualTo(r0RunId);
      assertThat(entryEvidenceOutput.selectedSourceBasis()).isEqualTo(sourceBasis);
      assertThat(entryEvidenceTechnical).isNotNull();
      assertThat(entryEvidenceTechnical.outputRunId()).isEqualTo(entryEvidenceRunId);
      assertThat(entryEvidenceTechnical.upstreamPublication())
          .isEqualTo(r2Technical.persistence());
      assertThat(entryEvidenceTechnical.readingMaterials()).isNull();

      Object entryEvidenceMember =
          requiredNoArgMember(entryEvidenceTechnical, "entryEvidence");
      assertThat(entryEvidenceMember)
          .as("TechnicalRunOutput.entryEvidence() must be the v2 Step05 publication")
          .isInstanceOf(AnalysisStepPublicationReference.class);
      AnalysisStepPublicationReference entryEvidencePublication =
          (AnalysisStepPublicationReference) entryEvidenceMember;
      assertThat(entryEvidencePublication.address().runId()).isEqualTo(entryEvidenceRunId);
      assertThat(entryEvidencePublication.address().analysisStepKey())
          .isEqualTo(AnalysisStepKey.BUSINESS_FLOWS);
      List<String> availableOutputNames =
          entryEvidenceTechnical.availableOutputs().stream().map(String::valueOf).toList();
      assertThat(availableOutputNames)
          .contains("ENTRY_EVIDENCE", "ENTRY_EVIDENCE_INDEX", "FRONTEND_EVIDENCE_COVERAGE")
          .doesNotContain("CODE_READING_MATERIALS");

      AnalysisRunRequest.TechnicalAnalysisInputs entryEvidenceInputs =
          entryEvidenceRequest.technicalAnalysisInputs();
      assertThat(entryEvidenceRequest.selectedSourceBasis()).isEqualTo(sourceBasis);
      assertThat(entryEvidenceInputs.upstreamPublication())
          .isEqualTo(r2Technical.persistence());
      CanonicalJsonCodec json = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, json);
      assertThat(entryEvidenceInputs.artifactPolicyRegistryRef().artifactId())
          .isEqualTo(policies.reference().artifactId());
      assertThat(entryEvidenceInputs.artifactPolicyRegistryRef().sha256())
          .isEqualTo(policies.reference().sha256());
      Object materialProduct = requiredNoArgMember(entryEvidenceInputs, "materialProduct");
      assertThat(String.valueOf(materialProduct)).isEqualTo("ENTRY_EVIDENCE_V2");
      Object entryEvidenceProfile =
          requiredNoArgMember(entryEvidenceInputs, "entryEvidenceProfile");
      assertThat(requiredNoArgMember(entryEvidenceProfile, "maxEntryUtf8Bytes"))
          .isEqualTo(65_536L);
      assertThat(requiredNoArgMember(entryEvidenceProfile, "maxPublicationUtf8Bytes"))
          .isEqualTo(1_048_576L);
      assertThat(requiredNoArgMember(entryEvidenceProfile, "maxEntries")).isEqualTo(64);

      ArtifactStoreLimits limits =
          new ArtifactStoreLimits(64, 256L * 1024L * 1024L, 512L * 1024L * 1024L, 4_096);
      CanonicalAnalysisStepArtifactStore steps =
          new FileSystemCanonicalAnalysisStepArtifactStore(store, json, policies, limits);
      CanonicalModuleArtifactStore modules =
          new FileSystemCanonicalModuleArtifactStore(store, json, policies, limits);
      ArtifactControls entryEvidenceControls = artifactControls(entryEvidenceRequest);
      EntryEvidenceReader reader = new EntryEvidenceReader(modules, steps);
      EntryEvidenceReader.Directory directory =
          reader.reopenV2(
              entryEvidencePublication,
              entryEvidenceRunId,
              sourceBasis,
              entryEvidenceControls);
      JsonNode index =
          JSON.readTree(
              new String(
                  directory.indexCanonicalJson().copyToByteArray(), StandardCharsets.UTF_8));
      assertThat(index.path("schemaVersion").asText())
          .isEqualTo(EntryEvidenceContract.V2_INDEX_SCHEMA);
      assertThat(index.path("producer").asText()).isEqualTo(EntryEvidenceContract.V2_PRODUCER);
      assertThat(index.path("header").path("sourceBasis")).isNotEmpty();
      assertThat(index.path("header").path("v2PageContextCount").asInt()).isEqualTo(1);
      assertThat(index.path("entries")).hasSize(1);
      String entryId = index.path("entries").get(0).path("entryId").asText();
      assertThat(entryId).isEqualTo(collectedSeeds.get(0).entryId());
      assertThat(index.path("entries").get(0).path("file").asText())
          .isEqualTo(EntryEvidenceContract.entryFileName(entryId));
      assertThat(directory.entries()).hasSize(1);
      JsonNode entryDocument =
          JSON.readTree(
              new String(
                  directory.entries().get(0).canonicalJson().copyToByteArray(),
                  StandardCharsets.UTF_8));
      assertThat(entryDocument.path("schemaVersion").asText())
          .isEqualTo(EntryEvidenceContract.V2_ENTRY_SCHEMA);
      assertThat(entryDocument.path("producer").asText())
          .isEqualTo(EntryEvidenceContract.V2_PRODUCER);
      assertThat(entryDocument.path("entryId").asText()).isEqualTo(entryId);
      assertThat(entryDocument.path("sourceBasis"))
          .isEqualTo(index.path("header").path("sourceBasis"));
      assertThat(entryDocument.path("upstream").path("applicationDiscovery")).isNotEmpty();
      assertThat(entryDocument.path("upstream").path("navigationPublication")).isNotEmpty();
      assertThat(entryDocument.path("upstream").path("persistencePublication")).isNotEmpty();
      assertThat(entryDocument.path("upstream").path("frontendPublication")).isNotEmpty();
      assertThat(entryDocument.path("java").path("methods"))
          .anySatisfy(
              method -> {
                assertThat(method.path("bodyPresent").asBoolean()).isTrue();
                assertThat(method.path("source").path("text").asText())
                    .contains("return orderService.list();");
              });
      assertThat(entryDocument.path("persistence").path("bindings")).isEmpty();
      assertThat(entryDocument.path("persistence").path("statements")).isEmpty();
      assertThat(entryDocument.path("persistence").path("resources")).isEmpty();
      assertThat(entryDocument.path("persistence").path("sqlAnalyses")).isEmpty();

      JsonNode frontend = entryDocument.path("frontend");
      assertThat(frontend.path("requestUses")).hasSize(1);
      JsonNode requestUse = frontend.path("requestUses").get(0);
      assertThat(requestUse.path("request").path("requestId").asText())
          .isEqualTo("request:orders-list");
      assertThat(requestUse.path("resolution").asText()).isEqualTo("MATCHED_UNIQUE");
      assertThat(requestUse.path("pageContexts")).hasSize(1);
      String contextId = requestUse.path("pageContexts").get(0).asText();
      assertThat(frontend.path("pageContexts")).hasSize(1);
      JsonNode pageContext = frontend.path("pageContexts").get(0);
      assertThat(pageContext.path("contextId").asText()).isEqualTo(contextId);
      assertThat(pageContext.path("pagePath").asText()).isEqualTo(frontendPagePath);
      assertThat(pageContext.path("sourceSha256").asText())
          .isEqualTo(r0FrontendPage.get().sha256().value());
      assertThat(pageContext.path("instanceKey").asText()).isEqualTo("OrdersPage");
      List<String> pageContextRequestIds = new ArrayList<>();
      pageContext
          .path("requestIds")
          .forEach(value -> pageContextRequestIds.add(value.asText()));
      assertThat(pageContextRequestIds).contains("request:orders-list");
      JsonNode savedFileUnit = onlyFrontendUnitOfKind(frontend.path("units"), "FILE_FALLBACK");
      assertFullFrontendFileUnit(
          savedFileUnit, frontendPagePath, r0FrontendPage.get().sha256().value(), frontendSource);
      JsonNode contextFileUnit =
          onlyFrontendUnitOfKind(pageContext.path("sourceUnits"), "FILE_FALLBACK");
      assertFrontendFileUnitMetadata(
          contextFileUnit,
          frontendPagePath,
          r0FrontendPage.get().sha256().value(),
          frontendSource);
      assertThat(contextFileUnit.path("unitRef").asText())
          .isEqualTo(savedFileUnit.path("sourceUnitId").asText());
      assertThat(requestUse.path("sourceUnitIds").isArray()).isTrue();

      String coverageJsonl =
          new String(
              directory.frontendCoverageCanonicalJsonl().copyToByteArray(),
              StandardCharsets.UTF_8);
      List<JsonNode> coverageRecords = new ArrayList<>();
      for (String line : coverageJsonl.lines().toList()) {
        coverageRecords.add(JSON.readTree(line));
      }
      JsonNode requestCoverage =
          coverageRecords.stream()
              .filter(record -> "REQUEST_COVERAGE".equals(record.path("recordType").asText()))
              .map(record -> record.path("payload"))
              .filter(payload -> "request:orders-list".equals(payload.path("requestId").asText()))
              .findFirst()
              .orElseThrow();
      List<String> requestCoverageContexts = new ArrayList<>();
      requestCoverage
          .path("pageContexts")
          .forEach(value -> requestCoverageContexts.add(value.asText()));
      assertThat(requestCoverageContexts).contains(contextId);
      assertFrontendFileUnitMetadataOrFull(
          onlyFrontendUnitOfKind(requestCoverage.path("units"), "FILE_FALLBACK"),
          frontendPagePath,
          r0FrontendPage.get().sha256().value(),
          frontendSource);
      JsonNode contextCoverage =
          coverageRecords.stream()
              .filter(
                  record ->
                      "PAGE_CONTEXT_COVERAGE".equals(record.path("recordType").asText())
                          && contextId.equals(record.path("payload").path("contextId").asText()))
              .map(record -> record.path("payload"))
              .findFirst()
              .orElseThrow();
      List<String> contextCoverageEntries = new ArrayList<>();
      contextCoverage
          .path("includedEntryIds")
          .forEach(value -> contextCoverageEntries.add(value.asText()));
      assertThat(contextCoverageEntries).contains(entryId);
      assertFrontendFileUnitMetadataOrFull(
          onlyFrontendUnitOfKind(contextCoverage.path("units"), "FILE_FALLBACK"),
          frontendPagePath,
          r0FrontendPage.get().sha256().value(),
          frontendSource);

      OntologyMaterialAdapter adapter =
          new OntologyMaterialAdapter(modules, steps, () -> sourceBasis);
      var corpus =
          adapter.reopen(
              new OntologyMaterialInput(
                  entryEvidencePublication,
                  entryEvidenceRunId,
                  sourceBasis,
                  entryEvidenceControls,
                  EntryEvidenceContract.V2_ENTRY_SCHEMA));
      assertThat(corpus.entryIds()).containsExactly(entryId);
      assertThat(corpus.entry(entryId)).isEqualTo(entryDocument);


      CanonicalArtifactPolicyRegistry sourcePolicies =
          SourceAnalysisTestPolicyRegistry.load(selectedSourcePreparationPolicySet(), json);
      CanonicalAnalysisStepArtifactStore sourceSteps =
          new FileSystemCanonicalAnalysisStepArtifactStore(store, json, sourcePolicies, limits);
      CanonicalModuleArtifactStore sourceModules =
          new FileSystemCanonicalModuleArtifactStore(store, json, sourcePolicies, limits);
      Path preparedArchive = preparationWorkspace.resolve("prepared-source-archive");
      var sourceReader = new org.sourceanalysis.app.analysis.inventory.SourcePreparationReader(
          sourceModules, sourceSteps,
          new org.sourceanalysis.app.capture.preparation.PreparedSourceArchive(preparedArchive));
      Class<?> storesType = Class.forName(OntologyConfiguredRuntime.class.getName() + "$OpenedStores");
      var storesConstructor = storesType.getDeclaredConstructors()[0];
      storesConstructor.setAccessible(true);
      AtomicInteger navigationReopens = new AtomicInteger();
      AtomicInteger persistenceReopens = new AtomicInteger();
      AtomicInteger discoveryReopens = new AtomicInteger();
      AtomicInteger sourceReopens = new AtomicInteger();
      CanonicalAnalysisStepArtifactStore countedSteps = new CanonicalAnalysisStepArtifactStore() {
        @Override
        public InstalledAnalysisStepPublication install(AnalysisStepInstallRequest request) {
          throw new AssertionError("hydration must not install publications");
        }

        @Override
        public ReopenedAnalysisStepPublication reopen(AnalysisStepPublicationReference reference) {
          if (reference.equals(r1Technical.navigation())) navigationReopens.incrementAndGet();
          if (reference.equals(r2Technical.persistence())) persistenceReopens.incrementAndGet();
          if (reference.equals(r1Technical.applicationDiscovery())) discoveryReopens.incrementAndGet();
          return steps.reopen(reference);
        }
      };
      CanonicalAnalysisStepArtifactStore countedSourceSteps = new CanonicalAnalysisStepArtifactStore() {
        @Override
        public InstalledAnalysisStepPublication install(AnalysisStepInstallRequest request) {
          throw new AssertionError("hydration must not install publications");
        }

        @Override
        public ReopenedAnalysisStepPublication reopen(AnalysisStepPublicationReference reference) {
          sourceReopens.incrementAndGet();
          return sourceSteps.reopen(reference);
        }
      };
      Object ontologyStores = storesConstructor.newInstance(
          store, preparedArchive, policies, policies, sourcePolicies, policies,
          modules, countedSteps, countedSteps, sourceModules, countedSourceSteps, modules, new LinkedHashMap<>());
      Method hydrate = OntologyConfiguredRuntime.class.getDeclaredMethod(
          "hydrateTechnicalSupport", ProgramGraphsReference.class,
          AnalysisStepPublicationReference.class, SelectedSourceBasis.class,
          AnalysisStepPublicationReference.class,
          org.sourceanalysis.app.analysis.inventory.SourcePreparationReader.class,
          storesType, org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus.class);
      hydrate.setAccessible(true);
      var hydrated = (org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus)
          invokePrivate(hydrate, null, new ProgramGraphsReference(r1Technical.navigation()),
              r2Technical.persistence(), sourceBasis, sourceBasis.preparedSource().publication(),
              sourceReader, ontologyStores, corpus);
      assertThat(hydrated.sourceSupport()).isPresent();
      assertThat(hydrated.sourceSupport().orElseThrow().persistence())
          .contains(r2PersistenceIndex);
      assertThat(navigationReopens).hasValue(1);
      assertThat(persistenceReopens).hasValue(1);
      assertThat(discoveryReopens).hasValue(1);
      assertThat(sourceReopens).hasValue(1);

      navigationReopens.set(0);
      persistenceReopens.set(0);
      discoveryReopens.set(0);
      sourceReopens.set(0);
      var independentIndex = new PersistenceMaterialReader(countedSteps, countedSourceSteps)
          .reopenOntologyTechnicalSupport(
              r2Technical.persistence(), r2RunId,
              new org.sourceanalysis.app.analysis.inventory.VerifiedSourceInventoryReference(
                  sourceBasis.preparedSource().publication()),
              new ApplicationDiscoveryReference(r1Technical.applicationDiscovery()),
              new ProgramGraphsReference(r1Technical.navigation()),
              steps.reopen(r1Technical.navigation()).receipt().controls(),
              steps.reopen(r2Technical.persistence()).receipt().controls(), sourceBasis.snapshotId().value());
      assertThat(independentIndex).isEqualTo(r2PersistenceIndex);
      assertThat(navigationReopens).hasValue(1);
      assertThat(persistenceReopens).hasValue(1);
      assertThat(discoveryReopens).hasValue(1);
      assertThat(sourceReopens).hasValue(1);
      AnalysisStepPublicationReference alternatePersistence =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, alternateR2RunId).orElseThrow()
              .technicalOutput().persistence();
      for (String variant : List.of("wrong-navigation", "wrong-source", "wrong-controls", "wrong-run")) {
        CanonicalAnalysisStepArtifactStore mismatchedSteps = technicalPredecessorVariant(
            steps, r1Technical.applicationDiscovery(), r2Technical.persistence(), alternatePersistence, variant);
        Object mismatchedStores = storesConstructor.newInstance(
            store, preparedArchive, policies, policies, sourcePolicies, policies,
            modules, mismatchedSteps, mismatchedSteps, sourceModules, sourceSteps, modules, new LinkedHashMap<>());
        assertThatThrownBy(() -> invokePrivate(hydrate, null,
            new ProgramGraphsReference(r1Technical.navigation()), r2Technical.persistence(),
            sourceBasis, sourceBasis.preparedSource().publication(), sourceReader,
            mismatchedStores, corpus))
            .as(variant)
            .isInstanceOf(IllegalArgumentException.class);
      }
      if (discoveryNoticeHandoff) {
        var profile = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile(
            java.util.Set.of(), true, java.util.Set.of(), 1, 20, 10, 10, 1_000_000, 1_000_000);
        var preparedUses = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyUseExecutionPreparation.prepareSourceAlignedV2(
            hydrated, profile, new org.sourceanalysis.app.analysis.discovery.frontend.NodeFrontendSyntaxTool(
                Path.of("node"), Path.of("tools/frontend-syntax-helper/main.cjs").toAbsolutePath(), java.time.Duration.ofSeconds(10), 2 * 1024 * 1024));
        var material = preparedUses.materials();
        var manifest = preparedUses.manifest();
        var scope = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner.selectFrontendUses(material, manifest, java.util.Set.of());
        assertThat(scope.gaps()).anySatisfy(gap -> {
          assertThat(gap.code()).isEqualTo("TECHNICAL_DISCOVERY_UNCONFIRMED");
          assertThat(gap.detail()).contains("UNSUPPORTED_NETWORK_CALL", "web/src/unresolved/DynamicPage.vue");
        });
        assertThat(scope.gaps()).anySatisfy(gap -> assertThat(gap.detail()).contains("FRONTEND_FILE_KIND_UNSUPPORTED", "TypedPage.ts"));
        assertThat(material.input().toString()).doesNotContain("UNSUPPORTED_NETWORK_CALL", "technicalDiscoveryNotices");
      }

      assertThatThrownBy(() -> invokePrivate(hydrate, null,
          new ProgramGraphsReference(r1Technical.navigation()), null, sourceBasis,
          sourceBasis.preparedSource().publication(), sourceReader, ontologyStores, corpus))
          .isInstanceOf(IllegalArgumentException.class);
      assertThatThrownBy(() -> invokePrivate(hydrate, null,
          null, r2Technical.persistence(), sourceBasis, sourceBasis.preparedSource().publication(),
          sourceReader, ontologyStores, corpus)).isInstanceOf(IllegalArgumentException.class);
      assertThat(alternatePersistence).isNotEqualTo(r2Technical.persistence());
      assertThatThrownBy(() -> invokePrivate(hydrate, null,
          new ProgramGraphsReference(r1Technical.navigation()), alternatePersistence, sourceBasis,
          sourceBasis.preparedSource().publication(), sourceReader, ontologyStores, corpus))
          .isInstanceOf(IllegalArgumentException.class);

      assertConfiguredV2Handoff(
          physicalRoot, runStore, preparedArchive, technicalPolicySet, entryEvidencePublication,
          entryEvidenceRunId, entryEvidenceControls, sourceBasis,
          new ProgramGraphsReference(r1Technical.navigation()), r2Technical.persistence(),
          hydrated, entryId, frontendPagePath);

      EntryEvidenceReader.EntryDocument entryDocumentPayload =
          directory.entries().stream()
              .filter(document -> document.entryId().equals(entryId))
              .findFirst()
              .orElseThrow();
      byte[] expectedIndexBytes = directory.indexCanonicalJson().copyToByteArray();
      byte[] expectedCoverageBytes =
          directory.frontendCoverageCanonicalJsonl().copyToByteArray();
      byte[] expectedEntryBytes = entryDocumentPayload.canonicalJson().copyToByteArray();
      String expectedIndex = new String(expectedIndexBytes, StandardCharsets.UTF_8);
      String expectedCoverage = new String(expectedCoverageBytes, StandardCharsets.UTF_8);
      String expectedEntry = new String(expectedEntryBytes, StandardCharsets.UTF_8);
      Map<String, String> beforeEntryEvidenceQueries = storeSnapshot(runStore);

      CliResult queriedIndex =
          executeConfiguredQueryWithoutTools(
              entryEvidenceConfig,
              "artifact",
              entryEvidenceRunId.value(),
              TechnicalOutputArtifactKey.ENTRY_EVIDENCE_INDEX.name(),
              null,
              expectedIndexBytes.length,
              javaSessionOpens,
              frontendToolRequests);
      assertThat(queriedIndex.exitCode())
          .withFailMessage("entry evidence index stderr=%s", queriedIndex.stderr())
          .isZero();
      assertThat(queriedIndex.stderr()).isEmpty();
      assertThat(queriedIndex.stdout()).isEqualTo(expectedIndex);

      CliResult queriedCoverage =
          executeConfiguredQueryWithoutTools(
              entryEvidenceConfig,
              "artifact",
              entryEvidenceRunId.value(),
              TechnicalOutputArtifactKey.FRONTEND_EVIDENCE_COVERAGE.name(),
              null,
              expectedCoverageBytes.length,
              javaSessionOpens,
              frontendToolRequests);
      assertThat(queriedCoverage.exitCode())
          .withFailMessage("frontend evidence coverage stderr=%s", queriedCoverage.stderr())
          .isZero();
      assertThat(queriedCoverage.stderr()).isEmpty();
      assertThat(queriedCoverage.stdout()).isEqualTo(expectedCoverage);

      CliResult queriedEntry =
          executeConfiguredQueryWithoutTools(
              entryEvidenceConfig,
              "artifact",
              entryEvidenceRunId.value(),
              TechnicalOutputArtifactKey.ENTRY_EVIDENCE.name(),
              entryId,
              expectedEntryBytes.length,
              javaSessionOpens,
              frontendToolRequests);
      assertThat(queriedEntry.exitCode())
          .withFailMessage("entry evidence entry stderr=%s", queriedEntry.stderr())
          .isZero();
      assertThat(queriedEntry.stderr()).isEmpty();
      assertThat(queriedEntry.stdout()).isEqualTo(expectedEntry);

      CliResult inspectedEntryEvidence =
          executeConfiguredQueryWithoutTools(
              entryEvidenceConfig,
              "inspect",
              entryEvidenceRunId.value(),
              null,
              javaSessionOpens,
              frontendToolRequests);
      assertThat(inspectedEntryEvidence.exitCode())
          .withFailMessage("entry evidence inspect stderr=%s", inspectedEntryEvidence.stderr())
          .isZero();
      assertThat(inspectedEntryEvidence.stderr()).isEmpty();
      assertThat(inspectedEntryEvidence.stdout())
          .contains(
              "runId=" + entryEvidenceRunId.value(),
              "lifecycle=FINISHED",
              "continuationStatus=READY",
              "availableOutput=ENTRY_EVIDENCE",
              "availableOutput=ENTRY_EVIDENCE_INDEX",
              "availableOutput=FRONTEND_EVIDENCE_COVERAGE");

      Map<String, String> beforeEntryEvidenceJsonInspect = storeSnapshot(runStore);
      CliResult inspectedEntryEvidenceJson =
          execute(
              entryEvidenceConfig,
              "inspect",
              "--run",
              entryEvidenceRunId.value(),
              "--format",
              "json");
      JsonNode entryEvidenceJson = JSON.readTree(inspectedEntryEvidenceJson.stdout());
      List<String> entryEvidenceGroups = new ArrayList<>();
      entryEvidenceJson
          .path("outputs")
          .path("availableOutputGroups")
          .forEach(value -> entryEvidenceGroups.add(value.asText()));
      JsonNode entryEvidenceQueryableKeys =
          entryEvidenceJson.path("outputs").path("queryableKeys");
      List<JsonNode> entryEvidenceQueryableKeyNodes = new ArrayList<>();
      entryEvidenceQueryableKeys.forEach(entryEvidenceQueryableKeyNodes::add);
      List<String> entryEvidenceQueryableKeyNames = new ArrayList<>();
      entryEvidenceQueryableKeyNodes.forEach(
          value -> entryEvidenceQueryableKeyNames.add(value.path("key").asText()));
      JsonNode entryEvidenceKey =
          entryEvidenceQueryableKeyNodes.stream()
              .filter(value -> "ENTRY_EVIDENCE".equals(value.path("key").asText()))
              .findFirst()
              .orElseThrow();
      assertThat(inspectedEntryEvidenceJson.exitCode())
          .withFailMessage("entry evidence JSON inspect stderr=%s", inspectedEntryEvidenceJson.stderr())
          .isZero();
      assertThat(inspectedEntryEvidenceJson.stderr()).isEmpty();
      assertThat(entryEvidenceJson.path("schemaVersion").asText())
          .isEqualTo("source-analysis-command-result-v1");
      assertThat(entryEvidenceJson.path("operation").asText()).isEqualTo("inspect");
      assertThat(entryEvidenceJson.path("stage").asText()).isEqualTo("ASSEMBLE_MATERIALS");
      assertThat(entryEvidenceJson.path("runId").asText()).isEqualTo(entryEvidenceRunId.value());
      assertThat(entryEvidenceJson.path("lifecycleState").asText()).isEqualTo("FINISHED");
      assertThat(entryEvidenceJson.path("technical").path("inspectionStatus").asText())
          .isEqualTo("CHECKS_COMPLETE");
      assertThat(entryEvidenceJson.path("technical").path("continuationStatus").asText())
          .isEqualTo("READY");
      assertThat(entryEvidenceJson.path("technical").path("materialProduct").asText())
          .isEqualTo("ENTRY_EVIDENCE_V2");
      assertThat(entryEvidenceGroups).containsExactlyElementsOf(availableOutputNames);
      assertThat(entryEvidenceQueryableKeyNodes).hasSize(3);
      assertThat(entryEvidenceQueryableKeyNodes)
          .allSatisfy(value -> assertThat(value.isObject()).isTrue());
      assertThat(entryEvidenceQueryableKeyNames)
          .containsExactlyInAnyOrder(
              "ENTRY_EVIDENCE_INDEX", "FRONTEND_EVIDENCE_COVERAGE", "ENTRY_EVIDENCE");
      assertThat(entryEvidenceKey.path("requiresEntryId").asBoolean()).isTrue();
      assertThat(entryEvidenceJson.hasNonNull("semanticReview")).isFalse();
      assertThat(entryEvidenceJson.hasNonNull("admission")).isFalse();
      assertThat(entryEvidenceJson.hasNonNull("contract")).isFalse();
      assertThat(entryEvidenceJson.toString()).doesNotContain(physicalRoot.toString());
      assertThat(storeSnapshot(runStore)).isEqualTo(beforeEntryEvidenceJsonInspect);
      assertThat(storeSnapshot(runStore)).isEqualTo(beforeEntryEvidenceQueries);

      String wrongEntryId =
          "entry:" + (entryId.charAt(6) == '0' ? '1' : '0') + entryId.substring(7);
      List<String> invalidEntryIds = new ArrayList<>();
      invalidEntryIds.add(null);
      invalidEntryIds.add(wrongEntryId);
      invalidEntryIds.add("../" + entryId);
      for (String invalidEntryId : invalidEntryIds) {
        CliResult rejectedEntry =
            executeConfiguredQueryWithoutTools(
                entryEvidenceConfig,
                "artifact",
                entryEvidenceRunId.value(),
                TechnicalOutputArtifactKey.ENTRY_EVIDENCE.name(),
                invalidEntryId,
                expectedEntryBytes.length,
                javaSessionOpens,
                frontendToolRequests);
        assertThat(rejectedEntry.exitCode()).isNotZero();
        assertThat(rejectedEntry.stdout()).isEmpty();
        assertThat(rejectedEntry.stderr()).doesNotContain(expectedEntry);
      }
      assertThat(storeSnapshot(runStore)).isEqualTo(beforeEntryEvidenceQueries);
      assertThat(javaSessionOpens).hasValue(1);
      assertThat(frontendToolRequests).hasValue(1);

      SelectedSourceBasis wrongR0Basis =
          new SelectedSourceBasis(
              SelectedSourceBasis.Kind.PREPARED_V1,
              sourceBasis.preparedSource(),
              null,
              sourceBasis.snapshotId(),
              digest('e'));
      assertThatThrownBy(
              () ->
                  reader.reopenV2(
                      entryEvidencePublication,
                      entryEvidenceRunId,
                      wrongR0Basis,
                      entryEvidenceControls))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ENTRY_EVIDENCE_READER_INVALID");
      assertThatThrownBy(
              () ->
                  new OntologyMaterialAdapter(modules, steps, () -> sourceBasis)
                      .reopen(
                          new OntologyMaterialInput(
                              entryEvidencePublication,
                              entryEvidenceRunId,
                              wrongR0Basis,
                              entryEvidenceControls,
                              EntryEvidenceContract.V2_ENTRY_SCHEMA)))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessage("ONTOLOGY_MATERIAL_INVALID");

      Path entryCapacityConfig =
          writeEntryEvidenceCapacityConfig(
              entryEvidenceConfig, "entry-evidence-entry-capacity.yaml", 1L, 1_048_576L, 64);
      CliResult entryCapacityFailure =
          execute(
              entryCapacityConfig,
              "assemble-materials",
              "--persistence-run",
              r2RunId.value(),
              "--product",
              "entry-evidence-v2",
              "--format",
              "json");
      JsonNode entryFailure =
          assertCapacityFailureEnvelope(
              entryCapacityFailure,
              3,
              1L,
              entryId,
              "ENTRY_EVIDENCE_ENTRY_BYTE_LIMIT_EXCEEDED");
      String capacityFailedRunId = entryFailure.path("runId").asText();
      Map<String, String> beforeCapacityInspect = storeSnapshot(runStore);
      CliResult inspectedCapacityFailure =
          execute(
              entryCapacityConfig,
              "inspect",
              "--run",
              capacityFailedRunId,
              "--format",
              "json");
      JsonNode inspectedFailure =
          assertCapacityFailureEnvelope(
              inspectedCapacityFailure,
              0,
              1L,
              entryId,
              "ENTRY_EVIDENCE_ENTRY_BYTE_LIMIT_EXCEEDED");
      assertThat(inspectedFailure.path("lifecycleState").asText()).isEqualTo("FAILED");
      assertThat(storeSnapshot(runStore)).isEqualTo(beforeCapacityInspect);
      Path privateFailure = runStore.resolve("analysis-runs").resolve(capacityFailedRunId)
          .resolve("technical-entry-evidence-failure.json");
      byte[] originalFailure = Files.readAllBytes(privateFailure);
      try {
        for (String changedField : List.of("requestSha256", "actual")) {
          ObjectNode tampered = (ObjectNode) JSON.readTree(originalFailure);
          if (changedField.equals("requestSha256")) tampered.put(changedField, "0".repeat(64));
          else tampered.put(changedField, tampered.path(changedField).asLong() + 1);
          Files.write(privateFailure, new CanonicalJsonCodec().encodeCanonical(tampered).copyToByteArray());
          CliResult rejected = execute(entryCapacityConfig, "inspect", "--run", capacityFailedRunId, "--format", "json");
          assertThat(rejected.exitCode()).isEqualTo(2);
          assertThat(rejected.stdout()).isEmpty();
          assertThat(rejected.stderr()).doesNotContain(privateFailure.toString());
        }
      } finally {
        Files.write(privateFailure, originalFailure);
      }
      try (RunStoreHandle capacityStore = RunStoreBootstrap.open(runStore)) {
        AnalysisRunId failedRunId = AnalysisRunId.parse(capacityFailedRunId);
        assertThat(RunStoreBootstrap.reopenAnalysisRun(capacityStore, failedRunId).lifecycleState())
            .isEqualTo(AnalysisRunLifecycleState.FAILED);
        AnalysisRunOutput failedOutput =
            RunStoreBootstrap.reopenAnalysisRunOutput(capacityStore, failedRunId).orElseThrow();
        AnalysisRunRequest failedRequest =
            RunStoreBootstrap.reopenPersistedAnalysisRunRequest(capacityStore, failedRunId)
                .request();
        assertThat(failedOutput.sourceRunId()).isEqualTo(r0RunId);
        assertThat(failedOutput.selectedSourceBasis()).isEqualTo(sourceBasis);
        assertThat(failedOutput.technicalOutput().upstreamPublication())
            .isEqualTo(r2Technical.persistence());
        assertThat(failedOutput.technicalOutput().entryEvidence()).isNull();
        assertThat(failedOutput.technicalOutput().readingMaterials()).isNull();
        assertThat(failedRequest.technicalAnalysisInputs().materialProduct())
            .isEqualTo(AnalysisRunRequest.MaterialProduct.ENTRY_EVIDENCE_V2);
        assertThat(failedOutput.technicalOutput().availableOutputs())
            .doesNotContain(
                TechnicalOutputArtifactKey.ENTRY_EVIDENCE,
                TechnicalOutputArtifactKey.ENTRY_EVIDENCE_INDEX,
                TechnicalOutputArtifactKey.FRONTEND_EVIDENCE_COVERAGE);

        // Projection-only check: the saved fixture has one entry, so do not persist a made-up
        // count failure or claim that this run passed through the count exception branch.
        ObjectNode countObservation = JSON.createObjectNode()
            .put("reasonCode", "ENTRY_EVIDENCE_ENTRY_COUNT_LIMIT_EXCEEDED")
            .put("limit", 1).put("actual", 2).put("unit", "ENTRIES");
        Class<?> configType = Class.forName(
            TechnicalAnalysisConfiguredRuntime.class.getName() + "$Configuration");
        Method writeCapacityJson = configType.getDeclaredMethod("writeCapacityJson",
            String.class, AnalysisRunReference.class, TechnicalRunOutput.class,
            AnalysisRunRequest.MaterialProduct.class, ObjectNode.class, PrintWriter.class);
        writeCapacityJson.setAccessible(true);
        ByteArrayOutputStream countOutput = new ByteArrayOutputStream();
        invokePrivate(writeCapacityJson, null, "inspect",
            RunStoreBootstrap.reopenAnalysisRun(capacityStore, failedRunId),
            failedOutput.technicalOutput(), failedRequest.technicalAnalysisInputs().materialProduct(), countObservation,
            new PrintWriter(countOutput, true, StandardCharsets.UTF_8));
        JsonNode countSummary = JSON.readTree(countOutput.toString(StandardCharsets.UTF_8));
        assertThat(countSummary.at("/technical/capacityFailure")).isEqualTo(countObservation);
        assertThat(countSummary.at("/outputs/queryableKeys")).isEmpty();
        assertThat(countSummary.toString()).doesNotContain(physicalRoot.toString());
      }

      long publicationCapacity = expectedEntryBytes.length
          + (directory.indexCanonicalJson().size()
              + directory.frontendCoverageCanonicalJsonl().size()) / 2L;
      Path publicationCapacityConfig =
          writeEntryEvidenceCapacityConfig(
              entryEvidenceConfig, "entry-evidence-publication-capacity.yaml",
              publicationCapacity, publicationCapacity, 64);
      CliResult publicationCapacityFailure =
          execute(
              publicationCapacityConfig,
              "assemble-materials",
              "--persistence-run",
              r2RunId.value(),
              "--product",
              "entry-evidence-v2",
              "--format",
              "json");
      JsonNode publicationFailure = assertCapacityFailureEnvelope(
          publicationCapacityFailure,
          3,
          publicationCapacity,
          null,
          "ENTRY_EVIDENCE_PUBLICATION_BYTE_LIMIT_EXCEEDED");
      CliResult inspectedPublicationFailure = execute(
          publicationCapacityConfig, "inspect", "--run",
          publicationFailure.path("runId").asText(), "--format", "json");
      JsonNode publicationFailureOnDisk = assertCapacityFailureEnvelope(
          inspectedPublicationFailure, 0, publicationCapacity, null,
          "ENTRY_EVIDENCE_PUBLICATION_BYTE_LIMIT_EXCEEDED");
      assertThat(publicationFailureOnDisk.path("lifecycleState").asText()).isEqualTo("FAILED");
      assertThat(publicationFailureOnDisk.at("/technical/capacityFailure"))
          .isEqualTo(publicationFailure.at("/technical/capacityFailure"));

      long exactPublicationBytes = (long) expectedIndexBytes.length
          + expectedCoverageBytes.length + expectedEntryBytes.length;
      Path exactCapacityConfig = writeEntryEvidenceCapacityConfig(
          entryEvidenceConfig, "entry-evidence-exact-capacity.yaml",
          expectedEntryBytes.length, exactPublicationBytes, 1);
      CliResult exactCapacity = execute(
          exactCapacityConfig, "assemble-materials", "--persistence-run", r2RunId.value(),
          "--product", "entry-evidence-v2", "--format", "json");
      assertThat(exactCapacity.exitCode()).withFailMessage("stderr=%s", exactCapacity.stderr()).isZero();
      assertThat(JSON.readTree(exactCapacity.stdout()).path("lifecycleState").asText())
          .isEqualTo("FINISHED");
    }
  }

  @Test
  void queuedCollectRunWithChangedConfigurationFileSelectionIsRejectedBeforeTools()
      throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot =
        Files.createDirectory(physicalRoot.resolve("frontend-config-identity-source"));
    writeReadySource(sourceRoot, "FrontendConfigIdentity");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>frontend-config-identity</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path frontendRoot = sourceRoot.resolve("web/src/pages");
    Files.createDirectories(frontendRoot);
    Files.writeString(
        frontendRoot.resolve("Home.vue"),
        "<template><main>configuration identity fixture</main></template>\n",
        StandardCharsets.UTF_8);

    Path configurationEvaluationMarker = physicalRoot.resolve("frontend-config-was-evaluated.log");
    Files.writeString(
        sourceRoot.resolve("vue.config.js"),
        "module.exports = { publicPath: process.env.BASE_URL || '/ui' };\n"
            + "require('node:fs').writeFileSync("
            + JSON.writeValueAsString(configurationEvaluationMarker.toString())
            + ", 'evaluated');\n",
        StandardCharsets.UTF_8);
    Path publicHtml = sourceRoot.resolve("public/index.html");
    Files.createDirectories(publicHtml.getParent());
    Files.writeString(
        publicHtml,
        "<!doctype html>\n<html><body><div id=\"app\"></div></body></html>\n",
        StandardCharsets.UTF_8);

    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("frontend-config-identity-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("frontend-config-identity-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "frontend-config-identity-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);
    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);
    CliResult inventory =
        execute(
            preparationConfig,
            "artifact",
            "--run",
            preparationRunId,
            "--key",
            "source-preparation-inventory",
            "--max-bytes",
            "65536");
    assertThat(inventory.exitCode()).withFailMessage("stage=%s", inventory.stderr()).isZero();
    Map<String, JsonNode> verifiedInventory = new LinkedHashMap<>();
    for (String line : inventory.stdout().lines().toList()) {
      JsonNode row = JSON.readTree(line);
      verifiedInventory.put(row.path("relativePath").asText(), row);
    }
    for (String configPath : List.of("vue.config.js", "public/index.html")) {
      JsonNode row = verifiedInventory.get(configPath);
      assertThat(row).as("prepared R0 inventory row for %s", configPath).isNotNull();
      assertThat(row.path("disposition").asText()).isEqualTo("VERIFIED_TEXT");
      assertThat(row.path("sha256").asText())
          .isEqualTo(sha256Hex(Files.readAllBytes(sourceRoot.resolve(configPath))));
    }
    assertThat(sourceVersion).startsWith("snapshot:");

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    byte[] compilationInputBefore = Files.readAllBytes(compilationInput.compilationInput());
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(
            physicalRoot.resolve("frontend-config-identity-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            fakeToolchain.jdtInstallation(),
            writeTechnicalPolicySet(),
            fakeToolchain.toolJavaHome());
    Path launchMarkers =
        physicalRoot.resolve("frontend-config-identity-unexpected-tool-starts.log");
    Path nodeExecutable = physicalRoot.resolve("frontend-config-identity-node");
    writeMarkerScript(nodeExecutable, "node", launchMarkers);

    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/src",
        "@/",
        "web/src/",
        "fixture-ui",
        "https://api.example.test",
        "/jshERP-boot",
        "/jshERP-boot",
        List.of("vue.config.js"));
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    AnalysisRunRequest.TechnicalAnalysisInputs queuedInputs =
        queuedRequest.technicalAnalysisInputs();
    assertThat(queuedRequest.selectedSourceBasis().snapshotId().value()).isEqualTo(sourceVersion);
    assertThat(Files.exists(configurationEvaluationMarker)).isFalse();

    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/src",
        "@/",
        "web/src/",
        "fixture-ui",
        "https://api.example.test",
        "/jshERP-boot",
        "/jshERP-boot",
        List.of("vue.config.js", "public/index.html"));
    AnalysisRunRequest requestAfterConfigurationChange =
        collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(requestAfterConfigurationChange.selectedSourceBasis())
        .isEqualTo(queuedRequest.selectedSourceBasis());
    assertThat(requestAfterConfigurationChange.technicalAnalysisInputs().toolchainRef())
        .isEqualTo(queuedInputs.toolchainRef());
    assertThat(requestAfterConfigurationChange.technicalAnalysisInputs().technicalProfileRef())
        .isNotEqualTo(queuedInputs.technicalProfileRef());
    assertThat(sha256Hex(Files.readAllBytes(compilationInput.compilationInput())))
        .isEqualTo(sha256Hex(compilationInputBefore));
    assertThat(Files.exists(configurationEvaluationMarker)).isFalse();

    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);
    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    java.util.concurrent.atomic.AtomicInteger sessionOpenCount =
        new java.util.concurrent.atomic.AtomicInteger();
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            technicalConfig,
            "collect-code",
            List.of("--run", queuedRun.runId().value()),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              sessionOpenCount.incrementAndGet();
              return emptyCatalogSession(environment);
            });
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(exitCode).isEqualTo(2);
          softly
              .assertThat(errorBytes.toString(StandardCharsets.UTF_8))
              .contains("TECHNICAL_ARGUMENTS_INVALID")
              .doesNotContain(
                  "TECHNICAL_EXECUTION_NOT_CONNECTED", "TECHNICAL_CONFIGURATION_INVALID");
          softly.assertThat(outputBytes.toString(StandardCharsets.UTF_8)).isEmpty();
          softly.assertThat(sessionOpenCount).hasValue(0);
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly.assertThat(Files.exists(configurationEvaluationMarker)).isFalse();
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
          try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
            softly
                .assertThat(
                    RunStoreBootstrap.reopenAnalysisRun(store, queuedRun.runId()).lifecycleState())
                .isEqualTo(AnalysisRunLifecycleState.QUEUED);
            softly
                .assertThat(
                    RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queuedRun.runId())
                        .request())
                .isEqualTo(queuedRequest);
          }
        });
  }

  @Test
  void queuedCollectRunWithChangedEnabledNodeExecutableBytesIsRejectedBeforeTools()
      throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("frontend-node-identity-source"));
    writeReadySource(sourceRoot, "FrontendNodeIdentity");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>frontend-node-identity</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path frontendRoot = sourceRoot.resolve("web/src/pages");
    Files.createDirectories(frontendRoot);
    Files.writeString(
        frontendRoot.resolve("Home.vue"),
        "<template><main>node identity fixture</main></template>\n",
        StandardCharsets.UTF_8);
    Path configurationEvaluationMarker =
        physicalRoot.resolve("frontend-node-config-was-evaluated.log");
    Files.writeString(
        sourceRoot.resolve("vue.config.js"),
        "module.exports = { publicPath: process.env.BASE_URL || '/ui' };\n"
            + "require('node:fs').writeFileSync("
            + JSON.writeValueAsString(configurationEvaluationMarker.toString())
            + ", 'evaluated');\n",
        StandardCharsets.UTF_8);

    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("frontend-node-identity-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("frontend-node-identity-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "frontend-node-identity-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);
    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    byte[] compilationInputBefore = Files.readAllBytes(compilationInput.compilationInput());
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("frontend-node-identity-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            fakeToolchain.jdtInstallation(),
            writeTechnicalPolicySet(),
            fakeToolchain.toolJavaHome());
    Path launchMarkers = physicalRoot.resolve("frontend-node-identity-tool-starts.log");
    Path nodeExecutable = physicalRoot.resolve("frontend-node-identity-node");
    writeMarkerScript(nodeExecutable, "node-before-change", launchMarkers);
    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/src",
        "@/",
        "web/src/",
        "fixture-ui",
        "https://api.example.test",
        "/jshERP-boot",
        "/jshERP-boot");

    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    AnalysisRunRequest.TechnicalAnalysisInputs queuedInputs =
        queuedRequest.technicalAnalysisInputs();
    assertThat(queuedRequest.selectedSourceBasis().snapshotId().value()).isEqualTo(sourceVersion);

    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

    byte[] nodeBytesBefore = Files.readAllBytes(nodeExecutable);
    Files.writeString(
        nodeExecutable,
        "#!/bin/sh\n# changed test-owned Node executable identity\nprintf '%s\\n' 'node-after-change' >> "
            + shellQuoted(launchMarkers.toString())
            + "\nexit 0\n",
        StandardCharsets.UTF_8);
    assertThat(sha256Hex(Files.readAllBytes(nodeExecutable)))
        .isNotEqualTo(sha256Hex(nodeBytesBefore));

    AnalysisRunRequest requestAfterNodeChange =
        collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(requestAfterNodeChange.selectedSourceBasis())
        .isEqualTo(queuedRequest.selectedSourceBasis());
    assertThat(requestAfterNodeChange.technicalAnalysisInputs().toolchainRef())
        .isNotEqualTo(queuedInputs.toolchainRef());
    assertThat(requestAfterNodeChange.technicalAnalysisInputs().technicalProfileRef())
        .isEqualTo(queuedInputs.technicalProfileRef());
    assertThat(sha256Hex(Files.readAllBytes(compilationInput.compilationInput())))
        .isEqualTo(sha256Hex(compilationInputBefore));
    assertThat(Files.exists(configurationEvaluationMarker)).isFalse();

    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);
    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    java.util.concurrent.atomic.AtomicInteger sessionOpenCount =
        new java.util.concurrent.atomic.AtomicInteger();
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            technicalConfig,
            "collect-code",
            List.of("--run", queuedRun.runId().value()),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              sessionOpenCount.incrementAndGet();
              return emptyCatalogSession(environment);
            });
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(exitCode).isEqualTo(2);
          softly
              .assertThat(errorBytes.toString(StandardCharsets.UTF_8))
              .contains("TECHNICAL_ARGUMENTS_INVALID")
              .doesNotContain(
                  "TECHNICAL_EXECUTION_NOT_CONNECTED",
                  "TECHNICAL_CONFIGURATION_INVALID",
                  nodeExecutable.toString());
          softly.assertThat(outputBytes.toString(StandardCharsets.UTF_8)).isEmpty();
          softly.assertThat(sessionOpenCount).hasValue(0);
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly.assertThat(Files.exists(configurationEvaluationMarker)).isFalse();
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
          try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
            softly
                .assertThat(
                    RunStoreBootstrap.reopenAnalysisRun(store, queuedRun.runId()).lifecycleState())
                .isEqualTo(AnalysisRunLifecycleState.QUEUED);
            softly
                .assertThat(
                    RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queuedRun.runId())
                        .request())
                .isEqualTo(queuedRequest);
          }
        });
  }

  @Test
  void frameworkHelperAndLockfileBytesChangeToolchainIdentityOnly() throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("frontend-tool-content-source"));
    writeReadySource(sourceRoot, "FrontendToolContent");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>frontend-tool-content</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path page = sourceRoot.resolve("web/src/pages/Home.vue");
    Files.createDirectories(page.getParent());
    Files.writeString(page, "<template><main>tool identity fixture</main></template>\n");
    Files.writeString(
        sourceRoot.resolve("vue.config.js"),
        "module.exports = { publicPath: process.env.BASE_URL || '/ui' };\n",
        StandardCharsets.UTF_8);

    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("frontend-tool-content-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("frontend-tool-content-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "frontend-tool-content-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);
    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("frontend-tool-content-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            fakeToolchain.jdtInstallation(),
            writeTechnicalPolicySet(),
            fakeToolchain.toolJavaHome());
    Path nodeExecutable = physicalRoot.resolve("frontend-tool-content-node");
    Files.writeString(
        nodeExecutable, "test-owned Node bytes; never execute\n", StandardCharsets.UTF_8);
    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/src",
        "@/",
        "web/src/",
        "fixture-ui",
        "https://api.example.test",
        "/jshERP-boot",
        "/jshERP-boot");

    Path frameworkHelper = Path.of("tools/frontend-syntax-helper/main.cjs").toAbsolutePath();
    Path frameworkLockfile =
        Path.of("tools/frontend-syntax-helper/package-lock.json").toAbsolutePath();
    Path helperCopy = physicalRoot.resolve("frontend-tool-content-main-copy.cjs");
    Path lockfileCopy = physicalRoot.resolve("frontend-tool-content-lock-copy.json");
    Files.copy(frameworkHelper, helperCopy);
    Files.copy(frameworkLockfile, lockfileCopy);
    byte[] originalHelper = Files.readAllBytes(helperCopy);
    byte[] originalLockfile = Files.readAllBytes(lockfileCopy);

    AnalysisRunRequest fixedPathRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    FrontendToolIdentity copiedFrameworkIdentity =
        FrontendToolIdentity.fromFiles(nodeExecutable, helperCopy, lockfileCopy);
    AnalysisRunRequest copiedIdentityRequest =
        collectRequestFromConfiguredRuntime(technicalConfig, copiedFrameworkIdentity);
    assertThat(copiedIdentityRequest.selectedSourceBasis())
        .isEqualTo(fixedPathRequest.selectedSourceBasis());
    assertThat(copiedIdentityRequest.technicalAnalysisInputs().toolchainRef())
        .isEqualTo(fixedPathRequest.technicalAnalysisInputs().toolchainRef());
    assertThat(copiedIdentityRequest.technicalAnalysisInputs().technicalProfileRef())
        .isEqualTo(fixedPathRequest.technicalAnalysisInputs().technicalProfileRef());

    Files.write(helperCopy, originalHelper);
    Files.writeString(
        helperCopy,
        "\n// changed helper identity fixture\n",
        StandardCharsets.UTF_8,
        java.nio.file.StandardOpenOption.APPEND);
    FrontendToolIdentity changedHelperIdentity =
        FrontendToolIdentity.fromFiles(nodeExecutable, helperCopy, lockfileCopy);
    AnalysisRunRequest changedHelperRequest =
        collectRequestFromConfiguredRuntime(technicalConfig, changedHelperIdentity);
    assertThat(changedHelperRequest.technicalAnalysisInputs().toolchainRef())
        .isNotEqualTo(fixedPathRequest.technicalAnalysisInputs().toolchainRef());
    assertThat(changedHelperRequest.technicalAnalysisInputs().technicalProfileRef())
        .isEqualTo(fixedPathRequest.technicalAnalysisInputs().technicalProfileRef());

    Files.write(helperCopy, originalHelper);
    Files.write(lockfileCopy, originalLockfile);
    Files.writeString(
        lockfileCopy, "\n", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
    FrontendToolIdentity changedLockfileIdentity =
        FrontendToolIdentity.fromFiles(nodeExecutable, helperCopy, lockfileCopy);
    AnalysisRunRequest changedLockfileRequest =
        collectRequestFromConfiguredRuntime(technicalConfig, changedLockfileIdentity);
    assertThat(changedLockfileRequest.technicalAnalysisInputs().toolchainRef())
        .isNotEqualTo(fixedPathRequest.technicalAnalysisInputs().toolchainRef());
    assertThat(changedLockfileRequest.technicalAnalysisInputs().technicalProfileRef())
        .isEqualTo(fixedPathRequest.technicalAnalysisInputs().technicalProfileRef());

    String savedRequestInputs = JSON.writeValueAsString(fixedPathRequest.technicalAnalysisInputs());
    assertThat(savedRequestInputs)
        .doesNotContain(
            frameworkHelper.toString(),
            frameworkLockfile.toString(),
            helperCopy.toString(),
            lockfileCopy.toString());
  }

  @Test
  void queuedCollectRunWithChangedEnabledFrontendIdentityIsRejectedBeforeTools() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("frontend-identity-source"));
    writeReadySource(sourceRoot, "FrontendIdentity");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>frontend-identity-source</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path firstFrontendRoot = sourceRoot.resolve("web/src");
    Path secondFrontendRoot = sourceRoot.resolve("web/ui");
    Files.createDirectories(firstFrontendRoot.resolve("pages"));
    Files.createDirectories(secondFrontendRoot.resolve("pages"));
    Files.writeString(
        firstFrontendRoot.resolve("pages/Home.vue"),
        "<template><main>source one</main></template>\n",
        StandardCharsets.UTF_8);
    Files.writeString(
        secondFrontendRoot.resolve("pages/Home.vue"),
        "<template><main>source two</main></template>\n",
        StandardCharsets.UTF_8);

    Path configurationEvaluationMarker = physicalRoot.resolve("vue-config-was-evaluated.log");
    Files.writeString(
        sourceRoot.resolve("vue.config.js"),
        "module.exports = { publicPath: process.env.BASE_URL || '/ui' };\n"
            + "require('node:fs').writeFileSync("
            + JSON.writeValueAsString(configurationEvaluationMarker.toString())
            + ", 'evaluated');\n",
        StandardCharsets.UTF_8);

    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("frontend-identity-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("frontend-identity-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "frontend-identity-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);
    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    byte[] compilationInputBefore = Files.readAllBytes(compilationInput.compilationInput());
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("frontend-identity-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            fakeToolchain.jdtInstallation(),
            writeTechnicalPolicySet(),
            fakeToolchain.toolJavaHome());
    Path launchMarkers = physicalRoot.resolve("frontend-identity-unexpected-tool-starts.log");
    Path nodeExecutable = physicalRoot.resolve("frontend-identity-node");
    writeMarkerScript(nodeExecutable, "node", launchMarkers);

    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/src",
        "@/",
        "web/src/",
        "fixture-ui",
        "https://api.example.test",
        "/jshERP-boot",
        "/jshERP-boot");
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(queuedRequest.selectedSourceBasis().snapshotId().value()).isEqualTo(sourceVersion);
    AnalysisRunRequest.TechnicalAnalysisInputs queuedInputs =
        queuedRequest.technicalAnalysisInputs();

    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/ui",
        "@/",
        "web/src/",
        "fixture-ui",
        "https://api.example.test",
        "/jshERP-boot",
        "/jshERP-boot");
    AnalysisRunRequest requestAfterRootChange =
        collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(requestAfterRootChange.technicalAnalysisInputs().technicalProfileRef())
        .isNotEqualTo(queuedInputs.technicalProfileRef());

    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/src",
        "@view/",
        "web/src/",
        "fixture-ui",
        "https://api.example.test",
        "/jshERP-boot",
        "/jshERP-boot");
    AnalysisRunRequest requestAfterAliasChange =
        collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(requestAfterAliasChange.technicalAnalysisInputs().technicalProfileRef())
        .isNotEqualTo(queuedInputs.technicalProfileRef());

    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/src",
        "@/",
        "web/src/",
        "fixture-ui-v2",
        "https://api-v2.example.test",
        "/api-v2",
        "/boot-v2");
    AnalysisRunRequest requestAfterMappingChange =
        collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(requestAfterMappingChange.technicalAnalysisInputs().technicalProfileRef())
        .isNotEqualTo(queuedInputs.technicalProfileRef());

    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/ui",
        "@app/",
        "web/ui/",
        "fixture-ui-v2",
        "https://api-v2.example.test",
        "/api-v2",
        "/boot-v2");
    AnalysisRunRequest requestAfterFrontendChange =
        collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(requestAfterFrontendChange.selectedSourceBasis())
        .isEqualTo(queuedRequest.selectedSourceBasis());
    assertThat(requestAfterFrontendChange.technicalAnalysisInputs().toolchainRef())
        .isEqualTo(queuedInputs.toolchainRef());
    assertThat(requestAfterFrontendChange.technicalAnalysisInputs().technicalProfileRef())
        .isNotEqualTo(queuedInputs.technicalProfileRef());
    byte[] compilationInputAfter = Files.readAllBytes(compilationInput.compilationInput());

    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);
    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    java.util.concurrent.atomic.AtomicInteger sessionOpenCount =
        new java.util.concurrent.atomic.AtomicInteger();
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            technicalConfig,
            "collect-code",
            List.of("--run", queuedRun.runId().value()),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              sessionOpenCount.incrementAndGet();
              return emptyCatalogSession(environment);
            });
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly
              .assertThat(sha256Hex(compilationInputAfter))
              .isEqualTo(sha256Hex(compilationInputBefore));
          softly.assertThat(exitCode).isEqualTo(2);
          softly
              .assertThat(errorBytes.toString(StandardCharsets.UTF_8))
              .contains("TECHNICAL_ARGUMENTS_INVALID")
              .doesNotContain(
                  "TECHNICAL_EXECUTION_NOT_CONNECTED", "TECHNICAL_CONFIGURATION_INVALID");
          softly.assertThat(outputBytes.toString(StandardCharsets.UTF_8)).isEmpty();
          softly.assertThat(sessionOpenCount).hasValue(0);
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly.assertThat(Files.exists(configurationEvaluationMarker)).isFalse();
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
          try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
            softly
                .assertThat(
                    RunStoreBootstrap.reopenAnalysisRun(store, queuedRun.runId()).lifecycleState())
                .isEqualTo(AnalysisRunLifecycleState.QUEUED);
            softly
                .assertThat(
                    RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queuedRun.runId())
                        .request())
                .isEqualTo(queuedRequest);
          }
        });
  }

  @Test
  void readyCollectCodePersistsEnabledFrontendLinkAndControllerServiceInStep03() throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("controller-service-r1-source"));
    writeReadySource(sourceRoot, "ControllerService");
    String controllerServiceSource =
        """
        package fixture;

        import org.springframework.web.bind.annotation.GetMapping;
        import org.springframework.web.bind.annotation.RequestMapping;

        @RequestMapping("/orders")
        final class Controller {
          private final OrderService orderService = new OrderService();
          @GetMapping("/list")
          public String list() { return orderService.list(); }
        }

        final class OrderService {
          String list() { return "ok"; }
        }
        """;
    Files.writeString(
        sourceRoot.resolve("src/main/java/fixture/Entry.java"),
        controllerServiceSource,
        StandardCharsets.UTF_8);
    String frontendSource =
        """
        <template><button @click="load">load</button></template>
        <script>
        export default {
          name: "OrdersPage",
          methods: {
            load() { return this.$http.get('/orders/list'); }
          }
        };
        </script>
        """;
    String frontendPagePath = "web/src/pages/Orders.vue";
    Path frontendPage = sourceRoot.resolve(frontendPagePath);
    Files.createDirectories(frontendPage.getParent());
    Files.writeString(frontendPage, frontendSource, StandardCharsets.UTF_8);
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>controller-service-r1</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework.boot</groupId>
              <artifactId>spring-boot-starter-web</artifactId>
              <version>3.2.0</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);

    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("controller-service-r1-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("controller-service-r1-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "controller-service-r1-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);
    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    Path jdtInstallation = physicalRoot.resolve("controller-service-r1-jdt");
    Path jdtLauncher = jdtInstallation.resolve("bin/jdtls");
    Files.createDirectories(jdtLauncher.getParent());
    Files.writeString(jdtLauncher, "fixture JDT launcher; never execute\n", StandardCharsets.UTF_8);
    Path toolJavaHome = physicalRoot.resolve("controller-service-r1-tool-java");
    Path toolJavaLauncher = toolJavaHome.resolve("bin/java");
    Files.createDirectories(toolJavaLauncher.getParent());
    Files.writeString(
        toolJavaLauncher, "fixture tool Java launcher; never execute\n", StandardCharsets.UTF_8);
    Files.writeString(
        toolJavaHome.resolve("release"), "JAVA_VERSION=\"17.0.1\"\n", StandardCharsets.UTF_8);
    Path technicalPolicySet = writeTechnicalPolicySet();
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            jdtInstallation,
            technicalPolicySet,
            toolJavaHome);
    Path nodeLaunchMarker = physicalRoot.resolve("controller-service-r1-node-launched.marker");
    Path nodeExecutable = physicalRoot.resolve("controller-service-r1-node");
    writeMarkerScript(nodeExecutable, "node", nodeLaunchMarker);
    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/src",
        "@/",
        "web/src/",
        "fixture-ui",
        "https://api.example.test",
        "/jshERP-boot",
        "",
        List.of());
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(queuedRequest.selectedSourceBasis().snapshotId().value()).isEqualTo(sourceVersion);
    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }

    List<EntrySeed> collectedSeeds = new ArrayList<>();
    AtomicInteger sessionOpenCount = new AtomicInteger();
    AtomicInteger frontendToolSupplierCalls = new AtomicInteger();
    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            technicalConfig,
            "collect-code",
            List.of("--run", queuedRun.runId().value()),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              sessionOpenCount.incrementAndGet();
              return controllerServiceSession(
                  environment,
                  "src/main/java/fixture/Entry.java",
                  controllerServiceSource,
                  collectedSeeds);
            },
            () -> {
              frontendToolSupplierCalls.incrementAndGet();
              return controllerServiceFrontendTool();
            });

    assertThat(exitCode).withFailMessage("stdout=%s stderr=%s", outputBytes, errorBytes).isZero();
    assertThat(errorBytes.toString(StandardCharsets.UTF_8)).isEmpty();
    assertThat(sessionOpenCount).hasValue(1);
    assertThat(frontendToolSupplierCalls).hasValue(1);
    assertThat(Files.exists(nodeLaunchMarker)).isFalse();
    assertThat(collectedSeeds)
        .singleElement()
        .satisfies(seed -> assertThat(seed.methodKey()).isEqualTo("method:controller-list"));

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      LocalRepositoryAnalysisAgent agent = new LocalRepositoryAnalysisAgent(store);
      var inspection = agent.inspect(queuedRun.runId().value());
      assertThat(inspection.analysisRun().lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FINISHED);
      AnalysisRunOutput saved = inspection.output();
      assertThat(saved).isNotNull();
      assertThat(saved.sourceRunId())
          .isEqualTo(
              queuedRequest.selectedSourceBasis().preparedSource().publication().address().runId());
      TechnicalRunOutput technical = saved.technicalOutput();
      assertThat(technical).isNotNull();
      assertThat(technical.outputRunId()).isEqualTo(queuedRun.runId());
      assertThat(technical.navigation()).isNotNull();
      assertThat(technical.applicationDiscovery()).isNotNull();

      CanonicalJsonCodec json = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, json);
      ArtifactStoreLimits limits =
          new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096);
      CanonicalAnalysisStepArtifactStore steps =
          new FileSystemCanonicalAnalysisStepArtifactStore(store, json, policies, limits);
      String entryPoints =
          steps.reopen(technical.applicationDiscovery()).semanticPayloads().stream()
              .filter(payload -> payload.descriptor().fileName().equals("entry-points.jsonl"))
              .findFirst()
              .map(
                  payload ->
                      new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8))
              .orElseThrow();
      JsonNode discoveredEntry = JSON.readTree(entryPoints.strip());
      String discoveredEntryId = discoveredEntry.path("entryId").asText();
      assertThat(discoveredEntryId).isNotBlank();
      assertThat(discoveredEntry.path("methodKey").asText()).isEqualTo("method:controller-list");
      assertThat(discoveredEntry.path("route").asText()).isEqualTo("/orders/list");

      FrontendHttpIndex frontend =
          new FrontendHttpIndexModulePublisher(
                  new FileSystemCanonicalModuleArtifactStore(store, json, policies, limits))
              .reopen(
                  technical.frontendIndex(),
                  queuedRun.runId(),
                  queuedRequest.selectedSourceBasis(),
                  new ArtifactControls(
                      queuedRequest.technicalAnalysisInputs().toolchainRef().sha256(),
                      queuedRequest.technicalAnalysisInputs().technicalProfileRef().sha256(),
                      queuedRequest.technicalAnalysisInputs().schemaBundleRef().sha256(),
                      null,
                      new org.sourceanalysis.app.artifact.ArtifactPolicyRegistryReference(
                          queuedRequest
                              .technicalAnalysisInputs()
                              .artifactPolicyRegistryRef()
                              .artifactId(),
                          queuedRequest
                              .technicalAnalysisInputs()
                              .artifactPolicyRegistryRef()
                              .sha256())));
      assertThat(frontend.status()).isEqualTo(FrontendHttpIndex.Status.ENABLED);
      assertThat(frontend.requests())
          .singleElement()
          .satisfies(
              request -> {
                assertThat(request.pagePath()).isEqualTo(frontendPagePath);
                assertThat(request.resolvedPath()).isEqualTo("/orders/list");
                assertThat(request.instanceKey()).isEqualTo("OrdersPage");
              });
      assertThat(frontend.entryLinks())
          .singleElement()
          .satisfies(
              link -> {
                assertThat(link.resolution())
                    .isEqualTo(FrontendEntryLinkRecord.Resolution.MATCHED_UNIQUE);
                assertThat(link.entryIds())
                    .extracting(ArtifactId::value)
                    .containsExactly(discoveredEntryId);
              });

      JavaCodeIndex javaIndex =
          new JavaCodeIndexReader(steps).reopen(new ProgramGraphsReference(technical.navigation()));
      assertThat(javaIndex.snapshotId()).isEqualTo(sourceVersion);
      assertThat(javaIndex.entries())
          .singleElement()
          .satisfies(
              entry -> {
                assertThat(entry.collectionStatus()).isEqualTo("COLLECTED");
                assertThat(entry.seed().methodKey()).isEqualTo("method:controller-list");
                assertThat(entry.context().methods())
                    .extracting(EntryCodeContext.MethodCode::methodKey)
                    .containsExactlyInAnyOrder("method:controller-list", "method:service-list");
                assertThat(entry.context().calls())
                    .singleElement()
                    .satisfies(
                        call -> {
                          assertThat(call.expression()).isEqualTo("orderService.list()");
                          assertThat(call.targets())
                              .singleElement()
                              .satisfies(
                                  target ->
                                      assertThat(target.methodKey())
                                          .isEqualTo("method:service-list"));
                        });
              });
    }
  }

  @Test
  void readyCollectCodePreservesStep02WhenFrontendToolRuntimeFails() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned frontend process requires POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("frontend-tool-failure-source"));
    writeReadySource(sourceRoot, "FrontendToolFailure");
    String controllerServiceSource =
        """
        package fixture;

        import org.springframework.web.bind.annotation.GetMapping;
        import org.springframework.web.bind.annotation.RequestMapping;

        @RequestMapping("/orders")
        final class Controller {
          private final OrderService orderService = new OrderService();
          @GetMapping("/list")
          public String list() { return orderService.list(); }
        }

        final class OrderService {
          String list() { return "ok"; }
        }
        """;
    Files.writeString(
        sourceRoot.resolve("src/main/java/fixture/Entry.java"),
        controllerServiceSource,
        StandardCharsets.UTF_8);
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>frontend-tool-failure</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path frontendPage = sourceRoot.resolve("web/src/pages/Orders.vue");
    Files.createDirectories(frontendPage.getParent());
    Files.writeString(
        frontendPage,
        "<script>export default { name: 'OrdersPage' };</script>\n",
        StandardCharsets.UTF_8);

    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("frontend-tool-failure-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("frontend-tool-failure-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "frontend-tool-failure-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);
    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    ExternalCompilationInputFixture compilationInput =
        writeValidExternalCompilationInput(
            physicalRoot, sourceRoot, selectedSourceBasis(runStore, preparationRunId));
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("frontend-tool-failure-jdt"));
    Path technicalPolicySet = writeTechnicalPolicySet();
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfigFromInput(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            compilationInput.compilationInput(),
            fakeToolchain.jdtInstallation(),
            technicalPolicySet,
            fakeToolchain.toolJavaHome());
    Path nodeExecutable = physicalRoot.resolve("frontend-tool-failure-node");
    Path nodeMarker = physicalRoot.resolve("frontend-tool-failure-node.marker");
    writeFailingMarkerScript(nodeExecutable, "frontend-node", nodeMarker, 23);
    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        "web/src",
        "@/",
        "web/src/",
        "fixture-ui",
        "https://api.example.test",
        "/jshERP-boot",
        "",
        List.of());

    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

    List<EntrySeed> collectedSeeds = new ArrayList<>();
    AtomicInteger sessionOpenCount = new AtomicInteger();
    AtomicInteger frontendToolSupplierCalls = new AtomicInteger();
    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            technicalConfig,
            "collect-code",
            List.of("--run", queuedRun.runId().value()),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              sessionOpenCount.incrementAndGet();
              return controllerServiceSession(
                  environment,
                  "src/main/java/fixture/Entry.java",
                  controllerServiceSource,
                  collectedSeeds);
            },
            () -> {
              frontendToolSupplierCalls.incrementAndGet();
              return new NodeFrontendSyntaxTool(
                  nodeExecutable,
                  FrontendToolIdentity.frameworkHelperScript(),
                  Duration.ofSeconds(5),
                  65_536);
            });

    String error = errorBytes.toString(StandardCharsets.UTF_8);
    Map<String, String> savedFiles = storeSnapshot(runStore);
    assertThat(exitCode).isEqualTo(4);
    assertThat(error)
        .contains("SOURCE_ANALYSIS_FAILED:FRONTEND_SYNTAX_TOOL_FAILED")
        .doesNotContain("TECHNICAL_CONFIGURATION_INVALID", physicalRoot.toString());
    assertThat(outputBytes.toString(StandardCharsets.UTF_8)).isEmpty();
    assertThat(sessionOpenCount).hasValue(1);
    assertThat(frontendToolSupplierCalls).hasValue(1);
    assertThat(Files.readString(nodeMarker, StandardCharsets.UTF_8)).isEqualTo("frontend-node\n");
    assertThat(collectedSeeds).isEmpty();
    assertThat(savedFiles.keySet())
        .anyMatch(path -> path.endsWith("/modules/05-java-analysis-readiness/module-receipt.json"));
    String entryPointsPath =
        savedFiles.keySet().stream()
            .filter(path -> path.endsWith("/02-application-discovery/entry-points.jsonl"))
            .findFirst()
            .orElseThrow();
    JsonNode savedEntry =
        JSON.readTree(
            Files.readString(runStore.resolve(entryPointsPath), StandardCharsets.UTF_8).strip());
    assertThat(savedEntry.path("route").asText()).isEqualTo("/orders/list");
    assertThat(savedFiles.keySet())
        .anyMatch(
            path -> path.endsWith("/02-application-discovery/application-discovery-receipt.json"));
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      assertThat(RunStoreBootstrap.reopenAnalysisRun(store, queuedRun.runId()).lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FAILED);
    }
  }

  @Test
  void queuedCollectRunWithChangedExternalCompilationInputPersistsBlockBeforeTools()
      throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("compilation-input-source"));
    writeReadySource(sourceRoot, "CompilationInput");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("compilation-input-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("compilation-input-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "compilation-input-source-preparation.yaml",
            sourceRoot,
            preparationWorkspace,
            runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertThat(JSON.readTree(prepared.stdout()).path("readiness").asText()).isEqualTo("READY");
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    Path technicalPolicySet = writeTechnicalPolicySet();
    Path launchMarkers = physicalRoot.resolve("compilation-input-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("compilation-input-jdt");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path compilationInput;
    Path dependencyJar;
    Path targetJdkRelease;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunOutput preparedOutput =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(preparationRunId))
              .orElseThrow();
      ExternalCompilationInputFixture inputFixture =
          writeValidExternalCompilationInput(
              physicalRoot, sourceRoot, preparedOutput.selectedSourceBasis());
      compilationInput = inputFixture.compilationInput();
      dependencyJar = inputFixture.dependencyJar();
      targetJdkRelease = inputFixture.targetJdkRelease();
    }

    JsonNode inputModule = JSON.readTree(compilationInput.toFile()).path("modules").path(0);
    Path classpathFile = Path.of(inputModule.path("classpathFile").asText());
    Path effectivePomFile = Path.of(inputModule.path("effectivePomFile").asText());
    Path targetJavaHome = Path.of(inputModule.path("targetJdkHome").asText());
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            inputModule.path("modulePath").asText(),
            classpathFile,
            effectivePomFile,
            targetJavaHome,
            jdtInstallation,
            technicalPolicySet);
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(
            new JavaReadinessPreparation()
                .prepare(v2ReadinessRequestFromConfiguredRuntime(technicalConfig))
                .status())
        .isEqualTo(JavaReadinessPreparation.Status.READY);

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunReference queuedRun =
          queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
      assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

      writeFixtureJar(dependencyJar, (byte) 2);
      Files.writeString(targetJdkRelease, "JAVA_VERSION=\"17.0.2\"\n", StandardCharsets.UTF_8);

      LocalRepositoryAnalysisAgent agent = configuredTechnicalAgent(technicalConfig, store);
      AnalysisRunReference completed =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queuedRun.runId(), AnalysisExecutionIntent.COLLECT_CODE, null, null));
      assertThat(completed.runId()).isEqualTo(queuedRun.runId());
      assertThat(completed.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FAILED);

      AnalysisRunOutput saved = agent.inspect(queuedRun.runId().value()).output();
      assertThat(saved).isNotNull();
      assertThat(saved.technicalOutput()).isNotNull();
      assertThat(saved.technicalOutput().continuationStatus())
          .isEqualTo(TechnicalContinuationStatus.BLOCKED);
      assertThat(saved.technicalOutput().readinessReport()).isNotNull();
      assertThat(saved.technicalOutput().applicationDiscovery()).isNull();
      assertThat(saved.technicalOutput().navigation()).isNull();
      assertThat(saved.technicalOutput().availableOutputs().toString())
          .contains("JAVA_ANALYSIS_READINESS")
          .doesNotContain("APPLICATION_DISCOVERY", "JAVA_CODE_INDEX");
      assertThat(saved.technicalOutput().problems())
          .extracting(TechnicalProblemReference::code)
          .containsExactly("JAVA_COMPILATION_INPUT_CHANGED");
      assertThat(Files.exists(launchMarkers)).isFalse();

      CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(technicalPolicySet, canonicalJson);
      CanonicalModuleArtifactStore modules =
          new FileSystemCanonicalModuleArtifactStore(
              store,
              canonicalJson,
              policies,
              new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096));
      String readinessJson =
          modules.reopen(saved.technicalOutput().readinessReport()).payloads().stream()
              .filter(
                  payload -> payload.descriptor().fileName().equals("java-analysis-readiness.json"))
              .findFirst()
              .map(
                  payload ->
                      new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8))
              .orElseThrow();
      assertThat(JSON.readTree(readinessJson).path("problems").findValuesAsText("code"))
          .contains("JAVA_COMPILATION_INPUT_CHANGED");
    }
  }

  @Test
  void v2CollectCodePersistsPrivateCompilationInputSidecarBeforeExecution() throws Exception {
    V2QueuedCompilationFixture fixture = queueV2CompilationFixture("v2-sidecar-create");
    Path sidecar = privateCompilationInputSidecar(fixture.runStore(), fixture.queuedRun());

    assertThat(sidecar).isRegularFile();
    JsonNode document = JSON.readTree(Files.readAllBytes(sidecar));
    assertThat(document.path("schemaVersion").asText()).isEqualTo("java-compilation-input-v2");
    assertThat(document.path("sourcePreparationRunId").asText())
        .isEqualTo(fixture.preparationRunId());
    assertThat(document.path("sourceVersionId").asText()).isEqualTo(fixture.sourceVersion());
    assertThat(document.path("effectiveScopeDigest").asText())
        .isEqualTo(fixture.selectedSourceBasis().effectiveScopeDigest().value());
    assertThat(document.path("compilationInputDigest").asText()).matches("[0-9a-f]{64}");

    JsonNode module = document.path("modules").get(0);
    assertThat(document.path("modules").size()).isEqualTo(1);
    assertThat(module.path("modulePath").asText()).isEqualTo(".");
    assertThat(module.path("sourceRoots").toString()).isEqualTo("[\"src/main/java\"]");
    assertThat(module.path("release").asText()).isEqualTo("17");
    assertThat(module.path("source").isNull()).isTrue();
    assertThat(module.path("target").isNull()).isTrue();
    assertThat(module.path("targetJdkVersion").asText()).isEqualTo("17");
    assertThat(module.path("executionEnvironmentName").asText()).isEqualTo("JavaSE-17");
    assertThat(module.path("sourceModuleDependencies").size()).isZero();
    assertThat(module.path("classpathExportDigest").asText()).matches("[0-9a-f]{64}");
    assertThat(module.path("orderedClasspathSha256").get(0).asText())
        .isEqualTo(sha256Hex(Files.readAllBytes(fixture.official().dependencyJar())));
    assertThat(module.path("projectFingerprint").asText()).matches("[0-9a-f]{64}");

    JsonNode raw = document.path("rawMavenInput").path("modules").get(0);
    assertThat(raw.path("projectPomSha256").asText())
        .isEqualTo(sha256Hex(Files.readAllBytes(fixture.sourceRoot().resolve("pom.xml"))));
    assertThat(raw.path("classpathFileSha256").asText())
        .isEqualTo(sha256Hex(Files.readAllBytes(fixture.official().classpathFile())));
    assertThat(raw.path("effectivePomSha256").asText())
        .isEqualTo(sha256Hex(Files.readAllBytes(fixture.official().effectivePomFile())));
    assertThat(raw.path("targetJdkReleaseSha256").asText())
        .isEqualTo(
            sha256Hex(Files.readAllBytes(fixture.official().targetJavaHome().resolve("release"))));
    assertThat(raw.path("targetJdkLauncherSha256").asText())
        .isEqualTo(
            sha256Hex(
                Files.readAllBytes(
                    fixture.official().targetJavaHome().resolve("bin").resolve("java"))));
  }

  @Test
  void v2QueuedCollectRunWithMissingPrivateCompilationInputSidecarBlocksBeforeJdt()
      throws Exception {
    V2QueuedCompilationFixture fixture = queueV2CompilationFixture("v2-sidecar-missing");
    Path sidecar = privateCompilationInputSidecar(fixture.runStore(), fixture.queuedRun());
    Files.deleteIfExists(sidecar);
    AtomicInteger sessionOpenCount = new AtomicInteger();

    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      LocalRepositoryAnalysisAgent agent =
          configuredTechnicalAgent(
              fixture.technicalConfig(),
              store,
              environment -> {
                sessionOpenCount.incrementAndGet();
                return emptyCatalogSession(environment);
              });
      AnalysisRunReference completed =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  fixture.queuedRun().runId(), AnalysisExecutionIntent.COLLECT_CODE, null, null));

      assertThat(completed.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput saved = agent.inspect(fixture.queuedRun().runId().value()).output();
      assertThat(saved).isNotNull();
      assertThat(saved.technicalOutput()).isNotNull();
      assertThat(saved.technicalOutput().continuationStatus())
          .isEqualTo(TechnicalContinuationStatus.BLOCKED);
      assertThat(saved.technicalOutput().problems())
          .extracting(TechnicalProblemReference::code)
          .containsExactly("JAVA_COMPILATION_INPUT_SIDECAR_MISSING");
      assertThat(saved.technicalOutput().applicationDiscovery()).isNull();
      assertThat(saved.technicalOutput().navigation()).isNull();
      assertThat(sessionOpenCount).hasValue(0);
    }
  }

  @Test
  void v2QueuedCollectRunWithCorruptPrivateCompilationInputSidecarBlocksBeforeJdt()
      throws Exception {
    V2QueuedCompilationFixture fixture = queueV2CompilationFixture("v2-sidecar-corrupt");
    Path sidecar = privateCompilationInputSidecar(fixture.runStore(), fixture.queuedRun());
    Files.writeString(sidecar, "{\"schemaVersion\":\"not-v2\"}\n", StandardCharsets.UTF_8);
    AtomicInteger sessionOpenCount = new AtomicInteger();

    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      LocalRepositoryAnalysisAgent agent =
          configuredTechnicalAgent(
              fixture.technicalConfig(),
              store,
              environment -> {
                sessionOpenCount.incrementAndGet();
                return emptyCatalogSession(environment);
              });
      AnalysisRunReference completed =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  fixture.queuedRun().runId(), AnalysisExecutionIntent.COLLECT_CODE, null, null));

      assertThat(completed.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput saved = agent.inspect(fixture.queuedRun().runId().value()).output();
      assertThat(saved).isNotNull();
      assertThat(saved.technicalOutput()).isNotNull();
      assertThat(saved.technicalOutput().continuationStatus())
          .isEqualTo(TechnicalContinuationStatus.BLOCKED);
      assertThat(saved.technicalOutput().problems())
          .extracting(TechnicalProblemReference::code)
          .containsExactly("JAVA_COMPILATION_INPUT_SIDECAR_INVALID");
      assertThat(saved.technicalOutput().applicationDiscovery()).isNull();
      assertThat(saved.technicalOutput().navigation()).isNull();
      assertThat(sessionOpenCount).hasValue(0);
    }
  }

  @Test
  void collectCodeReadinessDisclosesUnconfirmedDiagnosticCoverageWithoutCompletionProof()
      throws Exception {
    V2QueuedCompilationFixture fixture = queueV2CompilationFixture("v2-diagnostic-coverage");

    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      LocalRepositoryAnalysisAgent agent =
          configuredTechnicalAgent(
              fixture.technicalConfig(),
              store,
              TechnicalAnalysisSourceAdmissionTest::emptyCatalogSession);
      AnalysisRunReference completed =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  fixture.queuedRun().runId(), AnalysisExecutionIntent.COLLECT_CODE, null, null));

      assertThat(completed.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FINISHED);
      AnalysisRunOutput saved = agent.inspect(fixture.queuedRun().runId().value()).output();
      assertThat(saved).isNotNull();
      assertThat(saved.technicalOutput()).isNotNull();
      assertThat(saved.technicalOutput().readinessReport()).isNotNull();

      CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(fixture.technicalPolicySet(), canonicalJson);
      CanonicalModuleArtifactStore modules =
          new FileSystemCanonicalModuleArtifactStore(
              store,
              canonicalJson,
              policies,
              new ArtifactStoreLimits(64, 64L * 1024L, 256L * 1024L * 1024L, 4_096));
      JsonNode readiness =
          modules.reopen(saved.technicalOutput().readinessReport()).payloads().stream()
              .filter(
                  payload -> payload.descriptor().fileName().equals("java-analysis-readiness.json"))
              .findFirst()
              .map(
                  payload -> {
                    try {
                      return JSON.readTree(payload.canonicalUtf8().copyToByteArray());
                    } catch (IOException failure) {
                      throw new AssertionError("saved readiness report is not JSON", failure);
                    }
                  })
              .orElseThrow();

      assertThat(readiness.path("diagnosticCoverage").asText())
          .as("JDT startup is not proof that every source file received final diagnostics")
          .isEqualTo("UNCONFIRMED")
          .isNotEqualTo("NO_READINESS_PROBLEMS");
    }
  }

  @Test
  void queuedBlockedCompilationInputRejectsChangedMalformedEffectivePomBeforeJdt()
      throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("v2-blocked-pom-change-source"));
    writeReadySource(sourceRoot, "BlockedPomChange");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>v2-blocked-pom-change</artifactId>
          <version>1.0</version>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("v2-blocked-pom-change-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("v2-blocked-pom-change-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "v2-blocked-pom-change-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    V2OfficialCompilationOutputs official =
        writeV2OfficialCompilationOutputs(physicalRoot, sourceRoot);
    Files.writeString(
        official.effectivePomFile(), "<project><broken></project>first\n", StandardCharsets.UTF_8);
    Path technicalPolicySet = writeTechnicalPolicySet();
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("v2-blocked-pom-change-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            ".",
            official.classpathFile(),
            official.effectivePomFile(),
            official.targetJavaHome(),
            fakeToolchain.jdtInstallation(),
            technicalPolicySet,
            fakeToolchain.toolJavaHome());
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(
            new JavaReadinessPreparation()
                    .prepare(v2ReadinessRequestFromConfiguredRuntime(technicalConfig))
                    .problems()
                    .stream()
                    .map(JavaReadinessPreparation.Problem::code)
                    .toList())
        .containsExactly("JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED");

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunReference queuedRun =
          queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
      assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

      Files.writeString(
          official.effectivePomFile(),
          "<project><broken></project>second\n",
          StandardCharsets.UTF_8);

      LocalRepositoryAnalysisAgent agent =
          configuredTechnicalAgent(
              technicalConfig,
              store,
              environment -> {
                throw new AssertionError("blocked compilation input must not open JDT");
              });
      AnalysisRunReference completed =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queuedRun.runId(), AnalysisExecutionIntent.COLLECT_CODE, null, null));

      assertThat(completed.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput saved = agent.inspect(queuedRun.runId().value()).output();
      assertThat(saved).isNotNull();
      assertThat(saved.technicalOutput()).isNotNull();
      assertThat(saved.technicalOutput().continuationStatus())
          .isEqualTo(TechnicalContinuationStatus.BLOCKED);
      assertThat(saved.technicalOutput().problems())
          .extracting(TechnicalProblemReference::code)
          .containsExactly("JAVA_COMPILATION_INPUT_CHANGED");
      assertThat(saved.technicalOutput().applicationDiscovery()).isNull();
      assertThat(saved.technicalOutput().navigation()).isNull();
    }
  }

  @Test
  void v2CollectCodeWithMissingProjectDirectoryPersistsBlockedR1() throws Exception {
    V2QueuedCompilationFixture fixture = queueV2CompilationFixture("v2-missing-project-directory");
    Path technicalConfig = fixture.technicalConfig();
    Path missingProjectDirectory =
        fixture.sourceRoot().resolveSibling("v2-missing-project-directory-unavailable");
    String withUnavailableProjectDirectory =
        Files.readString(technicalConfig, StandardCharsets.UTF_8)
            .replaceFirst(
                "(?m)^[ \\t]*projectDirectory:[^\\r\\n]*(?:\\R|$)",
                "    projectDirectory: " + yamlQuoted(missingProjectDirectory) + "\n");
    Files.writeString(technicalConfig, withUnavailableProjectDirectory, StandardCharsets.UTF_8);
    assertThat(Files.exists(missingProjectDirectory)).isFalse();

    Map<String, String> before = storeSnapshot(fixture.runStore());
    CliResult result = execute(technicalConfig, "collect-code");
    Map<String, String> after = storeSnapshot(fixture.runStore());

    assertThat(result.exitCode()).as(result.stderr()).isEqualTo(3);
    assertThat(result.stderr()).isEmpty();
    JsonNode envelope = JSON.readTree(result.stdout());
    String blockedRunId = envelope.path("runId").asText();
    assertThat(blockedRunId).matches("analysis-run:[0-9a-f]{64}");
    assertThat(blockedRunId).isNotEqualTo(fixture.queuedRun().runId().value());
    assertThat(envelope.path("continuationStatus").asText()).isEqualTo("BLOCKED");
    assertThat(envelope.path("problems").findValuesAsText("code"))
        .contains("JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED");
    assertThat(after).isNotEqualTo(before);

    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      AnalysisRunId runId = AnalysisRunId.parse(blockedRunId);
      assertThat(RunStoreBootstrap.reopenAnalysisRun(store, runId).lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput saved =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, runId).orElseThrow();
      assertThat(saved.technicalOutput()).isNotNull();
      assertThat(saved.technicalOutput().continuationStatus())
          .isEqualTo(TechnicalContinuationStatus.BLOCKED);
      assertThat(saved.technicalOutput().readinessReport()).isNotNull();
      assertThat(saved.technicalOutput().applicationDiscovery()).isNull();
      assertThat(saved.technicalOutput().navigation()).isNull();

      CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
      CanonicalArtifactPolicyRegistry policies =
          SourceAnalysisTestPolicyRegistry.load(fixture.technicalPolicySet(), canonicalJson);
      CanonicalModuleArtifactStore modules =
          new FileSystemCanonicalModuleArtifactStore(
              store,
              canonicalJson,
              policies,
              new ArtifactStoreLimits(64, 64L * 1024L * 1024L, 256L * 1024L * 1024L, 4_096));
      String readinessJson =
          modules.reopen(saved.technicalOutput().readinessReport()).payloads().stream()
              .filter(
                  payload -> payload.descriptor().fileName().equals("java-analysis-readiness.json"))
              .findFirst()
              .map(
                  payload ->
                      new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8))
              .orElseThrow();
      assertThat(readinessJson)
          .contains(
              "JAVA_COMPILATION_INPUT_PROJECT_SETTINGS_UNVERIFIED",
              "module .",
              "project directory");
    }
  }

  @Test
  void completedV2R1RunsR2AndR3AfterExternalMavenOutputsAreRemoved() throws Exception {
    V2QueuedCompilationFixture fixture = queueV2CompilationFixture("v2-saved-r1-reuse");
    AtomicInteger javaSessionOpens = new AtomicInteger();
    AtomicInteger frontendToolRequests = new AtomicInteger();
    AnalysisRunReference r1;

    try (RunStoreHandle store = RunStoreBootstrap.open(fixture.runStore())) {
      LocalRepositoryAnalysisAgent agent =
          configuredTechnicalAgent(
              fixture.technicalConfig(),
              store,
              environment -> {
                javaSessionOpens.incrementAndGet();
                return emptyCatalogSession(environment);
              });
      r1 =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  fixture.queuedRun().runId(), AnalysisExecutionIntent.COLLECT_CODE, null, null));
      assertThat(r1.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FINISHED);
    }
    assertThat(javaSessionOpens).hasValue(1);

    Files.deleteIfExists(fixture.official().classpathFile());
    Files.deleteIfExists(fixture.official().effectivePomFile());
    Files.deleteIfExists(fixture.official().dependencyJar());
    deleteTree(fixture.official().targetJavaHome());

    Path persistenceConfig =
        writePersistenceOnlyTechnicalConfig(
            fixture.preparationRunId(),
            fixture.runStore(),
            fixture.preparedSourceArchive(),
            fixture.technicalPolicySet());
    CliResult persistence =
        executeConfiguredWithoutTools(
            persistenceConfig,
            "analyze-persistence",
            "--code-run",
            r1.runId().value(),
            javaSessionOpens,
            frontendToolRequests);
    assertThat(persistence.exitCode())
        .withFailMessage("stdout=%s stderr=%s", persistence.stdout(), persistence.stderr())
        .isZero();
    assertThat(persistence.stderr()).isEmpty();
    JsonNode r2Envelope = JSON.readTree(persistence.stdout());
    assertThat(r2Envelope.path("operation").asText()).isEqualTo("ANALYZE_PERSISTENCE");
    assertThat(r2Envelope.path("resultStatus").asText()).isEqualTo("COMPLETED");
    AnalysisRunId r2 = AnalysisRunId.parse(r2Envelope.path("runId").asText());

    Path materialsConfig =
        writeReadingMaterialsOnlyTechnicalConfig(
            fixture.preparationRunId(),
            fixture.runStore(),
            fixture.preparedSourceArchive(),
            fixture.technicalPolicySet());
    CliResult materials =
        executeConfiguredWithoutTools(
            materialsConfig,
            "assemble-materials",
            "--persistence-run",
            r2.value(),
            javaSessionOpens,
            frontendToolRequests);
    assertThat(materials.exitCode())
        .withFailMessage("stdout=%s stderr=%s", materials.stdout(), materials.stderr())
        .isZero();
    assertThat(materials.stderr()).isEmpty();
    JsonNode r3Envelope = JSON.readTree(materials.stdout());
    assertThat(r3Envelope.path("operation").asText()).isEqualTo("ASSEMBLE_MATERIALS");
    assertThat(r3Envelope.path("resultStatus").asText()).isEqualTo("COMPLETED");
    assertThat(javaSessionOpens).hasValue(1);
    assertThat(frontendToolRequests).hasValue(0);
  }

  @Test
  void v2QueuedCollectRunWithChangedOfficialJarPersistsBlockBeforeTools() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("v2-input-change-source"));
    writeReadySource(sourceRoot, "V2InputChange");
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>source-v2inputchange</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """,
        StandardCharsets.UTF_8);
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("v2-input-change-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("v2-input-change-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "v2-input-change-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertThat(JSON.readTree(prepared.stdout()).path("readiness").asText()).isEqualTo("READY");
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    V2OfficialCompilationOutputs official =
        writeV2OfficialCompilationOutputs(physicalRoot, sourceRoot);
    Path technicalPolicySet = writeTechnicalPolicySet();
    Path launchMarkers = physicalRoot.resolve("v2-input-change-unexpected-tool-starts.log");
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve("v2-input-change-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            ".",
            official.classpathFile(),
            official.effectivePomFile(),
            official.targetJavaHome(),
            fakeToolchain.jdtInstallation(),
            technicalPolicySet,
            fakeToolchain.toolJavaHome());
    AnalysisRunRequest queuedRequest = collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(
            new JavaReadinessPreparation()
                .prepare(v2ReadinessRequestFromConfiguredRuntime(technicalConfig))
                .status())
        .isEqualTo(JavaReadinessPreparation.Status.READY);

    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      LocalRepositoryAnalysisAgent agent = configuredTechnicalAgent(technicalConfig, store);
      AnalysisRunReference queuedRun =
          queueConfiguredCollectCodeRun(technicalConfig, store, queuedRequest);
      assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);

      writeFixtureJar(official.dependencyJar(), (byte) 2);
      AnalysisRunReference completed =
          agent.executeStep(
              new AnalysisStepExecutionRequest(
                  queuedRun.runId(), AnalysisExecutionIntent.COLLECT_CODE, null, null));

      assertThat(completed.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput saved = agent.inspect(queuedRun.runId().value()).output();
      assertThat(saved).isNotNull();
      assertThat(saved.technicalOutput()).isNotNull();
      assertThat(saved.technicalOutput().continuationStatus())
          .isEqualTo(TechnicalContinuationStatus.BLOCKED);
      assertThat(saved.technicalOutput().readinessReport()).isNotNull();
      assertThat(saved.technicalOutput().applicationDiscovery()).isNull();
      assertThat(saved.technicalOutput().navigation()).isNull();
      assertThat(saved.technicalOutput().problems())
          .extracting(TechnicalProblemReference::code)
          .containsExactly("JAVA_COMPILATION_INPUT_CHANGED");
      assertThat(Files.exists(launchMarkers)).isFalse();
    }
  }

  @Test
  void completedSourcePreparationRunIsNotSilentlyAcceptedAsTechnicalRunOption() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("wrong-run-source"));
    writeReadySource(sourceRoot, "WrongRun");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("wrong-run-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("wrong-run-analysis-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "wrong-run-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("READY");
    String completedPreparationRunId = preparedEnvelope.path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, completedPreparationRunId);

    Path launchMarkers = physicalRoot.resolve("wrong-run-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("wrong-run-jdt-installation");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path nodeExecutable = physicalRoot.resolve("wrong-run-node");
    writeMarkerScript(nodeExecutable, "node", launchMarkers);
    Path resolverTool = physicalRoot.resolve("wrong-run-fixed-resolver");
    writeMarkerScript(resolverTool, "resolver", launchMarkers);
    V2OfficialCompilationOutputs official =
        writeV2OfficialCompilationOutputs(physicalRoot, sourceRoot);
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            completedPreparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            ".",
            official.classpathFile(),
            official.effectivePomFile(),
            official.targetJavaHome(),
            jdtInstallation,
            writeTechnicalPolicySet());
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);

    CliResult result = execute(technicalConfig, "collect-code", "--run", completedPreparationRunId);
    String publicResult = result.stdout() + result.stderr();
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("TECHNICAL_ARGUMENTS_INVALID")
              .doesNotContain("TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
        });
  }

  @Test
  void queuedCollectRunBoundToAnotherReadySourceBasisIsRejectedBeforeToolsOrStoreMutation()
      throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceA = Files.createDirectory(physicalRoot.resolve("source-a"));
    Path sourceB = Files.createDirectory(physicalRoot.resolve("source-b"));
    writeReadySource(sourceA, "QueueBasisA");
    writeReadySource(sourceB, "QueueBasisB");
    Path preparationWorkspaceA = Files.createDirectory(physicalRoot.resolve("preparations-a"));
    Path preparationWorkspaceB = Files.createDirectory(physicalRoot.resolve("preparations-b"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("analysis-store"));
    Path preparationConfigA =
        writeSourcePreparationConfig(
            "source-preparation-a.yaml", sourceA, preparationWorkspaceA, runStore);
    Path preparationConfigB =
        writeSourcePreparationConfig(
            "source-preparation-b.yaml", sourceB, preparationWorkspaceB, runStore);

    CliResult preparedA = execute(preparationConfigA, "prepare-source", "--format", "json");
    CliResult preparedB = execute(preparationConfigB, "prepare-source", "--format", "json");
    assertThat(preparedA.exitCode()).withFailMessage("stage=%s", preparedA.stderr()).isZero();
    assertThat(preparedB.exitCode()).withFailMessage("stage=%s", preparedB.stderr()).isZero();
    String sourcePreparationRunA = JSON.readTree(preparedA.stdout()).path("runId").asText();
    String sourcePreparationRunB = JSON.readTree(preparedB.stdout()).path("runId").asText();
    assertThat(sourcePreparationRunA).isNotEqualTo(sourcePreparationRunB);
    String sourceVersionA =
        assertIndependentlyReopenableReadyR0(preparationConfigA, sourcePreparationRunA);
    String sourceVersionB =
        assertIndependentlyReopenableReadyR0(preparationConfigB, sourcePreparationRunB);
    assertThat(sourceVersionA).isNotEqualTo(sourceVersionB);

    V2OfficialCompilationOutputs officialA =
        writeV2OfficialCompilationOutputs(physicalRoot, sourceA);

    AnalysisRunId readySourceRunB = AnalysisRunId.parse(sourcePreparationRunB);
    AnalysisRunOutput readySourceOutputB;
    AnalysisRunReference queuedTechnicalRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      readySourceOutputB =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, readySourceRunB).orElseThrow();
      AnalysisRunRequest request =
          AnalysisRunRequest.technical(
              readySourceOutputB.selectedSourceBasis(),
              new AnalysisRunRequest.TechnicalAnalysisInputs(
                  AnalysisRunRequest.TechnicalOperation.COLLECT_CODE,
                  technicalReference("technical-profile", 'a'),
                  technicalReference("resource-budget", 'b'),
                  technicalReference("schema-bundle", 'c'),
                  technicalReference("toolchain", 'd'),
                  technicalReference("artifact-policy-registry", 'e'),
                  readySourceOutputB.sourcePreparationCheckpoint()));
      queuedTechnicalRun = RunStoreBootstrap.queueAnalysisRun(store, request);
      assertThat(
              RunStoreBootstrap.reopenPersistedAnalysisRunRequest(store, queuedTechnicalRun.runId())
                  .request())
          .isEqualTo(request);
    }
    assertThat(queuedTechnicalRun.lifecycleState().name()).isEqualTo("QUEUED");
    assertThat(queuedTechnicalRun.runId()).isNotEqualTo(readySourceRunB);

    Path launchMarkers = physicalRoot.resolve("queued-source-mismatch-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("queued-source-mismatch-jdt");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path nodeExecutable = physicalRoot.resolve("queued-source-mismatch-node");
    writeMarkerScript(nodeExecutable, "node", launchMarkers);
    Path resolverTool = physicalRoot.resolve("queued-source-mismatch-resolver");
    writeMarkerScript(resolverTool, "resolver", launchMarkers);
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            sourcePreparationRunA,
            runStore,
            preparationWorkspaceA.resolve("prepared-source-archive"),
            sourceA,
            ".",
            officialA.classpathFile(),
            officialA.effectivePomFile(),
            officialA.targetJavaHome(),
            jdtInstallation,
            writeTechnicalPolicySet());
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);

    CliResult result =
        execute(technicalConfig, "collect-code", "--run", queuedTechnicalRun.runId().value());
    String publicResult = result.stdout() + result.stderr();
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("TECHNICAL_ARGUMENTS_INVALID")
              .doesNotContain("TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
        });
  }

  @Test
  void technicalConfigInspectReopensSavedReadyPreparationWithoutToolsOrStoreMutation()
      throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("inspect-source"));
    writeReadySource(sourceRoot, "Inspect");
    Path preparationWorkspace = Files.createDirectory(physicalRoot.resolve("inspect-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("inspect-analysis-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "inspect-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    String sourceVersionId =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    Path launchMarkers = physicalRoot.resolve("inspect-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("inspect-jdt-installation");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    Path nodeExecutable = physicalRoot.resolve("inspect-node");
    writeMarkerScript(nodeExecutable, "node", launchMarkers);
    Path resolverTool = physicalRoot.resolve("inspect-fixed-resolver");
    writeMarkerScript(resolverTool, "resolver", launchMarkers);
    Path technicalConfig =
        writeCollectOnlyTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            jdtInstallation,
            nodeExecutable,
            resolverTool);
    Map<String, String> storeBeforeInspect = storeSnapshot(runStore);

    CliResult result = execute(technicalConfig, "inspect", "--run", preparationRunId);
    Map<String, String> storeAfterInspect = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isZero();
          softly
              .assertThat(result.stdout())
              .contains(
                  "runId=" + preparationRunId,
                  "lifecycle=FINISHED",
                  "persistenceStatus=SAVED",
                  "readiness=READY",
                  "sourceVersionId=" + sourceVersionId);
          softly.assertThat(result.stderr()).isEmpty();
          softly.assertThat(Files.exists(launchMarkers)).isFalse();
          softly.assertThat(storeAfterInspect).isEqualTo(storeBeforeInspect);
        });
  }

  @Test
  void configuredInspectPreservesInvalidArtifactPolicyRegistryCodeWithoutOpeningTools()
      throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("invalid-policy-source"));
    writeReadySource(sourceRoot, "InvalidPolicy");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("invalid-policy-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("invalid-policy-analysis-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "invalid-policy-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    assertThat(JSON.readTree(prepared.stdout()).path("readiness").asText()).isEqualTo("READY");

    ObjectNode invalidPolicySet = JSON.createObjectNode();
    invalidPolicySet.put("schemaVersion", "artifact-policy-registry-policy-set-v1");
    ArrayNode invalidPolicies = invalidPolicySet.putArray("policies");
    invalidPolicies.add(
        policy(
            "Z_TEST_POLICY",
            "test-policy-v1",
            "z-test-policy",
            "application/json",
            "STANDALONE_JSON",
            false));
    invalidPolicies.add(
        policy(
            "A_TEST_POLICY",
            "test-policy-v1",
            "a-test-policy",
            "application/json",
            "STANDALONE_JSON",
            false));
    Path invalidPolicyRegistry = physicalRoot.resolve("invalid-artifact-policy-set.json");
    JSON.writeValue(invalidPolicyRegistry.toFile(), invalidPolicySet);

    Path toolStartMarker = physicalRoot.resolve("invalid-policy-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("invalid-policy-jdt");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", toolStartMarker);
    Path nodeExecutable = physicalRoot.resolve("invalid-policy-node");
    writeMarkerScript(nodeExecutable, "node", toolStartMarker);

    Path technicalConfig = physicalRoot.resolve("invalid-policy-technical.yaml");
    Files.writeString(
        technicalConfig,
        """
        schemaVersion: technical-analysis-config-v1
        source:
          preparationRunId: %s
        storage:
          root: %s
          preparedSourceArchive: %s
          sourcePreparationPolicyRegistry: %s
          artifactPolicyRegistry: %s
        java:
          jdtInstallation: %s
        frontend:
          enabled: true
          nodeExecutable: %s
        """
            .formatted(
                preparationRunId,
                yamlQuoted(runStore),
                yamlQuoted(preparationWorkspace.resolve("prepared-source-archive")),
                yamlQuoted(selectedSourcePreparationPolicySet()),
                yamlQuoted(invalidPolicyRegistry),
                yamlQuoted(jdtInstallation),
                yamlQuoted(nodeExecutable)),
        StandardCharsets.UTF_8);
    String absentTechnicalRunId = "analysis-run:" + "f".repeat(64);
    assertThat(absentTechnicalRunId).isNotEqualTo(preparationRunId);
    Map<String, String> storeBeforeInspect = storeSnapshot(runStore);

    CliResult result = execute(technicalConfig, "inspect", "--run", absentTechnicalRunId);
    Map<String, String> storeAfterInspect = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(result.stderr())
              .contains("ARTIFACT_POLICY_REGISTRY_INVALID")
              .doesNotContain("TECHNICAL_CONFIGURATION_INVALID");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(Files.exists(toolStartMarker)).isFalse();
          softly.assertThat(storeAfterInspect).isEqualTo(storeBeforeInspect);
        });
  }

  @Test
  void assembleMaterialsAcceptsOnlyReadingMaterialsConfigAndPreservesPersistenceRun()
      throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("materials-source"));
    writeReadySource(sourceRoot, "Materials");
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("materials-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("materials-analysis-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "materials-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("READY");
    String preparationRunId = preparedEnvelope.path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    String absentPersistenceRunId = "analysis-run:" + "0".repeat(64);
    assertThat(absentPersistenceRunId).isNotEqualTo(preparationRunId);
    Path technicalConfig =
        writeReadingMaterialsOnlyTechnicalConfig(
            preparationRunId, runStore, preparationWorkspace.resolve("prepared-source-archive"));
    Map<String, String> storeBeforeAttempt = storeSnapshot(runStore);

    CliResult result =
        execute(technicalConfig, "assemble-materials", "--persistence-run", absentPersistenceRunId);
    String publicResult = result.stdout() + result.stderr();
    Map<String, String> storeAfterAttempt = storeSnapshot(runStore);

    assertSoftly(
        softly -> {
          softly.assertThat(result.exitCode()).isEqualTo(2);
          softly
              .assertThat(publicResult)
              .contains("TECHNICAL_UPSTREAM_NOT_READY")
              .doesNotContain(
                  "TECHNICAL_CONFIGURATION_INVALID", "TECHNICAL_EXECUTION_NOT_CONNECTED");
          softly.assertThat(result.stdout()).isEmpty();
          softly.assertThat(storeAfterAttempt).isEqualTo(storeBeforeAttempt);
        });
  }

  private Path writeSourcePreparationConfig(
      Path sourceRoot, Path preparationWorkspace, Path runStore) throws IOException {
    return writeSourcePreparationConfig(
        "source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);
  }

  private Path writeSourcePreparationConfig(
      String configName, Path sourceRoot, Path preparationWorkspace, Path runStore)
      throws IOException {
    Path config = temporaryDirectory.resolve(configName);
    String yaml =
        """
        schemaVersion: source-preparation-config-v1
        source:
          kind: DIRECTORY
          identity: technical-admission-test
          root: %s
        exclusions: []
        limits:
          maxFiles: 32
          maxTotalBytes: 65536
        paths:
          preparationWorkspace: %s
          runStore: %s
        policyRegistry: %s
        """
            .formatted(
                yamlQuoted(sourceRoot),
                yamlQuoted(preparationWorkspace),
                yamlQuoted(runStore),
                yamlQuoted(selectedSourcePreparationPolicySet()));
    if (semanticPreparedSource) {
      yaml = yaml.replace("source-preparation-config-v1", "source-preparation-config-with-readiness-and-exclusions");
    }
    Files.writeString(config, yaml, StandardCharsets.UTF_8);
    return config.toAbsolutePath();
  }

  private static void writeReadySource(Path root, String className) throws IOException {
    Files.writeString(
        root.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>source-%s</artifactId>
          <version>1.0</version>
        </project>
        """
            .formatted(className.toLowerCase()),
        StandardCharsets.UTF_8);
    Path javaFile = root.resolve("src/main/java/fixture/Entry.java");
    Files.createDirectories(javaFile.getParent());
    Files.writeString(
        javaFile,
        "package fixture; final class " + className + "Entry {}\n",
        StandardCharsets.UTF_8);
  }

  private static Path writeFixtureJava8Home(Path home) throws IOException {
    Path launcher = home.resolve("bin/java");
    Files.createDirectories(launcher.getParent());
    Files.writeString(
        home.resolve("release"), "JAVA_VERSION=\"1.8.0_181\"\n", StandardCharsets.UTF_8);
    Files.writeString(launcher, "#!/bin/sh\nexit 0\n", StandardCharsets.UTF_8);
    Files.setPosixFilePermissions(
        launcher,
        EnumSet.of(
            PosixFilePermission.OWNER_READ,
            PosixFilePermission.OWNER_WRITE,
            PosixFilePermission.OWNER_EXECUTE));
    return home.toRealPath();
  }

  private static void writeSourceWithUnsupportedPrecompilePlugin(
      Path root, String className, Path externalMarker) throws IOException {
    writeReadySource(root, className);
    Files.writeString(
        root.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>source-%s</artifactId>
          <version>1.0</version>
          <build>
            <plugins>
              <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-antrun-plugin</artifactId>
                <version>3.1.0</version>
                <executions>
                  <execution>
                    <id>test-owned-never-execute</id>
                    <phase>generate-sources</phase>
                    <goals><goal>run</goal></goals>
                    <configuration>
                      <target>
                        <touch file="%s"/>
                      </target>
                    </configuration>
                  </execution>
                </executions>
              </plugin>
            </plugins>
          </build>
        </project>
        """
            .formatted(
                className.toLowerCase(), xmlAttribute(externalMarker.toAbsolutePath().toString())),
        StandardCharsets.UTF_8);
  }

  private String assertIndependentlyReopenableReadyR0(Path config, String runId) throws Exception {
    CliResult inspected = execute(config, "inspect", "--run", runId);
    assertThat(inspected.exitCode()).withFailMessage("stage=%s", inspected.stderr()).isZero();
    assertThat(inspected.stdout())
        .contains(runId, "persistenceStatus=SAVED", "readiness=READY", "sourceVersionId=snapshot:");
    String sourceVersionId =
        inspected
            .stdout()
            .lines()
            .filter(line -> line.startsWith("sourceVersionId="))
            .map(line -> line.substring("sourceVersionId=".length()))
            .findFirst()
            .orElseThrow(() -> new AssertionError("ready R0 omitted its source version"));

    CliResult artifact =
        execute(
            config,
            "artifact",
            "--run",
            runId,
            "--key",
            "source-preparation-result",
            "--max-bytes",
            "8192");
    assertThat(artifact.exitCode()).withFailMessage("stage=%s", artifact.stderr()).isZero();
    JsonNode result = JSON.readTree(artifact.stdout());
    assertThat(result.path("readiness").asText()).isEqualTo("READY");
    assertThat(result.path("sourceVersionId").asText()).isEqualTo(sourceVersionId);
    return sourceVersionId;
  }

  private Path writeTechnicalConfig(
      String preparationRunId,
      Path runStore,
      Path preparedSourceArchive,
      Path jdtInstallation,
      Path nodeExecutable,
      Path resolverTool,
      Path technicalPolicySet)
      throws IOException {
    return writeExternalCollectTechnicalConfig(
        preparationRunId,
        runStore,
        preparedSourceArchive,
        writeDeferredCompilationInput("deferred-technical-compilation-input.json"),
        jdtInstallation,
        technicalPolicySet);
  }

  private Path writePersistenceOnlyTechnicalConfig(
      String preparationRunId, Path runStore, Path preparedSourceArchive) throws IOException {
    return writePersistenceOnlyTechnicalConfig(
        preparationRunId, runStore, preparedSourceArchive, BASE_TECHNICAL_POLICY_SET);
  }

  private Path writePersistenceOnlyTechnicalConfig(
      String preparationRunId, Path runStore, Path preparedSourceArchive, Path technicalPolicySet)
      throws IOException {
    Path config = temporaryDirectory.resolve("technical-persistence-only.yaml");
    String yaml =
        """
        schemaVersion: technical-analysis-config-v1
        source:
          preparationRunId: %s
        storage:
          root: %s
          preparedSourceArchive: %s
          sourcePreparationPolicyRegistry: %s
          artifactPolicyRegistry: %s
        persistence:
          plugins: [mybatis]
        """
            .formatted(
                preparationRunId,
                yamlQuoted(runStore),
                yamlQuoted(preparedSourceArchive),
                yamlQuoted(selectedSourcePreparationPolicySet()),
                yamlQuoted(technicalPolicySet));
    Files.writeString(config, yaml, StandardCharsets.UTF_8);
    return config.toAbsolutePath();
  }

  private Path writeCollectOnlyTechnicalConfig(
      String preparationRunId,
      Path runStore,
      Path preparedSourceArchive,
      Path jdtInstallation,
      Path nodeExecutable,
      Path resolverTool)
      throws IOException {
    return writeExternalCollectTechnicalConfig(
        preparationRunId,
        runStore,
        preparedSourceArchive,
        writeDeferredCompilationInput("deferred-collect-compilation-input.json"),
        jdtInstallation,
        BASE_TECHNICAL_POLICY_SET);
  }

  private static AnalysisRunRequest queuedCollectCodeRequestWithMismatchedConfiguration(
      AnalysisRunRequest matchingRequest) {
    CanonicalJsonCodec json = new CanonicalJsonCodec();
    AnalysisRunRequest.TechnicalAnalysisInputs matching = matchingRequest.technicalAnalysisInputs();
    ObjectNode profile = JSON.createObjectNode();
    profile.put("schemaVersion", "technical-analysis-config-v1");
    profile.put("operation", AnalysisRunRequest.TechnicalOperation.COLLECT_CODE.name());
    profile.put("frontendEnabled", false);
    ObjectNode budget = JSON.createObjectNode();
    budget.put("resolutionTimeoutSeconds", 30);
    budget.put("maxDependencyCount", 100);
    budget.put("maxDependencyDepth", 11);
    budget.put("maxDownloadBytes", 16L * 1024L * 1024L);
    ObjectNode toolchain = JSON.createObjectNode();
    toolchain.put("targetPlatform", "JavaSE-17");
    return AnalysisRunRequest.technical(
        matchingRequest.selectedSourceBasis(),
        new AnalysisRunRequest.TechnicalAnalysisInputs(
            matching.operation(),
            SourceAnalysisExecution.reference("technical-profile", profile, json),
            SourceAnalysisExecution.reference("technical-resource-budget", budget, json),
            matching.schemaBundleRef(),
            SourceAnalysisExecution.reference("technical-toolchain", toolchain, json),
            matching.artifactPolicyRegistryRef(),
            matching.upstreamPublication()));
  }

  private Path writeBlockedCollectTechnicalConfig(
      String preparationRunId,
      Path runStore,
      Path preparedSourceArchive,
      Path jdtInstallation,
      Path technicalPolicySet)
      throws IOException {
    return writeExternalCollectTechnicalConfig(
        preparationRunId,
        runStore,
        preparedSourceArchive,
        writeDeferredCompilationInput("deferred-blocked-compilation-input.json"),
        jdtInstallation,
        technicalPolicySet);
  }

  private Path writeDeferredCompilationInput(String fileName) throws IOException {
    Path input = temporaryDirectory.resolve(fileName);
    Files.writeString(input, "{}", StandardCharsets.UTF_8);
    return input.toAbsolutePath();
  }

  private static JavaReadinessPreparation.Request readinessRequestFromConfiguredRuntime(
      Path technicalConfig) throws Exception {
    Class<?> runtime = TechnicalAnalysisConfiguredRuntime.class;
    Class<?> configurationType = Class.forName(runtime.getName() + "$Configuration");
    Class<?> invocationType = Class.forName(runtime.getName() + "$Invocation");
    Object invocation = defaultCollectCodeInvocation(runtime);
    Method load = configurationType.getDeclaredMethod("load", Path.class, invocationType);
    load.setAccessible(true);
    Object configuration = invokePrivate(load, null, technicalConfig, invocation);

    Class<?> readySourceType = Class.forName(runtime.getName() + "$ReadySourcePreparation");
    Method reopen = configurationType.getDeclaredMethod("reopenSavedSourcePreparationReady");
    reopen.setAccessible(true);
    Object readySource = invokePrivate(reopen, configuration);

    Method javaConfigurationMethod = configurationType.getDeclaredMethod("technicalJavaConfig");
    javaConfigurationMethod.setAccessible(true);
    Object javaConfiguration = invokePrivate(javaConfigurationMethod, configuration);
    Method buildReadinessRequest =
        configurationType.getDeclaredMethod(
            "javaReadinessRequest", readySourceType, javaConfiguration.getClass());
    buildReadinessRequest.setAccessible(true);
    return (JavaReadinessPreparation.Request)
        invokePrivate(buildReadinessRequest, configuration, readySource, javaConfiguration);
  }

  private static JavaReadinessPreparation.V2Request v2ReadinessRequestFromConfiguredRuntime(
      Path technicalConfig) throws Exception {
    Class<?> runtime = TechnicalAnalysisConfiguredRuntime.class;
    Class<?> configurationType = Class.forName(runtime.getName() + "$Configuration");
    Class<?> invocationType = Class.forName(runtime.getName() + "$Invocation");
    Object invocation = defaultCollectCodeInvocation(runtime);
    Method load = configurationType.getDeclaredMethod("load", Path.class, invocationType);
    load.setAccessible(true);
    Object configuration = invokePrivate(load, null, technicalConfig, invocation);

    Class<?> readySourceType = Class.forName(runtime.getName() + "$ReadySourcePreparation");
    Method reopen = configurationType.getDeclaredMethod("reopenSavedSourcePreparationReady");
    reopen.setAccessible(true);
    Object readySource = invokePrivate(reopen, configuration);

    Method javaConfigurationMethod = configurationType.getDeclaredMethod("technicalJavaConfig");
    javaConfigurationMethod.setAccessible(true);
    Object javaConfiguration = invokePrivate(javaConfigurationMethod, configuration);
    Method buildReadinessRequest =
        configurationType.getDeclaredMethod(
            "javaReadinessRequest", readySourceType, javaConfiguration.getClass());
    buildReadinessRequest.setAccessible(true);
    return (JavaReadinessPreparation.V2Request)
        invokePrivate(buildReadinessRequest, configuration, readySource, javaConfiguration);
  }

  private static AnalysisRunRequest collectRequestFromConfiguredRuntime(Path technicalConfig)
      throws Exception {
    return collectRequestFromConfiguredRuntime(technicalConfig, null);
  }

  private static AnalysisRunRequest collectRequestFromConfiguredRuntime(
      Path technicalConfig, FrontendToolIdentity frontendToolIdentity) throws Exception {
    Class<?> runtime = TechnicalAnalysisConfiguredRuntime.class;
    Class<?> configurationType = Class.forName(runtime.getName() + "$Configuration");
    Class<?> invocationType = Class.forName(runtime.getName() + "$Invocation");
    Object invocation = defaultCollectCodeInvocation(runtime);
    Method load = configurationType.getDeclaredMethod("load", Path.class, invocationType);
    load.setAccessible(true);
    Object configuration = invokePrivate(load, null, technicalConfig, invocation);

    Class<?> readySourceType = Class.forName(runtime.getName() + "$ReadySourcePreparation");
    Method reopen = configurationType.getDeclaredMethod("reopenSavedSourcePreparationReady");
    reopen.setAccessible(true);
    Object readySource = invokePrivate(reopen, configuration);
    Method javaConfigurationMethod = configurationType.getDeclaredMethod("technicalJavaConfig");
    javaConfigurationMethod.setAccessible(true);
    Object javaConfiguration = invokePrivate(javaConfigurationMethod, configuration);
    Method sourceTextsMethod = readySourceType.getDeclaredMethod("sourceTexts");
    sourceTextsMethod.setAccessible(true);
    VerifiedSourceTextSet sourceTexts =
        (VerifiedSourceTextSet) invokePrivate(sourceTextsMethod, readySource);
    Method frontendConfigurationMethod =
        configurationType.getDeclaredMethod("technicalFrontendConfig", VerifiedSourceTextSet.class);
    frontendConfigurationMethod.setAccessible(true);
    Object frontendConfiguration =
        invokePrivate(frontendConfigurationMethod, configuration, sourceTexts);

    CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    ObjectNode document = SourceAnalysisExecution.readConfiguration(technicalConfig, canonicalJson);
    Path configuredPolicyPath =
        Path.of(document.path("storage").path("artifactPolicyRegistry").asText());
    CanonicalArtifactPolicyRegistry policies =
        SourceAnalysisExecution.loadPolicies(configuredPolicyPath, canonicalJson);
    Method collectRequestMethod =
        java.util.Arrays.stream(configurationType.getDeclaredMethods())
            .filter(method -> method.getName().equals("collectCodeRequest"))
            .filter(method -> method.getParameterCount() == (frontendToolIdentity == null ? 5 : 6))
            .findFirst()
            .orElseThrow(() -> new AssertionError("configured collect request seam is missing"));
    collectRequestMethod.setAccessible(true);
    Object[] requestArguments =
        frontendToolIdentity == null
            ? new Object[] {
              readySource,
              policies.reference(),
              canonicalJson,
              javaConfiguration,
              frontendConfiguration
            }
            : new Object[] {
              readySource,
              policies.reference(),
              canonicalJson,
              javaConfiguration,
              frontendConfiguration,
              frontendToolIdentity
            };
    return (AnalysisRunRequest)
        invokePrivate(collectRequestMethod, configuration, requestArguments);
  }

  private static LocalRepositoryAnalysisAgent configuredTechnicalAgent(
      Path technicalConfig, RunStoreHandle store) throws Exception {
    return configuredTechnicalAgent(
        technicalConfig, store, TechnicalAnalysisSourceAdmissionTest::emptyCatalogSession);
  }

  private static LocalRepositoryAnalysisAgent configuredTechnicalAgent(
      Path technicalConfig,
      RunStoreHandle store,
      java.util.function.Function<JavaCompilationEnvironment, JavaCodeSession> sessionOpener)
      throws Exception {
    Class<?> runtime = TechnicalAnalysisConfiguredRuntime.class;
    Class<?> configurationType = Class.forName(runtime.getName() + "$Configuration");
    Class<?> invocationType = Class.forName(runtime.getName() + "$Invocation");
    Object invocation = defaultCollectCodeInvocation(runtime);
    Method load = configurationType.getDeclaredMethod("load", Path.class, invocationType);
    load.setAccessible(true);
    Object configuration = invokePrivate(load, null, technicalConfig, invocation);
    Class<?> readySourceType = Class.forName(runtime.getName() + "$ReadySourcePreparation");
    Method reopen = configurationType.getDeclaredMethod("reopenSavedSourcePreparationReady");
    reopen.setAccessible(true);
    Object readySource = invokePrivate(reopen, configuration);
    Method sourceTextsMethod = readySourceType.getDeclaredMethod("sourceTexts");
    sourceTextsMethod.setAccessible(true);
    VerifiedSourceTextSet sourceTexts =
        (VerifiedSourceTextSet) invokePrivate(sourceTextsMethod, readySource);
    Method javaConfigurationMethod = configurationType.getDeclaredMethod("technicalJavaConfig");
    javaConfigurationMethod.setAccessible(true);
    Object javaConfiguration = invokePrivate(javaConfigurationMethod, configuration);
    Method frontendConfigurationMethod =
        configurationType.getDeclaredMethod("technicalFrontendConfig", VerifiedSourceTextSet.class);
    frontendConfigurationMethod.setAccessible(true);
    Object frontendConfiguration =
        invokePrivate(frontendConfigurationMethod, configuration, sourceTexts);
    CanonicalJsonCodec canonicalJson = new CanonicalJsonCodec();
    ObjectNode document = SourceAnalysisExecution.readConfiguration(technicalConfig, canonicalJson);
    Path configuredPolicyPath =
        Path.of(document.path("storage").path("artifactPolicyRegistry").asText());
    CanonicalArtifactPolicyRegistry policies =
        SourceAnalysisExecution.loadPolicies(configuredPolicyPath, canonicalJson);
    Method executeCollectCodeRun =
        java.util.Arrays.stream(configurationType.getDeclaredMethods())
            .filter(method -> method.getName().equals("executeCollectCodeRun"))
            .findFirst()
            .orElseThrow(
                () -> new AssertionError("configured collect-code coordinator is missing"));
    executeCollectCodeRun.setAccessible(true);
    RepositoryAnalysisRunCoordinator coordinator =
        RepositoryAnalysisRunCoordinator.configured(
            request -> {
              try {
                return (AnalysisRunOutput)
                    invokePrivate(
                        executeCollectCodeRun,
                        configuration,
                        request,
                        store,
                        policies,
                        canonicalJson,
                        javaConfiguration,
                        frontendConfiguration,
                        sessionOpener,
                        (Object) null);
              } catch (Exception failure) {
                throw new IllegalStateException(
                    "configured collect-code execution failed", failure);
              }
            });
    return new LocalRepositoryAnalysisAgent(store, coordinator);
  }

  private V2QueuedCompilationFixture queueV2CompilationFixture(String name) throws Exception {
    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve(name + "-source"));
    writeReadySource(sourceRoot, name.replace('-', '_'));
    Files.writeString(
        sourceRoot.resolve("pom.xml"),
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>fixture.technical</groupId>
          <artifactId>%s</artifactId>
          <version>1.0</version>
          <dependencies>
            <dependency>
              <groupId>org.springframework</groupId>
              <artifactId>spring-webmvc</artifactId>
              <version>6.1.8</version>
            </dependency>
          </dependencies>
        </project>
        """
            .formatted(name),
        StandardCharsets.UTF_8);
    Path preparationWorkspace = Files.createDirectory(physicalRoot.resolve(name + "-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve(name + "-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            name + "-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    String preparationRunId = JSON.readTree(prepared.stdout()).path("runId").asText();
    String sourceVersion =
        assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    V2OfficialCompilationOutputs official =
        writeV2OfficialCompilationOutputs(physicalRoot, sourceRoot);
    Path technicalPolicySet = writeTechnicalPolicySet();
    FakeToolchainIdentityFixture fakeToolchain =
        writeFakeToolchainIdentityFixture(physicalRoot.resolve(name + "-toolchain"));
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            ".",
            official.classpathFile(),
            official.effectivePomFile(),
            official.targetJavaHome(),
            fakeToolchain.jdtInstallation(),
            technicalPolicySet,
            fakeToolchain.toolJavaHome());
    AnalysisRunRequest request = collectRequestFromConfiguredRuntime(technicalConfig);
    assertThat(
            new JavaReadinessPreparation()
                .prepare(v2ReadinessRequestFromConfiguredRuntime(technicalConfig))
                .status())
        .isEqualTo(JavaReadinessPreparation.Status.READY);

    AnalysisRunReference queuedRun;
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      queuedRun = queueConfiguredCollectCodeRun(technicalConfig, store, request);
    }
    assertThat(queuedRun.lifecycleState()).isEqualTo(AnalysisRunLifecycleState.QUEUED);
    return new V2QueuedCompilationFixture(
        sourceRoot,
        runStore,
        technicalConfig,
        preparationWorkspace.resolve("prepared-source-archive"),
        technicalPolicySet,
        preparationRunId,
        sourceVersion,
        selectedSourceBasis(runStore, preparationRunId),
        official,
        queuedRun);
  }

  private static AnalysisRunReference queueConfiguredCollectCodeRun(
      Path technicalConfig, RunStoreHandle store, AnalysisRunRequest request) throws Exception {
    Class<?> runtime = TechnicalAnalysisConfiguredRuntime.class;
    Class<?> configurationType = Class.forName(runtime.getName() + "$Configuration");
    Class<?> invocationType = Class.forName(runtime.getName() + "$Invocation");
    Object invocation = defaultCollectCodeInvocation(runtime);
    Method load = configurationType.getDeclaredMethod("load", Path.class, invocationType);
    load.setAccessible(true);
    Object configuration = invokePrivate(load, null, technicalConfig, invocation);
    Method select =
        configurationType.getDeclaredMethod(
            "selectCollectCodeRun",
            invocationType,
            AnalysisRunRequest.class,
            RunStoreHandle.class,
            LocalRepositoryAnalysisAgent.class);
    select.setAccessible(true);
    return (AnalysisRunReference)
        invokePrivate(
            select,
            configuration,
            invocation,
            request,
            store,
            new LocalRepositoryAnalysisAgent(store));
  }

  private static Path privateCompilationInputSidecar(Path runStore, AnalysisRunReference run) {
    return runStore
        .resolve("analysis-runs")
        .resolve(run.runId().value())
        .resolve("java-compilation-input-v2.json");
  }

  private V2OfficialCompilationOutputs writeV2OfficialCompilationOutputs(
      Path fixtureRoot, Path sourceRoot) throws IOException {
    Path dependencyJar = fixtureRoot.resolve("v2-external-dependency.jar");
    writeFixtureJar(dependencyJar, (byte) 1);
    Path classpathExport = fixtureRoot.resolve("v2-external-classpath.txt");
    Files.writeString(
        classpathExport,
        dependencyJar.toAbsolutePath().normalize().toString(),
        StandardCharsets.UTF_8);

    Path targetJdkHome = fixtureRoot.resolve("v2-external-target-jdk");
    Path targetJdkLauncher = targetJdkHome.resolve("bin/java");
    Files.createDirectories(targetJdkLauncher.getParent());
    Files.writeString(
        targetJdkLauncher, "fixture launcher; never execute\n", StandardCharsets.UTF_8);
    Files.writeString(
        targetJdkHome.resolve("release"), "JAVA_VERSION=\"17.0.1\"\n", StandardCharsets.UTF_8);

    Model projectPom = fixturePom(sourceRoot.resolve("pom.xml"));
    Path effectivePomFile = fixtureRoot.resolve("v2-external-effective-pom.xml");
    Files.writeString(
        effectivePomFile,
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>%s</groupId>
          <artifactId>%s</artifactId>
          <version>%s</version>
          <build>
            <sourceDirectory>%s</sourceDirectory>
            <plugins>
              <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.13.0</version>
                <configuration><release>17</release></configuration>
              </plugin>
            </plugins>
          </build>
        </project>
        """
            .formatted(
                xml(projectPom.getGroupId()),
                xml(projectPom.getArtifactId()),
                xml(projectPom.getVersion()),
                xml(sourceRoot.resolve("src/main/java").toAbsolutePath().normalize().toString())),
        StandardCharsets.UTF_8);
    return new V2OfficialCompilationOutputs(
        classpathExport, effectivePomFile, targetJdkHome.toRealPath(), dependencyJar);
  }

  private ExternalCompilationInputFixture writeValidExternalCompilationInput(
      Path fixtureRoot, Path sourceRoot, SelectedSourceBasis selectedSource) throws IOException {
    Path dependencyJar = fixtureRoot.resolve("external-dependency.jar");
    writeFixtureJar(dependencyJar, (byte) 1);
    Path classpathExport = fixtureRoot.resolve("external-classpath.txt");
    Files.writeString(
        classpathExport,
        dependencyJar.toAbsolutePath().normalize().toString(),
        StandardCharsets.UTF_8);
    Path targetJdkHome = fixtureRoot.resolve("external-target-jdk");
    Path targetJdkLauncher = targetJdkHome.resolve("bin/java");
    Files.createDirectories(targetJdkLauncher.getParent());
    Files.writeString(
        targetJdkLauncher, "fixture launcher; never execute\n", StandardCharsets.UTF_8);
    Path targetJdkRelease = targetJdkHome.resolve("release");
    Files.writeString(targetJdkRelease, "JAVA_VERSION=\"17.0.1\"\n", StandardCharsets.UTF_8);

    Model projectPom = fixturePom(sourceRoot.resolve("pom.xml"));
    Path effectivePomFile = fixtureRoot.resolve("external-effective-pom.xml");
    Files.writeString(
        effectivePomFile,
        """
        <project xmlns="http://maven.apache.org/POM/4.0.0">
          <modelVersion>4.0.0</modelVersion>
          <groupId>%s</groupId>
          <artifactId>%s</artifactId>
          <version>%s</version>
          <build>
            <sourceDirectory>%s</sourceDirectory>
            <plugins>
              <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.13.0</version>
                <configuration><release>17</release></configuration>
              </plugin>
            </plugins>
          </build>
        </project>
        """
            .formatted(
                xml(projectPom.getGroupId()),
                xml(projectPom.getArtifactId()),
                xml(projectPom.getVersion()),
                xml(sourceRoot.resolve("src/main/java").toAbsolutePath().normalize().toString())),
        StandardCharsets.UTF_8);

    ObjectNode input = JSON.createObjectNode();
    input.put("schemaVersion", "java-compilation-input-v1");
    input.put(
        "sourcePreparationRunId",
        selectedSource.preparedSource().publication().address().runId().value());
    input.put("sourceVersionId", selectedSource.snapshotId().value());
    input.put("effectiveScopeDigest", selectedSource.effectiveScopeDigest().value());
    ArrayNode buildFiles = input.putArray("buildFiles");
    ObjectNode buildFile = buildFiles.addObject();
    buildFile.put("modulePath", ".");
    buildFile.put("path", "pom.xml");
    buildFile.put("sha256", sha256Hex(Files.readAllBytes(sourceRoot.resolve("pom.xml"))));
    ObjectNode export = input.putObject("export");
    export.put("tool", "maven-dependency-plugin");
    export.put("status", "SUCCEEDED");
    export.put("classpathSeparator", java.io.File.pathSeparator);
    ArrayNode modules = input.putArray("modules");
    ObjectNode module = modules.addObject();
    module.put("modulePath", ".");
    module.putArray("sourceRoots").add("src/main/java");
    module.put("classpathFile", classpathExport.toAbsolutePath().normalize().toString());
    module.put("classpathSeparator", java.io.File.pathSeparator);
    module.put("targetJdkHome", targetJdkHome.toRealPath().toString());
    module.put("targetJdkVersion", "17");
    module.put("executionEnvironmentName", "JavaSE-17");
    module.put("release", "17");
    module.put("mavenProjectDirectory", sourceRoot.toAbsolutePath().normalize().toString());
    module.put("effectivePomFile", effectivePomFile.toAbsolutePath().normalize().toString());
    module.put("effectivePomSha256", sha256Hex(Files.readAllBytes(effectivePomFile)));
    module.putArray("sourceModuleDependencies");
    Path compilationInput = fixtureRoot.resolve("java-compilation-input.json");
    JSON.writeValue(compilationInput.toFile(), input);
    return new ExternalCompilationInputFixture(compilationInput, dependencyJar, targetJdkRelease);
  }

  private static Model fixturePom(Path pom) throws IOException {
    try {
      return new MavenXpp3Reader()
          .read(new StringReader(Files.readString(pom, StandardCharsets.UTF_8)));
    } catch (Exception invalid) {
      throw new IOException("test fixture POM must be valid", invalid);
    }
  }

  private static String xml(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("test fixture POM must declare project identity");
    }
    return value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;");
  }

  private static JavaCodeSession emptyCatalogSession(JavaCompilationEnvironment environment) {
    List<String> sourceFiles =
        environment.modules().stream()
            .flatMap(module -> module.project().sourceEntries().stream())
            .filter(path -> path.endsWith(".java"))
            .distinct()
            .sorted()
            .toList();
    JavaDeclarationCatalog catalog =
        new JavaDeclarationCatalog(
            environment.sourceSnapshotId(),
            sourceFiles,
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            Map.of());
    return new JavaCodeSession() {
      @Override
      public JavaDeclarationCatalog catalog() {
        return catalog;
      }

      @Override
      public EntryCodeContext collect(EntrySeed entry) {
        throw new AssertionError("the empty catalog has no entries to collect");
      }

      @Override
      public EngineDescriptor descriptor() {
        return new EngineDescriptor(
            "jdt", "fixture", Map.of("jdt", "not-started"), "17", List.of());
      }

      @Override
      public void close() {}
    };
  }

  private static FrontendSyntaxTool controllerServiceFrontendTool() {
    return controllerServiceFrontendTool(null);
  }

  private static FrontendSyntaxTool controllerServiceFrontendTool(
      AtomicReference<VerifiedSourceTextDocument> observedPage) {
    return (input, configuration) -> {
      assertThat(configuration.sourceRoots()).containsExactly("web/src");
      assertThat(configuration.staticAliases()).containsEntry("@/", "web/src/");
      VerifiedSourceTextDocument page =
          input.sourceTexts().documents().stream()
              .filter(document -> document.path().equals("web/src/pages/Orders.vue"))
              .findFirst()
              .orElseThrow(() -> new AssertionError("prepared R0 omitted the Vue page"));
      if (observedPage != null) {
        observedPage.set(page);
      }
      String source = new String(page.rawUtf8().copyToByteArray(), StandardCharsets.UTF_8);
      String call = "this.$http.get('/orders/list')";
      int callStart = source.indexOf(call);
      SourceRange callRange = sourceRange(source, callStart, callStart + call.length());
      int functionStart = source.lastIndexOf("load() {", callStart);
      int functionEnd = source.indexOf('}', callStart) + 1;
      SourceRange functionRange = sourceRange(source, functionStart, functionEnd);
      FrontendWrapperCall pageFunction =
          new FrontendWrapperCall(
              page.path(),
              page.sha256().value(),
              callRange,
              functionRange,
              FrontendWrapperCall.SourceUnitKind.FUNCTION,
              "OrdersPage.load",
              "$http.get");
      List<FrontendSourceFileDisposition> dispositions =
          input.sourceTexts().documents().stream()
              .filter(
                  document ->
                      document.path().startsWith("web/src/")
                          && (document.path().endsWith(".vue") || document.path().endsWith(".js")))
              .sorted(Comparator.comparing(VerifiedSourceTextDocument::path))
              .map(
                  document ->
                      new FrontendSourceFileDisposition(
                          document.path(),
                          document.sha256().value(),
                          FrontendSourceFileDisposition.Status.PARSED))
              .toList();
      FrontendRequestObservation observation =
          new FrontendRequestObservation(
              "request:orders-list",
              page.path(),
              page.sha256().value(),
              "OrdersPage",
              callRange,
              "GET",
              "'/orders/list'",
              "/orders/list",
              "https://api.example.test",
              List.of(pageFunction),
              List.of(),
              null,
              null,
              null);
      return new FrontendSyntaxScan(
          dispositions.stream().map(FrontendSourceFileDisposition::path).toList(),
          List.of(observation),
          List.of(),
          dispositions);
    };
  }

  private static JavaCodeSession controllerServiceSession(
      JavaCompilationEnvironment environment,
      String sourcePath,
      String source,
      List<EntrySeed> collectedSeeds) {
    return controllerServiceSession(environment, sourcePath, source, collectedSeeds, false);
  }

  private static JavaCodeSession controllerServiceSession(
      JavaCompilationEnvironment environment,
      String sourcePath,
      String source,
      List<EntrySeed> collectedSeeds,
      boolean includeSecondEntry) {
    String controllerMethodKey = "method:controller-list";
    String secondControllerMethodKey = "method:controller-find";
    String serviceMethodKey = "method:service-list";
    String controllerRouteKey = "annotation:controller-route";
    String methodRouteKey = "annotation:controller-list-route";
    String secondMethodRouteKey = "annotation:controller-find-route";
    int controllerStart = source.indexOf("final class Controller");
    int controllerEnd = source.indexOf("\n}\n\nfinal class OrderService", controllerStart) + 2;
    int serviceStart = source.indexOf("final class OrderService");
    int controllerMethodStart = source.indexOf("public String list()");
    int controllerMethodEnd = source.indexOf('}', controllerMethodStart) + 1;
    int secondControllerMethodStart =
        includeSecondEntry ? source.indexOf("public String find()") : -1;
    int secondControllerMethodEnd =
        includeSecondEntry ? source.indexOf('}', secondControllerMethodStart) + 1 : -1;
    int serviceMethodStart = source.indexOf("String list()");
    int serviceMethodEnd = source.indexOf('}', serviceMethodStart) + 1;
    int callStart = source.indexOf("orderService.list()");
    SourceRange controllerTypeRange = sourceRange(source, controllerStart, controllerEnd);
    SourceRange serviceTypeRange = sourceRange(source, serviceStart, source.length());
    SourceRange controllerMethodRange =
        sourceRange(source, controllerMethodStart, controllerMethodEnd);
    SourceRange serviceMethodRange = sourceRange(source, serviceMethodStart, serviceMethodEnd);
    SourceRange callRange =
        sourceRange(source, callStart, callStart + "orderService.list()".length());
    List<String> sourceFiles =
        environment.modules().stream()
            .flatMap(module -> module.project().sourceEntries().stream())
            .filter(path -> path.endsWith(".java"))
            .distinct()
            .sorted()
            .toList();
    String mapperPath = "src/main/java/fixture/OrderMapper.java";
    boolean hasMapper = sourceFiles.contains(mapperPath);
    String mapperSource =
        """
        package fixture;

        public interface OrderMapper {
          String selectOrders();
        }
        """;
    String mapperMethodKey = "method:mapper-select-orders";
    SourceRange mapperTypeRange = sourceRange(mapperSource, 0, mapperSource.length());
    int mapperMethodStart = mapperSource.indexOf("String selectOrders()");
    SourceRange mapperMethodRange =
        sourceRange(
            mapperSource, mapperMethodStart, mapperSource.indexOf(';', mapperMethodStart) + 1);
    List<JavaDeclarationCatalog.TypeDeclaration> typeDeclarations =
        new ArrayList<>(
            List.of(
                new JavaDeclarationCatalog.TypeDeclaration(
                    sourcePath,
                    controllerTypeRange,
                    "fixture.Controller",
                    "CLASS",
                    List.of(controllerRouteKey),
                    List.of(),
                    includeSecondEntry
                        ? List.of(controllerMethodKey, secondControllerMethodKey)
                        : List.of(controllerMethodKey),
                    List.of()),
                new JavaDeclarationCatalog.TypeDeclaration(
                    sourcePath,
                    serviceTypeRange,
                    "fixture.OrderService",
                    "CLASS",
                    List.of(),
                    List.of(),
                    List.of(serviceMethodKey),
                    List.of())));
    List<JavaDeclarationCatalog.MethodDeclarationView> methodDeclarations =
        new ArrayList<>(
            List.of(
                new JavaDeclarationCatalog.MethodDeclarationView(
                    controllerMethodKey,
                    "fixture.Controller",
                    "list",
                    "METHOD",
                    List.of("public"),
                    List.of(),
                    "String",
                    List.of(methodRouteKey),
                    sourcePath,
                    controllerMethodRange,
                    true),
                new JavaDeclarationCatalog.MethodDeclarationView(
                    serviceMethodKey,
                    "fixture.OrderService",
                    "list",
                    "METHOD",
                    List.of(),
                    List.of(),
                    "String",
                    List.of(),
                    sourcePath,
                    serviceMethodRange,
                    true)));
    if (includeSecondEntry) {
      methodDeclarations.add(
          new JavaDeclarationCatalog.MethodDeclarationView(
              secondControllerMethodKey,
              "fixture.Controller",
              "find",
              "METHOD",
              List.of("public"),
              List.of(),
              "String",
              List.of(secondMethodRouteKey),
              sourcePath,
              sourceRange(source, secondControllerMethodStart, secondControllerMethodEnd),
              true));
    }
    if (hasMapper) {
      typeDeclarations.add(
          new JavaDeclarationCatalog.TypeDeclaration(
              mapperPath,
              mapperTypeRange,
              "fixture.OrderMapper",
              "INTERFACE",
              List.of(),
              List.of(),
              List.of(mapperMethodKey),
              List.of()));
      methodDeclarations.add(
          new JavaDeclarationCatalog.MethodDeclarationView(
              mapperMethodKey,
              "fixture.OrderMapper",
              "selectOrders",
              "METHOD",
              List.of("public"),
              List.of(),
              "String",
              List.of(),
              mapperPath,
              mapperMethodRange,
              true));
    }
    List<JavaDeclarationCatalog.AnnotationView> routeAnnotations =
        new ArrayList<>(
            List.of(
                springRouteAnnotation(
                    controllerRouteKey,
                    "RequestMapping",
                    "/orders",
                    sourcePath,
                    source,
                    "@RequestMapping(\"/orders\")"),
                springRouteAnnotation(
                    methodRouteKey,
                    "GetMapping",
                    "/list",
                    sourcePath,
                    source,
                    "@GetMapping(\"/list\")")));
    if (includeSecondEntry) {
      routeAnnotations.add(
          springRouteAnnotation(
              secondMethodRouteKey,
              "GetMapping",
              "/find",
              sourcePath,
              source,
              "@GetMapping(\"/find\")"));
    }
    JavaDeclarationCatalog catalog =
        new JavaDeclarationCatalog(
            environment.sourceSnapshotId(),
            sourceFiles,
            typeDeclarations,
            methodDeclarations,
            routeAnnotations,
            List.of(),
            Map.of());

    return new JavaCodeSession() {
      @Override
      public JavaDeclarationCatalog catalog() {
        return catalog;
      }

      @Override
      public EntryCodeContext collect(EntrySeed entry) {
        collectedSeeds.add(entry);
        if (includeSecondEntry && secondControllerMethodKey.equals(entry.methodKey())) {
          EntryCodeContext.MethodCode findMethod =
              new EntryCodeContext.MethodCode(
                  secondControllerMethodKey,
                  "METHOD",
                  "fixture.Controller",
                  "find",
                  List.of(),
                  "String",
                  sourceFor(
                      sourcePath,
                      source,
                      sourceRange(source, secondControllerMethodStart, secondControllerMethodEnd)),
                  true);
          return new EntryCodeContext(
              EntryCodeContext.SCHEMA_VERSION,
              entry.entryId(),
              entry.methodKey(),
              List.of(findMethod),
              List.of(),
              List.of(),
              List.of(),
              new EntryCodeContext.TechnicalEnhancements(
                  EntryCodeContext.Availability.NOT_PRODUCED,
                  "STRICT_GRAPH_ENRICHMENT_NOT_REQUESTED_BY_TEST_JDT",
                  List.of(),
                  List.of(),
                  null));
        }
        EntryCodeContext.MethodCode controllerMethod =
            new EntryCodeContext.MethodCode(
                controllerMethodKey,
                "METHOD",
                "fixture.Controller",
                "list",
                List.of(),
                "String",
                sourceFor(sourcePath, source, controllerMethodRange),
                true);
        EntryCodeContext.MethodCode serviceMethod =
            new EntryCodeContext.MethodCode(
                serviceMethodKey,
                "METHOD",
                "fixture.OrderService",
                "list",
                List.of(),
                "String",
                sourceFor(sourcePath, source, serviceMethodRange),
                true);
        EntryCodeContext.CallTarget target =
            new EntryCodeContext.CallTarget(
                serviceMethodKey,
                List.of("IMPLEMENTATION"),
                "fixture.OrderService.list",
                List.of("DEFINITION"),
                "BODY_INCLUDED",
                null,
                List.of());
        EntryCodeContext.CallSite call =
            new EntryCodeContext.CallSite(
                "call:controller-to-service",
                controllerMethodKey,
                "METHOD",
                callRange,
                callRange,
                "orderService.list()",
                "orderService",
                List.of(),
                List.of(),
                false,
                List.of(target),
                "LOCATED",
                null);
        List<EntryCodeContext.MethodCode> collectedMethods =
            new ArrayList<>(List.of(controllerMethod, serviceMethod));
        List<EntryCodeContext.CallSite> collectedCalls = new ArrayList<>(List.of(call));
        if (hasMapper) {
          EntryCodeContext.MethodCode mapperMethod =
              new EntryCodeContext.MethodCode(
                  mapperMethodKey,
                  "METHOD",
                  "fixture.OrderMapper",
                  "selectOrders",
                  List.of(),
                  "String",
                  sourceFor(mapperPath, mapperSource, mapperMethodRange),
                  true);
          EntryCodeContext.CallTarget mapperTarget =
              new EntryCodeContext.CallTarget(
                  mapperMethodKey,
                  List.of("DECLARATION"),
                  "fixture.OrderMapper.selectOrders",
                  List.of("DEFINITION"),
                  "DECLARATION_ONLY",
                  "TARGET_DECLARATION_HAS_NO_BODY",
                  List.of());
          EntryCodeContext.CallSite mapperCall =
              new EntryCodeContext.CallSite(
                  "call:service-to-mapper",
                  serviceMethodKey,
                  "METHOD",
                  serviceMethodRange,
                  serviceMethodRange,
                  "orderMapper.selectOrders()",
                  "orderMapper",
                  List.of(),
                  List.of(),
                  false,
                  List.of(mapperTarget),
                  "LOCATED",
                  null);
          collectedMethods.add(mapperMethod);
          collectedCalls.add(mapperCall);
        }
        return new EntryCodeContext(
            EntryCodeContext.SCHEMA_VERSION,
            entry.entryId(),
            entry.methodKey(),
            collectedMethods,
            collectedCalls,
            List.of(),
            List.of(),
            new EntryCodeContext.TechnicalEnhancements(
                EntryCodeContext.Availability.NOT_PRODUCED,
                "STRICT_GRAPH_ENRICHMENT_NOT_REQUESTED_BY_TEST_JDT",
                List.of(),
                List.of(),
                null));
      }

      @Override
      public EngineDescriptor descriptor() {
        return new EngineDescriptor(
            "jdt", "controller-service-fixture", Map.of("jdt", "not-started"), "17", List.of());
      }

      @Override
      public void close() {}
    };
  }

  private static JavaDeclarationCatalog.AnnotationView springRouteAnnotation(
      String key, String simpleName, String route, String path, String source, String marker) {
    SourceRange annotationRange =
        sourceRange(source, source.indexOf(marker), source.indexOf(marker) + marker.length());
    SourceRange nameRange =
        sourceRange(
            source,
            source.indexOf(simpleName, annotationRange.startOffsetUtf16()),
            source.indexOf(simpleName, annotationRange.startOffsetUtf16()) + simpleName.length());
    return new JavaDeclarationCatalog.AnnotationView(
        key,
        simpleName,
        "org.springframework.web.bind.annotation." + simpleName,
        "(\"" + route + "\")",
        annotationRange,
        nameRange,
        Map.of("value", Map.of("kind", "STRING", "value", route)),
        path);
  }

  private static EntryCodeContext.SourceSource sourceFor(
      String path, String source, SourceRange range) {
    return new EntryCodeContext.SourceSource(
        path,
        range,
        source.substring(range.startOffsetUtf16(), range.startOffsetUtf16() + range.lengthUtf16()));
  }

  private static SourceRange sourceRange(String source, int start, int end) {
    if (start < 0 || end <= start || end > source.length()) {
      throw new IllegalArgumentException("fixture source range is invalid");
    }
    int startLine = lineAt(source, start);
    int endLine = lineAt(source, end - 1);
    return new SourceRange(start, end - start, startLine, endLine);
  }

  private static int lineAt(String source, int offset) {
    return 1 + (int) source.substring(0, offset).chars().filter(value -> value == '\n').count();
  }

  private Path writeExternalCollectTechnicalConfig(
      String preparationRunId,
      Path runStore,
      Path preparedSourceArchive,
      Path compilationInput,
      Path jdtInstallation,
      Path technicalPolicySet)
      throws IOException {
    return writeExternalCollectTechnicalConfig(
        preparationRunId,
        runStore,
        preparedSourceArchive,
        compilationInput,
        jdtInstallation,
        technicalPolicySet,
        null);
  }

  private Path writeV2ExternalCollectTechnicalConfigFromInput(
      String preparationRunId,
      Path runStore,
      Path preparedSourceArchive,
      Path compilationInput,
      Path jdtInstallation,
      Path technicalPolicySet)
      throws IOException {
    return writeV2ExternalCollectTechnicalConfigFromInput(
        preparationRunId,
        runStore,
        preparedSourceArchive,
        compilationInput,
        jdtInstallation,
        technicalPolicySet,
        null);
  }

  private Path writeV2ExternalCollectTechnicalConfigFromInput(
      String preparationRunId,
      Path runStore,
      Path preparedSourceArchive,
      Path compilationInput,
      Path jdtInstallation,
      Path technicalPolicySet,
      Path toolJavaHome)
      throws IOException {
    JsonNode module = JSON.readTree(compilationInput.toFile()).path("modules").path(0);
    if (!module.isObject()) {
      throw new IOException("external compilation fixture has no module");
    }
    return writeV2ExternalCollectTechnicalConfig(
        preparationRunId,
        runStore,
        preparedSourceArchive,
        Path.of(module.path("mavenProjectDirectory").asText()).toAbsolutePath().normalize(),
        module.path("modulePath").asText(),
        Path.of(module.path("classpathFile").asText()).toAbsolutePath().normalize(),
        Path.of(module.path("effectivePomFile").asText()).toAbsolutePath().normalize(),
        Path.of(module.path("targetJdkHome").asText()).toAbsolutePath().normalize(),
        jdtInstallation,
        technicalPolicySet,
        toolJavaHome);
  }

  private Path writeExternalCollectTechnicalConfig(
      String preparationRunId,
      Path runStore,
      Path preparedSourceArchive,
      Path compilationInput,
      Path jdtInstallation,
      Path technicalPolicySet,
      Path toolJavaHome)
      throws IOException {
    Path config = temporaryDirectory.resolve("technical-external-collect.yaml");
    String toolJavaSetting =
        toolJavaHome == null ? "" : "  toolJavaHome: " + yamlQuoted(toolJavaHome) + "\n";
    String yaml =
        """
        schemaVersion: technical-analysis-config-v1
        source:
          preparationRunId: %s
        storage:
          root: %s
          preparedSourceArchive: %s
          sourcePreparationPolicyRegistry: %s
          artifactPolicyRegistry: %s
        java:
          compilationInput: %s
          jdtInstallation: %s
        %s
        frontend:
          enabled: false
        """
            .formatted(
                preparationRunId,
                yamlQuoted(runStore),
                yamlQuoted(preparedSourceArchive),
                yamlQuoted(selectedSourcePreparationPolicySet()),
                yamlQuoted(technicalPolicySet),
                yamlQuoted(compilationInput),
                yamlQuoted(jdtInstallation),
                toolJavaSetting);
    Files.writeString(config, yaml, StandardCharsets.UTF_8);
    return config.toAbsolutePath();
  }

  private Path writeV2ExternalCollectTechnicalConfig(
      String preparationRunId,
      Path runStore,
      Path preparedSourceArchive,
      Path projectDirectory,
      String modulePath,
      Path classpathFile,
      Path effectivePomFile,
      Path targetJavaHome,
      Path jdtInstallation,
      Path technicalPolicySet)
      throws IOException {
    return writeV2ExternalCollectTechnicalConfig(
        preparationRunId,
        runStore,
        preparedSourceArchive,
        projectDirectory,
        modulePath,
        classpathFile,
        effectivePomFile,
        targetJavaHome,
        jdtInstallation,
        technicalPolicySet,
        null);
  }

  private Path writeV2ExternalCollectTechnicalConfig(
      String preparationRunId,
      Path runStore,
      Path preparedSourceArchive,
      Path projectDirectory,
      String modulePath,
      Path classpathFile,
      Path effectivePomFile,
      Path targetJavaHome,
      Path jdtInstallation,
      Path technicalPolicySet,
      Path toolJavaHome)
      throws IOException {
    Path config = temporaryDirectory.resolve("technical-v2-external-collect.yaml");
    String toolJavaSetting =
        toolJavaHome == null ? "" : "  toolJavaHome: " + yamlQuoted(toolJavaHome) + "\n";
    String yaml =
        """
        schemaVersion: technical-analysis-config-v2
        source:
          preparationRunId: %s
        storage:
          root: %s
          preparedSourceArchive: %s
          sourcePreparationPolicyRegistry: %s
          artifactPolicyRegistry: %s
        java:
          compilationInput:
            projectDirectory: %s
            modules:
              - modulePath: %s
                classpathFile: %s
                classpathSeparator: ":"
                effectivePomFile: %s
                targetJavaHome: %s
          jdtInstallation: %s
        %s
        frontend:
          enabled: false
        """
            .formatted(
                preparationRunId,
                yamlQuoted(runStore),
                yamlQuoted(preparedSourceArchive),
                yamlQuoted(selectedSourcePreparationPolicySet()),
                yamlQuoted(technicalPolicySet),
                yamlQuoted(projectDirectory),
                yamlQuoted(modulePath),
                yamlQuoted(classpathFile),
                yamlQuoted(effectivePomFile),
                yamlQuoted(targetJavaHome),
                yamlQuoted(jdtInstallation),
                toolJavaSetting);
    Files.writeString(config, yaml, StandardCharsets.UTF_8);
    return config.toAbsolutePath();
  }

  private static void writeEnabledFrontendSettings(
      Path technicalConfig,
      Path nodeExecutable,
      String sourceRoot,
      String alias,
      String aliasTarget,
      String clientRef,
      String requestOrigin,
      String requestPathPrefix,
      String backendContextPath)
      throws IOException {
    writeEnabledFrontendSettings(
        technicalConfig,
        nodeExecutable,
        sourceRoot,
        alias,
        aliasTarget,
        clientRef,
        requestOrigin,
        requestPathPrefix,
        backendContextPath,
        List.of("vue.config.js"));
  }

  private static void writeEnabledFrontendSettings(
      Path technicalConfig,
      Path nodeExecutable,
      String sourceRoot,
      String alias,
      String aliasTarget,
      String clientRef,
      String requestOrigin,
      String requestPathPrefix,
      String backendContextPath,
      List<String> configurationFiles)
      throws IOException {
    String existing = Files.readString(technicalConfig, StandardCharsets.UTF_8);
    String configurationFileList =
        configurationFiles.stream()
            .map(TechnicalAnalysisSourceAdmissionTest::yamlQuoted)
            .collect(java.util.stream.Collectors.joining(", "));
    String frontend =
        """
        frontend:
          enabled: true
          nodeExecutable: %s
          sourceRoots: [%s]
          configurationFiles: [%s]
          aliases:
            %s: %s
          httpMappings:
            - clientRef: %s
              requestOrigin: %s
              requestPathPrefix: %s
              backendApplicationRef: "fixture-backend"
              backendContextPath: %s
              stripPrefix: %s
              addPrefix: %s
              basis: "explicit test fixture mapping"
        """
            .formatted(
                yamlQuoted(nodeExecutable),
                yamlQuoted(sourceRoot),
                configurationFileList,
                yamlQuoted(alias),
                yamlQuoted(aliasTarget),
                yamlQuoted(clientRef),
                yamlQuoted(requestOrigin),
                yamlQuoted(requestPathPrefix),
                yamlQuoted(backendContextPath),
                yamlQuoted(requestPathPrefix),
                yamlQuoted(backendContextPath));
    int frontendStart = existing.lastIndexOf("frontend:\n");
    if (frontendStart < 0) {
      throw new IOException("technical fixture has no frontend section to replace");
    }
    String updated = existing.substring(0, frontendStart) + frontend;
    Files.writeString(technicalConfig, updated, StandardCharsets.UTF_8);
  }

  private static FakeToolchainIdentityFixture writeFakeToolchainIdentityFixture(Path root)
      throws IOException {
    Path jdtInstallation = root.resolve("jdt");
    Path jdtLauncher = jdtInstallation.resolve("bin/jdtls");
    Path jdtPluginMarker = jdtInstallation.resolve("plugins/test-distribution-marker.txt");
    Files.createDirectories(jdtLauncher.getParent());
    Files.createDirectories(jdtPluginMarker.getParent());
    Files.writeString(
        jdtLauncher, "test-only JDT launcher identity; never execute\n", StandardCharsets.UTF_8);
    Files.writeString(
        jdtPluginMarker,
        "test-only JDT distribution identity; never execute\n",
        StandardCharsets.UTF_8);

    Path toolJavaHome = root.resolve("tool-java");
    Path toolJavaLauncher = toolJavaHome.resolve("bin/java");
    Path toolJavaRelease = toolJavaHome.resolve("release");
    Files.createDirectories(toolJavaLauncher.getParent());
    Files.writeString(
        toolJavaLauncher,
        "test-only tool-Java launcher identity; never execute\n",
        StandardCharsets.UTF_8);
    Files.writeString(toolJavaRelease, "JAVA_VERSION=\"17.0.1\"\n", StandardCharsets.UTF_8);
    return new FakeToolchainIdentityFixture(
        jdtInstallation,
        jdtLauncher,
        jdtPluginMarker,
        toolJavaHome,
        toolJavaLauncher,
        toolJavaRelease);
  }

  private static void writeFixtureJar(Path jar, byte marker) throws IOException {
    try (JarOutputStream output = new JarOutputStream(Files.newOutputStream(jar))) {
      output.putNextEntry(new JarEntry("fixture/Dependency.class"));
      output.write(new byte[] {0, 0, 0, marker});
      output.closeEntry();
    }
  }

  private static SelectedSourceBasis selectedSourceBasis(Path runStore, String preparationRunId) {
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      return RunStoreBootstrap.reopenAnalysisRunOutput(store, AnalysisRunId.parse(preparationRunId))
          .orElseThrow()
          .selectedSourceBasis();
    }
  }

  private static CanonicalAnalysisStepArtifactStore technicalPredecessorVariant(
      CanonicalAnalysisStepArtifactStore verifiedStore,
      AnalysisStepPublicationReference discovery,
      AnalysisStepPublicationReference persistence,
      AnalysisStepPublicationReference alternatePersistence,
      String variant) {
    return new CanonicalAnalysisStepArtifactStore() {
      @Override
      public InstalledAnalysisStepPublication install(AnalysisStepInstallRequest request) {
        throw new AssertionError("hydration must not install publications");
      }

      @Override
      public ReopenedAnalysisStepPublication reopen(AnalysisStepPublicationReference reference) {
        if ("wrong-run".equals(variant) && reference.equals(persistence)) {
          return verifiedStore.reopen(alternatePersistence);
        }
        var reopened = verifiedStore.reopen(reference);
        boolean controlsVariant = "wrong-controls".equals(variant) && reference.equals(discovery);
        boolean upstreamVariant = !"wrong-controls".equals(variant) && reference.equals(persistence);
        if (!controlsVariant && !upstreamVariant) return reopened;
        var receipt = reopened.receipt();
        var upstream = new ArrayList<>(receipt.upstreamAnalysisStepReferences());
        var controls = receipt.controls();
        if (controlsVariant) {
          var changedDigest = controls.toolchainSha256().equals(digest('a')) ? digest('b') : digest('a');
          controls = new ArtifactControls(changedDigest, controls.profileSha256(),
              controls.schemaBundleSha256(), controls.promptBundleSha256(), controls.artifactPolicyRegistryRef());
        } else if ("wrong-source".equals(variant)) {
          upstream.set(0, discovery);
        } else {
          var navigation = upstream.get(2);
          var changedDigest = navigation.analysisStepReceiptSha256().equals(digest('a')) ? digest('b') : digest('a');
          upstream.set(2, new AnalysisStepPublicationReference(navigation.address(),
              navigation.analysisStepArtifactRoot(), navigation.analysisStepReceiptId(), changedDigest));
        }
        var changedReceipt = new org.sourceanalysis.app.artifact.AnalysisStepReceipt(
            receipt.schemaVersion(), receipt.analysisStepReceiptId(), receipt.address(),
            receipt.publicationProvenance(), upstream, controls, receipt.status(),
            receipt.semanticArtifacts(), receipt.archiveManifest(), receipt.analysisStepArtifactRoot(),
            receipt.gapRefs());
        return new ReopenedAnalysisStepPublication(reopened.reference(), changedReceipt,
            reopened.semanticPayloads(), reopened.archiveManifestPayload());
      }
    };
  }

  private static CanonicalAnalysisStepArtifactStore persistencePayloadVariant(
      CanonicalAnalysisStepArtifactStore verifiedStore,
      AnalysisStepPublicationReference target,
      String variant) {
    return new CanonicalAnalysisStepArtifactStore() {
      @Override
      public InstalledAnalysisStepPublication install(AnalysisStepInstallRequest request) {
        throw new AssertionError("this reader control cannot write to the store");
      }

      @Override
      public ReopenedAnalysisStepPublication reopen(AnalysisStepPublicationReference reference) {
        ReopenedAnalysisStepPublication reopened = verifiedStore.reopen(reference);
        if (!target.equals(reference)) return reopened;
        VerifiedCanonicalPayload payload = reopened.semanticPayloads().get(0);
        ArtifactDescriptor original = payload.descriptor();
        String content = new String(payload.canonicalUtf8().copyToByteArray(), StandardCharsets.UTF_8);
        String schema = original.schemaVersion();
        if ("unknown-descriptor".equals(variant)) {
          schema = "persistence-material-index-test-unknown";
        } else {
          CanonicalJsonCodec codec = new CanonicalJsonCodec();
          int headerEnd = content.indexOf('\n');
          ObjectNode header = (ObjectNode) codec.parseCanonical(
              ImmutableBytes.copyOf(content.substring(0, headerEnd).getBytes(StandardCharsets.UTF_8)));
          ObjectNode fields = (ObjectNode) header.path("payload");
          if ("mixed-producer".equals(variant)) fields.put("producer", "persistence-analysis-v3");
          if ("wrong-header-source".equals(variant)) fields.put("sourceSnapshotId", "snapshot:" + "0".repeat(64));
          content = new String(codec.encodeCanonical(header).copyToByteArray(), StandardCharsets.UTF_8)
              + content.substring(headerEnd);
        }
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        ArtifactDescriptor descriptor = new ArtifactDescriptor(
            original.fileName(), original.artifactType(), schema, original.artifactId(),
            original.mediaType(), bytes.length, Sha256Digest.parse(sha256Hex(bytes)));
        return new ReopenedAnalysisStepPublication(reopened.reference(), reopened.receipt(),
            List.of(new VerifiedCanonicalPayload(descriptor, ImmutableBytes.copyOf(bytes))),
            reopened.archiveManifestPayload());
      }
    };
  }

  private static String sha256Hex(byte[] value) {
    return java.util.HexFormat.of().formatHex(sha256(value));
  }

  private static Object defaultCollectCodeInvocation(Class<?> runtime) throws Exception {
    Class<?> invocationType = Class.forName(runtime.getName() + "$Invocation");
    Method parse = invocationType.getDeclaredMethod("parse", String.class, List.class);
    parse.setAccessible(true);
    return invokePrivate(parse, null, "collect-code", List.of());
  }

  private static Object invokePrivate(Method method, Object target, Object... arguments)
      throws Exception {
    try {
      return method.invoke(target, arguments);
    } catch (InvocationTargetException invocationFailure) {
      Throwable cause = invocationFailure.getCause();
      if (cause instanceof Exception exception) {
        throw exception;
      }
      if (cause instanceof Error error) {
        throw error;
      }
      throw new AssertionError("test reflection target failed", cause);
    }
  }

  private static Object requiredNoArgMember(Object target, String memberName) {
    if (target == null) {
      throw new AssertionError("cannot read required production member from null: " + memberName);
    }
    Method method;
    try {
      method = target.getClass().getMethod(memberName);
    } catch (NoSuchMethodException missingPublicMethod) {
      try {
        method = target.getClass().getDeclaredMethod(memberName);
        method.setAccessible(true);
      } catch (NoSuchMethodException missingMethod) {
        throw new AssertionError(
            "missing required production member "
                + target.getClass().getName()
                + "."
                + memberName
                + "()",
            missingMethod);
      }
    }
    method.setAccessible(true);
    try {
      return method.invoke(target);
    } catch (InvocationTargetException targetFailure) {
      throw new AssertionError(
          "required production member threw: "
              + target.getClass().getName()
              + "."
              + memberName
              + "()",
          targetFailure.getCause());
    } catch (ReflectiveOperationException inaccessible) {
      throw new AssertionError(
          "cannot invoke required production member "
              + target.getClass().getName()
              + "."
              + memberName
              + "()",
          inaccessible);
    }
  }

  private static JsonNode onlyFrontendUnitOfKind(JsonNode units, String kind) {
    List<JsonNode> matches = new ArrayList<>();
    units.forEach(
        unit -> {
          if (kind.equals(unit.path("sourceUnitKind").asText())) {
            matches.add(unit);
          }
        });
    assertThat(matches).as("frontend source units of kind %s", kind).hasSize(1);
    return matches.get(0);
  }

  private static void assertFullFrontendFileUnit(
      JsonNode unit, String expectedPath, String expectedSha256, String expectedText) {
    assertFrontendFileUnitMetadata(unit, expectedPath, expectedSha256, expectedText);
    assertThat(unit.path("text").isTextual()).isTrue();
    assertThat(unit.path("text").asText())
        .isEqualTo(expectedText)
        .contains("<template>", "FULL_FRONTEND_FUNCTION_END");
  }

  private static void assertFrontendFileUnitMetadataOrFull(
      JsonNode unit, String expectedPath, String expectedSha256, String expectedText) {
    assertFrontendFileUnitMetadata(unit, expectedPath, expectedSha256, expectedText);
    if (unit.has("text")) {
      assertThat(unit.path("text").isTextual()).isTrue();
      assertThat(unit.path("text").asText())
          .isEqualTo(expectedText)
          .contains("<template>", "FULL_FRONTEND_FUNCTION_END");
    }
  }

  private static void assertFrontendFileUnitMetadata(
      JsonNode unit, String expectedPath, String expectedSha256, String expectedText) {
    String path =
        unit.has("sourcePath") ? unit.path("sourcePath").asText() : unit.path("path").asText();
    assertThat(path).isEqualTo(expectedPath);
    assertThat(unit.path("sourceSha256").asText()).isEqualTo(expectedSha256);
    assertThat(unit.path("sourceUnitKind").asText()).isEqualTo("FILE_FALLBACK");
    assertThat(unit.path("sourceUnitRange").path("startOffsetUtf16").asInt()).isZero();
    assertThat(unit.path("sourceUnitRange").path("lengthUtf16").asInt())
        .isEqualTo(expectedText.length());
  }

  private BlockedR1Fixture createBlockedR1Fixture() throws Exception {
    Assumptions.assumeTrue(
        Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"),
        "test-owned tool launch markers require POSIX executable files");

    Path physicalRoot = temporaryDirectory.toRealPath();
    Path sourceRoot = Files.createDirectory(physicalRoot.resolve("query-blocked-source"));
    Path pluginMarker = physicalRoot.resolve("query-plugin-execution-ran.marker");
    writeSourceWithUnsupportedPrecompilePlugin(sourceRoot, "QueryBlocked", pluginMarker);
    Path preparationWorkspace =
        Files.createDirectory(physicalRoot.resolve("query-blocked-preparations"));
    Path runStore = Files.createDirectory(physicalRoot.resolve("query-blocked-store"));
    Path preparationConfig =
        writeSourcePreparationConfig(
            "query-blocked-source-preparation.yaml", sourceRoot, preparationWorkspace, runStore);

    CliResult prepared = execute(preparationConfig, "prepare-source", "--format", "json");
    assertThat(prepared.exitCode()).withFailMessage("stage=%s", prepared.stderr()).isZero();
    JsonNode preparedEnvelope = JSON.readTree(prepared.stdout());
    assertThat(preparedEnvelope.path("readiness").asText()).isEqualTo("READY");
    String preparationRunId = preparedEnvelope.path("runId").asText();
    assertIndependentlyReopenableReadyR0(preparationConfig, preparationRunId);

    Path technicalPolicySet = writeTechnicalPolicySet();
    Path launchMarkers = physicalRoot.resolve("query-blocked-unexpected-tool-starts.log");
    Path jdtInstallation = physicalRoot.resolve("query-blocked-jdt-installation");
    writeMarkerScript(jdtInstallation.resolve("bin/jdtls"), "jdt", launchMarkers);
    V2OfficialCompilationOutputs official =
        writeV2OfficialCompilationOutputs(physicalRoot, sourceRoot);
    Files.writeString(
        official.effectivePomFile(), "<project><broken></project>\n", StandardCharsets.UTF_8);
    Path technicalConfig =
        writeV2ExternalCollectTechnicalConfig(
            preparationRunId,
            runStore,
            preparationWorkspace.resolve("prepared-source-archive"),
            sourceRoot,
            ".",
            official.classpathFile(),
            official.effectivePomFile(),
            official.targetJavaHome(),
            jdtInstallation,
            technicalPolicySet);

    CliResult collected = execute(technicalConfig, "collect-code");
    assertThat(collected.exitCode()).withFailMessage("stage=%s", collected.stderr()).isEqualTo(3);
    JsonNode blockedEnvelope = JSON.readTree(collected.stdout());
    String r1RunId = blockedEnvelope.path("runId").asText();
    assertThat(r1RunId).matches("analysis-run:[0-9a-f]{64}");
    assertThat(blockedEnvelope.path("operation").asText()).isEqualTo("COLLECT_CODE");
    assertThat(blockedEnvelope.path("continuationStatus").asText()).isEqualTo("BLOCKED");
    assertThat(blockedEnvelope.path("availableOutputs").toString())
        .contains("JAVA_ANALYSIS_READINESS");
    assertThat(Files.exists(pluginMarker)).isFalse();
    assertThat(Files.exists(launchMarkers)).isFalse();
    try (RunStoreHandle store = RunStoreBootstrap.open(runStore)) {
      AnalysisRunId runId = AnalysisRunId.parse(r1RunId);
      assertThat(RunStoreBootstrap.reopenAnalysisRun(store, runId).lifecycleState())
          .isEqualTo(AnalysisRunLifecycleState.FAILED);
      AnalysisRunOutput output =
          RunStoreBootstrap.reopenAnalysisRunOutput(store, runId).orElseThrow();
      assertThat(output.technicalOutput()).isNotNull();
      assertThat(output.technicalOutput().readinessReport()).isNotNull();
    }
    return new BlockedR1Fixture(
        physicalRoot, runStore, technicalConfig, r1RunId, pluginMarker, launchMarkers);
  }

  private Path writeReadingMaterialsOnlyTechnicalConfig(
      String preparationRunId, Path runStore, Path preparedSourceArchive) throws IOException {
    return writeReadingMaterialsOnlyTechnicalConfig(
        preparationRunId, runStore, preparedSourceArchive, BASE_TECHNICAL_POLICY_SET);
  }

  private Path writeEntryEvidenceV2TechnicalConfig(
      String preparationRunId, Path runStore, Path preparedSourceArchive, Path technicalPolicySet)
      throws IOException {
    Path config = temporaryDirectory.resolve("technical-entry-evidence-v2.yaml");
    String yaml =
        """
        schemaVersion: technical-analysis-config-v3
        source:
          preparationRunId: %s
        storage:
          root: %s
          preparedSourceArchive: %s
          sourcePreparationPolicyRegistry: %s
          artifactPolicyRegistry: %s
        entryEvidence:
          httpMappings: []
          maxEntryUtf8Bytes: 65536
          maxPublicationUtf8Bytes: 1048576
          maxEntries: 64
        """
            .formatted(
                preparationRunId,
                yamlQuoted(runStore),
                yamlQuoted(preparedSourceArchive),
                yamlQuoted(selectedSourcePreparationPolicySet()),
                yamlQuoted(technicalPolicySet));
    Files.writeString(config, yaml, StandardCharsets.UTF_8);
    return config.toAbsolutePath();
  }

  private Path writeReadingMaterialsOnlyTechnicalConfig(
      String preparationRunId, Path runStore, Path preparedSourceArchive, Path technicalPolicySet)
      throws IOException {
    Path config = temporaryDirectory.resolve("technical-reading-materials-only.yaml");
    String yaml =
        """
        schemaVersion: technical-analysis-config-v1
        source:
          preparationRunId: %s
        storage:
          root: %s
          preparedSourceArchive: %s
          sourcePreparationPolicyRegistry: %s
          artifactPolicyRegistry: %s
        readingMaterials:
          maxPacketUtf8Bytes: 4096
          maxEntriesPerPacket: 100
        """
            .formatted(
                preparationRunId,
                yamlQuoted(runStore),
                yamlQuoted(preparedSourceArchive),
                yamlQuoted(selectedSourcePreparationPolicySet()),
                yamlQuoted(technicalPolicySet));
    Files.writeString(config, yaml, StandardCharsets.UTF_8);
    return config.toAbsolutePath();
  }

  private Path writeTechnicalPolicySet() throws IOException {
    JsonNode parsed = JSON.readTree(Files.readAllBytes(BASE_TECHNICAL_POLICY_SET));
    ObjectNode policySet = ((ObjectNode) parsed).deepCopy();
    ArrayNode policies = (ArrayNode) policySet.path("policies");
    policies.add(
        policy(
            "APPLICATION_DISCOVERY_JAVA_ANALYSIS_READINESS",
            "java-analysis-readiness-v1",
            "java-analysis-readiness",
            "application/json",
            "STANDALONE_JSON",
            false));
    policies.add(
        policy(
            "APPLICATION_DISCOVERY_JAVA_COMPILATION_ENVIRONMENT",
            "java-compilation-environment-v1",
            "java-compilation-environment",
            "application/json",
            "STANDALONE_JSON",
            false));
    policies.add(
        policy(
            "APPLICATION_DISCOVERY_FRONTEND_HTTP_INDEX",
            "frontend-http-index-v1",
            "frontend-http-index",
            "application/x-ndjson",
            "CANONICAL_JSONL",
            true));
    policies.add(
        policy(
            "PERSISTENCE_MATERIAL_INDEX",
            "persistence-material-index-v1",
            "persistence-material-index",
            "application/x-ndjson",
            "CANONICAL_JSONL",
            false));
    policies.add(
        policy(
            "CODE_READING_MATERIAL_SET",
            "code-reading-material-set-v1",
            "code-reading-materials",
            "application/x-ndjson",
            "CANONICAL_JSONL",
            false));
    policies.add(
        policy(
            "CODE_READING_MATERIAL_SET",
            "code-reading-material-set-v2",
            "code-reading-materials",
            "application/x-ndjson",
            "CANONICAL_JSONL",
            false));
    policies.add(
        policy(
            "ENTRY_EVIDENCE",
            "entry-evidence-v2",
            "entry-evidence-v2",
            "application/json",
            "STANDALONE_JSON",
            false));
    policies.add(
        policy(
            "ENTRY_EVIDENCE_INDEX",
            "entry-evidence-index-v2",
            "entry-evidence-index-v2",
            "application/json",
            "STANDALONE_JSON",
            false));
    policies.add(
        policy(
            "FRONTEND_EVIDENCE_COVERAGE",
            "frontend-evidence-coverage-v2",
            "frontend-evidence-coverage-v2",
            "application/x-ndjson",
            "CANONICAL_JSONL",
            false));
    for (JsonNode policy : policies) {
      if (policy instanceof ObjectNode object
          && ("APPLICATION_DISCOVERY_ENTRY_POINTS".equals(object.path("artifactType").asText())
              || "APPLICATION_DISCOVERY_MAPPER_CATALOG"
                  .equals(object.path("artifactType").asText()))) {
        object.put("emptyJsonlAllowed", true);
      }
    }
    List<JsonNode> sorted = new ArrayList<>();
    policies.forEach(sorted::add);
    sorted.sort(
        Comparator.comparing((JsonNode value) -> value.path("artifactType").asText())
            .thenComparing(value -> value.path("schemaVersion").asText()));
    ArrayNode orderedPolicies = JSON.createArrayNode();
    sorted.forEach(orderedPolicies::add);
    policySet.set("policies", orderedPolicies);
    Path path = temporaryDirectory.resolve("technical-artifact-policy-set-v1.json");
    JSON.writeValue(path.toFile(), policySet);
    return path.toAbsolutePath();
  }

  private static InstalledModulePublication installPublisherModule(
      CanonicalModuleArtifactStore modules,
      AnalysisRunId runId,
      AnalysisStepKey step,
      int moduleNumber,
      String moduleKey,
      ArtifactControls controls,
      List<CanonicalModulePayload> payloads) {
    return modules.install(
        new ModuleInstallRequest(
            new AnalysisStepModuleAddress(runId, step, moduleNumber, moduleKey),
            "v1",
            List.of(),
            controls,
            ModuleCompletionStatus.SUCCEEDED,
            List.of(),
            payloads));
  }

  private static InstalledAnalysisStepPublication installStep(
      CanonicalAnalysisStepArtifactStore steps,
      AnalysisRunId runId,
      AnalysisStepKey step,
      InstalledModulePublication publisher,
      List<CanonicalModulePayload> payloads,
      List<AnalysisStepPublicationReference> upstream,
      ArtifactControls controls) {
    List<CanonicalAnalysisStepPayload> semanticPayloads =
        payloads.stream()
            .map(
                payload ->
                    new CanonicalAnalysisStepPayload(
                        payload.fileName(),
                        payload.artifactType(),
                        payload.schemaVersion(),
                        payload.artifactId(),
                        payload.mediaType(),
                        payload.canonicalUtf8()))
            .toList();
    return steps.install(
        new AnalysisStepInstallRequest(
            new AnalysisStepPublicationAddress(runId, step),
            new AnalysisStepPublisherModuleProvenance(publisher.reference()),
            upstream,
            controls,
            ModuleCompletionStatus.SUCCEEDED,
            List.of(),
            semanticPayloads,
            null));
  }

  private static ArtifactControls canonicalControls(CanonicalArtifactPolicyRegistry policies) {
    return new ArtifactControls(digest('a'), digest('b'), digest('c'), null, policies.reference());
  }

  private static ArtifactControls artifactControls(AnalysisRunRequest request) {
    AnalysisRunRequest.TechnicalAnalysisInputs inputs = request.technicalAnalysisInputs();
    return new ArtifactControls(
        inputs.toolchainRef().sha256(),
        inputs.technicalProfileRef().sha256(),
        inputs.schemaBundleRef().sha256(),
        null,
        new ArtifactPolicyRegistryReference(
            inputs.artifactPolicyRegistryRef().artifactId(),
            inputs.artifactPolicyRegistryRef().sha256()));
  }

  private static CanonicalModulePayload standalonePayload(
      CanonicalJsonCodec canonicalJson,
      String fileName,
      String artifactType,
      String schemaVersion,
      String artifactIdPrefix,
      String detailJson)
      throws IOException {
    JsonNode parsed = JSON.readTree(detailJson);
    if (!(parsed instanceof ObjectNode objectNode)) {
      throw new IllegalArgumentException("test standalone payload detail must be an object");
    }
    ObjectNode withoutArtifactId = objectNode.deepCopy();
    withoutArtifactId.put("schemaVersion", schemaVersion);
    withoutArtifactId.put("artifactType", artifactType);
    String artifactId =
        artifactIdPrefix
            + ":"
            + java.util.HexFormat.of()
                .formatHex(
                    sha256(
                        concatenate(
                            frame("canonical-standalone-json-artifact-id-v1"),
                            frame(schemaVersion),
                            frame(artifactType),
                            frame(
                                canonicalJson
                                    .encodeCanonical(withoutArtifactId)
                                    .copyToByteArray()))));
    withoutArtifactId.put("artifactId", artifactId);
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schemaVersion,
        ArtifactId.parse(artifactId),
        CanonicalMediaType.APPLICATION_JSON,
        canonicalJson.encodeCanonical(withoutArtifactId));
  }

  private static CanonicalModulePayload jsonlPayload(
      String fileName,
      String artifactType,
      String schemaVersion,
      String artifactIdPrefix,
      String jsonl) {
    ImmutableBytes bytes = ImmutableBytes.copyOf(jsonl.getBytes(StandardCharsets.UTF_8));
    String artifactId =
        artifactIdPrefix
            + ":"
            + java.util.HexFormat.of()
                .formatHex(
                    sha256(
                        concatenate(
                            frame("canonical-jsonl-artifact-id-v1"),
                            frame(schemaVersion),
                            frame(artifactType),
                            frame(bytes.copyToByteArray()))));
    return new CanonicalModulePayload(
        fileName,
        artifactType,
        schemaVersion,
        ArtifactId.parse(artifactId),
        CanonicalMediaType.APPLICATION_X_NDJSON,
        bytes);
  }

  private static Sha256Digest digest(char value) {
    return new Sha256Digest(String.valueOf(value).repeat(64));
  }

  private static byte[] frame(String value) {
    return frame(value.getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] frame(byte[] value) {
    return ByteBuffer.allocate(Long.BYTES + value.length)
        .order(ByteOrder.BIG_ENDIAN)
        .putLong(value.length)
        .put(value)
        .array();
  }

  private static byte[] concatenate(byte[]... values) {
    int size = 0;
    for (byte[] value : values) {
      size += value.length;
    }
    ByteBuffer result = ByteBuffer.allocate(size);
    for (byte[] value : values) {
      result.put(value);
    }
    return result.array();
  }

  private static ArtifactReference technicalReference(String prefix, char identity) {
    String digest = String.valueOf(identity).repeat(64);
    return new ArtifactReference(ArtifactId.parse(prefix + ":" + digest), new Sha256Digest(digest));
  }

  private static AnalysisStepPublicationReference analysisStepPublication(
      AnalysisRunId runId, AnalysisStepKey step, char identity) {
    String digest = String.valueOf(identity).repeat(64);
    return new AnalysisStepPublicationReference(
        new AnalysisStepPublicationAddress(runId, step),
        AnalysisStepArtifactRoot.parse("analysis-step-root:" + digest),
        AnalysisStepReceiptId.parse("analysis-step-receipt:" + digest),
        new Sha256Digest(digest));
  }

  private static ModulePublicationReference modulePublication(
      AnalysisRunId runId, int moduleNumber, String moduleKey, char identity) {
    String digest = String.valueOf(identity).repeat(64);
    return new ModulePublicationReference(
        new AnalysisStepModuleAddress(
            runId, AnalysisStepKey.APPLICATION_DISCOVERY, moduleNumber, moduleKey),
        ModuleArtifactRoot.parse("module-root:" + digest),
        ModuleReceiptId.parse("module-receipt:" + digest),
        new Sha256Digest(digest));
  }

  private static ObjectNode policy(
      String artifactType,
      String schemaVersion,
      String artifactIdPrefix,
      String mediaType,
      String envelopeKind,
      boolean emptyJsonlAllowed) {
    ObjectNode policy = JSON.createObjectNode();
    policy.put("artifactType", artifactType);
    policy.put("schemaVersion", schemaVersion);
    policy.put("artifactIdPrefix", artifactIdPrefix);
    policy.put("mediaType", mediaType);
    policy.put("envelopeKind", envelopeKind);
    policy.put("emptyJsonlAllowed", emptyJsonlAllowed);
    policy.put("publicContentExposure", "PATH_FREE_COMPLETE_UTF8");
    return policy;
  }

  private static void writeMarkerScript(Path script, String name, Path marker) throws IOException {
    Files.createDirectories(script.getParent());
    String contents =
        "#!/bin/sh\nprintf '%s\\n' "
            + shellQuoted(name)
            + " >> "
            + shellQuoted(marker.toString())
            + "\nexit 0\n";
    Files.writeString(script, contents, StandardCharsets.UTF_8);
    Files.setPosixFilePermissions(
        script,
        EnumSet.of(
            PosixFilePermission.OWNER_READ,
            PosixFilePermission.OWNER_WRITE,
            PosixFilePermission.OWNER_EXECUTE,
            PosixFilePermission.GROUP_READ,
            PosixFilePermission.GROUP_EXECUTE,
            PosixFilePermission.OTHERS_READ,
            PosixFilePermission.OTHERS_EXECUTE));
  }

  private static void writeFailingMarkerScript(Path script, String name, Path marker, int exitCode)
      throws IOException {
    Files.createDirectories(script.getParent());
    String contents =
        "#!/bin/sh\nprintf '%s\\n' "
            + shellQuoted(name)
            + " >> "
            + shellQuoted(marker.toString())
            + "\nexit "
            + exitCode
            + "\n";
    Files.writeString(script, contents, StandardCharsets.UTF_8);
    Files.setPosixFilePermissions(
        script,
        EnumSet.of(
            PosixFilePermission.OWNER_READ,
            PosixFilePermission.OWNER_WRITE,
            PosixFilePermission.OWNER_EXECUTE,
            PosixFilePermission.GROUP_READ,
            PosixFilePermission.GROUP_EXECUTE,
            PosixFilePermission.OTHERS_READ,
            PosixFilePermission.OTHERS_EXECUTE));
  }

  private static String shellQuoted(String value) {
    return "'" + value.replace("'", "'\"'\"'") + "'";
  }

  private static String yamlQuoted(Path value) {
    return yamlQuoted(value.toAbsolutePath().toString());
  }

  private static String yamlQuoted(String value) {
    return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
  }

  private static String xmlAttribute(String value) {
    return value
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;");
  }

  private static void deleteTree(Path root) throws IOException {
    if (!Files.exists(root)) {
      return;
    }
    List<Path> entries;
    try (Stream<Path> walked = Files.walk(root)) {
      entries = walked.sorted(Comparator.reverseOrder()).toList();
    }
    for (Path entry : entries) {
      Files.deleteIfExists(entry);
    }
  }

  private void assertConfiguredV2Handoff(
      Path root, Path runStore, Path preparedArchive, Path technicalPolicy,
      AnalysisStepPublicationReference evidence, AnalysisRunId evidenceRun,
      ArtifactControls evidenceControls, SelectedSourceBasis basis, ProgramGraphsReference navigation,
      AnalysisStepPublicationReference persistence,
      org.sourceanalysis.app.analysis.interpretation.ontology.OntologyEvidenceCorpus corpus,
      String entryId, String pagePath) throws Exception {
    Path work = Files.createDirectories(root.resolve("ontology-v2-handoff"));
    Path journal = Files.createDirectory(work.resolve("journal"));
    Path codexHome = Files.createDirectory(work.resolve("codex-home"));
    Path capture = Files.createDirectory(work.resolve("capture"));
    Path fakeNode = work.resolve("frontend-projector");
    Files.writeString(fakeNode, """
        #!/usr/bin/python3
        import json, sys
        request = json.load(sys.stdin)
        bodies = []
        for body in request['bodies']:
            length = len(body['exactText'].encode('utf-16-le')) // 2
            bodies.append({'bodyRef': body['bodyRef'], 'bodyDigest': body['bodyDigest'],
                'retainedSpans': [{'startOffsetUtf16': 0, 'lengthUtf16': length, 'kind': 'SOURCE'}],
                'movedSpans': [], 'assignments': [], 'unsupported': []})
        json.dump({'schemaVersion': 'frontend-source-projection-v1', 'bodies': bodies}, sys.stdout)
        """, StandardCharsets.UTF_8);
    assertThat(fakeNode.toFile().setExecutable(true, true)).isTrue();
    Path fakeCodex = work.resolve("fake-codex");
    String javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java").toString();
    String classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
    String script = "#!/bin/sh\n"
        + "capture=" + shellQuoted(capture.toString()) + "\n"
        + "if [ \"$1\" = login ] && [ \"$2\" = status ]; then echo 'Logged in using ChatGPT'; exit 0; fi\n"
        + "n=0; [ ! -f \"$capture/sequence\" ] || read n < \"$capture/sequence\"; n=$((n+1)); printf '%s' \"$n\" > \"$capture/sequence\"\n"
        + "while [ \"$#\" -gt 0 ] && [ \"$1\" != exec ]; do shift; done; [ \"$1\" = exec ] || exit 41; shift\n"
        + "schema=''; output=''; while [ \"$#\" -gt 0 ]; do case \"$1\" in --output-schema) schema=\"$2\"; shift 2;; --output-last-message) output=\"$2\"; shift 2;; *) shift;; esac; done\n"
        + "[ -n \"$schema\" ] && [ -n \"$output\" ] || exit 42; cat > \"$capture/exec-$n.prompt\"\n"
        + "cp \"$schema\" \"$capture/exec-$n.schema\"\n"
        + shellQuoted(javaExecutable) + " -cp " + shellQuoted(classPath)
        + " org.sourceanalysis.app.analysis.interpretation.ontology.ConfiguredCliFakeCodex \"$schema\" \"$output\" \"$capture/exec-$n.prompt\" || exit $?\n"
        + "cp \"$output\" \"$capture/exec-$n.response\"\n";
    Files.writeString(fakeCodex, script, StandardCharsets.UTF_8);
    assertThat(fakeCodex.toFile().setExecutable(true, true)).isTrue();

    var profile = new org.sourceanalysis.app.analysis.interpretation.ontology.OntologyProfile(
        java.util.Set.of(), false, java.util.Set.of(), 1, 20, 1, 20, 1_000_000, 1_000_000, java.util.Set.of());
    var manifest = org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskPlanner.plan(corpus, profile);
    String manifestSha = sha256Hex(manifest.canonicalJson().copyToByteArray());
    var material = new OntologyMaterialInput(evidence, evidenceRun, basis, evidenceControls,
        EntryEvidenceContract.V2_ENTRY_SCHEMA);
    var placeholder = new ArtifactReference(
        ArtifactId.parse("model-execution-configuration:" + "c".repeat(64)),
        Sha256Digest.parse("d".repeat(64)));
    var inputs = new org.sourceanalysis.app.runtime.OntologyRunInputs(
        org.sourceanalysis.app.runtime.OntologyRunInputs.Operation.SINGLE, material, navigation,
        persistence, profile, manifestSha,
        manifest.singletons().stream().map(
            org.sourceanalysis.app.analysis.interpretation.ontology.OntologyTaskManifest.SingletonTask::taskRef)
            .collect(java.util.stream.Collectors.toSet()), null, placeholder);
    ObjectNode request = new org.sourceanalysis.app.runtime.OntologyRuntimeCodec()
        .requestJson(AnalysisRunRequest.ontology(inputs, basis));
    ObjectNode wire = (ObjectNode) request.path("ontologyInputs");
    ObjectNode config = JSON.createObjectNode().put("schemaVersion", "repository-run-config-v5");
    config.putObject("paths").put("runStore", runStore.toString())
        .put("preparedSourceArchive", preparedArchive.toString()).put("journalDirectory", journal.toString());
    Path outputPolicy = Path.of("src/main/resources/org/sourceanalysis/app/artifact/policies/output-policy-v31.json").toRealPath();
    Path canonicalTechnical = writeCanonicalPolicyRegistry(work.resolve("technical-policy.json"), technicalPolicy);
    Path canonicalSource = writeCanonicalPolicyRegistry(work.resolve("source-policy.json"), selectedSourcePreparationPolicySet());
    config.putObject("policies").put("evidence", canonicalTechnical.toString())
        .put("technical", canonicalTechnical.toString()).put("sourcePreparation", canonicalSource.toString())
        .put("output", outputPolicy.toString());
    config.putObject("source").set("preparedPublication",
        request.path("selectedSourceBasis").path("preparedSource").path("publication").deepCopy());
    ObjectNode ontology = config.putObject("ontology");
    for (String field : List.of("evidenceInput", "navigationPublication", "persistencePublication", "profile"))
      ontology.set(field, wire.path(field).deepCopy());
    ontology.put("manifestFingerprint", manifestSha);
    ontology.putArray("selectedSingleTaskRefs");
    ontology.putArray("selectedPairTaskRefs");
    ObjectNode provider = config.putObject("modelJobs").put("maxConcurrentJobs", 1).putObject("provider");
    provider.put("kind", "codexSubscription").put("executable", fakeCodex.toString())
        .put("quotaScope", "fixture-v2-handoff").put("timeoutSeconds", 30)
        .put("model", "fixture-model").put("reasoningEffort", "medium").put("maxConcurrentJobs", 1);
    provider.putObject("auth").put("mode", "chatgpt").put("codexHomeEnv", "P1_V2_FAKE_CODEX_HOME");
    Path configFile = work.resolve("ontology.json");
    Files.write(configFile, new CanonicalJsonCodec().encodeCanonical(config).copyToByteArray());
    Map<String, String> environment = Map.of("P1_V2_FAKE_CODEX_HOME", codexHome.toString(),
        "SOURCE_ANALYSIS_FRONTEND_NODE", fakeNode.toString());
    ObjectNode wrongManifestConfig = config.deepCopy();
    wrongManifestConfig.with("ontology").put("manifestFingerprint", "0".repeat(64));
    Path wrongManifestFile = work.resolve("wrong-manifest.json");
    Files.write(wrongManifestFile, new CanonicalJsonCodec().encodeCanonical(wrongManifestConfig).copyToByteArray());
    List<String> runsBeforeInvalidStart = analysisRunIds(storeSnapshot(runStore));
    CliResult invalidStart = executeOntologyFresh(work, wrongManifestFile, environment, "start", "--target", "ontology-single",
        "--scope", "frontend-registered", "--include-entry", entryId, "--max-starts", "10", "--format", "json");
    assertThat(invalidStart.exitCode()).isEqualTo(2);
    assertThat(invalidStart.stderr()).contains("SOURCE_ANALYSIS_FAILED:CONFIGURATION_INVALID:ONTOLOGY_MANIFEST_FINGERPRINT_MISMATCH")
        .doesNotContain(work.toString(), "P1_V2_FAKE_CODEX_HOME");
    assertThat(invalidStart.stdout()).isBlank();
    assertThat(analysisRunIds(storeSnapshot(runStore))).isEqualTo(runsBeforeInvalidStart);
    assertThat(Files.exists(capture.resolve("sequence"))).isFalse();
    CliResult start = executeOntologyFresh(work, configFile, environment, "start", "--target", "ontology-single",
        "--scope", "frontend-registered", "--include-entry", entryId, "--max-starts", "10", "--format", "json");
    assertThat(start.exitCode()).withFailMessage("start: %s", start.stderr()).isZero();
    String runId = JSON.readTree(start.stdout()).path("runId").asText();
    CliResult result = executeOntologyFresh(work, configFile, environment, "execute-step", "--target", "ontology-single",
        "--run", runId, "--format", "json");
    assertThat(result.exitCode()).withFailMessage("execute: %s", result.stderr()).isZero();
    JsonNode resultJson = JSON.readTree(result.stdout());
    assertThat(resultJson.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(resultJson.path("execution").asBoolean()).isTrue();
    assertThat(resultJson.path("contract").asBoolean()).isTrue();
    List<Path> prompts;
    try (Stream<Path> files = Files.list(capture)) {
      prompts = files.filter(path -> path.getFileName().toString().endsWith(".prompt")).toList();
    }
    assertThat(prompts).isNotEmpty();
    boolean observedRealRequest = false;
    String observedTaskRef = null;
    JsonNode observedResponse = null;
    for (Path promptFile : prompts) {
      String stem = promptFile.getFileName().toString().replace(".prompt", "");
      JsonNode schema = JSON.readTree(Files.readString(capture.resolve(stem + ".schema")));
      JsonNode response = JSON.readTree(Files.readString(capture.resolve(stem + ".response")));
      assertThat(response.path("taskRef").asText())
          .isEqualTo(schema.path("properties").path("taskRef").path("const").asText());
      assertThat(response.path("kind").asText())
          .isEqualTo(schema.path("properties").path("kind").path("const").asText());
      String prompt = Files.readString(promptFile, StandardCharsets.UTF_8);
      String begin = "结构化输入：\n", end = "\n\n只返回与提供 JSON Schema";
      int startOffset = prompt.indexOf(begin), endOffset = prompt.lastIndexOf(end);
      assertThat(startOffset).isGreaterThanOrEqualTo(0);
      assertThat(endOffset).isGreaterThan(startOffset);
      JsonNode modelInput = JSON.readTree(prompt.substring(startOffset + begin.length(), endOffset));
      for (JsonNode use : modelInput.path("uses")) {
        if (!"request:orders-list".equals(use.path("requestId").asText())) continue;
        assertThat(use.path("pagePath").asText()).isEqualTo(pagePath);
        assertThat(use.path("instanceKey").asText()).isEqualTo("OrdersPage");
        assertThat(use.path("httpMethod").asText()).isEqualTo("GET");
        assertThat(modelInput.path("bodyStore").toString()).contains("FULL_FRONTEND_FUNCTION_END");
        observedRealRequest = true;
        observedTaskRef = response.path("taskRef").asText();
        observedResponse = response;
      }
    }
    assertThat(observedRealRequest).isTrue();
    CliResult inspect = executeOntologyFresh(work, configFile, environment, "inspect", "--run", runId, "--format", "json");
    assertThat(inspect.exitCode()).withFailMessage("inspect: %s", inspect.stderr()).isZero();
    JsonNode inspected = JSON.readTree(inspect.stdout());
    assertThat(inspected.path("lifecycleState").asText()).isEqualTo("FINISHED");
    assertThat(inspected.path("outputs").path("checkpoint").path("runId").asText()).isEqualTo(runId);
    CliResult artifact = executeOntologyFresh(work, configFile, environment, "artifact", "--run", runId,
        "--key", "ONTOLOGY_TASK_RESULT", "--task-ref", observedTaskRef, "--max-bytes", "16000000");
    assertThat(artifact.exitCode()).withFailMessage("artifact: %s", artifact.stderr()).isZero();
    JsonNode reopened = JSON.readTree(artifact.stdout());
    assertThat(reopened.path("taskRef").asText()).isEqualTo(observedTaskRef);
    assertThat(reopened.path("kind").asText()).isEqualTo("LOCAL");
    assertThat(reopened.path("status").asText()).isEqualTo("SUCCEEDED");
    assertThat(reopened.path("outcome").path("response")).isEqualTo(observedResponse);
    String receiptDirectory = System.getenv("P1_V2_RECEIPT_DIR");
    if (receiptDirectory != null && !receiptDirectory.isBlank()) {
      Path allowed = Path.of(".workspace/audit-remediation-20261105").toRealPath();
      Path receipt = Path.of(receiptDirectory).toAbsolutePath().normalize();
      if (!receipt.startsWith(allowed) || receipt.equals(allowed) || Files.exists(receipt))
        throw new IllegalArgumentException("fixture receipt must be a new audit workspace directory");
      Files.createDirectories(receipt);
      try (Stream<Path> files = Files.list(capture)) {
        for (Path file : files.toList()) Files.copy(file, receipt.resolve(file.getFileName()));
      }
      Files.writeString(receipt.resolve("inspect.json"), inspect.stdout(),
          java.nio.file.StandardOpenOption.CREATE_NEW);
      Files.writeString(receipt.resolve("task-result.json"), artifact.stdout(),
          java.nio.file.StandardOpenOption.CREATE_NEW);
      Files.writeString(receipt.resolve("receipt.json"), JSON.writeValueAsString(
          JSON.createObjectNode().put("runId", runId).put("evidenceRunId", evidenceRun.value())
              .put("entryId", entryId).put("taskRef", observedTaskRef).put("frontendProjector", "fixture-full-span")
              .put("provider", "ConfiguredCliFakeCodex").put("liveModelCalls", 0)),
          java.nio.file.StandardOpenOption.CREATE_NEW);
    }
  }

  private static Path writeCanonicalPolicyRegistry(Path destination, Path policySet) throws IOException {
    CanonicalJsonCodec codec = new CanonicalJsonCodec();
    JsonNode set = JSON.readTree(Files.readAllBytes(policySet));
    ObjectNode registry = JSON.createObjectNode().put("schemaVersion", "artifact-policy-registry-v2");
    registry.set("policies", set.path("policies").deepCopy());
    registry.put("artifactPolicyRegistryId", "artifact-policy-registry:"
        + sha256Hex(SourceAnalysisExecution.frame("canonical-artifact-policy-registry-id-v2",
            codec.encodeCanonical(registry))));
    ImmutableBytes bytes = codec.encodeCanonical(registry);
    assertThat(CanonicalArtifactPolicyRegistry.load(bytes, codec).reference())
        .isEqualTo(SourceAnalysisTestPolicyRegistry.load(policySet, codec).reference());
    Files.write(destination, bytes.copyToByteArray());
    return destination.toRealPath();
  }

  private static CliResult executeOntologyFresh(Path work, Path config, Map<String, String> environment,
      String operation, String... options) throws Exception {
    List<String> command = new ArrayList<>();
    command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
    command.add("-Dsourceanalysis.framework.home=" + Path.of(".").toRealPath());
    command.add("-cp");
    command.add(System.getProperty("java.class.path"));
    command.add("org.sourceanalysis.app.adapter.cli.SourceAnalysisCli");
    command.add("--config"); command.add(config.toString()); command.add(operation);
    command.addAll(List.of(options));
    Path stdout = Files.createTempFile(work, "ontology-out-", ".txt");
    Path stderr = Files.createTempFile(work, "ontology-err-", ".txt");
    ProcessBuilder builder = new ProcessBuilder(command).redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
    builder.environment().remove("SOURCE_ANALYSIS_ONTOLOGY_FRONTEND_DEPENDENCIES");
    builder.environment().putAll(environment);
    Process process = builder.start();
    if (!process.waitFor(120, java.util.concurrent.TimeUnit.SECONDS)) {
      process.destroyForcibly(); process.waitFor();
      throw new AssertionError("configured v2 handoff timed out: " + operation);
    }
    return new CliResult(process.exitValue(), Files.readString(stdout), Files.readString(stderr));
  }

  private static Map<String, String> storeSnapshot(Path root) throws IOException {
    Map<String, String> snapshot = new LinkedHashMap<>();
    try (Stream<Path> entries = Files.walk(root)) {
      for (Path entry :
          entries
              .filter(path -> !path.equals(root))
              .sorted(Comparator.comparing(path -> root.relativize(path).toString()))
              .toList()) {
        String key = root.relativize(entry).toString();
        if (Files.isSymbolicLink(entry)) {
          snapshot.put(key, "SYMLINK");
        } else if (Files.isDirectory(entry)) {
          snapshot.put(key, "DIRECTORY");
        } else {
          snapshot.put(key, java.util.HexFormat.of().formatHex(sha256(Files.readAllBytes(entry))));
        }
      }
    }
    return Map.copyOf(snapshot);
  }

  private static List<String> newlyRegisteredAnalysisRunIds(
      Map<String, String> before, Map<String, String> after) {
    List<String> beforeRunIds = analysisRunIds(before);
    return analysisRunIds(after).stream().filter(runId -> !beforeRunIds.contains(runId)).toList();
  }

  private static List<String> analysisRunIds(Map<String, String> snapshot) {
    String prefix = "analysis-runs/";
    return snapshot.keySet().stream()
        .filter(path -> path.startsWith(prefix))
        .map(path -> path.substring(prefix.length()).split("/", 2)[0])
        .distinct()
        .sorted()
        .toList();
  }

  private static byte[] sha256(byte[] value) {
    try {
      return java.security.MessageDigest.getInstance("SHA-256").digest(value);
    } catch (java.security.NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 is unavailable", impossible);
    }
  }

  private static CliResult execute(Path config, String... command) {
    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    List<String> arguments = new ArrayList<>(List.of("--config", config.toString()));
    arguments.addAll(List.of(command));
    int exitCode =
        SourceAnalysisCli.executeConfigured(
            arguments.toArray(String[]::new),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8));
    return new CliResult(
        exitCode,
        outputBytes.toString(StandardCharsets.UTF_8),
        errorBytes.toString(StandardCharsets.UTF_8));
  }

  private static CliResult executeConfiguredQueryWithoutTools(
      Path configuration,
      String command,
      String runId,
      String artifactKey,
      AtomicInteger javaSessionOpens,
      AtomicInteger frontendToolRequests) {
    return executeConfiguredQueryWithoutTools(
        configuration,
        command,
        runId,
        artifactKey,
        null,
        65_536,
        javaSessionOpens,
        frontendToolRequests);
  }

  private static CliResult executeConfiguredQueryWithoutTools(
      Path configuration,
      String command,
      String runId,
      String artifactKey,
      String entryId,
      int maxBytes,
      AtomicInteger javaSessionOpens,
      AtomicInteger frontendToolRequests) {
    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    List<String> options = new ArrayList<>(List.of("--run", runId));
    if (artifactKey != null) {
      options.add("--key");
      options.add(artifactKey);
      options.add("--max-bytes");
      options.add(Integer.toString(maxBytes));
    }
    if (entryId != null) {
      options.add("--entry-id");
      options.add(entryId);
    }
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            configuration,
            command,
            options,
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              javaSessionOpens.incrementAndGet();
              throw new AssertionError("completed technical queries must not initialize JDT");
            },
            () -> {
              frontendToolRequests.incrementAndGet();
              throw new AssertionError("completed technical queries must not start Node");
            });
    return new CliResult(
        exitCode,
        outputBytes.toString(StandardCharsets.UTF_8),
        errorBytes.toString(StandardCharsets.UTF_8));
  }

  private static CliResult executeConfiguredWithoutTools(
      Path configuration,
      String command,
      String optionName,
      String runId,
      AtomicInteger javaSessionOpens,
      AtomicInteger frontendToolRequests) {
    ByteArrayOutputStream outputBytes = new ByteArrayOutputStream();
    ByteArrayOutputStream errorBytes = new ByteArrayOutputStream();
    int exitCode =
        TechnicalAnalysisConfiguredRuntime.execute(
            configuration,
            command,
            List.of(optionName, runId),
            new PrintWriter(outputBytes, true, StandardCharsets.UTF_8),
            new PrintWriter(errorBytes, true, StandardCharsets.UTF_8),
            environment -> {
              javaSessionOpens.incrementAndGet();
              throw new AssertionError("saved technical outputs must not initialize JDT");
            },
            () -> {
              frontendToolRequests.incrementAndGet();
              throw new AssertionError("saved technical outputs must not start Node");
            });
    return new CliResult(
        exitCode,
        outputBytes.toString(StandardCharsets.UTF_8),
        errorBytes.toString(StandardCharsets.UTF_8));
  }

  private record CliResult(int exitCode, String stdout, String stderr) {}

  private record ExternalCompilationInputFixture(
      Path compilationInput, Path dependencyJar, Path targetJdkRelease) {}

  private record V2QueuedCompilationFixture(
      Path sourceRoot,
      Path runStore,
      Path technicalConfig,
      Path preparedSourceArchive,
      Path technicalPolicySet,
      String preparationRunId,
      String sourceVersion,
      SelectedSourceBasis selectedSourceBasis,
      V2OfficialCompilationOutputs official,
      AnalysisRunReference queuedRun) {}

  private record V2OfficialCompilationOutputs(
      Path classpathFile, Path effectivePomFile, Path targetJavaHome, Path dependencyJar) {}

  private record BlockedR1Fixture(
      Path privateRoot,
      Path runStore,
      Path technicalConfig,
      String runId,
      Path pluginMarker,
      Path launchMarkers) {}

  private record FakeToolchainIdentityFixture(
      Path jdtInstallation,
      Path jdtLauncher,
      Path jdtPluginMarker,
      Path toolJavaHome,
      Path toolJavaLauncher,
      Path toolJavaRelease) {}

  private Path writeEntryEvidenceCapacityConfig(
      Path baseConfig, String fileName, long maxEntryBytes, long maxPublicationBytes, int maxEntries)
      throws IOException {
    String yaml =
        Files.readString(baseConfig, StandardCharsets.UTF_8)
            .replace("maxEntryUtf8Bytes: 65536", "maxEntryUtf8Bytes: " + maxEntryBytes)
            .replace("maxPublicationUtf8Bytes: 1048576", "maxPublicationUtf8Bytes: " + maxPublicationBytes)
            .replace("maxEntries: 64", "maxEntries: " + maxEntries);
    Path config = temporaryDirectory.resolve(fileName);
    Files.writeString(config, yaml, StandardCharsets.UTF_8);
    return config.toAbsolutePath();
  }

  private static JsonNode assertCapacityFailureEnvelope(
      CliResult result, int exitCode, long limit, String entryId, String reasonCode)
      throws Exception {
    assertThat(result.exitCode()).isEqualTo(exitCode);
    assertThat(result.stderr()).isEmpty();
    JsonNode envelope = JSON.readTree(result.stdout());
    assertThat(envelope.path("schemaVersion").asText())
        .isEqualTo("source-analysis-technical-blocked-result-v1");
    assertThat(envelope.path("operation").asText())
        .isEqualTo(exitCode == 0 ? "inspect" : "assemble-materials");
    assertThat(envelope.path("stage").asText()).isEqualTo("ASSEMBLE_MATERIALS");
    assertThat(envelope.path("resultStatus").asText()).isEqualTo("BLOCKED");
    assertThat(envelope.path("runId").asText()).matches("analysis-run:[0-9a-f]{64}");
    JsonNode failure = envelope.path("technical").path("capacityFailure");
    assertThat(failure.path("reasonCode").asText()).isEqualTo(reasonCode);
    assertThat(failure.path("limit").asLong()).isEqualTo(limit);
    assertThat(failure.path("actual").asLong()).isGreaterThan(limit);
    assertThat(failure.path("unit").asText())
        .isEqualTo(
            "ENTRY_EVIDENCE_ENTRY_COUNT_LIMIT_EXCEEDED".equals(reasonCode)
                ? "ENTRIES"
                : "UTF8_BYTES");
    if (entryId == null) {
      assertThat(failure.hasNonNull("entryId")).isFalse();
    } else {
      assertThat(failure.path("entryId").asText()).isEqualTo(entryId);
    }
    assertThat(envelope.at("/outputs/queryableKeys").toString())
        .doesNotContain("ENTRY_EVIDENCE", "ENTRY_EVIDENCE_INDEX", "FRONTEND_EVIDENCE_COVERAGE");
    return envelope;
  }
}
